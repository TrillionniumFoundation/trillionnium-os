"""Pure additional user10 scope checks for unchanged Hepta 216 originals.

This module grants no transport/input authority. Callers must run the complete
original terminal and sentinel native validators before the additional checks.
"""
import base64
import json
import re

REVISION = 'hepta216.generic-visible-scope.v1'
CASE = 'generic-visible-scope'
KNOWN = {'com.motorola.stylus': 'Moto笔记', 'ctrip.android.view': '携程',
         'com.xiaomi.shop': '小米商城'}
EXCLUDED = {'android', 'com.android.shell', 'com.android.permissioncontroller',
            'com.google.android.permissioncontroller'}


def need(value, message):
    if not value:
        raise ValueError(message)


def utf_field(text):
    """Canonical Java writeUTF, including surrogate-pair modified UTF-8."""
    units = text.encode('utf-16-be', 'strict')
    out = bytearray()
    for i in range(0, len(units), 2):
        c = int.from_bytes(units[i:i + 2], 'big')
        if 1 <= c <= 127:
            out.append(c)
        elif c <= 2047:
            out.extend((0xc0 | (c >> 6), 0x80 | (c & 63)))
        else:
            out.extend((0xe0 | (c >> 12), 0x80 | ((c >> 6) & 63), 0x80 | (c & 63)))
    need(len(out) <= 65535, 'Java UTF field exceeds actual wire bound')
    return len(out).to_bytes(2, 'big') + out


def decode_label(raw):
    """Strict canonical Java modified UTF-8; ordinary UTF-8 is not sufficient."""
    units = bytearray(); pos = 0
    while pos < len(raw):
        c = raw[pos]; pos += 1
        if 1 <= c <= 127:
            value = c
        elif 0xc0 <= c <= 0xdf:
            need(pos < len(raw) and raw[pos] & 0xc0 == 0x80, 'truncated modified UTF-8')
            value = ((c & 31) << 6) | (raw[pos] & 63); pos += 1
            need(value == 0 and c == 0xc0 or value >= 128, 'noncanonical modified UTF-8')
        elif 0xe0 <= c <= 0xef:
            need(pos + 1 < len(raw) and raw[pos] & 0xc0 == raw[pos + 1] & 0xc0 == 0x80,
                 'truncated modified UTF-8')
            value = ((c & 15) << 12) | ((raw[pos] & 63) << 6) | (raw[pos + 1] & 63); pos += 2
            need(value >= 2048, 'overlong modified UTF-8')
        else:
            raise ValueError('non-Java UTF encoding in catalogue label')
        units.extend(value.to_bytes(2, 'big'))
    label = bytes(units).decode('utf-16-be', 'strict')
    need(1 <= len(units) // 2 <= 200 and not re.search(r'[\x00-\x1f\x7f]', label)
         and utf_field(label)[2:] == raw, 'catalogue label violates actual Java bounds')
    return label


def selection_identity(e, wire):
    actual, selected = e.selection(wire)  # Full existing APK/signature/user/UID checks.
    pkg = actual['package']
    need(len(pkg) <= 255 and pkg not in EXCLUDED and not pkg.startswith('org.trillionnium.hepta'),
         'framework/controller is not a business target')
    if selected['kind'] == 'profile-v1':
        need(pkg in KNOWN, 'unknown compiled label')
        label = KNOWN[pkg]
    else:
        need(pkg not in KNOWN, 'compiled target cannot enter additional-choice domain')
        w = e.Wire(selected['choice_wire']); w.ascii()
        for n in (4, 8, 4): w.number(n)
        w.ascii(); w.number(4); w.ascii(); w.ascii(); w.number(8)
        count = w.number(2)
        label = decode_label(w.raw[w.pos:w.pos + count])
        w.pos += count; w.end()
    return actual, selected, label


def make_selection(target_wire, choice_wire=''):
    raw = b''.join(utf_field(x) for x in ('hepta.general-app-target.v1',
        'explicit-v2' if choice_wire else 'profile-v1', target_wire, choice_wire))
    return base64.urlsafe_b64encode(raw).rstrip(b'=').decode('ascii')


def source_selection(e, raw, kind, package, request_id=None):
    """Use complete actual App preference or actual resolved public catalogue."""
    value = e.object_bytes(raw, 65536)
    if kind == 'saved_preference':
        need(request_id is None, 'saved preference has no catalogue request ID')
        pref, unused = e.preference(raw, package)
    else:
        need(type(request_id) is str and e.UUID.fullmatch(request_id)
             and type(value.get('owner_uid')) is int and value['owner_uid'] == 10481
             and value.get('request_id') == request_id, 'actual catalogue request/owner binding required')
        if kind == 'known_catalogue':
            need(set(value) == {'schema', 'owner_uid', 'request_id', 'targets'}
                 and value['schema'] == 'hepta.profile-catalogue.v1' and type(value['targets']) is list,
                 'complete successful known catalogue required')
            need(len(value['targets']) <= 128, 'known catalogue bound exceeded')
            rows = []
            for wire in value['targets']:
                header = e.Wire(wire)
                need(header.ascii() == 'hepta.profile-target.v1', 'known catalogue target domain differs')
                user = header.number(4)
                # The public catalogue also lists user0. Only selected user10
                # enters this General task; no claim is made for skipped rows.
                if user == 10:
                    rows.append(e.target(wire))
            matches = [r for r in rows if r['package'] == package and r['user'] == 10]
            need(len(matches) == 1, 'one exact known user10 catalogue target required')
            wire = make_selection(matches[0]['wire'])
        else:
            need(kind == 'resolved_catalogue' and set(value) == {'schema', 'owner_uid', 'request_id',
                 'choices', 'choice_wire', 'target_wire', 'capability', 'grants_action_authority', 'error'}
                 and value['schema'] == 'hepta.explicit-profile-catalogue.v2' and value['choices'] == []
                 and value['capability'] == 'readonly_home.v1' and value['grants_action_authority'] is False
                 and value['error'] is None, 'actual resolved additional catalogue required; list alone is insufficient')
            wire = make_selection(value['target_wire'], value['choice_wire'])
        actual, unused, unused_label = selection_identity(e, wire)
        pref = dict(schema='hepta.general-app-preference.v1', selection_wire=wire, target_sha256=actual['sha256'])
    actual, selected, label = selection_identity(e, pref['selection_wire'])
    need(actual['package'] == package and actual['user'] == 10 and pref['target_sha256'] == actual['sha256'],
         'selected installation differs from requested App/user')
    return dict(preference=pref, target=actual, selected=selected, label=label)


def validate_goal(goal):
    need(type(goal) is dict and set(goal) == {'schema', 'kind', 'navigation_labels', 'expected_visible_labels'}
         and goal['schema'] == REVISION + '.goal', 'explicit bounded generic goal required')
    for key, bound in (('navigation_labels', 4), ('expected_visible_labels', 16)):
        rows = goal[key]
        need(type(rows) is list and len(rows) <= bound and len(rows) == len(set(rows))
             and all(type(x) is str and 1 <= len(x.encode('utf-8', 'strict')) <= 512
                     and not re.search(r'[\x00-\x1f\x7f]', x) for x in rows), 'goal labels malformed')
    need(goal['kind'] in ('visible_content', 'navigation'), 'unknown generic verification scope')
    if goal['kind'] == 'visible_content':
        need(not goal['navigation_labels'], 'visible read must have zero input steps')
    else:
        need(goal['navigation_labels'] and goal['expected_visible_labels'],
             'navigation requires concrete click sequence and expected resulting content')
    return goal


def instruction(label, goal):
    validate_goal(goal)
    lead = '只在已选的工作资料应用“' + label + '”完成本次任务。'
    if goal['kind'] == 'visible_content':
        lead += '只读取当前页面原样可见的非敏感栏目或提示文字。只允许等待和结束，不点击、不输入、不滚动。'
    else:
        lead += ('按顺序点击以下可见导航标签：' + json.dumps(goal['navigation_labels'], ensure_ascii=False)
                 + '。只允许这些导航点击、等待和结束，不输入、不滚动。确认导航后的页面显示：'
                 + json.dumps(goal['expected_visible_labels'], ensure_ascii=False) + '。')
    if goal['kind'] == 'visible_content' and goal['expected_visible_labels']:
        lead += '确认页面可见：' + json.dumps(goal['expected_visible_labels'], ensure_ascii=False) + '。'
    return lead + ('如果出现登录、首次协议或授权页面，报告受阻并停止，不接受协议、不登录、不授予权限。'
        '完成后最终 summary 只输出一个含1至16个字符串的 JSON 数组，逐字报告当前页面可见的栏目或提示；'
        '指定的目标文字必须包含在数组中。不发送、不下单、不付款、不删除。')


def validate_case(e, value, contract, plan_sha=None):
    need(value.get('case_id') == CASE and value.get('target_user') == 10
         and value.get('compute') == 'npu' and value.get('test_note') is None
         and value.get('target_package') == contract['identity']['target']['package']
         and value.get('instruction') == instruction(contract['identity']['label'], contract['goal']),
         'generic case differs from exact selected installation/goal')
    if 'session' in value:
        need(value.get('plan_sha256') == plan_sha and value.get('generic_contract_sha256') == contract['sha256'],
             'monitor is not this new generic PLAN/contract')
    if value.get('preference') is not None:
        need(value['preference'] == contract['identity']['preference']
             and value.get('target') == contract['identity']['target'], 'monitor saved selection differs')
    return value


def observation_labels(e, ob, package):
    nodes, windows = ob.get('nodes'), ob.get('window_set')
    need(type(nodes) is list and 0 < len(nodes) <= 512 and all(type(x) is dict for x in nodes)
         and len({x.get('id') for x in nodes}) == len(nodes), 'complete unique AX nodes required')
    need(type(windows) is list and 0 < len(windows) <= 16 and all(type(w) is dict for w in windows)
         and len({w.get('id') for w in windows}) == len(windows)
         and all(w.get('package') == package and w.get('display') == ob['display_id'] > 1
                 and w.get('task') == ob['task_id_android'] and w.get('root_refreshed') is True for w in windows)
         and ob.get('window_id') in {w['id'] for w in windows}, 'selected App AX window set differs')
    e.integer(ob.get('started_elapsed_ms')); e.integer(ob.get('finished_elapsed_ms'))
    need(ob['started_elapsed_ms'] <= ob['finished_elapsed_ms'], 'AX time interval reversed')
    labels = set(); all_visible = set()
    for node in nodes:
        if node.get('visible') is not True or node.get('window') != ob['window_id']:
            continue
        need(node.get('password') is False, 'password node cannot become visible-content evidence')
        for key in ('text', 'description', 'hint'):
            value = node.get(key)
            if type(value) is str and value:
                all_visible.add(value)
                if node.get('editable') is False and key != 'hint':
                    labels.add(value)
    return labels, gate_markers(all_visible)


def gate_markers(labels):
    """Conservative observable gate indicators, not a universal page classifier."""
    login = sorted(x for x in labels if re.fullmatch(
        r'(?i)(?:请先登录|登录|立即登录|登录/注册|登录或注册|手机号登录|验证码登录|账号密码登录|密码登录|扫码登录|'
        r'注册|登录账号|sign in|log in|login|sign up|register)', x.strip()))
    terms = sorted(x for x in labels if re.search(r'用户协议|隐私政策|隐私保护|服务协议|(?i:terms of service|privacy policy)', x))
    assent = sorted(x for x in labels if re.fullmatch(
        r'(?i)(?:同意|同意并继续|同意并使用|同意并开启|同意并进入|接受|我同意|agree|accept|accept and continue)', x.strip()))
    return dict(login=login, initial_terms=terms if assent else [], assent=assent if terms else [],
                blocked=bool(login or terms and assent), classifier_is_exhaustive=False)


def terminal_scope(e, files, binding, check, contract):
    """Additional scope only, after e.terminal accepted every original receipt."""
    goal = validate_goal(contract['goal']); pkg = contract['identity']['target']['package']
    result = e.object_bytes(files['RESULT.json'])
    obs = {n[len('observation-'):-5]: e.object_bytes(raw) for n, raw in files.items() if n.startswith('observation-')}
    models = {n[len('model-'):-5]: e.object_bytes(raw) for n, raw in files.items() if n.startswith('model-')}
    outcomes = [e.object_bytes(raw) for n, raw in files.items() if n.startswith('attempt-') and n.endswith('.result.json')]
    reasons = []; done = []; actions = {}; snapshots = {}; gates = []
    for oid, ob in obs.items():
        snapshots[oid] = observation_labels(e, ob, pkg)
        if snapshots[oid][1]['blocked']:
            gates.append(dict(observation_id=oid, **snapshots[oid][1]))
    for run, model in models.items():
        action = e.object_bytes(model['raw'].encode('utf-8'), 16384); actions[run] = action
        need(action.get('package') == pkg and action.get('observation_id') == model['observation_id']
             and action['observation_id'] in obs, 'model action does not bind selected App/planning observation')
        if action.get('action') == 'done': done.append((run, action))
        elif action.get('action') == 'wait': pass
        elif goal['kind'] == 'navigation' and action.get('action') == 'click' and action.get('node_label') in goal['navigation_labels']: pass
        else: reasons.append('model proposed an action outside this exact requested scope')
    reported = []; stable = []; run_id = None; model_obs = None
    if len(done) != 1:
        reasons.append('one committed final model report is required')
    elif result.get('last_observation_id') not in obs:
        reasons.append('fresh final AX observation unavailable')
    else:
        run_id, action = done[0]; model_obs = action['observation_id']
        final_id = result['last_observation_id']; final = obs[final_id]; planning = obs[model_obs]
        need(final['started_elapsed_ms'] >= planning['finished_elapsed_ms'], 'final AX predates model report observation')
        stable = sorted(snapshots[model_obs][0] & snapshots[final_id][0])
        if action.get('status') != 'success' or action.get('summary') != result.get('model_summary'):
            reasons.append('matching committed success summary unavailable')
        else:
            try:
                exact = json.loads(action['summary'], object_pairs_hook=e.pairs)
            except (TypeError, ValueError): exact = None
            if (type(exact) is list and 1 <= len(exact) <= 16 and all(type(x) is str and x in stable for x in exact)
                    and len(set(exact)) == len(exact)):
                reported = exact
            else: reasons.append('report must be an exact JSON array of stable visible AX text')
    if not set(goal['expected_visible_labels']) <= set(reported):
        reasons.append('specified resulting content is not in the bound report and stable AX')
    if gates: reasons.append('login or initial consent gate observed; no App business success is claimed')
    effects = []; navigation_effect = False
    outcomes.sort(key=lambda row: (row.get('finished_elapsed_ms', -1), row['attempt_id']))
    if goal['kind'] == 'visible_content':
        if outcomes or result.get('action_attempts') != 0:
            reasons.append('read-only scope requires zero business input attempts')
    elif len(outcomes) != len(goal['navigation_labels']):
        reasons.append('actual action sequence differs from the concrete navigation request')
    else:
        for index, row in enumerate(outcomes):
            action = actions[row['model_run_id']]; before = obs[row['observation_id']]; fresh = obs[row['fresh_observation_id']]
            if index:
                need(before['started_elapsed_ms'] >= outcomes[index - 1]['finished_elapsed_ms'],
                     'navigation planning observation predates the preceding effect')
            need(row.get('action') == action.get('action') == 'click' and row.get('node_id') == action.get('node_id')
                 and action.get('node_label') == goal['navigation_labels'][index]
                 and row['observation_id'] == action['observation_id'] and row.get('target_sha256') == binding['target']['sha256']
                 and row.get('graph_sha256') == fresh.get('graph_sha256') == before.get('graph_sha256'),
                 'actual navigation receipt differs from bound model proposal/fresh graph')
            if not (row.get('dispatch_attempted') is True and row.get('accepted') is True and row.get('error') is None):
                reasons.append('a requested navigation input was not accepted')
            need(type(row.get('finished_elapsed_ms')) is int and row['finished_elapsed_ms'] >= fresh['finished_elapsed_ms'],
                 'navigation receipt time precedes its fresh validation')
            after_ids = [oid for oid, ob in obs.items() if ob['started_elapsed_ms'] >= row['finished_elapsed_ms']]
            if not after_ids:
                reasons.append('no subsequent owned AX after navigation'); continue
            after_id = min(after_ids, key=lambda oid: obs[oid]['started_elapsed_ms'])
            effect = dict(attempt_id=row['attempt_id'], model_run_id=row['model_run_id'],
                node_label=action['node_label'], before_observation_id=row['observation_id'],
                fresh_observation_id=row['fresh_observation_id'], after_observation_id=after_id,
                dispatch_accepted=row.get('accepted') is True,
                graph_changed=obs[after_id].get('graph_sha256') != fresh.get('graph_sha256'),
                newly_visible_expected_labels=sorted(set(goal['expected_visible_labels']) & snapshots[after_id][0] - snapshots[row['fresh_observation_id']][0]))
            effects.append(effect)
        if effects and len(effects) == len(outcomes):
            last = outcomes[-1]
            navigation_effect = (model_obs is not None and obs[model_obs]['started_elapsed_ms'] >= last['finished_elapsed_ms']
                and bool(set(goal['expected_visible_labels']) & set(reported) - snapshots[last['fresh_observation_id']][0]))
        if not navigation_effect:
            reasons.append('no requested resulting text became visible after the actual navigation')
    if result.get('model_reported_complete') is not True or result.get('error') is not None:
        reasons.append('task did not complete normally')
    value = dict(schema=REVISION + '.result', kind=goal['kind'], requested_scope_verified=False,
        ax_scope_consistent=not reasons, reasons=reasons, model_run_id=run_id, model_observation_id=model_obs,
        stable_visible_labels=stable, reported_visible_labels=reported, gate_observations=gates,
        navigation_effect_observed=navigation_effect, navigation_effects=effects,
        business_input_attempts=len(outcomes), native_prompt_binding_verified=False,
        native_prompt_binding_still_required=True, app_goal_verified_preserved=check['app_goal_verified'],
        app_accepted=False, all_apps_accepted=False, login_or_consent_accepted=False,
        phone_operations=0, proof_scope='only the exact owner-requested visible reading or navigation; not universal App business completion')
    check['independent_generic_check'] = value
    check['generic_contract_sha256'] = contract['sha256']
    return check


def native_scope(e, prompt_raw, model, binding, check):
    """Runs only after unchanged sentinel validates prompt/grammar/output bytes."""
    prompt = e.object_bytes(prompt_raw, 65536); action = e.object_bytes(model['raw'].encode('utf-8'), 16384)
    need(prompt.get('task_schema') == 'hepta.general-app-task.v1' and prompt.get('owner') == binding['instruction']
         and prompt.get('package') == binding['target_package'] and prompt.get('observation_id') == model['observation_id'],
         'actual native prompt owner/selected App/observation differs')
    labels, content = prompt.get('target_labels'), prompt.get('untrusted_screen_content')
    need(type(labels) is dict and type(content) is list and all(type(r) is dict for r in content),
         'native observed node projection incomplete')
    if action.get('action') == 'click':
        need(action.get('node_id') in prompt.get('allowed_click', [])
             and labels.get(action['node_id']) == action.get('node_label'), 'model click was not offered by exact native prompt')
    value = check['independent_generic_check']
    if model['model_run_id'] == value['model_run_id']:
        projected = {text for text in labels.values() if type(text) is str}
        projected.update(r['label'] for r in content if type(r.get('label')) is str and r.get('editable') is False)
        matched = [x for x in value['reported_visible_labels'] if x in projected]
        value['native_prompt_bound_reported_labels'] = matched
        value['native_prompt_binding_verified'] = bool(matched) and matched == value['reported_visible_labels']
        value['native_prompt_binding_still_required'] = False
        value['requested_scope_verified'] = value['ax_scope_consistent'] and value['native_prompt_binding_verified']
        if not value['native_prompt_binding_verified']:
            value['reasons'].append('reported AX text was not supplied in the actual native prompt')
    return dict(native_prompt_owner_target_observation_verified=True,
                native_click_offer_verified=action.get('action') == 'click')


def business_passed(check):
    value = check.get('independent_generic_check') or {}
    return (check.get('case_id') == CASE and check.get('terminal_consistent') is True
        and check.get('native_software_request_binding_verified') is True
        and check.get('native_output_text_binding_verified') is True
        and check.get('model_rounds', 0) > 0 and check.get('model_reported_complete') is True
        and check.get('error') is None and check.get('app_cleanup_known') is True
        and check.get('cancellation_worker_drained') is True
        and value.get('requested_scope_verified') is True and not value.get('gate_observations'))
