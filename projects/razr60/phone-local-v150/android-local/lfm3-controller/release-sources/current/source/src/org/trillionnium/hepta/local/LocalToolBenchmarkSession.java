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
import java.util.concurrent.atomic.AtomicInteger;
import org.trillionnium.hepta.background.PublicPermissionControllerUi;

/** Owner-button diagnostic using original App-UID adapters. There is no tool dispatcher. */
final class LocalToolBenchmarkSession {
    static final String PENDING="local-tool-benchmark-pending.json";
    private static final ThreadLocal<Permit> MODEL_CALL=new ThreadLocal<>();
    private final LocalProbeApplication app;
    private final LocalModelEngine engine;
    private volatile Run active;
    private volatile String presentation="尚未比较；两模型须分别选择相同的 NPU 8192/4 设置。输出只记录，不操作应用。";
    LocalToolBenchmarkSession(LocalProbeApplication app,LocalModelEngine engine){this.app=app;this.engine=engine;}
    static boolean blocksWork(Context context){
        try{return MobiMindPrivateFiles.exists(new File(RuntimeConfigTransaction.contextFiles(context),PENDING));}
        catch(Exception unknown){return true;}
    }
    static boolean modelCallAllowed(Context context){
        Permit p=MODEL_CALL.get();
        try{return p!=null&&p.run.session.app==context.getApplicationContext()&&p.callMayReserve();}
        catch(RuntimeException stale){return false;}
    }
    boolean isBusy(){Run r=active;return recovery!=null||r!=null&&(r.active||r.coordinator!=null&&r.coordinator.isAlive());}
    boolean isBlocked(){return !isBusy()&&blocksWork(app);}
    String presentation(){return presentation;}
    void startFromOwnerButton(BackgroundControlActivity activity,boolean reverse,Runnable finished)throws Exception{
        need(Looper.myLooper()==Looper.getMainLooper(),"diagnostic owner button must run on main");
        app.requireLocalToolBenchmarkIdle();
        need(active==null&&!blocksWork(app),"prior diagnostic has not retired");
        LocalToolBenchmarkContract.requireConfiguration(engine.configuration());
        Run run=new Run(this,activity,reverse,finished);
        LocalToolBenchmarkContext.observe(run);
        MobiMindPrivateFiles.directory(new File(run.files,"runs"),false);
        MobiMindPrivateFiles.directory(run.directory,true);
        Map<String,Object> request=run.base("hepta.local-tool-benchmark.request.v1");
        request.put("recovery_scope_generation",run.recoveryGeneration);
        request.put("original_boot_count",run.self.bootCount);request.put("original_boot_id",run.self.bootId);
        request.put("app_start_ticks",run.self.startTicks);
        request.put("owner",LocalToolBenchmarkContract.OWNER);request.put("owner_sha256",run.ownerSha);
        request.put("controller",run.controller.wire());request.put("case_task_ids",Arrays.asList(run.tasks));
        request.put("original_deadline_elapsed_ms",run.deadline);request.put("case_order",reverse?"reverse":"forward");
        request.put("cold_definition","new original native worker, OS page cache uncontrolled");
        request.put("warm_definition","second identical request in that same original worker");
        request.put("requested_cases",4);request.put("requested_rounds_per_case",2);
        request.put("comparative_quality_verified",false);
        write(new File(run.directory,"REQUEST.json"),request);
        MobiMindPrivateFiles.writeNew(new File(run.directory,"CORPUS.json"),run.corpus.bytes());
        run.pendingBytes=encode(request);
        MobiMindPrivateFiles.writeNew(new File(run.files,PENDING),run.pendingBytes);run.requirePending();
        active=run;presentation="本地工具输出比较运行中；未授权或执行任何应用动作。";
        try{run.coordinator=new Thread(()->execute(run),"hepta-tool-benchmark-"+run.id.substring(0,8));run.coordinator.start();}
        catch(RuntimeException unknown){run.active=false;presentation="协调线程未启动；原待清理记录已保留。";throw unknown;}
    }
    void stopFromOwner(BackgroundControlActivity activity){
        Run r=active;if(r==null||r.activity!=activity)return;
        r.cancelled=true;RuntimeInferenceAdapter a=r.inference;
        if(a!=null&&r.cancelIssued.compareAndSet(false,true))a.cancelTask();
    }
    void ownerDetached(MainActivity activity){Run r=active;if(r!=null&&r.activity==activity)stopFromOwner(r.activity);}
    private void execute(Run run){
        boolean cleanupKnown=true;String failure=null;int accepted=0;
        List<Map<String,Object>> cycles=new ArrayList<>();
        try{
            for(int ordinal=0;ordinal<4;ordinal++){
                run.requireAlive();run.requirePending();
                int index=LocalToolBenchmarkContract.caseIndex(run.reverse,ordinal);
                LocalToolBenchmarkCorpus.Case input=run.corpus.caseAt(index);
                Permit permit=new Permit(run,run.tasks[ordinal],input,ordinal+1);run.permit=permit;
                RuntimeInferenceAdapter inference=null;LocalInference.TaskCleanup cleanup=null;
                boolean beginAttempted=false,beginReturned=false;
                List<Map<String,Object>> rounds=new ArrayList<>();
                List<Reply> replies=new ArrayList<>();
                Map<String,Object> cycle=run.base("hepta.local-tool-benchmark.case.v1");
                cycle.put("ordinal",ordinal+1);cycle.put("case_id",input.id);cycle.put("task_id",permit.taskId);
                cycle.put("rounds",rounds);cycles.add(cycle);
                File caseDir=MobiMindPrivateFiles.directory(permit.caseDirectory,true);
                try{
                    inference=new RuntimeInferenceAdapter(app,engine);run.inference=inference;
                    LocalToolBenchmarkContract.requireConfiguration(inference.configuration());
                    long room=2*(LocalToolBenchmarkContract.REQUEST_MILLIS+inference.requestCompletionGraceMillis()+1000)
                            +LocalToolBenchmarkContract.CLEANUP_RESERVE_MILLIS;
                    need(SystemClock.elapsedRealtime()+room<run.deadline,"original batch budget has insufficient room for a cold/warm pair");
                    write(new File(caseDir,"BEGIN-INTENT.json"),cycle);
                    beginAttempted=true;MODEL_CALL.set(permit);
                    try{inference.beginTask(permit.taskId);beginReturned=true;}
                    catch(Throwable originalBeginFailure){cycle.put("original_begin_error",message(originalBeginFailure));throw originalBeginFailure;}
                    finally{MODEL_CALL.remove();permit.publishSlot();}
                    permit.beginReturned=true;
                    cycle.put("model_begin_returned",true);write(new File(caseDir,"BEGIN-RETURNED.json"),cycle);
                    for(int round=0;round<2;round++){
                        run.requireAlive();run.requirePending();permit.requireConfiguration();
                        long remaining=run.deadline-LocalToolBenchmarkContract.CLEANUP_RESERVE_MILLIS-SystemClock.elapsedRealtime();
                        need(remaining>LocalToolBenchmarkContract.REQUEST_MILLIS+inference.requestCompletionGraceMillis()+1000,
                                "original request budget exhausted");
                        LocalToolBenchmarkContext context=LocalToolBenchmarkContext.capture(permit);
                        permit.bindContext(context);
                        DecisionGrammar grammar=DecisionGrammar.createLocalToolBenchmark(permit,context.observation);
                        permit.requireRequest(context.observation,grammar,input.prompt,LocalToolBenchmarkContract.SYSTEM,
                                LocalToolBenchmarkContract.MAX_TOKENS,LocalToolBenchmarkContract.REQUEST_MILLIS);
                        Map<String,Object> measured=run.base("hepta.local-tool-benchmark.request-result.v1");
                        measured.put("case_id",input.id);measured.put("task_id",permit.taskId);measured.put("round",round+1);
                        measured.put("request_kind",round==0?"cold_worker_first_request":"same_original_worker_warm_request");
                        measured.put("prompt_sha256",input.promptSha);measured.put("system_sha256",hash(LocalToolBenchmarkContract.SYSTEM));
                        measured.put("grammar_sha256",grammar.sha256);measured.put("live_control_context",context.evidence);
                        measured.put("archived_input_is_action_authority",false);
                        File roundDir=MobiMindPrivateFiles.directory(new File(caseDir,"round-"+(round+1)),true);
                        MobiMindPrivateFiles.writeNew(new File(roundDir,"prompt.txt"),utf8(input.prompt));
                        MobiMindPrivateFiles.writeNew(new File(roundDir,"system.txt"),utf8(LocalToolBenchmarkContract.SYSTEM));
                        MobiMindPrivateFiles.writeNew(new File(roundDir,"grammar.gbnf"),utf8(grammar.text));
                        final Reply reply=new Reply();replies.add(reply);
                        long submitted=SystemClock.elapsedRealtime();measured.put("submitted_elapsed_ms",submitted);
                        measured.put("mem_available_before_bytes",memoryAvailable());
                        write(new File(roundDir,"INTENT.json"),measured);
                        MODEL_CALL.set(permit);
                        try{
                            if(inference.requiresObservedBinding())
                                inference.generateBound(input.prompt,LocalToolBenchmarkContract.SYSTEM,context.observation,grammar,
                                        LocalToolBenchmarkContract.MAX_TOKENS,LocalToolBenchmarkContract.REQUEST_MILLIS,reply);
                            else inference.generate(input.prompt,LocalToolBenchmarkContract.SYSTEM,null,grammar,
                                        LocalToolBenchmarkContract.MAX_TOKENS,LocalToolBenchmarkContract.REQUEST_MILLIS,reply);
                        }finally{MODEL_CALL.remove();}
                        long callbackDeadline=submitted+LocalToolBenchmarkContract.REQUEST_MILLIS+inference.requestCompletionGraceMillis()+1000;
                        while(!reply.done.await(100,TimeUnit.MILLISECONDS)){
                            if(run.cancelled||SystemClock.elapsedRealtime()>=callbackDeadline){
                                if(run.cancelIssued.compareAndSet(false,true))inference.cancelTask();
                                throw new IllegalStateException("original diagnostic request cancelled or callback deadline reached");
                            }
                        }
                        need(reply.calls.get()==1,"duplicate or absent callback");
                        measured.put("callback_elapsed_ms",reply.callbackElapsed);
                        measured.put("app_request_wall_millis",reply.callbackElapsed-submitted);
                        measured.put("model_run_id",reply.runId);measured.put("raw_response",reply.raw);
                        measured.put("raw_response_sha256",reply.raw==null?null:hash(reply.raw));
                        measured.put("callback_error",reply.error);measured.put("mem_available_after_bytes",memoryAvailable());
                        measured.put("memory_is_global_available_not_model_peak",true);
                        measured.put("semantic_quality_verified",false);
                        measured.put("callback_transport_accepted",reply.error==null);
                        write(new File(roundDir,"CALLBACK.json"),measured);rounds.add(measured);
                        if(reply.error!=null)throw new IllegalStateException(reply.error);
                        context.requireCurrent();permit.requireConfiguration();
                        need(reply.runId!=null&&reply.runId.matches("[0-9a-f]{32}")&&reply.raw!=null
                                &&utf8(reply.raw).length<=2*1024*1024,"original request output identity/size");
                        accepted++;
                    }
                }finally{
                    boolean prior=cleanupKnown;cleanupKnown=false;
                    long closeStarted=SystemClock.elapsedRealtime();
                    try{
                        if(inference!=null){
                            cleanup=inference.endTask(permit.taskId);
                            cleanup=LocalInference.TaskCleanup.requireTask(permit.taskId,cleanup);
                        }
                    }catch(Throwable closeFailure){cycle.put("original_close_error",message(closeFailure));}
                    finally{permit.closed=true;permit.gate.retire();}
                    boolean drained=true;for(Reply r:replies)drained&=r.done.getCount()==0&&r.calls.get()==1;
                    cycle.put("model_begin_attempted",beginAttempted);cycle.put("model_begin_returned",beginReturned);
                    cycle.put("callback_drained",drained);
                    cycle.put("model_cleanup",cleanup==null?null:cleanupEvidence(cleanup));
                    cycle.put("cleanup_wall_millis",SystemClock.elapsedRealtime()-closeStarted);
                    // A begin exception never turns the adapter's later empty sentinel into exit proof.
                    boolean originalClose=beginReturned&&cleanup!=null&&cleanup.cleanupKnown&&drained;
                    cycle.put("original_close_verified",originalClose);cleanupKnown=prior&&originalClose;
                    if(cleanup!=null&&cleanup.generation!=null)
                        cycle.put("original_sources",originalSources(run,cleanup,rounds));
                    write(new File(caseDir,"RESULT.json"),cycle);
                    if(cleanupKnown){run.inference=null;run.permit=null;run.cancelIssued.set(false);}
                }
                need(cleanupKnown&&cleanup!=null&&cleanup.receiptValid,"original diagnostic task cleanup or receipt unknown");
            }
        }catch(Throwable error){failure=message(error);}
        finally{
            MODEL_CALL.remove();
            try{
                run.runtimeFile.unchanged();need(engine.runtimeGeneration()==run.runtime,"runtime changed during diagnostic");
                run.requirePending();
                Map<String,Object> result=run.base(LocalToolBenchmarkContract.SCHEMA);
                result.put("case_order",run.reverse?"reverse":"forward");result.put("cycles",cycles);
                result.put("accepted_requests",accepted);result.put("error",failure);result.put("cancelled",run.cancelled);
                result.put("model_cleanup_known",cleanupKnown);result.put("runtime_config_unchanged",true);
                result.put("finished_elapsed_ms",SystemClock.elapsedRealtime());
                result.put("sequence_completed",failure==null&&!run.cancelled&&cleanupKnown&&accepted==8);
                result.put("comparative_quality_verified",false);result.put("quality_requires_host_scoring",true);
                write(new File(run.directory,"RESULT.json"),result);
                if(cleanupKnown){
                    need(engine.settingsAdmissionAvailable(false),"original model slot has not actually released");
                    MobiMindPrivateFiles.writeNew(new File(run.directory,"FINAL-PENDING.json"),run.pendingBytes);
                    run.requirePending();MobiMindPrivateFiles.syncDirectory(run.directory);
                    Os.remove(new File(run.files,PENDING).getPath());MobiMindPrivateFiles.syncDirectory(run.files);active=null;
                }
                presentation=(cleanupKnown?"比较已收尾；":"比较清理未确认；")+"已记录 "+accepted+"/8 轮。"
                        +(failure==null?"需由同输入评分比较，不按生成速度单独排名。":failure);
            }catch(Throwable saveFailed){presentation="比较回执或清理未确认；原待清理记录保留："+message(saveFailed);}
            run.active=false;
            if(run.finished!=null)run.activity.runOnUiThread(run.finished);
        }
    }
    private static final class Reply implements LocalInference.Callback {
        final CountDownLatch done=new CountDownLatch(1);final AtomicInteger calls=new AtomicInteger();
        volatile String raw,runId,error;volatile long callbackElapsed;
        public void onSuccess(String value,String id){if(calls.incrementAndGet()==1){raw=value;runId=id;callbackElapsed=SystemClock.elapsedRealtime();}done.countDown();}
        public void onFailure(String why,boolean known){if(calls.incrementAndGet()==1){error=why==null?"original adapter refused":why;callbackElapsed=SystemClock.elapsedRealtime();}done.countDown();}
    }
    private static List<Map<String,Object>> originalSources(Run run,LocalInference.TaskCleanup cleanup,List<Map<String,Object>> rounds)throws Exception {
        List<Map<String,Object>> out=new ArrayList<>();
        File worker=new File(new File(run.files,"runs"),cleanup.generation);
        for(Map<String,Object> row:rounds){
            Object value=row.get("model_run_id");if(!(value instanceof String)||!((String)value).matches("[0-9a-f]{32}"))continue;
            String id=(String)value;
            File dir=run.config.profile.mini5Moe()?new File(new File(worker,"requests"),id):new File(new File(run.files,"runs"),id);
            String[] names=run.config.profile.mini5Moe()
                    ?new String[]{"app-receipt.json","app-delivery.json","receipt.json","raw.txt","prompt.txt","system.txt","grammar.gbnf","formatted-prompt.txt","input-ids.json"}
                    :new String[]{"app-receipt.json","native-result.json","raw-text.txt","prompt.txt","system.txt","grammar.gbnf"};
            for(String name:names)source(out,new File(dir,name),id,name,false);
        }
        String[] closes=run.config.profile.mini5Moe()
                ?new String[]{"minicpm5-moe15b-task-terminal.json","minicpm5-moe15b-worker-terminal.json"}
                :new String[]{"app-session-receipt.json","native-session-result.json","stdout.log","stderr.log"};
        for(String name:closes)source(out,new File(worker,name),null,name,name.endsWith(".log"));
        return out;
    }
    private static void source(List<Map<String,Object>> out,File path,String request,String role,boolean optional)throws Exception{
        Map<String,Object> ref=new LinkedHashMap<>();ref.put("request_id",request);ref.put("role",role);ref.put("path",path.getPath());ref.put("required_for_final_scoring",!optional);
        boolean exists=MobiMindPrivateFiles.exists(path);ref.put("present",exists);
        if(exists){MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,8*1024*1024,true);read.unchangedPath();
            ref.put("bytes",read.bytes.length);ref.put("sha256",MobiMindContract.sha(read.bytes));}
        else ref.put("required_for_final_scoring",!optional);
        out.add(ref);
    }
    private static Map<String,Object> cleanupEvidence(LocalInference.TaskCleanup c){
        Map<String,Object> m=new LinkedHashMap<>();m.put("task_id",c.taskId);m.put("cleanup_known",c.cleanupKnown);
        m.put("process_started",c.processStarted);m.put("process_exit_observed",c.processExitObserved);m.put("exit_code",c.exitCode);
        m.put("generation",c.generation);m.put("receipt_valid",c.receiptValid);m.put("receipt_sha256",c.receiptSha256);return m;
    }
    private static Long memoryAvailable(){
        try{String text=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("/proc/meminfo")),StandardCharsets.US_ASCII);
            for(String line:text.split("\n"))if(line.startsWith("MemAvailable:"))return Long.parseLong(line.trim().split("\\s+")[1])*1024L;
        }catch(Exception unavailable){}return null;
    }
    static final class Run {
        final LocalToolBenchmarkSession session;final BackgroundControlActivity activity;final Runnable finished;final boolean reverse;
        final String id=id(),ownerSha=hash(LocalToolBenchmarkContract.OWNER),recoveryGeneration=UUID.randomUUID().toString();
        final LocalToolBenchmarkRecoveryClient.Self self;volatile Thread coordinator;
        final String[] tasks={id(),id(),id(),id()};
        final long started=SystemClock.elapsedRealtime(),deadline=started+LocalToolBenchmarkContract.BATCH_MILLIS;
        final File files,directory;final LocalModelEngine.RuntimeGeneration runtime;final LocalRuntimeConfig config;
        final RuntimeConfigTransaction.Snapshot runtimeFile;final PublicPermissionControllerUi.Locator controller;final LocalToolBenchmarkCorpus corpus;
        final HeptaAccessibilityService service;final AtomicBoolean cancelIssued=new AtomicBoolean();
        volatile boolean active=true,cancelled;volatile Permit permit;volatile RuntimeInferenceAdapter inference;byte[] pendingBytes;
        Run(LocalToolBenchmarkSession session,BackgroundControlActivity activity,boolean reverse,Runnable finished)throws Exception{
            need(activity!=null&&activity.getClass()==BackgroundControlActivity.class,"actual background control owner required");
            this.session=session;this.activity=activity;this.reverse=reverse;this.finished=finished;self=LocalToolBenchmarkRecoveryClient.self(session.app);corpus=LocalToolBenchmarkCorpus.load(session.app);
            files=RuntimeConfigTransaction.contextFiles(session.app);directory=new File(new File(files,"runs"),id);
            runtime=session.engine.runtimeGeneration();config=runtime.configuration();LocalToolBenchmarkContract.requireConfiguration(config);
            runtimeFile=RuntimeConfigTransaction.current(files);controller=activity.permissionControllerLocator(ownerSha);
            service=HeptaAccessibilityService.connected();need(service!=null&&service.modelSettingsIdle(),"actual idle accessibility service required");
            need(controller.background&&controller.display>1,"physical display cannot run this diagnostic");
        }
        void requireAlive(){need(active&&!cancelled&&SystemClock.elapsedRealtime()<deadline-LocalToolBenchmarkContract.CLEANUP_RESERVE_MILLIS,
                "original diagnostic owner cancelled, retired or expired");}
        void requirePending()throws Exception{
            need(pendingBytes!=null,"original diagnostic pending bytes missing");
            MobiMindPrivateFiles.Read r=MobiMindPrivateFiles.read(new File(files,PENDING),65536,true);
            need(Arrays.equals(pendingBytes,r.bytes),"original diagnostic pending marker changed");r.unchangedPath();
        }
        Map<String,Object> base(String schema){
            Map<String,Object> m=new LinkedHashMap<>();m.put("schema",schema);m.put("benchmark_id",id);
            m.put("app_uid",android.os.Process.myUid());m.put("app_pid",android.os.Process.myPid());
            m.put("profile",config.profile.id);m.put("compute",config.compute);m.put("context_tokens",config.contextTokens);m.put("threads",config.threads);
            m.put("model_maximum_tokens",LocalToolBenchmarkContract.MAX_TOKENS);m.put("request_timeout_millis",LocalToolBenchmarkContract.REQUEST_MILLIS);
            m.put("runtime_generation",runtime.id);m.put("runtime_config_sha256",runtimeFile.sha());m.put("runtime_config_persisted",false);
            m.put("corpus_sha256",corpus.sha256);m.put("corpus_kind",corpus.kind);m.put("created_elapsed_ms",started);
            m.put("controller_task_id",controller.task);m.put("controller_display_id",controller.display);m.put("controller_generation",controller.controlGeneration);
            m.put("model_output_dispatched",false);m.put("input_actions_authorized",false);m.put("physical_input_count",0);
            m.put("business_success_claimed",false);m.put("external_model_used",false);m.put("automatic_retry",false);
            m.put("outer_lease_extension_requested",false);return m;
        }
    }
    /** No public constructor or JSON decoder: only this new owner task creates its permit. */
    static final class Permit {
        final Run run;final String taskId;final LocalToolBenchmarkCorpus.Case input;final TaskAuthorization.Gate gate;
        private LocalToolBenchmarkContext context;private DecisionGrammar grammar;
        volatile boolean closed,beginReturned;LocalModelEngine.BenchmarkSlot slot;final File caseDirectory;
        private Permit(Run run,String id,LocalToolBenchmarkCorpus.Case input,int ordinal){
            this.run=run;taskId=id;this.input=input;caseDirectory=new File(run.directory,"case-"+ordinal);
            gate=TaskAuthorization.parse(LocalToolBenchmarkContract.OWNER).bind(id);
        }
        void publishSlot()throws Exception{
            if(slot==null)return;
            Map<String,Object> receipt=run.base("hepta.local-tool-benchmark.model-slot.v1");
            receipt.put("task_id",taskId);receipt.put("logical_run_id",slot.generation());
            receipt.put("native_process_started_by_this_record",false);
            write(new File(caseDirectory,"MODEL-SLOT.json"),receipt);
        }
        void requireEngineAdmission(LocalModelEngine model){
            // This records the already-claimed original slot; it grants no model request.
            // Stop or expiry between the original admission and this hook must not lose
            // the exact reference needed to cancel/close that same begin attempt.
            need(!closed&&run.active&&run.permit==this&&run.session.active==run
                    &&model==run.session.engine&&model.runtimeGeneration()==run.runtime
                    &&MODEL_CALL.get()==this&&!beginReturned&&run.inference!=null,
                    "only the actual new benchmark begin call may capture its admission");
        }
        void requireLiveOwner(){run.requireAlive();need(!closed&&run.permit==this&&run.session.active==run
                &&run.session.engine.runtimeGeneration()==run.runtime,"original private diagnostic task no longer current");}
        boolean callMayReserve(){requireLiveOwner();return MODEL_CALL.get()==this;}
        void requireConfiguration()throws Exception{requireLiveOwner();run.runtimeFile.unchanged();
            need(run.session.engine.configuration()==run.config,"same selected runtime required");LocalToolBenchmarkContract.requireConfiguration(run.config);}
        void bindContext(LocalToolBenchmarkContext value){requireLiveOwner();need(beginReturned&&value!=null&&value.permit==this,"original context required");context=value;grammar=null;}
        void requireGrammarCreation(LocalInference.CurrentObservation value){requireLiveOwner();need(context!=null&&context.observation==value&&grammar==null,"one grammar per actual own-control observation");}
        TaskAuthorization.Frame authorizationFrame(){requireLiveOwner();return gate.frame();}
        void bindGrammar(LocalInference.CurrentObservation observation,DecisionGrammar value){requireGrammarCreation(observation);
            need(value!=null&&value.actions.isEmpty()&&value.doneStatuses.isEmpty()&&!value.successAllowed
                    &&LocalToolBenchmarkContract.SCHEMA.equals(value.schema),"diagnostic grammar cannot grant actions");grammar=value;}
        void requireRequest(LocalInference.CurrentObservation observation,DecisionGrammar value,String prompt,String system,int maximum,long timeout)throws Exception{
            requireConfiguration();need(beginReturned&&context!=null&&context.observation==observation&&grammar==value
                    &&taskId.equals(observation.taskId)&&run.ownerSha.equals(observation.ownerSha256)
                    &&run.controller.display==observation.displayId&&run.controller.controlGeneration.equals(observation.backgroundGeneration)
                    &&"org.trillionnium.hepta.local".equals(observation.packageName)&&input.prompt.equals(prompt)
                    &&LocalToolBenchmarkContract.SYSTEM.equals(system)&&maximum==LocalToolBenchmarkContract.MAX_TOKENS
                    &&timeout==LocalToolBenchmarkContract.REQUEST_MILLIS,"closed diagnostic request differs");context.requireCurrent();
        }
    }

    private static final ThreadLocal<RecoveryPermit> RECOVERY_CALL=new ThreadLocal<>();
    private volatile RecoveryPermit recovery;
    private LocalModelEngine.RecoveryBarrier benchmarkRecoveryBarrier;
    static boolean recoveryCallAllowed(Context context){
        RecoveryPermit p=RECOVERY_CALL.get();
        return p!=null&&p.session.app==context.getApplicationContext()&&p.session.recovery==p&&!p.finished
                &&SystemClock.elapsedRealtime()<p.deadline;
    }
    static void modelSlotClaimed(LocalModelEngine model,LocalModelEngine.RunHandle handle){
        Permit p=MODEL_CALL.get();if(p==null)return;
        p.requireEngineAdmission(model);
        need(p.slot==null,"one original model admission per diagnostic task");
        p.slot=model.captureBenchmarkSlot(handle,p); // Retained before the first fallible file write.
        // No I/O or native call under the shared process admission monitor.
    }
    boolean coordinatorBusy(){
        Run r=active;return r!=null&&(r.active||r.coordinator!=null&&r.coordinator.isAlive());
    }
    boolean recoveryAvailable(){return recovery==null&&!coordinatorBusy()&&blocksWork(app);}
    void recoverFromOwnerButton(BackgroundControlActivity activity,Runnable changed)throws Exception{
        need(Looper.myLooper()==Looper.getMainLooper(),"diagnostic recovery requires an actual owner button");
        app.requireLocalToolBenchmarkRecoveryPeersIdle();need(recoveryAvailable(),"prior diagnostic recovery is not idle");
        RecoveryPermit p=new RecoveryPermit(this,activity);recovery=p;
        presentation="正在核对原比较模型是否已退出；不会继续推理或执行应用动作。";
        try{
            p.requireCurrent();
            Thread worker=new Thread(()->{
                boolean completed=false;
                try{completed=LocalToolBenchmarkRecoveryClient.recover(p);}
                catch(Throwable failure){presentation="比较恢复未确认；原记录保留："+message(failure);}
                finally{
                    final boolean ok=completed;
                    try{LocalToolBenchmarkContext.onMain(()->{p.finish(ok);return null;});}
                    catch(Exception unknown){presentation="比较恢复的进程槽关闭仍未知；保留原记录。";}
                    if(changed!=null)activity.runOnUiThread(changed);
                }
            },"hepta-tool-benchmark-recovery");worker.start();
        }catch(Exception failed){p.finish(false);throw failed;}
    }
    static final class RecoveryPermit {
        static final String OWNER="只核对并收尾原本地模型比较；保留原失败，不继续模型请求，不向应用输入。";
        final LocalToolBenchmarkSession session;final LocalProbeApplication app;final BackgroundControlActivity activity;
        final HeptaAccessibilityService service;final PublicPermissionControllerUi.Locator controller;
        final LocalToolBenchmarkContext.WindowState window;final String ownerSha=hash(OWNER);
        final File files,directory;final MobiMindPrivateFiles.Read pending;
        final org.trillionnium.hepta.background.LocalToolBenchmarkRecoveryContract.Original original;
        final LocalToolBenchmarkRecoveryClient.Self caller;final RuntimeConfigTransaction.Snapshot runtimeFile;
        final LocalModelEngine.RuntimeGeneration runtime;final Run originalRun;
        final LocalModelEngine.BenchmarkSlot originalSlot;
        final String requestId=UUID.randomUUID().toString();
        final long started=SystemClock.elapsedRealtime(),deadline=started+45000L;
        LocalModelEngine.RecoveryReservation reservation;LocalToolBenchmarkRecoveryClient.Verified verified;
        boolean usesOriginalSlot,finished,slotCommitted;
        private RecoveryPermit(LocalToolBenchmarkSession session,BackgroundControlActivity activity)throws Exception{
            need(activity!=null&&activity.getClass()==BackgroundControlActivity.class,"actual new background recovery owner required");
            this.session=session;app=session.app;this.activity=activity;files=RuntimeConfigTransaction.contextFiles(session.app);
            pending=MobiMindPrivateFiles.read(new File(files,PENDING),65536,true);pending.unchangedPath();
            original=new org.trillionnium.hepta.background.LocalToolBenchmarkRecoveryContract.Original(pending.bytes,android.os.Process.myUid());
            originalRun=session.active;
            need(originalRun==null||originalRun.id.equals(original.benchmark)&&!originalRun.active
                    &&(originalRun.coordinator==null||!originalRun.coordinator.isAlive()),"original diagnostic coordinator remains active");
            caller=LocalToolBenchmarkRecoveryClient.self(session.app);runtime=session.engine.runtimeGeneration();
            runtimeFile=RuntimeConfigTransaction.current(files);
            need(runtimeFile.sha().equals(original.runtimeSha),"original diagnostic runtime configuration differs");
            controller=activity.permissionControllerLocator(ownerSha);service=HeptaAccessibilityService.connected();
            need(service!=null,"current recovery accessibility service required");
            window=LocalToolBenchmarkContext.observeOwner(activity,ownerSha,controller,service);
            originalSlot=originalRun==null||originalRun.permit==null?null:originalRun.permit.slot;
            directory=MobiMindPrivateFiles.directory(new File(new File(new File(files,"runs"),original.benchmark),"recovery-"+requestId),true);
        }
        void requireCurrent()throws Exception{
            need(session.recovery==this&&!finished&&SystemClock.elapsedRealtime()<deadline,"new recovery owner expired");
            pending.unchangedPath();
            MobiMindPrivateFiles.Read now=MobiMindPrivateFiles.read(new File(files,PENDING),65536,true);
            need(Arrays.equals(pending.bytes,now.bytes),"original diagnostic marker changed");now.unchangedPath();
            runtimeFile.unchanged();caller.requireCurrent(session.app);
            need(session.engine.runtimeGeneration()==runtime,"current recovery runtime changed");
            need(originalRun==null||session.active==originalRun&&!originalRun.active
                    &&(originalRun.coordinator==null||!originalRun.coordinator.isAlive()),"original diagnostic coordinator restarted");
            LocalToolBenchmarkContext.onMain(()->{
                RECOVERY_CALL.set(this);
                try{
                    session.app.requireLocalToolBenchmarkRecoveryPeersIdle();
                    window.requireSame(LocalToolBenchmarkContext.observeOwner(activity,ownerSha,controller,service));
                }finally{RECOVERY_CALL.remove();}
                return null;
            });
        }
        void requireOriginalSlot(LocalModelEngine.BenchmarkSlot slot){
            need(session.recovery==this&&!finished&&SystemClock.elapsedRealtime()<deadline&&slot!=null&&slot==originalSlot
                    &&originalRun!=null&&session.active==originalRun&&!originalRun.active
                    &&originalRun.permit!=null&&originalRun.permit.slot==slot&&originalRun.permit.closed
                    &&originalRun.permit.taskId.equals(slot.taskId())
                    &&(originalRun.coordinator==null||!originalRun.coordinator.isAlive()),
                    "recovery does not hold this exact original diagnostic model admission");
        }
        void drainOriginal()throws Exception{
            requireCurrent();
            Map<String,Object> record=new LinkedHashMap<>();
            record.put("schema","hepta.local-tool-benchmark.recovery-original-drain.v1");
            record.put("request_id",requestId);record.put("benchmark_id",original.benchmark);
            record.put("original_adapter_recreated",false);record.put("original_cleanup_rewritten",false);
            if(originalRun!=null){
                originalRun.cancelled=true;
                RuntimeInferenceAdapter inference=originalRun.inference;
                if(inference!=null){
                    if(originalRun.cancelIssued.compareAndSet(false,true))inference.cancelTask();
                    try{LocalInference.TaskCleanup result=inference.endTask(originalRun.permit.taskId);
                        record.put("observed_original_end",cleanupEvidence(result));}
                    catch(Exception unknown){record.put("observed_original_end_error",message(unknown));}
                }
                if(originalSlot!=null&&originalSlot.stillHeld(this)){
                    originalSlot.cancelOriginal(this);usesOriginalSlot=true;
                }
            }
            long until=Math.min(deadline-16000L,SystemClock.elapsedRealtime()+10000L);
            Exception last=null;
            do{
                try{
                    requireCurrent();
                    LocalToolBenchmarkContext.onMain(()->{
                        RECOVERY_CALL.set(this);
                        try{
                            if(usesOriginalSlot&&!originalSlot.stillHeld(this))usesOriginalSlot=false;
                            if(usesOriginalSlot)originalSlot.requireQuiet(this);
                            else{
                                if(session.benchmarkRecoveryBarrier==null){
                                    need(session.engine.settingsAdmissionAvailable(false),"another model instance is active");
                                    session.benchmarkRecoveryBarrier=session.engine.reserveRecoveryBarrier();
                                }
                                if(reservation==null)reservation=session.engine.reserveRecovery(session.benchmarkRecoveryBarrier);
                                session.engine.requireBackgroundRecoveryQuiescent(reservation);
                            }
                        }finally{RECOVERY_CALL.remove();}
                        return null;
                    });
                    last=null;break;
                }catch(Exception notDrained){last=notDrained;if(SystemClock.elapsedRealtime()>=until)break;Thread.sleep(50);}
            }while(SystemClock.elapsedRealtime()<until);
            if(last!=null)throw last;
            record.put("current_in_process_drained",true);
            record.put("original_slot_drain",usesOriginalSlot?originalSlot.requireQuiet(this):null);
            record.put("fresh_root_absence_still_required",true);
            write(new File(directory,"original-drain.json"),record);
        }
        void requireQuiet()throws Exception{
            requireCurrent();LocalToolBenchmarkContext.onMain(()->{
                RECOVERY_CALL.set(this);
                try{if(usesOriginalSlot)originalSlot.requireQuiet(this);
                    else session.engine.requireBackgroundRecoveryQuiescent(reservation);}
                finally{RECOVERY_CALL.remove();}return null;
            });
        }
        void requireVerified(LocalToolBenchmarkRecoveryClient.Verified proof){
            need(proof!=null&&proof==verified&&proof.permit==this&&!finished&&SystemClock.elapsedRealtime()<deadline
                    &&original.sha.equals(proof.originalSha),"fresh diagnostic absence proof belongs to another recovery");
            try{proof.requireFresh();}catch(Exception expired){throw new IllegalStateException("fresh current absence proof expired or changed",expired);}
        }
        void commitSlot(LocalToolBenchmarkRecoveryClient.Verified proof)throws Exception{
            requireQuiet();requireVerified(proof);
            LocalToolBenchmarkContext.onMain(()->{
                RECOVERY_CALL.set(this);
                try{
                    if(usesOriginalSlot)originalSlot.retireCurrentAbsence(this,proof);
                    else{
                        session.engine.requireBackgroundRecoveryQuiescent(reservation);
                        reservation.commit(session.benchmarkRecoveryBarrier);reservation.close();
                        need(reservation.wasReleased(),"new recovery model slot did not actually release");
                        session.benchmarkRecoveryBarrier=null;
                    }
                    slotCommitted=true;
                }finally{RECOVERY_CALL.remove();}return null;
            });
        }
        void finish(boolean complete)throws Exception{
            need(Looper.myLooper()==Looper.getMainLooper(),"recovery completion must run on main");
            if(finished)return;
            if(reservation!=null&&!reservation.isCloseFinished())reservation.close();
            if(reservation!=null&&!reservation.wasReleased())
                need(session.engine.backgroundRecoveryReturnedToBarrier(reservation),"recovery slot close is unknown");
            if(complete){
                need(slotCommitted&&!blocksWork(session.app),"diagnostic marker was not actually retired");
                session.active=null;session.presentation="原比较已按当前进程缺席证明收尾；历史模型结果与失败未改写。";
            }else if(slotCommitted&&!blocksWork(session.app)){
                session.active=null;session.presentation="当前 worker 缺席与标记退役已发生；最终回执写入异常，历史结果仍保留。";
            }
            finished=true;session.recovery=null;
        }
    }

    static void need(boolean value,String reason){if(!value)throw new IllegalStateException(reason);}
    private static String id(){return UUID.randomUUID().toString().replace("-","");}
    static byte[] utf8(String value){return value.getBytes(StandardCharsets.UTF_8);}
    static String hash(String value){return MobiMindContract.sha(utf8(value));}
    private static byte[] encode(Map<String,?> value){return utf8(VlmResultContract.canonicalJson(value));}
    private static void write(File path,Map<String,?> value)throws Exception{
        byte[] b=encode(value);need(b.length<=2*1024*1024,"bounded diagnostic receipt required");MobiMindPrivateFiles.writeNew(path,b);
        MobiMindPrivateFiles.Read r=MobiMindPrivateFiles.read(path,2*1024*1024,true);need(Arrays.equals(b,r.bytes),"diagnostic receipt readback differs");r.unchangedPath();
    }
    private static String message(Throwable t){String s=t.getClass().getSimpleName()+": "+String.valueOf(t.getMessage());return s.length()>2048?s.substring(0,2048):s;}
}
