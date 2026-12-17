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
        private Start(NativeAppGoal goal,PublicPermissionControllerUi.Locator locator){
            requireGoal(goal,goal==null?null:goal.immutableOwner);
            need(locator!=null&&goal.ownerSha256.equals(locator.ownerSha256),"GENERAL_PERMISSION_START_OWNER");
            this.goal=goal;this.locator=locator;
        }
        static Start fromOwnerButton(NativeAppGoal goal,PublicPermissionControllerUi.Locator locator){return new Start(goal,locator);}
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
    final String id=UUID.randomUUID().toString();
    final long started,deadline;
    private volatile boolean retired,workerAdmitted,workerDrained,preparationComplete;
    private Object worker;
    private boolean beginWritten,resultWritten;

    GeneralAppPermissionPreparation(GeneralAppSession.Run run,Start start){
        need(run!=null&&run.resource!=null&&eligible(start,run.intent.owner,run.resource.target()),"GENERAL_PERMISSION_RUN_REQUIRED");
        this.run=run;resource=run.resource;goal=start.goal;locator=start.locator;authorization=run.gate;service=run.service;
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
        run.requireCurrent();long now=SystemClock.elapsedRealtime();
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
        JSONObject value=binding("hepta.general-app-permission-start.v1").put("owner_goal",new JSONObject(goal.evidence()))
                .put("controller_ui_locator",locator.wire()).put("controller_locator_is_authority",false)
                .put("business_model_used",false).put("permission_grant_supported",false).put("automatic_retry",false);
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
    void retire(){retired=true;service.permissionUi().retire(run.task,"general_task_retired");}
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
        JSONObject result=binding("hepta.general-app-permission-terminal.v1")
                .put("preparation_completed",preparationComplete).put("worker_admitted",workerAdmitted)
                .put("worker_drained",drained()).put("retired",retired)
                .put("worker",workerEvidence==null?JSONObject.NULL:workerEvidence)
                .put("permission_grant_supported",false).put("business_model_used",false)
                .put("business_success_claimed",false).put("grants_action_authority",false)
                .put("error",failure==null?JSONObject.NULL:failure).put("finished_elapsed_ms",SystemClock.elapsedRealtime());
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
