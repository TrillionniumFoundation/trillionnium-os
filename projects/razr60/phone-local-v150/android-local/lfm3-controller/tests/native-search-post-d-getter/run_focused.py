#!/usr/bin/env python3
"""Post-D getter refusal: actual production Service/Session/Controller host gate.
Android/model IO are synthetic. Optional three exact failed-device originals are
read unchanged and retain their failed outcome. No phone commands or network IO.
"""
import argparse
import difflib
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import sys

sys.dont_write_bytecode = True
PKG = Path('src/org/trillionnium/hepta/local')
MAIN = '    public static void main(String[] args)throws Exception {'
NEW_MAIN = MAIN + '\n        postDGetterCases(args);\n    }'
ORIGINALS = [
    ('step-01-action.json', 279040, '0fc8380f93d096fe66765fe736db312cf7251f14a21b2cd2764cb38619507492'),
    ('22256c4510b74302b1e086c8957a868d-native-search-planning.json', 125610, 'bd801a52d40fde2c0c69365c33d00a04a18daf60e7c9bbe71f03fa07eb61cd1b'),
    ('native-search-navigation-attempt.json', 2560, '5efb0a4faf55e72b4dd6f3aa5f0af204579de5132361e3f8a92774475765338d'),
]


def module(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    value = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(value)
    return value


def main():
    parser = argparse.ArgumentParser()
    for name in ('source', 'output', 'java-home', 'json-jar'):
        parser.add_argument('--' + name, type=Path, required=True)
    parser.add_argument('--original-directory', type=Path)
    args = parser.parse_args()
    source, out, jdk, jar = [p.absolute() for p in (args.source, args.output, args.java_home, args.json_jar)]
    if out.exists() or source in out.parents:
        raise RuntimeError('fresh output outside source required')
    helper_path = source/'tests/native-search-first-post-d/run_focused.py'
    helper = module(helper_path, 'getter_host_common')
    if 'JAVA_VERSION="17.' not in (jdk/'release').read_text():
        raise RuntimeError('canonical gate requires actual JDK 17')
    if helper.meta(jar)['sha256'] != helper.JSON_SHA:
        raise RuntimeError('actual pinned JSON jar required')
    originals = []
    if args.original_directory:
        for name, length, digest in ORIGINALS:
            value = helper.meta(args.original_directory/name)
            if (value['bytes'], value['sha256']) != (length, digest):
                raise RuntimeError('exact complete archived failure originals required')
            originals.append(value)
    out.mkdir(mode=0o700, parents=True)
    report = {'schema': 'hepta.native-search-post-D-getter-host.v1', 'all_pass': False,
              'phone_operations': 0, 'actual_model_calls': 0, 'business_verified': False,
              'original_device_run_remains_failed': True, 'originals': originals,
              'original_replay': bool(originals), 'stages': [], 'source': str(source)}
    frozen = []
    try:
        legacy = source/'tests/native-search-producer/run_producer.py'
        stage = helper.run(out, 'legacy-prepare', [sys.executable, '-B', legacy, '--source', source,
                           '--output', out/'legacy', '--java-home', jdk, '--json-jar', jar, '--prepare-only'])
        report['stages'].append(stage)
        if stage['exit_code']:
            raise RuntimeError('original producer extraction failed')
        prepared = json.loads((out/'legacy/PREPARED.json').read_text())
        extractor_path = source/'tests/observation-diagnostics/run_host.py'
        extractor = module(extractor_path, 'getter_extract')
        generated = out/'legacy/generated/ports/org/trillionnium/hepta/local/HeptaAccessibilityService.java'
        before = generated.read_text()
        old_main = extractor.body(before, MAIN)
        fragment_path = Path(__file__).with_name('PostDGetterCases.fragment')
        fragment = fragment_path.read_text()
        if before.count(old_main) != 1 or not before.endswith('}\n'):
            raise RuntimeError('exact generated fixture main required')
        replacement = before.replace(old_main, NEW_MAIN, 1)
        current = replacement[:-2] + fragment + '}\n'
        inverse = current[:-len(fragment + '}\n')] + '}\n'
        if inverse.replace(NEW_MAIN, old_main, 1) != before:
            raise RuntimeError('complete fixture inverse differs')
        production = source/PKG/'HeptaAccessibilityService.java'
        action = extractor.section(production.read_text(), helper.ACTION_START, helper.ACTION_END)
        if current.count(action) != 1:
            raise RuntimeError('entire actual production action/claim/drain block must remain verbatim')
        helper.put(out/'GENERATED-MAIN-DELTA.patch', ''.join(difflib.unified_diff(
            before.splitlines(True), current.splitlines(True), fromfile='original-generated', tofile='getter-generated')))
        generated.write_text(current)
        pure = Path(__file__).with_name('ObservedChildTextFailureHostTest.java')
        paths = [Path(v['path']) for v in prepared['compile_inputs_before']] + [pure]
        compile_rows = [helper.meta(p) for p in paths]
        source_rows = helper.unique([helper.meta(r['path']) for r in prepared['source_inputs']] + [
            helper.meta(production), helper.meta(source/PKG/'ObservedChildText.java'), helper.meta(helper_path),
            helper.meta(extractor_path), helper.meta(Path(__file__)), helper.meta(fragment_path), helper.meta(pure)])
        tools = [helper.meta(r['path']) for r in prepared['tools_before']] + [helper.meta(jdk/'release')]
        frozen = [('source_inputs', source_rows), ('compile_inputs', compile_rows), ('tools', tools), ('originals', originals)]
        report.update({'source_inputs': source_rows, 'compile_inputs': compile_rows, 'tools': tools,
                       'generated_whole_inverse': True, 'production_action_sha256': helper.sha(action.encode()),
                       'legacy_extraction': helper.meta(out/'legacy/EXTRACTION.json'),
                       'original_full_suite_executed': False})
        for _, rows in frozen:
            helper.recheck(rows)
        classes = out/'classes'
        classes.mkdir()
        argsfile = out/'javac.args'
        helper.put(argsfile, '\n'.join('"' + str(p) + '"' for p in paths) + '\n')
        stage = helper.run(out, 'strict', [jdk/'bin/javac', '-J-Xmx768m', '--release', '8', '-encoding', 'UTF-8',
                           '-Xlint:all', '-Werror', '-cp', jar, '-d', classes, '@' + str(argsfile)])
        report['stages'].append(stage)
        if stage['exit_code']:
            raise RuntimeError('strict JDK17 release8 compilation failed')
        report['strict_release8'] = True
        classpath = str(classes) + ':' + str(jar)
        stage = helper.run(out, 'reader-cases', [jdk/'bin/java', '-Xmx256m', '-ea', '-cp', classpath,
                           'org.trillionnium.hepta.local.ObservedChildTextFailureHostTest', out/'READER-CASES.json'])
        report['stages'].append(stage)
        if stage['exit_code']:
            raise RuntimeError('reader release/getter boundary cases failed')
        argv = [jdk/'bin/java', '-Xmx512m', '-ea']
        if args.original_directory:
            argv.append('-Dhepta.test.postDGetterOriginals=' + str(args.original_directory.absolute()))
        argv += ['-cp', classpath, 'org.trillionnium.hepta.local.HeptaAccessibilityService', out/'CASES.json', out/'private-fixture']
        stage = helper.run(out, 'controller-cases', argv)
        report['stages'].append(stage)
        if stage['exit_code']:
            raise RuntimeError('actual controller getter successor cases failed')
        report['actual_producer_executed'] = True
        summaries = []
        for name in ('READER-CASES.json', 'CASES.json'):
            c = json.loads((out/name).read_text())
            names = [r['name'] for r in c['results']]
            if not c['all_pass'] or len(names) != len(set(names)) or c['case_count'] != len(names):
                raise RuntimeError('complete unique passing case set required')
            summaries.append({'result': helper.meta(out/name), 'case_count': len(names), 'assertions': c['assertions'],
                              'case_names': names, 'case_names_sha256': helper.sha(('\n'.join(sorted(names)) + '\n').encode())})
        report.update({'all_pass': True, 'suites': summaries, 'case_count': sum(r['case_count'] for r in summaries),
                       'assertions': sum(r['assertions'] for r in summaries)})
    except Exception as error:
        report['error'] = type(error).__name__ + ': ' + str(error)
    finally:
        try:
            for name, rows in frozen:
                report[name + '_after'] = helper.recheck(rows)
            report['all_inputs_unchanged'] = True
        except Exception as error:
            report['all_inputs_unchanged'] = False
            report['all_pass'] = False
            report['input_error'] = str(error)
        helper.save(out/'RESULT.json', report)
    print(json.dumps({'all_pass': report['all_pass'], 'error': report.get('error'), 'case_count': report.get('case_count'),
                      'result': helper.meta(out/'RESULT.json')}))
    return 0 if report['all_pass'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
