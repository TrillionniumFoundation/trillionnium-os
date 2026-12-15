#!/usr/bin/env python3
"""Build unsigned247 from complete240, the fixed PR122 worker bundle, and reviewed window identity and detached HOME display absence fixes. Preserve UI/default GenieX; no Phone, signing or model execution."""
import argparse, copy, hashlib, importlib.util, json, os, re, shutil, stat
import subprocess, sys, time, traceback, zipfile
from pathlib import Path
sys.dont_write_bytecode = True
STAGE = Path('/home/qq/hepta-ede0-final226-unified-staging-r1')
BASE = Path('/home/qq/hepta-cont81-integrated240-candidate-r2/build-r1')
NATIVE = Path('/home/qq/hepta-6dcd-cache85-pr122-v79-r2/worker-bundle-r1')
VERSION = '0.247.0-geniex013-bg-actions'
PINS = {"RESULT.json":[72727,"79fea9391a93857939ff1501025ed3b705d8de3132525eaee7138fcd48735fea"],"compiled-app.jar":[5156010,"1b4b787539fe20e2cb31c21d552615ea4eda5142ca25b3305082ec06977bbe0a"],"SOURCE-MANIFEST.json":[224847,"179852ed68c9044e9f4d185210acd99e0a301a18c4785dbc943aeeee99c56f44"],"hepta-local-0.240.0-geniex013-bg-physical-v2-unsigned.apk":[48009855,"da758060675a76c4dcf318c4f3f8dbe1283821194c4cbad83a2b2cf399cd1787"]}
DEPENDENCIES_SHA = '7ba0441f8ed07ce1db455464afe50aa2f4ce65f3dceed0827d167b9b72f4f5d5'
PATCHES = {'src/org/trillionnium/hepta/local/Mobi047Pins.java': {'bytes': 8884, 'sha256': '425a8ba3f3944e49085c91cc11a8062b8ce9fc592df0199664f2833e8b0cb045', 'before_sha256': '572db98ba4b8b0ce4c8a77636e05101016e6944d8aee0ff84d71576c2479c011'}, 'native/runtime-candidates/mobi047/runtime-dependencies.json': {'bytes': 1464, 'sha256': '9a7173da9007d81e5e0ce1c83da470b87f506e71088514d7648cd1ec7853a813', 'before_sha256': '928c2e45cd28d4ab48417695581cd0f76f3a5e0c8b0033038ba12ebea14f5856'}, 'src/org/trillionnium/hepta/background/PublicRetiredForeignWindows.java': {'bytes': 39811, 'sha256': '9e55999838d79342d3f1f3857871b9ed1de26baeac12a7c4c49257b1f97841e6', 'before_sha256': '96634417e4b650b7410343149f0f563b35071b2c572d8e6dfeadbd1d2cd4035f'}, 'src/org/trillionnium/hepta/background/PublicRetiredForeignObservation.java': {'bytes': 45050, 'sha256': '66fb621d762d5b7e9e3f1b5a59d0d3e9d4acccaf735361daff0582f4d300a1ea', 'before_sha256': 'cf5f9a43625c42ebc48f3cab61eccc4a3c4f0c0935690be8a2fa0fbe7e599e30'}, 'src/org/trillionnium/hepta/background/ProfileOwnedTask.java': {'bytes': 223115, 'sha256': 'f892049dc2824a307647dbddd422890154e65b9200e3a0bb08423fa7f3849705', 'before_sha256': '003390bb5534c449cefeecd74ffb9bda41ccd86643d4f9311c6c025d81219638'}, 'src/org/trillionnium/hepta/background/ProfileTaskPlatform.java': {'bytes': 17127, 'sha256': '4b96213d3c1d6b093bae8efa3bdfbfeeb33350b634ae44f3a111fa14f393e4f2', 'before_sha256': '27ea64960843f0f76b3a2cf0ab535bf67e199ee59b351c2fb814e82c1aabe5b3'}, 'src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java': {'bytes': 155237, 'sha256': 'ab9310ac81e4194bda682ed88208fd5c6d97ad7d2602e04357a586130541ed5f', 'before_sha256': '7b5fa58ab17f47516d1edb224782fcd4166ab6368069760beff2fd03f7de1385'}, 'src/org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence.java': {'bytes': 142925, 'sha256': 'a910ffaa2b1043e1a7f47702390ae11415dc36bc65bd08017f50f7f3bfb5f917', 'before_sha256': '6988e0e5522cd03b79cff3a968a6af8b1a9ae8ad9cad3e9a98e843bf8dcdf00a'}, 'src/org/trillionnium/hepta/local/GeneralAppResource.java': {'bytes': 36348, 'sha256': '260c3220808ffb20bd776bb90817d3499c8241b7a4a7cae7f8f6f02560d8073c', 'before_sha256': '4e183fe5c0eba6ae76855594f2296f896a38b9bdce27dd0f9fab736b1a9d030f'}, 'src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java': {'bytes': 284131, 'sha256': 'e2603de0057b8e801ba34f7f040a393920ef717aed44ee610dae7ff05ab4e5c6', 'before_sha256': '6f36ad5e438ddfca2b2af53fb168539369daac081ca847db030477257df31950'}, 'src/org/trillionnium/hepta/local/GeneralAppObservation.java': {'bytes': 66469, 'sha256': '8918e92fc4e727463c0f381848a2eabc7704b912ad0f88767e627cdca0b99135', 'before_sha256': '4772215ec75458a6f3f6f4f258fd0801ae7aa875f45f494407d5bdc18066a18f'}, 'src/org/trillionnium/hepta/local/GeneralAppAutoSelection.java': {'bytes': 16164, 'sha256': '2ccbc502a4421634eecac1f8471369c2b3639b9d706b7083aa10b92c3d0495ca', 'before_sha256': '1be624ec4e09460cea6184f139fc8e1ca8783095125c141657e4fa8013d7c865'}, 'src/org/trillionnium/hepta/local/DecisionGrammar.java': {'bytes': 63773, 'sha256': 'f9890681e8b85e6c4ec535fef093af6daa8e4ebe2c44b794adf253fc6497cd8e', 'before_sha256': '44636028a2d61e79df37459eae35707a77d055a76bb3221ea129fc3f0db770f8'}, 'src/org/trillionnium/hepta/local/GeneralAppSession.java': {'bytes': 50606, 'sha256': '139f43b8f2fdffc653c33d994a3c87785f998bdd8803fbd82c52aff011ab02f8', 'before_sha256': '37dd4c2443f5335e0744221eaeeda9b5493186fa2d7cf60ed299b1efaee5aadc'}, 'src/org/trillionnium/hepta/local/MainActivity.java': {'bytes': 153167, 'sha256': '674727b3a41bd9d1a472c5ce93091b862579a1cd3cb692f9029bd6207e0dea16', 'before_sha256': 'a68acd37239acb70ea6298ca2029d51893d657476c7f457f1e0fec67ca8886e4'}, 'src/org/trillionnium/hepta/background/BackgroundTaskOrganizer.java': {'bytes': 39863, 'sha256': '12933431b850c201721864c6545fb3c47eaac4d8d99e5e515c3546d041713093', 'before_sha256': 'e10962dfc7a6b5b2d396c2af2ad5df0ffd36d18343e05e3c368ede02b8596f26'}, 'src/org/trillionnium/hepta/background/GeneralAppRecoveryMain.java': {'bytes': 17924, 'sha256': '3fcf7b4db6286abfbd260c6032de272a1b45f444811d43988cb5c43bb60247a5', 'before_sha256': '0bbdb853ec935c7be5b237c41458eff560c49db3a4dc027c1ee7a023ec1b11d8'}, 'src/org/trillionnium/hepta/background/ProfilePackages.java': {'bytes': 34142, 'sha256': '00e7a201831a6935c2fd481fcb8dacf304616e045953cf75ecdddca1cbf3463d', 'before_sha256': 'b5183d771d8afc68f03df34b29e4bdc461781ed96964739837e36740eddb6ff1'}, 'src/org/trillionnium/hepta/background/ProfileTaskAffinity.java': {'bytes': 8452, 'sha256': 'e9e1abfcfc8a8347959a4a6f85ffdda506878ae74c184d331deafd862e13226a', 'before_sha256': '981c4e39eea5b90ec786e6201dd34a9ed8bd614fbeecbbf02019d36a73256c5b'}, 'src/org/trillionnium/hepta/background/ProfileTaskPolicy.java': {'bytes': 29700, 'sha256': '34ed610bf6f103dd38d5f65c47077346245cce726b05019fded212bf50da38a1', 'before_sha256': '3fb45dddf1f6505b277fb43de5e82a891dd4ac5d9bd118371fba4391517d1efe'}, 'src/org/trillionnium/hepta/background/PublicDormantRecentRead.java': {'bytes': 17209, 'sha256': 'f08895e1bf5725a2cb019c1823efc7e8ed0d020c12d88f433fdcfb346a0c2a95', 'before_sha256': '64665c2083d0749d10f9409f176adfb4e38219c34926252b694c509f6998e118'}, 'src/org/trillionnium/hepta/background/RetainedRecentIdentity.java': {'bytes': 10103, 'sha256': 'e413f975ce0834e72b5aae9fc6111d98446da4af6c9b14acb87c03491ca1f13e', 'before_sha256': '845863a10a5ebeef58b0d75ce4f6f3d448d9d91b4ba96717b759d5c29b9401bd'}}
NATIVE_PINS = {"RESULT.json":[69679,"ae06ad75a36730948a5d0cab3f6382585fcb2fb38ec733399d311678c110d03d"],"WORKER-BUNDLE-IDENTITY.json":[3936,"8727d565313fd897e80676c7f1d19e062becaf84238185d9b390cb7d1c972f23"],"PROPOSED-JAVA-PINS.json":[998,"af6e729e9ea4b9a839c2816e45e299a31da1bf56674306decfb9092395f63b12"],"runtime-dependencies.json":[1464,"9a7173da9007d81e5e0ce1c83da470b87f506e71088514d7648cd1ec7853a813"],"generated/runtime-pins.h":[1165,"bc24bd29e769899a318089250258e6fe364928cbe89a7add35719ae7de81ea1c"],"proposed-java/Mobi047Pins.java":[8884,"425a8ba3f3944e49085c91cc11a8062b8ce9fc592df0199664f2833e8b0cb045"],"lib/libhepta_mobi047_runner.so":[1243288,"54496beb11fa73ae45182421d6fec6daa68a8a2786460c7e273bc9811be612e4"],"lib/libm047-htp-v79.so":[1011016,"0388a550748b9afce397ccefaa3edd9deac202dcaca2c022de95362c4f51111c"]}
ALLOWED_CHANGED_FAMILIES = ['org/trillionnium/hepta/background/BackgroundDisplayBroker', 'org/trillionnium/hepta/background/BackgroundTaskOrganizer', 'org/trillionnium/hepta/background/GeneralAppRecoveryMain', 'org/trillionnium/hepta/background/ProfileOwnedTask', 'org/trillionnium/hepta/background/ProfilePackages', 'org/trillionnium/hepta/background/ProfileTaskAffinity', 'org/trillionnium/hepta/background/ProfileTaskPlatform', 'org/trillionnium/hepta/background/ProfileTaskPolicy', 'org/trillionnium/hepta/background/PublicDormantRecentRead', 'org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence', 'org/trillionnium/hepta/background/PublicProfileRecentHistory', 'org/trillionnium/hepta/background/PublicRetiredForeignObservation', 'org/trillionnium/hepta/background/PublicRetiredForeignWindows', 'org/trillionnium/hepta/background/RetainedRecentIdentity', 'org/trillionnium/hepta/local/DecisionGrammar', 'org/trillionnium/hepta/local/GeneralAppAutoSelection', 'org/trillionnium/hepta/local/GeneralAppObservation', 'org/trillionnium/hepta/local/GeneralAppResource', 'org/trillionnium/hepta/local/GeneralAppSession', 'org/trillionnium/hepta/local/MainActivity', 'org/trillionnium/hepta/local/Mobi047DrainedRecoveryProof', 'org/trillionnium/hepta/local/Mobi047InferenceAdapter', 'org/trillionnium/hepta/local/Mobi047Pins']
CANDIDATE_MANIFEST_BYTES = 8728
CANDIDATE_MANIFEST_SHA256 = '07ea540a7b7e804b915c5476a2543f0a3e8fb6e4a9833a52be5788e2d4a4bb51'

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
    """Session is a declared source change; protect its unchanged action lifecycle."""
    rel='src/org/trillionnium/hepta/local/GeneralAppSession.java'
    before=raw_file(BASE/'source'/rel).decode();after=raw_file(source/rel).decode()
    need(digest(before.encode())=='37dd4c2443f5335e0744221eaeeda9b5493186fa2d7cf60ed299b1efaee5aadc',
        'Original complete Session source required')
    need(rel in PATCHES and digest(after.encode())==PATCHES[rel]['sha256'],
        'Explicitly reviewed Session source required')
    restored=after
    for diagnostic in ('        final JSONArray observationReadiness=new JSONArray();int observationReadinessDropped;\n        volatile JSONObject lastWindowRead;\n        JSONObject firstGraphDifference;\n', '                            .put("observation_readiness",observationReadiness).put("observation_readiness_dropped",observationReadinessDropped)\n                            .put("last_window_read",lastWindowRead==null?JSONObject.NULL:lastWindowRead)\n', '                            .put("first_graph_difference",firstGraphDifference==null?JSONObject.NULL:firstGraphDifference)\n'):
        need(restored.count(diagnostic)==1, 'Exact247 diagnostic fragment required')
        restored=restored.replace(diagnostic,'',1)
    need(digest(restored.encode())=='27506a28ac210cb9327f93d16f5647bbce1134c48619d39ec46530e30158a8af', 'Only three exact diagnostic blocks may differ from full246 Session')
    report['session247_exact_diagnostics_inverse_to246']=True
    observation=raw_file(source/'src/org/trillionnium/hepta/local/GeneralAppObservation.java').decode()
    obs_begin='    static void requireDecisionDomain(';obs_end='    private static void need(boolean b,String code)throws Exception{'
    need(observation.count(obs_begin)==1 and observation.count(obs_end)==1, 'Exact Observation action boundaries required')
    action=observation[observation.index(obs_begin):observation.index(obs_end)]
    need(digest(action.encode())=='18a27a0718af7ea1918793a78c98d02d4315bf1829978e530508566dafa31da9', 'Observation decision or dispatch changed from246')
    report['observation247_dispatch_exactly246']=True
    after=restored  # Exact full246 source after the three pinned diagnostic removals.
    begin='    static final class DispatchGate {'
    finish='    static final class Run extends Operation implements GeneralAppResource.Owner {'
    need(before.count(begin)==1 and after.count(begin)==1 and before.count(finish)==1 and after.count(finish)==1,
        'Original dispatch and operation boundaries required')
    need(before.split(begin,1)[1].split(finish,1)[0]==after.split(begin,1)[1].split(finish,1)[0],
        'DispatchGate, DispatchClaim or Operation changed')
    suffix='        GeneralAppConfirmation awaitConfirmation('
    need(before.count(suffix)==1 and after.count(suffix)==1 and before.split(suffix,1)[1]==after.split(suffix,1)[1],
        'Observation, model action, confirmation, cleanup or terminal lifecycle changed')
    report['session_routing_source_change_reviewed']=True
    report['session_action_lifecycle_source_unchanged']=True
    report['selector_inlined_system_only']=False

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
    cmd = [str(tools['bwrap']), '--die-with-parent', '--unshare-net', '--ro-bind', '/', '/', '--tmpfs', '/home/qq', '--tmpfs', '/tmp', '--dir', str(toolroot.parent), '--ro-bind', str(toolroot), str(toolroot), '--dir', str(STAGE), '--dir', str(BASE.parent), '--ro-bind', str(BASE), str(BASE), '--dir', str(NATIVE.parent), '--ro-bind', str(NATIVE), str(NATIVE), '--ro-bind', str(STAGE / 'compiler-dependencies'), str(STAGE / 'compiler-dependencies'), '--ro-bind', str(STAGE / 'PUBLIC-DEPENDENCIES.json'), str(STAGE / 'PUBLIC-DEPENDENCIES.json'), '--dir', str(work.parent), '--bind', str(work), str(work), '--dev', '/dev', '--proc', '/proc', '--chdir', str(work), '--', '/usr/bin/python3', '-I', '-B', str(here), '--inside', '--patch-directory', str(args.patch_directory), '--output', str(args.output)]
    return subprocess.call(cmd, env=env)


def native_candidate(baseline_result, report):
    """Admit the already completed worker bundle; execute no native/model code."""
    before = []
    content = {}
    for name, pin in NATIVE_PINS.items():
        path = NATIVE / name
        content[name] = checked(path, pin)
        before.append(reference(path))
    result = json.loads(content['RESULT.json'])
    marker = json.loads(content['WORKER-BUNDLE-IDENTITY.json'])
    need(result.get('schema') == 'hepta.mobi047.cache85-pr122.worker-bundle.host-build.v1'
         and result.get('passed') is True
         and result.get('phase') == 'worker-bundle-built-phone-qualification-pending'
         and result.get('compiled_translation_units') == 8
         and len(result.get('actual_objects', [])) == 8
         and len(result.get('actual_compiler_inputs', [])) == 55
         and result.get('current_worker_recompiled') is True
         and result.get('historical_worker_used_as_new') is False,
         'Exact completed eight-TU worker result required')
    need(marker.get('schema') == 'hepta.mobi047.cache85-pr122.worker-bundle-identity.v1'
         and marker.get('completed_result') == reference(NATIVE / 'RESULT.json'),
         'Worker final identity must bind the complete result')
    for name in ('runtime_activation_allowed', 'physical_DSP_qualified', 'full_model_qualified'):
        need(result.get(name) is False and marker.get(name) is False, 'Worker qualification boundary differs')
    need(result.get('phone_operations') == 0 and result.get('model_or_DSP_execution') == 0
         and result.get('default_provider_changed') is False, 'Worker HOST scope differs')
    for name in ('source_snapshot_postguard_passed', 'actual_objects_postguard_passed',
                 'component_inputs_postguard_passed', 'original_apk_unchanged'):
        need(result.get(name) is True, 'Worker input postguard missing: ' + name)
    need(len(result['records']) == 12 and all(row['exit_code'] == 0 and not row.get('timed_out')
         for row in result['records']), 'Actual worker command result differs')
    for key, name in (('worker', 'lib/libhepta_mobi047_runner.so'),
                      ('runtime_manifest', 'runtime-dependencies.json'),
                      ('runtime_header', 'generated/runtime-pins.h'),
                      ('proposed_java_source', 'proposed-java/Mobi047Pins.java')):
        need(marker.get(key) == result.get(key) == reference(NATIVE / name),
             'Worker component marker binding differs: ' + key)
    need(marker.get('native_members') == result['members'] and len(result['members']) == 11,
         'Exact eleven-member runtime required')
    runtime = json.loads(content['runtime-dependencies.json'])
    need(len(runtime['libraries']) == 10
         and len({row['name'] for row in runtime['libraries']}) == 10,
         'Runtime dependency inventory differs')
    expected_names = {row['name'] for row in runtime['libraries']} | {'libhepta_mobi047_runner.so'}
    seen = set()
    actual_native = {}
    for row in result['members']:
        path = Path(row['path'])
        need(path.parent == NATIVE / 'lib' and path.name in expected_names and path.name not in seen,
             'Worker native member path or membership differs')
        seen.add(path.name)
        checked(path, (row['bytes'], row['sha256']))
        current = reference(path)
        need(current == row, 'Worker native member identity differs')
        before.append(current)
        actual_native[path.name] = {'bytes': row['bytes'], 'sha256': row['sha256']}
    need(seen == expected_names and {p.name for p in (NATIVE / 'lib').iterdir()} == expected_names,
         'Missing or extra native bundle member')
    for row in runtime['libraries']:
        need(actual_native[row['name']] == {'bytes': row['bytes'], 'sha256': row['sha256']},
             'Runtime row differs from actual library')
    baseline_native = baseline_result['native_payload_inventory']
    need(len(baseline_native) == 44, 'Full baseline native inventory required')
    changed_native = ['lib/arm64-v8a/libhepta_mobi047_runner.so',
                      'lib/arm64-v8a/libm047-htp-v79.so']
    for name in expected_names - {'libhepta_mobi047_runner.so', 'libm047-htp-v79.so'}:
        need(actual_native[name] == baseline_native['lib/arm64-v8a/' + name],
             'Reused ARM dependency differs from actual240')
    native_overrides = {}
    for name in changed_native:
        raw = content['lib/' + name.rsplit('/', 1)[1]]
        need({'bytes': len(raw), 'sha256': digest(raw)} != baseline_native[name],
             'Historical native artifact reused as new')
        native_overrides[name] = raw
    java_name = 'src/org/trillionnium/hepta/local/Mobi047Pins.java'
    runtime_name = 'native/runtime-candidates/mobi047/runtime-dependencies.json'
    old_java = checked(BASE / 'source' / java_name, (8884, PATCHES[java_name]['before_sha256']))
    old_runtime_raw = checked(BASE / 'source' / runtime_name, (1464, PATCHES[runtime_name]['before_sha256']))
    old_runtime = json.loads(old_runtime_raw)
    expected_runtime = copy.deepcopy(old_runtime)
    rows = [row for row in expected_runtime['libraries'] if row['name'] == 'libm047-htp-v79.so']
    need(len(rows) == 1, 'One original DSP runtime row required')
    old_dsp = copy.deepcopy(rows[0])
    new_dsp = actual_native['libm047-htp-v79.so']
    rows[0].update(new_dsp)
    need((json.dumps(expected_runtime, sort_keys=True, separators=(',', ':')) + '\n').encode()
         == content['runtime-dependencies.json'], 'Only the DSP runtime row may change')
    expected_header = '#pragma once\nstatic const char * mobi_runtime_manifest_sha256="' + digest(content['runtime-dependencies.json']) + '";\n'
    expected_header += 'static const MobiPin mobi_runtime_pins[]={\n'
    for row in runtime['libraries']:
        expected_header += '  {' + json.dumps(row['name']) + ',' + str(row['bytes']) + 'ULL,' + json.dumps(row['sha256']) + '},\n'
    need((expected_header + '};\n').encode() == content['generated/runtime-pins.h'],
         'Exact worker generated header and runtime manifest binding required')
    old_worker = baseline_native['lib/arm64-v8a/libhepta_mobi047_runner.so']
    new_worker = actual_native['libhepta_mobi047_runner.so']
    replacements = [
        ('WORKER_BYTES=' + str(old_worker['bytes']) + 'L', 'WORKER_BYTES=' + str(new_worker['bytes']) + 'L'),
        ('WORKER_SHA256="' + old_worker['sha256'] + '"', 'WORKER_SHA256="' + new_worker['sha256'] + '"'),
        ('RUNTIME_MANIFEST_SHA256="' + digest(old_runtime_raw) + '"',
         'RUNTIME_MANIFEST_SHA256="' + digest(content['runtime-dependencies.json']) + '"'),
        ('new FilePin("libm047-htp-v79.so",' + str(old_dsp['bytes']) + 'L,"' + old_dsp['sha256'] + '")',
         'new FilePin("libm047-htp-v79.so",' + str(new_dsp['bytes']) + 'L,"' + new_dsp['sha256'] + '")')]
    java = old_java.decode('utf-8')
    for old, new in replacements:
        need(java.count(old) == 1, 'Unique original Java pin value required')
        java = java.replace(old, new)
    need(java.encode('utf-8') == content['proposed-java/Mobi047Pins.java'],
         'Proposed Java must change exactly five pin values')
    restored = java
    for old, new in reversed(replacements):
        need(restored.count(new) == 1, 'Unique Java inverse pin value required')
        restored = restored.replace(new, old)
    need(restored.encode('utf-8') == old_java, 'Java exact inverse differs')
    proposal = json.loads(content['PROPOSED-JAVA-PINS.json'])
    need(proposal['applied'] is False and proposal['exact_reverse_to_baseline_source'] is True
         and proposal['model_rows_changed'] is False and proposal['other_nine_runtime_rows_unchanged'] is True
         and proposal['WORKER_BYTES'] == new_worker['bytes'] and proposal['WORKER_SHA256'] == new_worker['sha256']
         and proposal['RUNTIME_MANIFEST_SHA256'] == digest(content['runtime-dependencies.json'])
         and proposal['candidate_source'] == reference(NATIVE / 'proposed-java/Mobi047Pins.java'),
         'Java proposal/result binding differs')
    report.update(worker_bundle_result=reference(NATIVE / 'RESULT.json'),
                  worker_bundle_identity=reference(NATIVE / 'WORKER-BUNDLE-IDENTITY.json'),
                  native_candidate_inputs=before, changed_native_members=changed_native,
                  reused_candidate_ARM_libraries=9, java_pin_values_changed=5,
                  java_pin_exact_inverse=True, runtime_manifest_only_DSP_row_changed=True,
                  model_pins_unchanged=True, native_worker_reused_from_qualified_HOST_build=True)
    return native_overrides, before

def build(args, deps, tools, report):
    baseline_result = json.loads(checked(BASE / 'RESULT.json', PINS['RESULT.json']))
    need(baseline_result.get('schema') == 'hepta240.general-auto-build.v1' and baseline_result.get('passed') is True and (baseline_result.get('version_code') == 240) and (baseline_result.get('java_sources') == 385) and (baseline_result.get('java_classes') == 1743), 'actual completed240 donor receipt required')
    original = json.loads(checked(BASE / 'SOURCE-MANIFEST.json', PINS['SOURCE-MANIFEST.json']))
    need(len(original) == 1519 and source_map(BASE / 'source') == original, 'complete actual240 source tree differs')
    donor = BASE / 'hepta-local-0.240.0-geniex013-bg-physical-v2-unsigned.apk'
    checked(donor, PINS[donor.name])
    checked(BASE / 'compiled-app.jar', PINS['compiled-app.jar'])
    native_overrides, native_before = native_candidate(baseline_result, report)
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
        (source / name).write_bytes(checked(args.patch_directory / name, (pin['bytes'], pin['sha256'])))
    manifest = raw_file(source / 'AndroidManifest.xml').decode('utf-8')
    need(manifest.count('android:versionCode="240"') == 1 and manifest.count('android:versionName="0.240.0-geniex013-bg-physical-v2"') == 1, 'exact actual240 Manifest version attributes required')
    manifest = manifest.replace('android:versionCode="240"', 'android:versionCode="247"')
    manifest = manifest.replace('android:versionName="0.240.0-geniex013-bg-physical-v2"', 'android:versionName="0.247.0-geniex013-bg-actions"')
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
    need(len(original_java) == len(sources) == 385 and added_sources == [], 'exact unchanged complete385 production Java set differs')
    report.update(baseline_java_sources=len(original_java), expected_java_sources=len(original_java) + len(added_sources))
    run('full-javac', [tools['javac'], '--release', '8', '-proc:none', '-implicit:none', '-sourcepath', '', '-encoding', 'UTF-8', '-cp', os.pathsep.join(map(str, deps)), '-d', classes, *sources])
    jar = out / 'compiled-app.jar'
    with zipfile.ZipFile(jar, 'x', zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for path in sorted(classes.rglob('*.class')):
            item = zipfile.ZipInfo(path.relative_to(classes).as_posix(), (1980, 1, 1, 0, 0, 0))
            item.external_attr = 33188 << 16
            archive.writestr(item, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    old_classes, new_classes = (zip_map(BASE / 'compiled-app.jar'), zip_map(jar))
    need(len(old_classes) == 1743, 'complete baseline1743 class membership required')
    changed_classes = sorted((n for n in set(old_classes) | set(new_classes) if old_classes.get(n) != new_classes.get(n)))
    allowed_families = set(ALLOWED_CHANGED_FAMILIES)
    verify_session_routing_change(source,jar,report)
    need(changed_classes and all(class_family(name) in allowed_families for name in changed_classes), 'unrelated compiled class changed')
    need(all(name + '.class' in new_classes for name in allowed_families), 'reviewed production top-level class missing')
    need(all(any(class_family(name) == family for name in changed_classes) for family in allowed_families), 'declared changed source or inline consumer did not change')
    inventory = dict(schema='hepta247.changed-classes.v1', baseline=reference(BASE / 'compiled-app.jar'), compiled=reference(jar), allowed_source_families=sorted(allowed_families), allowed_changed_families=ALLOWED_CHANGED_FAMILIES, unchanged_class_count=len(new_classes) - len(changed_classes), baseline_count=len(old_classes), current_count=len(new_classes), added=sorted(set(new_classes) - set(old_classes)), removed=sorted(set(old_classes) - set(new_classes)), changed=[dict(name=name, before=old_classes.get(name), after=new_classes.get(name)) for name in changed_classes], unrelated_classes_byte_identical=True)
    put(out / 'CHANGED-CLASSES.json', inventory)
    report.update(compiled_app=reference(jar), java_sources=len(sources), java_classes=len(new_classes), baseline_java_classes=len(old_classes), changed_classes=changed_classes, allowed_changed_families=ALLOWED_CHANGED_FAMILIES, unchanged_class_count=len(new_classes) - len(changed_classes), changed_class_inventory=reference(out / 'CHANGED-CLASSES.json'), unrelated_classes_byte_identical=True, full_java_compilation=True)
    spec = importlib.util.spec_from_file_location('actual247_build_identity', source / 'tools/build_identity.py')
    identity = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(identity)
    asset = (json.dumps(dict(schema='hepta.actual-build-inputs.v1', version_code=247, source_inputs=identity.source_inputs(source), build_configuration=identity.build_configuration(source, 'diagnostic')), ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()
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
    need({n: value for n, value in base_payload.items() if n.startswith('lib/')} == baseline_result['native_payload_inventory'], 'actual240 donor native payload differs from its complete receipt')
    resource_names = {n for n in base_payload if n in ('AndroidManifest.xml', 'resources.arsc') or n.startswith('res/')}
    need(set(resources) == resource_names and all((resources[n] == base_payload[n] for n in resources if n != 'AndroidManifest.xml')), 'unchanged resources differ')
    overrides = {'classes.dex': (dex / 'classes.dex').read_bytes(), 'assets/hepta-build-identity.json': asset, **native_overrides}
    unaligned = out / ('hepta-local-' + VERSION + '-unaligned.apk')
    with zipfile.ZipFile(donor) as base, zipfile.ZipFile(out / 'resource-base.apk') as res, zipfile.ZipFile(unaligned, 'x', zipfile.ZIP_DEFLATED) as target:
        need(not any((signature_member(n) for n in base.namelist())), 'actual240 donor must be unsigned')
        for item in base.infolist():
            name = item.filename
            raw = overrides[name] if name in overrides else res.read(name) if name in resources else base.read(name)
            target.writestr(copy.copy(item), raw)
    payload = zip_map(unaligned)
    changed = sorted((n for n in base_payload if payload.get(n) != base_payload[n]))
    need(set(payload) == set(base_payload) and changed == sorted(['AndroidManifest.xml', 'assets/hepta-build-identity.json', 'classes.dex', *native_overrides]), 'undeclared APK change')
    natives = [n for n in payload if n.startswith('lib/')]
    need(len(natives) == 44 and len(native_overrides) == 2 and sum(payload[n] == base_payload[n] for n in natives) == 42 and all(payload[n] == base_payload[n] for n in natives if n not in native_overrides) and all(payload[n] == {'bytes': len(raw), 'sha256': digest(raw)} for n, raw in native_overrides.items()), 'exact two native replacements and forty-two unchanged members required')
    need(payload['classes2.dex'] == base_payload['classes2.dex'], 'dependency DEX changed')
    apk = out / ('hepta-local-' + VERSION + '-unsigned.apk')
    run('zipalign', [tools['zipalign'], '-p', '-f', '4', unaligned, apk])
    run('verify-alignment', [tools['zipalign'], '-c', '-p', '4', apk])
    need(zip_map(apk) == payload, 'alignment changed APK payload')
    badging = run('aapt-badging', [tools['aapt2'], 'dump', 'badging', apk]).decode()
    need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging) == [('org.trillionnium.hepta.local', '247', VERSION)], 'actual APK identity differs')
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
        need(reference(Path(row['path'])) == row, 'qualified worker bundle input changed during product build')
    report['native_bundle_postguard_passed'] = True
    for key in ('builder_source', 'runtime_module_image', 'candidate_manifest'):
        need(reference(Path(report[key]['path'])) == report[key], 'controlled build input changed: ' + key)
    checked(Path(__file__).resolve().parent / 'CANDIDATE-MANIFEST.json', (CANDIDATE_MANIFEST_BYTES, CANDIDATE_MANIFEST_SHA256))
    report['builder_input_postguard_passed'] = True
    report.update(passed=True, unsigned_apk=reference(apk), changed_apk_members=changed, unchanged_native_members=42, changed_native_member_count=2, native_payload_updated=True, default_provider_changed=False, runtime_activation_allowed=False, physical_DSP_qualified=False, full_model_qualified=False, inherited240_UI_classes_unchanged=False, background_window_identity_corrected=True, independent_home_display_absence=True, preleaf_retirement_binding=True, fresh_retained_foreign_join=True, launch_request_budget_ms=9500, exceptional_general_profile_cleanup_ms=5000, general_normal_cleanup_ms=5000, general_close_request_ms=7000, selector_prompt_semantic_projection=True, root_stale_owner_distinguished=True, explicit_named_target_resolution=True, missing_ax_nodes_stale=True, observation_readiness_retry_window_ms=4000, observation_readiness_maximum_stale_reads=32, original_capture_deadlines_unchanged=True, first_graph_difference_diagnostic_only=True, complete_graph_comparison_unchanged=True, ctrip_initial_permission_cookie_exit_binding=True, ctrip_single_fresh_launch_resample=True, dependency_dex_unchanged=True, source_postguard_passed=True, baseline240_unchanged=True, build_identity=reference(out / 'hepta-build-identity.json'), native_payload_inventory={name: payload[name] for name in sorted(natives)}, dependency_dex=payload['classes2.dex'])

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--patch-directory', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--inside', action='store_true', help=argparse.SUPPRESS)
    args = parser.parse_args()
    work = Path(__file__).resolve().parent
    need(PATCHES and isinstance(CANDIDATE_MANIFEST_SHA256, str) and re.fullmatch('[0-9a-f]{64}', CANDIDATE_MANIFEST_SHA256), 'unbound template: reviewed native successor manifest and exact source patches required before execution')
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
    report = dict(schema='hepta247.native-pr122-build.v1', passed=False, steps=[], version_code=247, version_name=VERSION, base_version_code=240, candidate_manifest_sha256=CANDIDATE_MANIFEST_SHA256, phone_operations=0, model_executions=0, signed=False, installed=False, native_rebuilt=False, host_regression_executed=False, android_runtime_verified=False, business_verified=False)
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
