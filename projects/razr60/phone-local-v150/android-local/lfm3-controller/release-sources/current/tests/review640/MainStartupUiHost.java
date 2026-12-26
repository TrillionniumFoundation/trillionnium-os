package org.trillionnium.hepta.local;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/** Synthetic state transitions through the actual compiled MainActivity helpers.
 * No Activity, Android event, su process, App task, display or phone is simulated
 * as an accepted device result. The original full App JAR provides dependencies.
 */
public final class MainStartupUiHost {
    interface Test {void run() throws Exception;}
    private static int checks;
    private static final List<JSONObject> cases=new ArrayList<>();
    static void need(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static void test(String name,Test work)throws Exception{
        int before=checks;work.run();cases.add(new JSONObject().put("name",name).put("passed",true).put("checks",checks-before));
    }
    static void refused(Test work)throws Exception{
        boolean blocked=false;try{work.run();}catch(IllegalStateException expected){blocked=true;}
        need(blocked,"operation must refuse");
    }
    static String origin(Class<?> type)throws Exception{
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();
    }
    static MainActivity.GeneralCatalogueReads.Result<String> complete(MainActivity.GeneralCatalogueReads reads,
            MainActivity.GeneralCatalogueReads.Operation op){return reads.execute(op,()->"catalogue");}
    static String scope(QualificationScope.Launch launch,MainActivity.QualificationScopePresence p){
        return MainActivity.qualificationScopeStartIssue(null,launch,"synthetic owner",p);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("production classes, original App JAR, output");
        final String production=Path.of(args[0]).toRealPath().toString();
        final String baseline=Path.of(args[1]).toRealPath().toString();
        test("actual_compiled_main_family",()->{
            need(origin(MainActivity.class).equals(production),"Main must be candidate production");
            need(origin(MainActivity.GeneralCatalogueReads.class).equals(production),"actual slot class");
            need(origin(MainActivity.GeneralCatalogueReads.Operation.class).equals(production),"actual operation class");
            need(origin(MainActivity.GeneralCatalogueReads.Result.class).equals(production),"actual outcome class");
            need(origin(QualificationScope.class).equals(baseline),"original scope production dependency");
        });
        test("background_control_inherits_actual_main_chain",()->{
            need(origin(BackgroundControlActivity.class).equals(baseline),"unchanged actual background entry");
            need(BackgroundControlActivity.class.getSuperclass()==MainActivity.class,"same Main superclass");
            for(java.lang.reflect.Method method:BackgroundControlActivity.class.getDeclaredMethods()){
                String n=method.getName();
                need(!n.equals("chooseGeneralInstalledApp")&&!n.equals("resolveGeneralSelection")
                        &&!n.equals("onStop")&&!n.equals("onResume"),"background does not replace lifecycle/read chain");
            }
        });
        test("idle_then_one_queued_read",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();need(!r.busy(),"initial idle");
            MainActivity.GeneralCatalogueReads.Operation a=r.begin(1);need(r.busy(),"read owns slot");
            need(a.uiEpoch==1,"presentation epoch captured");need(!r.releaseCompleted(a),"queued is not finished");
            refused(()->r.begin(2));need(r.busy(),"second catalogue forbidden");
        });
        test("successful_read_releases_once",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(1);
            var result=complete(r,a);need(result.failure==null&&result.value.equals("catalogue"),"original value");
            need(r.busy(),"completion awaits exact release");need(r.releaseCompleted(a),"one release");
            need(!r.busy(),"idle after release");need(!r.releaseCompleted(a),"duplicate callback denied");
        });
        test("pause_resume_before_worker_finishes_cannot_release",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(10);
            CountDownLatch entered=new CountDownLatch(1),finish=new CountDownLatch(1);
            AtomicReference<Throwable> failed=new AtomicReference<>();
            Thread t=new Thread(()->{try{r.execute(a,()->{entered.countDown();
                if(!finish.await(5,TimeUnit.SECONDS))throw new IOException("test latch timeout");return "done";});
                }catch(Throwable error){failed.set(error);}},"synthetic-catalogue-worker");
            t.start();need(entered.await(5,TimeUnit.SECONDS),"real worker entered");
            try{
                need(r.completedWithoutCurrentResult(11)==null,"detach/resume is not completion");
                need(!r.releaseCompleted(a),"running worker cannot release");
                need(!r.startFailed(a),"running worker is not failed launch");
                refused(()->r.begin(11));need(r.busy(),"no concurrent installation-identity read");
            }finally{finish.countDown();t.join(5000);}
            need(!t.isAlive()&&failed.get()==null,"worker truly returned");
            need(r.completedWithoutCurrentResult(11)==a,"resume observes original completed read");
            need(r.releaseCompleted(a)&&!r.busy(),"completed old UI read can retire");
        });
        test("complete_while_detached_resume_before_callback",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(21);complete(r,a);
            need(r.completedWithoutCurrentResult(22)==a,"stale presentation completed");
            need(r.releaseCompleted(a),"resume retires exact original");var b=r.begin(22);
            need(!r.releaseCompleted(a),"late old callback cannot release newer read");need(r.busy(),"new read remains busy");
            need(r.completedWithoutCurrentResult(23)==null,"new read not finished");
            complete(r,b);need(r.releaseCompleted(b),"new callback releases only itself");
        });
        test("same_epoch_does_not_substitute_identity",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(31);complete(r,a);
            need(r.releaseCompleted(a),"old completed");var b=r.begin(31);
            need(!r.releaseCompleted(a),"equal epochs cannot grant ownership");
            need(!r.startFailed(a),"old start failure cannot alter new read");need(r.busy(),"new owner preserved");
            complete(r,b);need(r.releaseCompleted(b),"exact new owner completes");
        });
        test("old_execute_never_runs_new_work",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(40);complete(r,a);r.releaseCompleted(a);
            var b=r.begin(41);AtomicInteger called=new AtomicInteger();
            refused(()->r.execute(a,()->{called.incrementAndGet();return "wrong";}));
            need(called.get()==0&&r.busy(),"old operation denied before callable");
            complete(r,b);need(r.releaseCompleted(b),"new unaffected");
        });
        test("foreign_slot_cannot_release_or_execute",()->{
            MainActivity.GeneralCatalogueReads x=new MainActivity.GeneralCatalogueReads(),y=new MainActivity.GeneralCatalogueReads();
            var a=x.begin(1);var b=y.begin(1);complete(x,a);
            need(!y.releaseCompleted(a),"foreign completed owner denied");need(!y.startFailed(a),"foreign launch failure denied");
            refused(()->y.execute(a,()->"foreign"));need(y.busy(),"local read stays owned");
            complete(y,b);need(y.releaseCompleted(b)&&x.releaseCompleted(a),"separate original owners");
        });
        test("checked_exception_completes_without_success",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(1);
            IOException expected=new IOException("synthetic read failure");var result=r.execute(a,()->{throw expected;});
            need(result.value==null&&result.failure==expected,"original failure retained");
            need(r.completedWithoutCurrentResult(2)==a,"exception is finished, not success");
            need(r.releaseCompleted(a)&&!r.busy(),"UI busy can retire failed read");
        });
        test("runtime_exception_completes_without_success",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(1);
            IllegalArgumentException expected=new IllegalArgumentException("synthetic malformed catalogue");
            var result=r.execute(a,()->{throw expected;});need(result.failure==expected&&result.value==null,"failure exact");
            need(r.releaseCompleted(a),"failed call truly returned");
        });
        test("fatal_error_propagates_but_finally_records_return",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(1);
            AssertionError expected=new AssertionError("synthetic fatal read");boolean propagated=false;
            try{r.execute(a,()->{throw expected;});}catch(AssertionError error){propagated=error==expected;}
            need(propagated,"no fabricated successful result");need(r.completedWithoutCurrentResult(2)==a,"finally ran");
            need(r.releaseCompleted(a),"only after call exited");
        });
        test("same_epoch_fatal_worker_notifies_and_rethrows",()->{
            var r=new MainActivity.GeneralCatalogueReads();var a=r.begin(7);AtomicInteger notices=new AtomicInteger();
            AssertionError expected=new AssertionError("synthetic fatal worker");boolean propagated=false;
            try{r.runWorker(a,()->r.execute(a,()->{throw expected;}),()->{
                need(r.presentationFailed(a),"notification only after real read failure");notices.incrementAndGet();
            });}catch(AssertionError failure){propagated=failure==expected;}
            need(propagated&&notices.get()==1,"original Error still propagates exactly once");
            need(r.completedWithoutCurrentResult(7)==a,"same epoch failure is resumable");
            need(r.releaseCompleted(a)&&!r.busy(),"terminal failure retires without a selection");
        });
        test("failed_ui_post_preserves_original_error_and_resume_state",()->{
            var r=new MainActivity.GeneralCatalogueReads();var a=r.begin(8);
            AssertionError error=new AssertionError("original Error");boolean propagated=false;
            try{r.runWorker(a,()->r.execute(a,()->{throw error;}),()->{throw new IllegalStateException("UI post unavailable");});}
            catch(AssertionError failure){propagated=failure==error;}
            need(propagated,"notification failure cannot convert or suppress original Error");
            need(r.presentationFailed(a)&&r.completedWithoutCurrentResult(8)==a,"same epoch resume after missed callback");
            need(r.releaseCompleted(a),"terminal read no longer holds loading");
        });
        test("old_failure_callback_cannot_release_new_operation",()->{
            var r=new MainActivity.GeneralCatalogueReads();var a=r.begin(9);AtomicReference<Runnable> late=new AtomicReference<>();
            try{r.runWorker(a,()->r.execute(a,()->{throw new AssertionError("old");}),()->late.set(()->{
                need(!r.presentationFailed(a),"old failure has no current authority");
                need(!r.releaseCompleted(a),"old callback cannot unlock new read");
            }));}catch(AssertionError expected){}
            need(r.releaseCompleted(a),"resume retires failed old read");var b=r.begin(9);late.get().run();
            need(r.busy()&&r.completedWithoutCurrentResult(9)==null,"new same-epoch read remains in flight");
            complete(r,b);need(r.releaseCompleted(b),"only new exact owner releases");
        });
        test("normal_worker_does_not_emit_failure_or_discard_current_result",()->{
            var r=new MainActivity.GeneralCatalogueReads();var a=r.begin(10);AtomicInteger notices=new AtomicInteger();
            r.runWorker(a,()->complete(r,a),notices::incrementAndGet);
            need(notices.get()==0&&!r.presentationFailed(a),"success has no failure callback");
            need(r.completedWithoutCurrentResult(10)==null,"normal result awaits its original callback");
            need(r.releaseCompleted(a),"normal exact callback releases");
        });
        test("worker_failure_before_read_never_claims_a_successful_read",()->{
            var r=new MainActivity.GeneralCatalogueReads();var a=r.begin(11);AtomicInteger notices=new AtomicInteger();
            IllegalStateException expected=new IllegalStateException("synthetic pre-read failure");boolean propagated=false;
            try{r.runWorker(a,()->{throw expected;},notices::incrementAndGet);}catch(IllegalStateException failure){propagated=failure==expected;}
            need(propagated&&notices.get()==1,"queued failure propagated and notified");
            need(r.presentationFailed(a)&&r.completedWithoutCurrentResult(11)==a,"no-result terminal state");
            need(r.releaseCompleted(a),"no running callable misrepresented");
        });
        test("thread_start_failure_retires_queued_only",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(1);
            need(r.startFailed(a),"not-started outcome");need(!r.startFailed(a),"no duplicate outcome");
            need(r.releaseCompleted(a)&&!r.busy(),"queued failure retired");
        });
        test("duplicate_read_execution_is_refused",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(1);AtomicInteger calls=new AtomicInteger();
            r.execute(a,()->calls.incrementAndGet());refused(()->r.execute(a,()->calls.incrementAndGet()));
            need(calls.get()==1,"call exactly once");need(r.releaseCompleted(a),"original retained");
        });
        test("catalogue_then_identity_are_serial",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var catalogue=r.begin(1);complete(r,catalogue);
            refused(()->r.begin(1));need(r.releaseCompleted(catalogue),"catalogue presentation retired first");
            var identity=r.begin(1);need(identity!=catalogue&&r.busy(),"new exact operation");
            need(!r.releaseCompleted(catalogue),"old catalogue callback cannot unlock identity read");
            complete(r,identity);need(r.releaseCompleted(identity),"identity complete");
        });
        test("current_epoch_completion_waits_for_original_callback",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();var a=r.begin(9);complete(r,a);
            need(r.completedWithoutCurrentResult(9)==null,"resume does not discard current UI result");
            need(r.busy()&&r.releaseCompleted(a),"original callback still owns result");
        });
        test("null_or_unstarted_release_has_no_authority",()->{
            MainActivity.GeneralCatalogueReads r=new MainActivity.GeneralCatalogueReads();need(!r.releaseCompleted(null),"null no release");
            need(!r.startFailed(null),"null no outcome");var a=r.begin(1);
            need(!r.releaseCompleted(a),"unstarted not complete");refused(()->r.execute(a,null));need(r.busy(),"invalid call retains original");
        });
        test("normal_scope_absent",()->{
            AtomicInteger reads=new AtomicInteger();String value=scope(QualificationScope.Launch.normal(),()->{reads.incrementAndGet();return false;});
            need(value==null&&reads.get()==1,"fresh exact absence permits original readiness only");
        });
        test("scope_exists_always_blocks_no_expiry_override",()->{
            AtomicInteger reads=new AtomicInteger();String value=scope(QualificationScope.Launch.normal(),()->{reads.incrementAndGet();return true;});
            need(value!=null&&value.contains("qualification-scope.json"),"scope-specific explanation");
            need(value.contains("不会删除")&&reads.get()==1,"read only, no cleanup permission");
        });
        test("scope_io_failure_is_not_absence",()->{
            String value=scope(QualificationScope.Launch.normal(),()->{throw new IOException("synthetic read failure");});
            need(value!=null&&value.contains("无法只读核验"),"unknown scope blocks");
        });
        test("scope_security_failure_is_not_absence",()->{
            String value=scope(QualificationScope.Launch.normal(),()->{throw new SecurityException("synthetic denied");});
            need(value!=null&&value.contains("保持不变"),"denial preserves scope");
        });
        test("invalid_scope_binding_does_not_probe_file",()->{
            AtomicInteger reads=new AtomicInteger();String value=MainActivity.qualificationScopeStartIssue("synthetic binding error",
                    QualificationScope.Launch.normal(),"synthetic owner",()->{reads.incrementAndGet();return false;});
            need(value!=null&&reads.get()==0,"binding failure remains authoritative");
        });
        test("bound_prefill_is_not_normal_scope",()->{
            var launch=QualificationScope.Launch.prefill("synthetic owner","a".repeat(64));AtomicInteger reads=new AtomicInteger();
            String value=scope(launch,()->{reads.incrementAndGet();return false;});
            need(value!=null&&value.contains("仍绑定")&&reads.get()==0,"bound prefill rejected first");
            need(!launch.consumed&&launch.claim("synthetic owner").equals("a".repeat(64)),"sample does not consume claim");
        });
        test("edited_prefill_stays_rejected",()->{
            var launch=QualificationScope.Launch.prefill("different synthetic owner","b".repeat(64));
            need(scope(launch,()->false)!=null,"original owner hash mismatch retained");
        });
        test("consumed_prefill_stays_rejected",()->{
            var launch=QualificationScope.Launch.prefill("synthetic owner","c".repeat(64)).accepted();
            need(scope(launch,()->false)!=null&&launch.consumed,"no replay or reset");
        });
        test("missing_scope_probe_fails_closed",()->{
            need(scope(QualificationScope.Launch.normal(),null)!=null,"missing read source unknown");
            need(scope(null,()->false)!=null,"missing launch unknown");
        });
        test("scope_readiness_is_fresh_not_latched",()->{
            AtomicInteger reads=new AtomicInteger();MainActivity.QualificationScopePresence p=()->reads.incrementAndGet()==1;
            need(scope(QualificationScope.Launch.normal(),p)!=null,"first existing");
            need(scope(QualificationScope.Launch.normal(),p)==null&&reads.get()==2,"second actual absence sampled");
        });
        JSONObject result=new JSONObject().put("schema","hepta.main-startup-ui-focused-host.v1").put("passed",true)
                .put("case_count",cases.size()).put("checks",checks).put("cases",new JSONArray(cases))
                .put("candidate_main_classes",production).put("original_full_app_jar",baseline)
                .put("production_overlay",!production.equals(baseline)).put("full_application_classpath",production.equals(baseline))
                .put("production_stubs",false).put("phone_operations",0)
                .put("android_lifecycle_executed",false).put("su_or_catalogue_process_executed",false)
                .put("scope","Actual compiled Main helpers with synthetic callables/epochs. UI lifecycle wiring reviewed separately; no device PASS.");
        Files.writeString(Path.of(args[2]),result.toString(2)+"\n",StandardCharsets.UTF_8);
        System.out.println("PASS "+cases.size()+" cases / "+checks+" checks");
    }
}
