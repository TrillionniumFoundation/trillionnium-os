#!/usr/bin/env python3
"""Immutable actual Xiaomi SKU/full-prompt regression. Host only: no device, model or input."""
import argparse
import hashlib
import json
import os
import pathlib
import subprocess
import traceback
import zipfile


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def manifest(root):
    return {p.relative_to(root).as_posix(): sha(p)
            for p in sorted(root.rglob('*')) if p.is_file()}


def main():
    parser = argparse.ArgumentParser()
    for key in ('source', 'out', 'fixture', 'settings', 'baseline', 'native-prompt'):
        parser.add_argument('--' + key, type=pathlib.Path, required=True)
    parser.add_argument('--compiled-app', type=pathlib.Path)
    args = parser.parse_args()
    source, out = args.source.resolve(), args.out.resolve()
    fixture, settings = args.fixture.resolve(), args.settings.resolve()
    native_prompt = args.native_prompt.resolve()
    native_prompt_sha = sha(native_prompt)
    out.mkdir(exist_ok=False)
    prior = pathlib.Path('/home/qq/hepta-razr-941a-20261205')
    jdk = prior / 'toolchains-audit-r1/jdk-17.0.21+9'
    donor = prior / 'candidate149-integrated-r1'
    android = prior / 'toolchain-android-r1/platform-api36/android-36/android.jar'
    json_jar = prior / 'toolchains-audit-r1/json-20240303.jar'
    pins = json.loads((source / 'native/calendar-ocr-runtime-pins.json').read_text())
    deps = [android, donor / 'compile-only-window-infos.jar',
            *[donor / 'ocr-java' / pathlib.Path(x['path']).name for x in pins['java_jars']]]
    sources = sorted((source / 'src').rglob('*.java'))
    source_hashes = {p.relative_to(source).as_posix(): sha(p) for p in sources}
    fixtures = manifest(fixture)
    settings_sha = sha(settings)
    test_dir = source / 'tests/xiaomi-sku-actual'
    tests = [source / 'tests/xiaomi-scrolled-selector-actual/XiaomiScrolledSelectorActualReplay.java',
             test_dir / 'XiaomiSkuActualReplay.java',
             test_dir / 'ports/android/graphics/Rect.java', test_dir / 'ports/android/graphics/Bitmap.java']
    test_hashes = {p.relative_to(source).as_posix(): sha(p) for p in tests}
    report = {
        'schema': 'hepta.xiaomi160-actual-sku-prompt-qualification.v1',
        'passed': False, 'source': str(source), 'fixture': str(fixture),
        'settings': str(settings), 'native_prompt': str(native_prompt), 'phone_operations': 0,
        'model_inference': False, 'input_API_invoked': False,
        'business_success_claimed': False, 'steps': [],
        'explicit_host_archived_current_domain_prompt_port': True,
        'Session_action_admission_qualified': False,
        'actual_phone_scroll_claimed': False, 'SKU_page_observed': True,
        'order_preview_completion_claimed': False,
        'empty_history_private_prompt_fixture': True, 'actual_seven_event_full_prompt_reprojection': True,
        'confirmation_observed': False, 'fresh_android_capture_executed': False,
        'actual_private_Service_resource_handoff_host_ports': True,
    }

    def save():
        (out / 'RESULT.json').write_text(json.dumps(report, indent=2) + '\n')

    def run(name, command):
        proc = subprocess.run(list(map(str, command)), cwd=source,
                              capture_output=True, timeout=180)
        (out / (name + '.stdout')).write_bytes(proc.stdout)
        (out / (name + '.stderr')).write_bytes(proc.stderr)
        report['steps'].append({'name': name, 'exit_code': proc.returncode})
        save()
        print(json.dumps({'step': name, 'exit_code': proc.returncode}), flush=True)
        if proc.returncode:
            raise RuntimeError(name + ' failed: ' + proc.stderr.decode(errors='replace')[-6000:])

    try:
        assert len(fixtures) == 113, 'use the complete immutable 113-file task export'
        assert settings_sha == '9075b83906ba6e285d42f04f913ef7314840b4bdad31d2e5a01f13100b2f577d'
        assert native_prompt_sha == '29a8130f5c40727be911eff9b59ff588cd088ad79936bfbbf40cc164cac0850d'
        assert native_prompt.stat().st_size == 82181
        baseline = args.baseline.resolve()
        baseline_sha = sha(baseline)
        if args.compiled_app:
            jar = args.compiled_app.resolve()
        else:
            compiled = out / 'production'
            compiled.mkdir()
            run('compile-production', [jdk / 'bin/javac', '--release', '8', '-proc:none',
                '-encoding', 'UTF-8', '-cp', os.pathsep.join(map(str, deps)),
                '-d', compiled, *sources])
            jar = out / 'compiled-app.jar'
            with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED) as archive:
                for p in sorted(compiled.rglob('*.class')):
                    archive.write(p, p.relative_to(compiled).as_posix())
        jar_sha = sha(jar)
        classes = out / 'tests'
        classes.mkdir()
        run('compile-test', [jdk / 'bin/javac', '-source', '8', '-target', '8', '-proc:none',
            '-encoding', 'UTF-8', '-cp', os.pathsep.join(map(str, [json_jar, jar, *deps])),
            '-d', classes, *tests])
        test_classes = {p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}
        for production_jar in (baseline, jar):
            with zipfile.ZipFile(production_jar) as archive:
                assert not any(x.startswith('android/') for x in archive.namelist())
                assert not set(archive.namelist()).intersection(test_classes), 'no production class may be shadowed'
        android_ports = sorted(x for x in test_classes if x.startswith('android/'))
        assert android_ports == ['android/graphics/Bitmap.class', 'android/graphics/Rect.class']
        results = []
        for mode, app in [('baseline', baseline), ('candidate', jar)]:
            result = out / (mode + '.json')
            run(mode, [jdk / 'bin/java', '-cp', os.pathsep.join(map(str, [classes, json_jar, app, *deps])),
                'org.trillionnium.hepta.local.XiaomiSkuActualReplay',
                mode, fixture, settings, native_prompt, result])
            value = json.loads(result.read_text())
            assert value['passed']
            results.append({'mode': mode, 'cases': value['case_count'],
                            'assertions': value['assertions'], 'result': str(result), 'sha256': sha(result)})
        assert source_hashes == {p.relative_to(source).as_posix(): sha(p) for p in sources}
        assert fixtures == manifest(fixture)
        assert settings_sha == sha(settings)
        assert native_prompt_sha == sha(native_prompt)
        assert test_hashes == {p.relative_to(source).as_posix(): sha(p) for p in tests}
        assert jar_sha == sha(jar) and baseline_sha == sha(baseline)
        for name, data in [('source-sha256.json', source_hashes),
                           ('original-fixture-sha256.json', fixtures),
                           ('test-source-sha256.json', test_hashes)]:
            (out / name).write_text(json.dumps(data, indent=2) + '\n')
        report.update(passed=True, compiled_app=str(jar), compiled_app_sha256=jar_sha,
            baseline=str(baseline), baseline_sha256=baseline_sha,
            source_files=len(sources), results=results, fixture_files=len(fixtures),
            fixture_unchanged=True, settings_sha256=settings_sha, settings_unchanged=True,
            native_prompt_sha256=native_prompt_sha, native_prompt_unchanged=True,
            production_class_overrides=False, android_platform_ports=android_ports,
            source_manifest_sha256=sha(out / 'source-sha256.json'),
            fixture_manifest_sha256=sha(out / 'original-fixture-sha256.json'),
            test_manifest_sha256=sha(out / 'test-source-sha256.json'))
    except Exception as error:
        report['error'] = str(error)
        (out / 'failure.txt').write_text(traceback.format_exc())
        save()
        raise
    save()
    print(json.dumps(report, ensure_ascii=True))


if __name__ == '__main__':
    main()
