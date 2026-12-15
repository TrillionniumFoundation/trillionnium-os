#!/usr/bin/env python3
"""Publish only the five HOST wrapper count corrections; preserve the frozen bundle."""
import ast
import difflib
import hashlib
import importlib.util
import json
import os
import sys
from pathlib import Path

sys.dont_write_bytecode = True
ROOT = Path('/home/qq/hepta-2817368e-business249-r1')
OUT = Path('/home/qq/hepta-2817368e-business249-wrappers-r2')
PREP = Path('/home/qq/hepta-2817368e-business249-preparation-r1')
PUBLISHER_SHA = 'fdd4fda41675c36cf8ea2219080cd9281c64fe44efc7adbf8e3ece7b3528bd15'
OLD_PINS = {
    'notally': (32182, 'd3d48277580a05c9c09964206f198db41506939fdc2f578eb4e055c80e5ad4e7'),
    'calculator': (31185, '3dd1211221dae2a3b411587a99ce99c28126164bb1f8a0c1cf832727b0255790'),
    'ctrip': (31058, '9530055e4d647e42ae573a87df594ff2495ee423194d02d4d2601bd0f1f18e03'),
    'shopping': (31053, 'dadec08baac4c42839ee1d7e33c21810b19f3017107040b0741baf235ea8b554'),
    'smoke': (32389, 'e3e6f3751840df20e223f3afdb71c2697d6817b35ed5748a35451e1fa476e90b'),
}

def ref(path):
    path = Path(path)
    raw = path.read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())

def save(path, raw):
    with path.open('xb') as f:
        f.write(raw)
        f.flush()
        os.fsync(f.fileno())
    return ref(path)

def encoded(value):
    return (json.dumps(value, ensure_ascii=False, indent=2, sort_keys=True) + '\n').encode()

def once(source, before, after):
    assert source.count(before) == 1, (before, source.count(before))
    return source.replace(before, after, 1)

def imported(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module

assert not OUT.exists(), 'revision output must be new'
old_result = json.loads((ROOT / 'RESULT.json').read_bytes())
assert ref(ROOT / 'RESULT.json')['sha256'] == 'b1d0550d8a8a8a4139e4d72685ff55e26af7881e62ae9c50afa8b57328985bc2'
manifest = json.loads((ROOT / 'SOURCE-MANIFEST.json').read_bytes())
assert len(manifest['sources']) == 17
assert ref(ROOT / 'SOURCE-MANIFEST.json')['sha256'] == '5b93f151d956a8ca95050712a562075093b55a4e88a861bece7b2b1ad75bd53a'
for name, pin in manifest['sources'].items():
    row = ref(ROOT / 'source' / name)
    assert {k: v for k, v in row.items() if k != 'path'} == pin
smokes = json.loads((ROOT / 'SMOKE-INDEX.json').read_bytes())['cases']
assert len(smokes) == 54 and all(x['status'] == 'NOT_RUN' for x in smokes)
plans = {Path(x['path']).name.split('-')[0].lower(): x for x in old_result['plans']}
frozen_paths = sorted({ROOT / 'RESULT.json', ROOT / 'SOURCE-MANIFEST.json', ROOT / 'SMOKE-INDEX.json',
    *[ROOT / 'source' / name for name in manifest['sources']],
    *[Path(x['path']) for x in old_result['plans']],
    *[Path(x['plan']['path']) for x in smokes],
    *[ROOT / (name + '249_batch.py') for name in OLD_PINS]})
before = [ref(p) for p in frozen_paths]
original = (PREP / 'publish249.py').read_text()
assert hashlib.sha256(original.encode()).hexdigest() == PUBLISHER_SHA

# This is also the canonical publisher's actual generation and checking code.
helpers = '''
def sources17(source):
 return once(once(source,"len(manifest['sources']) == 16","len(manifest['sources']) == 17"),
             'exact 16-source manifest required','exact 17-source manifest required')
def check_wrapper_load_bound_plan(wrapper,plan_ref):
 import importlib.util
 spec=importlib.util.spec_from_file_location('host_wrapper_check_'+wrapper.stem,wrapper)
 module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
 raw=Path(plan_ref['path']).read_bytes();assert ref(plan_ref['path'])==plan_ref
 result=module.load_bound_plan(Path(plan_ref['path']),plan_ref['sha256'])
 assert result==json.loads(raw)
 return dict(wrapper=ref(wrapper),plan=plan_ref,passed=True,entry='load_bound_plan',phone_operations=0,model_executions=0)
'''
canonical = once(original, '\nfor row in PINS.values():', helpers + '\nfor row in PINS.values():')
assert canonical.count("fresh=assignments(normal,{'ROOT'") == 2
canonical = canonical.replace("fresh=assignments(normal,{'ROOT'", "fresh=assignments(sources17(normal),{'ROOT'")
assert canonical.count("functional(ast.parse(normal),('ROOT','PIN_DATA'))") == 2
canonical = canonical.replace("functional(ast.parse(normal),('ROOT','PIN_DATA'))", "functional(ast.parse(sources17(normal)),('ROOT','PIN_DATA'))")
canonical = once(canonical, 'wrappers=[]\n', 'wrappers=[];wrapper_load_bound_plan_checks=[]\n')
canonical = once(canonical,
    " plan_ref=next(row for row in plans if row['path'].endswith(label+'-PLAN.json'))\n",
    " plan_ref=next(row for row in plans if row['path'].endswith(label+'-PLAN.json'))\n wrapper_load_bound_plan_checks.append(check_wrapper_load_bound_plan(p,plan_ref))\n")
canonical = once(canonical,
    "wrappers.append(publish(ROOT/'smoke249_batch.py',fresh.encode()))\n",
    "wrappers.append(publish(ROOT/'smoke249_batch.py',fresh.encode()))\nfor row in smokes:wrapper_load_bound_plan_checks.append(check_wrapper_load_bound_plan(ROOT/'smoke249_batch.py',row['plan']))\nassert len(wrapper_load_bound_plan_checks)==58\n")
canonical = once(canonical, ' plans=plans,wrappers=wrappers,smoke_index=smoke_index,host_checks=host_checks,',
    ' plans=plans,wrappers=wrappers,smoke_index=smoke_index,host_checks=host_checks,wrapper_load_bound_plan_checks=wrapper_load_bound_plan_checks,')
ast.parse(canonical)
namespace = dict(once=once, ref=ref, Path=Path, json=json)
helper_nodes = [n for n in ast.parse(canonical).body if isinstance(n, ast.FunctionDef) and n.name in {'sources17', 'check_wrapper_load_bound_plan'}]
assert len(helper_nodes) == 2
exec(compile(ast.Module(body=helper_nodes, type_ignores=[]), str(PREP / 'publish249-r2.py'), 'exec'), namespace)
OUT.mkdir()
canonical_ref = save(PREP / 'publish249-r2.py', canonical.encode())
canonical_diff = save(OUT / 'canonical-publisher.patch', ''.join(difflib.unified_diff(original.splitlines(True), canonical.splitlines(True), fromfile='publish249.py', tofile='publish249-r2.py')).encode())
changes, checks, baseline = [], [], []
for name, (size, digest) in OLD_PINS.items():
    path = ROOT / (name + '249_batch.py')
    old = path.read_bytes()
    assert len(old) == size and hashlib.sha256(old).hexdigest() == digest
    fresh = namespace['sources17'](old.decode())
    restored = fresh.replace("len(manifest['sources']) == 17", "len(manifest['sources']) == 16", 1).replace('exact 17-source manifest required', 'exact 16-source manifest required', 1)
    assert restored.encode() == old, 'only exact count and message changes are allowed'
    new = OUT / path.name
    new_ref = save(new, fresh.encode())
    selected = [x['plan'] for x in smokes] if name == 'smoke' else [plans[name]]
    old_module = imported(path, 'old_wrapper_' + name)
    try:
        old_module.load_bound_plan(Path(selected[0]['path']), selected[0]['sha256'])
    except Exception as exc:
        assert str(exc) == 'exact 16-source manifest required', str(exc)
        baseline.append(dict(wrapper=ref(path), failed_at='load_bound_plan', reason=str(exc), phone_operations=0))
    else:
        raise AssertionError('baseline unexpectedly accepted17')
    for plan in selected:
        checks.append(namespace['check_wrapper_load_bound_plan'](new, plan))
    changes.append(dict(original=ref(path), current=new_ref, exact_two_literal_changes_only=True))
assert len(checks) == 58 and len(baseline) == 5
after = [ref(p) for p in frozen_paths]
assert before == after, 'frozen bundle changed'
result = dict(schema='hepta249.wrapper17-revision.v1', passed=True, wrappers=changes,
    original_publication=ref(ROOT / 'RESULT.json'), source_manifest=ref(ROOT / 'SOURCE-MANIFEST.json'),
    canonical_original=ref(PREP / 'publish249.py'), canonical_revision=canonical_ref, canonical_patch=canonical_diff,
    canonical_helpers_executed=True, canonical_full_publication_rerun=False, original_baseline_rejections=baseline,
    load_bound_plan_checks=checks, checked_plan_count=58, frozen_files_unchanged=before,
    phone_operations=0, model_executions=0, controller_sessions_created=0, original_phone_business_not_started=True,
    business_success_claimed=False, producer=ref(Path(__file__).resolve()))
saved = save(OUT / 'RESULT.json', encoded(result))
print(json.dumps(dict(passed=True, result=saved, wrappers=changes, canonical_revision=canonical_ref,
    checked_plan_count=58, frozen_files_unchanged=len(before), phone_operations=0), ensure_ascii=False))
