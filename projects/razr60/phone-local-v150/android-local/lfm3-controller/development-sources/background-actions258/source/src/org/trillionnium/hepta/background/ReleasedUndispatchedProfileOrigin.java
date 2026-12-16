package org.trillionnium.hepta.background;

import org.json.JSONArray;
import org.json.JSONObject;
import static org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery.*;

/** Parses a completed close before permission preparation. This is historical
 * evidence only; no socket, task, display, input or recovery effect is exposed. */
public final class ReleasedUndispatchedProfileOrigin {
    public static final String PROOF_SCHEMA="hepta.public-profile-released-before-prepare-current-absence.v1";
    public static final String SOURCE="fresh_public_profile_absence_after_released_unstarted_preparation";
    private ReleasedUndispatchedProfileOrigin(){}

    public static boolean matches(JSONObject result)throws Exception{
        if(result.get("profile_permission_preparation")!=JSONObject.NULL)return false;
        JSONObject last=result.getJSONObject("background_cleanup").getJSONObject("last_broker_response");
        return "close".equals(last.get("operation"))&&"RELEASED".equals(last.get("state"));
    }

    /** The App's bootstrapDispatched bit is assigned after a reply. It cannot
     * independently prove that a request was never sent. Require the broker's
     * exact NOT_STARTED, empty-owned, successful-close projection as well. */
    public static void requireClosedResponse(JSONObject response,ProfileInstallation target,String generation,
            int displayId,String displayName,long expiresElapsed,String scopeSha256)throws Exception{
        keys(response,"version","request_id","generation","ok","state","display_id","flags","width","height","density",
                "display_geometry_snapshot","display_geometry_readback","dispatched","display_name","expires_elapsed_ms",
                "capture_secure","always_unlocked","ime_policy","display_policy_readback","display_scope_sha256",
                "public_own_group_readback_wire","public_scope_admission_retired","public_scope_closing","public_surface_detach",
                "public_task_location","public_profile_recent_history","public_policy_diagnostics","operation_failure_diagnostics",
                "operation","profile_target_wire","profile_current_identity_verified","profile_cleanup","profile_cleanup_diagnostics",
                "profile_last_leaf_validation","profile_first_root_refusal","profile_permission_first_read_mismatch",
                "profile_personal_task_audit","profile_cleanup_known","profile_custody_retained","profile_permission_preparing",
                "profile_permission_preparation_state","terminal_reason");
        need(target!=null&&displayId>1&&ProfileIdentity.uuid(generation)&&ProfileIdentity.hash(scopeSha256)
                &&number(response,"version")== (target instanceof ExplicitProfileTarget?BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION:BrokerProtocol.PUBLIC_OWN_GROUP_PROFILE_VERSION)
                &&ProfileIdentity.uuid(string(response,"request_id"))&&generation.equals(string(response,"generation"))
                &&number(response,"display_id")==displayId&&displayName.equals(string(response,"display_name"))
                &&expiresElapsed==number(response,"expires_elapsed_ms")&&scopeSha256.equals(string(response,"display_scope_sha256"))
                &&target.wire().equals(string(response,"profile_target_wire"))&&"close".equals(string(response,"operation"))
                &&"RELEASED".equals(string(response,"state"))&&"client_close".equals(string(response,"terminal_reason"))
                &&"NOT_STARTED".equals(string(response,"profile_permission_preparation_state")),"UNSTARTED_CLOSE_IDENTITY");
        yes(response,"ok","always_unlocked","public_scope_admission_retired","public_scope_closing","profile_cleanup_known");
        no(response,"dispatched","capture_secure","profile_current_identity_verified","profile_custody_retained","profile_permission_preparing");
        need("hide".equals(string(response,"ime_policy"))&&response.get("public_own_group_readback_wire")==JSONObject.NULL
                &&response.get("display_policy_readback")==JSONObject.NULL,"UNSTARTED_CLOSE_POLICY");
        nullLeaves(response);requireEmptyDiagnostics(response);
        requireEmptyCleanup(response.getJSONObject("profile_cleanup"),target,generation,displayId,true);
        requireEmptyHistory(response.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history"),target,0,expiresElapsed);
        JSONObject location=response.getJSONObject("public_task_location");
        keys(location,"schema","target_sha256","target_package","target_full_uid","foreground_scope","generation","display_id",
                "target_user_id","observed_elapsed_ms","initial_task_count","observed_owned_task_ids","retired",
                "physical_user_activity_frozen","recents_unchanged_claimed","task_mutation_authority");
        need("hepta.public-own-group.task-location.v2".equals(string(location,"schema"))&&target.sha256.equals(string(location,"target_sha256"))
                &&target.packageName.equals(string(location,"target_package"))&&number(location,"target_full_uid")==target.fullUid
                &&"selected_target_and_observed_owned_tasks".equals(string(location,"foreground_scope"))
                &&generation.equals(string(location,"generation"))&&number(location,"display_id")==displayId
                &&number(location,"target_user_id")==target.profile.userId&&number(location,"observed_elapsed_ms")>=0
                &&number(location,"initial_task_count")>0&&number(location,"initial_task_count")<=ProfileTaskPolicy.MAX_ROOTS+ProfileTaskPolicy.MAX_LEAVES
                &&location.getJSONArray("observed_owned_task_ids").length()==0,"UNSTARTED_CLOSE_LOCATION");
        no(location,"retired","physical_user_activity_frozen","recents_unchanged_claimed","task_mutation_authority");
        requireEmptyHistory(response.getJSONObject("public_profile_recent_history"),target,0,expiresElapsed);
    }

    static void nullLeaves(JSONObject row)throws Exception{
        for(String key:new String[]{"profile_last_leaf_validation","profile_first_root_refusal","profile_permission_first_read_mismatch"})
            need(row.get(key)==JSONObject.NULL,"UNSTARTED_CLOSE_LEAF_EVIDENCE");
        if(row.has("profile_personal_task_audit"))need(row.get("profile_personal_task_audit")==JSONObject.NULL,"UNSTARTED_CLOSE_PERSONAL_AUDIT");
    }
    static void requireEmptyCleanup(JSONObject value,ProfileInstallation target,String generation,int display,boolean closed)throws Exception{
        keys(value,"schema","generation","display_id","target_sha256","user_id","user_serial","full_uid","cleanup_known",
                "live_tasks_absent","recents_tasks_absent","foreign_tasks_present","identity_unknown","owned_tasks",
                "public_foreign_recent_history","recents_absence_scope");
        need("hepta.profile-task-cleanup.v1".equals(string(value,"schema"))&&generation.equals(string(value,"generation"))
                &&display==number(value,"display_id")&&target.sha256.equals(string(value,"target_sha256"))
                &&number(value,"user_id")==target.profile.userId&&number(value,"user_serial")==target.profile.serial
                &&number(value,"full_uid")==target.fullUid&&value.getJSONArray("owned_tasks").length()==0
                &&"owned_target_only_with_foreign_history_preserved".equals(string(value,"recents_absence_scope")),
                "UNSTARTED_CLOSE_CLEANUP_IDENTITY");
        no(value,"foreign_tasks_present");
        for(String key:new String[]{"cleanup_known","live_tasks_absent","recents_tasks_absent"})
            need(Boolean.valueOf(closed).equals(value.get(key)),"UNSTARTED_CLOSE_CLEANUP_STATUS");
        need(Boolean.valueOf(!closed).equals(value.get("identity_unknown")),"UNSTARTED_CLOSE_CLEANUP_STATUS");
    }
    static void requireEmptyHistory(JSONObject history,ProfileInstallation target,long created,long last)throws Exception{
        keys(history,"schema","target_sha256","foreign_dormant_history_preserved","nonphysical_history_preserved","history_refusal_latched",
                "history_refusal_reason","history_preservation_scope","physical_history_frozen","unrelated_physical_history_changes_observed",
                "recents_presentation_changes_observed","protected_history_sha256","current_protected_history_sha256","baseline_elapsed_ms",
                "current_elapsed_ms","baseline_raw_sha256","current_raw_sha256","nonowned_history_sha256","baseline_task_ids",
                "owned_task_ids","owned_target_absent","serialized_task_ids_grant_authority");
        need("hepta.public-profile-history-custody.v2".equals(string(history,"schema"))&&target.sha256.equals(string(history,"target_sha256"))
                &&"nonphysical_and_unresolved_recents".equals(string(history,"history_preservation_scope"))
                &&history.get("history_refusal_reason")==JSONObject.NULL&&history.getJSONArray("owned_task_ids").length()==0
                &&number(history,"baseline_elapsed_ms")>=created&&number(history,"current_elapsed_ms")>=number(history,"baseline_elapsed_ms")
                &&number(history,"current_elapsed_ms")<=last,"UNSTARTED_CLOSE_HISTORY");
        yes(history,"foreign_dormant_history_preserved","nonphysical_history_preserved","owned_target_absent");
        no(history,"history_refusal_latched","physical_history_frozen","unrelated_physical_history_changes_observed",
                "recents_presentation_changes_observed","serialized_task_ids_grant_authority");
        for(String key:new String[]{"protected_history_sha256","current_protected_history_sha256","baseline_raw_sha256","current_raw_sha256","nonowned_history_sha256"})
            need(ProfileIdentity.hash(string(history,key)),"UNSTARTED_CLOSE_HISTORY_HASH");
        need(same(history.get("protected_history_sha256"),history.get("current_protected_history_sha256")),"UNSTARTED_CLOSE_HISTORY_CHANGED");
        JSONArray baseline=history.getJSONArray("baseline_task_ids");java.util.HashSet<Long> ids=new java.util.HashSet<Long>();
        need(baseline.length()<=4096,"UNSTARTED_CLOSE_HISTORY_BOUND");
        for(int i=0;i<baseline.length();i++){Object value=baseline.get(i);need(value instanceof Integer||value instanceof Long,"UNSTARTED_CLOSE_HISTORY_ID");
            long id=((Number)value).longValue();need(id>0&&id<=Integer.MAX_VALUE&&ids.add(id),"UNSTARTED_CLOSE_HISTORY_ID");}
    }
    static void requireEmptyDiagnostics(JSONObject row)throws Exception{
        JSONObject policy=row.getJSONObject("public_policy_diagnostics"),operation=row.getJSONObject("operation_failure_diagnostics"),cleanup=row.getJSONObject("profile_cleanup_diagnostics");
        keys(policy,"schema","first_failure","diagnostics_grant_authority","provides_cleanup_proof");
        need("hepta.public-policy-diagnostics.v1".equals(string(policy,"schema"))&&policy.get("first_failure")==JSONObject.NULL,"UNSTARTED_CLOSE_POLICY_FAILURE");
        no(policy,"diagnostics_grant_authority","provides_cleanup_proof");
        keys(operation,"schema","first_failure","first_failure_source_locations","diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        need("hepta.broker-operation-first-failure.v1".equals(string(operation,"schema"))&&operation.get("first_failure")==JSONObject.NULL
                &&operation.get("first_failure_source_locations")==JSONObject.NULL,"UNSTARTED_CLOSE_OPERATION_FAILURE");
        no(operation,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        keys(cleanup,"schema","first_failure","diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        need("hepta.profile-cleanup-diagnostics.v1".equals(string(cleanup,"schema"))&&cleanup.get("first_failure")==JSONObject.NULL,"UNSTARTED_CLOSE_CLEANUP_FAILURE");
        no(cleanup,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
    }
    private static void yes(JSONObject value,String... keys)throws Exception{for(String key:keys)need(Boolean.TRUE.equals(value.get(key)),"UNSTARTED_CLOSE_EXPECTED_TRUE_"+key);}
    private static void no(JSONObject value,String... keys)throws Exception{for(String key:keys)need(Boolean.FALSE.equals(value.get(key)),"UNSTARTED_CLOSE_EXPECTED_FALSE_"+key);}
}
