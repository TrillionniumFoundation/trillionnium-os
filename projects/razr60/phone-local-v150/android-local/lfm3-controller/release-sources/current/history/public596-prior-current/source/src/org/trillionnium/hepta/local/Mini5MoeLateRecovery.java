package org.trillionnium.hepta.local;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read-only bindings for a new user Stop after an already failed Mobi finisher.
 * This never changes an inference deadline or converts failed business history.
 */
final class Mini5MoeLateRecovery {
    static final long WINDOW_NANOS=8000000000L;
    static Map<String,Object> endObservation(Map<String,Object> base,LocalInference.TaskCleanup proof,
            String kind,String failure,long submitted,long deadline,long observed,boolean futureDone,
            Object aggregate,Object worker)throws Exception{
        need(base!=null&&proof!=null&&!proof.cleanupKnown
                &&("wait_failed".equals(kind)||"terminal_return".equals(kind))
                &&submitted>0&&deadline>submitted&&deadline-submitted<=44000000000L&&observed>=submitted,
                "original unknown end observation required");
        eq(base,"schema","hepta.minicpm5-moe15b.app-end-observation.v1");
        eq(base,"task_id",proof.taskId);eq(base,"worker_generation",proof.generation);
        need("wait_failed".equals(kind)?failure!=null&&!failure.isEmpty()&&failure.length()<=512:failure==null,
                "original wait failure differs");
        Map<String,Object> r=new java.util.LinkedHashMap<String,Object>(base);
        r.put("return_kind",kind);r.put("return_failure",failure);
        r.put("finisher_submitted_monotonic_ns",submitted);r.put("finisher_deadline_monotonic_ns",deadline);
        r.put("observed_monotonic_ns",observed);r.put("finisher_future_done",futureDone);
        r.put("returned_model_cleanup",MobiMindContract.jsonObject(GeneralAppResource.modelEvidence(proof).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        r.put("aggregate_at_return",aggregate);r.put("worker_terminal_at_return",worker);
        r.put("original_deadline_extended",false);r.put("automatic_retry",false);r.put("external_model_used",false);
        return r;
    }
    static int exited(Process original)throws Exception{
        need(original!=null&&original.waitFor(0,java.util.concurrent.TimeUnit.NANOSECONDS)
                &&!original.isAlive(),"original held Process exit remains unknown");
        return original.exitValue();
    }
    static void window(long submitted,long deadline,long now)throws IOException{
        need(submitted>0&&deadline>submitted&&deadline-submitted==WINDOW_NANOS
                &&now>=submitted&&now<deadline,"retained recovery window expired or changed");
    }
    static long original(Mini5MoeContract.Task task,String logical,String token,String[] requestIds,boolean[] accepted,
            byte[] aggregate,byte[] worker,byte[] pending,byte[] preparation,byte[] endObservation,byte[] business)throws Exception{
        need(task!=null&&WorkerGenerationProof.id(logical)&&WorkerGenerationProof.id(token)&&requestIds!=null&&accepted!=null
                &&requestIds.length==accepted.length
                &&requestIds.length<=Mini5MoeContract.MAX_REQUESTS,"original retained task required");
        Map<String,Object> a=MobiMindContract.jsonObject(aggregate),w=MobiMindContract.jsonObject(worker),
                p=MobiMindContract.jsonObject(pending),b=MobiMindContract.jsonObject(business),endRecord=MobiMindContract.jsonObject(endObservation);
        common(a,task,logical,"hepta.minicpm5-moe15b.app-task-terminal.v1");
        common(w,task,logical,"hepta.minicpm5-moe15b.app-worker-terminal.v1");
        common(endRecord,task,logical,"hepta.minicpm5-moe15b.app-end-observation.v1");
        // beginTask publishes this before the first bound observation supplies a display.
        eq(p,"schema","hepta.minicpm5-moe15b.app-task-pending.v1");eq(p,"task_id",task.taskId);model(p,task);
        eq(p,"worker_generation",task.generation);eq(p,"logical_task_generation",logical);eq(p,"scope_token",token);
        need(integer(p.get("app_uid"))==task.uid&&integer(p.get("display_id"))==0
                &&p.containsKey("display_lease_sha256")&&p.get("display_lease_sha256")==null,"original pre-observation reservation differs");
        need(a.get("cleanup_known") instanceof Boolean&&a.get("native_contract_valid") instanceof Boolean
                &&(!Boolean.FALSE.equals(a.get("cleanup_known"))||Boolean.FALSE.equals(a.get("native_contract_valid"))),
                "original aggregate cleanup facts malformed");
        eq(a,"process_started",Boolean.TRUE);eq(a,"business_completion_verified",Boolean.FALSE);
        eq(a,"external_model_used",Boolean.FALSE);eq(a,"automatic_retry",Boolean.FALSE);
        eq(a,"automatic_restart",Boolean.FALSE);
        need(w.get("cleanup_known") instanceof Boolean,"original worker cleanup fact missing");
        eq(w,"process_started",Boolean.TRUE);eq(w,"external_model_used",Boolean.FALSE);
        eq(p,"external_model_used",Boolean.FALSE);eq(p,"automatic_retry",Boolean.FALSE);
        String root="/data/data/org.trillionnium.hepta.local/files/runs/";
        ref(a.get("original_pending"),root+logical+"/minicpm5-moe15b-task-pending.json",pending);
        ref(a.get("worker_terminal"),root+task.generation+"/minicpm5-moe15b-worker-terminal.json",worker);
        eq(b,"schema","hepta.general-app-task-terminal.v1");eq(b,"task_id",task.taskId);
        eq(b,"model_profile",task.descriptor.profile.id);eq(b,"cleanup_known",Boolean.FALSE);
        eq(b,"external_model_used",Boolean.FALSE);
        need(integer(b.get("physical_input_count"))==0,"General terminal contains physical input");
        Object owner=b.get("owner_sha256"),generation=b.get("generation"),runtime=b.get("runtime_generation");
        need(owner instanceof String&&Mini5MoeContract.sha((String)owner)
                &&generation instanceof String&&((String)generation).matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                &&runtime instanceof String&&WorkerGenerationProof.id((String)runtime),
                "General original owner/runtime/background identity missing");
        StringBuilder lease=new StringBuilder("hepta.mobi047.display-binding.v1\n");
        for(String field:new String[]{task.taskId,(String)owner,(String)generation,Integer.toString(task.displayId)})
            lease.append(field.length()).append(':').append(field).append('\n');
        need(task.leaseSha.equals(Mini5MoeContract.hash(lease.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8))),
                "General terminal belongs to another held owner/display lease");
        need(b.get("goal_verified") instanceof Boolean&&b.get("tool_workflow_complete") instanceof Boolean
                &&b.get("model_reported_complete") instanceof Boolean,"General original business facts missing");
        // Original business facts remain unchanged, including an effect followed
        // by unknown cleanup. This method grants no business success.
        Map<String,Object> session=map(b.get("model_cleanup"));
        need(session.size()==8,"General model cleanup field set differs");
        eq(session,"task_id",task.taskId);eq(session,"generation",task.generation);
        eq(session,"cleanup_known",Boolean.FALSE);eq(session,"process_started",Boolean.TRUE);
        eq(session,"receipt_valid",Boolean.FALSE);
        Map<String,Object> returned=map(endRecord.get("returned_model_cleanup"));
        need(session.equals(returned),"General terminal differs from the original returned cleanup");
        Object kind=endRecord.get("return_kind"),why=endRecord.get("return_failure");
        need("terminal_return".equals(kind)||"wait_failed".equals(kind),"unknown original end path");
        need("wait_failed".equals(kind)?why instanceof String&&!((String)why).isEmpty()&&((String)why).length()<=512:why==null,
                "original wait failure differs");
        need(endRecord.get("finisher_future_done") instanceof Boolean
                &&session.get("process_exit_observed") instanceof Boolean&&session.containsKey("exit_code"),
                "original returned exit facts missing");
        Object receipt=session.get("receipt_sha256");
        need(Mini5MoeContract.hash(aggregate).equals(receipt)
                ||receipt==null&&"wait_failed".equals(kind),"unbound null or foreign original receipt");
        eq(endRecord,"original_deadline_extended",Boolean.FALSE);eq(endRecord,"automatic_retry",Boolean.FALSE);
        eq(endRecord,"external_model_used",Boolean.FALSE);
        Object atReturn=endRecord.get("aggregate_at_return"),workerAtReturn=endRecord.get("worker_terminal_at_return");
        if(atReturn!=null)ref(atReturn,root+task.generation+"/minicpm5-moe15b-task-terminal.json",aggregate);
        else need("wait_failed".equals(kind),"normal return lost its original aggregate");
        if(workerAtReturn!=null)ref(workerAtReturn,root+task.generation+"/minicpm5-moe15b-worker-terminal.json",worker);
        Map<String,Object> prep=MobiMindContract.jsonObject(preparation);
        common(prep,task,logical,"hepta.minicpm5-moe15b.app-preparation-pending.v1");
        eq(prep,"owner_sha256",owner);eq(prep,"background_generation",generation);
        for(String key:new String[]{"observation_captured","model_request_issued","model_output_dispatched"})
            eq(prep,key,Boolean.FALSE);
        long submitted=integer(prep.get("submitted_monotonic_ns")),deadline=integer(prep.get("deadline_monotonic_ns"));
        long elapsed=integer(prep.get("submitted_elapsed_ms")),until=integer(prep.get("deadline_elapsed_ms"));
        need(submitted>0&&deadline>submitted&&deadline-submitted<=90000000000L
                &&elapsed>=0&&until>elapsed&&until-elapsed<=90000
                &&until<=integer(prep.get("original_task_deadline_elapsed_ms")),
                "original bounded preparation clocks differ");
        Object prepared=a.get("preparation_originals");
        need(prepared instanceof List&&!((List<?>)prepared).isEmpty()&&((List<?>)prepared).size()<=16,
                "original preparation references absent");
        int found=0;
        for(Object item:(List<?>)prepared){
            Map<String,Object> r=map(item);
            if((root+task.generation+"/minicpm5-moe15b-preparation-pending.json").equals(r.get("path"))){
                ref(item,root+task.generation+"/minicpm5-moe15b-preparation-pending.json",preparation);found++;
            }
        }
        need(found==1,"original preparation must occur exactly once");
        long began=integer(a.get("finisher_submitted_monotonic_ns")),end=integer(a.get("finisher_deadline_monotonic_ns"));
        need(began>0&&end>began&&end-began<=44000000000L,"original failed finisher clock invalid");
        need(integer(endRecord.get("finisher_submitted_monotonic_ns"))==began
                &&integer(endRecord.get("finisher_deadline_monotonic_ns"))==end
                &&integer(endRecord.get("observed_monotonic_ns"))>=began,
                "original returned cleanup clocks differ");
        if(Boolean.TRUE.equals(a.get("cleanup_known")))need("wait_failed".equals(kind)
                ||integer(endRecord.get("observed_monotonic_ns"))>=end,
                "published known aggregate lacks an original expired/failed wait");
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
    private static void common(Map<String,Object> v,Mini5MoeContract.Task t,String logical,String schema)throws IOException{
        eq(v,"schema",schema);eq(v,"task_id",t.taskId);eq(v,"worker_generation",t.generation);model(v,t);
        eq(v,"logical_task_generation",logical);eq(v,"display_lease_sha256",t.leaseSha);
        need(integer(v.get("app_uid"))==t.uid&&integer(v.get("display_id"))==t.displayId,"original App/display differs");
    }
    private static void model(Map<String,Object> value,Mini5MoeContract.Task task)throws IOException{
        eq(value,"model_profile",task.descriptor.profile.id);eq(value,"source_commit",Mini5MoePins.SOURCE_COMMIT);
        eq(value,"model_source_commit",task.descriptor.modelSourceCommit);
    }
    private static void ref(Object value,String path,byte[] bytes)throws IOException{
        Map<String,Object> r=map(value);need(r.size()==3,"original reference field set differs");
        eq(r,"path",path);eq(r,"sha256",Mini5MoeContract.hash(bytes));need(integer(r.get("bytes"))==bytes.length,"original reference size differs");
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
