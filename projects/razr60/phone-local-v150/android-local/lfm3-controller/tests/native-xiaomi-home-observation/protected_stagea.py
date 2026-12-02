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

def ordinary_member_predecessor(anchor, raw):
    """Only the three complete reviewed members; original qualification stays fixed."""
    names = {
        '    private boolean xiaomiHomeOwner(': 'complete_home_owner',
        '    private Map<String,Object> nativeXiaomiHomePair(': 'complete_home_pair',
        '    private boolean historicalHomePublication(': 'complete_home_publication',
    }
    if anchor not in names:
        return raw
    text = raw.decode() if isinstance(raw, bytes) else raw
    row = data()['service_members'][anchor]
    if text == row['current'] and sha(text.encode()) == row['current_sha256']:
        return raw
    folder = HERE.parent/'native-xiaomi-home-ordinary-read'
    helper, delta = folder/'legacy_ordinary_home.py', folder/'source-splices.json'
    if sha(helper.read_bytes()) != '548caed1aa525c60824143cdeb58512c1299ba77ac0a315b16ae76805276d660' or sha(delta.read_bytes()) != 'f72f1fc27d942e0013a3c17017ba6837b744bea6362f8d9ddf3b12195bdc1b1c':
        raise RuntimeError('exact ordinary HOME proof sources required')
    # Qualify the complete real Service before recognizing any isolated member.
    import runpy
    current = (HERE.parents[1]/SERVICE).read_bytes()
    qualified = current
    root = HERE.parent
    if sha(current) == '2029cc64222d6cc31598d5069a4defa18e0967166105a779cc0acf21e5dcb2b3':
        bootstrap087=root/'source087-qualification'
        paths=[bootstrap087/n for n in ('bootstrap_app_sources.py','bootstrap-app-splices.json')]
        if any(sha(p.read_bytes())!=pin for p,pin in zip(paths,('f5797ca7e16c81400c526c56f1238c51ce9bf4a08d646de95bf4b3158be3a269','2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437'))):
            raise RuntimeError('fixed complete bootstrap087 member qualification required')
        previous=runpy.run_path(str(paths[0]))['predecessor'](current,SERVICE)
        member=runpy.run_path(str(root/'observation-diagnostics/run_host.py'))['body']
        actual_member=member(current.decode(),anchor)
        if text!=actual_member or current.count(actual_member.encode())!=1 or member(previous.decode(),anchor)!=actual_member:
            raise RuntimeError('unchanged complete HOME member across bootstrap087 qualification required')
        current=previous;qualified=previous
    if sha(current) == 'e282efddcbfe891843ef602d1d4525349e9b0fd0af19a223a4033bb7977cdecc':
        observation086 = root/'source086-observation-qualification'
        if sha((observation086/'predecessor.py').read_bytes()) != '5f20af26dbfb70111f8faf4b2cba0141f2227515c3d0b0e1fff21e709caadc0f' or sha((observation086/'source-splices.json').read_bytes()) != 'b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60':
            raise RuntimeError('fixed complete observation086 member qualification required')
        previous, _ = runpy.run_path(str(observation086/'predecessor.py'))['predecessor'](current)
        member = runpy.run_path(str(root/'observation-diagnostics/run_host.py'))['body']
        actual_member, previous_member = member(current.decode(),anchor),member(previous.decode(),anchor)
        if text not in (actual_member,previous_member) or current.count(actual_member.encode()) != 1:
            raise RuntimeError('exact complete observation086 or its qualified member required')
        text=previous_member;current=previous;qualified=previous
    # Whole current85 -> actual84 proof, then the original complete inverse chain.
    # Only this qualification copy changes; every producer is compiled from current.
    if sha(current) == '2ce7bd71ea9705a511a92ae317d30159232067208353dfdc3d66360bacc8c2aa':
        source085 = root/'source085-qualification'
        if sha((source085/'predecessor.py').read_bytes()) != '13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b' or sha((source085/'source-splices.json').read_bytes()) != '9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277':
            raise RuntimeError('exact complete 085 member proof inputs required')
        qualified, _ = runpy.run_path(str(source085/'predecessor.py'))['predecessor'](current, 'HeptaAccessibilityService')
        member = runpy.run_path(str(root/'observation-diagnostics/run_host.py'))['body']
        actual_member, prior_member = member(current.decode(),anchor), member(qualified.decode(),anchor)
        if text not in (actual_member,prior_member) or current.count(actual_member.encode()) != 1:
            raise RuntimeError('only exact current85 or its whole-qualified predecessor member allowed')
        text = prior_member
        current = qualified
    source083 = root/'source083-qualification'
    if sha((source083/'predecessor.py').read_bytes()) != '28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d' or sha((source083/'source-splices.json').read_bytes()) != '10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61':
        raise RuntimeError('exact complete 083 source proof inputs required')
    expected = json.loads((source083/'source-splices.json').read_bytes())['groups']['HeptaAccessibilityService']['current']
    if len(qualified)==expected['bytes'] and sha(qualified)==expected['sha256']:
        qualified, _ = runpy.run_path(str(source083/'predecessor.py'))['predecessor'](qualified,'HeptaAccessibilityService')
    if sha(qualified) == '6b49cc3109a4f38ee8eaa0d7214e79612de5cf6e12f4294f840d5cb350f6474c':
        diagnostic = root/'native-xiaomi-initial-census-diagnostics'
        if sha((diagnostic/'legacy_initial_census.py').read_bytes()) != '1aa4332e2e1fe99f97c3760161f5fe0a1ab6c45b1cf69feaa4a38f89f4420f63' or sha((diagnostic/'source-splices.json').read_bytes()) != 'a670eed6a5f4e818eff9b15d9bf76cf625af1bcf1e0e69cea477c4ab1249ff6e':
            raise RuntimeError('exact initial diagnostic source proof inputs required')
        qualified = runpy.run_path(str(diagnostic/'legacy_initial_census.py'))['predecessor'](
            qualified.decode(), filename='HeptaAccessibilityService.java',
            expected_source_sha256='6b49cc3109a4f38ee8eaa0d7214e79612de5cf6e12f4294f840d5cb350f6474c',
            expected_predecessor_sha256='d83a1d29a01b0e992b63980fe33bda818f9f4145794a620c08413d1fbcf830b2').encode()
    if sha(qualified) == 'd83a1d29a01b0e992b63980fe33bda818f9f4145794a620c08413d1fbcf830b2':
        notes = root/'source082-qualification'
        if sha((notes/'predecessor.py').read_bytes()) != '1932fd1f2b7c04bfe3953329cc63de60be4d4066bdc7d577e522b2695f535a87' or sha((notes/'source-splices.json').read_bytes()) != 'ed2c80ec9582a3a3821315dc878e40399f37710a8232b598a9849452c0cc7917':
            raise RuntimeError('exact Notes source proof inputs required')
        qualified, _ = runpy.run_path(str(notes/'predecessor.py'))['predecessor'](qualified, 'HeptaAccessibilityService')
    previous = runpy.run_path(str(helper))['predecessor'](qualified)
    change = next(x for x in json.loads(delta.read_bytes())['splices'] if x['name'] == names[anchor])
    before, after = change['before'].removesuffix('\n'), change['after'].removesuffix('\n')
    if text != after or current.count(after.encode()) != 1 or previous.count(before.encode()) != 1:
        raise RuntimeError('complete current ordinary HOME member required: '+anchor)
    if before != row['current'] or sha(before.encode()) != row['current_sha256']:
        raise RuntimeError('original StageA member qualification not restored')
    return before.encode() if isinstance(raw, bytes) else before

def require_member(anchor, raw):
    raw = ordinary_member_predecessor(anchor, raw)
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
