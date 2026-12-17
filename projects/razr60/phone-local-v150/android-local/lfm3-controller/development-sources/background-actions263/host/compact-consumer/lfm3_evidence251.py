"""Independent original-byte joins for the fixed LFM3 and Qwen General tools branches.

This module reads captured evidence only. It neither grants input authority nor
turns a tool acceptance, model answer or SDK metadata into business completion.
"""
import json
import re
import business_evidence228 as e

FILES = ('system.txt', 'tool-dialogue.txt', 'controller-grammar.gbnf',
         'formatted-prompt.txt', 'tool-sdk-grammar.json',
         'normalized-action.json', 'tool-normalization.json')
OPTIONAL_FILES = ('accepted-effect.json',)
NATIVE_KEYS = frozenset(('schema dialogue_file dialogue_sha256 dialogue_bytes task_id observation_id '
    'owner_sha256 target_sha256 background_generation controller_grammar_sha256 transport_grammar_sha256 '
    'tools_json_sha256 history_entries history_omitted message_count assistant_tool_call_count '
    'tool_result_count enable_thinking parallel_tool_calls generation_prefix_verified input_metadata_unchanged '
    'formatted_prompt_file formatted_prompt_sha256 formatted_prompt_bytes sdk_auto_grammar '
    'sampler_grammar_source').split())
APP_KEYS = frozenset(('schema dialogue_file dialogue_sha256 dialogue_bytes controller_grammar_file '
    'controller_grammar_bytes controller_grammar_sha256 transport_grammar_sha256 tools_json_sha256 '
    'history_entries history_omitted normalization_available normalized_action_file normalized_action_sha256 '
    'normalized_action_bytes normalization_file normalization_sha256 normalization_bytes').split())
SDK_KEYS = frozenset(('file sha256 bytes grammar_type lazy grammar_sha256 grammar_bytes generation_prompt '
    'generation_prompt_sha256 generation_prompt_bytes trigger_count preserved_token_count').split())
RESULT_KEYS = frozenset(('schema task_id owner_sha256 generation target_sha256 source_observation_id '
    'model_run_id action accepted returned_receipt_sha256 finished_elapsed_ms input_action '
    'business_success_verified').split())


def original(records, name, maximum=8388608):
    e.need(type(records) is dict and type(records.get(name)) is bytes
           and 0 < len(records[name]) <= maximum, 'complete LFM3 original required: ' + name)
    return records[name]


def metadata(value, keys, schema):
    e.need(type(value) is dict and set(value) == keys and value['schema'] == schema,
           'exact declared metadata required: ' + schema)
    return value


def file_claim(value, prefix, raw, path, length_key=None):
    e.need(value.get(prefix + '_file') == path
           and value.get(prefix + '_sha256') == e.sha(raw)
           and type(value.get(length_key or prefix + '_bytes')) is int
           and value[length_key or prefix + '_bytes'] == len(raw), 'original file binding differs: ' + path)


def run_directory(path, run):
    suffix = '/files/runs/' + run + '/tool-dialogue.txt'
    e.need(type(path) is str and path in (
        '/data/user/0/org.trillionnium.hepta.local' + suffix,
        '/data/data/org.trillionnium.hepta.local' + suffix), 'actual private same-run path required')
    return path[:-len('tool-dialogue.txt')]


def gbnf_literal(value):
    return '"' + value.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n').replace('\r', '\\r').replace('\t', '\\t') + '"'


def policy_json(value):
    return gbnf_literal(e.stable_json_literal(value))


def policy_field(key, value):
    return policy_json(key) + ' ws ' + gbnf_literal(':') + ' ws ' + value


POLICY_COMMA = ' ws ' + gbnf_literal(',') + ' ws '
POLICY_LITERAL = r'"(?:\\.|[^"\\])*"'


def policy_string(token):
    # A GBNF literal encodes one JSON string literal. Decode both layers.
    value = json.loads(json.loads(token))
    e.need(type(value) is str and '\0' not in value, 'original fixed policy string required')
    value.encode('utf-8', 'strict')
    e.need(policy_json(value) == token, 'noncanonical original policy literal')
    return value


def compact_policy(policy_raw, prompt):
    """Derive fixed bindings from original policy bytes, never normalization claims."""
    e.need(type(policy_raw) is bytes and 0 < len(policy_raw) <= 65536 and b'\0' not in policy_raw
           and type(prompt) is dict, 'complete original compact policy/prompt required')
    policy = policy_raw.decode('utf-8', 'strict')
    # GBNF uses LF; Unicode NEL can be literal node-label data.
    e.need(policy.endswith('\n'), 'complete original policy lines required')
    lines = policy[:-1].split('\n')
    root = re.fullmatch(r'root ::= ws \((click|type|scroll|back|wait|done)(?: \| (?:click|type|scroll|back|wait|done))*\) ws', lines[0])
    e.need(root is not None, 'fixed General policy action alternatives required')
    actions = lines[0][len('root ::= ws ('):-len(') ws')].split(' | ')
    e.need(len(actions) == len(set(actions)), 'duplicate original policy action')
    rules = {}
    for line in lines:
        match = re.fullmatch(r'([a-z][a-z0-9-]*) ::= (.+)', line)
        e.need(match is not None and match[1] not in rules, 'complete unique original policy rule required')
        rules[match[1]] = match[2]
    e.need(all(action in rules for action in actions), 'original action rule missing')
    observation, package = prompt.get('observation_id'), prompt.get('package')
    e.need(type(observation) is str and e.TASK.fullmatch(observation)
           and type(package) is str and re.fullmatch(r'[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+', package),
           'original observation/package prompt binding required')
    fixed_chunks = []
    for key, value in (('observation_id', observation), ('package', package)):
        prefix = policy_field(key, '')
        matches = re.findall(re.escape(prefix) + '(' + POLICY_LITERAL + ')', policy)
        e.need(len(matches) == len(actions) and all(policy_string(token) == value for token in matches),
               'all original policy fixed fields must match the current prompt')
        chunk = POLICY_COMMA + policy_field(key, policy_json(value))
        e.need(policy.count(chunk) == len(actions), 'fixed policy field placement differs')
        fixed_chunks.append(chunk)
    labels, target_ids, directions = {}, {}, {}
    label_start = re.escape(policy_field('node_label', '')) + '(' + POLICY_LITERAL + ')'
    id_part = re.escape(POLICY_COMMA + policy_field('node_id', '')) + '(' + POLICY_LITERAL + ')'
    expected_removed = 0
    for action, prompt_key in (('click', 'allowed_click'), ('type', 'editable_nodes'), ('scroll', None)):
        if action not in actions:
            e.need(action + '-target' not in rules, 'undeclared original target rule')
            continue
        body = rules.get(action + '-target')
        e.need(type(body) is str, 'original action target alternatives missing')
        pattern = r'\(' + label_start + id_part
        if action == 'scroll':
            pattern += re.escape(POLICY_COMMA + policy_field('direction', '')) + r'\((' + POLICY_LITERAL + r'(?: \| ' + POLICY_LITERAL + r')*)\)'
        pattern += r'\)'
        matches = list(re.finditer(pattern, body))
        e.need(matches and ' | '.join(m.group() for m in matches) == body,
               'complete exact original target alternatives required')
        ids = []
        for match in matches:
            label, node = policy_string(match[1]), policy_string(match[2])
            e.need(re.fullmatch(r'n[0-9]{1,5}', node) and node not in ids
                   and (node not in labels or labels[node] == label), 'ambiguous original node/label binding')
            labels[node] = label; ids.append(node)
            if action == 'scroll':
                values = re.findall(POLICY_LITERAL, match[3])
                dirs = [policy_string(token) for token in values]
                e.need(' | '.join(values) == match[3] and len(dirs) == len(set(dirs))
                       and all(d in ('forward','backward','up','down','left','right') for d in dirs),
                       'original per-node scroll directions differ')
                directions[node] = dirs
        target_ids[action] = ids; expected_removed += len(ids)
        if prompt_key:
            values = prompt.get(prompt_key)
            e.need(type(values) is list and all(type(v) is str for v in values)
                   and len(values) == len(set(values)) and set(values) == set(ids),
                   'current prompt target set differs from original policy')
    statuses = []
    if 'done' in actions:
        body = rules.get('status', ''); tokens = re.findall(POLICY_LITERAL, body)
        statuses = [policy_string(token) for token in tokens]
        e.need(tokens and ' | '.join(tokens) == body and len(statuses) == len(set(statuses))
               and set(statuses) <= {'success','partial','failure'}, 'original done-status alternatives differ')
    compact = policy
    for chunk in fixed_chunks:
        compact = compact.replace(chunk, '')
    removed = 0
    for label in set(labels.values()):
        chunk = policy_field('node_label', policy_json(label)) + POLICY_COMMA
        removed += compact.count(chunk); compact = compact.replace(chunk, '')
    e.need(removed == expected_removed and all(policy_json(k) + ' ws ' not in compact
           for k in ('observation_id','package','node_label')), 'compact policy removed unexpected fields')
    return dict(policy=compact, observation_id=observation, package=package, labels=labels,
                actions=actions, targets=target_ids, directions=directions, statuses=statuses)


def normalized_from_policy(raw_text, policy_raw, prompt):
    unused, wire = e.lfm3_xml_action(raw_text, compact=True)
    policy = compact_policy(policy_raw, prompt); action = wire['action']
    e.need(action in policy['actions'], 'wire action is outside the original policy')
    fixed = {key: policy[key] for key in ('observation_id', 'package')}
    if action in ('click','type','scroll'):
        node = wire['node_id']
        e.need(node in policy['targets'].get(action, []), 'wire node is outside its original action domain')
        fixed['node_label'] = policy['labels'][node]
        if action == 'scroll':
            e.need(wire['direction'] in policy['directions'][node], 'wire direction is outside its original node domain')
    elif action == 'back':
        e.need(prompt.get('back_available') is True, 'original current prompt has no Back')
    elif action == 'done':
        e.need(wire['status'] in policy['statuses'], 'wire completion status exceeds original policy')
    return e.compact_normalized_bytes(wire, fixed)


def compact_tools(tools, policy_raw, prompt):
    policy = compact_policy(policy_raw, prompt)
    alternatives = []
    for action in policy['actions']:
        properties = dict(reason=dict(type='string', minLength=1, maxLength=24),
                          action=dict(type='string', const=action))
        required = ['reason', 'action']
        if action in ('click', 'type', 'scroll'):
            ids = (sorted(policy['directions']) if action == 'scroll' else
                   prompt['allowed_click' if action == 'click' else 'editable_nodes'])
            properties['node_id'] = dict(type='string', enum=ids); required.append('node_id')
        if action == 'type':
            properties['text'] = dict(type='string', maxLength=1024); required.append('text')
        elif action == 'scroll':
            directions = sorted({d for values in policy['directions'].values() for d in values})
            properties['direction'] = dict(type='string', enum=directions); required.append('direction')
        elif action == 'wait':
            properties['duration_ms'] = dict(type='integer', minimum=100, maximum=2000)
            required.append('duration_ms')
        elif action == 'done':
            properties['status'] = dict(type='string', enum=sorted(policy['statuses']))
            properties['summary'] = dict(type='string', maxLength=1024)
            required.extend(('status', 'summary'))
        alternatives.append(dict(type='object', properties=properties, required=required,
                                 additionalProperties=False))
    parameters = dict(type='object', properties=dict(decision=dict(type='object', oneOf=alternatives)),
                      required=['decision'], additionalProperties=False)
    expected = [dict(type='function', function=dict(name='hepta_action',
        description='Propose one action for the currently observed owned background App. '
                    'The runtime checks the original policy, current page and user permission '
                    'before any effect. Returned acceptance alone is not business completion.',
        parameters=parameters))]
    e.need(e.same_json(tools, expected), 'v2 tools schema differs from the original compact policy')


def transport_grammar(policy_raw, *, dialect='lfm3_tools', version=1, prompt=None):
    e.need(type(policy_raw) is bytes and 0 < len(policy_raw) <= 65536 and b'\0' not in policy_raw,
           'complete original controller grammar required')
    policy = (compact_policy(policy_raw, prompt)['policy'] if version == 2
              else policy_raw.decode('utf-8', 'strict'))
    literal = lambda text: json.dumps(text, ensure_ascii=False, separators=(',', ':'))
    reason = 'reason-string ::= ' + literal('"') + ' json-char{1,96} ' + literal('"') + '\n'
    compact_reason = reason.replace('{1,96}', '{1,24}')
    whitespace = r'ws ::= [ \t\n\r]{0,8}' + '\n'
    e.need(policy.startswith('root ::= ') and '\nroot ::=' not in policy
           and policy.count(reason) == policy.count(whitespace) == 1, 'original exact compactable grammar required')
    compact = policy.replace(reason, compact_reason).replace(whitespace, 'ws ::= ""\n')
    return ('# ' + e.tools_schema(dialect, '-general-tools.v1', version) + '\nroot ::= ' + literal(e.LFM3_XML_PREFIX.decode()) +
            ' decision ' + literal(e.LFM3_XML_SUFFIX.decode()) + '\ndecision ::= ' +
            compact[len('root ::= '):]).encode('utf-8')


def sdk_grammar(raw, claim, directory, *, dialect='lfm3_tools', version=1):
    s = metadata(e.object_bytes(raw, 1048576), frozenset(
        ('schema grammar_type lazy grammar generation_prompt triggers preserved_tokens').split()),
        e.tools_schema(dialect, '-sdk-tool-grammar.v1', version))
    e.need(type(claim) is dict and set(claim) == SDK_KEYS, 'complete actual SDK grammar metadata required')
    e.need(claim['file'] == directory + 'tool-sdk-grammar.json' and claim['sha256'] == e.sha(raw)
           and type(claim['bytes']) is int and claim['bytes'] == len(raw), 'SDK grammar original differs')
    e.integer(s['grammar_type'], 0, 64)
    e.need(type(s['lazy']) is bool and s['grammar_type'] == claim['grammar_type']
           and type(claim['grammar_type']) is int and s['lazy'] is claim['lazy'], 'SDK grammar type/lazy differs')
    for key in ('grammar', 'generation_prompt'):
        value = s[key]
        e.need(value is None or type(value) is str, 'SDK text must preserve original null/string')
        text = b'' if value is None else value.encode('utf-8', 'strict')
        e.need(b'\0' not in text and type(claim[key + '_bytes']) is int
               and claim[key + '_bytes'] == len(text)
               and claim[key + '_sha256'] == (None if value is None else e.sha(text)), 'SDK original text digest differs')
    e.need(s['generation_prompt'] == claim['generation_prompt'], 'SDK generation prompt differs')
    e.need(type(s['triggers']) is list and len(s['triggers']) <= 4096
           and type(s['preserved_tokens']) is list and len(s['preserved_tokens']) <= 65536,
           'bounded complete SDK trigger/token arrays required')
    for row in s['triggers']:
        e.need(type(row) is dict and set(row) == {'trigger_type', 'value', 'token'}, 'SDK trigger fields differ')
        e.integer(row['trigger_type'], 0, 64); e.integer(row['token'], -(1 << 31), (1 << 31) - 1)
        e.need(row['value'] is None or type(row['value']) is str, 'SDK trigger original value type differs')
        if row['value'] is not None:
            e.need('\0' not in row['value'], 'SDK trigger contains NUL'); row['value'].encode('utf-8', 'strict')
    for token in s['preserved_tokens']:
        e.integer(token, -(1 << 31), (1 << 31) - 1)
    for key, rows in (('trigger_count', s['triggers']), ('preserved_token_count', s['preserved_tokens'])):
        e.need(type(claim[key]) is int and claim[key] == len(rows), 'SDK array count differs')
    return dict(file_sha256=e.sha(raw), grammar_type=s['grammar_type'], lazy=s['lazy'],
                observed_only=True, applied_sampler_grammar='controller_xml_gbnf')


def scope(model, observation, owner, dialogue, binding, *, dialect='lfm3_tools'):
    e.need(model.get('schema') == 'hepta.general-app-model-response.v1'
           and model.get('external_model_used') is False
           and model.get('grammar_schema') == 'hepta.general-app-action.v1'
           and model.get('task_id') == owner.get('task_id') == dialogue['task_id']
           and owner.get('schema') == 'hepta.general-app-task.v1'
           and owner.get('generation') == dialogue['background_generation']
           and owner.get('owner') == dialogue['owner'] == binding['instruction']
           and owner.get('owner_sha256') == dialogue['owner_sha256'] == binding['instruction_sha256']
           and owner.get('runtime_generation') == model.get('runtime_generation')
           and owner.get('model_profile') == model.get('model_profile') == e.TOOLS_DIALECTS[dialect]['profile']
           and owner.get('runtime_config_sha256') == binding['runtime_sha256']
           and owner.get('compute') == binding['compute'] and owner.get('external_model_allowed') is False,
           'actual LFM3 task owner/runtime scope differs')
    e.need(observation.get('schema') == 'hepta.general-app-observation.v1'
           and observation.get('task_id') == dialogue['task_id']
           and observation.get('generation') == dialogue['background_generation']
           and observation.get('observation_id') == model.get('observation_id') == dialogue['observation_id']
           and observation.get('owner_sha256') == dialogue['owner_sha256']
           and observation.get('target_sha256') == dialogue['target_sha256'] == binding['target']['sha256']
           and observation.get('complete') is True and observation.get('display_id', -1) > 1
           and observation.get('physical_input_count') == 0, 'actual LFM3 observation scope differs')
    e.integer(observation.get('started_elapsed_ms'), 1)
    e.integer(observation.get('finished_elapsed_ms'), observation['started_elapsed_ms'])


def _verify_one(app_raw, native_raw, prompt_raw, grammar_raw, raw_text, model, binding, result, originals):
    e.need(type(originals) is dict and set(originals) == {'runs', 'task_files'},
           'declared LFM3 run and task originals required')
    runs, task_files = originals['runs'], originals['task_files']
    run = model['model_run_id']
    e.need(type(runs) is dict and run in runs and type(task_files) is dict, 'current original model run missing')
    records = runs[run]
    e.need(e.same_json(e.object_bytes(original(task_files, 'model-' + run + '.json', 65536)), model),
           'committed task model and supplied native model differ')
    for name, raw in (('app-receipt.json', app_raw), ('native-result.json', native_raw), ('prompt.txt', prompt_raw),
                      ('grammar.gbnf', grammar_raw), ('raw-text.txt', raw_text)):
        e.need(original(records, name) == raw, 'native argument and run original differ: ' + name)
    app, native = e.object_bytes(app_raw), e.object_bytes(native_raw)
    dialect = e.tools_dialect(app, native, model)
    e.need(dialect is not None, 'one explicitly declared SDK tools dialect required')
    version = e.tools_version(dialect, app, native, model)
    a = metadata(app.get(dialect), APP_KEYS, e.tools_schema(dialect, '-tools.request-binding.v1', version))
    n = metadata(native.get(dialect), NATIVE_KEYS, e.tools_schema(dialect, '-tools.native-template.v1', version))
    d = e.lfm3_dialogue(original(records, 'tool-dialogue.txt', 65536), dialect=dialect, version=version)
    directory = run_directory(a['dialogue_file'], run)
    norm_raw = original(records, 'tool-normalization.json', 65536)
    normalization = metadata(e.object_bytes(norm_raw, 65536), e.tools_normalization_keys(version),
                             e.tools_schema(dialect, '-tools.normalization.v1', version))
    e.need(e.same_json(normalization, model.get(dialect)), 'App normalization original differs from committed model')
    normalized = e.model_action_bytes(model)
    e.need(original(records, 'normalized-action.json', 16384) == normalized
           and a['normalization_available'] is True, 'exact normalized decision original required')
    owner = e.object_bytes(original(task_files, 'task-owner.json'))
    observation = e.object_bytes(original(task_files, 'observation-' + model['observation_id'] + '.json'))
    scope(model, observation, owner, d, binding, dialect=dialect)
    prompt = e.object_bytes(prompt_raw, 10000)
    e.need(prompt.get('owner') == d['owner'] and prompt.get('observation_id') == d['observation_id']
           and prompt.get('package') == binding['target']['package'], 'original current observation prompt differs')
    policy_raw = original(records, 'controller-grammar.gbnf', 65536)
    system_raw = original(records, 'system.txt', 4096)
    if version == 2:
        e.need(raw_text == model['raw'].encode('utf-8'), 'v2 model and original native wire differ')
        compact_tools(d['tools'], policy_raw, prompt)
        e.need(normalized_from_policy(raw_text, policy_raw, prompt) == normalized,
               'normalization must be independently restored from original policy and current prompt')
    e.need(transport_grammar(policy_raw, dialect=dialect, version=version, prompt=prompt) == grammar_raw
           and d['controller_grammar_sha256'] == e.sha(policy_raw) == model['grammar_sha256']
           and d['transport_grammar_sha256'] == e.sha(grammar_raw)
           and d['prompt_sha256'] == e.sha(prompt_raw)
           and d['system_sha256'] == e.sha(system_raw) == native.get('input_sha256', {}).get('system'),
           'original policy/format-only transport/current prompt/system chain differs')
    for key in ('task_id', 'observation_id', 'owner_sha256', 'target_sha256', 'background_generation',
                'controller_grammar_sha256', 'transport_grammar_sha256', 'tools_json_sha256'):
        e.need(n[key] == d[key] == normalization[key], 'native/dialogue/normalization scope differs: ' + key)
    for key in ('controller_grammar_sha256', 'transport_grammar_sha256', 'tools_json_sha256'):
        e.need(a[key] == d[key], 'App declared input binding differs: ' + key)
    for key in ('history_entries', 'history_omitted'):
        e.need(type(a[key]) is int and type(n[key]) is int and a[key] == n[key] == d[key], 'history count differs')
    for key in ('message_count', 'assistant_tool_call_count', 'tool_result_count'):
        e.need(type(n[key]) is int and n[key] == d[key], 'actual SDK message count differs')
    dialogue_raw = records['tool-dialogue.txt']
    file_claim(a, 'dialogue', dialogue_raw, directory + 'tool-dialogue.txt')
    file_claim(n, 'dialogue', dialogue_raw, directory + 'tool-dialogue.txt')
    e.need(normalization['dialogue_sha256'] == e.sha(dialogue_raw), 'normalization dialogue digest differs')
    file_claim(a, 'controller_grammar', policy_raw, directory + 'controller-grammar.gbnf')
    file_claim(a, 'normalized_action', normalized, directory + 'normalized-action.json')
    file_claim(a, 'normalization', norm_raw, directory + 'tool-normalization.json')
    formatted = original(records, 'formatted-prompt.txt', 1048576)
    formatted.decode('utf-8', 'strict')
    file_claim(n, 'formatted_prompt', formatted, directory + 'formatted-prompt.txt')
    e.need(b'\0' not in formatted and formatted.endswith(e.TOOLS_DIALECTS[dialect]['prefix'])
           and native.get('formatted_prompt_sha256') == e.sha(formatted)
           and n['enable_thinking'] is False and n['parallel_tool_calls'] is False
           and n['generation_prefix_verified'] is True and n['input_metadata_unchanged'] is True
           and n['sampler_grammar_source'] == 'controller_xml_gbnf', 'actual SDK template/non-thinking/sampler binding differs')
    sdk = sdk_grammar(original(records, 'tool-sdk-grammar.json', 1048576), n['sdk_auto_grammar'], directory, dialect=dialect, version=version)
    checked = dict(schema=e.tools_schema(dialect, '-independent-tools-check.v1', version), transport_grammar_sha256=e.sha(grammar_raw),
                controller_grammar_sha256=e.sha(policy_raw), dialogue_sha256=e.sha(dialogue_raw),
                normalized_action_sha256=e.sha(normalized), exact_original_decision_bytes_verified=True,
                native_raw_preserved=True, formatted_prompt_sha256=e.sha(formatted), sdk_template=sdk,
                phone_operations=0, business_success_claimed=False)
    return checked, d, owner, observation


def accepted_effect(model, records, task_files, owner, observation, terminal_step, terminal_available):
    """Read the actual returned effect. Its absence never invents an acceptance."""
    raw = records.get('accepted-effect.json')
    if terminal_available:
        if terminal_step is not None:
            e.need(terminal_step.get('observation_id') == model['observation_id']
                   and terminal_step.get('grammar_sha256') == model['grammar_sha256'],
                   'original accepted step loses its model/policy observation')
        recorded = None if terminal_step is None else terminal_step.get('effect')
        e.need(recorded is None or type(recorded) is dict, 'complete original step effect required')
        claimed_accepted = type(recorded) is dict and recorded.get('accepted') is True
        e.need((raw is not None) == claimed_accepted, 'terminal step and accepted-effect original differ')
        if raw is None:
            return None
    else:
        # The only live consumer is the ordinary first-input confirmation. Every
        # earlier proposal must be a returned wait, never an inferred acceptance.
        e.need(e.model_action(model)['action'] == 'wait' and raw is not None,
               'live first-input review needs each prior original accepted wait')
        recorded = None
    effect = e.object_bytes(raw, 196608)
    if recorded is not None:
        e.need(e.same_json(effect, recorded), 'returned effect and terminal step differ')
    action = e.model_action(model)
    kind = action['action']; input_action = kind in ('click', 'type', 'scroll', 'back')
    e.need(effect.get('accepted') is True and effect.get('action') == kind and 'error' not in effect,
           'only actual returned accepted effects may enter history')
    if input_action:
        e.need(terminal_available and effect.get('schema') == 'hepta.general-app-action-attempt.v1'
               and effect.get('task_id') == owner['task_id'] and effect.get('generation') == owner['generation']
               and effect.get('owner_sha256') == owner['owner_sha256']
               and effect.get('target_sha256') == observation['target_sha256']
               and effect.get('model_run_id') == model['model_run_id']
               and effect.get('observation_id') == model['observation_id']
               and effect.get('display_id') == observation['display_id'] > 1
               and effect.get('dispatch_attempted') is True and effect.get('physical_input') is False,
               'accepted history input loses its original task/window scope')
        attempt = effect.get('attempt_id')
        e.need(type(attempt) is str and e.UUID.fullmatch(attempt), 'accepted original attempt identity required')
        e.need(original(task_files, 'attempt-' + attempt + '.result.json', 196608) == raw,
               'accepted input effect differs from original returned attempt bytes')
        if kind in ('click', 'type', 'scroll'):
            e.need(effect.get('node_id') == action['node_id'], 'accepted effect node differs from model')
        if kind == 'type':
            text = action['text'].encode('utf-8')
            e.need(effect.get('text_sha256') == e.sha(text)
                   and type(effect.get('text_utf8_bytes')) is int and effect['text_utf8_bytes'] == len(text),
                   'accepted effect text differs from model')
    else:
        e.need(kind in ('wait', 'done') and effect.get('phone_input') is False, 'non-input effect differs')
    finished = effect.get('finished_elapsed_ms')
    if finished is not None:
        e.integer(finished, observation['finished_elapsed_ms'])
    dialect = e.tools_dialect(model)
    e.need(dialect is not None, 'accepted effect must retain its original tools dialect')
    projection = dict(schema=e.tools_schema(dialect, '-accepted-tool-result.v1', e.tools_version(dialect, model)), task_id=owner['task_id'],
        owner_sha256=owner['owner_sha256'], generation=owner['generation'],
        target_sha256=observation['target_sha256'], source_observation_id=model['observation_id'],
        model_run_id=model['model_run_id'], action=kind, accepted=True,
        returned_receipt_sha256=e.sha(raw), finished_elapsed_ms=finished,
        input_action=input_action, business_success_verified=False)
    return dict(model=model, normalized=e.model_action_bytes(model),
                wire=e.model_wire_action_bytes(model), projection=projection)


def check_suffix(dialogue, accepted):
    included, omitted = dialogue['history_entries'], dialogue['history_omitted']
    e.need(included + omitted == len(accepted) and (not accepted or included > 0),
           'declared history count does not cover actual earlier accepted results')
    suffix = accepted[len(accepted) - included:] if included else []
    e.need(len(dialogue['history']) == len(suffix), 'history suffix length differs')
    for entry, actual in zip(dialogue['history'], suffix):
        model = actual['model']
        e.need(entry['model_run_id'] == model['model_run_id']
               and entry['observation_id'] == model['observation_id']
               and entry['arguments_json'].encode('utf-8') == b'{"decision":' + actual['wire'] + b'}'
               and actual['projection']['schema'] == dialogue['schema'].replace('-general-tools.', '-accepted-tool-result.')
               and set(entry['result']) == RESULT_KEYS
               and e.same_json(entry['result'], actual['projection']),
               'history is not the contiguous original accepted call/result suffix')
    return dict(included=included, omitted=omitted, actual_prior_accepted=len(accepted),
                contiguous_suffix_verified=True, original_effect_bytes_hashed=True,
                model_proposal_is_not_tool_result=True)


def verify(app_raw, native_raw, prompt_raw, grammar_raw, raw_text, model, binding, result, originals):
    checked, dialogue, owner, current_observation = _verify_one(
        app_raw, native_raw, prompt_raw, grammar_raw, raw_text, model, binding, result, originals)
    task_files, runs = originals['task_files'], originals['runs']
    terminal_raw = task_files.get('RESULT.json')
    steps = {}
    if terminal_raw is not None:
        terminal = e.object_bytes(terminal_raw)
        e.need(terminal.get('schema') == 'hepta.general-app-task-terminal.v1'
               and terminal.get('task_id') == owner['task_id'] and terminal.get('generation') == owner['generation']
               and type(terminal.get('steps')) is list and len(terminal['steps']) <= 20,
               'original terminal steps for this task required')
        last_step = 0
        for row in terminal['steps']:
            e.need(type(row) is dict, 'original terminal step must be an object')
            ordinal = e.integer(row.get('step'), last_step + 1, 20); last_step = ordinal
            if row.get('stale_action_discarded') is True:
                e.need(row.get('phone_input') is False and 'model_run_id' not in row, 'stale step cannot imply a call')
                continue
            mid = row.get('model_run_id')
            e.need(type(mid) is str and e.TASK.fullmatch(mid) and mid not in steps,
                   'unique original step/model relation required')
            steps[mid] = row
    previous = []
    for name, raw in task_files.items():
        match = re.fullmatch(r'model-([0-9a-f]{32})\.json', name)
        if not match or match[1] == model['model_run_id']:
            continue
        prior = e.object_bytes(raw, 65536)
        e.need(prior.get('model_run_id') == match[1] and prior.get('task_id') == owner['task_id'],
               'task model namespace differs')
        ob = e.object_bytes(original(task_files, 'observation-' + str(prior.get('observation_id')) + '.json'))
        start = e.integer(ob.get('started_elapsed_ms'), 1)
        e.need(start != current_observation['started_elapsed_ms'], 'ambiguous observation chronology')
        if start < current_observation['started_elapsed_ms']:
            e.need(e.integer(ob.get('finished_elapsed_ms'), start) <= current_observation['started_elapsed_ms'],
                   'prior model observation overlaps the current observation')
            previous.append((start, prior, ob))
    previous.sort(key=lambda row: row[0])
    e.need(len(previous) <= 19 and len({row[0] for row in previous}) == len(previous),
           'bounded unique original model chronology required')
    accepted = []; previous_step = 0
    for unused, prior, ob in previous:
        mid = prior['model_run_id']
        e.need(mid in runs, 'prior original native model run missing')
        records = runs[mid]
        args = tuple(original(records, key) for key in
                     ('app-receipt.json', 'native-result.json', 'prompt.txt', 'grammar.gbnf', 'raw-text.txt'))
        prior_check, prior_dialogue, prior_owner, prior_ob = _verify_one(
            *args, prior, binding, result, originals)
        check_suffix(prior_dialogue, accepted)
        e._native_request_execution(*args, prior, binding, result,
                                   sampler_grammar_sha256=prior_check['transport_grammar_sha256'])
        step = steps.get(mid)
        if step is not None:
            e.need(step['step'] > previous_step, 'terminal step order differs from actual model observations')
            previous_step = step['step']
        effect = accepted_effect(prior, records, task_files, prior_owner, prior_ob, step, terminal_raw is not None)
        if effect is not None:
            e.need(effect['projection']['action'] != 'done', 'a completed task cannot supply a later model request')
            finished = effect['projection']['finished_elapsed_ms']
            e.need(finished is None or finished <= current_observation['started_elapsed_ms'],
                   'a later effect cannot become earlier history')
            accepted.append(effect)
    current_step = steps.get(model['model_run_id'])
    if current_step is not None:
        e.need(current_step['step'] > previous_step, 'current model step precedes accepted history')
    current_effect = None
    if terminal_raw is not None:
        current_effect = accepted_effect(model, runs[model['model_run_id']], task_files, owner,
                                         current_observation, current_step, True)
    checked['accepted_history'] = check_suffix(dialogue, accepted)
    checked['prior_native_requests_independently_bound'] = len(previous)
    checked['terminal_steps_available'] = terminal_raw is not None
    checked['current_accepted_effect_original_bound'] = current_effect is not None
    return checked
