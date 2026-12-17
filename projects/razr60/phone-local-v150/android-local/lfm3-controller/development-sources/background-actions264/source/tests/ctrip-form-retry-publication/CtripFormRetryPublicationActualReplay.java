package org.trillionnium.hepta.local;
import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;
import org.trillionnium.hepta.background.WindowOwnership;
import static org.trillionnium.hepta.local.CtripForwardBaselineHostTest.*;
/** Real c015 archived values plus the unchanged detached-Service fixture.
 * The consumed-state port represents admission output, not Android lease/window
 * IPC. The runner checks the original consume predicate/CAS/clock byte for byte. */
public final class CtripFormRetryPublicationActualReplay {
 static final Class<?> SERVICE=HeptaAccessibilityService.class,REQUEST=type("ObservationRequest"),PRODUCT=type("ObservationProduct"),
  GRAPH=type("Graph"),MARK=type("ObservationEventWatermark"),WINDOW=type("FrozenObservationWindow"),
  RETRY=type("NativeObservationRetryProof"),HISTORY=type("CtripFormPublicationHistory");
 static Path originals;static Map<String,Object> actual,intent,result,binding,comparison;
 static boolean candidate;static int checks;static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
 interface Case{void run()throws Exception;}interface Edit{void run(Rig f)throws Exception;}
 static void check(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 static void test(String name,Case body){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);results.add(r);int start=checks;
  try{body.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false);r.put("error",e.toString());e.printStackTrace();}r.put("assertions",checks-start);}
 @SuppressWarnings("unchecked") static Map<String,Object> map(Object v){return (Map<String,Object>)v;}
 @SuppressWarnings("unchecked") static List<Map<String,Object>> maps(Object v){return (List<Map<String,Object>>)v;}
 static Map<String,Object> read(String name)throws Exception{return map(CtripFormPublicationActualHostTest.value(new JSONObject(
  new String(Files.readAllBytes(originals.resolve(name)),StandardCharsets.UTF_8))));}
 static long n(Map<String,Object> v,String k){return ((Number)v.get(k)).longValue();}
 static List<Long> numbers(Object v){List<Long> out=new ArrayList<Long>();for(Object x:(List<?>)v)out.add(((Number)x).longValue());return out;}
 static NativeActionSnapshotCheck.Snapshot snapshot(Map<String,Object> census)throws Exception{
  Map<String,Object> e=new TreeMap<String,Object>(map(census.get("identity"))),r=map(census.get("read"));
  List<Map<String,Object>> raw=maps(census.get("native_nodes"));
  e.put("origin_observation_id",map(intent.get("failed_read_terminal")).get("before_observation_id"));
  e.put("installed_set_sha256",map(binding.get("installed_app")).get("apk_set_sha256"));e.put("root_bounds",raw.get(0).get("bounds"));
  e.put("window_metadata_sha256",census.get("window_metadata_sha256"));e.put("reported_windows_sha256",NativeAppEvidence.fingerprint(r.get("reported_windows")));
  e.put("reported_windows_complete",r.get("reported_windows_complete"));e.put("ime_visibility",r.get("ime_visibility"));
  // Original private Snapshot capture/hash was not archived; this replay uses the
  // recorded complete-read time, explicitly not a new clock or original SHA claim.
  e.put("captured_elapsed_ms",r.get("read_completed_elapsed_ms"));e.put("full_native_complete",r.get("native_observation_complete"));
  e.put("visited",r.get("visited_nodes"));e.put("pending",r.get("pending_nodes_at_stop"));e.put("node_omissions",r.get("nodes_omitted_by_node_limit"));
  e.put("text_omissions",r.get("nodes_omitted_by_text_limit"));e.put("child_omissions",r.get("child_slots_omitted_by_traversal_limit"));
  List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();for(Map<String,Object> row:raw)nodes.add(new NativeActionSnapshotCheck.Node(row));
  return new NativeActionSnapshotCheck.Snapshot(e,nodes);
 }
 static Object newProof(Rig f,boolean consumed)throws Exception{
  android.os.SystemClock.setHostElapsedRealtime(500);
  Object failed=create(REQUEST,new Class<?>[]{String.class,File.class,HeptaAccessibilityService.ObservationCallback.class,
   HeptaAccessibilityService.Cancellation.class,long.class,BackgroundSession.class},
   f.base.task,new File("unopened-host-failed-request"),get(f.base.request,"callback"),get(f.base.request,"cancel"),20500L,f.base.background);
  put(failed,"readIdentity",create(type("NativeReadIdentity"),new Class<?>[]{GRAPH},f.base.graph));
  put(failed,"readBefore",f.original.old);put(failed,"readAuthorization",f.base.auth);put(failed,"failedAt",800L);put(failed,"finished",true);
  put(failed,"readWorksStarted",15);put(failed,"readWorksFinished",15);put(failed,"readGraphChanges",6);put(failed,"readCaptureFailures",3);
  Object proof=create(RETRY,new Class<?>[]{Object.class,Object.class,PhoneObservation.class,REQUEST,long.class},
   f.base.service,f.base.auth,f.original.old,failed,900L);
  // HOST_AUTHORED output port of the original successful private admission.
  ((AtomicBoolean)get(proof,"consumed")).set(consumed);
  if(candidate&&consumed)put(proof,"consumedRequestId",get(f.base.request,"requestId"));
  android.os.SystemClock.setHostElapsedRealtime(1140);return proof;
 }
 static final class Rig{
  final CtripFormPublicationActualHostTest.Contract original;final CtripForwardBaselineHostTest.Fixture base;Object proof,history;
  Rig(boolean retry,boolean consumed)throws Exception{original=new CtripFormPublicationActualHostTest.Contract();base=original.base;
   if(retry){proof=newProof(this,consumed);put(base.request,"retrySubmission",proof);}bindHistory();}
  void bindHistory()throws Exception{Object h=original.history;
   history=create(HISTORY,new Class<?>[]{SERVICE,REQUEST,PRODUCT,WINDOW,MARK,long.class,long.class},base.service,base.request,original.product,
    get(h,"window"),get(h,"windowCompleted"),number(h,"windowStartedAt"),number(h,"windowCompletedAt"));
   put(original.product,"formPublicationHistory",history);}
  boolean owner()throws Exception{return (Boolean)call(base.service,SERVICE,"ordinaryCtripFormPublicationOwner",new Class<?>[]{REQUEST,PRODUCT},base.request,original.product);}
  boolean accepted()throws Exception{return original.accepted();}
  void noAuthority()throws Exception{original.unchanged();
   check(get(base.service,"current")==original.old,"current unchanged");check(!Boolean.TRUE.equals(get(original.product,"published")),"no publication callback");
   check(get(base.request,"nativeAxReadyPair")==null&&get(base.request,"postEffectPermit")==null,"no AX/effect permit");
   check(!Boolean.TRUE.equals(get(base.request,"shotPending"))&&number(base.request,"readWorksStarted")==1,"no new capture/read worker");
   if(proof!=null){Map<String,Object> e=map(call(proof,"evidence",new Class<?>[]{}));
    check(Boolean.FALSE.equals(e.get("grants_action_authority"))&&Boolean.FALSE.equals(e.get("renews_failed_request")),"no input or renewal");
    check(n(e,"read_queue_drain_observed_elapsed_ms")==900,"stored drain unchanged");}}
 }
 static boolean rejected(Rig f)throws Exception{try{return !f.accepted();}catch(IllegalArgumentException e){return true;}
  catch(RuntimeException e){if(e.getClass().getName().endsWith("$ProfileOwnershipViolation"))return true;throw e;}}
 static void refuse(String name,Edit edit){test(name,()->{Rig f=new Rig(true,true);edit.run(f);check(rejected(f),"changed binding must refuse");});}
 static void actualCases()throws Exception{
  actual=read("failed-native-census.json");intent=read("native-observation-read-retry-01.json");result=read("result.json");binding=read("native-app-binding.json");
  test("actual_complete_281_pair_all_59_changes_unchanged_classifier",()->{
   NativeActionSnapshotCheck.Snapshot a=snapshot(map(actual.get("before"))),b=snapshot(map(actual.get("after")));
   check(a.nodes.size()==281&&b.nodes.size()==281,"both complete actual arrays");comparison=NativeCtripFormObservation.compare(a,b);
   check(((List<?>)comparison.get("changed_paths")).size()==59,"all 59 actual changes");
   check(Boolean.TRUE.equals(comparison.get("full_census_compared"))&&Boolean.FALSE.equals(comparison.get("grants_action_authority")),"complete comparison, no input grant");
   for(String p:a.nodes.keySet())if(p.equals("0/0/2")||p.startsWith("0/0/2/"))check(a.node(p).v.equals(b.node(p).v),"protected FORM unchanged "+p);
  });
  test("actual_second_action_unentered_and_original_failure_preserved",()->{
   Map<String,Object> a=read("step-02-action.json"),u=map(intent.get("unentered_action"));
   check("failed".equals(result.get("status")),"original failed status");
   check(Boolean.FALSE.equals(a.get("accepted"))&&Boolean.FALSE.equals(a.get("dispatched"))&&Boolean.TRUE.equals(a.get("stale")),"actual stale no-dispatch");
   check("12月10日明天".equals(map(a.get("action")).get("node_label")),"original date label");
   check("inspect_departure_year".equals(u.get("purpose"))&&Boolean.FALSE.equals(u.get("grants_action_authority")),"unentered purpose, no input grant");
   check(Boolean.TRUE.equals(u.get("fresh_observation_and_new_model_decision_required")),"fresh observation/new model required");
   check(Boolean.FALSE.equals(intent.get("action_replayed"))&&Boolean.FALSE.equals(intent.get("old_request_renewed")),"no replay or renewal");
  });
  test("actual_failed_terminal_drain_and_next_request_bound",()->{
   Map<String,Object> t=map(intent.get("failed_read_terminal"));List<Map<String,Object>> rec=maps(map(result.get("observation_diagnostics")).get("records"));
   check(rec.size()==4,"four actual reads");check("8123d6fdd6ad43269c8c177436d4d6e9".equals(t.get("failed_request_id"))&&t.get("failed_request_id").equals(rec.get(2).get("request_id")),"same failed request");
   check("4e41960affec4fe8bdff24f8fe70995a".equals(rec.get(3).get("request_id")),"unique actual next request");
   check(n(t,"failed_request_terminal_elapsed_ms")==2170449728L&&n(t,"read_queue_drain_observed_elapsed_ms")==2170449729L,"actual terminal then drain");
   check(n(t,"completed_read_works")==15&&n(t,"unknown_events")==0,"drained known read works");
   check(n(intent,"new_read_ordinal")==1&&n(intent,"original_task_deadline_elapsed_ms")==2170766636L,"one retry, unchanged task deadline");
   Map<String,Object> e=map(map(actual.get("before")).get("identity"));
   check(t.get("background_generation").equals(e.get("background_generation"))&&t.get("owner_sha256").equals(e.get("owner_sha256")),"same actual owner/generation");
   check(n(t,"display_id")==n(e,"display_id")&&n(t,"window_id")==n(e,"window_id"),"same actual owned display/window");
  });
  test("actual_req4_classifier_accepted_but_publication_not_covered",()->{
   Map<String,Object> last=maps(map(result.get("observation_diagnostics")).get("records")).get(3);
   Map<String,Object> d=map(last.get("ctrip_native_read")),h=map(d.get("last_helper")),o=map(d.get("last_outer"));
   check("CLASSIFIER_ACCEPTED".equals(h.get("reason"))&&"saved_complete".equals(o.get("stage")),"accepted classifier reached saved publication");
   check(n(h,"at_ms")==2170456464L&&n(o,"deadline_ms")==2170469916L,"actual before deadline");
   check(numbers(o.get("managed_checks")).equals(Arrays.asList(1L,1L,1L,1L,1L,1L)),"all actual managed checks");
   check(numbers(o.get("result")).equals(Arrays.asList(0L,1L,0L,0L)),"events covered, historical form not covered");
   check(n(map(last.get("events")),"SAVED_GRAPH_SEALED_CONTENT_CHANGED")==1,"original failure retained");
   check(Boolean.FALSE.equals(d.get("grants_action_authority")),"diagnostics grant no action");
  });
  test("actual_pair_changed_protected_date_rejected",()->{
   NativeActionSnapshotCheck.Snapshot a=snapshot(map(actual.get("before"))),b=snapshot(map(actual.get("after")));
   List<NativeActionSnapshotCheck.Node> rows=new ArrayList<NativeActionSnapshotCheck.Node>();
   for(NativeActionSnapshotCheck.Node row:b.nodes.values()){
    if(row.path.equals("0/0/2/5")){Map<String,Object> v=new TreeMap<String,Object>(row.v);v.put("text","12月11日后天");v.put("label","12月11日后天");rows.add(new NativeActionSnapshotCheck.Node(v));}
    else rows.add(row);}
   boolean fail=false;try{NativeCtripFormObservation.compare(a,new NativeActionSnapshotCheck.Snapshot(b.env,rows));}
   catch(IllegalArgumentException expected){fail=true;}check(fail,"protected date never dynamic-ad evidence");
  });
  CtripFormPublicationActualHostTest.real=actual;CtripFormPublicationActualHostTest.proof=comparison;
 }
 static void commonCases()throws Exception{
  test("ordinary_without_retry_unchanged",()->{Rig f=new Rig(false,false);check(f.accepted(),"ordinary owner/history");f.noAuthority();});
  test("consumed_same_request_only_changed_publication_result",()->{
   Rig f=new Rig(true,true);check(get(f.proof,"identity")!=get(f.base.request,"readIdentity"),"separate private identities with equal values");
   check(f.owner()==candidate,"candidate-only consumed retry owner");check(f.accepted()==candidate,"candidate-only retry history");
   if(candidate){check(f.accepted(),"history verification repeat does not consume");f.original.events(15,0,15,0);check(f.accepted(),"later typed content remains historical");}f.noAuthority();
  });
  test("unconsumed_retry_no_publication",()->{Rig f=new Rig(true,false);check(rejected(f),"unconsumed refused");f.noAuthority();});
  test("original_private_one_use_contract_preserved",()->{
   Rig f=new Rig(true,false);call(f.proof,"requireOriginal",new Class<?>[]{Object.class,String.class,Object.class,PhoneObservation.class},f.base.service,f.base.task,f.base.auth,f.original.old);
   check(!((AtomicBoolean)get(f.proof,"consumed")).get(),"original identity check does not consume");((AtomicBoolean)get(f.proof,"consumed")).set(true);
   boolean fail=false;try{call(f.proof,"requireOriginal",new Class<?>[]{Object.class,String.class,Object.class,PhoneObservation.class},f.base.service,f.base.task,f.base.auth,f.original.old);}
   catch(IllegalStateException expected){fail=true;}check(fail,"original check rejects consumed proof");
   check(!((AtomicBoolean)get(f.proof,"consumed")).compareAndSet(false,true),"same atomic bit cannot consume twice");
  });
 }
 static void candidateCases()throws Exception{
  refuse("consumed_missing_request_id",f->put(f.proof,"consumedRequestId",null));
  refuse("consumed_for_other_request",f->put(f.proof,"consumedRequestId",id("different-request")));
  refuse("old_failed_request_is_not_new_request",f->put(f.proof,"requestId",get(f.base.request,"requestId")));
  refuse("foreign_service",f->put(f.proof,"issuer",empty(SERVICE)));
  refuse("foreign_task",f->put(f.proof,"taskId",id("other-task")));
  refuse("foreign_authorization",f->put(f.proof,"authorization",new Object()));
  refuse("missing_authorization",f->put(f.proof,"authorization",null));
  refuse("foreign_before",f->put(f.proof,"before",empty(PhoneObservation.class)));
  refuse("foreign_background",f->put(f.proof,"background",empty(BackgroundSession.class)));
  refuse("request_before_original_drain",f->put(f.proof,"drainedAt",1001L));
  refuse("missing_identity",f->put(f.proof,"identity",null));
  refuse("changed_window",f->put(f.base.graph,"windowId",703));
  refuse("incomplete_graph",f->put(f.base.graph,"nativeObservationComplete",false));
  refuse("truncated_graph",f->put(f.base.graph,"truncated",true));
  refuse("changed_profile_task_token",f->{WindowOwnership w=new WindowOwnership(f.base.profile,GEN,7,702,7021,7020,"42345678-1234-4234-8234-123456789abc",PROOF,10,10L,f.base.profile.fullUid,800,9800);put(f.base.graph,"profileWindow",w);});
  refuse("same_value_proof_substitution_rejected_by_history",f->{put(f.base.request,"retrySubmission",newProof(f,true));check(f.owner(),"substituted values individually match owner");});
  refuse("proof_removed_after_history",f->{put(f.base.request,"retrySubmission",null);check(f.owner(),"ordinary owner alone cannot substitute history");});
  refuse("pre_consumption_history_cannot_be_promoted",f->{put(f.proof,"consumedRequestId",null);f.bindHistory();put(f.proof,"consumedRequestId",get(f.base.request,"requestId"));check(f.owner(),"current owner cannot update original history");});
  refuse("history_consumed_id_changed",f->put(f.history,"retryRequestId",id("different-history")));
  refuse("cancelled_request",f->f.base.cancelled.set(true));
  refuse("retired_request",f->put(f.base.request,"finished",true));
  refuse("inactive_request",f->put(f.base.service,"activeObservation",null));
  refuse("controller_replaced",f->put(f.base.service,"ownedController",empty(LocalTaskController.class)));
  refuse("task_lease_replaced",f->put(f.base.service,"lease",id("different-lease")));
  refuse("current_authorization_revoked",f->put(f.base.service,"taskAuthorization",null));
  refuse("before_no_longer_current",f->put(f.base.service,"current",empty(PhoneObservation.class)));
  refuse("post_effect_not_ordinary",f->put(f.base.request,"postEffectController",f.base.controller));
  refuse("initial_not_ordinary",f->put(f.base.request,"initialController",f.base.controller));
  refuse("AX_not_ordinary",f->put(f.base.request,"nativeAxMode",empty(type("NativeAxMode"))));
  refuse("read_recovery_rejected",f->put(f.base.request,"readRecoveryRejected",true));
  refuse("admission_ordinal_changed",f->put(f.base.service,"taskObservationAdmissions",3));
  refuse("unknown_event",f->f.original.events(14,1,13,0));
  refuse("window_boundary",f->f.original.events(14,0,13,1));
  refuse("original_deadline_reached",f->android.os.SystemClock.setHostElapsedRealtime(21000));
  refuse("clock_before_window_completed",f->android.os.SystemClock.setHostElapsedRealtime(1119));
  refuse("persisted_history_missing",f->put(f.original.product,"formHistoryPath",null));
 }
 public static void main(String[] args)throws Exception{
  candidate="candidate".equals(args[0]);originals=Paths.get(args[1]);Field uf=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");uf.setAccessible(true);
  CtripForwardBaselineHostTest.unsafe=uf.get(null);actualCases();commonCases();if(candidate)candidateCases();
  boolean passed=true;for(Map<String,Object> c:results)passed&=Boolean.TRUE.equals(c.get("passed"));
  Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.ctrip-form-retry-publication-actual.v1");out.put("passed",passed);
  out.put("mode",args[0]);out.put("cases",results.size());out.put("assertions",checks);out.put("case_details",results);
  out.put("actual_task","c015b95366a54ae5b488f64c90491fdc");out.put("actual_nodes_per_side",281);out.put("actual_changed_paths",59);
  out.put("original_private_snapshot_hash_claimed",false);out.put("snapshot_capture_time_port","archived read completion");
  out.put("consumed_admission_state","HOST_AUTHORED detached fixture, original consume body source-preserved");
  out.put("actual_Android_lease_or_window_IO_executed",false);out.put("Service_callback_queue_executed",false);out.put("live_publication_verified",false);
  out.put("phone_operations",0);out.put("business_success",false);
  Files.write(Paths.get(args[2]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  ((AtomicBoolean)get(SERVICE,"observationIoBusy")).set(false);put(SERVICE,"live",null);
  System.out.println(new JSONObject(out).toString());if(!passed)System.exit(1);
 }
}
