"""Consume original Mobi047 files without granting phone or input authority.

Keep both task directories and nested request filenames. Bound software
receipts, configured NPU use, current absence and business completion remain
separate facts; this reader neither fabricates GenieX receipts nor executes a model.
"""
import hashlib
import json
import math
import re

PROFILE = 'minicpm47-35b-a3b-mobi047'
CONTROL = 'hepta.mobi047.ubatch128.cache0.checkpoint0.control.v1'
REQUEST = 'hepta.mobi047.ubatch128.cache0.checkpoint0.request.v1'
TERMINAL = 'hepta.mobi047.ubatch128.cache0.checkpoint0.task-terminal.v1'
SOURCE = '61b9a2c37a702eec985703434e7e4a440a413b41'
MODEL = '83ccf0b0234649a692371f8d54155350e2b27b13bd8d4bbfa4d98ddb917de454'
RUNTIME = '9a7173da9007d81e5e0ce1c83da470b87f506e71088514d7648cd1ec7853a813'
WORKER = '54496beb11fa73ae45182421d6fec6daa68a8a2786460c7e273bc9811be612e4'
PRIVATE = '/data/user/0/org.trillionnium.hepta.local/'
ID = re.compile('[0-9a-f]{32}')
SHA = re.compile('[0-9a-f]{64}')
BASE = frozenset('schema task_id worker_generation app_uid logical_task_generation display_id display_lease_sha256'.split())
INPUTS = ('prompt.txt', 'system.txt', 'grammar.gbnf', 'observation.json',
          'owner.txt', 'display-lease.txt', 'app-pending.json', 'app-run.json')
OUTPUTS = ('receipt.json', 'raw.txt', 'formatted-prompt.txt', 'input-ids.json')
APP_FILES = ('app-receipt.json', 'app-delivery.json', 'app-refusal.json')
REQUEST_FILES = INPUTS + OUTPUTS + APP_FILES
TASK_FILES = ('mobi047-task-terminal.json', 'mobi047-worker-terminal.json',
              'mobi047-terminal.json', 'memory.ndjson', 'control.ndjson',
              'app-launch.json', 'worker-generation.identity')
LIMITS = {'prompt.txt':262144, 'system.txt':131072, 'grammar.gbnf':65536,
          'observation.json':1048576, 'owner.txt':1600, 'display-lease.txt':4096,
          'raw.txt':1048576, 'formatted-prompt.txt':524288, 'input-ids.json':131072,
          'memory.ndjson':8388608, 'control.ndjson':1048576,
          'mobi047-task-terminal.json':8388608, 'worker-generation.identity':65536}


def need(value, message):
    if not value:
        raise ValueError('Mobi047: ' + message)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def integer(value, low=0, high=(1 << 63)-1):
    need(type(value) is int and low <= value <= high, 'bounded exact integer required')
    return value


def identifier(value):
    need(type(value) is str and ID.fullmatch(value), '32-hex identity required')
    return value


def digest(value):
    need(type(value) is str and SHA.fullmatch(value), 'SHA256 required')
    return value


def pairs(rows):
    value = {}
    for k, v in rows:
        need(k not in value, 'duplicate JSON key')
        value[k] = v
    return value


def parsed(raw, maximum=8388608):
    need(type(raw) is bytes and 0 < len(raw) <= maximum and b'\0' not in raw,
         'complete bounded original JSON required')
    return json.loads(raw.decode('utf-8', 'strict'), object_pairs_hook=pairs,
                      parse_constant=lambda unused: need(False, 'nonfinite JSON'))


def obj(raw, maximum=8388608):
    value = parsed(raw, maximum)
    need(type(value) is dict, 'JSON object required')
    return value


def exact(value, fields):
    need(type(value) is dict and set(value) == set(fields), 'original field set differs')


def text(raw, maximum):
    need(type(raw) is bytes and 0 < len(raw) <= maximum and b'\0' not in raw,
         'complete bounded UTF-8 text required')
    return raw.decode('utf-8', 'strict')


def ref(value, relative, raw):
    exact(value, ('path', 'bytes', 'sha256'))
    need(value['path'] == PRIVATE + relative and type(value['bytes']) is int
         and value['bytes'] == len(raw) and value['sha256'] == sha(raw),
         'original path/length/hash reference differs')


def pinned(value):
    need(value.get('source_commit') == SOURCE and value.get('model_manifest_sha256') == MODEL
         and value.get('runtime_manifest_sha256') == RUNTIME, 'frozen native/model/runtime identity differs')


def common(value, schema, task, *, bound=True):
    need(value.get('schema') == schema and value.get('task_id') == task['task_id']
         and value.get('worker_generation') == task['worker_generation']
         and value.get('logical_task_generation') == task['logical_task_generation']
         and type(value.get('app_uid')) is int and value['app_uid'] == 10481,
         'same original App task/worker/logical generation differs')
    if bound:
        need(type(value.get('display_id')) is int and value['display_id'] == task['display_id'] > 1
             and value.get('display_lease_sha256') == task['display_lease_sha256'],
             'owned virtual display binding differs')
    else:
        need(type(value.get('display_id')) is int and value['display_id'] == 0
             and value.get('display_lease_sha256') is None, 'unbound reservation differs')


def new_scope(task, monitor):
    if monitor.get('expected_profile') != PROFILE:
        return None
    return dict(task=task, headers=set(), workers=set(), requests={})


def allowed_private(relative, task, runs, scope):
    if not scope or scope.get('task') != task or not ID.fullmatch(task or ''):
        return False
    match = re.fullmatch(r'files/runs/([0-9a-f]{32})/([^/]+)', relative)
    if match:
        generation, name = match.groups()
        return (generation in runs and
                ((generation in scope['headers'] and name == 'mobi047-task-pending.json') or
                 (generation in scope['workers'] and name in TASK_FILES)))
    match = re.fullmatch(r'files/runs/([0-9a-f]{32})/requests/([0-9a-f]{32})/([^/]+)', relative)
    return bool(match and match[1] in scope['workers'] and match[1] in runs
                and match[2] in scope['requests'].get(match[1], set()) and match[3] in REQUEST_FILES)


def allowed_directory(relative, scope):
    match = re.fullmatch(r'files/runs/([0-9a-f]{32})/requests', relative)
    return bool(scope and match and match[1] in scope['workers'])


def _pending(raw, task_id, directory):
    value = obj(raw, 65536)
    exact(value, BASE | {'scope_token', 'automatic_retry', 'automatic_restart', 'external_model_used'})
    worker = identifier(value.get('worker_generation')); logical = identifier(value.get('logical_task_generation'))
    token = identifier(value.get('scope_token'))
    need(logical == directory and len({worker, logical, task_id, token}) == 4,
         'independent logical/worker/task/scope identity collision')
    common(value, 'hepta.mobi047.app-task-pending.v1',
           dict(task_id=task_id, worker_generation=worker, logical_task_generation=logical), bound=False)
    need(all(value[k] is False for k in ('automatic_retry', 'automatic_restart', 'external_model_used')),
         'reservation permits retry/restart/external model')
    return value


def _read_request(reader, task_bundle, request_id):
    worker = task_bundle['worker_generation']; identifier(request_id)
    need(request_id not in (worker, task_bundle['logical_task_generation'], task_bundle['task_id']),
         'request/task identities collided')
    reader.mobi_scope['requests'].setdefault(worker, set()).add(request_id)
    prefix = 'files/runs/' + worker + '/requests/' + request_id + '/'
    files = {}
    for name in REQUEST_FILES:
        raw = reader.private(prefix + name, maximum=LIMITS.get(name, 65536))
        if raw is not None:
            files[name] = raw
    bundle = dict(task_bundle=task_bundle, request_id=request_id, relative=prefix, files=files)
    return dict(files, **{'mobi047-originals':bundle})


def collect(reader, monitor, check=None, live_request=None):
    """Extend only the new task's typed namespace; never inspect cleanup secrets."""
    need(monitor.get('expected_profile') == PROFILE and monitor.get('compute') == 'npu',
         'explicit configured Mobi task required')
    identifier(reader.task)
    need(monitor.get('routing_model_original') is None, 'Mobi cannot supply a catalogue-selector request')
    new = sorted(set(reader.directory('files/runs')) - set(monitor['run_directories_before']))
    need(len(new) <= 2, 'Mobi task has unexplained additional run directories')
    if not new:
        need(live_request is None and (check or {}).get('model_cleanup', {}).get('generation') is None,
             'actual task worker originals missing')
        return {}
    reader.mobi_scope = new_scope(reader.task, monitor)
    reader.mobi_scope['headers'].update(new); reader.runs.update(new)
    monitor['known_runs'] = sorted(reader.runs)
    candidates = []
    for directory in new:
        raw = reader.private('files/runs/' + directory + '/mobi047-task-pending.json', maximum=65536)
        if raw is not None:
            candidates.append((raw, _pending(raw, reader.task, directory)))
    need(len(candidates) == 1, 'one original logical reservation required')
    pending_raw, pending = candidates[0]
    worker, logical = pending['worker_generation'], pending['logical_task_generation']
    need(set(new) == {worker, logical}, 'reservation does not bind the two new directories')
    reader.mobi_scope['workers'].add(worker)
    prefix = 'files/runs/' + worker + '/'
    files = {'mobi047-task-pending.json':pending_raw}
    bundle = dict(task_id=reader.task, worker_generation=worker,
                  logical_task_generation=logical, files=files)
    if live_request is not None:
        need(monitor.get('routing_explicit_original') is not None, 'live Mobi round requires explicit App selection')
        identifier(live_request)
        names = reader.directory(prefix + 'requests')
        need(0 < len(names) <= 64 and live_request in names, 'actual live nested request missing')
        request_ids = [live_request]
        # These originals are immutable. Growing control logs cannot authorize
        # a live ordinary-creation prompt and are read only after finalization.
        for name in ('app-launch.json', 'worker-generation.identity'):
            files[name] = reader.private(prefix + name, optional=False, maximum=LIMITS.get(name, 65536))
    else:
        raw = reader.private(prefix + 'mobi047-task-terminal.json', optional=False)
        aggregate = obj(raw); files['mobi047-task-terminal.json'] = raw
        need(type(check) is dict and check.get('model_cleanup', {}).get('generation') == worker
             and check['model_cleanup'].get('receipt_sha256') == sha(raw),
             'General terminal does not name this original Mobi aggregate')
        rows = aggregate.get('requests')
        need(type(rows) is list and len(rows) <= 64, 'bounded original request inventory required')
        if monitor.get('routing_explicit_original') is None:
            need(rows == [] and aggregate.get('process_started') is False
                 and aggregate.get('native_contract_valid') is False,
                 'nonexplicit routing may only export its unstarted zero-round Mobi reservation')
        request_ids = []
        for index, row in enumerate(rows):
            exact(row, ('request_id', 'request_sequence', 'accepted', 'app_receipt', 'delivery'))
            request_ids.append(identifier(row['request_id']))
            need(type(row['request_sequence']) is int and row['request_sequence'] == index + 1
                 and type(row['accepted']) is bool, 'aggregate request order/acceptance differs')
        need(len(request_ids) == len(set(request_ids)), 'duplicate request identity')
        actual_ids = reader.directory(prefix + 'requests')
        need(set(actual_ids) <= set(request_ids), 'unlisted actual request directory')
        final_names=['app-launch.json','worker-generation.identity']
        if aggregate.get('worker_terminal') is not None:
            final_names.insert(0,'mobi047-worker-terminal.json')
        for name in final_names:
            raw = reader.private(prefix + name, maximum=LIMITS.get(name, 65536))
            if raw is not None:
                files[name] = raw
        terminal_raw = files.get('mobi047-worker-terminal.json')
        if terminal_raw is not None:
            terminal = obj(terminal_raw)
            for key, name in (('native_terminal', 'mobi047-terminal.json'),
                              ('native_memory', 'memory.ndjson'), ('control_trace', 'control.ndjson')):
                if terminal.get(key) is not None:
                    raw = reader.private(prefix + name, optional=False, maximum=LIMITS.get(name, 65536))
                    ref(terminal[key], prefix + name, raw); files[name] = raw
    native = {logical:{'mobi047-task-pending.json':pending_raw},
              worker:dict(files, **{'mobi047-task-originals':bundle})}
    for request_id in request_ids:
        native[request_id] = _read_request(reader, bundle, request_id)
    bundle['requests'] = {request_id:native[request_id]['mobi047-originals'] for request_id in request_ids}
    need(sum(len(raw) for raw in files.values()) +
         sum(len(raw) for b in bundle['requests'].values() for raw in b['files'].values()) <= 67108864,
         'complete task originals exceed export byte bound')
    return native


def joined(originals, general_owner_raw, general_observation_raw):
    result = dict(originals)
    result.update(general_owner_raw=general_owner_raw, general_observation_raw=general_observation_raw)
    return result


def request_arguments(value, owner_raw, observation_raw):
    bundle = joined(value['mobi047-originals'], owner_raw, observation_raw)
    files = bundle['files']
    need(all(name in files for name in INPUTS + OUTPUTS + ('app-receipt.json', 'app-delivery.json')),
         'committed native request originals incomplete')
    return ((files['app-receipt.json'], files['receipt.json'], files['prompt.txt'],
             files['grammar.gbnf'], files['raw.txt']), {'mobi_originals':bundle})


def _identity(bundle, task, parent_pid):
    raw = bundle['files']['worker-generation.identity']
    need(0 < len(raw) <= 65536 and all(b == 10 or 32 <= b <= 126 for b in raw),
         'complete ASCII worker identity required')
    lines = raw.decode('ascii').split('\n')
    names = ('task_id', 'worker_generation', 'scope_token', 'app_uid', 'app_pid',
             'app_start_ticks', 'leader_pid', 'leader_start_ticks', 'pgid', 'boot_id')
    need(len(lines) == 12 and lines[0] == 'hepta.worker-generation.v1' and lines[-1] == '',
         'worker identity shape differs')
    identity = {}
    for key, line in zip(names, lines[1:-1]):
        need(line.startswith(key + '='), 'worker identity field order differs')
        identity[key] = line[len(key)+1:]
    for key in names[3:9]:
        need(re.fullmatch('[0-9]+', identity[key]), 'worker identity decimal differs')
        identity[key] = int(identity[key])
    pending = obj(bundle['files']['mobi047-task-pending.json'])
    need(identity['task_id'] == task['task_id'] and identity['worker_generation'] == task['worker_generation']
         and identity['scope_token'] == pending['scope_token'] and identity['app_uid'] == 10481
         and identity['app_pid'] == parent_pid and identity['app_start_ticks'] > 0
         and 1 < identity['leader_pid'] <= 2147483647 and identity['leader_pid'] != parent_pid
         and identity['leader_start_ticks'] >= identity['app_start_ticks']
         and identity['pgid'] == identity['leader_pid']
         and re.fullmatch('[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}', identity['boot_id']),
         'actual original scoped child identity differs')
    identity['sha256'] = sha(raw)
    return identity


def _launch(bundle, task):
    launch = obj(bundle['files']['app-launch.json'], 65536)
    exact(launch, BASE | {'argv', 'task_timeout_is_not_deadline_extension', 'model_manifest_sha256',
                         'text_subset_members', 'runtime_manifest_sha256', 'worker_sha256', 'complete_ram_peak_measured'})
    common(launch, 'hepta.mobi047.app-launch.v1', task)
    argv = launch['argv']
    need(type(argv) is list and len(argv) == 11 and all(type(x) is str for x in argv),
         'original worker argv required')
    need(argv[0].startswith('/data/app/') and argv[0].endswith('/libhepta_mobi047_runner.so')
         and '/..' not in argv[0] and '\0' not in argv[0]
         and argv[1:5] == ['--hepta-mobi047-task-v1', PRIVATE + 'files', task['worker_generation'], task['task_id']]
         and re.fullmatch('[0-9]+', argv[5]) and int(argv[5]) > 1
         and argv[6:10] == ['10481', str(task['display_id']), task['display_lease_sha256'], '8192']
         and re.fullmatch('[0-9]+', argv[10]) and 0 < int(argv[10]) <= 900000,
         'exact native launch/task/display/context differs')
    need(launch['model_manifest_sha256'] == MODEL and launch['runtime_manifest_sha256'] == RUNTIME
         and launch['worker_sha256'] == WORKER and type(launch['text_subset_members']) is int
         and launch['text_subset_members'] == 43 and launch['task_timeout_is_not_deadline_extension'] is True
         and launch['complete_ram_peak_measured'] is False, 'launch pins or evidence scope differs')
    return _identity(bundle, task, int(argv[5]))


def _references(rows, names, prefix, files):
    need(type(rows) is list and len(rows) == len(names), 'complete original reference array required')
    for row, name in zip(rows, names):
        ref(row, prefix + name, files[name])


def verify_request(app_raw, native_raw, prompt_raw, grammar_raw, raw_text, model, binding, check,
                   *, mobi_originals):
    b = mobi_originals; files = b['files']; bundle = b['task_bundle']
    need(binding.get('expected_profile') == PROFILE and binding.get('compute') == 'npu'
         and binding.get('expected_runtime') == dict(schema='hepta.local-runtime.v2', model_profile=PROFILE,
                                                     compute='npu', context_tokens=8192, threads=4)
         and binding.get('routing_explicit_original') is not None
         and binding.get('routing_model_original') is None,
         'same exact local configuration and explicit App selection required')
    need(all(name in files for name in INPUTS + OUTPUTS + ('app-receipt.json', 'app-delivery.json')),
         'accepted request originals incomplete')
    need(app_raw == files['app-receipt.json'] and native_raw == files['receipt.json']
         and prompt_raw == files['prompt.txt'] and grammar_raw == files['grammar.gbnf']
         and raw_text == files['raw.txt'], 'native argument bytes differ from nested originals')
    task_id = identifier(check['task_id']); run = identifier(model['model_run_id'])
    need(task_id == bundle['task_id'] and run == b['request_id'], 'General/task/request identity differs')
    app = obj(app_raw, 65536); native = obj(native_raw, 65536)
    display = integer(app.get('display_id'), 2); lease_sha = digest(app.get('display_lease_sha256'))
    task = dict(task_id=task_id, worker_generation=bundle['worker_generation'],
                logical_task_generation=bundle['logical_task_generation'], display_id=display,
                display_lease_sha256=lease_sha)
    need(check.get('model_cleanup', {}).get('generation') == task['worker_generation'],
         'General request names another worker generation')
    _pending(bundle['files']['mobi047-task-pending.json'], task_id, task['logical_task_generation'])
    prefix = 'files/runs/' + task['worker_generation'] + '/requests/' + run + '/'
    need(b['relative'] == prefix, 'request original directory differs')
    exact(app, BASE | {'request_id','request_sequence','native_receipt','original_inputs','native_outputs',
                      'original_request_deadline_monotonic_ns','accepted_monotonic_ns','native_contract_valid',
                      'worker_retained_for_same_task','generation_cleanup_proven','external_model_used','model_output_dispatched'})
    common(app, 'hepta.mobi047.app-request.v1', task)
    need(app['request_id'] == run and app['native_contract_valid'] is True
         and app['worker_retained_for_same_task'] is True
         and all(app[k] is False for k in ('generation_cleanup_proven','external_model_used','model_output_dispatched')),
         'accepted original App request is not a completed business action')
    sequence = integer(app['request_sequence'], 1, 64)
    _references(app['original_inputs'], INPUTS, prefix, files)
    _references(app['native_outputs'], OUTPUTS, prefix, files)
    ref(app['native_receipt'], prefix + 'receipt.json', native_raw)
    delivery = obj(files['app-delivery.json'], 65536)
    exact(delivery, BASE | {'request_id','app_receipt','success_admitted','model_output_dispatched','business_completion_verified'})
    common(delivery, 'hepta.mobi047.app-request-delivery.v1', task)
    ref(delivery['app_receipt'], prefix + 'app-receipt.json', app_raw)
    need(delivery['request_id'] == run and delivery['success_admitted'] is True
         and delivery['model_output_dispatched'] is False and delivery['business_completion_verified'] is False
         and 'app-refusal.json' not in files, 'original delivery/refusal differs')
    pending = obj(files['app-pending.json'], 65536)
    exact(pending, BASE | {'request_id','request_sequence','original_request_submitted_monotonic_ns',
                          'original_request_deadline_monotonic_ns','original_task_deadline_elapsed_ms','model_output_dispatched'})
    common(pending, 'hepta.mobi047.app-request-pending.v1', task)
    submitted = integer(pending['original_request_submitted_monotonic_ns'], 1)
    deadline = integer(pending['original_request_deadline_monotonic_ns'], submitted + 1)
    need(deadline-submitted <= 85000000000 and pending['request_id'] == run
         and type(pending['request_sequence']) is int and pending['request_sequence'] == sequence
         and app['original_request_deadline_monotonic_ns'] == deadline
         and pending['model_output_dispatched'] is False, 'original General request deadline differs')
    integer(pending['original_task_deadline_elapsed_ms'], 1)
    integer(app['accepted_monotonic_ns'], submitted, deadline)
    owner = obj(b['general_owner_raw']); observation_raw = b['general_observation_raw']; observation = obj(observation_raw)
    need(owner.get('schema') == 'hepta.general-app-task.v1' and owner.get('task_id') == task_id
         and owner.get('owner') == binding.get('instruction')
         and owner.get('owner_sha256') == sha(files['owner.txt'])
         and files['owner.txt'] == binding['instruction'].encode('utf-8')
         and owner.get('runtime_config_sha256') == binding.get('runtime_sha256')
         and owner.get('runtime_generation') == model.get('runtime_generation')
         and owner.get('model_profile') == PROFILE and owner.get('compute') == 'npu'
         and owner.get('external_model_allowed') is False, 'original General owner/configuration differs')
    text(files['owner.txt'], 1600); digest(binding['runtime_sha256'])
    need(observation_raw == files['observation.json']
         and observation.get('schema') == 'hepta.general-app-observation.v1'
         and observation.get('task_id') == task_id and observation.get('generation') == owner.get('generation')
         and observation.get('observation_id') == model.get('observation_id')
         and observation.get('display_id') == display and observation.get('owner_sha256') == owner['owner_sha256']
         and observation.get('complete') is True and observation.get('image_captured') is False,
         'nested observation is not the exact original owned General observation')
    lease_fields = [task_id, owner['owner_sha256'], owner['generation'], str(display)]
    need(all(type(x) is str and x.isascii() for x in lease_fields), 'display lease fields differ')
    lease = ('hepta.mobi047.display-binding.v1\n' + ''.join(str(len(x))+':'+x+'\n' for x in lease_fields)).encode()
    need(files['display-lease.txt'] == lease and sha(lease) == lease_sha, 'actual General display lease differs')
    need(model.get('schema') == 'hepta.general-app-model-response.v1' and model.get('task_id') == task_id
         and model.get('model_profile') == PROFILE and model.get('image_captured') is False
         and model.get('image_sha256') is None and model.get('external_model_used') is False
         and model.get('prompt_sha256') == sha(prompt_raw) and type(model.get('prompt_utf8_bytes')) is int
         and model['prompt_utf8_bytes'] == len(prompt_raw) and model.get('grammar_sha256') == sha(grammar_raw)
         and type(model.get('raw')) is str and model['raw'].encode('utf-8') == raw_text,
         'General model record differs from original native prompt/grammar/output')
    text(prompt_raw,262144); text(files['system.txt'],131072); text(grammar_raw,65536); text(raw_text,16384)
    maximum = integer(model.get('model_maximum_tokens'), 1, 256)
    request = obj(files['app-run.json'], 65536)
    expected = dict(schema=CONTROL, op='run', task_id=task_id, worker_generation=task['worker_generation'],
                    request_id=run, request_sequence=sequence, observation_sha256=sha(observation_raw),
                    grammar_sha256=sha(grammar_raw), display_id=display, display_lease_sha256=lease_sha,
                    prompt_sha256=sha(prompt_raw), system_sha256=sha(files['system.txt']), max_tokens=maximum,
                    timeout_ms=integer(request.get('timeout_ms'),1,min(85000,(deadline-submitted)//1000000)))
    exact(request, expected)
    need(request == expected and all(type(request[k]) is int for k in
         ('request_sequence','display_id','max_tokens','timeout_ms')), 'original RUN frame differs')
    native_expected = dict(expected); native_expected.pop('op'); native_expected['schema'] = REQUEST
    extra = set(('source_commit model_manifest_sha256 runtime_manifest_sha256 app_uid worker_pid context_tokens '
                 'context_checkpoints formatted_prompt_sha256 input_ids_sha256 total_prompt_tokens prompt_tokens_evaluated '
                 'generated_tokens raw_sha256 ttft_ms prompt_ms decode_ms inference_complete request_committed '
                 'native_action_authorized all_input_fds_unchanged model_fds_unchanged runtime_fds_unchanged '
                 'prompt_truncated prompt_cache_reused').split())
    exact(native, set(native_expected)|extra)
    need(all(type(native.get(k)) is type(v) and native[k] == v for k,v in native_expected.items()),
         'native receipt changed the original request')
    pinned(native); identity = _launch(bundle, task)
    need(type(native['app_uid']) is int and native['app_uid'] == 10481
         and type(native['worker_pid']) is int and native['worker_pid'] == identity['leader_pid']
         and type(native['context_tokens']) is int and native['context_tokens'] == 8192
         and type(native['context_checkpoints']) is int and native['context_checkpoints'] == 0,
         'native context/actual child identity differs')
    text(files['formatted-prompt.txt'], 524288)
    need(native['raw_sha256'] == sha(raw_text)
         and native['formatted_prompt_sha256'] == sha(files['formatted-prompt.txt'])
         and native['input_ids_sha256'] == sha(files['input-ids.json']), 'original native output hashes differ')
    ids = parsed(files['input-ids.json'],131072); total = integer(native['total_prompt_tokens'],1,8192)
    need(type(ids) is list and len(ids) == total and total+maximum+256 <= 8192,
         'complete prompt tokens do not fit unchanged context')
    for token in ids: integer(token,0,2147483647)
    need(type(native['prompt_tokens_evaluated']) is int and native['prompt_tokens_evaluated'] == total,
         'cache-disabled request did not evaluate complete prompt')
    generated = integer(native['generated_tokens'],1,maximum)
    need(all(native[k] is True for k in ('inference_complete','request_committed','all_input_fds_unchanged',
                                         'model_fds_unchanged','runtime_fds_unchanged'))
         and all(native[k] is False for k in ('native_action_authorized','prompt_truncated','prompt_cache_reused')),
         'native completion/integrity flags differ')
    for key in ('ttft_ms','prompt_ms','decode_ms'):
        value = native[key]
        need(type(value) in (int,float) and math.isfinite(value) and 0 <= value <= request['timeout_ms'],
             'native timing outside original request budget')
    return dict(run_id=run, task_id=task_id, worker_generation=task['worker_generation'],
        logical_task_generation=task['logical_task_generation'], original_request_directory=prefix,
        raw_text_sha256=sha(raw_text), raw_text_utf8_bytes=len(raw_text),
        native_output_text_binding_verified=True, output_text_normalization='none; exact UTF-8 bytes',
        resolved_device=None, resolved_device_identity_present_in_native_receipt=False,
        configured_backend='Mobi047 Hexagon; frozen native/runtime software identity',
        compute='npu', model_profile=PROFILE, requested_layer_setting=None, actual_offloaded_layer_count=None,
        prompt_utf8_bytes=len(prompt_raw), prompt_tokens_exact=total, total_prompt_tokens=total, prefill_tokens=total,
        generated_tokens=generated, native_profile={k:native[k] for k in ('ttft_ms','prompt_ms','decode_ms')},
        native_elapsed_ms=None, app_elapsed_ms=(app['accepted_monotonic_ns']-submitted)/1000000,
        original_observation_bytes_bound=True, original_owner_display_lease_bound=True,
        native_software_receipt_binding_verified=True, independent_hardware_measurement_claimed=False,
        current_phone_absence_verified=False, business_completion_verified=False)


def _generation_cleanup(value, identity, bundle, worker, aggregate):
    need(type(value) is dict and value.get('schema') == 'hepta.worker-generation.app-cleanup.v1'
         and value.get('cleanup_known') is True and value.get('direct_process_exit_observed') is True
         and value.get('helper_started') is True and value.get('helper_exit_observed') is True
         and type(value.get('helper_exit_code')) is int and value['helper_exit_code'] == 0
         and value.get('helper_force_destroy_sent') is False and value.get('helper_currently_alive') is False
         and value.get('automatic_retry') is False and value.get('escaped_sessions_proven_absent') is False
         and value.get('scope') == 'pinned_sdk_inheriting_process_group_and_generation_markers',
         'known model cleanup needs the original completed generation proof')
    for key in ('task_id','worker_generation','scope_token','app_uid','app_pid','app_start_ticks','boot_id'):
        need(type(value.get(key)) is type(identity[key]) and value[key] == identity[key],
             'generation cleanup changed original worker ownership')
    need(value.get('identity_file') == PRIVATE+'files/runs/'+bundle['worker_generation']+'/worker-generation.identity'
         and value.get('identity_sha256') == identity['sha256'], 'generation identity original differs')
    nonce = identifier(value.get('cleanup_nonce'))
    first = integer(aggregate['finisher_submitted_monotonic_ns'],1)
    last = integer(aggregate['finisher_deadline_monotonic_ns'],first+1,first+44000000000)
    need(worker['finisher_submitted_monotonic_ns'] == first and worker['finisher_deadline_monotonic_ns'] == last
         and value.get('finisher_submitted_monotonic_ns') == first
         and value.get('finisher_deadline_monotonic_ns') == last
         and value.get('helper_finalization_reserve_ns') == 1500000000,
         'original shared finisher deadline differs')
    submitted = integer(value.get('submitted_monotonic_ns'),first,last-1700000000)
    deadline = integer(value.get('deadline_monotonic_ns'),submitted+1,last)
    need(deadline == submitted+min(4000000000,last-submitted-1500000000),
         'cleanup helper renewed the original finisher budget')
    native = value.get('native_cleanup')
    need(type(native) is dict and native.get('schema') == 'hepta.worker-generation.cleanup.v1',
         'original native generation cleanup missing')
    for key in ('task_id','worker_generation','scope_token','app_uid','app_pid','app_start_ticks',
                'leader_pid','leader_start_ticks','pgid','boot_id'):
        need(type(native.get(key)) is type(identity[key]) and native[key] == identity[key],
             'native generation cleanup identity differs')
    need(native.get('identity_sha256') == identity['sha256'] and native.get('cleanup_nonce') == nonce
         and native.get('helper_uid') == 10481 and native.get('helper_parent_pid') == identity['app_pid'],
         'native helper ownership differs')
    helper = integer(native.get('helper_pid'),2,2147483647)
    need(helper not in (identity['leader_pid'],identity['app_pid'])
         and integer(native.get('helper_start_ticks'),identity['leader_start_ticks'])
         and integer(native.get('helper_pgid'),2) != identity['pgid'], 'cleanup helper is not separate')
    start = integer(native.get('started_monotonic_ns'),submitted,deadline-1)
    end = integer(native.get('ended_monotonic_ns'),start,deadline)
    need(native.get('deadline_monotonic_ns') == deadline
         and all(native.get(k) is True for k in ('scan_complete','cleanup_known','pidfd_supported','group_presence_probe_used'))
         and all(native.get(k) is False for k in ('numeric_pid_signal_used','group_signal_used','sdk_called','worker_started'))
         and native.get('failure') == 'none', 'native generation absence proof is incomplete')
    for key in ('remaining_owned_count','unknown_count','escaped_generation_count','group_presence_probe_signal'):
        need(type(native.get(key)) is int and native[key] == 0, 'native generation still has unresolved members')
    scans = integer(native.get('scans'),2,1024); empty = integer(native.get('empty_readbacks'),2,scans)
    rows = native.get('group_presence_observations')
    need(type(rows) is list and 2 <= len(rows) <= min(scans,128) and empty <= len(rows),
         'complete bounded group absence readbacks required')
    previous = start
    for index,row in enumerate(rows):
        need(type(row) is dict and type(row.get('pgid')) is int and row['pgid'] == identity['pgid'],
             'group readback identity differs')
        when = integer(row.get('monotonic_ns'),previous,end); previous = when
        result, error = integer(row.get('result'),-1,0), integer(row.get('errno'),0,4095)
        need((result == 0 and error == 0) or (result == -1 and error > 0), 'group readback result differs')
        if index >= len(rows)-empty:
            need(result == -1 and error == 3, 'last independent group readbacks do not prove absence')
    need(rows[-1]['monotonic_ns']-rows[-empty]['monotonic_ns'] >= 100000000,
         'group absence readbacks are not independently separated')
    targets = native.get('targets'); need(type(targets) is list and len(targets) <= 64, 'bounded signal audit required')
    seen=set(); terms=0; kills=0
    for target in targets:
        pid=integer(target.get('pid'),2,2147483647); ticks=integer(target.get('start_ticks'),identity['leader_start_ticks'])
        need(pid not in (identity['leader_pid'],identity['app_pid'],helper) and (pid,ticks) not in seen,
             'signal target identity differs'); seen.add((pid,ticks))
        for flag,code in (('term_attempted','term_errno'),('kill_attempted','kill_errno')):
            need(type(target.get(flag)) is bool and type(target.get(code)) is int
                 and target[code] in (0,3) and (target[flag] or target[code] == 0), 'signal attempt audit differs')
        need(target['term_attempted'] or target['kill_attempted'], 'unattempted target in signal audit')
        terms+=int(target['term_attempted']); kills+=int(target['kill_attempted'])
    need(type(native.get('term_attempts')) is int and native['term_attempts'] == terms
         and type(native.get('kill_attempts')) is int and native['kill_attempts'] == kills
         and value.get('descendant_force_known') is True
         and value.get('descendant_force_used') is bool(terms+kills)
         and value.get('generation_unforced') is (terms+kills == 0), 'force audit differs from actual attempts')
    return terms+kills == 0


def _native_terminal(bundle, task, worker, aggregate, identity):
    files=bundle['files']; raw=files['mobi047-terminal.json']; value=obj(raw,65536)
    exact(value,('schema task_id worker_generation status error app_uid worker_pid display_id display_lease_sha256 '
        'source_commit model_manifest_sha256 runtime_manifest_sha256 last_request_sequence request_in_flight '
        'external_model_used requests_completed runtime_joined exit_code context_checkpoints '
        'minimum_system_available_bytes maximum_child_pss_bytes child_pss_readable memory_samples '
        'dsp_attributed_bytes_measured memory_threshold_is_not_peak_memory_proof automatic_retry automatic_resume '
        'native_action_authorized').split())
    pinned(value)
    need(value['schema']==TERMINAL and value['task_id']==task['task_id']
         and value['worker_generation']==task['worker_generation']
         and type(value['app_uid']) is int and value['app_uid']==10481
         and type(value['worker_pid']) is int and value['worker_pid']==identity['leader_pid']
         and type(value['display_id']) is int and value['display_id']==task['display_id']>1
         and value['display_lease_sha256']==task['display_lease_sha256']
         and type(value['exit_code']) is int and value['exit_code']==worker['exit_code']==aggregate['actual_exit_code']
         and type(value['context_checkpoints']) is int and value['context_checkpoints']==0,
         'native terminal identity/context/exit differs')
    sequence=integer(value['last_request_sequence'],0,64)
    accepted=sum(int(row['accepted']) for row in aggregate['requests'])
    completed=integer(value['requests_completed'],accepted,sequence)
    need(sequence<=len(aggregate['requests']) and type(value['error']) is str and len(value['error'])<=512,
         'native terminal request/status fields differ')
    need((value['status']=='closed' and value['exit_code']==0 and completed==sequence==accepted and value['error']=='')
         or (value['status']=='cancelled' and value['exit_code']==143)
         or (value['status']=='failed' and value['exit_code'] not in (0,143)), 'native terminal outcome differs')
    need(all(value[k] is True for k in ('runtime_joined','memory_threshold_is_not_peak_memory_proof'))
         and all(value[k] is False for k in ('request_in_flight','external_model_used','dsp_attributed_bytes_measured',
                                           'automatic_retry','automatic_resume','native_action_authorized')),
         'native terminal scope differs')
    available=integer(value['minimum_system_available_bytes']); pss=integer(value['maximum_child_pss_bytes'])
    integer(value['memory_samples'],1)
    need(type(value['child_pss_readable']) is bool and (value['child_pss_readable'] or pss==0)
         and (value['status']!='closed' or available>=1610612736), 'native memory scope differs')
    _control_trace(bundle,task,value,raw,identity,sequence,completed,accepted)
    return value


def _control_trace(bundle,task,value,native_raw,identity,sequence,completed,accepted):
    trace=bundle['files']['control.ndjson']
    need(type(trace) is bytes and 0<len(trace)<=1048576 and trace.endswith(b'\n'), 'complete closed trace required')
    lines=trace.splitlines(); need(1<=len(lines)<=66, 'bounded original frame count required')
    frames=[obj(line,4096) for line in lines]
    for frame in frames:
        need(frame.get('schema')==CONTROL and frame.get('task_id')==task['task_id']
             and frame.get('worker_generation')==task['worker_generation'], 'control frame task differs')
    terminal=frames[-1]
    exact(terminal,('schema','op','task_id','worker_generation','status','error','receipt_sha256'))
    need(terminal['op']=='terminal' and terminal['status']==value['status']
         and terminal['error']==value['error'] and terminal['receipt_sha256']==sha(native_raw),
         'original terminal control frame differs')
    done=frames[1:-1] if frames[0].get('op')=='ready' else []
    if frames[0].get('op')=='ready':
        ready=frames[0]
        exact(ready,('schema op task_id worker_generation pid app_uid display_id display_lease_sha256 context_tokens '
            'source_commit model_manifest_sha256 runtime_manifest_sha256 trained_top_k bank batch ubatch '
            'context_checkpoints cache_slots prompt_cache_ram_mib minimum_available_bytes scope_entered').split())
        pinned(ready)
        for key,expected in dict(pid=identity['leader_pid'],app_uid=10481,display_id=task['display_id'],context_tokens=8192,
            trained_top_k=8,bank=256,batch=512,ubatch=128,context_checkpoints=0,cache_slots=8,
            prompt_cache_ram_mib=0,minimum_available_bytes=1610612736).items():
            need(type(ready[key]) is int and ready[key]==expected, 'original ready configuration differs')
        need(ready['display_lease_sha256']==task['display_lease_sha256'] and ready['scope_entered'] is True,
             'native ready display/generation differs')
    else:
        need(len(frames)==1 and sequence==completed==accepted==0, 'request frames lack original ready')
    seen=set()
    for index,frame in enumerate(done):
        exact(frame,('schema op task_id worker_generation request_id request_sequence status receipt_sha256 raw_sha256 prompt_tokens generated_tokens').split())
        request_id=identifier(frame['request_id'])
        need(request_id in bundle['requests'] and request_id not in seen, 'done request not unique'); seen.add(request_id)
        originals=bundle['requests'][request_id]['files']; request=obj(originals['receipt.json'])
        need(frame['op']=='done' and frame['status']=='completed'
             and frame['receipt_sha256']==sha(originals['receipt.json']) and frame['raw_sha256']==sha(originals['raw.txt'])
             and type(frame['request_sequence']) is int and frame['request_sequence']==request['request_sequence']==index+1
             and type(frame['prompt_tokens']) is int and frame['prompt_tokens']==request['total_prompt_tokens']
             and type(frame['generated_tokens']) is int and frame['generated_tokens']==request['generated_tokens'],
             'original done frame differs from native outputs')
    need(len(done)==completed and all(row['request_id'] in seen for row in value_rows(bundle) if row['accepted']),
         'accepted round lacks original done frame')


def value_rows(bundle):
    return obj(bundle['files']['mobi047-task-terminal.json'])['requests']


def verify_cleanup(check, bundle, task_id):
    files=bundle['files']; raw=files['mobi047-task-terminal.json']; value=obj(raw)
    exact(value,BASE | set(('original_pending worker_terminal requests memory_samples process_started process_exit_observed '
        'actual_exit_code cleanup_known native_contract_valid business_completion_verified external_model_used '
        'automatic_retry automatic_restart cross_task_reuse full_ram_peak_measured '
        'finisher_submitted_monotonic_ns finisher_deadline_monotonic_ns').split()))
    cleanup=check['model_cleanup']; worker_id=identifier(bundle['worker_generation'])
    need(bundle['task_id']==task_id and cleanup.get('task_id')==task_id and cleanup.get('generation')==worker_id
         and cleanup.get('receipt_sha256')==sha(raw), 'joint original model cleanup differs')
    task=dict(task_id=task_id,worker_generation=worker_id,logical_task_generation=bundle['logical_task_generation'],
              display_id=integer(value.get('display_id')),display_lease_sha256=value.get('display_lease_sha256'))
    bound=task['display_id']>1
    common(value,'hepta.mobi047.app-task-terminal.v1',task,bound=bound)
    if bound:
        digest(task['display_lease_sha256'])
        need(check.get('display_id')==task['display_id'], 'aggregate migrated from General display')
    _pending(files['mobi047-task-pending.json'],task_id,task['logical_task_generation'])
    ref(value['original_pending'],'files/runs/'+task['logical_task_generation']+'/mobi047-task-pending.json',
        files['mobi047-task-pending.json'])
    for target,source in (('cleanup_known','cleanup_known'),('process_started','process_started'),
                          ('process_exit_observed','process_exit_observed'),('receipt_valid','native_contract_valid')):
        need(type(value[source]) is bool and cleanup.get(target) is value[source], 'General/App cleanup flag differs')
    need(cleanup.get('exit_code')==value['actual_exit_code']
         and all(value[k] is False for k in ('business_completion_verified','external_model_used',
             'automatic_retry','automatic_restart','cross_task_reuse','full_ram_peak_measured')),
         'aggregate exit/evidence scope differs')
    first=integer(value['finisher_submitted_monotonic_ns'],1)
    integer(value['finisher_deadline_monotonic_ns'],first+1,first+44000000000)
    accepted=_aggregate_requests(bundle,task,value)
    worker=_worker_terminal(bundle,task,value,bound)
    if worker is None:
        if value['process_started']:
            need(bound, 'started unknown task has no bound display')
            if value['process_exit_observed']: integer(value['actual_exit_code'],-2147483648,2147483647)
            else: need(value['actual_exit_code'] is None,'unobserved unknown exit has an invented code')
        else:
            need(value['process_exit_observed'] is False and value['actual_exit_code'] is None and accepted==0,
                 'unloaded unknown task cannot claim native requests or exit')
        return dict(original_aggregate_sha256=sha(raw),worker_generation=worker_id,cleanup_known=False,
            process_started=value['process_started'],process_exit_observed=value['process_exit_observed'],
            native_contract_valid=False,original_requests=len(value['requests']),accepted_requests=accepted,
            original_worker_terminal_missing=True,native_terminal_original_bound=False,generation_unforced=False,
            full_ram_peak_measured=False,resolved_device_identity_present_in_native_receipt=False,
            current_phone_absence_verified=False,business_completion_verified=False)
    native=None; unforced=False
    if value['process_started']:
        need(bound and type(value['process_exit_observed']) is bool, 'started task has no bound display')
        if value['process_exit_observed']: integer(value['actual_exit_code'],-2147483648,2147483647)
        else: need(value['actual_exit_code'] is None, 'unobserved exit has an invented code')
        if value['cleanup_known'] or worker['native_terminal_valid']:
            identity=_launch(bundle,task)
            if value['cleanup_known']:
                need(value['process_exit_observed'] is True, 'known started cleanup has no direct exit')
                unforced=_generation_cleanup(worker['generation_cleanup'],identity,bundle,worker,value)
            if worker['native_terminal_valid']:
                need(all(worker[k] is not None for k in ('native_terminal','native_memory','control_trace')),
                     'valid native terminal originals missing')
                native=_native_terminal(bundle,task,worker,value,identity)
    else:
        need(value['process_exit_observed'] is False and value['actual_exit_code'] is None and accepted==0
             and worker['native_terminal_valid'] is False and worker['generation_cleanup'] is None,
             'unloaded task cannot claim a native run/exit')
    if value['native_contract_valid']:
        need(value['cleanup_known'] and value['process_started'] and native is not None
             and native['status']=='closed' and value['actual_exit_code']==0
             and accepted==len(value['requests'])>0 and unforced, 'valid aggregate lacks complete native closure')
    return dict(original_aggregate_sha256=sha(raw),worker_generation=worker_id,
        cleanup_known=value['cleanup_known'],process_started=value['process_started'],
        process_exit_observed=value['process_exit_observed'],native_contract_valid=value['native_contract_valid'],
        original_requests=len(value['requests']),accepted_requests=accepted,generation_unforced=unforced,
        native_terminal_original_bound=native is not None,full_ram_peak_measured=False,
        resolved_device_identity_present_in_native_receipt=False,current_phone_absence_verified=False,
        business_completion_verified=False)


def _aggregate_requests(bundle,task,value):
    rows=value['requests']; need(type(rows) is list and len(rows)<=64, 'bounded aggregate request list required')
    need(len({row.get('request_id') for row in rows})==len(rows)
         and set(bundle['requests'])=={row.get('request_id') for row in rows}, 'aggregate/request originals differ')
    need(type(value['memory_samples']) is list and len(value['memory_samples'])<=4096,
         'bounded original App memory samples required')
    accepted=0; original_task_deadline=None
    for index,row in enumerate(rows):
        exact(row,('request_id','request_sequence','accepted','app_receipt','delivery'))
        request_id=identifier(row['request_id']); request_files=bundle['requests'][request_id]['files']
        need(type(row['request_sequence']) is int and row['request_sequence']==index+1 and type(row['accepted']) is bool,
             'aggregate request sequence/acceptance differs')
        prefix='files/runs/'+task['worker_generation']+'/requests/'+request_id+'/'
        if row['app_receipt'] is not None:
            ref(row['app_receipt'],prefix+'app-receipt.json',request_files['app-receipt.json'])
            app=obj(request_files['app-receipt.json'])
            common(app,'hepta.mobi047.app-request.v1',task)
            need(app['request_id']==request_id and app['request_sequence']==index+1, 'aggregate App request differs')
        else:
            need('app-receipt.json' not in request_files, 'unlisted original App receipt')
        delivery=None
        if row['delivery'] is not None:
            name=row['delivery'].get('path','').rsplit('/',1)[-1]
            need(name in ('app-delivery.json','app-refusal.json'), 'unknown original delivery kind')
            ref(row['delivery'],prefix+name,request_files[name]); delivery=obj(request_files[name])
            common(delivery,'hepta.mobi047.app-request-delivery.v1' if name=='app-delivery.json' else
                   'hepta.mobi047.app-request-refused.v1',task)
            need(delivery.get('request_id')==request_id, 'aggregate delivery request differs')
        else:
            need(not any(name in request_files for name in ('app-delivery.json','app-refusal.json')),
                 'unlisted original delivery')
        if row['accepted']:
            accepted+=1
            need(row['app_receipt'] is not None and delivery is not None
                 and delivery.get('schema')=='hepta.mobi047.app-request-delivery.v1'
                 and delivery['success_admitted'] is True and delivery['model_output_dispatched'] is False
                 and delivery['business_completion_verified'] is False, 'accepted row has no admitted delivery')
        if 'app-pending.json' in request_files:
            pending=obj(request_files['app-pending.json']); deadline=pending.get('original_task_deadline_elapsed_ms')
            integer(deadline,1)
            if original_task_deadline is None: original_task_deadline=deadline
            need(deadline==original_task_deadline, 'request renewed original task deadline')
    return accepted


def _worker_terminal(bundle,task,value,bound):
    files=bundle['files']; prefix='files/runs/'+task['worker_generation']+'/'
    raw=files.get('mobi047-worker-terminal.json')
    if value['worker_terminal'] is None:
        need(value['cleanup_known'] is False and value['native_contract_valid'] is False,
             'missing original worker terminal can only preserve unknown cleanup')
        return None
    need(raw is not None and value['worker_terminal'] is not None, 'original worker terminal required')
    ref(value['worker_terminal'],prefix+'mobi047-worker-terminal.json',raw)
    worker=obj(raw,65536)
    exact(worker,BASE | set(('process_started direct_process_exit_observed exit_code cleanup_known native_terminal_valid '
        'failure native_terminal native_memory control_trace generation_cleanup finisher_submitted_monotonic_ns '
        'finisher_deadline_monotonic_ns automatic_retry external_model_used').split()))
    common(worker,'hepta.mobi047.app-worker-terminal.v1',task,bound=bound)
    need(worker['process_started'] is value['process_started']
         and worker['direct_process_exit_observed'] is value['process_exit_observed']
         and worker['exit_code']==value['actual_exit_code'] and type(worker['cleanup_known']) is bool
         and (not value['cleanup_known'] or worker['cleanup_known'])
         and type(worker['native_terminal_valid']) is bool and worker['automatic_retry'] is False
         and worker['external_model_used'] is False, 'original worker/aggregate cleanup differs')
    for key,name in (('native_terminal','mobi047-terminal.json'),('native_memory','memory.ndjson'),('control_trace','control.ndjson')):
        if worker[key] is not None: ref(worker[key],prefix+name,files[name])
        else: need(name not in files, 'unreferenced native final original')
    return worker
