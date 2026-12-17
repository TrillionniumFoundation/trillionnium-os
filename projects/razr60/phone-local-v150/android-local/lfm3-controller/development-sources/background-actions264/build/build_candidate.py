#!/usr/bin/python3
"""Build all candidate Java/resources in isolation; retain the pinned native artifacts."""
import argparse
import copy
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import sys
import time
import traceback
import zipfile


def need(ok, reason):
    if not ok:
        raise RuntimeError(reason)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def raw(path):
    path = Path(path)
    need(path.is_absolute() and path.resolve() == path, 'absolute nonsymlink file required')
    before = path.lstat()
    need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1, 'single-link regular file required')
    data = path.read_bytes()
    after = path.lstat()
    need(len(data) == after.st_size and all(getattr(before, k) == getattr(after, k)
         for k in ('st_dev', 'st_ino', 'st_size', 'st_mtime_ns', 'st_ctime_ns')),
         'input changed during read: ' + str(path))
    return data


def ref(path):
    data = raw(path)
    return {'path': str(path), 'bytes': len(data), 'sha256': sha(data)}


def checked(path, pin):
    data = raw(path)
    need((len(data), sha(data)) == (pin['bytes'], pin['sha256']), 'pinned input differs: ' + str(path))
    return data


def encoded(value):
    return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()


def put(path, data):
    path = Path(path)
    need(path.is_absolute() and path.resolve() == path, 'canonical output path required')
    with path.open('xb') as stream:
        stream.write(data)
        stream.flush()
        os.fsync(stream.fileno())
    need(raw(path) == data, 'created file read-back differs')
    fd = os.open(path.parent, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(fd)
    finally:
        os.close(fd)
    return ref(path)


def relative(root, name):
    value = Path(name)
    need(name and not value.is_absolute() and '..' not in value.parts
         and value.as_posix() == name, 'unsafe relative path')
    return root / value


def source_map(root):
    result = {}
    for path in sorted(root.rglob('*')):
        need(not path.is_symlink(), 'source symlink refused')
        if path.is_file():
            result[path.relative_to(root).as_posix()] = sha(raw(path))
        else:
            need(path.is_dir(), 'special source object refused')
    return result


def zip_map(path):
    result = {}
    with zipfile.ZipFile(path) as archive:
        for info in archive.infolist():
            relative(Path('/'), info.filename)
            need(not info.is_dir() and info.filename not in result, 'duplicate or directory ZIP entry')
            data = archive.read(info)
            result[info.filename] = {'bytes': len(data), 'sha256': sha(data)}
    return result


def signed_member(name):
    name = name.upper()
    return name == 'META-INF/MANIFEST.MF' or (name.startswith('META-INF/') and
        (name.endswith(('.SF', '.RSA', '.DSA', '.EC')) or name.split('/')[-1].startswith('SIG-')))


def inputs(root, lock):
    need(lock['schema'] == 'hepta.product264.closed-candidate.v1'
         and lock['version_code'] == 264 and lock['version_name'] == '0.264.0-local-bg-launch-cleanup',
         'reviewed candidate identity differs')
    need(lock['source_members'] == len(lock['source_files']) and lock['java_sources'] >= 400
         and lock['baseline_java_classes'] == 1781 and lock['payload_members'] == 69,
         'complete source/artifact census differs')
    need(lock['historical_builder_dependencies'] == [], 'historical builders are not inputs')
    need(source_map(root / 'source') == lock['source_files'], 'complete candidate source differs')
    need(json.loads(raw(root / 'SOURCE-MANIFEST.json')) == lock['source_files'], 'source manifest differs')
    for name, pin in lock['retained_files'].items():
        checked(relative(root, name), pin)
    for pin in lock['external_tools'].values():
        checked(Path(pin['path']), pin)
    pin = lock['runtime_module_image']
    checked(Path(pin['path']), pin)
    need(len(lock['compiler_dependencies']) == 8, 'eight compiler dependencies required')
    compact_worker = 'lib/arm64-v8a/libhepta_local_runner.so'
    need(len(lock['native_payload_inventory']) == 45 and len(lock['retained_native_inventory']) == 32
         and len(lock['native_replacements']) == 11 and len(lock['native_source_paths']) == 13
         and lock['native_additions'] == ['lib/arm64-v8a/libhepta_qwen4_054_runner.so']
         and lock['native_overrides'] == [compact_worker],
         'the original native cohort and sole reviewed compact worker override are required')
    frozen_native = lock['native_baseline262_inventory']
    need(len(frozen_native) == 45 and set(lock['native_payload_inventory']) == set(frozen_native)
         and {n for n in frozen_native if lock['native_payload_inventory'][n] != frozen_native[n]} == {compact_worker},
         'only the pinned text worker may differ from frozen262')
    need(lock['native_payload_inventory'][compact_worker] == lock['local_text_native_producer']['worker']
         and compact_worker not in lock['retained_native_inventory'], 'compact worker pin or retention differs')
    need(len(lock['native_baseline258_inventory']) == 44
         and all(frozen_native.get(n) == p for n,p in lock['native_baseline258_inventory'].items())
         and set(frozen_native) == set(lock['native_baseline258_inventory']) | set(lock['native_additions']),
         'original 258 native inventory identity changed')
    for generation in (259, 260, 261):
        need(lock['native_baseline%d_inventory' % generation] == frozen_native,
             'historical native inventory identity changed: ' + str(generation))
    need(lock['native_baseline263_inventory'] == lock['native_payload_inventory']
         and len(lock['native_baseline263_inventory']) == 45,
         'this Java-only release must retain the complete frozen263 native cohort')
    need(lock['target_page_size_bytes'] == 4096 and lock['portable_to_16k_page_devices'] is False,
         'qualified page scope differs')
    return ([relative(root, name) for name in lock['compiler_dependencies']],
            {name: Path(pin['path']) for name, pin in lock['external_tools'].items()})


def class_prefixes(paths):
    return [name[len('src/'):-len('.java')] for name in paths
            if name.startswith('src/') and name.endswith('.java')]


def belongs(name, prefixes):
    return any(name == p + '.class' or name.startswith(p + '$') for p in prefixes)


def build(root, out, lock, deps, tools, report, comparison):
    source = root / 'source'
    donor = root / 'reference255/payload.apk'
    baseline_jar = root / 'reference255/compiled-app.jar'
    env = dict(PATH='/usr/bin:/bin', LANG='C.UTF-8', LC_ALL='C.UTF-8', TMPDIR=str(out / 'tmp'))

    def run(label, command, timeout=300):
        command = list(map(str, command))
        process = subprocess.run(command, env=env, stdin=subprocess.DEVNULL,
                                 capture_output=True, timeout=timeout)
        stdout = put(out / (label + '.stdout'), process.stdout)
        stderr = put(out / (label + '.stderr'), process.stderr)
        report['steps'].append({'label': label, 'argv': command, 'exit_code': process.returncode,
                                'stdout': stdout, 'stderr': stderr})
        need(process.returncode == 0, 'build step failed: ' + label)
        return process.stdout

    sources = sorted((source / 'src').rglob('*.java'))
    need(len(sources) == lock['java_sources'], 'complete Java source count differs')
    classes = out / 'classes'
    classes.mkdir()
    run('javac', [tools['javac'], '--release', '8', '-proc:none', '-implicit:none', '-sourcepath', '',
                  '-encoding', 'UTF-8', '-cp', os.pathsep.join(map(str, deps)), '-d', classes, *sources])
    jar = out / 'compiled-app.jar'
    with zipfile.ZipFile(jar, 'x', zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for path in sorted(classes.rglob('*.class')):
            info = zipfile.ZipInfo(path.relative_to(classes).as_posix(), (1980, 1, 1, 0, 0, 0))
            info.external_attr = 33188 << 16
            archive.writestr(info, raw(path), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    old_classes, new_classes = zip_map(baseline_jar), zip_map(jar)
    need(len(old_classes) == 1781 and set(old_classes) <= set(new_classes), 'baseline classes missing')
    changed = sorted(n for n in old_classes if old_classes[n] != new_classes[n])
    added = sorted(set(new_classes) - set(old_classes))
    changed_prefixes = class_prefixes(lock['source_delta']['changed'])
    added_prefixes = class_prefixes(lock['source_delta']['added'])
    need(all(belongs(name, changed_prefixes) for name in changed), 'unmodified Java class changed')
    need(all(belongs(name, added_prefixes + changed_prefixes) for name in added), 'unreviewed Java class added')
    need(added and any(name.startswith('org/trillionnium/hepta/local/Mobi054') for name in added),
         'candidate runtime classes missing')
    class_report = {'baseline_classes': len(old_classes), 'candidate_classes': len(new_classes),
        'changed': changed, 'added': added, 'removed': [],
        'unchanged_baseline_classes': len(old_classes) - len(changed),
        'all_unmodified_source_classes_byte_identical': True}
    put(out / 'CLASS-DELTA.json', encoded(class_report))
    previous_classes = zip_map(root / 'reference-qwen258/compiled-app.jar')
    prior_changed = sorted(n for n in previous_classes if new_classes.get(n) != previous_classes[n])
    prior_added = sorted(set(new_classes) - set(previous_classes))
    need(set(previous_classes) <= set(new_classes), 'qualified Qwen4 candidate class removed')
    version_prefixes = class_prefixes(lock['delta_from_qualified_qwen258'])
    need(all(belongs(n, version_prefixes) for n in prior_changed + prior_added),
         '264 class outside reviewed final overlays changed')
    report['from_qualified_qwen258'] = dict(changed=prior_changed, added=prior_added,
        removed=[], untouched_classes_byte_identical=len(previous_classes) - len(prior_changed),
        baseline_jar=ref(root / 'reference-qwen258/compiled-app.jar'))

    frozen259 = zip_map(root / 'reference259/compiled-app.jar')
    changed259 = sorted(name for name in frozen259 if frozen259[name] != new_classes.get(name))
    added259 = sorted(set(new_classes) - set(frozen259))
    need(set(frozen259) <= set(new_classes) and changed259
         and all(belongs(name, class_prefixes(lock['delta_from_frozen259']))
                 for name in changed259 + added259), 'class outside reviewed source overlays changed from 259')
    report['from_frozen259'] = dict(changed=changed259, added=added259, removed=[],
        untouched_classes_byte_identical=len(frozen259) - len(changed259),
        baseline_jar=ref(root / 'reference259/compiled-app.jar'), native_members_byte_identical=44)

    frozen260 = zip_map(root / 'reference260/compiled-app.jar')
    changed260 = sorted(name for name in frozen260 if frozen260[name] != new_classes.get(name))
    added260 = sorted(set(new_classes) - set(frozen260))
    need(set(frozen260) <= set(new_classes) and changed260
         and all(belongs(name, class_prefixes(lock['delta_from_frozen260']))
                 for name in changed260 + added260), 'class outside the three approved Java overlays changed from 260')
    report['from_frozen260'] = dict(changed=changed260, added=added260, removed=[],
        untouched_classes_byte_identical=len(frozen260) - len(changed260),
        baseline_jar=ref(root / 'reference260/compiled-app.jar'), native_members_byte_identical=44)

    frozen261 = zip_map(root / 'reference261/compiled-app.jar')
    changed261 = sorted(name for name in frozen261 if frozen261[name] != new_classes.get(name))
    added261 = sorted(set(new_classes) - set(frozen261))
    need(set(frozen261) <= set(new_classes) and changed261
         and all(belongs(name, class_prefixes(lock['delta_from_frozen261']))
                 for name in changed261 + added261), 'class outside reviewed Java overlays changed from 261')
    report['from_frozen261'] = dict(changed=changed261, added=added261, removed=[],
        untouched_classes_byte_identical=len(frozen261) - len(changed261),
        baseline_jar=ref(root / 'reference261/compiled-app.jar'), native_members_byte_identical=44)

    frozen262 = zip_map(root / 'reference262/compiled-app.jar')
    changed262 = sorted(name for name in frozen262 if frozen262[name] != new_classes.get(name))
    added262 = sorted(set(new_classes) - set(frozen262))
    need(set(frozen262) <= set(new_classes) and changed262
         and all(belongs(name, class_prefixes(lock['delta_from_frozen262']))
                 for name in changed262 + added262), 'class outside reviewed Java overlays changed from 262')
    need(added262 == sorted([
        'org/trillionnium/hepta/background/GeneralAppStartupTrace$1.class',
        'org/trillionnium/hepta/background/GeneralAppStartupTrace$Channel.class',
        'org/trillionnium/hepta/background/GeneralAppStartupTrace$Close.class',
        'org/trillionnium/hepta/background/GeneralAppStartupTrace.class',
        'org/trillionnium/hepta/local/Qwen35CompactDecision.class'] + lock['expected_added_classes_from_frozen263']),
         'only the exact reviewed historical and current source classes may be added from frozen262')
    report['from_frozen262'] = dict(changed=changed262, added=added262, removed=[],
        untouched_classes_byte_identical=len(frozen262) - len(changed262),
        baseline_jar=ref(root / 'reference262/compiled-app.jar'), native_members_byte_identical=44)

    frozen263 = zip_map(root / 'reference263/compiled-app.jar')
    changed263 = sorted(name for name in frozen263 if frozen263[name] != new_classes.get(name))
    added263 = sorted(set(new_classes) - set(frozen263))
    need(set(frozen263) <= set(new_classes) and changed263
         and all(belongs(name, class_prefixes(lock['delta_from_frozen263']))
                 for name in changed263 + added263), 'class outside reviewed source overlays changed from 263')
    need(added263 == lock['expected_added_classes_from_frozen263'],
         'new class closure differs from the separately qualified overlays')
    need(lock['native_baseline263_inventory'] == lock['native_payload_inventory'],
         'native cohort must remain byte-identical to frozen263')
    report['from_frozen263'] = dict(changed=changed263, added=added263, removed=[],
        untouched_classes_byte_identical=len(frozen263) - len(changed263),
        baseline_jar=ref(root / 'reference263/compiled-app.jar'), native_members_byte_identical=45)

    spec = importlib.util.spec_from_file_location('candidate_build_identity', source / 'tools/build_identity.py')
    identity = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(identity)
    asset = encoded({'schema': 'hepta.actual-build-inputs.v1', 'version_code': lock['version_code'],
        'source_inputs': identity.source_inputs(source),
        'build_configuration': identity.build_configuration(source, 'diagnostic')})
    android = next(path for path in deps if path.name == 'android.jar')
    dex = out / 'app-dex'
    dex.mkdir()
    command = [tools['java'], '-Xmx768m', '-cp', tools['d8'], 'com.android.tools.r8.D8', '--release',
               '--min-api', '30', '--lib', android, '--output', dex]
    for path in deps:
        if path.name not in ('android.jar', 'json-20240303.jar'):
            command += ['--classpath', path]
    run('d8', command + [jar])
    need(sorted(path.name for path in dex.iterdir()) == ['classes.dex'], 'one application DEX required')
    run('aapt-compile', [tools['aapt2'], 'compile', '--dir', source / 'res', '-o', out / 'resources.zip'])
    run('aapt-link', [tools['aapt2'], 'link', '-I', android, '--manifest', source / 'AndroidManifest.xml',
                      '-o', out / 'resources.apk', '--debug-mode', out / 'resources.zip'])
    resources, baseline = zip_map(out / 'resources.apk'), zip_map(donor)
    need(baseline == lock['baseline_payload'] and len(baseline) == 68, 'baseline payload differs')
    names = {name for name in baseline if name in ('AndroidManifest.xml', 'resources.arsc') or name.startswith('res/')}
    need(set(resources) == names, 'resource member set changed')
    need(all(resources[name] == baseline[name] for name in names if name != 'AndroidManifest.xml'),
         'unmodified resource bytes changed')
    native_data = {name: checked(relative(root, path), lock['native_payload_inventory'][name])
                   for name, path in lock['native_source_paths'].items()}
    overrides = {'classes.dex': raw(dex / 'classes.dex'), 'assets/hepta-build-identity.json': asset}
    candidate_payload = dict(baseline)
    for old, new in lock['native_replacements'].items():
        need(old in candidate_payload and new not in candidate_payload and new in native_data,
             'native replacement map is not disjoint and complete')
        del candidate_payload[old]
        candidate_payload[new] = lock['native_payload_inventory'][new]
    for name in lock['native_additions']:
        need(name not in candidate_payload and name in native_data, 'native addition collides or is absent')
        candidate_payload[name] = lock['native_payload_inventory'][name]
    for name in lock['native_overrides']:
        need(name in candidate_payload and name in native_data
             and candidate_payload[name] == lock['native_baseline262_inventory'][name],
             'compact native override does not bind the original donor member')
        candidate_payload[name] = lock['native_payload_inventory'][name]
    candidate_payload.update(resources)
    candidate_payload.update({name: {'bytes': len(data), 'sha256': sha(data)} for name, data in overrides.items()})
    unaligned = out / 'current-unaligned.apk'
    with zipfile.ZipFile(donor) as old, zipfile.ZipFile(out / 'resources.apk') as res, \
            zipfile.ZipFile(unaligned, 'x', zipfile.ZIP_DEFLATED) as archive:
        need(not any(signed_member(name) for name in old.namelist()), 'unsigned baseline required')
        for info in old.infolist():
            target = lock['native_replacements'].get(info.filename, info.filename)
            copied = copy.copy(info)
            copied.filename = target
            copied.orig_filename = target
            data = (native_data[target] if target in native_data else overrides[target] if target in overrides
                    else res.read(target) if target in resources else old.read(info))
            archive.writestr(copied, data)
        for name in lock['native_additions']:
            info = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
            info.external_attr = 33188 << 16
            archive.writestr(info, native_data[name], compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    need(zip_map(unaligned) == candidate_payload and len(candidate_payload) == 69, 'complete new payload differs')
    apk = out / 'current-unsigned.apk'
    run('zipalign', [tools['zipalign'], '-p', '4', unaligned, apk])
    run('alignment', [tools['zipalign'], '-c', '-p', '4', apk])
    actual = zip_map(apk)
    need(actual == candidate_payload, 'aligned complete payload differs')
    native = {name: pin for name, pin in actual.items() if name.startswith('lib/')}
    need(native == lock['native_payload_inventory'], 'complete candidate native inventory differs')
    need(all(actual[name] == pin for name, pin in lock['retained_native_inventory'].items()),
         'one of the 32 retained native members changed')
    need(actual['classes2.dex'] == lock['secondary_dex'], 'retained secondary DEX changed')
    permissions = run('permissions', [tools['aapt2'], 'dump', 'permissions', apk]).decode()
    need('android.permission.INTERNET' not in permissions, 'external networking permission present')
    badging = run('badging', [tools['aapt2'], 'dump', 'badging', apk]).decode()
    need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging)
         == [('org.trillionnium.hepta.local', str(lock['version_code']), lock['version_name'])],
         'actual package version differs')
    put(out / 'PAYLOAD-MANIFEST.json', encoded(actual))

    fixture_classes = out / 'fixture-classes'
    fixture_classes.mkdir()
    ordered_deps = sorted(deps, key=lambda path: (path.name != 'json-20240303.jar', str(path)))
    fixture_cp = os.pathsep.join(map(str, [jar] + ordered_deps))
    fixture = source / 'tests/mobi054-runtime/Mobi054RuntimeContractHostTest.java'
    run('fixture-compile', [tools['javac'], '--release', '8', '-proc:none', '-implicit:none', '-sourcepath', '',
        '-encoding', 'UTF-8', '-cp', fixture_cp, '-d', fixture_classes, fixture])
    fixture_output = run('fixture-run', [tools['java'], '-cp', str(fixture_classes) + os.pathsep + fixture_cp,
        'org.trillionnium.hepta.local.Mobi054RuntimeContractHostTest'])
    match = re.fullmatch(rb'Mobi054RuntimeContractHostTest PASS checks=([1-9][0-9]*) synthetic_protocol_fixtures=true phone_operations=0 model_executions=0 business_success=false\n', fixture_output)
    need(match is not None and int(match.group(1)) == 78, 'complete product contract fixture did not pass')
    run('same-product-qualification', ['/usr/bin/python3', '-I', '-B',
        source / 'tests/launch256-current-history/qualify_complete.py', '--root', root, '--jar', jar,
        '--out', out / 'qualification'], timeout=300)
    qualification = json.loads(raw(out / 'qualification/RESULT.json'))
    need(qualification['passed'] is True and qualification['product'] == ref(jar),
         'complete-product qualification did not pass for this JAR')
    report['same_product_launch_qualification'] = ref(out / 'qualification/RESULT.json')
    equality = None
    if comparison is not None:
        previous = json.loads(raw(comparison / 'RESULT.json'))
        need(previous['passed'] is True and previous['closure_sha256'] == report['closure_sha256'],
             'comparison build is not a successful build of the identical closure')
        checked(comparison / 'compiled-app.jar', previous['compiled_app'])
        checked(comparison / 'current-unsigned.apk', previous['unsigned_apk'])
        need(raw(jar) == raw(comparison / 'compiled-app.jar'), 'complete rebuilt JAR is not byte-identical')
        need(raw(apk) == raw(comparison / 'current-unsigned.apk'), 'whole rebuilt unsigned APK is not byte-identical')
        need(actual == json.loads(raw(comparison / 'PAYLOAD-MANIFEST.json')), 'all rebuilt payload members differ')
        equality = {'previous_result': ref(comparison / 'RESULT.json'), 'whole_jar_byte_identical': True,
            'whole_unsigned_apk_byte_identical': True, 'all_69_payload_members_byte_identical': True,
            'complete_java_sources_recompiled': len(sources), 'reused_compiler_objects': 0}
    inputs(root, lock)
    report.update(passed=True, version_code=lock['version_code'], version_name=lock['version_name'],
        source_manifest=ref(root / 'SOURCE-MANIFEST.json'), source_members=len(lock['source_files']),
        java_sources=len(sources), java_classes=len(new_classes), whole_java_sources_compiled=len(sources),
        class_delta=class_report, compiled_app=ref(jar), unsigned_apk=ref(apk),
        payload_manifest=ref(out / 'PAYLOAD-MANIFEST.json'), payload_members=len(actual),
        native_members=45, native_members_retained=32, native_members_replaced=11,
        native_members_added=1, native_members_overridden=1,
        native_members_preserved_from258=43, native_members_preserved_from259=44,
        native_members_preserved_from260=44, native_members_preserved_from261=44,
        native_members_preserved_from262=44, native_members_preserved_from263=45,
        local_text_native_producer=lock['local_text_native_producer'],
        native_inventory=native, classes2_dex_retained=True, no_internet_permission=True,
        runtime_manifest_sha256=lock['runtime_manifest_sha256'], native_build_sha256=lock['native_build_sha256'],
        qwen4_native_producer=lock['qwen4_native_producer'],
        target_page_size_bytes=4096, portable_to_16k_page_devices=False,
        synthetic_protocol_fixture={'checks': int(match.group(1)), 'complete_product_jar': ref(jar),
            'passed': True, 'phone_operations': 0, 'model_executions': 0, 'business_success': False},
        independent_rebuild_equality=equality)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--lock-sha256', required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--compare', type=Path)
    parser.add_argument('--inside', action='store_true')
    args = parser.parse_args()
    need(sys.flags.isolated == 1 and sys.dont_write_bytecode and not sys.flags.optimize,
         'python3 -I -B required')
    here = Path(__file__).resolve()
    root, out = here.parent, args.output
    lock_raw = raw(root / 'CLOSURE.json')
    need(sha(lock_raw) == args.lock_sha256, 'closure lock differs')
    lock = json.loads(lock_raw)
    need(out.is_absolute() and out.parent == root and out.resolve() == out
         and re.fullmatch('build-[a-z0-9-]+', out.name) and not out.exists(), 'fresh direct build output required')
    if args.compare is not None:
        need(args.compare.is_absolute() and args.compare.parent == root and args.compare.resolve() == args.compare
             and args.compare != out and re.fullmatch('build-[a-z0-9-]+', args.compare.name),
             'same-root complete comparison build required')
    deps, tools = inputs(root, lock)
    if not args.inside:
        toolroot = Path(lock['toolchain_root'])
        env = dict(PATH='/usr/bin:/bin', LANG='C.UTF-8', LC_ALL='C.UTF-8',
                   HEPTA_CANDIDATE_PARENT_NETNS=os.readlink('/proc/self/ns/net'))
        command = [str(tools['bwrap']), '--die-with-parent', '--unshare-net', '--ro-bind', '/', '/',
            '--tmpfs', '/home/qq', '--tmpfs', '/tmp', '--dir', str(toolroot.parent),
            '--ro-bind', str(toolroot), str(toolroot), '--bind', str(root), str(root),
            '--dev', '/dev', '--proc', '/proc', '--chdir', str(root), '--',
            '/usr/bin/python3', '-I', '-B', str(here), '--inside', '--lock-sha256', args.lock_sha256,
            '--output', str(out)]
        if args.compare is not None:
            command += ['--compare', str(args.compare)]
        return subprocess.call(command, env=env)
    parent = os.environ.get('HEPTA_CANDIDATE_PARENT_NETNS', '')
    need(parent.startswith('net:[') and parent != os.readlink('/proc/self/ns/net')
         and os.stat('/home/qq').st_dev != os.stat(root).st_dev, 'isolated network and home required')
    hidden = lock['historical_roots_hidden']
    need(hidden and all(Path(name).is_absolute() and not Path(name).exists() for name in hidden),
         'historical build directory is visible')
    out.mkdir(mode=0o700)
    (out / 'tmp').mkdir()
    started = time.monotonic()
    report = {'schema': 'hepta.product264.complete-candidate-build.v1', 'passed': False, 'steps': [],
        'closure_sha256': args.lock_sha256, 'builder': ref(here), 'phone_operations': 0,
        'model_executions': 0, 'target_execution': False, 'native_rebuilt': False,
        'signed': False, 'installed': False, 'business_success': False,
        'historical_roots_checked_hidden': hidden, 'historical_build_roots_visible': False,
        'network_namespace_isolated': True, 'receipt_publication': 'create-only-fsync-readback-no-cleanup'}
    try:
        build(root, out, lock, deps, tools, report, args.compare)
    except BaseException as failure:
        report.update(error=type(failure).__name__ + ': ' + str(failure), traceback=traceback.format_exc())
    report['elapsed_seconds'] = time.monotonic() - started
    result = put(out / 'RESULT.json', encoded(report))
    print(json.dumps({'stage': out.name, 'passed': report['passed'], 'result': result,
                      'error': report.get('error')}), flush=True)
    return 0 if report['passed'] else 70


if __name__ == '__main__':
    raise SystemExit(main())
