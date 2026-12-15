package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Original Notes timestamps plus explicitly authored, inert Resource fields.
 * No live Binder, private phone capability, phone transport or input is used. */
public final class BackPreparationHostTest {
    static int assertions;static final List<String> names=new ArrayList<>();
    static final long[] clock={0};
    interface Work{void run()throws Exception;}
    static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{names.add(name);try{work.run();}catch(Throwable t){throw new AssertionError(name,t);}}
    static void reject(Work work)throws Exception{boolean no=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|BrokerProtocol.Refusal expected){no=true;}check(no,"expected pre-input refusal");}
    static JSONObject read(Path path)throws Exception{return new JSONObject(new String(Files.readAllBytes(path),StandardCharsets.UTF_8));}
    static Object blank(Class<?> c)throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);}
    static void set(Object o,String name,Object value)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    static Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static Object call(Object o,String name,Class<?>[] types,Object...args)throws Exception{
        Class<?> c=o instanceof Class?(Class<?>)o:o.getClass();Method m=c.getDeclaredMethod(name,types);m.setAccessible(true);
        try{return m.invoke(o instanceof Class?null:o,args);}catch(InvocationTargetException failure){Throwable t=failure.getCause();if(t instanceof Exception)throw (Exception)t;throw (Error)t;}
    }
    static final Class<?>[] LONG4={long.class,long.class,long.class,long.class};
    static final Class<?>[] NONE={};
    static final class Owner implements GeneralAppResource.Owner {boolean cancelled;public void requireCurrent(){if(cancelled)throw new IllegalStateException("authored cancellation");}public boolean cancelled(){return cancelled;}}
    static final class Fixture {
        final JSONObject terminal,actual,fresh;final ProfileInstallation target;
        final GeneralAppResource resource;final Owner owner=new Owner();
        final long now,start,oldExpiry,observed;final String generation;
        Fixture(Path terminalFile,Path actualFile,Path freshFile)throws Exception{
            terminal=read(terminalFile);actual=read(actualFile);fresh=read(freshFile);
            GeneralAppTarget choice=GeneralAppTarget.fromWire(terminal.getJSONObject("application_selection").getString("selection_wire"));
            target=choice.installation;generation=fresh.getString("generation");
            now=actual.getLong("finished_elapsed_ms");start=fresh.getLong("started_elapsed_ms");
            oldExpiry=fresh.getJSONObject("window_after").getLong("expires_elapsed_ms");
            observed=fresh.getJSONObject("window_after").getLong("observed_elapsed_ms");
            resource=(GeneralAppResource)blank(GeneralAppResource.class);
            set(resource,"selected",new GeneralAppPreferences.Selection(choice));set(resource,"task",terminal.getString("task_id"));
            set(resource,"generation",generation);set(resource,"owner",owner);set(resource,"display",fresh.getInt("display_id"));
            set(resource,"state","ACTIVE");set(resource,"expires",start+60000);set(resource,"created",start-1000);
            GeneralAppTaskIntent intent=(GeneralAppTaskIntent)blank(GeneralAppTaskIntent.class);set(intent,"ownerSha256",terminal.getString("owner_sha256"));set(resource,"intent",intent);
            PublicOwnGroupPolicy.Scope scope=(PublicOwnGroupPolicy.Scope)blank(PublicOwnGroupPolicy.Scope.class);
            set(scope,"sha256",String.join("",Collections.nCopies(64,"a")));set(resource,"scope",scope);
            clock[0]=now;
        }
        WindowOwnership window(long expiry)throws Exception{
            JSONObject v=fresh.getJSONObject("window_after");
            return new WindowOwnership(target,generation,v.getInt("display_id"),v.getInt("window_id"),
                v.getInt("task_id"),v.getInt("parent_task_id"),v.getString("task_token_id"),expiry==oldExpiry?v.getString("proof_id"):UUID.randomUUID().toString(),
                v.getInt("user_id"),v.getLong("user_serial"),v.getInt("full_uid"),observed,expiry);
        }
        Object prepare(WindowOwnership proof,long deadline)throws Exception{
            return call(resource,"prepareBack",new Class<?>[]{WindowOwnership.class,String.class,String.class,String.class,String.class,String.class,long.class},
                proof,actual.getString("attempt_id"),actual.getString("model_run_id"),fresh.getString("observation_id"),
                fresh.getString("graph_sha256"),fresh.getString("window_set_sha256"),deadline);
        }
    }
    public static void main(String[] args)throws Exception{
        boolean baseline="baseline".equals(args[0]);Path product=Paths.get(args[4]),out=Paths.get(args[5]);
        android.os.SystemClock.clock=()->clock[0];
        Fixture f=new Fixture(Paths.get(args[1]),Paths.get(args[2]),Paths.get(args[3]));
        test("actual247_pretransport_margin_is_348ms_and_unaccepted",()->{
            check(f.oldExpiry-f.now==348,"original precise margin");check(f.actual.isNull("accepted"),"unknown acceptance remains unknown");
            check(f.actual.getString("error").equals("通用返回的原窗口证明即将过期，未派发。"),"original failure exact");
            check(f.window(f.oldExpiry).sha256.equals(f.fresh.getJSONObject("window_after").getString("proof_sha256")),"original reconstructed wire exact");
            check(f.fresh.getLong("finished_elapsed_ms")-f.start==7116,"actual complete capture duration");
        });
        if(baseline){
            test("actual249_back_rejects_recorded_short_proof_before_RootRpc",()->{
                reject(()->call(f.resource,"back",new Class<?>[]{WindowOwnership.class,String.class,String.class,String.class,String.class,String.class},
                    f.window(f.oldExpiry),f.actual.getString("attempt_id"),f.actual.getString("model_run_id"),
                    f.fresh.getString("observation_id"),f.fresh.getString("graph_sha256"),f.fresh.getString("window_set_sha256")));
            });
        }else{
            final long original=(Long)call(GeneralAppObservation.class,"backPreparationDeadline",LONG4,f.start,f.start-15000,f.start+30000,f.start+60000);
            final long readAt=f.oldExpiry-4000;
            final long newExpiry=(Long)call(GeneralAppObservation.class,"finalWindowReadDeadline",new Class<?>[]{boolean.class,long.class,long.class},true,readAt,original);
            test("new_read_preallocates_within_same_original_16s_without_renewing_old_proof",()->{
                check(original==f.start+16000,"fixed original complete capture/action budget");
                check(newExpiry==f.oldExpiry+5500&&newExpiry<=original,"preallocated new read deadline");
                check(newExpiry-f.now==5848,"same observed call duration retains input reserve");
                reject(()->f.prepare(f.window(f.oldExpiry),original));
                check(f.fresh.getJSONObject("window_after").getLong("expires_elapsed_ms")==f.oldExpiry,"saved proof unchanged");
            });
            test("actual_prepare_builds_and_parses_v6_before_claim_or_transport",()->{
                Object prepared=f.prepare(f.window(newExpiry),original);JSONObject request=(JSONObject)get(prepared,"request");
                check(request.getInt("version")==6&&request.getString("op").equals("general_app_back"),"unchanged exact v6 domain");
                check(request.getLong("deadline_elapsed_ms")==newExpiry,"same original capped request");
                check(request.getString("attempt_id").equals(f.actual.getString("attempt_id")),"bound one intended attempt");
                check(request.getString("target_sha256").equals(f.target.sha256),"same complete install");
                check(!((Boolean)get(prepared,"entered")),"prepare has no send entry");
                call(prepared,"requireReady",NONE);check(!((Boolean)get(prepared,"entered")),"readiness is not a send");
            });
            test("normal_window_budget_remains_4000_and_short_totals_cap_back_read",()->{
                for(long left:new long[]{100,1500,3999,4000,8000,16000}){
                    long normal=(Long)call(GeneralAppObservation.class,"finalWindowReadDeadline",new Class<?>[]{boolean.class,long.class,long.class},false,f.now,f.now+left);
                    long back=(Long)call(GeneralAppObservation.class,"finalWindowReadDeadline",new Class<?>[]{boolean.class,long.class,long.class},true,f.now,f.now+left);
                    check(normal==f.now+Math.min(left,4000),"normal cap unchanged");check(back==f.now+Math.min(left,9500),"remaining total cannot extend");
                }
            });
            test("all_original_work_lease_planning_and_clock_bounds_remain",()->{
                check((Long)call(GeneralAppObservation.class,"backPreparationDeadline",LONG4,f.start,f.start-100,f.start+1800,f.start+60000)==f.start+1800,"original work bound");
                check((Long)call(GeneralAppObservation.class,"backPreparationDeadline",LONG4,f.start,f.start-100,f.start+60000,f.start+1800)==f.start+1800,"original lease bound");
                check((Long)call(GeneralAppObservation.class,"backPreparationDeadline",LONG4,f.start,f.start-88000,f.start+60000,f.start+60000)==f.start+2000,"original planning frame bound");
                reject(()->call(GeneralAppObservation.class,"backPreparationDeadline",LONG4,f.start,f.start-90000,f.start+60000,f.start+60000));
                reject(()->call(GeneralAppObservation.class,"backPreparationDeadline",LONG4,f.start,f.start+1,f.start+60000,f.start+60000));
                reject(()->call(GeneralAppObservation.class,"backPreparationDeadline",LONG4,f.start,f.start-100,f.start+1499,f.start+60000));
                reject(()->call(GeneralAppObservation.class,"backPreparationDeadline",LONG4,Long.MAX_VALUE-10,Long.MAX_VALUE-100,Long.MAX_VALUE,Long.MAX_VALUE));
            });
            test("sub_1500ms_proof_or_original_budget_never_produces_prepared_packet",()->{
                reject(()->f.prepare(f.window(f.now+1499),original));reject(()->f.prepare(f.window(newExpiry),f.now+1499));
                reject(()->f.prepare(f.window(f.now-1),original));
                Object atBoundary=f.prepare(f.window(f.now+1500),original);call(atBoundary,"requireReady",NONE);
                check((Long)get(atBoundary,"deadline")==f.now+1500,"original inclusive minimum preserved");
            });
            test("prepared_packet_deadline_is_fixed_as_readiness_ages",()->{
                Object prepared=f.prepare(f.window(newExpiry),original);long fixed=(Long)get(prepared,"deadline");
                clock[0]=fixed-1499;reject(()->call(prepared,"requireReady",NONE));
                check((Long)get(prepared,"deadline")==fixed&&!((Boolean)get(prepared,"entered")),"no renewal or entry");
                clock[0]=f.now-1;reject(()->call(prepared,"requireReady",NONE));clock[0]=f.now;
            });
            test("post_proof_graph_read_consumes_the_same_budget_before_claim",()->{
                clock[0]=f.now+500;
                Object prepared=f.prepare(f.window(newExpiry),original);
                check((Long)get(prepared,"deadline")==newExpiry,"graph read does not move request deadline");
                check(!((Boolean)get(prepared,"entered")),"full graph read remains pre-entry");
                clock[0]=newExpiry-1499;reject(()->f.prepare(f.window(newExpiry),original));clock[0]=f.now;
            });
            test("foreign_display_generation_or_target_is_rejected_before_preparation",()->{
                int display=f.fresh.getInt("display_id");set(f.resource,"display",display+1);reject(()->f.prepare(f.window(newExpiry),original));set(f.resource,"display",display);
                set(f.resource,"generation",UUID.randomUUID().toString());reject(()->f.prepare(f.window(newExpiry),original));set(f.resource,"generation",f.generation);
                ProfileInstallation other=new ExplicitProfileTarget(f.target.profile,f.target.fullUid+1,f.target.packageName,
                    f.target.component,f.target.versionCode,f.target.apkHashes,f.target.signerSha256);
                JSONObject v=f.fresh.getJSONObject("window_after");WindowOwnership wrong=new WindowOwnership(other,f.generation,display,
                    v.getInt("window_id"),v.getInt("task_id"),v.getInt("parent_task_id"),v.getString("task_token_id"),
                    UUID.randomUUID().toString(),other.profile.userId,other.profile.serial,other.fullUid,f.observed,newExpiry);
                reject(()->f.prepare(wrong,original));
            });
            test("closing_or_cancelled_original_resource_is_not_prepared_or_sent",()->{
                Object prepared=f.prepare(f.window(newExpiry),original);
                f.owner.cancelled=true;reject(()->f.prepare(f.window(newExpiry),original));reject(()->call(prepared,"requireReady",NONE));f.owner.cancelled=false;
                set(f.resource,"closing",true);reject(()->f.prepare(f.window(newExpiry),original));reject(()->call(prepared,"requireReady",NONE));set(f.resource,"closing",false);
                check(!((Boolean)get(prepared,"entered")),"no entry while cancelled or closing");
            });
            test("same_thread_and_consumed_packet_checks_are_not_wire_authority",()->{
                Object prepared=f.prepare(f.window(newExpiry),original);AtomicReference<Throwable> refusal=new AtomicReference<>();
                Thread other=new Thread(()->{try{call(prepared,"requireReady",NONE);}catch(Throwable t){refusal.set(t);}});
                other.start();other.join();check(refusal.get() instanceof IllegalStateException,"foreign thread refused");
                check(!((Boolean)get(prepared,"entered")),"foreign thread did not consume");
                // Authored already-entered state only. No send is invoked here.
                set(prepared,"entered",true);reject(()->call(prepared,"requireReady",NONE));
                check((Boolean)get(prepared,"entered"),"consumed state stays monotonic");
            });
            test("malformed_v6_identity_fails_during_packet_preparation",()->{
                String attempt=f.actual.getString("attempt_id");f.actual.put("attempt_id","not-an-attempt");
                reject(()->f.prepare(f.window(newExpiry),original));f.actual.put("attempt_id",attempt);
                String graph=f.fresh.getString("graph_sha256");f.fresh.put("graph_sha256","not-a-graph");
                reject(()->f.prepare(f.window(newExpiry),original));f.fresh.put("graph_sha256",graph);
            });
        }
        test("production_classes_origin_is_the_selected_product_JAR",()->{
            for(Class<?> c:new Class<?>[]{GeneralAppResource.class,GeneralAppObservation.class,WindowOwnership.class,BrokerProtocol.class})
                check(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).equals(product),"no production shadow "+c.getName());
        });
        JSONObject result=new JSONObject().put("schema","hepta.back-preparation-host-fixture.v1").put("passed",true)
            .put("baseline",baseline).put("cases",new JSONArray(names)).put("assertions",assertions).put("product",product.toString())
            .put("actual_notes247_timestamps_and_readonly_install_wire",true).put("resource_state_and_new_proof_are_authored_counterfactual",true)
            .put("no_live_Binder_or_input_authority",true).put("send_invocations",0).put("phone_operations",0)
            .put("model_executions",0).put("business_success_claimed",false);
        Files.write(out,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
