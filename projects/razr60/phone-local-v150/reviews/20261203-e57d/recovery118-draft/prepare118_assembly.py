from pathlib import Path
import ast,difflib,hashlib,json,os,shutil,sys,zipfile
R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1');S=R/'source';P=R/'package-source'
B=Path('/home/qq/hepta-razr-root1876-20261129')
TREE='354c5ad97733b76b58dd7ae27bc2e7ac56894fe4d38c29b32bf2b028f125e79e'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p):
 a=p.lstat();need(p.resolve()==p and p.is_file()and not p.is_symlink()and a.st_nlink==1,'canonical one-link input '+str(p));b=p.read_bytes();z=p.lstat();need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'stable input');return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def save(p,v):
 b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
 need(read(p)==b,'output byte readback');return ref(p)
def snapshot(root):
 ps=sorted(root.rglob('*'));need(not any(p.is_symlink()for p in ps),'source no symlinks');return [dict(path=p.relative_to(root).as_posix(),**pin(read(p)))for p in ps if p.is_file()]
def pinned(p,w):
 b=read(p);need(pin(b)==w,'exact artifact '+str(p));return b
raw=sys.stdin.buffer.read();need(pin(raw)==dict(bytes=25922,sha256='891958be9db034925fc986e59cf13cd62b176a08073c642f4acc96fb3ea7b7c2'),'original complete117 assembler')
need(os.getuid()==1000 and not P.exists(),'ordinary user and fresh package compiler snapshot')
manifest_path=R/'COMPILER-SOURCE-MANIFEST.json';manifest_raw=pinned(manifest_path,dict(bytes=960324,sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306'));cm=json.loads(manifest_raw)
need(cm['tree_sha256']==TREE and len(cm['files'])==3864 and len(cm['production_inputs'])==897,'exact full118 compiler source')
host=json.loads(read(R/'HOST-SOURCE-AFTER-BINDINGS.json'));before=snapshot(S);need(before==host['files']and host['production_inputs']==cm['production_inputs'],'current HOST fullsource and exact compiled production')
rows=json.loads(read(R/'author/HOST-BINDINGS.json'))['files']+json.loads(read(R/'author/HOST-BINDINGS-EXTRA.json'));bindings={r['path']:r for r in rows};need(len(bindings)==len(rows)==10,'closed10 HOST-only bindings')
production={r['path']for r in cm['production_inputs']};need(not production.intersection(bindings),'no production inverse')
P.mkdir(mode=0o700)
for row in cm['files']:
 relative=row['path'];b=read(S/relative)
 if relative in bindings:
  proof=bindings[relative];need(pin(b)==proof['candidate'],'whole bound HOST file');t=b.decode()
  for e in reversed(proof['edits']):
   if 'offset_after'in e:
    at=e['offset_after'];need(t[at:at+len(e['after'])]==e['after'],'positioned HOST inverse');t=t[:at]+e['before']+t[at+len(e['after']):]
   else:need(t.count(e['after'])==e['count'],'unique HOST inverse');t=t.replace(e['after'],e['before'],e['count'])
  b=t.encode();need(pin(b)==proof['original'],'whole original compiler helper restored')
 need(pin(b)=={k:row[k]for k in('bytes','sha256')},'complete exact compiler snapshot member '+relative);save(P/relative,b)
need(snapshot(P)==cm['files']and snapshot(S)==before,'full3864 compiler snapshot and HOST unchanged')
freeze=save(R/'SOURCE118-FREEZE.json',dict(schema='hepta.current118.exact-compiler-source-freeze.v1',frozen=True,source_manifest=ref(manifest_path),tree_sha256=TREE,package_source=str(P),source_files=3864,production_inputs=897,production_classes=1248,compiled_source_snapshot_byte_exact=True,current_HOST_source=ref(R/'HOST-SOURCE-AFTER-BINDINGS.json'),HOST_only_inverses=10,production_changes=0,phone_operations=0))
native_versions={};native_refs={}
donor116=B/'diagnostic116-369b-r1/hepta-local-0.116.0-diagnostic.apk';pinned(donor116,dict(bytes=45465391,sha256='752fdfd516399d2b1897acbb3a68c4dc81aaf77e29c66fb0d35e96f1d5c501a0'))
r116=json.loads(pinned(B/'diagnostic116-369b-r1/RESULT.json',dict(bytes=15110,sha256='a0362ca66314546a96f4e274ccf52585979b930a5ebff6a280589d9ea2a8f31a')))
donor117=B/'diagnostic117-369b-r1/hepta-local-0.117.0-diagnostic.apk';pinned(donor117,dict(bytes=45465390,sha256='182b1b286e0e86c0db043d76531816ceddade171583cc253324a6d79b8a9227a'))
d115=r116['donor_apk'];donor115=Path(d115['path']);pinned(donor115,{k:d115[k]for k in('bytes','sha256')});j115=r116['donor_result'];r115=json.loads(pinned(Path(j115['path']),{k:j115[k]for k in('bytes','sha256')}));need(r115['passed']and r115['version_code']==115,'actual115 donor lineage')
for version,p in ((115,donor115),(116,donor116),(117,donor117)):
 with zipfile.ZipFile(p)as z:
  names=z.namelist();need(len(names)==len(set(names)),'unique signed donor ZIP');native_versions[version]={n:z.read(n)for n in names if n.startswith('lib/')}
 native_refs[str(version)]=ref(p)
baseline=native_versions[116];need(len(baseline)==32 and native_versions[115]==baseline==native_versions[117],'all32 whole native members identical115116117')
need(read(R/'android-compiled/libhepta_local_runner.so')==baseline['lib/arm64-v8a/libhepta_local_runner.so'],'new118 compiler local runner exactly retained native')
audit=save(R/'NATIVE115-116-117-118-PREASSEMBLY.json',dict(schema='hepta.current118.native-preassembly-comparison.v1',passed=True,donor_apks=native_refs,members=[dict(path=n,**pin(b))for n,b in sorted(baseline.items())],member_count=32,unchanged_count=32,changed_count=0,full_bytes_compared=True,new118_local_runner=ref(R/'android-compiled/libhepta_local_runner.so'),new118_runtime_execution_claimed=False,phone_operations=0))
t=raw.decode();edits=[]
def replace(a,b,n=1):
 global t
 need(t.count(a)==n,'exact assembler binding seam '+a);parts=t.split(a);positions=[];offset=0
 for part in parts[:-1]:offset+=len(part);positions.append(offset);offset+=len(b)
 t=b.join(parts);edits.append(dict(before=a,after=b,count=n,positions_after=positions))
replace("SOURCE = R/'diagnostic117-integrated-20261203-r1/source'",'SOURCE = Path('+repr(str(P))+')')
replace("MANIFEST = SOURCE.parent/'SOURCE-MANIFEST.json'",'MANIFEST = Path('+repr(str(manifest_path))+')')
replace("OUT = R/'diagnostic117-369b-r1'",'OUT = Path('+repr(str(R/'diagnostic118-r1'))+')')
replace("EXPORT = R/'COMPILED-ANDROID-EXPORT117-369b-r1.json'",'EXPORT = Path('+repr(str(R/'sdk-transfer-r1/COMPILED-ANDROID-EXPORT118.json'))+')')
replace("EXPORT_PIN = {'bytes': 4989, 'sha256': '39652093c9869ec500dd36cad71c331bb674e00a4b147bbca6b97e745710bceb'}","EXPORT_PIN = {'bytes': 4925, 'sha256': 'a8d88d55d5adc699248a9d9563928b4011fd81c75f8ec6217bcbff5b45e6c9a9'}")
replace("ARCHIVE = R/'COMPILED-ANDROID-EXPORT117-369b-r1.zip'",'ARCHIVE = Path('+repr(str(R/'sdk-transfer-r1/COMPILED-ANDROID-EXPORT118.zip'))+')')
replace("ARCHIVE_PIN = {'bytes': 3780545, 'sha256': '2136e47911a01f3f9c9b0b54883c5c2a0764c68972611991f40e854dc005dd87'}","ARCHIVE_PIN = {'bytes': 3787796, 'sha256': 'b9370b429a60f1c364e3f5ab7a3c8eec944e302022fb9b2680bc321e23dbde63'}")
replace("SOURCE_FREEZE = R/'SOURCE117-FREEZE-369b-r1.json'",'SOURCE_FREEZE = Path('+repr(freeze['path'])+')')
replace("TREE = '81e5e096d9d67329f1579d9e213d67a2a20495920f90db02d80d107a93bdd036'",'TREE = '+repr(TREE))
replace("MANIFEST_PIN = {'bytes': 949332, 'sha256': '5ee4420076cc3099df5f0adc5aaec98104574bea774e7873a99ecddb2ef882ff'}",'MANIFEST_PIN = '+repr(pin(manifest_raw)))
replace("SOURCE_FREEZE_PIN = {'bytes': 2357, 'sha256': '3fc9598bf2664ec79b24fca5c88a4e51516766d716ef33849e25b6597c66675e'}",'SOURCE_FREEZE_PIN = '+repr({k:freeze[k]for k in('bytes','sha256')}))
replace('len(before) == 3862','len(before) == 3864')
for a,b in [('Sign isolated117','Sign isolated118'),('actual117','actual118'),('isolated117','isolated118'),('integrated117','integrated118'),('final117','final118'),('frozen117','frozen118'),('inventory117','inventory118'),('version117','version118'),('build117_identity','build118_identity'),('compiled117','compiled118'),('0.117.0','0.118.0'),("'sign117'","'sign118'"),("'verify117'","'verify118'"),('signer117','signer118'),('through117','through118'),('to117','to118'),('version_code=117','version_code=118'),("compile_result['version_code'] == 117","compile_result['version_code'] == 118"),("versionCode='117'","versionCode='118'")]:
 n=t.count(a);need(n>0,'closed version binding '+a);replace(a,b,n)
inverse=t
for e in reversed(edits):
 for at in reversed(e['positions_after']):
  need(inverse[at:at+len(e['after'])]==e['after'],'exact positioned assembler inverse');inverse=inverse[:at]+e['before']+inverse[at+len(e['after']):]
need(inverse.encode()==raw,'entire original assembler restored; no assertion deletion');ast.parse(t)
old_tree=ast.parse(raw);new_tree=ast.parse(t)
for name in ('need','ident','read','ref','save','snapshot','safe','native_component'):
 a=next(n for n in old_tree.body if isinstance(n,ast.FunctionDef)and n.name==name);b=next(n for n in new_tree.body if isinstance(n,ast.FunctionDef)and n.name==name);need(ast.dump(a,include_attributes=False)==ast.dump(b,include_attributes=False),'original exact helper/native verifier '+name)
author=save(R/'author/assemble118_bound_r1.py',t.encode());binding=save(R/'author/ASSEMBLER118-BINDINGS.json',dict(original_author=pin(raw),candidate_author=author,edits=edits,whole_original_restored=True,assertions_removed=0,native_component_verifier_byte_exact=True,phone_operations=0))
need(snapshot(S)==before and snapshot(P)==cm['files'],'both source snapshots unchanged')
rr=save(R/'ASSEMBLY-PREPARE-RESULT.json',dict(passed=True,source_freeze=freeze,compiler_manifest=ref(manifest_path),source_tree_sha256=TREE,assembler=author,bindings=binding,native_comparison=audit,canonical185_pass_claimed=False,phone_operations=0,installed_on_phone=False))
print(json.dumps(dict(passed=True,result=rr,assembler=author,freeze=freeze,native32_unchanged=True,phone_operations=0)),flush=True)
