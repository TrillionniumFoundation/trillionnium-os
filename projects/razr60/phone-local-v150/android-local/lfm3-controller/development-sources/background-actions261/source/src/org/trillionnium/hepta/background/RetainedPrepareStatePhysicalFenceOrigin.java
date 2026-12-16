package org.trillionnium.hepta.background;

import org.json.JSONArray;
import org.json.JSONObject;

/** A closed historical source for a missing prepare_state failure reply.
 * The original successful prepare, permission-only retained leaf, physical
 * rejection, and late monitor retirement are all preserved, never repaired.
 * This class cannot remove a task, accept absence, or resume an agent. */
final class RetainedPrepareStatePhysicalFenceOrigin {
    static final String SCHEMA="hepta.retained-prepare-state-physical-fence-origin.v1";
    static final String PROOF_SCHEMA="hepta.public-profile-retained-prepare-state-physical-fence-absence.v1";
    static final String SOURCE="fresh_public_profile_absence_after_retained_prepare_state_physical_fence_without_reply";
    static final String REPLY_PROOF_SCHEMA="hepta.public-profile-retained-prepare-state-physical-fence-reply-absence.v1";
    static final String REPLY_SOURCE="fresh_public_profile_absence_after_retained_prepare_state_physical_fence_reply";
    private static final String PERMISSION="com.android.permissioncontroller/com.android.permissioncontroller.permission.ui.GrantPermissionsActivity";
    private final long root,leaf;
    private final String leafText,text;
    private final boolean replyMissing;
    private RetainedPrepareStatePhysicalFenceOrigin(long root,long leaf,JSONObject retained,JSONObject evidence,boolean replyMissing)throws Exception{
        this.root=root;this.leaf=leaf;leafText=canonical(retained);text=canonical(evidence);this.replyMissing=replyMissing;
    }
    /** Classification is internal to the full immutable Request. All common
     * owner, manifest, response, clock, history and current absence checks remain. */
    static RetainedPrepareStatePhysicalFenceOrigin bind(JSONObject terminal,JSONObject first,JSONObject result,
            boolean liveOnly,ProfileTarget target,String generation,int display,long created,long expires,long started)throws Exception{
        return bind(terminal,first,result,true,liveOnly,target,generation,display,created,expires,started);
    }
    static RetainedPrepareStatePhysicalFenceOrigin delivered(JSONObject terminal,JSONObject response,JSONObject result,
            boolean liveOnly,ProfileTarget target,String generation,int display,long created,long expires,long started)throws Exception{
        return bind(terminal,response,result,false,liveOnly,target,generation,display,created,expires,started);
    }
    private static RetainedPrepareStatePhysicalFenceOrigin bind(JSONObject terminal,JSONObject first,JSONObject result,
            boolean replyMissing,boolean liveOnly,ProfileTarget target,String generation,int display,long created,long expires,long started)throws Exception{
        need(!liveOnly&&target!=null&&target.profile.userId==10&&"ctrip.android.view".equals(target.packageName),"MODE");
        keys(terminal,"schema","generation","state","display_id","reason","release_confirmed","boot_count_read_retirement_failure",
                "owned_single_task","profile_cleanup","profile_cleanup_diagnostics","profile_last_leaf_validation","profile_first_root_refusal",
                "profile_permission_first_read_mismatch","profile_custody_retained","display_scope_sha256","public_scope_admission_retired",
                "public_surface_detach","public_screen_lease","public_policy_diagnostics","operation_failure_diagnostics");
        need("FRAMEWORK_OPERATION_FAILED".equals(string(terminal,"reason")),"KIND");
        need(terminal.getJSONObject("profile_first_root_refusal").length()==0,"NO_UNRELATED_ROOT_REFUSAL");
        if(replyMissing)need("prepare".equals(string(first,"operation"))
                &&"APP_READY".equals(string(first,"profile_permission_preparation_state")),"MISSING_REPLY_PRIOR_PREPARE");
        else{
            // This is the actually retained failure reply, not a reconstructed
            // successful prepare. The common Request separately binds the prior
            // original app-display readback, journal and initial scope record.
            String preparation=string(first,"profile_permission_preparation_state");
            need("prepare_state".equals(string(first,"operation"))&&"CLEANUP_UNKNOWN".equals(string(first,"state"))
                    &&("APP_READY".equals(preparation)||"PERMISSION_PENDING".equals(preparation))
                    &&"FRAMEWORK_OPERATION_FAILED".equals(string(first,"error"))
                    &&string(terminal,"reason").equals(string(first,"terminal_reason")),"DELIVERED_REPLY_KIND");
            no(first,"ok","dispatched","profile_cleanup_known","profile_current_identity_verified");
            yes(first,"profile_custody_retained","public_scope_admission_retired","public_scope_closing","profile_permission_preparing");
            for(String key:new String[]{"profile_cleanup","profile_cleanup_diagnostics","profile_last_leaf_validation","profile_first_root_refusal",
                    "profile_permission_first_read_mismatch","public_surface_detach","public_policy_diagnostics","operation_failure_diagnostics"})
                need(same(first.get(key),terminal.get(key)),"DELIVERED_REPLY_ORIGINAL_DIAGNOSTICS");
        }
        JSONObject operation=terminal.getJSONObject("operation_failure_diagnostics"),failure=operation.getJSONObject("first_failure");
        requireOperation(operation,first,replyMissing);
        JSONObject retained=terminal.getJSONObject("profile_last_leaf_validation"),previous=first.getJSONObject("profile_last_leaf_validation");
        keys(retained,"schema","observed_elapsed_ms","phase","valid","refusal_code","launch_cookie_present","retained_task_id",
                "actual_task_token_equal_to_retained","retained_task_identity_matches","complete_global_leaf_matches","checks",
                "observed_task_id","observed_parent_id","observed_display_id","observed_user_id","observed_full_uid",
                "observed_top_activity_info_uid","serialized_token_is_authority","permission_transient_verified",
                "business_observation_allowed","permission_input_allowed","retirement_only");
        long root=number(retained,"observed_parent_id"),leaf=number(retained,"retained_task_id"),observed=number(retained,"observed_elapsed_ms");
        long permissionUid=number(retained,"observed_top_activity_info_uid");
        need(root>0&&root<=Integer.MAX_VALUE&&leaf>0&&leaf<=Integer.MAX_VALUE&&root!=leaf
                &&number(retained,"observed_task_id")==leaf&&number(retained,"observed_display_id")==display
                &&number(retained,"observed_user_id")==target.profile.userId&&number(retained,"observed_full_uid")==target.fullUid
                &&permissionUid==(long)target.profile.userId*100000+10335
                &&permissionUid!=target.fullUid&&created<=observed&&observed<=number(failure,"observed_elapsed_ms")
                &&"hepta.profile-leaf-validation.v1".equals(string(retained,"schema"))&&"retained_leaf".equals(string(retained,"phase"))
                &&retained.get("refusal_code")==JSONObject.NULL,"PERMISSION_ONLY_LEAF");
        yes(retained,"valid","launch_cookie_present","actual_task_token_equal_to_retained","retained_task_identity_matches",
                "complete_global_leaf_matches","permission_transient_verified","retirement_only");
        no(retained,"serialized_token_is_authority","business_observation_allowed","permission_input_allowed");
        String[] varying={"observed_elapsed_ms","observed_top_activity_info_uid","checks","permission_transient_verified",
                "business_observation_allowed","permission_input_allowed","retirement_only"};
        if(replyMissing)need(created<=number(previous,"observed_elapsed_ms")&&number(previous,"observed_elapsed_ms")<=observed
                &&same(without(previous,varying),without(retained,varying)),"RETAINED_OWNER_CHANGED");
        JSONObject checks=retained.getJSONObject("checks"),oldChecks=previous.getJSONObject("checks");
        String[] good={"dispatch_marked","task_info_present","task_id_positive","task_id_differs_from_root","task_id_absent_before_launch",
                "actual_task_token_present","actual_task_token_differs_from_root","display_matches","user_matches","parent_matches","full_uid_matches",
                "first_claim_launch_cookie","intent_package_matches","base_package_matches","real_package_matches","orig_package_matches"};
        String[] all=new String[good.length+2];System.arraycopy(good,0,all,0,good.length);
        all[good.length]="top_activity_info_uid_matches";all[good.length+1]="top_package_matches";
        keys(checks,all);yes(checks,good);no(checks,"top_activity_info_uid_matches","top_package_matches");
        if(replyMissing){keys(oldChecks,all);yes(oldChecks,all);}

        JSONObject mismatch=terminal.getJSONObject("profile_permission_first_read_mismatch");
        keys(mismatch,"schema","phase","observed_elapsed_ms","root_count","leaf_count","root","leaf","serialized_evidence_is_authority","allows_input_or_model_resumption");
        no(mismatch,"serialized_evidence_is_authority","allows_input_or_model_resumption");
        need("hepta.profile-permission-read-mismatch.v1".equals(string(mismatch,"schema"))&&"before_activity_dump".equals(string(mismatch,"phase"))
                &&number(mismatch,"root_count")==1&&number(mismatch,"leaf_count")==1,"PAIR_KIND");
        JSONObject rootPair=mismatch.getJSONObject("root"),leafPair=mismatch.getJSONObject("leaf");
        requirePair(rootPair,true,target,root,leaf,display);requirePair(leafPair,false,target,root,leaf,display);
        JSONObject rb=rootPair.getJSONObject("before"),ra=rootPair.getJSONObject("after"),lb=leafPair.getJSONObject("before"),la=leafPair.getJSONObject("after");
        need(number(rb,"top_activity_info_uid")==permissionUid&&number(lb,"top_activity_info_uid")==permissionUid
                &&same(rb.get("base"),lb.get("base"))&&same(ra.get("base"),la.get("base"))
                &&same(ra.get("top"),la.get("top"))&&same(ra.get("top"),ra.get("base"))&&same(la.get("top"),la.get("base")),"PAIR_JOIN");
        JSONObject cleanupDiagnostic=terminal.getJSONObject("profile_cleanup_diagnostics"),cleanup=cleanupDiagnostic.getJSONObject("first_failure");
        keys(cleanupDiagnostic,"schema","first_failure","diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        keys(cleanup,"phase","code","observed_elapsed_ms","cleanup_started_elapsed_ms","task_reads_deadline_elapsed_ms");
        need("hepta.profile-cleanup-diagnostics.v1".equals(string(cleanupDiagnostic,"schema"))
                &&"TASK_RETIRE".equals(string(cleanup,"phase"))&&"FRAMEWORK_OPERATION_FAILED".equals(string(cleanup,"code")),"CLEANUP_KIND");
        no(cleanupDiagnostic,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption");
        long began=number(cleanup,"cleanup_started_elapsed_ms"),failed=number(failure,"observed_elapsed_ms"),ended=number(cleanup,"observed_elapsed_ms");
        long limit=number(cleanup,"task_reads_deadline_elapsed_ms");
        need(observed<=failed&&failed<=began&&began<=number(mismatch,"observed_elapsed_ms")
                &&number(mismatch,"observed_elapsed_ms")<=ended&&ended<limit&&limit-began==1400&&limit<=expires&&expires<started,"ORIGINAL_FAILURE_ORDER");
        requireRetirement(terminal.getJSONObject("public_surface_detach"),began,ended);
        requireMonitor(first.getJSONObject("public_policy_diagnostics"),terminal.getJSONObject("public_policy_diagnostics"),
                replyMissing,created,expires,failed,began,ended);
        JSONObject initial=result.getJSONObject("initial_failure");
        keys(initial,"schema","task_id","source","observed_elapsed_ms","steps","causes","cause_chain_truncated",
                "grants_action_authority","changes_cleanup_status");
        need("hepta.original-task-failure.v1".equals(string(initial,"schema"))
                &&string(result,"task_id").equals(string(initial,"task_id"))
                &&"controller_catch_before_cleanup".equals(string(initial,"source"))&&number(initial,"steps")==0
                &&number(initial,"observed_elapsed_ms")>=(replyMissing?failed:ended)
                &&number(initial,"observed_elapsed_ms")<=number(result,"terminal_decided_elapsed_ms"),"ORIGINAL_REPLY_FAILURE");
        no(initial,"cause_chain_truncated","grants_action_authority","changes_cleanup_status");
        JSONArray causes=initial.getJSONArray("causes");need(causes.length()==1,"ORIGINAL_REPLY_CAUSES");
        JSONObject cause=causes.getJSONObject(0);keys(cause,"class","message","stack");
        String deliveredMessage="后台服务拒绝：FRAMEWORK_OPERATION_FAILED";
        need((replyMissing?"java.io.EOFException":"java.io.IOException").equals(string(cause,"class"))
                &&(replyMissing?"后台响应提前结束".equals(string(cause,"message"))
                    :deliveredMessage.equals(string(cause,"message"))||string(cause,"message").startsWith(deliveredMessage+" ")),"ORIGINAL_REPLY_FAILURE_KIND");
        String[] frames=replyMissing?new String[]{"BackgroundSession.readResponseBytes","BackgroundSession.exchangeWithPeer","BackgroundSession.exchangeForSession",
                "BackgroundSession.permissionRpc","BackgroundSession.readPreparation","ProfilePermissionUiSession$Work.state"}
                :new String[]{"BackgroundSession.accept","BackgroundSession.permissionRpc","BackgroundSession.readPreparation","ProfilePermissionUiSession$Work.state"};
        JSONArray stack=cause.getJSONArray("stack");need(stack.length()==6,"ORIGINAL_REPLY_STACK_COUNT");
        for(int i=0;i<frames.length;i++){
            Object line=stack.get(i);String name=frames[i].startsWith("ProfilePermission")?"ProfilePermissionUiSession.java":"BackgroundSession.java";
            String prefix="org.trillionnium.hepta.local."+frames[i]+"("+name+":";
            need(line instanceof String&&((String)line).startsWith(prefix)
                    &&((String)line).substring(prefix.length()).matches("[1-9][0-9]{0,8}\\)"),"ORIGINAL_REPLY_STACK_BINDING");
        }
        for(int i=frames.length;i<stack.length();i++)need(stack.get(i) instanceof String,"ORIGINAL_REPLY_STACK_LITERAL");
        JSONObject evidence=new JSONObject().put("schema",SCHEMA).put("generation",generation).put("target_sha256",target.sha256)
                .put("root_task_id",root).put("leaf_task_id",leaf).put("display_id",display)
                .put("failure_reply_received",!replyMissing)
                .put("successful_prepare_request_id",replyMissing?first.get("request_id"):JSONObject.NULL)
                .put("failed_prepare_state_request_id",failure.get("request_id"))
                .put("failed_reply_sha256",replyMissing?JSONObject.NULL:ProfileIdentity.sha(canonical(first)))
                .put("original_failure_reason",terminal.get("reason")).put("permission_only_leaf_sha256",ProfileIdentity.sha(canonical(retained)))
                .put("permission_exit_pair_sha256",ProfileIdentity.sha(canonical(mismatch)))
                .put("operation_failure_sha256",ProfileIdentity.sha(canonical(operation)))
                .put("monitor_failure_sha256",ProfileIdentity.sha(canonical(terminal.getJSONObject("public_policy_diagnostics"))))
                .put("initial_failure_sha256",ProfileIdentity.sha(canonical(initial)))
                .put("historical_leaf_is_business_observation",false).put("historical_binder_comparison_recorded",true)
                .put("serialized_identity_grants_mutation_authority",false).put("current_absence_verified",false)
                .put("allows_input_or_model_resumption",false);
        return new RetainedPrepareStatePhysicalFenceOrigin(root,leaf,retained,evidence,replyMissing);
    }
    private static void requireOperation(JSONObject operation,JSONObject response,boolean replyMissing)throws Exception{
        keys(operation,"schema","first_failure","first_failure_source_locations","diagnostics_grant_authority","provides_cleanup_proof",
                "allows_input_or_model_resumption","exception_messages_recorded");
        need("hepta.broker-operation-first-failure.v1".equals(string(operation,"schema")),"OPERATION_SCHEMA");
        no(operation,"diagnostics_grant_authority","provides_cleanup_proof","allows_input_or_model_resumption","exception_messages_recorded");
        JSONObject failure=operation.getJSONObject("first_failure");
        keys(failure,"phase","observed_elapsed_ms","operation","request_id","code","exception_class","cause_class",
                "cause_classes","cause_chain_cycle","cause_chain_truncated","category");
        String exception="java.lang.IllegalArgumentException";
        need("PREPARE_STATE_PHYSICAL_FENCE".equals(string(failure,"phase"))&&"prepare_state".equals(string(failure,"operation"))
                &&"FRAMEWORK_OPERATION_FAILED".equals(string(failure,"code"))&&exception.equals(string(failure,"exception_class"))
                &&exception.equals(string(failure,"cause_class"))&&"FRAMEWORK_ARGUMENT_REJECTED".equals(string(failure,"category"))
                &&ProfileIdentity.uuid(string(failure,"request_id"))
                &&(replyMissing?!string(response,"request_id").equals(string(failure,"request_id")):string(response,"request_id").equals(string(failure,"request_id"))),"PHYSICAL_FAILURE");
        JSONArray causes=failure.getJSONArray("cause_classes");need(causes.length()==1&&exception.equals(causes.get(0)),"PHYSICAL_CAUSE_CHAIN");
        no(failure,"cause_chain_cycle","cause_chain_truncated");
        JSONObject source=operation.getJSONObject("first_failure_source_locations");
        keys(source,"schema","frames","frame_limit","scan_limit_per_exception","frame_limit_reached","scan_truncated",
                "source_frame_read_failed","compiled_source_methods_only","raw_stack_recorded","exception_messages_recorded","file_paths_recorded","grants_authority");
        need("hepta.broker-operation-source-locations.v1".equals(string(source,"schema"))&&number(source,"frame_limit")==4
                &&number(source,"scan_limit_per_exception")==32,"SOURCE_KIND");
        yes(source,"frame_limit_reached","compiled_source_methods_only");
        no(source,"scan_truncated","source_frame_read_failed","raw_stack_recorded","exception_messages_recorded","file_paths_recorded","grants_authority");
        String[] names={"PublicOwnGroupPhysicalFence","PublicOwnGroupPhysicalFence","PublicOwnGroupPhysicalFence$OwnedPair","PublicDormantRecentRead"};
        String[] methods={"need","access$000","requireRow","requireCensus"};JSONArray frames=source.getJSONArray("frames");
        need(frames.length()==4,"SOURCE_COUNT");
        for(int i=0;i<4;i++){
            JSONObject row=frames.getJSONObject(i);keys(row,"class","method","line","exception_role");
            need(("org.trillionnium.hepta.background."+names[i]).equals(string(row,"class"))&&methods[i].equals(string(row,"method"))
                    &&number(row,"line")>0&&number(row,"line")<=Integer.MAX_VALUE&&"first_exception".equals(string(row,"exception_role")),"SOURCE_BINDING");
        }
    }
    private static void requireRetirement(JSONObject detach,long began,long ended)throws Exception{
        keys(detach,"schema","admission_irrevocably_retired","state","worker_claimed","late_create_worker_claimed",
                "identity_read_completed","adapter_entered","identity_source","api_attempted","api_returned","began_elapsed_ms",
                "ended_elapsed_ms","worker_finished","deadline_exceeded","failure_type","surface_stopped_verified",
                "provides_task_or_display_cleanup_proof","allows_input_or_model_resumption","shutdown_depends_on_fresh_display_binder_query");
        need("hepta.public-own-group.surface-retirement.v1".equals(string(detach,"schema"))
                &&"API_RETURNED_UNVERIFIED".equals(string(detach,"state"))&&"FROZEN_FRAMEWORK_IDENTITY".equals(string(detach,"identity_source"))
                &&"".equals(detach.get("failure_type"))&&number(detach,"began_elapsed_ms")==began
                &&number(detach,"ended_elapsed_ms")>=began&&number(detach,"ended_elapsed_ms")<=ended,"SURFACE_ORDER");
        yes(detach,"admission_irrevocably_retired","worker_claimed","identity_read_completed","adapter_entered","api_attempted","api_returned","worker_finished");
        no(detach,"late_create_worker_claimed","deadline_exceeded","surface_stopped_verified","provides_task_or_display_cleanup_proof",
                "allows_input_or_model_resumption","shutdown_depends_on_fresh_display_binder_query");
    }
    private static void requireMonitor(JSONObject before,JSONObject after,boolean replyMissing,long created,long expires,
            long failed,long cleanupStarted,long cleanupEnded)throws Exception{
        keys(after,"schema","first_failure","diagnostics_grant_authority","provides_cleanup_proof");
        need("hepta.public-policy-diagnostics.v1".equals(string(after,"schema"))
                &&(replyMissing?before.get("first_failure")==JSONObject.NULL&&same(without(before,"first_failure"),without(after,"first_failure"))
                    :same(before,after)),"MONITOR_ORIGIN");
        no(after,"diagnostics_grant_authority","provides_cleanup_proof");
        if(after.get("first_failure")==JSONObject.NULL){need(!replyMissing,"MISSING_REPLY_MONITOR_REQUIRED");return;}
        JSONObject f=after.getJSONObject("first_failure");
        keys(f,"phase","observed_elapsed_ms","exception_class","cause_class","reflection_wrapper_count","category","profile_refusal_code","monitor_read");
        String refusal="org.trillionnium.hepta.background.ProfileTaskPolicy$Refusal";
        need("TASK_LOCATION_CENSUS".equals(string(f,"phase"))&&"PROFILE_MONITOR_LIFETIME_CHANGED".equals(string(f,"profile_refusal_code"))
                &&refusal.equals(string(f,"exception_class"))&&refusal.equals(string(f,"cause_class"))
                &&number(f,"reflection_wrapper_count")==0&&"FRAMEWORK_CHECKED_FAILURE".equals(string(f,"category"))
                &&cleanupStarted<=number(f,"observed_elapsed_ms")&&number(f,"observed_elapsed_ms")<=cleanupEnded,"MONITOR_FAILURE");
        JSONObject read=f.getJSONObject("monitor_read");
        keys(read,"schema","started_elapsed_ms","previous_check_elapsed_ms","fixed_deadline_elapsed_ms","lease_deadline_elapsed_ms",
                "authenticated_request_deadline_at_start","deadline_refreshed","grants_action_or_cleanup_authority");
        long began=number(read,"started_elapsed_ms"),previous=number(read,"previous_check_elapsed_ms"),fixed=number(read,"fixed_deadline_elapsed_ms"),request=number(read,"authenticated_request_deadline_at_start");
        need("hepta.profile-policy-monitor-read.v1".equals(string(read,"schema"))&&created<=previous&&previous<=began&&began<=failed
                &&previous<=Long.MAX_VALUE-1500&&expires==number(read,"lease_deadline_elapsed_ms")&&request>began&&request<=expires
                &&fixed==Math.min(expires,Math.min(previous+1500,request))&&began<fixed,"MONITOR_CLOCK");
        no(read,"deadline_refreshed","grants_action_or_cleanup_authority");
    }
    void requireBound(JSONObject retained,long root,long leaf)throws Exception{
        need(this.root==root&&this.leaf==leaf&&leafText.equals(canonical(retained)),"ORIGINAL_LEAF_JOIN");
    }
    JSONObject evidence()throws Exception{return new JSONObject(text);}
    String proofSchema(){return replyMissing?PROOF_SCHEMA:REPLY_PROOF_SCHEMA;}
    String source(){return replyMissing?SOURCE:REPLY_SOURCE;}
    // Preserve the existing complete pair checks and the exact permission UID
    // required by ProfilePermissionTransient.Authority. These recorded facts
    // never stand for a current Binder.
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
        need(PERMISSION.equals(string(before,"top"))&&permissionUid==(long)target.profile.userId*100000+10335&&permissionUid!=target.fullUid
                &&number(before,"activity_count")==2&&number(after,"activity_count")==1
                &&number(after,"top_activity_info_uid")==target.fullUid&&inPackage(after.get("top"),target),"PAIR_PRESENTATION_CHANGE");
    }
    private static JSONObject without(JSONObject value,String... keys)throws Exception{
        JSONObject copy=new JSONObject(canonical(value));for(String key:keys)copy.remove(key);return copy;
    }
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
    private static void need(boolean value,String reason)throws Exception{PublicProfileBusinessAbsenceRecovery.need(value,"PREPARE_STATE_PHYSICAL_ORIGIN_"+reason);}
}
