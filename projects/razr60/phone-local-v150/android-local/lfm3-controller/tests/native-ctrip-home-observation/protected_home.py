"""Exact HOME delta on proof copies only; current Java is always compiled.

The whole-source inverse preserves every byte outside the declared HOME hunks.
Callers still apply their original complete predecessor hash checks afterward.
It supplies no runtime authority and is never loaded by the phone application.
"""
import hashlib
import json
import runpy
from pathlib import Path

HERE = Path(__file__).resolve().parent
DELTA_SHA256 = '9279422f68ab11cb769ea518f060ab873a0155dd5b6e98f2c89e68d4b0db5541'
FORM_DELTA_SHA256 = '710855674bb7058740a55544aa087250e91b0edb3c83bbf98f64d1aca07f34bc'
HOME_ANCHOR = '    private Map<String,Object> nativeCtripHomePair('
PORT = '''    // Explicit fail-only HOME port for the original non-HOME scheduling fixtures.
    // The dedicated HOME gate compiles the complete current helper instead.
    private Map<String,Object> nativeCtripHomePair(ObservationRequest request,ObservationProduct product,Graph after,boolean publication){return null;}
'''


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def data():
    raw = (HERE / 'production-home-delta.json').read_bytes()
    if sha(raw) != DELTA_SHA256:
        raise RuntimeError('exact reviewed HOME delta bytes required')
    value = json.loads(raw)
    if value['schema'] != 'hepta.ctrip-home-production-delta.v1':
        raise RuntimeError('HOME delta schema changed')
    return value


def source_predecessor(raw):
    """Reverse this exact delta, leaving independent later deltas for their gates."""
    raw = _stagea()["source_predecessor"](raw)
    text = raw.decode() if isinstance(raw, bytes) else raw
    for row in data()['source_hunks']:
        for side in ('current', 'prior'):
            if sha(row[side].encode()) != row[side + '_sha256']:
                raise RuntimeError('HOME source delta member changed')
        if text.count(row['current']) != 1:
            raise RuntimeError('unique current HOME source hunk required')
        text = text.replace(row['current'], row['prior'], 1)
    return text.encode() if isinstance(raw, bytes) else text


def member085_predecessor(anchor, raw, whole_source=None):
    """Only a member of the exact complete 085 Service may use its old proof copy."""
    binary = isinstance(raw, bytes)
    text = raw.decode() if binary else raw
    original = data()['methods'][anchor]
    if text == original['current'] and sha(text.encode()) == original['current_sha256']:
        return raw, None
    if anchor != HOME_ANCHOR:
        return raw, None
    root = HERE.parents[1]
    current = (root / 'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java').read_bytes() if whole_source is None else whole_source
    current = current.encode() if isinstance(current, str) else current
    bootstrap087_proof=None
    if isinstance(current,bytes) and sha(current)=='2029cc64222d6cc31598d5069a4defa18e0967166105a779cc0acf21e5dcb2b3':
        paths087=[root/'tests/source087-qualification'/n for n in ('bootstrap_app_sources.py','bootstrap-app-splices.json')]
        if any(sha(p.read_bytes())!=pin for p,pin in zip(paths087,('f5797ca7e16c81400c526c56f1238c51ce9bf4a08d646de95bf4b3158be3a269','2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437'))):
            raise RuntimeError('fixed complete bootstrap087 HOME member qualification required')
        complete=current
        current=runpy.run_path(str(paths087[0]))['predecessor'](complete,'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java')
        body=runpy.run_path(str(root/'tests/observation-diagnostics/run_host.py'))['body']
        if body(complete.decode(),anchor)!=text or body(current.decode(),anchor)!=text:
            raise RuntimeError('unchanged complete HOME member across bootstrap087 qualification required')
        bootstrap087_proof=dict(inputs=[dict(path=str(p),bytes=p.stat().st_size,sha256=sha(p.read_bytes())) for p in paths087],
            current_bytes=len(complete),current_sha256=sha(complete),predecessor_bytes=len(current),predecessor_sha256=sha(current),proof_copy_only=True)
    observation086_proof=None
    observation086_inputs=[]
    if isinstance(current,bytes) and sha(current)=='e282efddcbfe891843ef602d1d4525349e9b0fd0af19a223a4033bb7977cdecc':
        q=root/'tests/source086-observation-qualification'
        observation086_inputs=[q/'predecessor.py',q/'source-splices.json']
        if any(sha(p.read_bytes())!=pin for p,pin in zip(observation086_inputs,('5f20af26dbfb70111f8faf4b2cba0141f2227515c3d0b0e1fff21e709caadc0f','b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60'))):
            raise RuntimeError('fixed observation086 HOME member qualification required')
        complete=current
        current,observation086_proof=runpy.run_path(str(observation086_inputs[0]))['predecessor'](complete)
        body=runpy.run_path(str(root/'tests/observation-diagnostics/run_host.py'))['body']
        if body(complete.decode(),anchor)!=text or body(current.decode(),anchor)!=text:
            raise RuntimeError('unchanged complete HOME member across observation086 qualification required')
    if not isinstance(current, bytes) or len(current) != 946567 or sha(current) != '2ce7bd71ea9705a511a92ae317d30159232067208353dfdc3d66360bacc8c2aa':
        raise RuntimeError('exact complete current085 Service required for HOME member')
    folder = root / 'tests/source085-qualification'
    paths = [folder / name for name in ('predecessor.py', 'source-splices.json')]
    pins = ('13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b',
            '9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277')
    if any(sha(path.read_bytes()) != pin for path, pin in zip(paths, pins)):
        raise RuntimeError('exact complete 085 HOME source qualification required')
    previous, proof = runpy.run_path(str(paths[0]))['predecessor'](current, 'HeptaAccessibilityService')
    body = runpy.run_path(str(root / 'tests/observation-diagnostics/run_host.py'))['body']
    actual = body(current.decode(), anchor)
    qualified = body(previous.decode(), anchor)
    if text != actual or current.count(actual.encode()) != 1:
        raise RuntimeError('complete actual085 HOME member required')
    return (qualified.encode() if binary else qualified), dict(
        inputs=[dict(path=str(path),bytes=path.stat().st_size,sha256=sha(path.read_bytes())) for path in paths],
        inverse=proof, bootstrap087_qualification=bootstrap087_proof, observation086_qualification=observation086_proof,
        observation086_inputs=[dict(path=str(p),bytes=p.stat().st_size,sha256=sha(p.read_bytes())) for p in observation086_inputs],
        actual_member_sha256=sha(actual.encode()),
        proof_member_sha256=sha(qualified.encode()),
        proof_copy_only=True, actual_current_member_not_replaced=True)


def require_member(anchor, raw):
    raw, _ = member085_predecessor(anchor, raw)
    raw = _stagea()["member_predecessor"](anchor, raw)
    text = raw.decode() if isinstance(raw, bytes) else raw
    row = data()['methods'][anchor]
    if text != row['current'] or sha(text.encode()) != row['current_sha256']:
        raise RuntimeError('complete current HOME production member changed: ' + anchor)
    return row


def body_predecessor(anchor, raw):
    if anchor not in data()['methods']:
        return raw
    row = require_member(anchor, raw)
    if row['prior'] is None or sha(row['prior'].encode()) != row['prior_sha256']:
        raise RuntimeError('this HOME member has no historical body')
    return row['prior'].encode() if isinstance(raw, bytes) else row['prior']


def form_predecessor(raw):
    binary = isinstance(raw, bytes)
    text = raw.decode() if binary else raw
    value = (HERE / 'form-class-delta.json').read_bytes()
    if sha(value) != FORM_DELTA_SHA256:
        raise RuntimeError('exact HOME form-class delta required')
    delta = json.loads(value)
    if sha(text.encode()) != delta['current_sha256']:
        raise RuntimeError('complete current form class required')
    for row in delta['source_hunks']:
        if any(sha(row[k].encode()) != row[k + '_sha256'] for k in ('current', 'prior')):
            raise RuntimeError('form delta member changed')
        if text.count(row['current']) != 1:
            raise RuntimeError('unique complete form delta hunk required')
        text = text.replace(row['current'], row['prior'], 1)
    if sha(text.encode()) != delta['base_sha256']:
        raise RuntimeError('exact complete pre-HOME form class required')
    return text.encode() if binary else text


def _stagea():
    return runpy.run_path(str(HERE.parent / "native-xiaomi-home-observation/protected_stagea.py"))


PORT += _stagea()["fixture_support"]()
