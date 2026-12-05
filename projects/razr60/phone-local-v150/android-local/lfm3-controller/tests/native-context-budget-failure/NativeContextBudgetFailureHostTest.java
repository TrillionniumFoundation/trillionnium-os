package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

public final class NativeContextBudgetFailureHostTest {
    static final String GENERATION="11111111111111111111111111111111",TASK="22222222222222222222222222222222",REQUEST="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
    static final String RUN="/data/data/test.owner/files/runs/"+REQUEST;
    static final byte[] PROMPT="Synthetic complete current request".getBytes(StandardCharsets.UTF_8);
    static final byte[] SYSTEM="Synthetic controller".getBytes(StandardCharsets.UTF_8);
    static final byte[] GRAMMAR="root ::= \"{}\"\n".getBytes(StandardCharsets.UTF_8);
    static final LocalRuntimeConfig CONFIG=new LocalRuntimeConfig(ModelProfile.named("qwen3.5-4b-q4_0"),"npu",8192,4);
    static final String MODEL="/data/data/test.owner/files/model/"+CONFIG.profile.fileName;
    static final List<String> cases=new ArrayList<String>();static int assertions;
    interface Case {void run()throws Exception;}
    interface Change {void apply(JSONObject r)throws Exception;}
    static void check(boolean condition,String why){assertions++;if(!condition)throw new AssertionError(why);}
    static void test(String name,Case c)throws Exception{c.run();cases.add(name);}
    static String hash(byte[] raw)throws Exception{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();}
    static byte[] bytes(JSONObject value){return value.toString().getBytes(StandardCharsets.UTF_8);}
    static void set(JSONObject v,String[] keys,Object value)throws Exception{for(String key:keys)v.put(key,value);}
    static NativeContextBudgetFailure.Expected expected()throws Exception{return new NativeContextBudgetFailure.Expected(CONFIG,GENERATION,TASK,REQUEST,12345,2,1,256,MODEL,RUN,PROMPT,SYSTEM,GRAMMAR);}
    static JSONObject fixture()throws Exception{
        JSONObject r=new JSONObject().put("schema","hepta.geniex-task-request.result.v1")
                .put("worker_generation",GENERATION).put("task_id",TASK).put("request_id",REQUEST)
                .put("error",NativeContextBudgetFailure.ERROR).put("worker_outcome","not_completed")
                .put("pid",12345).put("request_sequence",2).put("request_status",70).put("model_hash_count",1)
                .put("model_create_count",1).put("sdk_init_count",1).put("model_reset_count",1).put("model_reset_rc",-1)
                .put("signal_observed",0).put("first_signal_phase",0).put("generate_attempt_count",0)
                .put("callback_count",0).put("callback_text_bytes",0).put("callback_bytes_retained",0).put("raw_text_bytes",0);
        set(r,new String[]{"worker_retained","model_metadata_unchanged","input_metadata_unchanged","raw_text_utf8"},true);
        set(r,new String[]{"production_receipt","native_action_authorized","process_exit_observed","generation_complete",
                "automatic_retry","automatic_cpu_fallback","chat_template_enable_thinking","deadline_observed",
                "callback_limit_observed","raw_text_present","raw_text_truncated"},false);
        set(r,new String[]{"worker_exit_status_planned","device_warning","vit_device_requested","profile","stop_reason"},JSONObject.NULL);
        r.put("model_hash_scope","task_generation").put("model_hash_performed_this_request",false)
                .put("sdk_version",LocalRuntimeConfig.SDK_VERSION).put("sdk_source_commit",LocalRuntimeConfig.SDK_COMMIT)
                .put("mode",LocalRuntimeConfig.MODE).put("runtime",LocalRuntimeConfig.RUNTIME).put("compute_requested",CONFIG.compute)
                .put("model_profile",CONFIG.profile.id).put("model_architecture",CONFIG.profile.architecture)
                .put("model_sha256_verified",CONFIG.profile.sha256).put("model_path",MODEL)
                .put("model_bytes_verified",CONFIG.profile.bytes).put("n_ctx_create",8192).put("max_tokens",256)
                .put("n_gpu_layers_create",-1).put("device_resolved","HTP0");
        r.put("input_sha256",new JSONObject().put("prompt",hash(PROMPT)).put("system",hash(SYSTEM)).put("grammar",hash(GRAMMAR)).put("image",JSONObject.NULL));
        r.put("sdk_rc",new JSONObject().put("template",0).put("generate",JSONObject.NULL));
        r.put("sdk_exception_boundary",new JSONObject().put("enabled",true).put("caught",false).put("automatic_retry",false)
                .put("kind",JSONObject.NULL).put("message_ascii",JSONObject.NULL));
        r.put("prompt_budget",new JSONObject().put("method","llama_tokenize_exact_same_input_ids")
                .put("model_contract_sha256",CONFIG.profile.sha256).put("tokenizer_source_commit",ModelProfile.LLAMA_COMMIT)
                .put("is_exact_token_count",true).put("checked",true).put("admitted",false).put("add_special",true).put("parse_special",true)
                .put("input_ids_passed_directly",false).put("prompt_tokens_exact",7800).put("formatted_utf8_bytes",10000)
                .put("input_ids_count",7800).put("generation_tokens",256).put("reserved_tokens",256)
                .put("total_context_tokens",8312).put("context_tokens",8192).put("input_ids_sha256",""));
        r.put("prompt_evidence",new JSONObject().put("schema","hepta.private-prompt-evidence.v1").put("complete",false)
                .put("formatted_file",JSONObject.NULL).put("input_ids_file",JSONObject.NULL).put("metadata_file",JSONObject.NULL));
        return r.put("formatted_prompt_sha256",hash("synthetic rendered prompt".getBytes(StandardCharsets.UTF_8)))
                .put("raw_text_source","absent").put("raw_text_file",RUN+"/raw-text.txt").put("raw_text_sha256",hash(new byte[0]));
    }
    static NativeContextBudgetFailure bind(byte[] raw)throws Exception{return NativeContextBudgetFailure.bind(expected(),raw,true,70,false,false);}
    static void rejected(byte[] raw,String why)throws Exception{boolean rejected=false;try{bind(raw);}catch(Exception failure){rejected=true;}check(rejected,why);}
    static void reject(String name,Change change)throws Exception{test(name,()->{JSONObject r=fixture();change.apply(r);rejected(bytes(r),name);});}
    static void actual(Path input,Path output,int sequence,int accepted)throws Exception{
        byte[] nativeRaw=Files.readAllBytes(input.resolve("native-result.json")),appRaw=Files.readAllBytes(input.resolve("app-receipt.json"));
        JSONObject n=new JSONObject(new String(nativeRaw,StandardCharsets.UTF_8)),app=new JSONObject(new String(appRaw,StandardCharsets.UTF_8));
        check("hepta.local-model.task-request.v1".equals(app.getString("schema")),"actual app request schema");
        check("cancelled".equals(app.getString("status"))&&!app.getBoolean("caller_cancellation_requested")&&app.getBoolean("cancel_requested"),"actual internal cleanup masking");
        check(app.getBoolean("process_exit_observed")&&app.getInt("exit_code")==70&&!app.getBoolean("force_destroy_sent")&&!app.getBoolean("timeout_observed"),"archived actual exit");
        LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.named(app.getString("model_profile")),app.getString("compute_requested"),app.getInt("context_tokens"),4);
        NativeContextBudgetFailure.Expected e=new NativeContextBudgetFailure.Expected(config,app.getString("worker_generation"),app.getString("task_id"),app.getString("run_id"),
                n.getLong("pid"),sequence,accepted,LocalRuntimeConfig.GENERATION_TOKENS,app.getString("model_path"),
                n.getString("raw_text_file").substring(0,n.getString("raw_text_file").lastIndexOf('/')),
                Files.readAllBytes(input.resolve("prompt.txt")),Files.readAllBytes(input.resolve("system.txt")),Files.readAllBytes(input.resolve("grammar.gbnf")));
        NativeContextBudgetFailure proof=NativeContextBudgetFailure.bind(e,nativeRaw,app.getBoolean("process_exit_observed"),app.getInt("exit_code"),
                app.getBoolean("force_destroy_sent"),app.getBoolean("timeout_observed"));
        check(proof!=null&&"native_failed".equals(proof.status(app.getBoolean("caller_cancellation_requested"))),"actual failure diagnosis");
        check(proof.promptTokens==7800&&proof.totalTokens==8312&&proof.contextTokens==8192&&proof.totalTokens-proof.contextTokens==120,"actual rejected arithmetic");
        check(proof.requestHash.equals(hash(nativeRaw))&&proof.message().contains("7800")&&proof.message().contains("120"),"actual diagnostic exact counts");
        JSONObject result=proof.audit().put("passed",true).put("native_receipt_sha256",hash(nativeRaw)).put("app_receipt_sha256",hash(appRaw))
                .put("original_status",app.getString("status")).put("candidate_status",proof.status(false)).put("candidate_message",proof.message())
                .put("archived_exit_facts_replayed",true).put("live_android_owner_revalidated",false).put("new_model_executed",false)
                .put("phone_operations",0).put("business_verified",false);
        Files.write(output,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
    public static void main(String[] args)throws Exception{
        test("bound_rejection_retains_exact_native_counts_and_no_authority",()->{
            NativeContextBudgetFailure p=bind(bytes(fixture()));JSONObject a=p.audit();
            check(p.promptTokens==7800&&p.totalTokens==8312&&p.contextTokens==8192,"counts");
            check(a.getLong("excess_tokens")==120,"excess");
            for(String key:new String[]{"independently_retokenized","input_ids_bound","sdk_cleanup_bound","inference_completed","request_committed","action_authorized"})check(!a.getBoolean(key),key);
            check(p.message().contains("7800")&&p.message().contains("8312")&&p.message().contains("8192")&&p.message().contains("120"),"visible counts");
        });
        test("caller_cancellation_distinct_from_internal_failure_retirement",()->{
            NativeContextBudgetFailure p=bind(bytes(fixture()));
            check("native_failed".equals(p.status(false)),"internal cleanup masks failure");
            check("cancelled".equals(p.status(true)),"actual caller cancellation lost");
        });
        test("actual_engine_classification_block_preserves_internal_failure_reason",()->{
            NativeContextBudgetFailure proof=bind(bytes(fixture()));
            RunHandleFixture.RunHandle owner=RunHandleFixture.handle(GENERATION,null),h=RunHandleFixture.handle(REQUEST,owner);
            RunHandleFixture.internalCleanup(owner);
            JSONObject result=RunHandleFixture.classify(h,null,proof);
            check(h.isCancellationRequested()&&!RunHandleFixture.caller(h),"internal/caller separation");
            check("native_failed".equals(result.getString("status"))&&result.getString("error").equals(proof.message()),"actual status/message block");
            check(result.getBoolean("native_context_budget_failure_binding_valid")&&!result.getBoolean("sdk_exception_failure_binding_valid"),"distinct diagnostics");
            check(!result.getBoolean("inference_completed")&&"original wrapper failure".equals(result.getString("failure_transport_error")),"original failure retained");
        });
        test("actual_engine_classification_block_retains_caller_cancellation",()->{
            NativeContextBudgetFailure proof=bind(bytes(fixture()));
            RunHandleFixture.RunHandle owner=RunHandleFixture.handle(GENERATION,null),h=RunHandleFixture.handle(REQUEST,owner);h.cancel();
            JSONObject result=RunHandleFixture.classify(h,null,proof);
            check(RunHandleFixture.caller(h)&&result.getBoolean("caller_cancellation_requested"),"caller preserved");
            check("cancelled".equals(result.getString("status"))&&!result.getBoolean("inference_completed"),"cancel remains terminal");
        });
        test("unbound_failure_does_not_claim_context_diagnosis",()->{
            RunHandleFixture.RunHandle h=RunHandleFixture.handle(REQUEST,null);RunHandleFixture.internalCleanup(h);
            JSONObject result=RunHandleFixture.classify(h,null,null);
            check("cancelled".equals(result.getString("status"))&&!result.getBoolean("native_context_budget_failure_binding_valid"),"unbound failure relabelled");
        });
        for(final String key:new String[]{"worker_generation","task_id","request_id"})reject("wrong_"+key,r->r.put(key,"33333333333333333333333333333333"));
        for(final String key:new String[]{"pid","request_sequence","request_status","model_reset_count","model_reset_rc","max_tokens","n_ctx_create"})reject("wrong_"+key,r->r.put(key,999));
        reject("wrong_failure_reason",r->r.put("error","sdk_generate_failed"));
        reject("wrong_sdk_version",r->r.put("sdk_version","0.10.0"));
        reject("wrong_model_profile",r->r.put("model_profile",ModelProfile.LFM3.id));
        reject("wrong_model_hash",r->r.put("model_sha256_verified",hash(PROMPT)));
        reject("wrong_model_path",r->r.put("model_path","/different/model.gguf"));
        reject("wrong_compute",r->r.put("compute_requested","gpu"));
        reject("wrong_device",r->r.put("device_resolved","GPUOpenCL"));
        reject("device_warning",r->r.put("device_warning","fallback"));
        for(final String key:new String[]{"prompt","system","grammar"})reject("wrong_original_"+key,r->r.getJSONObject("input_sha256").put(key,hash("different".getBytes(StandardCharsets.UTF_8))));
        reject("generation_was_started",r->r.put("generate_attempt_count",1));
        reject("deadline_is_not_context_diagnosis",r->r.put("deadline_observed",true));
        reject("signal_is_not_context_diagnosis",r->r.put("signal_observed",15));
        reject("sdk_exception_is_not_context_diagnosis",r->r.getJSONObject("sdk_exception_boundary").put("caught",true));
        reject("metadata_changed",r->r.put("input_metadata_unchanged",false));
        reject("generation_completed",r->r.put("generation_complete",true));
        reject("admitted_is_not_rejected",r->r.getJSONObject("prompt_budget").put("admitted",true));
        reject("budget_unchecked",r->r.getJSONObject("prompt_budget").put("checked",false));
        for(final String key:new String[]{"input_ids_count","generation_tokens","reserved_tokens","total_context_tokens","context_tokens"})reject("wrong_budget_"+key,r->r.getJSONObject("prompt_budget").put(key,99));
        reject("budget_is_within_context",r->{r.getJSONObject("prompt_budget").put("prompt_tokens_exact",100).put("input_ids_count",100).put("total_context_tokens",612);});
        reject("budget_count_overflow",r->r.getJSONObject("prompt_budget").put("prompt_tokens_exact",Long.MAX_VALUE));
        reject("budget_count_string",r->r.getJSONObject("prompt_budget").put("prompt_tokens_exact","7800"));
        test("budget_count_fractional_is_not_coerced",()->rejected(fixture().toString().replace("\"prompt_tokens_exact\":7800","\"prompt_tokens_exact\":7800.0").getBytes(StandardCharsets.UTF_8),"fractional count"));
        reject("input_ids_already_delivered",r->r.getJSONObject("prompt_budget").put("input_ids_passed_directly",true));
        reject("wrong_tokenizer_commit",r->r.getJSONObject("prompt_budget").put("tokenizer_source_commit","different"));
        reject("claimed_input_ids_proof",r->r.getJSONObject("prompt_evidence").put("complete",true));
        reject("generated_output_present",r->r.put("raw_text_present",true).put("raw_text_bytes",1));
        reject("wrong_raw_path",r->r.put("raw_text_file","/other/raw-text.txt"));
        reject("missing_required_boolean",r->r.remove("automatic_retry"));
        test("nonzero_exit_requires_observed_nonforced_wait70_without_timeout",()->{
            for(Integer code:new Integer[]{0,124,143,null}){boolean refused=false;try{NativeContextBudgetFailure.bind(expected(),bytes(fixture()),true,code,false,false);}catch(Exception e){refused=true;}check(refused,"exit "+code);}
            for(int i=0;i<3;i++){boolean refused=false;try{NativeContextBudgetFailure.bind(expected(),bytes(fixture()),i!=0,70,i==1,i==2);}catch(Exception e){refused=true;}check(refused,"exit facts "+i);}
        });
        test("malformed_missing_or_appended_receipts",()->{
            rejected(null,"missing");rejected("{".getBytes(StandardCharsets.UTF_8),"truncated");
            rejected((fixture().toString()+"{}").getBytes(StandardCharsets.UTF_8),"appended");
        });
        test("rejection_never_satisfies_existing_admission_verifier",()->{
            JSONObject b=fixture().getJSONObject("prompt_budget");Map<String,Object> fields=new LinkedHashMap<String,Object>();
            java.util.Iterator<String> keys=b.keys();while(keys.hasNext()){String key=keys.next();fields.put(key,b.get(key));}
            check(!NativeBudgetVerifier.valid(fields,CONFIG,256,7800),"negative proof admitted");
        });
        if(args.length==5)actual(Paths.get(args[1]),Paths.get(args[2]),Integer.parseInt(args[3]),Integer.parseInt(args[4]));
        JSONObject result=new JSONObject().put("schema","hepta.native-context-budget-failure-host.v1").put("passed",true)
                .put("case_count",cases.size()).put("assertions",assertions).put("cases",cases)
                .put("synthetic_observations",true).put("actual_engine_classification_blocks_executed",true).put("android_private_file_io_executed",false).put("model_executed",false)
                .put("phone_operations",0).put("business_verified",false);
        Files.write(Paths.get(args[0]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(result.toString());
    }
}
