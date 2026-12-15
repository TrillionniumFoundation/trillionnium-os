"""Finite, pure HOST consumer of original General Ctrip AX and tool records.

This candidate has no transport, filesystem, model, installation or action API.
An index contains untrusted pointers, never extracted business values. Call
terminal_scope after the existing business_evidence228.terminal succeeds; call
native_scope after its original native_request succeeds. The unique business
consumer retains automatic routing, actual hardware and release gates.
Synthetic tests do not qualify an unseen layout or establish phone success.
"""
import hashlib
import json
import re
from decimal import Decimal

REVISION = 'hepta228.general-ctrip-original-ax-query.v1'
VALIDATOR_PATCH = 'hepta229.ctrip-passenger-date-consistency.r1'
CASE = 'general-ctrip-20261220-beijing-shanghai'
PACKAGE = 'ctrip.android.view'
OWNER = '在携程查询2026-12-20北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。'
DATE = '2026-12-20'
HASH = re.compile(r'[0-9a-f]{64}')
ID = re.compile(r'[0-9a-f]{32}')
PATH = re.compile(r'0(?:/(?:0|[1-9][0-9]{0,2}))*')
FLIGHT = re.compile(r'(?:[A-Z][A-Z0-9]|[0-9][A-Z])[0-9]{3,4}')
MONEY = re.compile(r'[1-9][0-9]{0,6}(?:\.[0-9]{1,2})?')
TIME = re.compile(r'(?:[01][0-9]|2[0-3]):[0-5][0-9]')
FULL_DATES = {DATE, '2026年12月20日', '2026/12/20'}
SHORT_DATES = {'12月20日', '12-20', '12/20'}
ROUTES = {'北京→上海', '北京 → 上海', '北京到上海', '北京至上海'}
PAX = {'1成人 0儿童 0婴儿', '1名成人，0名儿童，0名婴儿'}
ADULT_ONLY = {'1成人', '1名成人', '成人1人'}
COUNTS = re.compile(r'([0-9]{1,2})(?:名)?(成人|儿童|婴儿)|(成人|儿童|婴儿)([0-9]{1,2})人')
COUNT_RESOURCES = {'ctrip.android.view:id/tv_adult_count': '成人',
                   'ctrip.android.view:id/tv_child_count': '儿童',
                   'ctrip.android.view:id/tv_baby_count': '婴儿'}
QUERIES = {'查询', '搜索', '查询机票', '搜索机票'}
INPUT_ACTIONS = {'click', 'type', 'scroll', 'back'}
FORBIDDEN = re.compile(r'预订|订购|购票|下单|付款|支付|提交订单|确认订单|立即购买|购买保险|同意并|接受协议')


def need(ok, code):
    if not ok:
        raise ValueError(code)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def ancestor(path, root):
    return path == root or path.startswith(root + '/')


def common_parent(paths):
    parts = [p.split('/') for p in paths]; out = []
    for xs in zip(*parts):
        if len(set(xs)) != 1: break
        out.append(xs[0])
    return '/'.join(out)


def semantic(node, rows):
    # Actual GeneralAppObservation.Node.semantic, not an inferred label.
    for key in ('description', 'text', 'hint'):
        if node.get(key): return node[key]
    values = {r.get('text') or r.get('description') for r in rows
              if r.get('parent') == node['id'] and r.get('visible') is True}
    values.discard(None); values.discard('')
    return next(iter(values)) if len(values) == 1 else ''


class Frame:
    def __init__(self, e, raw, lease, target):
        self.raw, self.ob = raw, e.object_bytes(raw); ob = self.ob
        need(ob.get('schema') == 'hepta.general-app-observation.v1'
             and ob.get('complete') is True and ob.get('image_captured') is False, 'COMPLETE_GENERAL_AX_REQUIRED')
        for key in ('task_id', 'generation', 'owner_sha256', 'authorization_sha256', 'target_sha256', 'display_id'):
            need(ob.get(key) == lease[key], 'OBSERVATION_BINDING_' + key)
        need(type(ob.get('display_id')) is int and ob['display_id'] > 1, 'OWNED_VIRTUAL_DISPLAY_REQUIRED')
        need(type(ob.get('observation_id')) is str and ID.fullmatch(ob['observation_id']), 'OBSERVATION_ID')
        need(type(ob.get('started_elapsed_ms')) is int and type(ob.get('finished_elapsed_ms')) is int
             and 0 <= ob['started_elapsed_ms'] <= ob['finished_elapsed_ms'], 'OBSERVATION_TIME')
        for key in ('graph_sha256', 'window_set_sha256'):
            need(type(ob.get(key)) is str and HASH.fullmatch(ob[key]), 'OBSERVATION_DIGEST_' + key)
        rows, windows = ob.get('nodes'), ob.get('window_set')
        need(type(rows) is list and 0 < len(rows) <= 512 and all(type(r) is dict for r in rows), 'BOUNDED_AX_NODES')
        need(type(windows) is list and len(windows) == 1 and type(windows[0]) is dict, 'ONE_COMPLETE_SELECTED_WINDOW')
        w = windows[0]
        need(w.get('id') == ob.get('window_id') and w.get('package') == target['package'] == PACKAGE
             and w.get('display') == ob['display_id'] and w.get('task') == ob.get('task_id_android')
             and w.get('root_refreshed') is True, 'WINDOW_TARGET_TASK_DISPLAY')
        self.ids = {r.get('id'): r for r in rows}; self.paths = {r.get('path'): r for r in rows}
        need(None not in self.ids and len(self.ids) == len(rows)
             and None not in self.paths and len(self.paths) == len(rows) and '0' in self.paths, 'UNIQUE_NODE_IDS_PATHS')
        need(self.paths['0'].get('parent') == '', 'ROOT_PARENT')
        # Actual Node.json has no package member. Production checks each node's
        # package before serialization; the original window set carries package.
        for path, row in self.paths.items():
            count = row.get('children')
            need(type(path) is str and PATH.fullmatch(path) and type(count) is int and 0 <= count <= 512,
                 'COMPLETE_TREE_PATH_CHILD_COUNT')
            need(row.get('window') == ob['window_id'], 'NODE_WINDOW')
            need(all(path + '/' + str(i) in self.paths for i in range(count)), 'MISSING_CHILD')
            if path != '0':
                p, i = path.rsplit('/', 1); parent = self.paths.get(p)
                need(parent is not None and int(i) < parent['children'] and row.get('parent') == parent['id'], 'PARENT_EDGE')
        self.sources = []

    def ref(self, pointer):
        need(type(pointer) is dict and set(pointer) == {'path', 'field'}, 'POINTER_ONLY_PATH_AND_FIELD')
        path, field = pointer['path'], pointer['field']
        need(type(path) is str and path in self.paths and field in ('text', 'description'), 'ACTUAL_TEXT_OR_DESCRIPTION_SOURCE')
        n = self.paths[path]; value = n.get(field)
        need(n.get('visible') is True and n.get('enabled') is True and n.get('password') is False
             and n.get('editable') is False and n.get('showing_hint_text') is False
             and type(value) is str and 0 < len(value) <= 2048, 'VISIBLE_NONEDITABLE_NONHINT_SOURCE')
        src = dict(observation_id=self.ob['observation_id'], original_observation_sha256=sha(self.raw),
                   node_id=n['id'], path=path, field=field, raw=value, raw_utf8_sha256=sha(value.encode()),
                   resource=n.get('resource'), bounds=n.get('bounds'), window_id=self.ob['window_id'])
        self.sources.append(src)
        return value, n, src

    def container(self, path, source_paths):
        need(type(path) is str and path in self.paths and path != '0'
             and all(ancestor(p, path) for p in source_paths), 'SAME_NONROOT_CONTAINER_REQUIRED')
        return [r for p, r in self.paths.items() if ancestor(p, path)]


def date_text(value):
    for prefix in ('出发日期：', '出发日期:', '出发日期 '):
        if value.startswith(prefix): return value[len(prefix):], True
    return value, False


def passenger_counts(value):
    """Only complete count labels; owner text and omitted categories are not facts."""
    compact = re.sub(r'[ ，、,；;\t\r\n]', '', value)
    tokens = list(COUNTS.finditer(compact))
    if not tokens or ''.join(t.group() for t in tokens) != compact: return None
    result = {}
    for token in tokens:
        number, kind, reversed_kind, reversed_number = token.groups()
        kind = kind or reversed_kind
        need(kind not in result, 'AMBIGUOUS_DUPLICATE_PASSENGER_COUNT')
        result[kind] = int(number or reversed_number)
    return result


def passenger_scope(frame, container, selected):
    text, unused_node, unused_source = selected
    need(text in PAX | ADULT_ONLY, 'EXACT_ONE_ADULT_PASSENGER_SUMMARY')
    expected = {'成人': 1, '儿童': 0, '婴儿': 0}
    observed = passenger_counts(text)
    for node in frame.ob['nodes']:
        if node.get('visible') is not True: continue
        found = []
        for field in ('text', 'description'):
            value = node.get(field)
            if type(value) is not str or not value: continue
            counts = passenger_counts(value)
            if counts is not None: found.append((field, counts))
        kind = COUNT_RESOURCES.get(node.get('resource'))
        if kind is not None:
            need(found and all(set(counts) == {kind} for unused, counts in found),
                 'UNREADABLE_OR_AMBIGUOUS_PASSENGER_COUNTER')
        for field, counts in found:
            need(all(expected[k] == v for k, v in counts.items()), 'PASSENGER_COUNT_CONFLICT')
            # Contradictions anywhere in this complete selected window cannot
            # be hidden by choosing a narrower untrusted pointer container.
            if ancestor(node['path'], container) and set(counts) - set(observed):
                frame.ref(dict(path=node['path'], field=field))
                observed.update(counts)
    need(observed == expected, 'EXPLICIT_ZERO_CHILDREN_AND_INFANTS_REQUIRED')


def departure_date_consistency(frame):
    """Reject contradictory/ambiguous selected or explicitly labelled dates.

    Unselected date-strip alternatives are not the chosen departure date.
    The year still comes only from the original full query or calendar chain.
    """
    for node in frame.ob['nodes']:
        if node.get('visible') is not True: continue
        for field in ('text', 'description'):
            value = node.get(field)
            if type(value) is not str or not value: continue
            value, labelled = date_text(value)
            designated = labelled or node.get('resource') == 'ctrip.android.view:id/tv_depart_date'
            if not (designated or node.get('selected') is True or node.get('checked') is True): continue
            full = (re.fullmatch(r'([0-9]{4})-([0-9]{1,2})-([0-9]{1,2})', value)
                    or re.fullmatch(r'([0-9]{4})/([0-9]{1,2})/([0-9]{1,2})', value)
                    or re.fullmatch(r'([0-9]{4})年([0-9]{1,2})月([0-9]{1,2})日', value))
            short = (re.fullmatch(r'([0-9]{1,2})[-/]([0-9]{1,2})', value)
                     or re.fullmatch(r'([0-9]{1,2})月([0-9]{1,2})日(?:周[一二三四五六日天])?', value))
            if full:
                need(tuple(map(int, full.groups())) == (2026, 12, 20), 'CONFLICTING_SELECTED_DEPARTURE_DATE')
            elif short:
                need(tuple(map(int, short.groups())) == (12, 20)
                     and ('周' not in value or value.endswith(('周日', '周天'))),
                     'CONFLICTING_SELECTED_DEPARTURE_DATE')
            else:
                need(not designated and not re.search(r'[0-9]{1,4}[-/年月][0-9]{1,2}', value),
                     'AMBIGUOUS_SELECTED_DEPARTURE_DATE')


def scope_fields(frame, index, full_year_required):
    need(type(index) is dict and set(index) == {'container_path', 'route', 'date', 'trip', 'passengers'}, 'EXACT_QUERY_SCOPE_INDEX')
    values = {}; paths = []
    for key in ('route', 'date', 'trip', 'passengers'):
        value, node, src = frame.ref(index[key]); values[key] = (value, node, src); paths.append(node['path'])
    frame.container(index['container_path'], paths)
    need(values['route'][0] in ROUTES, 'EXPLICIT_OBSERVED_ROUTE_DIRECTION_REQUIRED')
    day, labelled = date_text(values['date'][0]); date_node = values['date'][1]
    need(day in (FULL_DATES if full_year_required else FULL_DATES | SHORT_DATES), 'OBSERVED_DEPARTURE_DATE_YEAR_REQUIRED')
    need(labelled or date_node.get('selected') is True or date_node.get('checked') is True, 'SELECTED_OR_LABELLED_DEPARTURE_DATE')
    trip, trip_node, unused = values['trip']
    need(trip == '单程' and (trip_node.get('selected') is True or trip_node.get('checked') is True), 'OBSERVED_SELECTED_ONE_WAY')
    passenger_scope(frame, index['container_path'], values['passengers'])
    departure_date_consistency(frame)
    return [v[2] for v in values.values()]


def card(frame, index):
    keys = {'container_path', 'flight_number', 'departure_time', 'arrival_time',
            'departure_airport', 'arrival_airport', 'currency', 'amount'}
    need(type(index) is dict and set(index) == keys, 'EXACT_FLIGHT_CARD_INDEX')
    read = {k: frame.ref(index[k]) for k in sorted(keys - {'container_path'})}
    paths = [v[1]['path'] for v in read.values()]; root = index['container_path']; rows = frame.container(root, paths)
    need(common_parent(paths) == root, 'CARD_MUST_BE_MINIMAL_COMMON_ANCESTOR')
    values = {k: v[0] for k, v in read.items()}
    need(FLIGHT.fullmatch(values['flight_number']), 'OBSERVED_FLIGHT_NUMBER')
    seen = {r.get(k) for r in rows for k in ('text', 'description')
            if r.get('visible') is True and type(r.get(k)) is str and FLIGHT.fullmatch(r[k])}
    need(seen == {values['flight_number']}, 'ONE_FLIGHT_ID_PER_CARD')
    need(TIME.fullmatch(values['departure_time']) and TIME.fullmatch(values['arrival_time']), 'OBSERVED_FLIGHT_TIMES')
    need(re.fullmatch(r'(?:北京)?(?:首都|大兴)(?:机场)?(?:T[1-9])?', values['departure_airport'])
         and re.fullmatch(r'(?:上海)?(?:虹桥|浦东)(?:机场)?(?:T[1-9])?', values['arrival_airport']), 'OBSERVED_AIRPORT_ROUTE')
    dep = common_parent([read['departure_time'][1]['path'], read['departure_airport'][1]['path']])
    arr = common_parent([read['arrival_time'][1]['path'], read['arrival_airport'][1]['path']])
    need(dep != root and arr != root and dep != arr, 'SEPARATE_DEPARTURE_ARRIVAL_BRANCHES')
    need(values['currency'] in ('¥', '￥') and MONEY.fullmatch(values['amount'])
         and Decimal(values['amount']) > 0, 'EXACT_CNY_POSITIVE_CARD_AMOUNT')
    price = common_parent([read['currency'][1]['path'], read['amount'][1]['path']])
    need(price != root and price not in (dep, arr), 'SAME_PRICE_BRANCH_REQUIRED')
    price_rows = frame.container(price, [read['currency'][1]['path'], read['amount'][1]['path']])
    price_labels = {r.get(k) for r in price_rows for k in ('text', 'description')
                    if r.get('visible') is True and r.get(k)}
    need(price_labels == {values['currency'], values['amount']}, 'QUALIFIED_SINGLE_PLAIN_PRICE_BRANCH_REQUIRED')
    currency_paths = {r['path'] for r in rows if r.get('visible') is True
                      and any(r.get(k) in ('¥', '￥') for k in ('text', 'description'))}
    need(currency_paths == {read['currency'][1]['path']}, 'MULTIPLE_OR_COMPARISON_FARES_UNSUPPORTED')
    def bounds(n):
        b = n.get('bounds')
        if type(b) is str and re.fullmatch(r'-?\d+ -?\d+ -?\d+ -?\d+', b): b = list(map(int, b.split()))
        need(type(b) is list and len(b) == 4 and all(type(v) is int for v in b)
             and b[0] < b[2] and b[1] < b[3], 'SOURCE_GEOMETRY_REQUIRED')
        return b
    db, ab = bounds(read['departure_airport'][1]), bounds(read['arrival_airport'][1])
    need(db[2] <= ab[0] and max(db[1], ab[1]) < min(db[3], ab[3]), 'DEPARTURE_LEFT_ARRIVAL_RIGHT_SAME_ROW')
    return dict(flight_number=values['flight_number'], departure_time=values['departure_time'],
                arrival_time=values['arrival_time'], departure_airport=values['departure_airport'],
                arrival_airport=values['arrival_airport'], currency='CNY', displayed_amount_decimal=values['amount'],
                sources=[v[2] for v in read.values()], same_original_frame_and_complete_card=True, container_path=root,
                amount_kind='one plain displayed card amount', availability_or_checkout_price_verified=False,
                operating_carrier_inferred=False, lowest_of_all_flights_claimed=False)


def action_records(e, files, frames):
    models, outcomes, proposals = {}, {}, {}
    for name, raw in files.items():
        if name.startswith('model-') and name.endswith('.json'):
            m = e.object_bytes(raw); a = e.object_bytes(m['raw'].encode(), 16384)
            need(a.get('package') == PACKAGE and a.get('observation_id') == m['observation_id']
                 and a['observation_id'] in frames, 'MODEL_OBSERVATION_PACKAGE')
            models[m['model_run_id']] = m; proposals[m['model_run_id']] = a
        elif name.startswith('attempt-') and name.endswith('.result.json'):
            a = e.object_bytes(raw); outcomes[a['attempt_id']] = a
    need(len({a.get('model_run_id') for a in outcomes.values()}) == len(outcomes), 'ONE_DISPATCH_PER_MODEL_PROPOSAL')
    for a in outcomes.values():
        need(a['model_run_id'] in models, 'ACTION_MODEL_MISSING')
        p = proposals[a['model_run_id']]; before = frames[a['observation_id']]; fresh = frames[a['fresh_observation_id']]
        # Actual228 dispatch returns wait/done with phone_input=false before
        # the attempt-file writer. A model wait has no input receipt. Do not
        # invent one or silently ignore a claimed dispatched wait.
        need(p.get('action') in INPUT_ACTIONS, 'NON_INPUT_WAIT_OR_DONE_IS_NOT_A_DISPATCH_RECEIPT')
        need(a.get('action') == p.get('action') and a.get('observation_id') == p['observation_id']
             and a.get('graph_sha256') == before.ob['graph_sha256'] == fresh.ob['graph_sha256']
             and a.get('target_sha256') == fresh.ob['target_sha256']
             and a.get('window_id') == fresh.ob['window_id'] == before.ob['window_id']
             and a.get('task_id_android') == fresh.ob['task_id_android'] == before.ob['task_id_android'], 'ACTION_FRESH_GRAPH_JOIN')
        need(fresh.ob['started_elapsed_ms'] >= before.ob['finished_elapsed_ms']
             and a.get('finished_elapsed_ms', -1) >= fresh.ob['finished_elapsed_ms'], 'ACTION_CHRONOLOGY')
        need(a.get('dispatch_attempted') is True and a.get('accepted') is True and a.get('error') is None
             and a.get('requires_human_confirmation') is False and a.get('confirmation_nonce') is None,
             'ACCEPTED_UNCONFIRMED_QUERY_WORKFLOW_REQUIRED')
        if p.get('action') == 'click':
            node = fresh.ids.get(a.get('node_id'))
            need(node is not None and a.get('node_id') == p.get('node_id') and node.get('clickable') is True
                 and node.get('visible') is True and node.get('enabled') is True and node.get('password') is False
                 and 16 in node.get('actions', []) and semantic(node, fresh.ob['nodes']) == p.get('node_label'),
                 'CLICK_CURRENT_SEMANTIC_SOURCE')
            need(not FORBIDDEN.search(p['node_label']), 'FORBIDDEN_TRANSACTION_OR_CONSENT_ACTION')
        else:
            need(p.get('action') in ('type', 'scroll', 'back'), 'UNSUPPORTED_QUERY_ACTION')
    return models, outcomes, proposals


def terminal_scope(e, files, binding, check, index):
    """Add an oracle to an already checked original terminal, without phone I/O.

    index is a task-scoped map of original SHA/path/field references; it supplies
    no date, amount, success flag or inferred fact. Missing facts remain false.
    """
    value = dict(schema=REVISION + '.result', validator_patch=VALIDATOR_PATCH,
                 passed=False, requested_scope_verified=False,
                 ax_scope_consistent=False, reasons=[], phone_operations=0,
                 evidence_status='not_established', actual_business_failure_claimed=False,
                 native_prompt_binding_still_required=True, native_checked_run_ids=[],
                 native_prompt_bound_result=False, model_summary_is_business_proof=False,
                 all_flights_enumerated=False, booking_or_final_checkout_verified=False,
                 order_or_payment_claimed=False, grants_action_authority=False,
                 app_goal_verified_preserved=check.get('app_goal_verified'))
    check['independent_ctrip_check'] = value
    try:
        e.validate_case(binding)
        need(binding.get('case_id') == CASE and binding.get('instruction') == OWNER
             and binding.get('instruction_sha256') == sha(OWNER.encode()) and binding.get('target_package') == PACKAGE
             and binding.get('target_user') == 10 and binding.get('route') == 'general', 'FIXED_ORIGINAL_OWNER_CASE')
        target, unused = e.selection(binding['selection_wire'])
        need(target == binding.get('target') and target['package'] == PACKAGE and target['user'] == 10,
             'ACTUAL_SELECTED_CTRIP_INSTALLATION')
        lease, unused = e.journal(files.get('final-journal.json') or binding.get('last_journal_bytes'), binding)
        result = e.object_bytes(files['RESULT.json'])
        need(check.get('terminal_consistent') is True and check.get('task_id') == result.get('task_id') == lease['task_id']
             and check.get('generation') == result.get('generation') == lease['generation'], 'ORIGINAL_TERMINAL_CHECK_REQUIRED')
        need(type(index) is dict and set(index) == {'schema', 'task_id', 'owner_sha256', 'target_sha256',
             'query_attempt_id', 'calendar', 'query', 'planning', 'final'} and index['schema'] == REVISION + '.index'
             and all(index.get(k) == lease[k] for k in ('task_id', 'owner_sha256', 'target_sha256')), 'BOUND_POINTER_INDEX_REQUIRED')
        frames = {name[12:-5]: Frame(e, raw, lease, target) for name, raw in files.items()
                  if name.startswith('observation-') and name.endswith('.json')}
        need(all(key == frame.ob['observation_id'] for key, frame in frames.items()), 'ORIGINAL_OBSERVATION_FILENAME')
        models, outcomes, proposals = action_records(e, files, frames)
        inputs = {aid: a for aid, a in outcomes.items() if a['action'] in INPUT_ACTIONS}
        def indexed(row, with_cards):
            keys = {'observation_id', 'sha256', 'scope'} | ({'cards'} if with_cards else set())
            need(type(row) is dict and set(row) == keys and row['observation_id'] in frames, 'EXACT_FRAME_INDEX')
            frame = frames[row['observation_id']]
            need(row['sha256'] == sha(frame.raw), 'ORIGINAL_FRAME_SHA256'); return frame
        query_frame = indexed(index['query'], False); query = outcomes.get(index['query_attempt_id'])
        need(query is not None and query['fresh_observation_id'] == query_frame.ob['observation_id']
             and proposals[query['model_run_id']].get('action') == 'click'
             and proposals[query['model_run_id']].get('node_label') in QUERIES, 'THIS_TASK_ACTUAL_QUERY_CLICK')
        calendar = index['calendar']
        if calendar is None:
            scope_fields(query_frame, index['query']['scope'], True)
        else:
            need(type(calendar) is dict and set(calendar) == {'attempt_id', 'observation_id', 'sha256',
                 'container_path', 'month_title', 'day'}, 'EXACT_CALENDAR_INDEX')
            a = outcomes.get(calendar['attempt_id']); cf = frames.get(calendar['observation_id'])
            need(a is not None and cf is not None and a['fresh_observation_id'] == cf.ob['observation_id']
                 and sha(cf.raw) == calendar['sha256'], 'ACTUAL_CALENDAR_SELECTION_ORIGINAL')
            month, mn, unused = cf.ref(calendar['month_title']); day, dn, unused = cf.ref(calendar['day'])
            rows = cf.container(calendar['container_path'], [mn['path'], dn['path']])
            months = {r.get(k) for r in rows for k in ('text', 'description') if type(r.get(k)) is str
                      and re.fullmatch(r'[0-9]{4}年[0-9]{1,2}月', r[k])}
            need(month == '2026年12月' and months == {month} and day == '20'
                 and a.get('action') == 'click' and a.get('node_id') == dn['id'], 'OBSERVED_CALENDAR_YEAR_MONTH_AND_CLICKED_DAY')
            days = {r['path'] for r in rows if r.get('visible') is True
                    and any(r.get(k) == '20' for k in ('text', 'description'))}
            need(days == {dn['path']}, 'AMBIGUOUS_CALENDAR_DAY_WITHIN_MONTH_CONTAINER')
            need(query_frame.ob['started_elapsed_ms'] >= a['finished_elapsed_ms']
                 and all(x['attempt_id'] == query['attempt_id'] for x in inputs.values()
                         if x['attempt_id'] != a['attempt_id'] and x['finished_elapsed_ms'] >= a['finished_elapsed_ms']),
                 'SINGLE_EFFECT_DATE_TO_QUERY_CHAIN')
            scope_fields(query_frame, index['query']['scope'], False); value['calendar_sources'] = cf.sources
        button = query_frame.ids[query['node_id']]
        need(ancestor(button['path'], index['query']['scope']['container_path']), 'QUERY_BUTTON_FORM_CONTAINER')
        need(all(a['finished_elapsed_ms'] <= query['finished_elapsed_ms'] for a in inputs.values()), 'NO_INPUT_AFTER_QUERY')
        done = [(run, p) for run, p in proposals.items() if p.get('action') == 'done']
        need(len(done) == 1, 'ONE_FINAL_DONE_REPORT')
        run, report = done[0]; planning = indexed(index['planning'], True); final = indexed(index['final'], True)
        need(report.get('status') == 'success' and report.get('summary') == result.get('model_summary')
             and report.get('observation_id') == planning.ob['observation_id']
             and result.get('last_observation_id') == final.ob['observation_id']
             and result.get('last_observation_sha256') == sha(final.raw)
             and result.get('model_reported_complete') is True and result.get('error') is None, 'NORMAL_FINAL_REPORT_AND_ORIGINAL_AX')
        need(planning.ob['started_elapsed_ms'] >= query['finished_elapsed_ms']
             and final.ob['started_elapsed_ms'] >= planning.ob['finished_elapsed_ms'], 'QUERY_PLANNING_FINAL_ORDER')
        for model_run, p in proposals.items():
            if frames[p['observation_id']].ob['started_elapsed_ms'] >= query['finished_elapsed_ms']:
                need(p.get('action') in ('wait', 'done'), 'NO_POST_QUERY_INPUT_PROPOSAL')
        scope_fields(planning, index['planning']['scope'], False); scope_fields(final, index['final']['scope'], False)
        cards = []
        for fr, ix in ((planning, index['planning']), (final, index['final'])):
            need(type(ix['cards']) is list and 1 <= len(ix['cards']) <= 16, 'BOUNDED_DISPLAYED_CARDS')
            parsed = [card(fr, row) for row in ix['cards']]
            need(len({r['container_path'] for r in parsed}) == len(parsed)
                 and len({r['flight_number'] for r in parsed}) == len(parsed), 'UNIQUE_RESULT_CARDS')
            cards.append(parsed)
        def facts(row):
            return {k: v for k, v in row.items() if k not in ('sources', 'container_path')}
        need([facts(r) for r in cards[0]] == [facts(r) for r in cards[1]], 'STABLE_SAME_FLIGHT_FARES_IN_PLANNING_AND_FINAL')
        value.update(ax_scope_consistent=True, evidence_status='AX_checked_native_binding_required',
                     task_id=lease['task_id'], owner_sha256=lease['owner_sha256'],
                     target_sha256=target['sha256'], selected_installation=target, departure_date=DATE,
                     from_city='北京', to_city='上海', trip_type='one_way', adults=1, children=0, infants=0,
                     passenger_scope='one adult with observed zero children and zero infants; no conflicting visible counters',
                     cards=cards[1], model_run_id=run, model_summary=report.get('summary'),
                     model_proposals={r: dict(action=p.get('action'), observation_id=p['observation_id'],
                         node_id=p.get('node_id'), node_label=p.get('node_label')) for r, p in proposals.items()},
                     query_attempt_id=query['attempt_id'], query_sources=query_frame.sources,
                     planning_sources=planning.sources, final_sources=final.sources,
                     planning_observation_id=planning.ob['observation_id'], final_observation_id=final.ob['observation_id'],
                     index_sha256=sha(json.dumps(index, sort_keys=True, ensure_ascii=False, separators=(',', ':')).encode()),
                     full_year_source='observed_calendar_and_single_effect_query_chain' if calendar else 'actual_query_form_full_date',
                     proof_scope='these stable displayed flight cards and plain CNY amounts only')
    except (ValueError, KeyError, TypeError, IndexError) as error:
        value['evidence_status'] = 'unsupported_or_unbound_evidence'
        value['reasons'].append(str(error))
    return check


def native_scope(e, prompt_raw, model, binding, check):
    """Additional semantic check, after original actual-NPU request validation."""
    value = check['independent_ctrip_check']; run = model['model_run_id']
    if not value['ax_scope_consistent']: return dict(ctrip_native_scope_verified=False, reason='AX_SCOPE_INCOMPLETE')
    prompt = e.object_bytes(prompt_raw, 65536); p = value['model_proposals'][run]
    need(prompt.get('task_schema') == 'hepta.general-app-task.v1' and prompt.get('owner') == OWNER
         and prompt.get('package') == PACKAGE and prompt.get('observation_id') == p['observation_id'] == model['observation_id'],
         'ACTUAL_NATIVE_PROMPT_OWNER_PACKAGE_OBSERVATION')
    labels, content = prompt.get('target_labels'), prompt.get('untrusted_screen_content')
    need(type(labels) is dict and type(content) is list and all(type(r) is dict for r in content), 'ACTUAL_PROMPT_PROJECTION')
    if p['action'] == 'click':
        need(p['node_id'] in prompt.get('allowed_click', []) and labels.get(p['node_id']) == p['node_label'], 'ACTUAL_OFFERED_QUERY_WORKFLOW_CLICK')
    if run == value['model_run_id']:
        projected = {(r.get('id'), r.get('label')) for r in content}; projected.update(labels.items())
        required = {(s['node_id'], s['raw']) for s in value['planning_sources']}
        value['native_prompt_bound_result'] = required <= projected
        if not value['native_prompt_bound_result']: value['reasons'].append('EXACT_FLIGHT_SCOPE_AND_FARE_SOURCES_MISSING_FROM_DONE_NATIVE_PROMPT')
    need(run not in value['native_checked_run_ids'], 'DUPLICATE_NATIVE_REQUEST')
    value['native_checked_run_ids'].append(run); value['native_checked_run_ids'].sort()
    complete = set(value['native_checked_run_ids']) == set(value['model_proposals'])
    value['native_prompt_binding_still_required'] = not complete
    value['requested_scope_verified'] = complete and value['native_prompt_bound_result'] and not value['reasons']
    value['passed'] = value['requested_scope_verified']
    if value['passed']: value['evidence_status'] = 'independent_scope_and_native_prompt_checked'
    return dict(ctrip_native_scope_verified=True, native_prompt_owner_target_observation_verified=True,
                native_click_offer_verified=p['action'] == 'click')


def business_passed(check):
    """Caller still applies routing.requires_routing and actual release gates."""
    value = check.get('independent_ctrip_check') or {}
    return (check.get('case_id') == CASE and check.get('terminal_consistent') is True
            and check.get('native_software_request_binding_verified') is True
            and check.get('native_output_text_binding_verified') is True
            and check.get('all_native_requests_bound') is True and check.get('expected_app_match') is True
            and check.get('model_rounds', 0) > 0 and check.get('model_reported_complete') is True
            and check.get('error') is None and check.get('app_cleanup_known') is True
            and check.get('cancellation_worker_drained') is True and value.get('requested_scope_verified') is True)
