#!/usr/bin/env python3
"""One General App UI task. Import/host-check never contacts a phone.

The ROOT operator executes this reviewed wrapper only after binding an installed
candidate. It imports frozen ordinary UI transport, keeps a separate durable
Start-once state, exports only bound originals, and never edits an App journal.
"""
import argparse
import fcntl
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import re
import shlex
import stat
import sys
import time
import traceback
import types
import uuid

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))
import business_evidence228 as e
import routing228 as routing
import business249_binding as binding218
import monitor_scope228 as scope
import mobi047_evidence248 as mobi

SCHEMA = 'hepta249.automatic-general-app.host-monitor.v1'
PKG = 'org.trillionnium.hepta.local'
LOCK = Path('/home/qq/.local/state/hepta/razr-operation.lock')
TASK_ROOT = 'files/general-app-v1'
RUN_ROOT = 'files/runs'
STATE = 'AGENT-STATE.json'
FIXED_CONTROLLER = ('schema', 'session_id', 'apk_sha256', 'version_code', 'version_name',
                    'host_boot', 'phone_boot', 'remote', 'pid', 'generation', 'display_id',
                    'display_group_id', 'display_name', 'task', 'instruction', 'instruction_sha256',
                    'bound_display_readback', 'bound_screen_power_lease',
                    'ordinary_dex_mode_attempted', 'ordinary_dex_mode_verified',
                    'ordinary_activation_observed', 'ordinary_activation')


def encode(value):
    return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()


def regular(path, limit=33554432):
    path = Path(path)
    a = path.lstat()
    e.need(path.is_absolute() and path.resolve() == path and stat.S_ISREG(a.st_mode) and
           a.st_nlink == 1 and 0 <= a.st_size <= limit, 'canonical bounded regular HOST input required')
    raw = path.read_bytes(); b = path.lstat()
    e.need(len(raw) == a.st_size and all(getattr(a, key) == getattr(b, key) for key in
           ('st_dev', 'st_ino', 'st_size', 'st_mtime_ns', 'st_ctime_ns')), 'HOST input changed while reading')
    return raw


def reference(path):
    raw = regular(path)
    return dict(path=str(path), bytes=len(raw), sha256=e.sha(raw))


def ref_bytes(row):
    e.need(type(row) is dict and set(row) == {'path', 'bytes', 'sha256'}, 'exact HOST reference required')
    raw = regular(row['path'])
    e.need(len(raw) == row['bytes'] and e.sha(raw) == row['sha256'], 'pinned HOST input changed')
    return raw


def put(path, raw):
    with Path(path).open('xb') as stream:
        stream.write(raw); stream.flush(); os.fsync(stream.fileno())


def persist(directory, value):
    temporary = directory / ('AGENT-STATE.' + uuid.uuid4().hex + '.tmp')
    put(temporary, encode(value)); os.replace(temporary, directory / STATE)
    fd = os.open(directory, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(fd)
    finally:
        os.close(fd)


def load_plan(path, digest, execute):
    plan, common, parent = binding218.load_context(path, digest, execute)
    e.need(plan['route']=='general','General monitor cannot consume native task domain')
    return plan


def load_driver(plan):
    common, parent = binding218.parent_context(plan, True)
    return common.load_driver(parent)


def validate_controller(raw, plan, binding=None):
    c = e.object_bytes(raw, 8388608)
    installed = plan['installed']
    e.need(c.get('schema') == 'hepta.ordinary-owned-ui.v1' and c.get('apk_sha256') == installed['apk_sha256']
           and c.get('version_code') == installed['version_code'] and c.get('version_name') == installed['version_name']
           and c.get('instruction') == plan['instruction'] and
           c.get('instruction_sha256') == e.sha(plan['instruction'].encode()) and
           c.get('target_package') == plan['target_package'] and c.get('target_user') == 10 and
           c.get('selection_mode') == 'automatic' and c.get('expected_profile') == plan['expected_profile']
           and c.get('expected_compute') == 'npu' and c.get('phone_boot') == installed['phone_boot']
           and c.get('ordinary_dex_mode_attempted') is True
           and type(c.get('ordinary_dex_mode_verified')) is dict
           and type(c.get('ordinary_activation_observed')) is dict
           and type(c.get('ordinary_activation')) is dict and
           type(c.get('display_id')) is int and c['display_id'] > 1 and not c.get('start_attempted')
           and not c.get('released') and not c.get('physical_change_latched') and not c.get('explicit_agent_start_attempted'),
           'controller is not this exact unstarted ordinary owned UI')
    current = {key: c.get(key) for key in FIXED_CONTROLLER}
    if binding is not None:
        e.need(current == binding, 'controller generation/task/epoch or install replaced')
    return c, current


def allowed_private(relative, task, runs, mobi_scope=None):
    if relative in (e.AGENT, e.LEGACY_AGENT, e.READONLY, e.CHOICE, e.RUNTIME, e.MODE):
        return True
    if task and e.TASK.fullmatch(task):
        if relative in (routing.ROOT+'/'+task+'/OFFER.json',routing.ROOT+'/'+task+'/MODEL.json',routing.ROOT+'/'+task+'/EXPLICIT.json',routing.ROOT+'/'+task+'/RESULT.json'):
            return True
        prefix = TASK_ROOT + '/' + task + '/'
        if relative.startswith(prefix):
            name = relative[len(prefix):]
            if name in ('task-owner.json', 'RESULT.json', 'RESOURCE-RESULT.json', 'DISPLAY-CLOSE.json',
                        'final-journal.json', 'broker-output.txt', 'CREATE-FAILURE.json',
                        'BROKER-DRAIN.json', 'broker-output-stream.txt'):
                return True
            if re.fullmatch(r'back-rpc-[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\.json', name):
                return True
            if re.fullmatch(r'(?:observation|model)-[0-9a-f]{32}\.json', name):
                return True
            if re.fullmatch(r'attempt-[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\.(?:claim|result)\.json', name):
                return True
    match = re.fullmatch(r'files/runs/([0-9a-f]{32})/(app-receipt\.json|native-result\.json|app-session-receipt\.json|native-session-result\.json|prompt\.txt|system\.txt|grammar\.gbnf|raw-text\.txt)', relative)
    return bool(match and match[1] in runs) or mobi.allowed_private(relative,task,runs,mobi_scope)


def task_inventory_entry(name, task, runs):
    """Name/type inventory only; never read a cleanup capability or recovery body."""
    e.need(type(task) is str and e.TASK.fullmatch(task), 'inventory task identity malformed')
    e.need(type(name) is str and re.fullmatch(r'[A-Za-z0-9._-]+', name),
           'task inventory leaf malformed')
    if re.fullmatch(r'recovery-[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}', name):
        return dict(name=name, kind='directory', inventory_only=True)
    if name in ('cleanup.key', 'retained-cleanup.claim.agent.v1.json', 'broker-output-stream.txt'):
        return dict(name=name, kind='file', inventory_only=True)
    e.need(allowed_private(TASK_ROOT + '/' + task + '/' + name, task, runs),
           'task directory contains unrecognized evidence')
    return dict(name=name, kind='file', inventory_only=False)


def diagnostic_stream_binding(raw, binding):
    """An immutable final diagnostic record may authorize only its bounded output read.

    No field in this record participates in terminal/cleanup/readiness admission.
    Missing, incomplete or unbound records leave the possibly growing stream
    inventory-only; the record itself is still retained as an original.
    """
    try:
        value = e.object_bytes(raw, 32768)
        stream = value.get('stream')
        e.need(type(binding) is dict and value.get('schema') == 'hepta.general-app-broker-drain.v1'
               and value.get('task_id') == binding.get('task_id')
               and value.get('generation') == binding.get('generation')
               and value.get('diagnostic_only') is True
               and value.get('provides_cleanup_proof') is False,
               'diagnostic drain identity differs')
        e.need(type(stream) is dict
               and stream.get('schema') == 'hepta.general-app-broker-output-stream.v1'
               and stream.get('file') == 'broker-output-stream.txt'
               and type(stream.get('limit_bytes')) is int and stream['limit_bytes'] == 2097152
               and stream.get('diagnostic_only') is True
               and stream.get('provides_cleanup_proof') is False
               and all(stream.get(k) is True for k in
                       ('opened', 'closed', 'synced', 'drain_finished', 'path_identity_checked_after_writes'))
               and stream.get('persistence_failure') is None and stream.get('receipt_failure') is None,
               'diagnostic stream is not a closed checked original')
        e.need(type(value.get('captured_bytes')) is int and 0 <= value['captured_bytes'] <= 2097152
               and type(stream.get('bytes_written')) is int
               and stream['bytes_written'] == value['captured_bytes']
               and type(value.get('captured_sha256')) is str
               and re.fullmatch(r'[0-9a-f]{64}', value['captured_sha256'])
               and all(type(value.get(k)) is bool for k in
                       ('output_eof', 'output_overflow', 'output_read_failed')),
               'diagnostic stream length or digest differs')
        return value
    except Exception:
        return None


class Reader:
    """Only registered, fixed, bounded read scripts through frozen Phone."""
    def __init__(self, phone, out, monitor):
        self.phone, self.out, self.m = phone, out, monitor
        self.task = monitor.get('task_binding', {}).get('task_id') if monitor.get('task_binding') else monitor.get('routing_task_id')
        self.runs = set(monitor.get('known_runs', [])); self.reads = []; self.counter = 0
        self.mobi_scope = mobi.new_scope(self.task,monitor)

    def private(self, relative, optional=True, maximum=8388608):
        e.need(allowed_private(relative, self.task, self.runs, self.mobi_scope), 'private read outside exact new task scope')
        e.need(type(maximum) is int and 1 <= maximum <= 8388608, 'read byte bound differs')
        parts = relative.split('/')
        e.need(all(re.fullmatch(r'[A-Za-z0-9._-]+', part) for part in parts), 'private path malformed')
        guards = ''.join('[ -d ' + shlex.quote('/'.join(parts[:i])) + ' ] && [ ! -L ' +
                         shlex.quote('/'.join(parts[:i])) + ' ] || exit 42; ' for i in range(1, len(parts)))
        q = shlex.quote(relative)
        script = guards + ('if [ -f ' + q + ' ] && [ ! -L ' + q + ' ]; then '
                            'before=$(stat -c \'%d:%i:%s:%Y:%Z:%h:%u\' ' + q + ') || exit 45; '
                            'printf \'%s\\n\' \"$before\"; head -c ' + str(maximum + 1) + ' ' + q + ' || exit 46; '
                            'printf \'\\n\'; after=$(stat -c \'%d:%i:%s:%Y:%Z:%h:%u\' ' + q + ') || exit 47; '
                            'printf \'%s\\n\' \"$after\"; [ \"$before\" = \"$after\" ] || exit 48; '
                            'elif [ -e ' + q + ' ] || [ -L ' + q + ' ]; then exit 41; else exit 40; fi')
        self.phone.scripts.add(script)
        rc, framed = self.phone.command(['run-as', PKG, 'sh', '-c', script], 'explicit-private-read',
                                        allowed=(0, 40) if optional else (0,))
        metadata = None; raw = b''
        if rc == 0:
            first, separator, body = framed.partition(b'\n')
            e.need(separator and re.fullmatch(rb'[0-9]+:[0-9]+:[0-9]+:[0-9]+:[0-9]+:[0-9]+:[0-9]+', first),
                   'private original stat header malformed')
            values = [int(v) for v in first.split(b':')]; size = values[2]
            e.need(0 <= size <= maximum and values[5] == 1 and values[6] == 10481 and
                   len(body) == size + 1 + len(first) + 1 and body[size:] == b'\n' + first + b'\n',
                   'private original metadata/readback changed or exceeded bound')
            raw = body[:size]; metadata = dict(zip(('device', 'inode', 'bytes', 'mtime_seconds',
                                                  'ctime_seconds', 'links', 'uid'), values))
        else:
            e.need(framed == b'', 'missing original unexpectedly returned content')
        self.counter += 1
        row = dict(relative=relative, status='ABSENT' if rc == 40 else 'PRESENT', exit_code=rc,
                   bytes=None if rc == 40 else len(raw), sha256=None if rc == 40 else e.sha(raw),
                   phone_stat=metadata, stat_before_equals_after=rc == 0,
                   host_monotonic=time.monotonic(), missing_read_is_not_absence=True)
        if rc == 0:
            path = self.out / ('original-%03d-' % self.counter + parts[-1])
            put(path, raw); row['host_file'] = reference(path)
        self.reads.append(row)
        return None if rc == 40 else raw

    def directory(self, relative, task_files=False):
        e.need(type(task_files) is bool and type(relative) is str, 'directory inventory mode/path malformed')
        if task_files:
            e.need(type(self.task) is str and e.TASK.fullmatch(self.task), 'inventory task identity malformed')
        allowed = (TASK_ROOT, RUN_ROOT, routing.ROOT) if not task_files else (TASK_ROOT + '/' + str(self.task),)
        mobi_requests = not task_files and mobi.allowed_directory(relative,self.mobi_scope)
        e.need(relative in allowed or mobi_requests, 'directory inventory outside exact task namespace')
        q = shlex.quote(relative)
        parts = relative.split('/')
        guards = ''.join('[ -d ' + shlex.quote('/'.join(parts[:i])) + ' ] && [ ! -L ' +
                         shlex.quote('/'.join(parts[:i])) + ' ] || exit 42; ' for i in range(1, len(parts)))
        script = guards + ('if [ ! -e ' + q + ' ] && [ ! -L ' + q + ' ]; then exit 40; fi; '
                  '[ -d ' + q + ' ] && [ ! -L ' + q + ' ] || exit 41; '
                  'for p in ' + q + '/* ' + q + '/.[!.]* ' + q + '/..?*; do '
                  '[ -e "$p" ] || [ -L "$p" ] || continue; [ ! -L "$p" ] || exit 42; '
                  'case "${p##*/}" in *[!A-Za-z0-9._-]*|\'\') exit 44;; esac; '
                  'if [ -f "$p" ]; then kind=F; elif [ -d "$p" ]; then kind=D; else exit 43; fi; '
                  'printf "%s\\t%s\\n" "$kind" "${p##*/}"; done')
        self.phone.scripts.add(script)
        rc, raw = self.phone.command(['run-as', PKG, 'sh', '-c', script], 'explicit-namespace-inventory', allowed=(0, 40))
        e.need(len(raw) <= 1048576 and (rc != 40 or raw == b''), 'namespace listing exceeds bound or absence is malformed')
        e.need(not raw or raw.endswith(b'\n'), 'namespace listing is incomplete')
        rows = [] if rc == 40 else raw.decode('utf-8', 'strict').splitlines()
        e.need(len(rows) <= (128 if task_files else 64 if mobi_requests else 8192), 'namespace count exceeds bound')
        entries = []
        for row in rows:
            fields = row.split('\t')
            e.need(len(fields) == 2 and fields[0] in ('F', 'D'), 'namespace entry type/name is malformed')
            name, kind = fields[1], {'F': 'file', 'D': 'directory'}[fields[0]]
            if task_files:
                entry = task_inventory_entry(name, self.task, self.runs)
            else:
                e.need(e.TASK.fullmatch(name), 'namespace contains unknown names')
                entry = dict(name=name, kind='directory', inventory_only=True)
            e.need(kind == entry['kind'], 'namespace entry has the wrong producer type')
            entries.append(entry)
        names = [entry['name'] for entry in entries]
        e.need(len(names) == len(set(names)), 'namespace contains duplicate entries')
        self.reads.append(dict(relative=relative, kind='DIRECTORY', status='ABSENT' if rc == 40 else 'PRESENT',
                               names=sorted(names), entries=sorted(entries, key=lambda row: row['name']),
                               contents_read=False, inventory_grants_cleanup_proof=False,
                               sha256=e.sha(raw), host_monotonic=time.monotonic()))
        return sorted(names)

    def save_log(self):
        put(self.out / 'PRIVATE-READS.json', encode(self.reads))


def pending(reader):
    a = reader.private(e.AGENT, maximum=196608)
    b = reader.private(e.READONLY, maximum=196608)
    c = reader.private(e.LEGACY_AGENT, maximum=196608)
    e.need(b is None and c is None, 'older read-only journals are separate unresolved sessions')
    return a


def exact_inputs(reader, monitor):
    raw_mode = reader.private(e.MODE, maximum=32768); routing.automatic_mode(raw_mode)
    mode_sha = e.sha(raw_mode or b'')
    if monitor.get('mode_sha256') is not None:
        e.need(mode_sha == monitor['mode_sha256'], 'General task dispatch mode changed')
    monitor['mode_sha256'] = mode_sha
    raw_runtime = reader.private(e.RUNTIME, optional=False, maximum=65536)
    e.runtime(raw_runtime, monitor['compute'], monitor['expected_profile'])
    if monitor.get('runtime_sha256'):
        e.need(e.sha(raw_runtime) == monitor['runtime_sha256'], 'actual configured local runtime changed')
    return e.sha(raw_runtime)


def current_ps(phone, o, state, out, label):
    unused, raw = phone.command(['ps', '-A', '-o', 'UID,PID,PPID,ARGS'], label)
    text = raw.decode('utf-8', 'strict')
    e.need(text.endswith('\n') and len(raw) <= 8388608 and len(text.splitlines()) <= 65536,
           'complete bounded process census required')
    path = out / (label + '.txt'); put(path, raw)
    census = scope.worker_census(text, state, o.MAINCLASS)
    census['raw_sha256'] = e.sha(raw)
    put(out / (label + '.json'), encode(census))
    e.need(not census['busy'], 'another native/model/broker/recovery or unknown Hepta app_process remains')
    return reference(path)


def noncontroller_tasks(snapshot, state):
    return {section: {key: value for key, value in snapshot[section].items()
                      if int(key) != state['task']['task_id']}
            for section in ('live_tasks', 'internal', 'visible', 'hidden')}


def target_absent(snapshot, target):
    for section in ('live_tasks', 'internal', 'visible', 'hidden'):
        for row in snapshot[section].values():
            names = [row.get('base_component'), row.get('activity_component')]
            names += [a.get('component') for a in row.get('activities', [])]
            package_seen = any(type(n) is str and n.startswith(target['package'] + '/') for n in names)
            affinity_seen = type(row.get('affinity')) is str and row['affinity'].startswith(str(target['uid']) + ':')
            e.need(not (row.get('full_uid') == target['uid'] or affinity_seen or
                        package_seen and row.get('user_id') == target['user']), 'selected target task/Recent remains')
            e.need(not package_seen or type(row.get('user_id')) is int, 'target task user is unknown')


def read_routing(reader, monitor):
    names=reader.directory(routing.ROOT)
    added=sorted(set(names)-set(monitor['routing_directories_before']))
    e.need(len(added)<=1,'more than one new automatic-selection task; ownership is unknown')
    task=monitor.get('routing_task_id')
    if task is None:
        if not added:return None,None,None
        task=added[0];monitor['routing_task_id']=task
    e.need(added==[task] and task not in monitor['routing_directories_before'],'original routing namespace changed')
    reader.task=task
    raw=reader.private(routing.ROOT+'/'+task+'/OFFER.json',optional=False,maximum=65536)
    offered=routing.offer(raw,monitor);e.need(offered['task_id']==task,'offer does not own its new directory')
    if monitor.get('routing_offer_sha256'):e.need(e.sha(raw)==monitor['routing_offer_sha256'],'original catalogue changed')
    monitor['routing_offer_sha256']=e.sha(raw);monitor['routing_offer_original']=reader.reads[-1]['host_file']
    monitor['routing_offer']=offered
    raw_model=reader.private(routing.ROOT+'/'+task+'/MODEL.json',maximum=65536)
    proposal=None;chosen=None
    if raw_model is not None:
        proposal=routing.model_record(offered,raw_model,monitor)
        if monitor.get('routing_model_sha256'):e.need(e.sha(raw_model)==monitor['routing_model_sha256'],'original routing model record changed')
        monitor['routing_model_sha256']=e.sha(raw_model);monitor['routing_model_original']=reader.reads[-1]['host_file']
        try:
            unused,reply,chosen=routing.model(offered,raw_model,monitor)
            monitor['routing_reply_status']=reply['status'];monitor['routing_reply_error']=None
        except ValueError as error:
            monitor['routing_reply_status']='invalid';monitor['routing_reply_error']=str(error)
        monitor['routing_model']=proposal;monitor['routing_chosen']=chosen
    elif monitor.get('routing_model_sha256'):
        raise ValueError('original routing model record disappeared')
    raw_explicit=reader.private(routing.ROOT+'/'+task+'/EXPLICIT.json',maximum=65536)
    if raw_explicit is not None:
        e.need(proposal is None and not monitor.get('routing_model_sha256'),
               'explicit target cannot also carry a model selection')
        resolved,chosen=routing.explicit_record(offered,raw_explicit,monitor)
        if monitor.get('routing_explicit_sha256'):
            e.need(e.sha(raw_explicit)==monitor['routing_explicit_sha256'],'original explicit target record changed')
        monitor['routing_explicit_sha256']=e.sha(raw_explicit)
        monitor['routing_explicit_original']=reader.reads[-1]['host_file']
        monitor['routing_explicit']=resolved;monitor['routing_chosen']=chosen
        monitor['routing_reply_status']='explicit_target';monitor['routing_reply_error']=None
    elif monitor.get('routing_explicit_sha256'):
        raise ValueError('original explicit target record disappeared')
    terminal=reader.private(routing.ROOT+'/'+task+'/RESULT.json',maximum=196608)
    if terminal is not None:
        value=e.object_bytes(terminal,196608)
        e.need(value.get('schema')=='hepta.general-app-routing-terminal.v1' and value.get('task_id')==task
            and value.get('owner_sha256')==monitor['instruction_sha256'],'routing terminal belongs to another task')
        if monitor.get('routing_terminal_sha256'):e.need(e.sha(terminal)==monitor['routing_terminal_sha256'],'original routing terminal changed')
        monitor['routing_terminal_sha256']=e.sha(terminal);monitor['routing_terminal_original']=reader.reads[-1]['host_file']
    return offered,proposal,chosen


def bind_journal(raw, monitor):
    value=e.object_bytes(raw,196608)
    offered=monitor.get('routing_offer');proposal=monitor.get('routing_model');chosen=monitor.get('routing_chosen')
    explicit=monitor.get('routing_explicit')
    e.need(type(offered) is dict and type(chosen) is dict
        and ((type(proposal) is dict and explicit is None) or (type(explicit) is dict and proposal is None))
        and value.get('task_id')==monitor.get('routing_task_id'),'journal has no same-task original selection source')
    if explicit is not None:
        e.need(explicit['selection_wire']==value.get('choice_wire'),'journal differs from the original explicit installation')
    target=routing.installation(offered,proposal,chosen,value.get('choice_wire'))
    if monitor.get('target') is not None:
        e.need(monitor['target']==target and monitor['selection_wire']==value['choice_wire'],'actual selected installation changed')
    monitor['target']=target;monitor['selection_wire']=value['choice_wire']
    monitor['expected_app_match']=target['package']==monitor['target_package']
    return e.journal(raw,monitor)


def poll(reader, monitor):
    e.need(monitor.get('start_attempted') is True, 'new task Start has not been attempted')
    offered,proposal,chosen=read_routing(reader,monitor)
    raw = pending(reader)
    names = reader.directory(TASK_ROOT)
    new_names = sorted(set(names) - set(monitor['task_directories_before']))
    e.need(len(new_names) <= 1, 'more than one new explicit task; do not guess ownership')
    if raw is not None:
        lease, fixed = bind_journal(raw, monitor)
        e.need(lease['task_id'] not in monitor['task_directories_before'] and
               (not new_names or new_names == [lease['task_id']]), 'active/new task namespace disagreement')
        monitor['task_binding'] = fixed; monitor['last_display_id'] = lease['display_id']
        monitor['last_journal'] = next(
            row['host_file'] for row in reversed(reader.reads) if row.get('relative') == e.AGENT and row.get('status') == 'PRESENT')
        reader.task = lease['task_id']
        monitor['phase'] = 'CLEANUP_PENDING' if lease['state'] in ('CLOSING', 'CLEANUP_UNKNOWN', 'RELEASED') else 'BUSINESS_RUNNING'
    elif monitor.get('task_binding'):
        reader.task = monitor['task_binding']['task_id']
    elif new_names:
        reader.task = new_names[0]
        archived = reader.private(TASK_ROOT + '/' + reader.task + '/final-journal.json', maximum=196608)
        if archived is not None:
            lease, fixed = bind_journal(archived, monitor)
            e.need(lease['task_id'] == reader.task and lease['state'] == 'RELEASED', 'new archive identity differs')
            monitor['task_binding'] = fixed; monitor['last_display_id'] = lease['display_id']
            monitor['last_journal'] = reader.reads[-1]['host_file']
    if not monitor.get('task_binding'):
        if monitor.get('routing_terminal_original'):
            value=e.object_bytes(ref_bytes(monitor['routing_terminal_original']))
            e.need(value.get('app_resource_created') is False,'App resource exists without its original journal')
            monitor['phase']='ROUTING_TERMINAL_AVAILABLE'
            return dict(phase=monitor['phase'],task_id=monitor['routing_task_id'],release_admitted=False,
                business_result_claimed=False,app_resource_created=False)
        monitor['phase'] = 'PREPARING_OR_START_UNKNOWN'
        return dict(phase=monitor['phase'], task_id=None, preparing_can_have_no_journal=True,
                    release_admitted=False, business_result_claimed=False)
    raw_result = reader.private(TASK_ROOT + '/' + reader.task + '/RESULT.json')
    if raw_result is not None:
        result = e.object_bytes(raw_result)
        e.result_identity(result, 'hepta.general-app-task-terminal.v1', monitor['task_binding'])
        monitor['phase'] = 'TERMINAL_AVAILABLE'
        monitor['terminal_original'] = reader.reads[-1]['host_file']
    return dict(phase=monitor['phase'], task_id=reader.task, original_lease_ms=300000,
                active_journal_observed=raw is not None, release_admitted=False, business_result_claimed=False)


def arm(o, phone, state, monitor, reader, out):
    e.need(not (Path(monitor['session']) / STATE).exists(), 'monitor already armed; no second Start domain')
    e.need(not state.get('general_app_start_attempted'), 'this controller already attempted an explicit task')
    o.require_idle(o.app_observation(phone, out, 'arm-legacy-idle'))
    e.need(pending(reader) is None, 'new explicit task journal already exists')
    runtime_sha = exact_inputs(reader, monitor)
    monitor.update(target=None,selection_wire=None,runtime_sha256=runtime_sha,routing_task_id=None)
    actual = o.physical(phone, out, 'arm-current'); o.bind_task(actual['tasks'], state)
    o.live(phone, state, out, 'arm-owned-controller')
    current_ps(phone, o, state, out, 'arm-processes')
    monitor['noncontroller_tasks_before'] = noncontroller_tasks(actual['tasks'], state)
    scope.unselected_snapshot(actual['tasks'], state)
    monitor['concurrent_main_baseline'] = actual['tasks']
    monitor['concurrent_main_policy'] = scope.SCHEMA
    monitor['task_directories_before'] = reader.directory(TASK_ROOT)
    monitor['run_directories_before'] = reader.directory(RUN_ROOT)
    monitor['routing_directories_before'] = reader.directory(routing.ROOT)
    monitor['phase'] = 'ARMED_NOT_STARTED'; monitor['start_attempted'] = False
    return dict(phase=monitor['phase'], phone_inputs=0, ordinary_ui_start_required=True,
                target_selected_by_host=False,expected_app_is_posthoc_oracle=True,business_result_claimed=False)


def observed_notes_button_variant(node, monitor, instruction_window):
    """Only the exact Moto -> MOTO Button presentation observed on current 212."""
    if not (monitor.get('case_id') == e.CASE_NOTES
            and monitor.get('target_package') == 'com.motorola.stylus'
            and monitor.get('target_user') == 10
            and monitor.get('selected_ui_label') == 'Moto笔记'
            and node.get('text') == '本次应用：MOTO笔记（更改）'
            and node.get('class') == 'android.widget.Button'
            and node.get('package') == PKG
            and node.get('window_id') == instruction_window
            and node.get('visible') is True and node.get('enabled') is True
            and node.get('clickable') is True):
        return False
    saved, target = e.preference(encode(monitor.get('preference')), 'com.motorola.stylus')
    return (target == monitor.get('target')
            and e.configured_label(saved, 'com.motorola.stylus') == monitor['selected_ui_label'])


def instruction_field(o, observation, state, monitor):
    # This is a value read, not an input target. The task field can scroll out
    # of view while the separate Start button remains visible; it still must
    # occur exactly once in the complete current focused Hepta AX tree.
    rows = [node for node in o.focused(observation, state)
            if node.get('class') == 'android.widget.EditText' and node.get('editable') is True
            and node.get('text') == monitor['instruction']]
    e.need(len(rows) == 1, 'current ordinary task field differs from the exact reviewed instruction')
    all_nodes=o.focused(observation,state)
    modes=[n for n in all_nodes if n.get('text') == e.MODE_LABEL and n.get('checked') is True]
    selected=[n for n in all_nodes if n.get('text') == routing.AUTO_LABEL]
    e.need(len(modes)==1 and len(selected)==1,'ordinary Start requires General mode and actual instruction-based selection')
    return {key: rows[0].get(key) for key in ('window_id', 'package', 'class', 'id', 'text', 'editable')}


def reviewed_tap(o, phone, state, monitor, reader, out, session, args):
    label = {'start': e.START_LABEL, 'stop': e.STOP_LABEL, 'recover': e.RECOVER_LABEL}[args.command]
    receipt_ref = o.reference(args.inspection)
    e.need(receipt_ref == state.get('latest_inspection') and receipt_ref['sha256'] not in state['used_inspections'],
           'review inspection is stale or consumed')
    receipt = e.object_bytes(o.read_reference(receipt_ref))
    e.need(receipt['session_id'] == state['session_id'] and receipt['task'] == state['task'] and
           receipt['generation'] == state['generation'] and receipt['display_id'] == state['display_id'] and
           receipt['apk_sha256'] == state['apk_sha256'] and
           0 <= time.monotonic() - receipt['observed_host_monotonic'] <= 120,
           'reviewed frame/controller lifetime or identity differs')
    e.need(e.sha(o.read_reference(receipt['frame'])) == args.frame_sha256 and
           type(args.x) is int and type(args.y) is int and 0 < args.x < 720 and 0 < args.y < 1280,
           'reviewed frame SHA or owned coordinates differ')
    old = e.object_bytes(o.read_reference(receipt['observation']))
    selected = o.selected_button(old, state, label, args.x, args.y, args.node_id)
    owner_field = instruction_field(o, old, state, monitor) if args.command == 'start' else None
    before = o.physical(phone, out, 'before-explicit-tap'); o.bind_task(before['tasks'], state)
    o.require_idle(o.app_observation(phone, out, 'legacy-must-remain-idle'))
    active = pending(reader)
    if args.command == 'start':
        e.need(not monitor['start_attempted'] and monitor['phase'] == 'ARMED_NOT_STARTED' and active is None,
               'Start is one-use; preparing/journal absence cannot reopen it')
        exact_inputs(reader, monitor)
        e.need(reader.directory(TASK_ROOT) == monitor['task_directories_before'], 'new task appeared before Start')
        e.need(reader.directory(routing.ROOT)==monitor['routing_directories_before']
            and reader.directory(RUN_ROOT)==monitor['run_directories_before'],'routing/model namespace changed before Start')
        current_ps(phone, o, state, out, 'before-start-processes')
        e.need(state['host_started_monotonic'] + 900 - time.monotonic() > 420,
               'original controller lifetime lacks task/cleanup reserve')
    elif args.command == 'stop':
        e.need(monitor['start_attempted'] and monitor['phase'] not in ('RELEASED', 'ARMED_NOT_STARTED') and
               not monitor.get('stop_attempted'), 'only this once-started operation may be stopped once')
        poll(reader,monitor)
        if active is not None:
            lease, fixed = bind_journal(active, monitor)
            monitor['task_binding'] = fixed; reader.task = lease['task_id']
    else:
        e.need(monitor.get('task_binding') and active is not None and not monitor.get('recovery_attempted'),
               'normal recovery needs this exact original journal and one explicit attempt')
        lease, fixed = bind_journal(active, monitor)
        e.need(lease['state'] == 'CLEANUP_UNKNOWN', 'recovery is not for an active/ambiguous operation')
        monitor['recovery_journal_sha256'] = e.sha(active)
    fresh_dir = out / 'fresh-reviewed-frame'; fresh_dir.mkdir(mode=0o700)
    actual_ref = o.inspect(phone, state, fresh_dir)
    actual = e.object_bytes(o.read_reference(actual_ref)); fresh = e.object_bytes(o.read_reference(actual['observation']))
    e.need(o.selected_button(fresh, state, label, args.x, args.y, args.node_id) == selected, 'reviewed control changed')
    if owner_field is not None:
        e.need(instruction_field(o, fresh, state, monitor) == owner_field, 'ordinary instruction changed before Start')
    if actual['frame']['sha256'] != args.frame_sha256:
        e.need(args.command == 'stop', 'whole frame changed; inspect the fresh frame before any tap')
        put(out / 'STOP-TARGET-PIXEL-COMPARISON.json', encode(o.unchanged_stop_pixels(receipt, actual, selected)))
    o.live(phone, state, out, 'explicit-input-policy')
    latest = pending(reader)
    if args.command == 'start':
        e.need(latest is None, 'journal appeared before Start')
        exact_inputs(reader, monitor)
    elif latest is not None:
        lease, fixed = bind_journal(latest, monitor)
        e.need(args.command != 'recover' or e.sha(latest) == monitor['recovery_journal_sha256'],
               'normal recovery journal changed before tap')
    elif args.command == 'recover':
        raise ValueError('recovery journal vanished before tap; reconcile instead')
    final_dir = out / 'final-observation'; final_dir.mkdir(mode=0o700)
    deadline = min(time.monotonic() + 1.5, receipt['observed_host_monotonic'] + 120,
                   state['host_started_monotonic'] + 900)
    final = o.p.observe(phone, state, final_dir, o.helper_api)
    e.need(time.monotonic() < deadline and o.selected_button(final, state, label, args.x, args.y, args.node_id) == selected,
           'final AX target changed or original 1.5-second admission expired')
    windows = lambda value: [{k: w.get(k) for k in ('id', 'display_id', 'focused', 'active', 'title')}
                             for w in value['windows']]
    e.need(windows(old) == windows(fresh) == windows(final), 'current owned window changed')
    if owner_field is not None:
        e.need(instruction_field(o, final, state, monitor) == owner_field, 'ordinary instruction changed at final Start AX')
    state['used_inspections'].append(receipt_ref['sha256']); state['latest_inspection'] = None
    state['last_input'] = dict(target=selected, x=args.x, y=args.y, inspection=receipt_ref,
                               dispatch_outcome='UNKNOWN_UNTIL_COMMAND_COMPLETES')
    marker = {'start': 'start_attempted', 'stop': 'stop_attempted', 'recover': 'recovery_attempted'}[args.command]
    monitor[marker] = True; monitor[args.command + '_outcome'] = 'UNKNOWN_UNTIL_COMMAND_COMPLETES'
    if args.command == 'start':
        monitor['phase'] = 'PREPARING_OR_START_UNKNOWN'
        state['general_app_start_attempted'] = True
        state['general_app_monitor_session'] = str(session)
    # Both durable records precede the command. Failure/timeout cannot reopen it.
    persist(session, monitor); o.persist(Path(monitor['controller_session']), state)
    phone.input_token = ['input', '-d', str(state['display_id']), 'tap', str(args.x), str(args.y)]
    phone.input_deadline = deadline
    phone.command(phone.input_token.copy(), 'explicit-' + args.command + '-ordinary-ui', timeout=1.5)
    monitor[args.command + '_outcome'] = 'INPUT_COMMAND_RETURNED_ZERO'
    state['last_input']['dispatch_outcome'] = 'INPUT_COMMAND_RETURNED_ZERO'; state['hepta_ui_inputs'] += 1
    persist(session, monitor); o.persist(Path(monitor['controller_session']), state)
    after = o.physical(phone, out, 'after-explicit-tap'); o.bind_task(after['tasks'], state)
    return dict(tap_dispatched=True, target=selected, start_once=monitor['start_attempted'],
                host_business_app_inputs=0, business_result_claimed=False,
                original_ttl_unchanged=True, new_task=poll(reader, monitor))


def native_originals(reader, monitor, check=None):
    """Read only new runs that name the actual routing/business task."""
    if monitor.get('expected_profile') == mobi.PROFILE:
        return mobi.collect(reader,monitor,check)
    new_runs = sorted(set(reader.directory(RUN_ROOT)) - set(monitor['run_directories_before']))
    e.need(len(new_runs) <= 24, 'new model namespace exceeds one bounded task')
    reader.runs.update(new_runs); monitor['known_runs'] = sorted(reader.runs)
    native = {}; headers = {}
    for run in new_runs:
        prefix = RUN_ROOT + '/' + run + '/'
        app = reader.private(prefix + 'app-receipt.json')
        session = reader.private(prefix + 'app-session-receipt.json')
        e.need((app is None) != (session is None), 'new run has no unique request/session receipt')
        header = e.object_bytes(app if app is not None else session)
        e.need(header.get('task_id') == reader.task, 'new unrelated native run; do not guess or reuse')
        headers[run] = header
        native[run] = {'app-receipt.json' if app is not None else 'app-session-receipt.json': app if app is not None else session}
        wanted = ('native-result.json', 'prompt.txt', 'system.txt', 'grammar.gbnf', 'raw-text.txt') if app is not None else ('native-session-result.json',)
        for name in wanted:
            raw = reader.private(prefix + name)
            if raw is not None:
                native[run][name] = raw
    return native


def verify_model_cleanup(check, native, task):
    """The existing same-task engine/session-original check, without rewriting it."""
    cleanup = check['model_cleanup']; worker = cleanup.get('generation')
    if worker is not None and worker in native and 'mobi047-task-originals' in native[worker]:
        check['mobi047_cleanup'] = mobi.verify_cleanup(check,native[worker]['mobi047-task-originals'],task)
        return
    if worker is not None:
        e.need(e.TASK.fullmatch(worker) and worker in native and 'app-session-receipt.json' in native[worker],
               'same-task native session original missing')
        raw = native[worker]['app-session-receipt.json']; sr = e.object_bytes(raw)
        e.need(e.sha(raw) == cleanup.get('receipt_sha256') and sr.get('worker_generation') == worker and
               sr.get('task_id') == task and sr.get('cleanup_known') == cleanup['cleanup_known'] and
               sr.get('process_exit_observed') == cleanup.get('process_exit_observed'),
               'joint terminal model cleanup receipt differs')
        if 'native-session-result.json' in native[worker]:
            e.need(sr.get('native_session_receipt') == e.object_bytes(native[worker]['native-session-result.json']),
                   'native session original differs from actual app receipt')


def export_task(reader, monitor, out):
    poll(reader, monitor)
    e.need(monitor.get('routing_offer_original') and monitor.get('routing_terminal_original'),
           'an actual completed routing terminal is required; missing journals are not completion')
    offer_raw=ref_bytes(monitor['routing_offer_original']); offered=routing.offer(offer_raw,monitor)
    model_raw=ref_bytes(monitor['routing_model_original']) if monitor.get('routing_model_original') else None
    proposal=routing.model_record(offered,model_raw,monitor) if model_raw is not None else None
    explicit_raw=ref_bytes(monitor['routing_explicit_original']) if monitor.get('routing_explicit_original') else None
    explicit=routing.explicit_record(offered,explicit_raw,monitor)[0] if explicit_raw is not None else None
    e.need(not (proposal is not None and explicit is not None),'routing originals mix two selection sources')
    route_raw=ref_bytes(monitor['routing_terminal_original'])
    originals={};inventory_only=[];hardware=[]
    if monitor.get('task_binding'):
        names=reader.directory(TASK_ROOT+'/'+reader.task,task_files=True)
        stream_binding=None
        if 'BROKER-DRAIN.json' in names:
            raw=reader.private(TASK_ROOT+'/'+reader.task+'/BROKER-DRAIN.json',optional=False,maximum=32768)
            originals['BROKER-DRAIN.json']=raw
            stream_binding=diagnostic_stream_binding(raw,monitor['task_binding'])
        for name in names:
            entry=task_inventory_entry(name,reader.task,reader.runs)
            if name=='broker-output-stream.txt' and stream_binding is not None:
                raw=reader.private(TASK_ROOT+'/'+reader.task+'/'+name,optional=False,maximum=2097152)
                e.need(len(raw)==stream_binding['captured_bytes'] and
                       e.sha(raw)==stream_binding['captured_sha256'],'closed diagnostic stream original differs')
                originals[name]=raw
            elif entry['inventory_only']:
                inventory_only.append(entry);continue
            elif name not in originals:
                originals[name]=reader.private(TASK_ROOT+'/'+reader.task+'/'+name,optional=False,
                                               maximum=32768 if name=='CREATE-FAILURE.json' else 8388608)
            e.need(sum(map(len,originals.values()))<=67108864,'task export byte bound')
        binding=dict(monitor)
        if monitor.get('last_journal'):binding['last_journal_bytes']=ref_bytes(monitor['last_journal'])
        check=e.terminal(originals,binding)
        terminal_value=e.object_bytes(originals['RESULT.json'])
        owner=e.object_bytes(originals['task-owner.json']) if 'task-owner.json' in originals else None
        actual_route=routing.terminal(route_raw,offered,proposal,monitor,terminal_value,owner,
                                      model_raw,monitor.get('routing_chosen'),explicit,explicit_raw)
        check.update(terminal_domain='general_app',app_resource_created=True)
        final_original=next(row['host_file'] for row in reversed(reader.reads)
            if row.get('relative')==TASK_ROOT+'/'+reader.task+'/RESULT.json' and row.get('status')=='PRESENT')
    else:
        actual_route=routing.terminal(route_raw,offered,proposal,monitor,model_raw=model_raw,
                                      chosen=monitor.get('routing_chosen'),explicit=explicit,explicit_raw=explicit_raw)
        e.need(reader.directory(TASK_ROOT)==monitor['task_directories_before'],
               'pre-resource failure has an unexplained new General task directory')
        check=dict(schema=SCHEMA+'.routing-terminal-check',task_id=offered['task_id'],
            generation=None,display_id=None,terminal_domain='routing_before_app',app_resource_created=False,
            terminal_consistent=True,app_goal_verified=False,app_cleanup_known=actual_route['cleanup_known'],
            model_reported_complete=False,case_id=monitor['case_id'],model_rounds=0,action_attempts=0,
            observations=0,model_run_ids=[],model_cleanup=actual_route['model_cleanup'],
            error=actual_route['error'],business_result_claimed=False,phone_operations=0)
        final_original=monitor['routing_terminal_original']
    native=native_originals(reader,monitor,check)
    bound_runs=check['model_run_ids']
    e.need(set(bound_runs)<=set(native),'committed App model originals missing')
    for run in bound_runs:
        model=e.object_bytes(originals['model-'+run+'.json']);n=native[run]
        if 'mobi047-originals' in n:
            args,kw=mobi.request_arguments(n,originals['task-owner.json'],
                originals['observation-'+model['observation_id']+'.json'])
            hardware.append(e.native_request(*args,model,monitor,check,**kw))
        else:
            hardware.append(e.native_request(n['app-receipt.json'],n['native-result.json'],n['prompt.txt'],
                n['grammar.gbnf'],n.get('raw-text.txt'),model,monitor,check))
    if monitor['case_id']==e.CASE_LARK and bound_runs:e.bind_readonly_prompt(check,native,bound_runs)
    if monitor['case_id']==e.cases.SMOKE and bound_runs:e.bind_smoke_prompt(check,native,bound_runs)
    verify_model_cleanup(check,native,reader.task)
    if monitor.get('expected_profile') == mobi.PROFILE:
        e.need(proposal is None,'Mobi task cannot replace the dense catalogue-selector verifier')
    routing_request=None
    if proposal is not None:
        run=proposal['model_run_id']
        e.need(run in native and run not in bound_runs,'selector native request is missing or counted as an App round')
        routing_request=routing.native(offer_raw,model_raw,native[run],monitor,check)
    explicit_request=routing.explicit_proof(offered,explicit_raw,monitor) if explicit_raw is not None else None
    request_runs={run for run,value in native.items() if 'app-receipt.json' in value}
    committed=set(bound_runs)|({proposal['model_run_id']} if proposal is not None else set())
    unbound=sorted(request_runs-committed)
    e.need(committed<=request_runs,'committed request has no original native receipt')
    check.update(routing_native_request=routing_request,routing_explicit_selection=explicit_request,routing_terminal_bound=True,
        routing_model_request_count=int(actual_route['routing_model_request_issued']),
        routing_offer_original=monitor['routing_offer_original'],
        routing_model_original=monitor.get('routing_model_original'),
        routing_explicit_original=monitor.get('routing_explicit_original'),
        routing_terminal_original=monitor['routing_terminal_original'],
        application_selection=actual_route['application_selection'],
        expected_app_match=(explicit_request['expected_app_match'] if explicit_request is not None
                            else routing_request is not None and routing_request['expected_app_match']),
        uncommitted_request_run_ids=unbound,all_native_requests_bound=not unbound,
        additional_routing_request_counted_as_app_round=False,
        manual_choice_required_by_consumer=False,selector_binding_uses_manual_preference=False)
    request_binding_complete = len(hardware) == check['model_rounds']
    task_binding_complete = (monitor.get('expected_profile') != mobi.PROFILE or
                            check.get('mobi047_cleanup',{}).get('native_contract_valid') is True)
    check.update(native_requests=hardware, native_software_request_binding_verified=request_binding_complete and task_binding_complete,
                 native_requests_individually_bound=request_binding_complete,
                 native_output_text_binding_verified=(check['model_rounds'] > 0
                     and len(hardware) == check['model_rounds']
                     and all(row.get('native_output_text_binding_verified') is True for row in hardware)),
                 final_result_original=final_original,
                 copied_cleanup_secret=False, current_phone_absence_verified=False,
                 task_inventory_only_entries=inventory_only, task_inventory_only_contents_read=False,
                 task_inventory_only_grants_cleanup_proof=False,
                 business_passed=False, release_admitted=False)
    path = out / 'TERMINAL-CHECK.json'; put(path, encode(check)); monitor['terminal_check'] = reference(path)
    monitor['phase'] = 'TERMINAL_KNOWN_NEEDS_CURRENT_ABSENCE' if check['app_cleanup_known'] else 'TERMINAL_CLEANUP_UNKNOWN'
    return check


def current_absence(o, phone, state, monitor, reader, out):
    check = e.object_bytes(ref_bytes(monitor['terminal_check']))
    e.need(check['app_cleanup_known'] is True and check['task_id'] == monitor['routing_task_id'],
           'only complete new joint cleanup can admit fresh absence/release')
    no_resource=check.get('terminal_domain')=='routing_before_app'
    e.need(no_resource is (check.get('app_resource_created') is False), 'terminal resource domain differs')
    if not no_resource:
        e.need(monitor.get('task_binding') and check['task_id']==monitor['task_binding']['task_id'],
               'App terminal requires its actual original journal binding')
    result_path=(routing.ROOT if no_resource else TASK_ROOT)+'/'+reader.task+'/RESULT.json'
    fresh_result = reader.private(result_path, optional=False)
    e.need(e.sha(fresh_result) == check['final_result_original']['sha256'], 'task terminal changed since exact export')
    route_raw=reader.private(routing.ROOT+'/'+reader.task+'/RESULT.json',optional=False,maximum=196608)
    e.need(e.sha(route_raw)==check['routing_terminal_original']['sha256'],'actual routing terminal changed since export')
    e.need(monitor.get('concurrent_main_policy') == scope.SCHEMA
           and type(monitor.get('concurrent_main_baseline')) is dict,
           'this monitor requires its own new complete concurrent-main baseline; no old session conversion')
    baseline = monitor['concurrent_main_baseline']
    e.need(noncontroller_tasks(baseline, state) == monitor['noncontroller_tasks_before'],
           'original noncontroller baseline changed')
    previous = baseline
    samples = []
    for wave in (1, 2):
        e.need(pending(reader) is None, 'new active task journal still exists')
        e.need(sorted(set(reader.directory(TASK_ROOT))-set(monitor['task_directories_before']))
               ==([] if no_resource else [reader.task])
               and sorted(set(reader.directory(routing.ROOT))-set(monitor['routing_directories_before']))==[reader.task]
               and sorted(set(reader.directory(RUN_ROOT))-set(monitor['run_directories_before']))==monitor['known_runs'],
               'new task/routing/model namespace changed since the bound terminal export')
        o.require_idle(o.app_observation(phone, out, 'legacy-idle-wave-' + str(wave)))
        actual = o.physical(phone, out, 'explicit-absence-wave-' + str(wave)); o.bind_task(actual['tasks'], state)
        if no_resource:
            concurrent=scope.require_unselected_interval(baseline,actual['tasks'],state)
            concurrent['since_previous_observation']=scope.require_unselected_interval(previous,actual['tasks'],state)
        else:
            target_absent(actual['tasks'], monitor['target'])
            e.need(check['display_id'] not in actual['power']['displays'], 'original business VD remains')
            concurrent = scope.require_concurrent_interval(baseline, actual['tasks'], state, monitor['target'])
            concurrent['since_previous_observation'] = scope.require_concurrent_interval(previous, actual['tasks'], state, monitor['target'])
        previous = actual['tasks']
        o.live(phone, state, out, 'absence-controller-wave-' + str(wave))
        process = current_ps(phone, o, state, out, 'absence-processes-' + str(wave))
        samples.append(dict(physical=actual['physical'], tasks_sha256=e.sha(encode(actual['tasks'])),
                            process_original=process, new_journals_absent=True,
                            original_business_display_absent=True if not no_resource else None,
                            selected_task_recent_absent=True if not no_resource else None,
                            no_app_resource_created=no_resource,
                            noncontroller_task_projection_unchanged=concurrent['whole_noncontroller_projection_unchanged'],
                            protected_noncontroller_scope_unchanged=True, main_navigation_observation=concurrent))
    result = dict(schema=SCHEMA + '.current-absence', task_id=check['task_id'], generation=check['generation'],
                  before=samples[0], after=samples[1], current_absence_verified=True,
                  business_goal_verified=check['app_goal_verified'], main_screen_inputs=0, cover_screen_inputs=0,
                  host_business_app_inputs=0, original_ttl_unchanged=True)
    path = out / 'CURRENT-ABSENCE.json'; put(path, encode(result)); monitor['current_absence'] = reference(path)
    return result


def require_never_started(monitor, state):
    """Only an armed task with no attempted Start has a cancellation domain."""
    e.need(monitor.get('phase') == 'ARMED_NOT_STARTED'
           and monitor.get('start_attempted') is False
           and 'task_binding' in monitor and monitor['task_binding'] is None
           and monitor.get('known_runs') == []
           and monitor.get('stop_attempted') is False
           and monitor.get('recovery_attempted') is False
           and monitor.get('terminal_check') is None
           and monitor.get('current_absence') is None,
           'cancel-before-start requires this exact armed never-started task')
    e.need(not state.get('general_app_start_attempted')
           and not state.get('start_attempted')
           and not state.get('explicit_agent_start_attempted')
           and not state.get('released') and not state.get('physical_change_latched'),
           'a started, released or physically escaped controller cannot use never-started cancellation')
    e.need(monitor.get('concurrent_main_policy') == scope.SCHEMA
           and type(monitor.get('concurrent_main_baseline')) is dict
           and type(monitor.get('noncontroller_tasks_before')) is dict,
           'original complete arm-time concurrent-main baseline required')
    e.need(noncontroller_tasks(monitor['concurrent_main_baseline'], state)
           == monitor['noncontroller_tasks_before'], 'original arm-time noncontroller scope differs')
    e.need(monitor.get('routing_task_id') is None and monitor.get('target') is None
           and monitor.get('selection_wire') is None, 'never-started automatic task cannot have an App selection')
    for key in ('task_directories_before', 'run_directories_before', 'routing_directories_before'):
        names = monitor.get(key)
        e.need(type(names) is list and len(names) <= 8192
               and all(type(name) is str and e.TASK.fullmatch(name) for name in names)
               and names == sorted(set(names)), 'original complete arm-time namespace baseline required')


def never_started_absence(o, phone, state, monitor, reader, out):
    require_never_started(monitor, state)
    baseline = monitor['concurrent_main_baseline']; previous = baseline
    samples = []
    for wave in (1, 2):
        e.need(pending(reader) is None, 'a task journal appeared before never-started cancellation')
        tasks = reader.directory(TASK_ROOT); runs = reader.directory(RUN_ROOT); routes=reader.directory(routing.ROOT)
        e.need(tasks == monitor['task_directories_before']
               and runs == monitor['run_directories_before'] and routes==monitor['routing_directories_before'],
               'task/run namespace changed after arm; Start outcome must not be guessed')
        o.require_idle(o.app_observation(phone, out, 'never-started-idle-' + str(wave)))
        actual = o.physical(phone, out, 'never-started-current-' + str(wave))
        o.bind_task(actual['tasks'], state)
        concurrent = scope.require_unselected_interval(baseline, actual['tasks'], state)
        concurrent['since_previous_observation'] = scope.require_unselected_interval(previous, actual['tasks'], state)
        previous = actual['tasks']
        o.live(phone, state, out, 'never-started-controller-' + str(wave))
        process = current_ps(phone, o, state, out, 'never-started-processes-' + str(wave))
        samples.append(dict(physical=actual['physical'], tasks_sha256=e.sha(encode(actual['tasks'])),
                            process_original=process, pending_absent=True,
                            new_task_and_run_namespaces_unchanged=True,routing_namespace_unchanged=True,
                            selected_target_absent=None,target_selected_by_host=False,
                            protected_noncontroller_scope_unchanged=True,
                            main_navigation_observation=concurrent))
    result = dict(schema=SCHEMA + '.never-started-absence', before=samples[0], after=samples[1],
                  never_started_verified=True, current_absence_verified=True,
                  business_goal_verified=False, business_passed=False, task_terminal_fabricated=False,
                  original_ttl_unchanged=True, model_starts=0, host_business_app_inputs=0,
                  main_screen_inputs=0, cover_screen_inputs=0)
    path = out / 'NEVER-STARTED-CHECK.json'; put(path, encode(result))
    monitor['never_started_check'] = reference(path)
    return result


def release_controller(o, phone, state, out, session):
    """Original ordinary release, with actual process identity after removal.
    The only write remains the original once-only stop file for this helper.
    """
    o.require_idle(o.app_observation(phone, out, 'owned-release-guard'))
    if state.get('start_attempted'):
        e.need(state.get('business_start_observed') is True, 'unconfirmed Start cannot be abandoned by ordinary release')
    e.need(not state.get('released'), 'this helper was already released')
    before = o.physical(phone, out, 'before-release')
    live_present = state['display_id'] in before['power']['displays']
    terminal = o.p.read(phone, state['remote'] + '/terminal.json', 'release-terminal-before')
    if terminal is None:
        e.need(live_present, 'helper terminal missing and display already absent; retain unknown state')
        o.bind_task(before['tasks'], state); o.live(phone, state, out, 'policy-release')
        e.need(not state.get('release_requested'), 'previous stop dispatch uncertain; no automatic repeat')
        state['release_requested'] = True; o.persist(session, state)
        phone.command(['touch', state['remote'] + '/stop'], 'stop-only-owned-helper')
    until = time.monotonic() + 8
    while terminal is None and time.monotonic() < until:
        terminal = o.p.read(phone, state['remote'] + '/terminal.json', 'release-terminal-after')
        if terminal is None:
            time.sleep(.2)
    e.need(terminal is not None, 'no terminal receipt; release is unverified')
    value = json.loads(terminal)
    e.need(value.get('generation') == state['generation'] and value.get('display_id') == state['display_id']
           and value.get('status') == 'release_requested' and value.get('release_verified') is False
           and value.get('requires_independent_owned_display_and_task_absence') is True,
           'terminal identity/protocol differs')
    put(out / 'terminal.json', terminal)
    process_reads = []
    for wave in (1, 2):
        after = o.physical(phone, out, 'after-release-' + str(wave))
        e.need(state['display_id'] not in after['power']['displays'], 'owned display still exists')
        e.need(not any(row.get('task_id') == state['task']['task_id'] for section in scope.SECTIONS
                       for row in after['tasks'][section].values()), 'owned task or recents still exist')
        unused, raw = phone.command(['ps', '-A', '-o', 'UID,PID,PPID,ARGS'], 'release-processes-' + str(wave))
        path = out / ('release-processes-' + str(wave) + '.txt'); put(path, raw)
        e.need(len(raw) <= 8388608 and len(raw.splitlines()) <= 65536, 'bounded complete release process census required')
        census = scope.worker_census(raw.decode('utf-8', 'strict'), state, o.MAINCLASS, owner_required=False)
        e.need(not census['busy'], 'actual native/broker/helper or unknown Java worker remains after release')
        process_reads.append(dict(raw=reference(path), census=census))
        if wave == 1:
            time.sleep(.2)
    state['released'] = True; state['status'] = 'OWN_HELPER_DISPLAY_TASK_ABSENCE_VERIFIED'
    return dict(owned_release_verified=True, app_cleanup_claimed=False, other_tasks_modified=False,
                process_reads=process_reads, process_identity_does_not_scan_notification_payload=True)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('command', choices=('host-check', 'arm', 'capture', 'start', 'stop', 'recover', 'poll', 'export', 'release', 'cancel-before-start'))
    p.add_argument('--plan', type=Path, required=True); p.add_argument('--plan-sha256', required=True)
    p.add_argument('--session', type=Path); p.add_argument('--controller-session', type=Path)
    p.add_argument('--inspection', type=Path); p.add_argument('--frame-sha256'); p.add_argument('--node-id')
    p.add_argument('--x', type=int); p.add_argument('--y', type=int)
    args = p.parse_args(); plan = load_plan(args.plan, args.plan_sha256, args.command != 'host-check')
    if args.command == 'host-check':
        print(json.dumps(dict(schema=SCHEMA + '.host-check', passed=True, execution_ready=plan.get('execution_ready') is True,
                              phone_operations=0, installed_or_business_pass_claimed=False)))
        return 0
    session = Path(plan['controller_session']) / 'general-monitor'
    e.need(args.session is None or args.session == session, 'exact case monitor directory required')
    e.need(session is not None and session.is_absolute() and session.resolve() == session and
           session.parent == Path(plan['controller_session']) and re.fullmatch(r'[A-Za-z0-9._-]+', session.name),
           'independent canonical monitor session required')
    if args.command == 'arm':
        session.mkdir(mode=0o700, parents=False, exist_ok=False)
    e.need(session.is_dir() and not session.is_symlink(), 'existing own monitor session required')
    out = Path(plan['controller_session']) / ('entry-' + str(time.time_ns()) + '-general-' + args.command); out.mkdir(mode=0o700)
    result = dict(schema=SCHEMA + '.result', command=args.command, passed=False, main_screen_inputs=0,
                  cover_screen_inputs=0, host_business_app_inputs=0, private_app_mutations=0,
                  host_external_model_requests=0, automatic_retry=False, evidence_dir=str(out))
    fd = None; locked = False; monitor = None; state = None; reader = None; o = None
    try:
        if args.command == 'arm':
            controller = Path(plan['controller_session'])
            e.need(args.controller_session is None or args.controller_session == controller, 'exact common controller required')
            e.need(controller is not None and controller.is_absolute() and controller.resolve() == controller and
                   controller.parent == Path(plan['controller_session_root']), 'existing exact controller session required')
            monitor = dict(schema=SCHEMA, session=str(session), controller_session=str(controller), plan_sha256=args.plan_sha256,
                           instruction=plan['instruction'], instruction_sha256=e.sha(plan['instruction'].encode()), test_note=plan['test_note'], case_id=plan['case_id'],
                           target_package=plan['target_package'], target_user=10, compute=plan['compute'], expected_compute=plan['expected_compute'], expected_profile=plan['expected_profile'], expected_runtime=plan['expected_runtime'], route=plan['route'], acceptance_scope=plan['acceptance_scope'], order_or_payment_claimed=False,
                           task_binding=None, known_runs=[], start_attempted=False, stop_attempted=False,
                           recovery_attempted=False, phase='ARMING')
        else:
            monitor = e.object_bytes(regular(session / STATE))
            e.need(monitor.get('schema') == SCHEMA and monitor.get('session') == str(session) and
                   monitor.get('plan_sha256') == args.plan_sha256, 'monitor original PLAN/session changed')
            controller = Path(monitor['controller_session'])
        o = load_driver(plan)
        raw = regular(controller / 'STATE.json'); put(out / 'CONTROLLER-STATE-BEFORE.json', raw)
        state, binding = validate_controller(raw, plan, monitor.get('controller_binding'))
        monitor['controller_binding'] = binding
        a = LOCK.lstat()
        e.need(stat.S_ISREG(a.st_mode) and a.st_nlink == 1 and a.st_uid == a.st_gid == 1000 and
               stat.S_IMODE(a.st_mode) == 0o600, 'canonical shared phone mutex required')
        fd = os.open(LOCK, os.O_RDWR | os.O_NOFOLLOW); fcntl.flock(fd, fcntl.LOCK_EX | fcntl.LOCK_NB); locked = True
        e.need((a.st_dev, a.st_ino) == (os.fstat(fd).st_dev, os.fstat(fd).st_ino), 'mutex replaced')
        # Re-read mutable controller state only after holding the shared lock.
        fresh = regular(controller / 'STATE.json')
        e.need(fresh == raw, 'controller state changed before mutex admission')
        phone = o.Phone(out, fd, state)
        result['installed_current'] = phone.installed()
        reader = Reader(phone, out, monitor)
        if args.command == 'arm':
            result.update(arm(o, phone, state, monitor, reader, out))
        elif args.command == 'capture':
            before = o.physical(phone, out, 'before-explicit-capture'); o.bind_task(before['tasks'], state)
            directory = out / 'review'; directory.mkdir(mode=0o700)
            result['inspection'] = o.inspect(phone, state, directory)
            after = o.physical(phone, out, 'after-explicit-capture'); o.bind_task(after['tasks'], state)
            result['new_task'] = poll(reader, monitor) if monitor['start_attempted'] else dict(phase=monitor['phase'])
        elif args.command in ('start', 'stop', 'recover'):
            e.need(args.inspection is not None and args.frame_sha256 is not None, 'a separately reviewed current PNG is required')
            result.update(reviewed_tap(o, phone, state, monitor, reader, out, session, args))
        elif args.command == 'poll':
            result.update(poll(reader, monitor))
        elif args.command == 'export':
            result['terminal_check'] = export_task(reader, monitor, out)
        elif args.command == 'cancel-before-start' or (args.command == 'release' and monitor.get('start_attempted') is False):
            result['never_started_absence'] = never_started_absence(o, phone, state, monitor, reader, out)
            result['controller_release'] = release_controller(o, phone, state, out, controller)
            e.need(result['controller_release'].get('owned_release_verified') is True, 'controller release is unknown')
            monitor['phase'] = 'CANCELLED_BEFORE_START'
            result.update(never_started_verified=True, business_passed=False, business_goal_verified=False,
                          task_terminal_fabricated=False, model_starts=0, original_release_invoked=True)
        else:
            e.need(monitor.get('terminal_check'), 'release needs independent new terminal export; old idle is insufficient')
            result['current_absence'] = current_absence(o, phone, state, monitor, reader, out)
            result['controller_release'] = release_controller(o, phone, state, out, controller)
            e.need(result['controller_release'].get('owned_release_verified') is True, 'controller release is unknown')
            monitor['phase'] = 'RELEASED'
            check = e.object_bytes(ref_bytes(monitor['terminal_check']))
            result['business_passed'] = (check.get('all_native_requests_bound') is True
                and routing.requires_routing(check) and e.business_passed(check))
            result['business_scope'] = e.business_scope(monitor['case_id'])
            result['app_goal_verified_preserved'] = check['app_goal_verified']
        phone.installed()
        result['passed'] = True
    except BaseException as error:
        result.update(error=type(error).__name__ + ': ' + str(error), traceback=traceback.format_exc())
    finally:
        try:
            if locked and monitor is not None:
                if reader is not None:
                    reader.save_log()
                persist(session, monitor)
                if state is not None and o is not None:
                    o.persist(Path(monitor['controller_session']), state)
                    put(out / 'CONTROLLER-STATE-AFTER.json', encode(state))
                put(out / 'MONITOR-STATE-AFTER.json', encode(monitor))
        finally:
            if fd is not None:
                if locked:
                    fcntl.flock(fd, fcntl.LOCK_UN)
                os.close(fd)
        result['canonical_operation_lock_acquired'] = locked
        put(out / 'RESULT.json', encode(result)); print(json.dumps(result, ensure_ascii=False))
    return 0 if result['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
