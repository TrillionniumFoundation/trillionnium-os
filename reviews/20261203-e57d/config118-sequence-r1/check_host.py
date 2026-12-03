#!/usr/bin/env python3
"""Actual R6 pure-HOST loading plus closed two-rule data/refusal regressions.

No Android ports, Phone construction, original ordinary.main, subprocess,
network, phone mutex, or device operation is used. The only additional files
under the actor root are a distinctly named inert HOST fixture, not a session.
"""
import copy
import hashlib
import json
import os
from pathlib import Path
import sys
import time
import traceback
import types

ROOT = Path('/home/qq/hepta-config118-sequence-e57dd0181fd1-20261203-r1')
OUT = ROOT / 'actual-host-check-r1'
FIXTURE = Path('/home/qq/hepta-razr-root1876-20261129/ordinary115-two-app-369b-r2/host-only-config118-sequence-closure-e57dd0181fd1-r1')
STATE = dict(path='/home/qq/hepta-razr-root1876-20261129/ordinary115-two-app-369b-r2/config-notes118-e57d-r2/entry-1796320831842965106-capture/STATE-AFTER.json',
             bytes=23428, sha256='cb2b822aa2f13638eb6cbc17f484ade2e4618d6533de61d8c711a6524d069f7d')
CLOSURE = dict(path='/home/qq/hepta-config118-sequence-cache-closure-e57dd0181fd1-20261203-r1/CLOSURE.json',
               bytes=81238, sha256='80ff41036cce04be3b85f2377fa6a9fb6e664f7ea1c57d4ee067a2cb8ea4ad61')
RECEIPTS = (
    dict(bytes=1413, sha256='d43958c85618eac212bae81ca8623ac9f1bc63012f2f32a007288c314cf5c3a2'),
    dict(bytes=1413, sha256='d91f2596bb8a85d8f5bd6b5e221de983c49780069d0e12e616b71cdd9bbb6e70'),
)
active = False
denied = []
constructors = []


def need(value, why):
    if not value:
        raise ValueError(why)


def audit(event, args):
    forbidden = event.startswith(('subprocess.', 'socket.')) or event in (
        'os.system', 'os.posix_spawn', 'os.posix_spawnp', 'os.fork', 'os.forkpty',
        'os.exec', 'os.kill', 'os.killpg', 'fcntl.flock')
    if active:
        forbidden |= event in ('os.remove', 'os.rename', 'os.rmdir', 'os.link', 'os.symlink',
                              'os.chmod', 'os.chown', 'os.truncate', 'os.mkdir', 'os.utime')
        if event == 'open':
            forbidden |= bool((args[2] or 0) & (os.O_WRONLY | os.O_RDWR | os.O_CREAT | os.O_TRUNC | os.O_APPEND))
    if forbidden:
        denied.append(event)
        raise ValueError('pure HOST check forbids live effects/mutation: ' + event)


def monitor(code, offset):
    if code.co_name == '__init__' and code.co_qualname.endswith('Phone.__init__'):
        constructors.append(dict(file=code.co_filename, line=code.co_firstlineno))
        raise ValueError('HOST check refuses Phone construction')


def tests(c):
    cases = []
    state = c.decode(c.read_ref(STATE))
    data = []
    for i, rule in enumerate(c.RULES):
        path = Path(rule['reviewed_directory']) / 'INSPECTION.json'
        receipt = c.decode(c.read_ref(dict(path=str(path), **RECEIPTS[i])))
        observation = c.decode(c.read_ref(receipt['observation']))
        capture = c.decode(c.read_ref(receipt['capture']))
        png = c.read_ref(receipt['frame'])
        data.append([copy.deepcopy(state), receipt, observation, capture, png])

    def call(index, values=None, now=None, step=None, anchor=None):
        values = copy.deepcopy(data[index]) if values is None else values
        s, r, ob, cap, png = values
        anchor = {k: copy.deepcopy(s[k]) for k in c.ANCHOR_KEYS} if anchor is None else anchor
        return c.plan_capture(index if step is None else step, s, anchor, r, ob, cap, png,
                              r['observed_host_monotonic'] + 0.01 if now is None else now)

    def case(name, fn, reject=False):
        try:
            value = fn()
        except (ValueError, KeyError, TypeError) as e:
            if not reject:
                raise
            cases.append(dict(name=name, passed=True, expected_refusal=True, error=type(e).__name__ + ': ' + str(e)))
            return None
        need(not reject, 'expected refusal did not occur: ' + name)
        cases.append(dict(name=name, passed=True, expected_refusal=False))
        return value

    def altered(index, fn):
        values = copy.deepcopy(data[index])
        fn(values)
        return call(index, values)

    for i, action in ((0, 'tap'), (1, 'scroll')):
        case('root-reviewed-original-rule-' + str(i), lambda i=i, action=action:
             need(call(i)['action'] == action, 'actual root-reviewed rule'))
    def new_identity():
        values = copy.deepcopy(data[0])
        generation = 'b4a80fa1-6c72-4bc6-a1aa-c9ee067ee721'
        for obj in (values[0], values[1], values[2], values[3]):
            obj['generation'], obj['display_id'] = generation, 157
        def walk(n):
            n['window_id'] = 312
            for child in n.get('children', []):
                walk(child)
        for w in values[2]['windows']:
            w['id'], w['display_id'] = 312, 157
            walk(w['root'])
        plan = call(0, values)
        need(plan['current_window_id'] == 312 and plan['current_display_id'] == 157
             and plan['generation'] == generation, 'bind current fixture identity, never old window/display')
    case('fresh-generation-display-and-window-binding', new_identity)
    def unknown():
        values = copy.deepcopy(data[0]); values[4] += b'unknown-image'
        values[1]['frame'].update(bytes=len(values[4]), sha256=c.sha(values[4]))
        values[3].update(png_bytes=len(values[4]), png_sha256=c.sha(values[4]))
        plan = call(0, values)
        need(plan['action'] is None and plan['review_required'] is True, 'new complete image has no input')
    case('unknown-complete-image-exits-without-input', unknown)
    case('dialog-at-first-step-is-not-auto-accepted', lambda:
         need(call(1, step=0)['action'] is None, 'unexpected reviewed image exits'))
    case('after-two-inputs-even-known-image-exits', lambda:
         need(call(0, step=2)['action'] is None, 'third action prohibited'))
    case('altered-png-byte', lambda: altered(0, lambda v: v.__setitem__(4, v[4][:-1] + bytes([v[4][-1] ^ 1]))), True)
    case('stale-120-second-frame', lambda: call(0, now=data[0][1]['observed_host_monotonic'] + 120.01), True)
    case('expired-900-second-session', lambda: call(0, now=state['host_started_monotonic'] + 900), True)
    case('released-session', lambda: altered(0, lambda v: v[0].update(released=True)), True)
    case('start-was-attempted', lambda: altered(0, lambda v: v[0].update(start_attempted=True)), True)
    case('business-task-present', lambda: altered(0, lambda v: v[0].update(business_task_id='f' * 32)), True)
    case('uncertain-previous-input', lambda: altered(0, lambda v: v[0].update(last_input_outcome='DISPATCH_PENDING_UNCERTAIN')), True)
    case('physical-change-latched', lambda: altered(0, lambda v: v[0].update(physical_change_latched=True)), True)
    case('prefill-boolean-integer-rejected', lambda: altered(0, lambda v: v[0].update(ordinary_prefill_only=1)), True)
    case('display-boolean-rejected', lambda: altered(0, lambda v: v[1].update(display_id=True)), True)
    case('foreign-owner-receipt', lambda: altered(0, lambda v: v[1].update(owner_sha256='0' * 64)), True)
    case('different-generation-observation', lambda: altered(0, lambda v: v[2].update(generation='0' * 36)), True)
    case('physical-window-refused', lambda: altered(0, lambda v: v[2]['windows'][0].update(display_id=0)), True)
    case('no-focused-window', lambda: altered(0, lambda v: v[2]['windows'][0].update(focused=False)), True)
    case('two-focused-windows', lambda: altered(0, lambda v: v[2]['windows'].append(copy.deepcopy(v[2]['windows'][0]))), True)
    case('foreign-node-package', lambda: altered(0, lambda v: v[2]['windows'][0]['root'].update(package='com.other.app')), True)
    case('node-window-mismatch', lambda: altered(0, lambda v: v[2]['windows'][0]['root'].update(window_id=987)), True)
    case('suppressing-observation', lambda: altered(0, lambda v: v[2].update(non_suppressing=False)), True)
    case('foreign-capture-display', lambda: altered(0, lambda v: v[3].update(display_id=0)), True)
    case('metadata-does-not-cover-complete-png', lambda: altered(0, lambda v: v[3].update(png_bytes=v[3]['png_bytes'] - 1)), True)
    case('wrong-window-title', lambda: altered(0, lambda v: v[2]['windows'][0].update(title='Unknown')), True)
    def target(v, i):
        return [n for n in c.focused_nodes(v[2], v[0])[1] if c.typed_same(c.stable_node(n), c.RULES[i]['node'])][0]
    case('target-visible-integer-refused', lambda: altered(0, lambda v: target(v, 0).update(visible=1)), True)
    case('target-changed-bounds', lambda: altered(1, lambda v: target(v, 1).update(bounds='43 141 678 1163')), True)
    case('target-disabled', lambda: altered(0, lambda v: target(v, 0).update(enabled=False)), True)
    case('unexpected-extra-target-field', lambda: altered(0, lambda v: target(v, 0).update(id='unexpected:id')), True)
    case('duplicate-target', lambda: altered(0, lambda v: v[2]['windows'][0]['root'].setdefault('children', []).append(copy.deepcopy(target(v, 0)))), True)
    case('changed-original-anchor', lambda: call(0, anchor={**{k: state[k] for k in c.ANCHOR_KEYS}, 'owner': 'changed'}), True)

    class DataSequence(c.Sequence):
        # Explicit pure data flow driver; no actor, Phone, Android port or source mutation.
        def __init__(self, actions, fail=False):
            self.actions, self.fail, self.events, self.used = actions, fail, [], set()
        def capture(self, step):
            self.events.append(('capture', step))
            action = self.actions[step] if step < len(self.actions) else None
            return (dict(action=action, frame_sha256='a' * 64, selector={'node_text': 'settings'},
                         coordinates={'x': 1, 'y': 1}), dict(path='/fixture/receipt', sha256=str(step)), {})
        def invoke(self, command, extra=()):
            self.events.append((command, tuple(extra)))
            if self.fail:
                raise ValueError('fixture original-entry refusal')
    def bounded():
        seq = DataSequence(['tap', 'scroll', None]); value = seq.run()
        need([x[0] for x in seq.events] == ['capture', 'tap', 'capture', 'scroll', 'capture']
             and value['configuration_complete'] is False and value['review_required'] is True,
             'two inputs / three captures only')
    case('sequence-two-inputs-three-captures-then-review', bounded)
    def stop_unknown():
        seq = DataSequence([None]); seq.run(); need(seq.events == [('capture', 0)], 'unknown first frame cannot dispatch')
    case('sequence-unknown-first-frame-zero-inputs', stop_unknown)
    def stop_refused():
        seq = DataSequence(['tap', 'scroll', None], True)
        try:
            seq.run()
        except ValueError:
            need([x[0] for x in seq.events] == ['capture', 'tap'], 'refusal must not retry/capture/continue')
            return
        raise ValueError('expected fixture refusal')
    case('sequence-original-input-refusal-never-retried', stop_refused)
    return cases


def main():
    global active
    os.umask(0o077); sys.dont_write_bytecode = True
    OUT.mkdir(mode=0o700)
    manifest = json.loads((ROOT / 'SOURCE-MANIFEST.json').read_bytes())
    row = manifest['files']['config_sequence.py']; raw = (ROOT / 'config_sequence.py').read_bytes()
    need((len(raw), hashlib.sha256(raw).hexdigest()) == (row['bytes'], row['sha256']), 'complete staged caller pin')
    c = types.ModuleType('_reviewed_config118_sequence'); c.__file__ = str(ROOT / 'config_sequence.py')
    exec(compile(raw, c.__file__, 'exec'), c.__dict__)
    report = dict(schema='hepta.config118.sequence-pure-host-check.v1', passed=False, phone_operations=0,
                  Phone_constructor_calls=constructors, denied_effect_attempts=denied, ordinary_main_called=False,
                  cProfile_used=False, source=dict(path=c.__file__, **row), phases=[])
    m = sys.monitoring; slots = [i for i in range(6) if m.get_tool(i) is None]
    need(slots, 'free constructor observation slot')
    slot = slots[-1]; owner = 'hepta-config118-pure-host-' + str(os.getpid())
    m.use_tool_id(slot, owner); m.register_callback(slot, m.events.PY_START, monitor); m.set_events(slot, m.events.PY_START)
    sys.addaudithook(audit)
    begin = time.monotonic()
    try:
        active = True
        report['cases'] = tests(c)
        report['reviewed_origins'] = c.reviewed_origins()
        closure = c.decode(c.read_ref(CLOSURE))
        need(closure['directory_count'] == 373 and not closure['actor_root_directories'], 'no mutable actor directory membership')
        need(all('/config-' not in row['path'] for row in closure['actor_root_files']), 'no configuration session in recorded files')
        report['closure'] = CLOSURE
        def phase(name, fn):
            start = time.monotonic(); value = fn()
            report['phases'].append(dict(name=name, wall_seconds=time.monotonic() - start))
            return value
        bridge, actor = phase('complete_original_r6_load_once', c.loaded_actor)
        guards = c.guard_snapshot(bridge, actor)
        before = phase('full_original_install_replay_before_host_fixture', actor.verify_install_binding)
        metrics_before = copy.deepcopy(sys.modules['binding_core118']._READ_REPLAY._metrics)
        active = False
        need(not FIXTURE.exists(), 'create-only inert HOST fixture')
        FIXTURE.mkdir(mode=0o700)
        first = c.put(FIXTURE / 'HOST-ONLY.json', dict(schema='hepta.inert-host-directory-test.v1', phone_session=False))
        entry = FIXTURE / 'entry-host-only-1'; entry.mkdir(mode=0o700)
        c.put(entry / 'HOST-ONLY-RESULT.json', dict(phone_operations=0, ordinary_main_called=False))
        active = True
        after_create = phase('full_original_install_replay_after_new_host_directory', actor.verify_install_binding)
        active = False
        c.put(FIXTURE / 'HOST-ONLY-SECOND.json', dict(no_state_or_nonce_file_created=True))
        second = FIXTURE / 'entry-host-only-2'; second.mkdir(mode=0o700)
        c.put(second / 'HOST-ONLY-RESULT.json', dict(phone_operations=0, ordinary_main_called=False))
        active = True
        after_append = phase('full_original_install_replay_after_new_host_log', actor.verify_install_binding)
        need(c.typed_same(before, after_create) and c.typed_same(before, after_append), 'complete proof unchanged after inert logs')
        c.require_same_guards(bridge, actor, guards)
        metrics = copy.deepcopy(sys.modules['binding_core118']._READ_REPLAY._metrics)
        need(len(metrics) > len(metrics_before) and all(x['initial_full_verifier'] is False
             and x['whole_file_reads'] == 25731 and x['whole_bytes_rehashed'] == 1687685122
             and x['complete_directories'] == 373 and x['filesystem_predicates'] == 110506
             for x in metrics[len(metrics_before):]),
             'new inert host directories/logs preserve historical full-read cache hits')
        need(not denied and not constructors, 'no swallowed host-only effect refusal')
        report.update(passed=True, total_cases=len(report['cases']), cache_calls=metrics,
                      original_install_proof_equal_before_after=True, source_functions_unchanged=True,
                      inert_host_fixture=str(FIXTURE), fixture_marker=first,
                      no_state_or_nonce_file_created=True, current_phone_session_admission=False)
    except BaseException as error:
        report.update(error=type(error).__name__ + ': ' + str(error), traceback=traceback.format_exc())
    finally:
        active = False
        report['wall_seconds'] = time.monotonic() - begin
        if m.get_tool(slot) == owner:
            m.set_events(slot, 0); m.register_callback(slot, m.events.PY_START, None); m.free_tool_id(slot)
            report['constructor_observer_restored'] = True
        else:
            report.update(passed=False, constructor_observer_restored=False, error='foreign monitor slot owner; left untouched')
        result = c.put(OUT / 'RESULT.json', report)
        print(json.dumps(dict(passed=report['passed'], cases=report.get('total_cases'), result=result,
                             wall_seconds=report['wall_seconds'], phases=report['phases'], error=report.get('error'))))
    return 0 if report['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
