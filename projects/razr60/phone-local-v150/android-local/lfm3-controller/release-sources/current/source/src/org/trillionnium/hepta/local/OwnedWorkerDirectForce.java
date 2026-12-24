package org.trillionnium.hepta.local;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** READY-bound single direct-leader signal; never exit, SDK or generation proof. */
final class OwnedWorkerDirectForce implements OwnedWorkerCancellation.DirectForce {
    private final Process original;
    private final WorkerGenerationProof.Identity identity;
    private final File files,directory,runner,nativeDirectory,identityFile;
    private volatile Process helper;
    private volatile String audit;
    private boolean attempted,signalFinished;
    OwnedWorkerDirectForce(Process original,WorkerGenerationProof.Identity identity,File files,File directory,
            File runner,File nativeDirectory,File identityFile)throws Exception{
        need(original!=null&&identity!=null&&original.isAlive(),"READY original Process is not live");
        this.original=original;this.identity=identity;this.files=files;this.directory=directory;
        this.runner=runner;this.nativeDirectory=nativeDirectory;this.identityFile=identityFile;
        audit=new JSONObject().put("schema","hepta.local-model.direct-force.v1")
            .put("task_id",identity.expected.task).put("worker_generation",identity.expected.generation)
            .put("ready_pid",identity.leaderPid).put("identity_sha256",identity.sha256)
            .put("attempted",false).put("signal_verified",false).toString();
    }
    @Override public String evidence(){return audit;}
    void requireHelperExited()throws Exception{
        // A callback can be inside preflight before assigning helper. Null alone
        // is not an exit proof while that original invocation is in flight.
        synchronized(this){need(!attempted||signalFinished,"direct-force callback remains in flight");}
        Process p=helper;need(p==null||p.waitFor(0,TimeUnit.NANOSECONDS)&&!p.isAlive(),"direct-force helper exit remains unknown");
    }
    @Override public void signal(Process actual,long start,long grace,long deadline)throws Exception{
        synchronized(this){need(actual==original&&!attempted,"direct-force original Process or once differs");attempted=true;}
        WorkerGenerationProof.Expected e=identity.expected;
        String nonce=UUID.randomUUID().toString().replace("-","");
        File stdout=new File(directory,"worker-direct-force-"+nonce+".stdout");
        File stderr=new File(directory,"worker-direct-force-"+nonce+".stderr");
        File receipt=new File(directory,"worker-direct-force-"+nonce+".json");
        File claim=new File(directory,"worker-direct-force.claim.v1.json");
        JSONObject value=new JSONObject().put("schema","hepta.local-model.direct-force.v1")
            .put("task_id",e.task).put("worker_generation",e.generation).put("ready_pid",identity.leaderPid)
            .put("identity_sha256",identity.sha256).put("force_nonce",nonce).put("attempted",true)
            .put("signal_verified",false).put("helper_started",false).put("helper_exit_observed",false)
            .put("helper_exit_code",JSONObject.NULL).put("helper_termination_requested",false)
            .put("receipt_path",receipt.getPath()).put("receipt_sha256",JSONObject.NULL)
            .put("process_exit_proven_by_this_object",false).put("generation_cleanup_proven_by_this_object",false);
        boolean verified=false,helperExited=false;long submitted=0;Integer exit=null;
        try{
            timing(start,grace,deadline,System.nanoTime());
            need(actual==original&&actual.isAlive(),"original worker already exited");
            need(android.os.Process.myPid()==e.appPid&&android.os.Process.myUid()==e.uid,"original App changed");
            need(files.equals(files.getCanonicalFile())&&directory.equals(directory.getCanonicalFile())
                &&runner.equals(runner.getCanonicalFile())&&runner.getParentFile().equals(nativeDirectory)
                &&runner.isFile()&&runner.canExecute(),"installed runner or private directory changed");
            MobiMindPrivateFiles.directory(files,false);MobiMindPrivateFiles.directory(new File(files,"runs"),false);
            MobiMindPrivateFiles.directory(directory,false);
            byte[] early=MobiMindPrivateFiles.read(identityFile,WorkerGenerationProof.IDENTITY_LIMIT,true).bytes;
            need(WorkerGenerationProof.identity(early,e).sha256.equals(identity.sha256),"early identity changed");
            need(!MobiMindPrivateFiles.exists(claim)&&!MobiMindPrivateFiles.exists(receipt),"direct-force once already claimed");
            MobiMindPrivateFiles.writeNew(stdout,new byte[0]);MobiMindPrivateFiles.writeNew(stderr,new byte[0]);
            ProcessBuilder builder=new ProcessBuilder(Arrays.asList(runner.getPath(),
                "--hepta-owned-direct-force-v1",files.getPath(),e.generation,e.task,e.token,
                Long.toString(e.appPid),Long.toString(e.appStart),e.boot,identity.sha256,
                Long.toString(identity.leaderPid),nonce,Long.toString(start),Long.toString(grace),Long.toString(deadline)));
            builder.directory(directory).redirectOutput(stdout).redirectError(stderr);
            Map<String,String> env=builder.environment();
            for(String key:WorkerGenerationProof.ENVIRONMENT)env.remove(key);
            env.put("LD_LIBRARY_PATH",nativeDirectory.getPath()+":/vendor/lib64");
            env.put("HEPTA_LOCAL_NATIVE_LIB_DIR",nativeDirectory.getPath());env.remove("GENIEX_QAIRT_LIB");
            submitted=System.nanoTime();timing(start,grace,deadline,submitted);
            helper=builder.start();value.put("helper_started",true);
            helperExited=helper.waitFor(Math.max(0,deadline-System.nanoTime()),TimeUnit.NANOSECONDS);
            if(helperExited)exit=helper.exitValue();
            need(helperExited&&Integer.valueOf(0).equals(exit),"native helper did not acknowledge one signal");
            byte[] raw=MobiMindPrivateFiles.read(receipt,16384,true).bytes;
            byte[] claimRaw=MobiMindPrivateFiles.read(claim,2047,true).bytes;
            JSONObject nativeReceipt=new JSONObject(new String(raw,StandardCharsets.UTF_8));
            bind(identity,nonce,start,grace,deadline,submitted,nativeReceipt,claimRaw);
            need(WorkerGenerationProof.sha256(MobiMindPrivateFiles.read(identityFile,
                WorkerGenerationProof.IDENTITY_LIMIT,true).bytes).equals(identity.sha256),"early identity changed after force");
            need(System.nanoTime()<deadline,"original force observation deadline expired");
            value.put("receipt_sha256",WorkerGenerationProof.sha256(raw)).put("receipt_bytes",raw.length)
                .put("claim_sha256",WorkerGenerationProof.sha256(claimRaw)).put("native_receipt",nativeReceipt);
            verified=true;
        }catch(Exception failure){
            value.put("error",failure.getClass().getName()+": "+String.valueOf(failure.getMessage()));throw failure;
        }finally{
            Process p=helper;
            if(p!=null&&!helperExited&&p.isAlive()){
                try{p.destroy();value.put("helper_termination_requested",true);}
                catch(RuntimeException error){value.put("helper_termination_error",error.toString());}
            }
            value.put("helper_exit_observed",helperExited).put("helper_exit_code",exit==null?JSONObject.NULL:exit)
                .put("submitted_monotonic_ns",submitted).put("signal_verified",verified);audit=value.toString();
            synchronized(this){signalFinished=true;}
        }
    }
    static void timing(long start,long grace,long deadline,long now)throws IOException{
        need(start>0&&grace>start&&(grace-start==8000000000L||grace-start==30000000000L)
            &&deadline>grace&&deadline-grace==8000000000L&&now>=grace&&now<deadline,
            "direct force must use the original grace/observation window");
    }
    /** Paired signal-only receipt; cleanup.v1 remains a separate, stricter proof. */
    static void bind(WorkerGenerationProof.Identity id,String nonce,long start,long grace,long deadline,
            long submitted,JSONObject r,byte[] claimBytes)throws Exception{
        timing(start,grace,deadline,submitted);
        Set<String> keys=new HashSet<>(Arrays.asList("schema","task_id","worker_generation","scope_token","app_uid",
            "app_pid","app_start_ticks","leader_pid","leader_start_ticks","pgid","boot_id","identity_sha256",
            "force_nonce","helper_pid","helper_start_ticks","helper_pgid","helper_uid","helper_parent_pid",
            "termination_started_monotonic_ns","grace_deadline_monotonic_ns","deadline_monotonic_ns",
            "started_monotonic_ns","validated_monotonic_ns","signal_monotonic_ns","ended_monotonic_ns",
            "pidfd_opened","claim_created","claim_published","claim_sha256","kill_attempted","signal",
            "kill_result","kill_errno","numeric_pid_signal_used","group_signal_used","sdk_called",
            "worker_started","process_exit_observed","generation_cleanup_known","failure"));
        exactKeys(r,keys);WorkerGenerationProof.Expected e=id.expected;
        string(r,"schema","hepta.worker-direct-force.v1");string(r,"task_id",e.task);
        string(r,"worker_generation",e.generation);string(r,"scope_token",e.token);string(r,"boot_id",e.boot);
        string(r,"identity_sha256",id.sha256);string(r,"force_nonce",nonce);
        equal(r,"app_uid",e.uid);equal(r,"app_pid",e.appPid);equal(r,"app_start_ticks",e.appStart);
        equal(r,"leader_pid",id.leaderPid);equal(r,"leader_start_ticks",id.leaderStart);equal(r,"pgid",id.pgid);
        equal(r,"helper_uid",e.uid);equal(r,"helper_parent_pid",e.appPid);
        long hp=integer(r,"helper_pid"),hs=integer(r,"helper_start_ticks"),hg=integer(r,"helper_pgid");
        need(hp>1&&hp<=Integer.MAX_VALUE&&hp!=id.leaderPid&&hp!=e.appPid
            &&hs>=id.leaderStart&&hg>1&&hg!=id.pgid,"direct-force helper owner differs");
        equal(r,"termination_started_monotonic_ns",start);equal(r,"grace_deadline_monotonic_ns",grace);
        equal(r,"deadline_monotonic_ns",deadline);
        long began=integer(r,"started_monotonic_ns"),validated=integer(r,"validated_monotonic_ns");
        long sent=integer(r,"signal_monotonic_ns"),ended=integer(r,"ended_monotonic_ns");
        need(began>=submitted&&validated>=began&&sent>=validated&&ended>=sent&&ended<deadline,"direct-force clock differs");
        truth(r,"pidfd_opened",true);truth(r,"claim_created",true);truth(r,"claim_published",true);
        truth(r,"kill_attempted",true);equal(r,"signal",9);equal(r,"kill_result",0);equal(r,"kill_errno",0);
        for(String k:Arrays.asList("numeric_pid_signal_used","group_signal_used","sdk_called","worker_started",
            "process_exit_observed","generation_cleanup_known"))truth(r,k,false);
        string(r,"failure","none");
        need(claimBytes!=null&&claimBytes.length>0&&claimBytes.length<=2047,"native once claim unavailable");
        string(r,"claim_sha256",WorkerGenerationProof.sha256(claimBytes));
        JSONObject c=new JSONObject(new String(claimBytes,StandardCharsets.UTF_8));
        exactKeys(c,new HashSet<>(Arrays.asList("schema","task_id","worker_generation","scope_token",
            "identity_sha256","force_nonce","leader_pid","leader_start_ticks","boot_id",
            "termination_started_monotonic_ns","grace_deadline_monotonic_ns","deadline_monotonic_ns")));
        string(c,"schema","hepta.worker-direct-force.claim.v1");string(c,"task_id",e.task);
        string(c,"worker_generation",e.generation);string(c,"scope_token",e.token);string(c,"identity_sha256",id.sha256);
        string(c,"force_nonce",nonce);equal(c,"leader_pid",id.leaderPid);equal(c,"leader_start_ticks",id.leaderStart);
        string(c,"boot_id",e.boot);equal(c,"termination_started_monotonic_ns",start);
        equal(c,"grace_deadline_monotonic_ns",grace);equal(c,"deadline_monotonic_ns",deadline);
    }
    private static void exactKeys(JSONObject o,Set<String> expected)throws IOException{
        need(o!=null,"direct-force object missing");Set<String> keys=new HashSet<>();
        for(Iterator<String> i=o.keys();i.hasNext();)keys.add(i.next());
        need(keys.equals(expected),"direct-force exact keyset differs");
    }
    private static long integer(JSONObject o,String key)throws IOException{
        Object n=o.opt(key);need(n instanceof Integer||n instanceof Long,"direct-force typed integer: "+key);
        return ((Number)n).longValue();
    }
    private static void equal(JSONObject o,String key,long n)throws IOException{need(integer(o,key)==n,"direct-force "+key);}
    private static void string(JSONObject o,String key,String s)throws IOException{need(s!=null&&s.equals(o.opt(key)),"direct-force "+key);}
    private static void truth(JSONObject o,String key,boolean b)throws IOException{need(o.opt(key)==(b?Boolean.TRUE:Boolean.FALSE),"direct-force "+key);}
    private static void need(boolean ok,String reason)throws IOException{if(!ok)throw new IOException(reason);}
}
