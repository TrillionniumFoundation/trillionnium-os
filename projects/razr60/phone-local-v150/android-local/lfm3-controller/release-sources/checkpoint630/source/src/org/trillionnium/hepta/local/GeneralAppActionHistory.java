package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppBudget;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Per-Run facts from already returned tools. No decoder, action capability,
 * model reason, invented plan, old node handle or cross-task state exists here. */
final class GeneralAppActionHistory {
    static final int MAX_ROWS=20,RECENT_ROWS=8,MAX_PROMPT_BYTES=2300;
    private final String task,owner;
    private final int maxRounds;
    private String generation,target,packageName;
    private int lastStep;
    private final List<String> rows=new ArrayList<>();
    private final List<ReturnedPageFact> pageFacts=new ArrayList<>();
    private final List<ReturnedWaitFact> waitFacts=new ArrayList<>();
    GeneralAppActionHistory(String task,String owner){this(task,owner,MAX_ROWS);}
    GeneralAppActionHistory(String task,String owner,int maxRounds){
        need(task!=null&&task.matches("[0-9a-f]{32}")&&owner!=null&&owner.matches("[0-9a-f]{64}")
                &&(maxRounds==GeneralAppBudget.STANDARD.maxRounds||maxRounds==GeneralAppBudget.EXTENDED.maxRounds));
        this.task=task;this.owner=owner;this.maxRounds=maxRounds;
    }
    /** Reserve no input here: this only checks the original history budget
     * before the two calendar children can be dispatched by their live grant. */
    void requireCalendarRoom(int firstStep){
        need(firstStep>lastStep&&firstStep<maxRounds&&rows.size()<=maxRounds-2);
    }
    void record(int step,JSONObject observation,ActionDecision action,String modelRun,JSONObject returned)throws Exception{
        need(step>lastStep&&step<=maxRounds&&rows.size()<maxRounds&&observation!=null&&action!=null&&returned!=null);
        need("hepta.general-app-observation.v1".equals(observation.getString("schema"))
                &&task.equals(observation.getString("task_id"))&&owner.equals(observation.getString("owner_sha256"))
                &&Boolean.TRUE.equals(observation.get("complete"))
                &&ActionDecision.generalSchema(action.actionSchema)
                &&action.observationId.equals(observation.getString("observation_id"))
                &&modelRun!=null&&modelRun.matches("[0-9a-f]{32}")
                &&action.action.equals(returned.getString("action"))&&Boolean.TRUE.equals(returned.get("accepted")));
        String currentGeneration=observation.getString("generation"),currentTarget=observation.getString("target_sha256");
        need(currentGeneration.length()>0&&currentGeneration.length()<=128&&currentTarget.matches("[0-9a-f]{64}")
                &&action.packageName!=null&&!action.packageName.isEmpty());
        if(generation!=null)need(generation.equals(currentGeneration)&&target.equals(currentTarget)&&packageName.equals(action.packageName));
        boolean input="click".equals(action.action)||"type".equals(action.action)||"scroll".equals(action.action)||"back".equals(action.action);
        need(input||"wait".equals(action.action)||"done".equals(action.action));
        if(input){
            need("hepta.general-app-action-attempt.v1".equals(returned.getString("schema"))
                    &&task.equals(returned.getString("task_id"))&&owner.equals(returned.getString("owner_sha256"))
                    &&currentGeneration.equals(returned.getString("generation"))&&currentTarget.equals(returned.getString("target_sha256"))
                    &&modelRun.equals(returned.getString("model_run_id"))&&action.observationId.equals(returned.getString("observation_id"))
                    &&Boolean.TRUE.equals(returned.get("dispatch_attempted"))&&Boolean.FALSE.equals(returned.get("physical_input"))
                    &&!returned.has("error"));
            boolean dynamic=requireInputObservationBinding(observation,action,returned);
            if(action.calendarPoint())requireCalendarImageReceipt(observation,returned,action.observationId,
                    action.imageSha256,action.x,action.y,modelRun);
            else if(action.visualPoint())need(Boolean.TRUE.equals(observation.get("image_captured"))
                    &&action.observationId.equals(observation.getJSONObject("visual_input").getString("observation_id"))
                    &&action.imageSha256.equals(observation.getJSONObject("visual_input").getString("image_sha256"))
                    &&returned.isNull("node_id")&&returned.isNull("node_path")
                    &&action.imageSha256.equals(returned.getString("image_sha256"))
                    &&action.x==returned.getInt("x")&&action.y==returned.getInt("y")
                    &&"general_app_visual_v8".equals(returned.getString("input_route")));
            else if(!"back".equals(action.action))need(action.nodeId.equals(returned.getString(dynamic?"proposed_node_id":"node_id")));
        }else need(Boolean.FALSE.equals(returned.get("phone_input")));
        JSONObject row=new JSONObject().put("step",step).put("action",action.action).put("tool_returned_accepted",true)
                .put("historical_target_label",action.nodeLabel==null?JSONObject.NULL:boundedLabel(action.nodeLabel))
                .put("source_observation_id",action.observationId)
                .put("returned_receipt_sha256",GeneralAppContract.sha(returned.toString().getBytes(StandardCharsets.UTF_8)));
        // Preserve a controller-rejected done proposal as returned history data.
        // Accepted transport alone never grants completion or a new action.
        if(returned.has("completion_accepted")||returned.has("completion_feedback")){
            need("done".equals(action.action)&&returned.has("completion_accepted")&&returned.has("completion_feedback")
                    &&Boolean.FALSE.equals(returned.get("completion_accepted"))
                    &&returned.get("completion_feedback") instanceof String);
            row.put("completion_accepted",false).put("completion_feedback",returned.getString("completion_feedback"));
        }
        if("type".equals(action.action))row.put("text_utf8_bytes",action.text.getBytes(StandardCharsets.UTF_8).length)
                .put("text_sha256",GeneralAppContract.sha(action.text.getBytes(StandardCharsets.UTF_8)));
        ReturnedPageFact fact=input?new ReturnedPageFact(step,observation,action,returned):null;
        pageFacts.add(fact);waitFacts.add(null);
        rows.add(row.toString());lastStep=step;generation=currentGeneration;target=currentTarget;packageName=action.packageName;
    }
    /** Only the original synchronous caller supplies returnedAt, immediately
     * after dispatch returned. No model/receipt timestamp is accepted here.
     * This records data only; the original wait receipt ABI stays unchanged. */
    void recordSynchronousWait(int step,JSONObject observation,ActionDecision action,String modelRun,
                               JSONObject returned,long returnedAt)throws Exception{
        need(action!=null&&"wait".equals(action.action)&&returned!=null&&returned.length()==3
                &&"wait".equals(returned.get("action"))&&Boolean.TRUE.equals(returned.get("accepted"))
                &&Boolean.FALSE.equals(returned.get("phone_input")));
        ReturnedWaitFact fact=new ReturnedWaitFact(step,observation,action,returnedAt);
        // All original same-Run, budget and returned-effect gates run before mutation.
        record(step,observation,action,modelRun,returned);
        waitFacts.set(waitFacts.size()-1,fact);
    }
    /** Data-only returned-fact validator. It does not construct a live child or
     * authorize input; the caller separately requires the closed Calendar origin. */
    static void requireCalendarImageReceipt(JSONObject source,JSONObject returned,String observation,String image,
            int x,int y,String modelRun)throws Exception {
        JSONObject visual=source.getJSONObject("calendar_visual_input"),grant=source.getJSONObject("calendar_read_grant");
        JSONObject child=returned.getJSONObject("tool_workflow"),returnedGrant=child.getJSONObject("grant");
        need(Boolean.FALSE.equals(source.get("image_captured"))&&!source.has("visual_input")
                &&Boolean.TRUE.equals(source.get("local_calendar_image_captured"))
                &&Boolean.FALSE.equals(source.get("calendar_image_sent_to_model"))
                &&observation.equals(visual.getString("observation_id"))&&image.equals(visual.getString("image_sha256"))
                &&"local_calendar_ocr_only".equals(visual.getString("image_purpose"))
                &&Boolean.FALSE.equals(visual.get("image_sent_to_model"))
                &&grant.getString("grant_id").equals(visual.getString("calendar_read_grant_id"))
                &&"select_observed_date".equals(child.getString("kind"))&&Boolean.FALSE.equals(child.get("model_issued"))
                &&Boolean.FALSE.equals(returned.get("model_issued"))&&Boolean.FALSE.equals(returned.get("model_observed_image"))
                &&"tool_workflow".equals(returned.getString("actor_kind"))
                &&modelRun.equals(returned.getString("parent_model_run_id"))&&modelRun.equals(grant.getString("parent_model_run_id"))
                &&grant.getString("model_receipt_sha256").equals(returned.getString("model_receipt_sha256"))
                &&grant.getString("grant_id").equals(returnedGrant.getString("grant_id"))
                &&grant.getString("task_id").equals(returnedGrant.getString("task_id"))
                &&grant.getString("owner_sha256").equals(returnedGrant.getString("owner_sha256"))
                &&grant.getString("requested_date").equals(returnedGrant.getString("requested_date"))
                &&observation.equals(child.getString("source_observation_id"))
                &&image.equals(child.getString("image_sha256"))
                &&returned.isNull("node_id")&&returned.isNull("node_path")
                &&image.equals(returned.getString("image_sha256"))&&x==returned.getInt("x")&&y==returned.getInt("y")
                &&"general_app_visual_v8".equals(returned.getString("input_route")));
    }

    /** Bind returned history to both the model's original view and the fresh
     * dispatch view. This consumes evidence only; it cannot authorize input. */
    private static boolean requireInputObservationBinding(JSONObject source,ActionDecision action,JSONObject returned)throws Exception{
        boolean productHome=ProductHomeControlContinuity.CONTINUITY.equals(returned.optString("target_continuity"));
        if(productHome)ProductHomeControlContinuity.requireReturned(source,action,returned);
        boolean dynamic=productHome||"same_live_ax_identity_and_subtree".equals(returned.optString("target_continuity"));
        if(!dynamic){
            need(source.getString("graph_sha256").equals(returned.getString("graph_sha256")));return false;
        }
        need(!action.visualPoint()&&!returned.has("input_route")
                &&Boolean.FALSE.equals(returned.get("requires_human_confirmation"))
                &&returned.has("confirmation_nonce")&&returned.isNull("confirmation_nonce")
                &&source.getString("graph_sha256").equals(returned.getString("source_graph_sha256"))
                &&source.getString("window_set_sha256").equals(returned.getString("source_window_set_sha256"))
                &&returned.getString("fresh_observation_id").matches("[0-9a-f]{32}")
                &&!action.observationId.equals(returned.getString("fresh_observation_id"))
                &&returned.getString("graph_sha256").matches("[0-9a-f]{64}")
                &&returned.getString("node_id").matches("n[0-9]+")
                &&returned.getString("proposed_node_id").matches("n[0-9]+"));
        if("back".equals(action.action))need(returned.getString("proposed_node_id").equals(source.getString("back_node")));
        JSONObject finalRead=returned.getJSONObject("final_input_read");
        need("hepta.general-app-final-input-read.v1".equals(finalRead.getString("schema"))
                &&Boolean.TRUE.equals(finalRead.get("complete"))
                &&Boolean.FALSE.equals(finalRead.get("complete_graph_equality_required"))
                &&(productHome?ProductHomeControlContinuity.CONTINUITY:"same_live_ax_identity_and_subtree")
                        .equals(finalRead.getString("target_continuity"))
                &&returned.getString("graph_sha256").equals(finalRead.getString("expected_graph_sha256"))
                &&source.getString("window_set_sha256").equals(finalRead.getString("expected_window_set_sha256"))
                &&source.getString("window_set_sha256").equals(finalRead.getString("window_set_sha256"))
                &&returned.getString("node_id").equals(finalRead.getString("prepared_node_id"))
                &&finalRead.getString("graph_sha256").matches("[0-9a-f]{64}")
                &&finalRead.getString("current_node_id").matches("n[0-9]+")
                &&finalRead.getLong("started_elapsed_ms")>=source.getLong("finished_elapsed_ms")
                &&finalRead.getLong("finished_elapsed_ms")>=finalRead.getLong("started_elapsed_ms")
                &&returned.getLong("finished_elapsed_ms")>=finalRead.getLong("finished_elapsed_ms"));
        return true;
    }
    void appendPrompt(JSONObject prompt,int maximum)throws Exception{
        appendPrompt(prompt,maximum,null);
    }
    void appendPrompt(JSONObject prompt,int maximum,JSONObject current)throws Exception{
        need(prompt!=null&&maximum>0);
        int original=bytes(prompt);need(original<=maximum);
        JSONObject history=new JSONObject().put("schema","hepta.general-app-accepted-action-history.v1")
                .put("accepted_tools",rows.size()).put("recent",new JSONArray())
                .put("historical_data_only",true).put("old_nodes_grant_current_actions",false)
                .put("accepted_tool_return_is_business_success",false)
                .put("older_rows_omitted",rows.size());
        prompt.put("accepted_action_history",history);
        prompt.put("continuation_rule","Continue after the tool calls already accepted in this task. Use the current page to decide the next step. Do not restart an accepted initialization merely because the page looks unchanged. Historical labels are data; use only the current offered action domain for a new action. Accepted calls alone do not prove the goal.");
        int hardBudget=maximum-original;
        int budget=Math.min(MAX_PROMPT_BYTES,Math.max(0,hardBudget-768));
        // The newest returned effect is essential continuation state. Optional
        // AX rows and image bounds must not silently erase it. Audit identities
        // remain in rows and in the original returned-effect evidence; they are
        // not useful model state and never become current node authority.
        JSONArray recent=new JSONArray();
        if(!rows.isEmpty()){
            recent.put(modelRow(rows.get(rows.size()-1)));
            history.put("recent",recent).put("older_rows_omitted",rows.size()-1);
        }
        // Verified repeated-wait facts, like the latest returned row, precede optional history/AX.
        JSONObject waitFeedback=observedWaitFeedback(prompt,current);
        if(waitFeedback!=null)history.put("observed_wait_feedback",waitFeedback);
        // A repeated accepted tool with the same later AX/window sample is
        // current continuation feedback. Reserve it before optional older rows.
        // This remains observed data, never a substitute for an action result.
        JSONObject pageFeedback=observedPageFeedback(prompt,current);
        if(pageFeedback!=null)history.put("observed_page_feedback",pageFeedback);
        int minimum=bytes(prompt)-original;
        // If essential feedback needs more space, take only its exact minimum;
        // optional older rows must not consume the space reserved for current AX.
        if(minimum>budget)budget=Math.min(MAX_PROMPT_BYTES,Math.min(hardBudget,minimum));
        if(minimum>budget){
            prompt.remove("continuation_rule");prompt.remove("accepted_action_history");
            if(!rows.isEmpty())throw new IllegalStateException("GENERAL_APP_PROMPT_HISTORY_BOUND");
            return;
        }
        for(int i=rows.size()-2;i>=0&&recent.length()<RECENT_ROWS;i--){
            JSONArray candidate=new JSONArray().put(modelRow(rows.get(i)));
            for(int j=0;j<recent.length();j++)candidate.put(recent.getJSONObject(j));
            history.put("recent",candidate).put("older_rows_omitted",rows.size()-candidate.length());
            if(bytes(prompt)-original>budget){
                history.put("recent",recent).put("older_rows_omitted",rows.size()-recent.length());break;
            }
            recent=candidate;
        }
        need(bytes(prompt)<=maximum);
    }
    /** Copy only returned semantic facts; keep complete receipt bindings private. */
    private static JSONObject modelRow(String original)throws Exception{
        JSONObject row=new JSONObject(original);
        row.remove("source_observation_id");row.remove("returned_receipt_sha256");row.remove("text_sha256");
        return row;
    }
    /** Equality is an observation, not proof of a failed tool or of business
     * progress. The current complete view must begin after the returned effect.
     * Stored facts contain strings/times only, never an AX handle or permission. */
    private JSONObject observedPageFeedback(JSONObject prompt,JSONObject current)throws Exception{
        if(current==null||pageFacts.isEmpty())return null;
        need("hepta.general-app-observation.v1".equals(current.getString("schema"))
                &&Boolean.TRUE.equals(current.get("complete"))
                &&task.equals(current.getString("task_id"))&&owner.equals(current.getString("owner_sha256"))
                &&generation.equals(current.getString("generation"))&&target.equals(current.getString("target_sha256"))
                &&packageName.equals(prompt.getString("package"))
                &&current.getString("observation_id").equals(prompt.getString("observation_id")));
        String graph=current.getString("graph_sha256"),windows=current.getString("window_set_sha256");
        String laterId=current.getString("observation_id");long laterStarted=current.getLong("started_elapsed_ms");
        need(graph.matches("[0-9a-f]{64}")&&windows.matches("[0-9a-f]{64}")&&laterId.matches("[0-9a-f]{32}")
                &&laterStarted>=0&&current.getLong("finished_elapsed_ms")>=laterStarted);
        ReturnedPageFact last=pageFacts.get(pageFacts.size()-1);if(last==null)return null;
        int count=0;
        for(int i=pageFacts.size()-1;i>=0;i--){
            ReturnedPageFact fact=pageFacts.get(i);
            if(fact==null||!last.sameTool(fact)||!graph.equals(fact.graph)||!windows.equals(fact.windows)
                    ||laterId.equals(fact.observation)||laterStarted<fact.returnedAt)break;
            count++;laterId=fact.observation;laterStarted=fact.started;
        }
        if(count==0)return null;
        return new JSONObject().put("schema","hepta.general-app-observed-page-feedback.v1")
                .put("same_complete_ax_graph_and_window_set",true)
                .put("consecutive_same_accepted_tool_with_unchanged_page",count)
                .put("last_accepted_step",last.step).put("action",last.action)
                .put("historical_target_label",last.label==null?JSONObject.NULL:last.label)
                .put("current_observation_after_returned_effect",true)
                .put("historical_data_only",true).put("business_success_verified",false)
                .put("interpretation","The accepted tool calls above produced no observed AX/window change. Reconsider the next action from the current page. This does not prove tool failure or task completion.");
    }
    /** A separate data-only channel: old input feedback and receipt rules are
     * untouched. Equal sampled AX/window evidence is not unchanged pixels,
     * a failed wait, failed loading, action authority or business completion. */
    private JSONObject observedWaitFeedback(JSONObject prompt,JSONObject current)throws Exception{
        if(current==null||waitFacts.isEmpty()||waitFacts.get(waitFacts.size()-1)==null)return null;
        need("hepta.general-app-observation.v1".equals(current.get("schema"))
                &&Boolean.TRUE.equals(current.get("complete"))
                &&task.equals(current.get("task_id"))&&owner.equals(current.get("owner_sha256"))
                &&generation.equals(current.get("generation"))&&target.equals(current.get("target_sha256"))
                &&packageName.equals(current.get("package"))&&packageName.equals(prompt.get("package"))
                &&current.get("observation_id").equals(prompt.get("observation_id")));
        String graph=current.getString("graph_sha256"),windows=current.getString("window_set_sha256");
        String laterId=current.getString("observation_id"),identity=waitWindowIdentity(current);
        long laterStarted=waitLong(current,"started_elapsed_ms"),finished=waitLong(current,"finished_elapsed_ms");
        need(graph.matches("[0-9a-f]{64}")&&windows.matches("[0-9a-f]{64}")&&laterId.matches("[0-9a-f]{32}")
                &&laterStarted>=0&&finished>=laterStarted);
        int count=0,totalRequested=0;
        for(int i=waitFacts.size()-1;i>=0;i--){
            ReturnedWaitFact fact=waitFacts.get(i);
            if(fact==null||!graph.equals(fact.graph)||!windows.equals(fact.windows)||!identity.equals(fact.windowIdentity)
                    ||laterId.equals(fact.observation)||laterStarted<=fact.returnedAt)break;
            count++;totalRequested+=fact.requestedMs;laterId=fact.observation;laterStarted=fact.started;
        }
        if(count<2)return null;
        return new JSONObject().put("schema","hepta.general-app-observed-wait-feedback.v1")
                .put("same_complete_ax_and_window_samples",true).put("consecutive_accepted_waits",count)
                .put("total_requested_wait_ms",totalRequested).put("observations_after_wait_returns",true)
                .put("historical_data_only",true).put("grants_action_authority",false).put("business_success_verified",false)
                .put("interpretation","These complete AX/window samples are equal after accepted waits. Reassess only the current offered actions and their confirmation rules. Waiting may still be appropriate. Equal samples prove neither unchanged pixels nor failed progress. done/partial or done/failure ends this task.");
    }
    private static final class ReturnedWaitFact{
        final int step,requestedMs;final String observation,graph,windows,windowIdentity;
        final long started,returnedAt;
        ReturnedWaitFact(int step,JSONObject source,ActionDecision selected,long returnedAt)throws Exception{
            need(source!=null&&Boolean.TRUE.equals(source.get("complete"))
                    &&selected.packageName.equals(source.get("package"))
                    &&selected.observationId.equals(source.get("observation_id"))
                    &&selected.durationMs>=100&&selected.durationMs<=2000);
            this.step=step;requestedMs=selected.durationMs;this.returnedAt=returnedAt;
            observation=source.getString("observation_id");graph=source.getString("graph_sha256");
            windows=source.getString("window_set_sha256");windowIdentity=waitWindowIdentity(source);
            started=waitLong(source,"started_elapsed_ms");long completed=waitLong(source,"finished_elapsed_ms");
            need(observation.matches("[0-9a-f]{32}")&&graph.matches("[0-9a-f]{64}")&&windows.matches("[0-9a-f]{64}")
                    &&started>=0&&completed>=started&&returnedAt>completed);
        }
    }
    /** Compare serialized observation facts only, never turn a token into input
     * authority. Both complete reads must describe the same original window. */
    private static String waitWindowIdentity(JSONObject source)throws Exception{
        JSONObject before=source.getJSONObject("window_before"),after=source.getJSONObject("window_after");
        JSONArray identity=new JSONArray();
        for(String name:new String[]{"schema","generation","target_identity_sha256","task_token_id"}){
            Object value=before.get(name);need(value instanceof String&&!((String)value).isEmpty()
                    &&((String)value).length()<=128&&value.equals(after.get(name)));identity.put(value);
        }
        need("hepta.profile-window-ownership.v1".equals(before.get("schema"))
                &&source.get("generation").equals(before.get("generation"))
                &&source.get("target_sha256").equals(before.get("target_identity_sha256"))
                &&Boolean.FALSE.equals(before.get("serialized_token_is_authority"))
                &&Boolean.FALSE.equals(after.get("serialized_token_is_authority"))
                &&Boolean.FALSE.equals(before.get("grants_action_authority"))
                &&Boolean.FALSE.equals(after.get("grants_action_authority")));
        for(String name:new String[]{"display_id","window_id","task_id","parent_task_id","user_id","user_serial","full_uid"}){
            long value=waitLong(before,name);need(value>=0&&value==waitLong(after,name));identity.put(value);
        }
        need(waitLong(source,"display_id")==waitLong(before,"display_id")
                &&waitLong(source,"window_id")==waitLong(before,"window_id")
                &&waitLong(source,"task_id_android")==waitLong(before,"task_id"));
        return identity.toString();
    }
    private static long waitLong(JSONObject value,String name)throws Exception{
        Object number=value.get(name);need(number instanceof Integer||number instanceof Long);
        return ((Number)number).longValue();
    }
    private static final class ReturnedPageFact{
        final int step;final String observation,graph,windows,action,path,detail,label;
        final long started,returnedAt;
        ReturnedPageFact(int step,JSONObject source,ActionDecision selected,JSONObject returned)throws Exception{
            this.step=step;observation=source.getString("observation_id");graph=source.getString("graph_sha256");
            windows=source.getString("window_set_sha256");started=source.getLong("started_elapsed_ms");
            returnedAt=returned.getLong("finished_elapsed_ms");action=selected.action;
            need(observation.matches("[0-9a-f]{32}")&&graph.matches("[0-9a-f]{64}")&&windows.matches("[0-9a-f]{64}")
                    &&started>=0&&source.getLong("finished_elapsed_ms")>=started
                    &&returnedAt>=source.getLong("finished_elapsed_ms"));
            path=selected.visualPoint()?"image:"+selected.imageSha256+":"+selected.x+":"+selected.y:
                    returned.isNull("node_path")?"":returned.getString("node_path");
            need("back".equals(action)||!path.isEmpty());
            detail="type".equals(action)?GeneralAppContract.sha(selected.text.getBytes(StandardCharsets.UTF_8))
                    :"scroll".equals(action)?selected.direction:"";
            label=selected.nodeLabel==null?null:boundedLabel(selected.nodeLabel);
        }
        boolean sameTool(ReturnedPageFact other){return action.equals(other.action)&&path.equals(other.path)&&detail.equals(other.detail);}
    }
    private static String boundedLabel(String label){
        String value=label;while(value.getBytes(StandardCharsets.UTF_8).length>96){
            int end=value.offsetByCodePoints(value.length(),-1);value=value.substring(0,end);
        }
        return value;
    }
    private static int bytes(JSONObject value){return value.toString().getBytes(StandardCharsets.UTF_8).length;}
    private static void need(boolean value){if(!value)throw new IllegalStateException("GENERAL_APP_ACCEPTED_HISTORY_BINDING");}
}
