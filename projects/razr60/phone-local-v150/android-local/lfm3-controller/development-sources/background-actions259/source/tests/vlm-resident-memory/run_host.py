#!/usr/bin/env python3
"""Run actual Adapter memory admission against a complete production JAR.

The Android ports and prior SDK acceptance setup are explicit authored HOST
fixtures. Real child PID/start and private pipe retirement are exercised. This
does not execute a phone, model SDK, or qualify accelerator peak memory.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import time
import traceback
import xml.etree.ElementTree as ET
import zipfile

sys.dont_write_bytecode = True


def need(value, reason):
    if not value:
        raise RuntimeError(reason)


def ref(path):
    path = Path(path).resolve()
    data = path.read_bytes()
    return {'path': str(path), 'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest()}


def refs(paths):
    return [ref(path) for path in sorted(set(paths))]


def main():
    need(not sys.flags.optimize, 'optimized Python forbidden')
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--out', type=Path, required=True)
    parser.add_argument('--production-jar', type=Path, required=True)
    parser.add_argument('--production-jar-sha256', required=True)
    args = parser.parse_args()
    here = Path(__file__).resolve().parent
    source = here.parents[1]
    out = args.out.resolve()
    out.mkdir(parents=True, exist_ok=False, mode=0o700)
    tmp = out / 'tmp'; tmp.mkdir(mode=0o700)
    classes = out / 'classes'; classes.mkdir(mode=0o700)
    app = args.production_jar.resolve()
    base = Path('/home/qq/hepta-razr-20261207-6a4173')
    toolchain = Path('/home/qq/hepta-razr-941a-20261205')
    jdk = toolchain / 'toolchains-audit-r1/jdk-17.0.21+9'
    json_jar = toolchain / 'toolchains-audit-r1/json-20240303.jar'
    android = toolchain / 'toolchain-android-r1/platform-api36/android-36/android.jar'
    window = toolchain / 'candidate149-integrated-r1/compile-only-window-infos.jar'
    task = base / 'task155-originals/e5a19f4eee864538890121bd4e2e339c-r1/exact-task-originals/files/control-tasks/e5a19f4eee864538890121bd4e2e339c'
    settings = base / 'ordinary151-driver/sessions/xiaomi-preview166-96bb-r1/entry-1796787490763656965-tap/final-automatic-preferences.xml'
    observed = base / 'integrated180-r1/memory-admission-diagnosis-r1/ctrip179-native-originals-r2/exact-originals/files/runs/26076f3ca92e4ac8a6a7093310c5c23e/vlm/e9be6f1b4a4041e8a1f14ce8aefad5ba/app-receipt.json'
    fixture = source / 'tests/calendar-initial-admission-actual/CalendarInitialAdmissionActualReplay.java'
    binding = source / 'tests/vlm-resident-binding'
    old_ports = source / 'tests/automatic-start-lifecycle/ports/android/system'
    ports = [*sorted((binding / 'ports').rglob('*.java')),
             *[old_ports / (name + '.java') for name in ('StructStat', 'OsConstants', 'ErrnoException')]]
    helper = source / 'tests/vlm-resident-contract/worker_host.py'
    test = here / 'ResidentMemoryHost.java'
    support = binding / 'ResidentBindingHost.java'
    need(ref(app)['sha256'] == args.production_jar_sha256, 'full candidate JAR differs')
    for path, sha in [
        (fixture, 'bb64a8802d328c376b4049c701f3390adb32e805027b9e90c3620103a54592db'),
        (task / 'result.json', '1b3073c977d57a95d18d478f8f8dfa32c36bd8c3205216b8a28904df3b8736d1'),
        (settings, 'f681b911e56dfadf61eb33a6e0ce6671325558d0b136c78d0b887622af947bed'),
        (helper, 'd1128146f47f5859de50d611efcb7a67440fba77ac0c0f1a4141ec92eff706f4'),
        (observed, '487f71455dedd66ff4c9e1236e2bdaa435c0a2e7e64c58776fed91059b1288df'),
    ]:
        need(ref(path)['sha256'] == sha, 'exact original fixture differs: ' + str(path))
    originals = sorted(path for path in task.iterdir() if path.is_file())
    need(len(originals) == 46, 'complete original calendar fixture')
    saved = ET.fromstring(settings.read_bytes()).find("string[@name='settings']").text
    need(json.loads(saved)['sha256'] == 'cd7e4c49914f20387b574410fa2a3dd56d6600dc5e88d90ed062fb122b11a347',
         'original settings contract')
    decoded = out / 'actual-settings.json'
    decoded.write_text(saved, encoding='utf-8')
    dependencies = [app, json_jar, android, window, jdk / 'bin/java', jdk / 'bin/javac',
                    settings, fixture, helper, support, test, Path(__file__), observed, *ports, *originals]
    inputs = refs(dependencies)
    prod = refs(sorted((source / 'src').rglob('*.java')))
    report = {'schema': 'hepta.vlm.resident-memory-qualification.v1', 'passed': False,
              'current_postguard': False, 'candidate_jar': ref(app), 'source': str(source),
              'inputs': inputs, 'production_source_pins': prod, 'stages': [],
              'phone_operations': 0, 'native_inference_executed': False,
              'full_Adapter_execute_executed': False, 'peak_memory_qualification': False,
              'android_generation_absence_positive': False, 'production_shadow_classes': []}
    env = {key: value for key, value in os.environ.items()
           if not key.startswith(('JAVA_', 'JDK_')) and key not in
           {'_JAVA_OPTIONS', 'CLASSPATH', 'LD_PRELOAD', 'LD_LIBRARY_PATH', 'PYTHONPATH', 'PYTHONHOME', 'PYTHONOPTIMIZE'}}
    env.update(PYTHONDONTWRITEBYTECODE='1', TMPDIR=str(tmp))

    def stage(name, argv, timeout):
        argv = list(map(str, argv))
        start = time.monotonic_ns()
        stdout = out / (name + '.stdout'); stderr = out / (name + '.stderr')
        code = None
        with stdout.open('xb') as so, stderr.open('xb') as se:
            try:
                child = subprocess.run(argv, cwd=source, env=env, stdout=so, stderr=se, timeout=timeout)
                code = child.returncode
            except subprocess.TimeoutExpired:
                pass
        value = {'name': name, 'argv': argv, 'cwd': str(source), 'exit_code': code,
                 'timed_out': code is None, 'timeout_seconds': timeout,
                 'elapsed_monotonic_ns': time.monotonic_ns() - start,
                 'stdout': ref(stdout), 'stderr': ref(stderr)}
        report['stages'].append(value)
        need(code == 0, name + ' failed; exact original logs retained')

    try:
        cp = os.pathsep.join(map(str, [classes, app, json_jar, android, window]))
        stage('compile-memory-fixture', [jdk / 'bin/javac', '-J-Djava.io.tmpdir=' + str(tmp),
              '--release', '17', '-proc:none', '-implicit:none', '-sourcepath', '', '-encoding', 'UTF-8',
              '-cp', cp, '-d', classes, *ports, fixture, support, test], 90)
        generated = {path.relative_to(classes).as_posix() for path in classes.rglob('*.class')}
        with zipfile.ZipFile(app) as archive:
            shadow = sorted(generated.intersection(archive.namelist()))
        report['production_shadow_classes'] = shadow
        need(not shadow, 'fixture must not shadow any production class')
        stage('actual-memory-admission', [jdk / 'bin/java', '--add-opens=java.base/java.io=ALL-UNNAMED',
              '--add-opens=java.base/sun.nio.ch=ALL-UNNAMED', '-Djava.io.tmpdir=' + str(tmp),
              '-Djava.awt.headless=true', '-Dhost.uid=' + str(os.getuid()), '-Dhost.gid=' + str(os.getgid()),
              '-Xmx768m', '-cp', cp, 'org.trillionnium.hepta.local.ResidentMemoryHost',
              '/usr/bin/python3', helper, out / 'work', task, decoded, out / 'CASES.json', observed], 180)
        cases = json.loads((out / 'CASES.json').read_bytes())
        need(cases['passed'] is True and cases['cases'] == 16
             and cases['actual_candidate_adapter_admission'] is True
             and cases['actual_host_child_and_retirement'] is True, '16 actual current adapter cases required')
        report.update(cases=cases, case_result=ref(out / 'CASES.json'), passed=True)
    except BaseException as error:
        report.update(error=repr(error), traceback=traceback.format_exc())
    try:
        need(inputs == refs(dependencies) and prod == refs(sorted((source / 'src').rglob('*.java'))),
             'original inputs/current source/complete JAR changed')
        report['current_postguard'] = True
    except BaseException as error:
        report.update(passed=False, postguard_error=repr(error))
    (out / 'RESULT.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps({'passed': report['passed'], 'current_postguard': report['current_postguard'],
                      'result': ref(out / 'RESULT.json'), 'cases': report.get('cases', {}).get('cases'),
                      'checks': report.get('cases', {}).get('checks'), 'error': report.get('error')}), flush=True)
    return 0 if report['passed'] and report['current_postguard'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
