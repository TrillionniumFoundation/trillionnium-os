"""UNBOUND pure replay of the official118 verify-cleanup read operation.

No Phone object, device lock, ADB process, UI input, or session persistence is
available. The original two complete recovery gates and ordinary owned-outer
cleanup verifier consume the recorded command journal, in original order.
"""
from pathlib import Path
import copy,hashlib,json,math,os,re,shlex,stat,sys,types,uuid

R=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
BOUND_CONFIG=None
CANDIDATE=dict(schema='hepta.885e9c.official118.completion-binding.v1',ready=False,
 ui_entry=None,ui_binding=None,outer_identity=None,phase=None,
 host_replay_parent=str(R/'ctrip115-official118-completion-host-replays-mobilemodels-r1'))
PROOF_SCHEMA='hepta.host-ctrip115-official118-completion.v1'
TASK='885e9c2567ca4301b5388213bfdad5b8';GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'
_USED=False

def need(v,m):
 if not v:raise ValueError(m)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def same(a,b,m):
 need(type(a) is type(b),m+': type')
 if type(a) is dict:
  need(set(a)==set(b),m+': keys')
  for k in a:same(a[k],b[k],m+'.'+k)
 elif type(a) in (list,tuple):
  need(len(a)==len(b),m+': length')
  for i,(x,y) in enumerate(zip(a,b)):same(x,y,m+'['+str(i)+']')
 else:need(a==b,m)
def fields(v,w,m):
 need(type(v) is dict,m+': object')
 for k,x in w.items():need(k in v,m+': missing '+k);same(v[k],x,m+'.'+k)
def decode(raw):
 def unique(rows):
  v={}
  for k,x in rows:need(k not in v,'duplicate JSON key');v[k]=x
  return v
 return json.loads(raw,object_pairs_hook=unique,parse_constant=lambda _:(_ for _ in ()).throw(ValueError('nonfinite JSON')))
def encoded(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def regular(path,limit=512*1024*1024):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and (R in p.parents or T in p.parents),'canonical repository original')
 a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=limit,'bounded single-link original')
 raw=p.read_bytes();z=p.lstat()
 need(all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),'original changed during full read')
 return raw
def ref(path):
 raw=regular(path);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
def read_ref(row):
 need(type(row) is dict and set(row)=={'path','bytes','sha256'} and type(row['path']) is str
  and type(row['bytes']) is int and 0<=row['bytes']<=512*1024*1024 and re.fullmatch('[0-9a-f]{64}',str(row['sha256'])),'closed full file reference')
 raw=regular(row['path']);same((len(raw),sha(raw)),(row['bytes'],row['sha256']),'complete referenced bytes');return raw
def obj(row):return decode(read_ref(row))
def put(path,value):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and R in p.parents and p.parent.is_dir(),'new repository replay file')
 raw=value if type(value) is bytes else encoded(value)
 fd=os.open(p,os.O_CREAT|os.O_EXCL|os.O_WRONLY|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb') as f:f.write(raw);f.flush();os.fsync(f.fileno())
 return ref(p)
def source(row,name):
 raw=read_ref(row);m=types.ModuleType(name);m.__file__=row['path'];sys.modules[name]=m
 exec(compile(raw,row['path'],'exec'),m.__dict__);return m
def shape(config):
 need(type(config) is dict and set(config)==set(CANDIDATE) and config['ready'] is True,'UNBOUND: actual completed ACK and original owned cleanup required')
 for key in ('schema','host_replay_parent'):same(config[key],CANDIDATE[key],'fixed completion '+key)
 need(config['phase'] in ('CLEARED','ACKNOWLEDGED'),'one exact completed phase')
 for key in ('ui_entry','ui_binding'):read_ref(config[key])
 wanted=config['outer_identity'];need(type(wanted) is dict and set(wanted)=={'generation','display_id','task_id','pid'},'closed original outer identity')
 need(re.fullmatch('[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}',str(wanted['generation'])),'actual outer UUID')
 for k in ('display_id','task_id','pid'):need(type(wanted[k]) is int and wanted[k]>1,'actual original outer '+k)
 return config
def dependencies(config):
    config=shape(config)
    ui=source(config['ui_entry'],'official118_completed_ui_entry')
    same(ui.BINDING_REF,config['ui_binding'],'same one completed official UI binding')
    ctx=ui.context();b=ctx.load_binding(ui.BINDING_REF,Path(ui.__file__),ui.CONTEXT_REF)
    same(b['producer'],config['ui_entry'],'exact original UI producer, no substituted caller')
    o=ctx.load_support(b);b['verifier']=ui.verifier
    need(o.PHONE_READY is False and o.APK==b['current_controller']['source_sha256'],
      'the official recovery actor has no business Start authority')
    return types.SimpleNamespace(config=config,ui=ui,ctx=ctx,b=b,o=o,g=b['guard'])

def file_map(root):
 root=Path(root);need(root.is_absolute() and root.resolve()==root and R in root.parents,'canonical original operation')
 files={}
 for p in sorted(root.rglob('*')):
  s=p.lstat();need(p.resolve()==p and not p.is_symlink(),'no aliased operation member')
  if stat.S_ISDIR(s.st_mode):continue
  need(stat.S_ISREG(s.st_mode) and s.st_nlink==1,'regular one-link operation member')
  files[str(p.relative_to(root))]=ref(p)
 need(1<=len(files)<=8192,'bounded complete original operation tree');return files
class Journal:
 def __init__(self,index,dep):
  self.index,self.dep,self.at,self.used,self.owner=index,dep,0,[],None
  self.rows=sorted(n for n in index if n.startswith('commands/') and n.endswith('.json'))
  same([int(n.split('/')[1].split('-')[0]) for n in self.rows],list(range(1,len(self.rows)+1)),'complete original command numbering')
  need(1<=len(self.rows)<=2048,'bounded complete original read journal')
  wanted={n[:-5]+suffix for n in self.rows for suffix in ('.json','.stdout','.stderr')}
  same(wanted,{n for n in index if n.startswith('commands/')},'all original command metadata and both streams')
 def command(self,cmd,label,timeout=20,allowed=(0,)):
  import policy_transport
  o=self.dep.o;need(self.owner is not None,'data-only read owner')
  need(type(cmd) is list and cmd and cmd[0] not in ('input','am','touch','mkdir','rm','kill'),'no recorded effect can execute in pure completion')
  if cmd!=['settings','get','global','boot_count']:o.Phone.allow(self.owner,cmd)
  need(self.at<len(self.rows),'full recorded journal exhausted')
  relative=self.rows[self.at];ordinal=self.at+1
  same(relative,'commands/%05d-%s.json'%(ordinal,re.sub('[^a-zA-Z0-9-]','-',label)[:70]),'exact original read order and label')
  row=obj(self.index[relative]);same(set(row),{'argv','exit_code','elapsed_seconds','automatic_retry','main_screen_inputs','cover_screen_inputs'},'closed command metadata')
  argv=o.ADB+['shell','-T',policy_transport.guard(o.SERIAL,o.PHONE_BOOT)+'exec '+shlex.join(cmd)]
  fields(row,dict(argv=argv,automatic_retry=False,main_screen_inputs=0,cover_screen_inputs=0),'recomputed original guarded argv')
  need(type(row['exit_code']) is int and row['exit_code'] in allowed,'actual original allowed return code')
  need(type(row['elapsed_seconds']) in (int,float) and math.isfinite(row['elapsed_seconds']) and 0<=row['elapsed_seconds']<=181,'bounded original elapsed time')
  stdout=self.index[relative[:-5]+'.stdout'];stderr=self.index[relative[:-5]+'.stderr']
  raw=read_ref(stdout);error=read_ref(stderr);need(len(raw)<=20*1024*1024,'original bounded complete stdout')
  if row['exit_code']==0:same(error,b'','successful recorded read stderr')
  self.at+=1;self.used.append(dict(ordinal=ordinal,label=label,metadata=self.index[relative],stdout=stdout,stderr=stderr))
  return row['exit_code'],raw

def read_object(dep,state,out,journal):
 o=dep.o;RP=dep.ui.recovery_phone_class(o)
 data=types.SimpleNamespace(out=out,fd=None,state=copy.deepcopy(state),operator=o,binding=dep.b,
  session_dir=Path(dep.b['cfg']['session_path']),gate_number=0,private_reads={},private_meta={},path_joins={},path_gate=None,
  critical=None,membership_critical=None,recovery_action=None,scripts=set(),outer_display=state['display_id'],command=journal.command)
 for name in ('private','private_hash','save_private','join_private_path','join_relative_private','list_private','directory_members','original_membership','read_clear','capture_ack','current_critical','idle'):
  setattr(data,name,types.MethodType(RP.__dict__[name],data))
 def installed():
  value=o.Phone.installed(data);controller=dep.b['current_controller']
  _,raw=data.command(['pm','path',o.PKG],'recovery118-current-controller-path')
  same(raw,('package:'+controller['source_path']+'\n').encode(),'actual complete current118 installation path')
  return dict(value,current_controller=controller)
 data.installed=installed;journal.owner=data
 need(not any(hasattr(data,n) for n in ('wire','identity','lock_check','allow','input_token','before_create','after_prefill','recovery_release_gate')),'data-only replay exposes no live Phone surface')
 return data

def typed_original_archive_rows(value):
 """Exact data rows emitted by the real business-originals JVM for this epoch.

 These relative names are members of the already fully replayed phone archive,
 not paths to be opened on the HOST. Preserve every name, length and digest for
 exact comparison with the fresh complete SDK replay. All other references
 retain the original canonical absolute HOST reader.
 """
 need(type(value) is dict and set(value)=={'schema','verified','read_only','phone_operations',
  'current_absence_claimed','current_controller','generation','journal_sha256','live_only','manifest_sha256',
  'original_files','originals_map_sha256','owned_ids','owner_sha256','proof_schema','recorded_owned_identity',
  'request_id','source','task_id','typed_historical_business_receipt_verified','typed_historical_live_receipt_verified',
  'archive_sha256'},'closed actual typed business-originals replay')
 fields(value,dict(schema='hepta.host-business-originals-replay.v1',verified=True,read_only=True,
  phone_operations=0,current_absence_claimed=False,task_id=TASK,generation=GEN,live_only=False,
  source='fresh_public_profile_absence_after_retained_preparation_permission_exit',
  proof_schema='hepta.public-profile-pre-native-permission-exit-absence.v1',
  typed_historical_live_receipt_verified=False),'same fixed historical archive purpose')
 clear=value['typed_historical_business_receipt_verified'];need(type(clear) is bool,'typed Clear mode')
 for key in('journal_sha256','manifest_sha256','originals_map_sha256','owner_sha256','archive_sha256'):
  need(type(value[key]) is str and re.fullmatch('[0-9a-f]{64}',value[key]),'complete archive commitment '+key)
 need(value['owner_sha256']=='70133732b5b0093fb3e9b27489c3205e3fc98ddfcba6447c510f9791b27be48e',
  'same complete immutable historical owner')
 rows=value['original_files'];need(type(rows) is list,'typed archive member array')
 expected={'background-session.active.json','control-session.json'}|{
  'control-tasks/'+TASK+'/'+name for name in('background-binding.json','background-bootstrap.json',
   'background-broker-'+GEN+'.bin','background-broker-'+GEN+'.json','background-cleanup.json','owner.json','result.json','scope-binding.json')}
 if clear:expected.add('control-session.interrupted.json')
 names=[];archived=[]
 for row in rows:
  need(type(row) is dict and set(row)=={'path','bytes','sha256'},'closed relative archive member')
  name=row['path'];need(type(name) is str and name and not name.startswith('/')
   and all(part not in('','.','..') for part in name.split('/')) and '\\' not in name and '\x00' not in name,
   'canonical archive member name, never an absolute HOST path')
  need(type(row['bytes']) is int and 0<row['bytes']<=512*1024*1024
   and type(row['sha256']) is str and re.fullmatch('[0-9a-f]{64}',row['sha256']),
   'complete typed archive length and digest')
  if name not in expected:
   need(clear and name=='session-recovery/control-session.json.'+row['sha256']+'.json',
    'only the exact body-hash-named retained control archive')
   archived.append(name)
  names.append(name)
 need(names==sorted(names) and len(set(names))==len(names),'ordered unique complete archive members')
 need(len(archived)==(1 if clear else 0) and set(names)==expected|set(archived),
  'complete fixed actual original file membership')
 hashes={row['path']:dict(bytes=row['bytes'],sha256=row['sha256']) for row in rows}
 # This closed map has only ASCII paths, integer lengths and lowercase digests.
 # The actual Android JSONObject.quote used by the SDK also quotes '/'.
 canonical=json.dumps(hashes,ensure_ascii=False,sort_keys=True,separators=(',',':'),allow_nan=False).replace('/','\\/').encode('utf-8')
 need(sha(canonical)==value['originals_map_sha256'],
  'same actual SDK canonical path-to-original-bytes commitment')
 return copy.deepcopy(rows)

def expanded(value,root,seen=None):
 """Compare generated host containers after fully reading every exact reference.

 Only the two explicitly host-local WAVE timing fields are excluded. Original
 phone uptime, all raw stream bytes, protected history, body hashes and metadata
 remain exact. Reference-container hashes differ solely because their absolute
 host output paths differ; neither file nor its hash is rewritten.
 """
 seen=set() if seen is None else seen
 if type(value) is dict:
  if value.get('schema')=='hepta.host-business-originals-replay.v1':
   rows=typed_original_archive_rows(value)
   return {k:rows if k=='original_files' else expanded(v,root,seen) for k,v in value.items()}
  if set(value)=={'path','bytes','sha256'}:
   raw=read_ref(value);p=Path(value['path'])
   if root not in p.parents:return value
   name=str(p.relative_to(root));need(name not in seen,'acyclic generated reference containers')
   if p.suffix=='.json' and '/originals/' not in str(p) and not p.name.startswith('business-'):
    body=decode(raw)
    if p.name=='WAVE.json':
     need(type(body) is dict and body.get('schema')=='hepta.885e9c.official118-recovery-census-wave.v1','typed original wave')
     begin,end=body['started_monotonic_ns'],body['finished_monotonic_ns']
     need(type(begin) is int and type(end) is int and 0<begin<=end,'ordered complete original host wave interval')
     body={k:v for k,v in body.items() if k not in ('started_monotonic_ns','finished_monotonic_ns')}
    return dict(relative=name,container=expanded(body,root,seen|{name}))
   return dict(relative=name,bytes=len(raw),sha256=sha(raw))
  return {k:expanded(v,root,seen) for k,v in value.items()}
 if type(value) is list:return [expanded(v,root,seen) for v in value]
 if type(value) is str and (value==str(root) or value.startswith(str(root)+'/')):return '<operation>'+value[len(str(root)):]
 return value
def clear_projection(value):
    """The two real capture locations vary; each complete body stays exact."""
    row=copy.deepcopy(value)
    for key in ('captured_receipt','captured_manifest','captured_archive'):
        row[key]=dict(bytes=len(read_ref(row[key])),sha256=sha(read_ref(row[key])))
    return row

def compare_phase(actual_ref,replay_ref,actual_root,replay_root,dep):
    actual=obj(actual_ref);replayed=obj(replay_ref)
    fields(actual,dict(schema=dep.g.PHASE_SCHEMA,phase=dep.config['phase'],task_id=TASK,generation=GEN,
      current_controller=dep.b['current_controller'],journal_sha256=None,clear_error=None,
      control_session_acknowledged=dep.config['phase']=='ACKNOWLEDGED',lease_retirement_observed=True,
      original_task_outcome_preserved=True,ordinary_business_admission=False,PHONE_READY=False,
      main_screen_inputs=0,cover_screen_inputs=0,business_app_inputs=0,key_body_read=False,
      old_control_flags_rewritten_by_host=False),'complete real official118 recovery phase')
    need(len(actual['samples'])==len(replayed['samples'])==2,'two complete current resource census waves')
    same(expanded(actual,actual_root),expanded(replayed,replay_root),
      'all actual phase facts, private objects, raw streams and protected history')
    first=Path(actual_ref['path']).parent;second=Path(replay_ref['path']).parent
    names=['control.json','business-receipt.json','business-manifest.json','business-originals.bin',
      'actual-business-clear.stdout','actual-business-clear.stderr',
      'retained-claim.json','retained-request.json','retained-receipt.json',
      'retained-manifest.json','retained-originals.bin','actual-retained-originals.stdout','actual-retained-originals.stderr']
    if dep.config['phase']=='ACKNOWLEDGED':names+=['actual-ack.stdout','actual-ack.stderr','ack/FILES.tsv','ack/PENDING.txt']
    for name in names:same(regular(first/name),regular(second/name),'full original archived body or actual Java output '+name)
    for name in ('actual-business-clear.stderr','actual-retained-originals.stderr'):
        same(regular(first/name),b'','complete successful real production verifier')
    if dep.config['phase']=='ACKNOWLEDGED':
        same(regular(first/'actual-ack.stderr'),b'','complete successful original ACK verifier')
        dep.g.verify_ack_control(regular(first/'control.json'),decode(regular(first/'actual-ack.stdout')))
    else:same(actual['ack'],None,'completed Clear does not claim a later ACK')
    return actual

def verify_result(result_ref):
 global _USED
 need(not _USED,'complete original cleanup replay requires a clean interpreter')
 config=shape(BOUND_CONFIG);_USED=True
 report=obj(result_ref);root=Path(result_ref['path']).parent;dep=dependencies(config);b,o,g=dep.b,dep.o,dep.g
 need(root.parent==Path(b['cfg']['session_path']) and re.fullmatch('entry-[0-9]+-verify-cleanup',root.name),'one actual original readonly cleanup operation')
 fields(report,dict(schema='hepta.885e9c.official118-recovery-ui-result.v1',command='verify-cleanup',passed=True,
  source=config['ui_entry'],binding=config['ui_binding'],installed118=b['cfg']['installed118'],
  PHONE_READY=False,ordinary_business_admission=False,main_screen_inputs=0,cover_screen_inputs=0,business_app_inputs=0,
  automatic_retry=False,original_business_effect_replayed=False,operation_lock_acquired=True,
  evidence_dir=str(root),cleanup_verified=True,terminal_is_absence_proof=False),'original complete readonly verify-cleanup result')
 index=file_map(root);same(result_ref,index['RESULT.json'],'exact indexed original result')
 same(report['state'],index['STATE-AFTER.json'],'original after-state artifact')
 before=obj(index['STATE-BEFORE.json']);after=obj(report['state'])
 loaded_raw=read_ref(index['STATE-LOADED.json']);loaded=decode(loaded_raw)
 same(loaded_raw,o.encoded(loaded),'exact original insertion-order STATE serializer')
 same(read_ref(index['STATE-BEFORE.json']),dep.ctx.encoded(loaded),'exact original sorted observation STATE serializer')
 same(loaded,before,'same complete loaded and before-state object')
 wanted=config['outer_identity']
 fields(before,dict(schema=g.STATE_SCHEMA,generation=wanted['generation'],display_id=wanted['display_id'],pid=wanted['pid'],
  host_boot=o.HOST_BOOT,phone_boot=o.PHONE_BOOT,apk_sha256=o.APK,source_head=None,source_manifest_sha256=o.SOURCE_MANIFEST_SHA,
  recovery_binding_sha256=config['ui_binding']['sha256'],PHONE_READY=False,ordinary_business_admission=False,
  physical_change_latched=False,main_screen_inputs=0,cover_screen_inputs=0,business_app_inputs=0),'same owned recovery outer')
 fields(before['outer_task_observation'],dict(task_id=wanted['task_id'],display_id=wanted['display_id'],generation=wanted['generation']),'same exact original owned task')
 need(before.get('start_attempted') is not True and not before.get('business_start_observed'),'no recovery business attempt')
 attempts={'reconcile':True}
 if config['phase']=='ACKNOWLEDGED':attempts.update({'ack-begin':True,'ack-confirm':True})
 same(before['recovery_attempts'],attempts,'only exact original attempted actions remain spent')
 parent=Path(config['host_replay_parent']);parent.mkdir(mode=0o700,exist_ok=True);out=parent/uuid.uuid4().hex;out.mkdir(mode=0o700)
 put(out/'REPLAY-SCOPE.json',dict(schema='hepta.885e9c.official118.host-only-replay.v1',original=result_ref,source=ref(Path(__file__)),
  phone_operations=0,current_phone_admission_granted=False,original_session_unchanged=True))
 journal=Journal(index,dep);data=read_object(dep,before,out,journal)
 installed=data.installed();same(installed,report['installed'],'complete original current installation')
 outcome=o.verify_cleanup(data,data.state,out)
 same(data.installed(),installed,'current installation stable across the full captured interval')
 same(journal.at,len(journal.rows),'every original command consumed exactly once')
 same(data.gate_number,2,'original before and after cleanup recovery gates both executed')
 dep.phases=[]
 for number in (1,2):
  name='recovery-gate-%03d/PHASE.json'%number
  dep.phases.append(compare_phase(index[name],ref(out/name),root,out,dep))
 first,last=dep.phases
 same(clear_projection(first['clear']),clear_projection(last['clear']),
  'the same complete durable business Clear across both phase-local captures')
 same(first['retained']['request_id'],last['retained']['request_id'],'one unchanged old retained claim')
 for key in ('claim','request','receipt','manifest','originals'):
  same(read_ref(first['retained'][key]),read_ref(last['retained'][key]),'unchanged consumed retained original '+key)
 if config['phase']=='ACKNOWLEDGED':same(first['ack']['production_replay'],last['ack']['production_replay'],'same single original ACK transaction')
 same(read_ref(first['control']),read_ref(last['control']),'same actual NEW-IDLE bytes across complete cleanup')
 expected=copy.deepcopy(data.state);expected['revision']=before.get('revision',0)+1
 same(expanded(expected,out),expanded(after,root),'all original before-to-after state changes are only produced by original reads and normal host revision')
 same(expanded({k:report[k] for k in outcome},root),expanded(outcome,out),'original complete ordinary owned cleanup output')
 need(after['physical_change_latched'] is False and after['released'] is True and after['status']=='RELEASED_VERIFIED','no latched physical change or remaining outer')
 independent=[g.JOURNAL,*g.ABSENT]
 if config['phase']=='ACKNOWLEDGED':independent.append(g.LATCH)
 for path in independent:same(data.critical[path],'absent','complete final independent lease and sidecar absence '+path)
 same(file_map(root),index,'all original operation files remain byte equal')
 consumed=put(out/'CONSUMED-COMMANDS.json',dict(schema='hepta.885e9c.official118.exact-command-replay.v1',command_count=len(journal.used),
  consumed=journal.used,all_commands_consumed=True,actual_guarded_argv_recomputed=True,phone_operations=0))
 return dict(schema=PROOF_SCHEMA,verified=True,phase=config['phase'],result=result_ref,task_id=TASK,generation=GEN,
  installed118_result=b['cfg']['installed118'],installation_checker=b['cfg']['installer_checker'],current_controller=b['current_controller'],
  source_manifest=b['cfg']['source_manifest'],signed_apk=b['cfg']['signed_apk'],assembly_result=b['cfg']['assembly_result'],verifier_ready=b['cfg']['verifier_ready'],
  ui_entry=config['ui_entry'],compact_source=dep.ctx.BATCH,original_ui_source=b['cfg']['sources']['ui'],
  installation_stage=b['cfg']['installation_stage'],installation_stage_request=b['cfg']['installation_stage_request'],
  maintenance_cleanup=b['install']['maintenance_cleanup'],independent_absence=b['install']['independent_absence'],
  ui_binding=config['ui_binding'],ui_sources=b['cfg']['sources'],phone_boot=o.PHONE_BOOT,host_boot=o.HOST_BOOT,
  original_task_preserved_failed=True,original8_bodies_preserved=True,app_persisted_commit=True,journal_retired=True,
  control_session_acknowledged=config['phase']=='ACKNOWLEDGED',ack_transaction=None if last['ack'] is None else last['ack']['production_replay'],new_outer_identity=wanted,
  new_outer_two_wave_absence_verified=True,independent_lease_absence_verified=True,independent_absent_paths=independent,
  retained_key_body_read=False,retained_claim_replayed=False,maintenance_receiver_version=115,current_execution_version=118,
  records=dict(result=result_ref,state_before=index['STATE-BEFORE.json'],state_after=report['state'],
   before_phase=index['recovery-gate-001/PHASE.json'],after_phase=index['recovery-gate-002/PHASE.json'],
   acknowledged_control=last['control'],typed_clear_receipt=last['clear']['captured_receipt'],ack_table=None if last['ack'] is None else last['ack']['file_table']),
  all_original_commands_consumed=True,command_count=len(journal.used),host_replay_audit=consumed,
  original_ack_not_repeated=True,original_clear_not_repeated=True,original_results_and_state_unchanged=True,
  terminal_is_absence_proof=False,phone_operations=0,new_capture=False,historical_recovery_facts_only=True,
  current_idle_verified_by_this_replay=False,grants_start_or_input_authority=False,business_started=False,business_qualified=False,
  physical_history_frozen=False)
