package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.WindowOwnership;

/** Whole production Session, original LTC waiter, Router, private Adapter return,
 * and actual fresh-pixel publication. The image/Android graph/installation/native
 * return are explicit synthetic ports; only the measured age gap is from phone080.
 * No model, Phone, input, selected date or business completion is claimed. */
public final class NativeCalendarSourceAdmissionHostTest {
    static Path out;static int checks;
    static final long START=NativeCalendarDateSessionHostTest.START;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work{void run()throws Exception;}
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static void refuse(Work w)throws Exception{boolean refused=false;try{w.run();}
        catch(IllegalArgumentException|IllegalStateException|IOException expected){refused=true;}
        check(refused,"required refusal missing");}
    static void one(String name,Work w){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);int before=checks;
        try{w.run();r.put("passed",true);}catch(Throwable x){r.put("passed",false);r.put("error",x.toString());StringWriter trace=new StringWriter();x.printStackTrace(new PrintWriter(trace));r.put("stack",trace.toString());}
        r.put("assertions",checks-before);cases.add(r);}
    static LocalRuntimeConfig tools(){return new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);}
    static RuntimeCalendarFixture.Env delayed()throws Exception{return new RuntimeCalendarFixture.Env(tools());}
    static void noRequest(RuntimeCalendarFixture.Env e){check(e.executor.size()==0&&e.controller.activeInference==null,"refused before any model enqueue");}
    public static void main(String[] args)throws Exception{
        NativeCalendarDateFreshHostTest.setup(args);out=Paths.get(args[0]);
        NativeCalendarDateModelHostTest.lfmTemplate=Files.readAllBytes(Paths.get(args[3]));
        one("actual1658ms_admission_then4172ms_postgrammar_delay_LTC_model_and_new_fresh_pixels",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            if(args.length>=5&&"original-reproduction".equals(args[4])){
                e.controller.hostModel(e.offer,"fixed exact date owner",e.offer.taskDeadlineElapsed);
                throw new AssertionError("unchanged080 must reject in original LTC waiter before native request");
            }
            long captured=e.source.capturedElapsedMillis;
            check(e.offer.offeredElapsed-captured==1658,"actual080 measured initial age");
            check(SystemClock.now-captured==4172,"actual080 measured terminal-age gap is an explicit synthetic scheduling port");
            Map<String,Object> evidence=e.offer.evidence();
            check(((Number)evidence.get("source_admitted_elapsed_ms")).longValue()==captured+1658,"one original post-check admission clock retained");
            check(((Number)evidence.get("source_admission_max_age_ms")).longValue()==2000,"original two-second initial bound");
            check(Boolean.TRUE.equals(evidence.get("source_admission_is_not_current_input_authority")),"no current input right from admission");
            check(e.offer.grammar()==e.grammar,"same grammar object after persistence");
            e.register();
            check(e.proof()!=null&&e.controller.activeInference==null,"actual LTC waiter and private Adapter registration complete");
            check(e.service.captureCalls==0,"model acceptance alone does not create a fresh frame");
            NativeAppSession.CalendarPermit permit=e.await(true);
            check(e.service.captureCalls==1&&e.service.graphReads==2,"one actual fresh producer captures and checks both complete graphs");
            check(e.service.current!=e.sourcePhone&&e.service.current.capturedElapsedMillis>=START+5000,"fresh observation really follows model completion");
            check(permit.deadlineElapsed==START+13000,"original callback plus eight seconds unchanged");
            permit.requireForAction(e.session,e.background);NativeCalendarDateFreshHostTest.noEffect(permit);
            Files.write(out.resolve("DELAYED-PERMIT.json"),new JSONObject(permit.evidence()).toString(2).getBytes(StandardCharsets.UTF_8));
            permit.close();
        }});
        if(args.length<5||!"original-reproduction".equals(args[4])){
        one("initial2001ms_source_is_refused_before_an_offer_can_be_admitted",()->{
            NativeCalendarDateSessionHostTest.Env e=new NativeCalendarDateSessionHostTest.Env();
            e.clock.now=e.calendarFrame.capturedElapsedMs+2001;
            refuse(()->e.offer());check(!e.journalLeaves.contains("native-calendar-date-offer.json"),"no admitted stale offer journal");
        });
        one("initial_full_check_expiry_retains_unadmitted_minus_one_and_spent_offer",()->{
            NativeCalendarDateSessionHostTest.Env e=new NativeCalendarDateSessionHostTest.Env();
            final long captured=e.calendarFrame.capturedElapsedMs;final int[] calls={0};
            NativeCalendarDateProtocol.Clock clock=()->captured+(calls[0]++==0?1658:2001);
            refuse(()->e.session.offerCalendarDate(e.envelope,e.model,clock,START+30000));
            NativeAppSession.CalendarOffer failed=(NativeAppSession.CalendarOffer)NativeCalendarDateFreshHostTest.field(e.session,"calendarDateOffer");
            check(failed!=null&&failed.closed(),"private offer remains consumed after full-check refusal");
            Map<String,Object> evidence=failed.evidence();
            check(((Number)evidence.get("source_admitted_elapsed_ms")).longValue()==-1,"never-admitted receipt is explicitly negative");
            check(Boolean.TRUE.equals(evidence.get("source_admission_is_not_current_input_authority")),"failure has no input authority");
            check(!e.journalLeaves.contains("native-calendar-date-offer.json"),"no admitted journal after failed complete check");
            refuse(()->failed.grammar());refuse(()->failed.modelCallback(new NativeCalendarDateFreshHostTest.Signal()));
            e.clock.now=captured+1658;refuse(()->e.offer());
        });
        one("admitted_offer_journal_failure_remains_closed_and_cannot_retry",()->{
            NativeCalendarDateSessionHostTest.Env e=new NativeCalendarDateSessionHostTest.Env();
            e.clock.now=e.calendarFrame.capturedElapsedMs+1658;e.failOfferJournal=true;refuse(()->e.offer());
            NativeAppSession.CalendarOffer failed=(NativeAppSession.CalendarOffer)NativeCalendarDateFreshHostTest.field(e.session,"calendarDateOffer");
            check(failed!=null&&failed.closed(),"failed create-only persistence closes the original slot");
            check(((Number)failed.evidence().get("source_admitted_elapsed_ms")).longValue()==e.clock.now,"admitted is historical even when journal failed");
            e.failOfferJournal=false;refuse(()->e.offer());refuse(()->failed.grammar());
        });
        one("new_real_PhoneObservation_copy_cannot_inherit_the_old_offer",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            PhoneObservation next=e.phone(NativeCalendarDateSessionHostTest.calendarNodes(),SystemClock.now,"replacement-calendar",e.image);
            NativeAppEvidence.Frame frame=e.copy(next);
            check(frame!=e.session.domain().frame&&!frame.observationId.equals(e.source.observationId),"new actual copy creates a different frame");
            e.service.current=next;e.session.observed(frame);
            refuse(()->e.offer.grammar());noRequest(e);
        }});
        one("callback_from_another_thread_publishes_original_admission_then_requires_new_pixels",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            e.startControllerModel();e.prepareNativeReturn();
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();
            Thread callback=new Thread(()->{try{e.finishNativeReturn();}catch(Throwable x){failure.set(x);}},"explicit-native-callback-thread");
            callback.start();callback.join(5000);
            check(!callback.isAlive()&&failure.get()==null,"callback thread completed through actual Adapter");
            e.finishController(true);
            check(e.modelThread!=callback&&e.modelThread!=Thread.currentThread(),"callback and original waiter are separate threads");
            check(((Number)e.offer.evidence().get("source_admitted_elapsed_ms")).longValue()==e.source.capturedElapsedMillis+1658,"original admitted clock visible after actual callback publication");
            check(e.service.captureCalls==0,"callback still creates no input authority");
            NativeAppSession.CalendarPermit permit=e.await(true);NativeCalendarDateFreshHostTest.noEffect(permit);permit.close();
        }});
        one("accepted_offer_still_rejects_original_task_deadline_before_model",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            SystemClock.now=e.offer.taskDeadlineElapsed;
            refuse(()->e.controller.hostModel(e.offer,"fixed owner",e.offer.taskDeadlineElapsed));noRequest(e);
        }});
        one("clock_between_offer_and_later_complete_admission_is_refused",()->{
            NativeCalendarDateSessionHostTest.Env e=new NativeCalendarDateSessionHostTest.Env();
            final long captured=e.calendarFrame.capturedElapsedMs;final long[] now={captured+1658};final int[] calls={0};
            NativeCalendarDateProtocol.Clock clock=()->calls[0]++==0?captured+1500:now[0];
            NativeAppSession.CalendarOffer offer=e.session.offerCalendarDate(e.envelope,e.model,clock,START+30000);
            check(offer.offeredElapsed==captured+1500&&((Number)offer.evidence().get("source_admitted_elapsed_ms")).longValue()==captured+1658,"complete verification has its own later admission clock");
            now[0]=captured+1600;boolean exact=false;
            try{offer.grammar();}catch(IllegalArgumentException|IllegalStateException expected){
                exact=expected.getMessage().contains("calendar source admission clock moved backwards");}
            check(exact&&e.model.calls==0,"new admission lower bound rejects even when original offered lower bound passes");
        });
        one("same_owner_new_runtime_generation_does_not_inherit_offer",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            LocalModelEngine.RuntimeGeneration old=e.engine.fixtureReplaceRuntime(e.offer.runtime);
            try{refuse(()->e.offer.modelCallback(new NativeCalendarDateFreshHostTest.Signal()));noRequest(e);}
            finally{e.engine.fixtureRestoreRuntime(old);}
        }});
        one("detached_actual_background_lease_refuses_delayed_grammar",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            BackgroundSession original=e.service.taskBackground;e.service.taskBackground=null;
            try{refuse(()->e.offer.grammar());noRequest(e);}finally{e.service.taskBackground=original;}
        }});
        one("changed_original_png_refuses_delayed_grammar_without_a_model",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            byte[] original=Files.readAllBytes(e.image);Files.write(e.image,new byte[]{1,2,3},StandardOpenOption.TRUNCATE_EXISTING);
            try{refuse(()->e.offer.grammar());noRequest(e);}finally{Files.write(e.image,original,StandardOpenOption.TRUNCATE_EXISTING);}
        }});
        one("wrong_transcribed_day_cannot_reach_fresh_capture_or_input",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            JSONObject transcription=new JSONObject(new String(e.raw,StandardCharsets.UTF_8));
            String days=transcription.getString("visible_days"),day=Integer.toString(e.goal.departureDate.getDayOfMonth());
            check(NativeCalendarDateIntent.GRID_ACTION.equals(transcription.getString("action"))&&!transcription.has("date")
                    &&java.util.Arrays.asList(days.split("[,;]")).contains(day),"synthetic current transcription has exactly one private target day");
            transcription.put("visible_days",days.replace(day,Integer.toString(e.goal.departureDate.plusDays(1).getDayOfMonth())));
            e.raw=transcription.toString().getBytes(StandardCharsets.UTF_8);
            e.startControllerModel();e.prepareNativeReturn();e.finishNativeReturn();e.finishController(false);
            check(e.offer.closed()&&e.service.captureCalls==0&&!e.journals.contains("native-calendar-model-registration.json"),"wrong date rejected before a fresh permit");
        }});
        one("new_window_after_model_is_rejected_by_actual_fresh_producer",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            e.register();
            e.service.graphProvider=()->{
                long now=SystemClock.now;
                PhoneObservation p=e.phone(NativeCalendarDateSessionHostTest.calendarNodes(),now,"calendar",e.image);
                HeptaAccessibilityService.Graph g=new HeptaAccessibilityService.Graph(e.service,p,now,now);
                WindowOwnership old=p.profileWindow;
                WindowOwnership changed=new WindowOwnership(e.profile,e.background.generation,e.background.displayId(),97,old.taskId,
                    old.parentTaskId,old.taskTokenId,java.util.UUID.randomUUID().toString(),e.profile.profile.userId,e.profile.profile.serial,e.profile.fullUid,now,now+1000);
                NativeCalendarDateFreshHostTest.port(g,"windowId",97);NativeCalendarDateFreshHostTest.port(g,"profileWindow",changed);return g;
            };
            e.await(false);check(e.offer.closed()&&!e.journals.contains("native-calendar-permit-attempt.json"),"new window receives no permit");
        }});
        one("new_capture_two_second_gate_is_not_relaxed_by_source_admission",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            e.register();e.ageOnPermitJournal=true;e.await(false);
            check(e.offer.closed()&&SystemClock.now<START+13000,"fresh capture expiry rejects inside the unchanged action deadline");
        }});
        one("original_eight_second_action_deadline_cannot_be_renewed_after_model",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            e.register();e.deadlineOnPermitJournal=true;e.await(false);
            check(e.offer.closed()&&SystemClock.now==START+13000,"original callback action deadline unchanged");
        }});
        one("single_offer_and_single_callback_cannot_be_reused_after_admission",()->{try(RuntimeCalendarFixture.Env e=delayed()){
            e.offer.modelCallback(new NativeCalendarDateFreshHostTest.Signal());
            refuse(()->e.offer.modelCallback(new NativeCalendarDateFreshHostTest.Signal()));
            refuse(()->e.session.offerCalendarDate(e.offer.source,e.router,e.clock,e.offer.taskDeadlineElapsed));
            check(e.executor.size()==0,"no automatic retry or second request");e.offer.close();refuse(()->e.offer.grammar());
        }});
        }
        boolean ok=true;for(Map<String,Object> c:cases)ok&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("schema","hepta.calendar-source-admission-host.v1");
        result.put("all_pass",ok);result.put("cases",cases.size());result.put("assertions",checks);result.put("case_results",cases);
        result.put("actual_LTC_waiter_router_adapter_and_fresh_producer",true);
        result.put("synthetic_pixel_graph_installation_native_return_and_lifecycle_authority",true);
        result.put("actual_phone080_clock_pair_only",Arrays.asList(1658,4172));
        result.put("phone_operations",0);result.put("model_executions",0);result.put("android_inputs",0);result.put("business_verified",false);
        Files.write(out.resolve("CASES.json"),(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        LocalModelEngine.fixtureShutdownCancellation();System.out.println(new JSONObject(result).toString());
        if(!ok)throw new AssertionError("calendar source admission boundary failed");
    }
}
