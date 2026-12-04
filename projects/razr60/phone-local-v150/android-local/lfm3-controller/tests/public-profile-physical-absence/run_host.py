#!/usr/bin/env python3
"""Compile actual recovery policies and run self-contained synthetic regressions."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time

JSON_SHA256 = '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
TESTS = ('CurrentPhysicalFragmentAbsenceHostTest', 'ProfileMonitorReadHostTest')


def reference(path):
    raw = path.read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument('--out', type=Path, required=True)
    parser.add_argument('--java-home', type=Path, required=True)
    parser.add_argument('--json-jar', type=Path, required=True,
                        help='org.json 20240303 JAR, verified by SHA-256')
    args = parser.parse_args()
    source = args.source.resolve(strict=True)
    test_dir = Path(__file__).resolve().parent
    output = args.out.absolute()
    java_home = args.java_home.resolve(strict=True)
    json_jar = args.json_jar.resolve(strict=True)
    if output.exists() or output == source or source in output.parents:
        raise RuntimeError('create a new output directory outside the source tree')
    if reference(json_jar)['sha256'] != JSON_SHA256:
        raise RuntimeError('org.json JAR does not match the documented dependency')
    inputs = sorted((source / 'src').rglob('*.java'))
    if not inputs:
        raise RuntimeError('complete production Java source required')
    inputs += [test_dir / (name + '.java') for name in TESTS]
    inputs += [Path(__file__).resolve(), json_jar]
    before = [reference(path) for path in inputs]
    os.umask(0o077)
    output.mkdir(mode=0o700)
    for name in ('classes', 'tmp'):
        (output / name).mkdir(mode=0o700)
    environment = dict(os.environ)
    for name in ('JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS', 'CLASSPATH'):
        environment.pop(name, None)
    environment['TMPDIR'] = str(output / 'tmp')
    stages = []
    commands = [('compile', [str(java_home / 'bin/javac'), '--release', '8', '-proc:none',
                 '-encoding', 'UTF-8', '-Xlint:all', '-Werror', '-cp', str(json_jar),
                 '-sourcepath', str(source / 'src'), '-d', str(output / 'classes')]
                 + [str(test_dir / (name + '.java')) for name in TESTS])]
    commands += [(name, [str(java_home / 'bin/java'), '-Xmx512m', '-cp',
                  str(output / 'classes') + os.pathsep + str(json_jar),
                  'org.trillionnium.hepta.background.' + name]) for name in TESTS]
    for name, argv in commands:
        stdout, stderr = output / (name + '.stdout'), output / (name + '.stderr')
        start = time.monotonic()
        with stdout.open('xb') as out, stderr.open('xb') as err:
            process = subprocess.run(argv, env=environment, stdin=subprocess.DEVNULL,
                                     stdout=out, stderr=err, timeout=120)
        stage = dict(name=name, argv=argv, exit_code=process.returncode,
                     seconds=time.monotonic() - start, stdout=reference(stdout), stderr=reference(stderr))
        stages.append(stage)
        if process.returncode:
            break
        if name != 'compile':
            stage['report'] = json.loads(stdout.read_bytes())
    after = [reference(path) for path in inputs]
    passed = before == after and len(stages) == len(commands) and all(row['exit_code'] == 0 for row in stages)
    result = dict(schema='hepta.public-profile-physical-absence-host-run.v1', passed=passed,
                  stages=stages, inputs_before=before, inputs_after=after,
                  production_source_unchanged=before == after, all_inputs_synthetic=True,
                  external_fixture_files=0, phone_operations=0, android_binder_reader_executed=False,
                  complete_android_build_executed=False, current_phone_absence_proven=False)
    path = output / 'RESULT.json'
    with path.open('x') as report:
        json.dump(result, report, sort_keys=True, indent=2)
        report.write('\n')
    print(json.dumps(dict(passed=passed, result=reference(path),
          case_count=sum(row.get('report', {}).get('case_count', 0) for row in stages)), sort_keys=True))
    return 0 if passed else 1


if __name__ == '__main__':
    raise SystemExit(main())
