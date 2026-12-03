"""Pin the actual119 artifacts and compile the metadata-only Notes consumers.

The original43/88 synthetic data cases are retained. No actual task archive,
phone command surface, authority object, Android port or production overlay is
constructed. Six complete original096 Python validators retain every byte.
"""
from pathlib import Path
import ast,hashlib,json,os,runpy,stat,subprocess,sys,time,types
R=Path('/home/qq/hepta-notes-readonly-consumers119-e57dd0181fd1-20261203-r1')
T=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
B=Path('/home/qq/hepta-razr-root1876-20261129');J=B/'toolchains/jdk-17.0.21+9';JSON=B/'toolchains/json-20240303.jar'
SDK=T/'actual119-complete-sdk-classes/actual119-sdk-classes.jar';APK=T/'diagnostic119-r1/hepta-local-0.119.0-diagnostic.apk'
OLD=Path('/home/qq/hepta-managed-notes-launch-replay-e57dd0181fd1-20261203-r5')
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def read(p,expected=None):
    st=p.lstat();need(p.is_absolute()and p.resolve(strict=True)==p and stat.S_ISREG(st.st_mode)and st.st_nlink==1,'canonical single-link regular original')
    raw=p.read_bytes();end=p.lstat();stamp=lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns,s.st_nlink)
    need(stamp(st)==stamp(end)and len(raw)==st.st_size,'complete immutable read')
    if expected is not None:need(pin(raw)==expected,'exact complete artifact '+str(p))
    return raw
def ref(p):return dict(path=str(p),**pin(read(p)))
def save(p,value):
    raw=value if isinstance(value,bytes)else(json.dumps(value,sort_keys=True,indent=2)+'\n').encode()
    with p.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    return ref(p)
os.umask(0o077);sys.dont_write_bytecode=True;need(os.getuid()==1000 and not(R/'BUILD-RESULT.json').exists(),'ordinary HOST and new build result')
source=json.loads(read(R/'SOURCE-MANIFEST.json'));before=[ref(R/x['path'])for x in source['files']]
need(all({k:got[k]for k in ('bytes','sha256')}=={k:row[k]for k in ('bytes','sha256')}for got,row in zip(before,source['files'])),'exact full consumer sources')
derivation=json.loads(read(R/'SOURCE-DERIVATION.json'))
for change in derivation['changes']:
    raw=read(R/change['path'],change['candidate']);old=read(R/'reference118'/change['path'],change['original']);inverse=raw.decode()
    for edit in reversed(change['edits']):
        need(inverse.count(edit['after'])==edit['count'],'unique complete metadata inverse')
        inverse=inverse.replace(edit['after'],edit['before'],edit['count'])
    need(inverse.encode()==old,'every original118 helper/test/runner byte restored')
for name in ('ManagedNotesLaunchReplay.java','ManagedNotesLaunchReplayHostTest.java'):
    need(read(OLD/'source'/name)==read(R/'reference118'/name),'whole original43/88 source matches actual118 executed fixture')
read(OLD/'RESULT.json',dict(bytes=10577,sha256='59e58860370275b0b4a2693e1867544b4e14c859adf5ff44709dd08eb40994e6'))
need(read(Path('/home/qq/hepta-three-app-readonly118-e57dd0181fd1-20261203-r1/NotesReceiptReplay.py'))==read(R/'reference118/NotesReceiptReplay.py'),'unchanged actual118 Python consumer origin')
read(SDK,dict(bytes=3647645,sha256='432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73'))
read(APK,dict(bytes=45481774,sha256='8923784fc2b5d54a418673babfe83b428629b92270a57c8c8e400089a529525b'))
read(JSON,dict(bytes=78332,sha256='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'))
consumer=types.ModuleType('notes119_complete_data_consumer');consumer.__file__=str(R/'NotesReceiptReplay.py');exec(compile(read(R/'NotesReceiptReplay.py'),consumer.__file__,'exec'),consumer.__dict__)
need(consumer.APK119==ref(APK)['sha256']and consumer.SDK119==ref(SDK)['sha256'],'explicit actual119 APK/SDK binding')
original096=consumer.pin(consumer.ORIGINAL,consumer.ORIGINAL_SHA);original=types.ModuleType('unchanged096_metadata_join');original.__file__=str(consumer.ORIGINAL);exec(compile(original096,original.__file__,'exec'),original.__dict__)
need(len(original.MODULES)==6,'complete original six-validator set')
validator_refs=[]
for name,digest in original.MODULES.items():
    p=consumer.AUTHOR/'validators'/name;raw=consumer.pin(p,digest);validator_refs.append(ref(p))
payload=dict(schema='hepta.actual119.managed-notes-replay-host-input.v1',files={})
for name in ('ManagedNotesLaunchReplay.java','ManagedNotesLaunchReplayHostTest.java'):
    raw=read(R/name);payload['files'][name]=dict(text=raw.decode(),pin=pin(raw))
env=dict(os.environ,PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
for key in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(key,None)
argv=['/usr/bin/python3','-I','-B',str(R/'run_host119.py')]
started=time.monotonic();process=subprocess.run(argv,input=json.dumps(payload).encode(),env=env,capture_output=True,timeout=300)
stdout=save(R/'build.stdout',process.stdout);stderr=save(R/'build.stderr',process.stderr)
result=dict(schema='hepta.actual119.notes-consumer-host-build.v1',passed=False,phone_operations=0,actual_phone_archive_replayed=False,business_qualified=False,model_inference=False,source_manifest=ref(R/'SOURCE-MANIFEST.json'),source_derivation=ref(R/'SOURCE-DERIVATION.json'),sdk=ref(SDK),apk=ref(APK),original118_test_result=ref(OLD/'RESULT.json'),six_unchanged_original096_validators=validator_refs,stages=[dict(name='actual119-compile-and-original43',argv=argv,exit_code=process.returncode,elapsed_seconds=time.monotonic()-started,stdout=stdout,stderr=stderr)],production_overlay_classes=[],android_ports=[])
try:
    need(process.returncode==0,'actual119 Java compilation/original43 cases')
    child=json.loads(read(R/'build-r1/RESULT.json'));cases=child['cases']
    need(child['all_pass']is True and cases['all_pass']is True and cases['cases']==43 and cases['assertions']==88 and len(cases['results'])==43 and all(x['passed']is True for x in cases['results'])and cases['actual_sdk119_classes']is True,'all original43 cases/88 assertions executed with actual119 SDK')
    need(child['sdk']==ref(SDK)and child['android_ports']==[]and child['production_overlay_classes']==[],'actual whole SDK only, no production overlays/Android ports')
    need([ref(R/x['path'])for x in source['files']]==before,'all full sources unchanged')
    for row in validator_refs:need(ref(Path(row['path']))==row,'all original six-validator source bytes unchanged')
    classes=[ref(p)for p in sorted((R/'build-r1/classes').rglob('*.class'))]
    need(len(classes)==4 and all('/org/trillionnium/hepta/local/ManagedNotesLaunchReplay'in r['path']for r in classes),'only two helper/test Java classes and their two fixture inner classes')
    argv_templates=dict(managed_launch=[str(J/'bin/java'),'-Xmx256m','-cp',str(R/'build-r1/classes')+os.pathsep+str(SDK)+os.pathsep+str(JSON),'org.trillionnium.hepta.local.ManagedNotesLaunchReplay','COMPLETE_ACTUAL_COLLECTION_ROOT_REQUIRED',str(SDK),'NEW_INDEPENDENT_OUTPUT_JSON_REQUIRED'],complete_notes=['/usr/bin/python3','-I','-B',str(R/'NotesReceiptReplay.py'),'--collection','COMPLETE_ACTUAL_COLLECTION_ROOT_REQUIRED','--manifest-sha256','ACTUAL_COLLECTION_SHA256_REQUIRED','--session-state','ACTUAL_ORIGINAL_SESSION_STATE_REQUIRED','--state-sha256','ACTUAL_SESSION_STATE_SHA256_REQUIRED','--managed-proof','ACTUAL_MANAGED_LAUNCH_PROOF_REQUIRED','--managed-proof-sha256','ACTUAL_MANAGED_LAUNCH_PROOF_SHA256_REQUIRED','--output','NEW_INDEPENDENT_HOST_OUTPUT_REQUIRED'])
    result.update(passed=True,cases=43,assertions=88,actual119_test_result=ref(R/'build-r1/RESULT.json'),compiled_helper_classes=classes,run_argv=save(R/'RUN-ARGV.json',dict(schema='hepta.actual119.notes-consumer-run-argv.v1',argv=argv_templates,runtime_inputs_bound=False,phone_operations=0)),source_unchanged=True,six_original_validator_bytes_unchanged=True)
except Exception as error:result['error']=type(error).__name__+': '+str(error)
rr=save(R/'BUILD-RESULT.json',result);print(json.dumps(dict(result=rr,passed=result['passed'],cases=result.get('cases'),assertions=result.get('assertions'),phone_operations=0)),flush=True)
raise SystemExit(0 if result['passed']else 1)
