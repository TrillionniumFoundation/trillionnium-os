package org.trillionnium.hepta.local;

import android.os.Looper;
import android.os.SystemClock;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.GeneralAppPermissionRequest;
import org.trillionnium.hepta.background.PermissionWindowObservation;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.PublicPermissionControllerUi;

/** Captured General-Run adapter for the already qualified Ctrip deny-only
 * initializer. It is not a generic permission policy and never changes the
 * business App set, original four-second AX readiness, or model tool grammar. */
final class GeneralAppPermissionPreparation {
    /** MainActivity supplies its original ordinary Start-button locator. Root
     * still resolves the real controller task and authenticated socket peer. */
    static final class Start {
        final NativeAppGoal goal;
        final PublicPermissionControllerUi.Locator locator;
        final boolean runtimeHandoff;
        private final MainActivity controller;
        private final GeneralAppStartAttempt originalAttempt;
        private GeneralAppSession.Run boundRun;
        private LocalModelEngine.RuntimeGeneration boundRuntime;
        private HeptaAccessibilityService boundService;
        private boolean consumed,retired,preselectionClaimed;
        private Start(NativeAppGoal goal,PublicPermissionControllerUi.Locator locator){
            this(goal,locator,null,null);
        }
        private Start(NativeAppGoal goal,PublicPermissionControllerUi.Locator locator,
                MainActivity controller,GeneralAppStartAttempt attempt){
            requireGoal(goal,goal==null?null:goal.immutableOwner);
            need(locator!=null&&goal.ownerSha256.equals(locator.ownerSha256),"GENERAL_PERMISSION_START_OWNER");
            need((controller==null)==(attempt==null),"GENERAL_PERMISSION_START_CAPABILITY");
            this.goal=goal;this.locator=locator;this.controller=controller;originalAttempt=attempt;
            runtimeHandoff=controller!=null;
        }
        static Start fromOwnerButton(NativeAppGoal goal,PublicPermissionControllerUi.Locator locator){return new Start(goal,locator);}
        /** Captured on the original real owner button; not reconstructible from
         * the Start evidence file, locator wire or a model response. */
        static Start fromOwnerButtonWithRuntimeHandoff(MainActivity activity,NativeAppGoal goal,
                PublicPermissionControllerUi.Locator locator,GeneralAppStartAttempt attempt){
            need(Looper.myLooper()==Looper.getMainLooper()&&activity!=null&&attempt!=null&&locator!=null
                    &&(activity.getClass()==MainActivity.class||activity.getClass()==BackgroundControlActivity.class)
                    &&!activity.isFinishing()&&!activity.isDestroyed()&&activity.hasWindowFocus()
                    &&activity.getWindow()!=null&&activity.getWindow().getDecorView().isShown()
                    &&activity.getDisplay()!=null&&activity.getDisplay().isValid()
                    &&activity.getTaskId()==locator.task&&activity.getDisplay().getDisplayId()==locator.display
                    &&locator.uid==android.os.Process.myUid()&&locator.pid==android.os.Process.myPid()
                    &&activity.getApplicationInfo().uid==locator.uid
                    &&(locator.background==(activity.getClass()==BackgroundControlActivity.class)),
                    "GENERAL_PERMISSION_START_VISIBLE_OWNER");
            attempt.requireOwner(goal==null?null:goal.immutableOwner);
            return new Start(goal,locator,activity,attempt);
        }
        synchronized void bindRun(GeneralAppSession.Run run,GeneralAppStartAttempt attempt,LocalProbeApplication application){
            if(!runtimeHandoff)return;
            need(!consumed&&!retired&&run!=null&&attempt==originalAttempt
                    &&attempt.phase()==GeneralAppStartAttempt.Phase.HANDOFF_STARTED
                    &&application!=null&&application==controller.getApplication()&&run.runtime!=null&&run.service!=null
                    &&attempt.current(controller,run.runtime,run.intent.owner,run.automatic,
                            GeneralAppStartAttempt.selectionKey(run.selected),run.intent.budget.id)
                    &&goal.ownerSha256.equals(run.intent.ownerSha256)
                    &&SystemClock.elapsedRealtime()>=locator.captured,
                    "GENERAL_PERMISSION_START_RUN_CHANGED");
            consumed=true;boundRun=run;boundRuntime=run.runtime;boundService=run.service;
        }
        synchronized void requireBound(GeneralAppSession.Run run){
            if(!runtimeHandoff)return;
            need(consumed&&!retired&&boundRun==run&&run.permissionStart==this
                    &&run.runtime==boundRuntime&&run.service==boundService
                    &&goal.ownerSha256.equals(run.intent.ownerSha256)
                    &&SystemClock.elapsedRealtime()>=locator.captured,
                    "GENERAL_PERMISSION_START_RUN_RETIRED");
        }
        /** Actual captured Start/Run only; serialized receipts cannot enter this method. */
        synchronized org.trillionnium.hepta.background.GeneralAppOwnerPreselectionProtocol.Start claimBeforeTarget(
                GeneralAppSession.Run run,String generation,int boot){
            requireBound(run);
            need(runtimeHandoff&&!preselectionClaimed&&originalAttempt!=null
                    &&originalAttempt.phase()==GeneralAppStartAttempt.Phase.ADMITTED
                    &&run.automatic&&run.selected==null&&run.resource==null&&run.permissionPreparation==null
                    &&run.modelRounds==0&&run.actions==0&&run.round==null&&!run.inModelCall&&!run.cancelled()
                    &&run.gate.taskId.equals(run.task)
                    &&SystemClock.elapsedRealtime()<run.preparationDeadline,
                    "GENERAL_PERMISSION_PRESELECTION_ORIGINAL_RUN");
            preselectionClaimed=true;
            return new org.trillionnium.hepta.background.GeneralAppOwnerPreselectionProtocol.Start(
                    new PublicPermissionControllerUi.PreselectionContext(run.task,generation,run.intent.ownerSha256,
                            run.authorization.sha256,goal.contractSha256,originalAttempt.id,originalAttempt.requestSha256,
                            android.os.Process.myUid(),android.os.Process.myPid(),boot,
                            run.preparationCreated,run.preparationDeadline,run.intent.budget),locator);
        }
        synchronized void retire(GeneralAppSession.Run run){
            if(runtimeHandoff&&boundRun==run)retired=true;
        }
        String attemptId(){return originalAttempt==null?null:originalAttempt.id;}
        String attemptSha256(){return originalAttempt==null?null:originalAttempt.requestSha256;}
    }
    static NativeAppGoal recognizedOwner(String owner){
        NativeAppGoal goal=NativeAppGoal.parse(owner,ProfileTarget.CTRIP,NativeOwnerDateClock.forOwner(owner));
        return supportedGoal(goal,owner)?goal:null;
    }
    private static boolean supportedGoal(NativeAppGoal goal,String owner){
        return goal!=null&&owner!=null&&owner.equals(goal.immutableOwner)&&NativeAppGoal.FLIGHT_RESULTS.equals(goal.kind)
                &&ProfileTarget.CTRIP.equals(goal.packageName)&&goal.fromCity!=null&&goal.toCity!=null
                &&!goal.fromCity.equals(goal.toCity)&&goal.toolCeiling.contains("click")
                &&goal.ownerSha256.equals(GeneralAppContract.sha(owner.getBytes(StandardCharsets.UTF_8)));
    }
    static void requireGoal(NativeAppGoal goal,String owner){need(supportedGoal(goal,owner),"GENERAL_PERMISSION_ORIGINAL_GOAL");}
    static boolean eligible(Start start,String owner,org.trillionnium.hepta.background.ProfileInstallation target){
        if(start==null||!(target instanceof ProfileTarget)||!ProfileTarget.CTRIP.equals(target.packageName))return false;
        requireGoal(start.goal,owner);
        need(start.goal.ownerSha256.equals(start.locator.ownerSha256),"GENERAL_PERMISSION_START_OWNER");return true;
    }
    static long preparationDeadline(long now,long workDeadline){
        need(now>=0&&now<=Long.MAX_VALUE-GeneralAppPermissionRequest.MAX_PREPARATION_MS&&workDeadline>now,
                "GENERAL_PERMISSION_PREPARATION_CLOCK");
        return Math.min(workDeadline,now+GeneralAppPermissionRequest.MAX_PREPARATION_MS);
    }
    static long workerDeadline(long now,long originalDeadline){
        need(now>=0&&now<=Long.MAX_VALUE-ProfilePermissionInitialization.MAX_SESSION_MS&&originalDeadline>now,
                "GENERAL_PERMISSION_WORKER_CLOCK");
        return Math.min(originalDeadline,now+ProfilePermissionInitialization.MAX_SESSION_MS);
    }
    final GeneralAppSession.Run run;
    final GeneralAppResource resource;
    final NativeAppGoal goal;
    final TaskAuthorization.Gate authorization;
    final HeptaAccessibilityService service;
    final PublicPermissionControllerUi.Locator locator;
    private final Start start;
    private JSONObject runtimeHandoffInitial,runtimeHandoffLatest;
    final String id=UUID.randomUUID().toString();
    final long started,deadline;
    private volatile boolean retired,workerAdmitted,workerDrained,preparationComplete;
    private Object worker;
    private boolean beginWritten,resultWritten;

    GeneralAppPermissionPreparation(GeneralAppSession.Run run,Start start){
        need(run!=null&&run.resource!=null&&eligible(start,run.intent.owner,run.resource.target()),"GENERAL_PERMISSION_RUN_REQUIRED");
        this.run=run;this.start=start;start.requireBound(run);resource=run.resource;goal=start.goal;locator=start.locator;authorization=run.gate;service=run.service;
        started=SystemClock.elapsedRealtime();deadline=preparationDeadline(started,run.workDeadline());
        run.requireCurrent();authorization.ready();
        need(!service.actionWorkPending(),"GENERAL_PERMISSION_PRIOR_ACTION_PENDING");
    }
    /** Short identity/currentness only; every actual read also performs the
     * resource's authenticated policy and current permission-window checks. */
    boolean current(HeptaAccessibilityService expected){
        try{requireCurrent();return expected==service;}catch(RuntimeException refused){return false;}
    }
    void requireCurrent(){
        run.requireCurrent();start.requireBound(run);long now=SystemClock.elapsedRealtime();
        need(!retired&&now>=started&&now<deadline&&run.permissionPreparation==this
                &&run.resource==resource&&resource.owner==run&&resource.selected==run.selected
                &&run.gate==authorization&&run.service==service&&service==HeptaAccessibilityService.connected()
                &&run.modelRounds==0&&run.actions==0&&run.round==null&&!run.inModelCall
                &&run.intent.ownerSha256.equals(resource.intent.ownerSha256)
                &&run.authorization.sha256.equals(resource.authorizationSha256)
                &&goal.ownerSha256.equals(run.intent.ownerSha256)&&run.task.equals(authorization.taskId),
                "GENERAL_PERMISSION_OWNER_RETIRED");
        authorization.ready();
        need(authorization.frame().allows("click")&&!service.observationReadWorkPending()&&!service.nativeCancellationWorkPending(),
                "GENERAL_PERMISSION_OWNER_OR_PEER_NOT_READY");
        NativeOwnerDateClock.requireCurrent(goal);
    }
    void requireWorker(){
        need(Looper.myLooper()!=Looper.getMainLooper(),"GENERAL_PERMISSION_WORKER_REQUIRED");requireCurrent();
    }
    void requirePreparationActive(){requireWorker();resource.requirePermissionPreparationActive(this);}
    void begin()throws Exception{
        requireWorker();need(!beginWritten,"GENERAL_PERMISSION_BEGIN_ALREADY_WRITTEN");beginWritten=true;
        JSONObject value=binding(start.runtimeHandoff?"hepta.general-app-permission-start.runtime-handoff.v1":"hepta.general-app-permission-start.v1").put("owner_goal",new JSONObject(goal.evidence()))
                .put("controller_ui_locator",locator.wire()).put("controller_locator_is_authority",false)
                .put("business_model_used",false).put("permission_grant_supported",false).put("automatic_retry",false);
        if(start.runtimeHandoff)value.put("controller_runtime_handoff",GeneralAppPermissionRequest.RUNTIME_HANDOFF)
                .put("start_attempt_id",start.attemptId()).put("start_attempt_request_sha256",start.attemptSha256())
                .put("runtime_handoff_observed",false).put("root_handoff_is_pending",true)
                .put("serialized_evidence_is_authority",false);
        MobiMindPrivateFiles.writeNew(new File(resource.directory,"GENERAL-PERMISSION-START.json"),value.toString().getBytes(StandardCharsets.UTF_8));
        requireCurrent();
    }
    void prepare()throws Exception{
        requirePreparationActive();service.permissionUi().prepareGeneral(this);requireCurrent();
        need(!resource.permissionPreparing(this)&&drained(),"GENERAL_PERMISSION_NOT_CONFIRMED_OR_DRAINED");preparationComplete=true;
    }
    synchronized void admitted(Object actualWorker){
        need(actualWorker!=null&&!workerAdmitted&&!retired,"GENERAL_PERMISSION_WORKER_ADMISSION_CHANGED");
        worker=actualWorker;workerAdmitted=true;workerDrained=false;
    }
    synchronized void drained(Object actualWorker){
        need(workerAdmitted&&worker==actualWorker&&!workerDrained,"GENERAL_PERMISSION_WORKER_DRAIN_CHANGED");workerDrained=true;
    }
    boolean drained(){return !workerAdmitted||workerDrained;}
    void retire(){retired=true;start.retire(run);service.permissionUi().retire(run.task,"general_task_retired");}
    boolean runtimeHandoffRequested(){return start.runtimeHandoff;}
    synchronized boolean runtimeHandoffObserved(){return runtimeHandoffInitial!=null;}
    /** Called only after the exact authenticated RootRpcReply and strict runtime
     * observation reader succeeded. The copied JSON remains diagnostic only. */
    synchronized void observeRuntimeHandoff(JSONObject proof,boolean initial)throws Exception{
        requireCurrent();need(start.runtimeHandoff&&proof!=null,"GENERAL_PERMISSION_RUNTIME_HANDOFF_UNEXPECTED");
        if(initial){
            need(runtimeHandoffInitial==null,"GENERAL_PERMISSION_RUNTIME_HANDOFF_REPLAY");
            runtimeHandoffInitial=new JSONObject(proof.toString());
        }else{
            need(runtimeHandoffInitial!=null&&runtimeHandoffLatest!=null,"GENERAL_PERMISSION_RUNTIME_HANDOFF_MISSING");
            for(String key:new String[]{"generation","scope_sha256","locator_sha256","owner_uid","owner_pid","task_id","display_id",
                    "owned_display_id","component","start_visible_observed_elapsed_ms","handoff_elapsed_ms","preparation_id",
                    "preparation_deadline_elapsed_ms","controller_runtime_handoff"})
                need(runtimeHandoffInitial.get(key).equals(proof.get(key)),"GENERAL_PERMISSION_RUNTIME_HANDOFF_CHANGED");
            need(proof.getLong("observed_elapsed_ms")>=runtimeHandoffLatest.getLong("observed_elapsed_ms"),
                    "GENERAL_PERMISSION_RUNTIME_HANDOFF_CLOCK");
        }
        runtimeHandoffLatest=new JSONObject(proof.toString());
    }
    boolean shown(ProfilePermissionUiSession.Presentation presentation){
        return current(service)&&service.permissionUi().belongsToGeneral(presentation,this);
    }
    int displayId(){return resource.display;}
    org.trillionnium.hepta.background.ProfileInstallation profileTarget(){return resource.target();}
    String ownerSha256(){return run.intent.ownerSha256;}
    String readPreparation(HeptaAccessibilityService.Cancellation cancellation,long originalDeadline)throws Exception{
        requirePreparationActive();return resource.readPermissionPreparation(this,cancellation,originalDeadline);
    }
    String confirmPreparation(HeptaAccessibilityService.Cancellation cancellation,long originalDeadline)throws Exception{
        requirePreparationActive();return resource.confirmPermissionPreparation(this,cancellation,originalDeadline);
    }
    PermissionWindowObservation verifyPermissionWindow(int window,int task,HeptaAccessibilityService.Cancellation cancellation,long originalDeadline)throws Exception{
        requirePreparationActive();return resource.verifyPermissionWindow(this,window,task,cancellation,originalDeadline);
    }
    void requirePermissionWindow(PermissionWindowObservation observation,long now){
        requirePreparationActive();resource.requirePermissionWindow(this,observation,now);
    }
    void requirePolicyBeforeEffect(HeptaAccessibilityService.Cancellation cancellation,long originalDeadline)throws Exception{
        requirePreparationActive();resource.requirePermissionPolicyBeforeEffect(this,cancellation,originalDeadline);requireCurrent();
    }
    /** Written once by the original controller after its existing drain wait.
     * Unknown is retained. This record is not a business-action/model receipt. */
    void writeResult(String failure)throws Exception{
        need(!resultWritten,"GENERAL_PERMISSION_RESULT_ALREADY_WRITTEN");resultWritten=true;
        JSONObject workerEvidence=service.permissionUi().evidence(run.task);
        JSONObject result=binding(start.runtimeHandoff?"hepta.general-app-permission-terminal.runtime-handoff.v1":"hepta.general-app-permission-terminal.v1")
                .put("preparation_completed",preparationComplete).put("worker_admitted",workerAdmitted)
                .put("worker_drained",drained()).put("retired",retired)
                .put("worker",workerEvidence==null?JSONObject.NULL:workerEvidence)
                .put("permission_grant_supported",false).put("business_model_used",false)
                .put("business_success_claimed",false).put("grants_action_authority",false)
                .put("error",failure==null?JSONObject.NULL:failure).put("finished_elapsed_ms",SystemClock.elapsedRealtime());
        if(start.runtimeHandoff)result.put("controller_runtime_handoff",GeneralAppPermissionRequest.RUNTIME_HANDOFF)
                .put("start_attempt_id",start.attemptId()).put("start_attempt_request_sha256",start.attemptSha256())
                .put("runtime_handoff_observed",runtimeHandoffInitial!=null)
                .put("runtime_handoff_initial",runtimeHandoffInitial==null?JSONObject.NULL:new JSONObject(runtimeHandoffInitial.toString()))
                .put("runtime_handoff_latest",runtimeHandoffLatest==null?JSONObject.NULL:new JSONObject(runtimeHandoffLatest.toString()))
                .put("serialized_evidence_is_authority",false);
        MobiMindPrivateFiles.writeNew(new File(resource.directory,"GENERAL-PERMISSION-RESULT.json"),result.toString().getBytes(StandardCharsets.UTF_8));
    }
    private JSONObject binding(String schema)throws Exception{
        return new JSONObject().put("schema",schema).put("task_id",run.task).put("generation",resource.generation)
                .put("owner_sha256",run.intent.ownerSha256).put("authorization_sha256",run.authorization.sha256)
                .put("owner_goal_sha256",goal.contractSha256).put("target_sha256",resource.target().sha256)
                .put("scope_sha256",resource.scope.sha256).put("preparation_id",id)
                .put("started_elapsed_ms",started).put("deadline_elapsed_ms",deadline);
    }
    private static void need(boolean value,String code){if(!value)throw new IllegalStateException(code);}
}
