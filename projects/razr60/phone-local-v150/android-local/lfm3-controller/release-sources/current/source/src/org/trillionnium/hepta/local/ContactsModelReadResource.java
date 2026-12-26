package org.trillionnium.hepta.local;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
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
import java.util.concurrent.CopyOnWriteArrayList;
import org.json.JSONObject;
import org.trillionnium.hepta.background.BrokerProtocol;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ExplicitReadOnlyContract;
import org.trillionnium.hepta.background.ContactsModelReadContract;
import org.trillionnium.hepta.background.PublicOwnGroupPolicy;
import org.trillionnium.hepta.background.WindowOwnership;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.ContactsReadOnlyPlan;

/** Independent Contacts readonly resource. Broker v5 is unchanged; original
 * owner/runtime/model and both installed identities live in a separate journal. */
final class ContactsModelReadResource implements ContactsModelObservation.Source {
    interface Owner {
        void requireCurrent();
        boolean cancelled();
        String owner();
        TaskAuthorization authorization();
        LocalModelEngine.RuntimeGeneration runtime();
    }
    final LocalProbeApplication app;
    final Owner owner;
    final ExplicitProfilePreferences.Selection selected;
    final String task,generation,nonce;
    final QualificationScopeConfig.FilesRoot files;
    final File directory,journal;
    final long created,expires,workDeadline;
    final int boot;
    final PublicOwnGroupPolicy.Scope scope;
    final Object scopeOwner=new Object();final PublicOwnGroupPolicy.LiveLease live;
    volatile String state="RESERVED";volatile int display=-1;
    volatile boolean spawned,launchAttempted,closing,modelReservationAttempted,modelBeginReturned,modelRequestAttempted;
    JSONObject last;ContactsReadOnlyPlan contactsPlan;Process broker;Thread drain;
    final ByteArrayOutputStream output=new ByteArrayOutputStream();
    volatile boolean overflow,outputFailed,outputEof;
    private ContactsModelReadResult.Identity identity;
    private LocalInference.TaskCleanup modelCleanup;
    private JSONObject displayCleanup;private boolean displayKnown,brokerExit;
    private Integer brokerExitCode;

    ContactsModelReadResource(LocalProbeApplication app,ExplicitProfilePreferences.Selection selected,String task,Owner owner)throws Exception{
        if(app==null||selected==null||owner==null||!ContactsReadOnlyPlan.applies(selected.target))
            throw new IllegalArgumentException("CONTACTS_MODEL_EXACT_TARGET");
        owner.requireCurrent();GeneralAppPageReadResult.requireOwner(owner.owner(),selected.choice.label,owner.authorization());
        if(owner.runtime().configuration().profile!=ModelProfile.QWEN35_4B
                ||!GeneralAppNativeSearchProposal.configured(owner.runtime().configuration()))
            throw new IllegalStateException("CONTACTS_MODEL_QWEN_CONFIGURATION");
        this.app=app;this.owner=owner;this.selected=selected;this.task=task;LocalInference.TaskCleanup.requireTaskId(task);
        files=new QualificationScopeConfig.FilesRoot(app);journal=new File(files.path,ContactsModelReadContract.JOURNAL);
        if(MobiMindPrivateFiles.exists(journal))throw new IllegalStateException("上次通讯录模型只读会话尚未退出");
        File parent=MobiMindPrivateFiles.directory(new File(files.path,"contacts-model-read-v1"),false);
        directory=MobiMindPrivateFiles.directory(new File(parent,task),true);
        generation=UUID.randomUUID().toString();created=SystemClock.elapsedRealtime();expires=created+ContactsModelReadContract.TTL_MS;
        workDeadline=expires-ContactsModelReadContract.CLEANUP_RESERVE_MS;
        boot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT);
        scope=new PublicOwnGroupPolicy.Scope(task,owner.authorization().instructionSha256,generation,android.os.Process.myUid(),selected.target,created,expires,boot);
        live=new PublicOwnGroupPolicy.LiveLease(scopeOwner,scope);
        byte[] random=new byte[32];new SecureRandom().nextBytes(random);StringBuilder n=new StringBuilder();
        for(byte b:random)n.append(String.format(java.util.Locale.ROOT,"%02x",b&255));nonce=n.toString();
        MobiMindPrivateFiles.writeNew(new File(directory,"cleanup.key"),nonce.getBytes(StandardCharsets.US_ASCII));save(true);
    }
    static ContactsModelReadContract.Lease pending(Context context)throws Exception{
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);
        return new ContactsModelReadContract.Lease(MobiMindPrivateFiles.read(new File(root.path,ContactsModelReadContract.JOURNAL),
                ContactsModelReadContract.MAX_JOURNAL,true).bytes,android.os.Process.myUid());
    }
    static JSONObject modelEvidence(LocalInference.TaskCleanup m)throws Exception{
        return new JSONObject().put("cleanup_known",m.cleanupKnown).put("process_started",m.processStarted)
                .put("process_exit_observed",m.processExitObserved).put("exit_code",m.exitCode==null?JSONObject.NULL:m.exitCode)
                .put("generation",m.generation==null?JSONObject.NULL:m.generation).put("task_id",m.taskId)
                .put("receipt_valid",m.receiptValid).put("receipt_sha256",m.receiptSha256==null?JSONObject.NULL:m.receiptSha256);
    }
    JSONObject record()throws Exception{
        LocalModelEngine.RuntimeGeneration runtime=owner.runtime();
        return new JSONObject().put("schema",ContactsModelReadContract.SCHEMA).put("capability",ContactsModelReadContract.CAPABILITY).put("task_id",task).put("generation",generation)
                .put("owner_uid",android.os.Process.myUid()).put("boot_count",boot).put("created_elapsed_ms",created)
                .put("expires_elapsed_ms",expires).put("work_deadline_elapsed_ms",workDeadline)
                .put("choice_wire",selected.choice.wire()).put("target_wire",selected.target.wire()).put("target_sha256",selected.target.sha256)
                .put("scope_wire",scope.wire()).put("scope_sha256",scope.sha256).put("state",state)
                .put("spawn_attempted",spawned).put("launch_attempted",launchAttempted).put("display_id",display)
                .put("last_response",last==null?JSONObject.NULL:new JSONObject(last.toString()))
                .put("retained_nonce_sha256",ExplicitReadOnlyContract.sha(nonce.getBytes(StandardCharsets.US_ASCII)))
                .put("original_owner",owner.owner()).put("authorization_sha256",owner.authorization().sha256)
                .put("runtime_generation",runtime.id).put("runtime_config_sha256",runtime.source.sha()).put("model_profile",runtime.configuration().profile.id)
                .put("compute",runtime.configuration().compute).put("context_tokens",runtime.configuration().contextTokens).put("threads",runtime.configuration().threads)
                .put("model_reservation_attempted",modelReservationAttempted).put("model_begin_returned",modelBeginReturned)
                .put("model_request_attempted",modelRequestAttempted).put("model_cleanup",modelCleanup==null?JSONObject.NULL:modelEvidence(modelCleanup));
    }
    synchronized void save(boolean fresh)throws Exception{
        files.unchanged(app);byte[] bytes=record().toString().getBytes(StandardCharsets.UTF_8);
        new ContactsModelReadContract.Lease(bytes,android.os.Process.myUid());
        if(fresh){MobiMindPrivateFiles.writeNew(journal,bytes);return;}
        ContactsModelReadContract.Lease before=pending(app);
        if(!generation.equals(before.generation)||!task.equals(before.task))throw new IllegalStateException("通讯录模型会话归属已变化");
        File tmp=new File(files.path,ContactsModelReadContract.JOURNAL+"."+UUID.randomUUID().toString()+".pending");
        MobiMindPrivateFiles.writeNew(tmp,bytes);Os.rename(tmp.getPath(),journal.getPath());MobiMindPrivateFiles.syncDirectory(files.path);
    }
    void markModelReservationAttempt()throws Exception{
        owner.requireCurrent();if(modelReservationAttempted)throw new IllegalStateException("CONTACTS_MODEL_RESERVATION_ONCE");
        modelReservationAttempted=true;save(false);
    }
    /** Record the actual begin return, even if Stop arrived meanwhile. No new authority. */
    void modelBeginReturned()throws Exception{
        if(!modelReservationAttempted||modelBeginReturned)throw new IllegalStateException("CONTACTS_MODEL_BEGIN_ORDER");
        modelBeginReturned=true;save(false);
    }
    void markModelRequestAttempt()throws Exception{
        requireReadActive();
        if(!modelBeginReturned||modelRequestAttempted)throw new IllegalStateException("CONTACTS_MODEL_REQUEST_ONCE");
        modelRequestAttempted=true;save(false);
    }
    void modelEnded(LocalInference.TaskCleanup proof)throws Exception{
        modelCleanup=LocalInference.TaskCleanup.requireTask(task,proof);save(false);
    }
    public void requireReadActive(){
        owner.requireCurrent();
        if(closing||!"ACTIVE".equals(state)||owner.cancelled()||SystemClock.elapsedRealtime()>=workDeadline)
            throw new IllegalStateException("通讯录模型只读会话已停止或过期");
        live.requireAdmission(scopeOwner,SystemClock.elapsedRealtime());
    }
    public ContactsModelReadResult.Identity identity(){
        requireReadActive();if(identity==null)throw new IllegalStateException("CONTACTS_MODEL_ORIGINAL_PLAN_UNAVAILABLE");return identity;
    }
    public int displayId(){requireReadActive();return display;}
    public void requireCurrentInstallations()throws Exception{
        requireReadActive();rpc("state",-1,-1,Math.min(workDeadline,SystemClock.elapsedRealtime()+3000),false);
        if(identity==null||contactsPlan==null||identity.plan!=contactsPlan)throw new IllegalStateException("CONTACTS_MODEL_PLAN_CHANGED");
        PublicOwnGroupPolicy.AppDisplay current=appDisplay(display);live.current(scopeOwner,SystemClock.elapsedRealtime(),current);
    }
    void start()throws Exception{
        owner.requireCurrent();
        File apk=new File(app.getApplicationInfo().sourceDir).getCanonicalFile();if(!apk.isFile())throw new IllegalStateException("当前安装不可核验");
        String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.BackgroundDisplayBroker"
                +" --socket "+quote("hepta-bg-"+generation)+" --owner-uid "+android.os.Process.myUid()+" --generation "+quote(generation)
                +" --allowed-packages "+quote(selected.target.packageName)+" --explicit-profile-target-v2 "+quote(selected.target.wire())
                +" --public-own-group-scope "+quote(scope.wire())+" --retained-cleanup-token-sha256 "+quote(ExplicitReadOnlyContract.sha(nonce.getBytes(StandardCharsets.US_ASCII)))
                +" --ttl-ms "+ContactsModelReadContract.TTL_MS+" --expires-elapsed-ms "+expires;
        owner.requireCurrent();
        state="STARTING";spawned=true;save(false);owner.requireCurrent();
        broker=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();
        drain=new Thread(()->{try(InputStream in=broker.getInputStream()){byte[] b=new byte[8192];int n;
            while((n=in.read(b))!=-1)synchronized(output){if(output.size()+n<=2097152)output.write(b,0,n);else overflow=true;}outputEof=true;
        }catch(Exception error){outputFailed=true;}},"hepta-contacts-model-broker-output");drain.setDaemon(true);drain.start();
        long until=SystemClock.elapsedRealtime()+4500;
        while(true){
            if(owner.cancelled())throw new IllegalStateException("只读任务已停止");
            try{rpc("create",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+3000),false);break;}
            catch(BackgroundSession.ConnectionUnavailable noWrite){if(SystemClock.elapsedRealtime()>=until)throw noWrite;Thread.sleep(80);}
        }
        requireReadActive();
        if(contactsPlan==null)throw new IllegalStateException("CONTACTS_MODEL_PLAN_MISSING_BEFORE_LAUNCH");
        LocalModelEngine.RuntimeGeneration runtime=owner.runtime();
        identity=new ContactsModelReadResult.Identity(contactsPlan,scope,owner.owner(),selected.choice.label,owner.authorization(),
                ExplicitReadOnlyContract.sha((selected.choice.wire()+"\n"+selected.target.wire()).getBytes(StandardCharsets.UTF_8)),
                runtime.id,runtime.source.sha(),runtime.configuration().profile.id,workDeadline);
        save(false);launchAttempted=true;save(false);
        rpc("launch",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+7000),false);save(false);
    }
    public WindowOwnership window(int id,int task,long deadline)throws Exception{
        requireReadActive();JSONObject reply=rpc("window",id,task,deadline,false);
        WindowOwnership proof=contactsPlan==null?WindowOwnership.fromWire(reply.getString("window_ownership_wire"),selected.target):
                    WindowOwnership.fromContactsWire(reply.getString("window_ownership_wire"),contactsPlan,scope);
        proof.requireMatches(contactsPlan==null?selected.target:contactsPlan.logical,generation,display,id,task,SystemClock.elapsedRealtime());return proof;
    }
    JSONObject rpc(String operation,int window,int task,long deadline,boolean closingCall)throws Exception{
        if(!closingCall)owner.requireCurrent();
        long now=SystemClock.elapsedRealtime();if(deadline<=now||deadline>now+10000)throw new IllegalStateException("只读请求截止时间不合法");
        JSONObject request=new JSONObject().put("version",BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION).put("op",operation)
                .put("request_id",UUID.randomUUID().toString()).put("generation",generation).put("deadline_elapsed_ms",deadline)
                .put("target_sha256",selected.target.sha256).put("display_scope_sha256",scope.sha256);
        if("launch".equals(operation)||"window".equals(operation))request.put("package",selected.target.packageName);
        if("window".equals(operation))request.put("window_id",window).put("task_id",task);
        BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        BackgroundSession.RootRpcReply result=BackgroundSession.exchangeWithPeer("hepta-bg-"+generation,generation,request,
                (int)Math.min(10500,deadline-now+500),closingCall?null:owner::cancelled);
        JSONObject reply=result.response;ExplicitProfileTarget actual=ExplicitProfileTarget.fromWire(reply.getString("profile_target_wire"));
        if(!selected.target.same(actual))throw new IllegalStateException("只读响应安装身份发生变化");
        if(reply.has("readonly_launch_plan")){
            ContactsReadOnlyPlan declared=ContactsReadOnlyPlan.fromEvidence(reply.getJSONObject("readonly_launch_plan"),selected.target);
            if(contactsPlan!=null&&!contactsPlan.sha256.equals(declared.sha256))throw new IllegalStateException("只读应用跳转声明已变化");
            if(contactsPlan==null)contactsPlan=declared;
        }else if(contactsPlan!=null||ContactsReadOnlyPlan.applies(selected.target)&&Boolean.TRUE.equals(reply.get("ok"))&&"ACTIVE".equals(reply.get("state")))
            throw new IllegalStateException("缺少原通讯录只读应用跳转声明");
        int id=ExplicitReadOnlyContract.integer(reply,"display_id");String next=reply.getString("state");
        if(display>1&&id!=display)throw new IllegalStateException("只读响应屏幕身份发生变化");
        if("ACTIVE".equals(next)&&Boolean.TRUE.equals(reply.get("ok"))){
            if(id<=1||closing||closingCall||reply.getLong("expires_elapsed_ms")!=expires
                    ||!Boolean.TRUE.equals(reply.get("profile_current_identity_verified"))
                    ||!Boolean.FALSE.equals(reply.get("public_scope_admission_retired"))||!Boolean.FALSE.equals(reply.get("public_scope_closing")))
                throw new IllegalStateException("只读响应租约不可使用");
            PublicOwnGroupPolicy.Readback proof=PublicOwnGroupPolicy.Readback.fromWire(reply.getString("public_own_group_readback_wire"),scope);
            PublicOwnGroupPolicy.AppDisplay appDisplay=appDisplay(id);if(proof.display.displayId!=id)throw new IllegalStateException("只读实际屏幕不一致");
            live.registerRootRpc(scopeOwner,proof,result.peerUid,request.getString("request_id"),result.began,SystemClock.elapsedRealtime(),appDisplay);
        }
        last=new JSONObject(reply.toString());state=next;if(id>1)display=id;
        if(!closingCall&&!Boolean.TRUE.equals(reply.get("ok")))throw new IllegalStateException("后台只读请求未通过："+reply.optString("error"));
        return reply;
    }
    PublicOwnGroupPolicy.AppDisplay appDisplay(int id)throws Exception{
        long before=SystemClock.elapsedRealtime();DisplayManager m=(DisplayManager)app.getSystemService(Context.DISPLAY_SERVICE);Display d=m==null?null:m.getDisplay(id);
        if(id<=1||d==null||!d.isValid()||d.getDisplayId()!=id||!("hepta-bg-"+generation).equals(d.getName()))throw new IllegalStateException("所选应用后台屏幕身份不一致");
        return new PublicOwnGroupPolicy.AppDisplay(id,d.getName(),d.getFlags(),d.isValid(),before,SystemClock.elapsedRealtime());
    }
    boolean displayAbsent(){DisplayManager m=(DisplayManager)app.getSystemService(Context.DISPLAY_SERVICE);if(m==null)return false;
        Display[] ds=m.getDisplays();if(ds==null)return false;for(Display d:ds)if(d==null||d.getDisplayId()==display||("hepta-bg-"+generation).equals(d.getName()))return false;return true;}
    boolean closeDisplay()throws Exception{
        closing=true;live.retire(scopeOwner);boolean known=false,exit=false;
        try{
            if(!spawned){known=true;exit=true;}
            else{
                JSONObject reply=last;
                if(reply==null||!"RELEASED".equals(reply.opt("state")))
                    reply=rpc("close",-1,-1,Math.min(expires,SystemClock.elapsedRealtime()+4000),true);
                if(reply!=null&&Boolean.TRUE.equals(reply.get("ok"))&&"RELEASED".equals(reply.get("state"))&&displayAbsent()){
                    displayCleanup=contactsPlan==null?BackgroundSession.checkedProfileCleanup(reply,selected.target,scope,generation,display,launchAttempted)
                            :BackgroundSession.checkedContactsReadOnlyCleanup(reply,contactsPlan,scope,generation,display,launchAttempted);
                    known=true;
                }
                if(broker!=null){exit=broker.waitFor(2000,TimeUnit.MILLISECONDS);if(exit)brokerExitCode=broker.exitValue();}
                known=known&&exit;
            }
        }finally{
            if(drain!=null)drain.join(1000);
            brokerExit=exit;displayKnown=known&&(!spawned||outputEof&&!overflow&&!outputFailed);
            state=displayKnown?"RELEASED":"CLEANUP_UNKNOWN";save(false);
            byte[] bytes;synchronized(output){bytes=output.toByteArray();}
            MobiMindPrivateFiles.writeNew(new File(directory,"broker-output.txt"),bytes);
        }
        return displayKnown;
    }
    boolean brokerDrained(){return !spawned||brokerExit&&outputEof&&!overflow&&!outputFailed&&Integer.valueOf(0).equals(brokerExitCode);}
    JSONObject cleanupEvidence()throws Exception{
        return new JSONObject().put("display_cleanup_known",displayKnown).put("broker_exit_observed",brokerExit)
                .put("broker_exit_code",brokerExitCode==null?JSONObject.NULL:brokerExitCode).put("broker_output_eof",outputEof)
                .put("broker_output_overflow",overflow).put("broker_output_read_failed",outputFailed)
                .put("cleanup",displayCleanup==null?JSONObject.NULL:displayCleanup);
    }
    /** Two-chain cleanup alone retires the original journal. Failed/cancelled reads never become verified. */
    void publishTerminal(JSONObject terminal)throws Exception{
        if(terminal==null||!task.equals(terminal.getString("task_id"))||!generation.equals(terminal.getString("generation")))
            throw new IllegalStateException("CONTACTS_MODEL_TERMINAL_IDENTITY");
        if(terminal.getBoolean("model_binding_established")!=modelBeginReturned)throw new IllegalStateException("CONTACTS_MODEL_TERMINAL_BEGIN_IDENTITY");
        boolean known=displayKnown&&modelCleanup!=null&&modelCleanup.cleanupKnown&&(!modelReservationAttempted||modelBeginReturned)
                &&Boolean.TRUE.equals(terminal.get("model_callbacks_drained"));
        if(terminal.getBoolean("cleanup_known")!=known)throw new IllegalStateException("CONTACTS_MODEL_TERMINAL_CLEANUP");
        MobiMindPrivateFiles.writeNew(new File(directory,"RESULT.json"),terminal.toString().getBytes(StandardCharsets.UTF_8));
        if(known){
            ContactsModelReadContract.Lease current=pending(app);
            if(!generation.equals(current.generation)||!task.equals(current.task))throw new IllegalStateException("CONTACTS_MODEL_FINAL_JOURNAL_CHANGED");
            MobiMindPrivateFiles.writeNew(new File(directory,"final-journal.json"),current.bytes());
            Os.remove(journal.getPath());MobiMindPrivateFiles.syncDirectory(files.path);
        }
    }
    private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
}
