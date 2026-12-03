#!/usr/bin/env python3
"""Verify and transfer complete compiled application119 SDK; no phone capability."""
from pathlib import Path, PurePosixPath
import hashlib, json, os, shlex, stat, subprocess, sys, zipfile
sys.dont_write_bytecode=True
R=Path('/Users/qianqi/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
C=R/'actual119-complete-sdk-classes'
OUT=R/'sdk-transfer-r1'
DEST='/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/actual119-complete-sdk-classes'
TREE='da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
CP=dict(bytes=1767947,sha256='2c0d037ee9573a1251c2812ccbb786f7ca565db5af862d16f121f8103a81707c')
JP=dict(bytes=3647645,sha256='432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73')
IP=dict(bytes=288155,sha256='581c50e938a398c99f16e4307d1d7bfce2b536c8953d736000ab8970fc3c8a9d')
OLD_INVENTORY=Path('/Users/qianqi/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/actual118-complete-sdk-classes/SDK-CLASS-INVENTORY.json')
OLD_IP=dict(bytes=458097,sha256='66b51198c0b3913bad54c3397b520dde31fcf3f32064d196490d44d218c8a05f')
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p,expected=None):
    a=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link input')
    b=p.read_bytes();z=p.lstat();stamp=lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(a)==stamp(z)and len(b)==a.st_size,'complete unchanged read')
    if expected is not None:need(pin(b)==expected,'exact source pin '+str(p))
    return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,v):
    b=v if type(v)is bytes else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
    need(read(p)==b,'complete create-only readback');return ref(p)
def main():
    need(not sys.argv[1:]and not OUT.exists(),'fresh SDK export')
    os.umask(0o077);OUT.mkdir(mode=0o700)
    compiled=json.loads(read(C/'COMPILE-RESULT.json',CP));inventory=json.loads(read(C/'SDK-CLASS-INVENTORY.json',IP));read(C/'actual119-sdk-classes.jar',JP)
    need(compiled['passed']is True and compiled['complete_sdk119_built']is True and compiled['source_unchanged']is True
         and compiled['source_tree_sha256']==TREE and compiled['production_java_source_count']==261 and compiled['application_class_count']==1263
         and compiled['production_overlays']==[]and compiled['android_ports']==[],'actual complete119 compile')
    need(compiled['source_before']==compiled['source_after'] and compiled['toolchain_before']==compiled['toolchain_after'],'source and tools unchanged')
    for key in('dex_built','signed_apk_built','installed_on_phone','business_verified','deployment_ready'):need(compiled[key]is False,'no package or phone claims')
    with zipfile.ZipFile(C/'actual119-sdk-classes.jar')as z:
        need(z.namelist()==[r['path']for r in inventory['application_classes']],'complete1263 class membership')
        for row in inventory['application_classes']:need(pin(z.read(row['path']))=={k:row[k]for k in('bytes','sha256')},'full original compiled class bytes')
    files={'COMPILE-RESULT.json':C/'COMPILE-RESULT.json','SDK-CLASS-INVENTORY.json':C/'SDK-CLASS-INVENTORY.json',
           'actual119-sdk-classes.jar':C/'actual119-sdk-classes.jar','compile-only-window-infos.jar':C/'compile-only-window-infos.jar',
           'COMPILER-SOURCE-MANIFEST.json':R/'input/COMPILER-SOURCE-MANIFEST.json','SOURCE119-FREEZE.json':R/'input/SOURCE119-FREEZE.json',
           'SOURCE-PREPARE-RESULT.json':R/'input/SOURCE-PREPARE-RESULT.json'}
    for stage in compiled['stages']:
        need(stage['exit_code']==0,'actual complete Java command passed')
        for stream in('stdout','stderr'):
            row=stage[stream];p=Path(row['path']);need(p.parent==C,'fixed actual compiler evidence');read(p,{k:row[k]for k in('bytes','sha256')})
            files['evidence/'+p.name]=p
    rows=[];archive=OUT/'COMPLETE-SDK119.zip'
    with zipfile.ZipFile(archive,'x',compression=zipfile.ZIP_DEFLATED,compresslevel=9)as z:
        for name,p in sorted(files.items()):
            b=read(p);entry=zipfile.ZipInfo(name,(1980,1,1,0,0,0));entry.external_attr=0o100600<<16
            z.writestr(entry,b,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9);rows.append(dict(path=name,**pin(b)))
    export=put(OUT/'COMPLETE-SDK119.json',dict(schema='hepta.actual119.complete-sdk-export.v1',passed=True,
                source_tree_sha256=TREE,files=rows,archive=ref(archive),compile_result=ref(C/'COMPILE-RESULT.json'),
                jar=ref(C/'actual119-sdk-classes.jar'),application_class_count=1263,phone_operations=0,
                signed_apk_built=False,installed_on_phone=False,business_verified=False))
    # Read original118 DEX class descriptors only to recover the original OpenCV
    # projection's member names. No DEX body is decompiled or used as a JAR.
    old=json.loads(read(OLD_INVENTORY,OLD_IP));names=[]
    for dex in old['dex']:
        names.extend(x[1:-1]+'.class'for x in dex['classes']if x.startswith('Lorg/opencv/')and x.endswith(';'))
    need(len(names)==len(set(names))==59,'exact original59 OpenCV DEX class definitions')
    ocv=put(OUT/'ORIGINAL-OPENCV59-MEMBERS.json',dict(schema='hepta.original118.opencv-class-members.v1',
            source_inventory=ref(OLD_INVENTORY),members=sorted(names),class_count=59,phone_operations=0,
            dex_bodies_read=False,bytecode_reconstructed=False,jar_recovered=False))
    payload=read(archive);archive_pin=pin(payload)
    remote="""from pathlib import Path,PurePosixPath
import hashlib,io,json,os,stat,sys,zipfile
root=Path(DEST);rows=ROWS;expected=EXPECTED;tree=TREE
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p):
 a=p.lstat();b=p.read_bytes();z=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical single-link file');need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'unchanged file');return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,b):
 p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
 need(read(p)==b,'complete create-only readback');return ref(p)
need(os.getuid()==1000 and not root.exists()and root.parent.is_dir(),'new independent119 SDK import')
b=sys.stdin.buffer.read(expected['bytes']+1);need(pin(b)==expected,'whole exact compiled SDK archive')
os.umask(0o077);root.mkdir(mode=0o700);ar=put(root/'COMPLETE-SDK119.zip',b)
with zipfile.ZipFile(io.BytesIO(b))as z:
 need(z.namelist()==[r['path']for r in rows] and len(rows)==len(set(z.namelist())),'closed SDK export')
 for row in rows:
  name=row['path'];p=PurePosixPath(name);need(name==p.as_posix()and not p.is_absolute()and '..'not in p.parts and '\\\\'not in name,'safe SDK member')
  raw=z.read(name);need(pin(raw)=={k:row[k]for k in('bytes','sha256')},'whole exported member');put(root/name,raw)
source=json.loads(read(root.parent/'COMPILER-SOURCE-MANIFEST.json'));imported=json.loads(read(root/'COMPILER-SOURCE-MANIFEST.json'))
need(source==imported and source['tree_sha256']==tree,'exact same full119 source manifest')
for row in source['files']:need(pin(read(root.parent/'source'/row['path']))=={k:row[k]for k in('bytes','sha256')},'all actual source bytes unchanged')
c=json.loads(read(root/'COMPILE-RESULT.json'));inventory=json.loads(read(root/'SDK-CLASS-INVENTORY.json'))
need(c['passed']is True and c['complete_sdk119_built']is True and c['source_before']==c['source_after']==source['files']
 and c['source_tree_sha256']==tree and c['production_inputs']==source['production_inputs']and c['application_class_count']==1263,'entire actual119 compiler/source closure')
with zipfile.ZipFile(root/'actual119-sdk-classes.jar')as z:
 need(z.namelist()==[r['path']for r in inventory['application_classes']],'complete actual1263 inventory')
 for row in inventory['application_classes']:need(pin(z.read(row['path']))=={k:row[k]for k in('bytes','sha256')},'each real compiled class')
result=dict(schema='hepta.actual119.complete-sdk-import.v1',passed=True,jar=ref(root/'actual119-sdk-classes.jar'),
 compiler_result=ref(root/'COMPILE-RESULT.json'),class_inventory=ref(root/'SDK-CLASS-INVENTORY.json'),
 source_manifest=ref(root.parent/'COMPILER-SOURCE-MANIFEST.json'),source_tree_sha256=tree,archive=ar,
 java_source_count=261,application_class_count=1263,production_overlays=[],android_ports=[],
 phone_operations=0,dex_built=False,signed_apk_built=False,installed_on_phone=False,business_verified=False,current_phone_admission_granted=False)
rr=put(root/'SDK-IMPORT-RESULT.json',(json.dumps(result,sort_keys=True,indent=2)+'\\n').encode())
print(json.dumps(dict(passed=True,result=rr,jar=result['jar'],phone_operations=0)),flush=True)
"""
    remote=remote.replace('root=Path(DEST);rows=ROWS;expected=EXPECTED;tree=TREE',
        'root=Path('+repr(DEST)+');rows='+repr(rows)+';expected='+repr(archive_pin)+';tree='+repr(TREE))
    argv=['/usr/bin/ssh','-o','BatchMode=yes','-o','StrictHostKeyChecking=yes','-o','ConnectTimeout=10','ai395-lan',
          shlex.join(['/usr/bin/python3','-B','-c',remote])]
    p=subprocess.run(argv,input=payload,capture_output=True,timeout=120)
    stdout=put(OUT/'transfer.stdout',p.stdout);stderr=put(OUT/'transfer.stderr',p.stderr)
    need(p.returncode==0 and p.stderr==b'','complete strict-key SDK transfer; reconcile unknown remote output')
    result=json.loads(p.stdout);need(result['passed']is True,'actual destination full SDK verification')
    rr=put(OUT/'TRANSFER-RESULT.json',dict(schema='hepta.actual119.complete-sdk-transfer.v1',passed=True,export=export,
        archive=ref(archive),original_opencv_member_projection=ocv,actual_destination=result,stdout=stdout,stderr=stderr,
        phone_operations=0,dex_built=False,signed_apk_built=False))
    print(json.dumps(dict(passed=True,result=rr,destination=result,opencv59=ocv,opencv_members=sorted(names)),sort_keys=True),flush=True)
    return 0
if __name__=='__main__':raise SystemExit(main())
