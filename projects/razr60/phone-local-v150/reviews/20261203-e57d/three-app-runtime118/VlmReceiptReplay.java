package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Replays original serial VLM contracts and generation cleanup using actual SDK
 * classes. No live lease is constructed and no process/tool action is issued.
 * Historical frame currentness remains the original App's recorded observation;
 * this consumer does not claim that the frame is still current now. */
public final class VlmReceiptReplay {
    private static void need(boolean yes,String why){if(!yes)throw new IllegalArgumentException(why);}
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object v){need(v instanceof Map,"object evidence");return (Map<String,Object>)v;}
    @SuppressWarnings("unchecked") private static List<Object> list(Object v){need(v instanceof List,"array evidence");return (List<Object>)v;}
    private static String s(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof String,"string "+k);return (String)v;}
    private static long n(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Integer||v instanceof Long,"integer "+k);return ((Number)v).longValue();}
    private static int i(Map<String,Object> m,String k){long v=n(m,k);need(v>=0&&v<=Integer.MAX_VALUE,"int "+k);return (int)v;}
    private static boolean b(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Boolean,"boolean "+k);return (Boolean)v;}
    private static void same(Object a,Object c,String why){need(VlmResultContract.canonicalJson(a).equals(VlmResultContract.canonicalJson(c)),why);}
    private static byte[] read(Path root,String relative)throws Exception{
        Path p=root.resolve(relative).normalize();need(p.startsWith(root)&&p.toRealPath().equals(p)&&Files.isRegularFile(p)
                &&!Files.isSymbolicLink(p)&&Files.size(p)<=32L*1024*1024,"bounded original file");return Files.readAllBytes(p);
    }
    private static Map<String,Object> object(byte[] raw)throws Exception{return VlmResultContract.jsonObject(raw);}
    private static String relative(String original){
        String prefix="/data/user/0/org.trillionnium.hepta.local/files/";
        String other="/data/data/org.trillionnium.hepta.local/files/";
        String p=original.startsWith(prefix)?original.substring(prefix.length()):original.startsWith(other)?original.substring(other.length()):null;
        need(p!=null&&p.matches("runs/[0-9a-f]{32}/(?:[A-Za-z0-9_.-]+|(?:vlm|requests)/[0-9a-f]{32}/[A-Za-z0-9_.-]+)")
                &&!Arrays.asList(p.split("/")).contains(".."),"exact original private runtime reference");return p;
    }
    private static byte[] ref(Path root,Map<String,Object> row)throws Exception{
        need(row.keySet().equals(new TreeSet<String>(Arrays.asList("path","bytes","sha256"))),"complete immutable file reference");
        byte[] raw=read(root,relative(s(row,"path")));need(raw.length==n(row,"bytes")&&VlmResultContract.sha256(raw).equals(s(row,"sha256")),"original file reference hash");return raw;
    }
    private static Map<String,byte[]> members(Path root,Map<String,Object> entries,Set<String> names)throws Exception{
        need(entries.keySet().equals(names),"complete input/sidecar membership");Map<String,byte[]> out=new LinkedHashMap<String,byte[]>();
        for(String name:names){Map<String,Object> row=map(entries.get(name));need(s(row,"path").endsWith("/"+name),"exact member file");out.put(name,ref(root,row));}return out;
    }
    private static void codeSource(Class<?> c,Path sdk)throws Exception{
        need(c.getProtectionDomain().getCodeSource()!=null&&Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(sdk),"actual SDK CodeSource: "+c.getName());
    }
    private static Map<String,Object> cleanup(Path root,Map<String,Object> app,WorkerGenerationProof.Identity identity)throws Exception{
        Map<String,Object> c=map(app.get("generation_cleanup"));
        need("hepta.worker-generation.app-cleanup.v1".equals(c.get("schema"))&&b(c,"direct_process_exit_observed")
                &&b(c,"cleanup_known")&&b(c,"generation_unforced")&&b(c,"descendant_force_known")&&!b(c,"descendant_force_used")
                &&b(c,"helper_started")&&b(c,"helper_exit_observed")&&n(c,"helper_exit_code")==0
                &&!b(c,"helper_force_destroy_sent")&&!b(c,"helper_currently_alive")&&!b(c,"automatic_retry")&&c.get("error")==null,
                "complete unforced App generation cleanup");
        byte[] raw=read(root,relative(s(c,"native_receipt_file")));need(VlmResultContract.sha256(raw).equals(s(c,"native_receipt_sha256")),"actual cleanup raw hash");
        Map<String,Object> nativeResult=object(raw);same(nativeResult,c.get("native_cleanup"),"complete embedded cleanup bytes");
        JSONObject bound=WorkerGenerationProof.bindCleanup(identity,s(c,"cleanup_nonce"),n(c,"submitted_monotonic_ns"),n(c,"deadline_monotonic_ns"),
                n(c,"finisher_submitted_monotonic_ns"),n(c,"finisher_deadline_monotonic_ns"),new JSONObject(nativeResult),
                b(c,"helper_exit_observed"),i(c,"helper_exit_code"),b(c,"helper_force_destroy_sent"));
        same(object(bound.toString().getBytes(StandardCharsets.UTF_8)),nativeResult,"actual SDK complete cleanup replay");
        need(n(nativeResult,"term_attempts")==0&&n(nativeResult,"kill_attempts")==0,"no forced descendant termination accepted");
        return c;
    }
    private static Map<String,Object> one(Path root,Map<String,Object> row,Map<String,Object> taskOwner,String task,String taskGeneration)throws Exception{
        need("hepta.vlm.serial-generation-summary.v1".equals(row.get("schema"))&&task.equals(row.get("task_id"))
                &&taskGeneration.equals(row.get("task_generation")),"same original serial VLM task");
        for(String k:Arrays.asList("process_started","process_exit_observed","cleanup_known","native_contract_valid","success_callback_returned"))need(b(row,k),"serial request "+k);
        need(n(row,"actual_exit_code")==0&&row.get("delivery_rejection")==null,"normal0 accepted original callback");
        byte[] appRaw=ref(root,map(row.get("app_receipt"))),deliveryRaw=ref(root,map(row.get("delivery_receipt")));
        Map<String,Object> app=object(appRaw),delivery=object(deliveryRaw);
        need("hepta.vlm.app-request.v1".equals(app.get("schema"))&&"hepta.vlm.request-delivery.v1".equals(delivery.get("schema")),"actual App request/delivery protocols");
        for(String k:Arrays.asList("task_id","task_generation","generation","request_id","scope_token","owner_sha256","observation_id","background_generation")){
            same(app.get(k),row.get(k),"aggregate/request "+k);same(delivery.get(k),row.get(k),"delivery/request "+k);}
        for(String k:Arrays.asList("process_started","process_exit_observed","cleanup_known","native_contract_valid","serial_generations"))need(b(app,k),"App original "+k);
        need(n(app,"actual_exit_code")==0&&list(app.get("validation_errors")).isEmpty()&&app.get("failure")==null,"original App accepted normal0");
        for(String k:Arrays.asList("timeout_observed","log_limit_observed","image_transformed_by_app","automatic_retry","automatic_restart","automatic_device_fallback","external_model","actions_dispatched","business_completion_verified"))need(!b(app,k),"App boundary "+k);
        need(n(app,"context_tokens")==8192&&n(app,"threads")==4&&"HTP0".equals(app.get("lm_device_requested"))&&"GPUOpenCL".equals(app.get("vision_device_requested")),"actual VLM routing");
        need(b(delivery,"success_admitted")&&b(delivery,"cleanup_known")&&!b(delivery,"model_output_dispatched")
                &&!b(delivery,"callback_already_delivered")&&delivery.get("failure")==null
                &&VlmResultContract.sha256(appRaw).equals(delivery.get("app_receipt_sha256")),"same actual admitted delivery");
        Map<String,Object> cancelled=map(app.get("cancellation"));need(!b(cancelled,"requested")&&n(cancelled,"term_destroy_attempts")==0
                &&n(cancelled,"force_destroy_attempts")==0&&cancelled.get("signal_error")==null,"no cancellation or forced exit");
        Map<String,byte[]> inputs=members(root,map(app.get("original_inputs")),VlmResultContract.requiredOriginalInputNames());
        Map<String,byte[]> sidecars=members(root,map(app.get("native_sidecars")),VlmResultContract.requiredSidecarNames());
        byte[] originalOwner=ref(root,map(app.get("original_task_owner")));
        need(Arrays.equals(originalOwner,s(taskOwner,"instruction").getBytes(StandardCharsets.UTF_8)),"exact original task owner bytes");
        Map<String,Object> frame=object(inputs.get("owner.json")),nativeResult=object(sidecars.get("native-result.json"));
        same(nativeResult,app.get("native_receipt"),"all embedded native receipt fields");
        need(Arrays.equals(ref(root,map(row.get("native_receipt"))),sidecars.get("native-result.json")),"same aggregate native receipt");
        String generation=s(row,"generation"),request=s(row,"request_id"),token=s(row,"scope_token");
        need(i(nativeResult,"app_uid")==10481&&integerDisplay(frame)>1&&s(taskOwner,"instruction_utf8_sha256").equals(frame.get("task_owner_sha256")),"installed ordinary UID and owned virtual display");
        WorkerGenerationProof.Expected owner=new WorkerGenerationProof.Expected(task,generation,token,s(nativeResult,"boot_id"),10481,
                n(nativeResult,"app_pid"),n(nativeResult,"app_start_ticks"));
        WorkerGenerationProof.Identity identity=WorkerGenerationProof.identity(inputs.get("worker-generation.identity"),owner);
        Map<String,Object> clean=cleanup(root,app,identity);same(clean,row.get("generation_cleanup"),"aggregate original cleanup binding");
        VlmResultContract.Lifecycle lifecycle=new VlmResultContract.Lifecycle(b(app,"process_exit_observed"),b(clean,"cleanup_known"),b(clean,"generation_unforced"),
                b(nativeResult,"parent_verified_after"),b(nativeResult,"scope_unchanged_after")&&b(app,"native_contract_valid"),b(cancelled,"requested"));
        VlmResultContract.Expected expected=new VlmResultContract.Expected(task,generation,request,token,10481,i(nativeResult,"app_pid"),(int)identity.leaderPid,
                n(nativeResult,"app_start_ticks"),identity.leaderStart,s(nativeResult,"boot_id"),VlmResultContract.named(s(app,"profile")),inputs,frame,originalOwner,
                n(app,"finished_monotonic_ns"),lifecycle);
        List<String> errors=VlmResultContract.verify(nativeResult,sidecars,expected,i(app,"actual_exit_code"));need(errors.isEmpty(),"actual SDK VLM contract: "+errors);
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("request_id",request);out.put("worker_generation",generation);
        out.put("observation_id",frame.get("observation_id"));out.put("display_id",frame.get("display_id"));out.put("background_generation",frame.get("background_generation"));
        out.put("native_contract_verified",true);out.put("cleanup_replayed_with_actual_sdk",true);out.put("raw_sha256",VlmResultContract.sha256(sidecars.get("raw.txt")));
        out.put("profile",app.get("profile"));out.put("prompt_tokens",nativeResult.get("prompt_tokens"));out.put("image_tokens",nativeResult.get("image_tokens"));
        out.put("frame_currentness_provenance","original controller acceptance and native parent/scope records; no current live lease asserted");
        out.put("model_frame_to_business_observation_join_required",true);out.put("business_qualified",false);return out;
    }
    private static long integerDisplay(Map<String,Object> frame){return n(frame,"display_id");}
    public static void main(String[] args)throws Exception{
        need(args.length==3,"collection root, actual SDK, create-only output");Path root=Paths.get(args[0]).toRealPath(),sdk=Paths.get(args[1]).toRealPath(),out=Paths.get(args[2]);
        for(Class<?> c:new Class<?>[]{VlmResultContract.class,WorkerGenerationProof.class})codeSource(c,sdk);
        Map<String,Object> owner=object(read(root,"task/owner.json")),finalResult=object(read(root,"task/result.json")),session=map(finalResult.get("model_session"));
        String task=s(owner,"task_id"),generation=s(session,"worker_generation");need(task.matches("[0-9a-f]{32}")&&generation.matches("[0-9a-f]{32}"),"actual task/reservation IDs");
        need(task.equals(finalResult.get("task_id"))&&task.equals(session.get("task_id"))&&!b(finalResult,"external_model")
                &&VlmResultContract.sha256(s(owner,"instruction").getBytes(StandardCharsets.UTF_8)).equals(s(owner,"instruction_utf8_sha256")),"original owner/final session");
        byte[] aggregateRaw=read(root,"runs/"+generation+"/vlm-task-terminal.json");Map<String,Object> aggregate=object(aggregateRaw);
        need("hepta.vlm.task-aggregate.v1".equals(aggregate.get("schema"))&&task.equals(aggregate.get("task_id"))
                &&generation.equals(aggregate.get("task_generation"))&&VlmResultContract.sha256(aggregateRaw).equals(session.get("app_receipt_sha256")),"actual aggregate bound to controller final");
        for(String k:Arrays.asList("process_started","all_started_process_exits_observed","cleanup_known","all_request_bindings_valid","serial_generations"))need(b(aggregate,k),"aggregate "+k);
        for(String k:Arrays.asList("cancel_requested","native_task_session_receipt_fabricated","automatic_retry","automatic_restart","cross_task_reuse","external_model","business_completion_verified"))need(!b(aggregate,k),"aggregate boundary "+k);
        need(n(aggregate,"aggregate_exit_code")==0&&n(session,"exit_code")==0&&b(session,"process_started")
                &&b(session,"process_exit_observed")&&b(session,"receipt_valid"),"actual aggregate normal0");
        ref(root,map(aggregate.get("original_pending")));List<Object> requests=list(aggregate.get("requests"));need(!requests.isEmpty()&&requests.size()<=64,"bounded complete request membership");
        JSONArray rows=new JSONArray();Set<String> seen=new TreeSet<String>();
        for(Object x:requests){Map<String,Object> r=map(x);need(seen.add(s(r,"request_id"))&&seen.add(s(r,"generation")),"distinct serial generations/requests");rows.put(new JSONObject(one(root,r,owner,task,generation)));}
        JSONObject result=new JSONObject().put("schema","hepta.actual-sdk-vlm-receipt-replay.v1").put("task_id",task).put("task_generation",generation)
                .put("all_native_contracts_and_cleanup_verified",true).put("requests",rows).put("phone_operations",0).put("action_authority_created",false)
                .put("business_qualified",false).put("android_ports",new JSONArray()).put("production_sdk_sha256",VlmResultContract.sha256(Files.readAllBytes(sdk)));
        Files.write(out,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);System.out.println(result.toString());
    }
}
