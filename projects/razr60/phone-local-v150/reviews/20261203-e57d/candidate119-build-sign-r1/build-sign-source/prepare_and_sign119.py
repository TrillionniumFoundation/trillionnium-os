#!/usr/bin/env python3
"""Derive and run the unchanged strong same-key assembler on actual119 outputs.

This is HOST-only signing. It does not install, start the app, qualify a page,
or reinterpret original118 HOST/phone evidence as a119 pass.
"""
from pathlib import Path
import ast, hashlib, io, json, os, stat, subprocess, sys, time, zipfile
sys.dont_write_bytecode=True
R=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
OLD=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
SOURCE=R/'source';MANIFEST=R/'COMPILER-SOURCE-MANIFEST.json';FREEZE=R/'SOURCE119-FREEZE.json'
MP=dict(bytes=948122,sha256='109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf')
FP=dict(bytes=4518,sha256='49f21b7766cc3fa01a9d3b7487d7bb0f013414debb382f53ef4aadced715a7b0')
TREE='da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
AUTHOR=OLD/'author/assemble118_bound_r1.py'
AP=dict(bytes=26276,sha256='bef9bab313571392daeb1d3cce329a7bf4810e05a927b4a887b2cdddc176477d')
OLD_MP=dict(bytes=960324,sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306')
OLD_APK=OLD/'diagnostic118-r1/hepta-local-0.118.0-diagnostic.apk'
OLD_APK_PIN=dict(bytes=45465388,sha256='ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3')
OUT=R/'assembly119-r1'
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p,expected=None):
    a=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link input '+str(p))
    b=p.read_bytes();z=p.lstat();stamp=lambda s:(s.st_dev,s.st_ino,s.st_uid,s.st_mode,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(a)==stamp(z)and len(b)==a.st_size,'complete unchanged input')
    if expected is not None:need(pin(b)==expected,'exact full input '+str(p))
    return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,v):
    b=v if type(v)is bytes else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
    need(read(p)==b,'complete create-only output');return ref(p)
def snapshot(root):
    paths=sorted(root.rglob('*'));need(not any(p.is_symlink()for p in paths),'no symbolic source link')
    return [dict(path=p.relative_to(root).as_posix(),**pin(read(p)))for p in paths if not p.is_dir()]
def native(raw):
    with zipfile.ZipFile(io.BytesIO(raw))as z:
        names=z.namelist();need(len(names)==len(set(names)),'unique APK members')
        return {n:z.read(n)for n in names if n.startswith('lib/')}
def main():
    need(not sys.argv[1:]and os.getuid()==1000 and not OUT.exists()and not(R/'diagnostic119-r1').exists(),
         'fresh exact independent119 assembly, never retry an unknown signing effect')
    request=json.load(sys.stdin)
    need(set(request)=={'schema','export','archive','transfer_result'}and request['schema']=='hepta.candidate119.actual-full-assembly-input.v1',
         'closed actual full Android export request')
    fixed={'export':R/'android-transfer-r1/COMPILED-ANDROID-EXPORT119.json',
           'archive':R/'android-transfer-r1/COMPILED-ANDROID-EXPORT119.zip',
           'transfer_result':R/'android-transfer-r1/TRANSFER-RESULT.json'}
    for key,p in fixed.items():
        row=request[key];need(set(row)=={'path','bytes','sha256'}and row['path']==str(p),'fixed actual full compiler artifact path')
        read(p,{k:row[k]for k in('bytes','sha256')})
    os.umask(0o077);OUT.mkdir(mode=0o700)
    report=dict(schema='hepta.candidate119.verified-same-key-assembly-launch.v1',passed=False,phone_operations=0,
         installed_on_phone=False,model_executed=False,full185_pass_claimed=False,business_verified=False,
         real_page_contract_qualified=False,source_tree_sha256=TREE)
    try:
        raw=read(AUTHOR,AP);manifest_raw=read(MANIFEST,MP);manifest=json.loads(manifest_raw);freeze_raw=read(FREEZE,FP);freeze=json.loads(freeze_raw)
        before=snapshot(SOURCE);need(before==manifest['files']and len(before)==3867 and len(manifest['production_inputs'])==900
              and manifest['tree_sha256']==TREE and freeze['frozen']is True and freeze['source_manifest']==ref(MANIFEST),
              'complete actual119 frozen source')
        old_manifest_raw=read(OLD/'COMPILER-SOURCE-MANIFEST.json',OLD_MP);old_manifest=json.loads(old_manifest_raw)
        old_before=snapshot(OLD/'package-source');need(old_before==old_manifest['files'],'complete original118 package source')
        changed=[r['path']for r in freeze['changed_files']]
        old_index={r['path']:r for r in old_before};new_index={r['path']:r for r in before}
        need(sorted(k for k in set(old_index)|set(new_index)if old_index.get(k)!=new_index.get(k))==sorted(changed)
             and len(changed)==9,'only the frozen eight production classes and versioned manifest')
        old_apk=read(OLD_APK,OLD_APK_PIN);old_native=native(old_apk);need(len(old_native)==32,'complete measured118 native runtime family')
        export=json.loads(read(fixed['export']));transfer=json.loads(read(fixed['transfer_result']))
        need(export['passed']is True and export['source_tree_sha256']==TREE and transfer['passed']is True,'actual complete119 Android compiler export')
        with zipfile.ZipFile(fixed['archive'])as z:
            rows={r['path']:r for r in export['files']};need(len(rows)==len(export['files']) and set(z.namelist())==set(rows)
                    and len(z.namelist())==len(set(z.namelist())),'closed whole compiler archive')
            for name,row in rows.items():need(pin(z.read(name))=={k:row[k]for k in('bytes','sha256')},'all actual compiler export bytes')
            compiled=json.loads(z.read('COMPILE-RESULT.json'));inventory=json.loads(z.read('SDK-CLASS-INVENTORY.json'))
            need(compiled['passed']is True and compiled['version_code']==119 and compiled['source_tree_sha256']==TREE
                 and compiled['source_before']==compiled['source_after']==before and compiled['source_unchanged']is True
                 and compiled['application_class_count']==1263,'complete actual original builder ran on119 source')
            old_sdk_inventory=json.loads(read(R/'actual119-complete-sdk-classes/SDK-CLASS-INVENTORY.json',
                dict(bytes=288155,sha256='581c50e938a398c99f16e4307d1d7bfce2b536c8953d736000ab8970fc3c8a9d')))
            need(inventory['application_classes']==old_sdk_inventory['application_classes'],'all1263 independent SDK classes exactly equal final full APK compilation')
            need(z.read('libhepta_local_runner.so')==old_native['lib/arm64-v8a/libhepta_local_runner.so'],
                 'new actual native worker compilation equals original measured118 bytes')
        text=raw.decode();edits=[]
        def replace(a,b,n=1):
            nonlocal text
            need(text.count(a)==n and n>0,'closed unique assembler metadata seam '+a)
            parts=text.split(a);positions=[];at=0
            for part in parts[:-1]:at+=len(part);positions.append(at);at+=len(b)
            text=b.join(parts);edits.append(dict(before=a,after=b,count=n,positions_after=positions))
        replacements={
            'SOURCE':"SOURCE = Path("+repr(str(SOURCE))+")",
            'MANIFEST':"MANIFEST = Path("+repr(str(MANIFEST))+")",
            'OUT':"OUT = Path("+repr(str(R/'diagnostic119-r1'))+")",
            'EXPORT':"EXPORT = Path("+repr(str(fixed['export']))+")",
            'EXPORT_PIN':'EXPORT_PIN = '+repr({k:request['export'][k]for k in('bytes','sha256')}),
            'ARCHIVE':"ARCHIVE = Path("+repr(str(fixed['archive']))+")",
            'ARCHIVE_PIN':'ARCHIVE_PIN = '+repr({k:request['archive'][k]for k in('bytes','sha256')}),
            'CLASS_COUNT':'CLASS_COUNT = 1263',
            'SOURCE_FREEZE':"SOURCE_FREEZE = Path("+repr(str(FREEZE))+")",
            'TREE':'TREE = '+repr(TREE),
            'MANIFEST_PIN':'MANIFEST_PIN = '+repr(MP),
            'SOURCE_FREEZE_PIN':'SOURCE_FREEZE_PIN = '+repr(FP)}
        for name,new in replacements.items():
            nodes=[n for n in ast.parse(text).body if isinstance(n,ast.Assign)and len(n.targets)==1
                   and isinstance(n.targets[0],ast.Name)and n.targets[0].id==name]
            need(len(nodes)==1,'one complete assembler binding '+name);replace(ast.get_source_segment(text,nodes[0]),new)
        replace('len(before) == 3864','len(before) == 3867')
        replace("len(manifest['production_inputs']) == 897","len(manifest['production_inputs']) == 900")
        for a,b in [('Sign isolated118','Sign isolated119'),('actual118','actual119'),('isolated118','isolated119'),
                    ('integrated118','integrated119'),('final118','final119'),('frozen118','frozen119'),
                    ('inventory118','inventory119'),('version118','version119'),('build118_identity','build119_identity'),
                    ('compiled118','compiled119'),('0.118.0','0.119.0'),("'sign118'","'sign119'"),
                    ("'verify118'","'verify119'"),('signer118','signer119'),('through118','through119'),
                    ('to118','to119'),('version_code=118','version_code=119'),
                    ("compile_result['version_code'] == 118","compile_result['version_code'] == 119"),
                    ("versionCode='118'","versionCode='119'")]:replace(a,b,text.count(a))
        inverse=text
        for change in reversed(edits):
            for at in reversed(change['positions_after']):
                need(inverse[at:at+len(change['after'])]==change['after'],'positioned complete assembler inverse')
                inverse=inverse[:at]+change['before']+inverse[at+len(change['after']):]
        need(inverse.encode()==raw,'entire original118 assembler restored; no guard removed')
        old_ast=ast.parse(raw);new_ast=ast.parse(text)
        for name in('need','ident','read','ref','save','snapshot','safe','native_component'):
            a=next(n for n in old_ast.body if isinstance(n,ast.FunctionDef)and n.name==name)
            b=next(n for n in new_ast.body if isinstance(n,ast.FunctionDef)and n.name==name)
            need(ast.dump(a,include_attributes=False)==ast.dump(b,include_attributes=False),'unchanged whole native/identity helper '+name)
        author=put(OUT/'assemble119_bound_r1.py',text.encode())
        binding=put(OUT/'ASSEMBLER119-DERIVATION.json',dict(schema='hepta.candidate119.original-assembler-derivation.v1',
            original_author=ref(AUTHOR),candidate_author=author,edits=edits,whole_original_restored=True,
            assertions_removed=0,native_component_verifier_unchanged=True,actual_full1263_sdk_class_bytes_equal=True,
            actual_compiled_native_matches118=True,source_delta_only_nine_files=True,phone_operations=0))
        report.update(assembler=author,derivation=binding,actual_export=request['export'],actual_archive=request['archive'])
        argv=['/usr/bin/python3','-B',author['path']];started=time.monotonic()
        print(json.dumps(dict(stage='actual-same-key119-assembly',status='starting',class_count=1263)),flush=True)
        with (OUT/'assembly.stdout').open('xb')as so,(OUT/'assembly.stderr').open('xb')as se:
            p=subprocess.run(argv,cwd=R,stdin=subprocess.DEVNULL,stdout=so,stderr=se,timeout=480)
        report['stage']=dict(argv=argv,exit_code=p.returncode,seconds=time.monotonic()-started,
                             stdout=ref(OUT/'assembly.stdout'),stderr=ref(OUT/'assembly.stderr'))
        need(p.returncode==0,'actual original strong assembler failed; preserve the signed-stage child result')
        assembled=json.loads(read(R/'diagnostic119-r1/RESULT.json'))
        need(assembled['passed']is True and assembled['version_code']==119 and assembled['signer_sha256']==
             '202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
             and assembled['internet_permission']is False and assembled['all32_native_payloads_unchanged']is True,
             'actual signed119 exact original signer and complete runtime')
        apk=Path(assembled['apk']['path']);new_native=native(read(apk,{k:assembled['apk'][k]for k in('bytes','sha256')}))
        need(new_native==old_native,'all32 native runtime bytes also equal the actual installed118 family')
        need(snapshot(SOURCE)==before and read(MANIFEST,MP)==manifest_raw and read(FREEZE,FP)==freeze_raw,
             'entire candidate119 source unchanged through signing')
        need(snapshot(OLD/'package-source')==old_before and read(OLD/'COMPILER-SOURCE-MANIFEST.json',OLD_MP)==old_manifest_raw
             and read(OLD_APK,OLD_APK_PIN)==old_apk and read(AUTHOR,AP)==raw,'all original118 frozen source, package and author unchanged')
        comparison=put(OUT/'NATIVE118-119-COMPARISON.json',dict(schema='hepta.actual118-to119.native-full-byte-comparison.v1',
            passed=True,original118=ref(OLD_APK),candidate119=ref(apk),members=[dict(path=n,**pin(b))for n,b in sorted(new_native.items())],
            member_count=32,changed_count=0,full_bytes_compared=True,phone_operations=0))
        report.update(passed=True,signed_apk=ref(apk),assembly_result=ref(R/'diagnostic119-r1/RESULT.json'),
                      signer_sha256=assembled['signer_sha256'],native32_comparison=comparison,
                      frozen118_unchanged=True,source119_unchanged=True,full_sdk_class_bytes_equal=True,
                      source_manifest=ref(MANIFEST),source_freeze=ref(FREEZE),signed=True)
    except BaseException as error:
        import traceback
        report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    rr=put(OUT/'RESULT.json',report)
    print(json.dumps(dict(passed=report['passed'],result=rr,apk=report.get('signed_apk'),assembly=report.get('assembly_result'),
        assembler=report.get('assembler'),derivation=report.get('derivation'),error=report.get('error'),phone_operations=0)),flush=True)
    return 0 if report['passed']else 1
if __name__=='__main__':raise SystemExit(main())
