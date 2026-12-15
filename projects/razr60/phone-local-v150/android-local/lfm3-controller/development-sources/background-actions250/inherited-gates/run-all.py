#!/usr/bin/env python3
"""Run inherited HOST fixtures against one already compiled product; no phone."""
import concurrent.futures
import hashlib
import json
from pathlib import Path
import subprocess
import sys
sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent

def ref(path):
    raw = path.read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())

def main():
    preparation = json.loads((HERE / 'PREPARATION.json').read_bytes())
    for row in preparation['files']:
        got = ref(HERE / row['name'])
        assert got['bytes'] == row['bytes'] and got['sha256'] == row['sha256']
    product = Path(preparation['product_path'])
    assert ref(product)['sha256'] == preparation['product_sha256']
    out = HERE / 'whole-product250-r1'
    out.mkdir(exist_ok=False)
    def one(name):
        runner = HERE / ('run-' + name + '250.py')
        result = subprocess.run([sys.executable, str(runner), '--jar', str(product), '--sha256',
            preparation['product_sha256'], '--output', str(out / name)], capture_output=True, timeout=300)
        (out / (name + '.stdout')).write_bytes(result.stdout)
        (out / (name + '.stderr')).write_bytes(result.stderr)
        path = out / name / 'RESULT.json'
        value = json.loads(path.read_bytes()) if path.is_file() else {}
        return dict(name=name, exit_code=result.returncode, passed=value.get('passed') is True,
            result=ref(path) if path.is_file() else None, stdout=ref(out / (name + '.stdout')),
            stderr=ref(out / (name + '.stderr')), runner=ref(runner), error=value.get('error'))
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as workers:
        rows = list(workers.map(one, ['history', 'mobi']))
    passed = all(row['passed'] and row['exit_code'] == 0 for row in rows)
    final = dict(schema='hepta250.mobile-history-mobi-whole-product-gates.v1', passed=passed,
        product=ref(product), preparation=ref(HERE / 'PREPARATION.json'), gates=rows,
        production_sources_compiled=0, production_classes_shadowed=False, phone_operations=0,
        model_executions=0, actual_business_success_claimed=False)
    (out / 'RESULT.json').write_text(json.dumps(final, ensure_ascii=False, indent=2, sort_keys=True) + '\n')
    print(json.dumps(dict(passed=passed, result=ref(out / 'RESULT.json'), gates=rows), ensure_ascii=False), flush=True)
    return 0 if passed else 1

if __name__ == '__main__':
    raise SystemExit(main())
