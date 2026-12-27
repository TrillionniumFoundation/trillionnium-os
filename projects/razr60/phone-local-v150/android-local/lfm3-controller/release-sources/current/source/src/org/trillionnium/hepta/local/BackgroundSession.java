package org.trillionnium.hepta.local;

import android.app.KeyguardManager;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.net.Credentials;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.SystemClock;
import android.provider.Settings;
import android.system.Os;
import android.view.Display;
import org.trillionnium.hepta.background.BrokerProtocol;
import org.trillionnium.hepta.background.PublicOwnGroupPolicy;
import org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ProfilePrelaunchRecovery;
import org.trillionnium.hepta.background.ProfilePostlaunchRecovery;
import org.trillionnium.hepta.background.WindowOwnership;
import org.trillionnium.hepta.background.PermissionWindowObservation;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** One explicit owner-selected display lease. Never selects or falls back to display zero. */
final class BackgroundSession {
    static final String JOURNAL="background-session.active.json";
    static final String SCHEMA="hepta.background-session.v1";
    private static final String BROKER="org.trillionnium.hepta.background.BackgroundDisplayBroker";
    private static final int REQUEST_LIMIT=16384, RESPONSE_LIMIT=65536;
    private static final long TTL_MS=540000;
    private volatile org.trillionnium.hepta.background.WebHelperWindowProof webHelperWindow;
    private volatile PhoneObservation webHelperWindowObservation;
    private volatile JSONObject webHelperCleanupEvidence;

    boolean requiresWebHelperOwnership(){
        return selection.allowedPackages.contains(org.trillionnium.hepta.background.WebHelperOwnedTask.PACKAGE);
    }
    private int webHelperUid()throws Exception{
        if(!requiresWebHelperOwnership()||profileTarget()!=null||publicOwnGroupScope!=null
                ||selection.allowedPackages.size()!=1||!selection.initialPackage.equals(org.trillionnium.hepta.background.WebHelperOwnedTask.PACKAGE))
            throw new IOException("WEB_FIXED_USER0_SINGLE_HELPER_REQUIRED");
        int uid=context.getPackageManager().getApplicationInfo(org.trillionnium.hepta.background.WebHelperOwnedTask.PACKAGE,0).uid;
        if(uid<10000||uid>=100000||uid==android.os.Process.myUid())throw new IOException("WEB_HELPER_UID_UNAVAILABLE");
        return uid;
    }
    /** Worker-only, one send, within the original 1500-ms action freshness.
     * Only this original BackgroundSession retains the decoded current AX pair. */
    JSONObject readWebHelperWindow(PhoneObservation observation,int windowId,int actualTaskId,int expectedUid,
            long originalDeadline,HeptaAccessibilityService.Cancellation cancellation)throws Exception{
        if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())throw new IOException("WEB_WINDOW_WORKER_REQUIRED");
        webHelperWindow=null;webHelperWindowObservation=null;requireActive();
        if(displayId<=1||expectedUid!=webHelperUid())throw new IOException("WEB_WINDOW_HELPER_IDENTITY_CHANGED");
        long began=SystemClock.elapsedRealtime(),end=Math.min(Math.min(originalDeadline,expiresElapsed),began+1500);
        if(end<=began)throw new IOException("WEB_WINDOW_ORIGINAL_DEADLINE");
        JSONObject request=request("web_window",org.trillionnium.hepta.background.WebHelperOwnedTask.PACKAGE,end)
                .put("window_id",windowId).put("task_id",actualTaskId);
        BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        RootRpcReply reply=exchangeTypedWithPeer(socketName,generation,request,(int)(end-began),
                ()->retired||(cancellation!=null&&cancellation.isCancelled()),null);
        long now=SystemClock.elapsedRealtime();
        if(reply.peerUid!=0||now>=end)throw new IOException("WEB_WINDOW_ROOT_PEER_OR_DEADLINE");
        org.trillionnium.hepta.background.WebHelperWindowProof proof=org.trillionnium.hepta.background.WebHelperWindowProof.read(
                reply.response,generation,request.getString("request_id"),displayId,displayName,expiresElapsed,
                windowId,actualTaskId,expectedUid,began,now);
        accept(reply.response,true);requireActive();
        synchronized(this){
            if(retired||(cancellation!=null&&cancellation.isCancelled()))throw new IOException("WEB_WINDOW_RETIRED");
            webHelperWindowObservation=observation;webHelperWindow=proof;
        }
        return proof.evidence();
    }
    synchronized void requireWebHelperWindow(PhoneObservation observation,int windowId,int actualTaskId){
        if(!requiresWebHelperOwnership())return;
        try{
            requireActive();
            org.trillionnium.hepta.background.WebHelperWindowProof proof=webHelperWindow;
            if(proof==null||webHelperWindowObservation!=observation)throw new IOException("WEB_WINDOW_OBSERVATION_CHANGED");
            proof.requireCurrent(generation,displayId,windowId,actualTaskId,SystemClock.elapsedRealtime());
        }catch(Exception unavailable){throw new IllegalStateException("WEB_HELPER_OWNED_WINDOW_REQUIRED",unavailable);}
    }
    private void ensureWebHelperCleanup(JSONObject response)throws Exception{
        if(!requiresWebHelperOwnership())return;
        JSONObject proof=org.trillionnium.hepta.background.WebHelperWindowProof.cleanup(response,generation,displayId,webHelperUid());
        if(!displayAbsent(context,displayId,displayName))throw new IOException("WEB_HELPER_DISPLAY_ABSENCE_REQUIRED");
        webHelperCleanupEvidence=proof.put("display_absence_observed",true);
    }

    /** No package is inferred from the model or from untrusted screen text. */
    static final class Selection implements BackgroundTaskTarget.SelectionBinding {
        final String initialPackage;
        final List<String> allowedPackages;
        private final Map<String,Object> ownerSelection;
        final BackgroundTaskTarget taskTarget;
        final ProfileTarget profileTarget;
        final boolean independentProfileDisplay;
        final boolean independentPersonalDisplay;
        final org.trillionnium.hepta.background.PublicPermissionControllerUi.Locator controllerUi;
        Selection(String initial,Set<String> allowed){this(initial,allowed,null,null,null,null);}
        Selection(BackgroundTaskTarget target){this(target,false);}
        Selection(BackgroundTaskTarget target,boolean independentProfileDisplay){
            this(target,independentProfileDisplay,false);
        }
        Selection(BackgroundTaskTarget target,boolean independentProfileDisplay,boolean independentPersonalDisplay){
            this(requireExplicit(target).packageName,target.effectivePackages,target.originalInitialPackage,
                    new TreeSet<String>(target.originalPackages),target.ownerSha256,target.recognition,target,independentProfileDisplay,independentPersonalDisplay);
        }
        Selection(BackgroundTaskTarget target,boolean independentProfileDisplay,boolean independentPersonalDisplay,
                org.trillionnium.hepta.background.PublicPermissionControllerUi.Locator controllerUi){
            this(requireExplicit(target).packageName,target.effectivePackages,target.originalInitialPackage,
                    new TreeSet<String>(target.originalPackages),target.ownerSha256,target.recognition,target,
                    independentProfileDisplay,independentPersonalDisplay,controllerUi);
        }
        Selection(String initial,Set<String> allowed,String uiInitial,Set<String> uiAllowed,
                  String ownerSha,String recognition){this(initial,allowed,uiInitial,uiAllowed,ownerSha,recognition,null);}
        private Selection(String initial,Set<String> allowed,String uiInitial,Set<String> uiAllowed,
                  String ownerSha,String recognition,BackgroundTaskTarget target){
            this(initial,allowed,uiInitial,uiAllowed,ownerSha,recognition,target,false,false);
        }
        private Selection(String initial,Set<String> allowed,String uiInitial,Set<String> uiAllowed,
                  String ownerSha,String recognition,BackgroundTaskTarget target,boolean independentProfileDisplay,boolean independentPersonalDisplay){
            this(initial,allowed,uiInitial,uiAllowed,ownerSha,recognition,target,independentProfileDisplay,independentPersonalDisplay,null);
        }
        private Selection(String initial,Set<String> allowed,String uiInitial,Set<String> uiAllowed,
                  String ownerSha,String recognition,BackgroundTaskTarget target,boolean independentProfileDisplay,boolean independentPersonalDisplay,
                  org.trillionnium.hepta.background.PublicPermissionControllerUi.Locator controllerUi){
            if(allowed==null||allowed.isEmpty()||allowed.size()>6)throw new IllegalArgumentException("请选择 1 至 6 个后台任务应用");
            TreeSet<String> copy=new TreeSet<String>();
            for(String value:allowed){checkPackage(value);copy.add(value);}
            checkPackage(initial);
            if(!copy.contains(initial))throw new IllegalArgumentException("起始应用必须属于本次后台范围");
            initialPackage=initial;allowedPackages=Collections.unmodifiableList(new ArrayList<String>(copy));
            taskTarget=target;profileTarget=target==null?null:target.profileTarget;
            if(independentProfileDisplay&&(target==null||!target.explicitSelection||profileTarget==null))
                throw new IllegalArgumentException("独立后台显示需要明确选择并核验隔离资料中的应用；不会迁移个人空间应用");
            this.independentProfileDisplay=independentProfileDisplay;
            if(independentPersonalDisplay&&(independentProfileDisplay||target==null||!target.explicitSelection||profileTarget!=null
                    ||copy.size()!=1||!("com.motorola.stylus".equals(initial)||"com.xiaomi.shop".equals(initial))))
                throw new IllegalArgumentException("个人空间独立显示仅支持明确选择的备忘录或小米商城；不会迁移既有任务");
            this.independentPersonalDisplay=independentPersonalDisplay;
            if(controllerUi!=null&&(!independentProfileDisplay||target==null||profileTarget==null
                    ||profileTarget.profile.userId!=10||!ProfileTarget.CTRIP.equals(profileTarget.packageName)
                    ||ownerSha==null||!ownerSha.equals(controllerUi.ownerSha256)))
                throw new IllegalArgumentException("CONTROLLER_UI_SELECTION_UNBOUND");
            this.controllerUi=controllerUi;
            if(ownerSha==null){
                if(uiInitial!=null||uiAllowed!=null||recognition!=null)throw new IllegalArgumentException("任务范围来源不完整");
                ownerSelection=null;
            }else{
                // Preserve the legacy recognition alphabet. This one already
                // parsed capture-only owner keeps its purpose in a separate,
                // exact target-bound recognition; it grants no action.
                boolean manualCaptureRecognition=target!=null&&target.explicitSelection&&target.nativeGoal!=null
                        &&profileTarget!=null&&profileTarget.profile.userId==10&&profileTarget.profile.serial==10L
                        &&"com.xiaomi.shop".equals(target.packageName)
                        &&"complete_literal_manual_order_preview_fixture.v1/preview_open_sku".equals(recognition)
                        &&recognition.equals(target.recognition)&&recognition.equals(target.nativeGoal.recognition)
                        &&ownerSha.equals(target.ownerSha256)&&ownerSha.equals(target.nativeGoal.ownerSha256);
                if(!ownerSha.matches("[0-9a-f]{64}")||recognition==null||(!recognition.matches("[A-Za-z0-9_.]{1,96}")&&!manualCaptureRecognition)
                        ||uiAllowed==null||uiAllowed.isEmpty()||uiAllowed.size()>6||copy.size()!=1)
                    throw new IllegalArgumentException("原始指令与应用范围来源不完整");
                TreeSet<String> original=new TreeSet<String>();
                for(String value:uiAllowed){checkPackage(value);original.add(value);}
                checkPackage(uiInitial);
                if(!original.contains(uiInitial)||!original.containsAll(copy))throw new IllegalArgumentException("任务应用超出已选范围");
                Map<String,Object> proof=new LinkedHashMap<String,Object>();
                proof.put("schema","hepta.owner-task-app-selection.v1");proof.put("owner_sha256",ownerSha);
                proof.put("recognition",recognition);proof.put("original_ui_initial_package",uiInitial);
                proof.put("original_ui_allowed_packages",Collections.unmodifiableList(new ArrayList<String>(original)));
                proof.put("effective_initial_package",initialPackage);proof.put("effective_allowed_packages",allowedPackages);
                proof.put("effective_scope_within_selected_apps",true);
                proof.put("effective_scope_strictly_smaller",copy.size()<original.size());
                proof.put("initial_app_changed",!initialPackage.equals(uiInitial));proof.put("package_from_model_or_screen",false);
                proof.put("grants_tool_authority",false);proof.put("changes_saved_preferences",false);
                ownerSelection=Collections.unmodifiableMap(proof);
            }
        }
        private static BackgroundTaskTarget requireExplicit(BackgroundTaskTarget target){
            if(target==null||!target.explicitSelection||!target.packageName.equals(target.originalInitialPackage))
                throw new IllegalArgumentException("本次任务缺少显式起始应用目标");
            return target;
        }
        @Override public BackgroundTaskTarget executionTarget(){return taskTarget;}
        void requireImmutableTarget(String owner){
            BackgroundTaskTarget target=requireExplicit(taskTarget);target.requireOwner(owner);
            if(!initialPackage.equals(target.packageName)
                    ||!allowedPackages.equals(new ArrayList<String>(target.effectivePackages)))
                throw new IllegalArgumentException("后台范围与不可变执行目标不一致");
        }
        void requireTaskTarget(String owner,TaskAuthorization authorization){
            requireImmutableTarget(owner);
            if(authorization==null)throw new IllegalArgumentException("执行目标缺少原始任务授权");
            authorization.requireOwner(owner);authorization.requireExecutionSelection(this);
        }
        JSONObject json()throws Exception{
            JSONObject value=new JSONObject().put("mode","background")
                .put("allowed_packages",new JSONArray(allowedPackages)).put("bootstrap_package",initialPackage)
                .put("bootstrap_source",ownerSelection==null?"owner_selected_initial_app":"owner_intent_within_explicit_ui_selection").put("bootstrap_model_issued",false)
                .put("main_display_fallback",false).put("home_allowed",false);
            if(ownerSelection!=null)value.put("owner_task_selection",new JSONObject(ownerSelection));
            if(profileTarget!=null)value.put("profile_target_wire",profileTarget.wire()).put("profile_target_sha256",profileTarget.sha256);
            if(independentProfileDisplay)value.put("display_scope_mode","public_own_group_no_credentials_v1")
                    .put("display_scope_mode_source","immutable_start_selection").put("display_scope_mode_grants_authority",false);
            if(independentPersonalDisplay)value.put("display_scope_mode","public_own_group_personal_no_credentials_v1")
                    .put("display_scope_mode_source","immutable_start_selection").put("display_scope_mode_grants_authority",false);
            return value;
        }
    }
    interface ReconciliationCheck {void check()throws Exception;}
    interface BusinessReconciliationCheck extends ReconciliationCheck {void checkBusiness(String task,String owner)throws Exception;}
    static final class Cleanup {
        final boolean known;final JSONObject evidence;
        final ProfileRecoveryClient.Receipt prelaunchRecovery;
        final ProfilePostlaunchRecoveryClient.Receipt postlaunchRecovery;
        final PublicProfileRecoveryClient.Receipt publicProfileRecovery;
        final PublicPersonalNotesRecoveryClient.Receipt personalNotesRecovery;
        final PublicProfileBusinessRecoveryClient.Receipt businessRecovery;
        final PublicProfileBusinessRecoveryClient.LiveReceipt businessLiveRecovery;
        private Cleanup(JSONObject evidence,PublicProfileBusinessRecoveryClient.LiveReceipt live){
            if(live==null)throw new IllegalArgumentException("typed live-retirement receipt required");
            known=false;this.evidence=evidence;businessLiveRecovery=live;businessRecovery=null;
            prelaunchRecovery=null;postlaunchRecovery=null;publicProfileRecovery=null;personalNotesRecovery=null;
        }
        boolean businessRetiredForRecovery(){return businessRecovery!=null&&known||businessLiveRecovery!=null&&!known;}
        private Cleanup(boolean known,JSONObject evidence,PublicProfileBusinessRecoveryClient.Receipt business,boolean typed){
            if(!typed||business==null||business.request.manifest.liveOnly)throw new IllegalArgumentException("typed full business receipt required");
            this.known=known;this.evidence=evidence;prelaunchRecovery=null;postlaunchRecovery=null;publicProfileRecovery=null;personalNotesRecovery=null;businessRecovery=business;businessLiveRecovery=null;
        }
        Cleanup(boolean known,JSONObject evidence){this(known,evidence,null,null);}
        private Cleanup(boolean known,JSONObject evidence,ProfileRecoveryClient.Receipt receipt){
            this(known,evidence,receipt,null);
        }
        private Cleanup(boolean known,JSONObject evidence,ProfileRecoveryClient.Receipt prelaunch,
                ProfilePostlaunchRecoveryClient.Receipt postlaunch){
            this(known,evidence,prelaunch,postlaunch,null);
        }
        private Cleanup(boolean known,JSONObject evidence,ProfileRecoveryClient.Receipt prelaunch,
                ProfilePostlaunchRecoveryClient.Receipt postlaunch,PublicProfileRecoveryClient.Receipt publicProfile){
            this(known,evidence,prelaunch,postlaunch,publicProfile,null);
        }
        private Cleanup(boolean known,JSONObject evidence,ProfileRecoveryClient.Receipt prelaunch,
                ProfilePostlaunchRecoveryClient.Receipt postlaunch,PublicProfileRecoveryClient.Receipt publicProfile,
                PublicPersonalNotesRecoveryClient.Receipt personalNotes){
            this.known=known;this.evidence=evidence;prelaunchRecovery=prelaunch;postlaunchRecovery=postlaunch;
            publicProfileRecovery=publicProfile;personalNotesRecovery=personalNotes;businessRecovery=null;businessLiveRecovery=null;
        }
    }
    final String taskId,generation,socketName,displayName,ownerSha256;
    final Selection selection;
    final long createdElapsed,expiresElapsed;
    private final Context context;
    private final QualificationScopeConfig.FilesRoot filesRoot;
    private final File journal;
    private final int bootCount;
    private final PublicOwnGroupPolicy.Scope publicOwnGroupScope;
    private final Object publicScopeOwner=new Object(),publicScopeIo=new Object();
    private final PublicOwnGroupPolicy.LiveLease publicScopeLease;
    private final RetainedProfileCleanupClient.Bootstrap retainedCleanup;
    private volatile PublicOwnGroupPolicy.Readback publicScopeReadback;
    // BEGIN 195 PUBLICATION POLICY REFRESH
    private volatile String observationPublicationPolicyTrace;
    // END 195 PUBLICATION POLICY REFRESH
    private volatile String state="INITIAL";
    private volatile int displayId=-1;
    private volatile boolean retired,spawnAttempted,bootstrapDispatched,cleanupConfirmed;
    private volatile PublicProfileBusinessRecoveryClient.LiveReceipt liveRetirementForRecovery;
    private volatile JSONObject lastResponse;
    private volatile CalendarDateRpcTrace calendarDateRpcTrace;
    private volatile JSONObject appDisplayReadback;
    private volatile JSONObject profileCleanupEvidence;
    private volatile JSONObject personalNotesCleanupEvidence;
    private volatile boolean profileLaunchAttempted;
    private volatile boolean permissionPreparing;
    private final java.util.IdentityHashMap<WindowOwnership,Boolean> profileProofs=new java.util.IdentityHashMap<WindowOwnership,Boolean>();
    private final java.util.IdentityHashMap<PermissionWindowObservation,Boolean> permissionProofs=new java.util.IdentityHashMap<PermissionWindowObservation,Boolean>();
    private Process brokerProcess;
    private volatile boolean brokerExitObserved;
    private volatile Integer brokerExitCode;
    private BrokerOutput brokerOutput;
    private Thread brokerOutputThread;

    BackgroundSession(Context context,String taskId,String owner,Selection selection,
                      QualificationScopeConfig.FilesRoot filesRoot)throws Exception{
        this(context,taskId,owner,selection,filesRoot,false);
    }
    /** Explicit ordinary-Start display mode. The immutable selection captures the
     * visible saved choice; real root and App display proofs grant each live scope. */
    static BackgroundSession experimentalPublicOwnGroup(Context context,String taskId,String owner,Selection selection,
            QualificationScopeConfig.FilesRoot filesRoot)throws Exception{
        if(selection==null)throw new IllegalArgumentException("explicit task selection required");
        selection.requireImmutableTarget(owner);
        return new BackgroundSession(context,taskId,owner,selection,filesRoot,true);
    }
    private BackgroundSession(Context context,String taskId,String owner,Selection selection,
                      QualificationScopeConfig.FilesRoot filesRoot,boolean publicOwnGroup)throws Exception{
        if(taskId==null||!taskId.matches("[0-9a-f]{32}")||selection==null)throw new IllegalArgumentException("后台会话身份缺失");
        this.context=context.getApplicationContext();this.taskId=taskId;this.selection=selection;this.filesRoot=filesRoot;
        filesRoot.unchanged(context);journal=new File(filesRoot.path,JOURNAL);
        if(MobiMindPrivateFiles.exists(journal))throw new IllegalStateException("上一次后台空间尚未确认释放，请先清理后台空间");
        generation=UUID.randomUUID().toString();socketName="hepta-bg-"+generation;displayName=socketName;
        ownerSha256=HeptaAccessibilityService.sha(owner.getBytes(StandardCharsets.UTF_8));
        createdElapsed=SystemClock.elapsedRealtime();expiresElapsed=createdElapsed+TTL_MS;bootCount=readBootCount(context);
        publicOwnGroupScope=publicOwnGroup?new PublicOwnGroupPolicy.Scope(taskId,ownerSha256,generation,android.os.Process.myUid(),
                profileTarget(),createdElapsed,expiresElapsed,bootCount):null;
        publicScopeLease=publicOwnGroupScope==null?null:new PublicOwnGroupPolicy.LiveLease(publicScopeOwner,publicOwnGroupScope);
        retainedCleanup=RetainedProfileCleanupClient.create(publicOwnGroupScope);
    }
    boolean allows(String pkg){return selection.allowedPackages.contains(pkg);}
    ProfileTarget profileTarget(){return selection.profileTarget;}
    private int protocolVersion(){return publicOwnGroupScope==null?(profileTarget()==null?BrokerProtocol.VERSION:BrokerProtocol.PROFILE_VERSION)
            :(profileTarget()==null?BrokerProtocol.PUBLIC_OWN_GROUP_VERSION:BrokerProtocol.PUBLIC_OWN_GROUP_PROFILE_VERSION);}
    boolean usesExperimentalPublicOwnGroup(){return publicOwnGroupScope!=null;}
    private boolean requiresPersonalNotesRetirement(){return publicOwnGroupScope!=null&&profileTarget()==null
            &&selection.allowedPackages.size()==1&&"com.motorola.stylus".equals(selection.initialPackage);}
    private JSONObject request(String operation,String pkg,long deadline)throws Exception{
        JSONObject value=new JSONObject().put("version",protocolVersion()).put("request_id",UUID.randomUUID().toString())
                .put("generation",generation).put("deadline_elapsed_ms",deadline).put("op",operation);
        if(pkg!=null)value.put("package",pkg);
        if(profileTarget()!=null)value.put("target_sha256",profileTarget().sha256);
        if(publicOwnGroupScope!=null)value.put("display_scope_sha256",publicOwnGroupScope.sha256);
        return value;
    }
    void verifyProfileInstallation()throws Exception{
        if(profileTarget()==null)throw new IllegalStateException("profile target required");
        verifyRemote();
    }
    interface InitializationHandler {
        void prepare(BackgroundSession session,long originalDeadline,HeptaAccessibilityService.Cancellation cancel)throws Exception;
    }
    void requirePermissionPreparationActive(){
        requireActive();
        if(!permissionPreparing||profileTarget()==null||!ProfileTarget.CTRIP.equals(profileTarget().packageName)||!profileLaunchAttempted)
            throw new IllegalStateException("同一隔离用户的权限初始化尚未开始或已经结束");
    }
    String readPreparation(HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
        JSONObject response=permissionRpc("prepare_state",null,-1,-1,cancel,originalDeadline);
        String value=response.getString("profile_permission_preparation_state");
        if(!java.util.Arrays.asList("APP_READY","PERMISSION_PENDING","WAITING").contains(value))throw new IOException("权限初始化状态不可验证");
        return value;
    }
    PermissionWindowObservation verifyPermissionWindow(int windowId,int observedTaskId,HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
        requirePermissionPreparationActive();long begun=SystemClock.elapsedRealtime();
        long deadline=Math.min(expiresElapsed,boundedActionDeadline(originalDeadline,7000));
        JSONObject response=permissionRpc("permission_window",profileTarget().packageName,windowId,observedTaskId,cancel,deadline);
        PermissionWindowObservation proof=PermissionWindowObservation.fromWire(response.getString("permission_window_wire"),profileTarget());
        long now=SystemClock.elapsedRealtime();proof.requireMatches(profileTarget(),generation,displayId,windowId,observedTaskId,now);
        proof.requireMode(publicOwnGroupScope,publicScopeReadback,now);
        if(proof.observedElapsedMs<begun||proof.expiresElapsedMs>deadline||cancel.isCancelled())throw new IOException("权限读取超过原始请求或任务已停止");
        synchronized(permissionProofs){
            if(permissionProofs.size()>=BrokerProtocol.MAX_PROFILE_REQUEST_IDS)throw new IOException("权限读取凭据数量超限");
            permissionProofs.put(proof,Boolean.TRUE);
        }
        return proof;
    }
    void requirePermissionWindow(PermissionWindowObservation proof,long now){
        requirePermissionPreparationActive();
        synchronized(permissionProofs){if(proof==null||!permissionProofs.containsKey(proof))
            throw new IllegalStateException("权限窗口并非来自当前后台服务的实际已认证读取");}
        proof.requireMatches(profileTarget(),generation,displayId,proof.windowId,proof.taskId,now);
        proof.requireMode(publicOwnGroupScope,publicScopeReadback,now);
    }
    private JSONObject permissionRpc(String op,String pkg,int window,int task,HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
        requirePermissionPreparationActive();
        if(cancel==null||cancel.isCancelled())throw new IOException("权限初始化已停止");
        long deadline=Math.min(expiresElapsed,boundedActionDeadline(originalDeadline,7000));
        JSONObject request=request(op,pkg,deadline);
        if("permission_window".equals(op))request.put("window_id",window).put("task_id",task);
        JSONObject response=exchangeForSession(request,7500,cancel);accept(response,true);requirePermissionPreparationActive();
        requireControllerUiObservation(response);
        if(!"prepare_done".equals(op)&&!response.getBoolean("profile_permission_preparing"))throw new IOException("后台权限初始化阶段不一致");
        return response;
    }
    /** A deferred confirmation grants a read under the same preparation, never an input. */
    String confirmPermissionPreparation(HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
        JSONObject response=permissionRpc("prepare_done",null,-1,-1,cancel,originalDeadline);
        String state=response.getString("profile_permission_preparation_state");
        if(!Boolean.FALSE.equals(response.get("dispatched")))throw new IOException("权限确认不是只读回执");
        if(Boolean.TRUE.equals(response.get("profile_permission_preparing"))){
            if(Boolean.TRUE.equals(response.get("profile_confirmation_deferred"))
                    &&state.equals(response.getString("profile_confirmation_sample"))
                    &&("WAITING".equals(state)||"PERMISSION_PENDING".equals(state)))return state;
            throw new IOException("未能确认同一后台窗口的权限准备状态");
        }
        if(!Boolean.FALSE.equals(response.get("profile_permission_preparing"))||!"COMPLETE".equals(state)
                ||!"APP_READY".equals(response.getString("profile_confirmation_sample")))
            throw new IOException("普通应用窗口尚未重新通过验证");
        permissionPreparing=false;synchronized(permissionProofs){permissionProofs.clear();}return state;
    }
    /** Historical read-only RPC provenance, already unregistered/drained; never a live capture or input permission. */
    static final class CalendarWindowProbeReceipt {
        private final BackgroundSession source;
        private final String requestSnapshot,responseSnapshot;
        final String requestId;
        final int windowId,observedTaskId;
        final long receivedElapsedMs,originalDeadlineElapsedMs;
        private CalendarWindowProbeReceipt(BackgroundSession source,JSONObject request,JSONObject response,
                int window,int task,long received,long deadline)throws Exception{
            this.source=source;requestSnapshot=request.toString();responseSnapshot=response.toString();requestId=request.getString("request_id");
            windowId=window;observedTaskId=task;receivedElapsedMs=received;originalDeadlineElapsedMs=deadline;
        }
        boolean belongsTo(BackgroundSession actual){return actual!=null&&source==actual;}
        boolean grantsDispatch(){return false;}
        JSONObject requestEvidence()throws Exception{return new JSONObject(requestSnapshot);}
        JSONObject evidence()throws Exception{return new JSONObject(responseSnapshot);}
    }
    /** Worker-only ROM read, through the existing authenticated root socket. No node/input authority. */
    CalendarWindowProbeReceipt readCalendarWindowProbe(int windowId,int observedTaskId,
            HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
        ProfileTarget target=profileTarget();
        if(publicOwnGroupScope==null||target==null||!ProfileTarget.CTRIP.equals(target.packageName)
                ||windowId<0||observedTaskId<=0||cancel==null||cancel.isCancelled()
                ||android.os.Looper.myLooper()==android.os.Looper.getMainLooper())
            throw new IOException("CALENDAR_PROBE_CLIENT_ADMISSION");
        final long began=SystemClock.elapsedRealtime();
        final long deadline=Math.min(expiresElapsed,boundedActionDeadline(originalDeadline,4000));
        synchronized(publicScopeIo){
            requireAdmissionActive();
            JSONObject request=request("calendar_probe",target.packageName,deadline)
                    .put("window_id",windowId).put("task_id",observedTaskId);
            JSONObject response=exchangeForSession(request,4000,cancel);accept(response,true);
            requireAdmissionActive();long now=SystemClock.elapsedRealtime();
            if(cancel.isCancelled()||now>=deadline)throw new IOException("CALENDAR_PROBE_CLIENT_DEADLINE");
            JSONObject p=response.getJSONObject("calendar_window_probe"),isolation=p.getJSONObject("isolation"),life=p.getJSONObject("listener_lifecycle");
            long entered=strictLong(p,"entered_elapsed_ms"),finished=strictLong(p,"read_finished_elapsed_ms"),qualified=strictLong(p,"qualified_elapsed_ms");
            if(!"hepta.calendar-window-probe.v1".equals(p.getString("schema"))
                    ||!request.getString("request_id").equals(p.getString("request_id"))||!generation.equals(p.getString("generation"))
                    ||!target.sha256.equals(p.getString("target_sha256"))||!publicOwnGroupScope.sha256.equals(p.getString("display_scope_sha256"))
                    ||strictLong(p,"original_request_deadline_elapsed_ms")!=deadline||strictLong(p,"probe_deadline_elapsed_ms")!=deadline
                    ||entered<began||finished<entered||qualified<finished||qualified>now
                    ||!Boolean.TRUE.equals(p.get("qualified"))||!Boolean.FALSE.equals(p.get("grants_dispatch"))
                    ||!Boolean.FALSE.equals(p.get("dispatched"))||!Boolean.FALSE.equals(p.get("calendar_date_effect_integrated"))||strictInt(p,"input_attempts")!=0
                    ||!"readonly_window_channel_isolation_verified".equals(p.getString("phase")))
                throw new IOException("CALENDAR_PROBE_CLIENT_RECEIPT");
            if(!"hepta.input-channel-isolation-readonly.v1".equals(isolation.getString("schema"))
                    ||strictInt(isolation,"display_id")!=displayId||strictInt(isolation,"full_uid")!=target.fullUid
                    ||strictInt(isolation,"target_profile_user_id")!=target.profile.userId
                    ||strictInt(isolation,"accessibility_namespace_user_id")!=target.profile.parentUserId
                    ||!target.packageName.equals(isolation.getString("package"))||strictInt(isolation,"accessibility_window_id")!=windowId
                    ||strictInt(isolation,"observed_task_id")!=observedTaskId||strictInt(isolation,"actual_window_token_match_count")!=1
                    ||strictInt(isolation,"cross_display_input_or_window_token_aliases")!=0
                    ||!Boolean.FALSE.equals(isolation.get("grants_dispatch"))||strictInt(isolation,"input_attempts")!=0)
                throw new IOException("CALENDAR_PROBE_CLIENT_WINDOW_BINDING");
            if(!"hepta.window-infos-listener-lifecycle.v1".equals(life.getString("schema"))
                    ||!Boolean.TRUE.equals(life.get("registration_returned"))||!Boolean.TRUE.equals(life.get("retired"))
                    ||!Boolean.TRUE.equals(life.get("unregister_returned"))||!Boolean.TRUE.equals(life.get("local_callbacks_drained"))
                    ||!Boolean.FALSE.equals(life.get("retains_current_census"))||!Boolean.FALSE.equals(life.get("register_cache_grants_currentness"))
                    ||strictInt(life,"callbacks_in_flight")!=0||strictLong(life,"callback_arrivals")<=0
                    ||strictLong(life,"callback_arrivals")!=strictLong(life,"callback_finishes")
                    ||!Boolean.FALSE.equals(life.get("grants_dispatch"))||strictInt(life,"input_attempts")!=0)
                throw new IOException("CALENDAR_PROBE_CLIENT_DRAIN_UNKNOWN");
            return new CalendarWindowProbeReceipt(this,request,response,windowId,observedTaskId,now,deadline);
        }
    }

    /** Actual authenticated pair acknowledgement, not a verified date or another action permission. */
    static final class CalendarDateInputReceipt {
        private final BackgroundSession source;
        private final HeptaAccessibilityService.CalendarInputAttempt sourceAttempt;
        private final String requestSnapshot,responseSnapshot;
        final String requestId;
        final long receivedElapsedMs,originalDeadlineElapsedMs,brokerDeadlineElapsedMs;
        private CalendarDateInputReceipt(BackgroundSession source,HeptaAccessibilityService.CalendarInputAttempt attempt,
                JSONObject request,JSONObject response,long received,long original,long brokerDeadline)throws Exception{
            this.source=source;sourceAttempt=attempt;requestSnapshot=request.toString();responseSnapshot=response.toString();
            requestId=request.getString("request_id");receivedElapsedMs=received;originalDeadlineElapsedMs=original;
            brokerDeadlineElapsedMs=brokerDeadline;
        }
        boolean belongsTo(BackgroundSession actual,HeptaAccessibilityService.CalendarInputAttempt attempt){
            return actual!=null&&attempt!=null&&source==actual&&sourceAttempt==attempt;
        }
        boolean grantsAdditionalDispatch(){return false;}
        boolean independentlyVerifiesDate(){return false;}
        JSONObject requestEvidence()throws Exception{return new JSONObject(requestSnapshot);}
        JSONObject evidence()throws Exception{return new JSONObject(responseSnapshot);}
    }
    /** Attempt-scoped transport facts only. Never consulted as admission or effect authority. */
    private static final class CalendarDateRpcTrace {
        private final JSONObject value;
        private CalendarDateRpcTrace(JSONObject request,long original,long began)throws Exception{
            value=new JSONObject().put("schema","hepta.calendar-date-client-transport.v1")
                    .put("request",new JSONObject(request.toString())).put("original_action_deadline_elapsed_ms",original)
                    .put("began_elapsed_ms",began).put("socket_connected",false).put("root_peer_verified",false)
                    .put("request_write_attempted",false).put("request_write_completed",false)
                    .put("wire_payload_received",false).put("wire_response_validated",false).put("receipt_accepted",false)
                    .put("automatic_retry",false).put("serialized_trace_grants_authority",false);
        }
        synchronized void mark(String key)throws Exception{value.put(key,true).put(key+"_elapsed_ms",SystemClock.elapsedRealtime());}
        synchronized void payload(byte[] actual)throws Exception{value.put("wire_payload_received",true)
                .put("wire_payload_bytes",actual.length).put("wire_payload_sha256",HeptaAccessibilityService.sha(actual))
                .put("wire_payload_received_elapsed_ms",SystemClock.elapsedRealtime());}
        synchronized void response(JSONObject actual)throws Exception{value.put("wire_response_validated",true)
                .put("wire_response_validated_elapsed_ms",SystemClock.elapsedRealtime()).put("actual_response",new JSONObject(actual.toString()));}
        synchronized void failure(Exception error)throws Exception{value.put("failure",HeptaAccessibilityService.message(error))
                .put("finished_elapsed_ms",SystemClock.elapsedRealtime());}
        synchronized JSONObject evidence()throws Exception{return new JSONObject(value.toString());}
    }

    /** Only the actual HA ActionWork/Slot may supply this private one-use attempt. */
    CalendarDateInputReceipt performCalendarDate(HeptaAccessibilityService.CalendarInputAttempt attempt,
            HeptaAccessibilityService.Cancellation cancel)throws Exception{
        if(attempt==null||cancel==null||cancel.isCancelled()
                ||android.os.Looper.myLooper()==android.os.Looper.getMainLooper())
            throw new IOException("CALENDAR_DATE_CLIENT_ADMISSION");
        final long began=SystemClock.elapsedRealtime();
        // This consumes the one RPC opportunity. No error below restores it.
        Map<String,Object> fields=attempt.beginBrokerCall(this,cancel);
        Set<String> expected=new TreeSet<String>(java.util.Arrays.asList("package","window_id","task_id","deadline_elapsed_ms",
                "owner_task_id","goal_sha256","date","observation_id","screen_sha256","permit_sha256","attempt_record_sha256",
                "display_width","display_height","display_rotation","left","top","right","bottom"));
        if(fields==null||!fields.keySet().equals(expected))throw new IOException("CALENDAR_DATE_ATTEMPT_FIELDS");
        final ProfileTarget target=profileTarget();
        if(publicOwnGroupScope==null||target==null||!ProfileTarget.CTRIP.equals(target.packageName)
                ||!target.packageName.equals(fields.get("package"))||!taskId.equals(fields.get("owner_task_id"))
                ||!publicOwnGroupScope.taskId.equals(taskId))
            throw new IOException("CALENDAR_DATE_ATTEMPT_SCOPE");
        final JSONObject data=new JSONObject(fields);
        final long originalDeadline=strictLong(data,"deadline_elapsed_ms");
        final long deadline=Math.min(expiresElapsed,boundedActionDeadline(originalDeadline,4000));
        final int window=strictInt(data,"window_id"),task=strictInt(data,"task_id");
        if(task<=0)throw new IOException("CALENDAR_DATE_ATTEMPT_TASK");
        JSONObject request=request("calendar_date",target.packageName,deadline).put("window_id",window).put("task_id",task);
        for(String key:expected)if(!java.util.Arrays.asList("package","window_id","task_id","deadline_elapsed_ms").contains(key))
            request.put(key,data.get(key));
        // Exact wire value validation does not construct the HA attempt or grant permission.
        BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        CalendarDateRpcTrace trace=new CalendarDateRpcTrace(request,originalDeadline,began);
        calendarDateRpcTrace=trace;
        synchronized(publicScopeIo){
            try{
                requireAdmissionActive();
                JSONObject response=exchangeCalendarForSession(request,4000,cancel,attempt,trace);
                accept(response,true);requireAdmissionActive();long now=SystemClock.elapsedRealtime();
                if(cancel.isCancelled()||now>=deadline)throw new IOException("CALENDAR_DATE_CLIENT_DEADLINE");
                requireCalendarDateReply(request,response,data,target,window,task,began,deadline,now);
                trace.mark("receipt_accepted");
                return new CalendarDateInputReceipt(this,attempt,request,response,now,originalDeadline,deadline);
            }catch(Exception failure){
                retirePublicScope();
                try{trace.failure(failure);}catch(Exception unavailable){/* Preserve the first transport/authority outcome. */}
                throw failure;
            }
        }
    }

    private void requireCalendarDateReply(JSONObject request,JSONObject response,JSONObject data,ProfileTarget target,
            int window,int task,long began,long deadline,long now)throws Exception{
        JSONObject p=response.getJSONObject("calendar_date_input"),isolation=p.getJSONObject("isolation"),life=p.getJSONObject("listener_lifecycle");
        if(!Boolean.TRUE.equals(response.get("dispatched"))
                ||!"hepta.calendar-date-input-attempt.v1".equals(p.getString("schema"))
                ||!request.getString("request_id").equals(p.getString("request_id"))||!generation.equals(p.getString("generation"))
                ||strictInt(p,"display_id")!=displayId||strictInt(p,"target_full_uid")!=target.fullUid
                ||!target.sha256.equals(p.getString("profile_target_sha256"))
                ||!publicOwnGroupScope.sha256.equals(p.getString("display_scope_sha256"))
                ||strictLong(p,"original_request_deadline_elapsed_ms")!=deadline||strictLong(p,"effect_deadline_elapsed_ms")!=deadline
                ||!Boolean.TRUE.equals(p.get("effect_route_integrated"))||!Boolean.TRUE.equals(p.get("attempt_consumed"))
                ||!Boolean.TRUE.equals(p.get("down_attempted"))||!Boolean.TRUE.equals(p.get("down_returned_true"))
                ||!Boolean.TRUE.equals(p.get("up_attempted"))||!Boolean.TRUE.equals(p.get("up_returned_true"))
                ||!Boolean.TRUE.equals(p.get("input_pair_accepted"))||!Boolean.FALSE.equals(p.get("cancel_attempted"))
                ||!Boolean.FALSE.equals(p.get("second_down_attempted"))||!Boolean.FALSE.equals(p.get("date_independently_verified"))
                ||!Boolean.FALSE.equals(p.get("business_completion_verified"))
                ||!Boolean.FALSE.equals(p.get("dispatcher_device_id_isolation_claimed"))
                ||!"input_pair_accepted_date_unverified".equals(p.getString("phase"))
                ||p.has("first_failure")||p.has("listener_close_failure"))
            throw new IOException("CALENDAR_DATE_CLIENT_RECEIPT");
        for(String key:new String[]{"owner_task_id","goal_sha256","date","observation_id","screen_sha256","permit_sha256","attempt_record_sha256"})
            if(!data.get(key).equals(p.get(key)))throw new IOException("CALENDAR_DATE_CLIENT_INTENT_BINDING");
        JSONArray rectangle=p.getJSONArray("rectangle");
        if(rectangle.length()!=4)throw new IOException("CALENDAR_DATE_CLIENT_RECT");
        String[] edges={"left","top","right","bottom"};
        for(int i=0;i<4;i++){Object n=rectangle.get(i);
            if((!(n instanceof Integer)&&!(n instanceof Long))||((Number)n).longValue()!=strictInt(data,edges[i]))
                throw new IOException("CALENDAR_DATE_CLIENT_RECT");}
        long entered=strictLong(p,"entered_elapsed_ms"),consumed=strictLong(p,"consumed_elapsed_ms"),
                down=strictLong(p,"down_attempted_elapsed_ms"),downReturned=strictLong(p,"down_returned_elapsed_ms"),
                up=strictLong(p,"up_attempted_elapsed_ms"),upReturned=strictLong(p,"up_returned_elapsed_ms"),
                finished=strictLong(p,"finished_elapsed_ms");
        if(entered<began||consumed<entered||down<consumed||downReturned<down||up<downReturned
                ||upReturned<up||finished<upReturned||finished>now||now>=deadline
                ||strictLong(p,"down_time_uptime_ms")<0||strictLong(p,"up_time_uptime_ms")<strictLong(p,"down_time_uptime_ms")
                ||strictLong(p,"requested_device_id")!=-1||strictInt(p,"injection_mode_platform_value")!=1)
            throw new IOException("CALENDAR_DATE_CLIENT_CLOCK_OR_MODE");
        int flag=strictInt(p,"no_focus_change_platform_value");
        if(flag<=0||(flag&(flag-1))!=0)throw new IOException("CALENDAR_DATE_CLIENT_NO_FOCUS_FLAG");
        for(String key:new String[]{"display_before","display_after"}){
            JSONObject geometry=p.getJSONObject(key);
            if(!displayName.equals(geometry.getString("display_name"))||strictInt(geometry,"display_id")!=displayId
                    ||!"android.view.Display.getRealMetrics".equals(geometry.getString("metrics_source"))||strictInt(geometry,"width")!=strictInt(data,"display_width")
                    ||strictInt(geometry,"height")!=strictInt(data,"display_height")||strictInt(geometry,"rotation")!=strictInt(data,"display_rotation"))
                throw new IOException("CALENDAR_DATE_CLIENT_GEOMETRY");
        }
        WindowOwnership before=calendarDateWindowEvidence(p.getJSONObject("owned_window_before"),target,window,task,began,deadline);
        WindowOwnership after=calendarDateWindowEvidence(p.getJSONObject("owned_window_after"),target,window,task,began,deadline);
        after.requireMatches(target,generation,displayId,window,task,down);
        after.requireMatches(target,generation,displayId,window,task,up);
        if(before.taskId!=after.taskId||before.parentTaskId!=after.parentTaskId||!before.taskTokenId.equals(after.taskTokenId))
            throw new IOException("CALENDAR_DATE_CLIENT_OWNED_TASK_CHANGED");
        if(!"hepta.input-channel-isolation-readonly.v1".equals(isolation.getString("schema"))
                ||strictInt(isolation,"display_id")!=displayId||strictInt(isolation,"full_uid")!=target.fullUid
                ||strictInt(isolation,"target_profile_user_id")!=target.profile.userId
                ||strictInt(isolation,"accessibility_namespace_user_id")!=target.profile.parentUserId
                ||!target.packageName.equals(isolation.getString("package"))||strictInt(isolation,"accessibility_window_id")!=window
                ||strictInt(isolation,"observed_task_id")!=task||strictInt(isolation,"actual_window_token_match_count")!=1
                ||strictInt(isolation,"cross_display_input_or_window_token_aliases")!=0
                ||!Boolean.FALSE.equals(isolation.get("grants_dispatch"))||strictInt(isolation,"input_attempts")!=0)
            throw new IOException("CALENDAR_DATE_CLIENT_ISOLATION");
        if(!"hepta.window-infos-listener-lifecycle.v1".equals(life.getString("schema"))
                ||!Boolean.TRUE.equals(life.get("registration_returned"))||!Boolean.TRUE.equals(life.get("retired"))
                ||!Boolean.TRUE.equals(life.get("unregister_returned"))||!Boolean.TRUE.equals(life.get("local_callbacks_drained"))
                ||!Boolean.FALSE.equals(life.get("retains_current_census"))||!Boolean.FALSE.equals(life.get("register_cache_grants_currentness"))
                ||strictInt(life,"callbacks_in_flight")!=0||strictLong(life,"callback_arrivals")<=0
                ||strictLong(life,"callback_arrivals")!=strictLong(life,"callback_finishes")
                ||!Boolean.FALSE.equals(life.get("grants_dispatch"))||strictInt(life,"input_attempts")!=0)
            throw new IOException("CALENDAR_DATE_CLIENT_DRAIN_UNKNOWN");
    }

    /** Reconstruct only a historical value for receipt checking; do not register it as a live profile proof. */
    private WindowOwnership calendarDateWindowEvidence(JSONObject value,ProfileTarget target,int window,int task,
            long began,long deadline)throws Exception{
        if(!WindowOwnership.SCHEMA.equals(value.getString("schema"))||!WindowOwnership.SOURCE.equals(value.getString("source"))
                ||!target.sha256.equals(value.getString("target_identity_sha256"))
                ||!Boolean.FALSE.equals(value.get("serialized_token_is_authority"))||!Boolean.FALSE.equals(value.get("grants_action_authority")))
            throw new IOException("CALENDAR_DATE_CLIENT_WINDOW");
        WindowOwnership proof=new WindowOwnership(target,value.getString("generation"),strictInt(value,"display_id"),
                strictInt(value,"window_id"),strictInt(value,"task_id"),strictInt(value,"parent_task_id"),
                value.getString("task_token_id"),value.getString("proof_id"),strictInt(value,"user_id"),
                strictLong(value,"user_serial"),strictInt(value,"full_uid"),strictLong(value,"observed_elapsed_ms"),strictLong(value,"expires_elapsed_ms"));
        if(!proof.sha256.equals(value.getString("proof_sha256"))||proof.observedElapsedMs<began||proof.expiresElapsedMs>deadline)
            throw new IOException("CALENDAR_DATE_CLIENT_WINDOW_BINDING");
        proof.requireMatches(target,generation,displayId,window,task,proof.observedElapsedMs);
        return proof;
    }

    WindowOwnership verifyProfileWindow(int windowId,int observedTaskId,HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
        ProfileTarget target=profileTarget();if(target==null)throw new IllegalStateException("profile target required");
        requireActive();if(cancel==null||cancel.isCancelled())throw new IOException("profile observation cancelled");
        long begun=SystemClock.elapsedRealtime(),deadline=Math.min(expiresElapsed,boundedActionDeadline(originalDeadline,4000));
        JSONObject request=request("window",target.packageName,deadline).put("window_id",windowId).put("task_id",observedTaskId);
        JSONObject response=exchangeForSession(request,4500,cancel);accept(response,true);requireActive();
        WindowOwnership proof=WindowOwnership.fromWire(response.getString("window_ownership_wire"),target);
        long now=SystemClock.elapsedRealtime();proof.requireMatches(target,generation,displayId,windowId,observedTaskId,now);
        if(proof.observedElapsedMs<begun||proof.expiresElapsedMs>deadline||cancel.isCancelled())
            throw new IOException("profile window proof exceeded original request");
        synchronized(profileProofs){
            // Retain the actual received objects for historical frame provenance.
            // Expiry remains enforced separately by requireProfileWindow on live use.
            if(profileProofs.size()>=BrokerProtocol.MAX_PROFILE_REQUEST_IDS)throw new IOException("profile proof bound");
            profileProofs.put(proof,Boolean.TRUE);
        }
        return proof;
    }
    void requireProfileWindow(WindowOwnership proof,int windowId,int observedTaskId,long now){
        requireActive();
        if(profileTarget()==null||proof==null)throw new IllegalStateException("actual profile window proof missing");
        synchronized(profileProofs){if(!profileProofs.containsKey(proof))throw new IllegalStateException("profile proof was not obtained from this live broker");}
        proof.requireMatches(profileTarget(),generation,displayId,windowId,observedTaskId,now);
    }
    /** Historical provenance only; never renews a live window or permits an effect. */
    void requireHistoricalProfileWindow(WindowOwnership proof,int windowId,int observedTaskId,long capturedAt){
        if(profileTarget()==null||proof==null||capturedAt>SystemClock.elapsedRealtime())
            throw new IllegalStateException("actual historical profile proof missing");
        synchronized(profileProofs){if(!profileProofs.containsKey(proof))
            throw new IllegalStateException("historical proof was not received from this session broker");}
        proof.requireMatches(profileTarget(),generation,displayId,windowId,observedTaskId,capturedAt);
    }
    int displayId(){return displayId;}
    boolean released(){return "RELEASED".equals(state)&&retired&&cleanupConfirmed;}
    synchronized boolean retiredForRecovery(){return liveRetirementForRecovery!=null&&retired&&!cleanupConfirmed
            &&businessCleanupFailureState()&&(brokerProcess==null||!brokerProcess.isAlive());}
    synchronized boolean prelaunchRecoveryEligible(){return publicOwnGroupScope==null&&profileTarget()!=null&&retired&&!profileLaunchAttempted&&displayId==-1
            &&("INITIAL".equals(state)||"CLEANUP_UNKNOWN".equals(state));}
    synchronized boolean postlaunchRecoveryEligible(){return publicOwnGroupScope==null&&profileTarget()!=null&&retired&&profileLaunchAttempted&&displayId>0
            &&"CLEANUP_UNKNOWN".equals(state);}
    /** This is a distinct drained public lease, not an extension of private proof authority. */
    synchronized boolean publicProfileRecoveryEligible(){return publicProfilePostlaunchRecoveryEligible()||publicOwnGroupScope!=null&&profileTarget()!=null&&profileTarget().profile.userId==10
            &&retired&&!profileLaunchAttempted&&!bootstrapDispatched&&!permissionPreparing&&displayId==-1
            &&brokerExitObserved&&brokerExitCode!=null&&"CLEANUP_UNKNOWN".equals(state);}
    /** A failed prepare_done can leave its stage bit set after the controller and
     * broker have both exited. Actual permission/action/observation worker gates
     * remain in the service and client; this predicate grants no input authority. */
    private boolean publicProfilePostlaunchRecoveryEligible(){return publicOwnGroupScope!=null&&profileTarget()!=null
            &&profileTarget().profile.userId==10&&retired&&profileLaunchAttempted&&bootstrapDispatched&&displayId>1
            &&brokerExitObserved&&Integer.valueOf(0).equals(brokerExitCode)&&"CLEANUP_UNKNOWN".equals(state);}
    /** Admission only for the same retired failed close. Old releases are never
     * inferred; the complete archived Request is checked before a retained effect. */
    private boolean businessCleanupFailureState(){
        if("CLEANUP_UNKNOWN".equals(state))return true;
        if(!"CLOSING".equals(state)||!retired||retainedCleanup==null||lastResponse==null)return false;
        return "close".equals(lastResponse.opt("operation"))&&"CLOSING".equals(lastResponse.opt("state"))
                &&"CLEANUP_NOT_CONFIRMED".equals(lastResponse.opt("error"))
                &&Boolean.FALSE.equals(lastResponse.opt("ok"))&&Boolean.FALSE.equals(lastResponse.opt("dispatched"))
                &&Boolean.TRUE.equals(lastResponse.opt("profile_custody_retained"))
                &&Boolean.TRUE.equals(lastResponse.opt("public_scope_admission_retired"))
                &&Boolean.TRUE.equals(lastResponse.opt("public_scope_closing"))
                &&generation.equals(lastResponse.opt("generation"))&&displayId==lastResponse.optInt("display_id",-1)
                &&publicOwnGroupScope!=null&&publicOwnGroupScope.sha256.equals(lastResponse.opt("display_scope_sha256"));
    }
    /** Admission for read-only verification. An old live broker or retained
     * controller process still prevents acceptance of the new absence receipt. */
    synchronized boolean publicProfileBusinessRecoveryEligible(){
        return releasedUndispatchedRecoveryEligible()||publicProfileRecoveryEligible()||publicOwnGroupScope!=null&&profileTarget()!=null&&profileTarget().profile.userId==10
                &&retired&&profileLaunchAttempted&&bootstrapDispatched&&displayId>1&&businessCleanupFailureState()
                &&(brokerProcess==null||!brokerProcess.isAlive())
                &&(!brokerExitObserved&&brokerExitCode==null||brokerExitObserved&&brokerExitCode!=null
                &&brokerExitCode.intValue()>0&&brokerExitCode.intValue()<=255);
    }
    /** Admission only: the complete immutable Request and two current absence
     * censuses are still required. The reply alone never clears the old journal. */
    private boolean releasedUndispatchedRecoveryEligible(){
        if(publicOwnGroupScope==null||profileTarget()==null||!retired||!spawnAttempted||!profileLaunchAttempted
                ||bootstrapDispatched||permissionPreparing||displayId<=1||!"CLEANUP_UNKNOWN".equals(state)
                ||!brokerExitObserved||!Integer.valueOf(0).equals(brokerExitCode)
                ||brokerProcess!=null&&brokerProcess.isAlive()||lastResponse==null)return false;
        try{org.trillionnium.hepta.background.ReleasedUndispatchedProfileOrigin.requireClosedResponse(lastResponse,
                profileTarget(),generation,displayId,displayName,expiresElapsed,publicOwnGroupScope.sha256);return true;}
        catch(Exception refused){return false;}
    }
    /** Cleanup-only admission for the original live broker. Final acceptance still
     * requires the independent absence receipt and actual broker termination. */
    synchronized boolean publicProfileBusinessCleanupEntryEligible(){
        return publicProfileBusinessRecoveryEligible()||retainedCleanup!=null&&publicOwnGroupScope!=null&&profileTarget()!=null
                &&profileTarget().profile.userId==10&&retired&&profileLaunchAttempted&&bootstrapDispatched&&displayId>1
                &&businessCleanupFailureState()&&!brokerExitObserved&&brokerExitCode==null
                &&brokerProcess!=null&&brokerProcess.isAlive();
    }
    /** Wait only for this already-owned process and reader; no signal or release
     * is issued here. A failed old exit remains a failed historical exit. */
    void awaitRetainedBrokerExit(String task,String expectedGeneration,String owner,long deadline)throws Exception{
        if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())throw new IOException("保留进程等待不得阻塞主线程");
        final Process owned;final Thread reader;
        synchronized(this){
            if(!taskId.equals(task)||!generation.equals(expectedGeneration)||!ownerSha256.equals(owner)
                    ||!publicProfileBusinessCleanupEntryEligible()||retainedCleanup==null)
                throw new IOException("保留清理进程不属于原任务");
            owned=brokerProcess;reader=brokerOutputThread;
        }
        if(owned==null)throw new IOException("原实例未持有保留进程对象");
        long remaining=deadline-SystemClock.elapsedRealtime();
        if(remaining<=0||!owned.waitFor(remaining,TimeUnit.MILLISECONDS))throw new IOException("保留清理进程尚未实际退出");
        remaining=deadline-SystemClock.elapsedRealtime();
        if(reader!=null&&reader.isAlive()&&remaining>0)reader.join(remaining);
        synchronized(this){
            if(SystemClock.elapsedRealtime()>=deadline||brokerProcess!=owned||brokerOutputThread!=reader
                    ||owned.isAlive()||reader!=null&&reader.isAlive()||!retired||!businessCleanupFailureState())
                throw new IOException("保留清理进程或原输出读取器尚未排空");
            int exit=owned.exitValue();
            if(exit<=0||exit>255)throw new IOException("保留清理必须保留原失败退出");
            brokerExitObserved=true;brokerExitCode=exit;
        }
    }
    /** Read-only absence recovery for a stopped personal Notes lease. The original
     * broker exit/release remains unknown; only a new opaque receipt can close it.
     * A failed display create can precede bootstrap launch. Eligibility admits
     * the strict original-record check; it does not itself retire the lease. */
    synchronized boolean personalNotesRecoveryEligible(){return publicOwnGroupScope!=null&&profileTarget()==null
            &&requiresPersonalNotesRetirement()&&retired&&(bootstrapDispatched||spawnAttempted)
            &&(displayId>1||displayId==-1&&spawnAttempted&&!bootstrapDispatched)&&"CLEANUP_UNKNOWN".equals(state);}
    synchronized void acceptReconciliation(Cleanup result)throws Exception{
        if(result==null)throw new IOException("后台清理凭据缺失");
        if(result.businessLiveRecovery!=null){
            PublicProfileBusinessRecoveryClient.LiveReceipt receipt=result.businessLiveRecovery;
            if(result.known||result.businessRecovery!=null||result.prelaunchRecovery!=null||result.postlaunchRecovery!=null
                    ||result.publicProfileRecovery!=null||result.personalNotesRecovery!=null||cleanupConfirmed
                    ||!publicProfileBusinessRecoveryEligible()||hasUnreleased(context)||!displayAbsent(context,displayId,displayName)
                    ||!generation.equals(result.evidence.getString("generation"))
                    ||!receipt.request.source().equals(result.evidence.getString("reconciliation_source"))
                    ||!receipt.receiptSha256().equals(result.evidence.getString("business_receipt_sha256")))
                throw new IOException("实时资源退役凭据不属于当前原始停止租约");
            receipt.requireLease(taskId,generation,ownerSha256,createdElapsed,expiresElapsed,bootCount,profileTarget(),publicOwnGroupScope,displayId);
            retirePublicScope();retired=true;liveRetirementForRecovery=receipt;
            return; // Old state/cleanupConfirmed remain failed/unknown. Only ACK retirement consumes this marker.
        }
        if(result.businessRecovery!=null){
            PublicProfileBusinessRecoveryClient.Receipt receipt=result.businessRecovery;
            if(result.prelaunchRecovery!=null||result.postlaunchRecovery!=null||result.publicProfileRecovery!=null||result.personalNotesRecovery!=null
                    ||!result.known||!(receipt.request.retainedCurrentAbsenceRequired()?publicProfileBusinessRecoveryEligible():publicProfileRecoveryEligible())||hasUnreleased(context)||!displayAbsent(context,displayId,displayName)
                    ||!generation.equals(result.evidence.getString("generation"))||!receipt.request.source().equals(result.evidence.getString("reconciliation_source"))
                    ||!receipt.receiptSha256().equals(result.evidence.getString("business_receipt_sha256")))
                throw new IOException("业务恢复凭据不属于当前原始停止租约");
            receipt.requireLease(taskId,generation,ownerSha256,createdElapsed,expiresElapsed,bootCount,profileTarget(),publicOwnGroupScope,displayId);
            retirePublicScope();retired=true;state="RELEASED";cleanupConfirmed=true;return;
        }
        if(result.personalNotesRecovery!=null){
            PublicPersonalNotesRecoveryClient.Receipt receipt=result.personalNotesRecovery;
            if(result.prelaunchRecovery!=null||result.postlaunchRecovery!=null||result.publicProfileRecovery!=null
                    ||!result.known||!personalNotesRecoveryEligible()||hasUnreleased(context)
                    ||!displayAbsent(context,displayId,displayName)||!generation.equals(result.evidence.getString("generation"))
                    ||!receipt.request.source().equals(result.evidence.getString("reconciliation_source"))
                    ||!receipt.receiptSha256().equals(result.evidence.getString("personal_notes_receipt_sha256")))
                throw new IOException("备忘录缺席恢复凭据不属于当前停止的个人空间租约");
            receipt.requireLease(taskId,generation,ownerSha256,createdElapsed,expiresElapsed,bootCount,publicOwnGroupScope,displayId);
            retirePublicScope();retired=true;state="RELEASED";cleanupConfirmed=true;return;
        }
        if(result.publicProfileRecovery!=null){
            PublicProfileRecoveryClient.Receipt receipt=result.publicProfileRecovery;
            if(result.prelaunchRecovery!=null||result.postlaunchRecovery!=null||!result.known||!publicProfileRecoveryEligible()
                    ||hasUnreleased(context)||!displayAbsent(context,displayId,displayName)
                    ||!generation.equals(result.evidence.getString("generation"))
                    ||receipt.request.postlaunch!=(displayId>1)||receipt.request.displayId!=displayId
                    ||!receipt.request.source().equals(result.evidence.getString("reconciliation_source"))
                    ||!receipt.receiptSha256().equals(result.evidence.getString("public_profile_receipt_sha256")))
                throw new IOException("公共恢复凭据不属于当前已停止的租约");
            receipt.requireLease(taskId,generation,ownerSha256,createdElapsed,expiresElapsed,bootCount,profileTarget(),publicOwnGroupScope,displayId);
            retirePublicScope();retired=true;state="RELEASED";cleanupConfirmed=true;return;
        }
        if(result.postlaunchRecovery!=null){
            ProfilePostlaunchRecoveryClient.Receipt receipt=result.postlaunchRecovery;
            if(result.prelaunchRecovery!=null||!result.known||!postlaunchRecoveryEligible()
                    ||hasUnreleased(context)||!displayAbsent(context,displayId,displayName)
                    ||!generation.equals(result.evidence.getString("generation"))
                    ||!ProfilePostlaunchRecovery.SOURCE.equals(result.evidence.getString("reconciliation_source"))
                    ||!receipt.receiptSha256().equals(result.evidence.getString("postlaunch_receipt_sha256")))
                throw new IOException("已启动恢复凭据不属于当前租约");
            receipt.requireLease(taskId,generation,ownerSha256,createdElapsed,expiresElapsed,bootCount,profileTarget(),displayId);
            retired=true;state="RELEASED";cleanupConfirmed=true;return;
        }
        if(result.prelaunchRecovery==null){acceptReconciliation(result.evidence);return;}
        ProfileRecoveryClient.Receipt receipt=result.prelaunchRecovery;
        if(!result.known||publicOwnGroupScope!=null||profileTarget()==null||profileLaunchAttempted||displayId!=-1
                ||hasUnreleased(context)||!displayAbsent(context,displayId,displayName)
                ||!generation.equals(result.evidence.getString("generation"))
                ||!ProfilePrelaunchRecovery.SOURCE.equals(result.evidence.getString("reconciliation_source"))
                ||!receipt.receiptSha256().equals(result.evidence.getString("prelaunch_receipt_sha256")))
            throw new IOException("启动前恢复凭据不属于当前租约");
        // The opaque receipt came from a newly owned read-only process; re-read its durable private bytes.
        // This never synthesizes the original broker's close/RELEASED response.
        receipt.requireLease(taskId,generation,ownerSha256,createdElapsed,expiresElapsed,bootCount,profileTarget());
        retired=true;state="RELEASED";cleanupConfirmed=true;
    }
    synchronized void acceptReconciliation(JSONObject proof)throws Exception{
        if(!proof.getBoolean("cleanup_known")||!generation.equals(proof.optString("generation"))
                ||hasUnreleased(context)||!displayAbsent(context,displayId,displayName))
            throw new IOException("后台清理凭据不属于当前租约");
        if(profileTarget()!=null){
            JSONObject response=proof.getJSONObject("broker_response");
            if(!Boolean.TRUE.equals(proof.get("broker_released"))||!Boolean.TRUE.equals(response.get("ok"))
                    ||!"RELEASED".equals(response.getString("state"))||!"close".equals(response.getString("operation"))
                    ||strictInt(response,"version")!=protocolVersion()
                    ||!generation.equals(response.getString("generation")))
                throw new IOException("profile reconciliation lacks the actual release response");
            ensureProfileCleanup(response);
        }
        if(publicOwnGroupScope!=null){
            JSONObject response=proof.getJSONObject("broker_response");
            if(!Boolean.TRUE.equals(proof.get("broker_released"))||!Boolean.TRUE.equals(response.get("ok"))
                    ||!"RELEASED".equals(response.getString("state"))||!"close".equals(response.getString("operation"))
                    ||strictInt(response,"version")!=protocolVersion()
                    ||!publicOwnGroupScope.sha256.equals(response.getString("display_scope_sha256")))
                throw new IOException("PUBLIC_SCOPE_RECONCILIATION_NOT_VERIFIED");
            retirePublicScope();
        }
        if(requiresWebHelperOwnership()){
            if("hepta.webhelper-retained-reconcile.v1".equals(proof.optString("schema"))){
                JSONObject response=proof.getJSONObject("broker_response");
                webHelperCleanupEvidence=org.trillionnium.hepta.background.WebHelperWindowProof.retainedCleanup(response,generation,
                        response.getString("request_id"),displayId,webHelperUid(),proof.getLong("started_elapsed_ms"),proof.getLong("deadline_elapsed_ms"));
                if(!displayAbsent(context,displayId,displayName))throw new IOException("WEB_HELPER_DISPLAY_ABSENCE_REQUIRED");
            }else ensureWebHelperCleanup(proof.getJSONObject("broker_response"));
        }
        retired=true;state="RELEASED";cleanupConfirmed=true;
    }
    synchronized JSONObject evidence(){
        try{JSONObject value=baseJournal().put("retired",retired).put("spawn_attempted",spawnAttempted)
                .put("bootstrap_dispatched",bootstrapDispatched).put("bootstrap_model_issued",false)
                .put("broker_process_exit_observed",brokerExitObserved)
                .put("broker_process_exit_code",brokerExitCode==null?JSONObject.NULL:brokerExitCode)
                .put("broker_output",brokerOutput==null?JSONObject.NULL:brokerOutput.evidence())
                .put("app_display_readback",appDisplayReadback==null?JSONObject.NULL:new JSONObject(appDisplayReadback.toString()))
                .put("last_broker_response",lastResponse==null?JSONObject.NULL:new JSONObject(lastResponse.toString()));
            if(personalNotesCleanupEvidence!=null)value.put("personal_notes_cleanup",new JSONObject(personalNotesCleanupEvidence.toString()));
            if(webHelperCleanupEvidence!=null)value.put("web_helper_cleanup",new JSONObject(webHelperCleanupEvidence.toString()));
            // BEGIN 195 PUBLICATION POLICY REFRESH
            String policyTrace=observationPublicationPolicyTrace;
            if(policyTrace!=null)value.put("observation_publication_policy_readback",new JSONObject(policyTrace));
            // END 195 PUBLICATION POLICY REFRESH
            CalendarDateRpcTrace calendarTrace=calendarDateRpcTrace;
            if(calendarTrace!=null)value.put("calendar_date_client_transport",calendarTrace.evidence());
            // Keep the exact existing Selection observation/wire schema. New
            // route audit belongs to this real session, never to screen data.
            if(selection.taskTarget!=null)value.put("execution_target",new JSONObject(selection.taskTarget.evidence()));
            return value;
        }
        catch(Exception failure){throw new IllegalStateException("后台会话凭据编码失败",failure);}
    }
    private JSONObject baseJournal()throws Exception{JSONObject value=new JSONObject().put("schema",SCHEMA).put("task_id",taskId)
            .put("app_uid",android.os.Process.myUid()).put("owner_sha256",ownerSha256)
            .put("generation",generation).put("socket",socketName).put("display_name",displayName)
            .put("display_id",displayId).put("state",state).put("created_elapsed_ms",createdElapsed).put("expires_elapsed_ms",expiresElapsed)
            .put("boot_count",bootCount).put("selection",selection.json())
            // This durable pre-spawn ceiling covers every later permitted Xiaomi launch.
            .put("owned_task_retirement_required",publicOwnGroupScope!=null||profileTarget()!=null||selection.allowedPackages.contains("com.xiaomi.shop")||requiresWebHelperOwnership());
        if(publicOwnGroupScope!=null)value.put("public_own_group_scope_wire",publicOwnGroupScope.wire())
                .put("public_own_group_scope_sha256",publicOwnGroupScope.sha256).put("public_own_group_experimental",true)
                .put("public_scope_serialization_grants_authority",false);
        if(requiresPersonalNotesRetirement())value.put("personal_notes_retirement_required",true);
        if(requiresWebHelperOwnership())value.put("web_helper_task_retirement_required",true);
        if(profileTarget()!=null)value.put("profile_target_wire",profileTarget().wire()).put("profile_target_sha256",profileTarget().sha256)
                .put("profile_isolation_required",true).put("profile_launch_attempted",profileLaunchAttempted);
        if(profileCleanupEvidence!=null)value.put("profile_cleanup",new JSONObject(profileCleanupEvidence.toString()));
        if(retainedCleanup!=null)retainedCleanup.addJournalFields(value);
        return value;
    }

    /** Worker only. The durable lease precedes su and the first create request. */
    void start(HeptaAccessibilityService.Cancellation cancellation)throws Exception{
        startInternal(cancellation,null,Long.MAX_VALUE);
    }
    void startWithPermissionInitialization(HeptaAccessibilityService.Cancellation cancellation,InitializationHandler handler,long originalDeadline)throws Exception{
        if(handler==null||profileTarget()==null||!ProfileTarget.CTRIP.equals(profileTarget().packageName))
            throw new IllegalArgumentException("隔离用户携程初始化绑定缺失");
        startInternal(cancellation,handler,originalDeadline);
    }
    private void startInternal(HeptaAccessibilityService.Cancellation cancellation,InitializationHandler handler,long originalDeadline)throws Exception{
        LocalProbeApplication.requirePermissionPreparationIdle(context);
        if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())throw new IllegalStateException("后台创建不得阻塞主线程");
        if(publicOwnGroupScope==null)requireUnlocked();else requireNoPositiveAppCredential();
        filesRoot.unchanged(context);
        if(profileTarget()!=null)ProfileCatalogueClient.requireCurrent(context,profileTarget());
        if(retainedCleanup!=null)retainedCleanup.persist(context,filesRoot);
        MobiMindPrivateFiles.writeNew(journal,baseJournal().toString().getBytes(StandardCharsets.UTF_8));
        if(cancellation.isCancelled())throw new IllegalStateException("任务已停止，后台空间未启动");
        File apk=new File(context.getApplicationInfo().sourceDir).getCanonicalFile();
        if(!apk.isFile()||!apk.isAbsolute())throw new IOException("已安装 APK 路径不可用");
        String packages=join(selection.allowedPackages);
        String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / "+BROKER
                +" --socket "+quote(socketName)+" --owner-uid "+android.os.Process.myUid()
                +" --generation "+quote(generation)+" --allowed-packages "+quote(packages)
                +(profileTarget()==null?"":" --profile-target "+quote(profileTarget().wire()))
                +(publicOwnGroupScope==null?"":" --public-own-group-scope "+quote(publicOwnGroupScope.wire()))
                +(retainedCleanup==null?"":" --retained-cleanup-token-sha256 "+quote(retainedCleanup.tokenSha256))
                +" --ttl-ms "+TTL_MS+" --expires-elapsed-ms "+expiresElapsed;
        File taskRoot=MobiMindPrivateFiles.directory(new File(filesRoot.path,"control-tasks"),false);
        File taskDirectory=MobiMindPrivateFiles.directory(new File(taskRoot,taskId),false);
        LocalProbeApplication.requirePermissionPreparationIdle(context);
        brokerProcess=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();
        spawnAttempted=true;
        brokerOutput=new BrokerOutput(brokerProcess,taskDirectory,taskId,generation,command);
        brokerOutputThread=new Thread(brokerOutput,"hepta-background-broker-output");
        brokerOutputThread.setDaemon(true);brokerOutputThread.start();
        long connectDeadline=Math.min(expiresElapsed,SystemClock.elapsedRealtime()+4500);
        Exception connectionFailure=null;
        while(SystemClock.elapsedRealtime()<connectDeadline){
            if(cancellation.isCancelled())throw new IllegalStateException("任务已停止，正在释放后台空间");
            try{JSONObject response=call("create",null,3000);accept(response,true);connectionFailure=null;break;}
            catch(ConnectionUnavailable error){connectionFailure=error;SystemClock.sleep(80);}
        }
        if(connectionFailure!=null||!"ACTIVE".equals(state))throw new IOException("手机后台执行服务未就绪；请确认本机已允许 Hepta 的 su 请求",connectionFailure);
        requireActive();saveJournal();
        if(cancellation.isCancelled())throw new IllegalStateException("任务已停止，正在释放后台空间");
        if(profileTarget()!=null){profileLaunchAttempted=true;saveJournal();}
        JSONObject launch;
        if(handler==null)launch=call("launch",selection.initialPackage,4000);
        else{
            if(cancellation.isCancelled())throw new IOException("权限初始化任务已停止");
            long deadline=Math.min(expiresElapsed,boundedActionDeadline(originalDeadline,9000));
            JSONObject request=request("prepare",selection.initialPackage,deadline);
            if(publicOwnGroupScope!=null&&selection.controllerUi!=null)
                request.put("controller_ui_locator",selection.controllerUi.wire());
            launch=exchangeForSession(request,9500,cancellation);
        }
        bootstrapDispatched=launch.optBoolean("dispatched",false);
        accept(launch,true);requireActive();saveJournal();
        if(handler!=null){
            requireControllerUiObservation(launch);
            if(!launch.getBoolean("profile_permission_preparing"))throw new IOException("后台未进入权限初始化阶段");
            permissionPreparing=true;handler.prepare(this,Math.min(originalDeadline,expiresElapsed),cancellation);
            if(permissionPreparing)throw new IOException("权限准备未确认完成");
            requireActive();saveJournal();
        }
    }
    private void requireControllerUiObservation(JSONObject response)throws Exception{
        if(publicOwnGroupScope==null||selection.controllerUi==null)return;
        requireControllerUiObservation(response,selection.controllerUi,generation,publicOwnGroupScope,displayId,createdElapsed);
    }
    static void requireControllerUiObservation(JSONObject response,
            org.trillionnium.hepta.background.PublicPermissionControllerUi.Locator source,String generation,
            PublicOwnGroupPolicy.Scope publicOwnGroupScope,int displayId,long createdElapsed)throws Exception{
        if(source==null||publicOwnGroupScope==null)throw new IOException("CONTROLLER_UI_OBSERVATION_UNBOUND");
        JSONObject proof=response.getJSONObject("permission_controller_ui");
        requireProfileFields(proof,"schema","generation","scope_sha256","locator_sha256","owner_uid","owner_pid",
                "task_id","display_id","owned_display_id","component","actual_task_token_retained","observed_elapsed_ms",
                "serialized_locator_grants_authority","physical_input_authorized","observation_valid");
        if(!"hepta.permission-controller-ui-observation.v1".equals(proof.getString("schema"))
                ||!generation.equals(proof.getString("generation"))||!publicOwnGroupScope.sha256.equals(proof.getString("scope_sha256"))
                ||!HeptaAccessibilityService.sha(source.wire().getBytes(StandardCharsets.UTF_8)).equals(proof.getString("locator_sha256"))||strictInt(proof,"owner_uid")!=source.uid
                ||strictInt(proof,"owner_pid")!=source.pid||strictInt(proof,"task_id")!=source.task
                ||strictInt(proof,"display_id")!=source.display||strictInt(proof,"owned_display_id")!=displayId
                ||!source.component.equals(proof.getString("component"))
                ||!Boolean.TRUE.equals(proof.get("actual_task_token_retained"))
                ||!Boolean.TRUE.equals(proof.get("observation_valid"))
                ||!Boolean.FALSE.equals(proof.get("serialized_locator_grants_authority"))
                ||!Boolean.FALSE.equals(proof.get("physical_input_authorized"))
                ||strictLong(proof,"observed_elapsed_ms")<createdElapsed||strictLong(proof,"observed_elapsed_ms")>SystemClock.elapsedRealtime())
            throw new IOException("CONTROLLER_UI_OBSERVATION_UNBOUND");
    }
    /** Read-only verification after the original authenticated RootRpcReply.
     * This does not create a runtime capability, VisibleOwner or OwnerChoice. */
    static JSONObject requireControllerRuntimeObservation(JSONObject response,
            org.trillionnium.hepta.background.PublicPermissionControllerUi.Locator source,String generation,
            PublicOwnGroupPolicy.Scope publicOwnGroupScope,int displayId,long createdElapsed,
            String preparationId,long preparationDeadline)throws Exception{
        if(source==null||publicOwnGroupScope==null||preparationId==null)
            throw new IOException("CONTROLLER_RUNTIME_OBSERVATION_UNBOUND");
        JSONObject proof=response.getJSONObject("permission_controller_ui");
        requireProfileFields(proof,"schema","generation","scope_sha256","locator_sha256","owner_uid","owner_pid",
                "task_id","display_id","owned_display_id","component","actual_task_token_retained","observed_elapsed_ms",
                "serialized_locator_grants_authority","physical_input_authorized","observation_valid",
                "start_visible_observed_elapsed_ms","handoff_elapsed_ms","preparation_id","preparation_deadline_elapsed_ms",
                "controller_runtime_handoff","start_visibility_required","runtime_visibility_required",
                "controller_currently_visible","handoff_one_use","user_permission_choice_authorized","serialized_evidence_is_authority");
        long visibleAt=strictLong(proof,"start_visible_observed_elapsed_ms"),handoffAt=strictLong(proof,"handoff_elapsed_ms"),
                observed=strictLong(proof,"observed_elapsed_ms"),now=SystemClock.elapsedRealtime();
        if(!"hepta.permission-controller-runtime-observation.v1".equals(proof.getString("schema"))
                ||!generation.equals(proof.getString("generation"))||!publicOwnGroupScope.sha256.equals(proof.getString("scope_sha256"))
                ||!HeptaAccessibilityService.sha(source.wire().getBytes(StandardCharsets.UTF_8)).equals(proof.getString("locator_sha256"))
                ||strictInt(proof,"owner_uid")!=source.uid||strictInt(proof,"owner_pid")!=source.pid
                ||strictInt(proof,"task_id")!=source.task||strictInt(proof,"display_id")!=source.display
                ||strictInt(proof,"owned_display_id")!=displayId||!source.component.equals(proof.getString("component"))
                ||!preparationId.equals(proof.getString("preparation_id"))||strictLong(proof,"preparation_deadline_elapsed_ms")!=preparationDeadline
                ||!org.trillionnium.hepta.background.GeneralAppPermissionRequest.RUNTIME_HANDOFF.equals(proof.getString("controller_runtime_handoff"))
                ||!Boolean.TRUE.equals(proof.get("actual_task_token_retained"))||!Boolean.TRUE.equals(proof.get("observation_valid"))
                ||!Boolean.TRUE.equals(proof.get("start_visibility_required"))||!Boolean.TRUE.equals(proof.get("handoff_one_use"))
                ||!Boolean.FALSE.equals(proof.get("runtime_visibility_required"))||!Boolean.FALSE.equals(proof.get("user_permission_choice_authorized"))
                ||!Boolean.FALSE.equals(proof.get("serialized_locator_grants_authority"))||!Boolean.FALSE.equals(proof.get("serialized_evidence_is_authority"))
                ||!Boolean.FALSE.equals(proof.get("physical_input_authorized"))
                ||!(proof.get("controller_currently_visible") instanceof Boolean)
                ||visibleAt<createdElapsed||visibleAt<source.captured||visibleAt-source.captured>15000
                ||handoffAt<visibleAt||handoffAt-source.captured>15000
                ||observed<handoffAt||observed>=preparationDeadline||observed>now||now>=preparationDeadline)
            throw new IOException("CONTROLLER_RUNTIME_OBSERVATION_UNBOUND");
        return new JSONObject(proof.toString());
    }
    /** Separate target-unbound runtime domain; the old 15-second reader is unchanged. */
    static JSONObject requirePreselectedControllerRuntimeObservation(JSONObject response,
            GeneralAppOwnerPreselection actual,GeneralAppResource resource,String preparationId,long preparationDeadline)throws Exception{
        if(actual==null||resource==null||resource.owner!=actual.run)
            throw new IOException("OWNER_PRESELECTION_RUNTIME_ORIGINAL_OWNER");
        return actual.requireRuntime(response.getJSONObject("permission_controller_ui"),resource,preparationId,preparationDeadline);
    }
    /** No model-issued action can change the immutable package/display binding. */
    JSONObject action(String operation,String pkg,HeptaAccessibilityService.Cancellation cancellation)throws Exception{
        return action(operation,pkg,cancellation,Long.MAX_VALUE);
    }
    JSONObject action(String operation,String pkg,HeptaAccessibilityService.Cancellation cancellation,long actionDeadline)throws Exception{
        if(!"launch".equals(operation)&&!"back".equals(operation))throw new IllegalArgumentException("后台工具未授权");
        requireActive();if(cancellation.isCancelled())throw new IllegalStateException("任务已停止");
        if(pkg!=null&&!allows(pkg))throw new IllegalArgumentException("目标应用未在本次后台范围内");
        long deadline=boundedActionDeadline(actionDeadline,4000);
        JSONObject request=request(operation,pkg,deadline);
        JSONObject response=exchangeForSession(request,4500,cancellation);accept(response,true);requireActive();return response;
    }
    JSONObject fixedIntent(org.trillionnium.hepta.background.FixedIntentTarget target,String payload,String attemptId,HeptaAccessibilityService.Cancellation cancellation)throws Exception{
        return fixedIntent(target,payload,attemptId,cancellation,Long.MAX_VALUE);
    }
    JSONObject fixedIntent(org.trillionnium.hepta.background.FixedIntentTarget target,String payload,String attemptId,HeptaAccessibilityService.Cancellation cancellation,long actionDeadline)throws Exception{
        return fixedIntent(target,payload,null,attemptId,cancellation,actionDeadline);
    }
    JSONObject fixedIntent(org.trillionnium.hepta.background.FixedIntentTarget target,String payload,String notesTitle,String attemptId,HeptaAccessibilityService.Cancellation cancellation,long actionDeadline)throws Exception{
        if(profileTarget()!=null)throw new IllegalStateException("profile mode does not grant fixed-intent tools");
        if(target==null||!org.trillionnium.hepta.background.FixedIntentTools.isTool(target.action))throw new IllegalArgumentException("fixed background tool required");
        org.trillionnium.hepta.background.FixedIntentTools.forAction(target.action).validatePayload(payload);
        org.trillionnium.hepta.background.FixedIntentTools.validateNotesTitle(target.action,notesTitle);
        if(attemptId==null||!attemptId.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("durable attempt binding required");
        requireActive();if(cancellation.isCancelled())throw new IllegalStateException("任务已停止");
        if(!allows(target.packageName))throw new IllegalArgumentException("固定工具目标不在后台范围");
        long deadline=boundedActionDeadline(actionDeadline,4000);
        JSONObject request=request(target.action,target.packageName,deadline)
                .put("target_uid",target.uid).put("payload",payload).put("attempt_id",attemptId);
        if(notesTitle!=null)request.put("notes_title",notesTitle);
        JSONObject response=exchangeForSession(request,4500,cancellation);
        accept(response,true);requireActive();
        if(!target.action.equals(response.getString("operation"))||!response.getBoolean("dispatched"))throw new IOException("固定工具回执未确认派发");
        JSONObject proof=response.getJSONObject("fixed_intent"),installed=proof.getJSONObject("target");
        if(!(notesTitle==null?"hepta.background-fixed-intent.v1":org.trillionnium.hepta.background.FixedIntentTools.NAMED_BACKGROUND_SCHEMA).equals(proof.getString("schema"))||!request.getString("request_id").equals(proof.getString("request_id"))
                ||!generation.equals(proof.getString("generation"))||displayId()!=strictInt(proof,"display_id")
                ||!target.action.equals(proof.getString("action"))||!attemptId.equals(proof.getString("attempt_id"))
                ||!org.trillionnium.hepta.background.FixedIntentTarget.payloadSha256(payload).equals(proof.getString("payload_sha256"))
                ||strictInt(installed,"target_uid")!=target.uid||!target.packageName.equals(installed.getString("package"))
                ||!(target.packageName+"/"+target.className).equals(installed.getString("component"))
                ||!target.action.equals(installed.getString("action"))||!target.appLabel.equals(installed.getString("app_label"))
                ||!(target.permission==null?JSONObject.NULL.equals(installed.get("required_permission")):target.permission.equals(installed.get("required_permission")))
                ||!installed.getBoolean("exported")||!installed.getBoolean("activity_enabled")||!installed.getBoolean("application_enabled")
                ||!installed.getBoolean("declared_intent_filter_matched")||!installed.getBoolean("ordinary_caller_permission_checked")
                ||strictInt(proof,"ordinary_caller_uid")!=android.os.Process.myUid()||!proof.getBoolean("attempt_consumed"))
            throw new IOException("固定工具回执与本次动作/目标不匹配");
        requireFixedNotesTitleReceipt(proof,notesTitle);
        String mime=org.trillionnium.hepta.background.FixedIntentTools.forAction(target.action).mimeType;
        if(!(mime==null?JSONObject.NULL.equals(proof.get("resolved_type")):mime.equals(proof.get("resolved_type"))))
            throw new IOException("固定工具回执 MIME 不匹配");
        return response;
    }
    private static void requireFixedNotesTitleReceipt(JSONObject proof,String title)throws Exception{
        if(title==null){
            if(proof.has("notes_title_sha256")||proof.has("notes_title_extra_name"))
                throw new IOException("UNREQUESTED_NOTES_TITLE_RECEIPT");
        }else if(!org.trillionnium.hepta.background.FixedIntentTools.NOTES_TITLE_EXTRA.equals(proof.get("notes_title_extra_name"))
                ||!org.trillionnium.hepta.background.FixedIntentTarget.payloadSha256(title).equals(proof.get("notes_title_sha256")))
            throw new IOException("NOTES_TITLE_RECEIPT_CHANGED");
    }
    org.trillionnium.hepta.background.ProfileNotesTarget inspectProfileNotes()throws Exception{
        org.trillionnium.hepta.background.ProfileNotesTarget.requireTarget(profileTarget());
        requireActive();if(publicOwnGroupScope==null)throw new IOException("PROFILE_NOTES_PUBLIC_SCOPE_REQUIRED");
        HeptaAccessibilityService.Cancellation cancel=new HeptaAccessibilityService.Cancellation(){
            public boolean isCancelled(){return retired||SystemClock.elapsedRealtime()>=expiresElapsed;}
        };
        long deadline=Math.min(expiresElapsed,boundedActionDeadline(expiresElapsed,4000));
        JSONObject request=request("profile_notes_target",profileTarget().packageName,deadline);
        JSONObject response=exchangeForSession(request,4500,cancel);accept(response,true);requireActive();
        if(response.getBoolean("dispatched"))throw new IOException("PROFILE_NOTES_METADATA_HAS_EFFECT");
        return org.trillionnium.hepta.background.ProfileNotesTarget.fromWire(response.getString("profile_notes_component_wire"),profileTarget());
    }
    /** Requires the actual fresh proof obtained by ActionWork immediately before its effect. */
    JSONObject managedNotesIntent(org.trillionnium.hepta.background.FixedIntentTarget target,String payload,String attemptId,
            WindowOwnership current,HeptaAccessibilityService.Cancellation cancel,long actionDeadline)throws Exception{
        return managedNotesIntent(target,payload,null,attemptId,current,cancel,actionDeadline);
    }
    JSONObject managedNotesIntent(org.trillionnium.hepta.background.FixedIntentTarget target,String payload,String notesTitle,String attemptId,
            WindowOwnership current,HeptaAccessibilityService.Cancellation cancel,long actionDeadline)throws Exception{
        if(target==null||target.profileNotes==null||!target.profileNotes.target.same(profileTarget())||publicOwnGroupScope==null
                ||!"notes.create".equals(target.action)||attemptId==null||!attemptId.matches("[0-9a-f]{64}"))
            throw new IOException("PROFILE_NOTES_TYPED_ATTEMPT_REQUIRED");
        org.trillionnium.hepta.background.FixedIntentTools.forAction("notes.create").validatePayload(payload);
        org.trillionnium.hepta.background.FixedIntentTools.validateNotesTitle("notes.create",notesTitle);
        if(current==null)throw new IOException("PROFILE_NOTES_FRESH_OWNED_WINDOW_REQUIRED");
        requireProfileWindow(current,current.windowId,current.taskId,SystemClock.elapsedRealtime());
        if(cancel==null||cancel.isCancelled())throw new IOException("PROFILE_NOTES_ATTEMPT_RETIRED");
        long deadline=Math.min(expiresElapsed,boundedActionDeadline(actionDeadline,4000));
        JSONObject request=request("profile_notes_create",target.packageName,deadline)
                .put("window_id",current.windowId).put("task_id",current.taskId).put("target_uid",target.uid)
                .put("payload",payload).put("attempt_id",attemptId).put("notes_component_sha256",target.profileNotes.sha256);
        if(notesTitle!=null)request.put("notes_title",notesTitle);
        JSONObject response=exchangeForSession(request,4500,cancel);accept(response,true);requireActive();
        if(!response.getBoolean("dispatched")||!"profile_notes_create".equals(response.getString("operation")))
            throw new IOException("PROFILE_NOTES_DISPATCH_NOT_CONFIRMED");
        JSONObject proof=response.getJSONObject("fixed_intent"),actual=proof.getJSONObject("target"),same=proof.getJSONObject("same_leaf");
        WindowOwnership before=WindowOwnership.fromWire(proof.getString("owned_window_before_wire"),profileTarget());
        if(!NativeAppEvidence.sameProfileOwner(current,before)||before.windowId!=current.windowId
                ||!(notesTitle==null?"hepta.profile-notes-fixed-intent.v1":org.trillionnium.hepta.background.FixedIntentTools.NAMED_PROFILE_SCHEMA).equals(proof.getString("schema"))
                ||!request.getString("request_id").equals(proof.getString("request_id"))||!generation.equals(proof.getString("generation"))
                ||strictInt(proof,"display_id")!=displayId||!"notes.create".equals(proof.getString("action"))
                ||!attemptId.equals(proof.getString("attempt_id"))||!org.trillionnium.hepta.background.FixedIntentTarget.payloadSha256(payload).equals(proof.getString("payload_sha256"))
                ||!"text/plain".equals(proof.getString("resolved_type"))||!Boolean.TRUE.equals(proof.get("attempt_consumed"))
                ||!Boolean.FALSE.equals(proof.get("saved_note_verified")))throw new IOException("PROFILE_NOTES_ORIGINAL_ATTEMPT_CHANGED");
        requireFixedNotesTitleReceipt(proof,notesTitle);
        requireProfileFields(actual,"source","action","package","component","target_uid","app_label","exported","activity_enabled",
                "application_enabled","declared_intent_filter_matched","required_permission","ordinary_caller_permission_checked","profile_notes_component","privileged_target_user_readback");
        if(!"installed_target_user_package_manager".equals(actual.getString("source"))||!"notes.create".equals(actual.getString("action"))
                ||!target.packageName.equals(actual.getString("package"))||!(target.packageName+"/"+target.className).equals(actual.getString("component"))
                ||strictInt(actual,"target_uid")!=target.uid||!target.appLabel.equals(actual.getString("app_label"))
                ||!JSONObject.NULL.equals(actual.get("required_permission"))||!Boolean.FALSE.equals(actual.get("ordinary_caller_permission_checked"))
                ||!Boolean.TRUE.equals(actual.get("privileged_target_user_readback"))
                ||!target.profileNotes.sha256.equals(actual.getJSONObject("profile_notes_component").getString("component_sha256")))
            throw new IOException("PROFILE_NOTES_COMPONENT_RECEIPT_CHANGED");
        for(String key:new String[]{"exported","activity_enabled","application_enabled","declared_intent_filter_matched"})
            if(!Boolean.TRUE.equals(actual.get(key)))throw new IOException("PROFILE_NOTES_COMPONENT_REFUSED");
        if(!"hepta.profile-notes-same-leaf.v1".equals(same.getString("schema"))||!generation.equals(same.getString("generation"))
                ||!profileTarget().sha256.equals(same.getString("target_identity_sha256"))||!target.profileNotes.sha256.equals(same.getString("component_sha256"))
                ||!attemptId.equals(same.getString("attempt_id"))||strictInt(same,"display_id")!=displayId
                ||strictInt(same,"task_id")!=current.taskId||strictInt(same,"parent_task_id")!=current.parentTaskId
                ||!current.taskTokenId.equals(same.getString("task_token_id"))||strictInt(same,"target_uid")!=target.uid
                ||strictInt(same,"user_id")!=10||strictLong(same,"user_serial")!=10
                ||strictLong(same,"original_deadline_elapsed_ms")!=deadline||strictInt(same,"framework_result")!=0
                ||!Boolean.TRUE.equals(same.get("claimed"))||!Boolean.TRUE.equals(same.get("api_returned"))
                ||!Boolean.TRUE.equals(same.get("same_original_leaf_confirmed"))
                ||!Boolean.TRUE.equals(same.get("retained_root_and_cookie_options_bound"))||!Boolean.FALSE.equals(same.get("serialized_task_id_is_authority"))
                ||!Boolean.FALSE.equals(same.get("new_leaf_allowed"))||!Boolean.FALSE.equals(same.get("saved_note_verified")))
            throw new IOException("PROFILE_NOTES_ORIGINAL_LEAF_UNCONFIRMED");
        return response;
    }
    void verifyRemote()throws Exception{requireActive();accept(call(publicOwnGroupScope!=null&&permissionPreparing?"prepare_state":"state",null,1800),true);requireActive();}
    void requireActive(){
        if(publicOwnGroupScope==null){requireLegacyActive();return;}
        if(retired||!"ACTIVE".equals(state)||displayId<=Display.DEFAULT_DISPLAY)
            throw new IllegalStateException("后台空间已退休或未完成创建；不会使用主屏幕");
        if(SystemClock.elapsedRealtime()>=expiresElapsed)throw new IllegalStateException("后台会话已到期");
        if(publicOwnGroupScope==null)requireUnlocked();
        try{
            if(publicOwnGroupScope!=null){
                requireNoPositiveAppCredential();
                if(android.os.Looper.myLooper()!=android.os.Looper.getMainLooper()
                        &&publicScopeLease.refreshRequired(publicScopeOwner,SystemClock.elapsedRealtime()))
                    refreshPublicPolicy(null,expiresElapsed,false);
            }
            appDisplayReadback=readAppDisplay(lastResponse,displayId);
            if(retired||!"ACTIVE".equals(state))throw new IOException("PUBLIC_SCOPE_RETIRED_DURING_APP_READ");
        }catch(Exception failure){
            if(publicOwnGroupScope!=null)retirePublicScope();
            throw new IllegalStateException("后台屏幕策略读回不一致："+HeptaAccessibilityService.message(failure),failure);
        }
    }
    /** Original legacy lock and monitor boundaries are preserved exactly. */
    private synchronized void requireLegacyActive(){
        if(retired||!"ACTIVE".equals(state)||displayId<=Display.DEFAULT_DISPLAY)
            throw new IllegalStateException("后台空间已退休或未完成创建；不会使用主屏幕");
        if(SystemClock.elapsedRealtime()>=expiresElapsed)throw new IllegalStateException("后台会话已到期");
        requireUnlocked();
        try{appDisplayReadback=readAppDisplay(lastResponse,displayId);}
        catch(Exception failure){throw new IllegalStateException("后台屏幕策略读回不一致："+HeptaAccessibilityService.message(failure),failure);}
    }
    /** A main-thread watcher may schedule a worker from the same live object.
     * This check has no authority to read nodes, dispatch an input or renew proof. */
    void requireAdmissionActive(){
        if(publicOwnGroupScope==null){requireActive();return;}
        if(retired||!"ACTIVE".equals(state)||displayId<=1)throw new IllegalStateException("后台显示作用域未激活或已退休");
        try{publicScopeLease.requireAdmission(publicScopeOwner,SystemClock.elapsedRealtime());
            requireNoPositiveAppCredential();readPublicDisplay(displayId);
        }catch(Exception unavailable){retirePublicScope();throw new IllegalStateException("后台显示准入已失效",unavailable);}
    }
    /** Worker-only, forced actual root RPC immediately before an input enters.
     * The original action/permission deadline and cancellation are preserved. */
    void requirePolicyBeforeEffect(HeptaAccessibilityService.Cancellation cancel,long originalDeadline){
        if(publicOwnGroupScope==null)return;
        if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())throw new IllegalStateException("实验显示输入必须由已有worker派发");
        try{refreshPublicPolicy(cancel,originalDeadline,true);requireActive();}
        catch(Exception unavailable){retirePublicScope();throw new IllegalStateException("派发前后台显示策略不可验证",unavailable);}
    }
    // BEGIN 195 PUBLICATION POLICY REFRESH
    /** One actual authenticated read on the existing worker. This does not
     * renew the lease, change image provenance or authorize publication. */
    void refreshPolicyForObservationPublication(String observationRequestId,
            HeptaAccessibilityService.Cancellation cancel,long originalDeadline){
        if(publicOwnGroupScope==null)return;
        final long began=SystemClock.elapsedRealtime();
        final PublicOwnGroupPolicy.Readback before=publicScopeReadback;
        String outcome="refused",failureClass=null;
        try{
            if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())
                throw new IllegalStateException("PUBLIC_SCOPE_PUBLICATION_WORKER_REQUIRED");
            if(observationRequestId==null||!observationRequestId.matches("[0-9a-f]{32}")||cancel==null
                    ||cancel.isCancelled()||began>=originalDeadline||originalDeadline>expiresElapsed)
                throw new IllegalStateException("PUBLIC_SCOPE_PUBLICATION_REQUEST_RETIRED");
            requireNoPositiveAppCredential();
            synchronized(publicScopeIo){
                // The existing root-peer registration, same-lifetime identity,
                // request replay and public Display cross-checks are unchanged.
                refreshPublicPolicy(cancel,originalDeadline,true);
                long now=SystemClock.elapsedRealtime();
                PublicOwnGroupPolicy.Readback current=publicScopeReadback;
                if(cancel.isCancelled()||now>=originalDeadline||retired||!"ACTIVE".equals(state)
                        ||current==null||current==before||current.observedStartedElapsedMs<began)
                    throw new IllegalStateException("PUBLIC_SCOPE_PUBLICATION_REQUEST_CHANGED");
                // Unlike requireActive(), this edge cannot schedule a second,
                // less tightly bounded refresh. It consumes this actual reply.
                appDisplayReadback=readAppDisplay(lastResponse,displayId);
                if(cancel.isCancelled()||SystemClock.elapsedRealtime()>=originalDeadline
                        ||retired||!"ACTIVE".equals(state))
                    throw new IllegalStateException("PUBLIC_SCOPE_PUBLICATION_REQUEST_CHANGED");
            }
            outcome="authenticated_readback_refreshed";
        }catch(Exception unavailable){
            failureClass=unavailable.getClass().getName();
            retirePublicScope();
            throw new IllegalStateException("观察发布前后台显示策略不可验证："+HeptaAccessibilityService.message(unavailable),unavailable);
        }finally{
            recordObservationPublicationPolicy(observationRequestId,originalDeadline,began,
                    before,publicScopeReadback,outcome,failureClass);
        }
    }
    /** One bounded, pure-value diagnostic survives ordinary cleanup. Neither
     * the copied proof facts nor this JSON is read by any admission path. */
    private void recordObservationPublicationPolicy(String observationRequestId,long deadline,long began,
            PublicOwnGroupPolicy.Readback before,PublicOwnGroupPolicy.Readback after,String outcome,String failureClass){
        try{
            long ended=SystemClock.elapsedRealtime();
            JSONObject value=new JSONObject().put("schema","hepta.observation-publication-policy-readback.v1")
                    .put("observation_request_id",observationRequestId).put("task_id",taskId)
                    .put("owner_sha256",ownerSha256).put("generation",generation).put("display_id",displayId)
                    .put("scope_sha256",publicOwnGroupScope.sha256).put("boot_count",bootCount)
                    .put("original_deadline_elapsed_ms",deadline).put("lease_expires_elapsed_ms",expiresElapsed)
                    .put("worker_started_elapsed_ms",began).put("worker_completed_elapsed_ms",ended)
                    .put("outcome",outcome).put("failure_class",failureClass==null?JSONObject.NULL:failureClass)
                    .put("before_readback",publicationPolicyFacts(before,began))
                    .put("after_readback",publicationPolicyFacts(after,ended))
                    .put("maximum_proof_age_ms",PublicOwnGroupPolicy.MAX_PROOF_AGE_MS)
                    .put("actual_display_policy_rpc_required",true).put("grants_publication",false)
                    .put("grants_action_authority",false).put("changes_deadline",false);
            String raw=value.toString();
            if(raw.getBytes(StandardCharsets.UTF_8).length<=4096)observationPublicationPolicyTrace=raw;
            else observationPublicationPolicyTrace=null;
        }catch(Exception ignored){observationPublicationPolicyTrace=null;}
    }
    private static Object publicationPolicyFacts(PublicOwnGroupPolicy.Readback proof,long now)throws Exception{
        if(proof==null)return JSONObject.NULL;
        return new JSONObject().put("request_id",proof.requestId).put("readback_sha256",proof.sha256)
                .put("scope_sha256",proof.scopeSha256).put("display_id",proof.display.displayId)
                .put("observed_started_elapsed_ms",proof.observedStartedElapsedMs)
                .put("observed_ended_elapsed_ms",proof.observedEndedElapsedMs)
                .put("observed_at_elapsed_ms",now).put("age_from_read_start_ms",now-proof.observedStartedElapsedMs)
                .put("serialization_grants_authority",false);
    }
    // END 195 PUBLICATION POLICY REFRESH
    private void refreshPublicPolicy(HeptaAccessibilityService.Cancellation cancellation,long originalDeadline,boolean force)throws Exception{
        synchronized(publicScopeIo){
            if(retired||!"ACTIVE".equals(state)||displayId<=1)throw new IOException("PUBLIC_SCOPE_RETIRED");
            if(!force&&!publicScopeLease.refreshRequired(publicScopeOwner,SystemClock.elapsedRealtime()))return;
            long deadline=Math.min(expiresElapsed,boundedActionDeadline(originalDeadline,1500));
            JSONObject request=request("display_policy",null,deadline);
            JSONObject response=exchangeForSession(request,1500,cancellation);accept(response,true);
        }
    }
    private void requireNoPositiveAppCredential(){
        KeyguardManager keyguard=(KeyguardManager)context.getSystemService(Context.KEYGUARD_SERVICE);
        if(keyguard==null||keyguard.isKeyguardSecure()||keyguard.isDeviceSecure()||keyguard.isDeviceLocked()
                ||readBootCount(context)!=bootCount)
            throw new IllegalStateException("实验显示仅允许当前无凭据设备及同一次启动");
        // Public false values are only a negative guard. Permission to create/use
        // the display comes solely from the actual root direct-Binder readback.
    }
    private void retirePublicScope(){
        retired=true;if(publicScopeLease!=null)publicScopeLease.retire(publicScopeOwner);
    }
    private PublicOwnGroupPolicy.AppDisplay readPublicDisplay(int id)throws Exception{
        long begin=SystemClock.elapsedRealtime();DisplayManager manager=(DisplayManager)context.getSystemService(Context.DISPLAY_SERVICE);
        Display display=manager==null?null:manager.getDisplay(id);
        if(display==null||display.getDisplayId()!=id||!displayName.equals(display.getName())||!display.isValid())
            throw new IOException("PUBLIC_SCOPE_APP_DISPLAY_UNAVAILABLE");
        return new PublicOwnGroupPolicy.AppDisplay(id,display.getName(),display.getFlags(),display.isValid(),begin,SystemClock.elapsedRealtime());
    }
    /** The ordinary app uses only public Display getters; hidden constants stay in the broker. */
    private JSONObject readAppDisplay(JSONObject response,int id)throws Exception{
        appDisplayReadback=null; // A failed current read must not retain a prior successful readback as current evidence.
        if(publicOwnGroupScope!=null){
            PublicOwnGroupPolicy.AppDisplay actual=readPublicDisplay(id);
            PublicOwnGroupPolicy.Readback proof=publicScopeLease.current(publicScopeOwner,SystemClock.elapsedRealtime(),actual);
            if(response==null||proof!=publicScopeReadback||!proof.requestId.equals(response.getString("request_id"))
                    ||!publicOwnGroupScope.sha256.equals(response.getString("display_scope_sha256")))
                throw new IOException("PUBLIC_SCOPE_NOT_CURRENT_AUTHENTICATED_RESPONSE");
            return new JSONObject().put("schema","hepta.public-own-group.app-readback.v1")
                    .put("source","ordinary_app_public_display_readback").put("task_id",taskId).put("generation",generation)
                    .put("app_uid",android.os.Process.myUid()).put("app_pid",android.os.Process.myPid()).put("boot_count",bootCount)
                    .put("display_id",actual.id).put("display_name",actual.name).put("flags",actual.flags).put("valid",true)
                    .put("scope_sha256",publicOwnGroupScope.sha256).put("broker_request_id",proof.requestId)
                    .put("broker_readback_sha256",proof.sha256).put("root_rpc_registered",true)
                    .put("observed_started_elapsed_ms",actual.begin).put("observed_ended_elapsed_ms",actual.end)
                    .put("serialization_grants_authority",false);
        }
        BrokerProtocol.DisplayPolicy policy=readBrokerPolicy(response,id);
        long started=SystemClock.elapsedRealtime();
        DisplayManager manager=(DisplayManager)context.getSystemService(Context.DISPLAY_SERVICE);
        Display display=manager==null?null:manager.getDisplay(id);
        if(display==null||display.getDisplayId()!=id||!displayName.equals(display.getName())||!display.isValid())
            throw new IOException("后台屏幕身份已变化；不会使用主屏幕");
        int actualFlags=display.getFlags();
        boolean matched=actualFlags==policy.flags&&(actualFlags&policy.requiredMask)==policy.requiredMask
                &&(actualFlags&policy.forbiddenMask)==0;
        JSONObject readback=new JSONObject().put("schema","hepta.background-app-display-readback.v1")
                .put("source","ordinary_app_public_display_readback").put("flags_source","android.view.Display.getFlags")
                .put("task_id",taskId).put("generation",generation).put("display_id",id).put("display_name",displayName)
                .put("app_uid",android.os.Process.myUid()).put("app_pid",android.os.Process.myPid()).put("boot_count",bootCount)
                .put("broker_request_id",response.getString("request_id")).put("flags",actualFlags).put("valid",true)
                .put("flags_match_broker",matched)
                .put("observed_started_elapsed_ms",started).put("observed_ended_elapsed_ms",SystemClock.elapsedRealtime());
        appDisplayReadback=readback; // Retain an actual mismatch for diagnosis; it cannot authorize an action.
        if(!matched)throw new IOException("应用与后台服务的屏幕 flags 读回不一致");
        return readback;
    }
    private BrokerProtocol.DisplayPolicy readBrokerPolicy(JSONObject response,int id)throws Exception{
        if(response==null||id<=0||!Boolean.TRUE.equals(response.get("ok"))||!"ACTIVE".equals(response.getString("state"))
                ||strictInt(response,"version")!=protocolVersion()||!isUuid(response.getString("request_id"))||!generation.equals(response.getString("generation"))
                ||!java.util.Arrays.asList("create","state","launch","back","window","web_window","notes.create","web.search",
                    "prepare","prepare_state","permission_window","prepare_done").contains(response.getString("operation"))
                ||strictLong(response,"expires_elapsed_ms")!=expiresElapsed
                ||id!=strictInt(response,"display_id")||!displayName.equals(response.getString("display_name")))
            throw new IOException("后台策略回执身份不匹配");
        JSONObject value=response.getJSONObject("display_policy_readback");
        if(!BrokerProtocol.DisplayPolicy.SCHEMA.equals(value.getString("schema"))
                ||!"broker_framework_readback".equals(value.getString("source"))
                ||!"android.view.Display".equals(value.getString("flag_namespace"))
                ||!"android.view.Display.getFlags".equals(value.getString("flags_source"))
                ||!"android.view.IWindowManager.getDisplayImePolicy".equals(value.getString("ime_source"))
                ||!"android.view.WindowManager.DISPLAY_IME_POLICY_HIDE".equals(value.getString("ime_hide_constant"))
                ||!generation.equals(value.getString("generation"))||id!=strictInt(value,"display_id")
                ||!displayName.equals(value.getString("display_name")))throw new IOException("后台策略读回来源或会话不匹配");
        long begin=strictLong(value,"observed_started_elapsed_ms"),end=strictLong(value,"observed_ended_elapsed_ms");
        if(begin<createdElapsed||end<begin||end>=expiresElapsed||end>SystemClock.elapsedRealtime())
            throw new IOException("后台策略读回时间越界");
        JSONObject constants=value.getJSONObject("flag_constants");
        if(constants.length()!=BrokerProtocol.DisplayPolicy.REQUIRED.size()+BrokerProtocol.DisplayPolicy.FORBIDDEN.size())
            throw new IOException("后台 Display 常量集合不完整");
        Map<String,Integer> mapped=new LinkedHashMap<String,Integer>();
        for(String name:BrokerProtocol.DisplayPolicy.REQUIRED)mapped.put(name,strictInt(constants,name));
        for(String name:BrokerProtocol.DisplayPolicy.FORBIDDEN)mapped.put(name,strictInt(constants,name));
        BrokerProtocol.DisplayPolicy checked=BrokerProtocol.DisplayPolicy.checked(strictInt(value,"flags"),mapped,
                strictInt(value,"ime_actual"),strictInt(value,"ime_hide_value"));
        if(checked.flags!=strictInt(response,"flags")||checked.requiredMask!=strictInt(value,"required_mask")
                ||checked.forbiddenMask!=strictInt(value,"forbidden_mask"))throw new IOException("后台策略掩码或 flags 不匹配");
        return checked;
    }
    private static long strictLong(JSONObject value,String key)throws Exception{
        Object number=value.get(key);
        if(!(number instanceof Integer)&&!(number instanceof Long))throw new IOException("后台策略数值类型错误："+key);
        return ((Number)number).longValue();
    }
    private static int strictInt(JSONObject value,String key)throws Exception{
        long number=strictLong(value,key);if(number<0||number>Integer.MAX_VALUE)throw new IOException("后台策略数值越界："+key);
        return (int)number;
    }
    private void requireUnlocked(){KeyguardManager keyguard=(KeyguardManager)context.getSystemService(Context.KEYGUARD_SERVICE);
        if(keyguard==null||keyguard.isKeyguardLocked())throw new IllegalStateException("手机已锁定或锁屏状态未知，后台任务停止");}
    private synchronized void accept(JSONObject response,boolean requireSuccess)throws Exception{
        String next=response.getString("state");int id=response.getInt("display_id");
        if(profileTarget()!=null){
            ProfileTarget actual=ProfileTarget.fromWire(response.getString("profile_target_wire"));
            if(!profileTarget().same(actual))throw new IOException("profile target readback changed");
            if("ACTIVE".equals(next)&&Boolean.TRUE.equals(response.get("ok"))
                    &&!Boolean.TRUE.equals(response.get("profile_current_identity_verified")))
                throw new IOException("profile live identity was not verified");
        }
        if(displayId>0&&id!=displayId)throw new IOException("后台屏幕标识发生变化");
        if("ACTIVE".equals(next)&&id<=0)throw new IOException("后台服务返回了主屏或无效屏幕");
        if("ACTIVE".equals(next)&&requiresWebHelperOwnership()&&id<=1)throw new IOException("WEB_HELPER_PHYSICAL_DISPLAY_FORBIDDEN");
        JSONObject readback="ACTIVE".equals(next)?readAppDisplay(response,id):null;
        state=next;if(id>0)displayId=id;lastResponse=new JSONObject(response.toString());
        if(readback!=null)appDisplayReadback=readback;
        if("RELEASED".equals(next)||"CLEANUP_UNKNOWN".equals(next)||"CLOSING".equals(next)){
            retired=true;if(publicOwnGroupScope!=null)retirePublicScope();
        }
        if(requireSuccess&&!response.getBoolean("ok"))throw new IOException("后台服务拒绝："+response.optString("error","operation_failed")
                +" "+response.optString("message",""));
    }
    private JSONObject call(String operation,String pkg,int budget)throws Exception{
        JSONObject request=request(operation,pkg,SystemClock.elapsedRealtime()+budget);
        return exchangeForSession(request,budget+500,null);
    }
    private JSONObject exchangeForSession(JSONObject request,int timeout,HeptaAccessibilityService.Cancellation cancel)throws Exception{
        if(brokerOutput!=null&&profileTarget()!=null&&"back".equals(request.opt("op")))
            brokerOutput.recordProfileBackRequest(request,displayId,profileTarget().fullUid);
        if(publicOwnGroupScope==null){
            if(!requiresWebHelperOwnership())return exchange(socketName,generation,request,timeout,cancel);
            RootRpcReply reply=exchangeWithPeer(socketName,generation,request,timeout,cancel);
            if(reply.peerUid!=0)throw new IOException("WEB_HELPER_ROOT_SOCKET_REQUIRED");
            return reply.response;
        }
        final boolean closing="close".equals(request.getString("op"));
        final HeptaAccessibilityService.Cancellation original=cancel;
        HeptaAccessibilityService.Cancellation bound=new HeptaAccessibilityService.Cancellation(){public boolean isCancelled(){
            return (!closing&&retired)||(original!=null&&original.isCancelled());
        }};
        try{
            RootRpcReply reply=exchangeWithPeer(socketName,generation,request,timeout,bound);
            JSONObject response=reply.response;
            if("ACTIVE".equals(response.getString("state"))&&Boolean.TRUE.equals(response.get("ok"))){
                if(closing||retired||strictLong(response,"expires_elapsed_ms")!=expiresElapsed
                        ||!Boolean.FALSE.equals(response.get("public_scope_admission_retired"))
                        ||!Boolean.FALSE.equals(response.get("public_scope_closing"))
                        ||!displayName.equals(response.getString("display_name")))throw new IOException("PUBLIC_SCOPE_RESPONSE_LEASE_INVALID");
                PublicOwnGroupPolicy.Readback proof=PublicOwnGroupPolicy.Readback.fromWire(response.getString("public_own_group_readback_wire"),publicOwnGroupScope);
                int id=strictInt(response,"display_id");
                if(proof.display.displayId!=id||proof.display.flags!=strictInt(response,"flags")||(displayId>0&&displayId!=id))
                    throw new IOException("PUBLIC_SCOPE_RESPONSE_DISPLAY_CHANGED");
                PublicOwnGroupPolicy.AppDisplay actual=readPublicDisplay(id);
                publicScopeLease.registerRootRpc(publicScopeOwner,proof,reply.peerUid,request.getString("request_id"),reply.began,
                        SystemClock.elapsedRealtime(),actual);
                publicScopeReadback=proof;
            }
            if(!closing&&!Boolean.TRUE.equals(response.get("ok")))retirePublicScope();
            return response;
        }catch(ConnectionUnavailable unavailable){
            // No socket connected and no request byte was sent. Only the original
            // bounded create/connect loop may retry this unambiguous condition.
            if(!"create".equals(request.getString("op"))||!"INITIAL".equals(state)||retired)retirePublicScope();
            throw unavailable;
        }catch(Exception failure){if(!closing)retirePublicScope();throw failure;}
    }
    private JSONObject exchangeCalendarForSession(JSONObject request,int timeout,HeptaAccessibilityService.Cancellation cancel,
            HeptaAccessibilityService.CalendarInputAttempt attempt,CalendarDateRpcTrace trace)throws Exception{
        if(publicOwnGroupScope==null||attempt==null||cancel==null||trace==null||!"calendar_date".equals(request.getString("op")))
            throw new IOException("CALENDAR_DATE_RPC_SCOPE");
        final boolean closing="close".equals(request.getString("op"));
        final HeptaAccessibilityService.Cancellation original=cancel;
        HeptaAccessibilityService.Cancellation bound=new HeptaAccessibilityService.Cancellation(){public boolean isCancelled(){
            return (!closing&&retired)||(original!=null&&original.isCancelled());
        }};
        try{
            RootRpcReply reply=exchangeCalendarWithPeer(socketName,generation,request,timeout,bound,this,attempt,original,trace);
            JSONObject response=reply.response;trace.response(response);
            if("ACTIVE".equals(response.getString("state"))&&Boolean.TRUE.equals(response.get("ok"))){
                if(closing||retired||strictLong(response,"expires_elapsed_ms")!=expiresElapsed
                        ||!Boolean.FALSE.equals(response.get("public_scope_admission_retired"))
                        ||!Boolean.FALSE.equals(response.get("public_scope_closing"))
                        ||!displayName.equals(response.getString("display_name")))throw new IOException("PUBLIC_SCOPE_RESPONSE_LEASE_INVALID");
                PublicOwnGroupPolicy.Readback proof=PublicOwnGroupPolicy.Readback.fromWire(response.getString("public_own_group_readback_wire"),publicOwnGroupScope);
                int id=strictInt(response,"display_id");
                if(proof.display.displayId!=id||proof.display.flags!=strictInt(response,"flags")||(displayId>0&&displayId!=id))
                    throw new IOException("PUBLIC_SCOPE_RESPONSE_DISPLAY_CHANGED");
                PublicOwnGroupPolicy.AppDisplay actual=readPublicDisplay(id);
                publicScopeLease.registerRootRpc(publicScopeOwner,proof,reply.peerUid,request.getString("request_id"),reply.began,
                        SystemClock.elapsedRealtime(),actual);
                publicScopeReadback=proof;
            }
            if(!closing&&!Boolean.TRUE.equals(response.get("ok")))retirePublicScope();
            return response;
        }catch(ConnectionUnavailable unavailable){
            // No socket connected and no request byte was sent. Only the original
            // bounded create/connect loop may retry this unambiguous condition.
            if(!"create".equals(request.getString("op"))||!"INITIAL".equals(state)||retired)retirePublicScope();
            throw unavailable;
        }catch(Exception failure){if(!closing)retirePublicScope();throw failure;}
    }

    private static RootRpcReply exchangeCalendarWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation,BackgroundSession source,
            HeptaAccessibilityService.CalendarInputAttempt attempt,HeptaAccessibilityService.Cancellation original,
            CalendarDateRpcTrace trace)throws Exception{
        long began=SystemClock.elapsedRealtime();
        boolean publicScope=BrokerProtocol.isPublicOwnGroupVersion(request.getInt("version"));
        if(!publicScope||source==null||attempt==null||original==null||trace==null||!"calendar_date".equals(request.getString("op")))
            throw new IOException("CALENDAR_DATE_RPC_SCOPE");
        byte[] bytes=request.toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length<1||bytes.length>REQUEST_LIMIT)throw new IOException("后台请求长度越界");
        // This is after the real publicScopeIo wait and before any new connect.
        if(cancellation.isCancelled()||SystemClock.elapsedRealtime()>=request.getLong("deadline_elapsed_ms"))
            throw new IOException("CALENDAR_DATE_RETIRED_BEFORE_CONNECT");
        try(LocalSocket socket=new LocalSocket()){
            try{socket.connect(new LocalSocketAddress(name,LocalSocketAddress.Namespace.ABSTRACT));}
            catch(IOException unavailable){throw new ConnectionUnavailable(unavailable);}
            trace.mark("socket_connected");
            // Android creates the socket FD during connect; setSoTimeout before it throws.
            socket.setSoTimeout(remainingActionTimeout(request,timeout,cancellation));
            Credentials peer=socket.getPeerCredentials();
            if(peer==null||(publicScope?peer.getUid()!=0:(peer.getUid()!=0&&peer.getUid()!=2000)))
                throw new IOException(publicScope?"实验后台服务必须是真实root socket peer":"后台服务身份不是 shell/root");
            trace.mark("root_peer_verified");
            DataOutputStream output=new DataOutputStream(socket.getOutputStream());
            socket.setSoTimeout(remainingActionTimeout(request,timeout,cancellation));
            // connect/peer inspection can block. Recheck the original action authority before the first write.
            // Once any request byte is attempted, ambiguity is retained; there is no second send.
            if(cancellation!=null&&(cancellation.isCancelled()||SystemClock.elapsedRealtime()>=request.getLong("deadline_elapsed_ms")))
                throw new IllegalStateException("后台动作已停止、租约已退休或原始截止时间已到；未发送请求");
            // No nested BG/profile RPC is permitted from this actual final attempt check.
            attempt.requireBeforeSend(source,original);
            if(cancellation.isCancelled()||SystemClock.elapsedRealtime()>=request.getLong("deadline_elapsed_ms"))
                throw new IOException("CALENDAR_DATE_RETIRED_BEFORE_WRITE");
            trace.mark("request_write_attempted");
            output.writeInt(bytes.length);output.write(bytes);output.flush();trace.mark("request_write_completed");
            DataInputStream input=new DataInputStream(socket.getInputStream());byte[] header=new byte[4];
            readResponseBytes(socket,input,header,request,timeout,cancellation,"header");int length=ByteBuffer.wrap(header).getInt();
            if(length<1||length>RESPONSE_LIMIT)throw new IOException("后台响应长度越界");
            byte[] payload=new byte[length];readResponseBytes(socket,input,payload,request,timeout,cancellation,"body");
            trace.payload(payload); // Complete bytes were received even if UTF-8/JSON/identity checks below fail.
            String decoded=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(payload)).toString();
            JSONTokener parser=new JSONTokener(decoded);Object value=parser.nextValue();
            if(!(value instanceof JSONObject)||parser.nextClean()!=0)throw new IOException("后台响应不是单个 JSON 对象");
            JSONObject result=(JSONObject)value;
            if(result.getInt("version")!=request.getInt("version")||!request.getString("request_id").equals(result.getString("request_id"))
                    ||!generation.equals(result.getString("generation")))throw new IOException("后台响应请求/会话标识不匹配");
            if(BrokerProtocol.isProfileVersion(request.getInt("version"))
                    &&(!request.getString("op").equals(result.getString("operation"))
                       ||!request.getString("target_sha256").equals(ProfileTarget.fromWire(result.getString("profile_target_wire")).sha256)))
                throw new IOException("profile response scope or operation differs");
            if(publicScope&&(!request.getString("op").equals(result.getString("operation"))
                    ||!request.getString("display_scope_sha256").equals(result.getString("display_scope_sha256"))))
                throw new IOException("PUBLIC_SCOPE_RESPONSE_IDENTITY_CHANGED");
            String state=result.getString("state");
            if(!java.util.Arrays.asList("INITIAL","ACTIVE","CLOSING","RELEASED","CLEANUP_UNKNOWN").contains(state))throw new IOException("后台响应状态未知");
            result.getBoolean("ok");result.getInt("display_id");
            return new RootRpcReply(result,peer.getUid(),began);
        }
    }

    static final class ConnectionUnavailable extends IOException {
        private static final long serialVersionUID=1L;
        ConnectionUnavailable(IOException cause){super("后台 socket 尚不可连接",cause);}
    }
    private static long boundedActionDeadline(long requested,int budget){
        long now=SystemClock.elapsedRealtime(),deadline=Math.min(requested,now+budget);
        if(deadline<=now)throw new IllegalStateException("后台动作原始截止时间已到，未发送请求");return deadline;
    }
    private static int remainingActionTimeout(JSONObject request,int maximum,
            HeptaAccessibilityService.Cancellation cancellation)throws Exception{
        if(cancellation==null)return maximum;
        if(cancellation.isCancelled())throw new IOException("后台动作已停止或租约已退休；请求不重发");
        long remaining=request.getLong("deadline_elapsed_ms")-SystemClock.elapsedRealtime();
        if(remaining<=0)throw new java.net.SocketTimeoutException("后台动作原始截止时间已到；请求不重发");
        return (int)Math.min((long)maximum,remaining);
    }
    /** A suppressed, stack-free note preserves the original failure type/message.
     * It contains no request payload, response bytes, cleanup token or authority. */
    private static final class ResponseReadDiagnostic extends Exception {
        final String requestId,phase;final int expected,received;
        ResponseReadDiagnostic(String requestId,String phase,int expected,int received){
            super("bounded response-read diagnostic",null,false,false);
            this.requestId=requestId;this.phase=phase;this.expected=expected;this.received=received;
        }
        JSONObject evidence()throws Exception{
            boolean body="body".equals(phase);
            return new JSONObject().put("schema","hepta.background-response-read-failure.v1")
                    .put("request_id",requestId).put("phase",phase)
                    .put("frame_expected_bytes",expected).put("frame_received_bytes",received)
                    .put("header_received_bytes",body?4:received).put("body_received_bytes",body?received:0)
                    .put("announced_body_bytes",body?Integer.valueOf(expected):JSONObject.NULL)
                    .put("frame_read_complete",received==expected).put("request_flush_completed",true)
                    .put("diagnostic_only",true).put("provides_cleanup_proof",false);
        }
    }
    static JSONObject responseReadFailureMetadata(Throwable failure)throws Exception{
        if(failure!=null)for(Throwable note:failure.getSuppressed())
            if(note instanceof ResponseReadDiagnostic)return ((ResponseReadDiagnostic)note).evidence();
        return null;
    }
    private static void readResponseBytes(LocalSocket socket,DataInputStream input,byte[] bytes,
            JSONObject request,int maximum,HeptaAccessibilityService.Cancellation cancellation,String phase)throws Exception{
        if(cancellation==null){input.readFully(bytes);return;}
        int offset=0;
        try{
            while(offset<bytes.length){
                socket.setSoTimeout(remainingActionTimeout(request,maximum,cancellation));
                int count=input.read(bytes,offset,bytes.length-offset);
                if(count<0)throw new java.io.EOFException("后台响应提前结束");
                offset+=count;
            }
            // A late read return is not a new budget or a completed action at the original deadline.
            remainingActionTimeout(request,maximum,cancellation);
        }catch(Exception failure){
            try{failure.addSuppressed(new ResponseReadDiagnostic(request.getString("request_id"),phase,bytes.length,offset));}
            catch(Throwable ignored){/* Diagnostics cannot replace the original read failure. */}
            throw failure;
        }
    }
    /** One bounded framed request, peer UID checked before any request bytes are sent. */
    private static JSONObject exchange(String name,String generation,JSONObject request,int timeout)throws Exception{
        return exchange(name,generation,request,timeout,null);
    }
    private static JSONObject exchange(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation)throws Exception{
        return exchangeWithPeer(name,generation,request,timeout,cancellation).response;
    }
    static final class RootRpcReply {
        final JSONObject response;final int peerUid;final long began;
        private RootRpcReply(JSONObject response,int peerUid,long began){this.response=response;this.peerUid=peerUid;this.began=began;}
    }
    static RootRpcReply exchangeWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation)throws Exception{
        if(request.getInt("version")==org.trillionnium.hepta.background.GeneralAppNotesCreateRequest.VERSION)
            throw new IOException("General Notes needs its original selected-App transport binding");
        if(request.getInt("version")==org.trillionnium.hepta.background.GeneralAppEditCommitRequest.VERSION)
            throw new IOException("General edit-commit needs its original selected-App transport binding");
        if(request.getInt("version")==org.trillionnium.hepta.background.GeneralAppVisualRequest.VERSION)
            throw new IOException("General visual input needs its original selected-App transport binding");
        if(request.getInt("version")==org.trillionnium.hepta.background.GeneralAppBackRequest.VERSION)
            throw new IOException("General Back needs its original selected-App transport binding");
        if(request.getInt("version")==org.trillionnium.hepta.background.GeneralAppPermissionRequest.VERSION)
            throw new IOException("General permission needs its original selected-App transport binding");
        return exchangeTypedWithPeer(name,generation,request,timeout,cancellation,null);
    }
    static RootRpcReply exchangeGeneralVisualWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation,org.trillionnium.hepta.background.GeneralAppTarget choice)throws Exception{
        BrokerProtocol.Request parsed=BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        if(choice==null||parsed.generalVisual==null||!choice.installation.sha256.equals(parsed.profileTargetSha256)
                ||!choice.installation.packageName.equals(parsed.packageName))
            throw new IOException("General visual selected-App request differs");
        return exchangeTypedWithPeer(name,generation,request,timeout,cancellation,choice);
    }
    static RootRpcReply exchangeGeneralEditCommitWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation,org.trillionnium.hepta.background.GeneralAppTarget choice)throws Exception{
        BrokerProtocol.Request parsed=BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        if(choice==null||!(choice.installation instanceof ExplicitProfileTarget)||parsed.generalEditCommit==null
                ||!choice.installation.sha256.equals(parsed.profileTargetSha256)
                ||!choice.installation.packageName.equals(parsed.packageName))
            throw new IOException("General edit-commit selected-App request differs");
        org.trillionnium.hepta.background.GeneralAppEditCommitRequest.requireTarget(choice.installation);
        return exchangeTypedWithPeer(name,generation,request,timeout,cancellation,choice);
    }
    static RootRpcReply exchangeGeneralNotesWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation,org.trillionnium.hepta.background.GeneralAppTarget choice)throws Exception{
        BrokerProtocol.Request parsed=BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        if(choice==null||!choice.known()||parsed.generalNotes==null
                ||!choice.installation.sha256.equals(parsed.profileTargetSha256)
                ||!choice.installation.packageName.equals(parsed.packageName))
            throw new IOException("General Notes selected-App request differs");
        org.trillionnium.hepta.background.ProfileNotesTarget.requireTarget(choice.installation);
        return exchangeTypedWithPeer(name,generation,request,timeout,cancellation,choice);
    }
    static RootRpcReply exchangeGeneralBackWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation,org.trillionnium.hepta.background.GeneralAppTarget choice)throws Exception{
        BrokerProtocol.Request parsed=BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        if(choice==null||parsed.generalBack==null||!choice.installation.sha256.equals(parsed.profileTargetSha256)
                ||!choice.installation.packageName.equals(parsed.packageName))
            throw new IOException("General Back selected-App request differs");
        return exchangeTypedWithPeer(name,generation,request,timeout,cancellation,choice);
    }
    static RootRpcReply exchangeGeneralPermissionWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation,org.trillionnium.hepta.background.GeneralAppTarget choice)throws Exception{
        BrokerProtocol.Request parsed=BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        if(choice==null||!choice.known()||parsed.generalPermission==null
                ||!choice.installation.sha256.equals(parsed.profileTargetSha256)
                ||!choice.installation.packageName.equals(parsed.packageName))
            throw new IOException("General permission selected-App request differs");
        return exchangeTypedWithPeer(name,generation,request,timeout,cancellation,choice,parsed.generalPermission);
    }
    private static RootRpcReply exchangeTypedWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation,org.trillionnium.hepta.background.GeneralAppTarget general)throws Exception{
        return exchangeTypedWithPeer(name,generation,request,timeout,cancellation,general,null);
    }
    private static RootRpcReply exchangeTypedWithPeer(String name,String generation,JSONObject request,int timeout,
            HeptaAccessibilityService.Cancellation cancellation,org.trillionnium.hepta.background.GeneralAppTarget general,
            org.trillionnium.hepta.background.GeneralAppPermissionRequest permission)throws Exception{
        long began=SystemClock.elapsedRealtime();
        org.trillionnium.hepta.background.GeneralAppVisualRequest visual=general!=null
                &&request.getInt("version")==org.trillionnium.hepta.background.GeneralAppVisualRequest.VERSION
                ?BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8)).generalVisual:null;
        org.trillionnium.hepta.background.GeneralAppEditCommitRequest edit=general!=null
                &&request.getInt("version")==org.trillionnium.hepta.background.GeneralAppEditCommitRequest.VERSION
                ?BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8)).generalEditCommit:null;
        org.trillionnium.hepta.background.GeneralAppNotesCreateRequest notes=general!=null
                &&request.getInt("version")==org.trillionnium.hepta.background.GeneralAppNotesCreateRequest.VERSION
                ?BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8)).generalNotes:null;
        boolean publicScope=general!=null||BrokerProtocol.isPublicOwnGroupVersion(request.getInt("version"));
        int responseVersion=general==null?request.getInt("version"):general.protocolVersion();
        byte[] bytes=request.toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length<1||bytes.length>REQUEST_LIMIT)throw new IOException("后台请求长度越界");
        try(LocalSocket socket=new LocalSocket()){
            try{socket.connect(new LocalSocketAddress(name,LocalSocketAddress.Namespace.ABSTRACT));}
            catch(IOException unavailable){throw new ConnectionUnavailable(unavailable);}
            // Android creates the socket FD during connect; setSoTimeout before it throws.
            socket.setSoTimeout(remainingActionTimeout(request,timeout,cancellation));
            Credentials peer=socket.getPeerCredentials();
            if(peer==null||(publicScope?peer.getUid()!=0:(peer.getUid()!=0&&peer.getUid()!=2000)))
                throw new IOException(publicScope?"实验后台服务必须是真实root socket peer":"后台服务身份不是 shell/root");
            DataOutputStream output=new DataOutputStream(socket.getOutputStream());
            socket.setSoTimeout(remainingActionTimeout(request,timeout,cancellation));
            // connect/peer inspection can block. Recheck the original action authority before the first write.
            // Once any request byte is attempted, ambiguity is retained; there is no second send.
            if(cancellation!=null&&(cancellation.isCancelled()||SystemClock.elapsedRealtime()>=request.getLong("deadline_elapsed_ms")))
                throw new IllegalStateException("后台动作已停止、租约已退休或原始截止时间已到；未发送请求");
            output.writeInt(bytes.length);output.write(bytes);output.flush();
            DataInputStream input=new DataInputStream(socket.getInputStream());byte[] header=new byte[4];
            readResponseBytes(socket,input,header,request,timeout,cancellation,"header");int length=ByteBuffer.wrap(header).getInt();
            if(length<1||length>RESPONSE_LIMIT)throw new IOException("后台响应长度越界");
            byte[] payload=new byte[length];readResponseBytes(socket,input,payload,request,timeout,cancellation,"body");
            String decoded=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(payload)).toString();
            JSONTokener parser=new JSONTokener(decoded);Object value=parser.nextValue();
            if(!(value instanceof JSONObject)||parser.nextClean()!=0)throw new IOException("后台响应不是单个 JSON 对象");
            JSONObject result=(JSONObject)value;
            if(result.getInt("version")!=responseVersion||!request.getString("request_id").equals(result.getString("request_id"))
                    ||!generation.equals(result.getString("generation")))throw new IOException("后台响应请求/会话标识不匹配");
            if(BrokerProtocol.isProfileVersion(request.getInt("version"))
                    &&(!request.getString("op").equals(result.getString("operation"))
                       ||!request.getString("target_sha256").equals((request.getInt("version")==BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION
                               ?ExplicitProfileTarget.fromWire(result.getString("profile_target_wire"))
                               :ProfileTarget.fromWire(result.getString("profile_target_wire"))).sha256)))
                throw new IOException("profile response scope or operation differs");
            if(publicScope&&(!request.getString("op").equals(result.getString("operation"))
                    ||!request.getString("display_scope_sha256").equals(result.getString("display_scope_sha256"))))
                throw new IOException("PUBLIC_SCOPE_RESPONSE_IDENTITY_CHANGED");
            if(general!=null){
                org.trillionnium.hepta.background.ProfileInstallation actual=general.known()
                        ?ProfileTarget.fromWire(result.getString("profile_target_wire")):ExplicitProfileTarget.fromWire(result.getString("profile_target_wire"));
                if(permission!=null){
                    if(!general.installation.same(actual)||!permission.operation.equals(result.getString("operation")))
                        throw new IOException("General permission response target or operation differs");
                    JSONObject proof=result.getJSONObject("general_app_permission_preparation");
                    java.util.Map<String,Object> actualReceipt=new java.util.LinkedHashMap<String,Object>();
                    java.util.Iterator<String> keys=proof.keys();while(keys.hasNext()){String key=keys.next();actualReceipt.put(key,proof.get(key));}
                    permission.requireEvidence(actualReceipt);
                }else if(visual!=null){
                    if(!general.installation.same(actual)||!visual.operation.equals(result.getString("operation")))
                        throw new IOException("General visual response target or operation differs");
                    JSONObject proof=result.getJSONObject("general_app_visual_input");
                    if(proof.getInt("input_protocol_version")!=org.trillionnium.hepta.background.GeneralAppVisualRequest.VERSION
                            ||!visual.requestId.equals(proof.getString("request_id"))||!visual.attemptId.equals(proof.getString("attempt_id")))
                        throw new IOException("General visual response lacks its original input-domain receipt");
                }else if(notes!=null){
                    if(!general.installation.same(actual)||!org.trillionnium.hepta.background.GeneralAppNotesCreateRequest.OP.equals(result.getString("operation"))
                            ||!Boolean.TRUE.equals(result.get("ok"))||!Boolean.TRUE.equals(result.get("dispatched")))
                        throw new IOException("General Notes response target or effect differs");
                    GeneralAppMotoNotesReceipt.validate(request,result.getJSONObject("fixed_intent"),actual,
                            WindowOwnership.fromWire(notes.binding.windowWire,actual));
                }else if(edit!=null){
                    if(!general.installation.same(actual)||!org.trillionnium.hepta.background.GeneralAppEditCommitRequest.OP.equals(result.getString("operation")))
                        throw new IOException("General edit-commit response target or operation differs");
                    JSONObject inputProof=result.getJSONObject("general_app_edit_commit_input");
                    if(!org.trillionnium.hepta.background.GeneralAppEditCommitRequest.SCHEMA.equals(inputProof.getString("schema"))
                            ||inputProof.getInt("input_protocol_version")!=org.trillionnium.hepta.background.GeneralAppEditCommitRequest.VERSION
                            ||!request.getString("request_id").equals(inputProof.getString("request_id"))
                            ||!request.getString("attempt_id").equals(inputProof.getString("attempt_id")))
                        throw new IOException("General edit-commit response lacks its original input-domain receipt");
                }else{
                    if(!general.installation.same(actual)||!org.trillionnium.hepta.background.GeneralAppBackRequest.OP.equals(result.getString("operation")))
                        throw new IOException("General Back response target or operation differs");
                    JSONObject inputProof=result.getJSONObject("general_app_back_input");
                    if(inputProof.getInt("input_protocol_version")!=org.trillionnium.hepta.background.GeneralAppBackRequest.VERSION
                            ||!request.getString("request_id").equals(inputProof.getString("request_id"))
                            ||!request.getString("attempt_id").equals(inputProof.getString("attempt_id")))
                        throw new IOException("General Back response lacks its original input-domain receipt");
                }
            }
            String state=result.getString("state");
            if(!java.util.Arrays.asList("INITIAL","ACTIVE","CLOSING","RELEASED","CLEANUP_UNKNOWN").contains(state))throw new IOException("后台响应状态未知");
            result.getBoolean("ok");result.getInt("display_id");
            return new RootRpcReply(result,peer.getUid(),began);
        }
    }
    private synchronized void saveJournal()throws Exception{
        filesRoot.unchanged(context);
        JSONObject old=readJournal(journal);
        if(!generation.equals(old.getString("generation")))throw new IOException("后台持久租约身份发生变化");
        File temporary=new File(filesRoot.path,JOURNAL+"."+UUID.randomUUID().toString()+".tmp");
        MobiMindPrivateFiles.writeNew(temporary,baseJournal().toString().getBytes(StandardCharsets.UTF_8));
        Os.rename(temporary.getPath(),journal.getPath());MobiMindPrivateFiles.syncDirectory(filesRoot.path);
    }
    /** Retire locally first; release proof requires broker readback and app-side display absence. */
    synchronized Cleanup close(){
        retired=true;if(publicOwnGroupScope!=null)retirePublicScope();
        boolean known=false;String error=null;
        try{
            if(!MobiMindPrivateFiles.exists(journal)){
                if(spawnAttempted)throw new IOException("后台持久租约消失，清理无法核验");
                state="RELEASED";known=true;
            }else if(!spawnAttempted){state="RELEASED";known=true;deleteJournal();}
            else if("RELEASED".equals(state)&&lastResponse!=null&&displayAbsent(context,displayId,displayName)){
                // A failed launch can already return system-confirmed RELEASED and exit the broker.
                ensureProfileCleanup(lastResponse);ensurePersonalNotesCleanup(lastResponse);ensureWebHelperCleanup(lastResponse);known=true;deleteJournal();
            }
            else{
                JSONObject response=call("close",null,3500);accept(response,false);
                known=response.getBoolean("ok")&&"RELEASED".equals(state)&&displayAbsent(context,displayId,displayName);
                if(known){ensureProfileCleanup(response);ensurePersonalNotesCleanup(response);ensureWebHelperCleanup(response);deleteJournal();}
                else{
                    // The request has finished without release proof. Preserve the
                    // actual CLOSING reply in lastResponse; local retirement is UNKNOWN.
                    state="CLEANUP_UNKNOWN";saveJournal();
                }
            }
        }catch(Exception failure){known=false;error=HeptaAccessibilityService.message(failure);state="CLEANUP_UNKNOWN";
            try{if(MobiMindPrivateFiles.exists(journal))saveJournal();}catch(Exception ignored){} }
        if(brokerProcess!=null){
            try{brokerExitObserved=brokerProcess.waitFor(700,TimeUnit.MILLISECONDS);if(brokerExitObserved)brokerExitCode=brokerProcess.exitValue();}
            catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
            if(!known&&!brokerExitObserved&&profileTarget()==null&&!requiresPersonalNotesRetirement()&&!requiresWebHelperOwnership())brokerProcess.destroy(); // Never counts as release evidence.
        }
        if(brokerOutput!=null){
            try{if(brokerOutputThread!=null)brokerOutputThread.join(200);}
            catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
            brokerOutput.persist("session_close_snapshot");
            acknowledgeRetainedSnapshot(known);
        }
        cleanupConfirmed=known;
        try{JSONObject record=evidence().put("cleanup_known",known).put("cleanup_error",error==null?JSONObject.NULL:error);
            if(profileCleanupEvidence!=null)record.put("profile_cleanup",new JSONObject(profileCleanupEvidence.toString()));
            return new Cleanup(known,record);}
        catch(Exception impossible){throw new IllegalStateException(impossible);}
    }
    /** The still-live original child may inspect its retired, empty display only after this
     * writer has frozen the original UNKNOWN capture. The acknowledgement cannot admit an action. */
    private boolean retainedCaptureAcknowledged;
    private void acknowledgeRetainedSnapshot(boolean known){
        if(retainedCaptureAcknowledged||known||brokerExitObserved||brokerProcess==null||publicOwnGroupScope==null||profileTarget()==null
                ||!retired||!profileLaunchAttempted||!"CLEANUP_UNKNOWN".equals(state)||lastResponse==null
                ||!Boolean.TRUE.equals(lastResponse.opt("profile_custody_retained"))
                ||!"close".equals(lastResponse.opt("operation")))return;
        try{
            JSONObject original=brokerOutput.evidence();
            if(!Boolean.TRUE.equals(original.opt("persisted"))||!Boolean.FALSE.equals(original.opt("eof_seen"))
                    ||!Boolean.FALSE.equals(original.opt("overflow"))||!Boolean.FALSE.equals(original.opt("read_failed"))
                    ||!"session_close_snapshot".equals(original.opt("capture_reason"))
                    ||!brokerOutput.retainedClosePair(displayId,publicOwnGroupScope.sha256))return;
            retainedCaptureAcknowledged=true;
            try(java.io.OutputStream originalChild=brokerProcess.getOutputStream()){
                originalChild.write(PublicOwnGroupPolicy.retainedSnapshotAcknowledgement(publicOwnGroupScope));
                originalChild.flush();
            }
        }catch(Exception unavailable){/* Original unknown remains authoritative if the channel is unavailable. */}
    }
    private void ensureProfileCleanup(JSONObject response)throws Exception{
        if(profileTarget()==null)return;
        JSONObject proof=checkedProfileCleanup(response,profileTarget(),publicOwnGroupScope,generation,displayId,profileLaunchAttempted);
        if(!displayAbsent(context,displayId,displayName))throw new IOException("profile display absence is not established");
        proof.put("display_absence_observed",true);profileCleanupEvidence=proof;
    }
    private void ensurePersonalNotesCleanup(JSONObject response)throws Exception{
        if(!requiresPersonalNotesRetirement())return;
        JSONObject proof=checkedPersonalNotesCleanup(response,publicOwnGroupScope,generation,displayId);
        if(!displayAbsent(context,displayId,displayName))throw new IOException("NOTES_APP_DISPLAY_ABSENCE_UNPROVED");
        personalNotesCleanupEvidence=proof;
    }
    private static JSONObject checkedPersonalNotesCleanup(JSONObject response,PublicOwnGroupPolicy.Scope scope,
            String generation,int display)throws Exception{
        // Business refusal and terminal custody are separate facts. A failed
        // notes.create may already carry the authenticated broker's RELEASED
        // proof; all scope, double-absence and history checks remain required.
        if(response==null||scope==null||scope.targetUserId!=0||!(response.get("ok") instanceof Boolean)
                ||!"RELEASED".equals(response.getString("state"))||!scope.sha256.equals(response.getString("display_scope_sha256")))
            throw new IOException("NOTES_CLEANUP_ROOT_SCOPE_UNBOUND");
        JSONObject proof=response.getJSONObject("personal_notes_cleanup");
        boolean concurrent="hepta.public-personal-notes-cleanup.v2".equals(proof.getString("schema"));
        if((!concurrent&&!"hepta.public-personal-notes-cleanup.v1".equals(proof.getString("schema")))
                ||!generation.equals(proof.getString("generation"))||!scope.sha256.equals(proof.getString("scope_sha256"))
                ||!"com.motorola.stylus".equals(proof.getString("package"))
                ||strictInt(proof,"target_uid")<10000||strictInt(proof,"target_uid")>=90000
                ||!Boolean.TRUE.equals(proof.get("cleanup_known"))||!Boolean.FALSE.equals(proof.get("identity_unknown"))
                ||!Boolean.FALSE.equals(proof.get("custodian_retained"))||!Boolean.FALSE.equals(proof.get("arbitrary_task_removal_used"))
                ||!Boolean.FALSE.equals(proof.get("force_stop_used"))||!Boolean.FALSE.equals(proof.get("caller_flag_is_cleanup_proof")))
            throw new IOException("NOTES_CLEANUP_PROOF_INVALID");
        if(concurrent&&(!"nonphysical_and_unresolved_recents".equals(proof.getString("history_preservation_scope"))
                ||!"pre_release_to_absence".equals(proof.getString("history_preservation_interval"))
                ||!"initial_to_absence".equals(proof.getString("hidden_history_preservation_interval"))
                ||!Boolean.FALSE.equals(proof.get("physical_history_frozen"))
                ||!(proof.get("unrelated_physical_history_changes_observed") instanceof Boolean)
                ||!(proof.get("recents_presentation_changes_observed") instanceof Boolean)
                ||!(proof.get("prior_hidden_history_preserved") instanceof Boolean)))
            throw new IOException("NOTES_CLEANUP_HISTORY_SCOPE_INVALID");
        if(Boolean.TRUE.equals(proof.get("no_display_create_attempted"))){
            if(display!=-1||proof.getInt("display_id")!=-1||!Boolean.FALSE.equals(proof.get("create_attempted"))
                    ||!Boolean.FALSE.equals(proof.get("launch_dispatched"))||proof.getJSONArray("actual_observed_tasks").length()!=0)
                throw new IOException("NOTES_CLEANUP_NOT_CREATED_DISAGREES");
        }else{
            if(display<=1||strictInt(proof,"display_id")!=display||strictInt(proof,"absence_reads")<2)
                throw new IOException("NOTES_CLEANUP_DOUBLE_ABSENCE_REQUIRED");
            for(String key:new String[]{"create_attempted","pre_release_tasks_verified","release_api_entered","release_api_returned",
                    "display_absence_verified","live_tasks_absent","all_recents_sections_absent"})
                if(!Boolean.TRUE.equals(proof.get(key)))throw new IOException("NOTES_CLEANUP_ABSENCE_UNPROVED");
            if(concurrent){
                if(!Boolean.TRUE.equals(proof.get("nonphysical_history_preserved"))
                        ||!Boolean.TRUE.equals(proof.get("nonphysical_hidden_history_preserved")))
                    throw new IOException("NOTES_CLEANUP_PROTECTED_HISTORY_UNPROVED");
            }else if(!Boolean.TRUE.equals(proof.get("prior_hidden_history_preserved")))
                throw new IOException("NOTES_CLEANUP_ABSENCE_UNPROVED");
        }
        return new JSONObject(proof.toString());
    }
    /** Optional producer diagnostics only. The original cleanup, scope, task and
     * history fields below remain the authority for consuming a terminal reply. */
    static JSONObject profileCleanupFieldView(JSONObject proof,boolean publicCleanup)throws Exception{
        return profileCleanupFieldView(proof,publicCleanup,null);
    }
    private static JSONObject profileCleanupFieldView(JSONObject proof,boolean publicCleanup,
            GeneralAppResource.NormalCleanupReply general)throws Exception{
        if(org.trillionnium.hepta.background.OwnedDetachedRecentEvidence.isNormal(proof)){
            if(!publicCleanup)throw new IOException("owned detached Recent cleanup outside public profile");
            JSONObject common=org.trillionnium.hepta.background.OwnedDetachedRecentEvidence.normalFieldView(proof);
            return profileCleanupFieldView(common,true,general);
        }
        org.trillionnium.hepta.background.OwnedDetachedRecentEvidence.normalFieldView(proof);
        if(proof.has("returned_leaf_retirement_read")){
            if(!publicCleanup)throw new IOException("profile returned-leaf cleanup diagnostic outside public scope");
            JSONObject fields=PublicProfileBusinessAbsenceRecovery.Request.returnedCleanupFieldView(proof);
            // The shared117 parser preserves valid historical failure diagnostics. This
            // consumer accepts only the current producer's successful terminal shape.
            JSONObject read=proof.getJSONObject("returned_leaf_retirement_read");
            requireProfileFields(read,"schema","original_deadline_elapsed_ms","started_elapsed_ms",
                    "leaf_effect_entered_elapsed_ms","leaf_effect_returned_elapsed_ms","leaf_call_return_observed",
                    "last_sample_started_elapsed_ms","discarded_sample_count","last_discarded_reason",
                    "last_stage","failure_code","failure_exception_class","maximum_census_age_ms",
                    "deadline_extended","business_admission_restored","serialized_evidence_is_authority");
            if(!"hepta.profile-returned-leaf-retirement-read.v1".equals(read.getString("schema"))
                    ||strictLong(read,"maximum_census_age_ms")!=1500
                    ||!Boolean.TRUE.equals(read.get("leaf_call_return_observed"))
                    ||!Boolean.FALSE.equals(read.get("deadline_extended"))
                    ||!Boolean.FALSE.equals(read.get("business_admission_restored"))
                    ||!Boolean.FALSE.equals(read.get("serialized_evidence_is_authority"))
                    ||!"retirement_census_started".equals(read.getString("last_stage"))
                    ||!read.isNull("failure_code")||!read.isNull("failure_exception_class"))
                throw new IOException("profile returned-leaf diagnostic does not describe a successful bounded read");
            long deadline=strictLong(read,"original_deadline_elapsed_ms"),started=strictLong(read,"started_elapsed_ms"),
                    entered=strictLong(read,"leaf_effect_entered_elapsed_ms"),returned=strictLong(read,"leaf_effect_returned_elapsed_ms"),
                    sampled=strictLong(read,"last_sample_started_elapsed_ms");
            if(started<0||deadline<=started||entered<started||returned<entered||sampled<returned||sampled>=deadline)
                throw new IOException("profile returned-leaf diagnostic clock order or original deadline differs");
            int discarded=strictInt(read,"discarded_sample_count");
            if(discarded<0||(discarded==0&&!read.isNull("last_discarded_reason"))
                    ||(discarded>0&&!("same_owned_empty_taskinfo".equals(read.get("last_discarded_reason"))
                        ||"global_leaf_precedes_empty_children".equals(read.get("last_discarded_reason"))
                        ||"same_owned_post_remove_cleared_presentation".equals(read.get("last_discarded_reason")))))
                throw new IOException("profile returned-leaf discarded-read diagnostic differs");
            // This diagnostic cannot establish cleanup. Its surrounding authenticated
            // reply must still pass all original scope, identity, history and absence
            // checks below; a returned removal always refers to this one owned leaf.
            if(!proof.has("public_foreign_recent_history")||proof.getJSONArray("owned_tasks").length()!=1
                    ||strictInt(proof,"display_id")<=1
                    ||!Boolean.TRUE.equals(proof.get("cleanup_known"))
                    ||!Boolean.TRUE.equals(proof.get("live_tasks_absent"))
                    ||!Boolean.TRUE.equals(proof.get("recents_tasks_absent"))
                    ||!Boolean.FALSE.equals(proof.get("foreign_tasks_present"))
                    ||!Boolean.FALSE.equals(proof.get("identity_unknown")))
                throw new IOException("profile returned-leaf diagnostic disagrees with actual cleanup");
            return fields;
        }
        if(!proof.has("normal_cleanup_phase"))return proof;
        if(!publicCleanup)throw new IOException("profile normal cleanup diagnostic outside public scope");
        JSONObject phase=org.trillionnium.hepta.background.NormalCleanupReadEvidence.fieldView(proof.getJSONObject("normal_cleanup_phase"));
        requireProfileFields(phase,"schema","original_task_reads_deadline_elapsed_ms",
                "bounded_convergence_deadline_elapsed_ms","maximum_census_to_effect_age_ms",
                "read_convergence_activated","failed","last_sample_started_elapsed_ms",
                "leaf_effect_entered_elapsed_ms","leaf_effect_returned_elapsed_ms",
                "root_effect_entered_elapsed_ms","root_effect_returned_elapsed_ms",
                "display_effect_entered_elapsed_ms","display_effect_returned_elapsed_ms",
                "business_admission_restored","serialized_evidence_is_authority");
        if(!"hepta.profile-normal-cleanup-phase.v1".equals(phase.getString("schema"))
                ||strictLong(phase,"maximum_census_to_effect_age_ms")!=(general==null?1500:4000)
                ||!(phase.get("read_convergence_activated") instanceof Boolean)
                ||!(phase.get("failed") instanceof Boolean)
                ||!Boolean.FALSE.equals(phase.get("business_admission_restored"))
                ||!Boolean.FALSE.equals(phase.get("serialized_evidence_is_authority")))
            throw new IOException("profile normal cleanup diagnostic differs");
        for(String key:new String[]{"original_task_reads_deadline_elapsed_ms","bounded_convergence_deadline_elapsed_ms"})
            if(strictLong(phase,key)<=0)throw new IOException("profile normal cleanup diagnostic deadline differs");
        for(String key:new String[]{"last_sample_started_elapsed_ms","leaf_effect_entered_elapsed_ms","leaf_effect_returned_elapsed_ms",
                "root_effect_entered_elapsed_ms","root_effect_returned_elapsed_ms","display_effect_entered_elapsed_ms","display_effect_returned_elapsed_ms"})
            if(strictLong(phase,key)<-1)throw new IOException("profile normal cleanup diagnostic clock differs");
        if(general!=null)general.requirePhase(phase);
        JSONObject fields=new JSONObject(proof.toString());fields.remove("normal_cleanup_phase");return fields;
    }
    /** Diagnostic interpretation only. Exact General close lineage is supplied
     * by the private live reply above; all actual absence/history checks follow. */
    static void requireGeneralNormalCleanupPhase(JSONObject phase,long began,long requestDeadline,
            long leaseCreated,long leaseExpires,long received)throws Exception{
        if(!"hepta.profile-normal-cleanup-phase.v1".equals(phase.getString("schema"))
                ||strictLong(phase,"maximum_census_to_effect_age_ms")!=4000
                ||!Boolean.FALSE.equals(phase.get("failed"))
                ||!Boolean.FALSE.equals(phase.get("business_admission_restored"))
                ||!Boolean.FALSE.equals(phase.get("serialized_evidence_is_authority"))
                ||!(phase.get("read_convergence_activated") instanceof Boolean))
            throw new IOException("General normal cleanup diagnostic domain differs");
        long original=strictLong(phase,"original_task_reads_deadline_elapsed_ms");
        long convergence=strictLong(phase,"bounded_convergence_deadline_elapsed_ms");
        long started=original-4500;
        if(leaseCreated<0||leaseExpires<=leaseCreated||began<leaseCreated||requestDeadline<=began
                ||received<began||received>=requestDeadline||requestDeadline>leaseExpires
                ||original<4500||started<began||started>received||started>Long.MAX_VALUE-9000
                ||requestDeadline<=original+150||convergence!=Math.min(started+9000,requestDeadline-150))
            throw new IOException("General normal cleanup original deadline differs");
        boolean activated=phase.getBoolean("read_convergence_activated");long bound=activated?convergence:original;
        long sample=strictLong(phase,"last_sample_started_elapsed_ms");
        if(sample<started||sample>=bound||sample>received)throw new IOException("General normal cleanup sample clock differs");
        long previous=-1,leafReturned=-1;
        for(String effect:new String[]{"leaf","root","display"}){
            long entered=strictLong(phase,effect+"_effect_entered_elapsed_ms");
            long returned=strictLong(phase,effect+"_effect_returned_elapsed_ms");
            if(entered==-1&&returned==-1)continue;
            long effectBound="leaf".equals(effect)?original:bound;
            if(entered<started||returned<entered||returned>=effectBound||returned>received
                    ||previous>=0&&entered<previous)
                throw new IOException("General normal cleanup effect clock differs");
            previous=returned;if("leaf".equals(effect))leafReturned=returned;
        }
        // The producer snapshots task cleanup before display.release, so -1/-1
        // is legitimate here. RELEASED and actual display absence stay separate.
        if(activated!=(leafReturned>=0)||leafReturned>=0&&sample<leafReturned)
            throw new IOException("General normal cleanup activation differs");
    }
    static JSONObject checkedGeneralProfileCleanup(JSONObject response,ProfileInstallation target,PublicOwnGroupPolicy.Scope publicScope,
            String generation,int display,boolean launched,GeneralAppResource.NormalCleanupReply original)throws Exception{
        if(original==null)throw new IOException("private General close receipt required");
        try{
            original.claim(response,target,publicScope,generation,display,launched);
            return checkedProfileCleanup(response,target,publicScope,generation,display,launched,original);
        }finally{original.retire();}
    }
    static JSONObject checkedProfileCleanup(JSONObject response,ProfileInstallation target,PublicOwnGroupPolicy.Scope publicScope,
            String generation,int display,boolean launched)throws Exception{
        return checkedProfileCleanup(response,target,publicScope,generation,display,launched,null);
    }
    private static JSONObject checkedProfileCleanup(JSONObject response,ProfileInstallation target,PublicOwnGroupPolicy.Scope publicScope,
            String generation,int display,boolean launched,GeneralAppResource.NormalCleanupReply general)throws Exception{
        if(response==null||!Boolean.TRUE.equals(response.get("profile_cleanup_known"))
                ||!target.same(target instanceof ExplicitProfileTarget?ExplicitProfileTarget.fromWire(response.getString("profile_target_wire"))
                        :ProfileTarget.fromWire(response.getString("profile_target_wire"))))
            throw new IOException("profile cleanup missing actual broker scope");
        JSONObject proof=response.getJSONObject("profile_cleanup");
        boolean detached=org.trillionnium.hepta.background.OwnedDetachedRecentEvidence.isNormal(proof);
        if(detached)org.trillionnium.hepta.background.OwnedDetachedRecentEvidence.requireTarget(
                proof.getJSONObject("owned_detached_recent_removal"),target);
        JSONObject fields=profileCleanupFieldView(proof,publicScope!=null,general);
        if(publicScope==null)requireProfileFields(fields,"schema","generation","display_id","target_sha256","user_id","user_serial","full_uid",
                "cleanup_known","live_tasks_absent","recents_tasks_absent","foreign_tasks_present","identity_unknown","owned_tasks");
        else requireProfileFields(fields,"schema","generation","display_id","target_sha256","user_id","user_serial","full_uid",
                "cleanup_known","live_tasks_absent","recents_tasks_absent","foreign_tasks_present","identity_unknown","owned_tasks",
                "public_foreign_recent_history","recents_absence_scope");
        if(!"hepta.profile-task-cleanup.v1".equals(proof.getString("schema"))&&!detached
                ||!generation.equals(proof.getString("generation"))||display!=strictInt(proof,"display_id")
                ||!target.sha256.equals(proof.getString("target_sha256"))||target.profile.userId!=strictInt(proof,"user_id")
                ||target.profile.serial!=strictLong(proof,"user_serial")||target.fullUid!=strictInt(proof,"full_uid"))
            throw new IOException("profile cleanup identity differs");
        for(String key:new String[]{"cleanup_known","live_tasks_absent","recents_tasks_absent"})
            if(!Boolean.TRUE.equals(proof.get(key)))throw new IOException("profile cleanup absence unknown");
        for(String key:new String[]{"foreign_tasks_present","identity_unknown"})
            if(!Boolean.FALSE.equals(proof.get(key)))throw new IOException("profile cleanup identity unknown");
        JSONArray tasks=proof.getJSONArray("owned_tasks");
        if(tasks.length()>32)throw new IOException("profile owned task cleanup incomplete");
        boolean releasedUndispatched=false;
        if(launched&&tasks.length()==0){
            // profileLaunchAttempted is set before the prepare RPC. It does not
            // prove that a business task was created. Admit an empty list only
            // with the authenticated broker's complete, unambiguous NOT_STARTED
            // close receipt; the usual history and local display-absence checks
            // still apply. App-side bootstrapDispatched=false is not evidence.
            if(publicScope==null)throw new IOException("profile owned task cleanup incomplete");
            org.trillionnium.hepta.background.ReleasedUndispatchedProfileOrigin.requireClosedResponse(
                    response,target,generation,display,"hepta-bg-"+generation,
                    publicScope.expiresElapsedMs,publicScope.sha256);
            releasedUndispatched=true;
        }
        Set<Integer> ids=new java.util.HashSet<Integer>(),ownedIds=new java.util.HashSet<Integer>();Set<String> tokens=new java.util.HashSet<String>();
        for(int i=0;i<tasks.length();i++){
            JSONObject task=tasks.getJSONObject(i);
            requireProfileFields(task,"task_id","parent_task_id","task_token_id","user_id","user_serial","full_uid","live_absent","recents_absent");
            int id=strictInt(task,"task_id"),parent=strictInt(task,"parent_task_id");
            String token=task.getString("task_token_id");
            if(id<=0||parent<=0||id==parent||!ids.add(id)||!isUuid(token)||!tokens.add(token)
                    ||target.profile.userId!=strictInt(task,"user_id")||target.profile.serial!=strictLong(task,"user_serial")
                    ||target.fullUid!=strictInt(task,"full_uid")||!Boolean.TRUE.equals(task.get("live_absent"))
                    ||!Boolean.TRUE.equals(task.get("recents_absent")))throw new IOException("profile leaf cleanup differs");
            ownedIds.add(id);ownedIds.add(parent);
        }
        if(publicScope!=null)checkedPublicProfileHistory(response,proof,publicScope,target,generation,display,ownedIds,releasedUndispatched,general!=null);
        return new JSONObject(proof.toString());
    }
    static JSONObject checkedContactsReadOnlyCleanup(JSONObject response,org.trillionnium.hepta.background.ContactsReadOnlyPlan plan,
            PublicOwnGroupPolicy.Scope scope,String generation,int display,boolean launched)throws Exception{
        Set<Integer> owned=org.trillionnium.hepta.background.ContactsReadOnlyEvidence.cleanup(response,plan,scope,generation,display,launched,SystemClock.elapsedRealtime());
        JSONObject proof=response.getJSONObject("profile_cleanup");
        checkedPublicProfileHistory(response,proof,scope,plan.selected,generation,display,owned,false,false);
        return new JSONObject(proof.toString());
    }
    /** Consume only the public broker's terminal custody projection. Serialized
     * task IDs do not become removal authority or an independent Binder census.
     * A refused business operation may still carry a confirmed RELEASED cleanup. */
    private static void checkedPublicProfileHistory(JSONObject response,JSONObject proof,PublicOwnGroupPolicy.Scope scope,
            ProfileInstallation target,String generation,int display,Set<Integer> ownedIds,boolean releasedUndispatched,boolean normalGeneral)throws Exception{
        JSONObject history=proof.getJSONObject("public_foreign_recent_history");
        boolean detachedLoss=org.trillionnium.hepta.background.PublicProfileRecentHistory.DETACHED_CUSTODY.equals(history.getString("schema"));
        boolean unassigned=org.trillionnium.hepta.background.SelectedUnassignedRecents.CUSTODY.equals(history.getString("schema"));
        boolean preserved="hepta.public-profile-history-custody.v3".equals(history.getString("schema"));
        boolean concurrent=unassigned||preserved||"hepta.public-profile-history-custody.v2".equals(history.getString("schema"));
        // The unlaunched producer retains the original scope label while emitting
        // v2 history. This compatibility is reachable only after its entire
        // RELEASED/NOT_STARTED receipt passed the strict shared validator above.
        String expectedScope=("hepta.contacts-readonly-cleanup.v1".equals(proof.getString("schema"))
                ||"hepta.contacts-readonly-cleanup.v2".equals(proof.getString("schema")))?"declared_contacts_readonly_members_only_with_foreign_history_preserved"
                :detachedLoss?org.trillionnium.hepta.background.PublicProfileRecentHistory.DETACHED_SCOPE
                :unassigned?"owned_target_only_with_preserved_selected_unassigned_history"
                :releasedUndispatched?"owned_target_only_with_foreign_history_preserved"
                :preserved?"owned_target_only_with_preserved_target_dormant_history"
                :concurrent?"owned_target_only_with_unrelated_physical_history_audited":"owned_target_only_with_foreign_history_preserved";
        JSONObject historyFields=history;
        if(preserved||unassigned){
            historyFields=new JSONObject(history.toString());
            String[] extra=unassigned?new String[]{"target_full_uid","target_user_id","preserved_selected_unassigned_records",
                    "current_preserved_selected_unassigned_records","selected_unassigned_launch_activity","target_recents_absent","serialized_history_grants_admission"}
                    :new String[]{"target_full_uid","target_user_id","preserved_target_dormant_records",
                    "current_preserved_target_dormant_records","target_recents_absent","serialized_history_grants_admission"};
            for(String key:extra){
                if(!history.has(key))throw new IOException("public profile dormant history field missing");
                historyFields.remove(key);
            }
        }
        if(target.profile.userId!=10||target.profile.parentUserId!=0||!(target instanceof ProfileTarget&&ProfileTarget.supportsPackage(target.packageName)
                    ||target instanceof ExplicitProfileTarget)
                ||scope.targetUserId!=target.profile.userId||!scope.targetSha256.equals(target.sha256)
                ||!scope.generation.equals(generation)||strictInt(response,"version")!=(target instanceof ExplicitProfileTarget?BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION:BrokerProtocol.PUBLIC_OWN_GROUP_PROFILE_VERSION)
                ||!generation.equals(response.getString("generation"))||display!=strictInt(response,"display_id")
                ||!"RELEASED".equals(response.getString("state"))||!scope.sha256.equals(response.getString("display_scope_sha256"))
                ||!Boolean.TRUE.equals(response.get("public_scope_admission_retired"))
                ||!Boolean.TRUE.equals(response.get("public_scope_closing"))
                ||!Boolean.FALSE.equals(response.get("profile_custody_retained"))
                ||!expectedScope.equals(proof.getString("recents_absence_scope")))
            throw new IOException("public profile cleanup scope differs");
        if(detachedLoss){
            if(!normalGeneral||releasedUndispatched||ownedIds.size()<2)throw new IOException("detached history requires original normal General close");
            org.trillionnium.hepta.background.PublicProfileRecentHistory.requireDetachedHistoryCustody(history,target,scope,ownedIds,SystemClock.elapsedRealtime());
            return;
        }
        if(concurrent)requireProfileFields(historyFields,"schema","target_sha256","foreign_dormant_history_preserved","history_refusal_latched",
                "history_refusal_reason","baseline_elapsed_ms","current_elapsed_ms","baseline_raw_sha256","current_raw_sha256",
                "nonowned_history_sha256","baseline_task_ids","owned_task_ids","owned_target_absent","serialized_task_ids_grant_authority",
                "history_preservation_scope","physical_history_frozen","unrelated_physical_history_changes_observed",
                "protected_history_sha256","current_protected_history_sha256","nonphysical_history_preserved","recents_presentation_changes_observed");
        else requireProfileFields(history,"schema","target_sha256","foreign_dormant_history_preserved","history_refusal_latched",
                "history_refusal_reason","baseline_elapsed_ms","current_elapsed_ms","baseline_raw_sha256","current_raw_sha256",
                "nonowned_history_sha256","baseline_task_ids","owned_task_ids","owned_target_absent","serialized_task_ids_grant_authority");
        if((!concurrent&&!"hepta.public-profile-history-custody.v1".equals(history.getString("schema")))
                ||!target.sha256.equals(history.getString("target_sha256"))
                ||!Boolean.TRUE.equals(history.get(concurrent?"nonphysical_history_preserved":"foreign_dormant_history_preserved"))
                ||!Boolean.FALSE.equals(history.get("history_refusal_latched"))||history.get("history_refusal_reason")!=JSONObject.NULL
                ||!Boolean.TRUE.equals(history.get("owned_target_absent"))
                ||!Boolean.FALSE.equals(history.get("serialized_task_ids_grant_authority")))
            throw new IOException("public profile preserved history is unknown");
        if(concurrent&&(!"nonphysical_and_unresolved_recents".equals(history.getString("history_preservation_scope"))
                ||!Boolean.FALSE.equals(history.get("physical_history_frozen"))
                ||!(history.get("unrelated_physical_history_changes_observed") instanceof Boolean)
                ||!(history.get("recents_presentation_changes_observed") instanceof Boolean)
                ||!Boolean.valueOf(!history.getBoolean("unrelated_physical_history_changes_observed")&&!history.getBoolean("recents_presentation_changes_observed")).equals(history.get("foreign_dormant_history_preserved"))
                ||!history.getString("protected_history_sha256").matches("[0-9a-f]{64}")
                ||!history.getString("protected_history_sha256").equals(history.getString("current_protected_history_sha256"))))
            throw new IOException("public profile protected history scope differs");
        long before=strictLong(history,"baseline_elapsed_ms"),after=strictLong(history,"current_elapsed_ms");
        if(before<scope.createdElapsedMs||after<before||after>SystemClock.elapsedRealtime())
            throw new IOException("public profile history clock differs");
        for(String key:new String[]{"baseline_raw_sha256","current_raw_sha256","nonowned_history_sha256"})
            if(!history.getString(key).matches("[0-9a-f]{64}"))throw new IOException("public profile history digest differs");
        Set<Integer> baseline=checkedProfileTaskIds(history.getJSONArray("baseline_task_ids"));
        Set<Integer> retained=checkedProfileTaskIds(history.getJSONArray("owned_task_ids"));
        if(!retained.equals(ownedIds)||!Collections.disjoint(baseline,retained))
            throw new IOException("public profile history task binding differs");
        if(unassigned)org.trillionnium.hepta.background.SelectedUnassignedRecents.requireCustody(
                history,target,baseline,retained,display,before,after);
        else if(preserved)org.trillionnium.hepta.background.PublicProfileRecentHistory.requirePreservedTargetHistory(
                history,target,baseline,retained,display,before,after);
    }
    private static Set<Integer> checkedProfileTaskIds(JSONArray values)throws Exception{
        Set<Integer> ids=new java.util.HashSet<Integer>();
        for(int i=0;i<values.length();i++){
            Object raw=values.get(i);
            if(!(raw instanceof Integer)&&!(raw instanceof Long))throw new IOException("public profile task id type differs");
            long id=((Number)raw).longValue();
            if(id<=0||id>Integer.MAX_VALUE||!ids.add((int)id))throw new IOException("public profile task id differs");
        }
        return ids;
    }
    private static void requireProfileFields(JSONObject value,String... names)throws Exception{
        Set<String> expected=new TreeSet<String>(java.util.Arrays.asList(names)),actual=new TreeSet<String>();
        java.util.Iterator<String> keys=value.keys();while(keys.hasNext())actual.add(keys.next());
        if(!actual.equals(expected))throw new IOException("profile evidence fields differ");
    }
    /** Diagnostic bytes only. A log, EOF, exit, or reported RELEASED never grants lease cleanup. */
    private static final class BrokerOutput implements Runnable {
        private static final int LIMIT=65536;
        private final Process process;
        private final File directory;
        private final String task,generation,commandSha,name;
        private final long started=SystemClock.elapsedRealtime();
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        private long count;
        private boolean eof,readFailed;
        private JSONObject captured;
        BrokerOutput(Process process,File directory,String task,String generation,String command){
            this.process=process;this.directory=directory;this.task=task;this.generation=generation;
            commandSha=HeptaAccessibilityService.sha(command.getBytes(StandardCharsets.UTF_8));
            name="background-broker-"+generation;
        }
        public void run(){
            try(InputStream input=process.getInputStream()){
                byte[] buffer=new byte[1024];int n;
                while((n=input.read(buffer))!=-1){synchronized(this){
                    count+=n;int keep=Math.min(n,LIMIT-bytes.size());
                    if(keep>0)bytes.write(buffer,0,keep);
                }}
                synchronized(this){eof=true;}
            }catch(IOException failure){synchronized(this){readFailed=true;}}
            finally{persist("stream_terminal");}
        }
        private JSONObject snapshot(byte[] kept)throws Exception{JSONObject value=new JSONObject()
                .put("schema","hepta.background-broker-output.v1").put("task_id",task).put("generation",generation)
                .put("app_uid",android.os.Process.myUid()).put("app_pid",android.os.Process.myPid())
                .put("process_binding","owned_java_process_merged_stream").put("process_reference",System.identityHashCode(process))
                .put("command_sha256",commandSha).put("started_elapsed_ms",started)
                .put("output_file",name+".bin").put("receipt_file",name+".json")
                .put("output_limit_bytes",LIMIT).put("observed_bytes",count).put("stored_bytes",kept.length)
                .put("stored_sha256",HeptaAccessibilityService.sha(kept)).put("overflow",count>LIMIT)
                .put("eof_seen",eof).put("read_failed",readFailed)
                .put("merged_stdout_stderr",true).put("model_input",false).put("release_evidence",false);
            if(!profileBackRequests.isEmpty()||profileBackTrackingFailed)value.put(
                    org.trillionnium.hepta.background.ProfileBackDiagnostics.FIELD,
                    org.trillionnium.hepta.background.ProfileBackDiagnostics.requestBindings(
                            generation,profileBackRequests.values(),!profileBackTrackingFailed));
            return value;}
        synchronized void persist(String reason){
            if(captured!=null)return;
            byte[] kept=bytes.toByteArray();JSONObject value;
            try{value=snapshot(kept).put("capture_reason",reason).put("persisted",false);}
            catch(Exception impossible){throw new IllegalStateException(impossible);}
            try{
                MobiMindPrivateFiles.directory(directory,false);
                MobiMindPrivateFiles.writeNew(new File(directory,name+".bin"),kept);
                value.put("persisted",true);
                MobiMindPrivateFiles.writeNew(new File(directory,name+".json"),value.toString().getBytes(StandardCharsets.UTF_8));
            }catch(Exception failure){
                try{value.put("persisted",false).put("persistence_error",failure.getClass().getSimpleName());}
                catch(Exception impossible){throw new IllegalStateException(impossible);}
            }
            captured=value;
        }
        private final Map<String,JSONObject> profileBackRequests=new LinkedHashMap<String,JSONObject>();
        private boolean profileBackTrackingFailed;
        private int profileBackTargetUid=-1;
        synchronized void recordProfileBackRequest(JSONObject request,int id,int uid){
            try{
                if(!"back".equals(request.getString("op"))||!generation.equals(request.getString("generation"))
                        ||id<=1||uid<10000||profileBackRequests.size()>=BrokerProtocol.MAX_PROFILE_REQUEST_IDS
                        ||profileBackTargetUid!=-1&&profileBackTargetUid!=uid)
                    throw new IOException("PROFILE_BACK_DIAGNOSTIC_REQUEST_BINDING");
                profileBackTargetUid=uid;
                String key=request.getString("request_id");
                JSONObject binding=new JSONObject().put("generation",generation).put("request_id",key)
                        .put("request_sha256",HeptaAccessibilityService.sha(request.toString().getBytes(StandardCharsets.UTF_8)))
                        .put("display_id",id).put("target_uid",uid);
                JSONObject prior=profileBackRequests.get(key);
                if(prior!=null&&!prior.toString().equals(binding.toString()))throw new IOException("PROFILE_BACK_DIAGNOSTIC_REQUEST_CHANGED");
                if(prior==null)profileBackRequests.put(key,binding);
            }catch(Throwable ignored){profileBackTrackingFailed=true;}
        }

        synchronized boolean retainedClosePair(int id,String scope)throws Exception{
            if(captured==null)return false;
            byte[] raw=MobiMindPrivateFiles.read(new File(directory,name+".bin"),LIMIT,true).bytes;
            if(!HeptaAccessibilityService.sha(raw).equals(captured.getString("stored_sha256")))return false;
            raw=org.trillionnium.hepta.background.ProfileBackDiagnostics.terminalSuffix(
                    raw,captured,generation,id,profileBackTargetUid);if(raw==null)return false;
            int half=raw.length/2;
            if(half<2||raw.length!=2*half||raw[half-1]!='\n'||raw[raw.length-1]!='\n')return false;
            for(int i=0;i<half;i++)if(raw[i]!=raw[i+half]||i<half-1&&(raw[i]=='\n'||raw[i]=='\r'))return false;
            JSONObject t=new JSONObject(new String(raw,0,half-1,StandardCharsets.UTF_8));
            return "hepta.background-broker-terminal.v1".equals(t.opt("schema"))&&"CLEANUP_UNKNOWN".equals(t.opt("state"))
                    &&"client_close".equals(t.opt("reason"))&&generation.equals(t.opt("generation"))
                    &&id==t.getInt("display_id")&&scope.equals(t.opt("display_scope_sha256"))
                    &&Boolean.TRUE.equals(t.opt("profile_custody_retained"))&&Boolean.FALSE.equals(t.opt("release_confirmed"));
        }
        synchronized JSONObject evidence()throws Exception{
            return captured==null?snapshot(bytes.toByteArray()).put("persisted",false):new JSONObject(captured.toString());
        }
    }
    private void deleteJournal()throws Exception{
        filesRoot.unchanged(context);JSONObject prior=readJournal(journal);
        if(!generation.equals(prior.getString("generation")))throw new IOException("后台租约已替换，不能删除");
        Os.remove(journal.getPath());MobiMindPrivateFiles.syncDirectory(filesRoot.path);
    }
    static boolean hasUnreleased(Context context){
        try{return MobiMindPrivateFiles.exists(new File(new QualificationScopeConfig.FilesRoot(context).path,JOURNAL));}
        catch(Exception unknown){return true;}
    }
    /** Reconcile a manifest-bound task only through an independently validated current absence receipt. */
    /** Exact App-side journal retirement after the separately deployed helper.
     * The helper report is not an App capability: this path obtains its own fresh,
     * exited read-only checker receipt and preserves the old blocked outcome. */
    static BootstrapProfileRecoveryClient.Receipt reconcileBootstrapFailure(Context context,BootstrapProfileRecoveryClient.Check check)throws Exception{
        if(check==null)throw new IOException("启动失败恢复缺少原任务预约");
        check.check();QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);
        File path=new File(root.path,JOURNAL);MobiMindPrivateFiles.Read original=MobiMindPrivateFiles.read(path,16384,true);
        org.trillionnium.hepta.background.BootstrapProfileAbsenceRecovery.requireFixed(JOURNAL,original.bytes);
        JSONObject old=parseJournal(original.bytes);String task=old.getString("task_id"),owner=old.getString("owner_sha256");
        check.checkOrigin(task,owner);original.unchangedPath();root.unchanged(context);
        BootstrapProfileRecoveryClient.Receipt receipt=BootstrapProfileRecoveryClient.collect(context,original,check);
        receipt.persist();check.checkOrigin(task,owner);receipt.requireOriginals(true);receipt.requireCurrentClock();original.unchangedPath();root.unchanged(context);
        MobiMindPrivateFiles.Read current=MobiMindPrivateFiles.read(path,16384,true);
        if(!java.util.Arrays.equals(original.bytes,current.bytes)||!receipt.request.journalSha256.equals(HeptaAccessibilityService.sha(current.bytes))
                ||!displayAbsent(context,receipt.request.displayId,receipt.request.displayName)||WebFlightSession.hasUnreleased(context))
            throw new IOException("启动失败恢复提交前原租约或缺席状态改变");
        check.checkOrigin(task,owner);receipt.requireOriginals(true);receipt.requireCurrentClock();current.unchangedPath();original.unchangedPath();root.unchanged(context);
        // Same owned private compare/remove/fsync sequence; only this exact old
        // active journal is removed. Its complete original is already durable.
        Os.remove(path.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
        if(MobiMindPrivateFiles.exists(path))throw new IOException("启动失败恢复租约移除未确认");
        receipt.requireOriginals(false);receipt.recordJournalRemoval();return receipt;
    }

    static Cleanup reconcileBusiness(Context context,BusinessReconciliationCheck check)throws Exception{
        if(check==null)throw new IOException("业务恢复缺少真实任务与队列预约");
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);File path=new File(root.path,JOURNAL);
        MobiMindPrivateFiles.Read original=MobiMindPrivateFiles.read(path,16384,true);JSONObject old=parseJournal(original.bytes);
        String generation=old.getString("generation"),name=old.getString("display_name"),task=old.getString("task_id"),owner=old.getString("owner_sha256");
        int display=old.getInt("display_id"),boot=old.getInt("boot_count");long expiry=old.getLong("expires_elapsed_ms");
        ProfileTarget target=journalProfileTarget(old);PublicOwnGroupPolicy.Scope scope=journalPublicScope(old);
        String originalFailureState=old.getString("state");
        boolean retainedClosing="CLOSING".equals(originalFailureState)&&RetainedProfileCleanupClient.configured(old);
        if(!isUuid(generation)||!("hepta-bg-"+generation).equals(name)||!name.equals(old.getString("socket"))
                ||scope==null||target==null||target.profile.userId!=10||!ProfileTarget.supportsPackage(target.packageName)
                ||display<=1||!Boolean.TRUE.equals(old.get("profile_launch_attempted"))
                ||!("CLEANUP_UNKNOWN".equals(originalFailureState)||retainedClosing)
                ||readBootCount(context)!=boot||expiry>=Long.MAX_VALUE-2000||SystemClock.elapsedRealtime()<=expiry+2000)
            throw new IOException("业务恢复仅适用于同一启动内已到期的已支持公共资料租约");
        check.checkBusiness(task,owner);root.unchanged(context);original.unchangedPath();
        if(RetainedProfileCleanupClient.configured(old)){
            PublicProfileBusinessRecoveryClient.PreparedRetainedCleanup prepared=
                    PublicProfileBusinessRecoveryClient.prepareRetainedCleanup(context,original,check);
            // A fully bound RELEASED-before-model terminal with an unobserved parent exit
            // has no retained socket effect authority. Preserve all old records and
            // proceed directly to the full fresh absence checker below.
            if(!prepared.request.releasedPreparationExitUnknown&&!prepared.request.releasedWithoutBootstrapDispatch){
            RetainedProfileCleanupClient.cleanupIfConfigured(context,original,check,prepared);
            // The live App may now observe the old broker's nonzero exit. Preserve
            // the pre-effect archive and validate the resulting records afresh;
            // neither observation is a historical normal-release claim.
            check.checkBusiness(task,owner);root.unchanged(context);
            MobiMindPrivateFiles.Read fresh=MobiMindPrivateFiles.read(path,16384,true);
            JSONObject next=parseJournal(fresh.bytes);
            String[] immutable={"schema","task_id","app_uid","owner_sha256","generation","socket","display_name","display_id",
                    "created_elapsed_ms","expires_elapsed_ms","boot_count","selection","public_own_group_scope_wire",
                    "public_own_group_scope_sha256","profile_target_wire","profile_target_sha256","retained_cleanup_schema",
                    "retained_cleanup_token_sha256","retained_cleanup_socket","retained_cleanup_key_path"};
            for(String key:immutable)if(!PublicProfileBusinessAbsenceRecovery.canonical(new JSONObject().put("value",old.get(key)))
                    .equals(PublicProfileBusinessAbsenceRecovery.canonical(new JSONObject().put("value",next.get(key)))))
                throw new IOException("独立清理后原租约身份发生变化："+key);
            if(!originalFailureState.equals(next.getString("state"))||!Boolean.TRUE.equals(next.get("profile_launch_attempted")))
                throw new IOException("独立清理不能把旧租约改写为正常释放");
            original=fresh;
            }
        }
        PublicProfileBusinessRecoveryClient.Receipt receipt=PublicProfileBusinessRecoveryClient.collect(context,original,check);
        receipt.persist();PublicProfileBusinessRecoveryClient.LiveReceipt liveReceipt=receipt.liveReceipt();
        JSONObject evidence=liveReceipt==null?receipt.evidence():liveReceipt.evidence();
        check.checkBusiness(task,owner);root.unchanged(context);receipt.requireOriginals(true);original.unchangedPath();
        byte[] current=MobiMindPrivateFiles.read(path,16384,true).bytes;
        if(!java.util.Arrays.equals(original.bytes,current)||!receipt.request.journalSha256.equals(HeptaAccessibilityService.sha(current))
                ||receipt.request.displayId!=display||!displayAbsent(context,display,name))throw new IOException("业务恢复提交前原租约或实际显示发生变化");
        receipt.requireCurrentClock();check.checkBusiness(task,owner);root.unchanged(context);receipt.requireOriginals(true);original.unchangedPath();
        receipt.requireCurrentClock();
        // The serial owner and reservation still hold. This is the sole mutation:
        // retire the exact expired active lease, leaving task/result/latch bytes intact.
        Os.remove(path.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
        if(MobiMindPrivateFiles.exists(path))throw new IOException("业务恢复租约退休未确认");
        return liveReceipt==null?new Cleanup(true,evidence,receipt,true):new Cleanup(evidence,liveReceipt);
    }
    /** Recovery never restarts a task or creates a display. It can only close the recorded lease. */
    static Cleanup reconcile(Context context)throws Exception{return reconcile(context,null);}
    static Cleanup reconcile(Context context,ReconciliationCheck prelaunchCheck)throws Exception{
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);
        File path=new File(root.path,JOURNAL);
        if(!MobiMindPrivateFiles.exists(path))return new Cleanup(true,new JSONObject().put("cleanup_known",true).put("no_lease",true));
        MobiMindPrivateFiles.Read originalRead=MobiMindPrivateFiles.read(path,16384,true);
        byte[] originalJournal=originalRead.bytes;
        JSONObject old=parseJournal(originalJournal);String generation=old.getString("generation"),socket=old.getString("socket"),name=old.getString("display_name");
        if(!isUuid(generation)||!("hepta-bg-"+generation).equals(socket)||!socket.equals(name))throw new IOException("旧后台租约身份无效");
        int id=old.getInt("display_id");long expiry=old.getLong("expires_elapsed_ms");
        ProfileTarget target=journalProfileTarget(old);PublicOwnGroupPolicy.Scope publicScope=journalPublicScope(old);
        if(publicScope!=null&&target!=null&&target.profile.userId==10&&prelaunchCheck!=null
                &&(id==-1&&Boolean.FALSE.equals(old.get("profile_launch_attempted"))
                    ||id>1&&Boolean.TRUE.equals(old.get("profile_launch_attempted")))&&"CLEANUP_UNKNOWN".equals(old.getString("state"))
                &&readBootCount(context)==old.getInt("boot_count")&&expiry<Long.MAX_VALUE-2000
                &&SystemClock.elapsedRealtime()>expiry+2000){
            // The normal UI epoch, serial recovery writer and drained service exclude Start/close.
            // Do not send even an old-broker close command in this read-only recovery branch.
            prelaunchCheck.check();originalRead.unchangedPath();
            PublicProfileRecoveryClient.Receipt receipt=PublicProfileRecoveryClient.collect(context,originalRead,prelaunchCheck);
            receipt.persist(context);final JSONObject verifiedEvidence=receipt.evidence();
            prelaunchCheck.check();root.unchanged(context);receipt.requireOriginals(true);originalRead.unchangedPath();
            byte[] current=MobiMindPrivateFiles.read(path,16384,true).bytes;
            if(!java.util.Arrays.equals(originalJournal,current)||!receipt.request.journalSha256.equals(HeptaAccessibilityService.sha(current))
                    ||receipt.request.displayId!=id||!displayAbsent(context,id,name))throw new IOException("公共恢复期间原租约或显示状态发生变化");
            receipt.request.requireFence(SystemClock.elapsedRealtime(),readBootCount(context));
            prelaunchCheck.check();root.unchanged(context);originalRead.unchangedPath();
            // Commit only the background lease. All original failure files and independent leases remain.
            Os.remove(path.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
            return new Cleanup(true,verifiedEvidence,null,null,receipt);
        }
        if(publicScope!=null&&target==null&&prelaunchCheck!=null&&(id>1||id==-1)
                &&journalRequiresPersonalNotes(old,publicScope)&&"CLEANUP_UNKNOWN".equals(old.getString("state"))
                &&readBootCount(context)==old.getInt("boot_count")&&expiry<Long.MAX_VALUE-2000
                &&SystemClock.elapsedRealtime()>expiry+2000){
            // No close, display, task, package or process mutation enters this branch.
            prelaunchCheck.check();originalRead.unchangedPath();
            PublicPersonalNotesRecoveryClient.Receipt receipt=PublicPersonalNotesRecoveryClient.collect(context,originalRead,prelaunchCheck);
            receipt.persist(context);final JSONObject verifiedEvidence=receipt.evidence();
            prelaunchCheck.check();root.unchanged(context);receipt.requireOriginals(true);originalRead.unchangedPath();
            byte[] current=MobiMindPrivateFiles.read(path,16384,true).bytes;
            if(!java.util.Arrays.equals(originalJournal,current)||!receipt.request.journalSha256.equals(HeptaAccessibilityService.sha(current))
                    ||receipt.request.displayId!=id||!displayAbsent(context,id,name))
                throw new IOException("备忘录缺席恢复期间原租约或显示状态发生变化");
            receipt.request.requireFence(SystemClock.elapsedRealtime(),readBootCount(context));
            prelaunchCheck.check();root.unchanged(context);receipt.requireOriginals(true);originalRead.unchangedPath();
            // Only this CAS-bound active lease is retired. Its failed task, cleanup and
            // original control-session bytes have already been durably archived.
            Os.remove(path.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
            return new Cleanup(true,verifiedEvidence,null,null,null,receipt);
        }
        if(journalRequiresWebHelper(old))return reconcileWebHelper(context,root,path,originalRead,old,prelaunchCheck);
        int recoveryVersion=publicScope==null?(target==null?BrokerProtocol.VERSION:BrokerProtocol.PROFILE_VERSION)
                :(target==null?BrokerProtocol.PUBLIC_OWN_GROUP_VERSION:BrokerProtocol.PUBLIC_OWN_GROUP_PROFILE_VERSION);
        JSONObject closeRequest=new JSONObject().put("version",recoveryVersion)
                .put("request_id",UUID.randomUUID().toString()).put("generation",generation)
                .put("deadline_elapsed_ms",SystemClock.elapsedRealtime()+3500).put("op","close");
        if(target!=null)closeRequest.put("target_sha256",target.sha256);
        if(publicScope!=null)closeRequest.put("display_scope_sha256",publicScope.sha256);
        JSONObject response=null,profileCleanup=null;boolean released=false,connectionUnavailable=false;
        try{response=exchange(socket,generation,closeRequest,4000);
            released=response.getBoolean("ok")&&"RELEASED".equals(response.getString("state"));
            if(response.getInt("display_id")>0)id=response.getInt("display_id");
            if(released&&target!=null)profileCleanup=checkedProfileCleanup(response,target,publicScope,generation,id,old.getBoolean("profile_launch_attempted"));
            if(released&&journalRequiresPersonalNotes(old,publicScope))
                checkedPersonalNotesCleanup(response,publicScope,generation,id);
        }catch(ConnectionUnavailable absent){connectionUnavailable=true;/* No fallback for an invalid/authentication-failed response. */}
        int currentBoot=readBootCount(context),oldBoot=old.getInt("boot_count");
        boolean newBoot=currentBoot>=0&&oldBoot>=0&&currentBoot!=oldBoot;
        boolean noLateCreate=newBoot||SystemClock.elapsedRealtime()>expiry+2000;
        if(!released&&connectionUnavailable&&publicScope==null&&target!=null&&prelaunchCheck!=null&&noLateCreate
                &&id==-1&&Boolean.FALSE.equals(old.get("profile_launch_attempted"))){
            prelaunchCheck.check();
            ProfileRecoveryClient.Receipt receipt=ProfileRecoveryClient.collect(context,originalJournal,prelaunchCheck);
            // Preserve the exact old lease and the distinct proof before retiring only this journal.
            receipt.persist(context);
            final JSONObject verifiedEvidence=receipt.evidence(); // All receipt IO/validation precedes retirement.
            prelaunchCheck.check();root.unchanged(context);
            byte[] currentJournal=MobiMindPrivateFiles.read(path,16384,true).bytes;
            if(!java.util.Arrays.equals(originalJournal,currentJournal)
                    ||!receipt.request.journalSha256.equals(HeptaAccessibilityService.sha(currentJournal))
                    ||!generation.equals(parseJournal(currentJournal).getString("generation"))
                    ||!displayAbsent(context,-1,name))throw new IOException("恢复期间原租约或显示状态发生变化");
            receipt.request.requireFence(SystemClock.elapsedRealtime(),readBootCount(context));
            prelaunchCheck.check();root.unchanged(context);
            // No task result, cleanup report, or broker diagnostic is rewritten by recovery.
            Os.remove(path.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
            return new Cleanup(true,verifiedEvidence,receipt);
        }
        if(!released&&connectionUnavailable&&publicScope==null&&target!=null&&prelaunchCheck!=null&&noLateCreate
                &&id>0&&Boolean.TRUE.equals(old.get("profile_launch_attempted"))
                &&"CLEANUP_UNKNOWN".equals(old.getString("state"))){
            prelaunchCheck.check();
            ProfilePostlaunchRecoveryClient.Receipt receipt=ProfilePostlaunchRecoveryClient.collect(context,originalJournal,prelaunchCheck);
            receipt.persist(context);
            final JSONObject verifiedEvidence=receipt.evidence();
            prelaunchCheck.check();root.unchanged(context);
            byte[] currentJournal=MobiMindPrivateFiles.read(path,16384,true).bytes;
            if(!java.util.Arrays.equals(originalJournal,currentJournal)
                    ||!receipt.request.journalSha256.equals(HeptaAccessibilityService.sha(currentJournal))
                    ||!generation.equals(parseJournal(currentJournal).getString("generation"))
                    ||!displayAbsent(context,id,name))throw new IOException("已启动恢复期间原租约或显示状态发生变化");
            receipt.request.requireFence(SystemClock.elapsedRealtime(),readBootCount(context));
            prelaunchCheck.check();root.unchanged(context);
            // A distinct postlaunch absence proof retires only this exact journal, never the old task result.
            Os.remove(path.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
            return new Cleanup(true,verifiedEvidence,null,receipt);
        }
        boolean ownedTaskRetirement=ownedTaskRetirementRequired(old);
        boolean known=(released||(!ownedTaskRetirement&&noLateCreate))&&displayAbsent(context,id,name);
        JSONObject evidence=new JSONObject().put("schema","hepta.background-reconcile.v1").put("generation",generation)
                .put("cleanup_known",known).put("broker_released",released).put("boot_changed",newBoot)
                .put("owned_task_retirement_required",ownedTaskRetirement)
                .put("no_late_create",noLateCreate).put("display_absence_observed",displayAbsent(context,id,name))
                .put("automatic_resume",false).put("broker_response",response==null?JSONObject.NULL:response);
        if(known&&target!=null){if(profileCleanup==null)throw new IOException("profile cleanup proof missing");profileCleanup.put("display_absence_observed",true);evidence.put("profile_cleanup",profileCleanup);}
        if(known){root.unchanged(context);if(!generation.equals(readJournal(path).getString("generation")))throw new IOException("清理期间后台租约发生变化");
            Os.remove(path.getPath());MobiMindPrivateFiles.syncDirectory(root.path);}
        return new Cleanup(known,evidence);
    }
    /** Old journals retain their old contract; new owned-task leases never infer recents absence. */

    private static boolean journalRequiresWebHelper(JSONObject old)throws Exception{
        if(!old.has("web_helper_task_retirement_required"))return false;
        if(!Boolean.TRUE.equals(old.get("web_helper_task_retirement_required"))
                ||!Boolean.TRUE.equals(old.get("owned_task_retirement_required"))
                ||journalProfileTarget(old)!=null||journalPublicScope(old)!=null)
            throw new IOException("WEB_RETIRED_JOURNAL_DOMAIN");
        JSONObject selected=old.getJSONObject("selection");
        JSONArray allowed=selected.getJSONArray("allowed_packages");
        if(allowed.length()!=1||!org.trillionnium.hepta.background.WebHelperOwnedTask.PACKAGE.equals(allowed.getString(0))
                ||!org.trillionnium.hepta.background.WebHelperOwnedTask.PACKAGE.equals(selected.getString("bootstrap_package")))
            throw new IOException("WEB_RETIRED_JOURNAL_HELPER");
        return true;
    }
    /** Ordinary recovery closes the held old broker; it never reconstructs task authority from the journal. */
    private static Cleanup reconcileWebHelper(Context context,QualificationScopeConfig.FilesRoot root,File path,
            MobiMindPrivateFiles.Read original,JSONObject old,ReconciliationCheck check)throws Exception{
        String generation=old.getString("generation"),socket=old.getString("socket"),name=old.getString("display_name");
        int display=old.getInt("display_id");
        if(check==null||!journalRequiresWebHelper(old)||display<=1||!"CLEANUP_UNKNOWN".equals(old.getString("state"))
                ||readBootCount(context)!=old.getInt("boot_count")||android.os.Process.myUid()!=old.getInt("app_uid"))
            throw new IOException("WEB_RETAINED_RECOVERY_RESERVATION");
        check.check();root.unchanged(context);original.unchangedPath();
        int uid=context.getPackageManager().getApplicationInfo(org.trillionnium.hepta.background.WebHelperOwnedTask.PACKAGE,0).uid;
        if(uid<10000||uid>=100000||uid==android.os.Process.myUid())throw new IOException("WEB_RETAINED_HELPER_UID");
        long began=SystemClock.elapsedRealtime();String requestId=UUID.randomUUID().toString();
        JSONObject request=new JSONObject().put("version",BrokerProtocol.VERSION).put("request_id",requestId)
                .put("generation",generation).put("deadline_elapsed_ms",began+3500).put("op","close");
        File archive=new File(root.path,"web-retained-close-"+generation+"-"+requestId+".json");
        JSONObject before=new JSONObject().put("schema","hepta.webhelper-retained-close-original.v1")
                .put("original_journal_sha256",HeptaAccessibilityService.sha(original.bytes))
                .put("original_journal",new JSONObject(new String(original.bytes,StandardCharsets.UTF_8)))
                .put("request",request).put("business_admission_resumed",false);
        MobiMindPrivateFiles.writeNew(archive,before.toString().getBytes(StandardCharsets.UTF_8));MobiMindPrivateFiles.syncDirectory(root.path);
        check.check();original.unchangedPath();
        JSONObject response=exchange(socket,generation,request,4000);
        JSONObject proof=org.trillionnium.hepta.background.WebHelperWindowProof.retainedCleanup(
                response,generation,requestId,display,uid,began,request.getLong("deadline_elapsed_ms"));
        check.check();root.unchanged(context);original.unchangedPath();
        boolean absent=displayAbsent(context,display,name);
        if(!absent||readBootCount(context)!=old.getInt("boot_count")
                ||!java.util.Arrays.equals(original.bytes,MobiMindPrivateFiles.read(path,16384,true).bytes))
            throw new IOException("WEB_RETAINED_RECOVERY_COMMIT_CHANGED");
        JSONObject evidence=new JSONObject().put("schema","hepta.webhelper-retained-reconcile.v1")
                .put("generation",generation).put("cleanup_known",true).put("original_cleanup_state","CLEANUP_UNKNOWN")
                .put("original_journal_sha256",HeptaAccessibilityService.sha(original.bytes))
                .put("original_archive",archive.getName()).put("broker_response",response).put("web_helper_cleanup",proof)
                .put("started_elapsed_ms",began).put("deadline_elapsed_ms",request.getLong("deadline_elapsed_ms"))
                .put("display_absence_observed",true).put("automatic_resume",false);
        File result=new File(root.path,"web-retained-close-"+generation+"-"+requestId+"-result.json");
        MobiMindPrivateFiles.writeNew(result,evidence.toString().getBytes(StandardCharsets.UTF_8));MobiMindPrivateFiles.syncDirectory(root.path);
        check.check();root.unchanged(context);original.unchangedPath();
        if(!displayAbsent(context,display,name))throw new IOException("WEB_RETAINED_RECOVERY_DISPLAY_REAPPEARED");
        Os.remove(path.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
        return new Cleanup(true,evidence);
    }

    private static boolean ownedTaskRetirementRequired(JSONObject journal)throws Exception{
        if(journalProfileTarget(journal)!=null)return true;
        if(!journal.has("owned_task_retirement_required"))return false;
        Object required=journal.get("owned_task_retirement_required");
        if(!(required instanceof Boolean))throw new IOException("后台任务退休要求不是严格布尔值");
        return ((Boolean)required).booleanValue();
    }
    private static ProfileTarget journalProfileTarget(JSONObject journal)throws Exception{
        if(!journal.has("profile_target_wire")){
            JSONObject selection=journal.optJSONObject("selection");
            if(journal.has("profile_target_sha256")||journal.has("profile_isolation_required")||journal.has("profile_launch_attempted")
                    ||(selection!=null&&(selection.has("profile_target_wire")||selection.has("profile_target_sha256"))))
                throw new IOException("profile journal is incomplete");
            return null;
        }
        ProfileTarget target=ProfileTarget.fromWire(journal.getString("profile_target_wire"));
        if(!target.sha256.equals(journal.getString("profile_target_sha256"))
                ||!Boolean.TRUE.equals(journal.get("profile_isolation_required"))
                ||!Boolean.TRUE.equals(journal.get("owned_task_retirement_required"))
                ||!(journal.get("profile_launch_attempted") instanceof Boolean))throw new IOException("profile journal scope differs");
        JSONObject selection=journal.getJSONObject("selection");
        if(!target.wire().equals(selection.getString("profile_target_wire"))
                ||!target.sha256.equals(selection.getString("profile_target_sha256")))throw new IOException("profile journal Selection differs");
        return target;
    }
    private static PublicOwnGroupPolicy.Scope journalPublicScope(JSONObject journal)throws Exception{
        if(!journal.has("public_own_group_scope_wire")){
            if(journal.has("public_own_group_scope_sha256")||journal.has("public_own_group_experimental")
                    ||journal.has("public_scope_serialization_grants_authority"))throw new IOException("PUBLIC_SCOPE_JOURNAL_INCOMPLETE");
            return null;
        }
        PublicOwnGroupPolicy.Scope scope=PublicOwnGroupPolicy.Scope.fromWire(journal.getString("public_own_group_scope_wire"));
        scope.requireConfig(strictInt(journal,"app_uid"),journal.getString("generation"),strictLong(journal,"expires_elapsed_ms"),journalProfileTarget(journal));
        if(!scope.sha256.equals(journal.getString("public_own_group_scope_sha256"))
                ||!scope.taskId.equals(journal.getString("task_id"))||!scope.ownerSha256.equals(journal.getString("owner_sha256"))
                ||scope.createdElapsedMs!=strictLong(journal,"created_elapsed_ms")||scope.bootCount!=strictInt(journal,"boot_count")
                ||!Boolean.TRUE.equals(journal.get("public_own_group_experimental"))
                ||!Boolean.FALSE.equals(journal.get("public_scope_serialization_grants_authority"))
                ||!Boolean.TRUE.equals(journal.get("owned_task_retirement_required")))throw new IOException("PUBLIC_SCOPE_JOURNAL_BINDING_INVALID");
        return scope;
    }
    private static JSONObject readJournal(File file)throws Exception{
        return parseJournal(MobiMindPrivateFiles.read(file,16384,true).bytes);
    }
    private static boolean journalRequiresPersonalNotes(JSONObject journal,PublicOwnGroupPolicy.Scope scope)throws Exception{
        if(scope==null||scope.targetUserId!=0){
            if(journal.has("personal_notes_retirement_required"))throw new IOException("NOTES_JOURNAL_SCOPE_INVALID");
            return false;
        }
        JSONObject selection=journal.getJSONObject("selection");
        boolean expected="com.motorola.stylus".equals(selection.getString("bootstrap_package"));
        if(expected){
            JSONArray allowed=selection.getJSONArray("allowed_packages");
            if(allowed.length()!=1||!"com.motorola.stylus".equals(allowed.get(0))
                    ||!"public_own_group_personal_no_credentials_v1".equals(selection.getString("display_scope_mode"))
                    ||!Boolean.TRUE.equals(journal.get("personal_notes_retirement_required")))
                throw new IOException("NOTES_JOURNAL_TASK_BINDING_INVALID");
        }else if(journal.has("personal_notes_retirement_required"))throw new IOException("NOTES_JOURNAL_SCOPE_INVALID");
        return expected;
    }
    private static JSONObject parseJournal(byte[] bytes)throws Exception{
        JSONObject value=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
        if(!SCHEMA.equals(value.getString("schema"))||value.getInt("app_uid")!=android.os.Process.myUid())throw new IOException("后台租约格式或应用 UID 不匹配");
        long created=value.getLong("created_elapsed_ms"),expiry=value.getLong("expires_elapsed_ms");
        if(created<0||expiry<=created||expiry-created!=TTL_MS)throw new IOException("后台租约截止时间无效");
        journalProfileTarget(value);PublicOwnGroupPolicy.Scope publicScope=journalPublicScope(value);
        journalRequiresPersonalNotes(value,publicScope);
        RetainedProfileCleanupClient.configured(value);
        return value;
    }
    private static boolean displayAbsent(Context context,int id,String name){
        DisplayManager manager=(DisplayManager)context.getSystemService(Context.DISPLAY_SERVICE);
        if(manager==null)return false;
        Display[] displays=manager.getDisplays();if(displays==null)return false;
        if(id>0&&manager.getDisplay(id)!=null)return false;
        for(Display display:displays)if(display==null||name.equals(display.getName()))return false;
        return true;
    }
    private static int readBootCount(Context context){try{return Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT);}catch(Exception unknown){return -1;}}
    private static boolean isUuid(String value){return value!=null&&value.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    private static void checkPackage(String value){if(value==null||value.length()>255||!value.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+")
                ||"org.trillionnium.hepta.local".equals(value)||"com.android.systemui".equals(value)||"com.android.shell".equals(value))throw new IllegalArgumentException("后台应用包名无效或不允许");}
    private static String join(List<String> values){StringBuilder out=new StringBuilder();for(String value:values){if(out.length()>0)out.append(',');out.append(value);}return out.toString();}
    private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
}
