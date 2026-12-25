package org.trillionnium.hepta.local;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.system.Os;
import android.view.Display;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.trillionnium.hepta.background.BrokerProtocol;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ExplicitAgentContract;
import org.trillionnium.hepta.background.ExplicitReadTaskIntent;
import org.trillionnium.hepta.background.PublicOwnGroupPolicy;
import org.trillionnium.hepta.background.WindowOwnership;

/** The unchanged six-operation protocol5 resource layer beneath a separately
 * authorized model task. It grants no AX action and never signals a process. */
final class ExplicitAgentResource {
    interface Owner {void requireCurrent();boolean cancelled();}

        final ExplicitProfilePreferences.Selection selected;
        final String task,generation,nonce;
        final Owner owner;final ExplicitReadTaskIntent intent;final String authorizationSha256;
        final LocalProbeApplication app;boolean modelBeginAttempted;LocalInference.TaskCleanup modelCleanup;
        final QualificationScopeConfig.FilesRoot files;
        final File directory,journal;
        final long created,expires;
        final int boot;
        final PublicOwnGroupPolicy.Scope scope;
        final Object scopeOwner=new Object();final PublicOwnGroupPolicy.LiveLease live;
        volatile String state="RESERVED";volatile int display=-1;volatile boolean spawned,launchAttempted,closing;
        JSONObject last;Process broker;Thread drain;
        final ByteArrayOutputStream output=new ByteArrayOutputStream();volatile boolean overflow,outputFailed,outputEof;
        ExplicitAgentResource(LocalProbeApplication app,ExplicitProfilePreferences.Selection selected,String task,Owner owner,ExplicitReadTaskIntent intent,String authorizationSha256)throws Exception{
            this.app=app;this.selected=selected;this.task=task;this.owner=owner;this.intent=intent;this.authorizationSha256=authorizationSha256;
            files=new QualificationScopeConfig.FilesRoot(app);journal=new File(files.path,ExplicitAgentContract.JOURNAL);
            if(MobiMindPrivateFiles.exists(journal))throw new IllegalStateException("上次所选应用会话仍未退出");
            File parent=MobiMindPrivateFiles.directory(new File(files.path,"explicit-agent-v1"),false);
            directory=MobiMindPrivateFiles.directory(new File(parent,task),true);
            generation=UUID.randomUUID().toString();created=SystemClock.elapsedRealtime();expires=created+ExplicitAgentContract.TTL_MS;
            boot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT);
            scope=new PublicOwnGroupPolicy.Scope(task,intent.ownerSha256,generation,android.os.Process.myUid(),selected.target,created,expires,boot);
            live=new PublicOwnGroupPolicy.LiveLease(scopeOwner,scope);
            byte[] random=new byte[32];new SecureRandom().nextBytes(random);StringBuilder n=new StringBuilder();for(byte b:random)n.append(String.format(java.util.Locale.ROOT,"%02x",b&255));nonce=n.toString();
            MobiMindPrivateFiles.writeNew(new File(directory,"cleanup.key"),nonce.getBytes(StandardCharsets.US_ASCII));save(true);
        }
        JSONObject record()throws Exception{return new JSONObject().put("schema",ExplicitAgentContract.SCHEMA).put("capability",ExplicitReadTaskIntent.CAPABILITY)
                .put("task_id",task).put("generation",generation).put("owner_uid",android.os.Process.myUid()).put("boot_count",boot)
                .put("created_elapsed_ms",created).put("expires_elapsed_ms",expires).put("choice_wire",selected.choice.wire())
                .put("target_wire",selected.target.wire()).put("target_sha256",selected.target.sha256)
                .put("scope_wire",scope.wire()).put("scope_sha256",scope.sha256).put("state",state)
                .put("spawn_attempted",spawned).put("launch_attempted",launchAttempted).put("display_id",display)
                .put("last_response",last==null?JSONObject.NULL:new JSONObject(last.toString()))
                .put("owner_instruction",intent.owner).put("owner_sha256",intent.ownerSha256).put("intent_sha256",intent.sha256)
                .put("authorization_sha256",authorizationSha256).put("model_begin_attempted",modelBeginAttempted)
                .put("model_cleanup",modelCleanup==null?JSONObject.NULL:modelEvidence(modelCleanup))
                .put("retained_nonce_sha256",ExplicitAgentContract.sha(nonce.getBytes(StandardCharsets.US_ASCII)));}
        synchronized void save(boolean fresh)throws Exception{
            files.unchanged(app);byte[] bytes=record().toString().getBytes(StandardCharsets.UTF_8);new ExplicitAgentContract.Lease(bytes,android.os.Process.myUid());
            if(fresh){MobiMindPrivateFiles.writeNew(journal,bytes);return;}
            ExplicitAgentContract.Lease before=ExplicitAgentSession.pending(app);if(!generation.equals(before.generation)||!task.equals(before.task))throw new IllegalStateException("所选应用会话归属已变化");
            File tmp=new File(files.path,ExplicitAgentContract.JOURNAL+"."+UUID.randomUUID().toString()+".pending");
            MobiMindPrivateFiles.writeNew(tmp,bytes);Os.rename(tmp.getPath(),journal.getPath());MobiMindPrivateFiles.syncDirectory(files.path);
        }
        void requireReadActive(){
            owner.requireCurrent();
            if(closing||!"ACTIVE".equals(state)||owner.cancelled()||SystemClock.elapsedRealtime()>=expires)
                throw new IllegalStateException("所选应用会话已停止或过期");
        }
        void start()throws Exception{
            owner.requireCurrent();
            File apk=new File(app.getApplicationInfo().sourceDir).getCanonicalFile();if(!apk.isFile())throw new IllegalStateException("当前安装不可核验");
            String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.BackgroundDisplayBroker"
                    +" --socket "+quote("hepta-bg-"+generation)+" --owner-uid "+android.os.Process.myUid()+" --generation "+quote(generation)
                    +" --allowed-packages "+quote(selected.target.packageName)+" --explicit-profile-target-v2 "+quote(selected.target.wire())
                    +" --public-own-group-scope "+quote(scope.wire())+" --retained-cleanup-token-sha256 "+quote(ExplicitAgentContract.sha(nonce.getBytes(StandardCharsets.US_ASCII)))
                    +" --ttl-ms "+ExplicitAgentContract.TTL_MS+" --expires-elapsed-ms "+expires;
            owner.requireCurrent();
            state="STARTING";spawned=true;save(false);owner.requireCurrent();
            broker=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();
            drain=new Thread(()->{try(InputStream in=broker.getInputStream()){byte[] b=new byte[8192];int n;
                while((n=in.read(b))!=-1)synchronized(output){if(output.size()+n<=2097152)output.write(b,0,n);else overflow=true;}outputEof=true;
            }catch(Exception error){outputFailed=true;}},"hepta-explicit-agent-broker-output");drain.setDaemon(true);drain.start();
            long until=SystemClock.elapsedRealtime()+4500;
            while(true){
                if(owner.cancelled())throw new IllegalStateException("所选应用任务已停止");
                try{rpc("create",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+3000),false);break;}
                catch(BackgroundSession.ConnectionUnavailable noWrite){if(SystemClock.elapsedRealtime()>=until)throw noWrite;Thread.sleep(80);}
            }
            requireReadActive();save(false);launchAttempted=true;save(false);
            rpc("launch",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+7000),false);save(false);
        }
        WindowOwnership window(int id,int task,long deadline)throws Exception{
            requireReadActive();JSONObject reply=rpc("window",id,task,deadline,false);
            WindowOwnership proof=WindowOwnership.fromWire(reply.getString("window_ownership_wire"),selected.target);
            proof.requireMatches(selected.target,generation,display,id,task,SystemClock.elapsedRealtime());return proof;
        }
        JSONObject rpc(String operation,int window,int task,long deadline,boolean closingCall)throws Exception{
            if(!closingCall)owner.requireCurrent();
            long now=SystemClock.elapsedRealtime();if(deadline<=now||deadline>now+10000)throw new IllegalStateException("所选应用请求截止时间不合法");
            JSONObject request=new JSONObject().put("version",BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION).put("op",operation)
                    .put("request_id",UUID.randomUUID().toString()).put("generation",generation).put("deadline_elapsed_ms",deadline)
                    .put("target_sha256",selected.target.sha256).put("display_scope_sha256",scope.sha256);
            if("launch".equals(operation)||"window".equals(operation))request.put("package",selected.target.packageName);
            if("window".equals(operation))request.put("window_id",window).put("task_id",task);
            BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
            BackgroundSession.RootRpcReply result=BackgroundSession.exchangeWithPeer("hepta-bg-"+generation,generation,request,
                    (int)Math.min(10500,deadline-now+500),closingCall?null:owner::cancelled);
            JSONObject reply=result.response;ExplicitProfileTarget actual=ExplicitProfileTarget.fromWire(reply.getString("profile_target_wire"));
            if(!selected.target.same(actual))throw new IllegalStateException("所选应用响应安装身份发生变化");
            int id=ExplicitAgentContract.integer(reply,"display_id");String next=reply.getString("state");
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
        PublicOwnGroupPolicy.AppDisplay appDisplay(int id)throws Exception{
            long before=SystemClock.elapsedRealtime();DisplayManager m=(DisplayManager)app.getSystemService(Context.DISPLAY_SERVICE);Display d=m==null?null:m.getDisplay(id);
            if(id<=1||d==null||!d.isValid()||d.getDisplayId()!=id||!("hepta-bg-"+generation).equals(d.getName()))throw new IllegalStateException("所选应用后台屏幕身份不一致");
            return new PublicOwnGroupPolicy.AppDisplay(id,d.getName(),d.getFlags(),d.isValid(),before,SystemClock.elapsedRealtime());
        }
        boolean displayAbsent(){DisplayManager m=(DisplayManager)app.getSystemService(Context.DISPLAY_SERVICE);if(m==null)return false;
            Display[] ds=m.getDisplays();if(ds==null)return false;for(Display d:ds)if(d==null||d.getDisplayId()==display||("hepta-bg-"+generation).equals(d.getName()))return false;return true;}
        private boolean displayCleanupKnown,displayExit;
        private JSONObject displayCleanup;
        private String displayFailure;
        /** Retire action ownership and close the original VD before waiting on
         * the possibly 44-second NPU shutdown grace. No lease is renewed. */
        void closeDisplay(String failure)throws Exception{
            closing=true;live.retire(scopeOwner);state="CLOSING";save(false);displayFailure=failure;
            try{
                if(!spawned){displayCleanupKnown=true;displayExit=true;}
                else{
                    JSONObject reply=last;
                    if(reply==null||!"RELEASED".equals(reply.opt("state")))
                        reply=rpc("close",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+4000),true);
                    if(reply!=null&&Boolean.TRUE.equals(reply.get("ok"))&&"RELEASED".equals(reply.get("state"))&&displayAbsent()){
                        displayCleanup=BackgroundSession.checkedProfileCleanup(reply,selected.target,scope,generation,display,launchAttempted);
                        displayCleanupKnown=true;
                    }
                    if(broker!=null)displayExit=broker.waitFor(2000,TimeUnit.MILLISECONDS);
                    displayCleanupKnown&=displayExit;
                }
            }catch(Exception refused){displayCleanupKnown=false;displayFailure=HeptaAccessibilityService.message(refused);}
            state=displayCleanupKnown?"CLOSING":"CLEANUP_UNKNOWN";save(false);
            JSONObject receipt=new JSONObject().put("schema","hepta.explicit-agent-display-close.v1").put("task_id",task).put("generation",generation)
                    .put("target_sha256",selected.target.sha256).put("scope_sha256",scope.sha256).put("display_id",display)
                    .put("display_cleanup_known",displayCleanupKnown).put("broker_exit_observed",displayExit)
                    .put("model_cleanup_still_required",true).put("cleanup",displayCleanup==null?JSONObject.NULL:displayCleanup)
                    .put("error",displayFailure==null?JSONObject.NULL:displayFailure).put("finished_elapsed_ms",SystemClock.elapsedRealtime());
            MobiMindPrivateFiles.writeNew(new File(directory,"DISPLAY-CLOSE.json"),receipt.toString().getBytes(StandardCharsets.UTF_8));
        }
        boolean finishCleanup(JSONObject observed,String failure,LocalInference.TaskCleanup model,boolean goalVerified,int actions)throws Exception{
            modelCleanup=LocalInference.TaskCleanup.requireTask(task,model);
            boolean known=closing&&displayCleanupKnown&&displayExit&&modelCleanup.cleanupKnown&&displayAbsent();
            state=known?"RELEASED":"CLEANUP_UNKNOWN";save(false);
            if(drain!=null)drain.join(200);byte[] brokerBytes;synchronized(output){brokerBytes=output.toByteArray();}
            MobiMindPrivateFiles.writeNew(new File(directory,"broker-output.txt"),brokerBytes);
            String error=failure==null?displayFailure:failure;
            JSONObject terminal=new JSONObject().put("schema","hepta.explicit-agent-resource-terminal.v1").put("task_id",task).put("generation",generation)
                    .put("target_sha256",selected.target.sha256).put("scope_sha256",scope.sha256).put("cleanup_known",known)
                    .put("display_cleanup_known",displayCleanupKnown).put("broker_exit_observed",displayExit)
                    .put("broker_output_eof",outputEof).put("broker_output_overflow",overflow).put("broker_output_read_failed",outputFailed)
                    .put("broker_output_sha256",ExplicitAgentContract.sha(brokerBytes)).put("last_observation_saved",observed!=null)
                    .put("model_cleanup",modelEvidence(modelCleanup)).put("business_goal_verified",goalVerified&&known)
                    .put("action_attempts",actions).put("physical_input_count",0)
                    .put("cleanup",displayCleanup==null?JSONObject.NULL:displayCleanup).put("error",error==null?JSONObject.NULL:error);
            MobiMindPrivateFiles.writeNew(new File(directory,"RESOURCE-RESULT.json"),terminal.toString().getBytes(StandardCharsets.UTF_8));return known;
        }

    void publishTaskTerminal(JSONObject terminal,boolean known)throws Exception{
        if(!"hepta.explicit-read-task-terminal.v1".equals(terminal.getString("schema"))
                ||!task.equals(terminal.getString("task_id"))||!generation.equals(terminal.getString("generation"))
                ||terminal.getBoolean("cleanup_known")!=known||known&&(!"RELEASED".equals(state)||modelCleanup==null||!modelCleanup.cleanupKnown))
            throw new IllegalStateException("所选应用任务终结记录归属不一致");
        MobiMindPrivateFiles.writeNew(new File(directory,"RESULT.json"),terminal.toString().getBytes(StandardCharsets.UTF_8));
        if(known){
            ExplicitAgentContract.Lease current=ExplicitAgentSession.pending(app);
            if(!generation.equals(current.generation)||!task.equals(current.task)||!"RELEASED".equals(current.state))
                throw new IllegalStateException("所选应用终结记录不属于当前租约");
            MobiMindPrivateFiles.writeNew(new File(directory,"final-journal.json"),current.bytes());
            MobiMindPrivateFiles.syncDirectory(directory);Os.remove(journal.getPath());MobiMindPrivateFiles.syncDirectory(files.path);
        }
    }
    void modelBeginning()throws Exception{owner.requireCurrent();modelBeginAttempted=true;save(false);}
    ExplicitProfileTarget target(){return selected.target;}
    static JSONObject modelEvidence(LocalInference.TaskCleanup p)throws Exception{
        return new JSONObject().put("cleanup_known",p.cleanupKnown).put("process_started",p.processStarted)
                .put("process_exit_observed",p.processExitObserved).put("exit_code",p.exitCode==null?JSONObject.NULL:p.exitCode)
                .put("generation",p.generation==null?JSONObject.NULL:p.generation).put("task_id",p.taskId)
                .put("receipt_valid",p.receiptValid).put("receipt_sha256",p.receiptSha256==null?JSONObject.NULL:p.receiptSha256);
    }
    private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
}
