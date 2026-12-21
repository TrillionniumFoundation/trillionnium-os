package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Strict read-only consumer for the new cleanup interval. No serialized value
 * from this class is accepted by the live owner's effect permit. */
public final class OwnedDetachedRecentEvidence {
    public static final String INTERVAL="hepta.retained-profile-cleanup-interval.v6";
    public static final String NORMAL="hepta.profile-task-cleanup.v2";
    private static final String EFFECT="hepta.owned-detached-recent-removal.v1";
    public static boolean isNormal(JSONObject value)throws Exception{
        return value!=null&&NORMAL.equals(string(value,"schema"));
    }
    public static void requireTarget(JSONObject value,ProfileInstallation target)throws Exception{
        need(target instanceof ProfileTarget&&ProfileTarget.CTRIP.equals(target.packageName)
                &&target.profile.userId==10&&target.profile.parentUserId==0
                &&target.sha256.equals(string(value,"target_sha256"))
                &&target.packageName.equals(string(value,"target_package"))
                &&target.component.equals(string(value,"base_component"))
                &&target.fullUid==number(value,"full_uid")&&target.profile.userId==number(value,"user_id"),
                "OWNED_RECENT_REPLY_TARGET_CHANGED");
    }
    public static void requireInterval(JSONObject interval)throws Exception{
        need(INTERVAL.equals(string(interval,"schema")),"OWNED_RECENT_INTERVAL_SCHEMA");
        JSONObject proof=interval.getJSONObject("owned_detached_recent_removal");
        requireProof(proof);
        for(String name:new String[]{"generation","target_sha256"})
            need(string(proof,name).equals(string(interval,name)),"OWNED_RECENT_INTERVAL_IDENTITY");
        for(String name:new String[]{"root_task_id","leaf_task_id","display_id"})
            need(number(proof,name)==number(interval,name),"OWNED_RECENT_INTERVAL_TASK_BINDING");
        long deadline=number(interval,"deadline_elapsed_ms");
        need(deadline==number(proof,"original_deadline_elapsed_ms")
                &&number(proof.getJSONObject("before"),"started_elapsed_ms")>=number(interval,"started_elapsed_ms")
                &&number(interval,"finished_elapsed_ms")>=number(proof.getJSONArray("after").getJSONObject(1),"finished_elapsed_ms")
                &&number(interval,"finished_elapsed_ms")<deadline,"OWNED_RECENT_INTERVAL_CLOCK");
        yes(interval,"detached_recent_task_removal_supported","root_delete_attempted","original_display_release_attempted",
                "current_tasks_absent","current_display_absent","outside_nonphysical_tasks_unchanged",
                "physical_device_identity_verified","physical_owned_exclusion_verified");
        no(interval,"business_admission_restored","old_failure_rewritten","serialized_tokens_grant_authority","physical_history_frozen");
        need(!interval.has("dormant_recent_retained")&&!interval.has("preserved_target_history")
                &&number(interval,"maximum_census_to_effect_age_ms")==1500,"OWNED_RECENT_INTERVAL_DOMAIN");
        JSONObject history=interval.getJSONObject("fresh_cleanup_history");
        need("hepta.retained-profile-fresh-history.v2".equals(string(history,"schema"))
                &&string(proof.getJSONObject("before"),"protected_history_sha256").equals(
                        string(history,"protected_history_sha256")),"OWNED_RECENT_INTERVAL_HISTORY");
    }
    /** A validated common-field view, not a rewritten receipt. Callers retain
     * the original v2 bytes and still execute all their original close/history/
     * current-absence checks. V1 never acquires the new field or semantics. */
    public static JSONObject normalFieldView(JSONObject value)throws Exception{
        String schema=string(value,"schema");
        if(!NORMAL.equals(schema)){
            need(!value.has("owned_detached_recent_removal"),"OWNED_RECENT_EFFECT_IN_OLD_SCHEMA");return value;
        }
        yes(value,"cleanup_known","live_tasks_absent","recents_tasks_absent");
        no(value,"foreign_tasks_present","identity_unknown");
        JSONObject proof=value.getJSONObject("owned_detached_recent_removal");requireProof(proof);
        for(String name:new String[]{"generation","target_sha256"})
            need(string(proof,name).equals(string(value,name)),"OWNED_RECENT_NORMAL_IDENTITY");
        for(String name:new String[]{"user_id","full_uid","display_id"})
            need(number(proof,name)==number(value,name),"OWNED_RECENT_NORMAL_TARGET_BINDING");
        JSONArray tasks=value.getJSONArray("owned_tasks");
        need(tasks.length()==1,"OWNED_RECENT_NORMAL_ONE_LEAF");
        JSONObject leaf=tasks.getJSONObject(0);
        need(number(leaf,"task_id")==number(proof,"leaf_task_id")
                &&number(leaf,"parent_task_id")==number(proof,"root_task_id")
                &&number(leaf,"user_id")==10&&number(leaf,"full_uid")==number(proof,"full_uid")
                &&ProfileIdentity.uuid(string(leaf,"task_token_id")),"OWNED_RECENT_NORMAL_ORIGINAL_LEAF");
        yes(leaf,"live_absent","recents_absent");
        long returned=number(proof,"original_leaf_returned_elapsed_ms");
        if(value.has("normal_cleanup_phase")){
            need(!value.has("returned_leaf_retirement_read"),"OWNED_RECENT_NORMAL_PHASE_CONFLICT");
            JSONObject phase=value.getJSONObject("normal_cleanup_phase");
            need(returned==number(phase,"leaf_effect_returned_elapsed_ms")
                    &&number(proof,"original_deadline_elapsed_ms")==number(phase,"bounded_convergence_deadline_elapsed_ms"),
                    "OWNED_RECENT_NORMAL_ORIGINAL_DEADLINE");
        }else{
            JSONObject phase=value.getJSONObject("returned_leaf_retirement_read");
            need(returned==number(phase,"leaf_effect_returned_elapsed_ms")
                    &&number(proof,"original_deadline_elapsed_ms")==number(phase,"original_deadline_elapsed_ms"),
                    "OWNED_RECENT_RETURNED_ORIGINAL_DEADLINE");
        }
        JSONObject fields=new JSONObject(value.toString());
        fields.remove("owned_detached_recent_removal");fields.put("schema","hepta.profile-task-cleanup.v1");return fields;
    }
    private static void requireProof(JSONObject value)throws Exception{
        keys(value,"schema","generation","target_sha256","target_package","base_component","user_id","full_uid",
                "root_task_id","leaf_task_id","display_id","original_dump_token","phone_boot",
                "original_deadline_elapsed_ms","effect_entered_elapsed_ms","effect_returned_elapsed_ms",
                "normal_iatm_returned_true","normal_iatm_call_count","original_leaf_call_returned",
                "original_leaf_returned_elapsed_ms","before","after","current_owned_recent_absent",
                "permission_process_preserved","original_empty_root_preserved","only_owned_recent_removed",
                "atomic_task_id_cas_claimed","serialized_evidence_grants_removal","old_failure_rewritten","business_deadline_extended");
        need(EFFECT.equals(string(value,"schema"))&&ProfileIdentity.uuid(string(value,"generation"))
                &&ProfileIdentity.hash(string(value,"target_sha256"))&&ProfileTarget.CTRIP.equals(string(value,"target_package"))
                &&string(value,"base_component").matches("ctrip\\.android\\.view/[A-Za-z0-9_.$]+")
                &&number(value,"user_id")==10&&number(value,"full_uid")/100000==10
                &&number(value,"root_task_id")>0&&number(value,"leaf_task_id")>0
                &&number(value,"root_task_id")!=number(value,"leaf_task_id")&&number(value,"display_id")>1
                &&string(value,"original_dump_token").matches("[0-9a-f]{1,32}")
                &&ProfileIdentity.uuid(string(value,"phone_boot")),"OWNED_RECENT_EFFECT_IDENTITY");
        yes(value,"normal_iatm_returned_true","original_leaf_call_returned","current_owned_recent_absent",
                "permission_process_preserved","original_empty_root_preserved","only_owned_recent_removed");
        no(value,"atomic_task_id_cas_claimed","serialized_evidence_grants_removal","old_failure_rewritten","business_deadline_extended");
        need(number(value,"normal_iatm_call_count")==1,"OWNED_RECENT_EFFECT_COUNT");
        long deadline=number(value,"original_deadline_elapsed_ms"),entered=number(value,"effect_entered_elapsed_ms"),
                returned=number(value,"effect_returned_elapsed_ms"),original=number(value,"original_leaf_returned_elapsed_ms");
        JSONObject before=value.getJSONObject("before");JSONArray after=value.getJSONArray("after");
        need(after.length()==2&&original>=0&&original<=number(before,"started_elapsed_ms")
                &&entered>=number(before,"finished_elapsed_ms")&&returned>=entered&&returned<deadline
                &&returned-number(before,"started_elapsed_ms")<1500,"OWNED_RECENT_EFFECT_CLOCK");
        observation(before,value,true,deadline);
        String permission=string(before.getJSONObject("scope").getJSONObject("permission_process"),"identity_sha256");
        String authority=string(before.getJSONObject("scope"),"permission_authority_sha256");
        String record=string(before.getJSONObject("scope"),"permission_process_record_token");
        String history=string(before,"protected_history_sha256"),stable=string(before,"selected_stable_sha256");
        long previous=returned,firstAfter=-1;
        for(int i=0;i<2;i++){
            JSONObject row=after.getJSONObject(i);observation(row,value,false,deadline);
            JSONObject scope=row.getJSONObject("scope");
            long started=number(row,"started_elapsed_ms");
            need(started>=previous&&(i==0||started>firstAfter)
                    &&permission.equals(string(scope.getJSONObject("permission_process"),"identity_sha256"))
                    &&authority.equals(string(scope,"permission_authority_sha256"))
                    &&record.equals(string(scope,"permission_process_record_token"))
                    &&history.equals(string(row,"protected_history_sha256"))
                    &&stable.equals(string(row,"selected_stable_sha256")),"OWNED_RECENT_DOUBLE_ABSENCE_BINDING");
            if(i==0)firstAfter=started;previous=number(row,"finished_elapsed_ms");
        }
    }
    private static void observation(JSONObject row,JSONObject owner,boolean present,long deadline)throws Exception{
        keys(row,"schema","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","raw_recents_sha256",
                "selected_recent_present","selected_stable_sha256","complete_physical_audit","owned_leaf_live_absent",
                "original_empty_root_preserved","protected_history_sha256","scope","serialized_observation_grants_removal");
        long started=number(row,"started_elapsed_ms"),finished=number(row,"finished_elapsed_ms"),until=number(row,"deadline_elapsed_ms");
        need("hepta.owned-detached-recent-observation.v1".equals(string(row,"schema"))
                &&Boolean.valueOf(present).equals(row.get("selected_recent_present"))
                &&started>=0&&finished>=started&&finished<until&&finished-started<1500&&until<=deadline,
                "OWNED_RECENT_OBSERVATION_CLOCK_OR_DOMAIN");
        yes(row,"complete_physical_audit","owned_leaf_live_absent","original_empty_root_preserved");
        no(row,"serialized_observation_grants_removal");
        for(String key:new String[]{"raw_recents_sha256","selected_stable_sha256","protected_history_sha256"})
            need(ProfileIdentity.hash(string(row,key)),"OWNED_RECENT_OBSERVATION_HASH");
        JSONObject scope=row.getJSONObject("scope");
        keys(scope,"schema","target_sha256","user_id","full_uid","phone_boot","started_elapsed_ms","finished_elapsed_ms",
                "deadline_elapsed_ms","maximum_age_ms","app_and_persistent_header_count","profile_process_count",
                "service_reference_count","profile_ps_bijection_complete","all_profile_package_lists_nonempty",
                "target_processes_absent","target_exposed_services_absent","permission_process","permission_process_record_token",
                "permission_authority_sha256","sources","pending_bringups_internal_structure_proven_empty",
                "atomic_snapshot_claimed","serialized_scope_grants_removal");
        need("hepta.owned-detached-recent-process-scope.v1".equals(string(scope,"schema"))
                &&string(owner,"target_sha256").equals(string(scope,"target_sha256"))
                &&number(scope,"user_id")==10&&number(scope,"full_uid")==number(owner,"full_uid")
                &&string(scope,"phone_boot").equals(string(owner,"phone_boot"))
                &&number(scope,"started_elapsed_ms")==started&&number(scope,"deadline_elapsed_ms")==until
                &&number(scope,"finished_elapsed_ms")>=started&&number(scope,"finished_elapsed_ms")<=finished
                &&number(scope,"maximum_age_ms")==1500&&number(scope,"app_and_persistent_header_count")>0
                &&number(scope,"profile_process_count")>0&&number(scope,"profile_process_count")<=number(scope,"app_and_persistent_header_count")
                &&number(scope,"service_reference_count")>=0
                &&string(scope,"permission_process_record_token").matches("[0-9a-f]{1,32}"),"OWNED_RECENT_SCOPE_RECEIPT");
        yes(scope,"profile_ps_bijection_complete","all_profile_package_lists_nonempty","target_processes_absent","target_exposed_services_absent");
        no(scope,"pending_bringups_internal_structure_proven_empty","atomic_snapshot_claimed","serialized_scope_grants_removal");
        JSONObject process=scope.getJSONObject("permission_process");
        keys(process,"pid","full_uid","parent_pid","start_ticks","process_name","cgroup_sha256","identity_sha256");
        long pid=number(process,"pid"),uid=number(process,"full_uid"),ppid=number(process,"parent_pid"),ticks=number(process,"start_ticks");
        String name=string(process,"process_name"),cgroup=string(process,"cgroup_sha256");
        need(pid>0&&uid==1010335&&ppid>0&&ticks>0&&ProfilePermissionTransient.PACKAGE.equals(name)
                &&ProfileIdentity.hash(cgroup)
                &&ProfileIdentity.sha(pid+"|"+uid+"|"+ppid+"|"+ticks+"|"+name+"|"+cgroup).equals(string(process,"identity_sha256")),
                "OWNED_RECENT_PERMISSION_EPOCH_RECEIPT");
        String authority=ProfileIdentity.sha("10|1010335|"+ProfilePermissionTransient.PACKAGE+"|"+ProfilePermissionTransient.COMPONENT
                +"|"+ProfilePermissionTransient.APK+"|"+ProfilePermissionTransient.APK_SHA+"|"+ProfilePermissionTransient.SIGNER+"|330000000");
        need(authority.equals(string(scope,"permission_authority_sha256")),"OWNED_RECENT_PERMISSION_AUTHORITY_RECEIPT");
        JSONObject sources=scope.getJSONObject("sources");keys(sources,"ps","processes","services","permission_stat_before","permission_stat_after");
        for(String key:new String[]{"ps","processes","services","permission_stat_before","permission_stat_after"}){
            JSONObject source=sources.getJSONObject(key);keys(source,"bytes","sha256");long bytes=number(source,"bytes");
            long max=key.equals("ps")?2*1024*1024:key.startsWith("permission_stat")?8192:16*1024*1024;
            need(bytes>0&&bytes<=max&&ProfileIdentity.hash(string(source,"sha256")),"OWNED_RECENT_SOURCE_COMMITMENT");
        }
    }
    private static String string(JSONObject o,String key)throws Exception{Object v=o.get(key);need(v instanceof String,"OWNED_RECENT_STRING_FIELD");return (String)v;}
    private static long number(JSONObject o,String key)throws Exception{Object v=o.get(key);need(v instanceof Integer||v instanceof Long,"OWNED_RECENT_INTEGER_FIELD");return ((Number)v).longValue();}
    private static void keys(JSONObject o,String... keys)throws Exception{Set<String> actual=new HashSet<String>();java.util.Iterator<String> it=o.keys();while(it.hasNext())actual.add(it.next());
        need(actual.equals(new HashSet<String>(Arrays.asList(keys))),"OWNED_RECENT_FIELDS");}
    private static void yes(JSONObject o,String... keys)throws Exception{for(String key:keys)need(Boolean.TRUE.equals(o.get(key)),"OWNED_RECENT_REQUIRED_TRUE");}
    private static void no(JSONObject o,String... keys)throws Exception{for(String key:keys)need(Boolean.FALSE.equals(o.get(key)),"OWNED_RECENT_REQUIRED_FALSE");}
    private static void need(boolean ok,String code)throws IOException{if(!ok)throw new IOException(code);}
    private OwnedDetachedRecentEvidence(){}
}
