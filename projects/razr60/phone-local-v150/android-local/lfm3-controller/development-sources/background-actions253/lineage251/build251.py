#!/usr/bin/env python3
"""Build unsigned251 from complete frozen250 and the exact reviewed Back, monitor and local tools closure.
Replace only the bound text worker; preserve other43 native members, models, resources and dependency DEX. No phone or signing.
"""
import argparse, copy, hashlib, importlib.util, json, os, re, shutil, stat
import subprocess, sys, time, traceback, zipfile
from pathlib import Path
sys.dont_write_bytecode = True
STAGE = Path('/home/qq/hepta-ede0-final226-unified-staging-r1')
BASE = Path('/home/qq/hepta-2817368e-integrated250-r1/build-r1')
VERSION = '0.251.0-geniex013-bg-actions'
PINS = {'RESULT.json': [72357, 'c273f5dd7c76bc5b05a9a4ba39fcba85bd7054199d9c3e1205259b40dad727d5'], 'SOURCE-MANIFEST.json': [225260, 'a3f7556171061b7fac88983142a72d46045fb40b6c6ee0da2937de6c1a06076c'], 'compiled-app.jar': [5202685, 'c1c63691096bfc682a0f8e8a39e5041a61671b871ecceccc468cab6e417d487e'], 'hepta-local-0.250.0-geniex013-bg-actions-unsigned.apk': [48034431, 'f7810f92d987487655b44df6cb9aa7b323a3891d7f5cd0022ad0d9c60a9ed672']}
DEPENDENCIES_SHA = '7ba0441f8ed07ce1db455464afe50aa2f4ce65f3dceed0827d167b9b72f4f5d5'
PATCHES = {'native/generate_adapter.py': {'bytes': 16232, 'sha256': 'cba9848d16193fc72b4920814ba556edcd130cba8750eb847fd82c694c1c4864', 'before_sha256': '193f456be973f7070d50435b6ccd4da727596a5814e0677b3721b73365ef1319'}, 'native/lfm3-tools.inc': {'bytes': 13411, 'sha256': '41ded09a184602df735d2d048391e30e94918f65014742bb3d4e410fef822202', 'before_sha256': None}, 'native/lfm_tools_adapter.py': {'bytes': 2653, 'sha256': '784c5538534e14314555d7d8e303f6ec1866cf3687745964976a970f3441da42', 'before_sha256': None}, 'native/local-text-runtime-pins.json': {'bytes': 7878, 'sha256': '7f2da44bfa58f518276d8a896db4680374cd8f8bc0901765f630b0e80b1abc46', 'before_sha256': 'bad0a4469f92c7f363434ed4b96759b89a5ad76318b9cff74665c14cbb26dac0'}, 'native/prompt-evidence.inc': {'bytes': 6092, 'sha256': 'a582d33ab80f90c12f6e932c3d212a738460861f2fd53e6c3700e5478994d5cd', 'before_sha256': 'da4ecdb135d21df6e36052af8291e00bdf753d0cda52de170d253d3ed4656d19'}, 'provenance/lfm3-tools251/NATIVE-BUILD.json': {'bytes': 21430, 'sha256': 'b83863973609f82c73ce7e255dc8f0fd6a95a50ec6e3c16c95d210941084e56d', 'before_sha256': None}, 'src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java': {'bytes': 291015, 'sha256': '47faaf0cb7a649c4b190e41f7ead5c390f2401a7ec478e4c11425d52b2b30d4a', 'before_sha256': 'e2603de0057b8e801ba34f7f040a393920ef717aed44ee610dae7ff05ab4e5c6'}, 'src/org/trillionnium/hepta/background/GeneralAppBackPreparation.java': {'bytes': 6947, 'sha256': 'd1a708c5d016c35a0d989b7151f1cfeed2873c0185636326f76dba6d4662f58e', 'before_sha256': None}, 'src/org/trillionnium/hepta/background/ProfileTaskPolicy.java': {'bytes': 30496, 'sha256': '9f2d4f29f87a10f149dda9a85c50dca5ac607c1ce1957a61f3882d7b10e44622', 'before_sha256': '34ed610bf6f103dd38d5f65c47077346245cce726b05019fded212bf50da38a1'}, 'src/org/trillionnium/hepta/background/PublicOwnGroupScreenLease.java': {'bytes': 12469, 'sha256': '716cd40f725f2e1914566a36a2b47ba42ffe28bf695627edc1ca1dff68d69795', 'before_sha256': 'c3f29dccb0c3d43d15bb04820b54397af5b8dae8069e5befd9ff5f9608f7cda3'}, 'src/org/trillionnium/hepta/background/PublicProfileReadGate.java': {'bytes': 4128, 'sha256': '55090d22e92e3516b242b5b8d89d07e9c17de46756efe92f6fbc2928133a0c98', 'before_sha256': 'c882f608c7fc0b757d3183ff928caf1e0d89c8e98cb926a2adace97759767435'}, 'src/org/trillionnium/hepta/background/WindowInfosCapture.java': {'bytes': 20243, 'sha256': '2463007f826571393b17243b53030990df8403f790d028a8cd116ac54da6b85d', 'before_sha256': 'c1db0787253d8d2692e3c012195935132806af62096179b3a32dd29e1e0b5088'}, 'src/org/trillionnium/hepta/local/DecisionGrammar.java': {'bytes': 64759, 'sha256': 'c56c885b6f15415d82c2cdd356917e6455a5226ff5e3c5d7655903afcff8a1aa', 'before_sha256': 'f9890681e8b85e6c4ec535fef093af6daa8e4ebe2c44b794adf253fc6497cd8e'}, 'src/org/trillionnium/hepta/local/GeneralAppActionHistory.java': {'bytes': 11313, 'sha256': '7ccbc9ef720231e1e8e31a6389abb41086ad6bd6afda4b90419c2c3646b92102', 'before_sha256': '4d493445ad883e74745d5003fbd7e7978775c3065943997039fa46bd6ecd5f1c'}, 'src/org/trillionnium/hepta/local/GeneralAppObservation.java': {'bytes': 71045, 'sha256': '88d6e3486a9e64febfcc276af2ce4e219ffb0a6eee307f6bea49f4111302a137', 'before_sha256': '3aeaf61141bc2809fad6133a7443d96e1fb58dd4fa8efe07d572f04b770ace45'}, 'src/org/trillionnium/hepta/local/GeneralAppSession.java': {'bytes': 57041, 'sha256': '4552f16b68a780ba64393b01f8892d9963a60218e3364d4ee8c7fc3fef918924', 'before_sha256': '92fb1cdb8f63c791f154a4b81005363433867244989b16c6fe54f7398261c2ee'}, 'src/org/trillionnium/hepta/local/GeneralLfmToolProtocol.java': {'bytes': 22780, 'sha256': '6932a7769331e3788b3cbd22c3fdeb8e4365908d5876c02fc02a1838a02a85ec', 'before_sha256': None}, 'src/org/trillionnium/hepta/local/LocalModelEngine.java': {'bytes': 117292, 'sha256': '71325d471044e5f0aabbc88ef26c038f4da1e1e03186f366846c0e4f41606878', 'before_sha256': '3a8ca53ec387587cb435204b1ba2877358df6738da35ba94005ceee8bdfb9784'}}
ALLOWED_CHANGED_FAMILIES = ['org/trillionnium/hepta/background/BackgroundDisplayBroker', 'org/trillionnium/hepta/background/GeneralAppBackPreparation', 'org/trillionnium/hepta/background/ProfileTaskPolicy', 'org/trillionnium/hepta/background/PublicOwnGroupScreenLease', 'org/trillionnium/hepta/background/PublicProfileReadGate', 'org/trillionnium/hepta/background/WindowInfosCapture', 'org/trillionnium/hepta/local/DecisionGrammar', 'org/trillionnium/hepta/local/GeneralAppActionHistory', 'org/trillionnium/hepta/local/GeneralAppObservation', 'org/trillionnium/hepta/local/GeneralAppSession', 'org/trillionnium/hepta/local/GeneralLfmToolProtocol', 'org/trillionnium/hepta/local/LocalModelEngine']
CANDIDATE_MANIFEST_BYTES = 7137
CANDIDATE_MANIFEST_SHA256 = '2a609f49dfbcaf846599f37661d288d623a39603755757f86cc915f317b56b44'
SOURCE_BOUNDARIES_PIN = [61125, 'f3778d8e7be317c3477f80250675c38322f29e0100737fe6dcf12abb391cb48a']
NATIVE_INVENTORY_SHA256 = 'ad76d6f90565235f59326e2e2a71f52ac6fece7b48f1ab0247016b6904e8349f'
NATIVE_CHANGE_PIN = [786, '8b3ac42613f1cc5c8448e38c538913bec596c8e0cb968317a701b43902d28d47']



def need(ok, reason):
    if not ok:
        raise RuntimeError(reason)

def digest(raw):
    return hashlib.sha256(raw).hexdigest()

def raw_file(path):
    path = Path(path)
    need(path.is_absolute() and path.resolve() == path, 'absolute nonsymlink file required')
    before = path.lstat()
    need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1, 'regular single-link file required')
    raw = path.read_bytes()
    after = path.lstat()
    need(all((getattr(before, k) == getattr(after, k) for k in ('st_dev', 'st_ino', 'st_size', 'st_mtime_ns', 'st_ctime_ns'))) and len(raw) == after.st_size, 'input changed while reading')
    return raw

def reference(path):
    raw = raw_file(path)
    return dict(path=str(path), bytes=len(raw), sha256=digest(raw))

def checked(path, expected):
    raw = raw_file(path)
    need((len(raw), digest(raw)) == tuple(expected), 'pinned input differs: ' + str(path))
    return raw

def put(path, value):
    """Publish one complete create-only receipt, never a separate success marker."""
    path = Path(path)
    payload = (json.dumps(value, ensure_ascii=False, indent=2, sort_keys=True) + "\n").encode()
    tmp = path.with_suffix(".tmp")
    own_link = False
    own_tmp = False
    try:
        with tmp.open("xb") as out:
            own_tmp = True
            out.write(payload)
            out.flush()
            os.fsync(out.fileno())
        need(tmp.read_bytes() == payload, "Receipt read-back differs")
        os.link(tmp, path)
        own_link = True
        dfd = os.open(path.parent, os.O_RDONLY | os.O_DIRECTORY)
        try:
            os.fsync(dfd)
        finally:
            os.close(dfd)
    except BaseException:
        if own_link and path.exists() and tmp.exists() and os.path.samefile(path, tmp):
            path.unlink()
        raise
    finally:
        if own_tmp and tmp.exists():
            tmp.unlink()
    return reference(path)

def source_map(root):
    result = {}
    for path in sorted(root.rglob('*')):
        need(not path.is_symlink(), 'source symlink is forbidden')
        if path.is_file():
            result[path.relative_to(root).as_posix()] = digest(raw_file(path))
        else:
            need(path.is_dir(), 'special source object is forbidden')
    return result

def signature_member(name):
    upper = name.upper()
    return upper == 'META-INF/MANIFEST.MF' or (upper.startswith('META-INF/') and (upper.endswith(('.SF', '.RSA', '.DSA', '.EC')) or upper.split('/')[-1].startswith('SIG-')))

def zip_map(path):
    result = {}
    with zipfile.ZipFile(path) as archive:
        for info in archive.infolist():
            need(info.filename not in result and (not info.is_dir()), 'duplicate/directory archive member')
            raw = archive.read(info)
            result[info.filename] = dict(bytes=len(raw), sha256=digest(raw))
    return result

def verify_session_routing_change(source,jar,report):
    """Reverse every exact reviewed251 delta, then execute frozen250 guards."""
    boundary=Path(__file__).resolve().parent/'SOURCE-BOUNDARIES.json'
    value=json.loads(checked(boundary,SOURCE_BOUNDARIES_PIN))
    need(value.get('schema')=='hepta251.exact-combined-source-boundaries.v1'
         and value.get('base_version')==250 and value.get('version_code')==251,
         'Frozen250 exact combined source boundaries required')
    rows=value['files']
    need(len(rows)==len(PATCHES) and {row['relative'] for row in rows}==set(PATCHES),
         'Every declared251 source patch needs one bound inverse')
    restored={}
    for row in rows:
        rel=row['relative'];pin=PATCHES[rel]
        after=raw_file(source/rel).decode('utf-8')
        need(digest(after.encode())==row['after_sha256']==pin['sha256'],
             'Exact reviewed251 source required: '+rel)
        if pin['before_sha256'] is None:
            need(row['before_sha256'] is None and row.get('new_source') is True
                 and not (BASE/'source'/rel).exists() and row['exact_line_replacements']==[],
                 'New source may not replace an undeclared existing file: '+rel)
            restored[rel]=None
            continue
        before=raw_file(BASE/'source'/rel).decode('utf-8')
        need(digest(before.encode())==row['before_sha256']==pin['before_sha256'],
             'Frozen250 preimage required: '+rel)
        changes=row['exact_line_replacements']
        need(changes and len(changes)<=128,'Bounded reviewed line replacements required')
        lines=after.splitlines(keepends=True);last=len(lines)+1
        for change in reversed(changes):
            start,end=change['after_lines']
            need(isinstance(start,int) and isinstance(end,int) and 0<=start<=end<last
                 and ''.join(lines[start:end])==change['after'],
                 'Exact reversed251 source slice differs: '+rel)
            lines[start:end]=change['before'].splitlines(keepends=True);last=start
        need(''.join(lines)==before,'Undeclared251 source change after full reversal: '+rel)
        restored[rel]=digest(before.encode())
    prior_builder=Path('/home/qq/hepta-2817368e-integrated250-r1/build250.py')
    checked(prior_builder,(31482,'4afb5314940f76631015742b2be4fe50edc349bea438d0c7270f85cf4bace082'))
    prior_boundary=prior_builder.parent/'SOURCE-BOUNDARIES.json'
    checked(prior_boundary,(12810,'9b86f0f445957db7328bd5243bab9ea8672898195cb6c2f6d4bf5e622d9e0131'))
    spec=importlib.util.spec_from_file_location('frozen250_source_guard',prior_builder)
    prior_module=importlib.util.module_from_spec(spec);spec.loader.exec_module(prior_module)
    need(prior_module.BASE==Path('/home/qq/hepta-2817368e-integrated249-r1/build-r1')
         and prior_module.SOURCE_BOUNDARIES_PIN==[12810,'9b86f0f445957db7328bd5243bab9ea8672898195cb6c2f6d4bf5e622d9e0131'],
         'Original250 source guard provenance required')
    inherited={}
    prior_module.verify_session_routing_change(BASE/'source',BASE/'compiled-app.jar',inherited)
    need(inherited['back250_exact_reversal_restores249'] is True
         and inherited['inherited249_and248_guards_unchanged_and_executed'] is True,
         'Frozen250 Back and inherited249/248 guards must execute unchanged')
    report.update(source_boundaries=reference(boundary),all251_exact_source_reversal_restores250=True,
        combined251_reversal_sha256=restored,inherited250_guard=inherited,
        inherited250_builder=reference(prior_builder),inherited250_source_boundaries=reference(prior_boundary),
        inherited_history_builder=inherited['inherited_history_builder'],
        inherited_history_source_boundaries=inherited['inherited_history_source_boundaries'],
        inherited_mobi_builder=inherited['inherited_mobi_builder'],
        inherited_mobi_source_boundaries=inherited['inherited_mobi_source_boundaries'],
        inherited250_249_248_guards_unchanged_and_executed=True)



def class_family(name):
    need(name.endswith('.class'), 'unexpected JAR member')
    return name[:-6].split('$', 1)[0]

def compiler_dependencies():
    raw = raw_file(STAGE / 'PUBLIC-DEPENDENCIES.json')
    need(digest(raw) == DEPENDENCIES_SHA, 'existing compiler dependency list changed')
    value = json.loads(raw)
    deps = []
    tools = {}
    for item in value['compiler_dependencies']:
        path = STAGE / item['path']
        need(path.parent == STAGE / 'compiler-dependencies', 'unexpected dependency path')
        checked(path, (item['bytes'], item['sha256']))
        deps.append(path)
    for name, item in value['external_tools'].items():
        path = Path(item['path'])
        checked(path, (item['bytes'], item['sha256']))
        tools[name] = path
    need(set(tools) == {'java', 'javac', 'aapt2', 'd8', 'zipalign', 'bwrap'}, 'compiler family differs')
    return (deps, tools)

def isolate(args, tools):
    here = Path(__file__).resolve()
    work = here.parent
    toolroot = tools['java'].parents[2]
    need(not args.output.exists(), 'output already exists; preserve it')
    env = dict(PATH='/usr/bin:/bin', LANG='C.UTF-8', LC_ALL='C.UTF-8', HEPTA_PUBLIC_REBUILD_PARENT_NETNS=os.readlink('/proc/self/ns/net'))
    cmd = [str(tools['bwrap']), '--die-with-parent', '--unshare-net', '--ro-bind', '/', '/', '--tmpfs', '/home/qq', '--tmpfs', '/tmp', '--dir', str(toolroot.parent), '--ro-bind', str(toolroot), str(toolroot), '--dir', str(STAGE), '--dir', str(BASE.parent), '--ro-bind', str(BASE), str(BASE), '--ro-bind', str(BASE.parent/'build250.py'), str(BASE.parent/'build250.py'), '--ro-bind', str(BASE.parent/'SOURCE-BOUNDARIES.json'), str(BASE.parent/'SOURCE-BOUNDARIES.json'), '--dir', '/home/qq/hepta-2817368e-integrated249-r1', '--ro-bind', '/home/qq/hepta-2817368e-integrated249-r1/build-r1', '/home/qq/hepta-2817368e-integrated249-r1/build-r1', '--ro-bind', '/home/qq/hepta-2817368e-integrated249-r1/build249.py', '/home/qq/hepta-2817368e-integrated249-r1/build249.py', '--ro-bind', '/home/qq/hepta-2817368e-integrated249-r1/SOURCE-BOUNDARIES.json', '/home/qq/hepta-2817368e-integrated249-r1/SOURCE-BOUNDARIES.json', '--dir', '/home/qq/hepta-2817368e-integrated248-r2', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/build-r1', '/home/qq/hepta-2817368e-integrated248-r2/build-r1', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/build248.py', '/home/qq/hepta-2817368e-integrated248-r2/build248.py', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/SOURCE-BOUNDARIES.json', '/home/qq/hepta-2817368e-integrated248-r2/SOURCE-BOUNDARIES.json', '--dir', '/home/qq/hepta-2817368e-integrated247-r3', '--ro-bind', '/home/qq/hepta-2817368e-integrated247-r3/build-r1', '/home/qq/hepta-2817368e-integrated247-r3/build-r1', '--ro-bind', str(STAGE / 'compiler-dependencies'), str(STAGE / 'compiler-dependencies'), '--ro-bind', str(STAGE / 'PUBLIC-DEPENDENCIES.json'), str(STAGE / 'PUBLIC-DEPENDENCIES.json'), '--dir', str(work.parent), '--bind', str(work), str(work), '--dev', '/dev', '--proc', '/proc', '--chdir', str(work), '--', '/usr/bin/python3', '-I', '-B', str(here), '--inside', '--patch-directory', str(args.patch_directory), '--output', str(args.output)]
    return subprocess.call(cmd, env=env)

def native_baseline(baseline_result, report):
    """Admit exactly the reviewed text worker; retain the other43 frozen250 members."""
    inventory=baseline_result['native_payload_inventory']
    need(len(inventory)==44 and digest(json.dumps(inventory,sort_keys=True,separators=(',',':')).encode())==NATIVE_INVENTORY_SHA256,
         'Complete frozen250 native inventory required')
    work=Path(__file__).resolve().parent
    change_path=work/'NATIVE-CHANGE.json'
    change=json.loads(checked(change_path,NATIVE_CHANGE_PIN))
    member='lib/arm64-v8a/libhepta_local_runner.so'
    need(change.get('schema')=='hepta251.exact-one-native-worker-change.v1'
         and change['member']==member and change['before']==inventory[member]
         and change['unchanged_native_members']==43,'Exact single text-worker change required')
    payload_path=work/'native-r1/libhepta_local_runner.so'
    payload=checked(payload_path,(change['after']['bytes'],change['after']['sha256']))
    need(payload[:6]==b'\x7fELF\x02\x01' and int.from_bytes(payload[16:18],'little')==3
         and int.from_bytes(payload[18:20],'little')==183,'Reviewed AArch64 PIE worker required')
    producer_path=work/'native-r1/PRODUCER-RESULT.json'
    producer=json.loads(checked(producer_path,(change['producer']['bytes'],change['producer']['sha256'])))
    need(producer.get('passed') is True and producer.get('phone_operations')==0
         and producer.get('model_inference_performed') is False and producer.get('android_executed') is False
         and producer['worker']['bytes']==len(payload) and producer['worker']['sha256']==digest(payload)
         and all(step['exit_code']==0 for step in producer['steps']), 'Bound successful HOST native producer required')
    need(producer['native_compile_API']==31 and producer['previous_native_compile_API']==30
         and producer['scoped_device_API']==36 and producer['runpath']==['$ORIGIN']
         and producer['native_dependencies']==['libgeniex.so','libllama.so','libggml-base.so','libdl.so','libm.so','libc.so']
         and producer['load_alignments'] and all(value>=16384 for value in producer['load_alignments']),
         'Original dependencies, 16KiB pages and explicit API31 phone36 scope required')
    refs=[reference(BASE/'hepta-local-0.250.0-geniex013-bg-actions-unsigned.apk'),
          reference(change_path),reference(payload_path),reference(producer_path)]
    report.update(native_payload_unchanged=False,changed_native_members=[member],model_pins_unchanged=True,
        native_worker_reused_from_frozen250=False,reviewed_native_worker=reference(payload_path),
        native_producer=reference(producer_path),native_change=reference(change_path),
        native_compile_API=31,previous_native_compile_API=30,scoped_device_API=36,
        native_payload_execution_performed=False,other_43_native_members_required_identical=True)
    return {member:payload},refs

def verify_native_source_closure(source,report):
    pin_path=source/'native/local-text-runtime-pins.json'
    pin=json.loads(raw_file(pin_path)); worker=report['reviewed_native_worker']
    need(pin['worker']['bytes']==worker['bytes'] and pin['worker']['sha256']==worker['sha256']
         and pin['worker']['apk_name']=='libhepta_local_runner.so'
         and pin['native_compile_API']==31 and pin['previous_native_compile_API']==30
         and pin['scoped_device_API']==36 and pin['vendor_SDK_libraries_changed_from_250'] is False,
         'Actual packaged worker source pin required')
    for row in pin['source_files']:
        rel=Path(row['path']);need(not rel.is_absolute() and '..' not in rel.parts,'Safe native source relative path required')
        checked(source/rel,(row['bytes'],row['sha256']))
    receipt=pin['native_build_receipt'];rel=Path(receipt['path'])
    need(rel.as_posix()=='provenance/lfm3-tools251/NATIVE-BUILD.json','Exact public source provenance required')
    checked(source/rel,(receipt['bytes'],receipt['sha256']))
    need((receipt['bytes'],receipt['sha256'])==(report['native_producer']['bytes'],report['native_producer']['sha256']),
         'Packaged source provenance must match bound producer')
    report.update(native_source_closure_verified=True,native_source_file_count=len(pin['source_files']),
                  native_source_pin=reference(pin_path),native_source_provenance=reference(source/rel))


def build(args, deps, tools, report):
    baseline_result = json.loads(checked(BASE / 'RESULT.json', PINS['RESULT.json']))
    need(baseline_result.get('schema') == 'hepta250.complete-source-build.v1' and baseline_result.get('passed') is True and (baseline_result.get('version_code') == 250) and (baseline_result.get('java_sources') == 388) and (baseline_result.get('java_classes') == 1758), 'actual completed250 donor receipt required')
    original = json.loads(checked(BASE / 'SOURCE-MANIFEST.json', PINS['SOURCE-MANIFEST.json']))
    need(len(original) == 1522 and source_map(BASE / 'source') == original, 'complete frozen250 source tree differs')
    donor = BASE / 'hepta-local-0.250.0-geniex013-bg-actions-unsigned.apk'
    checked(donor, PINS[donor.name])
    checked(BASE / 'compiled-app.jar', PINS['compiled-app.jar'])
    native_overrides, native_before = native_baseline(baseline_result, report)
    expected_patches = {name: value['sha256'] for name, value in PATCHES.items()}
    need(source_map(args.patch_directory) == expected_patches, 'complete frozen patch set differs')
    for name, pin in PATCHES.items():
        need(original.get(name) == pin['before_sha256'], 'reviewed source preimage differs: ' + name)
        checked(args.patch_directory / name, (pin['bytes'], pin['sha256']))
    added_sources = sorted((name for name, pin in PATCHES.items() if pin['before_sha256'] is None))
    expected_source_changes = sorted(['AndroidManifest.xml', *PATCHES])
    out = args.output
    source = out / 'source'
    source.mkdir()
    for name in original:
        path = Path(name)
        need(not path.is_absolute() and '..' not in path.parts, 'unsafe source name')
        target = source / path
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(BASE / 'source' / path, target)
    for name, pin in PATCHES.items():
        (source / name).parent.mkdir(parents=True, exist_ok=True)
        (source / name).write_bytes(checked(args.patch_directory / name, (pin['bytes'], pin['sha256'])))
    manifest = raw_file(source / 'AndroidManifest.xml').decode('utf-8')
    need(manifest.count('android:versionCode="250"') == 1 and manifest.count('android:versionName="0.250.0-geniex013-bg-actions"') == 1, 'exact frozen250 Manifest version attributes required')
    manifest = manifest.replace('android:versionCode="250"', 'android:versionCode="251"', 1)
    manifest = manifest.replace('android:versionName="0.250.0-geniex013-bg-actions"', 'android:versionName="0.251.0-geniex013-bg-actions"', 1)
    (source / 'AndroidManifest.xml').write_bytes(manifest.encode('utf-8'))
    current = source_map(source)
    expected_current = dict(original)
    expected_current.update(expected_patches)
    expected_current['AndroidManifest.xml'] = digest(manifest.encode('utf-8'))
    need(current == expected_current, 'complete source map differs from fixed baseline and exact patches')
    changes = sorted((n for n in set(original) | set(current) if original.get(n) != current.get(n)))
    need(set(current) == set(original) | set(added_sources) and changes == expected_source_changes, 'only declared reviewed source patches and Android version attributes may change')
    put(out / 'SOURCE-MANIFEST.json', current)
    need(json.loads(raw_file(out / 'SOURCE-MANIFEST.json')) == expected_current, 'written complete source manifest differs')
    report.update(source_changes=changes, added_sources=added_sources, patches=[reference(args.patch_directory / name) for name in sorted(PATCHES)], source_manifest=reference(out / 'SOURCE-MANIFEST.json'), baseline_source_manifest=reference(BASE / 'SOURCE-MANIFEST.json'))
    env = dict(PATH='/usr/bin:/bin', LANG='C.UTF-8', LC_ALL='C.UTF-8', TMPDIR=str(out / 'tmp'))

    def run(label, argv):
        argv = list(map(str, argv))
        result = subprocess.run(argv, env=env, stdin=subprocess.DEVNULL, capture_output=True, timeout=300)
        (out / (label + '.stdout')).write_bytes(result.stdout)
        (out / (label + '.stderr')).write_bytes(result.stderr)
        report['steps'].append(dict(label=label, argv=argv, exit_code=result.returncode))
        need(result.returncode == 0, 'build command failed: ' + label)
        print(json.dumps(dict(stage=label, passed=True)), flush=True)
        return result.stdout
    classes = out / 'classes'
    classes.mkdir()
    sources = sorted((source / 'src').rglob('*.java'))
    original_java = [name for name in original if name.startswith('src/') and name.endswith('.java')]
    added_java=[name for name in added_sources if name.startswith('src/') and name.endswith('.java')]
    need(len(original_java)==388 and len(added_java)==2 and len(added_sources)==5 and len(sources)==390, 'Complete388 Java baseline plus exactly two declared helpers required')
    report.update(baseline_java_sources=len(original_java), expected_java_sources=390)
    run('full-javac', [tools['javac'], '--release', '8', '-proc:none', '-implicit:none', '-sourcepath', '', '-encoding', 'UTF-8', '-cp', os.pathsep.join(map(str, deps)), '-d', classes, *sources])
    jar = out / 'compiled-app.jar'
    with zipfile.ZipFile(jar, 'x', zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for path in sorted(classes.rglob('*.class')):
            item = zipfile.ZipInfo(path.relative_to(classes).as_posix(), (1980, 1, 1, 0, 0, 0))
            item.external_attr = 33188 << 16
            archive.writestr(item, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    old_classes, new_classes = (zip_map(BASE / 'compiled-app.jar'), zip_map(jar))
    need(len(old_classes) == 1758, 'complete frozen250 baseline1758 class membership required')
    changed_classes = sorted((n for n in set(old_classes) | set(new_classes) if old_classes.get(n) != new_classes.get(n)))
    allowed_families = set(ALLOWED_CHANGED_FAMILIES)
    verify_session_routing_change(source,jar,report)
    verify_native_source_closure(source,report)
    need(changed_classes and all(class_family(name) in allowed_families for name in changed_classes), 'unrelated compiled class changed')
    need(all(name + '.class' in new_classes for name in allowed_families), 'reviewed production top-level class missing')
    need(all(any(class_family(name) == family for name in changed_classes) for family in allowed_families), 'declared changed source or inline consumer did not change')
    inventory = dict(schema='hepta251.changed-classes.v1', baseline=reference(BASE / 'compiled-app.jar'), compiled=reference(jar), allowed_source_families=sorted(allowed_families), allowed_changed_families=ALLOWED_CHANGED_FAMILIES, unchanged_class_count=len(new_classes) - len(changed_classes), baseline_count=len(old_classes), current_count=len(new_classes), added=sorted(set(new_classes) - set(old_classes)), removed=sorted(set(old_classes) - set(new_classes)), changed=[dict(name=name, before=old_classes.get(name), after=new_classes.get(name)) for name in changed_classes], unrelated_classes_byte_identical=True)
    put(out / 'CHANGED-CLASSES.json', inventory)
    report.update(compiled_app=reference(jar), java_sources=len(sources), java_classes=len(new_classes), baseline_java_classes=len(old_classes), changed_classes=changed_classes, allowed_changed_families=ALLOWED_CHANGED_FAMILIES, unchanged_class_count=len(new_classes) - len(changed_classes), changed_class_inventory=reference(out / 'CHANGED-CLASSES.json'), unrelated_classes_byte_identical=True, full_java_compilation=True)
    spec = importlib.util.spec_from_file_location('actual251_build_identity', source / 'tools/build_identity.py')
    identity = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(identity)
    asset = (json.dumps(dict(schema='hepta.actual-build-inputs.v1', version_code=251, source_inputs=identity.source_inputs(source), build_configuration=identity.build_configuration(source, 'diagnostic')), ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()
    (out / 'hepta-build-identity.json').write_bytes(asset)
    android = next((p for p in deps if p.name == 'android.jar'))
    dex = out / 'app-dex'
    dex.mkdir()
    command = [tools['java'], '-Xmx768m', '-cp', tools['d8'], 'com.android.tools.r8.D8', '--release', '--min-api', '30', '--lib', android, '--output', dex]
    for path in deps:
        if path.name not in ('android.jar', 'json-20240303.jar'):
            command += ['--classpath', path]
    run('d8', command + [jar])
    need(sorted((p.name for p in dex.iterdir())) == ['classes.dex'], 'one application DEX required')
    run('aapt-compile', [tools['aapt2'], 'compile', '--dir', source / 'res', '-o', out / 'resources.zip'])
    run('aapt-link', [tools['aapt2'], 'link', '-I', android, '--manifest', source / 'AndroidManifest.xml', '-o', out / 'resource-base.apk', '--debug-mode', out / 'resources.zip'])
    resources = zip_map(out / 'resource-base.apk')
    base_payload = zip_map(donor)
    need({n: value for n, value in base_payload.items() if n.startswith('lib/')} == baseline_result['native_payload_inventory'], 'frozen250 donor native payload differs from its complete receipt')
    resource_names = {n for n in base_payload if n in ('AndroidManifest.xml', 'resources.arsc') or n.startswith('res/')}
    need(set(resources) == resource_names and all((resources[n] == base_payload[n] for n in resources if n != 'AndroidManifest.xml')), 'unchanged resources differ')
    overrides = {'classes.dex': (dex / 'classes.dex').read_bytes(), 'assets/hepta-build-identity.json': asset, **native_overrides}
    unaligned = out / ('hepta-local-' + VERSION + '-unaligned.apk')
    with zipfile.ZipFile(donor) as base, zipfile.ZipFile(out / 'resource-base.apk') as res, zipfile.ZipFile(unaligned, 'x', zipfile.ZIP_DEFLATED) as target:
        need(not any((signature_member(n) for n in base.namelist())), 'frozen250 donor must be unsigned')
        for item in base.infolist():
            name = item.filename
            raw = overrides[name] if name in overrides else res.read(name) if name in resources else base.read(name)
            target.writestr(copy.copy(item), raw)
    payload = zip_map(unaligned)
    changed = sorted((n for n in base_payload if payload.get(n) != base_payload[n]))
    need(set(payload) == set(base_payload) and changed == sorted(['AndroidManifest.xml', 'assets/hepta-build-identity.json', 'classes.dex', *native_overrides]), 'undeclared APK change')
    natives = [n for n in payload if n.startswith('lib/')]
    need(len(natives)==44 and set(native_overrides)=={'lib/arm64-v8a/libhepta_local_runner.so'} and all(payload[n]==base_payload[n] for n in natives if n not in native_overrides) and all(payload[n]==dict(bytes=len(raw),sha256=digest(raw)) for n,raw in native_overrides.items()), 'Exactly one bound text worker and other43 identical native members required')
    need(payload['classes2.dex'] == base_payload['classes2.dex'], 'dependency DEX changed')
    apk = out / ('hepta-local-' + VERSION + '-unsigned.apk')
    run('zipalign', [tools['zipalign'], '-p', '-f', '4', unaligned, apk])
    run('verify-alignment', [tools['zipalign'], '-c', '-p', '4', apk])
    need(zip_map(apk) == payload, 'alignment changed APK payload')
    badging = run('aapt-badging', [tools['aapt2'], 'dump', 'badging', apk]).decode()
    need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging) == [('org.trillionnium.hepta.local', '251', VERSION)], 'actual APK identity differs')
    permissions = run('aapt-permissions', [tools['aapt2'], 'dump', 'permissions', apk]).decode()
    need('android.permission.INTERNET' not in permissions, 'unexpected network permission')
    xml = run('aapt-xmltree', [tools['aapt2'], 'dump', 'xmltree', '--file', 'AndroidManifest.xml', apk]).decode()
    need(identity.compiled_debuggable(xml) is True, 'diagnostic variant differs')
    need(source_map(source) == current and source_map(BASE / 'source') == original, 'source changed during build')
    need(source_map(args.patch_directory) == expected_patches, 'reviewed patches changed during build')
    for name, pin in PINS.items():
        checked(BASE / name, pin)
    compiler_dependencies()
    for row in native_before:
        need(reference(Path(row['path'])) == row, 'frozen native donor input changed during product build')
    report['native_bundle_postguard_passed'] = True
    for key in ('builder_source', 'runtime_module_image', 'candidate_manifest', 'source_boundaries', 'inherited_mobi_builder', 'inherited_mobi_source_boundaries', 'inherited_history_builder', 'inherited_history_source_boundaries', 'inherited250_builder', 'inherited250_source_boundaries', 'native_source_pin', 'native_source_provenance'):
        need(reference(Path(report[key]['path'])) == report[key], 'controlled build input changed: ' + key)
    checked(Path(__file__).resolve().parent / 'CANDIDATE-MANIFEST.json', (CANDIDATE_MANIFEST_BYTES, CANDIDATE_MANIFEST_SHA256))
    report['builder_input_postguard_passed'] = True
    report.update(passed=True, unsigned_apk=reference(apk), changed_apk_members=changed,
        unchanged_native_members=43, changed_native_member_count=1, native_payload_updated=True,
        default_provider_changed=False, physical_DSP_qualified=False, full_model_qualified=False,
        frozen250_unchanged=True, retained_final_current_join=True, normal_stale_once_full_read=True,
        general_normal_cleanup_ms=5000, normal_cleanup_sample_ms=1500, general_close_request_ms=7000,
        mobi_bound_observation_routing=True, accepted_returned_history=True, exact_calculator_two_keys=True, no_internet_permission=True,
        observation_current_dispatch_authority_unchanged=True, back_preparation_revalidated_before_claim=True, General_Back_input_callback_after_complete_reads=True, continuous_General_monitor_own_cadence=True, LFM_SDK_tools_template=True, current_graph_no_progress_history=True, dependency_dex_unchanged=True,
        source_postguard_passed=True, build_identity=reference(out / 'hepta-build-identity.json'),
        native_payload_inventory={name: payload[name] for name in sorted(natives)}, dependency_dex=payload['classes2.dex'])

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--patch-directory', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--inside', action='store_true', help=argparse.SUPPRESS)
    args = parser.parse_args()
    work = Path(__file__).resolve().parent
    need(PATCHES and isinstance(CANDIDATE_MANIFEST_SHA256, str) and re.fullmatch('[0-9a-f]{64}', CANDIDATE_MANIFEST_SHA256), 'unbound template: reviewed251 manifest and exact source patches required before execution')
    need(sys.flags.isolated == 1 and (not sys.flags.optimize), 'python3 -I -B is required')
    need(args.patch_directory.is_absolute() and args.patch_directory.resolve() == args.patch_directory and args.patch_directory.is_dir() and args.output.is_absolute() and (args.output.parent == work) and (args.patch_directory.parent == work) and (args.patch_directory.name == 'patches-r1') and re.fullmatch('build-[a-z0-9][a-z0-9-]*', args.output.name), 'patches and fresh build-* output must be direct children of this work directory')
    need(source_map(args.patch_directory) == {name: pin['sha256'] for name, pin in PATCHES.items()}, 'frozen complete patch set differs')
    checked(work / 'CANDIDATE-MANIFEST.json', (CANDIDATE_MANIFEST_BYTES, CANDIDATE_MANIFEST_SHA256))
    deps, tools = compiler_dependencies()
    if not args.inside:
        return isolate(args, tools)
    parent = os.environ.get('HEPTA_PUBLIC_REBUILD_PARENT_NETNS', '')
    need(parent.startswith('net:[') and os.readlink('/proc/self/ns/net') != parent and (os.stat('/home/qq').st_dev != os.stat(work).st_dev), 'isolated network and home required')
    args.output.mkdir(mode=448, exist_ok=False)
    (args.output / 'tmp').mkdir(mode=448)
    report = dict(schema='hepta251.complete-source-build.v1', passed=False, steps=[], version_code=251, version_name=VERSION, base_version_code=250, candidate_manifest_sha256=CANDIDATE_MANIFEST_SHA256, phone_operations=0, model_executions=0, signed=False, installed=False, native_rebuilt=False, host_regression_executed=False, android_runtime_verified=False, business_verified=False)
    began = time.monotonic()
    try:
        report['builder_source'] = reference(Path(__file__).resolve())
        report['runtime_module_image'] = reference(tools['java'].parent.parent / 'lib/modules')
        report['candidate_manifest'] = reference(work / 'CANDIDATE-MANIFEST.json')
        need((report['candidate_manifest']['bytes'], report['candidate_manifest']['sha256']) == (CANDIDATE_MANIFEST_BYTES, CANDIDATE_MANIFEST_SHA256), 'candidate manifest changed before build')
        build(args, deps, tools, report)
    except BaseException as error:
        report.update(error=type(error).__name__ + ': ' + str(error), traceback=traceback.format_exc())
    report['duration_seconds'] = time.monotonic() - began
    put(args.output / 'RESULT.json', report)
    print(json.dumps(dict(passed=report['passed'], result=reference(args.output / 'RESULT.json'), unsigned_apk=report.get('unsigned_apk'), error=report.get('error'))), flush=True)
    return 0 if report['passed'] else 1

if __name__ == '__main__':
    raise SystemExit(main())
