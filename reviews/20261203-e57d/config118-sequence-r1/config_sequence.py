#!/usr/bin/env python3
"""Two reviewed Hepta settings inputs through the unchanged R6 ordinary entry.

This caller does not create a display, start a task, edit phone files, or acquire
device authority. Each capture/input calls the original ordinary.main through
the original bridge wrapper; that entry retains all live checks and its lock.
Only historical source loading is shared within this process. No live result is
cached. A new image, unexpected page, or any refused entry stops the sequence.
"""
import argparse
import copy
import hashlib
import json
import math
import os
from pathlib import Path
import re
import stat
import sys
import time
import traceback
import types

B = Path('/home/qq/hepta-razr-root1876-20261129')
ACTOR_ROOT = B / 'ordinary115-two-app-369b-r2'
SESSION = ACTOR_ROOT / 'config-notes118-e57d-r3'
HOST_ROOT = Path('/home/qq/hepta-config118-sequence-e57dd0181fd1-20261203-r1')
BRIDGE = dict(path='/home/qq/hepta-three-app-runtime118-e57dd0181fd1-20261203-r6/three_app118.py',
              bytes=26475, sha256='12e4bd03eeec73e8c5ae7463f9bbdd6820d719bcfdbdd774ec59fef1df07860c')
READY = dict(path=str(B / 'ordinary118-readonce-e57dd0181fd1-20261203-r4/READY.json'),
             bytes=4358, sha256='e0105fd527b3efdf7c22c6dc04b20bfd66965171a55cd110ce97561113a72c26')
EXPORT = dict(path=str(B / 'ordinary118-readonce-business-e57dd0181fd1-r4/EXPORT.json'),
              bytes=6039, sha256='455a3d33b0420cc33221634e81e9c7531c291933535afb06f63cddc0b903c0b8')
PKG = 'org.trillionnium.hepta.local'
ATTRS = ('st_dev', 'st_ino', 'st_uid', 'st_gid', 'st_mode', 'st_nlink', 'st_size', 'st_mtime_ns', 'st_ctime_ns')
RULES = (
    dict(name='open_automatic_target_manager', command='tap',
         frame=dict(bytes=216062, sha256='6156c481ad6f846c7da6e71bd6f9f0303e17cc8cdf406f52769e0b66862d842a'),
         reviewed_directory=str(ACTOR_ROOT / 'config-notes118-e57d-r2/entry-1796320831842965106-capture/review'),
         reviewed_observation=dict(bytes=30456, sha256='9342be3ee900c364690577a1c2708cf5e2374d10ecad1c1d70639a147b47fe64'),
         title='Hepta', selector=dict(node_text='管理自动目标与首选模型（3 个）'),
         node={'package': PKG, 'class': 'android.widget.Button', 'text': '管理自动目标与首选模型（3 个）',
               'description': 'null', 'bounds': '24 649 696 721', 'clickable': True, 'enabled': True,
               'checkable': False, 'checked': False, 'scrollable': False, 'editable': False, 'visible': True},
         coordinates=dict(x=360, y=685)),
    dict(name='scroll_automatic_target_manager_once', command='scroll',
         frame=dict(bytes=222257, sha256='147e779d4db43f251617d98bc018b1c93ce61b4b387b931f9e026c1bb09c7b87'),
         reviewed_directory=str(ACTOR_ROOT / 'config-notes118-e57d-r2/entry-1796321065835303528-capture/review'),
         reviewed_observation=dict(bytes=20906, sha256='27a1bd6c39b106fe91266f598a56cfbdc384eb3ab4971e656452fa69364bcef0'),
         title='自动目标与模型（最多 6 个应用实例，每个选一项）', selector=dict(node_id='android:id/select_dialog_listview'),
         node={'package': PKG, 'class': 'android.widget.ListView', 'id': 'android:id/select_dialog_listview',
               'text': 'null', 'description': 'null', 'bounds': '42 141 678 1163', 'clickable': False,
               'enabled': True, 'checkable': False, 'checked': False, 'scrollable': True,
               'editable': False, 'visible': True},
         coordinates=dict(x=360, y=1080, x2=360, y2=180, duration=400)),
)
ANCHOR_KEYS = ('schema', 'apk_sha256', 'source_head', 'source_manifest_sha256', 'host_boot', 'phone_boot',
               'owner', 'owner_sha256', 'selection_mode', 'automatic_list_sha256', 'automatic_instance_key',
               'target_package', 'target_user', 'generation', 'display_id', 'host_started_monotonic',
               'remote', '_prepared_out', 'pid', 'display_group_id', 'selected_target_scope_source')


def need(value, why):
    if not value:
        raise ValueError(why)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def typed_same(left, right):
    if type(left) is not type(right):
        return False
    if type(left) is dict:
        return left.keys() == right.keys() and all(typed_same(left[k], right[k]) for k in left)
    if type(left) is list:
        return len(left) == len(right) and all(typed_same(a, b) for a, b in zip(left, right))
    return left == right


def decode(raw):
    def pairs(rows):
        value = {}
        for k, v in rows:
            need(k not in value, 'duplicate JSON key')
            value[k] = v
        return value
    return json.loads(raw.decode('utf-8', 'strict'), object_pairs_hook=pairs,
                      parse_constant=lambda v: (_ for _ in ()).throw(ValueError(v)))


def regular(path, limit=32 * 1024 * 1024):
    path = Path(path)
    need(path.is_absolute() and path.resolve() == path, 'canonical complete original')
    before = path.lstat()
    need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1 and 0 <= before.st_size <= limit,
         'bounded single-link regular original')
    raw = path.read_bytes()
    after = path.lstat()
    need(all(getattr(before, k) == getattr(after, k) for k in ATTRS), 'original changed during whole read')
    return raw


def read_ref(row):
    need(type(row) is dict and set(row) == {'path', 'bytes', 'sha256'} and type(row['path']) is str
         and type(row['bytes']) is int and 0 <= row['bytes'] <= 32 * 1024 * 1024
         and type(row['sha256']) is str and re.fullmatch('[0-9a-f]{64}', row['sha256']), 'closed whole-byte reference')
    raw = regular(row['path'])
    need((len(raw), sha(raw)) == (row['bytes'], row['sha256']), 'whole original reference differs')
    return raw


def ref(path):
    raw = regular(path)
    return dict(path=str(path), bytes=len(raw), sha256=sha(raw))


def put_raw(path, raw):
    with path.open('xb') as stream:
        stream.write(raw)
        stream.flush()
        os.fsync(stream.fileno())
    need(regular(path) == raw, 'complete create-only caller evidence readback')
    return ref(path)


def put(path, value):
    return put_raw(path, (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode())


def loaded_actor():
    """Exactly one full R6 parent load and one full R6 business export load."""
    raw = read_ref(BRIDGE)
    ready, export = decode(read_ref(READY)), decode(read_ref(EXPORT))
    need(typed_same(export['parent_ready'], READY) and export['passed'] is True, 'same real completed parent/export')
    bridge = types.ModuleType('_hepta_reviewed_config_r6_bridge')
    bridge.__file__ = BRIDGE['path']
    exec(compile(raw, bridge.__file__, 'exec'), bridge.__dict__)
    parent = bridge.load_actor(Path(READY['path']), READY['sha256'], Path(ready['binding']['path']))
    actor = bridge.load_business_export(parent, Path(EXPORT['path']), EXPORT['sha256'], Path(READY['path']), READY['sha256'])
    need(typed_same(parent._ordinary118_handoff_proof, ready['proof'])
         and typed_same(actor._business118_export_proof, export['proof']), 'complete original parent/business proofs')
    need(actor.ROOT == ACTOR_ROOT and actor.PKG == PKG, 'original reviewed actor identity')
    return bridge, actor


def config_state(state, anchor, now):
    need(type(state) is dict and all(k in state for k in ANCHOR_KEYS), 'complete original configuration state')
    need(typed_same({k: state[k] for k in ANCHOR_KEYS}, anchor), 'session identity changed; never adopt another state')
    need(state.get('ordinary_prefill_only') is True and state.get('status') == 'PREPARED_AWAITING_FRAME_REVIEW'
         and state.get('selection_mode') == 'automatic_saved_targets', 'ordinary prefill settings session only')
    for k in ('start_attempted', 'business_start_observed', 'automatic_start_validated', 'released', 'physical_change_latched'):
        need(k not in state or state[k] is False, 'settings-only session has forbidden flag: ' + k)
    need(state.get('business_task_id') is None and state.get('last_input_outcome') in (None, 'TRANSPORT_RETURNED'),
         'no business task or uncertain previous input')
    need(all(type(state.get(k)) is int and state[k] == 0 for k in
             ('main_screen_inputs', 'cover_screen_inputs', 'business_app_inputs')), 'zero physical/business input counters')
    need(type(state['display_id']) is int and state['display_id'] > 1
         and type(state['generation']) is str and re.fullmatch('[0-9a-f-]{36}', state['generation'])
         and type(state['owner']) is str and sha(state['owner'].encode()) == state['owner_sha256'],
         'current owned display/generation/owner')
    start = state['host_started_monotonic']
    need(type(start) in (int, float) and math.isfinite(start) and type(now) in (int, float)
         and math.isfinite(now) and 0 <= now - start < 900, 'original 900-second lifetime; no extension')


def focused_nodes(ob, state):
    need(type(ob) is dict and ob.get('non_suppressing') is True
         and type(ob.get('display_id')) is int and ob['display_id'] == state['display_id']
         and ob.get('generation') == state['generation'] and type(ob.get('uptime_ms')) is int and ob['uptime_ms'] >= 0,
         'actual current non-suppressing owned observation')
    ws = ob.get('windows')
    need(type(ws) is list and ws and all(type(w) is dict and type(w.get('display_id')) is int
         and w['display_id'] == state['display_id'] for w in ws), 'only actual owned display windows')
    focused = [w for w in ws if w.get('focused') is True]
    need(len(focused) == 1, 'one actual focused window')
    window = focused[0]
    need(type(window.get('id')) is int and window['id'] > 0, 'positive current focused window ID')
    nodes = []
    def walk(node, depth=0):
        need(type(node) is dict and depth <= 40 and len(nodes) < 4096 and node.get('package') == PKG
             and type(node.get('window_id')) is int and node['window_id'] == window['id'],
             'every focused node belongs to the current Hepta window')
        nodes.append(node)
        children = node.get('children', [])
        need(type(children) is list, 'complete AX children')
        for child in children:
            walk(child, depth + 1)
    walk(window.get('root'))
    return window, nodes


def stable_node(node):
    return {k: v for k, v in node.items() if k not in ('window_id', 'children')}


def plan_capture(step, state, anchor, receipt, observation, capture, png, now):
    """Pure data decision; unknown/unexpected images produce no input plan."""
    need(type(step) is int and 0 <= step <= len(RULES), 'bounded two-step sequence')
    config_state(state, anchor, now)
    need(type(receipt) is dict and receipt.get('schema') == 'hepta.ordinary-vd-inspection.r18.v1', 'original inspection schema')
    for k, state_key in (('generation', 'generation'), ('display_id', 'display_id'), ('apk_sha256', 'apk_sha256'),
                          ('head', 'source_head'), ('source_manifest_sha256', 'source_manifest_sha256'),
                          ('host_boot', 'host_boot'), ('phone_boot', 'phone_boot'), ('owner_sha256', 'owner_sha256')):
        need(typed_same(receipt.get(k), state[state_key]), 'current capture identity: ' + k)
    seen = receipt.get('observed_host_monotonic')
    need(type(seen) in (int, float) and math.isfinite(seen) and 0 <= now - seen <= 120,
         'original reviewed-frame 120-second limit; no extension')
    frame = receipt.get('frame')
    need(type(png) is bytes and type(frame) is dict and type(frame.get('bytes')) is int
         and len(png) == frame['bytes'] and sha(png) == frame.get('sha256'), 'full actual PNG digest')
    need(type(capture) is dict and capture.get('generation') == state['generation']
         and type(capture.get('display_id')) is int and capture['display_id'] == state['display_id']
         and type(capture.get('width')) is int and capture['width'] == 720
         and type(capture.get('height')) is int and capture['height'] == 1280
         and type(capture.get('png_bytes')) is int and capture['png_bytes'] == len(png)
         and capture.get('png_sha256') == frame['sha256'] and type(capture.get('uptime_ms')) is int
         and capture['uptime_ms'] >= observation.get('uptime_ms', -1), 'complete current capture metadata')
    window, nodes = focused_nodes(observation, state)
    matches = [i for i, r in enumerate(RULES) if (len(png), sha(png)) == (r['frame']['bytes'], r['frame']['sha256'])]
    if step == len(RULES) or matches != [step]:
        return dict(action=None, reason='two_reviewed_inputs_finished' if step == len(RULES) else 'new_or_unexpected_image',
                    review_required=True, current_window_id=window['id'], matched_reviewed_rule_indices=matches)
    rule = RULES[step]
    need(window.get('title') == rule['title'], 'reviewed Hepta window title differs')
    eligible = [n for n in nodes if all(n.get(k.removeprefix('node_')) == v for k, v in rule['selector'].items())]
    need(len(eligible) == 1 and typed_same(stable_node(eligible[0]), rule['node']), 'one complete exact reviewed AX target')
    return dict(action=rule['command'], name=rule['name'], selector=copy.deepcopy(rule['selector']),
                coordinates=copy.deepcopy(rule['coordinates']), frame_sha256=frame['sha256'],
                current_window_id=window['id'], current_display_id=state['display_id'], generation=state['generation'],
                stable_target=copy.deepcopy(rule['node']), start_task=False, business_app_inputs=0)


def reviewed_origins():
    refs = []
    for rule in RULES:
        directory = Path(rule['reviewed_directory'])
        frame = dict(path=str(directory / 'frame.png'), **rule['frame'])
        observation = dict(path=str(directory / 'observation.json'), **rule['reviewed_observation'])
        read_ref(frame)
        value = decode(read_ref(observation))
        window, nodes = focused_nodes(value, value)
        candidates = [n for n in nodes if typed_same(stable_node(n), rule['node'])]
        need(len(candidates) == 1 and window['title'] == rule['title'], 'rule equals root-reviewed original AX')
        refs.append(dict(name=rule['name'], frame=frame, observation=observation,
                         old_display_or_window_authority_reused=False))
    return refs


def guard_snapshot(bridge, actor):
    names = ('main', 'input_once', 'live', 'focused', 'inspect', 'target_node', 'verify_host_code', 'verify_install_binding')
    functions = [(getattr(actor, name), getattr(actor, name).__code__) for name in names]
    functions += [(bridge.ordinary, bridge.ordinary.__code__), (actor.Phone.__init__, actor.Phone.__init__.__code__),
                  (actor.Phone.command, actor.Phone.command.__code__)]
    identities = copy.deepcopy({k: getattr(actor, k) for k in
                               ('APK', 'HEAD', 'SOURCE_MANIFEST_SHA', 'HOST_BOOT', 'PHONE_BOOT', 'SERIAL', 'LOCK_ID', 'PHONE_READY')})
    return names, functions, identities


def require_same_guards(bridge, actor, snapshot):
    names, previous, identities = snapshot
    current = [(getattr(actor, name), getattr(actor, name).__code__) for name in names]
    current += [(bridge.ordinary, bridge.ordinary.__code__), (actor.Phone.__init__, actor.Phone.__init__.__code__),
                (actor.Phone.command, actor.Phone.command.__code__)]
    need(all(a is c and b is d for (a, b), (c, d) in zip(previous, current))
         and typed_same({k: getattr(actor, k) for k in identities}, identities), 'original functions/identity globals changed')
    read_ref(BRIDGE)


class Sequence:
    def __init__(self, bridge, actor, anchor, output):
        self.bridge, self.actor, self.anchor, self.output = bridge, actor, anchor, output
        self.guards = guard_snapshot(bridge, actor)
        self.calls = []
        self.used = set()

    def state(self):
        state = self.bridge.state_read(self.actor, SESSION)
        config_state(state, self.anchor, time.monotonic())
        return state

    def invoke(self, command, extra=()):
        need(command in ('capture', 'tap', 'scroll'), 'only captures and two settings inputs')
        require_same_guards(self.bridge, self.actor, self.guards)
        self.state()
        before = {p.name for p in SESSION.iterdir() if p.name.startswith('entry-')}
        argv = [command, '--session', str(SESSION)] + list(extra)
        need('--start-task' not in argv and '开始任务' not in argv and '停止' not in argv, 'no Start/Stop interface')
        row = dict(command=command, argv=argv, original_entry_started=True)
        self.calls.append(row)
        started = time.monotonic()
        try:
            code = self.bridge.ordinary(self.actor, argv)
            row['returncode'] = code
        finally:
            row['wall_seconds'] = time.monotonic() - started
        fresh = sorted(p.name for p in SESSION.iterdir() if p.name.startswith('entry-') and p.name not in before)
        need(len(fresh) == 1 and re.fullmatch('entry-[0-9]+-' + command, fresh[0]), 'one new original entry directory')
        directory = SESSION / fresh[0]
        row['result'] = ref(directory / 'RESULT.json')
        original = decode(read_ref(row['result']))
        need(type(code) is int and code == 0 and original.get('passed') is True
             and original.get('command') == command and original.get('operation_lock_acquired') is True,
             'original ordinary entry refused; never retry automatically')
        need(all(type(original.get(k)) is int and original[k] == 0 for k in
                 ('main_screen_inputs', 'cover_screen_inputs', 'business_app_inputs')), 'original entry effect boundary')
        need(original.get('physical_change_latched') is False and original.get('evidence_dir') == str(directory)
             and original.get('latest_state_path') == str(SESSION / 'STATE.json'), 'original owned entry receipt')
        read_ref(original['state'])
        if command != 'capture':
            need(original.get('status') == 'ONE_ORDINARY_UI_INPUT_OBSERVED'
                 and original.get('task_id') is None and original.get('next_input_requires_new_capture') is True,
                 'one settings input and no business task')
            admission = decode(read_ref(original['admission']))
            need(admission.get('start_task') is False and admission.get('ordinary_hepta_ui_only') is True
                 and type(admission.get('business_app_inputs')) is int and admission['business_app_inputs'] == 0
                 and admission.get('automatic_retry') is False, 'original settings-only input admission')
        require_same_guards(self.bridge, self.actor, self.guards)
        self.state()
        return original

    def capture(self, step):
        result = self.invoke('capture')
        state = self.state()
        latest = state.get('latest_inspection')
        need(typed_same(latest, result.get('inspection')) and latest['sha256'] not in self.used
             and latest['sha256'] not in state.get('consumed_inspections', []), 'new unconsumed latest actual capture')
        receipt = decode(read_ref(latest))
        directory = Path(result['evidence_dir']) / 'review'
        need(latest['path'] == str(directory / 'INSPECTION.json'), 'current entry inspection only')
        for k, name in (('frame', 'frame.png'), ('observation', 'observation.json'), ('capture', 'capture.json')):
            need(receipt[k]['path'] == str(directory / name), 'same current entry ' + k)
        png = read_ref(receipt['frame'])
        observation, capture = decode(read_ref(receipt['observation'])), decode(read_ref(receipt['capture']))
        plan = plan_capture(step, state, self.anchor, receipt, observation, capture, png, time.monotonic())
        review = dict(step=step, inspection=latest, frame=receipt['frame'], observation=receipt['observation'],
                      capture=receipt['capture'], plan=plan, generation=state['generation'], display_id=state['display_id'])
        put(self.output / ('capture-' + str(step) + '.json'), review)
        return plan, latest, review

    def run(self):
        reviews = []
        for step in range(len(RULES) + 1):
            plan, latest, review = self.capture(step)
            reviews.append(review)
            if plan['action'] is None:
                return dict(status='REVIEW_REQUIRED', review_required=True, reviews=reviews,
                            completed_reviewed_input_count=step, configuration_complete=False)
            self.used.add(latest['sha256'])
            extra = ['--capture-receipt', latest['path'], '--frame-sha256', plan['frame_sha256']]
            for key, value in list(plan['selector'].items()) + list(plan['coordinates'].items()):
                extra += ['--' + key.replace('_', '-'), str(value)]
            self.invoke(plan['action'], extra)
        raise AssertionError('bounded sequence must return for review')


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--initial-state-sha256', required=True)
    ap.add_argument('--generation', required=True)
    ap.add_argument('--display-id', type=int, required=True)
    ap.add_argument('--owner-sha256', required=True)
    ap.add_argument('--output', type=Path, required=True)
    args = ap.parse_args()
    need(all(re.fullmatch('[0-9a-f]{64}', v) for v in (args.initial_state_sha256, args.owner_sha256)), 'explicit fresh state and owner hashes')
    need(args.output.is_absolute() and args.output.resolve() == args.output and args.output.parent == HOST_ROOT
         and not args.output.exists(), 'new independent caller output')
    sys.dont_write_bytecode = True
    os.umask(0o077)
    args.output.mkdir(mode=0o700)
    report = dict(schema='hepta.config118.reviewed-same-process-sequence.v1', passed=False,
                  bridge=BRIDGE, ready=READY, export=EXPORT, session=str(SESSION), live_state_cached=False,
                  original_functions_modified=False, automatic_retry=False, starts_requested=0,
                  business_app_inputs_requested=0, original_120s_and_1_5s_and_900s_guards_preserved=True,
                  configuration_complete=False, grants_input_authority=False)
    sequence = None
    begin = time.monotonic()
    try:
        report['reviewed_origins'] = reviewed_origins()
        bridge, actor = loaded_actor()
        report['historical_load_wall_seconds'] = time.monotonic() - begin
        initial = regular(SESSION / 'STATE.json')
        need(sha(initial) == args.initial_state_sha256, 'new session initial full state differs')
        state = bridge.state_read(actor, SESSION)
        need(typed_same(state, decode(initial)) and state.get('generation') == args.generation
             and type(state.get('display_id')) is int and state['display_id'] == args.display_id
             and state.get('owner_sha256') == args.owner_sha256, 'explicit current session authority binding')
        anchor = copy.deepcopy({k: state[k] for k in ANCHOR_KEYS})
        config_state(state, anchor, time.monotonic())
        report['initial_state'] = put_raw(args.output / 'INITIAL-STATE.json', initial)
        report['initial_state_original_path'] = str(SESSION / 'STATE.json')
        report['anchor'] = anchor
        sequence = Sequence(bridge, actor, anchor, args.output)
        report.update(sequence.run(), passed=True)
    except BaseException as error:
        report.update(error=type(error).__name__ + ': ' + str(error), traceback=traceback.format_exc(),
                      status='STOPPED_WITHOUT_AUTOMATIC_RETRY', review_required=True)
    finally:
        report['wall_seconds'] = time.monotonic() - begin
        report['ordinary_calls'] = sequence.calls if sequence else []
        report['phone_entry_invocations'] = len(report['ordinary_calls'])
        report['input_entry_invocations'] = sum(c['command'] in ('tap', 'scroll') for c in report['ordinary_calls'])
        saved = put(args.output / 'RESULT.json', report)
        print(json.dumps(dict(result=saved, passed=report['passed'], status=report['status'],
                             configuration_complete=False, review_required=True), ensure_ascii=False))
    return 0 if report['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
