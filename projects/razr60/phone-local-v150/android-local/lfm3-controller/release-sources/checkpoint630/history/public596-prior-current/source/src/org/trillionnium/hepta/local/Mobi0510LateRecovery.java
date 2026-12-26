package org.trillionnium.hepta.local;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read-only bindings for a new user Stop after an already failed Mobi finisher.
 * This never changes an inference deadline or converts failed business history.
 */
final class Mobi0510LateRecovery {
    static final long WINDOW_NANOS=8000000000L;
    static int exited(Process original)throws Exception{
        need(original!=null&&original.waitFor(0,java.util.concurrent.TimeUnit.NANOSECONDS)
                &&!original.isAlive(),"original held Process exit remains unknown");
        return original.exitValue();
    }
    static void window(long submitted,long deadline,long now)throws IOException{
        need(submitted>0&&deadline>submitted&&deadline-submitted==WINDOW_NANOS
                &&now>=submitted&&now<deadline,"retained recovery window expired or changed");
    }
    static long original(Mobi0510Contract.Task task,String logical,String token,String[] requestIds,boolean[] accepted,
            byte[] aggregate,byte[] worker,byte[] pending,byte[] business)throws Exception{
        need(task!=null&&WorkerGenerationProof.id(logical)&&WorkerGenerationProof.id(token)&&requestIds!=null&&accepted!=null
                &&requestIds.length==accepted.length&&requestIds.length>0
                &&requestIds.length<=Mobi0510Contract.MAX_REQUESTS,"original retained task required");
        Map<String,Object> a=MobiMindContract.jsonObject(aggregate),w=MobiMindContract.jsonObject(worker),
                p=MobiMindContract.jsonObject(pending),b=MobiMindContract.jsonObject(business);
        common(a,task,logical,"hepta.mobi0510.app-task-terminal.v1");
        common(w,task,logical,"hepta.mobi0510.app-worker-terminal.v1");
        // beginTask publishes this before the first bound observation supplies a display.
        eq(p,"schema","hepta.mobi0510.app-task-pending.v1");eq(p,"task_id",task.taskId);model(p,task);
        eq(p,"worker_generation",task.generation);eq(p,"logical_task_generation",logical);eq(p,"scope_token",token);
        need(integer(p.get("app_uid"))==task.uid&&integer(p.get("display_id"))==0
                &&p.containsKey("display_lease_sha256")&&p.get("display_lease_sha256")==null,"original pre-observation reservation differs");
        eq(a,"cleanup_known",Boolean.FALSE);eq(a,"native_contract_valid",Boolean.FALSE);
        eq(a,"process_started",Boolean.TRUE);eq(a,"business_completion_verified",Boolean.FALSE);
        eq(a,"external_model_used",Boolean.FALSE);eq(a,"automatic_retry",Boolean.FALSE);
        eq(a,"automatic_restart",Boolean.FALSE);eq(w,"cleanup_known",Boolean.FALSE);
        eq(w,"process_started",Boolean.TRUE);eq(w,"external_model_used",Boolean.FALSE);
        eq(p,"external_model_used",Boolean.FALSE);eq(p,"automatic_retry",Boolean.FALSE);
        String root="/data/data/org.trillionnium.hepta.local/files/runs/";
        ref(a.get("original_pending"),root+logical+"/mobi0510-task-pending.json",pending);
        ref(a.get("worker_terminal"),root+task.generation+"/mobi0510-worker-terminal.json",worker);
        eq(b,"task_id",task.taskId);eq(b,"status","blocked");eq(b,"cleanup_known",Boolean.FALSE);
        eq(b,"external_model",Boolean.FALSE);eq(b,"completion_verified",Boolean.FALSE);
        Map<String,Object> session=map(b.get("model_session"));
        eq(session,"worker_generation",task.generation);eq(session,"process_started",Boolean.TRUE);
        eq(session,"receipt_valid",Boolean.FALSE);eq(session,"app_receipt_sha256",Mobi0510Contract.hash(aggregate));
        long began=integer(a.get("finisher_submitted_monotonic_ns")),end=integer(a.get("finisher_deadline_monotonic_ns"));
        need(began>0&&end>began&&end-began<=44000000000L,"original failed finisher clock invalid");
        need(integer(w.get("finisher_submitted_monotonic_ns"))==began
                &&integer(w.get("finisher_deadline_monotonic_ns"))==end,"original failed finisher clocks differ");
        Object rows=a.get("requests");need(rows instanceof List&&((List<?>)rows).size()==requestIds.length,"original request count differs");
        Set<String> seen=new HashSet<String>();
        for(int i=0;i<requestIds.length;i++){
            need(WorkerGenerationProof.id(requestIds[i])&&seen.add(requestIds[i]),"original request identity differs");
            Map<String,Object> r=map(((List<?>)rows).get(i));eq(r,"request_id",requestIds[i]);
            need(integer(r.get("request_sequence"))==i+1,"original request order differs");
            eq(r,"accepted",Boolean.valueOf(accepted[i]));
        }
        return end;
    }
    static void scope(OwnedGenerationScope.Cleanup cleanup,WorkerGenerationProof.Identity identity,
            long submitted,long deadline,long now)throws IOException{
        window(submitted,deadline,now);need(cleanup!=null&&cleanup.known&&identity!=null,"complete original generation proof required");
        org.json.JSONObject v=cleanup.evidence;WorkerGenerationProof.Expected e=identity.expected;
        need("hepta.worker-generation.app-cleanup.v1".equals(v.opt("schema"))
                &&e.task.equals(v.opt("task_id"))&&e.generation.equals(v.opt("worker_generation"))
                &&e.token.equals(v.opt("scope_token"))&&e.boot.equals(v.opt("boot_id"))
                &&identity.sha256.equals(v.opt("identity_sha256"))
                &&v.opt("direct_process_exit_observed")==Boolean.TRUE&&v.opt("cleanup_known")==Boolean.TRUE
                &&integer(v.opt("app_uid"))==e.uid&&integer(v.opt("app_pid"))==e.appPid
                &&integer(v.opt("app_start_ticks"))==e.appStart
                &&integer(v.opt("finisher_submitted_monotonic_ns"))==submitted
                &&integer(v.opt("finisher_deadline_monotonic_ns"))==deadline,
                "retained generation proof owner/window differs");
    }
    private static void common(Map<String,Object> v,Mobi0510Contract.Task t,String logical,String schema)throws IOException{
        eq(v,"schema",schema);eq(v,"task_id",t.taskId);eq(v,"worker_generation",t.generation);model(v,t);
        eq(v,"logical_task_generation",logical);eq(v,"display_lease_sha256",t.leaseSha);
        need(integer(v.get("app_uid"))==t.uid&&integer(v.get("display_id"))==t.displayId,"original App/display differs");
    }
    private static void model(Map<String,Object> value,Mobi0510Contract.Task task)throws IOException{
        eq(value,"model_profile",task.descriptor.profile.id);eq(value,"source_commit",Mobi0510Pins.SOURCE_COMMIT);
        eq(value,"model_source_commit",task.descriptor.modelSourceCommit);
    }
    private static void ref(Object value,String path,byte[] bytes)throws IOException{
        Map<String,Object> r=map(value);need(r.size()==3,"original reference field set differs");
        eq(r,"path",path);eq(r,"sha256",Mobi0510Contract.hash(bytes));need(integer(r.get("bytes"))==bytes.length,"original reference size differs");
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object value)throws IOException{
        need(value instanceof Map,"original evidence object required");return (Map<String,Object>)value;
    }
    private static void eq(Map<String,Object> value,String key,Object expected)throws IOException{
        need(expected.equals(value.get(key)),"original binding differs: "+key);
    }
    private static long integer(Object value){return value instanceof Integer||value instanceof Long?((Number)value).longValue():Long.MIN_VALUE;}
    private static void need(boolean condition,String error)throws IOException{if(!condition)throw new IOException(error);}
}
