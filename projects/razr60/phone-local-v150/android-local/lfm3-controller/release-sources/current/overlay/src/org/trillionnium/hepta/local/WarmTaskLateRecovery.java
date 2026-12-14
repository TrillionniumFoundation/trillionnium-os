package org.trillionnium.hepta.local;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** One explicit Stop observes a completed, failed warm finisher again.
 * The original failed cleanup and business history are never changed. */
final class WarmTaskLateRecovery {
    static long windowNanos(boolean warmNpu){
        return TimeUnit.MILLISECONDS.toNanos(OwnedWorkerCancellation.FINISH_FUTURE_MILLIS
                +(warmNpu?OwnedWorkerCancellation.WARM_NPU_PREFILL_GRACE_MILLIS
                -OwnedWorkerCancellation.COOPERATIVE_GRACE_MILLIS:0));
    }
    static void window(long submitted,long deadline,long now,boolean warmNpu)throws IOException{
        need(submitted>0&&deadline>submitted&&deadline-submitted==windowNanos(warmNpu)
                &&now>=submitted&&now<deadline,"new explicit warm recovery window expired or differs");
    }
    static int exited(Process original)throws Exception{
        need(original!=null&&original.waitFor(0,TimeUnit.NANOSECONDS)&&!original.isAlive(),
                "original held warm Process exit remains unknown");
        return original.exitValue();
    }
    static final class Original {
        final String task,generation,token,runtime,configuration;
        final Process process;
        final boolean warmNpu;
        final long submitted,deadline,appUid,appPid;
        final String failedCleanup,failedObservation,failedObservationSha;
        Original(String task,String generation,String token,String runtime,String configuration,Process process,
                boolean warmNpu,long submitted,long deadline,long appUid,long appPid,
                JSONObject failedCleanup,byte[] failedObservation)throws Exception{
            need(id(task)&&id(generation)&&id(token)&&id(runtime)&&hash(configuration)
                    &&appUid>0&&appPid>1&&failedCleanup!=null&&failedObservation!=null,
                    "original warm finisher identity unavailable");
            need(submitted>0&&deadline-submitted==windowNanos(warmNpu),"original finisher window differs");
            eq(failedCleanup,"task_id",task);eq(failedCleanup,"worker_generation",generation);
            eq(failedCleanup,"cleanup_known",Boolean.FALSE);
            eq(failedCleanup,"process_started",Boolean.valueOf(process!=null));
            this.task=task;this.generation=generation;this.token=token;this.runtime=runtime;
            this.configuration=configuration;this.process=process;this.warmNpu=warmNpu;
            this.submitted=submitted;this.deadline=deadline;this.appUid=appUid;this.appPid=appPid;
            this.failedCleanup=failedCleanup.toString();
            // This is the actual completed finisher's in-memory observation,
            // including a publication error if its original write/read failed.
            this.failedObservation=new String(failedObservation,StandardCharsets.UTF_8);
            new JSONObject(this.failedObservation);
            this.failedObservationSha=sha(failedObservation);
        }
    }
    interface Owner {
        /** Flags/held identities only; includes completed original Future,
         * no request, same three engine slots, cancellation drain and Process. */
        void requireCurrent()throws Exception;
        /** Actual original app-session file reference, or null if still absent. */
        JSONObject originalReceipt()throws Exception;
        /** Fresh original-scope absence proof, never inference or a new worker. */
        JSONObject generation(long submitted,long deadline)throws Exception;
        /** Create-only attempt file plus actual private-file readback. */
        byte[] publish(String nonce,byte[] body)throws Exception;
        /** Exact owner CAS under the existing admission gate; no IO in gate. */
        void release(long submitted,long deadline)throws Exception;
    }
    static final class Outcome {
        final String task,receiptSha,error;
        final boolean released;
        Outcome(String task,boolean released,String receiptSha,String error){
            this.task=task;this.released=released;this.receiptSha=receiptSha;this.error=error;
        }
    }
    /** Runs only on the original engine's serial worker, after the captured
     * Stop ticket drains. A live process remains retained without waiting or
     * restarting the original NPU cancellation clock. */
    static Outcome reconcile(Original original,Owner owner,long submitted,long deadline){
        String nonce=UUID.randomUUID().toString().replace("-","");
        JSONObject audit=new JSONObject(),oldReceipt=null,generation=null;
        boolean candidate=false,released=false;Integer exit=null;String receiptSha=null,error=null;
        try{
            window(submitted,deadline,System.nanoTime(),original.warmNpu);owner.requireCurrent();
            oldReceipt=owner.originalReceipt();
            JSONObject failed=new JSONObject(original.failedCleanup);
            Object expectedHash=failed.opt("receipt_sha256");
            if(expectedHash instanceof String){
                need(oldReceipt!=null,"original durable app-session receipt disappeared");
                eq(oldReceipt,"sha256",expectedHash);
            }
            if(original.process!=null){
                exit=exited(original.process);generation=owner.generation(submitted,deadline);
                scope(original,generation,submitted,deadline,System.nanoTime());
            }
            owner.requireCurrent();window(submitted,deadline,System.nanoTime(),original.warmNpu);
            sameReceipt(oldReceipt,owner.originalReceipt());
            if(original.process!=null)need(exit.intValue()==exited(original.process),"original warm exit code changed");
            candidate=true;
        }catch(Exception failure){
            if(failure instanceof InterruptedException)Thread.currentThread().interrupt();
            error=failure.getClass().getSimpleName()+": "+String.valueOf(failure.getMessage());
        }
        try{
            audit.put("schema","hepta.local-model.retained-recovery.v1").put("attempt_id",nonce)
                    .put("trigger","explicit_user_stop").put("task_id",original.task)
                    .put("worker_generation",original.generation).put("scope_token",original.token)
                    .put("runtime_generation",original.runtime).put("runtime_config_sha256",original.configuration)
                    .put("app_uid",original.appUid).put("app_pid",original.appPid)
                    .put("compute",original.warmNpu?"npu":"gpu")
                    .put("original_finisher_submitted_monotonic_ns",original.submitted)
                    .put("original_finisher_deadline_monotonic_ns",original.deadline)
                    .put("original_failed_cleanup",new JSONObject(original.failedCleanup))
                    .put("original_finisher_observation_utf8",original.failedObservation)
                    .put("original_finisher_observation_sha256",original.failedObservationSha)
                    .put("original_app_session_receipt",oldReceipt==null?JSONObject.NULL:oldReceipt)
                    .put("recovery_submitted_monotonic_ns",submitted).put("recovery_deadline_monotonic_ns",deadline)
                    .put("process_started",original.process!=null).put("process_exit_observed",exit!=null)
                    .put("exit_code",exit==null?JSONObject.NULL:exit)
                    .put("worker_generation_cleanup",generation==null?JSONObject.NULL:generation)
                    .put("cleanup_known",candidate).put("slot_release_record",false)
                    .put("business_completion_verified",false).put("original_failed_cleanup_changed",false)
                    .put("automatic_retry",false).put("automatic_restart",false).put("external_model_used",false)
                    .put("error",error==null?JSONObject.NULL:error);
            owner.requireCurrent();window(submitted,deadline,System.nanoTime(),original.warmNpu);
            byte[] body=audit.toString(2).getBytes(StandardCharsets.UTF_8);
            byte[] readback=owner.publish(nonce,body);
            need(Arrays.equals(body,readback),"fresh warm recovery receipt readback differs");
            receiptSha=sha(readback);
            if(candidate){
                owner.requireCurrent();window(submitted,deadline,System.nanoTime(),original.warmNpu);
                sameReceipt(oldReceipt,owner.originalReceipt());
                if(original.process!=null){
                    need(exit.intValue()==exited(original.process),"held Process exit changed before release");
                    scope(original,generation,submitted,deadline,System.nanoTime());
                }
                window(submitted,deadline,System.nanoTime(),original.warmNpu);
                owner.release(submitted,deadline);released=true;
            }
        }catch(Exception failure){
            if(failure instanceof InterruptedException)Thread.currentThread().interrupt();
            error=failure.getClass().getSimpleName()+": "+String.valueOf(failure.getMessage());
        }
        return new Outcome(original.task,released,receiptSha,error);
    }
    static void scope(Original original,JSONObject proof,long submitted,long deadline,long now)throws Exception{
        window(submitted,deadline,now,original.warmNpu);
        need(proof!=null,"fresh original generation evidence unavailable");
        eq(proof,"schema","hepta.worker-generation.app-cleanup.v1");
        eq(proof,"task_id",original.task);eq(proof,"worker_generation",original.generation);
        eq(proof,"scope_token",original.token);eq(proof,"direct_process_exit_observed",Boolean.TRUE);
        eq(proof,"cleanup_known",Boolean.TRUE);eq(proof,"helper_exit_observed",Boolean.TRUE);
        eq(proof,"helper_currently_alive",Boolean.FALSE);eq(proof,"helper_force_destroy_sent",Boolean.FALSE);
        number(proof,"app_uid",original.appUid);number(proof,"app_pid",original.appPid);
        number(proof,"helper_exit_code",0);number(proof,"finisher_submitted_monotonic_ns",submitted);
        number(proof,"finisher_deadline_monotonic_ns",deadline);
        need(hash(proof.optString("identity_sha256",null)),"original early generation identity unavailable");
    }
    private static void sameReceipt(JSONObject a,JSONObject b)throws IOException{
        need(a==null?b==null:b!=null&&a.toString().equals(b.toString()),"original app-session receipt changed");
    }
    static String sha(byte[] bytes)throws Exception{
        byte[] raw=MessageDigest.getInstance("SHA-256").digest(bytes);StringBuilder text=new StringBuilder(64);
        for(byte b:raw)text.append(String.format(java.util.Locale.US,"%02x",b&255));return text.toString();
    }
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    private static boolean hash(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static void eq(JSONObject value,String key,Object expected)throws IOException{
        need(expected.equals(value.opt(key)),"warm retained binding differs: "+key);
    }
    private static void number(JSONObject value,String key,long expected)throws IOException{
        Object v=value.opt(key);need((v instanceof Integer||v instanceof Long)&&((Number)v).longValue()==expected,
                "warm retained numeric binding differs: "+key);
    }
    static void need(boolean condition,String error)throws IOException{if(!condition)throw new IOException(error);}
}
