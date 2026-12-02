"""Exact current-source fixture closure for calendar only, never an authority source.
The runtime parent fixture is not part of frozen080 canonical. This adapter adds
actual pure helpers and rejects unsupported HOME/FORM/native-AX paths explicitly.
Actual calendar owner, full graph reads, PNG IO, waiter, Adapter and Session remain.
"""
import hashlib,importlib.util,json
from pathlib import Path
PKG=Path('src/org/trillionnium/hepta/local')
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 p=Path(p);b=p.read_bytes();return dict(path=str(p.resolve()),bytes=len(b),sha256=sha(b))
def load(p,name):
 spec=importlib.util.spec_from_file_location(name,p);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
def adapt(S,O,paths,originals,report):
 fresh=load(S/'tests/native-calendar-date-fresh/run_host.py','calendar081_fixture_member_parser')
 changes=[]; extracted=[]
 def rewrite(path,text,reason):
  before=path.read_bytes();path.write_text(text)
  changes.append(dict(path=str(path),before_bytes=len(before),before_sha256=sha(before),after=ref(path),reason=reason))
 def member(name,anchor):
  p=S/PKG/name;t=fresh.body(p.read_text(),anchor)
  originals.append(p);extracted.append(dict(source=ref(p),anchor=anchor,bytes=len(t.encode()),sha256=sha(t.encode()),verbatim=True));return t
 l=O/'runtime-bridge/org/trillionnium/hepta/local/LocalTaskController.java';t=l.read_text()
 # Three complete unrelated methods accidentally included by the legacy broad
 # section. No calendar method or authorization/IO/lifecycle method is removed.
 removed=[]
 for a in ['    private void requireManualPreviewOwner(','    private HeptaAccessibilityService.ManualPreviewPublication awaitManualPreviewPublication(','    private PhoneObservation runNativeManualPreview(']:
  b=fresh.body(t,a)
  original=member('LocalTaskController.java',a)
  if b!=original or t.count(b)!=1:raise RuntimeError('one complete actual unrelated manual method required')
  t=t.replace(b,'',1);removed.append(dict(anchor=a,bytes=len(b.encode()),sha256=sha(b.encode()),not_calendar_call_graph=True))
 rewrite(l,t,'exclude exactly three unrelated manual-only methods')
 # The visual runtime fixture never supplies a transaction source (both existing
 # RuntimeGeneration constructors pass null). Compile the actual new Notes binding
 # against explicit unavailable ABI ports; do not return a made-up source hash or
 # let unchanged() attest any file. All actual visual router methods stay intact.
 engine=O/'runtime-bridge/org/trillionnium/hepta/local/LocalModelEngine.java'
 et=engine.read_text()
 empty=' private static final class RuntimeConfigTransaction {static final class Snapshot{}}'
 unavailable=""" static final class RuntimeConfigTransaction {
  static final class Snapshot {
   void unchanged(){throw new AssertionError("Notes runtime source is unavailable in the visual calendar fixture");}
   String sha(){throw new AssertionError("Notes runtime source hash is unavailable in the visual calendar fixture");}
  }
 }"""
 if et.count(empty)!=1:raise RuntimeError('one original empty runtime source port required')
 rewrite(engine,et.replace(empty,unavailable,1),'explicit refusing Notes-only runtime source ABI; actual visual runtime unchanged')
 h=O/'runtime-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java';t=h.read_text()
 additions=[]
 for a in ['    private static Map<String,Object> observationDiagnosticWatermark(',
  '    private static final class NativeAxPublicationDiagnostic {',
  '    private static Map<String,Object> ordinaryCtripFormHistory(',
  '    private static Object ordinaryCtripFormJson(',
  '    private static boolean xiaomiHomeProof(',
  '    private static Map<String,Object> nativeHomeCaptureSummary(',
  '    private static void nativeHomePurposes(',
  '    private boolean pixelNativeCensusEligible(',
  '    private Map<String,Object> nativeHomePair(',
  '    private void persistCtripHomeHistory(']:
  additions.append(member('HeptaAccessibilityService.java',a))
 additions.append("""
    // Explicit unsupported optional branches. The existing calendar fixture
    // refuses native observation recheck; actual full A/B graph matching remains.
    private static void calendarOnlyOptionalBranch(ObservationRequest request,ObservationProduct product){
        if(request.initialController!=null||request.postEffectController!=null||request.nativeAxMode!=null
                ||product.identity.nativeRecheck||product.homePair!=null||product.postEncodingHomePair!=null)
            throw new AssertionError("HOME/FORM/native-AX authority is unavailable in this calendar fixture");
    }
    private void recordXiaomiInitialGraphStale(ObservationRequest request,String stage,StaleObservation failure,
            ObservationEventWatermark start,ObservationEventWatermark end,long observedAt){
        // Preserve the actual production early no-op. The existing fixture has
        // no initial HOME controller; entering that new diagnostic domain is
        // an unsupported port, never fabricated Xiaomi owner/event evidence.
        if(request.trace==null||request.initialController==null)return;
        throw new AssertionError("Xiaomi initial census diagnostics are unavailable in this calendar fixture");
    }
    // The source-admission fixture does not enter the Ctrip post-effect FORM
    // re-acquisition domain. Preserve the actual early null cases, and refuse
    // any live retry evidence instead of creating a sampling/serial-drain proof.
    private PostEffectSamplingRetry postEffectFormSealRetryCandidate(ObservationRequest request,
            ObservationProduct product,Graph after){
        if(!(request.postEffectPermit instanceof NativeAppSession.PostEffectReadPermit))return null;
        throw new AssertionError("Ctrip post-effect FORM retry authority is unavailable in the calendar-admission fixture");
    }
    private PostEffectSamplingRetry postEffectFormSealRetryReady(ObservationRequest request,ObservationProduct product,long now){
        if(product.formSealRetry==null)return null;
        throw new AssertionError("Ctrip post-effect FORM retry readiness is unavailable in the calendar-admission fixture");
    }
    private void failPostEffectObservationAfterReadDrain(ObservationRequest request,String error,PostEffectSamplingRetry sampling){
        if(sampling==null){failPostEffectObservationAfterReadDrain(request,error);return;}
        throw new AssertionError("Ctrip post-effect FORM serial-drain proof is unavailable in the calendar-admission fixture");
    }
    private Map<String,Object> nativeCtripHomePair(ObservationRequest request,ObservationProduct product,Graph graph,boolean publication){
        calendarOnlyOptionalBranch(request,product);return null;
    }
    private Map<String,Object> nativeXiaomiHomePair(ObservationRequest request,ObservationProduct product,Graph graph,boolean publication){
        calendarOnlyOptionalBranch(request,product);return null;
    }
    private Map<String,Object> nativeCtripFormPair(ObservationRequest request,CaptureIdentity identity,Graph graph,ObservationProduct product,boolean publication){
        calendarOnlyOptionalBranch(request,product);
        if(identity!=product.identity)throw new AssertionError("same actual capture identity required");
        return nativeCtripFormPair(request,identity,graph);
    }
    private boolean historicalHomePublication(ObservationRequest request,ObservationProduct product,ObservationEventWatermark now){
        calendarOnlyOptionalBranch(request,product);return false;
    }
    private void persistPixelNativeCensus(ObservationRequest request,ObservationProduct product){
        calendarOnlyOptionalBranch(request,product);
        if(pixelNativeCensusEligible(request,product))throw new AssertionError("pixel census optional authority unavailable");
    }
""")
 t=t[:t.rfind('}')]+'\n'.join(additions)+'\n}\n';rewrite(h,t,'actual additional pure/diagnostic helpers plus explicit unavailable optional routes')
 # Actual trace helper requires standard Android clocks; host time is explicitly
 # synthetic and CPU timing unavailable, not device performance evidence.
 clock=next(p for p in paths if str(p).endswith('/android/os/SystemClock.java'))
 ct=clock.read_text()
 if 'elapsedRealtimeNanos(' not in ct:
  ct=ct[:ct.rfind('}')]+' public static long elapsedRealtimeNanos(){return now*1000000L;}\n}\n'
  rewrite(clock,ct,'synthetic Android nanosecond clock ABI')
 if not any(str(p).endswith('/android/os/Debug.java') for p in paths):
  debug=O/'runtime-bridge/android/os/Debug.java';debug.parent.mkdir(parents=True,exist_ok=True)
  debug.write_text('package android.os;public final class Debug {public static long threadCpuTimeNanos(){return -1L;}}\n')
  paths.append(debug)
 d=dict(schema='hepta.calendar081.fixture-current-closure.v1',removed_unrelated_complete_methods=removed,
        actual_added_members=extracted,generated_changes=changes,
        optional_routes_refuse=True,actual_calendar_methods_not_replaced=True,
        synthetic_pixel_graph_native_and_lifecycle_authority=True,phone_operations=0)
 (O/'FIXTURE-CURRENT-CLOSURE.json').write_text(json.dumps(d,indent=2)+'\n')
 report['fixture_current_closure']=ref(O/'FIXTURE-CURRENT-CLOSURE.json')
 originals.append(Path(__file__).resolve());return paths,list(dict.fromkeys(originals))
