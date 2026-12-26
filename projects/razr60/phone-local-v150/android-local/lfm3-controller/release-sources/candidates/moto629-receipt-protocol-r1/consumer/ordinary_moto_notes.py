"""Closed Moto public-SEND draft/save/reopen evidence. HOST reads only.
No target API, model, input, retry, task creation or cleanup authority.
New domain only; the original Notally and General read consumers are unchanged.
"""
import base64,hashlib,json,re,struct
ID=r'[0-9a-f]{32}'
UUID=r'[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}'
PACKAGE='com.motorola.stylus'
COMPONENT=PACKAGE+'/com.motorola.stylus.note.text.TextNoteActivity'
APK='0e1a52a937c04ec8df380bff3750ce4b345fa0d8d33683e5ae8aa08e70e94017'
WORKFLOW_SCHEMA='hepta.general-moto-notes-workflow.v1'
WORKFLOW_LITERAL_SCHEMA='hepta.general-moto-notes-workflow.v2-literal-body'
WORKFLOW_SCHEMAS=(WORKFLOW_SCHEMA,WORKFLOW_LITERAL_SCHEMA)
PLAN_SCHEMA='hepta.notally-write-plan.v1'
QWEN_NOTE_PROFILE='qwen3.5-4b-q4_0'
MAX_RECORD_BYTES=4194304
MAX_LINKED_BYTES=64*1024*1024
MAX_FILES=40
_APP_ROOTS=('/data/data/org.trillionnium.hepta.local/','/data/user/0/org.trillionnium.hepta.local/')
_RECEIPT_TOKEN=object()
_N=_R=None
def need(v,c):
    if not v: raise ValueError('MOTO_PROOF_'+c)
def match(p,v):return type(v) is str and re.fullmatch(p,v) is not None
def exact_id(v):return match(ID,v)
def digest(v):return match(r'[0-9a-f]{64}',v)
def integer(v):return type(v) is int
def sha(v):return hashlib.sha256(v.encode('utf-8','strict') if type(v) is str else v).hexdigest()
def same_json(a,b):
    if type(a) is not type(b):return False
    if type(a) is dict:return a.keys()==b.keys() and all(same_json(v,b[k]) for k,v in a.items())
    if type(a) is list:return len(a)==len(b) and all(same_json(x,y) for x,y in zip(a,b))
    return a==b
def exact(v,w,c,closed=False):
    need(type(v) is dict and (not closed or v.keys()==w.keys()) and all(k in v and same_json(v[k],x) for k,x in w.items()),c)
def strict_json(raw):
    if type(raw) is bytes:raw=raw.decode('utf-8','strict')
    need(type(raw) is str and 0<len(raw.encode('utf-8','strict'))<=MAX_RECORD_BYTES,'JSON_BOUND')
    def pairs(xs):
        out={}
        for k,v in xs:need(k not in out,'DUPLICATE_KEY');out[k]=v
        return out
    def invalid(_):raise ValueError('MOTO_PROOF_NONFINITE_JSON')
    result=json.loads(raw,object_pairs_hook=pairs,parse_constant=invalid)
    need(type(result) is dict,'JSON_OBJECT');return result
def configure(note,read):
    global _N,_R
    need(_N is None and _R is None and note is not None and read is not None,'CONFIGURE_ONCE')
    for name in ('flat_proposal','original_literal_fields','_native_note_spec','_native_note_inputs','_optional_note_sources'):
        need(callable(getattr(note,name,None)),'NOTE_API_'+name)
    for name in ('original','observation','ownership'):
        need(callable(getattr(read,name,None)),'READ_API_'+name)
    _N,_R=note,read
def flat_proposal(raw):return _N.flat_proposal(raw)
def original_literal_fields(owner,proposal,sources=None):return _N.original_literal_fields(owner,proposal,sources)
def _optional_note_sources(v):return _N._optional_note_sources(v)
def _native_note_spec(profile):
    need(profile==QWEN_NOTE_PROFILE,'QWEN_ONLY');return dict(_N._native_note_spec(profile))
def _native_note_inputs(profile,owner,proposal,sources):
    _native_note_spec(profile);return _N._native_note_inputs(profile,owner,proposal,sources)
def original(data,path,expected=None):
    need(_R is not None,'CONFIGURATION_REQUIRED')
    return _R.original(data,path,expected)[0]
def base(task):
    need(exact_id(task),'TASK_ID');return 'files/general-app-v1/'+task+'/'
def applies(terminal,state=None):
    return type(terminal) is dict and terminal.get('moto_notes_tool_workflow') is not None
def allowed_path(path,state):
    task=state.get('general_task_id')
    if (state.get('selection_mode')!='general' or state.get('start_attempted') is not True
        or not exact_id(task) or state.get('target_package')!=PACKAGE or state.get('target_user')!=10
        or state.get('expected_profile')!=QWEN_NOTE_PROFILE or state.get('expected_compute')!='npu'):
        return False
    return match(re.escape(base(task))+r'(?:moto-notes-(?:plan|workflow)-'+ID+r'\.json|moto-notes-child-'+UUID+r'\.claim\.json|moto-notes-rpc-'+UUID+r'\.json|model-'+ID+r'\.json|observation-'+ID+r'\.json|attempt-'+UUID+r'\.(?:claim|result)\.json)',path)
def paths_for(terminal,task):
    need(type(terminal) is dict and terminal.get('task_id')==task,'PATH_TASK')
    work=terminal.get('moto_notes_tool_workflow')
    need(type(work) is dict and work.get('schema') in WORKFLOW_SCHEMAS and exact_id(work.get('workflow_id')),'PATH_WORKFLOW')
    b=work.get('binding');need(type(b) is dict and b.get('task_id')==task and exact_id(b.get('parent_model_run_id'))
        and exact_id(b.get('request_observation_id')),'PATH_MODEL')
    p=base(task);out=[p+'moto-notes-plan-'+work['workflow_id']+'.json',p+'moto-notes-workflow-'+work['workflow_id']+'.json',
        p+'model-'+b['parent_model_run_id']+'.json',p+'observation-'+b['request_observation_id']+'.json']
    def add(path):
        if path not in out:out.append(path)
    steps=work.get('steps');reads=work.get('reads')
    literal=work['schema']==WORKFLOW_LITERAL_SCHEMA
    need(type(steps) is list and len(steps)<=(4 if literal else 3)
         and type(reads) is list and len(reads)<=(14 if literal else 11),'PATH_BOUNDED_STEPS')
    for row in steps:
        need(type(row) is dict and set(row)=={'child','return'},'PATH_STEP')
        child,e=row['child'],row['return']
        need(type(child) is dict and match(UUID,child.get('child_id')) and type(e) is dict
             and match(UUID,e.get('attempt_id')) and child.get('parent_model_run_id')==b['parent_model_run_id']
             and e.get('task_id')==task,'PATH_CHILD')
        add(p+'moto-notes-child-'+child['child_id']+'.claim.json')
        for suffix in ('claim','result'):add(p+'attempt-'+e['attempt_id']+'.'+suffix+'.json')
        for key in ('observation_id','fresh_observation_id'):
            need(exact_id(e.get(key)),'PATH_OBSERVATION');add(p+'observation-'+e[key]+'.json')
        if e.get('action')=='notes.create':add(p+'moto-notes-rpc-'+e['attempt_id']+'.json')
    for frame in reads+[{'observation_id':terminal.get('last_observation_id')}]:
        need(type(frame) is dict and exact_id(frame.get('observation_id')),'PATH_FINAL');add(p+'observation-'+frame['observation_id']+'.json')
    need(len(out)<=MAX_FILES,'PATH_TOTAL');return out
def collect(state,data,capture):
    task=state.get('general_task_id');entry=data.get('files',{}).get(base(task)+'RESULT.json')
    if entry is None or not applies(entry.get('value')):return
    terminal=entry['value'];total=0
    for path in paths_for(terminal,task):
        need(allowed_path(path,state),'CLOSED_LINKED_PATH')
        got=capture(path,moto_original=True);need(type(got) is dict,'MISSING_LINKED_ORIGINAL')
        total+=got['bytes'];need(total<=MAX_LINKED_BYTES,'LINKED_TOTAL')
    origin=native_receipt_origin(data,state,terminal)
    got=capture(origin.relative,moto_original=True,moto_note_origin=origin)
    finish_native_receipt_read(origin,got)
    total+=got['bytes'];need(total<=MAX_LINKED_BYTES,'LINKED_TOTAL')


def require_record(data, path, expected_sha=None, limit=1048576):
    value = data.get('files',{}).get(path)
    need(type(value) is dict and type(value.get('value')) is dict
         and integer(value.get('bytes')) and 0 < value['bytes'] <= limit
         and digest(value.get('sha256')), 'MISSING_COMPLETE_RECORD_' + path)
    if expected_sha is not None:
        need(value['sha256'] == expected_sha, 'RECORD_HASH_' + path)
    return value['value']


def _original_record(data, path, expected_sha=None, maximum=262144):
    value = require_record(data, path, expected_sha, maximum)
    entry = data['files'][path]
    text = entry.get('original_utf8')
    need(type(text) is str, 'LFM_ORIGINAL_UTF8')
    raw = text.encode('utf-8', 'strict')
    need(0 < len(raw) <= maximum and len(raw) == entry['bytes']
         and hashlib.sha256(raw).hexdigest() == entry['sha256'], 'LFM_ORIGINAL_BYTES')
    def pairs(items):
        result = {}
        for key, val in items:
            need(key not in result, 'LFM_DUPLICATE_JSON_FIELD')
            result[key] = val
        return result
    def invalid(_):
        raise ValueError('NOTALLY_PROOF_LFM_NON_JSON_NUMBER')
    parsed = json.loads(text, object_pairs_hook=pairs, parse_constant=invalid)
    need(type(parsed) is dict and same_json(parsed, value), 'LFM_ORIGINAL_VALUE_JOIN')
    return value


def native_receipt_relative(relative):
    """Classification only; this never admits a private read."""
    return type(relative) is str and re.fullmatch(
        r'files/runs/'+ID+r'/app-receipt\.json', relative) is not None


def _lfm_scope(data, state, terminal):
    need(type(data) is dict and type(state) is dict and type(terminal) is dict,
         'LFM_SCOPE_OBJECT')
    spec = _native_note_spec(state.get('expected_profile'))
    profile = spec['profile']
    task = state.get('general_task_id')
    need(state.get('selection_mode') == 'general' and state.get('start_attempted') is True and state.get('released') is not True
         and exact_id(task) and data.get('task_id') == task
         and task not in state.get('general_pre_start_task_ids', [])
         and state.get('target_package') == PACKAGE and state.get('target_user') == 10
         and state.get('expected_profile') == profile and state.get('expected_compute') == 'npu'
         and data.get('active_present') is False and data.get('task_details_deferred') is not True,
         'LFM_ORIGINAL_CURRENT_TASK')
    saved = state.get('start_settings')
    need(type(saved) is dict and saved.get('mode') == 'general'
         and saved.get('current_runtime') == spec['runtime']
         and saved.get('preferred_profile') == profile and saved.get('preferred_compute') == 'npu',
         'LFM_ORIGINAL_RUNTIME')
    runtime_sha = saved.get('files', {}).get('runtime', {}).get('sha256')
    need(digest(runtime_sha) and type(state.get('instruction')) is str
         and sha(state['instruction']) == state.get('instruction_sha256')
         and digest(state.get('apk_sha256')) and type(state.get('phone_boot')) is str
         and re.fullmatch(UUID, state['phone_boot']), 'LFM_ORIGINAL_SCOPE_PINS')
    base = 'files/general-app-v1/' + task + '/'
    terminal_entry = data.get('files', {}).get(base+'RESULT.json')
    need(type(terminal_entry) is dict and terminal_entry.get('value') is terminal
         and terminal.get('schema') == 'hepta.general-app-task-terminal.v1'
         and terminal.get('task_id') == task and terminal.get('model_profile') == profile
         and exact_id(terminal.get('runtime_generation')) and terminal.get('model_rounds') == 1
         and terminal.get('external_model_used') is False and terminal.get('physical_input_count') == 0
         and terminal.get('cleanup_known') is True, 'LFM_ORIGINAL_TERMINAL')
    owner = require_record(data, base+'task-owner.json', limit=196608)
    need(owner.get('schema') == 'hepta.general-app-task.v1' and owner.get('task_id') == task
         and owner.get('owner') == state['instruction']
         and owner.get('owner_sha256') == state['instruction_sha256']
         and owner.get('runtime_generation') == terminal['runtime_generation']
         and owner.get('runtime_config_sha256') == runtime_sha
         and owner.get('model_profile') == profile and owner.get('compute') == 'npu'
         and owner.get('external_model_allowed') is False, 'LFM_ORIGINAL_OWNER')
    cleanup = terminal.get('model_cleanup')
    need(type(cleanup) is dict and cleanup.get('task_id') == task
         and cleanup.get('cleanup_known') is True and cleanup.get('process_started') is True
         and cleanup.get('process_exit_observed') is True and integer(cleanup.get('exit_code'))
         and cleanup.get('receipt_valid') is True and digest(cleanup.get('receipt_sha256'))
         and exact_id(cleanup.get('generation')) and cleanup['generation'] != task,
         'LFM_ORIGINAL_PROCESS_CLEANUP')
    return (task, state['phone_boot'], state['apk_sha256'], state['instruction_sha256'],
            terminal['runtime_generation'], runtime_sha, cleanup['generation'],
            cleanup['receipt_sha256'], cleanup['exit_code'], profile)


def _lfm_records(data, state, terminal):
    scope = _lfm_scope(data, state, terminal)
    spec = _native_note_spec(state.get("expected_profile"))
    task, _, _, owner_sha, runtime, runtime_sha, worker, _, _, profile = scope
    work = terminal.get('moto_notes_tool_workflow')
    need(type(work) is dict and work.get('schema') in WORKFLOW_SCHEMAS
         and exact_id(work.get('workflow_id')), 'LFM_ORIGINAL_WORKFLOW')
    binding = work.get('binding')
    need(type(binding) is dict and binding.get('task_id') == task
         and binding.get('generation') == terminal.get('generation')
         and binding.get('owner_sha256') == owner_sha
         and binding.get('runtime_generation') == runtime
         and binding.get('runtime_config_sha256') == runtime_sha
         and binding.get('owner_uid') == 10481 and binding.get('target_user') == 10
         and binding.get('target_package') == PACKAGE
         and integer(binding.get('display_id')) and binding['display_id'] > 1
         and integer(binding.get('original_work_deadline')) and binding['original_work_deadline'] > 0
         and binding.get('serialized_binding_grants_authority') is False
         and exact_id(binding.get('parent_model_run_id'))
         and exact_id(binding.get('request_observation_id'))
         and digest(binding.get('model_receipt_sha256')), 'LFM_ORIGINAL_MODEL_BINDING')
    mid, wid = binding['parent_model_run_id'], work['workflow_id']
    need(mid != task and mid != worker, 'LFM_DISTINCT_REQUEST_AND_WORKER')
    base = 'files/general-app-v1/'+task+'/'
    plan_path = base+'moto-notes-plan-'+wid+'.json'
    model_path = base+'model-'+mid+'.json'
    plan = _original_record(data, plan_path)
    model = _original_record(data, model_path)
    need(plan.get('schema') == 'hepta.general-moto-notes-model-binding.v1'
         and same_json(plan.get('binding'), binding)
         and plan.get('workflow_id') == wid and plan.get('model_run_id') == mid
         and plan.get('model_receipt_sha256') == binding['model_receipt_sha256']
         and plan.get('proposal_is_business_success') is False
         and plan.get('serialized_record_grants_authority') is False
         and plan.get('model_decisions') == 1 and plan.get('child_actor_kind') == 'tool_workflow'
         and plan.get('external_model_used') is False and plan.get('physical_input_count') == 0,
         'LFM_ORIGINAL_PLAN')
    raw = plan.get('raw_model_output')
    proposal = flat_proposal(raw)
    spec['grammar_sha'], _ = _native_note_inputs(profile, state['instruction'], proposal,
                                                _optional_note_sources(plan.get(spec['proof_key'])))
    need(plan.get('raw_model_output_sha256') == sha(raw), 'LFM_PLAN_RAW_HASH')
    proof = plan.get(spec['proof_key'])
    expected = {'schema':spec['schema'],'provider':spec['provider'],
        'task_id':task,'model_run_id':mid,'runtime_generation':runtime,
        'runtime_config_sha256':runtime_sha,'model_profile':profile,'compute':'npu',
        'context_tokens':8192,'proposal_only':True,'grants_input_authority':False,
        'business_success_proven':False,'hardware_execution_independently_verified':False,
        'raw_text_sha256':sha(raw),'raw_text_bytes':len(raw.encode('utf-8')),
        'worker_generation':worker,'app_receipt_sha256':binding['model_receipt_sha256'],
        'native_receipt_embedded_in_original_app_receipt':True,
        'native_result_file_independently_read':False}
    other = 'lfm_note_proposal' if profile == QWEN_NOTE_PROFILE else 'qwen_note_proposal'
    need(other not in plan and other not in model, 'MIXED_NATIVE_NOTE_PROVIDERS')
    need(type(proof) is dict and all(type(proof.get(k)) is type(v) and proof.get(k) == v
         for k,v in expected.items()), 'LFM_PROPOSAL_EVIDENCE')
    need(integer(proof.get('app_receipt_bytes')) and 0 < proof['app_receipt_bytes'] <= 262144
         and integer(proof.get('worker_pid')) and proof['worker_pid'] > 0,
         'LFM_RECEIPT_BOUNDS')
    relative = 'files/runs/'+mid+'/app-receipt.json'
    roots = [root for root in _APP_ROOTS if proof.get('app_receipt_file') == root+relative]
    need(len(roots) == 1 and proof.get('raw_text_file') == roots[0]+'files/runs/'+mid+'/raw-text.txt',
         'LFM_FIXED_RECEIPT_PATHS')
    native_deadline, response_deadline = (proof.get(k) for k in
        ('native_request_deadline_elapsed_ms','response_deadline_elapsed_ms'))
    need(integer(native_deadline) and integer(response_deadline)
         and 0 < native_deadline <= response_deadline <= binding['original_work_deadline']
         and response_deadline <= native_deadline+60000, 'LFM_ORIGINAL_RESPONSE_DEADLINE')
    if profile == QWEN_NOTE_PROFILE:
        times = [proof.get(k) for k in ('model_request_started_elapsed_ms','app_callback_elapsed_ms','app_receipt_validated_elapsed_ms')]
        need(all(integer(v) for v in times) and 0 < times[0] <= times[1] <= times[2] < response_deadline
             and 1000 <= native_deadline-times[0] <= 45000
             and proof.get('elapsed_clock_source') == 'android.os.SystemClock.elapsedRealtime_at_original_app_callsite'
             and proof.get('binder_callback_observed') is False, 'QWEN_ORIGINAL_NOTE_CALLSITE_TIMES')
    model_expected = {'schema':'hepta.general-app-model-response.v1','task_id':task,
        'observation_id':binding['request_observation_id'],'model_run_id':mid,
        'runtime_generation':runtime,'grammar_schema':spec['schema'],'grammar_sha256':spec['grammar_sha'],
        'prompt_utf8_bytes':len(state['instruction'].encode('utf-8')),
        'prompt_sha256':owner_sha,'image_captured':False,'image_sha256':None,
        'model_maximum_tokens':384,'model_profile':profile,'raw':raw,spec['tools_key']:None,
        'context_observation_used_as_model_input':False,'external_model_used':False}
    need(all(k in model and type(model.get(k)) is type(v) and model.get(k) == v
         for k,v in model_expected.items()) and same_json(model.get(spec['proof_key']),proof),
         'LFM_MODEL_RESPONSE_JOIN')
    pins = tuple((p,data['files'][p]['bytes'],data['files'][p]['sha256'])
                 for p in (plan_path,model_path))
    return scope, binding, plan, model, proof, relative, pins


class _NativeReceiptRead:
    """One in-memory read request, made from current controller-read task records.
    Serialized JSON, terminal hashes and model paths cannot construct this object.
    This object confers no input, cleanup, model or task-creation authority.
    """
    __slots__ = ('_token','_data','_state','_terminal','_scope','_pins','relative',
                 'expected_sha','expected_bytes','_consumed','_completed')
    def __init__(self, token, data, state, terminal, result):
        need(token is _RECEIPT_TOKEN, 'LFM_READ_FACTORY_REQUIRED')
        scope, _, _, _, proof, relative, pins = result
        self._token, self._data, self._state, self._terminal = token,data,state,terminal
        self._scope,self._pins,self.relative = scope,pins,relative
        self.expected_sha,self.expected_bytes = proof['app_receipt_sha256'],proof['app_receipt_bytes']
        self._consumed = False
        self._completed = False


def native_receipt_origin(data, state, terminal):
    result = _lfm_records(data, state, terminal)
    return _NativeReceiptRead(_RECEIPT_TOKEN,data,state,terminal,result)


def consume_native_receipt_read(relative, state, origin):
    need(type(origin) is _NativeReceiptRead and origin._token is _RECEIPT_TOKEN
         and origin._state is state and origin._consumed is False
         and relative == origin.relative and native_receipt_relative(relative),
         'LFM_EXACT_ONCE_RECEIPT_READ')
    result = _lfm_records(origin._data, state, origin._terminal)
    need(result[0] == origin._scope and result[5] == relative and result[6] == origin._pins
         and result[4]['app_receipt_sha256'] == origin.expected_sha
         and result[4]['app_receipt_bytes'] == origin.expected_bytes, 'LFM_RECEIPT_READ_SOURCE_CHANGED')
    origin._consumed = True
    return True


def finish_native_receipt_read(origin, record):
    """Fail before further linked reads unless the one original receipt validates."""
    need(type(origin) is _NativeReceiptRead and origin._token is _RECEIPT_TOKEN
         and origin._consumed is True and origin._completed is False
         and type(record) is dict
         and origin._data.get('files',{}).get(origin.relative) is record,
         'LFM_EXACT_RECEIPT_READ_COMPLETION')
    result = _lfm_records(origin._data,origin._state,origin._terminal)
    need(result[0] == origin._scope and result[5] == origin.relative and result[6] == origin._pins
         and record.get('bytes') == origin.expected_bytes and record.get('sha256') == origin.expected_sha,
         'LFM_RECEIPT_READ_RESULT_CHANGED')
    validate_lfm_model(origin._data,origin._state,origin._terminal,result[1],result[2],
                       result[2]['raw_model_output'])
    origin._completed = True
    return True


def validate_lfm_model(data, state, terminal, binding, plan, raw):
    spec = _native_note_spec(state.get("expected_profile"))
    scope, actual_binding, actual_plan, model, proof, path, _ = _lfm_records(data,state,terminal)
    spec['grammar_sha'], native_system = _native_note_inputs(state['expected_profile'], state['instruction'],
                                                           flat_proposal(raw), _optional_note_sources(proof))
    need(same_json(binding,actual_binding) and same_json(plan,actual_plan)
         and raw == plan.get('raw_model_output'), 'LFM_VALIDATOR_ORIGINAL_JOIN')
    app = _original_record(data,path,proof['app_receipt_sha256'],262144)
    need(data['files'][path]['bytes'] == proof['app_receipt_bytes'], 'LFM_APP_RECEIPT_LENGTH')
    task, _, _, owner_sha, runtime, runtime_sha, worker, _, _, profile = scope
    mid = binding['parent_model_run_id']
    expected = {'schema':'hepta.local-model.task-request.v1','task_id':task,'run_id':mid,
        'app_uid':10481,'package_name':'org.trillionnium.hepta.local',
        'runtime_generation_id':runtime,'runtime_configuration_sha256':runtime_sha,
        'model_profile':profile,'runtime':'llama_cpp','mode':'llm',
        'compute_requested':'npu','context_tokens':8192,'fallback_allowed':False,
        'image_sent_to_model':False,'grammar_schema':spec['schema'],'grammar_sha256':spec['grammar_sha'],
        'grammar_observation_id':binding['request_observation_id'],'grammar_current_package':PACKAGE,
        'prompt_sha256':owner_sha,'raw_text_file':proof['raw_text_file'],
        'raw_text_sha256_read':sha(raw),'status':'request_completed','request_committed':True,
        'inference_completed':True,'native_result_binding_valid':True,'grammar_binding_valid':True,
        'runtime_device_selection_valid':True,'native_context_budget_valid':True,
        'cancel_requested':False,'timeout_observed':False,'error':None,
        'worker_generation':worker,'worker_pid':proof['worker_pid'],
        'device_resolved':'HTP0','automatic_retry':False,
        'model_sha256_verified':spec['model_sha']}
    need(all(k in app and type(app.get(k)) is type(v) and app.get(k) == v
         for k,v in expected.items())
         and ('lfm3_tools' not in app or app['lfm3_tools'] is None)
         and ('qwen35_tools' not in app or app['qwen35_tools'] is None)
         and integer(app.get('app_pid')) and app['app_pid'] > 0
         and integer(app.get('request_sequence')) and app['request_sequence'] > 0,
         'LFM_ORIGINAL_APP_RECEIPT')
    native = app.get('native_receipt')
    need(type(native) is dict and type(native.get('input_sha256')) is dict,
         'LFM_EMBEDDED_NATIVE_RECEIPT')
    expected_native = {'schema':'hepta.geniex-task-request.result.v1','request_id':mid,'task_id':task,
        'runtime':'llama_cpp','mode':'llm','model_profile':profile,'compute_requested':'npu',
        'model_sha256_verified':spec['model_sha'],'model_bytes_verified':spec['model_bytes'],
        'n_ctx_create':8192,'max_tokens':384,'automatic_cpu_fallback':False,
        'generation_complete':True,'raw_text_utf8':True,'raw_text_truncated':False,
        'raw_text_sha256':sha(raw),'raw_text_bytes':len(raw.encode('utf-8')),
        'worker_generation':worker,'pid':proof['worker_pid'],
        'request_sequence':app['request_sequence'],'request_status':0,
        'worker_retained':True,'process_exit_observed':False,'device_resolved':'HTP0',
        'device_warning':None,'automatic_retry':False}
    need(all(k in native and type(native.get(k)) is type(v) and native.get(k) == v
         for k,v in expected_native.items()) and integer(native.get('n_gpu_layers_create'))
         and native['n_gpu_layers_create'] != 0 and native.get('lfm3_tools') is None,
         'LFM_ORIGINAL_NATIVE_RECEIPT')
    need(native['input_sha256'].get('prompt') == owner_sha
         and native['input_sha256'].get('system') == sha(native_system)
         and native['input_sha256'].get('grammar') == spec['grammar_sha']
         and native['input_sha256'].get('image') is None, 'LFM_EXACT_NATIVE_INPUT_HASHES')
    return {'provider':spec['provider'],'model_run_id':mid,
        'original_app_receipt_sha256':proof['app_receipt_sha256'],
        'worker_generation':worker,'worker_pid':proof['worker_pid'],
        'native_receipt_embedded_in_original_app_receipt':True,
        'native_result_file_independently_read':False,
        'hardware_execution_independently_verified':False}


def label(text):
    raw=text.encode('utf-16-be')
    if len(raw)<=72:return text
    end=72
    if 0xD800<=int.from_bytes(raw[end-2:end],'big')<=0xDBFF:end-=2
    return raw[:end].decode('utf-16-be')+'…'
def page(observed,title):
    nodes=observed.get('nodes')
    need(type(nodes) is list and 0<len(nodes)<=512,'RAW_NODE_BOUND')
    rows={}
    for n in nodes:
        need(type(n) is dict and match(r'n[0-9]{1,5}',n.get('id')) and n['id'] not in rows
             and n.get('window')==observed['window_id'] and type(n.get('parent')) is str
             and all(type(n.get(k)) is str for k in ('resource','class','text'))
             and all(type(n.get(k)) is bool for k in ('visible','enabled','password','clickable','editable'))
             and type(n.get('actions')) is list and all(integer(x) for x in n['actions']),'RAW_NODE_TYPES')
        rows[n['id']]=n
    def inside(child,ancestor):
        path=set();node=child.get('parent')
        for _ in range(32):
            if not node:return False
            need(node not in path and node in rows,'RAW_ANCESTRY');path.add(node)
            if node==ancestor['id']:return True
            node=rows[node]['parent']
        need(not node,'RAW_ANCESTRY_BOUND');return False
    for n in nodes:
        seen=set();cur=n
        while cur['parent']:
            need(len(seen)<32 and cur['parent'] in rows and cur['parent'] not in seen,'RAW_TREE')
            seen.add(cur['parent']);cur=rows[cur['parent']]
    def safe(n):return n is not None and n['visible'] and n['enabled'] and not n['password']
    def one(tail):
        found=[n for n in nodes if n['resource']==PACKAGE+':id/'+tail and safe(n)]
        return found[0] if len(found)==1 else None
    grid,search,heading=one('note_grid'),one('action_search'),one('title_text')
    home=grid is not None and search is not None and heading is not None and heading['text']=='所有笔记'
    title_node=one('title')
    webs=[n for n in nodes if safe(n) and n['class'].endswith('WebView') and n['text']=='NoteEditor']
    bodies=[n for n in nodes if safe(n) and n['editable'] and n['class'].endswith('EditText') and 2097152 in n['actions']]
    editor=bool(safe(title_node) and len(webs)==1 and len(bodies)==1 and inside(bodies[0],webs[0]) and not home)
    hits=[]
    if home:
        for row in nodes:
            if row['resource']==PACKAGE+':id/note_item_content' and safe(row) and row['clickable'] and 16 in row['actions']:
                texts=[n for n in nodes if n['resource']==PACKAGE+':id/note_title' and safe(n) and inside(n,row)]
                if len(texts)==1 and texts[0]['text']==title:hits.append(row)
    return {'home':home,'editor':editor,'title':title_node['text'] if editor else '',
        'body':bodies[0]['text'] if editor else '','matches':len(hits),'row':hits[0]['id'] if len(hits)==1 else None,
        'title_node':title_node['id'] if editor else None,'body_node':bodies[0]['id'] if editor else None,
        'rows':rows}
def body_matches(expected,actual):return actual==expected or actual==expected+'\n'
def exact_page(p,proposal):return p['editor'] and p['title']==proposal['title'] and body_matches(proposal['content'],p['body'])
def frame_join(frame,observed,p):
    expected={'observation_id':observed['observation_id'],'graph_sha256':observed['graph_sha256'],
        'window_set_sha256':observed['window_set_sha256'],'window_id':observed['window_id'],
        'task_id_android':observed['task_id_android'],'parent_task_id':observed['window_after']['parent_task_id'],
        'task_token_id':observed['window_after']['task_token_id'],'target_uid':observed['window_after']['full_uid'],
        'display_id':observed['display_id'],'capture_started_elapsed_ms':observed['started_elapsed_ms'],
        'capture_finished_elapsed_ms':observed['finished_elapsed_ms'],'home':p['home'],'editor':p['editor'],
        'title_sha256':sha(p['title']),'raw_body_sha256':sha(p['body']),'exact_title_matches':p['matches']}
    exact(frame,expected,'RAW_FRAME_JOIN',True)
def _window_wire(w):
    def utf(s):
        b=s.encode('ascii');return struct.pack('>H',len(b))+b
    b=b''.join(utf(w[k]) for k in ('schema','generation','target_identity_sha256','proof_id','task_token_id'))
    b+=struct.pack('>iiiiiqiqq',w['display_id'],w['window_id'],w['task_id'],w['parent_task_id'],
        w['user_id'],w['user_serial'],w['full_uid'],w['observed_elapsed_ms'],w['expires_elapsed_ms'])
    return base64.urlsafe_b64encode(b).decode().rstrip('=')
def _metadata(wire,target):
    need(match(r'[A-Za-z0-9_-]{1,8192}',wire),'COMPONENT_WIRE')
    raw=base64.urlsafe_b64decode(wire+'='*((-len(wire))%4))
    need(base64.urlsafe_b64encode(raw).decode().rstrip('=')==wire,'COMPONENT_CANONICAL')
    pos=0
    def text():
        nonlocal pos
        need(pos+2<=len(raw),'COMPONENT_EOF')
        n=struct.unpack('>H',raw[pos:pos+2])[0];pos+=2
        need(pos+n<=len(raw),'COMPONENT_EOF')
        b=raw[pos:pos+n];pos+=n
        # DataOutputStream modified UTF-8. The compiled target label contains
        # no NUL; surrogate pairs are decoded without dropping any code unit.
        s=b.decode('utf-8','surrogatepass');s=s.encode('utf-16-be','surrogatepass').decode('utf-16-be','strict')
        need('\x00' not in s and '\xc0\x80' not in s,'COMPONENT_NUL');return s
    schema,ident,app,affinity=(text() for _ in range(4))
    need(pos+4==len(raw),'COMPONENT_TRAILING')
    flags=struct.unpack('>i',raw[pos:])[0]
    need(schema=='hepta.profile-notes-component.v1' and ident==target
         and 0<len(app.encode('utf-16-be'))//2<=512 and affinity==PACKAGE+':Main'
         and flags&(0x40|0x80)==0,'COMPONENT_MODE')
    return app,affinity,flags,sha(raw)
def public_draft(data,p,b,c,identity,e,child,fresh,proposal,deadline):
    rec=original(data,p+'moto-notes-rpc-'+e['attempt_id']+'.json')
    exact(rec,{'schema':'hepta.general-moto-notes-rpc.v1','task_id':b['task_id'],'generation':b['generation'],
        'attempt_id':e['attempt_id'],'actual_root_peer_uid':0,'error':None,'replay_allowed':False},'ROOT_RPC')
    q=rec.get('request');reply=rec.get('response')
    keys=set('version op request_id generation deadline_elapsed_ms package target_sha256 display_scope_sha256 window_id task_id owner_task_id owner_sha256 model_run_id observation_id graph_sha256 window_set_sha256 attempt_id window_ownership_wire target_uid notes_title payload'.split())
    need(type(q) is dict and set(q)==keys and match(UUID,q.get('request_id')),'V10_REQUEST_FIELDS')
    exact(q,{'version':10,'op':'general_app_notes_create','generation':b['generation'],'package':PACKAGE,
        'target_sha256':b['target_sha256'],'display_scope_sha256':identity['scope_sha256'],
        'window_id':fresh['window_id'],'task_id':fresh['task_id_android'],
        'owner_task_id':b['task_id'],'owner_sha256':b['owner_sha256'],'model_run_id':b['parent_model_run_id'],
        'observation_id':fresh['observation_id'],'graph_sha256':fresh['graph_sha256'],
        'window_set_sha256':fresh['window_set_sha256'],'attempt_id':e['attempt_id'],
        'window_ownership_wire':_window_wire(fresh['window_after']),'target_uid':b['target_uid'],
        'notes_title':proposal['title'],'payload':proposal['content']},'V10_ORIGINAL_REQUEST')
    need(digest(q.get('display_scope_sha256')) and integer(q.get('deadline_elapsed_ms'))
         and fresh['finished_elapsed_ms']<q['deadline_elapsed_ms']<=min(deadline,fresh['window_after']['expires_elapsed_ms'],
             fresh['finished_elapsed_ms']+4000),'V10_ORIGINAL_DEADLINE')
    exact(reply,{'ok':True,'dispatched':True,'state':'ACTIVE','display_id':b['display_id'],
        'expires_elapsed_ms':identity['raw_journal']['expires_elapsed_ms'],
        'profile_target_wire':identity['target_wire'],'profile_current_identity_verified':True,
        'public_scope_admission_retired':False,'public_scope_closing':False},'ORIGINAL_ROOT_RESPONSE')
    need(match(r'[A-Za-z0-9_-]+',reply.get('public_own_group_readback_wire')),'ORIGINAL_POLICY_READBACK_REQUIRED')
    proof=reply.get('fixed_intent');need(type(proof) is dict,'FIXED_INTENT')
    f=sha(b['task_id']+'|'+e['attempt_id'])
    app,affinity,flags,component_sha=_metadata(proof.get('profile_notes_component_wire'),b['target_sha256'])
    component={'schema':'hepta.profile-notes-component.v1','source':'target_user_package_manager_exact_compiled_send_component',
        'target_identity_sha256':b['target_sha256'],'profile_user_id':10,'profile_user_serial':10,'target_uid':b['target_uid'],
        'component':COMPONENT,'app_label':app,'task_affinity':affinity,'launch_mode':0,'document_launch_mode':0,
        'activity_flags':flags,'component_sha256':component_sha,'same_owned_leaf_required':True,'serialized_evidence_grants_authority':False}
    installed={'source':'installed_target_user_package_manager','action':'notes.create','package':PACKAGE,'component':COMPONENT,
        'target_uid':b['target_uid'],'app_label':app,'exported':True,'activity_enabled':True,'application_enabled':True,
        'declared_intent_filter_matched':True,'ordinary_caller_permission_checked':False,
        'profile_notes_component':component,'privileged_target_user_readback':True}
    general={k:q[k] for k in ('request_id','generation','attempt_id','owner_task_id','owner_sha256','model_run_id',
        'observation_id','graph_sha256','window_set_sha256','target_sha256','display_scope_sha256','window_id')}
    general.update(schema='hepta.general-app-notes-create.v1',input_protocol_version=10,operation='general_app_notes_create',
        task_id_android=q['task_id'],serialized_window_is_authority=False,fixed_attempt_id=f,target_uid=b['target_uid'],
        fixed_component=COMPONENT,fixed_action='android.intent.action.SEND',fixed_type='text/plain',
        title_sha256=sha(proposal['title']),body_sha256=sha(proposal['content']),physical_input=False,replay_allowed=False,saved_note_verified=False)
    same={'schema':'hepta.profile-notes-same-leaf.v1','generation':b['generation'],'target_identity_sha256':b['target_sha256'],
        'component_sha256':component_sha,'attempt_id':f,'display_id':b['display_id'],'task_id':fresh['task_id_android'],
        'parent_task_id':fresh['window_after']['parent_task_id'],'task_token_id':fresh['window_after']['task_token_id'],
        'target_uid':b['target_uid'],'user_id':10,'user_serial':10,'original_deadline_elapsed_ms':q['deadline_elapsed_ms'],
        'claimed':True,'api_returned':True,'framework_result':0,'same_original_leaf_confirmed':True,
        'retained_root_and_cookie_options_bound':True,'serialized_task_id_is_authority':False,'new_leaf_allowed':False,'saved_note_verified':False}
    want={'schema':'hepta.general-app-notes-fixed-intent.v1','request_id':q['request_id'],'generation':b['generation'],
        'display_id':b['display_id'],'action':'notes.create','attempt_id':f,'payload_sha256':sha(proposal['content']),
        'target':installed,'owned_window_before_wire':q['window_ownership_wire'],'same_leaf':same,'attempt_consumed':True,
        'resolved_type':'text/plain','saved_note_verified':False,'notes_title_extra_name':'android.intent.extra.TITLE',
        'notes_title_sha256':sha(proposal['title']),'general_origin':general,'profile_notes_component_wire':proof['profile_notes_component_wire']}
    # Broker revalidates the same owner/leaf immediately before launch; its
    # returned window may be a fresher proof. Decode that proof independently.
    before=proof.get('owned_window_before_wire')
    need(match(r'[A-Za-z0-9_-]+',before),'ROOT_WINDOW_WIRE')
    wraw=base64.urlsafe_b64decode(before+'='*((-len(before))%4));pos=0;strings=[]
    for _ in range(5):
        need(pos+2<=len(wraw),'ROOT_WINDOW_EOF');n=struct.unpack('>H',wraw[pos:pos+2])[0];pos+=2
        need(pos+n<=len(wraw),'ROOT_WINDOW_EOF');strings.append(wraw[pos:pos+n].decode('ascii'));pos+=n
    need(len(wraw)-pos==struct.calcsize('>iiiiiqiqq'),'ROOT_WINDOW_SIZE')
    nums=struct.unpack('>iiiiiqiqq',wraw[pos:])
    rw=dict(zip(('schema','generation','target_identity_sha256','proof_id','task_token_id'),strings))
    rw.update(zip(('display_id','window_id','task_id','parent_task_id','user_id','user_serial','full_uid','observed_elapsed_ms','expires_elapsed_ms'),nums))
    rw.update(source='observed_accessibility_task_id_and_fresh_privileged_leaf',serialized_token_is_authority=False,
        grants_action_authority=False,proof_sha256=sha(wraw))
    _R.ownership(rw,c,fresh)
    need(all(rw[k]==fresh['window_after'][k] for k in ('generation','target_identity_sha256','display_id','window_id','task_id','parent_task_id','task_token_id','user_id','user_serial','full_uid'))
        and rw['observed_elapsed_ms']>=fresh['window_after']['observed_elapsed_ms']
        and rw['observed_elapsed_ms']<q['deadline_elapsed_ms'],'ROOT_SAME_FRESH_LEAF')
    want['owned_window_before_wire']=before
    exact(proof,want,'FIXED_INTENT_CLOSED_RECEIPT',True)
    actual=e.get('root_notes_receipt')
    exact(actual,{'schema':'hepta.general-moto-notes-draft-receipt.v1','validated':True,'request_id':q['request_id'],
        'owner_task_id':b['task_id'],'owner_sha256':b['owner_sha256'],'generation':b['generation'],'attempt_id':e['attempt_id'],
        'fixed_attempt_id':f,'target_sha256':b['target_sha256'],'target_uid':b['target_uid'],'display_id':b['display_id'],
        'task_id_android':fresh['task_id_android'],'fixed_intent':proof,'outcome':'draft_opened',
        'saved_note_verified':False,'physical_input':False,'replay_allowed':False,'actual_root_peer_uid':0},'APP_DRAFT_RETURN',True)
    return {'request_id':q['request_id'],'fixed_attempt_id':f,'component_sha256':component_sha,'outcome':'draft_opened','saved_note_verified':False}


def validate(data,state,identity,owner,terminal,control):
    need(type(state) is dict and state.get('released') is not True,'UNRELEASED_CAPTURE_SCOPE')
    scope,b,plan,model,proof,native_path,_=_lfm_records(data,state,terminal)
    task=scope[0];p=base(task);w=terminal['moto_notes_tool_workflow'];wid=w['workflow_id'];mid=b['parent_model_run_id']
    workflow_schema=w['schema'];literal=workflow_schema==WORKFLOW_LITERAL_SCHEMA
    replaced=literal and type(w.get('progress')) is dict and w['progress'].get('body_replacement_accepted') is True
    actions=('notes.create','type','back','click') if replaced else ('notes.create','back','click')
    need(same_json(original(data,p+'RESULT.json'),terminal) and same_json(original(data,p+'task-owner.json'),owner),'ORIGINAL_TASK_TERMINALS')
    exact(control,{'runtime_verified':True,'target_verified':True,'cleanup_known':True,'active':False},'ORIGINAL_CONTROLLER_SCOPE')
    exact(terminal,{'schema':'hepta.general-app-task-terminal.v1','task_id':task,'generation':b['generation'],
        'owner_sha256':b['owner_sha256'],'target_sha256':b['target_sha256'],'tool_workflow_complete':True,
        'model_reported_complete':False,'goal_verified':True,'cleanup_known':True,'error':None,
        'external_model_used':False,'physical_input_count':0,'model_rounds':1,'action_attempts':len(actions),
        'notally_tool_workflow':None,'product_search_tool_workflow':None,'calculator_tool_workflow':None,'calendar_date_tool':None},'TASK_COMPLETE')
    need(terminal.get('grounding_rejections',[])==[] and data.get('moto_notes_linked_evidence_error') is None,'NO_UNRESOLVED_EVIDENCE')
    target,j=identity['target'],identity['raw_journal']
    need(identity['task_id']==task and owner['target_wire']==identity['target_wire']
         and target['package']==PACKAGE and target['user']==target['serial']==10 and target['apk_hashes']=={'base':APK}
         and integer(target['uid']) and 1010000<=target['uid']<1090000,'PINNED_TARGET')
    c={'task_id':task,'generation':identity['generation'],'owner_sha256':state['instruction_sha256'],
       'authorization_sha256':j['authorization_sha256'],'target_sha256':target['wire_bytes_sha256'],
       'display_id':identity['display_id'],'package':PACKAGE,'user':10,'serial':10,'uid':target['uid'],
       'created':j['created_elapsed_ms'],'deadline':j['expires_elapsed_ms']-30000}
    exact(b,{'task_id':task,'generation':c['generation'],'owner_sha256':c['owner_sha256'],
        'authorization_sha256':c['authorization_sha256'],'target_sha256':c['target_sha256'],'target_apk_sha256':APK,
        'target_uid':c['uid'],'target_user':10,'target_package':PACKAGE,'display_id':c['display_id'],'owner_uid':10481,
        'runtime_generation':terminal['runtime_generation'],'runtime_config_sha256':owner['runtime_config_sha256'],
        'original_work_deadline':c['deadline'],'serialized_binding_grants_authority':False},'BINDING_IDENTITIES')
    exact(owner['authorization'],{'instruction_sha256':c['owner_sha256'],'authorization_sha256':c['authorization_sha256']},'OWNER_AUTHORIZATION')
    need(data.get('runtime')==_native_note_spec(QWEN_NOTE_PROFILE)['runtime'] and c['display_id']>1,'ACTUAL_RUNTIME')
    exact(w,{'schema':workflow_schema,'actor_kind':'tool_workflow','model_decisions':1,'model_reported_complete':False,
        'automatic_retry':False,'terminal_record_grants_authority':False,'goal_verified':True,'fixed_intent_outcome':'draft_opened',
        'saved_note_proven_by_intent':False,'error':None,'physical_input_count':0,'database_byte_equality_claimed':False,
        'model_done_synthesized':False,'raw_body_normalization':'exact or one additional WebView document terminal LF; OWNER unchanged'},'WORKFLOW_RESULT')
    began,deadline=w.get('began_elapsed_ms'),w.get('deadline_elapsed_ms')
    need(integer(began) and integer(deadline) and c['created']<=began<deadline
         and deadline==min(c['deadline'],began+45000),'ONE_ORIGINAL_BUDGET')
    need(same_json(original(data,p+'moto-notes-workflow-'+wid+'.json'),w),'ORIGINAL_WORKFLOW')
    raw=plan['raw_model_output'];proposal=flat_proposal(raw);sources=_optional_note_sources(proof)
    original_literal_fields(state['instruction'],proposal,sources)
    need(0<len(proposal['title'].encode('utf-16-be'))//2<=94
         and 0<len(proposal['content'])<=1024 and len(proposal['content'].encode())<=4096,'COMPILED_PUBLIC_INTENT_BOUNDS')
    expected_plan={'schema':PLAN_SCHEMA,'tool':'write_note','raw_proposal_sha256':sha(raw),'title_sha256':sha(proposal['title']),
        'content_sha256':sha(proposal['content']),'title_utf8_bytes':len(proposal['title'].encode()),
        'content_utf8_bytes':len(proposal['content'].encode()),'model_values_grant_authority':False}
    exact(plan.get('proposal'),expected_plan,'ORIGINAL_PROPOSAL',True)
    exact(plan,{'context_observation_used_as_model_input':False},'NO_CONTEXT_AS_OWNER')
    model_source=validate_lfm_model(data,state,terminal,b,plan,raw)
    context=_R.observation(data,p+'observation-'+b['request_observation_id']+'.json',c)
    need(context['finished_elapsed_ms']<=proof['model_request_started_elapsed_ms']
         and proof['app_receipt_validated_elapsed_ms']<=began,'ORIGINAL_MODEL_THEN_WORKFLOW')
    steps=terminal.get('steps')
    need(type(steps) is list and len(steps)==1 and same_json(steps[0],
        {'actor_kind':'tool_workflow','model_issued':False,'workflow':w}),'ONE_PARENT_AGGREGATE')
    paths=paths_for(terminal,task)
    need(sum(data['files'].get(x,{}).get('bytes',0) for x in paths+[native_path])<=MAX_LINKED_BYTES,'TOTAL_ORIGINAL_BYTES')
    reads=w.get('reads');children=w.get('steps')
    need(type(reads) is list and (6 if replaced else 5)<=len(reads)<=(14 if replaced else 11)
         and type(children) is list and len(children)==len(actions),'FINITE_SEQUENCE')
    views={};pages={};read_order=[];anchor=None;last_end=began
    for f in reads:
        oid=f['observation_id'];need(oid not in views,'DISTINCT_FRESH_WORKFLOW_READS')
        o=_R.observation(data,p+'observation-'+oid+'.json',c);pv=page(o,proposal['title']);frame_join(f,o,pv)
        need(last_end<=o['started_elapsed_ms']<=o['finished_elapsed_ms']<deadline,'WORKFLOW_READ_ORDER')
        last_end=o['finished_elapsed_ms']
        leaf=(o['display_id'],o['task_id_android'],o['window_after']['parent_task_id'],o['window_after']['task_token_id'],o['window_after']['full_uid'])
        if anchor is None:anchor=leaf
        need(leaf==anchor,'SAME_ORIGINAL_LEAF')
        views[oid]=o;pages[oid]=pv;read_order.append(oid)
    need(pages[read_order[0]]['home'] and pages[read_order[0]]['matches']==0,'NEW_NOTE_INITIAL_HOME')
    seen_children=set();seen_attempts=set();source_positions=[];last_return=began;draft=None;replacement_source_sha=None
    for index,(record,action) in enumerate(zip(children,actions),1):
        exact(record,{'child':record.get('child'),'return':record.get('return')},'STEP_RECORD',True)
        child,e=record['child'],record['return'];need(type(child) is dict and type(e) is dict,'STEP_OBJECT')
        oid=child.get('observation_id');cid=child.get('child_id');aid=e.get('attempt_id')
        need(match(UUID,cid) and cid not in seen_children and match(UUID,aid) and aid not in seen_attempts
             and oid in views,'DISTINCT_CHILDREN')
        seen_children.add(cid);seen_attempts.add(aid);pos=read_order.index(oid);source_positions.append(pos)
        source=views[oid];srcpage=pages[oid]
        expected_child={'schema':'hepta.general-moto-notes-child.v1','child_id':cid,'ordinal':index,'action':action,
            'observation_id':oid,'node_id':srcpage['row'] if action=='click' else srcpage['body_node'] if action=='type' else None,
            'node_label':label(proposal['title']) if action=='click' else label('笔记正文') if action=='type' else None,'parent_model_run_id':mid,
            'actor_kind':'tool_workflow','model_issued':False,'replay_allowed':False}
        if action=='type':
            need(literal and replaced and index==2 and srcpage['editor'] and srcpage['title']==proposal['title']
                 and srcpage['body']==proposal['content']+'\n'*40 and srcpage['body_node'] is not None,
                 'ORIGINAL_NEW_DRAFT_EXACT_EXTRA_LF')
            replacement_source_sha=sha(srcpage['body'])
            expected_child.update(replacement_kind='original_owner_literal_after_observed_extra_lf',observed_extra_lf=40,
                source_body_sha256=replacement_source_sha,text_sha256=sha(proposal['content']),text_utf8_bytes=len(proposal['content'].encode()))
        exact(child,expected_child,'CHILD_LINEAGE',True)
        if index==1:need(pos==0,'FIRST_CREATE_ONLY')
        elif action=='back':need(exact_page(srcpage,proposal),'ACTUAL_DRAFT_VALUES_BEFORE_BACK')
        elif action=='click':need(srcpage['home'] and srcpage['matches']==1 and srcpage['row'] is not None,'ONE_ACTUAL_SAVED_ROW')
        claim=original(data,p+'moto-notes-child-'+cid+'.claim.json')
        exact(claim,{'schema':'hepta.general-moto-notes-child-claim.v1','binding':b,'tool_workflow':child,
            'source':reads[pos],'dispatch_attempted':False,'input_authority_granted':False,'automatic_retry':False},'CHILD_CLAIM',True)
        need(same_json(original(data,p+'attempt-'+aid+'.result.json'),e),'ORIGINAL_ACTION_RETURN')
        ac=original(data,p+'attempt-'+aid+'.claim.json')
        _R.scope(e,c);_R.scope(ac,c)
        exact(ac,{'dispatch_attempted':False,'accepted':None},'ORIGINAL_ACTION_CLAIM')
        need(all(k in e and same_json(v,e[k]) for k,v in ac.items() if k not in ('dispatch_attempted','accepted')),'ACTION_CLAIM_UNCHANGED')
        exact(e,{'schema':'hepta.general-app-action-attempt.v1','attempt_id':aid,'model_run_id':mid,
            'parent_model_run_id':mid,'model_receipt_sha256':b['model_receipt_sha256'],'observation_id':oid,'action':action,
            'accepted':True,'dispatch_attempted':True,'physical_input':False,
            'requires_human_confirmation':False,'confirmation_nonce':None,'actor_kind':'tool_workflow',
            'model_issued':False,'tool_workflow':child},'ACTUAL_ACCEPTED_EFFECT')
        need('error' not in e and 'image_sha256' not in e and digest(e.get('action_sha256')),'NO_FAILED_OR_VISUAL_ACTION')
        fid=e.get('fresh_observation_id');need(exact_id(fid) and fid!=oid and fid not in views,'FRESH_PRE_DISPATCH')
        fresh=_R.observation(data,p+'observation-'+fid+'.json',c);fp=page(fresh,proposal['title'])
        # V1 receipts retain their exact legacy contract. V2 follows the
        # existing producer route: fixed SEND/system Back have a direct set;
        # ordinary AX has the sealed source set and a complete-graph proof.
        direct_set=(action=='notes.create' or action=='back' and e.get('input_route')=='general_app_back_v6')
        if literal and not direct_set:
            # The exact original child above carries replay_allowed=False. Ordinary
            # AX does not publish a top-level value; a present value must still be
            # the Boolean False. Direct and legacy receipts keep their old contract.
            need('replay_allowed' not in e or e['replay_allowed'] is False,'ORDINARY_AX_REPLAY_CONTRACT')
            need('input_route' not in e and 'window_set_sha256' not in e,'ORDINARY_AX_RECEIPT_SHAPE')
            exact(e,{'source_graph_sha256':source['graph_sha256'],
                'source_window_set_sha256':source['window_set_sha256'],
                'target_continuity':'unchanged_complete_graph'},'AX_COMPLETE_SOURCE_FRAME')
            effect_set=e['source_window_set_sha256']
        else:
            exact(e,{'replay_allowed':False},'DIRECT_OR_LEGACY_REPLAY_CONTRACT')
            effect_set=e.get('window_set_sha256')
        need(last_return<=source['started_elapsed_ms']<=source['finished_elapsed_ms']<=fresh['started_elapsed_ms']
             and all(source[k]==fresh[k]==e[k] for k in ('display_id','window_id','task_id_android'))
             and e['graph_sha256']==fresh['graph_sha256'] and effect_set==fresh['window_set_sha256']
             and (not literal or source['graph_sha256']==fresh['graph_sha256']
                  and source['window_set_sha256']==fresh['window_set_sha256'])
             and source['window_after']['task_token_id']==fresh['window_after']['task_token_id']
             and source['window_after']['parent_task_id']==fresh['window_after']['parent_task_id']
             and same_json(e['window_ownership'],fresh['window_after']),'FRESH_OWNED_EFFECT_FRAME')
        if index==1:
            need(fp['home'] and fp['matches']==0 and source['graph_sha256']==fresh['graph_sha256'],'FRESH_NEW_NOTE_HOME')
            exact(e,{'node_id':None,'node_path':None,'input_route':'general_app_notes_create_v10',
                'text_sha256':sha(proposal['content']),'text_utf8_bytes':len(proposal['content'].encode()),
                'title_sha256':sha(proposal['title'])},'FIXED_PUBLIC_INTENT_EFFECT')
            draft=public_draft(data,p,b,c,identity,e,child,fresh,proposal,deadline)
        elif action=='type':
            node=fp['body_node']
            need(fp['editor'] and fp['title']==proposal['title'] and fp['body']==proposal['content']+'\n'*40
                 and node==child['node_id']==srcpage['body_node'] and node in source['editable_nodes']
                 and node in fresh['editable_nodes'] and e.get('node_id')==node
                 and e.get('proposed_node_id')==node and e.get('node_path')==fp['rows'][node]['path'],
                 'FRESH_ORIGINAL_BODY_EDIT_NODE')
            exact(e,{'text_sha256':sha(proposal['content']),'text_utf8_bytes':len(proposal['content'].encode()),
                'target_continuity':'unchanged_complete_graph'},'EXACT_OWNER_BODY_EFFECT')
        elif action=='back':need(exact_page(fp,proposal),'FRESH_DRAFT_BACK')
        else:
            need(fp['home'] and fp['matches']==1 and fp['row']==child['node_id']
                 and e['node_id']==child['node_id'] and e.get('node_path')==fp['rows'][fp['row']]['path']
                 and child['node_id'] in source['click_nodes'] and e['node_id'] in fresh['click_nodes'],'FRESH_EXACT_REOPEN_NODE')
            exact(e,{'source_graph_sha256':source['graph_sha256'],'source_window_set_sha256':source['window_set_sha256']},'REOPEN_SOURCE_GRAPH')
        audit=e.get('final_input_read')
        exact(audit,{'schema':'hepta.general-app-final-input-read.v1','complete':True,'freshness_ms':2500,
            'freshness_origin':'actual_final_read_start','expected_graph_sha256':fresh['graph_sha256'],
            'expected_window_set_sha256':fresh['window_set_sha256'],'proof_renewed':False,'input_or_model_replayed':False,
            'graph_reads':1,'original_window_ownership':fresh['window_after']},'FINAL_INPUT_READ')
        a,z,until,ret=(audit.get('started_elapsed_ms'),audit.get('finished_elapsed_ms'),
            audit.get('read_deadline_elapsed_ms'),e.get('finished_elapsed_ms'))
        need(all(integer(x) for x in (a,z,until,ret,audit.get('original_preparation_deadline_elapsed_ms')))
             and fresh['finished_elapsed_ms']<=a<=z<until<=min(deadline,c['deadline'],
                fresh['window_after']['expires_elapsed_ms'],audit['original_preparation_deadline_elapsed_ms'])
             and z-a<2500 and z<=ret<deadline,'FINAL_INPUT_CLOCK')
        if audit.get('complete_graph_equality_required') is True:
            need(audit.get('graph_sha256')==fresh['graph_sha256'],'FINAL_COMPLETE_GRAPH')
        else:
            need(not literal and action=='click','CREATE_BACK_TYPE_FULL_GRAPH_REQUIRED')
            exact(audit,{'complete_graph_equality_required':False,'target_continuity':'same_live_ax_identity_and_subtree',
                'prepared_node_id':e['node_id']},'FINAL_NODE_CONTINUITY')
            need(match(r'n[1-9][0-9]{0,4}',audit.get('current_node_id'))
                and match(r'0(?:/[0-9]+)*',audit.get('current_node_path')),'FINAL_CURRENT_NODE')
        need(audit.get('window_set_sha256')==fresh['window_set_sha256'],'FINAL_WINDOWS')
        last_return=ret
        if pos+1<len(read_order):need(ret<=views[read_order[pos+1]]['started_elapsed_ms'],'POST_RETURN_READ')
    need(source_positions[0]==0 and all(0<z-a<=3 for a,z in zip(source_positions,source_positions[1:]))
         and 0<len(reads)-2-source_positions[-1]<=3,'BOUNDED_READINESS_POSITIONS')
    final_a,final_b=(views[x] for x in read_order[-2:])
    pa,pb=(pages[x] for x in read_order[-2:])
    need(last_return<=final_a['started_elapsed_ms'] and exact_page(pa,proposal) and exact_page(pb,proposal)
         and all(final_a[k]==final_b[k] for k in ('window_id','graph_sha256','window_set_sha256'))
         and pa['title']==pb['title'] and pa['body']==pb['body'],'TWO_DISTINCT_STABLE_REOPEN_READS')
    exact(w,{'raw_readback_body_sha256':sha(pb['body']),'expected_body_sha256':sha(proposal['content'])},'PRESERVED_BODY')
    if literal:
        exact(w,{'body_replacement_source_sha256':replacement_source_sha,
            'body_replacement_extra_lf':40 if replaced else 0},'EXACT_REPLACEMENT_PROVENANCE')
    progress={'schema':'hepta.general-moto-public-draft-progress.v1','workflow_id':wid,'binding':b,
        'public_intent_accepted':True,'created_editor_title_body_observed':True,'leave_editor_accepted':True,
        'unique_title_reopen_accepted':True,'two_fresh_reopen_reads_verified':True,'blank_editor_observed':False,
        'title_typed_by_ax':False,'body_typed_by_ax':replaced,'replay_allowed':False,'retired':True,
        'workflow_deadline_elapsed_ms':deadline,'original_run_deadline_elapsed_ms':c['deadline']}
    if literal:progress.update(body_replacement_attempted=replaced,body_replacement_accepted=replaced)
    exact(w.get('progress'),progress,'PUBLIC_DRAFT_PROGRESS',True)
    last=terminal.get('last_observation_id')
    need(exact_id(last) and last not in views and last!=b['request_observation_id'],'INDEPENDENT_TASK_FINAL')
    current=_R.observation(data,p+'observation-'+last+'.json',c,terminal['last_observation_sha256'])
    cp=page(current,proposal['title'])
    need(current['started_elapsed_ms']>=final_b['finished_elapsed_ms'] and exact_page(cp,proposal)
         and all(current[k]==final_b[k] for k in ('graph_sha256','window_set_sha256','window_id','task_id_android'))
         and current['window_after']['task_token_id']==final_b['window_after']['task_token_id']
         and cp['title']==pb['title'] and cp['body']==pb['body'],'INDEPENDENT_FINAL_RAW_VALUES')
    readback=terminal.get('result_proof')
    need(same_json(current.get('goal_proof'),readback) and current.get('goal_verified') is True,'FINAL_GOAL_JOIN')
    exact(readback,{'schema':'hepta.general-moto-notes-saved-reopened-ax.v1','verified':True,
        'verification_scope':'original public SEND draft; actual leave, unique-title reopen and two fresh owned editor reads',
        'owner_sha256':b['owner_sha256'],'target_sha256':b['target_sha256'],'graph_sha256':current['graph_sha256'],
        'window_set_sha256':current['window_set_sha256'],'title_node':cp['title_node'],'body_node':cp['body_node'],
        'raw_title':cp['title'],'raw_body':cp['body'],
        'body_normalization':'exact or one additional WebView document terminal LF; OWNER unchanged',
        'raw_body_sha256':sha(cp['body']),'model_report_is_proof':False,'database_byte_equality_claimed':False,
        'title_typed_by_ax':False,'body_typed_by_ax':replaced,'workflow':w},'SAVED_REOPENED_RAW_PROOF')
    pr=readback.get('progress')
    exact(pr,{'owner_sha256':b['owner_sha256'],'exact_title_body_task':True,'explicit_write_forbidden':False,
        'local_write_requested':True,'quoted_payload_is_authority':False,'labelled_payload_is_authority':False,
        'title_type_accepted':False,'body_type_accepted':replaced,'blank_editor_observed':False,
        'moto_public_intent_workflow':progress},'NO_SYNTHETIC_AX_TYPING')
    return {'schema':'hepta.host-moto-notes-public-draft-completion.v1','verified':True,'task_id':task,'workflow_id':wid,
        'parent_model_run_id':mid,'model_decisions':1,'accepted_tool_children':len(actions),'draft_receipt':draft,
        'title_sha256':sha(proposal['title']),'content_sha256':sha(proposal['content']),'raw_body_sha256':sha(cp['body']),
        'title_typed_by_ax':False,'body_typed_by_ax':replaced,'model_reported_complete':False,'physical_input_count':0,
        'cleanup_proof_from_original_controller':True,'proof_grants_input_or_cleanup_authority':False,
        'database_byte_equality_claimed':False,'model_source':model_source,'sources':paths+[native_path]}

