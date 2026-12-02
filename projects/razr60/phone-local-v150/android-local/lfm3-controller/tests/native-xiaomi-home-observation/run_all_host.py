#!/usr/bin/env python3
"""One canonical Xiaomi HOME gate: full census, real Service IO and real pixel consumer."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import sys


def ref(path):
    raw = path.read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())


def main():
    ap = argparse.ArgumentParser()
    for key in ('source', 'output', 'java-home', 'json-jar'):
        ap.add_argument('--' + key, required=True, type=Path)
    a = ap.parse_args()
    source = a.source.resolve()
    out = a.output.absolute()
    out.mkdir(parents=True, exist_ok=False)
    report = dict(schema='hepta.xiaomi-home-combined-host.v1', all_pass=False, stages=[],
                  phone_operations=0, model_executed=False, business_completion_verified=False)
    try:
        for name, script in [('pure', 'run_host.py'), ('observer', 'run_observer_host.py'), ('phone_consumer', 'run_phone_host.py')]:
            cmd = [sys.executable, '-B', str(source / 'tests/native-xiaomi-home-observation' / script),
                   '--source', str(source), '--output', str(out / name),
                   '--java-home', str(a.java_home.resolve()), '--json-jar', str(a.json_jar.resolve())]
            if name == 'phone_consumer':
                cmd += ['--evidence-cases', str(out / 'observer' / 'CASES.json')]
            result = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False)
            stdout = out / (name + '.stdout'); stderr = out / (name + '.stderr')
            stdout.write_bytes(result.stdout); stderr.write_bytes(result.stderr)
            row = dict(name=name, argv=cmd, exit_code=result.returncode, stdout=ref(stdout), stderr=ref(stderr))
            report['stages'].append(row)
            if result.returncode != 0:
                raise RuntimeError(name + ' gate failed')
            path = out / name / 'RESULT.json'
            value = json.loads(path.read_text())
            if value['all_pass'] is not True or value['inputs_unchanged'] is not True or value['tools_unchanged'] is not True:
                raise RuntimeError(name + ' evidence incomplete')
            row.update(result=ref(path), cases=value['cases']['cases'], assertions=value['cases']['assertions'])
        report.update(all_pass=True, cases=sum(x['cases'] for x in report['stages']),
                      assertions=sum(x['assertions'] for x in report['stages']))
    except Exception as error:
        report['error'] = dict(type=type(error).__name__, message=str(error))
    path = out / 'RESULT.json'
    path.write_text(json.dumps(report, indent=2, sort_keys=True) + '\n')
    print(json.dumps(dict(all_pass=report['all_pass'], error=report.get('error'), result=ref(path))))
    return 0 if report['all_pass'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
