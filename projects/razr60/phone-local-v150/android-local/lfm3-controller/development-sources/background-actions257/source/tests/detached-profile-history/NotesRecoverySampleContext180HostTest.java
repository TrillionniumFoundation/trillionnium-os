package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Actual preserved Notes0290 inputs and raw phone history, with explicitly
 * host-authored structured samples. No generated proof is a phone receipt. */
public final class NotesRecoverySampleContext180HostTest {
    private static final String TASK="029023cd5da1421da121b3302c72ba4d";
    private static final String GEN="06522b12-126d-4fdd-a80c-65aca9c6ef4a";
    private static final String H64="1111111111111111111111111111111111111111111111111111111111111111";
    private static final String H65="2222222222222222222222222222222222222222222222222222222222222222";
    private static final JSONArray CASES=new JSONArray();
    private static int assertions;
    private interface Work { void run()throws Exception; }
    private static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static JSONObject copy(JSONObject value)throws Exception{return new JSONObject(value.toString());}
    private static byte[] bytes(Path path)throws Exception{return Files.readAllBytes(path);}
    private static JSONObject read(Path path)throws Exception{return new JSONObject(new String(bytes(path),StandardCharsets.UTF_8));}
    private static void pass(String name,Work work)throws Exception{
        int before=assertions;work.run();CASES.put(new JSONObject().put("name",name).put("passed",true).put("assertions",assertions-before));
    }
    private static void reject(String name,String code,Work work)throws Exception{
        pass(name,()->{
            String actual=null;
            try{work.run();}catch(java.io.IOException|IllegalArgumentException expected){actual=expected.getMessage();}
            yes(code.equals(actual),name+": expected "+code+", observed "+actual);
        });
    }
    private static PublicPersonalNotesAbsenceRecovery.Request request(Path original,Path current,Path attempt)throws Exception{
        Map<String,byte[]> inputs=new LinkedHashMap<String,byte[]>();
        String[][] files={{"owner","owner.json"},{"bootstrap","background-bootstrap.json"},{"cleanup","background-cleanup.json"},
            {"result","result.json"},{"broker_receipt","background-broker-"+GEN+".json"},{"broker_output","background-broker-"+GEN+".bin"},
            {"initial_binding","background-binding.json"},{"scope_binding","scope-binding.json"},
            {"completion_identity","completion-installed-identity.json"},{"initial_failure","initial-failure.json"}};
        for(String[] file:files)inputs.put(file[0],bytes(original.resolve(file[1])));
        inputs.put("journal",bytes(current.resolve("background-session.active.json")));
        JSONObject journal=new JSONObject(new String(inputs.get("journal"),StandardCharsets.UTF_8));
        JSONObject actualAttempt=read(attempt);
        yes(actualAttempt.getString("task_id").equals(TASK)&&actualAttempt.getString("generation").equals(GEN),"actual failed request identity");
        yes(actualAttempt.getString("checker_error").equals("PHYSICAL_OMITTED_VISIBLE_NON_HOME")&&actualAttempt.getInt("exit_code")==70,"actual failed checker cause");
        long after=journal.getLong("expires_elapsed_ms")+PublicPersonalNotesAbsenceRecovery.EXPIRY_GRACE_MS+1;
        return PublicPersonalNotesAbsenceRecovery.request(inputs,bytes(current.resolve("control-before.json")),
            actualAttempt.getJSONObject("current_controller"),10481,"18001800-1800-4180-8180-018001800180",after,journal.getInt("boot_count"));
    }
    /** Membership comes from the captured activities projection. Visibility,
     * display names/flags and timing below are explicit host fixture fields. */
    private static JSONObject liveFixture(JSONObject parsed)throws Exception{
        JSONObject source=parsed.getJSONObject("tasks").getJSONObject("live_tasks");
        TreeMap<Integer,JSONObject> all=new TreeMap<Integer,JSONObject>();
        for(Iterator<String> keys=source.keys();keys.hasNext();){String key=keys.next();all.put(Integer.valueOf(key),source.getJSONObject(key));}
        JSONArray roots=new JSONArray(),leaves=new JSONArray();
        for(Map.Entry<Integer,JSONObject> item:all.entrySet()){
            JSONObject row=item.getValue();
            if(row.isNull("parent_task_id")){
                List<String> activities=new ArrayList<String>();
                for(JSONObject child:all.values())if(child.getInt("task_id")==item.getKey()
                        ||!child.isNull("parent_task_id")&&child.getInt("parent_task_id")==item.getKey()){
                    JSONArray a=child.getJSONArray("activities");for(int i=0;i<a.length();i++)activities.add(a.getJSONObject(i).getString("component"));
                }
                Object base=activities.isEmpty()?JSONObject.NULL:activities.get(0);
                Object top=activities.isEmpty()?JSONObject.NULL:activities.get(activities.size()-1);
                roots.put(new JSONObject().put("id",item.getKey()).put("display",row.getInt("display_id")).put("user",row.getInt("user_id"))
                    .put("activities",activities.size()).put("visible",false).put("base",base).put("top",top));
            }
            if(!row.isNull("parent_task_id")||row.getJSONArray("activities").length()>0){
                JSONArray a=row.getJSONArray("activities");String name=a.length()==0?"unknown":a.getJSONObject(a.length()-1).getString("component");
                leaves.put(new JSONObject().put("id",item.getKey()).put("parent",row.isNull("parent_task_id")?item.getKey():row.getInt("parent_task_id"))
                    .put("display",row.getInt("display_id")).put("user",row.getInt("user_id")).put("name",name));
            }
        }
        return new JSONObject().put("complete",true).put("roots",roots).put("leaves",leaves);
    }
    private static JSONObject displayFixture(JSONObject parsed)throws Exception{
        JSONObject source=parsed.getJSONObject("power").getJSONObject("displays");JSONArray rows=new JSONArray();
        TreeSet<Integer> sorted=new TreeSet<Integer>();for(Iterator<String> keys=source.keys();keys.hasNext();)sorted.add(Integer.valueOf(keys.next()));
        for(int id:sorted){JSONObject row=source.getJSONObject(String.valueOf(id));
            rows.put(new JSONObject().put("id",id).put("name","HOST fixture display "+id).put("unique_id",row.getString("unique_id"))
                .put("flags",0).put("state","OFF".equals(row.getString("state"))?1:2));}
        return new JSONObject().put("complete",true).put("rows",rows);
    }
    private static JSONObject history(String raw,PublicPersonalNotesAbsenceRecovery.Request r,JSONObject live,JSONObject displays)throws Exception{
        return new JSONObject(PublicPersonalNotesHistory.absence(raw,r,PublicPersonalNotesHistory.sampleContext(live,displays,r)).evidence());
    }
    private static JSONObject root(int id,int display,int user,String component)throws Exception{
        return new JSONObject().put("id",id).put("display",display).put("user",user).put("activities",0)
            .put("visible",false).put("base",component==null?JSONObject.NULL:component).put("top",JSONObject.NULL);
    }
    private static JSONObject process(long begin,long end)throws Exception{
        return new JSONObject().put("complete",true).put("old_creator_absent",true).put("started_elapsed_ms",begin).put("finished_elapsed_ms",end)
            .put("self_pid",18001).put("self_start_ticks",180001).put("process_count",1).put("inspected_count",1).put("inventory_sha256",H64);
    }
    private static JSONObject sample(JSONObject history,JSONObject live,JSONObject displays,PublicPersonalNotesAbsenceRecovery.Request r,long begin,long end)throws Exception{
        return new JSONObject().put("started_elapsed_ms",begin).put("finished_elapsed_ms",end).put("process",process(begin,end))
            .put("live",copy(live)).put("recents",copy(history)).put("displays",copy(displays))
            .put("physical",new JSONObject().put("0",H64).put("1",H65))
            .put("target_installation",new JSONObject().put("package",PublicPersonalNotesAbsenceRecovery.PACKAGE).put("uid",r.targetUid)
                .put("source_path","/host-fixture/notes/base.apk").put("enabled",true));
    }
    private static JSONObject proof(JSONObject history,JSONObject live,JSONObject displays,PublicPersonalNotesAbsenceRecovery.Request r)throws Exception{
        long start=r.started,end=start+5;
        return new JSONObject().put("schema",r.proofSchema()).put("source",r.source()).put("request_id",r.requestId)
            .put("task_id",r.taskId).put("generation",r.generation).put("owner_uid",r.ownerUid).put("owner_sha256",r.ownerSha256)
            .put("journal_sha256",r.journalSha256).put("originals_sha256",r.originalsSha256).put("original_inputs",r.inputHashes())
            .put("public_scope_wire",r.publicScope.wire()).put("public_scope_sha256",r.publicScope.sha256).put("display_name",r.displayName)
            .put("recorded_owned_identity",r.recordedOwnedIdentity()).put("current_control_sha256",r.currentControlSha256).put("current_controller",r.controller())
            .put("old_boot_count",r.oldBoot).put("current_boot_count",r.requestBoot).put("lease_expires_elapsed_ms",r.expires)
            .put("request_started_elapsed_ms",r.started).put("started_elapsed_ms",start).put("finished_elapsed_ms",end).put("deadline_elapsed_ms",r.deadline)
            .put("before",sample(history,live,displays,r,start+1,start+2)).put("after",sample(history,live,displays,r,start+3,start+4))
            .put("current_absence_verified",true).put("recovery_interval_physical_unchanged",true).put("foreign_history_preserved",true).put("cleanup_known",true)
            .put("automatic_resume",false).put("broker_release_response",false).put("historical_broker_release_observed",r.releasedBeforeModel)
            .put("business_success",false).put("rewrites_original_task_result",false);
    }
    private static JSONObject validate(JSONObject fixture,PublicPersonalNotesAbsenceRecovery.Request r)throws Exception{
        return PublicPersonalNotesAbsenceRecovery.validate(fixture,r,r.started+6,r.requestBoot);
    }
    private static String ages(String raw,int delta){
        Matcher matcher=Pattern.compile("inactive for ([0-9]+)s").matcher(raw);StringBuffer out=new StringBuffer();
        while(matcher.find()){long n=Math.max(0,Long.parseLong(matcher.group(1))+delta);matcher.appendReplacement(out,"inactive for "+n+"s");}
        matcher.appendTail(out);return out.toString();
    }
    private static String changeFirstLastActive(String raw){
        Matcher matcher=Pattern.compile("(?m)^    lastActiveTime=([0-9]+)").matcher(raw);
        yes(matcher.find(),"one complete recorded active-time field");
        return raw.substring(0,matcher.start(1))+(Long.parseLong(matcher.group(1))+1)+raw.substring(matcher.end(1));
    }
    public static void main(String[] args)throws Exception{
        yes(args.length==6,"original/current/attempt/raw/parsed/output arguments");
        final PublicPersonalNotesAbsenceRecovery.Request r=request(Paths.get(args[0]),Paths.get(args[1]),Paths.get(args[2]));
        final String raw=new String(bytes(Paths.get(args[3])),StandardCharsets.UTF_8);
        final JSONObject parsed=read(Paths.get(args[4])),live=liveFixture(parsed),displays=displayFixture(parsed);
        yes(ProfileIdentity.sha(raw).equals("9c027ee063693c9a4d87e760aa879842d689def685e5fca36aa137384ebc69f4")
            &&parsed.getJSONObject("tasks").getString("recents_sha256").equals(ProfileIdentity.sha(raw)),"exact actual preserved history and matching parsed projection");
        pass("actual_notes0290_eleven_input_request",()->{
            yes(r.taskId.equals(TASK)&&r.generation.equals(GEN)&&r.initializationFailed&&r.displayId==-1,"actual initialization failure");
            yes(r.inputHashes().length()==11&&r.targetUid==10382,"complete actual Notes identity and original inputs");
        });
        pass("actual_raw_preserves_all_provisional_ids",()->{
            PublicOwnGroupPhysicalFence.RecentCensus c=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
            yes(c.historyCandidateIds().equals(new TreeSet<Integer>(Arrays.asList(1000067,1000068))),"both actual detached Ctrip histories remain candidates");
            yes(c.records.keySet().containsAll(c.historyCandidateIds())&&c.allIds.containsAll(c.historyCandidateIds()),"candidate IDs remain in complete inventory");
        });
        reject("legacy_parser_remains_strict","PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicOwnGroupPhysicalFence.inspectRecents(raw));
        reject("legacy_history_absence_remains_strict","PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicPersonalNotesHistory.absence(raw,r));
        final JSONObject h=history(raw,r,live,displays),valid=proof(h,live,displays,r);
        pass("typed_history_accepts_detached_foreign_candidates",()->{
            yes(h.getInt("history_record_count")==7,"every original internal history row preserved");
            yes(h.getString("raw_text").equals(raw)&&h.getBoolean("target_absent"),"raw history retained and original Notes absence check passed");
            yes(!h.getBoolean("serialized_task_ids_grant_authority")&&!h.getBoolean("whole_personal_profile_empty_claimed"),"no authority and no whole-profile empty claim");
        });
        pass("typed_history_evidence_consumer_reconstructs",()->{
            PublicPersonalNotesHistory.SampleContext a=PublicPersonalNotesHistory.sampleContext(live,displays,r);
            PublicPersonalNotesHistory.SampleContext b=PublicPersonalNotesHistory.sampleContext(live,displays,r);
            PublicPersonalNotesHistory.requireSameEvidence(h,h,r,0,a,b);yes(true,"both typed contexts validated");
        });
        pass("complete_production_validator_accepts_host_detached_fixture",()->yes(validate(valid,r).getBoolean("cleanup_known"),"production consumer verifies structured HOST fixture"));
        reject("legacy_evidence_consumer_remains_strict","PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicPersonalNotesHistory.requireSameEvidence(h,h,r,0));
        reject("candidate_attached_as_root_rejected","PHYSICAL_HISTORY_CANDIDATE_ATTACHED",()->{
            JSONObject x=copy(live);x.getJSONArray("roots").put(root(1000068,0,10,"ctrip.android.view/ctrip.business.splash.CtripSplashActivity"));history(raw,r,x,displays);
        });
        reject("candidate_attached_as_leaf_rejected","PHYSICAL_HISTORY_CANDIDATE_ATTACHED",()->{
            JSONObject x=copy(live);x.getJSONArray("leaves").put(new JSONObject().put("id",1000067).put("parent",3).put("display",0).put("user",10)
                .put("name","ctrip.android.view/ctrip.business.splash.CtripSplashActivity"));history(raw,r,x,displays);
        });
        reject("candidate_previous_display_currently_exists_rejected","NOTES_HISTORY_CANDIDATE_DISPLAY_PRESENT_OR_UNKNOWN",()->{
            JSONObject x=copy(displays);x.getJSONArray("rows").put(new JSONObject().put("id",283).put("name","HOST fixture foreign display")
                .put("unique_id","virtual:host-fixture-present-283").put("flags",0).put("state",1));history(raw,r,live,x);
        });
        reject("sample_complete_live_root_membership_required","NOTES_LIVE_ROOT_IDENTITY",()->{
            JSONObject x=copy(live);x.getJSONArray("roots").put(copy(x.getJSONArray("roots").getJSONObject(0)));PublicPersonalNotesHistory.sampleContext(x,displays,r);
        });
        reject("sample_leaf_parent_must_exist","NOTES_LIVE_LEAF_IDENTITY",()->{
            JSONObject x=copy(live);x.getJSONArray("leaves").getJSONObject(0).put("parent",1999999);PublicPersonalNotesHistory.sampleContext(x,displays,r);
        });
        reject("sample_live_context_cannot_be_missing","NOTES_HISTORY_SAMPLE_CONTEXT_MISSING",()->PublicPersonalNotesHistory.sampleContext(null,displays,r));
        reject("sample_display_context_cannot_be_missing","NOTES_HISTORY_SAMPLE_CONTEXT_MISSING",()->PublicPersonalNotesHistory.sampleContext(live,null,r));
        reject("sample_live_census_must_be_complete","NOTES_EXPECTED_TRUE",()->{
            JSONObject x=copy(live);x.put("complete",false);PublicPersonalNotesHistory.sampleContext(x,displays,r);
        });
        reject("sample_display_census_must_be_complete","NOTES_EXPECTED_TRUE",()->{
            JSONObject x=copy(displays);x.put("complete",false);PublicPersonalNotesHistory.sampleContext(live,x,r);
        });
        reject("sample_display_ids_cannot_duplicate","NOTES_DISPLAY_PRESENT_OR_UNKNOWN",()->{
            JSONObject x=copy(displays);x.getJSONArray("rows").put(copy(x.getJSONArray("rows").getJSONObject(0)));PublicPersonalNotesHistory.sampleContext(live,x,r);
        });
        reject("sample_physical_display_zero_cannot_be_omitted","NOTES_PHYSICAL_DISPLAY_MISSING",()->{
            JSONObject x=copy(displays);JSONArray a=new JSONArray();for(int i=0;i<x.getJSONArray("rows").length();i++)if(x.getJSONArray("rows").getJSONObject(i).getInt("id")!=0)a.put(x.getJSONArray("rows").getJSONObject(i));
            x.put("rows",a);PublicPersonalNotesHistory.sampleContext(live,x,r);
        });
        reject("sample_context_cannot_rebind_another_request","NOTES_HISTORY_SAMPLE_REQUEST_MISMATCH",()->{
            PublicPersonalNotesHistory.SampleContext x=PublicPersonalNotesHistory.sampleContext(live,displays,r);
            PublicPersonalNotesHistory.absence(raw,PublicPersonalNotesAbsenceRecovery.fromWire(r.wire()),x);
        });
        pass("typed_context_does_not_retain_mutable_json",()->{
            JSONObject x=copy(live);PublicPersonalNotesHistory.SampleContext context=PublicPersonalNotesHistory.sampleContext(x,displays,r);
            x.getJSONArray("roots").put(root(1000068,0,10,null));
            yes(new JSONObject(PublicPersonalNotesHistory.absence(raw,r,context).evidence()).getInt("history_record_count")==7,"context retains only original validated sample membership");
        });
        for(final String side:Arrays.asList("before","after")){
            reject("consumer_rebuilds_"+side+"_root_context","PHYSICAL_HISTORY_CANDIDATE_ATTACHED",()->{
                JSONObject x=copy(valid);x.getJSONObject(side).getJSONObject("live").getJSONArray("roots").put(root(1000068,0,10,null));validate(x,r);
            });
            reject("consumer_rebuilds_"+side+"_display_context","NOTES_HISTORY_CANDIDATE_DISPLAY_PRESENT_OR_UNKNOWN",()->{
                JSONObject x=copy(valid);x.getJSONObject(side).getJSONObject("displays").getJSONArray("rows").put(new JSONObject().put("id",280)
                    .put("name","HOST fixture foreign display").put("unique_id","virtual:host-fixture-present-280").put("flags",0).put("state",1));validate(x,r);
            });
        }
        reject("consumer_recomputes_raw_hash","NOTES_HISTORY_EVIDENCE_DIFFERS",()->{
            JSONObject x=copy(valid);x.getJSONObject("after").getJSONObject("recents").put("raw_sha256",H64);validate(x,r);
        });
        reject("consumer_recomputes_foreign_history_hash","NOTES_HISTORY_EVIDENCE_DIFFERS",()->{
            JSONObject x=copy(valid);x.getJSONObject("before").getJSONObject("recents").put("foreign_history_sha256",H64);validate(x,r);
        });
        reject("consumer_recomputes_complete_history_membership","NOTES_HISTORY_EVIDENCE_DIFFERS",()->{
            JSONObject x=copy(valid);x.getJSONObject("before").getJSONObject("recents").put("history_record_count",5);validate(x,r);
        });
        reject("foreign_history_stable_body_change_rejected","NOTES_HISTORY_FOREIGN_CHANGED",()->{
            JSONObject x=copy(valid);x.getJSONObject("after").put("recents",history(changeFirstLastActive(raw),r,live,displays));validate(x,r);
        });
        pass("foreign_history_normal_age_progression_allowed",()->{
            JSONObject x=copy(valid);x.getJSONObject("after").put("recents",history(ages(raw,1),r,live,displays));yes(validate(x,r).getBoolean("cleanup_known"),"one-second age progression within original budget");
        });
        reject("foreign_history_age_jump_rejected","NOTES_HISTORY_AGE_REVERSED_OR_JUMPED",()->{
            JSONObject x=copy(valid);x.getJSONObject("after").put("recents",history(ages(raw,10),r,live,displays));validate(x,r);
        });
        reject("foreign_history_age_reversal_rejected","NOTES_HISTORY_AGE_REVERSED_OR_JUMPED",()->{
            JSONObject x=copy(valid);x.getJSONObject("after").put("recents",history(ages(raw,-1),r,live,displays));validate(x,r);
        });
        reject("original_live_notes_target_refusal_retained","NOTES_LIVE_TARGET_PRESENT",()->{
            JSONObject x=copy(live);x.getJSONArray("roots").put(root(3000,0,0,"com.motorola.stylus/com.motorola.stylus.NotesActivity"));PublicPersonalNotesHistory.sampleContext(x,displays,r);
        });
        reject("consumer_still_requires_one_checker_identity","NOTES_DOUBLE_SAMPLE_CHANGED",()->{
            JSONObject x=copy(valid);x.getJSONObject("after").getJSONObject("process").put("self_start_ticks",180002);validate(x,r);
        });
        JSONObject result=new JSONObject().put("schema","hepta.notes180.sample-context-actual-originals-host.v1").put("passed",true)
            .put("cases",CASES.length()).put("assertions",assertions).put("results",CASES).put("task_id",r.taskId).put("generation",r.generation)
            .put("actual_original_input_hashes",r.inputHashes()).put("actual_history_raw_sha256",ProfileIdentity.sha(raw))
            .put("actual_request_origin","preserved179 Notes0290 originals and actual failed-checker current_controller")
            .put("sample_structures_are_host_authored",true).put("fixture_membership_origin","actual driver activities/display projection; visibility, flags, names and process/times are HOST fixtures")
            .put("current_phone_observation_claimed",false).put("App_receipt_created",false).put("lease_retired",false)
            .put("phone_operations",0).put("production_shadow_classes",new JSONArray()).put("business_success_claimed",false);
        Files.write(Paths.get(args[5]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(result.toString());
    }
}
