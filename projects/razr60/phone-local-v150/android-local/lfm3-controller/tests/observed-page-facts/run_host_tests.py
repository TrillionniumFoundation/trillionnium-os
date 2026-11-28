#!/usr/bin/env python3
"""Actual page-fact predicates and Controller with explicit host-only IO fixtures."""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import time


def digest(raw):
    return hashlib.sha256(raw).hexdigest()


def load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def ref(path):
    raw = path.read_bytes()
    return {'path': str(path), 'bytes': len(raw), 'sha256': digest(raw)}


def prepare(source, output):
    original = source / 'tests/qualification-scope/prepare_fixture.py'
    original_raw = original.read_bytes()
    if digest(original_raw) != '286471b412509060e4ade3b218add11b3396233e074c363b80b04af47b1f7bfa':
        raise RuntimeError('reviewed shared observed-fact scope fixture changed')
    begin = b'    # BEGIN OBSERVED_FACT_COMPILER_DEPENDENCIES\n'
    end = b'    # END OBSERVED_FACT_COMPILER_DEPENDENCIES\n'
    if original_raw.count(begin) != 1 or original_raw.count(end) != 1:
        raise RuntimeError('one explicit compiler-only scope addition required')
    start = original_raw.index(begin); finish = original_raw.index(end, start)+len(end)
    if digest(original_raw[:start]+original_raw[finish:]) != '430933f0557e1d8ddf0d243aa92b75c491233c221af1d3a9f7ee6fd64729a1f0':
        raise RuntimeError('whole original scope generator inverse differs')
    fixture = load('observed_facts_shared_scope_fixture', original)
    files, extraction = fixture.prepare(source, output)
    boundary_path = source / 'tests/native-auto-target/manual_boundary.py'
    if digest(boundary_path.read_bytes()) != '03b1399819b54b3032d8da2f37cca70b50ac63327e3c2fd07fa935b41fa199b9':
        raise RuntimeError('exact private refusing automatic boundary required')
    boundary = load('observed_facts_original_manual_boundary', boundary_path)
    files, automatic = boundary.prepare_ui(source, output, files,
        lambda raw, signature: fixture.java_method(raw.decode('utf-8'), '    '+signature+'{'))
    extraction['automatic_manual_compiler_boundary'] = automatic
    # Reuse the exact shared compiler dependencies once. No second IO splice.
    dependencies = extraction.get('observed_page_facts_compiler_dependencies')
    if (not isinstance(dependencies, dict)
            or dependencies.get('schema') != 'hepta.observed-facts-compiler-dependencies.v1'
            or dependencies.get('generator', {}).get('sha256') != '9be13aa4e057c92210dcb10542a277c1496e8064d262e9bd5c4e19c9f55cb456'
            or dependencies.get('production_classes_rewritten') is not False
            or dependencies.get('business_or_cleanup_authority') is not False):
        raise RuntimeError('exact shared compiler dependency receipt required')
    actual = source / 'src/org/trillionnium/hepta/local/ObservedPageFacts.java'
    if (sum(p == actual for p in files) != 1
            or dependencies.get('actual_production_class') != ref(actual)
            or set(dependencies.get('android_io_ports', {})) !=
               {'Context.java', 'Process.java', 'UserHandle.java', 'UserManager.java'}):
        raise RuntimeError('one actual facts class and the four explicit IO types required')
    files.append(source / 'tests/observed-page-facts/ObservedPageFactsHostTest.java')
    if len(set(files)) != len(files):
        raise RuntimeError('duplicate compiler source path')
    extraction['observed_page_facts_android_io_ports'] = dependencies['android_io_ports']
    extraction['complete_compiler_inputs'] = [ref(p) for p in files]
    extraction['new_production_class'] = 'ObservedPageFacts'
    extraction['source_73_modified'] = False
    extraction['shared_scope_whole_original_inverse_equal'] = True
    (output / 'EXTRACTION.json').write_text(json.dumps(extraction, indent=2)+'\n')
    return files, extraction


def recognize(source, cases):
    recognizer_path = source / 'tests/action-grammar/gbnf_recognizer.py'
    if digest(recognizer_path.read_bytes()) != 'a9317c9eb2e7461e9b4656a8541791e7f13ca9b60e9c0296d2d4ac94970ab1c3':
        raise RuntimeError('actual original bounded GBNF recognizer changed')
    recognizer = load('observed_facts_original_gbnf_recognizer', recognizer_path).Recognizer
    valid = json.loads((cases / 'valid.json').read_text())
    plain = json.loads((cases / 'plain.json').read_text())
    invalid = json.loads((cases / 'invalid.json').read_text())
    records = []
    for name in ('facts.gbnf', 'facts-compact.gbnf'):
        grammar = recognizer((cases / name).read_text())
        for label, obj, expected in [('valid', valid, True), ('plain-partial', plain, True)] + [
                ('invalid-'+str(i), row, False) for i, row in enumerate(invalid)]:
            raw = json.dumps(obj, ensure_ascii=False, separators=(',', ':'))
            actual = grammar.accepts(raw)
            records.append({'grammar': name, 'case': label, 'expected': expected, 'actual': actual,
                            'input_utf8_sha256': digest(raw.encode())})
            if actual != expected:
                raise RuntimeError('actual grammar disagrees: '+name+'/'+label)
    result = {'schema': 'hepta.observed-page-facts-actual-gbnf.v1', 'passed': True,
              'recognizer': ref(recognizer_path), 'records': records, 'phone_operations': 0}
    (cases / 'GRAMMAR-RESULT.json').write_text(json.dumps(result, indent=2)+'\n')
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--java-home', type=Path)
    parser.add_argument('--release8', action='store_true', help='Accepted for canonical runner; release 8 is always mandatory')
    args = parser.parse_args(); source = args.source.resolve(); out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=False)
    result = {'schema': 'hepta.observed-page-facts-host-validation.v1', 'passed': False,
              'phone_operations': 0, 'android_runtime': False, 'native_inference': False,
              'business_qualified': False, 'stages': []}
    (out / 'STARTED.json').write_text(json.dumps({'source': str(source), 'author': ref(Path(__file__)),
                                              'phone_operations': 0}, indent=2)+'\n')
    try:
        files, extraction = prepare(source, out / 'fixture')
        classes = out / 'classes'; classes.mkdir()
        javac = str(args.java_home / 'bin/javac') if args.java_home else shutil.which('javac')
        java = str(args.java_home / 'bin/java') if args.java_home else shutil.which('java')
        if not javac or not java:
            raise RuntimeError('real JDK with Java 8 API release support required')
        stages = [('compile', [javac, '--release', '8', '-encoding', 'UTF-8', '-Xlint:all,-options', '-Werror',
                              '-d', str(classes), *map(str, files)]),
                  ('production-tests', [java, '-cp', str(classes), 'org.trillionnium.hepta.local.ObservedPageFactsHostTest', str(out / 'cases')])]
        for name, command in stages:
            started = time.monotonic()
            process = subprocess.run(command, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=60)
            (out / (name+'.stdout')).write_bytes(process.stdout); (out / (name+'.stderr')).write_bytes(process.stderr)
            result['stages'].append({'name': name, 'argv': command, 'exit_code': process.returncode,
                                     'elapsed_seconds': time.monotonic()-started})
            if process.returncode:
                print(process.stderr.decode('utf-8', errors='replace')[-9000:])
                raise RuntimeError('actual '+name+' failed')
        grammar = recognize(source, out / 'cases')
        java_result = json.loads((out / 'cases/RESULT.json').read_text())
        result.update(passed=True, java_tests_passed=java_result['passed'], java_assertions=java_result['assertions'],
                      actual_gbnf_samples=len(grammar['records']), compiler_contract='Java 8 API release',
                      extraction=ref(out / 'fixture/EXTRACTION.json'), java_results=ref(out / 'cases/RESULT.json'),
                      grammar_results=ref(out / 'cases/GRAMMAR-RESULT.json'))
    except Exception as error:
        result['error'] = type(error).__name__+': '+str(error)
    (out / 'RESULT.json').write_text(json.dumps(result, indent=2)+'\n')
    print(json.dumps({k:v for k,v in result.items() if k != 'stages'}, ensure_ascii=False))
    return 0 if result['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
