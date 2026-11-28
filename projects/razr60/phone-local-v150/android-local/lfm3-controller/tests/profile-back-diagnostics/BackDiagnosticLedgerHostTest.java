package org.trillionnium.hepta.background;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Host-only ledger and original framing boundaries. This does not establish cleanup or phone success. */
public final class BackDiagnosticLedgerHostTest {
    static final String GEN="01234567-89ab-cdef-0123-456789abcdef";
    static final String ID="11234567-89ab-cdef-0123-456789abcdef";
    static final String NEXT="21234567-89ab-cdef-0123-456789abcdef";
    static final int DISPLAY=806,UID=1010182;
    static int assertions;
    static final List<String> cases=new ArrayList<String>();
    interface Work {void run()throws Exception;}
    static void check(boolean value,String name){assertions++;if(!value)throw new AssertionError(name);}
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);}
    static JSONObject copy(JSONObject value)throws Exception{return new JSONObject(value.toString());}
    static String hash(){char[] c=new char[64];Arrays.fill(c,'a');return new String(c);}
    static byte[] line(JSONObject value){return (value.toString()+"\n").getBytes(StandardCharsets.UTF_8);}
    static byte[] join(byte[]... rows)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();for(byte[] row:rows)out.write(row);return out.toByteArray();}
    static JSONObject binding(String id)throws Exception{return new JSONObject().put("generation",GEN).put("request_id",id)
            .put("request_sha256",hash()).put("display_id",DISPLAY).put("target_uid",UID);}
    static JSONObject receipt()throws Exception{return new JSONObject().put(ProfileBackDiagnostics.FIELD,
            ProfileBackDiagnostics.requestBindings(GEN,Arrays.asList(binding(ID),binding(NEXT)),true));}
    static JSONObject diagnostic(String id)throws Exception{return new JSONObject()
            .put("schema","hepta.profile-back-injection-diagnostic.v1").put("generation",GEN).put("request_id",id)
            .put("request_sha256",hash()).put("display_id",DISPLAY).put("target_uid",UID).put("inject_mode",1)
            .put("down_time_uptime_ms",123456).put("down_event_uptime_ms",123456).put("up_event_uptime_ms",123457)
            .put("down_attempted",true).put("down_returned",true).put("down_boolean",true).put("down_return_class","java.lang.Boolean")
            .put("up_attempted",true).put("up_returned",true).put("up_boolean",true).put("up_return_class","java.lang.Boolean")
            .put("phase","returned").put("exception_class",JSONObject.NULL).put("exception_cause_class",JSONObject.NULL)
            .put("model_input",false).put("action_authority",false);}
    static JSONObject terminal()throws Exception{
        JSONObject t=new JSONObject();
        for(String key:new String[]{"schema","generation","state","display_id","reason","release_confirmed",
                "boot_count_read_retirement_failure","owned_single_task","profile_cleanup","profile_cleanup_diagnostics",
                "profile_last_leaf_validation","profile_first_root_refusal","profile_permission_first_read_mismatch",
                "profile_custody_retained","display_scope_sha256","public_scope_admission_retired","public_surface_detach",
                "public_screen_lease","public_policy_diagnostics"})t.put(key,JSONObject.NULL);
        return t.put("schema","hepta.background-broker-terminal.v1").put("generation",GEN).put("display_id",DISPLAY)
                .put("reason","client_close").put("state","CLEANUP_UNKNOWN")
                .put("profile_cleanup",new JSONObject().put("public_foreign_recent_history",new JSONObject().put("marker","unchanged-history")));
    }
    static byte[] suffix(byte[] raw,JSONObject r){return ProfileBackDiagnostics.terminalSuffix(raw,r,GEN,DISPLAY,UID);}
    static void refuse(JSONObject r)throws Exception{check(suffix(join(line(diagnostic(ID)),line(terminal())),r)==null,"unbound ledger accepted");}
    static void rejected(Work work)throws Exception{boolean failed=false;try{work.run();}catch(Exception expected){failed=true;}check(failed,"invalid original framing accepted");}
    static ArchiveFraming framing(JSONObject r,byte[] output)throws Exception{return new ArchiveFraming(r,output);}
    public static void main(String[] args)throws Exception{
        final byte[] one=line(terminal()),two=join(one,one),three=join(one,one,one),prefix=line(diagnostic(ID));
        test("ledger_contains_only_hash_identity_and_deep_snapshot",()->{
            JSONObject b=binding(ID);JSONObject ledger=ProfileBackDiagnostics.requestBindings(GEN,Collections.singletonList(b),true);
            check(ledger.length()==6&&ledger.getJSONArray("requests").getJSONObject(0).length()==5,"closed ledger shape");
            check(!ledger.toString().contains("token")&&!ledger.toString().contains("deadline")&&!ledger.toString().contains("op"),"request body or token exposed");
            b.put("request_sha256","changed");check(hash().equals(ledger.getJSONArray("requests").getJSONObject(0).getString("request_sha256")),"ledger aliases mutable request");
        });
        test("no_prefix_bypasses_absent_invalid_and_incomplete_ledger",()->{
            JSONObject bad=receipt();bad.put(ProfileBackDiagnostics.FIELD,"invalid");
            JSONObject incomplete=receipt();incomplete.getJSONObject(ProfileBackDiagnostics.FIELD).put("complete",false);
            for(JSONObject r:new JSONObject[]{null,new JSONObject(),bad,incomplete})for(byte[] raw:new byte[][]{one,two,three,new byte[0],join(one,new byte[]{'x'})})
                check(suffix(raw,r)==raw,"legacy byte carrier or ledger prerequisite changed");
        });
        test("valid_prefix_returns_exact_original_terminal_bytes",()->{
            for(byte[] raw:new byte[][]{one,two}){byte[] full=join(prefix,raw),before=full.clone();
                check(Arrays.equals(suffix(full,receipt()),raw),"terminal bytes changed");check(Arrays.equals(before,full),"raw modified");}
            check(suffix(prefix,receipt())==null,"diagnostic alone accepted");
        });
        test("strict_ledger_schema_completeness_and_flags",()->{
            for(String key:new String[]{"schema","generation","complete","model_input","action_authority"}){
                JSONObject r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).put(key,
                        key.equals("schema")||key.equals("generation")?"wrong":key.equals("complete")?Boolean.FALSE:Boolean.TRUE);refuse(r);}
            JSONObject r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).put("extra",1);refuse(r);
            r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).put("complete","true");refuse(r);
            refuse(new JSONObject());refuse(null);
        });
        test("ledger_request_closed_keys_identity_and_integer_types",()->{
            for(String key:new String[]{"generation","request_id","request_sha256","display_id","target_uid"}){
                JSONObject r=receipt(),row=r.getJSONObject(ProfileBackDiagnostics.FIELD).getJSONArray("requests").getJSONObject(0);
                row.put(key,key.equals("display_id")?DISPLAY+1:key.equals("target_uid")?UID+1:"wrong");refuse(r);}
            for(String key:new String[]{"display_id","target_uid"}){
                JSONObject r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).getJSONArray("requests").getJSONObject(0).put(key,"806");refuse(r);}
            JSONObject r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).getJSONArray("requests").getJSONObject(0).put("body","forbidden");refuse(r);
            r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).getJSONArray("requests").getJSONObject(0).remove("request_sha256");refuse(r);
        });
        test("ledger_duplicate_empty_and_excess_requests_refused",()->{
            JSONObject r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).put("requests",new JSONArray());refuse(r);
            r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).put("requests",new JSONArray().put(binding(ID)).put(binding(ID)));refuse(r);
            JSONArray rows=new JSONArray();for(int i=0;i<513;i++)rows.put(binding(ID));
            r=receipt();r.getJSONObject(ProfileBackDiagnostics.FIELD).put("requests",rows);refuse(r);
        });
        test("caller_identity_is_independent_of_ledger_identity",()->{
            byte[] raw=join(prefix,one);JSONObject r=receipt();
            check(ProfileBackDiagnostics.terminalSuffix(raw,r,GEN,0,UID)==null,"main display accepted");
            check(ProfileBackDiagnostics.terminalSuffix(raw,r,GEN,1,UID)==null,"cover display accepted");
            check(ProfileBackDiagnostics.terminalSuffix(raw,r,GEN,DISPLAY,UID+1)==null,"foreign current UID accepted");
            check(ProfileBackDiagnostics.terminalSuffix(raw,r,NEXT,DISPLAY,UID)==null,"foreign current generation accepted");
        });
        test("ordered_registered_diagnostics_not_completeness_or_replay_authority",()->{
            byte[] next=line(diagnostic(NEXT));
            check(Arrays.equals(suffix(join(prefix,next,two),receipt()),two),"ordered prefix refused");
            check(Arrays.equals(suffix(join(next,two),receipt()),two),"unused earlier guard-refused request blocked cleanup");
            check(suffix(join(next,prefix,two),receipt())==null,"reordered prefix accepted");
            check(suffix(join(prefix,prefix,two),receipt())==null,"replayed prefix accepted");
        });
        test("unknown_prefix_schema_and_arbitrary_log_are_not_discarded",()->{
            JSONObject d=diagnostic(ID);d.put("schema","hepta.profile-back-injection-diagnostic.v2");
            for(byte[] raw:new byte[][]{join(line(d),one),join("warning\n".getBytes(StandardCharsets.UTF_8),prefix,one)}){
                check(suffix(raw,receipt())==raw,"unknown log was skipped");rejected(()->framing(receipt(),raw).post(raw));}
        });
        test("false_injection_is_diagnostic_only_and_does_not_rewrite_terminal",()->{
            JSONObject d=diagnostic(ID);d.put("down_boolean",false);
            check(Arrays.equals(suffix(join(line(d),two),receipt()),two),"false injection changed original terminal");
            check(suffix(line(d),receipt())==null,"false input diagnostic granted terminal");
        });
        test("retained_origin_preserves_exact_two_equal_line_framing",()->{
            ArchiveFraming f=framing(receipt(),two);
            check(f.pair(join(prefix,two)).getString("generation").equals(GEN),"two-line original framing refused");
            for(byte[] raw:new byte[][]{one,three,join(one,line(new JSONObject().put("different",true))),join(two,new byte[]{'x'})})
                rejected(()->f.pair(join(prefix,raw)));
        });
        test("retained_business_preserves_original_one_or_two_line_rule",()->{
            ArchiveFraming f=framing(receipt(),two);
            for(byte[] raw:new byte[][]{one,two})check(f.business(join(prefix,raw)).getString("generation").equals(GEN),"old one/two refused");
            for(byte[] raw:new byte[][]{three,join(one,line(new JSONObject().put("different",true))),join(two,new byte[]{'x'})})
                rejected(()->f.business(join(prefix,raw)));
        });
        test("retained_closing_full_original_parser_keeps_closed_keys_and_count",()->{
            ArchiveFraming f=framing(receipt(),two);f.closingResponseHistory=true;
            for(byte[] raw:new byte[][]{one,two})check(f.business(join(prefix,raw)).getString("generation").equals(GEN),"closing original one/two refused");
            rejected(()->f.business(join(prefix,three)));
            JSONObject changed=terminal();changed.put("reason","foreign");final byte[] changedReason=line(changed);rejected(()->f.business(join(prefix,one,changedReason)));
            changed=terminal();changed.put("extra",false);final byte[] bad=line(changed);rejected(()->f.business(join(prefix,bad)));
        });
        test("historical_history_reread_uses_same_bound_prefix_adapter",()->{
            byte[] raw=join(prefix,two);ArchiveFraming f=framing(receipt(),raw);
            check("unchanged-history".equals(f.originalHistoryRefusal().getString("marker")),"raw history reread not adapted");
            JSONObject bad=receipt();bad.getJSONObject(ProfileBackDiagnostics.FIELD).put("complete",false);
            ArchiveFraming invalid=framing(bad,raw);rejected(()->invalid.originalHistoryRefusal());
        });
        test("post_business_original_single_json_rejects_two_tail_and_interleaving",()->{
            ArchiveFraming f=framing(receipt(),one);check(f.post(join(prefix,one)).getString("generation").equals(GEN),"single terminal refused");
            for(byte[] raw:new byte[][]{two,three,join(one,new byte[]{'x'}),join(one,prefix)})rejected(()->f.post(join(prefix,raw)));
        });
        test("all_three_original_receipt_consumers_accept_new_ledger_and_keep_old_guards",()->{
            JSONObject r=ReceiptPolicy0.valid();JSONObject plus=copy(r).put(ProfileBackDiagnostics.FIELD,receipt().getJSONObject(ProfileBackDiagnostics.FIELD));
            ReceiptPolicy0 a=new ReceiptPolicy0();ReceiptPolicy1 b=new ReceiptPolicy1();ReceiptPolicy2 c=new ReceiptPolicy2();
            a.accept(r);b.accept(r);c.accept(r);a.accept(plus);b.accept(plus);c.accept(plus);check(true,"existing receipt predicates");
            for(String key:new String[]{"release_evidence","read_failed","overflow"}){
                JSONObject bad=copy(plus).put(key,true);rejected(()->a.accept(bad));rejected(()->b.accept(bad));rejected(()->c.accept(bad));}
            JSONObject bad=copy(plus).put("eof_seen","true");rejected(()->a.accept(bad));rejected(()->b.accept(bad));rejected(()->c.accept(bad));
        });
        test("legacy_archive_framing_ignores_unused_diagnostic_ledger",()->{
            JSONObject invalid=receipt().put(ProfileBackDiagnostics.FIELD,"invalid");
            for(JSONObject r:new JSONObject[]{new JSONObject(),invalid}){
                ArchiveFraming f=framing(r,two);
                check(f.pair(two)!=null&&f.business(one)!=null&&f.business(two)!=null&&f.post(one)!=null,"legacy new prerequisite");
                rejected(()->f.pair(one));rejected(()->f.business(three));rejected(()->f.post(two));
            }
        });
        JSONObject result=new JSONObject().put("schema","hepta.profile-back-ledger-host.v1").put("all_pass",true)
                .put("cases",cases).put("case_count",cases.size()).put("assertions",assertions)
                .put("actual_helper_and_receipt_methods_compiled",true).put("whole_archived_request_replayed",false)
                .put("framing_fragments_and_retained_business_parser_executed",true).put("phone_operations",0).put("cleanup_authority_granted",false);
        System.out.println(result.toString());
    }
}
