#!/usr/bin/env python3
"""Replay an actual118 Notes archive using the complete existing text validators.

This is a data-only consumer. It neither imports the ordinary phone actor nor
constructs an ADB reader. The complete existing model and Notes-workflow
validators remain unchanged. The managed-profile launch uses its distinct
actual118 SDK proof; the original personal-profile launch is not substituted.
Current118 source/Start/outer cleanup qualification remains a separate join.
"""
from pathlib import Path
import argparse
import hashlib
import json
import os
import re
import stat
import sys
import types

B = Path('/home/qq/hepta-razr-root1876-20261129')
AUTHOR = B / 'notes096-qualification-author-r1'
ORIGINAL = AUTHOR / 'validate_notes_archive096_r1.py'
ORIGINAL_SHA = 'dbb85c3816cbe4f048884eb13cb5cf21f2749722206e25a56655dd95a4788cf0'
APK118 = 'ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3'
SDK118 = 'fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92'


def need(value, why):
    if not value:
        raise ValueError(why)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def decode(raw):
    def pairs(rows):
        value = {}
        for k, v in rows:
            need(k not in value, 'duplicate JSON key')
            value[k] = v
        return value
    return json.loads(raw.decode('utf-8', 'strict'), object_pairs_hook=pairs,
                      parse_constant=lambda v: (_ for _ in ()).throw(ValueError(v)))


def original(path, cap=32 * 1024 * 1024):
    need(path.is_absolute() and path.resolve() == path, 'canonical original path')
    before = path.lstat()
    need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1 and before.st_size <= cap,
         'bounded single-link complete original')
    raw = path.read_bytes()
    after = path.lstat()
    need(all(getattr(before, k) == getattr(after, k) for k in
             ('st_dev', 'st_ino', 'st_uid', 'st_mode', 'st_nlink', 'st_size', 'st_mtime_ns', 'st_ctime_ns')),
         'original changed during read')
    return raw


def pin(path, expected_sha):
    need(type(expected_sha) is str and re.fullmatch('[0-9a-f]{64}', expected_sha), 'explicit original digest')
    raw = original(path)
    need(sha(raw) == expected_sha, 'complete original digest ' + str(path))
    return raw


def ref(path):
    raw = original(path)
    return dict(path=str(path), bytes=len(raw), sha256=sha(raw))


def write(path, value):
    raw = (json.dumps(value, ensure_ascii=False, indent=2, sort_keys=True) + '\n').encode()
    with path.open('xb') as f:
        f.write(raw)
        f.flush()
        os.fsync(f.fileno())
    return ref(path)


def load_inputs(root, manifest_sha, state_path, state_sha):
    need(root.is_absolute() and root.resolve() == root and root.is_dir(), 'complete original collection root')
    report = decode(pin(root / 'RESULT.json', manifest_sha))
    state = decode(pin(state_path, state_sha))
    need(report['schema'] == 'hepta.ordinary-original-three-app-collection.v2'
         and report['passed'] is True and report['business_qualified'] is False
         and report['local_native_receipts_verified'] is False
         and report['apk_sha256'] == APK118 and report['target_package'] == 'com.motorola.stylus'
         and report['target_user'] == 10 and report['main_screen_inputs'] == 0
         and report['cover_screen_inputs'] == 0 and report['business_app_inputs_from_runner'] == 0,
         'original current118 raw Notes collection only')
    need(state['business_task_id'] == report['task_id'] and state['apk_sha256'] == report['apk_sha256']
         and state['source_manifest_sha256'] == report['source_manifest_sha256']
         and state['owner_sha256'] == report['original_owner_sha256'] == sha(state['owner'].encode())
         and state['target_package'] == report['target_package'] and state['target_user'] == report['target_user']
         and state['generation'] == report['outer_generation'] and state['display_id'] == report['outer_display_id']
         and state['display_id'] > 1 and state['automatic_start_validated'] is True
         and state['business_start_observed'] is True, 'one actual ordinary Start and owner')
    data, local_paths, total = {}, set(), 0
    for row in report['files']:
        rel = row['relative_path']
        need(type(rel) is str and not rel.startswith('/') and '..' not in Path(rel).parts,
             'closed collected path')
        path = root / rel
        need(row['path'] == str(path) and path not in local_paths, 'unique complete local original')
        remote = row['remote_path']
        expected = 'files/control-tasks/' + report['task_id'] + rel[len('task'):] if rel.startswith('task/') else 'files/' + rel
        need(remote == expected and remote not in data and
             (re.fullmatch(r'files/control-tasks/' + report['task_id'] + r'/[A-Za-z0-9_.-]+', remote)
              or re.fullmatch(r'files/runs/[0-9a-f]{32}/[A-Za-z0-9_.-]+', remote)),
             'only exact Notes text task and recorded flat runtime files')
        raw = original(path)
        need(type(row['bytes']) is int and len(raw) == row['bytes'] and sha(raw) == row['sha256'],
             'whole collected original ' + rel)
        data[remote] = raw
        local_paths.add(path)
        total += len(raw)
    actual = {p for parent in (root / 'task', root / 'runs') if parent.exists()
              for p in parent.rglob('*') if p.is_file()}
    need(local_paths == actual and total == report['total_bytes'], 'complete original membership and total bytes')
    for directory, names in report['memberships'].items():
        actual_names = sorted({p[len(directory) + 1:].split('/')[0] for p in data if p.startswith(directory + '/')})
        need(actual_names == names, 'complete recorded directory membership')
    return report, state, data


def no_process_or_network(event, args):
    if event.startswith(('subprocess.', 'socket.')) or event in ('os.system', 'os.posix_spawn', 'os.exec', 'os.fork', 'os.forkpty', 'pty.spawn'):
        raise RuntimeError('data-only Notes replay forbids process/network effects: ' + event)


def managed_proof(path, digest, data, task):
    proof = decode(pin(path, digest))
    need(proof['schema'] == 'hepta.actual118.managed-notes-launch-replay.v1'
         and proof['passed'] is True and proof['sdk_sha256'] == SDK118
         and proof['phone_operations'] == 0 and proof['business_qualified'] is False,
         'actual SDK118 managed launch replay')
    seen = set()
    for row in proof['inputs']:
        rel = row['relative_path']
        need(type(rel) is str and rel not in seen and not rel.startswith('/') and '..' not in Path(rel).parts,
             'unique original SDK replay input')
        remote = 'files/control-tasks/' + task + rel[len('task'):] if rel.startswith('task/') else 'files/' + rel
        need(remote in data and len(data[remote]) == row['bytes'] and sha(data[remote]) == row['sha256'],
             'SDK proof uses the complete same collected original')
        seen.add(rel)
    need('task/owner.json' in seen and proof['parents'], 'complete actual managed owner and launch')
    return proof


def model_parent(out, path, receipt, before, owner, parent, acceptance, suite):
    run = receipt.get('model_run_id')
    need(receipt.get('model_issued') is True and type(run) is str and re.fullmatch('[0-9a-f]{32}', run),
         'actual model parent identity')
    prefix = path.name[:-len('-action.json')]
    models = [decode(original(p)) for p in sorted(path.parent.glob(prefix + '-model-*.json'))]
    matching = [m for m in models if m.get('run_id') == run]
    need(len(matching) == 1, 'unique actual model request for the action step')
    model = matching[0]
    need(model['observation_id'] == before['observation_id']
         and model['original_instruction_sha256'] == owner['instruction_utf8_sha256'], 'original model observation and owner')
    run_root = out / 'runs' / run
    raw = original(run_root / 'raw-text.txt')
    native = decode(original(run_root / 'native-result.json'))
    app = decode(original(run_root / 'app-receipt.json'))
    need(0 < len(raw) <= 16384 and model['raw_text'].encode() == raw
         and native['request_id'] == run and native['schema'] == acceptance.NATIVE_REQUEST
         and native['raw_text_sha256'] == sha(raw) and native['raw_text_bytes'] == len(raw)
         and native['generation_complete'] is True and native['raw_text_utf8'] is True
         and native['raw_text_truncated'] is False and native['error'] is None,
         'complete original native model output')
    warm = suite._warm_task_model_binding(out, run, native, owner)
    action = decode(raw)
    need(suite._action_identity(action) == suite._action_identity(receipt['action']),
         'dispatched action equals actual local-model decision')
    prompt, grammar = original(run_root / 'prompt.txt'), original(run_root / 'grammar.gbnf')
    need(app['run_id'] == run and app['grammar_schema'] == acceptance.FIXED_INTENT_ACTION_SCHEMA
         and acceptance.prompt_binding(prompt.decode(), owner['instruction'], {before['observation_id']})
         and acceptance.controller_grammar_binding_valid(app, native, grammar,
                  {before['observation_id']: {before['package']}}, prompt, raw), 'exact native prompt and tool grammar')
    payload = acceptance.strict_json(prompt[len(b'UNTRUSTED_DATA\n'):].split(b'\nOWNER\n', 1)[0])
    capability = acceptance.fixed_intent_prompt_capability(payload, action)
    need(capability is not None and action['action'] == 'notes.create', 'actual supplied Notes tool capability')
    need(parent['model_run_id'] == run and parent['fixed_intent_attempt_id'] == receipt['fixed_intent']['attempt_id']
         and parent['fixed_intent_binding_valid'] is True and parent['verified'] is True,
         'same actual SDK managed Notes attempt')
    return dict(warm, verified=True, fixed_intent_binding_valid=True,
                fixed_intent_attempt_id=parent['fixed_intent_attempt_id'], model_run_id=run,
                action_receipt=str(path.relative_to(out)), raw_text_sha256=sha(raw),
                managed_launch_contract='hepta.profile-notes-fixed-intent.v1')


def replay(module, data, state, task, out, managed):
    acceptance, suite, workflows = module.modules(AUTHOR / 'validators')
    reader = module.ClosedOriginalReader(data)
    runtime = workflows.task_runtime(reader, task, state)
    need(runtime['profile'] == 'lfm3-1.7b-qad-q4_0' and runtime['compute'] in ('npu', 'gpu'),
         'actual supported managed Notes local accelerator configuration')
    out.mkdir(mode=0o700)
    collection = acceptance.collect_evidence(reader, out, task, state['owner'], set(), True, 10481,
                    expected_compute=runtime['compute'], expected_context=runtime['context_tokens'],
                    expected_model_profile=runtime['profile'])
    need(not collection['errors'] and not collection['omitted_screenshots']
         and collection['task_model_sessions_valid'] is True
         and acceptance.collection_verified(collection), 'complete original text model and worker verification')
    exact = workflows.complete_model_inputs(out, collection)
    owner, final = workflows.obj(out, 'task/owner.json'), workflows.obj(out, 'task/result.json')
    parents = {p['step']: p for p in managed['parents']}
    need(len(parents) == len(managed['parents']) == 1, 'one independently verified managed Notes creation')
    bindings, work, runs, child_paths = [], [], set(), set()
    used = set()
    for path in sorted((out / 'task').glob('step-*-action.json')):
        match = re.fullmatch(r'step-([0-9]{2,})-action[.]json', path.name)
        if not match:
            continue
        value = decode(original(path))
        if value.get('accepted') is not True or value.get('dispatched') is not True:
            continue
        need(value.get('stale') is False, 'no stale accepted effect')
        step = int(match.group(1))
        before = decode(original(path.with_name(path.name.replace('-action.json', '-before.json'))))
        after = decode(original(path.with_name(path.name.replace('-action.json', '-after.json'))))
        need(value['action']['observation_id'] == before['observation_id']
             and re.fullmatch('[0-9a-f]{32}', after['observation_id']), 'actual before/after effect observations')
        if value['action']['action'] == 'notes.create':
            need(step in parents, 'every managed launch is independently verified')
            binding = model_parent(out, path, value, before, owner, parents[step], acceptance, suite)
            workflow = workflows.notes_workflow(out, step, binding, state['owner_sha256'])
            work.append(workflow)
            child_paths.update(workflow['child_action_receipts'])
            used.add(step)
        else:
            binding = suite.model_action_binding(out, path, value, before, state['owner_sha256'])
        need(binding['verified'] is True and binding['model_run_id'] not in runs, 'every other dispatched parent uses its unique model decision')
        runs.add(binding['model_run_id'])
        bindings.append(binding)
    need(used == set(parents) and len(work) == 1, 'complete managed Notes workflow parent membership')
    actual_children = {str(p.relative_to(out)) for p in (out / 'task').glob('step-*-tool-child-*-action.json')}
    need(actual_children == child_paths, 'all tool children belong to the complete verified Notes workflow')
    need(final['task_id'] == task and final['external_model'] is False and final['automatic_replay'] is False
         and final['status'] == 'controller_verified_done' and final['completion_verified'] is True
         and final['goal_independently_verified'] is True and final['completion_actor'] == 'controller/tool_workflow'
         and final['controller_completion_requested'] is True and final['model_done_synthesized'] is False
         and final['cleanup_known'] is True and all(final[k] is False for k in
             ('observation_read_worker_pending_at_terminal', 'action_worker_pending_at_terminal', 'native_cancel_worker_pending_at_terminal')),
         'actual controller terminal agrees with replayed creation, save, list and reopen')
    return dict(runtime=runtime, collection=collection, complete_model_inputs=exact,
                model_action_bindings=bindings, notes_workflow_bindings=work,
                local_model_contract_qualified=True, task_goal_verified=True, business_qualified=False,
                phone_operations=0, notes_storage_bytes_verified=False,
                outer_cleanup_and_source_join_required=True)


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--collection', type=Path, required=True)
    ap.add_argument('--manifest-sha256', required=True)
    ap.add_argument('--session-state', type=Path, required=True)
    ap.add_argument('--state-sha256', required=True)
    ap.add_argument('--managed-proof', type=Path, required=True)
    ap.add_argument('--managed-proof-sha256', required=True)
    ap.add_argument('--output', type=Path, required=True)
    args = ap.parse_args()
    sys.dont_write_bytecode = True
    sys.addaudithook(no_process_or_network)
    report, state, data = load_inputs(args.collection, args.manifest_sha256, args.session_state, args.state_sha256)
    managed = managed_proof(args.managed_proof, args.managed_proof_sha256, data, report['task_id'])
    source = pin(ORIGINAL, ORIGINAL_SHA)
    module = types.ModuleType('_original096_notes_data_replay')
    module.__file__ = str(ORIGINAL)
    exec(compile(source, str(ORIGINAL), 'exec'), module.__dict__)
    out = args.output
    need(out.is_absolute() and out.resolve() == out and not out.exists()
         and args.collection not in out.parents, 'new independent HOST verification directory')
    os.umask(0o077)
    out.mkdir(parents=True, mode=0o700)
    result = dict(schema='hepta.actual118.notes-original-replay.v1', passed=False, phone_operations=0,
                  native_model_invocations=0, business_qualified=False,
                  installed_source_and_outer_cleanup_join_required=True,
                  original_collection=ref(args.collection / 'RESULT.json'), original_session_state=ref(args.session_state),
                  original_data_consumer=ref(ORIGINAL), managed_sdk_replay=ref(args.managed_proof),
                  implementation=ref(Path(__file__).resolve()))
    try:
        verified = replay(module, data, state, report['task_id'], out / 'verified-view', managed)
        need(verified['local_model_contract_qualified'] is True and verified['task_goal_verified'] is True
             and verified['business_qualified'] is False and verified['phone_operations'] == 0,
             'complete original local-model and Notes workflow verification')
        load_inputs(args.collection, args.manifest_sha256, args.session_state, args.state_sha256)
        result.update(passed=True, task_id=report['task_id'], replay=verified,
                      validators=[ref(AUTHOR / 'validators' / name) for name in module.MODULES],
                      original_archive_entry_point_called=False,
                      current118_source=report['source_manifest_sha256'], current118_apk=APK118)
    except Exception as error:
        result['error'] = type(error).__name__ + ': ' + str(error)
    saved = write(out / 'RESULT.json', result)
    print(json.dumps(dict(result=saved, passed=result['passed'], business_qualified=False, error=result.get('error')), ensure_ascii=False))
    return 0 if result['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
