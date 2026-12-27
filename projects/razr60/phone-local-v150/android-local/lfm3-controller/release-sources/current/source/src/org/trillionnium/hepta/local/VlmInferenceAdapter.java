package org.trillionnium.hepta.local;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Current-frame local inference with an explicit cold or task-resident lifecycle.
 * Either lifecycle retains one model slot per task; neither grants Android input.
 * Raw text remains model output: only the existing controller may parse or dispatch it.
 */
public final class VlmInferenceAdapter implements LocalInference {
    private static final String PACKAGE="org.trillionnium.hepta.local";
    private static final String TASK_SCHEMA="hepta.vlm.task-aggregate.v1";
    private static final long MAX_REQUEST_MILLIS=120000L;
    private static final int MAX_ROUNDS=64,RECEIPT_LIMIT=2*1024*1024,LOG_LIMIT=8*1024*1024;
    private final Context context;
    private final LocalModelEngine engine;
    private final LocalRuntimeConfig configuration;
    private final VlmResultContract.Profile visualProfile;
    private final File files;
    private final boolean residentMode;
    private final GuiOwlModelOnlySession.Permit modelOnly;
    private volatile Task task;
    private volatile TaskCleanup lastCleanup;

    public VlmInferenceAdapter(Context context,LocalModelEngine engine) {
        this(context,engine,VlmPins.RESIDENT_LIFECYCLE_V2);
    }
    /** Explicit cold qualification keeps the real v1 process/exit path executable. */
    VlmInferenceAdapter(Context context,LocalModelEngine engine,boolean residentMode) {
        this(context,engine,residentMode,null);
    }
    VlmInferenceAdapter(Context context,LocalModelEngine engine,boolean residentMode,GuiOwlModelOnlySession.Permit modelOnly) {
        if(residentMode&&!VlmPins.RESIDENT_LIFECYCLE_V2)throw new IllegalArgumentException("resident lifecycle not compiled");
        this.residentMode=residentMode;this.modelOnly=modelOnly;
        if(context==null||engine==null)throw new IllegalArgumentException("context and shared engine required");
        this.context=context.getApplicationContext();this.engine=engine;
        configuration=modelOnly==null?engine.configuration():modelOnly.configurationFor(engine);
        if(!configuration.profile.visual()||!"npu".equals(configuration.compute)
                ||configuration.contextTokens!=(modelOnly!=null?GuiOwlModelOnlyContract.CONTEXT_TOKENS:
                    configuration.profile==ModelProfile.GUI_OWL_2B_Q8?LocalRuntimeConfig.GUI_OWL_GENERAL_CONTEXT_TOKENS:8192)||configuration.threads!=4)
            throw new IllegalArgumentException("a pinned visual HTP0/GPUOpenCL configuration is required");
        if(modelOnly==null&&configuration.profile==ModelProfile.GUI_OWL_2B_Q8&&!configuration.generalGuiOwlToolsConfiguration())
            throw new IllegalArgumentException("ordinary GUI-Owl2B requires its exact 4096 tools configuration");
        if(modelOnly!=null)GuiOwlModelOnlyContract.requireNoDispatch(configuration,this);
        visualProfile=VlmResultContract.named(configuration.profile.id);
        try{files=this.context.getFilesDir().getCanonicalFile();}
        catch(IOException failure){throw new IllegalStateException("private app root unavailable",failure);}
    }
    @Override public LocalRuntimeConfig configuration(){return configuration;}
    @Override public boolean acceptsObservedImage(){return true;}
    @Override public boolean modelOutputDispatchAllowed(){return !configuration.visualObservationOnly;}
    @Override public long requestCompletionGraceMillis(){return VlmPins.COMPLETION_GRACE_MILLIS;}

    /** Opt-in only. The ordinary raw-text Callback route is unchanged. */
    public interface AcceptedRequestCallback extends LocalInference.Callback {
        void onAcceptedRequest(AcceptedRequest proof);
    }
    /** Private producer capability for one actually accepted GUI-Owl request.
     * This is model provenance, not an Android input/date/business permit. */
    public final class AcceptedRequest {
        private final Round round;
        private final String rawSha,appSha,deliverySha;
        private final long admittedMonotonicNs;
        private AcceptedRequest(Round actual,long admitted){
            round=actual;admittedMonotonicNs=admitted;
            rawSha=actual.sidecarStamps.get("raw.txt").sha256;
            appSha=actual.appReceipt.sha256;deliverySha=actual.deliveryReceipt.sha256;
        }
        public String requestId(){return round.requestId;}
        public String rawText(){return round.rawText;}
        public void requireBound(LocalInference actualEngine,CurrentFrame originalFrame,
                DecisionGrammar originalGrammar)throws Exception{
            need(actualEngine==VlmInferenceAdapter.this&&round.frame==originalFrame
                    &&round.grammar==originalGrammar&&round.acceptedCalendarRequest==this,
                    "original visual adapter/frame/grammar/private request proof required");
            requireAcceptedCalendarRound(round,false);
            need(rawSha.equals(round.sidecarStamps.get("raw.txt").sha256)
                    &&appSha.equals(round.appReceipt.sha256)&&deliverySha.equals(round.deliveryReceipt.sha256),
                    "original accepted visual receipt identity changed");
        }
        public Map<String,Object> evidence(){
            Map<String,Object> e=base(round,"hepta.vlm.accepted-request.v1");
            e.put("profile",configuration.profile.id);e.put("visual_observation_only",configuration.visualObservationOnly);
            e.put("screen_sha256",round.frame.imageSha256);e.put("grammar_sha256",round.grammar.sha256);
            e.put("raw_sha256",rawSha);e.put("app_receipt_sha256",appSha);e.put("delivery_receipt_sha256",deliverySha);
            e.put("display_id",round.frame.displayId);e.put("window_id",round.frame.windowId);e.put("rotation",round.frame.rotation);
            e.put("captured_elapsed_ms",round.frame.capturedElapsedMillis);
            e.put("accepted_monotonic_ns",admittedMonotonicNs);e.put("request_deadline_monotonic_ns",round.deadline);
            e.put("actual_private_adapter_request",true);e.put("native_exit_code",round.exitCode);
            e.put("native_contract_valid",true);e.put("generation_cleanup_known",true);
            e.put("grants_android_dispatch",false);e.put("date_or_business_verified",false);
            return Collections.unmodifiableMap(e);
        }
    }
    private void requireAcceptedCalendarRound(Round round,boolean initial)throws Exception{
        need(round!=null&&configuration.nativeCalendarToolsConfiguration()
                &&NativeCalendarDateIntent.SCHEMA.equals(round.grammar.schema)
                &&round.grammar.actions.equals(Collections.singletonList(NativeCalendarDateIntent.ACTION))
                &&round.grammar.doneStatuses.isEmpty()&&!round.grammar.successAllowed,
                "only the original pinned visual calendar tools request can issue this proof");
        Task value=round.owner;
        synchronized(value){
            need(task==value&&!value.failed&&!value.ending&&!value.publicationFailed&&value.current==null
                    &&!value.rounds.isEmpty()&&value.rounds.get(value.rounds.size()-1)==round
                    &&value.currentLease()&&!value.cancelRequested()
                    &&round.finished&&round.accepted&&round.retired&&round.cleanupKnown&&round.contractValid
                    &&round.process!=null&&round.exitObserved&&Integer.valueOf(0).equals(round.exitCode)
                    &&round.validation.isEmpty()&&!round.timedOut&&!round.logLimit&&round.failure==null
                    &&round.generationCleanup!=null&&round.generationCleanup.known&&round.generationCleanup.unforced()
                    &&round.rejectionReceipt==null&&round.appReceipt!=null&&round.deliveryReceipt!=null,
                    "actual retired successful request and current original task required");
        }
        OwnedWorkerCancellation.Snapshot stopped=round.cancellation.snapshot();
        need(!stopped.requested&&stopped.forceAttempts==0&&stopped.termAttempts==0,"cancelled visual request cannot issue calendar provenance");
        round.parent.verify();validateFrame(value,round.frame,round.grammar);
        round.appReceipt.verify();round.deliveryReceipt.verify();
        Stamp raw=round.sidecarStamps.get("raw.txt");need(raw!=null,"actual private native raw output required");raw.verify();
        need(raw.sha256.equals(MobiMindContract.sha(round.rawText.getBytes(StandardCharsets.UTF_8))),"actual callback raw differs from native bytes");
        round.frame.requireCurrent();
        // Only model publication uses MONOTONIC ns. Later action freshness is a
        // separate original elapsedRealtime deadline owned by the Session.
        if(initial)need(System.nanoTime()<round.deadline,"original model deadline expired before proof publication");
        synchronized(value){need(task==value&&!value.failed&&!value.ending&&!value.publicationFailed
                &&value.current==null&&value.rounds.get(value.rounds.size()-1)==round
                &&value.currentLease()&&!value.cancelRequested()&&round.accepted&&round.retired,
                "visual request changed during final private readback/current-frame checks");}
    }
    private AcceptedRequest produceAcceptedCalendarRequest(Round round)throws Exception{
        need(round.acceptedCalendarRequest==null&&round.callback instanceof AcceptedRequestCallback,
                "one actual accepted-request callback required");
        requireAcceptedCalendarRound(round,true);
        long admitted=System.nanoTime();need(admitted<round.deadline,"original model deadline expired at proof seal");
        AcceptedRequest proof=new AcceptedRequest(round,admitted);round.acceptedCalendarRequest=proof;return proof;
    }

    /** The producer chooses one explicit lifecycle; neither branch fabricates the other. */
    public interface AcceptedCalendarRequestCallback extends AcceptedRequestCallback {
        void onAcceptedResidentRequest(AcceptedResidentRequest proof);
    }
    /** Private v2 model provenance. It conveys no input, date or business authority. */
    public final class AcceptedResidentRequest {
        private final Round round;
        private final String rawSha,appSha,deliverySha,retiredSha;
        private final long admittedMonotonicNs;
        private AcceptedResidentRequest(Round actual,long admitted){
            round=actual;admittedMonotonicNs=admitted;
            rawSha=actual.sidecarStamps.get("raw.txt").sha256;appSha=actual.appReceipt.sha256;
            deliverySha=actual.deliveryReceipt.sha256;retiredSha=actual.sidecarStamps.get("native-request-retired.json").sha256;
        }
        public String requestId(){return round.requestId;}
        public String rawText(){return round.rawText;}
        public void requireBound(LocalInference actualEngine,CurrentFrame originalFrame,DecisionGrammar originalGrammar)throws Exception{
            need(actualEngine==VlmInferenceAdapter.this&&round.frame==originalFrame&&round.grammar==originalGrammar
                    &&round.acceptedResidentCalendarRequest==this,"original private resident adapter/frame/grammar proof required");
            requireAcceptedResidentCalendarRound(round,false);
            need(rawSha.equals(round.sidecarStamps.get("raw.txt").sha256)&&appSha.equals(round.appReceipt.sha256)
                    &&deliverySha.equals(round.deliveryReceipt.sha256)
                    &&retiredSha.equals(round.sidecarStamps.get("native-request-retired.json").sha256),
                    "original resident accepted receipt identity changed");
        }
        public Map<String,Object> evidence(){
            Map<String,Object> e=base(round,"hepta.vlm.accepted-request.v2");
            e.put("lifecycle_mode","task-resident-v2");e.put("profile",configuration.profile.id);
            e.put("visual_observation_only",configuration.visualObservationOnly);
            e.put("screen_sha256",round.frame.imageSha256);e.put("grammar_sha256",round.grammar.sha256);
            e.put("raw_sha256",rawSha);e.put("app_receipt_sha256",appSha);e.put("delivery_receipt_sha256",deliverySha);
            e.put("native_retired_sha256",retiredSha);e.put("request_sequence",round.residentSequence);
            e.put("request_nonce",round.requestNonce);e.put("worker_pid",round.retirement.workerPid);
            e.put("display_id",round.frame.displayId);e.put("window_id",round.frame.windowId);e.put("rotation",round.frame.rotation);
            e.put("captured_elapsed_ms",round.frame.capturedElapsedMillis);
            e.put("accepted_monotonic_ns",admittedMonotonicNs);e.put("request_deadline_monotonic_ns",round.deadline);
            e.put("actual_private_adapter_request",true);e.put("native_request_retired",true);
            e.put("same_process_still_alive_at_acceptance",true);e.put("native_contract_valid",true);
            e.put("process_exit_observed",false);e.put("native_exit_code",null);e.put("generation_cleanup_known",false);
            e.put("generation_cleanup_verified",false);
            e.put("grants_android_dispatch",false);e.put("date_or_business_verified",false);
            return Collections.unmodifiableMap(e);
        }
    }
    private void requireAcceptedResidentCalendarRound(Round round,boolean initial)throws Exception{
        need(round!=null&&round.owner.resident&&configuration.nativeCalendarToolsConfiguration()
                &&NativeCalendarDateIntent.SCHEMA.equals(round.grammar.schema)
                &&round.grammar.actions.equals(Collections.singletonList(NativeCalendarDateIntent.ACTION))
                &&round.grammar.doneStatuses.isEmpty()&&!round.grammar.successAllowed,
                "only the original resident visual calendar request can issue this proof");
        Task value=round.owner;
        synchronized(value){
            need(task==value&&!value.failed&&!value.ending&&!value.publicationFailed&&value.current==null
                    &&!value.rounds.isEmpty()&&value.rounds.get(value.rounds.size()-1)==round
                    &&value.currentLease()&&!value.cancelRequested()&&round.finished&&round.accepted&&round.retired
                    &&round.contractValid&&!round.cleanupKnown&&!round.exitObserved&&round.exitCode==null
                    &&round.generationCleanup==null&&round.process==value.residentProcess&&round.retirement!=null
                    &&round.validation.isEmpty()&&!round.timedOut&&!round.logLimit&&round.failure==null
                    &&round.rejectionReceipt==null&&round.appReceipt!=null&&round.deliveryReceipt!=null,
                    "actual live-child retired request and original task required");
        }
        round.retirement.requireHeld(value.residentSession,value.residentProcess,initial);
        OwnedWorkerCancellation.Snapshot stopped=round.cancellation.snapshot();
        need(!stopped.requested&&stopped.forceAttempts==0&&stopped.termAttempts==0,
                "cancelled resident request cannot issue calendar provenance");
        round.parent.verify();validateFrame(value,round.frame,round.grammar);
        round.appReceipt.verify();round.deliveryReceipt.verify();
        for(Stamp stamp:round.sidecarStamps.values())stamp.verify();
        Stamp raw=round.sidecarStamps.get("raw.txt");need(raw!=null&&raw.sha256.equals(
                MobiMindContract.sha(round.rawText.getBytes(StandardCharsets.UTF_8))),"resident callback raw bytes differ");
        round.frame.requireCurrent();
        // Model D stops admission, not the separately bounded post-model action
        // phase. A later action still needs this same idle child and live owner.
        round.retirement.requireHeld(value.residentSession,value.residentProcess,initial);
        synchronized(value){
            need(task==value&&!value.failed&&!value.ending&&!value.publicationFailed&&value.current==null
                    &&value.rounds.get(value.rounds.size()-1)==round&&value.currentLease()&&!value.cancelRequested(),
                    "resident task changed during private readback/current-frame checks");
        }
    }
    private AcceptedResidentRequest produceAcceptedResidentCalendarRequest(Round round)throws Exception{
        need(round.acceptedResidentCalendarRequest==null&&round.callback instanceof AcceptedCalendarRequestCallback,
                "one actual resident-capable calendar callback required");
        requireAcceptedResidentCalendarRound(round,true);
        long admitted=System.nanoTime();need(admitted<round.deadline,"original resident deadline expired at proof seal");
        AcceptedResidentRequest proof=new AcceptedResidentRequest(round,admitted);round.acceptedResidentCalendarRequest=proof;return proof;
    }

    private static String id(){return UUID.randomUUID().toString().replace("-","");}
    /**
     * Private task retirement, produced only after this Adapter's actual child
     * wait, owned-generation drain, and original receipt readback. A Cleanup
     * value or map supplied by another caller cannot mint this capability.
     */
    final class ResidentTaskRetirement {
        private final Task owner;
        private final Process process;
        private final VlmResidentProcessSession session;
        private final VlmResidentProcessSession.Exit exit;
        private final VlmResidentProcessSession.PreSessionAbortExit abortExit;
        private final boolean launchReady;
        private final OwnedGenerationScope scope;
        private final OwnedGenerationScope.Cleanup absence;
        private final Stamp pending,absenceReceipt;
        private final String absenceEvidence;
        private Stamp terminal;
        private ResidentTaskRetirement(Task actual){
            owner=actual;process=actual.residentProcess;session=actual.residentSession;
            exit=actual.residentExit;abortExit=actual.residentAbortExit;launchReady=actual.residentLaunchReady;
            scope=actual.residentScope;absence=actual.residentAbsence;
            pending=actual.pendingReceipt;absenceReceipt=actual.residentAbsenceReceipt;
            absenceEvidence=absence==null?null:absence.evidence.toString();
        }
        private void bindTerminal(Stamp actual)throws Exception{
            need(terminal==null&&actual!=null
                    &&actual.path.equals(new File(owner.directory,"vlm-task-terminal.json")),
                    "one actual resident task terminal publication required");
            actual.verify();terminal=actual;
        }
        void requireHeld(LocalModelEngine.TaskResidentLease lease,Process child,OwnedWorkerCancellation cancellation,
                String taskId,String taskGeneration,String generation,String token,boolean leaseStarted,
                VlmResidentProcessSession leaseSession,boolean terminalRequired)throws Exception{
            need(task==owner&&owner.resident&&owner.residentTaskRetirement==this&&owner.residentLease==lease
                    &&owner.ending&&!owner.finishExpired&&!owner.publicationFailed&&owner.pendingPublished
                    &&owner.taskId.equals(taskId)&&owner.generation.equals(taskGeneration)
                    &&owner.workerGeneration.equals(generation)&&owner.workerToken.equals(token)
                    &&owner.residentProcess==process&&owner.residentSession==session
                    &&owner.residentAbortExit==abortExit&&owner.residentLaunchReady==launchReady
                    &&owner.residentExit==exit&&owner.residentScope==scope&&owner.residentAbsence==absence
                    &&owner.pendingReceipt==pending&&owner.residentAbsenceReceipt==absenceReceipt,
                    "actual private resident task/exit/absence owner differs");
            need(System.nanoTime()<=owner.finishDeadline&&System.nanoTime()<=owner.residentFinishDeadline,
                    "original resident task retirement deadline expired");
            pending.verify();
            if(process==null){
                need(child==null&&!leaseStarted&&leaseSession==null&&!launchReady&&session==null
                        &&exit==null&&abortExit==null&&absence==null&&absenceReceipt==null
                        &&!cancellation.snapshot().processBound,"unstarted task must have no child or fabricated exit");
            }else{
                need(scope!=null&&absence!=null&&absence.known&&absenceReceipt!=null
                        &&absenceEvidence.equals(absence.evidence.toString()),
                        "actual resident owned-generation drain changed");
                if(launchReady){
                    need(child==process&&leaseStarted&&leaseSession==session&&session!=null,
                            "bound resident task lost its original lease session");
                }else{
                    need(owner.failed&&owner.rounds.size()==1&&owner.rounds.get(0).residentSequence==1
                            &&owner.rounds.get(0).retirement==null&&!owner.rounds.get(0).accepted
                            &&!owner.rounds.get(0).contractValid&&(session==null||session.requestsSent()==0)
                            &&((child==null&&!leaseStarted&&leaseSession==null)
                                ||(child==process&&leaseStarted&&(leaseSession==null||leaseSession==session))),
                            "only the actual first pre-request launch may have incomplete attachment");
                }
                if(session!=null){
                    need(exit!=null&&abortExit==null,"resident session must use its actual channel exit");
                    session.requireOwner(process,cancellation,generation,taskId,taskGeneration);
                    exit.requireHeld(session,process);
                }else{
                    need(!launchReady&&exit==null&&abortExit!=null
                            &&abortExit.submitted==owner.residentFinishSubmitted
                            &&abortExit.deadline==owner.residentFinishDeadline,
                            "pre-session failure requires the original failed-launch exit");
                    abortExit.requireHeld(process,cancellation,generation,taskId);
                }
                need(taskId.equals(absence.evidence.optString("task_id"))
                        &&generation.equals(absence.evidence.optString("worker_generation"))
                        &&token.equals(absence.evidence.optString("scope_token"))
                        &&absence.evidence.optBoolean("direct_process_exit_observed",false)
                        &&absence.evidence.optBoolean("cleanup_known",false)
                        &&absenceReceipt.path.getPath().equals(absence.evidence.optString("native_receipt_file"))
                        &&absenceReceipt.sha256.equals(absence.evidence.optString("native_receipt_sha256")),
                        "actual task scope/drain identity differs");
                absenceReceipt.verify();owner.residentParent.verify();
            }
            if(terminalRequired){
                need(terminal!=null,"actual create-only task terminal receipt missing");terminal.verify();
            }
            need(task==owner&&!owner.finishExpired&&!owner.publicationFailed
                    &&System.nanoTime()<=owner.finishDeadline&&System.nanoTime()<=owner.residentFinishDeadline,
                    "resident task changed or expired during final retirement readback");
        }
    }

    private final class Task {
        final LocalModelEngine.TaskExternalLease lease;
        final LocalModelEngine.TaskResidentLease residentLease;
        final boolean resident;
        final String workerGeneration,workerToken;
        VlmResidentProcessSession residentSession;
        Process residentProcess;
        Parent residentParent;
        OwnedGenerationScope residentScope;
        OwnedGenerationScope.Cleanup residentAbsence;
        VlmResidentProcessSession.Exit residentExit;
        VlmResidentProcessSession.PreSessionAbortExit residentAbortExit;
        boolean residentLaunchReady;
        File residentStderr;
        String residentNativeDirectory;
        List<String> residentArgv;
        long residentFinishSubmitted,residentFinishDeadline;
        Stamp residentNativeTaskReceipt,residentControlReceipt,residentAbsenceReceipt;
        ResidentTaskRetirement residentTaskRetirement;
        final String taskId,generation;
        final File directory;
        final List<Round> rounds=new ArrayList<>();
        volatile Round current;
        volatile boolean failed,ending,publicationFailed,finishExpired;
        boolean pendingPublished;
        Stamp pendingReceipt;
        String ownerSha256,backgroundGeneration;
        Integer displayId;
        Future<?> finisher;
        long finishSubmitted,finishDeadline;
        volatile TaskCleanup cleanup;
        Task(LocalModelEngine.TaskExternalLease lease){
            this.lease=lease;residentLease=null;resident=false;workerGeneration=null;workerToken=null;
            taskId=lease.taskId;generation=lease.generation();
            directory=new File(new File(files,"runs"),generation);
        }
        Task(LocalModelEngine.TaskResidentLease lease){
            this.lease=null;residentLease=lease;resident=true;taskId=lease.taskId;generation=lease.generation();
            workerGeneration=lease.workerGeneration();workerToken=lease.scopeToken();
            directory=new File(new File(files,"runs"),generation);
        }
        boolean currentLease(){return resident?residentLease.current():lease.current();}
        boolean cancelRequested(){return resident?residentLease.isCancellationRequested():lease.isCancellationRequested();}
        void cancelLease(){if(resident)residentLease.cancel();else lease.cancel();}
        void endLease(){if(resident)residentLease.endRequests();else lease.endRequests();}
        Future<?> submit(Runnable work){return resident?engine.submitTaskResident(residentLease,work):engine.submitTaskExternal(lease,work);}
        synchronized void beginResidentFinish(long submitted,long deadline){
            if(residentFinishSubmitted==0){residentFinishSubmitted=submitted;residentFinishDeadline=deadline;}
        }
    }
    private static final class Stamp {
        final File path;final int limit;final long bytes;final String sha256;
        Stamp(File path,int limit,byte[] contents){
            this.path=path;this.limit=limit;bytes=contents.length;sha256=MobiMindContract.sha(contents);
        }
        Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<>();out.put("path",path.getPath());
            out.put("bytes",bytes);out.put("sha256",sha256);return out;
        }
        void verify()throws Exception{
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,limit,true);
            need(read.bytes.length==bytes&&sha256.equals(MobiMindContract.sha(read.bytes)),"private evidence changed");
            read.unchangedPath();
        }
    }
    private static final class FileIdentity {
        final File path;final StructStat stat;
        FileIdentity(File path,StructStat stat){this.path=path;this.stat=stat;}
        void verify()throws Exception{
            need(path.getAbsoluteFile().equals(path.getCanonicalFile())&&same(stat,Os.lstat(path.getPath())),
                    "pinned file metadata changed");
        }
    }
    private static final class Parent {
        final int uid,pid;final long start;final String boot;
        Parent(int uid,int pid,long start,String boot){this.uid=uid;this.pid=pid;this.start=start;this.boot=boot;}
        static Parent read()throws Exception{
            int uid=android.os.Process.myUid(),pid=android.os.Process.myPid();
            need(uid>=10000&&pid>1,"ordinary application lifetime required");
            long start=WorkerGenerationProof.procStart(proc(new File("/proc/"+pid+"/stat"),8192),pid);
            String boot=new String(proc(new File("/proc/sys/kernel/random/boot_id"),80),StandardCharsets.US_ASCII);
            need(boot.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\n"),"boot identity unavailable");
            return new Parent(uid,pid,start,boot.substring(0,36));
        }
        void verify()throws Exception{
            Parent now=read();need(uid==now.uid&&pid==now.pid&&start==now.start&&boot.equals(now.boot),
                    "application lifetime changed");
        }
        WorkerGenerationProof.Expected expected(String task,String generation,String token)throws Exception{
            return new WorkerGenerationProof.Expected(task,generation,token,boot,uid,pid,start);
        }
        void bindEnvironment(Map<String,String> env,String task,String generation,String token)throws Exception{
            String[] expected={"v1",task,generation,token,Long.toString(start),boot};
            for(int i=0;i<expected.length;i++)need(expected[i].equals(env.get(WorkerGenerationProof.ENVIRONMENT[i])),
                    "independent parent/scope environment differs");
        }
    }
    private final class Round {
        final Task owner;final String generation,requestId,token;
        final CurrentFrame frame;final DecisionGrammar grammar;final Callback callback;
        final byte[] prompt,system,grammarBytes,taskOwner;
        final int maximumTokens;final long submitted,deadline;
        final OwnedWorkerCancellation cancellation;
        final File generationDirectory,directory;
        final Map<String,byte[]> originalInputs=new LinkedHashMap<>();
        final Map<String,Stamp> inputStamps=new LinkedHashMap<>(),sidecarStamps=new LinkedHashMap<>();
        final List<FileIdentity> modelFiles=new ArrayList<>(),runtimeFiles=new ArrayList<>();
        final List<String> validation=new ArrayList<>();
        final Map<String,Object> audit=new LinkedHashMap<>();
        Map<String,Object> currentFrame;
        Parent parent;OwnedGenerationScope scope;OwnedGenerationScope.Cleanup generationCleanup;
        WorkerGenerationProof.Identity identity;
        volatile Process process;
        volatile boolean finished,accepted,retired,cleanupKnown;
        boolean exitObserved,timedOut,logLimit,contractValid,parentCurrent,frameCurrent;
        Integer exitCode;
        long finishSubmitted,finishDeadline;
        String rawText="",failure;
        Stamp appReceipt,deliveryReceipt,rejectionReceipt,originalOwner,requestPending;
        AcceptedRequest acceptedCalendarRequest;
        AcceptedResidentRequest acceptedResidentCalendarRequest;
        VlmResidentProcessSession.Retirement retirement;
        final String requestNonce;
        final int residentSequence;
        Round(Task owner,String generation,String requestId,String token,CurrentFrame frame,
              DecisionGrammar grammar,byte[] prompt,byte[] system,int maximum,long timeout,Callback callback) {
            this.owner=owner;this.generation=generation;this.requestId=requestId;this.token=token;
            this.frame=frame;this.grammar=grammar;this.prompt=prompt;this.system=system;
            grammarBytes=grammar.text.getBytes(StandardCharsets.UTF_8);taskOwner=frame.taskOwnerEvidence();
            maximumTokens=maximum;this.callback=callback;
            submitted=System.nanoTime();deadline=Math.addExact(submitted,TimeUnit.MILLISECONDS.toNanos(timeout));
            generationDirectory=new File(new File(files,"runs"),generation);
            directory=new File(new File(generationDirectory,"vlm"),requestId);
            requestNonce=owner.resident?id():null;residentSequence=owner.resident?owner.rounds.size()+1:0;
            cancellation=owner.resident
                    ?owner.residentLease.prepareRequest(requestId,requestNonce,residentSequence,submitted,deadline)
                    :owner.lease.prepareRequest(generation,token);
        }
        synchronized void beginFinish(){
            if(finishSubmitted==0){
                finishSubmitted=System.nanoTime();
                finishDeadline=Math.addExact(finishSubmitted,TimeUnit.MILLISECONDS.toNanos(cancellation.finishFutureMillis()));
            }
        }
    }

    @Override public synchronized void beginTask(String taskId) {
        if(modelOnly!=null)modelOnly.claimModelTask(taskId,engine);
        if(task!=null)throw new IllegalStateException("prior visual task still owns the model slot");
        Task value=residentMode?new Task(engine.reserveTaskResident(taskId)):new Task(engine.reserveTaskExternal(taskId));
        task=value;lastCleanup=null;
        try{
            MobiMindPrivateFiles.directory(files,false);
            MobiMindPrivateFiles.directory(new File(files,"runs"),false);
            MobiMindPrivateFiles.directory(value.directory,true);
            Map<String,Object> pending=new LinkedHashMap<>();
            pending.put("schema",value.resident?"hepta.vlm.task-pending.v2":"hepta.vlm.task-pending.v1");pending.put("task_id",taskId);
            pending.put("task_generation",value.generation);pending.put("app_uid",android.os.Process.myUid());
            pending.put("app_pid",android.os.Process.myPid());pending.put("pending",true);
            pending.put("cleanup_known",false);pending.put("serial_generations",!value.resident);
            if(value.resident){pending.put("lifecycle_mode","task-resident-v2");pending.put("worker_generation",value.workerGeneration);}
            pending.put("automatic_resume",false);pending.put("automatic_retry",false);
            value.pendingReceipt=write(new File(value.directory,"vlm-task-pending.json"),json(pending),65536);
            value.pendingPublished=true;
        }catch(Exception failure){
            value.failed=true;value.publicationFailed=true;
            throw new IllegalStateException("visual task reservation could not be committed; slot retained",failure);
        }
    }
    @Override public void cancelTask(){
        Task value=task;if(value==null)return;
        Round round=value.current;if(round!=null)round.beginFinish();
        if(value.resident){
            long start=round==null?System.nanoTime():round.finishSubmitted;
            long end=round==null?Math.addExact(start,TimeUnit.MILLISECONDS.toNanos(OwnedWorkerCancellation.FINISH_FUTURE_MILLIS)):round.finishDeadline;
            value.beginResidentFinish(start,end);
        }
        value.cancelLease();
    }
    @Override public Handle generate(String prompt,String system,File image,DecisionGrammar grammar,
                                     int maximum,long timeout,Callback callback){
        throw new IllegalArgumentException("visual inference requires the controller's live CurrentFrame");
    }
    @Override public Handle generateObserved(String prompt,String system,CurrentFrame frame,
            DecisionGrammar grammar,int maximum,long timeout,Callback callback) {
        if(frame==null||grammar==null||callback==null||maximum<1||maximum>256||timeout<1000||timeout>MAX_REQUEST_MILLIS)
            throw new IllegalArgumentException("current frame, current grammar and bounded visual request required");
        if(modelOnly!=null)modelOnly.requireRequest(frame,grammar,maximum,timeout);
        final byte[] promptBytes,systemBytes;
        VlmInputDiagnostic.Stage inputStage=VlmInputDiagnostic.Stage.PROMPT_TEXT;
        try{
            promptBytes=text(prompt,131072);
            inputStage=VlmInputDiagnostic.Stage.SYSTEM_TEXT;
            systemBytes=text(system,65536);
            inputStage=VlmInputDiagnostic.Stage.MEDIA_MARKER;
            need(!prompt.contains(VlmResultContract.MEDIA_MARKER)&&!system.contains(VlmResultContract.MEDIA_MARKER),
                    "reserved media marker supplied in original text");
            inputStage=VlmInputDiagnostic.Stage.CURRENT_FRAME;
            frame.requireCurrent();
        }catch(Exception invalid){throw VlmInputDiagnostic.rejected(inputStage,invalid);}
        final Task value=task;final Round round;
        if(value==null)throw new IllegalStateException("visual task is not reserved");
        synchronized(value){
            if(task!=value||value.ending||value.failed||value.publicationFailed||value.current!=null
                    ||!value.currentLease()||value.cancelRequested()||value.rounds.size()>=MAX_ROUNDS)
                throw new IllegalStateException("visual task is retired, cancelled or already has a request");
            validateFrame(value,frame,grammar);
            String generation=value.resident?value.workerGeneration:id(),request=id(),token=value.resident?value.workerToken:id();
            if(generation.equals(value.generation)||generation.equals(request)||generation.equals(token)
                    ||request.equals(token)||request.equals(value.generation)||token.equals(value.generation)
                    ||generation.equals(value.taskId)||request.equals(value.taskId)||token.equals(value.taskId))
                throw new IllegalStateException("independent visual identities collided");
            round=new Round(value,generation,request,token,frame,grammar,promptBytes,systemBytes,maximum,timeout,callback);
            value.current=round;value.rounds.add(round);
        }
        try{value.submit(new Runnable(){public void run(){execute(round);}});}
        catch(RuntimeException rejected){
            round.failure="request_executor_rejected";value.failed=true;
            finishRequest(round,rejected);
        }
        return new Handle(){public void cancel(){
            round.beginFinish();
            if(value.resident)value.beginResidentFinish(round.finishSubmitted,round.finishDeadline);
            value.cancelLease();
        }};
    }
    private static void validateFrame(Task value,CurrentFrame frame,DecisionGrammar grammar) {
        if(!value.taskId.equals(frame.taskId)||grammar.authorization==null
                ||!value.taskId.equals(grammar.authorization.taskId)
                ||!frame.observationId.equals(grammar.observationId)||!frame.packageName.equals(grammar.currentPackage)
                ||!frame.ownerSha256.equals(grammar.authorization.authorization.instructionSha256)
                ||!frame.ownerSha256.equals(MobiMindContract.sha(frame.taskOwnerEvidence()))
                ||!grammar.sha256.equals(MobiMindContract.sha(grammar.text.getBytes(StandardCharsets.UTF_8))))
            throw new IllegalArgumentException("frame, original owner and current grammar differ");
        try{grammar.authorization.authorization.requireOwner(MobiMindContract.utf8(frame.taskOwnerEvidence()));}
        catch(Exception invalid){throw new IllegalArgumentException("original task owner differs",invalid);}
        if(value.ownerSha256==null){
            value.ownerSha256=frame.ownerSha256;value.backgroundGeneration=frame.backgroundGeneration;
            value.displayId=frame.displayId;
        }else if(!value.ownerSha256.equals(frame.ownerSha256)
                ||!value.backgroundGeneration.equals(frame.backgroundGeneration)||value.displayId.intValue()!=frame.displayId)
            throw new IllegalArgumentException("task frame migrated to a different owner/display generation");
    }
    /** In-memory request/OWNER identity for a read-only installed-file batch.
     * This does not refresh the screen or authorize inference/input. The caller's
     * full live-frame boundaries before/after preflight and before launch remain. */
    private void requireRequestIdentity(Round round,boolean beforeDeadline)throws Exception{
        Task value=round.owner;
        if(modelOnly!=null)modelOnly.requireRequest(round.frame,round.grammar,round.maximumTokens,GuiOwlModelOnlyContract.REQUEST_MILLIS);
        need(task==value&&value.current==round&&!value.ending&&!value.failed
                &&value.currentLease()&&!value.cancelRequested(),"visual task no longer current");
        validateFrame(value,round.frame,round.grammar);
        if(beforeDeadline)need(System.nanoTime()<round.deadline,"original visual request deadline expired");
    }
    private void requireCurrent(Round round,boolean beforeDeadline)throws Exception{
        requireRequestIdentity(round,beforeDeadline);
        round.frame.requireCurrent();
        requireRequestIdentity(round,beforeDeadline);
    }
    private void execute(Round round){
        if(round.owner.resident){executeResident(round);return;}
        Exception error=null;
        try{
            requireCurrent(round,true);
            prepareInputs(round);
            preflight(round);
            requireCurrent(round,true);
            round.parent=Parent.read();
            round.scope=new OwnedGenerationScope(files,new File((String)round.audit.get("native_directory"),VlmPins.WORKER),
                    round.generation,round.owner.taskId,round.token);
            File stdout=new File(round.directory,"stdout.log"),stderr=new File(round.directory,"stderr.log");
            MobiMindPrivateFiles.writeNew(stdout,new byte[0]);MobiMindPrivateFiles.writeNew(stderr,new byte[0]);
            File runner=new File((String)round.audit.get("native_directory"),VlmPins.WORKER);
            List<String> argv=Arrays.asList(runner.getPath(),"--expected-parent-pid",Integer.toString(round.parent.pid),
                    "--expected-app-uid",Integer.toString(round.parent.uid),"--app-files-dir",files.getPath(),
                    "--generation",round.generation,"--task-id",round.owner.taskId,"--request-id",round.requestId,
                    "--model-profile",configuration.profile.id);
            ProcessBuilder builder=new ProcessBuilder(argv).directory(round.directory).redirectOutput(stdout).redirectError(stderr);
            Map<String,String> env=builder.environment();round.scope.initialEnvironment(env,round.cancellation);
            round.parent.bindEnvironment(env,round.owner.taskId,round.generation,round.token);
            String nativeDir=runner.getParent();
            env.put("HEPTA_LOCAL_NATIVE_LIB_DIR",nativeDir);env.put("LD_LIBRARY_PATH",nativeDir+":/vendor/lib64");
            env.put("ADSP_LIBRARY_PATH",nativeDir+";/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp");
            env.put("GENIEX_PLUGIN_PATH",nativeDir);env.put("TMPDIR",round.directory.getPath());
            env.remove("LD_PRELOAD");env.remove("LD_AUDIT");env.remove("GENIEX_QAIRT_LIB");
            File kernels=kernelCacheDirectory(round.audit);
            env.put("GGML_OPENCL_KERNEL_CACHE_DIR",kernels.getPath());
            env.put("GGML_HEXAGON_POWER_MODE","sustained_high_performance");
            round.audit.put("requested_hexagon_power_mode",env.get("GGML_HEXAGON_POWER_MODE"));
            round.audit.put("argv",argv);round.audit.put("scope_environment_field_count",WorkerGenerationProof.ENVIRONMENT.length);
            round.audit.put("configured_ld_library_path",env.get("LD_LIBRARY_PATH"));
            round.audit.put("configured_adsp_library_path",env.get("ADSP_LIBRARY_PATH"));
            round.audit.put("linker_environment_is_not_runtime_maps_proof",true);
            for(FileIdentity stamp:round.runtimeFiles)stamp.verify();
            for(FileIdentity stamp:round.modelFiles)stamp.verify();
            checkMemory(round,"before_launch");
            requireCurrent(round,true);round.parent.verify();
            round.process=builder.start();
            round.cancellation.attach(round.process,round.generation,round.owner.taskId);
            round.owner.lease.attach(round.process,round.cancellation);
            supervise(round,stdout,stderr);
        }catch(Exception failure){error=failure;}
        finally{finishRequest(round,error);}
    }
    private File kernelCacheDirectory(Map<String,Object> audit)throws Exception{
        audit.put("kernel_cache_preparation_stage","context");
        File supplied=context.getCacheDir();
        audit.put("context_cache_directory",supplied==null?null:supplied.getPath());
        audit.put("context_cache_absolute_directory",supplied==null?null:supplied.getAbsolutePath());
        audit.put("canonical_app_data_directory",files.getParent());
        need(supplied!=null&&supplied.isAbsolute()&&"cache".equals(supplied.getName())
                &&supplied.getParentFile()!=null,"private kernel cache root unavailable");
        // Normalize only Android's app-data parent. Both leaves still pass the
        // original private-file guard, which rejects symlinks and foreign owners.
        audit.put("kernel_cache_preparation_stage","parent");
        File parent=supplied.getParentFile().getCanonicalFile();
        audit.put("canonical_context_cache_parent",parent.getPath());
        need(parent.equals(files.getParentFile()),"private kernel cache parent differs from app data");
        File cache=new File(parent,"cache");
        audit.put("kernel_cache_preparation_stage","cache");
        audit.put("selected_cache_canonical_directory",cache.getCanonicalPath()); // Evidence only; never the selected path.
        MobiMindPrivateFiles.directory(cache,false);
        File kernels=new File(cache,"hepta-vlm-opencl-kernels");
        audit.put("kernel_cache_preparation_stage","kernel_child");
        MobiMindPrivateFiles.directory(kernels,false);
        audit.put("configured_opencl_kernel_cache_directory",kernels.getPath());
        audit.put("kernel_cache_preparation_stage","ready");
        return kernels;
    }
    private void preflight(Round round)throws Exception{
        need(PACKAGE.equals(context.getPackageName())&&android.os.Process.isApplicationUid(android.os.Process.myUid()),
                "ordinary Hepta package/UID required");
        PackageInfo info=context.getPackageManager().getPackageInfo(PACKAGE,PackageManager.GET_PERMISSIONS);
        if(info.requestedPermissions!=null)for(String permission:info.requestedPermissions)
            need(!"android.permission.INTERNET".equals(permission),"visual APK must not declare INTERNET");
        round.audit.put("internet_permission_declared",false);
        checkMemory(round,"before");
        File model=new File(files,configuration.profile.visualDirectory());
        need(model.equals(model.getCanonicalFile()),"model directory aliases");MobiMindPrivateFiles.directory(model,false);
        model(round,new File(model,configuration.profile.fileName),configuration.profile.bytes);
        model(round,new File(model,visualProfile.projectorFilename),visualProfile.projectorBytes);
        File installed=new File(context.getApplicationInfo().nativeLibraryDir);
        need(installed.isAbsolute()&&installed.equals(installed.getCanonicalFile())
                &&installed.getPath().startsWith("/data/app/"),"canonical installed APK native directory required");
        round.audit.put("native_directory",installed.getPath());round.audit.put("model_directory",model.getPath());
        List<Map<String,Object>> runtime=new ArrayList<>();
        runtime.add(runtime(round,installed,VlmPins.WORKER,VlmPins.WORKER_BYTES,VlmPins.WORKER_SHA));
        for(UiVenusPins.FilePin pin:UiVenusPins.sdk())runtime.add(runtime(round,installed,pin.name,pin.bytes,pin.sha256));
        need(new File(installed,VlmPins.WORKER).canExecute(),"installed pinned VLM worker is not executable");
        round.audit.put("runtime_files",runtime);round.audit.put("runtime_files_full_sha_verified_by_app",true);
        round.audit.put("model_sha256_expected",configuration.profile.sha256);
        round.audit.put("projector_sha256_expected",visualProfile.projectorSha256);
        round.audit.put("model_full_hash_authority","pinned_native_worker_held_fds_per_request");
    }
    private void checkMemory(Round round,String phase)throws Exception{
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
        Object service=context.getSystemService(Context.ACTIVITY_SERVICE);
        need(service instanceof ActivityManager,"ActivityManager memory measurement unavailable");
        ((ActivityManager)service).getMemoryInfo(info);
        MemoryAvailability memory=MemoryAvailability.read(info.availMem,info.totalMem,info.lowMemory);
        admitMemory(round,phase,memory);
    }
    /** One fresh measurement, with a separately qualified resident request budget.
     * These are engineering headroom floors, never a measurement of model peak RAM.
     * No disk weight size, RSS, prior system delta, or diagnostic sample is credited
     * as free memory. The original cold/profile floors remain unchanged.
     */
    private void admitMemory(Round round,String phase,MemoryAvailability memory)throws Exception{
        long minimum=memoryMinimum(round,phase);
        round.audit.put("available_memory_"+phase+"_bytes",memory.availableBytes);
        round.audit.put("available_memory_"+phase+"_source",memory.source);
        // Preserve this measurement object; diagnostics must not sample again or alter admission.
        round.audit.put("available_memory_"+phase+"_measurement_valid",memory.measurementValid);
        round.audit.put("available_memory_"+phase+"_low_memory",memory.lowMemory);
        round.audit.put("available_memory_"+phase+"_activity_manager_available_bytes",memory.activityManagerAvailable);
        round.audit.put("available_memory_"+phase+"_activity_manager_total_bytes",memory.activityManagerTotal);
        round.audit.put("available_memory_"+phase+"_kernel_available_bytes",memory.kernelAvailable);
        round.audit.put("available_memory_"+phase+"_kernel_total_bytes",memory.kernelTotal);
        round.audit.put("available_memory_"+phase+"_kernel_status",memory.kernelStatus);
        round.audit.put("available_memory_"+phase+"_detail",memory.detail);
        round.audit.put("minimum_available_memory_bytes",minimum);
        round.audit.put("minimum_available_memory_"+phase+"_bytes",minimum);
        round.audit.put("cold_launch_minimum_available_memory_bytes",modelOnly==null?configuration.profile.minimumAvailableBytes:GuiOwlModelOnlyContract.COLD_MINIMUM);
        if(modelOnly!=null){
            round.audit.put("model_only_qualification",true);
            round.audit.put("model_only_memory_budget",GuiOwlModelOnlyContract.memoryBudget());
            round.audit.put("ordinary_profile_runtime_admission_available",configuration.profile.runtimeAdmissionAvailable);
            round.audit.put("ordinary_profile_minimum_available_bytes",configuration.profile.minimumAvailableBytes);
            round.audit.put("runtime_config_persisted",false);
        }
        round.audit.put("memory_threshold_is_not_peak_memory_proof",true);
        round.audit.put("resident_memory_credited_as_available_bytes",0L);
        need(memory.admits(minimum),
                "available physical memory below pinned visual profile threshold or invalid/lowMemory measurement"
                +"（可用 "+(memory.measurementValid
                    ?String.format(java.util.Locale.ROOT,"%.2f GiB",memory.availableBytes/(double)(1L<<30))
                    :"未知：测量无效")+"；要求 "+String.format(java.util.Locale.ROOT,"%.2f GiB",
                            minimum/(double)(1L<<30))
                +(memory.lowMemory?"；系统报告低内存":"")+"）");
    }
    private long memoryMinimum(Round round,String phase)throws Exception{
        final long cold=modelOnly==null?configuration.profile.minimumAvailableBytes:GuiOwlModelOnlyContract.COLD_MINIMUM;
        round.audit.put("memory_admission_"+phase+"_mode","cold_load_headroom");
        Task value=round.owner;
        // Other profiles and every fresh/cold worker retain their original gate.
        final boolean lfm3=configuration.profile==ModelProfile.LFM3_VL_2B;
        final boolean sico=configuration.profile==ModelProfile.SICO_GUI_4B||configuration.profile==ModelProfile.SICO_GUI_2B;
        final boolean guiOwl=modelOnly==null&&configuration.profile==ModelProfile.GUI_OWL_2B_Q8;
        if(!value.resident||round.residentSequence==1||(!lfm3&&!sico&&!guiOwl&&modelOnly==null))return cold;
        requireCurrent(round,true);
        if(modelOnly!=null){
            modelOnly.requireConfiguration(configuration,engine);
            need(visualProfile==VlmResultContract.GUI_OWL_2B_Q8&&configuration.contextTokens==GuiOwlModelOnlyContract.CONTEXT_TOKENS,
                    "model-only resident budget requires original GUI-Owl2B 8192 v2 configuration");
        }else need(engine.configuration()==configuration&&"npu".equals(configuration.compute)
                &&configuration.contextTokens==(guiOwl?LocalRuntimeConfig.GUI_OWL_GENERAL_CONTEXT_TOKENS:8192)&&configuration.threads==4
                &&(!guiOwl||configuration.generalGuiOwlToolsConfiguration())
                &&visualProfile==(guiOwl?VlmResultContract.GUI_OWL_2B_Q8:sico?(configuration.profile==ModelProfile.SICO_GUI_2B
                    ?VlmResultContract.SICO_GUI_2B:VlmResultContract.SICO_GUI_4B):VlmResultContract.LFM3_VL_2B),
                guiOwl?"resident memory budget requires the same ordinary GUI-Owl2B 4096 tools configuration"
                    :sico?"resident memory budget requires the same pinned Sico runtime configuration"
                    :"resident memory budget requires the same pinned LFM3 runtime configuration");
        need(value.residentLaunchReady&&value.residentSession!=null&&value.residentProcess!=null
                &&value.residentParent!=null&&value.residentScope!=null
                &&round.process==value.residentProcess&&round.parent==value.residentParent
                &&round.scope==value.residentScope&&value.residentProcess.isAlive()
                &&value.residentLease.ownsRequest(round.generation,round.token,round.requestId,
                    round.requestNonce,round.residentSequence,round.cancellation,round.process),
                "resident memory budget requires the original current owned child");
        value.residentSession.requireOwner(round.process,round.cancellation,round.generation,value.taskId,value.generation);
        final Round first,previous;
        synchronized(value){
            need(value.rounds.size()==round.residentSequence&&round.residentSequence>1
                    &&value.rounds.get(value.rounds.size()-1)==round,
                    "resident memory budget requires consecutive original request history");
            first=value.rounds.get(0);previous=value.rounds.get(value.rounds.size()-2);
        }
        need(first.residentSequence==1&&previous.residentSequence==round.residentSequence-1,
                "resident memory budget requires the first and immediately previous requests");
        for(Round prior:Arrays.asList(first,previous)){
            need(prior.owner==value&&prior.process==round.process&&prior.parent==round.parent
                    &&prior.finished&&prior.accepted&&prior.retired&&prior.contractValid
                    &&!prior.timedOut&&!prior.logLimit&&prior.failure==null&&prior.validation.isEmpty()
                    &&prior.retirement!=null&&prior.identity!=null&&prior.appReceipt!=null
                    &&prior.deliveryReceipt!=null&&prior.rejectionReceipt==null,
                    "resident memory budget requires unchanged successful original requests");
            prior.appReceipt.verify();prior.deliveryReceipt.verify();
            for(String name:new String[]{"request.json","owner.json","worker-generation.identity"}){
                Stamp stamp=prior.inputStamps.get(name);need(stamp!=null,"resident memory original input missing");stamp.verify();
            }
            for(String name:new String[]{"native-result.json","native-request-retired.json"}){
                Stamp stamp=prior.sidecarStamps.get(name);need(stamp!=null,"resident memory original native receipt missing");stamp.verify();
            }
        }
        // The previous model deadline may have elapsed during an app action.
        // Its private same-live-idle-child capability must still hold; the new
        // request retains its own original deadline.
        previous.retirement.requireHeld(value.residentSession,round.process,false);
        long pid=previous.identity.leaderPid,start=previous.identity.leaderStart;
        need(pid==first.identity.leaderPid&&start==first.identity.leaderStart
                &&pid==previous.retirement.workerPid&&pid==value.residentSession.workerPid()
                &&WorkerGenerationProof.procStart(proc(new File("/proc/"+pid+"/stat"),8192),pid)==start,
                "resident memory original worker PID/start identity changed");
        round.parent.verify();requireCurrent(round,true);
        previous.retirement.requireHeld(value.residentSession,round.process,false);
        // The pinned native worker fixes context/KV capacity at this exact domain,
        // batch 256, ubatch 128, one sequence and image-token capacity 1024.
        // Output is compared with that capacity, not prior generated length.
        long firstPixels=(long)first.frame.width*first.frame.height;
        long currentPixels=(long)round.frame.width*round.frame.height;
        need(round.maximumTokens>=1&&round.maximumTokens<=256,
                "resident memory output exceeds the pinned native capacity");
        round.audit.put("resident_memory_previous_request_id",previous.requestId);
        round.audit.put("resident_memory_worker_pid",pid);round.audit.put("resident_memory_worker_start_ticks",start);
        round.audit.put("resident_memory_first_success_pixels",firstPixels);
        round.audit.put("resident_memory_current_pixels",currentPixels);
        round.audit.put("resident_memory_capacity_context_tokens",configuration.contextTokens);
        round.audit.put("resident_memory_capacity_batch_tokens",256);
        round.audit.put("resident_memory_capacity_ubatch_tokens",128);
        round.audit.put("resident_memory_capacity_image_tokens",1024);
        round.audit.put("resident_memory_capacity_output_tokens",256);
        if(currentPixels<1||currentPixels>firstPixels){
            round.audit.put("memory_admission_"+phase+"_mode","cold_headroom_for_larger_resident_image");return cold;
        }
        if(modelOnly!=null){
            round.audit.put("memory_admission_"+phase+"_mode","gui_owl2b_same_resident_model_only_8192_experiment_v2");
            round.audit.put("resident_memory_budget_calibration","none_unmeasured_model_only_experiment");
            round.audit.put("resident_memory_peak_or_incremental_bound_verified",false);
            round.audit.put("resident_memory_budget_requires_device_validation",true);
            return GuiOwlModelOnlyContract.WARM_MINIMUM;
        }
        if(guiOwl){
            round.audit.put("resident_memory_first_success_width",first.frame.width);
            round.audit.put("resident_memory_first_success_height",first.frame.height);
            round.audit.put("resident_memory_previous_success_width",previous.frame.width);
            round.audit.put("resident_memory_previous_success_height",previous.frame.height);
            round.audit.put("resident_memory_current_width",round.frame.width);
            round.audit.put("resident_memory_current_height",round.frame.height);
            if(round.frame.width>first.frame.width||round.frame.height>first.frame.height
                    ||round.frame.width>previous.frame.width||round.frame.height>previous.frame.height){
                round.audit.put("memory_admission_"+phase+"_mode","cold_headroom_for_increased_gui_owl_image_dimension");
                return cold;
            }
            // This unchanged 2.5 GiB reserve is only for this exact live 4K worker after
            // consecutive accepted requests. The private ownership, immutable
            // receipt, PID/start and fresh physical-memory checks remain above.
            // It is not a measured peak bound and does not credit resident RSS.
            round.audit.put("memory_admission_"+phase+"_mode","gui_owl2b_same_resident_general_4096_headroom_v1");
            round.audit.put("resident_memory_budget_calibration","fixed_engineering_reserve_not_a_peak_bound");
            round.audit.put("resident_memory_budget_experimental",true);
            round.audit.put("resident_memory_peak_or_incremental_bound_verified",false);
            round.audit.put("resident_memory_budget_requires_device_validation",true);
            return 5L<<29;
        }
        if(sico){
            // Experimental free-memory reserve for this exact already-loaded worker.
            // It is not a measured incremental/peak bound or a device calibration.
            // The first/cold request retains its own profile floor: 4B 6 GiB,
            // or the separately pinned 2B 4.5 GiB prior, never a measured peak.
            // All private ownership/history/capacity checks above and the fresh
            // physical-memory + lowMemory checks in admitMemory remain mandatory.
            round.audit.put("memory_admission_"+phase+"_mode","sico_same_resident_request_headroom_experiment_v1");
            round.audit.put("resident_memory_budget_calibration","none_unmeasured_sico_experiment");
            round.audit.put("resident_memory_budget_experimental",true);
            round.audit.put("resident_memory_peak_or_incremental_bound_verified",false);
            round.audit.put("resident_memory_budget_requires_device_validation",true);
            return 2L<<30;
        }
        round.audit.put("memory_admission_"+phase+"_mode","lfm3_same_resident_request_headroom_v2");
        // Calibrated 3 GiB free reserve for this already qualified bounded warm
        // request. Six observed warm requests used the same pinned capacities;
        // their largest sampled system-available drop was below 190 MiB. Those
        // sparse, shared-system observations are not a peak/allocation bound.
        // Retain the 4 GiB cold floor and fresh memory/lowMemory checks. Never
        // credit weight/RSS bytes as available or reuse a prior memory decision.
        round.audit.put("resident_memory_budget_calibration","six_same_capacity_warm_requests_v1");
        round.audit.put("resident_memory_budget_requires_device_validation",true);
        return 3L<<30;
    }
    private void model(Round round,File path,long expectedBytes)throws Exception{
        need(path.equals(path.getCanonicalFile()),"model file aliases");StructStat st=Os.lstat(path.getPath());
        need(OsConstants.S_ISREG(st.st_mode)&&st.st_uid==android.os.Process.myUid()&&st.st_nlink==1
                &&(st.st_mode&0777)==0600&&st.st_size==expectedBytes,"complete private model metadata differs");
        round.modelFiles.add(new FileIdentity(path,st));
    }
    private Map<String,Object> runtime(Round round,File dir,String name,long size,String sha)throws Exception{
        requireRequestIdentity(round,true);need(size>0&&size<=Integer.MAX_VALUE,"runtime size bound");
        File path=new File(dir,name);MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,(int)size,false);
        String actual=MobiMindContract.sha(read.bytes);
        need(read.bytes.length==size&&sha.equals(actual),"installed runtime hash differs: "+name);
        read.unchangedPath();round.runtimeFiles.add(new FileIdentity(path,read.stat));
        Map<String,Object> out=new LinkedHashMap<>();out.put("file",name);out.put("bytes",size);out.put("sha256",actual);return out;
    }
    private void reserveRoundDirectory(Round round)throws Exception{
        MobiMindPrivateFiles.directory(files,false);MobiMindPrivateFiles.directory(new File(files,"runs"),false);
        boolean first=!round.owner.resident||round.residentSequence==1;
        MobiMindPrivateFiles.directory(round.generationDirectory,first);
        MobiMindPrivateFiles.directory(new File(round.generationDirectory,"vlm"),first);
        MobiMindPrivateFiles.directory(round.directory,true);
    }
    private void prepareInputs(Round round)throws Exception{
        reserveRoundDirectory(round);
        MobiMindPrivateFiles.Read original=MobiMindPrivateFiles.read(round.frame.image,VlmPins.IMAGE_BYTES_LIMIT,true);
        need(round.frame.imageSha256.equals(MobiMindContract.sha(original.bytes)),"original current screenshot hash differs");
        original.unchangedPath();
        Map<String,Object> owner=new LinkedHashMap<>();
        owner.put("schema",round.owner.resident?"hepta.vlm.current-frame.v2":"hepta.vlm.current-frame.v1");owner.put("task_id",round.owner.taskId);
        owner.put("generation",round.generation);owner.put("request_id",round.requestId);owner.put("scope_token",round.token);
        owner.put("observation_id",round.frame.observationId);owner.put("background_generation",round.frame.backgroundGeneration);
        owner.put("task_owner_sha256",round.frame.ownerSha256);owner.put("image_sha256",round.frame.imageSha256);
        owner.put("grammar_sha256",round.grammar.sha256);owner.put("image_width",round.frame.width);
        owner.put("image_height",round.frame.height);owner.put("package_name",round.frame.packageName);
        owner.put("display_id",round.frame.displayId);owner.put("window_id",round.frame.windowId);
        owner.put("rotation",round.frame.rotation);owner.put("captured_elapsed_ms",round.frame.capturedElapsedMillis);
        if(round.owner.resident){
            owner.put("task_generation",round.owner.generation);owner.put("request_sequence",round.residentSequence);
            owner.put("request_nonce",round.requestNonce);
        }
        round.currentFrame=Collections.unmodifiableMap(owner);
        byte[] ownerBytes=json(owner);
        Map<String,Object> request=new LinkedHashMap<>();
        request.put("schema",round.owner.resident?"hepta.vlm.request.v2":"hepta.vlm.request.v1");request.put("profile",configuration.profile.id);
        request.put("request_id",round.requestId);request.put("generation",round.generation);request.put("task_id",round.owner.taskId);
        request.put("owner_sha256",MobiMindContract.sha(ownerBytes));request.put("prompt_sha256",MobiMindContract.sha(round.prompt));
        request.put("system_sha256",MobiMindContract.sha(round.system));request.put("image_sha256",round.frame.imageSha256);
        request.put("grammar_sha256",round.grammar.sha256);request.put("max_tokens",round.maximumTokens);
        request.put("deadline_monotonic_ns",round.deadline);request.put("image_width",round.frame.width);
        request.put("image_height",round.frame.height);
        if(modelOnly!=null)request.put("model_only_qualification",modelOnly.requestDomain());
        else if(configuration.generalGuiOwlToolsConfiguration()){
            Map<String,Object> domain=new LinkedHashMap<>();
            domain.put("schema",VlmResultContract.GENERAL_GUI_OWL_CONTEXT_SCHEMA);
            domain.put("context_tokens",configuration.contextTokens);
            request.put("general_gui_owl_context",domain);
        }
        if(round.owner.resident){
            request.put("task_generation",round.owner.generation);request.put("request_sequence",round.residentSequence);
            request.put("request_nonce",round.requestNonce);
        }
        input(round,"owner.json",ownerBytes,131072);input(round,"prompt.txt",round.prompt,131072);
        input(round,"system.txt",round.system,65536);input(round,"screen.png",original.bytes,VlmPins.IMAGE_BYTES_LIMIT);
        input(round,"decision.gbnf",round.grammarBytes,262144);input(round,"request.json",json(request),16384);
        round.originalOwner=write(new File(round.directory,"task-owner.txt"),round.taskOwner,1600);
        Map<String,Object> pending=base(round,round.owner.resident?"hepta.vlm.request-pending.v2":"hepta.vlm.request-pending.v1");
        pending.put("pending",true);pending.put("process_started",round.owner.resident&&round.owner.residentProcess!=null);
        pending.put("cleanup_known",false);
        if(round.owner.resident){pending.put("request_submitted_to_worker",false);pending.put("request_sequence",round.residentSequence);pending.put("request_nonce",round.requestNonce);}
        pending.put("original_deadline_monotonic_ns",round.deadline);pending.put("automatic_retry",false);
        round.requestPending=write(new File(round.directory,"app-request-pending.json"),json(pending),65536);
        inspectOriginalPixels(round,original.bytes);
    }
    /** Exact pixel facts only; no darkness ratio, crop, rewrite or image replacement. */
    static final class PixelFacts {
        final int width,height;
        private int rows;
        private boolean rgbZero=true,transparent=true;
        PixelFacts(int width,int height){
            if(width<1||height<1||width>8192||height>8192||(long)width*height>24000000L)
                throw new IllegalArgumentException("bounded original image geometry required");
            this.width=width;this.height=height;
        }
        void row(int[] pixels){
            if(pixels==null||pixels.length!=width||rows>=height)throw new IllegalArgumentException("complete original row required");
            for(int pixel:pixels){
                if((pixel&0x00ffffff)!=0)rgbZero=false;
                if((pixel>>>24)!=0)transparent=false;
            }
            rows++;
        }
        Map<String,Object> evidence(){
            if(rows!=height)throw new IllegalStateException("full original pixel scan required");
            Map<String,Object> out=new LinkedHashMap<>();out.put("schema","hepta.vlm.original-pixel-facts.v1");
            out.put("width",width);out.put("height",height);out.put("pixels_scanned",(long)width*height);
            out.put("all_rgb_zero",rgbZero);out.put("fully_transparent",transparent);
            out.put("available",!rgbZero&&!transparent);out.put("pixel_inspection_only",true);
            out.put("input_image_reencoded",false);out.put("ratio_threshold_used",false);return out;
        }
    }
    private void inspectOriginalPixels(Round round,byte[] png)throws Exception{
        Bitmap bitmap=null;
        try{
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inPreferredConfig=Bitmap.Config.ARGB_8888;options.inScaled=false;options.inPremultiplied=false;
            bitmap=BitmapFactory.decodeByteArray(png,0,png.length,options);
            need(bitmap!=null&&bitmap.getWidth()==round.frame.width&&bitmap.getHeight()==round.frame.height,
                    "VISUAL_FRAME_UNAVAILABLE: original PNG could not be decoded with its recorded geometry");
            PixelFacts scan=new PixelFacts(bitmap.getWidth(),bitmap.getHeight());
            int[] row=new int[scan.width];
            for(int y=0;y<scan.height;y++){
                bitmap.getPixels(row,0,scan.width,0,y,scan.width,1);scan.row(row);
            }
            Map<String,Object> facts=scan.evidence();facts.put("original_png_sha256",round.frame.imageSha256);
            facts.put("observation_id",round.frame.observationId);facts.put("display_id",round.frame.displayId);
            facts.put("captured_elapsed_ms",round.frame.capturedElapsedMillis);
            round.audit.put("original_frame_quality",facts);
            need(Boolean.TRUE.equals(facts.get("available")),
                    "VISUAL_FRAME_UNAVAILABLE: original frame is entirely RGB-zero or fully transparent");
        }catch(Exception unavailable){
            round.audit.put("visual_frame_unavailable",true);
            if(!round.audit.containsKey("original_frame_quality"))round.audit.put("original_frame_quality_error",unavailable.getClass().getSimpleName());
            throw unavailable;
        }finally{if(bitmap!=null)bitmap.recycle();}
    }
    private static void input(Round round,String name,byte[] bytes,int limit)throws Exception{
        Stamp stamp=write(new File(round.directory,name),bytes,limit);
        round.originalInputs.put(name,bytes);round.inputStamps.put(name,stamp);
    }
    private void supervise(Round round,File stdout,File stderr)throws Exception{
        while(true){
            long now=System.nanoTime();
            if(now>=round.deadline)round.timedOut=true;
            if(stdout.length()>LOG_LIMIT||stderr.length()>LOG_LIMIT)round.logLimit=true;
            if(round.owner.cancelRequested()||round.timedOut||round.logLimit){
                round.beginFinish();round.owner.cancelLease();
                OwnedWorkerCancellation.Exit stopped=round.cancellation.awaitCancellation();
                round.exitObserved=stopped.observed;round.exitCode=stopped.code;break;
            }
            long wait=Math.min(TimeUnit.MILLISECONDS.toNanos(100),round.deadline-now);
            if(round.process.waitFor(wait,TimeUnit.NANOSECONDS)){
                round.exitObserved=true;round.exitCode=round.process.exitValue();
                round.beginFinish();break;
            }
        }
        if(System.nanoTime()>=round.deadline||Integer.valueOf(124).equals(round.exitCode))round.timedOut=true;
        if(stdout.length()>LOG_LIMIT||stderr.length()>LOG_LIMIT)round.logLimit=true;
    }
    private void residentFastGuard(Round round)throws Exception{
        Task value=round.owner;
        need(value.resident&&task==value&&value.current==round&&!value.ending&&!value.failed
                &&value.currentLease()&&!value.cancelRequested(),"resident original task no longer current");
        if(System.nanoTime()>=round.deadline){round.timedOut=true;throw new IOException("original resident deadline expired");}
        if(value.residentStderr!=null&&value.residentStderr.length()>LOG_LIMIT){
            round.logLimit=true;throw new IOException("resident native log bound exceeded");
        }
    }
    private void executeResident(final Round round){
        Task value=round.owner;
        try{
            if(value.residentProcess!=null){
                round.process=value.residentProcess;round.parent=value.residentParent;round.scope=value.residentScope;
            }
            // Installed-file preparation changes no UI. The full live-frame
            // check remains immediately before launching/exchanging the worker.
            requireRequestIdentity(round,true);prepareInputs(round);preflight(round);requireRequestIdentity(round,true);
            if(value.residentSession==null)launchResident(round);
            else{
                need(value.residentProcess!=null&&value.residentNativeDirectory.equals(round.audit.get("native_directory")),
                        "resident installed native directory changed");
                round.process=value.residentProcess;round.parent=value.residentParent;round.scope=value.residentScope;
                round.audit.put("argv",value.residentArgv);round.audit.put("worker_reused",true);
                checkMemory(round,"before_resident_request");
                round.parent.verify();requireCurrent(round,true);
            }
            round.audit.put("lifecycle_mode","task-resident-v2");
            round.audit.put("resident_native_stderr",value.residentStderr.getPath());
            round.retirement=value.residentSession.exchange(round.requestId,round.requestNonce,round.residentSequence,
                    round.inputStamps.get("request.json").sha256,round.submitted,round.deadline,
                    new VlmResidentProcessSession.Guard(){public void requireCurrent()throws Exception{residentFastGuard(round);}});
            requireCurrent(round,true);round.frameCurrent=true;round.parent.verify();round.parentCurrent=true;
            verifyResidentResult(round);
            need(round.validation.isEmpty(),"resident result contract rejected: "+round.validation);
            round.contractValid=true;
            round.retirement.requireHeld(value.residentSession,value.residentProcess,true);
            requireRequestIdentity(round,true);publishResidentRequest(round);
            Map<String,Object> delivery=base(round,"hepta.vlm.request-delivery.v2");
            delivery.put("lifecycle_mode","task-resident-v2");delivery.put("app_receipt_sha256",round.appReceipt.sha256);
            delivery.put("success_admitted",true);delivery.put("callback_already_delivered",false);
            delivery.put("request_retirement_known",true);delivery.put("same_process_still_alive",true);
            delivery.put("process_exit_observed",false);delivery.put("actual_exit_code",null);delivery.put("cleanup_known",false);
            delivery.put("model_output_dispatched",false);delivery.put("failure",null);
            round.deliveryReceipt=write(new File(round.directory,"app-delivery.json"),json(delivery),65536);
            requireRequestIdentity(round,true);round.retirement.requireHeld(value.residentSession,value.residentProcess,true);
            value.residentLease.retireRequest(round.retirement,true);round.retired=true;
            requireCurrent(round,true);round.retirement.requireHeld(value.residentSession,value.residentProcess,true);
            synchronized(value){round.accepted=true;round.finished=true;if(value.current==round)value.current=null;}
            AcceptedResidentRequest calendar=null;
            if(round.callback instanceof AcceptedRequestCallback){
                need(round.callback instanceof AcceptedCalendarRequestCallback,"resident-capable private calendar callback required");
                calendar=produceAcceptedResidentCalendarRequest(round);
            }
            try{
                if(calendar!=null)((AcceptedCalendarRequestCallback)round.callback).onAcceptedResidentRequest(calendar);
                else round.callback.onSuccess(round.rawText,round.requestId);
            }catch(RuntimeException callbackFailure){
                // A caller exception cannot release the live child or authorize another round.
                round.accepted=false;value.failed=true;round.failure="resident_callback_failed";
                round.beginFinish();value.beginResidentFinish(round.finishSubmitted,round.finishDeadline);value.cancelLease();
            }
        }catch(Exception failure){
            if(failure instanceof VlmResidentProcessSession.Failure)
                round.timedOut|=((VlmResidentProcessSession.Failure)failure).timedOut;
            finishResidentFailure(round,failure);
        }finally{round.originalInputs.clear();}
    }
    private void launchResident(Round round)throws Exception{
        Task value=round.owner;
        need(value.residentProcess==null&&value.residentSession==null&&round.residentSequence==1,
                "one original resident child launch required");
        round.parent=Parent.read();value.residentParent=round.parent;
        File runner=new File((String)round.audit.get("native_directory"),VlmPins.WORKER);
        round.scope=new OwnedGenerationScope(files,runner,round.generation,value.taskId,round.token);
        value.residentScope=round.scope;value.residentNativeDirectory=runner.getParent();
        value.residentStderr=new File(round.generationDirectory,"stderr.log");
        MobiMindPrivateFiles.writeNew(value.residentStderr,new byte[0]);
        List<String> argv=Arrays.asList(runner.getPath(),"--serve-vlm-task-v2",
                "--expected-parent-pid",Integer.toString(round.parent.pid),"--expected-app-uid",Integer.toString(round.parent.uid),
                "--app-files-dir",files.getPath(),"--generation",round.generation,"--task-id",value.taskId,
                "--model-profile",configuration.profile.id,"--task-generation",value.generation);
        value.residentArgv=Collections.unmodifiableList(new ArrayList<String>(argv));
        ProcessBuilder builder=new ProcessBuilder(argv).directory(round.generationDirectory).redirectError(value.residentStderr);
        Map<String,String> env=builder.environment();round.scope.initialEnvironment(env,round.cancellation);
        round.parent.bindEnvironment(env,value.taskId,round.generation,round.token);
        String nativeDir=runner.getParent();
        env.put("HEPTA_LOCAL_NATIVE_LIB_DIR",nativeDir);env.put("LD_LIBRARY_PATH",nativeDir+":/vendor/lib64");
        env.put("ADSP_LIBRARY_PATH",nativeDir+";/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp");
        env.put("GENIEX_PLUGIN_PATH",nativeDir);env.put("TMPDIR",round.generationDirectory.getPath());
        env.remove("LD_PRELOAD");env.remove("LD_AUDIT");env.remove("GENIEX_QAIRT_LIB");
        env.put("GGML_OPENCL_KERNEL_CACHE_DIR",kernelCacheDirectory(round.audit).getPath());
        env.put("GGML_HEXAGON_POWER_MODE","sustained_high_performance");
        round.audit.put("requested_hexagon_power_mode",env.get("GGML_HEXAGON_POWER_MODE"));
        round.audit.put("argv",value.residentArgv);round.audit.put("worker_reused",false);
        round.audit.put("scope_environment_field_count",WorkerGenerationProof.ENVIRONMENT.length);
        round.audit.put("configured_ld_library_path",env.get("LD_LIBRARY_PATH"));
        round.audit.put("configured_adsp_library_path",env.get("ADSP_LIBRARY_PATH"));
        round.audit.put("linker_environment_is_not_runtime_maps_proof",true);
        for(FileIdentity stamp:round.runtimeFiles)stamp.verify();for(FileIdentity stamp:round.modelFiles)stamp.verify();
        checkMemory(round,"before_launch");requireCurrent(round,true);round.parent.verify();
        value.residentProcess=builder.start();round.process=value.residentProcess;
        round.cancellation.attach(round.process,round.generation,value.taskId);
        value.residentLease.attach(round.process,round.cancellation);
        value.residentSession=new VlmResidentProcessSession(round.process,round.generation,value.taskId,value.generation,round.cancellation);
        value.residentLease.bindSession(value.residentSession);
        value.residentLaunchReady=true;
    }
    private Map<String,byte[]> readResidentSidecars(Round round)throws Exception{
        Map<String,byte[]> sidecars=new LinkedHashMap<String,byte[]>();
        for(String name:VlmResultContract.requiredResidentSidecarNames()){
            int bound="native-request-retired.json".equals(name)?262144:sidecarLimit(name);
            try{
                File path=new File(round.directory,name);MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,bound,true);
                sidecars.put(name,read.bytes);round.sidecarStamps.put(name,new Stamp(path,bound,read.bytes));read.unchangedPath();
            }catch(Exception missing){round.validation.add("sidecar_unavailable:"+name);}
        }
        if(sidecars.containsKey("native-result.json"))
            round.audit.put("native_receipt",VlmResultContract.jsonObject(sidecars.get("native-result.json")));
        if(sidecars.containsKey("native-request-retired.json"))
            round.audit.put("native_retirement",VlmResultContract.jsonObject(sidecars.get("native-request-retired.json")));
        if(sidecars.containsKey("raw.txt"))round.rawText=MobiMindContract.utf8(sidecars.get("raw.txt"));
        return sidecars;
    }
    private void verifyResidentResult(Round round)throws Exception{
        Task value=round.owner;
        need(value.residentSession!=null&&round.retirement!=null&&round.parent!=null&&round.scope==value.residentScope,
                "actual resident session and original scope required");
        round.retirement.requireHeld(value.residentSession,value.residentProcess,true);
        File identityFile=new File(round.generationDirectory,"worker-generation.identity");
        MobiMindPrivateFiles.Read identity=MobiMindPrivateFiles.read(identityFile,WorkerGenerationProof.IDENTITY_LIMIT,true);
        round.identity=WorkerGenerationProof.identity(identity.bytes,round.parent.expected(value.taskId,round.generation,round.token));
        round.originalInputs.put("worker-generation.identity",identity.bytes);
        round.inputStamps.put("worker-generation.identity",new Stamp(identityFile,WorkerGenerationProof.IDENTITY_LIMIT,identity.bytes));
        identity.unchangedPath();
        Map<String,byte[]> sidecars=readResidentSidecars(round);
        for(Stamp stamp:round.inputStamps.values())stamp.verify();
        for(FileIdentity stamp:round.modelFiles)stamp.verify();for(FileIdentity stamp:round.runtimeFiles)stamp.verify();
        need(sidecars.containsKey("native-result.json"),"resident native result unavailable");
        boolean owns=value.residentLease.ownsRequest(round.generation,round.token,round.requestId,round.requestNonce,
                round.residentSequence,round.cancellation,round.process)&&round.frameCurrent;
        VlmResultContract.Expected original=new VlmResultContract.Expected(value.taskId,round.generation,round.requestId,
                round.token,round.parent.uid,round.parent.pid,(int)round.identity.leaderPid,round.parent.start,
                round.identity.leaderStart,round.parent.boot,visualProfile,round.originalInputs,round.currentFrame,round.taskOwner,
                System.nanoTime(),new VlmResultContract.Lifecycle(false,false,false,round.parentCurrent,owns,value.cancelRequested()),modelOnly,
                modelOnly==null&&configuration.generalGuiOwlToolsConfiguration()?configuration:null);
        VlmResultContract.ResidentExpected expected=new VlmResultContract.ResidentExpected(original,value.generation,
                round.requestNonce,round.residentSequence,round.submitted,round.deadline,round.retirement);
        round.validation.addAll(VlmResultContract.verifyResident(VlmResultContract.jsonObject(sidecars.get("native-result.json")),sidecars,expected));
        // Result sidecars are read-only; the caller retains full live-frame
        // checks after exchange and immediately before callback delivery.
        round.retirement.requireHeld(value.residentSession,value.residentProcess,true);requireRequestIdentity(round,true);
    }
    private void publishResidentRequest(Round round)throws Exception{
        if(!round.directory.isDirectory()){
            need(round.process==null,"started resident request lost its private directory");reserveRoundDirectory(round);
        }
        Map<String,Object> receipt=base(round,"hepta.vlm.app-request.v2");receipt.putAll(round.audit);
        receipt.put("lifecycle_mode","task-resident-v2");receipt.put("profile",configuration.profile.id);
        receipt.put("serial_generations",false);receipt.put("request_sequence",round.residentSequence);
        receipt.put("request_nonce",round.requestNonce);receipt.put("context_tokens",configuration.contextTokens);receipt.put("threads",4);
        receipt.put("lm_device_requested","HTP0");receipt.put("vision_device_requested","GPUOpenCL");
        receipt.put("maximum_output_tokens",round.maximumTokens);receipt.put("submitted_monotonic_ns",round.submitted);
        receipt.put("original_deadline_monotonic_ns",round.deadline);receipt.put("finished_monotonic_ns",System.nanoTime());
        receipt.put("request_retirement_known",round.contractValid&&round.retirement!=null);
        receipt.put("same_process_still_alive",round.contractValid&&round.process!=null&&round.process.isAlive());
        receipt.put("process_started",round.process!=null);receipt.put("process_exit_observed",false);
        receipt.put("actual_exit_code",null);receipt.put("cleanup_known",false);
        receipt.put("task_exit_is_recorded_separately",true);
        receipt.put("native_contract_valid",round.contractValid);receipt.put("validation_errors",new ArrayList<String>(round.validation));
        receipt.put("failure",round.failure);receipt.put("timeout_observed",round.timedOut);receipt.put("log_limit_observed",round.logLimit);
        receipt.put("cancellation",cancellation(round.cancellation.snapshot()));
        receipt.put("original_inputs",stamps(round.inputStamps));receipt.put("native_sidecars",stamps(round.sidecarStamps));
        receipt.put("original_task_owner",round.originalOwner==null?null:round.originalOwner.evidence());
        receipt.put("request_pending",round.requestPending==null?null:round.requestPending.evidence());
        receipt.put("image_transformed_by_app",false);receipt.put("kv_reused",false);receipt.put("image_embedding_reused",false);
        receipt.put("automatic_retry",false);receipt.put("automatic_restart",false);
        receipt.put("automatic_device_fallback",false);receipt.put("external_model",false);
        receipt.put("actions_dispatched",false);receipt.put("business_completion_verified",false);
        round.appReceipt=write(new File(round.directory,"app-receipt.json"),json(receipt),RECEIPT_LIMIT);
    }
    private void stopResident(Task value,long submitted,long deadline,boolean graceful)throws Exception{
        value.beginResidentFinish(submitted,deadline);
        need(System.nanoTime()<=value.residentFinishDeadline,"original resident finalizer expired");
        if(value.residentProcess!=null){
            if(value.residentSession!=null){
                if(value.residentExit==null)value.residentExit=value.residentSession.finish(
                        value.residentFinishSubmitted,value.residentFinishDeadline,graceful&&value.residentLaunchReady);
            }else{
                need(!value.residentLaunchReady&&value.rounds.size()==1&&value.rounds.get(0).retirement==null,
                        "a missing control session is allowed only before the first request");
                if(value.residentAbortExit==null)value.residentAbortExit=VlmResidentProcessSession.abortBeforeSession(
                        value.residentProcess,value.rounds.get(0).cancellation,value.workerGeneration,value.taskId,
                        value.residentFinishSubmitted,value.residentFinishDeadline);
            }
            // Never infer absence from a missing identity file. The unchanged
            // original scope verifier must still observe its actual cleanup.
            need(value.residentScope!=null,"started resident process lacks its original scope");
            if(residentActualExitObserved(value)&&value.residentAbsence==null)
                value.residentAbsence=value.residentScope.finish(true,value.residentFinishSubmitted,value.residentFinishDeadline);
            value.residentParent.verify();
        }
    }
    private static boolean residentActualExitObserved(Task value){
        return value.residentExit!=null?value.residentExit.observed
                :value.residentAbortExit!=null&&value.residentAbortExit.observed;
    }
    private static Integer residentActualExitCode(Task value){
        return value.residentExit!=null?value.residentExit.code
                :value.residentAbortExit==null?null:value.residentAbortExit.code;
    }
    private boolean residentCleanupKnown(Task value){
        if(value.residentProcess==null)return true;
        try{
            need(value.residentAbsence!=null&&value.residentAbsence.known,
                    "resident actual task exit/absence missing");
            if(value.residentSession!=null){
                need(value.residentExit!=null&&value.residentAbortExit==null,"actual resident channel exit missing");
                value.residentExit.requireHeld(value.residentSession,value.residentProcess);
            }else{
                need(!value.residentLaunchReady&&value.residentAbortExit!=null&&value.residentExit==null,
                        "actual pre-session abort exit missing");
                value.residentAbortExit.requireHeld(value.residentProcess,value.rounds.get(0).cancellation,value.workerGeneration,value.taskId);
            }
            return System.nanoTime()<=value.residentFinishDeadline;
        }catch(Exception unknown){return false;}
    }
    private void finishResidentFailure(Round round,Exception error){
        Task value=round.owner;round.beginFinish();value.beginResidentFinish(round.finishSubmitted,round.finishDeadline);
        round.failure=error==null?"resident request was not accepted":describe(error);
        round.accepted=false;value.failed=true;value.cancelLease();
        try{
            stopResident(value,value.residentFinishSubmitted,value.residentFinishDeadline,false);
            round.cleanupKnown=residentCleanupKnown(value);
            if(round.process!=null)try{readResidentSidecars(round);}catch(Exception invalid){round.validation.add("resident_failure_sidecars_unreadable");}
            if(round.appReceipt==null)publishResidentRequest(round);
            Map<String,Object> refusal=base(round,"hepta.vlm.request-delivery-rejection.v2");
            refusal.put("lifecycle_mode","task-resident-v2");refusal.put("app_receipt_sha256",round.appReceipt.sha256);
            refusal.put("delivery_receipt_sha256",round.deliveryReceipt==null?null:round.deliveryReceipt.sha256);
            refusal.put("success_delivered",false);refusal.put("reason",round.failure);
            refusal.put("task_process_exit_observed",residentActualExitObserved(value));
            refusal.put("task_actual_exit_code",residentActualExitCode(value));
            refusal.put("task_cleanup_known",round.cleanupKnown);
            if(round.rejectionReceipt==null)round.rejectionReceipt=write(new File(round.directory,"app-delivery-rejection.json"),json(refusal),65536);
            if(round.deliveryReceipt==null)round.deliveryReceipt=round.rejectionReceipt;
            round.cleanupKnown&=System.nanoTime()<=value.residentFinishDeadline;
        }catch(Exception failure){
            value.publicationFailed=true;round.cleanupKnown=false;round.failure=describe(failure);
        }finally{
            round.originalInputs.clear();synchronized(value){round.finished=true;}
            try{round.callback.onFailure(round.failure,round.cleanupKnown);}catch(RuntimeException ignored){value.failed=true;}
        }
    }

    private Map<String,Object> residentHistory(Round round)throws Exception{
        need(round.retirement!=null&&round.sidecarStamps.containsKey("native-result.json")
                &&round.sidecarStamps.containsKey("native-request-retired.json")&&round.sidecarStamps.containsKey("raw.txt")
                &&round.inputStamps.containsKey("request.json"),"original resident request history missing");
        Map<String,Object> row=new LinkedHashMap<String,Object>();
        row.put("request_id",round.requestId);row.put("request_sequence",round.residentSequence);
        row.put("request_nonce",round.requestNonce);row.put("request_sha256",round.inputStamps.get("request.json").sha256);
        row.put("native_result_sha256",round.sidecarStamps.get("native-result.json").sha256);
        row.put("native_retired_sha256",round.sidecarStamps.get("native-request-retired.json").sha256);
        row.put("raw_sha256",round.sidecarStamps.get("raw.txt").sha256);row.put("original_deadline_monotonic_ns",round.deadline);
        return row;
    }
    private void finishResidentTask(Task value){
        boolean started=value.residentProcess!=null,exited=false,clean=false,accepted=false;
        Integer exitCode=null;String receiptHash=null;
        List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>(),history=new ArrayList<Map<String,Object>>();
        List<String> validation=new ArrayList<String>();
        try{
            need(value.resident&&value.ending&&value.pendingReceipt!=null,"original resident task finalizer required");
            value.pendingReceipt.verify();
            need(!value.finishExpired&&System.nanoTime()<=value.finishDeadline,"original resident task finalizer expired");
            boolean roundsAccepted=!value.rounds.isEmpty()&&!value.failed&&!value.cancelRequested();
            for(Round round:value.rounds)roundsAccepted&=round.finished&&round.accepted&&round.retired&&round.contractValid;
            stopResident(value,value.finishSubmitted,value.finishDeadline,roundsAccepted);
            exited=started&&residentActualExitObserved(value);
            exitCode=residentActualExitCode(value);
            clean=value.pendingPublished&&!value.publicationFailed&&residentCleanupKnown(value);
            for(Round round:value.rounds){
                need(System.nanoTime()<=value.finishDeadline&&!value.finishExpired,"original resident task readback budget expired");
                need(round.finished&&round.appReceipt!=null&&round.deliveryReceipt!=null,"resident request terminal publication missing");
                round.appReceipt.verify();round.deliveryReceipt.verify();
                if(round.rejectionReceipt!=null)round.rejectionReceipt.verify();
                if(round.originalOwner!=null)round.originalOwner.verify();
                if(round.requestPending!=null)round.requestPending.verify();
                for(Stamp stamp:round.inputStamps.values())stamp.verify();
                for(Stamp stamp:round.sidecarStamps.values())stamp.verify();
                if(round.accepted)history.add(residentHistory(round));
                Map<String,Object> row=base(round,"hepta.vlm.resident-request-summary.v2");
                row.put("request_sequence",round.residentSequence);row.put("request_nonce",round.requestNonce);
                row.put("app_receipt",round.appReceipt.evidence());row.put("delivery_receipt",round.deliveryReceipt.evidence());
                row.put("delivery_rejection",round.rejectionReceipt==null?null:round.rejectionReceipt.evidence());
                row.put("native_receipt",round.sidecarStamps.containsKey("native-result.json")
                        ?round.sidecarStamps.get("native-result.json").evidence():null);
                row.put("native_retirement",round.sidecarStamps.containsKey("native-request-retired.json")
                        ?round.sidecarStamps.get("native-request-retired.json").evidence():null);
                row.put("native_contract_valid",round.contractValid);row.put("request_retired",round.retired);
                row.put("success_callback_returned",round.accepted);row.put("process_started",round.process!=null);
                row.put("process_exit_observed_at_request_retirement",false);
                row.put("actual_exit_code_at_request_retirement",null);row.put("generation_cleanup_at_request_retirement",false);
                row.put("task_exit_recorded_separately",true);rows.add(row);
            }
            if(started&&value.residentAbsence!=null&&value.residentAbsence.known){
                String path=value.residentAbsence.evidence.getString("native_receipt_file");
                String sha=value.residentAbsence.evidence.getString("native_receipt_sha256");
                MobiMindPrivateFiles.Read original=MobiMindPrivateFiles.read(new File(path),WorkerGenerationProof.RECEIPT_LIMIT,true);
                need(sha.equals(MobiMindContract.sha(original.bytes)),"resident owned-generation cleanup receipt changed");
                value.residentAbsenceReceipt=new Stamp(new File(path),WorkerGenerationProof.RECEIPT_LIMIT,original.bytes);
                original.unchangedPath();
            }
            boolean nativeCloseValid=false;
            if(roundsAccepted&&clean&&exited&&value.residentLaunchReady&&value.residentExit!=null&&Integer.valueOf(0).equals(exitCode)
                    &&value.residentExit.closeSubmitted&&!value.residentExit.forceSent&&value.residentAbsence.unforced()
                    &&!value.cancelRequested()){
                Round first=value.rounds.get(0);need(first.identity!=null,"original resident worker identity missing");
                File identityPath=new File(first.generationDirectory,"worker-generation.identity");
                MobiMindPrivateFiles.Read identity=MobiMindPrivateFiles.read(identityPath,WorkerGenerationProof.IDENTITY_LIMIT,true);
                need(first.inputStamps.get("worker-generation.identity").sha256.equals(MobiMindContract.sha(identity.bytes)),
                        "resident task original identity changed");
                identity.unchangedPath();
                File path=new File(first.generationDirectory,"native-vlm-task-result.json");
                MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,262144,true);
                value.residentNativeTaskReceipt=new Stamp(path,262144,read.bytes);read.unchangedPath();
                VlmResultContract.ResidentTaskExpected expected=new VlmResultContract.ResidentTaskExpected(value.taskId,
                        value.generation,value.workerGeneration,value.workerToken,MobiMindContract.sha(identity.bytes),
                        visualProfile,value.residentSession.workerPid(),history,value.residentSession,value.residentProcess,value.residentExit);
                validation.addAll(VlmResultContract.verifyResidentTask(VlmResultContract.jsonObject(read.bytes),read.bytes,expected));
                OwnedWorkerCancellation.Snapshot stopped=first.cancellation.snapshot();
                nativeCloseValid=validation.isEmpty()&&!stopped.requested&&stopped.termAttempts==0&&stopped.forceAttempts==0;
            }else validation.add("resident_normal_task_close_not_accepted");
            if(value.residentSession!=null){
                byte[] transcript=value.residentSession.controlTranscript();
                value.residentControlReceipt=write(new File(new File(new File(files,"runs"),value.workerGeneration),"stdout.log"),transcript,65536);
            }
            clean&=System.nanoTime()<=value.finishDeadline&&!value.finishExpired&&value.currentLease();
            accepted=roundsAccepted&&clean&&nativeCloseValid&&!value.cancelRequested();
            if(clean){
                value.residentTaskRetirement=new ResidentTaskRetirement(value);
                value.residentLease.recordTaskExit(value.residentTaskRetirement);
            }
            Map<String,Object> aggregate=new LinkedHashMap<String,Object>();
            aggregate.put("schema","hepta.vlm.task-aggregate.v2");aggregate.put("lifecycle_mode","task-resident-v2");
            aggregate.put("task_id",value.taskId);aggregate.put("task_generation",value.generation);
            aggregate.put("worker_generation",value.workerGeneration);aggregate.put("generation_semantics","one_owned_worker_for_one_task");
            aggregate.put("profile",configuration.profile.id);aggregate.put("serial_generations",false);
            aggregate.put("worker_control_session_bound",value.residentLaunchReady);
            aggregate.put("failed_launch_cleanup",started&&!value.residentLaunchReady);
            aggregate.put("actual_exit_source",value.residentAbortExit!=null?"pre_session_abort_wait":value.residentExit!=null?"resident_session_wait":null);
            aggregate.put("requests",rows);aggregate.put("original_pending",value.pendingReceipt.evidence());
            aggregate.put("process_started",started);aggregate.put("all_started_process_exits_observed",exited);
            aggregate.put("actual_task_exit_code",exitCode);aggregate.put("cleanup_known",clean);
            aggregate.put("all_request_bindings_valid",accepted);aggregate.put("aggregate_exit_code",exitCode);
            aggregate.put("aggregate_exit_zero_semantics","actual_owned_task_worker_exit_with_separate_request_and_close_validation");
            aggregate.put("native_task_close_valid",nativeCloseValid);aggregate.put("validation_errors",validation);
            aggregate.put("native_task_receipt",value.residentNativeTaskReceipt==null?null:value.residentNativeTaskReceipt.evidence());
            aggregate.put("control_transcript",value.residentControlReceipt==null?null:value.residentControlReceipt.evidence());
            aggregate.put("control_transcript_semantics","bytes_observed_by_bounded_protocol_reader");
            aggregate.put("control_reader_error",value.residentSession==null?null:value.residentSession.readerError());
            aggregate.put("control_protocol_valid",value.residentExit!=null&&value.residentExit.protocolValid);
            aggregate.put("native_stderr",value.residentStderr==null?null:value.residentStderr.getPath());
            aggregate.put("generation_cleanup",value.residentAbsence==null?null:VlmResultContract.jsonObject(
                    value.residentAbsence.evidence.toString().getBytes(StandardCharsets.UTF_8)));
            aggregate.put("cancel_requested",value.cancelRequested());aggregate.put("finisher_submitted_monotonic_ns",value.finishSubmitted);
            aggregate.put("finisher_deadline_monotonic_ns",value.finishDeadline);aggregate.put("published_monotonic_ns",System.nanoTime());
            aggregate.put("native_task_session_receipt_fabricated",false);aggregate.put("automatic_retry",false);
            aggregate.put("automatic_restart",false);aggregate.put("cross_task_reuse",false);
            aggregate.put("kv_reused",false);aggregate.put("image_embedding_reused",false);
            aggregate.put("external_model",false);aggregate.put("business_completion_verified",false);
            Stamp receipt=write(new File(value.directory,"vlm-task-terminal.json"),json(aggregate),8*1024*1024);receiptHash=receipt.sha256;
            if(clean)value.residentTaskRetirement.bindTerminal(receipt);
            synchronized(value){
                clean&=!value.finishExpired&&System.nanoTime()<=value.finishDeadline;accepted&=clean&&!value.cancelRequested();
                TaskCleanup proof=new TaskCleanup(clean,started,exited,exitCode,value.generation,value.taskId,accepted,receiptHash);
                if(clean)value.residentLease.releaseAfterTerminalPublication(true);
                value.cleanup=proof;if(clean){lastCleanup=proof;task=null;}
            }
        }catch(Exception failure){
            value.failed=true;value.publicationFailed=true;
            TaskCleanup actual=unknown(value);
            value.cleanup=new TaskCleanup(false,actual.processStarted,actual.processExitObserved,actual.exitCode,
                    value.generation,value.taskId,false,receiptHash);
        }
    }

    private void finishRequest(Round round,Exception failure){
        if(round.owner.resident){finishResidentFailure(round,failure);return;}
        Task value=round.owner;round.beginFinish();
        if(failure!=null)round.failure=describe(failure);
        try{
            if(round.process!=null&&!round.exitObserved){
                round.cancellation.attach(round.process,round.generation,value.taskId);
                value.cancelLease();
                OwnedWorkerCancellation.Exit exit=round.cancellation.awaitCancellation();
                round.exitObserved=exit.observed;round.exitCode=exit.code;
            }
            if(round.process!=null&&round.exitObserved&&round.scope!=null
                    &&value.lease.ownsRequest(round.generation,round.token,round.cancellation,round.process)){
                round.generationCleanup=round.scope.finish(true,round.finishSubmitted,round.finishDeadline);
            }
            round.cleanupKnown=round.process==null||round.exitObserved&&round.generationCleanup!=null&&round.generationCleanup.known;
            if(round.parent!=null){try{round.parent.verify();round.parentCurrent=true;}catch(Exception invalid){round.validation.add("independent_parent_lifetime");}}
            try{requireCurrent(round,true);round.frameCurrent=true;}catch(Exception invalid){round.validation.add("current_frame_ownership");}
            if(round.process!=null)verifyResult(round);
            else round.validation.add("native_process_not_started");
            if(round.timedOut)round.validation.add("original_request_deadline");
            if(round.logLimit)round.validation.add("native_log_bound");
            if(failure!=null)round.validation.add("request_failed_before_acceptance");
            round.contractValid=round.validation.isEmpty();
            round.cleanupKnown=round.cleanupKnown&&System.nanoTime()<=round.finishDeadline;
            publishRequest(round);
            boolean candidate=round.contractValid&&round.cleanupKnown&&!value.failed&&!value.ending
                    &&value.currentLease()&&!value.cancelRequested();
            if(candidate)try{requireCurrent(round,true);}catch(Exception changed){candidate=false;round.failure="current_frame_changed_before_delivery";}
            Map<String,Object> delivery=base(round,"hepta.vlm.request-delivery.v1");
            delivery.put("app_receipt_sha256",round.appReceipt.sha256);delivery.put("success_admitted",candidate);
            delivery.put("callback_already_delivered",false);delivery.put("cleanup_known",round.cleanupKnown);
            delivery.put("model_output_dispatched",false);delivery.put("failure",round.failure);
            round.deliveryReceipt=write(new File(round.directory,"app-delivery.json"),json(delivery),65536);
            if(round.cleanupKnown&&System.nanoTime()<=round.finishDeadline){
                value.lease.retireRequest(round.process,round.exitObserved,round.exitCode,round.generationCleanup,true);
                round.retired=true;
            }else round.cleanupKnown=false;
            if(candidate&&round.retired){
                try{requireCurrent(round,true);round.accepted=true;}
                catch(Exception changed){
                    round.failure="current_frame_changed_at_callback";
                    Map<String,Object> refusal=base(round,"hepta.vlm.request-delivery-rejection.v1");
                    refusal.put("delivery_receipt_sha256",round.deliveryReceipt.sha256);
                    refusal.put("success_delivered",false);refusal.put("reason",round.failure);
                    round.rejectionReceipt=write(new File(round.directory,"app-delivery-rejection.json"),json(refusal),65536);
                }
            }
        }catch(Exception error){
            round.failure=describe(error);round.accepted=false;round.cleanupKnown=false;
            value.publicationFailed=true;
        }finally{
            round.originalInputs.clear(); // Full PNGs are not retained across every task step.
            synchronized(value){
                round.finished=true;
                if(round.retired&&value.current==round)value.current=null;
                if(!round.accepted)value.failed=true;
            }
            try{
                if(round.accepted&&round.callback instanceof AcceptedRequestCallback){
                    AcceptedRequest proof=null;
                    try{proof=produceAcceptedCalendarRequest(round);}
                    catch(Exception refused){
                        round.accepted=false;value.failed=true;round.failure="calendar_model_receipt_not_current";
                        try{
                            Map<String,Object> refusal=base(round,"hepta.vlm.request-delivery-rejection.v1");
                            refusal.put("delivery_receipt_sha256",round.deliveryReceipt.sha256);
                            refusal.put("success_delivered",false);refusal.put("reason",round.failure);
                            round.rejectionReceipt=write(new File(round.directory,"app-delivery-rejection.json"),json(refusal),65536);
                        }catch(Exception unrecorded){value.publicationFailed=true;round.cleanupKnown=false;}
                    }
                    if(proof!=null)((AcceptedRequestCallback)round.callback).onAcceptedRequest(proof);
                    else round.callback.onFailure(round.failure,round.cleanupKnown);
                }else if(round.accepted)round.callback.onSuccess(round.rawText,round.requestId);
                else round.callback.onFailure(round.failure==null?"visual request was not accepted: "+round.validation:round.failure,round.cleanupKnown);
            }catch(RuntimeException callbackFailure){
                round.accepted=false;value.failed=true;
                // Client code cannot release ownership or trigger another generation.
            }
        }
    }
    private void verifyResult(Round round)throws Exception{
        if(round.parent==null||round.scope==null){round.validation.add("independent_scope_unavailable");return;}
        try{
            File path=new File(round.generationDirectory,"worker-generation.identity");
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,WorkerGenerationProof.IDENTITY_LIMIT,true);
            round.identity=WorkerGenerationProof.identity(read.bytes,round.parent.expected(round.owner.taskId,round.generation,round.token));
            round.originalInputs.put("worker-generation.identity",read.bytes);
            round.inputStamps.put("worker-generation.identity",new Stamp(path,WorkerGenerationProof.IDENTITY_LIMIT,read.bytes));
            read.unchangedPath();
        }catch(Exception missing){round.validation.add("independent_generation_identity");}
        Map<String,byte[]> sidecars=new LinkedHashMap<>();
        for(String name:VlmResultContract.requiredSidecarNames()){
            int bound=sidecarLimit(name);
            try{
                File path=new File(round.directory,name);MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,bound,true);
                sidecars.put(name,read.bytes);round.sidecarStamps.put(name,new Stamp(path,bound,read.bytes));read.unchangedPath();
            }catch(Exception missing){round.validation.add("sidecar_unavailable:"+name);}
        }
        for(Stamp stamp:round.inputStamps.values())stamp.verify();
        for(FileIdentity stamp:round.modelFiles)stamp.verify();
        for(FileIdentity stamp:round.runtimeFiles)stamp.verify();
        if(round.identity==null||!sidecars.containsKey("native-result.json"))return;
        Map<String,Object> nativeResult=VlmResultContract.jsonObject(sidecars.get("native-result.json"));
        round.audit.put("native_receipt",nativeResult);
        OwnedWorkerCancellation.Snapshot cancelled=round.cancellation.snapshot();
        boolean owns=round.owner.lease.ownsRequest(round.generation,round.token,round.cancellation,round.process)
                &&round.frameCurrent;
        VlmResultContract.Lifecycle lifecycle=new VlmResultContract.Lifecycle(round.exitObserved,
                round.generationCleanup!=null&&round.generationCleanup.known,
                round.generationCleanup!=null&&round.generationCleanup.unforced()&&cancelled.forceAttempts==0,
                round.parentCurrent,owns,round.owner.cancelRequested());
        VlmResultContract.Expected expected=new VlmResultContract.Expected(round.owner.taskId,round.generation,round.requestId,
                round.token,round.parent.uid,round.parent.pid,(int)round.identity.leaderPid,round.parent.start,
                round.identity.leaderStart,round.parent.boot,visualProfile,round.originalInputs,
                round.currentFrame,round.taskOwner,System.nanoTime(),lifecycle,modelOnly,
                modelOnly==null&&configuration.generalGuiOwlToolsConfiguration()?configuration:null);
        round.validation.addAll(VlmResultContract.verify(nativeResult,sidecars,expected,
                round.exitObserved&&round.exitCode!=null?round.exitCode.intValue():-1));
        if(sidecars.containsKey("raw.txt"))round.rawText=MobiMindContract.utf8(sidecars.get("raw.txt"));
    }
    private void publishRequest(Round round)throws Exception{
        if(!round.directory.isDirectory()){
            // A preflight rejection has no child and still receives create-only evidence.
            need(round.process==null,"started visual process lost its private directory");reserveRoundDirectory(round);
        }
        Map<String,Object> receipt=base(round,"hepta.vlm.app-request.v1");
        receipt.putAll(round.audit);receipt.put("profile",configuration.profile.id);
        receipt.put("serial_generations",true);receipt.put("context_tokens",configuration.contextTokens);receipt.put("threads",4);
        receipt.put("lm_device_requested","HTP0");receipt.put("vision_device_requested","GPUOpenCL");
        receipt.put("maximum_output_tokens",round.maximumTokens);receipt.put("original_deadline_monotonic_ns",round.deadline);
        receipt.put("submitted_monotonic_ns",round.submitted);receipt.put("finished_monotonic_ns",System.nanoTime());
        receipt.put("finisher_submitted_monotonic_ns",round.finishSubmitted);
        receipt.put("finisher_deadline_monotonic_ns",round.finishDeadline);
        receipt.put("process_started",round.process!=null);receipt.put("process_exit_observed",round.exitObserved);
        receipt.put("actual_exit_code",round.exitCode);receipt.put("cleanup_known",round.cleanupKnown);
        receipt.put("generation_cleanup",round.generationCleanup==null?null:VlmResultContract.jsonObject(
                round.generationCleanup.evidence.toString().getBytes(StandardCharsets.UTF_8)));
        receipt.put("native_contract_valid",round.contractValid);receipt.put("validation_errors",new ArrayList<>(round.validation));
        receipt.put("failure",round.failure);receipt.put("timeout_observed",round.timedOut);receipt.put("log_limit_observed",round.logLimit);
        receipt.put("cancellation",cancellation(round.cancellation.snapshot()));
        receipt.put("original_inputs",stamps(round.inputStamps));receipt.put("native_sidecars",stamps(round.sidecarStamps));
        receipt.put("original_task_owner",round.originalOwner==null?null:round.originalOwner.evidence());
        receipt.put("request_pending",round.requestPending==null?null:round.requestPending.evidence());
        receipt.put("image_transformed_by_app",false);receipt.put("automatic_retry",false);receipt.put("automatic_restart",false);
        receipt.put("automatic_device_fallback",false);receipt.put("external_model",false);
        receipt.put("actions_dispatched",false);receipt.put("business_completion_verified",false);
        round.appReceipt=write(new File(round.directory,"app-receipt.json"),json(receipt),RECEIPT_LIMIT);
    }
    /** Actual accepted measurement only. No Android or ordinary-profile authority. */
    Map<String,Object> modelOnlyAcceptedReceipt(GuiOwlModelOnlySession.Permit permit,String requestId)throws Exception{
        need(modelOnly!=null&&permit==modelOnly,"original private model-only permit required");
        permit.requireConfiguration(configuration,engine);Task value=task;final Round round;
        need(value!=null&&value.resident&&value.currentLease(),"original live model-only task required");
        synchronized(value){
            need(!value.failed&&!value.ending&&!value.publicationFailed&&value.current==null&&!value.rounds.isEmpty(),
                    "model-only request is not retired");
            round=value.rounds.get(value.rounds.size()-1);
            need(round.requestId.equals(requestId)&&round.accepted&&round.finished&&round.retired&&round.contractValid
                    &&round.retirement!=null&&round.appReceipt!=null&&round.deliveryReceipt!=null
                    &&round.rejectionReceipt==null,"exact accepted original model-only request required");
        }
        round.retirement.requireHeld(value.residentSession,value.residentProcess,false);
        round.appReceipt.verify();round.deliveryReceipt.verify();
        for(Stamp stamp:round.sidecarStamps.values())stamp.verify();
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("schema","hepta.gui-owl-model-only-accepted-request.v1");
        result.put("task_id",value.taskId);result.put("task_generation",value.generation);
        result.put("worker_generation",round.generation);result.put("request_id",round.requestId);
        result.put("request_sequence",round.residentSequence);result.put("profile",configuration.profile.id);
        result.put("context_tokens",configuration.contextTokens);result.put("app_receipt",round.appReceipt.evidence());
        result.put("delivery_receipt",round.deliveryReceipt.evidence());result.put("native_sidecars",stamps(round.sidecarStamps));
        result.put("native_receipt",round.audit.get("native_receipt"));
        result.put("model_output_dispatch_allowed",false);result.put("business_completion_verified",false);
        result.put("request_retirement_known",true);result.put("task_cleanup_known",false);
        result.put("kernel_rss_hwm_is_not_cpu_npu_gpu_total_peak",true);
        return VlmResultContract.jsonObject(json(result));
    }

    @Override public synchronized TaskCleanup endTask(String expectedTaskId){
        TaskCleanup.requireTaskId(expectedTaskId);
        final Task value=task;
        if(value==null){
            // A bootstrap failure may occur before beginTask. Preserve repeated
            // cleanup for its actual task without borrowing the previous task.
            TaskCleanup previous=lastCleanup;
            return previous!=null&&expectedTaskId.equals(previous.taskId)
                    ?TaskCleanup.requireTask(expectedTaskId,previous):TaskCleanup.noWorker(expectedTaskId);
        }
        if(!expectedTaskId.equals(value.taskId))
            throw new IllegalStateException("visual model slot is owned by a different task");
        return TaskCleanup.requireTask(expectedTaskId,endTask());
    }
    @Override public TaskCleanup endTask(){
        final Task value=task;if(value==null)return lastCleanup==null?TaskCleanup.noWorker():lastCleanup;
        Future<?> finisher;
        try{
            synchronized(value){
                if(value.cleanup!=null)return value.cleanup;
                value.ending=true;value.endLease();
                Round current=value.current;
                if(current!=null&&!current.finished){current.beginFinish();value.cancelLease();}
                if(value.finisher==null){
                    if(value.finishSubmitted!=0)throw new IllegalStateException("task finisher submission already attempted");
                    value.finishSubmitted=value.resident&&value.residentFinishSubmitted!=0
                            ?value.residentFinishSubmitted:System.nanoTime();
                    value.finishDeadline=value.resident&&value.residentFinishDeadline!=0?value.residentFinishDeadline
                            :Math.addExact(value.finishSubmitted,TimeUnit.MILLISECONDS.toNanos(OwnedWorkerCancellation.FINISH_FUTURE_MILLIS));
                    if(value.resident)value.beginResidentFinish(value.finishSubmitted,value.finishDeadline);
                    if(current!=null&&!current.finished&&current.finishDeadline!=0)
                        value.finishDeadline=Math.min(value.finishDeadline,current.finishDeadline);
                    value.finisher=value.submit(new Runnable(){public void run(){finishTask(value);}});
                }
                finisher=value.finisher;
            }
            finisher.get(Math.max(0,value.finishDeadline-System.nanoTime()),TimeUnit.NANOSECONDS);
            if(value.cleanup==null)throw new IOException("aggregate task terminal was not published");
            return value.cleanup;
        }catch(Exception failure){
            if(failure instanceof InterruptedException)Thread.currentThread().interrupt();
            synchronized(value){
                if(value.cleanup!=null&&value.cleanup.cleanupKnown)return value.cleanup;
                value.finishExpired=true;value.failed=true;
            }
            value.cancelLease();
            return unknown(value);
        }
    }
    private void finishTask(Task value){
        if(value.resident){finishResidentTask(value);return;}
        boolean anyStarted=false,allExited=true,allClean=value.pendingPublished&&!value.publicationFailed;
        boolean allAccepted=!value.rounds.isEmpty()&&!value.failed&&!value.cancelRequested();
        Integer firstNonzero=null;String receiptHash=null;List<Map<String,Object>> rows=new ArrayList<>();
        try{
            need(value.pendingReceipt!=null,"original task reservation missing");value.pendingReceipt.verify();
            for(Round round:value.rounds){
                need(System.nanoTime()<=value.finishDeadline&&!value.finishExpired,"original task finisher budget expired");
                anyStarted|=round.process!=null;
                if(round.process!=null){
                    allExited&=round.exitObserved&&!round.process.isAlive()&&round.exitCode!=null
                            &&round.process.exitValue()==round.exitCode.intValue();
                    if(round.exitCode!=null&&round.exitCode.intValue()!=0&&firstNonzero==null)firstNonzero=round.exitCode;
                }
                allClean&=round.finished&&round.retired&&round.cleanupKnown;
                allAccepted&=round.accepted&&round.contractValid&&round.exitObserved&&Integer.valueOf(0).equals(round.exitCode);
                need(round.appReceipt!=null&&round.deliveryReceipt!=null,"request terminal publication missing");
                round.appReceipt.verify();round.deliveryReceipt.verify();
                if(round.rejectionReceipt!=null)round.rejectionReceipt.verify();
                if(round.originalOwner!=null)round.originalOwner.verify();
                if(round.requestPending!=null)round.requestPending.verify();
                for(Stamp stamp:round.inputStamps.values())stamp.verify();
                for(Stamp stamp:round.sidecarStamps.values())stamp.verify();
                if(round.generationCleanup!=null&&round.generationCleanup.known){
                    String path=round.generationCleanup.evidence.getString("native_receipt_file");
                    String hash=round.generationCleanup.evidence.getString("native_receipt_sha256");
                    byte[] raw=MobiMindPrivateFiles.read(new File(path),WorkerGenerationProof.RECEIPT_LIMIT,true).bytes;
                    need(hash.equals(MobiMindContract.sha(raw)),"original generation cleanup receipt changed");
                }
                Map<String,Object> row=base(round,"hepta.vlm.serial-generation-summary.v1");
                row.put("app_receipt",round.appReceipt.evidence());row.put("delivery_receipt",round.deliveryReceipt.evidence());
                row.put("delivery_rejection",round.rejectionReceipt==null?null:round.rejectionReceipt.evidence());
                row.put("native_receipt",round.sidecarStamps.containsKey("native-result.json")
                        ?round.sidecarStamps.get("native-result.json").evidence():null);
                row.put("process_started",round.process!=null);row.put("process_exit_observed",round.exitObserved);
                row.put("actual_exit_code",round.exitCode);row.put("cleanup_known",round.cleanupKnown);
                row.put("native_contract_valid",round.contractValid);row.put("success_callback_returned",round.accepted);
                row.put("generation_cleanup",round.generationCleanup==null?null:VlmResultContract.jsonObject(
                        round.generationCleanup.evidence.toString().getBytes(StandardCharsets.UTF_8)));
                rows.add(row);
            }
            allClean&=!value.lease.requestPending()&&value.currentLease()&&!value.finishExpired;
            allAccepted&=anyStarted&&allExited&&allClean&&!value.cancelRequested();
            Map<String,Object> aggregate=new LinkedHashMap<>();
            aggregate.put("schema",TASK_SCHEMA);aggregate.put("task_id",value.taskId);
            aggregate.put("task_generation",value.generation);aggregate.put("generation_semantics","logical_task_reservation");
            aggregate.put("serial_generations",true);aggregate.put("requests",rows);
            aggregate.put("original_pending",value.pendingReceipt.evidence());
            aggregate.put("process_started",anyStarted);aggregate.put("all_started_process_exits_observed",anyStarted&&allExited);
            aggregate.put("cleanup_known",allClean);aggregate.put("all_request_bindings_valid",allAccepted);
            aggregate.put("aggregate_exit_code",allAccepted?Integer.valueOf(0):firstNonzero);
            aggregate.put("aggregate_exit_zero_semantics","all_serial_requests_accepted_with_actual_exit_zero_and_generation_cleanup");
            aggregate.put("cancel_requested",value.cancelRequested());
            aggregate.put("finisher_submitted_monotonic_ns",value.finishSubmitted);
            aggregate.put("finisher_deadline_monotonic_ns",value.finishDeadline);
            aggregate.put("published_monotonic_ns",System.nanoTime());
            aggregate.put("native_task_session_receipt_fabricated",false);aggregate.put("automatic_retry",false);
            aggregate.put("automatic_restart",false);aggregate.put("cross_task_reuse",false);
            aggregate.put("external_model",false);aggregate.put("business_completion_verified",false);
            Stamp receipt=write(new File(value.directory,"vlm-task-terminal.json"),json(aggregate),8*1024*1024);
            receiptHash=receipt.sha256;
            synchronized(value){
                allClean&=!value.finishExpired&&System.nanoTime()<=value.finishDeadline;
                allAccepted&=allClean&&!value.cancelRequested();
                TaskCleanup proof=new TaskCleanup(allClean,anyStarted,anyStarted&&allExited,
                        allAccepted?Integer.valueOf(0):firstNonzero,value.generation,value.taskId,allAccepted,receiptHash);
                if(allClean)value.lease.releaseAfterTerminalPublication(true);
                value.cleanup=proof;
                if(allClean){lastCleanup=proof;task=null;}
            }
        }catch(Exception failure){
            value.failed=true;value.publicationFailed=true;
            TaskCleanup observed=unknown(value);
            value.cleanup=new TaskCleanup(false,observed.processStarted,observed.processExitObserved,observed.exitCode,
                    value.generation,value.taskId,false,receiptHash);
        }
    }
    private static TaskCleanup unknown(Task value){
        if(value.resident)return new TaskCleanup(false,value.residentProcess!=null,
                residentActualExitObserved(value),
                residentActualExitCode(value),value.generation,value.taskId,false,null);
        boolean started=false,exited=true;Integer nonzero=null;
        synchronized(value){for(Round round:value.rounds){
            started|=round.process!=null;
            if(round.process!=null){exited&=round.exitObserved;if(round.exitCode!=null&&round.exitCode.intValue()!=0)nonzero=round.exitCode;}
        }}
        return new TaskCleanup(false,started,started&&exited,nonzero,value.generation,value.taskId,false,null);
    }
    private static Map<String,Object> base(Round round,String schema){
        Map<String,Object> out=new LinkedHashMap<>();out.put("schema",schema);out.put("task_id",round.owner.taskId);
        out.put("task_generation",round.owner.generation);out.put("generation",round.generation);
        out.put("request_id",round.requestId);out.put("scope_token",round.token);
        out.put("owner_sha256",round.frame.ownerSha256);out.put("observation_id",round.frame.observationId);
        out.put("background_generation",round.frame.backgroundGeneration);return out;
    }
    private static Map<String,Object> cancellation(OwnedWorkerCancellation.Snapshot snapshot){
        Map<String,Object> out=new LinkedHashMap<>();out.put("schema","hepta.owned-worker-cancellation.v1");
        out.put("worker_generation",snapshot.generation);out.put("task_id",snapshot.taskId);
        out.put("requested",snapshot.requested);out.put("process_bound",snapshot.processBound);
        out.put("policy",snapshot.policy);out.put("cooperative_grace_ms",snapshot.cooperativeGraceMillis);
        out.put("force_observation_ms",OwnedWorkerCancellation.FORCE_OBSERVATION_MILLIS);
        out.put("finish_future_ms",snapshot.finishFutureMillis);out.put("term_destroy_attempts",snapshot.termAttempts);
        out.put("force_destroy_attempts",snapshot.forceAttempts);out.put("term_destroy_returned",snapshot.termReturned);
        out.put("force_destroy_returned",snapshot.forceReturned);out.put("signal_error",snapshot.signalError);
        out.put("exit_observed_by_cancellation_wait",snapshot.exitObserved);out.put("cancellation_wait_exit_code",snapshot.exitCode);
        out.put("normal_process_wait_is_recorded_separately",true);return out;
    }
    private static Map<String,Object> stamps(Map<String,Stamp> values){
        Map<String,Object> out=new LinkedHashMap<>();for(Map.Entry<String,Stamp> row:values.entrySet())out.put(row.getKey(),row.getValue().evidence());return out;
    }
    private static int sidecarLimit(String name){
        if("native-result.json".equals(name))return 262144;
        if("raw.txt".equals(name)||"gguf-chat-template.jinja".equals(name))return 65536;
        return 1048576;
    }
    private static Stamp write(File path,byte[] contents,int limit)throws Exception{
        need(contents.length<=limit,"private evidence exceeds bound");
        MobiMindPrivateFiles.writeNew(path,contents);
        MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,limit,true);
        need(Arrays.equals(contents,read.bytes),"durable private evidence readback differs");read.unchangedPath();
        return new Stamp(path,limit,read.bytes);
    }
    private static byte[] json(Map<String,?> value){return VlmResultContract.canonicalJson(value).getBytes(StandardCharsets.UTF_8);}
    private static byte[] text(String value,int limit)throws Exception{
        need(value!=null&&!value.isEmpty()&&value.indexOf('\0')<0,"original text missing or contains NUL");
        ByteBuffer encoded=StandardCharsets.UTF_8.newEncoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).encode(java.nio.CharBuffer.wrap(value));
        byte[] bytes=new byte[encoded.remaining()];encoded.get(bytes);need(bytes.length<=limit,"original text exceeds bound");return bytes;
    }
    private static byte[] proc(File path,int limit)throws IOException{
        try(FileInputStream in=new FileInputStream(path);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[1024];for(int n;(n=in.read(buffer))!=-1;){
                if(out.size()+n>limit)throw new IOException("bounded process evidence exceeded");out.write(buffer,0,n);
            }return out.toByteArray();
        }
    }
    private static boolean same(StructStat a,StructStat b){
        return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_size==b.st_size&&a.st_uid==b.st_uid
                &&a.st_mode==b.st_mode&&a.st_nlink==b.st_nlink&&a.st_mtime==b.st_mtime&&a.st_ctime==b.st_ctime;
    }
    private static void need(boolean value,String reason)throws IOException{if(!value)throw new IOException(reason);}
    private static String describe(Exception failure){return failure.getClass().getSimpleName()+": "+String.valueOf(failure.getMessage());}
}
