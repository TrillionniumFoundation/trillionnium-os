"One calculator task, additional to every original actual226 receipt check.\n\nNo transport or action authority is implemented here. The expected number is\nan offline oracle; it is deliberately absent from the model's OWNER prompt.\n"
import hashlib
import json
import generic_contract216 as scope

REVISION = 'hepta228.automatic-calculator-137x29.v1'
CASE = 'general-calculator-137x29'
PACKAGE = 'com.motorola.cn.calculator'
PROFILES = ('qwen3.5-4b-q4_0', 'lfm3-1.7b-qad-q4_0', 'lfm2.5-8b-a1b-q4_0', 'minicpm47-35b-a3b-mobi047')
TARGET = dict(schema='hepta.explicit-profile-target.v2', user=10, serial=10,
    parent=0, uid=1010383, package=PACKAGE,
    component=PACKAGE + '/' + PACKAGE + '.Calculator', version=601500,
    apks={'base': '82b3399dcc5aa3c6c54f8eac65221a61a1aadb9420031bf2cd90a7523541e1e8'},
    signers=['c463fa2a0351086dd6328d9daf6218146ee1651521c1cb6b4c538f85eeec7a3c'])
KEYS = ('clear', '1', '3', '7', 'multiply', '2', '9', 'equals')
ALIASES = {'AC': 'clear', 'ac': 'clear', 'C': 'clear', 'c': 'clear',
           'CE': 'clear', 'ce': 'clear', '清除': 'clear',
           '1': '1', '１': '1', '3': '3', '３': '3', '7': '7', '７': '7',
           '2': '2', '２': '2', '9': '9', '９': '9',
           '×': 'multiply', '*': 'multiply', '=': 'equals', '乘': 'multiply', '等于': 'equals'}
LOCALIZED_KEY_RESOURCES = {'乘': PACKAGE + ':id/op_mul', '等于': PACKAGE + ':id/eq'}
RESULT_TEXT = ('3973', '3,973')
OWNER = ('在计算器应用中通过页面按键计算137×29。'
    '只允许打开、点击、等待、结束。先用清除键清除当前算式，'
    '再依次点击1、3、7、乘号、2、9、等号。不输入，不滚动。'
    '读取计算器屏幕实际显示的结果，最终summary仅输出该十进制整数结果，'
    '保留页面使用的千位分隔符；不得用心算或模型自报代替屏幕结果。'
    '如果按键不可见或出现协议、登录、权限确认，报告受阻并停止。'
    '不接受协议，不登录，不授予权限，不删除历史，不修改设置。')


def encode(value):
    return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def goal(value):
    scope.need(type(value) is dict and set(value) == {'schema', 'model_profile'}
        and value['schema'] == REVISION + '.goal' and value['model_profile'] in PROFILES,
        'one exact calculator task and supported local text profile required')
    return value


def case_spec(cases, value):
    value = goal(value); profile = value['model_profile']
    scope.need(all(x not in OWNER for x in RESULT_TEXT), 'expected answer must not enter OWNER')
    return dict(case_id=CASE, route='general', target_package=PACKAGE, target_user=10,
        instruction=OWNER, instruction_sha256=sha(OWNER.encode()), test_note=None,
        expected_profile=profile, expected_compute='npu', compute='npu',
        expected_runtime=cases.runtime(profile), order_or_payment_claimed=False,
        acceptance_scope='one user10 calculator keypad computation 137x29 with new stable owned AX result 3973, same-task NPU prompt/output and original joint cleanup; no whole-App claim',
        calculator_goal_sha256=sha(encode(value)))


def validate_case(value, spec):
    scope.need(type(value) is dict and all(value.get(k) == v for k, v in spec.items()),
        'exact calculator owner/profile/runtime/goal/target binding differs')
    return spec


def runtime_contract(e, binding, value):
    value = goal(value)
    target, selected = e.selection(binding['selection_wire'])
    scope.need(target['package']==PACKAGE,'model selected another App; this semantic oracle cannot apply')
    scope.need(target == binding.get('target') and all(target.get(k) == v for k, v in TARGET.items()),
        'actual model-selected user10 calculator installation differs from verified installation')
    actual, selected, label = scope.selection_identity(e, binding['selection_wire'])
    scope.need(actual == target and selected['kind'] == 'explicit-v2',
        'calculator requires its real additional-App choice, not a fabricated compiled target')
    #250 explicit App routing is a separate, exact original source.  It never
    # manufactures a routing model request or substitutes a hash for one.
    explicit_keys=('routing_explicit_sha256','routing_explicit_original','routing_explicit')
    if any(binding.get(key) is not None for key in explicit_keys):
        import routing228 as routing
        from controller250_contract import read as read_original
        scope.need(all(binding.get(key) is None for key in
            ('routing_model_sha256','routing_model_original','routing_model')),
            'one original App selection source required; explicit and model cannot mix')
        explicit_sha=e.hash_value(binding.get('routing_explicit_sha256'))
        e.hash_value(binding.get('runtime_sha256'));e.hash_value(binding.get('routing_offer_sha256'))
        offer_raw=read_original(binding['routing_offer_original'])
        explicit_raw=read_original(binding['routing_explicit_original'])
        scope.need(e.sha(offer_raw)==binding['routing_offer_sha256']
            and e.sha(explicit_raw)==binding['routing_explicit_sha256'],
            'immutable original App selection source bytes changed')
        offered=routing.offer(offer_raw,binding)
        resolved,chosen=routing.explicit_record(offered,explicit_raw,binding)
        scope.need(offered==binding.get('routing_offer') and resolved==binding.get('routing_explicit')
            and chosen==binding.get('routing_chosen') and offered['task_id']==binding.get('routing_task_id')
            and resolved['selection_wire']==binding['selection_wire']
            and resolved['target_sha256']==target['sha256'],
            'explicit original owner/catalogue/installation differs from this task')
        contract=dict(schema='hepta250.explicit-calculator-runtime-scope.v1',goal=value,
            identity=dict(selection_wire=binding['selection_wire'],target=target,label=label),
            original_routing_model_sha256=None,
            original_explicit_selection_sha256=binding['routing_explicit_sha256'],
            original_offer_sha256=binding['routing_offer_sha256'],
            original_runtime_sha256=binding['runtime_sha256'],
            selection_source='deterministic_explicit_target',model_selected_app=False,
            host_selected_app=False,routing_model_request_count=0,grants_action_authority=False)
        contract['sha256']=sha(encode(contract));return contract
    e.hash_value(binding.get('routing_model_sha256')); e.hash_value(binding.get('runtime_sha256'))
    value = dict(schema=REVISION + '.runtime-scope', goal=value,
        identity=dict(selection_wire=binding['selection_wire'], target=target, label=label),
        original_routing_model_sha256=binding['routing_model_sha256'],
        original_runtime_sha256=binding['runtime_sha256'],
        selection_source='actual228 local-model proposal and installed catalogue resolve; no manual preference')
    value['sha256'] = sha(encode(value)); return value


def require_armed(e, binding, spec, value, plan_sha):
    validate_case(binding, spec)
    scope.need(binding.get('plan_sha256') == plan_sha, 'automatic scope belongs to another PLAN')
    scope.need(binding.get('calculator_scope_binding') == dict(schema=REVISION + '.armed-declaration',
        plan_sha256=plan_sha, goal_sha256=spec['calculator_goal_sha256']),
        'original automatic task declaration differs')
    # The installation exists only after the actual model reply and catalogue
    # resolve. Arm cannot assert a manually selected installation in advance.
    return runtime_contract(e, binding, value)


def semantic(node, nodes):
    # Actual226 Node.semantic order, for bounded ordinary calculator keys only.
    for key in ('description', 'text', 'hint'):
        if node.get(key): return node[key]
    labels = set()
    for child in nodes:
        if child.get('parent') == node['id'] and child.get('visible') is True:
            value = child.get('text') or child.get('description')
            if value: labels.add(value)
    return next(iter(labels)) if len(labels) == 1 else ''


def result_rows(ob):
    rows = []
    for node in ob['nodes']:
        if (node.get('window') != ob['window_id'] or node.get('visible') is not True
            or node.get('password') is not False or node.get('clickable') is not False
            or 16 in node.get('actions', [])):
            continue
        # Text/description only, never hint, OWNER, a model summary or a button.
        for key in ('text', 'description'):
            if node.get(key) in RESULT_TEXT:
                rows.append(dict(node_id=node['id'], path=node.get('path'), field=key,
                    text=node[key], resource=node.get('resource'), editable=node.get('editable')))
    return rows


def observed_key(label,node,nodes):
    """Additional localized aliases only for the pinned Calculator's real keys.

    runtime_contract has already checked the complete installation. A description
    alone, another resource, a parent label or a hint cannot create a key alias.
    """
    if label in LOCALIZED_KEY_RESOURCES and not (
        node.get('resource') == LOCALIZED_KEY_RESOURCES[label]
        and node.get('class') == 'android.widget.ImageButton'
        and node.get('description') == label and node.get('text') == '' and node.get('hint') == ''
        and type(node.get('children')) is int and node['children'] == 0
        and all(node.get(k) is True for k in ('visible','enabled','clickable'))
        and all(node.get(k) is False for k in ('editable','password','scrollable','checkable'))
        and 16 in node.get('actions',[]) and semantic(node,nodes) == label):
        return None
    return ALIASES.get(label)


def terminal_scope(e, files, binding, check, contract):
    result = e.object_bytes(files['RESULT.json'])
    obs = {n[12:-5]: e.object_bytes(raw) for n, raw in files.items() if n.startswith('observation-')}
    models = {n[6:-5]: e.object_bytes(raw) for n, raw in files.items() if n.startswith('model-')}
    outcomes = [e.object_bytes(raw) for n, raw in files.items()
                if n.startswith('attempt-') and n.endswith('.result.json')]
    reasons = []; actions = {}; done = []; gates = []; receipts = []; proposals = {}
    for oid, ob in obs.items():
        unused, gate = scope.observation_labels(e, ob, PACKAGE)
        if gate['blocked']: gates.append(dict(observation_id=oid, **gate))
    for run, model in models.items():
        action = e.object_bytes(model['raw'].encode(), 16384); actions[run] = action
        scope.need(action.get('package') == PACKAGE and action.get('observation_id') == model['observation_id']
            and action['observation_id'] in obs, 'calculator model/observation/target differs')
        kind = action.get('action')
        if kind == 'done': done.append((run, action))
        elif kind == 'click':
            if action.get('node_label') not in ALIASES:
                reasons.append('model proposed a non-calculator key')
            elif action['node_label'] in LOCALIZED_KEY_RESOURCES:
                nodes=obs[action['observation_id']]['nodes']
                keys=[n for n in nodes if n.get('id')==action.get('node_id')]
                if len(keys)!=1 or observed_key(action['node_label'],keys[0],nodes) is None:
                    reasons.append('localized calculator label is not bound to its original installed key resource')
        elif kind != 'wait': reasons.append('model proposed an action outside calculator clicks/wait/done')
        proposals[run] = dict(action=kind, observation_id=action['observation_id'],
            node_id=action.get('node_id'), node_label=action.get('node_label'))
    outcomes.sort(key=lambda a: (a.get('finished_elapsed_ms', -1), a['attempt_id']))
    actual_keys = []
    if len(outcomes) != len(KEYS): reasons.append('exact clear,137,multiply,29,equals action sequence is missing')
    scope.need(len({a['model_run_id'] for a in outcomes}) == len(outcomes), 'one model proposal cannot authorize multiple calculator actions')
    for index, row in enumerate(outcomes):
        action = actions[row['model_run_id']]; before = obs[row['observation_id']]; fresh = obs[row['fresh_observation_id']]
        scope.need(row.get('action') == action.get('action') and row.get('node_id') == action.get('node_id')
            and row['observation_id'] == action['observation_id'] and row.get('target_sha256') == binding['target']['sha256']
            and row.get('graph_sha256') == before.get('graph_sha256') == fresh.get('graph_sha256')
            and row.get('display_id') == before['display_id'] == fresh['display_id'] > 1
            and row.get('window_id') == before['window_id'] == fresh['window_id']
            and row.get('task_id_android') == before['task_id_android'] == fresh['task_id_android'],
            'calculator action does not bind its model and unchanged owned fresh graph')
        scope.need(fresh['started_elapsed_ms'] >= before['finished_elapsed_ms']
            and row['finished_elapsed_ms'] >= fresh['finished_elapsed_ms']
            and (not index or before['started_elapsed_ms'] >= outcomes[index-1]['finished_elapsed_ms']),
            'calculator action/observation order differs')
        nodes = [n for n in fresh['nodes'] if n.get('id') == row.get('node_id')]
        scope.need(len(nodes) == 1 and nodes[0].get('visible') is True and nodes[0].get('enabled') is True
            and nodes[0].get('clickable') is True and nodes[0].get('password') is False
            and nodes[0].get('window') == fresh['window_id'] and 16 in nodes[0].get('actions', [])
            and semantic(nodes[0], fresh['nodes']) == action.get('node_label'),
            'calculator key is not the actual observed clickable node')
        key = observed_key(action.get('node_label'),nodes[0],fresh['nodes']); actual_keys.append(key)
        if not (row.get('action') == 'click' and row.get('dispatch_attempted') is True
                and row.get('accepted') is True and row.get('error') is None
                and row.get('requires_human_confirmation') is False and row.get('confirmation_nonce') is None):
            reasons.append('calculator action was not an accepted ordinary unconfirmed key click')
        receipts.append(dict(attempt_id=row['attempt_id'], model_run_id=row['model_run_id'],
            key=key, actual_label=action.get('node_label'), before_observation_id=row['observation_id'],
            fresh_observation_id=row['fresh_observation_id'], finished_elapsed_ms=row['finished_elapsed_ms']))
    if tuple(actual_keys) != KEYS: reasons.append('actual calculator keys differ from the requested computation')
    last_id = result.get('last_observation_id'); done_run = None; summary = None
    planning_rows = []; final_rows = []; reset_observation = None
    if len(done) != 1 or last_id not in obs:
        reasons.append('one completed model report and a fresh final AX observation are required')
    else:
        done_run, action = done[0]; planned = obs[action['observation_id']]; final = obs[last_id]
        scope.need(final['started_elapsed_ms'] >= planned['finished_elapsed_ms'], 'final calculator AX predates the report observation')
        if outcomes and planned['started_elapsed_ms'] < outcomes[-1]['finished_elapsed_ms']:
            reasons.append('model result report predates the final calculator input')
        summary = action.get('summary'); planning_rows = result_rows(planned); final_rows = result_rows(final)
        if not (action.get('status') == 'success' and summary == result.get('model_summary')
            and summary in RESULT_TEXT and summary in {r['text'] for r in planning_rows}
            and summary in {r['text'] for r in final_rows}):
            reasons.append('actual calculator result 3973 is not stable in both owned AX observations and the exact model report')
        if len(outcomes) >= 2:
            reset_observation = outcomes[1]['observation_id']
            if result_rows(obs[reset_observation]): reasons.append('3973 was already visible immediately after clear; new computation is unproven')
        else: reasons.append('no post-clear calculator observation')
    if gates: reasons.append('login or consent gate observed; no consent or account action is authorized')
    if result.get('model_reported_complete') is not True or result.get('error') is not None:
        reasons.append('task did not complete normally')
    check['independent_calculator_check'] = dict(schema=REVISION + '.result',
        expected_expression='137*29', expected_result='3973', expected_result_sent_in_owner=False,
        requested_scope_verified=False, ax_scope_consistent=not reasons, reasons=reasons,
        actual_keys=actual_keys, action_receipts=receipts, model_run_id=done_run, model_summary=summary,
        planning_result_nodes=planning_rows, final_result_nodes=final_rows, last_observation_id=last_id,
        reset_observation_id=reset_observation, model_proposals=proposals, native_checked_run_ids=[],
        native_prompt_bound_result=False, native_prompt_binding_still_required=True,
        gate_observations=gates, app_goal_verified_preserved=check['app_goal_verified'],
        app_accepted=False, all_apps_accepted=False, login_or_consent_accepted=False, phone_operations=0,
        proof_scope='this exact observed calculator computation only; not general mathematical or App capability')
    check['calculator_contract_sha256'] = contract['sha256']; return check


def native_scope(e, prompt_raw, model, binding, check):
    prompt = e.object_bytes(prompt_raw, 65536); value = check['independent_calculator_check']
    run = model['model_run_id']; proposal = value['model_proposals'][run]
    scope.need(prompt.get('task_schema') == 'hepta.general-app-task.v1'
        and prompt.get('owner') == binding['instruction'] and prompt.get('package') == PACKAGE
        and prompt.get('observation_id') == model['observation_id'] == proposal['observation_id'],
        'actual native calculator prompt owner/target/observation differs')
    labels, content = prompt.get('target_labels'), prompt.get('untrusted_screen_content')
    scope.need(type(labels) is dict and type(content) is list and all(type(r) is dict for r in content),
        'actual native calculator screen projection is missing')
    if proposal['action'] == 'click':
        scope.need(proposal['node_id'] in prompt.get('allowed_click', [])
            and labels.get(proposal['node_id']) == proposal['node_label'], 'calculator click was not offered by actual native prompt')
    if run == value['model_run_id']:
        allowed = {(r['node_id'], r['text']) for r in value['planning_result_nodes']}
        value['native_prompt_bound_result'] = any((r.get('id'), r.get('label')) in allowed
            and r.get('label') == value['model_summary'] for r in content)
        if not value['native_prompt_bound_result']: value['reasons'].append('actual native prompt did not contain the observed calculator result node')
    scope.need(run not in value['native_checked_run_ids'], 'calculator native request cannot be counted twice')
    value['native_checked_run_ids'].append(run); value['native_checked_run_ids'].sort()
    complete = set(value['native_checked_run_ids']) == set(value['model_proposals'])
    value['native_prompt_binding_still_required'] = not complete
    value['requested_scope_verified'] = complete and value['ax_scope_consistent'] and value['native_prompt_bound_result']
    return dict(native_prompt_owner_target_observation_verified=True,
        native_click_offer_verified=proposal['action'] == 'click', calculator_native_scope_verified=True)


def business_passed(check):
    value = check.get('independent_calculator_check') or {}
    return (check.get('case_id') == CASE and check.get('terminal_consistent') is True
        and check.get('native_software_request_binding_verified') is True
        and check.get('native_output_text_binding_verified') is True and check.get('model_rounds', 0) > 0
        and check.get('model_reported_complete') is True and check.get('error') is None
        and check.get('app_cleanup_known') is True and check.get('cancellation_worker_drained') is True
        and value.get('requested_scope_verified') is True and not value.get('gate_observations'))
