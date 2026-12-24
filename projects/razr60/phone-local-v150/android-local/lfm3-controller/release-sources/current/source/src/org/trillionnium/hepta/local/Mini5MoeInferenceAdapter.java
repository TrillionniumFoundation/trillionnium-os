package org.trillionnium.hepta.local;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Debug;
import android.os.SystemClock;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Persistent, private App-UID MoE text inference. All business tools remain controller-owned. */
public final class Mini5MoeInferenceAdapter implements LocalInference {
    private static final int LOG_LIMIT=8*1024*1024;
    private final Context context;
    private final LocalModelEngine engine;
    private final LocalRuntimeConfig config;
    private final Mini5MoeWorkerDescriptor descriptor;
    private final File files;
    private volatile Task task;
    private volatile TaskCleanup lastCleanup;
    private static String id(){return UUID.randomUUID().toString().replace("-","");}
    private static void need(boolean value,String reason)throws IOException{if(!value)throw new IOException(reason);}
    private static String error(Exception failure){return failure.getClass().getSimpleName()+": "+String.valueOf(failure.getMessage());}
    private static byte[] json(Map<String,Object> value){return new JSONObject(value).toString().getBytes(StandardCharsets.UTF_8);}

    private static final class Stamp {
        final MobiMindPrivateFiles.Read read;final String sha;
        Stamp(File path,int limit)throws Exception{read=MobiMindPrivateFiles.read(path,limit,true);sha=Mini5MoeContract.hash(read.bytes);}
        void verify()throws Exception{
            read.unchangedPath();MobiMindPrivateFiles.Read fresh=MobiMindPrivateFiles.read(read.path,Math.max(1,read.bytes.length),true);
            need(Arrays.equals(read.bytes,fresh.bytes),"private original evidence bytes changed");fresh.unchangedPath();
        }
        Map<String,Object> ref(){Map<String,Object> result=new LinkedHashMap<String,Object>();
            result.put("path",read.path.getPath());result.put("bytes",read.bytes.length);result.put("sha256",sha);return result;}
    }
    private static Stamp write(File path,byte[] raw)throws Exception{
        MobiMindPrivateFiles.writeNew(path,raw);return new Stamp(path,Math.max(1,raw.length));
    }
    private static final class Asset {
        final File file;final StructStat stat;
        Asset(File file,long size,boolean owned)throws Exception{
            need(file.equals(file.getCanonicalFile()),"pinned asset path is aliased");this.file=file;stat=Os.lstat(file.getPath());
            // Match native generation-bridge.c pin_metadata_allowed. PackageManager
            // owns installed runtime libraries; private model files keep their separate policy.
            need(OsConstants.S_ISREG(stat.st_mode)&&stat.st_size>0&&stat.st_size==size
                    &&(owned?stat.st_nlink==1&&stat.st_uid==android.os.Process.myUid()&&(stat.st_mode&0777)==0600
                    :stat.st_nlink>0&&stat.st_uid==1000&&stat.st_gid==1000&&(stat.st_mode&06022)==0),
                    "pinned asset size/type/owner/mode differs: "+file.getName());
        }
        void verify()throws Exception{
            need(file.equals(file.getCanonicalFile()),"pinned asset became aliased");StructStat now=Os.lstat(file.getPath());
            need(stat.st_dev==now.st_dev&&stat.st_ino==now.st_ino&&stat.st_size==now.st_size
                    &&stat.st_uid==now.st_uid&&stat.st_gid==now.st_gid&&stat.st_mode==now.st_mode
                    &&stat.st_nlink==now.st_nlink&&stat.st_mtime==now.st_mtime&&stat.st_ctime==now.st_ctime,
                    "pinned asset identity changed");
        }
    }
    private static final class Parent {
        final int uid,pid;final long start;final String boot;
        Parent(int uid,int pid,long start,String boot){this.uid=uid;this.pid=pid;this.start=start;this.boot=boot;}
        static Parent read()throws Exception{
            int uid=android.os.Process.myUid(),pid=android.os.Process.myPid();need(uid>=10000&&pid>1,"ordinary App UID required");
            long start=WorkerGenerationProof.procStart(proc(new File("/proc/"+pid+"/stat"),8192),pid);
            String boot=new String(proc(new File("/proc/sys/kernel/random/boot_id"),80),StandardCharsets.US_ASCII);
            need(boot.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\n"),"actual phone boot identity unavailable");
            return new Parent(uid,pid,start,boot.substring(0,36));
        }
        void verify()throws Exception{Parent now=read();need(uid==now.uid&&pid==now.pid&&start==now.start&&boot.equals(now.boot),"App lifetime changed");}
        WorkerGenerationProof.Expected expected(Task task)throws Exception{
            return new WorkerGenerationProof.Expected(task.taskId,task.generation,task.token,boot,uid,pid,start);
        }
    }
    private static final class Task {
        final String taskId,generation=id(),token=id();final LocalModelEngine.TaskExternalLease lease;
        final Mini5MoeWorkerDescriptor descriptor;
        final File directory,taskDirectory;final List<Round> rounds=new ArrayList<Round>();
        final List<Asset> assets=new ArrayList<Asset>();final List<Map<String,Object>> memory=new ArrayList<Map<String,Object>>();
        volatile boolean failed,ending,publicationFailed,finishExpired;
        volatile Round current;volatile Preparation preparing;volatile Process process;volatile Mini5MoeProcessSession session;
        Preparation originalPreparation;boolean prepared;
        final List<Stamp> preparationOriginals=new ArrayList<Stamp>();
        OwnedWorkerCancellation cancellation;OwnedGenerationScope scope;OwnedGenerationScope.Cleanup generationCleanup;
        Parent parent;WorkerGenerationProof.Identity identity;Mini5MoeContract.Task protocol;
        Stamp pending,identityStamp,nativeTerminal,nativeMemory,controlTrace,workerTerminal,aggregate,endObservation;
        Map<String,Object> controlReaderDrain;
        File runner,stderr;boolean reserved,retired,cleanupAttempted,directExit,cleanupKnown,nativeTerminalValid;
        Integer exit;long taskDeadlineElapsed,finishSubmitted,finishDeadline;int accepted;
        String ownerSha,backgroundGeneration,leaseSha,packageName;int displayId;
        Future<?> finisher;volatile TaskCleanup cleanup;
        LateTerminal lateTerminal;
        Task(String task,LocalModelEngine.TaskExternalLease lease,File files,Mini5MoeWorkerDescriptor descriptor){
            this.descriptor=descriptor;taskId=task;this.lease=lease;directory=new File(new File(files,"runs"),generation);
            taskDirectory=new File(new File(files,"runs"),lease.generation());
        }
        synchronized void beginFinish(){if(finishSubmitted==0){finishSubmitted=System.nanoTime();
            finishDeadline=finishSubmitted+TimeUnit.MILLISECONDS.toNanos(OwnedWorkerCancellation.FINISH_FUTURE_MILLIS);}}
    }
    private static final class Preparation {
        final Task task;final CurrentTask binding;final PreparationCallback callback;
        final long submitted,submittedElapsed,deadline,deadlineElapsed;
        volatile boolean finished;
        Preparation(Task task,CurrentTask binding,long deadlineElapsed,PreparationCallback callback){
            this.task=task;this.binding=binding;this.callback=callback;
            submittedElapsed=SystemClock.elapsedRealtime();submitted=System.nanoTime();
            this.deadlineElapsed=deadlineElapsed;
            deadline=preparationMonotonicDeadline(submitted,submittedElapsed,deadlineElapsed,binding.taskDeadlineElapsedMillis);
        }
    }
    static long preparationMonotonicDeadline(long nowNanos,long nowElapsed,long deadlineElapsed,long taskDeadlineElapsed){
        if(nowNanos<0||nowElapsed<0||deadlineElapsed<=nowElapsed||deadlineElapsed>taskDeadlineElapsed
                ||deadlineElapsed-nowElapsed>90000||nowNanos>Long.MAX_VALUE-(deadlineElapsed-nowElapsed)*1000000L)
            throw new IllegalArgumentException("original bounded preparation deadline required");
        return nowNanos+(deadlineElapsed-nowElapsed)*1000000L;
    }
    /** Separate late observations: none of these replace the original failed terminal. */
    private static final class LateTerminal {
        final Stamp terminal,control;final int exit;
        LateTerminal(Stamp terminal,Stamp control,int exit){this.terminal=terminal;this.control=control;this.exit=exit;}
    }
    private static final class Round {
        final Task task;final String id=id();final int sequence,maximum;final long submitted,deadline;
        final CurrentObservation observation;final DecisionGrammar grammar;final Callback callback;
        final byte[] prompt,system,grammarBytes;final File directory;
        final List<Stamp> inputs=new ArrayList<Stamp>(),outputs=new ArrayList<Stamp>();
        Mini5MoeContract.Request request;Stamp receipt,delivery,acceptedEffect;volatile boolean finished,accepted;boolean noteResponseClaimed;
        final Qwen4GeneralTools.RequestEvidence tools;Qwen4GeneralTools.Validated validatedTools;
        Round(Task task,CurrentObservation observation,DecisionGrammar grammar,byte[] prompt,byte[] system,
                int maximum,long timeout,Callback callback,Qwen4GeneralTools.RequestEvidence tools){
            this.tools=tools;this.task=task;this.observation=observation;this.grammar=grammar;this.prompt=prompt;this.system=system;
            this.grammarBytes=grammar.text.getBytes(StandardCharsets.UTF_8);this.maximum=maximum;this.callback=callback;
            sequence=task.rounds.size()+1;submitted=System.nanoTime();deadline=submitted+TimeUnit.MILLISECONDS.toNanos(timeout);
            directory=new File(new File(task.directory,"requests"),id);
        }
        long remainingBeforeRun()throws IOException{
            // Preserve both clocks: the per-request monotonic bound and the
            // immutable controller task deadline. Queue/preparation time is spent.
            long remaining=Math.min(TimeUnit.NANOSECONDS.toMillis(deadline-System.nanoTime()),
                    observation.taskDeadlineElapsedMillis-SystemClock.elapsedRealtime());
            need(remaining>0,"request/task budget exhausted before RUN");
            return remaining;
        }
    }
    Mini5MoeInferenceAdapter(Context context,LocalModelEngine engine,Mini5MoeWorkerDescriptor descriptor){
        if(context==null||engine==null||descriptor==null)throw new IllegalArgumentException("shared application engine and closed descriptor required");
        this.descriptor=descriptor;
        this.context=context.getApplicationContext();this.engine=engine;config=engine.configuration();
        if(Mini5MoeWorkerDescriptor.forProfile(config.profile)!=descriptor||!"npu".equals(config.compute)||config.contextTokens!=8192||config.threads!=4||config.visualObservationOnly)
            throw new IllegalArgumentException("exact explicit Mini5Moe text configuration required");
        try{files=RuntimeConfigTransaction.contextFiles(this.context);}
        catch(Exception invalid){throw new IllegalArgumentException("ordinary private App files required",invalid);}
    }
    @Override public LocalRuntimeConfig configuration(){return config;}
    @Override public boolean requiresObservedBinding(){return true;}
    @Override public long requestCompletionGraceMillis(){return 24000L;}
    @Override public synchronized void beginTask(String taskId){
        TaskCleanup.requireTaskId(taskId);if(task!=null)throw new IllegalStateException("prior Mobi task remains owned");
        LocalModelEngine.TaskExternalLease lease=engine.reserveTaskExternal(taskId);Task value=new Task(taskId,lease,files,descriptor);task=value;
        try{
            need(!value.generation.equals(taskId)&&!value.token.equals(taskId)&&!value.generation.equals(value.token)
                    &&!value.generation.equals(lease.generation()),"independent worker identities collided");
            MobiMindPrivateFiles.directory(new File(files,"runs"),false);
            MobiMindPrivateFiles.directory(value.taskDirectory,true);MobiMindPrivateFiles.directory(value.directory,true);
            MobiMindPrivateFiles.syncDirectory(value.directory.getParentFile());
            Map<String,Object> pending=base(value,"hepta.minicpm5-moe15b.app-task-pending.v1");
            pending.put("logical_task_generation",lease.generation());pending.put("scope_token",value.token);
            pending.put("automatic_retry",false);pending.put("automatic_restart",false);pending.put("external_model_used",false);
            value.pending=write(new File(value.taskDirectory,"minicpm5-moe15b-task-pending.json"),json(pending));
        }catch(Exception invalid){value.failed=true;throw new IllegalStateException("Mobi task reservation evidence failed",invalid);}
    }
    @Override public Handle prepareTask(CurrentTask binding,long deadlineElapsed,PreparationCallback callback){
        if(binding==null||callback==null)throw new IllegalArgumentException("live original task preparation required");
        final Task value=task;final Preparation preparation;
        if(value==null)throw new IllegalStateException("Mobi task has not reserved the shared process slot");
        try{
            binding.requireCurrent();
            synchronized(value){
                need(task==value&&!value.ending&&!value.failed&&!value.publicationFailed&&value.current==null
                        &&value.preparing==null&&value.originalPreparation==null&&!value.prepared&&value.session==null
                        &&value.process==null&&value.rounds.isEmpty()&&value.lease.current()&&!value.lease.isCancellationRequested(),
                        "Mobi preparation is repeated, retired or overlaps an original request");
                bindTask(value,binding.taskId,binding.ownerSha256,binding.backgroundGeneration,binding.packageName,
                        binding.displayId,binding.taskDeadlineElapsedMillis,binding.displayLeaseSha256,
                        binding.taskOwnerEvidence(),binding.displayLeaseEvidence());
                preparation=new Preparation(value,binding,deadlineElapsed,callback);
                value.preparing=preparation;value.originalPreparation=preparation;
            }
        }catch(Exception refused){value.failed=true;value.lease.cancel();throw new IllegalStateException("Mobi preparation admission refused",refused);}
        try{engine.submitTaskExternal(value.lease,new Runnable(){public void run(){executePreparation(preparation);}});}
        catch(RuntimeException rejected){
            synchronized(value){preparation.finished=true;value.failed=true;if(value.preparing==preparation)value.preparing=null;}
            value.beginFinish();value.lease.cancel();
            callback.onFailure("Mobi executor rejected original preparation",value.process==null&&!value.reserved);
        }
        return new Handle(){public void cancel(){value.beginFinish();value.lease.cancel();Mini5MoeProcessSession s=value.session;if(s!=null)s.cancel();}};
    }
    private void current(Preparation preparation)throws Exception{
        Task value=preparation.task;
        need(task==value&&value.preparing==preparation&&!value.failed&&!value.ending&&!value.finishExpired
                &&value.lease.current()&&!value.lease.isCancellationRequested()&&engine.configuration()==config,
                "current original Mobi preparation is retired");
        need(System.nanoTime()<preparation.deadline&&SystemClock.elapsedRealtime()<preparation.deadlineElapsed
                &&SystemClock.elapsedRealtime()<value.taskDeadlineElapsed,"original preparation/task deadline expired");
        CurrentTask b=preparation.binding;
        bindTask(value,b.taskId,b.ownerSha256,b.backgroundGeneration,b.packageName,b.displayId,
                b.taskDeadlineElapsedMillis,b.displayLeaseSha256,b.taskOwnerEvidence(),b.displayLeaseEvidence());
        b.requireCurrent();
        if(value.stderr!=null)need(value.stderr.length()<=LOG_LIMIT,"native stderr exceeds original bounded log");
    }
    private void executePreparation(final Preparation preparation){
        Task value=preparation.task;String failure=null;PreparedTask result=null;
        try{
            current(preparation);value.pending.verify();
            MobiMindPrivateFiles.directory(new File(value.directory,"requests"),false);
            Stamp owner=write(new File(value.directory,"preparation-owner.txt"),preparation.binding.taskOwnerEvidence());
            value.preparationOriginals.add(owner);
            Stamp lease=write(new File(value.directory,"preparation-display-lease.txt"),preparation.binding.displayLeaseEvidence());
            value.preparationOriginals.add(lease);
            Map<String,Object> pending=base(value,"hepta.minicpm5-moe15b.app-preparation-pending.v1");
            pending.put("owner_sha256",value.ownerSha);pending.put("background_generation",value.backgroundGeneration);
            pending.put("package",value.packageName);pending.put("original_owner",owner.ref());pending.put("original_display_lease",lease.ref());
            pending.put("submitted_monotonic_ns",preparation.submitted);pending.put("deadline_monotonic_ns",preparation.deadline);
            pending.put("submitted_elapsed_ms",preparation.submittedElapsed);pending.put("deadline_elapsed_ms",preparation.deadlineElapsed);
            pending.put("original_task_deadline_elapsed_ms",value.taskDeadlineElapsed);
            pending.put("observation_captured",false);pending.put("model_request_issued",false);pending.put("model_output_dispatched",false);
            Stamp original=write(new File(value.directory,"minicpm5-moe15b-preparation-pending.json"),json(pending));
            value.preparationOriginals.add(original);
            launch(value,preparation.deadline,new Currentness(){public void requireCurrent()throws Exception{current(preparation);}});
            current(preparation);need(value.session!=null&&value.session.requestsSent()==0&&value.rounds.isEmpty(),"preparation issued a model request");
            Stamp ready=write(new File(value.directory,"native-ready-frame.json"),value.session.readyOriginal());
            value.preparationOriginals.add(ready);
            Stamp maps=new Stamp(new File(value.directory,"runtime-maps-ready.txt"),262144);
            value.preparationOriginals.add(maps);
            for(Stamp stamp:value.preparationOriginals)stamp.verify();
            current(preparation);value.parent.verify();verifyAssets(value);verifyLiveChild(value);
            long finished=SystemClock.elapsedRealtime(),finishedNanos=System.nanoTime();
            need(finished<preparation.deadlineElapsed&&finishedNanos<preparation.deadline,"preparation publication deadline expired");
            Map<String,Object> prepared=base(value,"hepta.minicpm5-moe15b.app-prepared.v1");
            prepared.put("original_preparation",original.ref());prepared.put("native_ready_frame",ready.ref());
            prepared.put("native_runtime_maps_ready",maps.ref());prepared.put("worker_identity",value.identityStamp.ref());
            prepared.put("prepared_elapsed_ms",finished);prepared.put("prepared_monotonic_ns",finishedNanos);
            prepared.put("deadline_elapsed_ms",preparation.deadlineElapsed);
            prepared.put("ready_contract_valid",true);prepared.put("worker_retained_for_same_task",true);
            prepared.put("observation_captured",false);prepared.put("model_request_issued",false);
            prepared.put("model_output_dispatched",false);prepared.put("inference_success",false);prepared.put("business_completion_verified",false);
            Stamp receipt=write(new File(value.directory,"minicpm5-moe15b-prepared.json"),json(prepared));value.preparationOriginals.add(receipt);
            current(preparation);
            value.prepared=true;result=new PreparedTask(value.taskId,value.generation,receipt.sha,receipt.read.bytes.length,finished);
        }catch(Exception failed){
            failure=error(failed);value.failed=true;value.beginFinish();value.lease.cancel();cleanupChild(value);
            try{
                Map<String,Object> refused=base(value,"hepta.minicpm5-moe15b.app-preparation-refused.v1");
                refused.put("failure",failure);refused.put("cleanup_known",value.cleanupKnown);
                refused.put("observation_captured",false);refused.put("model_request_issued",false);
                refused.put("inference_success",false);refused.put("automatic_retry",false);
                value.preparationOriginals.add(write(new File(value.directory,"minicpm5-moe15b-preparation-refused.json"),json(refused)));
            }catch(Exception unrecorded){value.publicationFailed=true;value.cleanupKnown=false;}
        }finally{
            synchronized(value){preparation.finished=true;if(value.preparing==preparation)value.preparing=null;}
            try{if(result!=null)preparation.callback.onReady(result);
                else preparation.callback.onFailure(failure==null?"Mobi preparation refused":failure,value.cleanupKnown);}
            catch(RuntimeException callbackFailed){value.failed=true;value.beginFinish();value.lease.cancel();}
        }
    }
    @Override public void cancelTask(){Task value=task;if(value!=null){value.beginFinish();value.lease.cancel();
        Mini5MoeProcessSession session=value.session;if(session!=null)session.cancel();}}
    @Override public Handle generate(String prompt,String system,File image,DecisionGrammar grammar,int maximum,long timeout,Callback callback){
        throw new IllegalArgumentException("Mini5Moe requires the original controller-owned observation binding");
    }
    @Override public Handle generateBound(String prompt,String system,CurrentObservation observation,DecisionGrammar grammar,
            int maximum,long timeout,Callback callback){
        if(observation==null||grammar==null||callback==null||maximum<1||maximum>256||timeout<1000||timeout>240000)
            throw new IllegalArgumentException("actual bound text observation and bounded request required");
        ConservativeTokenBudget.bytesUpper(prompt);ConservativeTokenBudget.bytesUpper(system);
        byte[] original=prompt.getBytes(StandardCharsets.UTF_8),instruction=system.getBytes(StandardCharsets.UTF_8);
        Mini5MoeContract.text(original,256*1024);Mini5MoeContract.text(instruction,128*1024);
        final Task value=task;final Round round;
        if(value==null)throw new IllegalStateException("Mobi task has not reserved the shared process slot");
        try{
            observation.requireCurrent();
            synchronized(value){
                need(task==value&&!value.ending&&!value.failed&&!value.publicationFailed&&value.current==null&&value.preparing==null
                        &&value.lease.current()&&!value.lease.isCancellationRequested()&&value.rounds.size()<Mini5MoeContract.MAX_REQUESTS,
                        "Mobi task is retired or has an overlapping request");
                bind(value,observation,grammar);
                // The controller sampled this relative budget before copying and
                // binding the full prompt. Resample inside its original absolute deadline.
                long remaining=observation.taskDeadlineElapsedMillis-SystemClock.elapsedRealtime();
                long admittedTimeout=Math.min(timeout,remaining);
                need(admittedTimeout>=1000,"original task budget exhausted before request admission");
                Qwen4GeneralTools.RequestEvidence tools=config.profile.qwen4CompactV2()?
                        Qwen4GeneralTools.request(config,value.taskId,prompt,system,observation,grammar):null;
                round=new Round(value,observation,grammar,original,instruction,maximum,admittedTimeout,callback,tools);
                need(!round.id.equals(value.taskId)&&!round.id.equals(value.generation)&&!round.id.equals(value.token),"request identity collided");
                value.current=round;value.rounds.add(round);
            }
        }catch(Exception refused){value.failed=true;value.lease.cancel();throw new IllegalStateException("Mobi request admission refused",refused);}
        try{engine.submitTaskExternal(value.lease,new Runnable(){public void run(){execute(round);}});}
        catch(RuntimeException rejected){
            synchronized(value){round.finished=true;value.failed=true;if(value.current==round)value.current=null;}
            value.beginFinish();value.lease.cancel();
            // No worker was dispatched by this rejected Runnable. The original
            // task finisher still records/reconciles any child from prior rounds.
            callback.onFailure("Mobi executor rejected original request",value.process==null&&!value.reserved);
        }
        return new Handle(){public void cancel(){value.beginFinish();value.lease.cancel();Mini5MoeProcessSession s=value.session;if(s!=null)s.cancel();}};
    }
    interface NoteCallback {
        void onResponse(NoteResponse response);
        void onFailure(String error,boolean cleanupKnown);
    }
    /** One accepted live round. No JSON constructor or Android input authority. */
    static final class NoteResponse {
        private final Mini5MoeInferenceAdapter adapter;
        private final Task task;
        private final Round round;
        private final CurrentTask originalTask;
        final String modelRunId,rawText,appReceiptSha256;
        private NoteResponse(Mini5MoeInferenceAdapter adapter,Task task,Round round,CurrentTask originalTask)throws Exception{
            this.adapter=adapter;this.task=task;this.round=round;this.originalTask=originalTask;
            modelRunId=round.id;rawText=MobiMindContract.utf8(round.outputs.get(1).read.bytes);
            appReceiptSha256=round.receipt.sha;
        }
        void requireCurrent(CurrentTask sameTask,CurrentObservation observation,DecisionGrammar grammar,
                String originalPrompt,String originalSystem)throws Exception{
            need(sameTask==originalTask&&observation==round.observation&&grammar==round.grammar,
                    "original Mini note task/observation/grammar object differs");
            adapter.requireNoteTask(originalTask);originalTask.requireCurrent();
            synchronized(task){
                need(adapter.task==task&&task.rounds.size()==1&&task.rounds.get(0)==round
                        &&task.current==null&&task.preparing==null&&task.accepted==1&&round.sequence==1
                        &&round.finished&&round.accepted&&round.noteResponseClaimed&&round.tools==null
                        &&round.request!=null&&round.receipt!=null&&round.delivery!=null
                        &&round.outputs.size()==4&&round.inputs.size()==8
                        &&round.maximum==GeneralAppMini5NoteProposal.MAX_TOKENS
                        &&GeneralAppMini5NoteProposal.SCHEMA.equals(grammar.schema)
                        &&originalPrompt!=null&&originalSystem!=null
                        &&Arrays.equals(round.prompt,originalPrompt.getBytes(StandardCharsets.UTF_8))
                        &&Arrays.equals(round.system,originalSystem.getBytes(StandardCharsets.UTF_8))
                        &&Arrays.equals(round.grammarBytes,grammar.text.getBytes(StandardCharsets.UTF_8)),
                        "original accepted first Mini note round differs");
            }
            // Historical model-input binding, not a claim that the old AX remains fresh.
            bind(task,observation,grammar);
            for(Stamp stamp:round.inputs)stamp.verify();for(Stamp stamp:round.outputs)stamp.verify();
            round.receipt.verify();round.delivery.verify();
            Mini5MoeContract.receipt(round.outputs.get(0).read.bytes,round.request,task.identity.leaderPid,
                    round.outputs.get(1).read.bytes,round.outputs.get(2).read.bytes,round.outputs.get(3).read.bytes);
            need(rawText.equals(MobiMindContract.utf8(round.outputs.get(1).read.bytes))
                    &&modelRunId.equals(round.id)&&appReceiptSha256.equals(round.receipt.sha),"Mini note response bytes changed");
            task.parent.verify();verifyAssets(task);verifyLiveChild(task);adapter.requireNoteTask(originalTask);
        }
        JSONObject evidence(){
            return new JSONObject().put("model_run_id",modelRunId).put("worker_generation",task.generation)
                    .put("worker_pid",task.identity.leaderPid).put("app_uid",task.parent.uid)
                    .put("request_sequence",round.sequence).put("model_maximum_tokens",round.maximum)
                    .put("app_receipt",new JSONObject(round.receipt.ref())).put("app_delivery",new JSONObject(round.delivery.ref()))
                    .put("native_receipt",new JSONObject(round.outputs.get(0).ref()))
                    .put("native_raw",new JSONObject(round.outputs.get(1).ref()))
                    .put("native_formatted_prompt",new JSONObject(round.outputs.get(2).ref()))
                    .put("native_input_ids",new JSONObject(round.outputs.get(3).ref()))
                    .put("original_inputs",new org.json.JSONArray(references(round.inputs)))
                    .put("native_contract_valid",true).put("native_done_validated_before_live_callback",true)
                    .put("first_accepted_model_round",true).put("worker_retained_for_same_task",true)
                    .put("serialized_response_is_authority",false).put("grants_current_input_authority",false);
        }
    }

    void requireNoteTask(CurrentTask original)throws Exception{
        Task value=task;
        need(GeneralAppMini5NoteProposal.configured(config)&&descriptor==Mini5MoeWorkerDescriptor.MINICPM5_MOE15B
                &&original!=null&&value!=null&&value.originalPreparation!=null
                &&value.originalPreparation.binding==original&&value.originalPreparation.finished&&value.prepared
                &&value.preparing==null&&!value.failed&&!value.ending&&!value.finishExpired&&!value.publicationFailed
                &&value.lease.current()&&!value.lease.isCancellationRequested()&&engine.configuration()==config
                &&value.session!=null&&value.identity!=null&&value.process!=null&&value.process.isAlive()
                &&value.lease.ownsRequest(value.generation,value.token,value.cancellation,value.process)
                &&SystemClock.elapsedRealtime()<value.taskDeadlineElapsed,"original prepared Mini note task retired");
        original.requireCurrent();
        bindTask(value,original.taskId,original.ownerSha256,original.backgroundGeneration,original.packageName,
                original.displayId,original.taskDeadlineElapsedMillis,original.displayLeaseSha256,
                original.taskOwnerEvidence(),original.displayLeaseEvidence());
    }
    Handle generateNoteBound(final CurrentTask original,String prompt,String system,
            final CurrentObservation observation,final DecisionGrammar grammar,int maximum,long timeout,
            final NoteCallback callback)throws Exception{
        requireNoteTask(original);final Task value=task;
        need(callback!=null&&observation!=null&&grammar!=null&&GeneralAppMini5NoteProposal.SCHEMA.equals(grammar.schema)
                &&maximum==GeneralAppMini5NoteProposal.MAX_TOKENS&&timeout>=1000&&timeout<=85000,
                "bounded original Mini note request required");
        synchronized(value){need(value.rounds.isEmpty()&&value.current==null&&value.accepted==0,
                "Mini note proposal must be the original first model request");}
        original.requireCurrent();observation.requireCurrent();
        return generateBound(prompt,system,observation,grammar,maximum,timeout,new Callback(){
            public void onSuccess(String raw,String id){
                try{
                    requireNoteTask(original);final Round accepted;
                    synchronized(value){
                        need(task==value&&value.rounds.size()==1&&value.current==null&&value.accepted==1,
                                "Mini note original round count changed");
                        accepted=value.rounds.get(0);
                        need(accepted.finished&&accepted.accepted&&!accepted.noteResponseClaimed
                                &&accepted.id.equals(id)&&accepted.observation==observation&&accepted.grammar==grammar
                                &&accepted.outputs.size()==4&&accepted.receipt!=null&&accepted.delivery!=null,
                                "Mini note callback is not the original accepted round");
                        accepted.noteResponseClaimed=true;
                    }
                    NoteResponse response=new NoteResponse(Mini5MoeInferenceAdapter.this,value,accepted,original);
                    need(response.rawText.equals(raw),"Mini note callback differs from original native raw bytes");
                    response.requireCurrent(original,observation,grammar,prompt,system);callback.onResponse(response);
                }catch(Exception failure){callback.onFailure(error(failure),false);}
            }
            public void onFailure(String error,boolean cleanupKnown){callback.onFailure(error,cleanupKnown);}
        });
    }

    private static void bind(Task task,CurrentObservation observation,DecisionGrammar grammar)throws Exception{
        need(task.taskId.equals(observation.taskId)&&grammar.authorization!=null&&task.taskId.equals(grammar.authorization.taskId)
                &&observation.observationId.equals(grammar.observationId)&&observation.packageName.equals(grammar.currentPackage)
                &&observation.ownerSha256.equals(grammar.authorization.authorization.instructionSha256)
                &&observation.ownerSha256.equals(Mini5MoeContract.hash(observation.taskOwnerEvidence()))
                &&observation.observationSha256.equals(Mini5MoeContract.hash(observation.observationEvidence()))
                &&observation.displayLeaseSha256.equals(Mini5MoeContract.hash(observation.displayLeaseEvidence()))
                &&grammar.sha256.equals(Mini5MoeContract.hash(grammar.text.getBytes(StandardCharsets.UTF_8))),
                "original owner, observation or grammar binding differs");
        grammar.authorization.authorization.requireOwner(MobiMindContract.utf8(observation.taskOwnerEvidence()));
        bindTask(task,observation.taskId,observation.ownerSha256,observation.backgroundGeneration,observation.packageName,
                observation.displayId,observation.taskDeadlineElapsedMillis,observation.displayLeaseSha256,
                observation.taskOwnerEvidence(),observation.displayLeaseEvidence());
    }
    private static void bindTask(Task task,String taskId,String ownerSha,String generation,String packageName,
            int display,long deadline,String leaseSha,byte[] owner,byte[] lease)throws Exception{
        need(task.taskId.equals(taskId)&&ownerSha.equals(Mini5MoeContract.hash(owner))
                &&leaseSha.equals(Mini5MoeContract.hash(lease)),"original task owner/display binding differs");
        if(task.ownerSha==null){task.ownerSha=ownerSha;task.backgroundGeneration=generation;task.packageName=packageName;
            task.leaseSha=leaseSha;task.displayId=display;task.taskDeadlineElapsed=deadline;}
        else need(task.ownerSha.equals(ownerSha)&&task.backgroundGeneration.equals(generation)&&task.packageName.equals(packageName)
                &&task.leaseSha.equals(leaseSha)&&task.displayId==display&&task.taskDeadlineElapsed==deadline,
                "task migrated to another owner/display/package/deadline");
    }
    private void current(Round round)throws Exception{
        Task value=round.task;need(task==value&&value.current==round&&!value.failed&&!value.ending&&!value.finishExpired
                &&value.lease.current()&&!value.lease.isCancellationRequested()&&engine.configuration()==config,
                "current original Mobi runtime task is retired");
        need(System.nanoTime()<round.deadline&&SystemClock.elapsedRealtime()<value.taskDeadlineElapsed,"original request/task deadline expired");
        bind(value,round.observation,round.grammar);round.observation.requireCurrent();
        if(value.stderr!=null)need(value.stderr.length()<=LOG_LIMIT,"native stderr exceeds original bounded log");
    }
    private void execute(Round round){
        Task value=round.task;String failure=null;String rawText=null;
        try{
            current(round);value.pending.verify();
            MobiMindPrivateFiles.directory(new File(value.directory,"requests"),false);
            MobiMindPrivateFiles.directory(round.directory,true);
            round.inputs.add(write(new File(round.directory,"prompt.txt"),round.prompt));
            round.inputs.add(write(new File(round.directory,"system.txt"),round.system));
            round.inputs.add(write(new File(round.directory,"grammar.gbnf"),round.grammarBytes));
            round.inputs.add(write(new File(round.directory,"observation.json"),round.observation.observationEvidence()));
            round.inputs.add(write(new File(round.directory,"owner.txt"),round.observation.taskOwnerEvidence()));
            round.inputs.add(write(new File(round.directory,"display-lease.txt"),round.observation.displayLeaseEvidence()));
            if(round.tools!=null){
                round.inputs.add(write(new File(round.directory,"tool-dialogue.txt"),round.tools.dialogue()));
                round.inputs.add(write(new File(round.directory,"controller-grammar.gbnf"),round.tools.controllerGrammar()));
            }
            Map<String,Object> pending=base(value,"hepta.minicpm5-moe15b.app-request-pending.v1");
            pending.put("request_id",round.id);pending.put("request_sequence",round.sequence);
            pending.put("original_request_submitted_monotonic_ns",round.submitted);pending.put("original_request_deadline_monotonic_ns",round.deadline);
            pending.put("original_task_deadline_elapsed_ms",value.taskDeadlineElapsed);pending.put("model_output_dispatched",false);
            round.inputs.add(write(new File(round.directory,"app-pending.json"),json(pending)));
            if(value.session==null)launch(value,round.deadline,new Currentness(){public void requireCurrent()throws Exception{current(round);}});
            current(round);value.parent.verify();verifyAssets(value);memory(value,"before_run",descriptor.runtimeAvailableBytes);
            long remaining=round.remainingBeforeRun();
            round.request=new Mini5MoeContract.Request(value.protocol,round.id,round.sequence,round.observation.observationSha256,
                    round.prompt,round.system,round.grammarBytes,round.maximum,Math.min(600000,remaining),
                    round.tools==null?null:round.tools.dialogue(),round.tools==null?null:round.tools.controllerGrammar());
            round.inputs.add(write(new File(round.directory,"app-run.json"),Mini5MoeContract.json(round.request.message())));
            current(round);Map<String,Object> done=value.session.exchange(round.request,round.deadline);
            current(round);value.parent.verify();verifyAssets(value);
            Stamp nativeReceipt=new Stamp(new File(round.directory,"receipt.json"),65536);
            Stamp raw=new Stamp(new File(round.directory,"raw.txt"),1024*1024);
            Stamp formatted=new Stamp(new File(round.directory,"formatted-prompt.txt"),512*1024);
            Stamp ids=new Stamp(new File(round.directory,"input-ids.json"),128*1024);
            round.outputs.add(nativeReceipt);round.outputs.add(raw);round.outputs.add(formatted);round.outputs.add(ids);
            Map<String,Object> receipt=Mini5MoeContract.receipt(nativeReceipt.read.bytes,round.request,value.identity.leaderPid,
                    raw.read.bytes,formatted.read.bytes,ids.read.bytes);
            Mini5MoeContract.done(done,round.request,nativeReceipt.read.bytes,raw.read.bytes,
                    Mini5MoeContract.integer(receipt.get("total_prompt_tokens")),Mini5MoeContract.integer(receipt.get("generated_tokens")));
            Stamp normalization=null;
            if(round.tools!=null){
                for(String name:new String[]{"prompt-segments.json","tokenizer-evidence.json","generated-token-events.json",
                        "tool-sdk-grammar.json","normalized-action.json"})
                    round.outputs.add(new Stamp(new File(round.directory,name),524288));
                round.validatedTools=round.tools.verify(round.directory,round.id,nativeReceipt.read.bytes,raw.read.bytes,formatted.read.bytes);
                normalization=write(new File(round.directory,"tool-normalization.json"),round.validatedTools.normalizationEvidence());
                round.outputs.add(normalization);
            }
            for(Stamp stamp:round.inputs)stamp.verify();for(Stamp stamp:round.outputs)stamp.verify();
            memory(value,"after_run",descriptor.runtimeAvailableBytes);current(round);
            need(value.lease.ownsRequest(value.generation,value.token,value.cancellation,value.process)&&value.process.isAlive(),"native generation is no longer held");
            Map<String,Object> app=base(value,"hepta.minicpm5-moe15b.app-request.v1");
            app.put("request_id",round.id);app.put("request_sequence",round.sequence);app.put("native_receipt",nativeReceipt.ref());
            app.put("original_inputs",references(round.inputs));app.put("native_outputs",references(round.outputs));
            if(round.validatedTools!=null)app.put("qwen4_tools",round.validatedTools.appEvidence(round.directory,normalization.read.bytes));
            app.put("original_request_deadline_monotonic_ns",round.deadline);app.put("accepted_monotonic_ns",System.nanoTime());
            app.put("native_contract_valid",true);app.put("worker_retained_for_same_task",true);
            app.put("generation_cleanup_proven",false);app.put("external_model_used",false);app.put("model_output_dispatched",false);
            round.receipt=write(new File(round.directory,"app-receipt.json"),json(app));
            current(round);
            Map<String,Object> delivery=base(value,"hepta.minicpm5-moe15b.app-request-delivery.v1");
            delivery.put("request_id",round.id);delivery.put("app_receipt",round.receipt.ref());delivery.put("success_admitted",true);
            delivery.put("model_output_dispatched",false);delivery.put("business_completion_verified",false);
            round.delivery=write(new File(round.directory,"app-delivery.json"),json(delivery));
            current(round);rawText=MobiMindContract.utf8(raw.read.bytes);round.accepted=true;value.accepted++;
        }catch(Exception failed){
            failure=error(failed);value.failed=true;value.beginFinish();value.lease.cancel();
            cleanupChild(value);
            try{
                Map<String,Object> refusal=base(value,"hepta.minicpm5-moe15b.app-request-refused.v1");
                refusal.put("request_id",round.id);refusal.put("request_sequence",round.sequence);refusal.put("failure",failure);
                refusal.put("success_delivered",false);refusal.put("cleanup_known",value.cleanupKnown);refusal.put("automatic_retry",false);
                round.delivery=write(new File(round.directory,"app-refusal.json"),json(refusal));
            }catch(Exception unrecorded){value.publicationFailed=true;value.cleanupKnown=false;}
        }finally{
            synchronized(value){round.finished=true;if(value.current==round)value.current=null;}
            try{if(round.accepted)round.callback.onSuccess(rawText,round.id);else round.callback.onFailure(failure==null?"Mobi request refused":failure,value.cleanupKnown);}
            catch(RuntimeException callbackFailed){value.failed=true;value.beginFinish();value.lease.cancel();}
        }
    }
    /** Record returned controller evidence only. This method never dispatches,
     * replays, extends the model request deadline or reopens its retired observation. */
    @Override public void recordAcceptedEffect(String expectedTask,String modelRunId,byte[] originalEffect)throws Exception{
        TaskCleanup.requireTaskId(expectedTask);TaskCleanup.requireTaskId(modelRunId);
        if(!config.profile.qwen4CompactV2()||originalEffect==null||originalEffect.length==0||originalEffect.length>65536)
            throw new IllegalArgumentException("bounded actual Qwen4 effect required");
        final Task value=task;
        if(value==null)throw new IllegalStateException("accepted effect has no retained task");
        synchronized(value){
            need(task==value&&expectedTask.equals(value.taskId)&&!value.ending&&!value.failed&&!value.publicationFailed
                    &&!value.finishExpired&&value.current==null&&value.preparing==null
                    &&value.lease.current()&&!value.lease.isCancellationRequested()&&engine.configuration()==config
                    &&SystemClock.elapsedRealtime()<value.taskDeadlineElapsed&&!value.rounds.isEmpty(),
                    "original task is not current for accepted-effect evidence");
            Round round=value.rounds.get(value.rounds.size()-1);
            need(round.id.equals(modelRunId)&&round.finished&&round.accepted&&round.validatedTools!=null
                    &&round.acceptedEffect==null&&round.receipt!=null&&round.delivery!=null,
                    "effect must name the last accepted original Qwen4 request exactly once");
            try{
                value.parent.verify();verifyAssets(value);verifyLiveChild(value);
                need(value.lease.ownsRequest(value.generation,value.token,value.cancellation,value.process),
                        "accepted effect lost the same owned native generation");
                round.receipt.verify();round.delivery.verify();
                byte[] exact=round.validatedTools.takeAcceptedEffect(expectedTask,modelRunId,originalEffect);
                round.acceptedEffect=write(new File(round.directory,"accepted-effect.json"),exact);
                round.acceptedEffect.verify();round.outputs.add(round.acceptedEffect);
                need(task==value&&value.lease.current()&&!value.lease.isCancellationRequested()
                        &&engine.configuration()==config&&SystemClock.elapsedRealtime()<value.taskDeadlineElapsed,
                        "original task retired while recording the returned effect");
            }catch(Exception failed){value.failed=true;value.beginFinish();value.lease.cancel();throw failed;}
        }
    }
    private void launch(final Task value,long deadline,final Currentness authority)throws Exception{
        descriptor.requireBuilt();authority.requireCurrent();
        need(Os.sysconf(OsConstants._SC_PAGESIZE)==Mini5MoePins.TARGET_PAGE_SIZE_BYTES,
                "Mini5Moe vendor backend requires the observed 4096-byte page device");
        PackageInfo info=context.getPackageManager().getPackageInfo(context.getPackageName(),PackageManager.GET_PERMISSIONS);
        if(info.requestedPermissions!=null)for(String permission:info.requestedPermissions)
            need(!"android.permission.INTERNET".equals(permission),"local candidate must not declare Internet permission");
        need(context.getApplicationInfo().uid==android.os.Process.myUid(),"ordinary application UID differs");
        File model=new File(files,descriptor.modelDirectory);descriptor.requireBundleLayout(model);
        for(Mini5MoePins.FilePin pin:descriptor.modelFiles())value.assets.add(new Asset(new File(model,pin.path),pin.bytes,true));
        File nativeDir=new File(context.getApplicationInfo().nativeLibraryDir);
        need(nativeDir.equals(nativeDir.getCanonicalFile())&&nativeDir.isDirectory()&&nativeDir.getPath().startsWith("/data/app/"),"installed APK native directory required");
        value.runner=new File(nativeDir,descriptor.worker);
        for(Mini5MoePins.FilePin pin:Mini5MoePins.runtimeFiles()){
            need(pin.path.matches("libm(?:511(?:-base|-cpu|-hexagon|-htp-v79)?|511a(?:-common)?|511[ot]|55)\\.so"),"non-Mobi dependency namespace refused");
            Asset asset=new Asset(new File(nativeDir,pin.path),pin.bytes,false);hashAsset(asset,pin.sha256,value);value.assets.add(asset);
        }
        Asset worker=new Asset(value.runner,descriptor.workerBytes,false);hashAsset(worker,descriptor.workerSha256,value);value.assets.add(worker);
        memory(value,"before_launch",descriptor.admissionAvailableBytes);authority.requireCurrent();
        value.parent=Parent.read();value.protocol=new Mini5MoeContract.Task(descriptor,value.taskId,value.generation,value.parent.uid,value.parent.pid,
                value.displayId,value.leaseSha,Mini5MoePins.RUNTIME_MANIFEST_SHA256);
        value.scope=new OwnedGenerationScope(files,value.runner,value.generation,value.taskId,value.token);
        value.cancellation=value.lease.prepareRequest(value.generation,value.token);value.reserved=true;
        File stdout=new File(value.directory,"control.ndjson");value.stderr=new File(value.directory,"stderr.log");
        MobiMindPrivateFiles.writeNew(stdout,new byte[0]);MobiMindPrivateFiles.writeNew(value.stderr,new byte[0]);
        long taskRemaining=value.taskDeadlineElapsed-SystemClock.elapsedRealtime();need(taskRemaining>0&&taskRemaining<=900000,"original task budget required");
        List<String> argv=Arrays.asList(value.runner.getPath(),descriptor.workerArgument,files.getPath(),value.generation,value.taskId,
                Integer.toString(value.parent.pid),Integer.toString(value.parent.uid),Integer.toString(value.displayId),value.leaseSha,"8192",Long.toString(taskRemaining));
        ProcessBuilder builder=new ProcessBuilder(argv).directory(value.directory).redirectError(value.stderr);
        Map<String,String> env=builder.environment();value.scope.initialEnvironment(env);
        String[] expected={"v1",value.taskId,value.generation,value.token,Long.toString(value.parent.start),value.parent.boot};
        for(int i=0;i<expected.length;i++)need(expected[i].equals(env.get(WorkerGenerationProof.ENVIRONMENT[i])),"independent parent/scope differs");
        env.put("LD_LIBRARY_PATH",nativeDir.getPath()+":/vendor/lib64");env.put("HEPTA_LOCAL_NATIVE_LIB_DIR",nativeDir.getPath());
        env.put("ADSP_LIBRARY_PATH",nativeDir.getPath()+";/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp");
        env.put("TMPDIR",value.directory.getPath());
        for(String name:new String[]{"LD_PRELOAD","LD_AUDIT","GENIEX_PLUGIN_PATH","GENIEX_QAIRT_LIB"})env.remove(name);
        Map<String,Object> launch=base(value,"hepta.minicpm5-moe15b.app-launch.v1");launch.put("argv",argv);launch.put("task_timeout_is_not_deadline_extension",true);
        launch.put("model_manifest_sha256",descriptor.modelManifestSha256);launch.put("text_subset_members",descriptor.modelFiles().length);
        launch.put("runtime_manifest_sha256",Mini5MoePins.RUNTIME_MANIFEST_SHA256);launch.put("worker_sha256",descriptor.workerSha256);
        launch.put("complete_ram_peak_measured",false);write(new File(value.directory,"app-launch.json"),json(launch));
        try(Mini5MoeControlPipe controlPipe=new Mini5MoeControlPipe(value.protocol)){
            controlPipe.redirect(builder);
            authority.requireCurrent();value.parent.verify();verifyAssets(value);
            value.process=builder.start();value.cancellation.attach(value.process,value.generation,value.taskId);value.lease.attach(value.process,value.cancellation);
            value.scope.bindLeaderForce(value.process,value.cancellation);
            InputStream controlInput=controlPipe.reader(builder,value.process,value.protocol);boolean transferred=false;
            try{
                value.session=new Mini5MoeProcessSession(value.process,value.protocol,value.cancellation,new FileOutputStream(stdout,false),
                new Mini5MoeProcessSession.Guard(){public void requireCurrent()throws Exception{
                    need(task==value&&!value.ending&&!value.failed&&value.lease.current()&&!value.lease.isCancellationRequested()
                            &&engine.configuration()==config&&SystemClock.elapsedRealtime()<value.taskDeadlineElapsed,
                            "original Mobi task retired while awaiting native progress");
                    need(value.stderr.length()<=LOG_LIMIT,"native stderr exceeded bounded task log");
                }},controlInput);transferred=true;
            }finally{if(!transferred)controlInput.close();}
        }
        value.session.ready(deadline,new Mini5MoeProcessSession.ReadyIdentity(){public long verify(Map<String,Object> ready)throws Exception{
            authority.requireCurrent();value.parent.verify();value.identityStamp=new Stamp(new File(value.directory,"worker-generation.identity"),WorkerGenerationProof.IDENTITY_LIMIT);
            value.identity=WorkerGenerationProof.identity(value.identityStamp.read.bytes,value.parent.expected(value));
            verifyLiveChild(value);return value.identity.leaderPid;
        }});
        memory(value,"ready",descriptor.runtimeAvailableBytes);authority.requireCurrent();
    }
    private static void hashAsset(Asset asset,String expected,Task task)throws Exception{
        need(Mini5MoeContract.sha(expected),"actual built runtime hash required");MessageDigest digest=MessageDigest.getInstance("SHA-256");
        try(FileInputStream input=new FileInputStream(asset.file)){byte[] buffer=new byte[65536];int n;
            while((n=input.read(buffer))!=-1){need(!task.lease.isCancellationRequested(),"runtime verification cancelled");digest.update(buffer,0,n);}}
        StringBuilder hex=new StringBuilder(64);for(byte b:digest.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        need(expected.equals(hex.toString()),"installed runtime SHA differs");asset.verify();
    }
    private static void verifyAssets(Task task)throws Exception{for(Asset file:task.assets)file.verify();if(task.identityStamp!=null)task.identityStamp.verify();}
    private static void verifyLiveChild(Task task)throws Exception{
        need(task.identity!=null&&task.process!=null&&task.process.isAlive(),"live original child required");long pid=task.identity.leaderPid;
        need(WorkerGenerationProof.procStart(proc(new File("/proc/"+pid+"/stat"),8192),pid)==task.identity.leaderStart,"scoped worker PID lifetime changed");
        String status=new String(proc(new File("/proc/"+pid+"/status"),65536),StandardCharsets.US_ASCII);
        boolean uid=false,parent=false;for(String line:status.split("\n")){
            if(line.startsWith("Uid:")){String[] fields=line.substring(4).trim().split("\\s+");uid=fields.length==4;
                for(String field:fields)uid&=Integer.toString(task.parent.uid).equals(field);}
            if(line.startsWith("PPid:"))parent=Integer.toString(task.parent.pid).equals(line.substring(5).trim());
        }need(uid&&parent,"worker is not the actual App-UID child");
    }
    private void memory(Task task,String phase,long threshold)throws Exception{
        Object service=context.getSystemService(Context.ACTIVITY_SERVICE);need(service instanceof ActivityManager,"ActivityManager unavailable");
        ActivityManager manager=(ActivityManager)service;ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();manager.getMemoryInfo(info);
        MemoryAvailability memory=MemoryAvailability.read(info.availMem,info.totalMem,info.lowMemory);
        Map<String,Object> record=new LinkedHashMap<String,Object>();record.put("phase",phase);record.put("elapsed_ms",SystemClock.elapsedRealtime());
        record.put("activity_manager_available_bytes",info.availMem);record.put("activity_manager_total_bytes",info.totalMem);
        record.put("kernel_available_bytes",memory.kernelAvailable);record.put("kernel_total_bytes",memory.kernelTotal);
        record.put("low_memory",info.lowMemory);record.put("source",memory.source);record.put("minimum_required_bytes",threshold);
        record.put("dsp_attributed_bytes_measured",false);record.put("complete_ram_peak_measured",false);
        try{
            int child=task.identity==null?-1:(int)task.identity.leaderPid;if(child>1)verifyLiveChild(task);
            int[] pids=child>1?new int[]{android.os.Process.myPid(),child}:new int[]{android.os.Process.myPid()};
            Debug.MemoryInfo[] samples=manager.getProcessMemoryInfo(pids);need(samples!=null&&samples.length==pids.length,"PSS sample count differs");
            List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();for(int i=0;i<pids.length;i++){
                Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("pid",pids[i]);row.put("role",i==0?"app_parent":"owned_worker");
                row.put("pss_bytes",((long)samples[i].getTotalPss())*1024L);rows.add(row);}
            record.put("process_pss",rows);record.put("process_pss_readable",true);
            if(child>1){verifyLiveChild(task);
                try{String maps=new String(proc(new File("/proc/"+child+"/maps"),1024*1024),StandardCharsets.UTF_8);
                    List<String> dsp=new ArrayList<String>();for(String line:maps.split("\n"))
                        if((line.contains("adsprpc")||line.contains("fastrpc")||line.contains("/dev/ion")||line.contains("/dev/dma_heap"))&&dsp.size()<64)dsp.add(line);
                    record.put("dsp_related_mapping_lines",dsp);record.put("dsp_mapping_readable",true);
                }catch(Exception unavailable){record.put("dsp_mapping_readable",false);record.put("dsp_mapping_error",unavailable.getClass().getSimpleName());}}
        }catch(Exception unavailable){record.put("process_pss_readable",false);record.put("process_pss_error",unavailable.getClass().getSimpleName());}
        record.put("dsp_mapping_is_not_allocation_accounting",true);task.memory.add(record);
        need("valid".equals(memory.kernelStatus)&&memory.admits(threshold),"actual kernel MemAvailable below Mobi admission/runtime reserve");
    }
    private void cleanupChild(Task value){
        synchronized(value){if(value.cleanupAttempted)return;value.cleanupAttempted=true;value.beginFinish();}
        String failure=null;
        try{
            if(value.process==null)value.cleanupKnown=true;
            else{
                value.cancellation.attach(value.process,value.generation,value.taskId);
                OwnedWorkerCancellation.Exit exit=value.session==null?value.cancellation.awaitCancellation():value.session.finish();
                value.directExit=exit.observed;value.exit=exit.code;
                if(value.directExit&&value.session!=null){
                    try{value.controlReaderDrain=value.session.retainedDrain(value.finishDeadline);}
                    catch(Exception pendingReader){failure="control_reader: "+error(pendingReader);}
                }
                if(value.directExit&&value.scope!=null&&value.lease.ownsRequest(value.generation,value.token,value.cancellation,value.process))
                    value.generationCleanup=value.scope.finish(true,value.finishSubmitted,value.finishDeadline);
                value.cleanupKnown=value.directExit&&value.generationCleanup!=null&&value.generationCleanup.known
                        &&(value.session==null||value.controlReaderDrain!=null);
                if(value.parent!=null)value.parent.verify();
                try{
                    need(value.identity!=null&&value.session!=null&&value.directExit,"native identity and actual exit required");
                    value.nativeTerminal=new Stamp(new File(value.directory,descriptor.nativeTerminalFile),65536);
                    Map<String,Object> terminal=Mini5MoeContract.terminal(value.nativeTerminal.read.bytes,value.protocol,value.identity.leaderPid,
                            value.session.requestsSent(),value.accepted,value.exit.intValue());
                    Mini5MoeContract.terminalFrame(value.session.terminal(value.finishDeadline),value.protocol,value.nativeTerminal.read.bytes,
                            (String)terminal.get("status"),(String)terminal.get("error"));value.nativeTerminal.verify();
                    value.nativeMemory=new Stamp(new File(value.directory,"memory.ndjson"),LOG_LIMIT);
                    value.controlTrace=new Stamp(new File(value.directory,"control.ndjson"),1024*1024);
                    value.nativeTerminalValid=true;
                }catch(Exception invalid){failure=(failure==null?"":failure+"; ")+"native_terminal: "+error(invalid);value.nativeTerminalValid=false;}
            }
            value.cleanupKnown&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired;
            Map<String,Object> terminal=base(value,"hepta.minicpm5-moe15b.app-worker-terminal.v1");
            terminal.put("process_started",value.process!=null);terminal.put("direct_process_exit_observed",value.directExit);
            terminal.put("exit_code",value.exit);terminal.put("cleanup_known",value.cleanupKnown);
            terminal.put("native_terminal_valid",value.nativeTerminalValid);terminal.put("failure",failure);
            terminal.put("native_terminal",value.nativeTerminal==null?null:value.nativeTerminal.ref());
            terminal.put("native_memory",value.nativeMemory==null?null:value.nativeMemory.ref());
            terminal.put("control_trace",value.controlTrace==null?null:value.controlTrace.ref());
            terminal.put("control_reader_created",value.session!=null);terminal.put("control_reader_drain",value.controlReaderDrain);
            terminal.put("generation_cleanup",value.generationCleanup==null?null:value.generationCleanup.evidence);
            org.json.JSONObject leaderForce=value.scope==null?null:value.scope.leaderForceEvidence();
            if(leaderForce!=null)terminal.put("leader_force",leaderForce);
            terminal.put("finisher_submitted_monotonic_ns",value.finishSubmitted);terminal.put("finisher_deadline_monotonic_ns",value.finishDeadline);
            terminal.put("automatic_retry",false);terminal.put("external_model_used",false);
            value.workerTerminal=write(new File(value.directory,"minicpm5-moe15b-worker-terminal.json"),json(terminal));
            value.cleanupKnown&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired;
            // Keep this exact child reservation until the task aggregate is durable.
            // A publication crossing the original deadline must remain recoverable.
        }catch(Exception unrecorded){value.cleanupKnown=false;value.publicationFailed=true;}
    }
    private TaskCleanup observeUnknownEnd(Task value,TaskCleanup proof,String kind,String failure){
        if(proof.cleanupKnown)return proof;
        synchronized(value){
            if(value.endObservation!=null)return proof;
            try{
                String why=failure==null?null:failure.substring(0,Math.min(512,failure.length()));
                Map<String,Object> record=Mini5MoeLateRecovery.endObservation(
                        base(value,"hepta.minicpm5-moe15b.app-end-observation.v1"),proof,kind,why,
                        value.finishSubmitted,value.finishDeadline,System.nanoTime(),value.finisher!=null&&value.finisher.isDone(),
                        value.aggregate==null?null:value.aggregate.ref(),value.workerTerminal==null?null:value.workerTerminal.ref());
                value.endObservation=write(new File(value.directory,"minicpm5-moe15b-end-observation.json"),json(record));
            }catch(Exception missing){value.publicationFailed=true;}
        }
        return proof;
    }
    @Override public TaskCleanup endTask(){Task value=task;return value==null?(lastCleanup==null?TaskCleanup.noWorker():lastCleanup):endTask(value.taskId);}
    @Override public TaskCleanup endTask(String expectedTask){
        TaskCleanup.requireTaskId(expectedTask);final Task value=task;
        if(value==null)return lastCleanup!=null&&expectedTask.equals(lastCleanup.taskId)?lastCleanup:TaskCleanup.noWorker(expectedTask);
        if(!expectedTask.equals(value.taskId))throw new IllegalStateException("another task owns the Mobi worker");
        try{
            synchronized(value){
                if(value.cleanup!=null)return observeUnknownEnd(value,value.cleanup,"terminal_return",null);value.ending=true;value.lease.endRequests();value.beginFinish();
                if(value.current!=null&&!value.current.finished||value.preparing!=null&&!value.preparing.finished)value.lease.cancel();
                if(value.finisher==null)value.finisher=engine.submitTaskExternal(value.lease,new Runnable(){public void run(){finishTask(value);}});
            }
            value.finisher.get(Math.max(0,value.finishDeadline-System.nanoTime()),TimeUnit.NANOSECONDS);
            need(value.cleanup!=null,"durable Mobi aggregate terminal missing");return observeUnknownEnd(value,value.cleanup,"terminal_return",null);
        }catch(Exception unknown){
            if(unknown instanceof InterruptedException)Thread.currentThread().interrupt();value.finishExpired=true;value.failed=true;value.lease.cancel();
            return observeUnknownEnd(value,new TaskCleanup(false,value.process!=null,value.directExit,value.exit,value.generation,value.taskId,false,null),
                    "wait_failed",error(unknown));
        }
    }
    private void finishTask(Task value){
        try{
            cleanupChild(value);
            boolean ownsFinalRequest=value.reserved?value.lease.ownsRequest(value.generation,value.token,value.cancellation,value.process):!value.lease.requestPending();
            boolean known=value.cleanupKnown&&!value.publicationFailed&&!value.finishExpired&&value.lease.current()&&ownsFinalRequest;
            boolean valid=known&&value.nativeTerminalValid&&!value.failed&&!value.lease.isCancellationRequested()
                    &&value.process!=null&&value.directExit&&Integer.valueOf(0).equals(value.exit)&&value.accepted==value.rounds.size()
                    &&!value.rounds.isEmpty()&&value.generationCleanup!=null&&value.generationCleanup.unforced();
            need(value.preparing==null,"model preparation still pending at task terminal");
            for(Stamp stamp:value.preparationOriginals)stamp.verify();
            need(value.pending!=null,"original reservation evidence missing");value.pending.verify();
            if(value.workerTerminal!=null)value.workerTerminal.verify();
            if(value.nativeTerminal!=null)value.nativeTerminal.verify();
            if(value.nativeMemory!=null)value.nativeMemory.verify();
            if(value.controlTrace!=null)value.controlTrace.verify();
            List<Map<String,Object>> requests=new ArrayList<Map<String,Object>>();
            for(Round round:value.rounds){
                need(round.finished,"model request still pending at task terminal");
                if(round.receipt!=null)round.receipt.verify();if(round.delivery!=null)round.delivery.verify();
                for(Stamp stamp:round.inputs)stamp.verify();for(Stamp stamp:round.outputs)stamp.verify();
                Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("request_id",round.id);row.put("request_sequence",round.sequence);
                row.put("accepted",round.accepted);row.put("app_receipt",round.receipt==null?null:round.receipt.ref());
                row.put("delivery",round.delivery==null?null:round.delivery.ref());
                if(round.tools!=null)row.put("accepted_effect",round.acceptedEffect==null?null:round.acceptedEffect.ref());
                requests.add(row);valid&=round.accepted;
            }
            known&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired;valid&=known;
            value.failed=failedAfterCleanup(value.failed,known);
            Map<String,Object> aggregate=base(value,"hepta.minicpm5-moe15b.app-task-terminal.v1");
            aggregate.put("original_pending",value.pending.ref());aggregate.put("worker_terminal",value.workerTerminal==null?null:value.workerTerminal.ref());
            aggregate.put("requests",requests);aggregate.put("preparation_originals",references(value.preparationOriginals));
            aggregate.put("memory_samples",value.memory);aggregate.put("process_started",value.process!=null);
            aggregate.put("process_exit_observed",value.directExit);aggregate.put("actual_exit_code",value.exit);
            aggregate.put("cleanup_known",known);aggregate.put("native_contract_valid",valid);aggregate.put("business_completion_verified",false);
            aggregate.put("external_model_used",false);aggregate.put("automatic_retry",false);aggregate.put("automatic_restart",false);
            aggregate.put("cross_task_reuse",false);aggregate.put("full_ram_peak_measured",false);
            aggregate.put("finisher_submitted_monotonic_ns",value.finishSubmitted);aggregate.put("finisher_deadline_monotonic_ns",value.finishDeadline);
            value.aggregate=write(new File(value.directory,"minicpm5-moe15b-task-terminal.json"),json(aggregate));
            synchronized(value){
                known&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired;valid&=known;
                value.failed=failedAfterCleanup(value.failed,known);
                value.cleanup=new TaskCleanup(known,value.process!=null,value.directExit,value.exit,value.generation,value.taskId,valid,value.aggregate.sha);
                if(known){
                    if(value.reserved){value.lease.retireRequest(value.process,value.directExit,value.exit,value.generationCleanup,true);value.retired=true;}
                    value.lease.releaseAfterTerminalPublication(true);lastCleanup=value.cleanup;if(task==value)task=null;
                }
                else if(!value.publicationFailed&&value.aggregate!=null&&value.workerTerminal!=null&&value.process!=null
                        &&value.scope!=null&&value.identity!=null&&value.session!=null&&value.current==null){
                    value.lease.retainForUserReconciliation(new LocalModelEngine.RetainedTaskReconciliation(){
                        public void reconcile(long submitted,long deadline){reconcileRetained(value,submitted,deadline);}
                    });
                }
            }
        }catch(Exception invalid){value.failed=true;value.publicationFailed=true;
            value.cleanup=new TaskCleanup(false,value.process!=null,value.directExit,value.exit,value.generation,value.taskId,false,null);}
    }
    static boolean failedAfterCleanup(boolean failed,boolean known){return failed||!known;}
    private void requireRetained(Task value,long submitted,long deadline)throws Exception{
        Mini5MoeLateRecovery.window(submitted,deadline,System.nanoTime());
        need(task==value&&value.ending&&value.failed&&value.cleanup!=null&&!value.cleanup.cleanupKnown
                &&!value.publicationFailed&&!value.retired&&value.current==null&&value.endObservation!=null
                &&engine.configuration()==config&&value.lease.retainedReconciliationCurrent()
                &&value.lease.ownsRequest(value.generation,value.token,value.cancellation,value.process),
                "original failed Mobi task is no longer retained");
        for(Round round:value.rounds)need(round.finished,"original model request still running");
        value.parent.verify();value.pending.verify();value.aggregate.verify();value.workerTerminal.verify();
        value.identityStamp.verify();value.endObservation.verify();verifyAssets(value);
    }
    private void reconcileRetained(Task value,long submitted,long deadline){
        final String attempt=id();Map<String,Object> audit=base(value,"hepta.minicpm5-moe15b.app-late-recovery.v1");
        Stamp business=null,preparation=null;OwnedGenerationScope.Cleanup cleanup=null;LateTerminal late=null;Integer exit=null;
        boolean direct=false,known=false;String failure=null,nativeDiagnostic=null;Map<String,Object> drain=null;
        audit.put("recovery_id",attempt);audit.put("trigger","explicit_user_stop_after_failed_task");
        audit.put("submitted_monotonic_ns",submitted);audit.put("deadline_monotonic_ns",deadline);
        audit.put("original_finisher_submitted_monotonic_ns",value.finishSubmitted);
        audit.put("original_finisher_deadline_monotonic_ns",value.finishDeadline);
        audit.put("original_aggregate",value.aggregate==null?null:value.aggregate.ref());
        audit.put("original_worker_terminal",value.workerTerminal==null?null:value.workerTerminal.ref());
        audit.put("original_pending",value.pending==null?null:value.pending.ref());
        audit.put("identity",value.identityStamp==null?null:value.identityStamp.ref());
        try{
            requireRetained(value,submitted,deadline);
            business=new Stamp(new File(new File(new File(files,"general-app-v1"),value.taskId),"RESULT.json"),4*1024*1024);
            preparation=new Stamp(new File(value.directory,"minicpm5-moe15b-preparation-pending.json"),65536);
            String[] ids=new String[value.rounds.size()];boolean[] accepted=new boolean[ids.length];
            for(int i=0;i<ids.length;i++){Round round=value.rounds.get(i);ids[i]=round.id;accepted[i]=round.accepted;}
            long originalEnd=Mini5MoeLateRecovery.original(value.protocol,value.lease.generation(),value.token,ids,accepted,
                    value.aggregate.read.bytes,value.workerTerminal.read.bytes,value.pending.read.bytes,preparation.read.bytes,value.endObservation.read.bytes,business.read.bytes);
            need(originalEnd==value.finishDeadline&&System.nanoTime()>=originalEnd,
                    "original finisher must already have ended; its deadline is not renewed");
            // Observe only the exact Process retained since launch. No numeric PID authority,
            // fresh cancellation clock, model restart, RUN or request retry is created here.
            exit=Mini5MoeLateRecovery.exited(value.process);direct=true;
            drain=value.session.retainedDrain(deadline);
            try{
                if(value.lateTerminal==null){
                    Stamp terminal=value.nativeTerminalValid?value.nativeTerminal:new Stamp(new File(value.directory,descriptor.nativeTerminalFile),65536);
                    need(terminal!=null,"late original native terminal unavailable");
                    Map<String,Object> parsed=Mini5MoeContract.terminal(terminal.read.bytes,value.protocol,value.identity.leaderPid,
                            value.session.requestsSent(),value.accepted,exit.intValue());
                    if(!value.nativeTerminalValid)Mini5MoeContract.terminalFrame(value.session.terminal(deadline),value.protocol,
                            terminal.read.bytes,(String)parsed.get("status"),(String)parsed.get("error"));
                    Stamp control=value.nativeTerminalValid?value.controlTrace:new Stamp(new File(value.directory,"control.ndjson"),1024*1024);
                    need(control!=null,"complete original control trace unavailable");terminal.verify();control.verify();
                    value.lateTerminal=new LateTerminal(terminal,control,exit.intValue());
                }
                late=value.lateTerminal;need(late.exit==exit.intValue(),"late held Process exit differs");
                late.terminal.verify();late.control.verify();
            }catch(Exception incompleteNative){
                late=null;value.lateTerminal=null;nativeDiagnostic=error(incompleteNative);
            }
            business.verify();preparation.verify();requireRetained(value,submitted,deadline);
            cleanup=value.scope.finishRetainedRecovery(true,submitted,deadline);
            Mini5MoeLateRecovery.scope(cleanup,value.identity,submitted,deadline,System.nanoTime());
            if(late!=null){late.terminal.verify();late.control.verify();}
            business.verify();preparation.verify();requireRetained(value,submitted,deadline);known=true;
        }catch(Exception invalid){
            if(invalid instanceof InterruptedException)Thread.currentThread().interrupt();failure=error(invalid);
        }
        audit.put("original_business_result",business==null?null:business.ref());
        audit.put("original_preparation",preparation==null?null:preparation.ref());
        audit.put("original_end_observation",value.endObservation==null?null:value.endObservation.ref());
        audit.put("control_reader_drain",drain);audit.put("native_terminal_diagnostic",nativeDiagnostic);
        audit.put("native_terminal_optional_for_failed_cleanup",true);
        audit.put("direct_process_exit_observed",direct);audit.put("actual_exit_code",exit);
        audit.put("late_native_terminal",late==null?null:late.terminal.ref());
        audit.put("late_control_trace",late==null?null:late.control.ref());
        audit.put("late_native_terminal_bound",late!=null);
        audit.put("generation_cleanup",cleanup==null?null:cleanup.evidence);
        audit.put("cleanup_known",known);audit.put("error",failure);
        audit.put("original_failed_result_changed",false);audit.put("original_failed_aggregate_changed",false);
        audit.put("original_deadline_extended",false);audit.put("automatic_retry",false);
        audit.put("automatic_restart",false);audit.put("external_model_used",false);
        audit.put("inference_success",false);audit.put("business_completion_verified",false);
        audit.put("slot_release_success_claimed_by_this_receipt",false);
        try{
            Stamp receipt=write(new File(value.directory,"minicpm5-moe15b-late-recovery-"+attempt+".json"),json(audit));
            receipt.verify();
            if(known){
                business.verify();preparation.verify();if(late!=null){late.terminal.verify();late.control.verify();}requireRetained(value,submitted,deadline);
                Mini5MoeLateRecovery.scope(cleanup,value.identity,submitted,deadline,System.nanoTime());
                value.lease.retireRequest(value.process,true,exit,cleanup,true);value.retired=true;
                value.lease.releaseAfterTerminalPublication(true);
                // Keep the failed TaskCleanup and all business history. Normal recovery ACK
                // still requires its independent process/background inventory and user input.
                lastCleanup=value.cleanup;if(task==value)task=null;
            }
        }catch(Exception uncommitted){ /* No durable fresh proof means no slot release. */ }
    }
    private static Map<String,Object> base(Task task,String schema){
        Map<String,Object> value=new LinkedHashMap<String,Object>();value.put("schema",schema);value.put("task_id",task.taskId);
        value.put("worker_generation",task.generation);value.put("app_uid",android.os.Process.myUid());
        value.put("logical_task_generation",task.lease.generation());
        value.put("model_profile",task.descriptor.profile.id);value.put("source_commit",Mini5MoePins.SOURCE_COMMIT);
        value.put("model_source_commit",task.descriptor.modelSourceCommit);
        value.put("display_id",task.displayId);value.put("display_lease_sha256",task.leaseSha);return value;
    }
    private static List<Map<String,Object>> references(List<Stamp> stamps){List<Map<String,Object>> result=new ArrayList<Map<String,Object>>();
        for(Stamp stamp:stamps)result.add(stamp.ref());return result;}
    private static byte[] proc(File file,int limit)throws Exception{
        try(FileInputStream input=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] data=new byte[4096];int size;while((size=input.read(data))!=-1){need(out.size()+size<=limit,"kernel evidence exceeds bound");out.write(data,0,size);}return out.toByteArray();
        }
    }
}
