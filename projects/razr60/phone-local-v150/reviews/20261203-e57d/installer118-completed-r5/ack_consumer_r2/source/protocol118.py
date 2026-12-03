"""Pure phase and owned-resource rules for 885e9c's official118 recovery UI."""
import copy,hashlib,json,re,stat
from pathlib import Path
pp=None

PKG='org.trillionnium.hepta.local';UID=10481
TASK='885e9c2567ca4301b5388213bfdad5b8';GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'
OWNER='70133732b5b0093fb3e9b27489c3205e3fc98ddfcba6447c510f9791b27be48e'
OLD_TASKS={2572,2573,1000008};OLD_DISPLAYS={40,41}
OLD_OUTER='96507599-b63a-490c-9fe2-cb51a0adb85c'
STATE_SCHEMA='hepta.885e9c.official118-recovery-only-vd.v1'
PHASE_SCHEMA='hepta.885e9c.official118-recovery-phase.v1'
UUID=re.compile(r'[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}')
H=re.compile('[0-9a-f]{64}');ID=re.compile('[0-9a-f]{32}')
CONTROL='files/control-session.json';JOURNAL='files/background-session.active.json';LATCH='files/control-session.interrupted.json'
KEY='files/session-recovery/retained-cleanup-keys/'+GEN+'.json'
CLAIM='files/session-recovery/retained-cleanup-claims/'+GEN+'.json'
KEY_SHA='542aa5a8bd747b4351f5a8f648e6570e0a25d00eeed775f5d2f84b32a76c4e12'
ACK_RECORDS=('BARRIER.record','PREPARE.record','QUIESCENCE.record','ACK.record','NEW-IDLE.json','COMMIT.record','FINAL-QUIESCENCE.record','READY.record')
ABSENT=('files/web-helper.active.json','files/background-permission-interrupted.json','files/qualification-scope.json',
 'files/control-session.json.bak','files/control-session.json.new')
BUTTONS={'reconcile':'清理上一次后台空间','ack-begin':'确认中断并开始新会话','ack-confirm':'确认并核验'}
ACK_PROOF_KEYS=frozenset(('schema','verified','phone_operations','read_only',
 'actual_capture_binding_still_required','uid','wall_ms','transaction_id','session_id',
 'prepare_sha256','ack_sha256','quiescence_sha256','new_idle_sha256','commit_sha256'))
ACK_IDLE_KEYS=frozenset(('schema','status','task_id','instruction_sha256','debug_nonce_sha256',
 'expected_scope_sha256','actual_scope_sha256','origin','state','pending','running','blocked',
 'cleanup_known','app_uid','updated_wall_ms','external_model','automatic_resume',
 'goal_independently_verified','session_id','recovery_transaction_id','recovery_prepare_sha256',
 'recovery_ack_sha256','recovery_quiescence_sha256','old_native_cleanup',
 'old_session_disposition','process_inventory_scope'))

def need(v,m):
 if not v:raise ValueError(m)
def sha(b):return hashlib.sha256(b).hexdigest()
def decode(raw):
 def unique(rows):
  v={}
  for k,x in rows:need(k not in v,'duplicate JSON key');v[k]=x
  return v
 return json.loads(raw,object_pairs_hook=unique,parse_constant=lambda _:(_ for _ in ()).throw(ValueError('nonfinite JSON')))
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
 for k,x in w.items():need(k in v,m+': '+k);same(v[k],x,m+'.'+k)
def pin(raw):return dict(bytes=len(raw),sha256=sha(raw))

def action_allowed(action,phase,state):
 fields(state,dict(schema=STATE_SCHEMA,reconciliation_origin='official118_permission_exit_with_preserved115_history',
  ordinary_business_admission=False,PHONE_READY=False),'recovery-only state')
 need(state.get('start_attempted') is not True and not state.get('business_start_observed'),'business Start is never available')
 need(phase in ('UNRECONCILED','CLEARED','ACKNOWLEDGED','ATTEMPTED_UNRESOLVED'),'typed recovery phase required')
 if action in ('status','capture','release','verify-cleanup'):return
 if action=='create':need(phase in ('UNRECONCILED','CLEARED'),'new control requires independently absent old resources');return
 if action=='scroll':
  need(phase in ('UNRECONCILED','CLEARED') and type(state.get('recovery_scroll_count',0)) is int
   and 0<=state.get('recovery_scroll_count',0)<12,'bounded recovery page scroll');return
 need(action in BUTTONS,'only three separately reviewed recovery actions')
 attempts=state.get('recovery_attempts',{});need(not attempts.get(action),'action has already been attempted; no retry')
 if action=='reconcile':need(phase=='UNRECONCILED','Clear needs original journal and independently absent old resources')
 else:need(phase=='CLEARED','ACK needs a complete actual typed commit and absent journal')
 if action=='ack-confirm':need(attempts.get('ack-begin') is True,'separate reviewed ACK dialog action required')

def verify_ack_control(raw,proof):
 # LocalTaskSession.newIdleJournal emits exactly26 fields. Its omission of the
 # ordinary snapshot's lease flags grants no resource-absence authority.
 need(type(proof) is dict and set(proof)==ACK_PROOF_KEYS,'closed actual production ACK output')
 need(type(raw) is bytes and 0<len(raw)<=65536,'complete bounded active ACK bytes')
 c=decode(raw)
 need(type(c) is dict and set(c)==ACK_IDLE_KEYS,'exact production transactional NEW-IDLE keyset')
 fields(proof,dict(schema='hepta.host-actual-ack-proof.v1',verified=True,phone_operations=0,read_only=True,
  actual_capture_binding_still_required=True,uid=UID,new_idle_sha256=sha(raw)),'full production ACK archive replay')
 need(type(proof['wall_ms']) is int and proof['wall_ms']>0,'actual ACK original wall time')
 for key in ('session_id','transaction_id'):need(type(proof[key]) is str and ID.fullmatch(proof[key]),'actual ACK canonical '+key)
 need(proof['session_id']!=proof['transaction_id'],'ACK transaction differs from new session')
 for key in ('prepare_sha256','ack_sha256','quiescence_sha256','new_idle_sha256','commit_sha256'):
  need(type(proof[key]) is str and H.fullmatch(proof[key]),'complete actual ACK '+key)
 for ck,pk in (('updated_wall_ms','wall_ms'),('session_id','session_id'),('recovery_transaction_id','transaction_id'),
  ('recovery_prepare_sha256','prepare_sha256'),('recovery_ack_sha256','ack_sha256'),('recovery_quiescence_sha256','quiescence_sha256')):
  same(c.get(ck),proof.get(pk),'actual ACK control '+ck)
 fields(c,dict(schema='hepta.local-session.v1',status='acknowledged_new_session_idle',app_uid=UID,
  origin='user_recovery_confirmation',old_native_cleanup='unknown',old_session_disposition='interrupted_not_resumed',
  process_inventory_scope='app_visible_procfs_same_uid',task_id=None,instruction_sha256=None,debug_nonce_sha256=None,
  expected_scope_sha256=None,actual_scope_sha256=None,pending=False,running=False,blocked=False,cleanup_known=True,
  external_model=False,automatic_resume=False,goal_independently_verified=False,
  state='新会话空闲；旧任务中断，原清理状态未知'),'separate new idle state, never resumed old task')
 return c

def recovery_record(raw):
 need(type(raw) is bytes and 0<len(raw)<=65536 and raw.startswith(b'HEPTA-RECOVERY-RECORD-1\n')
  and raw.endswith(b'\n'),'complete bounded production recovery record')
 rows=raw.decode('ascii').splitlines();values={}
 for line in rows[1:]:
  key,eq,value=line.partition('=')
  need(eq and re.fullmatch('[a-z0-9_.]+',key) and re.fullmatch('[ -~]*',value)
   and '=' not in value and key not in values,'canonical unique recovery record fields')
  values[key]=value
 expected=('HEPTA-RECOVERY-RECORD-1\n'+''.join(k+'='+values[k]+'\n' for k in sorted(values))).encode('ascii')
 same(raw,expected,'complete canonical production record bytes');return values

def verify_ack_origin(proof,captured,clear):
 """Join production-verified PREPARE originals to the earlier actual Clear.

 The complete Java verifier has already validated all immutable transaction
 records. This adds the cross-operation byte relation; it grants no new lease
 or fresh-admission fact and never substitutes a proof-shaped dictionary for
 that production replay.
 """
 prefix='session-acknowledgements/'+proof['transaction_id']+'/'
 prep_raw=captured[prefix+'PREPARE.record'];same(sha(prep_raw),proof['prepare_sha256'],'actual captured PREPARE hash')
 prep=recovery_record(prep_raw)
 fields(prep,dict(schema='hepta.recovery-prepare.v1',transaction_id=proof['transaction_id'],
  session_id=proof['session_id'],uid=str(UID),wall_ms=str(proof['wall_ms']),original_count='4'),
  'ACK preserves exact four pre-admitted session originals and no prior pending barrier')
 wanted=clear['original_files']
 same(wanted['control-session.json']['sha256'],clear['archived_current_control_sha256'],'same complete Clear control archive')
 names=('control-session.json','control-session.interrupted.json','control-session.json.bak','control-session.json.new')
 inputs=(wanted['control-session.json'],wanted.get('control-session.interrupted.json'),None,None);joined={}
 for i,(name,want) in enumerate(zip(names,inputs)):
  original=captured[prefix+('original-%03d.bin'%i)];key='original.'+str(i)+'.'
  fields(prep,{key+'name':name,key+'present':'true' if want is not None else 'false',
   key+'bytes':str(want['bytes']) if want is not None else '0',
   key+'sha256':want['sha256'] if want is not None else 'absent'},'ACK original matches successful Clear '+name)
  if want is None:same(original,None,'absent original remains absent '+name)
  else:same(pin(original),want,'full original bytes match Clear '+name)
  joined[name]=None if original is None else pin(original)
 return dict(schema='hepta.885e9c.official118-ack-origin-link.v1',verified=True,
  prepare_sha256=proof['prepare_sha256'],clear_receipt_sha256=clear['receipt_sha256'],originals=joined,
  full_production_transaction_replay_required=True,ordinary_lease_fields_absent_by_schema=True,
  lease_absence_granted=False,original_task_resumed=False,phone_operations=0)

def regular(path,limit=64*1024*1024):
    p=Path(path);need(p.is_absolute() and p.resolve()==p,"absolute unaliased file required")
    a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=limit,"bounded single-link file required")
    raw=p.read_bytes();b=p.lstat()
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(b.st_dev,b.st_ino,b.st_size,b.st_mtime_ns,b.st_ctime_ns),"file changed")
    return raw

def ref(path):
    raw=regular(path,512*1024*1024);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))

def read_ref(row,limit=64*1024*1024):
    need(type(row) is dict and set(row)=={"path","bytes","sha256"} and type(row["bytes"]) is int and H.fullmatch(str(row["sha256"])),"exact immutable reference required")
    raw=regular(row["path"],limit);need(len(raw)==row["bytes"] and sha(raw)==row["sha256"],"immutable reference changed");return raw

def original_identity(control_raw,journal_raw):
    c,j=decode(control_raw),decode(journal_raw)
    need(c.get("schema")=="hepta.local-session.v1" and c.get("status")=="blocked" and c.get("app_uid")==10481
         and ID.fullmatch(str(c.get("task_id"))) and H.fullmatch(str(c.get("instruction_sha256"))),"exact original blocked task required")
    for k,v in {"running":False,"pending":False,"blocked":True,"cleanup_known":False,"background_lease_unreleased":True,
                "web_helper_lease_unreleased":False,"external_model":False,"automatic_resume":False,"steps":0}.items():
        need(type(c.get(k)) is type(v) and c[k]==v,"original control field differs: "+k)
    need(j.get("schema")=="hepta.background-session.v1" and j.get("task_id")==c["task_id"] and j.get("app_uid")==10481
         and j.get("owner_sha256")==c["instruction_sha256"] and UUID.fullmatch(str(j.get("generation")))
         and j.get("state")=="CLEANUP_UNKNOWN" and j.get("profile_launch_attempted") is True
         and j.get("public_own_group_experimental") is True and j.get("public_scope_serialization_grants_authority") is False
         and type(j.get("display_id")) is int and j["display_id"]>1,"exact original retained profile lease required")
    for k in ("profile_target_sha256","public_own_group_scope_sha256","retained_cleanup_token_sha256"):
        need(H.fullmatch(str(j.get(k))),"complete original lease hash required: "+k)
    need(j.get("retained_cleanup_socket")=="hepta-rc-"+j["generation"]
         and j.get("retained_cleanup_key_path")=="session-recovery/retained-cleanup-keys/"+j["generation"]+".json",
         "original retained socket/key identity differs")
    return dict(task_id=c["task_id"],generation=j["generation"],app_uid=10481,owner_sha256=c["instruction_sha256"],
                control_sha256=sha(control_raw),journal_sha256=sha(journal_raw),scope_sha256=j["public_own_group_scope_sha256"],
                target_sha256=j["profile_target_sha256"],token_sha256=j["retained_cleanup_token_sha256"],
                display_id=j["display_id"],boot_count=j["boot_count"],created_elapsed_ms=j["created_elapsed_ms"],
                expires_elapsed_ms=j["expires_elapsed_ms"])

def startup_transition(old_raw,current_raw,latch_raw,archive_raw,path_proof=None):
    old=decode(old_raw);cur=decode(current_raw)
    if current_raw==old_raw:
        need(latch_raw is None and archive_raw is None,"startup transition is incomplete; observe only")
        return "ORIGINAL_BLOCKED"
    need(cur.get("schema")=="hepta.local-session.v1" and cur.get("status")=="interrupted"
         and cur.get("app_uid")==old["app_uid"] and cur.get("task_id")==old["task_id"]
         and cur.get("instruction_sha256")==old["instruction_sha256"] and cur.get("origin")==old["origin"]
         and cur.get("debug_nonce_sha256")==old.get("debug_nonce_sha256"),"startup changed original task identity")
    for k,v in {"pending":False,"running":False,"blocked":True,"cleanup_known":False,"external_model":False,
                "automatic_resume":False,"goal_independently_verified":False,"background_lease_unreleased":True,
                "web_helper_lease_unreleased":False}.items():
        need(cur.get(k) is v,"startup field differs: "+k)
    for k in ("task_authorization_sha256","task_authorization","background_request","expected_scope_sha256","actual_scope_sha256"):
        need(k in cur and cur[k] is None,"startup must not recreate task/controller authority: "+k)
    need(type(cur.get("updated_wall_ms")) is int and cur["updated_wall_ms"]>=old["updated_wall_ms"],"startup time differs")
    common=dict(schema="hepta.session-recovery.v1",decision="blocked_interrupted",reason="prior_activity_or_cleanup_unresolved",
                previous_status="blocked",previous_session_sha256=sha(old_raw),read_error=None,
                interruption_latch="control-session.interrupted.json",interruption_latch_observed=False,
                recovery_pending_barrier_observed=False,automatic_resume=False,native_cleanup_independently_observed=False)
    need(latch_raw is not None,"actual initial interruption latch missing")
    latch=decode(latch_raw)
    need(type(latch) is dict and set(latch)=={"schema","blocked","cleanup_known","automatic_resume","app_uid","created_wall_ms","recovery_reason"},
         "closed initial interruption latch wrapper required")
    need(latch.get("schema")=="hepta.session-interruption-latch.v1" and latch.get("blocked") is True
         and latch.get("cleanup_known") is False and latch.get("automatic_resume") is False
         and type(latch.get("app_uid")) is int and latch["app_uid"]==old["app_uid"],
         "initial interruption latch owner/disposition differs")
    need(type(latch.get("created_wall_ms")) is int
         and old["updated_wall_ms"]<=latch["created_wall_ms"]<=cur["updated_wall_ms"],
         "initial interruption latch creation time differs")
    need(latch.get("recovery_reason")==common,"actual initial interruption latch reason differs")
    need(archive_raw==old_raw,"startup did not preserve complete original control")
    recovery=dict(common,interruption_latch_observed=True,interruption_latch_synced=True)
    records=cur.get("startup_recovery",{}).get("preserved_records")
    need(type(records) is list and len(records)==1 and type(records[0]) is dict,"one actual startup archive record required")
    path=records[0].get("path")
    relative="files/session-recovery/control-session.json."+sha(old_raw)+".json"
    pp.require_for(path_proof,path,relative,archive_raw)
    recovery["preserved_records"]=[dict(original_name="control-session.json",path=path,sha256=sha(old_raw),bytes=len(old_raw))]
    need(cur.get("startup_recovery")==recovery,"startup archive link differs")
    return "INTERRUPTED"

def verify_task_bytes(expected,current):
    need(type(expected) is dict and set(expected)==set(current) and 0<len(expected)<=64,"original task membership changed")
    for n,row in expected.items():
        need(re.fullmatch(r"control-tasks/[0-9a-f]{32}/[A-Za-z0-9_.-]+",n),"task member path differs")
        raw=current[n];need(type(raw) is bytes and len(raw)==row["bytes"] and sha(raw)==row["sha256"],"original task result/receipt changed: "+n)

def verify_originals_replay(replay,identity):
    need(replay.get("schema")=="hepta.host-business-originals-replay.v1" and replay.get("verified") is True
         and replay.get("read_only") is True and replay.get("phone_operations")==0
         and replay.get("current_absence_claimed") is False,"actual typed original replay missing")
    for k in ("task_id","generation","owner_sha256","journal_sha256"):
        need(replay.get(k)==identity[k],"typed original identity differs: "+k)
    for k in ("originals_map_sha256","archive_sha256","manifest_sha256"):
        need(H.fullmatch(str(replay.get(k))),"typed original digest missing")
    rows=replay.get("original_files")
    need(type(rows) is list and rows and len({r["path"] for r in rows})==len(rows),"typed original membership differs")
    return {r["path"]:dict(bytes=r["bytes"],sha256=r["sha256"]) for r in rows}

def verify_maintenance_entry(entry,identity,replay,expected_old_apk,code_sha):
    verify_originals_replay(replay,identity)
    need(entry.get("schema")=="hepta.retained-preparation-entry.v1" and entry.get("mode")=="cleanup"
         and entry.get("ok") is True,"actual maintenance cleanup response required")
    for k in ("task_id","generation","journal_sha256","app_uid"):
        need(entry.get(k)==identity[k],"maintenance identity differs: "+k)
    need(entry.get("installed_apk_sha256")==expected_old_apk and entry.get("code_sha256")==code_sha
         and entry.get("originals_sha256")==replay["originals_map_sha256"]
         and entry.get("recorded_owned_identity")==replay["recorded_owned_identity"],"maintenance input/code binding differs")
    for k,v in {"model_generation":None,"native_session_allocated":False,"model_requests":0,"original_task_members":8,
                "cleanup_known":False,"automatic_retry":False,"lease_retired":False,"control_session_acknowledged":False,
                "business_resumed":False,"original_result_rewritten":False,"independent_current_absence_still_required":True,
                "request_bytes_attempted":True,"claim_created":True,"retained_broker_interval_verified":True}.items():
        need(type(entry.get(k)) is type(v) and entry.get(k)==v,"maintenance disposition differs: "+k)
    need(UUID.fullmatch(str(entry.get("request_id"))) and H.fullmatch(str(entry.get("receipt_sha256"))),"maintenance receipt identity missing")
    # FilesRoot is established by the actual verified Entry. This checks its closed layout only.
    # Runtime admission separately joins each recorded path to the actual run-as inode and bytes.
    claim=pp.route(entry.get("claim_path"),"files/session-recovery/retained-cleanup-claims/"+identity["generation"]+".json")
    receipt=pp.route(entry.get("receipt_path"),"files/session-recovery/retained-cleanup-"+entry["request_id"]+"/receipt.json")
    need(claim["files_root"]==receipt["files_root"],"one maintenance FilesRoot required")

def verify_retained_client(entry,claim_raw,request_raw,receipt_raw,replay,identity):
    claim,request,receipt=map(decode,(claim_raw,request_raw,receipt_raw))
    need(sha(receipt_raw)==entry["receipt_sha256"],"actual retained client receipt differs from maintenance entry")
    expected=dict(schema="hepta.retained-profile-cleanup-claim.v1",task_id=identity["task_id"],generation=identity["generation"],
                  scope_sha256=identity["scope_sha256"],token_sha256=identity["token_sha256"],
                  journal_sha256=identity["journal_sha256"],request_id=entry["request_id"],request_record_sha256=sha(request_raw))
    need(claim==expected,"complete persisted retained claim differs")
    need(request.get("schema")=="hepta.retained-profile-cleanup-request.v1"
         and request.get("token_sha256")==identity["token_sha256"] and request.get("journal_sha256")==identity["journal_sha256"]
         and request.get("originals_sha256")==replay["archive_sha256"]
         and request.get("manifest_sha256")==replay["manifest_sha256"],"retained request archive hashes differ")
    for k in ("secret_archived","business_resumed","original_result_rewritten"):
        need(request.get(k) is False,"retained request scope differs: "+k)
    need(H.fullmatch(str(request.get("request_bytes_sha256"))),"retained wire hash missing")
    wire=request.get("request")
    need(type(wire) is dict and set(wire)=={"request_id","generation","task_id","display_scope_sha256","profile_target_sha256",
                                         "started_elapsed_ms","deadline_elapsed_ms"},"closed redacted retained wire evidence required")
    for k,v in {"request_id":entry["request_id"],"generation":identity["generation"],"task_id":identity["task_id"],
                "display_scope_sha256":identity["scope_sha256"],"profile_target_sha256":identity["target_sha256"]}.items():
        need(wire[k]==v,"retained wire original identity differs: "+k)
    need(type(wire["started_elapsed_ms"]) is int and type(wire["deadline_elapsed_ms"]) is int
         and wire["started_elapsed_ms"]>identity["expires_elapsed_ms"]+2000
         and 0<wire["deadline_elapsed_ms"]-wire["started_elapsed_ms"]<=10000,"original one-claim cleanup interval differs")

    need(receipt.get("schema")=="hepta.retained-profile-cleanup-client.v1"
         and receipt.get("request_id")==entry["request_id"] and receipt.get("task_id")==identity["task_id"]
         and receipt.get("generation")==identity["generation"] and receipt.get("journal_sha256")==identity["journal_sha256"]
         and receipt.get("socket_peer_uid")==0 and type(receipt.get("socket_peer_pid")) is int and receipt["socket_peer_pid"]>0,
         "retained authenticated peer identity differs")
    for k,v in {"request_bytes_attempted":True,"request_replayed":False,"failure":None,"original_result_rewritten":False,
                "independent_current_absence_still_required":True,"lease_retired":False,"control_session_acknowledged":False}.items():
        need(type(receipt.get(k)) is type(v) and receipt.get(k)==v,"retained client outcome differs: "+k)
    response=receipt.get("response")
    need(type(response) is dict and response.get("schema")=="hepta.retained-profile-cleanup-attempt.v1"
         and response.get("request")==request.get("request"),"retained response/request mismatch")
    for k,v in {"claimed":True,"entered":True,"finished":True,"current_absence_verified":True,"failure":None,
                "business_admission_restored":False,"business_deadline_extended":False,"old_failure_rewritten":False,"request_replayed":False}.items():
        need(type(response.get(k)) is type(v) and response.get(k)==v,"retained broker outcome differs: "+k)
    interval=response.get("interval")
    need(type(interval) is dict and interval.get("schema")=="hepta.retained-profile-cleanup-interval.v2"
         and interval.get("generation")==identity["generation"] and interval.get("target_sha256")==identity["target_sha256"],
         "retained interval owner differs")
    for k in ("root_task_id","leaf_task_id","display_id"):
        need(type(interval.get(k)) is int and interval[k]==replay["owned_ids"][k],"retained interval task/display differs: "+k)
    for k,v in {"current_tasks_absent":True,"current_display_absent":True,"outside_nonphysical_tasks_unchanged":True,
                "physical_history_frozen":False,"physical_device_identity_verified":True,"physical_owned_exclusion_verified":True,
                "detached_recent_task_removal_supported":False,
                "business_admission_restored":False,"old_failure_rewritten":False}.items():
        need(interval.get(k) is v,"retained interval field differs: "+k)
    need("outside_live_tasks_unchanged" not in interval and type(interval.get("maximum_census_to_effect_age_ms")) is int
         and interval["maximum_census_to_effect_age_ms"]==1500,"current coexistence interval cannot freeze physical history")
    history=interval.get("fresh_cleanup_history")
    need(type(history) is dict and history.get("schema")=="hepta.retained-profile-fresh-history.v2"
         and history.get("target_sha256")==interval["target_sha256"] and history.get("display_id")==interval["display_id"]
         and history.get("nonphysical_history_preserved") is True and history.get("physical_history_frozen") is False
         and history.get("original_history_reset") is False and history.get("serialized_task_ids_grant_authority") is False
         and type(history.get("samples")) is int and history["samples"]>=2
         and H.fullmatch(str(history.get("protected_history_sha256")))
         and history.get("protected_history_sha256")==history.get("current_protected_history_sha256")
         and history.get("owned_task_ids")==[interval["root_task_id"],interval["leaf_task_id"]],
         "current production protected-history contract differs")
    need(type(response.get("finished_elapsed_ms")) is int and type(receipt.get("finished_elapsed_ms")) is int
         and wire["started_elapsed_ms"]<=response["finished_elapsed_ms"]<wire["deadline_elapsed_ms"]
         and response["finished_elapsed_ms"]<=receipt["finished_elapsed_ms"],"retained completion clock differs")
    return dict(owned_ids=replay["owned_ids"],old_broker_pid=receipt["socket_peer_pid"])

def relative_original(row,expected_name,raw):
    need(expected_name in ("manifest.json","originals.bin") and type(row) is dict
         and set(row)=={"file","bytes","sha256"} and row["file"]==expected_name,
         "closed producer-relative Clear original reference required")
    need(type(raw) is bytes and type(row["bytes"]) is int and row["bytes"]==len(raw)
         and type(row["sha256"]) is str and H.fullmatch(row["sha256"]) and row["sha256"]==sha(raw),
         "complete producer-relative Clear original bytes differ")
    return expected_name

def verify_clear_receipt(commit_raw,replay,identity):
    value=decode(commit_raw);verify_originals_replay(replay,identity)
    need(replay.get("typed_historical_business_receipt_verified") is True,"production typed Clear proof not verified")
    for k in ("task_id","generation","journal_sha256"):
        need(value.get(k)==identity[k],"Clear original identity differs: "+k)
    kind=clear_kind(value);live=kind=="business-live-absence-"
    need(type(replay.get("live_only")) is bool and replay["live_only"] is live
         and (not live or replay.get("typed_historical_live_receipt_verified") is True),"actual current typed receipt mode differs")
    need(value.get("schema")==("hepta.public-profile-business-live-absence-commit.v1" if live else "hepta.public-profile-business-absence-commit.v1")
         and value.get("source")=="owned_readonly_process_then_private_durable_business_receipt"
         and value.get("request_id")==replay.get("request_id")
         and value.get("originals_sha256")==replay["originals_map_sha256"]
         and value.get("manifest_sha256")==replay["manifest_sha256"],"Clear persisted source/hash binding differs")
    for k,v in {"business_steps":0,"model_requests":0,"automatic_resume":False,"rewrites_original_task_result":False,
                "acknowledges_control_session":False,"broker_release_response":False}.items():
        need(type(value.get(k)) is type(v) and value.get(k)==v,"Clear disposition differs: "+k)
    return value

def clear_kind(value):
    schema=value.get("schema")
    need(schema in ("hepta.public-profile-business-absence-commit.v1","hepta.public-profile-business-live-absence-commit.v1"),
         "unknown typed Clear receipt producer")
    return "business-live-absence-" if schema=="hepta.public-profile-business-live-absence-commit.v1" else "business-absence-"

def verify_migrated_clear(commit_raw,manifest_raw,replay,binding):
    """Full118 App receipt, with original115 task/origin bytes and dynamic 10/12 input set."""
    value=verify_clear_receipt(commit_raw,replay,binding['identity']);manifest=decode(manifest_raw)
    need(replay.get('live_only') is False and value.get('schema')=='hepta.public-profile-business-absence-commit.v1',
         'this reconciliation requires full independent absence, not live-only retirement')
    proof=value.get('proof');need(type(proof) is dict,'complete production proof required')
    need(manifest.get('current_controller')==binding['current_controller']
         and proof.get('current_controller')==binding['current_controller'],
         'current118 controller cannot be substituted with historical115 identity')
    need(proof.get('schema')=='hepta.public-profile-pre-native-permission-exit-absence.v1'
         and proof.get('source')=='fresh_public_profile_absence_after_retained_preparation_permission_exit'
         and proof.get('recorded_owned_identity')==binding['_recorded_owned_identity'],
         'distinct typed original permission-exit identity must survive full receipt replay')
    rows=verify_originals_replay(replay,binding['identity'])
    expected={p:dict(bytes=r['bytes'],sha256=r['sha256']) for p,r in binding['task_files'].items()}
    expected['background-session.active.json']=dict(bytes=binding['old_journal']['bytes'],sha256=binding['old_journal']['sha256'])
    old=read_ref(binding['old_control']);origin=manifest.get('origin_summary')
    if origin=='control-session.json':
        expected[origin]=dict(bytes=len(old),sha256=sha(old))
        need(rows==expected,'blocked full proof must bind the complete original ten members')
    else:
        archived='session-recovery/control-session.json.'+sha(old)+'.json'
        need(origin==archived,'startup proof must name the exact archived original')
        expected[archived]=dict(bytes=len(old),sha256=sha(old))
        need(set(rows)==set(expected)|{'control-session.json','control-session.interrupted.json'},
             'complete startup proof requires current control, original archive and actual interruption latch: twelve members')
        need(all(rows[p]==v for p,v in expected.items()),'startup proof changed original task, journal or archived control')
    return value

def reconcile_admission(binding,claim_raw,retained):
    """A proven old claim selects production's no-key/no-socket existing-claim branch."""
    need(binding.get('_post_maintenance_verified') is True and claim_raw is not None
         and type(retained) is dict and retained.get('client_success') is True,
         'complete separately verified retained cleanup and original durable claim required')
    expected=binding['maintenance_evidence']
    need(claim_raw==read_ref(expected['claim.json']),'the original successful retained claim changed')
    for key,leaf in (('claim','claim.json'),('request','request.json'),('receipt','receipt.json'),
                     ('manifest','manifest.json'),('originals','originals.bin')):
        need(read_ref(retained[key])==read_ref(expected[leaf]),'current retained evidence differs from reviewed actual cleanup: '+leaf)
    need(retained.get('claim_never_replayed') is True and retained.get('broker_response_is_current_absence_proof') is False,
         'retained response is neither a new request nor a full absence receipt')
    return dict(schema='hepta.885e9c.official118-reconcile-origin.v1',
        maintenance_preflight=binding['maintenance_preflight'],maintenance_cleanup=binding['maintenance_cleanup'],
        independent_absence=binding['independent_absence'],installed118=binding['cfg']['installed118'],
        original_outer40=binding['origin']['original_host_state'],
        retained_claim_sha256=sha(claim_raw),new_retained_request_authorized=False,
        original_clear_attempt_reset=False,requires_fresh_app_full_absence_and_journal_CAS=True)

def processes(raw):
 need(type(raw) is bytes and raw.endswith(b'\n') and b'\0' not in raw,'complete process stream')
 lines=raw.decode('utf-8').splitlines();head=lines[0].split() if lines else []
 need(head in (['PID','UID','PPID','ARGS'],['UID','PID','PPID','ARGS']),'complete typed process header')
 values={}
 for line in lines[1:]:
  parts=line.split(None,3)
  need(len(parts)==4 and all(re.fullmatch('[0-9]+',v) for v in parts[:3]) and parts[3],'one complete process row')
  pid=int(parts[head.index('PID')]);uid=int(parts[head.index('UID')]);parent=int(parts[2])
  need(pid>0 and pid not in values,'unique process PID')
  values[pid]=dict(pid=pid,uid=uid,ppid=parent,args=parts[3])
 need(values,'nonempty process census');return values

def require_resources(o,old_state,state,recent,physical,ps,sockets,helper):
 """Full original absence rules plus one separately bracketed owned UI helper.

 The raw process stream is never filtered. An exception applies only to the
 exact new outer PID/UID/full argv, already checked with helper_identity before
 and after the stream. No business/model/checker process is excepted.
 """
 same((old_state['outer_task_observation']['task_id'],old_state['display_id'],old_state['generation']),
  (2572,40,OLD_OUTER),'actual original outer')
 for section in ('live_tasks','internal','hidden','visible'):
  need(all(row.get('task_id') not in OLD_TASKS and row.get('parent_task_id') not in OLD_TASKS
   for row in recent[section].values()),'old task or child still present; numeric task reuse is unknown')
 need(all(row['display_id'] not in OLD_DISPLAYS for row in recent['live_tasks'].values()),'old display still has live task')
 need(not OLD_DISPLAYS&{int(k) for k in physical['power']['displays']},'old physical resources not absent')
 values=processes(ps);allowed=[]
 forbidden=tuple(o.BUSY)+('org.trillionnium.hepta.background.BackgroundDisplayBroker',
  'org.trillionnium.hepta.background.PublicProfileBusinessRecoveryMain','org.trillionnium.hepta.local.PublicProfileRetainedPreparationCleanupMain',
  'libhepta_mobi047_runner.so','hepta-bg-'+GEN,'hepta-rc-'+GEN,OLD_OUTER)
 for row in values.values():
  need(not any(token in row['args'] for token in forbidden),'owned model/broker/checker remains')
  if row['uid']==UID:same(row['args'],PKG,'only the ordinary App main process under its UID')
  if o.MAINCLASS in row['args']:
   need(helper is not None and row['pid']==state.get('pid')==helper['pid'] and row['uid']==helper['uid']==0,
    'only the exact independently bracketed new outer helper')
   need(row['args'] in ('app_process /system/bin '+o.MAINCLASS+' '+state['remote'],
                        '/system/bin/app_process /system/bin '+o.MAINCLASS+' '+state['remote']),
    'complete fixed helper argv, not a substring or filtered PID')
   same(helper,state['helper_process_identity'],'original new helper epoch and complete NUL argv hash')
   allowed.append(row['pid'])
 if helper is not None:same(allowed,[helper['pid']],'one full process row for the bracketed helper')
 need(type(sockets) is bytes and sockets.endswith(b'\n'),'complete UNIX socket stream')
 lines=sockets.decode('utf-8').splitlines()
 need(lines and re.fullmatch(r'Num\s+RefCount\s+Protocol\s+Flags\s+Type\s+St\s+Inode\s+Path\s*',lines[0]),'complete UNIX socket header')
 for line in lines[1:]:
  parts=line.split();need(7<=len(parts)<=8 and re.fullmatch('[0-9A-Fa-f]+:',parts[0])
   and all(re.fullmatch('[0-9A-Fa-f]+',x) for x in parts[1:6]) and re.fullmatch('[0-9]+',parts[6]),'full typed UNIX socket row')
  if len(parts)==8:need(not re.fullmatch(r'hepta-(?:bg|rc)-[0-9a-f-]+',parts[7].lstrip('@')),'old broker socket remains')
 return dict(schema='hepta.885e9c.official118-old-resource-absence.v1',original_task_ids=sorted(OLD_TASKS),
  original_display_ids=sorted(OLD_DISPLAYS),old_resources_absent=True,original_broker_socket_absent=True,original_retained_socket_absent=True,
  complete_process_rows=len(values),new_owned_outer_helper=copy.deepcopy(helper),process_stream_filtered=False,
  physical_history_frozen=False,unrelated_physical_presentations_allowed=True,numeric_pid_absence_claimed=False,
  journal_retired_proven=False,business_qualified=False)
