package org.trillionnium.hepta.background;

import org.json.JSONArray;
import org.json.JSONObject;

/** A preserved preparation permission-exit failure, not a task/display capability.
 * A serialized failed TaskInfo is never promoted into a valid leaf proof.
 * Only the retired broker can use its original Binder objects; this type
 * merely lets the common recovery contract examine the preserved failure.
 */
final class RetainedPreparationPermissionExitOrigin {
    static final String SCHEMA="hepta.retained-preparation-permission-exit-origin.v1";
    static final String PROOF_SCHEMA="hepta.public-profile-pre-native-permission-exit-absence.v1";
    static final String SOURCE="fresh_public_profile_absence_after_retained_preparation_permission_exit";
    private static final String PERMISSION="com.android.permissioncontroller/com.android.permissioncontroller.permission.ui.GrantPermissionsActivity";
    private static final String READ_CHANGED="org.trillionnium.hepta.background.ProfilePermissionTransient$ReadChanged";
    private final long root,leaf;
    private final String leafText,text;

    private RetainedPreparationPermissionExitOrigin(long root,long leaf,JSONObject failed,JSONObject evidence)throws Exception{
        this.root=root;this.leaf=leaf;leafText=canonical(failed);text=canonical(evidence);
    }
    /** Called only by the pre-native branch of the complete immutable Request.
     * Every pre-existing task/result/clock/owner/history check still follows.
     * There is no caller-provided mode bit and no catch-and-accept fallback.
     */
    static RetainedPreparationPermissionExitOrigin bind(JSONObject terminal,JSONObject response,boolean liveOnly,
            ProfileTarget target,String generation,int display,long created,long expires,long started)throws Exception{
        need(target!=null&&target.profile.userId==10,"MODE");
        for(String key:new String[]{"profile_last_leaf_validation","profile_permission_first_read_mismatch",
                "profile_cleanup_diagnostics","operation_failure_diagnostics"})
            need(same(terminal.get(key),response.get(key)),"ORIGINAL_DIAGNOSTICS_CHANGED");
        need("prepare_state".equals(string(response,"operation"))
                &&"APP_READY".equals(string(response,"profile_permission_preparation_state"))
                &&Boolean.TRUE.equals(response.get("profile_permission_preparing")),"PREPARATION_PHASE");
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
        yes(failed,"actual_task_token_equal_to_retained","retained_task_identity_matches","complete_global_leaf_matches");
        no(failed,"valid","launch_cookie_present","serialized_token_is_authority");
        JSONObject checks=failed.getJSONObject("checks");
        String[] ownerChecks={"dispatch_marked","task_info_present","task_id_positive","task_id_differs_from_root","task_id_absent_before_launch",
                "actual_task_token_present","actual_task_token_differs_from_root","display_matches","user_matches","parent_matches","full_uid_matches",
                "first_claim_launch_cookie","intent_package_matches","real_package_matches","orig_package_matches"};
        String[] allChecks=new String[ownerChecks.length+3];System.arraycopy(ownerChecks,0,allChecks,0,ownerChecks.length);
        allChecks[ownerChecks.length]="top_activity_info_uid_matches";allChecks[ownerChecks.length+1]="base_package_matches";allChecks[ownerChecks.length+2]="top_package_matches";
        keys(checks,allChecks);yes(checks,ownerChecks);no(checks,"top_activity_info_uid_matches","base_package_matches","top_package_matches");

        JSONObject mismatch=terminal.getJSONObject("profile_permission_first_read_mismatch");
        keys(mismatch,"schema","phase","observed_elapsed_ms","root_count","leaf_count","root","leaf","serialized_evidence_is_authority","allows_input_or_model_resumption");
        long changed=number(mismatch,"observed_elapsed_ms");
        need("hepta.profile-permission-read-mismatch.v1".equals(string(mismatch,"schema"))&&"before_activity_dump".equals(string(mismatch,"phase"))
                &&number(mismatch,"root_count")==1&&number(mismatch,"leaf_count")==1&&created<=changed&&changed<=observed,"PERMISSION_PAIR_PHASE");
        no(mismatch,"serialized_evidence_is_authority","allows_input_or_model_resumption");
        JSONObject rootPair=mismatch.getJSONObject("root"),leafPair=mismatch.getJSONObject("leaf");
        requirePair(rootPair,true,target,root,leaf,display);requirePair(leafPair,false,target,root,leaf,display);
        JSONObject rb=rootPair.getJSONObject("before"),ra=rootPair.getJSONObject("after"),lb=leafPair.getJSONObject("before"),la=leafPair.getJSONObject("after");
        need(number(rb,"top_activity_info_uid")==number(lb,"top_activity_info_uid")
                &&same(rb.get("base"),lb.get("base"))&&same(ra.get("base"),la.get("base"))
                &&same(ra.get("top"),la.get("top"))&&same(ra.get("top"),ra.get("base"))
                &&same(la.get("top"),la.get("base")),"PERMISSION_PAIR_JOIN");

        JSONObject operation=terminal.getJSONObject("operation_failure_diagnostics"),failure=operation.getJSONObject("first_failure");
        keys(operation,"schema","first_failure","first_failure_source_locations","diagnostics_grant_authority",
                "provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        keys(failure,"phase","observed_elapsed_ms","operation","request_id","code","exception_class","cause_class",
                "cause_classes","cause_chain_cycle","cause_chain_truncated","category");
        need("hepta.broker-operation-first-failure.v1".equals(string(operation,"schema"))
                &&"PREPARE_STATE_PHYSICAL_FENCE".equals(string(failure,"phase"))&&"prepare_state".equals(string(failure,"operation"))
                &&string(response,"request_id").equals(string(failure,"request_id"))
                &&"FRAMEWORK_OPERATION_FAILED".equals(string(failure,"code"))&&READ_CHANGED.equals(string(failure,"exception_class"))
                &&READ_CHANGED.equals(string(failure,"cause_class"))&&"FRAMEWORK_CHECKED_FAILURE".equals(string(failure,"category")),"FIRST_FAILURE");
        JSONArray causes=failure.getJSONArray("cause_classes");need(causes.length()==1&&READ_CHANGED.equals(causes.get(0)),"CAUSE_CHAIN");
        no(failure,"cause_chain_cycle","cause_chain_truncated");
        no(operation,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        requireSourceLocations(operation.getJSONObject("first_failure_source_locations"));
        JSONObject cleanup=terminal.getJSONObject("profile_cleanup_diagnostics"),retire=cleanup.getJSONObject("first_failure");
        keys(cleanup,"schema","first_failure","diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        keys(retire,"phase","code","observed_elapsed_ms","cleanup_started_elapsed_ms","task_reads_deadline_elapsed_ms");
        need("hepta.profile-cleanup-diagnostics.v1".equals(string(cleanup,"schema"))&&"TASK_RETIRE".equals(string(retire,"phase"))
                &&"PROFILE_NEW_LEAF_NOT_PROVEN".equals(string(retire,"code"))
                // The reader records its mismatch before the catch records the failure.
                &&changed<=number(failure,"observed_elapsed_ms")
                &&number(failure,"observed_elapsed_ms")<=number(retire,"cleanup_started_elapsed_ms")
                &&number(retire,"cleanup_started_elapsed_ms")<=observed&&observed<=number(retire,"observed_elapsed_ms")
                &&number(retire,"observed_elapsed_ms")<number(retire,"task_reads_deadline_elapsed_ms")
                &&number(retire,"task_reads_deadline_elapsed_ms")-number(retire,"cleanup_started_elapsed_ms")==1400
                &&number(retire,"task_reads_deadline_elapsed_ms")<=expires&&expires<started,"FAILURE_ORDER");
        no(cleanup,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        JSONObject detach=terminal.getJSONObject("public_surface_detach");
        need(same(detach,response.getJSONObject("public_surface_detach")),"SURFACE_CAPTURE_CHANGED");
        requireSurfaceRetirement(detach,number(failure,"observed_elapsed_ms"),number(retire,"cleanup_started_elapsed_ms"),observed);
        JSONObject history=terminal.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history");
        // This selects a historical kind only. The complete Request still verifies
        // all v3 preserved target records in requirePreservedHistoricalHistory.
        String historySchema=string(history,"schema");
        need(("hepta.public-profile-history-custody.v2".equals(historySchema)
                ||"hepta.public-profile-history-custody.v3".equals(historySchema))
                &&history.get("history_refusal_reason")==JSONObject.NULL,"HISTORY_KIND");
        // A live-only Request cannot escape its constructor before the existing
        // RetainedLiveRecovery.bind has authenticated the claim, prior full
        // Request, reply and private Scope. This origin itself remains data only.
        need(!liveOnly||"hepta.public-profile-history-custody.v3".equals(historySchema),"LIVE_HISTORY_KIND");
        yes(history,"foreign_dormant_history_preserved","nonphysical_history_preserved");no(history,"history_refusal_latched","physical_history_frozen");
        need(ProfileIdentity.hash(string(history,"protected_history_sha256"))
                &&same(history.get("protected_history_sha256"),history.get("current_protected_history_sha256")),"HISTORY_PRESERVED");
        JSONObject evidence=new JSONObject().put("schema",SCHEMA).put("generation",generation).put("target_sha256",target.sha256)
                .put("root_task_id",root).put("leaf_task_id",leaf).put("display_id",display)
                .put("permission_pair_observed_elapsed_ms",changed).put("retirement_observed_elapsed_ms",observed)
                .put("failed_leaf_validation_sha256",ProfileIdentity.sha(canonical(failed)))
                .put("permission_pair_change_sha256",ProfileIdentity.sha(canonical(mismatch)))
                .put("operation_failure_sha256",ProfileIdentity.sha(canonical(operation)))
                .put("cleanup_failure_sha256",ProfileIdentity.sha(canonical(cleanup)))
                .put("surface_retirement_sha256",ProfileIdentity.sha(canonical(detach)))
                .put("historical_leaf_remove_api_return_verified",false)
                .put("historical_leaf_validation_valid",false).put("historical_binder_comparison_recorded",true)
                .put("serialized_identity_grants_mutation_authority",false).put("current_absence_verified",false)
                .put("allows_input_or_model_resumption",false);
        return new RetainedPreparationPermissionExitOrigin(root,leaf,failed,evidence);
    }
    /** Recorded source locations narrow the historical kind; they are never
     * evidence that a Binder operation returned or that resources are absent. */
    private static void requireSourceLocations(JSONObject source)throws Exception{
        keys(source,"schema","frames","frame_limit","scan_limit_per_exception","frame_limit_reached","scan_truncated",
                "source_frame_read_failed","compiled_source_methods_only","raw_stack_recorded","exception_messages_recorded",
                "file_paths_recorded","grants_authority");
        need("hepta.broker-operation-source-locations.v1".equals(string(source,"schema"))
                &&number(source,"frame_limit")==4&&number(source,"scan_limit_per_exception")==32,"SOURCE_LOCATION_KIND");
        yes(source,"frame_limit_reached","compiled_source_methods_only");
        no(source,"scan_truncated","source_frame_read_failed","raw_stack_recorded","exception_messages_recorded","file_paths_recorded","grants_authority");
        String[] classes={"ProfilePermissionTransient","ProfileTaskPlatform","ProfileTaskPlatform","ProfileOwnedTask"};
        String[] methods={"requireSameRead","requireSamePermissionPair","permissionTransient","permissionForOwnedPair"};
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
                &&"API_RETURNED_UNVERIFIED".equals(string(detach,"state"))
                &&"FROZEN_FRAMEWORK_IDENTITY".equals(string(detach,"identity_source"))
                // beginCleanup requests surface retirement before recording cleanupAt.
                // The surface worker then runs independently of task retirement.
                &&"".equals(detach.get("failure_type"))&&operationFailed<=number(detach,"began_elapsed_ms")
                &&number(detach,"began_elapsed_ms")<=cleanupStarted
                &&number(detach,"began_elapsed_ms")<=number(detach,"ended_elapsed_ms")
                &&number(detach,"ended_elapsed_ms")<=leafObserved,"SURFACE_RETIREMENT_ORDER");
        yes(detach,"admission_irrevocably_retired","worker_claimed","identity_read_completed","adapter_entered",
                "api_attempted","api_returned","worker_finished");
        no(detach,"late_create_worker_claimed","deadline_exceeded","surface_stopped_verified",
                "provides_task_or_display_cleanup_proof","allows_input_or_model_resumption","shutdown_depends_on_fresh_display_binder_query");
    }
    private static void requirePair(JSONObject pair,boolean rootRow,ProfileTarget target,long root,long leaf,int display)throws Exception{
        keys(pair,"before","after","equal_fields","complete_identity_equal","complete_taskinfo_equal");
        yes(pair,"complete_identity_equal");no(pair,"complete_taskinfo_equal");
        JSONObject before=pair.getJSONObject("before"),after=pair.getJSONObject("after"),equal=pair.getJSONObject("equal_fields");
        String[] stable={"task_id","display_id","user_id","parent_task_id","full_uid","running","visible","actual_binder","actual_cookies","intent","base","real","orig"};
        String[] names={"task_id","display_id","user_id","parent_task_id","full_uid","top_activity_info_uid","activity_count","running","visible",
                "actual_binder","actual_cookies","intent","base","top","real","orig"};
        keys(equal,names);yes(equal,stable);no(equal,"top_activity_info_uid","activity_count","top");
        for(JSONObject row:new JSONObject[]{before,after}){
            keys(row,"task_id","display_id","user_id","parent_task_id","full_uid","top_activity_info_uid","activity_count","running","visible",
                    "actual_binder_present","cookie_count","intent","base","top","real","orig");
            need(number(row,"task_id")== (rootRow?root:leaf)&&number(row,"display_id")==display
                    &&number(row,"user_id")== (rootRow?0:target.profile.userId)&&number(row,"parent_task_id")== (rootRow?-1:root)
                    &&number(row,"full_uid")== (rootRow?0:target.fullUid)&&number(row,"cookie_count")== (rootRow?2:1),"PAIR_OWNER");
            yes(row,"running","visible","actual_binder_present");
            need(inPackage(row.get("base"),target)&&row.get("orig")==JSONObject.NULL,"PAIR_BASE");
            if(rootRow)need(row.get("intent")==JSONObject.NULL&&row.get("real")==JSONObject.NULL,"ROOT_COMPONENTS");
            else need(target.component.equals(string(row,"intent"))&&target.component.equals(string(row,"real")),"LEAF_COMPONENTS");
        }
        for(String key:new String[]{"task_id","display_id","user_id","parent_task_id","full_uid","running","visible","actual_binder_present","cookie_count","intent","base","real","orig"})
            need(same(before.get(key),after.get(key)),"PAIR_STABLE_FIELDS");
        long permissionUid=number(before,"top_activity_info_uid");
        need(PERMISSION.equals(string(before,"top"))&&permissionUid/100000==target.profile.userId
                &&permissionUid%100000>=10000&&permissionUid%100000<90000&&permissionUid!=target.fullUid
                &&number(before,"activity_count")==2&&number(after,"activity_count")==1
                &&number(after,"top_activity_info_uid")==target.fullUid&&inPackage(after.get("top"),target),"PAIR_PRESENTATION_CHANGE");
    }
    void requireBound(JSONObject failed,long root,long leaf)throws Exception{
        need(this.root==root&&this.leaf==leaf&&leafText.equals(canonical(failed)),"ORIGINAL_LEAF_JOIN");
    }
    JSONObject evidence()throws Exception{return new JSONObject(text);}
    private static boolean inPackage(Object value,ProfileTarget target){
        return value instanceof String&&((String)value).startsWith(target.packageName+"/")
                &&((String)value).substring(target.packageName.length()+1).matches("[A-Za-z_$][A-Za-z0-9_.$]*");
    }
    private static String canonical(Object value)throws Exception{return PublicProfileBusinessAbsenceRecovery.canonical(value);}
    private static boolean same(Object a,Object b)throws Exception{return PublicProfileBusinessAbsenceRecovery.same(a,b);}
    private static void keys(JSONObject o,String... names)throws Exception{PublicProfileBusinessAbsenceRecovery.keys(o,names);}
    private static String string(JSONObject o,String k)throws Exception{return PublicProfileBusinessAbsenceRecovery.string(o,k);}
    private static long number(JSONObject o,String k)throws Exception{return PublicProfileBusinessAbsenceRecovery.number(o,k);}
    private static void yes(JSONObject o,String... names)throws Exception{for(String k:names)need(Boolean.TRUE.equals(o.get(k)),"EXPECTED_TRUE_"+k);}
    private static void no(JSONObject o,String... names)throws Exception{for(String k:names)need(Boolean.FALSE.equals(o.get(k)),"EXPECTED_FALSE_"+k);}
    private static void need(boolean value,String reason)throws Exception{PublicProfileBusinessAbsenceRecovery.need(value,"PREPARATION_PERMISSION_EXIT_"+reason);}
}
