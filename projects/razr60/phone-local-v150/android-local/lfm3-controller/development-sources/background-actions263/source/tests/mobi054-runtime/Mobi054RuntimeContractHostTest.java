package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Synthetic protocol fixtures against the complete product JAR; never a phone/model result. */
public final class Mobi054RuntimeContractHostTest {
    private static int checks;
    private interface Checked {void run()throws Exception;}
    private static void check(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    private static void refuses(Checked action,String label)throws Exception{
        boolean refused=false;try{action.run();}catch(IllegalArgumentException expected){refused=true;}
        check(refused,label);
    }
    private static byte[] utf8(String text){return text.getBytes(StandardCharsets.UTF_8);}
    private static Map<String,Object> copy(Map<String,Object> value,String key,Object changed){
        Map<String,Object> next=new LinkedHashMap<String,Object>(value);next.put(key,changed);return next;
    }
    private static void put(Map<String,Object> value,Object... entries){
        for(int i=0;i<entries.length;i+=2)value.put((String)entries[i],entries[i+1]);
    }
    private static Map<String,Object> ready(Mobi054Contract.Task task){
        Map<String,Object> value=task.control("ready");
        put(value,"pid",3333,"app_uid",task.uid,"display_id",task.displayId,"display_lease_sha256",task.leaseSha,
            "context_tokens",8192,"source_commit",Mobi054Pins.SOURCE_COMMIT,"model_source_commit",Mobi054Pins.MODEL_SOURCE_COMMIT,
            "model_manifest_sha256",Mobi054Pins.MODEL_MANIFEST_SHA256,"runtime_manifest_sha256",task.runtimeSha,
            "trained_top_k",8,"bank",256,"batch",512,"ubatch",128,"context_checkpoints",0,"cache_slots",8,
            "prompt_cache_ram_mib",0,"minimum_available_bytes",Mobi054Pins.RUNTIME_AVAILABLE_BYTES,"scope_entered",true);
        return value;
    }
    public static void main(String[] args)throws Exception{
        check(args.length==0,"no external fixture configuration");
        Mobi054Pins.requireBuilt();
        check(Mobi054ModelDescriptor.forProfile(ModelProfile.MOBI047_35B)==Mobi054ModelDescriptor.MINICPM47_35B,"closed current profile");
        refuses(()->Mobi054ModelDescriptor.forProfile(ModelProfile.LFM3),"unrelated profile is not admitted");
        check(Mobi054ModelDescriptor.values().length==2
                &&Mobi054ModelDescriptor.forProfile(ModelProfile.QWEN4_Q3_V2)==Mobi054ModelDescriptor.QWEN4_Q3_V2,
                "two explicit closed descriptors preserve MiniCPM identity");
        check(Mobi054Pins.SOURCE_COMMIT.equals("eb2589f3790ea8fb1bfa04856ef461f945fb7620"),"fixed new runtime commit");
        check(Mobi054Pins.MODEL_SOURCE_COMMIT.equals(Mobi047Pins.SOURCE_COMMIT),"legacy model source identity retained");
        check(Mobi054Pins.MODEL_DIRECTORY.equals(Mobi047Pins.MODEL_DIRECTORY),"model directory retained");
        check(Mobi054Pins.MODEL_MANIFEST_SHA256.equals(Mobi047Pins.MODEL_MANIFEST_SHA256),"model manifest retained");
        check(Mobi054Pins.TARGET_PAGE_SIZE_BYTES==4096&&!Mobi054Pins.PORTABLE_TO_16K_PAGE_DEVICES,"explicit target page scope");
        check(Mobi054Pins.WORKER_BYTES==1388256L&&Mobi054Pins.WORKER_SHA256.equals("0a45a728d3cf2af597b919f94bff6475c24b376b5b36ed817f784117672ccd39"),"actual r4 worker identity");
        check(Mobi054Pins.RUNTIME_MANIFEST_SHA256.equals("052bc509cdc7a451a288f46f8ee5840dcaa14a000a40bf8bd707609083e8db76"),"actual dependency manifest identity");
        Mobi054Pins.FilePin[] current=Mobi054Pins.modelFiles();Mobi047Pins.FilePin[] old=Mobi047Pins.modelFiles();
        check(current.length==43&&old.length==43,"43-member model subset");long total=0;
        for(int i=0;i<43;i++){
            check(current[i].path.equals(old[i].path)&&current[i].bytes==old[i].bytes&&current[i].sha256.equals(old[i].sha256),"unchanged model pin "+i);
            total+=current[i].bytes;
        }
        check(total==17769032040L,"unchanged complete model byte sum");
        check(Mobi054Pins.runtimeFiles().length==10,"ten pinned runtime dependencies");
        check(Mobi054ModelDescriptor.MINICPM47_35B.worker.equals(Mobi054Pins.WORKER),"descriptor selects actual private worker");
        check(Mobi054InferenceAdapter.class.getConstructors().length==0,"no public caller-supplied descriptor constructor");

        final Mobi054Contract.Task task=new Mobi054Contract.Task("11111111111111111111111111111111",
                "22222222222222222222222222222222",10481,2222,2,
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",Mobi054Pins.RUNTIME_MANIFEST_SHA256);
        final Map<String,Object> ready=ready(task);Mobi054Contract.ready(ready,task,3333);checks++;
        refuses(()->Mobi054Contract.ready(copy(ready,"schema",Mobi047Contract.CONTROL),task,3333),"old control schema refused");
        refuses(()->Mobi054Contract.ready(copy(ready,"source_commit",Mobi047Pins.SOURCE_COMMIT),task,3333),"old runtime commit refused");
        refuses(()->Mobi054Contract.ready(copy(ready,"model_source_commit",Mobi054Pins.SOURCE_COMMIT),task,3333),"runtime cannot relabel model origin");
        refuses(()->Mobi054Contract.ready(copy(ready,"runtime_manifest_sha256",Mobi047Pins.RUNTIME_MANIFEST_SHA256),task,3333),"old runtime manifest refused");
        refuses(()->Mobi054Contract.ready(copy(ready,"display_id",3),task,3333),"wrong display refused");
        refuses(()->Mobi054Contract.ready(copy(ready,"app_uid",10482),task,3333),"wrong App UID refused");
        refuses(()->Mobi054Contract.ready(copy(ready,"extra",true),task,3333),"unknown READY field refused");
        final Map<String,Object> missing=new LinkedHashMap<String,Object>(ready);missing.remove("model_source_commit");
        refuses(()->Mobi054Contract.ready(missing,task,3333),"missing model origin refused");

        final byte[] output=utf8("fixture output"),formatted=utf8("fixture formatted prompt"),ids=utf8("[100,101]");
        final Mobi054Contract.Request request=new Mobi054Contract.Request(task,"33333333333333333333333333333333",1,
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                utf8("fixture original prompt"),utf8("fixture original system"),utf8("root ::= \"ok\""),8,1000);
        check(!request.message().containsKey("tool_dialogue_sha256")&&!request.message().containsKey("tool_policy_sha256"),"MiniCPM request has no Qwen4-only fields");
        Map<String,Object> receipt=request.message();receipt.remove("op");receipt.put("schema",Mobi054Contract.REQUEST);
        put(receipt,"source_commit",Mobi054Pins.SOURCE_COMMIT,"model_source_commit",Mobi054Pins.MODEL_SOURCE_COMMIT,
            "model_manifest_sha256",Mobi054Pins.MODEL_MANIFEST_SHA256,"runtime_manifest_sha256",task.runtimeSha,
            "app_uid",task.uid,"worker_pid",3333,"context_tokens",8192,"context_checkpoints",0,
            "formatted_prompt_sha256",Mobi054Contract.hash(formatted),"input_ids_sha256",Mobi054Contract.hash(ids),
            "total_prompt_tokens",2,"prompt_tokens_evaluated",2,"generated_tokens",1,"raw_sha256",Mobi054Contract.hash(output),
            "ttft_ms",0,"prompt_ms",0,"decode_ms",0,"inference_complete",true,"request_committed",true,
            "native_action_authorized",false,"all_input_fds_unchanged",true,"model_fds_unchanged",true,
            "runtime_fds_unchanged",true,"prompt_truncated",false,"prompt_cache_reused",false);
        final Map<String,Object> originalReceipt=receipt;
        Mobi054Contract.receipt(Mobi054Contract.json(receipt),request,3333,output,formatted,ids);checks++;
        refuses(()->Mobi054Contract.receipt(Mobi054Contract.json(copy(originalReceipt,"model_source_commit",Mobi054Pins.SOURCE_COMMIT)),request,3333,output,formatted,ids),"request model origin cannot drift");
        refuses(()->Mobi054Contract.receipt(Mobi054Contract.json(copy(originalReceipt,"prompt_tokens_evaluated",1)),request,3333,output,formatted,ids),"full prompt evaluation remains required");
        refuses(()->Mobi054Contract.receipt(Mobi054Contract.json(copy(originalReceipt,"native_action_authorized",true)),request,3333,output,formatted,ids),"native output cannot authorize an action");
        refuses(()->Mobi054Contract.receipt(Mobi054Contract.json(copy(originalReceipt,"tool_dialogue_sha256",task.leaseSha)),request,3333,output,formatted,ids),"Qwen4-only input cannot enter MiniCPM receipt");

        Map<String,Object> terminal=task.control("terminal");terminal.remove("op");terminal.put("schema",task.descriptor.terminalSchema);
        put(terminal,"status","closed","error","","app_uid",task.uid,"worker_pid",3333,"display_id",task.displayId,
            "display_lease_sha256",task.leaseSha,"source_commit",Mobi054Pins.SOURCE_COMMIT,"model_source_commit",Mobi054Pins.MODEL_SOURCE_COMMIT,
            "model_manifest_sha256",Mobi054Pins.MODEL_MANIFEST_SHA256,"runtime_manifest_sha256",task.runtimeSha,
            "last_request_sequence",1,"request_in_flight",false,"external_model_used",false,"requests_completed",1,
            "runtime_joined",true,"exit_code",0,"context_checkpoints",0,"minimum_system_available_bytes",Mobi054Pins.RUNTIME_AVAILABLE_BYTES,
            "maximum_child_pss_bytes",0,"child_pss_readable",false,"memory_samples",1,"dsp_attributed_bytes_measured",false,
            "memory_threshold_is_not_peak_memory_proof",true,"automatic_retry",false,"automatic_resume",false,"native_action_authorized",false);
        final Map<String,Object> finalTerminal=terminal;
        Mobi054Contract.terminal(Mobi054Contract.json(terminal),task,3333,1,1,0);checks++;
        refuses(()->Mobi054Contract.terminal(Mobi054Contract.json(copy(finalTerminal,"model_source_commit",Mobi054Pins.SOURCE_COMMIT)),task,3333,1,1,0),"terminal model origin cannot drift");
        refuses(()->Mobi054Contract.terminal(Mobi054Contract.json(copy(finalTerminal,"minimum_system_available_bytes",Mobi054Pins.RUNTIME_AVAILABLE_BYTES-1)),task,3333,1,1,0),"closed terminal must respect live reserve");
        refuses(()->Mobi054Contract.terminal(Mobi054Contract.json(copy(finalTerminal,"automatic_resume",true)),task,3333,1,1,0),"no automatic task resume");
        System.out.println("Mobi054RuntimeContractHostTest PASS checks="+checks+" synthetic_protocol_fixtures=true phone_operations=0 model_executions=0 business_success=false");
    }
}
