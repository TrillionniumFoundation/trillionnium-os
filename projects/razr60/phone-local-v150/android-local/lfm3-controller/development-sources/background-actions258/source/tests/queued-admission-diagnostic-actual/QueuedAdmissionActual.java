package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;

/** Actual candidate-JAR diagnostic/event methods. Reflection-created identities are
 * explicit host controls, never a claim of Android Binder/window/permission authority. */
public final class QueuedAdmissionActual {
    static final Class<?> SERVICE=HeptaAccessibilityService.class;
    static final Class<?> REQUEST=inner("ObservationRequest"),PENDING=inner("PostEffectSamplingRetry"),
            IDENTITY=inner("NativeReadIdentity"),PROOF=inner("PostEffectObservationRetryProof"),
            SINK=inner("CtripReadDiagnostic");
    static int cases,assertions;static final List<String> names=new ArrayList<String>();
    static JSONObject result,retry;static long clock=2158820334L;
    interface Checked {void run()throws Exception;}
    static Class<?> inner(String s){try{return Class.forName(SERVICE.getName()+"$"+s);}catch(Exception e){throw new RuntimeException(e);}}
    static Field field(Class<?> c,String n)throws Exception{for(Class<?> q=c;q!=null;q=q.getSuperclass())try{Field f=q.getDeclaredField(n);f.setAccessible(true);return f;}catch(NoSuchFieldException absent){}throw new NoSuchFieldException(n);}
    static Object get(Object o,String n)throws Exception{return field(o.getClass(),n).get(o);}
    static void put(Object o,String n,Object v)throws Exception{field(o.getClass(),n).set(o,v);}
    static Object blank(Class<?> c)throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);}
    static Object make(Class<?> c)throws Exception{Constructor<?> k=c.getDeclaredConstructor();k.setAccessible(true);return k.newInstance();}
    static Object call(Object o,String n,Class<?>[] types,Object... args)throws Exception{Method m=o.getClass().getDeclaredMethod(n,types);m.setAccessible(true);try{return m.invoke(o,args);}catch(InvocationTargetException e){if(e.getCause() instanceof Exception)throw(Exception)e.getCause();throw e;}}
    static void ok(boolean v,String text){assertions++;if(!v)throw new AssertionError(text);}
    static void run(String n,Checked c)throws Exception{c.run();cases++;names.add(n);}
    static String sha(String s)throws Exception{StringBuilder b=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)))b.append(String.format(Locale.ROOT,"%02x",v&255));return b.toString();}
    static Map<String,Object> failure(){Map<String,Object> x=new LinkedHashMap<String,Object>();x.put("stage","queued_admission");x.put("reason","private_owner_and_retry");x.put("at_ms",android.os.SystemClock.now);x.put("exception_class","IllegalStateException");return x;}
    static final class Fixture {
        final Object service,request,pending,proof,identity,background,selection;
        Fixture()throws Exception{
            android.os.SystemClock.now=clock;android.os.SystemClock.reads=0;
            service=blank(SERVICE);put(service,"postEffectSamplingLock",new Object());put(service,"taskObservationAdmissions",2);
            put(service,"main",new android.os.Handler());
            selection=blank(BackgroundSession.Selection.class);put(selection,"initialPackage","ctrip.android.view");
            background=blank(BackgroundSession.class);put(background,"selection",selection);
            put(background,"generation","8ebbc3b0-992e-4ff9-afdf-1598584217c3");
            put(background,"ownerSha256","4834c6b430d55ff8462188fdf7eab62180ab23860e6767b5351f6d5131e10a39");
            identity=blank(IDENTITY);put(identity,"packageName","ctrip.android.view");put(identity,"windowId",1054);put(identity,"displayId",239);
            put(identity,"generation",get(background,"generation"));put(identity,"owner",get(background,"ownerSha256"));
            pending=blank(PENDING);put(pending,"issuer",service);put(pending,"taskId",result.getString("task_id"));
            put(pending,"requestId","6985b36c4e294d6b99730b406a76e41d");put(pending,"identity",identity);
            put(pending,"started",2158804666L);put(pending,"deadline",2158824665L);put(pending,"taskDeadline",2159216293L);
            put(pending,"transitionDeadline",2158849541L);put(pending,"lastSampled",2158820103L);
            put(pending,"retirementAt",-1L);put(pending,"retirementDisplay",-2);put(pending,"retirementWindow",-2);
            put(service,"pendingPostEffectSampling",pending);
            proof=blank(PROOF);put(proof,"issuer",service);put(proof,"samplingHandoff",pending);put(proof,"identity",identity);
            put(proof,"requestId",get(pending,"requestId"));put(proof,"taskId",result.getString("task_id"));
            put(proof,"readOrdinal",2);put(proof,"drainedAt",2158820111L);put(proof,"consumed",new AtomicBoolean());
            request=blank(REQUEST);put(request,"taskId",result.getString("task_id"));put(request,"displayId",239);
            put(request,"postEffectController",new Object());put(request,"postEffectRetrySubmission",proof);
            put(request,"background",background);put(request,"postEffectAdmissionPhase","handoff_current");
        }
        Map<String,Object> snapshot(RuntimeException invalid)throws Exception{
            Map<String,Object> f=failure();call(service,"appendPostEffectAdmissionDiagnostic",new Class<?>[]{Map.class,REQUEST,RuntimeException.class},f,request,invalid);return f;
        }
        void typed(int d,int w,String p,boolean content)throws Exception{call(service,"notePostEffectSamplingEvent",new Class<?>[]{int.class,int.class,String.class,boolean.class},d,w,p,content);}
        void untyped(int d)throws Exception{call(service,"notePostEffectSamplingEvent",new Class<?>[]{int.class},d);}
        void discard()throws Exception{call(service,"discardPostEffectSampling",new Class<?>[]{PENDING},pending);}
    }
    @SuppressWarnings("unchecked") static Map<String,Object> sink(Map<String,Object> v)throws Exception{Object s=make(SINK);call(s,"helper",new Class<?>[]{Map.class},v);call(s,"finish",new Class<?>[]{});return(Map<String,Object>)call(s,"snapshot",new Class<?>[]{});}
    static JSONObject json(Map<String,Object> v){return new JSONObject(v);}
    static JSONArray handoff(Map<String,Object> v)throws Exception{return json(v).getJSONArray("handoff");}
    public static void main(String[] args)throws Exception{
        result=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        retry=new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8));
        run("real_fd61_failure_remains_failed",()->{
            ok("failed".equals(result.getString("status")),"actual failed");ok(result.getInt("steps")==1,"one actual step");
            ok(!result.getBoolean("completion_verified")&&result.getBoolean("cleanup_known"),"not promoted");
            JSONObject a=result.getJSONObject("last_action_execution");ok(a.getBoolean("effect_entered")&&a.getBoolean("api_accepted")&&a.getBoolean("worker_drained"),"real drained effect");
            JSONObject q=result.getJSONObject("observation_diagnostics").getJSONArray("records").getJSONObject(2);
            ok(q.getLong("elapsed_ms")==2&&q.getInt("graph_record_count")==0,"actual retry never sampled");
            JSONObject h=q.getJSONObject("ctrip_native_read").getJSONObject("last_helper");
            ok("private_owner_and_retry".equals(h.getString("reason"))&&!h.has("exception_message_sha256"),"baseline diagnostic gap");
            ok(retry.getLong("original_transition_deadline_elapsed_ms")-q.getLong("snapshot_elapsed_ms")==29206,"original 45s not renewed");
        });
        run("actual_owner_admission_throw_records_phase",()->{
            Fixture f=new Fixture();field(SERVICE,"live").set(null,null);RuntimeException actual=null;
            try{call(f.service,"admitPostEffectObservation",new Class<?>[]{REQUEST,Object.class,BackgroundSession.class},f.request,null,f.background);}catch(IllegalStateException expected){actual=expected;}
            ok(actual!=null&&"post-effect native read admission changed".equals(actual.getMessage()),"actual original refusal");
            ok("owner_and_request_budget".equals(get(f.request,"postEffectAdmissionPhase")),"actual pre-if diagnostic phase");
            Map<String,Object> v=f.snapshot(actual);ok(sha(actual.getMessage()).equals(v.get("exception_message_sha256")),"original exact message hash");
            ok(!((AtomicBoolean)get(f.proof,"consumed")).get(),"owner refusal cannot consume proof");
        });
        String[][] stages={{"permit_owner","post-effect read belongs to another private Session or background"},
            {"transition_budget","original transition read budget expired"},{"proof_binding","操作后重新观察的私有任务身份已变化"},
            {"drain_and_one_use","post-effect read drain or one-use boundary changed"},
            {"handoff_binding","post-effect sampling handoff identity changed"},
            {"handoff_current","post-effect sampling handoff retired before admission"},
            {"permit_admission","post-effect read admission already consumed"}};
        for(String[] stage:stages)run("authored_stage_wire_"+stage[0],()->{
            Fixture f=new Fixture();put(f.request,"postEffectAdmissionPhase",stage[0]);
            Map<String,Object> v=f.snapshot(new IllegalStateException(stage[1]));Map<String,Object> s=sink(v);
            JSONObject last=json(s).getJSONObject("last_helper");ok(stage[0].equals(last.getString("post_admission_phase")),"stage retained");
            ok(sha(stage[1]).equals(last.getString("exception_message_sha256")),"original known message hashed");
            ok(!last.has("exception_message"),"no raw message");ok(json(s).getLong("record_rejections")==0,"existing helper accepts");
            ok(!((AtomicBoolean)get(f.proof,"consumed")).get()&&!((Boolean)get(f.pending,"invalidated")),"record grants nothing");
        });
        run("typed_same_owned_content_still_retires",()->{
            Fixture f=new Fixture();f.typed(239,1054,"ctrip.android.view",true);
            ok((Boolean)get(f.pending,"invalidated")&&(Boolean)get(f.pending,"closed")&&get(f.service,"pendingPostEffectSampling")==null,"original event refusal remains");
            JSONArray a=handoff(f.snapshot(new IllegalStateException("post-effect sampling handoff retired before admission")));
            ok(a.getInt(0)==6&&a.getInt(1)==5&&a.getLong(2)==clock,"typed retirement first time");
            ok(a.getInt(3)==239&&a.getInt(4)==1054&&a.getInt(5)==7,"typed event metadata");
            ok(a.getLong(6)==2158824665L&&a.getInt(7)==31&&a.getInt(8)==1054,"same generation identity and unchanged clock");
        });
        run("foreign_display_event_still_ignored",()->{
            Fixture f=new Fixture();f.typed(0,1054,"ctrip.android.view",true);f.untyped(0);
            ok(!(Boolean)get(f.pending,"invalidated")&&get(f.service,"pendingPostEffectSampling")==f.pending,"unrelated display unchanged");
            ok(((Number)get(f.pending,"retirementCode")).intValue()==0&&android.os.SystemClock.reads==0,"no fabricated event retirement");
        });
        run("unknown_display_event_still_retires",()->{
            Fixture f=new Fixture();f.untyped(-1);JSONArray a=handoff(f.snapshot(new IllegalStateException("original")));
            ok(a.getInt(1)==4&&a.getInt(3)==-1&&a.getInt(4)==-2&&a.getInt(5)==0,"untyped unknown event recorded");
            ok((Boolean)get(f.pending,"invalidated"),"unknown still refuses");
        });
        run("foreign_package_does_not_become_matching_event",()->{
            Fixture f=new Fixture();f.typed(239,1054,"other.package",true);JSONArray a=handoff(f.snapshot(new IllegalStateException("original")));
            ok(a.getInt(1)==5&&a.getInt(5)==3,"no false package match");ok((Boolean)get(f.pending,"invalidated"),"foreign same display refuses");
        });
        run("first_retirement_wins_and_clock_not_resampled",()->{
            Fixture f=new Fixture();f.typed(239,1054,"ctrip.android.view",true);int reads=android.os.SystemClock.reads;
            android.os.SystemClock.now=clock+999;f.discard();f.untyped(-1);
            JSONArray a=handoff(f.snapshot(new IllegalStateException("original")));
            ok(a.getInt(1)==5&&a.getLong(2)==clock&&a.getInt(5)==7,"first event preserved");
            ok(android.os.SystemClock.reads==reads,"retired value cannot resample clock");
            ok(((Number)get(f.pending,"deadline")).longValue()==2158824665L,"original deadline unchanged");
        });
        run("generic_discard_effect_and_reason",()->{
            Fixture f=new Fixture();f.discard();JSONArray a=handoff(f.snapshot(new IllegalStateException("original")));
            ok(a.getInt(1)==1&&a.getInt(3)==-2&&a.getInt(5)==0,"other discard has no fabricated event");
            ok((Boolean)get(f.pending,"closed")&&get(f.service,"pendingPostEffectSampling")==null,"original cleanup effect");
        });
        run("task_retirement_requires_exact_task",()->{
            Fixture f=new Fixture();call(f.service,"discardPostEffectSamplingForTask",new Class<?>[]{String.class},"other");
            ok(!(Boolean)get(f.pending,"invalidated"),"foreign task does not retire");
            call(f.service,"discardPostEffectSamplingForTask",new Class<?>[]{String.class},result.getString("task_id"));
            JSONArray a=handoff(f.snapshot(new IllegalStateException("original")));ok(a.getInt(1)==3&&(Boolean)get(f.pending,"invalidated"),"actual task retirement");
        });
        run("original_expiry_callback_preserved",()->{
            Fixture f=new Fixture();put(f.service,"pendingPostEffectSampling",null);android.os.Handler.queued.clear();
            android.os.SystemClock.now=2158820111L;
            ok((Boolean)call(f.service,"registerPostEffectSampling",new Class<?>[]{PENDING},f.pending),"original register accepted");
            ok(android.os.Handler.queued.size()==1&&android.os.Handler.lastDelay==4554L,"unchanged original expiry scheduling");
            android.os.SystemClock.now=2158824665L;android.os.Handler.queued.remove(0).run();
            JSONArray a=handoff(f.snapshot(new IllegalStateException("original")));
            ok(a.getInt(1)==2&&a.getLong(2)==2158824665L&&(Boolean)get(f.pending,"invalidated"),"actual original timer retires");
            ok(((Number)get(f.pending,"deadline")).longValue()==2158824665L,"no renewed clock");
        });
        run("absent_post_controller_unchanged_failure_map",()->{
            Fixture f=new Fixture();put(f.request,"postEffectController",null);Map<String,Object> before=failure();
            Map<String,Object> after=f.snapshot(new IllegalStateException("original"));ok(json(before).toString().equals(json(after).toString()),"other routes unchanged");
        });
        run("no_retry_proof_keeps_original_hash",()->{
            Fixture f=new Fixture();put(f.request,"postEffectRetrySubmission",null);Map<String,Object> v=f.snapshot(new IllegalStateException("original"));
            ok(sha("original").equals(v.get("exception_message_sha256"))&&!v.containsKey("retry")&&!v.containsKey("handoff"),"no null proof exception");
            ok(json(sink(v)).getLong("record_rejections")==0,"accepted original sink");
        });
        run("unknown_handoff_cannot_fabricate_retirement",()->{
            Fixture f=new Fixture();put(f.proof,"samplingHandoff",new Object());Map<String,Object> v=f.snapshot(new IllegalStateException("original"));
            ok(v.containsKey("retry")&&!v.containsKey("handoff"),"unknown object does not become handoff evidence");
        });
        run("null_and_long_message_never_replace_refusal",()->{
            Fixture f=new Fixture();Map<String,Object> n=f.snapshot(new IllegalStateException((String)null));
            ok(Boolean.TRUE.equals(n.get("exception_message_hash_unavailable"))&&!n.containsKey("exception_message_sha256"),"null message bounded");
            char[] chars=new char[2049];Arrays.fill(chars,'x');Map<String,Object> v=f.snapshot(new IllegalStateException(new String(chars)));
            ok(Boolean.TRUE.equals(v.get("exception_message_hash_unavailable"))&&!v.containsKey("exception_message_sha256"),"long message not copied");
            ok(json(sink(v)).getLong("record_rejections")==0,"long message diagnostic bounded");
        });
        run("hash_only_preserves_private_message_bytes",()->{
            Fixture f=new Fixture();String detail="private例外-收货地址-\ud83d\ude80";Map<String,Object> v=f.snapshot(new IllegalStateException(detail));
            ok(sha(detail).equals(v.get("exception_message_sha256")),"full UTF8 hash");ok(!json(v).toString().contains(detail),"raw exception excluded");
        });
        run("different_generation_is_visible_not_authority",()->{
            Fixture f=new Fixture();put(f.identity,"generation","other");AtomicBoolean used=(AtomicBoolean)get(f.proof,"consumed");used.set(true);
            JSONArray a=handoff(f.snapshot(new IllegalStateException("original")));
            ok(a.getInt(7)==29,"different generation bit missing");ok(used.get()&&!((Boolean)get(f.pending,"invalidated")),"diagnostic does not consume reset or retire");
        });
        run("actual_json_helper_and_sink_bounds",()->{
            Fixture f=new Fixture();put(f.proof,"readOrdinal",Integer.MAX_VALUE);put(f.service,"taskObservationAdmissions",Integer.MAX_VALUE);
            put(f.proof,"drainedAt",Long.MAX_VALUE);put(f.pending,"retirementAt",Long.MAX_VALUE);put(f.pending,"deadline",Long.MAX_VALUE);
            put(f.pending,"retirementDisplay",Integer.MAX_VALUE);put(f.pending,"retirementWindow",Integer.MAX_VALUE);put(f.identity,"windowId",Integer.MAX_VALUE);
            Map<String,Object> v=f.snapshot(new IllegalStateException("post-effect sampling handoff retired before admission"));
            ok(json(v).toString().getBytes(StandardCharsets.UTF_8).length<=768&&json(v).toString(2).getBytes(StandardCharsets.UTF_8).length<=768,"actual JSONObject 768 bound");
            Map<String,Object> s=sink(v);ok(json(s).getLong("record_rejections")==0&&json(s).toString(2).getBytes(StandardCharsets.UTF_8).length<=4096,"actual 4096 sink");
            Map<String,Object> over=new LinkedHashMap<String,Object>();char[] cs=new char[239];Arrays.fill(cs,'z');for(int i=0;i<4;i++)over.put("f"+i,new String(cs));
            Map<String,Object> refused=sink(over);ok(json(refused).getLong("record_rejections")==1,"existing over-limit refusal retained");
        });
        run("finished_sink_remains_frozen",()->{
            Fixture f=new Fixture();Object s=make(SINK);call(s,"finish",new Class<?>[]{});call(s,"helper",new Class<?>[]{Map.class},f.snapshot(new IllegalStateException("original")));
            ok(call(s,"snapshot",new Class<?>[]{})==null,"late diagnostic cannot unfreeze sink");
        });
        JSONObject out=new JSONObject().put("schema","hepta.queued-admission-actual.v1").put("passed",true)
            .put("cases",cases).put("assertions",assertions).put("case_names",names).put("fixture_task",result.getString("task_id"))
            .put("scope","Actual candidate JAR private diagnostic/event/timer methods; Android clock/Handler and identity states are explicit host controls. One real admission owner refusal is induced; other phase labels are authored wire controls, with original gate source separately protected.")
            .put("phone_actions",0).put("actual_fd61_specific_admission_predicate_proven",false);
        System.out.println(out.toString());
    }
}
