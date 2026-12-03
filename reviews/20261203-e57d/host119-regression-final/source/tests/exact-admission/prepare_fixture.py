"""Compile exact production prompt/admission/input-limit decisions with explicit IO fixtures."""
import ast
import hashlib
import importlib.util
import json
from pathlib import Path
import re


def section(text, start, end):
    if text.count(start) != 1 or text.count(end) != 1:
        raise RuntimeError("production admission anchors are not unique")
    first = text.index(start)
    return text[first:text.index(end, first)]



def search_helper_predecessor_091(raw):
    # The original legacy guard below still sees its whole original helper.
    # The caller imports the actual119 helper and compiles the actual Protocol.
    if type(raw) is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==(10067, '13c7c198ceb847dc4a9c90f2daa3a793b28be48560c6a77780f8c2beb87e8901'):
        actual119=raw
        edits119=json.loads('[{"before":"    paths=[Path(p).resolve() for p in files]\\n","after":"    paths=[Path(p).resolve() for p in files]\\n    # The actual119 pure Domain/Snapshot classes now name this real pure\\n    # protocol. Compile its complete source; the refusing Session is unchanged.\\n    actual_native={source/\'src/org/trillionnium/hepta/local\'/name for name in\\n                   (\'NativeAppDomain.java\',\'NativeActionSnapshotCheck.java\')}\\n    if any(p in actual_native for p in paths):\\n        dependency=source/\'src/org/trillionnium/hepta/local/NativeXiaomiOrderPreviewProtocol.java\'\\n        raw=dependency.read_bytes()\\n        if (len(raw),hashlib.sha256(raw).hexdigest())!=(26561,\'e5e422a7d83d49fe139664e49e8c9abf79874ac2bc88ac6285f422224e42e319\'):\\n            raise RuntimeError(\'whole actual119 pure order-preview dependency required\')\\n        existing=[p for p in paths if p.name==dependency.name]\\n        if existing and existing!=[dependency]:\\n            raise RuntimeError(\'no replacement or duplicate order-preview compiler input\')\\n        if not existing:files.append(dependency);paths.append(dependency)\\n","count":1},{"before":"    complete=current.read_bytes()\\n","after":"    complete=current.read_bytes();actual_complete=complete\\n    # Detached whole119-to118 proof only; compiler inputs retain actual119.\\n    if (len(complete),hashlib.sha256(complete).hexdigest())==(254970,\'b834200c7c5c657195328be3ebec00765c8fc11b21a3d6bb0b790268b5ba1f1a\'):\\n        import runpy\\n        origin=source/\'tools/current114_provenance.py\';origin_raw=origin.read_bytes()\\n        if (len(origin_raw),hashlib.sha256(origin_raw).hexdigest())!=(135778,\'0104edc20ec12f5d44abe89bf63f207f8cbbf371e2f22678993a23a18bf86065\'):\\n            raise RuntimeError(\'whole closed119 source qualification helper required\')\\n        complete,proof=runpy.run_path(str(origin))[\'candidate119_predecessor\'](complete,\\n                \'src/org/trillionnium/hepta/local/NativeAppSession.java\')\\n        if not proof[\'whole_inverse_verified\'] or not proof[\'whole_roundtrip_verified\'] or origin.read_bytes()!=origin_raw:\\n            raise RuntimeError(\'complete119 historical proof copy required\')\\n","count":1},{"before":"    if current.read_bytes()!=complete:\\n","after":"    if current.read_bytes()!=actual_complete:\\n","count":1}]')
        for e in reversed(edits119):
            a,b=e['before'].encode(),e['after'].encode()
            if raw.count(b)!=e['count']:raise RuntimeError('unique complete119 helper inverse')
            raw=raw.replace(b,a,e['count'])
        if (len(raw),hashlib.sha256(raw).hexdigest())!=(8130,'dd7dd8ad13cdc701e9612035031996b05b4265b03fdafde6b9c47160ac2b00e5'):
            raise RuntimeError('complete original118 helper required')
        forward119=raw
        for e in edits119:
            a,b=e['before'].encode(),e['after'].encode()
            if forward119.count(a)!=e['count']:raise RuntimeError('unique complete119 helper forward')
            forward119=forward119.replace(a,b,e['count'])
        if forward119!=actual119:raise RuntimeError('whole119 helper roundtrip')
    # Only a proof copy restores the complete original104 helper. The
    # caller continues importing/executing the actual current helper below.
    if type(raw) is bytes and (len(raw), hashlib.sha256(raw).hexdigest()) == (8130, 'dd7dd8ad13cdc701e9612035031996b05b4265b03fdafde6b9c47160ac2b00e5'):
        current108_helper = raw
        helper108_splices = ((b'    import runpy\n    path=Path(source)/"tests/source091-qualification/source091.py"\n    raw=path.read_bytes()\n    if (len(raw),hashlib.sha256(raw).hexdigest())!=(6704,\'00963283e5dd6600078ef2b5329babfefeb8d5b0a381cbb09acd609b7fe5169d\'):\n        raise RuntimeError("exact reviewed final091 whole-source qualifier required")\n    return runpy.run_path(str(path))\n', b'    import runpy\n    path=Path(source)/"tests/source091-qualification/source091.py"\n    raw=path.read_bytes()\n    if (len(raw),hashlib.sha256(raw).hexdigest())!=(6704,\'810d436a272026b038a5f758017fc0f7875de0e5cf193c8e4cde8137a8b2790b\'):\n        raise RuntimeError("exact reviewed final091 whole-source qualifier required")\n    return runpy.run_path(str(path))\n'), (b"    declaration=b'    static final long OBSERVED_TRANSITION_MS=15000;\\n'\n    if complete.splitlines(keepends=True).count(declaration)!=1 or raw.count(declaration)!=1:\n        raise RuntimeError('Unique verbatim actual transition-clock declaration required')\n", b"    declaration=b'    static final long OBSERVED_TRANSITION_MS=15000;\\n'\n    # This refusing historical Session fixture retains its original 15-second\n    # ABI. The complete current108 Session is independently fixed below and\n    # reversibly qualified above; its actual 45-second clock is not executed\n    # by this type-only legacy gate and is not replaced in production.\n    current_declaration=b'    static final long OBSERVED_TRANSITION_MS=2*ObservationStabilityGate.TOTAL_LIMIT_MS+5000;\\n'\n    if ((len(complete),hashlib.sha256(complete).hexdigest())!=(239091,'80b20cd5d78ea65cbd324e1bb438f296081e75b3809db6109539f6ce39189157')\n            or complete.splitlines(keepends=True).count(current_declaration)!=1\n            or qualification.splitlines(keepends=True).count(declaration)!=1 or raw.count(declaration)!=1):\n        raise RuntimeError('Exact current108 source and historical transition-clock fixture required')\n"))
        for before108, after108 in reversed(helper108_splices):
            if raw.count(after108) != 1:
                raise RuntimeError('unique whole108 helper metadata inverse')
            raw = raw.replace(after108, before108, 1)
        if (len(raw), hashlib.sha256(raw).hexdigest()) != (7462, 'baeca2a2d7bea460f56cd5f6357f4a805541bcd753aa430ba5d25942f40d6b0c'):
            raise RuntimeError('complete original104 helper identity')
        forward108 = raw
        for before108, after108 in helper108_splices:
            if forward108.count(before108) != 1:
                raise RuntimeError('unique whole108 helper metadata forward')
            forward108 = forward108.replace(before108, after108, 1)
        if forward108 != current108_helper:
            raise RuntimeError('whole108 helper metadata roundtrip')
    if isinstance(raw,bytes) and (len(raw),hashlib.sha256(raw).hexdigest())==(7462, 'baeca2a2d7bea460f56cd5f6357f4a805541bcd753aa430ba5d25942f40d6b0c'):
        current097=raw
        changes=((b'    if (len(raw),hashlib.sha256(raw).hexdigest())!=(6703,"d7f3dd53452655536af2f25fb28adcb7fdf4a33253377d4b6a02fbac705e6846"):\n', b"    if (len(raw),hashlib.sha256(raw).hexdigest())!=(6704,'00963283e5dd6600078ef2b5329babfefeb8d5b0a381cbb09acd609b7fe5169d'):\n"),)
        for before,after in reversed(changes):
            if raw.count(after)!=1:raise RuntimeError("unique complete097 helper metadata inverse")
            raw=raw.replace(after,before,1)
        if (len(raw),hashlib.sha256(raw).hexdigest())!=(7462, '4b6fcf82249b5b168888f0c8a323b78882afa66265b97a37685ff59754dfa9ee'):raise RuntimeError("complete frozen096 helper restored")
        restored=raw
        for before,after in changes:
            if restored.count(before)!=1:raise RuntimeError("unique complete097 helper metadata forward")
            restored=restored.replace(before,after,1)
        if restored!=current097:raise RuntimeError("whole097 helper roundtrip")
    if isinstance(raw,bytes) and hashlib.sha256(raw).hexdigest()=='4b6fcf82249b5b168888f0c8a323b78882afa66265b97a37685ff59754dfa9ee':
        current096=raw
        if len(raw)!=7462 or raw.count(b'd7f3dd53452655536af2f25fb28adcb7fdf4a33253377d4b6a02fbac705e6846')!=1:
            raise RuntimeError("exact complete096 compiler helper dependency required")
        raw=raw.replace(b'd7f3dd53452655536af2f25fb28adcb7fdf4a33253377d4b6a02fbac705e6846',b'9c7778ac7202e5ac0973c64b35a737a4d02cb40a109d985cedb32d5113c4c3a5',1)
        if len(raw)!=7462 or hashlib.sha256(raw).hexdigest()!='2d65c894168b0ebbe9f2fd4ae2d39ee9a28685cde86a40e1a5e73bc5be8e34e7' or raw.replace(b'9c7778ac7202e5ac0973c64b35a737a4d02cb40a109d985cedb32d5113c4c3a5',b'd7f3dd53452655536af2f25fb28adcb7fdf4a33253377d4b6a02fbac705e6846',1)!=current096:
            raise RuntimeError("complete095 helper inverse and096 roundtrip required")
    if isinstance(raw,bytes) and hashlib.sha256(raw).hexdigest()=='2d65c894168b0ebbe9f2fd4ae2d39ee9a28685cde86a40e1a5e73bc5be8e34e7':
        current095=raw
        if len(raw)!=7462 or raw.count(b'9c7778ac7202e5ac0973c64b35a737a4d02cb40a109d985cedb32d5113c4c3a5')!=1:
            raise RuntimeError("exact complete095 compiler helper dependency required")
        raw=raw.replace(b'9c7778ac7202e5ac0973c64b35a737a4d02cb40a109d985cedb32d5113c4c3a5',b'894822e7fbb9aadca71624849fabda5d9989b7264a690fc63fbf822ed6b2395e',1)
        if len(raw)!=7462 or hashlib.sha256(raw).hexdigest()!='dd2906c62e5b3406b18d5cfe99aa5555b075fa1c22ac25ca7f0b47b044cc0b96' or raw.replace(b'894822e7fbb9aadca71624849fabda5d9989b7264a690fc63fbf822ed6b2395e',b'9c7778ac7202e5ac0973c64b35a737a4d02cb40a109d985cedb32d5113c4c3a5',1)!=current095:
            raise RuntimeError("complete094 helper inverse and095 roundtrip required")
    # Only the qualification copy reverts the exact new whole-helper dependency pin.
    if isinstance(raw,bytes) and hashlib.sha256(raw).hexdigest()=='dd2906c62e5b3406b18d5cfe99aa5555b075fa1c22ac25ca7f0b47b044cc0b96':
        original094=raw
        if len(raw)!=7462 or raw.count(b'894822e7fbb9aadca71624849fabda5d9989b7264a690fc63fbf822ed6b2395e')!=1:
            raise RuntimeError("exact complete094 compiler helper dependency required")
        raw=raw.replace(b'894822e7fbb9aadca71624849fabda5d9989b7264a690fc63fbf822ed6b2395e',b'0dc3acdcd424833650497905ad7d10c1aff6c011d1985d6860b83acca803dbc4',1)
        if len(raw)!=7462 or hashlib.sha256(raw).hexdigest()!='94d69ca2f5157bb48ff815dcd6a7f4b8a0b1d06b4ea044bc0be58b01664899f1' or raw.replace(b'0dc3acdcd424833650497905ad7d10c1aff6c011d1985d6860b83acca803dbc4',b'894822e7fbb9aadca71624849fabda5d9989b7264a690fc63fbf822ed6b2395e',1)!=original094:
            raise RuntimeError("complete093 helper inverse and094 roundtrip required")
    """Proof-copy-only current host helper -> exact original085 helper bytes."""
    def identity(value):return dict(bytes=len(value),sha256=hashlib.sha256(value).hexdigest())
    if type(raw)is not bytes:raise RuntimeError("Complete current host helper bytes required")
    # Reverse only the complete reviewed modal ABI helper for this historical proof.
    if identity(raw)=={'bytes': 7462, 'sha256': '94d69ca2f5157bb48ff815dcd6a7f4b8a0b1d06b4ea044bc0be58b01664899f1'}:
        current_modal=raw
        modal_before=b"    if 'NativeAppEvidence.java' not in names:\n        files.append(base/'search-pure/NativeAppEvidence.java')\n        if 'WindowOwnership.java' not in names:\n            files.append(source/'src/org/trillionnium/hepta/background/WindowOwnership.java')\n"
        modal_after=b"    modal_grammar='DecisionGrammar.java' in names\n    if 'NativeAppEvidence.java' not in names:\n        if modal_grammar and 'NativeAppDomain.java' in names:\n            raise RuntimeError('Old pure boundary requires one complete evidence/domain type set')\n        files.append(base/'search-pure/NativeAppEvidence.java')\n        if modal_grammar:\n            files.append(base/'search-pure/NativeAppDomain.java')\n        if 'WindowOwnership.java' not in names:\n            files.append(source/'src/org/trillionnium/hepta/background/WindowOwnership.java')\n    elif modal_grammar and 'NativeAppDomain.java' not in names:\n        raise RuntimeError('Existing evidence requires its complete actual modal domain; no replacement allowed')\n"
        if raw.count(modal_after)!=1:raise RuntimeError('Unique complete modal ABI helper inverse required')
        raw=raw.replace(modal_after,modal_before,1)
        if identity(raw)!={'bytes': 6981, 'sha256': 'eaf243774f281f4a8e330ea4983d15a297b59b65b7e13be1fdfc6e637b1e6f3d'}:
            raise RuntimeError('Exact complete pre-modal ABI helper required')
        if raw.count(modal_before)!=1 or raw.replace(modal_before,modal_after,1)!=current_modal:
            raise RuntimeError('Complete modal ABI helper roundtrip required')
    old_pin={'bytes': 6483, 'sha256': 'd99197edb94b9ba5a55a241583ba6092df3801a9f603a0d70bfc51820239b3a5'}
    if identity(raw)==old_pin:return raw
    if identity(raw)!={'bytes': 6981, 'sha256': 'eaf243774f281f4a8e330ea4983d15a297b59b65b7e13be1fdfc6e637b1e6f3d'}:raise RuntimeError("Exact current091 host helper required")
    seams=((b"    complete=current.read_bytes()\n    # Only this historical qualification copy is reversed. The actual current\n    # production Session and all original refusing compiler methods remain intact.\n    qualification=complete\n    helper085=source/'tests/source085-qualification/predecessor.py'\n    data085=source/'tests/source085-qualification/source-splices.json'\n    if hashlib.sha256(helper085.read_bytes()).hexdigest()!='13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b' or hashlib.sha256(data085.read_bytes()).hexdigest()!='9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277':\n        raise RuntimeError('Exact reviewed 085 complete Session qualification inputs required')\n    spec085=importlib.util.spec_from_file_location('_source085_session_qualification',helper085)\n    module085=importlib.util.module_from_spec(spec085);spec085.loader.exec_module(module085)\n    qualification,_=module085.predecessor(complete,'NativeAppSession')\n    helper=source/'tests/source083-qualification/predecessor.py'\n    data=source/'tests/source083-qualification/source-splices.json'\n    if hashlib.sha256(helper.read_bytes()).hexdigest()!='28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d' or hashlib.sha256(data.read_bytes()).hexdigest()!='10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61':\n", b'    complete=current.read_bytes()\n    # Only this historical qualification copy is reversed. The actual current\n    # production Session and all original refusing compiler methods remain intact.\n    qualification,_=_source091(source)["maybe_predecessor"](complete,\n        "src/org/trillionnium/hepta/local/NativeAppSession.java")\n    helper085=source/\'tests/source085-qualification/predecessor.py\'\n    data085=source/\'tests/source085-qualification/source-splices.json\'\n    if hashlib.sha256(helper085.read_bytes()).hexdigest()!=\'13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b\' or hashlib.sha256(data085.read_bytes()).hexdigest()!=\'9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277\':\n        raise RuntimeError(\'Exact reviewed 085 complete Session qualification inputs required\')\n    spec085=importlib.util.spec_from_file_location(\'_source085_session_qualification\',helper085)\n    module085=importlib.util.module_from_spec(spec085);spec085.loader.exec_module(module085)\n    qualification,_=module085.predecessor(qualification,\'NativeAppSession\')\n    helper=source/\'tests/source083-qualification/predecessor.py\'\n    data=source/\'tests/source083-qualification/source-splices.json\'\n    if hashlib.sha256(helper.read_bytes()).hexdigest()!=\'28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d\' or hashlib.sha256(data.read_bytes()).hexdigest()!=\'10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61\':\n'), (b"    if current.read_bytes()!=complete:\n        raise RuntimeError('Actual transition-clock source changed')\n    return original\n", b'    if current.read_bytes()!=complete:\n        raise RuntimeError(\'Actual transition-clock source changed\')\n    return original\n\ndef _source091(source):\n    import runpy\n    path=Path(source)/"tests/source091-qualification/source091.py"\n    raw=path.read_bytes()\n    if (len(raw),hashlib.sha256(raw).hexdigest())!=(6703,"0dc3acdcd424833650497905ad7d10c1aff6c011d1985d6860b83acca803dbc4"):\n        raise RuntimeError("exact reviewed final091 whole-source qualifier required")\n    return runpy.run_path(str(path))\n'))
    previous=raw
    for old,new in reversed(seams):
        if previous.count(new)!=1:raise RuntimeError("Unique complete091 helper inverse")
        previous=previous.replace(new,old,1)
    if identity(previous)!=old_pin:raise RuntimeError("Whole actual085 helper predecessor")
    restored=previous
    for old,new in seams:
        if restored.count(old)!=1:raise RuntimeError("Unique complete091 helper forward")
        restored=restored.replace(old,new,1)
    if restored!=raw:raise RuntimeError("Complete current091 helper roundtrip")
    return previous

def search_helper_predecessor_085(raw):
    """Full fixed helper inverse only; the actual current helper is imported below."""
    raw=search_helper_predecessor_091(raw)
    if type(raw) is not bytes or (len(raw),hashlib.sha256(raw).hexdigest())!=(6483, 'd99197edb94b9ba5a55a241583ba6092df3801a9f603a0d70bfc51820239b3a5'):
        raise RuntimeError("Exact current 085 compiler helper required")
    splices=((b"    qualification=complete\n    helper=source/'tests/source083-qualification/predecessor.py'\n", b"    qualification=complete\n    helper085=source/'tests/source085-qualification/predecessor.py'\n    data085=source/'tests/source085-qualification/source-splices.json'\n    if hashlib.sha256(helper085.read_bytes()).hexdigest()!='13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b' or hashlib.sha256(data085.read_bytes()).hexdigest()!='9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277':\n        raise RuntimeError('Exact reviewed 085 complete Session qualification inputs required')\n    spec085=importlib.util.spec_from_file_location('_source085_session_qualification',helper085)\n    module085=importlib.util.module_from_spec(spec085);spec085.loader.exec_module(module085)\n    qualification,_=module085.predecessor(complete,'NativeAppSession')\n    helper=source/'tests/source083-qualification/predecessor.py'\n"), (b"    qualification,_=module.predecessor(complete,'NativeAppSession')\n", b"    qualification,_=module.predecessor(qualification,'NativeAppSession')\n"))
    previous=raw
    for old,new in reversed(splices):
        if previous.count(new)!=1:raise RuntimeError("Unique complete 085 compiler helper seam required")
        previous=previous.replace(new,old,1)
    if (len(previous),hashlib.sha256(previous).hexdigest())!=(5735,'398f308b80cb5c382fc10e42f691265107c9bedb148337e2215ed3eb89344677'):
        raise RuntimeError("Complete original 083 compiler helper inverse required")
    restored=previous
    for old,new in splices:
        if restored.count(old)!=1:raise RuntimeError("Unique complete 085 compiler helper round trip required")
        restored=restored.replace(old,new,1)
    if restored!=raw:raise RuntimeError("Complete current helper round trip differs")
    return previous

def search_helper_predecessor_083(raw):
    """Qualification copy only; the caller still imports the complete current helper."""
    if type(raw) is not bytes or (len(raw),hashlib.sha256(raw).hexdigest())!=(5735,'398f308b80cb5c382fc10e42f691265107c9bedb148337e2215ed3eb89344677'):
        raise RuntimeError("Exact current 083 compiler helper required")
    splices=((b'import hashlib,json\n', b'import hashlib,json,importlib.util\n'), (b"    qualification=complete\n    if (len(complete),hashlib.sha256(complete).hexdigest())==(203926,'93416a0689a0087a8c5f172e84e0751c7fe6ed991d040fe4c75c00d0a3478ae6'):\n", b"    qualification=complete\n    helper=source/'tests/source083-qualification/predecessor.py'\n    data=source/'tests/source083-qualification/source-splices.json'\n    if hashlib.sha256(helper.read_bytes()).hexdigest()!='28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d' or hashlib.sha256(data.read_bytes()).hexdigest()!='10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61':\n        raise RuntimeError('Exact reviewed 083 whole Session qualification inputs required')\n    spec=importlib.util.spec_from_file_location('_source083_session_qualification',helper)\n    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)\n    qualification,_=module.predecessor(complete,'NativeAppSession')\n    if (len(qualification),hashlib.sha256(qualification).hexdigest())==(203926,'93416a0689a0087a8c5f172e84e0751c7fe6ed991d040fe4c75c00d0a3478ae6'):\n"))
    previous=raw
    for old,new in reversed(splices):
        if previous.count(new)!=1:raise RuntimeError("Unique complete 083 helper qualification seam required")
        previous=previous.replace(new,old,1)
    if (len(previous),hashlib.sha256(previous).hexdigest())!=(5003,'26869ad8ed557fc9174254c6efe35801572e525a2779c11a8ec47b7a74d7f226'):
        raise RuntimeError("Complete original 082 compiler helper inverse required")
    restored=previous
    for old,new in splices:
        if restored.count(old)!=1:raise RuntimeError("Unique complete 083 helper round-trip seam required")
        restored=restored.replace(old,new,1)
    if restored!=raw:raise RuntimeError("Complete 083 compiler helper round trip differs")
    return previous

def calendar_legacy_types(source, output, files):
    """Private, rejecting compiler shapes for this original non-calendar gate."""
    old=source/"tests/native-app/legacy-boundary/NativeAppSession.java"
    raw=old.read_bytes()
    helper_path=source/"tests/native-app/legacy-boundary/prepare_search_pure.py"
    helper_raw=helper_path.read_bytes()
    spec=importlib.util.spec_from_file_location("actual_detail_scroll_legacy_clock",helper_path)
    helper=importlib.util.module_from_spec(spec);spec.loader.exec_module(helper)
    qualified=helper.detail_scroll_session_predecessor(source,raw)
    if helper_path.read_bytes()!=helper_raw:
        raise RuntimeError("Actual detail-scroll compiler helper changed")
    if files.count(old)!=1 or hashlib.sha256(qualified).hexdigest()!="3fff6e7e892adca8a9e895a852447f55237124e6545c1fb3aa2c9b047a0e3ddd":
        raise RuntimeError("Exact original refusing Session compiler input required")
    inserted=b"""
    static final class CalendarOffer {
        final NativeCalendarDateEnvelope source=null;
        final CalendarGrammar protocol=null;
        private CalendarOffer(){throw unavailable();}
        void claimGrammar(TaskAuthorization.Frame owner)throws Exception{throw unavailable();}
        void close(){throw unavailable();}
    }
    static final class CalendarGrammar {
        final String grammar=null,grammarSha256=null;
        private CalendarGrammar(){throw unavailable();}
    }
"""
    end=raw.rfind(b"\n}")
    if end<0 or raw[end:].strip()!=b"}" or b"class CalendarOffer" in raw:
        raise RuntimeError("Exact original Session class boundary required")
    compiled=raw[:end]+inserted+raw[end:]
    if compiled.replace(inserted,b"",1)!=raw:raise RuntimeError("Session compiler copy is not reversible")
    constant_source=source/"src/org/trillionnium/hepta/local/NativeCalendarDateIntent.java"
    constant_raw=constant_source.read_bytes()
    constants=b'    static final String SCHEMA="hepta.native-calendar-select-date.v3",ACTION="calendar.select_date";'
    if constant_raw.splitlines().count(constants)!=1:raise RuntimeError("Actual calendar schema/action constants changed")
    ports=output/"calendar-legacy-types";ports.mkdir()
    values=[
      ("NativeAppSession.java",compiled),
      ("NativeCalendarDateEnvelope.java",b"""package org.trillionnium.hepta.local;
final class NativeCalendarDateEnvelope {
    final NativeAppEvidence.Frame facts=null;
    private NativeCalendarDateEnvelope(){throw new UnsupportedOperationException("No calendar envelope in original prompt gate");}
}
"""),
      ("NativeCalendarDateIntent.java",b"""package org.trillionnium.hepta.local;
final class NativeCalendarDateIntent {
"""+constants+b"""
    private NativeCalendarDateIntent(){throw new UnsupportedOperationException("No calendar intent in original prompt gate");}
}
""")]
    generated=[]
    for name,value in values:
        p=ports/name
        with p.open("xb") as stream:stream.write(value)
        generated.append(p)
    if any(Path(p).name in ("NativeCalendarDateEnvelope.java","NativeCalendarDateIntent.java") for p in files):
        raise RuntimeError("Calendar compiler shape would duplicate an existing source")
    files=[generated[0] if p==old else p for p in files]+generated[1:]
    def meta(p):
        value=p.read_bytes()
        return {"path":str(p),"bytes":len(value),"sha256":hashlib.sha256(value).hexdigest()}
    return files,{"original_session":meta(old),"constant_source":meta(constant_source),
      "generated":[meta(p) for p in generated],"original_session_inverse_equal":True,
      "private_constructors_and_all_calendar_methods_throw":True,
      "calendar_authority_created":False,"calendar_behavior_executed":False}

def prepare(source, output):
    source, output = Path(source), Path(output)
    output.mkdir(parents=True, exist_ok=True)
    package = source / "src/org/trillionnium/hepta/local"
    controller = (package / "LocalTaskController.java").read_text(encoding="utf-8")
    engine = (package / "LocalModelEngine.java").read_text(encoding="utf-8")
    service = (package / "HeptaAccessibilityService.java").read_text(encoding="utf-8")
    await_start='    private ModelAnswer awaitModel(String prompt,DecisionGrammar grammar,long taskDeadline,\n                                  PhoneObservation before,String originalInstruction,\n                                  TaskAuthorization.Gate authorization,BackgroundSession background,boolean nativeApp,\n                                  MobiNotesCreatePrompt mobiNotesCreate)throws Exception{'
    await_dispatch='    private ModelAnswer awaitModel(String prompt,DecisionGrammar grammar,long taskDeadline,\n                                  PhoneObservation before,String originalInstruction,\n                                  TaskAuthorization.Gate authorization,BackgroundSession background,boolean nativeApp)throws Exception{\n        return awaitModel(prompt,grammar,taskDeadline,before,originalInstruction,authorization,background,nativeApp,null);\n    }'
    if (controller.count("    private ModelAnswer awaitModel(")!=2 or controller.count(await_start)!=1
            or controller.count(await_dispatch)!=1):
        raise RuntimeError("exact current111 model implementation and null-delegating entry required")
    # Earlier calendar code has its own remaining budget; retain this exact method.
    await_block = section(controller[controller.index(await_start):], await_start, "        long remaining=taskDeadline-SystemClock.elapsedRealtime();")
    await_guard = await_block[await_block.index("{") + 1:]
    # This original fixture accepts only prompt/config, never a typed Offer or
    # grammar. Project only the explicit search branches and keep the ordinary,
    # visual, and form-history guard bytes, including runtime configuration.
    full_await_guard=await_guard
    search_start='        final boolean searchProtocol=grammar!=null&&NativeSearchDecision.SCHEMA.equals(grammar.schema);'
    system_selection='        final String system=mobiNotesCreate!=null\n                ?mobiNotesCreate.requireRequest(runtime,originalInstruction,grammar,authorization,\n                        before==null?null:completionFrame(before),prompt,nativeApp)\n                :searchProtocol?NATIVE_SEARCH_SYSTEM:systemPrompt(runtime,nativeApp,grammar);'
    native_search_selection="            if(searchProtocol){\n                NativeSearchSession search=activeNativeSearch;\n                if(search==null||search.nativeTask!=nativeTask||search.background!=background||taskDeadline!=search.chainDeadlineElapsed)\n                    throw new IllegalStateException(\"搜索模型必须使用同一实际 Session 和首次固定的链期限\");\n                search.requireModelPlanning(grammar,SystemClock.elapsedRealtime());\n            }else nativeTask.requireModelPlanning();\n"
    legacy_native_selection='            nativeTask.requireModelPlanning();\n'
    search_only=section(await_guard,'\n        if(searchProtocol){\n','\n'+system_selection)[1:]+'\n'
    legacy_system_selection='        final String system=systemPrompt(runtime,nativeApp);'
    projections=((search_start+'\n',''),(native_search_selection,legacy_native_selection),
                 (search_only,''),(system_selection,legacy_system_selection))
    for actual,legacy in projections:
        if await_guard.count(actual)!=1:
            raise RuntimeError("one complete actual search-only admission region required")
        await_guard=await_guard.replace(actual,legacy,1)
    restored=await_guard.replace(legacy_system_selection,search_only+system_selection,1)
    restored=restored.replace(legacy_native_selection,native_search_selection,1)
    restored=restored.replace('        if(nativeApp){',search_start+'\n        if(nativeApp){',1)
    if restored!=full_await_guard:
        raise RuntimeError("ordinary admission projection changed bytes outside the search branches")
    limited = section(service, "    static String limited(", "    static String message(")
    parts = {
        "system": section(controller, "    private static final String SYSTEM=", "    public LocalTaskController("),
        "prompt_builder": section(controller, "    private static final class PromptFrame {",
                                  "    private static JSONObject catalogueJson("),
        "completion_observation_bridge": section(controller, "    private static NotesCompletionEvidence.Frame completionFrame(", "    private static NotesCreateWorkflow.Observation workflowObservation("),
        "await_guard": await_guard,
        "text_limit": section(engine, "    private static void validateText(", "    private static void privateDirectory("),
        "label_limit": limited,
    }
    postparse = section(controller, "                        action=ActionDecision.parse(answer.text,frame.grammar.schema);",
                        '                        if("submit".equals(action.action)')
    before_dispatch = section(controller, "                if(repeatGuard.rejects(action,before.state)",
                              '                emit("正在执行第 "+steps+')
    if postparse.count("frame.requireTextOnlyClick(action);") != 1 or before_dispatch.count("frame.requireTextOnlyClick(action);") != 1:
        raise RuntimeError("actual postparse and pre-dispatch click guards must both use the frozen frame domain")
    parts["postparse_click_guard"] = postparse
    parts["predispatch_click_guard"] = before_dispatch
    text_limit = re.findall(r"private static final int TEXT_LIMIT\s*=\s*(\d+);", engine)
    if len(text_limit) != 1:
        raise RuntimeError("one production text byte limit required")
    fixture = """package org.trillionnium.hepta.local;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;
public final class PromptAdmissionFixture {
""" + parts["system"] + parts["completion_observation_bridge"] + parts["prompt_builder"] + """
    public static final class Result {
        public final String text;
        public final DecisionGrammar grammar;
        public final ConservativeTokenBudget budget;
        public final java.util.Set<String> ids;
        public final java.util.Set<String> clickIds;
        private final PromptFrame frame;
        public final int nodes,required,visibleText,history;
        public final RecentActionProjection.ReadableEvents events;
        public final JSONObject budgetReceipt,visualPromptEvidence;
        Result(PromptFrame frame)throws Exception{
            if(frame.pageFacts!=null)throw new AssertionError("Original prompt gate has no page-facts Offer");
            this.frame=frame;clickIds=frame.clickNodeIds;
            text=frame.text;grammar=frame.grammar;budget=frame.budget;ids=frame.nodeIds;
            nodes=frame.nodesShown;required=frame.requiredNodes;
            visibleText=frame.visibleTextShown;history=frame.historyShown;
            events=frame.eventHistory;budgetReceipt=frame.budgetJson();
            visualPromptEvidence=frame.visualPromptOriginal==null?null:frame.visualPromptEvidence();
        }
        public void requireTextOnlyClick(ActionDecision action)throws ActionDecision.InvalidActionException{
            frame.requireTextOnlyClick(action);
        }
    }
    public static Result build(String owner,AppCatalogueRanker.Page apps,PhoneObservation observation,
            JSONArray history,LocalRuntimeConfig config)throws Exception{
        return buildWithDecision(owner,apps,observation,history,config,null);
    }
    public static Result buildWithDecision(String owner,AppCatalogueRanker.Page apps,PhoneObservation observation,
            JSONArray history,LocalRuntimeConfig config,LastModelDecisionProjection prior)throws Exception{
        return new Result(prompt(owner,apps,observation,history,null,prior,null,config,
                new RepeatActionGuard(),new SameStateNoEffectGuard(),TaskAuthorization.parse(owner).bind("cccccccccccccccccccccccccccccccc").frame(),null));
    }
    private interface InferenceConfig { LocalRuntimeConfig configuration(); boolean acceptsObservedImage(); }
    public static void awaitAdmission(String prompt,final LocalRuntimeConfig config)throws Exception{
        final NativeAppSession activeNativeTask=null; // Type-only native boundary; every operation throws.
        final boolean nativeApp=false; // This original fixture exercises ordinary/visual admission.
        final PhoneObservation before=null; // No historical native observation can enter this original fixture.
        InferenceConfig inference=new InferenceConfig(){
            public LocalRuntimeConfig configuration(){return config;}
            public boolean acceptsObservedImage(){throw new AssertionError("native form-history image admission is outside this ordinary fixture");}
        };
""" + parts["await_guard"] + """
    }
    public static void inputText(String text,boolean required)throws IOException {validateText(text,required);}
    public static String system(){return SYSTEM;}
    private static final int TEXT_LIMIT=""" + text_limit[0] + ";\n" + parts["text_limit"] + "\n}\n"
    helper = "package org.trillionnium.hepta.local;\nfinal class HeptaAccessibilityService {\n" + limited + "}\n"
    files = []
    for name, value in (("PromptAdmissionFixture.java", fixture), ("HeptaAccessibilityService.java", helper)):
        path = output / name
        path.write_text(value, encoding="utf-8")
        files.append(path)
    tree = ast.parse((source / "tools/run_host_checks.py").read_text(encoding="utf-8"))
    values = [ast.literal_eval(item.value) for item in tree.body if isinstance(item, ast.Assign)
              and any(isinstance(target, ast.Name) and target.id == "PURE_CLASSES" for target in item.targets)]
    if len(values) != 1:
        raise RuntimeError("one production pure-class list required")
    files += [package / (name + ".java") for name in values[0]] + [package / "PhoneObservation.java", package / "VisualPromptProjection.java", package / "MobiNotesCreatePrompt.java"]
    files += [source / "tests/native-app/legacy-boundary/NativeAppSession.java"]
    # This original prompt-only fixture supplies neither a page-facts capability
    # nor a typed Offer. Compile the complete actual prompt builder with a private,
    # always-rejecting shape; full observed-facts behavior belongs to its own gate.
    fact_boundary = output / "ObservedPageFacts.java"
    fact_boundary.write_text("""package org.trillionnium.hepta.local;
final class ObservedPageFacts {
    private static UnsupportedOperationException unavailable(){
        return new UnsupportedOperationException("No page-facts authority in the original prompt gate");
    }
    private ObservedPageFacts(){throw unavailable();}
    Offer offer(PhoneObservation observation,java.util.Set<String> ids,TaskAuthorization.Frame owner){throw unavailable();}
    static final class Offer {
        private Offer(){throw unavailable();}
        java.util.Map<String,java.util.Map<String,String>> tuples(){throw unavailable();}
        java.util.Map<String,Object> projection(){throw unavailable();}
    }
}
""")
    if any(Path(p).name=="ObservedPageFacts.java" for p in files):
        raise RuntimeError("Original prompt gate cannot replace or duplicate a page-facts class")
    files.append(fact_boundary)
    files += [source / "tests/native-app/legacy-boundary/NativeSearchSession.java",
              source / "tests/native-app/legacy-boundary/NativeSearchPlanning.java"]
    web_fixture_source=source/"tests/web-flight/legacy-boundary/WebFlightDomain.java"
    web_fixture_raw=web_fixture_source.read_bytes()
    web_fixture_compile=output/"WebTaskDomain.java"
    web_fixture_compile.write_bytes(web_fixture_raw)
    if web_fixture_compile.read_bytes()!=web_fixture_raw or web_fixture_source.read_bytes()!=web_fixture_raw:
        raise RuntimeError("Exact Web type-boundary compiler copy required")
    files += [package / "web/WebFlightGoal.java",package / "web/WebShoppingGoal.java",web_fixture_compile,
              source/"tests/web-flight/legacy-boundary/WebShoppingQuote.java"]
    files += [source/"src/org/trillionnium/hepta/background"/(name+".java") for name in ("FixedIntentTools","FixedIntentTarget","BrokerProtocol","PublicPermissionControllerUi","PublicOwnGroupPolicy","ProfileIdentity","ProfileTarget", 'ProfileNotesTarget',"WindowOwnership")]
    # PURE_CLASSES is only the actual pure Java list. Reuse the exact old-domain
    # boundary which canonical adds separately; no automatic selection exists here.
    auto_helper=source/"tests/native-app/legacy-boundary/prepare_search_pure.py"
    auto_raw=auto_helper.read_bytes()
    auto_historical=search_helper_predecessor_085(auto_raw)
    if (len(auto_historical),hashlib.sha256(auto_historical).hexdigest())==(5735,'398f308b80cb5c382fc10e42f691265107c9bedb148337e2215ed3eb89344677'):
        auto_historical=search_helper_predecessor_083(auto_historical)
    if (len(auto_historical),hashlib.sha256(auto_historical).hexdigest())==(5003,'26869ad8ed557fc9174254c6efe35801572e525a2779c11a8ec47b7a74d7f226'):
        inverse_path=source/"tests/native-calendar-source-admission/LEGACY-SEARCH-HELPER-INVERSE.json"
        inverse_raw=inverse_path.read_bytes()
        if (len(inverse_raw),hashlib.sha256(inverse_raw).hexdigest())!=(2539,'b449f9dc78d4e9a0c41bb370d7c056a1ec8593ba5732b11483ad04cb3a64ebc8'):
            raise RuntimeError("Exact complete helper qualification inverse required")
        inverse=json.loads(inverse_raw)
        if (inverse.get("schema")!="hepta.phone081.legacy-search-helper-inverse.v1"
                or inverse.get("path")!="tests/native-app/legacy-boundary/prepare_search_pure.py"
                or len(inverse.get("splices",[]))!=2):
            raise RuntimeError("Original complete helper inverse membership required")
        for splice in reversed(inverse["splices"]):
            old=splice["before"].encode("utf-8");new=splice["after"].encode("utf-8")
            if auto_historical.count(new)!=1:
                raise RuntimeError("Unique complete helper qualification seam required")
            auto_historical=auto_historical.replace(new,old,1)
        if inverse_path.read_bytes()!=inverse_raw or auto_helper.read_bytes()!=auto_raw:
            raise RuntimeError("Current helper qualification sources changed")
    if (len(auto_historical),hashlib.sha256(auto_historical).hexdigest())!=(3525, 'af2cc4a9f385165e4b5924a06d239cd32c395b97c7d15f57492e321ecf59dae4'):
        raise RuntimeError("Exact single-clock compiler helper successor required")
    auto_qualified=auto_historical[:2067]
    if hashlib.sha256(auto_qualified).hexdigest()!="3e0cb88cca90701a89b09d68d37ee6655993add75f94cb3ed68ac15bd87ce13d":
        raise RuntimeError("Exact reviewed old-domain automatic compiler helper required")
    spec=importlib.util.spec_from_file_location("exact_admission_auto_boundary",auto_helper)
    auto_boundary=importlib.util.module_from_spec(spec);spec.loader.exec_module(auto_boundary)
    files=auto_boundary.add_auto_boundary(source,files)
    auto_port=source/"tests/native-app/legacy-boundary/BackgroundAutoTargetResolver.java"
    files,calendar_copy=calendar_legacy_types(source,output,files)
    digest = lambda value: hashlib.sha256(value).hexdigest()
    record = {
        "calendar_fixture_compiler_copy": calendar_copy,
        "observed_facts_type_only_boundary": {
            "source": {"path": str(package/"ObservedPageFacts.java"),
                       "sha256": digest((package/"ObservedPageFacts.java").read_bytes())},
            "compiler": {"path": str(fact_boundary), "bytes": fact_boundary.stat().st_size,
                         "sha256": digest(fact_boundary.read_bytes())},
            "private_constructors_and_all_operations_throw": True,
            "original_prompt_offer_required_null": True,
            "page_facts_authority_created": False,
            "page_facts_behavior_tested_here": False,
            "complete_current_prompt_builder_compiled": True},
        "automatic_fixture_compiler_boundary": {
            "helper":{"path":str(auto_helper),"bytes":len(auto_raw),"sha256":digest(auto_raw)},
            "source":{"path":str(auto_port),"bytes":auto_port.stat().st_size,"sha256":digest(auto_port.read_bytes())},
            "complete_actual_background_target_retained":True,
            "private_constructors_and_all_operations_throw":True,
            "actual_automatic_resolver_compiled":False,"automatic_authority_created":False},
        "scope": "Exact production full prompt builder, original ordinary/visual pre-native guard projection and LocalModelEngine UTF-8 input limit; Android Rect and JSON serialization are explicit IO fixtures",
        "controller_sha256": digest(controller.encode()),
        "engine_sha256": digest(engine.encode()),
        "budget_sha256": digest((package / "ConservativeTokenBudget.java").read_bytes()),
        "extracted_parts": {name: {"bytes": len(value.encode()), "sha256": digest(value.encode())}
                            for name, value in parts.items()},
        "text_byte_limit": int(text_limit[0]),
        "current111_mobi_entry_boundary": {
            "actual_implementation_header_sha256": digest(await_start.encode()),
            "actual_null_delegating_entry_sha256": digest(await_dispatch.encode()),
            "original_entry_delegates_mobi_null": True,
            "mobi_notes_create_capability_supplied": False,
            "mobi_notes_specific_admission_tested_here": False},
        "native_search_admission_excluded_from_original_fixture": {
            "full_current_await_guard_sha256": digest(full_await_guard.encode()),
            "excluded_search_branch_bytes": len(search_only.encode()),
            "excluded_search_branch_sha256": digest(search_only.encode()),
            "excluded_search_protocol_declaration_sha256": digest((search_start+"\n").encode()),
            "excluded_native_search_selection_sha256": digest(native_search_selection.encode()),
            "ordinary_runtime_configuration_retained_verbatim": True,
            "actual_system_selection_sha256": digest(system_selection.encode()),
            "ordinary_system_prompt_expression": "systemPrompt(runtime,nativeApp)",
            "actual_system_prompt_expression": "systemPrompt(runtime,nativeApp,grammar)",
            "typed_page_facts_admission_excluded_from_original_fixture": True,
            "projection_reverse_bytes_equal": True,
            "new_search_admission_tested_here": False,
            "new_search_types_unconstructible_and_all_operations_refuse": True},
        "form_history_legacy_boundary": {
            "actual_current_history_guard_retained_verbatim": True,
            "before_observation_is_final_null": True,
            "image_admission_endpoint_always_throws": True,
            "native_app_false_and_active_native_task_null": True,
            "new_form_history_admission_tested_here": False},
        "web_fixture_boundary": "Type-only WebTaskDomain; every Web capability method throws",
        "native_app_fixture_boundary": "Real DTO/domain compile; all NativeAppSession operations/constructors throw in this original non-native prompt gate",
        "web_fixture_compiler_copy": {"source_path":str(web_fixture_source.relative_to(source)),
            "compiler_path":str(web_fixture_compile),"bytes":len(web_fixture_raw),
            "sha256":hashlib.sha256(web_fixture_raw).hexdigest(),"byte_identical":True},
        "not_android_runtime": True,
        "not_model_inference": True,
        "not_phone_test": True,
        "observation_scope": "explicit host boundary observations and hash-pinned saved phone failure observations; no live phone run",
    }
    (output / "EXTRACTION.json").write_text(json.dumps(record, indent=2) + "\n", encoding="utf-8")
    return files, record
