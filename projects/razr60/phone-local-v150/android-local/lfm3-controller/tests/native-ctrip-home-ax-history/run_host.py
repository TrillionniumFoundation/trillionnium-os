#!/usr/bin/env python3
"""Public host checks against an existing complete production build; no phone input."""
import argparse, hashlib, json, subprocess, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
PREFIX = 'org/trillionnium/hepta/local/'
NAMES = ('HeptaAccessibilityService', 'HeptaAccessibilityService$CaptureIdentity',
         'ObservationCaptureEvidence', 'NativeAppEvidence', 'NativeAppDomain',
         'NativeAppObservation', 'NativeAppSession', 'LocalTaskController',
         'NativeActionSnapshotCheck', 'NativeCtripFormObservation', 'ObservationStabilityGate')

def sha(raw):
    return hashlib.sha256(raw).hexdigest()

def reference(path):
    raw = path.read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=sha(raw))

def production(path):
    rows = []
    if path.is_file():
        with zipfile.ZipFile(path) as z:
            for name in NAMES:
                entry = PREFIX + name + '.class'
                raw = z.read(entry)
                rows.append(dict(entry=entry, bytes=len(raw), sha256=sha(raw)))
        return dict(artifact=reference(path), checked_classes=rows)
    if not path.is_dir():
        raise ValueError('complete production classes directory or jar required')
    for name in NAMES:
        entry = PREFIX + name + '.class'
        row = reference(path / entry)
        row.pop('path')
        rows.append(dict(entry=entry, **row))
    tree = []
    for p in sorted(path.rglob('*.class')):
        tree.append(str(p.relative_to(path)) + '\t' + sha(p.read_bytes()) + '\n')
    return dict(directory=str(path), class_count=len(tree),
                class_tree_sha256=sha(''.join(tree).encode()), checked_classes=rows)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--production-classes', type=Path, required=True)
    ap.add_argument('--java-home', type=Path, required=True)
    ap.add_argument('--android-jar', type=Path, required=True)
    ap.add_argument('--json-jar', type=Path, required=True)
    ap.add_argument('--dependency-jar', type=Path, action='append', default=[])
    ap.add_argument('--output', type=Path, required=True)
    a = ap.parse_args()
    out = a.output.absolute()
    out.mkdir(parents=True, exist_ok=False)
    classes = out / 'test-classes'
    classes.mkdir()
    sources = sorted(HERE.glob('*.java'))
    if len(sources) != 4:
        raise ValueError('exact four public test/fixture sources required')
    prod = a.production_classes.resolve()
    deps = [a.json_jar.resolve(), a.android_jar.resolve()] + [p.resolve() for p in a.dependency_jar]
    for p in deps:
        if not p.is_file():
            raise ValueError('dependency jar missing: ' + str(p))
        with zipfile.ZipFile(p) as z:
            if any(n.startswith(PREFIX) and n.endswith('.class') for n in z.namelist()):
                raise ValueError('dependency must not replace production local classes: ' + str(p))
    before = production(prod)
    inputs = [reference(p) for p in sources]
    tools = [reference(a.java_home / 'bin' / n) for n in ('java', 'javac')]
    dependency_inputs = [reference(p) for p in deps]
    cp = ':'.join(map(str, [prod] + deps))
    report = dict(schema='hepta.ctrip-home-ax-public-host.v1', all_pass=False,
                  synthetic_fixture_only=True, private_phone_artifacts_required=False,
                  phone_operations=0, platform_dispatch_executed=False,
                  model_executed=False, business_completion_verified=False,
                  production_before=before, test_inputs=inputs, tools=tools,
                  dependencies=dependency_inputs, stages=[])
    try:
        cmd = [str(a.java_home / 'bin' / 'javac'), '--release', '8', '-encoding', 'UTF-8',
               '-cp', cp, '-d', str(classes)] + list(map(str, sources))
        result = subprocess.run(cmd, capture_output=True, timeout=60)
        (out / 'compile.stdout').write_bytes(result.stdout)
        (out / 'compile.stderr').write_bytes(result.stderr)
        report['compile'] = dict(argv=cmd, exit_code=result.returncode)
        if result.returncode:
            raise RuntimeError('test compilation failed')
        allowed = ('HomeAxHistoryHostTest', 'HomeAxPairExclusionHostTest',
                   'NativeAxConsumersHostTest', 'SyntheticHomeFixture')
        for p in classes.rglob('*.class'):
            rel = str(p.relative_to(classes))
            if not rel.startswith(PREFIX) or not any(p.name == n + '.class' or p.name.startswith(n + '$') for n in allowed):
                raise RuntimeError('unexpected production override in test output: ' + rel)
        for label, klass in [('home-history', 'HomeAxHistoryHostTest'),
                             ('ordinary-consumers', 'NativeAxConsumersHostTest'),
                             ('pair-exclusion', 'HomeAxPairExclusionHostTest')]:
            result_path = out / (label + '.json')
            cmd = [str(a.java_home / 'bin' / 'java'), '-Xmx1024m', '-cp', str(classes) + ':' + cp,
                   'org.trillionnium.hepta.local.' + klass, str(result_path)]
            result = subprocess.run(cmd, capture_output=True, timeout=45)
            (out / (label + '.stdout')).write_bytes(result.stdout)
            (out / (label + '.stderr')).write_bytes(result.stderr)
            row = dict(name=label, argv=cmd, exit_code=result.returncode)
            report['stages'].append(row)
            if result.returncode:
                raise RuntimeError(label + ' failed')
            value = json.loads(result_path.read_text())
            if value.get('all_pass') is not True:
                raise RuntimeError(label + ' result did not pass')
            row.update(result=reference(result_path), cases=value.get('cases'),
                       assertions=value['assertions'])
        report['production_after'] = production(prod)
        report['inputs_after'] = [reference(p) for p in sources]
        report['dependencies_after'] = [reference(p) for p in deps]
        if report['production_after'] != before or report['inputs_after'] != inputs or report['dependencies_after'] != dependency_inputs:
            raise RuntimeError('a checked input changed')
        report.update(all_pass=True, production_stubs=False,
                      cases=sum(row.get('cases') or 1 for row in report['stages']),
                      assertions=sum(row['assertions'] for row in report['stages']))
    except Exception as e:
        report['error'] = dict(type=type(e).__name__, message=str(e))
    result_path = out / 'SUMMARY.json'
    result_path.write_text(json.dumps(report, indent=2, sort_keys=True) + '\n')
    print(json.dumps(dict(all_pass=report['all_pass'], cases=report.get('cases'),
                         assertions=report.get('assertions'), error=report.get('error'),
                         summary=reference(result_path))))
    return 0 if report['all_pass'] else 1

if __name__ == '__main__':
    raise SystemExit(main())
