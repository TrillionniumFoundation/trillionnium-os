package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import org.json.JSONObject;

/** A distinct, once-only retirement of the broker's original returned display.
 * It never launches a task, deletes a task/root, signals a process, resets a
 * historical refusal, or turns a serialized receipt into an owned capability.
 * The existing no-effect absence protocol runs AFTER the one release returns. */
public final class GeneralAppUnlaunchedDisplayRetirement {
    public static final String ATTEMPT_SCHEMA="hepta.general-app-unlaunched-display-retirement-attempt.v1";
    private static final String INTERVAL_SCHEMA="hepta.general-app-unlaunched-display-retirement.v1";
    private final BrokerProtocol.Config config;
    private final ProfileDisplayCustody custody;
    private final GeneralAppRetainedAbsence absence;
    private final LongSupplier clock;
    private final AtomicBoolean entered=new AtomicBoolean();
    private volatile Proof completed;
    private boolean releaseAttempted,releaseReturned;
    private long releaseStarted,releaseEnded;
    GeneralAppUnlaunchedDisplayRetirement(BrokerProtocol.Config config,ProfileDisplayCustody custody,
            GeneralAppRetainedAbsence absence,LongSupplier clock){
        if(config==null||!config.generalAppLease||config.publicOwnGroupScope==null||config.profileTarget==null
                ||config.retainedCleanupTokenSha256==null||custody==null||absence==null||clock==null)
            throw new IllegalArgumentException("UNLAUNCHED_RETIREMENT_OWNER_REQUIRED");
        this.config=config;this.custody=custody;this.absence=absence;this.clock=clock;
    }
    interface ApiEntry {
        void beforeCall()throws Exception;
        void returned()throws Exception;
    }
    interface Probe {
        GeneralAppRetainedAbsence.State state()throws Exception;
        /** Rechecks captured original references, actual frozen framework
         * identity, detached/drained surface and all broker retirement gates. */
        void requireOriginal(boolean before)throws Exception;
        String originalHistorySha256()throws Exception;
        JSONObject sampleBefore(long deadline)throws Exception;
        void requireSameBeforeHistory()throws Exception;
        void pause()throws Exception;
        /** Must call entry.beforeCall immediately before the original VD API,
         * and entry.returned immediately after that API returns. */
        void releaseOriginalHandle(long sampleStarted,long deadline,ApiEntry entry)throws Exception;
        GeneralAppRetainedAbsence.Proof observeAfter(BrokerProtocol.RetainedCleanupRequest request)throws Exception;
    }
    static final class Proof {
        private final GeneralAppUnlaunchedDisplayRetirement owner;
        private final BrokerProtocol.RetainedCleanupRequest request;
        private final GeneralAppRetainedAbsence.Proof absence;
        private final String interval;
        private Proof(GeneralAppUnlaunchedDisplayRetirement owner,BrokerProtocol.RetainedCleanupRequest request,
                GeneralAppRetainedAbsence.Proof absence,JSONObject interval){
            this.owner=owner;this.request=request;this.absence=absence;this.interval=interval.toString();
        }
        JSONObject evidence()throws Exception{return new JSONObject(interval);}
        void requireRequest(BrokerProtocol.RetainedCleanupRequest expected)throws IOException{
            need(request==expected,"UNLAUNCHED_RETIREMENT_REQUEST_CHANGED");
        }
    }
    synchronized boolean releaseAttempted(){return releaseAttempted;}
    synchronized boolean releaseReturned(){return releaseReturned;}
    synchronized String dispatchState(){
        if(completed!=null)return "CURRENT_ABSENCE_VERIFIED";
        return releaseReturned?"RELEASE_RETURNED_ABSENCE_UNKNOWN":
                releaseAttempted?"RELEASE_DISPATCHED_OUTCOME_UNKNOWN":"NOT_DISPATCHED";
    }
    GeneralAppRetainedAbsence.Proof completedAbsence(Proof proof)throws IOException{
        need(proof!=null&&proof==completed&&proof.owner==this&&absence.owns(custody,proof.absence),
                "UNLAUNCHED_RETIREMENT_LIVE_PROOF_MISSING");
        return proof.absence;
    }
    Proof retire(final BrokerProtocol.RetainedCleanupRequest request,final Probe probe)throws Exception{
        need(request!=null&&probe!=null&&entered.compareAndSet(false,true),"UNLAUNCHED_RETIREMENT_ALREADY_ENTERED");
        final long began=clock.getAsLong();request.authenticate(config,config.ownerUid,began);
        final GeneralAppRetainedAbsence.State origin=probe.state();
        requireState(origin,true);probe.requireOriginal(true);
        final String history=probe.originalHistorySha256();
        need(ProfileIdentity.hash(history),"UNLAUNCHED_RETIREMENT_HISTORY_IDENTITY");
        JSONObject first=probe.sampleBefore(request.deadline);
        requireBefore(first,config.profileTarget,origin.display,began,clock.getAsLong(),request.deadline);
        requireCurrent(probe,origin,history,true,request.deadline);
        probe.pause();
        final JSONObject last=probe.sampleBefore(request.deadline);
        requireBefore(last,config.profileTarget,origin.display,began,clock.getAsLong(),request.deadline);
        need(number(first,"finished_elapsed_ms")<=number(last,"started_elapsed_ms"),"UNLAUNCHED_RETIREMENT_SAMPLE_ORDER");
        probe.requireSameBeforeHistory();
        requireCurrent(probe,origin,history,true,request.deadline);
        final long finalSampleStarted=number(last,"started_elapsed_ms");
        requireFresh(finalSampleStarted,request.deadline);
        probe.releaseOriginalHandle(finalSampleStarted,request.deadline,new ApiEntry(){
            public void beforeCall()throws Exception{
                requireCurrent(probe,origin,history,true,request.deadline);
                requireFresh(finalSampleStarted,request.deadline);
                synchronized(GeneralAppUnlaunchedDisplayRetirement.this){
                    need(!releaseAttempted,"UNLAUNCHED_RETIREMENT_RELEASE_REPLAY");
                    long now=clock.getAsLong();
                    need(now>=finalSampleStarted&&now<request.deadline&&now-finalSampleStarted<1500,"UNLAUNCHED_RETIREMENT_CENSUS_STALE");
                    releaseStarted=now;releaseAttempted=true;
                }
            }
            public void returned()throws Exception{
                synchronized(GeneralAppUnlaunchedDisplayRetirement.this){
                    need(releaseAttempted&&!releaseReturned,"UNLAUNCHED_RETIREMENT_RETURN_WITHOUT_CALL");
                    releaseEnded=clock.getAsLong();releaseReturned=true;
                }
            }
        });
        need(releaseAttempted()&&releaseReturned(),"UNLAUNCHED_RETIREMENT_API_RETURN_UNKNOWN");
        requireCurrent(probe,origin,history,false,request.deadline);
        GeneralAppRetainedAbsence.Proof current=probe.observeAfter(request);
        need(current!=null&&absence.owns(custody,current),"UNLAUNCHED_RETIREMENT_ABSENCE_OWNER");
        current.requireRequest(request);
        requireCurrent(probe,origin,history,false,request.deadline);
        long ended=clock.getAsLong();
        JSONObject interval=new JSONObject().put("schema",INTERVAL_SCHEMA)
                .put("task_id",config.publicOwnGroupScope.taskId).put("generation",config.generation)
                .put("owner_uid",config.ownerUid).put("boot_count",config.publicOwnGroupScope.bootCount)
                .put("target_sha256",config.profileTarget.sha256).put("scope_sha256",config.publicOwnGroupScope.sha256)
                .put("token_sha256",config.retainedCleanupTokenSha256).put("request_id",request.requestId)
                .put("request_started_elapsed_ms",request.started).put("deadline_elapsed_ms",request.deadline)
                .put("started_elapsed_ms",began).put("finished_elapsed_ms",ended).put("display_id",origin.display)
                .put("original_history_sha256",history).put("original_returned_handle_retained",true)
                .put("framework_identity_frozen",true).put("task_launch_attempted",false).put("request_dispatched",false)
                .put("root_delete_attempted",false).put("leaf_remove_attempted",false).put("process_signal_attempted",false)
                .put("display_release_attempts",1).put("release_started_elapsed_ms",releaseStarted)
                .put("release_returned_elapsed_ms",releaseEnded).put("historical_unknown_preserved",true)
                .put("business_admission_restored",false).put("before_first",first).put("before_last",last)
                .put("current_absence",current.evidence());
        requireInterval(interval,config.publicOwnGroupScope,config.profileTarget,config.retainedCleanupTokenSha256,request,ended);
        Proof proof=new Proof(this,request,current,interval);completed=proof;return proof;
    }
    private void requireFresh(long began,long deadline)throws IOException{
        long now=clock.getAsLong();
        need(now>=began&&now<deadline&&now-began<1500,"UNLAUNCHED_RETIREMENT_CENSUS_STALE");
    }
    private static void requireState(GeneralAppRetainedAbsence.State state,boolean before)throws IOException{
        need(state!=null,"UNLAUNCHED_RETIREMENT_STATE_MISSING");state.require(false);
        need(state.display>1&&state.releaseAttempted!=before,"UNLAUNCHED_RETIREMENT_DISPATCH_STATE");
    }
    private void requireCurrent(Probe probe,GeneralAppRetainedAbsence.State origin,String history,
            boolean before,long deadline)throws Exception{
        GeneralAppRetainedAbsence.State current=probe.state();requireState(current,before);
        need(origin.display==current.display&&history.equals(probe.originalHistorySha256()),
                "UNLAUNCHED_RETIREMENT_ORIGIN_CHANGED");
        probe.requireOriginal(before);
        need(clock.getAsLong()<deadline,"UNLAUNCHED_RETIREMENT_DEADLINE");
    }
    /** Observation only. Even a valid reply cannot retire a journal; the
     * unchanged independent RecoveryMain must still prove every resource gone. */
    public static void requireAttempt(JSONObject reply,GeneralAppContract.Lease lease,
            BrokerProtocol.RetainedCleanupRequest request,long now)throws Exception{
        GeneralAppContract.keys(reply,"schema","request","claimed","entered","finished","finished_elapsed_ms",
                "current_absence_verified","failure","interval","business_admission_restored","business_deadline_extended",
                "old_failure_rewritten","request_replayed","retirement_effects_attempted","display_release_returned","dispatch_state");
        need(lease!=null&&lease.spawned&&!lease.launchAttempted&&lease.display>1
                &&ATTEMPT_SCHEMA.equals(reply.get("schema"))
                &&PublicProfileBusinessAbsenceRecovery.same(reply.getJSONObject("request"),new JSONObject(request.evidence())),
                "UNLAUNCHED_RETIREMENT_ATTEMPT_BINDING");
        yes(reply,"claimed","entered","finished","current_absence_verified","retirement_effects_attempted","display_release_returned");
        no(reply,"business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed");
        long finished=number(reply,"finished_elapsed_ms");
        need(reply.get("failure")==JSONObject.NULL&&"CURRENT_ABSENCE_VERIFIED".equals(reply.get("dispatch_state"))
                &&finished>=request.started&&finished<=now&&now<request.deadline,"UNLAUNCHED_RETIREMENT_ATTEMPT_FAILED_OR_LATE");
        JSONObject interval=reply.getJSONObject("interval");
        requireInterval(interval,lease.scope,lease.target,lease.json().getString("retained_nonce_sha256"),request,now);
        need(number(interval,"display_id")==lease.display&&number(interval,"finished_elapsed_ms")<=finished,
                "UNLAUNCHED_RETIREMENT_ATTEMPT_DISPLAY_OR_CLOCK");
    }
    static void requireInterval(JSONObject p,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,String token,
            BrokerProtocol.RetainedCleanupRequest request,long now)throws Exception{
        GeneralAppContract.keys(p,"schema","task_id","generation","owner_uid","boot_count","target_sha256","scope_sha256","token_sha256",
                "request_id","request_started_elapsed_ms","deadline_elapsed_ms","started_elapsed_ms","finished_elapsed_ms","display_id",
                "original_history_sha256","original_returned_handle_retained","framework_identity_frozen","task_launch_attempted",
                "request_dispatched","root_delete_attempted","leaf_remove_attempted","process_signal_attempted","display_release_attempts",
                "release_started_elapsed_ms","release_returned_elapsed_ms","historical_unknown_preserved","business_admission_restored",
                "before_first","before_last","current_absence");
        need(scope!=null&&target!=null&&request!=null&&INTERVAL_SCHEMA.equals(p.get("schema"))
                &&scope.taskId.equals(p.get("task_id"))&&scope.generation.equals(p.get("generation"))
                &&number(p,"owner_uid")==scope.appUid&&number(p,"boot_count")==scope.bootCount
                &&target.sha256.equals(p.get("target_sha256"))&&scope.sha256.equals(p.get("scope_sha256"))
                &&token.equals(p.get("token_sha256"))&&request.requestId.equals(p.get("request_id")),
                "UNLAUNCHED_RETIREMENT_INTERVAL_BINDING");
        long began=number(p,"started_elapsed_ms"),ended=number(p,"finished_elapsed_ms"),display=number(p,"display_id");
        long call=number(p,"release_started_elapsed_ms"),returned=number(p,"release_returned_elapsed_ms");
        need(number(p,"request_started_elapsed_ms")==request.started&&number(p,"deadline_elapsed_ms")==request.deadline
                &&began>=request.started&&call>=began&&returned>=call&&ended>=returned&&ended<=now&&now<request.deadline
                &&display>1&&display<=Integer.MAX_VALUE&&number(p,"display_release_attempts")==1
                &&ProfileIdentity.hash(p.getString("original_history_sha256")),"UNLAUNCHED_RETIREMENT_INTERVAL_CLOCK");
        yes(p,"original_returned_handle_retained","framework_identity_frozen","historical_unknown_preserved");
        no(p,"task_launch_attempted","request_dispatched","root_delete_attempted","leaf_remove_attempted","process_signal_attempted","business_admission_restored");
        JSONObject first=p.getJSONObject("before_first"),last=p.getJSONObject("before_last"),after=p.getJSONObject("current_absence");
        requireBefore(first,target,display,began,call,request.deadline);
        requireBefore(last,target,display,began,call,request.deadline);
        need(number(first,"finished_elapsed_ms")<=number(last,"started_elapsed_ms")
                &&call-number(last,"started_elapsed_ms")<1500,"UNLAUNCHED_RETIREMENT_FINAL_SAMPLE_STALE");
        GeneralAppRetainedAbsence.requireInterval(after,scope,target,token,request,now);
        need(number(after,"started_elapsed_ms")>=returned&&number(after,"finished_elapsed_ms")<=ended
                &&number(after,"recorded_display_id")==display&&Boolean.TRUE.equals(after.get("original_display_release_attempted"))
                &&p.get("original_history_sha256").equals(after.get("original_history_sha256")),
                "UNLAUNCHED_RETIREMENT_AFTER_JOIN");
    }
    private static void requireBefore(JSONObject s,ProfileInstallation target,long display,long began,long ended,long deadline)throws Exception{
        GeneralAppContract.keys(s,"started_elapsed_ms","finished_elapsed_ms","complete","target_sha256","target_user_id","target_full_uid",
                "installation_before_after_same","live_root_count","live_leaf_count","live_sha256","target_tasks_absent","recents_sha256",
                "target_recents_absent","original_history_preserved","display_count","display_sha256","include_disabled_displays",
                "display_id","current_owned_display_present","owned_display_tasks_absent","physical_target_windows_absent","physical");
        long a=number(s,"started_elapsed_ms"),b=number(s,"finished_elapsed_ms");
        need(a>=began&&b>=a&&b<=ended&&b<deadline&&b-a<1500,"UNLAUNCHED_RETIREMENT_SAMPLE_STALE");
        need(target.sha256.equals(s.get("target_sha256"))&&number(s,"target_user_id")==target.profile.userId
                &&number(s,"target_full_uid")==target.fullUid&&number(s,"display_id")==display,
                "UNLAUNCHED_RETIREMENT_SAMPLE_TARGET");
        yes(s,"complete","installation_before_after_same","target_tasks_absent","target_recents_absent","original_history_preserved",
                "include_disabled_displays","current_owned_display_present","owned_display_tasks_absent","physical_target_windows_absent");
        for(String k:new String[]{"live_root_count","live_leaf_count"})need(number(s,k)>=0&&number(s,k)<=65536,"UNLAUNCHED_RETIREMENT_TASK_BOUND");
        need(number(s,"display_count")>=3&&number(s,"display_count")<=256,"UNLAUNCHED_RETIREMENT_DISPLAY_BOUND");
        for(String k:new String[]{"live_sha256","recents_sha256","display_sha256"})need(ProfileIdentity.hash(s.getString(k)),"UNLAUNCHED_RETIREMENT_SAMPLE_HASH");
        JSONObject physical=s.getJSONObject("physical");GeneralAppContract.keys(physical,"0","1");
        need(ProfileIdentity.hash(physical.getString("0"))&&ProfileIdentity.hash(physical.getString("1")),"UNLAUNCHED_RETIREMENT_PHYSICAL");
    }
    private static long number(JSONObject j,String k)throws Exception{return GeneralAppContract.number(j,k);}
    private static void yes(JSONObject j,String... keys)throws Exception{for(String k:keys)need(Boolean.TRUE.equals(j.get(k)),"UNLAUNCHED_RETIREMENT_TRUE_FLAG");}
    private static void no(JSONObject j,String... keys)throws Exception{for(String k:keys)need(Boolean.FALSE.equals(j.get(k)),"UNLAUNCHED_RETIREMENT_FALSE_FLAG");}
    private static void need(boolean value,String reason)throws IOException{if(!value)throw new IOException(reason);}
}
