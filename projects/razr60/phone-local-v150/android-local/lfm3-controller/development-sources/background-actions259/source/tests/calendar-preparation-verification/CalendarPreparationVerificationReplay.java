package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Exact161 historical clock/window facts through the production pure freshness
 * guard, plus explicitly authored private-capability boundary fixtures.
 * No Android/platform shadows, currentness callback, full PM verification,
 * AcceptedRequest creation, live input producer, socket or phone operation. */
public final class CalendarPreparationVerificationReplay {
    static int cases,assertions;
    static final List<String> names=new ArrayList<String>();
    static final Class<?> P=NativeAppSession.CalendarPermit.class;
    static final Class<?> A=HeptaAccessibilityService.CalendarInputAttempt.class;
    static final Class<?> S=HeptaAccessibilityService.class;
    static final Class<?> R=NativeAppSession.CalendarFreshRead.class;
    static final String ID="4d555c48a521446185e8f4c9065dd4ff",FRESH="7dbd0a9bb5904f8790cd3c141959d6a0";
    static final String PS="26b014ce4bb59a5e23c80a6758531133af461368b3b80605f7a7a38d5a3b50df";
    static final String IS="df5245aa4f34839cbc56f3145b8f64deb8f4c102ce1c06973761affc8e393598";
    static final long CAPTURE=2125433311L,SEALED=2125434510L,VERIFIED=2125434691L,DEADLINE=2125439258L;
    static final Object U;static final Method ALLOC;
    static {try{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);
        U=f.get(null);ALLOC=u.getMethod("allocateInstance",Class.class);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
    interface Case{void run()throws Exception;}
    static void check(boolean v,String msg){assertions++;if(!v)throw new AssertionError(msg);}
    static void test(String name,Case c)throws Exception{c.run();cases++;names.add(name);}
    static void rejects(Case c,String fragment)throws Exception{
        try{c.run();}catch(Throwable t){while(t instanceof InvocationTargetException)t=((InvocationTargetException)t).getTargetException();
            check(t instanceof IllegalArgumentException||t instanceof IllegalStateException,"typed production refusal: "+t);
            check(t.getMessage()!=null&&t.getMessage().contains(fragment),"expected "+fragment+" got "+t);return;}
        throw new AssertionError("expected rejection: "+fragment);
    }
    static Object allocated(Class<?> c)throws Exception{return ALLOC.invoke(U,c);}
    static Field field(Class<?> c,String n)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);return f;}
    static void set(Object o,String n,Object v)throws Exception{field(o.getClass(),n).set(o,v);}
    static Object get(Object o,String n)throws Exception{return field(o.getClass(),n).get(o);}
    static String sha(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format("%02x",x&255));return s.toString();}
    static Object convert(Object o){if(o==JSONObject.NULL)return null;if(o instanceof JSONObject){Map<String,Object> m=new LinkedHashMap<String,Object>();
        for(String k:((JSONObject)o).keySet())m.put(k,convert(((JSONObject)o).get(k)));return m;}if(o instanceof JSONArray){List<Object> a=new ArrayList<Object>();
        for(int i=0;i<((JSONArray)o).length();i++)a.add(convert(((JSONArray)o).get(i)));return a;}return o;}
    @SuppressWarnings("unchecked")static Map<String,Object> map(Object o){return (Map<String,Object>)o;}
    @SuppressWarnings("unchecked")static List<Object> list(Object o){return (List<Object>)o;}
    static Map<String,Object> read(Path p)throws Exception{return map(convert(new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8))));}
    static String str(Map<String,Object> m,String k){return (String)m.get(k);}
    static long num(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static int integer(Map<String,Object> m,String k){return ((Number)m.get(k)).intValue();}
    static boolean same(Object a,Object b){if(a==b)return true;if(a==null||b==null)return false;
        if(a instanceof Number&&b instanceof Number)return new java.math.BigDecimal(a.toString()).compareTo(new java.math.BigDecimal(b.toString()))==0;
        if(a instanceof Map&&b instanceof Map){Map<?,?> x=(Map<?,?>)a,y=(Map<?,?>)b;if(!x.keySet().equals(y.keySet()))return false;for(Object k:x.keySet())if(!same(x.get(k),y.get(k)))return false;return true;}
        if(a instanceof List&&b instanceof List){List<?> x=(List<?>)a,y=(List<?>)b;if(x.size()!=y.size())return false;for(int i=0;i<x.size();i++)if(!same(x.get(i),y.get(i)))return false;return true;}
        return a.equals(b);}
    static NativeCalendarDateEnvelope originalFresh(Path task)throws Exception{
        Map<String,Object> input=read(task.resolve("native-calendar-input-attempt.json")),f=map(input.get("fresh_observation"));
        byte[] phoneBytes=Files.readAllBytes(task.resolve("native-calendar-fresh-frame-"+FRESH+".json"));
        Map<String,Object> phone=map(convert(new JSONObject(new String(phoneBytes,StandardCharsets.UTF_8))));
        check(sha(phoneBytes).equals(f.get("phone_observation_record_sha256")),"exact full fresh phone record hash");
        check(ID.equals(f.get("task_id"))&&FRESH.equals(phone.get("observation_id")),"actual original task/observation");
        Map<String,Object> bg=map(phone.get("background_session")),w=map(bg.get("actual_profile_window"));
        ProfileTarget profile=ProfileTarget.fromWire(str(bg,"profile_target_wire"));
        WindowOwnership window=new WindowOwnership(profile,str(w,"generation"),integer(w,"display_id"),integer(w,"window_id"),
            integer(w,"task_id"),integer(w,"parent_task_id"),str(w,"task_token_id"),str(w,"proof_id"),integer(w,"user_id"),
            num(w,"user_serial"),integer(w,"full_uid"),num(w,"observed_elapsed_ms"),num(w,"expires_elapsed_ms"));
        check(same(window.evidence(),f.get("actual_profile_window")),"full original window proof reconstructed unchanged");
        List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
        for(Object raw:list(phone.get("nodes"))){
            Map<String,Object> row=map(raw),pos=map(row.get("native_tree_position")),sel=map(row.get("native_selection_state"));
            String text=row.containsKey("text")?str(row,"text"):"",desc=row.containsKey("description")?str(row,"description"):"";
            String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:"derived".equals(row.get("child_text_status"))?str(row,"child_text"):"";
            Set<String> dirs=new TreeSet<String>();for(Object d:list(row.get("scroll_directions")))dirs.add((String)d);
            List<Object> b=list(row.get("bounds"));
            nodes.add(new NativeAppEvidence.Node(str(row,"id"),str(row,"package"),str(row,"class_name"),row.containsKey("view_id")?str(row,"view_id"):"",
                text,desc,str(pos,"path"),str(pos,"parent_class"),str(row,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                ((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                !Boolean.TRUE.equals(row.get("disabled")),Boolean.TRUE.equals(row.get("password")),Boolean.TRUE.equals(row.get("clickable")),
                Boolean.TRUE.equals(row.get("editable")),Boolean.TRUE.equals(row.get("scrollable")),(Boolean)sel.get("selected"),
                (Boolean)sel.get("checkable"),(Boolean)sel.get("checked"),dirs));
        }
        List<Object> b=list(map(phone.get("window")).get("root_bounds"));Map<String,Object> c=map(phone.get("collection"));
        check(nodes.size()==31&&num(c,"retained_nodes")==31&&!Boolean.TRUE.equals(phone.get("nodes_truncated"))
            &&num(c,"pending_nodes_at_stop")==0&&num(c,"child_slots_omitted_by_traversal_limit")==0
            &&num(c,"nodes_omitted_by_node_limit")==0&&num(c,"nodes_omitted_by_text_limit")==0,"actual complete31 retained nodes");
        NativeAppEvidence.Frame facts=new NativeAppEvidence.Frame(ID,str(f,"owner_sha256"),str(f,"execution_target_sha256"),
            str(f,"task_authorization_sha256"),str(f,"actual_selection_sha256"),FRESH,str(f,"package"),str(f,"background_generation"),
            str(f,"app_tree_sha256"),str(f,"observation_state_sha256"),str(f,"screen_sha256"),sha(phoneBytes),
            str(f,"completion_frame_sha256"),integer(f,"display_id"),integer(f,"window_id"),integer(f,"rotation"),integer(phone,"screen_width"),
            integer(phone,"screen_height"),((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),
            ((Number)b.get(3)).intValue(),num(f,"captured_elapsed_ms"),false,true,nodes,1,true,window,null);
        check(same(facts.evidence(),f),"complete production Frame matches original serialized Frame");
        check(facts.capturedElapsedMs==CAPTURE&&sha(Files.readAllBytes(task.resolve(FRESH+".png"))).equals(facts.screenshotSha),"actual fixed capture and complete PNG");
        // This partial envelope supplies only the fields read by requireFreshAt.
        // It is not the result of capture(), and has NO CurrentFrame/offer/input authority.
        NativeCalendarDateEnvelope e=(NativeCalendarDateEnvelope)allocated(NativeCalendarDateEnvelope.class);
        set(e,"facts",facts);set(e,"profile",profile);return e;
    }
    static final class Gate {
        final Object permit,input,service,offer,read,publication,protocol;
        Gate()throws Exception{
            permit=allocated(P);input=allocated(A);service=allocated(S);read=allocated(R);
            Class<?> m=Class.forName("org.trillionnium.hepta.local.NativeAppSession$CalendarModelRequest");
            Class<?> o=Class.forName("org.trillionnium.hepta.local.NativeAppSession$CalendarOffer");
            Object model=allocated(m);offer=allocated(o);protocol=allocated(NativeCalendarDateProtocol.class);
            publication=allocated(HeptaAccessibilityService.CalendarFreshObservation.class);
            set(input,"operationId","38ddd1f8624740d1b757977d4bb8dca8");
            set(permit,"sealedElapsed",SEALED);set(permit,"deadlineElapsed",DEADLINE);
            set(model,"offer",offer);set(read,"model",model);set(offer,"protocol",protocol);
            set(permit,"read",read);set(permit,"publication",publication);set(publication,"service",service);
            set(service,"nativeSearchEventLock",new Object());set(permit,"inputAttempt",input);
            set(permit,"permitRecordSha",PS);set(permit,"inputRecordSha",IS);
        }
    }
    static Class<?> capClass;static Constructor<?> capCtor;static Method require;
    static Object cap(Gate g)throws Exception{return capCtor.newInstance(g.permit,g.input,g.service,PS,IS,VERIFIED);}
    static void require(Object c,Object p,Object a,Object s,String ps,String is,long now)throws Exception{require.invoke(c,p,a,s,ps,is,now);}
    static void require(Object c,Gate g,long now)throws Exception{require(c,g.permit,g.input,g.service,PS,IS,now);}
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("baseline|candidate OUT TASK SOURCE");
        boolean candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"mode");
        Path task=Paths.get(args[2]);Map<String,Object> details=new LinkedHashMap<String,Object>();
        NativeCalendarDateEnvelope fresh=originalFresh(task);
        Method freshGate=R.getDeclaredMethod("requireFreshAt",NativeCalendarDateEnvelope.class,long.class);freshGate.setAccessible(true);
        Map<String,Object> result=read(task.resolve("result.json")),input=read(task.resolve("native-calendar-input-attempt.json"));
        Map<String,Object> action=read(task.resolve("step-03-action.json")),execution=map(action.get("action_execution"));
        Map<String,Object> reg=read(task.resolve("native-calendar-model-registration.json"));
        test("actual161_historical_business_failure_and_native_success_are_distinct",()->{
            check(ID.equals(result.get("task_id"))&&"failed".equals(result.get("status"))&&Boolean.TRUE.equals(result.get("cleanup_known"))
                &&Boolean.FALSE.equals(result.get("completion_verified"))&&num(result,"steps")==3,"actual failed clean task retained");
            Map<String,Object> model=map(result.get("model_session"));
            check(Boolean.TRUE.equals(model.get("receipt_valid"))&&Boolean.TRUE.equals(model.get("process_exit_observed"))
                &&num(model,"exit_code")==0,"accepted model aggregate normal exit");
            check(num(input,"claim_requested_elapsed_ms")==VERIFIED&&num(input,"original_action_deadline_elapsed_ms")==DEADLINE,"original claim/deadline");
            check("2026-12-12".equals(map(input.get("intent")).get("date"))
                &&num(map(input.get("intent")),"model_target_candidate_index")==13,"read correct12 at original slot13");
            check(Boolean.TRUE.equals(execution.get("effect_entered"))&&execution.get("api_accepted")==null
                &&Boolean.TRUE.equals(execution.get("worker_drained")),"conservative effect entry distinguished from accepted platform input");
            check(Boolean.FALSE.equals(action.get("accepted"))&&Boolean.FALSE.equals(action.get("stale"))
                &&Boolean.FALSE.equals(input.get("input_attempted")),"input journal is earlier pre-effect snapshot, not final execution claim");
        });
        test("actual_fixed_freshness_guard_accepts_only_original_historical_window",()->{
            freshGate.invoke(null,fresh,2125433986L);freshGate.invoke(null,fresh,SEALED);freshGate.invoke(null,fresh,VERIFIED);
            check(NativeCalendarDateEnvelope.FRESH_CAPTURE_MS==2000L&&NativeCalendarDateProtocol.ACTION_MS==8000L,"2s and8s unchanged");
            freshGate.invoke(null,fresh,CAPTURE+2000); // original inclusive endpoint, not a new budget.
            rejects(()->freshGate.invoke(null,fresh,CAPTURE-1),"fresh calendar capture expired");
            rejects(()->freshGate.invoke(null,fresh,CAPTURE+2001),"fresh calendar capture expired");
        });
        test("actual161_late_effect_timestamp_still_rejected_by_both_jars",()->{
            long effect=-1,graph=-1;for(Object raw:list(execution.get("phases"))){Map<String,Object> p=map(raw);
                if("effect_entered".equals(p.get("phase")))effect=num(p,"elapsed_ms");if("graph_read".equals(p.get("phase")))graph=num(p,"elapsed_ms");}
            final long e=effect;check(e==2125435424L&&graph==2125434694L,"exact observed phase endpoints");
            check(e-CAPTURE==2113&&e<DEADLINE,"freshness expired113ms with8s budget remaining");
            rejects(()->freshGate.invoke(null,fresh,e),"fresh calendar capture expired");
            details.put("actual_graph_to_effect_ms",e-graph);details.put("rpc_subdurations_measured",false);
            details.put("actual_capture_elapsed_ms",CAPTURE);details.put("actual_effect_elapsed_ms",e);details.put("original_action_deadline_elapsed_ms",DEADLINE);
        });
        test("full_actual_fresh_profile_window_remains_required",()->{
            String old=fresh.facts.generation;set(fresh.facts,"generation","00000000-0000-0000-0000-000000000000");
            try{rejects(()->freshGate.invoke(null,fresh,VERIFIED),"");}finally{set(fresh.facts,"generation",old);}
            check(same(fresh.facts.evidence(),input.get("fresh_observation")),"counterfactual restored full exact actual Frame");
        });
        if(!candidate){test("baseline_has_no_new_private_verification_capability",()->{
            try{Class.forName("org.trillionnium.hepta.local.NativeAppSession$CalendarPermit$VerifiedInput");throw new AssertionError("baseline unexpectedly has new seal");}
            catch(ClassNotFoundException expected){check(true,"baseline absent");}});
        }else{
            capClass=Class.forName("org.trillionnium.hepta.local.NativeAppSession$CalendarPermit$VerifiedInput");
            capCtor=capClass.getDeclaredConstructor(P,A,S,String.class,String.class,long.class);capCtor.setAccessible(true);
            require=capClass.getDeclaredMethod("requireFor",P,A,S,String.class,String.class,long.class);require.setAccessible(true);
            test("seal_is_private_final_with_no_public_factory",()->{
                check(Modifier.isPrivate(capClass.getModifiers())&&Modifier.isFinal(capClass.getModifiers()),"private final capability");
                for(Constructor<?> c:capClass.getDeclaredConstructors())if(!c.isSynthetic())check(Modifier.isPrivate(c.getModifiers()),"all source constructors private");
                for(Field f:capClass.getDeclaredFields())if(!f.isSynthetic())check(Modifier.isPrivate(f.getModifiers())&&Modifier.isFinal(f.getModifiers()),"all seal fields private final");
            });
            test("authored_same_attempt_seal_accepts_only_its_unchanged_values",()->{Gate g=new Gate();Object c=cap(g);require(c,g,VERIFIED);require(c,g,VERIFIED+1);check(true,"pure seal match; not live input authority");});
            test("seal_rejects_other_permit",()->{Gate g=new Gate(),other=new Gate();Object c=cap(g);rejects(()->require(c,other.permit,g.input,g.service,PS,IS,VERIFIED),"same fully verified");});
            test("seal_rejects_other_attempt_even_with_same_operation_id",()->{Gate g=new Gate(),other=new Gate();Object c=cap(g);rejects(()->require(c,g.permit,other.input,g.service,PS,IS,VERIFIED),"same fully verified");});
            test("seal_rejects_other_service_instance",()->{Gate g=new Gate(),other=new Gate();Object c=cap(g);rejects(()->require(c,g.permit,g.input,other.service,PS,IS,VERIFIED),"same fully verified");});
            test("seal_rejects_changed_operation_id",()->{Gate g=new Gate();Object c=cap(g);set(g.input,"operationId","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");rejects(()->require(c,g,VERIFIED),"same fully verified");});
            test("seal_rejects_changed_permit_record",()->{Gate g=new Gate();Object c=cap(g);rejects(()->require(c,g.permit,g.input,g.service,IS,IS,VERIFIED),"same fully verified");});
            test("seal_rejects_changed_input_record",()->{Gate g=new Gate();Object c=cap(g);rejects(()->require(c,g.permit,g.input,g.service,PS,PS,VERIFIED),"same fully verified");});
            test("seal_rejects_backward_clock",()->{Gate g=new Gate();Object c=cap(g);rejects(()->require(c,g,VERIFIED-1),"same fully verified");});
            test("seal_rejects_original_deadline_without_grace",()->{Gate g=new Gate();Object c=cap(g);rejects(()->require(c,g,DEADLINE),"same fully verified");rejects(()->require(c,g,DEADLINE+1),"same fully verified");});
            test("seal_rejects_rebased_deadline",()->{Gate g=new Gate();Object c=cap(g);set(g.permit,"deadlineElapsed",DEADLINE+8000);rejects(()->require(c,g,VERIFIED),"same fully verified");});
            test("seal_constructor_rejects_missing_or_invalid_binding",()->{
                Gate g=new Gate();rejects(()->capCtor.newInstance(null,g.input,g.service,PS,IS,VERIFIED),"complete original");
                rejects(()->capCtor.newInstance(g.permit,null,g.service,PS,IS,VERIFIED),"complete original");
                rejects(()->capCtor.newInstance(g.permit,g.input,null,PS,IS,VERIFIED),"complete original");
                rejects(()->capCtor.newInstance(g.permit,g.input,g.service,"bad",IS,VERIFIED),"complete original");
                rejects(()->capCtor.newInstance(g.permit,g.input,g.service,PS,"bad",VERIFIED),"complete original");
                rejects(()->capCtor.newInstance(g.permit,g.input,g.service,PS,IS,SEALED-1),"complete original");
                rejects(()->capCtor.newInstance(g.permit,g.input,g.service,PS,IS,DEADLINE),"complete original");
            });
            test("real_send_gate_refuses_missing_final_verification_before_live_paths",()->{
                Gate g=new Gate();rejects(()->((NativeAppSession.CalendarPermit)g.permit).requireVerifiedInputForSend(
                    (HeptaAccessibilityService)g.service,(HeptaAccessibilityService.CalendarInputAttempt)g.input,VERIFIED),"verification is incomplete");
            });
            test("failed_original_verification_cannot_mint_a_seal_and_retires_offer",()->{
                Gate g=new Gate();
                rejects(()->((NativeAppSession.CalendarPermit)g.permit).requireInputOriginal((HeptaAccessibilityService.CalendarInputAttempt)g.input),"same live private calendar input producer");
                check(Boolean.TRUE.equals(get(g.permit,"inputOriginalVerificationAttempted"))&&get(g.permit,"inputOriginalVerification")==null,"failure consumes verification but never seals");
                check(Boolean.TRUE.equals(get(g.read,"closed"))&&Boolean.TRUE.equals(get(g.offer,"closed"))&&Boolean.TRUE.equals(get(g.protocol,"closed")),"actual close chain retires read/offer/protocol");
                rejects(()->((NativeAppSession.CalendarPermit)g.permit).requireInputOriginal((HeptaAccessibilityService.CalendarInputAttempt)g.input),"already consumed");
            });
            test("repeated_final_verification_refuses_even_host_authored_prior_seal",()->{
                Gate g=new Gate();set(g.permit,"inputOriginalVerificationAttempted",true);set(g.permit,"inputOriginalVerification",cap(g));
                rejects(()->((NativeAppSession.CalendarPermit)g.permit).requireInputOriginal((HeptaAccessibilityService.CalendarInputAttempt)g.input),"already consumed");
                check(Boolean.TRUE.equals(get(g.read,"closed"))&&Boolean.TRUE.equals(get(g.protocol,"closed")),"repeat closes original lifetime");
            });
        }
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.calendar-preparation162-host-replay.v1");report.put("passed",true);
        report.put("mode",args[0]);report.put("cases",cases);report.put("assertions",assertions);report.put("case_names",names);report.put("details",details);
        report.put("actual_historical_task",ID);report.put("actual_fresh_ownership_clock_replay",true);
        report.put("private_seal_assembly","explicit host-authored reflection fixtures, never capture/AcceptedRequest/Service producer or input authority");
        report.put("phone_operations",0);report.put("full_final_pm_verifier_executed",false);report.put("socket_or_platform_input_executed",false);
        report.put("actual_business_success",false);report.put("timing_improvement_measured",false);
        Files.write(Paths.get(args[1]),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(report).toString());
    }
}
