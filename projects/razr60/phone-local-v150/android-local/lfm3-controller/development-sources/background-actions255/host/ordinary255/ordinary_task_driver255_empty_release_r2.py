#!/usr/bin/env python3
"""Explicit ordinary Hepta owner UI on a new isolated virtual display for each goal.
The host only opens/configures Hepta and presses reviewed owner controls. Business
App actions belong to Hepta's internal local model/tools. Import/--help do not
access a phone. Start is one-use and asynchronous preparation is reconciled.
"""
import argparse
import base64
from xml.etree import ElementTree as ET
import fcntl
import hashlib
import io
import json
import math
import os
from pathlib import Path
import re
import shlex
import stat
import subprocess
import sys
import time
import traceback
import types
import uuid

sys.dont_write_bytecode = True
PKG = 'org.trillionnium.hepta.local'
COMPONENT = PKG + '/' + PKG + '.BackgroundControlActivity'
SERIAL = 'ZY22LS7WZT'
DEX_SHA = 'fe8881466f4f59458ea94b490493d416e9b80c991bc67a784f70bbdff048b540'


LOCK = Path('/home/qq/.local/state/hepta/razr-operation.lock')
ADB = ['/usr/lib/android-sdk/platform-tools/adb', '-H', '127.0.0.1', '-P', '5037', '-s', SERIAL]
MAINCLASS = 'org.trillionnium.hepta.displayprobe.VirtualDisplayProbe'
SCHEMA = 'hepta.ordinary-owned-ui.v1'
PHYSICAL_OBSERVATION_POLICY = 'hepta.ordinary-physical-observation.v2'
BUSY = ('libhepta_local_runner.so', 'BackgroundDisplayBroker', 'libhepta_ui_venus',
        'libhepta_mobi', 'libhepta_local_vlm_runner.so', MAINCLASS)
RECOVERY_LABELS = {'清理上一次通用任务', '清理上一次后台空间', '确认中断并开始新会话', '确认并核验', '暂不确认'}
MODULE_PINS = {'policy_transport255_identity_r1.py': {'bytes': 14500, 'sha256': '515a6b84a0bac0f9ac06f8a6d4c35583886d08578f616144e84395a41fc47ddd'}, 'owned_session.py': {'bytes': 23706, 'sha256': 'cf2bb0f516c384e61dce202d0e040070956a652865c305d001d7caa595d795b3'}, 'physical_power.py': {'bytes': 11169, 'sha256': '6455eb0e6c0d93d2d3902a30de1643eb21e12faaae84619c236a050f9890f872'}, 'ui_common.py': {'bytes': 419, 'sha256': '06ce5cec1572437883d064c6e07cae69e92f53785339ddebf18d28285cd6901e'}, 'fresh_observation.py': {'bytes': 21615, 'sha256': '07c2e6426672e6b1f1142af48f0173715843bb9e1cdc1be226510f30eb5688e4'}}


def need(value, message):
    if not value:
        raise RuntimeError(message)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def encoded(value):
    return (json.dumps(value, ensure_ascii=False, indent=2) + '\n').encode()


def put(path, raw):
    with Path(path).open('xb') as stream:
        stream.write(raw)
        stream.flush()
        os.fsync(stream.fileno())


def regular(path, maximum=32 * 1024 * 1024):
    path = Path(path)
    a = path.lstat()
    need(path.is_absolute() and path.resolve() == path and stat.S_ISREG(a.st_mode)
         and a.st_nlink == 1 and 0 <= a.st_size <= maximum, 'canonical bounded regular file required')
    raw = path.read_bytes()
    b = path.lstat()
    keys = ('st_dev', 'st_ino', 'st_size', 'st_mtime_ns', 'st_ctime_ns')
    need(all(getattr(a, k) == getattr(b, k) for k in keys) and len(raw) == a.st_size,
         'file changed while being read')
    return raw


def reference(path):
    raw = regular(path)
    return {'path': str(path), 'bytes': len(raw), 'sha256': sha(raw)}


def read_reference(row):
    need(type(row) is dict and set(row) == {'path', 'bytes', 'sha256'}, 'exact file reference required')
    raw = regular(row['path'])
    need(len(raw) == row['bytes'] and sha(raw) == row['sha256'], 'referenced file changed')
    return raw


def load_protocol():
    global p, owned, transport, helper_api
    root = Path(__file__).resolve().parent / 'protocol'
    for name, pin in MODULE_PINS.items():
        raw = regular(root / name)
        need(len(raw) == pin['bytes'] and sha(raw) == pin['sha256'], 'original protocol source changed: ' + name)
    sys.path.insert(0, str(root))
    import fresh_observation as runtime_observation
    import owned_session
    import policy_transport255_identity_r1 as policy_transport
    from PIL import Image
    p, owned, transport = runtime_observation, owned_session, policy_transport
    owned.attach(p)
    helper_api = types.SimpleNamespace(PKG=PKG, sha=sha, encoded=encoded, put=put, Image=Image, io=io,
        reference=reference, read_reference=read_reference, persist=persist)


ACTIVATION_CONSUMER_SHA = '0e66e5bc38885dc367cf8efc4e533b64cfc7cd377146630a6404e328f74dce7c'
_activation_module = None


def activation_api():
    global _activation_module
    if _activation_module is None:
        path = Path(__file__).resolve().parent / 'ordinary_activation_consumer.py'
        raw = regular(path)
        need(sha(raw) == ACTIVATION_CONSUMER_SHA, 'ordinary activation consumer source changed')
        value = types.ModuleType('hepta_ordinary_activation_pinned')
        exec(compile(raw, str(path), 'exec'), value.__dict__)
        need(value.DEX_SHA == DEX_SHA, 'driver/activation DEX pins differ')
        _activation_module = value
    return _activation_module


def persist(session, state):
    raw = encoded(state)
    pending = session / ('STATE.' + uuid.uuid4().hex + '.tmp')
    put(pending, raw)
    os.replace(pending, session / 'STATE.json')
    fd = os.open(session, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(fd)
    finally:
        os.close(fd)


class Phone:
    def __init__(self, out, fd, state):
        self.out, self.fd, self.state = out, fd, state
        self.n = 0
        self.outer_display = state.get('display_id')
        self.scripts = set()
        self.input_token = None
        self.input_deadline = None
        self.env = {**os.environ, 'LC_ALL': 'C', 'LANG': 'C'}
        (out / 'commands').mkdir(mode=0o700)

    def lock_check(self):
        a, b = LOCK.lstat(), os.fstat(self.fd)
        need(stat.S_ISREG(a.st_mode) and a.st_nlink == 1 and a.st_uid == a.st_gid == 1000
             and stat.S_IMODE(a.st_mode) == 0o600 and
             (a.st_dev, a.st_ino, a.st_uid, a.st_gid, a.st_mode, a.st_nlink) ==
             (b.st_dev, b.st_ino, b.st_uid, b.st_gid, b.st_mode, b.st_nlink), 'shared operation mutex changed')
        need(Path('/proc/sys/kernel/random/boot_id').read_text().strip() == self.state['host_boot'], 'host rebooted')

    def wire(self, argv, label, timeout=20, allowed=(0,), deadline=None):
        self.lock_check()
        if deadline is not None:
            timeout = min(timeout, deadline - time.monotonic())
        need(timeout > 0, 'operation deadline expired')
        self.n += 1
        start = time.monotonic()
        try:
            value = subprocess.run(ADB + argv, stdin=subprocess.DEVNULL, env=self.env,
                                   capture_output=True, timeout=timeout)
            rc, stdout, stderr = value.returncode, value.stdout, value.stderr
        except subprocess.TimeoutExpired as error:
            rc, stdout, stderr = None, error.stdout or b'', error.stderr or b''
        stem = self.out / 'commands' / ('%04d-' % self.n + re.sub('[^a-zA-Z0-9-]', '-', label)[:60])
        put(stem.with_suffix('.stdout'), stdout)
        put(stem.with_suffix('.stderr'), stderr)
        put(stem.with_suffix('.json'), encoded({'argv': ADB + argv, 'exit_code': rc,
            'host_started_monotonic': start, 'host_finished_monotonic': time.monotonic(),
            'automatic_retry': False}))
        need(rc in allowed, label + ': return=' + str(rc) + '; no automatic retry')
        need(len(stdout) <= 20 * 1024 * 1024, 'complete command output exceeds bound')
        self.lock_check()
        return rc, stdout

    def allow(self, cmd):
        need(type(cmd) is list and cmd and all(type(v) is str and '\x00' not in v for v in cmd), 'invalid argv')
        remote = self.state['remote']
        if cmd[0] == 'input':
            activation_api().input_admission(self.state, self.outer_display)
            need(self.outer_display == self.state['display_id'] > 1
                 and cmd == self.input_token and cmd[:3] == ['input', '-d', str(self.outer_display)]
                 and len(cmd) >= 4, 'input must use one reviewed owned-display token')
            if cmd[3] == 'tap':
                need(len(cmd) == 6, 'owned tap argv differs')
            elif cmd[3] == 'swipe':
                record = self.state.get('last_input', {})
                need(record.get('kind') in ('SETTINGS_LIST_SCROLL', 'HEPTA_MAIN_DIAGNOSTIC_SCROLL')
                     and record.get('duration_ms') == 250
                     and record.get('dispatch_outcome') == 'UNKNOWN_UNTIL_COMMAND_COMPLETES'
                     and not self.state.get('start_attempted'),
                     'swipe requires the current single-use exact Hepta scroll receipt')
                swipe = settings_swipe_command if record['kind'] == 'SETTINGS_LIST_SCROLL' else main_swipe_command
                need(cmd == swipe(self.state, record.get('target'), record.get('direction'),
                     record.get('x'), record.get('y'), record.get('end_x'), record.get('end_y')),
                     'swipe differs from the exact reviewed Hepta scroll gesture')
            else:
                raise RuntimeError('only owned taps and the two exact Hepta scroll kinds are admitted')
            self.input_token = None
        elif cmd[0] == 'am':
            need(cmd == launch_command(self.state), 'only a new explicit Hepta ordinary prefill launch is allowed')
        elif cmd[0] == 'touch':
            need(cmd in [['touch', remote + '/' + name] for name in ('observe', 'stop')], 'foreign marker')
        elif cmd[0] == 'mkdir':
            need(cmd == ['mkdir', '-m', '700', remote] or cmd == ['mkdir', '-m', '700', self.state.get('capability_remote')], 'only this fresh helper or capability directory may be made')
        elif cmd[:2] == ['sh', '-c']:
            need(len(cmd) == 3 and cmd[2] in self.scripts, 'unregistered helper/read script')
        elif cmd[:2] == ['run-as', PKG]:
            proc = [['run-as', PKG, 'su', '-c', shlex.join(['cat', '/proc/' + str(self.state.get('pid')) + '/' + name])]
                    for name in ('stat', 'status', 'cmdline')]
            need(cmd == ['run-as', PKG, 'id', '-u'] or cmd in proc or
                 len(cmd) == 5 and cmd[2:4] in (['su', '-c'], ['sh', '-c']) and cmd[4] in self.scripts,
                 'unregistered app/root operation')
        else:
            need(cmd[0] in ('getprop', 'cat', 'head', 'dumpsys', 'ps', 'sha256sum', 'pm', 'cmd'),
                 'operation is outside explicit reads or owned helper actions')

    def command(self, cmd, label, timeout=20, allowed=(0,)):
        self.allow(cmd)
        prefix = '[ "$(getprop ro.serialno)" = ' + shlex.quote(SERIAL) + ' ] || exit 97; '
        if self.state.get('phone_boot'):
            prefix += '[ "$(cat /proc/sys/kernel/random/boot_id)" = ' + shlex.quote(self.state['phone_boot']) + ' ] || exit 98; '
        deadline = self.input_deadline if cmd[0] == 'input' else None
        return self.wire(['shell', '-T', prefix + 'exec ' + shlex.join(cmd)], label, timeout, allowed, deadline)

    def private(self, relative, optional=False):
        fixed = ('files/control-session.json', 'files/control-session.interrupted.json',
                 'files/background-session.active.json', 'files/web-helper.active.json',
                 'files/background-permission-interrupted.json', 'files/qualification-scope.json',
                 'files/model/runtime-config.json', 'shared_prefs/background-ui-choice-v1.xml',
                 'shared_prefs/background-auto-targets-v1.xml')
        allowed_task = self.state.get('business_task_id') or self.state.get('observed_control_task_id')
        task_path = 'files/control-tasks/' + str(allowed_task) + '/result.json'
        need(relative in fixed or (type(allowed_task) is str and re.fullmatch('[0-9a-f]{32}', allowed_task)
             and relative == task_path), 'private read is outside current App/session scope')
        quoted = shlex.quote(relative)
        script = ('if [ -f ' + quoted + ' ] && [ ! -L ' + quoted + ' ]; then head -c 4194305 ' + quoted +
                  '; elif [ -e ' + quoted + ' ] || [ -L ' + quoted + ' ]; then exit 41; else exit 40; fi')
        self.scripts.add(script)
        rc, raw = self.command(['run-as', PKG, 'sh', '-c', script], 'private-read', allowed=(0, 40) if optional else (0,))
        need(rc == 40 or len(raw) <= 4194304, 'private read incomplete')
        return None if rc == 40 else raw

    def installed(self):
        _, boot = self.command(['cat', '/proc/sys/kernel/random/boot_id'], 'phone-boot')
        current_boot = boot.decode().strip()
        need(re.fullmatch('[0-9a-f-]{36}', current_boot), 'phone boot unavailable')
        if not self.state.get('phone_boot'):
            self.state['phone_boot'] = current_boot
        need(current_boot == self.state['phone_boot'], 'phone epoch changed')
        _, raw = self.command(['pm', 'path', PKG], 'installed-path')
        rows = raw.decode().splitlines()
        need(len(rows) == 1 and re.fullmatch(r'package:/data/app/[^\r\n]+/base\.apk', rows[0]), 'one actual base APK required')
        path = rows[0][8:]
        _, raw = self.command(['sha256sum', path], 'installed-apk')
        need(raw.decode().split()[0] == self.state['apk_sha256'], 'installed expected APK differs')
        _, version_raw = self.command(['dumpsys', 'package', PKG], 'installed-version')
        versions = re.findall(rb'(?m)^\s*versionCode=(\d+)\b', version_raw)
        need(len(versions) == 1 and int(versions[0]) == self.state['version_code'], 'installed version code differs')
        names = re.findall(rb'(?m)^\s*versionName=([^\s]+)\s*$', version_raw)
        need(len(names) == 1 and names[0].decode() == self.state['version_name'], 'installed version name differs')
        _, raw = self.command(['run-as', PKG, 'id', '-u'], 'installed-uid')
        need(raw.strip() == b'10481', 'Hepta UID differs')
        return {'serial': SERIAL, 'phone_boot': current_boot, 'apk_sha256': self.state['apk_sha256'], 'uid': 10481, 'apk_path': path, 'version_code': self.state['version_code'], 'version_name': self.state['version_name']}


def preferences(raw):
    need(raw is not None and len(raw) <= 65536 and b'<!DOCTYPE' not in raw and b'<!ENTITY' not in raw,
         'plain bounded App preferences required')
    root = ET.fromstring(raw)
    need(root.tag == 'map', 'preference root differs')
    values = {}
    for node in root:
        key = node.get('name')
        need(key and key not in values, 'duplicate preference key')
        if node.tag == 'boolean':
            need(node.get('value') in ('true', 'false'), 'invalid boolean preference')
            values[key] = node.get('value') == 'true'
        elif node.tag == 'string':
            values[key] = node.text or ''
    return values


def require_idle(observation):
    control = observation.get('control')
    need(type(control) is dict and control.get('running') is False and control.get('pending') is False
         and control.get('blocked') is False and control.get('cleanup_known') is True,
         'App is not truly idle with known cleanup')
    need(control.get('background_lease_unreleased') is not True and control.get('web_helper_lease_unreleased') is not True,
         'App lease remains unresolved')
    need(not observation.get('markers'), 'App has an active lease, interruption, permission or diagnostic scope marker')
    return control


def require_same_task(control, state, local_required=True):
    need(type(control) is dict and control.get('task_id') == state.get('business_task_id')
         and control.get('origin') == 'user_button' and control.get('instruction_sha256') == state['instruction_sha256'],
         'current task is not this ordinary instruction')
    if local_required:
        need(control.get('external_model') is False, 'current task is not proven local-model-only')
    return control


def runtime_configuration(value):
    # Match the production ordinary settings contract: text selected() writes v2,
    # whereas visual selections write v3 and require an explicit visual_mode.
    text_profiles = {
        'lfm3-1.7b-qad-q4_0', 'lfm2.5-8b-a1b-q4_0', 'qwen3.5-4b-q4_0',
        'qwen3.5-4b-fraqtl-q4_0-v2', 'minicpm47-35b-a3b-mobi047'}
    visual_profiles = {
        'gui-owl-1.5-4b-instruct-i1-q4_0', 'lfm3-vl-2b-qad-q4_0', 'gemma4-e2b-qat-q4_0-vl', 'sico-gui-4b-q4_0'}
    need(type(value) is dict and value.get('schema') in ('hepta.local-runtime.v2', 'hepta.local-runtime.v3'),
         'current ordinary local runtime schema differs')
    visual = value['schema'] == 'hepta.local-runtime.v3'
    keys = {'schema', 'model_profile', 'compute', 'context_tokens', 'threads'}
    if visual:
        keys.add('visual_mode')
    need(set(value) == keys, 'current local runtime fields differ from the production schema')
    need(type(value.get('model_profile')) is str
         and value['model_profile'] in (visual_profiles if visual else text_profiles)
         and value.get('compute') in ('gpu', 'npu')
         and type(value.get('context_tokens')) is int and value['context_tokens'] in (4096, 8192)
         and type(value.get('threads')) is int and 1 <= value['threads'] <= 8,
         'current local runtime configuration is incomplete or outside ordinary settings')
    if visual:
        need(value['visual_mode'] in ('observe', 'tools') and value['compute'] == 'npu'
             and value['context_tokens'] == 8192 and value['threads'] == 4,
             'visual runtime mode or fixed hardware configuration differs')
        need(value['model_profile'] != 'gemma4-e2b-qat-q4_0-vl' or value['visual_mode'] == 'tools',
             'Gemma visual configuration requires explicit tools mode')
    if value['model_profile'] == 'minicpm47-35b-a3b-mobi047':
        need(value['compute'] == 'npu' and value['context_tokens'] == 8192 and value['threads'] == 4,
             'Mobi047 ordinary runtime hardware configuration differs')
    return value


def runtime_tools_mode(value):
    config = runtime_configuration(value)
    # A validated production v2 text config has no visual observation-only mode.
    # Keep the original serialized bytes/schema; do not invent a visual_mode field.
    return config['schema'] == 'hepta.local-runtime.v2' or config['visual_mode'] == 'tools'



def profile_wire_identity(wire):
    need(type(wire) is str and re.fullmatch('[A-Za-z0-9_-]+', wire)
         and len(wire) % 4 != 1, 'profile target wire must be unpadded URL-safe Base64')
    raw = base64.b64decode(wire + '=' * ((-len(wire)) % 4), altchars=b'-_', validate=True)
    need(base64.urlsafe_b64encode(raw).rstrip(b'=').decode('ascii') == wire,
         'profile target wire encoding is not canonical')
    cursor = 0
    def number(size):
        nonlocal cursor
        need(cursor + size <= len(raw), 'profile target wire is truncated')
        value = int.from_bytes(raw[cursor:cursor + size], 'big', signed=True)
        cursor += size
        return value
    def text_field():
        nonlocal cursor
        length = number(2)
        need(0 <= length <= 8192 and cursor + length <= len(raw), 'profile target string is truncated')
        value = raw[cursor:cursor + length].decode('utf-8')
        cursor += length
        return value
    need(text_field() == 'hepta.profile-target.v1', 'profile target schema differs')
    user, serial, parent_user = number(4), number(8), number(4)
    user_type, full_uid, package, component_name = text_field(), number(4), text_field(), text_field()
    need(user > 0 and serial >= 0 and parent_user == 0 and user_type == 'android.os.usertype.profile.MANAGED'
         and full_uid // 100000 == user and component_name.startswith(package + '/'),
         'saved managed target identity differs')
    return {'user': user, 'serial': serial, 'parent_user': parent_user, 'uid': full_uid, 'package': package,
            'component': component_name, 'wire_bytes_sha256': sha(raw)}


def read_start_settings(phone, state, out, label):
    background_raw = phone.private('shared_prefs/background-ui-choice-v1.xml')
    background = preferences(background_raw)
    put(out / (label + '-background-preferences.xml'), background_raw)
    need(background.get('enabled') is True, 'background display operation must be enabled in the App')
    config_raw = phone.private('files/model/runtime-config.json')
    config = runtime_configuration(json.loads(config_raw))
    put(out / (label + '-runtime-config.json'), config_raw)
    refs = {'background': reference(out / (label + '-background-preferences.xml')),
            'runtime': reference(out / (label + '-runtime-config.json'))}
    selected = None
    selected_profile_target_wire = None
    if state['selection_mode'] == 'automatic':
        raw = phone.private('shared_prefs/background-auto-targets-v1.xml')
        put(out / (label + '-automatic-preferences.xml'), raw)
        settings = preferences(raw).get('settings')
        need(type(settings) is str and len(settings.encode()) <= 65536, 'saved automatic target settings missing')
        snapshot = json.loads(settings)
        need(snapshot.get('schema') == 'hepta.background-auto-targets.v1' and snapshot.get('automatic') is True
             and type(snapshot.get('targets')) is list and re.fullmatch('[0-9a-f]{64}', str(snapshot.get('sha256'))),
             'owner-enabled automatic target list is missing or malformed')
        matches = []
        for entry in snapshot['targets']:
            if entry.get('package') != state['target_package']:
                continue
            if entry.get('display_mode') == 'personal_independent':
                user = 0
                need(type(entry.get('uid')) is int and 10000 <= entry['uid'] < 100000, 'personal target UID missing')
            elif entry.get('display_mode') == 'profile_independent':
                identity = profile_wire_identity(entry.get('profile_target_wire'))
                need(identity['package'] == entry['package'], 'managed target package differs')
                user = identity['user']
            else:
                raise RuntimeError('selected target does not use an independent display')
            if user == state['target_user']:
                matches.append(entry)
        need(len(matches) == 1, 'one exact saved App instance must match the requested target')
        selected = matches[0]
        selected_profile_target_wire = selected.get('profile_target_wire')
        need(type(selected.get('model_profile')) is str and selected['model_profile']
             and selected.get('compute') in ('gpu', 'npu')
             and re.fullmatch('[0-9a-f]{64}', str(selected.get('identity_sha256'))),
             'saved automatic target must select a local GPU or NPU model')
        preferred_profile, preferred_compute = selected['model_profile'], selected['compute']
        refs['automatic'] = reference(out / (label + '-automatic-preferences.xml'))
    else:
        choice = json.loads(background.get('selection', 'null'))
        need(type(choice) is dict and choice.get('initial') == state['target_package']
             and type(choice.get('packages')) is list, 'explicit saved initial target differs')
        personal = background.get('independent_personal_display') is True
        managed = background.get('independent_profile_display') is True
        need(personal != managed and (personal if state['target_user'] == 0 else managed),
             'explicit target must use the correct independent display mode')
        matches = [e for e in choice['packages'] if e.get('package') == state['target_package']]
        need(len(matches) == 1 and type(matches[0].get('uid')) is int
             and matches[0]['uid'] // 100000 == state['target_user'], 'explicit target full UID differs')
        selected = matches[0]
        if state['target_user'] != 0:
            selected_profile_target_wire = choice.get('profile_target_wire')
            identity = profile_wire_identity(selected_profile_target_wire)
            need(identity['user'] == state['target_user'] and identity['package'] == state['target_package'],
                 'explicit managed target wire differs')
        preferred_profile, preferred_compute = config['model_profile'], config['compute']
        need(preferred_compute in ('gpu', 'npu'), 'manual task must use local GPU or NPU compute')
    if state.get('expected_profile'):
        need(preferred_profile == state['expected_profile'], 'configured preferred model differs from this explicit test')
    if state.get('expected_compute'):
        need(preferred_compute == state['expected_compute'], 'configured preferred compute differs from this explicit test')
    value = {'mode': state['selection_mode'], 'target_package': state['target_package'], 'target_user': state['target_user'],
             'selected_entry': selected, 'selected_profile_target_wire': selected_profile_target_wire,
             'profile_wire_host_validation': 'identity_prefix_and_full_wire_equality_only_not_installation_authority',
             'preferred_profile': preferred_profile, 'preferred_compute': preferred_compute,
             'current_runtime': config, 'files': refs, 'App_still_performs_installation_scope_and_runtime_validation': True}
    put(out / (label + '-start-settings.json'), encoded(value))
    return value


# MainActivity's automatic idle presentation prefixes only the saved configuration.
# The target-specific model is independently bound by read_start_settings().
_SAVED_MODEL_DISPLAY_NAMES = ('LFM3-1.7B', 'MiniCPM5-2B', 'Spark-X2.6-4B', 'Gemma 4 E4B QAT', 'Gemma 4 E2B QAT', 'Nemotron 3.5 Bolt E4B（实验）', 'LFM2.5-8B-A1B（实验）', 'LFM3-VL 2B（视觉候选）', 'Sico-GUI 4B（视觉实验）', 'GUI-Owl 1.5 4B（视觉候选）', 'Gemma 4 E2B（视觉实验）', 'Qwen 3.5 4B（实验）', 'Qwen 3.5 4B fraQtl v2（实验）', 'Qwen 3.5 9B（实验）', 'Bonsai 2 9B（实验）', 'Orvena 4B（实验）', 'Nanbeige4.2 3B（实验）', 'MiniCPM-V 4.7 35B-A3B（专家流式实验）')


def start_readiness_visible(node, state):
    ready = ('本地模型已导入 · 无障碍已启用',
             '本地模型已导入 · 本地视觉工具模式 · 无障碍已启用')
    text = node.get('text')
    if text in ready:
        return True
    if (state.get('selection_mode') != 'automatic' or node.get('class') != 'android.widget.TextView'
            or node.get('visible') is not True):
        return False
    return any(text == '已保存配置 ' + name + ' · ' + suffix
               for name in _SAVED_MODEL_DISPLAY_NAMES for suffix in ready)


def require_start_ui(observation, state):
    nodes = focused(observation, state)
    fields = [n for n in nodes if n.get('class') == 'android.widget.EditText'
              and n.get('editable') is True and n.get('visible') is True and n.get('text') == state['instruction']]
    need(len(fields) == 1, 'the reviewed visible instruction must equal this new goal exactly')
    need(any(start_readiness_visible(n, state) for n in nodes),
         'ordinary local model/accessibility readiness is not visible')


def reconcile_business(observation, state, validate_runtime=True):
    control = observation.get('control', {})
    if not state.get('start_attempted'):
        return {'start_attempted': False, 'task_id': None}
    task = control.get('task_id')
    if not state.get('business_task_id') and type(task) is str and re.fullmatch('[0-9a-f]{32}', task) and task != state.get('pre_start_task_id'):
        need(control.get('origin') == 'user_button' and control.get('instruction_sha256') == state['instruction_sha256']
             and control.get('app_uid') == 10481, 'new task is not this ordinary instruction/App UID')
        state['business_task_id'] = task
        state['business_start_observed'] = True
    if state.get('business_task_id') and task == state['business_task_id']:
        require_same_task(control, state, local_required=validate_runtime)
        if not validate_runtime:
            return {'start_attempted': True, 'start_confirmed': True, 'task_id': task,
                    'status': control.get('status'), 'running': control.get('running'), 'pending': control.get('pending'),
                    'stop_identity_only': True, 'runtime_qualification_claimed': False}
        config = runtime_configuration(observation.get('runtime'))
        selected = state['start_settings']
        need(config['model_profile'] == selected['preferred_profile'] and config['compute'] == selected['preferred_compute']
             and config['compute'] in ('gpu', 'npu') and config['context_tokens'] == 8192 and config['threads'] == 4
             and runtime_tools_mode(config), 'started runtime does not match captured preferred local tools configuration')
        target = require_started_target(control, state)
        state['started_target_observed'] = target
        state['started_runtime_observed'] = config
        state['last_business_status'] = control.get('status')
        return {'start_attempted': True, 'start_confirmed': True, 'task_id': task,
                'status': control.get('status'), 'running': control.get('running'), 'pending': control.get('pending'),
                'blocked': control.get('blocked'), 'cleanup_known': control.get('cleanup_known'),
                'runtime': config, 'selected_target': target, 'business_result_claimed': False}
    return {'start_attempted': True, 'start_confirmed': bool(state.get('business_task_id')),
            'task_id': state.get('business_task_id'), 'status': 'AWAITING_ORIGINAL_START_RECONCILIATION',
            'automatic_retry': False, 'business_result_claimed': False}


def require_started_target(control, state):
    request = control.get('background_request')
    package, user = state['target_package'], state['target_user']
    need(type(request) is dict and request.get('mode') == 'background'
         and request.get('bootstrap_package') == package and request.get('allowed_packages') == [package],
         'started background scope is not this exact target package')
    need(all(request.get(key) is False for key in ('main_display_fallback', 'home_allowed', 'bootstrap_model_issued'))
         and request.get('display_scope_mode_source') == 'immutable_start_selection'
         and request.get('display_scope_mode_grants_authority') is False,
         'started task does not retain isolated owner-selected display provenance')
    mode = 'public_own_group_no_credentials_v1' if user else 'public_own_group_personal_no_credentials_v1'
    need(request.get('display_scope_mode') == mode, 'started task display/user mode differs')
    selection = request.get('owner_task_selection')
    need(type(selection) is dict and selection.get('schema') == 'hepta.owner-task-app-selection.v1'
         and selection.get('owner_sha256') == state['instruction_sha256']
         and selection.get('effective_initial_package') == package
         and selection.get('effective_allowed_packages') == [package]
         and selection.get('effective_scope_within_selected_apps') is True
         and selection.get('package_from_model_or_screen') is False
         and selection.get('grants_tool_authority') is False,
         'started target is not bound to the same original owner instruction')
    expected_wire = state['start_settings'].get('selected_profile_target_wire')
    if user:
        need(type(expected_wire) is str and request.get('profile_target_wire') == expected_wire,
             'started managed App installation differs from the exact saved instance')
        identity = profile_wire_identity(expected_wire)
        need(identity['user'] == user and identity['package'] == package
             and request.get('profile_target_sha256') == identity['wire_bytes_sha256'],
             'started managed target identity is incomplete')
    else:
        need('profile_target_wire' not in request and 'profile_target_sha256' not in request,
             'personal target unexpectedly has a managed-profile identity')
        identity = {'user': 0, 'package': package, 'uid': state['start_settings']['selected_entry']['uid']}
    return {'source': 'current_control_session_background_request',
            'target': identity, 'display_scope_mode': mode,
            'App_still_performs_full_installation_and_dispatch_validation': True}


def idle_ui_proof(phone, state, out, app):
    require_idle(app)
    receipt = json.loads(read_reference(state['latest_inspection']))
    observation = json.loads(read_reference(receipt['observation']))
    controls = [node for node in focused(observation, state)
                if node.get('text') == '选择本地模型' and node.get('visible') is True
                and node.get('enabled') is True and node.get('clickable') is True]
    need(len(controls) == 1, 'current visible enabled Select Local Model control is not unique')
    control = {key: controls[0].get(key) for key in
        ('window_id', 'package', 'class', 'id', 'text', 'bounds', 'visible', 'enabled', 'clickable')}
    review = Path(receipt['observation']['path']).parent
    policy_paths = sorted(review.glob('policy-capture*.json'))
    need(policy_paths and (review / 'policy-capture.json').is_file(), 'live helper policy receipt missing')
    value = {'schema': 'hepta.ordinary-idle-ui-observation.v1',
        'serial': SERIAL, 'package': PKG, 'app_uid': 10481, 'phone_boot': state['phone_boot'],
        'apk_sha256': state['apk_sha256'], 'version_code': state['version_code'],
        'verified_at_utc': time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime()),
        'session_id': state['session_id'], 'observed_host_monotonic': time.monotonic(),
        'inspection': state['latest_inspection'], 'raw_accessibility_json': receipt['observation'],
        'raw_frame': receipt['frame'], 'model_control': control, 'app_observation': app,
        'helper': {key: state.get(key) for key in
            ('remote', 'pid', 'helper_process_identity', 'generation', 'display_id', 'display_group_id', 'display_name',
             'bound_display_readback', 'bound_screen_power_lease', 'host_boot', 'phone_boot', 'task')},
        'helper_dex_sha256': DEX_SHA, 'ordinary_activation': state['ordinary_activation'],
        'live_helper_policy_files': [reference(path) for path in policy_paths],
        'current_app_idle_and_no_captured_marker': True,
        'benchmark_complete_admission_claimed': False,
        'remaining_benchmark_checks': ['current native and diagnostic process inventory',
            'runtime-settings and controller transaction sidecars',
            'Android low-memory status', 'current files/native-library/APK/runner binding',
            'fresh exact helper PID UID start-ticks generation display and deadline revalidation']}
    path = out / 'IDLE-UI-OBSERVATION.json'
    put(path, encoded(value))
    return reference(path)

def unchanged_stop_pixels(receipt, actual, selected):
    left, top, right, bottom = map(int, selected['bounds'].split())
    with helper_api.Image.open(io.BytesIO(read_reference(receipt['frame']))) as old, \
         helper_api.Image.open(io.BytesIO(read_reference(actual['frame']))) as fresh:
        need(old.size == fresh.size == (720, 1280), 'review frame geometry changed')
        a = old.convert('RGBA').crop((left, top, right, bottom)).tobytes()
        b = fresh.convert('RGBA').crop((left, top, right, bottom)).tobytes()
        need(a == b and a, 'the reviewed Stop control changed visually')
    return {'scope': 'exact_reviewed_stop_control_pixels', 'bounds': selected['bounds'],
            'rgba_sha256': sha(a), 'whole_frame_equal': receipt['frame']['sha256'] == actual['frame']['sha256']}


def app_observation(phone, out, label):
    values = {'markers': {}, 'files': {}}
    raw = phone.private('files/control-session.json', True)
    if raw is not None:
        put(out / (label + '-control.json'), raw)
        values['control'] = json.loads(raw)
        values['files']['control'] = reference(out / (label + '-control.json'))
    control = values.get('control', {})
    task = control.get('task_id')
    if type(task) is str and re.fullmatch('[0-9a-f]{32}', task):
        phone.state['observed_control_task_id'] = task
    for name in ('background-session.active.json', 'web-helper.active.json',
                 'control-session.interrupted.json', 'background-permission-interrupted.json',
                 'qualification-scope.json'):
        raw = phone.private('files/' + name, True)
        if raw is not None:
            path = out / (label + '-' + name)
            put(path, raw)
            values['markers'][name] = json.loads(raw)
            values['files'][name] = reference(path)
    known = phone.state.get('business_task_id') or phone.state.get('observed_control_task_id')
    if type(known) is str and re.fullmatch('[0-9a-f]{32}', known):
        raw = phone.private('files/control-tasks/' + known + '/result.json', True)
        if raw is not None:
            path = out / (label + '-task-result.json')
            put(path, raw)
            values['task_result'] = json.loads(raw)
            values['files']['task_result'] = reference(path)
    raw = phone.private('files/model/runtime-config.json', True)
    if raw is not None:
        path = out / (label + '-runtime-config.json')
        put(path, raw)
        values['runtime'] = json.loads(raw)
        values['files']['runtime'] = reference(path)
    put(out / (label + '-summary.json'), encoded(values))
    return values


def _physical_once(phone, out, label):
    value = p.main_snapshot(phone, out, helper_api, label)
    p.require_no_escape(value)
    _, power_raw = phone.command(['dumpsys', 'power'], label + '-power')
    put(out / (label + '-power.txt'), power_raw)
    power = p.physical_power.parse_snapshot((out / (label + '-displays.txt')).read_text(), power_raw.decode())
    for display in (0, 1):
        need(power['displays'][display]['type'] == 'INTERNAL', 'physical display identity unavailable')
    activities = (out / (label + '-activities.txt')).read_bytes()
    recent = (out / (label + '-recents.txt')).read_bytes()
    snapshot = p.outer_recent.projection(recent, activities, phone.state['phone_boot'], p.strict_main_task_ids)
    put(out / (label + '-parsed.json'), encoded({'physical': value, 'power': power, 'tasks': snapshot}))
    if phone.state.get('physical_baseline'):
        p.require_main_unchanged(phone.state['physical_baseline'], value)
    return {'physical': value, 'power': power, 'tasks': snapshot}


def _physical_recheck_deadline(state, began, inspection):
    started = state.get('host_started_monotonic')
    need(type(started) in (int, float) and math.isfinite(started) and 0 <= started <= began,
         'original helper observation lifetime is unknown')
    deadlines = [began + 20, started + 900]
    if inspection is not None:
        receipt = json.loads(read_reference(inspection))
        need(all(receipt.get(k) == state.get(k) for k in
                 ('session_id', 'generation', 'display_id', 'task', 'host_boot', 'phone_boot', 'apk_sha256')),
             'original reviewed observation identity differs')
        observed = receipt.get('observed_host_monotonic')
        need(type(observed) in (int, float) and math.isfinite(observed) and 0 <= observed <= began,
             'original reviewed observation clock is unknown')
        deadlines.append(observed + 120)
    return min(deadlines)


def _physical_hard_refusal(state, error):
    state['physical_change_latched'] = True
    state['physical_guard_kind'] = ('CONFIRMED_ISOLATION_VIOLATION' if isinstance(error, p.IsolationViolation)
                                    else 'UNCLASSIFIED_HARD_REFUSAL')
    state['physical_guard_error'] = type(error).__name__ + ': ' + str(error)


def physical(phone, out, label):
    need(phone.state.get('physical_observation_policy') == PHYSICAL_OBSERVATION_POLICY,
         'new physical observation policy requires its own new controller session')
    need(not phone.state.get('physical_change_latched'), 'previous physical refusal remains latched; no conversion or reset')
    began = time.monotonic()
    inspection = phone.state.get('latest_inspection')
    try:
        return _physical_once(phone, out, label)
    except p.ObservationIncoherent as error:
        # The original action always fails. A coherent diagnostic recheck is
        # not a replacement inspection and cannot continue tap/Start/release.
        phone.state['latest_inspection'] = None
        phone.state['physical_guard_kind'] = 'INCOHERENT_READ'
        phone.state['physical_guard_error'] = type(error).__name__ + ': ' + str(error)
        record = {'schema': 'hepta.ordinary-physical-read-recheck.v1', 'initial_error': str(error),
                  'initial_details': error.details, 'initial_host_monotonic': began,
                  'original_inspection': inspection, 'current_action_refused': True,
                  'input_replayed': False, 'baseline_reset': False, 'maximum_rechecks': 1,
                  'recheck_attempted': False, 'recheck_read_commands': 0}
        phone.state['physical_observation_recheck'] = record
        saved_command = phone.command
        try:
            deadline = _physical_recheck_deadline(phone.state, began, inspection)
            record['original_bound_deadline_monotonic'] = deadline
            if time.monotonic() >= deadline:
                record['status'] = 'NOT_ATTEMPTED_ORIGINAL_DEADLINE_EXPIRED'
            else:
                directory = out / (label + '-read-only-recheck')
                directory.mkdir(mode=0o700)
                allowed = {('dumpsys', 'window', 'displays'), ('dumpsys', 'window', 'windows'),
                           ('dumpsys', 'activity', 'activities'), ('dumpsys', 'display'),
                           ('dumpsys', 'activity', 'recents'), ('dumpsys', 'power')}
                def bounded_read(argv, read_label, **kwargs):
                    need(tuple(argv) in allowed and record['recheck_read_commands'] < 8,
                         'physical recheck may only complete the one original read census')
                    left = deadline - time.monotonic()
                    if left <= 0:
                        raise p.ObservationIncoherent('original read-only recheck deadline expired')
                    kwargs['timeout'] = min(kwargs.get('timeout', 20), left)
                    record['recheck_read_commands'] += 1
                    return saved_command(argv, read_label, **kwargs)
                phone.command = bounded_read
                record['recheck_attempted'] = True
                _physical_once(phone, directory, label)
                if time.monotonic() >= deadline:
                    raise p.ObservationIncoherent('complete recheck exceeded its original deadline')
                record['status'] = 'COHERENT_READ_CURRENT_ACTION_STILL_REFUSED'
                record['parsed'] = reference(directory / (label + '-parsed.json'))
        except p.ObservationIncoherent as again:
            record['status'] = 'RECHECK_INCONCLUSIVE_NO_THIRD_READ'
            record['recheck_error'] = str(again)
        except BaseException as hard:
            _physical_hard_refusal(phone.state, hard)
            record['status'] = phone.state['physical_guard_kind']
            record['recheck_error'] = type(hard).__name__ + ': ' + str(hard)
            raise
        finally:
            phone.command = saved_command
            record['finished_host_monotonic'] = time.monotonic()
            put(out / (label + '-observation-recheck.json'), encoded(record))
        raise p.ObservationIncoherent('current action refused after an incoherent physical read; obtain a new inspection', record)
    except BaseException as error:
        _physical_hard_refusal(phone.state, error)
        raise


def controller_rows(snapshot):
    matches = []
    for section in ('live_tasks', 'internal', 'visible', 'hidden'):
        for row in snapshot[section].values():
            names = [row.get('activity_component'), row.get('base_component')]
            names += [a.get('component') for a in row.get('activities', [])] if type(row.get('activities')) is list else []
            if COMPONENT in names or row.get('affinity') == '10481:' + PKG + '.background_control':
                matches.append((section, row))
    return matches


def bind_task(snapshot, state):
    rows = [row for row in snapshot['live_tasks'].values() if row.get('display_id') == state['display_id']]
    need(len(rows) == 1, 'owned display must contain one controller task')
    task = rows[0]
    children = task.get('activities', [])
    need(task.get('parent_task_id') is None and task.get('user_id') == 0
         and task.get('affinity') == '10481:' + PKG + '.background_control'
         and len(children) == 1 and children[0].get('component') == COMPONENT and children[0].get('user_id') == 0,
         'exact controller task identity differs')
    recent = snapshot['internal'].get(str(task['task_id']))
    need(recent is not None and recent.get('full_uid') == 10481 and recent.get('last_display_id') == state['display_id']
         and recent.get('dump_task_token') == task.get('dump_task_token'), 'current task/recents UID binding differs')
    value = {'task_id': task['task_id'], 'dump_task_token': task['dump_task_token'],
             'activity_token': children[0]['dump_activity_token'], 'display_id': state['display_id'],
             'user_id': 0, 'uid': 10481, 'component': COMPONENT, 'generation': state['generation'],
             'phone_boot': state['phone_boot']}
    need(all(row.get('task_id') == value['task_id'] for _, row in controller_rows(snapshot)), 'another controller task exists')
    if state.get('task'):
        need(value == state['task'], 'controller task identity was replaced')
    state['task'] = value
    return value


def live(phone, state, out, label):
    need(not state.get('released') and time.monotonic() - state['host_started_monotonic'] < 900,
         'original helper lifetime ended; no renewal')
    activation_summary, activation_ref = activation_api().before_live(phone, state, out, label, helper_api)
    _, raw = phone.command(['sha256sum', state['remote'] + '/probe.dex'], label + '-dex')
    need(raw.decode().split()[0] == DEX_SHA, 'owned helper dex changed')
    namespace = types.SimpleNamespace(owned=owned, SERIAL=SERIAL, PHONE_BOOT=state['phone_boot'],
        _bounded_policy_transport_ref={'source': reference(Path(transport.__file__).resolve()), 'historic_binding_used': False})
    value = transport.policy(phone, state, out, helper_api, label, namespace)
    activation_api().after_live(value, state, activation_summary, activation_ref)
    return value


def focused(observation, state):
    windows = observation.get('windows')
    need(type(windows) is list and windows and all(type(w) is dict and w.get('display_id') == state['display_id'] for w in windows),
         'foreign or unknown display window')
    selected = [window for window in windows if window.get('focused') is True]
    need(len(selected) == 1, 'one current focused Hepta window required')
    window = selected[0]
    need(type(window.get('id')) is int and window['id'] > 0 and type(window.get('root')) is dict
         and window['root'].get('package') == PKG, 'focused window is not Hepta')
    nodes = p.flatten({'windows': [window]})
    need(nodes and all(n.get('package') == PKG and n.get('window_id') in (None, window['id']) for n in nodes), 'foreign focused node')
    return nodes


def inspect(phone, state, out):
    live(phone, state, out, 'policy-capture')
    observation = p.observe(phone, state, out, helper_api)
    focused(observation, state)
    original = phone.command
    def capture_command(cmd, label, *args, **kwargs):
        if label == 'publish-owned-capture-request':
            pattern = (r"umask 077; printf '%s\\n' ([0-9a-f-]{36}) > " + re.escape(state['remote']) +
                       r'/capture.request-\1.tmp && mv ' + re.escape(state['remote']) + r'/capture.request-\1.tmp ' + re.escape(state['remote']) + '/capture')
            need(cmd[:2] == ['sh', '-c'] and len(cmd) == 3 and re.fullmatch(pattern, cmd[2]), 'capture request changed')
            phone.scripts.add(cmd[2])
        return original(cmd, label, *args, **kwargs)
    phone.command = capture_command
    try:
        capture = p.capture_frame(phone, state, out, helper_api)
    finally:
        phone.command = original
    need(capture['uptime_ms'] >= observation['uptime_ms'], 'capture response predates AX observation')
    receipt = {'schema': 'hepta.ordinary-ui-inspection.v1', 'session_id': state['session_id'],
        'generation': state['generation'], 'display_id': state['display_id'], 'task': state['task'],
        'host_boot': state['host_boot'], 'phone_boot': state['phone_boot'], 'apk_sha256': state['apk_sha256'],
        'observed_host_monotonic': time.monotonic(), 'observation': reference(out / 'observation.json'),
        'frame': reference(out / 'frame.png'), 'capture': reference(out / 'capture.json')}
    put(out / 'INSPECTION.json', encoded(receipt))
    state['latest_inspection'] = reference(out / 'INSPECTION.json')
    return state['latest_inspection']


def launch_command(state):
    display = state['bound_display_readback']
    need(type(state.get('display_id')) is int and state['display_id'] > 1, 'owned display missing')
    return ['am', 'start', '-W', '--display', str(state['display_id']), '-a', 'android.intent.action.MAIN',
        '-c', 'android.intent.category.LAUNCHER', '-n', PKG + '/.BackgroundControlActivity', '-f', '0x18800000',
        '--es', 'task', state['instruction'], '--es', 'hepta_control_generation', state['generation'],
        '--ei', 'hepta_control_display_id', str(state['display_id']),
        '--es', 'hepta_control_display_unique_id', display['display_unique_id'],
        '--es', 'hepta_control_display_name', display['display_name']]


def fresh_capabilities(phone, state, out):
    remote = '/data/local/tmp/hepta-vdisplay-cap-' + uuid.uuid4().hex
    state['capability_remote'] = remote
    phone.command(['mkdir', '-m', '700', remote], 'new-capability-directory')
    script = ('umask 022; CLASSPATH=' + state['remote'] + '/probe.dex /system/bin/app_process /system/bin ' +
              MAINCLASS + ' ' + remote + ' --capabilities-only')
    phone.scripts.add(script)
    _, raw = phone.command(['run-as', PKG, 'su', '-c', script], 'fresh-capabilities')
    need(raw.strip() == b'capabilities_only_complete', 'capability process did not finish')
    value = owned.policy_valid(json.loads(p.read(phone, remote + '/capabilities.json', 'capabilities')))
    need(value.get('capabilities_only') is True and value.get('display_created') is False
         and value.get('accessibility_connected') is False and value.get('ui_input') is False
         and value.get('display_id') == -1, 'capability-only scope differs')
    groups = []
    for key in ('physical_display_access', 'direct_physical_display_access'):
        access = value[key]
        rows = access.get('observations')
        need(access.get('process_uid') == 0 and access.get('virtual_display_created') is False
             and access.get('generation') == value['generation'], 'capability identity differs')
        need(type(rows) is list and [r.get('requested_display_id') for r in rows] == [0, 1], 'both physical observations required')
        for row in rows:
            need(row.get('status') == 'READBACK_OBSERVED' and row.get('owner_uid') == 0
                 and row.get('display_type') == 1 and isinstance(row.get('unique_id'), str) and row['unique_id']
                 and type(row.get('display_group_id')) is int, 'physical identity unknown')
            if key == 'physical_display_access':
                need(row.get('get_display_null') is False and row.get('is_valid') is True
                     and row.get('actual_display_id') == row['requested_display_id']
                     and row.get('group_identity_verified') is True, 'physical Display unknown')
            else:
                need(row.get('binder_returned_null') is False and row.get('display_info_read_completed') is True,
                     'physical DisplayInfo unknown')
        groups.append([(r['requested_display_id'], r['display_group_id'], r['unique_id']) for r in rows])
    need(groups[0] == groups[1] and groups[0][0][1] != groups[0][1][1], 'physical group readbacks disagree')
    put(out / 'fresh-capabilities.json', encoded(value))
    state['fresh_capabilities'] = reference(out / 'fresh-capabilities.json')


def create(phone, state, out, session, dex):
    before_app = app_observation(phone, out, 'before-create')
    require_idle(before_app)
    before = physical(phone, out, 'before-create')
    need(not controller_rows(before['tasks']), 'preexisting recovery controller; no move or delete is allowed')
    _, processes = phone.command(['ps', '-A', '-o', 'PID,ARGS'], 'before-helper-processes')
    need(not any(name in processes.decode() for name in BUSY), 'model/broker/display helper currently active')
    state['physical_baseline'] = before['physical']
    state['idle_subject_at_create'] = reference(out / 'before-create-control.json')
    raw = regular(dex)
    need(len(raw) == 101628 and sha(raw) == DEX_SHA, 'exact qualified ordinary inserted helper dex required')
    phone.command(['mkdir', '-m', '700', state['remote']], 'new-owned-directory')
    phone.wire(['push', str(dex), state['remote'] + '/probe.dex'], 'push-owned-helper')
    _, raw = phone.command(['sha256sum', state['remote'] + '/probe.dex'], 'helper-readback')
    need(raw.decode().split()[0] == DEX_SHA, 'pushed helper differs')
    activation_api().prepare_new_dex(phone, state, out, session, helper_api)
    fresh_capabilities(phone, state, out)
    script = ('umask 022; CLASSPATH=' + state['remote'] + '/probe.dex /system/bin/setsid /system/bin/app_process /system/bin ' +
              MAINCLASS + ' ' + state['remote'] + ' >' + state['remote'] + '/helper.log 2>&1 </dev/null &')
    phone.scripts.add(script)
    state['helper_launch_attempted'] = True
    persist(session, state)
    phone.command(['run-as', PKG, 'su', '-c', script], 'start-owned-helper')
    until, created = time.monotonic() + 10, None
    while time.monotonic() < until:
        raw = p.read(phone, state['remote'] + '/created.json', 'read-created')
        if raw:
            created = json.loads(raw)
            put(out / 'created.json', raw)
            break
        time.sleep(.15)
    activation_bundle, activation_ref = activation_api().observe(phone, state, out, 'power-activation-create', helper_api)
    state['ordinary_activation_observed'] = activation_ref
    need(created is not None, 'helper launch has no receipt; never launch it again automatically')
    need(created.get('profile') == owned.PROFILE and created.get('uid') == 0
         and type(created.get('display_id')) is int and created['display_id'] > 1
         and created.get('requested_flags') == 89417 and created.get('display_flags') == 7040
         and created.get('ttl_ms') == 900000 and created.get('ime_policy') == 'hide'
         and created.get('capture_secure') is False and created.get('always_unlocked') is True, 'helper isolation policy differs')
    policy = owned.policy_valid(created['policy_before'])
    state['bound_display_readback'] = owned.display_valid(created['display_readback'])
    state.update({key: created[key] for key in ('display_id', 'display_group_id', 'generation', 'pid', 'display_name')})
    state['bound_screen_power_lease'] = owned.screen_power_valid(created.get('screen_power_lease'), state)
    activation_api().bind_created(activation_bundle, activation_ref, state, created,
        dict(before, _created_path=out / 'created.json', _precreate_path=out / 'before-create-parsed.json'), helper_api)
    state['keyguard_locked_before'] = policy['keyguard_locked']
    phone.outer_display = state['display_id']
    state['created_host_monotonic'] = time.monotonic()
    persist(session, state)
    live(phone, state, out, 'policy-prelaunch')
    immediate = physical(phone, out, 'before-launch')
    need(not controller_rows(immediate['tasks']), 'controller appeared before launch')
    need(phone.private('files/control-session.json') == read_reference(state['idle_subject_at_create']), 'App changed before UI launch')
    state['ui_launch_attempted'] = True
    persist(session, state)
    phone.command(launch_command(state), 'recovery-prefill-only')
    after = physical(phone, out, 'after-launch')
    bind_task(after['tasks'], state)
    persist(session, state)
    remaining = state['created_host_monotonic'] + 9 - time.monotonic()
    if remaining > 0:
        time.sleep(remaining)
    review = out / 'review'
    review.mkdir(mode=0o700)
    result = inspect(phone, state, review)
    app = app_observation(phone, out, 'after-create')
    require_idle(app)
    need(app.get('control') == before_app.get('control'), 'ordinary prefill changed the idle controller')
    state['status'] = 'AWAITING_ORDINARY_UI_CONFIG_OR_START'
    return {'inspection': result, 'display_id': state['display_id'], 'generation': state['generation'], 'phone_inputs': 0}


def selected_button(observation, state, label, x, y, node_id=None):
    need((type(label) is str and label and label != 'null') or (type(node_id) is str and node_id and node_id != 'null'),
         'an exact reviewed label or resource ID is required')
    rows = []
    for node in focused(observation, state):
        if label is not None and node.get('text') != label:
            continue
        if node_id is not None and node.get('id') != node_id:
            continue
        if not (node.get('clickable') is True or node.get('checkable') is True):
            continue
        if node.get('enabled') is not True or node.get('visible') is not True:
            continue
        match = re.fullmatch(r'(-?\d+) (-?\d+) (-?\d+) (-?\d+)', str(node.get('bounds')))
        need(match is not None, 'control bounds unavailable')
        left, top, right, bottom = map(int, match.groups())
        if 0 <= left < right <= 720 and 0 <= top < bottom <= 1280 and left < x < right and top < y < bottom:
            rows.append({key: node.get(key) for key in ('window_id', 'package', 'class', 'id', 'text',
                'description', 'bounds', 'clickable', 'checkable', 'checked', 'selected', 'enabled', 'visible')})
    need(len(rows) == 1, 'tap is not inside one unique current enabled Hepta control')
    return rows[0]


SETTINGS_DIALOG_TITLES = (
    '选择本地模型 · 8192 上下文 / 4 线程',
    '自动目标与模型（最多 6 个应用实例，每个选一项）')


def selected_settings_list(observation, state, title, bounds, node_id=None):
    need(title in SETTINGS_DIALOG_TITLES, 'scroll is restricted to the two ordinary model settings dialogs')
    nodes = focused(observation, state)
    headings = [node for node in nodes if node.get('text') == title and node.get('visible') is True]
    need(len(headings) == 1, 'one exact currently visible reviewed settings dialog title required')
    match = re.fullmatch(r'(-?\d+) (-?\d+) (-?\d+) (-?\d+)', str(bounds))
    need(match is not None, 'the exact reviewed ListView bounds are required')
    left, top, right, bottom = map(int, match.groups())
    need(0 <= left < right <= 720 and 0 <= top < bottom <= 1280 and right-left > 48 and bottom-top > 176,
         'reviewed settings ListView geometry is invalid')
    lists = [node for node in nodes if node.get('class') == 'android.widget.ListView'
             and node.get('visible') is True and node.get('enabled') is True and node.get('scrollable') is True
             and node.get('bounds') == bounds and (node_id is None or node.get('id') == node_id)]
    need(len(lists) == 1, 'one exact visible enabled scrollable Hepta ListView required')
    selected = {key: lists[0].get(key) for key in
        ('window_id', 'package', 'class', 'id', 'bounds', 'visible', 'enabled', 'scrollable')}
    selected['dialog_title'] = title
    return selected


def settings_swipe_command(state, target, direction, x, y, end_x, end_y):
    need(type(state.get('display_id')) is int and state['display_id'] > 1,
         'settings scroll cannot target a physical display')
    need(type(target) is dict and target.get('package') == PKG
         and target.get('class') == 'android.widget.ListView'
         and target.get('dialog_title') in SETTINGS_DIALOG_TITLES
         and all(target.get(key) is True for key in ('visible', 'enabled', 'scrollable')),
         'scroll target is not an admitted Hepta settings ListView')
    match = re.fullmatch(r'(-?\d+) (-?\d+) (-?\d+) (-?\d+)', str(target.get('bounds')))
    need(match is not None and all(type(value) is int for value in (x, y, end_x, end_y)),
         'integer reviewed scroll coordinates required')
    left, top, right, bottom = map(int, match.groups())
    need(0 <= left < right <= 720 and 0 <= top < bottom <= 1280
         and x == end_x and left+24 <= x <= right-24
         and top+24 <= y <= bottom-24 and top+24 <= end_y <= bottom-24,
         'both vertical swipe endpoints must remain inside the reviewed ListView')
    distance = abs(end_y-y)
    need(64 <= distance <= min(480, (bottom-top-48)//2),
         'settings swipe distance exceeds its reviewed bounded budget')
    need(direction in ('forward', 'backward') and (end_y < y if direction == 'forward' else end_y > y),
         'scroll direction disagrees with the reviewed gesture')
    return ['input', '-d', str(state['display_id']), 'swipe',
            str(x), str(y), str(end_x), str(end_y), '250']


def scroll_settings(phone, state, out, session, args):
    need(not state.get('physical_change_latched'), 'previous isolation check failed')
    need(not state.get('start_attempted'), 'settings scrolling is only allowed before this goal attempts Start')
    receipt_ref = reference(args.inspection)
    need(receipt_ref == state.get('latest_inspection') and receipt_ref['sha256'] not in state['used_inspections'],
         'inspection is stale or already consumed')
    receipt = json.loads(read_reference(receipt_ref))
    need(receipt['session_id'] == state['session_id'] and receipt['task'] == state['task']
         and receipt['generation'] == state['generation'] and receipt['display_id'] == state['display_id']
         and receipt['apk_sha256'] == state['apk_sha256']
         and 0 <= time.monotonic()-receipt['observed_host_monotonic'] <= 120,
         'reviewed frame lifetime/identity differs')
    need(sha(read_reference(receipt['frame'])) == args.frame_sha256, 'reviewed PNG SHA differs')
    old_ob = json.loads(read_reference(receipt['observation']))
    original = selected_settings_list(old_ob, state, args.dialog_title, args.list_bounds, args.node_id)
    command = settings_swipe_command(state, original, args.direction, args.x, args.y, args.end_x, args.end_y)
    before = physical(phone, out, 'before-settings-scroll')
    bind_task(before['tasks'], state)
    prior = app_observation(phone, out, 'before-settings-scroll')
    require_idle(prior)
    fresh_dir = out / 'fresh-reviewed-frame'
    fresh_dir.mkdir(mode=0o700)
    actual_ref = inspect(phone, state, fresh_dir)
    actual = json.loads(read_reference(actual_ref))
    actual_ob = json.loads(read_reference(actual['observation']))
    need(actual['frame']['sha256'] == args.frame_sha256, 'frame changed since review; inspect the fresh frame before scrolling')
    need(selected_settings_list(actual_ob, state, args.dialog_title, args.list_bounds, args.node_id) == original,
         'reviewed settings ListView changed')
    live(phone, state, out, 'policy-settings-scroll')
    latest = app_observation(phone, out, 'immediately-before-settings-scroll')
    require_idle(latest)
    need(latest['control'] == prior['control'] and latest.get('runtime') == prior.get('runtime'),
         'idle controller or runtime changed before settings scroll')
    observation_dir = out / 'final-observation'
    observation_dir.mkdir(mode=0o700)
    final_deadline = min(time.monotonic()+1.5, receipt['observed_host_monotonic']+120,
                         state['host_started_monotonic']+900)
    observation = p.observe(phone, state, observation_dir, helper_api)
    need(time.monotonic() < final_deadline, 'final AX exceeded original 1.5-second input admission budget')
    need(selected_settings_list(observation, state, args.dialog_title, args.list_bounds, args.node_id) == original,
         'settings ListView changed at final AX')
    def windows(value):
        return [{k: w.get(k) for k in ('id', 'display_id', 'focused', 'active', 'title')} for w in value['windows']]
    need(windows(observation) == windows(actual_ob) == windows(old_ob), 'owned settings window identity changed')
    state['used_inspections'].append(receipt_ref['sha256'])
    state['latest_inspection'] = None
    state['last_input'] = {'kind': 'SETTINGS_LIST_SCROLL', 'target': original, 'direction': args.direction,
        'x': args.x, 'y': args.y, 'end_x': args.end_x, 'end_y': args.end_y, 'duration_ms': 250,
        'inspection': receipt_ref, 'dispatch_outcome': 'UNKNOWN_UNTIL_COMMAND_COMPLETES'}
    persist(session, state)
    phone.input_token = command
    phone.input_deadline = final_deadline
    phone.command(command.copy(), 'ordinary-settings-list-scroll', timeout=1.5)
    state['last_input']['dispatch_outcome'] = 'INPUT_COMMAND_RETURNED_ZERO'
    state['hepta_ui_inputs'] += 1
    persist(session, state)
    after = physical(phone, out, 'after-settings-scroll')
    bind_task(after['tasks'], state)
    app = app_observation(phone, out, 'after-settings-scroll')
    require_idle(app)
    return {'settings_scroll_dispatched': True, 'target': original, 'direction': args.direction,
            'duration_ms': 250, 'app_observation': app, 'host_business_app_inputs': 0,
            'business_result_claimed': False, 'automatic_repeat': False,
            'next_step': 'capture and review the newly visible settings rows before any further input'}



# The complete original settings transaction remains intact. This independently
# named route is restricted to the current idle Hepta main page.
MAIN_SCROLL_PREDICATE_SHA = "33fbb0d8be844cec9625b63384e6526be33e156a6efe9f4c5a756dfe7462fd5a"
_main_scroll_module = None

def main_scroll_api():
    global _main_scroll_module
    if _main_scroll_module is None:
        raw = regular(Path(__file__).resolve().parent / 'main_scroll_predicate.py')
        need(sha(raw) == MAIN_SCROLL_PREDICATE_SHA, 'main scroll predicate source changed')
        value = types.ModuleType('hepta_main_scroll_pinned')
        exec(compile(raw, 'main_scroll_predicate.py', 'exec'), value.__dict__)
        _main_scroll_module = value
    return _main_scroll_module

def selected_main_scroll(observation, state, viewport_bounds, anchor_text, anchor_bounds, node_id=None):
    focused(observation, state)
    api = main_scroll_api()
    target = api.exact_main_scroll(observation, state, viewport_bounds, node_id)
    return api.bind_start_anchor(target, anchor_text, anchor_bounds)

def main_swipe_command(state, target, direction, x, y, end_x, end_y):
    return main_scroll_api().planned_swipe(state, target, direction, x, y, end_x, end_y)

def main_worker_census(text, state):
    """Executable/class identity only; a shell argument mentioning a name is not a worker."""
    lines = text.splitlines()
    need(lines and lines[0].split() == ['UID', 'PID', 'PPID', 'ARGS'], 'complete process columns required')
    rows, busy, ambient, owner = [], [], [], []
    seen = set()
    for line in lines[1:]:
        if not line.strip():
            continue
        parts = line.split(None, 3)
        need(len(parts) == 4 and parts[0].isdigit() and parts[1].isdigit()
             and parts[2].isdigit() and parts[3], 'malformed process inventory row')
        uid, pid, ppid = map(int, parts[:3])
        need(pid > 0 and pid not in seen, 'duplicate/invalid process PID')
        seen.add(pid)
        argv = parts[3].split()
        executable = argv[0].rsplit('/', 1)[-1]
        row = {'uid': uid, 'pid': pid, 'ppid': ppid, 'argv': parts[3]}
        rows.append(row)
        native = (executable.startswith('libhepta_')
                  or executable in ('llama-cli', 'llama-server', 'llama-bench', 'geniex-cli'))
        java = executable in ('app_process', 'app_process32', 'app_process64')
        hepta_class = java and any('hepta' in token.lower() or 'mobiinfer' in token.lower()
                                   for token in argv[1:] if not token.startswith('/'))
        exact_owner = (uid == 0 and pid == state.get('pid') and java and len(argv) == 4
                       and argv[1:] == ['/system/bin', MAINCLASS, state.get('remote')])
        if exact_owner:
            owner.append(row)
        elif native or hepta_class:
            busy.append(row)
        elif executable.startswith('org.hepta.') or executable.startswith(PKG + ':'):
            row = dict(row)
            row['internal_inference_activity'] = 'unknown_not_claimed_idle'
            ambient.append(row)
    need(len(owner) == 1, 'the exact live-owned helper is absent/ambiguous in the process census')
    return {'busy': busy, 'ambient_apps': ambient, 'owned_helper': owner[0],
            'process_count': len(rows), 'census_does_not_prove_helper_startticks_or_generation': True,
            'required_identity_gate': 'the frozen live policy must succeed in the same transaction before input'}

def require_main_workers(phone, state, out, label):
    _, raw = phone.command(['ps', '-A', '-o', 'UID,PID,PPID,ARGS'], label)
    put(out / (label + '.stdout'), raw)
    value = main_worker_census(raw.decode('utf-8', 'strict'), state)
    value['raw_sha256'] = sha(raw)
    put(out / (label + '.json'), encoded(value))
    need(not value['busy'], 'native/broker/external diagnostic worker is active')
    return value


def scroll_main(phone, state, out, session, args):
    need(not state.get('physical_change_latched'), 'previous isolation check failed')
    need(not state.get('start_attempted'), 'main diagnostics scrolling is only allowed before this goal attempts Start')
    receipt_ref = reference(args.inspection)
    need(receipt_ref == state.get('latest_inspection') and receipt_ref['sha256'] not in state['used_inspections'],
         'inspection is stale or already consumed')
    receipt = json.loads(read_reference(receipt_ref))
    need(receipt['session_id'] == state['session_id'] and receipt['task'] == state['task']
         and receipt['generation'] == state['generation'] and receipt['display_id'] == state['display_id']
         and receipt['apk_sha256'] == state['apk_sha256']
         and 0 <= time.monotonic()-receipt['observed_host_monotonic'] <= 120,
         'reviewed frame lifetime/identity differs')
    need(sha(read_reference(receipt['frame'])) == args.frame_sha256, 'reviewed PNG SHA differs')
    old_ob = json.loads(read_reference(receipt['observation']))
    original = selected_main_scroll(old_ob, state, args.viewport_bounds, args.anchor_text, args.anchor_bounds, args.node_id)
    command = main_swipe_command(state, original, args.direction, args.x, args.y, args.end_x, args.end_y)
    before = physical(phone, out, 'before-main-scroll')
    bind_task(before['tasks'], state)
    prior = app_observation(phone, out, 'before-main-scroll')
    require_idle(prior)
    require_main_workers(phone, state, out, 'before-main-scroll-workers')
    fresh_dir = out / 'fresh-reviewed-frame'
    fresh_dir.mkdir(mode=0o700)
    actual_ref = inspect(phone, state, fresh_dir)
    actual = json.loads(read_reference(actual_ref))
    actual_ob = json.loads(read_reference(actual['observation']))
    need(actual['frame']['sha256'] == args.frame_sha256, 'frame changed since review; inspect the fresh frame before scrolling')
    need(selected_main_scroll(actual_ob, state, args.viewport_bounds, args.anchor_text, args.anchor_bounds, args.node_id) == original,
         'reviewed main ScrollView changed')
    live(phone, state, out, 'policy-main-scroll')
    latest = app_observation(phone, out, 'immediately-before-main-scroll')
    require_idle(latest)
    require_main_workers(phone, state, out, 'immediately-before-main-scroll-workers')
    need(latest['control'] == prior['control'] and latest.get('runtime') == prior.get('runtime'),
         'idle controller or runtime changed before main scroll')
    observation_dir = out / 'final-observation'
    observation_dir.mkdir(mode=0o700)
    final_deadline = min(time.monotonic()+1.5, receipt['observed_host_monotonic']+120,
                         state['host_started_monotonic']+900)
    observation = p.observe(phone, state, observation_dir, helper_api)
    need(time.monotonic() < final_deadline, 'final AX exceeded original 1.5-second input admission budget')
    need(selected_main_scroll(observation, state, args.viewport_bounds, args.anchor_text, args.anchor_bounds, args.node_id) == original,
         'main ScrollView changed at final AX')
    def windows(value):
        return [{k: w.get(k) for k in ('id', 'display_id', 'focused', 'active', 'title')} for w in value['windows']]
    need(windows(observation) == windows(actual_ob) == windows(old_ob), 'owned main window identity changed')
    state['used_inspections'].append(receipt_ref['sha256'])
    state['latest_inspection'] = None
    state['last_input'] = {'kind': 'HEPTA_MAIN_DIAGNOSTIC_SCROLL', 'target': original, 'direction': args.direction,
        'x': args.x, 'y': args.y, 'end_x': args.end_x, 'end_y': args.end_y, 'duration_ms': 250,
        'inspection': receipt_ref, 'dispatch_outcome': 'UNKNOWN_UNTIL_COMMAND_COMPLETES'}
    persist(session, state)
    phone.input_token = command
    phone.input_deadline = final_deadline
    phone.command(command.copy(), 'ordinary-main-scroll', timeout=1.5)
    state['last_input']['dispatch_outcome'] = 'INPUT_COMMAND_RETURNED_ZERO'
    state['hepta_ui_inputs'] += 1
    persist(session, state)
    after = physical(phone, out, 'after-main-scroll')
    bind_task(after['tasks'], state)
    app = app_observation(phone, out, 'after-main-scroll')
    require_idle(app)
    require_main_workers(phone, state, out, 'after-main-scroll-workers')
    return {'main_scroll_dispatched': True, 'target': original, 'direction': args.direction,
            'duration_ms': 250, 'app_observation': app, 'host_business_app_inputs': 0,
            'business_result_claimed': False, 'automatic_repeat': False,
            'next_step': 'capture and review the newly visible diagnostics controls before any further input'}


def tap(phone, state, out, session, args):
    need(not state.get('physical_change_latched'), 'previous isolation check failed')
    receipt_ref = reference(args.inspection)
    need(receipt_ref == state.get('latest_inspection') and receipt_ref['sha256'] not in state['used_inspections'],
         'inspection is stale or already consumed')
    receipt = json.loads(read_reference(receipt_ref))
    need(receipt['session_id'] == state['session_id'] and receipt['task'] == state['task']
         and receipt['generation'] == state['generation'] and receipt['display_id'] == state['display_id']
         and receipt['apk_sha256'] == state['apk_sha256']
         and 0 <= time.monotonic() - receipt['observed_host_monotonic'] <= 120, 'reviewed frame lifetime/identity differs')
    need(sha(read_reference(receipt['frame'])) == args.frame_sha256, 'reviewed PNG SHA differs')
    need(type(args.x) is int and type(args.y) is int and 0 < args.x < 720 and 0 < args.y < 1280, 'owned display coordinates required')
    old_ob = json.loads(read_reference(receipt['observation']))
    original = selected_button(old_ob, state, args.text, args.x, args.y, args.node_id)
    is_start, is_stop = original.get('text') == '开始任务', original.get('text') == '停止'
    is_recovery = original.get('text') in RECOVERY_LABELS
    need(args.start_task == is_start and args.stop_task == is_stop, 'Start/Stop flags must explicitly match the reviewed control')
    before = physical(phone, out, 'before-tap')
    bind_task(before['tasks'], state)
    prior = app_observation(phone, out, 'before-tap')
    reconcile_business(prior, state, validate_runtime=not is_stop)
    settings = None
    if is_start:
        require_idle(prior)
        need(not state.get('start_attempted'), 'Start was already attempted for this goal; only observe/reconcile it')
        need(1 <= args.business_seconds <= 600 and
             900 - (time.monotonic() - state['host_started_monotonic']) > args.business_seconds + 120,
             'original helper lifetime is insufficient for this task and cleanup')
        require_start_ui(old_ob, state)
        settings = read_start_settings(phone, state, out, 'reviewed')
    elif is_stop:
        current = require_same_task(prior.get('control'), state, local_required=False)
        need(current.get('running') is True or current.get('pending') is True, 'the owned ordinary task is not active')
    elif is_recovery:
        current = prior.get('control', {})
        need(current.get('running') is False and current.get('pending') is False, 'recovery controls require an inactive task')
        if state.get('business_task_id') and current.get('task_id') == state['business_task_id']:
            require_same_task(current, state)
        else:
            require_idle(prior)
    elif args.owner_task_ui:
        require_same_task(prior.get('control'), state)
    else:
        require_idle(prior)
    fresh_dir = out / 'fresh-reviewed-frame'
    fresh_dir.mkdir(mode=0o700)
    actual_ref = inspect(phone, state, fresh_dir)
    actual = json.loads(read_reference(actual_ref))
    actual_ob = json.loads(read_reference(actual['observation']))
    need(selected_button(actual_ob, state, args.text, args.x, args.y, args.node_id) == original, 'reviewed target changed')
    if actual['frame']['sha256'] != args.frame_sha256:
        need(is_stop, 'frame changed since review; inspect the fresh frame before input')
        put(out / 'STOP-TARGET-PIXEL-COMPARISON.json', encoded(unchanged_stop_pixels(receipt, actual, original)))
    live(phone, state, out, 'policy-input')
    latest = app_observation(phone, out, 'immediately-before-tap')
    if is_start:
        require_idle(latest)
        need(latest['control'] == prior['control'], 'idle controller changed before Start')
        last_settings = read_start_settings(phone, state, out, 'final')
        need({key: row['sha256'] for key, row in settings['files'].items()} ==
             {key: row['sha256'] for key, row in last_settings['files'].items()}, 'saved target or current runtime changed before Start')
        settings = last_settings
    elif is_stop:
        current = require_same_task(latest.get('control'), state, local_required=False)
        need(current.get('running') is True or current.get('pending') is True, 'task finished before Stop')
    elif is_recovery:
        need(latest.get('control') == prior.get('control') and latest.get('markers') == prior.get('markers'),
             'recovery subject changed before input')
    elif args.owner_task_ui:
        require_same_task(latest.get('control'), state)
    else:
        require_idle(latest)
    observation_dir = out / 'final-observation'
    observation_dir.mkdir(mode=0o700)
    final_deadline = min(time.monotonic() + 1.5, receipt['observed_host_monotonic'] + 120,
                         state['host_started_monotonic'] + 900)
    observation = p.observe(phone, state, observation_dir, helper_api)
    need(time.monotonic() < final_deadline, 'final AX exceeded original 1.5-second input admission budget')
    need(selected_button(observation, state, args.text, args.x, args.y, args.node_id) == original, 'target changed at final AX')
    if is_start:
        require_start_ui(observation, state)
    def windows(value):
        return [{k: w.get(k) for k in ('id', 'display_id', 'focused', 'active', 'title')} for w in value['windows']]
    need(windows(observation) == windows(actual_ob) == windows(old_ob), 'owned window identity changed')
    state['used_inspections'].append(receipt_ref['sha256'])
    state['latest_inspection'] = None
    state['last_input'] = {'target': original, 'x': args.x, 'y': args.y, 'inspection': receipt_ref,
                           'dispatch_outcome': 'UNKNOWN_UNTIL_COMMAND_COMPLETES'}
    if is_start:
        state['start_attempted'] = True
        state['pre_start_task_id'] = prior['control'].get('task_id')
        state['start_settings'] = settings
        state['start_attempted_at_host_monotonic'] = time.monotonic()
    persist(session, state)
    phone.input_token = ['input', '-d', str(state['display_id']), 'tap', str(args.x), str(args.y)]
    phone.input_deadline = final_deadline
    phone.command(phone.input_token.copy(), 'ordinary-start' if is_start else 'ordinary-stop' if is_stop else 'ordinary-owner-ui', timeout=1.5)
    state['last_input']['dispatch_outcome'] = 'INPUT_COMMAND_RETURNED_ZERO'
    state['hepta_ui_inputs'] += 1
    persist(session, state)
    after = physical(phone, out, 'after-tap')
    bind_task(after['tasks'], state)
    app = app_observation(phone, out, 'after-tap')
    business = reconcile_business(app, state, validate_runtime=not is_stop)
    return {'tap_dispatched': True, 'target': original, 'business': business, 'app_observation': app,
            'host_business_app_inputs': 0, 'business_result_claimed': False,
            'next_step': 'capture/observe this original Start until its own App task and local runtime are known; never repeat Start'}


def verify_never_launched_identity_origin(state, original, session):
    """An identity first read during failed live() remains historical evidence only."""
    key = 'never_launched_identity_origin'
    if 'helper_process_identity' in original:
        need(type(original['helper_process_identity']) is dict
             and original['helper_process_identity'].get('pid') == state['pid']
             and state.get('helper_process_identity') == original['helper_process_identity']
             and key not in state, 'original helper process identity changed')
        return
    if 'helper_process_identity' not in state:
        need(key not in state, 'identity provenance exists without its process record')
        return
    identity = state['helper_process_identity']
    need(type(identity) is dict and set(identity) == {'pid', 'starttime_ticks', 'uid', 'argv_sha256'}
         and type(identity.get('pid')) is int and identity['pid'] == state['pid']
         and type(identity.get('starttime_ticks')) is int and identity['starttime_ticks'] >= 0
         and type(identity.get('uid')) is int and identity['uid'] == 0
         and re.fullmatch('[0-9a-f]{64}', str(identity.get('argv_sha256'))),
         'introduced helper identity is malformed')
    proof = state.get(key)
    need(type(proof) is dict and set(proof) == {'schema', 'process'}
         and proof['schema'] == SCHEMA + '.never-launched-live-identity'
         and type(proof['process']) is dict,
         'introduced helper identity requires its original release evidence')
    process_path = Path(proof['process']['path'])
    entry = process_path.parent
    need(process_path.name == 'policy-empty-release-process.json' and entry.parent == session
         and re.fullmatch(r'entry-[0-9]+-release', entry.name),
         'identity provenance is outside its original release entry')
    need(json.loads(read_reference(proof['process'])) == identity,
         'original release process evidence differs')
    result = json.loads(regular(entry / 'RESULT.json'))
    need(result.get('schema') == SCHEMA + '.result' and result.get('command') == 'release'
         and result.get('passed') is False and result.get('operation_lock_acquired') is True
         and result.get('evidence_dir') == str(entry)
         and all(type(result.get(k)) is int and result[k] == 0 for k in
                 ('main_screen_inputs', 'cover_screen_inputs', 'business_app_inputs',
                  'host_external_model_requests', 'direct_private_mutations'))
         and type(result.get('state')) is dict
         and result['state'].get('path') == str(entry / 'STATE-AFTER.json'),
         'introduced identity lacks its original failed-release result')
    installed = result.get('installed_current', {})
    need(installed.get('serial') == SERIAL and installed.get('uid') == 10481
         and all(installed.get(k) == state[k] for k in
                 ('phone_boot', 'apk_sha256', 'version_code', 'version_name')),
         'introduced identity release product binding differs')
    before = json.loads(regular(entry / 'STATE-BEFORE.json'))
    after = json.loads(read_reference(result['state']))
    need('helper_process_identity' not in before and key not in before
         and {k: v for k, v in before.items() if k != 'ordinary_activation_live_verified'}
             == {k: v for k, v in original.items() if k != 'ordinary_activation_live_verified'},
         'introduced identity was not first read in this original scope')
    def stable(value):
        return {k: v for k, v in value.items() if k != 'ordinary_activation_live_verified'}
    need(stable(after) == stable(state) and after.get(key) == proof,
         'introduced identity is not the actual persisted failed-release state')


def never_launched_origin(state, session):
    """Bind this narrow cleanup branch to the original failed create, not a new capability."""
    def unlaunched(value):
        need(value.get('status') == 'CREATING_FRESH_ORDINARY_UI'
             and value.get('helper_launch_attempted') is True
             and 'ui_launch_attempted' not in value and 'task' not in value
             and 'outer_task_observation' not in value
             and type(value.get('hepta_ui_inputs')) is int and value['hepta_ui_inputs'] == 0
             and value.get('used_inspections') == [] and value.get('latest_inspection') is None
             and value.get('start_attempted') is False and value.get('business_start_observed') is False
             and value.get('business_task_id') is None and value.get('released') is False
             and value.get('physical_change_latched') is False,
             'empty release requires an original never-launched controller scope')
    unlaunched(state)
    binding = state.get('ordinary_activation')
    need(type(binding) is dict and type(binding.get('created')) is dict,
         'empty release requires the original bound created receipt')
    created_path = Path(binding['created']['path'])
    entry = created_path.parent
    need(created_path.name == 'created.json' and entry.parent == session
         and re.fullmatch(r'entry-[0-9]+-create', entry.name),
         'empty release original create must belong to this exact session')
    created = json.loads(read_reference(binding['created']))
    failed_path = entry / 'RESULT.json'
    failed = json.loads(regular(failed_path))
    need(failed.get('schema') == SCHEMA + '.result' and failed.get('command') == 'create'
         and failed.get('passed') is False and failed.get('operation_lock_acquired') is True
         and failed.get('evidence_dir') == str(entry)
         and all(type(failed.get(k)) is int and failed[k] == 0 for k in
                 ('main_screen_inputs', 'cover_screen_inputs', 'business_app_inputs',
                  'host_external_model_requests', 'direct_private_mutations'))
         and type(failed.get('state')) is dict
         and failed['state'].get('path') == str(entry / 'STATE-AFTER.json'),
         'empty release original failed-create result differs')
    original = json.loads(read_reference(failed['state']))
    unlaunched(original)
    need(all(state.get(k) == v for k, v in original.items() if k != 'ordinary_activation_live_verified'),
         'empty release original session, lease or helper identity changed')
    installed = failed.get('installed_current', {})
    need(installed.get('serial') == SERIAL and installed.get('uid') == 10481
         and all(installed.get(k) == state[k] for k in
                 ('phone_boot', 'apk_sha256', 'version_code', 'version_name'))
         and created.get('status') == 'created' and created.get('uid') == 0
         and all(created.get(k) == state[k] for k in ('generation', 'display_id', 'pid'))
         and created.get('display_readback') == state.get('bound_display_readback')
         and created.get('screen_power_lease') == state.get('bound_screen_power_lease'),
         'empty release original product, process or display binding differs')
    verify_never_launched_identity_origin(state, original, session)
    return {'schema': SCHEMA + '.never-launched-origin', 'create_result': reference(failed_path),
            'create_state': failed['state'], 'created': binding['created'],
            'historical_origin_only': True, 'grants_current_cleanup_authority': False}


def require_empty_owned_scope(snapshot, state):
    need(not controller_rows(snapshot), 'controller task exists in never-launched cleanup')
    for section in ('live_tasks', 'internal', 'visible', 'hidden'):
        need(not any(row.get('display_id') == state['display_id']
                     or row.get('last_display_id') == state['display_id']
                     for row in snapshot[section].values()),
             'never-launched owned display has a task or retained history')


def release_never_launched(phone, state, out, session):
    origin = never_launched_origin(state, session)
    activation_api().bound(state, helper_api)
    put(out / 'never-launched-origin.json', encoded(origin))
    require_idle(app_observation(phone, out, 'empty-owned-release-guard'))
    before = physical(phone, out, 'before-empty-release')
    require_empty_owned_scope(before['tasks'], state)
    terminal = p.read(phone, state['remote'] + '/terminal.json', 'empty-release-terminal-before')
    dispatched = False
    if terminal is None:
        need(state['display_id'] in before['power']['displays'],
             'empty helper terminal missing and display already absent; retain unknown state')
        need(not state.get('release_requested'), 'previous stop dispatch uncertain; no automatic repeat')
        had_identity = 'helper_process_identity' in state
        try:
            live(phone, state, out, 'policy-empty-release')
        finally:
            # helper_identity writes this file before the later freshness check.
            # Preserve that read's provenance even if live() refuses; it grants no stop.
            if not had_identity and 'helper_process_identity' in state:
                process_path = out / 'policy-empty-release-process.json'
                need(json.loads(regular(process_path)) == state['helper_process_identity'],
                     'first live identity lacks its original process evidence')
                state['never_launched_identity_origin'] = {
                    'schema': SCHEMA + '.never-launched-live-identity', 'process': reference(process_path)}
        need(type(state.get('helper_process_identity')) is dict
             and state['helper_process_identity'].get('pid') == state['pid'],
             'successful live policy did not establish the owned helper identity')
        state['release_requested'] = True
        persist(session, state)
        dispatched = True
        phone.command(['touch', state['remote'] + '/stop'], 'stop-only-never-launched-helper')
    until = time.monotonic() + 8
    while terminal is None and time.monotonic() < until:
        terminal = p.read(phone, state['remote'] + '/terminal.json', 'empty-release-terminal-after')
        if terminal is None:
            time.sleep(.2)
    need(terminal is not None, 'no terminal receipt; empty release is unverified')
    value = json.loads(terminal)
    need(value.get('generation') == state['generation'] and value.get('display_id') == state['display_id']
         and value.get('status') == 'release_requested' and value.get('release_verified') is False
         and value.get('requires_independent_owned_display_and_task_absence') is True,
         'empty terminal identity/protocol differs')
    put(out / 'terminal.json', terminal)
    for wave in (1, 2):
        label = 'after-empty-release-' + str(wave)
        after = physical(phone, out, label)
        need(state['display_id'] not in after['power']['displays'], 'empty owned display still exists in DM')
        need(state['display_id'] not in p.parse_windows(regular(out / (label + '-windows.txt'))),
             'empty owned display still exists in WM')
        require_empty_owned_scope(after['tasks'], state)
        _, processes = phone.command(['ps', '-A', '-o', 'PID,ARGS'], 'empty-release-processes-' + str(wave))
        owned.require_helper_absent(processes, state)
        if wave == 1:
            time.sleep(.2)
    state['released'] = True
    state['status'] = 'OWN_HELPER_DISPLAY_TASK_ABSENCE_VERIFIED'
    return {'owned_release_verified': True, 'app_cleanup_claimed': False, 'other_tasks_modified': False,
            'never_launched': True, 'terminal_is_absence_proof': False,
            'stop_requests_dispatched': 1 if dispatched else 0, 'independent_absence_samples': 2}


def release(phone, state, out, session):
    if state.get('ui_launch_attempted') is not True:
        return release_never_launched(phone, state, out, session)
    require_idle(app_observation(phone, out, 'owned-release-guard'))
    if state.get('start_attempted'):
        need(state.get('business_start_observed') is True, 'unconfirmed Start cannot be abandoned by ordinary release')
    need(not state.get('released'), 'this helper was already released')
    before = physical(phone, out, 'before-release')
    live_present = state['display_id'] in before['power']['displays']
    terminal = p.read(phone, state['remote'] + '/terminal.json', 'release-terminal-before')
    if terminal is None:
        need(live_present, 'helper terminal missing and display already absent; retain unknown state')
        bind_task(before['tasks'], state)
        live(phone, state, out, 'policy-release')
        need(not state.get('release_requested'), 'previous stop dispatch uncertain; no automatic repeat')
        state['release_requested'] = True
        persist(session, state)
        phone.command(['touch', state['remote'] + '/stop'], 'stop-only-owned-helper')
    until = time.monotonic() + 8
    while terminal is None and time.monotonic() < until:
        terminal = p.read(phone, state['remote'] + '/terminal.json', 'release-terminal-after')
        if terminal is None:
            time.sleep(.2)
    need(terminal is not None, 'no terminal receipt; release is unverified')
    value = json.loads(terminal)
    need(value.get('generation') == state['generation'] and value.get('display_id') == state['display_id']
         and value.get('status') == 'release_requested' and value.get('release_verified') is False
         and value.get('requires_independent_owned_display_and_task_absence') is True, 'terminal identity/protocol differs')
    put(out / 'terminal.json', terminal)
    for wave in (1, 2):
        after = physical(phone, out, 'after-release-' + str(wave))
        need(state['display_id'] not in after['power']['displays'], 'owned display still exists')
        need(not any(row.get('task_id') == state['task']['task_id'] for section in ('live_tasks', 'internal', 'visible', 'hidden')
                     for row in after['tasks'][section].values()), 'owned task or recents still exist')
        _, processes = phone.command(['ps', '-A', '-o', 'PID,ARGS'], 'release-processes-' + str(wave))
        need(not re.search(r'(?m)^\s*' + str(state['pid']) + r'\s', processes.decode())
             and state['remote'] not in processes.decode(), 'owned helper process still exists')
        if wave == 1:
            time.sleep(.2)
    state['released'] = True
    state['status'] = 'OWN_HELPER_DISPLAY_TASK_ABSENCE_VERIFIED'
    return {'owned_release_verified': True, 'app_cleanup_claimed': False, 'other_tasks_modified': False}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command', choices=('create', 'capture', 'tap', 'scroll-settings', 'scroll-main', 'release'))
    parser.add_argument('--session', type=Path, required=True)
    parser.add_argument('--dex', type=Path)
    parser.add_argument('--instruction')
    parser.add_argument('--target-package')
    parser.add_argument('--target-user', type=int, choices=(0, 10))
    parser.add_argument('--selection-mode', choices=('automatic', 'manual'), default='automatic')
    parser.add_argument('--expected-profile')
    parser.add_argument('--expected-compute', choices=('gpu', 'npu'))
    parser.add_argument('--apk-sha256')
    parser.add_argument('--version-code', type=int)
    parser.add_argument('--version-name')
    parser.add_argument('--idle-proof', action='store_true')
    parser.add_argument('--inspection', type=Path)
    parser.add_argument('--frame-sha256')
    parser.add_argument('--text')
    parser.add_argument('--node-id')
    parser.add_argument('--x', type=int)
    parser.add_argument('--y', type=int)
    parser.add_argument('--end-x', type=int)
    parser.add_argument('--end-y', type=int)
    parser.add_argument('--direction', choices=('forward', 'backward'))
    parser.add_argument('--dialog-title')
    parser.add_argument('--list-bounds')
    parser.add_argument('--viewport-bounds')
    parser.add_argument('--anchor-text')
    parser.add_argument('--anchor-bounds')
    parser.add_argument('--start-task', action='store_true')
    parser.add_argument('--stop-task', action='store_true')
    parser.add_argument('--owner-task-ui', action='store_true')
    parser.add_argument('--business-seconds', type=int, default=300)
    args = parser.parse_args()
    load_protocol()
    session = args.session
    session_root = Path(__file__).resolve().parent / 'sessions'
    need(session.is_absolute() and session.resolve() == session and session.parent == session_root
         and re.fullmatch('[A-Za-z0-9._-]+', session.name), 'new isolated ordinary session path required')
    if args.command == 'create':
        need(args.dex is not None, 'create requires exact pinned dex')
        need(type(args.instruction) is str and 0 < len(args.instruction.encode()) <= 8192 and '\x00' not in args.instruction,
             'an explicit instruction for this new outer UI is required')
        need(type(args.target_package) is str and re.fullmatch(r'[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+', args.target_package)
             and args.target_user in (0, 10), 'explicit test target package/user required')
        need(type(args.version_code) is int and 150 <= args.version_code <= 1000000, 'explicit expected version code 150 or later required')
        need(type(args.version_name) is str and re.fullmatch(r'0\.255\.0\-geniex013\-bg\-actions', args.version_name),
             'explicit expected version name required')
        need(type(args.apk_sha256) is str and re.fullmatch('[0-9a-f]{64}', args.apk_sha256), 'explicit installed APK SHA required')
        activation_api().require_product({'apk_sha256': args.apk_sha256, 'version_code': args.version_code,
            'version_name': args.version_name})
        session.mkdir(mode=0o700, parents=False, exist_ok=False)
    else:
        need(session.is_dir() and not session.is_symlink(), 'existing own ordinary session required')
    out = session / ('entry-' + str(time.time_ns()) + '-' + args.command)
    out.mkdir(mode=0o700)
    fd, locked, state = None, False, None
    result = {'schema': SCHEMA + '.result', 'command': args.command, 'passed': False,
        'main_screen_inputs': 0, 'cover_screen_inputs': 0, 'business_app_inputs': 0,
        'host_external_model_requests': 0, 'direct_private_mutations': 0, 'old_history_reconstructed': False,
        'missing_history_declared_pass': False, 'automatic_retry': False, 'evidence_dir': str(out)}
    try:
        a = LOCK.lstat()
        need(stat.S_ISREG(a.st_mode) and a.st_nlink == 1 and a.st_uid == a.st_gid == 1000
             and stat.S_IMODE(a.st_mode) == 0o600, 'canonical shared lock required')
        fd = os.open(LOCK, os.O_RDWR | os.O_NOFOLLOW)
        fcntl.flock(fd, fcntl.LOCK_EX | fcntl.LOCK_NB)
        locked = True
        need((a.st_dev, a.st_ino) == (os.fstat(fd).st_dev, os.fstat(fd).st_ino), 'mutex replaced while opening')
        if args.command == 'create':
            state = {'schema': SCHEMA, 'session_id': uuid.uuid4().hex, 'apk_sha256': args.apk_sha256, 'version_code': args.version_code, 'version_name': args.version_name,
                'host_boot': Path('/proc/sys/kernel/random/boot_id').read_text().strip(), 'phone_boot': None,
                'host_started_monotonic': time.monotonic(), 'remote': '/data/local/tmp/hepta-vdisplay-profile-' + uuid.uuid4().hex,
                'instruction': args.instruction, 'instruction_sha256': sha(args.instruction.encode()),
                'target_package': args.target_package, 'target_user': args.target_user,
                'selection_mode': args.selection_mode, 'expected_profile': args.expected_profile, 'expected_compute': args.expected_compute,
                'hepta_ui_inputs': 0, 'used_inspections': [], 'physical_change_latched': False,
                'physical_observation_policy': PHYSICAL_OBSERVATION_POLICY,
                'start_attempted': False, 'business_start_observed': False, 'business_task_id': None,
                'status': 'CREATING_FRESH_ORDINARY_UI', 'released': False}
        else:
            raw = regular(session / 'STATE.json')
            put(out / 'STATE-LOADED.json', raw)
            state = json.loads(raw)
            need(state.get('schema') == SCHEMA and type(state.get('version_code')) is int and state['version_code'] >= 150
                 and type(state.get('version_name')) is str and re.fullmatch(r'0\.255\.0\-geniex013\-bg\-actions', state['version_name'])
                 and re.fullmatch('[0-9a-f]{64}', str(state.get('apk_sha256')))
                 and type(state.get('instruction')) is str and sha(state['instruction'].encode()) == state.get('instruction_sha256'),
                 'state is not this explicit ordinary instruction')
        activation_api().require_product(state)
        if args.command != 'create':
            activation_api().bound(state, helper_api)
        put(out / 'STATE-BEFORE.json', encoded(state))
        phone = Phone(out, fd, state)
        result['installed_current'] = phone.installed()
        if args.command == 'create':
            result.update(create(phone, state, out, session, args.dex))
        elif args.command == 'capture':
            before = physical(phone, out, 'before-capture')
            bind_task(before['tasks'], state)
            review = out / 'review'
            review.mkdir(mode=0o700)
            result['inspection'] = inspect(phone, state, review)
            after = physical(phone, out, 'after-capture')
            bind_task(after['tasks'], state)
            app = app_observation(phone, out, 'after-capture')
            result['app_observation'] = app
            result['business'] = reconcile_business(app, state)
            if args.idle_proof:
                result['idle_ui_proof'] = idle_ui_proof(phone, state, out, app)
        elif args.command == 'tap':
            need(args.inspection and args.frame_sha256 and (args.text or args.node_id),
                 'tap requires a reviewed inspection, frame SHA and exact Hepta control selector')
            result.update(tap(phone, state, out, session, args))
        elif args.command == 'scroll-settings':
            need(args.inspection and args.frame_sha256 and args.dialog_title and args.list_bounds and args.direction,
                 'settings scroll requires reviewed inspection/frame, exact dialog/ListView and direction')
            result.update(scroll_settings(phone, state, out, session, args))
        elif args.command == 'scroll-main':
            need(args.inspection and args.frame_sha256 and args.viewport_bounds and args.direction
                 and args.anchor_text and args.anchor_bounds,
                 'main scroll requires reviewed frame, exact viewport and noninteractive DOWN anchor')
            result.update(scroll_main(phone, state, out, session, args))
        else:
            app = app_observation(phone, out, 'release-admission')
            require_idle(app)
            if state.get('start_attempted'):
                need(state.get('business_start_observed') is True, 'uncertain Start must be reconciled before ordinary release')
                result['business'] = reconcile_business(app, state)
            result.update(release(phone, state, out, session))
        phone.installed()
        result['passed'] = True
    except BaseException as error:
        result.update(error=type(error).__name__ + ': ' + str(error), traceback=traceback.format_exc())
    finally:
        try:
            if locked and state is not None:
                persist(session, state)
                put(out / 'STATE-AFTER.json', encoded(state))
                result['state'] = reference(out / 'STATE-AFTER.json')
        finally:
            if fd is not None:
                if locked:
                    fcntl.flock(fd, fcntl.LOCK_UN)
                os.close(fd)
        result['operation_lock_acquired'] = locked
        put(out / 'RESULT.json', encoded(result))
        print(json.dumps(result, ensure_ascii=False))
    return 0 if result['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
