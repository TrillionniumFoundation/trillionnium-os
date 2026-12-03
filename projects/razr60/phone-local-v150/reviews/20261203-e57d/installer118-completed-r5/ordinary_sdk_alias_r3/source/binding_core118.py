"""UNBOUND118 ordinary identity after actual installation and official recovery.

The complete115/114 historical chain is unchanged. A blocked-preserving118
installation does not retire the old journal or acknowledge a session: those
facts must come from the distinct, complete official118 Clear/ACK replay.
Both immutable stages are checked on every call. Current phone idle, input,
ownership, frame and lifetime requirements remain the original live gates.
"""
from pathlib import Path
import copy,types,hashlib,stat
import binding_core115 as parent115
from binding_core111 import need,sha,encoded,decode,regular,ref,read_ref,obj,put,nested_refs,is_hash
READ_HELPER_REF=None
SOURCE_MANIFEST_REF=None
ASSEMBLY_REF=None
SIGNED_APK_REF=None
INSTALLATION_RESULT_REF=None
INSTALLATION_VERIFIER_REF=None
INSTALLATION_PRODUCER_REF=None
SDK_READY_REF=None
INSTALLATION_STAGE_REF=None
INSTALLATION_STAGE_LOADER_REF=None
INSTALLATION_REQUEST_REF=None
RECOVERY_STAGE_REF=None
RECOVERY_STAGE_LOADER_REF=None
EXPECTED_IDENTITY=None
R=Path('/home/qq/hepta-razr-root1876-20261129')
PARENT115_BASELINE_REF=dict(path=str(R/'ordinary115-two-app-369b-r2/CURRENT-BASELINE.json'),bytes=42647,
 sha256='412dbfeece3f35cfb7f71b1cc0011100a8f11632b62afff3785fd493b0d06b10')
PARENT115_CORE_REF=dict(path=str(R/'ordinary115-two-app-369b-r2/binding_core115.py'),bytes=11133,
 sha256='7b89fabb7e497a18cfe694e5486e64984d2429b06b7b4c2c4669eb6f4456f512')
CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
TASK='885e9c2567ca4301b5388213bfdad5b8';GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'
SCHEMA='hepta.ordinary118.actual-installation-and-recovery-request.v1'
PROOF_SCHEMA='hepta.ordinary118.verified-installed-recovered-baseline.v1'
INSTALL_REQUEST_SCHEMA='hepta.ctrip115.install118.historical-request.v1'
INSTALL_REQUEST_REFS={'installation_result','installation_producer','installation_verifier','carrier_freeze',
 'source_manifest','signed_source_apk','static_receipt','sdk_ready','host_ready','sdk_result','source_freeze'}
_CACHE=None
_FULL_REPLAY=None
_RECOVERY_REPLAY=None
_STAGE_MODULE=None
_RECOVERY_MODULE=None

_READER=None

def read_helper():
 global _READER
 row=READ_HELPER_REF
 need(type(row)is dict and set(row)=={'path','bytes','sha256'},'UNBOUND exact118 shared read helper')
 p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
 need(p.is_absolute() and p.resolve()==p and R in p.parents and stat.S_ISREG(a.st_mode) and a.st_nlink==1
  and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256'])
  and all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
  'whole fixed118 helper source changed')
 if _READER is None:
  _READER=types.ModuleType('ordinary118_shared_file_reader');_READER.__file__=str(p)
  exec(compile(raw,str(p),'exec'),_READER.__dict__)
 return _READER

def regular(path,limit=512*1024*1024):return read_helper().regular(path,limit)
def read_ref(row):return read_helper().read_ref(row)
def ref(path):return read_helper().ref(path)
def obj(row):return read_helper().obj(row)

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
def request():
 return dict(schema=SCHEMA,source_manifest=SOURCE_MANIFEST_REF,static_receipt=ASSEMBLY_REF,
  signed_source_apk=SIGNED_APK_REF,installation_result=INSTALLATION_RESULT_REF,
  installation_verifier=INSTALLATION_VERIFIER_REF,installation_producer=INSTALLATION_PRODUCER_REF,
  sdk_ready=SDK_READY_REF,installation_request=INSTALLATION_REQUEST_REF,
  installation_stage=INSTALLATION_STAGE_REF,installation_stage_loader=INSTALLATION_STAGE_LOADER_REF,
  recovery_stage=RECOVERY_STAGE_REF,recovery_stage_loader=RECOVERY_STAGE_LOADER_REF,
  parent115_baseline=PARENT115_BASELINE_REF,parent115_core=PARENT115_CORE_REF)

def historical_parent():
 same(regular(Path(parent115.__file__).resolve()),read_ref(PARENT115_CORE_REF),'copied115 core retains exact historical bytes')
 value=obj(PARENT115_BASELINE_REF)
 fields(value,dict(schema='hepta.root1876.diagnostic115.actual-baseline.v1',current_idle_verified=False,
  grants_start_or_input_authority=False,prior_terminal_is_115_success_evidence=False),'real historical115 baseline')
 checked=parent115.verify_request(obj(value['request']))
 same(checked,value['verification'],'complete old115 installation and transitive114 recovery remain exact')
 same(checked['identity'],value['identity'],'same historical115 identity')
 return checked

def shared_installation(value):
 shared=obj(value['installation_request'])
 need(type(shared) is dict and set(shared)==INSTALL_REQUEST_REFS|{'schema'},'closed shared118 installation request')
 same(shared['schema'],INSTALL_REQUEST_SCHEMA,'the same shared UI and ordinary installation request')
 for key in INSTALL_REQUEST_REFS:read_ref(shared[key])
 for key in ('source_manifest','static_receipt','signed_source_apk','installation_result',
             'installation_verifier','installation_producer','sdk_ready'):
  same(shared[key],value[key],'ordinary metadata joins the one actual shared installation '+key)
 return shared

SDK_COMPILER_MANIFEST=dict(path='/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/COMPILER-SOURCE-MANIFEST.json',
 bytes=960324,sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306')
SDK_IMPORTED_MANIFEST=dict(path='/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/actual118-complete-sdk-classes/SOURCE-MANIFEST.json',
 bytes=960324,sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306')

def sdk_manifest_join(ready,compiler):
 # The actual production-only import preserved this exact original manifest
 # under its own import directory. The actual HOST adapter producer already
 # verifies this explicit import-path alias by reading both complete files.
 # This is one fixed118 identity pair, not a general path-insensitive ref rule.
 same(compiler,SDK_COMPILER_MANIFEST,'fixed actual118 compiler source manifest')
 same(ready['source_manifest'],SDK_IMPORTED_MANIFEST,'fixed actual118 SDK imported manifest')
 same(read_ref(SDK_IMPORTED_MANIFEST),read_ref(SDK_COMPILER_MANIFEST),
  'whole actual SDK import and compiler source manifest bytes are identical')
 return ready['source_manifest']

def projection(proof,recovery,value,shared,parent):
 fields(proof,dict(schema='hepta.host-ctrip115-installed118.v1',verified=True,task_id=TASK,generation=GEN,
  result=value['installation_result'],producer=value['installation_producer'],source_manifest=value['source_manifest'],
  signed_apk=value['signed_source_apk'],assembly_result=value['static_receipt'],sdk_result=shared['sdk_result'],
  source_freeze=shared['source_freeze'],original_task_outcome_preserved=True,original_control_preserved=True,
  original_background_journal_preserved=True,all8_task_original_bodies_preserved=True,retained_key_preserved=True,
  retained_claim_preserved=True,maintenance_code_preserved=True,same_signer=True,all32_native_payloads_unchanged=True,
  full_APK_readback_verified=True,install_invocations=1,automatic_retry=False,all_actual_processes_consumed=5,
  new_phone_capture=False,phone_operations=0,current_phone_admission_granted=False,app_persisted_commit=False,
  journal_retired=False,control_session_acknowledged=False,business_started=False,business_qualified=False),
  'complete real blocked-preserving118 installation history')
 prior=obj(proof['origin117_completion']['proof'])
 fields(prior,dict(schema='hepta.host-ctrip115-installed117.v1',verified=True,task_id=TASK,generation=GEN,
  app_persisted_commit=False,journal_retired=False,control_session_acknowledged=False,business_started=False),
  'the real intermediate117 completion remains an installation-only fact')
 same(prior['donor_controller'],parent['current_controller'],'original115 donor is the same historical baseline')
 same(prior['current_controller'],proof['donor_controller'],'118 update starts from the fully proven actual117 identity')
 same(prior['installation_completion']['readonly_result'],proof['origin117_completion']['completion_result'],
  'separate actual owner read-only completion, never a rewritten failed117 result')
 current=proof['current_controller']
 fields(current,dict(schema='hepta.recovery-controller-installation.v1',package='org.trillionnium.hepta.local',
  uid=10481,user_id=0,version_code=118,source_bytes=value['signed_source_apk']['bytes'],
  source_sha256=value['signed_source_apk']['sha256'],signer_sha256=[CERT]),'real118 same-UID/signature controller')
 original=obj(value['installation_result'])
 same(original['after_installation']['current_controller'],current,'actual after-installation118 controller')
 same(original['before_installation']['current_controller'],proof['donor_controller'],'actual before-installation117 controller')
 same(original['target'],proof['artifact'],'complete exact actual118 installation artifact')
 same(proof['artifact']['assembly'],value['static_receipt'],'the real signed118 assembly')
 ready=obj(value['sdk_ready']);host=obj(shared['host_ready'])
 fields(ready,dict(schema='hepta.actual118.complete-sdk-classes-ai.v1',passed=True,candidate_code_version=118,
  source_manifest=sdk_manifest_join(ready,value['source_manifest']),production_classes=1248,jar_member_count=1248,host_entry_classes=0,
  production_classes_byte_exact=True,production_overlay=False,production_recompiled=False,
  phone_operations=0),'complete actual118 production-only SDK import')
 fields(host,dict(schema='hepta.actual118.complete-sdk-jvm-verifiers-ai.v1',passed=True,candidate_code_version=118,
  source_manifest=value['source_manifest'],complete_sdk_import=value['sdk_ready'],production_classes=1248,
  entry_classes=5,jar_member_count=1253,production_classes_byte_exact=True,production_overlay=False,
  production_recompiled=False,class_join_is_complete_actual_sdk_inventory=True,phone_operations=0),
  'actual118 full production and separately compiled HOST entry provenance')
 same(read_ref(ready['actual_compile_result']),read_ref(shared['sdk_result']),
  'both complete AI-import and signed-assembly SDK references retain identical bytes')
 same(read_ref(host['actual_compile_result']),read_ref(shared['sdk_result']),
  'HOST entry archive belongs to the same full SDK compilation')
 identity=dict(parent['identity'],source_manifest_sha256=value['source_manifest']['sha256'],
  apk_sha256=value['signed_source_apk']['sha256'])
 same(identity,EXPECTED_IDENTITY,'new code and unchanged serial/boot/UID/signer')
 for side in ('before_installation','after_installation'):
  for key,wanted in (('serial',identity['serial']),('boot',identity['phone_boot']),('uid','10481')):
   same(read_ref(original[side][key]),(wanted+'\n').encode(),'complete actual installed epoch '+side+'/'+key)
 fields(recovery,dict(schema='hepta.host-ctrip115-official118-completion.v1',verified=True,phase='ACKNOWLEDGED',
  task_id=TASK,generation=GEN,installed118_result=value['installation_result'],installation_checker=value['installation_verifier'],
  current_controller=current,source_manifest=value['source_manifest'],signed_apk=value['signed_source_apk'],
  assembly_result=value['static_receipt'],verifier_ready=shared['host_ready'],installation_stage=value['installation_stage'],
  installation_stage_request=shared,maintenance_cleanup=proof['maintenance_cleanup'],independent_absence=proof['independent_absence'],
  phone_boot=identity['phone_boot'],host_boot=identity['host_boot'],original_task_preserved_failed=True,
  original8_bodies_preserved=True,app_persisted_commit=True,journal_retired=True,control_session_acknowledged=True,
  new_outer_two_wave_absence_verified=True,independent_lease_absence_verified=True,retained_key_body_read=False,
  retained_claim_replayed=False,maintenance_receiver_version=115,current_execution_version=118,
  all_original_commands_consumed=True,original_ack_not_repeated=True,original_clear_not_repeated=True,
  original_results_and_state_unchanged=True,terminal_is_absence_proof=False,phone_operations=0,new_capture=False,
  historical_recovery_facts_only=True,current_idle_verified_by_this_replay=False,grants_start_or_input_authority=False,
  business_started=False,business_qualified=False,physical_history_frozen=False),
  'separate genuine official118 Clear, journal CAS and transactional ACK; old114 ACK cannot substitute')
 need(type(recovery['ack_transaction']) is dict,'complete original118 ACK transaction proof')
 need(type(recovery['command_count']) is int and recovery['command_count']>0,'complete original recovery command journal')
 return dict(schema=PROOF_SCHEMA,verified=True,identity=identity,current_controller=current,
  source_manifest=value['source_manifest'],assembly=value['static_receipt'],signed_apk=value['signed_source_apk'],
  installation_result=value['installation_result'],installation_verifier=value['installation_verifier'],
  installation_producer=value['installation_producer'],sdk_ready=value['sdk_ready'],verifier_ready=shared['host_ready'],
  installation_request=value['installation_request'],installation_stage=value['installation_stage'],
  installation_stage_loader=value['installation_stage_loader'],recovery_stage=value['recovery_stage'],
  recovery_stage_loader=value['recovery_stage_loader'],parent115_baseline=PARENT115_BASELINE_REF,
  parent115_core=PARENT115_CORE_REF,historical115_recovery=parent,actual_install_verification=proof,
  actual_official118_recovery=recovery,original_task_outcome_preserved=True,original8_bodies_preserved=True,
  official118_recovery_completed=True,phone_operations=0,proof_is_historical=True,current_idle_verified=False,
  grants_start_or_input_authority=False,business_success_claimed=False)

def verify_request(value):
 global _CACHE,_FULL_REPLAY,_RECOVERY_REPLAY,_STAGE_MODULE,_RECOVERY_MODULE
 need(type(EXPECTED_IDENTITY) is dict and all(type(v) is dict for k,v in request().items() if k!='schema'),
  'UNBOUND actual118 installation, complete SDK and official Clear/ACK stages')
 same(value,request(),'one exact118 installation and official recovery request')
 for key,row in value.items():
  if key!='schema':read_ref(row)
 parent=historical_parent();shared=shared_installation(value)
 helpers=types.SimpleNamespace(**{key:globals()[key] for key in ('need','sha','encoded','decode','same','fields','regular','ref','read_ref','obj')})
 raw=read_ref(INSTALLATION_STAGE_LOADER_REF)
 if _STAGE_MODULE is None:
  _STAGE_MODULE=types.ModuleType('ordinary118_complete_installation_stage');_STAGE_MODULE.__file__=INSTALLATION_STAGE_LOADER_REF['path']
  exec(compile(raw,_STAGE_MODULE.__file__,'exec'),_STAGE_MODULE.__dict__)
 same(_STAGE_MODULE.__file__,INSTALLATION_STAGE_LOADER_REF['path'],'one fixed complete installation stage loader')
 complete=_STAGE_MODULE.load(INSTALLATION_STAGE_REF,shared,helpers)
 raw=read_ref(RECOVERY_STAGE_LOADER_REF)
 if _RECOVERY_MODULE is None:
  _RECOVERY_MODULE=types.ModuleType('ordinary118_complete_official_ack_stage');_RECOVERY_MODULE.__file__=RECOVERY_STAGE_LOADER_REF['path']
  exec(compile(raw,_RECOVERY_MODULE.__file__,'exec'),_RECOVERY_MODULE.__dict__)
 same(_RECOVERY_MODULE.__file__,RECOVERY_STAGE_LOADER_REF['path'],'one fixed complete official118 ACK stage loader')
 recovery=_RECOVERY_MODULE.load(RECOVERY_STAGE_REF,shared,helpers)
 if _CACHE is None:
  _FULL_REPLAY=complete;_RECOVERY_REPLAY=recovery;_CACHE=projection(complete,recovery,value,shared,parent)
 else:
  same(complete,_FULL_REPLAY,'full actual installation execution/proof and originals unchanged')
  same(recovery,_RECOVERY_REPLAY,'full actual official118 recovery execution/proof and originals unchanged')
  same(_CACHE['identity'],EXPECTED_IDENTITY,'same interpreter current code binding')
  same(_CACHE['historical115_recovery'],parent,'old115/114 chain remains historical and unchanged')
 return copy.deepcopy(_CACHE)
