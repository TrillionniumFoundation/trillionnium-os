package org.trillionnium.hepta.local;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import org.json.*;
import org.trillionnium.hepta.background.*;
import static org.trillionnium.hepta.local.PublicDiagnosticServiceHost.*;
/** Synthetic Android request values; actual immutable auth, goal, selected target and diagnostic caller. */
public final class PublicInitialDiagnosticHostTest {
 static final String PUBLIC="在小米商城准备购买1件小米AX3000T，预算不超过200元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
 static final String MANUAL="测试采集订单预览[preview_open_sku]："+PUBLIC;
 static final String OTHER=PUBLIC.replace("200元","201元");
 static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();static int assertions;
 interface Work {void run()throws Exception;}
 static void ok(boolean value,String reason){assertions++;if(!value)throw new AssertionError(reason);}
 static boolean rejected(Work work)throws Exception{try{work.run();return false;}catch(IllegalArgumentException|IllegalStateException expected){return true;}}
 static String repeated(char c,int n){char[] x=new char[n];Arrays.fill(x,c);return new String(x);}
 static ProfileTarget target(){return target(10,10L,1010485,NativeXiaomiSearchInputObservation.VERSION_CODE,NativeXiaomiSearchInputObservation.BASE_APK_SHA256);}
 static ProfileTarget target(int user,long serial,int uid,long version,String apk){
  return new ProfileTarget(new ProfileIdentity(user,serial,0,ProfileIdentity.MANAGED),uid,NativeAppGoal.XIAOMI_PACKAGE,
    NativeAppGoal.XIAOMI_PACKAGE+"/com.xiaomi.shop2.activity.MainActivity",version,Collections.singletonMap("base",apk),Collections.singleton(repeated('9',64)));
 }
 static ObservationRequest request(PublicDiagnosticServiceHost h,String owner,ProfileTarget p,boolean independent){
  ObservationRequest r=h.request(owner,p,independent);h.taskGateForGraph=r.readAuthorization;return r;
 }
 static JSONObject finish(ObservationDiagnostics d,long end){
  d.finish("failed",end);JSONObject v=new JSONObject(d.privateCensusSnapshot(end+100));
  ok(v.getInt("additional_node_samples")==0&&v.getInt("additional_screenshots")==0&&!v.getBoolean("changes_deadline"),"diagnostic path adds no reads or time");
  ok(!v.getBoolean("grants_publication")&&!v.getBoolean("grants_action_authority")&&!v.getBoolean("business_verified")&&!v.getBoolean("sent_to_model"),"no diagnostic-derived authority or business success");
  return v;
 }
 static void one(String name,Work work){
  int start=assertions;Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
  try{work.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false);row.put("error",e.toString());e.printStackTrace();}
  row.put("assertions",assertions-start);cases.add(row);System.out.println((Boolean.TRUE.equals(row.get("passed"))?"PASS ":"FAIL ")+name);
 }
 static void positive(String owner,String state)throws Exception{
  PublicDiagnosticServiceHost h=new PublicDiagnosticServiceHost();ObservationRequest r=request(h,owner,target(),true);
  TaskAuthorization.Gate gate=(TaskAuthorization.Gate)r.readAuthorization;
  if(state.contains("refused"))ok(rejected(()->gate.check(null,repeated('a',32))),"actual Gate check refuses absent action");
  if(state.contains("retired"))gate.retire();
  Map<String,Object> before=gate.evidence();long deadline=r.deadline;
  boolean inactive=!state.equals("live");
  if(inactive){
   ok(rejected(()->gate.ready()),"original Gate remains unready");
   ok(rejected(()->gate.requireNativePreviewNavigation(r.background.selection,r.background.selection.taskTarget.nativeGoal)),"original action-capability path still refuses");
  }
  if(owner.equals(PUBLIC))ok(h.businessOwnerForHost(r)==!inactive,"original business owner readiness is unchanged");
  h.sample(r,1010,1100,"BEFORE_STALE");
  ObservationEventWatermark start=r.eventWatermark();r.events=1;r.contentEvents=1;SystemClock.now=1150;
  boolean retry=h.actualStaleCaller(r,new StaleObservation("stale:后台子节点已不可用，需重新观察",true,"0/1"),start);
  ok(retry&&r.initialIdentityRejected&&!h.businessOwnerForHost(r),"actual note latches refusal before writer; business owner rejects");
  h.sample(r,1200,1300,"AFTER_STALE");h.sample(r,1500,1600,"AFTER_STALE");
  JSONObject v=finish(r.trace,1700);
  ok(v.has("native_graph_stale_reads"),"PUBLIC_DIAGNOSTIC_STALE_MUST_BE_RECORDED_AFTER_ACTUAL_NOTE");
  JSONObject stale=v.getJSONArray("native_graph_stale_reads").getJSONObject(0);
  ok(stale.getString("phase").equals("screenshot_graph")&&stale.getString("cause").equals("child_refresh_unavailable")
    &&stale.getString("node_path").equals("0/1")&&stale.getLong("observed_elapsed_ms")==1150
    &&stale.getJSONObject("failure_watermark").getLong("content")==1&&!stale.getBoolean("complete_graph_returned"),"exact failure endpoint; no fabricated failed graph");
  ok(v.getBoolean("complete_pair_recorded")&&v.getString("selected_pair_stage").equals("sample_graph")
    &&v.toString().contains("BEFORE_STALE")&&v.toString().contains("AFTER_STALE"),"both actual completed sample writer calls retained across latch");
  ok(before.equals(gate.evidence()),"immutable diagnostic observation leaves full Gate evidence unchanged");
  if(inactive)ok(rejected(()->gate.ready())&&rejected(()->gate.requireNativePreviewNavigation(r.background.selection,r.background.selection.taskTarget.nativeGoal)),"no refused or retired Gate restored");
  ok(r.initialIdentityRejected&&!h.businessOwnerForHost(r)&&r.deadline==deadline&&r.intervalRetries==7&&r.token==11&&r.clearCalls==0&&h.workChecks==3,"original refusal, retry count, token, deadline and work sequence retained");
 }
 static void negative(String mode)throws Exception{
  PublicDiagnosticServiceHost h=new PublicDiagnosticServiceHost();ObservationRequest r;
  if(mode.equals("nonindependent"))r=request(h,PUBLIC,target(),false);
  else if(mode.equals("profile_user"))r=request(h,PUBLIC,target(11,11L,1110485,NativeXiaomiSearchInputObservation.VERSION_CODE,NativeXiaomiSearchInputObservation.BASE_APK_SHA256),true);
  else if(mode.equals("profile_serial"))r=request(h,PUBLIC,target(10,11L,1010485,NativeXiaomiSearchInputObservation.VERSION_CODE,NativeXiaomiSearchInputObservation.BASE_APK_SHA256),true);
  else r=request(h,PUBLIC,target(),true);
  TaskAuthorization.Gate original=(TaskAuthorization.Gate)r.readAuthorization;
  if(mode.equals("wrong_gate_type")){r.readAuthorization=new Object();h.taskAuthorization=r.readAuthorization;}
  if(mode.equals("gate_task")){r.readAuthorization=original.authorization.bind(repeated('8',32));h.taskAuthorization=r.readAuthorization;}
  if(mode.equals("gate_owner")){
   org.trillionnium.hepta.local.BackgroundSession.Selection other=selected(OTHER,target(),true);
   r.readAuthorization=TaskAuthorization.parse(OTHER).forExecutionSelection(other).bind(r.taskId);h.taskAuthorization=r.readAuthorization;
  }
  if(mode.equals("equal_rebuilt_selection"))r.background.selection=selected(PUBLIC,target(),true);
  if(mode.equals("different_goal_and_cap"))r.background.selection=selected(OTHER,target(),true);
  if(mode.equals("selection_full_uid"))r.background.selection=selected(PUBLIC,target(10,10L,1010486,NativeXiaomiSearchInputObservation.VERSION_CODE,NativeXiaomiSearchInputObservation.BASE_APK_SHA256),true);
  if(mode.equals("profile_version"))r.background.target=target(10,10L,1010485,NativeXiaomiSearchInputObservation.VERSION_CODE+1,NativeXiaomiSearchInputObservation.BASE_APK_SHA256);
  if(mode.equals("profile_apk"))r.background.target=target(10,10L,1010485,NativeXiaomiSearchInputObservation.VERSION_CODE,repeated('8',64));
  if(mode.equals("no_trace"))r.trace=null;
  if(mode.equals("no_initial"))r.initialController=null;
  if(mode.equals("active_request"))h.activeObservation=new ObservationRequest();
  if(mode.equals("finished"))r.finished=true;
  if(mode.equals("controller"))h.ownedController=new Object();
  if(mode.equals("authorization_reference"))h.taskAuthorization=new Object();
  if(mode.equals("native_task"))r.initialNativeTask=null;
  if(mode.equals("ordinal"))r.taskReadOrdinal=2;
  if(mode.equals("read_before"))r.readBefore=new Object();
  if(mode.equals("read_identity"))r.readIdentity=new NativeReadIdentity();
  if(mode.equals("initial_retry"))r.initialRetrySubmission=new Object();
  if(mode.equals("post_effect"))r.postEffectController=new Object();
  if(mode.equals("native_ax"))r.nativeAxMode=new Object();
  if(mode.equals("search_session"))h.nativeSearchSession=new Object();
  if(mode.equals("action_pending"))h.pendingAction=true;
  if(mode.equals("cancel_pending"))h.pendingCancel=true;
  if(mode.equals("main_display"))r.displayId=0;
  if(mode.equals("cover_display"))r.displayId=1;
  if(mode.equals("background_display"))r.background.display=10;
  if(mode.equals("background_owner"))r.background.ownerSha256=repeated('8',64);
  if(mode.equals("background_task"))r.background.taskId=repeated('8',32);
  if(mode.equals("background_generation"))r.background.generation="99999999-2222-3333-4444-555555555555";
  if(mode.equals("task_budget"))r.initialTaskDeadline=r.deadline-1;
  if(mode.equals("request_budget")){r.deadline++;r.trace=trace(r);}
  if(mode.equals("trace_time")){
   ObservationDiagnostics d=r.trace;r.trace=new ObservationDiagnostics(d.taskId,d.requestId,d.ownerSha,d.packageName,d.generation,d.displayId,1,d.started-1,d.deadline);
  }
  if(mode.equals("trace_owner")){
   ObservationDiagnostics d=r.trace;r.trace=new ObservationDiagnostics(d.taskId,d.requestId,repeated('8',64),d.packageName,d.generation,d.displayId,1,d.started,d.deadline);
  }
  if(mode.equals("trace_request")){
   ObservationDiagnostics d=r.trace;r.trace=new ObservationDiagnostics(d.taskId,repeated('8',32),d.ownerSha,d.packageName,d.generation,d.displayId,1,d.started,d.deadline);
  }
  ObservationDiagnostics d=r.trace==null?trace(r):r.trace;Map<String,Object> before=original.evidence();long deadline=r.deadline;
  ok(!h.diagnosticScopeForHost(r),"complete actual diagnostic owner rejects "+mode);
  h.sample(r,1010,1100,"A");SystemClock.now=1150;
  h.actualStaleCaller(r,new StaleObservation("stale:后台子节点已不可用，需重新观察",true,"0/1"),r.eventWatermark());
  h.sample(r,1200,1300,"B");
  JSONObject v=finish(d,1700);
  ok(!v.getBoolean("complete_pair_recorded")&&!v.has("native_graph_stale_reads"),"actual writer calls add no diagnostic for "+mode);
  ok(before.equals(original.evidence()),"foreign/rejected path does not mutate original Gate");
  ok(r.deadline==deadline&&r.intervalRetries==7&&r.token==11&&h.workChecks==2,"no new retries, input or deadline from refusal");
 }
 public static void main(String[] args)throws Exception{
  one("public_actual_note_then_both_writers",()->positive(PUBLIC,"live"));
  if(args.length<2||!args[1].equals("baseline-probe")){
   for(final String state:Arrays.asList("refused","retired","refused_retired"))one("public_"+state+"_Gate_diagnostics_leave_business_refused",()->positive(PUBLIC,state));
   one("original_manual_fixture_unchanged",()->positive(MANUAL,"live"));
   for(final String mode:Arrays.asList("wrong_gate_type","gate_task","gate_owner","equal_rebuilt_selection","different_goal_and_cap",
       "nonindependent","profile_user","profile_serial","selection_full_uid","profile_version","profile_apk",
       "no_trace","no_initial","active_request","finished","controller","authorization_reference","native_task","ordinal",
       "read_before","read_identity","initial_retry","post_effect","native_ax","search_session","action_pending","cancel_pending",
       "main_display","cover_display","background_display","background_owner","background_task","background_generation",
       "task_budget","request_budget","trace_time","trace_owner","trace_request")){
    one("actual_writers_reject_"+mode,()->negative(mode));
   }
   one("late_failure_log_does_not_extend_sample_or_action_budget",()->{
    PublicDiagnosticServiceHost h=new PublicDiagnosticServiceHost();ObservationRequest r=request(h,PUBLIC,target(),true);
    TaskAuthorization.Gate gate=(TaskAuthorization.Gate)r.readAuthorization;Map<String,Object> before=gate.evidence();long deadline=r.deadline;
    h.sample(r,deadline+1,deadline+2,"LATE_A");h.sample(r,deadline+3,deadline+4,"LATE_B");
    SystemClock.now=deadline+5;h.actualStaleCaller(r,new StaleObservation("stale:后台子节点已不可用，需重新观察",true,"0/1"),r.eventWatermark());
    JSONObject v=finish(r.trace,deadline+20);
    ok(!v.getBoolean("complete_pair_recorded"),"original tracker rejects expired sample endpoints");
    ok(v.has("native_graph_stale_reads")&&v.getJSONArray("native_graph_stale_reads").getJSONObject(0).getLong("observed_elapsed_ms")==deadline+5,"original late exception diagnostic is not an action or sample admission");
    ok(r.initialIdentityRejected&&!h.businessOwnerForHost(r)&&r.deadline==deadline&&before.equals(gate.evidence()),"late logging changes no authority or budget");
   });
  }
  boolean pass=true;Set<String> names=new HashSet<String>();
  for(Map<String,Object> row:cases){pass&=Boolean.TRUE.equals(row.get("passed"));if(!names.add((String)row.get("name")))throw new AssertionError("duplicate case");}
  JSONObject result=new JSONObject().put("schema","hepta.public-initial-diagnostic-caller.host-cases.v1").put("all_pass",pass)
    .put("case_count",cases.size()).put("assertions",assertions).put("cases",new JSONArray(cases))
    .put("actual_note_to_writers",true).put("actual_immutable_goal_authorization_selection",true)
    .put("framework_and_graph_values_synthetic",true).put("phone_operations",0).put("business_success",false);
  Files.write(Paths.get(args[0]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println("cases="+cases.size()+" assertions="+assertions+" all_pass="+pass);if(!pass)System.exit(1);
 }
}
