package org.trillionnium.hepta.local;

import android.content.Context;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.BootstrapProfileAbsenceRecovery;
import org.trillionnium.hepta.background.RecoveryControllerIdentity;

/** Separate owner-button recovery of the exact preserved bootstrap failure.
 * This client owns only its new read-only checker. It never calls the old cleanup
 * socket, grants a tool or rewrites the original blocked task/control/latch. */
final class BootstrapProfileRecoveryClient {
    interface Check extends BackgroundSession.ReconciliationCheck {void checkOrigin(String task,String owner)throws Exception;}
    private static final AtomicReference<Flight> ACTIVE=new AtomicReference<Flight>();
    private BootstrapProfileRecoveryClient(){}
    static boolean workPending(){return ACTIVE.get()!=null;}
    static void afterOwnedCheckerDrain(Runnable done){Flight f=ACTIVE.get();if(f==null)done.run();else f.whenDrained(done);}
    static boolean hasOrigin(Context context)throws Exception{
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);
        File journal=new File(root.path,BootstrapProfileAbsenceRecovery.JOURNAL);if(!MobiMindPrivateFiles.exists(journal))return false;
        MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(journal,16384,true);JSONObject j=object(read.bytes);
        if(!BootstrapProfileAbsenceRecovery.TASK.equals(j.opt("task_id")))return false;
        BootstrapProfileAbsenceRecovery.requireFixed(BootstrapProfileAbsenceRecovery.JOURNAL,read.bytes);
        JSONObject current=object(MobiMindPrivateFiles.read(new File(root.path,BootstrapProfileAbsenceRecovery.CONTROL),65536,true).bytes);
        if(!"interrupted".equals(current.opt("status"))||!BootstrapProfileAbsenceRecovery.TASK.equals(current.opt("task_id"))
                ||!BootstrapProfileAbsenceRecovery.OWNER.equals(current.opt("instruction_sha256"))
                ||!MobiMindPrivateFiles.exists(new File(root.path,BootstrapProfileAbsenceRecovery.LATCH)))
            throw new IOException("启动失败恢复需要原升级后中断归档和独立标记");
        BootstrapProfileAbsenceRecovery.requireFixed(BootstrapProfileAbsenceRecovery.ORIGIN_CONTROL,
                MobiMindPrivateFiles.read(new File(root.path,BootstrapProfileAbsenceRecovery.ORIGIN_CONTROL),65536,true).bytes);
        read.unchangedPath();root.unchanged(context);return true;
    }
    static Receipt collect(Context context,MobiMindPrivateFiles.Read journal,Check check)throws Exception{
        if(Looper.myLooper()==Looper.getMainLooper())throw new IllegalStateException("启动失败恢复完整原件必须在后台核验");
        if(check==null)throw new IOException("启动失败恢复缺少原任务预约");
        check.check();LocalProbeApplication.requirePermissionPreparationIdle(context);
        if(WebFlightSession.hasUnreleased(context))throw new IOException("独立网页租约仍未释放");
        Inputs inputs=new Inputs(context,journal);check.checkOrigin(BootstrapProfileAbsenceRecovery.TASK,BootstrapProfileAbsenceRecovery.OWNER);
        int uid=android.os.Process.myUid();JSONObject controller=RecoveryControllerIdentity.read(context,uid,SystemClock.elapsedRealtime()+BootstrapProfileAbsenceRecovery.LIMIT_MS);
        File apk=new File(context.getApplicationInfo().sourceDir).getCanonicalFile();
        if(!apk.getPath().equals(string(controller,"source_path")))throw new IOException("启动失败恢复运行代码与真实安装不同");
        inputs.unchanged(true);check.check();
        JSONObject m=new JSONObject().put("schema",BootstrapProfileAbsenceRecovery.REQUEST_SCHEMA).put("owner_uid",uid).put("request_id",UUID.randomUUID().toString())
                .put("task_id",BootstrapProfileAbsenceRecovery.TASK).put("started_elapsed_ms",SystemClock.elapsedRealtime()).put("boot_count",boot(context))
                .put("current_controller",controller).put("origin_summary",BootstrapProfileAbsenceRecovery.ORIGIN_CONTROL)
                .put("authorization_facts_sha256",BootstrapProfileAbsenceRecovery.FACTS_SHA).put("files",inputs.descriptors()).put("task_membership",new JSONArray(inputs.taskFiles));
        BootstrapProfileAbsenceRecovery.Request request=BootstrapProfileAbsenceRecovery.request(BootstrapProfileAbsenceRecovery.manifest(m),inputs.bytes());
        String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.BootstrapProfileAbsenceMain --request "+quote(request.wire());
        if(command.getBytes(StandardCharsets.UTF_8).length>=60000)throw new IOException("启动失败恢复命令超过完整读取上限");
        check.checkOrigin(request.taskId,request.ownerSha256);request.requireFence(SystemClock.elapsedRealtime(),boot(context));
        final Flight flight=new Flight();if(!ACTIVE.compareAndSet(null,flight))throw new IOException("已有启动失败恢复检查器未真实退出");
        try{
            Process process=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();flight.process=process;
            Capture capture=new Capture(process.getInputStream());flight.capture=capture;Thread reader=new Thread(capture,"hepta-bootstrap-absence-output");reader.setDaemon(true);flight.reader=reader;reader.start();
            process.getOutputStream().close();long remaining=request.deadline-SystemClock.elapsedRealtime();
            if(remaining<=0||!process.waitFor(remaining,TimeUnit.MILLISECONDS))throw new IOException("启动失败恢复只读检查超过原期限");
            remaining=request.deadline-SystemClock.elapsedRealtime();if(remaining>0)reader.join(remaining);
            if(reader.isAlive()||!capture.finished||capture.failure!=null||!capture.eof)throw new IOException("启动失败恢复输出尚未完整返回");
            int exit=process.exitValue();if(exit!=0)throw new IOException("启动失败恢复未确认缺席（退出码 "+exit+"）");
            JSONObject proof=BootstrapProfileAbsenceRecovery.validate(object(capture.bytes),request,SystemClock.elapsedRealtime(),boot(context));
            if(!RecoveryControllerIdentity.firmwareFingerprintSha256().equals(string(proof.getJSONObject("before"),"firmware_fingerprint_sha256"))
                    ||!BootstrapProfileAbsenceRecovery.same(controller,RecoveryControllerIdentity.read(context,uid,request.deadline)))
                throw new IOException("启动失败恢复系统或安装身份改变");
            check.checkOrigin(request.taskId,request.ownerSha256);inputs.unchanged(true);request.requireFence(SystemClock.elapsedRealtime(),boot(context));
            return new Receipt(context,request,inputs,proof,capture.bytes,command,SystemClock.elapsedRealtime());
        }catch(Exception error){try{recordFailure(inputs,request,flight,command,error);}catch(Exception preserve){error.addSuppressed(preserve);}throw error;}
        finally{flight.finishOrDrain();}
    }
    static final class Receipt {
        final BootstrapProfileAbsenceRecovery.Request request;
        private final Context context;private final Inputs originals;private final String proofText,outputSha,commandSha;
        private final int outputBytes;private final long validatedElapsed;private final byte[] actualOutput;
        private MobiMindPrivateFiles.Read savedReceipt,savedManifest,savedOriginals,savedOutput,savedRetirement;
        private String savedSha;
        private Receipt(Context c,BootstrapProfileAbsenceRecovery.Request r,Inputs i,JSONObject proof,byte[] output,String command,long now){
            context=c;request=r;originals=i;proofText=proof.toString();actualOutput=output.clone();outputSha=sha(output);outputBytes=output.length;commandSha=sha(command.getBytes(StandardCharsets.UTF_8));validatedElapsed=now;
        }
        JSONObject proof()throws Exception{return object(proofText.getBytes(StandardCharsets.UTF_8));}
        void requireOriginals(boolean journalPresent)throws Exception{originals.unchanged(journalPresent);}
        void requireCurrentClock()throws Exception{request.requireFence(SystemClock.elapsedRealtime(),boot(context));}
        void persist()throws Exception{
            if(savedReceipt!=null){requirePersisted();return;}
            requireCurrentClock();requireOriginals(true);originals.root.unchanged(context);
            File recovery=MobiMindPrivateFiles.directory(new File(originals.root.path,"session-recovery"),false);
            File dir=MobiMindPrivateFiles.directory(new File(recovery,"bootstrap-absence-"+request.requestId),true);
            byte[] manifest=BootstrapProfileAbsenceRecovery.canonical(request.manifest.json()).getBytes(StandardCharsets.UTF_8),bundle=request.archiveBytes();
            File mf=new File(dir,"manifest.json"),bf=new File(dir,"originals.bin"),of=new File(dir,"checker-output.bin");
            MobiMindPrivateFiles.writeNew(mf,manifest);MobiMindPrivateFiles.writeNew(bf,bundle);MobiMindPrivateFiles.writeNew(of,actualOutput);
            savedOutput=MobiMindPrivateFiles.read(of,BootstrapProfileAbsenceRecovery.MAX_OUTPUT,true);
            savedManifest=MobiMindPrivateFiles.read(mf,BootstrapProfileAbsenceRecovery.MAX_MANIFEST,true);
            savedOriginals=MobiMindPrivateFiles.read(bf,BootstrapProfileAbsenceRecovery.MAX_BUNDLE,true);
            if(!Arrays.equals(manifest,savedManifest.bytes)||!Arrays.equals(bundle,savedOriginals.bytes)||!Arrays.equals(actualOutput,savedOutput.bytes))throw new IOException("启动失败恢复归档读回不同");
            JSONObject value=new JSONObject().put("schema","hepta.profile-bootstrap-absence-commit.v1").put("source","owned_readonly_process_then_private_durable_bootstrap_receipt")
                    .put("request_id",request.requestId).put("task_id",request.taskId).put("generation",request.generation)
                    .put("journal_sha256",request.journalSha256).put("manifest_sha256",request.manifest.sha256).put("originals_sha256",request.originalsSha256)
                    .put("original_manifest",fileRef(savedManifest)).put("complete_original_archive",fileRef(savedOriginals)).put("actual_output",fileRef(savedOutput)).put("proof",proof())
                    .put("transport",new JSONObject().put("owned_process_exit_observed",true).put("exit_code",0).put("output_eof",true).put("output_complete",true)
                            .put("stdout_bytes",outputBytes).put("stdout_sha256",outputSha).put("command_sha256",commandSha))
                    .put("validated_elapsed_ms",validatedElapsed).put("historical_cleanup_known",false).put("native_app_session_created",false)
                    .put("model_generation",JSONObject.NULL).put("automatic_resume",false).put("rewrites_original_task_result",false).put("acknowledges_control_session",false).put("broker_release_response",false);
            byte[] bytes=value.toString(2).getBytes(StandardCharsets.UTF_8);File rf=new File(dir,"receipt.json");
            MobiMindPrivateFiles.writeNew(rf,bytes);MobiMindPrivateFiles.syncDirectory(dir);MobiMindPrivateFiles.syncDirectory(recovery);
            savedReceipt=MobiMindPrivateFiles.read(rf,BootstrapProfileAbsenceRecovery.MAX_OUTPUT+BootstrapProfileAbsenceRecovery.MAX_MANIFEST,true);savedSha=sha(bytes);
            if(!Arrays.equals(bytes,savedReceipt.bytes))throw new IOException("启动失败恢复凭据读回不同");
            requirePersisted();requireOriginals(true);requireCurrentClock();
        }
        void requirePersisted()throws Exception{
            if(savedReceipt==null||savedManifest==null||savedOriginals==null||savedOutput==null||savedSha==null)throw new IOException("启动失败恢复凭据尚未完整持久保存");
            exact(savedReceipt,BootstrapProfileAbsenceRecovery.MAX_OUTPUT+BootstrapProfileAbsenceRecovery.MAX_MANIFEST);exact(savedManifest,BootstrapProfileAbsenceRecovery.MAX_MANIFEST);exact(savedOriginals,BootstrapProfileAbsenceRecovery.MAX_BUNDLE);exact(savedOutput,BootstrapProfileAbsenceRecovery.MAX_OUTPUT);
            if(!savedSha.equals(sha(savedReceipt.bytes))||!request.manifest.sha256.equals(sha(savedManifest.bytes))||!outputSha.equals(sha(savedOutput.bytes)))throw new IOException("启动失败恢复持久凭据改变");
            originals.root.unchanged(context);
        }
        void recordJournalRemoval()throws Exception{
            requirePersisted();requireOriginals(false);
            if(savedRetirement!=null)throw new IOException("启动失败恢复CAS凭据不得重复发布");
            File dir=savedReceipt.path.getParentFile();
            JSONObject value=new JSONObject().put("schema","hepta.profile-bootstrap-journal-retirement.v1").put("request_id",request.requestId)
                    .put("task_id",request.taskId).put("generation",request.generation).put("owner_sha256",request.ownerSha256)
                    .put("original_journal_sha256",request.journalSha256).put("absence_receipt",fileRef(savedReceipt))
                    .put("journal_removed_by_app_compare_and_remove",true).put("journal_absence_observed",true)
                    .put("completed_elapsed_ms",SystemClock.elapsedRealtime()).put("historical_cleanup_known",false)
                    .put("rewrites_original_task_result",false).put("acknowledges_control_session",false).put("automatic_resume",false);
            byte[] bytes=value.toString(2).getBytes(StandardCharsets.UTF_8);
            File path=new File(dir,"journal-retirement.json");MobiMindPrivateFiles.writeNew(path,bytes);MobiMindPrivateFiles.syncDirectory(dir);
            savedRetirement=MobiMindPrivateFiles.read(path,65536,true);
            if(!Arrays.equals(bytes,savedRetirement.bytes))throw new IOException("启动失败恢复CAS凭据读回不同");requireOriginals(false);
        }
        void requireAccepted(String task,String owner)throws Exception{
            if(!request.taskId.equals(task)||!request.ownerSha256.equals(owner))throw new IOException("启动失败恢复凭据不属于原阻塞任务");
            requirePersisted();requireOriginals(false);if(savedRetirement==null)throw new IOException("启动失败恢复CAS未记录");exact(savedRetirement,65536);
            BootstrapProfileAbsenceRecovery.validate(proof(),request,validatedElapsed,request.requestBoot);
        }
        String receiptSha256(){return savedSha;}
        JSONObject evidence()throws Exception{
            requirePersisted();return new JSONObject().put("schema","hepta.background-bootstrap-reconcile.v1").put("task_id",request.taskId).put("generation",request.generation)
                    .put("current_absence_verified",true).put("cleanup_known",true).put("historical_cleanup_known",false).put("broker_released",false)
                    .put("bootstrap_receipt_path",savedReceipt.path.getPath()).put("bootstrap_receipt_sha256",savedSha).put("original_journal_sha256",request.journalSha256)
                    .put("manifest_sha256",request.manifest.sha256).put("originals_sha256",request.originalsSha256).put("bootstrap_absence",proof())
                    .put("journal_retirement_path",savedRetirement.path.getPath()).put("journal_retirement_sha256",sha(savedRetirement.bytes))
                    .put("native_app_session_created",false).put("model_generation",JSONObject.NULL).put("automatic_resume",false)
                    .put("rewrites_original_task_result",false).put("acknowledges_control_session",false);
        }
    }
    private static final class Inputs {
        final Context context;final QualificationScopeConfig.FilesRoot root;final File task;final String taskKey;
        final TreeSet<String> taskFiles;final TreeMap<String,MobiMindPrivateFiles.Read> reads=new TreeMap<String,MobiMindPrivateFiles.Read>();
        Inputs(Context c,MobiMindPrivateFiles.Read journal)throws Exception{
            context=c;root=new QualificationScopeConfig.FilesRoot(c);root.unchanged(c);
            if(!journal.path.equals(new File(root.path,BootstrapProfileAbsenceRecovery.JOURNAL)))throw new IOException("启动失败恢复租约路径不同");
            task=new File(existingDirectory(new File(root.path,"control-tasks")),BootstrapProfileAbsenceRecovery.TASK);taskKey=directoryIdentity(task);
            taskFiles=members(task);if(!taskFiles.equals(BootstrapProfileAbsenceRecovery.taskFiles()))throw new IOException("启动失败恢复原任务成员不同");
            for(String p:BootstrapProfileAbsenceRecovery.paths()){
                File file=new File(root.path,p);File parent=file.getParentFile();while(!parent.equals(root.path)){directoryIdentity(parent);parent=parent.getParentFile();if(parent==null)throw new IOException("启动失败恢复原件父目录无效");}
                MobiMindPrivateFiles.Read value=BootstrapProfileAbsenceRecovery.JOURNAL.equals(p)?journal:MobiMindPrivateFiles.read(file,BootstrapProfileAbsenceRecovery.limit(p),true);
                BootstrapProfileAbsenceRecovery.requireFixed(p,value.bytes);reads.put(p,value);
            }
            unchanged(true);
        }
        JSONObject descriptors()throws Exception{JSONObject out=new JSONObject();for(Map.Entry<String,MobiMindPrivateFiles.Read> e:reads.entrySet())out.put(e.getKey(),descriptor(e.getValue(),e.getKey()));return out;}
        Map<String,byte[]> bytes(){TreeMap<String,byte[]> out=new TreeMap<String,byte[]>();for(Map.Entry<String,MobiMindPrivateFiles.Read> e:reads.entrySet())out.put(e.getKey(),e.getValue().bytes.clone());return out;}
        void unchanged(boolean journalPresent)throws Exception{
            root.unchanged(context);if(!taskKey.equals(directoryIdentity(task))||!taskFiles.equals(members(task)))throw new IOException("启动失败恢复原任务目录改变");
            for(String side:new String[]{"control-session.json.bak","control-session.json.new"})if(MobiMindPrivateFiles.exists(new File(root.path,side)))throw new IOException("启动失败恢复发现未提交会话");
            if(WebFlightSession.hasUnreleased(context))throw new IOException("启动失败恢复期间出现网页租约");
            for(Map.Entry<String,MobiMindPrivateFiles.Read> e:reads.entrySet()){
                if(!journalPresent&&BootstrapProfileAbsenceRecovery.JOURNAL.equals(e.getKey())){if(MobiMindPrivateFiles.exists(e.getValue().path))throw new IOException("原后台租约尚未完成CAS移除");continue;}
                exact(e.getValue(),BootstrapProfileAbsenceRecovery.limit(e.getKey()));
            }
            root.unchanged(context);
        }
    }
    private static final class Flight {
        volatile Process process;volatile Thread reader;volatile Capture capture;
        private boolean drained;private Runnable completion;
        synchronized void whenDrained(Runnable value){if(drained){value.run();return;}if(completion!=null)throw new IllegalStateException("owned checker already has its completion");completion=value;}
        void finishOrDrain(){
            Process p=process;Capture c=capture;Thread r=reader;
            if(p==null||!p.isAlive()&&c!=null&&c.finished&&r!=null&&!r.isAlive()){finish();return;}
            // Only the process created here may receive this cancellation. Its root
            // checker also has its own unchanged absolute deadline and watchdog.
            try{p.destroy();}catch(Throwable ignored){}
            Thread drain=new Thread(()->{
                try{p.waitFor();if(r!=null)r.join();if(c!=null&&c.finished)finish();}
                catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
            },"hepta-bootstrap-absence-drain");drain.setDaemon(true);drain.start();
        }
        private void finish(){Runnable done;synchronized(this){if(drained)return;drained=true;ACTIVE.compareAndSet(this,null);done=completion;completion=null;}if(done!=null)done.run();}
    }
    private static final class Capture implements Runnable {
        final InputStream input;volatile byte[] bytes;volatile Throwable failure;volatile boolean eof,finished;
        Capture(InputStream input){this.input=input;}
        public void run(){ByteArrayOutputStream output=new ByteArrayOutputStream();try(InputStream owned=input){byte[] block=new byte[4096];int n;
            while((n=owned.read(block))!=-1){if(output.size()+n>BootstrapProfileAbsenceRecovery.MAX_OUTPUT)throw new IOException("启动失败恢复输出超过完整读取上限");output.write(block,0,n);}eof=true;
        }catch(Throwable error){failure=error;}finally{bytes=output.toByteArray();finished=true;}}
    }
    private static String checkerFailureCode(BootstrapProfileAbsenceRecovery.Request request,byte[] output){
        try{
            JSONObject failure=object(output);
            if(!BootstrapProfileAbsenceRecovery.SCHEMA.equals(failure.opt("schema"))||!request.requestId.equals(failure.opt("request_id"))
                    ||!Boolean.FALSE.equals(failure.opt("cleanup_known")))return "";
            String code=string(failure,"error");return code.matches("[A-Z0-9_]{1,96}")?code:"";
        }catch(Exception unparsed){return "";}
    }
    private static void recordFailure(Inputs inputs,BootstrapProfileAbsenceRecovery.Request request,Flight flight,String command,Exception error)throws Exception{
        inputs.root.unchanged(inputs.context);File recovery=MobiMindPrivateFiles.directory(new File(inputs.root.path,"session-recovery"),false);
        File dir=MobiMindPrivateFiles.directory(new File(recovery,"bootstrap-absence-failed-"+request.requestId),true);
        Process process=flight.process;Capture capture=flight.capture;boolean exited=process!=null&&!process.isAlive();
        JSONObject value=new JSONObject().put("schema","hepta.profile-bootstrap-absence-failed-attempt.v1").put("request_id",request.requestId)
                .put("task_id",request.taskId).put("generation",request.generation).put("manifest_sha256",request.manifest.sha256).put("originals_sha256",request.originalsSha256)
                .put("owned_process_exit_observed",exited).put("exit_code",exited?process.exitValue():JSONObject.NULL)
                .put("reader_finished",capture!=null&&capture.finished).put("output_eof",capture!=null&&capture.eof)
                .put("command_sha256",sha(command.getBytes(StandardCharsets.UTF_8))).put("error_class",error.getClass().getName())
                .put("cleanup_known",false).put("lease_retired",false).put("automatic_resume",false).put("rewrites_original_task_result",false);
        if(capture!=null&&capture.finished&&capture.bytes!=null){byte[] output=capture.bytes;File raw=new File(dir,"checker-output.bin");MobiMindPrivateFiles.writeNew(raw,output);
            value.put("output_bytes",output.length).put("output_sha256",sha(output));
            String code=checkerFailureCode(request,output);if(!code.isEmpty())value.put("checker_error",code);}
        MobiMindPrivateFiles.writeNew(new File(dir,"attempt.json"),value.toString(2).getBytes(StandardCharsets.UTF_8));
    }
    private static JSONObject fileRef(MobiMindPrivateFiles.Read value)throws Exception{return new JSONObject().put("file",value.path.getName()).put("bytes",value.bytes.length).put("sha256",sha(value.bytes));}
    private static JSONObject descriptor(MobiMindPrivateFiles.Read read,String relative)throws Exception{return descriptor(read.stat,read.bytes,relative);}
    private static JSONObject descriptor(StructStat st,byte[] bytes,String relative)throws Exception{
        if(st.st_size!=bytes.length)throw new IOException("启动失败恢复私有原件长度改变");
        JSONObject d=new JSONObject().put("bytes",bytes.length).put("sha256",sha(bytes)).put("device",st.st_dev).put("inode",st.st_ino).put("uid",st.st_uid).put("gid",st.st_gid).put("mode",st.st_mode).put("nlink",st.st_nlink)
                .put("mtime_seconds",time(st,"st_mtim","tv_sec")).put("mtime_nanos",time(st,"st_mtim","tv_nsec")).put("ctime_seconds",time(st,"st_ctim","tv_sec")).put("ctime_nanos",time(st,"st_ctim","tv_nsec"));
        BootstrapProfileAbsenceRecovery.requireDescriptor(d,android.os.Process.myUid(),BootstrapProfileAbsenceRecovery.limit(relative));return d;
    }
    private static long time(StructStat st,String field,String part)throws Exception{Object value=StructStat.class.getField(field).get(st),n=value.getClass().getField(part).get(value);if(!(n instanceof Long))throw new IOException("启动失败恢复私有原件时间不完整");return (Long)n;}
    private static void exact(MobiMindPrivateFiles.Read first,int limit)throws Exception{
        first.unchangedPath();MobiMindPrivateFiles.Read now=MobiMindPrivateFiles.read(first.path,limit,true);
        // Archive bundles exceed the per-original limit; their full bytes and exact
        // stat clocks are still bound, without pretending they were original files.
        if(!Arrays.equals(first.bytes,now.bytes)||!sameStat(first.stat,now.stat)||!sameStat(first.stat,Os.lstat(first.path.getPath())))throw new IOException("启动失败恢复期间私有原件或归档发生变化");
    }
    private static boolean sameStat(StructStat a,StructStat b)throws Exception{return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_size==b.st_size&&a.st_uid==b.st_uid&&a.st_gid==b.st_gid&&a.st_mode==b.st_mode&&a.st_nlink==b.st_nlink
            &&time(a,"st_mtim","tv_sec")==time(b,"st_mtim","tv_sec")&&time(a,"st_mtim","tv_nsec")==time(b,"st_mtim","tv_nsec")
            &&time(a,"st_ctim","tv_sec")==time(b,"st_ctim","tv_sec")&&time(a,"st_ctim","tv_nsec")==time(b,"st_ctim","tv_nsec");}
    private static TreeSet<String> members(File dir)throws Exception{String[] rows=dir.list();if(rows==null||rows.length>8)throw new IOException("启动失败恢复任务目录不可完整枚举");TreeSet<String> out=new TreeSet<String>();for(String row:rows)if(!row.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,255}")||!out.add(row))throw new IOException("启动失败恢复任务目录名称无效");return out;}
    private static File existingDirectory(File path)throws Exception{directoryIdentity(path);return path;}
    private static String directoryIdentity(File path)throws Exception{if(!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("启动失败恢复私有目录别名被拒绝");StructStat s=Os.lstat(path.getPath());if(!OsConstants.S_ISDIR(s.st_mode)||s.st_uid!=android.os.Process.myUid()||(s.st_mode&0777)!=0700)throw new IOException("启动失败恢复私有目录归属不明");return s.st_dev+":"+s.st_ino+":"+s.st_uid+":"+s.st_mode;}
    private static int boot(Context context){return Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
    private static JSONObject object(byte[] bytes)throws Exception{return BootstrapProfileAbsenceRecovery.object(bytes);}
    private static String string(JSONObject value,String key)throws Exception{return BootstrapProfileAbsenceRecovery.string(value,key);}
    private static long number(JSONObject value,String key)throws Exception{return BootstrapProfileAbsenceRecovery.number(value,key);}
    private static String sha(byte[] bytes){return HeptaAccessibilityService.sha(bytes);}
    private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
}
