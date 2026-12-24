#!/usr/bin/env python3
"""Execute current Xiaomi HOME Service A/B/C through explicit Android IO ports."""
import argparse
import importlib.util
import json
import os
from pathlib import Path
import sys

sys.dont_write_bytecode = True
PKG = Path('src/org/trillionnium/hepta/local')
TEST = Path('tests/native-xiaomi-home-observation')

def load(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    obj = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(obj)
    return obj

def once(text, old, new):
    if text.count(old) != 1:
        raise RuntimeError('one exact fixture boundary required: '+old[:80])
    return text.replace(old, new, 1)

def generate(source, output, h, form, home):
    base = home.generate(source, output, h, form)
    path = output/'ObserverPipelineHost.java'
    text = path.read_text()
    service = (source/PKG/'HeptaAccessibilityService.java').read_text()
    proof = load(source/TEST/'protected_stagea.py', 'xiaomi_observer_exact_stagea_delta')
    form_proof_service, form_evidence_proof = h.ordinary_form_evidence_predecessor(service)
    proof.source_predecessor(form_proof_service)
    members = [h.body(service, anchor) for anchor in proof.XIAOMI_ANCHORS]
    for anchor, member in zip(proof.XIAOMI_ANCHORS, members):
        proof.require_member(anchor, member)
    # Only the exact whole 080 proof scaffold lacks the later diagnostic helper.
    # Current production still contributes its complete helper exactly once.
    reject_anchor = '    private static Map<String,Object> rejectXiaomiHomePair('
    historical_scaffold = h.sha(service.encode()) == '4b37e03e3dafc8d8713bc4eb090022b4cf8de542a9c4cd510690daa60f8ffbc7'
    if historical_scaffold:
        if reject_anchor in service or any('rejectXiaomiHomePair(' in member for member in members):
            raise RuntimeError('exact historical scaffold has no new rejection helper')
        reject_members, reject_anchors = [], ()
    else:
        reject_members, reject_anchors = [h.body(service, reject_anchor)], (reject_anchor,)
    text = once(text, proof.FAIL_PORTS, '\n'.join(members+reject_members)+'\n')
    text = once(text, '    private final Object nativeSearchSession=null,activeNativeSearchObservation=null;',
                '    private Object nativeSearchSession; // explicit idle/occupied IO port\n    private final Object activeNativeSearchObservation=null;')
    end = text.rfind('}')
    if not text[end:].strip() == '}':
        raise RuntimeError('original generated owner boundary changed')
    fragment = (source/TEST/'XiaomiHomeObserverCases.fragment').read_text()
    text = text[:end]+'\n'+fragment+'\n'+text[end:]
    text = once(text, 'HomeObserverHostTest.main(args);', 'XiaomiHomeObserverHostTest.main(args);')
    checked = []
    for anchor in ('    private static final class ObservationProduct', '    private void processScreenshot(',
                   '    private void acceptScreenshot(', '    private void persistCtripHomeHistory(',
                   '    private boolean historicalHomePublication(')+proof.SUPPORT_ANCHORS+proof.XIAOMI_ANCHORS+reject_anchors:
        raw = h.body(service, anchor)
        if text.count(raw) != 1:
            raise RuntimeError('current complete producer not compiled exactly: '+anchor)
        checked.append(dict(anchor=anchor, bytes=len(raw.encode()), sha256=h.sha(raw.encode())))
    path.write_text(text)
    return dict(schema='hepta.xiaomi-home-observer-extraction.v1', parent_current_home_fixture=base,
                complete_current_members=checked, compiled_fixture=h.meta(path),
                historical080_proof_scaffold_only=historical_scaffold,
                ordinary_form_proof_copy_inverse=form_evidence_proof,
                exact_delta=h.meta(source/TEST/'production-stagea-delta.json'), phone_operations=0,
                android_execution=False, model_executed=False, business_completion_verified=False,
                boundary='Current Service capture, full A/B/C comparison, event attribution, persist/publish and release; explicit host Android IO. No device or action authority.')

def main():
    ap = argparse.ArgumentParser()
    for key in ('source', 'output', 'java-home', 'json-jar'):
        ap.add_argument('--'+key, required=True, type=Path)
    args = ap.parse_args()
    source, output = args.source.resolve(), args.output.absolute()
    output.mkdir(parents=True, exist_ok=False)
    h = load(source/'tests/observation-diagnostics/run_host.py', 'xiaomi_observer_helpers')
    form = load(source/'tests/native-ctrip-form-observation/run_observer_host.py', 'xiaomi_parent_form_observer')
    home = load(source/'tests/native-ctrip-home-observation/run_observer_host.py', 'xiaomi_parent_home_observer')
    java = args.java_home.resolve()/'bin/java'
    javac, jar = java.parent/'javac', args.json_jar.resolve()
    if jar.stat().st_size != 78332 or h.sha(jar.read_bytes()) != '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':
        raise RuntimeError('original JSON toolchain bytes required')
    compiled = [source/PKG/name for name in form.JAVA]
    compiled += [source/form.PROFILE/name for name in form.PROFILE_NAMES]
    compiled += [source/'tests/native-action-integration/NativeActionSnapshotCheckHostTest.java',
                 source/form.TEST/'FormPairHostTest.java', source/form.TEST/'ObserverIntegrationHostTest.java',
                 source/'tests/native-ctrip-home-observation/HomePairHostTest.java',
                 source/'tests/native-ctrip-home-observation/HomeObserverHostTest.java',
                 source/TEST/'XiaomiHomePairHostTest.java', source/TEST/'XiaomiHomeObserverHostTest.java']
    compiled += h.png_sources(source)
    # Full current fixture support files are inventoried. The predecessor delta
    # is only for original hash guards; javac receives current production files.
    inputs = compiled + [source/PKG/name for name in form.READ]
    for folder in ('native-xiaomi-home-observation', 'native-ctrip-home-observation',
                   'native-ctrip-form-observation', 'observation-diagnostics', 'observation-pipeline',
                   'native-ctrip-child-identity', 'native-ctrip-readonly-owner',
                   'native-search-carousel-edge', 'native-xiaomi-query-stability', 'native-xiaomi-search-history'):
        inputs.extend(p for p in (source/'tests'/folder).rglob('*') if p.is_file() and '__pycache__' not in p.parts)
    inputs += h.ordinary_form_evidence_sources(source)
    inputs = sorted(set(p.resolve() for p in inputs))
    tools = [java, javac, java.parent.parent/'lib/modules', java.parent.parent/'lib/ct.sym', jar]
    before, tool_before = [h.meta(p) for p in inputs], [h.meta(p) for p in tools]
    report = dict(schema='hepta.xiaomi-home-observer-host.v1', all_pass=False, stages=[], input_before=before,
                  tools_before=tool_before, phone_operations=0, android_execution=False, model_executed=False,
                  business_completion_verified=False)
    try:
        generated, classes = output/'generated', output/'classes'
        generated.mkdir(); classes.mkdir()
        h.save(output/'EXTRACTION.json', generate(source, generated, h, form, home))
        report['stages'].append(h.stage('compile', [str(javac), '--release', '8', '-encoding', 'UTF-8', '-proc:none',
            '-Xlint:all', '-Werror', '-cp', str(jar), '-d', str(classes)] + list(map(str, compiled+[generated/'ObserverPipelineHost.java'])), output))
        if report['stages'][-1]['exit_code'] != 0:
            raise RuntimeError('current complete Xiaomi observer compilation failed')
        report['stages'].append(h.stage('cases', [str(java), '-cp', str(classes)+os.pathsep+str(jar),
            'org.trillionnium.hepta.local.XiaomiHomeObserverHostTest', str(output/'CASES.json')], output))
        if report['stages'][-1]['exit_code'] != 0:
            raise RuntimeError('current complete Xiaomi observer cases failed')
        cases = json.loads((output/'CASES.json').read_text())
        if cases['all_pass'] is not True or cases['cases'] != len(set(cases['case_names'])):
            raise RuntimeError('case accounting differs')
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
