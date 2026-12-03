#!/usr/bin/env python3
"""Run the unchanged complete Android builder from one verified independent119 copy.

The fixed SDK-CONFIG.json must first be authored from the actual existing097
environment and explicitly SHA-bound on the command line. No device transport,
host-suite success, signing, or model execution is performed here.
"""
from pathlib import Path, PurePosixPath
import hashlib
import importlib.util
import json
import os
import re
import stat
import struct
import subprocess
import sys
import time
import traceback
import zipfile
import zlib

sys.dont_write_bytecode = True
ROOT = Path('/Users/qianqi/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
SOURCE = ROOT / 'source'
OUTPUT = ROOT / 'build-r2'
COMPILED = ROOT / 'android-build-diagnostic119-c-entry-r2'
CONFIG = OUTPUT / 'SDK-CONFIG.json'
NEW_PIN = (948122, '109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf')
TREE = 'da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
JDK = Path('/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home')
SDK = Path('/Users/qianqi/Library/Android/sdk')
GENIEX = Path('/Users/qianqi/hepta-model-runtime-20261127-model-r1/sdk012/lib')
REQUIRED_OCR = {'Lorg/trillionnium/hepta/ocr/PpOcrTinyBridge;', 'Lai/onnxruntime/OrtEnvironment;', 'Lorg/opencv/core/Mat;'}
NDK_BIN = SDK / 'ndk/28.2.13676358/toolchains/llvm/prebuilt/darwin-x86_64/bin'
REQUIRED_TOOLS = {str(JDK / suffix) for suffix in ('bin/java', 'bin/javac', 'lib/modules', 'lib/ct.sym', 'lib/server/libjvm.dylib', 'release')}
REQUIRED_TOOLS |= {str(SDK / 'platforms/android-34/android.jar'), str(SDK / 'build-tools/34.0.0/aapt2')}
REQUIRED_TOOLS |= {str(NDK_BIN / name) for name in ('aarch64-linux-android30-clang', 'aarch64-linux-android30-clang++',
                   'clang', 'clang++', 'ld.lld', 'llvm-strip', 'llvm-nm', 'llvm-readelf', 'llvm-objdump')}


def need(condition, message):
    if not condition:
        raise RuntimeError(message)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def read(path, pin=None):
    path = Path(path)
    need(path.resolve() == path, 'canonical input path required: ' + str(path))
    fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW)
    with os.fdopen(fd, 'rb') as stream:
        before = os.fstat(stream.fileno())
        need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1, 'regular single-link input required')
        raw = stream.read()
        after = os.fstat(stream.fileno())
    fields = lambda value: (value.st_dev, value.st_ino, value.st_size, value.st_mtime_ns, value.st_ctime_ns)
    need(fields(before) == fields(after) and len(raw) == before.st_size, 'input changed during read')
    if pin is not None:
        need((len(raw), sha(raw)) == pin, 'input pin differs: ' + str(path))
    return raw


def ref(path):
    raw = read(path)
    return dict(path=str(path), bytes=len(raw), sha256=sha(raw))


def put(path, raw):
    path = Path(path)
    need(path.resolve() == path, 'canonical output path required')
    path.parent.mkdir(parents=True, exist_ok=True)
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW, 0o600)
    with os.fdopen(fd, 'wb') as stream:
        stream.write(raw)
        stream.flush()
        os.fsync(stream.fileno())
    return ref(path)


def save(path, value):
    return put(path, (json.dumps(value, sort_keys=True, indent=2) + '\n').encode())


def snapshot(root):
    need(root.resolve() == root and root.is_dir(), 'canonical source root required')
    rows = []
    for path in sorted(root.rglob('*')):
        need(not path.is_symlink(), 'source symlink forbidden')
        if path.is_dir():
            continue
        raw = read(path)
        rows.append(dict(path=path.relative_to(root).as_posix(), bytes=len(raw), sha256=sha(raw)))
    return rows


def load_source_module(name, path, expected):
    raw = read(path, (expected['bytes'], expected['sha256']))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    exec(compile(raw, str(path), 'exec'), module.__dict__)
    return module


def dex_classes(raw):
    need(len(raw) >= 112 and raw[:4] == b'dex\n' and raw[7] == 0, 'standard DEX required')
    need(struct.unpack_from('<I', raw, 32)[0] == len(raw)
         and struct.unpack_from('<I', raw, 36)[0] == 112
         and struct.unpack_from('<I', raw, 40)[0] == 0x12345678, 'DEX header size or endian differs')
    need(hashlib.sha1(raw[32:]).digest() == raw[12:32]
         and zlib.adler32(raw[12:]) & 0xffffffff == struct.unpack_from('<I', raw, 8)[0],
         'DEX integrity checksum differs')
    def u32(offset):
        need(0 <= offset <= len(raw) - 4, 'truncated DEX integer')
        return struct.unpack_from('<I', raw, offset)[0]
    strings, string_at, types, type_at, count, table = (u32(i) for i in (56, 60, 64, 68, 96, 100))
    need(string_at + strings * 4 <= len(raw) and type_at + types * 4 <= len(raw)
         and table + count * 32 <= len(raw), 'truncated DEX table')
    result = set()
    for i in range(count):
        kind = u32(table + i * 32)
        need(kind < types, 'invalid DEX class index')
        string = u32(type_at + kind * 4)
        need(string < strings, 'invalid DEX type index')
        at = u32(string_at + string * 4)
        for _ in range(5):
            need(at < len(raw), 'truncated DEX string length')
            value = raw[at]; at += 1
            if value < 128:
                break
        else:
            raise RuntimeError('invalid DEX string length')
        end = raw.find(b'\0', at)
        need(end >= at, 'unterminated DEX descriptor')
        descriptor = raw[at:end].decode('utf-8', 'strict')
        need(descriptor not in result, 'duplicate DEX class definition')
        result.add(descriptor)
    return result


def main():
    need(len(sys.argv) == 2 and re.fullmatch('[0-9a-f]{64}', sys.argv[1]), 'explicit reviewed SDK config SHA required')
    config_raw = read(CONFIG)
    need(sha(config_raw) == sys.argv[1], 'SDK config identity differs')
    config = json.loads(config_raw)
    need(config['schema'] == 'hepta.integrated119.sdk-config.v1' and config['status'] == 'READY_FOR_EXACT_SDK_BUILD'
         and not config.get('missing_toolchain_pins') and config['source_tree_sha256'] == TREE
         and config['source_root'] == str(SOURCE) and config['build_output'] == str(COMPILED), 'fixed SDK build contract differs')
    need(not COMPILED.exists() and not (OUTPUT / 'COMPILE-RESULT.json').exists()
         and not (OUTPUT / 'evidence').exists(), 'new compile output required; failed runs are not replayed')
    manifest_path = OUTPUT / 'AI-SOURCE-MANIFEST-119.json'
    manifest = json.loads(read(manifest_path, NEW_PIN))
    compiler_manifest_path = OUTPUT / 'COMPILER-SOURCE-MANIFEST-119.json'
    compiler_manifest = json.loads(read(compiler_manifest_path))
    imported = json.loads(read(OUTPUT / 'IMPORT-RESULT.json'))
    need(imported['passed'] is True and imported['source_tree_sha256'] == TREE
         and imported['source_matches_entire_manifest'] is True and imported['baseline_unchanged'] is True
         and imported['compiler_source_manifest'] == ref(compiler_manifest_path), 'exact complete source import required')
    need(compiler_manifest['source_root'] == str(SOURCE) and compiler_manifest['tree_sha256'] == TREE
         and compiler_manifest['files'] == manifest['files']
         and compiler_manifest['production_inputs'] == manifest['production_inputs'], 'compiler source manifest differs')
    source_before = snapshot(SOURCE)
    need(source_before == manifest['files']
         and sha(json.dumps(source_before, sort_keys=True, separators=(',', ':')).encode()) == TREE,
         'entire compiler source differs')
    source_map = {row['path']: row for row in source_before}
    environment = config['environment']
    need(type(environment) is dict and all(type(k) is str and type(v) is str for k, v in environment.items()), 'string environment map required')
    need(environment.get('JAVA_HOME') == str(JDK) and environment.get('ANDROID_SDK_ROOT') == str(SDK)
         and environment.get('GENIEX_ANDROID_LIB_DIR') == str(GENIEX)
         and environment.get('ANDROID_NDK_ROOT') == str(SDK / 'ndk/28.2.13676358')
         and environment.get('LOCAL_OCR_ANDROID_RUNTIME_DIR'), 'existing exact toolchain roots required')
    forbidden = {'HOME', 'CODEX_HOME', 'PATH', 'PYTHONPATH', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS', 'CLASSPATH', 'SOURCE_HEAD_SHA'}
    need(not (set(environment) & forbidden), 'unreviewed environment override')
    need(set(environment) == set(config['reviewed_environment_keys']), 'closed reviewed build environment differs')
    env = dict(os.environ)
    for key in forbidden - {'HOME', 'CODEX_HOME'}:
        env.pop(key, None)
    env.update(environment)
    env['PATH'] = '/usr/bin:/bin:/usr/sbin:/sbin'
    env['PYTHONDONTWRITEBYTECODE'] = '1'
    env['TMPDIR'] = str(OUTPUT / 'host-tmp')
    Path(env['TMPDIR']).mkdir(mode=0o700)
    evidence = OUTPUT / 'evidence'
    evidence.mkdir(mode=0o700)
    report = dict(schema='hepta.integrated119.complete-android-build.v1', passed=False,
                  phone_operations=0, signed=False, installed_on_phone=False, model_executed=False,
                  canonical185_pass_claimed=False, focused_java_tests_executed=False,
                  source_tree_sha256=TREE, source_root=str(SOURCE), source_manifest=ref(manifest_path),
                  compiler_source_manifest=ref(compiler_manifest_path), source_before=source_before,
                  sdk_config=ref(CONFIG), builder=ref(SOURCE / 'build_mac.py'), wrapper=ref(Path(__file__).resolve()), stages=[])
    def run(label, argv, timeout=180):
        started = time.monotonic()
        so, se = evidence / (label + '.stdout'), evidence / (label + '.stderr')
        print(json.dumps(dict(stage=label, status='starting')), flush=True)
        with so.open('xb') as out, se.open('xb') as err:
            result = subprocess.run(list(map(str, argv)), stdin=subprocess.DEVNULL, stdout=out, stderr=err,
                                    cwd=SOURCE, env=env, timeout=timeout)
        row = dict(name=label, argv=list(map(str, argv)), exit_code=result.returncode,
                   seconds=time.monotonic() - started, stdout=ref(so), stderr=ref(se))
        report['stages'].append(row)
        need(result.returncode == 0, 'actual SDK command failed: ' + label)
        return read(so)
    def tools_snapshot():
        rows = []
        for row in config['toolchain']:
            path = Path(row['path'])
            actual = path.resolve(strict=True)
            item = dict(requested_path=str(path), **ref(actual))
            need(item['bytes'] == row['bytes'] and item['sha256'] == row['sha256'], 'existing toolchain pin differs: ' + str(path))
            rows.append(item)
        names = {r['requested_path'] for r in rows}
        r8 = str(Path(environment['LOCAL_OCR_ANDROID_RUNTIME_DIR']) / 'build-tools/r8-8.7.18.jar')
        need(len(names) == len(rows) and REQUIRED_TOOLS | {r8} <= names, 'complete unique toolchain identity required')
        return rows
    try:
        before_tools = tools_snapshot()
        report['toolchain_before'] = before_tools
        run('java-version', [JDK / 'bin/java', '-version'])
        run('javac-version', [JDK / 'bin/javac', '-version'])
        run('compile-complete-android', ['/usr/bin/python3', '-B', SOURCE / 'build_mac.py'], timeout=900)
        compiler_path = COMPILED / 'mac-build-receipt.json'
        compiler = json.loads(read(compiler_path))
        need(compiler['source_root'] == str(SOURCE) and compiler.get('source_head_from_ci') is None
             and compiler['source_inputs'] == manifest['production_inputs'], 'actual complete compiler/source map differs')
        need(compiler['compile_sdk'] == 34 and compiler['target_sdk'] == 35 and compiler['min_sdk'] == 30
             and compiler['java_target'] == 8 and compiler['build_configuration']['variant'] == 'diagnostic'
             and compiler['build_configuration']['debuggable'] is True, 'actual compiler configuration differs')
        need(compiler['compile_only_framework_headers']['framework_header_definitions_in_dex'] == []
             and compiler['compile_only_framework_headers']['actual_dex_definitions_checked'] is True, 'framework header scope differs')
        sys.path.insert(0, str(SOURCE / 'tools'))
        identity_module = load_source_module('verified116_build_identity', SOURCE / 'tools/build_identity.py', source_map['tools/build_identity.py'])
        need(identity_module.source_inputs(SOURCE) == manifest['production_inputs'], 'actual production inputs differ')
        asset = identity_module.actual_build_identity(SOURCE, compiler)
        put(OUTPUT / 'actual-build-inputs-r1.json', asset)
        for row in compiler['artifacts']:
            path = Path(row['path'])
            need(COMPILED in path.parents, 'artifact escaped fixed compile output')
            read(path, (row['bytes'], row['sha256']))
        inventory, application_descriptors = [], set()
        for path in sorted((COMPILED / 'classes').rglob('*.class')):
            raw = read(path)
            need(raw[:4] == b'\xca\xfe\xba\xbe' and struct.unpack_from('>H', raw, 6)[0] == 52, 'actual Java8 class required')
            name = path.relative_to(COMPILED / 'classes').as_posix()
            need(not name.startswith('android/'), 'framework header entered application classes')
            application_descriptors.add('L' + name[:-6] + ';')
            inventory.append(dict(path=name, bytes=len(raw), sha256=sha(raw), major_version=52))
        need(inventory and len(inventory) == compiler['compile_only_framework_headers']['application_class_input_count'], 'complete actual class inventory differs')
        dex_paths = sorted((COMPILED / 'dex').glob('*.dex'))
        need([p.name for p in dex_paths] == ['classes.dex'] + ['classes%d.dex' % n for n in range(2, len(dex_paths) + 1)], 'consecutive DEX files required')
        definitions, dex_rows = set(), []
        for path in dex_paths:
            raw = read(path)
            classes = dex_classes(raw)
            need(not (definitions & classes), 'duplicate classes across DEX members')
            definitions.update(classes)
            dex_rows.append(dict(file=ref(path), classes=sorted(classes)))
        need(application_descriptors <= definitions and REQUIRED_OCR <= definitions
             and not any(name.startswith('Landroid/') for name in definitions), 'actual DEX application or OCR definition closure differs')
        class_ref = save(OUTPUT / 'SDK-CLASS-INVENTORY.json', dict(schema='hepta.integrated119.sdk-classes.v1',
                         source_tree_sha256=TREE, application_classes=inventory, dex=dex_rows,
                         all_application_classes_in_dex=True, required_ocr=sorted(REQUIRED_OCR), framework_header_definitions=[]))
        bt = SDK / 'build-tools/34.0.0'
        run('base-manifest', [bt / 'aapt2', 'dump', 'xmltree', COMPILED / 'base.apk', '--file', 'AndroidManifest.xml'])
        run('base-badging', [bt / 'aapt2', 'dump', 'badging', COMPILED / 'base.apk'])
        run('base-permissions', [bt / 'aapt2', 'dump', 'permissions', COMPILED / 'base.apk'])
        badging, permissions = read(evidence / 'base-badging.stdout').decode(), read(evidence / 'base-permissions.stdout').decode()
        need("package: name='org.trillionnium.hepta.local' versionCode='119' versionName='0.119.0'" in badging,
             'actual official binary package identity differs')
        need(re.findall(r"uses-permission: name='([^']+)'", permissions) == ['org.trillionnium.hepta.webhelper.permission.BIND_EVIDENCE']
             and 'android.permission.INTERNET' not in permissions, 'offline permission closure differs')
        after_tools = tools_snapshot()
        need(before_tools == after_tools, 'toolchain changed during compilation')
        after = snapshot(SOURCE)
        need(after == source_before, 'source changed during compilation')
        report.update(passed=True, source_unchanged=True, source_after=after, toolchain_after=after_tools,
                      compiler_receipt=ref(compiler_path), class_inventory=class_ref,
                      application_class_count=len(inventory), actual_dex_class_count=len(definitions),
                      actual_build_inputs=ref(OUTPUT / 'actual-build-inputs-r1.json'), version_code=119, version_name='0.119.0')
    except BaseException as error:
        report['error'] = type(error).__name__ + ': ' + str(error)
        report['traceback'] = traceback.format_exc()
        try:
            report['source_after'] = snapshot(SOURCE)
            report['source_unchanged'] = report['source_after'] == source_before
        except BaseException as source_error:
            report['source_after_error'] = repr(source_error)
    result_path = OUTPUT / 'COMPILE-RESULT.json'
    result_ref = save(result_path, report)
    if not report['passed']:
        print(json.dumps(dict(passed=False, result=result_ref, error=report.get('error'))), flush=True)
        return 1
    members = {'mac-build-receipt.json': COMPILED / 'mac-build-receipt.json', 'base.apk': COMPILED / 'base.apk',
               'libhepta_local_runner.so': COMPILED / 'libhepta_local_runner.so', 'COMPILE-RESULT.json': result_path,
               'compiler-source-manifest.json': compiler_manifest_path, 'AI-SOURCE-MANIFEST.json': manifest_path,
               'SDK-CLASS-INVENTORY.json': OUTPUT / 'SDK-CLASS-INVENTORY.json',
               'actual-build-inputs-r1.json': OUTPUT / 'actual-build-inputs-r1.json', 'SDK-CONFIG.json': CONFIG,
               'compile119_mac.py': Path(__file__).resolve()}
    for path in sorted((COMPILED / 'dex').glob('*.dex')):
        members['dex/' + path.name] = path
    for path in sorted(evidence.iterdir()):
        members['evidence/' + path.name] = path
    exported = []
    archive = OUTPUT / 'COMPILED-ANDROID-EXPORT119.zip'
    with zipfile.ZipFile(archive, 'x', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name, path in sorted(members.items()):
            need(name == PurePosixPath(name).as_posix() and '..' not in PurePosixPath(name).parts, 'unsafe export name')
            raw = read(path)
            entry = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0)); entry.external_attr = 0o100600 << 16
            z.writestr(entry, raw, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
            exported.append(dict(path=name, bytes=len(raw), sha256=sha(raw)))
    need(snapshot(SOURCE) == source_before, 'source changed during final export')
    export = dict(schema='hepta.integrated119.compiled-export.v1', passed=True, phone_operations=0,
                  source_tree_sha256=TREE, source_manifest=ref(manifest_path), compiler_source_manifest=ref(compiler_manifest_path),
                  compile_result=result_ref, archive=ref(archive), files=exported, canonical185_pass_claimed=False)
    export_ref = save(OUTPUT / 'COMPILED-ANDROID-EXPORT119.json', export)
    print(json.dumps(dict(passed=True, result=result_ref, export=export_ref, archive=export['archive'],
                         application_class_count=report['application_class_count'], source_tree_sha256=TREE), sort_keys=True), flush=True)
    return 0


if __name__ == '__main__':
    sys.exit(main())
