package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import org.json.JSONObject;

/** Separate current absence of a never-launched General custodian. No display,
 * task, input, process-signal or historical-result mutation is available here.
 * Only this live owner can create Proof; JSON validation never creates one. */
public final class GeneralAppRetainedAbsence {
    public static final String ATTEMPT_SCHEMA="hepta.general-app-retained-absence-attempt.v1";
    private static final String INTERVAL_SCHEMA="hepta.general-app-unlaunched-current-absence.v1";
    private final BrokerProtocol.Config config;
    private final ProfileDisplayCustody custody;
    private final LongSupplier clock;
    private final AtomicBoolean entered=new AtomicBoolean();
    private volatile Proof completed;
    GeneralAppRetainedAbsence(BrokerProtocol.Config config,ProfileDisplayCustody custody,LongSupplier clock){
        if(config==null||!config.generalAppLease||config.publicOwnGroupScope==null||config.profileTarget==null
                ||config.retainedCleanupTokenSha256==null||custody==null||clock==null)
            throw new IllegalArgumentException("GENERAL_ABSENCE_OWNER_REQUIRED");
        this.config=config;this.custody=custody;this.clock=clock;
    }
    static final class State {
        final boolean retired,closing,serving,creating,effecting,cleanupFinished,taskAbsent,launchAbsent,
                platformAbsent,custodyUnknown,handleMatches,surfaceIdle,surfaceSealed,historyPresent,releaseAttempted;
        final int display;
        State(boolean retired,boolean closing,boolean serving,boolean creating,boolean effecting,
                boolean cleanupFinished,boolean taskAbsent,boolean launchAbsent,boolean platformAbsent,
                boolean custodyUnknown,boolean handleMatches,boolean surfaceIdle,boolean surfaceSealed,
                boolean historyPresent,int display,boolean releaseAttempted){
            this.retired=retired;this.closing=closing;this.serving=serving;this.creating=creating;this.effecting=effecting;
            this.cleanupFinished=cleanupFinished;this.taskAbsent=taskAbsent;this.launchAbsent=launchAbsent;
            this.platformAbsent=platformAbsent;this.custodyUnknown=custodyUnknown;this.handleMatches=handleMatches;
            this.surfaceIdle=surfaceIdle;this.surfaceSealed=surfaceSealed;this.historyPresent=historyPresent;
            this.display=display;this.releaseAttempted=releaseAttempted;
        }
        void require(boolean sealed)throws IOException{
            need(retired&&closing&&!serving&&!creating&&!effecting&&cleanupFinished&&taskAbsent&&launchAbsent
                    &&platformAbsent&&custodyUnknown&&handleMatches&&surfaceIdle&&historyPresent
                    &&(!sealed||surfaceSealed)&&(display==-1||display>1),"GENERAL_ABSENCE_NOT_QUIESCENT");
        }
        void sameOrigin(State other)throws IOException{
            need(other!=null&&display==other.display&&releaseAttempted==other.releaseAttempted,
                    "GENERAL_ABSENCE_ORIGINAL_STATE_CHANGED");
        }
    }
    interface Probe {
        State state()throws Exception;
        String originalHistorySha256()throws Exception;
        /** Full display-absence preflight, then seal the same original surface
         * retirement object. An already claimed worker causes refusal. */
        void sealAfterDisplayAbsence(long deadline)throws Exception;
        JSONObject sample(long deadline)throws Exception;
        void requireSameHistory()throws Exception;
        void pause()throws Exception;
    }
    static final class Proof {
        private final GeneralAppRetainedAbsence owner;
        private final BrokerProtocol.RetainedCleanupRequest request;
        private final String interval;
        private Proof(GeneralAppRetainedAbsence owner,BrokerProtocol.RetainedCleanupRequest request,JSONObject interval){
            this.owner=owner;this.request=request;this.interval=interval.toString();
        }
        JSONObject evidence()throws Exception{return new JSONObject(interval);}
        void requireRequest(BrokerProtocol.RetainedCleanupRequest expected)throws IOException{
            need(request==expected,"GENERAL_ABSENCE_REQUEST_CHANGED");
        }
    }
    boolean owns(ProfileDisplayCustody expected,Proof proof){
        return expected==custody&&proof!=null&&proof==completed&&proof.owner==this;
    }
    Proof observe(BrokerProtocol.RetainedCleanupRequest request,Probe probe)throws Exception{
        need(request!=null&&probe!=null&&entered.compareAndSet(false,true),"GENERAL_ABSENCE_ALREADY_ENTERED");
        long began=clock.getAsLong();request.authenticate(config,config.ownerUid,began);
        State origin=probe.state();origin.require(false);
        String history=probe.originalHistorySha256();need(ProfileIdentity.hash(history),"GENERAL_ABSENCE_HISTORY_IDENTITY");
        probe.sealAfterDisplayAbsence(request.deadline);
        requireCurrent(probe,origin,history,request.deadline);
        JSONObject first=probe.sample(request.deadline);
        requireSample(first,config.publicOwnGroupScope,config.profileTarget,began,clock.getAsLong(),request.deadline);
        requireCurrent(probe,origin,history,request.deadline);
        probe.pause();
        JSONObject last=probe.sample(request.deadline);
        requireSample(last,config.publicOwnGroupScope,config.profileTarget,began,clock.getAsLong(),request.deadline);
        need(number(first,"finished_elapsed_ms")<=number(last,"started_elapsed_ms"),
                "GENERAL_ABSENCE_SAMPLE_ORDER");
        need(first.getJSONObject("physical").toString().equals(last.getJSONObject("physical").toString()),
                "GENERAL_ABSENCE_PHYSICAL_CHANGED");
        probe.requireSameHistory();
        requireCurrent(probe,origin,history,request.deadline);
        long ended=clock.getAsLong();need(ended>=began&&ended<request.deadline,"GENERAL_ABSENCE_DEADLINE");
        JSONObject interval=new JSONObject().put("schema",INTERVAL_SCHEMA).put("task_id",config.publicOwnGroupScope.taskId)
                .put("generation",config.generation).put("owner_uid",config.ownerUid)
                .put("boot_count",config.publicOwnGroupScope.bootCount).put("target_sha256",config.profileTarget.sha256)
                .put("scope_sha256",config.publicOwnGroupScope.sha256).put("token_sha256",config.retainedCleanupTokenSha256)
                .put("request_id",request.requestId).put("request_started_elapsed_ms",request.started)
                .put("deadline_elapsed_ms",request.deadline).put("started_elapsed_ms",began).put("finished_elapsed_ms",ended)
                .put("recorded_display_id",origin.display).put("original_display_release_attempted",origin.releaseAttempted)
                .put("original_history_sha256",history).put("admission_irrevocably_retired",true)
                .put("original_task_object_absent",true).put("task_launch_attempted",false)
                .put("future_surface_calls_sealed",true).put("retirement_effects_attempted",false)
                .put("historical_unknown_preserved",true).put("before",first).put("after",last);
        requireInterval(interval,config.publicOwnGroupScope,config.profileTarget,config.retainedCleanupTokenSha256,
                request,ended);
        Proof proof=new Proof(this,request,interval);completed=proof;return proof;
    }
    private void requireCurrent(Probe probe,State origin,String history,long deadline)throws Exception{
        State state=probe.state();state.require(true);origin.sameOrigin(state);
        need(history.equals(probe.originalHistorySha256()),"GENERAL_ABSENCE_ORIGINAL_HISTORY_CHANGED");
        need(clock.getAsLong()<deadline,"GENERAL_ABSENCE_DEADLINE");
    }
    /** App-side validation is observation only. The unchanged independent
     * GeneralAppRecoveryMain still must prove the broker itself is gone. */
    public static void requireAttempt(JSONObject reply,GeneralAppContract.Lease lease,
            BrokerProtocol.RetainedCleanupRequest request,long now)throws Exception{
        GeneralAppContract.keys(reply,"schema","request","claimed","entered","finished","finished_elapsed_ms",
                "current_absence_verified","failure","interval","business_admission_restored",
                "business_deadline_extended","old_failure_rewritten","request_replayed","retirement_effects_attempted");
        need(ATTEMPT_SCHEMA.equals(reply.get("schema"))&&!lease.launchAttempted
                &&PublicProfileBusinessAbsenceRecovery.same(reply.getJSONObject("request"),new JSONObject(request.evidence())),
                "GENERAL_ABSENCE_ATTEMPT_BINDING");
        yes(reply,"claimed","entered","finished","current_absence_verified");
        no(reply,"business_admission_restored","business_deadline_extended","old_failure_rewritten",
                "request_replayed","retirement_effects_attempted");
        need(reply.get("failure")==JSONObject.NULL&&number(reply,"finished_elapsed_ms")>=request.started
                &&number(reply,"finished_elapsed_ms")<request.deadline&&now<request.deadline,
                "GENERAL_ABSENCE_ATTEMPT_FAILED_OR_LATE");
        JSONObject interval=reply.getJSONObject("interval");
        requireInterval(interval,lease.scope,lease.target,lease.json().getString("retained_nonce_sha256"),request,now);
        need(number(interval,"finished_elapsed_ms")<=number(reply,"finished_elapsed_ms")
                &&(lease.display==-1||number(interval,"recorded_display_id")==lease.display),
                "GENERAL_ABSENCE_ATTEMPT_DISPLAY_OR_CLOCK");
    }
    private static void requireInterval(JSONObject p,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,
            String token,BrokerProtocol.RetainedCleanupRequest r,long now)throws Exception{
        GeneralAppContract.keys(p,"schema","task_id","generation","owner_uid","boot_count","target_sha256","scope_sha256",
                "token_sha256","request_id","request_started_elapsed_ms","deadline_elapsed_ms","started_elapsed_ms",
                "finished_elapsed_ms","recorded_display_id","original_display_release_attempted","original_history_sha256",
                "admission_irrevocably_retired","original_task_object_absent","task_launch_attempted",
                "future_surface_calls_sealed","retirement_effects_attempted","historical_unknown_preserved","before","after");
        need(INTERVAL_SCHEMA.equals(p.get("schema"))&&scope.taskId.equals(p.get("task_id"))
                &&scope.generation.equals(p.get("generation"))&&number(p,"owner_uid")==scope.appUid
                &&number(p,"boot_count")==scope.bootCount&&target.sha256.equals(p.get("target_sha256"))
                &&scope.sha256.equals(p.get("scope_sha256"))&&token.equals(p.get("token_sha256"))
                &&r.requestId.equals(p.get("request_id"))&&scope.taskId.equals(r.taskId)&&scope.generation.equals(r.generation)
                &&scope.sha256.equals(r.scopeSha256)&&target.sha256.equals(r.targetSha256),
                "GENERAL_ABSENCE_INTERVAL_BINDING");
        long began=number(p,"started_elapsed_ms"),ended=number(p,"finished_elapsed_ms"),d=number(p,"recorded_display_id");
        need(number(p,"request_started_elapsed_ms")==r.started&&number(p,"deadline_elapsed_ms")==r.deadline
                &&r.deadline>r.started&&r.deadline-r.started<=BrokerProtocol.RetainedCleanupRequest.LIMIT_MS
                &&scope.expiresElapsedMs<=Long.MAX_VALUE-2000&&r.started>scope.expiresElapsedMs+2000
                &&began>=r.started&&ended>=began&&ended<=now&&ended<r.deadline
                &&(d==-1||d>1)&&p.get("original_display_release_attempted") instanceof Boolean
                &&ProfileIdentity.hash(p.getString("original_history_sha256")),"GENERAL_ABSENCE_INTERVAL_CLOCK_OR_STATE");
        yes(p,"admission_irrevocably_retired","original_task_object_absent","future_surface_calls_sealed","historical_unknown_preserved");
        no(p,"task_launch_attempted","retirement_effects_attempted");
        JSONObject first=p.getJSONObject("before"),last=p.getJSONObject("after");
        requireSample(first,scope,target,began,ended,r.deadline);requireSample(last,scope,target,began,ended,r.deadline);
        need(number(first,"finished_elapsed_ms")<=number(last,"started_elapsed_ms")
                &&first.getJSONObject("physical").toString().equals(last.getJSONObject("physical").toString()),
                "GENERAL_ABSENCE_SAMPLE_PAIR");
    }
    private static void requireSample(JSONObject s,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,
            long begin,long finish,long deadline)throws Exception{
        GeneralAppContract.keys(s,"started_elapsed_ms","finished_elapsed_ms","complete","target_sha256","target_user_id",
                "target_full_uid","installation_before_after_same","live_root_count","live_leaf_count","live_sha256",
                "target_tasks_absent","recents_sha256","target_recents_absent","original_history_preserved",
                "display_count","display_sha256","include_disabled_displays","exact_display_name_absent",
                "recorded_display_id_absent","physical_target_windows_absent","physical");
        long a=number(s,"started_elapsed_ms"),b=number(s,"finished_elapsed_ms");
        need(a>=begin&&b>=a&&b<=finish&&b<deadline&&b-a<1500,"GENERAL_ABSENCE_SAMPLE_STALE");
        need(target.sha256.equals(s.get("target_sha256"))&&number(s,"target_user_id")==target.profile.userId
                &&number(s,"target_full_uid")==target.fullUid&&scope.targetUserId==target.profile.userId,
                "GENERAL_ABSENCE_SAMPLE_TARGET");
        yes(s,"complete","installation_before_after_same","target_tasks_absent","target_recents_absent",
                "original_history_preserved","include_disabled_displays","exact_display_name_absent",
                "recorded_display_id_absent","physical_target_windows_absent");
        for(String key:new String[]{"live_root_count","live_leaf_count"})need(number(s,key)>=0&&number(s,key)<=65536,
                "GENERAL_ABSENCE_SAMPLE_TASK_BOUND");
        need(number(s,"display_count")>=2&&number(s,"display_count")<=256,"GENERAL_ABSENCE_SAMPLE_DISPLAY_BOUND");
        for(String key:new String[]{"live_sha256","recents_sha256","display_sha256"})
            need(ProfileIdentity.hash(s.getString(key)),"GENERAL_ABSENCE_SAMPLE_HASH");
        JSONObject physical=s.getJSONObject("physical");GeneralAppContract.keys(physical,"0","1");
        need(ProfileIdentity.hash(physical.getString("0"))&&ProfileIdentity.hash(physical.getString("1")),
                "GENERAL_ABSENCE_PHYSICAL_IDENTITY");
    }
    private static long number(JSONObject j,String key)throws Exception{return GeneralAppContract.number(j,key);}
    private static void yes(JSONObject j,String... keys)throws Exception{for(String key:keys)need(Boolean.TRUE.equals(j.get(key)),"GENERAL_ABSENCE_TRUE_FLAG");}
    private static void no(JSONObject j,String... keys)throws Exception{for(String key:keys)need(Boolean.FALSE.equals(j.get(key)),"GENERAL_ABSENCE_FALSE_FLAG");}
    private static void need(boolean value,String error)throws IOException{if(!value)throw new IOException(error);}
}

