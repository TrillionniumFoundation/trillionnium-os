package org.trillionnium.hepta.background;

import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Executes the real compiled Broker audit; it never constructs a Broker or touches Android. */
public final class PrepareFirstFailureHost {
    interface Case {void run()throws Exception;}
    static final List<JSONObject> rows=new ArrayList<JSONObject>();
    static int assertions;
    static void need(boolean value,String reason){assertions++;if(!value)throw new AssertionError(reason);}
    static void test(String name,Case c){
        JSONObject row=new JSONObject().put("name",name);
        try{c.run();row.put("passed",true);}catch(Throwable error){row.put("passed",false).put("error_class",error.getClass().getName());}
        rows.add(row);System.out.println((row.getBoolean("passed")?"PASS ":"FAIL ")+name);
    }
    static BackgroundDisplayBroker.PublicPolicyFailureAudit audit(){return new BackgroundDisplayBroker.PublicPolicyFailureAudit();}
    static JSONObject first(BackgroundDisplayBroker.PublicPolicyFailureAudit a){return new JSONObject(a.operationEvidence()).getJSONObject("first_failure");}
    static void record(BackgroundDisplayBroker.PublicPolicyFailureAudit a,Throwable e){
        a.recordOperation("prepare","d97360ec-01ae-4f1e-860f-13eeafbedf5b","FRAMEWORK_OPERATION_FAILED",e,123456L);
    }
    static final class Cyclic extends RuntimeException {Throwable next;@Override public synchronized Throwable getCause(){return next;}}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("fresh result path required");
        test("no_failure_is_not_a_new_admission",()->{
            JSONObject e=new JSONObject(audit().operationEvidence());
            need(e.getString("schema").equals("hepta.broker-operation-first-failure.v1")&&e.isNull("first_failure"),"empty diagnostic");
            for(String k:Arrays.asList("diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded"))need(Boolean.FALSE.equals(e.get(k)),k);
        });
        test("first_prepare_failure_survives_cleanup_phase_and_second_error",()->{
            BackgroundDisplayBroker.PublicPolicyFailureAudit a=audit();
            a.operationPhase(BackgroundDisplayBroker.PublicPolicyFailureAudit.OperationPhase.PROFILE_PHYSICAL_AFTER_LAUNCH);
            record(a,new IllegalStateException("PRIVATE_DO_NOT_RECORD"));String first=first(a).toString();
            a.operationPhase(BackgroundDisplayBroker.PublicPolicyFailureAudit.OperationPhase.RESPONSE_FIELDS);
            a.recordOperation("close","later","CLEANUP_NOT_CONFIRMED",new SecurityException("another private message"),124000L);
            need(first(a).toString().equals(first),"first failure must be immutable");
            need(first(a).getString("phase").equals("PROFILE_PHYSICAL_AFTER_LAUNCH"),"original phase retained");
            need(first(a).getLong("observed_elapsed_ms")==123456L,"original clock retained");
        });
        test("reflection_wrapped_cause_type_without_exception_text",()->{
            BackgroundDisplayBroker.PublicPolicyFailureAudit a=audit();
            record(a,new InvocationTargetException(new IllegalArgumentException("PRIVATE_PROMPT_OR_PATH"),"PRIVATE_WRAPPER"));
            JSONObject f=first(a);need(f.getString("exception_class").equals("java.lang.reflect.InvocationTargetException"),"wrapper type");
            need(f.getString("cause_class").equals("java.lang.IllegalArgumentException"),"actual cause type");
            need(f.getJSONArray("cause_classes").length()==2,"actual two classes");
            need(!f.toString().contains("PRIVATE_"),"no private message retained");
        });
        test("cause_cycle_is_bounded_and_reported",()->{
            Cyclic a=new Cyclic(),b=new Cyclic();a.next=b;b.next=a;
            BackgroundDisplayBroker.PublicPolicyFailureAudit d=audit();record(d,a);JSONObject f=first(d);
            need(f.getBoolean("cause_chain_cycle")&&!f.getBoolean("cause_chain_truncated"),"cycle distinction");
            need(f.getJSONArray("cause_classes").length()==2,"one row per actual object");
        });
        test("deep_cause_chain_is_explicitly_truncated",()->{
            Throwable t=new IllegalStateException("PRIVATE_LEAF");for(int n=0;n<11;n++)t=new RuntimeException("PRIVATE_"+n,t);
            BackgroundDisplayBroker.PublicPolicyFailureAudit a=audit();record(a,t);JSONObject f=first(a);
            need(f.getBoolean("cause_chain_truncated")&&!f.getBoolean("cause_chain_cycle"),"truncation distinction");
            need(f.getJSONArray("cause_classes").length()==8,"bounded chain");
        });
        test("unclassified_framework_error_retains_real_type",()->{
            BackgroundDisplayBroker.PublicPolicyFailureAudit a=audit();record(a,new LinkageError("PRIVATE_LINKAGE"));
            need(first(a).getString("cause_class").equals("java.lang.LinkageError"),"actual error type");
            need(first(a).getString("category").equals("FRAMEWORK_ERROR"),"error category");
        });
        test("fixed_refusal_code_is_not_replaced_by_retirement",()->{
            BackgroundDisplayBroker.PublicPolicyFailureAudit a=audit();
            a.operationPhase(BackgroundDisplayBroker.PublicPolicyFailureAudit.OperationPhase.FINAL_OPERATION_GUARD);
            a.recordOperation("prepare","request-id","PROFILE_FOREIGN_TARGET_ROOT",new ProfileTaskPolicy.Refusal("PROFILE_FOREIGN_TARGET_ROOT"),11L);
            need(first(a).getString("code").equals("PROFILE_FOREIGN_TARGET_ROOT"),"typed original refusal code");
            need(BackgroundDisplayBroker.PublicPolicyFailureAudit.preserveOriginalFailure(Boolean.FALSE,"PROFILE_FOREIGN_TARGET_ROOT"),"prepare failure retained");
        });
        test("retirement_preserves_calendar_and_framework_failures",()->{
            for(String code:Arrays.asList("FRAMEWORK_OPERATION_FAILED","CALENDAR_NO_CHANGE","PROFILE_TASK_NOT_OBSERVED"))
                need(BackgroundDisplayBroker.PublicPolicyFailureAudit.preserveOriginalFailure(Boolean.FALSE,code),code);
        });
        test("retired_success_still_refuses_new_admission",()->{
            need(!BackgroundDisplayBroker.PublicPolicyFailureAudit.preserveOriginalFailure(Boolean.TRUE,"STALE"),"success may not remain admitted");
            need(!BackgroundDisplayBroker.PublicPolicyFailureAudit.preserveOriginalFailure("false","ERROR"),"string is not Boolean false");
            need(!BackgroundDisplayBroker.PublicPolicyFailureAudit.preserveOriginalFailure(Boolean.FALSE,""),"empty original error");
            need(!BackgroundDisplayBroker.PublicPolicyFailureAudit.preserveOriginalFailure(Boolean.FALSE,null),"null original error");
        });
        test("diagnostic_tokens_cannot_store_unbounded_private_values",()->{
            BackgroundDisplayBroker.PublicPolicyFailureAudit a=audit();
            a.recordOperation("PRIVATE /owner","/private/files/task","error with private text",new RuntimeException("private message"),1L);
            JSONObject f=first(a);need(f.getString("operation").equals("UNKNOWN")&&f.getString("request_id").equals("UNKNOWN"),"bounded tokens");
            need(f.getString("code").equals("FRAMEWORK_OPERATION_FAILED"),"fixed fallback");
            need(!f.toString().contains("private"),"no text value retained");
        });
        test("all_report_fields_are_closed_and_non_authoritative",()->{
            BackgroundDisplayBroker.PublicPolicyFailureAudit a=audit();record(a,new NullPointerException("PRIVATE"));
            JSONObject f=first(a);need(f.keySet().equals(new LinkedHashSet<String>(Arrays.asList("phase","observed_elapsed_ms","operation","request_id","code","exception_class","cause_class","cause_classes","cause_chain_cycle","cause_chain_truncated","category"))),"exact first-failure shape");
            Map<String,Object> e=a.operationEvidence();try{e.put("diagnostics_grant_authority",true);throw new AssertionError("mutable report");}catch(UnsupportedOperationException expected){assertions++;}
            need(Boolean.FALSE.equals(a.operationEvidence().get("diagnostics_grant_authority")),"authority remains false");
        });
        boolean passed=true;for(JSONObject r:rows)passed&=r.getBoolean("passed");
        JSONObject out=new JSONObject().put("schema","hepta.prepare-first-failure.host-cases.v1").put("all_pass",passed)
                .put("cases",rows.size()).put("assertions",assertions).put("results",new JSONArray(rows))
                .put("actual_production_audit_executed",true).put("android_framework_executed",false).put("phone_operations",0);
        Files.write(java.nio.file.Paths.get(args[0]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(out.toString());if(!passed)throw new AssertionError("first-failure cases failed");
    }
}
