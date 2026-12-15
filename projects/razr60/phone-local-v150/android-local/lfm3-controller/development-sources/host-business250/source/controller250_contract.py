"""Bind a new 250 installation and preserved real249 recovery history.

HOST-only saved evidence checks. Current phone admission remains in the original
ordinary/General controller; saved recovery never supplies current authority.
"""
import copy,hashlib,json,os,re,stat,sys
from pathlib import Path
sys.dont_write_bytecode=True
VERSION_CODE=250
VERSION_NAME='0.250.0-geniex013-bg-actions'
BUNDLE_ROOT=Path('/home/qq/hepta-2817368e-ordinary250-r1')
PINS=json.loads('{"bundle":{"path":"/home/qq/hepta-2817368e-ordinary250-r1/BINDING.json","bytes":3522,"sha256":"0b55c338db4db49f9ea7d127f58065dcb7a6b28e26c0bbdfbd4122fc1a313255"},"installation":{"path":"/home/qq/hepta-2817368e-install250-v1/RESULT.json","bytes":1588,"sha256":"5d459cdbb40d55a9571f39bb3231ba0e298fabbcebe48610e149a79ac410990b"},"installed_observation":{"path":"/home/qq/hepta-2817368e-install250-v1/INSTALLED-CURRENT.json","bytes":375,"sha256":"8391e8412dbfbccd20b9897d171b5d2e0530afaf5f6258db55f6efd4aa104b74"},"completion":{"path":"/home/qq/hepta-2817368e-calculator249-recovery-completion-v1/COMPLETION.json","bytes":12025,"sha256":"57faa7567254f8e443cdefe5cb4a284d97f2890c213a3e4d0a3d380353d95723"}}')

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


_RECOVERY249 = None
_PREVIOUS249_CONTROLLER = dict(
    path='/home/qq/hepta-2817368e-business249-r1/source/controller249_contract.py',
    bytes=18713, sha256='90a0002e05f360c0f0c1294ecda0b036d7934b5f5bd716169355875805dd4329')
_RECOVERY249_PRODUCER = dict(
    path='/home/qq/hepta-2817368e-calculator249-recovery-completion-v1/PRODUCER.py',
    bytes=9930, sha256='bffae1533c810cbd659e4e8d89c61e57abe899bdfc249d39e36dab92b48e8892')


def historical_recovery():
    """Reverify saved249 originals. This supplies no current phone authority."""
    global _RECOVERY249
    previous_raw = read(_PREVIOUS249_CONTROLLER)
    completed = obj(read(PINS['completion']))
    producer = read(_RECOVERY249_PRODUCER)
    if _RECOVERY249 is not None:
        return _RECOVERY249
    import importlib.util
    spec = importlib.util.spec_from_file_location(
        '_hepta_actual249_historical_controller', _PREVIOUS249_CONTROLLER['path'])
    old = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(old)
    need(read(_PREVIOUS249_CONTROLLER) == previous_raw, 'saved249 verifier changed')
    prior = old.verified_context()

    # This exact reviewed prefix reads and checks all28 original files and builds
    # the original completion value. Its three publication statements are never
    # executed. It has no phone commands, subprocesses or model calls.
    boundary = b'\nOUT.mkdir(mode=0o700,exist_ok=False);'
    need(producer.count(boundary) == 1, 'fixed read-only producer boundary required')
    prefix = producer.split(boundary)[0]
    need(len(prefix) == 9614 and sha(prefix) ==
         '0a723fa4884b9dd419621b156236af1d64a8f536b70914fc31d1eb33f3838c55',
         'exact original read-only verification prefix required')
    namespace = {'__name__': '_hepta_saved249_readonly', '__file__': _RECOVERY249_PRODUCER['path']}
    exec(compile(prefix, _RECOVERY249_PRODUCER['path'], 'exec'), namespace)
    need(read(_RECOVERY249_PRODUCER) == producer
         and namespace['value'] == completed and namespace['E'] == completed['source_evidence']
         and len(namespace['E']) == 28,
         'all28 originals must reproduce the exact saved249 completion')
    need(completed['schema'] == 'hepta.calculator249.final-recovery-completion.v1'
         and completed['status'] == 'original_scope_closed_business_failed'
         and completed['original_business_passed'] is False
         and completed['original_failure_rewritten'] is False
         and completed['no_business_success_from_recovery'] is True
         and completed['automatic_resume'] is False
         and completed['grants_future_action_authority'] is False,
         'preserve the actual failed249 outcome')
    installed = completed['installed_current']
    need(installed == prior['installed'] == namespace['installed']
         and installed['version_code'] == 249
         and installed['version_name'] == '0.249.0-geniex013-bg-actions',
         'actual recovered249 installation differs')
    raw = {key: read(row) for key, row in completed['source_evidence'].items()}
    app = obj(raw['native_archive-RESULT.json'])
    proof = obj(raw['native_archive-absence-proof.json'])
    before_retire = dict(app)
    before_retire['journal_retired'] = False
    need(app == completed['final_native_receipt'] == namespace['receipt']
         and obj(raw['native_archive-before-retire.json']) == before_retire
         and obj(raw['native_archive-checker-output.txt']) == proof
         and sha(raw['native_archive-checker-output.txt']) == app['stdout_sha256']
         and sha(raw['native_archive-original-journal.json']) == app['journal_sha256']
         == proof['journal_sha256'] == completed['original_journal_sha256'],
         'native249 before-retire, result and full stdout must agree')
    need(proof['request_started_elapsed_ms'] <= proof['before']['started_elapsed_ms']
         <= proof['before']['finished_elapsed_ms'] < proof['after']['started_elapsed_ms']
         <= proof['after']['finished_elapsed_ms'] <= proof['finished_elapsed_ms'] < proof['deadline_elapsed_ms'],
         'two ordered complete absence reads required')
    for phase in ('before', 'after'):
        q = proof[phase]
        need(q['model_workers_absent'] is True and q['model_task_id'] == completed['task_id']
             and q['processes']['complete'] is True and q['processes']['old_creator_absent'] is True
             and q['displays']['complete'] is True and q['displays']['include_disabled'] is True
             and q['displays']['exact_name_absent'] is True and q['displays']['recorded_id_absent'] is True
             and q['live']['complete'] is True and q['live']['target_task_ids'] == []
             and q['live']['recorded_display_empty'] is True
             and not {3323, 1000134}.intersection(q['live']['all_task_ids'])
             and q['recents']['complete'] is True and q['recents']['target_absent'] is True
             and q['recents']['foreign_dormant_history_preserved'] is True,
             'owned249 resources or preserved unrelated history differ')
    signed, bundle = prior['signed'], prior['bundle']
    controller = proof['current_controller']
    need(controller['package'] == 'org.trillionnium.hepta.local' and controller['user_id'] == 0
         and controller['uid'] == installed['uid'] and controller['version_code'] == 249
         and controller['source_path'] == installed['apk_path']
         and controller['source_sha256'] == installed['apk_sha256']
         and controller['source_bytes'] == bundle['target_apk']['bytes']
         and controller['signer_sha256'] == [signed['certificate_sha256']],
         'absence controller installation differs')
    attempt = obj(raw['native_archive-cleanup-attempt.json'])
    need(attempt == completed['final_cleanup_attempt'] == namespace['attempt']
         and attempt['request_bytes_attempted'] is False and attempt['request_replayed'] is False
         and completed['native_cleanup_request_bytes_attempted'] is False
         and completed['native_cleanup_claim_count'] == 0 and completed['native_cleanup_claim_replayed'] is False
         and completed['system_recovery'] == dict(host_task_removals=0, host_broker_signals=0),
         'closed broker cannot acquire a fabricated or repeated cleanup claim')
    release = obj(raw['controller561_release'])
    state = obj(raw['controller561_release_state'])
    need(completed['controller_releases'] == {'561': completed['source_evidence']['controller561_release']}
         and release['installed_current'] == installed
         and read(release['state']) == raw['controller561_release_state']
         and state['released'] is True and state['display_id'] == 561
         and state['physical_change_latched'] is False,
         'actual outer561 release identity differs')
    idle = obj(raw['final_idle_readonly_probe'])
    need(completed['final_idle_probe_ref'] == completed['source_evidence']['final_idle_readonly_probe']
         and idle['physical_before'] == idle['physical_after']
         and obj(raw['final_idle_runtime']) == completed['runtime_unchanged'] == obj(raw['native_runtime.json'])
         and obj(raw['final_idle_control']) == obj(raw['native_control.json'])
         and raw['final_idle_journal'] == b'ABSENT',
         'saved249 final idle must agree with independent native retirement')
    _RECOVERY249 = dict(installed=copy.deepcopy(installed), completion=completed, signed=signed, bundle=bundle,
        phone_operations=0, model_executions=0, fresh_phone_readiness_claimed=False)
    return _RECOVERY249

_VERIFIED=None

def verified_context():
    """Separate saved249 recovery from real249 installation; no current action authority."""
    global _VERIFIED
    need(type(PINS)is dict and set(PINS)=={'bundle','installation','completion','installed_observation'}
         and type(VERSION_NAME)is str,'250 product binding has not been published')
    for row in PINS.values():read(row)
    if _VERIFIED is not None:return _VERIFIED
    history=historical_recovery()
    need(history['completion']==obj(read(PINS['completion'])),'preserve exact newer historical249 completion')
    bundle=obj(read(PINS['bundle']));installation=obj(read(PINS['installation']))
    signed=obj(read(bundle['signed_result']));installed=obj(read(PINS['installed_observation']))
    need(signed.get('passed') is True and signed.get('signed') is True
         and signed.get('qualified_inputs_unchanged') is True
         and signed.get('signed_payload_equals_qualified_unsigned') is True
         and signed.get('version_code')==VERSION_CODE and signed.get('version_name')==VERSION_NAME
         and signed['actual_signed_apk']==bundle['target_apk']
         and signed['build_result']==bundle['build_result']
         and signed['source_manifest']==bundle['source_manifest'],'actual signed250 product differs')
    read(signed['actual_signed_apk'],64*1024*1024)
    read(signed['build_result']);read(signed['source_manifest'])
    need(set(installed)=={'serial','phone_boot','apk_sha256','uid','apk_path','version_code','version_name'}
         and installed['version_code']==VERSION_CODE and installed['version_name']==VERSION_NAME
         and installed['apk_sha256']==bundle['target_apk']['sha256']
         and installation.get('status')=='installed250_preserving_data_verified'
         and installation.get('installed_version_code')==VERSION_CODE
         and installation.get('installed_version_name')==VERSION_NAME
         and installation.get('installed_apk_sha256')==installed['apk_sha256']
         and installation.get('installed_apk_path')==installed['apk_path']
         and installation.get('certificate_sha256')==signed['certificate_sha256']
         and signed['certificate_sha256']==history['signed']['certificate_sha256'],
         'actual250 installation/readback tuple or same signer differs')
    for key in ('runtime_config_unchanged','general_journal_unchanged','model_inventory_unchanged',
                'physical_task_identities_and_focus_unchanged'):
        need(installation.get(key) is True,'actual250 preserving-data installation differs: '+key)
    need(all(installed[key]==history['installed'][key] for key in ('serial','phone_boot','uid')),
         'device/boot/owner changed after saved recovery; require current evidence review')
    need(bundle['installation']==PINS['installation'],'ordinary250 bundle installation differs')
    _VERIFIED=dict(installed=copy.deepcopy(installed),completion=history['completion'],
        signed=signed,bundle=bundle,historical_recovery_version=249,current_product_version=250,
        phone_operations=0,model_executions=0,fresh_phone_readiness_claimed=False,
        recovery_after250_install_claimed=False)
    return _VERIFIED


def load_bundle(path,expected_sha,verify_sources=True):
    value,row=read_pinned(path,expected_sha)
    need(row==PINS['bundle'] and Path(path)==BUNDLE_ROOT/'BINDING.json'
         and value.get('schema')=='hepta250.ordinary-bundle.v1'
         and value.get('root')==str(BUNDLE_ROOT) and value.get('bound_once') is True
         and value.get('phone_operations')==0,'exact published ordinary250 UI bundle required')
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
    need(set(value['sources'])==expected,'complete original eight-module ordinary250 bundle required')
    for name,pin in value['sources'].items():
        safe_relative(name);body=regular(BUNDLE_ROOT/name,1024*1024)
        need(pin==dict(bytes=len(body),sha256=sha(body)),'ordinary250 module changed: '+name)
    read(value['publisher']);read(value['helper'])
    context=verified_context()
    need(value==context['bundle']
         and value['product']==dict(version_code=VERSION_CODE,version_name=VERSION_NAME,
                                    apk_sha256=context['installed']['apk_sha256']),
         'ordinary250 product differs from its actual installation')
    return value


def load_install(path,expected_sha,bundle):
    actual,row=read_pinned(path,expected_sha)
    need(row==PINS['installation']==bundle['installation'],'exact actual250 installation required')
    context=verified_context()
    return actual,copy.deepcopy(context['installed']),None


def load_recovery_completion(path,expected_sha,bundle,install_ref):
    actual,row=read_pinned(path,expected_sha)
    need(row==PINS['completion'] and install_ref==PINS['installation']==bundle['installation'],
         'exact historical249 recovery plus separate actual250 installation required')
    context=verified_context()
    need(actual==context['completion'],'historical249 recovery completion changed')
    return copy.deepcopy(actual)
