"""Explicit refusing compiler boundaries for old pure grammars and manual client gates."""
from pathlib import Path
import hashlib,json,importlib.util

def add(source, files):
    source=Path(source)
    files=list(files)
    names=[Path(p).name for p in files]
    if any(n in names for n in ('NativeSearchSession.java','NativeSearchPlanning.java','NativeSearchDecision.java')):
        raise RuntimeError('Old pure boundary cannot replace or duplicate actual typed search inputs')
    base=source/'tests/native-app/legacy-boundary'
    files += [source/'src/org/trillionnium/hepta/local/NativeSearchDecision.java',
              base/'NativeSearchSession.java',base/'NativeSearchPlanning.java']
    modal_grammar='DecisionGrammar.java' in names
    if 'NativeAppEvidence.java' not in names:
        if modal_grammar and 'NativeAppDomain.java' in names:
            raise RuntimeError('Old pure boundary requires one complete evidence/domain type set')
        files.append(base/'search-pure/NativeAppEvidence.java')
        if modal_grammar:
            files.append(base/'search-pure/NativeAppDomain.java')
        if 'WindowOwnership.java' not in names:
            files.append(source/'src/org/trillionnium/hepta/background/WindowOwnership.java')
    elif modal_grammar and 'NativeAppDomain.java' not in names:
        raise RuntimeError('Existing evidence requires its complete actual modal domain; no replacement allowed')
    return add_auto_boundary(source, files)


def add_auto_boundary(source, files):
    """Explicit old-domain ABI only; never constructs automatic authority."""
    source=Path(source).resolve()
    files=list(files)
    paths=[Path(p).resolve() for p in files]
    # The actual119 pure Domain/Snapshot classes now name this real pure
    # protocol. Compile its complete source; the refusing Session is unchanged.
    actual_native={source/'src/org/trillionnium/hepta/local'/name for name in
                   ('NativeAppDomain.java','NativeActionSnapshotCheck.java')}
    if any(p in actual_native for p in paths):
        dependency=source/'src/org/trillionnium/hepta/local/NativeXiaomiOrderPreviewProtocol.java'
        raw=dependency.read_bytes()
        if (len(raw),hashlib.sha256(raw).hexdigest())!=(26561,'e5e422a7d83d49fe139664e49e8c9abf79874ac2bc88ac6285f422224e42e319'):
            raise RuntimeError('whole actual119 pure order-preview dependency required')
        existing=[p for p in paths if p.name==dependency.name]
        if existing and existing!=[dependency]:
            raise RuntimeError('no replacement or duplicate order-preview compiler input')
        if not existing:files.append(dependency);paths.append(dependency)
    targets=[p for p in paths if p.name=='BackgroundTaskTarget.java']
    if not targets:
        return files
    if targets!=[source/'src/org/trillionnium/hepta/local/BackgroundTaskTarget.java']:
        raise RuntimeError('Only the complete actual target can use the refusing automatic boundary')
    boundary=source/'tests/native-app/legacy-boundary/BackgroundAutoTargetResolver.java'
    if hashlib.sha256(boundary.read_bytes()).hexdigest()!='4341eca0c3e5f4e81eee05e2a89f7bb1070475a59d5e5ff28c8c70016ec70e08':
        raise RuntimeError('The private all-throw automatic compiler boundary differs')
    existing=[p for p in paths if p.name=='BackgroundAutoTargetResolver.java']
    if existing and existing!=[boundary]:
        raise RuntimeError('Old pure boundary cannot replace or duplicate actual automatic inputs')
    return files if existing else files+[boundary]


def detail_scroll_session_predecessor(source, raw):
    """Qualification copy for the single immutable clock declaration.
    All original throwing constructors/methods are retained and compiled.
    """
    source=Path(source)
    if type(raw) is not bytes or (len(raw),hashlib.sha256(raw).hexdigest())!=(6796, '1f9093c6ccb48c16fb4f1ebca1584e500dd0ff3947c9e9a1107e9d8de0ac7ad7'):
        raise RuntimeError('Exact detail-scroll Session compiler boundary required')
    current=source/'src/org/trillionnium/hepta/local/NativeAppSession.java'
    complete=current.read_bytes();actual_complete=complete
    # Detached whole119-to118 proof only; compiler inputs retain actual119.
    if (len(complete),hashlib.sha256(complete).hexdigest())==(254970,'b834200c7c5c657195328be3ebec00765c8fc11b21a3d6bb0b790268b5ba1f1a'):
        import runpy
        origin=source/'tools/current114_provenance.py';origin_raw=origin.read_bytes()
        if (len(origin_raw),hashlib.sha256(origin_raw).hexdigest())!=(135778,'0104edc20ec12f5d44abe89bf63f207f8cbbf371e2f22678993a23a18bf86065'):
            raise RuntimeError('whole closed119 source qualification helper required')
        complete,proof=runpy.run_path(str(origin))['candidate119_predecessor'](complete,
                'src/org/trillionnium/hepta/local/NativeAppSession.java')
        if not proof['whole_inverse_verified'] or not proof['whole_roundtrip_verified'] or origin.read_bytes()!=origin_raw:
            raise RuntimeError('complete119 historical proof copy required')
    # Only this historical qualification copy is reversed. The actual current
    # production Session and all original refusing compiler methods remain intact.
    qualification,_=_source091(source)["maybe_predecessor"](complete,
        "src/org/trillionnium/hepta/local/NativeAppSession.java")
    helper085=source/'tests/source085-qualification/predecessor.py'
    data085=source/'tests/source085-qualification/source-splices.json'
    if hashlib.sha256(helper085.read_bytes()).hexdigest()!='13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b' or hashlib.sha256(data085.read_bytes()).hexdigest()!='9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277':
        raise RuntimeError('Exact reviewed 085 complete Session qualification inputs required')
    spec085=importlib.util.spec_from_file_location('_source085_session_qualification',helper085)
    module085=importlib.util.module_from_spec(spec085);spec085.loader.exec_module(module085)
    qualification,_=module085.predecessor(qualification,'NativeAppSession')
    helper=source/'tests/source083-qualification/predecessor.py'
    data=source/'tests/source083-qualification/source-splices.json'
    if hashlib.sha256(helper.read_bytes()).hexdigest()!='28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d' or hashlib.sha256(data.read_bytes()).hexdigest()!='10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61':
        raise RuntimeError('Exact reviewed 083 whole Session qualification inputs required')
    spec=importlib.util.spec_from_file_location('_source083_session_qualification',helper)
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    qualification,_=module.predecessor(qualification,'NativeAppSession')
    if (len(qualification),hashlib.sha256(qualification).hexdigest())==(203926,'93416a0689a0087a8c5f172e84e0751c7fe6ed991d040fe4c75c00d0a3478ae6'):
        proof_path=source/'tests/native-calendar-source-admission/SOURCE-SPLICES.json'
        proof_raw=proof_path.read_bytes()
        if (len(proof_raw),hashlib.sha256(proof_raw).hexdigest())!=(3494,'37d17f160064e04e4e4f2ce7ee4a807bfdce9c01b53955fba42e08a9eff28f88'):
            raise RuntimeError('Exact calendar source-admission inverse required')
        proof=json.loads(proof_raw)
        if (proof.get('schema')!='hepta.calendar081.source-admission-splices.v1'
                or proof.get('path')!='src/org/trillionnium/hepta/local/NativeAppSession.java'
                or len(proof.get('splices',[]))!=3):
            raise RuntimeError('Complete three-splice calendar inverse required')
        for splice in reversed(proof['splices']):
            old=splice['before'].encode('utf-8');new=splice['after'].encode('utf-8')
            if qualification.count(new)!=1:
                raise RuntimeError('Unique complete calendar inverse span required')
            qualification=qualification.replace(new,old,1)
        if proof_path.read_bytes()!=proof_raw:
            raise RuntimeError('Calendar inverse source changed')
    if (len(qualification),hashlib.sha256(qualification).hexdigest())!=(202883,'7eb35e0ab00416db2c6f77b645e8d2634e9c56b2ca423ce83d3c0e7e7f1104b7'):
        raise RuntimeError('Exact actual Session source for the clock ABI required')
    declaration=b'    static final long OBSERVED_TRANSITION_MS=15000;\n'
    # This refusing historical Session fixture retains its original 15-second
    # ABI. The complete current108 Session is independently fixed below and
    # reversibly qualified above; its actual 45-second clock is not executed
    # by this type-only legacy gate and is not replaced in production.
    current_declaration=b'    static final long OBSERVED_TRANSITION_MS=2*ObservationStabilityGate.TOTAL_LIMIT_MS+5000;\n'
    if ((len(complete),hashlib.sha256(complete).hexdigest())!=(239091,'80b20cd5d78ea65cbd324e1bb438f296081e75b3809db6109539f6ce39189157')
            or complete.splitlines(keepends=True).count(current_declaration)!=1
            or qualification.splitlines(keepends=True).count(declaration)!=1 or raw.count(declaration)!=1):
        raise RuntimeError('Exact current108 source and historical transition-clock fixture required')
    original=raw.replace(declaration,b'',1)
    if (len(original),hashlib.sha256(original).hexdigest())!=(6744,'3fff6e7e892adca8a9e895a852447f55237124e6545c1fb3aa2c9b047a0e3ddd'):
        raise RuntimeError('Complete original refusing Session boundary inverse required')
    if current.read_bytes()!=actual_complete:
        raise RuntimeError('Actual transition-clock source changed')
    return original

def _source091(source):
    import runpy
    path=Path(source)/"tests/source091-qualification/source091.py"
    raw=path.read_bytes()
    if (len(raw),hashlib.sha256(raw).hexdigest())!=(6704,'810d436a272026b038a5f758017fc0f7875de0e5cf193c8e4cde8137a8b2790b'):
        raise RuntimeError("exact reviewed final091 whole-source qualifier required")
    return runpy.run_path(str(path))
