"""UNBOUND official118 recovery context for original115 task885e.

Only immutable historical installation evidence is staged. Current App bodies,
production Clear/ACK archives, two current resource waves and every original
UI freshness/ownership limit are evaluated afresh by the phone-facing actor.
"""
from pathlib import Path
import ast,copy,hashlib,json,os,re,stat,sys,types
R=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
PKG='org.trillionnium.hepta.local'
TASK='885e9c2567ca4301b5388213bfdad5b8';GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'
OWNER='70133732b5b0093fb3e9b27489c3205e3fc98ddfcba6447c510f9791b27be48e'
OLD_APK='62070efb4120496a0b187741d72e06b912be878e737a0ef80918ed6c4a189a2b'
OLD_SOURCE='7ed026c95b691cbfe96b8e203a9936d264f006d782993a838f72f9abf398c4c5'
OUTPUT=R/'ctrip115-recovery118-ui-mobilemodels-r1';SESSION=OUTPUT/'session-r1'
BATCH=dict(path=str(R/'notes114-critical-compact-author-369b-r1/critical_batch_compact114.py'),bytes=10982,
 sha256='3631145f7ab2e139cd4029bc4ecf26006fd65ef860548164da6bd7bec6dc46f6')
BUSINESS_SHA='7742d36de61c2babdc3a66d06187f584e2f52ec6deffe4e56da3317fbaef8547'
ACK_SHA='abdfdaae3fda9d6d15bbbe01949187c00782eab38db622a9d436401200d8ad04'
JSON_SHA='935060fcf98593335f53a0104ae6914ff98bb68e6eae824fbd9b87a3e7e35f15'
MODULES={}
CANDIDATE=dict(schema='hepta.885e9c.official118-recovery-ui-binding.v1',ready=False,task_id=TASK,generation=GEN,
 installer_checker=None,installed118=None,installation_stage=None,installation_stage_loader=None,
 installation_stage_request=None,current_controller=None,source_manifest=None,signed_apk=None,
 assembly_result=None,sdk_result=None,source_freeze=None,verifier_ready=None,sources=None,
 output_root=str(OUTPUT),session_path=str(SESSION))

def need(value,message):
 if not value:raise ValueError(message)

def sha(raw):return hashlib.sha256(raw).hexdigest()

def encoded(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()

def decode(raw):
 def unique(rows):
  value={}
  for key,item in rows:need(key not in value,'duplicate JSON key');value[key]=item
  return value
 return json.loads(raw,object_pairs_hook=unique,parse_constant=lambda _:(_ for _ in ()).throw(ValueError('nonfinite JSON')))

def same(a,b,message):
 need(type(a) is type(b),message+': type')
 if type(a) is dict:
  need(set(a)==set(b),message+': fields')
  for key in a:same(a[key],b[key],message+'.'+key)
 elif type(a) in (list,tuple):
  need(len(a)==len(b),message+': length')
  for i,(x,y) in enumerate(zip(a,b)):same(x,y,message+'['+str(i)+']')
 else:need(a==b,message)

def fields(value,wanted,message):
 need(type(value) is dict,message+': object')
 for key,item in wanted.items():need(key in value,message+': '+key);same(value[key],item,message+'.'+key)

def regular(path,limit=512*1024*1024):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and (R in p.parents or T in p.parents),'canonical repository file required')
 a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=limit,'bounded single-link file required')
 raw=p.read_bytes();z=p.lstat()
 need(all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
  'file changed during complete read');return raw

def ref(path):
 raw=regular(path);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))

def read_ref(row,limit=512*1024*1024):
 need(type(row) is dict and set(row)=={'path','bytes','sha256'} and type(row['path']) is str
  and type(row['bytes']) is int and 0<=row['bytes']<=limit and re.fullmatch('[0-9a-f]{64}',str(row['sha256'])),
  'closed immutable host reference required')
 raw=regular(row['path'],limit);same((len(raw),sha(raw)),(row['bytes'],row['sha256']),'immutable reference changed');return raw

def obj(row):return decode(read_ref(row))

def source(row,name):
 raw=read_ref(row,4*1024*1024);key=(row['path'],row['sha256'])
 if key not in MODULES:
  m=types.ModuleType(name);m.__file__=row['path'];sys.modules[name]=m
  exec(compile(raw,row['path'],'exec'),m.__dict__);MODULES[key]=m
 return MODULES[key]

def put(path,value):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and R in p.parents and p.parent.is_dir(),'new canonical host output')
 raw=value if type(value) is bytes else encoded(value)
 fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb') as stream:stream.write(raw);stream.flush();os.fsync(stream.fileno())
 return ref(p)

def normalize_entry(raw):
 tree=ast.parse(raw);found={}
 for node in tree.body:
  if isinstance(node,ast.Assign) and len(node.targets)==1 and isinstance(node.targets[0],ast.Name):
   name=node.targets[0].id
   if name in ('CONTEXT_REF','BINDING_REF'):
    need(name not in found,'one metadata assignment');found[name]=ast.literal_eval(node.value);node.value=ast.Constant(value=None)
 need(set(found)=={'CONTEXT_REF','BINDING_REF'},'only two explicit launcher metadata bindings')
 return ast.dump(tree,include_attributes=False),found

def verify_entry(entry_path,original,cfg_ref,context_ref):
 actual=regular(entry_path,1024*1024);expected=read_ref(original,1024*1024)
 a,fields0=normalize_entry(actual);b,fields1=normalize_entry(expected)
 same(a,b,'all entry behavior and function/class AST remain frozen')
 same(fields1,dict(CONTEXT_REF=None,BINDING_REF=None),'author entry remains UNBOUND')
 same(fields0,dict(CONTEXT_REF=context_ref,BINDING_REF=cfg_ref),'only separately reviewed immutable entry metadata')
 return ref(entry_path)

def shape(cfg):
    need(type(cfg) is dict and set(cfg)==set(CANDIDATE) and cfg['ready'] is True
      and all(value is not None for value in cfg.values()),'UNBOUND: actual118 installation, complete stage and reviewed UI sources required')
    for key in ('schema','task_id','generation','output_root','session_path'):same(cfg[key],CANDIDATE[key],'fixed new recovery phase '+key)
    need(type(cfg['sources']) is dict and set(cfg['sources'])=={'context','protocol','gate','ui','business_verifier','ack_verifier'},'complete official UI source closure')
    for key in ('installer_checker','installed118','installation_stage','installation_stage_loader','source_manifest',
                'signed_apk','assembly_result','sdk_result','source_freeze','verifier_ready'):
        read_ref(cfg[key])
    for row in cfg['sources'].values():read_ref(row)
    same(cfg['sources']['business_verifier']['sha256'],BUSINESS_SHA,'same reviewed complete business archive entry')
    same(cfg['sources']['ack_verifier']['sha256'],ACK_SHA,'same actual transactional ACK archive entry')
    same(cfg['sources']['context'],ref(Path(__file__).resolve()),'executing exact context')
    return cfg

def verify_ready(cfg,contract,install):
    # The installer owns the exact118 full-inventory artifact check. This pure
    # helper is deliberately required, never replaced by a schema/bool test.
    need(callable(getattr(contract,'current_host_ready',None)),'UNBOUND final installer complete-SDK API')
    ready=contract.current_host_ready(install['config'])
    same(ready,obj(cfg['verifier_ready']),'same entire reviewed118 HOST-READY')
    fields(ready,dict(schema='hepta.actual118.complete-sdk-jvm-verifiers-ai.v1',passed=True,
      candidate_code_version=118,phone_operations=0,production_classes_byte_exact=True,
      production_overlay=False,production_recompiled=False,class_join_is_complete_actual_sdk_inventory=True),
      'complete actual118 SDK provenance')
    same(ready['source_manifest'],cfg['source_manifest'],'same current118 source')
    same(ready['assembly_result'],cfg['assembly_result'],'same current118 signed assembly')
    same(read_ref(ready['actual_compile_result']),read_ref(cfg['sdk_result']),
      'the two explicit AI-import and signed-assembly references retain the same complete actual118 SDK bytes')
    same(ready['json_runtime']['sha256'],JSON_SHA,'same Android JSONObject implementation')
    for name,key in (('RecoveryBusinessArchiveVerifier.java','business_verifier'),('RecoveryAckArchiveVerifier.java','ack_verifier')):
        same(ready['host_entry_sources'][name],cfg['sources'][key],'same reviewed HOST entry '+name)
    return ready

def load_binding(binding_ref,entry_path,context_ref):
    raw=read_ref(binding_ref,256*1024);cfg=shape(decode(raw))
    same(context_ref,cfg['sources']['context'],'explicit immutable context binding')
    producer=verify_entry(entry_path,cfg['sources']['ui'],binding_ref,context_ref)
    stage=source(cfg['installation_stage_loader'],'official118_installation_stage')
    host=types.SimpleNamespace(need=need,same=same,fields=fields,read_ref=read_ref,regular=regular,
      ref=ref,obj=obj,sha=sha,source=source,encoded=encoded,decode=decode)
    install=stage.load(cfg['installation_stage'],cfg['installation_stage_request'],host)
    fields(install,dict(schema='hepta.host-ctrip115-installed118.v1',verified=True,task_id=TASK,generation=GEN,
      result=cfg['installed118'],source_manifest=cfg['source_manifest'],signed_apk=cfg['signed_apk'],
      assembly_result=cfg['assembly_result'],sdk_result=cfg['sdk_result'],source_freeze=cfg['source_freeze'],
      original_task_outcome_preserved=True,original_control_preserved=True,original_background_journal_preserved=True,
      all8_task_original_bodies_preserved=True,retained_key_preserved=True,retained_claim_preserved=True,maintenance_code_preserved=True,
      same_signer=True,all32_native_payloads_unchanged=True,full_APK_readback_verified=True,
      install_invocations=1,automatic_retry=False,new_phone_capture=False,phone_operations=0,
      current_phone_admission_granted=False,app_persisted_commit=False,journal_retired=False,
      control_session_acknowledged=False,business_started=False,business_qualified=False),
      'complete blocked115-preserving actual118 installation replay')
    same(install['current_controller'],cfg['current_controller'],'actual118 current controller')
    fields(cfg['current_controller'],dict(schema='hepta.recovery-controller-installation.v1',package=PKG,
      uid=10481,user_id=0,version_code=118,source_bytes=cfg['signed_apk']['bytes'],source_sha256=cfg['signed_apk']['sha256'],
      signer_sha256=['202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5']),
      'actual installed118 complete identity')
    need(re.fullmatch(r'/data/app/[A-Za-z0-9_~.+=/-]+/base\.apk',cfg['current_controller']['source_path']),'actual current APK path')
    wrapper=source(cfg['installer_checker'],'official118_pure_installer');contract=wrapper.contract()
    same(wrapper.BOUND_CONFIG,install['config'],'exact historical installer configuration')
    same(wrapper.BOUND_PRODUCER_REF,install['producer'],'same one actual install producer')
    ready=verify_ready(cfg,contract,install)
    # This API initializes the original maintenance116 contexts while execution identity
    # is still115, then caches the same composed actor. It runs no JVM/Phone.
    c,o=contract.actor_context(install['config'])
    origin=install['origin']
    fields(origin,dict(verified=True,task_id=TASK,generation=GEN,archive_commands_consumed=37,
      census_commands_consumed=68,phone_operations=0,current_phone_admission_granted=False,
      historical_resource_absence_claimed=False),'fully replayed immutable historical115 origin')
    same(origin['archive'],install['original_archive'],'original archived task source')
    same(origin['historical_census'],install['historical_census'],'original historical census source')
    same(origin['state']['business_task_id'],TASK,'one original failed task')
    same(origin['state']['owner_sha256'],OWNER,'one original owner')
    archive=obj(origin['archive']);task_originals={path:row['local'] for path,row in archive['files'].items()}
    need(len(task_originals)==8 and set(task_originals)==set(origin['task_files']),'exact original eight task members')
    for path,row in task_originals.items():
        need(path.startswith('files/control-tasks/'+TASK+'/'),'original task root')
        read_ref(row);same({k:row[k] for k in ('bytes','sha256')},origin['task_files'][path],'original member pin')
    old_control=origin['files']['files/control-session.json'];old_journal=origin['files']['files/background-session.active.json']
    guard=source(cfg['sources']['protocol'],'official118_recovery_protocol')
    gate=source(cfg['sources']['gate'],'official118_recovery_gate')
    pp=c.source(c.ref(o.ROOT/'private_path_proof.py'),'official118_private_path_proof');guard.pp=pp
    batch=source(BATCH,'official118_compact_critical_batch')
    replay=contract.replay_source(install['config'])
    cleanup=install['maintenance_cleanup'];absence=install['independent_absence']
    for proof in (cleanup,absence):
        fields(proof,dict(verified=True,task_id=TASK,generation=GEN,phone_operations=0,
          actual_phone_capture_replayed=True,current_absence_at_recorded_interval_only=True,
          independent_resources_absent=True,app_persisted_commit=False,journal_retired=False,
          control_session_acknowledged=False,business_started=False),'separate historical maintenance/absence facts')
    same(absence['maintenance_cleanup_proof'],cleanup,'same fully verified original retained attempt')
    same(cleanup['recorded_owned_identity'],absence['recorded_owned_identity'],'complete typed original custody')
    fields(cleanup['current_controller'],dict(version_code=115,source_sha256=OLD_APK),'maintenance receiver remains115')
    identity=guard.original_identity(read_ref(old_control),read_ref(old_journal))
    same((identity['task_id'],identity['generation'],identity['owner_sha256']),(TASK,GEN,OWNER),'fixed full original identity')
    maintenance_evidence={'claim.json':cleanup['claim']['body'],'request.json':cleanup['request'],
      'receipt.json':cleanup['receipt'],'manifest.json':cleanup['manifest'],'originals.bin':cleanup['archive']}
    for row in maintenance_evidence.values():read_ref(row)
    post=obj(install['post_install_absence']);need(len(post['waves'])==2,'two complete original post-install waves')
    baseline_ref=obj(post['waves'][-1])['task_census']
    baseline=replay.snapshot(c,o,baseline_ref,origin['state'])
    for section in ('live_tasks','internal','hidden','visible'):
        need(all(row.get('task_id') not in guard.OLD_TASKS and row.get('parent_task_id') not in guard.OLD_TASKS
          for row in baseline[section].values()),'post-install baseline already excludes all old resources')
    return dict(cfg=cfg,raw_sha256=sha(raw),producer=producer,install=install,origin=origin,
      dep=types.SimpleNamespace(c=c,o=o,r=replay),wrapper=wrapper,guard=guard,gate=gate,pp=pp,batch=batch,ready=ready,
      source_ref=binding_ref,current_controller=cfg['current_controller'],task_originals=task_originals,
      task_files={path[6:]:row for path,row in task_originals.items()},old_control=old_control,old_journal=old_journal,
      identity=identity,baseline_ref=baseline_ref,_post_maintenance_verified=True,
      _recorded_owned_identity=cleanup['recorded_owned_identity'],maintenance_evidence=maintenance_evidence,
      maintenance_preflight=cleanup['actual_preflight'],maintenance_cleanup=cleanup['capture_result'],
      independent_absence=absence['capture_result'],retained_attempt_entry=cleanup['entry'])

def derive_functions(o,c):
 """Two exact reversible adaptations; original transport is already attached."""
 raw=c.regular(o.ROOT/'ordinary_vd.py').decode();tree=ast.parse(raw)
 original=ast.get_source_segment(raw,next(x for x in tree.body if isinstance(x,ast.FunctionDef) and x.name=='create'))
 old="need(phone.session()==old_session,'prefill changed controller session')\n p.outer_recent.after_prepare(phone,state,out,m,p.strict_main_task_ids,scope);persist(session,state)"
 new="p.outer_recent.after_prepare(phone,state,out,m,p.strict_main_task_ids,scope);persist(session,state)\n recovery118_after_prefill(phone,state,out,old_session)"
 need(original.count(old)==1 and new not in original,'exact current115 create fence')
 derived=original.replace(old,new,1);same(derived.replace(new,old,1),original,'whole create inverse')
 o.recovery118_after_prefill=lambda phone,state,out,old:phone.after_prefill(old)
 exec(compile(derived,'<official118 exact owned outer before source-bound startup gate>','exec'),o.__dict__)
 raw=c.regular(o.ROOT/'owned_session.py').decode();tree=ast.parse(raw)
 original=ast.get_source_segment(raw,next(x for x in tree.body if isinstance(x,ast.FunctionDef) and x.name=='release_owned'))
 old="p.need(not m.active(current) and current.get('cleanup_known') is True,'app cleanup unknown; no release')"
 new='phone.recovery_release_gate(current)';need(original.count(old)==1,'exact current115 owned release fence')
 derived=original.replace(old,new,1);same(derived.replace(new,old,1),original,'whole owned release inverse')
 namespace=dict(o.owned.__dict__);exec(compile(derived,'<official118 typed recovery-only outer release>','exec'),namespace)
 o.owned.release_owned=namespace['release_owned']
 return dict(create_inverse=True,release_inverse=True,transport_reattached=False,other_original_functions_unchanged=True)

def load_support(binding):
    dep=binding['dep'];o=dep.o;cfg=binding['cfg'];key=binding['raw_sha256']
    existing=getattr(o,'_official118_recovery_binding',None)
    if existing is not None:
        same(existing,key,'one explicit official118 recovery binding');return o
    need(o.APK==OLD_APK and o.SOURCE_MANIFEST_SHA==OLD_SOURCE and o.m.APK==OLD_APK
      and o.PHONE_READY is True and getattr(o,'_bounded_policy_transport',False),'one original composed115 actor')
    binding['derivation']=derive_functions(o,dep.c)
    o._official118_historical_execution=dict(apk=o.APK,source_manifest=o.SOURCE_MANIFEST_SHA,model_helpers_apk=o.m.APK,
      actor_root=str(o.ROOT),transport_ref=o._bounded_policy_transport_ref,install_binding_sha256=o.INSTALL_BINDING_SHA)
    o.APK=cfg['signed_apk']['sha256'];o.SOURCE_MANIFEST_SHA=cfg['source_manifest']['sha256'];o.m.APK=o.APK
    o.PHONE_READY=False;o._official118_recovery_binding=key
    return o
