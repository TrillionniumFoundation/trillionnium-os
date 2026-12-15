#!/usr/bin/env python3
"""Build unsigned248 from the complete frozen247 closure and seven exact reviewed Java sources.
Preserve every native/model pin, all resources and dependency DEX. No phone, signing or model execution.
"""
import argparse, copy, hashlib, importlib.util, json, os, re, shutil, stat
import subprocess, sys, time, traceback, zipfile
from pathlib import Path
sys.dont_write_bytecode = True
STAGE = Path('/home/qq/hepta-ede0-final226-unified-staging-r1')
BASE = Path('/home/qq/hepta-2817368e-integrated247-r3/build-r1')
VERSION = '0.248.0-geniex013-bg-actions'
PINS = {'RESULT.json': [88857, '6f1f2efbc8aaea78e7748fabaef67d30104f262f64ebc0a3d1ac0f62db79d732'], 'SOURCE-MANIFEST.json': [224847, '36c5b469cc7f3152739554b0c959d410b657808cfb0c8bc69a4c0412cbe0e793'], 'compiled-app.jar': [5181382, '384a2c82b2ba8df5e56c464f2ad5e7f00595d3cc68b1952e00b8eb82bec5cbd8'], 'hepta-local-0.247.0-geniex013-bg-actions-unsigned.apk': [48026239, 'a678c153224b4312330a09e4bf298b3d5e1587d5c533ef52efd21c610bf86f66']}
DEPENDENCIES_SHA = '7ba0441f8ed07ce1db455464afe50aa2f4ce65f3dceed0827d167b9b72f4f5d5'
PATCHES = {'src/org/trillionnium/hepta/background/NormalCleanupReadEvidence.java': {'bytes': 7128, 'sha256': '16ef7ac4ad4922b2453b494e7e469bbf4b999e6487951ba5f97b2e9ffc1adf2d', 'before_sha256': None}, 'src/org/trillionnium/hepta/background/ProfileOwnedTask.java': {'bytes': 233528, 'sha256': '6c3d17aade09b9d5927b661d829f2b4e05cc3403c934f8e5feaf37947c474c9e', 'before_sha256': 'f892049dc2824a307647dbddd422890154e65b9200e3a0bb08423fa7f3849705'}, 'src/org/trillionnium/hepta/background/PublicProfileBusinessAbsenceRecovery.java': {'bytes': 318391, 'sha256': 'c516d90620a2dcc2e8d3d5c257eb9954bf6effd57d508d9e1c7580b1581f9c11', 'before_sha256': '48fb7f856e841ffcca7e39cb20d73b68d4dccf38e4635b1bbefebd2ab3e5655f'}, 'src/org/trillionnium/hepta/local/BackgroundSession.java': {'bytes': 196457, 'sha256': 'cc29979114d23c577b768d96d833a001aa3225a2c95f3b95d3fa3ade60f12bb4', 'before_sha256': '151bb97e297866603b24c105ba6728b6880e7b12801a8427b1c38d16e0a19b5d'}, 'src/org/trillionnium/hepta/local/GeneralAppSession.java': {'bytes': 55570, 'sha256': '7535bbaf744668a3b889dc3d5fa9ed15a70c972b1ec51dfa075ac815dbf9f53a', 'before_sha256': '139f43b8f2fdffc653c33d994a3c87785f998bdd8803fbd82c52aff011ab02f8'}, 'src/org/trillionnium/hepta/local/GeneralAppObservation.java': {'bytes': 68369, 'sha256': 'a1e7d8a2db489c2133625aa4a6bbc8e955de43836278d0544e4b8b293de28268', 'before_sha256': '8918e92fc4e727463c0f381848a2eabc7704b912ad0f88767e627cdca0b99135'}, 'src/org/trillionnium/hepta/local/MainActivity.java': {'bytes': 154090, 'sha256': 'bbc24535a8151abaf58cccc415706c80865baff7d55e33c00ebf18b9e2cdefd6', 'before_sha256': '674727b3a41bd9d1a472c5ce93091b862579a1cd3cb692f9029bd6207e0dea16'}}
ALLOWED_CHANGED_FAMILIES = ['org/trillionnium/hepta/background/NormalCleanupReadEvidence', 'org/trillionnium/hepta/background/ProfileOwnedTask', 'org/trillionnium/hepta/background/PublicProfileBusinessAbsenceRecovery', 'org/trillionnium/hepta/local/BackgroundSession', 'org/trillionnium/hepta/local/GeneralAppObservation', 'org/trillionnium/hepta/local/GeneralAppSession', 'org/trillionnium/hepta/local/MainActivity']
CANDIDATE_MANIFEST_BYTES = 5466
CANDIDATE_MANIFEST_SHA256 = 'bda9a5b6c2a96864c3ad1b6c042e9bb03093e0e6272b5c4c5c628e2d03cb167d'
SOURCE_BOUNDARIES_PIN = [16655, 'e029fde2cad4e5c841d7155dd793289c3fc80200a97040cba4e0354a89dfb2e5']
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
    """Rebase exact routing edits onto frozen247; keep original action boundaries."""
    boundary=Path(__file__).resolve().parent/'SOURCE-BOUNDARIES.json'
    value=json.loads(checked(boundary,SOURCE_BOUNDARIES_PIN))
    need(value.get('schema')=='hepta248.exact-source-boundaries.v1' and value.get('base_version')==247,
         'Frozen247 exact source boundary manifest required')
    expected={'src/org/trillionnium/hepta/local/'+name for name in
              ('GeneralAppSession.java','GeneralAppObservation.java','MainActivity.java')}
    need(len(value['files'])==3 and {row['relative'] for row in value['files']}==expected,
         'Exactly three reviewed Mobi source boundaries required')
    for row in value['files']:
        rel=row['relative']; before=raw_file(BASE/'source'/rel).decode(); after=raw_file(source/rel).decode()
        need(digest(before.encode())==row['before_sha256']==PATCHES[rel]['before_sha256']
             and digest(after.encode())==row['after_sha256']==PATCHES[rel]['sha256'],
             'Frozen247 preimage and reviewed248 candidate required: '+rel)
        reconstructed=before
        for old,new in row['replacements']:
            need(isinstance(old,str) and isinstance(new,str) and reconstructed.count(old)==1,
                 'Exact reviewed routing replacement required: '+rel)
            reconstructed=reconstructed.replace(old,new,1)
        need(reconstructed==after,'Unreviewed routing source change: '+rel)
    rel='src/org/trillionnium/hepta/local/GeneralAppSession.java'
    before=raw_file(BASE/'source'/rel).decode();after=raw_file(source/rel).decode()
    begin='    static final class DispatchGate {'
    finish='    static final class Run extends Operation implements GeneralAppResource.Owner {'
    need(before.count(begin)==1 and after.count(begin)==1 and before.count(finish)==1 and after.count(finish)==1,
        'Original dispatch and operation boundaries required')
    need(before.split(begin,1)[1].split(finish,1)[0]==after.split(begin,1)[1].split(finish,1)[0],
        'DispatchGate, DispatchClaim or Operation changed')
    protected=(('        GeneralAppConfirmation awaitConfirmation(','        @Override public void run(){'),
               ('                resource.start();requireCurrent();','        private Round generate('))
    for first,last in protected:
        need(all(text.count(first)==1 and text.count(last)==1 for text in (before,after)),
             'Exact Session protected lifecycle boundaries required')
        need(before.split(first,1)[1].split(last,1)[0]==after.split(first,1)[1].split(last,1)[0],
             'Confirmation, cancellation, action loop, cleanup or terminal lifecycle changed')
    suffix='    static final class Round {'
    need(before.count(suffix)==1 and after.count(suffix)==1 and before.split(suffix,1)[1]==after.split(suffix,1)[1],
         'Original Round and recovery lifecycle changed')
    generate='        private Round generate(';tail='                if(cancelled())request.cancel();'
    old_generate=before.split(generate,1)[1].split(suffix,1)[0]
    new_generate=after.split(generate,1)[1].split(suffix,1)[0]
    need(old_generate.count(tail)==1 and new_generate.count(tail)==1
         and old_generate.split(tail,1)[1]==new_generate.split(tail,1)[1],
         'Model callback acceptance, response evidence or request cleanup changed')
    rel='src/org/trillionnium/hepta/local/GeneralAppObservation.java'
    old_observation=raw_file(BASE/'source'/rel).decode();observation=raw_file(source/rel).decode()
    obs_begin='    static void requireDecisionDomain(';obs_end='    private static void need(boolean b,String code)throws Exception{'
    slices=[]
    for text in (old_observation,observation):
        need(text.count(obs_begin)==1 and text.count(obs_end)==1,'Exact Observation action boundaries required')
        slices.append(text[text.index(obs_begin):text.index(obs_end)])
    need(slices[0]==slices[1] and digest(slices[0].encode())=='18a27a0718af7ea1918793a78c98d02d4315bf1829978e530508566dafa31da9',
         'Observation decision or dispatch changed from frozen247')
    report.update(session248_exact_replacements_on247=True,source_boundaries=reference(boundary),
                  observation248_dispatch_exactly247=True,session_routing_source_change_reviewed=True,
                  session_action_lifecycle_source_unchanged=True)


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
    cmd = [str(tools['bwrap']), '--die-with-parent', '--unshare-net', '--ro-bind', '/', '/', '--tmpfs', '/home/qq', '--tmpfs', '/tmp', '--dir', str(toolroot.parent), '--ro-bind', str(toolroot), str(toolroot), '--dir', str(STAGE), '--dir', str(BASE.parent), '--ro-bind', str(BASE), str(BASE), '--ro-bind', str(STAGE / 'compiler-dependencies'), str(STAGE / 'compiler-dependencies'), '--ro-bind', str(STAGE / 'PUBLIC-DEPENDENCIES.json'), str(STAGE / 'PUBLIC-DEPENDENCIES.json'), '--dir', str(work.parent), '--bind', str(work), str(work), '--dev', '/dev', '--proc', '/proc', '--chdir', str(work), '--', '/usr/bin/python3', '-I', '-B', str(here), '--inside', '--patch-directory', str(args.patch_directory), '--output', str(args.output)]
    return subprocess.call(cmd, env=env)

def native_baseline(baseline_result, report):
    """Reuse all 44 members of the pinned frozen247 APK; execute no native code."""
    inventory=baseline_result['native_payload_inventory']
    need(len(inventory)==44 and digest(json.dumps(inventory,sort_keys=True,separators=(',',':')).encode())==NATIVE_INVENTORY_SHA256,
         'Complete frozen247 native inventory required')
    report.update(native_payload_unchanged=True,changed_native_members=[],model_pins_unchanged=True,
                  native_worker_reused_from_frozen247=True)
    return {},[reference(BASE/'hepta-local-0.247.0-geniex013-bg-actions-unsigned.apk')]


def build(args, deps, tools, report):
    baseline_result = json.loads(checked(BASE / 'RESULT.json', PINS['RESULT.json']))
    need(baseline_result.get('schema') == 'hepta247.native-pr122-build.v1' and baseline_result.get('passed') is True and (baseline_result.get('version_code') == 247) and (baseline_result.get('java_sources') == 385) and (baseline_result.get('java_classes') == 1750), 'actual completed247 donor receipt required')
    original = json.loads(checked(BASE / 'SOURCE-MANIFEST.json', PINS['SOURCE-MANIFEST.json']))
    need(len(original) == 1519 and source_map(BASE / 'source') == original, 'complete frozen247 source tree differs')
    donor = BASE / 'hepta-local-0.247.0-geniex013-bg-actions-unsigned.apk'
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
    need(manifest.count('android:versionCode="247"') == 1 and manifest.count('android:versionName="0.247.0-geniex013-bg-actions"') == 1, 'exact frozen247 Manifest version attributes required')
    manifest = manifest.replace('android:versionCode="247"', 'android:versionCode="248"', 1)
    manifest = manifest.replace('android:versionName="0.247.0-geniex013-bg-actions"', 'android:versionName="0.248.0-geniex013-bg-actions"', 1)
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
    need(len(original_java) == 385 and all(name.startswith('src/') and name.endswith('.java') for name in added_sources) and len(sources) == len(original_java) + len(added_sources) == 386, 'complete385 production Java set plus exact one declared helper required')
    report.update(baseline_java_sources=len(original_java), expected_java_sources=len(original_java) + len(added_sources))
    run('full-javac', [tools['javac'], '--release', '8', '-proc:none', '-implicit:none', '-sourcepath', '', '-encoding', 'UTF-8', '-cp', os.pathsep.join(map(str, deps)), '-d', classes, *sources])
    jar = out / 'compiled-app.jar'
    with zipfile.ZipFile(jar, 'x', zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for path in sorted(classes.rglob('*.class')):
            item = zipfile.ZipInfo(path.relative_to(classes).as_posix(), (1980, 1, 1, 0, 0, 0))
            item.external_attr = 33188 << 16
            archive.writestr(item, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    old_classes, new_classes = (zip_map(BASE / 'compiled-app.jar'), zip_map(jar))
    need(len(old_classes) == 1750, 'complete frozen247 baseline1750 class membership required')
    changed_classes = sorted((n for n in set(old_classes) | set(new_classes) if old_classes.get(n) != new_classes.get(n)))
    allowed_families = set(ALLOWED_CHANGED_FAMILIES)
    verify_session_routing_change(source,jar,report)
    need(changed_classes and all(class_family(name) in allowed_families for name in changed_classes), 'unrelated compiled class changed')
    need(all(name + '.class' in new_classes for name in allowed_families), 'reviewed production top-level class missing')
    need(all(any(class_family(name) == family for name in changed_classes) for family in allowed_families), 'declared changed source or inline consumer did not change')
    inventory = dict(schema='hepta248.changed-classes.v1', baseline=reference(BASE / 'compiled-app.jar'), compiled=reference(jar), allowed_source_families=sorted(allowed_families), allowed_changed_families=ALLOWED_CHANGED_FAMILIES, unchanged_class_count=len(new_classes) - len(changed_classes), baseline_count=len(old_classes), current_count=len(new_classes), added=sorted(set(new_classes) - set(old_classes)), removed=sorted(set(old_classes) - set(new_classes)), changed=[dict(name=name, before=old_classes.get(name), after=new_classes.get(name)) for name in changed_classes], unrelated_classes_byte_identical=True)
    put(out / 'CHANGED-CLASSES.json', inventory)
    report.update(compiled_app=reference(jar), java_sources=len(sources), java_classes=len(new_classes), baseline_java_classes=len(old_classes), changed_classes=changed_classes, allowed_changed_families=ALLOWED_CHANGED_FAMILIES, unchanged_class_count=len(new_classes) - len(changed_classes), changed_class_inventory=reference(out / 'CHANGED-CLASSES.json'), unrelated_classes_byte_identical=True, full_java_compilation=True)
    spec = importlib.util.spec_from_file_location('actual248_build_identity', source / 'tools/build_identity.py')
    identity = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(identity)
    asset = (json.dumps(dict(schema='hepta.actual-build-inputs.v1', version_code=248, source_inputs=identity.source_inputs(source), build_configuration=identity.build_configuration(source, 'diagnostic')), ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()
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
    need({n: value for n, value in base_payload.items() if n.startswith('lib/')} == baseline_result['native_payload_inventory'], 'frozen247 donor native payload differs from its complete receipt')
    resource_names = {n for n in base_payload if n in ('AndroidManifest.xml', 'resources.arsc') or n.startswith('res/')}
    need(set(resources) == resource_names and all((resources[n] == base_payload[n] for n in resources if n != 'AndroidManifest.xml')), 'unchanged resources differ')
    overrides = {'classes.dex': (dex / 'classes.dex').read_bytes(), 'assets/hepta-build-identity.json': asset, **native_overrides}
    unaligned = out / ('hepta-local-' + VERSION + '-unaligned.apk')
    with zipfile.ZipFile(donor) as base, zipfile.ZipFile(out / 'resource-base.apk') as res, zipfile.ZipFile(unaligned, 'x', zipfile.ZIP_DEFLATED) as target:
        need(not any((signature_member(n) for n in base.namelist())), 'frozen247 donor must be unsigned')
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
    need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging) == [('org.trillionnium.hepta.local', '248', VERSION)], 'actual APK identity differs')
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
    for key in ('builder_source', 'runtime_module_image', 'candidate_manifest', 'source_boundaries'):
        need(reference(Path(report[key]['path'])) == report[key], 'controlled build input changed: ' + key)
    checked(Path(__file__).resolve().parent / 'CANDIDATE-MANIFEST.json', (CANDIDATE_MANIFEST_BYTES, CANDIDATE_MANIFEST_SHA256))
    report['builder_input_postguard_passed'] = True
    report.update(passed=True, unsigned_apk=reference(apk), changed_apk_members=changed,
        unchanged_native_members=44, changed_native_member_count=0, native_payload_updated=False,
        default_provider_changed=False, physical_DSP_qualified=False, full_model_qualified=False,
        frozen247_unchanged=True, retained_final_current_join=True, normal_stale_once_full_read=True,
        general_normal_cleanup_ms=5000, normal_cleanup_sample_ms=1500, general_close_request_ms=7000,
        mobi_bound_observation_routing=True, no_internet_permission=True,
        observation_dispatch_and_equality_unchanged=True, dependency_dex_unchanged=True,
        source_postguard_passed=True, build_identity=reference(out / 'hepta-build-identity.json'),
        native_payload_inventory={name: payload[name] for name in sorted(natives)}, dependency_dex=payload['classes2.dex'])

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--patch-directory', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--inside', action='store_true', help=argparse.SUPPRESS)
    args = parser.parse_args()
    work = Path(__file__).resolve().parent
    need(PATCHES and isinstance(CANDIDATE_MANIFEST_SHA256, str) and re.fullmatch('[0-9a-f]{64}', CANDIDATE_MANIFEST_SHA256), 'unbound template: reviewed248 manifest and exact source patches required before execution')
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
    report = dict(schema='hepta248.complete-source-build.v1', passed=False, steps=[], version_code=248, version_name=VERSION, base_version_code=247, candidate_manifest_sha256=CANDIDATE_MANIFEST_SHA256, phone_operations=0, model_executions=0, signed=False, installed=False, native_rebuilt=False, host_regression_executed=False, android_runtime_verified=False, business_verified=False)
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
