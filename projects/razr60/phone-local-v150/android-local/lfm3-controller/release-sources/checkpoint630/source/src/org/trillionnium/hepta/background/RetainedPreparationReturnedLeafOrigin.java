package org.trillionnium.hepta.background;

import org.json.JSONArray;
import org.json.JSONObject;

/** Preserved prepare-state failure followed by an already returned leaf remove.
 * The finishing TaskInfo remains invalid. This immutable historical kind has no
 * Binder, display, input, replay, or current-absence authority. Only the original
 * retained broker may retire its remaining resources after its own fresh reads.
 */
final class RetainedPreparationReturnedLeafOrigin {
    static final String SCHEMA="hepta.retained-preparation-returned-leaf-origin.v1";
    static final String PROOF_SCHEMA="hepta.public-profile-pre-native-returned-leaf-absence.v1";
    static final String SOURCE="fresh_public_profile_absence_after_retained_preparation_returned_leaf";
    private static final String ARGUMENT="java.lang.IllegalArgumentException";
    private final long root,leaf;
    private final String leafText,text;

    private RetainedPreparationReturnedLeafOrigin(long root,long leaf,JSONObject failed,JSONObject evidence)throws Exception{
        this.root=root;this.leaf=leaf;leafText=canonical(failed);text=canonical(evidence);
    }
    /** Selection alone grants nothing. bind and the complete Request below must
     * accept all original files; unknown or incomplete variants still fail. */
    static boolean selects(JSONObject response){
        JSONObject cleanup=response.optJSONObject("profile_cleanup"),operation=response.optJSONObject("operation_failure_diagnostics");
        JSONObject failure=operation==null?null:operation.optJSONObject("first_failure");
        return cleanup!=null&&cleanup.has("returned_leaf_retirement_read")&&failure!=null
                &&"PREPARE_STATE_PHYSICAL_FENCE".equals(failure.opt("phase"))
                &&ARGUMENT.equals(failure.opt("exception_class"));
    }
    static RetainedPreparationReturnedLeafOrigin bind(JSONObject terminal,JSONObject response,
            ProfileTarget target,String generation,int display,long created,long expires,long started)throws Exception{
        need(target!=null&&target.profile.userId==10,"MODE");
        for(String key:new String[]{"profile_last_leaf_validation","profile_permission_first_read_mismatch",
                "profile_first_root_refusal","profile_cleanup_diagnostics","operation_failure_diagnostics","profile_cleanup","public_surface_detach"})
            need(same(terminal.get(key),response.get(key)),"ORIGINAL_DIAGNOSTICS_CHANGED");
        need("prepare_state".equals(string(response,"operation"))
                &&"APP_READY".equals(string(response,"profile_permission_preparation_state"))
                &&"FRAMEWORK_OPERATION_FAILED".equals(string(terminal,"reason")),"PREPARATION_PHASE");
        yes(response,"profile_permission_preparing");
        need(terminal.getJSONObject("profile_permission_first_read_mismatch").length()==0
                &&terminal.getJSONObject("profile_first_root_refusal").length()==0,"NO_OTHER_RECORDED_REFUSAL");
        JSONObject failed=terminal.getJSONObject("profile_last_leaf_validation");
        keys(failed,"schema","observed_elapsed_ms","phase","valid","refusal_code","launch_cookie_present","retained_task_id",
                "actual_task_token_equal_to_retained","retained_task_identity_matches","complete_global_leaf_matches","checks",
                "observed_task_id","observed_parent_id","observed_display_id","observed_user_id","observed_full_uid",
                "observed_top_activity_info_uid","serialized_token_is_authority");
        long root=number(failed,"observed_parent_id"),leaf=number(failed,"retained_task_id"),observed=number(failed,"observed_elapsed_ms");
        need(root>0&&root<=Integer.MAX_VALUE&&leaf>0&&leaf<=Integer.MAX_VALUE&&root!=leaf
                &&number(failed,"observed_task_id")==leaf&&number(failed,"observed_display_id")==display
                &&number(failed,"observed_user_id")==target.profile.userId&&number(failed,"observed_full_uid")==target.fullUid
                &&number(failed,"observed_top_activity_info_uid")==-1&&created<=observed&&observed<expires&&observed<=started
                &&"hepta.profile-leaf-validation.v1".equals(string(failed,"schema"))&&"retained_leaf".equals(string(failed,"phase"))
                &&"PROFILE_NEW_LEAF_NOT_PROVEN".equals(string(failed,"refusal_code")),"RETAINED_IDENTITY");
        yes(failed,"launch_cookie_present","actual_task_token_equal_to_retained","retained_task_identity_matches","complete_global_leaf_matches");
        no(failed,"valid","serialized_token_is_authority");
        JSONObject checks=failed.getJSONObject("checks");
        String[] ownerChecks={"dispatch_marked","task_info_present","task_id_positive","task_id_differs_from_root","task_id_absent_before_launch",
                "actual_task_token_present","actual_task_token_differs_from_root","display_matches","user_matches","parent_matches","full_uid_matches",
                "first_claim_launch_cookie","intent_package_matches","real_package_matches","orig_package_matches"};
        String[] allChecks=new String[ownerChecks.length+3];System.arraycopy(ownerChecks,0,allChecks,0,ownerChecks.length);
        allChecks[ownerChecks.length]="top_activity_info_uid_matches";allChecks[ownerChecks.length+1]="base_package_matches";allChecks[ownerChecks.length+2]="top_package_matches";
        keys(checks,allChecks);yes(checks,ownerChecks);no(checks,"top_activity_info_uid_matches","base_package_matches","top_package_matches");

        JSONObject operation=terminal.getJSONObject("operation_failure_diagnostics"),failure=operation.getJSONObject("first_failure");
        keys(operation,"schema","first_failure","first_failure_source_locations","diagnostics_grant_authority",
                "provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        keys(failure,"phase","observed_elapsed_ms","operation","request_id","code","exception_class","cause_class",
                "cause_classes","cause_chain_cycle","cause_chain_truncated","category");
        need("hepta.broker-operation-first-failure.v1".equals(string(operation,"schema"))
                &&"PREPARE_STATE_PHYSICAL_FENCE".equals(string(failure,"phase"))&&"prepare_state".equals(string(failure,"operation"))
                &&string(response,"request_id").equals(string(failure,"request_id"))
                &&"FRAMEWORK_OPERATION_FAILED".equals(string(failure,"code"))&&ARGUMENT.equals(string(failure,"exception_class"))
                &&ARGUMENT.equals(string(failure,"cause_class"))&&"FRAMEWORK_ARGUMENT_REJECTED".equals(string(failure,"category")),"FIRST_FAILURE");
        JSONArray causes=failure.getJSONArray("cause_classes");need(causes.length()==1&&ARGUMENT.equals(causes.get(0)),"CAUSE_CHAIN");
        no(failure,"cause_chain_cycle","cause_chain_truncated");
        no(operation,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        requireSourceLocations(operation.getJSONObject("first_failure_source_locations"));

        JSONObject cleanup=terminal.getJSONObject("profile_cleanup_diagnostics"),retire=cleanup.getJSONObject("first_failure");
        keys(cleanup,"schema","first_failure","diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        keys(retire,"phase","code","observed_elapsed_ms","cleanup_started_elapsed_ms","task_reads_deadline_elapsed_ms");
        need("hepta.profile-cleanup-diagnostics.v1".equals(string(cleanup,"schema"))&&"TASK_RETIRE".equals(string(retire,"phase"))
                &&"PROFILE_NEW_LEAF_NOT_PROVEN".equals(string(retire,"code")),"RETIREMENT_FAILURE");
        no(cleanup,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        JSONObject custody=terminal.getJSONObject("profile_cleanup");
        // Reuse the existing exact diagnostic vocabulary first; it conveys no
        // authority. This new kind additionally requires its recorded return.
        PublicProfileBusinessAbsenceRecovery.Request.returnedCleanupFieldView(custody);
        JSONObject read=custody.getJSONObject("returned_leaf_retirement_read");
        long began=number(read,"started_elapsed_ms"),entered=number(read,"leaf_effect_entered_elapsed_ms"),returned=number(read,"leaf_effect_returned_elapsed_ms");
        long sample=number(read,"last_sample_started_elapsed_ms"),deadline=number(retire,"task_reads_deadline_elapsed_ms");
        yes(read,"leaf_call_return_observed");
        need("retirement_census_started".equals(string(read,"last_stage"))&&number(read,"discarded_sample_count")==0
                &&read.get("last_discarded_reason")==JSONObject.NULL&&"PROFILE_POLICY_REFUSAL".equals(string(read,"failure_code"))
                &&"org.trillionnium.hepta.background.ProfileTaskPolicy$Refusal".equals(string(read,"failure_exception_class")),"RETURNED_READ_KIND");
        need(created<=number(failure,"observed_elapsed_ms")
                &&number(failure,"observed_elapsed_ms")<=number(retire,"cleanup_started_elapsed_ms")
                &&number(retire,"cleanup_started_elapsed_ms")<=began&&began<=entered&&entered<=returned&&returned<=sample
                &&sample<=observed&&observed<=number(retire,"observed_elapsed_ms")&&number(retire,"observed_elapsed_ms")<deadline
                &&deadline-number(retire,"cleanup_started_elapsed_ms")==1400&&number(read,"original_deadline_elapsed_ms")==deadline
                &&deadline<=expires&&expires<started,"FAILURE_ORDER");
        JSONObject detach=terminal.getJSONObject("public_surface_detach");
        requireSurfaceRetirement(detach,number(failure,"observed_elapsed_ms"),number(retire,"cleanup_started_elapsed_ms"),observed);
        JSONObject history=custody.getJSONObject("public_foreign_recent_history");
        need("hepta.public-profile-history-custody.v2".equals(string(history,"schema"))
                &&history.get("history_refusal_reason")==JSONObject.NULL,"HISTORY_KIND");
        yes(history,"foreign_dormant_history_preserved","nonphysical_history_preserved");no(history,"history_refusal_latched","physical_history_frozen");
        need(ProfileIdentity.hash(string(history,"protected_history_sha256"))
                &&same(history.get("protected_history_sha256"),history.get("current_protected_history_sha256")),"HISTORY_PRESERVED");
        // The same immutable origin is used by a later live-only Request. That
        // Request cannot complete until RetainedLiveRecovery has separately
        // authenticated the original claim, server reply and before-effect archive.
        JSONObject evidence=new JSONObject().put("schema",SCHEMA).put("generation",generation).put("target_sha256",target.sha256)
                .put("root_task_id",root).put("leaf_task_id",leaf).put("display_id",display)
                .put("retirement_observed_elapsed_ms",observed).put("leaf_call_entered_elapsed_ms",entered).put("leaf_call_returned_elapsed_ms",returned)
                .put("failed_leaf_validation_sha256",ProfileIdentity.sha(canonical(failed)))
                .put("operation_failure_sha256",ProfileIdentity.sha(canonical(operation)))
                .put("cleanup_failure_sha256",ProfileIdentity.sha(canonical(cleanup)))
                .put("returned_leaf_read_sha256",ProfileIdentity.sha(canonical(read)))
                .put("surface_retirement_sha256",ProfileIdentity.sha(canonical(detach)))
                .put("historical_leaf_remove_call_return_recorded",true).put("historical_leaf_removal_verified",false)
                .put("historical_leaf_validation_valid",false).put("historical_binder_comparison_recorded",true)
                .put("serialized_identity_grants_mutation_authority",false).put("current_absence_verified",false)
                .put("allows_input_or_model_resumption",false);
        return new RetainedPreparationReturnedLeafOrigin(root,leaf,failed,evidence);
    }
    private static void requireSourceLocations(JSONObject source)throws Exception{
        keys(source,"schema","frames","frame_limit","scan_limit_per_exception","frame_limit_reached","scan_truncated",
                "source_frame_read_failed","compiled_source_methods_only","raw_stack_recorded","exception_messages_recorded",
                "file_paths_recorded","grants_authority");
        need("hepta.broker-operation-source-locations.v1".equals(string(source,"schema"))
                &&number(source,"frame_limit")==4&&number(source,"scan_limit_per_exception")==32,"SOURCE_LOCATION_KIND");
        yes(source,"frame_limit_reached","compiled_source_methods_only");
        no(source,"scan_truncated","source_frame_read_failed","raw_stack_recorded","exception_messages_recorded","file_paths_recorded","grants_authority");
        String[] classes={"PublicOwnGroupPhysicalFence","PublicOwnGroupPhysicalFence","PublicOwnGroupPhysicalFence$OwnedPair","PublicOwnGroupPhysicalFence$OwnedPair"};
        String[] methods={"need","access$000","<init>","<init>"};
        JSONArray frames=source.getJSONArray("frames");need(frames.length()==classes.length,"SOURCE_LOCATION_COUNT");
        for(int i=0;i<classes.length;i++){
            JSONObject row=frames.getJSONObject(i);keys(row,"class","method","line","exception_role");
            need(("org.trillionnium.hepta.background."+classes[i]).equals(string(row,"class"))
                    &&methods[i].equals(string(row,"method"))&&number(row,"line")>0&&number(row,"line")<=Integer.MAX_VALUE
                    &&"first_exception".equals(string(row,"exception_role")),"SOURCE_LOCATION_IDENTITY");
        }
    }
    private static void requireSurfaceRetirement(JSONObject detach,long operationFailed,long cleanupStarted,long leafObserved)throws Exception{
        keys(detach,"schema","admission_irrevocably_retired","state","worker_claimed","late_create_worker_claimed",
                "identity_read_completed","adapter_entered","identity_source","api_attempted","api_returned","began_elapsed_ms",
                "ended_elapsed_ms","worker_finished","deadline_exceeded","failure_type","surface_stopped_verified",
                "provides_task_or_display_cleanup_proof","allows_input_or_model_resumption","shutdown_depends_on_fresh_display_binder_query");
        need("hepta.public-own-group.surface-retirement.v1".equals(string(detach,"schema"))
                &&"API_RETURNED_UNVERIFIED".equals(string(detach,"state"))&&"FROZEN_FRAMEWORK_IDENTITY".equals(string(detach,"identity_source"))
                &&"".equals(detach.get("failure_type"))&&operationFailed<=number(detach,"began_elapsed_ms")
                &&number(detach,"began_elapsed_ms")<=cleanupStarted&&number(detach,"began_elapsed_ms")<=number(detach,"ended_elapsed_ms")
                &&number(detach,"ended_elapsed_ms")<=leafObserved,"SURFACE_RETIREMENT_ORDER");
        yes(detach,"admission_irrevocably_retired","worker_claimed","identity_read_completed","adapter_entered","api_attempted","api_returned","worker_finished");
        no(detach,"late_create_worker_claimed","deadline_exceeded","surface_stopped_verified","provides_task_or_display_cleanup_proof",
                "allows_input_or_model_resumption","shutdown_depends_on_fresh_display_binder_query");
    }
    void requireBound(JSONObject failed,long root,long leaf)throws Exception{
        need(this.root==root&&this.leaf==leaf&&leafText.equals(canonical(failed)),"ORIGINAL_LEAF_JOIN");
    }
    JSONObject evidence()throws Exception{return new JSONObject(text);}
    private static String canonical(Object value)throws Exception{return PublicProfileBusinessAbsenceRecovery.canonical(value);}
    private static boolean same(Object a,Object b)throws Exception{return PublicProfileBusinessAbsenceRecovery.same(a,b);}
    private static void keys(JSONObject o,String... names)throws Exception{PublicProfileBusinessAbsenceRecovery.keys(o,names);}
    private static String string(JSONObject o,String k)throws Exception{return PublicProfileBusinessAbsenceRecovery.string(o,k);}
    private static long number(JSONObject o,String k)throws Exception{return PublicProfileBusinessAbsenceRecovery.number(o,k);}
    private static void yes(JSONObject o,String... names)throws Exception{for(String k:names)need(Boolean.TRUE.equals(o.get(k)),"EXPECTED_TRUE_"+k);}
    private static void no(JSONObject o,String... names)throws Exception{for(String k:names)need(Boolean.FALSE.equals(o.get(k)),"EXPECTED_FALSE_"+k);}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException("PREPARATION_RETURNED_LEAF_"+why);}
}
