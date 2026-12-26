package org.trillionnium.hepta.review.moto;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Public synthetic HOST contract tests. No Android dispatch, task authority or production stub. */
public final class MotoStrictContractHost {
  interface Case {void run() throws Exception;}
  static final JSONArray cases=new JSONArray();
  static int checks=0,failures=0;
  static final String SET=repeat("a",64), OTHER=repeat("b",64);
  static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
  static String repeat(String s,int n){StringBuilder b=new StringBuilder();while(n-->0)b.append(s);return b.toString();}
  static void test(String name,Case c){int start=checks;JSONObject r=new JSONObject().put("name",name);
    try{c.run();r.put("passed",true);}catch(Throwable x){failures++;r.put("passed",false).put("error",x.getClass().getName()+": "+x.getMessage());}
    cases.put(r.put("checks",checks-start));
  }
  static MotoReceiptContract.BindingFixture binding(){return new MotoReceiptContract.BindingFixture();}
  static MotoReceiptContract.StepFixture step(){return new MotoReceiptContract.StepFixture();}
  static JSONObject ordinary(){
    MotoReceiptContract.BindingFixture b=binding();MotoReceiptContract.StepFixture s=step();
    return new JSONObject().put("accepted",true).put("dispatch_attempted",true).put("physical_input",false)
      .put("task_id",b.task).put("generation",b.generation).put("owner_sha256",b.ownerSha)
      .put("authorization_sha256",b.authorizationSha).put("target_sha256",b.target.sha256)
      .put("model_run_id",b.modelRun).put("observation_id",s.source.id).put("action",s.action)
      .put("display_id",7).put("task_id_android",42).put("source_window_set_sha256",SET)
      .put("unrelated","preserved");
  }
  static void common(JSONObject r)throws Exception{MotoReceiptContract.requireCommon(r,binding(),step(),42);}
  static void refused(JSONObject r,boolean missing)throws Exception{
    String original=r.toString();boolean rejected=false;
    try{common(r);}catch(JSONException e){check(missing,"only missing keys use JSONException");rejected=true;}
    catch(IllegalStateException e){check(!missing,"wrong value remains predicate refusal");check(e.getMessage().equals("MOTO_NOTES_RETURN_BINDING_OR_EFFECT_UNCONFIRMED"),"actual refusal label");rejected=true;}
    check(rejected,"return refused");check(original.equals(r.toString()),"consumer never rewrites input");
  }
  public static void main(String[] args)throws Exception{
    test("baseline_missing_replay_is_not_no_effect",()->{
      JSONObject r=ordinary();check(r.getBoolean("accepted")&&r.getBoolean("dispatch_attempted"),"effect flags retained");
      refused(r,true);check(!r.has("replay_allowed"),"consumer did not default missing field");
    });
    test("baseline_one_lf_tolerance_is_recorded",()->{
      check(MotoStrictBaselineContract.bodyMatches("a","a\n"),"629 accepts one extra LF");
      check(!MotoStrictBaselineContract.bodyMatches("a","a\r\n"),"629 does not accept arbitrary CRLF");
    });
    test("public_producer_adds_boolean_before_result_serialization",()->{
      JSONObject r=ordinary(),before=new JSONObject(r.toString());
      MotoReceiptContract.producerFinished(r,1234);
      check(Boolean.FALSE.equals(r.get("replay_allowed")),"explicit JSON false");
      check(r.getLong("finished_elapsed_ms")==1234,"supplied clock value retained");
      for(java.util.Iterator<String> i=before.keys();i.hasNext();){String k=i.next();check(before.get(k).equals(r.get(k)),"existing field "+k);}
      check(r.length()==before.length()+2,"only completion time and replay field added");
      common(r);check(true,"actual common return predicate accepts");
    });
    test("producer_does_not_invent_effect",()->{
      JSONObject r=new JSONObject();MotoReceiptContract.producerFinished(r,1);
      check(r.length()==2,"only completion metadata");
      check(!r.has("accepted")&&!r.has("dispatch_attempted")&&!r.has("physical_input"),"no effect defaults");
      refused(r,true);
    });
    test("actual629_common_contract_does_not_require_top_level_window_key",()->{
      JSONObject r=ordinary().put("replay_allowed",false);check(!r.has("window_set_sha256"),"original AX shape");
      common(r);check(SET.equals(r.getString("source_window_set_sha256")),"source evidence unchanged");
    });
    String[] effects={"accepted","dispatch_attempted","physical_input"};
    for(int i=0;i<effects.length;i++){final String k=effects[i];final boolean value="physical_input".equals(k);
      test("producer_does_not_upgrade_"+k,()->{
        JSONObject r=ordinary().put(k,value);MotoReceiptContract.producerFinished(r,7);
        check(r.getBoolean(k)==value,"negative effect unchanged");refused(r,false);
      });
    }
    Object[] replay={true,JSONObject.NULL,"false",0,1};
    for(int i=0;i<replay.length;i++){final Object value=replay[i];test("consumer_rejects_replay_variant_"+i,()->refused(ordinary().put("replay_allowed",value),false));}
    String[] identities={"task_id","generation","owner_sha256","authorization_sha256","target_sha256","model_run_id","observation_id","action"};
    for(int i=0;i<identities.length;i++){final String k=identities[i];
      test("consumer_rejects_changed_"+k,()->refused(ordinary().put("replay_allowed",false).put(k,"changed"),false));
    }
    test("consumer_rejects_changed_display",()->refused(ordinary().put("replay_allowed",false).put("display_id",0),false));
    test("consumer_rejects_changed_android_task",()->refused(ordinary().put("replay_allowed",false).put("task_id_android",43),false));
    test("consumer_rejects_missing_model_identity",()->{JSONObject r=ordinary().put("replay_allowed",false);r.remove("model_run_id");refused(r,true);});
    String[] owners={"plain body","first\nsecond","terminal\n","terminal\r","terminal\r\n","literal\\n\u4e2d\u6587"};
    for(int i=0;i<owners.length;i++){final String owner=owners[i];
      test("literal_owner_"+i,()->{
        byte[] before=owner.getBytes(StandardCharsets.UTF_8);
        check(MotoStrictCandidateContract.bodyMatches(owner,owner),"exact body accepted");
        check(!MotoStrictCandidateContract.bodyMatches(owner,owner+"\n"),"one extra LF refused");
        check(!MotoStrictCandidateContract.bodyMatches(owner,owner+repeat("\n",40)),"forty LF cannot prove final success");
        check(!MotoStrictCandidateContract.bodyMatches(owner," "+owner),"no leading-space normalization");
        check(Arrays.equals(before,owner.getBytes(StandardCharsets.UTF_8)),"owner unchanged");
      });
      test("draft_exact_forty_lf_"+i,()->{
        check(MotoStrictCandidateContract.originalBodyWithExtraLf(owner,owner+repeat("\n",40)),"only known draft mutation");
        check(!MotoStrictCandidateContract.originalBodyWithExtraLf(owner,owner+repeat("\n",39)),"39 refused");
        check(!MotoStrictCandidateContract.originalBodyWithExtraLf(owner,owner+repeat("\n",41)),"41 refused");
        check(!MotoStrictCandidateContract.originalBodyWithExtraLf(owner,owner+repeat("\n",39)+"\r"),"CR suffix refused");
        check(!MotoStrictCandidateContract.originalBodyWithExtraLf(owner,owner),"exact final does not request repair");
        check(!MotoStrictCandidateContract.originalBodyWithExtraLf(owner+"x",owner+repeat("\n",40)),"wrong owner refused");
        check(MotoStrictCandidateContract.originalBodyWithExtraLf(owner,owner+repeat("\n",40))
            ==MotoStrictBaselineContract.originalBodyWithExtraLf(owner,owner+repeat("\n",40)),"draft guard remains original");
      });
    }
    test("null_body_values_refused",()->{
      check(!MotoStrictCandidateContract.bodyMatches(null,null),"null owner");
      check(!MotoStrictCandidateContract.bodyMatches("a",null),"null actual");
      check(!MotoStrictCandidateContract.originalBodyWithExtraLf(null,repeat("\n",40)),"null draft owner");
      check(!MotoStrictCandidateContract.originalBodyWithExtraLf("a",null),"null draft actual");
    });
    test("owner_cr_lf_never_normalized",()->{
      check(!MotoStrictCandidateContract.bodyMatches("x\r\n","x\n"),"CRLF versus LF");
      check(!MotoStrictCandidateContract.bodyMatches("x\n","x"),"terminal LF retained");
      check(!MotoStrictCandidateContract.bodyMatches("x\r","x"),"terminal CR retained");
      check(!MotoStrictCandidateContract.bodyMatches("x\\n","x\n"),"literal escape retained");
    });
    JSONObject r=new JSONObject().put("schema","hepta.moto629.mac-public-producer-strict-contract-tests.v2")
      .put("passed",failures==0).put("cases",cases.length()).put("checks",checks).put("failures",failures)
      .put("case_results",cases).put("source_excerpts_compiled",true).put("stampInputBinding_tests_counted",false).put("android_producer_dispatch_executed",false).put("full_production_classes_compiled",false)
      .put("production_named_stubs",false).put("android_operations",0).put("phone_operations",0)
      .put("model_executions",0).put("business_success_claimed",false);
    System.out.println(r.toString(2));if(failures!=0)throw new AssertionError("contract failures: "+failures);
  }
}
