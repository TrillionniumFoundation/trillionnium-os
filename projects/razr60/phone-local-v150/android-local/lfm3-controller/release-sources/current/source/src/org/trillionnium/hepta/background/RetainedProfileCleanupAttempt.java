package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** One authenticated cleanup interval. This object has no launch/input API and
 * never resets either the business deadline or the original failure receipts. */
final class RetainedProfileCleanupAttempt {
    interface Work {ProfileOwnedTask.RetainedCleanupProof run(long deadline)throws Exception;}
    interface GeneralWork {GeneralAppRetainedAbsence.Proof run(BrokerProtocol.RetainedCleanupRequest request)throws Exception;}
    interface PartialPrepareWork {ProfileOwnedTask.PartialPrepareProof run(BrokerProtocol.RetainedCleanupRequest request)throws Exception;}
    private ProfileOwnedTask.PartialPrepareProof partialPrepareProof;
    private boolean partialPrepareAttempt;
    private final BrokerProtocol.Config config;
    private final LongSupplier clock;
    private BrokerProtocol.RetainedCleanupRequest request;
    private ProfileOwnedTask.RetainedCleanupProof proof;
    private GeneralAppRetainedAbsence.Proof generalProof;
    private boolean generalAttempt;
    private boolean entered,finished;
    private String failure;
    private long finishedAt;
    RetainedProfileCleanupAttempt(BrokerProtocol.Config config,LongSupplier clock){
        if(config==null||clock==null)throw new IllegalArgumentException("RETAINED_CLEANUP_ATTEMPT_ARGUMENTS");
        this.config=config;this.clock=clock;
    }

    interface UnlaunchedRetirementWork {
        GeneralAppUnlaunchedDisplayRetirement.Proof run(BrokerProtocol.RetainedCleanupRequest request)throws Exception;
    }
    private GeneralAppUnlaunchedDisplayRetirement unlaunchedRetirementOwner;
    private GeneralAppUnlaunchedDisplayRetirement.Proof unlaunchedRetirementProof;
    void runUnlaunchedRetirement(GeneralAppUnlaunchedDisplayRetirement owner,UnlaunchedRetirementWork work)throws Exception{
        final BrokerProtocol.RetainedCleanupRequest exact;
        synchronized(this){
            if(request==null||entered||owner==null||work==null)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_ALREADY_ENTERED");
            entered=true;unlaunchedRetirementOwner=owner;exact=request;
        }
        try{
            if(clock.getAsLong()>=exact.deadline)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_DEADLINE");
            GeneralAppUnlaunchedDisplayRetirement.Proof result=work.run(exact);
            if(result==null)throw new BrokerProtocol.Refusal("UNLAUNCHED_RETIREMENT_PROOF_MISSING");
            result.requireRequest(exact);owner.completedAbsence(result).requireRequest(exact);
            synchronized(this){
                long completedAt=clock.getAsLong();
                if(completedAt>=exact.deadline)throw new BrokerProtocol.Refusal("UNLAUNCHED_RETIREMENT_PROOF_LATE");
                unlaunchedRetirementProof=result;finishedAt=completedAt;finished=true;
            }
        }catch(Exception error){
            synchronized(this){failure=error.getMessage()==null?error.getClass().getSimpleName():error.getMessage();}
            throw error;
        }finally{synchronized(this){if(!finished){finishedAt=clock.getAsLong();finished=true;}}}
    }
    private Map<String,Object> unlaunchedRetirementEvidence(){
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema",GeneralAppUnlaunchedDisplayRetirement.ATTEMPT_SCHEMA);
        value.put("request",request==null?null:request.evidence());value.put("claimed",request!=null);
        value.put("entered",entered);value.put("finished",finished);value.put("finished_elapsed_ms",finishedAt);
        value.put("current_absence_verified",finished&&unlaunchedRetirementProof!=null);
        value.put("failure",failure==null?org.json.JSONObject.NULL:failure);
        try{value.put("interval",unlaunchedRetirementProof==null?org.json.JSONObject.NULL:unlaunchedRetirementProof.evidence());}
        catch(Exception impossible){throw new IllegalStateException("UNLAUNCHED_RETIREMENT_PROOF_SERIALIZATION",impossible);}
        value.put("business_admission_restored",false);value.put("business_deadline_extended",false);
        value.put("old_failure_rewritten",false);value.put("request_replayed",false);
        value.put("retirement_effects_attempted",unlaunchedRetirementOwner.releaseAttempted());
        value.put("display_release_returned",unlaunchedRetirementOwner.releaseReturned());
        value.put("dispatch_state",unlaunchedRetirementOwner.dispatchState());
        return Collections.unmodifiableMap(value);
    }

    synchronized void claim(BrokerProtocol.RetainedCleanupRequest next,int peerUid)throws Exception{
        next.authenticate(config,peerUid,clock.getAsLong());
        if(request!=null)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_ALREADY_CLAIMED");
        request=next;
    }
    synchronized boolean claimed(){return request!=null;}
    synchronized void requireFailedRequest(String id)throws BrokerProtocol.Refusal{
        if(generalAttempt||partialPrepareAttempt||unlaunchedRetirementOwner!=null||request==null||!request.requestId.equals(id)||!entered||!finished||proof!=null||failure==null)
            throw new BrokerProtocol.Refusal("RETAINED_EMPTY_PRIOR_FAILURE_REQUIRED");
    }
    void run(Work work)throws Exception{
        final long deadline;
        synchronized(this){
            if(request==null||entered||work==null)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_ALREADY_ENTERED");
            entered=true;deadline=request.deadline;
        }
        try{
            if(clock.getAsLong()>=deadline)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_DEADLINE");
            ProfileOwnedTask.RetainedCleanupProof result=work.run(deadline);
            if(result==null||clock.getAsLong()>=deadline)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_PROOF_LATE_OR_MISSING");
            synchronized(this){proof=result;}
        }catch(Exception error){synchronized(this){failure=error.getMessage()==null?error.getClass().getSimpleName():error.getMessage();}throw error;}
        finally{synchronized(this){finishedAt=clock.getAsLong();finished=true;}}
    }
    synchronized ProfileOwnedTask.RetainedCleanupProof completedProof(){return finished?proof:null;}
    void runGeneral(GeneralWork work)throws Exception{
        final BrokerProtocol.RetainedCleanupRequest exact;
        synchronized(this){
            if(request==null||entered||work==null)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_ALREADY_ENTERED");
            entered=true;generalAttempt=true;exact=request;
        }
        try{
            if(clock.getAsLong()>=exact.deadline)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_DEADLINE");
            GeneralAppRetainedAbsence.Proof result=work.run(exact);
            if(result==null)throw new BrokerProtocol.Refusal("GENERAL_ABSENCE_PROOF_LATE_OR_MISSING");
            result.requireRequest(exact);
            synchronized(this){
                long completedAt=clock.getAsLong();
                if(completedAt>=exact.deadline)throw new BrokerProtocol.Refusal("GENERAL_ABSENCE_PROOF_LATE_OR_MISSING");
                generalProof=result;finishedAt=completedAt;finished=true;
            }
        }catch(Exception error){synchronized(this){failure=error.getMessage()==null?error.getClass().getSimpleName():error.getMessage();}throw error;}
        finally{synchronized(this){if(!finished){finishedAt=clock.getAsLong();finished=true;}}}
    }
    synchronized GeneralAppRetainedAbsence.Proof completedGeneralProof(){
        if(!finished)return null;
        if(unlaunchedRetirementProof!=null){
            try{return unlaunchedRetirementOwner.completedAbsence(unlaunchedRetirementProof);}
            catch(java.io.IOException invalid){throw new IllegalStateException("UNLAUNCHED_RETIREMENT_COMPLETED_PROOF",invalid);}
        }
        return generalProof;
    }

    void runPartialPrepare(PartialPrepareWork work)throws Exception{
        final BrokerProtocol.RetainedCleanupRequest exact;
        synchronized(this){
            if(request==null||entered||work==null)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_ALREADY_ENTERED");
            entered=true;partialPrepareAttempt=true;exact=request;
        }
        try{
            if(clock.getAsLong()>=exact.deadline)throw new BrokerProtocol.Refusal("RETAINED_CLEANUP_DEADLINE");
            ProfileOwnedTask.PartialPrepareProof result=work.run(exact);
            if(result==null)throw new BrokerProtocol.Refusal("PARTIAL_PREPARE_PROOF_LATE_OR_MISSING");
            result.requireRequest(exact);
            synchronized(this){
                long completedAt=clock.getAsLong();
                if(completedAt>=exact.deadline)throw new BrokerProtocol.Refusal("PARTIAL_PREPARE_PROOF_LATE_OR_MISSING");
                partialPrepareProof=result;finishedAt=completedAt;finished=true;
            }
        }catch(Exception error){
            synchronized(this){failure=error.getMessage()==null?error.getClass().getSimpleName():error.getMessage();}
            throw error;
        }finally{synchronized(this){if(!finished){finishedAt=clock.getAsLong();finished=true;}}}
    }
    synchronized ProfileOwnedTask.PartialPrepareProof completedPartialPrepareProof(){
        return finished?partialPrepareProof:null;
    }
    private Map<String,Object> partialPrepareEvidence(){
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema",GeneralAppPartialPrepareCleanup.ATTEMPT_SCHEMA);
        value.put("request",request==null?null:request.evidence());value.put("claimed",request!=null);
        value.put("entered",entered);value.put("finished",finished);value.put("finished_elapsed_ms",finishedAt);
        value.put("current_absence_verified",finished&&partialPrepareProof!=null);
        value.put("failure",failure==null?org.json.JSONObject.NULL:failure);
        try{value.put("interval",partialPrepareProof==null?org.json.JSONObject.NULL:partialPrepareProof.evidence());}
        catch(Exception impossible){throw new IllegalStateException("PARTIAL_PREPARE_PROOF_SERIALIZATION",impossible);}
        value.put("business_admission_restored",false);value.put("business_deadline_extended",false);
        value.put("old_failure_rewritten",false);value.put("request_replayed",false);
        // A failed/lost callback may already have released the original handle.
        // Unknown is deliberately not reported as "no retirement effect".
        value.put("retirement_effects_attempted",partialPrepareProof==null?org.json.JSONObject.NULL:Boolean.TRUE);
        return Collections.unmodifiableMap(value);
    }

    synchronized Map<String,Object> evidence(){
        if(unlaunchedRetirementOwner!=null)return unlaunchedRetirementEvidence();
        if(partialPrepareAttempt)return partialPrepareEvidence();
        if(generalAttempt){
            Map<String,Object> value=new LinkedHashMap<String,Object>();
            value.put("schema",GeneralAppRetainedAbsence.ATTEMPT_SCHEMA);value.put("request",request==null?null:request.evidence());
            value.put("claimed",request!=null);value.put("entered",entered);value.put("finished",finished);
            value.put("finished_elapsed_ms",finishedAt);value.put("current_absence_verified",finished&&generalProof!=null);
            value.put("failure",failure==null?org.json.JSONObject.NULL:failure);
            try{value.put("interval",generalProof==null?org.json.JSONObject.NULL:generalProof.evidence());}
            catch(Exception impossible){throw new IllegalStateException("GENERAL_ABSENCE_PROOF_SERIALIZATION",impossible);}
            value.put("business_admission_restored",false);value.put("business_deadline_extended",false);
            value.put("old_failure_rewritten",false);value.put("request_replayed",false);value.put("retirement_effects_attempted",false);
            return Collections.unmodifiableMap(value);
        }
        boolean liveOnly=finished&&proof!=null&&proof.liveOnly(),preserved=liveOnly&&proof.preservedTargetHistory();
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema",preserved&&proof.monotonicPreservedHistory()?"hepta.retained-profile-cleanup-attempt.v4":preserved?"hepta.retained-profile-cleanup-attempt.v3"
                :liveOnly?"hepta.retained-profile-cleanup-attempt.v2":"hepta.retained-profile-cleanup-attempt.v1");
        if(liveOnly){value.put("current_live_absence_verified",true);value.put("recent_history_retained",true);}
        if(preserved){value.put("current_owned_absence_verified",proof.evidence().get("current_owned_tasks_absent"));
            value.put("target_recents_absent",false);}
        value.put("request",request==null?null:request.evidence());value.put("claimed",request!=null);value.put("entered",entered);
        value.put("finished",finished);value.put("finished_elapsed_ms",finishedAt);value.put("current_absence_verified",finished&&proof!=null&&!liveOnly);
        value.put("failure",failure);value.put("interval",proof==null?null:proof.evidence());
        value.put("business_admission_restored",false);value.put("business_deadline_extended",false);
        value.put("old_failure_rewritten",false);value.put("request_replayed",false);
        return Collections.unmodifiableMap(value);
    }
}
