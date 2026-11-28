"""Exact proof-copy inverse and explicit fail-only ports for older fixtures.

The current production members always compile. No source or evidence consumed
by Android is rewritten, and no hash predicate is relaxed.
"""
import hashlib
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
DELTA_SHA256 = 'da64f44d68f2dd22e6adfafec34ae114c1160c0e57d3b1736bef4338da9c7173'
SERVICE = 'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java'
PURE = 'src/org/trillionnium/hepta/local/NativeXiaomiSearchInputObservation.java'
SUPPORT_ANCHORS = (
    '    private static boolean xiaomiHomeProof(',
    '    private static Map<String,Object> nativeHomeCaptureSummary(',
    '    private static void nativeHomePurposes(',
    '    private static boolean matchingHomePurposes(',
    '    private Map<String,Object> nativeHomePair(',
)
XIAOMI_ANCHORS = (
    '    private boolean xiaomiHomeOwner(',
    '    private Map<String,Object> nativeXiaomiHomePair(',
)
FAIL_PORTS = '''    // Explicit fail-only Xiaomi HOME IO boundary in older non-Xiaomi fixtures.
    // The dedicated Xiaomi HOME gate compiles both complete current methods.
    private boolean xiaomiHomeOwner(ObservationRequest request){return false;}
    private Map<String,Object> nativeXiaomiHomePair(ObservationRequest request,ObservationProduct product,Graph after,boolean publication){return null;}
'''

def sha(raw):
    return hashlib.sha256(raw).hexdigest()

def data():
    raw = (HERE/'production-stagea-delta.json').read_bytes()
    if sha(raw) != DELTA_SHA256:
        raise RuntimeError('exact reviewed StageA delta required')
    value = json.loads(raw)
    if value['schema'] != 'hepta.xiaomi-stagea-exact-production-delta.v1':
        raise RuntimeError('StageA delta schema changed')
    return value

def predecessor(raw, path):
    binary = isinstance(raw, bytes)
    text = raw.decode() if binary else raw
    row = next(x for x in data()['files'] if x['path'] == path)
    digest = sha(text.encode())
    if digest == row['predecessor_sha256']:
        return raw
    if digest != row['current_sha256'] or len(text.encode()) != row['current_bytes']:
        raise RuntimeError('unknown complete StageA production source: '+path)
    for change in reversed(row['replacements']):
        if text.count(change['current']) != 1:
            raise RuntimeError('unique complete StageA source delta required')
        text = text.replace(change['current'], change['predecessor'], 1)
    if sha(text.encode()) != row['predecessor_sha256'] or len(text.encode()) != row['predecessor_bytes']:
        raise RuntimeError('complete frozen-78 predecessor not restored')
    return text.encode() if binary else text

def source_predecessor(raw):
    return predecessor(raw, SERVICE)

def pure_predecessor(raw):
    return predecessor(raw, PURE)

def require_member(anchor, raw):
    text = raw.decode() if isinstance(raw, bytes) else raw
    row = data()['service_members'][anchor]
    if text != row['current'] or sha(text.encode()) != row['current_sha256']:
        raise RuntimeError('complete current StageA member required: '+anchor)
    return row

def member_predecessor(anchor, raw):
    rows = data()['service_members']
    if anchor not in rows:
        return raw
    row = rows[anchor]
    if row['predecessor'] is None:
        raise RuntimeError('new StageA member has no historical body: '+anchor)
    binary = isinstance(raw, bytes)
    text = raw.decode() if binary else raw
    if text == row['predecessor'] and sha(text.encode()) == row['predecessor_sha256']:
        return raw
    require_member(anchor, raw)
    if sha(row['predecessor'].encode()) != row['predecessor_sha256']:
        raise RuntimeError('StageA predecessor member changed')
    return row['predecessor'].encode() if binary else row['predecessor']

def fixture_support():
    rows = data()['service_members']
    members = []
    for anchor in SUPPORT_ANCHORS:
        text = rows[anchor]['current']
        require_member(anchor, text)
        members.append(text)
    return '\n'.join(members)+'\n'+FAIL_PORTS

def history_helper_predecessor(raw):
    """Exact four-line current helper delta; imported/executed helper stays current."""
    if not isinstance(raw, bytes):
        raise RuntimeError("exact helper bytes required")
    old = "90c3fbb3550ee110dd9f939aecf65ebad210694fa128e9371f7076c6d2ad08d5"
    if sha(raw) == old:
        return raw
    if sha(raw) != "480126cc714b3dd0f60c826143854a356ecce6b1e8a531f08de26a4948a37df9":
        raise RuntimeError("unknown complete history helper source")
    text = raw.decode()
    for current, previous in [('import hashlib\nimport runpy\nfrom pathlib import Path\n', 'import hashlib\n'), ('    if hashlib.sha256(raw).hexdigest() != PARENT_SHA:\n        raw = runpy.run_path(str(Path(__file__).resolve().parents[1] / "native-xiaomi-home-observation/protected_stagea.py"))["pure_predecessor"](raw)\n', '')]:
        if text.count(current) != 1:
            raise RuntimeError("unique history helper source delta required")
        text = text.replace(current, previous, 1)
    if sha(text.encode()) != old:
        raise RuntimeError("complete original history helper not restored")
    return text.encode()
