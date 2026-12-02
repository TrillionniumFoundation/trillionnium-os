package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** Current full History, current pure terminal member; real Android IO remains absent. */
public final class ProfileHistoryFirstRefusalHostTest {
    private static final JSONArray CASES=new JSONArray();
    private static int checks;
    private interface Work {void run()throws Exception;}
    private static void yes(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    private static void test(String name,Work body)throws Exception{body.run();CASES.put(name);}
    private static String raw(){return ForegroundConcurrencyHostTest.raw(0);}
    private static String changed(){return raw().replace("cc00009","cc00008");}
    private static ProfileTarget target(){return ForegroundConcurrencyHostTest.TARGET;}
    private static PublicProfileRecentHistory.Baseline fresh()throws Exception{return ForegroundConcurrencyHostTest.baseline();}
    private static String refuse(HistoryLatchSequenceHost.Call call)throws Exception{return HistoryLatchSequenceHost.refuse(call);}
    private static PublicProfileRecentHistory.Baseline failed()throws Exception{
        PublicProfileRecentHistory.Baseline b=fresh();
        yes("PUBLIC_HISTORY_PROTECTED_CHANGED".equals(refuse(()->b.requireTargetAbsent(changed(),target(),1001))),"first guard");
        return b;
    }
    private static JSONObject detail(PublicProfileRecentHistory.Baseline b)throws Exception{
        String s=b.firstRefusalDiagnostic();yes(s!=null,"missing captured first refusal");return new JSONObject(s);
    }
    private static JSONObject terminal()throws Exception{
        return new JSONObject().put("schema","hepta.background-broker-terminal.v1").put("state","CLEANUP_UNKNOWN")
                .put("reason","FRAMEWORK_OPERATION_FAILED").put("profile_custody_retained",true).put("release_confirmed",false);
    }
    private static void append(JSONObject t,PublicProfileRecentHistory.Baseline b){
        HistoryDiagnosticTerminal.appendProfileHistoryDiagnostic(t,b,"e42b1887b1634cef8903c3568a053eeb",
                "c53435cb-9c5c-4d69-811b-2084f1800c42","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",912);
    }
    private static String repeat(String s,int n){StringBuilder b=new StringBuilder();for(int i=0;i<n;i++)b.append(s);return b.toString();}
    private static int bytes(String s){return s.getBytes(StandardCharsets.UTF_8).length;}
    public static void main(String[] args)throws Exception{
        test("no_failure_has_no_diagnostic_and_no_terminal_delta",()->{
            PublicProfileRecentHistory.Baseline b=fresh();b.requireTargetAbsent(raw(),target(),1001);
            yes(b.firstRefusalDiagnostic()==null,"success creates failure");JSONObject t=terminal();String original=t.toString();
            append(t,b);yes(original.equals(t.toString()),"successful history altered terminal");
        });
        test("first_reason_and_actual_refused_pair_survive_restored_history",()->{
            PublicProfileRecentHistory.Baseline b=failed();String frozen=b.firstRefusalDiagnostic();
            yes("PUBLIC_HISTORY_PREVIOUS_REFUSAL".equals(refuse(()->b.requireTargetAbsent(raw(),target(),1002))),"latch");
            yes(frozen.equals(b.firstRefusalDiagnostic()),"later call replaced raw");
            JSONObject d=detail(b);yes("PUBLIC_HISTORY_PROTECTED_CHANGED".equals(d.getString("reason")),"cause lost");
            yes("BASELINE_COMPARE".equals(d.getString("stage"))&&d.getLong("observed_elapsed_ms")==1001,"stage/time");
            yes(d.getLong("last_successful_elapsed_ms")==1000&&d.getBoolean("raw_pair_complete"),"last advanced");
            yes(raw().equals(d.getJSONObject("raw_texts").getString("comparison_before")),"comparison bytes");
            yes(changed().equals(d.getJSONObject("raw_texts").getString("rejected")),"refused bytes");
        });
        test("census_hashes_describe_rejected_read_not_last_successful",()->{
            JSONObject d=detail(failed());JSONObject a=d.getJSONObject("baseline_census"),l=d.getJSONObject("last_successful_census"),r=d.getJSONObject("rejected_census");
            yes(a.getString("raw_sha256").equals(ProfileIdentity.sha(raw()))&&l.getString("raw_sha256").equals(ProfileIdentity.sha(raw())),"prior hashes");
            yes(r.getString("raw_sha256").equals(ProfileIdentity.sha(changed()))&&r.getInt("raw_bytes")==bytes(changed()),"refused hash/bytes");
            yes(r.getBoolean("parsed_snapshot_available")&&!a.getString("protected_history_sha256").equals(r.getString("protected_history_sha256")),"comparison diagnostic");
        });
        test("later_invalid_census_does_not_replace_or_leak_into_first",()->{
            PublicProfileRecentHistory.Baseline b=failed();String first=b.firstRefusalDiagnostic();
            for(int i=0;i<4;i++){final int at=i;yes("PUBLIC_HISTORY_PREVIOUS_REFUSAL".equals(refuse(()->b.requireTargetAbsent("PRIVATE_LATER_VALUE_"+at,target(),0))),"later refused");}
            yes(first.equals(b.firstRefusalDiagnostic())&&!first.contains("PRIVATE_LATER_VALUE"),"later raw leaked");
            yes("PUBLIC_HISTORY_PROTECTED_CHANGED".equals(b.evidence().get("history_refusal_reason")),"first evidence reason");
        });
        test("observation_failure_keeps_original_owned_claims_without_new_authority",()->{
            PublicProfileRecentHistory.Baseline b=fresh();BackgroundOwnedSingleTask.Task root=ForegroundConcurrencyHostTest.root(200);
            refuse(()->b.observe(changed(),target(),root,null,7,1001));JSONObject d=detail(b);
            yes(d.getInt("attempt_root_id")==200&&d.getInt("attempt_display_id")==7,"attempt tuple");
            yes(d.getJSONArray("owned_ids_in_this_comparison").length()==1,"owned context");
            yes(!b.ownedAbsent()&&Boolean.TRUE.equals(b.evidence().get("history_refusal_latched")),"failed state relaxed");
            yes("PUBLIC_HISTORY_PREVIOUS_REFUSAL".equals(refuse(()->b.observe(raw(),target(),ForegroundConcurrencyHostTest.root(201),null,7,1002))),"new claim admitted");
            yes(new JSONObject(b.evidence()).getJSONArray("owned_task_ids").length()==1,"later failure altered retained claims");
        });
        test("parsed_observation_retains_first_code_and_exact_raw",()->{
            PublicProfileRecentHistory.Baseline b=fresh();String bad=changed();
            try(ProfileTaskPolicy.Recents.Observation p=ProfileTaskPolicy.Recents.parseObservation(bad)){
                refuse(()->b.observeParsed(bad,p,target(),ForegroundConcurrencyHostTest.root(200),null,7,1001));
            }
            JSONObject d=detail(b);yes("observe".equals(d.getString("operation"))&&bad.equals(d.getJSONObject("raw_texts").getString("rejected")),"parsed raw");
        });
        test("first_baseline_compare_and_latest_successful_read_are_distinct",()->{
            PublicProfileRecentHistory.Baseline b=fresh();String later=ForegroundConcurrencyHostTest.raw(1);b.requireTargetAbsent(later,target(),1001);
            String bad=later.replace("cc00009","cc00008");refuse(()->b.requireTargetAbsent(bad,target(),1002));JSONObject d=detail(b);
            yes("baseline".equals(d.getString("comparison_before_role"))&&raw().equals(d.getJSONObject("raw_texts").getString("comparison_before")),"wrong compared read");
            yes(d.getJSONObject("last_successful_census").getString("raw_sha256").equals(ProfileIdentity.sha(later)),"last successful erased");
            yes(d.getLong("last_successful_elapsed_ms")==1001,"wrong last time");
        });
        test("last_history_age_reversal_captures_actual_last_comparison",()->{
            PublicProfileRecentHistory.Baseline b=fresh();String aged=raw().replace("inactive for 0s","inactive for 1s");
            b.requireTargetAbsent(aged,target(),2000);
            yes("PUBLIC_HISTORY_AGE_REVERSED_OR_JUMPED".equals(refuse(()->b.requireTargetAbsent(raw(),target(),2001))),"age refusal");
            JSONObject d=detail(b);yes("LAST_COMPARE".equals(d.getString("stage"))&&"last_successful".equals(d.getString("comparison_before_role")),"last comparison stage");
            yes(aged.equals(d.getJSONObject("raw_texts").getString("comparison_before")),"captured baseline instead of last");
        });
        test("malformed_census_is_retained_without_claiming_parse_success",()->{
            PublicProfileRecentHistory.Baseline b=fresh();String malformed="ACTIVITY MANAGER RECENT TASKS\nnot a complete census\n";
            refuse(()->b.requireTargetAbsent(malformed,target(),1001));JSONObject d=detail(b);
            yes(!d.getJSONObject("rejected_census").getBoolean("parsed_snapshot_available"),"malformed parsed claim");
            yes(malformed.equals(d.getJSONObject("raw_texts").getString("rejected")),"malformed bytes lost");
            yes("ABSENCE_CENSUS".equals(d.getString("stage"))&&!b.ownedAbsent(),"malformed acceptance");
        });
        test("clock_reversal_is_first_cause_with_no_successful_clock_advance",()->{
            PublicProfileRecentHistory.Baseline b=fresh();yes("PUBLIC_HISTORY_CLOCK_REVERSED".equals(refuse(()->b.requireTargetAbsent(raw(),target(),999))),"clock cause");
            JSONObject d=detail(b);yes(d.getLong("observed_elapsed_ms")==999&&d.getLong("last_successful_elapsed_ms")==1000,"clock diagnostic");
            yes("CURRENT".equals(d.getString("stage")),"clock stage");
        });
        test("null_raw_is_explicitly_missing_not_a_fabricated_census",()->{
            PublicProfileRecentHistory.Baseline b=fresh();refuse(()->b.requireTargetAbsent(null,target(),1001));JSONObject d=detail(b);
            yes(!d.getJSONObject("rejected_census").getBoolean("raw_present")&&d.getJSONObject("rejected_census").isNull("raw_sha256"),"fabricated null raw");
            yes(!d.getBoolean("rejected_raw_complete")&&!d.getJSONObject("raw_texts").has("rejected"),"null complete");
        });
        test("oversized_raw_has_explicit_scan_omission_and_no_truncated_hash",()->{
            PublicProfileRecentHistory.Baseline b=fresh();String large=repeat("x",70000);refuse(()->b.requireTargetAbsent(large,target(),1001));JSONObject d=detail(b),r=d.getJSONObject("rejected_census");
            yes(r.getInt("raw_char_count")==70000&&!r.getBoolean("raw_byte_count_complete")&&r.isNull("raw_sha256"),"partial raw disguised as full");
            yes("raw_scan_bound".equals(r.getString("raw_scan_omission_reason"))&&!d.getBoolean("rejected_raw_complete"),"missing bound");
            yes(bytes(b.firstRefusalDiagnostic())<=24576,"unbounded first capture");
        });
        test("json_escape_expansion_is_bounded_without_slicing_raw",()->{
            PublicProfileRecentHistory.Baseline b=fresh();String escaped=repeat("\"\\\n",6000);refuse(()->b.requireTargetAbsent(escaped,target(),1001));JSONObject d=detail(b);
            yes(d.getJSONObject("rejected_census").getString("raw_sha256").equals(ProfileIdentity.sha(escaped)),"full digest lost");
            yes(!d.getBoolean("rejected_raw_complete")&&!d.getJSONObject("raw_texts").has("rejected"),"truncated raw stored");
            yes("serialized_diagnostic_bound".equals(d.getString("rejected_raw_omission_reason"))&&bytes(b.firstRefusalDiagnostic())<=24576,"escape bound");
        });
        test("returned_private_json_cannot_mutate_first_capture",()->{
            PublicProfileRecentHistory.Baseline b=failed();String original=b.firstRefusalDiagnostic();JSONObject d=detail(b);
            d.put("reason","FORGED");d.getJSONObject("raw_texts").put("rejected","FORGED");
            yes(original.equals(b.firstRefusalDiagnostic()),"mutable first capture");
        });
        test("ordinary_custody_evidence_has_no_raw_or_diagnostic_transport",()->{
            PublicProfileRecentHistory.Baseline b=failed();JSONObject e=new JSONObject(b.evidence());
            yes(!e.has("raw_texts")&&!e.has("public_profile_first_history_refusal")&&!e.toString().contains("ACTIVITY MANAGER"),"raw entered ordinary evidence");
            JSONObject d=detail(b);yes(!d.getBoolean("raw_text_model_input")&&!d.getBoolean("serialized_task_ids_grant_authority")
                    &&!d.getBoolean("provides_cleanup_proof")&&!d.getBoolean("allows_input_or_model_resumption"),"diagnostic claims authority");
        });
        test("private_terminal_binds_original_task_and_preserves_failure_fields",()->{
            PublicProfileRecentHistory.Baseline b=failed();JSONObject t=terminal(),before=new JSONObject(t.toString());append(t,b);
            JSONObject d=t.getJSONObject("public_profile_first_history_refusal");yes(d.getInt("display_id")==912&&d.getString("task_id").startsWith("e42b"),"task binding");
            yes("private_task_broker_output".equals(d.getString("persistence_scope")),"scope");
            t.remove("public_profile_first_history_refusal");yes(before.similar(t),"original decision changed");
        });
        test("terminal_limit_discards_raw_explicitly_without_replacing_first_reason",()->{
            PublicProfileRecentHistory.Baseline b=failed();String original=b.firstRefusalDiagnostic();JSONObject t=terminal().put("existing_diagnostic",repeat("x",27000));append(t,b);
            JSONObject d=t.getJSONObject("public_profile_first_history_refusal");
            yes(!d.getBoolean("comparison_before_raw_complete")&&!d.getBoolean("raw_pair_complete"),"terminal bound not applied");
            yes(bytes(t.toString())<=31744&&"PUBLIC_HISTORY_PROTECTED_CHANGED".equals(d.getString("reason")),"terminal cause/bound");
            yes(original.equals(b.firstRefusalDiagnostic()),"terminal trim changed frozen first detail");
        });
        test("utf8_terminal_limit_is_measured_in_bytes",()->{
            PublicProfileRecentHistory.Baseline b=failed();JSONObject t=terminal().put("existing_diagnostic",repeat("雪",9600));String before=t.toString();append(t,b);
            yes(!t.has("public_profile_first_history_refusal")||bytes(t.toString())<=31744,"UTF8 overflow");
            t.remove("public_profile_first_history_refusal");yes(before.equals(t.toString()),"existing Unicode changed");
        });
        test("no_room_preserves_original_terminal_byte_for_byte",()->{
            JSONObject t=terminal().put("existing_diagnostic",repeat("x",33000));String before=t.toString();append(t,failed());
            yes(before.equals(t.toString()),"diagnostic displaced original terminal");
        });
        test("terminal_detail_does_not_restore_custody_or_grant_retained_cleanup",()->{
            PublicProfileRecentHistory.Baseline b=failed();JSONObject t=terminal();append(t,b);
            yes(!b.ownedAbsent()&&!t.getBoolean("release_confirmed")&&t.getBoolean("profile_custody_retained"),"cleanup claimed");
            BackgroundOwnedSingleTask.Task root=ForegroundConcurrencyHostTest.root(200),leaf=ForegroundConcurrencyHostTest.leaf(300,root);
            yes("PUBLIC_RETAINED_ORIGINAL_BINDER_MISSING".equals(refuse(()->b.beginRetainedCleanup(raw(),target(),root,leaf,7,1002))),"serialized diagnostic authorized cleanup");
        });
        System.out.println(new JSONObject().put("schema","hepta.profile-history-first-refusal-cases.v1").put("passed",true)
                .put("cases",CASES.length()).put("assertions",checks).put("case_names",CASES)
                .put("full_current_history_compiled",true).put("current_terminal_member_compiled",true)
                .put("framework_and_clock_synthetic",true).put("phone_operations",0));
    }
}
