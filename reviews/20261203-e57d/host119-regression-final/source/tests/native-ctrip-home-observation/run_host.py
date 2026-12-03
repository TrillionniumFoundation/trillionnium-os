#!/usr/bin/env python3
"""Compile current HOME history predicate and replay unsafe scene changes.

The optional captured pair is external private evidence, never copied into the
repository or treated as a successful phone run. All Android inputs are synthetic
in the default suite. This entry performs no phone or network operations.
"""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path


def load(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def main():
    ap = argparse.ArgumentParser()
    for key in ('source', 'output', 'java-home', 'json-jar'):
        ap.add_argument('--' + key, required=True, type=Path)
    ap.add_argument('--actual-pair', type=Path)
    ap.add_argument('--actual-result', type=Path)
    args = ap.parse_args()
    if bool(args.actual_pair) != bool(args.actual_result):
        ap.error('both actual pair and its original terminal result are required')
    source = args.source.resolve()
    output = args.output.absolute()
    output.mkdir(parents=True, exist_ok=False)
    helpers = load(source / 'tests/observation-diagnostics/run_host.py', 'home_pair_host_helpers')
    java = args.java_home.resolve() / 'bin/java'
    javac = java.parent / 'javac'
    jar = args.json_jar.resolve()
    if jar.stat().st_size != 78332 or hashlib.sha256(jar.read_bytes()).hexdigest() != '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':
        raise RuntimeError('original JSON toolchain bytes required')
    names = ['ObservationCaptureEvidence', 'NativeCtripFormObservation', 'NativeXiaomiSearchInputObservation',
             'NativeActionSnapshotCheck', 'NativeXiaomiOrderPreviewProtocol', 'ObservedChildText', 'ObservedTargetLabels', 'ObservedScrollActions', 'ObservedImeEnter']
    paths = [source / 'src/org/trillionnium/hepta/local' / (name + '.java') for name in names]
    paths += [source / 'tests/native-action-integration/NativeActionSnapshotCheckHostTest.java',
              source / 'tests/native-ctrip-home-observation/HomePairHostTest.java']
    inputs = paths + [Path(__file__).resolve(), source / 'tests/observation-diagnostics/run_host.py']
    actual = [] if args.actual_pair is None else [args.actual_pair.resolve(), args.actual_result.resolve()]
    inputs += actual
    tools = [java, javac, java.parent.parent / 'lib/modules', java.parent.parent / 'lib/ct.sym', jar]
    before = [helpers.meta(path) for path in inputs]
    tool_before = [helpers.meta(path) for path in tools]
    report = dict(schema='hepta.ctrip-home-observation-host-run.v1', all_pass=False, stages=[],
                  input_before=before, tools_before=tool_before, phone_operations=0,
                  android_execution=False, model_executed=False, business_completion_verified=False)
    try:
        classes = output / 'classes'
        classes.mkdir()
        compile_cmd = [str(javac), '--release', '8', '-encoding', 'UTF-8', '-proc:none', '-Xlint:all', '-Werror',
                       '-cp', str(jar), '-d', str(classes)] + list(map(str, paths))
        report['stages'].append(helpers.stage('compile', compile_cmd, output))
        if report['stages'][-1]['exit_code'] != 0:
            raise RuntimeError('actual current Java compilation failed')
        cmd = [str(java), '-cp', str(classes) + os.pathsep + str(jar),
               'org.trillionnium.hepta.local.HomePairHostTest', str(output / 'CASES.json')] + list(map(str, actual))
        report['stages'].append(helpers.stage('cases', cmd, output))
        if report['stages'][-1]['exit_code'] != 0:
            raise RuntimeError('HOME history cases failed')
        cases = json.loads((output / 'CASES.json').read_text())
        if cases['all_pass'] is not True or cases['cases'] != len(set(cases['case_names'])):
            raise RuntimeError('case accounting differs')
        report.update(all_pass=True, cases=cases, cases_file=helpers.meta(output / 'CASES.json'))
    except Exception as failure:
        report['error'] = dict(type=type(failure).__name__, message=str(failure))
    finally:
        report['input_after'] = [helpers.meta(path) for path in inputs]
        report['tools_after'] = [helpers.meta(path) for path in tools]
        report['inputs_unchanged'] = before == report['input_after']
        report['tools_unchanged'] = tool_before == report['tools_after']
        report['all_pass'] = report['all_pass'] and report['inputs_unchanged'] and report['tools_unchanged']
        helpers.save(output / 'RESULT.json', report)
    print(json.dumps(dict(all_pass=report['all_pass'], error=report.get('error'), result=helpers.meta(output / 'RESULT.json'))))
    return 0 if report['all_pass'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
