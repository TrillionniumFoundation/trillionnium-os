"""Execute the actual runner's complete qualifier, preserving every older check."""
from pathlib import Path
import ast, hashlib, json

HERE = Path(__file__).resolve().parent
OLD = HERE.parent / 'hostfix-r3'
RELATIVE = 'tests/native-calendar-final-input/run_action_host.py'

def pin(raw):
    return dict(bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())

def qualifier(raw):
    tree = ast.parse(raw)
    body = [node for node in tree.body if isinstance(node, ast.FunctionDef)]
    body += [node for node in tree.body if isinstance(node, ast.Assign)
             and any(isinstance(t, ast.Name) and t.id == '_SOURCE094_FIXTURE_CHAINS' for t in node.targets)]
    namespace = dict(hashlib=hashlib, json=json, Path=Path, __name__='actual_qualifier_host_test')
    exec(compile(ast.Module(body=body, type_ignores=[]), '<actual-full-qualifier>', 'exec'), namespace)
    return namespace['source095_json_fixture_predecessor']

old_raw = (OLD / 'overlay' / RELATIVE).read_bytes()
new_raw = (HERE / 'overlay' / RELATIVE).read_bytes()
old = qualifier(old_raw)
new = qualifier(new_raw)
fixture = (OLD / 'overlay/tests/qualification-scope/prepare_fixture.py').read_bytes()
previous = (OLD / 'upstream/tests/qualification-scope/prepare_fixture.py').read_bytes()
cases=[]

def passed(name):
    cases.append(dict(name=name, passed=True))

try:
    old(fixture)
except ValueError as error:
    assert str(error) == 'exact current095 standard optional-boolean ABI'
    passed('original runner reproduces the actual184of185 failure')
else:
    raise AssertionError('original runner must reject current shared author')

historical, before_proof = old(previous)
assert pin(historical) == dict(bytes=77516, sha256='171f8e332e5e288a73b2035e2fa56092dae2a479b8a42c1069cd526cb83ec890')
passed('all original114 through093 whole-source guards execute')
current_result, current_proof = new(fixture)
assert current_result == historical
assert current_proof['original114_qualification'] == before_proof
assert current_proof['current_sha256'] == pin(fixture)['sha256']
assert current_proof['predecessor_sha256'] == pin(previous)['sha256']
assert current_proof['whole_inverse_and_roundtrip'] is True
assert current_proof['historical_fixture_executed'] is False
passed('candidate prefix executes complete original inverse chain')
assert new(previous) == (historical, before_proof)
passed('exact previous author retains original result and complete proof')

for name, tampered in [
    ('unknown byte append', fixture+b'\n'),
    ('unknown prefix', b'# unreviewed\n'+fixture),
    ('missing actual strictInt dependency', fixture.replace(b"        '    private static int strictInt(JSONObject value,String key)throws Exception{',\n", b'', 1)),
    ('missing actual parser import', fixture.replace(b'\\nimport org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery;', b'', 1)),
    ('unknown OCR type mutation', fixture.replace(b'PpOcrTinyBridge', b'PpOcrOtherBridge', 1)),
    ('same byte count unknown mutation', fixture.replace(b'import hashlib', b'import hashlic', 1)),
]:
    assert tampered != fixture, name
    try:
        new(tampered)
    except (ValueError, TypeError):
        passed(name+' rejected')
    else:
        raise AssertionError('unreviewed shared author accepted: '+name)

def literals(raw):
    found={}
    for node in ast.walk(ast.parse(raw)):
        if isinstance(node, ast.Assign) and len(node.targets)==1 and isinstance(node.targets[0], ast.Name) and node.targets[0].id in ('ocr_bridge_ports','ocr_service_ports'):
            assert node.targets[0].id not in found
            found[node.targets[0].id]=ast.literal_eval(node.value)
    assert set(found)=={'ocr_bridge_ports','ocr_service_ports'}
    return found

assert literals(fixture) == literals(previous)
passed('both actual current OCR literals remain byte identical')
manifest=json.loads((HERE/'CALENDAR-PATCH.json').read_bytes())
edit=manifest['changes'][0]['edits'][0]
assert new_raw.decode().replace(edit['after'],edit['before'],1).encode()==old_raw
passed('complete candidate runner reverses to original failing runner')
result=dict(schema='hepta.current118.calendar-host-qualification-regression.v1', passed=True,
            cases=len(cases), assertions='exact positive and negative whole-source checks',
            results=cases, original_runner=pin(old_raw), candidate_runner=pin(new_raw),
            actual_fixture=pin(fixture), qualifier_result=pin(current_result), complete_proof=current_proof,
            current_Java_fixture_executed=False, phone_operations=0, full185_pass_claimed=False)
(HERE/'QUALIFIER-REGRESSION.json').write_text(json.dumps(result,sort_keys=True,indent=2)+'\n')
print(json.dumps(dict(passed=True,cases=len(cases),candidate=pin(new_raw))))
