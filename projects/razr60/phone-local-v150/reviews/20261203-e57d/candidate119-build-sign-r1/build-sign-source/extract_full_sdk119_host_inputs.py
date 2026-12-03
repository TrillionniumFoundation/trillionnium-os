#!/usr/bin/env python3
"""Reconsume the real full builder and publish exact independent HOST inputs."""
from pathlib import Path, PurePosixPath
import hashlib, io, json, os, stat, struct, sys, types, zipfile
sys.dont_write_bytecode=True
R=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
OUT=R/'full-sdk119-host-inputs-r1'
EXP=R/'android-transfer-r1/COMPILED-ANDROID-EXPORT119.json'
ZIP=R/'android-transfer-r1/COMPILED-ANDROID-EXPORT119.zip'
EP=dict(bytes=4941,sha256='d7c0c2b5f782d8ea549ed3ec875eb17e5d06fa6c288a6243cdbd4066e6252547')
ZP=dict(bytes=3799306,sha256='0bc909d31b5f222fde93ce9b5c6de4255be81060c009b7c2a9e140b23769dbd2')
MP=dict(bytes=948122,sha256='109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf')
JAR=R/'actual119-complete-sdk-classes/actual119-sdk-classes.jar'
JP=dict(bytes=3647645,sha256='432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73')
SDK_INV=R/'actual119-complete-sdk-classes/SDK-CLASS-INVENTORY.json'
IP=dict(bytes=288155,sha256='581c50e938a398c99f16e4307d1d7bfce2b536c8953d736000ab8970fc3c8a9d')
TREE='da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p,expected=None):
    a=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link input')
    b=p.read_bytes();z=p.lstat();stamp=lambda s:(s.st_dev,s.st_ino,s.st_uid,s.st_mode,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(a)==stamp(z)and len(b)==a.st_size,'complete unchanged original')
    if expected is not None:need(pin(b)==expected,'exact full artifact '+str(p))
    return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,v):
    b=v if type(v)is bytes else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
    need(read(p)==b,'whole create-only readback');return ref(p)
def main():
    need(not sys.argv[1:]and os.getuid()==1000 and not OUT.exists(),'fresh independent119 full HOST inputs')
    export_raw=read(EXP,EP);archive_raw=read(ZIP,ZP);manifest_raw=read(R/'COMPILER-SOURCE-MANIFEST.json',MP)
    jar_raw=read(JAR,JP);sdk_inventory_raw=read(SDK_INV,IP)
    export=json.loads(export_raw);manifest=json.loads(manifest_raw);sdk_inventory=json.loads(sdk_inventory_raw)
    os.umask(0o077);OUT.mkdir(mode=0o700)
    report=dict(schema='hepta.actual119.full-sdk-host-input-join.v1',passed=False,candidate_code_version=119,
                phone_operations=0,installed_on_phone=False,business_verified=False,current_phone_admission_granted=False,
                full185_pass_claimed=False,source_tree_sha256=TREE)
    try:
        need(export['passed']is True and export['source_tree_sha256']==manifest['tree_sha256']==TREE,'actual full119 export/source')
        with zipfile.ZipFile(io.BytesIO(archive_raw))as z:
            rows={r['path']:r for r in export['files']}
            need(len(rows)==len(export['files'])and set(z.namelist())==set(rows)and len(z.namelist())==len(set(z.namelist())),
                 'closed whole Android compiler export')
            raw={}
            for name,row in rows.items():
                p=PurePosixPath(name);need(name==p.as_posix()and not p.is_absolute()and '..'not in p.parts and '\\'not in name,'safe export member')
                raw[name]=z.read(name);need(pin(raw[name])=={k:row[k]for k in('bytes','sha256')},'complete original compiler member')
            c=json.loads(raw['COMPILE-RESULT.json']);i=json.loads(raw['SDK-CLASS-INVENTORY.json']);mac=json.loads(raw['mac-build-receipt.json'])
            cm=json.loads(raw['compiler-source-manifest.json'])
            need(c['passed']is True and c['version_code']==119 and c['version_name']=='0.119.0'
                 and c['source_tree_sha256']==TREE and c['source_before']==c['source_after']==manifest['files']
                 and c['source_unchanged']is True and c['toolchain_before']==c['toolchain_after'],'complete exact119 actual builder')
            need(cm['files']==manifest['files']and cm['production_inputs']==manifest['production_inputs']==mac['source_inputs']
                 and len(manifest['files'])==3867 and len(manifest['production_inputs'])==900,'full actual source/production map')
            need(mac['compile_sdk']==34 and mac['target_sdk']==35 and mac['min_sdk']==30 and mac['java_target']==8
                 and mac['compile_only_framework_headers']['framework_header_definitions_in_dex']==[]
                 and mac['compile_only_framework_headers']['actual_dex_definitions_checked']is True,'real Android compiler/header boundary')
            expected_stages=['java-version','javac-version','compile-complete-android','base-manifest','base-badging','base-permissions']
            need([s['name']for s in c['stages']]==expected_stages and all(s['exit_code']==0 for s in c['stages']),
                 'all six complete original builder stages passed')
            need(c['application_class_count']==1263 and i['application_classes']==sdk_inventory['application_classes'],
                 'all1263 complete SDK class identities equal full DEX build inputs')
            with zipfile.ZipFile(io.BytesIO(jar_raw))as jar:
                need(jar.namelist()==[r['path']for r in i['application_classes']],'entire actual SDK membership')
                for row in i['application_classes']:
                    b=jar.read(row['path']);need(pin(b)=={k:row[k]for k in('bytes','sha256')},'exact actual application class bytes')
                    need(b[:4]==b'\xca\xfe\xba\xbe'and struct.unpack_from('>H',b,6)[0]==52 and not row['path'].startswith('android/'),
                         'real Java8 application class; no Android ports')
            wrapper=raw['compile119_mac.py'];need(pin(wrapper)==dict(bytes=19378,sha256='76487eff54ec59858ed6d17448f3d38a30df7cc350462434af4b5763bd9f38cd'),
                 'exact full original-guard compiler wrapper')
            decoder=types.ModuleType('original119_complete_dex_verifier');decoder.__file__=str(OUT/'compile119_mac.py')
            exec(compile(wrapper,decoder.__file__,'exec'),decoder.__dict__)
            definitions=set();dex=[]
            for d in i['dex']:
                name='dex/'+Path(d['file']['path']).name;body=raw[name]
                need(pin(body)=={k:d['file'][k]for k in('bytes','sha256')},'actual complete DEX bytes')
                classes=decoder.dex_classes(body)
                need(sorted(classes)==d['classes']and not(definitions&classes),'all original DEX definitions and cross-DEX uniqueness')
                definitions.update(classes);dex.append(dict(member=name,**pin(body),class_count=len(classes)))
            applications={'L'+r['path'][:-6]+';'for r in i['application_classes']}
            need(applications<=definitions and decoder.REQUIRED_OCR<=definitions and not any(x.startswith('Landroid/')for x in definitions)
                 and i['all_application_classes_in_dex']is True and i['framework_header_definitions']==[],
                 'all1263 application and real OCR definitions in actual DEX; zero framework definitions')
            copied={};wanted=['COMPILE-RESULT.json','SDK-CLASS-INVENTORY.json','compiler-source-manifest.json',
                'mac-build-receipt.json','actual-build-inputs-r1.json','SDK-CONFIG.json','compile119_mac.py']
            wanted.extend(name for name in raw if name.startswith('evidence/'))
            for name in wanted:copied[name]=put(OUT/name,raw[name])
            stages=[]
            for stage in c['stages']:
                streams={}
                for stream in('stdout','stderr'):
                    original=stage[stream];name='evidence/'+Path(original['path']).name
                    need(name in copied and pin(raw[name])=={k:original[k]for k in('bytes','sha256')},'complete original stage body')
                    streams[stream]=dict(original=original,actual=copied[name],full_bytes_equal=True)
                stages.append(dict(name=stage['name'],exit_code=0,argv=stage['argv'],**streams))
            report.update(passed=True,source_manifest=ref(R/'COMPILER-SOURCE-MANIFEST.json'),compiled_export=ref(EXP),compiled_archive=ref(ZIP),
                sdk_jar=ref(JAR),java_only_inventory=ref(SDK_INV),full_compile_result=copied['COMPILE-RESULT.json'],
                full_class_inventory=copied['SDK-CLASS-INVENTORY.json'],compiler_source_manifest=copied['compiler-source-manifest.json'],
                compiler_receipt=copied['mac-build-receipt.json'],compiler_wrapper=copied['compile119_mac.py'],files=copied,
                actual_full_builder_stages=stages,all_six_original_stages_passed=True,application_class_count=1263,
                all1263_actual_sdk_class_bytes_equal=True,all_actual_application_classes_in_dex=True,
                required_ocr_definitions=sorted(decoder.REQUIRED_OCR),framework_definitions_in_dex=[],
                actual_dex=dex,actual_dex_class_count=len(definitions),dex_verifier_original_full_source=True,
                source_inputs_full_equal=True,source_unchanged=True,toolchain_unchanged=True,original_java_only_receipts_modified=False)
        need(read(EXP,EP)==export_raw and read(ZIP,ZP)==archive_raw and read(R/'COMPILER-SOURCE-MANIFEST.json',MP)==manifest_raw
             and read(JAR,JP)==jar_raw and read(SDK_INV,IP)==sdk_inventory_raw,'all original source and Java-only evidence unchanged')
    except BaseException as error:
        import traceback
        report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    rr=put(OUT/'SDK-FULL-JOIN-RESULT.json',report)
    print(json.dumps(dict(passed=report['passed'],result=rr,full_compile_result=report.get('full_compile_result'),
        full_class_inventory=report.get('full_class_inventory'),compiler_source_manifest=report.get('compiler_source_manifest'),
        all1263_class_bytes_equal=report.get('all1263_actual_sdk_class_bytes_equal'),all_six_original_stages_passed=report.get('all_six_original_stages_passed'),
        actual_dex_class_count=report.get('actual_dex_class_count'),error=report.get('error'),phone_operations=0)),flush=True)
    return 0 if report['passed']else 1
if __name__=='__main__':raise SystemExit(main())
