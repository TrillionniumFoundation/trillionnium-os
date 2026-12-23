package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pure IPC/receipt binding. Model text never grants an Android action here. */
public final class Mini5MoeContract {
    private Mini5MoeContract() {}
    public static final String CONTROL="hepta.minicpm5-moe15b.control.v1",REQUEST="hepta.minicpm5-moe15b.request.v1";
    public static final int FRAME_LIMIT=4096,MAX_REQUESTS=64;
    public static final class Task {
        public final String taskId,generation,leaseSha,runtimeSha;
        public final int uid,parentPid,displayId;
        final Mini5MoeWorkerDescriptor descriptor;
        private volatile Mini5MoeRuntimePlan memoryPlan;
        synchronized void bindPlan(Mini5MoeRuntimePlan plan){
            need(plan!=null&&memoryPlan==null,"one original READY memory plan required");memoryPlan=plan;
        }
        Mini5MoeRuntimePlan observedPlan(){return memoryPlan;}
        Mini5MoeRuntimePlan plan(){Mini5MoeRuntimePlan p=memoryPlan;need(p!=null,"original validated READY required before RUN");return p;}
        public Task(String task,String generation,int uid,int parentPid,int display,String lease,String runtime){
            this(Mini5MoeWorkerDescriptor.MINICPM5_MOE15B,task,generation,uid,parentPid,display,lease,runtime);
        }
        Task(Mini5MoeWorkerDescriptor descriptor,String task,String generation,int uid,int parentPid,int display,String lease,String runtime){
            need(descriptor!=null&&Mini5MoeWorkerDescriptor.forProfile(descriptor.profile)==descriptor,"closed model descriptor required");
            this.descriptor=descriptor;
            need(id(task)&&id(generation)&&!task.equals(generation)&&uid>=10000&&parentPid>1
                    &&display>1&&sha(lease)&&sha(runtime),"complete private task/display identity required");
            taskId=task;this.generation=generation;this.uid=uid;this.parentPid=parentPid;
            displayId=display;leaseSha=lease;runtimeSha=runtime;
        }
        Map<String,Object> control(String op){
            Map<String,Object> value=new LinkedHashMap<String,Object>();
            value.put("schema",descriptor.controlSchema);value.put("op",op);value.put("task_id",taskId);
            value.put("worker_generation",generation);return value;
        }
        void common(Map<String,Object> value,String schema){
            eq(value,"schema",schema);eq(value,"task_id",taskId);eq(value,"worker_generation",generation);
        }
        void pinned(Map<String,Object> value){
            eq(value,"source_commit",Mini5MoePins.SOURCE_COMMIT);
            eq(value,"model_source_commit",descriptor.modelSourceCommit);
            eq(value,"model_manifest_sha256",descriptor.modelManifestSha256);
            eq(value,"runtime_manifest_sha256",runtimeSha);
        }
    }
    public static final class Request {
        public final Task task;public final String requestId,observationSha,grammarSha,promptSha,systemSha;
        public final String toolDialogueSha,controllerGrammarSha;
        final String memoryPlanSha;
        public final int sequence,maximumTokens;public final long timeoutMillis;
        public Request(Task task,String request,int sequence,String observation,byte[] prompt,byte[] system,
                byte[] grammar,int maximum,long timeout){
            this(task,request,sequence,observation,prompt,system,grammar,maximum,timeout,null,null);
        }
        /** The retained overload rejects transport originals outside the MiniCPM descriptor. */
        public Request(Task task,String request,int sequence,String observation,byte[] prompt,byte[] system,
                byte[] grammar,int maximum,long timeout,byte[] toolDialogue,byte[] controllerGrammar){
            need(task!=null&&id(request)&&!request.equals(task.taskId)&&!request.equals(task.generation)
                    &&sequence>=1&&sequence<=MAX_REQUESTS&&sha(observation)
                    &&maximum>=1&&maximum<=2048&&timeout>=1&&timeout<=600000,"bounded original request required");
            text(prompt,256*1024);text(system,128*1024);text(grammar,64*1024);
            this.task=task;memoryPlanSha=task.plan().sha256;requestId=request;this.sequence=sequence;observationSha=observation;
            promptSha=hash(prompt);systemSha=hash(system);grammarSha=hash(grammar);
            maximumTokens=maximum;timeoutMillis=timeout;
            need(toolDialogue==null&&controllerGrammar==null,"MiniCPM adaptive worker accepts no Qwen4 transport originals");
            toolDialogueSha=null;controllerGrammarSha=null;
        }
        public Map<String,Object> message(){
            Map<String,Object> value=task.control("run");value.put("request_id",requestId);
            value.put("request_sequence",sequence);value.put("observation_sha256",observationSha);
            value.put("grammar_sha256",grammarSha);value.put("display_id",task.displayId);
            value.put("display_lease_sha256",task.leaseSha);value.put("prompt_sha256",promptSha);
            value.put("system_sha256",systemSha);value.put("max_tokens",maximumTokens);
            value.put("timeout_ms",timeoutMillis);
            if(toolDialogueSha!=null){value.put("tool_dialogue_sha256",toolDialogueSha);value.put("controller_grammar_sha256",controllerGrammarSha);}
            return value;
        }
    }
    public static Map<String,Object> frame(byte[] bytes)throws Exception{
        need(bytes!=null&&bytes.length>0&&bytes.length<=FRAME_LIMIT,"bounded control frame required");
        return MobiMindContract.jsonObject(bytes);
    }
    public static void ready(Map<String,Object> value,Task task,long workerPid){
        exact(value,"schema op task_id worker_generation pid app_uid display_id display_lease_sha256 context_tokens source_commit model_source_commit model_manifest_sha256 runtime_manifest_sha256 trained_top_k bank batch ubatch context_checkpoints cache_slots prompt_cache_ram_mib minimum_available_bytes scope_entered memory_plan memory_plan_sha256");
        task.common(value,task.descriptor.controlSchema);task.pinned(value);eq(value,"op","ready");
        need(workerPid>1&&workerPid<=Integer.MAX_VALUE&&workerPid!=task.parentPid,"actual scoped child identity required");
        number(value,"pid",workerPid);number(value,"app_uid",task.uid);number(value,"display_id",task.displayId);
        eq(value,"display_lease_sha256",task.leaseSha);number(value,"context_tokens",8192);
        Mini5MoeRuntimePlan plan=Mini5MoeRuntimePlan.require(value.get("memory_plan"),value.get("memory_plan_sha256"));
        number(value,"trained_top_k",16);number(value,"bank",160);number(value,"batch",512);number(value,"ubatch",plan.ubatch);number(value,"context_checkpoints",0);number(value,"cache_slots",plan.cacheSlots);number(value,"prompt_cache_ram_mib",0);
        number(value,"minimum_available_bytes",task.descriptor.runtimeAvailableBytes);eq(value,"scope_entered",Boolean.TRUE);
        task.bindPlan(plan);
    }
    public static void done(Map<String,Object> value,Request request,byte[] receipt,byte[] raw,long total,long generated){
        exact(value,"schema op task_id worker_generation request_id request_sequence status receipt_sha256 raw_sha256 prompt_tokens generated_tokens");
        request.task.common(value,request.task.descriptor.controlSchema);eq(value,"op","done");eq(value,"status","completed");
        eq(value,"request_id",request.requestId);number(value,"request_sequence",request.sequence);
        eq(value,"receipt_sha256",hash(receipt));eq(value,"raw_sha256",hash(raw));
        number(value,"prompt_tokens",total);number(value,"generated_tokens",generated);
    }
    /** Sidecar hashes are checked against bytes read from held, private paths by the adapter. */
    public static Map<String,Object> receipt(byte[] bytes,Request request,long workerPid,
            byte[] raw,byte[] formatted,byte[] inputIds)throws Exception{
        need(bytes!=null&&bytes.length>0&&bytes.length<=65536,"bounded native receipt required");
        Map<String,Object> value=MobiMindContract.jsonObject(bytes);
        Map<String,Object> original=request.message();original.remove("op");original.put("schema",request.task.descriptor.requestSchema);
        Set<String> fields=new HashSet<String>(original.keySet());fields.addAll(Arrays.asList(
                ("source_commit model_source_commit model_manifest_sha256 runtime_manifest_sha256 app_uid worker_pid context_tokens context_checkpoints "
                +"formatted_prompt_sha256 input_ids_sha256 total_prompt_tokens prompt_tokens_evaluated generated_tokens raw_sha256 "
                +"ttft_ms prompt_ms decode_ms inference_complete request_committed native_action_authorized "
                +"all_input_fds_unchanged model_fds_unchanged runtime_fds_unchanged prompt_truncated prompt_cache_reused").split(" ")));
        fields.add("memory_plan_sha256");
        need(value.keySet().equals(fields),"native receipt field set differs");
        for(Map.Entry<String,Object> field:original.entrySet()){
            if(field.getValue() instanceof Number)number(value,field.getKey(),((Number)field.getValue()).longValue());
            else eq(value,field.getKey(),field.getValue());
        }
        request.task.pinned(value);number(value,"app_uid",request.task.uid);number(value,"worker_pid",workerPid);
        need(request.memoryPlanSha.equals(request.task.plan().sha256),"original READY memory plan changed");
        eq(value,"memory_plan_sha256",request.memoryPlanSha);
        number(value,"context_tokens",8192);number(value,"context_checkpoints",0);
        text(raw,1024*1024);text(formatted,512*1024);
        eq(value,"raw_sha256",hash(raw));eq(value,"formatted_prompt_sha256",hash(formatted));
        need(inputIds!=null&&inputIds.length>0&&inputIds.length<=128*1024,"bounded complete input IDs required");
        eq(value,"input_ids_sha256",hash(inputIds));
        byte[] prefix="{\"ids\":".getBytes(StandardCharsets.US_ASCII),suffix="}".getBytes(StandardCharsets.US_ASCII);
        byte[] wrapped=new byte[prefix.length+inputIds.length+suffix.length];
        System.arraycopy(prefix,0,wrapped,0,prefix.length);System.arraycopy(inputIds,0,wrapped,prefix.length,inputIds.length);
        System.arraycopy(suffix,0,wrapped,prefix.length+inputIds.length,suffix.length);
        Object ids=MobiMindContract.jsonObject(wrapped).get("ids");need(ids instanceof List,"complete token ID array required");
        List<?> tokens=(List<?>)ids;long total=integer(value.get("total_prompt_tokens"));
        need(total>0&&total<=8192&&tokens.size()==total&&total+request.maximumTokens+256<=8192,
                "full original prompt and generation must fit context without truncation");
        for(Object token:tokens)need(integer(token)>=0&&integer(token)<=Integer.MAX_VALUE,"invalid exact token ID");
        long evaluated=integer(value.get("prompt_tokens_evaluated")),generated=integer(value.get("generated_tokens"));
        need(evaluated==total,"cache-disabled request must evaluate its complete original prompt");
        need(generated>0&&generated<=request.maximumTokens,"bounded native output tokens required");
        for(String field:new String[]{"inference_complete","request_committed","all_input_fds_unchanged","model_fds_unchanged","runtime_fds_unchanged"})
            eq(value,field,Boolean.TRUE);
        for(String field:new String[]{"native_action_authorized","prompt_truncated","prompt_cache_reused"})eq(value,field,Boolean.FALSE);
        for(String field:new String[]{"ttft_ms","prompt_ms","decode_ms"}){
            Object timing=value.get(field);need(timing instanceof Number&&Double.isFinite(((Number)timing).doubleValue())
                    &&((Number)timing).doubleValue()>=0&&((Number)timing).doubleValue()<=request.timeoutMillis,
                    "native timing outside original request budget");
        }
        return value;
    }
    public static void terminalFrame(Map<String,Object> value,Task task,byte[] receipt,String status,String error){
        exact(value,"schema op task_id worker_generation status error receipt_sha256");task.common(value,task.descriptor.controlSchema);
        eq(value,"op","terminal");eq(value,"status",status);eq(value,"error",error);eq(value,"receipt_sha256",hash(receipt));
    }
    public static Map<String,Object> terminal(byte[] bytes,Task task,long workerPid,int sequence,int accepted,int exit)throws Exception{
        need(bytes!=null&&bytes.length>0&&bytes.length<=65536,"bounded original task terminal required");
        Map<String,Object> value=MobiMindContract.jsonObject(bytes);
        exact(value,"schema task_id worker_generation status error app_uid worker_pid display_id display_lease_sha256 source_commit model_source_commit model_manifest_sha256 runtime_manifest_sha256 last_request_sequence request_in_flight external_model_used requests_completed runtime_joined exit_code context_checkpoints minimum_system_available_bytes maximum_child_pss_bytes child_pss_readable memory_samples dsp_attributed_bytes_measured memory_threshold_is_not_peak_memory_proof automatic_retry automatic_resume native_action_authorized planner_applied memory_plan_sha256");
        task.common(value,task.descriptor.terminalSchema);task.pinned(value);
        number(value,"app_uid",task.uid);number(value,"worker_pid",workerPid);number(value,"display_id",task.displayId);
        eq(value,"display_lease_sha256",task.leaseSha);number(value,"last_request_sequence",sequence);number(value,"exit_code",exit);number(value,"context_checkpoints",0);
        long completed=integer(value.get("requests_completed"));need(completed>=accepted&&completed<=sequence,"terminal request count differs");
        Object status=value.get("status");need(status instanceof String&&value.get("error") instanceof String
                &&((String)value.get("error")).length()<=512,"bounded exact native terminal status required");
        need("closed".equals(status)&&exit==0&&completed==sequence&&accepted==sequence&&"".equals(value.get("error"))
                ||"cancelled".equals(status)&&exit==143||"failed".equals(status)&&exit!=0&&exit!=143,
                "terminal outcome differs from actual exit or completed request count");
        Mini5MoeRuntimePlan plan=task.observedPlan();
        need(value.get("planner_applied") instanceof Boolean&&value.get("memory_plan_sha256") instanceof String,
                "original native planner terminal fields required");
        if(plan!=null){eq(value,"planner_applied",Boolean.TRUE);eq(value,"memory_plan_sha256",plan.sha256);}
        else{
            need(!"closed".equals(status)&&sequence==0&&accepted==0&&completed==0,
                    "unobserved READY cannot prove a completed request or successful task");
            String claimed=(String)value.get("memory_plan_sha256");
            need(Boolean.TRUE.equals(value.get("planner_applied"))?sha(claimed):claimed.isEmpty(),
                    "pre-READY failure planner claim differs");
        }
        for(String key:new String[]{"runtime_joined","memory_threshold_is_not_peak_memory_proof"})eq(value,key,Boolean.TRUE);
        for(String key:new String[]{"request_in_flight","external_model_used","dsp_attributed_bytes_measured","automatic_retry","automatic_resume","native_action_authorized"})
            eq(value,key,Boolean.FALSE);
        long available=integer(value.get("minimum_system_available_bytes")),pss=integer(value.get("maximum_child_pss_bytes"));
        need(available>=0&&pss>=0&&integer(value.get("memory_samples"))>0&&value.get("child_pss_readable") instanceof Boolean,
                "actual bounded memory telemetry required");
        if(!Boolean.TRUE.equals(value.get("child_pss_readable")))need(pss==0,"unreadable PSS cannot be measured bytes");
        if("closed".equals(status))need(available>=task.descriptor.runtimeAvailableBytes,"closed task crossed minimum live reserve");
        return value;
    }
    public static byte[] json(Map<String,Object> value){
        StringBuilder out=new StringBuilder();encode(value,out);return out.toString().getBytes(StandardCharsets.UTF_8);
    }
    private static void encode(Object value,StringBuilder out){
        if(value==null){out.append("null");return;}
        if(value instanceof String){quote((String)value,out);return;}
        if(value instanceof Boolean||value instanceof Integer||value instanceof Long){out.append(value.toString());return;}
        if(value instanceof Map){out.append('{');boolean first=true;for(Map.Entry<?,?> field:((Map<?,?>)value).entrySet()){
            need(field.getKey() instanceof String,"string JSON keys required");if(!first)out.append(',');first=false;
            quote((String)field.getKey(),out);out.append(':');encode(field.getValue(),out);}out.append('}');return;}
        if(value instanceof Iterable){out.append('[');boolean first=true;for(Object item:(Iterable<?>)value){if(!first)out.append(',');first=false;encode(item,out);}out.append(']');return;}
        throw new IllegalArgumentException("closed JSON value type required");
    }
    private static void quote(String value,StringBuilder out){
        ConservativeTokenBudget.bytesUpper(value);out.append('"');for(int i=0;i<value.length();i++){
            char c=value.charAt(i);if(c=='"'||c=='\\')out.append('\\').append(c);
            else if(c<32)out.append(String.format(java.util.Locale.ROOT,"\\u%04x",(int)c));else out.append(c);
        }out.append('"');
    }
    public static long integer(Object value){return value instanceof Long||value instanceof Integer?((Number)value).longValue():Long.MIN_VALUE;}
    static void number(Map<String,Object> value,String key,long expected){need(integer(value.get(key))==expected,"integer differs: "+key);}
    static void eq(Map<String,Object> value,String key,Object expected){need(expected!=null&&expected.equals(value.get(key)),"field differs: "+key);}
    static void exact(Map<String,Object> value,String fields){need(value!=null&&value.keySet().equals(new HashSet<String>(Arrays.asList(fields.split(" ")))),"closed field set required");}
    static void text(byte[] value,int bound){
        need(value!=null&&value.length>0&&value.length<=bound,"bounded original UTF-8 text required");
        try{String text=MobiMindContract.utf8(value);ConservativeTokenBudget.bytesUpper(text);}
        catch(Exception failure){throw new IllegalArgumentException("original input is not valid bounded UTF-8",failure);}
    }
    public static String hash(byte[] bytes){return MobiMindContract.sha(bytes);}
    public static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    public static boolean sha(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    static void need(boolean ok,String message){if(!ok)throw new IllegalArgumentException(message);}
}
