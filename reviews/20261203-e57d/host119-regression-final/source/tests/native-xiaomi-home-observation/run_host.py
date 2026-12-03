#!/usr/bin/env python3
"""Compile current pure Xiaomi HOME observation and replay complete evidence."""
import argparse
import importlib.util
import json
import os
from pathlib import Path
import sys

sys.dont_write_bytecode = True
PKG = Path('src/org/trillionnium/hepta/local')
TEST = Path('tests/native-xiaomi-home-observation')
JAVA = ['ObservationCaptureEvidence.java', 'NativeCtripFormObservation.java', 'NativeXiaomiSearchInputObservation.java',
        'NativeActionSnapshotCheck.java', 'NativeXiaomiOrderPreviewProtocol.java', 'ObservedChildText.java', 'ObservedTargetLabels.java',
        'ObservedScrollActions.java', 'ObservedImeEnter.java']

def load(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    result = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(result)
    return result

def main():
    ap = argparse.ArgumentParser()
    for name in ('source', 'output', 'java-home', 'json-jar'):
        ap.add_argument('--'+name, required=True, type=Path)
    ap.add_argument('--actual-pair', type=Path)
    ap.add_argument('--actual-installed-set')
    args = ap.parse_args()
    if bool(args.actual_pair) != bool(args.actual_installed_set):
        ap.error('actual diagnostic pair and exact installed set must be provided together')
    source = args.source.resolve()
    output = args.output.absolute()
    output.mkdir(parents=True, exist_ok=False)
    h = load(source/'tests/observation-diagnostics/run_host.py', 'xiaomi_home_original_host_helpers')
    java = args.java_home.resolve()/'bin/java'
    javac = java.parent/'javac'
    jar = args.json_jar.resolve()
    if jar.stat().st_size != 78332 or h.sha(jar.read_bytes()) != '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':
        raise RuntimeError('original JSON toolchain bytes required')
    compiled = [source/PKG/name for name in JAVA] + [
        source/'tests/native-action-integration/NativeActionSnapshotCheckHostTest.java',
        source/TEST/'XiaomiHomePairHostTest.java']
    inputs = compiled + [source/TEST/'run_host.py', source/TEST/'production-stagea-delta.json',
                        source/'tests/observation-diagnostics/run_host.py']
    if args.actual_pair:
        inputs.append(args.actual_pair.resolve())
    tools = [java, javac, java.parent.parent/'lib/modules', java.parent.parent/'lib/ct.sym', jar]
    before, tool_before = [h.meta(p) for p in inputs], [h.meta(p) for p in tools]
    report = dict(schema='hepta.xiaomi-home-pure-host.v1', all_pass=False, stages=[], input_before=before,
                  tools_before=tool_before, phone_operations=0, android_execution=False,
                  model_executed=False, business_completion_verified=False)
    try:
        classes = output/'classes'
        classes.mkdir()
        report['stages'].append(h.stage('compile', [str(javac), '--release', '8', '-encoding', 'UTF-8',
            '-proc:none', '-Xlint:all', '-Werror', '-cp', str(jar), '-d', str(classes)] + list(map(str, compiled)), output))
        if report['stages'][-1]['exit_code'] != 0:
            raise RuntimeError('complete current pure HOME compilation failed')
        argv = [str(java), '-cp', str(classes)+os.pathsep+str(jar),
                'org.trillionnium.hepta.local.XiaomiHomePairHostTest', str(output/'CASES.json')]
        if args.actual_pair:
            argv += [str(args.actual_pair.resolve()), args.actual_installed_set]
        report['stages'].append(h.stage('cases', argv, output))
        if report['stages'][-1]['exit_code'] != 0:
            raise RuntimeError('complete current pure HOME cases failed')
        cases = json.loads((output/'CASES.json').read_text())
        if cases['all_pass'] is not True or cases['cases'] != len(set(cases['case_names'])):
            raise RuntimeError('case accounting changed')
        report.update(all_pass=True, cases=cases, cases_file=h.meta(output/'CASES.json'))
    except Exception as error:
        report['error'] = dict(type=type(error).__name__, message=str(error))
    finally:
        report['input_after'] = [h.meta(p) for p in inputs]
        report['tools_after'] = [h.meta(p) for p in tools]
        report['inputs_unchanged'] = report['input_after'] == before
        report['tools_unchanged'] = report['tools_after'] == tool_before
        report['all_pass'] = report['all_pass'] and report['inputs_unchanged'] and report['tools_unchanged']
        h.save(output/'RESULT.json', report)
    print(json.dumps(dict(all_pass=report['all_pass'], error=report.get('error'), result=h.meta(output/'RESULT.json'))))
    return 0 if report['all_pass'] else 1

if __name__ == '__main__':
    raise SystemExit(main())
