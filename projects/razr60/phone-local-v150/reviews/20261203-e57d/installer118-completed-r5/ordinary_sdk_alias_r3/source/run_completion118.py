"""UNBOUND one-shot complete HOST replay of official118 Clear/ACK and cleanup.

The only child processes are the fixed actual118 business/ACK JVM entries over
the already captured bytes. No phone command, input, lock or network is exposed.
Later ordinary entries consume the successful immutable execution stage.
"""
from pathlib import Path
import hashlib,json,os,re,stat,sys,traceback,types,subprocess
CONTRACT_REF=None
BOUND_CONFIG=None
ACTUAL_RESULT_REF=None
R=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
OUT=R/'ctrip115-official118-completion-verification-mobilemodels-r2'
REPLAY_PARENT=R/'ctrip115-official118-completion-host-replays-mobilemodels-r1'
TASK='885e9c2567ca4301b5388213bfdad5b8';GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'

def need(value,message):
 if not value:raise ValueError(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def decode(raw):
 def unique(rows):
  out={}
  for key,value in rows:need(key not in out,'duplicate JSON key');out[key]=value
  return out
 return json.loads(raw,object_pairs_hook=unique,parse_constant=lambda _:(_ for _ in ()).throw(ValueError('nonfinite JSON')))
def regular(path):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and (R in p.parents or T in p.parents),'canonical complete HOST original')
 a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=512*1024*1024,'bounded one-link regular HOST file')
 raw=p.read_bytes();z=p.lstat()
 need(all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
  'HOST original changed during full read');return raw
def ref(path):
 raw=regular(path);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
def read(row):
 need(type(row) is dict and set(row)=={'path','bytes','sha256'} and type(row['bytes']) is int
  and type(row['path']) is str and re.fullmatch('[0-9a-f]{64}',str(row['sha256'])),'UNBOUND complete immutable reference')
 raw=regular(row['path']);need((len(raw),sha(raw))==(row['bytes'],row['sha256']),'complete fixed original differs');return raw
def tree(root):
 root=Path(root);need(root.is_dir() and root.resolve()==root and R in root.parents,'canonical bounded original tree')
 out={}
 for p in sorted(root.rglob('*')):
  a=p.lstat();need(p.resolve()==p and not p.is_symlink(),'no aliased capture tree member')
  if stat.S_ISDIR(a.st_mode):continue
  out[str(p.relative_to(root))]=ref(p)
 need(1<=len(out)<=512,'complete bounded capture tree');return out
def classify(ready,argv,config,actual_ref):
 """Exact captured operands; no freshly invented phone or recovery proof."""
 need(type(argv) is list and all(type(x) is str for x in argv),'explicit fixed JVM argv')
 roles=[key for key in ('business','ack') if argv[:len(ready[key+'_argv_prefix'])]==ready[key+'_argv_prefix']]
 need(len(roles)==1,'only complete actual118 business or ACK JVM')
 role=roles[0];args=argv[len(ready[role+'_argv_prefix']):]
 need(len(args)==3 if role=='ack' else len(args) in (2,3),'complete production archive arguments')
 location=Path(args[0]);gate=location.parent if role=='business' else location.parent
 need(gate.name in ('recovery-gate-001','recovery-gate-002') and gate.parent.parent==REPLAY_PARENT
  and re.fullmatch('[0-9a-f]{32}',gate.parent.name),'only the two complete data-replayed original gates')
 need(config['host_replay_parent']==str(REPLAY_PARENT),'fixed pure completion output parent')
 old=Path(actual_ref['path']).parent/gate.name;inputs=[]
 if role=='business':
  label='actual-retained-originals' if len(args)==2 else 'actual-business-clear'
  names=('retained-manifest.json','retained-originals.bin') if len(args)==2 else (
   'business-manifest.json','business-originals.bin','business-receipt.json')
  need(args==[str(gate/name) for name in names],'one exact complete business archive')
  for name in names:
   need(regular(gate/name)==regular(old/name),'complete original business operand differs: '+name)
   inputs.append(ref(gate/name))
 else:
  label='actual-ack';need(args[0]==str(gate/'ack') and args[1]=='10481','one exact complete ACK owner and captured directory')
  tx=decode(regular(old/'control.json'))['recovery_transaction_id']
  need(re.fullmatch('[0-9a-f]{32}',str(tx)) and args[2]==tx,'actual original ACK transaction')
  a=tree(gate/'ack');b=tree(old/'ack');need(set(a)==set(b),'complete original ACK capture membership')
  for name in a:
   need(read(a[name])==read(b[name]),'complete original ACK capture body differs: '+name);inputs.append(a[name])
 return dict(kind=label,gate=gate.name,argv=argv,inputs=inputs,record_path=str(gate/(label+'.json')))

def main():
 need(type(BOUND_CONFIG) is dict and BOUND_CONFIG.get('ready') is True and BOUND_CONFIG.get('phase')=='ACKNOWLEDGED',
  'UNBOUND: exact actual official118 ACK and completed owned cleanup required')
 raw=read(CONTRACT_REF);read(ACTUAL_RESULT_REF);cfg=decode(read(BOUND_CONFIG['ui_binding']))
 ready=decode(read(cfg['verifier_ready']))
 need(ready['schema']=='hepta.actual118.complete-sdk-jvm-verifiers-ai.v1' and ready['passed'] is True,
  'complete actual118 SDK entry source; full provenance is rechecked by the consumer')
 OUT.mkdir(mode=0o700,exist_ok=False);denied=[];processes=[]
 original_popen=subprocess.Popen;creating=False;pending_spawn=None
 def audit(event,args):
  nonlocal pending_spawn
  if event=='subprocess.Popen':
   need(creating and pending_spawn is None,'only the one source-wrapped Popen constructor')
   try:
    row=classify(ready,list(args[1]),BOUND_CONFIG,ACTUAL_RESULT_REF)
    need(args[0]==row['argv'][0] and args[2] is None,'fixed JVM executable and inherited working directory')
    need(type(args[3]) is dict and not any(k in args[3] for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH')),
     'fixed JVM without external Java injection options')
   except BaseException:
    denied.append(event);raise
   processes.append(row);pending_spawn=(args[0],list(args[1]),args[3])
  elif event in ('os.posix_spawn','os.posix_spawnp'):
   need(creating and pending_spawn is not None,'spawn only within an admitted Popen construction')
   need(args[0]==pending_spawn[0] and list(args[1])==pending_spawn[1] and args[2]==pending_spawn[2],
    'identical admitted JVM executable/argv/environment')
   pending_spawn=None
  elif event in ('os.posix_spawn','os.posix_spawnp','socket.connect','socket.bind','fcntl.flock','os.system','os.fork','os.exec'):
   denied.append(event);raise ValueError('no Phone, device/network/lock or alternate execution effect')
 sys.addaudithook(audit)
 def popen(*args,**kwargs):
  nonlocal creating,pending_spawn
  need(not creating,'serial complete JVM construction')
  creating=True;pending_spawn=None
  try:return original_popen(*args,**kwargs)
  finally:creating=False;pending_spawn=None
 subprocess.Popen=popen
 result=dict(schema='hepta.host118-official-completion-test.v1',passed=False,phone_operations=0,
  source=ref(Path(__file__).resolve()),contract=CONTRACT_REF,actual_result=ACTUAL_RESULT_REF,config=BOUND_CONFIG,
  verifier_ready=cfg['verifier_ready'])
 try:
  m=types.ModuleType('official118_complete_original_cleanup');m.__file__=CONTRACT_REF['path'];sys.modules[m.__name__]=m
  exec(compile(raw,m.__file__,'exec'),m.__dict__);m.BOUND_CONFIG=BOUND_CONFIG
  proof=m.verify_result(ACTUAL_RESULT_REF)
  m.fields(proof,dict(schema='hepta.host-ctrip115-official118-completion.v1',verified=True,phase='ACKNOWLEDGED',
   task_id=TASK,generation=GEN,app_persisted_commit=True,journal_retired=True,control_session_acknowledged=True,
   new_outer_two_wave_absence_verified=True,independent_lease_absence_verified=True,
   all_original_commands_consumed=True,phone_operations=0,new_capture=False,grants_start_or_input_authority=False,
   business_started=False,business_qualified=False),'complete actual official118 Clear/ACK and owned cleanup')
  need(not denied,'forbidden effect attempted')
  expected={(gate,kind) for gate in ('recovery-gate-001','recovery-gate-002')
   for kind in ('actual-retained-originals','actual-business-clear','actual-ack')}
  need(len(processes)==6 and {(r['gate'],r['kind']) for r in processes}==expected,
   'both complete original gates each replay retained Request, durable Clear and transactional ACK once')
  for row in processes:
   record=ref(Path(row['record_path']));value=decode(read(record))
   need(value['argv']==row['argv'] and value['exit_code']==0 and value['phone_operations']==0,
    'the complete recorded successful JVM matches its observed invocation')
   need(read(value['stderr'])==b'' and read(value['stdout']),'complete successful actual JVM streams')
   row['record']=record
  result.update(proof=m.put(OUT/'PROOF.json',proof),passed=True,original_command_count=proof['command_count'],
   production_java_invocations=len(processes),all_original_commands_consumed=True,new_phone_capture=False,
   production_sources_modified=False,current_phone_admission_granted=False,business_started=False,
   original_clear_not_repeated=True,original_ack_not_repeated=True)
 except BaseException as error:result.update(error=repr(error),traceback=traceback.format_exc())
 finally:subprocess.Popen=original_popen
 result.update(denied_effect_attempts=denied,processes=processes)
 body=(json.dumps(result,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode();p=OUT/'RESULT.json'
 with p.open('xb') as stream:stream.write(body);stream.flush();os.fsync(stream.fileno())
 report=ref(p);print(json.dumps(dict(passed=result['passed'],result=report),sort_keys=True))
 return 0 if result['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
