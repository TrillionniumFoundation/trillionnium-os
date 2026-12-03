"""Explicit public VLM build profile. Historical metadata replay remains separate."""
from pathlib import Path
import hashlib
import importlib.util
import json
import math
import re
import shutil

from verify_mobimind_runtime import _read_regular
from verify_vlm_runtime import _need, _same_json, verify_vlm_worker_dynamic
from test_vlm_runtime_policy import VECTOR

PRIVATE_REPLAY = {'path': 'tests/runtime-pins/d125-installed-runtime-metadata.json',
                  'bytes': 2333,
                  'sha256': '7f652795640171ade2d057c84759948cf4cb1cd7e87079834dee1fb75c5c164e'}
PROFILE = 'public-source-build-v1'
PROOF_SCHEMA = 'hepta.vlm.public-build-proof.v1'


def _sha(raw):
    return hashlib.sha256(raw).hexdigest()


def _raw(path, limit=1048576):
    path = Path(path)
    _need(path.resolve(strict=True) == path, 'public VLM file alias rejected: ' + str(path))
    return _read_regular(path, limit)


def _ref(path, name=None):
    raw = _raw(path, max(1, Path(path).stat().st_size))
    return {'path': name if name is not None else str(path), 'bytes': len(raw), 'sha256': _sha(raw)}


def _json(path):
    return json.loads(_raw(path))


def load_public_contract(root):
    root = Path(root).resolve(strict=True)
    source = root / 'native/vlm-worker'
    legacy_raw = _raw(root / 'native/local-vlm-runtime-pins.json')
    pins = json.loads(legacy_raw)
    _need(pins.get('schema') == 'hepta.local-vlm.worker-packaging.v1'
          and pins.get('worker_build_qualified') is True,
          'historical artifact identity missing')
    historical_raw = _raw(source / 'SOURCE.json')
    _need(_sha(historical_raw) == pins['source_manifest_sha256'],
          'historical source manifest changed')
    historical = json.loads(historical_raw)
    _need(historical.get('schema') == 'hepta.vlm.source.v1'
          and historical.get('runtime') == pins['runtime']
          and historical.get('llama_source_commit') == pins['llama_source_commit']
          and historical.get('geniex_source_commit') == pins['geniex_source_commit']
          and historical['files'].count(PRIVATE_REPLAY) == 1,
          'historical source identity or exact private replay member differs')
    recipe_raw = _raw(source / 'PUBLIC-BUILD-SOURCE.json')
    recipe = json.loads(recipe_raw)
    policy = root / 'tools/test_vlm_runtime_policy.py'
    expected = dict(historical, schema='hepta.vlm.public-build-source.v1',
                    files=[row for row in historical['files'] if row != PRIVATE_REPLAY],
                    historical_manifest={'path': 'SOURCE.json', 'bytes': len(historical_raw),
                                         'sha256': _sha(historical_raw)},
                    historical_replay_only=[PRIVATE_REPLAY],
                    public_policy_runner=_ref(policy, 'tools/test_vlm_runtime_policy.py'))
    _need(_same_json(recipe, expected), 'public source split must preserve every other historical input')
    names = set()
    for row in recipe['files']:
        name = row['path']; rel = Path(name)
        _need(set(row) == {'path', 'bytes', 'sha256'} and type(row['bytes']) is int
              and row['bytes'] > 0 and not rel.is_absolute() and '..' not in rel.parts
              and rel.as_posix() == name and name not in names,
              'unsafe or duplicate public VLM input')
        names.add(name)
        _need(_same_json(_ref(source / rel, name), row), 'public VLM input changed: ' + name)
    _need(_raw(source / 'native/owned-generation.inc') == _raw(root / 'native/owned-generation.inc'),
          'public VLM must preserve the ordinary generation cleanup core')
    member = pins['worker']
    java = _raw(root / 'src/org/trillionnium/hepta/local/VlmPins.java').decode('utf-8')
    _need(re.findall(r'\bWORKER\s*=\s*"([^"]+)"', java) == [member['apk_name']]
          and re.findall(r'\bWORKER_SHA\s*=\s*"([0-9a-f]{64})"', java) == [member['sha256']]
          and re.findall(r'\bWORKER_BYTES\s*=\s*(\d+)L', java) == [str(member['bytes'])],
          'public and Java artifact pins differ')
    public_raw = _raw(root / 'native/local-vlm-public-runtime-pins.json')
    public = json.loads(public_raw)
    expected_public = {'schema': 'hepta.local-vlm.public-worker-packaging.v1',
                       'public_source_manifest_sha256': _sha(recipe_raw),
                       'historical_pins_sha256': _sha(legacy_raw),
                       'worker': member, 'runtime': pins['runtime'], 'proof_schema': PROOF_SCHEMA,
                       'production_runtime_changed': False, 'actual_phone_metadata_replayed': False,
                       'device_authorization_granted': False, 'ordinary_app_qualified': False,
                       'phone_contacted': False}
    _need(_same_json(public, expected_public), 'public VLM profile or claim ceiling differs')
    sdk = {row['name']: row for row in _json(root / 'native/geniex-runtime-pins.json')['files']}
    _need(all(sdk.get(row['name']) == row for row in pins['runtime']), 'public SDK pins differ')
    reference_raw = _raw(source / 'provenance' / pins['reference_build_receipt_name'])
    _need(_sha(reference_raw) == pins['reference_build_receipt_sha256'],
          'historical compiler reference changed')
    return pins, recipe, public, json.loads(reference_raw)


def _policy(root, runtime, recipe):
    path = runtime / 'runtime-policy-host.json'
    value = _json(path)
    expected_keys = {'schema', 'passed', 'source_inputs', 'sources_unchanged', 'policy_input_kind',
                     'declared_vector', 'actual_phone_metadata_replayed', 'runtime_file_io_is_actual_os',
                     'commands', 'result', 'elapsed_seconds', 'phone_contacted', 'model_inference_performed',
                     'device_authorization_granted', 'ordinary_app_qualified', 'fixture_adaptation'}
    _need(set(value) == expected_keys and value['schema'] == 'hepta.vlm.public-runtime-policy-host.v1'
          and value['passed'] is True and value['sources_unchanged'] is True
          and value['policy_input_kind'] == 'declared_c_test_struct_vector'
          and _same_json(value['declared_vector'], VECTOR)
          and value['runtime_file_io_is_actual_os'] is True
          and all(value[key] is False for key in ('actual_phone_metadata_replayed', 'phone_contacted',
                  'model_inference_performed', 'device_authorization_granted', 'ordinary_app_qualified')),
          'public policy proof scope differs from declared vector plus actual host IO')
    paths = [root / 'native/vlm-worker/tests/runtime-pin-test.c', root / 'tools/test_vlm_runtime_policy.py']
    paths += sorted(path for path in (root / 'native/vlm-worker/native').glob('*') if path.is_file())
    expected_sources = [_ref(path, path.relative_to(root).as_posix()) for path in paths]
    _need(_same_json(value['source_inputs'], expected_sources), 'policy test production source closure differs')
    adaptation = value['fixture_adaptation']
    _need(type(adaptation) is dict and set(adaptation) == {'kind', 'original_test', 'literal_before',
           'literal_after', 'generated_test', 'reverse_roundtrip_exact', 'unchanged_production_inputs'}
          and adaptation['kind'] == 'exact_single_temporary_directory_literal'
          and adaptation['literal_before'] == '"/tmp/hepta-vlm-runtime-XXXXXX"'
          and adaptation['reverse_roundtrip_exact'] is True
          and _same_json(adaptation['original_test'], expected_sources[0])
          and _same_json(adaptation['unchanged_production_inputs'], expected_sources[2:]),
          'public temporary path adaptation changed production source or scope')
    old_literal = adaptation['literal_before'].encode('ascii')
    new_literal = adaptation['literal_after'].encode('ascii')
    temporary = json.loads(new_literal)
    _need(type(temporary) is str and Path(temporary).is_absolute()
          and Path(temporary).name == 'hepta-vlm-runtime-XXXXXX'
          and json.dumps(temporary).encode('ascii') == new_literal,
          'public temporary root must remain a single C string literal')
    original = _raw(paths[0])
    _need(original.count(old_literal) == 1 and new_literal not in original,
          'unique original temporary path literal required')
    generated = original.replace(old_literal, new_literal)
    _need(generated.count(new_literal) == 1 and generated.replace(new_literal, old_literal) == original
          and _same_json(adaptation['generated_test'], {'bytes': len(generated), 'sha256': _sha(generated)}),
          'exact generated fixture or whole-source inverse differs')
    result = value['result']
    _need(set(result) == {'schema', 'policy_cases', 'io_cases', 'checks', 'passed',
                         'runtime_real_file_io_verified', 'host_uid', 'host_gid',
                         'phone_contacted', 'model_inference_performed'}
          and result.get('schema') == 'hepta.vlm.runtime-pin-host.v1'
          and result.get('policy_cases') == 17 and type(result['policy_cases']) is int
          and result.get('io_cases') == 12 and type(result['io_cases']) is int
          and type(result.get('checks')) is int and result['checks'] > 29
          and result.get('passed') is True and result.get('runtime_real_file_io_verified') is True
          and result.get('host_uid') == 1000 and type(result['host_uid']) is int
          and result.get('host_gid') == 1000 and type(result['host_gid']) is int
          and result.get('phone_contacted') is False and result.get('model_inference_performed') is False,
          'all 17 policy and 12 real uid1000 IO cases required')
    commands = value['commands']
    _need(type(commands) is list and len(commands) == 2
          and all(set(row) == {'name', 'argv', 'exit_code'} and row['exit_code'] == 0
                  and type(row['exit_code']) is int for row in commands)
          and commands[0]['name'] == 'compile' and commands[1]['name'] == 'run',
          'policy compiler/execution result differs')
    _need(commands[1]['argv'][1:] == list(map(str, VECTOR.values())),
          'policy execution vector differs')
    return _ref(path, path.name)


def _normalized_commands(receipt):
    commands = receipt['commands']
    _need(type(commands) is list and len(commands) == 2
          and all(type(row) is list and all(type(x) is str for x in row) for row in commands),
          'exact native command pair required')
    mappings = [x for x in commands[0] if x.startswith('-ffile-prefix-map=')]
    _need(len(mappings) == 1 and mappings[0].endswith('=hepta-vlm-worker'), 'native prefix map missing')
    source = mappings[0][len('-ffile-prefix-map='):-len('=hepta-vlm-worker')]
    out = str(Path(receipt['worker']['path']).parent)
    sdk_paths = {str(Path(row['path']).parent) for row in receipt['runtime']}
    _need(len(sdk_paths) == 1, 'native SDK root differs within runtime closure')
    sdk = next(iter(sdk_paths)); compiler = str(Path(receipt['compiler_path']).parent)
    for path in (source, out, sdk, compiler):
        _need(Path(path).is_absolute() and '..' not in Path(path).parts, 'absolute compiler input roots required')
    _need(len({source, out, sdk, compiler}) == 4, 'native input/output roots overlap')
    def replace(text):
        for before, after in sorted(((source, '${SOURCE}'), (out, '${OUT}'),
                                     (sdk, '${SDK}'), (compiler, '${BIN}')), key=lambda x: -len(x[0])):
            text = text.replace(before, after)
        return text
    return [[replace(arg) for arg in row] for row in commands]


def _actual_build(root, runtime):
    pins, recipe, public, reference = load_public_contract(root)
    raw = _raw(runtime / 'BUILD-RECEIPT.json')
    receipt = json.loads(raw)
    dynamic = {'commands', 'compiler_path', 'compiler_version', 'source_manifest_sha256', 'runtime',
               'symbol_closure_sha256', 'linked_backend_host_receipt_sha256',
               'vision_init_order_host_receipt_sha256', 'opencl_lifecycle_host_receipt_sha256',
               'worker', 'elapsed_seconds'}
    _need(set(receipt) == set(reference), 'public compiler receipt field membership differs')
    _need(all(_same_json(receipt[key], reference[key]) for key in reference if key not in dynamic),
          'public native compiler, ABI, guard, host counts or claim ceiling differs')
    _need(receipt['source_manifest_sha256'] == public['public_source_manifest_sha256'],
          'public build used a different source manifest')
    _need(type(receipt['elapsed_seconds']) in (int, float) and not isinstance(receipt['elapsed_seconds'], bool)
          and math.isfinite(receipt['elapsed_seconds']) and receipt['elapsed_seconds'] >= 0,
          'invalid compiler elapsed time')
    def version(value):
        directory = str(Path(value['compiler_path']).parent)
        needle = 'InstalledDir: ' + directory + '\n'
        _need(value['compiler_version'].count(needle) == 1, 'compiler version directory does not bind compiler path')
        return value['compiler_version'].replace(needle, 'InstalledDir: ${BIN}\n')
    _need(version(receipt) == version(reference), 'public compiler family differs')
    _need(_same_json(_normalized_commands(receipt), _normalized_commands(reference)),
          'public compiler flags, translation units or link closure differ')
    _need(type(receipt['runtime']) is list and len(receipt['runtime']) == len(pins['runtime'])
          and all(type(row) is dict and set(row) == {'name', 'path', 'bytes', 'sha256'}
                  and Path(row['path']).name == row['name'] for row in receipt['runtime'])
          and _same_json([{key: row[key] for key in ('name', 'bytes', 'sha256')}
                          for row in receipt['runtime']], pins['runtime']),
          'public build SDK bytes differ')
    member = pins['worker']
    _need(set(receipt['worker']) == {'path', 'bytes', 'sha256'}
          and Path(receipt['worker']['path']).name == member['source_name']
          and _same_json({key: receipt['worker'][key] for key in ('bytes', 'sha256')},
                         {key: member[key] for key in ('bytes', 'sha256')}),
          'public build worker identity differs')
    worker = _ref(runtime / member['source_name'], member['source_name'])
    _need(worker['bytes'] == member['bytes'] and worker['sha256'] == member['sha256'],
          'public runtime worker bytes differ')
    _host_regressions(root / 'native/vlm-worker', recipe, runtime, receipt)
    policy = _policy(root, runtime, recipe)
    closure_raw = _raw(runtime / 'SYMBOL-CLOSURE.json', 8 * 1048576)
    _need(_sha(closure_raw) == receipt['symbol_closure_sha256'], 'actual symbol closure bytes differ')
    closure = json.loads(closure_raw)
    _need(set(closure) == {'files', 'unresolved', 'sdk_cpp_unresolved', 'vendor_needed', 'vendor_versioned_symbols'}
          and closure['sdk_cpp_unresolved'] == {}
          and _same_json(closure['vendor_needed'], pins['vendor_needed'])
          and _same_json(closure['vendor_versioned_symbols'], pins['vendor_versioned_symbols']),
          'public actual SDK symbol closure differs')
    inspected = closure['files']
    for row in pins['runtime']:
        if row['name'] != 'libggml-htp-v79.so':
            _need(inspected[row['name']]['sha256'] == row['sha256'], 'inspected SDK identity differs')
    exports = set().union(*(set(row['exports']) for row in inspected.values()))
    unresolved = {name: sorted(set(row['imports']) - exports) for name, row in inspected.items()}
    unresolved = {name: row for name, row in unresolved.items() if row}
    _need(_same_json(unresolved, closure['unresolved']), 'actual undefined symbol census differs')
    vendor = {item.split('@')[0] for item in pins['vendor_versioned_symbols']}
    _need(all(name == 'libggml-opencl.so' and set(symbols).issubset(vendor)
              for name, symbols in unresolved.items()), 'unreviewed unresolved SDK symbol')
    imports = set(inspected[member['source_name']]['imports'])
    _need(set(reference['required_api_imports']).issubset(imports)
          and not imports.intersection({'ggml_backend_load', 'ggml_backend_load_all',
              'ggml_backend_load_all_from_path', 'ggml_backend_register', 'ggml_backend_init_best', 'ggml_backend_cpu_reg'})
          and not any('geniex_' in name for name in imports)
          and any('common_chat_templates_apply' in name for name in imports),
          'actual worker direct API/fallback boundary differs')
    elf = _raw(runtime / 'readelf.stdout').decode('utf-8')
    verify_vlm_worker_dynamic(elf, member)
    _need('AArch64' in elf and 'PIE' in elf, 'actual Android PIE/architecture proof differs')
    disassembly = _raw(runtime / 'disassembly.stdout', 8 * 1048576).decode('utf-8')
    owners = {}; owner = None
    for line in disassembly.splitlines():
        match = re.search(r'<([^>]+)>:$', line)
        if match:
            owner = match.group(1)
        if re.search(r'\bsha256(?:h2|h|su0|su1)\b', line):
            owners[owner] = owners.get(owner, 0) + 1
    _need(_same_json(owners, receipt['sha2_instruction_owners'])
          and sum(owners.values()) >= 4
          and all(name and name.startswith('hepta_sha256_armv8_blocks') for name in owners),
          'actual SHA2 target-only instruction proof differs')
    artifacts = ['BUILD-RECEIPT.json', member['source_name'], 'SYMBOL-CLOSURE.json',
                 'readelf.stdout', 'disassembly.stdout', 'runtime-policy-host.json',
                 'linked-backends-host/RESULT.json', 'vision-init-order-host/RESULT.json',
                 'opencl-lifecycle-host/RESULT.json']
    proof = {'schema': PROOF_SCHEMA, 'profile': PROFILE,
             'public_source_manifest_sha256': public['public_source_manifest_sha256'],
             'historical_source_manifest_sha256': pins['source_manifest_sha256'],
             'public_pins_sha256': _sha(_raw(root / 'native/local-vlm-public-runtime-pins.json')),
             'public_verifier_sha256': _sha(_raw(root / 'tools/vlm_public_provenance.py')),
             'frozen_native_builder_sha256': next(row['sha256'] for row in recipe['files']
                                                 if row['path'] == 'tools/build_android.py'),
             'artifacts': [_ref(runtime / name, name) for name in artifacts],
             'runtime': pins['runtime'], 'worker': member,
             'runtime_policy_input_kind': 'declared_c_test_struct_vector',
             'runtime_policy_cases': 17, 'actual_runtime_io_cases': 12,
             'historical_private_metadata_replayed': False, 'device_authorization_granted': False,
             'phone_contacted': False, 'model_inference_performed': False,
             'ordinary_app_qualified': False, 'vendor_opencl_namespace_verified': False,
             'preserved_native_recipe_files_verified': len(recipe['files']),
             'native_worker_identity_unchanged': True, 'java_worker_artifact_pins_match': True}
    return pins, proof


def verify_public_vlm_runtime(root, runtime_dir):
    root = Path(root).resolve(strict=True); runtime = Path(runtime_dir).resolve(strict=True)
    pins, expected = _actual_build(root, runtime)
    raw = _raw(runtime / 'PUBLIC-BUILD-PROOF.json')
    _need(_same_json(json.loads(raw), expected), 'public build proof is not this exact source/runtime closure')
    member = pins['worker']
    return {member['apk_name']: {**member, 'path': runtime / member['source_name'],
            'provenance': 'explicit_public_source_build_same_native_identity',
            'build_receipt_sha256': next(row['sha256'] for row in expected['artifacts']
                                         if row['path'] == 'BUILD-RECEIPT.json'),
            'source_manifest_sha256': expected['public_source_manifest_sha256'],
            'public_build_proof_sha256': _sha(raw), 'private_metadata_replayed': False}}


def build_public_vlm(root, ndk, sdk_libs, output, policy_receipt):
    root = Path(root).resolve(strict=True); output = Path(output).resolve()
    _need(not output.exists() and output != root and root not in output.parents,
          'fresh public build output outside source required')
    pins, recipe, public, reference = load_public_contract(root)
    source = root / 'native/vlm-worker'
    stage = output.with_name(output.name + '-public-source')
    _need(not stage.exists(), 'fresh isolated public source stage required')
    stage.mkdir(parents=True, mode=0o700)
    for row in recipe['files']:
        target = stage / row['path']; target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(_raw(source / row['path'], row['bytes']))
    (stage / 'SOURCE.json').write_bytes(_raw(source / 'PUBLIC-BUILD-SOURCE.json'))
    spec = importlib.util.spec_from_file_location('hepta_frozen_public_vlm_build', source / 'tools/build_android.py')
    module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
    module.build(stage, Path(ndk), Path(sdk_libs) / 'llama_cpp', output)
    (output / 'runtime-policy-host.json').write_bytes(_raw(Path(policy_receipt).resolve(strict=True)))
    after = load_public_contract(root)
    _need(_same_json([pins, recipe, public, reference], list(after)), 'public source changed during build')
    _, proof = _actual_build(root, output)
    (output / 'PUBLIC-BUILD-PROOF.json').write_text(json.dumps(proof, indent=2) + '\n')
    verify_public_vlm_runtime(root, output)
    return proof


def _host_regressions(source, recipe, runtime, reference_data):
    host_raw=_read_regular(runtime/'linked-backends-host/RESULT.json',131072)
    _need(_sha(host_raw)==reference_data.get('linked_backend_host_receipt_sha256'),
          'VLM public actual linked backend regression receipt differs')
    host=json.loads(host_raw)
    _need(host.get('schema')=='hepta.vlm.linked-backend-host-run.v1' and host.get('passed') is True
          and host.get('sources_unchanged') is True and host.get('phone_contacted') is False
          and host.get('model_inference_performed') is False
          and _same_json(host.get('result'),{'schema':'hepta.vlm.linked-backend-host.v1','checks':23,
              'rejection_cases':13,'passed':True,'plugin_init_absent':True,
              'phone_contacted':False,'model_inference_performed':False}),
          'VLM public actual linked backend regression scope differs')
    host_sources={'native/linked-backends.h','native/vlm-worker.cpp','tests/linked-backends-fixture.cpp',
        'tests/linked-backends-test.cpp','vendor/llama/ggml-backend.h','tools/test_linked_backends.py'}
    _need(type(host.get('sources')) is dict and set(host['sources'])==host_sources,
          'VLM linked backend regression input membership differs')
    recipe_sources={row['path']:row for row in recipe['files']}
    _need(all(_same_json({k:host['sources'][name].get(k) for k in ('bytes','sha256')},
                        {k:recipe_sources[name][k] for k in ('bytes','sha256')}) for name in host_sources),
          'VLM linked backend regression source identity differs')
    order_raw=_read_regular(runtime/'vision-init-order-host/RESULT.json',131072)
    _need(_sha(order_raw)==reference_data.get('vision_init_order_host_receipt_sha256'),
          'VLM public actual vision initialization regression receipt differs')
    order=json.loads(order_raw)
    _need(order.get('schema')=='hepta.vlm.vision-init-order-host-run.v1' and order.get('passed') is True
          and order.get('sources_unchanged') is True and order.get('phone_contacted') is False
          and order.get('model_inference_performed') is False and order.get('opencl_backend_executed') is False
          and _same_json(order.get('result'),{'schema':'hepta.vlm.vision-init-order-host.v1',
              'passed':True,'cases':5,'checks':23,'production_statements_executed':True,
              'early_metric_control_rejected':True,'phone_contacted':False,'model_inference_performed':False})
          and _same_json(order.get('extraction',{}).get('actual_source_order'),['init','guard','metric']),
          'VLM public actual vision initialization regression scope differs')
    order_sources={'native/vlm-worker.cpp','tests/vision-init-order-fixture.cpp','tools/test_vision_init_order.py'}
    order_sources.update(name for name in recipe_sources if name.startswith('vendor/llama/')
                         and name.count('/')==2 and name.endswith('.h'))
    _need(type(order.get('sources')) is dict and set(order['sources'])==order_sources,
          'VLM vision initialization regression input membership differs')
    _need(all(type(order['sources'][name]) is dict and
              _same_json({k:order['sources'][name].get(k) for k in ('bytes','sha256')},
                         {k:recipe_sources[name][k] for k in ('bytes','sha256')}) for name in order_sources),
          'VLM vision initialization regression source identity differs')
    lifecycle_raw=_read_regular(runtime/'opencl-lifecycle-host/RESULT.json',131072)
    _need(_sha(lifecycle_raw)==reference_data.get('opencl_lifecycle_host_receipt_sha256'),
          'VLM OpenCL lifecycle regression receipt differs')
    lifecycle=json.loads(lifecycle_raw)
    _need(lifecycle.get('schema')=='hepta.vlm.opencl-lifecycle-host-run.v1'
          and lifecycle.get('passed') is True and lifecycle.get('sources_unchanged') is True
          and lifecycle.get('phone_contacted') is False and lifecycle.get('model_inference_performed') is False
          and lifecycle.get('opencl_backend_executed') is False
          and _same_json(lifecycle.get('result'),{'schema':'hepta.vlm.opencl-lifecycle-host.v1',
              'passed':True,'cases':13,'checks':169,'actual_resources_executed':True,
              'actual_initialization_executed':True,'old_model_first_control_rejected':True,
              'phone_contacted':False,'opencl_executed':False,'model_inference_performed':False}),
          'VLM OpenCL lifecycle regression scope differs')
    lifecycle_sources={'native/vlm-worker.cpp','tests/opencl-lifecycle-fixture.cpp','tools/test_opencl_lifecycle.py'}
    lifecycle_sources.update(name for name in recipe_sources if name.startswith('vendor/llama/')
                             and name.count('/')==2 and name.endswith('.h'))
    _need(type(lifecycle.get('sources')) is dict and set(lifecycle['sources'])==lifecycle_sources,
          'VLM OpenCL lifecycle input membership differs')
    _need(all(type(lifecycle['sources'][name]) is dict and
              _same_json({k:lifecycle['sources'][name].get(k) for k in ('bytes','sha256')},
                         {k:recipe_sources[name][k] for k in ('bytes','sha256')}) for name in lifecycle_sources),
          'VLM OpenCL lifecycle source identity differs')
