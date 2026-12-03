"""Read-only validation for an explicitly saved automatic UI choice.

These values verify the ordinary Hepta UI and its real journal. They never
authorize a broker call, model request, target-app input, or a second Start.
"""
import base64
import hashlib
import json
import re
import struct
from xml.etree import ElementTree as ET

SCHEMA = 'hepta.background-auto-targets.v1'
RESOLUTION_SCHEMA = 'hepta.background-auto-target-resolution.v1'
NOTES, CTRIP, XIAOMI = 'com.motorola.stylus', 'ctrip.android.view', 'com.xiaomi.shop'
LFM = 'lfm3-1.7b-qad-q4_0'
GUI = 'gui-owl-1.5-4b-instruct-i1-q4_0'
QWEN = 'qwen3.5-4b-q4_0'
QWEN_FRAQTL = 'qwen3.5-4b-fraqtl-q4_0-v2'
LFM8 = 'lfm2.5-8b-a1b-q4_0'
LFMVL = 'lfm3-vl-2b-qad-q4_0'
GEMMA = 'gemma4-e2b-qat-q4_0-vl'
MOBI047 = 'minicpm47-35b-a3b-mobi047'
MOBI047_OWNER = '仅在Hepta自动目标设置中，将个人空间Moto笔记的首选模型设为LFM3-1.7B NPU；不创建笔记，不开始任务。'
MOBI047_OWNER_SHA = '930322e6c76fc805f9a82c47c1eeac2f8dc0ee352f3d470b6327986b008df7cd'
LFMVL_OWNER = '在携程查询2026-11-30北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。'
LFMVL_REVIEWED_SCOPES = (
    ('在携程查询2026-12-05北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。',
     '70133732b5b0093fb3e9b27489c3205e3fc98ddfcba6447c510f9791b27be48e',
     CTRIP, 'profile:10:10:ctrip.android.view'),
    (LFMVL_OWNER, 'cffb76bb3fb79aac818c5fc7fd43cd1c06eb9e440b4ffa609b975f6a4cb70021',
     CTRIP, 'profile:10:10:ctrip.android.view'),
    ('在携程查询2026-12-02北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。',
     '3f775a10247830d3fbaa2ce321ce30ebd04e50bbc58bdce5f51578ecb561bd38',
     CTRIP, 'profile:10:10:ctrip.android.view'),
    ('在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。',
     'dcfcab90d4c72eb4b683ea9e3a23cf2fe53b075427a49a27d50ab05bb1b87455',
     XIAOMI, 'profile:10:10:com.xiaomi.shop'),
)

AUTO_CHECKBOX = '根据任务自动选择已保存的目标与模型'
BACKGROUND_SUMMARY = '按本次完整任务选择已保存的应用实例和首选模型；每次只执行一个目标。'
MODEL_UI = {
    GEMMA: ('当前模型：Gemma 4 E2B（视觉实验） · Hexagon NPU + Adreno GPU视觉',
            '本地模型已导入 · 本地视觉工具模式 · 无障碍已启用'),
    MOBI047: ('当前模型：MiniCPM-V 4.7 35B-A3B（专家流式实验） · Hexagon NPU',
              '本地模型已导入 · 无障碍已启用'),
    LFMVL: ('当前模型：LFM3-VL 2B（视觉候选） · Hexagon NPU + Adreno GPU视觉',
            '本地模型已导入 · 本地视觉工具模式 · 无障碍已启用'),
    LFM: ('当前模型：LFM3-1.7B · Hexagon NPU', '本地模型已导入 · 无障碍已启用'),
    QWEN: ('当前模型：Qwen 3.5 4B（实验） · Hexagon NPU', '本地模型已导入 · 无障碍已启用'),
    QWEN_FRAQTL: ('当前模型：Qwen 3.5 4B fraQtl v2（实验） · Hexagon NPU', '本地模型已导入 · 无障碍已启用'),
    LFM8: ('当前模型：LFM2.5-8B-A1B（实验） · Hexagon NPU', '本地模型已导入 · 无障碍已启用'),
    GUI: ('当前模型：GUI-Owl 1.5 4B（视觉候选） · Hexagon NPU + Adreno GPU视觉',
          '本地模型已导入 · 本地视觉工具模式 · 无障碍已启用'),
}


def need(value, message):
    if not value:
        raise RuntimeError(message)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def unique(pairs):
    result = {}
    for key, value in pairs:
        need(key not in result, 'duplicate JSON field')
        result[key] = value
    return result


def exact_json(raw, maximum=65536):
    need(isinstance(raw, (bytes, str)), 'JSON bytes or text required')
    raw = raw.encode('utf-8') if isinstance(raw, str) else raw
    need(0 < len(raw) <= maximum, 'bounded JSON required')
    def invalid(value):
        raise RuntimeError('non-finite JSON number: ' + value)
    return json.loads(raw.decode('utf-8'), object_pairs_hook=unique, parse_constant=invalid)


def keys(value, expected):
    need(type(value) is dict and set(value) == set(expected), 'exact known fields required')


def is_hash(value):
    return type(value) is str and re.fullmatch('[0-9a-f]{64}', value) is not None


def fields(values):
    out = bytearray()
    for value in values:
        need(type(value) is str, 'canonical field must be a string')
        raw = value.encode('utf-8')
        out.extend(str(len(raw)).encode() + b':' + raw + b'\n')
    return bytes(out)


def profile_wire(wire):
    need(type(wire) is str and 0 < len(wire) <= 16384 and re.fullmatch('[A-Za-z0-9_-]+', wire),
         'bounded canonical profile wire required')
    raw = base64.urlsafe_b64decode(wire + '=' * (-len(wire) % 4))
    need(base64.urlsafe_b64encode(raw).rstrip(b'=').decode() == wire, 'noncanonical Base64 profile')
    offset = 0
    def take(length):
        nonlocal offset
        need(0 <= length and offset + length <= len(raw), 'truncated profile wire')
        value = raw[offset:offset + length]
        offset += length
        return value
    def number(code):
        return struct.unpack('>' + code, take(struct.calcsize('>' + code)))[0]
    def string():
        value = take(number('H'))
        # All fields allowed by this closed ProfileTarget grammar are ASCII.
        need(all(0 < byte < 128 for byte in value), 'non-ASCII profile identity field')
        return value.decode('ascii')
    def utf(value):
        value = value.encode('ascii')
        return struct.pack('>H', len(value)) + value
    need(string() == 'hepta.profile-target.v1', 'profile target schema differs')
    user, serial, parent, kind = number('i'), number('q'), number('i'), string()
    need(0 < user <= 21473 and serial > 0 and parent == 0 and kind == 'android.os.usertype.profile.MANAGED',
         'managed profile identity differs')
    uid, package, component, version = number('i'), string(), string(), number('q')
    need(uid > 0 and uid // 100000 == user and 10000 <= uid % 100000 < 90000,
         'full profile UID differs')
    need(package in (CTRIP, XIAOMI, NOTES) and component.startswith(package + '/') and len(component) <= 512
         and re.fullmatch('[A-Za-z_$][A-Za-z0-9_.$]*', component[len(package) + 1:]) and version > 0,
         'profile package/component/version differs')
    count = number('i')
    need(1 <= count <= 32, 'profile APK set count differs')
    apks = {}
    for _ in range(count):
        name, digest = string(), string()
        need(name not in apks and (name == 'base' or re.fullmatch(r'split:[A-Za-z0-9_.-]{1,128}', name))
             and is_hash(digest), 'profile APK identity differs')
        apks[name] = digest
    need('base' in apks, 'base APK identity absent')
    count = number('i')
    need(1 <= count <= 4, 'profile signer count differs')
    signers = [string() for _ in range(count)]
    need(len(set(signers)) == len(signers) and all(is_hash(value) for value in signers),
         'profile signer identity differs')
    need(offset == len(raw), 'profile wire has trailing data')
    canonical = (utf('hepta.profile-target.v1') + struct.pack('>iqi', user, serial, parent)
                 + utf(kind) + struct.pack('>i', uid) + utf(package) + utf(component)
                 + struct.pack('>qi', version, len(apks)))
    for name, digest in sorted(apks.items()):
        canonical += utf(name) + utf(digest)
    canonical += struct.pack('>i', len(signers)) + b''.join(utf(value) for value in sorted(signers))
    need(canonical == raw, 'profile map/signers are not canonical')
    if package == NOTES:
        need(user == 10 and serial == 10 and parent == 0
             and apks == {'base': '0e1a52a937c04ec8df380bff3750ce4b345fa0d8d33683e5ae8aa08e70e94017'},
             'managed Notes saved preference requires its compiled installation')
    return dict(user=user, serial=serial, parent=parent, kind=kind, full_uid=uid,
                package=package, component=component, version_code=version,
                apk_hashes=dict(sorted(apks.items())), signers=sorted(signers), wire=wire,
                target_identity_sha256=sha(raw))



def known_xiaomi_visual_saved_profile(profile):
    # Preference decoding only; selected-case authorization is unchanged.
    return (type(profile) is dict and profile.get('package') == XIAOMI
            and type(profile.get('user')) is int and profile['user'] == 10
            and type(profile.get('serial')) is int and profile['serial'] == 10
            and type(profile.get('version_code')) is int and profile['version_code'] == 20261010
            and profile.get('apk_hashes') == {'base': '95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373'})


def known_saved_models(package, profile):
    # Exact BackgroundAutoTargetPreferences.Entry table, not execution authority.
    if profile is None:
        return (LFM, QWEN, QWEN_FRAQTL, LFM8, MOBI047) if package == NOTES else ()
    if package == NOTES:
        return (LFM,)
    if package == CTRIP:
        return (LFM, MOBI047, GUI, LFMVL, GEMMA)
    if package == XIAOMI:
        return ((LFM, QWEN, QWEN_FRAQTL, LFM8, MOBI047, LFMVL)
                if known_xiaomi_visual_saved_profile(profile)
                else (LFM, QWEN, QWEN_FRAQTL, LFM8, MOBI047))
    return ()


def require_original_selected_models(entry):
    # Broader saved-list decoding must not broaden any existing selected scope.
    managed = entry['profile'] is not None
    package = entry['package']
    need(not managed or package in (CTRIP, XIAOMI),
         'ordinary selected profile remains within its original package scope')
    allowed = ((LFM, GUI, LFMVL, GEMMA) if package == CTRIP and managed else
               (LFM, QWEN, QWEN_FRAQTL, LFM8, MOBI047) if package == NOTES and not managed else
               (LFM, QWEN, QWEN_FRAQTL, LFM8))
    need(entry['model_profile'] in allowed,
         'saved-list compatibility grants no new selected-model scope')


def snapshot(raw_xml):
    need(type(raw_xml) is bytes and 0 < len(raw_xml) <= 524288
         and b'<!DOCTYPE' not in raw_xml and b'<!ENTITY' not in raw_xml, 'bounded plain preferences XML required')
    root = ET.fromstring(raw_xml)
    need(root.tag == 'map' and not root.attrib and len(root) == 1, 'one automatic settings preference required')
    node = root[0]
    need(node.tag == 'string' and node.attrib == {'name': 'settings'} and len(node) == 0,
         'exact automatic settings preference required')
    value = exact_json(node.text or '')
    keys(value, ('schema', 'automatic', 'targets', 'sha256'))
    need(value['schema'] == SCHEMA and value['automatic'] is True and type(value['targets']) is list
         and 1 <= len(value['targets']) <= 6 and is_hash(value['sha256']), 'explicit saved automatic mode required')
    entries, users, serials = {}, {}, {}
    for row in value['targets']:
        need(type(row) is dict, 'automatic entry object required')
        managed = 'profile_target_wire' in row
        keys(row, ('package', 'display_mode', 'model_profile', 'compute', 'identity_sha256', 'profile_target_wire')
             if managed else ('package', 'display_mode', 'model_profile', 'compute', 'identity_sha256', 'uid', 'signers'))
        package = row['package']
        need(type(package) is str and package in (NOTES, CTRIP, XIAOMI), 'unsupported automatic target')
        profile = profile_wire(row['profile_target_wire']) if managed else None
        if managed:
            need(profile['package'] == package and row['display_mode'] == 'profile_independent', 'managed entry binding differs')
            user, serial, uid, signers = profile['user'], profile['serial'], profile['full_uid'], profile['signers']
            need(user not in users or users[user] == serial, 'profile user/serial conflict')
            need(serial not in serials or serials[serial] == user, 'profile serial/user conflict')
            users[user], serials[serial] = serial, user
            instance = 'profile:%d:%d:%s' % (user, serial, package)
        else:
            uid, signers = row['uid'], row['signers']
            need(package == NOTES and row['display_mode'] == 'personal_independent' and type(uid) is int
                 and 10000 <= uid < 90000 and type(signers) is list and 1 <= len(signers) <= 4
                 and len(set(signers)) == len(signers) and all(is_hash(x) for x in signers), 'personal Notes installation differs')
            user, serial, instance = 0, None, 'personal:0:' + package
            signers = sorted(signers)
        wanted_model = row['model_profile']
        allowed = known_saved_models(package, profile)
        need(wanted_model in allowed and row['compute'] == 'npu', 'explicit model/backend preference differs')
        digest = sha(fields(['hepta.auto-target-entry.v1', instance, package, row['display_mode'],
                             wanted_model, 'npu', str(uid), *signers, profile['wire'] if profile else '']))
        need(is_hash(row['identity_sha256']) and row['identity_sha256'] == digest and instance not in entries,
             'automatic entry digest or uniqueness differs')
        label = ('备忘录 · 个人空间' if profile is None else
                 ('携程' if package == CTRIP else 'Moto笔记' if package == NOTES else '小米商城')
                 + ' · 工作资料 ' + str(user) + ('（独立数据副本）' if package == NOTES else ''))
        model_label = {MOBI047: 'MiniCPM-V 4.7 35B-A3B · 专家流式 NPU（实验）',
                       GEMMA: 'Gemma 4 E2B · 图像工具 · NPU + GPU（携程只读机票，实验）',
                       GUI: 'GUI-Owl 4B · 语言 NPU + 图像 GPU', LFM: 'LFM3-1.7B · NPU',
                       LFMVL: 'LFM3-VL 2B · 图像工具 · NPU + GPU（携程只读机票）',
                       QWEN: 'Qwen3.5 4B · NPU（实验）', QWEN_FRAQTL: 'Qwen3.5 4B fraQtl v2 · NPU（实验）',
                       LFM8: 'LFM2.5-8B-A1B · NPU（实验）'}[wanted_model]
        if wanted_model == LFMVL and package == XIAOMI:
            model_label = 'LFM3-VL 2B · 图像工具 · NPU + GPU（小米限定采集）'
        entries[instance] = dict(instance_key=instance, identity_sha256=digest, package=package, user=user,
                                user_serial=serial, uid=uid, signers=signers, profile=profile,
                                display_mode=row['display_mode'], model_profile=wanted_model, compute='npu',
                                label=label, model_label=model_label)
    ordered = [item for _, item in sorted(entries.items())]
    canonical = [SCHEMA, 'true']
    for item in ordered:
        canonical += [item['instance_key'], item['identity_sha256']]
    need(sha(fields(canonical)) == value['sha256'], 'automatic saved-list digest differs')
    return dict(schema=SCHEMA, list_sha256=value['sha256'], entries=ordered, preference_bytes=len(raw_xml),
                preference_sha256=sha(raw_xml), grants_execution_authority=False)


def lfm3vl_choice(entry, state):
    """Reviewed exact owner/managed-instance pairs; no model/input authority."""
    if entry.get('model_profile') != LFMVL:
        return False
    matches = [row for row in LFMVL_REVIEWED_SCOPES
               if state.get('owner') == row[0] and state.get('owner_sha256') == row[1]]
    need(len(matches) == 1, 'LFM3-VL requires one exact reviewed owner and digest')
    owner, owner_sha, package, instance = matches[0]
    need(sha(owner.encode('utf-8')) == owner_sha, 'reviewed owner literal/digest differs')
    profile = entry.get('profile')
    need(type(profile) is dict and type(profile.get('wire')) is str,
         'LFM3-VL requires the complete canonical managed profile')
    actual = profile_wire(profile['wire'])
    need(profile == actual and entry.get('package') == state.get('target_package') == package
         and entry.get('display_mode') == 'profile_independent'
         and entry.get('compute') == 'npu'
         and entry.get('instance_key') == state.get('automatic_instance_key') == instance
         and type(entry.get('user')) is int and type(state.get('target_user')) is int
         and entry['user'] == state['target_user'] == actual['user'] == 10
         and type(entry.get('user_serial')) is int
         and entry['user_serial'] == actual['serial'] == 10
         and entry.get('uid') == actual['full_uid'] and entry.get('signers') == actual['signers']
         and actual['package'] == package,
         'LFM3-VL reviewed owner requires its complete profile:10:10 target identity')
    if package == XIAOMI:
        need(known_xiaomi_visual_saved_profile(actual),
             'Xiaomi visual preference requires its original exact installed profile')
    return True

def mobi047_choice(entry, state):
    """Only this fresh ordinary Notes owner; no model or input authority."""
    if entry.get('model_profile') != MOBI047:
        return False
    need(entry.get('package') == state.get('target_package') == NOTES
         and entry.get('display_mode') == 'personal_independent'
         and entry.get('profile') is None and entry.get('user_serial') is None
         and type(entry.get('user')) is int and type(state.get('target_user')) is int
         and entry['user'] == state['target_user'] == 0
         and type(entry.get('uid')) is int and entry['uid'] == 10382
         and entry.get('signers') == ['be8804a55e9045a580d204979f6efb15c058731aa1021b78c046feab8ae76a26']
         and entry.get('instance_key') == state.get('automatic_instance_key') == 'personal:0:com.motorola.stylus'
         and entry.get('compute') == 'npu' and state.get('owner') == MOBI047_OWNER
         and state.get('owner_sha256') == sha(MOBI047_OWNER.encode('utf-8')) == MOBI047_OWNER_SHA,
         'Mobi047 requires the exact new Notes nonce, personal instance, UID and signer')
    return True



def pre_start_saved_runtime_transition(state, binding, configuration):
    """Recognize a planned idle UI configuration change, never model authority.

    The unchanged ordinary input_once calls Phone.idle before this UI check,
    then repeats session/prefs/runtime/UI identity checks before a single Start.
    The unchanged started() still requires the actual selected generation.
    """
    entry = binding['entry']
    from_profile, to_profile = configuration.get('profile'), entry.get('model_profile')
    reviewed_pairs = ((MOBI047, LFM), (LFMVL, LFM),
                      (LFMVL, MOBI047), (MOBI047, LFMVL))
    if (from_profile, to_profile) not in reviewed_pairs:
        return None
    if to_profile == MOBI047:
        need(mobi047_choice(entry, state), 'transition target requires the original exact N073 Notes scope')
    elif to_profile == LFMVL:
        need(lfm3vl_choice(entry, state), 'transition target requires the original exact Ctrip VL tools scope')
    need(state.get('selection_mode') == 'automatic_saved_targets'
         and not state.get('start_attempted') and not state.get('business_start_observed')
         and not state.get('last_input_is_start') and not state.get('released')
         and state.get('business_task_id') is None,
         'transition is only available before the first ordinary automatic Start')
    need(type(state.get('owner')) is str and state['owner']
         and sha(state['owner'].encode('utf-8')) == state.get('owner_sha256'),
         'transition original owner digest differs')
    saved = binding.get('snapshot')
    need(type(saved) is dict and saved.get('schema') == SCHEMA
         and is_hash(saved.get('list_sha256'))
         and saved['list_sha256'] == state.get('automatic_list_sha256')
         and type(saved.get('entries')) is list,
         'transition saved automatic list differs')
    matches = [item for item in saved['entries']
               if item.get('instance_key') == state.get('automatic_instance_key')]
    need(len(matches) == 1 and matches[0] == entry,
         'transition requires the exact original selected entry')
    need(entry.get('package') == state.get('target_package')
         and type(entry.get('user')) is int and type(state.get('target_user')) is int
         and entry['user'] == state['target_user'] and entry.get('compute') == 'npu',
         'transition target package, user or backend differs')
    profile = entry.get('profile')
    if profile is None:
        need(entry.get('package') == NOTES and entry.get('user') == 0
             and entry.get('user_serial') is None
             and entry.get('instance_key') == 'personal:0:com.motorola.stylus'
             and entry.get('display_mode') == 'personal_independent'
             and type(entry.get('uid')) is int and entry['uid'] == 10382
             and entry.get('signers') == ['be8804a55e9045a580d204979f6efb15c058731aa1021b78c046feab8ae76a26'],
             'transition personal Notes installation differs')
    else:
        need(type(profile) is dict and type(profile.get('wire')) is str,
             'transition canonical managed profile absent')
        actual = profile_wire(profile['wire'])
        need(profile == actual and actual['user'] == actual['serial'] == 10
             and entry['user'] == 10 and type(entry.get('user_serial')) is int
             and entry['user_serial'] == 10
             and (entry.get('package') in (CTRIP, XIAOMI) or managed_notes118_choice(entry, state))
             and actual['package'] == entry['package']
             and entry.get('uid') == actual['full_uid']
             and entry.get('signers') == actual['signers']
             and entry.get('display_mode') == 'profile_independent'
             and entry.get('instance_key') == 'profile:10:10:' + entry['package'],
             'transition full managed instance differs')
    digest = sha(fields(['hepta.auto-target-entry.v1', entry['instance_key'], entry['package'],
                         entry['display_mode'], to_profile, 'npu', str(entry['uid']), *entry['signers'],
                         profile['wire'] if profile else '']))
    need(entry.get('identity_sha256') == digest, 'transition selected entry digest differs')
    ordered = sorted(saved['entries'], key=lambda item: item['instance_key'])
    need(ordered == saved['entries']
         and len({item['instance_key'] for item in ordered}) == len(ordered),
         'transition saved list order or uniqueness differs')
    canonical = [SCHEMA, 'true']
    for item in ordered:
        canonical += [item['instance_key'], item['identity_sha256']]
    need(sha(fields(canonical)) == saved['list_sha256'],
         'transition saved list identity is not internally bound')
    need(configuration.get('compute') == 'npu'
         and type(configuration.get('context_tokens')) is int and configuration['context_tokens'] == 8192
         and type(configuration.get('threads')) is int and configuration['threads'] == 4
         and is_hash(configuration.get('sha256')),
         'transition current actual runtime differs')
    if configuration['profile'] == LFMVL:
        need(configuration.get('visual_mode') == 'tools', 'transition only accepts the reviewed VL tools runtime')
    return dict(schema='hepta.ordinary.pre-start-idle-runtime-transition.v1',
                from_profile=configuration['profile'], from_configuration_sha256=configuration['sha256'],
                to_saved_profile=to_profile, to_saved_compute='npu',
                selected_instance=entry['instance_key'], selected_identity_sha256=digest,
                owner_sha256=state['owner_sha256'], saved_target_list_sha256=saved['list_sha256'],
                original_input_once_idle_gate_required=True,
                actual_app_runtime_transaction_required=True,
                actual_new_runtime_generation_required=True,
                original_post_start_runtime_resolution_required=True,
                model_execution_authority=False, input_authority=False, automatic_retry=False)


GEMMA_CTRIP_OWNER = '在携程查询2026-11-30北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。'

def gemma_choice(entry, state):
    """One reviewed 2026-11-30 scope; never a model/input authority grant."""
    if entry.get('model_profile') != GEMMA:
        return False
    profile = entry.get('profile')
    need(type(profile) is dict and type(profile.get('wire')) is str,
         'Gemma4 visual requires the complete canonical managed profile')
    actual = profile_wire(profile['wire'])
    need(profile == actual and entry.get('package') == state.get('target_package') == CTRIP
         and entry.get('display_mode') == 'profile_independent'
         and entry.get('compute') == 'npu'
         and entry.get('instance_key') == state.get('automatic_instance_key')
             == 'profile:10:10:ctrip.android.view'
         and type(entry.get('user')) is int and type(state.get('target_user')) is int
         and entry['user'] == state['target_user'] == actual['user'] == 10
         and type(entry.get('user_serial')) is int
         and entry['user_serial'] == actual['serial'] == 10
         and entry.get('uid') == actual['full_uid'] and actual['package'] == CTRIP
         and state.get('owner') == GEMMA_CTRIP_OWNER
         and state.get('owner_sha256') == sha(GEMMA_CTRIP_OWNER.encode('utf-8'))
             == 'cffb76bb3fb79aac818c5fc7fd43cd1c06eb9e440b4ffa609b975f6a4cb70021',
         'Gemma4 visual scope requires the exact reviewed 11/30 owner and profile:10:10 Ctrip instance')
    return True

def selected(raw_xml, state):
    need(state.get('selection_mode') == 'automatic_saved_targets' and is_hash(state.get('automatic_list_sha256')),
         'explicit automatic operator binding required')
    value = snapshot(raw_xml)
    need(value['list_sha256'] == state['automatic_list_sha256'], 'saved automatic list changed')
    matches = [item for item in value['entries'] if item['instance_key'] == state.get('automatic_instance_key')]
    need(len(matches) == 1, 'one expected complete automatic instance required')
    entry = matches[0]
    need(entry['package'] == state.get('target_package') and type(state.get('target_user')) is int
         and entry['user'] == state['target_user'] and entry['user'] in (0, 10), 'operator target instance differs')
    if not lfm3vl_choice(entry, state) and not managed_notes118_choice(entry, state):
        require_original_selected_models(entry)
    gemma_choice(entry, state)
    mobi047_choice(entry, state)
    return dict(snapshot=value, entry=entry)


def runtime(raw, allow_lfm3vl_observe=False):
    need(type(allow_lfm3vl_observe) is bool, 'typed pre-Start observation context required')
    value = exact_json(raw)
    need(type(value) is dict, 'runtime configuration object required')
    schema = value.get('schema')
    expected = {'schema', 'compute', 'context_tokens', 'threads'}
    if schema in ('hepta.local-runtime.v2', 'hepta.local-runtime.v3'):
        expected.add('model_profile')
    if schema == 'hepta.local-runtime.v3':
        expected.add('visual_mode')
    need(schema in ('hepta.local-runtime.v1', 'hepta.local-runtime.v2', 'hepta.local-runtime.v3'), 'runtime schema differs')
    keys(value, expected)
    profile = value.get('model_profile', LFM)
    need(profile in (LFM, GUI, QWEN, QWEN_FRAQTL, LFM8, LFMVL, MOBI047, GEMMA) and value['compute'] == 'npu' and type(value['context_tokens']) is int
         and value['context_tokens'] == 8192 and type(value['threads']) is int and value['threads'] == 4,
         'current supported actual runtime configuration required')
    visual = profile in (GUI, LFMVL, GEMMA)
    need(visual == (schema == 'hepta.local-runtime.v3')
         and (not visual or value['visual_mode'] == 'tools'
              or (profile == LFMVL and allow_lfm3vl_observe and value['visual_mode'] == 'observe')),
         'visual tools mode differs')
    result = dict(profile=profile, compute='npu', context_tokens=8192, threads=4, sha256=sha(raw))
    if profile == LFMVL:
        need(value['visual_mode'] == 'tools', '11/28 LFM3-VL scope requires tools mode')
        result['visual_mode'] = value['visual_mode']
    if profile == GEMMA:
        need(value['visual_mode'] == 'tools', 'Gemma visual experiment requires explicit tools mode')
        result['visual_mode'] = value['visual_mode']
    return result


def ui(nodes, state, binding, configuration):
    def present(text, kind='android.widget.TextView', checked=None):
        rows = [n for n in nodes if n.get('class') == kind and n.get('visible') is True
                and n.get('enabled') is True and n.get('text') == text]
        need(len(rows) == 1 and (checked is None or rows[0].get('checked') is checked), 'fresh exact automatic UI field differs: ' + text)
    need(len([n for n in nodes if n.get('class') == 'android.widget.EditText' and n.get('text') == state['owner']
              and n.get('editable') is True and n.get('visible') is True and n.get('enabled') is True]) == 1,
         'one exact original task field required')
    present(AUTO_CHECKBOX, 'android.widget.CheckBox', True)
    present(BACKGROUND_SUMMARY)
    entry = binding['entry']
    if entry.get('model_profile') == GEMMA or configuration.get('profile') == GEMMA:
        need(gemma_choice(entry, state) and configuration.get('profile') == GEMMA
             and configuration.get('visual_mode') == 'tools',
             'Gemma requires its saved Ctrip preference and actual current tools runtime before Start')
    summary = '本次使用：' + entry['label'] + '；首选 ' + entry['model_label'] + '。手动起始应用保持不变。'
    present(summary)
    present('管理自动目标与首选模型（%d 个）' % len(binding['snapshot']['entries']), 'android.widget.Button')
    need(not any(n.get('class') == 'android.widget.Spinner' and n.get('visible') is True for n in nodes),
         'manual initial Spinner must be hidden in automatic mode')
    transition = pre_start_saved_runtime_transition(state, binding, configuration)
    texts = MODEL_UI[configuration['profile']]
    if configuration['profile'] == LFMVL:
        need(transition is not None or lfm3vl_choice(entry, state), 'current LFM3-VL is limited to its selected experiment or the exact reviewed idle saved-target transition')
        need(configuration.get('visual_mode') in ('observe', 'tools'), 'actual LFM3-VL visual mode absent')
        if configuration['visual_mode'] == 'observe':
            texts = (texts[0], '本地模型已导入 · 仅观察，不执行工具 · 无障碍已启用')
    if configuration['profile'] == MOBI047:
        need(transition is not None or mobi047_choice(entry, state), 'current Mobi047 requires its exact fresh Notes scope or the exact reviewed idle saved-target transition')
    for text in texts:
        present(text)
    return dict(selected_instance=entry['instance_key'], selected_identity_sha256=entry['identity_sha256'],
                saved_target_list_sha256=binding['snapshot']['list_sha256'], preferred_model_profile=entry['model_profile'],
                preferred_compute=entry['compute'], current_runtime=configuration, exact_summary=summary,
                pre_start_idle_runtime_transition=transition,
                saved_preferences_or_ui_grant_dispatch_authority=False)


def started(value, state, configuration):
    need(type(value) is dict and value.get('origin') == 'user_button'
         and value.get('instruction_sha256') == state.get('owner_sha256'), 'ordinary task source differs')
    binding = state.get('automatic_bound_choice')
    need(type(binding) is dict, 'automatic pre-Start evidence absent')
    entry = binding['entry']
    if gemma_choice(entry, state):
        need(configuration.get('profile') == GEMMA and configuration.get('visual_mode') == 'tools'
             and configuration.get('compute') == 'npu' and configuration.get('context_tokens') == 8192
             and configuration.get('threads') == 4, 'actual post-Start Gemma tools runtime required')
    if lfm3vl_choice(entry, state):
        need(configuration.get('profile') == LFMVL and configuration.get('visual_mode') == 'tools',
             'actual post-Start LFM3-VL tools runtime required')
    if mobi047_choice(entry, state):
        need(configuration.get('profile') == MOBI047 and configuration.get('compute') == 'npu'
             and configuration.get('context_tokens') == 8192 and configuration.get('threads') == 4,
             'actual post-Start Mobi047 Hexagon 8192/4 runtime required')
    request = value.get('background_request')
    need(type(request) is dict and request.get('mode') == 'background'
         and request.get('allowed_packages') == [entry['package']] and request.get('bootstrap_package') == entry['package']
         and request.get('bootstrap_model_issued') is False and request.get('main_display_fallback') is False
         and request.get('home_allowed') is False, 'actual singleton background request differs')
    selection = request.get('owner_task_selection')
    authorization = value.get('task_authorization')
    need(type(authorization) is dict and authorization.get('schema') == 'hepta.owner-task-authorization.v1'
         and authorization.get('instruction_sha256') == state['owner_sha256'], 'actual original authorization differs')
    target = authorization.get('execution_target')
    need(type(selection) is dict and selection.get('schema') == 'hepta.owner-task-app-selection.v1'
         and type(target) is dict and selection.get('recognition') == target.get('recognition') == 'owner_automatic_target_selection.v1'
         and selection.get('owner_sha256') == target.get('owner_sha256') == state['owner_sha256']
         and selection.get('original_ui_initial_package') == target.get('original_ui_initial_package') == entry['package']
         and selection.get('original_ui_allowed_packages') == target.get('original_ui_allowed_packages') == [entry['package']]
         and selection.get('effective_initial_package') == target.get('effective_initial_package') == entry['package']
         and selection.get('effective_allowed_packages') == target.get('effective_allowed_packages') == [entry['package']]
         and selection.get('effective_scope_within_selected_apps') is True
         and selection.get('effective_scope_strictly_smaller') is False and selection.get('initial_app_changed') is False
         and selection.get('changes_saved_preferences') is False and selection.get('grants_tool_authority') is False
         and selection.get('package_from_model_or_screen') is False and target.get('package_from_model_or_screen') is False
         and target.get('explicit_initial_selection') is True and target.get('business_verified') is False,
         'actual request selection differs from execution target')
    need(type(target) is dict and target.get('schema') == 'hepta.explicit-task-target.v1'
         and target.get('owner_sha256') == state['owner_sha256']
         and target.get('effective_initial_package') == entry['package']
         and target.get('effective_allowed_packages') == [entry['package']]
         and target.get('owner_rewritten') is False and target.get('grants_tool_authority') is False,
         'actual task target differs')
    proof = target.get('automatic_target_resolution')
    keys(proof, ('schema', 'selection_mode', 'resolution_sha256', 'owner_sha256', 'saved_target_list_sha256',
                 'selected_instance', 'selected_identity_sha256', 'display_mode', 'preferred_model_profile',
                 'preferred_compute', 'start_nonce', 'actual_runtime_generation_id', 'actual_runtime_configuration_sha256',
                 'recognition', 'manual_initial_preference_changed', 'model_or_screen_selected_target', 'grants_dispatch_authority'))
    need(proof['schema'] == RESOLUTION_SCHEMA and proof['selection_mode'] == 'owner_enabled_automatic_saved_targets'
         and proof['owner_sha256'] == state['owner_sha256']
         and proof['saved_target_list_sha256'] == state['automatic_list_sha256']
         and proof['selected_instance'] == state['automatic_instance_key']
         and proof['selected_identity_sha256'] == entry['identity_sha256']
         and proof['display_mode'] == entry['display_mode']
         and proof['preferred_model_profile'] == configuration['profile'] == entry['model_profile']
         and proof['preferred_compute'] == configuration['compute'] == 'npu'
         and proof['actual_runtime_configuration_sha256'] == configuration['sha256']
         and proof['manual_initial_preference_changed'] is False and proof['model_or_screen_selected_target'] is False
         and proof['grants_dispatch_authority'] is False, 'actual automatic target/runtime provenance differs')
    need(type(proof['recognition']) is str and proof['recognition']
         and all(type(proof[k]) is str and re.fullmatch('[0-9a-f]{32}', proof[k])
                 for k in ('start_nonce', 'actual_runtime_generation_id')), 'actual Start/runtime identity absent')
    digest = sha(fields([RESOLUTION_SCHEMA, state['owner_sha256'], state['automatic_list_sha256'],
                         entry['instance_key'], entry['identity_sha256'], entry['display_mode'], entry['model_profile'], 'npu',
                         proof['start_nonce'], proof['actual_runtime_generation_id'], configuration['sha256'], proof['recognition']]))
    need(proof['resolution_sha256'] == digest, 'actual automatic resolution digest differs')
    profile = entry['profile']
    if profile:
        need(request.get('profile_target_wire') == profile['wire']
             and request.get('profile_target_sha256') == profile['target_identity_sha256']
             and request.get('display_scope_mode') == 'public_own_group_no_credentials_v1', 'actual managed display request differs')
    else:
        need('profile_target_wire' not in request and 'profile_target_sha256' not in request
             and request.get('display_scope_mode') == 'public_own_group_personal_no_credentials_v1', 'actual personal display request differs')
    return dict(task_id=value.get('task_id'), automatic_resolution=proof, runtime=configuration,
                actual_background_request_read=True, grants_new_authority=False, automatic_retry=False)


# BEGIN exact managed Notes118 selected-scope addition
# This additional HOST selection is limited to one reviewed UTF-8 owner. It
# accepts only a complete saved profile:10:10 Notes identity, compiled Notes
# APK and LFM3 NPU preference. The original App still freshly verifies the
# installation, owner authorization, runtime generation and owned display.
# A preference or this function never grants a model request or an input.
MANAGED_NOTES118_OWNER = '在工作资料里的 Moto 笔记新建并保存一条笔记，正文为“HEPTA118 本地验收 20261203 R1”，从笔记列表重新打开核对正文。'
MANAGED_NOTES118_OWNER_SHA = 'e0531e59f52a499933c22da3250a60fdc0f7ac6713b74f70bc92ce67abf01b1b'


def managed_notes118_choice(entry, state):
    if entry.get('package') != NOTES or entry.get('profile') is None:
        return False
    need(state.get('selection_mode') == 'automatic_saved_targets'
         and state.get('owner') == MANAGED_NOTES118_OWNER
         and state.get('owner_sha256') == MANAGED_NOTES118_OWNER_SHA
         and sha(MANAGED_NOTES118_OWNER.encode('utf-8')) == MANAGED_NOTES118_OWNER_SHA,
         'managed Notes118 requires the exact reviewed immutable save/list/reopen owner')
    profile = entry['profile']
    need(type(profile) is dict and type(profile.get('wire')) is str,
         'managed Notes118 requires the complete canonical saved ProfileTarget')
    actual = profile_wire(profile['wire'])
    need(profile == actual and actual['package'] == NOTES
         and actual['user'] == actual['serial'] == 10 and actual['parent'] == 0
         and actual['kind'] == 'android.os.usertype.profile.MANAGED'
         and actual['apk_hashes'] == {'base': '0e1a52a937c04ec8df380bff3750ce4b345fa0d8d33683e5ae8aa08e70e94017'}
         and entry.get('package') == state.get('target_package') == NOTES
         and entry.get('instance_key') == state.get('automatic_instance_key')
             == 'profile:10:10:com.motorola.stylus'
         and type(entry.get('user')) is int and type(state.get('target_user')) is int
         and entry['user'] == state['target_user'] == 10
         and type(entry.get('user_serial')) is int and entry['user_serial'] == 10
         and type(entry.get('uid')) is int and entry['uid'] == actual['full_uid']
         and entry.get('signers') == actual['signers']
         and entry.get('display_mode') == 'profile_independent'
         and entry.get('model_profile') == LFM and entry.get('compute') == 'npu',
         'managed Notes118 exact saved user/serial/UID/APK/signer/model identity differs')
    digest = sha(fields(['hepta.auto-target-entry.v1', entry['instance_key'], NOTES,
                         'profile_independent', LFM, 'npu', str(actual['full_uid']),
                         *actual['signers'], actual['wire']]))
    need(entry.get('identity_sha256') == digest,
         'managed Notes118 complete saved entry identity differs')
    return True
# END exact managed Notes118 selected-scope addition
