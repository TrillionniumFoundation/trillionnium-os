#!/usr/bin/env python3
"""Recover exact pinned public dependencies into one new HOST-only directory."""
from pathlib import Path
import concurrent.futures
import hashlib
import json
import os
import sys
import urllib.parse
import urllib.request
import zipfile

ROOT = Path('/home/qq/hepta-public-runtime-dependencies119-e57dd0181fd1-20261203-r2')
ALLOW = {'repo.maven.apache.org', 'dl.google.com'}
ITEMS = [
    ('onnxruntime', 'https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.21.1/onnxruntime-android-1.21.1.aar', 'classes.jar', 'java/onnxruntime-android-1.21.1.jar', 110888, '17e9e4867d2f71260fc1fba17f6e6e448dc56a8a8f737977c102058f6043f5c6'),
    ('kotlin', 'https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/2.1.0/kotlin-stdlib-2.1.0.jar', None, 'java/kotlin-stdlib-2.1.0.jar', 1690048, 'd6f91b7b0f306cca299fec74fb7c34e4874d6f5ec5b925a0b4de21901e119c3f'),
    ('annotations', 'https://repo.maven.apache.org/maven2/org/jetbrains/annotations/23.0.0/annotations-23.0.0.jar', None, 'java/annotations-23.0.0.jar', 29371, '7b0f19724082cbfcbc66e5abea2b9bc92cf08a1ea11e191933ed43801eb3cd05'),
    ('r8', 'https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.7.18/r8-8.7.18.jar', None, 'build-tools/r8-8.7.18.jar', 17650417, '58366f77067207c39a17d469de7b05701d2877212a9c55201bcb0af43e59e903'),
    ('opencv-upstream', 'https://repo.maven.apache.org/maven2/com/quickbirdstudios/opencv/4.5.3/opencv-4.5.3.aar', 'classes.jar', 'upstream/opencv-4.5.3-classes.jar', 391205, '37dcd6750d7fdcf6ff51b4ac33bf328df7e5614336a5147150022ccb3ea0fa7c'),
]


class ClosedRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, file, code, msg, headers, url):
        parsed = urllib.parse.urlsplit(url)
        if parsed.scheme != 'https' or parsed.hostname not in ALLOW or parsed.username or parsed.password:
            raise ValueError('redirect outside the explicit public distribution hosts')
        return super().redirect_request(request, file, code, msg, headers, url)


def ref(path):
    raw = path.read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())


def recover(item):
    name, url, member, relative, size, digest = item
    result = dict(name=name, url=url, archive_member=member, expected_bytes=size, expected_sha256=digest, passed=False)
    download = ROOT / 'downloads' / (name + ('.aar' if member else '.jar'))
    try:
        opener = urllib.request.build_opener(ClosedRedirect())
        request = urllib.request.Request(url, headers={'User-Agent': 'Hepta exact dependency recovery/119'})
        count = 0
        with opener.open(request, timeout=45) as response, download.open('xb') as stream:
            if response.status != 200:
                raise ValueError('distribution did not return HTTP 200')
            while True:
                part = response.read(1024 * 1024)
                if not part:
                    break
                count += len(part)
                if count > 512 * 1024 * 1024:
                    raise ValueError('public archive exceeds the fixed transfer budget')
                stream.write(part)
            stream.flush()
            os.fsync(stream.fileno())
        result['download'] = ref(download)
        if member:
            with zipfile.ZipFile(download) as archive:
                matches = [entry for entry in archive.infolist() if entry.filename == member]
                if len(matches) != 1 or matches[0].file_size != size:
                    raise ValueError('one complete expected original classes.jar required')
                raw = archive.read(matches[0])
        else:
            raw = download.read_bytes()
        if len(raw) != size or hashlib.sha256(raw).hexdigest() != digest:
            raise ValueError('public distribution bytes differ from the original full-file pin')
        target = ROOT / relative
        target.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
        with target.open('xb') as stream:
            stream.write(raw)
            stream.flush()
            os.fsync(stream.fileno())
        result.update(passed=True, recovered=ref(target))
    except Exception as error:
        result['error'] = type(error).__name__ + ': ' + str(error)
    return result


def main():
    if os.getuid() != 1000 or ROOT.parent.resolve() != ROOT.parent:
        raise ValueError('explicit original operator account and canonical parent required')
    space = os.statvfs(ROOT.parent)
    if space.f_bavail * space.f_frsize < 1024 * 1024 * 1024:
        raise ValueError('one GiB of free space required before recovery')
    if Path('/home/qq/.local/state/hepta-runtime-mac-worker/jobs/1a23cb5ecf9-e37d-5c8c').exists() or Path('/home/qq/hepta-public-runtime-dependencies119-e57dd0181fd1-20261203-r1').exists():
        raise ValueError('original unresolved launch/output appeared; no independent execution')
    os.umask(0o077)
    ROOT.mkdir(mode=0o700, exist_ok=False)
    (ROOT / 'downloads').mkdir(mode=0o700)
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        rows = list(pool.map(recover, ITEMS))
    value = dict(schema='hepta.public-exact-runtime-dependency-recovery.v1', passed=all(x['passed'] for x in rows), items=rows,
                 phone_operations=0, original_paths_replaced=False, original_pins_changed=False, dex_reused=False, automatic_retry=False,
                 opencv_projection_reconstructed=False, full_original_runtime_package_reconstructed=False)
    target = ROOT / 'RESULT.json'
    with target.open('xb') as stream:
        stream.write((json.dumps(value, sort_keys=True, indent=2) + '\n').encode())
    print(json.dumps(dict(passed=value['passed'], result=ref(target), phone_operations=0)))
    return 0 if value['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
