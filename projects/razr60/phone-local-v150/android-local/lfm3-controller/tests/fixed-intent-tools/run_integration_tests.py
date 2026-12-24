#!/usr/bin/env python3
"""Real controller/service/adapter contracts with explicit Android/model IO fakes."""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import time


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--release8', action='store_true')
    args = parser.parse_args()
    source = args.source.resolve()
    out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=False)
    helper = source / 'tests/qualification-scope/prepare_fixture.py'
    spec = importlib.util.spec_from_file_location('fixed_intent_actual_fixture', helper)
    fixture = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(fixture)
    files, extraction = fixture.prepare(source, out / 'fixture')
    # Android UID IO is synthetic. The surrounding host files remain real and all
    # private-file/symlink/fsync production checks still execute against these IO fakes.
    uid_io = out / 'uid-io'
    uid_io.mkdir()
    process_inputs = [p for p in files if p.name == 'Process.java']
    if len(process_inputs) != 1 or hashlib.sha256(process_inputs[0].read_bytes()).hexdigest() != '6f1ba31f969b73f92b907951cf9eb92560fb31d80c2bf8dedac81b8162ee919e':
        raise RuntimeError('one exact shared Process compiler dependency required')
    process_source = process_inputs[0]
    process = uid_io / 'Process.java'
    process.write_text('package android.os;public final class Process {private Process(){}public static int myUid(){return 10481;}public static UserHandle myUserHandle(){return new UserHandle();}public static int myPid(){return 123;}}\n')
    os_source = source / 'tests/qualification-scope/fixtures/android/system/Os.java'
    os_text = os_source.read_text()
    needle = 'r.st_uid=((Number)a.get("uid")).intValue();'
    if os_text.count(needle) != 1:
        raise RuntimeError('exact filesystem UID IO anchor changed')
    os_fake = uid_io / 'Os.java'
    os_fake.write_text(os_text.replace(needle, needle + f'if(r.st_uid=={os.getuid()})r.st_uid=10481;'))
    files = [p for p in files if p != os_source and p != process_source]
    files += [process, os_fake]
    extraction['ordinary_android_uid_io_fake'] = {'uid': 10481, 'host_uid_mapped': os.getuid(), 'not_android_permission_proof': True}
    files += [source / 'tests/fixed-intent-tools/FixedIntentIntegrationHostTest.java']
    pins = {str(p): hashlib.sha256(p.read_bytes()).hexdigest() for p in files}
    classes = out / 'classes'
    classes.mkdir()
    compiler = [shutil.which('javac')] if shutil.which('javac') else ['java', '-m', 'jdk.compiler/com.sun.tools.javac.Main']
    flags = ['--release', '8'] if args.release8 else ['-source', '8', '-target', '8']
    lint = '-Xlint:all' if args.release8 else '-Xlint:all,-options'
    commands = [
        ('compile', compiler + flags + ['-encoding', 'UTF-8', lint, '-Werror', '-d', str(classes), *map(str, files)]),
        ('actual-integration', ['java', '-cp', str(classes), 'org.trillionnium.hepta.local.FixedIntentIntegrationHostTest', str(out / 'cases')]),
        ('grammar-recognition', [sys.executable, '-B', str(source / 'tests/fixed-intent-tools/test_fixed_grammar.py'), str(out / 'cases')]),
    ]
    report = {'schema': 'hepta.fixed-intent-integration-host.v1', 'source_inputs': pins, 'extraction': extraction,
              'compiler_contract': 'Java 8 API release' if args.release8 else 'Java 8 syntax/target only; not release8 or Android proof',
              'phone_operations': False, 'native_inference': False, 'android_runtime': False, 'stages': [], 'passed': False}
    for name, argv in commands:
        started = time.monotonic()
        result = subprocess.run(argv, capture_output=True, text=True, timeout=90)
        (out / (name + '.stdout')).write_text(result.stdout)
        (out / (name + '.stderr')).write_text(result.stderr)
        report['stages'].append({'name': name, 'argv': argv, 'exit_code': result.returncode, 'elapsed_s': time.monotonic() - started})
        if result.returncode:
            print(result.stdout[-3000:])
            print(result.stderr[-5000:])
            break
    report['passed'] = len(report['stages']) == len(commands) and all(r['exit_code'] == 0 for r in report['stages'])
    if any(hashlib.sha256(Path(path).read_bytes()).hexdigest() != sha for path, sha in pins.items()):
        raise RuntimeError('source changed during real-class tests')
    (out / 'RESULT.json').write_text(json.dumps(report, indent=2) + '\n')
    print(json.dumps({k: report[k] for k in ('passed', 'compiler_contract', 'phone_operations')}))
    return 0 if report['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
