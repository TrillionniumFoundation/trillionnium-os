"""Compile and freeze independent data-only Ctrip consumers against actual SDK119."""
from pathlib import Path,PurePosixPath
import ast,base64,hashlib,io,json,os,subprocess,sys,time,zipfile
D=Path('/home/qq/hepta-ctrip-readonly-consumers119-e57dd0181fd1-20261203-r1')
OLD=Path('/home/qq/hepta-ctrip-readonly-consumers118-e57dd0181fd1-20261203-r2')
R=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
B=Path('/home/qq/hepta-razr-root1876-20261129')
SDK=R/'actual119-complete-sdk-classes/actual119-sdk-classes.jar'
JDK=B/'toolchains/jdk-17.0.21+9';JSON=B/'toolchains/json-20240303.jar'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p,expected=None):
 p=Path(p);need(p.is_absolute()and p.resolve(strict=True)==p and p.is_file()and not p.is_symlink()and p.stat().st_nlink==1,'canonical single-link original')
 a=p.stat();b=p.read_bytes();c=p.stat();need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(c.st_dev,c.st_ino,c.st_size,c.st_mtime_ns,c.st_ctime_ns),'unchanged full input')
 if expected is not None:need(pin(b)==expected,'exact complete input: '+str(p))
 return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def save(p,v):
 b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,ensure_ascii=False,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
 return ref(p)
def snapshot():return [dict(path=p.relative_to(D).as_posix(),**pin(read(p)))for p in sorted(D.rglob('*'))if p.is_file()]
os.umask(0o077);need(os.getuid()==1000 and not D.exists(),'ordinary user and fresh independent consumer directory')
payload=json.loads(sys.stdin.buffer.read());need(set(payload)=={'bundle','bundle_pin','author','author_pin'},'closed host preparation payload')
bundle=base64.b64decode(payload['bundle'],validate=True);author=base64.b64decode(payload['author'],validate=True)
need(pin(bundle)==payload['bundle_pin']and pin(author)==payload['author_pin'],'complete transport bytes')
bindings={
 'sdk':(SDK,dict(bytes=3647645,sha256='432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73')),
 'source_manifest':(R/'COMPILER-SOURCE-MANIFEST.json',dict(bytes=948122,sha256='109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf')),
 'source_freeze':(R/'SOURCE119-FREEZE.json',dict(bytes=4518,sha256='49f21b7766cc3fa01a9d3b7487d7bb0f013414debb382f53ef4aadced715a7b0')),
 'sdk_import':(R/'actual119-complete-sdk-classes/SDK-IMPORT-RESULT.json',dict(bytes=1721,sha256='18a8a2f66e4acbd0d276d4a2c9dcebe761a975ac01774c0d78dee6659951dff3')),
 'full_compile_join':(R/'full-sdk119-host-inputs-r1/SDK-FULL-JOIN-RESULT.json',dict(bytes=18149,sha256='e27003e81fc8ec83d860785ff0284a0066eb1b99ce7cdae174cbbeefa8ef67e9')),
 'signed_apk':(R/'diagnostic119-r1/hepta-local-0.119.0-diagnostic.apk',dict(bytes=45481774,sha256='8923784fc2b5d54a418673babfe83b428629b92270a57c8c8e400089a529525b')),
 'json':(JSON,dict(bytes=78332,sha256='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed')),
 'unchanged118_freeze':(OLD/'FREEZE.json',dict(bytes=18024,sha256='6453baf7b94261800f157cf86a034c7ffb6394ed5e733136b2fe3ba49a841539')),
}
for p,v in bindings.values():read(p,v)
compiler=json.loads(read(bindings['source_manifest'][0]));need(len(compiler['files'])==3867 and len(compiler['production_inputs'])==900 and compiler['candidate_version_code']==119,'complete actual119 compiler source')
with zipfile.ZipFile(io.BytesIO(read(SDK)))as z:need(sum(n.endswith('.class')for n in z.namelist())==1263,'actual complete1263 production class jar')
members={}
with zipfile.ZipFile(io.BytesIO(bundle))as z:
 need(len(z.namelist())==len(set(z.namelist())),'unique source transport')
 for name in z.namelist():
  need(PurePosixPath(name).name==name and name not in ('.','..')and not name.endswith('/'),'closed flat source transport')
  members[name]=z.read(name)
need(set(members)=={'CtripHistoryReplay.py','CtripHistoryFacts.java','CtripHistoryFactsLinkHostTest.java','test_history_integrity.py','RetainedFrameSourceHostTest.java','VlmReceiptReplay.java','NativeFrameReplay.java','PublicationArtifactHostTest.java','SOURCE-DERIVATION.json'},'exact8 sources and derivation')
derivation=json.loads(members['SOURCE-DERIVATION.json']);need(len(derivation['changes'])==7,'all7 existing sources accounted')
old_paths={'NativeFrameReplay.java':'provider-candidate-r2/NativeFrameReplay.java','RetainedFrameSourceHostTest.java':'provider-candidate-r2/RetainedFrameSourceHostTest.java','VlmReceiptReplay.java':'reference/VlmReceiptReplay.java'}
originals=[]
for change in derivation['changes']:
 name=change['path'];raw=members[name];need(pin(raw)==change['candidate'],'exact new source candidate')
 actual_old=OLD/old_paths.get(name,name);prior=read(actual_old,{k:change['original'][k]for k in ('bytes','sha256')});text=raw.decode()
 for e in reversed(change['exact_splices']):
  need(text.count(e['after'])==e['count'],'one exact complete source inverse');text=text.replace(e['after'],e['before'],e['count'])
 need(text.encode()==prior,'entire frozen118 original restored')
 for e in change['exact_splices']:
  need(text.count(e['before'])==e['count'],'one exact source forward');text=text.replace(e['before'],e['after'],e['count'])
 need(text.encode()==raw,'whole new source roundtrip');originals.append(ref(actual_old))
D.mkdir(mode=0o700)
for name,raw in members.items():
 if name.endswith('.py'):ast.parse(raw,filename=name)
 save(D/name,raw)
save(D/'build_host119.py',author);save(D/'SOURCE-BUNDLE.zip',bundle)
source_refs={name:ref(D/name)for name in members};external={name:dict(path=str(p),**v)for name,(p,v)in bindings.items()}
tools=[ref(JDK/'bin/java'),ref(JDK/'bin/javac'),ref(JDK/'lib/modules'),ref(JDK/'lib/ct.sym')]
(D/'classes').mkdir();(D/'test-tmp').mkdir();env=dict(os.environ);env['PYTHONDONTWRITEBYTECODE']='1';env['TMPDIR']=str(D/'test-tmp')
for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH'):env.pop(k,None)
result=dict(schema='hepta.actual119.ctrip-readonly-consumer-compile.v1',passed=False,source_inputs=source_refs,external_inputs=external,original118_inputs=originals,tools_before=tools,stages=[],phone_operations=0,android_ports=[],production_overlays=[],actual_archive_consumed=False,business_qualified=False)
def stage(name,argv):
 start=time.monotonic()
 with(D/(name+'.stdout')).open('xb')as out,(D/(name+'.stderr')).open('xb')as err:r=subprocess.run(list(map(str,argv)),cwd=D,env=env,stdout=out,stderr=err,timeout=120)
 row=dict(name=name,argv=list(map(str,argv)),exit_code=r.returncode,elapsed_s=time.monotonic()-start,stdout=ref(D/(name+'.stdout')),stderr=ref(D/(name+'.stderr')));result['stages'].append(row);need(r.returncode==0,'actual stage failed: '+name)
try:
 cp=str(SDK)+os.pathsep+str(JSON);java_sources=[D/n for n in sorted(members)if n.endswith('.java')]
 stage('compile',[JDK/'bin/javac','--release','17','-encoding','UTF-8','-proc:none','-Xlint:all','-Werror','-cp',cp,'-d',D/'classes']+java_sources)
 java=[JDK/'bin/java','-Xmx512m','-XX:+UseSerialGC','-Djava.io.tmpdir='+str(D/'test-tmp'),'-cp',str(D/'classes')+os.pathsep+cp]
 stage('actual-sdk-link',java+['org.trillionnium.hepta.local.CtripHistoryFactsLinkHostTest',SDK])
 stage('original-frame-source-paths',java+['org.trillionnium.hepta.local.RetainedFrameSourceHostTest',SDK])
 stage('original-C-descriptor',java+['org.trillionnium.hepta.local.PublicationArtifactHostTest',SDK])
 stage('original-python-integrity',[sys.executable,'-I','-B',D/'test_history_integrity.py'])
 for name,count in [('original-frame-source-paths',10),('original-C-descriptor',15)]:
  d=json.loads(read(D/(name+'.stdout')));need(d['passed']is True and d['cases']==count and d['phone_operations']==0 and d['business_qualified']is False,'actual finite HOST test result')
 need(b'Ran 30 tests' in read(D/'original-python-integrity.stderr')and read(D/'original-python-integrity.stderr').rstrip().endswith(b'OK'),'all original30 Python assertions suites')
 classes=[dict(path=str(p),**pin(read(p)),major_version=int.from_bytes(read(p)[6:8],'big'))for p in sorted((D/'classes').rglob('*.class'))]
 need(classes and all(r['major_version']==61 for r in classes),'actual complete host compiler class outputs')
 result.update(passed=True,classes=classes,actual_sdk_classes=1263,full_source_count=3867,production_inputs=900,original_frame_cases=10,C_descriptor_cases=15,python_integrity_cases=30,whole_original118_source_inverse=True,actual119_original_publication_contract_invoked=True)
except Exception as error:result['error']=dict(type=type(error).__name__,message=str(error))
finally:
 result['sources_unchanged']=all(ref(D/n)==r for n,r in source_refs.items());result['external_unchanged']=all(ref(Path(r['path']))==r for r in external.values());result['original118_unchanged']=all(ref(Path(r['path']))==r for r in originals);result['tools_unchanged']=[ref(JDK/'bin/java'),ref(JDK/'bin/javac'),ref(JDK/'lib/modules'),ref(JDK/'lib/ct.sym')]==tools
 result['passed']=result['passed']and all(result[k]for k in ('sources_unchanged','external_unchanged','original118_unchanged','tools_unchanged'))
 rr=save(D/'RESULT.json',result)
if result['passed']:
 cp=str(D/'classes')+os.pathsep+str(SDK)+os.pathsep+str(JSON);java=[str(JDK/'bin/java'),'-Xmx512m','-XX:+UseSerialGC','-cp',cp]
 argv=dict(schema='hepta.actual119.ctrip-readonly-argv.v1',phone_operations=0,placeholders_are_unbound=True,required_order=['provider','vlm_if_visual','facts','history'])
 for label,name in [('provider','NativeFrameReplay'),('vlm_if_visual','VlmReceiptReplay'),('facts','CtripHistoryFacts')]:argv[label]=java+['org.trillionnium.hepta.local.'+name,'<COLLECTION_ROOT>',str(SDK),'<NEW_'+label.upper()+'_JSON>']
 argv['history']=['/usr/bin/python3','-I','-B',str(D/'CtripHistoryReplay.py'),'--collection','<COLLECTION_ROOT>','--session-state','<ORIGINAL_SESSION_STATE_JSON>','--manifest-sha256','<COLLECTION_RESULT_SHA256>','--state-sha256','<ORIGINAL_SESSION_STATE_SHA256>','--provider-proof','<NEW_PROVIDER_JSON>','--provider-proof-sha256','<ACTUAL_PROVIDER_JSON_SHA256>','--facts-proof','<NEW_FACTS_JSON>','--facts-proof-sha256','<ACTUAL_FACTS_JSON_SHA256>','--output','<NEW_HISTORY_OUTPUT_DIRECTORY>']
 argv['visual_history_extra_args']=['--vlm-proof','<NEW_VLM_IF_VISUAL_JSON>','--vlm-proof-sha256','<ACTUAL_VLM_JSON_SHA256>'];argv['output_create_only_outside_archive_and_frozen_consumer']=True
 ar=save(D/'RUN-ARGV.json',argv);frozen=snapshot();fr=save(D/'FREEZE.json',dict(schema='hepta.actual119.ctrip-readonly-consumer-freeze.v1',passed=True,files=frozen,compile_result=rr,run_argv=ar,phone_operations=0,actual_archive_consumed=False,business_qualified=False))
 for p in D.rglob('*'):
  if p.is_file():p.chmod(0o400)
 print(json.dumps(dict(result=rr,freeze=fr,run_argv=ar,passed=True,phone_operations=0)),flush=True)
else:print(json.dumps(dict(result=rr,passed=False,error=result.get('error'),phone_operations=0)),flush=True)
raise SystemExit(0 if result['passed']else 1)
