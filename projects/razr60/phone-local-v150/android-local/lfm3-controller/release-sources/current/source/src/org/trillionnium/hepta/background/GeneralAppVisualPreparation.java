package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Broker-private handoff across an effect-free App screenshot read. A ticket
 * is created only after complete task/namespace/display/policy preparation and
 * final response checks. It is neither decoded from wire nor renewable. */
final class GeneralAppVisualPreparation {
    static final long MAX_AGE_MS=1500;
    static final class State {
        final Object task,readback,display,created,framework,screenLease;
        final int displayId,fullUid,peerPid;
        final long leaseDeadline,policyChecked;
        final boolean general,active,closing,cleanup,retired;
        State(Object task,Object readback,Object display,Object created,Object framework,Object screenLease,
                int displayId,int fullUid,int peerPid,long leaseDeadline,long policyChecked,
                boolean general,boolean active,boolean closing,boolean cleanup,boolean retired) {
            this.task=task;this.readback=readback;this.display=display;this.created=created;this.framework=framework;
            this.screenLease=screenLease;this.displayId=displayId;this.fullUid=fullUid;this.peerPid=peerPid;
            this.leaseDeadline=leaseDeadline;this.policyChecked=policyChecked;this.general=general;this.active=active;
            this.closing=closing;this.cleanup=cleanup;this.retired=retired;
        }
    }
    static final class Registry {
        private final Set<String> reserved=new LinkedHashSet<String>();
        private final GeneralAppBudget initialBudget;
        Registry(){this(GeneralAppBudget.STANDARD);}
        Registry(GeneralAppBudget budget){
            if(budget==null)throw new IllegalArgumentException("initial General budget required");
            initialBudget=budget;
        }
        private GeneralAppVisualPreparation current;
        synchronized void reserve(GeneralAppVisualRequest request,long now)throws BrokerProtocol.Refusal {
            need(request!=null&&!request.commit()&&reserved.size()<initialBudget.maxRounds&&!reserved.contains(request.attemptId),
                    "GENERAL_VISUAL_PREPARATION_ALREADY_USED_OR_LIMIT");
            need(current==null||current.claimed||current.retired||now>=current.deadline,
                    "GENERAL_VISUAL_PREPARATION_ALREADY_PENDING");
            reserved.add(request.attemptId);
            if(current!=null)current.retired=true;
            current=null;
        }
        synchronized void publish(GeneralAppVisualPreparation prepared)throws BrokerProtocol.Refusal {
            need(prepared!=null&&reserved.contains(prepared.proposal.attemptId)&&current==null,
                    "GENERAL_VISUAL_PREPARATION_PUBLICATION_CHANGED");
            current=prepared;
        }
        synchronized GeneralAppVisualPreparation require(GeneralAppVisualRequest request,State state,long now)
                throws BrokerProtocol.Refusal {
            need(current!=null,"GENERAL_VISUAL_PREPARATION_MISSING");current.requireCommit(request,state,now);return current;
        }
        synchronized GeneralAppVisualPreparation claim(GeneralAppVisualRequest request,State state,long now)
                throws BrokerProtocol.Refusal {
            GeneralAppVisualPreparation value=require(request,state,now);
            need(!value.claimed,"GENERAL_VISUAL_PREPARATION_CONSUMED");value.claimed=true;return value;
        }
        synchronized void retire(){if(current!=null)current.retired=true;}
    }

    final String id=UUID.randomUUID().toString();
    final GeneralAppVisualRequest proposal;
    final WindowOwnership window;
    final Object namespaceToken;
    final int namespaceUser;
    final long prepared,deadline;
    private final State original;
    private long lastChecked=-1,checks;
    private volatile boolean claimed,retired;

    private GeneralAppVisualPreparation(GeneralAppVisualRequest proposal,State state,WindowOwnership window,
            Object namespaceToken,int namespaceUser,long now)throws BrokerProtocol.Refusal {
        need(proposal!=null&&!proposal.commit()&&window!=null&&namespaceToken!=null&&state!=null
                &&state.task!=null&&state.readback!=null&&state.display!=null&&state.created==state.display
                &&state.framework!=null&&state.screenLease!=null&&state.displayId>1&&state.fullUid>=1000000
                &&state.peerPid>0&&state.displayId==window.displayId&&state.fullUid==window.fullUid
                &&window.userId==10&&namespaceUser==0&&namespaceUser!=window.userId
                &&now>=0&&now<=Long.MAX_VALUE-MAX_AGE_MS,"GENERAL_VISUAL_PREPARATION_IDENTITY");
        this.proposal=proposal;this.original=state;this.window=window;this.namespaceToken=namespaceToken;
        this.namespaceUser=namespaceUser;prepared=now;
        deadline=Math.min(now+MAX_AGE_MS,Math.min(window.expiresElapsedMs,
                Math.min(state.leaseDeadline,proposal.deadline)));
        requireCurrent(state,now);
    }
    static GeneralAppVisualPreparation afterCompleteRead(GeneralAppVisualRequest proposal,State state,
            WindowOwnership window,Object namespaceToken,int namespaceUser,long now)throws BrokerProtocol.Refusal {
        return new GeneralAppVisualPreparation(proposal,state,window,namespaceToken,namespaceUser,now);
    }
    synchronized void requireCurrent(State state,long now)throws BrokerProtocol.Refusal {
        need(state!=null&&state.task==original.task&&state.readback==original.readback&&state.display==original.display
                &&state.created==original.created&&state.created==state.display&&state.framework==original.framework
                &&state.screenLease==original.screenLease&&state.displayId==original.displayId&&state.fullUid==original.fullUid
                &&state.peerPid==original.peerPid&&state.leaseDeadline==original.leaseDeadline,
                "GENERAL_VISUAL_PREPARATION_OWNER_CHANGED");
        need(!retired&&state.general&&state.active&&!state.closing&&!state.cleanup&&!state.retired,
                "GENERAL_VISUAL_PREPARATION_RETIRED");
        need(now>=prepared&&now>=lastChecked&&now<deadline,"GENERAL_VISUAL_PREPARATION_EXPIRED");
        need(state.policyChecked>=original.policyChecked&&state.policyChecked>=0&&state.policyChecked<=now
                &&now-state.policyChecked<=MAX_AGE_MS,"GENERAL_VISUAL_PREPARATION_POLICY_STALE");
        lastChecked=now;checks++;
    }
    synchronized void requireCommit(GeneralAppVisualRequest request,State state,long now)throws BrokerProtocol.Refusal {
        requireCurrent(state,now);
        need(!claimed&&request!=null&&request.commit()&&id.equals(request.preparationId)
                &&!proposal.requestId.equals(request.requestId)&&proposal.sameProposal(request),
                "GENERAL_VISUAL_COMMIT_BINDING_CHANGED_OR_USED");
        requireFreshCapture(request,now);
    }
    void requireFreshCapture(GeneralAppVisualRequest request,long now)throws BrokerProtocol.Refusal {
        need(request!=null&&request.commit()&&proposal.sameProposal(request)&&id.equals(request.preparationId)
                &&request.freshStarted>=prepared&&request.freshFinished>=request.freshStarted
                &&request.freshFinished<=now&&now<deadline
                &&now-request.freshStarted<=MAX_AGE_MS&&request.pixelsSha256.equals(request.freshPixelsSha256),
                "GENERAL_VISUAL_FRESH_PIXELS_CHANGED_OR_STALE");
    }
    Map<String,Object> evidence() {
        Map<String,Object> out=new LinkedHashMap<String,Object>(proposal.evidence());
        out.put("schema","hepta.general-app-visual-prepared-read.v1");out.put("preparation_id",id);
        out.put("prepared_elapsed_ms",prepared);out.put("input_deadline_elapsed_ms",deadline);
        out.put("original_request_deadline_elapsed_ms",proposal.deadline);out.put("maximum_prepared_age_ms",MAX_AGE_MS);
        out.put("display_id",original.displayId);out.put("target_uid",original.fullUid);out.put("namespace_user",namespaceUser);
        out.put("window_ownership_wire",window.wire());out.put("current_checks",checks);out.put("last_checked_elapsed_ms",lastChecked);
        out.put("attempt_consumed",claimed);out.put("retired",retired);out.put("deadline_extended",false);
        out.put("serialized_evidence_is_authority",false);out.put("phone_input",false);
        return Collections.unmodifiableMap(out);
    }
    private static void need(boolean b,String code)throws BrokerProtocol.Refusal{GeneralAppVisualRequest.need(b,code);}
}
