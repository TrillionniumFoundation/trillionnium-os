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
public final class Mobi047InferenceAdapter implements LocalInference {
    private static final int LOG_LIMIT=8*1024*1024;
    private final Context context;
    private final LocalModelEngine engine;
    private final LocalRuntimeConfig config;
    private final File files;
    private volatile Task task;
    private volatile TaskCleanup lastCleanup;
    private static String id(){return UUID.randomUUID().toString().replace("-","");}
    private static void need(boolean value,String reason)throws IOException{if(!value)throw new IOException(reason);}
    private static String error(Exception failure){return failure.getClass().getSimpleName()+": "+String.valueOf(failure.getMessage());}
    private static byte[] json(Map<String,Object> value){return new JSONObject(value).toString().getBytes(StandardCharsets.UTF_8);}

    private static final class Stamp {
        final MobiMindPrivateFiles.Read read;final String sha;
        Stamp(File path,int limit)throws Exception{read=MobiMindPrivateFiles.read(path,limit,true);sha=Mobi047Contract.hash(read.bytes);}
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
        final File directory,taskDirectory;final List<Round> rounds=new ArrayList<Round>();
        final List<Asset> assets=new ArrayList<Asset>();final List<Map<String,Object>> memory=new ArrayList<Map<String,Object>>();
        volatile boolean failed,ending,publicationFailed,finishExpired;
        volatile Round current;volatile Process process;volatile Mobi047ProcessSession session;
        OwnedWorkerCancellation cancellation;OwnedGenerationScope scope;OwnedGenerationScope.Cleanup generationCleanup;
        Parent parent;WorkerGenerationProof.Identity identity;Mobi047Contract.Task protocol;
        Stamp pending,identityStamp,nativeTerminal,nativeMemory,controlTrace,workerTerminal,aggregate;
        // Diagnostic evidence cannot admit a request or determine cleanup validity.
        boolean admissionDiagnosticAttempted;
        Stamp admissionRefusal;
        Map<String,Object> admissionPublicationFailure;
        File runner,stderr;boolean reserved,retired,cleanupAttempted,directExit,cleanupKnown,nativeTerminalValid;
        Integer exit;long taskDeadlineElapsed,finishSubmitted,finishDeadline;int accepted;
        String ownerSha,backgroundGeneration,leaseSha;int displayId;
        Future<?> finisher;volatile TaskCleanup cleanup;
        Task(String task,LocalModelEngine.TaskExternalLease lease,File files){
            taskId=task;this.lease=lease;directory=new File(new File(files,"runs"),generation);
            taskDirectory=new File(new File(files,"runs"),lease.generation());
        }
        synchronized void beginFinish(){if(finishSubmitted==0){finishSubmitted=System.nanoTime();
            finishDeadline=finishSubmitted+TimeUnit.MILLISECONDS.toNanos(OwnedWorkerCancellation.FINISH_FUTURE_MILLIS);}}
    }
    private static final class Round {
        final Task task;final String id=id();final int sequence,maximum;final long submitted,deadline;
        final CurrentObservation observation;final DecisionGrammar grammar;final Callback callback;
        final byte[] prompt,system,grammarBytes;final File directory;
        final List<Stamp> inputs=new ArrayList<Stamp>(),outputs=new ArrayList<Stamp>();
        Mobi047Contract.Request request;Stamp receipt,delivery;volatile boolean finished,accepted;
        Round(Task task,CurrentObservation observation,DecisionGrammar grammar,byte[] prompt,byte[] system,
                int maximum,long timeout,Callback callback){
            this.task=task;this.observation=observation;this.grammar=grammar;this.prompt=prompt;this.system=system;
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
    public Mobi047InferenceAdapter(Context context,LocalModelEngine engine){
        if(context==null||engine==null)throw new IllegalArgumentException("shared application engine required");
        this.context=context.getApplicationContext();this.engine=engine;config=engine.configuration();
        if(!config.profile.mobi047()||!"npu".equals(config.compute)||config.contextTokens!=8192||config.threads!=4||config.visualObservationOnly)
            throw new IllegalArgumentException("exact explicit Mobi047 text configuration required");
        try{files=RuntimeConfigTransaction.contextFiles(this.context);}
        catch(Exception invalid){throw new IllegalArgumentException("ordinary private App files required",invalid);}
    }
    @Override public LocalRuntimeConfig configuration(){return config;}
    @Override public boolean requiresObservedBinding(){return true;}
    @Override public long requestCompletionGraceMillis(){return 24000L;}
    @Override public synchronized void beginTask(String taskId){
        TaskCleanup.requireTaskId(taskId);if(task!=null)throw new IllegalStateException("prior Mobi task remains owned");
        LocalModelEngine.TaskExternalLease lease=engine.reserveTaskExternal(taskId);Task value=new Task(taskId,lease,files);task=value;
        try{
            need(!value.generation.equals(taskId)&&!value.token.equals(taskId)&&!value.generation.equals(value.token)
                    &&!value.generation.equals(lease.generation()),"independent worker identities collided");
            MobiMindPrivateFiles.directory(new File(files,"runs"),false);
            MobiMindPrivateFiles.directory(value.taskDirectory,true);MobiMindPrivateFiles.directory(value.directory,true);
            MobiMindPrivateFiles.syncDirectory(value.directory.getParentFile());
            Map<String,Object> pending=base(value,"hepta.mobi047.app-task-pending.v1");
            pending.put("logical_task_generation",lease.generation());pending.put("scope_token",value.token);
            pending.put("automatic_retry",false);pending.put("automatic_restart",false);pending.put("external_model_used",false);
            value.pending=write(new File(value.taskDirectory,"mobi047-task-pending.json"),json(pending));
        }catch(Exception invalid){value.failed=true;throw new IllegalStateException("Mobi task reservation evidence failed",invalid);}
    }
    @Override public void cancelTask(){Task value=task;if(value!=null){value.beginFinish();value.lease.cancel();
        Mobi047ProcessSession session=value.session;if(session!=null)session.cancel();}}
    @Override public Handle generate(String prompt,String system,File image,DecisionGrammar grammar,int maximum,long timeout,Callback callback){
        throw new IllegalArgumentException("Mobi047 requires the original controller-owned observation binding");
    }
    @Override public Handle generateBound(String prompt,String system,CurrentObservation observation,DecisionGrammar grammar,
            int maximum,long timeout,Callback callback){
        if(observation==null||grammar==null||callback==null||maximum<1||maximum>256||timeout<1000||timeout>240000)
            throw new IllegalArgumentException("actual bound text observation and bounded request required");
        ConservativeTokenBudget.bytesUpper(prompt);ConservativeTokenBudget.bytesUpper(system);
        byte[] original=prompt.getBytes(StandardCharsets.UTF_8),instruction=system.getBytes(StandardCharsets.UTF_8);
        Mobi047Contract.text(original,256*1024);Mobi047Contract.text(instruction,128*1024);
        final Task value=task;final Round round;
        if(value==null)throw new IllegalStateException("Mobi task has not reserved the shared process slot");
        String admissionStage="current_observation";long deadlineCheckedElapsed=0;
        try{
            observation.requireCurrent();
            synchronized(value){
                admissionStage="task_state";
                need(task==value&&!value.ending&&!value.failed&&!value.publicationFailed&&value.current==null
                        &&value.lease.current()&&!value.lease.isCancellationRequested()&&value.rounds.size()<Mobi047Contract.MAX_REQUESTS,
                        "Mobi task is retired or has an overlapping request");
                admissionStage="original_binding";
                bind(value,observation,grammar);
                admissionStage="original_task_deadline";deadlineCheckedElapsed=SystemClock.elapsedRealtime();
                // The controller sampled this relative budget before copying and
                // binding the full prompt. Resample inside its original absolute deadline.
                long remaining=observation.taskDeadlineElapsedMillis-deadlineCheckedElapsed;
                long admittedTimeout=Math.min(timeout,remaining);
                need(admittedTimeout>=1000,"original task budget exhausted before request admission");
                admissionStage="round_construction";
                round=new Round(value,observation,grammar,original,instruction,maximum,admittedTimeout,callback);
                admissionStage="request_identity";
                need(!round.id.equals(value.taskId)&&!round.id.equals(value.generation)&&!round.id.equals(value.token),"request identity collided");
                admissionStage="round_publication";
                value.current=round;value.rounds.add(round);
            }
        }catch(Exception refused){
            value.failed=true;value.lease.cancel();
            // The original failure/cancellation happens first. Diagnostic IO cannot
            // replace its cause, submit a request, or reclassify an older failure.
            recordAdmissionRefusal(value,observation,maximum,timeout,admissionStage,deadlineCheckedElapsed,refused);
            throw new IllegalStateException("Mobi request admission refused",refused);
        }
        try{engine.submitTaskExternal(value.lease,new Runnable(){public void run(){execute(round);}});}
        catch(RuntimeException rejected){
            synchronized(value){round.finished=true;value.failed=true;if(value.current==round)value.current=null;}
            value.beginFinish();value.lease.cancel();
            // No worker was dispatched by this rejected Runnable. The original
            // task finisher still records/reconciles any child from prior rounds.
            callback.onFailure("Mobi executor rejected original request",value.process==null&&!value.reserved);
        }
        return new Handle(){public void cancel(){value.beginFinish();value.lease.cancel();Mobi047ProcessSession s=value.session;if(s!=null)s.cancel();}};
    }
    /** One create-only private receipt for the first refusal in this task. This is
     * deliberately not a native request receipt: admission failed before submit. */
    private void recordAdmissionRefusal(Task value,CurrentObservation proposed,int maximum,long timeout,
            String stage,long deadlineCheckedElapsed,Exception refused){
        synchronized(value){
            if(value.admissionDiagnosticAttempted)return;
            value.admissionDiagnosticAttempted=true;
            try{
                Map<String,Object> row=base(value,"hepta.mobi047.request-admission-refusal.v1");
                row.put("stage",stage);row.put("caught_elapsed_ms",SystemClock.elapsedRealtime());
                row.put("deadline_check_elapsed_ms",deadlineCheckedElapsed==0?null:Long.valueOf(deadlineCheckedElapsed));
                row.put("request_timeout_ms",timeout);row.put("maximum_output_tokens",maximum);
                row.put("proposed_task_id",proposed.taskId);row.put("proposed_owner_sha256",proposed.ownerSha256);
                row.put("proposed_observation_id",proposed.observationId);row.put("proposed_observation_sha256",proposed.observationSha256);
                row.put("proposed_display_id",proposed.displayId);row.put("proposed_background_generation",proposed.backgroundGeneration);
                row.put("proposed_display_lease_sha256",proposed.displayLeaseSha256);
                row.put("proposed_task_deadline_elapsed_ms",proposed.taskDeadlineElapsedMillis);
                row.put("remaining_at_deadline_check_ms",deadlineCheckedElapsed==0?null:
                        Long.valueOf(proposed.taskDeadlineElapsedMillis-deadlineCheckedElapsed));
                row.put("proposed_binding_independently_revalidated_here",false);
                row.put("existing_round_count",value.rounds.size());row.put("previously_accepted_requests",value.accepted);
                row.put("existing_current_request_id",value.current==null?null:value.current.id);
                row.put("worker_process_already_started",value.process!=null);
                row.put("task_failed_after_refusal",value.failed);row.put("lease_cancelled_after_refusal",value.lease.isCancellationRequested());
                row.put("exception",admissionException(refused));
                row.put("new_request_submitted",false);row.put("diagnostics_only",true);
                row.put("native_request_receipt",false);row.put("action_authorized",false);
                row.put("native_inference_verified",false);row.put("business_completion_verified",false);
                row.put("automatic_retry",false);row.put("historical_failures_reclassified",false);
                value.admissionRefusal=write(new File(value.taskDirectory,"mobi047-admission-refusal.json"),json(row));
            }catch(Exception unrecorded){
                value.admissionPublicationFailure=admissionException(unrecorded);
                refused.addSuppressed(unrecorded);
            }
        }
    }
    /** Bounded cause chain with explicit truncation. A digest preserves the full
     * original UTF-8 message identity without persisting arbitrarily large text. */
    private static Map<String,Object> admissionException(Throwable failure){
        List<Map<String,Object>> causes=new ArrayList<Map<String,Object>>();
        Set<Throwable> seen=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Throwable,Boolean>());
        Throwable current=failure;boolean cycle=false;
        while(current!=null&&causes.size()<8){
            if(!seen.add(current)){cycle=true;break;}
            Map<String,Object> cause=new LinkedHashMap<String,Object>();String message=current.getMessage();
            cause.put("class",current.getClass().getName());
            if(message==null){cause.put("message",null);cause.put("message_utf8_bytes",null);cause.put("message_sha256",null);
                cause.put("message_truncated",false);}
            else{
                byte[] raw=message.getBytes(StandardCharsets.UTF_8);int count=message.codePointCount(0,message.length());
                cause.put("message",count<=512?message:message.substring(0,message.offsetByCodePoints(0,512)));
                cause.put("message_utf8_bytes",raw.length);cause.put("message_sha256",Mobi047Contract.hash(raw));
                cause.put("message_truncated",count>512);
            }
            causes.add(cause);current=current.getCause();
        }
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("causes",causes);
        out.put("cause_chain_complete",current==null);out.put("cause_cycle_detected",cycle);
        out.put("cause_chain_limit",8);return out;
    }
    /** Re-read the original private diagnostic, but do not turn a diagnostic
     * publication failure into a different worker/cleanup result. */
    private static Map<String,Object> admissionReference(Task value){
        synchronized(value){
            if(!value.admissionDiagnosticAttempted)return null;
            Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("diagnostics_only",true);
            out.put("publication_attempted",true);out.put("receipt",null);out.put("receipt_unchanged",false);
            out.put("publication_failure",value.admissionPublicationFailure);
            if(value.admissionRefusal!=null){
                try{value.admissionRefusal.verify();out.put("receipt",value.admissionRefusal.ref());out.put("receipt_unchanged",true);}
                catch(Exception changed){out.put("verification_failure",admissionException(changed));}
            }
            out.put("controls_native_contract_validity",false);out.put("controls_cleanup_known",false);return out;
        }
    }
    private static void bind(Task task,CurrentObservation observation,DecisionGrammar grammar)throws Exception{
        need(task.taskId.equals(observation.taskId)&&grammar.authorization!=null&&task.taskId.equals(grammar.authorization.taskId)
                &&observation.observationId.equals(grammar.observationId)&&observation.packageName.equals(grammar.currentPackage)
                &&observation.ownerSha256.equals(grammar.authorization.authorization.instructionSha256)
                &&observation.ownerSha256.equals(Mobi047Contract.hash(observation.taskOwnerEvidence()))
                &&observation.observationSha256.equals(Mobi047Contract.hash(observation.observationEvidence()))
                &&observation.displayLeaseSha256.equals(Mobi047Contract.hash(observation.displayLeaseEvidence()))
                &&grammar.sha256.equals(Mobi047Contract.hash(grammar.text.getBytes(StandardCharsets.UTF_8))),
                "original owner, observation or grammar binding differs");
        grammar.authorization.authorization.requireOwner(MobiMindContract.utf8(observation.taskOwnerEvidence()));
        if(task.ownerSha==null){task.ownerSha=observation.ownerSha256;task.backgroundGeneration=observation.backgroundGeneration;
            task.leaseSha=observation.displayLeaseSha256;task.displayId=observation.displayId;task.taskDeadlineElapsed=observation.taskDeadlineElapsedMillis;}
        else need(task.ownerSha.equals(observation.ownerSha256)&&task.backgroundGeneration.equals(observation.backgroundGeneration)
                &&task.leaseSha.equals(observation.displayLeaseSha256)&&task.displayId==observation.displayId
                &&task.taskDeadlineElapsed==observation.taskDeadlineElapsedMillis,"task migrated to another owner/display/deadline");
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
            Map<String,Object> pending=base(value,"hepta.mobi047.app-request-pending.v1");
            pending.put("request_id",round.id);pending.put("request_sequence",round.sequence);
            pending.put("original_request_submitted_monotonic_ns",round.submitted);pending.put("original_request_deadline_monotonic_ns",round.deadline);
            pending.put("original_task_deadline_elapsed_ms",value.taskDeadlineElapsed);pending.put("model_output_dispatched",false);
            round.inputs.add(write(new File(round.directory,"app-pending.json"),json(pending)));
            if(value.session==null)launch(round);
            current(round);value.parent.verify();verifyAssets(value);memory(value,"before_run",Mobi047Pins.RUNTIME_AVAILABLE_BYTES);
            long remaining=round.remainingBeforeRun();
            round.request=new Mobi047Contract.Request(value.protocol,round.id,round.sequence,round.observation.observationSha256,
                    round.prompt,round.system,round.grammarBytes,round.maximum,Math.min(600000,remaining));
            round.inputs.add(write(new File(round.directory,"app-run.json"),Mobi047Contract.json(round.request.message())));
            current(round);Map<String,Object> done=value.session.exchange(round.request,round.deadline);
            current(round);value.parent.verify();verifyAssets(value);
            Stamp nativeReceipt=new Stamp(new File(round.directory,"receipt.json"),65536);
            Stamp raw=new Stamp(new File(round.directory,"raw.txt"),1024*1024);
            Stamp formatted=new Stamp(new File(round.directory,"formatted-prompt.txt"),512*1024);
            Stamp ids=new Stamp(new File(round.directory,"input-ids.json"),128*1024);
            round.outputs.add(nativeReceipt);round.outputs.add(raw);round.outputs.add(formatted);round.outputs.add(ids);
            Map<String,Object> receipt=Mobi047Contract.receipt(nativeReceipt.read.bytes,round.request,value.identity.leaderPid,
                    raw.read.bytes,formatted.read.bytes,ids.read.bytes);
            Mobi047Contract.done(done,round.request,nativeReceipt.read.bytes,raw.read.bytes,
                    Mobi047Contract.integer(receipt.get("total_prompt_tokens")),Mobi047Contract.integer(receipt.get("generated_tokens")));
            for(Stamp stamp:round.inputs)stamp.verify();for(Stamp stamp:round.outputs)stamp.verify();
            memory(value,"after_run",Mobi047Pins.RUNTIME_AVAILABLE_BYTES);current(round);
            need(value.lease.ownsRequest(value.generation,value.token,value.cancellation,value.process)&&value.process.isAlive(),"native generation is no longer held");
            Map<String,Object> app=base(value,"hepta.mobi047.app-request.v1");
            app.put("request_id",round.id);app.put("request_sequence",round.sequence);app.put("native_receipt",nativeReceipt.ref());
            app.put("original_inputs",references(round.inputs));app.put("native_outputs",references(round.outputs));
            app.put("original_request_deadline_monotonic_ns",round.deadline);app.put("accepted_monotonic_ns",System.nanoTime());
            app.put("native_contract_valid",true);app.put("worker_retained_for_same_task",true);
            app.put("generation_cleanup_proven",false);app.put("external_model_used",false);app.put("model_output_dispatched",false);
            round.receipt=write(new File(round.directory,"app-receipt.json"),json(app));
            current(round);
            Map<String,Object> delivery=base(value,"hepta.mobi047.app-request-delivery.v1");
            delivery.put("request_id",round.id);delivery.put("app_receipt",round.receipt.ref());delivery.put("success_admitted",true);
            delivery.put("model_output_dispatched",false);delivery.put("business_completion_verified",false);
            round.delivery=write(new File(round.directory,"app-delivery.json"),json(delivery));
            current(round);rawText=MobiMindContract.utf8(raw.read.bytes);round.accepted=true;value.accepted++;
        }catch(Exception failed){
            failure=error(failed);value.failed=true;value.beginFinish();value.lease.cancel();
            cleanupChild(value);
            try{
                Map<String,Object> refusal=base(value,"hepta.mobi047.app-request-refused.v1");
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
    private void launch(final Round round)throws Exception{
        final Task value=round.task;Mobi047Pins.requireBuilt();current(round);
        PackageInfo info=context.getPackageManager().getPackageInfo(context.getPackageName(),PackageManager.GET_PERMISSIONS);
        if(info.requestedPermissions!=null)for(String permission:info.requestedPermissions)
            need(!"android.permission.INTERNET".equals(permission),"local candidate must not declare Internet permission");
        need(context.getApplicationInfo().uid==android.os.Process.myUid(),"ordinary application UID differs");
        File model=new File(files,Mobi047Pins.MODEL_DIRECTORY);Mobi047Assets.requireBundleLayout(model);
        for(Mobi047Pins.FilePin pin:Mobi047Pins.modelFiles())value.assets.add(new Asset(new File(model,pin.path),pin.bytes,true));
        File nativeDir=new File(context.getApplicationInfo().nativeLibraryDir);
        need(nativeDir.equals(nativeDir.getCanonicalFile())&&nativeDir.isDirectory()&&nativeDir.getPath().startsWith("/data/app/"),"installed APK native directory required");
        value.runner=new File(nativeDir,Mobi047Pins.WORKER);
        for(Mobi047Pins.FilePin pin:Mobi047Pins.runtimeFiles()){
            need(pin.path.matches("libm(?:04[a-zA-Z0-9_.-]*|47)\\.so"),"non-Mobi dependency namespace refused");
            Asset asset=new Asset(new File(nativeDir,pin.path),pin.bytes,false);hashAsset(asset,pin.sha256,value);value.assets.add(asset);
        }
        Asset worker=new Asset(value.runner,Mobi047Pins.WORKER_BYTES,false);hashAsset(worker,Mobi047Pins.WORKER_SHA256,value);value.assets.add(worker);
        memory(value,"before_launch",Mobi047Pins.ADMISSION_AVAILABLE_BYTES);current(round);
        value.parent=Parent.read();value.protocol=new Mobi047Contract.Task(value.taskId,value.generation,value.parent.uid,value.parent.pid,
                value.displayId,value.leaseSha,Mobi047Pins.RUNTIME_MANIFEST_SHA256);
        value.scope=new OwnedGenerationScope(files,value.runner,value.generation,value.taskId,value.token);
        value.cancellation=value.lease.prepareRequest(value.generation,value.token);value.reserved=true;
        File stdout=new File(value.directory,"control.ndjson");value.stderr=new File(value.directory,"stderr.log");
        MobiMindPrivateFiles.writeNew(stdout,new byte[0]);MobiMindPrivateFiles.writeNew(value.stderr,new byte[0]);
        long taskRemaining=value.taskDeadlineElapsed-SystemClock.elapsedRealtime();need(taskRemaining>0&&taskRemaining<=900000,"original task budget required");
        List<String> argv=Arrays.asList(value.runner.getPath(),"--hepta-mobi047-task-v1",files.getPath(),value.generation,value.taskId,
                Integer.toString(value.parent.pid),Integer.toString(value.parent.uid),Integer.toString(value.displayId),value.leaseSha,"8192",Long.toString(taskRemaining));
        ProcessBuilder builder=new ProcessBuilder(argv).directory(value.directory).redirectError(value.stderr);
        Map<String,String> env=builder.environment();value.scope.initialEnvironment(env);
        String[] expected={"v1",value.taskId,value.generation,value.token,Long.toString(value.parent.start),value.parent.boot};
        for(int i=0;i<expected.length;i++)need(expected[i].equals(env.get(WorkerGenerationProof.ENVIRONMENT[i])),"independent parent/scope differs");
        env.put("LD_LIBRARY_PATH",nativeDir.getPath()+":/vendor/lib64");env.put("HEPTA_LOCAL_NATIVE_LIB_DIR",nativeDir.getPath());
        env.put("ADSP_LIBRARY_PATH",nativeDir.getPath()+";/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp");
        env.put("TMPDIR",value.directory.getPath());
        for(String name:new String[]{"LD_PRELOAD","LD_AUDIT","GENIEX_PLUGIN_PATH","GENIEX_QAIRT_LIB"})env.remove(name);
        Map<String,Object> launch=base(value,"hepta.mobi047.app-launch.v1");launch.put("argv",argv);launch.put("task_timeout_is_not_deadline_extension",true);
        launch.put("model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256);launch.put("text_subset_members",43);
        launch.put("runtime_manifest_sha256",Mobi047Pins.RUNTIME_MANIFEST_SHA256);launch.put("worker_sha256",Mobi047Pins.WORKER_SHA256);
        launch.put("complete_ram_peak_measured",false);write(new File(value.directory,"app-launch.json"),json(launch));
        try(Mobi047ControlPipe controlPipe=new Mobi047ControlPipe(value.protocol)){
            controlPipe.redirect(builder);
            current(round);value.parent.verify();verifyAssets(value);
            value.process=builder.start();value.cancellation.attach(value.process,value.generation,value.taskId);value.lease.attach(value.process,value.cancellation);
            InputStream controlInput=controlPipe.reader(builder,value.process,value.protocol);boolean transferred=false;
            try{
                value.session=new Mobi047ProcessSession(value.process,value.protocol,value.cancellation,new FileOutputStream(stdout,false),
                new Mobi047ProcessSession.Guard(){public void requireCurrent()throws Exception{
                    need(task==value&&!value.ending&&!value.failed&&value.lease.current()&&!value.lease.isCancellationRequested()
                            &&engine.configuration()==config&&SystemClock.elapsedRealtime()<value.taskDeadlineElapsed,
                            "original Mobi task retired while awaiting native progress");
                    need(value.stderr.length()<=LOG_LIMIT,"native stderr exceeded bounded task log");
                }},controlInput);transferred=true;
            }finally{if(!transferred)controlInput.close();}
        }
        value.session.ready(round.deadline,new Mobi047ProcessSession.ReadyIdentity(){public long verify(Map<String,Object> ready)throws Exception{
            current(round);value.parent.verify();value.identityStamp=new Stamp(new File(value.directory,"worker-generation.identity"),WorkerGenerationProof.IDENTITY_LIMIT);
            value.identity=WorkerGenerationProof.identity(value.identityStamp.read.bytes,value.parent.expected(value));
            verifyLiveChild(value);return value.identity.leaderPid;
        }});
        memory(value,"ready",Mobi047Pins.RUNTIME_AVAILABLE_BYTES);current(round);
    }
    private static void hashAsset(Asset asset,String expected,Task task)throws Exception{
        need(Mobi047Contract.sha(expected),"actual built runtime hash required");MessageDigest digest=MessageDigest.getInstance("SHA-256");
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
                if(value.directExit&&value.scope!=null&&value.lease.ownsRequest(value.generation,value.token,value.cancellation,value.process))
                    value.generationCleanup=value.scope.finish(true,value.finishSubmitted,value.finishDeadline);
                value.cleanupKnown=value.directExit&&value.generationCleanup!=null&&value.generationCleanup.known;
                if(value.parent!=null)value.parent.verify();
                try{
                    need(value.identity!=null&&value.session!=null&&value.directExit,"native identity and actual exit required");
                    value.nativeTerminal=new Stamp(new File(value.directory,"mobi047-terminal.json"),65536);
                    Map<String,Object> terminal=Mobi047Contract.terminal(value.nativeTerminal.read.bytes,value.protocol,value.identity.leaderPid,
                            value.session.requestsSent(),value.accepted,value.exit.intValue());
                    Mobi047Contract.terminalFrame(value.session.terminal(value.finishDeadline),value.protocol,value.nativeTerminal.read.bytes,
                            (String)terminal.get("status"),(String)terminal.get("error"));value.nativeTerminal.verify();
                    value.nativeMemory=new Stamp(new File(value.directory,"memory.ndjson"),LOG_LIMIT);
                    value.controlTrace=new Stamp(new File(value.directory,"control.ndjson"),1024*1024);
                    value.nativeTerminalValid=true;
                }catch(Exception invalid){failure="native_terminal: "+error(invalid);value.nativeTerminalValid=false;}
            }
            value.cleanupKnown&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired;
            Map<String,Object> terminal=base(value,"hepta.mobi047.app-worker-terminal.v1");
            terminal.put("process_started",value.process!=null);terminal.put("direct_process_exit_observed",value.directExit);
            terminal.put("exit_code",value.exit);terminal.put("cleanup_known",value.cleanupKnown);
            terminal.put("native_terminal_valid",value.nativeTerminalValid);terminal.put("failure",failure);
            terminal.put("native_terminal",value.nativeTerminal==null?null:value.nativeTerminal.ref());
            terminal.put("native_memory",value.nativeMemory==null?null:value.nativeMemory.ref());
            terminal.put("control_trace",value.controlTrace==null?null:value.controlTrace.ref());
            terminal.put("generation_cleanup",value.generationCleanup==null?null:value.generationCleanup.evidence);
            terminal.put("finisher_submitted_monotonic_ns",value.finishSubmitted);terminal.put("finisher_deadline_monotonic_ns",value.finishDeadline);
            terminal.put("automatic_retry",false);terminal.put("external_model_used",false);
            value.workerTerminal=write(new File(value.directory,"mobi047-worker-terminal.json"),json(terminal));
            value.cleanupKnown&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired;
            if(value.cleanupKnown&&value.reserved){value.lease.retireRequest(value.process,value.directExit,value.exit,value.generationCleanup,true);value.retired=true;}
        }catch(Exception unrecorded){value.cleanupKnown=false;value.publicationFailed=true;}
    }
    @Override public TaskCleanup endTask(){Task value=task;return value==null?(lastCleanup==null?TaskCleanup.noWorker():lastCleanup):endTask(value.taskId);}
    @Override public TaskCleanup endTask(String expectedTask){
        TaskCleanup.requireTaskId(expectedTask);final Task value=task;
        if(value==null)return lastCleanup!=null&&expectedTask.equals(lastCleanup.taskId)?lastCleanup:TaskCleanup.noWorker(expectedTask);
        if(!expectedTask.equals(value.taskId))throw new IllegalStateException("another task owns the Mobi worker");
        try{
            synchronized(value){
                if(value.cleanup!=null)return value.cleanup;value.ending=true;value.lease.endRequests();value.beginFinish();
                if(value.current!=null&&!value.current.finished)value.lease.cancel();
                if(value.finisher==null)value.finisher=engine.submitTaskExternal(value.lease,new Runnable(){public void run(){finishTask(value);}});
            }
            value.finisher.get(Math.max(0,value.finishDeadline-System.nanoTime()),TimeUnit.NANOSECONDS);
            need(value.cleanup!=null,"durable Mobi aggregate terminal missing");return value.cleanup;
        }catch(Exception unknown){
            if(unknown instanceof InterruptedException)Thread.currentThread().interrupt();value.finishExpired=true;value.failed=true;value.lease.cancel();
            return new TaskCleanup(false,value.process!=null,value.directExit,value.exit,value.generation,value.taskId,false,null);
        }
    }
    private void finishTask(Task value){
        try{
            cleanupChild(value);
            boolean known=value.cleanupKnown&&!value.publicationFailed&&!value.finishExpired&&value.lease.current()&&!value.lease.requestPending();
            boolean valid=known&&value.nativeTerminalValid&&!value.failed&&!value.lease.isCancellationRequested()
                    &&value.process!=null&&value.directExit&&Integer.valueOf(0).equals(value.exit)&&value.accepted==value.rounds.size()
                    &&!value.rounds.isEmpty()&&value.generationCleanup!=null&&value.generationCleanup.unforced();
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
                row.put("delivery",round.delivery==null?null:round.delivery.ref());requests.add(row);valid&=round.accepted;
            }
            known&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired;valid&=known;
            Map<String,Object> aggregate=base(value,"hepta.mobi047.app-task-terminal.v1");
            aggregate.put("original_pending",value.pending.ref());aggregate.put("worker_terminal",value.workerTerminal==null?null:value.workerTerminal.ref());
            aggregate.put("requests",requests);aggregate.put("memory_samples",value.memory);aggregate.put("process_started",value.process!=null);
            aggregate.put("process_exit_observed",value.directExit);aggregate.put("actual_exit_code",value.exit);
            aggregate.put("cleanup_known",known);aggregate.put("native_contract_valid",valid);aggregate.put("business_completion_verified",false);
            aggregate.put("external_model_used",false);aggregate.put("automatic_retry",false);aggregate.put("automatic_restart",false);
            aggregate.put("cross_task_reuse",false);aggregate.put("full_ram_peak_measured",false);
            Map<String,Object> admission=admissionReference(value);
            if(admission!=null)aggregate.put("request_admission_refusal",admission);
            aggregate.put("finisher_submitted_monotonic_ns",value.finishSubmitted);aggregate.put("finisher_deadline_monotonic_ns",value.finishDeadline);
            value.aggregate=write(new File(value.directory,"mobi047-task-terminal.json"),json(aggregate));
            synchronized(value){
                known&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired;valid&=known;
                value.cleanup=new TaskCleanup(known,value.process!=null,value.directExit,value.exit,value.generation,value.taskId,valid,value.aggregate.sha);
                if(known){value.lease.releaseAfterTerminalPublication(true);lastCleanup=value.cleanup;if(task==value)task=null;}
            }
        }catch(Exception invalid){value.failed=true;value.publicationFailed=true;
            value.cleanup=new TaskCleanup(false,value.process!=null,value.directExit,value.exit,value.generation,value.taskId,false,null);}
    }
    private static Map<String,Object> base(Task task,String schema){
        Map<String,Object> value=new LinkedHashMap<String,Object>();value.put("schema",schema);value.put("task_id",task.taskId);
        value.put("worker_generation",task.generation);value.put("app_uid",android.os.Process.myUid());
        value.put("logical_task_generation",task.lease.generation());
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
