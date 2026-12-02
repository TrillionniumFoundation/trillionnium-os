package org.trillionnium.hepta.local;
import android.net.LocalSocket;
import android.os.SystemClock;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import static org.trillionnium.hepta.local.NativeCalendarDateActionHostTest.*;

/** Current private Session -> actual calendar ActionWork/slot -> final send gate.
 * Graph/pixels, process reply, owned lifecycle and cost clocks are synthetic ports.
 * No phone/model execution; prior082 clocks motivate only the source-age vector. */
public final class CalendarFinalInputHost {
 static void setup(String[] args)throws Exception{
  NativeCalendarDateActionHostTest.out=Paths.get(args[0]);
  NativeCalendarDateActionHostTest.work=Paths.get(args[1]);Files.createDirectories(work);
  Path image=work.resolve("synthetic-source.png");
  java.awt.image.BufferedImage pixels=new java.awt.image.BufferedImage(1224,2992,java.awt.image.BufferedImage.TYPE_INT_RGB);
  for(int y=0;y<pixels.getHeight();y++)for(int x=0;x<pixels.getWidth();x++)pixels.setRGB(x,y,0x204060|((x%32)<<16)|((y%32)<<8));
  check(javax.imageio.ImageIO.write(pixels,"png",image.toFile()),"synthetic PNG setup");
  NativeCalendarDateActionHostTest.png=Files.readAllBytes(image);
  NativeCalendarDateModelHostTest.template=Files.readAllBytes(Paths.get(args[2]));
 }
 static void noInput(Env e,HeptaAccessibilityService.CalendarActionResult result,String why){
  check(!result.outcome.accepted&&!result.outcome.dispatched&&e.calendarWrites==0,why+": "+result.outcome.detail);
  check(!e.service.hostSlotPending(),why+" original slot drained");
 }
 static void costVector(boolean before)throws Exception{try(Env e=new Env()){
  e.register();NativeAppSession.CalendarPermit permit=e.await(true);
  long captured=permit.fresh().facts.capturedElapsedMs;
  long deadline=permit.deadlineElapsed;int checksBefore=e.installedChecks;
  // Actual082 queue-minus-fresh = 1394ms. Costs below are declared synthetic
  // boundary values, not measurements of the old graph/disk/CPU implementation.
  SystemClock.now=captured+1394;e.installedCostMs=150;
  e.service.graphProvider=()->{
   SystemClock.now+=400;
   return new HeptaAccessibilityService.Graph(e.service,e.service.current,SystemClock.now,SystemClock.now);
  };
  HeptaAccessibilityService.CalendarActionResult result=e.directAction(permit);
  Map<String,Object> v=new LinkedHashMap<String,Object>();
  v.put("actual082_queue_age_ms",1394);v.put("synthetic_each_installed_full_check_ms",150);
  v.put("synthetic_graph_cost_ms",400);v.put("original_fresh_capture_elapsed_ms",captured);
  v.put("finished_elapsed_ms",SystemClock.now);v.put("original_action_deadline_elapsed_ms",deadline);
  v.put("installed_check_calls",e.installedChecks-checksBefore);v.put("input_frames",e.calendarWrites);
  v.put("baseline_counterfactual",before);v.put("result",result.evidence());
  Files.write(out.resolve(before?"BASELINE-COST-VECTOR.json":"CURRENT-COST-VECTOR.json"),bytes(new JSONObject(v).toString(2)));
  if(before){
   noInput(e,result,"actual082 repeated full guards exhaust synthetic fresh budget");
   check(SystemClock.now-captured>2000,"counterfactual expired actual unchanged 2s");
  }else{
   check(result.outcome.accepted&&result.outcome.dispatched&&e.calendarWrites==1,"current one full final fence permits only still-fresh effect: "+result.outcome.detail);
   check(SystemClock.now-captured<=2000,"no extension of original 2s");
   check(e.installedChecks-checksBefore==1,"exactly one full source/installed verifier at final graph fence");
   check(Collections.frequency(e.journals,"native-calendar-input-attempt.json")==1,"one actual durable input claim");
  }
  check(permit.deadlineElapsed==deadline,"unchanged original 8s deadline");
 }}
 public static void main(String[] args)throws Exception{
  setup(args);boolean before=args.length>3&&args[3].equals("baseline");
  if(before){one("actual082_counterfactual_repeated_checks_spend_same_original_fresh_budget",()->costVector(true));}
  else{
   one("current_one_final_full_fence_with_actual082_queue_age_and_synthetic_costs",()->costVector(false));
   one("actual_private_capabilities_remain_unconstructible",()->privateTypes());
   one("current_final_slot_BG_receipt_and_new_FORM_date_chain",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    HeptaAccessibilityService.CalendarActionResult result=e.act(permit);
    check(result.outcome.accepted&&result.outcome.dispatched&&e.calendarWrites==1,"one actual host wire receipt");
    check(!Boolean.TRUE.equals(result.evidence().get("date_selection_verified")),"effect does not prove date");
    NativeAppSession.CalendarSelectionEvidence selected=e.select(permit,result,false);
    check(selected!=null&&Boolean.TRUE.equals(selected.evidence().get("date_selection_verified")),"separate actual new FORM verifier");
    check(Boolean.FALSE.equals(selected.evidence().get("business_verified")),"no business success");
    reject(()->e.service.performNativeCalendarDate(e.controller,permit,()->false,r->{}));
    check(e.calendarWrites==1,"consumed permit cannot replay");
   }});
   one("changed_complete_graph_is_rejected_before_any_input",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    e.service.graphProvider=()->new HeptaAccessibilityService.Graph(e.service,e.phone(NativeCalendarDateSessionHostTest.calendarNodes(),SystemClock.now,"changed-calendar",e.image),SystemClock.now,SystemClock.now);
    noInput(e,e.act(permit),"complete tree changed");
   }});
   one("changed_window_is_rejected_before_any_input",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    e.service.graphProvider=()->{HeptaAccessibilityService.Graph g=new HeptaAccessibilityService.Graph(e.service,e.service.current,SystemClock.now,SystemClock.now);g.windowId++;return g;};
    noInput(e,e.act(permit),"owned window changed");
   }});
   one("changed_original_source_PNG_after_durable_claim_still_rejected",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    e.afterInputJournal=()->{try{append(e.image);}catch(Exception x){throw new IllegalStateException(x);}};
    noInput(e,e.directAction(permit),"original source modified");
    check(Collections.frequency(e.journals,"native-calendar-input-attempt.json")==1,"original durable claim remains");
   }});
   one("changed_fresh_PNG_after_durable_claim_still_rejected",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    e.afterInputJournal=()->{try{append(permit.fresh().image.image.toPath());}catch(Exception x){throw new IllegalStateException(x);}};
    noInput(e,e.directAction(permit),"fresh source modified");
   }});
   one("wrong_authorization_after_claim_refuses_and_spends_input",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    e.afterInputJournal=()->e.service.taskAuthorization=e.gate.authorization.bind(TASK);
    noInput(e,e.directAction(permit),"authorization instance changed");
    reject(()->e.service.performNativeCalendarDate(e.controller,permit,()->false,r->{}));
   }});
   one("retired_source_lifetime_rejected_by_final_original_guard",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);e.afterInputJournal=()->e.sourceRetired=true;
    noInput(e,e.directAction(permit),"source lifetime retired");
   }});
   one("event_after_durable_claim_refuses_without_reusing_quota",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);e.afterInputJournal=()->e.service.hostEvent();
    noInput(e,e.directAction(permit),"fresh event watermark changed");
    reject(()->e.service.performNativeCalendarDate(e.controller,permit,()->false,r->{}));
   }});
   one("durable_claim_failure_never_sends_or_replays",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);e.failInputJournal=true;
    noInput(e,e.directAction(permit),"claim persistence failed");
    reject(()->e.service.performNativeCalendarDate(e.controller,permit,()->false,r->{}));
   }});
   one("queued_worker_fresh_2s_and_original_8s_deadlines_unchanged",()->{
    try(Env e=new Env()){e.register();NativeAppSession.CalendarPermit permit=e.await(true);long deadline=permit.deadlineElapsed;
     SystemClock.now=permit.fresh().facts.capturedElapsedMs+2001;
     noInput(e,e.directAction(permit),"queued original capture expired");check(permit.deadlineElapsed==deadline,"no fresh deadline renewal");}
    try(Env e=new Env()){e.register();NativeAppSession.CalendarPermit permit=e.await(true);long deadline=permit.deadlineElapsed;
     SystemClock.now=deadline;reject(()->e.service.performNativeCalendarDate(e.controller,permit,()->false,r->{}));
     check(e.calendarWrites==0&&permit.deadlineElapsed==deadline,"original action deadline preserved");}
   });
   one("final_full_verifier_crossing_2s_refuses_before_dispatch",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    SystemClock.now=permit.fresh().facts.capturedElapsedMs+1990;e.installedCostMs=20;
    noInput(e,e.directAction(permit),"last complete verification expired");
   }});
   one("cancel_after_authenticated_connect_is_checked_before_first_byte",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    LocalSocket.afterPeer=()->{Map<String,Object> state=e.service.hostLastExecution();if(state!=null&&Boolean.TRUE.equals(state.get("effect_entered")))e.controller.cancelled.set(true);};
    HeptaAccessibilityService.CalendarActionResult result=e.directAction(permit);
    check(!result.outcome.accepted&&e.calendarWrites==0&&!e.service.hostSlotPending(),"cancel after connect has zero actual wire; preserve conservative dispatch flag");
    JSONObject transport=e.background.evidence().getJSONObject("calendar_date_client_transport");
    check(transport.getBoolean("root_peer_verified")&&!transport.getBoolean("request_write_attempted"),"actual prewrite final fence");
   }});
   one("clock_expiry_after_authenticated_connect_refuses_before_first_byte",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);
    LocalSocket.afterPeer=()->{Map<String,Object> state=e.service.hostLastExecution();if(state!=null&&Boolean.TRUE.equals(state.get("effect_entered")))SystemClock.now=permit.fresh().facts.capturedElapsedMs+2001;};
    HeptaAccessibilityService.CalendarActionResult result=e.directAction(permit);
    check(!result.outcome.accepted&&e.calendarWrites==0&&!e.service.hostSlotPending(),"connect expiry has zero actual wire; preserve conservative dispatch flag");
    check(!e.background.evidence().getJSONObject("calendar_date_client_transport").getBoolean("request_write_attempted"),"no bytes after original 2s");
   }});
   one("scope_monitor_retirement_and_original_deadline_still_refuse",()->{queuedRefusal("cancel");queuedRefusal("retired");queuedRefusal("deadline");});
   one("wrong_date_after_platform_receipt_remains_refused_no_query",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);HeptaAccessibilityService.CalendarActionResult result=e.act(permit);
    check(result.outcome.accepted,"host platform receipt only");reject(()->e.select(permit,result,true));
    check(e.calendarWrites==1&&!Files.exists(e.directory.resolve("native-calendar-selection-evidence.json")),"no date-success evidence");
    reject(()->e.session.requireModelPlanning());
   }});
   one("unknown_post_send_response_preserves_one_possible_input_never_retries",()->{try(Env e=new Env()){
    e.register();NativeAppSession.CalendarPermit permit=e.await(true);e.unknownReply=true;
    HeptaAccessibilityService.CalendarActionResult result=e.directAction(permit);
    check(!result.outcome.accepted&&result.outcome.dispatched&&e.calendarWrites==1,"possible effect stays unknown");
    reject(()->permit.claimSelectionRead(result));reject(()->e.service.performNativeCalendarDate(e.controller,permit,()->false,r->{}));
    check(e.calendarWrites==1,"never send twice");
   }});
  }
  boolean ok=true;for(Map<String,Object> value:cases)ok&=Boolean.TRUE.equals(value.get("passed"));
  Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("all_pass",ok);report.put("cases",cases.size());report.put("assertions",total());
  report.put("case_results",cases);report.put("actual_private_session_action_slot_final_send_methods",true);
  report.put("synthetic_pixel_capture",true);report.put("synthetic_lifecycle_authority",true);
  report.put("synthetic_clock_costs_not_device_performance",true);report.put("phone_operations",0);report.put("model_executions",0);
  report.put("actual_phone_calendar_success",false);
  Files.write(out.resolve("CASES.json"),bytes(new JSONObject(report).toString(2)));
  System.out.println(new JSONObject(report).toString());if(!ok)throw new AssertionError("calendar final-input host gate failed");
 }
}
