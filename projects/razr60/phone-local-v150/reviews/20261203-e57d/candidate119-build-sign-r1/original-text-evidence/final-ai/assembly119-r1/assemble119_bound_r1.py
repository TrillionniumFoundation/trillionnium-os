#!/usr/bin/env python3
"""Sign isolated119 using the complete SDK and all32 unchanged112 native payloads.
The inherited112 component verifier remains byte-identical and retains its
original native-build provenance. No phone qualification follows from signing.
UNBOUND until actual119 source freeze, manifest, tree, SDK export, ZIP and class-count pins are supplied."""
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

sys.dont_write_bytecode = True
R = Path('/home/qq/hepta-razr-root1876-20261129')
SOURCE = Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/source')
MANIFEST = Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/COMPILER-SOURCE-MANIFEST.json')
BASE = R/'diagnostic111-integrated-20261202-r1'
DONOR_SOURCE = R/'diagnostic116-integrated-20261203-r1'
OUT = Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/diagnostic119-r1')
EXPORT = Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/android-transfer-r1/COMPILED-ANDROID-EXPORT119.json')
EXPORT_PIN = {'bytes': 4941, 'sha256': 'd7c0c2b5f782d8ea549ed3ec875eb17e5d06fa6c288a6243cdbd4066e6252547'}
ARCHIVE = Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/android-transfer-r1/COMPILED-ANDROID-EXPORT119.zip')
ARCHIVE_PIN = {'bytes': 3799306, 'sha256': '0bc909d31b5f222fde93ce9b5c6de4255be81060c009b7c2a9e140b23769dbd2'}
CLASS_COUNT = 1263
SOURCE_FREEZE = Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/SOURCE119-FREEZE.json')
DONOR = R/'diagnostic116-369b-r1/hepta-local-0.116.0-diagnostic.apk'
DONOR_RESULT = R/'diagnostic116-369b-r1/RESULT.json'
NATIVE_READY = R/'source112-staged-inputs-369b-r1/PACKAGE-READY.json'
NATIVE_COMPLETE = R/'source112-staged-inputs-369b-r1/NATIVE-COMPLETED-VERIFICATION.json'
NATIVE_WORKER = R/'mobi112-les-worker-369b-r1.so'
NATIVE_ELF = R/'mobi112-les-worker-elf-369b-r1.stdout'
CONFIG_REVIEW = R/'mobi111-les-w8p4h2-author-369b-r1/CONFIG-REVIEW.json'
JAVA = R/'toolchains/jdk-17.0.21+9/bin/java'
SIGNER = R/'toolchains/apksigner-34.0.0.jar'
KEY = Path('/home/qq/hepta-private-signing-root31de-20261129-r1/hepta-local-debug.jks')
CERT = '202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
TREE = 'da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
MANIFEST_PIN = {'bytes': 948122, 'sha256': '109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf'}
SOURCE_FREEZE_PIN = {'bytes': 4518, 'sha256': '49f21b7766cc3fa01a9d3b7487d7bb0f013414debb382f53ef4aadced715a7b0'}
WORKER_NAME = 'libhepta_mobi047_runner.so'
WORKER_PIN = dict(bytes=1243472,sha256='deda9bfde8c17fc002f9b0b4b4174dd89d66bde8e8dfee1772faa38ec8ca922b')


def need(ok,message):
    if not ok:
        raise RuntimeError(message)


def ident(raw):
    return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())


def read(path,pin=None):
    a = path.lstat()
    need(path.resolve() == path and stat.S_ISREG(a.st_mode) and a.st_nlink == 1,'canonical one-link input: '+str(path))
    raw = path.read_bytes();b = path.lstat()
    metadata = lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mode,s.st_nlink,s.st_mtime_ns,s.st_ctime_ns)
    need(metadata(a) == metadata(b) and len(raw) == a.st_size,'complete unchanged input')
    if pin is not None:
        need(ident(raw) == pin,'exact input pin: '+str(path))
    return raw


def ref(path):
    return dict(path=str(path),**ident(read(path)))


def save(path,value):
    raw = (json.dumps(value,sort_keys=True,indent=2)+'\n').encode()
    with path.open('xb') as stream:
        stream.write(raw);stream.flush();os.fsync(stream.fileno())
    need(read(path) == raw,'complete report readback')
    return ref(path)


def snapshot(root):
    rows = []
    for path in sorted(root.rglob('*')):
        need(not path.is_symlink(),'source symlink')
        if not path.is_dir():
            rows.append(dict(path=path.relative_to(root).as_posix(),**ident(read(path))))
    return rows


def safe(name):
    p = PurePosixPath(name)
    need(name == p.as_posix() and not p.is_absolute() and '..' not in p.parts and '\\' not in name,'safe archive member')


def native_component(donor_payload):
    """New external component proof; never reinterpret old qualification as112."""
    ready = json.loads(read(NATIVE_READY,dict(bytes=7702,sha256='b152c2ee15f4894463080aaf39407d078e96efd86e388088090806cc1286b73d')))
    done = json.loads(read(NATIVE_COMPLETE,dict(bytes=111243,sha256='3d674f0154c49f543131188fe2ebd75d7b649c26035e28063fd3aecf5ec68ded')))
    for value in (ready,done):
        need(value['passed'] is True and value['candidate_version'] == 112 and value['phone_operations'] == 0
             and value['frozen111_modified'] is False and value['draft_enabled'] is False
             and value['performance_qualified'] is False and value['phone_correctness_qualified'] is False
             and value['model_weight_transfers'] == 0 and {k:value['worker'][k] for k in WORKER_PIN} == WORKER_PIN,
             'unmeasured actual112 native completion')
    need(done['verification_completed'] is True and done['original_build_report_passed'] is False
         and done['original_build_status_rewritten'] is False and ready['original_failed_build_preserved'] is True
         and done['original_artifacts_reused'] is True and done['actual_compiler_input_count'] == 55
         and done['all58_original_recorded_inputs_rehashed'] is True and done['original_compiled_translation_units'] == 8
         and done['original_successful_command_count'] == 24 and done['actual_depth_getter_link_verified'] is True
         and done['byte_identical_runtime_dependencies'] == 10 and done['runtime_dependencies_recompiled'] == 0
         and done['new_compiler_invocations'] == 0 and done['A4_HTP_pool_enabled'] is False
         and done['abi_dt_needed_unchanged'] is True and done['source_splices'] == 2,
         'completed original build provenance, no invented rebuild or Android execution')
    need(ready['members'] == done['members'] and ready['completed_verification']['sha256'] == ref(NATIVE_COMPLETE)['sha256']
         and done['changed_runtime_members'] == [WORKER_NAME],'native completion/package join')
    controller = SOURCE/'native/runtime-candidates/mobi047/controller-runtime.cpp'
    read(controller,{k:done['candidate_source'][k] for k in ('bytes','sha256')})
    config = json.loads(read(CONFIG_REVIEW,dict(bytes=3489,sha256='ac3646ae2174c10579ca5e9e6b8c8d366f7763c95faf406d0725007dff1f28a5')))
    need(config['runtime_consumes_this_json'] is False and config['retained_default_and_gates']['actual_context_depth_must_equal'] == 4
         and config['unchanged_params']['n_ctx_checkpoints'] == 0 and config['unchanged_params']['speculative_types'] == []
         and config['unchanged_params']['draft_model_path'] == '', 'review config is provenance only, no draft')
    tool = SOURCE/'tools/verify_mobi047_runtime.py'
    spec = importlib.util.spec_from_file_location('mobi112_unchanged_elf_helpers',tool)
    module = importlib.util.module_from_spec(spec)
    exec(compile(read(tool,dict(bytes=24907,sha256='d0c375c615450562097c24f51c563abd231146eb21b9c3c0f21e5b914895a3bd')),str(tool),'exec'),module.__dict__)
    java_rel = 'src/org/trillionnium/hepta/local/Mobi047Pins.java'
    old_java = read(BASE/'source'/java_rel,dict(bytes=8884,sha256='3bd40e9c8098b50b6d7a2f45b6eed66b99f1a559496eb3e9e58116766a3f9d32')).decode()
    java = read(SOURCE/java_rel,dict(bytes=8884,sha256='572db98ba4b8b0ce4c8a77636e05101016e6944d8aee0ff84d71576c2479c011')).decode()
    models = module.java_file_rows(java,'modelFiles');libraries = module.java_file_rows(java,'runtimeFiles')
    need(len(models) == 43 and models == module.java_file_rows(old_java,'modelFiles')
         and len(libraries) == 10 and libraries == module.java_file_rows(old_java,'runtimeFiles'),'all43 model pins and10 library pins unchanged')
    need(re.findall(r'\bWORKER_BYTES\s*=\s*(\d+)L',java) == [str(WORKER_PIN['bytes'])]
         and re.findall(r'\bWORKER_SHA256\s*=\s*"([^"]+)"',java) == [WORKER_PIN['sha256']],'actual compiled112 worker identity')
    deps_raw = read(SOURCE/'native/runtime-candidates/mobi047/runtime-dependencies.json',dict(bytes=1464,sha256='928c2e45cd28d4ab48417695581cd0f76f3a5e0c8b0033038ba12ebea14f5856'))
    need({r['name']:{k:r[k] for k in ('name','bytes','sha256')} for r in json.loads(deps_raw)['libraries']} == libraries,'all10 manifest and Java runtime pins join')
    members = {row['name']:row for row in ready['members']}
    need(len(members) == len(ready['members']) == 11 and set(members) == set(libraries)|{WORKER_NAME},'closed11 candidate runtime members')
    for name,row in members.items():
        raw = read(NATIVE_WORKER,WORKER_PIN) if name == WORKER_NAME else donor_payload['lib/arm64-v8a/'+name]
        need(ident(raw) == {k:row[k] for k in ('bytes','sha256')},'exact candidate member '+name)
        if name != WORKER_NAME:
            need({k:row[k] for k in ('bytes','sha256')} == {k:libraries[name][k] for k in ('bytes','sha256')},'unchanged private shared library')
        need(len(raw) >= 64 and raw[:4] == b'\x7fELF' and raw[5] == 1 and struct.unpack_from('<H',raw,16)[0] == 3,'little endian DYN ELF')
        if name == 'libm047-htp-v79.so':
            need(raw[4] == 1 and struct.unpack_from('<H',raw,18)[0] == 164 and struct.unpack_from('<I',raw,36)[0] == 0x79,'exact Hexagon v79 ELF')
        else:
            need(raw[4] == 2 and struct.unpack_from('<H',raw,18)[0] == 183,'AArch64 ELF')
    checks = [row for row in done['checks'] if row['name'] == 'elf-libhepta_mobi047_runner']
    need(len(checks) == 1 and checks[0]['exit_code'] == 0 and checks[0]['stderr']['bytes'] == 0
         and checks[0]['argv'][-1] == done['worker']['path'],'actual candidate ELF command join')
    elf = read(NATIVE_ELF,{k:checks[0]['stdout'][k] for k in ('bytes','sha256')}).decode()
    dynamic = module.verify_mobi047_dynamic(WORKER_NAME,elf,members[WORKER_NAME])
    return dict(schema='hepta.mobi112.les-w8p4h2.packaged-component.v1',passed=True,worker=ref(NATIVE_WORKER),
         actual_native_completion=ref(NATIVE_COMPLETE),native_package_ready=ref(NATIVE_READY),candidate_source=ref(controller),
         runtime_member_pins=[{k:r[k] for k in ('name','bytes','sha256','needed')} for r in ready['members']],
         worker_elf=ref(NATIVE_ELF),dynamic=dynamic,configuration_review=ref(CONFIG_REVIEW),
         explicit_moe_environment=config['explicit_moe_environment'],unchanged_parameters=config['unchanged_params'],
         model_pin_count=43,model_weights_read=False,model_weights_transferred=False,unchanged_runtime_dependency_count=10,
         original_failed_build=done['original_failed_build'],original_failed_build_preserved=True,
         old_component_qualification_reinterpreted=False,phone_operations=0,performance_qualified=False,
         phone_correctness_qualified=False,phone_memory_qualified=False)


def main():
    need(len(sys.argv) == 1,'no runtime overrides')
    need(type(EXPORT_PIN) is dict and type(ARCHIVE_PIN) is dict and type(CLASS_COUNT) is int
         and CLASS_COUNT >= 1243 and type(MANIFEST_PIN) is dict and type(SOURCE_FREEZE_PIN) is dict
         and type(TREE) is str and re.fullmatch(r'[0-9a-f]{64}',TREE) is not None,
         'UNBOUND actual119 source freeze, manifest, tree, SDK export, ZIP and complete class count')
    need(not OUT.exists(),'fresh isolated119 APK output')
    OUT.mkdir(mode=0o700);private_tmp = OUT/'host-tmp';private_tmp.mkdir(mode=0o700)
    report = dict(schema='hepta.integrated119.same-signer-assembly.v1',passed=False,phone_operations=0,
         installed_on_phone=False,native_model_executed=False,canonical185_pass_claimed=False,
         performance_qualified=False,phone_correctness_qualified=False,stages=[])
    def run(label,argv,env=None):
        argv = list(map(str,argv))
        need(argv and argv[0] == str(JAVA) and not any(x.startswith('-Djava.io.tmpdir=') for x in argv[1:]),'only exact Java signer tool')
        argv.insert(1,'-Djava.io.tmpdir='+str(private_tmp))
        env = dict(os.environ) if env is None else dict(env);env['TMPDIR'] = str(private_tmp)
        stdout,stderr = OUT/(label+'.stdout'),OUT/(label+'.stderr');started=time.monotonic()
        with stdout.open('xb') as so,stderr.open('xb') as se:
            value=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=so,stderr=se,env=env,timeout=180)
        row=dict(label=label,argv=argv,exit_code=value.returncode,elapsed_seconds=time.monotonic()-started,stdout=ref(stdout),stderr=ref(stderr))
        report['stages'].append(row);need(value.returncode == 0,'actual signing tool failed: '+label)
        return read(stdout).decode()
    try:
        manifest_raw = read(MANIFEST,MANIFEST_PIN)
        manifest=json.loads(manifest_raw);before=snapshot(SOURCE)
        source_freeze=json.loads(read(SOURCE_FREEZE,SOURCE_FREEZE_PIN))
        need(source_freeze['frozen'] is True and source_freeze['source_manifest'] == ref(MANIFEST)
             and source_freeze['tree_sha256'] == TREE, 'exact consolidated final119 source freeze')
        need(before == manifest['files'] and len(before) == 3867 and manifest['tree_sha256'] == TREE,'complete frozen119 source')
        base_manifest_raw=read(DONOR_SOURCE/'SOURCE-MANIFEST.json',dict(bytes=951348,sha256='2e38146af22b6c8f3c40de97d98d781e7c59b61c4a74217303e38a2de9513237'))
        base_before=snapshot(DONOR_SOURCE/'source');need(base_before == json.loads(base_manifest_raw)['files'],'complete donor116 source unchanged')
        donor_raw=read(DONOR,dict(bytes=45465391,sha256='752fdfd516399d2b1897acbb3a68c4dc81aaf77e29c66fb0d35e96f1d5c501a0'))
        donor_result=json.loads(read(DONOR_RESULT,dict(bytes=15110,sha256='a0362ca66314546a96f4e274ccf52585979b930a5ebff6a280589d9ea2a8f31a')))
        need(donor_result['passed'] is True and donor_result['version_code'] == 116 and donor_result['signer_sha256'] == CERT,'actual signed116 donor')
        read(JAVA,dict(bytes=16320,sha256='a2195ae9f8a91b82f53df7e1d1b9a650937ebbabbf67d0240c6378b4fbd9990b'))
        read(SIGNER,dict(bytes=1034092,sha256='eefdd6aed9db9fb849e4c98a50d8741e19d1b674ba6547220bcb9c3ed152123a'))
        signature=run('verify-donor116',[JAVA,'-jar',SIGNER,'verify','--verbose','--print-certs',DONOR])
        need(re.findall(r'^Signer #\d+ certificate SHA-256 digest: ([0-9a-f]{64})$',signature,re.M) == [CERT]
             and 'Number of signers: 1' in signature,'actual donor signer')
        export=json.loads(read(EXPORT,EXPORT_PIN))
        read(ARCHIVE,ARCHIVE_PIN)
        need(export['passed'] is True and export['source_tree_sha256'] == TREE,'complete actual119 SDK export')
        members={row['path']:row for row in export['files']};need(len(members) == len(export['files']),'unique SDK export')
        compiled=OUT/'compiled';compiled.mkdir(mode=0o700)
        with zipfile.ZipFile(ARCHIVE) as archive:
            need(len(archive.namelist()) == len(set(archive.namelist())) and set(archive.namelist()) == set(members),'closed SDK ZIP')
            for name,row in members.items():
                safe(name);raw=archive.read(name);need(ident(raw) == {k:row[k] for k in ('bytes','sha256')},'complete exported SDK bytes')
                p=compiled/name;p.parent.mkdir(parents=True,exist_ok=True)
                with p.open('xb') as stream:stream.write(raw)
        compile_result=json.loads(read(compiled/'COMPILE-RESULT.json'));compiler=json.loads(read(compiled/'mac-build-receipt.json'))
        cm=json.loads(read(compiled/'compiler-source-manifest.json'))
        need(compile_result['passed'] is True and compile_result['source_tree_sha256'] == TREE
             and compile_result['source_unchanged'] is True and compile_result['source_before'] == compile_result['source_after'] == before
             and compile_result['version_code'] == 119 and compile_result['version_name'] == '0.119.0'
             and compile_result['application_class_count'] == CLASS_COUNT and all(r['exit_code'] == 0 for r in compile_result['stages']),
             'actual complete class inventory119 SDK')
        need(cm['files'] == before and cm['production_inputs'] == manifest['production_inputs'] == compiler['source_inputs']
             and len(manifest['production_inputs']) == 900 and compile_result['toolchain_before'] == compile_result['toolchain_after'],
             'complete source and unchanged compiler toolchain closure')
        need(compiler['compile_only_framework_headers']['framework_header_definitions_in_dex'] == []
             and compiler['actual_ocr_class_definitions_in_dex'],'actual framework header/OCR boundary')
        for row in compile_result['stages']:
            for stream in ('stdout','stderr'):
                value=row[stream];read(compiled/'evidence'/Path(value['path']).name,{k:value[k] for k in ('bytes','sha256')})
        permissions=read(compiled/'evidence/base-permissions.stdout').decode();badging=read(compiled/'evidence/base-badging.stdout').decode()
        need(re.findall(r"uses-permission: name='([^']+)'",permissions) == ['org.trillionnium.hepta.webhelper.permission.BIND_EVIDENCE']
             and 'android.permission.INTERNET' not in permissions,'offline permission closure')
        need("package: name='org.trillionnium.hepta.local' versionCode='119' versionName='0.119.0'" in badging,'binary version119 identity')
        identity_path=SOURCE/'tools/build_identity.py';spec=importlib.util.spec_from_file_location('build119_identity',identity_path)
        identity=importlib.util.module_from_spec(spec);exec(compile(read(identity_path),str(identity_path),'exec'),identity.__dict__)
        current=identity.source_inputs(SOURCE);need(current == manifest['production_inputs'],'current actual production source')
        asset=identity.actual_build_identity(SOURCE,compiler)
        need(asset == read(compiled/'actual-build-inputs-r1.json'),'current embedded compiler identity')
        with zipfile.ZipFile(DONOR) as archive:
            need(len(archive.namelist()) == len(set(archive.namelist())),'unique donor ZIP')
            donor_payload={name:archive.read(name) for name in archive.namelist() if not name.startswith('META-INF/')}
        donor_rows={row['path']:row for row in donor_result['payloads']}
        need(set(donor_payload) == set(donor_rows),'complete donor receipt membership')
        for name,raw in donor_payload.items():need(ident(raw) == {k:donor_rows[name][k] for k in ('bytes','sha256')},'complete donor payload pin')
        component=native_component(donor_payload)
        desired=dict(donor_payload)
        with zipfile.ZipFile(compiled/'base.apk') as archive:
            base_names=archive.namelist();need(len(base_names) == len(set(base_names)),'unique current base ZIP')
            for name in base_names:
                safe(name)
                need(name in desired and not name.startswith(('META-INF/','assets/','lib/'))
                     and not re.fullmatch(r'classes(?:\d+)?\.dex',name),'same compiled base member set')
                desired[name]=archive.read(name)
        old_dex={name for name in desired if re.fullmatch(r'classes(?:\d+)?\.dex',name)}
        for name in old_dex:del desired[name]
        dex=sorted((compiled/'dex').glob('*.dex'))
        need([p.name for p in dex] == ['classes.dex']+['classes%d.dex'%i for i in range(2,len(dex)+1)],'consecutive current DEX')
        for p in dex:desired[p.name]=read(p)
        runner='lib/arm64-v8a/libhepta_local_runner.so';mobi_runner='lib/arm64-v8a/'+WORKER_NAME
        need(runner in desired and mobi_runner in desired and 'assets/hepta-build-identity.json' in desired,'existing runtime entries')
        desired[runner]=read(compiled/'libhepta_local_runner.so')
        need(desired[runner] == donor_payload[runner],'ordinary local runner remains byte-identical')
        need(ident(donor_payload[mobi_runner]) == WORKER_PIN,'actual112 inherited Mobi worker')
        desired[mobi_runner]=read(NATIVE_WORKER,WORKER_PIN);desired['assets/hepta-build-identity.json']=asset
        allowed=set(base_names)|old_dex|{p.name for p in dex}|{'assets/hepta-build-identity.json'}
        changed=sorted(name for name in set(desired)|set(donor_payload) if desired.get(name)!=donor_payload.get(name))
        need(set(changed) <= allowed,'only full compiled119 base, DEX and build identity')
        unchanged=sorted(set(donor_payload)-allowed);need(all(desired[n] == donor_payload[n] for n in unchanged),'all other donor bytes unchanged')
        native=sorted(n for n in desired if n.startswith('lib/'))
        need(len(native) == 32 and all(desired[n] == donor_payload[n] for n in native),
             'all32 native payloads byte-identical to actual116 and its unchanged112 provenance')
        unsigned=OUT/'hepta-local-0.119.0-unsigned.apk'
        with zipfile.ZipFile(unsigned,'x',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as archive:
            for name,raw in desired.items():
                info=zipfile.ZipInfo(name,(2026,12,2,0,0,0));info.external_attr=(0o100755 if name.startswith('lib/') else 0o100644)<<16
                if name == 'resources.arsc':
                    info.compress_type=zipfile.ZIP_STORED;padding=(-(archive.fp.tell()+30+len(name.encode())+4))%4
                    info.extra=struct.pack('<HH',0xffff,padding)+b'\0'*padding
                else:info.compress_type=zipfile.ZIP_DEFLATED
                archive.writestr(info,raw)
        key_before=KEY.lstat();need(stat.S_ISREG(key_before.st_mode) and key_before.st_nlink == 1 and not KEY.is_symlink(),'existing signer key')
        passwords=re.findall(r"'--ks-pass','pass:([^']+)'",read(SOURCE/'assemble_pocket4.py').decode())
        need(len(passwords) == 1,'existing signing configuration')
        env=dict(os.environ);env['HEPTA_DIAGNOSTIC_SIGN_STOREPASS']=passwords[0]
        apk=OUT/'hepta-local-0.119.0-diagnostic.apk'
        run('sign119',[JAVA,'-jar',SIGNER,'sign','--ks',KEY,'--ks-key-alias','hepta-local-debug',
            '--ks-pass','env:HEPTA_DIAGNOSTIC_SIGN_STOREPASS','--key-pass','env:HEPTA_DIAGNOSTIC_SIGN_STOREPASS','--min-sdk-version','30','--out',apk,unsigned],env)
        signature=run('verify119',[JAVA,'-jar',SIGNER,'verify','--verbose','--print-certs',apk])
        need(re.findall(r'^Signer #\d+ certificate SHA-256 digest: ([0-9a-f]{64})$',signature,re.M) == [CERT]
             and 'Number of signers: 1' in signature,'same actual signer119')
        key_after=KEY.lstat();kf=lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mode,s.st_nlink,s.st_mtime_ns,s.st_ctime_ns)
        need(kf(key_before) == kf(key_after),'signing key unchanged')
        with zipfile.ZipFile(apk) as archive:
            names=archive.namelist()
            need(len(names) == len(set(names)) and {n for n in names if not n.startswith('META-INF/')} == set(desired),'signed payload membership')
            need(all(archive.read(n) == raw for n,raw in desired.items()),'all signed payload bytes equal assembled inputs')
            resource=archive.getinfo('resources.arsc')
            with apk.open('rb') as stream:stream.seek(resource.header_offset);header=stream.read(30)
            length,extra=struct.unpack_from('<HH',header,26)
            need(resource.compress_type == zipfile.ZIP_STORED and (resource.header_offset+30+length+extra)%4 == 0,'aligned uncompressed resource table')
        need(snapshot(SOURCE) == before and read(MANIFEST) == manifest_raw and identity.source_inputs(SOURCE) == current,'candidate source unchanged through packaging')
        need(snapshot(DONOR_SOURCE/'source') == base_before and read(DONOR_SOURCE/'SOURCE-MANIFEST.json') == base_manifest_raw
             and read(DONOR) == donor_raw,'frozen116 complete source and signed package unchanged')
        need(native_component(donor_payload) == component,'inherited112 native component stable through119 signing')
        rows=[dict(path=n,donor=ident(donor_payload[n]),candidate=ident(desired[n]),full_bytes_equal=desired[n] == donor_payload[n]) for n in native]
        comparison=save(OUT/'NATIVE-PAYLOAD-COMPARISON.json',dict(schema='hepta.actual116-to119.complete-native-payload-comparison.v1',passed=True,
            donor_version_code=116,candidate_version_code=119,donor_apk=ref(DONOR),candidate_apk=ref(apk),candidate_source_manifest=ref(MANIFEST),
            member_count=32,unchanged_count=32,changed_count=0,full_bytes_compared=True,all_member_sha256_compared=True,members=rows,
            phone_operations=0,installed_on_phone=False))
        component_ref=save(OUT/'INHERITED-MOBI112-COMPONENT.json',component)
        report.update(passed=True,apk=ref(apk),version_code=119,version_name='0.119.0',package='org.trillionnium.hepta.local',signer_sha256=CERT,
            source_manifest=ref(MANIFEST),source_freeze=ref(SOURCE_FREEZE),source_tree_sha256=TREE,compiler_result=ref(compiled/'COMPILE-RESULT.json'),compiler_export=ref(EXPORT),
            donor_apk=ref(DONOR),donor_result=ref(DONOR_RESULT),changed_payloads=changed,unchanged_payload_count=len(unchanged),
            native_member_count=32,preserved_native_members=32,changed_native_members=0,changed_native_member=None,
            native_payload_comparison=comparison,inherited_mobi112_component=component_ref,mobi112_native_completion=ref(NATIVE_COMPLETE),
            all_43_model_pins_unchanged=True,all_10_shared_runtime_members_unchanged=True,model_weights_read=False,
            internet_permission=False,embedded_build_identity_sha256=hashlib.sha256(asset).hexdigest(),source_unchanged=True,
            frozen116_source_and_apk_unchanged=True,all32_native_payloads_unchanged=True,signing_key_unchanged=True,resource_table_aligned=True,
            payloads=[dict(path=name,**ident(raw)) for name,raw in sorted(desired.items())])
    except BaseException as error:
        report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    rr=save(OUT/'RESULT.json',report)
    print(json.dumps(dict(passed=report['passed'],result=rr,apk=report.get('apk'),error=report.get('error'))),flush=True)
    return 0 if report['passed'] else 1


if __name__ == '__main__':
    sys.exit(main())
