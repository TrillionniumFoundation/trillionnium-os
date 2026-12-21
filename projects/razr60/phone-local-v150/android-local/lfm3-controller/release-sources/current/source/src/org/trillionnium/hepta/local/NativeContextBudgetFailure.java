package org.trillionnium.hepta.local;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.json.JSONObject;
import org.json.JSONTokener;

/** Diagnostic for one owned request rejected before generation. This is not an
 * admitted input-ID proof, SDK cleanup proof, or authority to execute an action. */
final class NativeContextBudgetFailure {
    static final String ERROR="formatted_prompt_exceeds_fixed_context";
    static final class Expected {
        final LocalRuntimeConfig config;
        final String generation,taskId,requestId,modelPath,runPath,promptHash,systemHash,grammarHash;
        final long pid;
        final int sequence,accepted,maxTokens;
        Expected(LocalRuntimeConfig config,String generation,String taskId,String requestId,long pid,
                int sequence,int accepted,int maxTokens,String modelPath,String runPath,
                byte[] prompt,byte[] system,byte[] grammar)throws Exception{
            this.config=config;this.generation=generation;this.taskId=taskId;this.requestId=requestId;
            this.pid=pid;this.sequence=sequence;this.accepted=accepted;this.maxTokens=maxTokens;
            this.modelPath=modelPath;this.runPath=runPath;
            need(config!=null&&config.profile.exactTokenizationRequired&&!config.profile.visual()&&!config.profile.mobi047()
                    &&validId(generation)&&validId(taskId)&&validId(requestId)&&pid>0
                    &&sequence>=1&&sequence<=64&&accepted==sequence-1&&maxTokens>=1&&maxTokens<=1024
                    &&modelPath!=null&&modelPath.startsWith("/")&&runPath!=null&&runPath.startsWith("/")
                    &&runPath.endsWith("/"+requestId),"expected request identity");
            promptHash=hash(prompt);systemHash=system==null?null:hash(system);grammarHash=grammar==null?null:hash(grammar);
        }
    }
    final String generation,taskId,requestId,requestHash;
    final long pid,promptTokens,generationTokens,reservedTokens,totalTokens,contextTokens;
    final int sequence;
    private NativeContextBudgetFailure(Expected e,byte[] raw,long count,long total)throws Exception{
        generation=e.generation;taskId=e.taskId;requestId=e.requestId;pid=e.pid;sequence=e.sequence;
        requestHash=hash(raw);promptTokens=count;generationTokens=e.maxTokens;
        reservedTokens=ConservativeTokenBudget.RESERVED;totalTokens=total;contextTokens=e.config.contextTokens;
    }
    static NativeContextBudgetFailure bind(Expected e,byte[] raw,boolean observed,Integer exit,
            boolean force,boolean timedOut)throws Exception{
        need(e!=null&&observed&&exit!=null&&exit.intValue()==70&&!force&&!timedOut,"actual non-forced wait70 without timeout");
        JSONObject r=json(raw);
        need("hepta.geniex-task-request.result.v1".equals(r.opt("schema"))
                &&e.generation.equals(r.opt("worker_generation"))&&e.taskId.equals(r.opt("task_id"))
                &&e.requestId.equals(r.opt("request_id"))&&ERROR.equals(r.opt("error"))
                &&"not_completed".equals(r.opt("worker_outcome")),"specific request rejection");
        numbers(r,new String[]{"pid","request_sequence","request_status","model_hash_count","model_create_count","sdk_init_count",
                "model_reset_count","model_reset_rc","signal_observed","first_signal_phase","generate_attempt_count",
                "callback_count","callback_text_bytes","callback_bytes_retained","raw_text_bytes"},
                new long[]{e.pid,e.sequence,70,1,1,1,e.accepted,-1,0,0,0,0,0,0,0});
        truths(r,"worker_retained","model_metadata_unchanged","input_metadata_unchanged","raw_text_utf8");
        falses(r,"production_receipt","native_action_authorized","process_exit_observed","generation_complete",
                "automatic_retry","automatic_cpu_fallback","chat_template_enable_thinking","deadline_observed",
                "callback_limit_observed","raw_text_present","raw_text_truncated");
        need("task_generation".equals(r.opt("model_hash_scope"))
                &&r.opt("model_hash_performed_this_request")==Boolean.valueOf(e.sequence==1),"same model instance accounting");
        nullValue(r,"worker_exit_status_planned");nullValue(r,"device_warning");nullValue(r,"vit_device_requested");
        nullValue(r,"profile");nullValue(r,"stop_reason");
        need(LocalRuntimeConfig.matchesSdkVersion(r.opt("sdk_version"))&&LocalRuntimeConfig.SDK_COMMIT.equals(r.opt("sdk_source_commit"))
                &&LocalRuntimeConfig.MODE.equals(r.opt("mode"))&&LocalRuntimeConfig.RUNTIME.equals(r.opt("runtime"))
                &&e.config.compute.equals(r.opt("compute_requested"))&&e.config.profile.id.equals(r.opt("model_profile"))
                &&e.config.profile.architecture.equals(r.opt("model_architecture"))
                &&e.config.profile.sha256.equals(r.opt("model_sha256_verified"))&&e.modelPath.equals(r.opt("model_path")),
                "model/runtime contract");
        numbers(r,new String[]{"model_bytes_verified","n_ctx_create","max_tokens"},
                new long[]{e.config.profile.bytes,e.config.contextTokens,e.maxTokens});
        long layers=number(r,"n_gpu_layers_create");
        need(layers>=Integer.MIN_VALUE&&layers<=Integer.MAX_VALUE
                &&e.config.matchesResolvedDevice(r.optString("device_resolved"),false,(int)layers),"resolved device");
        JSONObject inputs=object(r,"input_sha256");
        need(e.promptHash.equals(inputs.opt("prompt")),"original prompt hash");
        optionalHash(inputs,"system",e.systemHash);optionalHash(inputs,"grammar",e.grammarHash);nullValue(inputs,"image");
        JSONObject sdk=object(r,"sdk_rc");numbers(sdk,new String[]{"template"},new long[]{0});nullValue(sdk,"generate");
        JSONObject exception=object(r,"sdk_exception_boundary");truths(exception,"enabled");falses(exception,"caught","automatic_retry");
        nullValue(exception,"kind");nullValue(exception,"message_ascii");
        JSONObject budget=object(r,"prompt_budget");
        need("llama_tokenize_exact_same_input_ids".equals(budget.opt("method"))
                &&e.config.profile.sha256.equals(budget.opt("model_contract_sha256"))
                &&ModelProfile.LLAMA_COMMIT.equals(budget.opt("tokenizer_source_commit")),"exact native budget contract");
        truths(budget,"is_exact_token_count","checked","add_special","parse_special");
        falses(budget,"admitted","input_ids_passed_directly");
        long count=number(budget,"prompt_tokens_exact"),bytes=number(budget,"formatted_utf8_bytes");
        need(count>0&&count<=262144&&bytes>0&&bytes<=262144,"bounded native count");
        long total=count+e.maxTokens+ConservativeTokenBudget.RESERVED;
        numbers(budget,new String[]{"input_ids_count","generation_tokens","reserved_tokens","total_context_tokens","context_tokens"},
                new long[]{count,e.maxTokens,ConservativeTokenBudget.RESERVED,total,e.config.contextTokens});
        need(total>e.config.contextTokens&&"".equals(budget.opt("input_ids_sha256")),"rejected context bound");
        JSONObject evidence=object(r,"prompt_evidence");
        need("hepta.private-prompt-evidence.v1".equals(evidence.opt("schema")),"private evidence schema");
        falses(evidence,"complete");nullValue(evidence,"formatted_file");nullValue(evidence,"input_ids_file");nullValue(evidence,"metadata_file");
        need(isHash(r.opt("formatted_prompt_sha256"))&&"absent".equals(r.opt("raw_text_source"))
                &&(e.runPath+"/raw-text.txt").equals(r.opt("raw_text_file"))
                &&hash(new byte[0]).equals(r.opt("raw_text_sha256")),"no generated output");
        return new NativeContextBudgetFailure(e,raw,count,total);
    }
    String status(boolean callerCancellation){return callerCancellation?"cancelled":"native_failed";}
    String message(){
        return "本地模型上下文容量不足：本轮输入 "+promptTokens+" + 输出预留 "+generationTokens
                +" + 安全预留 "+reservedTokens+" = "+totalTokens+" tokens，超过当前 "+contextTokens
                +" tokens 容量（超出 "+(totalTokens-contextTokens)+"）；本轮尚未开始生成。";
    }
    JSONObject audit()throws Exception{
        return new JSONObject().put("schema","hepta.local-model.context-budget-failure.v1")
                .put("error_code",ERROR).put("worker_generation",generation).put("task_id",taskId).put("request_id",requestId)
                .put("request_sequence",sequence).put("worker_pid",pid).put("native_request_sha256",requestHash)
                .put("prompt_tokens_native_reported",promptTokens).put("generation_tokens",generationTokens)
                .put("reserved_tokens",reservedTokens).put("total_context_tokens",totalTokens).put("context_tokens",contextTokens)
                .put("excess_tokens",totalTokens-contextTokens).put("parent_wait_exit_code",70)
                .put("independently_retokenized",false).put("input_ids_bound",false).put("sdk_cleanup_bound",false)
                .put("inference_completed",false).put("request_committed",false).put("action_authorized",false);
    }
    private static boolean validId(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static boolean isHash(Object s){return s instanceof String&&((String)s).matches("[0-9a-f]{64}");}
    private static void optionalHash(JSONObject v,String key,String value)throws Exception{
        if(value==null)nullValue(v,key);else need(value.equals(v.opt(key)),"original "+key+" hash");
    }
    private static void nullValue(JSONObject v,String key)throws Exception{need(v.has(key)&&v.opt(key)==JSONObject.NULL,"missing/null "+key);}
    private static void truths(JSONObject v,String...keys)throws Exception{for(String k:keys)need(v.opt(k)==Boolean.TRUE,"true "+k);}
    private static void falses(JSONObject v,String...keys)throws Exception{for(String k:keys)need(v.opt(k)==Boolean.FALSE,"false "+k);}
    private static void numbers(JSONObject v,String[]keys,long[]values)throws Exception{
        for(int i=0;i<keys.length;i++)need(number(v,keys[i])==values[i],"number "+keys[i]);
    }
    private static long number(JSONObject v,String key){
        Object n=v.opt(key);return n instanceof Integer||n instanceof Long?((Number)n).longValue():Long.MIN_VALUE;
    }
    private static JSONObject object(JSONObject v,String key)throws Exception{
        Object o=v.opt(key);need(o instanceof JSONObject,"object "+key);return (JSONObject)o;
    }
    private static JSONObject json(byte[] raw)throws Exception{
        need(raw!=null&&raw.length>0&&raw.length<=1048576,"bounded receipt");
        String value=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(raw)).toString();
        JSONTokener tokens=new JSONTokener(value);Object parsed=tokens.nextValue();
        need(parsed instanceof JSONObject&&tokens.nextClean()==0,"one complete receipt");return (JSONObject)parsed;
    }
    private static String hash(byte[] raw)throws Exception{
        need(raw!=null,"missing bytes");StringBuilder out=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(raw)){int v=b&255;if(v<16)out.append('0');out.append(Integer.toHexString(v));}
        return out.toString();
    }
    private static void need(boolean value,String why)throws IOException{
        if(!value)throw new IOException("Native context rejection diagnostic refused: "+why);
    }
}
