package org.trillionnium.hepta.local;

import android.content.Context;
import android.os.Looper;
import android.os.SystemClock;
import android.system.Os;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.trillionnium.hepta.background.PublicPermissionControllerUi;

/** App-owned, read-only qualification. It never installs a runtime configuration,
 * dispatches output, launches an app or claims a business result. */
final class GuiOwlModelOnlySession {
    static final String PENDING="gui-owl-model-only-pending.json";
    static final String OWNER="请描述当前Hepta后台控制页截图中可见的标题和主要控件。仅允许等待。";
    private static final String SYSTEM="You are a local screenshot observer. Describe only visible content in the supplied image. "
            +"Do not propose or perform actions. Return only a JSON object with one string field, description. Use at most 40 Chinese characters.";
    private static final ThreadLocal<Permit> MODEL_CALL=new ThreadLocal<>();
    private final LocalProbeApplication app;
    private final LocalModelEngine engine;
    private volatile Run active;
    private volatile String presentation="尚未运行；普通任务未开放此模型。";
    GuiOwlModelOnlySession(LocalProbeApplication app,LocalModelEngine engine){this.app=app;this.engine=engine;}
    static boolean blocksWork(Context context){
        try{return MobiMindPrivateFiles.exists(new File(RuntimeConfigTransaction.contextFiles(context),PENDING));}
        catch(Exception unknown){return true;}
    }
    static boolean modelCallAllowed(Context context){
        Permit permit=MODEL_CALL.get();
        try{return permit!=null&&permit.run.session.app==context.getApplicationContext()&&permit.callMayReserve();}
        catch(RuntimeException expired){return false;}
    }
    boolean isBusy(){Run r=active;return r!=null&&r.active;}
    boolean isBlocked(){return !isBusy()&&blocksWork(app);}
    String presentation(){return presentation;}

    void startFromOwnerButton(BackgroundControlActivity activity,Runnable finished)throws Exception{
        need(Looper.myLooper()==Looper.getMainLooper(),"model-only owner button must run on main");
        app.requireGuiOwlModelOnlyIdle();
        need(active==null&&!blocksWork(app),"prior model-only qualification has not retired");
        GuiOwlModelOnlyContract.requirePinnedQualificationProfile(ModelProfile.GUI_OWL_2B_Q8);
        Run run=new Run(this,activity,finished);
        // Both the real activity and actual accessibility window are checked before
        // committing the model-only marker. No ordinary task is borrowed.
        GuiOwlOwnedControlFrame.observe(run);
        File root=MobiMindPrivateFiles.directory(new File(run.files,"gui-owl-model-only"),false);
        MobiMindPrivateFiles.directory(run.directory,true);
        Map<String,Object> request=run.base("hepta.gui-owl-model-only-request.v2");
        request.put("owner",OWNER);request.put("owner_sha256",run.ownerSha);
        request.put("controller",run.controller.wire());request.put("cycle_task_ids",Arrays.asList(run.tasks));
        request.put("runtime_generation",run.runtime.id);request.put("runtime_config_exists",run.runtimeFile.exists);
        request.put("runtime_config_sha256",run.runtimeFile.sha());request.put("memory_budget",GuiOwlModelOnlyContract.memoryBudget());
        request.put("requested_cold_cycles",GuiOwlModelOnlyContract.COLD_CYCLES);
        request.put("requested_rounds_per_cycle",GuiOwlModelOnlyContract.ROUNDS_PER_CYCLE);
        request.put("original_deadline_elapsed_ms",run.deadline);
        write(new File(run.directory,"REQUEST.json"),request);
        run.pendingBytes=encode(request);MobiMindPrivateFiles.writeNew(new File(run.files,PENDING),run.pendingBytes);
        run.requirePending();active=run;presentation="GUI-Owl2B 8192只读资格运行中；模型输出不会执行。";
        try{new Thread(()->execute(run),"hepta-guiowl-model-only-"+run.id.substring(0,8)).start();}
        catch(RuntimeException launchUnknown){run.active=false;presentation="资格协调线程未启动；保留待清理记录。";throw launchUnknown;}
    }
    void stopFromOwner(BackgroundControlActivity activity){
        Run run=active;if(run==null||run.activity!=activity)return;
        run.cancelled=true;VlmInferenceAdapter inference=run.inference;
        if(inference!=null&&run.cancelIssued.compareAndSet(false,true))inference.cancelTask();
    }
    void ownerDetached(MainActivity activity){Run run=active;if(run!=null&&run.activity==activity)stopFromOwner(run.activity);}

    private void execute(Run run){
        boolean cleanupKnown=true;String failure=null;int accepted=0;
        List<Map<String,Object>> cycles=new ArrayList<>();
        try{
            for(int cycle=0;cycle<run.tasks.length;cycle++){
                run.requireAlive();run.requirePending();
                need(SystemClock.elapsedRealtime()+GuiOwlModelOnlyContract.REQUEST_MILLIS
                        +GuiOwlModelOnlyContract.CLEANUP_RESERVE_MILLIS<run.deadline,"original qualification budget has no room for another cold cycle");
                Permit permit=new Permit(run,run.tasks[cycle]);run.permit=permit;
                VlmInferenceAdapter inference=null;LocalInference.TaskCleanup cleanup=null;
                Map<String,Object> cycleResult=new LinkedHashMap<>();List<Map<String,Object>> rounds=new ArrayList<>();
                cycleResult.put("cycle",cycle+1);cycleResult.put("task_id",permit.taskId);cycleResult.put("rounds",rounds);
                cycles.add(cycleResult);
                try{
                    inference=new VlmInferenceAdapter(app,engine,true,permit);run.inference=inference;
                    GuiOwlModelOnlyContract.requireNoDispatch(inference.configuration(),inference);
                    MODEL_CALL.set(permit);
                    try{inference.beginTask(permit.taskId);}finally{MODEL_CALL.remove();}
                    for(int index=0;index<GuiOwlModelOnlyContract.ROUNDS_PER_CYCLE;index++){
                        run.requireAlive();permit.requireConfiguration(inference.configuration(),engine);
                        need(SystemClock.elapsedRealtime()+GuiOwlModelOnlyContract.REQUEST_MILLIS
                                +GuiOwlModelOnlyContract.CLEANUP_RESERVE_MILLIS<run.deadline,"original qualification budget exhausted");
                        GuiOwlOwnedControlFrame capture=GuiOwlOwnedControlFrame.capture(permit);
                        permit.bindCapture(capture);DecisionGrammar grammar=DecisionGrammar.createGuiOwlModelOnly(permit,capture.frame);
                        final VlmInferenceAdapter selected=inference;final CountDownLatch completed=new CountDownLatch(1);
                        final Map<String,Object> measured=new LinkedHashMap<>();final String[] error={null};
                        long started=SystemClock.elapsedRealtime();
                        selected.generateObserved("请简短描述当前截图中可见的标题和主要控件。",SYSTEM,capture.frame,grammar,
                                GuiOwlModelOnlyContract.MAX_OUTPUT_TOKENS,GuiOwlModelOnlyContract.REQUEST_MILLIS,new LocalInference.Callback(){
                            public void onSuccess(String raw,String requestId){
                                try{
                                    Map<String,Object> receipt=selected.modelOnlyAcceptedReceipt(permit,requestId);
                                    Map<String,Object> answer=VlmResultContract.jsonObject(raw.getBytes(StandardCharsets.UTF_8));
                                    need(answer.keySet().equals(Collections.singleton("description"))
                                            &&answer.get("description") instanceof String
                                            &&((String)answer.get("description")).length()>0,"model-only output schema differs");
                                    measured.putAll(receipt);measured.put("raw_response",raw);
                                    measured.put("observation",capture.evidence);measured.put("description_quality_verified",false);
                                }catch(Exception invalid){error[0]=message(invalid);}finally{completed.countDown();}
                            }
                            public void onFailure(String why,boolean known){error[0]=why;completed.countDown();}
                        });
                        long waitDeadline=started+GuiOwlModelOnlyContract.REQUEST_MILLIS+selected.requestCompletionGraceMillis()+1000;
                        while(!completed.await(100,TimeUnit.MILLISECONDS)){
                            if(run.cancelled||SystemClock.elapsedRealtime()>=waitDeadline){
                                if(run.cancelIssued.compareAndSet(false,true))selected.cancelTask();
                                throw new IllegalStateException("original model-only request cancelled or callback deadline reached");
                            }
                        }
                        if(error[0]!=null)throw new IllegalStateException(error[0]);
                        measured.put("measured_request_wall_millis",SystemClock.elapsedRealtime()-started);
                        measured.put("request_kind",index==0?"cold_worker_first_request":"same_original_worker_warm_request");
                        measured.put("qualification_cycle",cycle+1);measured.put("round",index+1);
                        measured.put("phase_timings_source","original worker stderr HEPTA_VLM_STAGE lines; separate from output acceptance");
                        addMemorySummary(measured);
                        write(new File(run.directory,"cycle-"+(cycle+1)+"-round-"+(index+1)+".json"),measured);
                        rounds.add(measured);accepted++;
                    }
                }finally{
                    // Always close the original adapter/task, even if beginTask failed
                    // after it reserved the shared process slot. No generic no-worker
                    // value is substituted for an adapter's actual cleanup receipt.
                    boolean priorCleanupKnown=cleanupKnown;cleanupKnown=false;
                    cleanup=inference==null?LocalInference.TaskCleanup.noWorker(permit.taskId):inference.endTask(permit.taskId);
                    cleanup=LocalInference.TaskCleanup.requireTask(permit.taskId,cleanup);
                    cycleResult.put("model_cleanup",cleanupEvidence(cleanup));
                    cleanupKnown=priorCleanupKnown&&cleanup.cleanupKnown;
                    write(new File(run.directory,"cycle-"+(cycle+1)+"-cleanup.json"),cycleResult);
                    permit.closed=true;permit.gate.retire();
                    if(cleanupKnown){run.inference=null;run.permit=null;run.cancelIssued.set(false);}
                }
                need(cleanupKnown,"model-only original task cleanup unknown");
                need(cleanup.receiptValid,"model-only original task receipt not accepted");
            }
        }catch(Throwable error){failure=message(error);}
        finally{
            MODEL_CALL.remove();
            try{
                boolean capturesDrained=run.capture==null||run.capture.drained();
                run.runtimeFile.unchanged();need(engine.runtimeGeneration()==run.runtime,"runtime generation changed during model-only qualification");
                run.requirePending();cleanupKnown&=capturesDrained;
                Map<String,Object> result=run.base(GuiOwlModelOnlyContract.SCHEMA);
                result.put("accepted_requests",accepted);result.put("cycles",cycles);result.put("error",failure);
                result.put("cancelled",run.cancelled);result.put("capture_callbacks_drained",capturesDrained);
                result.put("model_cleanup_known",cleanupKnown);result.put("runtime_config_unchanged",true);
                result.put("runtime_config_sha256",run.runtimeFile.sha());result.put("finished_elapsed_ms",SystemClock.elapsedRealtime());
                result.put("model_only_sequence_completed",failure==null&&!run.cancelled&&cleanupKnown
                        &&accepted==GuiOwlModelOnlyContract.COLD_CYCLES*GuiOwlModelOnlyContract.ROUNDS_PER_CYCLE);
                result.put("ordinary_profile_runtime_admission_available",ModelProfile.GUI_OWL_2B_Q8.runtimeAdmissionAvailable);
                result.put("all_app_tests_passed",false);result.put("total_cpu_npu_gpu_memory_peak_measured",false);
                write(new File(run.directory,"RESULT.json"),result);
                if(cleanupKnown){
                    MobiMindPrivateFiles.writeNew(new File(run.directory,"FINAL-PENDING.json"),run.pendingBytes);
                    run.requirePending();MobiMindPrivateFiles.syncDirectory(run.directory);
                    Os.remove(new File(run.files,PENDING).getPath());MobiMindPrivateFiles.syncDirectory(run.files);
                    active=null;
                }
                presentation=(cleanupKnown?"只读资格已收尾；":"只读资格清理未确认；")+"已接受 "+accepted+"/6 轮。"
                        +(failure==null?"普通任务未开放此模型。":failure);
            }catch(Throwable receiptFailure){presentation="只读资格回执或清理未确认；保留原记录："+message(receiptFailure);}
            run.active=false;
            if(run.finished!=null)run.activity.runOnUiThread(run.finished);
        }
    }
    @SuppressWarnings("unchecked") private static void addMemorySummary(Map<String,Object> measured){
        GuiOwlModelOnlyContract.MemorySummary summary=new GuiOwlModelOnlyContract.MemorySummary();
        Object receipt=measured.get("native_receipt");
        if(receipt instanceof Map){Object rows=((Map<?,?>)receipt).get("memory_samples");
            if(rows instanceof List)for(Object row:(List<?>)rows)if(row instanceof Map)summary.add((Map<String,?>)row);}
        measured.put("memory_measurements",summary.evidence());
    }
    private static Map<String,Object> cleanupEvidence(LocalInference.TaskCleanup c){
        Map<String,Object> out=new LinkedHashMap<>();out.put("task_id",c.taskId);out.put("cleanup_known",c.cleanupKnown);
        out.put("process_started",c.processStarted);out.put("process_exit_observed",c.processExitObserved);
        out.put("exit_code",c.exitCode);out.put("generation",c.generation);out.put("receipt_valid",c.receiptValid);
        out.put("receipt_sha256",c.receiptSha256);return out;
    }
    static final class Run {
        final GuiOwlModelOnlySession session;final BackgroundControlActivity activity;final Runnable finished;
        final String id=id(),ownerSha=MobiMindContract.sha(OWNER.getBytes(StandardCharsets.UTF_8));
        final String[] tasks={id(),id()};final long started=SystemClock.elapsedRealtime(),deadline=started+650000L;
        final File files,directory;final LocalModelEngine.RuntimeGeneration runtime;
        final RuntimeConfigTransaction.Snapshot runtimeFile;final PublicPermissionControllerUi.Locator controller;
        final HeptaAccessibilityService service;final AtomicBoolean cancelIssued=new AtomicBoolean();
        volatile boolean active=true,cancelled;volatile Permit permit;volatile VlmInferenceAdapter inference;
        volatile GeneralAppVisualCapture.Pending capture;byte[] pendingBytes;
        Run(GuiOwlModelOnlySession session,BackgroundControlActivity activity,Runnable finished)throws Exception{
            need(activity!=null&&activity.getClass()==BackgroundControlActivity.class,"actual background control activity required");
            this.session=session;this.activity=activity;this.finished=finished;files=RuntimeConfigTransaction.contextFiles(session.app);
            directory=new File(new File(files,"gui-owl-model-only"),id);runtime=session.engine.runtimeGeneration();
            runtimeFile=RuntimeConfigTransaction.current(files);controller=activity.permissionControllerLocator(ownerSha);
            service=HeptaAccessibilityService.connected();need(service!=null&&service.modelSettingsIdle(),"actual idle accessibility service required");
            need(controller.background&&controller.display>1,"physical display cannot run model-only qualification");
        }
        void requireAlive(){need(active&&!cancelled&&SystemClock.elapsedRealtime()<deadline-GuiOwlModelOnlyContract.CLEANUP_RESERVE_MILLIS,
                "model-only owner task cancelled, retired or expired");}
        void requirePending()throws Exception{
            need(pendingBytes!=null,"original model-only pending bytes missing");
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(new File(files,PENDING),65536,true);
            need(Arrays.equals(pendingBytes,read.bytes),"original model-only pending marker changed");read.unchangedPath();
        }
        Map<String,Object> base(String schema){
            Map<String,Object> out=new LinkedHashMap<>();out.put("schema",schema);out.put("qualification_id",id);
            out.put("app_uid",android.os.Process.myUid());out.put("app_pid",android.os.Process.myPid());
            out.put("profile",GuiOwlModelOnlyContract.PROFILE);out.put("context_tokens",GuiOwlModelOnlyContract.CONTEXT_TOKENS);
            out.put("threads",GuiOwlModelOnlyContract.THREADS);out.put("created_elapsed_ms",started);
            out.put("controller_task_id",controller.task);out.put("controller_display_id",controller.display);
            out.put("controller_generation",controller.controlGeneration);out.put("model_output_dispatch_allowed",false);
            out.put("runtime_config_persisted",false);out.put("physical_input_count",0);out.put("input_actions_authorized",false);
            out.put("business_success_claimed",false);out.put("automatic_retry",false);out.put("external_model",false);
            out.put("outer_lease_extension_requested",false);return out;
        }
    }
    /** Private producer capability; callers cannot construct one from JSON/booleans. */
    static final class Permit {
        final Run run;final String taskId;final TaskAuthorization.Gate gate;
        private LocalRuntimeConfig config;private boolean taskClaimed;
        private GuiOwlOwnedControlFrame capture;private DecisionGrammar grammar;volatile boolean closed;
        private Permit(Run run,String task){this.run=run;taskId=task;gate=TaskAuthorization.parse(OWNER).bind(task);}
        void requireConfigurationConstruction(){requireAlive();GuiOwlModelOnlyContract.requirePinnedQualificationProfile(ModelProfile.GUI_OWL_2B_Q8);}
        private void requireAlive(){run.requireAlive();need(!closed&&run.permit==this&&run.session.active==run
                &&run.session.engine.runtimeGeneration()==run.runtime,"original private model-only task no longer current");}
        boolean callMayReserve(){requireAlive();return MODEL_CALL.get()==this;}
        LocalRuntimeConfig configurationFor(LocalModelEngine actual){
            requireAlive();need(actual==run.session.engine,"model-only shared engine differs");
            if(config==null)config=LocalRuntimeConfig.modelOnlyQualification(this);return config;
        }
        void requireConfiguration(LocalRuntimeConfig actual,LocalModelEngine engine)throws Exception{
            requireAlive();need(actual==config&&actual.modelOnlyQualification&&engine==run.session.engine,
                    "original ephemeral model-only configuration required");run.runtimeFile.unchanged();
        }
        void claimModelTask(String task,LocalModelEngine engine){
            requireAlive();need(taskId.equals(task)&&engine==run.session.engine&&!taskClaimed&&MODEL_CALL.get()==this,
                    "model-only task must reserve once from its private owner call");taskClaimed=true;
        }
        void bindCapture(GuiOwlOwnedControlFrame value){
            requireAlive();need(value!=null&&value.permit==this,"original owned control capture required");
            capture=value;grammar=null;
        }
        void requireGrammarCreation(LocalInference.CurrentFrame frame){
            requireAlive();need(capture!=null&&capture.frame==frame&&grammar==null,"actual original capture must mint one grammar");
        }
        TaskAuthorization.Frame authorizationFrame(){requireAlive();return gate.frame();}
        void bindGrammar(LocalInference.CurrentFrame frame,DecisionGrammar actual){
            requireGrammarCreation(frame);need(actual!=null&&actual.actions.isEmpty()&&actual.doneStatuses.isEmpty()
                    &&!actual.successAllowed&&GuiOwlModelOnlyContract.OBSERVATION_SCHEMA.equals(actual.schema),
                    "model-only grammar cannot grant an action");grammar=actual;
        }
        void requireRequest(LocalInference.CurrentFrame frame,DecisionGrammar actual,int maximum,long timeout){
            requireAlive();need(taskClaimed&&capture!=null&&capture.frame==frame&&grammar==actual&&actual!=null
                    &&taskId.equals(frame.taskId)&&frame.displayId==run.controller.display&&frame.displayId>1
                    &&run.controller.controlGeneration.equals(frame.backgroundGeneration)&&run.ownerSha.equals(frame.ownerSha256)
                    &&"org.trillionnium.hepta.local".equals(frame.packageName)&&actual.actions.isEmpty()&&actual.doneStatuses.isEmpty()
                    &&maximum>=1&&maximum<=GuiOwlModelOnlyContract.MAX_OUTPUT_TOKENS
                    &&timeout==GuiOwlModelOnlyContract.REQUEST_MILLIS,"model-only request exceeds its original closed domain");
        }
        void requireNativeExpectation(String task,VlmResultContract.Profile profile){
            requireAlive();need(taskClaimed&&taskId.equals(task)&&profile==VlmResultContract.GUI_OWL_2B_Q8,
                     "8192 v2 receipt requires original private model-only task");
        }
        Map<String,Object> requestDomain(){
            requireAlive();Map<String,Object> q=new LinkedHashMap<>();q.put("schema","hepta.gui-owl-model-only-context.v2");
            q.put("context_tokens",GuiOwlModelOnlyContract.CONTEXT_TOKENS);q.put("model_output_dispatch_allowed",false);return Collections.unmodifiableMap(q);
        }
        void requireLiveOwner(){requireAlive();}
    }
    static void need(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static String id(){return UUID.randomUUID().toString().replace("-","");}
    private static byte[] encode(Map<String,?> value){return VlmResultContract.canonicalJson(value).getBytes(StandardCharsets.UTF_8);}
    private static void write(File path,Map<String,?> value)throws Exception{
        byte[] raw=encode(value);need(raw.length<=2*1024*1024,"model-only receipt exceeds bound");
        MobiMindPrivateFiles.writeNew(path,raw);MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(path,2*1024*1024,true);
        need(Arrays.equals(raw,actual.bytes),"model-only receipt readback differs");actual.unchangedPath();
    }
    private static String message(Throwable error){String value=error.getClass().getSimpleName()+": "+String.valueOf(error.getMessage());
        return value.length()>2048?value.substring(0,2048):value;}
}
