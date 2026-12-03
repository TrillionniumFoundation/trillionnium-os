#!/usr/bin/env python3
"""Recover exact OCR resources/native and retained bridge from verified artifacts.

This is a partial dependency copy, not a complete runtime qualification. DEX is
neither read nor transformed. Public JARs and the exact OpenCV projection remain
separate required inputs before the unchanged runtime verifier may pass.
"""
from pathlib import Path, PurePosixPath
import hashlib, json, os, stat, sys, zipfile
sys.dont_write_bytecode=True
B=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
R=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
OUT=R/'ocr-runtime-recovery-r1'
PACKAGE=OUT/'package'
APK=B/'diagnostic118-r1/hepta-local-0.118.0-diagnostic.apk'
APK_PIN=dict(bytes=45465388,sha256='ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3')
ASSEMBLY=B/'diagnostic118-r1/RESULT.json'
ASSEMBLY_PIN=dict(bytes=15420,sha256='801c79cc9d7a70dee3c927205ac691ca95df3f6a02bc7fb7e3b775a13215ec65')
MANIFEST=R/'source/native/calendar-ocr-runtime-pins.json'
MANIFEST_PIN=dict(bytes=15448,sha256='08ce0b2ea00e911982f7078750c1aa983a99dcc95a1c7c5aae1b1809250a6859')
BRIDGE=Path('/home/qq/hepta-razr-root1876-20261129/host185095-dependency-adapter-candidate-r1/dependencies-r1/mirror/Users/qianqi/hepta-paddleocr6-android-20261128-sourceaudit-r1/runtime-engine-r3/package/java/ppocr6-sync-engine.jar')
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p,expected=None):
    a=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link input')
    b=p.read_bytes();z=p.lstat();stamp=lambda s:(s.st_dev,s.st_ino,s.st_uid,s.st_mode,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(a)==stamp(z)and len(b)==a.st_size,'complete unchanged input')
    if expected is not None:need(pin(b)==expected,'exact full input '+str(p))
    return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,b):
    p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
    need(read(p)==b,'create-only full byte readback');return ref(p)
def relative(name):
    p=PurePosixPath(name);need(name==p.as_posix()and not p.is_absolute()and '..'not in p.parts and '\\'not in name,'exact relative package path');return name
def main():
    need(not sys.argv[1:]and os.getuid()==1000 and not OUT.exists(),'fresh independent partial runtime recovery')
    apk=read(APK,APK_PIN);assembly=json.loads(read(ASSEMBLY,ASSEMBLY_PIN));raw=read(MANIFEST,MANIFEST_PIN);manifest=json.loads(raw)
    need(assembly['passed']is True and assembly['version_code']==118 and assembly['apk']==ref(APK)
         and assembly['signer_sha256']=='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
         and assembly['all32_native_payloads_unchanged']is True,'actual same-signer118 package')
    need(manifest['schema']=='hepta.ppocr6.android-runtime-package.v1'and manifest['passed']is True,'unchanged original package manifest')
    selected=[]
    for field,apk_key in(('assets','apk_path'),('native_libraries','apk_name'),('java_resources','apk_path')):
        for row in manifest[field]:selected.append(dict(path=relative(row['path']),apk_member=relative(row[apk_key]),
            bytes=row['bytes'],sha256=row['sha256'],category=field))
    need(len(selected)==13 and len({r['path']for r in selected})==13,'exact thirteen original non-JAR runtime members')
    os.umask(0o077);OUT.mkdir(mode=0o700);PACKAGE.mkdir(mode=0o700);copied=[]
    import io
    with zipfile.ZipFile(io.BytesIO(apk))as z:
        names=z.namelist();need(len(names)==len(set(names)),'closed unique signed package')
        for row in selected:
            need(not row['apk_member'].endswith('.dex'),'DEX cannot supply a JAR or a rebuilt class')
            b=z.read(row['apk_member']);need(pin(b)=={k:row[k]for k in('bytes','sha256')},'original complete OCR runtime bytes')
            copied.append(dict(source=dict(apk=ref(APK),member=row['apk_member']),category=row['category'],
                               destination=put(PACKAGE/row['path'],b)))
    bridges=[r for r in manifest['java_jars']if r['path']=='java/ppocr6-sync-engine.jar'];need(len(bridges)==1,'one fixed bridge JAR')
    bridge=bridges[0];b=read(BRIDGE,{k:bridge[k]for k in('bytes','sha256')})
    copied.append(dict(source=ref(BRIDGE),category='java_jars',destination=put(PACKAGE/bridge['path'],b)))
    m=put(PACKAGE/'MANIFEST.json',raw)
    missing=[dict(path=r['path'],bytes=r['bytes'],sha256=r['sha256'])for r in manifest['java_jars']if r['path']!=bridge['path']]
    d8=manifest['build_tools']['d8_jar'];missing.append({k:d8[k]for k in('path','bytes','sha256')})
    need(read(APK,APK_PIN)==apk and read(MANIFEST,MANIFEST_PIN)==raw,'original package and source manifest unchanged')
    result=dict(schema='hepta.candidate119.partial-ocr-runtime-recovery.v1',passed=True,complete_package_verified=False,
        package_root=str(PACKAGE),manifest=m,donor_apk=ref(APK),donor_assembly=ref(ASSEMBLY),copied_members=copied,
        exact_missing_members=missing,dex_bodies_read=False,dex_decompiled=False,original_runtime_path_recreated=False,
        source_pins_modified=False,phone_operations=0,installed_on_phone=False)
    rr=put(OUT/'PARTIAL-RECOVERY-RESULT.json',(json.dumps(result,sort_keys=True,indent=2)+'\n').encode())
    print(json.dumps(dict(passed=True,result=rr,complete_package_verified=False,package_root=str(PACKAGE),
                         copied_member_count=len(copied),exact_missing_members=missing,phone_operations=0)),flush=True)
    return 0
if __name__=='__main__':raise SystemExit(main())
