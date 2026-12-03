#!/usr/bin/env python3
"""Join a real 119 Ctrip archive, unchanged native-model validators and SDK facts.

This program never creates a live Session/Guard/permit, calls a phone API, runs a
model, or replays an action. A successful result is historical evidence only.
The installed-source/ordinary-Start/outer-release/physical-screen join remains
the caller's separate responsibility. Missing evidence is an explicit refusal.
"""
from pathlib import Path
import argparse
import calendar
import datetime as dt
import hashlib
import json
import os
import re
import stat
import sys
import types

APK = '8923784fc2b5d54a418673babfe83b428629b92270a57c8c8e400089a529525b'
SOURCE = '109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf'
SDK = '432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73'
PACKAGE = 'ctrip.android.view'
FORM, CALENDAR, RESULTS = 'ctrip_single_flight_form', 'ctrip_native_calendar', 'ctrip_single_flight_results'
MODEL = re.compile(r'task/step-([0-9]{2})-model-([01])[.]json')
ACTION = re.compile(r'task/step-([0-9]{2})-action[.]json')
PAGE = re.compile(r'task/native-app-page-([0-9]{4})[.]json')
ID = re.compile('[0-9a-f]{32}')
HEX = re.compile('[0-9a-f]{64}')
BASE_FIELDS = ('task_id', 'owner_sha256', 'execution_target_sha256', 'authorization_sha256', 'profile_target')
PROFILE_OWNER = ('target_sha256', 'generation', 'display_id', 'task_id', 'parent_task_id',
                 'task_token_id', 'user_id', 'user_serial', 'full_uid')
TEXT_DRIVER = Path('/home/qq/hepta-three-app-readonly118-e57dd0181fd1-20261203-r1/NotesReceiptReplay.py')
TEXT_DRIVER_SHA = '9f7956246a559245ee1dffd9a3f51c694c71acee26fbf7178b5e52667982cd56'


def need(ok, why):
    if not ok:
        raise ValueError(why)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def decode(raw):
    def pairs(rows):
        out = {}
        for key, value in rows:
            need(key not in out, 'duplicate JSON key')
            out[key] = value
        return out
    return json.loads(raw.decode('utf-8', 'strict'), object_pairs_hook=pairs,
                      parse_constant=lambda v: (_ for _ in ()).throw(ValueError(v)))


def same(a, b, why):
    # JSON equality here is type sensitive: true must not equal 1, nor 1.0 equal 1.
    need(json.dumps(a, sort_keys=True, ensure_ascii=False, allow_nan=False)
         == json.dumps(b, sort_keys=True, ensure_ascii=False, allow_nan=False), why)


def integer(value, why, minimum=0):
    need(type(value) is int and minimum <= value <= 9223372036854775807, why)
    return value


def date(value):
    need(type(value) is str and re.fullmatch(r'[0-9]{4}-[0-9]{2}-[0-9]{2}', value), 'literal ISO date')
    return dt.date.fromisoformat(value)


def fingerprint(value):
    """Exact data encoding of actual119 NativeAppEvidence.fingerprint (not JSON)."""
    def encode(v, depth):
        need(depth <= 16, 'original evidence fingerprint depth')
        if v is None:
            return 'n'
        if type(v) is str:
            return 's' + str(len(v.encode())) + ':' + v
        if type(v) is bool:
            return 't' if v else 'f'
        if type(v) is int:
            need(-9223372036854775808 <= v <= 9223372036854775807, 'Java signed integer')
            return 'i' + str(v) + ';'
        if type(v) is list:
            return '[' + ''.join(encode(x, depth + 1) for x in v) + ']'
        need(type(v) is dict and all(type(k) is str for k in v), 'native evidence scalar type')
        keys = sorted(v, key=lambda s: s.encode('utf-16-be'))
        return '{' + ''.join(encode(k, depth + 1) + encode(v[k], depth + 1) for k in keys) + '}'
    return sha(encode(value, 0).encode())


def original(path, cap=32 * 1024 * 1024):
    need(path.is_absolute() and path.resolve() == path, 'canonical complete original path')
    a = path.lstat()
    need(stat.S_ISREG(a.st_mode) and a.st_nlink == 1 and a.st_size <= cap, 'bounded single-link original')
    raw = path.read_bytes()
    b = path.lstat()
    need(all(getattr(a, k) == getattr(b, k) for k in
             ('st_dev', 'st_ino', 'st_mode', 'st_nlink', 'st_size', 'st_mtime_ns', 'st_ctime_ns')),
         'original changed during read')
    return raw


def ref(path):
    raw = original(path)
    return dict(path=str(path), bytes=len(raw), sha256=sha(raw))


def pin(path, expected):
    need(type(expected) is str and HEX.fullmatch(expected), 'explicit original SHA256')
    raw = original(path)
    need(sha(raw) == expected, 'complete pinned input ' + path.name)
    return raw


def save(path, value):
    raw = (json.dumps(value, sort_keys=True, ensure_ascii=False, indent=2, allow_nan=False) + '\n').encode()
    with path.open('xb') as f:
        f.write(raw)
        f.flush()
        os.fsync(f.fileno())
    return ref(path)


def no_effects(event, args):
    if event.startswith(('subprocess.', 'socket.')) or event in (
            'os.system', 'os.posix_spawn', 'os.exec', 'os.fork', 'os.forkpty', 'pty.spawn'):
        raise RuntimeError('data-only history consumer forbids process/network effects: ' + event)


class Archive:
    def __init__(self, root, report_sha, state_path, state_sha):
        need(root.is_absolute() and root.resolve() == root and root.is_dir(), 'canonical archive root')
        self.root, self.state_path = root, state_path
        self.report_sha, self.state_sha = report_sha, state_sha
        self.report = r = decode(pin(root / 'RESULT.json', report_sha))
        self.state = state = decode(pin(state_path, state_sha))
        need(r['schema'] == 'hepta.ordinary-original-three-app-collection.v2' and r['passed'] is True
             and r['business_qualified'] is False and r['local_native_receipts_verified'] is False
             and r['apk_sha256'] == APK and r['source_manifest_sha256'] == SOURCE
             and r['target_package'] == PACKAGE and r['target_user'] == 10
             and all(type(r[k]) is int and r[k] == 0 for k in
                     ('main_screen_inputs', 'cover_screen_inputs', 'business_app_inputs_from_runner'))
             and r['automatic_retry'] is False, 'current119 original raw Ctrip collection')
        self.task = r['task_id']
        need(type(self.task) is str and ID.fullmatch(self.task), 'actual task ID')
        for a, b in [('business_task_id', 'task_id'), ('apk_sha256', 'apk_sha256'),
                     ('source_manifest_sha256', 'source_manifest_sha256'), ('owner_sha256', 'original_owner_sha256'),
                     ('target_package', 'target_package'), ('target_user', 'target_user'),
                     ('generation', 'outer_generation'), ('display_id', 'outer_display_id')]:
            same(state[a], r[b], 'one original ordinary Start: ' + a)
        need(state['owner_sha256'] == sha(state['owner'].encode()) and state['display_id'] > 1
             and state['automatic_start_validated'] is True and state['business_start_observed'] is True,
             'unchanged owner and observed ordinary Start')
        self.raw, self.remote = {}, {}
        total = 0
        for row in r['files']:
            rel = row['relative_path']
            need(type(rel) is str and re.fullmatch(
                r'(?:task/[A-Za-z0-9_.-]+|runs/[0-9a-f]{32}/(?:[A-Za-z0-9_.-]+|(?:vlm|requests)/[0-9a-f]{32}/[A-Za-z0-9_.-]+))', rel)
                 and all(x not in ('.', '..') for x in Path(rel).parts), 'closed original task/runtime path')
            remote = 'files/control-tasks/' + self.task + rel[4:] if rel.startswith('task/') else 'files/' + rel
            need(row['path'] == str(root / rel) and row['remote_path'] == remote
                 and rel not in self.raw and remote not in self.remote, 'unique exact archive membership')
            raw = original(root / rel)
            need(type(row['bytes']) is int and len(raw) == row['bytes'] and sha(raw) == row['sha256'], 'whole original ' + rel)
            self.raw[rel], self.remote[remote] = raw, raw
            total += len(raw)
        seen = set()
        for base in (root / 'task', root / 'runs'):
            if base.exists():
                for p in base.rglob('*'):
                    need(not p.is_symlink(), 'archive directory symlink')
                    if p.is_file():
                        seen.add(p.relative_to(root).as_posix())
                    else:
                        need(p.is_dir(), 'special archive entry')
        need(seen == set(self.raw) and total == r['total_bytes'], 'complete original file membership/bytes')
        for directory, names in r['memberships'].items():
            actual = sorted({p[len(directory) + 1:].split('/')[0] for p in self.remote if p.startswith(directory + '/')})
            same(actual, names, 'complete recorded directory membership')
        need(0 < len(self.raw) <= 8192 and total <= 512 * 1024 * 1024, 'original bounded collection')

    def obj(self, relative):
        need(relative in self.raw, 'missing original ' + relative)
        value = decode(self.raw[relative])
        need(type(value) is dict, 'original object ' + relative)
        return value

    def file_reference(self, reference):
        need(type(reference) is dict and set(reference) == {'path', 'bytes', 'sha256'}, 'closed original runtime reference')
        path = reference['path']
        prefixes = ('/data/user/0/org.trillionnium.hepta.local/files/', '/data/data/org.trillionnium.hepta.local/files/')
        matches = [p for p in prefixes if type(path) is str and path.startswith(p)]
        need(len(matches) == 1, 'original own App private runtime path')
        rel = path[len(matches[0]):]
        need(rel in self.raw and type(reference['bytes']) is int
             and len(self.raw[rel]) == reference['bytes'] and sha(self.raw[rel]) == reference['sha256'],
             'complete runtime original reference')
        return self.raw[rel]

    def recheck(self):
        again = Archive(self.root, self.report_sha, self.state_path, self.state_sha)
        need(self.raw == again.raw, 'original collection changed during consumption')


def proof(path, digest, schema, task):
    p = decode(pin(path, digest))
    need(p['schema'] == schema and p['task_id'] == task and p['production_sdk_sha256'] == SDK
         and p['phone_operations'] == 0 and type(p['phone_operations']) is int
         and p['business_qualified'] is False, 'same original task, actual119 SDK and no phone proof')
    return p


def original_text_model(a, out):
    """Reuse the exact unchanged original096 closure, without its Notes branch."""
    source = pin(TEXT_DRIVER, TEXT_DRIVER_SHA)
    driver = types.ModuleType('_ctrip_original_text_driver')
    driver.__file__ = str(TEXT_DRIVER)
    exec(compile(source, str(TEXT_DRIVER), 'exec'), driver.__dict__)
    original_source = pin(driver.ORIGINAL, driver.ORIGINAL_SHA)
    module = types.ModuleType('_ctrip_original096_model_closure')
    module.__file__ = str(driver.ORIGINAL)
    exec(compile(original_source, str(driver.ORIGINAL), 'exec'), module.__dict__)
    acceptance, suite, workflows = module.modules(driver.AUTHOR / 'validators')
    reader = module.ClosedOriginalReader(a.remote)
    runtime = workflows.task_runtime(reader, a.task, a.state)
    out.mkdir(mode=0o700)
    report = acceptance.collect_evidence(reader, out, a.task, a.state['owner'], set(), True, 10481,
        expected_compute=runtime['compute'], expected_context=runtime['context_tokens'], expected_model_profile=runtime['profile'])
    need(not report['errors'] and not report['omitted_screenshots'] and report['task_model_sessions_valid'] is True
         and acceptance.collection_verified(report), 'complete unchanged local text model/session contract')
    exact = workflows.complete_model_inputs(out, report)
    bindings = []
    for rel in sorted(a.raw):
        match = ACTION.fullmatch(rel)
        if match:
            value = a.obj(rel)
            before = a.obj(rel.replace('-action.json', '-before.json'))
            bound = suite.model_action_binding(out, out / rel, value, before, a.state['owner_sha256'])
            need(bound['verified'] is True, 'unchanged exact text model/action contract: ' + rel)
            bindings.append(bound)
    return dict(kind='text', contract_qualified=True, runtime=runtime, bindings=bindings,
                complete_model_inputs=exact, collection=report, unchanged_driver=ref(TEXT_DRIVER),
                unchanged_original=ref(driver.ORIGINAL),
                unchanged_modules=[ref(driver.AUTHOR / 'validators' / n) for n in module.MODULES])


def original_vlm(a, report):
    final = a.obj('task/result.json')
    generation = final['model_session']['worker_generation']
    need(report['task_generation'] == generation and report['all_native_contracts_and_cleanup_verified'] is True
         and report['action_authority_created'] is False, 'actual SDK serial VLM cleanup verified')
    aggregate = a.obj('runs/' + generation + '/vlm-task-terminal.json')
    need(sha(a.raw['runs/' + generation + '/vlm-task-terminal.json']) == final['model_session']['app_receipt_sha256'],
         'controller terminal binds exact original VLM aggregate')
    verified = {r['request_id']: r for r in report['requests']}
    need(len(verified) == len(report['requests']) == len(aggregate['requests']), 'complete VLM proof membership')
    requests = {}
    for row in aggregate['requests']:
        rid = row['request_id']
        need(rid not in requests and rid in verified, 'distinct exact VLM request')
        app = decode(a.file_reference(row['app_receipt']))
        raw = a.file_reference(app['native_sidecars']['raw.txt'])
        v = verified[rid]
        need(v['native_contract_verified'] is True and v['cleanup_replayed_with_actual_sdk'] is True
             and sha(raw) == v['raw_sha256'] and row['generation'] == v['worker_generation']
             and row['observation_id'] == v['observation_id'] and row['background_generation'] == v['background_generation'],
             'original VLM request and verified complete raw output')
        requests[rid] = dict(raw=raw, row=row, app=app, verified=v)
    model_ids = set()
    for rel in a.raw:
        if MODEL.fullmatch(rel):
            m = a.obj(rel)
            rid = m['run_id']
            need(rid not in model_ids and rid in requests, 'one actual serial request per recorded model attempt')
            model_ids.add(rid)
            req = requests[rid]
            need(m['raw_text'].encode() == req['raw'] and m['observation_id'] == req['verified']['observation_id']
                 and m['original_instruction_sha256'] == a.state['owner_sha256'], 'model raw/owner/frame exact VLM join')
            match = MODEL.fullmatch(rel)
            step, attempt = int(match[1]), int(match[2])
            if m.get('schema') == 'hepta.native-calendar-select-date.v3':
                registration = a.obj('task/native-calendar-model-registration.json')
                accepted = registration['accepted_request']
                need(attempt == 0 and accepted['schema'] == 'hepta.vlm.accepted-request.v1'
                     and accepted['request_id'] == rid and accepted['raw_sha256'] == sha(req['raw'])
                     and accepted['app_receipt_sha256'] == req['row']['app_receipt']['sha256']
                     and accepted['delivery_receipt_sha256'] == req['row']['delivery_receipt']['sha256']
                     and accepted['native_contract_valid'] is True and accepted['generation_cleanup_known'] is True
                     and accepted['native_exit_code'] == 0 and type(accepted['native_exit_code']) is int
                     and accepted['actual_private_adapter_request'] is True and accepted['grants_android_dispatch'] is False
                     and accepted['date_or_business_verified'] is False and accepted['visual_observation_only'] is False,
                     'actual typed calendar callback is the complete admitted native VLM request')
                for key in ('task_id', 'task_generation', 'generation', 'request_id', 'scope_token', 'owner_sha256',
                            'observation_id', 'background_generation'):
                    same(accepted[key], req['row'][key], 'same accepted original VLM identity ' + key)
                inputs = req['app']['original_inputs']
                need(accepted['grammar_sha256'] == inputs['decision.gbnf']['sha256']
                     == registration['original_offer']['grammar_sha256']
                     and accepted['screen_sha256'] == inputs['screen.png']['sha256']
                     == registration['original_offer']['source']['model_input_projection']['model_png_sha256'],
                     'actual typed VLM saw exact original grammar and lossless model crop')
                prompt = a.obj('task/step-%02d-calendar-prompt.json' % step)
                same(decode(a.file_reference(inputs['prompt.txt'])), prompt['prompt'], 'exact original typed calendar prompt payload')
                need(prompt['explicit_existing_tools_configuration'] is True and prompt['implicit_model_switch'] is False
                     and prompt['grammar_sha256'] == accepted['grammar_sha256'], 'explicit existing local calendar model tools mode')
            else:
                budget = a.obj('task/step-%02d-budget-%d.json' % (step, attempt))
                inputs = req['app']['original_inputs']
                need(budget['grammar_sha256'] == inputs['decision.gbnf']['sha256'], 'original same-step actual native grammar')
                prompt = a.file_reference(inputs['prompt.txt'])
                suffix = ('\nOWNER\n' + a.state['owner']).encode()
                need(prompt.startswith(b'UNTRUSTED_DATA\n') and prompt.endswith(suffix), 'complete immutable original owner in actual VLM prompt')
                payload = decode(prompt[len(b'UNTRUSTED_DATA\n'):-len(suffix)])
                need(payload['action_schema'] == budget['grammar_schema'], 'original action protocol supplied to actual VLM')
    need(model_ids == set(requests), 'all original model requests joined, including format-repair attempts')
    return requests


def form_date(form, year):
    match = re.fullmatch(r'([0-9]{1,2})月([0-9]{1,2})日(?:今天|明天|后天|周[一二三四五六日天])', form['departure_date']['raw'])
    need(match is not None and form['year_observed_in_form'] is False, 'observed native month/day, no invented form year')
    return dt.date(integer(year, 'observed calendar year', 1), int(match[1]), int(match[2]))


def selected_date(strip, proved):
    need(type(strip) is list and 3 <= len(strip) <= 8, 'complete original result date strip')
    full = [i for i, row in enumerate(strip) if row['full_month_day_format'] is True]
    need(len(full) == 1, 'one full month/day date strip item')
    index = full[0]
    raw = strip[index]['date']['raw']
    match = re.fullmatch(r'([0-9]{2})-([0-9]{2})', raw)
    need(match is not None, 'exact full native month/day')
    candidates = []
    for year in range(proved.year - 1, proved.year + 2):
        try:
            candidate = dt.date(year, int(match[1]), int(match[2]))
            if abs((candidate - proved).days) <= 14:
                candidates.append(candidate)
        except ValueError:
            pass
    need(len(candidates) == 1, 'result year derives only from the proved actual query date')
    current = candidates[0]
    for i, row in enumerate(strip):
        expected = current + dt.timedelta(days=i - index)
        text = row['date']['raw']
        need(row['android_selected_claimed'] is False and row['relative_role_name_used_as_selected'] is False,
             'no date selected from relative role name')
        if row['full_month_day_format'] is True:
            need(text == expected.strftime('%m-%d'), 'complete consecutive native strip')
        else:
            need(re.fullmatch(r'[1-9]|[12][0-9]|3[01]', text) is not None and int(text) == expected.day, 'consecutive observed day')
    return current


def retained_frame(a, frame):
    """Only the two actual119 producer filenames, with exact typed-publication binding."""
    observation = frame['observation_id']
    ordinary = 'task/native-app-frame-' + observation + '.json'
    selected = None
    if 'task/native-calendar-selection-evidence.json' in a.raw:
        selection = a.obj('task/native-calendar-selection-evidence.json')
        need(selection['schema'] == 'hepta.native-calendar-selection-evidence.v1'
             and selection['task_id'] == a.task and selection['single_effect_causal_chain'] is True
             and selection['date_selection_verified'] is True and selection['query_executed'] is False
             and selection['business_verified'] is False, 'original typed selection protocol')
        publication = selection['actual_form_publication']
        need(publication['schema'] == 'hepta.native-calendar-form-publication.v1'
             and publication['record'] == 'native-calendar-selection-frame.json'
             and publication['private_actual_service_producer'] is True and publication['date_selection_verified'] is False,
             'one exact actual typed FORM source')
        if publication['frame']['observation_id'] == observation:
            selected = publication
    if ordinary in a.raw:
        need(selected is None, 'conflicting ordinary and typed original source')
        return ordinary, a.raw[ordinary]
    need(selected is not None, 'missing original frame; no alias reconstruction')
    same(selected['frame'], frame, 'whole original typed FORM frame')
    name = 'task/native-calendar-selection-frame.json'
    need(name in a.raw and sha(a.raw[name]) == selected['source_record_sha256'] == frame['phone_observation_record_sha256']
         and a.obj(name)['observation_id'] == observation, 'complete original typed FORM bytes/hash')
    return name, a.raw[name]


class History:
    def __init__(self, archive, pages_proof, facts):
        self.a, self.facts = archive, facts
        self.binding = b = archive.obj('task/native-app-binding.json')
        self.final = final = archive.obj('task/result.json')
        owner = archive.obj('task/owner.json')
        need(b['schema'] == 'hepta.native-app-session.v1' and b['task_id'] == final['task_id'] == archive.task
             and b['owner_sha256'] == owner['instruction_utf8_sha256'] == archive.state['owner_sha256']
             and owner['instruction'] == archive.state['owner'] and owner['external_model'] is False,
             'one immutable original task owner')
        self.goal = b['goal']
        same(facts['goal'], self.goal, 'actual SDK immutable goal')
        need(self.goal['kind'] == 'native_flight_results' and self.goal['package_name'] == PACKAGE
             and self.goal['from_city'] == '北京' and self.goal['to_city'] == '上海', 'actual supported query scope')
        self.target = date(self.goal['departure_date'])
        need(pages_proof['all_provider_pages_replayed'] is True and pages_proof['action_authority_created'] is False
             and facts['actual_sdk_action_parsing'] is True and facts['actual_sdk_profile_cleanup_fields_verified'] is True
             and facts['live_authority_created'] is False, 'same actual SDK pure facts and provider replay')
        names = sorted(r for r in archive.raw if PAGE.fullmatch(r))
        need(0 < len(names) <= 96 and len(names) == len(pages_proof['pages']), 'complete original bounded page history')
        self.pages, prior = {}, -1
        for index, (name, replay) in enumerate(zip(names, pages_proof['pages']), 1):
            need(name == 'task/native-app-page-%04d.json' % index, 'contiguous original observed-page ordinals')
            p = archive.obj(name)
            self.base(p)
            frame = p['frame']
            observation = frame['observation_id']
            need(observation not in self.pages and ID.fullmatch(observation), 'unique observed native page')
            raw_name, raw = retained_frame(archive, frame)
            need(replay['page_file'] == Path(name).name and replay['observation_id'] == observation
                 and replay['provider_replay_verified'] is True and replay['provider_phase'] == p['provider']['phase']
                 and replay['original_record_sha256'] == sha(raw) == frame['phone_observation_record_sha256'],
                 'original provider page and actual SDK replay')
            self.frame(frame)
            at = integer(frame['captured_elapsed_ms'], 'original observation clock')
            need(at >= prior, 'nondecreasing original observation clocks')
            prior = at
            same(frame, p['provider']['frame'], 'provider exact frame')
            same(frame, p['domain']['source_frame'], 'current domain exact frame')
            self.pages[observation] = p
        self.attempts, self.actions, self.models = {}, {}, {}
        fact_rows = {x['step']: x for x in facts['actions']}
        need(len(fact_rows) == len(facts['actions']), 'one parsed action per actual step')
        for name in sorted(archive.raw):
            m = MODEL.fullmatch(name)
            if m:
                model = archive.obj(name)
                need(ID.fullmatch(model['run_id']) and model['run_id'] not in self.models
                     and model['original_instruction_sha256'] == b['owner_sha256'], 'distinct original model request')
                self.models[model['run_id']] = (int(m[1]), int(m[2]), model)
            m = ACTION.fullmatch(name)
            if m:
                step = int(m[1])
                need(1 <= step <= 20 and step in fact_rows, 'actual bounded SDK-parsed step')
                action = archive.obj(name)
                need(action['model_issued'] is True and action['task_authorization_sha256'] == b['authorization_sha256'],
                     'actual model-issued same-owner action')
                self.actions[step] = (name, action)
        need(set(self.actions) == set(fact_rows), 'complete actual SDK action parser coverage')
        for step, (name, action) in self.actions.items():
            run = action['model_run_id']
            need(run in self.models and self.models[run][0] == step, 'same-step original model action')
            _, attempt, model = self.models[run]
            fact = fact_rows[step]
            need(fact['model_run_id'] == run and fact['attempt'] == attempt
                 and fact['raw_sha256'] == sha(model['raw_text'].encode()), 'SDK facts bind same selected raw model bytes')
            before = archive.obj(name.replace('-action.json', '-before.json'))
            need(before['observation_id'] == model['observation_id'] == action['action']['observation_id'], 'model/action original observation')
            if not fact['typed_calendar']:
                same(fact['parsed_action'], action['action'], 'actual production parser output')
        for name in sorted(archive.raw):
            match = re.fullmatch(r'task/native-app-attempt-([0-9]{2})[.]json', name)
            if not match:
                continue
            ordinal = int(match[1])
            start = archive.obj(name)
            end_name = 'task/native-app-outcome-%02d.json' % ordinal
            end = archive.obj(end_name)
            self.base(start); self.base(end)
            before, after = start['attempt'], end['attempt']
            need(ordinal == before['ordinal'] == after['ordinal'] and ordinal not in self.attempts
                 and start['dispatch_occurred'] is False and before['actual_action_receipt'] is None
                 and before['dispatch_finished_elapsed_ms'] is None, 'durable pre-effect attempt and unique ordinal')
            for key in set(before) | set(after):
                if key not in ('actual_action_receipt', 'dispatch_finished_elapsed_ms', 'native_action_guard'):
                    same(before.get(key), after.get(key), 'unchanged native attempt: ' + key)
            step = after['step']
            name, action = self.actions[step]
            model_action = action['action']
            need(after['model_run_id'] == action['model_run_id'] and after['action'] == model_action['action']
                 and after['node_id'] == model_action.get('node_id') and after['node_label'] == model_action.get('node_label')
                 and after['literal_type_text'] == model_action.get('text') and after['done_status'] == model_action.get('status'),
                 'original native attempt fields are the actual model action')
            receipt = after['actual_action_receipt']
            need(receipt['model_issued'] is True and receipt['step_action_record_sha256'] == sha(archive.raw[name]),
                 'outcome points to exact durable step-action bytes')
            for key in ('accepted', 'dispatched', 'stale'):
                same(receipt[key], action[key], 'actual outcome ' + key)
                need(type(receipt[key]) is bool, 'strict outcome boolean')
            need(integer(after['dispatch_finished_elapsed_ms'], 'actual finished') >= integer(after['dispatch_started_elapsed_ms'], 'actual started'),
                 'actual action clock order')
            p = self.page(after['before'])
            need(model_action['package'] == PACKAGE and model_action['observation_id'] == p['frame']['observation_id'],
                 'same current Ctrip action frame')
            kind = model_action['action']
            need(kind in ('click', 'back', 'wait', 'done'), 'supported native read-only query action ceiling')
            if kind == 'click':
                need(model_action['node_id'] in p['domain']['click_ids']
                     and p['domain']['read_only_query_targets'][model_action['node_id']] == after['purpose'],
                     'observed current native query target')
            elif kind == 'back':
                need(p['domain']['back_allowed'] is True and p['domain']['read_only_query_targets']['back'] == after['purpose'],
                     'observed current native Back purpose')
            elif kind == 'done' and model_action['status'] == 'success':
                need(p['domain']['result_ready'] is True, 'model success was admitted only for actual result-ready page')
            self.attempts[ordinal] = after
        outcomes = {int(re.fullmatch(r'task/native-app-outcome-([0-9]{2})[.]json', n)[1]) for n in archive.raw
                    if re.fullmatch(r'task/native-app-outcome-([0-9]{2})[.]json', n)}
        need(outcomes == set(self.attempts), 'complete original attempt/outcome pairs')

    def base(self, record):
        for key in BASE_FIELDS:
            same(record[key], self.binding[key], 'same native task binding: ' + key)

    def frame(self, frame):
        b = self.binding
        need(frame['task_id'] == b['task_id'] and frame['owner_sha256'] == b['owner_sha256']
             and frame['execution_target_sha256'] == b['execution_target_sha256']
             and frame['task_authorization_sha256'] == b['authorization_sha256']
             and frame['actual_selection_sha256'] == b['selection_projection_sha256']
             and frame['background_generation'] == b['background_generation'] and frame['display_id'] == b['display_id']
             and type(frame['display_id']) is int and frame['display_id'] > 1 and frame['package'] == PACKAGE
             and frame['actual_collection_complete'] is True and frame['nodes_truncated'] is False
             and frame['window_metadata_observed'] is True and frame['window_type'] == 1,
             'complete original same-task virtual native frame')
        window = frame['actual_profile_window']
        need(window['user_id'] == 10 and window['display_id'] == frame['display_id']
             and window['generation'] == frame['background_generation']
             and window['observed_elapsed_ms'] <= frame['captured_elapsed_ms'] < window['expires_elapsed_ms'],
             'original managed-window/capture clock binding')

    def page(self, frame):
        observation = frame['observation_id']
        need(observation in self.pages, 'original observed page exists')
        same(frame, self.pages[observation]['frame'], 'complete original page frame equality')
        return self.pages[observation]

    def transition(self, row, purpose=None):
        attempt = row['attempt']
        need(attempt['ordinal'] in self.attempts, 'transition from original actual attempt')
        same(attempt, self.attempts[attempt['ordinal']], 'complete original outcome used by transition')
        if purpose is not None:
            need(attempt['purpose'] == purpose, 'typed transition purpose')
        r = attempt['actual_action_receipt']
        need(r['accepted'] is True and r['dispatched'] is True and r['stale'] is False, 'accepted effect for a business transition')
        before, after = self.page(attempt['before']), self.page(row['after'])
        finished = attempt['dispatch_finished_elapsed_ms']
        need(finished <= row['after']['captured_elapsed_ms'] <= finished + 45000, 'unchanged native transition observation budget')
        for key in PROFILE_OWNER:
            same(before['frame']['actual_profile_window'][key], after['frame']['actual_profile_window'][key], 'same original profile owner ' + key)
        return before, after

    def inspection(self, proof):
        before, after = self.transition(proof, 'inspect_departure_year')
        need(before['provider']['phase'] == FORM and after['provider']['phase'] == CALENDAR
             and proof['year_source'] == 'actual_native_calendar_month_title_after_model_date_control'
             and proof['owner_year_used_as_observed_value'] is False, 'actual native calendar is the independent year source')
        same(proof['form_before'], before['provider']['form'], 'original inspected form')
        header, provider = proof['calendar_month_header'], after['provider']
        need(header in provider['calendar_months'], 'observed native month title')
        current = form_date(proof['form_before'], header['year'])
        candidates = [h for h in provider['calendar_months'] if h['month'] == current.month]
        need(len(candidates) == 1 and candidates[0] == header and header['month'] == current.month, 'one actual same-month year title')
        headers = provider['calendar_months']
        need(len(headers) <= 3 or len(headers) == 4 and provider.get('calendar_header_resolution') ==
             'one_same_month_sticky_and_content_pair_with_consecutive_visible_months'
             or provider.get('calendar_header_resolution') == 'one_sibling_title_and_consecutive_viewport_content_months',
             'production bounded native calendar title set')
        if 'calendar_year_source_node_ids' in provider:
            need(header['node_id'] in provider['calendar_year_source_node_ids'], 'admitted actual year source node')
        return current

    def year(self, proof, transitions):
        need(proof in transitions, 'original year proof persisted in transition chain')
        if proof.get('schema') == 'hepta.native-calendar-selection-evidence.v1':
            return self.typed_year(proof, transitions)
        prior = self.inspection(proof['inspection'])
        need(proof['inspection'] in transitions, 'calendar inspection original transition retained')
        before, after = self.transition(proof, 'return_from_calendar')
        need(before['provider']['phase'] == CALENDAR and after['provider']['phase'] == FORM
             and date(proof['proved_departure_date']) == prior, 'one actual native calendar-to-form round trip')
        same(proof['form_after'], after['provider']['form'], 'actual returned form')
        need(form_date(proof['form_after'], prior.year) == prior, 'returned form preserves proved month/day')
        return prior, None

    def typed_year(self, selection, transitions):
        a = self.a
        originals = {name: a.obj('task/native-calendar-' + name + '.json') for name in
                     ('date-offer', 'model-registration', 'fresh-read-attempt', 'permit-attempt', 'input-attempt', 'selection-evidence')}
        offer, registration, fresh, permit, inp = [originals[k] for k in
                                                 ('date-offer', 'model-registration', 'fresh-read-attempt', 'permit-attempt', 'input-attempt')]
        same(selection, originals['selection-evidence'], 'exact durable typed calendar selection')
        for row in originals.values():
            need(row['task_id'] == a.task, 'same typed calendar task')
        need(self.inspection(selection['original_calendar_inspection']) == date(offer['prior_observed_form_date'])
             and selection['original_calendar_inspection'] in transitions, 'typed date uses original observed calendar year')
        same(offer['calendar_inspection'], selection['original_calendar_inspection'], 'unchanged original inspection')
        same(registration['original_offer'], offer, 'one original typed offer')
        request = fresh['model_request']
        same(request['registration_attempt'], registration, 'registered actual reply')
        same(permit['original_model_request'], request, 'same fresh-read request')
        intent = registration['intent']
        intent_fields = {'schema', 'action', 'observation_id', 'package', 'goal_sha256', 'date', 'screen_sha256',
                         'cell', 'reason', 'model_cell', 'coordinate_space', 'model_projection_sha256',
                         'observed_week_row_and_column_verified', 'cell_is_model_grounding_claim', 'grants_dispatch_authority'}
        if 'model_visible_days' in intent:
            intent_fields.update(('model_action', 'model_visible_days', 'model_target_candidate_index',
                                  'target_date_from_private_goal', 'visible_day_semantics_independently_verified'))
        need(set(intent) == intent_fields and intent['schema'] == 'hepta.native-calendar-select-date.v3'
             and intent['action'] == 'calendar.select_date' and intent['coordinate_space'] == 'model_image_pixels'
             and intent['cell_is_model_grounding_claim'] is True and intent['grants_dispatch_authority'] is False,
             'closed exact typed intent schema; no new authority fields')
        for row in (request, inp, permit['protocol_consumption']):
            same(row['intent'], intent, 'one immutable typed date intent')
        need(inp['permit_sha256'] == sha(a.raw['task/native-calendar-permit-attempt.json']), 'durable permit original SHA')
        run = request['model_run_id']
        need(run in self.models and inp['model_run_id'] == run and permit['protocol_consumption']['model_run_id'] == run,
             'one actual typed model request')
        step, attempt, model = self.models[run]
        name, action = self.actions[step]
        same(action['action'], intent, 'actual typed action equals registered intent')
        need(attempt == 0 and model['schema'] == 'hepta.native-calendar-select-date.v3'
             and action['schema'] == 'hepta.native-calendar-action-result.v1', 'separate exact calendar protocol')
        actual = selection['actual_calendar_action']
        for key, value in actual.items():
            same(action[key] if key != 'action' else 'calendar.select_date', value, 'exact actual calendar action result ' + key)
        need(actual['model_run_id'] == run and actual['accepted'] is True and actual['input_may_have_been_attempted'] is True
             and actual['platform_pair_confirmed'] is True and actual['stale'] is False
             and actual['automatic_replay'] is False and actual['date_selection_verified'] is False
             and actual['business_verified'] is False, 'actual one-use pair remains distinct from date evidence')
        execution = actual['action_execution']
        for key in ('effect_entered', 'effect_returned', 'api_accepted', 'worker_drained', 'callback_published', 'callback_authority_current'):
            need(execution[key] is True, 'actual drained calendar action ' + key)
        need(execution['retired'] is False, 'actual callback was not retired')
        deadline = integer(registration['original_action_deadline_elapsed_ms'], 'original date deadline')
        received = integer(registration['model_received_elapsed_ms'], 'actual model callback arrival')
        need(received < deadline <= received + 8000 and deadline <= registration['original_task_deadline_elapsed_ms'],
             'same callback-based eight-second date budget')
        for row in (request, fresh, permit['fresh_read'], permit['protocol_consumption'], inp, actual):
            need(row['original_action_deadline_elapsed_ms'] == deadline, 'no renewed calendar action deadline')
        clock = [received, registration['registration_requested_elapsed_ms'], request['registered_elapsed_ms'],
                 fresh['started_elapsed_ms'], permit['protocol_consumption']['protocol_consumed_elapsed_ms'],
                 inp['claim_requested_elapsed_ms'], actual['confirmed_elapsed_ms'], actual['callback_elapsed_ms']]
        need(all(type(v) is int for v in clock) and clock == sorted(clock) and clock[-1] < deadline,
             'original callback/fresh/claim/input clocks are ordered and bounded')
        platform = decode(actual['platform_receipt_json'].encode())
        wire = decode(actual['platform_request_json'].encode())
        p = platform['calendar_date_input']
        need(platform['dispatched'] is True and p['schema'] == 'hepta.calendar-date-input-attempt.v1'
             and wire['op'] == 'calendar_date' and p['request_id'] == wire['request_id']
             and p['owner_task_id'] == a.task and p['permit_sha256'] == inp['permit_sha256']
             and p['attempt_record_sha256'] == sha(a.raw['task/native-calendar-input-attempt.json'])
             and p['phase'] == 'input_pair_accepted_date_unverified', 'actual broker input pair original references')
        for key in ('effect_route_integrated', 'attempt_consumed', 'down_attempted', 'down_returned_true',
                    'up_attempted', 'up_returned_true', 'input_pair_accepted'):
            need(p[key] is True, 'complete calendar pair ' + key)
        for key in ('cancel_attempted', 'second_down_attempted', 'date_independently_verified', 'business_completion_verified',
                    'dispatcher_device_id_isolation_claimed'):
            need(p[key] is False, 'no replay/inferred date ' + key)
        for key in ('owner_task_id', 'goal_sha256', 'date', 'observation_id', 'screen_sha256', 'permit_sha256', 'attempt_record_sha256'):
            same(p[key], wire[key], 'same acknowledged original calendar wire ' + key)
        same(p['rectangle'], [intent['cell'][k] for k in ('left', 'top', 'right', 'bottom')], 'acknowledged one original date rectangle')
        source = offer['source']
        same(source, permit['protocol_consumption']['source'], 'unchanged original calendar pixels')
        need(source['goal_sha256'] == self.goal['contract_sha256'] and source['date'] == intent['date'] == self.target.isoformat()
             and source['screen_sha256'] == intent['screen_sha256'] and source['model_cell_semantics_verified'] is False,
             'exact requested date and independently retained original pixels')
        source_page = self.page(source['source_frame'])
        month = date(source['observed_calendar_month'])
        need(source_page['provider']['phase'] == CALENDAR and month.day == 1
             and (month.year, month.month) == (self.target.year, self.target.month)
             and any(h['year'] == month.year and h['month'] == month.month for h in source_page['provider']['calendar_months'])
             and selection['year_observed_in_calendar'] == month.year, 'observed native title supplies typed selection year')
        raw_fields = decode(model['raw_text'].encode())
        need(type(raw_fields.get('reason')) is str and 1 <= len(raw_fields['reason']) <= 96,
             'bounded actual typed model reason')
        need(raw_fields['action'] == 'calendar.read_days' and 'model_input_projection' in source,
             'actual119 controller requires the projected visible-day protocol')
        if raw_fields['action'] == 'calendar.read_days':
            need(set(raw_fields) == {'reason', 'action', 'observation_id', 'package', 'goal_sha256', 'screen_sha256', 'visible_days'}
                 and raw_fields['visible_days'] == intent['model_visible_days']
                 and intent['model_action'] == 'calendar.read_days' and intent['target_date_from_private_goal'] is True
                 and intent['visible_day_semantics_independently_verified'] is False, 'actual visible-day transcription, never a forced date echo')
            rows = raw_fields['visible_days'].split(';')
            need(0 < len(raw_fields['visible_days']) <= 125 and 1 <= len(rows) <= 6
                 and all(len(row.split(',')) == 7 for row in rows), 'complete bounded visible week slots')
            values = [v for row in rows for v in row.split(',')]
            need(all(re.fullmatch(r'0|[1-9]|[12][0-9]|3[01]', v) for v in values), 'canonical transcribed day numbers')
            days = [int(v) for v in values]
            positive = [v for v in days if v]
            need(positive and positive == sorted(set(positive)) and max(positive) <= calendar.monthrange(month.year, month.month)[1]
                 and days.count(self.target.day) == 1 and days.index(self.target.day) == intent['model_target_candidate_index'],
                 'original target selected once from complete ordered transcription')
            projection = source['model_input_projection']
            projection_fields = dict(projection)
            projection_sha = projection_fields.pop('projection_sha256')
            need(fingerprint(projection_fields) == projection_sha, 'whole original pixel-projection evidence fingerprint')
            for empty in projection['uniform_empty_cells']:
                need(days[empty['slot_index']] == 0, 'uniform whole cells cannot invent day numbers')
            for edge, offset in [('left','screen_x_equals_model_x_plus'), ('right','screen_x_equals_model_x_plus'),
                                 ('top','screen_y_equals_model_y_plus'), ('bottom','screen_y_equals_model_y_plus')]:
                need(intent['cell'][edge] == intent['model_cell'][edge] + projection[offset], 'lossless exact screen translation')
            need(intent['model_projection_sha256'] == projection['projection_sha256']
                 and projection['scale_numerator'] == projection['scale_denominator'] == 1 and projection['rotation_applied'] is False,
                 'actual unchanged calendar projection')
        else:
            need(raw_fields['action'] == 'calendar.select_date'
                 and set(raw_fields) == {'reason', 'action', 'observation_id', 'package', 'goal_sha256', 'date',
                                         'screen_sha256', 'left', 'top', 'right', 'bottom'}
                 and raw_fields['date'] == intent['date'], 'recognized closed exact typed calendar action')
            for edge in ('left', 'top', 'right', 'bottom'):
                same(raw_fields[edge], intent['model_cell'][edge], 'exact model coordinate proposal')
        for key in ('observation_id', 'package', 'goal_sha256', 'screen_sha256'):
            same(raw_fields[key], intent[key], 'typed model exact source ' + key)
        pixel = permit['protocol_consumption']['protected_pixel_comparison']
        need(pixel['all_protected_pixels_identical'] is True and pixel['pixel_tolerance'] == 0
             and pixel['source_protected_argb_sha256'] == pixel['fresh_protected_argb_sha256']
             and pixel['grants_dispatch_authority'] is False, 'actual original protected-pixel equality receipt')
        fresh_envelope = permit['protocol_consumption']['fresh_capture']
        same(fresh_envelope['source_frame'], inp['fresh_observation'], 'same actual newly captured calendar input frame')
        self.frame(inp['fresh_observation'])
        publication_before = permit['actual_publication']
        fresh_id = inp['fresh_observation']['observation_id']
        fresh_name = 'native-calendar-fresh-frame-' + fresh_id + '.json'
        fresh_path = publication_before['observation_record_path']
        need(fresh_path in ['/data/user/0/org.trillionnium.hepta.local/files/control-tasks/' + a.task + '/' + fresh_name,
                            '/data/data/org.trillionnium.hepta.local/files/control-tasks/' + a.task + '/' + fresh_name],
             'one original own-task fresh calendar record')
        fresh_raw = a.raw['task/' + fresh_name]
        need(len(fresh_raw) == publication_before['observation_record_bytes']
             and sha(fresh_raw) == publication_before['observation_record_sha256'] == inp['fresh_observation']['phone_observation_record_sha256']
             and a.obj('task/' + fresh_name)['observation_id'] == fresh_id
             and inp['fresh_observation']['captured_elapsed_ms'] >= received
             and 0 <= inp['claim_requested_elapsed_ms'] - inp['fresh_observation']['captured_elapsed_ms'] <= 2000,
             'actual fresh calendar bytes and original two-second input budget')
        old_frame, fresh_frame = source['source_frame'], inp['fresh_observation']
        need(fresh_frame['observation_id'] != old_frame['observation_id']
             and fresh_frame['phone_observation_record_sha256'] != old_frame['phone_observation_record_sha256']
             and fresh_frame['captured_elapsed_ms'] > old_frame['captured_elapsed_ms'], 'fresh calendar is not relabelled old evidence')
        for key in ('app_tree_sha256', 'observation_state_sha256', 'window_id', 'rotation'):
            same(old_frame[key], fresh_frame[key], 'unchanged whole fresh calendar state ' + key)
        for key in PROFILE_OWNER:
            same(old_frame['actual_profile_window'][key], fresh_frame['actual_profile_window'][key], 'same fresh calendar owner ' + key)
        need(pixel['source_screen_sha256'] == source['screen_sha256']
             and pixel['fresh_screen_sha256'] == fresh_envelope['screen_sha256']
             and publication_before['png_sha256'] == fresh_envelope['screen_sha256'], 'same original protected-image pair')
        publication = selection['actual_form_publication']
        need(publication['record'] == 'native-calendar-selection-frame.json'
             and publication['source_record_sha256'] == sha(a.raw['task/' + publication['record']]), 'original post-effect FORM publication')
        frame = publication['frame']
        after = self.page(frame)
        same(frame, selection['fresh_form_assessment']['form_frame'], 'same new assessed FORM')
        same(a.obj('task/' + publication['record']), a.obj(name.replace('-action.json', '-after.json')), 'same original after-observation bytes')
        need(after['provider']['phase'] == FORM and frame['captured_elapsed_ms'] > actual['confirmed_elapsed_ms']
             and frame['captured_elapsed_ms'] <= selection['selection_verified_elapsed_ms'] < deadline
             and selection['selection_verified_elapsed_ms'] - frame['captured_elapsed_ms'] <= 2000
             and selection['requested_date'] == self.target.isoformat() and form_date(after['provider']['form'], month.year) == self.target
             and selection['fresh_form_assessment']['target_month_day_and_route_passengers_match'] is True,
             'fresh post-effect actual FORM confirms requested date/route/passengers within original deadline')
        for key in ('single_effect_causal_chain', 'date_selection_verified'):
            need(selection[key] is True, 'original selection causal proof')
        for key in ('year_independently_observed_in_form', 'model_grounding_is_date_proof', 'query_executed', 'business_verified'):
            need(selection[key] is False, 'date selection is distinct from query/business completion')
        return self.target, registration['ordinal']

    def finish(self):
        a, final = self.a, self.final
        need(final['status'] == 'model_reported_done' and final['completion_actor'] == 'model_done_verified'
             and final['model_reported_success'] is True and final['model_done_status'] == 'success'
             and final['model_done_synthesized'] is False and final['controller_completion_requested'] is False
             and final['completion_verified'] is True and final['goal_independently_verified'] is True
             and final['cleanup_known'] is True and final['external_model'] is False and final['automatic_replay'] is False,
             'actual task must have model success and completed original cleanup')
        for key in ('observation_read_worker_pending_at_terminal', 'action_worker_pending_at_terminal', 'native_cancel_worker_pending_at_terminal'):
            need(final[key] is False, 'no unknown actual worker at terminal')
        retired = a.obj('task/native-app-retired.json')
        self.base(retired)
        need(retired['action_domain_retired'] is True and retired['pending_action'] is False
             and retired['invalid'] is False and retired['invalid_reason'] is None
             and retired['accepted_completion_candidate'] is True and retired['progress']['pending'] is None
             and retired['progress']['flight_login_returned_to_form'] is False, 'retired original domain retained a valid final result')
        completion = final['completion_evidence']
        terminal = completion['terminal_native_completion']
        self.base(terminal)
        need(terminal['schema'] == 'hepta.native-app-terminal-completion.v1' and terminal['missing'] == []
             and terminal['cancelled'] is False, 'complete native final protocol')
        for key in ('one_terminal_attempt', 'action_domain_retired', 'same_final_native_result_snapshot', 'model_success_claim_verified',
                    'all_cleanup_known', 'background_released', 'scope_rechecked_after_worker_exit', 'installed_app_rechecked_after_cleanup',
                    'owner_rechecked', 'native_normal0_parent_session_bound', 'profile_cleanup_bound_to_final_window',
                    'completion_verified', 'business_verified', 'terminal_binding_and_cleanup_verified', 'observation_chain_verified'):
            need(terminal[key] is True, 'original terminal conjunct ' + key)
        for key, value in terminal.items():
            same(completion[key], value, 'terminal original duplicated unchanged: ' + key)
        session = final['model_session']
        need(session['process_started'] is True and session['process_exit_observed'] is True
             and session['exit_code'] == 0 and type(session['exit_code']) is int and session['receipt_valid'] is True
             and terminal['worker_task_id'] == session['task_id'] == a.task
             and terminal['worker_generation'] == session['worker_generation']
             and terminal['worker_receipt_sha256'] == session['app_receipt_sha256'], 'same original worker normal exit/receipt')
        cleanup = a.obj('task/background-cleanup.json')
        same(cleanup, final['background_cleanup'], 'complete original background cleanup retained')
        raw_profile = cleanup['profile_cleanup']
        for key, value in terminal['profile_cleanup'].items():
            same(value, raw_profile[key], 'terminal projection of original profile cleanup ' + key)
        transitions = terminal['actual_query_transitions']
        same(transitions, retired['progress']['transitions'], 'retired original transitions unchanged')
        for page in self.pages.values():
            rows = page['progress']['transitions']
            same(rows, transitions[:len(rows)], 'original page transition history is a prefix of terminal history')
        for row in transitions:
            if row.get('schema') != 'hepta.native-calendar-selection-evidence.v1':
                self.transition(row)
                need(row.get('login_exit_ended_without_target_result') is not True, 'login return to FORM is incomplete')
        public = terminal['public_native_result']
        self.base(public)
        need(public['schema'] == 'hepta.native-ctrip-displayed-flight-result.v1' and public['external_model'] is False
             and public['business_verified_before_terminal'] is False and public['departure_date'] == self.target.isoformat()
             and public['from_city'] == '北京' and public['to_city'] == '上海'
             and public['adults'] == 1 and public['children'] == public['infants'] == 0, 'actual supported displayed-flight result')
        for key in ('adults', 'children', 'infants'):
            same(public[key], self.goal[key], 'exact immutable passenger count ' + key)
        same(public['goal'], self.goal, 'result immutable goal')
        same(public['installed_app'], self.binding['installed_app'], 'result original installed application')
        current = self.page(public['current_frame'])
        need(current['frame']['observation_id'] == final['final_observation_id'] and current['provider']['phase'] == RESULTS
             and current['domain']['result_ready'] is True, 'final result is current actual flight-results page')
        same(current['domain']['result'], public, 'original current domain result equals terminal public result')
        same(current['frame']['actual_profile_window'], terminal['final_actual_profile_window'], 'final actual managed window')
        query, year = public['same_task_target_date_explicit_query'], public['calendar_year_round_trip']
        need(fingerprint(query) == self.facts['query_sha256'] and fingerprint(year) == self.facts['year_sha256'], 'actual SDK complete proof fingerprints')
        proved, typed_ordinal = self.year(year, transitions)
        same(query['calendar_year_round_trip'], year, 'same original year evidence for actual query')
        need(query in transitions and date(query['query_date']) == proved == self.target, 'actual explicit query on requested date')
        before, after = self.transition(query, 'query_observed_form')
        need(before['provider']['phase'] == FORM and after['provider']['phase'] == RESULTS
             and query['attempt']['expected_date'] == self.target.isoformat(), 'actual target-date FORM to RESULTS query')
        same(query['query_form'], before['provider']['form'], 'actual queried form')
        need(form_date(query['query_form'], proved.year) == proved, 'query used the proved form date')
        same(query['result_date_strip'], after['provider']['date_strip'], 'actual first queried result dates')
        need(selected_date(query['result_date_strip'], proved) == proved, 'queried result has the requested date')
        same(public['current_date_strip'], current['provider']['date_strip'], 'current result date strip')
        need(selected_date(public['current_date_strip'], proved) == proved, 'current result still shows requested date')
        cards = public['displayed_cards']
        need(type(cards) is list and len(cards) > 0, 'at least one complete admitted actual flight card')
        same(cards, current['provider']['displayed_cards'], 'every complete currently admitted card retained')
        for card in cards:
            need(card['observation_id'] == final['final_observation_id']
                 and card['phone_observation_record_sha256'] == current['frame']['phone_observation_record_sha256']
                 and card['same_frame_and_same_card'] is True and card['query_or_task_completion_proved_by_card'] is False,
                 'each quote comes from same actual current native card')
        need(public['tax_and_fee_status'] == 'not_stated_in_observed_card' and public['lowest_of_all_flights_claimed'] is False
             and public['availability_or_checkout_price_verified'] is False, 'displayed fares retain their factual limits')
        ordinals = set(self.attempts)
        if typed_ordinal is not None:
            need(type(typed_ordinal) is int and typed_ordinal not in ordinals, 'separate typed action uses original shared ordinal')
            ordinals.add(typed_ordinal)
        total = integer(retired['progress']['actual_model_actions'], 'original actual action budget', 1)
        need(total <= 20 and ordinals == set(range(1, total + 1)), 'complete one-use ordinary/typed action membership')
        done = [v for v in self.attempts.values() if v['action'] == 'done']
        need(len(done) == 1 and done[0]['ordinal'] == total and done[0]['step'] == final['steps']
             and done[0]['done_status'] == 'success', 'single actual terminal model success after the full query chain')
        before = done[0]['before']
        for key in ('app_tree_sha256', 'window_id', 'rotation'):
            same(before[key], current['frame'][key], 'model done/final stable frame ' + key)
        for key in PROFILE_OWNER + ('window_id',):
            same(before['actual_profile_window'][key], current['frame']['actual_profile_window'][key], 'model done/final original window ' + key)
        return dict(task_id=a.task, target_date=proved.isoformat(), provider_pages=len(self.pages),
                    actual_model_actions=total, typed_calendar_used=typed_ordinal is not None,
                    current_admitted_flight_cards=len(cards), final_observation_id=final['final_observation_id'],
                    year_query_action_history_verified=True, model_done_history_verified=True,
                    terminal_cleanup_history_verified=True, serialized_evidence_grants_live_authority=False)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('collection', 'session-state', 'provider-proof', 'facts-proof', 'output'):
        parser.add_argument('--' + name, type=Path, required=True)
    for name in ('manifest-sha256', 'state-sha256', 'provider-proof-sha256', 'facts-proof-sha256'):
        parser.add_argument('--' + name, required=True)
    parser.add_argument('--vlm-proof', type=Path)
    parser.add_argument('--vlm-proof-sha256')
    args = parser.parse_args()
    sys.dont_write_bytecode = True
    sys.addaudithook(no_effects)
    os.umask(0o077)
    need(args.output.is_absolute() and args.output.resolve() == args.output and not args.output.exists()
         and args.collection not in args.output.parents, 'new independent HOST verification output')
    args.output.mkdir(parents=True, mode=0o700)
    result = dict(schema='hepta.actual119.ctrip-original-history-replay.v1', passed=False,
                  phone_operations=0, model_invocations=0, live_authority_created=False, business_qualified=False,
                  installed_source_start_outer_cleanup_physical_history_join_required=True,
                  trusted_host_proof_execution_join_required=True, actual_archive_consumed=False)
    try:
        a = Archive(args.collection, args.manifest_sha256, args.session_state, args.state_sha256)
        provider = proof(args.provider_proof, args.provider_proof_sha256, 'hepta.native-frame-provider-replay.v1', a.task)
        facts = proof(args.facts_proof, args.facts_proof_sha256, 'hepta.actual119.ctrip-history-facts.v1', a.task)
        history = History(a, provider, facts)
        generation = history.final['model_session']['worker_generation']
        if 'runs/' + generation + '/vlm-task-terminal.json' in a.raw:
            need(args.vlm_proof is not None and args.vlm_proof_sha256 is not None, 'explicit actual SDK VLM proof')
            vlm = proof(args.vlm_proof, args.vlm_proof_sha256, 'hepta.actual-sdk-vlm-receipt-replay.v1', a.task)
            requests = original_vlm(a, vlm)
            model = dict(kind='vlm', contract_qualified=True, verified_requests=len(requests), actual_sdk_replay=ref(args.vlm_proof))
        else:
            need(args.vlm_proof is None and args.vlm_proof_sha256 is None, 'no unrelated VLM proof on text task')
            model = original_text_model(a, args.output / 'verified-text-model')
        joined = history.finish()
        a.recheck()
        result.update(passed=True, actual_archive_consumed=True, history=joined, local_model=model,
                      original_collection=ref(args.collection / 'RESULT.json'), original_session_state=ref(args.session_state),
                      provider_replay=ref(args.provider_proof), actual_sdk_facts=ref(args.facts_proof),
                      implementation=ref(Path(__file__).resolve()), source_manifest_sha256=SOURCE, signed_apk_sha256=APK)
    except Exception as error:
        result['error'] = type(error).__name__ + ': ' + str(error)
    receipt = save(args.output / 'RESULT.json', result)
    print(json.dumps(dict(result=receipt, passed=result['passed'], business_qualified=False, error=result.get('error')), ensure_ascii=False))
    return 0 if result['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
