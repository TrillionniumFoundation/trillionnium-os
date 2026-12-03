"""UNBOUND complete HOST replay of the one blocked115-to118 installation.

Only the reviewed complete116, complete117 and complete118 Java entries may run.
Each actual HOST subprocess, all its input bytes, and its complete output are
recorded. The prior Phone commands are consumed as data; no Phone, network,
operation lock, installation, cleanup, App Clear or ACK can be performed here.
"""
from pathlib import Path
import copy,hashlib,json,os,re,stat,subprocess,sys,time,traceback,types
R=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
TASK='885e9c2567ca4301b5388213bfdad5b8'
GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'
VERIFIER_REF=None
ACTUAL_RESULT_REF=None
OUTPUT_DIRECTORY=None
IDENTITY=('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')
ENV_NAMES=('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH')

def need(value,message):
 if not value:raise ValueError(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def decode(raw):
 def unique(rows):
  value={}
  for k,v in rows:need(k not in value,'duplicate JSON key');value[k]=v
  return value
 return json.loads(raw,object_pairs_hook=unique,parse_constant=lambda _:(_ for _ in ()).throw(ValueError('nonfinite JSON')))
def same(a,b,message):
 need(type(a) is type(b),message+': type')
 if type(a) is dict:
  need(set(a)==set(b),message+': keys')
  for key in a:same(a[key],b[key],message+'.'+key)
 elif type(a) in (list,tuple):
  need(len(a)==len(b),message+': length')
  for i,(x,y) in enumerate(zip(a,b)):same(x,y,message+'['+str(i)+']')
 else:need(a==b,message)
def fields(value,wanted,message):
 need(type(value) is dict,message+': object')
 for key,item in wanted.items():need(key in value,message+': '+key);same(value[key],item,message+'.'+key)
def regular(path,limit=512*1024*1024):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and (R in p.parents or T in p.parents),'canonical repository file')
 a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=limit,'bounded single-link complete file')
 raw=p.read_bytes();z=p.lstat()
 same(tuple(getattr(a,k) for k in IDENTITY),tuple(getattr(z,k) for k in IDENTITY),'file changed during complete read')
 same(len(raw),z.st_size,'complete file size');return raw,dict(zip(IDENTITY,(getattr(z,k) for k in IDENTITY)))
def read(row,limit=512*1024*1024):
 need(type(row) is dict and set(row)=={'path','bytes','sha256'} and type(row['bytes']) is int
  and 0<=row['bytes']<=limit and type(row['sha256']) is str and re.fullmatch('[0-9a-f]{64}',row['sha256']),
  'UNBOUND or malformed complete source/result reference')
 raw,_=regular(row['path'],limit);same((len(raw),sha(raw)),(row['bytes'],row['sha256']),'fixed reference changed');return raw
def ref(path):
 raw,_=regular(path);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
def obj(row):return decode(read(row))
def put(path,value):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and R in p.parents and p.parent.is_dir(),'new canonical host output')
 raw=value if type(value) is bytes else encoded(value)
 fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb') as f:f.write(raw);f.flush();os.fsync(f.fileno())
 return ref(p)
def source(row,name):
 raw=read(row,4*1024*1024);m=types.ModuleType(name);m.__file__=row['path'];sys.modules[name]=m
 exec(compile(raw,m.__file__,'exec'),m.__dict__);return m

def replay_policy(wrapper,contract):
 """Five exact JVM roles: original116, completed117 and actual118 Request."""
 config=wrapper.BOUND_CONFIG;initial=contract.bound_carrier(config).inputs()
 prior=initial['wrapper'];old_config=prior.BOUND_CONFIG;recovery=old_config['recovery_binding']
 runtime=source(recovery['runtime_source'],'installation118_original_runtime116')
 historical=runtime.validate_candidate(recovery['runtime_config'])
 previous=prior.contract().current_host_ready(old_config);current=contract.current_host_ready(config)
 for value,version in ((historical,116),(previous,117),(current,118)):
  fields(value,dict(schema='hepta.actual'+str(version)+'.complete-sdk-jvm-verifiers-ai.v1',passed=True,
   candidate_code_version=version,phone_operations=0),'complete actual SDK provenance')
 cleanup=obj(recovery['cleanup_result']);preflight=obj(cleanup['actual_preflight']);absence=obj(recovery['absence_result'])
 tail=obj(initial['origin_binding']['completion_result']);installation=obj(ACTUAL_RESULT_REF)
 same(installation['carrier'],config['carrier'],'one exact118 installer carrier')
 same(installation['source'],wrapper.BOUND_PRODUCER_REF,'one actual118 producer')
 previous_ref=obj(tail['current_request']['process'])['host_ready']
 current_ref=obj(installation['current_request']['process'])['host_ready']
 same(obj(previous_ref),previous,'exact original117 full SDK object')
 same(obj(current_ref),current,'exact current118 full SDK object')
 pairs={
  'maintenance116-preflight':(preflight['manifest'],preflight['archive']),
  'maintenance116-cleanup':(cleanup['manifest.json'],cleanup['originals.bin']),
  'maintenance116-absence':(absence['manifest'],absence['archive']),
  'current117-request':(tail['current_request']['manifest'],tail['current_request']['archive']),
  'current118-request':(installation['current_request']['manifest'],installation['current_request']['archive'])}
 for pair in pairs.values():
  for row in pair:read(row,32*1024*1024)
 raw=absence['raw_main_stdout'];read(raw,65536)
 boot=decode(read(absence['boot_after']['command']['stdout'],65536))
 need(type(boot['finished_elapsed_ms']) is int and boot['finished_elapsed_ms']>0 and boot['boot_count']==84,
  'actual original Main clock only')
 prefixes={
  'maintenance116-business':historical['business_argv_prefix'],
  'maintenance116-wire':historical['wire_argv_prefix'],
  'maintenance116-raw':historical['raw_argv_prefix'],
  'current117-business':previous['business_argv_prefix'],
  'current118-business':current['business_argv_prefix']}
 for name,prefix in prefixes.items():
  need(type(prefix) is list and all(type(v)is str for v in prefix) and len(prefix)>=4
   and prefix[0].endswith('/bin/java') and prefix[-1].startswith('org.trillionnium.hepta.background.Recovery'),
   'one complete actual SDK/entry prefix '+name)
 parents=dict(historical_output_parent=recovery['runtime_config']['host_validation_root'],
  previous_output_parent=old_config['host_replay_parent'],current_output_parent=config['host_replay_parent'])
 for value in parents.values():
  parent=Path(value);need(parent.is_absolute() and parent.resolve()==parent and R in parent.parents,'canonical HOST-only replay parent')
 return dict(schema='hepta.install118.closed-host-jvm-policy.v1',config=copy.deepcopy(config),
  original117_config=copy.deepcopy(old_config),origin117_binding=initial['origin_binding'],
  historical_host_ready=recovery['runtime_config']['host_verifier']['build_result'],
  previous_host_ready=previous_ref,current_host_ready=current_ref,prefixes=copy.deepcopy(prefixes),
  pairs=copy.deepcopy(pairs),raw_proof=raw,raw_clock=[str(boot['finished_elapsed_ms']),str(boot['boot_count'])],
  **parents,allowed_entries=list(prefixes),historical_absence_only=True,current_phone_admission_granted=False)

def input_match(row,path):
 actual=ref(Path(path));read(row)
 same((actual['bytes'],actual['sha256']),(row['bytes'],row['sha256']),'complete Java operand equals original archived bytes')
 return actual

def classify(policy,argv):
 need(type(argv) is list and all(type(x) is str for x in argv),'literal complete host argv')
 matches=[(name,prefix) for name,prefix in policy['prefixes'].items() if argv[:len(prefix)]==prefix]
 need(len(matches)==1,'only one fixed complete SDK/entry prefix may run')
 name,prefix=matches[0];args=argv[len(prefix):];pair=None
 if name=='maintenance116-business':
  need(len(args)==2,'maintenance Request replay has exactly two original-file operands')
  parent=Path(args[0]).parent;same(Path(args[1]).parent,parent,'one private-free host replay directory')
  same([Path(x).name for x in args],['manifest.json','originals.bin'],'fixed full Request member names')
  same(parent.parent,Path(policy['historical_output_parent']),'exact historical HOST output parent')
  match=re.fullmatch(r'java-(reviewed-preflight-archive|absence-cleanup-archive)-[0-9]{1,30}',parent.name)
  need(match is not None,'only the two original full Request replay purposes')
  purpose='maintenance116-preflight' if match[1]=='reviewed-preflight-archive' else 'maintenance116-cleanup'
  pair=policy['pairs'][purpose]
 elif name in ('maintenance116-wire','maintenance116-raw'):
  need(len(args)==(2 if name.endswith('-wire') else 5),'complete fixed historical proof arguments')
  pair=policy['pairs']['maintenance116-absence']
  same(args[:2],[row['path'] for row in pair],'exact actual full absence source files')
  if name.endswith('-raw'):
   same(args[2],policy['raw_proof']['path'],'exact actual root Main output')
   same(args[3:],policy['raw_clock'],'exact archived validation boot and time')
 else:
  need(len(args)==2,'current118 full Request has exactly two original-file operands')
  parent=Path(args[0]).parent;same(Path(args[1]).parent,parent,'one current Request output directory')
  same([Path(x).name for x in args],['manifest.json','originals.bin'],'fixed complete current Request files')
  output_key='previous_output_parent' if name=='current117-business' else 'current_output_parent'
  relative=parent.relative_to(Path(policy[output_key]))
  need(re.fullmatch(r'verify-[0-9a-f]{32}/installation/current-request',str(relative)) is not None,
   'only this complete installer historical replay output')
  pair=policy['pairs']['current117-request' if name=='current117-business' else 'current118-request']
 inputs=[input_match(row,path) for row,path in zip(pair,args[:2])]
 if name=='maintenance116-raw':inputs.append(input_match(policy['raw_proof'],args[2]))
 return name,inputs

def main():
 need(not sys.argv[1:],'no caller-selected inputs')
 need(type(VERIFIER_REF) is dict and type(ACTUAL_RESULT_REF) is dict and type(OUTPUT_DIRECTORY) is str,
  'UNBOUND: exact actual118 installation and frozen full consumer required')
 out=Path(OUTPUT_DIRECTORY)
 need(out==R/'ctrip115-install118-host-verification-mobilemodels-r1' and out.resolve()==out and not out.exists(),
  'one new fixed complete installation verification output')
 producer=ref(Path(__file__).resolve());read(VERIFIER_REF,4*1024*1024);read(ACTUAL_RESULT_REF,16*1024*1024)
 denied=[];jobs=[];active=None;policy=None;phone_type=None;original_init=None;lock_path=None
 original_run=subprocess.run;original_popen=subprocess.Popen
 inherited_env=dict(os.environ)
 for name in ENV_NAMES:inherited_env.pop(name,None)
 minimum_env={'PATH':'/usr/bin:/bin','LANG':'C.UTF-8'}
 def deny(event):
  denied.append(event);raise ValueError('HOST installation replay forbids '+event)
 def audit(event,args):
  if event=='subprocess.Popen':
   if active is None:deny('unwrapped subprocess.Popen')
   same(args[0],active['argv'][0],'actual process executable')
   same(list(args[1]),active['argv'],'actual process full argv')
   same(args[2],None,'no current-directory substitution');same(args[3],active['env'],'actual clean process environment')
   need(active['popen_count']==0,'one process per reviewed run call');active['popen_count']+=1
   return
  if event in ('os.posix_spawn','os.posix_spawnp'):
   need(active is not None and active.get('constructing') is True and active['popen_count']==1
    and active.get('spawn_count',0)==0,'spawn only inside one already admitted Popen')
   same(args[0],active['argv'][0],'identical admitted spawn executable')
   same(list(args[1]),active['argv'],'identical admitted spawn argv')
   same(args[2],active['env'],'identical admitted spawn environment')
   active['spawn_count']=1;return
  if event=='os.kill':
   if active is None or args[0]!=active.get('pid') or args[1]!=9:deny('signal outside the owned HOST JVM timeout')
   active['timeout_signals'].append(dict(pid=args[0],signal=args[1]));return
  if event=='open' and lock_path is not None and args[0]==lock_path:deny('operation lock open')
  if event in ('os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect','socket.connect_ex',
               'fcntl.flock','os.system','os.fork','os.forkpty','os.exec','os.execve','os.killpg'):
   deny(event)
 sys.addaudithook(audit)
 out.mkdir(mode=0o700);(out/'host-processes').mkdir(mode=0o700)
 report=dict(schema='hepta.host118-installation-completion.v1',passed=False,source=producer,verifier=VERIFIER_REF,
  actual_result=ACTUAL_RESULT_REF,phone_operations=0,new_phone_capture=False,production_sources_modified=False,
  install_invocations_by_this_driver=0,current_phone_admission_granted=False,business_started=False,
  denied_effect_attempts=denied,host_processes=jobs)
 def run(argv,*positional,**kwargs):
  nonlocal active
  need(policy is not None and active is None and not positional,'only serial explicitly reviewed HOST JVM calls')
  need(set(kwargs) in ({'env','stdin','capture_output','timeout'},
     {'env','stdin','stdout','stderr','timeout','check'}),'closed original HOST subprocess API')
  same(kwargs['stdin'],subprocess.DEVNULL,'no stdin payload');same(kwargs['timeout'],60,'original HOST timeout')
  if 'capture_output' in kwargs:same(kwargs['capture_output'],True,'capture complete original streams')
  else:
   same(kwargs['stdout'],subprocess.PIPE,'complete stdout capture');same(kwargs['stderr'],subprocess.PIPE,'complete stderr capture')
   same(kwargs['check'],False,'original exit handling')
  need(kwargs['env']==inherited_env or kwargs['env']==minimum_env,'only the two original sanitized JVM environments')
  name,inputs=classify(policy,argv);number=len(jobs)+1;stem=out/'host-processes'/('%04d'%number)
  began=time.monotonic_ns();row=dict(schema='hepta.install118.observed-host-jvm.v1',number=number,kind=name,
   argv=copy.deepcopy(argv),inputs=inputs,timeout_seconds=60,stdin='DEVNULL',environment_keys=sorted(kwargs['env']),
   environment_sha256=sha(encoded(kwargs['env'])),started_monotonic_ns=began,completed=False,exit_code=None,
   timed_out=False,phone_operations=0)
  active=dict(argv=argv,env=kwargs['env'],popen_count=0,pid=None,timeout_signals=[],constructing=False,spawn_count=0);stdout=stderr=b''
  try:
   p=original_run(argv,**kwargs);stdout,stderr=p.stdout,p.stderr
   need(type(stdout) is bytes and type(stderr) is bytes,'complete byte streams required')
   row.update(completed=True,exit_code=p.returncode);return p
  except subprocess.TimeoutExpired as error:
   stdout=error.stdout or b'';stderr=error.stderr or b'';row['timed_out']=True;raise
  finally:
   row.update(popen_count=active['popen_count'],host_pid=active['pid'],owned_host_timeout_signals=active['timeout_signals']);active=None
   row.update(finished_monotonic_ns=time.monotonic_ns(),stdout=put(str(stem)+'.stdout',stdout),stderr=put(str(stem)+'.stderr',stderr))
   for old,current in zip(inputs,classify(policy,argv)[1]):same(old,current,'all HOST JVM input bytes remain unchanged')
   jobs.append(put(str(stem)+'.json',row))
 def popen(*args,**kwargs):
  need(active is not None and active['pid'] is None,'only the one reviewed JVM run may construct a process')
  active['constructing']=True
  try:
   process=original_popen(*args,**kwargs);active['pid']=process.pid;return process
  finally:active['constructing']=False
 try:
  wrapper=source(VERIFIER_REF,'complete118_installation_pure_consumer');contract=wrapper.contract()
  need(callable(getattr(contract,'current_host_ready',None)) and callable(getattr(contract,'actor_context',None)),
   'final complete118 artifact and original115 cached-actor APIs required')
  # Both exact old maintenance contexts are initialized before any UI version
  # change. No Phone is constructed and no operation lock is acquired.
  c,o=contract.actor_context(wrapper.BOUND_CONFIG);phone_type=o.Phone;original_init=phone_type.__init__;lock_path=str(o.LOCK)
  def no_phone(*args,**kwargs):deny('Phone construction')
  phone_type.__init__=no_phone
  policy=replay_policy(wrapper,contract);report['host_process_policy']=put(out/'HOST-PROCESS-POLICY.json',policy)
  subprocess.run=run;subprocess.Popen=popen
  proof=wrapper.verify_result(ACTUAL_RESULT_REF)
  fields(proof,dict(schema='hepta.host-ctrip115-installed118.v1',verified=True,task_id=TASK,generation=GEN,
   result=ACTUAL_RESULT_REF,producer=wrapper.BOUND_PRODUCER_REF,config=wrapper.BOUND_CONFIG,phone_operations=0,
   all_actual_processes_consumed=5,new_phone_capture=False,current_phone_admission_granted=False,
   app_persisted_commit=False,journal_retired=False,control_session_acknowledged=False,
   business_started=False,business_qualified=False),'complete actual118 installation proof')
  need(type(proof['all_actual_shell_commands_consumed']) is int and proof['all_actual_shell_commands_consumed']>0,
   'complete original shell journal consumed')
  need(jobs and denied==[],'all and only fixed HOST archive entries ran')
  again_c,again_o=contract.actor_context(wrapper.BOUND_CONFIG)
  need(again_c is c and again_o is o and len(c._ACTORS)==1,'one complete original115 actor across all historical contexts')
  counts={name:0 for name in policy['allowed_entries']}
  for row in jobs:
   record=obj(row);fields(record,dict(completed=True,exit_code=0,timed_out=False,popen_count=1,phone_operations=0,owned_host_timeout_signals=[]),
    'complete successful permitted HOST JVM')
   same(read(record['stderr']),b'','successful HOST JVM stderr');need(read(record['stdout']),'complete HOST JVM stdout')
   counts[record['kind']]+=1
  need(all(v>0 for v in counts.values()),'all original116 business/wire/raw, original117 Request and actual118 Request contracts were replayed')
  report.update(passed=True,proof=put(out/'PROOF.json',proof),host_process_count=len(jobs),host_process_counts=counts,
   original_shell_command_count=proof['all_actual_shell_commands_consumed'],original_process_count=5,
   current_controller=proof['current_controller'],historical_context_single_actor=True)
 except BaseException as error:report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
 finally:
  subprocess.run=original_run;subprocess.Popen=original_popen
  if phone_type is not None and original_init is not None:phone_type.__init__=original_init
 result=put(out/'RESULT.json',report)
 print(json.dumps(dict(passed=report['passed'],result=result),ensure_ascii=False,sort_keys=True))
 return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
