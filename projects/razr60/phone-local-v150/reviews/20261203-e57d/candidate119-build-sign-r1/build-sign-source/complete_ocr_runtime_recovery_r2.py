#!/usr/bin/env python3
"""Recover the exact original OpenCV projection and verify the complete OCR package.

No class is recompiled or decompiled. Only byte-identical upstream class files
are selected; the complete recovered JAR must match the pre-existing SHA256.
"""
from pathlib import Path
import base64, copy, hashlib, io, json, os, stat, sys, types, zipfile
sys.dont_write_bytecode=True
R=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
OUT=R/'ocr-runtime-recovery-r1';PACKAGE=OUT/'package'
PUBLIC=Path('/home/qq/hepta-public-runtime-dependencies119-e57dd0181fd1-20261203-r2')
PUBLIC_RESULT_PIN=dict(bytes=4591,sha256='a61817a480b2a43d04b7aa660ac3dcc7acb57c8f67b76f1cfb65364e79b560d6')
OLD_INV=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/actual118-complete-sdk-classes/SDK-CLASS-INVENTORY.json')
OLD_PIN=dict(bytes=458097,sha256='66b51198c0b3913bad54c3397b520dde31fcf3f32064d196490d44d218c8a05f')
MEMBERS_PIN=dict(bytes=2907,sha256='961001a1b12f7f7453276a80528b3866d1dc7a9e8baef697dcb47c532a866737')
UPSTREAM_PIN=dict(bytes=391205,sha256='37dcd6750d7fdcf6ff51b4ac33bf328df7e5614336a5147150022ccb3ea0fa7c')
TARGET_PIN=dict(bytes=143603,sha256='dfdd2486e8aee4640f0a6427a086d79234e0afde18a094c72f0f4a7e1a030be8')
VERIFIER_PIN=dict(bytes=11434,sha256='748775b1847ea5898b8c53e24efcc794fe83f96ee59bd52096258919db76df44')
MANIFEST_PIN=dict(bytes=15448,sha256='08ce0b2ea00e911982f7078750c1aa983a99dcc95a1c7c5aae1b1809250a6859')
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p,expected=None):
    a=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link input')
    b=p.read_bytes();z=p.lstat();stamp=lambda s:(s.st_dev,s.st_ino,s.st_uid,s.st_mode,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(a)==stamp(z)and len(b)==a.st_size,'complete unchanged read')
    if expected is not None:need(pin(b)==expected,'full input pin '+str(p))
    return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,b):
    p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
    need(read(p)==b,'complete create-only recovery output');return ref(p)
def meta(i):
    return dict(date_time=list(i.date_time),compress_type=i.compress_type,create_system=i.create_system,
        create_version=i.create_version,extract_version=i.extract_version,reserved=i.reserved,flag_bits=i.flag_bits,
        volume=i.volume,internal_attr=i.internal_attr,external_attr=i.external_attr,extra_hex=i.extra.hex(),comment_hex=i.comment.hex())
def main():
    need(not sys.argv[1:]and os.getuid()==1000 and PACKAGE.is_dir()and not(OUT/'COMPLETE-RECOVERY-RESULT-r2.json').exists(),
         'one complete HOST recovery of the existing private partial package')
    os.umask(0o077);request=json.load(sys.stdin)
    need(set(request)=={'schema','original_members_base64'}and request['schema']=='hepta.candidate119.complete-ocr-recovery-input.v1','closed recovery request')
    member_raw=base64.b64decode(request['original_members_base64'],validate=True);need(pin(member_raw)==MEMBERS_PIN,'exact actual118 member proof')
    original_members=json.loads(member_raw);read(PUBLIC/'RESULT.json',PUBLIC_RESULT_PIN)
    inventory=json.loads(read(OLD_INV,OLD_PIN));members=sorted(n[1:-1]+'.class'for d in inventory['dex']for n in d['classes']if n.startswith('Lorg/opencv/')and n.endswith(';'))
    need(members==original_members['members']and len(members)==len(set(members))==59,'same complete original59 class definitions')
    manifest_raw=read(PACKAGE/'MANIFEST.json',MANIFEST_PIN);need(manifest_raw==read(R/'source/native/calendar-ocr-runtime-pins.json',MANIFEST_PIN),'unchanged original full runtime manifest')
    manifest=json.loads(manifest_raw);bridge_row=next(x for x in manifest['java_jars']if x['path']=='java/ppocr6-sync-engine.jar')
    bridge_raw=read(PACKAGE/bridge_row['path'],{k:bridge_row[k]for k in('bytes','sha256')})
    upstream_path=PUBLIC/'upstream/opencv-4.5.3-classes.jar';upstream_raw=read(upstream_path,UPSTREAM_PIN)
    result=dict(schema='hepta.candidate119.complete-ocr-runtime-recovery.v1',passed=False,phone_operations=0,
        package_root=str(PACKAGE),source_pin_manifest=ref(R/'source/native/calendar-ocr-runtime-pins.json'),
        original118_class_inventory=ref(OLD_INV),public_download_result=ref(PUBLIC/'RESULT.json'),
        original_upstream_classes=ref(upstream_path),source_pins_modified=False,original_runtime_path_recreated=False,
        java_classes_recompiled=False,dex_decompiled=False,dex_used_as_jar=False,projection_attempts=[])
    try:
        with zipfile.ZipFile(io.BytesIO(upstream_raw))as source,zipfile.ZipFile(io.BytesIO(bridge_raw))as peer:
            need(len(source.namelist())==len(set(source.namelist()))and all(n in source.namelist()for n in members),'original unique upstream class bytes')
            selected={n:source.read(n)for n in members};infos={n:source.getinfo(n)for n in members}
            peer_info=peer.infolist()[0];result['unchanged_peer_zip_metadata']=meta(peer_info)
            result['unchanged_peer_zip_metadata_uniform']=all(meta(i)==meta(peer_info)for i in peer.infolist())
            result['unchanged_peer_member_order_sorted']=peer.namelist()==sorted(peer.namelist())
            # First prove the exact ZIP writer format on the existing peer JAR.
            # This detects compressor or metadata differences before choosing an
            # OpenCV member order; a size-only match is never accepted.
            peer_buffer=io.BytesIO()
            with zipfile.ZipFile(peer_buffer,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=6)as reproduction:
                reproduction.comment=peer.comment
                for pinfo in peer.infolist():
                    reproduction.writestr(copy.copy(pinfo),peer.read(pinfo.filename),compress_type=zipfile.ZIP_DEFLATED,compresslevel=6)
            need(peer_buffer.getvalue()==bridge_raw,'same complete peer ZIP format and compressor must reproduce original bytes')
            result['whole_peer_zip_reproduced']=True
            ordering_rules=[('binary_path_without_class_suffix',lambda n:n[:-6]),
                            ('binary_java_name_without_class_suffix',lambda n:n[:-6].replace('/','.')),
                            ('casefold_binary_path',lambda n:n[:-6].casefold()),
                            ('casefold_binary_java_name',lambda n:n[:-6].replace('/','.').casefold())]
            result['actual_peer_member_order']=peer.namelist()
            result['peer_matching_order_rules']=[name for name,key in ordering_rules if sorted(peer.namelist(),key=key)==peer.namelist()]
            orders=[]
            for name,key in ordering_rules:
                if name in result['peer_matching_order_rules']:
                    candidate=sorted(members,key=key)
                    if candidate not in [order for _,order in orders]:orders.append((name,candidate))
            need(orders,'one observed actual peer ordering rule required')
            recovered=None;choice=None
            for order_name,order in orders:
                if recovered is not None:break
                for style in('peer_metadata',):
                    if recovered is not None:break
                    for level in(6,):
                        buffer=io.BytesIO()
                        with zipfile.ZipFile(buffer,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=level)as target:
                            target.comment=peer.comment if style=='peer_metadata'else b''
                            for name in order:
                                if style=='upstream_metadata':item=copy.copy(infos[name])
                                elif style=='peer_metadata':
                                    item=copy.copy(peer_info);item.filename=name;item.orig_filename=name
                                else:
                                    item=zipfile.ZipInfo(name,(1980,1,1,0,0,0))
                                    attrs={'canonical600':0o600<<16,'canonical644':0o644<<16,
                                           'canonicalfile600':0o100600<<16,'canonicalfile644':0o100644<<16,'canonicaldefault':0}
                                    item.external_attr=attrs[style]
                                item.compress_type=zipfile.ZIP_DEFLATED
                                target.writestr(item,selected[name],compress_type=zipfile.ZIP_DEFLATED,compresslevel=level)
                        candidate=buffer.getvalue();row=dict(order=order_name,metadata=style,compression='deflate',compression_level=level,**pin(candidate))
                        result['projection_attempts'].append(row)
                        if pin(candidate)==TARGET_PIN:recovered=candidate;choice=row;break
            need(recovered is not None,'bounded unchanged-byte projection did not reproduce the exact original JAR SHA256')
            with zipfile.ZipFile(io.BytesIO(recovered))as z:
                need(sorted(z.namelist())==members,'exact recovered59 member inventory')
                need(all(z.read(n)==selected[n]for n in members),'every original upstream class file unchanged')
            result['exact_projection']=choice
            result['original_class_bytes']=[dict(path=n,**pin(selected[n]))for n in members]
        # No dependency is copied until all required public artifacts and the
        # exact complete projection have independently matched the old pins.
        required=[x for x in manifest['java_jars']if x['path']not in('java/ppocr6-sync-engine.jar','java/opencv453-ocr.jar')]
        required.append(manifest['build_tools']['d8_jar']);bodies={}
        for row in required:
            need(not(PACKAGE/row['path']).exists(),'never replace a partial recovery member')
            bodies[row['path']]=read(PUBLIC/row['path'],{k:row[k]for k in('bytes','sha256')})
        need(not(PACKAGE/'java/opencv453-ocr.jar').exists(),'never replace recovered OpenCV member')
        result['member_name_proof']=put(OUT/'ORIGINAL-OPENCV59-MEMBERS.json',member_raw)
        result['recovered_jar']=put(PACKAGE/'java/opencv453-ocr.jar',recovered)
        result['public_copies']=[dict(source=ref(PUBLIC/name),destination=put(PACKAGE/name,b))for name,b in sorted(bodies.items())]
        verifier_path=R/'source/tools/verify_calendar_ocr_runtime.py';code=read(verifier_path,VERIFIER_PIN)
        verifier=types.ModuleType('original_calendar_ocr_runtime_verifier');verifier.__file__=str(verifier_path)
        exec(compile(code,str(verifier_path),'exec'),verifier.__dict__)
        verified=verifier.verify_calendar_ocr_runtime(R/'source',PACKAGE)
        receipt=verified['receipt'];expected={x['path']for x in receipt['files']}|{'MANIFEST.json'}
        actual={p.relative_to(PACKAGE).as_posix()for p in PACKAGE.rglob('*')if p.is_file()}
        need(expected==actual and len(actual)==20,'closed complete original runtime package, no added artifact')
        need(read(upstream_path,UPSTREAM_PIN)==upstream_raw and read(PACKAGE/'MANIFEST.json',MANIFEST_PIN)==manifest_raw,'original bytes unchanged through recovery')
        result.update(passed=True,complete_original_runtime_verifier_passed=True,verifier=ref(verifier_path),
                      verified_runtime_receipt=receipt,package_members=sorted(actual),original_java_class_count=59,
                      all20_members_verified=True,installed_on_phone=False)
    except BaseException as error:
        import traceback
        result.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    rr=put(OUT/'COMPLETE-RECOVERY-RESULT-r2.json',(json.dumps(result,sort_keys=True,indent=2)+'\n').encode())
    print(json.dumps(dict(passed=result['passed'],result=rr,projection=result.get('exact_projection'),
                         recovered_jar=result.get('recovered_jar'),package_root=str(PACKAGE),error=result.get('error'),
                         projection_attempt_count=len(result['projection_attempts']),phone_operations=0)),flush=True)
    return 0 if result['passed']else 1
if __name__=='__main__':raise SystemExit(main())
