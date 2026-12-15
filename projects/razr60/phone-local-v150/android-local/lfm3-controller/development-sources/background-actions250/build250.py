#!/usr/bin/env python3
"""Build unsigned250 from the complete frozen249 closure and two exact reviewed Back-only sources.
Preserve every native/model pin, all resources and dependency DEX. No phone, signing or model execution.
"""
import argparse, copy, hashlib, importlib.util, json, os, re, shutil, stat
import subprocess, sys, time, traceback, zipfile
from pathlib import Path
sys.dont_write_bytecode = True
STAGE = Path('/home/qq/hepta-ede0-final226-unified-staging-r1')
BASE = Path('/home/qq/hepta-2817368e-integrated249-r1/build-r1')
VERSION = '0.250.0-geniex013-bg-actions'
PINS = {'RESULT.json': [71811, 'eb78eb9347b51ac91a003dc81c1594854a89e97674141ebd498b43dd2fec6b91'], 'SOURCE-MANIFEST.json': [225260, '22635c2fe28588487c176d1e2f262b025459e28f5fdaffe9d434812e263d0943'], 'compiled-app.jar': [5199424, '6f0a5c64983b6d7fbaf687236c1a85a0b96d8bb5729501ccb5895ace715e76ca'], 'hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk': [48034431, '4b2df545087f73b6b0da34fc9b0527e34b403581262e337656908c1fa5d439a1']}
DEPENDENCIES_SHA = '7ba0441f8ed07ce1db455464afe50aa2f4ce65f3dceed0827d167b9b72f4f5d5'
PATCHES = {'src/org/trillionnium/hepta/local/GeneralAppObservation.java': {'bytes': 71036, 'sha256': '3aeaf61141bc2809fad6133a7443d96e1fb58dd4fa8efe07d572f04b770ace45', 'before_sha256': '0328c44aff7fdd0585235de16f9114bc19d3177af9d0fae12ae3ee78677dd0dd'}, 'src/org/trillionnium/hepta/local/GeneralAppResource.java': {'bytes': 39076, 'sha256': '2b38222e1d610af8c57b27b35fc7b98494edfdfc604ebca20a7716cda9d136e2', 'before_sha256': '260c3220808ffb20bd776bb90817d3499c8241b7a4a7cae7f8f6f02560d8073c'}}
ALLOWED_CHANGED_FAMILIES = ['org/trillionnium/hepta/local/GeneralAppObservation', 'org/trillionnium/hepta/local/GeneralAppResource']
CANDIDATE_MANIFEST_BYTES = 2305
CANDIDATE_MANIFEST_SHA256 = 'c8f3c2a34c315f00581a17591a8261b45577d0c1b6d946bc932c92e2897f5f08'
SOURCE_BOUNDARIES_PIN = [12810, '9b86f0f445957db7328bd5243bab9ea8672898195cb6c2f6d4bf5e622d9e0131']
NATIVE_INVENTORY_SHA256 = 'ad76d6f90565235f59326e2e2a71f52ac6fece7b48f1ab0247016b6904e8349f'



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
    """Exactly reverse Back r3, then execute the frozen249 and inherited248 guards."""
    boundary=Path(__file__).resolve().parent/'SOURCE-BOUNDARIES.json'
    value=json.loads(checked(boundary,SOURCE_BOUNDARIES_PIN))
    need(value.get('schema')=='hepta250.exact-back-source-boundaries.v1'
         and value.get('base_version')==249 and value.get('version_code')==250,
         'Frozen249 exact Back boundary manifest required')
    expected={'src/org/trillionnium/hepta/local/'+name for name in
              ('GeneralAppObservation.java','GeneralAppResource.java')}
    need(len(value['files'])==2 and {row['relative'] for row in value['files']}==expected
         and set(PATCHES)==expected and all(pin['before_sha256'] is not None for pin in PATCHES.values()),
         'Exactly two reviewed Back-only existing sources required')
    restored={};before_sources={};after_sources={}
    for row in value['files']:
        rel=row['relative']; before=raw_file(BASE/'source'/rel).decode(); after=raw_file(source/rel).decode()
        need(digest(before.encode())==row['before_sha256']==PATCHES[rel]['before_sha256']
             and digest(after.encode())==row['after_sha256']==PATCHES[rel]['sha256'],
             'Frozen249 preimage and reviewed250 Back candidate required: '+rel)
        changes=row['exact_line_replacements'];need(changes and len(changes)<=32,'Bounded exact Back replacements required')
        lines=after.splitlines(keepends=True);last=len(lines)+1
        for change in reversed(changes):
            start,end=change['after_lines']
            need(isinstance(start,int) and isinstance(end,int) and 0<=start<=end<last
                 and ''.join(lines[start:end])==change['after'],'Exact reversed Back slice differs: '+rel)
            lines[start:end]=change['before'].splitlines(keepends=True);last=start
        normalized=''.join(lines)
        need(normalized==before,'Unreviewed source change after exact Back reversal: '+rel)
        restored[rel]=digest(normalized.encode());before_sources[rel]=before;after_sources[rel]=after
    obs='src/org/trillionnium/hepta/local/GeneralAppObservation.java'
    res='src/org/trillionnium/hepta/local/GeneralAppResource.java'
    def section(text,start,end):
        need(text.count(start)==1 and text.count(end)==1,'Unique protected source section required')
        a=text.index(start);b=text.index(end,a);return text[a:b]
    start='    JSONObject dispatch(ActionDecision action,String modelRunId)throws Exception{'
    end='    /** Back has no invented AX node.'
    need(section(before_sources[obs],start,end)==section(after_sources[obs],start,end),
         'Original AX node dispatch must remain byte-identical to249')
    start='            BackgroundSession.RootRpcReply result=null;String failure=null;'
    end='        PublicOwnGroupPolicy.AppDisplay appDisplay('
    need(section(before_sources[res],start,end)==section(after_sources[res],start,end),
         'Original v6 root response validation and failure receipts must remain byte-identical')
    need(before_sources[res][before_sources[res].index(end):]==after_sources[res][after_sources[res].index(end):],
         'Original resource lifecycle and cleanup suffix must remain byte-identical')
    old_capture='    static GeneralAppObservation capture(GeneralAppSession.Run run)throws Exception{return capture(run,false);}'
    model_capture='    static GeneralAppObservation captureForModel(GeneralAppSession.Run run)throws Exception{return capture(run,true);}'
    for marker in (old_capture,model_capture):
        need(before_sources[obs].count(marker)==after_sources[obs].count(marker)==1,'Normal capture entry changed')
    need('return capture(run,modelInput,false,Long.MAX_VALUE);' in after_sources[obs]
         and 'freshNeed(a.sha256.equals(b.sha256)&&a.window.same(b.window),"GENERAL_APP_GRAPH_CHANGED");' in after_sources[obs]
         and 'freshNeed(b.sha256.equals(c.sha256)&&b.window.same(c.window),"GENERAL_APP_BACK_GRAPH_CHANGED_AFTER_PROOF");' in after_sources[obs],
         'Normal original graph equality and additional Back graph equality required')
    inherited=value['inherited_history_guard'];prior_builder=Path(inherited['builder']['path'])
    checked(prior_builder,(29086,'d4d9859335148ddc8c6a5707956ba942a847277f5e048c8b5e635af930a9cf2e'))
    prior_boundary=Path(inherited['source_boundaries']['path'])
    checked(prior_boundary,(2285,'03fbb87dcee9b52c13ad2f0f56ff8efa2e7b98218fe70a2c0dd20508152f3367'))
    spec=importlib.util.spec_from_file_location('unchanged_frozen249_boundary_producer',prior_builder)
    prior_module=importlib.util.module_from_spec(spec);spec.loader.exec_module(prior_module)
    need(prior_module.BASE==Path('/home/qq/hepta-2817368e-integrated248-r2/build-r1')
         and prior_module.SOURCE_BOUNDARIES_PIN==[2285,'03fbb87dcee9b52c13ad2f0f56ff8efa2e7b98218fe70a2c0dd20508152f3367'],
         'Original249 source guard provenance required')
    prior={};prior_module.verify_session_routing_change(BASE/'source',BASE/'compiled-app.jar',prior)
    need(prior['session249_exact_three_insertions_on248'] is True
         and prior['observation249_exact_two_insertions_on248'] is True
         and prior['inherited_mobi_guards_unchanged_and_executed'] is True
         and prior['dispatch_confirmation_native_and_cleanup_unchanged'] is True,
         'All original249 and248 Mobi source guards must remain satisfied')
    report.update(source_boundaries=reference(boundary),back250_exact_reversal_restores249=True,
        back_reversal_sha256=restored,AX_node_dispatch_exactly249=True,
        normal_capture_mode_and_graph_equality_unchanged=True,Back_post_proof_complete_graph_required=True,
        original_v6_root_reply_and_failure_receipts_exactly249=True,resource_cleanup_exactly249=True,
        inherited_history_guard=prior,inherited_history_builder=reference(prior_builder),
        inherited_history_source_boundaries=reference(prior_boundary),
        inherited_mobi_builder=prior['inherited_mobi_builder'],
        inherited_mobi_source_boundaries=prior['inherited_mobi_source_boundaries'],
        inherited249_and248_guards_unchanged_and_executed=True,
        node_dispatch_confirmation_native_and_cleanup_unchanged=True)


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
    cmd = [str(tools['bwrap']), '--die-with-parent', '--unshare-net', '--ro-bind', '/', '/', '--tmpfs', '/home/qq', '--tmpfs', '/tmp', '--dir', str(toolroot.parent), '--ro-bind', str(toolroot), str(toolroot), '--dir', str(STAGE), '--dir', str(BASE.parent), '--ro-bind', str(BASE), str(BASE), '--ro-bind', str(BASE.parent/'build249.py'), str(BASE.parent/'build249.py'), '--ro-bind', str(BASE.parent/'SOURCE-BOUNDARIES.json'), str(BASE.parent/'SOURCE-BOUNDARIES.json'), '--dir', '/home/qq/hepta-2817368e-integrated248-r2', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/build-r1', '/home/qq/hepta-2817368e-integrated248-r2/build-r1', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/build248.py', '/home/qq/hepta-2817368e-integrated248-r2/build248.py', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/SOURCE-BOUNDARIES.json', '/home/qq/hepta-2817368e-integrated248-r2/SOURCE-BOUNDARIES.json', '--dir', '/home/qq/hepta-2817368e-integrated247-r3', '--ro-bind', '/home/qq/hepta-2817368e-integrated247-r3/build-r1', '/home/qq/hepta-2817368e-integrated247-r3/build-r1', '--ro-bind', str(STAGE / 'compiler-dependencies'), str(STAGE / 'compiler-dependencies'), '--ro-bind', str(STAGE / 'PUBLIC-DEPENDENCIES.json'), str(STAGE / 'PUBLIC-DEPENDENCIES.json'), '--dir', str(work.parent), '--bind', str(work), str(work), '--dev', '/dev', '--proc', '/proc', '--chdir', str(work), '--', '/usr/bin/python3', '-I', '-B', str(here), '--inside', '--patch-directory', str(args.patch_directory), '--output', str(args.output)]
    return subprocess.call(cmd, env=env)

def native_baseline(baseline_result, report):
    """Reuse all 44 members of the pinned frozen249 APK; execute no native code."""
    inventory=baseline_result['native_payload_inventory']
    need(len(inventory)==44 and digest(json.dumps(inventory,sort_keys=True,separators=(',',':')).encode())==NATIVE_INVENTORY_SHA256,
         'Complete frozen249 native inventory required')
    report.update(native_payload_unchanged=True,changed_native_members=[],model_pins_unchanged=True,
                  native_worker_reused_from_frozen249=True)
    return {},[reference(BASE/'hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk')]


def build(args, deps, tools, report):
    baseline_result = json.loads(checked(BASE / 'RESULT.json', PINS['RESULT.json']))
    need(baseline_result.get('schema') == 'hepta249.complete-source-build.v1' and baseline_result.get('passed') is True and (baseline_result.get('version_code') == 249) and (baseline_result.get('java_sources') == 388) and (baseline_result.get('java_classes') == 1756), 'actual completed249 donor receipt required')
    original = json.loads(checked(BASE / 'SOURCE-MANIFEST.json', PINS['SOURCE-MANIFEST.json']))
    need(len(original) == 1522 and source_map(BASE / 'source') == original, 'complete frozen249 source tree differs')
    donor = BASE / 'hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk'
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
    need(manifest.count('android:versionCode="249"') == 1 and manifest.count('android:versionName="0.249.0-geniex013-bg-actions"') == 1, 'exact frozen249 Manifest version attributes required')
    manifest = manifest.replace('android:versionCode="249"', 'android:versionCode="250"', 1)
    manifest = manifest.replace('android:versionName="0.249.0-geniex013-bg-actions"', 'android:versionName="0.250.0-geniex013-bg-actions"', 1)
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
    need(len(original_java) == 388 and all(name.startswith('src/') and name.endswith('.java') for name in added_sources) and len(sources) == len(original_java) + len(added_sources) == 388, 'complete388 production Java set unchanged; no new Java helper source')
    report.update(baseline_java_sources=len(original_java), expected_java_sources=len(original_java) + len(added_sources))
    run('full-javac', [tools['javac'], '--release', '8', '-proc:none', '-implicit:none', '-sourcepath', '', '-encoding', 'UTF-8', '-cp', os.pathsep.join(map(str, deps)), '-d', classes, *sources])
    jar = out / 'compiled-app.jar'
    with zipfile.ZipFile(jar, 'x', zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for path in sorted(classes.rglob('*.class')):
            item = zipfile.ZipInfo(path.relative_to(classes).as_posix(), (1980, 1, 1, 0, 0, 0))
            item.external_attr = 33188 << 16
            archive.writestr(item, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    old_classes, new_classes = (zip_map(BASE / 'compiled-app.jar'), zip_map(jar))
    need(len(old_classes) == 1756, 'complete frozen249 baseline1756 class membership required')
    changed_classes = sorted((n for n in set(old_classes) | set(new_classes) if old_classes.get(n) != new_classes.get(n)))
    allowed_families = set(ALLOWED_CHANGED_FAMILIES)
    verify_session_routing_change(source,jar,report)
    need(changed_classes and all(class_family(name) in allowed_families for name in changed_classes), 'unrelated compiled class changed')
    need(all(name + '.class' in new_classes for name in allowed_families), 'reviewed production top-level class missing')
    need(all(any(class_family(name) == family for name in changed_classes) for family in allowed_families), 'declared changed source or inline consumer did not change')
    inventory = dict(schema='hepta250.changed-classes.v1', baseline=reference(BASE / 'compiled-app.jar'), compiled=reference(jar), allowed_source_families=sorted(allowed_families), allowed_changed_families=ALLOWED_CHANGED_FAMILIES, unchanged_class_count=len(new_classes) - len(changed_classes), baseline_count=len(old_classes), current_count=len(new_classes), added=sorted(set(new_classes) - set(old_classes)), removed=sorted(set(old_classes) - set(new_classes)), changed=[dict(name=name, before=old_classes.get(name), after=new_classes.get(name)) for name in changed_classes], unrelated_classes_byte_identical=True)
    put(out / 'CHANGED-CLASSES.json', inventory)
    report.update(compiled_app=reference(jar), java_sources=len(sources), java_classes=len(new_classes), baseline_java_classes=len(old_classes), changed_classes=changed_classes, allowed_changed_families=ALLOWED_CHANGED_FAMILIES, unchanged_class_count=len(new_classes) - len(changed_classes), changed_class_inventory=reference(out / 'CHANGED-CLASSES.json'), unrelated_classes_byte_identical=True, full_java_compilation=True)
    spec = importlib.util.spec_from_file_location('actual250_build_identity', source / 'tools/build_identity.py')
    identity = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(identity)
    asset = (json.dumps(dict(schema='hepta.actual-build-inputs.v1', version_code=250, source_inputs=identity.source_inputs(source), build_configuration=identity.build_configuration(source, 'diagnostic')), ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()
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
    need({n: value for n, value in base_payload.items() if n.startswith('lib/')} == baseline_result['native_payload_inventory'], 'frozen249 donor native payload differs from its complete receipt')
    resource_names = {n for n in base_payload if n in ('AndroidManifest.xml', 'resources.arsc') or n.startswith('res/')}
    need(set(resources) == resource_names and all((resources[n] == base_payload[n] for n in resources if n != 'AndroidManifest.xml')), 'unchanged resources differ')
    overrides = {'classes.dex': (dex / 'classes.dex').read_bytes(), 'assets/hepta-build-identity.json': asset, **native_overrides}
    unaligned = out / ('hepta-local-' + VERSION + '-unaligned.apk')
    with zipfile.ZipFile(donor) as base, zipfile.ZipFile(out / 'resource-base.apk') as res, zipfile.ZipFile(unaligned, 'x', zipfile.ZIP_DEFLATED) as target:
        need(not any((signature_member(n) for n in base.namelist())), 'frozen249 donor must be unsigned')
        for item in base.infolist():
            name = item.filename
            raw = overrides[name] if name in overrides else res.read(name) if name in resources else base.read(name)
            target.writestr(copy.copy(item), raw)
    payload = zip_map(unaligned)
    changed = sorted((n for n in base_payload if payload.get(n) != base_payload[n]))
    need(set(payload) == set(base_payload) and changed == sorted(['AndroidManifest.xml', 'assets/hepta-build-identity.json', 'classes.dex', *native_overrides]), 'undeclared APK change')
    natives = [n for n in payload if n.startswith('lib/')]
    need(len(natives) == 44 and not native_overrides and all(payload[n] == base_payload[n] for n in natives), 'all44 frozen native members must remain byte-identical')
    need(payload['classes2.dex'] == base_payload['classes2.dex'], 'dependency DEX changed')
    apk = out / ('hepta-local-' + VERSION + '-unsigned.apk')
    run('zipalign', [tools['zipalign'], '-p', '-f', '4', unaligned, apk])
    run('verify-alignment', [tools['zipalign'], '-c', '-p', '4', apk])
    need(zip_map(apk) == payload, 'alignment changed APK payload')
    badging = run('aapt-badging', [tools['aapt2'], 'dump', 'badging', apk]).decode()
    need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging) == [('org.trillionnium.hepta.local', '250', VERSION)], 'actual APK identity differs')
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
    for key in ('builder_source', 'runtime_module_image', 'candidate_manifest', 'source_boundaries', 'inherited_mobi_builder', 'inherited_mobi_source_boundaries', 'inherited_history_builder', 'inherited_history_source_boundaries'):
        need(reference(Path(report[key]['path'])) == report[key], 'controlled build input changed: ' + key)
    checked(Path(__file__).resolve().parent / 'CANDIDATE-MANIFEST.json', (CANDIDATE_MANIFEST_BYTES, CANDIDATE_MANIFEST_SHA256))
    report['builder_input_postguard_passed'] = True
    report.update(passed=True, unsigned_apk=reference(apk), changed_apk_members=changed,
        unchanged_native_members=44, changed_native_member_count=0, native_payload_updated=False,
        default_provider_changed=False, physical_DSP_qualified=False, full_model_qualified=False,
        frozen249_unchanged=True, retained_final_current_join=True, normal_stale_once_full_read=True,
        general_normal_cleanup_ms=5000, normal_cleanup_sample_ms=1500, general_close_request_ms=7000,
        mobi_bound_observation_routing=True, accepted_returned_history=True, exact_calculator_two_keys=True, no_internet_permission=True,
        observation_node_dispatch_and_equality_unchanged=True, back_preparation_revalidated_before_claim=True, dependency_dex_unchanged=True,
        source_postguard_passed=True, build_identity=reference(out / 'hepta-build-identity.json'),
        native_payload_inventory={name: payload[name] for name in sorted(natives)}, dependency_dex=payload['classes2.dex'])

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--patch-directory', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--inside', action='store_true', help=argparse.SUPPRESS)
    args = parser.parse_args()
    work = Path(__file__).resolve().parent
    need(PATCHES and isinstance(CANDIDATE_MANIFEST_SHA256, str) and re.fullmatch('[0-9a-f]{64}', CANDIDATE_MANIFEST_SHA256), 'unbound template: reviewed250 manifest and exact source patches required before execution')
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
    report = dict(schema='hepta250.complete-source-build.v1', passed=False, steps=[], version_code=250, version_name=VERSION, base_version_code=249, candidate_manifest_sha256=CANDIDATE_MANIFEST_SHA256, phone_operations=0, model_executions=0, signed=False, installed=False, native_rebuilt=False, host_regression_executed=False, android_runtime_verified=False, business_verified=False)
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
