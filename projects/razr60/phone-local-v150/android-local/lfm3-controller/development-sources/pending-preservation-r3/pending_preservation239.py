"""Policy-bound data-only components for a pending-preserving update candidate.

These functions perform no I/O, execute no subprocess, and confer no installation,
recovery, absence, freshness, or business authority. The caller must independently
verify original collector/checker receipts, current resource observations, signed
artifacts, the canonical operation lock, and the one-shot install claim. A saved
inventory is a declaration, not proof that the phone currently has those bytes.

Derived from the verified 232 maintenance inventory contract and 236 physical
observation comparison. No original installer module is imported or executed.
"""

import fnmatch
import json
import math
import re
import stat

JOURNAL = 'files/general-app.active.v1.json'
CONTROL = 'files/control-session.json'
LATCH = 'files/control-session.interrupted.json'
RUNTIME = 'files/model/runtime-config.json'
META_KEYS = frozenset(('device', 'inode', 'mode', 'bytes', 'mtime_seconds',
                       'ctime_seconds', 'links', 'uid', 'gid'))
STAT7_KEYS = META_KEYS - {'mode', 'gid'}
MAX_ENTRIES = 65536
METADATA_ONLY = ('*.key', '*.keystore', '*/retained-cleanup.claim.*',
                 '*/retained-cleanup-keys/*', '*/cleanup-capabilities/*',
                 '*/background-capabilities/*')
OTHER_PENDING = (
    'files/background-session.active.json', 'files/explicit-agent.active.v1.json',
    'files/explicit-readonly.active.v2.json', 'files/web-helper.active.json',
    'files/background-permission-interrupted.json', 'files/qualification-scope.json',
    'files/local-model-receive.pending.json', 'files/local-model-import.pending.json',
    'files/runtime-settings/pending.json')
INVENTORY_SCHEMAS = frozenset(('hepta232.app-data-inventory.v1',
                              'hepta236.app-data-inventory.v1',
                              'hepta239.pending-inventory.v1'))
PHYSICAL_KEYS = ('physical_task_projection', 'other_app_task_projection',
                 'physical_display_projection', 'physical_focus_projection')


class ValidationError(ValueError):
    pass


def need(value, message):
    if not value:
        raise ValidationError(message)


def authority_boundary():
    """Deliberately unconditional, even when all saved-data comparisons pass."""
    return dict(data_only=True, original_receipts_verified=False,
                current_phone_verified=False, current_absence_verified=False,
                freshness_verified=False, install_admitted=False,
                recovery_admitted=False, business_admitted=False,
                grants_action_authority=False, module_phone_operations=0)


def strict_object(raw, maximum=32 * 1048576):
    need(type(raw) is bytes and 0 < len(raw) <= maximum, 'bounded JSON bytes required')
    def pairs(rows):
        result = {}
        for key, value in rows:
            need(key not in result, 'duplicate JSON key: ' + key)
            result[key] = value
        return result
    def constant(unused):
        raise ValidationError('nonfinite JSON constant')
    def finite_float(token):
        value = float(token)
        need(math.isfinite(value), 'nonfinite JSON numeric literal')
        return value
    value = json.loads(raw.decode('utf-8', 'strict'), object_pairs_hook=pairs,
                       parse_constant=constant, parse_float=finite_float)
    need(type(value) is dict, 'JSON object required')
    return value


def _path(path):
    need(type(path) is str and 0 < len(path) <= 4094
         and re.fullmatch(r'[A-Za-z0-9._/-]+', path)
         and all(part not in ('', '.', '..') for part in path.split('/')),
         'canonical relative inventory path required')
    need(not any(path == p or path.startswith(p + '/')
                 for p in ('cache', 'code_cache', 'lib')), 'managed exclusion changed')


def _digest(value):
    return type(value) is str and re.fullmatch(r'[0-9a-f]{64}', value) is not None


def _reference(value):
    need(type(value) is dict and set(value) == {'path', 'bytes', 'sha256'}
         and type(value['path']) is str and value['path'].startswith('/')
         and '\0' not in value['path'] and len(value['path']) <= 4096
         and type(value['bytes']) is int and 0 <= value['bytes'] <= 32 * 1048576
         and _digest(value['sha256']), 'bounded original file reference required')


def validate_policy(policy):
    """Validate identity declarations; format validation grants no authority."""
    need(type(policy) is dict and set(policy) == {
         'schema', 'serial', 'phone_boot', 'uid', 'installed', 'task_id', 'generation',
         'journal_sha256', 'failed_result', 'legacy_task_id'}
         and policy['schema'] == 'hepta.pending-preservation-policy.v1',
         'explicit complete preservation policy required')
    need(type(policy['serial']) is str and re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9._-]{0,127}', policy['serial'])
         and type(policy['uid']) is int and 10000 <= policy['uid'] <= 2147483647,
         'formatted serial and application UID required')
    for key in ('phone_boot', 'generation'):
        need(type(policy[key]) is str and re.fullmatch(
             r'[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}', policy[key]),
             'canonical policy UUID required')
    for key in ('task_id', 'legacy_task_id'):
        need(type(policy[key]) is str and re.fullmatch(r'[0-9a-f]{32}', policy[key]),
             'canonical policy task id required')
    need(_digest(policy['journal_sha256']), 'complete policy journal digest required')
    installed = policy['installed']
    need(type(installed) is dict and set(installed) == {'apk_sha256', 'version_code', 'version_name'}
         and _digest(installed['apk_sha256']) and type(installed['version_code']) is int
         and 0 < installed['version_code'] <= 2147483647
         and type(installed['version_name']) is str
         and re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9._+-]{0,127}', installed['version_name']),
         'complete policy installed artifact identity required')
    failed = policy['failed_result']
    need(type(failed) is dict and set(failed) == {'bytes', 'sha256'}
         and type(failed['bytes']) is int and 0 < failed['bytes'] <= 32 * 1048576
         and _digest(failed['sha256']), 'complete policy failed-result identity required')
    return policy


def _scope(policy):
    validate_policy(policy)
    task_root = 'files/general-app-v1/' + policy['task_id']
    return (task_root, task_root + '/RESULT.json', task_root + '/task-owner.json',
            'files/control-tasks/' + policy['legacy_task_id'] + '/')


def validate_inventory(value, policy):
    """Validate a complete inventory's data shape, without authenticating its origin."""
    uid = validate_policy(policy)['uid']
    need(type(value) is dict and value.get('schema') in INVENTORY_SCHEMAS
         and value.get('complete') is True and value.get('content_hashed') is True
         and value.get('collection_method') == 'complete_names_batched_stat_hash_stat.v1'
         and value.get('excluded_android_managed_paths') == ['cache', 'code_cache', 'lib']
         and value.get('secret_body_exported') is False
         and value.get('known_capability_paths_metadata_only') is True
         and type(value.get('inventory_entry_cap')) is int
         and value['inventory_entry_cap'] == MAX_ENTRIES
         and type(value.get('entries')) is dict
         and 0 < len(value['entries']) <= MAX_ENTRIES, 'complete hashed inventory contract required')
    entries = value['entries']
    for path, row in entries.items():
        _path(path)
        need(type(row) is dict and set(row) in (
             {'kind', 'metadata', 'sha256'}, {'kind', 'metadata', 'sha256', 'link_target'}),
             'inventory entry fields differ')
        md = row['metadata']
        need(type(md) is dict and set(md) == META_KEYS
             and all(type(v) is int for v in md.values()) and md['uid'] == uid
             and md['device'] >= 0 and md['inode'] > 0 and md['mode'] >= 0
             and md['bytes'] >= 0 and md['links'] >= 1 and md['gid'] >= 0,
             'complete nine-field App-owned identity required')
        secret = any(fnmatch.fnmatchcase(path, p) for p in METADATA_ONLY)
        if stat.S_ISREG(md['mode']):
            expected = 'metadata_only' if secret else 'file'
        elif stat.S_ISDIR(md['mode']):
            expected = 'directory'
        elif stat.S_ISLNK(md['mode']):
            expected = 'symlink'
        else:
            raise ValidationError('unsupported private object type')
        need(row['kind'] == expected, 'kind/mode/secret classification differs')
        need(_digest(row['sha256']) if expected == 'file' else row['sha256'] is None,
             'complete ordinary hash or metadata-only secret required')
        if expected == 'symlink':
            need(type(row.get('link_target')) is str and '\0' not in row['link_target']
                 and len(row['link_target'].encode('utf-8')) <= 4096,
                 'bounded symlink observation required')
        else:
            need('link_target' not in row, 'non-symlink has link target')
        parts = path.split('/')
        for n in range(1, len(parts)):
            parent = entries.get('/'.join(parts[:n]))
            need(type(parent) is dict and parent.get('kind') == 'directory',
                 'complete directory ancestry required; never traverse a symlink')
    need(all(entries.get(p, {}).get('kind') == 'directory' for p in ('files', 'shared_prefs')),
         'complete persistent root domains required')
    return value


def validate_context(context, policy):
    """Bind context to explicit policy; caller must verify original receipts."""
    task_root, failed_result, owner, unused_legacy = _scope(policy)
    protected = frozenset((JOURNAL, CONTROL, RUNTIME, failed_result, owner))
    need(type(context) is dict and set(context) == {
         'schema', 'serial', 'phone_boot', 'uid', 'task_id', 'generation',
         'installed_before', 'protected_files', 'task_inventory'}
         and context['schema'] == 'hepta239.pending-preservation-context.v1'
         and context['serial'] == policy['serial'] and context['phone_boot'] == policy['phone_boot']
         and type(context['uid']) is int and context['uid'] == policy['uid']
         and context['task_id'] == policy['task_id'] and context['generation'] == policy['generation'],
         'policy-bound context identity required')
    installed = context['installed_before']
    need(type(installed) is dict and set(installed) == {
         'serial', 'phone_boot', 'uid', 'apk_path', 'apk_sha256', 'version_code', 'version_name'}
         and installed['serial'] == policy['serial'] and installed['phone_boot'] == policy['phone_boot']
         and type(installed['uid']) is int and installed['uid'] == policy['uid']
         and installed['apk_sha256'] == policy['installed']['apk_sha256']
         and type(installed['version_code']) is int and installed['version_code'] == policy['installed']['version_code']
         and installed['version_name'] == policy['installed']['version_name']
         and type(installed['apk_path']) is str
         and re.fullmatch(r'/data/app/[A-Za-z0-9_+=~/.-]+/base\.apk', installed['apk_path'])
         and '..' not in installed['apk_path'].split('/'), 'policy-bound installed identity differs')
    pins = context['protected_files']
    need(type(pins) is dict and set(pins) == protected, 'complete five protected paths required')
    for path, pin in pins.items():
        need(type(pin) is dict, 'protected pin object required')
        if pin.get('status') == 'ABSENT':
            need(path == owner and set(pin) == {'status'}, 'only current task owner may be absent')
            continue
        need(set(pin) == {'status', 'file', 'phone_stat7'} and pin['status'] == 'PRESENT',
             'complete original protected file pin required')
        _reference(pin['file'])
        md = pin['phone_stat7']
        need(type(md) is dict and set(md) == STAT7_KEYS
             and all(type(v) is int for v in md.values()) and md['uid'] == policy['uid']
             and md['links'] == 1 and md['bytes'] == pin['file']['bytes']
             and md['device'] >= 0 and md['inode'] > 0, 'original protected stat identity required')
    need(pins[JOURNAL]['file']['sha256'] == policy['journal_sha256'], 'policy pending journal pin differs')
    result = pins[failed_result]['file']
    need((result['bytes'], result['sha256']) == (policy['failed_result']['bytes'], policy['failed_result']['sha256']),
         'policy failed business result pin differs')
    children = context['task_inventory']
    need(type(children) is dict and 0 < len(children) <= 128
         and children.get('RESULT.json') == 'file', 'complete bounded task namespace required')
    for name, kind in children.items():
        _path(name)
        need('/' not in name and kind in ('file', 'directory'), 'immediate task child differs')
    need((owner.rsplit('/', 1)[1] in children) == (pins[owner]['status'] == 'PRESENT'),
         'task owner presence differs across context')
    return context


def validate_pending_inventory(value, context, policy):
    task_root, unused_failed, unused_owner, unused_legacy = _scope(policy)
    validate_inventory(value, policy)
    validate_context(context, policy)
    entries = value['entries']
    need(all(p not in entries for p in OTHER_PENDING), 'other active/pending marker present')
    need(not any(re.fullmatch(r'files/control-session\.recovery-pending-[0-9a-f]{32}\.record', p)
                 for p in entries), 'unfinished App recovery barrier present')
    for path, pin in context['protected_files'].items():
        if pin['status'] == 'ABSENT':
            need(path not in entries, 'observed absent current task owner reappeared')
            continue
        row = entries.get(path, {})
        need(row.get('kind') == 'file' and row.get('sha256') == pin['file']['sha256']
             and {k: row.get('metadata', {}).get(k) for k in STAT7_KEYS} == pin['phone_stat7'],
             'protected policy-bound original differs: ' + path)
    need(entries.get(task_root, {}).get('kind') == 'directory', 'current task directory missing')
    prefix = task_root + '/'
    children = {p[len(prefix):]: ('file' if r['kind'] == 'metadata_only' else r['kind'])
                for p, r in entries.items()
                if p.startswith(prefix) and '/' not in p[len(prefix):]}
    need(children == context['task_inventory'], 'current task namespace differs')
    return value


def compare_saved_pending(before, after, context, policy):
    """Compare all persistent entries and preserve the original unresolved task."""
    task_root, unused_failed, unused_owner, legacy_root = _scope(policy)
    validate_pending_inventory(before, context, policy)
    validate_pending_inventory(after, context, policy)
    a, b = before['entries'], after['entries']
    added, removed = sorted(set(b) - set(a)), sorted(set(a) - set(b))
    content = sorted(p for p in a.keys() & b.keys()
                     if any(a[p].get(f) != b[p].get(f) for f in ('kind', 'sha256', 'link_target')))
    metadata = sorted(p for p in a.keys() & b.keys() if a[p]['metadata'] != b[p]['metadata'])
    changed = set(added + removed + content + metadata)
    models = {p for p in a.keys() | b.keys() if p.endswith('.gguf')}
    return dict(schema='hepta239.saved-pending-preservation-comparison.v1',
                comparison_passed=not changed, **authority_boundary(),
                task_id=policy['task_id'], generation=policy['generation'],
                membership_unchanged=not (added or removed), content_unchanged=not content,
                metadata_unchanged=not metadata, models_unchanged=not (models & changed),
                models_count=len(models),
                settings_unchanged=not any(p.startswith(('shared_prefs/', 'files/runtime-settings/'))
                                           or p == RUNTIME for p in changed),
                general_unchanged=not any(p.startswith(task_root + '/')
                                         or p in (task_root, JOURNAL, CONTROL, LATCH) for p in changed),
                historical_native_recovery_unchanged=not any(
                    p.startswith((legacy_root, 'files/session-recovery/',
                                  'files/session-acknowledgements/')) for p in changed),
                deltas=dict(added=added, removed=removed, content_changed=content,
                            metadata_changed=metadata),
                any_delta_requires_readonly_reconciliation=True,
                delta_is_not_automatically_data_loss=True)


def physical_device_identity(dm):
    """The236 stable-ID parser, retained separately from focus/power observations."""
    need(type(dm) is str and dm.endswith('\n') and not any(x in dm for x in (
         'Permission Denial:', "Can't find service:", 'DUMP TIMEOUT', 'Dump timed out')),
         'complete physical display original required')
    sizes = list(re.finditer(r'(?m)^  Logical Displays: size=(\d+)$', dm))
    marks = list(re.finditer(r'(?m)^  Display (\d+):$', dm))
    groups = list(re.finditer(r'(?m)^  Display Groups: size=(\d+)$', dm))
    need(len(sizes) == 1 and int(sizes[0][1]) == len(marks)
         and sorted(int(m[1]) for m in marks) == [0, 1], 'exact physical display census required')
    need(len(groups) == 1 and sizes[0].end() < marks[0].start()
         and marks[-1].end() < groups[0].start(), 'complete unique logical section required')
    identities = {}
    def one(pattern, body):
        values = re.findall(pattern, body, re.M)
        need(len(values) == 1, 'complete unique physical identity field required')
        return values[0]
    for index, mark in enumerate(marks):
        end = marks[index + 1].start() if index + 1 < len(marks) else groups[0].start()
        body = dm[mark.end():end]
        base = one(r'^    mBaseDisplayInfo=(DisplayInfo\{[^\n]+\})$', body)
        display = int(mark[1])
        actual = int(one(r'\bdisplayId (\d+),', base))
        kind = one(r'\btype ([A-Z_]+)\b', base)
        unique = one(r'\buniqueId "([^"]+)"', base)
        need(actual == display and kind == 'INTERNAL', 'physical identity/type differs')
        identities[str(display)] = dict(display_id=display, unique_id=unique, type=kind)
    need(len({v['unique_id'] for v in identities.values()}) == 2, 'physical IDs are not distinct')
    return identities


def _physical_sample(sample):
    need(type(sample) is dict and all(type(sample.get(k)) is dict for k in PHYSICAL_KEYS),
         'four complete physical observation mappings required')
    for k in ('physical_task_projection', 'physical_display_projection', 'physical_focus_projection'):
        need(set(sample[k]) == {'0', '1'}, 'complete physical observation device domain required')
    other = sample['other_app_task_projection']
    need({'0', '1'} <= set(other), 'other-App task table must include both physical displays')
    for key in ('physical_task_projection', 'other_app_task_projection'):
        for display, rows in sample[key].items():
            need(type(display) is str and re.fullmatch(r'0|[1-9][0-9]*', display)
                 and type(rows) is list and all(type(row) is str and bool(row) for row in rows),
                 'complete task lists with canonical display ids required')
    need(all(sample['physical_task_projection'][key] == other[key] for key in ('0', '1')),
         'physical and other-App task tables disagree')
    ids = sample.get('dm_display_ids')
    need(type(ids) is list and all(type(i) is int for i in ids) and ids == [0, 1],
         'exact integer physical display domain required')
    identity = sample.get('physical_device_identity_projection')
    need(type(identity) is dict and set(identity) == {'0', '1'}, 'complete stable device identity required')
    for key, row in identity.items():
        need(type(row) is dict and set(row) == {'display_id', 'unique_id', 'type'}
             and type(row['display_id']) is int and row['display_id'] == int(key)
             and type(row['unique_id']) is str and bool(row['unique_id'])
             and row['type'] == 'INTERNAL', 'exact stable physical identity required')
        display = sample['physical_display_projection'][key]
        need(type(display) is dict and set(display) == {'unique_id', 'real', 'state', 'committed_state'}
             and display['unique_id'] == row['unique_id']
             and type(display['real']) is str and re.fullmatch(r'[0-9]+ x [0-9]+', display['real'])
             and all(type(display[k]) is str and re.fullmatch(r'[A-Z_]+', display[k])
                     for k in ('state', 'committed_state')), 'complete consistent display observation required')
        focus = sample['physical_focus_projection'][key]
        need(type(focus) is dict and set(focus) == {'mCurrentFocus', 'mFocusedApp', 'mHoldScreenWindow',
                                                  'mObscuringWindow', 'mWallpaperTarget'}
             and all(type(value) is str for value in focus.values()), 'complete physical focus observation required')
    need(len({r['unique_id'] for r in identity.values()}) == 2, 'physical IDs are not distinct')
    post = sample.get('process_after')
    need(type(post) is dict, 'post-observation process declaration required')
    return (sample.get('passed') is True and sample.get('no_active_hepta_workers') is True
            and type(sample.get('active_hepta_workers')) is list and not sample['active_hepta_workers']
            and sample.get('hepta_tasks_and_windows_absent') is True
            and post.get('no_active_hepta_workers') is True
            and type(post.get('active_hepta_workers')) is list and not post['active_hepta_workers'])


def compare_saved_physical_observations(before, after):
    """Retain main-screen changes without elevating saved quiet flags to evidence."""
    quiet_before, quiet_after = _physical_sample(before), _physical_sample(after)
    deltas = {k: dict(before=before[k], after=after[k]) for k in PHYSICAL_KEYS if before[k] != after[k]}
    identity_same = before['physical_device_identity_projection'] == after['physical_device_identity_projection']
    quiet = quiet_before and quiet_after
    return dict(schema='hepta239.saved-physical-observation-comparison.v1',
                comparison_passed=identity_same and quiet, **authority_boundary(),
                physical_observation_deltas=deltas,
                physical_task_projection_unchanged=before['physical_task_projection'] == after['physical_task_projection'],
                physical_observations_unchanged=not deltas,
                physical_device_identity_unchanged=identity_same,
                saved_quiet_flags_consistent=quiet)
