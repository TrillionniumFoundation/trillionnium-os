package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Actual production lifecycle predicates with allocated inert owners.
 * No Handler, Looper, Android service, root checker, model or input is executed. */
public final class CompletedRecovery264LifecycleHostTest {
    private static int assertions;
    private static final JSONArray RESULTS=new JSONArray();
    private static final Object U=unsafe();
    private interface Work{void run()throws Exception;}
    private static Object unsafe(){try{Class<?> c=Class.forName("sun.misc.Unsafe");Field f=c.getDeclaredField("theUnsafe");f.setAccessible(true);return f.get(null);}catch(Exception e){throw new RuntimeException(e);}}
    private static Object allocate(Class<?> type)throws Exception{return U.getClass().getMethod("allocateInstance",Class.class).invoke(U,type);}
    private static Field field(Class<?> c,String name)throws Exception{for(Class<?> k=c;k!=null;k=k.getSuperclass())try{Field f=k.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException e){}throw new NoSuchFieldException(name);}
    private static void set(Object o,String name,Object v)throws Exception{field(o.getClass(),name).set(o,v);}
    private static Object get(Object o,String name)throws Exception{return field(o.getClass(),name).get(o);}
    private static void yes(boolean v,String reason){assertions++;if(!v)throw new AssertionError(reason);}
    private static void one(String name,Work w)throws Exception{w.run();RESULTS.put(new JSONObject().put("name",name).put("passed",true));}
    private static Object call(Object o,String name)throws Exception{Method m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);return m.invoke(o);}
    private static void rejects(String code,Work w)throws Exception{try{w.run();throw new AssertionError("accepted "+code);}catch(InvocationTargetException e){yes(e.getCause() instanceof IllegalStateException,"typed runtime gate");yes(code.equals(e.getCause().getMessage()),"gate code");}}
    private static void source(Class<?> c,Path jar)throws Exception{yes(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar.toRealPath()),"CodeSource "+c.getName());}
    private static final class Owner implements GeneralAppResource.Owner{
        int count;boolean throwsAfter;
        public void requireCurrent(){throw new AssertionError("no current business authorization may be requested");}
        public boolean cancelled(){return true;}
        public void completedBrokerReady(GeneralAppResource r){count++;if(throwsAfter)throw new IllegalStateException("HOST_CALLBACK");}
    }
    private static GeneralAppResource resource(Owner owner)throws Exception{
        GeneralAppResource r=(GeneralAppResource)allocate(GeneralAppResource.class);
        set(r,"owner",owner);set(r,"completionNotified",new AtomicBoolean());return r;
    }
    private static final class RuntimeFixture{
        final LocalProbeApplication app;
        final LocalModelEngine engine;
        final LocalModelEngine.RuntimeGeneration runtime;
        final HeptaAccessibilityService service;
        final GeneralAppSession session;
        final GeneralAppSession.Run run;
        RuntimeFixture()throws Exception{
            app=(LocalProbeApplication)allocate(LocalProbeApplication.class);set(app,"initialized",true);
            engine=(LocalModelEngine)allocate(LocalModelEngine.class);
            runtime=new LocalModelEngine.RuntimeGeneration(LocalRuntimeConfig.defaults(),null,new ModelFileVerifier(),null);
            set(engine,"runtime",runtime);set(app,"model",engine);
            service=(HeptaAccessibilityService)allocate(HeptaAccessibilityService.class);
            field(HeptaAccessibilityService.class,"live").set(null,service);
            session=(GeneralAppSession)allocate(GeneralAppSession.class);set(session,"app",app);
            run=(GeneralAppSession.Run)allocate(GeneralAppSession.Run.class);
            set(run,"session",session);set(run,"runtime",runtime);set(run,"service",service);
            set(run,"completionRetired",true);set(run,"completedDrainReady",true);set(run,"finishedPresentation","Original HOST failure retained");
            set(run,"cancelWorkerQueued",new AtomicBoolean());set(run,"cancelled",new AtomicBoolean());
            GeneralAppSession.DispatchGate dispatch=new GeneralAppSession.DispatchGate();dispatch.stop();set(run,"dispatchGate",dispatch);
            GeneralAppResource r=(GeneralAppResource)allocate(GeneralAppResource.class);set(r,"owner",run);set(run,"resource",r);
            set(session,"completedRun",run);
        }
        void require()throws Exception{call(run,"requireCompletedRecovery");}
    }
    public static void main(String[] args)throws Exception{
        yes(args.length==3,"full jar original journal output");Path jar=Paths.get(args[0]);
        source(GeneralAppSession.class,jar);source(GeneralAppSession.Run.class,jar);source(GeneralAppSession.DispatchGate.class,jar);
        source(GeneralAppResource.class,jar);source(GeneralAppResource.Owner.class,jar);
        source(LocalModelEngine.class,jar);source(LocalModelEngine.RuntimeGeneration.class,jar);source(LocalProbeApplication.class,jar);
        source(HeptaAccessibilityService.class,jar);source(GeneralAppPermissionPreparation.class,jar);
        one("notification_waits_for_both_original_terminal_and_finished_drain",()->{
            Owner o=new Owner();GeneralAppResource r=resource(o);call(r,"notifyCompletedBroker");yes(o.count==0,"no originals");
            set(r,"taskTerminalPublished",true);call(r,"notifyCompletedBroker");yes(o.count==0,"drain not done");
            set(r,"drainFinalized",true);call(r,"notifyCompletedBroker");yes(o.count==1,"both published");
            call(r,"notifyCompletedBroker");yes(o.count==1,"one notification");
        });
        one("late_terminal_after_drain_notifies_once",()->{
            Owner o=new Owner();GeneralAppResource r=resource(o);set(r,"drainFinalized",true);call(r,"notifyCompletedBroker");yes(o.count==0,"terminal missing");
            set(r,"taskTerminalPublished",true);call(r,"notifyCompletedBroker");call(r,"notifyCompletedBroker");yes(o.count==1,"one late callback");
        });
        one("known_old_terminal_never_requests_second_recovery",()->{
            Owner o=new Owner();GeneralAppResource r=resource(o);set(r,"drainFinalized",true);set(r,"taskTerminalPublished",true);set(r,"taskTerminalKnown",true);
            call(r,"notifyCompletedBroker");yes(o.count==0,"already known");
        });
        one("notification_failure_cannot_replace_original_business_error_or_retry",()->{
            Owner o=new Owner();o.throwsAfter=true;GeneralAppResource r=resource(o);set(r,"drainFinalized",true);set(r,"taskTerminalPublished",true);
            set(r,"state","CLEANUP_UNKNOWN");call(r,"notifyCompletedBroker");call(r,"notifyCompletedBroker");
            yes(o.count==1,"callback not repeated");yes("CLEANUP_UNKNOWN".equals(r.state),"historical state unchanged");
        });
        one("stopped_dispatch_with_pending_claim_is_not_retired_drained",()->{
            GeneralAppSession.DispatchGate g=new GeneralAppSession.DispatchGate();yes(!g.retiredAndDrained(),"running");
            GeneralAppSession.DispatchClaim claim=g.claim("32345678-1234-1234-1234-123456789abc");
            g.stop();yes(!g.retiredAndDrained(),"pre-stop original claim in flight");
            yes(claim.invoke(()->true),"inert HOST return preserved");yes(g.retiredAndDrained(),"returned claim drained");
            yes(g.claim("42345678-1234-1234-1234-123456789abc")==null,"no new post-stop claim");
        });
        Object oldLive=field(HeptaAccessibilityService.class,"live").get(null);
        try{
            one("actual_completed_Run_predicates_accept_only_same_retired_runtime",()->{
                RuntimeFixture f=new RuntimeFixture();f.require();yes(f.engine.runtimeGeneration()==f.runtime,"identity unchanged");
            });
            for(final String name:new String[]{"completionRetired","completedDrainReady"}){
                one("unfinished_"+name+"_refused",()->{RuntimeFixture f=new RuntimeFixture();set(f.run,name,false);
                    rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            }
            one("wrong_finished_Run_refused",()->{RuntimeFixture f=new RuntimeFixture();set(f.session,"completedRun",null);
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            one("missing_original_terminal_presentation_refused",()->{RuntimeFixture f=new RuntimeFixture();set(f.run,"finishedPresentation",null);
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            one("wrong_resource_owner_refused",()->{RuntimeFixture f=new RuntimeFixture();set(f.run.resource,"owner",new Owner());
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            one("queued_cancel_worker_not_drained_refused",()->{RuntimeFixture f=new RuntimeFixture();set(f.run,"cancelWorkerQueued",new AtomicBoolean(true));
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            one("failed_cancel_worker_refused",()->{RuntimeFixture f=new RuntimeFixture();set(f.run,"cancelWorkerFailed",true);
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            one("model_call_inflight_refused",()->{RuntimeFixture f=new RuntimeFixture();set(f.run,"inModelCall",true);
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            one("runtime_replaced_refused",()->{RuntimeFixture f=new RuntimeFixture();set(f.engine,"runtime",
                new LocalModelEngine.RuntimeGeneration(LocalRuntimeConfig.defaults(),null,new ModelFileVerifier(),null));
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            one("service_replaced_refused",()->{RuntimeFixture f=new RuntimeFixture();field(HeptaAccessibilityService.class,"live").set(null,null);
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
            one("permission_worker_not_drained_refused",()->{RuntimeFixture f=new RuntimeFixture();
                GeneralAppPermissionPreparation p=(GeneralAppPermissionPreparation)allocate(GeneralAppPermissionPreparation.class);
                set(p,"workerAdmitted",true);set(p,"workerDrained",false);set(f.run,"permissionPreparation",p);
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);set(p,"workerDrained",true);f.require();yes(true,"same permission worker drained");
            });
            one("unreturned_original_action_claim_refused",()->{RuntimeFixture f=new RuntimeFixture();GeneralAppSession.DispatchGate g=new GeneralAppSession.DispatchGate();
                g.claim("52345678-1234-1234-1234-123456789abc");g.stop();set(f.run,"dispatchGate",g);
                rejects("GENERAL_COMPLETED_RUN_NOT_RETIRED",f::require);});
        }finally{field(HeptaAccessibilityService.class,"live").set(null,oldLive);}
        JSONObject out=new JSONObject().put("schema","hepta.completed-recovery264.lifecycle-full-jar-host.v1").put("passed",true)
            .put("full_product_jar",jar.toString()).put("case_count",RESULTS.length()).put("assertions",assertions).put("results",RESULTS)
            .put("production_methods_executed",new JSONArray().put("GeneralAppResource.notifyCompletedBroker")
                .put("GeneralAppSession.DispatchGate.retiredAndDrained").put("GeneralAppSession.Run.requireCompletedRecovery"))
            .put("allocated_inert_owners",true).put("Android_classes_shadowed",false).put("production_classes_shadowed",false)
            .put("main_Looper_admission_executed",false).put("model_executor_reservation_executed",false).put("Android_process_or_census_executed",false)
            .put("phone_operations",0).put("model_executed",false).put("device_input_executed",false).put("lease_retired",false);
        Files.write(Paths.get(args[2]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(out);
    }
}
