import java.util.*;
import org.trillionnium.hepta.local.*;
/** Synthetic 0.12 profile/version mutations; no SDK or phone operation executes. */
@SuppressWarnings("unchecked")
public final class GenieX012ProfileHostTest {
 static int assertions;
 static void check(boolean x,String why){assertions++;if(!x)throw new AssertionError(why);}
 static Map<String,Object> profile(Object total,Object prefill){Map<String,Object> p=new HashMap<>();p.put("total_prompt_tokens",total);p.put("prompt_tokens",prefill);return p;}
 static Map<String,Object> budget(LocalRuntimeConfig c,int n){Map<String,Object> b=new HashMap<>();
 b.put("method","llama_tokenize_exact_same_input_ids");b.put("model_contract_sha256",c.profile.sha256);b.put("tokenizer_source_commit",ModelProfile.LLAMA_COMMIT);
 b.put("formatted_utf8_bytes",18000);b.put("checked",true);b.put("admitted",true);b.put("is_exact_token_count",true);b.put("context_tokens",c.contextTokens);
 b.put("generation_tokens",256);b.put("reserved_tokens",256);b.put("add_special",true);b.put("parse_special",true);b.put("input_ids_passed_directly",true);
 b.put("prompt_tokens_exact",n);b.put("input_ids_count",n);b.put("total_context_tokens",n+512);b.put("input_ids_sha256",String.join("",Collections.nCopies(64,"a")));return b;}
 public static void main(String[] a)throws Exception {
 check(LocalRuntimeConfig.SDK_VERSION.equals("0.12.0"),"SDK pin");
 check(LocalRuntimeConfig.SDK_COMMIT.equals("cbc93b313d6524b056d67975b8cc9f1f9977727b"),"SDK source pin");
 check(ModelProfile.LLAMA_COMMIT.equals("93cf736a8d1d46aa922e27eb64aa712bcd5ebc30"),"llama pin");
 check(LocalRuntimeConfig.matchesSdkVersion("v0.12.0")&&LocalRuntimeConfig.matchesSdkVersion("0.12.0"),"official version formats");
 for(Object v:new Object[]{"0.10.0","v0.11.0","0.12.0 ","v0.12.0-dev",12,null})check(!LocalRuntimeConfig.matchesSdkVersion(v),"reject old/malformed version");
 LocalRuntimeConfig d=LocalRuntimeConfig.defaults();check(d.profile==ModelProfile.LFM3&&d.compute.equals("npu")&&d.contextTokens==8192&&d.threads==4,"original default");
 for(int context:new int[]{4096,8192})for(String compute:new String[]{"npu","gpu"}){
  LocalRuntimeConfig c=new LocalRuntimeConfig(ModelProfile.LFM3,compute,context,4);int n=context-512;Map<String,Object>b=budget(c,n);
  for(Object pre:new Object[]{0,1,n/2,n,(long)n})check(NativeBudgetVerifier.validProfile(b,c,256,profile(n,pre)),"full count uses total including reused tokens");
  for(Object pre:new Object[]{-1,n+1,Long.MAX_VALUE,(double)n,""+n,true,null})check(!NativeBudgetVerifier.validProfile(b,c,256,profile(n,pre)),"prefill type/range");
  for(Object total:new Object[]{0,-1,n-1,n+1,Long.MAX_VALUE,(double)n,""+n,true,null})check(!NativeBudgetVerifier.validProfile(b,c,256,profile(total,n)),"complete input exact binding");
  Map<String,Object> legacy=profile(n,n);legacy.remove("total_prompt_tokens");check(!NativeBudgetVerifier.validProfile(b,c,256,legacy),"legacy prompt field insufficient");
  legacy=profile(n,n);legacy.remove("prompt_tokens");check(!NativeBudgetVerifier.validProfile(b,c,256,legacy),"actual prefill required");
  check(!NativeBudgetVerifier.validProfile(b,c,256,null),"absent profile");
  check(!NativeBudgetVerifier.validProfile(budget(c,n+1),c,256,profile(n+1,n+1)),"overflow remains rejected");
 }
 UiVenusContractHostTest.main(a);
 for(Object pre:new Object[]{0,300,600}){Map<String,Object> r=UiVenusContractHostTest.receipt();((Map<String,Object>)r.get("profile")).put("prompt_tokens",pre);check(UiVenusContract.verifyCore(r,UiVenusContractHostTest.artifacts,UiVenusContractHostTest.x,0).isEmpty(),"visual total count uses full input");}
 for(Object pre:new Object[]{-1,601,600.0,"600",null}){Map<String,Object> r=UiVenusContractHostTest.receipt();((Map<String,Object>)r.get("profile")).put("prompt_tokens",pre);check(!UiVenusContract.verifyCore(r,UiVenusContractHostTest.artifacts,UiVenusContractHostTest.x,0).isEmpty(),"visual malformed prefill");}
 for(Object total:new Object[]{599,8190,600.0,"600",null}){Map<String,Object> r=UiVenusContractHostTest.receipt();((Map<String,Object>)r.get("profile")).put("total_prompt_tokens",total);check(!UiVenusContract.verifyCore(r,UiVenusContractHostTest.artifacts,UiVenusContractHostTest.x,0).isEmpty(),"visual total binding or overflow");}
 Map<String,Object> r=UiVenusContractHostTest.receipt();((Map<String,Object>)r.get("sampler_requested")).remove("set_fields");check(!UiVenusContract.verifyCore(r,UiVenusContractHostTest.artifacts,UiVenusContractHostTest.x,0).isEmpty(),"explicit numeric sampler mask required");
 System.out.println("PASS "+assertions+" GenieX 0.12 Java profile/source contracts; synthetic only, phone_operations=0");
 }
}
