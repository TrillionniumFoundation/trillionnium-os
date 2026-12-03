#!/usr/bin/env python3
"""Run the unchanged full Android builder after exact dependency recovery.

Only reviewed wrapper path/version/source pins are rebound. The original full
runtime, toolchain, native, DEX, source-integrity and permission guards remain.
"""
from pathlib import Path, PurePosixPath
import ast, base64, hashlib, io, json, os, shlex, stat, struct, subprocess, sys, time, types, zipfile
sys.dont_write_bytecode=True
R=Path('/Users/qianqi/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
S=R/'source';O=R/'build-r2';COMPILED=R/'android-build-diagnostic119-c-entry-r2'
RUNTIME_ROOT=R/'ocr-runtime-recovery-r2';PACKAGE=RUNTIME_ROOT/'package'
OLD=Path('/Users/qianqi/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/build')
AI='/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1'
TREE='da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
WRAPPER_PIN={'bytes': 19378, 'sha256': '76487eff54ec59858ed6d17448f3d38a30df7cc350462434af4b5763bd9f38cd'}
OLD_WRAPPER_PIN=dict(bytes=19371,sha256='8918384b45cccfb481415dfe4a27869da60bb74179c4cf122199ee0fa0d95d29')
OLD_CONFIG_PIN=dict(bytes=6142,sha256='e8fc7bbb06d29897dfcf491863caac8e253a57db86cb2496b748692a300b7422')
MANIFEST_PIN=dict(bytes=948122,sha256='109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf')
RECOVERY_PIN=dict(bytes=26156,sha256='a33b4fb81883a9e05f30c1e00913a585f080e82d7261952ed705ccd13952dc49')
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p,expected=None):
    p=Path(p);a=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link file '+str(p))
    b=p.read_bytes();z=p.lstat();stamp=lambda s:(s.st_dev,s.st_ino,s.st_uid,s.st_mode,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(a)==stamp(z)and len(b)==a.st_size,'unchanged complete input')
    if expected is not None:need(pin(b)==expected,'exact input pin '+str(p))
    return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,value):
    b=value if type(value)is bytes else(json.dumps(value,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
    fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
    with os.fdopen(fd,'wb')as f:f.write(b);f.flush();os.fsync(f.fileno())
    need(read(p)==b,'complete create-only output');return ref(p)
def snapshot(root):
    paths=sorted(root.rglob('*'));need(not any(p.is_symlink()for p in paths),'no source symbolic links')
    return [dict(path=p.relative_to(root).as_posix(),**pin(read(p)))for p in paths if not p.is_dir()]
def main():
    need(not sys.argv[1:]and S.is_dir()and not O.exists()and not COMPILED.exists()and not RUNTIME_ROOT.exists(),
         'fresh separate full119 builder/runtime outputs')
    os.umask(0o077);O.mkdir(mode=0o700)
    report=dict(schema='hepta.candidate119.full-android-builder-launch.v1',passed=False,phone_operations=0,
                signed=False,installed_on_phone=False,model_executed=False,business_verified=False,source_tree_sha256=TREE)
    try:
        request=json.load(sys.stdin);need(set(request)=={'schema','compiler_base64','derivation_base64'}
              and request['schema']=='hepta.candidate119.original-full-builder-input.v1','closed exact compiler input')
        compiler=base64.b64decode(request['compiler_base64'],validate=True);need(pin(compiler)==WRAPPER_PIN,'actual reviewed119 complete compiler')
        derivation_raw=base64.b64decode(request['derivation_base64'],validate=True);derivation=json.loads(derivation_raw)
        old_compiler=read(OLD/'compile118_mac.py',OLD_WRAPPER_PIN);old_config_raw=read(OLD/'SDK-CONFIG.json',OLD_CONFIG_PIN)
        need(derivation['original']==OLD_WRAPPER_PIN and derivation['candidate']==WRAPPER_PIN
             and derivation['whole_original_restored']is True and derivation['assertions_removed']==0,'bounded complete-wrapper provenance')
        inverse=compiler.decode()
        for change in reversed(derivation['edits']):
            for at in reversed(change['positions_after']):
                need(inverse[at:at+len(change['after'])]==change['after'],'exact positioned wrapper inverse')
                inverse=inverse[:at]+change['before']+inverse[at+len(change['after']):]
        need(inverse.encode()==old_compiler,'every original complete compiler byte restored')
        old_ast=ast.parse(old_compiler);new_ast=ast.parse(compiler)
        for name in('need','sha','read','ref','put','save','snapshot','load_source_module','dex_classes'):
            a=next(n for n in old_ast.body if isinstance(n,ast.FunctionDef)and n.name==name)
            b=next(n for n in new_ast.body if isinstance(n,ast.FunctionDef)and n.name==name)
            need(ast.dump(a,include_attributes=False)==ast.dump(b,include_attributes=False),'original unchanged exact helper '+name)
        manifest_raw=read(R/'input/COMPILER-SOURCE-MANIFEST.json',MANIFEST_PIN);manifest=json.loads(manifest_raw)
        before=snapshot(S);need(before==manifest['files']and len(before)==3867
              and manifest['tree_sha256']==TREE and len(manifest['production_inputs'])==900,'complete real119 source')
        # The remote writer only exports all20 members already accepted by the
        # unchanged original runtime verifier, together with its exact receipt.
        remote="""from pathlib import Path
import hashlib,io,json,os,stat,struct,sys,zipfile
R=Path(ROOT);P=R/'ocr-runtime-recovery-r1/package'
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p):
 a=p.lstat();b=p.read_bytes();z=p.lstat();assert p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1
 assert (a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns)
 return b
receipt=read(R/'ocr-runtime-recovery-r1/COMPLETE-RECOVERY-RESULT-r2.json');assert pin(receipt)==RECOVERY_PIN
v=json.loads(receipt);assert v['passed']is True and v['complete_original_runtime_verifier_passed']is True and v['all20_members_verified']is True
manifest=read(P/'MANIFEST.json');assert pin(manifest)==dict(bytes=15448,sha256='08ce0b2ea00e911982f7078750c1aa983a99dcc95a1c7c5aae1b1809250a6859')
expected={x['path']:{k:x[k]for k in('bytes','sha256')}for x in v['verified_runtime_receipt']['files']}
expected['MANIFEST.json']=pin(manifest)
assert len(expected)==20 and set(expected)=={p.relative_to(P).as_posix()for p in P.rglob('*')if p.is_file()}
rows=[];buffer=io.BytesIO()
with zipfile.ZipFile(buffer,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=6)as z:
 for name,wanted in sorted(expected.items()):
  b=read(P/name);assert pin(b)==wanted
  info=zipfile.ZipInfo('package/'+name,(1980,1,1,0,0,0));info.external_attr=0o100600<<16
  z.writestr(info,b,compress_type=zipfile.ZIP_DEFLATED,compresslevel=6);rows.append(dict(path='package/'+name,**wanted))
 info=zipfile.ZipInfo('AI-RECOVERY-RESULT-r2.json',(1980,1,1,0,0,0));info.external_attr=0o100600<<16
 z.writestr(info,receipt,compress_type=zipfile.ZIP_DEFLATED,compresslevel=6);rows.append(dict(path='AI-RECOVERY-RESULT-r2.json',**pin(receipt)))
b=buffer.getvalue();header=json.dumps(dict(files=rows,archive=pin(b)),separators=(',',':')).encode()
sys.stdout.buffer.write(struct.pack('>Q',len(header)));sys.stdout.buffer.write(header);sys.stdout.buffer.write(b);sys.stdout.buffer.flush()
""".replace('R=Path(ROOT)','R=Path('+repr(AI)+')').replace('pin(receipt)==RECOVERY_PIN','pin(receipt)=='+repr(RECOVERY_PIN))
        argv=['/usr/bin/ssh','-o','BatchMode=yes','-o','StrictHostKeyChecking=yes','-o','ConnectTimeout=10','ai395-lan',
              shlex.join(['/usr/bin/python3','-B','-c',remote])]
        print(json.dumps(dict(stage='copy-exact-original-ocr-runtime',status='starting')),flush=True)
        start=time.monotonic();p=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=180)
        report['runtime_transfer']=dict(exit_code=p.returncode,seconds=time.monotonic()-start,stderr=put(O/'runtime-import.stderr',p.stderr))
        need(p.returncode==0 and p.stderr==b'','exact strict-key runtime copy')
        need(len(p.stdout)>=8,'complete runtime header');n=struct.unpack_from('>Q',p.stdout)[0]
        need(0<n<=131072,'bounded runtime header');header=json.loads(p.stdout[8:8+n]);bundle=p.stdout[8+n:]
        need(set(header)=={'files','archive'}and pin(bundle)==header['archive'],'complete runtime archive bytes')
        RUNTIME_ROOT.mkdir(mode=0o700);put(RUNTIME_ROOT/'RUNTIME-TRANSFER.zip',bundle)
        with zipfile.ZipFile(io.BytesIO(bundle))as z:
            names=z.namelist();need(names==[r['path']for r in header['files']]and len(names)==len(set(names))==21,'complete closed runtime transfer')
            for row in header['files']:
                name=row['path'];rel=PurePosixPath(name)
                need(name==rel.as_posix()and not rel.is_absolute()and '..'not in rel.parts and '\\'not in name,'safe runtime member')
                b=z.read(name);need(pin(b)=={k:row[k]for k in('bytes','sha256')},'full runtime member pin')
                put(RUNTIME_ROOT/name,b)
        need(pin(read(RUNTIME_ROOT/'AI-RECOVERY-RESULT-r2.json'))==RECOVERY_PIN,'same exact complete recovery evidence')
        verifier_path=S/'tools/verify_calendar_ocr_runtime.py';v=types.ModuleType('complete119_original_ocr_verifier');v.__file__=str(verifier_path)
        code=read(verifier_path,dict(bytes=11434,sha256='748775b1847ea5898b8c53e24efcc794fe83f96ee59bd52096258919db76df44'))
        exec(compile(code,str(verifier_path),'exec'),v.__dict__);verified=v.verify_calendar_ocr_runtime(S,PACKAGE)
        report['actual_mac_original_ocr_verification']=verified['receipt']
        need(verified['receipt']==json.loads(read(RUNTIME_ROOT/'AI-RECOVERY-RESULT-r2.json'))['verified_runtime_receipt'],
             'identical original runtime verification on both hosts')
        put(O/'AI-SOURCE-MANIFEST-119.json',manifest_raw)
        compiler_manifest=dict(manifest);compiler_manifest['source_root']=str(S)
        cm=put(O/'COMPILER-SOURCE-MANIFEST-119.json',compiler_manifest)
        imported=put(O/'IMPORT-RESULT.json',dict(schema='hepta.candidate119.verified-source-import.v1',passed=True,
            source_tree_sha256=TREE,source_matches_entire_manifest=True,baseline_unchanged=True,
            compiler_source_manifest=cm,original_preparation=ref(R/'input/SOURCE-PREPARE-RESULT.json'),
            original_source_freeze=ref(R/'input/SOURCE119-FREEZE.json'),actual_source_files=len(before),phone_operations=0))
        config=json.loads(old_config_raw);old_runtime=config['environment']['LOCAL_OCR_ANDROID_RUNTIME_DIR']
        config.update(schema='hepta.integrated119.sdk-config.v1',source_root=str(S),source_tree_sha256=TREE,build_output=str(COMPILED),
            status='READY_FOR_EXACT_SDK_BUILD',previous_current_config=ref(OLD/'SDK-CONFIG.json'),
            exact_dependency_recovery=ref(RUNTIME_ROOT/'AI-RECOVERY-RESULT-r2.json'))
        config['environment']['HEPTA_BUILD_OUT']=str(COMPILED);config['environment']['LOCAL_OCR_ANDROID_RUNTIME_DIR']=str(PACKAGE)
        r8=old_runtime+'/build-tools/r8-8.7.18.jar';changed=0
        for row in config['toolchain']:
            if row['path']==r8:row['path']=str(PACKAGE/'build-tools/r8-8.7.18.jar');changed+=1
        need(changed==1,'only exact recovered R8 path changes in toolchain inventory')
        need(set(config['environment'])==set(config['reviewed_environment_keys']),'unchanged closed environment key set')
        config_ref=put(O/'SDK-CONFIG.json',config);wrapper=put(O/'compile119_mac.py',compiler)
        derivation_ref=put(O/'COMPILER119-DERIVATION.json',derivation_raw)
        report.update(compiler=wrapper,compiler_derivation=derivation_ref,sdk_config=config_ref,source_import=imported,
                      original_compile_wrapper=ref(OLD/'compile118_mac.py'),original_sdk_config=ref(OLD/'SDK-CONFIG.json'))
        need(snapshot(S)==before,'source unchanged before complete builder')
        argv=['/usr/bin/python3','-B',wrapper['path'],config_ref['sha256']]
        print(json.dumps(dict(stage='original-full119-android-builder',status='starting',source_files=len(before),production_inputs=900)),flush=True)
        started=time.monotonic()
        with (O/'launcher.stdout').open('xb')as so,(O/'launcher.stderr').open('xb')as se:
            process=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=so,stderr=se,cwd=S,timeout=1020)
        report['actual_build_process']=dict(argv=argv,exit_code=process.returncode,seconds=time.monotonic()-started,
                                           stdout=ref(O/'launcher.stdout'),stderr=ref(O/'launcher.stderr'))
        need(process.returncode==0,'actual complete original Android builder failed; preserve complete child receipt')
        result=json.loads(read(O/'COMPILE-RESULT.json'))
        need(result['passed']is True and result['source_tree_sha256']==TREE and result['version_code']==119
             and result['source_before']==result['source_after']==before and result['source_unchanged']is True,
             'complete actual Android119 source/output proof')
        need(snapshot(S)==before and read(OLD/'compile118_mac.py',OLD_WRAPPER_PIN)==old_compiler
             and read(OLD/'SDK-CONFIG.json',OLD_CONFIG_PIN)==old_config_raw,'candidate and old complete recipe unchanged')
        report.update(passed=True,compile_result=ref(O/'COMPILE-RESULT.json'),compiled_export=ref(O/'COMPILED-ANDROID-EXPORT119.json'),
                      compiled_archive=ref(O/'COMPILED-ANDROID-EXPORT119.zip'),application_class_count=result['application_class_count'],
                      original_runtime_verifier_used=True,full_source_builder_unchanged=True,source_unchanged=True)
    except BaseException as error:
        import traceback
        report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    rr=put(R/'FULL-ANDROID-BUILD-RESULT-r2.json',report)
    print(json.dumps(dict(passed=report['passed'],result=rr,compile_result=report.get('compile_result'),export=report.get('compiled_export'),
        archive=report.get('compiled_archive'),class_count=report.get('application_class_count'),error=report.get('error'),phone_operations=0)),flush=True)
    return 0 if report['passed']else 1
if __name__=='__main__':raise SystemExit(main())
