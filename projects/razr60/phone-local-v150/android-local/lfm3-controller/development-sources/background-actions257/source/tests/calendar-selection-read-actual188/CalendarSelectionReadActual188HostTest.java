package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** Real 188 clocks/receipts plus explicitly authored private-object boundary
 * fixtures. Reflection is HOST-only: it never runs an Android producer, bypasses
 * live authorization, invokes a socket, injects input or verifies a new FORM. */
public final class CalendarSelectionReadActual188HostTest {
    static int cases,assertions;
    static final List<String> names=new ArrayList<String>();
    static final String TASK="40553362673942df99953df4762f61c9";
    static final long RETURNED=2276499282L,CALLBACK=2276499297L,OLD_END=2276502841L,READ_START=2276499610L;
    static final long NEW_END=CALLBACK+20000L;
    static final String INPUT_SHA="267a6baa9951a50e2b4d0dcb6d063be574923c603fbe75f6aee9eb7977692ef5";
    static final Class<?> P=NativeAppSession.CalendarPermit.class;
    static final Class<?> I=HeptaAccessibilityService.CalendarInputAttempt.class;
    static final Class<?> RESULT=HeptaAccessibilityService.CalendarActionResult.class;
    static final Class<?> RECEIPT=BackgroundSession.CalendarDateInputReceipt.class;
    static final Object UNSAFE;
    static final Method ALLOC;
    static Class<?> READ;
    static Constructor<?> READ_CTOR;
    static Method READ_REQUIRE;
    static {
        try {Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);
            UNSAFE=f.get(null);ALLOC=u.getMethod("allocateInstance",Class.class);
        } catch(Exception e){throw new ExceptionInInitializerError(e);}
    }
    interface Work {void run()throws Exception;}
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{work.run();cases++;names.add(name);}
    static void reject(Work work,String fragment)throws Exception{
        try{work.run();}catch(Throwable t){while(t instanceof InvocationTargetException)t=((InvocationTargetException)t).getTargetException();
            check(t instanceof IllegalStateException||t instanceof IllegalArgumentException,"typed refusal, got "+t);
            check(t.getMessage()!=null&&t.getMessage().contains(fragment),"expected "+fragment+" got "+t);return;}
        throw new AssertionError("expected refusal: "+fragment);
    }
    static Object alloc(Class<?> c)throws Exception{return ALLOC.invoke(UNSAFE,c);}
    static Class<?> type(String n)throws Exception{return Class.forName(n);}
    static Field field(Class<?> c,String name)throws Exception{
        for(Class<?> x=c;x!=null;x=x.getSuperclass())try{Field f=x.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}
        throw new NoSuchFieldException(c+"."+name);
    }
    static void set(Object o,String name,Object value)throws Exception{field(o.getClass(),name).set(o,value);}
    static Object get(Object o,String name)throws Exception{return field(o.getClass(),name).get(o);}
    static String sha(byte[] bytes)throws Exception{
        StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))s.append(String.format("%02x",b&255));return s.toString();
    }
    static JSONObject pinned(Path root,String name,String expected)throws Exception{
        byte[] bytes=Files.readAllBytes(root.resolve(name));check(sha(bytes).equals(expected),"unchanged actual188 "+name);
        return new JSONObject(new String(bytes,StandardCharsets.UTF_8));
    }
    static Object convert(Object raw){
        if(raw==JSONObject.NULL)return null;
        if(raw instanceof JSONObject){Map<String,Object> m=new LinkedHashMap<String,Object>();for(String k:((JSONObject)raw).keySet())m.put(k,convert(((JSONObject)raw).get(k)));return m;}
        if(raw instanceof JSONArray){List<Object> a=new ArrayList<Object>();for(int i=0;i<((JSONArray)raw).length();i++)a.add(convert(((JSONArray)raw).get(i)));return a;}
        return raw;
    }
    @SuppressWarnings("unchecked")static Map<String,Object> map(JSONObject o){return (Map<String,Object>)convert(o);}
    static final class Actual {
        final JSONObject terminal,action,input,registration,proposal,failed,bg,execution,request,response,facts;
        Actual(Path root)throws Exception{
            terminal=pinned(root,"result.json","cd242e4daf23b49b36b0b7d7f62c0c7bcf930a31c44d445027bcef33507f20fb");
            action=pinned(root,"step-03-action.json","b5723665b2e9b1dfdb00610a57c5ba596c58d22f8b3760c2bf3a5df333ec5990");
            input=pinned(root,"native-calendar-input-attempt.json",INPUT_SHA);
            registration=pinned(root,"native-calendar-ocr-registration.json","411a78ff9d514b89fa175fb6ecb5d336b339f72ef99bb108d29fe3653cdc2913");
            proposal=pinned(root,"native-calendar-original-ocr-proposal.json","96ffc1721847aa34a8ed795a9cf868772f0378e81bad0a9fad7a3aa087fc013f");
            failed=pinned(root,"failed-native-census.json","3b2a7c6725f7860d5340dc683fbefd8d0ed9cab46b79566ea6878d87dcdfec4f");
            bg=pinned(root,"background-binding.json","8842c6a7424acf5bd361e871ce35f799f27421640c0b32e68ef5bada7e85d7c0");
            execution=action.getJSONObject("action_execution");request=new JSONObject(action.getString("platform_request_json"));
            response=new JSONObject(action.getString("platform_receipt_json"));facts=input.getJSONObject("fresh_observation");
        }
    }
    /** Only the fields read by the production immutable binding/clock guard are
     * authored. These partial objects are NOT live Session/Service producers. */
    static final class Gate {
        final Actual actual;
        final Object permit,input,service,sourceRead,model,offer,source,frame,fresh,consumption,session,bg,auth,gate,selection,installed,publication,protocol;
        Object receipt,result;
        Gate(Actual a)throws Exception{
            actual=a;permit=alloc(P);input=alloc(I);service=alloc(HeptaAccessibilityService.class);
            sourceRead=alloc(NativeAppSession.CalendarFreshRead.class);
            model=alloc(NativeAppSession.CalendarCandidateRequest.class);offer=alloc(NativeAppSession.CalendarOffer.class);
            source=alloc(NativeCalendarDateEnvelope.class);frame=alloc(NativeAppEvidence.Frame.class);
            fresh=alloc(NativeCalendarDateEnvelope.class);consumption=alloc(NativeCalendarDateProtocol.Consumption.class);
            session=alloc(NativeAppSession.class);bg=alloc(BackgroundSession.class);auth=alloc(TaskAuthorization.class);
            gate=alloc(TaskAuthorization.Gate.class);selection=alloc(BackgroundSession.Selection.class);
            installed=alloc(NativeAppEvidence.Installed.class);publication=alloc(HeptaAccessibilityService.CalendarFreshObservation.class);
            protocol=alloc(NativeCalendarDateProtocol.class);
            String owner=a.facts.getString("owner_sha256"),gen=a.execution.getString("background_generation"),pkg=a.facts.getString("package");
            int display=a.execution.getInt("display_id"),window=a.execution.getInt("window_id");
            set(frame,"taskId",TASK);set(frame,"ownerSha",owner);set(frame,"generation",gen);set(frame,"packageName",pkg);
            set(frame,"displayId",display);set(frame,"windowId",window);set(frame,"capturedElapsedMs",a.facts.getLong("captured_elapsed_ms"));
            set(source,"facts",frame);set(fresh,"facts",frame);set(consumption,"fresh",fresh);set(consumption,"protocol",protocol);
            set(session,"taskId",TASK);set(session,"generation",gen);set(session,"displayId",display);
            set(auth,"instructionSha256",owner);set(auth,"sha256",a.execution.getString("authorization_sha256"));
            set(gate,"authorization",auth);set(gate,"taskId",TASK);set(session,"authorization",gate);
            set(installed,"packageName",pkg);set(session,"installed",installed);
            set(session,"selection",selection);set(bg,"selection",selection);set(bg,"taskId",TASK);set(bg,"generation",gen);
            set(bg,"ownerSha256",owner);set(bg,"displayId",display);set(bg,"expiresElapsed",a.bg.getLong("expires_elapsed_ms"));
            set(sourceRead,"session",session);set(sourceRead,"background",bg);set(sourceRead,"model",model);set(sourceRead,"permit",permit);
            set(sourceRead,"taskDeadlineElapsed",a.registration.getLong("original_task_deadline_elapsed_ms"));
            set(sourceRead,"startedElapsed",a.registration.getLong("ocr_returned_elapsed_ms"));set(sourceRead,"deadlineElapsed",OLD_END);
            set(model,"offer",offer);set(model,"freshRead",sourceRead);set(offer,"source",source);set(offer,"protocol",protocol);
            set(offer,"clock",(NativeCalendarDateProtocol.Clock)()->READ_START);
            set(permit,"read",sourceRead);set(permit,"publication",publication);set(permit,"consumption",consumption);
            set(permit,"actionProducer",service);set(permit,"actionProducerConsumed",true);set(permit,"inputAttempt",input);
            set(permit,"inputConsumed",true);set(permit,"selectionReadConsumed",true);
            // A conservative authored lower bound from the real pre-effect
            // journal; the original in-memory seal is not claimed exported.
            set(permit,"sealedElapsed",a.input.getLong("claim_requested_elapsed_ms"));set(permit,"deadlineElapsed",OLD_END);
            set(permit,"permitRecordSha",a.input.getString("permit_sha256"));set(permit,"inputRecordSha",INPUT_SHA);
            set(input,"operationId",a.execution.getString("operation_id"));set(input,"queuedElapsed",a.execution.getLong("queued_elapsed_ms"));
            Class<?> verified=type("org.trillionnium.hepta.local.NativeAppSession$CalendarPermit$VerifiedInput");
            Constructor<?> vc=verified.getDeclaredConstructor(P,I,HeptaAccessibilityService.class,String.class,String.class,long.class);vc.setAccessible(true);
            Object vi=vc.newInstance(permit,input,service,a.input.getString("permit_sha256"),INPUT_SHA,a.input.getLong("claim_requested_elapsed_ms"));
            set(permit,"inputOriginalVerification",vi);
            set(publication,"service",service);set(service,"nativeSearchEventLock",new Object());
            receipt=receipt(bg,input,a.action.getLong("confirmed_elapsed_ms"));
            result=result(map(a.execution),receipt,CALLBACK,true,true,false);
        }
        Object receipt(Object background,Object attempt,long confirmed)throws Exception{
            Constructor<?> c=RECEIPT.getDeclaredConstructor(BackgroundSession.class,HeptaAccessibilityService.CalendarInputAttempt.class,
                    JSONObject.class,JSONObject.class,long.class,long.class,long.class);c.setAccessible(true);
            return c.newInstance(background,attempt,actual.request,actual.response,confirmed,OLD_END,actual.request.getLong("deadline_elapsed_ms"));
        }
        Object result(Map<String,Object> execution,Object receipt,long callback,boolean accepted,boolean dispatched,boolean stale)throws Exception{
            Constructor<?> c=RESULT.getDeclaredConstructor(P,I,RECEIPT,HeptaAccessibilityService.ActionOutcome.class,long.class,Map.class);c.setAccessible(true);
            return c.newInstance(permit,input,receipt,new HeptaAccessibilityService.ActionOutcome(accepted,dispatched,stale,"HOST fixture from exact188 fields"),callback,execution);
        }
        Object cap(long now)throws Exception{Object r=READ_CTOR.newInstance(permit,result,now);set(permit,"selectionRead",r);return r;}
        void require(Object read,long now)throws Exception{READ_REQUIRE.invoke(read,permit,result,now);}
        void changedExecution(String key,Object value)throws Exception{
            Map<String,Object> e=map(actual.execution);e.put(key,value);result=result(e,receipt,CALLBACK,true,true,false);
        }
    }
    static Actual original(Path task)throws Exception{return new Actual(task);}
    static void configureRead()throws Exception{
        READ=type("org.trillionnium.hepta.local.NativeAppSession$CalendarSelectionRead");
        READ_CTOR=READ.getDeclaredConstructor(P,RESULT,long.class);READ_CTOR.setAccessible(true);
        READ_REQUIRE=READ.getDeclaredMethod("requireFor",P,RESULT,long.class);READ_REQUIRE.setAccessible(true);
    }
    static long deadline(Object cap)throws Exception{return ((Number)get(cap,"deadlineElapsed")).longValue();}
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("baseline|candidate OUT ACTUAL188_TASK EXACT_JAR");
        boolean candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"mode");
        Path jar=Paths.get(args[3]).toRealPath();
        check(Paths.get(NativeAppSession.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"actual selected production JAR");
        Actual a=original(Paths.get(args[2]));
        test("actual188_failure_is_not_business_or_date_success",()->{
            check(TASK.equals(a.terminal.getString("task_id"))&&"failed".equals(a.terminal.getString("status")),"immutable failed task");
            check(!a.terminal.getBoolean("completion_verified")&&!a.terminal.getBoolean("goal_independently_verified")&&a.terminal.getBoolean("cleanup_known"),"failure/cleanup distinct");
            check(!a.action.getBoolean("date_selection_verified")&&!a.action.getBoolean("business_verified"),"pair is not FORM evidence");
        });
        test("actual_original_pair_returned_before_8s_deadline",()->{
            check(a.action.getBoolean("accepted")&&a.action.getBoolean("dispatched")&&a.action.getBoolean("platform_pair_confirmed"),"real confirmed pair");
            check(a.execution.getLong("worker_drained_elapsed_ms")==RETURNED&&a.execution.getBoolean("effect_returned")&&a.execution.getBoolean("worker_drained"),"actual returned/drained");
            check(a.execution.getBoolean("callback_authority_current")&&a.action.getLong("callback_elapsed_ms")==CALLBACK&&CALLBACK<OLD_END,"actual on-time callback");
            check(a.registration.getLong("ocr_returned_elapsed_ms")+8000==OLD_END&&!a.input.getBoolean("replay_allowed"),"original unchanged eight-second input bound");
        });
        test("actual_post_read_received_only_remaining_3231ms",()->{
            check(a.failed.getLong("started_elapsed_ms")==READ_START&&a.failed.getLong("deadline_elapsed_ms")==OLD_END,"actual read clocks");
            check(ObservationStabilityGate.requestDeadline(READ_START,OLD_END)==OLD_END&&OLD_END-READ_START==3231,"production old caller cap reproduces cutoff");
            JSONArray records=a.terminal.getJSONObject("observation_diagnostics").getJSONArray("records");JSONObject last=records.getJSONObject(records.length()-1);
            check("screenshot_graph".equals(last.getString("phase"))&&last.isNull("published_observation_id"),"no final FORM published");
            check(last.getJSONObject("phases").getJSONObject("sample_graph").getLong("total_ms")==2031
                    &&last.getJSONObject("phases").getJSONObject("screenshot_graph").getLong("total_ms")==972,"actual expensive whole graphs");
        });
        test("original_input_and_pixel_limits_remain_8s_and_2s",()->{
            check(NativeCalendarDateProtocol.ACTION_MS==8000&&NativeCalendarDateEnvelope.FRESH_CAPTURE_MS==2000,"input/freshness unchanged");
            check(ObservationStabilityGate.TOTAL_LIMIT_MS==20000,"existing read cap unchanged");
        });
        if(!candidate){
            test("baseline_has_no_post_return_read_capability",()->{
                try{type("org.trillionnium.hepta.local.NativeAppSession$CalendarSelectionRead");throw new AssertionError("baseline unexpectedly changed");}
                catch(ClassNotFoundException expected){check(true,"original188 has no separated read");}
            });
        }else{
            configureRead();
            test("read_type_is_final_private_construction_no_input_factory",()->{
                check(Modifier.isFinal(READ.getModifiers()),"final capability");
                for(Constructor<?> c:READ.getDeclaredConstructors())if(!c.isSynthetic())check(Modifier.isPrivate(c.getModifiers()),"only private source constructor");
                for(Method m:READ.getDeclaredMethods())check(!Arrays.asList("fromJson","fromEvidence","send","dispatch","click","perform").contains(m.getName()),"no reconstruction/input method");
            });
            test("actual_clocks_allow_read_after_old_input_deadline",()->{
                Gate g=new Gate(a);Object read=g.cap(READ_START);check(deadline(read)==NEW_END,"original callback plus existing20s");
                g.require(read,OLD_END);g.require(read,OLD_END+1);g.require(read,NEW_END-1);
                check(((Number)get(g.permit,"deadlineElapsed")).longValue()==OLD_END,"input deadline never renewed");
            });
            test("read_equal_deadline_and_after_are_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);
                reject(()->g.require(read,NEW_END),"read-only deadline");reject(()->g.require(read,NEW_END+1),"read-only deadline");});
            test("delayed_claim_never_rebases_window",()->{
                Gate g=new Gate(a);Object read=g.cap(NEW_END-1);check(deadline(read)==NEW_END,"one millisecond remains, no renewal");
                g.require(read,NEW_END-1);reject(()->g.require(read,NEW_END),"read-only deadline");
            });
            test("claim_equal_original_read_deadline_refused",()->{Gate g=new Gate(a);reject(()->g.cap(NEW_END),"no read-only budget");});
            test("claim_before_callback_refused",()->{Gate g=new Gate(a);reject(()->g.cap(CALLBACK-1),"no read-only budget");});
            test("read_clock_before_claim_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);reject(()->g.require(read,READ_START-1),"read-only deadline");});
            test("original_task_deadline_clips_read",()->{Gate g=new Gate(a);long end=OLD_END+1000;set(g.sourceRead,"taskDeadlineElapsed",end);
                Object read=g.cap(READ_START);check(deadline(read)==end,"original task wins");g.require(read,end-1);reject(()->g.require(read,end),"read-only deadline");});
            test("original_lease_deadline_clips_read",()->{Gate g=new Gate(a);long end=OLD_END+700;set(g.bg,"expiresElapsed",end);
                Object read=g.cap(READ_START);check(deadline(read)==end,"original lease wins");g.require(read,end-1);reject(()->g.require(read,end),"read-only deadline");});
            test("expired_original_task_cannot_mint_read",()->{Gate g=new Gate(a);set(g.sourceRead,"taskDeadlineElapsed",READ_START);reject(()->g.cap(READ_START),"no read-only budget");});
            test("expired_original_lease_cannot_mint_read",()->{Gate g=new Gate(a);set(g.bg,"expiresElapsed",READ_START);reject(()->g.cap(READ_START),"no read-only budget");});
            test("different_permit_object_is_not_same_capability",()->{Gate g=new Gate(a),other=new Gate(a);Object read=g.cap(READ_START);
                reject(()->READ_REQUIRE.invoke(read,other.permit,g.result,READ_START),"crossed its original");});
            test("different_result_even_equal_receipt_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);
                Object other=g.result(map(a.execution),g.receipt,CALLBACK,true,true,false);reject(()->READ_REQUIRE.invoke(read,g.permit,other,READ_START),"crossed its original");});
            String[][] stringChanges={{"taskId","differenttask"},{"generation","other-generation"},{"ownerSha256","other-owner"}};
            for(String[] change:stringChanges)test("changed_background_"+change[0]+"_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.bg,change[0],change[1]);reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_task_generation_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.session,"generation","other");reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_task_id_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.session,"taskId","other");reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_application_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.installed,"packageName","other.app");reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_display_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.bg,"displayId",0);reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_selection_object_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.bg,"selection",alloc(BackgroundSession.Selection.class));reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_background_object_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.sourceRead,"background",new Gate(a).bg);reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_task_deadline_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.sourceRead,"taskDeadlineElapsed",Long.MAX_VALUE);reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_lease_deadline_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.bg,"expiresElapsed",Long.MAX_VALUE);reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_input_deadline_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.permit,"deadlineElapsed",OLD_END+8000);reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_input_record_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.permit,"inputRecordSha",a.input.getString("permit_sha256"));reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_permit_record_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.permit,"permitRecordSha",INPUT_SHA);reject(()->g.require(read,READ_START),"crossed its original");});
            test("changed_operation_refused",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(g.input,"operationId","other");reject(()->g.require(read,READ_START),"crossed its original");});
            test("receipt_from_other_background_refused",()->{Gate g=new Gate(a);Object receipt=g.receipt(new Gate(a).bg,g.input,a.action.getLong("confirmed_elapsed_ms"));
                g.result=g.result(map(a.execution),receipt,CALLBACK,true,true,false);reject(()->g.cap(READ_START),"same confirmed");});
            test("receipt_from_other_attempt_refused",()->{Gate g=new Gate(a);Object receipt=g.receipt(g.bg,new Gate(a).input,a.action.getLong("confirmed_elapsed_ms"));
                g.result=g.result(map(a.execution),receipt,CALLBACK,true,true,false);reject(()->g.cap(READ_START),"same confirmed");});
            test("missing_platform_receipt_refused",()->{Gate g=new Gate(a);g.result=g.result(map(a.execution),null,CALLBACK,true,true,false);reject(()->g.cap(READ_START),"same confirmed");});
            for(String flag:Arrays.asList("effect_entered","effect_returned","api_accepted","worker_drained","callback_published","callback_authority_current"))
                test("original_execution_"+flag+"_required",()->{Gate g=new Gate(a);g.changedExecution(flag,false);reject(()->g.cap(READ_START),"same confirmed");});
            test("retired_original_execution_refused",()->{Gate g=new Gate(a);g.changedExecution("retired",true);reject(()->g.cap(READ_START),"same confirmed");});
            test("late_original_callback_refused_at_input_deadline",()->{Gate g=new Gate(a);g.result=g.result(map(a.execution),g.receipt,OLD_END,true,true,false);reject(()->g.cap(OLD_END),"same confirmed");});
            test("callback_before_drained_refused",()->{Gate g=new Gate(a);g.result=g.result(map(a.execution),g.receipt,RETURNED-1,true,true,false);reject(()->g.cap(READ_START),"execution identity or timestamps");});
            test("drained_before_confirmation_refused",()->{Gate g=new Gate(a);g.changedExecution("worker_drained_elapsed_ms",a.action.getLong("confirmed_elapsed_ms")-1);reject(()->g.cap(READ_START),"execution identity or timestamps");});
            for(String key:Arrays.asList("task_id","background_generation","authorization_sha256"))test("original_execution_"+key+"_bound",()->{
                Gate g=new Gate(a);g.changedExecution(key,"different");reject(()->g.cap(READ_START),"execution identity or timestamps");});
            for(String key:Arrays.asList("display_id","window_id","queued_elapsed_ms","deadline_elapsed_ms"))test("original_execution_"+key+"_bound",()->{
                Gate g=new Gate(a);g.changedExecution(key,-1L);reject(()->g.cap(READ_START),"execution identity or timestamps");});
            test("non_integer_execution_time_refused",()->{Gate g=new Gate(a);g.changedExecution("worker_drained_elapsed_ms",String.valueOf(RETURNED));reject(()->g.cap(READ_START),"execution integer required");});
            test("stale_outcome_refused",()->{Gate g=new Gate(a);g.result=g.result(map(a.execution),g.receipt,CALLBACK,true,true,true);reject(()->g.cap(READ_START),"same confirmed");});
            test("undispatched_outcome_refused",()->{Gate g=new Gate(a);g.result=g.result(map(a.execution),g.receipt,CALLBACK,true,false,false);reject(()->g.cap(READ_START),"same confirmed");});
            test("rejected_outcome_refused",()->{Gate g=new Gate(a);g.result=g.result(map(a.execution),g.receipt,CALLBACK,false,true,false);reject(()->g.cap(READ_START),"same confirmed");});
            test("missing_verified_original_input_refused",()->{Gate g=new Gate(a);set(g.permit,"inputOriginalVerification",null);reject(()->g.cap(READ_START),"original consumed and verified");});
            test("unconsumed_input_cannot_mint_read",()->{Gate g=new Gate(a);set(g.permit,"inputConsumed",false);reject(()->g.cap(READ_START),"original consumed and verified");});
            test("second_claim_retires_first_read_capability",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);
                reject(()->((NativeAppSession.CalendarPermit)g.permit).claimSelectionRead((HeptaAccessibilityService.CalendarActionResult)g.result),"already consumed");
                check(Boolean.TRUE.equals(get(g.sourceRead,"closed")),"original chain retired");reject(()->g.require(read,READ_START),"capability retired");});
            test("closed_failed_read_cannot_be_reclaimed",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);((AutoCloseable)read).close();
                reject(()->g.require(read,READ_START),"capability retired");reject(()->((NativeAppSession.CalendarPermit)g.permit).claimSelectionRead((HeptaAccessibilityService.CalendarActionResult)g.result),"already consumed");});
            test("second_observation_submission_retires_read",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);set(read,"producerConsumed",true);
                Method m=READ.getDeclaredMethod("claimObservationProducer",HeptaAccessibilityService.class,LocalTaskController.class);m.setAccessible(true);
                reject(()->m.invoke(read,g.service,null),"observation already consumed");reject(()->g.require(read,READ_START),"capability retired");});
            test("read_cap_does_not_extend_actual_verified_input_guard",()->{Gate g=new Gate(a);Object read=g.cap(READ_START);g.require(read,OLD_END+1);
                Object inputSeal=get(g.permit,"inputOriginalVerification");Method require=inputSeal.getClass().getDeclaredMethod("requireFor",P,I,HeptaAccessibilityService.class,String.class,String.class,long.class);require.setAccessible(true);
                reject(()->require.invoke(inputSeal,g.permit,g.input,g.service,a.input.getString("permit_sha256"),INPUT_SHA,OLD_END),"same fully verified private calendar input");
                reject(()->require.invoke(inputSeal,g.permit,g.input,g.service,a.input.getString("permit_sha256"),INPUT_SHA,OLD_END+1),"same fully verified private calendar input");});
            test("near_max_read_deadline_saturates_without_wrap",()->{
                check(ObservationStabilityGate.requestDeadline(Long.MAX_VALUE-10,Long.MAX_VALUE)==Long.MAX_VALUE,"same production saturated clock");
                check(ObservationStabilityGate.requestDeadline(Long.MAX_VALUE-30000,Long.MAX_VALUE)==Long.MAX_VALUE-10000,"ordinary near-MAX addition");
            });
        }
        JSONObject out=new JSONObject();out.put("schema","hepta.calendar-selection-read189-host-replay.v1").put("passed",true)
                .put("mode",args[0]).put("cases",cases).put("assertions",assertions).put("case_names",new JSONArray(names))
                .put("actual_task",TASK).put("actual_original_action_deadline_elapsed_ms",OLD_END)
                .put("actual_callback_elapsed_ms",CALLBACK).put("candidate_read_deadline_elapsed_ms",NEW_END)
                .put("actual_failed_observation_budget_ms",3231).put("production_jar",jar.toString())
                .put("private_fixture_scope","HOST-authored partial objects, actual188 timing/receipt fields; no live producer or authorization constructed")
                .put("phone_operations",0).put("android_observation_executed",false).put("new_form_verified",false)
                .put("actual_business_success",false).put("unchanged_input_ms",8000).put("unchanged_fresh_pixel_ms",2000);
        Files.write(Paths.get(args[1]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
