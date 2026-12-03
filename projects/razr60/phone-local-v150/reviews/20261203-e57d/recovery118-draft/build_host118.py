#!/usr/bin/env python3
"""Actual118 full SDK host adapters. Signed APK and maintenance package remain unbound.

Derived from the byte-pinned original117 HOST producer; no application class is recompiled or overlaid. This producer executes only one
host javac invocation and bounded pure JVM argument/archive checks. No Phone,
ADB, root command, private state, cleanup socket or Android entry is invoked.
"""
from pathlib import Path,PurePosixPath
import hashlib,io,json,os,re,stat,struct,subprocess,sys,time,traceback,zipfile
R=Path('/home/qq/hepta-razr-root1876-20261129')
T = Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
BASE = T/'actual118-complete-sdk-classes'
SOURCE = T/'source'
OUT = T/'recovery118-full-sdk-verifiers-r2'
AUTHOR=R/'ctrip115-885e9c-maintenance116-author-369b-r1/source'
JDK=R/'toolchains/jdk-17.0.21+9'
JSON=R/'recovery114-full-sdk-verifiers-369b-r1/aosp-json-android34.jar'
BASE_READY_PIN = (286406, 'caadef20d22d2b7342136d1053ff44bd1d79bef377d0d2ae6025e9bdd47d9fb7')
ASSEMBLY_PIN = None  # Signed118 assembly is deliberately not bound by this HOST-only stage.
TREE = '354c5ad97733b76b58dd7ae27bc2e7ac56894fe4d38c29b32bf2b028f125e79e'
MANIFEST_PIN = (960324, '91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306')
COMPILE_PIN = (1559313, 'ee68d87cf4eb7b5b3bb6539a41e32f74f0cd6adf12e1c11156ac84929d76d6ef')
INVENTORY_PIN = (458097, '66b51198c0b3913bad54c3397b520dde31fcf3f32064d196490d44d218c8a05f')
CLASS_COUNT=1248
HOST_SOURCES={
 'RecoveryBusinessArchiveVerifier.java':(7224,'7742d36de61c2babdc3a66d06187f584e2f52ec6deffe4e56da3317fbaef8547'),
 'RecoveryFreshManifestWire.java':(1853,'19224b00b739dc52dc05893a8fa6e5f7a1a2bee2d0b4fc3c35fc3d3a94e3b237'),
 'RecoveryCurrentAbsenceVerifier.java':(7400,'5808ca8d56c3f70bf75114deb4e39511d16b3ac85533b4a2326798f9cf8a3a07'),
 'RecoveryAckArchiveVerifier.java':(6795,'abdfdaae3fda9d6d15bbbe01949187c00782eab38db622a9d436401200d8ad04')}
ENTRIES={'business':'org.trillionnium.hepta.background.RecoveryBusinessArchiveVerifier',
 'wire':'org.trillionnium.hepta.background.RecoveryFreshManifestWire',
 'raw':'org.trillionnium.hepta.background.RecoveryCurrentAbsenceVerifier',
 'ack':'org.trillionnium.hepta.local.RecoveryAckArchiveVerifier'}
JAVA_PINS={
 'bin/java':(16320,'a2195ae9f8a91b82f53df7e1d1b9a650937ebbabbf67d0240c6378b4fbd9990b'),
 'bin/javac':(16368,'1f0ccaede1af2ff0d3cbc6eda708080fa073237bb53a7b2340bbccc378db523f'),
 'release':(1627,'9568390645661374febde48f3c7a019f21cb116d6e4c627de29c119aa7bd0efc'),
 'lib/libjli.so':(120328,'fcb5e6a9031ab64399017ab5a71460887da501238d27ca3d929366b84e195a1a'),
 'lib/server/libjvm.so':(24062032,'9a00b72837fd20c9450cf113ef6526af174cac87d4746b1713de26f1103d0b68'),
 'lib/modules':(130545348,'fcdfc72acc1ec5e8542fc2170c587ef23edbbdeddcbf435f169d270e02469d7c')}
ORIGINALS=R/'ctrip115-permission-exit-origin-author-369b-r1/gate-r3'
MANIFEST_ORIGINAL=(4226,'bded8fb43ade4f45ac29b536bb2db15aa9dd24f613c1bad21544998b5bd751ae')
ARCHIVE_ORIGINAL=(187950,'de75b200c428ba290db89170d5f58f90add41b2a15afed586a08d98149addbaa')
MAIN='org.trillionnium.hepta.local.PublicProfileRetainedPreparationCleanupMain'
OLD_APK='62070efb4120496a0b187741d72e06b912be878e737a0ef80918ed6c4a189a2b'
CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'

def need(v,m):
 if not v:raise RuntimeError(m)
def sha(b):return hashlib.sha256(b).hexdigest()
def ident(b):return dict(bytes=len(b),sha256=sha(b))
def stamp(s):return (s.st_dev,s.st_ino,s.st_uid,s.st_mode,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
def read(p,pin=None):
 p=Path(p);a=p.lstat();need(p.is_absolute() and p.resolve()==p and (R in p.parents or T in p.parents) and stat.S_ISREG(a.st_mode) and a.st_nlink==1,'canonical bounded host input')
 b=p.read_bytes();need(stamp(a)==stamp(p.lstat()) and len(b)==a.st_size,'complete input unchanged')
 if pin is not None:need((len(b),sha(b))==pin,'exact pin '+str(p))
 return b
def ref(p):return dict(path=str(p),**ident(read(p)))
def write(p,b):
 need(p.parent.is_dir(),'existing explicit output parent')
 fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb') as f:f.write(b);f.flush();os.fsync(f.fileno())
 need(read(p)==b,'complete exclusive output readback');return ref(p)
def save(p,v):return write(p,(json.dumps(v,sort_keys=True,indent=2)+'\n').encode())
def archive(p,members):
 with zipfile.ZipFile(p,'x',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
  for name,raw in sorted(members.items()):
   q=PurePosixPath(name);need(name==q.as_posix() and not q.is_absolute() and '..' not in q.parts and '\\' not in name,'safe complete jar member')
   e=zipfile.ZipInfo(name,(1980,1,1,0,0,0));e.compress_type=zipfile.ZIP_DEFLATED;e.external_attr=0o100600<<16;z.writestr(e,raw)
 with zipfile.ZipFile(p) as z:
  need(len(z.namelist())==len(set(z.namelist()))==len(members) and set(z.namelist())==set(members),'closed jar members')
  for name,raw in members.items():need(z.read(name)==raw,'each full jar member byte-equal')
 return ref(p)

def main():
 need(len(sys.argv)==1 and isinstance(BASE_READY_PIN,tuple) and ASSEMBLY_PIN is None,'fixed118 HOST-only adapter build; signed assembly remains unbound')
 need(not OUT.exists(),'create-only actual118 host adapters')
 parent=json.loads(read(BASE/'HOST-READY.json',BASE_READY_PIN))
 manifest_path=T/'COMPILER-SOURCE-MANIFEST.json';manifest=json.loads(read(manifest_path,MANIFEST_PIN))
 compiled=json.loads(read(BASE/'COMPILE-RESULT.json',COMPILE_PIN));inv=json.loads(read(BASE/'SDK-CLASS-INVENTORY.json',INVENTORY_PIN))
 need(parent['schema']=='hepta.actual118.complete-sdk-classes-ai.v1' and parent['passed'] is True and parent['candidate_code_version']==118
  and parent['production_classes']==parent['jar_member_count']==CLASS_COUNT and parent['host_entry_classes']==0
  and parent['production_classes_byte_exact'] is True and parent['production_overlay'] is False and parent['production_recompiled'] is False,'actual full production-only SDK import')
 for key,path in [('source_manifest',manifest_path),('actual_compile_result',BASE/'COMPILE-RESULT.json'),('actual_class_inventory',BASE/'SDK-CLASS-INVENTORY.json')]:
  row=parent[key];need(type(row) is dict and set(row)=={'path','bytes','sha256'},'closed complete parent input ref')
  need(read(row['path'],(row['bytes'],row['sha256']))==read(path),'complete actual parent input bytes; explicit import-path aliases')
 need(compiled['passed'] is True and compiled['source_unchanged'] is True and compiled['version_code']==118 and compiled['application_class_count']==CLASS_COUNT
  and compiled['source_before']==manifest['files']==compiled['source_after'] and len(manifest['files'])==3864 and len(manifest['production_inputs'])==897
  and compiled['toolchain_before']==compiled['toolchain_after'] and all(r['exit_code']==0 for r in compiled['stages']),'actual complete SDK/source/toolchain provenance')
 need(manifest['tree_sha256']==compiled['source_tree_sha256']==inv['source_tree_sha256']==parent['source_tree_sha256']==TREE,'four complete source identities')
 rows=inv['application_classes'];need(len(rows)==CLASS_COUNT and all(set(r)=={'path','bytes','sha256','major_version'} and type(r['major_version']) is int and r['major_version']==52 for r in rows),'closed complete Java8 inventory')
 need(rows==parent['complete_class_inventory_join'] and inv['all_application_classes_in_dex'] is True and inv['framework_header_definitions']==[],'every SDK application class defined in actual DEX')
 jar_path=Path(parent['jar']['path']);jar_raw=read(jar_path,(parent['jar']['bytes'],parent['jar']['sha256']))
 with zipfile.ZipFile(io.BytesIO(jar_raw)) as z:
  need(len(z.namelist())==len(set(z.namelist()))==CLASS_COUNT and set(z.namelist())=={r['path'] for r in rows},'complete source jar membership')
  classes={r['path']:z.read(r['path']) for r in rows}
 for r in rows:
  b=classes[r['path']];need(ident(b)=={k:r[k]for k in ('bytes','sha256')} and b[:4]==b'\xca\xfe\xba\xbe' and struct.unpack_from('>H',b,6)[0]==52,'every original actual class byte')
 tools={n:ref(JDK/n) for n,pin in JAVA_PINS.items() if read(JDK/n,pin) is not None}
 jsonraw=read(JSON,(37369,'935060fcf98593335f53a0104ae6914ff98bb68e6eae824fbd9b87a3e7e35f15'))
 sources={name:read(AUTHOR/name,pin) for name,pin in HOST_SOURCES.items()}
 # Preserve the already-reviewed ACK producer family and unchanged maintenance receiver.
 prior_path=R/'diagnostic115-integrated-20261202-r1/SOURCE-MANIFEST.json'
 prior=json.loads(read(prior_path,(950892,'7ed026c95b691cbfe96b8e203a9936d264f006d782993a838f72f9abf398c4c5')))
 old={r['path']:r for r in prior['files']};current={r['path']:r for r in manifest['files']}
 names=sorted(n for n in current if n.startswith('src/org/trillionnium/hepta/local/RecoveryJournal') and n.endswith('.java'))
 names+=['src/org/trillionnium/hepta/local/LocalTaskSession.java','src/org/trillionnium/hepta/local/SessionRecovery.java',
  'src/org/trillionnium/hepta/local/PublicProfileRetainedPreparationCleanupMain.java',
  'src/org/trillionnium/hepta/local/RetainedProfileCleanupClient.java']
 joins=[]
 for name in names:
  need(current[name]==old[name],'unchanged ACK/receiver production '+name);pin=(current[name]['bytes'],current[name]['sha256'])
  p=SOURCE/name;q=prior_path.parent/'source'/name;need(read(p,pin)==read(q,pin),'complete original receiver/ACK source bytes')
  joins.append(dict(relative=name,actual118=ref(p),prior115=ref(q)))
 OUT.mkdir(mode=0o700)
 for d in ('source','classes','empty-sourcepath','evidence'): (OUT/d).mkdir(mode=0o700)
 for name,b in sources.items():write(OUT/'source'/name,b)
 write(OUT/'aosp-json-android34.jar',jsonraw)
 report=dict(schema='hepta.actual118.host-adapter-packaging-result.v1',passed=False,phone_operations=0,stages=[],author=ref(Path(__file__)))
 def run(label,argv,expected=None):
  start=time.monotonic_ns();p=subprocess.run(argv,cwd=OUT,stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=120,check=False)
  passed=p.returncode==0 and p.stderr==b'' if expected is None else p.returncode!=0 and expected.encode() in p.stderr and not any(x in p.stderr for x in (b'NoClassDefFoundError',b'NoSuchMethodError',b'ClassNotFoundException'))
  row=dict(label=label,argv=argv,exit_code=p.returncode,expected_rejection=expected,passed=passed,elapsed_monotonic_ns=time.monotonic_ns()-start,
   stdout=write(OUT/'evidence'/(label+'.stdout'),p.stdout),stderr=write(OUT/'evidence'/(label+'.stderr'),p.stderr))
  report['stages'].append(row);save(OUT/'evidence'/('STAGE-%02d.json'%len(report['stages'])),row);need(passed,'actual host stage '+label)
  return p.stdout
 try:
  run('compile-four-host-entries',[str(JDK/'bin/javac'),'-J-Xmx256m','-J-XX:+UseSerialGC','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-sourcepath',str(OUT/'empty-sourcepath'),'-cp',os.pathsep.join((str(JSON),str(jar_path))),'-d',str(OUT/'classes')]+[str(OUT/'source'/n) for n in HOST_SOURCES])
  extra={p.relative_to(OUT/'classes').as_posix():read(p) for p in (OUT/'classes').rglob('*.class')}
  expected={v.replace('.','/')+'.class' for v in ENTRIES.values()}|{'org/trillionnium/hepta/local/RecoveryAckArchiveVerifier$ReadOnlyStore.class'}
  need(set(extra)==expected and not set(extra)&set(classes),'only exact five host classes; no production compilation')
  for b in extra.values():need(b[:4]==b'\xca\xfe\xba\xbe' and struct.unpack_from('>H',b,6)[0]==52,'Java8 host entry class')
  jar=OUT/'recovery118-actual-sdk-verifiers.jar';archive(jar,{**classes,**extra});js=OUT/'aosp-json-android34.jar'
  prefix=[str(JDK/'bin/java'),'-Xmx128m','-XX:+UseSerialGC','-cp',str(jar)+os.pathsep+str(js)]
  for label,expected in [('business','ARGUMENTS'),('wire','manifest archive required'),('raw','CURRENT_ABSENCE_ARGUMENTS'),('ack','ACK_CAPTURE_ARGUMENTS')]:run(label+'-empty-args-refused',prefix+[ENTRIES[label]],expected)
  mf=ORIGINALS/'canonical-manifest.json';ar=ORIGINALS/'canonical-originals.bin';read(mf,MANIFEST_ORIGINAL);read(ar,ARCHIVE_ORIGINAL)
  actual=run('original885e-full-request',prefix+[ENTRIES['business'],str(mf),str(ar)]);proof=json.loads(actual)
  need(proof['schema']=='hepta.host-business-originals-replay.v1' and proof['verified'] is True and proof['phone_operations']==0
   and proof['current_absence_claimed'] is False and proof['typed_historical_business_receipt_verified'] is False and proof['live_only'] is False
   and proof['proof_schema']=='hepta.public-profile-pre-native-permission-exit-absence.v1' and proof['task_id']=='885e9c2567ca4301b5388213bfdad5b8'
   and len(proof['original_files'])==10 and proof['manifest_sha256']==MANIFEST_ORIGINAL[1] and proof['archive_sha256']==ARCHIVE_ORIGINAL[1],'actual complete118 Request on immutable original ten bodies, host-only manifest')
  run('original885e-wire',prefix+[ENTRIES['wire'],str(mf),str(ar)])
  entries=[dict(path=n,**ident(b)) for n,b in sorted(extra.items())]
  for n,pin in JAVA_PINS.items():read(JDK/n,pin)
  need(read(jar_path)==jar_raw and read(JSON)==jsonraw and all(read(AUTHOR/n,HOST_SOURCES[n])==b for n,b in sources.items()),'all original classes/runtime/entry sources unchanged')
  ready=dict(schema='hepta.actual118.complete-sdk-jvm-verifiers-preassembly.v1',passed=True,candidate_code_version=118,
   receiver_expected_version=115,receiver_installation_rechecked=False,source_manifest=ref(manifest_path),source_tree_sha256=TREE,
   actual_compile_result=ref(BASE/'COMPILE-RESULT.json'),actual_class_inventory=ref(BASE/'SDK-CLASS-INVENTORY.json'),
   assembly_result=None,assembly_required_for_phone_admission=True,mac_ready=parent['original_mac_ready'],complete_sdk_import=ref(BASE/'HOST-READY.json'),
   production_classes=CLASS_COUNT,entry_classes=len(extra),jar_member_count=CLASS_COUNT+len(extra),production_classes_byte_exact=True,
   production_overlay=False,production_recompiled=False,class_join_is_complete_actual_sdk_inventory=True,complete_class_inventory_join=rows,
   jar=ref(jar),json_runtime=ref(js),java_runtime=tools,host_entry_sources={n:ref(AUTHOR/n)for n in sources},
   packaged_host_entry_sources={n:ref(OUT/'source'/n)for n in sources},entry_class_inventory=entries,unchanged_receiver_ack_source_join=joins,
   phone_operations=0,current_absence_claimed=False,current_actual_capture_validation_required=True,
   actual_originals_request_replayed=True,actual_originals_manifest_uses_host_fixture_clock_and_two_descriptors=True,
   actual_current_phone_absence_verified=False,actual_commit_capture_replayed=False,actual_ack_capture_replayed=False,
   stages=report['stages'],author=ref(Path(__file__)))
  for k,v in ENTRIES.items():ready[k+'_entry']=v;ready[k+'_argv_prefix']=prefix+[v]
  hr=save(OUT/'HOST-ADAPTERS.json',ready)
  report.update(passed=True,host_adapters=hr,jar=ref(jar),production_classes=CLASS_COUNT,entry_classes=len(extra),signed_assembly_bound=False,maintenance_package_built=False,current_phone_admission_granted=False)
 except BaseException as error:report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
 result=save(OUT/'RESULT.json',report);print(json.dumps(dict(passed=report['passed'],result=result,host_adapters=report.get('host_adapters'),signed_assembly_bound=False,maintenance_package_built=False,error=report.get('error'),phone_operations=0)),flush=True)
 return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
