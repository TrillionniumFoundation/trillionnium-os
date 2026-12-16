package org.trillionnium.hepta.local;
import android.graphics.Bitmap;
import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;
import org.trillionnium.hepta.background.WindowOwnership;
import static org.trillionnium.hepta.local.CtripForwardBaselineHostTest.*;
/** Actual db7 originals plus explicitly authored detached Android IO values.
 * The real Session permit, private handoff/proof constructors, successor selector,
 * window-result currentness and Request.note run. Android window IPC and Service
 * callback scheduling do not run, and this test never claims live convergence. */
public final class PostEffectChildSuccessorActualReplay {
 static final Class<?> S=HeptaAccessibilityService.class,R=type("ObservationRequest"),G=type("Graph"),
  C=type("CaptureIdentity"),P=type("ObservationProduct"),M=type("ObservationEventWatermark"),
  W=type("PostEffectChildWindowCheck"),H=type("PostEffectSamplingRetry"),
  Q=type("PostEffectObservationRetryProof"),E=type("StaleObservation");
 static final String TASK="db7bbfa79ea84fea96e77aa8bbdb5519";
 static boolean candidate;static int checks;static Path originals;
 static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
 static Map<String,Object> real,intent,result;
 interface Case {void run()throws Exception;}interface Edit {void run(Rig r)throws Exception;}
 static void check(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 static void test(String name,Case body){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);results.add(r);int start=checks;
  try{body.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false);r.put("error",e.toString());e.printStackTrace();}r.put("assertions",checks-start);}
 @SuppressWarnings("unchecked") static Map<String,Object> map(Object v){return (Map<String,Object>)v;}
 @SuppressWarnings("unchecked") static List<Map<String,Object>> rows(Object v){return (List<Map<String,Object>>)v;}
 static Map<String,Object> read(String name)throws Exception{return map(CtripFormPublicationActualHostTest.value(new JSONObject(
  new String(Files.readAllBytes(originals.resolve(name)),StandardCharsets.UTF_8))));}
 static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
 static List<Long> nums(Object v){List<Long> a=new ArrayList<Long>();for(Object x:(List<?>)v)a.add(((Number)x).longValue());return a;}
 static Object mark(long e,long u,long c,long b)throws Exception{return create(M,new Class<?>[]{long.class,long.class,long.class,long.class},e,u,c,b);}
 static Object stale(boolean typed,String path)throws Exception{
  Class<?> kind=Class.forName(E.getName()+"$AxReadFailure");
  @SuppressWarnings({"unchecked","rawtypes"}) Object code=Enum.valueOf((Class)kind,typed?"CHILD_REFRESH_UNAVAILABLE":"HARD_OR_UNKNOWN");
  Constructor<?> c=E.getDeclaredConstructor(String.class,boolean.class,String.class,kind);c.setAccessible(true);
  return c.newInstance("HOST_AUTHORED discarded child read",typed,path,code);
 }
 static final class Rig {
  final CtripForwardBaselineHostTest.Fixture base;final Object oldRequest,request,proof,handoff,identity,product,checked;
  Rig()throws Exception {
   base=new CtripForwardBaselineHostTest.Fixture();oldRequest=base.request;
   put(oldRequest,"nativeAxMode",null);put(base.service,"nativeAxMode",null);
   put(oldRequest,"nativeSample",true);put(oldRequest,"captured",base.graph);put(oldRequest,"token",23L);
   put(oldRequest,"phase","screenshot_graph");put(oldRequest,"postEffectChildIdentityRecheckAttempted",true);
   put(oldRequest,"postEffectSamplingTypedChildFailures",1);
   Object first=create(C,new Class<?>[]{G,long.class,M,boolean.class},base.graph,1050L,mark(0,0,0,0),true);
   Map<String,Object> io=new LinkedHashMap<String,Object>();io.put("read_started_elapsed_ms",1070L);
   io.put("status","same_identity_read_complete");io.put("typed_child_unavailable",true);io.put("child_path","0/0/7/0");
   io.put("host_port","complete window-only IO output; no Android read executed");
   Object firstChecked=create(W,new Class<?>[]{R,C,M,long.class,Map.class},oldRequest,first,mark(0,0,0,0),1080L,io);
   check((Boolean)call(firstChecked,"current",new Class<?>[]{R},oldRequest),"actual currentness over declared first window-result port");
   handoff=create(H,new Class<?>[]{Object.class,R,W,long.class},base.service,oldRequest,firstChecked,1100L);
   put(oldRequest,"failedAt",1150L);put(oldRequest,"finished",true);put(oldRequest,"readWorksFinished",1);
   proof=create(Q,new Class<?>[]{Object.class,R,long.class,type("NativeReadIdentity"),String.class,Object.class,Map.class},
    base.service,oldRequest,1200L,get(handoff,"identity"),"typed_pixel_child_unavailable_after_full_window_recheck",
    handoff,map(call(handoff,"evidence",new Class<?>[]{})));
   call(proof,"requireOriginal",new Class<?>[]{Object.class,Object.class,NativeAppSession.class,NativeAppSession.PostActionReadAccess.class,
    String.class,Object.class,BackgroundSession.class,long.class},base.service,base.controller,base.session,base.permit,base.task,base.auth,base.background,60000L);
   android.os.SystemClock.setHostElapsedRealtime(1300L);
   request=create(R,new Class<?>[]{String.class,File.class,HeptaAccessibilityService.ObservationCallback.class,
    HeptaAccessibilityService.Cancellation.class,long.class,BackgroundSession.class},
    base.task,new File("unopened-host-successor"),get(oldRequest,"callback"),get(oldRequest,"cancel"),21300L,base.background);
   put(request,"readAuthorization",base.auth);put(request,"postEffectController",base.controller);
   put(request,"postEffectNativeTask",base.session);put(request,"postEffectPermit",base.permit);
   put(request,"postEffectTaskDeadline",60000L);put(request,"postEffectTransitionDeadline",base.permit.transitionDeadline());
   put(request,"taskReadOrdinal",2);put(base.service,"taskObservationAdmissions",2);put(base.service,"activeObservation",request);
   put(request,"postEffectRetrySubmission",proof);put(request,"postEffectIdentity",get(proof,"identity"));
   put(request,"postEffectFreshReadWindow",get(handoff,"freshReadWindow"));
   // Explicit output port of completed live admission. Its original predicate,
   // atomic CAS, permit.admit and sole request-ID assignment are source-pinned.
   check(((AtomicBoolean)get(proof,"consumed")).compareAndSet(false,true),"authored admission output consumes one atomic bit");
   base.permit.admit(true);
   if(candidate)put(proof,"consumedRequestId",get(request,"requestId"));
   put(base.graph,"readStartedElapsedMs",1310L);put(base.graph,"readCompletedElapsedMs",1340L);put(base.graph,"nativeActionCapturedAt",1330L);
   put(request,"nativeSample",true);put(request,"captured",base.graph);put(request,"token",24L);
   put(request,"readWorksStarted",1);put(request,"phase","screenshot_graph");
   identity=create(C,new Class<?>[]{G,long.class,M,boolean.class},base.graph,1350L,mark(0,0,0,0),true);
   product=create(P,new Class<?>[]{C,long.class},identity,1360L);
   put(product,"bitmap",empty(Bitmap.class));put(product,"pairStartedAt",1370L);
   checked=create(W,new Class<?>[]{R,C,M,long.class,Map.class},request,identity,mark(0,0,0,0),1390L,io);
   android.os.SystemClock.setHostElapsedRealtime(1400L);
  }
  boolean bound()throws Exception{return (Boolean)call(base.service,S,"postEffectPixelChildSuccessorBound",new Class<?>[]{R},request);}
  boolean owner()throws Exception{return (Boolean)call(base.service,S,"postEffectObservationOwner",new Class<?>[]{R},request);}
  Object recheck(boolean typed,String path)throws Exception{return call(base.service,S,"recheckPostEffectChildWindow",
    new Class<?>[]{R,P,M,E},request,product,mark(0,0,0,0),stale(typed,path));}
  boolean current()throws Exception{return (Boolean)call(checked,"current",new Class<?>[]{R},request);}
  void note(Object value)throws Exception{call(request,"note",new Class<?>[]{ObservationDiagnostics.Event.class,boolean.class,W},
    ObservationDiagnostics.Event.SCREENSHOT_GRAPH_STALE,true,value);}
  void unchanged()throws Exception{
   check(number(request,"started")==1300L&&number(request,"deadline")==21300L,"same request/20s deadline");
   check(number(request,"postEffectTaskDeadline")==60000L&&number(request,"postEffectTransitionDeadline")==45950L,"task/transition deadlines unchanged");
   check(number(request,"taskReadOrdinal")==2&&get(request,"postEffectRetrySubmission")==proof,"no new request/proof");
   check(get(request,"captured")==base.graph&&get(product,"seal")==null&&get(product,"path")==null,"no publication or replacement graph");
   check(!Boolean.TRUE.equals(get(product,"published"))&&!Boolean.TRUE.equals(get(request,"shotPending")),"no callback/capture dispatched");
   check(base.permit.admitted(true)&&!base.permit.admitted(false),"same original second read admission");
   check(get(base.service,"current")==null,"no PhoneObservation publication");
  }
 }
 static void boundRefusal(String name,Edit edit){test(name,()->{Rig r=new Rig();check(r.bound(),"valid selector before edit");edit.run(r);
  boolean refused;try{refused=!r.bound();}catch(RuntimeException e){
   if(!e.getClass().getName().equals(S.getName()+"$ProfileOwnershipViolation"))throw e;refused=true;}
  check(refused,"changed private binding refuses");});}
 static void earlyRefusal(String name,Edit edit,boolean typed,String path){test(name,()->{
  Rig r=new Rig();edit.run(r);Object attempted=get(r.request,"postEffectChildIdentityRecheckAttempted");
  check(r.recheck(typed,path)==null,"original prerequisite refuses");
  check(attempted.equals(get(r.request,"postEffectChildIdentityRecheckAttempted")),"original window-read reservation unchanged");
 });}
 static void checkRefusal(String name,Edit edit){test(name,()->{Rig r=new Rig();edit.run(r);check(!r.current(),"typed result no longer current");
  r.note(r.checked);check(Boolean.TRUE.equals(get(r.request,"postEffectIdentityRejected")),"stale/unmatched result does not suppress original latch");});}
 static void actual()throws Exception{
  real=read("failed-native-census.json");intent=read("native-post-effect-observation-read-retry-01.json");result=read("result.json");
  List<Map<String,Object>> records=rows(map(result.get("observation_diagnostics")).get("records"));
  test("actual_failed_result_and_once_dispatched_OPEN_remain_unchanged",()->{
   Map<String,Object> a=read("step-01-action.json"),out=read("native-app-outcome-01.json");
   check(TASK.equals(result.get("task_id"))&&"failed".equals(result.get("status"))&&n(result,"steps")==1,"exact failed task/one step");
   check(Boolean.TRUE.equals(a.get("accepted"))&&Boolean.TRUE.equals(a.get("dispatched"))&&Boolean.FALSE.equals(a.get("stale")),"actual OPEN dispatched once");
   check(Boolean.TRUE.equals(map(intent.get("entered_action")).get("effect_entered")),"entered-action permit evidence");
   check(Boolean.FALSE.equals(intent.get("action_replayed"))&&Boolean.FALSE.equals(intent.get("old_request_renewed")),"no input replay or old-request renewal");
   check(n(map(intent.get("entered_action")),"drained_outcome_elapsed_ms")==2175824261L,"actual completed callback outcome");
   check(Boolean.TRUE.equals(result.get("cleanup_known"))&&Boolean.FALSE.equals(result.get("completion_verified")),"cleanup is not business completion");
  });
  test("actual_first_child_had_complete_same_window_recheck_and_single_successor",()->{
   Map<String,Object> old=records.get(1),d=map(old.get("post_effect_child_identity_recheck")),proof=map(intent.get("failed_read_terminal"));
   check(records.size()==3&&"d2f4042f012b4ee0b65f37d90c78f2ca".equals(old.get("request_id")),"exact first post-effect request");
   check("0/0/7/0".equals(d.get("child_path"))&&"same_identity_read_complete".equals(d.get("status")),"actual first typed child/window read");
   check(n(d,"read_started_elapsed_ms")==2175831565L&&n(d,"read_completed_elapsed_ms")==2175831759L,"actual full-window read interval");
   check(d.get("capture_window_sha256").equals(d.get("rechecked_window_sha256"))&&Boolean.TRUE.equals(d.get("same_identity_at_note")),"actual same window at note");
   check(n(proof,"read_queue_drain_observed_elapsed_ms")==2175831769L&&n(intent,"new_read_ordinal")==1,"one drained new read");
   check("typed_pixel_child_unavailable_after_full_window_recheck".equals(proof.get("reason")),"exact producer kind");
  });
  test("actual_second_child_was_not_rechecked_not_proved_different",()->{
   Map<String,Object> last=records.get(2),d=map(last.get("post_effect_child_identity_recheck"));
   check("cb47375ce3b14264a4e4170fe86a7370".equals(last.get("request_id")),"exact successor");
   check("0/0/0/0".equals(d.get("child_path"))&&"not_eligible".equals(d.get("status")),"actual second typed failure");
   check(d.get("read_started_elapsed_ms")==null&&d.get("read_completed_elapsed_ms")==null,"no second window-only result existed");
   check(Boolean.FALSE.equals(d.get("prior_identity_rejection")),"no prior actual identity latch recorded");
   check(n(last,"started_elapsed_ms")==2175831923L&&n(last,"deadline_elapsed_ms")==2175851922L,"original successor clock bounds");
   check(n(last,"snapshot_elapsed_ms")==2175834890L&&"screenshot_graph".equals(last.get("phase")),"actual 2967ms terminal");
   check(n(intent,"original_transition_deadline_elapsed_ms")==2175869261L&&n(intent,"original_task_deadline_elapsed_ms")==2176237817L,"original deadlines retained");
  });
  test("actual_mask36_is_currentness_and_late_content_not_identity_difference",()->{
   Map<String,Object> h=map(map(records.get(2).get("ctrip_native_read")).get("last_helper"));
   check("SAMPLE_CURRENT_REFUSED".equals(h.get("reason"))&&n(h,"failure_mask")==36,"actual diagnostic mask");
   check((36&4)!=0&&(36&32)!=0&&(36&~(4|32))==0,"source-defined initial-current and watermark bits only");
   check(Boolean.FALSE.equals(h.get("initial_current")),"actual currentness false");
   check(nums(h.get("end_marks")).equals(Arrays.asList(5L,0L,5L,0L))&&nums(h.get("current_marks")).equals(Arrays.asList(7L,0L,7L,0L)),"content-only late endpoint");
   check(n(map(records.get(2).get("ctrip_native_read")),"outer_records")==0,"publication path not reached");
  });
  test("actual_selected_complete_sample_pair_all_276_nodes_and_windows_equal",()->{
   Map<String,Object> a=map(real.get("before")),b=map(real.get("after"));
   check("sample_graph".equals(real.get("selected_pair_stage"))&&n(real,"selected_pair_ordinal")==2,"sample pair not failed screenshot read");
   check("cb47375ce3b14264a4e4170fe86a7370".equals(real.get("request_id"))&&Boolean.TRUE.equals(real.get("complete_pair_recorded")),"same successor original pair");
   check(Boolean.TRUE.equals(a.get("native_nodes_complete"))&&Boolean.TRUE.equals(b.get("native_nodes_complete")),"both arrays complete");
   List<Map<String,Object>> aa=rows(a.get("native_nodes")),bb=rows(b.get("native_nodes"));
   check(aa.size()==276&&bb.size()==276&&aa.equals(bb),"entire original node arrays equal");
   for(Map<String,Object> row:aa)new NativeActionSnapshotCheck.Node(row);
   check(a.get("identity").equals(b.get("identity")),"full original identity equal");
   check(map(a.get("read")).get("reported_windows").equals(map(b.get("read")).get("reported_windows")),"complete reported windows equal");
   for(String k:Arrays.asList("app_tree_sha256","observation_state_sha256","window_metadata_sha256"))check(a.get(k).equals(b.get(k)),"original "+k+" equal");
   check(Boolean.FALSE.equals(real.get("grants_publication"))&&Boolean.FALSE.equals(real.get("grants_action_authority")),"selected pair grants no publication/input");
  });
 }
 static void common()throws Exception{
  test("real_closed_OPEN_permit_and_private_proof_with_declared_IO_port",()->{
   Rig r=new Rig();check(r.owner(),"real post-effect owner over authored detached context");
   check(get(r.proof,"identity")==get(r.handoff,"identity"),"actual private constructor keeps exact handoff identity");
   Map<String,Object> e=map(call(r.proof,"evidence",new Class<?>[]{}));
   check(Boolean.FALSE.equals(e.get("action_replayed"))&&Boolean.FALSE.equals(e.get("grants_action_authority")),"private proof gives no input authority");r.unchanged();
  });
  test("baseline_actual_eligibility_veto_or_candidate_exact_successor_selector",()->{
   Rig r=new Rig();if(candidate)check(r.bound(),"new selector accepts the exact consumed successor");
   else {check(r.recheck(true,"0/0/0/0")==null,"original full recheck rejects successor before IO");
    check(!Boolean.TRUE.equals(get(r.request,"postEffectChildIdentityRecheckAttempted")),"original recheck never entered");}
   r.unchanged();
  });
  test("missing_window_result_keeps_original_identity_latch",()->{
   Rig r=new Rig();r.note(null);check(Boolean.TRUE.equals(get(r.request,"postEffectIdentityRejected")),"child failure alone never becomes same owner");
   check(number(r.request,"postEffectSamplingTypedChildFailures")==1,"original typed failure count retained");r.unchanged();
  });
  test("real_current_window_result_only_suppresses_latch_and_grants_nothing",()->{
   Rig r=new Rig();put(r.request,"postEffectChildIdentityRecheckAttempted",true);check(r.current(),"declared complete window output current");
   r.note(r.checked);check(!Boolean.TRUE.equals(get(r.request,"postEffectIdentityRejected")),"only same-window result avoids latch");
   check(number(r.request,"postEffectSamplingTypedChildFailures")==1,"failure retained although body discarded");
   r.unchanged();
  });
  test("successor_cannot_mint_another_post_effect_read_proof",()->{
   Rig r=new Rig();put(r.request,"postEffectChildIdentityRecheckAttempted",true);
   check(call(r.base.service,S,"postEffectPixelChildRetryCandidate",new Class<?>[]{R,P,W},r.request,r.product,r.checked)==null,"original one-new-request veto preserved");
   check(!((AtomicBoolean)get(r.proof,"consumed")).compareAndSet(false,true),"same proof cannot consume twice");r.unchanged();
  });
  test("original_proof_identity_api_refuses_consumed_state",()->{
   Rig r=new Rig();boolean denied=false;
   try{call(r.proof,"requireOriginal",new Class<?>[]{Object.class,Object.class,NativeAppSession.class,NativeAppSession.PostActionReadAccess.class,
    String.class,Object.class,BackgroundSession.class,long.class},r.base.service,r.base.controller,r.base.session,r.base.permit,r.base.task,r.base.auth,r.base.background,60000L);}
   catch(IllegalStateException expected){denied=true;}check(denied,"original consumption contract still rejects");r.unchanged();
  });
  checkRefusal("typed_window_result_wrong_request",r->put(r.checked,"request",r.oldRequest));
  checkRefusal("typed_window_result_token_changed",r->put(r.request,"token",25L));
  checkRefusal("typed_window_result_event_changed",r->{put(r.request,"events",1L);put(r.request,"contentEvents",1L);});
  checkRefusal("typed_window_result_cancelled",r->r.base.cancelled.set(true));
  checkRefusal("typed_window_result_request_expired",r->android.os.SystemClock.setHostElapsedRealtime(21300));
  checkRefusal("typed_window_result_transition_expired",r->put(r.request,"postEffectTransitionDeadline",1400L));
  checkRefusal("typed_window_result_task_expired",r->put(r.request,"postEffectTaskDeadline",1400L));
  checkRefusal("typed_window_result_incomplete_graph",r->put(r.base.graph,"nativeObservationComplete",false));
  checkRefusal("typed_window_result_truncated_graph",r->put(r.base.graph,"truncated",true));
 }
 static void added()throws Exception{
  test("selector_repeat_does_not_consume_recheck_or_change_any_budget",()->{Rig r=new Rig();check(r.bound()&&r.bound(),"pure binding may be checked repeatedly");
   check(!Boolean.TRUE.equals(get(r.request,"postEffectChildIdentityRecheckAttempted")),"selector performs no window read");r.unchanged();});
  boundRefusal("unconsumed_proof",r->((AtomicBoolean)get(r.proof,"consumed")).set(false));
  boundRefusal("missing_consumed_request_id",r->put(r.proof,"consumedRequestId",null));
  boundRefusal("other_consumed_request_id",r->put(r.proof,"consumedRequestId",id("other-request")));
  boundRefusal("old_failed_request_cannot_be_successor",r->put(r.proof,"requestId",get(r.request,"requestId")));
  boundRefusal("foreign_service",r->put(r.proof,"issuer",empty(S)));
  boundRefusal("foreign_controller",r->put(r.proof,"controller",empty(LocalTaskController.class)));
  boundRefusal("foreign_native_task",r->put(r.proof,"nativeTask",empty(NativeAppSession.class)));
  boundRefusal("foreign_authorization",r->put(r.proof,"authorization",new Object()));
  boundRefusal("foreign_background",r->put(r.proof,"background",empty(BackgroundSession.class)));
  boundRefusal("foreign_task_id",r->put(r.proof,"taskId",id("other-task")));
  boundRefusal("foreign_permit",r->put(r.proof,"permit",empty(NativeAppSession.PostEffectReadPermit.class)));
  boundRefusal("wrong_successor_ordinal",r->put(r.request,"taskReadOrdinal",3));
  boundRefusal("ordinal_wraparound",r->put(r.proof,"readOrdinal",Integer.MAX_VALUE));
  boundRefusal("successor_before_original_drain",r->put(r.proof,"drainedAt",1301L));
  boundRefusal("wrong_original_task_deadline",r->put(r.proof,"taskDeadline",60001L));
  boundRefusal("wrong_original_transition_deadline",r->put(r.proof,"transitionDeadline",45951L));
  boundRefusal("wrong_private_identity_object",r->put(r.request,"postEffectIdentity",create(type("NativeReadIdentity"),new Class<?>[]{G},r.base.graph)));
  boundRefusal("wrong_failure_kind",r->put(r.proof,"reason","sampling_exhaustion"));
  boundRefusal("missing_pixel_handoff",r->put(r.handoff,"pixelReadIdentity",null));
  boundRefusal("AX_handoff_cannot_borrow_pixel_route",r->put(r.handoff,"axReadIdentity",Collections.<String,Object>emptyMap()));
  boundRefusal("foreign_handoff_issuer",r->put(r.handoff,"issuer",empty(S)));
  boundRefusal("foreign_handoff_request",r->put(r.handoff,"requestId",id("other-failed-request")));
  boundRefusal("different_window_identity",r->put(r.base.graph,"windowId",703));
  boundRefusal("different_profile_task_token",r->{WindowOwnership w=new WindowOwnership(r.base.profile,GEN,7,702,7021,7020,
    "42345678-1234-4234-8234-123456789abc",PROOF,10,10L,r.base.profile.fullUid,800,9800);put(r.base.graph,"profileWindow",w);});
  earlyRefusal("original_once_per_request_window_check_remains",r->put(r.request,"postEffectChildIdentityRecheckAttempted",true),true,"0/0/0/0");
  earlyRefusal("untyped_failure_has_no_recheck",r->{},false,"0/0/0/0");
  earlyRefusal("root_failure_has_no_child_recheck",r->{},true,"0");
  earlyRefusal("noncanonical_path_has_no_recheck",r->{},true,"0/01");
  earlyRefusal("AX_mode_stays_excluded",r->put(r.request,"nativeAxMode",r.base.mode),true,"0/0/0/0");
  earlyRefusal("initial_controller_stays_excluded",r->put(r.request,"initialController",r.base.controller),true,"0/0/0/0");
  earlyRefusal("incomplete_source_stays_excluded",r->put(r.base.graph,"nativeObservationComplete",false),true,"0/0/0/0");
  earlyRefusal("physical_display_stays_excluded",r->put(r.request,"displayId",0),true,"0/0/0/0");
  earlyRefusal("revoked_live_controller_stays_excluded",r->put(r.base.service,"ownedController",null),true,"0/0/0/0");
 }
 public static void main(String[] args)throws Exception{
  candidate="candidate".equals(args[0]);originals=Paths.get(args[1]);
  Field f=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");f.setAccessible(true);CtripForwardBaselineHostTest.unsafe=f.get(null);
  actual();common();if(candidate)added();
  boolean passed=true;for(Map<String,Object> r:results)passed&=Boolean.TRUE.equals(r.get("passed"));
  Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.post-effect-child-successor172.host.v1");out.put("passed",passed);
  out.put("mode",args[0]);out.put("cases",results.size());out.put("assertions",checks);out.put("case_details",results);
  out.put("actual_task",TASK);out.put("actual_sample_pair_nodes",276);out.put("actual_original_failure_preserved",true);
  out.put("actual_failed_screenshot_window_identity_known",false);out.put("window_IO_result_port","HOST_AUTHORED detached same-window result");
  out.put("consumed_admission_output_port","HOST_AUTHORED; original admission checks source-preserved");
  out.put("Android_window_IPC_executed",false);out.put("Service_callback_queue_executed",false);out.put("new_complete_observation_published",false);
  out.put("phone_operations",0);out.put("business_success",false);
  ((AtomicBoolean)get(S,"observationIoBusy")).set(false);put(S,"live",null);
  Files.write(Paths.get(args[2]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(new JSONObject(out).toString());if(!passed)System.exit(1);
 }
}
