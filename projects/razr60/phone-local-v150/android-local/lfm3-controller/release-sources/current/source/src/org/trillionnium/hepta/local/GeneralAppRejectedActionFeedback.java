package org.trillionnium.hepta.local;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Data-only model context for an unclaimed, discarded proposal. It owns no
 * observation handle, dispatch claim, action history, budget or retry permit. */
final class GeneralAppRejectedActionFeedback {
    enum Reason {
        NODE_STATE_CHANGED("target_node_state_changed"),
        SUBTREE_CHANGED("target_subtree_identity_changed"),
        OBSERVATION_CHANGED("observation_changed");
        final String value;
        Reason(String value){this.value=value;}
    }
    static final class Proposal {
        final String action,nodeId,direction,selectionSha256;
        Proposal(String action,String nodeId,String direction,String selectionSha256){
            this.action=action;this.nodeId=nodeId;this.direction=direction;this.selectionSha256=selectionSha256;
        }
        boolean same(Proposal other){
            return other!=null&&Objects.equals(action,other.action)&&Objects.equals(nodeId,other.nodeId)
                    &&Objects.equals(direction,other.direction)&&Objects.equals(selectionSha256,other.selectionSha256);
        }
    }
    private final String task,ownerSha256;
    private Proposal rejected;
    private Reason reason;
    private String observationId,modelRunId;
    private int consecutive;
    GeneralAppRejectedActionFeedback(String task,String ownerSha256){this.task=task;this.ownerSha256=ownerSha256;}

    /** Selecting another proposal supersedes the old diagnostic; it accepts no action. */
    void proposed(Proposal next){if(rejected!=null&&!rejected.same(next))clear();}
    void clear(){rejected=null;reason=null;observationId=null;modelRunId=null;consecutive=0;}

    /** Caller supplies only the existing typed stale-discard path. An unchanged
     * claim count additionally proves that this round never reserved an input. */
    boolean discarded(String sourceTask,String sourceOwner,String sourceObservation,String actionObservation,
            String returnedModelRun,Proposal proposal,Reason why,int claimsBefore,int claimsAfter){
        if(!Objects.equals(task,sourceTask)||!Objects.equals(ownerSha256,sourceOwner)
                ||empty(sourceObservation)||!sourceObservation.equals(actionObservation)||empty(returnedModelRun)
                ||proposal==null||empty(proposal.action)||empty(proposal.selectionSha256)||why==null
                ||claimsBefore<0||claimsBefore!=claimsAfter){clear();return false;}
        if(rejected!=null&&sourceObservation.equals(observationId)&&returnedModelRun.equals(modelRunId))return false;
        consecutive=rejected!=null&&rejected.same(proposal)?consecutive+1:1;
        rejected=proposal;reason=why;observationId=sourceObservation;modelRunId=returnedModelRun;return true;
    }

    /** This projection is available only on another observation of the same
     * task and owner. Previous IDs are labelled as historical, never current targets. */
    Map<String,Object> forObservation(String currentTask,String currentOwner,String currentObservation){
        if(rejected==null||!Objects.equals(task,currentTask)||!Objects.equals(ownerSha256,currentOwner)
                ||empty(currentObservation)||currentObservation.equals(observationId))return Collections.emptyMap();
        Map<String,Object> row=new LinkedHashMap<>();
        row.put("schema","hepta.rejected-action-feedback.v1");row.put("historical_data_only",true);
        row.put("accepted",false);row.put("input_sent",false);
        row.put("grants_action_authority",false);row.put("grants_retry_authority",false);
        row.put("previous_observation_id",observationId);row.put("current_observation_id",currentObservation);
        row.put("model_run_id",modelRunId);row.put("action",rejected.action);
        if(rejected.nodeId!=null)row.put("previous_node_id",rejected.nodeId);
        if(rejected.direction!=null)row.put("direction",rejected.direction);
        row.put("reason",reason.value);row.put("consecutive_matching_proposals",consecutive);
        row.put("replan","The previous proposal was refused before input; do not infer any effect from it. "
                +"Use the current observation and original task to choose an offered action. Previous node IDs are historical. "
                +"Repeated refusals require reconsideration; choose a grounded current alternative, an offered wait, or partial completion if blocked. "
                +"Matching proposal fields do not prove that two observations contain the same live node.");
        return Collections.unmodifiableMap(row);
    }
    private static boolean empty(String value){return value==null||value.isEmpty();}
}
