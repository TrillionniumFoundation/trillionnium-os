#!/usr/bin/env python3
"""One new Calculator PLAN; one original local-model General Start.

Development candidate. Import has no consumer dispatch. All Phone effects belong
to the pinned business249 CLI. Current-state checks are independent HOST reads;
no original PLAN, controller, monitor, ticket, action or result is fabricated.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import struct
import subprocess
import sys
import time
import traceback

sys.dont_write_bytecode = True
ROOT=Path('/home/qq/hepta-2817368e-business249-r1')
ENTRY = ROOT / 'source/business249.py'
PYTHON = '/usr/bin/python3'
CASE = 'general-selected-home-smoke'
SMOKE_TARGETS=frozenset(['com.android.contacts', 'com.android.dialer', 'com.android.messaging', 'com.baidu.BaiduMap', 'com.baidu.searchbox', 'com.dragon.read', 'com.icoolme.android.weather', 'com.jingdong.app.mall', 'com.lenovo.club.app', 'com.lenovo.leos.appstore', 'com.lenovo.lfh.smartscanner', 'com.lenovo.octopus', 'com.lenovo.xbb', 'com.lenovoimage.MotoZXPrint', 'com.moto.redteamobile.roaming', 'com.motorola.aitranslation', 'com.motorola.audiorecorder', 'com.motorola.callassistantui', 'com.motorola.camera5', 'com.motorola.cn.calculator', 'com.motorola.cn.calendar', 'com.motorola.cn.compass', 'com.motorola.cn.deskclock', 'com.motorola.cn.dicegame', 'com.motorola.cn.gallery', 'com.motorola.cn.lrhealth', 'com.motorola.cn.wallet', 'com.motorola.createwithai', 'com.motorola.deviceshield', 'com.motorola.dolby.dolbyui', 'com.motorola.gamehub', 'com.motorola.mobiledesktop', 'com.motorola.musicbox', 'com.motorola.myfavorite', 'com.motorola.play', 'com.motorola.stylus', 'com.mt.mtxx.mtxx', 'com.netease.cloudmusic', 'com.philkes.notallyx', 'com.qiyi.video', 'com.sina.weibo', 'com.smile.gifmaker', 'com.ss.android.article.news', 'com.ss.android.lark', 'com.ss.android.ugc.aweme', 'com.tencent.mm', 'com.tencent.qqmusic', 'com.xiaomi.shop', 'com.xingin.xhs', 'com.youku.phone', 'com.zui.browser', 'com.zui.filemanager', 'ctrip.android.view', 'tv.danmaku.bili'])
PROFILE = 'lfm3-1.7b-qad-q4_0'
PKG = 'org.trillionnium.hepta.local'
SESSION_ROOT=Path('/home/qq/hepta-2817368e-ordinary249-r1/source/sessions')
MONITOR_SCHEMA = 'hepta249.automatic-general-app.host-monitor.v1'
CONFIRM_SCHEMA = 'hepta228.notallyx-ordinary-create-confirmation.v1'
TITLE, APPROVE, DECLINE = '确认本次具体操作', '确认执行一次', '拒绝并停止'
OLD_NOTALLY_PLAN_SHA = 'fb16710557cf1437363d235d66ea03f20bae0cf3c87e23e78134b53f9f9c7642'
FORBIDDEN_SESSION_NAMES=frozenset(('business236-6dcd-notally-lfm3-r1', 'business236-d930-calculator-diagnostic-r1', 'business238-d930-calculator-lfm3-r1'))
PIN_DATA={'source_manifest': ('/home/qq/hepta-2817368e-business249-r1/SOURCE-MANIFEST.json', 2508, '5b93f151d956a8ca95050712a562075093b55a4e88a861bece7b2b1ad75bd53a'), 'ordinary_bundle': ('/home/qq/hepta-2817368e-ordinary249-r1/BINDING.json', 3522, '4feae90bfbbae8749917d098c8c06ff4ec90948a740d7ac20de99294db28d2b1'), 'installed_result': ('/home/qq/hepta-2817368e-install249-v1/RESULT.json', 1588, 'dffd3b5d3aa7cb07bd30aa0a8426881d4c98d0fea5c33c51ee2f4d5b397a93e7'), 'recovery_completion': ('/home/qq/hepta-2817368e-calculator247-recovery-completion-v1/COMPLETION.json', 15848, '5eb12fd6b5f0232dc5e4e555a2b52665531d003494defa448a5a8ee7208f6a03'), 'controller_driver': ('/home/qq/hepta-2817368e-ordinary249-r1/source/ordinary_task_driver.py', 93744, '5add55677ee90dee3a47761e176ff8482ceaae04757bcefb4d25728f10035019'), 'helper_dex': ('/home/qq/hepta-cont81-general240-normal-recovery-r1/source/probe.dex', 101628, 'fe8881466f4f59458ea94b490493d416e9b80c991bc67a784f70bbdff048b540')}
if PIN_DATA is None: raise RuntimeError('unbound249 batch template; publish against the real INSTALL first')
PINS = {key: dict(path=path, bytes=size, sha256=digest)
        for key, (path, size, digest) in PIN_DATA.items()}
ALLOWED_COMMANDS = ('host-check', 'create', 'arm', 'capture', 'start', 'poll', 'export', 'release')
INNER_COMMAND = {}
INPUT_COMMANDS = ('start',)
TERMINAL_PHASES = ('TERMINAL_AVAILABLE', 'ROUTING_TERMINAL_AVAILABLE')
WAIT_PHASES = ('PREPARING_OR_START_UNKNOWN', 'BUSINESS_RUNNING', 'CLEANUP_PENDING')
MAX_POLLS, POLL_SECONDS, POLL_INTERVAL = 66, 330, 5
STAGE_SECONDS, TOTAL_SECONDS = 180, 900
COMMAND_LIMITS = {'poll': MAX_POLLS, 'capture': MAX_POLLS + 1}


def need(value, message):
    if not value:
        raise RuntimeError(message)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def no_duplicate_keys(pairs):
    result = {}
    for key, value in pairs:
        need(key not in result, 'duplicate JSON key: ' + key)
        result[key] = value
    return result


def obj(raw):
    value = json.loads(raw, object_pairs_hook=no_duplicate_keys)
    need(type(value) is dict, 'JSON object required')
    return value


def regular(path, maximum=32 * 1024 * 1024):
    path = Path(path)
    need(path.is_absolute() and path.resolve() == path, 'canonical absolute input required')
    before = path.lstat()
    need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1 and
         0 <= before.st_size <= maximum, 'bounded regular input required')
    raw = path.read_bytes()
    after = path.lstat()
    keys = ('st_dev', 'st_ino', 'st_size', 'st_mtime_ns', 'st_ctime_ns')
    need(len(raw) == before.st_size and all(getattr(before, key) == getattr(after, key)
         for key in keys), 'input changed while being read')
    return raw


def ref(path):
    raw = regular(path)
    return dict(path=str(path), bytes=len(raw), sha256=sha(raw))


def read_ref(row, parent=None):
    need(type(row) is dict and set(row) == {'path', 'bytes', 'sha256'}, 'exact reference required')
    path = Path(row['path'])
    if parent is not None:
        need(path.parent == parent, 'original capture reference escaped its review directory')
    raw = regular(path)
    need(type(row['bytes']) is int and len(raw) == row['bytes'] and sha(raw) == row['sha256'],
         'original reference bytes/SHA differ')
    return raw


def save(path, value):
    raw = (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()
    with path.open('xb') as stream:
        stream.write(raw)
        stream.flush()
        os.fsync(stream.fileno())
    fd = os.open(path.parent, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(fd)
    finally:
        os.close(fd)



def load_bound_plan(path, digest):
    raw = regular(path, 196608)
    need(type(digest) is str and re.fullmatch('[0-9a-f]{64}', digest) and sha(raw) == digest,
         'exact external new PLAN SHA required')
    need(digest != OLD_NOTALLY_PLAN_SHA, 'old Notally PLAN is reference-only; never execute it')
    plan = obj(raw)
    # Preserve the reviewed actual249 closure. A new installation or consumer
    # needs a separately reviewed binding; no automatic cross-version upgrade.
    for key, pin in PINS.items():
        need(plan.get(key) == pin, 'fixed actual249 original reference differs: ' + key)
        read_ref(pin)
    manifest = obj(read_ref(PINS['source_manifest']))
    need(manifest.get('schema') == 'hepta249.business.sources.v1' and
         type(manifest.get('sources')) is dict and len(manifest['sources']) == 17,
         'exact 17-source manifest required')
    actual = {p.name: {k: v for k, v in ref(p).items() if k != 'path'}
              for p in sorted((ROOT / 'source').glob('*.py'))}
    need(actual == manifest['sources'], 'reviewed source closure changed')
    goal = plan.get('scope_goal')
    need(plan.get('schema') == 'hepta249.business.ordinary-plan.v1' and
         plan.get('case_id') == CASE and plan.get('expected_profile') == PROFILE and
         plan.get('compute') == plan.get('expected_compute') == 'npu' and
         plan.get('route') == 'general' and plan.get('selection_mode') == 'automatic' and
         plan.get('target_package') in SMOKE_TARGETS and plan.get('target_user') == 10 and
         plan.get('expected_runtime') == dict(schema='hepta.local-runtime.v2', compute='npu',
             context_tokens=8192, model_profile=PROFILE, threads=4) and
         goal is None, 'only the original Notally/LFM3 NPU scope is admitted')
    instruction = plan.get('instruction')
    need(type(instruction) is str and 0 < len(instruction.encode()) <= 8192 and '\0' not in instruction and
         sha(instruction.encode()) == plan.get('instruction_sha256'),
         'external original instruction bytes differ')
    need(plan.get('automatic_retry') is False and plan.get('host_business_app_input') is False and
         plan.get('direct_model_worker_execution') is False and plan.get('phone_operator') == 'root' and
         plan.get('fresh_phone_readiness_claimed') is False and
         plan.get('automatic_routing_required') is True and plan.get('target_is_posthoc_oracle_only') is True,
         'original no-retry, normal-UI and automatic-routing declaration required')
    session = Path(plan['controller_session'])
    need(plan.get('controller_session_root') == str(SESSION_ROOT) and session.parent == SESSION_ROOT and
         session.resolve() == session and re.fullmatch('[A-Za-z0-9][A-Za-z0-9._-]{0,95}', session.name) and
         session.name not in FORBIDDEN_SESSION_NAMES,
         'one new canonical Notally session is required; prior Notes/failed Calculator sessions are forbidden')
    # The unchanged consumer validates goal/note_code/instruction and all
    # installation/product/driver references again, including in host-check.
    return plan


def validate_original_result(command, value):
    if command == 'host-check':
        need(value.get('phone_operations') == 0 and value.get('model_executions') == 0 and
             value.get('case_id') == CASE and value.get('business_pass_claimed') is False and
             value.get('fresh_phone_readiness_claimed') is False and
             value.get('actual249_bundle_install_recovery_originals_verified') is True,
             'original HOST check result differs')
        return
    expected = INNER_COMMAND.get(command, command)
    need(value.get('command') == expected, 'original RESULT command differs')
    schema = 'hepta.ordinary-owned-ui.v1.result' if command == 'create' else MONITOR_SCHEMA + '.result'
    need(value.get('schema') == schema, 'original RESULT schema differs')
    lock = 'operation_lock_acquired' if command == 'create' else 'canonical_operation_lock_acquired'
    need(value.get(lock) is True, 'original operation mutex admission not established')
    if command in INNER_COMMAND:
        need(value.get('confirmation_operation') == command and value.get('ordinary_create_only') is True and
             value.get('host_business_app_inputs') == 0 and value.get('global_policy_changed') is False and
             value.get('business_pass_claimed') is False and value.get('actual_App_approval_consumed') is False,
             'confirmation result belongs to another operation or claims unsupported consumption')
        if command == 'prepare-confirmation':
            need(value.get('confirmation_prepared') is True and value.get('phone_inputs') == 0 and
                 type(value.get('confirmation_ticket')) is dict and type(value.get('inspection')) is dict,
                 'original preparation did not finish')
        else:
            need(value.get('confirmation_tap_dispatched') is True and value.get('phone_inputs') == 1 and
                 value.get('actual_consumed_nonce_requires_original_export') is True and
                 type(value.get('confirmation_ticket')) is dict,
                 'original confirmation input outcome is incomplete')
    else:
        need('confirmation_operation' not in value, 'ordinary phase cannot consume a confirmation RESULT')


def normal_phase(value):
    need(type(value) is dict and value.get('phase') in WAIT_PHASES + TERMINAL_PHASES,
         'unknown original task phase')
    return value['phase']


def cleanup_known(exported):
    check = exported.get('terminal_check')
    need(type(check) is dict and check.get('app_cleanup_known') is True,
         'original joint cleanup false/unknown; release is forbidden')
    return check


def execute_flow(io):
    """One original Start; finite read-only polling; no approval or retry path."""
    io.run('host-check')
    created=io.run('create')
    need(created.get('phone_inputs')==0 and type(created.get('display_id')) is int
         and created['display_id']>1,'original owned controller required')
    armed=io.run('arm')
    need(armed.get('phase')=='ARMED_NOT_STARTED' and armed.get('phone_inputs')==0
         and armed.get('ordinary_ui_start_required') is True,'original arm phase differs')
    captured=io.run('capture')
    need(captured.get('new_task')==dict(phase='ARMED_NOT_STARTED'),'unexpected task before Start')
    started=io.run('start',io.start_args(captured))
    need(started.get('tap_dispatched') is True and started.get('start_once') is True
         and started.get('original_ttl_unchanged') is True,'Start unknown; never replay it')
    until=io.observation_deadline()
    for index in range(MAX_POLLS):
        io.poll_wait(index,until)
        phase=normal_phase(io.run('poll'))
        if phase in TERMINAL_PHASES:break
    else:
        raise RuntimeError('finite poll count ended; no completion inferred')
    exported=io.run('export')
    io.admit_export(exported)
    released=io.run('release')
    return io.finish(exported,released,False)



class Batch:
    def __init__(self, args):
        self.args, self.out = args, args.output
        self.plan = load_bound_plan(args.plan, args.plan_sha256)
        self.session = Path(self.plan['controller_session'])
        self.deadline = time.monotonic() + TOTAL_SECONDS
        self.counts, self.stages, self.current = {}, [], None
        need(not self.session.exists() and not self.session.is_symlink(),
             'new session only; existing/unknown executions must be reconciled, never replayed')
        save(self.out / 'INPUTS.json', dict(schema='hepta249.smoke-batch.inputs.v1',
            plan=ref(args.plan), fixed_references=PINS, entry=str(ENTRY), python=PYTHON,
            case_id=CASE, profile=PROFILE, automatic_retry=False, outer_phone_mutex_acquired=False,
            source_imported_by_batch=False, human_visual_review_claimed=False,
            stage_wait_seconds=STAGE_SECONDS, total_dispatch_seconds=TOTAL_SECONDS,
            max_polls=MAX_POLLS, max_captures=MAX_POLLS + 1, poll_observation_seconds=POLL_SECONDS))
    def run(self, command, extra=()):
        need(command in ALLOWED_COMMANDS, 'command is outside the fixed sequence')
        need(not extra or command in INPUT_COMMANDS, 'only Start/confirm accept bound input arguments')
        count = self.counts.get(command, 0)
        need(count < COMMAND_LIMITS.get(command, 1), 'phase cannot be repeated')
        need(time.monotonic() < self.deadline, 'finite wrapper dispatch budget exhausted')
        need(load_bound_plan(self.args.plan, self.args.plan_sha256) == self.plan,
             'PLAN changed between stages')
        self.counts[command] = count + 1
        directory = self.out / (f'{len(self.stages):02d}-' + command)
        directory.mkdir(mode=0o700)
        argv = [PYTHON, '-I', '-B', str(ENTRY), command, '--plan', str(self.args.plan),
                '--plan-sha256', self.args.plan_sha256, *extra]
        record = dict(command=command, argv=argv, cwd=str(ROOT), shell=False,
            started_host_monotonic=time.monotonic(), outcome='UNKNOWN_UNTIL_CHILD_COMPLETES',
            output_directory=str(directory), stdout_path=str(directory / 'stdout.txt'),
            stderr_path=str(directory / 'stderr.txt'), child_pid=None, child_returncode=None,
            original_command_expected=INNER_COMMAND.get(command, command),
            input_intent='UNKNOWN_UNTIL_ORIGINAL_CLI_COMPLETES' if command in INPUT_COMMANDS else None,
            original_input_attempt_marker_owned_by_consumer=True)
        self.current = record
        self.stages.append(record)
        save(directory / 'DISPATCH.json', record)
        process = None
        try:
            with (directory / 'stdout.txt').open('xb') as stdout, (directory / 'stderr.txt').open('xb') as stderr:
                process = subprocess.Popen(argv, cwd=ROOT, stdin=subprocess.DEVNULL,
                    stdout=stdout, stderr=stderr, shell=False, close_fds=True)
                record['child_pid'] = process.pid
                try:
                    proc_stat = Path('/proc/' + str(process.pid) + '/stat').read_text()
                except OSError:
                    proc_stat = None
                save(directory / 'PROCESS.json', dict(child_pid=process.pid, argv=argv,
                    proc_stat=proc_stat, pid_alone_does_not_establish_process_identity=True))
                timeout = min(STAGE_SECONDS, max(0.001, self.deadline - time.monotonic()))
                record['child_returncode'] = process.wait(timeout=timeout)
                for stream in (stdout, stderr):
                    stream.flush()
                    os.fsync(stream.fileno())
            record.update(stdout=ref(directory / 'stdout.txt'), stderr=ref(directory / 'stderr.txt'),
                ended_host_monotonic=time.monotonic(), outcome='CHILD_RETURNED')
            value = obj(regular(directory / 'stdout.txt'))
            record['result'] = value
            if command != 'host-check':
                directory_original = Path(value['evidence_dir'])
                need(directory_original.parent == self.session and
                     directory_original.resolve() == directory_original and
                     directory_original.name.startswith('entry-'), 'result escaped own controller session')
                original = directory_original / 'RESULT.json'
                need(obj(regular(original)) == value and value.get('command') == INNER_COMMAND.get(command, command),
                     'stdout differs from immutable original RESULT')
                record['original_result'] = ref(original)
            need(record['child_returncode'] == 0 and value.get('passed') is True,
                 'original command failed; no subsequent command will be dispatched')
            validate_original_result(command, value)
            record['outcome'] = 'ORIGINAL_COMMAND_PASSED'
            if command in INPUT_COMMANDS:
                record['input_intent'] = 'ORIGINAL_CLI_SUCCESS_NOT_APP_CONSUMPTION'
            return value
        except BaseException as error:
            record.update(error=type(error).__name__ + ': ' + str(error),
                ended_host_monotonic=time.monotonic())
            if process is not None and record['child_returncode'] is None:
                record['outcome'] = 'CHILD_EXECUTION_UNKNOWN_NO_REPLAY'
                record['child_may_still_be_running'] = True
            raise
        finally:
            save(directory / 'COMPLETE.json', record)
            print(json.dumps(dict(stage=command, outcome=record['outcome'],
                child_returncode=record['child_returncode'], evidence_dir=str(directory))), flush=True)


    def owned_capture(self, result, purpose):
        need(purpose in ('start', 'watch', 'confirm'), 'fixed capture purpose required')
        state = obj(regular(self.session / 'STATE.json'))
        monitor = obj(regular(self.session / 'general-monitor/AGENT-STATE.json'))
        need(monitor.get('schema') == MONITOR_SCHEMA and monitor.get('plan_sha256') == self.args.plan_sha256 and
             monitor.get('case_id') == CASE and monitor.get('controller_session') == str(self.session) and
             not state.get('released'), 'current original controller/monitor binding differs')
        if purpose == 'start':
            need(monitor.get('phase') == 'ARMED_NOT_STARTED' and monitor.get('start_attempted') is False and
                 not state.get('general_app_start_attempted'), 'current Start domain must be never-started')
        else:
            need(monitor.get('phase') == 'BUSINESS_RUNNING' and monitor.get('start_attempted') is True and
                 state.get('general_app_start_attempted') is True and
                 state.get('general_app_monitor_session') == str(self.session / 'general-monitor'),
                 'confirmation observation needs this once-started original task')
        inspection_ref = result['inspection']
        need(inspection_ref == state.get('latest_inspection') and
             inspection_ref['sha256'] not in state['used_inspections'], 'inspection is stale or consumed')
        review = Path(result['evidence_dir']) / ('confirmation-review' if purpose == 'confirm' else 'review')
        inspection = obj(read_ref(inspection_ref, review))
        need(inspection.get('schema') == 'hepta.ordinary-ui-inspection.v1' and
             all(inspection.get(key) == state.get(key) for key in
                 ('session_id', 'generation', 'display_id', 'task', 'host_boot', 'phone_boot', 'apk_sha256')) and
             type(inspection.get('display_id')) is int and inspection['display_id'] > 1,
             'owned capture identity differs')
        now = time.monotonic()
        need(state['host_boot'] == Path('/proc/sys/kernel/random/boot_id').read_text().strip() and
             0 <= now - inspection['observed_host_monotonic'] <= 120 and
             now < state['host_started_monotonic'] + 900,
             'original capture age/controller TTL exhausted')
        if purpose == 'start':
            need(state['host_started_monotonic'] + 900 - now > 420, 'original Start reserve exhausted')
        frame = read_ref(inspection['frame'], review)
        read_ref(inspection['capture'], review)
        need(frame[:8] == b'\x89PNG\r\n\x1a\n' and len(frame) >= 33 and frame[8:16] == b'\0\0\0\rIHDR' and
             struct.unpack('>II', frame[16:24]) == (720, 1280), 'original owned PNG geometry differs')
        observation = obj(read_ref(inspection['observation'], review))
        windows = observation.get('windows')
        need(type(windows) is list and windows and all(type(w) is dict and
             w.get('display_id') == state['display_id'] for w in windows), 'foreign or unknown AX display')
        focused = [w for w in windows if w.get('focused') is True]
        need(len(focused) == 1 and type(focused[0].get('id')) is int and focused[0]['id'] > 0 and
             type(focused[0].get('root')) is dict, 'one owned focused AX root required')
        window = focused[0]
        nodes, pending = [], [window['root']]
        while pending:
            node = pending.pop()
            need(type(node) is dict and node.get('package') == PKG and
                 node.get('window_id') in (None, window['id']), 'foreign focused AX node')
            nodes.append(node)
            children = node.get('children', [])
            need(type(children) is list and len(nodes) + len(pending) + len(children) <= 4096,
                 'bounded complete AX tree required')
            pending.extend(reversed(children))
        return dict(state=state, monitor=monitor, inspection_ref=inspection_ref,
            inspection=inspection, frame_sha256=sha(frame), observation=observation, nodes=nodes)

    @staticmethod
    def button(nodes, label):
        buttons = [n for n in nodes if n.get('text') == label and
            (n.get('clickable') is True or n.get('checkable') is True) and
            n.get('enabled') is True and n.get('visible') is True]
        need(len(buttons) == 1, 'one unique current enabled visible owned button required: ' + label)
        target = buttons[0]
        bounds = re.fullmatch(r'(-?\d+) (-?\d+) (-?\d+) (-?\d+)', str(target.get('bounds')))
        need(bounds is not None, 'original control bounds unavailable')
        left, top, right, bottom = map(int, bounds.groups())
        x, y = (left + right) // 2, (top + bottom) // 2
        need(0 <= left < x < right <= 720 and 0 <= top < y < bottom <= 1280,
             'control center is outside original owned geometry')
        return target, x, y

    def selection(self, original, label, filename):
        target, x, y = self.button(original['nodes'], label)
        inspection = original['inspection']
        save(self.out / filename, dict(inspection=original['inspection_ref'], frame=inspection['frame'],
            observation=inspection['observation'], capture=inspection['capture'],
            selection='mechanical_unique_current_owned_AX_button', human_visual_review_claimed=False,
            target={k: target.get(k) for k in ('window_id', 'package', 'id', 'text', 'bounds',
                'enabled', 'visible', 'clickable', 'checkable')}, x=x, y=y,
            original_cli_must_revalidate=True, original_state_mutated_by_batch=False))
        return ['--inspection', original['inspection_ref']['path'],
                '--frame-sha256', original['frame_sha256'], '--x', str(x), '--y', str(y)]

    def start_args(self, captured):
        return self.selection(self.owned_capture(captured, 'start'), '开始任务', 'START-SELECTION.json')

    def confirmation_ready(self, captured):
        # Structural readiness only; original prepare validates the full proposal.
        original = self.owned_capture(captured, 'watch')
        nodes = original['nodes']
        counts = {label: len([n for n in nodes if n.get('visible') is True and n.get('text') == label])
                  for label in (TITLE, APPROVE, DECLINE)}
        messages = [n for n in nodes if n.get('visible') is True and type(n.get('text')) is str and
                    n['text'].startswith('原任务：')]
        enabled = [n for n in nodes if n.get('text') == APPROVE and n.get('visible') is True and
                   n.get('enabled') is True and (n.get('clickable') is True or n.get('checkable') is True)]
        ready = all(counts[label] == 1 for label in counts) and len(messages) == 1 and len(enabled) == 1
        if ready:
            self.button(nodes, APPROVE)
        save(self.out / ('WATCH-' + str(self.counts['capture']) + '.json'),
            dict(inspection=original['inspection_ref'], frame=original['inspection']['frame'],
                 label_counts=counts, visible_message_count=len(messages), enabled_approve_count=len(enabled),
                 structurally_ready_for_original_prepare=ready, actual_proposal_approved=False,
                 human_visual_review_claimed=False))
        return ready

    def confirm_args(self, prepared):
        # No new capture here: use the immutable ticket's own latest inspection.
        original = self.owned_capture(prepared, 'confirm')
        monitor, state = original['monitor'], original['state']
        record = monitor.get('notally_create_confirmation')
        need(type(record) is dict and record.get('ticket') == prepared.get('confirmation_ticket') and
             record.get('outcome') == 'PREPARED_NOT_DISPATCHED' and record.get('dispatch_attempted') is False,
             'one successfully prepared, never-dispatched original ticket required')
        result_path = Path(record['preparation_result_path'])
        need(result_path == Path(prepared['evidence_dir']) / 'RESULT.json' and
             obj(regular(result_path)) == prepared, 'complete original preparation result changed')
        ticket_ref = record['ticket']
        ticket = obj(read_ref(ticket_ref, Path(prepared['evidence_dir'])))
        need(ticket.get('schema') == CONFIRM_SCHEMA + '.ticket' and
             ticket.get('plan_sha256') == self.args.plan_sha256 and
             ticket.get('inspection') == original['inspection_ref'] and
             ticket.get('controller_binding') == monitor.get('controller_binding') and
             ticket.get('host_boot') == state['host_boot'] and ticket.get('phone_boot') == state['phone_boot'],
             'original ticket/inspection/controller binding differs')
        proof = ticket.get('proposal')
        uptime = original['observation'].get('uptime_ms')
        need(type(proof) is dict and type(proof.get('conservative_deadline_elapsed_ms')) is int and
             type(uptime) is int and uptime < proof['conservative_deadline_elapsed_ms'],
             'original observation cannot admit this nonrenewable confirmation')
        nodes = original['nodes']
        need(all(len([n for n in nodes if n.get('visible') is True and n.get('text') == label]) == 1
                 for label in (TITLE, APPROVE, DECLINE)), 'prepared original Dialog is incomplete')
        messages = [n for n in nodes if n.get('visible') is True and type(n.get('text')) is str and
                    n['text'].startswith('原任务：')]
        need(len(messages) == 1 and sha(messages[0]['text'].encode()) == ticket.get('dialog_message_sha256'),
             'prepared full Dialog message differs from original ticket')
        return ['--confirmation', ticket_ref['path'], '--confirmation-sha256', ticket_ref['sha256'],
                *self.selection(original, APPROVE, 'CONFIRM-SELECTION.json')]

    def observation_deadline(self):
        state = obj(regular(self.session / 'STATE.json'))
        return min(time.monotonic() + POLL_SECONDS, self.deadline,
                   state['host_started_monotonic'] + 900 - 60)

    @staticmethod
    def require_budget(until):
        need(time.monotonic() < until, 'finite observation budget ended; no completion inferred')

    def poll_wait(self, index, until):
        if index:
            time.sleep(min(POLL_INTERVAL, max(0, until - time.monotonic())))
        self.require_budget(until)

    def admit_export(self, exported):
        check = cleanup_known(exported)
        monitor = obj(regular(self.session / 'general-monitor/AGENT-STATE.json'))
        need(monitor.get('plan_sha256') == self.args.plan_sha256 and
             monitor.get('phase') == 'TERMINAL_KNOWN_NEEDS_CURRENT_ABSENCE' and
             obj(read_ref(monitor['terminal_check'])) == check,
             'export is not the current original terminal check')

    def finish(self, exported, released, confirmed):
        need(released.get('current_absence', {}).get('current_absence_verified') is True and
             released.get('controller_release', {}).get('owned_release_verified') is True and
             type(released.get('business_passed')) is bool, 'original release or business verdict incomplete')
        note = exported['terminal_check'].get('independent_readonly_check') or {}
        return dict(outcome='BUSINESS_PASSED_AND_ORIGINAL_RELEASE_VERIFIED' if released['business_passed'] else
            'BUSINESS_FAILED_ORIGINAL_RELEASE_VERIFIED', business_passed=released['business_passed'],
            original_release_verified=True, acceptance_scope=self.plan['acceptance_scope'],
            normal_confirmation_cli_completed=confirmed,independent_readonly_check=note)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--plan', type=Path, required=True)
    parser.add_argument('--plan-sha256', required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    os.umask(0o077)
    need(args.output.is_absolute() and args.output.parent == Path('/home/qq') and
         args.output.resolve() == args.output and
         re.fullmatch(r'hepta249-smoke-batch-[A-Za-z0-9._-]+', args.output.name),
         'new canonical /home/qq/hepta249-smoke-batch-* output required')
    args.output.mkdir(mode=0o700, exist_ok=False)
    batch = None
    result = dict(schema='hepta249.smoke-batch.result.v1', case_id=CASE,
        outcome='STOPPED_WITHOUT_SUCCESS_CLAIM', business_passed=False,
        original_release_verified=False, automatic_retry=False, original_state_mutated_by_batch=False,
        source_manifest=PINS['source_manifest'], stages=[])
    try:
        batch = Batch(args)
        result.update(execute_flow(batch))
    except BaseException as error:
        result.update(error=type(error).__name__ + ': ' + str(error), traceback=traceback.format_exc(),
            subsequent_commands_dispatched=False,
            unknown_child_must_be_reconciled_before_any_new_execution=True)
    finally:
        if batch is not None:
            result['stages'] = batch.stages
        save(args.output / 'RESULT.json', result)
        print(json.dumps(result, ensure_ascii=False), flush=True)
    return 0 if result['business_passed'] else (1 if result['original_release_verified'] else 2)


if __name__ == '__main__':
    raise SystemExit(main())
