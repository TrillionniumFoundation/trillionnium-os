#!/usr/bin/env python3
"""Current actual private calendar ActionWork/final fence with explicit host IO ports.
Runs no historical standalone suite and no Phone/model. Old generation code is
reused only to extract current complete members; optional unrelated routes refuse.
"""
import argparse,ast,hashlib,importlib.util,json,os,subprocess,sys,time,traceback,textwrap
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'tools'))
import host_external_inputs as _host_inputs
sys.dont_write_bytecode=True
HERE=Path(__file__).resolve().parent
JDK=Path('/home/qq/hepta-razr-root1876-20261129/toolchains/jdk-17.0.21+9')
JAR=Path('/home/qq/hepta-razr-root1876-20261129/toolchains/json-20240303.jar')
P=Path('src/org/trillionnium/hepta/local')
def need(v,m):
 if not v:raise ValueError(m)
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 return _host_inputs.ref(Path(p).resolve())
def mod(p,n):
 s=importlib.util.spec_from_file_location(n,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def write(p,b):
 p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb') as f:f.write(b if isinstance(b,bytes) else b.encode())
def save(p,v):write(p,json.dumps(v,ensure_ascii=False,indent=2,allow_nan=False)+'\n')
def once(t,a,b):
 need(t.count(a)==1,'one fixed source splice '+a[:80]);return t.replace(a,b,1)
def source093_calendar_fixture_predecessor(raw):
    """Prove the complete updated compiler-only carrier; execute its actual bytes."""
    need(type(raw)is bytes,"complete calendar fixture author bytes")
    original=(9358,"809abbb17ef0cd94771ca86291dd9bc4c9eea6249ed546bd6b71e4c45bdf5637")
    identity=(len(raw),sha(raw))
    if identity==original:return raw.decode("utf-8"),None
    need(identity==(11412, 'a7cd2e510f43c63899e07f6645ee17f4935d149cc5f9d75d078eccbb216c5808'),"exact reviewed initial-window calendar compiler boundary")
    before=b" rewrite(l,t,'exclude exactly three unrelated manual-only methods')\n"
    after=b' rewrite(l,t,\'exclude exactly three unrelated manual-only methods\')\n # Calendar tests never enter the initial HOME admission branch. Keep its\n # lifecycle field permanently unavailable, with no budget constructor or method\n # that can manufacture an initial read, new deadline, gate or owner proof.\n initial_old="    static final class InitialNativeObservation {NativeAppSession nativeTask;BackgroundSession background;HeptaAccessibilityService.InitialObservationRetryProof retryProof;}"\n initial_new=initial_old.replace("{NativeAppSession","{final InitialNativeObservationWindow window=null;NativeAppSession",1)\n initial_port="""    static final class InitialNativeObservationWindow {\n        private InitialNativeObservationWindow(){\n            throw new AssertionError("initial read budget unavailable in calendar-only fixture");\n        }\n        long deadlineFor(Object controller,Object nativeTask,String task,Object authorization,\n                         BackgroundSession background,long taskDeadline,long started){\n            throw new AssertionError("initial read deadline unavailable in calendar-only fixture");\n        }\n        ObservationStabilityGate gate(long started,long deadline){\n            throw new AssertionError("initial read gate unavailable in calendar-only fixture");\n        }\n        void requireOriginal(Object service,Object controller,Object nativeTask,String task,Object authorization,\n                             BackgroundSession background,long taskDeadline){\n            throw new AssertionError("initial read owner unavailable in calendar-only fixture");\n        }\n    }\n"""\n if t.count(initial_old)!=1 or "InitialNativeObservationWindow" in t:\n  raise RuntimeError("one unchanged calendar-only initial lifecycle port required")\n extended=t.replace(initial_old,initial_port+initial_new,1)\n if extended.count(initial_port+initial_new)!=1 or extended.replace(initial_port+initial_new,initial_old,1)!=t:\n  raise RuntimeError("complete calendar Controller ABI inverse required")\n rewrite(l,extended,"explicit unavailable initial-window ABI; actual calendar/await members unchanged")\n'
    need(raw.count(after)==1,"one complete current initial-window boundary")
    prior=raw.replace(after,before,1)
    need((len(prior),sha(prior))==original,"complete prior calendar fixture author")
    need(prior.count(before)==1 and prior.replace(before,after,1)==raw,"whole calendar author roundtrip")
    return prior.decode("utf-8"),dict(current_bytes=len(raw),current_sha256=sha(raw),
        predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
        complete_inverse_and_roundtrip_verified=True,actual_current_author_executed=True,
        calendar_methods_changed=False,initial_window_authority_supplied=False)

def source093_ocr_fixture_predecessor(raw):
    """Proof-copy of reviewed generator ABI; OCR extraction still uses actual raw."""
    need(type(raw)is bytes,"complete OCR fixture author bytes required")
    current=(len(raw),sha(raw))
    original=(77516,"171f8e332e5e288a73b2035e2fa56092dae2a479b8a42c1069cd526cb83ec890")
    if current==original:return raw,None
    need(current==(79795,"9bda70509c417a1fadb6bb86319748128410ebc1de07eaea9809bcd94877b24d"),
         "exact complete093 fixture with only three reviewed initial ABI additions")
    edits=[(370, 370, 370, 388, '', '    # Only the ABI is added. This legacy carrier cannot submit any initial read.\n    initial_service_original=\'\'\'    void observeInitialNative(Object controller,Object nativeTask,String task,Object authorization,BackgroundSession background,\n            File directory,Cancellation cancel,long deadline,long taskDeadline,ObservationCallback callback,InitialObservationRetryProof proof){\n        throw new AssertionError("legacy fixture cannot submit an initial-native read");\n    }\n\'\'\'\n    initial_service_ports=\'\'\'    void observeInitialNative(Object controller,Object nativeTask,String task,Object authorization,BackgroundSession background,\n            File directory,Cancellation cancel,long deadline,long taskDeadline,ObservationCallback callback,InitialObservationRetryProof proof,\n            LocalTaskController.InitialNativeObservationWindow window){\n        throw new AssertionError("legacy fixture cannot submit a scoped initial-native read");\n    }\n\'\'\'\n    if fixture.count(initial_service_original)!=1:\n        raise RuntimeError(\'one original refusing initial Service endpoint required\')\n    previous_initial_fixture=fixture\n    fixture=fixture.replace(initial_service_original,initial_service_original+initial_service_ports,1)\n    if fixture.replace(initial_service_ports,\'\',1)!=previous_initial_fixture:\n        raise RuntimeError(\'initial Service ABI must preserve the complete legacy template\')\n'), (690, 691, 708, 710, '    final long expiresElapsed=-1;\n', '    // No valid lease creation clock exists here; actual initial-window admission must refuse.\n    final long createdElapsed=-1,expiresElapsed=-1;\n'), (883, 883, 902, 912, '', "    record['initial_observation_window_legacy_boundary']={\n        'complete_actual_controller_compiled':True,\n        'real_parameter_type':'LocalTaskController.InitialNativeObservationWindow',\n        'added_service_port_sha256':hashlib.sha256(initial_service_ports.encode()).hexdigest(),\n        'original_Service_template_unchanged':True,'existing_11_argument_endpoint_unchanged':True,\n        'all_new_initial_observation_endpoints_throw':True,\n        'background_creation_elapsed_ms':-1,'background_expiry_elapsed_ms':-1,\n        'valid_initial_lease_clock_manufactured':False,'initial_window_authority_available':False,\n        'actual_initial_window_behavior_qualified_here':False,\n        'original_scope_cases_and_assertions_unchanged':True}\n")]
    lines=raw.decode("utf-8").splitlines(True)
    for i1,i2,j1,j2,before,after in reversed(edits):
        need(lines[j1:j2]==after.splitlines(True),"complete current fixture inverse segment")
        lines[j1:j2]=before.splitlines(True)
    prior="".join(lines).encode("utf-8")
    need((len(prior),sha(prior))==original,"complete old fixture author restored")
    restored=prior.decode("utf-8").splitlines(True)
    for i1,i2,j1,j2,before,after in reversed(edits):
        need(restored[i1:i2]==before.splitlines(True),"complete fixture forward segment")
        restored[i1:i2]=after.splitlines(True)
    need("".join(restored).encode("utf-8")==raw,"whole current fixture roundtrip")
    return prior,dict(current_bytes=len(raw),current_sha256=sha(raw),
        predecessor_bytes=len(prior),predecessor_sha256=sha(prior),inverse_operations=3,
        whole_source_inverse_verified=True,whole_source_roundtrip_verified=True,
        actual_OCR_literals_extracted=True,historical_fixture_executed=False)

# Whole-source proof copies only. Generated classes/literals still use current raw authors.
_SOURCE094_FIXTURE_CHAINS=json.loads("{\"calendar\":[{\"current\":[14330,\"e432abf2493becb7ce4d386123f665543ba77cf58075bf067fc787e0fe8ab6cf\"],\"prior\":[12866,\"47d18edc81664235af81b0a4f1d5cc6f3e77e11e06599138422d27b92b7fd561\"],\"edits\":[[\" h=O/'runtime-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java';t=h.read_text()\\n additions=[]\\n\",\" h=O/'runtime-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java';t=h.read_text()\\n # These original Graph value declarations have no builders in this pixel-only\\n # fixture. Null nodes/windows keep the actual census helper unavailable.\\n service_source=S/PKG/'HeptaAccessibilityService.java'\\n graph_fields=(\\\"        List<NativeActionSnapshotCheck.Node> nativeActionBuilding,nativeActionNodes;\\\\n\\\"\\n  \\\"        Map<String,Object> nativeActionWindows;int nativeActionText,nativeActionBytes,nativeActionWidth,nativeActionHeight;\\\\n\\\"\\n  \\\"        String nativeActionTaskId,nativeActionAuthorizationSha,nativeActionSelectionSha,nativeActionTargetSha,nativeActionGoalSha;\\\\n\\\")\\n for declaration in graph_fields.splitlines(True):\\n  if service_source.read_text().count(declaration)!=1:\\n   raise RuntimeError(\\\"exact current Graph native value declaration required\\\")\\n graph_anchor='    static final class Graph {\\\\n'\\n if t.count(graph_anchor)!=1 or graph_fields in t:\\n  raise RuntimeError(\\\"one original calendar synthetic Graph boundary required\\\")\\n graph_with_fields=t.replace(graph_anchor,graph_anchor+graph_fields,1)\\n if graph_with_fields.replace(graph_anchor+graph_fields,graph_anchor,1)!=t:\\n  raise RuntimeError(\\\"complete calendar Graph value ABI inverse required\\\")\\n t=graph_with_fields\\n originals.append(service_source)\\n extracted.append(dict(source=ref(service_source),anchor='Graph/native census value declarations',\\n  bytes=len(graph_fields.encode()),sha256=sha(graph_fields.encode()),verbatim_declarations=True,\\n  native_nodes_and_windows_remain_null=True))\\n additions=[]\\n\"]],\"cas\":{\"path\":\"/home/alex/hepta-razr-root1876-20261129/host185-current094-r2/calendar-current-members-r2/CAS.json\",\"bytes\":926,\"sha256\":\"d3faa8b414462f1e1e4025f14c14d0251d99547d868198063cfc9ab0d982be8d\"}},{\"current\":[12866,\"47d18edc81664235af81b0a4f1d5cc6f3e77e11e06599138422d27b92b7fd561\"],\"prior\":[11412,\"a7cd2e510f43c63899e07f6645ee17f4935d149cc5f9d75d078eccbb216c5808\"],\"edits\":[[\" rewrite(l,extended,\\\"explicit unavailable initial-window ABI; actual calendar/await members unchanged\\\")\\n\",\" # Preserve the actual private diagnostic carrier declarations. Calendar fixtures\\n # never enable capture ownership; their default false/null state remains.\\n controller_source=S/PKG/'LocalTaskController.java'\\n capture_fields=(\\\"    private final Object failedCaptureLock=new Object();\\\\n\\\"\\n  \\\"    private HeptaAccessibilityService.FailedCaptureDiagnostic pendingFailedCaptureDiagnostic;\\\\n\\\"\\n  \\\"    private boolean failedCaptureAccepting;private Object failedCaptureAuthorization;private String failedCaptureTask;\\\\n\\\")\\n if controller_source.read_text().count(capture_fields)!=1 or capture_fields in extended:\\n  raise RuntimeError(\\\"one exact current Controller private capture field block required\\\")\\n at=extended.rfind('}')\\n if at<0:raise RuntimeError(\\\"complete calendar Controller class required\\\")\\n carrier=extended[:at]+capture_fields+extended[at:]\\n if carrier.count(capture_fields)!=1 or carrier.replace(capture_fields,'',1)!=extended:\\n  raise RuntimeError(\\\"complete calendar private carrier inverse required\\\")\\n originals.append(controller_source)\\n extracted.append(dict(source=ref(controller_source),anchor='failedCaptureLock/private carrier declarations',\\n  bytes=len(capture_fields.encode()),sha256=sha(capture_fields.encode()),verbatim=True,\\n  accepting_remains_default_false=True))\\n rewrite(l,carrier,\\\"actual private diagnostic carrier plus unavailable initial-window ABI; actual calendar/await members unchanged\\\")\\n\"],[\" for a in ['    private static Map<String,Object> observationDiagnosticWatermark(',\\n\",\" for a in ['    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(',\\n  '    private boolean postEffectCompleteContentRecheck(',\\n  '    private static Map<String,Object> observationDiagnosticWatermark(',\\n\"]],\"cas\":{\"path\":\"/home/alex/hepta-razr-root1876-20261129/host185-current094-r2/calendar-current-members-r1/CAS.json\",\"bytes\":926,\"sha256\":\"2e3f751510182b515f7095266c54a105db5192ea07365cc642fd42f599ddd6fe\"}}],\"ocr\":[{\"current\":[81669,\"99eeb78b3defe5273f04c328fc2d5d9049af9c24ce9f6ed9a507a1a844c6ecd5\"],\"prior\":[79795,\"9bda70509c417a1fadb6bb86319748128410ebc1de07eaea9809bcd94877b24d\"],\"edits\":[[\"    ocr_service_ports='''\",\"    failed_capture_ports='''    /** Type-only boundary: no encoded image, request or private ownership token exists here. */\\n    static final class FailedCaptureDiagnostic {\\n        final File path=null;final String request=null,digest=null;\\n        private FailedCaptureDiagnostic(){throw unavailable();}\\n        private static UnsupportedOperationException unavailable(){\\n            return new UnsupportedOperationException(\\\"No failed-capture token or file authority in legacy qualification fixture\\\");\\n        }\\n        synchronized boolean claim(Object controller,Object authorization,String task,File directory,\\n                                   BackgroundSession background,long deadline){throw unavailable();}\\n        synchronized Map<String,Object> terminal(Object controller,Object authorization,String task,File directory){throw unavailable();}\\n        synchronized void verifyOriginal(MobiMindPrivateFiles.Read original)throws Exception{throw unavailable();}\\n        synchronized void commit(){throw unavailable();}\\n        synchronized void close(){throw unavailable();}\\n    }\\n'''\\n    ocr_service_ports='''\"],[\"marker+search_io_ports+calendar_io_ports+manual_io_ports+ocr_service_ports+post_effect_cleanup_ports+post_effect_cleanup\",\"marker+search_io_ports+calendar_io_ports+manual_io_ports+ocr_service_ports+failed_capture_ports+post_effect_cleanup_ports+post_effect_cleanup\"],[\"    record['initial_observation_window_legacy_boundary']={\",\"    record['failed_capture_legacy_boundary']={\\n        'complete_actual_controller_compiled':True,\\n        'complete_actual_observation_callback_compiled':True,\\n        'actual_private_producer_type_sha256':hashlib.sha256(java_method(s,'    static final class FailedCaptureDiagnostic {').encode()).hexdigest(),\\n        'added_service_type_port_sha256':hashlib.sha256(failed_capture_ports.encode()).hexdigest(),\\n        'constructor_private_and_all_endpoints_throw':True,\\n        'path_request_digest_are_final_null':True,\\n        'original_Service_template_unchanged':True,\\n        'token_ownership_or_file_authority_available':False,\\n        'actual_png_lifecycle_behavior_qualified_here':False,\\n        'original_scope_cases_and_assertions_unchanged':True}\\n    record['initial_observation_window_legacy_boundary']={\"]],\"cas\":{\"path\":\"/home/alex/hepta-razr-root1876-20261129/host185094-shared-fixture-abi-r1/CAS.json\",\"bytes\":1108,\"sha256\":\"b3eddad0324ebdd3bf5543d7280fc02b12f84d4df813edf6a402fa7dfc400b4f\"}}]}")
def source094_fixture_prefix(raw,name):
    need(type(raw)is bytes,"complete current094 fixture author bytes")
    chain=_SOURCE094_FIXTURE_CHAINS[name]
    if [len(raw),sha(raw)]!=chain[0]["current"]:return raw,None
    current=raw;steps=[]
    for stage in chain:
        need([len(current),sha(current)]==stage["current"],"exact current094 fixture chain member")
        prior=current
        for old,new in reversed(stage["edits"]):
            old=old.encode("utf-8");new=new.encode("utf-8")
            need(prior.count(new)==1,"one complete094 fixture inverse anchor")
            prior=prior.replace(new,old,1)
        need([len(prior),sha(prior)]==stage["prior"],"whole predecessor source bytes")
        forward=prior
        for old,new in stage["edits"]:
            old=old.encode("utf-8");new=new.encode("utf-8")
            need(forward.count(old)==1,"one complete094 fixture forward anchor")
            forward=forward.replace(old,new,1)
        need(forward==current,"whole current094 fixture roundtrip")
        steps.append(dict(current_bytes=len(current),current_sha256=sha(current),
            predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
            reviewed_cas=stage["cas"],complete_inverse_and_roundtrip_verified=True))
        current=prior
    return current,dict(schema="hepta.calendar094.complete-fixture-predecessor.v1",
        current_bytes=len(raw),current_sha256=sha(raw),steps=steps,
        actual_current_author_executed=True,historical_fixture_executed=False,
        calendar_assertions_changed=False,new_authority_supplied=False)
def source094_calendar_fixture_predecessor(raw):
    # Complete reviewed104 inverse is a proof copy; main still executes at.
    current104={'current': {'bytes': 18178, 'sha256': '3ec5919daa99c546f70b38684f3def45a33f51c7f3c2daae4304bf5bdc67348b'}, 'prior': {'bytes': 17266, 'sha256': '3e39f7bd2c2c3da94a22e54ca6153f8bb1b522d115cadfb6b751b63ea6ab6a51'}, 'splices': [{'before': ' additions=[]\n', 'after': " actual_initial_discard=member('HeptaAccessibilityService.java','    private boolean initialXiaomiHomeTermDiscard(')\n if 'if(request.initialController==null||' not in actual_initial_discard:\n  raise RuntimeError('actual104 first refusing initial-HOME predicate required')\n extracted[-1].update(verbatim=False,actual_member_executed=False,calendar_only_early_false_and_otherwise_throw_port=True)\n additions=[]\n"}, {'before': '    private Map<String,Object> nativeCtripHomePair(ObservationRequest request,ObservationProduct product,Graph graph,boolean publication){\n', 'after': '    // The calendar-only fixture has no initial controller. Preserve that actual\n    // first false condition; no HOME retry/history proof can be manufactured.\n    private boolean initialXiaomiHomeTermDiscard(ObservationRequest request,ObservationProduct product,\n            StaleObservation failure,ObservationEventWatermark start){\n        if(request.initialController==null)return false;\n        throw new AssertionError("initial HOME discarded-capture permission is unavailable in this calendar fixture");\n    }\n    private Map<String,Object> nativeCtripHomePair(ObservationRequest request,ObservationProduct product,Graph graph,boolean publication){\n'}]}
    if (len(raw),sha(raw))==(current104["current"]["bytes"],current104["current"]["sha256"]):
        prior=raw
        for edit in reversed(current104["splices"]):
            before=edit["before"].encode();after=edit["after"].encode()
            need(prior.count(after)==1,"one exact104 calendar author inverse span")
            prior=prior.replace(after,before,1)
        need((len(prior),sha(prior))==(current104["prior"]["bytes"],current104["prior"]["sha256"]),
             "whole103 calendar author restored before its original null-port inverse")
        forward=prior
        for edit in current104["splices"]:
            before=edit["before"].encode();after=edit["after"].encode()
            need(forward.count(before)==1,"one exact104 calendar author forward span")
            forward=forward.replace(before,after,1)
        need(forward==raw,"whole104 calendar author roundtrip")
        result,previous=source094_calendar_fixture_predecessor(prior)
        return result,dict(schema="hepta.calendar104.initial-home-unavailable-whole-author.v1",
            current_bytes=len(raw),current_sha256=sha(raw),predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
            whole_inverse_and_roundtrip=True,actual_current_author_executed=True,historical_fixture_executed=False,
            original_calendar_cases_unchanged=True,new_optional_authority_supplied=False,previous_qualification=previous)
    if (len(raw),sha(raw))==(17266, '3e39f7bd2c2c3da94a22e54ca6153f8bb1b522d115cadfb6b751b63ea6ab6a51'):
        prior=raw;edits=[(" h=O/'runtime-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java';t=h.read_text()\n", ' h=O/\'runtime-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java\';t=h.read_text()\n # These read-only null fields only close the already refusing calendar port.\n # They cannot create a profile window, target package or retry identity.\n identity_old=\'    static final class NativeReadIdentity {NativeReadIdentity(Graph g){throw new AssertionError("native retry identity unavailable");}boolean matches(Graph g){return false;}}\'\n identity_new=\'    static final class NativeReadIdentity {final Object profileWindow=null;final String packageName=null;NativeReadIdentity(Graph g){throw new AssertionError("native retry identity unavailable");}boolean matches(Graph g){return false;}}\'\n if t.count(identity_old)!=1 or identity_new in t:\n  raise RuntimeError(\'one exact rejecting calendar identity port required\')\n before_identity=t;t=t.replace(identity_old,identity_new,1)\n if t.count(identity_new)!=1 or t.replace(identity_new,identity_old,1)!=before_identity:\n  raise RuntimeError(\'whole calendar identity port inverse required\')\n')]
        for before,after in reversed(edits):
            before=before.encode();after=after.encode()
            need(prior.count(after)==1,"one exact null-only calendar identity port")
            prior=prior.replace(after,before,1)
        need((len(prior),sha(prior))==(16324, 'db5355488e60bc65d119775b653d01cf971c080bb8660e7a038e26f4aaed0689'),"whole previous calendar adapter restored")
        forward=prior
        for before,after in edits:
            before=before.encode();after=after.encode()
            need(forward.count(before)==1,"one exact calendar null-port forward span")
            forward=forward.replace(before,after,1)
        need(forward==raw,"whole current calendar null-port roundtrip")
        result,previous=source094_calendar_fixture_predecessor(prior)
        return result,dict(schema="hepta.calendar098.final-null-port-whole-author.v1",
            current_bytes=len(raw),current_sha256=sha(raw),predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
            whole_inverse_and_roundtrip=True,actual_current_author_executed=True,
            original_calendar_cases_unchanged=True,new_optional_authority_supplied=False,
            profile_window_final_null=True,package_name_final_null=True,
            historical_fixture_executed=False,previous_qualification=previous)
    if (len(raw),sha(raw))==(16324, 'db5355488e60bc65d119775b653d01cf971c080bb8660e7a038e26f4aaed0689'):
        prior=raw;edits=[("  '    private boolean postEffectCompleteContentRecheck(',\n", "  '    private static boolean postEffectKnownContentHandoff(',\n  '    private boolean postEffectCompleteContentRecheck(',\n"), (' rewrite(l,carrier,"actual private diagnostic carrier plus unavailable initial-window ABI; actual calendar/await members unchanged")\n', ' # A private census carrier is already unconstructible in this calendar-only\n # fixture. Its newly referenced retention ABI must not manufacture diagnostics.\n census_port="""    private void retainFailedCensusDiagnostic(FailedCensusDiagnostic next){\n        throw new AssertionError("private census diagnostic retention is unavailable in the calendar-only fixture");\n    }\n"""\n if \'    private void retainFailedCensusDiagnostic(\' in carrier:\n  raise RuntimeError("calendar fixture already declares a census retention port")\n census_at=carrier.rfind(\'}\')\n if census_at<0:raise RuntimeError("complete calendar Controller class required for refusing census ABI")\n with_census_port=carrier[:census_at]+census_port+carrier[census_at:]\n if with_census_port.count(census_port)!=1 or with_census_port.replace(census_port,\'\',1)!=carrier:\n  raise RuntimeError("complete calendar refusing census ABI inverse required")\n carrier=with_census_port\n rewrite(l,carrier,"actual private diagnostic carrier plus unavailable initial-window ABI; actual calendar/await members unchanged")\n'), ('    private PostEffectSamplingRetry postEffectFormSealRetryCandidate(ObservationRequest request,\n            ObservationProduct product,Graph after){\n', '    private PostEffectSamplingRetry postEffectPixelChildRetryCandidate(ObservationRequest request,\n            ObservationProduct product,PostEffectChildWindowCheck checked){\n        if(checked==null||!(request.postEffectPermit instanceof NativeAppSession.PostEffectReadPermit))return null;\n        throw new AssertionError("pixel child retry authority is unavailable in the calendar-only fixture");\n    }\n    private PostEffectSamplingRetry postEffectPixelChildRetryReady(ObservationRequest request,ObservationProduct product,long now){\n        if(product.pixelChildRetry==null)return null;\n        throw new AssertionError("pixel child retry readiness is unavailable in the calendar-only fixture");\n    }\n    private void failObservation(ObservationRequest request,String error,boolean plainUserMessage){\n        if(!plainUserMessage)\n            throw new AssertionError("private failure diagnostics are unavailable in the calendar-only fixture");\n        failObservation(request,error);\n    }\n    private PostEffectSamplingRetry postEffectFormSealRetryCandidate(ObservationRequest request,\n            ObservationProduct product,Graph after){\n')]
        for before,after in reversed(edits):
            before=before.encode();after=after.encode()
            need(prior.count(after)==1,"one exact current098 optional calendar ABI span")
            prior=prior.replace(after,before,1)
        need((len(prior),sha(prior))==(14330, 'e432abf2493becb7ce4d386123f665543ba77cf58075bf067fc787e0fe8ab6cf'),"whole original calendar author restored")
        forward=prior
        for before,after in edits:
            before=before.encode();after=after.encode()
            need(forward.count(before)==1,"one exact calendar ABI forward span")
            forward=forward.replace(before,after,1)
        need(forward==raw,"whole current098 calendar author roundtrip")
        result,old=source094_calendar_fixture_predecessor(prior)
        return result,dict(schema="hepta.calendar098.optional-abi-whole-author.v1",
            current_bytes=len(raw),current_sha256=sha(raw),predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
            whole_inverse_and_roundtrip=True,actual_current_author_executed=True,
            original_calendar_cases_unchanged=True,new_optional_authority_supplied=False,
            historical_fixture_executed=False,original094_qualification=old)
    prior,proof=source094_fixture_prefix(raw,"calendar")
    result,old=source093_calendar_fixture_predecessor(prior)
    if proof is None:return result,old
    proof["original093_qualification"]=old
    return result,proof


def source095_json_fixture_predecessor(raw):
    if type(raw)is bytes and (len(raw),sha(raw))==(83687, 'f1116ba82044ab62589370ef7f543e5a090f814d48baf8d5cb2862042866acbd'):
        actual119=raw;edits119=json.loads('[{"after":"    # Actual119 adds the Controller lifetime call and two immutable Guard\\n    # field types. This old non-native fixture still cannot construct a Guard\\n    # or bind a lifetime: the new method and original constructors throw.\\n    guard119_anchor=\'        private ActionGuard(){throw unavailable();}\'\\n    if calendar_nas_raw.count(guard119_anchor)!=1:\\n        raise RuntimeError(\'one original private refusing ActionGuard constructor\')\\n    calendar_nas_raw=calendar_nas_raw.replace(guard119_anchor,\\n        \'        final NativeAppEvidence.Installed installed=null;\\\\n\'\\n        \'        final NativeAppEvidence.Frame frame=null;\\\\n\'+guard119_anchor,1)\\n    back_nas_ports += \'    void bindOrderPreviewLifetime(BackgroundSession background,long taskDeadline,long now){throw unavailable();}\\\\n\'\\n    city_nas_ports=\'\'\'    /** Type-only city diagnostic ABI: this fixture cannot capture or certify a page. */\\n","before":"    city_nas_ports=\'\'\'    /** Type-only city diagnostic ABI: this fixture cannot capture or certify a page. */\\n","count":1}]')
        for e in reversed(edits119):
            before,after=e['before'].encode(),e['after'].encode()
            need(raw.count(after)==e['count'],'complete119 refusing ABI inverse seam')
            raw=raw.replace(after,before,e['count'])
        need((len(raw),sha(raw))==(82899,'a7b33579dab472fd1dc3a068252fb2086a5b6f79ee5704a2ed5d91ed47c55b5b'),
             'whole exact118 fixture author restored')
        forward=raw
        for e in edits119:
            before,after=e['before'].encode(),e['after'].encode()
            need(forward.count(before)==e['count'],'complete119 refusing ABI forward seam')
            forward=forward.replace(before,after,e['count'])
        need(forward==actual119,'whole119 fixture roundtrip')
        result,old=source095_json_fixture_predecessor(raw)
        return result,dict(schema='hepta.current119.calendar-OCR-fixture-ABI-proof.v1',
            current_bytes=len(actual119),current_sha256=sha(actual119),
            predecessor_bytes=len(raw),predecessor_sha256=sha(raw),
            whole_inverse_and_roundtrip=True,actual_current_OCR_literals_extracted=True,
            historical_fixture_executed=False,production_changed=False,original118_qualification=old)
    if type(raw)is bytes and (len(raw),sha(raw))==(82899,"a7b33579dab472fd1dc3a068252fb2086a5b6f79ee5704a2ed5d91ed47c55b5b"):
        # Qualification copy only. The actual current raw author still supplies
        # both unchanged OCR literals below; no historical fixture is executed.
        seams=[('# Copy all three complete production methods verbatim;', '# Copy all four complete production methods verbatim;'), ("        '    private static long strictLong(JSONObject value,String key)throws Exception{',", "        '    private static int strictInt(JSONObject value,String key)throws Exception{',\n        '    private static long strictLong(JSONObject value,String key)throws Exception{',"), ("'import org.json.JSONObject;\\nimport java.io.IOException;',1)", "'import org.json.JSONObject;\\nimport java.io.IOException;\\nimport org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery;',1)")]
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
    if type(raw)is bytes and (len(raw),sha(raw))==(82730,"3dc01204787f0968d24c9a6b81c84e29626a8fbfc1384466438a3978631398ae"):
        # A proof copy of the three reviewed114 host graphics-source checks.
        # The actual82730 source remains the AST input for both OCR literals.
        edits=[('    graphics_raw=graphics_source.read_bytes()', "    graphics_current=graphics_source.read_bytes()\n    provenance114=__import__('runpy').run_path(str(source/'tools/current114_provenance.py'))\n    graphics_raw,graphics114_proof=provenance114['host'](graphics_current,'tests/native-calendar-projection/run_host.py')"), ("    if graphics_source.read_bytes()!=graphics_raw:raise RuntimeError('host graphics source changed')", "    if graphics_source.read_bytes()!=graphics_current:raise RuntimeError('host graphics source changed')"), ("        'graphics_literal_source':{'path':str(graphics_source),'bytes':len(graphics_raw),\n            'sha256':hashlib.sha256(graphics_raw).hexdigest()},", "        'graphics_literal_source':{'path':str(graphics_source),'bytes':len(graphics_current),\n            'sha256':hashlib.sha256(graphics_current).hexdigest()},\n        'graphics_literal_actual114_source_proof':graphics114_proof,")]
        prior=raw
        for before,after in reversed(edits):
            before,after=before.encode(),after.encode()
            need(prior.count(after)==1,"one complete current114 fixture inverse seam")
            prior=prior.replace(after,before,1)
        need((len(prior),sha(prior))==(82430,"2d57e40c723c6d47813051d3f545f2fccdd5ca1fc321e458e47a57a1500a8225"),
             "complete prior111 fixture author restored")
        forward=prior
        for before,after in edits:
            before,after=before.encode(),after.encode()
            need(forward.count(before)==1,"one complete current114 fixture forward seam")
            forward=forward.replace(before,after,1)
        need(forward==raw,"whole current114 fixture inverse and forward roundtrip")
        result,old=source095_json_fixture_predecessor(prior)
        return result,dict(schema="hepta.current114.calendar-OCR-fixture-author-proof.v1",
            current_bytes=len(raw),current_sha256=sha(raw),predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
            exact_host_author_splices=3,whole_inverse_and_roundtrip=True,
            actual_current_OCR_literals_extracted=True,historical_fixture_executed=False,
            production_changed=False,original111_qualification=old)
    if type(raw)is bytes and (len(raw),sha(raw))==(82430,"2d57e40c723c6d47813051d3f545f2fccdd5ca1fc321e458e47a57a1500a8225"):
        # Proof copy only: current actual author and its actual OCR literals stay
        # executed. Retain every historical inverse/roundtrip check below.
        seams=[("cleanup_marker+'final PublicProfileBusinessRecoveryClient.Receipt businessRecovery=null;'", "cleanup_marker+'final PublicProfileBusinessRecoveryClient.Receipt businessRecovery=null;final PublicProfileBusinessRecoveryClient.LiveReceipt businessLiveRecovery=null;'"), ('    static final class Receipt {\n        final Request request=null;\n        private Receipt(){throw unavailable();}\n        String receiptSha256(){throw unavailable();}\n        void requirePersisted(){throw unavailable();}\n        void requireOriginals(boolean leasePresent){throw unavailable();}\n    }\n', '    static final class Receipt {\n        final Request request=null;\n        private Receipt(){throw unavailable();}\n        String receiptSha256(){throw unavailable();}\n        void requirePersisted(){throw unavailable();}\n        void requireOriginals(boolean leasePresent){throw unavailable();}\n    }\n    static final class LiveReceipt {\n        final Request request=null;\n        private LiveReceipt(){throw unavailable();}\n        String receiptSha256(){throw unavailable();}\n        void requirePersisted(){throw unavailable();}\n        void requireOriginals(boolean leasePresent){throw unavailable();}\n    }\n'), ("          'ConservativeTokenBudget','AppCatalogueRanker','ObservedTextProjection','ObservedTransitionProjection',", "          'ConservativeTokenBudget','MobiNotesCreatePrompt','AppCatalogueRanker','ObservedTextProjection','ObservedTransitionProjection',"), ("    record['observed_page_facts_compiler_dependencies'] = facts_record", "    record['current111_live_receipt_type_boundary']={'business_live_receipt_final_null':True,'private_constructor_and_all_endpoints_throw':True,'live_recovery_behavior_tested_here':False,'actual_service_reconciliation_branches_retained':True}\n    record['observed_page_facts_compiler_dependencies'] = facts_record")]
        prior=raw
        for before,after in reversed(seams):
            before,after=before.encode(),after.encode()
            need(prior.count(after)==1,"one exact current111 inactive receipt/dependency author seam")
            prior=prior.replace(after,before,1)
        need((len(prior),sha(prior))==(81771,"282ae55217fd7ce94924c8ce1e26f16c8a84cc7203b5f47b4187b44fff640927"),
             "complete prior qualification fixture author restored")
        forward=prior
        for before,after in seams:
            before,after=before.encode(),after.encode()
            need(forward.count(before)==1,"one exact current111 author forward seam")
            forward=forward.replace(before,after,1)
        need(forward==raw,"whole current111 qualification author roundtrip")
        result,old=source095_json_fixture_predecessor(prior)
        return result,dict(schema="hepta.current111.calendar-fixture-author-proof.v1",
            current_bytes=len(raw),current_sha256=sha(raw),predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
            exact_host_author_splices=4,whole_inverse_and_roundtrip=True,
            actual_current_author_and_OCR_literals_executed=True,
            inactive_live_receipt_final_null=True,all_live_receipt_endpoints_throw=True,
            actual_MobiNotesCreatePrompt_compiled=True,historical_fixture_executed=False,
            original095_qualification=old)
    if (len(raw),sha(raw))==(81771,"282ae55217fd7ce94924c8ce1e26f16c8a84cc7203b5f47b4187b44fff640927"):
        current=b"638bafa4e15a9a622d91b28d3f17ceb5770f2b0623fdac88e725a119e0baed49"
        original=b"72413d7c1b1da3bc1cf59de30ac465d6d8daa8d92c801f89a8657a965d17a6f3"
        need(raw.count(current)==1,"one exact private-tmp graphics author identity")
        prior=raw.replace(current,original,1)
        need((len(prior),sha(prior))==(81771,"ae5688402aadd80d96209ce80ba89b7a0664930e2fc4bfc5ed5d2b81c9480f62"),"whole original JSON fixture author restored")
        need(prior.count(original)==1 and prior.replace(original,current,1)==raw,"complete graphics identity roundtrip")
        result,old=source095_json_fixture_predecessor(prior)
        return result,dict(schema="hepta.calendar098.graphics-identity-whole-author.v1",
            current_bytes=len(raw),current_sha256=sha(raw),predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
            whole_inverse_and_roundtrip=True,identity_literal_only=True,
            actual_OCR_literals_extracted=True,historical_fixture_executed=False,original095_qualification=old)
    """Retain the full original JSON fixture; only a standard overload was added."""
    need(type(raw)is bytes,"complete current095 JSON fixture author")
    prior_pin=(81684,"18295305a5dc2f452f8c035d603ce2776ea1804ac239f160368cac0c6bbe706c")
    if (len(raw),sha(raw))==prior_pin:return source095_ocr_fixture_predecessor(raw)
    need((len(raw),sha(raw))==(81771, 'ae5688402aadd80d96209ce80ba89b7a0664930e2fc4bfc5ed5d2b81c9480f62'),"exact current095 standard optional-boolean ABI")
    edits=[(b'    # Local JSON compiler copies add only the two standard typed optional\n    # accessors used by the actual BACK receipt reader. Shared fixtures are\n', b'    # Local JSON compiler copies add only three standard typed optional\n    # accessors used by actual BACK receipt and frozen-census readers. Shared fixtures are\n'), (b"            '    public JSONArray optJSONArray(String key){try{return getJSONArray(key);}catch(JSONException missingOrWrongType){return null;}}\\n'),\n", b"            '    public JSONArray optJSONArray(String key){try{return getJSONArray(key);}catch(JSONException missingOrWrongType){return null;}}\\n    public boolean optBoolean(String key){return optBoolean(key,false);}\\n'),\n")]
    prior=raw
    for before,after in reversed(edits):
        need(prior.count(after)==1,"one complete current JSON accessor edit")
        prior=prior.replace(after,before,1)
    need((len(prior),sha(prior))==prior_pin,"complete previous shared author restored")
    forward=prior
    for before,after in edits:
        need(forward.count(before)==1,"one complete original JSON accessor edit")
        forward=forward.replace(before,after,1)
    need(forward==raw,"whole JSON accessor author roundtrip")
    result,old=source095_ocr_fixture_predecessor(prior)
    return result,dict(current_bytes=len(raw),current_sha256=sha(raw),
        predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
        whole_source_inverse_verified=True,whole_source_roundtrip_verified=True,
        original_JSON_fixtures_unchanged=True,optional_boolean_delegates_original_false_fallback=True,
        actual_OCR_literals_extracted=True,historical_fixture_executed=False,
        original095_overload_qualification=old)

def source095_ocr_fixture_predecessor(raw):
    """Proof inverse for the complete overload anchor; real literals use current raw."""
    need(type(raw)is bytes,"complete current095 shared fixture bytes")
    current=(len(raw),sha(raw))
    prior_pin=(81669,"99eeb78b3defe5273f04c328fc2d5d9049af9c24ce9f6ed9a507a1a844c6ecd5")
    if current==prior_pin:return source094_ocr_fixture_predecessor(raw)
    need(current==(81684, '18295305a5dc2f452f8c035d603ce2776ea1804ac239f160368cac0c6bbe706c'),"exact current095 overload-only shared fixture author")
    before=b"        '    private void notePostEffectSamplingEvent(')\n"
    after=b"        '    private void notePostEffectSamplingEvent(int displayId){')\n"
    need(raw.count(after)==1,"one complete current095 overload extraction anchor")
    prior=raw.replace(after,before,1)
    need((len(prior),sha(prior))==prior_pin,"whole actual094 shared fixture restored")
    need(prior.count(before)==1 and prior.replace(before,after,1)==raw,
         "whole current095 shared fixture roundtrip")
    result,old=source094_ocr_fixture_predecessor(prior)
    return result,dict(current_bytes=len(raw),current_sha256=sha(raw),
        predecessor_bytes=len(prior),predecessor_sha256=sha(prior),
        whole_source_inverse_verified=True,whole_source_roundtrip_verified=True,
        exact_overload_anchor_only=True,actual_OCR_literals_extracted=True,
        historical_fixture_executed=False,original094_qualification=old)

def source094_ocr_fixture_predecessor(raw):
    prior,proof=source094_fixture_prefix(raw,"ocr")
    result,old=source093_ocr_fixture_predecessor(prior)
    if proof is None:return result,old
    proof["original093_qualification"]=old
    return result,proof

def source094_graph_field_union(parser,before,after):
    """Keep the final-action Graph's existing values; add only three missing fields."""
    anchor="    static final class Graph {"
    header=anchor+"\n"
    existing=("        List<NativeActionSnapshotCheck.Node> nativeActionNodes;\n"
        "        Map<String,Object> nativeActionWindows;int nativeActionWidth,nativeActionHeight;long nativeActionCapturedAt;\n"
        "        String nativeActionTaskId,nativeActionAuthorizationSha,nativeActionSelectionSha,nativeActionTargetSha,nativeActionGoalSha;\n")
    inserted=("        List<NativeActionSnapshotCheck.Node> nativeActionBuilding,nativeActionNodes;\n"
        "        Map<String,Object> nativeActionWindows;int nativeActionText,nativeActionBytes,nativeActionWidth,nativeActionHeight;\n"
        "        String nativeActionTaskId,nativeActionAuthorizationSha,nativeActionSelectionSha,nativeActionTargetSha,nativeActionGoalSha;\n")
    missing=("        List<NativeActionSnapshotCheck.Node> nativeActionBuilding;\n"
        "        int nativeActionText,nativeActionBytes;\n")
    need(before.count(header)==1 and before.count(existing)==1,"one complete original final-action Graph value block")
    need(missing not in before and inserted not in before,"original final-action Graph lacks only new declarations")
    generated=parser.body(after,anchor)
    expected=once(before,header,header+inserted)
    need(generated==expected,"shared adapter changed only the exact added Graph declaration block")
    merged=once(before,header,header+missing)
    need(once(merged,header+missing,header)==before,"complete original Graph inverse")
    need(once(once(merged,header+missing,header),header,header+inserted)==generated,"complete shared Graph roundtrip")
    out=once(after,generated,merged)
    return out,dict(schema="hepta.calendar094.final-action-graph-field-union.v1",
        complete_original_graph=before,complete_shared_adapter_graph=generated,complete_final_graph=merged,
        original_graph_sha256=sha(before.encode()),shared_graph_sha256=sha(generated.encode()),
        final_graph_sha256=sha(merged.encode()),complete_inverse_and_roundtrip_verified=True,
        existing_original_fields_and_methods_unchanged=True,
        missing_declarations_only=["nativeActionBuilding","nativeActionText","nativeActionBytes"],
        existing_values_not_reinitialized=True,no_new_authority=True)

def current_calendar_timing_closure(source,text,parser):
    """Keep the complete current diagnostic dependency of the actual round method.
    Only the existing host lifecycle caller gains its new diagnostic parameter.
    No timing marks are fabricated and no caller/production deadline changes.
    """
    path=source/P/'LocalTaskController.java';raw=path.read_bytes()
    qualifier=__import__('runpy').run_path(str(source/'tools/current114_provenance.py'))
    qualified,repair=qualifier['candidate118_predecessor'](raw,str(P/'LocalTaskController.java'),optional=True)
    need((len(qualified),sha(qualified))==(376765,'618838126c72cdf26e17def175344d90dee567f4941adca0c26e8313b1161253'),
         'whole actual calendar Controller with the reviewed diagnostic-only addition')
    production=raw.decode();member=parser.body(production,'    static final class CalendarPhaseTiming {')
    need((len(member.encode()),sha(member.encode()))==(5032,'19ddd682afd44ded5e28a2eacf90c6631ecb3c2eed5b536733d6bac02860c6e7'),
         'complete actual CalendarPhaseTiming dependency')
    constants='    private static final int MAX_STEPS=20, MAX_TOTAL_REPAIRS=2;'
    need(production.count(constants)==1 and constants not in text and 'class CalendarPhaseTiming {' not in text,
         'one actual maximum-step declaration and absent new diagnostic class')
    old_call='return runNativeCalendarRound(currentTaskId,instruction,directory,2,activeNativeTask.authorization,activeNativeBackground,deadline,before).after;'
    new_call='return runNativeCalendarRound(currentTaskId,instruction,directory,2,activeNativeTask.authorization,activeNativeBackground,deadline,before,new CalendarPhaseTiming(currentTaskId)).after;'
    old_import='import org.json.JSONObject;\n';new_import=old_import+'import org.json.JSONArray;\n'
    original=text;text=once(text,old_call,new_call);text=once(text,old_import,new_import)
    suffix=constants+'\n'+member+'\n';position=text.rfind('}')
    need(position>=0 and member not in text,'complete existing host Controller shell')
    text=text[:position]+suffix+text[position:]
    restored=once(text,suffix,'');restored=once(restored,new_import,old_import);restored=once(restored,new_call,old_call)
    need(restored==original,'entire original generated calendar caller and dependencies restored')
    return text,dict(schema='hepta.current-calendar-phase-timing-host-closure.v1',source=ref(path),
        current118_source_qualification=repair,qualification_copy_not_compiled=True,
        complete_actual_timing_member=dict(bytes=len(member.encode()),sha256=sha(member.encode())),
        exact_actual_constants=dict(bytes=len(constants.encode()),sha256=sha(constants.encode())),
        complete_diagnostic_class_in_generated_source_verbatim=True,diagnostic_task_from_existing_host_controller=True,
        original_eight_business_arguments_unchanged=True,clock_override_added=False,deadline_changed=False,
        current_model_or_android_execution_claimed=False,phase_performance_qualified=False,
        generated_before=dict(bytes=len(original.encode()),sha256=sha(original.encode())),
        generated_after=dict(bytes=len(text.encode()),sha256=sha(text.encode())),whole_generated_roundtrip_equal=True,
        original_test_assertions_changed=False,phone_operations=0)

def main():
 ap=argparse.ArgumentParser()
 for k in ('source','output','base-source'):ap.add_argument('--'+k,type=Path,required=True)
 a=ap.parse_args();S=a.source.resolve();O=a.output.resolve();B=a.base_source.resolve();O.mkdir(parents=True,exist_ok=False)
 report=dict(schema='hepta.calendar083.final-input-production-gate.v1',all_pass=False,stages=[],phone_operations=0,model_executions=0,
 synthetic_pixel_capture=True,synthetic_lifecycle_authority=True,synthetic_clock_costs_not_device_performance=True)
 originals=[];paths=[];tools=[JDK/'bin/java',JDK/'bin/javac',JDK/'lib/modules',JDK/'lib/ct.sym',JAR,Path(sys.executable).resolve()]
 try:
  generator=S/'tests/native-calendar-date-actions/run_host.py';g=mod(generator,'calendar083_action_generator')
  text=generator.read_text();need(sha(text.encode())=='276983713503a6d58b009a2593847b78679171f854d7ab36d8a2f66e9481a324','fixed existing extraction generator')
  start=text.index("  helper=S/'tests/native-calendar-date-model/run_host.py';")
  end=text.index("  report['source_inputs_before']=",start)
  prefix='if True:\n'+text[start:end]
  prefix_before=prefix
  old_statement="  lt.append(block('LocalTaskController.java',L,'    private static final String NATIVE_CALENDAR_SYSTEM=', '    private ModelAnswer awaitModel('))"
  current_statement="  lt.append(block('LocalTaskController.java',L,'    private static final String NATIVE_CALENDAR_SYSTEM=', '    private ModelAnswer awaitModel(String prompt,DecisionGrammar grammar,long taskDeadline,\\n                                  PhoneObservation before,String originalInstruction,\\n                                  TaskAuthorization.Gate authorization,BackgroundSession background,boolean nativeApp)throws Exception{'))"
  need(prefix.count(old_statement)==1,'one original calendar constant extraction boundary')
  prefix=once(prefix,old_statement,current_statement)
  need(once(prefix,current_statement,old_statement)==prefix_before,'whole current calendar generator prefix inverse')
  report['actual111_calendar_constant_boundary']={'original_prefix_sha256':sha(prefix_before.encode()),'current_prefix_sha256':sha(prefix.encode()),'whole_prefix_inverse_verified':True,'exact_existing_eight_argument_awaitModel_end':True,'production_constant_body_changed':False}
  ns=dict(g.__dict__);ns.update(S=S,O=O,report=report,originals=originals,__file__=str(generator))
  exec(compile(prefix,str(generator)+'#current-member-generation','exec'),ns)
  paths=list(ns['paths']);originals=list(ns['originals']);selected={ns['base'].classname(p):p for p in paths}
  # Reuse the canonical081/082 fixture ABI extension. Exactly the enclosing
  # generated path and already-present diagnostic port differ from runtime stage.
  adapter=S/'tests/native-calendar-source-admission/fixture_current.py';at=adapter.read_text()
  at_prior,at_proof=source094_calendar_fixture_predecessor(at.encode())
  need(len(at_prior.encode())==9358 and sha(at_prior.encode())=='809abbb17ef0cd94771ca86291dd9bc4c9eea6249ed546bd6b71e4c45bdf5637','fixed actual canonical closure')
  report['source093_calendar_fixture_author_qualification']=at_proof
  at=at.replace("O/'runtime-bridge/","O/'fresh-bridge/")
  begin=at.index(' # The visual runtime fixture never supplies')
  finish=at.index(" h=O/'fresh-bridge/",begin)
  at=at[:begin]+at[finish:]
  stale='    private void recordXiaomiInitialGraphStale('
  begin=at.index(stale);finish=at.index('\n    }\n',begin)+len('\n    }\n')
  at=at[:begin]+at[finish:]
  ans={'__file__':str(adapter)};exec(compile(at,str(adapter)+'#calendar-action-ABI','exec'),ans)
  graph_before=g.body((O/'fresh-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java').read_text(),'    static final class Graph {')
  paths,originals=ans['adapt'](S,O,paths,originals,report)
  service=O/'fresh-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java'
  st=service.read_text()
  st,graph_proof=source094_graph_field_union(g,graph_before,st)
  service.write_text(st)
  report['source094_final_action_graph_union']=graph_proof
  for symbol in ['private boolean xiaomiHomeSamplingProofCurrent(', 'private void requireXiaomiHomeSamplingCapture(', 'private static Map<String,Object> xiaomiHomeSamplingSummary(']:
   need(symbol not in st,'unexpected existing HOME sampling port')
  ports="\n    // Calendar-only host ports: production returns immediately with no HOME\n    // proof. Any entered Xiaomi proof route is explicitly unavailable here.\n    private boolean xiaomiHomeSamplingProofCurrent(ObservationRequest request,Map<String,Object> proof){\n        throw new AssertionError(\"Xiaomi sampling authority is unavailable in this calendar fixture\");\n    }\n    private void requireXiaomiHomeSamplingCapture(ObservationRequest request,ObservationProduct product){\n        if(product.xiaomiHomeSamplingProof==null)return;\n        throw new AssertionError(\"Xiaomi sampling capture is unavailable in this calendar fixture\");\n    }\n    private static Map<String,Object> xiaomiHomeSamplingSummary(Map<String,Object> proof,File path,int bytes,String digest){\n        throw new AssertionError(\"Xiaomi sampling history is unavailable in this calendar fixture\");\n    }\n\n    private void recordXiaomiHomeScreenshotRefusal(ObservationRequest request,ObservationProduct product,Graph after,String reason){\n        if(request.trace==null||request.initialController==null||product==null||product.xiaomiHomeSamplingProof==null)return;\n        throw new AssertionError(\"Xiaomi screenshot diagnostics are unavailable in this calendar fixture\");\n    }\n"
  if 'private void recordXiaomiHomeScreenshotRefusal(' in st:raise RuntimeError('unexpected existing screenshot diagnostic port')
  service.write_text(st[:st.rfind('}')]+ports+'}\n')
  report['xiaomi_sampling_ports']=dict(production_null_proof_noop_preserved=True,nonnull_proof_always_refused=True,generated=ref(service),actual_calendar_members_unchanged=True)
  child_abi=S/'tests/current116-fixture-closure/initial_child.py'
  report['current116_initial_child_abi']=mod(child_abi,'calendar116_final_child_abi').calendar(S,service);originals.append(child_abi)
  selected={ns['base'].classname(p):p for p in paths}
  # Fixed compile-only OCR boundary already checked against the actual synchronous
  # engine JAR in the legacy qualification fixture. Never import/execute that
  # runner, and never construct an OCR engine/result in these final-input cases.
  ocr_fixture=S/'tests/qualification-scope/prepare_fixture.py';ocr_fixture_raw=ocr_fixture.read_bytes()
  ocr_fixture_prior,ocr_fixture_proof=source095_json_fixture_predecessor(ocr_fixture_raw)
  need(len(ocr_fixture_prior)==77516 and sha(ocr_fixture_prior)=='171f8e332e5e288a73b2035e2fa56092dae2a479b8a42c1069cd526cb83ec890','complete current fixture with unchanged OCR refusal ABI literals')
  report['source093_OCR_fixture_author_qualification']=ocr_fixture_proof
  ocr_literals={}
  for node in ast.walk(ast.parse(ocr_fixture_raw)):
   if isinstance(node,ast.Assign) and len(node.targets)==1 and isinstance(node.targets[0],ast.Name) and node.targets[0].id in ('ocr_bridge_ports','ocr_service_ports'):
    name=node.targets[0].id;need(name not in ocr_literals,'one complete fixed OCR ABI literal')
    ocr_literals[name]=ast.literal_eval(node.value)
  need(set(ocr_literals)=={'ocr_bridge_ports','ocr_service_ports'},'both reviewed OCR type boundaries')
  need(sha(ocr_literals['ocr_bridge_ports'].encode())=='2d17197e6d0b2f769d93c69d88afc9baee676d1c04814759cb8fc449136c61c0'
    and sha(ocr_literals['ocr_service_ports'].encode())=='ef8424c8fed7cfb021fe4d92488a49aa4e0f0bb0c5242bcbb10ae2736e14ec7f','whole reviewed OCR ABI literal differs')
  ocr_port=O/'ocr-type-ports/org/trillionnium/hepta/ocr/PpOcrTinyBridge.java';write(ocr_port,ocr_literals['ocr_bridge_ports'])
  need('org.trillionnium.hepta.ocr.PpOcrTinyBridge' not in selected,'one compile-only OCR bridge')
  selected['org.trillionnium.hepta.ocr.PpOcrTinyBridge']=ocr_port
  ocr_value_sources=[]
  for name in ('NativeCalendarOcrCancellation','NativeCalendarOcrEvidence'):
   path=S/P/(name+'.java');key=ns['base'].classname(path)
   need(key not in selected,'one actual OCR value/cancellation source')
   selected[key]=path;originals.append(path);ocr_value_sources.append(ref(path))
  st=service.read_text();need('getApplicationContext(' not in st,'one unavailable Android OCR context port')
  service.write_text(st[:st.rfind('}')]+ocr_literals['ocr_service_ports']+'}\n')
  controller=selected['org.trillionnium.hepta.local.LocalTaskController'];ct=controller.read_text()
  ct,timing_closure=current_calendar_timing_closure(S,ct,g)
  report['current_calendar_timing_dependency']=timing_closure
  actual_controller=S/P/'LocalTaskController.java';slot='    private NativeCalendarOcrCancellation activeCalendarOcr;\n'
  need(actual_controller.read_text().count(slot)==1 and slot not in ct,'exact actual null-initialized OCR slot declaration')
  controller.write_text(ct[:ct.rfind('}')]+slot+'}\n')
  originals.append(ocr_fixture)
  report['ocr_compile_only_ports']=dict(source=ref(ocr_fixture),bridge=ref(ocr_port),
    bridge_literal_sha256=sha(ocr_literals['ocr_bridge_ports'].encode()),context_literal_sha256=sha(ocr_literals['ocr_service_ports'].encode()),
    actual_value_sources=ocr_value_sources,actual_null_initialized_slot=slot.strip(),
    all_runtime_and_output_constructors_refuse=True,ocr_executed=False,actual_calendar_members_unchanged=True)
  # Compile the unchanged actual production PNG codec; no always-success codec.
  bitmap=S/P/'NativeCalendarDateBitmap.java';selected[ns['base'].classname(bitmap)]=bitmap;originals.append(bitmap)
  bp=selected['android.graphics.Bitmap'];bt=bp.read_text()
  need('static Bitmap createBitmap(' not in bt,'one synthetic Bitmap factory port')
  factory="""
 public static Bitmap createBitmap(int[] argb,int width,int height,Config config){
  if(config!=Config.ARGB_8888||width<=0||height<=0||argb.length!=Math.multiplyExact(width,height))
   throw new IllegalArgumentException("exact synthetic ARGB dimensions required");
  java.awt.image.BufferedImage value=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);
  value.setRGB(0,0,width,height,argb,0,width);return new Bitmap(value);
 }
"""
  bp.write_text(bt[:bt.rfind('}')]+factory+'}\n')
  # Explicit synthetic installed-check cost and durable-journal steering ports.
  original_test=S/'tests/native-calendar-date-actions/NativeCalendarDateActionHostTest.java'
  tt=original_test.read_text()
  timing=json.loads((HERE/'ACTUAL-ACTION-TIMING.json').read_bytes())
  fresh_permit=HERE/timing['fixture']['path'];q=ref(fresh_permit)
  need(q['bytes']==timing['fixture']['bytes'] and q['sha256']==timing['fixture']['sha256'],'actual082 complete timing source')
  observed=json.loads(fresh_permit.read_bytes())['protocol_consumption']['fresh_capture']['source_frame']['actual_profile_window']
  need(observed['observed_elapsed_ms']==timing['actual_window_observed_elapsed_ms'] and observed['expires_elapsed_ms']==timing['actual_window_expires_elapsed_ms'],'actual complete window lifetime')
  window_ms=observed['expires_elapsed_ms']-observed['observed_elapsed_ms']
  need(window_ms==3954 and timing['actual_queue_age_ms']==1394,'actual082 known bounded window and queue age')
  tt=once(tt,'profile.fullUid,SystemClock.now,SystemClock.now+1000);','profile.fullUid,SystemClock.now,SystemClock.now+'+str(window_ms)+');')
  originals.extend([HERE/'ACTUAL-ACTION-TIMING.json',fresh_permit])
  report['actual_window_timing_source']=dict(manifest=ref(HERE/'ACTUAL-ACTION-TIMING.json'),original=timing['original'],fixture=q,synthetic_window_port_duration_ms=window_ms)
  tt=once(tt,'        int installedChecks;','        int installedChecks;long installedCostMs;Runnable afterInputJournal;')
  tt=once(tt,'()->{installedChecks++;},','()->{installedChecks++;SystemClock.now+=installedCostMs;},')
  tt=once(tt,'                    if(expireOnSelectionJournal&&"native-calendar-selection-evidence.json".equals(leaf))',
   '                    if("native-calendar-input-attempt.json".equals(leaf)&&afterInputJournal!=null)afterInputJournal.run();\n                    if(expireOnSelectionJournal&&"native-calendar-selection-evidence.json".equals(leaf))')
  test=O/'final-input-fixture/org/trillionnium/hepta/local/NativeCalendarDateActionHostTest.java';write(test,tt)
  selected[ns['base'].classname(test)]=test
  newtest=HERE/'CalendarFinalInputHost.java';selected[ns['base'].classname(newtest)]=newtest
  originals+= [generator,adapter,original_test,newtest,Path(__file__).resolve()]
  report['generation_derivation']=dict(generator=ref(generator),only_current_members_generated=True,old_main_not_executed=True,
    canonical_fixture_adapter=ref(adapter),adapted_function_bytes=len(at.encode()),adapted_function_sha256=sha(at.encode()),
    fixture_original=ref(original_test),fixture_current=ref(test),ports=['synthetic installed-check cost','after actual durable input journal'])
  paths=list(selected.values());originals=list(dict.fromkeys(originals))
  report['source_inputs_before']=[ref(p) for p in originals];report['compile_inputs']=[ref(p) for p in paths];report['tools_before']=[ref(p) for p in tools]
  C=O/'classes';C.mkdir()
  env={**os.environ,'PATH':str(JDK/'bin')+':/usr/bin:/bin','PYTHONDONTWRITEBYTECODE':'1'}
  for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE'):env.pop(k,None)
  _sdk114=mod(S/'tools/current114_sdk.py','calendar_final_input_actual114_sdk').load(S)
  report['actual_sdk_114']=_sdk114.receipt()
  def stage(name,args,cwd=O):
   args=_sdk114.command(args)
   ts=time.monotonic();p=subprocess.run(list(map(str,args)),cwd=cwd,env=env,capture_output=True,timeout=180)
   write(O/(name+'.stdout'),p.stdout);write(O/(name+'.stderr'),p.stderr)
   report['stages'].append(dict(name=name,argv=list(map(str,args)),cwd=str(cwd),exit_code=p.returncode,elapsed_seconds=time.monotonic()-ts,stdout=ref(O/(name+'.stdout')),stderr=ref(O/(name+'.stderr'))))
   need(p.returncode==0,'actual stage failed: '+name)
  stage('compile',[JDK/'bin/javac', '-J-Djava.io.tmpdir='+os.environ["TMPDIR"],'--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',JAR,'-d',C,*paths])
  current=O/'current';current.mkdir()
  stage('current',[JDK/'bin/java', '-Djava.io.tmpdir='+os.environ["TMPDIR"],'-Djava.awt.headless=true','-cp',str(C)+os.pathsep+str(JAR),'org.trillionnium.hepta.local.CalendarFinalInputHost',current,current/'work',S/'tests/vlm-contract/fixtures/gui-owl-chat-template.jinja'])
  report['current_cases']=json.loads((current/'CASES.json').read_bytes());need(report['current_cases']['all_pass'],'current producer cases')
  # The same cost vector with actual frozen082 NAS and its exact two Service
  # members demonstrates the original repeated-verification refusal. This is a
  # counterfactual host clock exercise, never a rerun of the actual phone task.
  report['counterfactual_tree_relocation']=_host_inputs.verify_historical_tree(B,'53dec89d937022fd69daccdba6186807a47fd2d4')
  oldnas=B/P/'NativeAppSession.java';oldh=B/P/'HeptaAccessibilityService.java'
  need(ref(oldnas)['sha256']=='93416a0689a0087a8c5f172e84e0751c7fe6ed991d040fe4c75c00d0a3478ae6','actual frozen082 NAS')
  need(ref(oldh)['sha256']=='6b49cc3109a4f38ee8eaa0d7214e79612de5cf6e12f4294f840d5cb350f6474c','actual frozen082 Service')
  currentH=selected['org.trillionnium.hepta.local.HeptaAccessibilityService'];ht=currentH.read_text();nt=(S/P/'NativeAppSession.java').read_text()
  source_splices=HERE/'final-fence-splices.json';proof=json.loads(source_splices.read_bytes())
  need(proof['base_head']=='53dec89d937022fd69daccdba6186807a47fd2d4' and len(proof['splices'])==5,'five exact original final-fence splices')
  diffs=[]
  for splice in reversed(proof['splices']):
   oldfile=oldnas if splice['path'].endswith('NativeAppSession.java') else oldh
   need(_host_inputs.read_text(oldfile).count(splice['before'])==1,'complete original before member in actual082')
   if oldfile==oldnas:nt=once(nt,splice['after'],splice['before'])
   else:ht=once(ht,splice['after'],splice['before'])
   diffs.append(dict(path=splice['path'],old_sha256=sha(splice['before'].encode()),current_sha256=sha(splice['after'].encode())))
  hcopy=O/'counterfactual/org/trillionnium/hepta/local/HeptaAccessibilityService.java';write(hcopy,ht)
  ncopy=O/'counterfactual/org/trillionnium/hepta/local/NativeAppSession.java';write(ncopy,nt)
  beforepaths=dict(selected);beforepaths['org.trillionnium.hepta.local.NativeAppSession']=ncopy;beforepaths['org.trillionnium.hepta.local.HeptaAccessibilityService']=hcopy
  BC=O/'baseline-classes';BC.mkdir();baseline=O/'baseline';baseline.mkdir()
  report['baseline_counterfactual']=dict(actual_native_session=ref(oldnas),actual_service=ref(oldh),selected_member_inverse=diffs,current_other_sources_unchanged=True,generated=ref(hcopy),generated_session=ref(ncopy),source_splices=ref(source_splices),whole_nas_equals_actual082=nt==_host_inputs.read_text(oldnas))
  stage('baseline-compile',[JDK/'bin/javac', '-J-Djava.io.tmpdir='+os.environ["TMPDIR"],'--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',JAR,'-d',BC,*beforepaths.values()])
  stage('baseline',[JDK/'bin/java', '-Djava.io.tmpdir='+os.environ["TMPDIR"],'-Djava.awt.headless=true','-cp',str(BC)+os.pathsep+str(JAR),'org.trillionnium.hepta.local.CalendarFinalInputHost',baseline,baseline/'work',S/'tests/vlm-contract/fixtures/gui-owl-chat-template.jinja','baseline'])
  report['baseline_cases']=json.loads((baseline/'CASES.json').read_bytes());need(report['baseline_cases']['all_pass'],'old actual guard expected refusal')
  report['all_pass']=True
 except Exception as e:
  report['error']=type(e).__name__+': '+str(e);report['traceback']=traceback.format_exc()
 finally:
  if 'source_inputs_before' in report:
   report['source_inputs_after']=[ref(p) for p in originals];report['tools_after']=[ref(p) for p in tools]
   report['source_inputs_unchanged']=report['source_inputs_before']==report['source_inputs_after'];report['tools_unchanged']=report['tools_before']==report['tools_after']
   report['all_pass'] &= report['source_inputs_unchanged'] and report['tools_unchanged']
  report['artifacts']=[ref(p) for p in sorted(O.rglob('*')) if p.is_file()]
  save(O/'RESULT.json',report)
 print(json.dumps(dict(all_pass=report['all_pass'],error=report.get('error'),result=ref(O/'RESULT.json'))))
 return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
