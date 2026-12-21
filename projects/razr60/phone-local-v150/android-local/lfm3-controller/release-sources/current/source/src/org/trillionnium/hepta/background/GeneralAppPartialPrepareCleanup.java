package org.trillionnium.hepta.background;

import java.io.IOException;
import org.json.JSONArray;
import org.json.JSONObject;

/** Strict observations for the separate empty prepared-root interval.
 * JSON cannot construct a ProfileOwnedTask.PartialPrepareProof. The normal
 * App checker must still prove all workers/tasks/displays gone before journal
 * retirement; a successful socket receipt is never sufficient by itself. */
public final class GeneralAppPartialPrepareCleanup {
    public static final String ATTEMPT_SCHEMA="hepta.general-app-partial-prepare-cleanup-attempt.v1";
    static final String INTERVAL_SCHEMA="hepta.general-app-partial-prepare-cleanup.v1";
    private GeneralAppPartialPrepareCleanup(){}

    /** Pure observations of the broker's drained original objects. This type
     * grants no capability and is never decoded from a request or receipt. */
    static final class State {
        final boolean general,launchAttempted,dispatched,retired,closing,serving,creating,effecting,
                cleanupStarted,cleanupDrained,watchdogHeld,custodyUnknown,surfaceDetached,frameworkFrozen,
                originalOwner,originalPlatform,originalHandle,releaseAttempted;
        final int display;
        State(boolean general,boolean launchAttempted,boolean dispatched,boolean retired,boolean closing,
                boolean serving,boolean creating,boolean effecting,boolean cleanupStarted,boolean cleanupDrained,
                boolean watchdogHeld,boolean custodyUnknown,boolean surfaceDetached,boolean frameworkFrozen,
                boolean originalOwner,boolean originalPlatform,boolean originalHandle,boolean releaseAttempted,int display){
            this.general=general;this.launchAttempted=launchAttempted;this.dispatched=dispatched;
            this.retired=retired;this.closing=closing;this.serving=serving;this.creating=creating;this.effecting=effecting;
            this.cleanupStarted=cleanupStarted;this.cleanupDrained=cleanupDrained;this.watchdogHeld=watchdogHeld;
            this.custodyUnknown=custodyUnknown;this.surfaceDetached=surfaceDetached;this.frameworkFrozen=frameworkFrozen;
            this.originalOwner=originalOwner;this.originalPlatform=originalPlatform;this.originalHandle=originalHandle;
            this.releaseAttempted=releaseAttempted;this.display=display;
        }
        void require(boolean before)throws IOException{
            need(general&&launchAttempted&&!dispatched&&retired&&closing&&!serving&&!creating&&!effecting
                    &&cleanupStarted&&cleanupDrained&&watchdogHeld&&custodyUnknown&&surfaceDetached&&frameworkFrozen
                    &&originalOwner&&originalPlatform&&originalHandle&&display>1&&releaseAttempted!=before,
                    "PARTIAL_PREPARE_BROKER_NOT_QUIESCENT");
        }
    }

    public static void requireAttempt(JSONObject reply,GeneralAppContract.Lease lease,
            BrokerProtocol.RetainedCleanupRequest request,long now)throws Exception{
        GeneralAppContract.keys(reply,"schema","request","claimed","entered","finished","finished_elapsed_ms",
                "current_absence_verified","failure","interval","business_admission_restored",
                "business_deadline_extended","old_failure_rewritten","request_replayed","retirement_effects_attempted");
        need(ATTEMPT_SCHEMA.equals(reply.get("schema"))&&lease!=null&&lease.launchAttempted
                &&PublicProfileBusinessAbsenceRecovery.same(reply.getJSONObject("request"),new JSONObject(request.evidence())),
                "PARTIAL_PREPARE_ATTEMPT_BINDING");
        yes(reply,"claimed","entered","finished","current_absence_verified","retirement_effects_attempted");
        no(reply,"business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed");
        long finished=number(reply,"finished_elapsed_ms");
        need(reply.get("failure")==JSONObject.NULL&&finished>=request.started&&finished<request.deadline
                &&now>=finished&&now<request.deadline,"PARTIAL_PREPARE_ATTEMPT_FAILED_OR_LATE");
        JSONObject interval=reply.getJSONObject("interval");
        requireInterval(interval,lease.scope,lease.target,lease.json().getString("retained_nonce_sha256"),request,now);
        need(number(interval,"finished_elapsed_ms")<=finished&&lease.display>1
                &&number(interval,"display_id")==lease.display,"PARTIAL_PREPARE_ATTEMPT_DISPLAY_OR_CLOCK");
    }
    static void requireInterval(JSONObject p,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,
            String token,BrokerProtocol.RetainedCleanupRequest r,long now)throws Exception{
        GeneralAppContract.keys(p,"schema","task_id","generation","owner_uid","boot_count","target_sha256","scope_sha256",
                "token_sha256","request_id","request_started_elapsed_ms","deadline_elapsed_ms","started_elapsed_ms",
                "finished_elapsed_ms","display_id","root_task_id","prepared_before","original_history_sha256",
                "root_cookie_retained","actual_binder_retained","task_launch_attempted","dispatch_marked","start_accepted",
                "admission_irrevocably_retired","historical_unknown_preserved","old_cleanup_known","old_identity_unknown",
                "root_delete_attempted","leaf_remove_attempted","display_release_attempts","current_owned_display_absent",
                "current_root_absent","target_tasks_absent","target_recents_absent","physical_presentation_changed","before","after");
        need(scope!=null&&target!=null&&r!=null&&INTERVAL_SCHEMA.equals(p.get("schema"))
                &&scope.taskId.equals(p.get("task_id"))&&scope.generation.equals(p.get("generation"))
                &&number(p,"owner_uid")==scope.appUid&&number(p,"boot_count")==scope.bootCount
                &&target.sha256.equals(p.get("target_sha256"))&&scope.sha256.equals(p.get("scope_sha256"))
                &&token.equals(p.get("token_sha256"))&&r.requestId.equals(p.get("request_id"))
                &&scope.taskId.equals(r.taskId)&&scope.generation.equals(r.generation)
                &&scope.sha256.equals(r.scopeSha256)&&target.sha256.equals(r.targetSha256),
                "PARTIAL_PREPARE_INTERVAL_BINDING");
        long began=number(p,"started_elapsed_ms"),ended=number(p,"finished_elapsed_ms");
        long display=number(p,"display_id"),root=number(p,"root_task_id");
        need(number(p,"request_started_elapsed_ms")==r.started&&number(p,"deadline_elapsed_ms")==r.deadline
                &&r.deadline>r.started&&r.deadline-r.started<=BrokerProtocol.RetainedCleanupRequest.LIMIT_MS
                &&scope.expiresElapsedMs<=Long.MAX_VALUE-2000&&r.started>scope.expiresElapsedMs+2000
                &&began>=r.started&&ended>=began&&ended<=now&&now<r.deadline
                &&display>1&&display<=Integer.MAX_VALUE&&root>0&&root<=Integer.MAX_VALUE
                &&number(p,"display_release_attempts")==1&&p.get("prepared_before") instanceof Boolean
                &&p.get("physical_presentation_changed") instanceof Boolean
                &&ProfileIdentity.hash(p.getString("original_history_sha256")),
                "PARTIAL_PREPARE_INTERVAL_CLOCK_OR_STATE");
        yes(p,"root_cookie_retained","actual_binder_retained","task_launch_attempted","admission_irrevocably_retired",
                "historical_unknown_preserved","old_identity_unknown","current_owned_display_absent","current_root_absent",
                "target_tasks_absent","target_recents_absent");
        no(p,"dispatch_marked","start_accepted","old_cleanup_known","root_delete_attempted","leaf_remove_attempted");
        JSONArray before=p.getJSONArray("before"),after=p.getJSONArray("after");
        need(before.length()==2&&after.length()==2,"PARTIAL_PREPARE_SAMPLE_COUNT");
        long previous=began;
        for(int index=0;index<4;index++){
            JSONObject sample=index<2?before.getJSONObject(index):after.getJSONObject(index-2);
            requireSample(sample,target,display,root,began,ended,r.deadline,index<2);
            need(number(sample,"started_elapsed_ms")>=previous,"PARTIAL_PREPARE_SAMPLE_ORDER");
            previous=number(sample,"finished_elapsed_ms");
        }
        String outside=before.getJSONObject(0).getString("outside_sha256");
        for(JSONObject s:new JSONObject[]{before.getJSONObject(1),after.getJSONObject(0),after.getJSONObject(1)})
            need(outside.equals(s.getString("outside_sha256")),"PARTIAL_PREPARE_OUTSIDE_SAMPLE_CHANGED");
    }
    private static void requireSample(JSONObject s,ProfileInstallation target,long display,long root,
            long began,long ended,long deadline,boolean before)throws Exception{
        GeneralAppContract.keys(s,"started_elapsed_ms","finished_elapsed_ms","complete","target_sha256","target_user_id",
                "target_full_uid","display_id","root_task_id","root_present","root_children","current_owned_display_absent",
                "installation_before_after_same","target_tasks_absent","target_recents_absent","original_history_preserved",
                "physical_target_windows_absent","live_root_count","live_leaf_count","recents_sha256","outside_sha256");
        long a=number(s,"started_elapsed_ms"),b=number(s,"finished_elapsed_ms");
        need(a>=began&&b>=a&&b<=ended&&b<deadline&&b-a<1500,"PARTIAL_PREPARE_SAMPLE_STALE");
        need(target.sha256.equals(s.get("target_sha256"))&&number(s,"target_user_id")==target.profile.userId
                &&number(s,"target_full_uid")==target.fullUid&&number(s,"display_id")==display
                &&number(s,"root_task_id")==root&&number(s,"root_children")==0
                &&Boolean.valueOf(before).equals(s.get("root_present"))
                &&Boolean.valueOf(!before).equals(s.get("current_owned_display_absent")),
                "PARTIAL_PREPARE_SAMPLE_TARGET_OR_ROOT");
        yes(s,"complete","installation_before_after_same","target_tasks_absent","target_recents_absent",
                "original_history_preserved","physical_target_windows_absent");
        for(String key:new String[]{"live_root_count","live_leaf_count"})
            need(number(s,key)>=0&&number(s,key)<=65536,"PARTIAL_PREPARE_SAMPLE_TASK_BOUND");
        for(String key:new String[]{"recents_sha256","outside_sha256"})
            need(ProfileIdentity.hash(s.getString(key)),"PARTIAL_PREPARE_SAMPLE_HASH");
    }
    private static long number(JSONObject j,String key)throws Exception{return GeneralAppContract.number(j,key);}
    private static void yes(JSONObject j,String... keys)throws Exception{
        for(String key:keys)need(Boolean.TRUE.equals(j.get(key)),"PARTIAL_PREPARE_TRUE_FLAG");
    }
    private static void no(JSONObject j,String... keys)throws Exception{
        for(String key:keys)need(Boolean.FALSE.equals(j.get(key)),"PARTIAL_PREPARE_FALSE_FLAG");
    }
    private static void need(boolean value,String error)throws IOException{if(!value)throw new IOException(error);}
}
