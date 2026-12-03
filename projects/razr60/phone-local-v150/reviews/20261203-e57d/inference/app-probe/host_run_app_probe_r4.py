#!/usr/bin/env python3
"""Update only our diagnostic APK; run one platform instrumentation, with no UI."""
import hashlib
import json
from pathlib import Path
import re
import shlex
import subprocess
import sys
import time

PROBE = 'org.trillionnium.hepta.inferenceprobe'
HEPTA = 'org.trillionnium.hepta.local'
PREVIOUS_PROBE_SHA = 'ead7cbd92cca22f34a2e7b015dcae354acfd49c6e374804394774b4ba6f320ed'
MODEL = 'LFM3-1.7B-QAD-Q4_0.gguf'
MODEL_SHA = '43a7d09a0e9cba91b63eb7052488b9564569bddfd65754d2e426465e572a7452'
MODEL_BYTES = 1049615680


def main():
    payload = json.load(sys.stdin)
    rid = payload['request_id']
    assert re.fullmatch(r'[0-9a-f]{32}', rid)
    assert payload['serial'] == 'ZY22LS7WZT'
    initialization = payload['initialization_mode']
    assert initialization in ('production', 'isolated_v79')
    previous_probe_sha = payload['expected_probe_apk_sha256']
    assert previous_probe_sha in (PREVIOUS_PROBE_SHA, payload['apk_sha256'])
    assert payload['expected_hepta_apk_sha256'] == '182b1b286e0e86c0db043d76531816ceddade171583cc253324a6d79b8a9227a'
    root = Path('/home/qq/hepta-razr-inference-review-e57dd0181fd1-20261203') / ('app-' + rid)
    root.mkdir(mode=0o700, exist_ok=False)
    base = ['/usr/bin/adb', '-s', payload['serial']]
    started = time.monotonic()
    commands = []
    report = dict(schema='hepta.inference-only.app-probe-host.v4', request_id=rid,
                  probe_package=PROBE, entry_kind='platform_instrumentation_no_activity',
                  actions_dispatched=0, app_task_success_claimed=False, synthetic_ui=True,
                  model_copied_again=False, automatic_retry=False, initialization_mode=initialization)
    instrumentation_attempted = False

    def save(name, value):
        assert '/' not in name
        with (root / name).open('xb') as stream:
            stream.write(value)

    def adb(args, *, timeout=30, required=True):
        argv = base + args
        tick = time.monotonic()
        try:
            result = subprocess.run(argv, capture_output=True, timeout=timeout)
        except subprocess.TimeoutExpired as failure:
            commands.append(dict(argv=argv, timed_out=True, wall_seconds=time.monotonic()-tick))
            raise
        commands.append(dict(argv=argv, exit_code=result.returncode, wall_seconds=time.monotonic()-tick,
                             stdout_sha256=hashlib.sha256(result.stdout).hexdigest(),
                             stderr_sha256=hashlib.sha256(result.stderr).hexdigest()))
        if required and result.returncode:
            raise RuntimeError('ADB failed: ' + repr(args) + ': ' +
                               (result.stderr + result.stdout).decode('utf-8', 'replace')[:2400])
        return result

    def shell(args, **kwargs):
        return adb(['shell', '-T', shlex.join(args)], **kwargs)

    def runas(args, **kwargs):
        return shell(['run-as', PROBE, *args], **kwargs)

    def package_path(package):
        values = shell(['pm', 'path', package]).stdout.decode().splitlines()
        assert len(values) == 1 and values[0].startswith('package:/data/app/')
        return values[0][8:]

    def original_state(phase):
        for name, args in [('activities', ['dumpsys', 'activity', 'activities']),
                           ('displays', ['dumpsys', 'window', 'displays']),
                           ('memory', ['cat', '/proc/meminfo'])]:
            save(phase + '-' + name + '.txt', shell(args).stdout)
        return dict(package_path=package_path(HEPTA),
                    state_hashes=shell(['run-as', HEPTA, 'sha256sum',
                        'files/model/runtime-config.json', 'files/control-session.json',
                        'files/background-session.active.json']).stdout.decode().splitlines())

    try:
        apk = Path(payload['apk_path'])
        assert apk.is_file() and apk.stat().st_size == payload['apk_bytes']
        assert hashlib.sha256(apk.read_bytes()).hexdigest() == payload['apk_sha256']
        report['probe_apk_sha256'] = payload['apk_sha256']
        report['before'] = original_state('before')
        assert shell(['sha256sum', report['before']['package_path']]).stdout.decode().split()[0] == payload['expected_hepta_apk_sha256']
        assert shell(['sha256sum', package_path(PROBE)]).stdout.decode().split()[0] == previous_probe_sha
        uid_before = runas(['id', '-u']).stdout.decode().strip()
        assert uid_before.isdigit()
        remote = 'files/probe-runs/' + rid
        runas(['test', '!', '-e', remote])
        if previous_probe_sha == payload['apk_sha256']:
            report['probe_updated'] = False
        else:
            result = adb(['install', '-r', '--user', '0', str(apk)], timeout=90)
            save('update-stdout.txt', result.stdout)
            save('update-stderr.txt', result.stderr)
            assert result.stdout.strip().endswith(b'Success'), 'Probe update success not observed'
            report['probe_updated'] = True
        assert shell(['sha256sum', package_path(PROBE)]).stdout.decode().split()[0] == payload['apk_sha256']
        package_info = shell(['dumpsys', 'package', PROBE]).stdout
        save('probe-package.txt', package_info)
        assert b'android.permission.INTERNET' not in package_info
        assert b'DEBUGGABLE' in package_info and b'versionCode=4 ' in package_info
        assert runas(['id', '-u']).stdout.decode().strip() == uid_before
        assert runas(['pwd']).stdout.decode().strip() == '/data/user/0/' + PROBE
        model_path = 'files/model/' + MODEL
        assert runas(['stat', '-c', '%s %a %h', model_path]).stdout.decode().strip() == str(MODEL_BYTES) + ' 600 1'
        assert runas(['sha256sum', model_path], timeout=30).stdout.decode().split()[0] == MODEL_SHA
        report['existing_model_bytes_verified'] = MODEL_BYTES
        report['existing_model_sha256_verified'] = MODEL_SHA
        registration = shell(['pm', 'list', 'instrumentation', PROBE]).stdout
        save('instrumentation-registration.txt', registration)
        assert (PROBE + '/.InferenceProbeInstrumentation').encode() in registration or (PROBE + '/' + PROBE + '.InferenceProbeInstrumentation').encode() in registration
        assert original_state('before-instrumentation') == report['before'], 'Hepta state changed before diagnostic'
        instrumentation_attempted = True
        print(json.dumps(dict(stage='starting_no_activity_instrumentation', request_id=rid)), flush=True)
        launch = shell(['am', 'instrument', '--user', '0', '-w', '-e', 'request_id', rid,
                        '-e', 'initialization_mode', initialization, PROBE + '/.InferenceProbeInstrumentation'], timeout=200, required=False)
        save('instrumentation-stdout.txt', launch.stdout)
        save('instrumentation-stderr.txt', launch.stderr)
        report['instrumentation_shell_exit_code'] = launch.returncode
        report['instrumentation_output'] = (launch.stdout + launch.stderr).decode('utf-8', 'replace')[:12000]
        for name in ['app-started.json', 'app-final.json', 'observer.json', 'native-result.json',
                     'raw-text.txt', 'stdout.log', 'stderr.log', 'prompt.txt', 'system.txt',
                     'grammar.gbnf', 'fixture.json']:
            result = runas(['cat', remote + '/' + name], required=False)
            if result.returncode == 0:
                save(name, result.stdout)
            else:
                report.setdefault('missing_outputs', {})[name] = result.returncode
        for name, field in [('app-final.json', 'app_final'), ('observer.json', 'observer'),
                            ('native-result.json', 'native_result')]:
            if (root / name).exists():
                report[field] = json.loads((root / name).read_text())
        assert 'app_final' in report, 'No terminal app receipt; instrumentation did not complete'
        assert report['app_final']['request_id'] == rid
        assert report['app_final']['initialization_mode'] == initialization
        assert report['app_final']['production_engine_sha256_reference'] == '1a8ba7a8a693a1c57ac13acf67f55912c6064a73524de8647bbc2032e61bbf17'
        if (root / 'raw-text.txt').exists():
            report['generated_text'] = (root / 'raw-text.txt').read_text()
        report['after'] = original_state('after')
        report['original_hepta_state_unchanged'] = report['after'] == report['before']
        assert report['original_hepta_state_unchanged'], 'Hepta state changed during diagnostic'
        report['collection_completed'] = True
    except BaseException as failure:
        report['error'] = type(failure).__name__ + ': ' + str(failure)
        report['collection_completed'] = False
        if instrumentation_attempted and not report.get('app_final'):
            # This package was created solely for this diagnostic, with no user tasks.
            stopped = shell(['am', 'force-stop', '--user', '0', PROBE], required=False)
            save('stop-owned-diagnostic-stdout.txt', stopped.stdout)
            save('stop-owned-diagnostic-stderr.txt', stopped.stderr)
            report['stopped_only_our_diagnostic_package'] = stopped.returncode == 0
    finally:
        if 'before' in report and 'after' not in report:
            try:
                report['after'] = original_state('after-failure')
                report['original_hepta_state_unchanged'] = report['after'] == report['before']
            except Exception as followup:
                report['after_state_read_error'] = str(followup)
        report['wall_seconds_monotonic'] = time.monotonic() - started
        report['commands'] = commands
        save('HOST-RESULT.json', (json.dumps(report, ensure_ascii=False, indent=2) + '\n').encode())
        print(json.dumps({k:v for k,v in report.items() if k not in ('commands', 'before', 'after')},
                         ensure_ascii=False, indent=2), flush=True)
    return 0 if report.get('collection_completed') else 1


if __name__ == '__main__':
    raise SystemExit(main())
