package org.trillionnium.hepta.local;

import android.content.Context;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.system.Os;
import android.system.OsConstants;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitReadOnlyContract;
import org.trillionnium.hepta.background.LocalToolBenchmarkRecoveryContract;
import org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery;
import org.trillionnium.hepta.background.RecoveryControllerIdentity;

/** An actual new owner may collect current absence, never manufacture original model completion. */
final class LocalToolBenchmarkRecoveryClient {
    private LocalToolBenchmarkRecoveryClient(){}
    static final class Self {
        final int uid,pid,bootCount;final long startTicks;final String bootId;
        private Self(int uid,int pid,int boot,long ticks,String bootId){this.uid=uid;this.pid=pid;bootCount=boot;startTicks=ticks;this.bootId=bootId;}
        void requireCurrent(Context context)throws Exception{
            Self b=self(context);need(uid==b.uid&&pid==b.pid&&bootCount==b.bootCount&&startTicks==b.startTicks&&bootId.equals(b.bootId),
                    "BENCH_RECOVERY_APP_LIFETIME_CHANGED");
        }
    }
    static Self self(Context context)throws Exception{
        int uid=android.os.Process.myUid(),pid=android.os.Process.myPid();
        need(context.getApplicationInfo().uid==uid&&uid>=10000&&uid<90000&&pid>1,"BENCH_RECOVERY_APP_UID");
        long ticks=WorkerGenerationProof.procStart(proc("/proc/"+pid+"/stat",16384),pid);
        String boot=new String(proc("/proc/sys/kernel/random/boot_id",80),StandardCharsets.US_ASCII);
        need(boot.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\n"),"BENCH_RECOVERY_BOOT_ID");
        int count=Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT);
        need(count>=0&&ticks>0,"BENCH_RECOVERY_APP_IDENTITY");return new Self(uid,pid,count,ticks,boot.substring(0,36));
    }
    private static byte[] proc(String path,int limit)throws Exception{
        FileDescriptor fd=Os.open(path,OsConstants.O_RDONLY|OsConstants.O_CLOEXEC|OsConstants.O_NOFOLLOW,0);
        try{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;
            while((n=Os.read(fd,b,0,b.length))>0){need(out.size()+n<=limit,"BENCH_RECOVERY_PROC_BOUND");out.write(b,0,n);}
            return out.toByteArray();
        }finally{Os.close(fd);}
    }
    static final class Verified {
        final LocalToolBenchmarkSession.RecoveryPermit permit;final String originalSha;
        private final byte[] wire;private final long started;
        private final Originals originals;private final MobiMindPrivateFiles.Read beforeRetire;
        private Verified(LocalToolBenchmarkSession.RecoveryPermit p,byte[] wire,long started,Originals originals,
                MobiMindPrivateFiles.Read beforeRetire){
            permit=p;originalSha=p.original.sha;this.wire=wire.clone();this.started=started;
            this.originals=originals;this.beforeRetire=beforeRetire;
        }
        void requireFresh()throws Exception{
            LocalToolBenchmarkRecoveryContract.require(ExplicitReadOnlyContract.object(wire),permit.original,permit.requestId,
                    permit.caller.bootCount,permit.caller.bootId,started,SystemClock.elapsedRealtime(),permit.caller.pid,permit.caller.startTicks);
            originals.unchanged();beforeRetire.unchangedPath();permit.caller.requireCurrent(permit.app);
        }
    }
    static boolean recover(LocalToolBenchmarkSession.RecoveryPermit p)throws Exception{
        need(Looper.myLooper()!=Looper.getMainLooper(),"BENCH_RECOVERY_WORKER_THREAD");
        p.requireCurrent();
        MobiMindPrivateFiles.writeNew(new File(p.directory,"original-pending.json"),p.pending.bytes);
        JSONObject intent=new JSONObject().put("schema","hepta.local-tool-benchmark.recovery-intent.v1")
                .put("request_id",p.requestId).put("benchmark_id",p.original.benchmark).put("journal_sha256",p.original.sha)
                .put("new_controller",p.controller.wire()).put("new_owner_sha256",p.ownerSha)
                .put("original_coordinator_stopped",true).put("old_owner_lease_reused",false)
                .put("new_model_request_authorized",false).put("input_authorized",false);
        write(new File(p.directory,"INTENT.json"),intent);
        JSONObject result=new JSONObject().put("schema","hepta.local-tool-benchmark.recovery-result.v1")
                .put("request_id",p.requestId).put("benchmark_id",p.original.benchmark).put("journal_sha256",p.original.sha)
                .put("current_absence_verified",false).put("slot_retired",false).put("marker_retired",false)
                .put("historical_native_exit_asserted",false).put("original_cleanup_rewritten",false)
                .put("automatic_resume",false).put("model_requests",0).put("input_count",0);
        Exception failure=null;
        try{
            p.drainOriginal();p.requireQuiet();
            Originals originals=Originals.read(p);
            write(new File(p.directory,"ORIGINAL-SOURCES.json"),originals.json);
            long started=SystemClock.elapsedRealtime(),deadline=started+LocalToolBenchmarkRecoveryContract.LIMIT_MS;
            need(deadline+1500<p.deadline,"BENCH_RECOVERY_OWNER_WINDOW_INSUFFICIENT");
            JSONObject controller=RecoveryControllerIdentity.read(p.app,p.caller.uid,deadline);
            File apk=new File(p.app.getApplicationInfo().sourceDir).getCanonicalFile();
            need(apk.isFile()&&apk.getPath().equals(controller.getString("source_path")),"BENCH_RECOVERY_CURRENT_APK");
            String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.LocalToolBenchmarkRecoveryMain"
                    +" --owner-uid "+p.caller.uid+" --journal-sha256 "+quote(p.original.sha)
                    +" --request-id "+quote(p.requestId)+" --started "+started+" --boot "+p.caller.bootCount
                    +" --caller-pid "+p.caller.pid+" --caller-start "+p.caller.startTicks;
            write(new File(p.directory,"CHECKER-INTENT.json"),new JSONObject().put("request_id",p.requestId)
                    .put("started_elapsed_ms",started).put("deadline_elapsed_ms",deadline)
                    .put("current_controller",controller).put("argv",new JSONArray(Arrays.asList("su","-c",command)))
                    .put("checker_is_read_only",true).put("worker_signal_authorized",false));
            p.requireQuiet();originals.unchanged();
            Process process=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();
            Capture capture=new Capture(process);Thread reader=new Thread(capture,"hepta-benchmark-absence-output");
            reader.setDaemon(true);reader.start();
            boolean exited=process.waitFor(Math.max(1,deadline-SystemClock.elapsedRealtime()+1500),TimeUnit.MILLISECONDS);
            reader.join(300);byte[] raw=capture.bytes();MobiMindPrivateFiles.writeNew(new File(p.directory,"checker-output.txt"),raw);
            JSONObject checker=new JSONObject().put("schema","hepta.local-tool-benchmark.checker-client.v1")
                    .put("request_id",p.requestId).put("exit_observed",exited)
                    .put("exit_code",exited?process.exitValue():JSONObject.NULL).put("stdout_eof",capture.eof)
                    .put("stdout_overflow",capture.overflow).put("stdout_read_failed",capture.failed)
                    .put("stdout_bytes",raw.length).put("stdout_sha256",ExplicitReadOnlyContract.sha(raw));
            write(new File(p.directory,"checker-client.json"),checker);
            need(exited&&process.exitValue()==0&&capture.eof&&!capture.overflow&&!capture.failed,"BENCH_RECOVERY_CHECKER_INCOMPLETE");
            JSONObject proof=LocalToolBenchmarkRecoveryContract.require(ExplicitReadOnlyContract.object(raw),p.original,p.requestId,
                    p.caller.bootCount,p.caller.bootId,started,SystemClock.elapsedRealtime(),p.caller.pid,p.caller.startTicks);
            need(PublicProfileBusinessAbsenceRecovery.same(controller,proof.getJSONObject("current_controller")),"BENCH_RECOVERY_CONTROLLER_CHANGED");
            p.requireQuiet();originals.unchanged();
            write(new File(p.directory,"absence-proof.json"),proof);
            result.put("current_absence_verified",true).put("checker_sha256",ExplicitReadOnlyContract.sha(raw))
                    .put("original_sources_sha256",ExplicitReadOnlyContract.sha(originals.json.toString().getBytes(StandardCharsets.UTF_8)));
            File before=new File(p.directory,"before-retire.json");write(before,result);MobiMindPrivateFiles.syncDirectory(p.directory);
            MobiMindPrivateFiles.Read beforePin=MobiMindPrivateFiles.read(before,65536,true);beforePin.unchangedPath();
            Verified verified=new Verified(p,raw,started,originals,beforePin);p.verified=verified;
            p.commitSlot(verified);result.put("slot_retired",true);
            p.requireCurrent();verified.requireFresh();
            p.pending.unchangedPath();
            Os.remove(new File(p.files,LocalToolBenchmarkRecoveryContract.PENDING).getPath());
            result.put("marker_retired",true);MobiMindPrivateFiles.syncDirectory(p.files);
        }catch(Exception unknown){
            failure=unknown;result.put("error",HeptaAccessibilityService.message(unknown));
        }finally{
            result.put("finished_elapsed_ms",SystemClock.elapsedRealtime());
            write(new File(p.directory,"RESULT.json"),result);MobiMindPrivateFiles.syncDirectory(p.directory);
        }
        if(failure!=null)throw failure;
        return result.getBoolean("current_absence_verified")&&result.getBoolean("slot_retired")&&result.getBoolean("marker_retired");
    }
    private static final class Originals {
        final List<MobiMindPrivateFiles.Read> present=new ArrayList<>();
        final List<File> missing=new ArrayList<>();final JSONObject json=new JSONObject();final JSONArray rows=new JSONArray();
        private Originals(){}
        static Originals read(LocalToolBenchmarkSession.RecoveryPermit p)throws Exception{
            Originals out=new Originals();File root=new File(new File(p.files,"runs"),p.original.benchmark);
            out.json.put("schema","hepta.local-tool-benchmark.original-evidence-index.v1")
                    .put("benchmark_id",p.original.benchmark).put("sources",out.rows)
                    .put("missing_evidence_is_historical_unknown",true).put("original_cleanup_rewritten",false);
            MobiMindPrivateFiles.Read originalRequest=out.take(new File(root,"REQUEST.json"),65536);
            need(originalRequest!=null&&Arrays.equals(originalRequest.bytes,p.pending.bytes),"BENCH_RECOVERY_REQUEST_ORIGINAL_MISMATCH");
            out.take(new File(root,"RESULT.json"),2*1024*1024);
            for(int i=0;i<4;i++){
                File c=new File(root,"case-"+(i+1));String task=p.original.tasks[i];
                for(String name:new String[]{"BEGIN-INTENT.json","BEGIN-RETURNED.json","RESULT.json"})out.take(new File(c,name),2*1024*1024);
                MobiMindPrivateFiles.Read slot=out.take(new File(c,"MODEL-SLOT.json"),65536);
                for(int n=1;n<=2;n++){
                    File r=new File(c,"round-"+n);out.take(new File(r,"INTENT.json"),2*1024*1024);
                    out.take(new File(r,"CALLBACK.json"),2*1024*1024);
                }
                if(slot==null)continue;
                JSONObject logical=ExplicitReadOnlyContract.object(slot.bytes);
                need("hepta.local-tool-benchmark.model-slot.v1".equals(logical.get("schema"))
                        &&p.original.benchmark.equals(logical.get("benchmark_id"))&&task.equals(logical.get("task_id")),
                        "BENCH_RECOVERY_SLOT_SOURCE");
                String generation=logical.getString("logical_run_id");need(generation.matches("[0-9a-f]{32}"),"BENCH_RECOVERY_SLOT_GENERATION");
                File worker=new File(new File(p.files,"runs"),generation);
                if("minicpm5-moe15b-q3k-compact-r1".equals(p.original.profile)){
                    MobiMindPrivateFiles.Read pending=out.take(new File(worker,"minicpm5-moe15b-task-pending.json"),65536);
                    if(pending==null)continue;
                    JSONObject original=ExplicitReadOnlyContract.object(pending.bytes);
                    need(task.equals(original.get("task_id"))&&generation.equals(original.get("logical_task_generation")),
                            "BENCH_RECOVERY_MINI_ORIGINAL_BINDING");
                    String child=original.getString("worker_generation");need(child.matches("[0-9a-f]{32}")&&!child.equals(task),
                            "BENCH_RECOVERY_MINI_WORKER_GENERATION");
                    worker=new File(new File(p.files,"runs"),child);
                    for(String name:new String[]{"app-launch.json","worker-generation.identity","minicpm5-moe15b-task-terminal.json",
                            "minicpm5-moe15b-worker-terminal.json","minicpm5-moe15b-end-observation.json",
                            Mini5MoeWorkerDescriptor.forProfile(ModelProfile.MINICPM5_MOE_15B_Q3_COMPACT).nativeTerminalFile})
                        out.take(new File(worker,name),2*1024*1024);
                }else{
                    for(String name:new String[]{"worker-generation.identity","app-session-receipt.json","native-session-result.json"})
                        out.take(new File(worker,name),2*1024*1024);
                }
            }
            out.unchanged();return out;
        }
        MobiMindPrivateFiles.Read take(File file,int limit)throws Exception{
            JSONObject row=new JSONObject().put("path",file.getPath());rows.put(row);
            if(!MobiMindPrivateFiles.exists(file)){missing.add(file);row.put("present",false);return null;}
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(file,limit,true);read.unchangedPath();present.add(read);
            row.put("present",true).put("bytes",read.bytes.length).put("sha256",ExplicitReadOnlyContract.sha(read.bytes));return read;
        }
        void unchanged()throws Exception{
            for(MobiMindPrivateFiles.Read r:present){r.unchangedPath();MobiMindPrivateFiles.Read next=MobiMindPrivateFiles.read(r.path,Math.max(1,r.bytes.length),true);
                need(Arrays.equals(r.bytes,next.bytes),"BENCH_RECOVERY_ORIGINAL_BYTES_CHANGED");next.unchangedPath();}
            for(File f:missing)need(!MobiMindPrivateFiles.exists(f),"BENCH_RECOVERY_ORIGINAL_APPEARED");
        }
    }
    private static void need(boolean b,String reason)throws Exception{LocalToolBenchmarkRecoveryContract.need(b,reason);}
    private static void write(File file,JSONObject value)throws Exception{
        byte[] raw=value.toString().getBytes(StandardCharsets.UTF_8);need(raw.length<=2*1024*1024,"BENCH_RECOVERY_OUTPUT_BOUND");
        MobiMindPrivateFiles.writeNew(file,raw);MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(file,raw.length,true);
        need(Arrays.equals(raw,read.bytes),"BENCH_RECOVERY_OUTPUT_READBACK");read.unchangedPath();
    }
    private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
    private static final class Capture implements Runnable {
        final Process process;final ByteArrayOutputStream out=new ByteArrayOutputStream();volatile boolean eof,overflow,failed;
        Capture(Process process){this.process=process;}
        public void run(){
            try(InputStream in=process.getInputStream()){byte[] b=new byte[8192];int n;
                while((n=in.read(b))!=-1)synchronized(out){if(out.size()+n>262144)overflow=true;else if(!overflow)out.write(b,0,n);}
                eof=true;
            }catch(Exception error){failed=true;}
        }
        byte[] bytes(){synchronized(out){return out.toByteArray();}}
    }
}
