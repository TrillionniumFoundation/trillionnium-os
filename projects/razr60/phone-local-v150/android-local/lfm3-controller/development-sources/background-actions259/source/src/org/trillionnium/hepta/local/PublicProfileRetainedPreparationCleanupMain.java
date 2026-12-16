package org.trillionnium.hepta.local;

import android.content.Context;
import android.os.Looper;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;
import org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery;

/** Explicit same-App-UID maintenance entry before updating the installed App.
 * It has no UI, model, business launch, lease-retirement, or acknowledgement path.
 * The original broker owns every Binder effect. The old failure stays unchanged. */
public final class PublicProfileRetainedPreparationCleanupMain {
    private PublicProfileRetainedPreparationCleanupMain(){}
    public static void main(String[] args){
        int exit=70;
        try{
            if(args.length!=6&&args.length!=7)throw new IOException("PREPARATION_ENTRY_ARGUMENTS");
            boolean execute="--cleanup".equals(args[0]);
            if(!(execute&&args.length==7||"--preflight".equals(args[0])&&args.length==6))
                throw new IOException("PREPARATION_ENTRY_MODE");
            int uid=android.os.Process.myUid();
            if(uid<10000||uid>=90000)throw new IOException("PREPARATION_ENTRY_APP_UID_REQUIRED");
            if(Looper.getMainLooper()==null)Looper.prepareMainLooper();
            Object thread=Class.forName("android.app.ActivityThread").getMethod("systemMain").invoke(null);
            Context system=(Context)thread.getClass().getMethod("getSystemContext").invoke(thread);
            final Context context=system.createPackageContext(PublicProfileBusinessAbsenceRecovery.CONTROLLER,0);
            if(!PublicProfileBusinessAbsenceRecovery.CONTROLLER.equals(context.getPackageName())
                    ||context.getApplicationInfo().uid!=uid)throw new IOException("PREPARATION_ENTRY_PACKAGE_UID");
            final boolean cleanup=execute;final String[] fixed=args.clone();
            final AtomicReference<JSONObject> result=new AtomicReference<JSONObject>();
            final AtomicReference<Throwable> failure=new AtomicReference<Throwable>();
            Thread worker=new Thread(()->{try{result.set(perform(context,fixed,cleanup));}catch(Throwable error){failure.set(error);}},"hepta-retained-preparation-maintenance");
            worker.start();worker.join(45000);
            if(worker.isAlive())throw new IOException("PREPARATION_ENTRY_OWNED_DEADLINE_UNCERTAIN");
            if(failure.get()!=null)throw new IOException("PREPARATION_ENTRY_FAILED",failure.get());
            JSONObject observed=result.get();if(observed==null)throw new IOException("PREPARATION_ENTRY_NO_RESULT");
            System.out.println(observed.toString());exit=0;
        }catch(Throwable error){
            try{
                Throwable cause=error;while(cause.getCause()!=null)cause=cause.getCause();
                JSONObject refused=new JSONObject().put("schema","hepta.retained-preparation-entry.v1").put("ok",false)
                        .put("cleanup_known",false).put("error",cause.getClass().getSimpleName()+": "+cause.getMessage())
                        .put("automatic_retry",false).put("lease_retired",false).put("control_session_acknowledged",false);
                // Preflight has never entered the retained client or read its nonce.
                // Preserve the outer Android SecurityException instead of losing it
                // when its deepest cause is only the remote Binder stack.
                if(args.length>0&&"--preflight".equals(args[0])){
                    org.json.JSONArray chain=new org.json.JSONArray();Throwable part=error;
                    for(int depth=0;part!=null&&depth<8;depth++,part=part.getCause()){
                        String message=part.getMessage();
                        chain.put(new JSONObject().put("class",part.getClass().getName()).put("message",
                                message==null?JSONObject.NULL:message.substring(0,Math.min(message.length(),2048))));
                    }
                    java.io.StringWriter stack=new java.io.StringWriter();
                    error.printStackTrace(new java.io.PrintWriter(stack));
                    String trace=stack.toString();
                    refused.put("preflight_failure_causes",chain).put("preflight_failure_stack",
                            trace.substring(0,Math.min(trace.length(),16000)))
                            .put("failure_diagnostics_scope","preflight_before_retained_client_or_nonce_read");
                }
                System.out.println(refused.toString());
            }catch(Throwable ignored){}
        }
        System.out.flush();System.err.flush();Runtime.getRuntime().halt(exit);
    }
    private static JSONObject perform(Context context,String[] args,boolean cleanup)throws Exception{
        Guard guard=new Guard(context,args[1],args[2],args[3],args[4],args[5]);
        PublicProfileBusinessRecoveryClient.PreparedRetainedCleanup prepared=
                PublicProfileBusinessRecoveryClient.prepareSeparatePreparationCleanup(context,guard.journal,guard);
        PublicProfileBusinessAbsenceRecovery.Request request=prepared.request;
        if(cleanup&&(!args[6].matches("[0-9a-f]{64}")||!args[6].equals(request.originalsSha256)))
            throw new IOException("PREPARATION_ENTRY_PREFLIGHT_ORIGINALS_CHANGED");
        prepared.beforeEffect();
        File recovery=MobiMindPrivateFiles.directory(new File(guard.root.path,"session-recovery"),false);
        File claimPath=new File(recovery,"retained-cleanup-claims/"+request.generation+".json");
        if(MobiMindPrivateFiles.exists(claimPath))throw new IOException("PREPARATION_ENTRY_ALREADY_CLAIMED_NO_REPLAY");
        JSONObject out=new JSONObject().put("schema","hepta.retained-preparation-entry.v1").put("ok",true)
                .put("mode",cleanup?"cleanup":"preflight").put("task_id",request.taskId).put("generation",request.generation)
                .put("app_uid",android.os.Process.myUid()).put("helper_pid",android.os.Process.myPid())
                .put("code_sha256",guard.codeSha).put("installed_apk_sha256",request.controller().getString("source_sha256"))
                .put("boot_observation",guard.observedBoot.evidence())
                .put("journal_sha256",request.journalSha256).put("originals_sha256",request.originalsSha256)
                .put("recorded_owned_identity",request.recordedOwnedIdentity()).put("model_generation",JSONObject.NULL)
                .put("native_session_allocated",false).put("model_requests",0).put("original_task_members",request.manifest.taskFiles().size())
                .put("original_files",request.manifest.paths().size()).put("cleanup_known",false)
                .put("automatic_retry",false).put("lease_retired",false).put("control_session_acknowledged",false)
                .put("business_resumed",false).put("original_result_rewritten",false).put("independent_current_absence_still_required",true);
        if(!cleanup){
            File dir=MobiMindPrivateFiles.directory(new File(recovery,"preparation-preflight-"+UUID.randomUUID()),true);
            byte[] archive=prepared.archiveBytes(),manifest=PublicProfileBusinessAbsenceRecovery.canonical(request.manifest.json()).getBytes(StandardCharsets.UTF_8);
            writeVerified(new File(dir,"originals.bin"),archive);writeVerified(new File(dir,"manifest.json"),manifest);
            out.put("request_bytes_attempted",false).put("claim_created",false).put("preflight_directory",dir.getPath())
                    .put("archive_sha256",sha(archive)).put("manifest_sha256",sha(manifest));
            writeVerified(new File(dir,"receipt.json"),out.toString(2).getBytes(StandardCharsets.UTF_8));
            MobiMindPrivateFiles.syncDirectory(dir);MobiMindPrivateFiles.syncDirectory(recovery);
            prepared.beforeEffect();return out;
        }
        // Existing production client: private nonce, exact old protocol, authenticated
        // root peer, original typed Request, fsynced claim before the first byte.
        RetainedProfileCleanupClient.cleanupIfConfigured(context,guard.journal,guard,prepared);
        guard.check();
        JSONObject claim=object(MobiMindPrivateFiles.read(claimPath,4096,true).bytes);
        String id=string(claim,"request_id");
        if(!id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw new IOException("PREPARATION_ENTRY_CLAIM_ID");
        File dir=new File(recovery,"retained-cleanup-"+id);
        byte[] manifest=MobiMindPrivateFiles.read(new File(dir,"manifest.json"),PublicProfileBusinessAbsenceRecovery.MAX_MANIFEST,true).bytes;
        if(!Arrays.equals(manifest,PublicProfileBusinessAbsenceRecovery.canonical(request.manifest.json()).getBytes(StandardCharsets.UTF_8)))
            throw new IOException("PREPARATION_ENTRY_OTHER_INVOCATION_CLAIM");
        MobiMindPrivateFiles.Read receipt=MobiMindPrivateFiles.read(new File(dir,"receipt.json"),PublicProfileBusinessAbsenceRecovery.MAX_OUTPUT,true);
        JSONObject value=object(receipt.bytes);
        if(!Boolean.TRUE.equals(value.get("request_bytes_attempted"))||!Boolean.FALSE.equals(value.get("request_replayed"))
                ||value.get("failure")!=JSONObject.NULL||!Boolean.TRUE.equals(value.getJSONObject("response").get("current_absence_verified")))
            throw new IOException("PREPARATION_ENTRY_CLEANUP_ATTEMPT_UNCONFIRMED");
        return out.put("request_bytes_attempted",true).put("claim_created",true).put("claim_path",claimPath.getPath())
                .put("request_id",id).put("receipt_path",receipt.path.getPath()).put("receipt_sha256",sha(receipt.bytes))
                .put("retained_broker_interval_verified",true);
    }
    /** The separate process cannot observe the original App's Java singleton.
     * Its narrowly typed guard instead pins the complete final no-worker record,
     * current blocked control, unchanged private lease/code, and absent competing
     * recovery markers. It never claims the App's in-process queues were queried. */
    static final class Guard implements BackgroundSession.BusinessReconciliationCheck {
        final Context context;final QualificationScopeConfig.FilesRoot root;
        final MobiMindPrivateFiles.Read journal,control,code,installed;
        final String task,generation,owner,journalSha,codeSha,installedSha;
        private final int boot;
        private final BootObservation observedBoot;
        private Guard(Context context,String task,String generation,String journalSha,String codeSha,String installedSha)throws Exception{
            this.context=context;this.task=task;this.generation=generation;this.journalSha=journalSha;this.codeSha=codeSha;this.installedSha=installedSha;
            if(!task.matches("[0-9a-f]{32}")||!generation.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                    ||!journalSha.matches("[0-9a-f]{64}")||!codeSha.matches("[0-9a-f]{64}")||!installedSha.matches("[0-9a-f]{64}"))
                throw new IOException("PREPARATION_ENTRY_EXPECTED_IDENTITY");
            root=new QualificationScopeConfig.FilesRoot(context);
            journal=MobiMindPrivateFiles.read(new File(root.path,PublicProfileBusinessAbsenceRecovery.JOURNAL),16384,true);
            control=MobiMindPrivateFiles.read(new File(root.path,PublicProfileBusinessAbsenceRecovery.CONTROL),65536,true);
            JSONObject old=object(journal.bytes);owner=string(old,"owner_sha256");boot=old.getInt("boot_count");
            String classpath=System.getProperty("java.class.path");
            File expected=new File(root.path,"session-recovery/preparation-code-"+codeSha+".jar");
            if(classpath==null||!classpath.equals(expected.getPath())||!expected.getAbsoluteFile().equals(expected.getCanonicalFile()))
                throw new IOException("PREPARATION_ENTRY_EXACT_CLASSPATH_REQUIRED");
            code=MobiMindPrivateFiles.read(expected,64*1024*1024,false);
            android.content.pm.ApplicationInfo actual=context.getPackageManager().getApplicationInfo(PublicProfileBusinessAbsenceRecovery.CONTROLLER,0);
            if(actual.uid!=android.os.Process.myUid())throw new IOException("PREPARATION_ENTRY_INSTALLED_UID");
            installed=MobiMindPrivateFiles.read(new File(actual.sourceDir).getCanonicalFile(),64*1024*1024,false);
            if(!installedSha.equals(sha(installed.bytes)))throw new IOException("PREPARATION_ENTRY_INSTALLED_APK_HASH");
            if(code.stat.st_uid!=android.os.Process.myUid()||code.stat.st_nlink!=1||(code.stat.st_mode&0777)!=0400
                    ||!codeSha.equals(sha(code.bytes)))throw new IOException("PREPARATION_ENTRY_READ_ONLY_CODE_IDENTITY");
            observedBoot=BootObservation.read(code,SystemClock.elapsedRealtime()+40000);
            check();
        }
        int observedBootCount()throws Exception{return observedBoot.current();}
        public void check()throws Exception{
            root.unchanged(context);journal.unchangedPath();control.unchangedPath();code.unchangedPath();installed.unchangedPath();
            android.content.pm.ApplicationInfo actual=context.getPackageManager().getApplicationInfo(PublicProfileBusinessAbsenceRecovery.CONTROLLER,0);
            if(actual.uid!=android.os.Process.myUid()||!installed.path.equals(new File(actual.sourceDir).getCanonicalFile()))
                throw new IOException("PREPARATION_ENTRY_INSTALLED_SOURCE_CHANGED");
            if(!Arrays.equals(journal.bytes,MobiMindPrivateFiles.read(journal.path,16384,true).bytes)
                    ||!Arrays.equals(control.bytes,MobiMindPrivateFiles.read(control.path,65536,true).bytes)
                    ||!journalSha.equals(sha(journal.bytes)))throw new IOException("PREPARATION_ENTRY_ORIGINALS_CHANGED");
            JSONObject j=object(journal.bytes),c=object(control.bytes);
            if(!task.equals(string(j,"task_id"))||!generation.equals(string(j,"generation"))||!owner.equals(string(j,"owner_sha256"))
                    ||j.getInt("app_uid")!=android.os.Process.myUid()||observedBootCount()!=boot
                    ||!task.equals(string(c,"task_id"))||!owner.equals(string(c,"instruction_sha256"))||c.getInt("steps")!=0
                    ||!"blocked".equals(string(c,"status"))||!Boolean.TRUE.equals(c.get("blocked"))
                    ||!Boolean.FALSE.equals(c.get("running"))||!Boolean.FALSE.equals(c.get("pending"))
                    ||!Boolean.FALSE.equals(c.get("cleanup_known"))||!Boolean.FALSE.equals(c.get("automatic_resume"))
                    ||!Boolean.TRUE.equals(c.get("background_lease_unreleased")))throw new IOException("PREPARATION_ENTRY_BLOCKED_OWNER_CHANGED");
            for(String leaf:new String[]{"control-session.interrupted.json","background-permission-interrupted.json","web-helper.active.json","qualification-scope.json"})
                if(MobiMindPrivateFiles.exists(new File(root.path,leaf)))throw new IOException("PREPARATION_ENTRY_COMPETING_MARKER");
            if(!new RecoveryJournalStore(context).pendingBarriers().isEmpty())throw new IOException("PREPARATION_ENTRY_PENDING_TRANSACTION");
        }
        public void checkBusiness(String task,String owner)throws Exception{
            if(!this.task.equals(task)||!this.owner.equals(owner))throw new IOException("PREPARATION_ENTRY_TASK_OWNER_CHANGED");
            check();
        }
    }
    /** One actual owned root read. A process cannot survive a device reboot;
     * this opaque observation is valid only in this same App process and its
     * bounded maintenance interval. The journal's expected count is never used
     * as an observation, and no caller can deserialize a Guard from JSON. */
    static final class BootObservation {
        private final JSONObject proof;
        private final String outputSha,commandSha;
        private final int ownerUid,ownerPid,value;
        private final long operationDeadline;
        private long lastNow;
        private BootObservation(JSONObject proof,byte[] output,String command,long now,long operationDeadline)throws Exception{
            this.proof=proof;this.outputSha=sha(output);this.commandSha=sha(command.getBytes(StandardCharsets.UTF_8));
            this.ownerUid=android.os.Process.myUid();this.ownerPid=android.os.Process.myPid();
            this.value=(int)PublicProfileBusinessAbsenceRecovery.number(proof,"boot_count");this.lastNow=now;this.operationDeadline=operationDeadline;
        }
        synchronized int current()throws Exception{
            long now=SystemClock.elapsedRealtime();
            if(android.os.Process.myUid()!=ownerUid||android.os.Process.myPid()!=ownerPid||now<lastNow||now>=operationDeadline)
                throw new IOException("PREPARATION_BOOT_OBSERVATION_INTERVAL");
            lastNow=now;return value;
        }
        JSONObject evidence()throws Exception{
            current();return new JSONObject().put("observation",object(proof.toString().getBytes(StandardCharsets.UTF_8)))
                    .put("stdout_sha256",outputSha).put("command_sha256",commandSha)
                    .put("owned_process_exit_observed",true).put("exit_code",0).put("output_eof",true).put("reader_drained",true);
        }
        static JSONObject validate(byte[] output,String id,long started,long deadline,long now)throws Exception{
            JSONObject p=object(output);java.util.TreeSet<String> keys=new java.util.TreeSet<String>();
            for(java.util.Iterator<String> it=p.keys();it.hasNext();)keys.add(it.next());
            if(!keys.equals(new java.util.TreeSet<String>(Arrays.asList("schema","request_id","uid","pid",
                    "request_started_elapsed_ms","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","boot_count","read_source")))
                    ||!"hepta.preparation-root-boot-observation.v1".equals(string(p,"schema"))
                    ||!id.equals(string(p,"request_id"))||PublicProfileBusinessAbsenceRecovery.number(p,"uid")!=0
                    ||!"owned_fixed_cmd_settings_global_boot_count".equals(string(p,"read_source")))
                throw new IOException("PREPARATION_BOOT_OBSERVATION_IDENTITY");
            long pid=PublicProfileBusinessAbsenceRecovery.number(p,"pid"),boot=PublicProfileBusinessAbsenceRecovery.number(p,"boot_count"),
                    begin=PublicProfileBusinessAbsenceRecovery.number(p,"started_elapsed_ms"),end=PublicProfileBusinessAbsenceRecovery.number(p,"finished_elapsed_ms");
            if(pid<=0||pid>Integer.MAX_VALUE||pid==android.os.Process.myPid()||boot<0||boot>Integer.MAX_VALUE
                    ||started<=0||deadline-started!=7000||PublicProfileBusinessAbsenceRecovery.number(p,"request_started_elapsed_ms")!=started
                    ||PublicProfileBusinessAbsenceRecovery.number(p,"deadline_elapsed_ms")!=deadline
                    ||begin<started||end<begin||end>=deadline||now<end||now>=deadline)
                throw new IOException("PREPARATION_BOOT_OBSERVATION_CLOCK");
            return p;
        }
        static BootObservation read(MobiMindPrivateFiles.Read code,long operationDeadline)throws Exception{
            code.unchangedPath();long started=SystemClock.elapsedRealtime(),deadline=started+7000,retireDeadline=started+8000;
            if(started<=0||retireDeadline>=operationDeadline)throw new IOException("PREPARATION_BOOT_OBSERVATION_DEADLINE");
            String id=UUID.randomUUID().toString();
            String command="CLASSPATH="+quote(code.path.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.PublicProfileBusinessRecoveryMain --observe-boot "
                    +id+" "+started+" "+deadline;
            Process child=new ProcessBuilder("/product/bin/su","-c",command).redirectErrorStream(true).start();
            BootCapture capture=new BootCapture(child.getInputStream());Thread output=new Thread(capture,"HeptaPreparationRootBootOutput");
            output.setDaemon(true);Throwable primary=null;
            try{
                child.getOutputStream().close();output.start();
                long left=deadline-SystemClock.elapsedRealtime();
                if(left<=0||!child.waitFor(left,java.util.concurrent.TimeUnit.MILLISECONDS))throw new IOException("PREPARATION_BOOT_ROOT_DEADLINE");
                left=deadline-SystemClock.elapsedRealtime();if(left>0)output.join(left);
                if(child.exitValue()!=0||output.isAlive()||!capture.finished||!capture.eof||capture.failure!=null)
                    throw new IOException("PREPARATION_BOOT_ROOT_EXIT_EOF");
                long now=SystemClock.elapsedRealtime();JSONObject proof=validate(capture.bytes,id,started,deadline,now);
                code.unchangedPath();return new BootObservation(proof,capture.bytes,command,now,operationDeadline);
            }catch(Exception|Error failure){primary=failure;throw failure;}
            finally{
                try{
                    if(child.isAlive())child.destroyForcibly();
                    long left=retireDeadline-SystemClock.elapsedRealtime();
                    if(child.isAlive()&&left>0)child.waitFor(left,java.util.concurrent.TimeUnit.MILLISECONDS);
                    left=retireDeadline-SystemClock.elapsedRealtime();if(output.isAlive()&&left>0)output.join(left);
                    if(child.isAlive()||output.isAlive())throw new IOException("PREPARATION_BOOT_ROOT_DRAIN_UNCONFIRMED");
                    child.getInputStream().close();child.getErrorStream().close();child.getOutputStream().close();
                }catch(Exception|Error closeFailure){
                    if(primary==null)throw closeFailure;if(closeFailure!=primary)primary.addSuppressed(closeFailure);
                }
            }
        }
        private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
    }
    private static final class BootCapture implements Runnable {
        final java.io.InputStream input;volatile byte[] bytes;volatile Throwable failure;volatile boolean eof,finished;
        BootCapture(java.io.InputStream input){this.input=input;}
        public void run(){java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
            try(java.io.InputStream owned=input){byte[] block=new byte[1024];int n;while((n=owned.read(block))!=-1){
                if(out.size()+n>8192)throw new IOException("PREPARATION_BOOT_ROOT_OUTPUT_BOUND");out.write(block,0,n);}eof=true;
            }catch(Throwable problem){failure=problem;}finally{bytes=out.toByteArray();finished=true;}}
    }
    private static void writeVerified(File path,byte[] bytes)throws Exception{
        MobiMindPrivateFiles.writeNew(path,bytes);
        if(!Arrays.equals(bytes,MobiMindPrivateFiles.read(path,bytes.length,true).bytes))throw new IOException("PREPARATION_ENTRY_ARCHIVE_READBACK");
    }
    private static JSONObject object(byte[] bytes)throws Exception{return PublicProfileBusinessAbsenceRecovery.object(bytes);}
    private static String string(JSONObject value,String key)throws Exception{return PublicProfileBusinessAbsenceRecovery.string(value,key);}
    private static String sha(byte[] bytes){return HeptaAccessibilityService.sha(bytes);}
}
