#!/usr/bin/env python3
"""Execute the actual HOME observer through explicit synthetic Android IO.

Reuses the original form fixture and all of its exact predecessor proofs. Its
incapable HOME port alone is replaced by the complete current production helper.
This process never calls a phone, model, platform action or network service.
"""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import sys

sys.dont_write_bytecode = True
PKG = Path('src/org/trillionnium/hepta/local')
TEST = Path('tests/native-ctrip-home-observation')


def load(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    value = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(value)
    return value


def once(text, before, after):
    if text.count(before) != 1:
        raise RuntimeError('unique existing fixture boundary required: ' + before[:100])
    return text.replace(before, after, 1)


def generate(source, output, h, form):
    base = form.generate(source, output, h)
    file = output / 'ObserverPipelineHost.java'
    original = file.read_text()
    service = (source / PKG / 'HeptaAccessibilityService.java').read_text()
    proof = load(source / TEST / 'protected_home.py', 'home_observer_exact_delta')
    anchors = [proof.HOME_ANCHOR,
               '    private static Map<String,Object> nativeAxIdentity(',
               '    private static Map<String,Object> nativeAxCensus(']
    members = [h.body(service, anchor) for anchor in anchors]
    proof.require_member(proof.HOME_ANCHOR, members[0])
    compiled = once(original, proof.PORT, '\n'.join(members) + '\n' + proof._stagea()['fixture_support']())
    # The established IO hook now also covers the new history artifact; its
    # actual fsync, full byte hashing, cancellation and rejection remain current.
    compiled = once(compiled, 'if(file.getName().endsWith("-form-history.json")){',
                    'if(file.getName().endsWith("-form-history.json")||file.getName().endsWith("-home-history.json")){')
    fragment = (source / TEST / 'HomeObserverCases.fragment').read_text()
    if not compiled.rstrip().endswith('}'):
        raise RuntimeError('fixture owner must retain its final class boundary')
    end = compiled.rfind('}')
    compiled = compiled[:end] + '\n' + fragment + '\n' + compiled[end:]
    old_main = h.body(compiled, '    public static void main(String[] args)throws Exception{')
    compiled = once(compiled, old_main,
                    '    public static void main(String[] args)throws Exception{HomeObserverHostTest.main(args);}')
    checked = []
    for anchor in ['    private static final class ObservationProduct',
                   '    private void processScreenshot(', '    private void acceptScreenshot(',
                   '    private void persistCtripHomeHistory(',
                   '    private boolean historicalHomePublication('] + anchors:
        body = h.body(service, anchor)
        if compiled.count(body) != 1:
            raise RuntimeError('actual complete HOME production member changed: ' + anchor)
        checked.append(dict(anchor=anchor, bytes=len(body.encode()), sha256=h.sha(body.encode())))
    file.write_text(compiled)
    return dict(schema='hepta.ctrip-home-observer-extraction.v1',
                original_form_fixture=base, original_generated_sha256=h.sha(original.encode()),
                compiled_fixture=h.meta(file), complete_current_members=checked,
                exact_delta=h.meta(source / TEST / 'production-home-delta.json'),
                original_form_fixture_and_predecessor_proofs_retained=True,
                only_fail_only_home_port_replaced=True, phone_operations=0,
                android_execution=False, model_executed=False, business_completion_verified=False,
                boundary='Actual current capture, HOME comparison, history persistence and publication; explicit Android graph/window/pixels/clock IO fakes. No dispatch or device authority.')


def main():
    ap = argparse.ArgumentParser()
    for key in ('source', 'output', 'java-home', 'json-jar'):
        ap.add_argument('--' + key, required=True, type=Path)
    args = ap.parse_args()
    source = args.source.resolve()
    output = args.output.absolute()
    output.mkdir(parents=True, exist_ok=False)
    h = load(source / 'tests/observation-diagnostics/run_host.py', 'home_observer_helpers')
    form = load(source / 'tests/native-ctrip-form-observation/run_observer_host.py', 'home_original_form_fixture')
    java = args.java_home.resolve() / 'bin/java'
    javac = java.parent / 'javac'
    jar = args.json_jar.resolve()
    if jar.stat().st_size != 78332 or h.sha(jar.read_bytes()) != '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':
        raise RuntimeError('original JSON toolchain bytes required')
    compiled = [source / PKG / name for name in form.JAVA]
    compiled += [source / form.PROFILE / name for name in form.PROFILE_NAMES]
    compiled += [source / 'tests/native-action-integration/NativeActionSnapshotCheckHostTest.java',
                 source / form.TEST / 'FormPairHostTest.java', source / form.TEST / 'ObserverIntegrationHostTest.java',
                 source / TEST / 'HomePairHostTest.java', source / TEST / 'HomeObserverHostTest.java']
    compiled += h.png_sources(source)
    inputs = compiled + [source / PKG / name for name in form.READ]
    inputs += sorted((source / TEST).glob('*'))
    inputs += [source / form.TEST / name for name in ('run_observer_host.py', 'scope_predecessor.py', 'form-region-nodes.json')]
    inputs += [source / 'tests/observation-pipeline/ObserverPipelineHost.template',
               source / 'tests/observation-diagnostics/run_host.py',
               source / 'tests/native-ctrip-child-identity/protected_fixture.py',
               source / 'tests/native-ctrip-readonly-owner/protected_readonly_owner.py',
               source / 'tests/native-search-carousel-edge/protected_partial_edge.py',
               source / 'tests/native-xiaomi-query-stability/protected_filled_query.py']
    inputs += h.ordinary_form_evidence_sources(source)
    inputs = sorted(set(p.resolve() for p in inputs if p.is_file()))
    tools = [java, javac, java.parent.parent / 'lib/modules', java.parent.parent / 'lib/ct.sym', jar]
    before = [h.meta(p) for p in inputs]
    tools_before = [h.meta(p) for p in tools]
    report = dict(schema='hepta.ctrip-home-observer-host.v1', all_pass=False, stages=[],
                  input_before=before, tools_before=tools_before, phone_operations=0,
                  android_execution=False, model_executed=False, business_completion_verified=False)
    try:
        generated = output / 'generated'
        generated.mkdir()
        h.save(output / 'EXTRACTION.json', generate(source, generated, h, form))
        classes = output / 'classes'
        classes.mkdir()
        report['stages'].append(h.stage('compile', [str(javac), '--release', '8', '-encoding', 'UTF-8',
            '-proc:none', '-Xlint:all', '-Werror', '-cp', str(jar), '-d', str(classes)] +
            list(map(str, compiled + [generated / 'ObserverPipelineHost.java'])), output))
        if report['stages'][-1]['exit_code'] != 0:
            raise RuntimeError('actual current HOME observer compilation failed')
        report['stages'].append(h.stage('cases', [str(java), '-cp', str(classes) + os.pathsep + str(jar),
            'org.trillionnium.hepta.local.HomeObserverHostTest', str(output / 'CASES.json')], output))
        if report['stages'][-1]['exit_code'] != 0:
            raise RuntimeError('actual HOME observer cases failed')
        cases = json.loads((output / 'CASES.json').read_text())
        if cases['all_pass'] is not True or cases['cases'] != len(set(cases['case_names'])):
            raise RuntimeError('HOME observer case accounting differs')
        report.update(all_pass=True, cases=cases, cases_file=h.meta(output / 'CASES.json'))
    except Exception as error:
        report['error'] = dict(type=type(error).__name__, message=str(error))
    finally:
        report['input_after'] = [h.meta(p) for p in inputs]
        report['tools_after'] = [h.meta(p) for p in tools]
        report['inputs_unchanged'] = report['input_after'] == before
        report['tools_unchanged'] = report['tools_after'] == tools_before
        report['all_pass'] = report['all_pass'] and report['inputs_unchanged'] and report['tools_unchanged']
        h.save(output / 'RESULT.json', report)
    print(json.dumps(dict(all_pass=report['all_pass'], error=report.get('error'), result=h.meta(output / 'RESULT.json'))))
    return 0 if report['all_pass'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
