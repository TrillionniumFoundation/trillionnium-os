#!/usr/bin/python3
"""Create isolated263 from frozen262 and separately qualified ordered overlays."""
import copy, hashlib, json, os, stat, sys
from pathlib import Path

BASE = Path('/home/qq/hepta-71b9-production262-r1')
ROOT = Path('/home/qq/hepta-71b9-production263-r1')
INPUT = Path('/home/qq/hepta-71b9-production263-inputs-r1/INPUTS.json')
VERSION = '0.263.0-local-bg-compact-vl'
QUALIFIER = 'tests/launch256-current-history/qualify_complete.py'
WORKER = 'lib/arm64-v8a/libhepta_local_runner.so'
WORKER_SOURCE = 'native/runtime-candidates/qwen35-compact263/' + WORKER
BASE_CLOSURE = '3c17a7b6ef90c63527d3c126a9255d9b43f3daf348693d2d181f81f0d097454f'
BASE_MANIFEST = 'a130b49c021bb04a88b1b990fcae8866a9929ba91415c2a052bff2755babf72d'
BASE_BUILD1 = '7122a6105ab6d1d98e5314d7d262f9ad952537f12e6d32aa0aa4ad9e1bd93192'
BASE_BUILD2 = 'e273bf9685f3bd6f3187fe1b27ce158b4efb12bcf81352ac329f202a0fa3c2b5'
BASE_JAR = 'e2d27dd62fc9877206ead34eb2c3c2bb430313acd169d78ee293b645f1d6fcaf'
PRODUCER = Path('/home/qq/hepta-71b9-compact263-r1')
VISUAL = Path('/home/qq/hepta-71b9-vl-explicit263-r2')
LOCAL = 'src/org/trillionnium/hepta/local/'
BACKGROUND = 'src/org/trillionnium/hepta/background/'
COMPACT_PATHS = {LOCAL+'GeneralLfmToolProtocol.java', LOCAL+'Qwen35CompactDecision.java',
                 'native/lfm3-tools.inc', 'native/local-text-runtime-pins.json',
                 'provenance/qwen35-compact263/NATIVE-BUILD.json'}
VISUAL_PATHS = {LOCAL+'GeneralAppSession.java', LOCAL+'MainActivity.java'}
PERMISSION_PATHS = {BACKGROUND+'ProfilePermissionTransient.java', BACKGROUND+'ProfileTaskFragments.java'}
RECOVERY_UI_PATHS = {LOCAL+'MainActivity.java'}
TRACE_NEW = BACKGROUND+'GeneralAppStartupTrace.java'
TRACE_PATHS = {LOCAL+'GeneralAppSession.java', LOCAL+'GeneralAppResource.java',
               LOCAL+'HeptaAccessibilityService.java', BACKGROUND+'BackgroundDisplayBroker.java',
               BACKGROUND+'PublicOwnGroupScreenLease.java', TRACE_NEW}


def need(value, message):
    if not value: raise RuntimeError(message)


def sha(data): return hashlib.sha256(data).hexdigest()


def raw(path):
    path = Path(path)
    need(path.is_absolute() and path.resolve() == path, 'canonical path required')
    before = path.lstat()
    need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1, 'single-link regular file required')
    data = path.read_bytes(); after = path.lstat()
    need(len(data) == after.st_size and all(getattr(before, k) == getattr(after, k) for k in
         ('st_dev', 'st_ino', 'st_size', 'st_mtime_ns', 'st_ctime_ns')), 'file changed: ' + str(path))
    return data


def ref(path):
    data = raw(path)
    return dict(path=str(path), bytes=len(data), sha256=sha(data))


def pin(path): return {k:v for k,v in ref(path).items() if k != 'path'}


def checked(path, expected):
    data = raw(path)
    if isinstance(expected, str): need(sha(data) == expected, 'SHA differs: ' + str(path))
    else: need((len(data), sha(data)) == (expected['bytes'], expected['sha256']), 'pin differs: ' + str(path))
    return data


def encoded(value): return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()


def relative(root, name):
    value = Path(name)
    need(name and not value.is_absolute() and '..' not in value.parts and value.as_posix() == name, 'invalid relative path')
    return root / value


def put(path, data):
    need(path.is_absolute() and path.resolve() == path, 'canonical output required')
    path.parent.mkdir(parents=True, exist_ok=True, mode=0o700)
    with path.open('xb') as stream:
        os.chmod(path, 0o600); stream.write(data); stream.flush(); os.fsync(stream.fileno())
    need(raw(path) == data, 'output readback differs')
    fd = os.open(path.parent, os.O_RDONLY | os.O_DIRECTORY)
    try: os.fsync(fd)
    finally: os.close(fd)
    return ref(path)


def inverse(candidate, changes, baseline, label):
    restored = candidate.decode()
    for edit in reversed(changes):
        need(restored.count(edit['after']) == 1, 'ambiguous inverse: ' + label)
        restored = restored.replace(edit['after'], edit['before'], 1)
    need(restored.encode() == baseline, 'unreviewed source delta: ' + label)


def main():
    need(sys.flags.isolated and sys.dont_write_bytecode and not sys.flags.optimize, 'python3 -I -B required')
    need(len(sys.argv) == 2 and sha(raw(INPUT)) == sys.argv[1], 'exact input SHA required')
    inputs = json.loads(raw(INPUT))
    need(inputs['schema'] == 'hepta.product263.reviewed-inputs.v1' and inputs['version_code'] == 263
         and inputs['version_name'] == VERSION, 'input identity differs')
    checked(Path(__file__).resolve(), inputs['preparer'])
    old_raw = checked(BASE/'CLOSURE.json', BASE_CLOSURE); old = json.loads(old_raw)
    checked(BASE/'SOURCE-MANIFEST.json', BASE_MANIFEST)
    need(old['version_code'] == 262 and old['version_name'] == '0.262.0-local-bg-window-read'
         and old['source_members'] == 1595 and old['java_sources'] == 403 and old['payload_members'] == 69,
         'complete frozen262 required')
    need(len(old['native_payload_inventory']) == 45 and len(old['native_baseline258_inventory']) == 44,
         'complete old native cohort required')
    for name, expected in old['source_files'].items(): checked(relative(BASE/'source', name), expected)
    for name, expected in old['retained_files'].items(): checked(relative(BASE, name), expected)
    for expected in list(old['external_tools'].values()) + [old['runtime_module_image']]: checked(Path(expected['path']), expected)
    build1 = checked(BASE/'build-r1/RESULT.json', BASE_BUILD1); build2 = checked(BASE/'build-r2/RESULT.json', BASE_BUILD2)
    jar = checked(BASE/'build-r1/compiled-app.jar', BASE_JAR)
    need(checked(BASE/'build-r2/compiled-app.jar', BASE_JAR) == jar, 'independent frozen262 JAR differs')
    for data in (build1, build2):
        value = json.loads(data)
        need(value['passed'] is True and value['closure_sha256'] == BASE_CLOSURE, 'qualified full262 builds required')

    overlays = {}; evidence = {}; fixed_refs = []; reviewed = {}
    def take(row):
        path = Path(row['path']); data = checked(path, row); fixed_refs.append(ref(path)); return data
    producer_raw = take(inputs['compact_delivery']); producer = json.loads(producer_raw)
    need(producer['passed'] is True and producer['phone_operations'] == producer['model_executions'] == 0
         and producer['source_overlay']['sha256'] == 'cdb7e2a2f284c510ad5607762df17afe04712806ed9116b2b48d55b9cf46e48c',
         'qualified compact producer required')
    compact_raw = take(producer['source_overlay']); compact = json.loads(compact_raw)
    need(set(compact['source_delta']) == COMPACT_PATHS and compact['source_baseline'] == str(BASE/'source'),
         'exact compact source overlay required')
    for name, row in compact['source_delta'].items():
        data = take(row['candidate'])
        if row['baseline'] is None:
            need(name not in old['source_files'], 'new compact source collides')
        else:
            need(row['baseline']['sha256'] == old['source_files'][name], 'compact baseline differs')
            checked(BASE/'source'/name, row['baseline'])
        overlays[name] = data
    for label, row in producer['actual_qualifications'].items():
        data = take(row); result = json.loads(data)
        need(result['passed'] is True and result['phone_operations'] == result['model_executions'] == 0,
             'compact qualification failed: ' + label)
        evidence['compact/' + label.replace('/', '-')] = data
    evidence['compact/DELIVERY.json'] = producer_raw
    evidence['compact/PRODUCER-OVERLAY.json'] = compact_raw
    evidence['compact/producer-final.patch'] = take(producer['producer_patch'])
    worker = take(producer['native_override']); worker_pin = pin(Path(producer['native_override']['path']))
    need(worker_pin == {'bytes':111912, 'sha256':'2138ac2dfc4005a39fe544f5bff2d0a3472c1d2a8230e09a7cf7c61deba17bb9'},
         'qualified compact worker differs')
    overlays[WORKER_SOURCE] = worker
    need(compact['other_44_native_members_identical_required'] ==
         {k:v['sha256'] for k,v in old['native_payload_inventory'].items() if k != WORKER},
         'other native member identities differ')
    native_pins = json.loads(overlays['native/local-text-runtime-pins.json'])
    need(native_pins['worker']['sha256'] == worker_pin['sha256'] and native_pins['worker']['bytes'] == worker_pin['bytes']
         and native_pins['qwen35_tools_protocol'] == 'hepta.qwen35-general-tools.v2'
         and native_pins['qwen35_tools_protocols'] == ['hepta.qwen35-general-tools.v1','hepta.qwen35-general-tools.v2'],
         'runtime pins do not bind compact worker')

    ordered_roles = [('explicit_visual', VISUAL_PATHS), ('permission_scope', PERMISSION_PATHS),
                     ('recovery_ui', RECOVERY_UI_PATHS), ('startup_trace', TRACE_PATHS)]
    need(set(inputs['java_overlays']) == {role for role, _ in ordered_roles}, 'exact reviewed Java overlays required')
    for role, expected_paths in ordered_roles:
        item = inputs['java_overlays'][role]
        need(set(item['sources']) == expected_paths, 'source overlay membership differs: ' + role)
        spec_raw = take(item['exact_changes']); spec = json.loads(spec_raw)
        host_raw = take(item['host']); host = json.loads(host_raw)
        need(host['passed'] is True and host['phone_operations'] == 0 and host.get('model_executions', 0) == 0,
             'passed HOST qualification required: ' + role)
        for check in item['host_checks']:
            value = host
            for key in check['path']: value = value[key]
            need(value == check['value'], 'HOST check differs: ' + role)
        changes = spec['changes']
        new_paths = {TRACE_NEW} if role == 'startup_trace' else set()
        need({c['file'] for c in changes} == expected_paths - new_paths, 'inverse source membership differs: ' + role)
        if new_paths:
            need(len(spec['new_files']) == 1 and spec['new_files'][0] == item['sources'][TRACE_NEW]['candidate'],
                 'exact new trace carrier required')
        for name, row in item['sources'].items():
            data = take(row['candidate'])
            if name in new_paths:
                need(row['baseline_sha256'] is None and name not in old['source_files'] and name not in overlays,
                     'new trace carrier collides')
            else:
                baseline = overlays[name] if name in overlays else raw(BASE/'source'/name)
                need(row['baseline_sha256'] == sha(baseline), 'ordered Java baseline differs: ' + name)
                inverse(data, [c for c in changes if c['file'] == name], baseline, role + ':' + name)
            need(name not in overlays or (role == 'recovery_ui' and name in RECOVERY_UI_PATHS)
                 or (role == 'startup_trace' and name == LOCAL+'GeneralAppSession.java'), 'source overlay collision')
            overlays[name] = data
        evidence[role+'/EXACT-CHANGES.json'] = spec_raw
        evidence[role+'/HOST-RESULT.json'] = host_raw
        evidence[role+'/reviewed.patch'] = take(item['patch'])
        reviewed[role] = dict(exact_changes=item['exact_changes'], host=item['host'], sources=item['sources'])

    # Public trace review evidence is retained verbatim; none is action authority.
    trace_names = {'DELIVERY-SEALED.json', 'CANDIDATE-SEALED.json', 'ROOT-REVIEW.json',
                   'SEALED-INDEX-VERIFY.json', 'HOST-INPUTS-SEALED.json', 'run_full_host_sealed.py',
                   'README_ZH.md', 'wire-review/RESULT.json', 'wire-review/test_frozen_consumer.py'}
    need(set(inputs['trace_review_evidence']) == trace_names, 'exact public trace review evidence required')
    for name, row in inputs['trace_review_evidence'].items():
        need('startup_trace/'+name not in evidence, 'trace review evidence collision')
        evidence['startup_trace/'+name] = take(row)
    reviewed['startup_trace']['public_review_evidence'] = inputs['trace_review_evidence']

    migration_raw = take(inputs['build_migration']); migration = json.loads(migration_raw)
    builder = take(inputs['builder']); qualifier = take(inputs['qualifier'])
    for before, candidate, edits, label in [
            (raw(BASE/'build_candidate.py'), builder, migration['builder_replacements'], 'builder'),
            (raw(BASE/'source'/QUALIFIER), qualifier, migration['qualifier_replacements'], 'qualifier')]:
        transformed = before.decode()
        for edit in edits:
            need(transformed.count(edit['before']) == edit['count'], 'ambiguous mechanical migration: ' + label)
            transformed = transformed.replace(edit['before'], edit['after'])
        need(transformed.encode() == candidate, 'nonmechanical build migration: ' + label)
    overlays[QUALIFIER] = qualifier
    need(not ROOT.exists(), 'fresh full263 product root required'); ROOT.mkdir(mode=0o700)
    for name in sorted(set(old['source_files']) | set(overlays)):
        data = overlays[name] if name in overlays else raw(relative(BASE/'source', name))
        if name == 'AndroidManifest.xml':
            need(data.count(b'android:versionCode="262"') == 1 and data.count(b'0.262.0-local-bg-window-read') == 1,
                 'frozen262 manifest differs')
            data = data.replace(b'android:versionCode="262"', b'android:versionCode="263"').replace(b'0.262.0-local-bg-window-read', VERSION.encode())
        put(relative(ROOT/'source', name), data)
    for name in old['retained_files']:
        if name in ('SOURCE-MANIFEST.json', 'SOURCE-DELTA.json'): continue
        put(relative(ROOT, name), builder if name == 'build_candidate.py' else raw(relative(BASE, name)))
    additions = {
        'reference262/CLOSURE.json':old_raw, 'reference262/SOURCE-MANIFEST.json':raw(BASE/'SOURCE-MANIFEST.json'),
        'reference262/compiled-app.jar':jar, 'reference262/BUILD-RESULT-r1.json':build1,
        'reference262/BUILD-RESULT-r2.json':build2, 'OVERLAY263-INPUTS.json':raw(INPUT),
        'prepare263.py':raw(Path(__file__).resolve()), 'overlay263-evidence/BUILD-MIGRATION.json':migration_raw,
    }
    additions.update({'overlay263-evidence/'+name:data for name,data in evidence.items()})
    for name, data in additions.items():
        need(name not in old['retained_files'], 'retained evidence collision'); put(relative(ROOT, name), data)
    source_map = {}
    for path in sorted((ROOT/'source').rglob('*')):
        need(not path.is_symlink() and (path.is_file() or path.is_dir()), 'nonregular source object')
        if path.is_file(): source_map[path.relative_to(ROOT/'source').as_posix()] = sha(raw(path))
    added = sorted(set(source_map) - set(old['source_files']))
    changed = sorted(n for n in old['source_files'] if source_map.get(n) != old['source_files'][n])
    need(set(old['source_files']) <= set(source_map)
         and (set(changed) | set(added)) == (set(overlays) | {'AndroidManifest.xml'}),
         'unexpected source membership or changes')
    need(set(added) == {LOCAL+'Qwen35CompactDecision.java', TRACE_NEW, 'provenance/qwen35-compact263/NATIVE-BUILD.json', WORKER_SOURCE},
         'unreviewed source addition')
    lock = copy.deepcopy(old)
    lock.update(schema='hepta.product263.closed-candidate.v1', version_code=263, version_name=VERSION,
                source_files=source_map, source_members=len(source_map), java_sources=405,
                candidate_kind='Compact Qwen35 v2; explicit named LFM3-VL routing; exact foreign permission preservation; original recovery expiry UI; bounded startup diagnostic copies',
                delta_from_frozen262=sorted(changed+added), frozen262_closure_sha256=BASE_CLOSURE,
                overlay263_inputs_sha256=sys.argv[1], reviewed263_overlays=reviewed,
                native_baseline262_inventory=copy.deepcopy(old['native_payload_inventory']), native_overrides=[WORKER])
    lock['native_payload_inventory'][WORKER] = worker_pin
    need(WORKER in lock['retained_native_inventory'] and WORKER not in lock['native_source_paths'], 'unexpected old worker source')
    del lock['retained_native_inventory'][WORKER]
    lock['native_source_paths'][WORKER] = 'source/' + WORKER_SOURCE
    lock['local_text_native_producer'] = dict(worker=worker_pin,
        result_sha256=producer['actual_qualifications']['native-build-r3/RESULT.json']['sha256'],
        source_sha256=source_map['native/lfm3-tools.inc'], runtime_pins_sha256=source_map['native/local-text-runtime-pins.json'],
        sdk_commit=native_pins['sdk_source_commit'], llama_commit=native_pins['llama_source_commit'],
        native_compile_API=31, Android_execution_proven=False, NPU_execution_proven=False)
    lock['source_delta']['added'] = sorted(set(lock['source_delta']['added']) | set(added))
    lock['source_delta']['changed'] = sorted((set(lock['source_delta']['changed']) | set(changed)) - set(lock['source_delta']['added']))
    for name in ('delta_from_qualified_qwen258','delta_from_frozen259','delta_from_frozen260','delta_from_frozen261'):
        lock[name] = sorted(set(lock[name]) | set(changed) | set(added))
    lock['historical_roots_hidden'] = sorted(set(lock['historical_roots_hidden']) |
         {str(BASE), str(INPUT.parent), str(PRODUCER), str(VISUAL)} | set(inputs['overlay_roots_hidden']))
    for name in ['build_candidate.py'] + list(additions): lock['retained_files'][name] = pin(ROOT/name)
    put(ROOT/'SOURCE-MANIFEST.json', encoded(source_map)); put(ROOT/'SOURCE-DELTA.json', encoded(lock['source_delta']))
    for name in ('SOURCE-MANIFEST.json','SOURCE-DELTA.json'): lock['retained_files'][name] = pin(ROOT/name)
    need(len(source_map) == 1599 and sum(n.startswith('src/') and n.endswith('.java') for n in source_map) == 405,
         'full source census differs')
    need({n for n in old['native_payload_inventory'] if old['native_payload_inventory'][n] != lock['native_payload_inventory'][n]} == {WORKER},
         'unreviewed native payload change')
    for item in fixed_refs: need(ref(item['path']) == item, 'reviewed input changed while preparing')
    closure = put(ROOT/'CLOSURE.json', encoded(lock))
    result = dict(schema='hepta.product263.prepared-candidate.v1', passed=True, closure=closure,
        source_manifest=ref(ROOT/'SOURCE-MANIFEST.json'), delta_from_frozen262=lock['delta_from_frozen262'],
        parent_build1=ref(BASE/'build-r1/RESULT.json'), parent_build2=ref(BASE/'build-r2/RESULT.json'),
        source_members=1599, java_sources=405, native_members_preserved_from262=44,
        native_overrides=[WORKER], phone_operations=0, model_executions=0, signed=False, installed=False)
    receipt = put(ROOT/'PREPARE-RESULT.json', encoded(result))
    print(json.dumps(dict(passed=True, result=receipt, closure=closure)), flush=True)


if __name__ == '__main__': main()
