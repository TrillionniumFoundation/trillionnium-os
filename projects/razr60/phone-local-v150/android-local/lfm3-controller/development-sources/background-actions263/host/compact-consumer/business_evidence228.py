"""Strict offline consumer for one General App task. No phone/OS mutation.

This consumer cross-checks captured originals. It grants no Android authority and
cannot infer current absence from missing exported files.
"""
import base64
import hashlib
import json
import re
import business_cases228 as cases
import vlm_evidence262 as vlm

TASK = re.compile(r'[0-9a-f]{32}')
HASH = re.compile(r'[0-9a-f]{64}')
UUID = re.compile(r'[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}')
AGENT = 'files/general-app.active.v1.json'
LEGACY_AGENT = 'files/explicit-agent.active.v1.json'
MODE = 'shared_prefs/general-app-ui-v1.xml'
READONLY = 'files/explicit-readonly.active.v2.json'
CHOICE = 'files/general-app-choice.v1.json'
RUNTIME = 'files/model/runtime-config.json'
START_LABEL = '开始任务'
STOP_LABEL = '停止'
RECOVER_LABEL = '清理上一次通用任务'
MODE_LABEL = '通用任务 · 本机模型操作所选工作资料应用'
CHOOSE_LABEL = '选择本次通用任务应用'
SELECTED_LABEL = '本次应用：Moto笔记（更改）'
CATALOGUE_LABEL = 'Moto笔记 · 工作资料 10 · com.motorola.stylus'

CASE_NOTES = 'notes-save-reopen'
CASE_LARK = 'lark-readonly-navigation'
LARK_LABELS = ('飞书', 'Lark', 'Feishu')
NAVIGATION_LABELS = frozenset(('消息', '工作台', '云文档', '日历', '通讯录', '邮箱', '会议',
                              'Messenger', 'Messages', 'Workplace', 'Docs', 'Calendar',
                              'Contacts', 'Mail', 'Meetings'))

def lark_instruction():
    return ('只读取已选的工作资料飞书当前页面可见的导航栏目名称。只允许打开、等待、结束。'
            '如果当前页面要求登录，只报告需要登录并停止；'
            '否则在最终 summary 中仅输出一个 JSON 字符串数组，数组成员是当前页面原样可见的导航栏目名称。')

def validate_case(value):
    return cases.validate_case(value)

def configured_label(preference_value, expected_package):
    actual, selected = selection(preference_value['selection_wire'])
    need(actual['package'] == expected_package, 'selection package changed')
    if selected['kind'] == 'profile-v1':
        return {'com.motorola.stylus':'Moto笔记','ctrip.android.view':'携程','com.xiaomi.shop':'小米商城'}[expected_package]
    choice = Wire(selected['choice_wire']); choice.ascii()
    for n in (4, 8, 4): choice.number(n)
    choice.ascii(); choice.number(4); choice.ascii(); choice.ascii(); choice.number(8)
    size = choice.number(2); raw = choice.raw[choice.pos:]
    need(len(raw) == size and 0 < len(raw) <= 1200, 'complete current catalogue label required')
    label=raw.decode('utf-8','strict')
    need(0 < len(label) <= 80 and not any(x in label for x in ('\0','\r','\n')), 'current label unsupported encoding')
    return label

def selected_label(label):
    need(type(label) is str and 0 < len(label) <= 80 and not any(x in label for x in ('\0','\r','\n')), 'exact current label required')
    return '本次应用：' + label + '（更改）'

def chooser_control(label):
    # Opens only the Hepta catalogue. This label never authorizes a business App.
    return (label == CHOOSE_LABEL or type(label) is str and
            re.fullmatch(r'本次应用：[^\r\n\x00]{1,80}（更改）', label) is not None)

def catalogue_control(label, expected_package):
    labels = ('Moto笔记',) if expected_package == 'com.motorola.stylus' else LARK_LABELS
    need(expected_package in ('com.motorola.stylus', 'com.ss.android.lark'), 'unsupported setup target')
    return label in tuple(name + ' · 工作资料 10 · ' + expected_package for name in labels)


def need(value, message):
    if not value:
        raise ValueError(message)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def pairs(rows):
    result = {}
    for key, value in rows:
        need(key not in result, 'duplicate JSON key')
        result[key] = value
    return result


def object_bytes(raw, maximum=8388608):
    need(type(raw) is bytes and 0 < len(raw) <= maximum and b'\0' not in raw,
         'bounded nonempty original JSON required')
    value = json.loads(raw.decode('utf-8'), object_pairs_hook=pairs,
                       parse_constant=lambda unused: need(False, 'nonfinite JSON number'))
    need(type(value) is dict, 'JSON object required')
    return value


def integer(value, low=0, high=(1 << 63) - 1):
    need(type(value) is int and low <= value <= high, 'bounded exact JSON integer required')
    return value


def hash_value(value):
    need(type(value) is str and HASH.fullmatch(value), 'exact SHA256 required')
    return value


LFM3_TOOLS_PROFILE = 'lfm3-1.7b-qad-q4_0'
QWEN35_TOOLS_PROFILE = 'qwen3.5-4b-q4_0'
# These are two fixed producer dialects, never inferred from XML text or model
# size. The original plain-JSON catalogue selector remains a separate path.
TOOLS_DIALECTS = {
    'lfm3_tools': dict(profile=LFM3_TOOLS_PROFILE, tag='hepta.lfm3',
        magic=b'HEPTA_LFM3_TOOLS_V1\n',
        prefix=b'<|im_start|>assistant\n<think></think>', originals='lfm3_originals'),
    'qwen35_tools': dict(profile=QWEN35_TOOLS_PROFILE, tag='hepta.qwen35',
        magic=b'HEPTA_QWEN35_TOOLS_V1\n',
        prefix=b'<|im_start|>assistant\n<think>\n\n</think>\n\n', originals='qwen35_originals'),
}


def tools_dialect(*values):
    need(all(type(value) is dict for value in values), 'original metadata objects required')
    present = {key for value in values for key in TOOLS_DIALECTS if key in value}
    need(len(present) <= 1, 'LFM3 and Qwen tools declarations cannot be mixed')
    return next(iter(present), None)


def tools_schema(dialect, suffix, version=1):
    need(dialect in TOOLS_DIALECTS, 'one fixed declared tools dialect required')
    need(type(version) is int and version in (1, 2)
         and (version == 1 or dialect == 'qwen35_tools') and suffix.endswith('.v1'),
         'one fixed declared tools version required')
    return TOOLS_DIALECTS[dialect]['tag'] + suffix[:-1] + str(version)


def tools_version(dialect, *values):
    """Select a version only from exact typed metadata, never from generated XML."""
    need(dialect in TOOLS_DIALECTS and values, 'declared tools metadata required')
    schemas = {tools_schema(dialect, suffix, version): version
               for version in ((1, 2) if dialect == 'qwen35_tools' else (1,))
               for suffix in ('-tools.request-binding.v1', '-tools.native-template.v1',
                              '-tools.normalization.v1')}
    versions = set()
    for value in values:
        need(type(value) is dict and type(value.get(dialect)) is dict
             and value[dialect].get('schema') in schemas, 'unknown or missing tools metadata schema')
        versions.add(schemas[value[dialect]['schema']])
    need(len(versions) == 1, 'tools metadata versions cannot be mixed')
    return next(iter(versions))

LFM3_XML_PREFIX = b'<tool_call>\n<function=hepta_action>\n<parameter=decision>\n'
LFM3_XML_SUFFIX = b'\n</parameter>\n</function>\n</tool_call>'
LFM3_NORMALIZATION_SCHEMA = 'hepta.lfm3-tools.normalization.v1'
LFM3_NORMALIZATION_KEYS = frozenset(('schema task_id observation_id model_run_id owner_sha256 '
    'target_sha256 background_generation controller_grammar_sha256 transport_grammar_sha256 '
    'dialogue_sha256 tools_json_sha256 raw_xml_sha256 raw_xml_bytes normalized_action_sha256 '
    'normalized_action_bytes function_name parse_strategy assistant_content '
    'assistant_reasoning_content arguments').split())
QWEN35_V2_NORMALIZATION_KEYS = LFM3_NORMALIZATION_KEYS | {
    'wire_arguments', 'restored_fields', 'binding_source'}


def tools_normalization_keys(version):
    need(type(version) is int and version in (1, 2), 'fixed normalization version required')
    return LFM3_NORMALIZATION_KEYS if version == 1 else QWEN35_V2_NORMALIZATION_KEYS


def stable_json_literal(value):
    """The v2 producer's explicit Unicode quoting, independent of JSONObject."""
    need(type(value) is str, 'literal string required')
    value.encode('utf-8', 'strict')
    short = {'"': '\\"', '\\': '\\\\', '\b': '\\b', '\f': '\\f',
             '\n': '\\n', '\r': '\\r', '\t': '\\t'}
    return '"' + ''.join(short[c] if c in short else
        ('\\u%04x' % ord(c) if ord(c) < 32 or c in '\u2028\u2029' else c) for c in value) + '"'


def compact_normalized_bytes(wire, fixed):
    """Serialize a claimed/independently reconstructed v2 normalization exactly.

    This function grants no authority. _verify_one must separately reconstruct
    fixed from the original controller grammar and current prompt before a
    request or accepted history can pass the independent evidence check.
    """
    kind = wire['action']; node = kind in ('click', 'type', 'scroll')
    need(type(fixed) is dict and set(fixed) ==
         ({'observation_id', 'package', 'node_label'} if node else {'observation_id', 'package'}),
         'exact restored fields required')
    action = dict(reason=wire['reason'], action=kind,
                  observation_id=fixed['observation_id'], package=fixed['package'])
    if node:
        action.update(node_label=fixed['node_label'], node_id=wire['node_id'])
    for key in {'click': (), 'type': ('text',), 'scroll': ('direction',),
                'back': (), 'wait': ('duration_ms',), 'done': ('status', 'summary')}[kind]:
        action[key] = wire[key]
    def scalar(value):
        need(type(value) in (str, int), 'normalization scalar type differs')
        return stable_json_literal(value) if type(value) is str else str(value)
    raw = ('{' + ','.join(stable_json_literal(k) + ':' + scalar(v)
                          for k, v in action.items()) + '}').encode('utf-8')
    # Keep all existing full General action validation mandatory.
    lfm3_xml_action(LFM3_XML_PREFIX + raw + LFM3_XML_SUFFIX)
    return raw


def same_json(left, right):
    """JSON equality that cannot equate booleans with integers."""
    if type(left) is not type(right):
        return False
    if type(left) is dict:
        return left.keys() == right.keys() and all(same_json(left[k], right[k]) for k in left)
    if type(left) is list:
        return len(left) == len(right) and all(same_json(a, b) for a, b in zip(left, right))
    return left == right


def lfm3_xml_action(raw, *, compact=False):
    """Read one declared XML envelope. Preserve its exact JSON substring.

    XML-looking text inside a JSON string stays data. Extra calls, prose,
    parameters, thinking blocks and duplicate JSON keys are rejected.
    """
    need(type(raw) is bytes and 0 < len(raw) <= 16384 and b'\0' not in raw,
         'complete bounded original LFM3 XML required')
    need(raw.startswith(LFM3_XML_PREFIX) and raw.endswith(LFM3_XML_SUFFIX),
         'one exact non-thinking hepta_action/decision envelope required')
    decision = raw[len(LFM3_XML_PREFIX):-len(LFM3_XML_SUFFIX)]
    action = object_bytes(decision, 16384)
    need(decision.startswith(b'{') and decision.endswith(b'}'), 'exact decision object substring required')
    json.dumps(action, ensure_ascii=False).encode('utf-8', 'strict')
    kind = action.get('action')
    fields = {'click': {'node_id', 'node_label'}, 'type': {'node_id', 'node_label', 'text'},
              'scroll': {'node_id', 'node_label', 'direction'}, 'back': set(),
              'wait': {'duration_ms'}, 'done': {'status', 'summary'}}
    if compact:
        fields = {k: v - {'node_label'} for k, v in fields.items()}
    base = {'reason', 'action'} if compact else {'reason', 'action', 'observation_id', 'package'}
    need(type(kind) is str and kind in fields
         and set(action) == base | fields[kind],
         'one exact flat General action required')
    need(type(action['reason']) is str and 1 <= len(action['reason']) <= 24,
         'original compact reason required')
    need(compact or type(action['observation_id']) is str and TASK.fullmatch(action['observation_id'])
         and type(action['package']) is str
         and re.fullmatch(r'[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+', action['package']),
         'original compact reason/current observation/package required')
    need(all(type(v) in (str, int) and not (type(v) is str and '\0' in v) for v in action.values()),
         'flat action scalar types differ')
    if 'node_id' in action:
        need(type(action['node_id']) is str and re.fullmatch(r'n[0-9]{1,5}', action['node_id'])
             and (compact or type(action['node_label']) is str
             and list(action).index('node_label') < list(action).index('node_id')), 'original node label/id pair required')
    if kind == 'type':
        need(type(action['text']) is str and len(action['text']) <= 1024
             and len(action['text'].encode('utf-8')) <= 4096, 'General text exceeds original bound')
    elif kind == 'scroll':
        need(action['direction'] in ('forward', 'backward', 'up', 'down', 'left', 'right'), 'scroll direction differs')
    elif kind == 'wait':
        integer(action['duration_ms'], 100, 2000)
    elif kind == 'done':
        need(action['status'] in ('success', 'partial', 'failure') and type(action['summary']) is str
             and 1 <= len(action['summary']) <= 1024, 'bounded General done result required')
    return decision, action


def model_action_bytes(model):
    """Native XML remains native XML; declared normalization is independently checked."""
    need(type(model) is dict and type(model.get('raw')) is str, 'original model response required')
    raw = model['raw'].encode('utf-8', 'strict')
    dialect = tools_dialect(model)
    if dialect is None:
        object_bytes(raw, 16384)
        return raw
    meta = model[dialect]
    version = tools_version(dialect, model)
    need(type(meta) is dict and set(meta) == tools_normalization_keys(version)
         and meta['schema'] == tools_schema(dialect, '-tools.normalization.v1', version),
         'exact declared tools normalization metadata required')
    need(model.get('model_profile') == TOOLS_DIALECTS[dialect]['profile']
         and model.get('grammar_schema') == 'hepta.general-app-action.v1', 'pinned General tools branch required')
    decision, action = lfm3_xml_action(raw, compact=version == 2)
    if version == 2:
        wire = action
        need(type(meta['arguments']) is dict and set(meta['arguments']) == {'decision'}
             and type(meta['arguments']['decision']) is dict
             and same_json(meta['wire_arguments'], {'decision': wire})
             and meta['binding_source'] == 'same_immutable_controller_policy',
             'compact wire/claimed normalization metadata differs')
        restored = ['observation_id', 'package'] + (['node_label'] if 'node_id' in wire else [])
        need(meta['restored_fields'] == restored, 'restored field declaration differs')
        claimed = meta['arguments']['decision']
        need(all(k in claimed for k in restored), 'claimed fixed binding fields missing')
        decision = compact_normalized_bytes(wire, {k: claimed[k] for k in restored})
        action = object_bytes(decision, 16384)
    for key in ('task_id', 'observation_id', 'model_run_id'):
        need(type(meta[key]) is str and TASK.fullmatch(meta[key]) and meta[key] == model.get(key),
             'LFM3 normalization scope differs: ' + key)
    need(type(meta['background_generation']) is str and UUID.fullmatch(meta['background_generation']),
         'background generation required')
    for key in ('owner_sha256', 'target_sha256', 'controller_grammar_sha256',
                'transport_grammar_sha256', 'dialogue_sha256', 'tools_json_sha256'):
        hash_value(meta[key])
    need(meta['controller_grammar_sha256'] == model.get('grammar_sha256')
         and action.get('observation_id') == model.get('observation_id'), 'policy/current observation differs')
    need(meta['function_name'] == 'hepta_action'
         and meta['parse_strategy'] == ('sdk_non_thinking_xml_decision' if version == 1
                                      else 'qwen35_compact_same_policy_xml_decision')
         and meta['assistant_content'] == meta['assistant_reasoning_content'] == '',
         'undeclared reasoning or parse strategy')
    need(type(meta['raw_xml_bytes']) is int and meta['raw_xml_bytes'] == len(raw)
         and meta['raw_xml_sha256'] == sha(raw)
         and type(meta['normalized_action_bytes']) is int and meta['normalized_action_bytes'] == len(decision)
         and meta['normalized_action_sha256'] == sha(decision)
         and same_json(meta['arguments'], {'decision': action}), 'XML, exact decision bytes or arguments differ')
    return decision


def model_action(model):
    return object_bytes(model_action_bytes(model), 16384)


def model_wire_action_bytes(model):
    dialect = tools_dialect(model)
    need(dialect is not None, 'declared original tool response required')
    model_action_bytes(model)
    return lfm3_xml_action(model['raw'].encode('utf-8'),
                           compact=tools_version(dialect, model) == 2)[0]


def lfm3_dialogue(raw, *, dialect='lfm3_tools', version=1):
    """Parse the original structural SDK input; it grants no action authority."""
    need(dialect in TOOLS_DIALECTS, 'one fixed declared dialogue dialect required')
    schema = tools_schema(dialect, '-general-tools.v1', version)
    magic = TOOLS_DIALECTS[dialect]['magic'] if version == 1 else b'HEPTA_QWEN35_TOOLS_V2\n'
    need(type(raw) is bytes and 0 < len(raw) <= 65536 and b'\0' not in raw
         and raw.startswith(magic), 'bounded original LFM3 dialogue wire required')
    raw.decode('utf-8', 'strict'); position = len(magic)

    def field():
        nonlocal position
        colon = raw.find(b':', position)
        need(colon >= position and colon - position <= 5, 'bounded dialogue field count required')
        count = raw[position:colon]
        need(re.fullmatch(rb'0|[1-9][0-9]*', count) is not None, 'canonical dialogue byte count required')
        start = colon + 1; stop = start + int(count)
        need(stop < len(raw) and raw[stop:stop + 1] == b'\n', 'complete field and LF required')
        value = raw[start:stop]; position = stop + 1
        return value.decode('utf-8', 'strict')

    names = ('schema task_id observation_id owner_sha256 target_sha256 background_generation '
             'controller_grammar_sha256 transport_grammar_sha256 prompt_sha256 system_sha256 '
             'tools_json owner history_omitted history_entries').split()
    row = {key: field() for key in names}
    need(row['schema'] == schema, 'dialogue schema differs')
    for key in ('task_id', 'observation_id'):
        need(TASK.fullmatch(row[key]), 'dialogue task/observation identity malformed')
    need(UUID.fullmatch(row['background_generation']), 'background generation malformed')
    for key in ('owner_sha256', 'target_sha256', 'controller_grammar_sha256',
                'transport_grammar_sha256', 'prompt_sha256', 'system_sha256'):
        hash_value(row[key])
    need(0 < len(row['owner'].encode('utf-8')) <= 1600
         and sha(row['owner'].encode('utf-8')) == row['owner_sha256'], 'exact original owner instruction required')
    for key in ('history_omitted', 'history_entries'):
        need(re.fullmatch(r'0|[1-9][0-9]*', row[key]), 'canonical history count required')
        row[key] = int(row[key])
    integer(row['history_entries'], 0, 8); integer(row['history_omitted'], 0, 20)
    need(row['history_entries'] + row['history_omitted'] <= 20, 'history exceeds original task rounds')
    need(0 < len(row['tools_json'].encode('utf-8')) <= 24576, 'bounded original SDK tools JSON required')
    tools = json.loads(row['tools_json'], object_pairs_hook=pairs,
                       parse_constant=lambda unused: need(False, 'nonfinite tool schema number'))
    need(type(tools) is list and len(tools) == 1 and type(tools[0]) is dict
         and tools[0].get('type') == 'function', 'one actual function schema required')
    function = tools[0].get('function')
    need(type(function) is dict and function.get('name') == 'hepta_action', 'unexpected function')
    parameters = function.get('parameters')
    need(type(parameters) is dict and parameters.get('type') == 'object'
         and parameters.get('required') == ['decision']
         and type(parameters.get('properties')) is dict and set(parameters['properties']) == {'decision'}
         and type(parameters['properties']['decision']) is dict
         and parameters['properties']['decision'].get('type') == 'object', 'one required decision object required')
    row['tools'] = tools; row['tools_json_sha256'] = sha(row['tools_json'].encode('utf-8'))
    history_bytes = 0; entries = []
    for unused in range(row['history_entries']):
        entry = {key: field() for key in ('model_run_id', 'observation_id', 'arguments_json',
                                         'assistant_content', 'assistant_reasoning_content', 'result_json')}
        history_bytes += sum(len(value.encode('utf-8')) for value in entry.values())
        need(TASK.fullmatch(entry['model_run_id']) and TASK.fullmatch(entry['observation_id']),
             'original history request/observation identities required')
        need(entry['assistant_content'] == entry['assistant_reasoning_content'] == '',
             'non-thinking history cannot fabricate content/reasoning')
        entry['arguments'] = object_bytes(entry['arguments_json'].encode('utf-8'), 16384)
        need(set(entry['arguments']) == {'decision'} and type(entry['arguments']['decision']) is dict,
             'complete original hepta_action decision required')
        entry['result'] = object_bytes(entry['result_json'].encode('utf-8'), 4096)
        entries.append(entry)
    need(history_bytes <= 6144 and raw[position:] == b'END\n', 'history bound or dialogue trailing bytes differ')
    need(len({x['model_run_id'] for x in entries}) == len(entries), 'duplicate history request')
    row['history'] = entries
    row['message_count'] = 2 if not entries else 3 + 2 * len(entries)
    row['assistant_tool_call_count'] = len(entries)
    row['tool_result_count'] = 0 if not entries else len(entries) + 1
    return row


class Wire:
    def __init__(self, value):
        need(type(value) is str and 0 < len(value) <= 16384 and
             re.fullmatch(r'[A-Za-z0-9_-]+', value) and len(value) % 4 != 1,
             'canonical unpadded URL-safe wire required')
        self.raw = base64.b64decode(value + '=' * (-len(value) % 4), altchars=b'-_', validate=True)
        need(base64.urlsafe_b64encode(self.raw).rstrip(b'=').decode() == value, 'noncanonical wire')
        self.pos = 0

    def number(self, length):
        need(self.pos + length <= len(self.raw), 'truncated wire')
        value = int.from_bytes(self.raw[self.pos:self.pos + length], 'big', signed=True)
        self.pos += length
        return value

    def ascii(self):
        # All accepted target/scope fields are ASCII by the actual production
        # type. We do not invent a general modified-UTF catalogue decoder.
        length = self.number(2)
        need(0 <= length <= 8192 and self.pos + length <= len(self.raw), 'truncated wire string')
        value = self.raw[self.pos:self.pos + length].decode('ascii')
        self.pos += length
        need('\0' not in value, 'NUL wire field')
        return value

    def end(self):
        need(self.pos == len(self.raw), 'wire trailing bytes')


def target(wire):
    w = Wire(wire)
    schema=w.ascii()
    need(schema in ('hepta.profile-target.v1','hepta.explicit-profile-target.v2'), 'unknown installation domain refused')
    user, serial, parent, kind = w.number(4), w.number(8), w.number(4), w.ascii()
    uid, pkg, component, version = w.number(4), w.ascii(), w.ascii(), w.number(8)
    need(user == 10 and serial >= 0 and parent == 0 and kind == 'android.os.usertype.profile.MANAGED'
         and uid // 100000 == user and 10000 <= uid % 100000 < 90000,
         'explicit managed installation identity differs')
    need(re.fullmatch(r'[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+', pkg)
         and component.startswith(pkg + '/') and
         re.fullmatch(r'[A-Za-z_$][A-Za-z0-9_.$]*', component[len(pkg) + 1:]) and version > 0,
         'explicit package/launcher/version malformed')
    count = w.number(4)
    need(1 <= count <= 32, 'APK set bound')
    apks = []
    for unused in range(count):
        key, digest = w.ascii(), hash_value(w.ascii())
        need(key == 'base' or re.fullmatch(r'split:[A-Za-z0-9_.-]{1,128}', key), 'APK key malformed')
        apks.append((key, digest))
    need(apks == sorted(set(apks)) and len({k for k, v in apks}) == count and
         'base' in dict(apks), 'APK set not canonical')
    count = w.number(4)
    need(1 <= count <= 4, 'signer set bound')
    signers = [hash_value(w.ascii()) for unused in range(count)]
    need(signers == sorted(set(signers)), 'signer set not canonical')
    w.end()
    if schema == 'hepta.profile-target.v1':
        need(pkg in ('com.motorola.stylus','ctrip.android.view','com.xiaomi.shop'), 'compiled profile target differs')
        if pkg == 'com.motorola.stylus':
            need(serial == 10 and dict(apks) == {'base':'0e1a52a937c04ec8df380bff3750ce4b345fa0d8d33683e5ae8aa08e70e94017'}, 'pinned Moto Notes installation differs')
    need(not pkg.startswith('org.trillionnium.hepta'), 'Hepta is not a General App business target')
    return dict(schema=schema, user=user, serial=serial, parent=parent, uid=uid, package=pkg,
                component=component, version=version, apks=dict(apks), signers=signers,
                sha256=sha(w.raw), wire=wire)


def selection(wire):
    selected=Wire(wire)
    need(selected.ascii() == 'hepta.general-app-target.v1', 'General App selection domain differs')
    kind,target_wire,choice_wire=selected.ascii(),selected.ascii(),selected.ascii()
    selected.end(); actual=target(target_wire)
    if kind == 'profile-v1':
        need(actual['schema'] == 'hepta.profile-target.v1' and choice_wire == '', 'known selection cannot adopt another target domain')
        protocol=4
    else:
        need(kind == 'explicit-v2' and actual['schema'] == 'hepta.explicit-profile-target.v2', 'additional selection domain differs')
        choice=Wire(choice_wire)
        need(choice.ascii() == 'hepta.explicit-profile-choice.v2', 'additional catalogue schema differs')
        need([choice.number(4),choice.number(8),choice.number(4),choice.ascii(),choice.number(4),choice.ascii(),choice.ascii(),choice.number(8)] ==
             [actual['user'],actual['serial'],actual['parent'],'android.os.usertype.profile.MANAGED',actual['uid'],actual['package'],actual['component'],actual['version']],
             'additional catalogue and installation differ')
        label_bytes=choice.number(2)
        need(1 <= label_bytes <= 1200 and choice.pos+label_bytes == len(choice.raw), 'additional catalogue label is incomplete')
        protocol=5
    return actual,dict(wire=wire,kind=kind,target_wire=target_wire,choice_wire=choice_wire,protocol=protocol,sha256=sha(selected.raw))


def preference(raw, expected_package, expected_user=10):
    value=object_bytes(raw,49152)
    need(set(value)=={'schema','selection_wire','target_sha256'} and value['schema']=='hepta.general-app-preference.v1',
         'exact General App saved selection required')
    actual,selected=selection(value['selection_wire'])
    need(actual['sha256']==value['target_sha256'] and actual['package']==expected_package and actual['user']==expected_user,
         'saved selection targets another installed App/user')
    return value,actual


def mode(raw):
    # Absent preferences use the actual production default true. A present file
    # must explicitly contain one boolean enabled=true; no private write occurs.
    if raw is None: return dict(enabled=True,source='production_default')
    from xml.etree import ElementTree as ET
    need(type(raw) is bytes and len(raw)<=32768 and b'<!DOCTYPE' not in raw and b'<!ENTITY' not in raw,'bounded plain mode preferences required')
    root=ET.fromstring(raw);need(root.tag=='map','mode preferences root differs')
    rows=[n for n in root if n.get('name')=='enabled']
    need(len(rows)==1 and rows[0].tag=='boolean' and rows[0].get('value')=='true','ordinary General App mode must be enabled')
    return dict(enabled=True,source='saved_preference')


def runtime(raw, expected_compute, expected_profile):
    value = object_bytes(raw, 65536)
    need(expected_compute == 'npu' and value == cases.runtime(expected_profile),
         'exact218 case-bound ordinary model/runtime configuration required')
    return value


def journal(raw, binding):
    j = object_bytes(raw, 196608)
    keys = {'schema', 'capability', 'task_id', 'generation', 'owner_uid', 'boot_count',
            'created_elapsed_ms', 'expires_elapsed_ms', 'choice_wire', 'target_wire', 'target_sha256',
            'scope_wire', 'scope_sha256', 'state', 'spawn_attempted', 'launch_attempted', 'display_id',
            'last_response', 'retained_nonce_sha256', 'owner_instruction', 'owner_sha256', 'intent_sha256',
            'authorization_sha256', 'model_begin_attempted', 'model_cleanup'}
    need(set(j) == keys and j['schema'] == 'hepta.general-app-session.v1' and
         j['capability'] == 'selected_owned_app_agent.v1', 'new task journal domain differs')
    need(type(j['task_id']) is str and TASK.fullmatch(j['task_id']) and
         type(j['generation']) is str and UUID.fullmatch(j['generation']), 'task/generation malformed')
    need(j['owner_uid'] == 10481 and type(j['owner_uid']) is int and
         j['owner_instruction'] == binding['instruction'] and
         j['owner_sha256'] == binding['instruction_sha256'] and
         j['choice_wire'] == binding['selection_wire'] and
         j['target_wire'] == binding['target']['wire'] and
         j['target_sha256'] == binding['target']['sha256'], 'journal differs from ordinary Start binding')
    for key in ('retained_nonce_sha256', 'intent_sha256', 'authorization_sha256', 'scope_sha256'):
        hash_value(j[key])
    created, expires = integer(j['created_elapsed_ms']), integer(j['expires_elapsed_ms'])
    need(expires - created == 300000, 'original 300-second General App lease must not be renewed')
    integer(j['boot_count']); integer(j['display_id'], -1, (1 << 31) - 1)
    need(j['display_id'] == -1 or j['display_id'] > 1, 'physical/unknown display refused')
    for key in ('spawn_attempted', 'launch_attempted', 'model_begin_attempted'):
        need(type(j[key]) is bool, 'journal boolean type differs')
    need(not j['launch_attempted'] or j['spawn_attempted'] and j['display_id'] > 1, 'launch order differs')
    need(j['state'] in ('RESERVED', 'STARTING', 'ACTIVE', 'CLOSING', 'CLEANUP_UNKNOWN', 'RELEASED'),
         'unknown journal state')
    s = Wire(j['scope_wire'])
    need(s.ascii() == 'hepta.public-own-group.scope.v1', 'scope schema differs')
    need([s.ascii() for unused in range(4)] ==
         [j['task_id'], j['owner_sha256'], j['generation'], j['target_sha256']], 'scope task identity differs')
    need([s.number(4) for unused in range(3)] == [10481, 10, j['boot_count']] and
         [s.number(8) for unused in range(2)] == [created, expires], 'scope lifetime/user differs')
    s.end(); need(sha(s.raw) == j['scope_sha256'], 'scope digest differs')
    response = j['last_response']
    need(response is None or type(response) is dict, 'invalid journal response')
    if response is not None:
        need(response.get('version') == selection(j['choice_wire'])[1]['protocol'] and type(response.get('version')) is int and
             response.get('generation') == j['generation'] and
             response.get('profile_target_wire') == j['target_wire'] and
             response.get('display_scope_sha256') == j['scope_sha256'] and
             (j['display_id'] == -1 or response.get('display_id') == j['display_id']),
             'journal root response crosses domains')
    fixed = {k: j[k] for k in ('task_id', 'generation', 'owner_uid', 'boot_count', 'created_elapsed_ms',
             'expires_elapsed_ms', 'choice_wire', 'target_wire', 'target_sha256', 'scope_wire',
             'scope_sha256', 'owner_instruction', 'owner_sha256', 'intent_sha256', 'authorization_sha256',
             'retained_nonce_sha256')}
    if binding.get('task_binding'):
        need(fixed == binding['task_binding'], 'original task binding replaced')
    return j, fixed


def result_identity(value, schema, lease):
    need(value.get('schema') == schema and value.get('task_id') == lease['task_id'] and
         value.get('generation') == lease['generation'], 'task result identity/schema differs')
    if 'target_sha256' in value:
        need(value['target_sha256'] == lease['target_sha256'], 'result target differs')
    if 'scope_sha256' in value:
        need(value['scope_sha256'] == lease['scope_sha256'], 'result scope differs')


def terminal(files, binding):
    """files maps task-relative names to original bytes; returns no phone proof."""
    need('RESULT.json' in files, 'complete new terminal is missing')
    result = object_bytes(files['RESULT.json'])
    archived = files.get('final-journal.json')
    lease_raw = archived or binding.get('last_journal_bytes')
    need(type(lease_raw) is bytes, 'original bound journal or final archive required')
    lease, fixed = journal(lease_raw, binding)
    result_identity(result, 'hepta.general-app-task-terminal.v1', lease)
    need(result.get('owner_sha256') == binding['instruction_sha256'] and
         result.get('model_profile') == binding['expected_profile'] and
         result.get('external_model_used') is False and
         type(result.get('physical_input_count')) is int and result['physical_input_count'] == 0,
         'terminal original instruction/local model/physical input flags differ')
    rounds = integer(result.get('model_rounds'), 0, 20)
    attempts = integer(result.get('action_attempts'), 0, 20)
    need(type(result.get('cleanup_known')) is bool and type(result.get('goal_verified')) is bool,
         'terminal status type differs')
    need(type(result.get('steps')) is list and len(result['steps']) <= 20,
         'terminal step count differs')
    need(result.get('max_model_rounds')==20 and result.get('lease_ttl_ms')==300000 and type(result.get('goal_verified')) is bool
         and type(result.get('model_reported_complete')) is bool and type(result.get('cancellation_worker_drained')) is bool
         and type(result.get('cancellation_worker_failed')) is bool, 'General App terminal bounds/status differ')
    resource = object_bytes(files['RESOURCE-RESULT.json'])
    close = object_bytes(files['DISPLAY-CLOSE.json'])
    result_identity(resource, 'hepta.general-app-resource-terminal.v1', lease)
    result_identity(close, 'hepta.general-app-display-close.v1', lease)
    need(resource.get('cleanup_known') == result['cleanup_known'] and
         resource.get('business_goal_verified') == result['goal_verified'] and
         resource.get('action_attempts') == attempts and
         resource.get('cancellation_worker_drained') == result['cancellation_worker_drained'] and
         resource.get('model_cleanup') == result.get('model_cleanup') and
         resource.get('physical_input_count') == 0 and
         close.get('model_cleanup_still_required') is True, 'resource/task terminal disagreement')
    need('broker-output.txt' in files and sha(files['broker-output.txt']) == resource.get('broker_output_sha256'),
         'broker original output digest differs')
    model_cleanup = result.get('model_cleanup')
    need(type(model_cleanup) is dict and model_cleanup.get('task_id') == lease['task_id'] and
         type(model_cleanup.get('cleanup_known')) is bool, 'model task cleanup identity differs')
    if result['cleanup_known']:
        need(result['cancellation_worker_drained'] is True, 'cancel work has not drained')
        need(archived is not None and lease['state'] == 'RELEASED' and
             resource.get('display_cleanup_known') is True and resource.get('broker_exit_observed') is True and
             close.get('display_cleanup_known') is True and close.get('broker_exit_observed') is True and
             model_cleanup['cleanup_known'] is True and lease.get('model_cleanup') == model_cleanup,
             'joint known cleanup proof incomplete')
    vlm.validate_observations(files, binding)
    observations, models, claims, outcomes = {}, {}, {}, {}
    for name, raw in files.items():
        if binding.get('expected_profile') == vlm.PROFILE and re.fullmatch(r'observation-[0-9a-f]{32}\.png', name):
            continue
        if name.startswith('observation-'):
            ident = name[len('observation-'):-5]
            need(TASK.fullmatch(ident) and name.endswith('.json'), 'observation filename malformed')
            ob = object_bytes(raw)
            result_identity(ob, 'hepta.general-app-observation.v1', lease)
            need(ob.get('observation_id') == ident and ob.get('complete') is True and
                 (ob.get('image_captured') is False or binding.get('expected_profile') == vlm.PROFILE and ob.get('image_captured') is True) and ob.get('owner_sha256') == lease['owner_sha256'] and
                 ob.get('authorization_sha256') == lease['authorization_sha256'] and
                 ob.get('target_sha256') == lease['target_sha256'] and
                 ob.get('display_id') == lease['display_id'] > 1,
                 'current complete owned observation differs')
            observations[ident] = (raw, ob)
        elif name.startswith('model-'):
            ident = name[len('model-'):-5]
            need(TASK.fullmatch(ident) and name.endswith('.json'), 'model filename malformed')
            m = object_bytes(raw, 65536)
            need(m.get('schema') == 'hepta.general-app-model-response.v1' and
                 m.get('task_id') == lease['task_id'] and m.get('model_run_id') == ident and
                 m.get('runtime_generation') == result.get('runtime_generation') and
                 m.get('grammar_schema') == 'hepta.general-app-action.v1' and
                 m.get('external_model_used') is False, 'model response binding differs')
            integer(m.get('prompt_utf8_bytes'), 1, 10000)
            hash_value(m.get('grammar_sha256')); hash_value(m.get('prompt_sha256'))
            models[ident] = m
        elif name.startswith('attempt-'):
            match = re.fullmatch(r'attempt-([0-9a-f-]{36})\.(claim|result)\.json', name)
            need(match and UUID.fullmatch(match[1]), 'action attempt filename malformed')
            a = object_bytes(raw)
            result_identity(a, 'hepta.general-app-action-attempt.v1', lease)
            need(a.get('attempt_id') == match[1] and a.get('owner_sha256') == lease['owner_sha256'] and
                 a.get('authorization_sha256') == lease['authorization_sha256'] and
                 a.get('physical_input') is False and a.get('display_id') == lease['display_id'] > 1 and
                 type(a.get('dispatch_attempted')) is bool and
                 (a.get('accepted') is None or type(a.get('accepted')) is bool),
                 'action attempt ownership/status differs')
            (claims if match[2] == 'claim' else outcomes)[match[1]] = a
    need(len(models) == rounds, 'saved committed model count differs')
    for mid, m in models.items():
        need(m.get('observation_id') in observations, 'model planning observation missing')
    need(set(outcomes) <= set(claims), 'outcome lacks original claim')
    dispatch_count = 0
    for aid, a in outcomes.items():
        c = claims[aid]
        immutable = set(c) - {'dispatch_attempted', 'accepted', 'error', 'finished_elapsed_ms'}
        need(all(c[k] == a.get(k) for k in immutable) and c['dispatch_attempted'] is False and
             c['accepted'] is None, 'action receipt changes original claim identity')
        need(a.get('model_run_id') in models and a.get('observation_id') in observations and
             a.get('fresh_observation_id') in observations, 'action model/fresh observations missing')
        dispatch_count += int(a['dispatch_attempted'])
    need(dispatch_count == attempts, 'dispatch attempts differ from complete actual action results')
    need(set(claims) == set(outcomes), 'unresolved action claim; input outcome remains unknown')
    last_id = result.get('last_observation_id')
    proof = result.get('result_proof')
    if last_id is not None:
        need(last_id in observations, 'last observation original missing')
        raw, ob = observations[last_id]
        need(sha(raw) == result.get('last_observation_sha256') and proof == ob.get('goal_proof') and
             type(proof) is dict and proof.get('schema') in ('hepta.general-app-result-evidence.v1','hepta.general-notes-saved-reopened-ax.v1','hepta.general-app-product-result.v1') and type(proof.get('verified')) is bool
             and proof.get('model_report_is_proof') is False and proof.get('verified') == ob.get('goal_verified'),
             'last observation/result proof digest differs')
    else:
        need(result.get('last_observation_sha256') is None and proof is None, 'null observation proof differs')
    owner_raw = files.get('task-owner.json')
    if rounds > 0:
        need(owner_raw is not None, 'committed model requires original task owner record')
    if owner_raw is not None:
        owner = object_bytes(owner_raw)
        result_identity(owner, 'hepta.general-app-task.v1', lease)
        need(owner.get('owner') == binding['instruction'] and owner.get('owner_sha256') == lease['owner_sha256'] and
             owner.get('target_wire') == lease['target_wire'] and owner.get('intent_sha256') == lease['intent_sha256'] and
             owner.get('runtime_generation') == result.get('runtime_generation') and
             owner.get('runtime_config_sha256') == binding['runtime_sha256'] and
             owner.get('model_profile') == result['model_profile'] and owner.get('compute') == binding['compute'] and
             owner.get('external_model_allowed') is False, 'task-owner/model configuration binding differs')
    # Generic runtime deliberately does not invent a universal business verifier.
    # A separate Notes-specific reader below checks the requested reopen sequence.
    validate_case(binding)
    notes = notes_reopen_check(observations,models,outcomes,result,binding,files) if binding['case_id'] == CASE_NOTES else None
    readonly = smoke_check(observations,models,outcomes,result,binding) if binding['case_id'] == cases.SMOKE else None
    product = product_check(observations,result,binding) if binding['case_id'] == cases.SHOPPING else None
    return dict(schema='hepta.general-app.offline-terminal-check.v1', task_id=lease['task_id'],
                generation=lease['generation'], display_id=lease['display_id'],
                terminal_consistent=True, app_goal_verified=result['goal_verified'],
                app_cleanup_known=result['cleanup_known'], model_reported_complete=result['model_reported_complete'],
                cancellation_worker_drained=result['cancellation_worker_drained'], independent_notes_check=notes,
                independent_readonly_check=readonly, independent_product_check=product, case_id=binding['case_id'], model_rounds=rounds,
                action_attempts=attempts, observations=len(observations),
                first_observation_id=min(observations, key=lambda k: observations[k][1]['started_elapsed_ms'])
                if observations else None, last_observation_id=last_id,
                model_run_ids=sorted(models), model_cleanup=model_cleanup,
                current_phone_absence_verified=False, phone_operations=0,
                error=result.get('error'))


def _native_request_execution(app_raw, native_raw, prompt_raw, grammar_raw, raw_text, model, binding, result,
                              *, sampler_grammar_sha256=None):
    app, native = object_bytes(app_raw), object_bytes(native_raw)
    task, run = result['task_id'], model['model_run_id']
    need(app.get('schema') == 'hepta.local-model.task-request.v1' and app.get('task_id') == task and
         app.get('run_id') == run and app.get('runtime_generation_id') == model['runtime_generation'] and
         app.get('model_profile') == binding['expected_profile'] and
         app.get('compute_requested') == binding['compute'] and
         app.get('runtime_configuration_sha256') == binding['runtime_sha256'], 'actual engine binding differs')
    for key in ('request_committed', 'inference_completed', 'native_result_binding_valid',
                'runtime_device_selection_valid', 'grammar_binding_valid', 'native_context_budget_valid'):
        need(app.get(key) is True, 'actual committed model request missing: ' + key)
    need(app.get('fallback_allowed') is False and app.get('image_sent_to_model') is False and
         app.get('native_receipt') == native, 'app/native original differs')
    need(native.get('schema') == 'hepta.geniex-task-request.result.v1' and
         native.get('request_id') == run and native.get('task_id') == task and
         native.get('worker_generation') == result['model_cleanup']['generation'] and
         native.get('worker_generation') == app.get('worker_generation') and
         native.get('model_profile') == binding['expected_profile'] and
         native.get('compute_requested') == binding['compute'] and
         native.get('automatic_cpu_fallback') is False and native.get('device_warning', 'missing') is None and
         native.get('generation_complete') is True and integer(native.get('n_gpu_layers_create'), -1) != 0,
         'native task/hardware request evidence differs')
    device = native.get('device_resolved')
    need(device == 'HTP0' if binding['compute'] == 'npu' else device == 'GPUOpenCL', 'resolved device differs')
    sampler_sha = model['grammar_sha256'] if sampler_grammar_sha256 is None else hash_value(sampler_grammar_sha256)
    need(sha(prompt_raw) == model['prompt_sha256'] == native.get('input_sha256', {}).get('prompt') and
         len(prompt_raw) == model['prompt_utf8_bytes'] and
         sha(grammar_raw) == sampler_sha == native.get('input_sha256', {}).get('grammar'),
         'native exact prompt/grammar differs')
    # The qualified LocalModelEngine and GeneralAppSession forward raw UTF-8
    # without trimming or JSON reserialization. Verify that exact output chain.
    need(type(raw_text) is bytes and 0 <= len(raw_text) <= 16384,
         'complete bounded original native output required')
    output_sha = sha(raw_text)
    need(native.get('raw_text_truncated') is False and native.get('raw_text_utf8') is True
         and type(native.get('raw_text_bytes')) is int and native['raw_text_bytes'] == len(raw_text)
         and native.get('raw_text_sha256') == output_sha and app.get('raw_text_sha256_read') == output_sha,
         'native/App original output bytes or digest differ')
    need(type(model.get('raw')) is str and model['raw'].encode('utf-8', 'strict') == raw_text,
         'committed General model text differs from the actual native UTF-8 output')
    return dict(run_id=run, task_id=task, worker_generation=native['worker_generation'],
                raw_text_sha256=output_sha, raw_text_utf8_bytes=len(raw_text),
                native_output_text_binding_verified=True, output_text_normalization='none; exact UTF-8 bytes',
                resolved_device=device, compute=binding['compute'], model_profile=binding['expected_profile'],
                requested_layer_setting=native['n_gpu_layers_create'], actual_offloaded_layer_count=None,
                prompt_utf8_bytes=len(prompt_raw),
                prompt_tokens_exact=native.get('prompt_budget', {}).get('prompt_tokens_exact'),
                total_prompt_tokens=native.get('profile', {}).get('total_prompt_tokens'),
                prefill_tokens=native.get('profile', {}).get('prompt_tokens'),
                native_profile=native.get('profile'),
                native_elapsed_ms=native.get('elapsed_ms'), app_elapsed_ms=app.get('elapsed_ms'),
                native_software_receipt_binding_verified=True,
                independent_hardware_measurement_claimed=False)


# The selector keeps the original exact JSON path. Only a fully declared
# General tools request may join the separate controller and sampler grammars.
def native_hardware_request(app_raw,native_raw,prompt_raw,grammar_raw,raw_text,model,binding,result,*,
                            lfm3_originals=None,qwen35_originals=None):
    app, native = object_bytes(app_raw), object_bytes(native_raw)
    dialect = tools_dialect(app, native, model)
    supplied = {'lfm3_tools': lfm3_originals, 'qwen35_tools': qwen35_originals}
    extra = None
    if dialect is not None or any(value is not None for value in supplied.values()):
        need(dialect is not None and all(dialect in value for value in (app, native, model))
             and supplied[dialect] is not None
             and all(value is None for key, value in supplied.items() if key != dialect)
             and binding.get('expected_profile') == TOOLS_DIALECTS[dialect]['profile']
             and model.get('grammar_schema') == 'hepta.general-app-action.v1',
             'complete explicitly declared same-profile General tools originals required')
        import lfm3_evidence251 as tools_evidence
        extra = tools_evidence.verify(app_raw,native_raw,prompt_raw,grammar_raw,raw_text,
                                      model,binding,result,supplied[dialect])
    out = _native_request_execution(app_raw,native_raw,prompt_raw,grammar_raw,raw_text,model,binding,result,
                                   sampler_grammar_sha256=None if extra is None else extra['transport_grammar_sha256'])
    if extra is not None:
        out[dialect] = extra
        out.update(decoded_action_is_separate=True,
                   output_text_normalization='none; exact native XML UTF-8 bytes retained')
    return out


def native_request(app_raw,native_raw,prompt_raw,grammar_raw,raw_text,model,binding,result,*,
                   mobi_originals=None,lfm3_originals=None,qwen35_originals=None,vlm_originals=None):
    import mobi047_evidence248 as mobi
    if binding.get('expected_profile') == vlm.PROFILE:
        need(mobi_originals is None and lfm3_originals is None and qwen35_originals is None
             and type(vlm_originals) is dict and set(vlm_originals) == {'pack', 'task_files'},
             'visual request needs only its original typed resident bundle')
        pack = vlm_originals['pack']; files = pack['files']
        need((app_raw,native_raw,prompt_raw,grammar_raw,raw_text) == tuple(files[name] for name in
             ('app-receipt.json','native-result.json','prompt.txt','decision.gbnf','raw.txt')),
             'visual transport arguments differ from exact original bundle')
        return vlm.verify_request(pack,model,binding,result,vlm_originals['task_files'])
    need(vlm_originals is None, 'visual bundle cannot authorize a text/Mobi request')
    if mobi_originals is not None:
        need(lfm3_originals is None and qwen35_originals is None
             and tools_dialect(object_bytes(app_raw), object_bytes(native_raw), model) is None,
             'Mobi and SDK tools transports cannot be mixed')
        return mobi.verify_request(app_raw,native_raw,prompt_raw,grammar_raw,raw_text,model,binding,result,
                                   mobi_originals=mobi_originals)
    need(binding.get('expected_profile') != mobi.PROFILE,'Mobi request needs original nested evidence')
    return native_hardware_request(app_raw,native_raw,prompt_raw,grammar_raw,raw_text,model,binding,result,
                                   lfm3_originals=lfm3_originals,qwen35_originals=qwen35_originals)


def notes_instruction(title, body):
    return cases.notes_instruction(title, body)


def notes_reopen_check(observations, models, outcomes, result, binding, files):
    """Independent original-AX/action reader. It does not execute or delete a note."""
    wanted = binding['test_note']; title, body = wanted['title'], wanted['body']
    need(binding['instruction'] == notes_instruction(title, body), 'business instruction and exact test data differ')
    prefix = 'com.motorola.stylus:id/'
    ordered = sorted(outcomes.values(), key=lambda a: a.get('finished_elapsed_ms', -1))
    stages = {}; confirmations = 0; reasons = []

    def nodes(ob):
        values = ob.get('nodes')
        need(type(values) is list and 0 < len(values) <= 512, 'complete bounded AX nodes missing')
        by_id = {n['id']: n for n in values}
        need(len(by_id) == len(values), 'AX node id not unique')
        return by_id

    def descendant(by_id, node, ancestor):
        parent = node.get('parent'); seen = set()
        while parent and parent not in seen and len(seen) < 32:
            if parent == ancestor['id']:
                return True
            seen.add(parent); parent = by_id.get(parent, {}).get('parent')
        return False

    def current_row(by_id, row):
        if row.get('resource') != prefix + 'note_item_content' or row.get('clickable') is not True:
            return False
        title_nodes = [n for n in by_id.values() if n.get('resource') == prefix + 'note_title' and
                       n.get('visible') is True and descendant(by_id, n, row)]
        all_same = [n for n in by_id.values() if n.get('resource') == prefix + 'note_title' and
                    n.get('visible') is True and n.get('text') == title]
        return len(title_nodes) == len(all_same) == 1 and title_nodes[0]['text'] == title

    for action in ordered:
        if action.get('accepted') is not True or action.get('dispatch_attempted') is not True:
            continue
        confirmations += int(action.get('requires_human_confirmation') is True)
        model = models[action['model_run_id']]
        command = model_action(model)
        need(command.get('action') == action['action'] and command.get('package') == 'com.motorola.stylus'
             and command.get('observation_id') == action['observation_id'], 'actual model/action association differs')
        fresh = observations[action['fresh_observation_id']][1]; by_id = nodes(fresh)
        need(fresh['graph_sha256'] == action['graph_sha256'] and fresh['display_id'] == action['display_id'] > 1,
             'accepted action does not bind its fresh owned graph')
        node = by_id.get(action.get('node_id'), {})
        semantics = fresh.get('notes_semantics', {})
        need(semantics.get('owner_sha256') == binding['instruction_sha256'] and
             semantics.get('target_sha256') == binding['target']['sha256'] and
             semantics.get('graph_sha256') == fresh['graph_sha256'], 'Notes semantics lose original owner/graph')
        roles = {r['node_id']: r for r in semantics.get('bindings', [])}
        role = roles.get(action.get('node_id'), {}).get('role')
        if command['action'] in ('click', 'type', 'scroll'):
            need(command.get('node_id') == action.get('node_id'), 'model-selected AX node differs')
        if command['action'] == 'click' and role == 'create_note' and node.get('resource') == prefix + 'fab' and semantics.get('home') is True:
            stages.setdefault('create', action)
        elif command['action'] == 'type' and 'create' in stages and role in ('title_value', 'body_value'):
            value = title if role == 'title_value' else body
            if command.get('text') == value and node.get('editable') is True and node.get('password') is False:
                need(action.get('text_sha256') == sha(value.encode()) and action.get('text_utf8_bytes') == len(value.encode()),
                     'actual model text and action digest differ')
                stages['title_type' if role == 'title_value' else 'body_type'] = action
        elif command['action'] == 'back' and 'title_type' in stages and 'body_type' in stages and semantics.get('editor') is True:
            if action.get('input_route') == 'general_app_back_v6':
                rpc = object_bytes(files['back-rpc-' + action['attempt_id'] + '.json'])
                root = action.get('root_back_receipt'); request = rpc.get('request', {})
                need(rpc.get('actual_root_peer_uid') == 0 and rpc.get('response') == root and rpc.get('replay_allowed') is False,
                     'scoped system Back lacks the actual root socket receipt')
                need(request.get('version') == 6 and request.get('op') == 'general_app_back' and
                     request.get('attempt_id') == action['attempt_id'] and request.get('owner_sha256') == binding['instruction_sha256'] and
                     request.get('observation_id') == fresh['observation_id'] and request.get('window_set_sha256') == fresh['window_set_sha256'],
                     'General Back input-domain request differs')
                proof = root.get('general_app_back_input', {}); pair = proof.get('key_pair', {})
                need(root.get('ok') is True and root.get('display_id') == fresh['display_id'] and
                     proof.get('input_protocol_version') == 6 and proof.get('global_back_used') is False and
                     proof.get('target_uid') == binding['target']['uid'] and proof.get('graph_sha256') == fresh['graph_sha256'] and
                     proof.get('window_id') == fresh['window_id'] and proof.get('task_id_android') == fresh['task_id_android'] and
                     all(pair.get(k) is True for k in ('down_attempted', 'down_returned', 'down_accepted', 'up_attempted', 'up_returned', 'up_accepted')),
                     'actual Back window/UID/key-pair proof incomplete')
            elif not node or command.get('action') != 'back':
                raise ValueError('Back has neither owned AX node nor independent v6 route')
            stages['leave'] = action
        elif command['action'] == 'click' and 'leave' in stages and role == 'reopen_exact_title' and current_row(by_id, node):
            stages['reopen'] = action

    last = observations.get(result.get('last_observation_id'), (None, {}))[1]
    readback = False
    if last and 'reopen' in stages:
        by_id = nodes(last)
        titles = [n for n in by_id.values() if n.get('visible') is True and n.get('resource') == prefix + 'title' and n.get('text') == title]
        web = [n for n in by_id.values() if n.get('visible') is True and n.get('text') == 'NoteEditor' and n.get('class') == 'android.webkit.WebView']
        bodies = [n for n in by_id.values() if n.get('visible') is True and n.get('editable') is True and n.get('password') is False
                  and n.get('class') == 'android.widget.EditText' and n.get('text', '').rstrip('\r\n') == body]
        readback = (len(titles) == len(web) == len(bodies) == 1 and descendant(by_id, bodies[0], web[0]) and
                    last['started_elapsed_ms'] >= stages['reopen']['finished_elapsed_ms'])
    for label in ('create', 'title_type', 'body_type', 'leave', 'reopen'):
        if label not in stages:
            reasons.append('missing_actual_' + label)
    if not readback:
        reasons.append('no_final_fresh_editor_title_body_match_after_reopen')
    if confirmations:
        reasons.append('human_business_confirmation_was_used')
    if result.get('model_reported_complete') is not True or result.get('error') is not None:
        reasons.append('model_or_runtime_did_not_finish')
    passed = not reasons
    return dict(schema='hepta212.notes-independent-ax-check.v1', passed=passed, reasons=reasons,
                accepted_stage_attempts={k: v['attempt_id'] for k, v in stages.items()}, human_business_confirmations=confirmations,
                final_fresh_editor_readback=readback, title=title, body_sha256=sha(body.encode()),
                body_normalization='only trailing CR/LF removed', database_equality_claimed=False,
                model_summary_used_as_proof=False, phone_operations=0)


def business_passed(check):
    local = (check.get('app_cleanup_known') is True and check.get('native_software_request_binding_verified') is True
        and check.get('native_output_text_binding_verified') is True and check.get('model_rounds',0)>0
        and check.get('model_reported_complete') is True and check.get('error') is None)
    if check.get('case_id') == cases.NOTES:
        return local and check.get('app_goal_verified') is True and (check.get('independent_notes_check') or {}).get('passed') is True
    if check.get('case_id') == cases.SHOPPING:
        return local and check.get('app_goal_verified') is True and (check.get('independent_product_check') or {}).get('passed') is True
    if check.get('case_id') == cases.SMOKE:
        return local and (check.get('independent_readonly_check') or {}).get('passed') is True
    return False

def business_scope(case_id):
    return {cases.NOTES:'one exact user10 Notes title/body saved and reopened with local requests',
        cases.CTRIP:'General App Ctrip query evidence only; no independently qualified route/date/adult/flight/fare success oracle yet',
        cases.SHOPPING:'one current user10 AX3000T search-card displayed price; no order, payment, SKU or stock',
        cases.SMOKE:'one current owned user10 App page and exact visible-label local-model report; no business inputs'}[case_id]

def bind_readonly_prompt(check, native, bound_runs):
    value=check['independent_readonly_check'];run=value.get('model_run_id')
    raw=native.get(run,{}).get('prompt.txt')
    projected=set()
    if raw is not None and run in bound_runs:
        prompt=object_bytes(raw,65536)
        need(prompt.get('task_schema')=='hepta.general-app-task.v1'
             and prompt.get('package')=='com.ss.android.lark'
             and prompt.get('observation_id')==value.get('model_observation_id'),
             'native prompt is not the exact General selected-App observation')
        labels=prompt.get('target_labels')
        rows=prompt.get('untrusted_screen_content')
        need(type(labels) is dict and type(rows) is list, 'actual prompt projection is incomplete')
        for text in labels.values():
            if type(text) is str and text in NAVIGATION_LABELS: projected.add(text)
        for row in rows:
            need(type(row) is dict,'prompt node projection malformed')
            text=row.get('label')
            if type(text) is str and text in NAVIGATION_LABELS: projected.add(text)
    matched=[label for label in value['reported_observed_navigation_labels'] if label in projected]
    value['native_prompt_bound_reported_labels']=matched
    value['native_prompt_label_binding_verified']=(bool(value['reported_observed_navigation_labels'])
        and matched==value['reported_observed_navigation_labels'] and run in bound_runs)
    value['native_prompt_label_binding_still_required']=False
    if not value['native_prompt_label_binding_verified']:
        value['passed']=False
        value['reasons'].append('no reported stable label belongs to this exact native prompt node projection')

def lark_readonly_check(observations, models, outcomes, result, binding):
    """Task-specific readback; never changes the App generic goal=false."""
    validate_case(binding)
    need(binding['case_id']==CASE_LARK and binding['target']['package']=='com.ss.android.lark',
         'readonly verifier is not a universal business verifier')
    reasons=[]
    if outcomes or result.get('action_attempts',0)!=0:
        reasons.append('the requested zero-input business path was not empty')
    done=[]
    for run,model in models.items():
        action=model_action(model)
        need(action.get('package')=='com.ss.android.lark'
             and action.get('observation_id')==model.get('observation_id')
             and action.get('observation_id') in observations,'model/selected-App observation binding differs')
        if action.get('action')=='done':done.append((run,action))
        elif action.get('action')!='wait':
            reasons.append('model proposed an action outside read-only observation')
    if len(done)!=1:reasons.append('one committed final model report is required')
    last=result.get('last_observation_id')
    reported=[];visible=[];run_id=None;model_observation_id=None
    def navigation(ob):
        nodes=ob.get('nodes');windows=ob.get('window_set')
        need(type(nodes) is list and 0<len(nodes)<=512 and all(type(n) is dict for n in nodes)
             and len({n.get('id') for n in nodes})==len(nodes),'complete unique AX nodes required')
        need(type(windows) is list and 0<len(windows)<=16 and all(type(w) is dict for w in windows)
             and len({w.get('id') for w in windows})==len(windows)
             and all(w.get('package')=='com.ss.android.lark' and w.get('display')==ob['display_id']>1
                     and w.get('task')==ob['task_id_android'] and w.get('root_refreshed') is True for w in windows)
             and ob.get('window_id') in {w['id'] for w in windows},'selected-App AX window set differs')
        labels=set();login=False
        for node in nodes:
            if not(node.get('visible') is True and node.get('password') is False
                   and node.get('editable') is False and node.get('window')==ob['window_id']):continue
            for key in ('text','description'):
                text=node.get(key)
                if type(text) is str and text in NAVIGATION_LABELS:labels.add(text)
                if type(text) is str and re.fullmatch(r'(?i)(?:登录|立即登录|手机号登录|验证码登录|扫码登录|注册|log in|login|sign in)',text.strip()):login=True
        return labels,login
    if len(done)==1 and last in observations:
        run_id,action=done[0];model_observation_id=action['observation_id']
        planning=observations[model_observation_id][1];final=observations[last][1]
        before,login_before=navigation(planning);after,login_after=navigation(final)
        need(final.get('started_elapsed_ms',-1)>=planning.get('finished_elapsed_ms',0),'final AX predates model observation')
        visible=sorted(before&after)
        if login_before or login_after:reasons.append('login is currently presented; authentication was not attempted')
        summary=action.get('summary')
        if action.get('status')!='success' or type(summary) is not str or summary!=result.get('model_summary'):
            reasons.append('matching committed success summary unavailable')
        else:
            try:
                exact=json.loads(summary,object_pairs_hook=pairs,parse_constant=lambda unused:need(False,'nonfinite summary'))
            except (ValueError,TypeError):
                exact=None
            if (type(exact) is not list or not exact or len(exact)>16
                or not all(type(x) is str and x in visible for x in exact)
                or len(set(exact))!=len(exact)):
                reasons.append('summary must be only an exact JSON array of visible navigation labels')
            else:reported=exact
        if len(visible)<2 or not reported:reasons.append('stable navigation labels and exact model report not independently observed')
    else:reasons.append('fresh final selected-App observation/report unavailable')
    if result.get('model_reported_complete') is not True or result.get('error') is not None:
        reasons.append('task did not report normal completion')
    return dict(schema='hepta212.feishu-navigation-independent-ax-check.v1',passed=not reasons,reasons=reasons,
                model_run_id=run_id,model_observation_id=model_observation_id,observed_navigation_labels=visible,
                reported_observed_navigation_labels=reported,business_input_attempts=len(outcomes),
                only_visible_navigation_verified=True,messages_read_or_sent_claimed=False,
                login_or_authentication_performed=False,app_goal_verified_preserved=result.get('goal_verified'),
                native_prompt_label_binding_still_required=True,phone_operations=0)


# Appended to the retained General consumer by derive_sources.py.


def _complete_nodes(ob, target):
    rows=ob.get('nodes'); windows=ob.get('window_set')
    need(type(rows) is list and 0<len(rows)<=512 and all(type(r) is dict for r in rows), 'complete bounded original AX required')
    nodes={r.get('id'):r for r in rows}
    need(None not in nodes and len(nodes)==len(rows), 'unique original AX ids required')
    paths={r.get('path'):r for r in rows}
    need(None not in paths and len(paths)==len(rows), 'unique original AX paths required')
    need(type(windows) is list and 0<len(windows)<=16 and all(type(w) is dict for w in windows)
        and len({w.get('id') for w in windows})==len(windows)
        and all(w.get('package')==target['package'] and w.get('display')==ob['display_id']>1
            and w.get('task')==ob['task_id_android'] and w.get('root_refreshed') is True for w in windows)
        and ob.get('window_id') in {w['id'] for w in windows}, 'complete selected-App window set differs')
    return nodes,paths


def product_check(observations,result,binding):
    """Bind the qualified App card parser's proof back to full original AX.

    This checks its exact source text/geometry and task/window/install joins;
    it does not turn the displayed card quote into checkout or an order proof.
    """
    validate_case(binding);need(binding['case_id']==cases.SHOPPING,'exact price case required')
    last=result.get('last_observation_id')
    if last not in observations or result.get('goal_verified') is not True:
        return dict(passed=False,reason='original_current_price_not_verified',order_or_payment_claimed=False)
    raw,ob=observations[last];proof=ob.get('goal_proof');target=binding['target']
    need(type(proof) is dict and proof==result.get('result_proof') and proof==ob.get('product_result')
        and proof.get('schema')=='hepta.general-app-product-result.v1' and proof.get('supported') is True
        and proof.get('verified') is True and proof.get('model_report_is_proof') is False
        and proof.get('observation_source')=='general_app_complete_owned_ax_graph'
        and proof.get('recognition')=='complete_literal_native_ax3000t_price.v1', 'exact original General price proof required')
    for k in ('native_capture_claimed','this_task_submitted_query_verified','detail_page_verified','selected_sku_verified',
              'stock_verified','checkout_price_verified','lowest_price_verified','order_or_payment_verified','grants_action_authority'):
        need(proof.get(k) is False, 'card quote scope widened: '+k)
    for k in ('task_id','generation','owner_sha256','authorization_sha256','target_sha256','observation_id',
              'graph_sha256','window_set_sha256','display_id','window_id','task_id_android','started_elapsed_ms','window_before','window_after'):
        need(proof.get(k)==ob.get(k), 'price/complete observation join differs: '+k)
    need(proof.get('completed_elapsed_ms')==ob.get('finished_elapsed_ms')
        and proof.get('profile_user_id')==target['user']==10 and proof.get('profile_user_serial')==target['serial']
        and proof.get('full_uid')==target['uid'] and target['version']==proof.get('observed_apk_version')==20261010
        and target['apks'].get('base')==proof.get('observed_base_apk_sha256')=='95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373',
        'current exact Xiaomi installation/time binding differs')
    nodes,paths=_complete_nodes(ob,target)
    need(len(ob['window_set'])==1,'price proof is only qualified for one selected window')
    for path,row in paths.items():
        count=integer(row.get('children'),0,512)
        need(type(path) is str and re.fullmatch(r'0(?:/(?:0|[1-9][0-9]{0,2}))*',path)
            and all(path+'/'+str(i) in paths for i in range(count)), 'full graph has missing children')
        if path!='0':
            parent=paths.get(path.rsplit('/',1)[0]);index=int(path.rsplit('/',1)[1])
            need(parent is not None and parent.get('children',-1)>index and row.get('parent')==parent['id'],'child/parent graph differs')
    facts=proof.get('result_fields')
    need(type(facts) is dict and facts.get('schema')=='hepta.xiaomi-complete-search-card-facts.v1'
        and facts.get('page_kind')=='search_card' and facts.get('product_model')=='AX3000T'
        and facts.get('product_title')=='Xiaomi路由器AX3000T' and facts.get('currency')=='CNY'
        and facts.get('complete_raw_nodes')==len(nodes) and facts.get('creates_node_reference') is False
        and facts.get('grants_action_authority') is False,'current card facts domain differs')
    card=facts.get('card_path');childpaths=facts.get('complete_direct_child_paths')
    need(type(card) is str and card.rsplit('/',1)[0]=='0/1' and card in paths
        and paths[card].get('children')==12 and childpaths==[card+'/'+str(i) for i in range(12)]
        and sum(p.startswith(card+'/') for p in paths)==12,'complete direct result card required')
    literal=['Xiaomi路由器AX3000T','满血WiFi6，3000兆级无线速率','适用面积','≤120㎡','无线速率','3000M级','整机接口','WAN/LAN*4（自适应）']
    for i,p in enumerate(childpaths):
        row=paths[p]
        need(row.get('window')==ob['window_id'] and row.get('class')=='android.widget.TextView'
            and row.get('children')==0 and row.get('visible') is True and row.get('enabled') is True
            and row.get('editable') is False and row.get('password') is False,'price source child is not passive current AX')
        if i<len(literal):need(row.get('text')==literal[i],'card model/specification changed')
    amount=paths[card+'/9'].get('text');secondary=paths[card+'/10'].get('text')
    from decimal import Decimal
    need(type(amount) is str and re.fullmatch(r'(?:0|[1-9][0-9]{0,7})(?:\.[0-9]{1,2})?',amount)
        and Decimal(amount)>0 and facts.get('amount')==amount
        and type(secondary) is str and re.fullmatch(r'[¥￥](?:0|[1-9][0-9]{0,7})(?:\.[0-9]{1,2})?',secondary)
        and Decimal(secondary[1:])>0 and facts.get('comparison_amount')==secondary[1:]
        and facts.get('comparison_kind')=='secondary_display_amount'
        and facts.get('comparison_strikethrough_semantics_observed') is False,'actual displayed amount differs')
    sources=facts.get('sources');expected_paths=['0/0/0/0/0/0',card+'/0',card+'/8',card+'/9',card+'/10']
    need(type(sources) is list and len(sources)==5 and [s.get('path') for s in sources]==expected_paths,'exact query/title/currency/amount source paths required')
    for src in sources:
        row=paths[src['path']];bounds=row.get('bounds')
        if type(bounds) is str:
            need(re.fullmatch(r'-?\d+ -?\d+ -?\d+ -?\d+',bounds) is not None,'AX rectangle malformed')
            bounds=list(map(int,bounds.split()))
        need(src.get('field')=='text' and src.get('value')==row.get('text') and src.get('bounds')==bounds,
            'quote source text/geometry differs from full original AX')
    need(paths[expected_paths[0]].get('text')=='AX3000T' and paths[card+'/8'].get('text') in ('￥','¥'), 'query/currency source differs')
    return dict(passed=True,schema='hepta226.price-original-ax-binding.v1',amount=amount,currency='CNY',
        product_title=facts['product_title'],original_observation_sha256=sha(raw),
        qualified_app_card_parser_proof_bound=True,source_nodes_independently_read_back=True,
        query_submission_verified=False,order_or_payment_claimed=False,scope='current search-card displayed quote only')


def smoke_check(observations,models,outcomes,result,binding):
    validate_case(binding);need(binding['case_id']==cases.SMOKE,'selected home smoke case required')
    reasons=[];done=[]
    if outcomes or result.get('action_attempts')!=0:reasons.append('readonly smoke has business input attempts')
    for run,model in models.items():
        action=model_action(model)
        need(action.get('package')==binding['target_package'] and action.get('observation_id')==model.get('observation_id')
            and model['observation_id'] in observations,'smoke model/AX binding differs')
        if action.get('action')=='done':done.append((run,action))
        elif action.get('action') not in ('open','wait'):reasons.append('model proposed a business input during readonly smoke')
    if len(done)!=1:reasons.append('one original final model report required')
    labels=[];run=None;model_observation_id=None
    last=result.get('last_observation_id')
    if len(done)==1 and last in observations:
        run,action=done[0];model_observation_id=action['observation_id'];visible=[]
        login=False
        for oid in (model_observation_id,last):
            ob=observations[oid][1];nodes,unused=_complete_nodes(ob,binding['target']);one=set()
            for node in nodes.values():
                if node.get('visible') is True and node.get('password') is False and node.get('editable') is False:
                    for k in ('text','description'):
                        value=node.get(k)
                        if type(value) is str and value.strip() and len(value)<=80:
                            one.add(value)
                            if re.fullmatch(r'(?i)(?:登录|立即登录|手机号登录|验证码登录|扫码登录|注册|log in|login|sign in)',value.strip()):login=True
            visible.append(one)
        if login:reasons.append('authentication required on current page; launch and AX are not business completion')
        need(observations[last][1]['started_elapsed_ms']>=observations[model_observation_id][1]['finished_elapsed_ms'], 'final smoke AX predates model frame')
        summary=action.get('summary')
        try:reported=json.loads(summary,object_pairs_hook=pairs)
        except (TypeError,ValueError):reported=None
        if (action.get('status')!='success' or summary!=result.get('model_summary') or type(reported) is not list
            or not 1<=len(reported)<=16 or not all(type(x) is str and x in visible[0]&visible[1] for x in reported)
            or len(set(reported))!=len(reported)):reasons.append('exact visible-label summary unavailable')
        else:labels=reported
    else:reasons.append('complete final AX unavailable')
    return dict(passed=not reasons,reasons=reasons,model_run_id=run,model_observation_id=model_observation_id,
        reported_observed_navigation_labels=labels,only_visible_labels_verified=True,
        native_prompt_label_binding_verified=False,package=binding['target_package'])


def bind_smoke_prompt(check,native,bound_runs):
    value=check['independent_readonly_check'];run=value.get('model_run_id');seen=set()
    if run in bound_runs and native.get(run,{}).get('prompt.txt') is not None:
        prompt=object_bytes(native[run]['prompt.txt'],65536)
        need(prompt.get('task_schema')=='hepta.general-app-task.v1' and prompt.get('package')==value['package']
            and prompt.get('observation_id')==value['model_observation_id'],'actual smoke prompt differs')
        labels=prompt.get('target_labels');rows=prompt.get('untrusted_screen_content')
        need(type(labels) is dict and type(rows) is list,'complete native prompt projection required')
        seen={x for x in labels.values() if type(x) is str}
        seen.update(row['label'] for row in rows if type(row) is dict and type(row.get('label')) is str)
    value['native_prompt_label_binding_verified']=bool(value['reported_observed_navigation_labels']) and all(x in seen for x in value['reported_observed_navigation_labels'])
    value['passed']=bool(value['passed'] and value['native_prompt_label_binding_verified'])
