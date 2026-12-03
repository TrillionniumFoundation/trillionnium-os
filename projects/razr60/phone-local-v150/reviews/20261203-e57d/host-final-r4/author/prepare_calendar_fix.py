"""Exact qualification-only prefix for the current118 shared fixture author."""
from pathlib import Path
import ast, hashlib, json

HERE = Path(__file__).resolve().parent
OLD = HERE.parent / 'hostfix-r3'
RELATIVE = 'tests/native-calendar-final-input/run_action_host.py'

def need(value, message):
    if not value:
        raise RuntimeError(message)

def pin(raw):
    return dict(bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())

original = (OLD / 'overlay' / RELATIVE).read_bytes()
previous_fixture = (OLD / 'upstream/tests/qualification-scope/prepare_fixture.py').read_bytes()
actual_fixture = (OLD / 'overlay/tests/qualification-scope/prepare_fixture.py').read_bytes()
need(pin(previous_fixture) == dict(bytes=82730, sha256='3dc01204787f0968d24c9a6b81c84e29626a8fbfc1384466438a3978631398ae'), 'exact previous whole shared fixture')
need(pin(actual_fixture) == dict(bytes=82899, sha256='a7b33579dab472fd1dc3a068252fb2086a5b6f79ee5704a2ed5d91ed47c55b5b'), 'exact current whole shared fixture')
seams = [
    ('# Copy all three complete production methods verbatim;', '# Copy all four complete production methods verbatim;'),
    ("        '    private static long strictLong(JSONObject value,String key)throws Exception{',", "        '    private static int strictInt(JSONObject value,String key)throws Exception{',\n        '    private static long strictLong(JSONObject value,String key)throws Exception{',"),
    ("'import org.json.JSONObject;\\nimport java.io.IOException;',1)", "'import org.json.JSONObject;\\nimport java.io.IOException;\\nimport org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery;',1)"),
]
inverse = actual_fixture
for before, after in reversed(seams):
    before, after = before.encode(), after.encode()
    need(inverse.count(after) == 1, 'unique complete shared fixture inverse seam')
    inverse = inverse.replace(after, before, 1)
need(inverse == previous_fixture, 'whole previous shared fixture restored')
forward = previous_fixture
for before, after in seams:
    before, after = before.encode(), after.encode()
    need(forward.count(before) == 1, 'unique complete shared fixture forward seam')
    forward = forward.replace(before, after, 1)
need(forward == actual_fixture, 'complete shared fixture roundtrip')

anchor = 'def source095_json_fixture_predecessor(raw):\n'
prefix = '''    if type(raw)is bytes and (len(raw),sha(raw))==(82899,"a7b33579dab472fd1dc3a068252fb2086a5b6f79ee5704a2ed5d91ed47c55b5b"):
        # Qualification copy only. The actual current raw author still supplies
        # both unchanged OCR literals below; no historical fixture is executed.
        seams=SEAMS_LITERAL
        prior=raw
        for before,after in reversed(seams):
            before,after=before.encode(),after.encode()
            need(prior.count(after)==1,"one complete current118 fixture inverse seam")
            prior=prior.replace(after,before,1)
        need((len(prior),sha(prior))==(82730,"3dc01204787f0968d24c9a6b81c84e29626a8fbfc1384466438a3978631398ae"),
             "complete prior114 shared fixture author restored")
        forward=prior
        for before,after in seams:
            before,after=before.encode(),after.encode()
            need(forward.count(before)==1,"one complete current118 fixture forward seam")
            forward=forward.replace(before,after,1)
        need(forward==raw,"whole current118 fixture inverse and forward roundtrip")
        result,old=source095_json_fixture_predecessor(prior)
        return result,dict(schema="hepta.current118.calendar-OCR-fixture-dependency-proof.v1",
            current_bytes=len(raw),current_sha256=sha(raw),predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
            exact_host_author_splices=3,whole_inverse_and_roundtrip=True,
            actual_current_OCR_literals_extracted=True,historical_fixture_executed=False,
            production_changed=False,original114_qualification=old)
'''.replace('SEAMS_LITERAL', repr(seams))
raw = original.decode()
need(raw.count(anchor) == 1, 'one exact existing qualifier declaration')
candidate = raw.replace(anchor, anchor + prefix, 1).encode()
need(candidate.decode().count(anchor + prefix) == 1 and candidate.decode().replace(anchor + prefix, anchor, 1).encode() == original, 'whole original runner inverse')
ast.parse(candidate)
target = HERE / 'overlay' / RELATIVE
target.parent.mkdir(parents=True, exist_ok=True)
target.write_bytes(candidate)
record = dict(path=RELATIVE, original=pin(original), candidate=pin(candidate),
              edits=[dict(before=anchor, after=anchor+prefix, count=1)],
              whole_original_restored=True, no_production_changes=True,
              reason='Exact complete current118 shared author inverse to the already reviewed114 author; every older inverse, unchanged OCR literal, real current extraction, and original final-input assertion is retained.')
(HERE / 'CALENDAR-PATCH.json').write_text(json.dumps(dict(schema='hepta.current118.calendar-host-qualification-patch.v1', changes=[record], actual_shared_fixture=pin(actual_fixture), previous_shared_fixture=pin(previous_fixture), phone_operations=0), sort_keys=True, indent=2)+'\n')
print(json.dumps(dict(candidate=pin(candidate), path=str(target), original=pin(original))))
