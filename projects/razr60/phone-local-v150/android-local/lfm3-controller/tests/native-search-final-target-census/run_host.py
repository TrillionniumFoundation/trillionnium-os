#!/usr/bin/env python3
"""Compile the actual complete search producer/effect block and exercise final E.

The original producer's SDK/events/clock ports remain explicit. No phone command
or model process is available. Archived device bytes are optional external data.
"""
import argparse
import difflib
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import sys
import time

sys.dont_write_bytecode = True
SERVICE = Path('src/org/trillionnium/hepta/local/HeptaAccessibilityService.java')
MAIN = '    public static void main(String[] args)throws Exception {'
NEW_MAIN = MAIN + '\n        finalTargetCases(args);\n    }'
ACTION_START = '    private volatile SearchActionWork activeSearchAction;'
ACTION_END = '    private final class ActionWork {'
JSON_SHA = '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'


def meta(path):
    path = Path(path).absolute()
    data = path.read_bytes()
    return {'path': str(path), 'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest()}


def save(path, value):
    with Path(path).open('x') as stream:
        json.dump(value, stream, ensure_ascii=False, sort_keys=True, indent=2)
        stream.write('\n')


def module(path):
    spec = importlib.util.spec_from_file_location('final_target_extractor', path)
    value = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(value)
    return value


def recheck(rows):
    after = [meta(row['path']) for row in rows]
    if rows != after:
        raise RuntimeError('actual source, tool, generated input or recorded data changed')
    return after


def run(out, name, argv, environment):
    began = time.time_ns()
    with (out / (name + '.stdout')).open('xb') as stdout, (out / (name + '.stderr')).open('xb') as stderr:
        result = subprocess.run([str(value) for value in argv], cwd=out, env=environment,
                                stdout=stdout, stderr=stderr, timeout=240)
    ended = time.time_ns()
    return {'name': name, 'argv': [str(value) for value in argv], 'returncode': result.returncode,
            'started_unix_ns': began, 'finished_unix_ns': ended,
            'stdout': meta(out / (name + '.stdout')), 'stderr': meta(out / (name + '.stderr'))}


def main():
    parser = argparse.ArgumentParser()
    for name in ('source', 'output', 'java-home', 'json-jar'):
        parser.add_argument('--' + name, type=Path, required=True)
    parser.add_argument('--recorded-action', type=Path)
    parser.add_argument('--recorded-action-sha256')
    parser.add_argument('--counterfactual', action='store_true')
    args = parser.parse_args()
    source, out, jdk, jar = (path.absolute() for path in (args.source, args.output, args.java_home, args.json_jar))
    if out.exists() or source in out.parents:
        raise RuntimeError('fresh output outside source required')
    if meta(jar)['sha256'] != JSON_SHA:
        raise RuntimeError('exact host JSON dependency required')
    if bool(args.recorded_action) != bool(args.recorded_action_sha256):
        raise RuntimeError('recorded action and its exact SHA must be supplied together')
    archived = meta(args.recorded_action) if args.recorded_action else None
    if archived and archived['sha256'] != args.recorded_action_sha256:
        raise RuntimeError('recorded action differs before any host replay')
    out.mkdir(parents=True, mode=0o700)
    environment = dict(os.environ, JAVA_HOME=str(jdk), PYTHONDONTWRITEBYTECODE='1')
    for key in ('JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS', 'CLASSPATH'):
        environment.pop(key, None)
    report = {'schema': 'hepta.native-search-final-target-host.v1', 'all_pass': False,
              'source': str(source), 'counterfactual': args.counterfactual, 'stages': [],
              'actual_service': meta(source / SERVICE), 'recorded_action': archived,
              'phone_operations': 0, 'actual_model_calls': 0, 'phone_qualified': False}
    source_rows, compile_rows, tool_rows = [], [], []
    try:
        legacy = source / 'tests/native-search-producer/run_producer.py'
        stage = run(out, 'prepare', [sys.executable, '-B', legacy, '--source', source, '--output', out / 'legacy',
                                   '--java-home', jdk, '--json-jar', jar, '--prepare-only'], environment)
        report['stages'].append(stage)
        if stage['returncode']:
            raise RuntimeError('original whole-producer generation failed')
        prepared = json.loads((out / 'legacy/PREPARED.json').read_text())
        extractor_path = source / 'tests/observation-diagnostics/run_host.py'
        extractor = module(extractor_path)
        generated = out / 'legacy/generated/ports/org/trillionnium/hepta/local/HeptaAccessibilityService.java'
        original = generated.read_text()
        old_main = extractor.body(original, MAIN)
        fragment_path = Path(__file__).with_name('CounterfactualFinalTarget.fragment' if args.counterfactual else 'FinalTargetCensusCases.fragment')
        fragment = fragment_path.read_text()
        if original.count(old_main) != 1 or not original.endswith('}\n'):
            raise RuntimeError('original main boundary differs')
        replaced = original.replace(old_main, NEW_MAIN, 1)
        current = replaced[:-2] + fragment + '}\n'
        reverse = current[:-len(fragment + '}\n')] + '}\n'
        if reverse.replace(NEW_MAIN, old_main, 1) != original:
            raise RuntimeError('full generated-main inverse differs')
        action = extractor.section((source / SERVICE).read_text(), ACTION_START, ACTION_END)
        if current.count(action) != 1:
            raise RuntimeError('actual complete production action block is not compiled verbatim')
        generated.write_text(current)
        (out / 'GENERATED-MAIN-DELTA.patch').write_text(''.join(difflib.unified_diff(
            original.splitlines(True), current.splitlines(True), fromfile='original-producer-main', tofile='final-target-cases-main')))
        source_map = {row['path']: meta(row['path']) for row in prepared['source_inputs']}
        for path in (source / SERVICE, legacy, extractor_path, Path(__file__), fragment_path):
            source_map[str(path.absolute())] = meta(path)
        if archived:
            source_map[archived['path']] = archived
        source_rows = [source_map[key] for key in sorted(source_map)]
        compile_rows = [meta(row['path']) for row in prepared['compile_inputs_before']]
        tool_rows = [meta(row['path']) for row in prepared['tools_before']]
        report.update({'source_inputs_before': source_rows, 'compile_inputs_before': compile_rows,
                       'tools_before': tool_rows, 'original_prepared': meta(out / 'legacy/PREPARED.json'),
                       'whole_generated_inverse': True, 'original_case_bodies_preserved': True,
                       'complete_action_bytes': len(action.encode()),
                       'complete_action_sha256': hashlib.sha256(action.encode()).hexdigest()})
        classes = out / 'classes'
        classes.mkdir()
        argsfile = out / 'javac.args'
        argsfile.write_text('\n'.join('"' + row['path'] + '"' for row in compile_rows) + '\n')
        stage = run(out, 'javac', [jdk / 'bin/javac', '-J-Xmx768m', '--release', '8', '-encoding', 'UTF-8',
                                 '-Xlint:all', '-Werror', '-cp', jar, '-d', classes, '@' + str(argsfile)], environment)
        report['stages'].append(stage)
        if stage['returncode']:
            raise RuntimeError('strict actual-source Java compilation failed')
        argv = [jdk / 'bin/java', '-Xmx512m', '-ea']
        if archived:
            argv += ['-Dhepta.test.finalTargetOriginal=' + archived['path'],
                     '-Dhepta.test.finalTargetOriginalSha=' + archived['sha256']]
        argv += ['-cp', str(classes) + ':' + str(jar), 'org.trillionnium.hepta.local.HeptaAccessibilityService',
                 out / 'CASES.json', out / 'private-fixture']
        stage = run(out, 'cases', argv, environment)
        report['stages'].append(stage)
        if (out / 'CASES.json').is_file():
            cases = json.loads((out / 'CASES.json').read_text())
            report.update({'cases': meta(out / 'CASES.json'), 'case_count': cases['case_count'],
                           'assertions': cases['assertions'], 'case_results': cases['results']})
            report['all_pass'] = stage['returncode'] == 0 and cases['all_pass'] and len(cases['results']) == len({row['name'] for row in cases['results']})
        if not report['all_pass']:
            raise RuntimeError('actual producer final-target behavior cases failed')
    except Exception as error:
        report['error'] = type(error).__name__ + ': ' + str(error)
    finally:
        try:
            for name, rows in (('source_inputs', source_rows), ('compile_inputs', compile_rows), ('tools', tool_rows)):
                report[name + '_after'] = recheck(rows)
            report['all_inputs_unchanged'] = True
        except Exception as error:
            report['all_inputs_unchanged'] = False
            report['all_pass'] = False
            report['input_error'] = str(error)
        save(out / 'RESULT.json', report)
    print(json.dumps({'all_pass': report['all_pass'], 'case_count': report.get('case_count'),
                      'stages': [(row['name'], row['returncode']) for row in report['stages']],
                      'result': meta(out / 'RESULT.json')}, sort_keys=True))
    return 0 if report['all_pass'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
