package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** A distinct authenticated operation after a failed, spent cleanup request.
 * It can release only the original empty display. It never resets that request
 * or authorizes another leaf/root removal, launch, input or business interval. */
final class RetainedEmptyDisplayAttempt {
    interface Work {ProfileOwnedTask.RetainedEmptyDisplayProof run(long deadline)throws Exception;}
    private final BrokerProtocol.Config config;
    private final LongSupplier clock;
    private final RetainedProfileCleanupAttempt original;
    private BrokerProtocol.RetainedEmptyDisplayRequest request;
    private ProfileOwnedTask.RetainedEmptyDisplayProof proof;
    private Map<String,Object> originalEvidence;
    private boolean entered,finished;
    private String failure;
    private long finishedAt;
    RetainedEmptyDisplayAttempt(BrokerProtocol.Config config,LongSupplier clock,RetainedProfileCleanupAttempt original){
        if(config==null||clock==null||original==null)throw new IllegalArgumentException("RETAINED_EMPTY_ATTEMPT_ARGUMENTS");
        this.config=config;this.clock=clock;this.original=original;
    }
    synchronized void claim(BrokerProtocol.RetainedEmptyDisplayRequest next,int peerUid)throws Exception{
        next.authenticate(config,peerUid,clock.getAsLong());
        original.requireFailedRequest(next.priorRequestId);
        if(request!=null)throw new BrokerProtocol.Refusal("RETAINED_EMPTY_ALREADY_CLAIMED");
        request=next;originalEvidence=original.evidence();
    }
    synchronized boolean claimed(){return request!=null;}
    void run(Work work)throws Exception{
        final long deadline;
        synchronized(this){
            if(request==null||entered||work==null)throw new BrokerProtocol.Refusal("RETAINED_EMPTY_ALREADY_ENTERED");
            entered=true;deadline=request.deadline;
        }
        try{
            if(clock.getAsLong()>=deadline)throw new BrokerProtocol.Refusal("RETAINED_EMPTY_DEADLINE");
            original.requireFailedRequest(request.priorRequestId);
            ProfileOwnedTask.RetainedEmptyDisplayProof result=work.run(deadline);
            if(result==null||clock.getAsLong()>=deadline)throw new BrokerProtocol.Refusal("RETAINED_EMPTY_PROOF_LATE_OR_MISSING");
            if(!originalEvidence.equals(original.evidence()))throw new BrokerProtocol.Refusal("RETAINED_EMPTY_ORIGINAL_ATTEMPT_CHANGED");
            synchronized(this){proof=result;}
        }catch(Exception error){
            synchronized(this){failure=error.getMessage()==null?error.getClass().getSimpleName():error.getMessage();}
            throw error;
        }finally{synchronized(this){finishedAt=clock.getAsLong();finished=true;}}
    }
    synchronized ProfileOwnedTask.RetainedEmptyDisplayProof completedProof(){return finished?proof:null;}
    synchronized Map<String,Object> evidence(){
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema","hepta.retained-empty-display-finalization-attempt.v1");
        value.put("request",request==null?null:request.evidence());value.put("claimed",request!=null);value.put("entered",entered);
        value.put("finished",finished);value.put("finished_elapsed_ms",finishedAt);
        value.put("current_absence_verified",finished&&proof!=null);value.put("failure",failure);
        value.put("interval",proof==null?null:proof.evidence());value.put("original_cleanup_attempt",originalEvidence);
        value.put("original_attempt_preserved",originalEvidence!=null&&originalEvidence.equals(original.evidence()));
        value.put("business_admission_restored",false);value.put("business_deadline_extended",false);
        value.put("leaf_removal_authorized",false);value.put("root_deletion_authorized",false);
        value.put("old_failure_rewritten",false);value.put("request_replayed",false);
        return Collections.unmodifiableMap(value);
    }
}
