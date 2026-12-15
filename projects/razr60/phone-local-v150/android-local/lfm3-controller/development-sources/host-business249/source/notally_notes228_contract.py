"""Additional, offline NotallyX note proof; every original validator runs first.

This module grants no input authority. It preserves the generic goal_verified
value and proves only one new local note through observed type/save/reopen.
"""
import hashlib
import json
import re
import generic_contract216 as scope

REVISION = 'hepta228.automatic-notallyx-multiline-save-reopen.v1'
CASE = 'general-notallyx-multiline-save-reopen'
PACKAGE = 'com.philkes.notallyx'
COMPONENT = PACKAGE + '/com.philkes.notallyx.presentation.activity.main.MainActivity'
APK_SHA = 'aae56d6be2a3dff87d28faa4c3a7b33072ad22871804e7e69e75912ff987ce33'
CERTIFICATE = 'd214b6057b79f82509ddcd1e351965b3c6ecc4b2a3896e5cdf885a70a0b61dfd'
PROFILES = ('qwen3.5-4b-q4_0', 'lfm3-1.7b-qad-q4_0', 'lfm2.5-8b-a1b-q4_0', 'minicpm47-35b-a3b-mobi047')
PREFIX = PACKAGE + ':id/'
CREATE = PREFIX + 'TakeNote'
FIELDS = {'title': PREFIX + 'EnterTitle', 'body': PREFIX + 'EnterBody'}
CREATE_LABELS = ('Take note', '记笔记')
TARGET_KEYS = {'schema', 'user', 'serial', 'parent', 'uid', 'package', 'component', 'version', 'apks', 'signers'}

# One separately reviewed owner, retained as exact UTF-8; no arbitrary16-code template.
EXACT_NOTE_CODE = '4389230e59101e17'
EXACT_OWNER = '在 NotallyX 中新建并保存一条笔记，标题为“Hepta本机后台验收-4389230e59101e17”，正文为“这是 Hepta 使用手机本地模型在后台创建的验收笔记。核对码：4389230e59101e17。”。保存后返回笔记列表，重新打开这条笔记并核对完整标题和正文。所有操作都在后台虚拟屏幕完成，不触碰主屏。'
EXACT_OWNER_BYTES = 373
EXACT_OWNER_SHA256 = 'a76e9fc4d6d99f4b539ac2432938e4ecc0b69959fca439a407a996e4f9698a50'
EXACT_TITLE = 'Hepta本机后台验收-4389230e59101e17'
EXACT_BODY = '这是 Hepta 使用手机本地模型在后台创建的验收笔记。核对码：4389230e59101e17。'


def encode(value):
    return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def valid_note_code(value):
    return type(value) is str and (re.fullmatch('[0-9a-f]{12}', value) is not None
        or value == EXACT_NOTE_CODE)


def goal(value):
    scope.need(type(value) is dict and set(value) == {'schema', 'model_profile', 'note_code'}
        and value['schema'] == REVISION + '.goal' and value['model_profile'] in PROFILES
        and type(value['note_code']) is str and re.fullmatch('[0-9a-f]{12}', value['note_code']),
        'one exact new multiline note and supported local text profile required')
    return value


def note_text(value):
    value = goal(value); code = value['note_code']
    return {'title': 'Hepta后台验收-' + code,
            'body': '第一行：手机本地模型后台验收。\n第二行：保存后核对完整中文换行。\n第三行：核对码：' + code + '。'}


def instruction(value):
    text = note_text(value)
    return ('在 NotallyX 应用新建一条测试笔记并保存。'
        '标题为“' + text['title'] + '”，正文为“' + text['body'] + '”。'
        '正文包含三行，逐字保留中文、标点与两个换行。只新建这一条笔记，保留其他笔记。'
        '使用页面的新建笔记按钮，在标题字段和正文字段分别输入完整内容。'
        '输入完成后用返回保存并回到笔记列表；若第一次返回只收起键盘，再返回一次。'
        '在列表中只重新打开标题完全相同的这一条笔记，逐字读取并核对完整标题和三行正文。'
        '最终 summary 只输出一个 JSON 对象，恰好包含 title 和 body 两字段，逐字报告重新打开后页面上的实际内容。'
        '操作限定为新建按钮、这条新笔记的标题和正文、返回以及列表中该笔记。其余内容保持原样。'
        '遇到协议、登录或权限页面时，报告受阻并停止；Hepta 若要求确认本次普通新建笔记，等待操作者核对。')


def case_spec(cases, value):
    value = goal(value); owner = instruction(value)
    return dict(case_id=CASE, route='general', target_package=PACKAGE, target_user=10,
        instruction=owner, instruction_sha256=sha(owner.encode()), test_note=note_text(value),
        expected_profile=value['model_profile'], expected_compute='npu', compute='npu',
        expected_runtime=cases.runtime(value['model_profile']), order_or_payment_claimed=False,
        acceptance_scope='one new user10 NotallyX three-line Chinese local note, model-selected AX type/back/list/reopen and exact fresh title/body readback; original local native and joint cleanup; no whole-App claim',
        notally_goal_sha256=sha(encode(value)))


def validate_case(value, spec):
    scope.need(type(value) is dict and all(value.get(k) == v for k, v in spec.items()),
        'exact NotallyX owner/profile/runtime/goal/target binding differs')
    return spec


def runtime_contract(e, binding, value):
    value = goal(value)
    target, selected = e.selection(binding['selection_wire'])
    scope.need(target['package']==PACKAGE,'model selected another App; this semantic oracle cannot apply')
    expected = dict(schema='hepta.explicit-profile-target.v2', user=10, serial=10, parent=0,
        package=PACKAGE, component=COMPONENT, version=71140, apks={'base': APK_SHA}, signers=[CERTIFICATE])
    scope.need(target == binding.get('target') and all(target.get(k) == v for k, v in expected.items())
        and type(target.get('uid')) is int and target['uid'] // 100000 == 10
        and 10000 <= target['uid'] % 100000 < 90000,
        'actual model-selected user10 NotallyX must be the complete official 7.11.4 installation')
    actual, selected, label = scope.selection_identity(e, binding['selection_wire'])
    scope.need(actual == target and selected['kind'] == 'explicit-v2',
        'real additional-App catalogue selection required')
    #249 explicit App routing is a separate, exact original source.  It never
    # manufactures a routing model request or substitutes a hash for one.
    explicit_keys=('routing_explicit_sha256','routing_explicit_original','routing_explicit')
    if any(binding.get(key) is not None for key in explicit_keys):
        import routing228 as routing
        from controller249_contract import read as read_original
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
        contract=dict(schema='hepta249.explicit-notallyx-runtime-scope.v1',goal=value,
            identity=dict(selection_wire=binding['selection_wire'],target=target,label=label),
            original_routing_model_sha256=None,
            original_explicit_selection_sha256=binding['routing_explicit_sha256'],
            original_offer_sha256=binding['routing_offer_sha256'],
            original_runtime_sha256=binding['runtime_sha256'],
            selection_source='deterministic_explicit_target',model_selected_app=False,
            host_selected_app=False,routing_model_request_count=0,grants_action_authority=False)
        contract['sha256']=sha(encode(contract));return contract
    e.hash_value(binding.get('routing_model_sha256')); e.hash_value(binding.get('runtime_sha256'))
    contract = dict(schema=REVISION + '.runtime-scope', goal=value,
        identity=dict(selection_wire=binding['selection_wire'], target=target, label=label),
        original_routing_model_sha256=binding['routing_model_sha256'], original_runtime_sha256=binding['runtime_sha256'],
        selection_source='actual228 local-model proposal and installed catalogue resolve; no manual preference')
    contract['sha256'] = sha(encode(contract)); return contract


def require_armed(e, binding, spec, value, plan_sha):
    validate_case(binding, spec)
    scope.need(binding.get('plan_sha256') == plan_sha, 'automatic scope belongs to another PLAN')
    scope.need(binding.get('notally_scope_binding') == dict(schema=REVISION + '.armed-declaration',
        plan_sha256=plan_sha, goal_sha256=spec['notally_goal_sha256']),
        'original automatic task declaration differs')
    # The installation exists only after the actual model reply and catalogue
    # resolve. Arm cannot assert a manually selected installation in advance.
    return runtime_contract(e, binding, value)


def semantic(node, nodes):
    for key in ('description', 'text', 'hint'):
        if node.get(key): return node[key]
    labels = {n.get('text') or n.get('description') for n in nodes
              if n.get('parent') == node['id'] and n.get('visible') is True}
    labels.discard(''); labels.discard(None)
    return next(iter(labels)) if len(labels) == 1 else ''


def offered_label(node, nodes):
    value = semantic(node, nodes)
    if not value:
        kind = 'Edit field: ' if node.get('editable') else 'Scrollable AX: ' if node.get('scrollable') else 'Observed control: '
        value = kind + (node.get('resource') or node.get('class', ''))
    return value  # These fixed note labels are below the original projection bound.


def projected(value):
    """Exact actual229 ObservedTargetLabels.project; no text normalization."""
    scope.need(type(value) is str, 'observed label must be text')
    units = value.encode('utf-16-be', 'strict')
    if len(units) <= 72: return value
    end = 72
    if 0xd800 <= int.from_bytes(units[end-2:end], 'big') <= 0xdbff: end -= 2
    return units[:end].decode('utf-16-be', 'strict') + '…'


def input_text(node):
    """Interpret only the original Android hint flag, preserving raw AX."""
    flag = node.get('showing_hint_text', False)
    scope.need(type(flag) is bool and type(node.get('text')) is str
        and type(node.get('hint')) is str, 'complete raw note text/hint properties required')
    if flag:
        scope.need(bool(node['hint']) and node['text'] == node['hint'], 'framework hint differs from raw node text')
        return ''
    return node['text']


def note_semantics(ob, binding):
    """Join existing App semantics to this complete owned AX, never to owner text."""
    value = ob.get('notes_semantics')
    scope.need(type(value) is dict and value.get('schema') == 'hepta.general-notes-semantics.v1'
        and value.get('supported_installation') is True and value.get('raw_nodes_preserved') is True
        and value.get('mapping_is_business_success_proof') is False
        and value.get('owner_sha256') == ob.get('owner_sha256') == binding['instruction_sha256']
        and value.get('target_sha256') == ob.get('target_sha256') == binding['target']['sha256']
        and value.get('graph_sha256') == ob.get('graph_sha256')
        and value.get('window_set_sha256') == ob.get('window_set_sha256')
        and type(value.get('selected_window_id')) is int and value['selected_window_id'] == ob['window_id']
        and all(type(value.get(k)) is bool for k in ('home', 'editor', 'title_dialog'))
        and type(value.get('bindings')) is list and type(value.get('progress')) is dict
        and value['progress'].get('owner_sha256') == binding['instruction_sha256'],
        'Notally semantics are not this original owner/target/graph/window')
    if value['editor']:
        fields = editor(ob); entry = value.get('entry_text')
        scope.need(fields is not None and type(entry) is dict and entry.get('raw_node_text_modified') is False,
            'current editor needs complete original entry_text')
        for key, node in fields.items():
            interpreted = input_text(node)
            scope.need(node.get('editable') is True and node.get('enabled') is True
                and entry.get('raw_' + key + '_text') == node['text']
                and entry.get('raw_' + key + '_sha256') == sha(node['text'].encode('utf-8', 'strict'))
                and entry.get('raw_' + key + '_hint') == node['hint']
                and type(entry.get(key + '_hint_interpreted_as_empty')) is bool
                and entry[key + '_hint_interpreted_as_empty'] is node.get('showing_hint_text', False)
                and entry.get('interpreted_' + key + '_text') == interpreted
                and entry.get('interpreted_' + key + '_sha256') == sha(interpreted.encode('utf-8', 'strict')),
                'entry_text raw/interpreted value, hash or hint differs from current AX: ' + key)
    return value


def observed_offered_label(ob, node, binding):
    """The actual App offers fixed Notally meanings, not the raw edit-field hint."""
    value = note_semantics(ob, binding)
    meanings = [m for m in value['bindings'] if type(m) is dict and m.get('node_id') == node['id']]
    scope.need(len(meanings) == 1, 'one actual Notally meaning for the selected AX node required')
    meaning = meanings[0]; ids = meaning.get('source_node_ids'); nodes = {n['id']: n for n in visible(ob)}
    scope.need(set(meaning) == {'node_id', 'role', 'label', 'source_node_ids'}
        and type(ids) is list and ids and len(ids) == len(set(ids)) and ids[0] == node['id']
        and all(type(i) is str and i in nodes and nodes[i].get('password') is False for i in ids),
        'Notally meaning source nodes differ from the same complete selected window')
    role = meaning['role']; sources = [nodes[i] for i in ids]
    if role == 'create_note':
        resources = [CREATE, PREFIX + 'MainListView']; label = '新建笔记'
    elif role == 'title_value':
        resources = [FIELDS['title'], FIELDS['body'], PREFIX + 'ContentLayout']; label = '笔记标题'
    elif role == 'body_value':
        resources = [FIELDS['body'], FIELDS['title'], PREFIX + 'ContentLayout']; label = '笔记正文'
    else:
        scope.need(role == 'reopen_exact_title' and len(sources) == 3
            and descendant(ob, sources[1], node) and descendant(ob, node, sources[2]),
            'only the observed unique saved-note row can supply a reopen meaning')
        resources = [node['resource'], PREFIX + 'Title', PREFIX + 'MainListView']; label = sources[1]['text']
    scope.need([n.get('resource') for n in sources] == resources and meaning.get('label') == label,
        'actual Notally role/resource/label mapping differs')
    return projected(label)


def readback_binding(ob, fields, binding, stages):
    value = note_semantics(ob, binding); progress = value['progress']
    scope.need(value['editor'] is True and value['home'] is False and value['title_dialog'] is False
        and all(progress.get(k) is True for k in ('exact_title_body_task', 'local_write_requested',
            'create_accepted', 'blank_editor_observed', 'title_type_accepted', 'body_type_accepted',
            'title_observed_in_editor', 'leave_editor_accepted', 'reopen_exact_title_accepted'))
        and all(progress.get(k) is False for k in ('explicit_write_forbidden', 'quoted_payload_is_authority',
            'labelled_payload_is_authority', 'title_dialog_requested')),
        'entry_text is not the saved and reopened Notally editor phase')
    for key, stage in (('create_graph', 'create'), ('title_graph', 'title_type'), ('body_graph', 'body_type'),
                       ('leave_graph', 'leave'), ('reopen_graph', 'reopen')):
        scope.need(progress.get(key) == stages[stage]['graph_sha256'], 'note phase graph differs from accepted input: ' + key)
    scope.need(all(input_text(node) == node['text'] and node.get('showing_hint_text', False) is False
                   for node in fields.values()), 'reopened readback cannot be an empty hint')
    return dict(observation_id=ob['observation_id'], graph_sha256=ob['graph_sha256'],
        window_set_sha256=ob['window_set_sha256'], window_id=ob['window_id'],
        display_id=ob['display_id'], task_id_android=ob['task_id_android'],
        semantics_sha256=sha(encode(value)), entry_text=value['entry_text'],
        fields={k: dict(node_id=n['id'], path=n['path'], window=n['window'], resource=n['resource'],
                       text=n['text'], screen_label=projected(semantic(n, ob['nodes']))) for k, n in fields.items()})


def visible(ob):
    return [n for n in ob['nodes'] if n.get('visible') is True and n.get('window') == ob['window_id']]


def editor(ob):
    rows = {key: [n for n in visible(ob) if n.get('resource') == resource] for key, resource in FIELDS.items()}
    if not any(rows.values()): return None
    scope.need(all(len(v) == 1 and v[0].get('password') is False and type(v[0].get('text')) is str
                   for v in rows.values()), 'one complete non-password NotallyX title/body editor required')
    return {key: value[0] for key, value in rows.items()}


def exact_editor(ob, text):
    fields = editor(ob)
    return fields if fields and all(fields[k]['text'] == v for k, v in text.items()) else None


def list_title(ob, text):
    if editor(ob) is not None: return None
    rows = [n for n in visible(ob) if n.get('text') == text['title'] and n.get('editable') is False
            and n.get('password') is False and str(n.get('resource', '')).startswith(PREFIX)]
    return rows[0] if len(rows) == 1 else None


def descendant(ob, child, ancestor):
    by_id = {n['id']: n for n in ob['nodes']}; current = child; seen = set()
    for unused in range(32):
        if current['id'] == ancestor['id']: return True
        parent = current.get('parent')
        if parent in ('', None): return False
        scope.need(parent in by_id and parent not in seen, 'complete acyclic AX parent chain required')
        seen.add(parent); current = by_id[parent]
    raise ValueError('AX ancestor chain exceeds original bound')


def back_proof(e, files, row, fresh, binding):
    if row.get('input_route') == 'general_app_back_v6':
        rpc = e.object_bytes(files['back-rpc-' + row['attempt_id'] + '.json'])
        root = row.get('root_back_receipt'); request = rpc.get('request', {})
        scope.need(rpc.get('actual_root_peer_uid') == 0 and rpc.get('response') == root and rpc.get('replay_allowed') is False,
            'scoped Back lacks its actual root socket original')
        scope.need(request.get('version') == 6 and request.get('op') == 'general_app_back'
            and request.get('attempt_id') == row['attempt_id'] and request.get('owner_sha256') == binding['instruction_sha256']
            and request.get('observation_id') == fresh['observation_id']
            and request.get('window_set_sha256') == fresh['window_set_sha256'], 'Back request input domain differs')
        proof = (root or {}).get('general_app_back_input', {}); pair = proof.get('key_pair', {})
        scope.need(root.get('ok') is True and root.get('display_id') == fresh['display_id']
            and proof.get('input_protocol_version') == 6 and proof.get('global_back_used') is False
            and proof.get('target_uid') == binding['target']['uid'] and proof.get('graph_sha256') == fresh['graph_sha256']
            and proof.get('window_id') == fresh['window_id'] and proof.get('task_id_android') == fresh['task_id_android']
            and all(pair.get(k) is True for k in ('down_attempted', 'down_returned', 'down_accepted',
                                               'up_attempted', 'up_returned', 'up_accepted')),
            'actual owned Back UID/window/key pair proof incomplete')
        scope.need(fresh.get('scoped_system_back_available') is True and row.get('node_id') is None,
            'independent Back was not offered by the fresh observation')
        return 'general_app_back_v6'
    rows = [n for n in visible(fresh) if n['id'] == row.get('node_id') == fresh.get('back_node')]
    scope.need(len(rows) == 1 and rows[0].get('enabled') is True and rows[0].get('clickable') is True
        and rows[0].get('password') is False and 16 in rows[0].get('actions', []), 'Back has no observed owned AX node')
    return 'observed_owned_AX_back'


def terminal_scope(e, files, binding, check, contract):
    result = e.object_bytes(files['RESULT.json']); text = note_text(contract['goal'])
    obs = {name[12:-5]: e.object_bytes(raw) for name, raw in files.items() if name.startswith('observation-')}
    models = {name[6:-5]: e.object_bytes(raw) for name, raw in files.items() if name.startswith('model-')}
    outcomes = [e.object_bytes(raw) for name, raw in files.items() if name.startswith('attempt-') and name.endswith('.result.json')]
    reasons = []; gates = []; proposals = {}; commands = {}; done = []; stages = {}; receipts = []; confirmations = []
    for oid, ob in obs.items():
        unused, gate = scope.observation_labels(e, ob, PACKAGE)
        if gate['blocked']: gates.append(dict(observation_id=oid, **gate))
    for run, model in models.items():
        action = e.object_bytes(model['raw'].encode(), 16384); commands[run] = action
        scope.need(action.get('package') == PACKAGE and action.get('observation_id') == model['observation_id']
            and action['observation_id'] in obs, 'NotallyX model/observation/target differs')
        kind = action.get('action')
        if kind == 'done': done.append((run, action))
        elif kind not in ('click', 'type', 'back', 'wait'): reasons.append('model proposed a tool outside this local note task')
        proposals[run] = dict(action=kind, observation_id=action['observation_id'],
            node_id=action.get('node_id'), node_label=action.get('node_label'),
            notes_semantics_sha256=sha(encode(note_semantics(obs[action['observation_id']], binding))))
    outcomes.sort(key=lambda row: (row.get('finished_elapsed_ms', -1), row['attempt_id']))
    scope.need(len({row['model_run_id'] for row in outcomes}) == len(outcomes), 'one proposal cannot authorize multiple input attempts')
    phase = 'home'; backs = 0
    for index, row in enumerate(outcomes):
        action = commands[row['model_run_id']]; before = obs[row['observation_id']]; fresh = obs[row['fresh_observation_id']]
        kind = action['action']
        scope.need(kind == row.get('action') and row['observation_id'] == action['observation_id']
            and row.get('target_sha256') == binding['target']['sha256']
            and row.get('graph_sha256') == before.get('graph_sha256') == fresh.get('graph_sha256')
            and row.get('display_id') == before['display_id'] == fresh['display_id'] > 1
            and row.get('window_id') == before['window_id'] == fresh['window_id']
            and row.get('task_id_android') == before['task_id_android'] == fresh['task_id_android'],
            'input differs from the same model and freshly revalidated owned graph')
        scope.need(fresh['started_elapsed_ms'] >= before['finished_elapsed_ms']
            and row['finished_elapsed_ms'] >= fresh['finished_elapsed_ms']
            and (not index or before['started_elapsed_ms'] >= outcomes[index-1]['finished_elapsed_ms']),
            'note input/observation order differs')
        by_id = {n['id']: n for n in fresh['nodes']}; node = by_id.get(row.get('node_id'))
        if kind in ('click', 'type'):
            scope.need(node is not None and row.get('node_id') == action.get('node_id')
                and node.get('visible') is True and node.get('enabled') is True and node.get('password') is False
                and node.get('window') == fresh['window_id'] and row.get('node_path') == node.get('path')
                and observed_offered_label(fresh, node, binding) == action.get('node_label'), 'actual selected AX node/label differs')
        if not (row.get('dispatch_attempted') is True and row.get('accepted') is True and row.get('error') is None):
            reasons.append('an input attempt lacks a known successful outcome'); continue
        role = None; fields = editor(fresh)
        if kind == 'click' and phase == 'home' and node.get('resource') == CREATE:
            scope.need(node.get('clickable') is True and 16 in node.get('actions', [])
                and node['id'] in fresh.get('click_nodes', []) and semantic(node, fresh['nodes']) in CREATE_LABELS,
                'creation must be the official current TakeNote AX control')
            if fields is not None or any(n.get('text') == text['title'] for n in visible(fresh)):
                reasons.append('a new empty note is not established before creation')
            role = 'create'; phase = 'editor'; stages[role] = row
        elif kind == 'type' and phase == 'editor' and fields:
            roles = [key for key, n in fields.items() if n['id'] == node['id']]
            scope.need(len(roles) == 1 and node.get('editable') is True and 2097152 in node.get('actions', [])
                and node['id'] in fresh.get('editable_nodes', []), 'type must address the offered title/body field')
            field = roles[0]; role = field + '_type'
            if not any(k.endswith('_type') for k in stages) and any(input_text(n) != '' for n in fields.values()):
                reasons.append('first type did not start from an observed empty new editor')
            if role in stages: reasons.append('the same note field was written more than once')
            scope.need(action.get('text') == text[field] and row.get('text_sha256') == sha(text[field].encode())
                and row.get('text_utf8_bytes') == len(text[field].encode()), 'actual native text and accepted input digest differ')
            stages[role] = row
        elif kind == 'back' and phase in ('editor', 'leaving') and all(k in stages for k in ('title_type', 'body_type')):
            if not exact_editor(fresh, text): reasons.append('both written fields were not observed before saving with Back')
            role = back_proof(e, files, row, fresh, binding); backs += 1
            if backs > 2: reasons.append('more than the bounded keyboard/save Back steps occurred')
            stages['leave'] = row; phase = 'leaving'
        elif kind == 'click' and phase == 'leaving':
            title = list_title(fresh, text)
            scope.need(node.get('clickable') is True and 16 in node.get('actions', [])
                and node['id'] in fresh.get('click_nodes', []), 'reopen must be a current offered click')
            if not title or not descendant(fresh, title, node): reasons.append('reopen is not the unique exact title on the saved-note list')
            role = 'reopen'; stages[role] = row; phase = 'reopened'
            stages['list_observation_id'] = fresh['observation_id']
        else:
            reasons.append('accepted action is outside create, two type fields, Back, exact-title reopen')
        confirmed = row.get('requires_human_confirmation')
        scope.need(type(confirmed) is bool, 'actual confirmation status must be explicit')
        if confirmed:
            scope.need(type(row.get('confirmation_nonce')) is str and e.UUID.fullmatch(row['confirmation_nonce']),
                'actual consumed confirmation nonce required')
            if role != 'create' or fresh.get('action_policy', {}).get(node['id']) != 'human_confirmation_required':
                reasons.append('confirmation was not exclusively the ordinary creation of this local note')
            confirmations.append(dict(attempt_id=row['attempt_id'], model_run_id=row['model_run_id'],
                confirmation_nonce=row['confirmation_nonce'], role=role, original_runtime_consume_and_freshness_retained=True))
        else:
            scope.need(row.get('confirmation_nonce') is None, 'unconfirmed action has a nonce')
        receipts.append(dict(attempt_id=row['attempt_id'], model_run_id=row['model_run_id'], role=role,
            before_observation_id=row['observation_id'], fresh_observation_id=row['fresh_observation_id'],
            finished_elapsed_ms=row['finished_elapsed_ms']))
    done_run = None; readback = {}; final_readback = {}; native_readback = {}; final_id = result.get('last_observation_id')
    if len(done) != 1 or final_id not in obs or 'reopen' not in stages:
        reasons.append('one model completion and fresh post-reopen AX originals are required')
    else:
        done_run, action = done[0]; planned = obs[action['observation_id']]; final = obs[final_id]
        scope.need(planned['started_elapsed_ms'] >= stages['reopen']['finished_elapsed_ms']
            and final['started_elapsed_ms'] >= planned['finished_elapsed_ms'], 'post-reopen final AX order differs')
        a = exact_editor(planned, text); z = exact_editor(final, text)
        if not a or not z: reasons.append('title/body do not match in both fresh editor readbacks after reopen')
        else:
            readback = {k: dict(node_id=v['id'], resource=v['resource'], text=v['text']) for k, v in a.items()}
            final_readback = {k: dict(node_id=v['id'], resource=v['resource'], text=v['text']) for k, v in z.items()}
            native_readback = dict(planning=readback_binding(planned, a, binding, stages),
                                   final=readback_binding(final, z, binding, stages))
        if contract['goal']['note_code'] == EXACT_NOTE_CODE:
            owner_raw = instruction(contract['goal']).encode('utf-8', 'strict')
            scope.need(len(owner_raw) == EXACT_OWNER_BYTES and sha(owner_raw) == EXACT_OWNER_SHA256
                and binding.get('instruction') == owner_raw.decode('utf-8')
                and binding.get('instruction_sha256') == EXACT_OWNER_SHA256,
                'exact summary branch requires the complete frozen owner binding')
            summary = action.get('summary')
            valid_summary = type(summary) is str and 1 <= len(summary) <= 1024
            if valid_summary:
                try: summary.encode('utf-8', 'strict')
                except UnicodeError: valid_summary = False
            if action.get('status') != 'success' or summary != result.get('model_summary') or not valid_summary:
                reasons.append('the final model success summary is not an exact bounded original string')
        else:
            try: reported = e.object_bytes(action.get('summary', '').encode(), 2048)
            except (ValueError, TypeError, AttributeError): reported = None
            if action.get('status') != 'success' or action.get('summary') != result.get('model_summary') or reported != text:
                reasons.append('the final model report does not exactly describe the read-back note')
    for key in ('create', 'title_type', 'body_type', 'leave', 'reopen'):
        if key not in stages: reasons.append('missing_actual_' + key)
    if gates: reasons.append('login or agreement gate observed; its acceptance is not authorized')
    if result.get('model_reported_complete') is not True or result.get('error') is not None:
        reasons.append('task did not finish normally')
    value = dict(schema=REVISION + '.result', requested_scope_verified=False, ax_scope_consistent=not reasons,
        reasons=reasons, title=text['title'], body_sha256=sha(text['body'].encode()), body_normalization='none',
        action_receipts=receipts, accepted_stage_attempts={k: v['attempt_id'] for k, v in stages.items() if type(v) is dict},
        list_observation_id=stages.get('list_observation_id'), model_run_id=done_run,
        planning_readback=readback, final_readback=final_readback, last_observation_id=final_id,
        native_readback_binding=native_readback,
        model_proposals=proposals, native_checked_run_ids=[], native_prompt_bound_readback=False,
        native_prompt_binding_still_required=True, gate_observations=gates,
        ordinary_create_confirmation_receipts=confirmations, human_business_confirmations=len(confirmations),
        autonomous_without_business_confirmation=len(confirmations) == 0,
        app_goal_verified_preserved=check['app_goal_verified'], model_summary_used_as_proof=False,
        database_bytes_equality_claimed=False, app_accepted=False, all_apps_accepted=False,
        consent_permission_login_accepted=False, phone_operations=0,
        proof_scope='one exact local note created by model-selected AX input and read back after list/reopen; confirmation assistance is separate')
    check['independent_notally_check'] = value; check['notally_contract_sha256'] = contract['sha256']; return check


def native_scope(e, prompt_raw, model, binding, check):
    prompt = e.object_bytes(prompt_raw, 65536); value = check['independent_notally_check']
    run = model['model_run_id']; proposal = value['model_proposals'][run]
    scope.need(prompt.get('task_schema') == 'hepta.general-app-task.v1' and prompt.get('owner') == binding['instruction']
        and prompt.get('package') == PACKAGE and prompt.get('observation_id') == model['observation_id'] == proposal['observation_id'],
        'actual native NotallyX prompt owner/target/observation differs')
    labels, content = prompt.get('target_labels'), prompt.get('untrusted_screen_content')
    scope.need(type(labels) is dict and type(content) is list and all(type(row) is dict for row in content),
        'actual native screen projection missing')
    progress = prompt.get('local_note_progress')
    scope.need(type(progress) is dict and sha(encode(progress)) == proposal['notes_semantics_sha256'],
        'actual native note progress differs from the exact planning AX semantics')
    kind = proposal['action']
    if kind in ('click', 'type'):
        offered = prompt.get('allowed_click' if kind == 'click' else 'editable_nodes', [])
        scope.need(proposal['node_id'] in offered and labels.get(proposal['node_id']) == proposal['node_label'],
            'native proposal was not offered by this exact prompt')
    if kind == 'back': scope.need(prompt.get('back_available') is True, 'native Back was not offered')
    if run == value['model_run_id']:
        readback = value['native_readback_binding']; planning = readback.get('planning', {})
        value['native_prompt_bound_readback'] = bool(readback) and (
            planning['observation_id'] == model['observation_id']
            and sha(encode(progress)) == planning['semantics_sha256']
            and prompt.get('local_note_readback_verified') is True
            and progress.get('entry_text') == planning['entry_text']
            and all(sum(row.get('id') == field['node_id'] and row.get('resource') == projected(field['resource'])
                    and row.get('label') == field['screen_label'] and row.get('editable') is True
                    for row in content) == 1 for field in planning['fields'].values()))
        if not value['native_prompt_bound_readback']: value['reasons'].append('actual done prompt lacks the observed reopened title/body')
    scope.need(run not in value['native_checked_run_ids'], 'one native request cannot be counted twice')
    value['native_checked_run_ids'].append(run); value['native_checked_run_ids'].sort()
    complete = set(value['native_checked_run_ids']) == set(value['model_proposals'])
    value['native_prompt_binding_still_required'] = not complete
    value['requested_scope_verified'] = complete and value['ax_scope_consistent'] and value['native_prompt_bound_readback']
    return dict(native_prompt_owner_target_observation_verified=True, native_offered_action_verified=True,
        notally_native_scope_verified=True)


def business_passed(check):
    value = check.get('independent_notally_check') or {}
    return (check.get('case_id') == CASE and check.get('terminal_consistent') is True
        and check.get('native_software_request_binding_verified') is True and check.get('native_output_text_binding_verified') is True
        and check.get('model_rounds', 0) > 0 and check.get('model_reported_complete') is True and check.get('error') is None
        and check.get('app_cleanup_known') is True and check.get('cancellation_worker_drained') is True
        and value.get('requested_scope_verified') is True and not value.get('gate_observations'))
