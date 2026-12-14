package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;
import static org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery.*;

/** A separate read-only recovery contract for a completed live-resource
 * retirement which preserved one original dormant Recent. This is not a full
 * cleanup receipt, an IAppTask, an input capability or same-App admission. */
public final class RetainedLiveRecovery {
    public static final String REQUEST_SCHEMA="hepta.public-profile-business-live-absence-request.v1";
    public static final String SCHEMA="hepta.public-profile-business-current-live-absence.v1";
    public static final String SOURCE="fresh_live_absence_after_bound_retained_cleanup_with_recent_preserved";
    public static final String ATTEMPT_SCHEMA="hepta.retained-profile-cleanup-attempt.v2";
    public static final String PRESERVED_SCHEMA="hepta.public-profile-business-current-live-absence.v2";
    public static final String PRESERVED_SOURCE="fresh_live_absence_with_bound_preserved_target_history";
    public static final String PRESERVED_ATTEMPT_SCHEMA="hepta.retained-profile-cleanup-attempt.v3";
    public static final String MONOTONIC_ATTEMPT_SCHEMA="hepta.retained-profile-cleanup-attempt.v4";
    public static final String MONOTONIC_SCHEMA="hepta.public-profile-business-current-live-absence.v3";
    public static final String MONOTONIC_SOURCE="fresh_live_absence_with_bound_monotonic_dormant_history";
    public static boolean isLiveAttemptSchema(String value){return ATTEMPT_SCHEMA.equals(value)||PRESERVED_ATTEMPT_SCHEMA.equals(value)||MONOTONIC_ATTEMPT_SCHEMA.equals(value);}
    private RetainedLiveRecovery(){}

    public static String claimPath(String generation)throws Exception{
        need(ProfileIdentity.uuid(generation),"LIVE_RECOVERY_GENERATION");
        return "session-recovery/retained-cleanup-claims/"+generation+".json";
    }
    public static String attemptPath(String request,String leaf)throws Exception{
        need(ProfileIdentity.uuid(request)&&("request.json".equals(leaf)||"receipt.json".equals(leaf)||"manifest.json".equals(leaf)),
                "LIVE_RECOVERY_ATTEMPT_PATH");
        return "session-recovery/retained-cleanup-"+request+"/"+leaf;
    }
    public static boolean inputPath(String path){
        return path!=null&&(path.matches("session-recovery/retained-cleanup-claims/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.json")
                ||path.matches("session-recovery/retained-cleanup-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/(?:request|receipt|manifest)\\.json"));
    }
    /** Private construction after all original input, authenticated reply and
     * before-effect archive joins. It can only qualify complete read-only reads. */
    public static final class Scope {
        final RetainedRecentIdentity recent;
        private final String evidence;
        private Scope(RetainedRecentIdentity recent,JSONObject evidence)throws Exception{
            this.recent=recent;this.evidence=canonical(evidence);
        }
        public JSONObject evidence()throws Exception{return object(evidence.getBytes(StandardCharsets.UTF_8));}
        public boolean preservesTargetHistory(){return recent.preservesTargetHistory();}
        public boolean monotonicPreservedHistory(){return recent.monotonicPreservedHistory();}
        public String proofSchema(){return monotonicPreservedHistory()?MONOTONIC_SCHEMA:preservesTargetHistory()?PRESERVED_SCHEMA:SCHEMA;}
        public String source(){return monotonicPreservedHistory()?MONOTONIC_SOURCE:preservesTargetHistory()?PRESERVED_SOURCE:SOURCE;}
        public void requireNoLiveIds(java.util.Set<Long> ids)throws Exception{
            need(ids!=null,"PRESERVED_RECOVERY_LIVE_IDS_REQUIRED");
            if(recent.preserved!=null)for(int id:recent.preserved.ids())
                need(!ids.contains((long)id),"PRESERVED_RECOVERY_OLD_ID_BECAME_LIVE");
        }
        void requireTarget(ProfileInstallation target)throws Exception{need(target instanceof ProfileTarget&&recent.target.same(target),"LIVE_RECOVERY_SCOPE_TARGET");}
    }

    static Scope bind(Request r)throws Exception{
        need(r!=null&&r.manifest.liveOnly&&r.retainedCurrentAbsenceRequired()&&r.hasRetainedHistoryRecord(),"LIVE_RECOVERY_ORIGIN");
        JSONObject journal=object(r.original(JOURNAL));
        need("hepta.retained-profile-cleanup-bootstrap.v1".equals(string(journal,"retained_cleanup_schema"))
                &&BrokerProtocol.retainedCleanupSocket(r.generation).equals(string(journal,"retained_cleanup_socket")),"LIVE_RECOVERY_CONFIG");
        String commitment=string(journal,"retained_cleanup_token_sha256");hash(commitment);
        String cp=claimPath(r.generation);byte[] cb=r.original(cp);JSONObject claim=object(cb);
        keys(claim,"schema","task_id","generation","scope_sha256","token_sha256","journal_sha256","request_id","request_record_sha256");
        need("hepta.retained-profile-cleanup-claim.v1".equals(string(claim,"schema"))
                &&r.taskId.equals(string(claim,"task_id"))&&r.generation.equals(string(claim,"generation"))
                &&r.publicScope.sha256.equals(string(claim,"scope_sha256"))&&commitment.equals(string(claim,"token_sha256"))
                &&r.journalSha256.equals(string(claim,"journal_sha256")),"LIVE_RECOVERY_CLAIM_BINDING");
        String id=string(claim,"request_id"),rp=attemptPath(id,"request.json"),pp=attemptPath(id,"receipt.json"),mp=attemptPath(id,"manifest.json");
        byte[] rb=r.original(rp),pb=r.original(pp),mb=r.original(mp);JSONObject record=object(rb),client=object(pb);
        need(ProfileIdentity.sha(rb).equals(string(claim,"request_record_sha256")),"LIVE_RECOVERY_CLAIM_RECORD_HASH");
        keys(record,"schema","request","request_bytes_sha256","token_sha256","journal_sha256","originals_sha256","manifest_sha256",
                "secret_archived","business_resumed","original_result_rewritten");
        need("hepta.retained-profile-cleanup-request.v1".equals(string(record,"schema"))
                &&commitment.equals(string(record,"token_sha256"))&&r.journalSha256.equals(string(record,"journal_sha256")),"LIVE_RECOVERY_REQUEST_BINDING");
        no(record,"secret_archived","business_resumed","original_result_rewritten");hash(string(record,"request_bytes_sha256"));
        JSONObject asked=record.getJSONObject("request");requireRequest(asked,r,id);

        // The old manifest is a separate epoch. Reconstruct its exact complete
        // archive from the unchanged, descriptor-bound originals; never compare
        // the old hash with the new manifest containing these four added files.
        Manifest oldManifest=manifest(object(mb));
        need(!oldManifest.liveOnly&&same(oldManifest.json(),object(mb))
                &&ProfileIdentity.sha(mb).equals(string(record,"manifest_sha256"))
                &&java.util.Arrays.equals(mb,canonical(oldManifest.json()).getBytes(StandardCharsets.UTF_8)),"LIVE_RECOVERY_OLD_MANIFEST_HASH");
        Set<String> expected=new TreeSet<String>(oldManifest.paths());
        need(expected.add(cp)&&expected.add(rp)&&expected.add(pp)&&expected.add(mp),"LIVE_RECOVERY_INPUT_CLOSURE");
        boolean archivedControl=!oldManifest.originSummary.equals(r.manifest.originSummary);
        JSONObject controlEpoch=null;
        if(archivedControl){
            // LocalTaskSession alone publishes this exact archive/latch pair.
            // Its current CONTROL stays current; only the historical CONTROL
            // slot below is reconstructed from the byte-exact archived copy.
            need(CONTROL.equals(oldManifest.originSummary)&&!oldManifest.paths().contains(LATCH)
                    &&r.manifest.originSummary.equals("session-recovery/control-session.json."
                        +string(oldManifest.descriptor(CONTROL),"sha256")+".json")
                    &&expected.add(r.manifest.originSummary)&&expected.add(LATCH),"LIVE_RECOVERY_CONTROL_EPOCH_PATH");
            controlEpoch=requireStartupControlEpoch(r,oldManifest);
        }
        need(expected.equals(r.manifest.paths()),"LIVE_RECOVERY_INPUT_CLOSURE");
        Map<String,byte[]> oldFiles=new LinkedHashMap<String,byte[]>();
        for(String p:oldManifest.paths()){
            if(archivedControl&&CONTROL.equals(p)){
                byte[] archived=r.original(r.manifest.originSummary);JSONObject descriptor=oldManifest.descriptor(p);
                need(archived.length==number(descriptor,"bytes")&&ProfileIdentity.sha(archived).equals(string(descriptor,"sha256")),
                        "LIVE_RECOVERY_ARCHIVED_CONTROL_BYTES");
                oldFiles.put(p,archived);
            }else{
                need(same(oldManifest.descriptor(p),r.manifest.descriptor(p)),"LIVE_RECOVERY_OLD_INPUT_METADATA_CHANGED");
                oldFiles.put(p,r.original(p));
            }
        }
        Request prior=request(oldManifest,oldFiles);
        need(prior.ownerUid==r.ownerUid&&prior.taskId.equals(r.taskId)&&prior.generation.equals(r.generation)&&prior.journalSha256.equals(r.journalSha256)
                &&prior.target.same(r.target)&&prior.publicScope.sha256.equals(r.publicScope.sha256)
                &&same(prior.recordedOwnedIdentity(),r.recordedOwnedIdentity())
                &&prior.started<=number(asked,"started_elapsed_ms")&&prior.oldBoot==r.oldBoot
                &&ProfileIdentity.sha(prior.archiveBytes()).equals(string(record,"originals_sha256")),"LIVE_RECOVERY_BEFORE_EFFECT_ARCHIVE");
        JSONObject controllerEpoch=requireControllerEpoch(prior.controller(),r.controller(),r.ownerUid);
        keys(client,"schema","request_id","task_id","generation","journal_sha256","socket_peer_uid","socket_peer_pid",
                "request_bytes_attempted","request_replayed","finished_elapsed_ms","response","failure","original_result_rewritten",
                "independent_current_absence_still_required","lease_retired","control_session_acknowledged");
        need("hepta.retained-profile-cleanup-client.v1".equals(string(client,"schema"))&&id.equals(string(client,"request_id"))
                &&r.taskId.equals(string(client,"task_id"))&&r.generation.equals(string(client,"generation"))
                &&r.journalSha256.equals(string(client,"journal_sha256"))&&number(client,"socket_peer_uid")==0&&number(client,"socket_peer_pid")>0,
                "LIVE_RECOVERY_AUTHENTICATED_CLIENT");
        Object historicalClientFailure=client.get("failure");
        boolean revalidateCounterFailure="RECOVERY_FIELDS_DIFFER".equals(historicalClientFailure);
        need(historicalClientFailure==JSONObject.NULL||revalidateCounterFailure,"LIVE_RECOVERY_CLIENT_FAILURE");
        yes(client,"request_bytes_attempted","independent_current_absence_still_required");
        no(client,"request_replayed","original_result_rewritten","lease_retired","control_session_acknowledged");
        JSONObject response=client.getJSONObject("response");
        if(revalidateCounterFailure)need(response.getJSONObject("interval").has("returned_empty_leaf_samples_discarded"),
                "LIVE_RECOVERY_LEGACY_FAILURE_NOT_COUNTER");
        // The original reply, peer, claim, archive and original ten-second
        // interval are all checked. Only the exact optional diagnostic integer
        // differs from the old closed vocabulary; no old receipt is rewritten.
        RetainedRecentIdentity identity=validateReply(response,asked,prior);
        need(number(client,"finished_elapsed_ms")>=number(response,"finished_elapsed_ms")
                &&number(client,"finished_elapsed_ms")<number(asked,"deadline_elapsed_ms")
                &&number(client,"finished_elapsed_ms")<=r.started,"LIVE_RECOVERY_CLIENT_CLOCK");
        JSONObject evidence=new JSONObject().put("schema",identity.monotonicPreservedHistory()?"hepta.retained-live-recovery-origin.v3":identity.preservesTargetHistory()
                ?"hepta.retained-live-recovery-origin.v2":"hepta.retained-live-recovery-origin.v1")
                .put("task_id",r.taskId).put("generation",r.generation).put("request_id",id)
                .put("target_sha256",r.target.sha256).put("public_scope_sha256",r.publicScope.sha256)
                .put("original_journal_sha256",r.journalSha256).put("before_effect_manifest_sha256",ProfileIdentity.sha(mb))
                .put("before_effect_archive_sha256",string(record,"originals_sha256"))
                .put("claim_sha256",ProfileIdentity.sha(cb)).put("request_record_sha256",ProfileIdentity.sha(rb))
                .put("client_receipt_sha256",ProfileIdentity.sha(pb)).put("retirement_response_sha256",ProfileIdentity.sha(canonical(response)))
                .put("retained_dormant_recent",response.getJSONObject("interval").get("retained_dormant_recent"))
                .put("cleanup_known",false).put("historical_failure_rewritten",false).put("current_absence_proven_by_origin",false)
                .put("serialized_identity_grants_mutation_authority",false).put("same_app_launch_admitted",false);
        if(identity.preservesTargetHistory()){
            JSONObject interval=response.getJSONObject("interval");
            evidence.put("preserved_target_history",interval.getJSONObject("preserved_target_history"))
                    .put("owned_recent_identity",interval.getJSONObject("owned_recent_identity"))
                    .put("current_owned_tasks_absent",interval.get("current_owned_tasks_absent"))
                    .put("target_recents_absent",false);
        }
        if(revalidateCounterFailure)evidence.put("historical_client_failure",historicalClientFailure)
                .put("archived_reply_revalidation",new JSONObject().put("schema","hepta.retained-live-archived-revalidation.v1")
                    .put("historical_client_receipt_sha256",ProfileIdentity.sha(pb))
                    .put("historical_client_failure",historicalClientFailure)
                    .put("diagnostic_key","returned_empty_leaf_samples_discarded")
                    .put("diagnostic_count",number(response.getJSONObject("interval"),"returned_empty_leaf_samples_discarded"))
                    .put("strict_reply_revalidated",true).put("historical_client_receipt_unchanged",true)
                    .put("request_replayed",false).put("current_absence_proven",false));
        if(controlEpoch!=null)evidence.put("control_epoch_transition",controlEpoch);
        if(controllerEpoch!=null)evidence.put("controller_epoch_transition",controllerEpoch);
        return new Scope(identity,evidence);
    }

    /** Preserve the identical-controller route. A changed installation is only
     * an authenticated same-owner upgrade; the current checker must still read
     * PackageManager and the current APK independently before and after reads. */
    private static JSONObject requireControllerEpoch(JSONObject prior,JSONObject current,int ownerUid)throws Exception{
        requireController(prior,ownerUid);requireController(current,ownerUid);
        if(same(prior,current))return null;
        need(string(prior,"package").equals(string(current,"package"))
                &&number(prior,"uid")==number(current,"uid")&&number(prior,"user_id")==number(current,"user_id")
                &&same(prior.getJSONArray("signer_sha256"),current.getJSONArray("signer_sha256"))
                &&number(current,"version_code")>number(prior,"version_code"),"LIVE_RECOVERY_CONTROLLER_UPGRADE");
        return new JSONObject().put("schema","hepta.retained-live-controller-upgrade.v1")
                .put("historical_controller",prior).put("current_controller",current)
                .put("same_package_uid_user_signers",true).put("strictly_newer_version",true)
                .put("current_installation_must_be_independently_observed",true)
                .put("historical_code_is_current",false).put("upgrade_grants_cleanup_authority",false);
    }

    /** This is the one production startup transition, not a generic relocation.
     * Request already checked the result/owner/current-control chain. Keep its
     * new control/latch descriptors separate from the original archive epoch. */
    private static JSONObject requireStartupControlEpoch(Request r,Manifest prior)throws Exception{
        JSONObject oldControl=object(r.original(r.manifest.originSummary)),current=object(r.original(CONTROL));
        String oldSha=string(prior.descriptor(CONTROL),"sha256");
        need(ProfileIdentity.sha(r.original(r.manifest.originSummary)).equals(oldSha)
                &&r.original(r.manifest.originSummary).length==number(prior.descriptor(CONTROL),"bytes"),"LIVE_RECOVERY_ARCHIVED_CONTROL_BYTES");
        keys(current,"schema","status","task_id","origin","instruction_sha256","task_authorization_sha256","task_authorization",
                "background_request","debug_nonce_sha256","expected_scope_sha256","actual_scope_sha256","state","pending","running",
                "blocked","cleanup_known","app_uid","updated_wall_ms","external_model","automatic_resume","goal_independently_verified",
                "startup_recovery","background_lease_unreleased","web_helper_lease_unreleased");
        need("hepta.local-session.v1".equals(string(current,"schema"))&&"interrupted".equals(string(current,"status"))
                &&r.taskId.equals(string(current,"task_id"))&&r.ownerSha256.equals(string(current,"instruction_sha256"))
                &&number(current,"app_uid")==r.ownerUid&&number(current,"updated_wall_ms")>0
                &&same(current.get("origin"),oldControl.get("origin"))&&same(current.get("debug_nonce_sha256"),oldControl.get("debug_nonce_sha256"))
                &&"上次会话中断且退出状态未确认；应用重启后已暂停新任务，不会自动恢复或重做。".equals(string(current,"state")),
                "LIVE_RECOVERY_STARTUP_CONTROL_IDENTITY");
        yes(current,"blocked","background_lease_unreleased");
        no(current,"pending","running","cleanup_known","external_model","automatic_resume","goal_independently_verified","web_helper_lease_unreleased");
        for(String key:new String[]{"task_authorization_sha256","task_authorization","background_request","expected_scope_sha256","actual_scope_sha256"})
            need(current.get(key)==JSONObject.NULL,"LIVE_RECOVERY_STARTUP_NULL_"+key);
        JSONObject recovery=current.getJSONObject("startup_recovery");
        keys(recovery,"schema","decision","reason","previous_status","previous_session_sha256","read_error","interruption_latch",
                "interruption_latch_observed","recovery_pending_barrier_observed","automatic_resume","native_cleanup_independently_observed",
                "interruption_latch_synced","preserved_records");
        need("hepta.session-recovery.v1".equals(string(recovery,"schema"))&&"blocked_interrupted".equals(string(recovery,"decision"))
                &&"prior_activity_or_cleanup_unresolved".equals(string(recovery,"reason"))&&"blocked".equals(string(recovery,"previous_status"))
                &&oldSha.equals(string(recovery,"previous_session_sha256"))&&recovery.get("read_error")==JSONObject.NULL
                &&LATCH.equals(string(recovery,"interruption_latch")),"LIVE_RECOVERY_STARTUP_CHAIN");
        yes(recovery,"interruption_latch_observed","interruption_latch_synced");
        no(recovery,"recovery_pending_barrier_observed","automatic_resume","native_cleanup_independently_observed");
        JSONArray preserved=recovery.getJSONArray("preserved_records");need(preserved.length()==1,"LIVE_RECOVERY_STARTUP_ARCHIVE_SET");
        JSONObject archived=preserved.getJSONObject(0);keys(archived,"original_name","path","sha256","bytes");
        need(CONTROL.equals(string(archived,"original_name"))&&privatePathEnds(string(archived,"path"),r.manifest.originSummary)
                &&oldSha.equals(string(archived,"sha256"))&&number(archived,"bytes")==number(prior.descriptor(CONTROL),"bytes"),
                "LIVE_RECOVERY_STARTUP_ARCHIVE_REFERENCE");
        JSONObject latch=object(r.original(LATCH));
        keys(latch,"schema","blocked","cleanup_known","automatic_resume","app_uid","created_wall_ms","recovery_reason");
        need("hepta.session-interruption-latch.v1".equals(string(latch,"schema"))&&number(latch,"app_uid")==r.ownerUid
                &&number(latch,"created_wall_ms")>0,"LIVE_RECOVERY_STARTUP_LATCH_IDENTITY");
        yes(latch,"blocked");no(latch,"cleanup_known","automatic_resume");
        JSONObject reason=object(canonical(recovery).getBytes(StandardCharsets.UTF_8));
        reason.remove("interruption_latch_synced");reason.remove("preserved_records");reason.put("interruption_latch_observed",false);
        need(same(latch.getJSONObject("recovery_reason"),reason),"LIVE_RECOVERY_STARTUP_LATCH_CHAIN");
        return new JSONObject().put("schema","hepta.retained-live-control-startup.v1")
                .put("historical_control_path",CONTROL).put("historical_control_descriptor",prior.descriptor(CONTROL))
                .put("archived_control_path",r.manifest.originSummary).put("archived_control_descriptor",r.manifest.descriptor(r.manifest.originSummary))
                .put("current_control_descriptor",r.manifest.descriptor(CONTROL)).put("current_latch_descriptor",r.manifest.descriptor(LATCH))
                .put("historical_control_bytes_unchanged",true).put("other_historical_descriptors_unchanged",true)
                .put("current_control_is_historical_control",false).put("startup_grants_cleanup_authority",false);
    }

    /** Reply validation is shared by the original authenticated client and the
     * independent archived-input binder. It does not itself mint a Scope. */
    public static void requireReply(JSONObject value,JSONObject expected,Request prior)throws Exception{
        validateReply(value,expected,prior);
    }
    /** A producer-only diagnostic count. It does not grant another read,
     * effect, deadline, task-removal capability or same-App admission. Older
     * replies omit it; newer replies add exactly this one integer field. */
    private static JSONObject intervalVocabulary(JSONObject interval)throws Exception{
        String key="returned_empty_leaf_samples_discarded";
        if(!interval.has(key))return interval;
        long count=number(interval,key);
        need(count>=0&&count<=Integer.MAX_VALUE
                &&(count==0||Boolean.TRUE.equals(interval.get("leaf_remove_attempted"))),
                "LIVE_RECOVERY_RETURNED_EMPTY_READ_COUNT");
        JSONObject vocabulary=object(interval.toString().getBytes(StandardCharsets.UTF_8));
        vocabulary.remove(key);return vocabulary;
    }
    private static RetainedRecentIdentity validateReply(JSONObject v,JSONObject expected,Request r)throws Exception{
        if(MONOTONIC_ATTEMPT_SCHEMA.equals(string(v,"schema")))return validateMonotonicPreservedReply(v,expected,r);
        if(PRESERVED_ATTEMPT_SCHEMA.equals(string(v,"schema")))return validatePreservedReply(v,expected,r);
        keys(v,"schema","request","claimed","entered","finished","finished_elapsed_ms","current_absence_verified","failure","interval",
                "business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed",
                "current_live_absence_verified","recent_history_retained");
        need(ATTEMPT_SCHEMA.equals(string(v,"schema"))&&same(v.getJSONObject("request"),expected)&&v.get("failure")==JSONObject.NULL,
                "LIVE_RECOVERY_ATTEMPT_SCHEMA_OR_FAILURE");
        requireRequest(expected,r,string(expected,"request_id"));
        yes(v,"claimed","entered","finished","current_live_absence_verified","recent_history_retained");
        no(v,"current_absence_verified","business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed");
        long begin=number(expected,"started_elapsed_ms"),deadline=number(expected,"deadline_elapsed_ms"),end=number(v,"finished_elapsed_ms");
        need(end>=begin&&end<deadline,"LIVE_RECOVERY_ATTEMPT_CLOCK");
        JSONObject i=v.getJSONObject("interval");
        keys(intervalVocabulary(i),"schema","live_resources_absent","dormant_recent_retained","recent_history_removed","same_app_launch_admitted","retained_dormant_recent",
                "generation","target_sha256","display_id","root_task_id","leaf_task_id","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms",
                "maximum_census_to_effect_age_ms","detached_recent_task_removal_supported","leaf_remove_attempted","root_delete_attempted",
                "original_display_release_attempted","current_tasks_absent","current_display_absent","outside_nonphysical_tasks_unchanged",
                "physical_history_frozen","physical_device_identity_verified","physical_owned_exclusion_verified","physical_presentation_changes_observed",
                "original_cleanup_known","original_identity_unknown","original_history","fresh_cleanup_history","business_admission_restored",
                "old_failure_rewritten","serialized_tokens_grant_authority");
        need("hepta.retained-profile-cleanup-interval.v3".equals(string(i,"schema"))&&r.generation.equals(string(i,"generation"))
                &&r.target.sha256.equals(string(i,"target_sha256"))&&number(i,"display_id")==r.displayId
                &&number(i,"root_task_id")==r.ownedRootTaskId&&number(i,"leaf_task_id")==r.ownedLeafTaskId
                &&number(i,"started_elapsed_ms")>=begin&&number(i,"finished_elapsed_ms")>=number(i,"started_elapsed_ms")
                &&number(i,"finished_elapsed_ms")<=end&&number(i,"deadline_elapsed_ms")==deadline
                &&number(i,"maximum_census_to_effect_age_ms")==1500,"LIVE_RECOVERY_INTERVAL_BINDING");
        yes(i,"live_resources_absent","dormant_recent_retained","original_display_release_attempted","current_display_absent",
                "outside_nonphysical_tasks_unchanged","physical_device_identity_verified","physical_owned_exclusion_verified","original_identity_unknown");
        no(i,"recent_history_removed","same_app_launch_admitted","detached_recent_task_removal_supported","current_tasks_absent",
                "physical_history_frozen","original_cleanup_known","business_admission_restored","old_failure_rewritten","serialized_tokens_grant_authority");
        bool(i,"leaf_remove_attempted","root_delete_attempted","physical_presentation_changes_observed");
        need(r.hasRetainedHistoryRecord()&&same(i.getJSONObject("original_history"),r.originalHistoryRefusal()),"LIVE_RECOVERY_OLD_FAILURE_CHANGED");
        JSONObject h=i.getJSONObject("fresh_cleanup_history"),d=i.getJSONObject("retained_dormant_recent");
        keys(h,"schema","retained_dormant_recent","target_sha256","display_id","owned_task_ids","started_elapsed_ms","finished_elapsed_ms","samples",
                "before_raw_sha256","after_raw_sha256","foreign_history_sha256","nonphysical_history_preserved","physical_history_frozen",
                "unrelated_physical_history_changes_observed","recents_presentation_changes_observed","protected_history_sha256",
                "current_protected_history_sha256","original_history_reset","serialized_task_ids_grant_authority");
        need("hepta.retained-profile-fresh-history.v3".equals(string(h,"schema"))&&r.target.sha256.equals(string(h,"target_sha256"))
                &&number(h,"display_id")==r.displayId&&same(d,h.getJSONObject("retained_dormant_recent"))
                &&number(h,"started_elapsed_ms")>=number(i,"started_elapsed_ms")&&number(h,"finished_elapsed_ms")>=number(h,"started_elapsed_ms")
                &&number(h,"finished_elapsed_ms")<=number(i,"finished_elapsed_ms")&&number(h,"samples")>=2
                &&string(h,"protected_history_sha256").equals(string(h,"current_protected_history_sha256")),"LIVE_RECOVERY_HISTORY_BINDING");
        JSONArray ids=h.getJSONArray("owned_task_ids");need(ids.length()==2&&integer(ids.get(0))==r.ownedRootTaskId&&integer(ids.get(1))==r.ownedLeafTaskId,"LIVE_RECOVERY_HISTORY_IDS");
        yes(h,"nonphysical_history_preserved");no(h,"physical_history_frozen","original_history_reset","serialized_task_ids_grant_authority");
        bool(h,"unrelated_physical_history_changes_observed","recents_presentation_changes_observed");
        for(String name:new String[]{"before_raw_sha256","after_raw_sha256","foreign_history_sha256","protected_history_sha256","current_protected_history_sha256"})hash(string(h,name));
        keys(d,"schema","target_sha256","user_id","full_uid","original_root_task_id","leaf_task_id","last_display_id","task_token",
                "base_component","activity_component","raw_body_sha256","raw_census_sha256","activities_empty","visible_membership_granted",
                "live_attachment_granted","task_removal_capability","recent_history_removed","same_app_launch_admitted");
        need("hepta.retained-profile-dormant-recent.v1".equals(string(d,"schema"))&&r.target.sha256.equals(string(d,"target_sha256"))
                &&number(d,"user_id")==r.target.profile.userId&&number(d,"full_uid")==r.target.fullUid
                &&number(d,"original_root_task_id")==r.ownedRootTaskId&&number(d,"leaf_task_id")==r.ownedLeafTaskId
                &&number(d,"last_display_id")==r.displayId&&r.target.component.equals(string(d,"base_component"))
                &&r.target.component.equals(string(d,"activity_component"))&&string(h,"after_raw_sha256").equals(string(d,"raw_census_sha256")),
                "LIVE_RECOVERY_DORMANT_BINDING");
        hash(string(d,"raw_body_sha256"));hash(string(d,"raw_census_sha256"));yes(d,"activities_empty");
        no(d,"visible_membership_granted","live_attachment_granted","task_removal_capability","recent_history_removed","same_app_launch_admitted");
        return RetainedRecentIdentity.recorded(r.target,r.ownedRootTaskId,r.ownedLeafTaskId,r.displayId,string(d,"task_token"));
    }
    /** Version three binds preserved pre-existing target history separately
     * from the current owner's leaf/root. Neither identity is a capability. */
    private static RetainedRecentIdentity validatePreservedReply(JSONObject v,JSONObject expected,Request r)throws Exception{
        keys(v,"schema","request","claimed","entered","finished","finished_elapsed_ms","current_absence_verified","failure","interval",
                "business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed",
                "current_live_absence_verified","recent_history_retained","current_owned_absence_verified","target_recents_absent");
        need(PRESERVED_ATTEMPT_SCHEMA.equals(string(v,"schema"))&&same(v.getJSONObject("request"),expected)
                &&v.get("failure")==JSONObject.NULL,"PRESERVED_RECOVERY_ATTEMPT_SCHEMA_OR_FAILURE");
        requireRequest(expected,r,string(expected,"request_id"));
        yes(v,"claimed","entered","finished","current_live_absence_verified","recent_history_retained");
        no(v,"current_absence_verified","target_recents_absent","business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed");
        bool(v,"current_owned_absence_verified");
        long begin=number(expected,"started_elapsed_ms"),deadline=number(expected,"deadline_elapsed_ms"),end=number(v,"finished_elapsed_ms");
        need(end>=begin&&end<deadline,"PRESERVED_RECOVERY_ATTEMPT_CLOCK");
        JSONObject i=v.getJSONObject("interval");
        keys(intervalVocabulary(i),"schema","live_resources_absent","dormant_recent_retained","recent_history_removed","same_app_launch_admitted","retained_dormant_recent",
                "generation","target_sha256","display_id","root_task_id","leaf_task_id","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms",
                "maximum_census_to_effect_age_ms","detached_recent_task_removal_supported","leaf_remove_attempted","root_delete_attempted",
                "original_display_release_attempted","current_tasks_absent","current_display_absent","outside_nonphysical_tasks_unchanged",
                "physical_history_frozen","physical_device_identity_verified","physical_owned_exclusion_verified","physical_presentation_changes_observed",
                "original_cleanup_known","original_identity_unknown","original_history","fresh_cleanup_history","business_admission_restored",
                "old_failure_rewritten","serialized_tokens_grant_authority","preserved_target_history","owned_recent_identity",
                "current_owned_tasks_absent","target_recents_absent");
        need("hepta.retained-profile-cleanup-interval.v4".equals(string(i,"schema"))&&r.generation.equals(string(i,"generation"))
                &&r.target.sha256.equals(string(i,"target_sha256"))&&number(i,"display_id")==r.displayId
                &&number(i,"root_task_id")==r.ownedRootTaskId&&number(i,"leaf_task_id")==r.ownedLeafTaskId
                &&number(i,"started_elapsed_ms")>=begin&&number(i,"finished_elapsed_ms")>=number(i,"started_elapsed_ms")
                &&number(i,"finished_elapsed_ms")<=end&&number(i,"deadline_elapsed_ms")==deadline
                &&number(i,"maximum_census_to_effect_age_ms")==1500,"PRESERVED_RECOVERY_INTERVAL_BINDING");
        yes(i,"live_resources_absent","original_display_release_attempted","current_display_absent","outside_nonphysical_tasks_unchanged",
                "physical_device_identity_verified","physical_owned_exclusion_verified","original_identity_unknown");
        no(i,"recent_history_removed","same_app_launch_admitted","detached_recent_task_removal_supported","target_recents_absent",
                "physical_history_frozen","original_cleanup_known","business_admission_restored","old_failure_rewritten","serialized_tokens_grant_authority");
        bool(i,"leaf_remove_attempted","root_delete_attempted","physical_presentation_changes_observed",
                "dormant_recent_retained","current_owned_tasks_absent","current_tasks_absent");
        boolean ownAbsent=i.getBoolean("current_owned_tasks_absent");
        need(Boolean.valueOf(ownAbsent).equals(i.get("current_tasks_absent"))
                &&Boolean.valueOf(ownAbsent).equals(v.get("current_owned_absence_verified"))
                &&Boolean.valueOf(!ownAbsent).equals(i.get("dormant_recent_retained")),"PRESERVED_RECOVERY_OWNED_ABSENCE_SCOPE");
        need(r.hasRetainedHistoryRecord()&&same(i.getJSONObject("original_history"),r.originalHistoryRefusal()),
                "PRESERVED_RECOVERY_OLD_FAILURE_CHANGED");
        JSONObject original=r.originalHistoryRefusal(),p=i.getJSONObject("preserved_target_history");
        need("hepta.public-profile-history-custody.v3".equals(string(original,"schema")),"PRESERVED_RECOVERY_ORIGINAL_SCOPE_REQUIRED");
        java.util.Set<Integer> baseline=integerIds(original.getJSONArray("baseline_task_ids")),owned=integerIds(original.getJSONArray("owned_task_ids"));
        need(owned.size()==2&&owned.contains(r.ownedRootTaskId)&&owned.contains(r.ownedLeafTaskId),"PRESERVED_RECOVERY_ORIGINAL_OWNED_SET");
        long recorded=number(original,"baseline_elapsed_ms");
        PublicProfileRecentHistory.requirePreservedTargetHistory(original,r.target,baseline,owned,r.displayId,
                recorded,number(original,"current_elapsed_ms"));
        keys(p,"schema","target_sha256","target_user_id","target_full_uid","baseline_elapsed_ms","current_elapsed_ms",
                "preserved_target_dormant_records","current_preserved_target_dormant_records","target_recents_absent","serialized_history_grants_authority");
        need("hepta.preserved-target-dormant-history.v1".equals(string(p,"schema"))
                &&r.target.sha256.equals(string(p,"target_sha256"))&&number(p,"target_user_id")==r.target.profile.userId
                &&number(p,"target_full_uid")==r.target.fullUid&&number(p,"baseline_elapsed_ms")==recorded
                &&number(p,"current_elapsed_ms")>=number(i,"started_elapsed_ms")&&number(p,"current_elapsed_ms")<=number(i,"finished_elapsed_ms")
                &&same(p.getJSONArray("preserved_target_dormant_records"),original.getJSONArray("preserved_target_dormant_records")),
                "PRESERVED_RECOVERY_ORIGINAL_ROWS_CHANGED");
        no(p,"target_recents_absent","serialized_history_grants_authority");
        PublicProfileRecentHistory.requirePreservedRecordPair(p.getJSONArray("preserved_target_dormant_records"),
                p.getJSONArray("current_preserved_target_dormant_records"),r.target,baseline,owned,r.displayId,
                recorded,number(p,"current_elapsed_ms"));
        PreservedTargetRecents preserved=PreservedTargetRecents.recorded(r.target,p.getJSONArray("preserved_target_dormant_records"),
                baseline,owned,r.displayId,recorded);
        JSONObject identity=i.getJSONObject("owned_recent_identity");
        keys(identity,"schema","target_sha256","user_id","full_uid","original_root_task_id","leaf_task_id","last_display_id",
                "task_token","serialized_identity_grants_authority");
        need("hepta.retained-owned-recent-identity.v1".equals(string(identity,"schema"))
                &&r.target.sha256.equals(string(identity,"target_sha256"))&&number(identity,"user_id")==r.target.profile.userId
                &&number(identity,"full_uid")==r.target.fullUid&&number(identity,"original_root_task_id")==r.ownedRootTaskId
                &&number(identity,"leaf_task_id")==r.ownedLeafTaskId&&number(identity,"last_display_id")==r.displayId,
                "PRESERVED_RECOVERY_CURRENT_OWNER_IDENTITY");
        no(identity,"serialized_identity_grants_authority");
        RetainedRecentIdentity current=RetainedRecentIdentity.recorded(r.target,r.ownedRootTaskId,r.ownedLeafTaskId,r.displayId,
                string(identity,"task_token"),preserved);
        JSONObject h=i.getJSONObject("fresh_cleanup_history");
        keys(h,"schema","retained_dormant_recent","target_sha256","display_id","owned_task_ids","started_elapsed_ms","finished_elapsed_ms","samples",
                "before_raw_sha256","after_raw_sha256","foreign_history_sha256","nonphysical_history_preserved","physical_history_frozen",
                "unrelated_physical_history_changes_observed","recents_presentation_changes_observed","protected_history_sha256",
                "current_protected_history_sha256","original_history_reset","serialized_task_ids_grant_authority","preserved_target_history",
                "owned_recent_identity","current_owned_tasks_absent","target_recents_absent");
        need("hepta.retained-profile-fresh-history.v4".equals(string(h,"schema"))&&r.target.sha256.equals(string(h,"target_sha256"))
                &&number(h,"display_id")==r.displayId&&same(p,h.getJSONObject("preserved_target_history"))
                &&same(identity,h.getJSONObject("owned_recent_identity"))&&same(i.get("retained_dormant_recent"),h.get("retained_dormant_recent"))
                &&Boolean.valueOf(ownAbsent).equals(h.get("current_owned_tasks_absent"))
                &&number(h,"started_elapsed_ms")>=number(i,"started_elapsed_ms")&&number(h,"finished_elapsed_ms")>=number(h,"started_elapsed_ms")
                &&number(h,"finished_elapsed_ms")<=number(i,"finished_elapsed_ms")&&number(h,"finished_elapsed_ms")==number(p,"current_elapsed_ms")
                &&number(h,"samples")>=2&&string(h,"protected_history_sha256").equals(string(h,"current_protected_history_sha256")),
                "PRESERVED_RECOVERY_HISTORY_BINDING");
        JSONArray ids=h.getJSONArray("owned_task_ids");
        need(ids.length()==2&&integer(ids.get(0))==r.ownedRootTaskId&&integer(ids.get(1))==r.ownedLeafTaskId,"PRESERVED_RECOVERY_HISTORY_IDS");
        yes(h,"nonphysical_history_preserved");no(h,"physical_history_frozen","target_recents_absent","original_history_reset","serialized_task_ids_grant_authority");
        bool(h,"unrelated_physical_history_changes_observed","recents_presentation_changes_observed");
        for(String key:new String[]{"before_raw_sha256","after_raw_sha256","foreign_history_sha256","protected_history_sha256","current_protected_history_sha256"})hash(string(h,key));
        if(ownAbsent)need(i.get("retained_dormant_recent")==JSONObject.NULL,"PRESERVED_RECOVERY_GONE_OWNER_HAS_RECENT");
        else{
            JSONObject d=i.getJSONObject("retained_dormant_recent");requireCurrentDormant(d,r,string(h,"after_raw_sha256"));
            need(current.token.equals(string(d,"task_token")),"PRESERVED_RECOVERY_OWNED_TOKEN_CHANGED");
        }
        return current;
    }
    /** V2 partition validation, separate from unchanged legacy v1 membership. */
    private static RetainedRecentIdentity validateMonotonicPreservedReply(JSONObject v,JSONObject expected,Request r)throws Exception{
        keys(v,"schema","request","claimed","entered","finished","finished_elapsed_ms","current_absence_verified","failure","interval",
                "business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed",
                "current_live_absence_verified","recent_history_retained","current_owned_absence_verified","target_recents_absent");
        need(MONOTONIC_ATTEMPT_SCHEMA.equals(string(v,"schema"))&&same(v.getJSONObject("request"),expected)
                &&v.get("failure")==JSONObject.NULL,"PRESERVED_RECOVERY_ATTEMPT_SCHEMA_OR_FAILURE");
        requireRequest(expected,r,string(expected,"request_id"));
        yes(v,"claimed","entered","finished","current_live_absence_verified","recent_history_retained");
        no(v,"current_absence_verified","target_recents_absent","business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed");
        bool(v,"current_owned_absence_verified");
        long begin=number(expected,"started_elapsed_ms"),deadline=number(expected,"deadline_elapsed_ms"),end=number(v,"finished_elapsed_ms");
        need(end>=begin&&end<deadline,"PRESERVED_RECOVERY_ATTEMPT_CLOCK");
        JSONObject i=v.getJSONObject("interval");
        keys(intervalVocabulary(i),"schema","live_resources_absent","dormant_recent_retained","recent_history_removed","same_app_launch_admitted","retained_dormant_recent",
                "generation","target_sha256","display_id","root_task_id","leaf_task_id","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms",
                "maximum_census_to_effect_age_ms","detached_recent_task_removal_supported","leaf_remove_attempted","root_delete_attempted",
                "original_display_release_attempted","current_tasks_absent","current_display_absent","outside_nonphysical_tasks_unchanged",
                "physical_history_frozen","physical_device_identity_verified","physical_owned_exclusion_verified","physical_presentation_changes_observed",
                "original_cleanup_known","original_identity_unknown","original_history","fresh_cleanup_history","business_admission_restored",
                "old_failure_rewritten","serialized_tokens_grant_authority","preserved_target_history","owned_recent_identity",
                "current_owned_tasks_absent","target_recents_absent");
        need("hepta.retained-profile-cleanup-interval.v5".equals(string(i,"schema"))&&r.generation.equals(string(i,"generation"))
                &&r.target.sha256.equals(string(i,"target_sha256"))&&number(i,"display_id")==r.displayId
                &&number(i,"root_task_id")==r.ownedRootTaskId&&number(i,"leaf_task_id")==r.ownedLeafTaskId
                &&number(i,"started_elapsed_ms")>=begin&&number(i,"finished_elapsed_ms")>=number(i,"started_elapsed_ms")
                &&number(i,"finished_elapsed_ms")<=end&&number(i,"deadline_elapsed_ms")==deadline
                &&number(i,"maximum_census_to_effect_age_ms")==1500,"PRESERVED_RECOVERY_INTERVAL_BINDING");
        yes(i,"live_resources_absent","original_display_release_attempted","current_display_absent","outside_nonphysical_tasks_unchanged",
                "physical_device_identity_verified","physical_owned_exclusion_verified","original_identity_unknown");
        no(i,"recent_history_removed","same_app_launch_admitted","detached_recent_task_removal_supported","target_recents_absent",
                "physical_history_frozen","original_cleanup_known","business_admission_restored","old_failure_rewritten","serialized_tokens_grant_authority");
        bool(i,"leaf_remove_attempted","root_delete_attempted","physical_presentation_changes_observed",
                "dormant_recent_retained","current_owned_tasks_absent","current_tasks_absent");
        boolean ownAbsent=i.getBoolean("current_owned_tasks_absent");
        need(Boolean.valueOf(ownAbsent).equals(i.get("current_tasks_absent"))
                &&Boolean.valueOf(ownAbsent).equals(v.get("current_owned_absence_verified"))
                &&Boolean.valueOf(!ownAbsent).equals(i.get("dormant_recent_retained")),"PRESERVED_RECOVERY_OWNED_ABSENCE_SCOPE");
        need(r.hasRetainedHistoryRecord()&&same(i.getJSONObject("original_history"),r.originalHistoryRefusal()),
                "PRESERVED_RECOVERY_OLD_FAILURE_CHANGED");
        JSONObject original=r.originalHistoryRefusal(),p=i.getJSONObject("preserved_target_history");
        need("hepta.public-profile-history-custody.v3".equals(string(original,"schema")),"PRESERVED_RECOVERY_ORIGINAL_SCOPE_REQUIRED");
        java.util.Set<Integer> baseline=integerIds(original.getJSONArray("baseline_task_ids")),owned=integerIds(original.getJSONArray("owned_task_ids"));
        need(owned.size()==2&&owned.contains(r.ownedRootTaskId)&&owned.contains(r.ownedLeafTaskId),"PRESERVED_RECOVERY_ORIGINAL_OWNED_SET");
        long recorded=number(original,"baseline_elapsed_ms");
        PublicProfileRecentHistory.requirePreservedTargetHistory(original,r.target,baseline,owned,r.displayId,
                recorded,number(original,"current_elapsed_ms"));
        need(same(p.getJSONArray("preserved_target_dormant_records"),original.getJSONArray("preserved_target_dormant_records")),
                "PRESERVED_RECOVERY_ORIGINAL_ROWS_CHANGED");
        PreservedTargetRecents preserved=PreservedTargetRecents.recordedV2(p,r.target,baseline,owned,r.displayId,recorded,
                number(i,"started_elapsed_ms"),number(i,"finished_elapsed_ms"),deadline);
        JSONObject currentRead=p.getJSONObject("current_observation");
        java.util.Set<Integer> finalLive=PreservedTargetRecents.integerIds(currentRead.getJSONArray("all_live_task_ids"),
                ProfileTaskPolicy.MAX_ROOTS+ProfileTaskPolicy.MAX_LEAVES,true);
        for(int id:owned)need(!finalLive.contains(id),"PRESERVED_RECOVERY_OWNED_LIVE_PRESENT");
        java.util.Set<Integer> finalRecent=PreservedTargetRecents.integerIds(currentRead.getJSONArray("all_recent_task_ids"),
                ProfileTaskPolicy.MAX_LEAVES*2,false);
        need(!finalRecent.contains(r.ownedRootTaskId)&&finalRecent.contains(r.ownedLeafTaskId)==!ownAbsent,
                "PRESERVED_RECOVERY_CURRENT_OWNED_MEMBERSHIP");
        JSONObject identity=i.getJSONObject("owned_recent_identity");
        keys(identity,"schema","target_sha256","user_id","full_uid","original_root_task_id","leaf_task_id","last_display_id",
                "task_token","serialized_identity_grants_authority");
        need("hepta.retained-owned-recent-identity.v1".equals(string(identity,"schema"))
                &&r.target.sha256.equals(string(identity,"target_sha256"))&&number(identity,"user_id")==r.target.profile.userId
                &&number(identity,"full_uid")==r.target.fullUid&&number(identity,"original_root_task_id")==r.ownedRootTaskId
                &&number(identity,"leaf_task_id")==r.ownedLeafTaskId&&number(identity,"last_display_id")==r.displayId,
                "PRESERVED_RECOVERY_CURRENT_OWNER_IDENTITY");
        no(identity,"serialized_identity_grants_authority");
        RetainedRecentIdentity current=RetainedRecentIdentity.recorded(r.target,r.ownedRootTaskId,r.ownedLeafTaskId,r.displayId,
                string(identity,"task_token"),preserved);
        JSONObject h=i.getJSONObject("fresh_cleanup_history");
        keys(h,"schema","retained_dormant_recent","target_sha256","display_id","owned_task_ids","started_elapsed_ms","finished_elapsed_ms","samples",
                "before_raw_sha256","after_raw_sha256","foreign_history_sha256","nonphysical_history_preserved","physical_history_frozen",
                "unrelated_physical_history_changes_observed","recents_presentation_changes_observed","protected_history_sha256",
                "current_protected_history_sha256","original_history_reset","serialized_task_ids_grant_authority","preserved_target_history",
                "owned_recent_identity","current_owned_tasks_absent","target_recents_absent",
                "initial_preserved_target_history","remaining_nonphysical_history_preserved","nonowned_dormant_disappearance_observed");
        need("hepta.retained-profile-fresh-history.v5".equals(string(h,"schema"))&&r.target.sha256.equals(string(h,"target_sha256"))
                &&number(h,"display_id")==r.displayId&&same(p,h.getJSONObject("preserved_target_history"))
                &&same(identity,h.getJSONObject("owned_recent_identity"))&&same(i.get("retained_dormant_recent"),h.get("retained_dormant_recent"))
                &&Boolean.valueOf(ownAbsent).equals(h.get("current_owned_tasks_absent"))
                &&number(h,"started_elapsed_ms")>=number(i,"started_elapsed_ms")&&number(h,"finished_elapsed_ms")>=number(h,"started_elapsed_ms")
                &&number(h,"finished_elapsed_ms")<=number(i,"finished_elapsed_ms")&&number(h,"finished_elapsed_ms")==number(p,"current_elapsed_ms")
                &&number(h,"samples")>=2&&string(h,"protected_history_sha256").equals(string(h,"current_protected_history_sha256")),
                "PRESERVED_RECOVERY_HISTORY_BINDING");
        JSONArray ids=h.getJSONArray("owned_task_ids");
        need(ids.length()==2&&integer(ids.get(0))==r.ownedRootTaskId&&integer(ids.get(1))==r.ownedLeafTaskId,"PRESERVED_RECOVERY_HISTORY_IDS");
        JSONObject initial=h.getJSONObject("initial_preserved_target_history");
        need(same(initial.getJSONArray("preserved_target_dormant_records"),original.getJSONArray("preserved_target_dormant_records")),
                "PRESERVED_RECOVERY_ORIGINAL_ROWS_CHANGED");
        PreservedTargetRecents first=PreservedTargetRecents.recordedV2(initial,r.target,baseline,owned,r.displayId,recorded,
                number(i,"started_elapsed_ms"),number(initial,"current_elapsed_ms"),deadline);
        PreservedTargetRecents.requireMonotonic(first,preserved);
        need(number(initial,"current_elapsed_ms")==number(h,"started_elapsed_ms")
                &&number(initial,"current_elapsed_ms")<=number(p,"current_elapsed_ms")
                &&string(initial.getJSONObject("current_observation"),"recents_raw_sha256").equals(string(h,"before_raw_sha256"))
                &&string(currentRead,"recents_raw_sha256").equals(string(h,"after_raw_sha256"))
                &&Boolean.valueOf(first.absentIds().equals(preserved.absentIds())).equals(h.get("nonphysical_history_preserved"))
                &&Boolean.valueOf(!preserved.absentIds().isEmpty()).equals(h.get("nonowned_dormant_disappearance_observed")),
                "PRESERVED_RECOVERY_DISAPPEARANCE_BINDING");
        yes(h,"remaining_nonphysical_history_preserved");
        no(h,"physical_history_frozen","target_recents_absent","original_history_reset","serialized_task_ids_grant_authority");
        bool(h,"unrelated_physical_history_changes_observed","recents_presentation_changes_observed");
        for(String key:new String[]{"before_raw_sha256","after_raw_sha256","foreign_history_sha256","protected_history_sha256","current_protected_history_sha256"})hash(string(h,key));
        if(ownAbsent)need(i.get("retained_dormant_recent")==JSONObject.NULL,"PRESERVED_RECOVERY_GONE_OWNER_HAS_RECENT");
        else{
            JSONObject d=i.getJSONObject("retained_dormant_recent");requireCurrentDormant(d,r,string(h,"after_raw_sha256"));
            need(current.token.equals(string(d,"task_token")),"PRESERVED_RECOVERY_OWNED_TOKEN_CHANGED");
        }
        return current;
    }
    private static java.util.Set<Integer> integerIds(JSONArray values)throws Exception{
        java.util.Set<Integer> out=new java.util.LinkedHashSet<Integer>();
        need(values.length()<=ProfileTaskPolicy.MAX_LEAVES+ProfileTaskPolicy.MAX_ROOTS,"PRESERVED_RECOVERY_ID_BOUND");
        for(int n=0;n<values.length();n++){long id=integer(values.get(n));
            need(id>0&&id<=Integer.MAX_VALUE&&out.add((int)id),"PRESERVED_RECOVERY_ID_SET");}
        return out;
    }
    private static void requireCurrentDormant(JSONObject d,Request r,String rawSha)throws Exception{
        keys(d,"schema","target_sha256","user_id","full_uid","original_root_task_id","leaf_task_id","last_display_id","task_token",
                "base_component","activity_component","raw_body_sha256","raw_census_sha256","activities_empty","visible_membership_granted",
                "live_attachment_granted","task_removal_capability","recent_history_removed","same_app_launch_admitted");
        need("hepta.retained-profile-dormant-recent.v1".equals(string(d,"schema"))&&r.target.sha256.equals(string(d,"target_sha256"))
                &&number(d,"user_id")==r.target.profile.userId&&number(d,"full_uid")==r.target.fullUid
                &&number(d,"original_root_task_id")==r.ownedRootTaskId&&number(d,"leaf_task_id")==r.ownedLeafTaskId
                &&number(d,"last_display_id")==r.displayId&&r.target.component.equals(string(d,"base_component"))
                &&r.target.component.equals(string(d,"activity_component"))&&rawSha.equals(string(d,"raw_census_sha256")),
                "PRESERVED_RECOVERY_DORMANT_BINDING");
        hash(string(d,"raw_body_sha256"));hash(string(d,"raw_census_sha256"));yes(d,"activities_empty");
        no(d,"visible_membership_granted","live_attachment_granted","task_removal_capability","recent_history_removed","same_app_launch_admitted");
    }
    private static void requireRequest(JSONObject q,Request r,String id)throws Exception{
        keys(q,"request_id","generation","task_id","display_scope_sha256","profile_target_sha256","started_elapsed_ms","deadline_elapsed_ms");
        long begin=number(q,"started_elapsed_ms"),end=number(q,"deadline_elapsed_ms");
        need(ProfileIdentity.uuid(id)&&id.equals(string(q,"request_id"))&&r.generation.equals(string(q,"generation"))
                &&r.taskId.equals(string(q,"task_id"))&&r.publicScope.sha256.equals(string(q,"display_scope_sha256"))
                &&r.target.sha256.equals(string(q,"profile_target_sha256"))&&begin>r.expires+EXPIRY_GRACE_MS
                &&end>begin&&end-begin==BrokerProtocol.RetainedCleanupRequest.LIMIT_MS,"LIVE_RECOVERY_REQUEST_IDENTITY");
    }
    public static JSONObject validate(JSONObject proof,Request request,long now,int boot)throws Exception{
        need(request!=null&&request.manifest.liveOnly&&request.retainedLive!=null,"LIVE_RECOVERY_SCOPE_MISSING");
        return PublicProfileBusinessAbsenceRecovery.validateLive(proof,request,now,boot);
    }
    private static void hash(String value)throws Exception{need(ProfileIdentity.hash(value),"LIVE_RECOVERY_HASH");}
    private static long integer(Object value)throws Exception{need(value instanceof Integer||value instanceof Long,"LIVE_RECOVERY_INTEGER");return ((Number)value).longValue();}
    private static void yes(JSONObject o,String... names)throws Exception{for(String name:names)need(Boolean.TRUE.equals(o.get(name)),"LIVE_RECOVERY_EXPECTED_TRUE_"+name);}
    private static void no(JSONObject o,String... names)throws Exception{for(String name:names)need(Boolean.FALSE.equals(o.get(name)),"LIVE_RECOVERY_EXPECTED_FALSE_"+name);}
    private static void bool(JSONObject o,String... names)throws Exception{for(String name:names)need(o.get(name) instanceof Boolean,"LIVE_RECOVERY_BOOLEAN_"+name);}
}
