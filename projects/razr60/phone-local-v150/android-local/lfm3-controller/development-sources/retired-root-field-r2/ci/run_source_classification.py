#!/usr/bin/env python3
"""Compile immutable published production sources and run classification only.

No phone, network, native library, mock product implementation or absence proof.
One Android link header always throws; its complete call counters must remain 0.
"""
from pathlib import Path
import hashlib
import argparse
from urllib.parse import urlsplit
import json
import os
import re
import subprocess
import sys
import time

HERE = Path(__file__).resolve().parent
FENCE = 'src/org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence.java'
EXPECTED_BASE = '6988e0e5522cd03b79cff3a968a6af8b1a9ae8ad9cad3e9a98e843bf8dcdf00a'
EXPECTED_CANDIDATE = '7b1efb999f2985eceaee4385437f16a8e4fff5441b2039c6c0e2ceb5ff89a9f5'
EXPECTED_FIXTURE = '72f45b1a870587a78c92c9639cd9bf8b99eeb4ed1dcca7a071d0851afb0fe956'
JAVA = '/usr/bin/java'


def ref(p):
    b = p.read_bytes()
    return {'path': str(p), 'bytes': len(b), 'sha256': hashlib.sha256(b).hexdigest()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--sources', type=Path, required=True, help='materialized exact SOURCE-CLOSURE.json plus production/ and json-source/')
    parser.add_argument('--candidate', type=Path, default=HERE.parent)
    parser.add_argument('--output', type=Path, required=True, help='fresh output directory; never overwrite a run')
    args = parser.parse_args()
    ROOT = args.sources.resolve()
    CANDIDATE = args.candidate.resolve()
    out = args.output.resolve()
    out.mkdir(exist_ok=False)
    assert ref(ROOT / 'SOURCE-CLOSURE.json')['sha256'] == 'cf5a6a59c42d62f05cd85f138b86ba6cebe7d6880f9af8e3351b02701bf63123'
    manifest = json.loads((ROOT / 'SOURCE-CLOSURE.json').read_text())
    fixture = CANDIDATE / 'test/RetiredRootFieldRegression.java'
    candidate = CANDIDATE / FENCE
    assert ref(ROOT / 'production' / FENCE)['sha256'] == EXPECTED_BASE
    assert ref(candidate)['sha256'] == EXPECTED_CANDIDATE
    assert ref(fixture)['sha256'] == EXPECTED_FIXTURE
    product = []
    all_inputs = [ROOT / 'SOURCE-CLOSURE.json', Path(__file__).resolve(), fixture, candidate]
    for name, want in manifest['source_members'].items():
        p = ROOT / 'production' / name
        b = p.read_bytes()
        assert len(b) == want['bytes'] and hashlib.sha256(b).hexdigest() == want['sha256']
        assert hashlib.sha1(b'blob ' + str(len(b)).encode() + b'\0' + b).hexdigest() == want['git_blob_sha']
        product.append(p)
    json_sources = []
    for name, want in manifest['json_upstream']['members'].items():
        p = ROOT / 'json-source/org/json' / name
        b = p.read_bytes()
        assert len(b) == want['bytes'] and hashlib.sha256(b).hexdigest() == want['sha256']
        assert hashlib.sha1(b'blob ' + str(len(b)).encode() + b'\0' + b).hexdigest() == want['git_blob_sha']
        json_sources.append(p)
    headers = list((HERE / 'platform-header').rglob('*.java'))
    assert len(headers) == 1 and headers[0].relative_to(HERE).as_posix() == 'platform-header/android/os/SystemClock.java'
    wrappers = list((HERE / 'wrapper').rglob('*.java'))
    assert len(wrappers) == 1
    all_inputs.extend(product + json_sources + headers + wrappers)
    before = {str(p): ref(p) for p in all_inputs}
    report = {
        'schema': 'hepta.retired-root.published236-classification-runtime.v1',
        'passed': False,
        'scope': 'Independent real source classification: exact Fence baseline/candidate with published236 production dependency closure',
        'production_source_count': len(product),
        'actual239_jar_qualification': False,
        'prior_239_twelve_suites_reexecuted_or_inherited': False,
        'android_runtime_qualification': False,
        'device_absence_or_recovery_proved': False,
        'phone_operations': 0,
        'native_libraries_executed': False,
        'production_types_replaced_by_stubs': False,
        'framework_headers': [ref(p) for p in headers],
        'json_dependency': manifest['json_upstream'],
        'java_source_target': 8,
        'java_release_api_binding': False,
        'fixture_source_target': 17,
        'input_files': before,
        'stages': [],
        'modes': {},
    }

    def save():
        (out / 'RESULT.json').write_text(json.dumps(report, indent=2) + '\n')

    def execute(name, argv):
        started = time.monotonic()
        r = subprocess.run(list(map(str, argv)), stdin=subprocess.DEVNULL,
                           capture_output=True, timeout=90)
        stdout, stderr = out / (name + '.stdout'), out / (name + '.stderr')
        stdout.write_bytes(r.stdout)
        stderr.write_bytes(r.stderr)
        report['stages'].append({'name': name, 'argv': list(map(str, argv)),
            'exit_code': r.returncode, 'seconds': time.monotonic() - started,
            'stdout': ref(stdout), 'stderr': ref(stderr)})
        save()
        print(json.dumps({'stage': name, 'exit_code': r.returncode,
                          'stderr_tail': r.stderr.decode(errors='replace')[-1600:]}), flush=True)
        if r.returncode != 0:
            raise RuntimeError(name + ' failed; original output is preserved')
        return r

    compiler = [JAVA, '-Xmx512m', '--module', 'jdk.compiler/com.sun.tools.javac.Main',
                '-encoding', 'UTF-8', '-proc:none', '-implicit:none', '-Xlint:-options']
    empty = out / 'empty-sourcepath'
    empty.mkdir()
    dirs = {}
    for name in ['json', 'platform', 'baseline', 'candidate', 'fixture']:
        dirs[name] = out / (name + '-classes')
        dirs[name].mkdir()

    def compile_sources(name, sources, cp=None, target=8):
        argv = compiler + ['-source', str(target), '-target', str(target),
                           '-sourcepath', empty, '-d', dirs[name]]
        if cp:
            argv += ['-classpath', os.pathsep.join(map(str, cp))]
        execute('compile-' + name, argv + sorted(sources))

    try:
        execute('java-version', [JAVA, '-version'])
        compile_sources('json', json_sources)
        compile_sources('platform', headers)
        compile_sources('baseline', product, [dirs['json'], dirs['platform']])
        candidate_sources = [candidate if p.relative_to(ROOT / 'production').as_posix() == FENCE else p for p in product]
        compile_sources('candidate', candidate_sources, [dirs['json'], dirs['platform']])
        compile_sources('fixture', [fixture] + wrappers, [dirs['platform']], target=17)
        class_maps = {}
        for name, directory in dirs.items():
            class_maps[name] = {p.relative_to(directory).as_posix(): ref(p) for p in sorted(directory.rglob('*.class'))}
        report['compiled_classes'] = class_maps
        prod_names = set(class_maps['baseline'])
        assert prod_names == set(class_maps['candidate'])
        assert not prod_names & (set(class_maps['fixture']) | set(class_maps['json']) | set(class_maps['platform']))
        assert all(p.startswith('org/trillionnium/hepta/') for p in prod_names)
        report['changed_production_class_files'] = [n for n in sorted(prod_names)
            if class_maps['baseline'][n]['sha256'] != class_maps['candidate'][n]['sha256']]
        critical = {
            'org.trillionnium.hepta.background.PublicOwnGroupPhysicalFence',
            'org.trillionnium.hepta.background.PublicOwnGroupPhysicalFence$Recent',
            'org.trillionnium.hepta.background.PublicOwnGroupPhysicalFence$RecentRecord',
            'org.trillionnium.hepta.background.PublicProfileRecentHistory',
            'org.trillionnium.hepta.background.PublicProfileRecentHistory$Row',
            'org.trillionnium.hepta.background.ProfileIdentity',
        }
        for mode in ['baseline', 'candidate']:
            log = out / (mode + '-class-load.log')
            fence_class = dirs[mode] / 'org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence.class'
            expected = ref(fence_class)['sha256']
            source_uri = dirs[mode].as_uri() + '/'
            cp = os.pathsep.join(map(str, [dirs['fixture'], dirs[mode], dirs['json'], dirs['platform']]))
            r = execute('run-' + mode, [JAVA, '-Xlog:class+load=info:file=' + str(log), '-cp', cp,
                'org.trillionnium.hepta.tests.FrameworkFreeClassificationMain', mode, expected, source_uri])
            values = [json.loads(line) for line in r.stdout.decode('utf-8').splitlines()]
            summaries = [v for v in values if v.get('schema') == 'hepta239.retired-root.classification-regression.v1']
            assert len(summaries) == 1
            summary = summaries[0]
            cases = [v for v in values if 'case' in v]
            assert summary['passed'] and summary['cases'] == 59 and summary['failed'] == 0
            assert len(cases) == 59 and len({v['case'] for v in cases}) == 59 and all(v['passed'] for v in cases)
            assert summary['loaded_class_sha256'] == expected
            gate = [v for v in values if v.get('schema') == 'hepta.classification.forbidden-framework-calls.v1']
            assert len(gate) == 1 and gate[0]['zero_calls']
            assert gate[0]['elapsedRealtime_calls'] == 0 and gate[0]['constructor_calls'] == 0
            loaded = {}
            synthetic = []
            for line in log.read_text().splitlines():
                match = re.search(r'\] ([A-Za-z0-9_.$/]+) source: (.*)$', line)
                if not match:
                    continue
                name, origin = match.groups()
                rel = name.replace('.', '/') + '.class'
                if name.startswith('org.trillionnium.hepta.') and '$$Lambda' in name:
                    synthetic.append({'name': name, 'source': origin})
                if rel not in prod_names:
                    continue
                assert urlsplit(origin).scheme == 'file' and urlsplit(origin).netloc == ''
                assert urlsplit(origin) == urlsplit(source_uri), (name, origin, source_uri)
                loaded[name] = {'code_source': origin, **ref(dirs[mode] / rel)}
            assert critical.issubset(loaded), critical - set(loaded)
            report['modes'][mode] = {'summary': summary, 'framework_gate': gate[0],
                'class_load_log': ref(log), 'loaded_production_classes': loaded,
                'runtime_generated_lambdas': synthetic, 'case_names': [v['case'] for v in cases]}
            save()
        report['inputs_unchanged'] = before == {str(p): ref(p) for p in all_inputs}
        assert report['inputs_unchanged']
        report['passed'] = True
    except Exception as exc:
        report['error'] = type(exc).__name__ + ': ' + str(exc)
    finally:
        save()
    print(json.dumps({'passed': report['passed'], 'result': ref(out / 'RESULT.json'),
                      'modes': {k: v['summary'] for k, v in report['modes'].items()},
                      'error': report.get('error')}), flush=True)
    return 0 if report['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
