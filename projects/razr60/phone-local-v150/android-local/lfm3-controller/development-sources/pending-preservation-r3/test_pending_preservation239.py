"""Synthetic policy tests. No device originals, legacy installers, live data, or phone access are required."""
import argparse
import copy
import hashlib
import importlib.util
import io
import json
from pathlib import Path
import re
import stat
import sys
import unittest
HERE = Path(__file__).resolve().parent
SOURCE = HERE / 'pending_preservation239.py'
spec = importlib.util.spec_from_file_location('pending_preservation239', SOURCE)
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)

def synthetic_policy():
    return dict(schema='hepta.pending-preservation-policy.v1', serial='SYNTHETIC-DEVICE-A', phone_boot='33333333-3333-4333-8333-333333333333', uid=20001, installed=dict(apk_sha256='a' * 64, version_code=42, version_name='synthetic-42'), task_id='1' * 32, generation='22222222-2222-4222-8222-222222222222', journal_sha256='b' * 64, failed_result=dict(bytes=321, sha256='c' * 64), legacy_task_id='4' * 32)
P = synthetic_policy()
TASK_ROOT = 'files/general-app-v1/' + P['task_id']
FAILED_RESULT = TASK_ROOT + '/RESULT.json'
OWNER = TASK_ROOT + '/task-owner.json'
LEGACY_ROOT = 'files/control-tasks/' + P['legacy_task_id'] + '/'
PROTECTED = frozenset((m.JOURNAL, m.CONTROL, m.RUNTIME, FAILED_RESULT, OWNER))

def fixture(policy=None):
    """Every fixture entry and identity is synthetic; optional policies remain caller declarations."""
    P = copy.deepcopy(synthetic_policy() if policy is None else policy)
    TASK_ROOT = 'files/general-app-v1/' + P['task_id']
    FAILED_RESULT = TASK_ROOT + '/RESULT.json'
    OWNER = TASK_ROOT + '/task-owner.json'
    LEGACY_ROOT = 'files/control-tasks/' + P['legacy_task_id'] + '/'
    PROTECTED = frozenset((m.JOURNAL, m.CONTROL, m.RUNTIME, FAILED_RESULT, OWNER))
    entries = {}

    def add(path, kind='file', digest='a' * 64, size=123):
        mode = {'file': stat.S_IFREG | 384, 'metadata_only': stat.S_IFREG | 384, 'directory': stat.S_IFDIR | 448, 'symlink': stat.S_IFLNK | 511}[kind]
        md = dict(device=1, inode=len(entries) + 1, mode=mode, bytes=size, mtime_seconds=1000, ctime_seconds=1000, links=1, uid=P['uid'], gid=P['uid'])
        row = dict(kind=kind, metadata=md, sha256=digest if kind == 'file' else None)
        if kind == 'symlink':
            row['link_target'] = 'synthetic-0.gguf'
        entries[path] = row
    directories = ['files', 'shared_prefs', 'databases', 'files/general-app-v1', TASK_ROOT, TASK_ROOT + '/source', 'files/model', 'files/runtime-settings', 'files/control-tasks', LEGACY_ROOT.rstrip('/'), 'files/session-recovery', 'files/session-acknowledgements', 'files/cleanup-capabilities']
    for path in directories:
        add(path, 'directory', size=4096)
    for path, digest, size in ((m.CONTROL, 'b' * 64, 123), (m.RUNTIME, 'c' * 64, 456), (m.JOURNAL, P['journal_sha256'], 512), (FAILED_RESULT, P['failed_result']['sha256'], P['failed_result']['bytes']), (TASK_ROOT + '/source/old.java', 'd' * 64, 100), (LEGACY_ROOT + 'result.json', 'e' * 64, 100), ('files/session-recovery/old-proof.json', 'f' * 64, 100), ('shared_prefs/settings.xml', '1' * 64, 100), ('databases/synthetic.db', '2' * 64, 1024)):
        add(path, digest=digest, size=size)
    for n in range(6):
        add('files/model/synthetic-' + str(n) + '.gguf', digest=str(n) * 64, size=1000 + n)
    add('files/model/model-link', 'symlink', size=16)
    add('files/cleanup-capabilities/synthetic.key', 'metadata_only', size=32)
    value = dict(schema='hepta239.pending-inventory.v1', entries=entries, complete=True, content_hashed=True, excluded_android_managed_paths=['cache', 'code_cache', 'lib'], secret_body_exported=False, known_capability_paths_metadata_only=True, collection_method='complete_names_batched_stat_hash_stat.v1', inventory_entry_cap=m.MAX_ENTRIES, fixture_only=True)
    pins = {}
    for n, path in enumerate(sorted(PROTECTED)):
        if path == OWNER:
            pins[path] = dict(status='ABSENT')
        else:
            row = entries[path]
            pins[path] = dict(status='PRESENT', file=dict(path='/synthetic/never-read-' + str(n) + '.bin', bytes=row['metadata']['bytes'], sha256=row['sha256']), phone_stat7={k: row['metadata'][k] for k in m.STAT7_KEYS})
    context = dict(schema='hepta239.pending-preservation-context.v1', serial=P['serial'], phone_boot=P['phone_boot'], uid=P['uid'], task_id=P['task_id'], generation=P['generation'], installed_before=dict(serial=P['serial'], phone_boot=P['phone_boot'], uid=P['uid'], apk_path='/data/app/fixture-only/fixture-controller/base.apk', apk_sha256=P['installed']['apk_sha256'], version_code=P['installed']['version_code'], version_name=P['installed']['version_name']), protected_files=pins, task_inventory={'RESULT.json': 'file', 'source': 'directory'})
    return (value, context)

def physical_fixture():
    return dict(passed=True, no_active_hepta_workers=True, active_hepta_workers=[], hepta_tasks_and_windows_absent=True, dm_display_ids=[0, 1], process_after=dict(no_active_hepta_workers=True, active_hepta_workers=[]), physical_device_identity_projection={str(n): dict(display_id=n, unique_id='synthetic-local:' + str(n), type='INTERNAL') for n in (0, 1)}, physical_task_projection={'0': ['synthetic launcher task'], '1': []}, other_app_task_projection={'0': ['synthetic launcher task'], '1': []}, physical_display_projection={str(n): dict(unique_id='synthetic-local:' + str(n), real='1000 x 2000', state='ON' if n == 0 else 'OFF', committed_state='ON' if n == 0 else 'OFF') for n in (0, 1)}, physical_focus_projection={str(n): dict(mCurrentFocus='synthetic launcher' if n == 0 else 'null', mFocusedApp='synthetic app' if n == 0 else 'null', mHoldScreenWindow='null', mObscuringWindow='null', mWallpaperTarget='synthetic wallpaper') for n in (0, 1)})

def dm_fixture():
    return 'DISPLAY MANAGER\n  Logical Displays: size=2\n  Display 0:\n    mBaseDisplayInfo=DisplayInfo{displayId 0, uniqueId "local:synthetic0", type INTERNAL}\n  Display 1:\n    mBaseDisplayInfo=DisplayInfo{displayId 1, uniqueId "local:synthetic1", type INTERNAL}\n  Display Groups: size=1\n'

class PreservationTests(unittest.TestCase):

    def test_unchanged_inventory_and_unconditional_no_authority(self):
        before, context = fixture()
        result = m.compare_saved_pending(before, copy.deepcopy(before), context, P)
        self.assertTrue(result['comparison_passed'])
        self.assertEqual(result['models_count'], 6)
        self.assertTrue(result['data_only'])
        for key in ('original_receipts_verified', 'current_phone_verified', 'current_absence_verified', 'freshness_verified', 'install_admitted', 'recovery_admitted', 'business_admitted', 'grants_action_authority'):
            self.assertIs(result[key], False)
        self.assertEqual(result['module_phone_operations'], 0)

    def test_expected_preservation_categories(self):
        before, context = fixture()
        for mutation in ('none', 'model', 'settings', 'history', 'metadata', 'add', 'remove', 'link'):
            with self.subTest(mutation=mutation):
                after = copy.deepcopy(before)
                entries = after['entries']
                if mutation == 'model':
                    entries['files/model/synthetic-0.gguf']['sha256'] = 'f' * 64
                if mutation == 'settings':
                    entries['shared_prefs/settings.xml']['sha256'] = 'f' * 64
                if mutation == 'history':
                    entries[LEGACY_ROOT + 'result.json']['sha256'] = 'f' * 64
                if mutation == 'metadata':
                    entries['databases/synthetic.db']['metadata']['ctime_seconds'] += 1
                if mutation == 'add':
                    entries['files/new.json'] = copy.deepcopy(entries['shared_prefs/settings.xml'])
                if mutation == 'remove':
                    entries.pop('files/model/synthetic-5.gguf')
                if mutation == 'link':
                    entries['files/model/model-link']['link_target'] = 'synthetic-1.gguf'
                actual = m.compare_saved_pending(before, after, context, P)
                self.assertEqual(actual['comparison_passed'], mutation == 'none')
                self.assertEqual(actual['models_unchanged'], mutation not in ('model', 'remove'))
                self.assertEqual(actual['settings_unchanged'], mutation != 'settings')
                self.assertEqual(actual['historical_native_recovery_unchanged'], mutation != 'history')
                self.assertEqual(actual['membership_unchanged'], mutation not in ('add', 'remove'))
                self.assertEqual(actual['metadata_unchanged'], mutation != 'metadata')
                self.assertEqual(actual['content_unchanged'], mutation not in ('model', 'settings', 'history', 'link'))

    def test_pending_journal_retirement_replacement_and_metadata_refused(self):
        before, context = fixture()
        for mutation in ('removed', 'hash', 'bytes', 'inode', 'links', 'uid'):
            with self.subTest(mutation=mutation):
                after = copy.deepcopy(before)
                if mutation == 'removed':
                    after['entries'].pop(m.JOURNAL)
                elif mutation == 'hash':
                    after['entries'][m.JOURNAL]['sha256'] = 'f' * 64
                else:
                    after['entries'][m.JOURNAL]['metadata'][mutation] += 1
                with self.assertRaises(m.ValidationError):
                    m.compare_saved_pending(before, after, context, P)

    def test_failed_business_result_cannot_be_rewritten(self):
        before, context = fixture()
        after = copy.deepcopy(before)
        after['entries'][FAILED_RESULT]['sha256'] = '0' * 64
        with self.assertRaises(m.ValidationError):
            m.compare_saved_pending(before, after, context, P)

    def test_control_runtime_and_task_namespace_are_protected(self):
        before, context = fixture()
        for path in (m.CONTROL, m.RUNTIME, TASK_ROOT + '/unexpected.json', OWNER):
            with self.subTest(path=path):
                after = copy.deepcopy(before)
                if path in after['entries']:
                    after['entries'][path]['sha256'] = 'f' * 64
                else:
                    after['entries'][path] = copy.deepcopy(after['entries'][FAILED_RESULT])
                with self.assertRaises(m.ValidationError):
                    m.compare_saved_pending(before, after, context, P)

    def test_current_owner_present_can_be_preserved_but_never_added_or_removed(self):
        before, context = fixture()
        row = copy.deepcopy(before['entries'][m.CONTROL])
        row['metadata']['inode'] = 1000
        before['entries'][OWNER] = row
        context['protected_files'][OWNER] = dict(status='PRESENT', file=dict(path='/synthetic/owner.bin', bytes=row['metadata']['bytes'], sha256=row['sha256']), phone_stat7={k: row['metadata'][k] for k in m.STAT7_KEYS})
        context['task_inventory']['task-owner.json'] = 'file'
        self.assertTrue(m.compare_saved_pending(before, copy.deepcopy(before), context, P)['comparison_passed'])
        after = copy.deepcopy(before)
        after['entries'].pop(OWNER)
        with self.assertRaises(m.ValidationError):
            m.compare_saved_pending(before, after, context, P)

    def test_other_pending_or_recovery_transaction_refused(self):
        before, context = fixture()
        paths = list(m.OTHER_PENDING) + ['files/control-session.recovery-pending-' + 'a' * 32 + '.record']
        for path in paths:
            with self.subTest(path=path):
                after = copy.deepcopy(before)
                after['entries'][path] = copy.deepcopy(after['entries'][m.CONTROL])
                with self.assertRaises(m.ValidationError):
                    m.compare_saved_pending(before, after, context, P)

    def test_incomplete_or_unhashed_inventory_refused(self):
        before, unused = fixture()
        changes = [('complete', False), ('content_hashed', False), ('secret_body_exported', True), ('known_capability_paths_metadata_only', False), ('inventory_entry_cap', True), ('schema', 'unknown'), ('collection_method', 'partial'), ('excluded_android_managed_paths', ['cache'])]
        for key, value in changes:
            with self.subTest(key=key):
                candidate = copy.deepcopy(before)
                candidate[key] = value
                with self.assertRaises(m.ValidationError):
                    m.validate_inventory(candidate, P)

    def test_metadata_types_file_kinds_and_hashes_refused(self):
        before, unused = fixture()
        path = 'databases/synthetic.db'
        for mutation in ('bool_uid', 'zero_inode', 'directory_mode', 'hash_missing', 'extra_body', 'bad_kind'):
            with self.subTest(mutation=mutation):
                candidate = copy.deepcopy(before)
                row = candidate['entries'][path]
                if mutation == 'bool_uid':
                    row['metadata']['uid'] = True
                if mutation == 'zero_inode':
                    row['metadata']['inode'] = 0
                if mutation == 'directory_mode':
                    row['metadata']['mode'] = stat.S_IFDIR | 448
                if mutation == 'hash_missing':
                    row['sha256'] = None
                if mutation == 'extra_body':
                    row['body'] = 'must not be exported'
                if mutation == 'bad_kind':
                    row['kind'] = 'metadata_only'
                with self.assertRaises(m.ValidationError):
                    m.validate_inventory(candidate, P)

    def test_secret_hash_or_body_is_rejected(self):
        before, unused = fixture()
        path = 'files/cleanup-capabilities/synthetic.key'
        for mutation in ('hash', 'ordinary', 'body'):
            with self.subTest(mutation=mutation):
                candidate = copy.deepcopy(before)
                row = candidate['entries'][path]
                if mutation == 'hash':
                    row['sha256'] = 'f' * 64
                if mutation == 'ordinary':
                    row.update(kind='file', sha256='f' * 64)
                if mutation == 'body':
                    row['body'] = 'must not be exported'
                with self.assertRaises(m.ValidationError):
                    m.validate_inventory(candidate, P)

    def test_missing_ancestor_symlink_ancestor_and_managed_path_refused(self):
        before, unused = fixture()
        for mutation in ('missing_parent', 'symlink_parent', 'traversal', 'cache'):
            with self.subTest(mutation=mutation):
                candidate = copy.deepcopy(before)
                if mutation == 'missing_parent':
                    candidate['entries'].pop('files/model')
                if mutation == 'symlink_parent':
                    candidate['entries']['files/model'] = copy.deepcopy(candidate['entries']['files/model/model-link'])
                if mutation == 'traversal':
                    candidate['entries']['files/../escaped'] = copy.deepcopy(candidate['entries'][m.CONTROL])
                if mutation == 'cache':
                    candidate['entries']['cache'] = copy.deepcopy(candidate['entries']['files'])
                with self.assertRaises(m.ValidationError):
                    m.validate_inventory(candidate, P)

    def test_current_identity_pins_cannot_be_rebound_to_older_task(self):
        before, context = fixture()
        for mutation in ('task', 'generation', 'boot', 'uid', 'installed', 'journal', 'result', 'absent_control'):
            with self.subTest(mutation=mutation):
                candidate = copy.deepcopy(context)
                if mutation == 'task':
                    candidate['task_id'] = '9' * 32
                if mutation == 'generation':
                    candidate['generation'] = '99999999-9999-4999-8999-999999999999'
                if mutation == 'boot':
                    candidate['phone_boot'] = 'different'
                if mutation == 'uid':
                    candidate['uid'] = True
                if mutation == 'installed':
                    candidate['installed_before']['version_code'] = 41
                if mutation == 'journal':
                    candidate['protected_files'][m.JOURNAL]['file']['sha256'] = 'f' * 64
                if mutation == 'result':
                    candidate['protected_files'][FAILED_RESULT]['file']['bytes'] += 1
                if mutation == 'absent_control':
                    candidate['protected_files'][m.CONTROL] = dict(status='ABSENT')
                with self.assertRaises(m.ValidationError):
                    m.validate_pending_inventory(before, candidate, P)

    def test_strict_json_rejects_ambiguous_or_unbounded_input(self):
        for raw in (b'{"x":1,"x":2}', b'{"x":NaN}', b'{"x":Infinity}', b'{"x":1e1000}', b'{"nested":[-1e1000]}', b'[]', b''):
            with self.subTest(raw=raw):
                with self.assertRaises(m.ValidationError):
                    m.strict_object(raw)
        with self.assertRaises(m.ValidationError):
            m.strict_object(b'{"x":1}', maximum=3)
        self.assertEqual(m.strict_object(b'{"x":1}'), {'x': 1})
        self.assertEqual(m.strict_object(b'{"x":1.5}'), {'x': 1.5})

    def test_physical_user_navigation_is_recorded_without_identity_failure(self):
        before, after = (physical_fixture(), physical_fixture())
        after['physical_task_projection']['0'] = ['synthetic user shopping task']
        after['other_app_task_projection']['0'] = ['synthetic user shopping task']
        after['physical_focus_projection']['0']['mCurrentFocus'] = 'synthetic shopping window'
        after['physical_display_projection']['0']['state'] = 'DOZE'
        actual = m.compare_saved_physical_observations(before, after)
        self.assertTrue(actual['comparison_passed'])
        self.assertFalse(actual['physical_observations_unchanged'])
        self.assertEqual(set(actual['physical_observation_deltas']), set(m.PHYSICAL_KEYS))
        self.assertTrue(actual['physical_device_identity_unchanged'])
        self.assertTrue(actual['saved_quiet_flags_consistent'])
        self.assertFalse(actual['current_phone_verified'])
        self.assertFalse(actual['grants_action_authority'])

    def test_physical_identity_change_and_hepta_activity_still_fail(self):
        before = physical_fixture()
        for mutation in ('identity', 'worker', 'late_worker', 'window', 'unchecked'):
            with self.subTest(mutation=mutation):
                after = physical_fixture()
                if mutation == 'identity':
                    after['physical_device_identity_projection']['0']['unique_id'] = 'replacement'
                    after['physical_display_projection']['0']['unique_id'] = 'replacement'
                if mutation == 'worker':
                    after['active_hepta_workers'] = [999]
                if mutation == 'late_worker':
                    after['process_after']['no_active_hepta_workers'] = False
                if mutation == 'window':
                    after['hepta_tasks_and_windows_absent'] = False
                if mutation == 'unchecked':
                    after['passed'] = False
                self.assertFalse(m.compare_saved_physical_observations(before, after)['comparison_passed'])

    def test_missing_duplicate_boolean_or_nonphysical_display_data_refused(self):
        for mutation in ('missing', 'duplicate', 'bool_id', 'bool_domain', 'virtual', 'partial_projection', 'empty_other', 'null_tasks', 'incomplete_display', 'incomplete_focus', 'disagree_tasks', 'disagree_unique_id'):
            with self.subTest(mutation=mutation):
                before, after = (physical_fixture(), physical_fixture())
                if mutation == 'missing':
                    after.pop('physical_device_identity_projection')
                if mutation == 'duplicate':
                    after['physical_device_identity_projection']['1']['unique_id'] = 'synthetic-local:0'
                if mutation == 'bool_id':
                    after['physical_device_identity_projection']['0']['display_id'] = False
                if mutation == 'bool_domain':
                    after['dm_display_ids'] = [False, True]
                if mutation == 'virtual':
                    after['dm_display_ids'] = [0, 1, 527]
                if mutation == 'partial_projection':
                    after['physical_focus_projection'].pop('1')
                if mutation == 'empty_other':
                    after['other_app_task_projection'] = {}
                if mutation == 'null_tasks':
                    after['physical_task_projection'] = {'0': None, '1': None}
                if mutation == 'incomplete_display':
                    after['physical_display_projection']['0'] = {'state': 'ON'}
                if mutation == 'incomplete_focus':
                    after['physical_focus_projection']['0'] = {'mCurrentFocus': 'null'}
                if mutation == 'disagree_tasks':
                    after['other_app_task_projection']['0'] = ['other task']
                if mutation == 'disagree_unique_id':
                    after['physical_display_projection']['0']['unique_id'] = 'different'
                with self.assertRaises(m.ValidationError):
                    m.compare_saved_physical_observations(before, after)

    def test_physical_dm_parser_expected_valid_and_rejected_frames(self):
        dm = dm_fixture()
        self.assertEqual(m.physical_device_identity(dm), {str(n): dict(display_id=n, unique_id='local:synthetic' + str(n), type='INTERNAL') for n in (0, 1)})
        invalid = [dm.rstrip('\n'), dm.replace('size=2', 'size=3'), dm.replace('  Display Groups: size=1\n', ''), dm.replace('local:synthetic1', 'local:synthetic0'), dm.replace('type INTERNAL', 'type VIRTUAL', 1), dm.replace('displayId 0,', 'displayId 1,', 1), dm + 'Permission Denial:\n']
        for raw in invalid:
            with self.subTest(raw=raw):
                with self.assertRaises(m.ValidationError):
                    m.physical_device_identity(raw)

    def test_policy_is_explicit_at_all_pending_entry_points(self):
        before, context = fixture()
        for function, args in ((m.validate_inventory, (before,)), (m.validate_context, (context,)), (m.validate_pending_inventory, (before, context)), (m.compare_saved_pending, (before, before, context))):
            with self.subTest(function=function.__name__):
                with self.assertRaises(TypeError):
                    function(*args)

    def test_policy_format_errors_rejected_before_comparison(self):
        before, context = fixture()
        changes = [('serial', 'bad serial'), ('phone_boot', 'wrong'), ('uid', True), ('task_id', '../unsafe'), ('generation', None), ('journal_sha256', 'short'), ('legacy_task_id', 1), ('schema', 'wrong')]
        for key, value in changes:
            with self.subTest(key=key):
                policy = copy.deepcopy(P)
                policy[key] = value
                with self.assertRaises(m.ValidationError):
                    m.compare_saved_pending(before, before, context, policy)
        for key, field, value in [('installed', 'version_code', True), ('installed', 'apk_sha256', 'bad'), ('installed', 'version_name', 'bad name'), ('failed_result', 'bytes', 0), ('failed_result', 'sha256', None)]:
            with self.subTest(key=key, field=field):
                policy = copy.deepcopy(P)
                policy[key][field] = value
                with self.assertRaises(m.ValidationError):
                    m.validate_policy(policy)
        policy = copy.deepcopy(P)
        policy['unexpected'] = True
        with self.assertRaises(m.ValidationError):
            m.validate_policy(policy)

    def test_second_synthetic_policy_and_cross_policy_rejection(self):
        policy = dict(schema=P['schema'], serial='SYNTHETIC-DEVICE-B', phone_boot='55555555-5555-4555-8555-555555555555', uid=20002, installed=dict(apk_sha256='d' * 64, version_code=43, version_name='synthetic-43'), task_id='6' * 32, generation='77777777-7777-4777-8777-777777777777', journal_sha256='e' * 64, failed_result=dict(bytes=654, sha256='f' * 64), legacy_task_id='8' * 32)
        before, context = fixture(policy)
        result = m.compare_saved_pending(before, copy.deepcopy(before), context, policy)
        self.assertTrue(result['comparison_passed'])
        self.assertEqual(result['task_id'], policy['task_id'])
        self.assertFalse(result['grants_action_authority'])
        with self.assertRaises(m.ValidationError):
            m.compare_saved_pending(before, before, context, P)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    suite = unittest.defaultTestLoader.loadTestsFromTestCase(PreservationTests)
    names = [test.id() for test in suite]
    log = io.StringIO()
    result = unittest.TextTestRunner(stream=log, verbosity=2).run(suite)

    def public_ref(path):
        raw = path.read_bytes()
        return dict(path=path.name, bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())
    report = dict(schema='hepta239.pending-preservation-public-host-tests.v1', passed=result.wasSuccessful(), tests_run=result.testsRun, failures=len(result.failures), errors=len(result.errors), test_ids=names, log=log.getvalue().replace(str(HERE), '.'), fixture_kind='entirely_synthetic_policies_and_metadata', real_phone_samples=0, device_originals_or_private_policy_required=False, legacy_installer_dependencies=False, actual_installer_tested=False, candidate=public_ref(SOURCE), test_source=public_ref(Path(__file__).resolve()), **m.authority_boundary())
    with args.output.open('x', encoding='utf-8') as out:
        json.dump(report, out, ensure_ascii=False, indent=2)
        out.write('\n')
    print(json.dumps(dict(passed=report['passed'], tests_run=report['tests_run'], failures=report['failures'], errors=report['errors'], output=args.output.name, candidate=report['candidate'])))
    return 0 if report['passed'] else 1
if __name__ == '__main__':
    sys.exit(main())
