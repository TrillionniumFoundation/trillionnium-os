package org.trillionnium.hepta.local;

import org.trillionnium.hepta.background.GeneralAppCalendarRoundedScope;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import android.view.Display;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.trillionnium.hepta.background.BrokerProtocol;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.GeneralAppTaskIntent;
import org.trillionnium.hepta.background.PublicOwnGroupPolicy;
import org.trillionnium.hepta.background.WindowOwnership;

/** Existing v4/v5 resource lifecycle beneath a separately authorized general
 * App task. Original installation types remain distinct. No lifecycle RPC grants AX actions. */
final class GeneralAppResource {
    interface Owner {void requireCurrent();boolean cancelled();default void completedBrokerReady(GeneralAppResource resource){}}

        final GeneralAppPreferences.Selection selected;
        final String task,generation,nonce;
        final Owner owner;final GeneralAppTaskIntent intent;final String authorizationSha256;
        final LocalProbeApplication app;boolean modelBeginAttempted;LocalInference.TaskCleanup modelCleanup;
        final QualificationScopeConfig.FilesRoot files;
        final File directory,journal;
        final long created,expires;
        final int boot;
        final PublicOwnGroupPolicy.Scope scope;
        final Object scopeOwner=new Object();final PublicOwnGroupPolicy.LiveLease live;
        volatile String state="RESERVED";volatile int display=-1;volatile boolean spawned,launchAttempted,closing;
        JSONObject last;Process broker;Thread drain;
        private NormalCleanupReply normalCleanupReply;
        private GeneralAppPermissionPreparation permissionBinding;
        private final GeneralAppOwnerPreselection ownerPreselection;
        private volatile boolean permissionPreparing;
        private final java.util.IdentityHashMap<org.trillionnium.hepta.background.PermissionWindowObservation,Boolean> permissionProofs=
                new java.util.IdentityHashMap<org.trillionnium.hepta.background.PermissionWindowObservation,Boolean>();
        private static final int BROKER_OUTPUT_LIMIT=2097152;
        final BrokerOutput output=new BrokerOutput();
        volatile boolean outputStreamOpened,outputStreamSynced,outputStreamClosed,outputStreamIdentityChecked,outputDrainFinished;
        volatile long outputStreamBytes;volatile String outputPersistenceFailure,drainReceiptFailure;
        private volatile boolean taskTerminalPublished,taskTerminalKnown,drainFinalized;
        private final java.util.concurrent.atomic.AtomicBoolean completionNotified=new java.util.concurrent.atomic.AtomicBoolean();
        JSONObject firstCreateFailure;boolean firstCreateFailureSaved;String firstCreateFailureWriteFailure;
        private volatile org.trillionnium.hepta.background.GeneralAppStartupTrace startupDiagnostic;
        GeneralAppResource(LocalProbeApplication app,GeneralAppPreferences.Selection selected,String task,Owner owner,GeneralAppTaskIntent intent,String authorizationSha256)throws Exception{
            this(app,selected,task,owner,intent,authorizationSha256,null);
        }
        GeneralAppResource(LocalProbeApplication app,GeneralAppPreferences.Selection selected,String task,Owner owner,GeneralAppTaskIntent intent,String authorizationSha256,GeneralAppOwnerPreselection early)throws Exception{
            if(early!=null&&(early.run!=owner||!task.equals(early.run.task)||intent!=early.run.intent))throw new IllegalStateException("OWNER_PRESELECTION_RESOURCE_OWNER");
            ownerPreselection=early;
            GeneralAppContactsRouting.requireOrdinaryTarget(selected==null?null:selected.target);
            this.app=app;this.selected=selected;this.task=task;this.owner=owner;this.intent=intent;this.authorizationSha256=authorizationSha256;
            files=new QualificationScopeConfig.FilesRoot(app);journal=new File(files.path,GeneralAppContract.JOURNAL);
            if(MobiMindPrivateFiles.exists(journal))throw new IllegalStateException("上次所选应用会话仍未退出");
            File parent=MobiMindPrivateFiles.directory(new File(files.path,"general-app-v1"),false);
            directory=MobiMindPrivateFiles.directory(new File(parent,task),true);
            generation=early==null?UUID.randomUUID().toString():early.generation;created=SystemClock.elapsedRealtime();expires=Math.addExact(created,intent.budget.ttlMs);
            boot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT);
            if(early!=null&&boot!=early.boot)throw new IllegalStateException("OWNER_PRESELECTION_RESOURCE_BOOT");
            scope=new PublicOwnGroupPolicy.Scope(task,intent.ownerSha256,generation,android.os.Process.myUid(),selected.target,created,expires,boot);
            live=new PublicOwnGroupPolicy.LiveLease(scopeOwner,scope);
            byte[] random=new byte[32];new SecureRandom().nextBytes(random);StringBuilder n=new StringBuilder();for(byte b:random)n.append(String.format(java.util.Locale.ROOT,"%02x",b&255));nonce=n.toString();
            MobiMindPrivateFiles.writeNew(new File(directory,"cleanup.key"),nonce.getBytes(StandardCharsets.US_ASCII));save(true);
        }
        JSONObject record()throws Exception{JSONObject value=new JSONObject().put("schema",intent.explicitBudget?GeneralAppContract.BUDGET_SCHEMA:GeneralAppContract.SCHEMA).put("capability",GeneralAppTaskIntent.CAPABILITY)
                .put("task_id",task).put("generation",generation).put("owner_uid",android.os.Process.myUid()).put("boot_count",boot)
                .put("created_elapsed_ms",created).put("expires_elapsed_ms",expires).put("choice_wire",selected.choice.wire())
                .put("target_wire",selected.target.wire()).put("target_sha256",selected.target.sha256)
                .put("scope_wire",scope.wire()).put("scope_sha256",scope.sha256).put("state",state)
                .put("spawn_attempted",spawned).put("launch_attempted",launchAttempted).put("display_id",display)
                .put("last_response",last==null?JSONObject.NULL:new JSONObject(last.toString()))
                .put("owner_instruction",intent.owner).put("owner_sha256",intent.ownerSha256).put("intent_sha256",intent.sha256)
                .put("authorization_sha256",authorizationSha256).put("model_begin_attempted",modelBeginAttempted)
                .put("model_cleanup",modelCleanup==null?JSONObject.NULL:modelEvidence(modelCleanup))
                .put("retained_nonce_sha256",GeneralAppContract.sha(nonce.getBytes(StandardCharsets.US_ASCII)));
            if(intent.explicitBudget)value.put("budget_id",intent.budget.id).put("budget_sha256",intent.budget.sha256);
            return value;
        }
        synchronized void save(boolean fresh)throws Exception{
            files.unchanged(app);byte[] bytes=record().toString().getBytes(StandardCharsets.UTF_8);new GeneralAppContract.Lease(bytes,android.os.Process.myUid());
            if(fresh){MobiMindPrivateFiles.writeNew(journal,bytes);return;}
            GeneralAppContract.Lease before=GeneralAppSession.pending(app);if(!generation.equals(before.generation)||!task.equals(before.task)||before.created!=created||before.expires!=expires
                    ||!intent.sha256.equals(before.intent.sha256))throw new IllegalStateException("所选应用会话归属已变化");
            File tmp=new File(files.path,GeneralAppContract.JOURNAL+"."+UUID.randomUUID().toString()+".pending");
            MobiMindPrivateFiles.writeNew(tmp,bytes);Os.rename(tmp.getPath(),journal.getPath());MobiMindPrivateFiles.syncDirectory(files.path);
        }
        void requireReadActive(){
            owner.requireCurrent();
            if(closing||!"ACTIVE".equals(state)||owner.cancelled()||SystemClock.elapsedRealtime()>=expires)
                throw new IllegalStateException("所选应用会话已停止或过期");
        }
        void start()throws Exception{start(null);}
        void start(GeneralAppPermissionPreparation permission)throws Exception{
            owner.requireCurrent();
            if(permission!=null){
                if(permissionBinding!=null||permission.resource!=this)throw new IllegalStateException("GENERAL_PERMISSION_RESOURCE_CHANGED");
                permissionBinding=permission;permission.begin();
            }
            File apk=new File(app.getApplicationInfo().sourceDir).getCanonicalFile();if(!apk.isFile())throw new IllegalStateException("当前安装不可核验");
            String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.BackgroundDisplayBroker"
                    +" --socket "+quote("hepta-bg-"+generation)+" --owner-uid "+android.os.Process.myUid()+" --generation "+quote(generation)
                    +" --allowed-packages "+quote(selected.target.packageName)+(selected.choice.known()?" --profile-target ":" --explicit-profile-target-v2 ")+quote(selected.target.wire())
                    +" --public-own-group-scope "+quote(scope.wire())+" --general-app-lease-v1 "+quote(selected.choice.wire())+" --retained-cleanup-token-sha256 "+quote(GeneralAppContract.sha(nonce.getBytes(StandardCharsets.US_ASCII)))
                    +" --ttl-ms "+intent.budget.ttlMs+" --expires-elapsed-ms "+expires;
            owner.requireCurrent();
            state="STARTING";spawned=true;save(false);owner.requireCurrent();
            broker=ownerPreselection==null?new ProcessBuilder("su","-c",command).redirectErrorStream(true).start():ownerPreselection.adopt(this);
            drain=new Thread(this::drainBrokerOutput,"hepta-general-app-broker-output");drain.setDaemon(true);drain.start();
            if(ownerPreselection!=null)ownerPreselection.transfer(this,new String[]{
                    "--socket","hepta-bg-"+generation,"--owner-uid",Integer.toString(android.os.Process.myUid()),
                    "--generation",generation,"--allowed-packages",selected.target.packageName,
                    selected.choice.known()?"--profile-target":"--explicit-profile-target-v2",selected.target.wire(),
                    "--public-own-group-scope",scope.wire(),"--general-app-lease-v1",selected.choice.wire(),
                    "--retained-cleanup-token-sha256",GeneralAppContract.sha(nonce.getBytes(StandardCharsets.US_ASCII)),
                    "--ttl-ms",Long.toString(intent.budget.ttlMs),"--expires-elapsed-ms",Long.toString(expires)});
            long until=SystemClock.elapsedRealtime()+4500;
            while(true){
                if(owner.cancelled())throw new IllegalStateException("所选应用任务已停止");
                try{rpc("create",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+7000),false);break;}
                catch(BackgroundSession.ConnectionUnavailable noWrite){if(SystemClock.elapsedRealtime()>=until)throw noWrite;Thread.sleep(80);}
            }
            requireReadActive();save(false);launchAttempted=true;save(false);
            beginStartupDiagnostics();
            if(permission==null){
                org.trillionnium.hepta.background.GeneralAppLaunchBudget.Plan launchPlan=
                        org.trillionnium.hepta.background.GeneralAppLaunchBudget.choose(this,selected.choice,scope,SystemClock.elapsedRealtime());
                rpc("launch",-1,-1,launchPlan.deadline,false,launchPlan);
            }
            else{
                permissionPreparing=true;
                permissionRpc(permission,"prepare",-1,-1,owner::cancelled,Math.min(permission.deadline,SystemClock.elapsedRealtime()+9500));
            }
            save(false);
        }
        boolean permissionPreparing(GeneralAppPermissionPreparation expected){return permissionBinding==expected&&permissionPreparing;}
        void requirePermissionPreparationActive(GeneralAppPermissionPreparation expected){
            requireReadActive();
            if(expected==null||permissionBinding!=expected||expected.resource!=this||!permissionPreparing||!launchAttempted
                    ||!(selected.target instanceof ProfileTarget)||!ProfileTarget.CTRIP.equals(selected.target.packageName))
                throw new IllegalStateException("GENERAL_PERMISSION_PREPARATION_NOT_ACTIVE");
        }
        private JSONObject permissionRpc(GeneralAppPermissionPreparation expected,String operation,int window,int taskId,
                HeptaAccessibilityService.Cancellation cancellation,long originalDeadline)throws Exception{
            requirePermissionPreparationActive(expected);expected.requireWorker();
            long now=SystemClock.elapsedRealtime(),bound="prepare".equals(operation)?9500:7000;
            if(cancellation==null||cancellation.isCancelled()||now>Long.MAX_VALUE-bound||originalDeadline<=now)
                throw new IllegalStateException("GENERAL_PERMISSION_REQUEST_EXPIRED");
            long deadline=Math.min(Math.min(expected.deadline,originalDeadline),Math.min(expires,now+bound));
            JSONObject request=new JSONObject().put("version",org.trillionnium.hepta.background.GeneralAppPermissionRequest.VERSION)
                    .put("op",operation).put("request_id",UUID.randomUUID().toString()).put("generation",generation)
                    .put("deadline_elapsed_ms",deadline).put("package",selected.target.packageName)
                    .put("target_sha256",selected.target.sha256).put("display_scope_sha256",scope.sha256)
                    .put("owner_task_id",this.task).put("owner_sha256",intent.ownerSha256).put("authorization_sha256",authorizationSha256)
                    .put("owner_goal_sha256",expected.goal.contractSha256).put("preparation_id",expected.id)
                    .put("preparation_started_elapsed_ms",expected.started).put("preparation_deadline_elapsed_ms",expected.deadline);
            if(expected.runtimeHandoffRequested())request.put("controller_runtime_handoff",
                    org.trillionnium.hepta.background.GeneralAppPermissionRequest.RUNTIME_HANDOFF);
            if("prepare".equals(operation))request.put("controller_ui_locator",expected.locator.wire());
            if("permission_window".equals(operation))request.put("window_id",window).put("task_id",taskId);
            BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
            BackgroundSession.RootRpcReply actual=BackgroundSession.exchangeGeneralPermissionWithPeer("hepta-bg-"+generation,generation,
                    request,(int)Math.min(10000,deadline-now+500),cancellation,selected.choice);
            JSONObject response=acceptResponse(actual,request,false);
            requirePermissionPreparationActive(expected);expected.requireCurrent();
            requireWindowReadReturn(SystemClock.elapsedRealtime(),deadline);
            if(cancellation.isCancelled())throw new IllegalStateException("GENERAL_PERMISSION_REQUEST_CANCELLED");
            if(expected.runtimeHandoffRequested()){
                JSONObject handoff=ownerPreselection==null?BackgroundSession.requireControllerRuntimeObservation(response,expected.locator,generation,scope,
                        display,created,expected.id,expected.deadline):
                        BackgroundSession.requirePreselectedControllerRuntimeObservation(response,ownerPreselection,this,expected.id,expected.deadline);
                expected.observeRuntimeHandoff(handoff,"prepare".equals(operation));
            }else BackgroundSession.requireControllerUiObservation(response,expected.locator,generation,scope,display,created);
            if(!"prepare_done".equals(operation)&&!Boolean.TRUE.equals(response.get("profile_permission_preparing")))
                throw new IllegalStateException("GENERAL_PERMISSION_STAGE_CHANGED");
            return response;
        }
        String readPermissionPreparation(GeneralAppPermissionPreparation expected,HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
            String value=permissionRpc(expected,"prepare_state",-1,-1,cancel,originalDeadline).getString("profile_permission_preparation_state");
            if(!java.util.Arrays.asList("APP_READY","PERMISSION_PENDING","WAITING").contains(value))
                throw new IllegalStateException("GENERAL_PERMISSION_STATE_UNVERIFIED");return value;
        }
        String confirmPermissionPreparation(GeneralAppPermissionPreparation expected,HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
            JSONObject response=permissionRpc(expected,"prepare_done",-1,-1,cancel,originalDeadline);
            String value=response.getString("profile_permission_preparation_state");
            if(!Boolean.FALSE.equals(response.get("dispatched")))throw new IllegalStateException("GENERAL_PERMISSION_CONFIRMATION_NOT_READ_ONLY");
            if(Boolean.TRUE.equals(response.get("profile_permission_preparing"))){
                if(Boolean.TRUE.equals(response.get("profile_confirmation_deferred"))&&value.equals(response.getString("profile_confirmation_sample"))
                        &&("WAITING".equals(value)||"PERMISSION_PENDING".equals(value)))return value;
                throw new IllegalStateException("GENERAL_PERMISSION_CONFIRMATION_UNKNOWN");
            }
            if(!Boolean.FALSE.equals(response.get("profile_permission_preparing"))||!"COMPLETE".equals(value)
                    ||!"APP_READY".equals(response.getString("profile_confirmation_sample")))
                throw new IllegalStateException("GENERAL_PERMISSION_ORDINARY_APP_NOT_CONFIRMED");
            permissionPreparing=false;synchronized(permissionProofs){permissionProofs.clear();}return value;
        }
        private PublicOwnGroupPolicy.Readback currentPermissionPolicy()throws Exception{
            PublicOwnGroupPolicy.AppDisplay actual=appDisplay(display);
            return live.current(scopeOwner,SystemClock.elapsedRealtime(),actual);
        }
        org.trillionnium.hepta.background.PermissionWindowObservation verifyPermissionWindow(GeneralAppPermissionPreparation expected,
                int window,int taskId,HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
            requirePermissionPreparationActive(expected);long begun=SystemClock.elapsedRealtime();
            if(begun>Long.MAX_VALUE-7000)throw new IllegalStateException("GENERAL_PERMISSION_WINDOW_CLOCK");
            long deadline=Math.min(Math.min(expected.deadline,originalDeadline),Math.min(expires,begun+7000));
            JSONObject response=permissionRpc(expected,"permission_window",window,taskId,cancel,deadline);
            org.trillionnium.hepta.background.PermissionWindowObservation proof=
                    org.trillionnium.hepta.background.PermissionWindowObservation.fromWire(response.getString("permission_window_wire"),selected.target);
            PublicOwnGroupPolicy.Readback policy=currentPermissionPolicy();long now=SystemClock.elapsedRealtime();
            requireWindowReadReturn(now,deadline);
            proof.requireMatches(selected.target,generation,display,window,taskId,now);proof.requireMode(scope,policy,now);
            if(proof.observedElapsedMs<begun||proof.expiresElapsedMs>deadline||cancel.isCancelled())
                throw new IllegalStateException("GENERAL_PERMISSION_WINDOW_PROVENANCE");
            synchronized(permissionProofs){
                if(permissionProofs.size()>=BrokerProtocol.MAX_PROFILE_REQUEST_IDS)throw new IllegalStateException("GENERAL_PERMISSION_PROOF_LIMIT");
                permissionProofs.put(proof,Boolean.TRUE);
            }
            return proof;
        }
        void requirePermissionWindow(GeneralAppPermissionPreparation expected,
                org.trillionnium.hepta.background.PermissionWindowObservation proof,long observedNow){
            requirePermissionPreparationActive(expected);
            synchronized(permissionProofs){if(proof==null||!permissionProofs.containsKey(proof))
                throw new IllegalStateException("GENERAL_PERMISSION_AUTHENTICATED_OBJECT_REQUIRED");}
            try{
                PublicOwnGroupPolicy.Readback policy=currentPermissionPolicy();long now=SystemClock.elapsedRealtime();
                if(observedNow<0||observedNow>now||now>=expected.deadline)throw new IllegalStateException("GENERAL_PERMISSION_PROOF_CLOCK");
                proof.requireMatches(selected.target,generation,display,proof.windowId,proof.taskId,now);proof.requireMode(scope,policy,now);
            }catch(RuntimeException invalid){throw invalid;}catch(Exception invalid){throw new IllegalStateException("GENERAL_PERMISSION_POLICY_UNVERIFIED",invalid);}
        }
        void requirePermissionPolicyBeforeEffect(GeneralAppPermissionPreparation expected,
                HeptaAccessibilityService.Cancellation cancel,long originalDeadline)throws Exception{
            requirePermissionPreparationActive(expected);expected.requireWorker();
            if(cancel==null||cancel.isCancelled())throw new IllegalStateException("GENERAL_PERMISSION_INPUT_RETIRED");
            long now=SystemClock.elapsedRealtime();
            if(now>Long.MAX_VALUE-7000)throw new IllegalStateException("GENERAL_PERMISSION_INPUT_CLOCK");
            long deadline=Math.min(Math.min(expected.deadline,originalDeadline),Math.min(expires,now+7000));
            rpc("display_policy",-1,-1,deadline,false);requireWindowReadReturn(SystemClock.elapsedRealtime(),deadline);
            requirePermissionPreparationActive(expected);currentPermissionPolicy();expected.requireCurrent();
            if(cancel.isCancelled())throw new IllegalStateException("GENERAL_PERMISSION_INPUT_RETIRED");
        }
        private void beginStartupDiagnostics(){
            try{
                if(startupDiagnostic!=null)return;
                startupDiagnostic=new org.trillionnium.hepta.background.GeneralAppStartupTrace(
                        this,task,generation,intent.ownerSha256,selected.target.sha256,selected.target.packageName,
                        display,created,expires,SystemClock.elapsedRealtime(),SystemClock.uptimeMillis(),"app");
            }catch(Throwable diagnosticUnavailable){/* No failure or wait is added to startup. */}
        }
        void noteStartupAccessibilityEvent(String expectedTask,int eventDisplay,int window,int type,String packageName,
                long eventUptime,long receivedElapsed,long receivedUptime){
            try{
                org.trillionnium.hepta.background.GeneralAppStartupTrace trace=startupDiagnostic;
                if(trace!=null)trace.sdkEvent(this,expectedTask,generation,eventDisplay,window,type,packageName,
                        eventUptime,receivedElapsed,receivedUptime);
            }catch(Throwable diagnosticUnavailable){/* The original SDK callback already ran unchanged. */}
        }
        private void stopStartupDiagnostics(String reason){
            try{
                org.trillionnium.hepta.background.GeneralAppStartupTrace trace=startupDiagnostic;
                if(trace!=null)trace.finish(this,task,generation,display,SystemClock.elapsedRealtime(),reason);
            }catch(Throwable diagnosticUnavailable){/* No lifecycle outcome is replaced. */}
        }
        void finishStartupDiagnostics(JSONObject initialWindow){
            stopStartupDiagnostics("INITIAL_WINDOW_FINISHED");appendStartupDiagnostics(initialWindow);
        }
        private void appendStartupDiagnostics(JSONObject destination){
            try{
                org.trillionnium.hepta.background.GeneralAppStartupTrace trace=startupDiagnostic;
                if(destination!=null&&trace!=null)destination.put("startup_trace",
                        new JSONObject(trace.evidence(this,task,generation,display)));
            }catch(Throwable diagnosticUnavailable){/* Original persistence and error handling remain decisive. */}
        }
        WindowOwnership window(int id,int task,long deadline)throws Exception{
            requireReadActive();JSONObject reply=rpc("window",id,task,deadline,false);
            WindowOwnership proof=WindowOwnership.fromWire(reply.getString("window_ownership_wire"),selected.target);
            long returned=SystemClock.elapsedRealtime();requireWindowReadReturn(returned,deadline);
            proof.requireMatches(selected.target,generation,display,id,task,returned);return proof;
        }
        static void requireWindowReadReturn(long returned,long originalDeadline){
            if(returned<0||returned>=originalDeadline)throw new IllegalStateException("GENERAL_APP_WINDOW_READ_DEADLINE");
        }
        JSONObject rpc(String operation,int window,int task,long deadline,boolean closingCall)throws Exception{
            return rpc(operation,window,task,deadline,closingCall,null);
        }
        private JSONObject rpc(String operation,int window,int task,long deadline,boolean closingCall,
                org.trillionnium.hepta.background.GeneralAppLaunchBudget.Plan launchPlan)throws Exception{
            final long maximum=launchPlan==null?BrokerProtocol.MAX_REQUEST_MS:
                    org.trillionnium.hepta.background.GeneralAppLaunchBudget.MAX_START_MS;
            if(!closingCall)owner.requireCurrent();
            long now=SystemClock.elapsedRealtime();if(deadline<=now||deadline>now+maximum)throw new IllegalStateException("所选应用请求截止时间不合法");
            JSONObject request=new JSONObject().put("version",selected.choice.protocolVersion()).put("op",operation)
                    .put("request_id",UUID.randomUUID().toString()).put("generation",generation).put("deadline_elapsed_ms",deadline)
                    .put("target_sha256",selected.target.sha256).put("display_scope_sha256",scope.sha256);
            if("launch".equals(operation)||"window".equals(operation))request.put("package",selected.target.packageName);
            if("window".equals(operation))request.put("window_id",window).put("task_id",task);
            BrokerProtocol.Request parsed=BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
            if(launchPlan!=null)launchPlan.claim(this,selected.choice,scope,parsed,closingCall,now);
            try{
                BackgroundSession.RootRpcReply result=BackgroundSession.exchangeWithPeer("hepta-bg-"+generation,generation,request,
                        (int)Math.min(maximum+500,deadline-now+500),closingCall?null:owner::cancelled);
                JSONObject reply=acceptResponse(result,request,closingCall);
                if(closingCall&&"close".equals(operation)&&Boolean.TRUE.equals(reply.opt("ok"))&&"RELEASED".equals(reply.opt("state"))
                        &&reply.optJSONObject("profile_cleanup")!=null&&reply.getJSONObject("profile_cleanup").has("normal_cleanup_phase"))
                    normalCleanupReply=new NormalCleanupReply(this,result,request,reply);
                return reply;
            }catch(Exception failure){
                if("create".equals(operation)&&!(failure instanceof BackgroundSession.ConnectionUnavailable))
                    captureFirstCreateFailure(request,failure);
                throw failure;
            }
        }
        private JSONObject acceptResponse(BackgroundSession.RootRpcReply result,JSONObject request,boolean closingCall)throws Exception{
            JSONObject reply=result.response;ProfileInstallation actual=selected.choice.known()?ProfileTarget.fromWire(reply.getString("profile_target_wire")):ExplicitProfileTarget.fromWire(reply.getString("profile_target_wire"));
            if(!selected.target.same(actual))throw new IllegalStateException("所选应用响应安装身份发生变化");
            int id=GeneralAppContract.integer(reply,"display_id");String next=reply.getString("state");
            if(display>1&&id!=display)throw new IllegalStateException("所选应用响应屏幕身份发生变化");
            if("ACTIVE".equals(next)&&Boolean.TRUE.equals(reply.get("ok"))){
                if(id<=1||closing||closingCall||reply.getLong("expires_elapsed_ms")!=expires
                        ||!Boolean.TRUE.equals(reply.get("profile_current_identity_verified"))
                        ||!Boolean.FALSE.equals(reply.get("public_scope_admission_retired"))||!Boolean.FALSE.equals(reply.get("public_scope_closing")))
                    throw new IllegalStateException("所选应用响应租约不可使用");
                PublicOwnGroupPolicy.Readback proof=PublicOwnGroupPolicy.Readback.fromWire(reply.getString("public_own_group_readback_wire"),scope);
                PublicOwnGroupPolicy.AppDisplay appDisplay=appDisplay(id);if(proof.display.displayId!=id)throw new IllegalStateException("所选应用实际屏幕不一致");
                live.registerRootRpc(scopeOwner,proof,result.peerUid,request.getString("request_id"),result.began,SystemClock.elapsedRealtime(),appDisplay);
            }
            last=new JSONObject(reply.toString());state=next;if(id>1)display=id;
            if(!closingCall&&!Boolean.TRUE.equals(reply.get("ok")))throw new IllegalStateException("后台所选应用请求未通过："+reply.optString("error"));
            return reply;
        }
        PreparedVisual prepareVisual(WindowOwnership window,String attempt,String modelRun,String observation,
                String graph,String windowSet,GeneralAppVisualCapture source,ActionDecision action,long originalDeadline)throws Exception {
            return preparePoint(window,attempt,modelRun,observation,graph,windowSet,source,action,originalDeadline,null);
        }
        PreparedVisual prepareAxNode(WindowOwnership window,String attempt,String modelRun,String observation,
                String graph,String windowSet,GeneralAppVisualCapture source,ActionDecision action,long originalDeadline,
                GeneralAppObservation.AxNodeClick axNode)throws Exception {
            if(axNode==null)throw new IllegalStateException("GENERAL_AX_POINT_LIVE_GRANT_REQUIRED");
            axNode.prepare(this,source,action,modelRun,observation,graph,windowSet,originalDeadline);
            return preparePoint(window,attempt,modelRun,observation,graph,windowSet,source,action,originalDeadline,axNode);
        }
        private PreparedVisual preparePoint(WindowOwnership window,String attempt,String modelRun,String observation,
                String graph,String windowSet,GeneralAppVisualCapture source,ActionDecision action,long originalDeadline,
                GeneralAppObservation.AxNodeClick axNode)throws Exception {
            requireReadActive();owner.requireCurrent();long now=SystemClock.elapsedRealtime();
            if(source==null||action==null||(axNode==null?(!action.visualPoint()||!source.frame.imageSha256.equals(action.imageSha256)):
                    (action.visualPoint()||!source.matchesAxNode(axNode)))
                    ||!observation.equals(source.frame.observationId)||!observation.equals(action.observationId)
                    ||source.frame.displayId!=display||source.frame.windowId!=window.windowId
                    ||!task.equals(source.frame.taskId)||!intent.ownerSha256.equals(source.frame.ownerSha256)
                    ||!generation.equals(source.frame.backgroundGeneration)||!selected.target.packageName.equals(action.packageName))
                throw new IllegalStateException("GENERAL_VISUAL_SOURCE_BINDING_CHANGED");
            source.requireStoredImage();window.requireMatches(selected.target,generation,display,window.windowId,window.taskId,now);
            final GeneralAppCalendarDateTool.Child typedCalendarChild=action.calendarPoint()
                    &&action.toolChildOrigin instanceof GeneralAppCalendarDateTool.Child
                    ?(GeneralAppCalendarDateTool.Child)action.toolChildOrigin:null;
            if(action.calendarPoint()&&typedCalendarChild==null)
                throw new IllegalStateException("GENERAL_CALENDAR_PANEL_LIVE_CHILD_REQUIRED");
            // A valid typed date with an unsupported pure layout keeps the original
            // whole-image protocol. There is no downgrade after a panel ticket exists.
            final GeneralAppCalendarDateTool.Child calendarChild=typedCalendarChild!=null
                    &&typedCalendarChild.panel!=null?typedCalendarChild:null;
            if(calendarChild!=null)calendarChild.requirePanel(calendarChild.view,source);
            long deadline=preparedBackDeadline(now,expires,window.expiresElapsedMs,originalDeadline);
            JSONObject request=new JSONObject().put("version",org.trillionnium.hepta.background.GeneralAppVisualRequest.VERSION)
                    .put("op",calendarChild==null?org.trillionnium.hepta.background.GeneralAppVisualRequest.PREPARE:
                            calendarChild.roundedPanel?org.trillionnium.hepta.background.GeneralAppVisualRequest.ROUNDED_PREPARE:
                            org.trillionnium.hepta.background.GeneralAppVisualRequest.PANEL_PREPARE).put("request_id",UUID.randomUUID().toString())
                    .put("generation",generation).put("deadline_elapsed_ms",deadline).put("package",selected.target.packageName)
                    .put("target_sha256",selected.target.sha256).put("display_scope_sha256",scope.sha256)
                    .put("window_id",window.windowId).put("task_id",window.taskId).put("owner_task_id",task).put("owner_sha256",intent.ownerSha256)
                    .put("model_run_id",modelRun).put("observation_id",observation).put("graph_sha256",graph).put("window_set_sha256",windowSet)
                    .put("attempt_id",attempt).put("window_ownership_wire",window.wire()).put("image_sha256",source.frame.imageSha256)
                    .put("pixels_sha256",source.pixelsSha256).put("width",source.frame.width).put("height",source.frame.height)
                    .put("rotation",source.frame.rotation).put("x",axNode==null?action.x:axNode.point.x).put("y",axNode==null?action.y:axNode.point.y);
            if(calendarChild!=null)request.put("calendar_grant_id",calendarChild.grant.id)
                    .put("calendar_date",calendarChild.grant.date.toString())
                    .put("calendar_reading_sha256",calendarChild.reading.sha256)
                    .put("calendar_panel_layout_sha256",calendarChild.panel.sha256)
                    .put("calendar_panel_top",calendarChild.panel.top)
                    .put("calendar_panel_pixels_sha256",calendarChild.panelPixelsSha256);
            BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
            BackgroundSession.RootRpcReply actual=null;String failure=null;
            try {
                actual=BackgroundSession.exchangeGeneralVisualWithPeer("hepta-bg-"+generation,generation,request,
                        (int)Math.min(10000,deadline-now+500),owner::cancelled,selected.choice);
                JSONObject reply=acceptResponse(actual,request,false);JSONObject proof=reply.getJSONObject("general_app_visual_input");
                requireVisualReceiptBinding(request,proof);
                if(!"prepared_no_input".equals(proof.getString("phase"))||!Boolean.FALSE.equals(proof.get("attempt_consumed"))
                        ||!Boolean.FALSE.equals(proof.get("phone_input"))||!Boolean.FALSE.equals(proof.get("deadline_extended")))
                    throw new IllegalStateException("GENERAL_VISUAL_PREPARATION_RECEIPT_INVALID");
                WindowOwnership fresh=WindowOwnership.fromWire(proof.getString("window_ownership_wire"),selected.target);
                fresh.requireMatches(selected.target,generation,display,window.windowId,window.taskId,SystemClock.elapsedRealtime());
                if(fresh.parentTaskId!=window.parentTaskId||!fresh.taskTokenId.equals(window.taskTokenId))
                    throw new IllegalStateException("GENERAL_VISUAL_PREPARATION_TASK_CHANGED");
                PreparedVisual prepared=new PreparedVisual(request,proof,source,fresh,calendarChild,axNode);
                prepared.requireReady();return prepared;
            } catch(Exception error){failure=HeptaAccessibilityService.message(error);throw error;}
            finally {writeVisualRpc(request,actual,failure,"prepare");}
        }
        private void requireVisualReceiptBinding(JSONObject request,JSONObject input)throws Exception {
            if(input.getInt("input_protocol_version")!=org.trillionnium.hepta.background.GeneralAppVisualRequest.VERSION)
                throw new IllegalStateException("GENERAL_VISUAL_RECEIPT_PROTOCOL");
            if(request.has("calendar_grant_id")){
                for(String field:new String[]{"calendar_grant_id","calendar_date","calendar_reading_sha256",
                        "calendar_panel_layout_sha256","calendar_panel_pixels_sha256"})
                    if(!request.getString(field).equals(input.getString(field)))
                        throw new IllegalStateException("GENERAL_CALENDAR_PANEL_RECEIPT_"+field);
                boolean rounded=org.trillionnium.hepta.background.GeneralAppVisualRequest.roundedOperation(request.getString("op"));
                String expectedScope=rounded?GeneralAppCalendarRoundedScope.REVISION:GeneralAppCalendarPanel.REVISION;
                if(request.getInt("calendar_panel_top")!=input.getInt("calendar_panel_top")
                        ||!expectedScope.equals(input.getString("pixel_freshness_scope")))
                    throw new IllegalStateException("GENERAL_CALENDAR_PANEL_RECEIPT_SCOPE");
                if(rounded?!GeneralAppCalendarRoundedScope.SHAPE_SHA256.equals(input.getString("calendar_rounded_shape_sha256")):
                        input.has("calendar_rounded_shape_sha256"))
                    throw new IllegalStateException("GENERAL_CALENDAR_ROUNDED_RECEIPT_SCOPE");
            }
            for(String field:new String[]{"request_id","generation","attempt_id","owner_task_id","owner_sha256","model_run_id",
                    "observation_id","graph_sha256","window_set_sha256","target_sha256","display_scope_sha256","image_sha256","pixels_sha256"})
                if(!request.getString(field).equals(input.getString(field)))throw new IllegalStateException("GENERAL_VISUAL_RECEIPT_BINDING_"+field);
            for(String field:new String[]{"window_id","width","height","rotation","x","y"})
                if(request.getInt(field)!=input.getInt(field))throw new IllegalStateException("GENERAL_VISUAL_RECEIPT_GEOMETRY_"+field);
            if(request.getInt("task_id")!=input.getInt("task_id_android"))throw new IllegalStateException("GENERAL_VISUAL_RECEIPT_TASK");
        }
        private void writeVisualRpc(JSONObject request,BackgroundSession.RootRpcReply actual,String error,String phase)throws Exception {
            JSONObject record=new JSONObject().put("schema","hepta.general-app-visual-rpc.v1").put("phase",phase)
                    .put("task_id",task).put("generation",generation).put("request",request)
                    .put("actual_root_peer_uid",actual==null?JSONObject.NULL:actual.peerUid)
                    .put("response",actual==null?JSONObject.NULL:actual.response).put("error",error==null?JSONObject.NULL:error)
                    .put("replay_allowed",false);
            MobiMindPrivateFiles.writeNew(new File(directory,"visual-"+phase+"-rpc-"+request.getString("attempt_id")+".json"),
                    record.toString().getBytes(StandardCharsets.UTF_8));
        }
        /** Only an actual authenticated prepare response creates this private
         * object. Wire fields cannot construct it or renew its input deadline. */
        final class PreparedVisual {
            final GeneralAppVisualCapture source;final WindowOwnership window;
            final GeneralAppCalendarDateTool.Child calendarChild;
            private final GeneralAppObservation.AxNodeClick axNode;
            final String id;final long preparedAt,inputDeadline,requestDeadline;
            private final JSONObject request;private final Thread thread=Thread.currentThread();
            private boolean captureIssued,entered,discarded;
            private PreparedVisual(JSONObject request,JSONObject proof,GeneralAppVisualCapture source,WindowOwnership window,
                    GeneralAppCalendarDateTool.Child calendarChild,GeneralAppObservation.AxNodeClick axNode)throws Exception {
                this.request=new JSONObject(request.toString());this.source=source;this.window=window;this.calendarChild=calendarChild;this.axNode=axNode;
                if(axNode!=null&&(calendarChild!=null||!source.matchesAxNode(axNode)))
                    throw new IllegalStateException("GENERAL_AX_POINT_PRIVATE_SOURCE");
                if((calendarChild!=null)!=request.has("calendar_grant_id")
                        ||(calendarChild!=null&&calendarChild.roundedPanel)!=org.trillionnium.hepta.background.GeneralAppVisualRequest.roundedOperation(request.getString("op")))
                    throw new IllegalStateException("GENERAL_CALENDAR_PANEL_PRIVATE_REQUEST_SCOPE");
                id=proof.getString("preparation_id");preparedAt=proof.getLong("prepared_elapsed_ms");
                inputDeadline=proof.getLong("input_deadline_elapsed_ms");requestDeadline=request.getLong("deadline_elapsed_ms");
                long now=SystemClock.elapsedRealtime();
                if(!BrokerProtocol.uuid(id)||preparedAt<0||preparedAt>now||inputDeadline<=preparedAt
                        ||inputDeadline>preparedAt+1500||inputDeadline>requestDeadline||inputDeadline>window.expiresElapsedMs
                        ||inputDeadline>expires||proof.getLong("original_request_deadline_elapsed_ms")!=requestDeadline
                        ||proof.getInt("display_id")!=display||proof.getInt("target_uid")!=selected.target.fullUid)
                    throw new IllegalStateException("GENERAL_VISUAL_PREPARATION_CLOCK_OR_OWNER");
            }
            void requireCaptureReady()throws Exception {
                if(entered||discarded)throw new IllegalStateException("GENERAL_VISUAL_PREPARATION_EXPIRED_OR_USED");
                requireReadActive();owner.requireCurrent();long now=SystemClock.elapsedRealtime();
                if(now<preparedAt||now>=inputDeadline||now>=requestDeadline)
                    throw new IllegalStateException("GENERAL_VISUAL_PREPARATION_EXPIRED_OR_USED");
                window.requireMatches(selected.target,generation,display,window.windowId,window.taskId,now);
                appDisplay(display);
            }
            void requireReady()throws Exception {
                if(Thread.currentThread()!=thread)throw new IllegalStateException("GENERAL_VISUAL_PREPARATION_THREAD");
                requireCaptureReady();
            }
            /** Only this live visual preparation may read its captured graph
             * without reserving another second inside the same input deadline. */
            void requireGraphRead(GeneralAppSession.Run run)throws Exception {
                requireReady();
                if(run==null||run.resource!=GeneralAppResource.this||!captureIssued)
                    throw new IllegalStateException("GENERAL_VISUAL_GRAPH_PREPARATION_CUSTODY");
            }
            void beginCapture()throws Exception {
                requireReady();if(captureIssued)throw new IllegalStateException("GENERAL_VISUAL_CAPTURE_ALREADY_ISSUED");captureIssued=true;
            }
            void requirePixelScope(GeneralAppObservation view)throws Exception{
                requireReady();
                if(calendarChild!=null)calendarChild.requirePanel(view,source);
                if(axNode!=null)axNode.requirePrepared(view);
            }
            boolean matchesPixels(String full,String panel){
                return calendarChild==null?source.pixelsSha256.equals(full)
                        :calendarChild.panelPixelsSha256.equals(panel);
            }
            /** Local retirement only; it neither cancels nor renews the broker ticket.
             * The broker retains its reservation until the original 1500ms expiry. */
            void discardUnsentCapture(GeneralAppVisualCapture.UnsentPixelsChanged rejected,String attempt)throws Exception {
                if(Thread.currentThread()!=thread||!captureIssued||entered||discarded
                        ||!request.getString("attempt_id").equals(attempt))
                    throw new IllegalStateException("GENERAL_VISUAL_DISCARD_REQUIRES_UNSENT_CAPTURE");
                rejected.requireFor(source,this);requireReadActive();owner.requireCurrent();discarded=true;
            }
            JSONObject send(GeneralAppVisualCapture.Fresh fresh)throws Exception {
                requireReady();if(!captureIssued||fresh==null)throw new IllegalStateException("GENERAL_VISUAL_NEW_CAPTURE_REQUIRED");
                fresh.requireFor(source,this);entered=true;
                JSONObject commit=new JSONObject(request.toString()).put("op",calendarChild==null?
                        org.trillionnium.hepta.background.GeneralAppVisualRequest.CLICK:
                        calendarChild.roundedPanel?org.trillionnium.hepta.background.GeneralAppVisualRequest.ROUNDED_CLICK:
                        org.trillionnium.hepta.background.GeneralAppVisualRequest.PANEL_CLICK)
                        .put("request_id",UUID.randomUUID().toString()).put("preparation_id",id)
                        .put("fresh_observation_id",fresh.id).put("fresh_capture_started_elapsed_ms",fresh.requested)
                        .put("fresh_capture_finished_elapsed_ms",fresh.finished).put("fresh_image_sha256",fresh.sha256)
                        .put("fresh_pixels_sha256",fresh.pixelsSha256);
                if(calendarChild!=null)commit.put("fresh_calendar_panel_pixels_sha256",fresh.panelPixelsSha256);
                BrokerProtocol.Request.parse(commit.toString().getBytes(StandardCharsets.UTF_8));
                BackgroundSession.RootRpcReply actual=null;String failure=null;
                try {
                    owner.requireCurrent();long now=SystemClock.elapsedRealtime();
                    if(now>=inputDeadline)throw new IllegalStateException("GENERAL_VISUAL_INPUT_DEADLINE");
                    actual=BackgroundSession.exchangeGeneralVisualWithPeer("hepta-bg-"+generation,generation,commit,
                            (int)Math.min(10000,requestDeadline-now+500),owner::cancelled,selected.choice);
                    JSONObject reply=acceptResponse(actual,commit,false);JSONObject input=reply.getJSONObject("general_app_visual_input");
                    requireVisualReceiptBinding(commit,input);
                    if(calendarChild!=null&&!fresh.panelPixelsSha256.equals(input.getString("fresh_calendar_panel_pixels_sha256")))
                        throw new IllegalStateException("GENERAL_CALENDAR_PANEL_FRESH_RECEIPT");
                    if(!id.equals(input.getString("preparation_id"))||!fresh.id.equals(input.getString("fresh_observation_id"))
                            ||!fresh.sha256.equals(input.getString("fresh_image_sha256"))
                            ||!fresh.pixelsSha256.equals(input.getString("fresh_pixels_sha256"))
                            ||!Boolean.TRUE.equals(input.get("accepted"))||!Boolean.FALSE.equals(input.get("replay_allowed"))
                            ||!Boolean.FALSE.equals(input.get("physical_input")))
                        throw new IllegalStateException("GENERAL_VISUAL_INPUT_RECEIPT_UNCONFIRMED");
                    JSONObject pair=input.getJSONObject("touch_pair");
                    for(String field:new String[]{"down_attempted","down_returned","down_accepted","up_attempted","up_returned","up_accepted"})
                        if(!Boolean.TRUE.equals(pair.get(field)))throw new IllegalStateException("GENERAL_VISUAL_TOUCH_PAIR_UNCONFIRMED");
                    save(false);return reply;
                } catch(Exception error){failure=HeptaAccessibilityService.message(error);throw error;}
                finally {writeVisualRpc(commit,actual,failure,"click");}
            }
        }

        /** Exactly one new-note edit per field, under the original Run claim. */
        private final java.util.Set<String> notallyEditFields=new java.util.HashSet<>();
        JSONObject commitNotallyEdit(WindowOwnership window,String attempt,String modelRun,String observation,
                String graph,String windowSet,JSONObject field,long originalDeadline)throws Exception{
            requireReadActive();owner.requireCurrent();
            org.trillionnium.hepta.background.GeneralAppEditCommitRequest.requireTarget(selected.target);
            final String resource=field.getString("field_resource");
            synchronized(notallyEditFields){
                if(notallyEditFields.size()>=2||!notallyEditFields.add(resource))
                    throw new IllegalStateException("GENERAL_EDIT_COMMIT_FIELD_ALREADY_CLAIMED");
            }
            final long now=SystemClock.elapsedRealtime(),staged=field.getLong("staged_elapsed_ms");
            window.requireMatches(selected.target,generation,display,window.windowId,window.taskId,now);
            if(staged>now||staged<=0||now-staged>=org.trillionnium.hepta.background.GeneralAppEditCommitRequest.MAX_STAGED_AGE_MS)
                throw new IllegalStateException("GENERAL_EDIT_COMMIT_STAGED_FIELD_EXPIRED");
            long deadline=Math.min(expires,Math.min(originalDeadline,
                    staged+org.trillionnium.hepta.background.GeneralAppEditCommitRequest.MAX_STAGED_AGE_MS+2000));
            long inputDeadline=Math.min(window.expiresElapsedMs,Math.min(deadline,
                    staged+org.trillionnium.hepta.background.GeneralAppEditCommitRequest.MAX_STAGED_AGE_MS));
            if(inputDeadline-now<1500)throw new IllegalStateException("GENERAL_EDIT_COMMIT_ORIGINAL_BUDGET");
            JSONObject request=new JSONObject().put("version",org.trillionnium.hepta.background.GeneralAppEditCommitRequest.VERSION)
                    .put("op",org.trillionnium.hepta.background.GeneralAppEditCommitRequest.OP)
                    .put("request_id",UUID.randomUUID().toString()).put("generation",generation)
                    .put("deadline_elapsed_ms",deadline).put("package",selected.target.packageName)
                    .put("target_sha256",selected.target.sha256).put("display_scope_sha256",scope.sha256)
                    .put("window_id",window.windowId).put("task_id",window.taskId)
                    .put("owner_task_id",task).put("owner_sha256",intent.ownerSha256).put("model_run_id",modelRun)
                    .put("observation_id",observation).put("graph_sha256",graph).put("window_set_sha256",windowSet)
                    .put("attempt_id",attempt).put("window_ownership_wire",window.wire());
            for(String key:new String[]{"field_resource","field_node_id","field_node_path","field_fingerprint_sha256",
                    "final_text_sha256","staged_text_sha256","staged_utf16_length","staged_elapsed_ms"})
                request.put(key,field.get(key));
            BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
            BackgroundSession.RootRpcReply actual=null;String failure=null;
            try{
                owner.requireCurrent();
                actual=BackgroundSession.exchangeGeneralEditCommitWithPeer("hepta-bg-"+generation,generation,request,
                        (int)Math.min(10000,deadline-SystemClock.elapsedRealtime()+500),owner::cancelled,selected.choice);
                JSONObject reply=acceptResponse(actual,request,false);
                JSONObject input=reply.getJSONObject("general_app_edit_commit_input");
                for(String key:new String[]{"request_id","generation","attempt_id","owner_task_id","owner_sha256",
                        "model_run_id","observation_id","graph_sha256","window_set_sha256","target_sha256","display_scope_sha256",
                        "field_resource","field_node_id","field_node_path","field_fingerprint_sha256","final_text_sha256","staged_text_sha256"})
                    if(!request.getString(key).equals(input.getString(key)))
                        throw new IllegalStateException("GENERAL_EDIT_COMMIT_RECEIPT_BINDING");
                if(!org.trillionnium.hepta.background.GeneralAppEditCommitRequest.SCHEMA.equals(input.getString("schema"))
                        ||input.getInt("input_protocol_version")!=org.trillionnium.hepta.background.GeneralAppEditCommitRequest.VERSION
                        ||input.getInt("key_code")!=org.trillionnium.hepta.background.GeneralAppEditCommitRequest.KEY_CODE
                        ||input.getInt("display_id")!=display||input.getInt("target_uid")!=selected.target.fullUid
                        ||input.getInt("staged_utf16_length")!=field.getInt("staged_utf16_length")
                        ||input.getLong("staged_elapsed_ms")!=staged
                        ||!Boolean.FALSE.equals(input.get("physical_input"))||!Boolean.FALSE.equals(input.get("replay_allowed"))
                        ||!Boolean.TRUE.equals(input.get("accepted")))
                    throw new IllegalStateException("GENERAL_EDIT_COMMIT_RECEIPT_UNCONFIRMED");
                JSONObject pair=input.getJSONObject("key_pair");
                if(pair.getInt("key_code")!=org.trillionnium.hepta.background.GeneralAppEditCommitRequest.KEY_CODE
                        ||!attempt.equals(pair.getString("attempt_id"))||!Boolean.FALSE.equals(pair.get("replay_allowed")))
                    throw new IllegalStateException("GENERAL_EDIT_COMMIT_PAIR_BINDING");
                for(String key:new String[]{"down_attempted","down_returned","down_accepted","up_attempted","up_returned","up_accepted"})
                    if(!Boolean.TRUE.equals(pair.get(key)))throw new IllegalStateException("GENERAL_EDIT_COMMIT_PAIR_UNCONFIRMED");
                save(false);
                return new JSONObject().put("actual_root_peer_uid",actual.peerUid).put("input",input);
            }catch(Exception unknown){failure=HeptaAccessibilityService.message(unknown);throw unknown;}
            finally{
                JSONObject receipt=new JSONObject().put("schema","hepta.general-app-notally-edit-rpc.v1")
                        .put("task_id",task).put("generation",generation).put("attempt_id",attempt)
                        .put("request",request).put("actual_root_peer_uid",actual==null?JSONObject.NULL:actual.peerUid)
                        .put("response",actual==null?JSONObject.NULL:actual.response)
                        .put("error",failure==null?JSONObject.NULL:failure).put("replay_allowed",false);
                MobiMindPrivateFiles.writeNew(new File(directory,"edit-rpc-"+attempt+".json"),
                        receipt.toString().getBytes(StandardCharsets.UTF_8));
            }
        }

        /** A single packet for the fixed public SEND component, retained by the
         * original Run. Preparation is not launch authority and never retries. */
        private PreparedMotoNotes motoNotesPrepared;
        PreparedMotoNotes prepareMotoNotes(WindowOwnership window,String attempt,String modelRun,String observation,
                String graph,String windowSet,String title,String body,long originalDeadline)throws Exception{
            requireReadActive();owner.requireCurrent();
            org.trillionnium.hepta.background.ProfileNotesTarget.requireTarget(selected.target);
            long now=SystemClock.elapsedRealtime();
            window.requireMatches(selected.target,generation,display,window.windowId,window.taskId,now);
            long deadline=preparedBackDeadline(now,expires,window.expiresElapsedMs,Math.min(originalDeadline,now+4000));
            JSONObject request=new JSONObject().put("version",org.trillionnium.hepta.background.GeneralAppNotesCreateRequest.VERSION)
                    .put("op",org.trillionnium.hepta.background.GeneralAppNotesCreateRequest.OP)
                    .put("request_id",UUID.randomUUID().toString()).put("generation",generation)
                    .put("deadline_elapsed_ms",deadline).put("package",selected.target.packageName)
                    .put("target_sha256",selected.target.sha256).put("display_scope_sha256",scope.sha256)
                    .put("window_id",window.windowId).put("task_id",window.taskId).put("owner_task_id",task)
                    .put("owner_sha256",intent.ownerSha256).put("model_run_id",modelRun).put("observation_id",observation)
                    .put("graph_sha256",graph).put("window_set_sha256",windowSet).put("attempt_id",attempt)
                    .put("window_ownership_wire",window.wire()).put("target_uid",selected.target.fullUid)
                    .put("notes_title",title).put("payload",body);
            BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
            synchronized(this){
                if(motoNotesPrepared!=null)throw new IllegalStateException("GENERAL_MOTO_DRAFT_ALREADY_PREPARED");
                motoNotesPrepared=new PreparedMotoNotes(window,request,attempt,now,deadline);return motoNotesPrepared;
            }
        }
        final class PreparedMotoNotes {
            final WindowOwnership window;final JSONObject request;
            final String attempt;final long preparedAt,deadline;private final Thread thread=Thread.currentThread();
            private boolean entered;
            private PreparedMotoNotes(WindowOwnership w,JSONObject r,String a,long at,long until){
                window=w;request=r;attempt=a;preparedAt=at;deadline=until;
            }
            void requireReady()throws Exception{
                if(motoNotesPrepared!=this||entered||Thread.currentThread()!=thread)
                    throw new IllegalStateException("GENERAL_MOTO_ORIGINAL_PREPARATION_REQUIRED");
                requireReadActive();owner.requireCurrent();long now=SystemClock.elapsedRealtime();
                if(now<preparedAt)throw new IllegalStateException("GENERAL_MOTO_PREPARATION_CLOCK");
                window.requireMatches(selected.target,generation,display,window.windowId,window.taskId,now);
                preparedBackDeadline(now,expires,window.expiresElapsedMs,deadline);
            }
            synchronized JSONObject send()throws Exception{
                requireReady();entered=true;
                BackgroundSession.RootRpcReply actual=null;String failure=null;
                try{
                    owner.requireCurrent();
                    actual=BackgroundSession.exchangeGeneralNotesWithPeer("hepta-bg-"+generation,generation,request,
                            (int)Math.min(10000,deadline-SystemClock.elapsedRealtime()+500),owner::cancelled,selected.choice);
                    JSONObject reply=acceptResponse(actual,request,false);
                    if(actual.peerUid!=0||!Boolean.TRUE.equals(reply.get("ok"))||!Boolean.TRUE.equals(reply.get("dispatched")))
                        throw new IllegalStateException("GENERAL_MOTO_ROOT_RETURN_NOT_CONFIRMED");
                    JSONObject checked=GeneralAppMotoNotesReceipt.validate(request,reply.getJSONObject("fixed_intent"),selected.target,window);
                    checked.put("actual_root_peer_uid",actual.peerUid);save(false);return checked;
                }catch(Exception error){failure=HeptaAccessibilityService.message(error);throw error;}
                finally{
                    JSONObject record=new JSONObject().put("schema","hepta.general-moto-notes-rpc.v1")
                            .put("task_id",task).put("generation",generation).put("attempt_id",attempt).put("request",request)
                            .put("actual_root_peer_uid",actual==null?JSONObject.NULL:actual.peerUid)
                            .put("response",actual==null?JSONObject.NULL:actual.response)
                            .put("error",failure==null?JSONObject.NULL:failure).put("replay_allowed",false);
                    MobiMindPrivateFiles.writeNew(new File(directory,"moto-notes-rpc-"+attempt+".json"),
                            record.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
        }

        PreparedBack prepareBack(WindowOwnership window,String attempt,String modelRun,String observation,
                String graph,String windowSet,long originalDeadline)throws Exception{
            requireReadActive();owner.requireCurrent();long now=SystemClock.elapsedRealtime();
            window.requireMatches(selected.target,generation,display,window.windowId,window.taskId,now);
            long deadline=preparedBackDeadline(now,expires,window.expiresElapsedMs,originalDeadline);
            JSONObject request=new JSONObject().put("version",org.trillionnium.hepta.background.GeneralAppBackRequest.VERSION)
                    .put("op",org.trillionnium.hepta.background.GeneralAppBackRequest.OP).put("request_id",UUID.randomUUID().toString())
                    .put("generation",generation).put("deadline_elapsed_ms",deadline).put("package",selected.target.packageName)
                    .put("target_sha256",selected.target.sha256).put("display_scope_sha256",scope.sha256).put("window_id",window.windowId).put("task_id",window.taskId)
                    .put("owner_task_id",task).put("owner_sha256",intent.ownerSha256).put("model_run_id",modelRun).put("observation_id",observation)
                    .put("graph_sha256",graph).put("window_set_sha256",windowSet).put("attempt_id",attempt).put("window_ownership_wire",window.wire());
            BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
            return new PreparedBack(window,request,attempt,modelRun,observation,graph,windowSet,now,deadline);
        }
        static long preparedBackDeadline(long now,long leaseDeadline,long proofDeadline,long originalDeadline){
            if(now<0||now>Long.MAX_VALUE-9500)throw new IllegalStateException("通用返回的时钟无效，未派发。");
            long deadline=Math.min(Math.min(leaseDeadline,proofDeadline),Math.min(originalDeadline,now+9500));
            if(deadline-now<1500)throw new IllegalStateException("通用返回的原窗口证明即将过期，未派发。");
            return deadline;
        }
        /** In-memory, same-thread prepared packet. It is neither a wire
         * decoder nor an input capability; the one Run DispatchClaim sends it. */
        final class PreparedBack {
            private final WindowOwnership window;
            private final JSONObject request;
            private final String attempt,modelRun,observation,graph,windowSet;
            private final long preparedAt,deadline;
            private final Thread thread=Thread.currentThread();
            private boolean entered;
            private PreparedBack(WindowOwnership window,JSONObject request,String attempt,String modelRun,
                    String observation,String graph,String windowSet,long preparedAt,long deadline){
                this.window=window;this.request=request;this.attempt=attempt;this.modelRun=modelRun;
                this.observation=observation;this.graph=graph;this.windowSet=windowSet;
                this.preparedAt=preparedAt;this.deadline=deadline;
            }
            void requireReady()throws Exception{
                if(Thread.currentThread()!=thread||entered)throw new IllegalStateException("通用返回准备不属于当前单次调用。");
                requireReadActive();owner.requireCurrent();long now=SystemClock.elapsedRealtime();
                if(now<preparedAt)throw new IllegalStateException("通用返回的准备时钟发生变化。");
                window.requireMatches(selected.target,generation,display,window.windowId,window.taskId,now);
                preparedBackDeadline(now,expires,window.expiresElapsedMs,deadline);
            }
            synchronized JSONObject send()throws Exception{
                requireReady();entered=true;return sendBack(this);
            }
        }
        private JSONObject sendBack(PreparedBack prepared)throws Exception{
            final JSONObject request=prepared.request;
            final String attempt=prepared.attempt,modelRun=prepared.modelRun,observation=prepared.observation,
                    graph=prepared.graph,windowSet=prepared.windowSet;
            final long deadline=prepared.deadline,now=SystemClock.elapsedRealtime();
            BackgroundSession.RootRpcReply result=null;String failure=null;
            try{
                owner.requireCurrent();result=BackgroundSession.exchangeGeneralBackWithPeer("hepta-bg-"+generation,generation,request,
                        (int)Math.min(10000,deadline-now+500),owner::cancelled,selected.choice);
                JSONObject reply=acceptResponse(result,request,false);JSONObject input=reply.getJSONObject("general_app_back_input");
                if(!intent.ownerSha256.equals(input.getString("owner_sha256"))||!graph.equals(input.getString("graph_sha256"))
                        ||!windowSet.equals(input.getString("window_set_sha256"))||!modelRun.equals(input.getString("model_run_id"))
                        ||!observation.equals(input.getString("observation_id"))||!Boolean.FALSE.equals(input.get("replay_allowed"))
                        ||!Boolean.TRUE.equals(input.get("accepted")))throw new IllegalStateException("通用返回的真实输入回执不完整");
                JSONObject pair=input.getJSONObject("key_pair");
                if(!Boolean.TRUE.equals(pair.get("down_attempted"))||!Boolean.TRUE.equals(pair.get("down_returned"))||!Boolean.TRUE.equals(pair.get("down_accepted"))
                        ||!Boolean.TRUE.equals(pair.get("up_attempted"))||!Boolean.TRUE.equals(pair.get("up_returned"))||!Boolean.TRUE.equals(pair.get("up_accepted")))
                    throw new IllegalStateException("通用返回按键的实际结果未确认");
                save(false);return reply;
            }catch(Exception unknown){failure=HeptaAccessibilityService.message(unknown);throw unknown;}
            finally{
                JSONObject receipt=new JSONObject().put("schema","hepta.general-app-back-rpc.v1").put("task_id",task).put("generation",generation)
                        .put("attempt_id",attempt).put("request",request).put("actual_root_peer_uid",result==null?JSONObject.NULL:result.peerUid)
                        .put("response",result==null?JSONObject.NULL:result.response).put("error",failure==null?JSONObject.NULL:failure).put("replay_allowed",false);
                MobiMindPrivateFiles.writeNew(new File(directory,"back-rpc-"+attempt+".json"),receipt.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        PublicOwnGroupPolicy.AppDisplay appDisplay(int id)throws Exception{
            long before=SystemClock.elapsedRealtime();DisplayManager m=(DisplayManager)app.getSystemService(Context.DISPLAY_SERVICE);Display d=m==null?null:m.getDisplay(id);
            if(id<=1||d==null||!d.isValid()||d.getDisplayId()!=id||!("hepta-bg-"+generation).equals(d.getName()))throw new IllegalStateException("所选应用后台屏幕身份不一致");
            return new PublicOwnGroupPolicy.AppDisplay(id,d.getName(),d.getFlags(),d.isValid(),before,SystemClock.elapsedRealtime());
        }
        boolean displayAbsent(){DisplayManager m=(DisplayManager)app.getSystemService(Context.DISPLAY_SERVICE);if(m==null)return false;
            Display[] ds=m.getDisplays();if(ds==null)return false;for(Display d:ds)if(d==null||d.getDisplayId()==display||("hepta-bg-"+generation).equals(d.getName()))return false;return true;}
        private boolean displayCleanupKnown,displayExit;
        private JSONObject displayCleanup;
        private String displayFailure,originalTaskFailure;
        private BrokerCloseObservation brokerClose;
        /** Retire action ownership and close the original VD before waiting on
         * the possibly 44-second NPU shutdown grace. No lease is renewed. */
        void closeDisplay(String failure)throws Exception{
            closing=true;live.retire(scopeOwner);state="CLOSING";save(false);displayFailure=failure;originalTaskFailure=failure;
            stopStartupDiagnostics("RESOURCE_CLOSING");
            if(!spawned){displayCleanupKnown=true;displayExit=true;}
            else{
                brokerClose=BrokerCloseObservation.observe(broker,()->{
                    JSONObject reply=last;
                    if(reply==null||!"RELEASED".equals(reply.opt("state")))
                        reply=rpc("close",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+9500),true);
                    if(reply!=null&&Boolean.TRUE.equals(reply.get("ok"))&&"RELEASED".equals(reply.get("state"))&&displayAbsent()){
                        NormalCleanupReply original=normalCleanupReply;
                        displayCleanup=original!=null&&original.isResponse(reply)
                                ?BackgroundSession.checkedGeneralProfileCleanup(reply,selected.target,scope,generation,display,launchAttempted,original)
                                :BackgroundSession.checkedProfileCleanup(reply,selected.target,scope,generation,display,launchAttempted);
                        displayCleanupKnown=true;
                    }else if(reply==null)displayFailure="CLEANUP_REPLY_MISSING";
                    else if(!reply.isNull("error"))displayFailure=reply.optString("error","CLEANUP_NOT_CONFIRMED");
                    else displayFailure="RELEASED".equals(reply.opt("state"))?"PROFILE_DISPLAY_ABSENCE_UNCONFIRMED":"CLEANUP_NOT_CONFIRMED";
                });
                if(brokerClose.closeError!=null){displayCleanupKnown=false;displayFailure=HeptaAccessibilityService.message(brokerClose.closeError);}
                if(brokerClose.exitError!=null){displayCleanupKnown=false;
                    if(brokerClose.closeError==null)displayFailure=HeptaAccessibilityService.message(brokerClose.exitError);}
                displayExit=brokerClose.exitObserved;
                if(!displayExit&&displayFailure==null)displayFailure="BACKGROUND_BROKER_EXIT_UNOBSERVED";
                displayCleanupKnown&=displayExit;
            }
            state=displayCleanupKnown?"CLOSING":"CLEANUP_UNKNOWN";save(false);
            JSONObject receipt=new JSONObject().put("schema","hepta.general-app-display-close.v1").put("task_id",task).put("generation",generation)
                    .put("target_sha256",selected.target.sha256).put("scope_sha256",scope.sha256).put("display_id",display)
                    .put("display_cleanup_known",displayCleanupKnown).put("broker_exit_observed",displayExit)
                    .put("model_cleanup_still_required",true).put("cleanup",displayCleanup==null?JSONObject.NULL:displayCleanup)
                    .put("error",displayFailure==null?JSONObject.NULL:displayFailure).put("finished_elapsed_ms",SystemClock.elapsedRealtime());
            closeDiagnostics(receipt);
            MobiMindPrivateFiles.writeNew(new File(directory,"DISPLAY-CLOSE.json"),receipt.toString().getBytes(StandardCharsets.UTF_8));
        }
        boolean finishCleanup(JSONObject observed,String failure,LocalInference.TaskCleanup model,boolean goalVerified,int actions,boolean cancellationDrained)throws Exception{
            modelCleanup=LocalInference.TaskCleanup.requireTask(task,model);
            boolean known=closing&&displayCleanupKnown&&displayExit&&modelCleanup.cleanupKnown&&displayAbsent()&&cancellationDrained;
            state=known?"RELEASED":"CLEANUP_UNKNOWN";save(false);
            BrokerOutput.Capture captured=output.await(drain);byte[] brokerBytes=captured.bytes;
            // Preserve the immutable snapshot; the bounded stream records late bytes separately.
            persistFirstCreateFailure();
            MobiMindPrivateFiles.writeNew(new File(directory,"broker-output.txt"),brokerBytes);
            String error=failure==null?displayFailure:failure;
            JSONObject terminal=new JSONObject().put("schema","hepta.general-app-resource-terminal.v1").put("task_id",task).put("generation",generation)
                    .put("target_sha256",selected.target.sha256).put("scope_sha256",scope.sha256).put("cleanup_known",known)
                    .put("display_cleanup_known",displayCleanupKnown).put("broker_exit_observed",displayExit)
                    .put("broker_output_eof",captured.eof).put("broker_output_overflow",captured.overflow).put("broker_output_read_failed",captured.failed)
                    .put("broker_output_bytes",brokerBytes.length).put("broker_output_drain_alive",captured.drainAlive)
                    .put("broker_output_snapshot_complete",captured.complete()).put("broker_output_read_error",diagnosticError(captured.readError))
                    .put("first_create_failure",firstCreateFailure==null?JSONObject.NULL:new JSONObject(firstCreateFailure.toString()))
                    .put("first_create_failure_saved",firstCreateFailureSaved)
                    .put("first_create_failure_write_failure",firstCreateFailureWriteFailure==null?JSONObject.NULL:firstCreateFailureWriteFailure)
                    .put("broker_output_stream",streamEvidence())
                    .put("broker_output_sha256",GeneralAppContract.sha(brokerBytes)).put("last_observation_saved",observed!=null)
                    .put("model_cleanup",modelEvidence(modelCleanup)).put("business_goal_verified",goalVerified)
                    .put("action_attempts",actions).put("cancellation_worker_drained",cancellationDrained).put("physical_input_count",0)
                    .put("cleanup",displayCleanup==null?JSONObject.NULL:displayCleanup).put("error",error==null?JSONObject.NULL:error);
            closeDiagnostics(terminal);appendStartupDiagnostics(terminal);
            MobiMindPrivateFiles.writeNew(new File(directory,"RESOURCE-RESULT.json"),terminal.toString().getBytes(StandardCharsets.UTF_8));return known;
        }

        /** Capture in memory before cleanup; persistence follows the original cleanup path. */
        private void captureFirstCreateFailure(JSONObject request,Exception failure){
            if(firstCreateFailure!=null)return;
            try{
                JSONObject read=BackgroundSession.responseReadFailureMetadata(failure);
                firstCreateFailure=new JSONObject().put("schema","hepta.general-app-create-failure.v1")
                        .put("task_id",task).put("generation",generation).put("operation","create")
                        .put("request_id",request.getString("request_id"))
                        .put("request_deadline_elapsed_ms",request.getLong("deadline_elapsed_ms"))
                        .put("observed_elapsed_ms",SystemClock.elapsedRealtime())
                        .put("failure_class",failure.getClass().getName())
                        .put("phase",read==null?"exchange_or_response_validation":"response_read")
                        .put("request_flush_completed",read==null?JSONObject.NULL:Boolean.TRUE)
                        .put("response_read",read==null?JSONObject.NULL:read)
                        .put("diagnostic_only",true).put("provides_cleanup_proof",false);
            }catch(Throwable ignored){/* Preserve the original failure and cleanup path. */}
        }
        private void persistFirstCreateFailure(){
            if(firstCreateFailure==null||firstCreateFailureSaved)return;
            try{MobiMindPrivateFiles.writeNew(new File(directory,"CREATE-FAILURE.json"),
                    firstCreateFailure.toString().getBytes(StandardCharsets.UTF_8));firstCreateFailureSaved=true;}
            catch(Exception failure){firstCreateFailureWriteFailure=failure.getClass().getName();}
        }
        /** One app-private, no-follow, exclusive file; only the existing drain thread writes it.
         * It is explicitly incomplete until the separate immutable drain receipt says otherwise. */
        private FileDescriptor openBrokerOutputStream()throws Exception{
            File path=new File(directory,"broker-output-stream.txt");
            if(!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("diagnostic path must be canonical");
            FileDescriptor fd=Os.open(path.getPath(),OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL
                    |OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0600);
            try{
                StructStat held=Os.fstat(fd),named=Os.lstat(path.getPath());
                if(!OsConstants.S_ISREG(held.st_mode)||held.st_uid!=android.os.Process.myUid()
                        ||held.st_nlink!=1||(held.st_mode&0777)!=0600||held.st_size!=0
                        ||held.st_dev!=named.st_dev||held.st_ino!=named.st_ino)
                    throw new IOException("diagnostic file identity differs");
                outputStreamOpened=true;return fd;
            }catch(Exception failure){try{Os.close(fd);}catch(Exception ignored){}throw failure;}
        }
        private void outputPersistenceFailed(Exception failure){
            if(outputPersistenceFailure==null)outputPersistenceFailure=failure.getClass().getName();
        }
        private JSONObject streamEvidence()throws Exception{
            return new JSONObject().put("schema","hepta.general-app-broker-output-stream.v1")
                    .put("file","broker-output-stream.txt").put("limit_bytes",BROKER_OUTPUT_LIMIT)
                    .put("opened",outputStreamOpened).put("bytes_written",outputStreamBytes)
                    .put("synced",outputStreamSynced).put("closed",outputStreamClosed)
                    .put("path_identity_checked_after_writes",outputStreamIdentityChecked)
                    .put("drain_finished",outputDrainFinished)
                    .put("persistence_failure",outputPersistenceFailure==null?JSONObject.NULL:outputPersistenceFailure)
                    .put("receipt_failure",drainReceiptFailure==null?JSONObject.NULL:drainReceiptFailure)
                    .put("diagnostic_only",true).put("provides_cleanup_proof",false);
        }
        private void drainBrokerOutput(){
            FileDescriptor stream=null;
            try{
                try{stream=openBrokerOutputStream();}catch(Exception failure){outputPersistenceFailed(failure);}
                try(InputStream in=broker.getInputStream()){
                    byte[] b=new byte[8192];int n;
                    while((n=in.read(b))!=-1){
                        int keep=output.append(b,n);
                        if(stream!=null&&keep>0)try{
                            int at=0;while(at<keep){
                                int wrote=Os.write(stream,b,at,keep-at);
                                if(wrote<=0)throw new IOException("short diagnostic stream write");
                                at+=wrote;outputStreamBytes+=wrote;
                            }
                        }catch(Exception failure){
                            outputPersistenceFailed(failure);
                            try{Os.close(stream);outputStreamClosed=true;}catch(Exception closeFailure){outputPersistenceFailed(closeFailure);}
                            stream=null;
                        }
                    }
                    output.ended();
                }
            }catch(Exception failure){output.failed(failure);}
            finally{
                if(stream!=null){
                    try{
                        StructStat held=Os.fstat(stream),named=Os.lstat(new File(directory,"broker-output-stream.txt").getPath());
                        if(!OsConstants.S_ISREG(held.st_mode)||held.st_uid!=android.os.Process.myUid()
                                ||held.st_nlink!=1||(held.st_mode&0777)!=0600||held.st_size!=outputStreamBytes
                                ||held.st_dev!=named.st_dev||held.st_ino!=named.st_ino)
                            throw new IOException("diagnostic stream path changed");
                        outputStreamIdentityChecked=true;Os.fsync(stream);outputStreamSynced=true;
                    }catch(Exception failure){outputPersistenceFailed(failure);}
                    try{Os.close(stream);outputStreamClosed=true;}catch(Exception failure){outputPersistenceFailed(failure);}
                }
                outputDrainFinished=true;
                // A nonblocking late exit observation never updates cleanup authority.
                Integer lateExit=null;try{lateExit=broker.exitValue();}catch(IllegalThreadStateException running){}
                catch(Exception failure){/* An unavailable exit value remains unknown. */}
                try{
                    BrokerOutput.Capture captured=output.capture(null);byte[] bytes=captured.bytes;
                    JSONObject record=new JSONObject().put("schema","hepta.general-app-broker-drain.v1")
                            .put("task_id",task).put("generation",generation)
                            .put("finished_elapsed_ms",SystemClock.elapsedRealtime())
                            .put("captured_bytes",bytes.length).put("captured_sha256",GeneralAppContract.sha(bytes))
                            .put("output_eof",captured.eof).put("output_overflow",captured.overflow).put("output_read_failed",captured.failed)
                            .put("stream",streamEvidence()).put("process_exit_observed",lateExit!=null)
                            .put("exit_code",lateExit==null?JSONObject.NULL:lateExit)
                            .put("exit_observation","nonblocking_after_drain")
                            .put("diagnostic_only",true).put("provides_cleanup_proof",false);
                    MobiMindPrivateFiles.writeNew(new File(directory,"BROKER-DRAIN.json"),record.toString().getBytes(StandardCharsets.UTF_8));
                }catch(Exception failure){drainReceiptFailure=failure.getClass().getName();}
                // All existing stream/receipt writes are over. A notification is not cleanup authority.
                drainFinalized=true;notifyCompletedBroker();
            }
        }

    void publishTaskTerminal(JSONObject terminal,boolean known)throws Exception{
        if(!"hepta.general-app-task-terminal.v1".equals(terminal.getString("schema"))
                ||!task.equals(terminal.getString("task_id"))||!generation.equals(terminal.getString("generation"))
                ||terminal.getBoolean("cleanup_known")!=known||known&&(!"RELEASED".equals(state)||modelCleanup==null||!modelCleanup.cleanupKnown))
            throw new IllegalStateException("所选应用任务终结记录归属不一致");
        MobiMindPrivateFiles.writeNew(new File(directory,"RESULT.json"),terminal.toString().getBytes(StandardCharsets.UTF_8));
        taskTerminalKnown=known;taskTerminalPublished=true;
        if(known){
            GeneralAppContract.Lease current=GeneralAppSession.pending(app);
            if(!generation.equals(current.generation)||!task.equals(current.task)||!"RELEASED".equals(current.state))
                throw new IllegalStateException("所选应用终结记录不属于当前租约");
            MobiMindPrivateFiles.writeNew(new File(directory,"final-journal.json"),current.bytes());
            MobiMindPrivateFiles.syncDirectory(directory);Os.remove(journal.getPath());MobiMindPrivateFiles.syncDirectory(files.path);
        }else notifyCompletedBroker();
    }
    /** No wait or RPC. Only the original ended Run may request a separate census. */
    private void notifyCompletedBroker(){
        if(taskTerminalPublished&&!taskTerminalKnown&&drainFinalized&&completionNotified.compareAndSet(false,true))
            try{owner.completedBrokerReady(this);}catch(Throwable unavailable){/* Original task evidence remains unchanged. */}
    }
    void requireRetiredOwner(GeneralAppContract.Lease lease)throws Exception{
        if(lease==null||!task.equals(lease.task)||!generation.equals(lease.generation)||display!=lease.display
                ||!scope.sha256.equals(lease.scope.sha256)||!target().sha256.equals(lease.target.sha256)
                ||!closing||!"CLEANUP_UNKNOWN".equals(state)||!taskTerminalPublished||taskTerminalKnown
                ||!spawned||!launchAttempted||display<=1||broker==null||modelCleanup==null||!modelCleanup.cleanupKnown
                ||!task.equals(modelCleanup.taskId)||boot!=lease.boot||created!=lease.created||expires!=lease.expires)
            throw new IllegalStateException("GENERAL_RETIRED_OWNER_RESOURCE_NOT_READY");
    }
    org.trillionnium.hepta.background.GeneralAppRetiredOwnerRecovery.Origin retiredOwnerOrigin(
            GeneralAppContract.Lease lease,String runtime,String profile,boolean requested,boolean retired,
            boolean cancellationDrained,boolean visualDrained,boolean permissionDrained)throws Exception{
        requireRetiredOwner(lease);files.unchanged(app);
        int currentBoot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT);
        org.trillionnium.hepta.background.GeneralAppRetiredOwnerRecovery.Origin result=
                org.trillionnium.hepta.background.GeneralAppRetiredOwnerRecovery.capture(lease,runtime,profile,currentBoot,
                        SystemClock.elapsedRealtime(),requested,retired,cancellationDrained,visualDrained,permissionDrained,
                        modelCleanup.cleanupKnown,permissionBinding!=null,
                        (name,max)->MobiMindPrivateFiles.read(new File(directory,name),max,true).bytes);
        requireRetiredOwner(lease);files.unchanged(app);return result;
    }
    /** Wait only on this retained Process, inside the already running cleanup interval. */
    void awaitRetiredOwnerBrokerExit(GeneralAppContract.Lease lease,long originalCleanupDeadline)throws Exception{
        requireRetiredOwner(lease);Process original=broker;
        long remaining=originalCleanupDeadline-SystemClock.elapsedRealtime();
        if(remaining>0)original.waitFor(remaining,TimeUnit.MILLISECONDS);
        if(broker!=original)throw new IllegalStateException("GENERAL_RETIRED_OWNER_PROCESS_CHANGED");
        // Exit code/EOF are not cleanup proof. The independent checker still samples everything.
    }
    void requireCompletedOwner(GeneralAppContract.Lease lease)throws Exception{
        if(lease==null||!task.equals(lease.task)||!generation.equals(lease.generation)||display!=lease.display
                ||!scope.sha256.equals(lease.scope.sha256)||!target().sha256.equals(lease.target.sha256)
                ||!closing||!"CLEANUP_UNKNOWN".equals(state)||!taskTerminalPublished||taskTerminalKnown||!drainFinalized
                ||modelCleanup==null||!modelCleanup.cleanupKnown||broker==null||outputPersistenceFailure!=null||drainReceiptFailure!=null)
            throw new IllegalStateException("GENERAL_COMPLETED_RESOURCE_NOT_READY");
    }
    org.trillionnium.hepta.background.GeneralAppCompletedRecovery.Origin completedOrigin(
            GeneralAppContract.Lease lease,String runtime,String profile,boolean retired,boolean cancellationDrained,
            boolean visualDrained,boolean permissionDrained)throws Exception{
        requireCompletedOwner(lease);files.unchanged(app);
        // This is the retained Process object, never a PID or a diagnostic receipt.
        int code=broker.exitValue();BrokerOutput.Capture captured=output.capture(null);
        int currentBoot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT);
        org.trillionnium.hepta.background.GeneralAppCompletedRecovery.Origin result=
                org.trillionnium.hepta.background.GeneralAppCompletedRecovery.capture(lease,runtime,profile,currentBoot,
                        SystemClock.elapsedRealtime(),retired,cancellationDrained,visualDrained,permissionDrained,
                        true,code,captured.eof,captured.overflow,captured.failed,drainFinalized,permissionBinding!=null,
                        (name,max)->MobiMindPrivateFiles.read(new File(directory,name),max,true).bytes);
        requireCompletedOwner(lease);files.unchanged(app);return result;
    }
    void modelBeginning()throws Exception{owner.requireCurrent();modelBeginAttempted=true;save(false);}
    ProfileInstallation target(){return selected.target;}
    static JSONObject modelEvidence(LocalInference.TaskCleanup p)throws Exception{
        return new JSONObject().put("cleanup_known",p.cleanupKnown).put("process_started",p.processStarted)
                .put("process_exit_observed",p.processExitObserved).put("exit_code",p.exitCode==null?JSONObject.NULL:p.exitCode)
                .put("generation",p.generation==null?JSONObject.NULL:p.generation).put("task_id",p.taskId)
                .put("receipt_valid",p.receiptValid).put("receipt_sha256",p.receiptSha256==null?JSONObject.NULL:p.receiptSha256);
    }
    private void closeDiagnostics(JSONObject receipt)throws Exception{
        receipt.put("original_task_error",originalTaskFailure==null?JSONObject.NULL:originalTaskFailure)
                .put("display_close_error",diagnosticError(brokerClose==null?null:brokerClose.closeError))
                .put("broker_exit_wait_attempted",brokerClose!=null&&brokerClose.waitAttempted)
                .put("broker_exit_code",brokerClose==null||brokerClose.exitCode==null?JSONObject.NULL:brokerClose.exitCode)
                .put("broker_exit_observation_failure",brokerClose==null||brokerClose.exitError==null?JSONObject.NULL:brokerClose.exitError.getClass().getName())
                .put("broker_exit_observation_error",diagnosticError(brokerClose==null?null:brokerClose.exitError));
    }
    private static Object diagnosticError(Exception error){return error==null?JSONObject.NULL:error.toString();}

    /** Same-thread receipt vocabulary for this actual General close only.
     * A copied journal cannot construct it; it grants no input or cleanup effect. */
    static final class NormalCleanupReply {
        private final GeneralAppResource resource;
        private final JSONObject response;
        private final String responseBytes;
        private final long began,deadline,received;
        private final Thread thread=Thread.currentThread();
        private boolean claimed,retired;
        private NormalCleanupReply(GeneralAppResource resource,BackgroundSession.RootRpcReply actual,
                JSONObject request,JSONObject response)throws Exception{
            this.resource=resource;this.response=response;responseBytes=response.toString();
            began=actual.began;deadline=GeneralAppContract.number(request,"deadline_elapsed_ms");received=SystemClock.elapsedRealtime();
            if(actual.peerUid!=0||actual.response!=response||!resource.closing||!resource.spawned||resource.display<=1
                    ||!"close".equals(request.getString("op"))||!"RELEASED".equals(response.getString("state"))
                    ||!Boolean.TRUE.equals(response.get("ok"))
                    ||!request.getString("request_id").equals(response.getString("request_id"))
                    ||!resource.generation.equals(request.getString("generation"))
                    ||!resource.generation.equals(response.getString("generation"))||GeneralAppContract.number(response,"expires_elapsed_ms")!=resource.expires
                    ||!resource.scope.sha256.equals(request.getString("display_scope_sha256"))
                    ||!resource.selected.target.sha256.equals(request.getString("target_sha256"))
                    ||began<resource.created||received<began||received>=deadline||deadline>resource.expires)
                throw new IOException("original authenticated General close receipt required");
        }
        boolean isResponse(JSONObject actual){return !retired&&actual==response;}
        void claim(JSONObject actual,ProfileInstallation target,PublicOwnGroupPolicy.Scope scope,
                String generation,int display,boolean launched)throws Exception{
            if(Thread.currentThread()!=thread||retired||claimed)throw new IOException("General close receipt already consumed or wrong thread");
            claimed=true;
            if(actual!=response||!responseBytes.equals(actual.toString())||resource.normalCleanupReply!=this
                    ||!resource.closing||!resource.spawned||!"RELEASED".equals(resource.state)
                    ||resource.scope!=scope||!resource.selected.target.same(target)
                    ||!resource.generation.equals(generation)||resource.display!=display||resource.launchAttempted!=launched)
                throw new IOException("General close receipt owner changed");
        }
        void requirePhase(JSONObject phase)throws Exception{
            if(Thread.currentThread()!=thread||retired||!claimed||resource.normalCleanupReply!=this
                    ||!responseBytes.equals(response.toString()))throw new IOException("General close receipt not current");
            BackgroundSession.requireGeneralNormalCleanupPhase(phase,began,deadline,resource.created,resource.expires,received);
        }
        void retire(){retired=true;}
    }

    /** Observations of this resource's Process only. No signal, retry or cleanup proof. */
    static final class BrokerCloseObservation {
        interface CloseAttempt {void run()throws Exception;}
        boolean waitAttempted,exitObserved;
        Integer exitCode;
        Exception closeError,exitError;
        static BrokerCloseObservation observe(Process broker,CloseAttempt close){
            BrokerCloseObservation value=new BrokerCloseObservation();
            try{close.run();}catch(Exception error){value.closeError=error;}
            if(broker!=null){
                value.waitAttempted=true;
                try{
                    value.exitObserved=broker.waitFor(2000,TimeUnit.MILLISECONDS);
                    if(value.exitObserved)value.exitCode=broker.exitValue();
                }catch(Exception error){value.exitObserved=false;value.exitError=error;}
            }
            return value;
        }
    }

    /** Snapshot flags and bytes together; a late EOF cannot describe earlier bytes. */
    static final class BrokerOutput {
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        private boolean overflow,failed,eof;
        private Exception readError;
        void read(Process broker){
            try(InputStream in=broker.getInputStream()){
                byte[] b=new byte[8192];int n;
                while((n=in.read(b))!=-1)append(b,n);
            }catch(Exception error){failed(error);return;}
            ended();
        }
        synchronized int append(byte[] value,int count){
            int keep=Math.min(count,BROKER_OUTPUT_LIMIT-bytes.size());
            if(keep>0)bytes.write(value,0,keep);if(keep<count)overflow=true;
            return keep;
        }
        synchronized void ended(){eof=true;}
        synchronized void failed(Exception error){failed=true;readError=error;}
        Capture await(Thread drain)throws InterruptedException{
            if(drain!=null)drain.join(200);
            return capture(drain);
        }
        synchronized Capture capture(Thread drain){
            return new Capture(bytes.toByteArray(),eof,overflow,failed,
                    drain!=null&&drain.isAlive(),readError);
        }
        static final class Capture {
            final byte[] bytes;final boolean eof,overflow,failed,drainAlive;final Exception readError;
            Capture(byte[] bytes,boolean eof,boolean overflow,boolean failed,boolean drainAlive,Exception readError){
                this.bytes=bytes;this.eof=eof;this.overflow=overflow;this.failed=failed;
                this.drainAlive=drainAlive;this.readError=readError;
            }
            boolean complete(){return eof&&!overflow&&!failed&&!drainAlive;}
        }
    }
    private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
}

