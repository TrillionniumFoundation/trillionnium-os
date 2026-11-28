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


def require_member(anchor, raw):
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
