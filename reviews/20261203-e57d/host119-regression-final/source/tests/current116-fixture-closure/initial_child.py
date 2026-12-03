"""Close only the newly referenced115 types in explicit legacy Android IO.

Calendar never admits an initial HOME controller. Its unrelated HOME ports reject
authority. Ordinary HOME compiles the two complete new production members; all
existing Android window/census ports and assertions remain unchanged.
"""
from pathlib import Path
import hashlib, importlib.util


def pin(raw):
    return dict(bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())


def need(ok, why):
    if not ok:
        raise RuntimeError('current116 fixture closure: ' + why)


def context(source):
    source = Path(source)
    helper = source/'tests/observation-diagnostics/run_host.py'
    spec = importlib.util.spec_from_file_location('current116_unchanged_member_reader', helper)
    h = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(h)
    path = source/'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java'
    raw = path.read_bytes()
    # Pin and invert the complete119 source only for the old identity check.
    # Extraction and all original dependency comparisons below still use raw.
    identity_raw = raw
    if pin(raw) == dict(bytes=1041678, sha256='6193703d697a410ab85889a0f63c0ced4f72f1a12408447c6aa775c1d742f200'):
        identity_raw, proof119 = h.source115_qualification()['candidate119_predecessor'](
            raw, str(path.relative_to(source)))
        need(proof119['whole_inverse_verified'] and proof119['whole_roundtrip_verified'],
             'complete119 Service identity proof and roundtrip')
    need(pin(identity_raw) == dict(bytes=1038647, sha256='6a12426e1a917d3d108aaaa5474ca76ef920015cffbb458bb727dc832fa505ec'),
         'complete actual116 Service, unchanged from115')
    prior, proof = h.source115_predecessor(raw, str(path.relative_to(source)))
    need(proof is not None, 'whole exact115 inverse with roundtrip')
    return raw.decode(), h, dict(source=dict(path=str(path), **pin(raw)), whole_source=proof,
                                author=dict(path=str(Path(__file__).resolve()), **pin(Path(__file__).read_bytes())))


CALENDAR_PORTS = '''
    // This calendar-only IO fixture has no HOME authority. The real private
    // identity type is compiled above; entering its HOME owner route refuses.
    private boolean xiaomiHomeOwner(ObservationRequest request){
        throw new AssertionError("HOME owner authority is unavailable in the calendar fixture");
    }
    private InitialHomeChildWindowCheck recheckInitialHomeImageChild(ObservationRequest request,ObservationProduct product,
            ObservationEventWatermark pairStart,StaleObservation failure){
        if(request.initialController==null)return null;
        throw new AssertionError("initial HOME child read authority is unavailable in the calendar fixture");
    }
'''


def calendar(source, path):
    actual, h, report = context(source)
    path = Path(path)
    original = path.read_text()
    type_anchor = '    private static final class InitialHomeChildWindowCheck {'
    body = h.body(actual, type_anchor)
    need(original.count(body) == 1, 'complete unchanged real private identity type already compiled')
    method_anchor = '    private InitialHomeChildWindowCheck recheckInitialHomeImageChild('
    method = h.body(actual, method_anchor)
    need('        if(request.initialController==null)return null;' in method,
         'exact production early return for the unavailable initial-HOME domain')
    before = '    final AtomicBoolean observationIoBusy=new AtomicBoolean();'
    after = '    static final AtomicBoolean observationIoBusy=new AtomicBoolean();'
    need(original.count(before) == 1 and after not in original
         and '    private static final java.util.concurrent.atomic.AtomicBoolean observationIoBusy=new java.util.concurrent.atomic.AtomicBoolean();' in actual,
         'one original clock/IO port with actual production static storage')
    need(method_anchor not in original and '    private boolean xiaomiHomeOwner(' not in original,
         'only absent unrelated HOME ABI ports may be added')
    current = original.replace(before, after, 1)
    at = current.rfind('}')
    current = current[:at] + CALENDAR_PORTS + current[at:]
    need(current.count(body) == 1 and current.replace(CALENDAR_PORTS, '', 1).replace(after, before, 1) == original,
         'whole original calendar fixture inverse and unchanged complete production type')
    path.write_text(current)
    report.update(schema='hepta.current116.calendar-initial-child-abi.v1',
        generated_before=pin(original.encode()), generated_after=pin(current.encode()),
        actual_private_type=pin(body.encode()), referenced_actual_recheck=pin(method.encode()),
        actual_recheck_executed=False, calendar_methods_replaced=False,
        initial_controller_remains_unavailable=True, new_home_authority=False,
        unsupported_owner_always_throws=True, nonnull_initial_controller_recheck_always_throws=True,
        static_io_storage_matches_actual_production=True, complete_fixture_inverse=True, phone_operations=0)
    return report


def ordinary(source, text):
    actual, h, report = context(source)
    original = text
    records = []
    added = []
    for anchor in ('    private static final class InitialHomeChildWindowCheck {',
                   '    private InitialHomeChildWindowCheck recheckInitialHomeImageChild('):
        body = h.body(actual, anchor)
        need(anchor not in text, 'one genuinely absent current115 complete member')
        compiled = body
        renames = 0
        if 'class InitialHomeChildWindowCheck' in anchor:
            need(body.count('HeptaAccessibilityService') == 2, 'only two enclosing type names')
            compiled = body.replace('HeptaAccessibilityService', 'ObserverPipelineHost')
            need(compiled.replace('ObserverPipelineHost', 'HeptaAccessibilityService') == body,
                 'complete alpha-rename inverse')
            renames = 2
        records.append(dict(anchor=anchor, production=pin(body.encode()), compiled=pin(compiled.encode()),
                            verbatim=renames == 0, enclosing_type_alpha_renames=renames))
        added.append(compiled)
    dependencies = []
    for anchor in ('    private boolean xiaomiHomeOwner(',
                   '    private NativeActionSnapshotCheck.Snapshot nativeXiaomiHomeSamplingSnapshot(',
                   '    private static String postEffectChildWindowFingerprint('):
        body = h.body(text, anchor)
        need(text.count(body) == 1, 'original complete owner or explicit Android IO dependency retained')
        dependencies.append(dict(anchor=anchor, compiled=pin(body.encode()), unchanged=True,
                                 actual_production_member=body == h.body(actual, anchor)))
    extension = '\n' + '\n'.join(added) + '\n'
    at = text.rfind('}')
    need(text[at:].strip() == '}', 'one enclosing complete observer class')
    text = text[:at] + extension + text[at:]
    need(text.replace(extension, '', 1) == original, 'full original ordinary fixture restored exactly')
    report.update(schema='hepta.current116.ordinary-initial-child-complete-members.v1',
        complete_new_members=records, original_dependencies=dependencies,
        generated_before=pin(original.encode()), generated_after=pin(text.encode()),
        complete_fixture_inverse=True, original_assertions_changed=False,
        existing_android_io_ports_unchanged=True, new_authority_created=False, phone_operations=0)
    return text, report


def calendar_static_access(source, output, paths):
    """Only qualify the same static IO field in two complete original case files."""
    source, output = Path(source), Path(output)
    original_paths = list(paths)
    records = []
    for relative in ('tests/native-calendar-date-fresh/NativeCalendarDateFreshHostTest.java',
                     'tests/native-calendar-runtime-adapter/NativeCalendarRuntimeAdapterHostTest.java'):
        path = source/relative
        need(original_paths.count(path) == 1, 'one original full calendar fixture compiler member')
        before = path.read_bytes()
        old = b'e.service.observationIoBusy.get()'
        new = b'HeptaAccessibilityService.observationIoBusy.get()'
        need(before.count(old) == 1 and new not in before, 'one exact legacy static access expression')
        after = before.replace(old, new, 1)
        need(after.replace(new, old, 1) == before, 'entire original fixture and every assertion preserved')
        generated = output/'current116-static-io'/path.name
        generated.parent.mkdir(parents=True, exist_ok=True)
        with generated.open('xb') as stream:
            stream.write(after)
        paths = [generated if p == path else p for p in paths]
        records.append(dict(original=dict(path=str(path), **pin(before)),
                            generated=dict(path=str(generated), **pin(after)),
                            whole_inverse_and_roundtrip=True, static_qualifier_only=True,
                            assertions_removed=0, assertions_rewritten=0))
    return paths, dict(schema='hepta.current116.calendar-static-fixture-expression.v1',
                       members=records, strict_compiler_warnings_unchanged=True, phone_operations=0)
