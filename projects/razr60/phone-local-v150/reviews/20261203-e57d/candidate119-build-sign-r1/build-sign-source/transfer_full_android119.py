#!/usr/bin/env python3
"""Transfer exact successful full Android119 outputs; no phone operation."""
from pathlib import Path
import hashlib, json, os, shlex, stat, struct, subprocess, sys
sys.dont_write_bytecode=True
R=Path('/Users/qianqi/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
BUILD=R/'build-r2';OUT=R/'android-transfer-r1'
DEST='/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/android-transfer-r1'
ROWS=[
 dict(name='COMPILED-ANDROID-EXPORT119.json',path=str(BUILD/'COMPILED-ANDROID-EXPORT119.json'),bytes=4941,sha256='d7c0c2b5f782d8ea549ed3ec875eb17e5d06fa6c288a6243cdbd4066e6252547'),
 dict(name='COMPILED-ANDROID-EXPORT119.zip',path=str(BUILD/'COMPILED-ANDROID-EXPORT119.zip'),bytes=3799306,sha256='0bc909d31b5f222fde93ce9b5c6de4255be81060c009b7c2a9e140b23769dbd2'),
 dict(name='FULL-ANDROID-BUILD-RESULT-r2.json',path=str(R/'FULL-ANDROID-BUILD-RESULT-r2.json'),bytes=10845,sha256='df14d5309be964ed62c437d560a90f456ba5d76cafe9847197aa602a21d985ff')]
TREE='da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p,expected=None):
    a=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link input')
    b=p.read_bytes();z=p.lstat();stamp=lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(a)==stamp(z)and len(b)==a.st_size,'unchanged complete input')
    if expected is not None:need(pin(b)==expected,'exact full compiler artifact')
    return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,b):
    p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
    need(read(p)==b,'whole output readback');return ref(p)
def main():
    need(not sys.argv[1:]and not OUT.exists(),'new exact full Android transfer output')
    bodies=[read(Path(r['path']),{k:r[k]for k in('bytes','sha256')})for r in ROWS]
    os.umask(0o077);OUT.mkdir(mode=0o700)
    remote="""from pathlib import Path
import hashlib,io,json,os,stat,sys,zipfile
R=Path(DEST);rows=ROWS;tree=TREE
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p):
 a=p.lstat();b=p.read_bytes();z=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link input');need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'unchanged input');return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def put(p,b):
 p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
 need(read(p)==b,'complete create-only output');return ref(p)
need(os.getuid()==1000 and not R.exists()and R.parent.is_dir(),'new fixed full119 artifact transfer')
total=sum(x['bytes']for x in rows);payload=sys.stdin.buffer.read(total+1);need(len(payload)==total,'complete exact transferred body')
cursor=0;bodies={}
for row in rows:
 b=payload[cursor:cursor+row['bytes']];cursor+=row['bytes'];need(pin(b)=={k:row[k]for k in('bytes','sha256')},'all full compiler input pins');bodies[row['name']]=b
export=json.loads(bodies['COMPILED-ANDROID-EXPORT119.json']);full=json.loads(bodies['FULL-ANDROID-BUILD-RESULT-r2.json'])
need(export['passed']is True and full['passed']is True and export['source_tree_sha256']==full['source_tree_sha256']==tree,'actual complete119 build')
manifest=json.loads(read(R.parent/'COMPILER-SOURCE-MANIFEST.json'));need(manifest['tree_sha256']==tree,'same complete119 source')
with zipfile.ZipFile(io.BytesIO(bodies['COMPILED-ANDROID-EXPORT119.zip']))as z:
 members={x['path']:x for x in export['files']};need(len(members)==len(export['files'])and set(z.namelist())==set(members)and len(z.namelist())==len(set(z.namelist())),'closed whole Android export')
 for name,row in members.items():need(pin(z.read(name))=={k:row[k]for k in('bytes','sha256')},'all original Android export members')
 c=json.loads(z.read('COMPILE-RESULT.json'));i=json.loads(z.read('SDK-CLASS-INVENTORY.json'));old=json.loads(read(R.parent/'actual119-complete-sdk-classes/SDK-CLASS-INVENTORY.json'))
 need(c['passed']is True and c['source_before']==c['source_after']==manifest['files']and c['application_class_count']==1263 and c['version_code']==119,'complete actual source/compiler join')
 need(i['application_classes']==old['application_classes'],'all1263 previous independent SDK class bytes equal final complete DEX compilation')
 native=z.read('libhepta_local_runner.so')
 old_apk=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/diagnostic118-r1/hepta-local-0.118.0-diagnostic.apk')
 oldraw=read(old_apk);need(pin(oldraw)==dict(bytes=45465388,sha256='ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3'),'original signed118')
 with zipfile.ZipFile(io.BytesIO(oldraw))as donor:need(native==donor.read('lib/arm64-v8a/libhepta_local_runner.so'),'actual newly compiled native runner equals measured118 runtime')
os.umask(0o077);R.mkdir(mode=0o700);written={name:put(R/name,b)for name,b in bodies.items()}
result=dict(schema='hepta.actual119.complete-android-transfer.v1',passed=True,files=written,source_manifest=ref(R.parent/'COMPILER-SOURCE-MANIFEST.json'),
 source_tree_sha256=tree,actual_full_sdk_class_count=1263,all_actual_sdk_class_bytes_equal=True,actual_compiled_native_runner_matches118=True,
 source_unchanged=True,phone_operations=0,signed=False,installed_on_phone=False,business_verified=False)
rr=put(R/'TRANSFER-RESULT.json',(json.dumps(result,sort_keys=True,indent=2)+'\\n').encode())
print(json.dumps(dict(passed=True,result=rr,export=written['COMPILED-ANDROID-EXPORT119.json'],archive=written['COMPILED-ANDROID-EXPORT119.zip'],all1263_class_bytes_equal=True,native_runner_matches118=True,phone_operations=0)),flush=True)
""".replace('R=Path(DEST);rows=ROWS;tree=TREE','R=Path('+repr(DEST)+');rows='+repr(ROWS)+';tree='+repr(TREE))
    argv=['/usr/bin/ssh','-o','BatchMode=yes','-o','StrictHostKeyChecking=yes','-o','ConnectTimeout=10','ai395-lan',
          shlex.join(['/usr/bin/python3','-B','-c',remote])]
    p=subprocess.run(argv,input=b''.join(bodies),capture_output=True,timeout=180)
    stdout=put(OUT/'transfer.stdout',p.stdout);stderr=put(OUT/'transfer.stderr',p.stderr)
    need(p.returncode==0 and p.stderr==b'','actual strict-key full transfer; reconcile any unknown receiver result')
    value=json.loads(p.stdout);need(value['passed']is True,'complete actual receiver verification')
    rr=put(OUT/'RESULT.json',(json.dumps(dict(schema='hepta.actual119.complete-android-transfer-launch.v1',passed=True,
        original_inputs=ROWS,actual_destination=value,stdout=stdout,stderr=stderr,phone_operations=0),sort_keys=True,indent=2)+'\n').encode())
    print(json.dumps(dict(passed=True,result=rr,destination=value,phone_operations=0)),flush=True)
    return 0
if __name__=='__main__':raise SystemExit(main())
