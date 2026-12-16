#!/usr/bin/env python3
"""Read-only reconciliation of a terminated, never-launched ordinary helper.

No stop, policy request, launch, task removal, input or lease renewal exists in
this entry. The pinned original driver retains its installed-product, activation,
device-boot, session-path and operation-lock checks. Terminal is not absence.
"""
from pathlib import Path
import argparse
import hashlib
import importlib.util
import json
import re
import sys
import time

DRIVER = Path('/home/qq/hepta-2817368e-ordinary254-r1/source/ordinary_task_driver.py')
DRIVER_BYTES = 93744
DRIVER_SHA256 = 'ca06886da785cbf915bef0cd826a3c78d53015a4787c3100f6cd46b3d9bdfd66'
SCHEMA = 'hepta.ordinary-prelaunch-terminal-reconciliation.v1'


def reconcile(d, phone, state, out, session):
    # ui_launch_attempted is persisted before the original am command. Missing
    # is its actual prelaunch encoding, not permission to repair an attempted UI.
    d.need(state.get('schema') == d.SCHEMA
           and state.get('status') == 'CREATING_FRESH_ORDINARY_UI'
           and state.get('helper_launch_attempted') is True
           and state.get('ui_launch_attempted') in (None, False)
           and state.get('start_attempted') is False
           and state.get('business_start_observed') is False
           and state.get('business_task_id') is None
           and state.get('task') is None
           and state.get('latest_inspection') is None
           and type(state.get('hepta_ui_inputs')) is int and state['hepta_ui_inputs'] == 0
           and state.get('used_inspections') == []
           and state.get('released') is False
           and state.get('release_requested') is not True
           and state.get('physical_change_latched') is False,
           'read-only terminal reconciliation requires the original never-launched prelaunch phase')
    process = state.get('helper_process_identity')
    d.need(type(process) is dict
           and set(process) == {'pid', 'starttime_ticks', 'uid', 'argv_sha256'}
           and process['pid'] == state.get('pid')
           and type(process['pid']) is int and process['pid'] > 1
           and process['uid'] == 0
           and type(process['starttime_ticks']) is int and process['starttime_ticks'] > 0
           and re.fullmatch('[0-9a-f]{64}', str(process['argv_sha256'])),
           'original prelaunch PID/start/UID/argv binding is missing')
    d.activation_api().bound(state, d.helper_api)
    d.require_idle(d.app_observation(phone, out, 'prelaunch-terminal-release-guard'))

    raw = d.p.read(phone, state['remote'] + '/terminal.json', 'prelaunch-original-terminal')
    d.need(raw is not None, 'no original terminal; this read-only route cannot stop a live helper')
    value = json.loads(raw)
    d.need(value.get('generation') == state['generation']
           and value.get('display_id') == state['display_id']
           and value.get('status') == 'release_requested'
           and value.get('release_verified') is False
           and value.get('requires_independent_owned_display_and_task_absence') is True,
           'original prelaunch terminal identity/protocol differs')
    d.put(out / 'prelaunch-terminal.json', raw)

    samples = []
    for wave in (1, 2):
        label = 'prelaunch-absence-' + str(wave)
        after = d.physical(phone, out, label)
        d.need(state['display_id'] not in after['power']['displays'],
               'original prelaunch display remains in complete DM census')
        wm = d.p.parse_windows(d.regular(out / (label + '-windows.txt')))
        d.need(state['display_id'] not in wm,
               'original prelaunch display remains in complete WM census')
        tasks = after['tasks']
        d.need(tasks.get('schema') == 'hepta.fresh-recovery-task-census.v1'
               and tasks.get('kernel_boot_id') == state['phone_boot']
               and tasks.get('historic_identity_reconstructed') is False,
               'complete current prelaunch task census required')
        for section in ('live_tasks', 'internal', 'visible', 'hidden'):
            rows = tasks.get(section)
            d.need(type(rows) is dict and all(type(row) is dict for row in rows.values()),
                   'complete prelaunch task section required: ' + section)
            d.need(not any(row.get('display_id') == state['display_id']
                           or row.get('last_display_id') == state['display_id']
                           for row in rows.values()),
                   'task or recent reference still belongs to original prelaunch display: ' + section)
        d.need(not d.controller_rows(tasks), 'unexpected controller task/history; empty reconciliation refused')
        # physical() already checks both original hardware identities and owned
        # exclusion. Foreign user tasks/focus are not required to stay frozen.
        _, processes = phone.command(['ps', '-A', '-o', 'PID,ARGS'],
                                      'prelaunch-original-helper-absence-' + str(wave))
        d.put(out / (label + '-processes.txt'), processes)
        d.owned.require_helper_absent(processes, state)
        samples.append({'display_absent_dm': True, 'display_absent_wm': True,
                        'owned_task_and_recent_references_absent': True,
                        'original_pid_and_remote_absent': True,
                        'physical_hardware_identity_and_owned_exclusion_verified': True,
                        'foreign_tasks_and_focus_frozen': False})
        if wave == 1:
            time.sleep(.2)
    result = {'schema': SCHEMA, 'owned_release_verified': True, 'never_launched': True,
              'original_generation': state['generation'], 'original_display_id': state['display_id'],
              'terminal_is_absence_proof': False, 'independent_absence_samples': samples,
              'stop_requests_dispatched': 0, 'policy_requests_dispatched': 0,
              'phone_inputs': 0, 'app_cleanup_claimed': False,
              'other_tasks_modified': False, 'original_lifetime_extended': False}
    d.put(out / 'PRELAUNCH-TERMINAL-RECONCILIATION.json', d.encoded(result))
    state['released'] = True
    state['status'] = 'OWN_PRELAUNCH_HELPER_DISPLAY_ABSENCE_VERIFIED'
    state['prelaunch_terminal_reconciliation'] = d.reference(out / 'PRELAUNCH-TERMINAL-RECONCILIATION.json')
    return result


def load_driver():
    raw = DRIVER.read_bytes()
    if len(raw) != DRIVER_BYTES or hashlib.sha256(raw).hexdigest() != DRIVER_SHA256:
        raise RuntimeError('original ordinary driver bytes changed')
    spec = importlib.util.spec_from_file_location('hepta_ordinary254_terminal_reconcile', DRIVER)
    d = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(d)
    if d.regular(DRIVER) != raw:
        raise RuntimeError('original canonical driver changed during import')
    return d


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--session', type=Path, required=True)
    args = parser.parse_args()
    d = load_driver()
    d.release = lambda phone, state, out, session: reconcile(d, phone, state, out, session)
    sys.argv = [str(DRIVER), 'release', '--session', str(args.session)]
    return d.main()


if __name__ == '__main__':
    raise SystemExit(main())
