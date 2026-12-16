#!/usr/bin/env python3
"""Authored tiny-file tests of the publication helper; no real APK or ELF input."""
from pathlib import Path
import hashlib
import json
import shutil
import subprocess
import sys
import tempfile
import zipfile


def digest(raw):
    return hashlib.sha256(raw).hexdigest()


def main():
    checkpoint = Path(__file__).resolve().parents[1]
    results = []
    with tempfile.TemporaryDirectory(prefix='hepta258-authored-hydration-') as tmp:
        root = Path(tmp)
        shutil.copyfile(checkpoint / 'materialize_native.py', root / 'materialize_native.py')
        (root / 'source').mkdir()
        apk = root / 'authored-fixture.zip'
        rows = []
        with zipfile.ZipFile(apk, 'w') as archive:
            for n in range(22):
                family = 'mobi048' if n < 11 else 'mobi054'
                name = 'libauthored_%02d.so' % n
                payload = ('authored non-ELF publication-helper fixture %d\n' % n).encode()
                member = 'lib/arm64-v8a/' + name
                archive.writestr(member, payload)
                rows.append({'path': 'native/runtime-candidates/%s/lib/arm64-v8a/%s' % (family, name),
                             'apk_member': member, 'bytes': len(payload), 'sha256': digest(payload),
                             'git_blob': hashlib.sha1(b'blob ' + str(len(payload)).encode() + b'\0' + payload).hexdigest()})
        manifest = {'schema': 'hepta258.retained-native-artifacts.v1', 'artifact_count': 22,
                    'apk': {'bytes': apk.stat().st_size, 'sha256': digest(apk.read_bytes())}, 'files': rows}
        manifest_path = root / 'NATIVE-ARTIFACTS.json'

        def save(value):
            manifest_path.write_text(json.dumps(value))

        def run(label, ok, check=False):
            command = [sys.executable, '-I', '-B', str(root / 'materialize_native.py'), '--apk', str(apk)]
            if check:
                command.append('--check-only')
            completed = subprocess.run(command, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            assert (completed.returncode == 0) == ok, (label, completed.stderr)
            results.append({'case': label, 'passed': True})
            return json.loads(completed.stdout) if ok else None

        save(manifest)
        r = run('check_only_validates_22_authored_members_without_writes', True, True)
        assert r['created_files'] == 0 and not list((root / 'source').rglob('*.so'))
        r = run('materialize_22_authored_members', True)
        assert r['created_files'] == 22 and r['full_source_closure_claimed'] is False
        r = run('same_existing_members_are_not_replaced', True)
        assert r['created_files'] == 0
        first = root / 'source' / rows[0]['path']
        original = first.read_bytes()
        first.write_bytes(b'conflicting authored bytes')
        run('reject_conflicting_existing_member', False)
        first.write_bytes(original)
        bad = json.loads(json.dumps(manifest));bad['apk']['sha256'] = '0' * 64
        save(bad);run('reject_wrong_whole_apk_identity', False, True)
        bad = json.loads(json.dumps(manifest));bad['files'][0]['path'] = '../escape.so'
        save(bad);run('reject_parent_path', False, True)
        bad = json.loads(json.dumps(manifest));bad['files'][0]['git_blob'] = '0' * 40
        save(bad);run('reject_wrong_git_blob', False, True)
        bad = json.loads(json.dumps(manifest));bad['files'][1] = bad['files'][0]
        save(bad);run('reject_duplicate_manifest_member', False, True)
        save(manifest)
        first.unlink();first.symlink_to(root / 'external-authored-file')
        run('reject_symlink_destination', False)
        first.unlink();first.write_bytes(original)
        shutil.copyfile(checkpoint / 'verify_source.py', root / 'verify_source.py')
        source_map = {r['path']: r['sha256'] for r in rows}
        withheld_name = 'provenance/authored-private-record.json'
        withheld_bytes = b'{"authored":true}\n'
        source_map[withheld_name] = digest(withheld_bytes)
        (root / 'SOURCE-MANIFEST.json').write_text(json.dumps(source_map))
        (root / 'WITHHELD-PROVENANCE.json').write_text(json.dumps({'files': [{'path': withheld_name}]}))
        verify_command = [sys.executable, '-I', '-B', str(root / 'verify_source.py')]
        checked = subprocess.run(verify_command, capture_output=True, text=True)
        value = json.loads(checked.stdout)
        assert checked.returncode == 0 and value['public_checkpoint_intact'] and not value['full_source_complete']
        results.append({'case': 'missing_private_provenance_cannot_be_full_closure', 'passed': True})
        checked = subprocess.run(verify_command + ['--require-complete'], capture_output=True, text=True)
        assert checked.returncode != 0
        results.append({'case': 'require_complete_rejects_missing_original', 'passed': True})
        private_file = root / 'source' / withheld_name
        private_file.parent.mkdir();private_file.write_bytes(withheld_bytes)
        checked = subprocess.run(verify_command + ['--require-complete'], capture_output=True, text=True)
        assert checked.returncode == 0 and json.loads(checked.stdout)['full_source_complete']
        results.append({'case': 'complete_authored_source_requires_every_exact_member', 'passed': True})
    result = {'schema': 'hepta258.publication-helper-authored-tests.v1', 'passed': True,
              'cases': results, 'authored_non_elf_inputs_only': True,
              'real_signed_apk_tested': False, 'real_native_materialization_tested': False,
              'phone_operations': 0, 'model_runs': 0}
    print(json.dumps(result, sort_keys=True, indent=2))


if __name__ == '__main__':
    main()
