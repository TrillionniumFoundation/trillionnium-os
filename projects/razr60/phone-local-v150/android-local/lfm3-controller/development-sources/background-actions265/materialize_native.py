#!/usr/bin/env python3
"""Restore pinned generated native dependencies from the exact signed Hepta APK."""
import argparse
import hashlib
import json
import os
import stat
import zipfile
from pathlib import Path


def require(ok, message):
    if not ok:
        raise RuntimeError(message)


def digest(path):
    h = hashlib.sha256()
    with path.open('rb') as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b''):
            h.update(chunk)
    return h.hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--apk', required=True, type=Path)
    parser.add_argument('--source', type=Path, default=Path(__file__).resolve().parent / 'source')
    parser.add_argument('--check-only', action='store_true')
    args = parser.parse_args()
    manifest = json.loads((Path(__file__).resolve().parent / 'NATIVE-ARTIFACTS.json').read_bytes())
    require(manifest['schema'] == 'hepta265.retained-native-artifacts.v1'
            and manifest['artifact_count'] == len(manifest['files']) == 24, 'Native artifact manifest differs')
    require(len({row['path'] for row in manifest['files']}) == 24
            and len({row['apk_member'] for row in manifest['files']}) == 24, 'Duplicate native manifest member')
    apk = args.apk.absolute()
    require(not apk.is_symlink() and apk.is_file(), 'One regular signed APK is required')
    before = apk.stat()
    require(before.st_size == manifest['apk']['bytes']
            and digest(apk) == manifest['apk']['sha256'], 'Signed APK identity differs')
    prepared = []
    with zipfile.ZipFile(apk) as archive:
        require(len(archive.namelist()) == len(set(archive.namelist())), 'Duplicate APK member')
        for row in manifest['files']:
            relative = Path(row['path'])
            require(not relative.is_absolute() and '..' not in relative.parts
                    and len(relative.parts) == 6 and relative.as_posix() == row['path']
                    and relative.parts[:2] == ('native', 'runtime-candidates')
                    and relative.parts[2] in ('mobi048', 'mobi054', 'qwen4-mobi054', 'qwen35-compact263')
                    and relative.parts[3:5] == ('lib', 'arm64-v8a'),
                    'Unexpected native dependency location')
            require(row['apk_member'] == 'lib/arm64-v8a/' + relative.name, 'Native member mapping differs')
            info = archive.getinfo(row['apk_member'])
            require(info.file_size == row['bytes'], 'Native member size differs')
            payload = archive.read(info)
            require(hashlib.sha256(payload).hexdigest() == row['sha256'], 'Native member digest differs')
            git_digest = hashlib.sha1(b'blob ' + str(len(payload)).encode() + b'\0' + payload).hexdigest()
            require(git_digest == row['git_blob'], 'Native Git blob identity differs')
            prepared.append((relative, payload))
    after = apk.stat()
    require((before.st_dev, before.st_ino, before.st_size, before.st_mtime_ns, before.st_ctime_ns)
            == (after.st_dev, after.st_ino, after.st_size, after.st_mtime_ns, after.st_ctime_ns), 'APK changed during read')
    created = 0
    if not args.check_only:
        root = args.source.absolute()
        require(root.resolve() == root and root.is_dir(), 'Existing nonsymlink source directory required')
        for relative, payload in prepared:
            target = root / relative
            for ancestor in reversed(target.parents):
                if ancestor == root or root in ancestor.parents:
                    require(not ancestor.is_symlink(), 'Symlinked native destination')
                    ancestor.mkdir(exist_ok=True)
            require(not target.is_symlink(), 'Symlinked native file')
            if target.exists():
                require(target.is_file() and target.read_bytes() == payload, 'Existing native dependency differs')
            else:
                fd = os.open(target, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o644)
                with os.fdopen(fd, 'wb') as stream:
                    stream.write(payload)
                created += 1
            require(hashlib.sha256(target.read_bytes()).digest() == hashlib.sha256(payload).digest(), 'Native write readback differs')
    print(json.dumps({'schema': 'hepta265.native-artifact-materialization.v1', 'passed': True,
                      'checked_members': len(prepared), 'created_files': created,
                      'check_only': args.check_only, 'phone_operations': 0,
                      'full_source_closure_claimed': False,
                      'withheld_private_provenance_files_not_restored': 4}))


if __name__ == '__main__':
    main()

