#!/usr/bin/env python3
"""Run real LocalInference frame constructors on the host with compile-only type headers."""

import argparse
import hashlib
import json
import re
import shutil
import subprocess
import tempfile
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
RELATIVE_SOURCE = Path('src/org/trillionnium/hepta/local/LocalInference.java')
MAIN_CLASS = 'org.trillionnium.hepta.local.CurrentFrameAdmissionHostTest'
EXPECTED_CASES = 29


def fingerprint(path, label):
    raw = path.read_bytes()
    return {'path': label, 'bytes': len(raw), 'sha256': hashlib.sha256(raw).hexdigest()}


def invoke(command, timeout=60):
    result = subprocess.run(command, capture_output=True, text=True, timeout=timeout)
    return {'returncode': result.returncode, 'stdout': result.stdout, 'stderr': result.stderr}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, default=TEST_DIR.parent.parent,
                        help='Application root containing src/; defaults to this test directory\'s application root.')
    parser.add_argument('--output', type=Path,
                        help='Optional new JSON report file. Existing reports are never overwritten.')
    parser.add_argument('--java', default=shutil.which('java'), help='Java runtime executable.')
    args = parser.parse_args()
    if not args.java:
        parser.error('java is required; install a JDK or provide --java')
    if args.output is not None and args.output.exists():
        parser.error('--output must name a new file')

    source = args.source.resolve() / RELATIVE_SOURCE
    inputs = [
        (source, str(RELATIVE_SOURCE)),
        (TEST_DIR / 'compile-only/LocalRuntimeConfig.java', 'tests/current-frame-admission/compile-only/LocalRuntimeConfig.java'),
        (TEST_DIR / 'compile-only/DecisionGrammar.java', 'tests/current-frame-admission/compile-only/DecisionGrammar.java'),
        (TEST_DIR / 'CurrentFrameAdmissionHostTest.java', 'tests/current-frame-admission/CurrentFrameAdmissionHostTest.java'),
    ]
    tracked_inputs = inputs + [(Path(__file__).resolve(), 'tests/current-frame-admission/run_host.py')]
    before = [fingerprint(path, label) for path, label in tracked_inputs]
    javac = shutil.which('javac')
    compiler = [javac] if javac else [args.java, 'com.sun.tools.javac.Main']
    report = {
        'schema': 'hepta.current-frame-admission.host.v1',
        'target': 'Complete production LocalInference.java frame constructors',
        'inputs': before,
        'compiler_selection': 'javac' if javac else 'java_compiler_module',
        'compiler_version': invoke(compiler + ['-version']),
        'compile_only_declarations': ['LocalRuntimeConfig', 'DecisionGrammar'],
        'expected_cases': EXPECTED_CASES,
        'phone_operations': 0,
        'android_sdk_qualification': False,
        'full_application_qualification': False,
    }
    with tempfile.TemporaryDirectory(prefix='hepta-current-frame-') as temporary:
        classes = Path(temporary) / 'classes'
        classes.mkdir()
        # This is host verification with Java 8 source/bytecode compatibility;
        # it does not substitute for the Android SDK build or a phone run.
        command = compiler + ['-source', '8', '-target', '8', '-encoding', 'UTF-8',
                              '-d', str(classes), *[str(path) for path, _ in inputs]]
        report['compile'] = invoke(command)
        if report['compile']['returncode'] == 0:
            report['test'] = invoke([args.java, '-cp', str(classes), MAIN_CLASS])
            lines = report['test']['stdout'].splitlines()
            report['cases'] = [{'name': line[5:], 'passed': True} for line in lines if line.startswith('PASS ')]
            report['cases'] += [{'name': line[5:].split(':', 1)[0], 'passed': False,
                                 'failure': line[5:]} for line in lines if line.startswith('FAIL ')]
            summaries = [re.fullmatch(r'SUMMARY cases=(\d+) failed=(\d+) passed=(\d+)', line)
                         for line in lines if line.startswith('SUMMARY ')]
            summary = summaries[0] if len(summaries) == 1 else None
            report['summary'] = ({'cases': int(summary[1]), 'failed': int(summary[2]), 'passed': int(summary[3])}
                                 if summary else None)
    report['inputs_unchanged'] = before == [fingerprint(path, label) for path, label in tracked_inputs]
    summary = report.get('summary')
    report['all_pass'] = (
        report['compile']['returncode'] == 0 and report.get('test', {}).get('returncode') == 0
        and report['inputs_unchanged'] and summary == {'cases': EXPECTED_CASES, 'failed': 0, 'passed': EXPECTED_CASES}
        and len(report.get('cases', [])) == EXPECTED_CASES
        and len({case['name'] for case in report.get('cases', [])}) == EXPECTED_CASES
        and all(case['passed'] for case in report.get('cases', []))
    )
    encoded = json.dumps(report, ensure_ascii=False, indent=2) + '\n'
    if args.output is not None:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        with args.output.open('x', encoding='utf-8') as handle:
            handle.write(encoded)
    print(encoded, end='')
    return 0 if report['all_pass'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
