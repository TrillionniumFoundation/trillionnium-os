package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Per-Run facts from already returned tools. No decoder, action capability,
 * model reason, invented plan, old node handle or cross-task state exists here. */
final class GeneralAppActionHistory {
    static final int MAX_ROWS=20,RECENT_ROWS=8,MAX_PROMPT_BYTES=2300;
    private final String task,owner;
    private String generation,target,packageName;
    private int lastStep;
    private final List<String> rows=new ArrayList<>();
    private final List<ReturnedPageFact> pageFacts=new ArrayList<>();
    GeneralAppActionHistory(String task,String owner){
        need(task!=null&&task.matches("[0-9a-f]{32}")&&owner!=null&&owner.matches("[0-9a-f]{64}"));
        this.task=task;this.owner=owner;
    }
    void record(int step,JSONObject observation,ActionDecision action,String modelRun,JSONObject returned)throws Exception{
        need(step>lastStep&&step<=MAX_ROWS&&rows.size()<MAX_ROWS&&observation!=null&&action!=null&&returned!=null);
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
                    &&observation.getString("graph_sha256").equals(returned.getString("graph_sha256"))
                    &&Boolean.TRUE.equals(returned.get("dispatch_attempted"))&&Boolean.FALSE.equals(returned.get("physical_input"))
                    &&!returned.has("error"));
            if(action.visualPoint())need(Boolean.TRUE.equals(observation.get("image_captured"))
                    &&action.observationId.equals(observation.getJSONObject("visual_input").getString("observation_id"))
                    &&action.imageSha256.equals(observation.getJSONObject("visual_input").getString("image_sha256"))
                    &&returned.isNull("node_id")&&returned.isNull("node_path")
                    &&action.imageSha256.equals(returned.getString("image_sha256"))
                    &&action.x==returned.getInt("x")&&action.y==returned.getInt("y")
                    &&"general_app_visual_v8".equals(returned.getString("input_route")));
            else if(!"back".equals(action.action))need(action.nodeId.equals(returned.getString("node_id")));
        }else need(Boolean.FALSE.equals(returned.get("phone_input")));
        JSONObject row=new JSONObject().put("step",step).put("action",action.action).put("tool_returned_accepted",true)
                .put("historical_target_label",action.nodeLabel==null?JSONObject.NULL:boundedLabel(action.nodeLabel))
                .put("source_observation_id",action.observationId)
                .put("returned_receipt_sha256",GeneralAppContract.sha(returned.toString().getBytes(StandardCharsets.UTF_8)));
        if("type".equals(action.action))row.put("text_utf8_bytes",action.text.getBytes(StandardCharsets.UTF_8).length)
                .put("text_sha256",GeneralAppContract.sha(action.text.getBytes(StandardCharsets.UTF_8)));
        ReturnedPageFact fact=input?new ReturnedPageFact(step,observation,action,returned):null;
        pageFacts.add(fact);
        rows.add(row.toString());lastStep=step;generation=currentGeneration;target=currentTarget;packageName=action.packageName;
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
        int minimum=bytes(prompt)-original;
        if(minimum>budget)budget=Math.min(MAX_PROMPT_BYTES,hardBudget);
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
        JSONObject feedback=observedPageFeedback(prompt,current);
        if(feedback!=null){
            history.put("observed_page_feedback",feedback);
            if(bytes(prompt)-original>budget)history.remove("observed_page_feedback");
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
