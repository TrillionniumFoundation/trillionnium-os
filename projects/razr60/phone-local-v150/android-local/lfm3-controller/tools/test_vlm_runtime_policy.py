#!/usr/bin/env python3
"""Public declared-vector policy test and real host IO; never phone metadata replay."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]
VECTOR = dict(zip(('device', 'inode', 'mode', 'uid', 'gid', 'nlink', 'bytes',
                   'mtime_seconds', 'ctime_seconds'),
                  (2097218, 320747, 0o100555, 1000, 1000, 3, 5642424,
                   1795704799, 1795704799)))


def ref(path):
    raw = path.read_bytes()
    return {'path': path.relative_to(ROOT).as_posix(), 'bytes': len(raw),
            'sha256': hashlib.sha256(raw).hexdigest()}


def need(value, why):
    if not value:
        raise RuntimeError(why)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    out = args.out.resolve()
    need(not out.exists() and out != ROOT and ROOT not in out.parents,
         'fresh output outside source required')
    need(os.getuid() == 1000 and os.getgid() == 1000,
         'public qualification requires actual uid/gid 1000 for all 12 IO cases')
    source = ROOT / 'native/vlm-worker'
    paths = [source / 'tests/runtime-pin-test.c', Path(__file__).resolve()]
    paths += sorted(path for path in (source / 'native').glob('*') if path.is_file())
    before = [ref(path) for path in paths]
    out.mkdir(parents=True, mode=0o700)
    # The historical test fixes /tmp, which can be a quota-limited filesystem.
    # Preserve that test and every production byte; derive one auditable host
    # fixture with only its temporary-directory literal replaced.
    io_root = out / 'file-io'
    io_root.mkdir(mode=0o700)
    fixture_root = out / 'runtime-test-source'
    (fixture_root / 'tests').mkdir(parents=True)
    (fixture_root / 'native').mkdir()
    original = paths[0].read_bytes()
    old_literal = b'"/tmp/hepta-vlm-runtime-XXXXXX"'
    new_literal = json.dumps(str(io_root / 'hepta-vlm-runtime-XXXXXX')).encode('ascii')
    need(original.count(old_literal) == 1 and new_literal not in original,
         'unique historical temporary-directory literal required')
    generated = original.replace(old_literal, new_literal)
    need(generated.count(new_literal) == 1 and generated.replace(new_literal, old_literal) == original,
         'host fixture inverse must reproduce every original byte')
    test = fixture_root / 'tests/runtime-pin-test.c'
    test.write_bytes(generated)
    native_copies = []
    for path in paths[2:]:
        target = fixture_root / 'native' / path.name
        target.write_bytes(path.read_bytes())
        need(target.read_bytes() == path.read_bytes(), 'staged production byte changed')
        native_copies.append(ref(path))
    adaptation = {'kind': 'exact_single_temporary_directory_literal',
                  'original_test': before[0], 'literal_before': old_literal.decode('ascii'),
                  'literal_after': new_literal.decode('ascii'),
                  'generated_test': {'bytes': len(generated), 'sha256': hashlib.sha256(generated).hexdigest()},
                  'reverse_roundtrip_exact': True, 'unchanged_production_inputs': native_copies}
    exe = out / 'runtime-pin-test'
    compile_argv = [os.environ.get('CC', 'cc'), '-std=c11', '-O2', '-Wall',
                    '-Wextra', '-Werror', str(test), '-o', str(exe)]
    run_argv = [str(exe), *map(str, VECTOR.values())]
    commands = []
    began = time.monotonic()
    for name, argv in (('compile', compile_argv), ('run', run_argv)):
        result = subprocess.run(argv, capture_output=True, timeout=90)
        (out / (name + '.stdout')).write_bytes(result.stdout)
        (out / (name + '.stderr')).write_bytes(result.stderr)
        commands.append({'name': name, 'argv': argv, 'exit_code': result.returncode})
        need(result.returncode == 0, name + ' failed: ' + result.stderr.decode('utf-8', 'replace')[-3000:])
    value = json.loads(result.stdout)
    need(value.get('passed') is True and value.get('policy_cases') == 17
         and value.get('io_cases') == 12 and value.get('runtime_real_file_io_verified') is True
         and value.get('host_uid') == 1000 and value.get('host_gid') == 1000
         and value.get('phone_contacted') is False and value.get('model_inference_performed') is False,
         'full actual runtime policy and IO case membership required')
    need([ref(path) for path in paths] == before, 'production source changed during test')
    receipt = {'schema': 'hepta.vlm.public-runtime-policy-host.v1', 'passed': True,
               'source_inputs': before, 'sources_unchanged': True,
               'fixture_adaptation': adaptation,
               'policy_input_kind': 'declared_c_test_struct_vector', 'declared_vector': VECTOR,
               'actual_phone_metadata_replayed': False, 'runtime_file_io_is_actual_os': True,
               'commands': commands, 'result': value, 'elapsed_seconds': time.monotonic() - began,
               'phone_contacted': False, 'model_inference_performed': False,
               'device_authorization_granted': False, 'ordinary_app_qualified': False}
    raw = (json.dumps(receipt, indent=2) + '\n').encode()
    (out / 'RESULT.json').write_bytes(raw)
    print(json.dumps({'passed': True, 'policy_cases': 17, 'io_cases': 12,
                      'receipt_bytes': len(raw), 'receipt_sha256': hashlib.sha256(raw).hexdigest()}))


if __name__ == '__main__':
    main()
