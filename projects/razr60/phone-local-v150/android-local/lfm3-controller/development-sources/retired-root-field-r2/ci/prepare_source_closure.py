#!/usr/bin/env python3
"""Materialize only the 71 immutable blobs required by source classification.

--verify-only performs no network requests and changes no existing files.
Online mode uses the ordinary GitHub read API; GITHUB_TOKEN is optional except
where repository access or the unauthenticated rate limit requires it. The
token is never written to an artifact or included in a diagnostic.
"""
from pathlib import Path, PurePosixPath
from concurrent.futures import ThreadPoolExecutor
import argparse
import base64
import hashlib
import json
import os
import urllib.request

HERE = Path(__file__).resolve().parent
MANIFEST_SHA256 = 'cf5a6a59c42d62f05cd85f138b86ba6cebe7d6880f9af8e3351b02701bf63123'


def verify(data, member):
    assert len(data) == member['bytes'], 'Wrong source byte count'
    assert hashlib.sha256(data).hexdigest() == member['sha256'], 'Wrong source SHA256'
    actual = hashlib.sha1(b'blob ' + str(len(data)).encode() + b'\0' + data).hexdigest()
    assert actual == member['git_blob_sha'], 'Wrong Git blob object identity'


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        raise RuntimeError('Source API redirect refused; retain the pinned repository and blob')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--destination', type=Path, required=True)
    parser.add_argument('--verify-only', action='store_true')
    args = parser.parse_args()
    raw = (HERE / 'SOURCE-CLOSURE.json').read_bytes()
    assert hashlib.sha256(raw).hexdigest() == MANIFEST_SHA256
    manifest = json.loads(raw)
    members = []
    for relative, member in manifest['source_members'].items():
        path = PurePosixPath(relative)
        assert not path.is_absolute() and '..' not in path.parts
        members.append(('TrillionniumFoundation/trillionnium-os', 'production/' + relative, member))
    for name, member in manifest['json_upstream']['members'].items():
        assert PurePosixPath(name).name == name
        members.append(('stleary/JSON-java', 'json-source/org/json/' + name, member))
    assert len(members) == 71 and len(manifest['source_members']) == 46
    destination = args.destination.resolve()
    if not args.verify_only:
        destination.mkdir(parents=True, exist_ok=True)
    saved_manifest = destination / 'SOURCE-CLOSURE.json'
    if saved_manifest.exists():
        assert saved_manifest.read_bytes() == raw
    else:
        assert not args.verify_only, 'Missing exact source manifest'
        with saved_manifest.open('xb') as handle:
            handle.write(raw)

    def materialize(item):
        repository, relative, member = item
        path = destination / relative
        assert path.resolve().is_relative_to(destination)
        if path.exists():
            verify(path.read_bytes(), member)
            return 'verified-existing'
        assert not args.verify_only, 'Missing pinned member: ' + relative
        blob = member['git_blob_sha']
        assert len(blob) == 40 and all(c in '0123456789abcdef' for c in blob)
        url = 'https://api.github.com/repos/' + repository + '/git/blobs/' + blob
        headers = {'Accept': 'application/vnd.github+json',
                   'X-GitHub-Api-Version': '2022-11-28',
                   'User-Agent': 'hepta-source-classification'}
        token = os.environ.get('GITHUB_TOKEN')
        if token:
            headers['Authorization'] = 'Bearer ' + token
        request = urllib.request.Request(url, headers=headers)
        limit = member['bytes'] * 2 + 16384
        with urllib.request.build_opener(NoRedirect).open(request, timeout=30) as response:
            body = response.read(limit + 1)
        assert len(body) <= limit, 'Oversized source API response'
        payload = json.loads(body)
        assert payload['sha'] == blob and payload['encoding'] == 'base64'
        assert payload['size'] == member['bytes']
        data = base64.b64decode(''.join(payload['content'].split()), validate=True)
        verify(data, member)
        path.parent.mkdir(parents=True, exist_ok=True)
        with path.open('xb') as handle:
            handle.write(data)
        return 'downloaded'

    with ThreadPoolExecutor(max_workers=4) as pool:
        states = list(pool.map(materialize, members))
    print(json.dumps({'schema': 'hepta.retired-root.source-materialization.v1',
        'passed': True, 'verify_only': args.verify_only, 'members': len(members),
        'source_bytes': sum(m[2]['bytes'] for m in members),
        'downloaded': states.count('downloaded'),
        'verified_existing': states.count('verified-existing'),
        'phone_operations': 0, 'native_libraries_used': False}))


if __name__ == '__main__':
    main()
