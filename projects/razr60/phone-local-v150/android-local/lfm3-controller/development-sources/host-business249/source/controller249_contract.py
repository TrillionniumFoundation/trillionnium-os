"""Bind a new 249 installation and preserved real247 recovery history.

HOST-only saved evidence checks. Current phone admission remains in the original
ordinary/General controller; saved recovery never supplies current authority.
"""
import copy,hashlib,json,os,re,stat,sys
from pathlib import Path
sys.dont_write_bytecode=True
VERSION_CODE=249
VERSION_NAME='0.249.0-geniex013-bg-actions'
BUNDLE_ROOT=Path('/home/qq/hepta-2817368e-ordinary249-r1')
PINS=json.loads('{"bundle":{"path":"/home/qq/hepta-2817368e-ordinary249-r1/BINDING.json","bytes":3522,"sha256":"4feae90bfbbae8749917d098c8c06ff4ec90948a740d7ac20de99294db28d2b1"},"installation":{"path":"/home/qq/hepta-2817368e-install249-v1/RESULT.json","bytes":1588,"sha256":"dffd3b5d3aa7cb07bd30aa0a8426881d4c98d0fea5c33c51ee2f4d5b397a93e7"},"installed_observation":{"path":"/home/qq/hepta-2817368e-install249-v1/INSTALLED-CURRENT.json","bytes":375,"sha256":"07a39960e32cb3040263310844b636b3e06da566414ff407de4b4cb834942554"},"completion":{"path":"/home/qq/hepta-2817368e-calculator247-recovery-completion-v1/COMPLETION.json","bytes":15848,"sha256":"5eb12fd6b5f0232dc5e4e555a2b52665531d003494defa448a5a8ee7208f6a03"}}')

def need(value,why):
 if not value:raise ValueError(why)


def sha(raw):return hashlib.sha256(raw).hexdigest()


def digest(value):
 need(type(value)is str and re.fullmatch("[0-9a-f]{64}",value),"explicit nonempty actual SHA256 required")
 return value


def obj(raw):
 def pairs(rows):
  out={}
  for k,v in rows:
   need(k not in out,"duplicate JSON key");out[k]=v
  return out
 value=json.loads(raw.decode("utf-8","strict"),object_pairs_hook=pairs,
  parse_constant=lambda q:(_ for _ in ()).throw(ValueError("nonfinite JSON")))
 need(type(value)is dict,"object required");return value


def encode(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+"\n").encode()


def regular(path,maximum=32*1024*1024):
 p=Path(path);a=p.lstat()
 need(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=maximum,
  "canonical bounded single-link file required")
 raw=p.read_bytes();b=p.lstat()
 need(len(raw)==a.st_size and all(getattr(a,k)==getattr(b,k) for k in
  ("st_dev","st_ino","st_size","st_mtime_ns","st_ctime_ns")),"HOST file changed during read")
 return raw


def reference(path,maximum=32*1024*1024):
 raw=regular(path,maximum);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))


def read(row,maximum=32*1024*1024):
 need(type(row)is dict and set(row)=={"path","bytes","sha256"},"exact file ref required")
 digest(row["sha256"]);need(type(row["bytes"])is int and 0<=row["bytes"]<=maximum,"bounded exact byte count required")
 raw=regular(row["path"],maximum);need(len(raw)==row["bytes"] and sha(raw)==row["sha256"],"HOST reference changed");return raw


def read_pinned(path,expected,maximum=32*1024*1024):
 digest(expected);ref=reference(path,maximum);need(ref["sha256"]==expected,"explicit actual file SHA differs")
 return obj(read(ref,maximum)),ref


def put(path,value,raw=False):
 with Path(path).open("xb") as f:f.write(value if raw else encode(value));f.flush();os.fsync(f.fileno())


def safe_relative(value):
 need(type(value)is str and len(value)<=4096 and not value.startswith("/")
  and all(re.fullmatch("[A-Za-z0-9._-]+",q) and q not in (".","..") for q in value.split("/")),
  "canonical bounded relative path required");return value


_RECOVERY247=None
_PREVIOUS247_CONTROLLER=dict(path='/home/qq/hepta-2817368e-business247-r2/source/controller247_contract.py',bytes=28655,sha256='21589a601165855805312e071313abeb908842d75608f0c95eaa3da4bc92cf94')
def historical_recovery():
    """Verify the actual247 closed failure; saved evidence grants no phone authority."""
    global _RECOVERY247
    previous_raw=read(_PREVIOUS247_CONTROLLER)
    completed=obj(read(PINS['completion']))
    if _RECOVERY247 is not None:return _RECOVERY247
    import importlib.util
    spec=importlib.util.spec_from_file_location('_hepta_actual247_historical_controller',_PREVIOUS247_CONTROLLER['path'])
    old=importlib.util.module_from_spec(spec)
    spec.loader.exec_module(old)
    need(read(_PREVIOUS247_CONTROLLER)==previous_raw,'historical247 verifier changed')
    prior=old.verified_context()
    need(completed.get('schema')=='hepta.calculator247.final-recovery-completion.v1'
        and completed.get('status')=='original_scope_closed_business_failed'
        and completed.get('original_business_passed') is False
        and completed.get('original_failure_rewritten') is False
        and completed.get('no_business_success_from_recovery') is True
        and completed.get('automatic_resume') is False
        and completed.get('grants_future_action_authority') is False,'actual failed Calculator247 recovery required')
    raw={key:read(row) for key,row in completed['source_evidence'].items()}
    need(len(raw)==45,'complete original247 recovery set required')
    def value(key):return obj(raw[key])
    installed=completed['installed_current']
    need(installed==prior['installed']==value('installed247_current')
        and installed['version_code']==247 and installed['version_name']=='0.247.0-geniex013-bg-actions',
        'actual recovered247 installation differs')
    app=value('native560_archive-RESULT');proof=value('native560_archive-absence-proof')
    need(app==completed['final_native_receipt'] and app.get('schema')=='hepta.general-app-checker-client.v1'
        and app.get('exit_observed') is True and app.get('exit_code')==0 and app.get('stdout_eof') is True
        and app.get('stdout_overflow') is False and app.get('stdout_read_failed') is False
        and app.get('current_absence_verified') is True and app.get('journal_retired') is True
        and value('native560_archive-checker-output')==proof
        and sha(raw['native560_archive-checker-output'])==app['stdout_sha256']
        and raw['native559_archive-original-journal']==raw['native560_archive-original-journal']
        and sha(raw['native560_archive-original-journal'])==app['journal_sha256']==proof['journal_sha256']==completed['original_journal_sha256'],
        'actual native247 absence originals differ')
    before=dict(app);before['journal_retired']=False
    need(value('native560_archive-before-retire')==before
        and proof.get('schema')=='hepta.general-app-current-absence.v2'
        and proof.get('request_id')==app['request_id']==completed['final_absence_request_id']
        and proof.get('task_id')==completed['task_id']=='0b8ee7ba1d4a489bb25256b1509689ca'
        and proof.get('generation')==completed['generation']=='59060d88-6adb-4738-91c8-eede028f90dd'
        and proof.get('owner_uid')==installed['uid'] and proof.get('current_absence_verified') is True
        and proof.get('cleanup_known') is True and proof.get('historical_cleanup_rewritten') is False
        and proof.get('automatic_resume') is False and proof.get('grants_action_authority') is False
        and proof.get('physical_device_identity_unchanged') is True,'finite247 absence scope differs')
    controller=proof['current_controller'];signed=prior['signed'];bundle=prior['bundle']
    need(controller.get('package')=='org.trillionnium.hepta.local' and controller.get('user_id')==0
        and controller.get('uid')==installed['uid'] and controller.get('version_code')==247
        and controller.get('source_path')==installed['apk_path'] and controller.get('source_sha256')==installed['apk_sha256']
        and controller.get('source_bytes')==bundle['target_apk']['bytes']
        and controller.get('signer_sha256')==[signed['certificate_sha256']],'absence controller identity differs')
    need(proof['request_started_elapsed_ms']<=proof['before']['started_elapsed_ms']<=proof['before']['finished_elapsed_ms']
        <proof['after']['started_elapsed_ms']<=proof['after']['finished_elapsed_ms']<=proof['finished_elapsed_ms']<proof['deadline_elapsed_ms'],
        'two complete ordered absence samples required')
    for phase in ('before','after'):
        q=proof[phase]
        need(q.get('model_workers_absent') is True and q.get('model_task_id')==completed['task_id']
            and q['processes'].get('complete') is True and q['processes'].get('old_creator_absent') is True
            and q['displays'].get('complete') is True and q['displays'].get('include_disabled') is True
            and q['displays'].get('exact_name_absent') is True and q['displays'].get('recorded_id_absent') is True
            and q['live'].get('complete') is True and q['live'].get('target_task_ids')==[]
            and q['live'].get('recorded_display_empty') is True
            and not {3319,1000133}.intersection(q['live']['all_task_ids'])
            and q['recents'].get('complete') is True and q['recents'].get('target_absent') is True
            and q['recents'].get('foreign_dormant_history_preserved') is True,
            'original task, display, worker or foreign history absence differs')
    for display in (557,559,560):
        key='controller'+str(display)+'_release';release=value(key);state=value(key+'_state')
        need(completed['controller_releases'][str(display)]==completed['source_evidence'][key]
            and release.get('passed') is True and release.get('command')=='release'
            and release.get('installed_current')==installed and release.get('owned_release_verified') is True
            and release.get('app_cleanup_claimed') is False and release.get('other_tasks_modified') is False
            and state.get('released') is True and state.get('display_id')==display
            and state.get('physical_change_latched') is False and read(release['state'])==raw[key+'_state'],
            'actual controller247 release differs')
    skip=value('native560_archive-cleanup-attempt');attempt=value('native559_archive-cleanup-attempt')
    claim=value('native559_retained-claim')
    need(skip==completed['final_cleanup_attempt'] and skip.get('prior_claim_preserved') is True
        and skip.get('request_bytes_attempted') is False and skip.get('request_replayed') is False
        and skip.get('consumed_request_id')==attempt.get('request_id')==claim.get('request_id')==completed['native_cleanup_request_id']
        and attempt.get('request_bytes_attempted') is True and attempt.get('request_replayed') is False
        and attempt.get('root_peer_authenticated') is True and attempt.get('peer_pid')==5852
        and attempt.get('response',{}).get('failure')=='PHYSICAL_RETIRED_CURRENT_JOIN_REQUIRED'
        and raw['native559_retained-claim']==raw['native560_retained-claim']
        and claim['request_record_sha256']==sha(raw['native559_archive-cleanup-request'])
        and completed.get('native_cleanup_claim_count')==1 and completed.get('native_cleanup_claim_replayed') is False,
        'consumed one-shot claim or original failure changed')
    recovery=value('bounded_system_recovery')
    need(recovery.get('status')=='owned_resources_absence_verified'
        and recovery.get('terminated_only_pid')==5852 and recovery.get('signal')=='SIGTERM'
        and recovery.get('task_removals')==0 and recovery.get('fresh_absence_samples')==2
        and all(recovery.get(k) is True for k in ('root3319_absent','leaf1000133_absent','display558_absent',
            'physical_task_identities_and_focus_unchanged','nonowned_recents_preserved','journal_unchanged'))
        and recovery.get('native_claim_replayed') is False and recovery.get('original_business_success') is False
        and recovery['physical_before']==recovery['physical_after'],'actual bounded system recovery differs')
    idle=value('final_idle_readonly_probe')
    need(completed['final_idle_probe_ref']==completed['source_evidence']['final_idle_readonly_probe']
        and idle.get('phone_serial')==installed['serial'] and idle.get('phone_boot')==installed['phone_boot']
        and idle.get('installed_apk_sha256')==installed['apk_sha256'] and idle.get('actual_app_uid')==installed['uid']
        and idle.get('phone_inputs')==0 and idle.get('phone_mutations')==0 and idle.get('model_loaded') is False
        and raw['final_idle_journal']==b'ABSENT' and value('final_idle_runtime')==completed['runtime_unchanged']==value('native560_runtime')
        and value('final_idle_control')==value('native560_control')
        and value('original_business_terminal').get('goal_verified') is False
        and all(completed.get(k) is True for k in ('current_absence_verified','journal_retired_by_app',
            'all_original_controllers_released','physical_task_identities_and_focus_unchanged','nonowned_recents_preserved')),
        'actual final247 idle or failed business was changed')
    _RECOVERY247=dict(installed=copy.deepcopy(installed),completion=completed,signed=signed,bundle=bundle,
        phone_operations=0,model_executions=0,fresh_phone_readiness_claimed=False)
    return _RECOVERY247

_VERIFIED=None

def verified_context():
    """Separate saved247 recovery from real249 installation; no current action authority."""
    global _VERIFIED
    need(type(PINS)is dict and set(PINS)=={'bundle','installation','completion','installed_observation'}
         and type(VERSION_NAME)is str,'249 product binding has not been published')
    for row in PINS.values():read(row)
    if _VERIFIED is not None:return _VERIFIED
    history=historical_recovery()
    need(history['completion']==obj(read(PINS['completion'])),'preserve exact newer historical247 completion')
    bundle=obj(read(PINS['bundle']));installation=obj(read(PINS['installation']))
    signed=obj(read(bundle['signed_result']));installed=obj(read(PINS['installed_observation']))
    need(signed.get('passed') is True and signed.get('signed') is True
         and signed.get('qualified_inputs_unchanged') is True
         and signed.get('signed_payload_equals_qualified_unsigned') is True
         and signed.get('version_code')==VERSION_CODE and signed.get('version_name')==VERSION_NAME
         and signed['actual_signed_apk']==bundle['target_apk']
         and signed['build_result']==bundle['build_result']
         and signed['source_manifest']==bundle['source_manifest'],'actual signed249 product differs')
    read(signed['actual_signed_apk'],64*1024*1024)
    read(signed['build_result']);read(signed['source_manifest'])
    need(set(installed)=={'serial','phone_boot','apk_sha256','uid','apk_path','version_code','version_name'}
         and installed['version_code']==VERSION_CODE and installed['version_name']==VERSION_NAME
         and installed['apk_sha256']==bundle['target_apk']['sha256']
         and installation.get('status')=='installed249_preserving_data_verified'
         and installation.get('installed_version_code')==VERSION_CODE
         and installation.get('installed_version_name')==VERSION_NAME
         and installation.get('installed_apk_sha256')==installed['apk_sha256']
         and installation.get('installed_apk_path')==installed['apk_path']
         and installation.get('certificate_sha256')==signed['certificate_sha256']
         and signed['certificate_sha256']==history['signed']['certificate_sha256'],
         'actual249 installation/readback tuple or same signer differs')
    for key in ('runtime_config_unchanged','general_journal_unchanged','model_inventory_unchanged',
                'physical_task_identities_and_focus_unchanged'):
        need(installation.get(key) is True,'actual249 preserving-data installation differs: '+key)
    need(all(installed[key]==history['installed'][key] for key in ('serial','phone_boot','uid')),
         'device/boot/owner changed after saved recovery; require current evidence review')
    need(bundle['installation']==PINS['installation'],'ordinary249 bundle installation differs')
    _VERIFIED=dict(installed=copy.deepcopy(installed),completion=history['completion'],
        signed=signed,bundle=bundle,historical_recovery_version=247,current_product_version=249,
        phone_operations=0,model_executions=0,fresh_phone_readiness_claimed=False,
        recovery_after249_install_claimed=False)
    return _VERIFIED


def load_bundle(path,expected_sha,verify_sources=True):
    value,row=read_pinned(path,expected_sha)
    need(row==PINS['bundle'] and Path(path)==BUNDLE_ROOT/'BINDING.json'
         and value.get('schema')=='hepta249.ordinary-bundle.v1'
         and value.get('root')==str(BUNDLE_ROOT) and value.get('bound_once') is True
         and value.get('phone_operations')==0,'exact published ordinary249 UI bundle required')
    for key in ('installed_claimed','normal_idle_claimed','business_admitted','automatic_retry'):
        need(value.get(key) is False,'bundle publication cannot claim current phone readiness: '+key)
    need(value.get('normal_app_recovery_after_update_completed') is False
         and value.get('recovery_evidence') is None
         and value.get('installation')==PINS['installation'],
         'preserve the original pre-recovery bundle; completion is a separate original')
    expected={'source/ordinary_task_driver.py','source/ordinary_activation_consumer.py',
              'source/main_scroll_predicate.py','source/protocol/fresh_observation.py',
              'source/protocol/owned_session.py','source/protocol/physical_power.py',
              'source/protocol/policy_transport.py','source/protocol/ui_common.py'}
    need(set(value['sources'])==expected,'complete original eight-module ordinary249 bundle required')
    for name,pin in value['sources'].items():
        safe_relative(name);body=regular(BUNDLE_ROOT/name,1024*1024)
        need(pin==dict(bytes=len(body),sha256=sha(body)),'ordinary249 module changed: '+name)
    read(value['publisher']);read(value['helper'])
    context=verified_context()
    need(value==context['bundle']
         and value['product']==dict(version_code=VERSION_CODE,version_name=VERSION_NAME,
                                    apk_sha256=context['installed']['apk_sha256']),
         'ordinary249 product differs from its actual installation')
    return value


def load_install(path,expected_sha,bundle):
    actual,row=read_pinned(path,expected_sha)
    need(row==PINS['installation']==bundle['installation'],'exact actual249 installation required')
    context=verified_context()
    return actual,copy.deepcopy(context['installed']),None


def load_recovery_completion(path,expected_sha,bundle,install_ref):
    actual,row=read_pinned(path,expected_sha)
    need(row==PINS['completion'] and install_ref==PINS['installation']==bundle['installation'],
         'exact historical247 recovery plus separate actual249 installation required')
    context=verified_context()
    need(actual==context['completion'],'historical247 recovery completion changed')
    return copy.deepcopy(actual)
