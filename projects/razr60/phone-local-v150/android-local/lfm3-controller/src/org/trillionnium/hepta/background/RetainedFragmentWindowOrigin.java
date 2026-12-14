package org.trillionnium.hepta.background;

import org.json.JSONArray;
import org.json.JSONObject;

/** An immutable failed window-read origin, never a cleanup capability.
 * The original read and history interval remain failed. The unchanged Request,
 * live retained broker and independent current-absence checks still decide
 * whether this exact owner's resources can be retired. No business resumes. */
final class RetainedFragmentWindowOrigin {
    private static final String ARGUMENT="java.lang.IllegalArgumentException";
    private RetainedFragmentWindowOrigin(){}

    static boolean accepts(JSONObject terminal,JSONObject response,ProfileTarget target,
            String generation,int display,long created,long expires,long started)throws Exception{
        if(!"FRAMEWORK_OPERATION_FAILED".equals(response.opt("error")))return false;
        need(target!=null&&target.profile.userId==10&&target.profile.parentUserId==0&&display>1,"SCOPE");
        need("window".equals(string(response,"operation"))&&"FRAMEWORK_OPERATION_FAILED".equals(string(terminal,"reason"))
                &&"PUBLIC_SCOPE_RETIRED".equals(string(response,"public_scope_retirement_error"))
                &&generation.equals(string(terminal,"generation"))&&generation.equals(string(response,"generation"))
                &&display==number(terminal,"display_id")&&display==number(response,"display_id"),"FAILED_WINDOW");
        yes(response,"public_scope_admission_retired","public_scope_closing","profile_custody_retained");
        no(response,"ok","dispatched");yes(terminal,"public_scope_admission_retired","profile_custody_retained");
        no(terminal,"release_confirmed");
        for(String key:new String[]{"operation_failure_diagnostics","profile_cleanup_diagnostics","profile_cleanup",
                "profile_last_leaf_validation","public_surface_detach","profile_first_root_refusal","profile_permission_first_read_mismatch"})
            need(same(terminal.get(key),response.get(key)),"ORIGINAL_CAPTURE_CHANGED");
        need(terminal.getJSONObject("profile_first_root_refusal").length()==0
                &&terminal.getJSONObject("profile_permission_first_read_mismatch").length()==0,"OTHER_REFUSAL");

        JSONObject operation=terminal.getJSONObject("operation_failure_diagnostics"),failure=operation.getJSONObject("first_failure");
        keys(operation,"schema","first_failure","first_failure_source_locations","diagnostics_grant_authority",
                "provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        keys(failure,"phase","observed_elapsed_ms","operation","request_id","code","exception_class","cause_class",
                "cause_classes","cause_chain_cycle","cause_chain_truncated","category");
        need("hepta.broker-operation-first-failure.v1".equals(string(operation,"schema"))
                &&"RESPONSE_RECENT_HISTORY".equals(string(failure,"phase"))&&"window".equals(string(failure,"operation"))
                &&string(response,"request_id").equals(string(failure,"request_id"))
                &&"FRAMEWORK_OPERATION_FAILED".equals(string(failure,"code"))&&ARGUMENT.equals(string(failure,"exception_class"))
                &&ARGUMENT.equals(string(failure,"cause_class"))&&"FRAMEWORK_ARGUMENT_REJECTED".equals(string(failure,"category")),"FIRST_FAILURE");
        JSONArray causes=failure.getJSONArray("cause_classes");need(causes.length()==1&&ARGUMENT.equals(causes.get(0)),"CAUSE_CHAIN");
        no(failure,"cause_chain_cycle","cause_chain_truncated");
        no(operation,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        source(operation.getJSONObject("first_failure_source_locations"));

        JSONObject custody=terminal.getJSONObject("profile_cleanup"),history=custody.getJSONObject("public_foreign_recent_history");
        need("hepta.profile-task-cleanup.v1".equals(string(custody,"schema"))&&generation.equals(string(custody,"generation"))
                &&display==number(custody,"display_id")&&target.sha256.equals(string(custody,"target_sha256"))
                &&number(custody,"user_id")==target.profile.userId&&number(custody,"user_serial")==target.profile.serial
                &&number(custody,"full_uid")==target.fullUid,"CUSTODY");
        no(custody,"cleanup_known","live_tasks_absent","recents_tasks_absent","foreign_tasks_present");yes(custody,"identity_unknown");
        need("hepta.public-profile-history-custody.v2".equals(string(history,"schema"))
                &&target.sha256.equals(string(history,"target_sha256"))&&"FRAGMENT_READ_CONTEXT".equals(string(history,"history_refusal_reason"))
                &&"nonphysical_and_unresolved_recents".equals(string(history,"history_preservation_scope"))
                &&ProfileIdentity.hash(string(history,"protected_history_sha256"))
                &&same(history.get("protected_history_sha256"),history.get("current_protected_history_sha256")),"HISTORICAL_READ_KIND");
        yes(history,"history_refusal_latched");
        no(history,"foreign_dormant_history_preserved","nonphysical_history_preserved","physical_history_frozen",
                "unrelated_physical_history_changes_observed","recents_presentation_changes_observed","owned_target_absent","serialized_task_ids_grant_authority");
        JSONArray rows=custody.getJSONArray("owned_tasks");need(rows.length()==1,"OWNED_COUNT");JSONObject owned=rows.getJSONObject(0);
        long root=number(owned,"parent_task_id"),leaf=number(owned,"task_id");
        need(root>0&&root<=Integer.MAX_VALUE&&leaf>0&&leaf<=Integer.MAX_VALUE&&root!=leaf
                &&ProfileIdentity.uuid(string(owned,"task_token_id"))&&number(owned,"user_id")==target.profile.userId
                &&number(owned,"user_serial")==target.profile.serial&&number(owned,"full_uid")==target.fullUid,"OWNED_IDENTITY");
        no(owned,"live_absent","recents_absent");
        JSONObject validation=terminal.getJSONObject("profile_last_leaf_validation");
        yes(validation,"valid","launch_cookie_present","actual_task_token_equal_to_retained","retained_task_identity_matches","complete_global_leaf_matches");
        no(validation,"serialized_token_is_authority");
        need(validation.get("refusal_code")==JSONObject.NULL&&"retained_leaf".equals(string(validation,"phase"))
                &&leaf==number(validation,"retained_task_id")&&leaf==number(validation,"observed_task_id")
                &&root==number(validation,"observed_parent_id")&&display==number(validation,"observed_display_id")
                &&target.profile.userId==number(validation,"observed_user_id")&&target.fullUid==number(validation,"observed_full_uid")
                &&target.fullUid==number(validation,"observed_top_activity_info_uid"),"HELD_OWNER");
        JSONObject checks=validation.getJSONObject("checks");
        String[] ownerChecks={"dispatch_marked","task_info_present","task_id_positive","task_id_differs_from_root","task_id_absent_before_launch",
                "actual_task_token_present","actual_task_token_differs_from_root","display_matches","user_matches","parent_matches","full_uid_matches",
                "top_activity_info_uid_matches","first_claim_launch_cookie","intent_package_matches","base_package_matches","top_package_matches",
                "real_package_matches","orig_package_matches"};
        keys(checks,ownerChecks);yes(checks,ownerChecks);

        JSONObject refusal=terminal.getJSONObject("public_profile_first_history_refusal");
        need("hepta.public-profile-first-history-refusal.v1".equals(string(refusal,"schema"))
                &&"FRAGMENT_READ_CONTEXT".equals(string(refusal,"reason"))&&"observe".equals(string(refusal,"operation"))
                &&"CENSUS".equals(string(refusal,"stage"))&&target.sha256.equals(string(refusal,"target_sha256"))
                &&target.sha256.equals(string(refusal,"attempt_target_sha256"))&&display==number(refusal,"attempt_display_id")
                &&root==number(refusal,"attempt_root_id")&&leaf==number(refusal,"attempt_leaf_id")
                &&refusal.getJSONArray("owned_ids_in_this_comparison").length()==0,"FAILED_CENSUS_ORIGIN");
        yes(refusal,"diagnostic_only","first_refusal_only");
        no(refusal,"raw_text_model_input","serialized_task_ids_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        JSONObject cleanup=terminal.getJSONObject("profile_cleanup_diagnostics"),retire=cleanup.getJSONObject("first_failure");
        need("hepta.profile-cleanup-diagnostics.v1".equals(string(cleanup,"schema"))&&"TASK_RETIRE".equals(string(retire,"phase"))
                &&"FRAMEWORK_OPERATION_FAILED".equals(string(retire,"code")),"CLEANUP_FAILURE");
        no(cleanup,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        long failed=number(failure,"observed_elapsed_ms"),observed=number(validation,"observed_elapsed_ms");
        need(created<=number(history,"baseline_elapsed_ms")&&number(history,"baseline_elapsed_ms")<=number(history,"current_elapsed_ms")
                &&number(history,"current_elapsed_ms")==number(refusal,"last_successful_elapsed_ms")
                &&number(history,"current_elapsed_ms")<=number(refusal,"observed_elapsed_ms")
                &&number(refusal,"observed_elapsed_ms")<=failed&&failed<=number(retire,"cleanup_started_elapsed_ms")
                &&number(retire,"cleanup_started_elapsed_ms")<=observed&&observed<=number(retire,"observed_elapsed_ms")
                &&number(retire,"observed_elapsed_ms")<number(retire,"task_reads_deadline_elapsed_ms")
                &&number(retire,"task_reads_deadline_elapsed_ms")-number(retire,"cleanup_started_elapsed_ms")==1400
                &&number(retire,"task_reads_deadline_elapsed_ms")<=expires&&expires<started,"FAILURE_CLOCK_ORDER");
        JSONObject detach=terminal.getJSONObject("public_surface_detach");
        yes(detach,"admission_irrevocably_retired","worker_claimed","identity_read_completed","adapter_entered","api_attempted","api_returned","worker_finished");
        no(detach,"late_create_worker_claimed","deadline_exceeded","surface_stopped_verified","provides_task_or_display_cleanup_proof",
                "allows_input_or_model_resumption","shutdown_depends_on_fresh_display_binder_query");
        need("API_RETURNED_UNVERIFIED".equals(string(detach,"state"))&&"FROZEN_FRAMEWORK_IDENTITY".equals(string(detach,"identity_source"))
                &&"".equals(string(detach,"failure_type"))&&failed<=number(detach,"began_elapsed_ms")
                &&number(detach,"began_elapsed_ms")<=number(detach,"ended_elapsed_ms")&&number(detach,"ended_elapsed_ms")<=observed,"SURFACE_RETIREMENT");
        return true;
    }
    private static void source(JSONObject source)throws Exception{
        keys(source,"schema","frames","frame_limit","scan_limit_per_exception","frame_limit_reached","scan_truncated",
                "source_frame_read_failed","compiled_source_methods_only","raw_stack_recorded","exception_messages_recorded","file_paths_recorded","grants_authority");
        need("hepta.broker-operation-source-locations.v1".equals(string(source,"schema"))&&number(source,"frame_limit")==4
                &&number(source,"scan_limit_per_exception")==32,"SOURCE_KIND");
        yes(source,"frame_limit_reached","compiled_source_methods_only");
        no(source,"scan_truncated","source_frame_read_failed","raw_stack_recorded","exception_messages_recorded","file_paths_recorded","grants_authority");
        String[] classes={"ProfileTaskFragments","ProfileTaskFragments$Read","ProfileTaskFragments$Read","ProfileTaskFragments"};
        String[] methods={"need","<init>","<init>","resolveCurrent"};
        JSONArray frames=source.getJSONArray("frames");need(frames.length()==4,"SOURCE_COUNT");
        for(int i=0;i<4;i++){JSONObject row=frames.getJSONObject(i);keys(row,"class","method","line","exception_role");
            need(("org.trillionnium.hepta.background."+classes[i]).equals(string(row,"class"))&&methods[i].equals(string(row,"method"))
                    &&number(row,"line")>0&&number(row,"line")<=Integer.MAX_VALUE&&"first_exception".equals(string(row,"exception_role")),"SOURCE_IDENTITY");}
    }
    private static boolean same(Object a,Object b)throws Exception{return PublicProfileBusinessAbsenceRecovery.same(a,b);}
    private static void keys(JSONObject o,String... names)throws Exception{PublicProfileBusinessAbsenceRecovery.keys(o,names);}
    private static String string(JSONObject o,String k)throws Exception{return PublicProfileBusinessAbsenceRecovery.string(o,k);}
    private static long number(JSONObject o,String k)throws Exception{return PublicProfileBusinessAbsenceRecovery.number(o,k);}
    private static void yes(JSONObject o,String... names)throws Exception{for(String k:names)need(Boolean.TRUE.equals(o.get(k)),"EXPECTED_TRUE_"+k);}
    private static void no(JSONObject o,String... names)throws Exception{for(String k:names)need(Boolean.FALSE.equals(o.get(k)),"EXPECTED_FALSE_"+k);}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException("RETAINED_FRAGMENT_WINDOW_"+why);}
}
