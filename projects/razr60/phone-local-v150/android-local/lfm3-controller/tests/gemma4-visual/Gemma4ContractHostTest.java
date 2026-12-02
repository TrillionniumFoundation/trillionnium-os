package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Synthetic complete native-result fixtures. This contract is not an action authorization. */
public final class Gemma4ContractHostTest {
    private static final VlmResultContract.Profile P=VlmResultContract.GEMMA4_E2B_VL;
    private static byte[] template;
    private static final List<Object> cases=new ArrayList<Object>();
    private interface Change {void apply(VlmResultContractHostTest.F f)throws Exception;}
    private static byte[] b(String s){return s.getBytes(StandardCharsets.UTF_8);}
    private static String sha(byte[] x){return VlmResultContract.sha256(x);}
    private static VlmResultContractHostTest.F fixture()throws Exception {
        VlmResultContractHostTest.F f=new VlmResultContractHostTest.F();
        f.request.put("profile",P.id);f.request();f.r.put("profile",P.id);
        f.r.put("model_filename",P.modelFilename);f.r.put("model_bytes",P.modelBytes);f.r.put("model_sha256",P.modelSha256);
        f.r.put("projector_filename",P.projectorFilename);f.r.put("projector_bytes",P.projectorBytes);f.r.put("projector_sha256",P.projectorSha256);
        f.r.put("architecture",P.architecture);f.r.put("tokenizer_pre",P.tokenizerPre);f.r.put("tokenizer_model",P.tokenizerModel);
        f.sidecars.put("gguf-chat-template.jinja",template.clone());
        f.r.put("chat_template_sha256",P.templateSha256);f.r.put("chat_template_bytes",(long)template.length);
        format(f,"original system","original prompt","<|turn>system\noriginal system<turn|>\n<|turn>user\n<__media__>original prompt<turn|>\n<|turn>model\n");
        return f;
    }
    private static void format(VlmResultContractHostTest.F f,String system,String prompt,String formatted){
        f.inputs.put("system.txt",b(system));f.inputs.put("prompt.txt",b(prompt));
        for(String name:new String[]{"system","prompt"}){String hash=sha(f.inputs.get(name+".txt"));f.request.put(name+"_sha256",hash);f.r.put(name+"_sha256",hash);}
        f.request();f.sidecars.put("formatted-prompt.txt",b(formatted));f.r.put("formatted_prompt_sha256",sha(b(formatted)));f.seal();
    }
    private static VlmResultContract.Expected expected(VlmResultContractHostTest.F f,VlmResultContract.Lifecycle life,long now){
        return f.expected(f.owner,f.taskOwner,VlmResultContractHostTest.WORKER_TICKS,now,life,P);
    }
    private static List<String> errors(VlmResultContractHostTest.F f){return VlmResultContract.verify(f.r,f.sidecars,expected(f,VlmResultContractHostTest.GOOD,VlmResultContractHostTest.NOW),0);}
    private static void record(String name,boolean accept,List<String> failures){
        boolean passed=accept==failures.isEmpty();
        Map<String,Object> row=new java.util.LinkedHashMap<String,Object>();row.put("name",name);row.put("expected_accept",accept);row.put("pass",passed);row.put("errors",failures);cases.add(row);
        if(!passed)throw new AssertionError(name+": "+failures);
    }
    private static void rejects(String name,Change change)throws Exception{VlmResultContractHostTest.F f=fixture();change.apply(f);f.seal();record(name,false,errors(f));}
    @SuppressWarnings("unchecked")
    public static void main(String[] args)throws Exception{
        VlmResultContractHostTest.template=Files.readAllBytes(Paths.get(args[0]));
        template=Files.readAllBytes(Paths.get(args[1]));
        if(!sha(VlmResultContractHostTest.template).equals(VlmResultContract.GUI_OWL_4B.templateSha256)||template.length!=18569||!sha(template).equals(P.templateSha256))
            throw new AssertionError("actual complete pinned templates required");
        if(VlmResultContract.named(P.id)!=P||!"gemma4".equals(P.architecture)||!"".equals(P.tokenizerPre)||!"gemma4".equals(P.tokenizerModel))
            throw new AssertionError("independently observed exact GGUF metadata");
        Map<String,Object> rendered=VlmResultContract.jsonObject(Files.readAllBytes(Paths.get(args[2])));
        if(!Boolean.TRUE.equals(rendered.get("all_pass")))throw new AssertionError("actual template oracle required");
        for(Object row:(List<?>)rendered.get("vectors")){
            Map<String,Object> v=(Map<String,Object>)row;VlmResultContractHostTest.F f=fixture();
            String formatted=(String)v.get("rendered");
            if(!sha(b(formatted)).equals(v.get("rendered_sha256")))throw new AssertionError("oracle bytes");
            format(f,(String)v.get("system"),(String)v.get("prompt"),formatted);
            String name=(String)v.get("name");boolean accept;
            if(name.equals("ascii")||name.equals("chinese")||name.equals("multiline_internal")||name.equals("unicode_space")){
                if(!Boolean.TRUE.equals(v.get("expected_contract_accept")))throw new AssertionError("normal actual formatter must preserve exact bytes");
                accept=true;
            }else if(name.equals("empty_system")){
                if(!"".equals(v.get("system"))||!Boolean.TRUE.equals(v.get("expected_contract_accept")))throw new AssertionError("exact empty-system formatter vector");
                // Rendering an empty system is possible; the original request-file contract refuses a zero-byte system.txt.
                accept=false;
            }else if(name.equals("system_outer_whitespace")||name.equals("prompt_outer_whitespace")){
                if(!Boolean.FALSE.equals(v.get("expected_contract_accept")))throw new AssertionError("official formatter actually changes these bytes");
                accept=false;
            }else throw new AssertionError("unexpected template oracle vector");
            record("actual_jinja_"+name,accept,errors(f));
        }
        for(final String key:new String[]{"model_sha256","projector_sha256","architecture","tokenizer_pre","tokenizer_model","chat_template_sha256","lm_device","vision_device"})
            rejects("wrong_pinned_"+key,f->f.r.put(key,f.r.get(key)+"-changed"));
        for(final String key:new String[]{"template_enable_thinking","native_tools_argument","automatic_device_fallback","context_shift_used","input_image_transformed_by_worker"})
            rejects("forbidden_"+key,f->f.r.put(key,true));
        rejects("false_counted_evaluated_identity",f->f.r.put("same_chunks_counted_and_evaluated",false));
        rejects("extra_native_authority_field",f->f.r.put("model_may_dispatch",true));
        rejects("wrong_request_profile_even_rehashed",f->{f.request.put("profile",VlmResultContract.GUI_OWL_4B.id);f.request();});
        rejects("old_diagnostic_profile_not_generic_worker",f->{f.request.put("profile","gemma4-e2b-qat-q4_0");f.request();f.r.put("profile","gemma4-e2b-qat-q4_0");});
        rejects("missing_media_marker_rehashed",f->{byte[] text=b(new String(f.sidecars.get("formatted-prompt.txt"),StandardCharsets.UTF_8).replace("<__media__>","<|image_pad|>"));f.sidecars.put("formatted-prompt.txt",text);f.r.put("formatted_prompt_sha256",sha(text));});
        rejects("additional_media_marker_rehashed",f->{byte[] text=b(new String(f.sidecars.get("formatted-prompt.txt"),StandardCharsets.UTF_8)+"<__media__>");f.sidecars.put("formatted-prompt.txt",text);f.r.put("formatted_prompt_sha256",sha(text));});
        // Preserve the independent pre-mutation frame while rehashing every changed receipt.
        VlmResultContractHostTest.F foreign=fixture();VlmResultContract.Expected saved=expected(foreign,VlmResultContractHostTest.GOOD,VlmResultContractHostTest.NOW);
        foreign.owner.put("window_id",92L);foreign.owner();foreign.seal();
        record("captured_frame_cannot_be_rebound",false,VlmResultContract.verify(foreign.r,foreign.sidecars,saved,0));
        for(final String key:new String[]{"task_id","generation","scope_token","app_uid","worker_pid","app_start_ticks"})
            rejects("foreign_"+key,f->{Object old=f.r.get(key);f.r.put(key,old instanceof Number?((Number)old).longValue()+1:old+"0");});
        rejects("deadline_over_original_300_seconds",f->{long d=VlmResultContractHostTest.START+300000000001L;f.request.put("deadline_monotonic_ns",d);f.request();f.r.put("deadline_monotonic_ns",d);});
        rejects("native_return_after_original_deadline",f->f.r.put("ended_monotonic_ns",VlmResultContractHostTest.DEADLINE+1));
        VlmResultContractHostTest.F cancelled=fixture();
        record("independent_cancelled_lifecycle",false,VlmResultContract.verify(cancelled.r,cancelled.sidecars,expected(cancelled,new VlmResultContract.Lifecycle(true,true,true,true,true,true),VlmResultContractHostTest.NOW),0));
        VlmResultContractHostTest.F late=fixture();
        record("java_acceptance_after_original_deadline",false,VlmResultContract.verify(late.r,late.sidecars,expected(late,VlmResultContractHostTest.GOOD,VlmResultContractHostTest.DEADLINE+1),0));
        VlmResultContractHostTest.F unknown=fixture();
        record("independent_unknown_cleanup",false,VlmResultContract.verify(unknown.r,unknown.sidecars,expected(unknown,new VlmResultContract.Lifecycle(true,false,true,true,true,false),VlmResultContractHostTest.NOW),0));
        Map<String,Object> report=new java.util.LinkedHashMap<String,Object>();
        report.put("schema","hepta.gemma4-visual.native-contract-host.v1");report.put("all_pass",true);report.put("case_count",cases.size());report.put("cases",cases);
        report.put("complete_receipt_fields",VlmResultContract.requiredReceiptFields().size());report.put("template_sha256",sha(template));report.put("native_inference",false);report.put("phone_operations",0);
        report.put("actions_authorized",false);report.put("complete_native_and_model_fixtures_are_synthetic",true);
        Files.write(Paths.get(args[3]),VlmResultContractHostTest.json(report));System.out.println("PASS "+cases.size()+" Gemma4 visual contract cases");
    }
}
