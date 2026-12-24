import org.trillionnium.hepta.local.Mobi047Contract;
import org.trillionnium.hepta.local.Mobi047Pins;
import org.trillionnium.hepta.local.Mobi047ProcessHostAssertions;
import org.trillionnium.hepta.local.ModelProfile;
import org.trillionnium.hepta.local.LocalRuntimeConfig;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Synthetic protocol receipts only. No Android/native inference or action qualification. */
public final class Mobi047ContractHostTest {
    private static int assertions;
    private interface Case {void run()throws Exception;}
    private static void check(boolean ok,String message){assertions++;if(!ok)throw new AssertionError(message);}
    private static void rejects(String label,Case test)throws Exception{
        boolean refused=false;try{test.run();}catch(Exception expected){refused=true;}
        check(refused,"must refuse "+label);
    }
    private static Map<String,Object> map(Object... values){Map<String,Object> result=new LinkedHashMap<String,Object>();
        for(int i=0;i<values.length;i+=2)result.put((String)values[i],values[i+1]);return result;}
    private static byte[] bytes(String value){return value.getBytes(StandardCharsets.UTF_8);}
    private static final String TASK="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",GEN="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
            REQUEST="cccccccccccccccccccccccccccccccc",SHA="dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd";
    private static final Mobi047Contract.Task T=new Mobi047Contract.Task(TASK,GEN,10481,1234,789,SHA,Mobi047Pins.RUNTIME_MANIFEST_SHA256);
    private static final byte[] PROMPT=bytes("完整控制器指令和实际观察；这是明确标记的合成协议测试"),SYSTEM=bytes("original system"),GRAMMAR=bytes("root ::= \"done\"\n"),
            RAW=bytes("{\"action\":\"done\",\"status\":\"blocked\"}"),FORMATTED=bytes("synthetic formatted prompt\n完整控制器指令和实际观察");
    private static final Mobi047Contract.Request R=new Mobi047Contract.Request(T,REQUEST,1,SHA,PROMPT,SYSTEM,GRAMMAR,256,60000);
    private static byte[] ids(int count){StringBuilder value=new StringBuilder("[");for(int i=0;i<count;i++){if(i!=0)value.append(',');value.append(i);}return bytes(value.append("]\n").toString());}
    private static Map<String,Object> ready(){return map("schema",Mobi047Contract.CONTROL,"op","ready","task_id",TASK,"worker_generation",GEN,
            "pid",4321,"app_uid",10481,"display_id",789,"display_lease_sha256",SHA,"context_tokens",8192,
            "source_commit",Mobi047Pins.SOURCE_COMMIT,"model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256,
            "runtime_manifest_sha256",Mobi047Pins.RUNTIME_MANIFEST_SHA256,"trained_top_k",8,"bank",256,"batch",512,"ubatch",512,"context_checkpoints",0,"cache_slots",8,
            "minimum_available_bytes",1610612736L,"scope_entered",true);}
    private static Map<String,Object> receipt(int count){
        Map<String,Object> result=new LinkedHashMap<String,Object>(R.message());result.remove("op");result.put("schema",Mobi047Contract.REQUEST);
        result.putAll(map("source_commit",Mobi047Pins.SOURCE_COMMIT,"model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256,
            "runtime_manifest_sha256",Mobi047Pins.RUNTIME_MANIFEST_SHA256,"app_uid",10481,"worker_pid",4321,"context_tokens",8192,"context_checkpoints",0,
            "formatted_prompt_sha256",Mobi047Contract.hash(FORMATTED),"input_ids_sha256",Mobi047Contract.hash(ids(count)),
            "total_prompt_tokens",count,"prompt_tokens_evaluated",count,"generated_tokens",25,"raw_sha256",Mobi047Contract.hash(RAW),
            "ttft_ms",100,"prompt_ms",2000,"decode_ms",500,"inference_complete",true,"request_committed",true,
            "native_action_authorized",false,"all_input_fds_unchanged",true,"model_fds_unchanged",true,"runtime_fds_unchanged",true,
            "prompt_truncated",false,"prompt_cache_reused",false));return result;
    }
    private static void verify(Map<String,Object> value,int count)throws Exception{
        Mobi047Contract.receipt(Mobi047Contract.json(value),R,4321,RAW,FORMATTED,ids(count));
    }
    private static Map<String,Object> terminal(){return map("schema","hepta.mobi047.prefill512.checkpoint0.task-terminal.v1","task_id",TASK,"worker_generation",GEN,
            "status","closed","error","","app_uid",10481,"worker_pid",4321,"display_id",789,"display_lease_sha256",SHA,
            "source_commit",Mobi047Pins.SOURCE_COMMIT,"model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256,
            "runtime_manifest_sha256",Mobi047Pins.RUNTIME_MANIFEST_SHA256,"last_request_sequence",1,"request_in_flight",false,
            "external_model_used",false,"requests_completed",1,"runtime_joined",true,"exit_code",0,"context_checkpoints",0,
            "minimum_system_available_bytes",2L<<30,"maximum_child_pss_bytes",3L<<30,"child_pss_readable",true,"memory_samples",10,
            "dsp_attributed_bytes_measured",false,"memory_threshold_is_not_peak_memory_proof",true,"automatic_retry",false,
            "automatic_resume",false,"native_action_authorized",false);}
    public static void main(String[] args)throws Exception{
        Mobi047Pins.requireBuilt();check(Mobi047Pins.ADMISSION_AVAILABLE_BYTES==(5L<<30),"actual launch headroom");
        check(Mobi047Pins.RUNTIME_AVAILABLE_BYTES==(3L<<29),"runtime reserve is separate");
        check(Mobi047Pins.modelFiles().length==43&&Mobi047Pins.runtimeFiles().length==10,"closed actual model/runtime membership");
        long total=0;for(Mobi047Pins.FilePin pin:Mobi047Pins.modelFiles())total+=pin.bytes;
        check(total==17769032040L,"full pinned text subset bytes, not active weight fiction");
        check(LocalRuntimeConfig.defaults().profile==ModelProfile.LFM3,"LFM3 default retained");
        check(new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",8192,4).profile.mobi047(),"explicit Mobi config");
        rejects("implicit GPU fallback",()->new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"gpu",8192,4));
        rejects("smaller context",()->new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",4096,4));
        rejects("wrong threads",()->new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",8192,3));
        for(int physical:new int[]{0,1})rejects("physical display "+physical,()->new Mobi047Contract.Task(TASK,GEN,10481,1234,physical,SHA,T.runtimeSha));
        rejects("task/generation alias",()->new Mobi047Contract.Task(TASK,TASK,10481,1234,789,SHA,T.runtimeSha));
        rejects("shell UID",()->new Mobi047Contract.Task(TASK,GEN,2000,1234,789,SHA,T.runtimeSha));
        Mobi047Contract.ready(ready(),T,4321);check(true,"real shape READY synthetic bytes");
        for(String key:ready().keySet()){
            Map<String,Object> missing=ready();missing.remove(key);rejects("READY missing "+key,()->Mobi047Contract.ready(missing,T,4321));
        }
        for(Map.Entry<String,Object> mutation:map("pid",4322,"app_uid",2000,"display_id",1,"scope_entered",false,
                "context_tokens",4096,"trained_top_k",2,"bank",64,"batch",256,"ubatch",8,"context_checkpoints",1,"runtime_manifest_sha256",SHA,
                "extra",true).entrySet()){
            Map<String,Object> changed=ready();changed.put(mutation.getKey(),mutation.getValue());
            rejects("READY mutation "+mutation.getKey(),()->Mobi047Contract.ready(changed,T,4321));
        }
        rejects("float is not integer",()->{Map<String,Object> m=ready();m.put("pid",4321.0);Mobi047Contract.ready(m,T,4321);});
        rejects("duplicate JSON",()->Mobi047Contract.frame(bytes("{\"op\":\"run\",\"op\":\"close\"}")));
        rejects("trailing JSON",()->Mobi047Contract.frame(bytes("{}{}")));
        rejects("invalid UTF8",()->Mobi047Contract.frame(new byte[]{'{','"',(byte)0xff,'"',':','0','}'}));
        rejects("oversize control",()->Mobi047Contract.frame(new byte[4097]));
        rejects("nonfinite JSON",()->Mobi047Contract.frame(bytes("{\"v\":1e999}")));
        verify(receipt(5000),5000);check(true,"complete 5000-token synthetic context admitted");
        verify(receipt(7680),7680);check(true,"exact 8192 full budget boundary");
        rejects("full context overflow",()->verify(receipt(7681),7681));
        for(Map.Entry<String,Object> mutation:map("prompt_sha256",SHA,"system_sha256",SHA,"grammar_sha256",SHA,
                "observation_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256,"display_id",0,"display_lease_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256,
                "request_sequence",2,"request_id",GEN,"worker_generation",REQUEST,"worker_pid",4322,"app_uid",2000,
                "max_tokens",2048,"timeout_ms",60001,"context_tokens",2048,"context_checkpoints",1,"source_commit","wrong",
                "runtime_manifest_sha256",SHA,"model_manifest_sha256",SHA,"prompt_tokens_evaluated",4999,
                "total_prompt_tokens",4999,"generated_tokens",257,"ttft_ms",-1,"decode_ms",60001,
                "raw_sha256",SHA,"formatted_prompt_sha256",SHA,"input_ids_sha256",SHA,"extra",true).entrySet()){
            Map<String,Object> changed=receipt(5000);changed.put(mutation.getKey(),mutation.getValue());
            rejects("request mutation "+mutation.getKey(),()->verify(changed,5000));
        }
        for(String flag:Arrays.asList("inference_complete","request_committed","all_input_fds_unchanged","model_fds_unchanged","runtime_fds_unchanged",
                "native_action_authorized","prompt_truncated","prompt_cache_reused")){
            Map<String,Object> changed=receipt(5000);changed.put(flag,!Boolean.TRUE.equals(changed.get(flag)));
            rejects("request outcome "+flag,()->verify(changed,5000));
        }
        byte[] receipt=Mobi047Contract.json(receipt(5000));Map<String,Object> done=map("schema",Mobi047Contract.CONTROL,"op","done","task_id",TASK,
                "worker_generation",GEN,"request_id",REQUEST,"request_sequence",1,"status","completed","receipt_sha256",Mobi047Contract.hash(receipt),
                "raw_sha256",Mobi047Contract.hash(RAW),"prompt_tokens",5000,"generated_tokens",25);
        Mobi047Contract.done(done,R,receipt,RAW,5000,25);check(true,"owned DONE");
        Map<String,Object> stale=new LinkedHashMap<String,Object>(done);stale.put("request_sequence",2);
        rejects("stale DONE",()->Mobi047Contract.done(stale,R,receipt,RAW,5000,25));
        rejects("changed native receipt after DONE",()->Mobi047Contract.done(done,R,bytes("{}"),RAW,5000,25));
        Mobi047Contract.terminal(Mobi047Contract.json(terminal()),T,4321,1,1,0);check(true,"closed native terminal still separate from scope proof");
        for(Map.Entry<String,Object> mutation:map("display_id",1,"worker_pid",4322,"runtime_joined",false,"request_in_flight",true,
                "external_model_used",true,"automatic_resume",true,"automatic_retry",true,"native_action_authorized",true,
                "exit_code",143,"context_checkpoints",1,"status","cancelled","last_request_sequence",2,"requests_completed",0,
                "minimum_system_available_bytes",1610612735L,"dsp_attributed_bytes_measured",true,
                "memory_threshold_is_not_peak_memory_proof",false,"extra",true).entrySet()){
            Map<String,Object> changed=terminal();changed.put(mutation.getKey(),mutation.getValue());
            rejects("terminal mutation "+mutation.getKey(),()->Mobi047Contract.terminal(Mobi047Contract.json(changed),T,4321,1,1,0));
        }
        assertions+=Mobi047ProcessHostAssertions.run();
        System.out.println("Mobi047ContractHostTest PASS "+assertions+" assertions; synthetic host protocol only; phone_operations=0; native_model_executed=false");
    }
}
