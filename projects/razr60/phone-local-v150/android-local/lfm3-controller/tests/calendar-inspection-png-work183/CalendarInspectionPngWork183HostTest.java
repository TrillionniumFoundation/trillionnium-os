package org.trillionnium.hepta.local;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import org.json.JSONObject;

/** Real production PNG callbacks and Session context; no Android Service is emulated.
 * Positive contexts use the existing NaturalCtripFareHostTest.Env, original XML,
 * and production beforeModelAction/modelActionOutcome. Reflected mutations are
 * explicitly negative counterfactuals of non-final pending state only.
 * The pinned 181 image is an archived input, not a new 183 phone observation.
 */
public final class CalendarInspectionPngWork183HostTest {
    private static final String PNG_SHA="6c34a251f61370934c8eea875b78a8d74586f581119577abaa85241e17ac1950";
    private static final String FAST_ERROR="native App evidence: calendar inspection PNG work owner, pending Attempt or original deadline changed";
    private static int assertions,width,height,plainCalls;
    private static int[] pixels;
    private static byte[] plainPng;
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    private static final Map<String,Object> measurements=new LinkedHashMap<String,Object>();
    interface Work {void run()throws Exception;}
    private static void check(boolean value,String detail){assertions++;if(!value)throw new AssertionError(detail);}
    private static void test(String name,Work body){
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int before=assertions;
        try{body.run();row.put("passed",true);}catch(Throwable failure){row.put("passed",false);row.put("error",failure.toString());failure.printStackTrace();}
        row.put("assertions",assertions-before);cases.add(row);
    }
    private static void refuses(String exact,Work body)throws Exception{
        try{body.run();throw new AssertionError("production did not refuse: "+exact);}
        catch(IllegalArgumentException|IllegalStateException refused){
            check(exact.equals(refused.getMessage()),"specific production refusal: "+refused);
        }
    }
    private static Object get(Object instance,String field)throws Exception{
        Field f=instance.getClass().getDeclaredField(field);f.setAccessible(true);return f.get(instance);
    }
    private static void change(Object instance,String field,Object value)throws Exception{
        Field f=instance.getClass().getDeclaredField(field);f.setAccessible(true);f.set(instance,value);
    }
    private static String sha(byte[] bytes)throws Exception{
        StringBuilder out=new StringBuilder(64);for(byte value:MessageDigest.getInstance("SHA-256").digest(bytes))
            out.append(String.format(Locale.ROOT,"%02x",value&255));return out.toString();
    }
    private static String id(String text)throws Exception{return sha(text.getBytes(StandardCharsets.UTF_8)).substring(0,32);}
    private static final class F {
        final CalendarInspectionReadContext182HostTest.H original;
        final NativeAppSession session;
        final NativeAppSession.CalendarInspectionReadContext context;
        final NativeAppSession.ActionGuard guard;
        final Object pending;
        final long now,deadline;
        F(String name,boolean withGuard)throws Exception{
            original=new CalendarInspectionReadContext182HostTest.H("png183:"+name);session=original.session;
            if(withGuard){
                ActionDecision action=original.action("inspect_departure_year");String run=id("png183:"+name);
                long started=original.now()+10;
                ((TaskAuthorization.Gate)original.authorization).check(action,run);
                session.beforeModelAction(1,action,run,started);
                guard=session.actionGuard(action,run,original.frame().observationId,started,started+8000);
                check(guard!=null,"the original date-control action obtains its production Guard");
                guard.claim(action,run,started+1);guard.requireClaimed();
                now=started+2;deadline=now+100000;
                session.modelActionOutcome(action,run,true,true,false,sha(("fixture-outcome:"+name).getBytes(StandardCharsets.UTF_8)),now);
                context=session.calendarInspectionReadContext(deadline,now);
                check(Integer.valueOf(2).equals(guard.evidence().get("state")),"the production outcome closes its actual Guard");
            }else{
                guard=null;context=original.pending();now=original.now();deadline=original.deadline();
            }
            check(context!=null,"actual durable inspection context exists");pending=get(session,"pending");
        }
        void claim()throws Exception{original.claim(context,deadline,now);}
        void fast(){fastAt(now,deadline);}
        void fastAt(long checked,long taskDeadline){
            context.requireClaimedPngWork(session,original.authorization,original.task,original.selection,
                    session.generation,session.displayId,taskDeadline,checked);
        }
        void full()throws Exception{original.require(context,deadline,now);context.requireClaimed();}
        void close(){context.close();}
    }
    private static void contexts(){
        test("valid_actual_pending_context_requires_claim_and_keeps_full_boundary",()->{
            F f=new F("claim",false);refuses(FAST_ERROR,()->f.fast());f.claim();f.full();f.fast();f.full();
            check(f.session.pendingObservation().required(),"PNG checks do not consume the pending transition");f.close();
        });
        test("valid_actual_closed_action_guard_is_preserved",()->{
            F f=new F("guard",true);f.claim();f.full();f.fast();f.full();
            check(Integer.valueOf(2).equals(f.guard.evidence().get("state")),"PNG work cannot reopen the action Guard");f.close();
        });
        test("closed_context_refuses_fast_work",()->{
            F f=new F("closed",false);f.claim();f.fast();f.close();refuses(FAST_ERROR,()->f.fast());
        });
        test("original_transition_deadline_is_strict",()->{
            F f=new F("transition",false);f.claim();long end=f.context.transitionDeadline();
            f.fastAt(end-1,f.deadline);refuses(FAST_ERROR,()->f.fastAt(end,f.deadline));f.close();
        });
        test("earlier_original_task_deadline_is_strict",()->{
            CalendarInspectionReadContext182HostTest.H h=new CalendarInspectionReadContext182HostTest.H("png183:short-task");
            h.issue("inspect_departure_year",true,true,false);long now=h.now(),end=now+3;
            NativeAppSession.CalendarInspectionReadContext c=h.session.calendarInspectionReadContext(end,now);
            h.claim(c,end,now);
            c.requireClaimedPngWork(h.session,h.authorization,h.task,h.selection,h.session.generation,h.session.displayId,end,end-1);
            refuses(FAST_ERROR,()->c.requireClaimedPngWork(h.session,h.authorization,h.task,h.selection,h.session.generation,h.session.displayId,end,end));c.close();
        });
        test("changed_task_deadline_or_regressed_clock_refuses",()->{
            F f=new F("clock",false);f.claim();refuses(FAST_ERROR,()->f.fastAt(f.now,f.deadline+1));
            refuses(FAST_ERROR,()->f.fastAt(f.now-1,f.deadline));f.close();
        });
        for(final String changed:Arrays.asList("session","authorization","task","selection","generation","display0","display1")){
            test("foreign_"+changed+"_cannot_borrow_fast_check",()->{
                F f=new F("owner:"+changed,false),other=new F("other:"+changed,false);f.claim();
                refuses(FAST_ERROR,()->f.context.requireClaimedPngWork(
                        changed.equals("session")?other.session:f.session,
                        changed.equals("authorization")?other.original.authorization:f.original.authorization,
                        changed.equals("task")?other.original.task:f.original.task,
                        changed.equals("selection")?other.original.selection:f.original.selection,
                        changed.equals("generation")?"00000000-0000-4000-8000-000000000000":f.session.generation,
                        changed.equals("display0")?0:changed.equals("display1")?1:f.session.displayId,f.deadline,f.now));
                f.close();other.close();
            });
        }
        test("actual_authorization_retirement_is_seen_immediately",()->{
            F f=new F("auth-retired",false);f.claim();f.fast();((TaskAuthorization.Gate)f.original.authorization).retire();
            refuses("task_authorization: 任务授权已退休",()->f.fast());f.close();
        });
        test("actual_session_retirement_is_seen_immediately",()->{
            F f=new F("session-retired",false);f.claim();f.fast();f.session.retire();refuses(FAST_ERROR,()->f.fast());f.close();
        });
        test("actual_new_observation_invalidates_original_domain",()->{
            F f=new F("domain",false);f.claim();f.fast();
            CalendarInspectionReadContext182HostTest.call(f.original.env,"observe",new Class<?>[]{String.class},"calendar14.xml");
            refuses(FAST_ERROR,()->f.fast());f.close();
        });
        for(final String flag:Arrays.asList("journaled","outcomeJournaled")){
            test("counterfactual_"+flag+"_loss_cannot_use_cached_acceptance",()->{
                F f=new F(flag,false);f.claim();f.fast();change(f.pending,flag,false);refuses(FAST_ERROR,()->f.fast());f.close();
            });
        }
        test("counterfactual_finished_clock_replacement_refuses",()->{
            F f=new F("finished",false);f.claim();f.fast();change(f.pending,"finished",f.now+1);refuses(FAST_ERROR,()->f.fast());f.close();
        });
        test("counterfactual_equal_receipt_replacement_refuses",()->{
            F f=new F("receipt",false);f.claim();f.fast();
            @SuppressWarnings("unchecked") Map<String,Object> receipt=(Map<String,Object>)get(f.pending,"receipt");
            change(f.pending,"receipt",NativeAppEvidence.immutableMap(receipt));refuses(FAST_ERROR,()->f.fast());f.close();
        });
        test("original_receipt_cannot_be_mutated_in_place",()->{
            F f=new F("immutable-receipt",false);f.claim();
            @SuppressWarnings("unchecked") Map<String,Object> receipt=(Map<String,Object>)get(f.pending,"receipt");
            try{receipt.put("accepted",Boolean.FALSE);throw new AssertionError("production receipt was mutable");}
            catch(UnsupportedOperationException expected){check(Boolean.TRUE.equals(receipt.get("accepted")),"immutable original receipt retained");}
            f.fast();f.close();
        });
        test("counterfactual_guard_replacement_refuses",()->{
            F f=new F("guard-replaced",true);f.claim();f.fast();change(f.pending,"guard",null);refuses(FAST_ERROR,()->f.fast());f.close();
        });
        test("counterfactual_closed_guard_reopened_refuses",()->{
            F f=new F("guard-reopened",true);f.claim();f.fast();
            AtomicInteger state=(AtomicInteger)get(f.guard,"state");state.set(1);refuses(FAST_ERROR,()->f.fast());state.set(2);f.close();
        });
        test("counterfactual_new_inflight_attempt_refuses",()->{
            F f=new F("inflight",false);f.claim();f.fast();change(f.session,"inFlight",f.pending);refuses(FAST_ERROR,()->f.fast());f.close();
        });
    }
    private static void actualEncoder(Path image)throws Exception{
        byte[] original=Files.readAllBytes(image);check(PNG_SHA.equals(sha(original)),"pinned original 181 phone PNG");
        BufferedImage decoded=ImageIO.read(new ByteArrayInputStream(original));check(decoded!=null,"actual PNG decodes");
        width=decoded.getWidth();height=decoded.getHeight();check(width==1224&&height==2992,"same complete actual frame geometry");
        pixels=decoded.getRGB(0,0,width,height,null,0,width);
        measurements.put("archived_png",new JSONObject().put("path",image.toAbsolutePath().toString()).put("bytes",original.length).put("sha256",PNG_SHA).toMap());
        measurements.put("source_phone_task","109fe6fda26f4eda99bdc7bf0997e437");
        measurements.put("additional_phone_captures",0);measurements.put("width",width);measurements.put("height",height);
        test("real_encoder_counts_callbacks_and_preserves_every_actual_pixel",()->{
            AtomicInteger calls=new AtomicInteger();plainPng=ObservationPngEncoder.encode(pixels,width,height,()->calls.incrementAndGet());plainCalls=calls.get();
            check(plainPng!=null&&plainPng.length>0&&plainPng.length<=8*1024*1024,"original 8MiB bounded encoder returned actual PNG");
            BufferedImage output=ImageIO.read(new ByteArrayInputStream(plainPng));
            check(output!=null&&output.getWidth()==width&&output.getHeight()==height,"dimensions remain exact");
            check(Arrays.equals(pixels,output.getRGB(0,0,width,height,null,0,width)),"full decoded ARGB equality, no mask or tolerance");
            check(plainCalls>1024,"actual high-frequency work checks executed");
            measurements.put("actual_encoder_callback_count",plainCalls);measurements.put("encoded_bytes",plainPng.length);
            measurements.put("encoded_sha256",sha(plainPng));
        });
        test("fast_context_runs_at_every_real_encoder_callback",()->{
            check(plainPng!=null&&plainCalls>0,"actual baseline encoding completed");F f=new F("encode",true);f.claim();f.full();
            AtomicInteger calls=new AtomicInteger();byte[] output=ObservationPngEncoder.encode(pixels,width,height,()->{calls.incrementAndGet();f.fast();});
            f.full();check(calls.get()==plainCalls,"new check did not reduce encoder checkpoint frequency");
            check(Arrays.equals(plainPng,output),"same original production codec and bytes");
            check(f.session.pendingObservation().required(),"encoder callbacks have no transition or input authority");f.close();
            measurements.put("actual_fast_context_callback_count",calls.get());
        });
        test("late_original_cancellation_exception_is_not_hidden_or_fallback",()->{
            check(plainCalls>4,"real callback count available");AtomicInteger calls=new AtomicInteger();String error="HOST_ORIGINAL_CANCEL_TOKEN_RETIRED";
            refuses(error,()->ObservationPngEncoder.encode(pixels,width,height,()->{
                if(calls.incrementAndGet()==plainCalls-2)throw new IllegalStateException(error);
            }));check(calls.get()==plainCalls-2,"failure propagated at the actual late callback without retry");
        });
        test("late_closed_context_cannot_return_an_encoded_product",()->{
            F f=new F("late-close",true);f.claim();f.full();AtomicInteger calls=new AtomicInteger();
            refuses(FAST_ERROR,()->ObservationPngEncoder.encode(pixels,width,height,()->{
                if(calls.incrementAndGet()==plainCalls-2)f.close();f.fast();
            }));check(calls.get()==plainCalls-2,"actual context closure observed at same encoder callback");
        });
        test("late_authorization_revocation_cannot_return_an_encoded_product",()->{
            F f=new F("late-auth",false);f.claim();f.full();AtomicInteger calls=new AtomicInteger();
            refuses("task_authorization: 任务授权已退休",()->ObservationPngEncoder.encode(pixels,width,height,()->{
                if(calls.incrementAndGet()==plainCalls-2)((TaskAuthorization.Gate)f.original.authorization).retire();f.fast();
            }));check(calls.get()==plainCalls-2,"actual Gate retirement checked at every late callback");f.close();
        });
        test("late_owner_replacement_cannot_return_an_encoded_product",()->{
            F f=new F("late-owner",false),other=new F("late-other",false);f.claim();f.full();AtomicInteger calls=new AtomicInteger();
            refuses(FAST_ERROR,()->ObservationPngEncoder.encode(pixels,width,height,()->{
                int n=calls.incrementAndGet();f.context.requireClaimedPngWork(n>=plainCalls-2?other.session:f.session,
                        f.original.authorization,f.original.task,f.original.selection,f.session.generation,f.session.displayId,f.deadline,f.now);
            }));check(calls.get()==plainCalls-2,"actual owner mismatch refused at a late encoder callback");f.close();other.close();
        });
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("OUT ORIGINAL_XML_FIXTURES PINNED_ARCHIVED181_PNG");
        Class<?> natural=Class.forName("org.trillionnium.hepta.local.NaturalCtripFareHostTest");
        Field fixtures=natural.getDeclaredField("fixtures");fixtures.setAccessible(true);fixtures.set(null,Paths.get(args[1]));
        CalendarInspectionReadContext182HostTest.envType=Class.forName("org.trillionnium.hepta.local.NaturalCtripFareHostTest$Env");
        contexts();actualEncoder(Paths.get(args[2]));boolean passed=true;
        for(Map<String,Object> row:cases)passed&=Boolean.TRUE.equals(row.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.calendar-inspection-png-work183.host.v1");
        report.put("passed",passed);report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_results",cases);report.put("measurements",measurements);
        report.put("positive_contexts_use_production_session_methods",true);report.put("private_production_pending_injected_for_positive",false);
        report.put("negative_nonfinal_state_mutations_are_explicit_counterfactuals",true);
        report.put("Android_service_emulated",false);report.put("host_ports",Arrays.asList("original NaturalCtripFare fixture clock/identity/journal","recorded outcome without Android effects","explicit original cancellation callback exception"));
        report.put("phone_operations",0);report.put("model_executions",0);report.put("phone_performance_qualified",false);report.put("phone_business_success_claimed",false);
        report.put("fresh_envelope_age_bound_ms",2000);report.put("original_deadlines_changed",false);
        Files.write(Paths.get(args[0]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("passed",passed).put("cases",cases.size()).put("assertions",assertions).put("encoder_callbacks",plainCalls));
        if(!passed)throw new AssertionError("calendar PNG work regression failed");
    }
}
