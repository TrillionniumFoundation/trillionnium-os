package org.trillionnium.hepta.local;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** True leader-only force via a small app-owned native helper.
 * A successful signal is never used as evidence that the worker exited.
 */
final class OwnedNativeForce implements OwnedWorkerCancellation.ForceAction {
    static final String HELPER="libhepta_owned_force.so";
    static final long MAX_HELPER_NANOS=2000000000L,HELPER_OBSERVATION_NANOS=500000000L;
    private final WorkerGenerationProof.Expected expected;
    private final File files,directory,identityFile,nativeDirectory;
    private OwnedWorkerCancellation boundCancellation;
    private Process helperProcess;
    private boolean attempted;
    private final JSONObject audit=new JSONObject();

    OwnedNativeForce(WorkerGenerationProof.Expected expected,File files,File directory,
            File identityFile,File nativeDirectory){
        if(expected==null||files==null||directory==null||identityFile==null||nativeDirectory==null)
            throw new IllegalArgumentException("immutable native force scope required");
        this.expected=expected;this.files=files;this.directory=directory;
        this.identityFile=identityFile;this.nativeDirectory=nativeDirectory;
    }
    /** Warm requests can prepare their environment again without rebinding the live worker. */
    synchronized void bindTo(OwnedWorkerCancellation cancellation){
        if(cancellation==null)throw new IllegalArgumentException("owned cancellation required");
        if(boundCancellation==cancellation)return;
        if(boundCancellation!=null)throw new IllegalArgumentException("force scope already bound to another cancellation");
        cancellation.bindForceAction(this,expected.generation,expected.task);
        boundCancellation=cancellation;
    }
    @Override public synchronized boolean force(Process actual,String generation,String taskId,
            long originalForceDeadline)throws Exception {
        WorkerGenerationProof.need(boundCancellation!=null&&actual!=null&&!attempted
                &&expected.generation.equals(generation)&&expected.task.equals(taskId),
                "original native force owner required");
        attempted=true;
        put(audit,"schema","hepta.worker-leader.app-force.v1");
        put(audit,"task_id",expected.task);put(audit,"worker_generation",expected.generation);
        put(audit,"original_force_deadline_monotonic_ns",originalForceDeadline);
        put(audit,"automatic_retry",false);put(audit,"signal_delivery_verified",false);
        put(audit,"process_exit_observed",false);put(audit,"cleanup_known",false);
        try{
            verifyApp();
            if(!actual.isAlive()){
                put(audit,"state","original_process_already_exited");
                return false;
            }
            long remaining=originalForceDeadline-System.nanoTime();
            WorkerGenerationProof.need(remaining>HELPER_OBSERVATION_NANOS+200000000L,
                    "original force observation budget exhausted");
            byte[] rawIdentity=MobiMindPrivateFiles.read(identityFile,WorkerGenerationProof.IDENTITY_LIMIT,true).bytes;
            WorkerGenerationProof.Identity identity=WorkerGenerationProof.identity(rawIdentity,expected);
            File helper=new File(nativeDirectory,HELPER);
            WorkerGenerationProof.need(helper.equals(helper.getCanonicalFile())&&helper.isFile()
                    &&helper.canExecute(),"native force helper unavailable");
            String nonce=UUID.randomUUID().toString().replace("-","");
            File stdout=new File(directory,"worker-force-"+nonce+".stdout");
            File stderr=new File(directory,"worker-force-"+nonce+".stderr");
            File receipt=new File(directory,"worker-force-"+nonce+".json");
            WorkerGenerationProof.need(!receipt.exists(),"force receipt collision");
            MobiMindPrivateFiles.writeNew(stdout,new byte[0]);MobiMindPrivateFiles.writeNew(stderr,new byte[0]);
            long submitted=System.nanoTime();
            long budget=Math.min(MAX_HELPER_NANOS,originalForceDeadline-submitted-HELPER_OBSERVATION_NANOS);
            WorkerGenerationProof.need(budget>=200000000L,"insufficient remaining native force budget");
            long deadline=submitted+budget;
            List<String> command=new ArrayList<>(Arrays.asList(helper.getPath(),
                    "--hepta-owned-worker-force-v1",files.getPath(),expected.generation,expected.task,
                    expected.token,Long.toString(expected.appPid),Long.toString(expected.appStart),expected.boot,
                    identity.sha256,nonce,Long.toString(deadline)));
            ProcessBuilder builder=new ProcessBuilder(command).directory(directory).redirectOutput(stdout).redirectError(stderr);
            Map<String,String> env=builder.environment();
            for(String name:WorkerGenerationProof.ENVIRONMENT)env.remove(name);
            for(String name:new String[]{"LD_PRELOAD","LD_AUDIT","GENIEX_QAIRT_LIB","GENIEX_PLUGIN_PATH"})env.remove(name);
            env.put("LD_LIBRARY_PATH",nativeDirectory.getPath()+":/vendor/lib64");
            env.put("HEPTA_LOCAL_NATIVE_LIB_DIR",nativeDirectory.getPath());
            verifyApp();
            WorkerGenerationProof.need(actual.isAlive()&&System.nanoTime()<deadline,
                    "worker exited or original force budget elapsed before helper launch");
            put(audit,"identity_sha256",identity.sha256);put(audit,"force_nonce",nonce);
            put(audit,"submitted_monotonic_ns",submitted);put(audit,"deadline_monotonic_ns",deadline);
            put(audit,"native_receipt_file",receipt.getPath());
            helperProcess=builder.start();put(audit,"helper_started",true);
            long observeUntil=Math.min(originalForceDeadline,deadline+HELPER_OBSERVATION_NANOS);
            boolean exited=helperProcess.waitFor(Math.max(0,observeUntil-System.nanoTime()),TimeUnit.NANOSECONDS);
            boolean helperTerminated=false;
            if(!exited){
                // Only the helper Process created here. It has no SDK threads and a default TERM action.
                helperTerminated=true;helperProcess.destroy();
                exited=helperProcess.waitFor(Math.max(0,Math.min(250000000L,originalForceDeadline-System.nanoTime())),
                        TimeUnit.NANOSECONDS);
            }
            Integer exit=exited?Integer.valueOf(helperProcess.exitValue()):null;
            put(audit,"helper_exit_observed",exited);put(audit,"helper_exit_code",exit);
            put(audit,"helper_term_requested",helperTerminated);
            verifyApp();
            byte[] same=MobiMindPrivateFiles.read(identityFile,WorkerGenerationProof.IDENTITY_LIMIT,true).bytes;
            WorkerGenerationProof.need(identity.sha256.equals(WorkerGenerationProof.sha256(same)),
                    "native force identity changed");
            JSONObject nativeReceipt=null;
            if(receipt.isFile()){
                byte[] raw=MobiMindPrivateFiles.read(receipt,WorkerGenerationProof.RECEIPT_LIMIT,true).bytes;
                put(audit,"native_receipt_sha256",WorkerGenerationProof.sha256(raw));
                nativeReceipt=new JSONObject(new String(raw,StandardCharsets.UTF_8));
                put(audit,"native_force",nativeReceipt);
            }
            WorkerGenerationProof.need(exited&&Integer.valueOf(0).equals(exit)&&!helperTerminated,
                    "force helper did not finish normally");
            boolean delivered=validate(identity,nonce,submitted,deadline,originalForceDeadline,nativeReceipt);
            WorkerGenerationProof.need(System.nanoTime()<=originalForceDeadline,"force result outside original budget");
            put(audit,"signal_delivery_verified",delivered);
            put(audit,"state",delivered?"signal_sent":"target_exited_before_signal");
            return delivered;
        }catch(Exception failure){
            put(audit,"state","unknown");put(audit,"error",failure.getClass().getSimpleName()+": "+failure.getMessage());
            throw failure;
        }
    }
    synchronized void requireExited()throws Exception{
        WorkerGenerationProof.need(helperProcess==null
                ||helperProcess.waitFor(0,TimeUnit.NANOSECONDS)&&!helperProcess.isAlive(),
                "owned force helper exit remains unknown");
    }
    /** Only the late reaper waits without a business deadline. No signal or audit rewrite. */
    void awaitExitedForReaper()throws Exception{
        final Process original;
        synchronized(this){original=helperProcess;}
        if(original!=null)original.waitFor();
        synchronized(this){
            WorkerGenerationProof.need(helperProcess==original,"owned force helper changed during reaper");
            WorkerGenerationProof.need(original==null||!original.isAlive(),"owned force helper exit remains unknown");
        }
    }
    synchronized JSONObject evidence(){
        put(audit,"attempted",attempted);
        put(audit,"helper_currently_alive",helperProcess!=null&&helperProcess.isAlive());
        try{return new JSONObject(audit.toString());}
        catch(Exception error){throw new IllegalStateException(error);}
    }
    static boolean validate(WorkerGenerationProof.Identity id,String nonce,long submitted,long deadline,
            long originalForceDeadline,JSONObject value)throws IOException{
        WorkerGenerationProof.need(id!=null&&WorkerGenerationProof.id(nonce)&&value!=null
                &&submitted>0&&deadline>submitted&&deadline-submitted<=MAX_HELPER_NANOS
                &&deadline+HELPER_OBSERVATION_NANOS<=originalForceDeadline,"force invocation budget");
        WorkerGenerationProof.Expected e=id.expected;
        same(value,"schema","hepta.worker-leader.force.v1");
        same(value,"task_id",e.task);same(value,"worker_generation",e.generation);same(value,"scope_token",e.token);
        same(value,"boot_id",e.boot);same(value,"identity_sha256",id.sha256);same(value,"force_nonce",nonce);
        equal(value,"app_uid",e.uid);equal(value,"app_pid",e.appPid);equal(value,"app_start_ticks",e.appStart);
        equal(value,"leader_pid",id.leaderPid);equal(value,"leader_start_ticks",id.leaderStart);equal(value,"pgid",id.pgid);
        equal(value,"helper_uid",e.uid);equal(value,"helper_parent_pid",e.appPid);
        long helper=integer(value,"helper_pid"),helperStart=integer(value,"helper_start_ticks");
        long helperGroup=integer(value,"helper_pgid");
        WorkerGenerationProof.need(helper>1&&helper<=Integer.MAX_VALUE&&helper!=id.leaderPid&&helper!=e.appPid
                &&helperStart>=id.leaderStart&&helperGroup>1&&helperGroup!=id.pgid,"force helper scope differs");
        long start=integer(value,"started_monotonic_ns"),end=integer(value,"ended_monotonic_ns");
        equal(value,"deadline_monotonic_ns",deadline);
        WorkerGenerationProof.need(start>=submitted&&start<deadline&&end>=start&&end<=deadline,
                "native force outside original deadline");
        equal(value,"signal",9);
        truth(value,"signal_attempted",true);truth(value,"held_proc_fd_used",true);
        truth(value,"pidfd_supported",true);truth(value,"intent_created",true);truth(value,"intent_durable",true);
        for(String key:new String[]{"numeric_pid_signal_used","group_signal_used","sdk_called","worker_started",
                "process_exit_observed","cleanup_known"})truth(value,key,false);
        long error=integer(value,"signal_errno");
        WorkerGenerationProof.need(error==0||error==3,"native force syscall did not succeed");
        same(value,"error",error==0?"none":"leader_gone_on_held_fd");
        return error==0;
    }
    private void verifyApp()throws Exception{
        WorkerGenerationProof.need(android.os.Process.myUid()==expected.uid&&android.os.Process.myPid()==expected.appPid,
                "native force app identity differs");
        long start=WorkerGenerationProof.procStart(readProc(new File("/proc/"+expected.appPid+"/stat"),8192),expected.appPid);
        String boot=new String(readProc(new File("/proc/sys/kernel/random/boot_id"),80),StandardCharsets.US_ASCII);
        WorkerGenerationProof.need(start==expected.appStart&&(expected.boot+"\n").equals(boot),
                "native force app lifetime differs");
        WorkerGenerationProof.need(files.equals(files.getCanonicalFile())&&directory.equals(directory.getCanonicalFile())
                &&nativeDirectory.equals(nativeDirectory.getCanonicalFile()),"native force path differs");
    }
    private static byte[] readProc(File file,int bound)throws IOException{
        try(FileInputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] chunk=new byte[1024];for(int n;(n=in.read(chunk))!=-1;){
                if(out.size()+n>bound)throw new IOException("bounded native force process evidence exceeded");
                out.write(chunk,0,n);
            }
            return out.toByteArray();
        }
    }
    private static long integer(JSONObject value,String key)throws IOException{
        Object field=value.opt(key);
        WorkerGenerationProof.need(field instanceof Integer||field instanceof Long,"typed force integer missing: "+key);
        return ((Number)field).longValue();
    }
    private static void equal(JSONObject value,String key,long expected)throws IOException{
        WorkerGenerationProof.need(integer(value,key)==expected,"force integer binding: "+key);
    }
    private static void same(JSONObject value,String key,String expected)throws IOException{
        WorkerGenerationProof.need(expected.equals(value.opt(key)),"force string binding: "+key);
    }
    private static void truth(JSONObject value,String key,boolean expected)throws IOException{
        WorkerGenerationProof.need(value.opt(key)==(expected?Boolean.TRUE:Boolean.FALSE),"force boolean binding: "+key);
    }
    private static void put(JSONObject value,String key,Object field){
        try{value.put(key,field==null?JSONObject.NULL:field);}
        catch(Exception error){throw new IllegalStateException(error);}
    }
}
