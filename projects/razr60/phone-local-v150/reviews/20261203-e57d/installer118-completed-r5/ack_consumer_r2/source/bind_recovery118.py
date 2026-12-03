"""UNBOUND metadata-only official118 UI factory and one no-Phone lifecycle.

The caller binds one exact source/input reference. All install facts come from
the single already completed shared historical stage, never from defaults.
This factory creates host metadata only; Root creates/operates the Phone epoch.
"""
from pathlib import Path
import ast,copy,hashlib,json,os,stat,sys,time,traceback,types
R=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
INPUT_REF=None
OUT=R/'ctrip115-recovery118-ui-bound-mobilemodels-r1'
def need(value,message):
 if not value:raise ValueError(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def regular(path):
 p=Path(path);a=p.lstat();need(p.is_absolute() and p.resolve()==p and (R in p.parents or T in p.parents) and stat.S_ISREG(a.st_mode)
  and a.st_nlink==1 and 0<=a.st_size<=512*1024*1024,'canonical bounded regular file')
 raw=p.read_bytes();z=p.lstat();need(all(getattr(a,k)==getattr(z,k) for k in
  ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),'file changed while read');return raw
def ref(path):
 raw=regular(path);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
def read(row):
 need(type(row) is dict and set(row)=={'path','bytes','sha256'},'UNBOUND exact immutable file reference')
 raw=regular(row['path']);need((len(raw),sha(raw))==(row['bytes'],row['sha256']),'fixed source or input changed');return raw
def source(row,name):
 raw=read(row);m=types.ModuleType(name);m.__file__=row['path'];sys.modules[name]=m
 exec(compile(raw,m.__file__,'exec'),m.__dict__);return m
def put(path,value):
 raw=value if type(value) is bytes else encoded(value)
 fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb') as f:f.write(raw);f.flush();os.fsync(f.fileno())
 return ref(path)
def bind_entry(raw,values):
 text=raw.decode();tree=ast.parse(text);splices=[]
 for n in tree.body:
  if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id in values:
   key=n.targets[0].id;need(ast.literal_eval(n.value) is None,'unbound launcher metadata required')
   old=ast.get_source_segment(text,n);need(text.count(old)==1,'unique complete metadata segment')
   splices.append((old,key+'='+repr(values[key])))
 need(len(splices)==len(values),'complete exact metadata set')
 result=text
 for old,new in splices:result=result.replace(old,new,1)
 inverse=result
 for old,new in reversed(splices):need(inverse.count(new)==1,'unique inverse metadata');inverse=inverse.replace(new,old,1)
 need(inverse==text,'whole source inverse, not only AST equality');return result.encode(),splices
def main():
 need(not sys.argv[1:],'no caller-selected CLI inputs')
 read(INPUT_REF);value=json.loads(read(INPUT_REF))
 need(type(value) is dict and set(value)=={'schema','sources','installation_request','installation_stage','stage_loader'},
  'closed official118 UI metadata input')
 need(value['schema']=='hepta.885e9c.official118-ui-bind-input.v1','fixed118 UI factory input')
 need(type(value['sources']) is dict and set(value['sources'])=={'context','protocol','gate','ui'},'exact four reviewed UI sources')
 for row in [*value['sources'].values(),value['installation_request'],value['installation_stage'],value['stage_loader']]:read(row)
 need(OUT.resolve()==OUT and not OUT.exists() and OUT.parent.is_dir(),'new fixed host binding output only')
 denied=[];phone_constructors=[]
 def audit(event,args):
  if event in ('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect',
               'fcntl.flock','os.system','os.fork','os.exec','os.kill','os.killpg'):
   denied.append(event);raise ValueError('UI metadata factory forbids process/network/Phone/operation lock')
 sys.addaudithook(audit)
 cb=source(value['sources']['context'],'official118_metadata_context')
 stage=source(value['stage_loader'],'official118_metadata_installation_stage')
 helpers=types.SimpleNamespace(**{k:getattr(cb,k) for k in ('need','sha','encoded','decode','same','fields','regular','ref','read_ref','obj')})
 request=cb.obj(value['installation_request']);began=time.monotonic()
 install=stage.load(value['installation_stage'],request,helpers);stage_seconds=time.monotonic()-began
 host=cb.obj(request['host_ready'])
 cfg=copy.deepcopy(cb.CANDIDATE);cfg.update(ready=True,installer_checker=request['installation_verifier'],
  installed118=request['installation_result'],installation_stage=value['installation_stage'],
  installation_stage_loader=value['stage_loader'],installation_stage_request=request,
  current_controller=install['current_controller'],source_manifest=request['source_manifest'],
  signed_apk=request['signed_source_apk'],assembly_result=request['static_receipt'],sdk_result=request['sdk_result'],
  source_freeze=request['source_freeze'],verifier_ready=request['host_ready'],
  sources=dict(value['sources'],business_verifier=host['host_entry_sources']['RecoveryBusinessArchiveVerifier.java'],
   ack_verifier=host['host_entry_sources']['RecoveryAckArchiveVerifier.java']))
 cb.shape(cfg)
 OUT.mkdir(mode=0o700)
 report=dict(schema='hepta.885e9c.official118-ui-binding-result.v1',passed=False,input=INPUT_REF,
  source=ref(Path(__file__).resolve()),phone_operations=0,Phone_constructed=False,operation_locks=0,
  current_phone_admission_granted=False,business_started=False,denied_effect_attempts=denied)
 phone_type=None;original_init=None
 try:
  binding=put(OUT/'BOUND-CONFIG.json',cfg)
  body,splices=bind_entry(read(cfg['sources']['ui']),dict(CONTEXT_REF=cfg['sources']['context'],BINDING_REF=binding))
  entry=put(OUT/'recovery_ui118.py',body);cb.verify_entry(Path(entry['path']),cfg['sources']['ui'],binding,cfg['sources']['context'])
  began=time.monotonic();first=cb.load_binding(binding,Path(entry['path']),cfg['sources']['context']);load_seconds=time.monotonic()-began
  o=first['dep'].o;phone_type=o.Phone;original_init=phone_type.__init__
  def no_phone(*args,**kwargs):phone_constructors.append(True);raise ValueError('HOST UI factory never constructs a Phone')
  phone_type.__init__=no_phone
  began=time.monotonic();actor=cb.load_support(first);attach_seconds=time.monotonic()-began
  cb.need(actor is o and o.APK==cfg['signed_apk']['sha256'] and o.m.APK==o.APK
   and o.SOURCE_MANIFEST_SHA==cfg['source_manifest']['sha256'] and o.PHONE_READY is False,
   'one original actor now explicitly bound to118 recovery identity')
  began=time.monotonic();second=cb.load_binding(binding,Path(entry['path']),cfg['sources']['context']);reload_seconds=time.monotonic()-began
  cb.need(cb.load_support(second) is o and second['dep'].o is o and second['dep'].c is first['dep'].c,
   'same cached actor after118 metadata; no second115 initialization or attach')
  cb.need(len(first['dep'].c._ACTORS)==1 and denied==[] and phone_constructors==[],
   'single immutable actor and zero forbidden capabilities')
  cb.same(second['install'],install,'whole staged installation remains identical after execution metadata changes')
  cb.same(second['maintenance_evidence'],first['maintenance_evidence'],'historical116 inputs remain115 evidence')
  for row in value['sources'].values():read(row)
  report.update(passed=True,binding=binding,entry=entry,whole_entry_inverse=True,
   metadata_fields=['CONTEXT_REF','BINDING_REF'],splices=[dict(old=a,new=b) for a,b in splices],
   historical_stage_seconds=stage_seconds,first_context_seconds=load_seconds,load_support_seconds=attach_seconds,
   repeated_context_seconds=reload_seconds,same_actor_after_current118_metadata=True,actor_instances=1,
   ui_commands=['create','status','capture','scroll','reconcile','ack-begin','ack-confirm','release','verify-cleanup'],
   required_empty_ui_output=cfg['output_root'],ui_output_created=False,session_path=cfg['session_path'],
   exact_cli=['/usr/bin/python3','-I','-B',entry['path']],all_phone_commands_for_Root_only=True,
   ordinary_Start_and_Stop_exposed=False,original115_state_and_claims_unchanged=True)
 except BaseException as error:report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
 finally:
  if phone_type is not None and original_init is not None:phone_type.__init__=original_init
 result=put(OUT/'RESULT.json',report);print(json.dumps(dict(passed=report['passed'],result=result),sort_keys=True))
 return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
