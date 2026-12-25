package org.trillionnium.hepta.background;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Synthetic fixtures only. No phone data or private identity is embedded.
 * Complete legacy evidence is reconstructed on HOST, never a phone receipt. */
public final class ProfileHistorySectionSeparatorHostTest {
    interface Work {void run() throws Exception;}
    private static final List<String> cases=new ArrayList<String>();
    private static final Map<String,String> refusals=new LinkedHashMap<String,String>();
    private static int checks;
    private static void check(boolean value,String label){checks++;if(!value)throw new AssertionError(label);}
    private static void one(String name,Work work)throws Exception{work.run();cases.add(name);}
    private static void reject(String name,Work work)throws Exception{
        try{work.run();}catch(Exception e){
            check(e instanceof IllegalArgumentException || e.getClass().getName().equals(
                    "org.trillionnium.hepta.background.BackgroundOwnedSingleTask$Refusal"),
                    "unexpected refusal class: "+e.getClass().getName());
            check(e.getMessage()!=null&&!e.getMessage().isEmpty(),"typed refusal");
            refusals.put(name,e.getMessage());cases.add(name);return;
        }
        throw new AssertionError("unexpected acceptance: "+name);
    }
    private static String hex(char c){char[] x=new char[64];Arrays.fill(x,c);return new String(x);}
    private static ProfileTarget target(){return new ProfileTarget(
            new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010777,
            ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/ctrip.android.view.SyntheticEntry",1779,
            Collections.singletonMap("base",hex('a')),Collections.singleton(hex('b')));}
    private static String personal(){
        return "  * Recent #0: Task{2329 #9001 type=standard A=10042:example.personal}\n"+
            "    userId=0 effectiveUid=u0a42 mCallingUid=1000 mUserSetupComplete=true mCallingPackage=example.launcher mCallingFeatureId=null\n"+
            "    affinity=10042:example.personal\n"+
            "    intent={flg=0x10000000 cmp=example.personal/.MainActivity}\n"+
            "    mActivityComponent=example.personal/.MainActivity\n"+
            "    autoRemoveRecents=false isPersistable=true activityType=1\n"+
            "    Activities=[]\n    taskId=9001 rootTaskId=9001\n"+
            "    lastActiveTime=1000 (inactive for 10s)\n    lastDisplayId=0\n";
    }
    private static String dormant(int index,int task,int appId,String pkg){
        int uid=1010000+appId;
        return "  * Recent #"+index+": Task{"+Integer.toHexString(task)+" #"+task+" type=undefined A="+uid+":"+pkg+"}\n"+
            "    userId=10 effectiveUid=u10a"+appId+" mCallingUid=1000 mUserSetupComplete=true mCallingPackage=example.launcher mCallingFeatureId=null\n"+
            "    affinity="+uid+":"+pkg+"\n"+
            "    intent={act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] flg=0x10200000 cmp="+pkg+"/.MainActivity}\n"+
            "    mActivityComponent="+pkg+"/.MainActivity\n"+
            "    autoRemoveRecents=false isPersistable=true activityType=0\n"+
            "    hasChildPipActivity=false\n    mHasBeenVisible=false\n    isPerceptible=false\n"+
            "    Activities=[]\n    taskId="+task+" rootTaskId="+task+"\n"+
            "    lastActiveTime=1000 (inactive for 10s)\n    lastDisplayId=-1\n";
    }
    private static String raw(String first,String last,String separator){
        return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"+
            "mRecentsUid=10020\nmRecentsComponent=ComponentInfo{example.launcher/example.launcher.Recents}\n"+
            "mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n"+
            "  Recent tasks:\n"+personal()+first+last+separator+
            "  Visible recent tasks (most recent first):\n"+
            "  * RecentTaskInfo #0: \n"+
            "    id=9001 userId=0 hasTask=false lastActiveTime=1000\n"+
            "    baseIntent=Intent { flg=0x10000000 cmp=example.personal/.MainActivity }\n"+
            "    isExcluded=false activityType=standard windowingMode=fullscreen\n"+
            "    lastDisplayId=0\n";
    }
    private static String raw(String separator){return raw(dormant(1,9002,222,"example.chat"),
            dormant(2,9004,223,"example.mail"),separator);}
    private static PublicProfileRecentHistory.Snapshot snapshot(String raw)throws Exception{
        return PublicProfileRecentHistory.absence(raw,target());
    }
    private static JSONObject evidence(String raw)throws Exception{return new JSONObject(snapshot(raw).evidence());}
    private static JSONObject copy(JSONObject v){return new JSONObject(v.toString());}
    private static void verify(JSONObject value)throws Exception{
        String raw=value.getString("raw_text");
        check(PublicProfileRecentHistory.verifiedRawText(value,target()).equals(raw),"verified exact raw");
        PublicProfileRecentHistory.requireSameEvidence(value,value,target(),0L);
        PublicProfileRecentHistory.requireSameRecoveryEvidence(value,value,target(),0L);
        try(PublicProfileRecentHistory.EvidenceValidation v=PublicProfileRecentHistory.evidenceValidation(target())){
            PublicProfileRecentHistory.VerifiedEvidence e=v.verify(value,null);
            check(v.raw(e).equals(raw),"complete original evidence replay");
        }
    }
    private static void runtime(String before,String after)throws Exception{
        Method m=PublicProfileRecentHistory.Snapshot.class.getDeclaredMethod(
                "sameProtectedHistory",PublicProfileRecentHistory.Snapshot.class,java.util.Set.class,long.class);
        m.setAccessible(true);try{m.invoke(snapshot(before),snapshot(after),Collections.<Integer>emptySet(),0L);}
        catch(InvocationTargetException e){Throwable c=e.getCause();if(c instanceof Exception)throw (Exception)c;throw e;}
    }
    private static String codeSource(Class<?> c)throws Exception{
        return Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();
    }
    public static void main(String[] args)throws Exception{
        check(args.length==4,"mode, result, legacy evidence, expected complete JAR");
        String mode=args[0];Path out=Paths.get(args[1]),archive=Paths.get(args[2]);
        String app=Paths.get(args[3]).toRealPath().toString();
        for(Class<?> c:Arrays.<Class<?>>asList(PublicProfileRecentHistory.class,
                PublicOwnGroupPhysicalFence.class,ProfileTargetForeground.class))
            check(codeSource(c).equals(app),"complete production JAR CodeSource: "+c.getSimpleName());
        final String oneLf=raw(""),twoLf=raw("\n");
        final JSONObject e1=evidence(oneLf),e2=evidence(twoLf);
        if("emit-legacy".equals(mode)){
            verify(e1);verify(e2);
            JSONObject legacy=new JSONObject().put("schema","hepta.synthetic-history-legacy-evidence.v1")
                    .put("origin","HOST reconstruction by original production parser; not a phone Snapshot")
                    .put("single_lf_evidence",e1.toString()).put("separator_lf_evidence",e2.toString());
            Files.write(archive,(legacy.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
            cases.add("original_producer_complete_synthetic_archives");
        }else{
            check("verify".equals(mode),"known mode");
            JSONObject legacy=new JSONObject(new String(Files.readAllBytes(archive),StandardCharsets.UTF_8));
            check("hepta.synthetic-history-legacy-evidence.v1".equals(legacy.getString("schema")),"legacy archive schema");
            one("strict_complete_evidence_identical_to_original_producer",()->{
                check(e1.toString().equals(legacy.getString("single_lf_evidence")),"whole single-LF evidence byte equality");
                check(e2.toString().equals(legacy.getString("separator_lf_evidence")),"whole separator evidence byte equality");
            });
            one("unchanged_original_producer_archives_validate",()->{
                verify(new JSONObject(legacy.getString("single_lf_evidence")));
                verify(new JSONObject(legacy.getString("separator_lf_evidence")));
            });
            one("raw_text_lengths_hashes_and_row_hashes_preserved",()->{
                for(JSONObject e:Arrays.asList(e1,e2)){
                    String r=e.getString("raw_text");
                    check(e.getInt("raw_bytes")==r.getBytes(StandardCharsets.UTF_8).length,"raw length");
                    check(e.getString("raw_sha256").equals(ProfileIdentity.sha(r)),"raw hash");
                    check(!e.getBoolean("serialized_task_ids_grant_authority"),"no authority");
                    check(e.getInt("history_record_count")==3,"all rows retained");
                }
                check(!e1.getString("raw_sha256").equals(e2.getString("raw_sha256")),"raw remains distinct");
                check(!e1.getString("normalized_history_sha256").equals(e2.getString("normalized_history_sha256")),"strict aggregate remains distinct");
                check(!e1.getJSONArray("foreign_dormant_records").getJSONObject(1).getString("stable_body_sha256").equals(
                        e2.getJSONArray("foreign_dormant_records").getJSONObject(1).getString("stable_body_sha256")),"persisted row hashes remain distinct");
            });
            one("one_observed_section_separator_is_runtime_presentation",()->{
                runtime(oneLf,twoLf);runtime(twoLf,oneLf);
                PublicProfileRecentHistory.requireSameRecoveryEvidence(e1,e2,target(),0L);
            });
            reject("strict_history_still_rejects_separator_difference",()->snapshot(oneLf).requireSame(snapshot(twoLf),0L));
            reject("unknown_field_change_is_not_trimmed",()->runtime(oneLf,oneLf.replace(
                    "    lastDisplayId=-1\n  Visible","    unknownVendorField=changed\n    lastDisplayId=-1\n  Visible")));
            reject("protected_identity_change",()->runtime(oneLf,oneLf.replace("Task{232c #9004","Task{232d #9004")));
            reject("protected_membership_removed",()->runtime(oneLf,raw(dormant(1,9002,222,"example.chat"),"","")));
            reject("protected_order_changed",()->runtime(oneLf,raw(dormant(1,9004,223,"example.mail"),dormant(2,9002,222,"example.chat"),"")));
            reject("interior_blank_line_unchanged",()->runtime(oneLf,oneLf.replace("    isPerceptible=false\n","    isPerceptible=false\n\n")));
            reject("field_trailing_space_unchanged",()->runtime(oneLf,oneLf.replace("    isPerceptible=false\n","    isPerceptible=false \n")));
            reject("boundary_tab_not_a_separator",()->runtime(oneLf,raw("\t\n")));
            reject("boundary_carriage_return_not_a_separator",()->runtime(oneLf,raw("\r\n")));
            reject("three_terminal_lf_not_normalized",()->runtime(oneLf,raw("\n\n")));
            reject("foreign_aggregate_hash_mixed_into_complete_archive",()->{
                JSONObject v=copy(e2);v.put("normalized_history_sha256",e1.get("normalized_history_sha256"));verify(v);});
            reject("foreign_row_hash_mixed_into_complete_archive",()->{
                JSONObject v=copy(e2);v.getJSONArray("foreign_dormant_records").getJSONObject(1).put("stable_body_sha256",
                        e1.getJSONArray("foreign_dormant_records").getJSONObject(1).get("stable_body_sha256"));verify(v);});
            reject("archive_identity_changed",()->{
                JSONObject v=copy(e2);v.getJSONArray("foreign_dormant_records").getJSONObject(1).put("full_uid",1010999);verify(v);});
            reject("archive_unknown_field_added",()->{JSONObject v=copy(e2);v.put("unexpected_policy_override",true);verify(v);});
            reject("archive_raw_length_changed",()->{JSONObject v=copy(e2);v.put("raw_bytes",v.getInt("raw_bytes")+1);verify(v);});
            reject("archive_raw_hash_changed",()->{JSONObject v=copy(e2);v.put("raw_sha256",hex('e'));verify(v);});
            reject("archive_raw_carrier_mixed",()->{JSONObject v=copy(e2);v.put("raw_text",e1.getString("raw_text"));verify(v);});
            reject("archive_aggregate_row_and_identity_mixed",()->{
                JSONObject v=copy(e2);v.put("normalized_history_sha256",e1.get("normalized_history_sha256"));
                v.getJSONArray("foreign_dormant_records").getJSONObject(1).put("stable_body_sha256",
                        e1.getJSONArray("foreign_dormant_records").getJSONObject(1).get("stable_body_sha256")).put("task_id",9005);verify(v);});
        }
        JSONObject result=new JSONObject().put("schema","hepta.profile-history-section-separator-host.v1")
                .put("passed",true).put("mode",mode).put("case_count",cases.size()).put("cases",cases)
                .put("checks",checks).put("negative_refusals",refusals)
                .put("synthetic_only",true).put("legacy_evidence_is_host_reconstruction",true)
                .put("phone_operations",0).put("android_runtime",false).put("cleanup_granted",false)
                .put("production_code_source",codeSource(PublicProfileRecentHistory.class))
                .put("unchanged_census_code_source",codeSource(PublicOwnGroupPhysicalFence.class));
        Files.write(out,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("passed",true).put("mode",mode)
                .put("case_count",cases.size()).put("checks",checks).toString());
    }
}
