#!/usr/bin/env python3
"""HOST integrity/date tests only; no synthetic whole-task/business pass."""
from pathlib import Path
import copy
import datetime as dt
import hashlib
import importlib.util
import json
import os
import tempfile
import unittest

P = Path(__file__).resolve().with_name('CtripHistoryReplay.py')
SPEC = importlib.util.spec_from_file_location('ctrip_history_under_test', P)
H = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(H)


def encoded(v):
    return (json.dumps(v, ensure_ascii=False, sort_keys=True, indent=2) + '\n').encode()


def strip(values, full):
    return [dict(date={'raw': value}, full_month_day_format=i == full,
                 android_selected_claimed=False, relative_role_name_used_as_selected=False)
            for i, value in enumerate(values)]


class DateEvidence(unittest.TestCase):
    def test_same_proved_query_year(self):
        self.assertEqual(H.selected_date(strip(['4', '12-05', '6'], 1), dt.date(2026, 12, 5)), dt.date(2026, 12, 5))

    def test_prior_year_does_not_become_owner_year(self):
        self.assertEqual(H.selected_date(strip(['4', '12-05', '6'], 1), dt.date(2025, 12, 5)), dt.date(2025, 12, 5))

    def test_year_boundary(self):
        self.assertEqual(H.selected_date(strip(['31', '01-01', '2'], 1), dt.date(2027, 1, 1)), dt.date(2027, 1, 1))

    def test_leap_date(self):
        self.assertEqual(H.selected_date(strip(['28', '02-29', '1'], 1), dt.date(2028, 2, 29)), dt.date(2028, 2, 29))

    def test_missing_anchor(self):
        with self.assertRaises(ValueError):
            H.selected_date(strip(['4', '5', '6'], -1), dt.date(2026, 12, 5))

    def test_ambiguous_anchor(self):
        value = strip(['12-04', '12-05', '6'], 1)
        value[0]['full_month_day_format'] = True
        with self.assertRaises(ValueError):
            H.selected_date(value, dt.date(2026, 12, 5))

    def test_nonconsecutive(self):
        with self.assertRaises(ValueError):
            H.selected_date(strip(['3', '12-05', '6'], 1), dt.date(2026, 12, 5))

    def test_relative_role_not_day(self):
        with self.assertRaises(ValueError):
            H.selected_date(strip(['前一天', '12-05', '6'], 1), dt.date(2026, 12, 5))

    def test_role_selected_claim_refused(self):
        value = strip(['4', '12-05', '6'], 1)
        value[1]['relative_role_name_used_as_selected'] = True
        with self.assertRaises(ValueError):
            H.selected_date(value, dt.date(2026, 12, 5))

    def test_anchor_too_far_from_actual_query(self):
        with self.assertRaises(ValueError):
            H.selected_date(strip(['4', '12-05', '6'], 1), dt.date(2026, 10, 1))

    def test_noncanonical_short_day(self):
        with self.assertRaises(ValueError):
            H.selected_date(strip(['04', '12-05', '6'], 1), dt.date(2026, 12, 5))

    def test_form_year_from_calendar(self):
        form = dict(departure_date={'raw': '12月5日周六'}, year_observed_in_form=False)
        self.assertEqual(H.form_date(form, 2025), dt.date(2025, 12, 5))
        self.assertEqual(H.form_date(form, 2026), dt.date(2026, 12, 5))

    def test_form_cannot_supply_its_own_year(self):
        with self.assertRaises(ValueError):
            H.form_date(dict(departure_date={'raw': '2026年12月5日'}, year_observed_in_form=False), 2026)


class OriginalIntegrity(unittest.TestCase):
    def test_duplicate_key(self):
        with self.assertRaises(ValueError):
            H.decode(b'{"completion_verified":false,"completion_verified":true}')

    def test_nonfinite_number(self):
        with self.assertRaises(ValueError):
            H.decode(b'{"clock":NaN}')

    def test_invalid_utf8(self):
        with self.assertRaises(UnicodeError):
            H.decode(b'{"raw":"\xff"}')

    def test_boolean_not_integer(self):
        with self.assertRaises(ValueError):
            H.same({'count': True}, {'count': 1}, 'typed equality')

    def test_float_not_integer(self):
        with self.assertRaises(ValueError):
            H.same({'count': 1.0}, {'count': 1}, 'typed equality')

    def test_native_fingerprint_known_encoding(self):
        self.assertEqual(H.fingerprint({'z': 1, 'a': '中'}), hashlib.sha256('{s1:as3:中s1:zi1;}'.encode()).hexdigest())
        self.assertNotEqual(H.fingerprint({'v': True}), H.fingerprint({'v': 1}))

    def test_hardlink_and_symlink(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory).resolve()
            p = root / 'original.json'
            p.write_bytes(b'{}')
            self.assertEqual(H.original(p), b'{}')
            os.link(p, root / 'alias.json')
            with self.assertRaises(ValueError):
                H.original(p)
            (root / 'alias.json').unlink()
            (root / 'symlink.json').symlink_to(p)
            with self.assertRaises(ValueError):
                H.original(root / 'symlink.json')


class ArchiveMembership(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.parent = Path(self.temp.name).resolve()
        self.root = self.parent / 'archive'
        (self.root / 'task').mkdir(parents=True)
        self.task = '1' * 32
        owner = 'HOST archive-membership fixture only'
        self.state = dict(business_task_id=self.task, apk_sha256=H.APK, source_manifest_sha256=H.SOURCE,
                          owner=owner, owner_sha256=H.sha(owner.encode()), target_package=H.PACKAGE, target_user=10,
                          generation='fixture-generation', display_id=42,
                          automatic_start_validated=True, business_start_observed=True)
        self.original = self.root / 'task' / 'owner.json'
        self.original.write_bytes(encoded({'fixture_scope': 'HOST membership only'}))
        row = H.ref(self.original)
        row.update(relative_path='task/owner.json', remote_path='files/control-tasks/' + self.task + '/owner.json')
        self.report = dict(schema='hepta.ordinary-original-three-app-collection.v2', passed=True,
                           business_qualified=False, local_native_receipts_verified=False,
                           apk_sha256=H.APK, source_manifest_sha256=H.SOURCE, task_id=self.task,
                           target_package=H.PACKAGE, target_user=10, main_screen_inputs=0, cover_screen_inputs=0,
                           business_app_inputs_from_runner=0, automatic_retry=False,
                           original_owner_sha256=self.state['owner_sha256'], outer_generation=self.state['generation'],
                           outer_display_id=self.state['display_id'], files=[row], total_bytes=row['bytes'],
                           memberships={'files/control-tasks/' + self.task: ['owner.json']})

    def tearDown(self):
        self.temp.cleanup()

    def load(self):
        state = self.parent / 'state.json'
        state.write_bytes(encoded(self.state))
        manifest = self.root / 'RESULT.json'
        manifest.write_bytes(encoded(self.report))
        return H.Archive(self.root, H.sha(manifest.read_bytes()), state, H.sha(state.read_bytes()))

    def test_original_membership(self):
        a = self.load()
        a.recheck()
        self.assertEqual(set(a.raw), {'task/owner.json'})

    def test_missing_original(self):
        self.original.unlink()
        with self.assertRaises(FileNotFoundError):
            self.load()

    def test_changed_original(self):
        self.original.write_bytes(b'{"changed":true}')
        with self.assertRaises(ValueError):
            self.load()

    def test_extra_original(self):
        (self.root / 'task' / 'extra.json').write_bytes(b'{}')
        with self.assertRaises(ValueError):
            self.load()

    def test_duplicate_original(self):
        self.report['files'].append(copy.deepcopy(self.report['files'][0]))
        with self.assertRaises(ValueError):
            self.load()

    def test_wrong_user(self):
        self.report['target_user'] = 0
        with self.assertRaises(ValueError):
            self.load()

    def test_physical_input_claim(self):
        self.report['main_screen_inputs'] = 1
        with self.assertRaises(ValueError):
            self.load()

    def test_different_source(self):
        self.report['source_manifest_sha256'] = '0' * 64
        with self.assertRaises(ValueError):
            self.load()

    def test_directory_membership_differs(self):
        self.report['memberships']['files/control-tasks/' + self.task] = []
        with self.assertRaises(ValueError):
            self.load()

    def test_owner_changed(self):
        self.state['owner'] += ' changed'
        with self.assertRaises(ValueError):
            self.load()


if __name__ == '__main__':
    unittest.main(verbosity=2)
