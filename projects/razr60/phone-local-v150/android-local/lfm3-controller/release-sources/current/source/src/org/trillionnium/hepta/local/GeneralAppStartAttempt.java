package org.trillionnium.hepta.local;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.SystemClock;
import android.provider.Settings;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.UUID;
import org.json.JSONObject;

/** Immutable evidence of one visible Start. This is not a business task,
 * lease, retry permit, cleanup proof, model result, or input authority. */
final class GeneralAppStartAttempt {
    static final String DIRECTORY="general-app-start-attempts-v1";
    static final String SCHEMA="hepta.general-app-start-attempt.v1";
    private static final String PROCESS_INSTANCE=UUID.randomUUID().toString();
    interface Clock {long elapsed();long wall();}
    interface Store {void writeNew(String name,byte[] bytes)throws Exception;}
    enum Phase {PREPARING,HANDOFF_STARTED,ADMITTED,REJECTED,HANDOFF_FAILED,EVIDENCE_UNAVAILABLE}
    final String id,instructionSha256,requestSha256;
    private final String request,selectionKey,budgetId;
    private final Object controller,runtime;
    private final boolean automatic;
    private final Thread ownerThread;
    private final Clock clock;
    private final Store store;
    private final long startedElapsed;
    private Phase phase=Phase.EVIDENCE_UNAVAILABLE;
    private String stage="UI_PREPARATION",failureMessage;

    /** Real production state machine; HOST tests inject only clocks and file I/O. */
    GeneralAppStartAttempt(String id,String owner,Object controller,Object runtime,boolean automatic,
            String selectionKey,String budgetId,JSONObject binding,Clock clock,Store store){
        if(id==null||!id.matches("[0-9a-f]{32}")||binding==null||clock==null||store==null)
            throw new IllegalArgumentException("original Start identity and recorder required");
        this.id=id;instructionSha256=owner==null?null:sha(owner.getBytes(StandardCharsets.UTF_8));
        this.controller=controller;this.runtime=runtime;this.automatic=automatic;
        this.selectionKey=selectionKey(automatic,selectionKey);this.budgetId=budgetId;this.clock=clock;this.store=store;
        ownerThread=Thread.currentThread();startedElapsed=clock.elapsed();
        if(startedElapsed<0)throw new IllegalArgumentException("Start monotonic clock unavailable");
        request=new JSONObject().put("schema",SCHEMA).put("attempt_id",id)
                .put("instruction_present",owner!=null).put("instruction_sha256",nullable(instructionSha256))
                .put("started_elapsed_ms",startedElapsed).put("started_wall_ms",clock.wall())
                .put("binding",new JSONObject(binding.toString()).put("selected_target_sha256",nullable(this.selectionKey))).put("business_task_created",false)
                .put("input_authority",false).put("cleanup_authority",false).toString();
        byte[] bytes=request.getBytes(StandardCharsets.UTF_8);requestSha256=sha(bytes);
        if(bytes.length>32768)throw new IllegalArgumentException("Start evidence above bound");
        try{store.writeNew("request.json",bytes);phase=Phase.PREPARING;}
        catch(Exception unavailable){failureMessage=message(unavailable);}
    }
    synchronized Phase phase(){return phase;}
    private void thread(){if(Thread.currentThread()!=ownerThread)throw new IllegalStateException("Start belongs to its original UI thread");}
    synchronized void requirePreparing(){thread();if(phase!=Phase.PREPARING)
        throw new IllegalStateException("本次开始证据未能完整保存；任务未派发。"+(failureMessage==null?"":" "+failureMessage));}
    synchronized void stage(String value){requirePreparing();if(value==null||!value.matches("[A-Z_]{1,64}"))
        throw new IllegalArgumentException("original preparation stage required");stage=value;}
    synchronized void requireOwner(String owner){requirePreparing();
        if(!equal(instructionSha256,owner==null?null:sha(owner.getBytes(StandardCharsets.UTF_8))))
            throw new IllegalStateException("Start instruction identity changed");}
    synchronized void requireRuntime(Object expected){requirePreparing();if(runtime!=expected)
        throw new IllegalStateException("Start runtime generation changed");}

    /** Called only by audited synchronous UI/Session preparation, before handoff.
     * A failed or partial write can never reopen the attempt for a second decision. */
    synchronized boolean rejectBeforeHandoff(Throwable failure){
        thread();if(phase!=Phase.PREPARING)return false;
        phase=Phase.EVIDENCE_UNAVAILABLE;failureMessage=message(failure);
        try{
            JSONObject result=record("REJECTED_BEFORE_HANDOFF",null).put("reason",failureMessage)
                    .put("error_class",failure==null?JSONObject.NULL:failure.getClass().getName())
                    .put("this_attempt_created_run",false).put("this_attempt_requested_foreground_service",false)
                    .put("this_attempt_dispatched_worker",false).put("this_attempt_launched_target_app",false)
                    .put("this_attempt_requested_model",false);
            if(failure instanceof GeneralAppStartMemory.Refusal){
                GeneralAppStartMemory.Refusal refused=(GeneralAppStartMemory.Refusal)failure;
                result.put("reason_code",refused.code);
                if(refused.memory!=null)result.put("memory",new JSONObject()
                        .put("available_bytes",refused.memory.availableBytes)
                        .put("minimum_available_bytes",refused.minimum)
                        .put("measurement_valid",refused.memory.measurementValid)
                        .put("low_memory",refused.memory.lowMemory).put("source",refused.memory.source)
                        .put("kernel_status",refused.memory.kernelStatus));
            }
            write("outcome.json",result);phase=Phase.REJECTED;return true;
        }catch(Exception unavailable){failureMessage=failureMessage+"\n拒绝证据保存失败："+message(unavailable);return false;}
    }
    /** Boundary BEFORE new Run. From here, no exception may claim a no-effect rejection. */
    synchronized void handoff(){requirePreparing();stage="SESSION_HANDOFF";phase=Phase.EVIDENCE_UNAVAILABLE;
        try{write("handoff.json",record("HANDOFF_STARTED",null));phase=Phase.HANDOFF_STARTED;}
        catch(Exception unavailable){failureMessage=message(unavailable);throw evidenceFailure(unavailable);}}
    /** Called inside the original session admission lock after its original checks,
     * before active assignment. ADMITTED is not a claim that a worker or model ran. */
    synchronized void admit(String task){thread();if(phase!=Phase.HANDOFF_STARTED||task==null||!task.matches("[0-9a-f]{32}"))
        throw new IllegalStateException("original handoff and task identity required");
        stage="SESSION_ADMISSION";phase=Phase.EVIDENCE_UNAVAILABLE;
        try{write("outcome.json",record("ADMITTED",task));phase=Phase.ADMITTED;}
        catch(Exception unavailable){failureMessage=message(unavailable);throw evidenceFailure(unavailable);}}
    /** A terminal failure of this original handoff, never a pre-Run rejection.
     * The caller is confined to construction/binding/admission before FGS or worker
     * dispatch. An unreturned constructor leaves creation/effects unknown. Failed
     * admission publication and every already-terminal phase remain untouched. */
    synchronized boolean failAfterHandoffBeforeAdmission(String failureStage,String allocatedTask,Throwable failure){
        thread();if(phase!=Phase.HANDOFF_STARTED)return false;
        boolean constructed=allocatedTask!=null;
        if(failure==null||!("RUN_CONSTRUCTION".equals(failureStage)||"RUN_BINDING".equals(failureStage)
                ||"SESSION_ADMISSION".equals(failureStage))
                ||constructed&&!allocatedTask.matches("[0-9a-f]{32}")
                ||"RUN_CONSTRUCTION".equals(failureStage)==constructed)
            throw new IllegalArgumentException("exact original pre-admission failure boundary required");
        phase=Phase.EVIDENCE_UNAVAILABLE;stage=failureStage;failureMessage=message(failure);
        try{
            Object laterDispatch=constructed?Boolean.FALSE:JSONObject.NULL;
            JSONObject result=record("FAILED_AFTER_HANDOFF_BEFORE_ADMISSION",null)
                    .put("publication_semantics","immutable_terminal_after_original_pre_admission_exception")
                    .put("reason",failureMessage).put("error_class",failure.getClass().getName())
                    .put("allocated_task_id",nullable(allocatedTask))
                    .put("run_construction",constructed?"RETURNED":"NOT_RETURNED_UNKNOWN")
                    .put("this_attempt_created_run",constructed?Boolean.TRUE:JSONObject.NULL)
                    .put("this_attempt_published_admission",false)
                    .put("this_attempt_requested_foreground_service",laterDispatch)
                    .put("this_attempt_dispatched_worker",laterDispatch)
                    .put("this_attempt_launched_target_app",laterDispatch)
                    .put("this_attempt_requested_model",laterDispatch)
                    .put("pre_run_rejection",false).put("cleanup_established",false);
            write("outcome.json",result);phase=Phase.HANDOFF_FAILED;return true;
        }catch(Exception unavailable){
            failureMessage=failureMessage+"\n交接失败终结记录未能完整保存："+message(unavailable);return false;
        }
    }
    private JSONObject record(String outcome,String task){
        long now=clock.elapsed();if(now<startedElapsed)throw new IllegalStateException("Start monotonic clock regressed");
        return new JSONObject().put("schema",SCHEMA+".decision").put("attempt_id",id)
                .put("request_sha256",requestSha256).put("request",new JSONObject(request))
                .put("stage",stage).put("outcome",outcome).put("publication_semantics","write_ahead_decision_not_caller_acknowledgement").put("decided_elapsed_ms",now)
                .put("decided_wall_ms",clock.wall()).put("admitted_task_id",nullable(task))
                .put("business_completion_claimed",false).put("model_inference_claimed",false)
                .put("input_authority",false).put("cleanup_authority",false)
                .put("automatic_retry",false);
    }
    private void write(String name,JSONObject value)throws Exception{
        byte[] bytes=value.toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length>65536)throw new IllegalStateException("Start decision above bound");
        store.writeNew(name,bytes);
    }
    synchronized boolean current(Object controller,Object runtime,String owner,boolean automatic,String selectionKey,String budgetId){
        return this.controller==controller&&this.runtime==runtime&&this.automatic==automatic
                &&equal(this.selectionKey,selectionKey(automatic,selectionKey))&&equal(this.budgetId,budgetId)
                &&equal(instructionSha256,owner==null?null:sha(owner.getBytes(StandardCharsets.UTF_8)));
    }
    synchronized boolean rejectedOrUnavailable(){return phase==Phase.REJECTED||phase==Phase.HANDOFF_FAILED||phase==Phase.EVIDENCE_UNAVAILABLE;}
    synchronized String failurePresentation(Throwable error){
        if(phase==Phase.REJECTED)return "暂不能开始通用任务："+failureMessage+"\n本次开始未受理，拒绝记录已保存。调整后再次点击开始会重新核验。";
        if(phase==Phase.HANDOFF_FAILED)return "本次开始在任务受理前失败；原交接与终结记录已保存。该记录不授予清理或自动重试权限。\n"+failureMessage;
        if(phase==Phase.ADMITTED)return "本次任务已受理；后续状态请查看任务与清理记录。\n"+message(error);
        if(phase==Phase.HANDOFF_STARTED)return "本次开始已进入任务交接，当前结果尚未确认；请查看原任务记录，不要重复开始。\n"+message(error);
        return "暂不能开始通用任务：本次开始证据保存不完整，未继续派发；不能用旧记录代替本次结果。\n"
                +(failureMessage==null?message(error):failureMessage);
    }
    static String readinessTitle(boolean running,boolean ready,boolean currentRefusal){
        return running?"通用后台任务进行中":currentRefusal?"暂不能开始通用任务":ready?"可以开始通用后台任务":"通用后台任务待准备";
    }
    private static IllegalStateException evidenceFailure(Exception failure){return new IllegalStateException("本次开始证据未能完整保存，未继续派发。",failure);}
    private static String selectionKey(boolean automatic,String selectedKey){return automatic?null:selectedKey;}
    static String selectionKey(GeneralAppPreferences.Selection selection){return selection==null?null:selection.target.sha256;}
    static GeneralAppStartAttempt fromOwnerButton(MainActivity activity,LocalModelEngine engine,String owner,String source,
            boolean automatic,GeneralAppPreferences.Selection selected,String budgetId,boolean budgetSaved)throws Exception{
        final Context context=activity.getApplicationContext();
        final LocalModelEngine.RuntimeGeneration generation=engine==null?null:engine.runtimeGeneration();
        JSONObject binding=new JSONObject().put("source",nullable(source)).put("selection_mode",automatic?"automatic":"selected")
                .put("selected_target_sha256",nullable(selectionKey(selected))).put("budget_id",nullable(budgetId))
                .put("budget_saved",budgetSaved).put("app_uid",android.os.Process.myUid())
                .put("app_pid",android.os.Process.myPid()).put("process_instance",PROCESS_INSTANCE)
                .put("package",context.getPackageName());
        try{PackageInfo info=context.getPackageManager().getPackageInfo(context.getPackageName(),0);
            binding.put("version_code",info.getLongVersionCode()).put("version_name",nullable(info.versionName))
                    .put("last_update_time",info.lastUpdateTime);}
        catch(Exception unavailable){binding.put("installation_observation_error",message(unavailable));}
        try{binding.put("boot_count",Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT));}
        catch(Exception unavailable){binding.put("boot_count",JSONObject.NULL).put("boot_observation_error",message(unavailable));}
        binding.put("runtime_generation_id",generation==null?JSONObject.NULL:generation.id);
        RuntimeConfigTransaction.Snapshot snapshot=generation==null?null:generation.source;
        binding.put("configuration_source_known",snapshot!=null)
                .put("configuration_file_present",snapshot==null?JSONObject.NULL:snapshot.exists)
                .put("configuration_bytes",snapshot==null?JSONObject.NULL:snapshot.bytes.length)
                .put("configuration_sha256",snapshot==null?JSONObject.NULL:snapshot.sha());
        if(generation!=null){
            if(generation.error!=null)binding.put("runtime_configuration_error",generation.error);
            LocalRuntimeConfig config=generation.config;
            if(config!=null)binding.put("runtime_configuration",new JSONObject().put("model_profile",config.profile.id)
                    .put("model_sha256",config.profile.sha256).put("compute",config.compute)
                    .put("context_tokens",config.contextTokens).put("threads",config.threads)
                    .put("visual_observation_only",config.visualObservationOnly)
                    .put("minimum_available_bytes",config.profile.minimumAvailableBytes));
        }
        binding.put("controller",activity.generalStartControllerObservation());
        final String id=UUID.randomUUID().toString().replace("-","");
        // Directory/open/fsync failures also occur inside the Attempt recorder:
        // the caller receives this new UNKNOWN attempt, never the previous one.
        Store store=new Store(){
            private File directory;
            public void writeNew(String name,byte[] bytes)throws Exception{
                if(!"request.json".equals(name)&&!"handoff.json".equals(name)&&!"outcome.json".equals(name))
                    throw new IllegalArgumentException("fixed Start evidence filename required");
                if(directory==null){
                    if(!"request.json".equals(name))throw new IllegalStateException("original request must be recorded first");
                    File root=MobiMindPrivateFiles.directory(new File(RuntimeConfigTransaction.contextFiles(context),DIRECTORY),false);
                    directory=MobiMindPrivateFiles.directory(new File(root,id),true);MobiMindPrivateFiles.syncDirectory(root);
                }
                MobiMindPrivateFiles.directory(directory,false);
                File path=new File(directory,name);MobiMindPrivateFiles.writeNew(path,bytes);
                if(!Arrays.equals(bytes,MobiMindPrivateFiles.read(path,65536,true).bytes))
                    throw new IllegalStateException("Start evidence readback differs");
            }
        };
        return new GeneralAppStartAttempt(id,owner,activity,generation,automatic,selectionKey(selected),budgetId,binding,
                new Clock(){public long elapsed(){return SystemClock.elapsedRealtime();}public long wall(){return System.currentTimeMillis();}},store);
    }
    private static boolean equal(Object a,Object b){return a==null?b==null:a.equals(b);}
    private static Object nullable(Object value){return value==null?JSONObject.NULL:value;}
    private static String message(Throwable error){String value=error==null?"unknown":String.valueOf(error.getMessage());return value.length()>2048?value.substring(0,2048):value;}
    private static String sha(byte[] bytes){try{byte[] digest=MessageDigest.getInstance("SHA-256").digest(bytes);StringBuilder out=new StringBuilder();
        for(byte b:digest)out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return out.toString();}
        catch(Exception unavailable){throw new IllegalStateException("Start checksum unavailable",unavailable);}}
}
