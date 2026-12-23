package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.*;
import org.json.*;

/** Read-only validation for the separate no-prior-leaf-effect cleanup domain.
 * V6's process-bearing/returned-leaf contract is deliberately not changed. */
public final class OwnedProcesslessRecentEvidence {
    public static final String INTERVAL="hepta.retained-profile-cleanup-interval.v7";
    static final String EFFECT="hepta.owned-processless-recent-removal.v1";
    public static void requireInterval(JSONObject interval)throws Exception{
        need(INTERVAL.equals(s(interval,"schema")),"PROCESSLESS_RECENT_INTERVAL_SCHEMA");
        JSONObject proof=interval.getJSONObject("owned_detached_recent_removal");proof(proof);
        for(String name:new String[]{"generation","target_sha256"})need(s(proof,name).equals(s(interval,name)),"PROCESSLESS_RECENT_INTERVAL_IDENTITY");
        for(String name:new String[]{"root_task_id","leaf_task_id","display_id"})need(n(proof,name)==n(interval,name),"PROCESSLESS_RECENT_INTERVAL_TASKS");
        long deadline=n(interval,"deadline_elapsed_ms"),started=n(interval,"started_elapsed_ms"),finished=n(interval,"finished_elapsed_ms");
        need(started>=0&&deadline==n(proof,"original_deadline_elapsed_ms")&&deadline-started<=10000
                &&n(proof.getJSONObject("before"),"started_elapsed_ms")>=started
                &&finished>=n(proof.getJSONArray("after").getJSONObject(1),"finished_elapsed_ms")&&finished<deadline,
                "PROCESSLESS_RECENT_INTERVAL_TIME");
        yes(interval,"detached_recent_task_removal_supported","root_delete_attempted","original_display_release_attempted",
                "current_tasks_absent","current_display_absent","outside_nonphysical_tasks_unchanged",
                "physical_device_identity_verified","physical_owned_exclusion_verified","original_identity_unknown");
        no(interval,"leaf_remove_attempted","original_cleanup_known","business_admission_restored","old_failure_rewritten",
                "serialized_tokens_grant_authority","physical_history_frozen");
        need(!interval.has("dormant_recent_retained")&&!interval.has("preserved_target_history")
                &&n(interval,"maximum_census_to_effect_age_ms")==1500,"PROCESSLESS_RECENT_INTERVAL_DOMAIN");
        JSONObject history=interval.getJSONObject("fresh_cleanup_history");
        need("hepta.retained-profile-fresh-history.v2".equals(s(history,"schema"))
                &&s(proof.getJSONObject("before"),"protected_history_sha256").equals(s(history,"protected_history_sha256")),
                "PROCESSLESS_RECENT_INTERVAL_HISTORY");
    }
    private static void proof(JSONObject p)throws Exception{
        keys(p,"schema","generation","target_sha256","target_package","base_component","user_id","full_uid",
                "root_task_id","leaf_task_id","display_id","original_dump_token","phone_boot","original_deadline_elapsed_ms",
                "effect_entered_elapsed_ms","effect_returned_elapsed_ms","normal_iatm_returned_true","normal_iatm_call_count",
                "original_start_accepted","original_owner_retained","original_live_binder_retained","original_leaf_remove_attempted",
                "original_root_delete_attempted","before","after","current_owned_recent_absent","target_work_absent_before_and_after",
                "normal_api_may_cleanup_target_services","normal_api_may_kill_target_processes","original_empty_root_preserved",
                "only_owned_recent_removed","atomic_task_id_cas_claimed","serialized_evidence_grants_removal","old_failure_rewritten",
                "business_deadline_extended");
        need(EFFECT.equals(s(p,"schema"))&&ProfileIdentity.uuid(s(p,"generation"))&&ProfileIdentity.hash(s(p,"target_sha256"))
                &&ProfileTarget.CTRIP.equals(s(p,"target_package"))&&s(p,"base_component").matches("ctrip\\.android\\.view/[A-Za-z0-9_.$]+")
                &&n(p,"user_id")==10&&n(p,"full_uid")/100000==10&&n(p,"root_task_id")>0&&n(p,"leaf_task_id")>0
                &&n(p,"root_task_id")!=n(p,"leaf_task_id")&&n(p,"display_id")>1&&s(p,"original_dump_token").matches("[0-9a-f]{1,32}")
                &&ProfileIdentity.uuid(s(p,"phone_boot")),"PROCESSLESS_RECENT_PROOF_IDENTITY");
        yes(p,"normal_iatm_returned_true","original_start_accepted","original_owner_retained","original_live_binder_retained",
                "current_owned_recent_absent","target_work_absent_before_and_after","normal_api_may_cleanup_target_services",
                "normal_api_may_kill_target_processes","original_empty_root_preserved","only_owned_recent_removed");
        no(p,"original_leaf_remove_attempted","original_root_delete_attempted","atomic_task_id_cas_claimed",
                "serialized_evidence_grants_removal","old_failure_rewritten","business_deadline_extended");
        need(n(p,"normal_iatm_call_count")==1,"PROCESSLESS_RECENT_EFFECT_COUNT");
        long deadline=n(p,"original_deadline_elapsed_ms"),entered=n(p,"effect_entered_elapsed_ms"),returned=n(p,"effect_returned_elapsed_ms");
        JSONObject first=p.getJSONObject("before");JSONArray after=p.getJSONArray("after");
        need(after.length()==2&&entered>=n(first,"finished_elapsed_ms")&&returned>=entered&&returned<deadline
                &&returned-n(first,"started_elapsed_ms")<1500,"PROCESSLESS_RECENT_EFFECT_TIME");
        observation(first,p,true,deadline);String history=s(first,"protected_history_sha256"),selected=s(first,"selected_stable_sha256");
        long previous=returned,firstAfter=-1;
        for(int i=0;i<2;i++){
            JSONObject row=after.getJSONObject(i);observation(row,p,false,deadline);long at=n(row,"started_elapsed_ms");
            need(at>=previous&&(i==0||at>firstAfter)&&history.equals(s(row,"protected_history_sha256"))
                    &&selected.equals(s(row,"selected_stable_sha256")),"PROCESSLESS_RECENT_DOUBLE_ABSENCE_BINDING");
            if(i==0)firstAfter=at;previous=n(row,"finished_elapsed_ms");
        }
    }
    private static void observation(JSONObject row,JSONObject owner,boolean present,long deadline)throws Exception{
        keys(row,"schema","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","raw_recents_sha256",
                "selected_recent_present","selected_stable_sha256","complete_physical_audit","owned_leaf_live_absent",
                "original_empty_root_preserved","protected_history_sha256","scope","serialized_observation_grants_removal");
        long at=n(row,"started_elapsed_ms"),end=n(row,"finished_elapsed_ms"),until=n(row,"deadline_elapsed_ms");
        need("hepta.owned-processless-recent-observation.v1".equals(s(row,"schema"))&&Boolean.valueOf(present).equals(row.get("selected_recent_present"))
                &&at>=0&&end>=at&&end<until&&end-at<1500&&until<=deadline,"PROCESSLESS_RECENT_OBSERVATION_TIME");
        yes(row,"complete_physical_audit","owned_leaf_live_absent","original_empty_root_preserved");no(row,"serialized_observation_grants_removal");
        for(String k:new String[]{"raw_recents_sha256","selected_stable_sha256","protected_history_sha256"})need(ProfileIdentity.hash(s(row,k)),"PROCESSLESS_RECENT_OBSERVATION_HASH");
        JSONObject scope=row.getJSONObject("scope");
        keys(scope,"schema","target_sha256","user_id","full_uid","phone_boot","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms",
                "maximum_age_ms","app_and_persistent_header_count","profile_process_count","service_reference_count","provider_reference_count",
                "target_processes_absent_twice","profile_ps_ams_bijection_complete","target_pending_starts_absent","target_exposed_services_absent",
                "target_exposed_providers_absent","sources","internal_pending_bringups_proven_empty","atomic_snapshot_claimed","serialized_scope_grants_removal");
        need("hepta.owned-processless-recent-effect-scope.v1".equals(s(scope,"schema"))&&s(owner,"target_sha256").equals(s(scope,"target_sha256"))
                &&n(scope,"user_id")==10&&n(scope,"full_uid")==n(owner,"full_uid")&&s(scope,"phone_boot").equals(s(owner,"phone_boot"))
                &&n(scope,"started_elapsed_ms")==at&&n(scope,"deadline_elapsed_ms")==until&&n(scope,"finished_elapsed_ms")>=at
                &&n(scope,"finished_elapsed_ms")<=end&&n(scope,"maximum_age_ms")==1500&&n(scope,"app_and_persistent_header_count")>0
                &&n(scope,"profile_process_count")>=0&&n(scope,"profile_process_count")<=n(scope,"app_and_persistent_header_count")
                &&n(scope,"service_reference_count")>=0&&n(scope,"provider_reference_count")>=0,"PROCESSLESS_RECENT_SCOPE_BINDING");
        yes(scope,"target_processes_absent_twice","profile_ps_ams_bijection_complete","target_pending_starts_absent",
                "target_exposed_services_absent","target_exposed_providers_absent");
        no(scope,"internal_pending_bringups_proven_empty","atomic_snapshot_claimed","serialized_scope_grants_removal");
        JSONObject sources=scope.getJSONObject("sources");keys(sources,"ps_before","ps_after","processes","services","providers");
        for(String k:new String[]{"ps_before","ps_after","processes","services","providers"}){
            JSONObject source=sources.getJSONObject(k);keys(source,"bytes","sha256");
            need(n(source,"bytes")>0&&n(source,"bytes")<=(k.startsWith("ps_")?2*1024*1024:16*1024*1024)
                    &&ProfileIdentity.hash(s(source,"sha256")),"PROCESSLESS_RECENT_SOURCE_COMMITMENT");
        }
    }
    private static String s(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof String,"PROCESSLESS_RECENT_STRING");return (String)v;}
    private static long n(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof Integer||v instanceof Long,"PROCESSLESS_RECENT_INTEGER");return ((Number)v).longValue();}
    private static void keys(JSONObject o,String... names)throws Exception{Set<String> actual=new HashSet<String>();Iterator<String> i=o.keys();while(i.hasNext())actual.add(i.next());need(actual.equals(new HashSet<String>(Arrays.asList(names))),"PROCESSLESS_RECENT_FIELDS");}
    private static void yes(JSONObject o,String... names)throws Exception{for(String k:names)need(Boolean.TRUE.equals(o.get(k)),"PROCESSLESS_RECENT_REQUIRED_TRUE");}
    private static void no(JSONObject o,String... names)throws Exception{for(String k:names)need(Boolean.FALSE.equals(o.get(k)),"PROCESSLESS_RECENT_REQUIRED_FALSE");}
    private static void need(boolean ok,String code)throws IOException{if(!ok)throw new IOException(code);}
    private OwnedProcesslessRecentEvidence(){}
}
