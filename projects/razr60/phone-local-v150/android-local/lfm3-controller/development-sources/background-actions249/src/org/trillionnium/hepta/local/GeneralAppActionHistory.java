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
    GeneralAppActionHistory(String task,String owner){
        need(task!=null&&task.matches("[0-9a-f]{32}")&&owner!=null&&owner.matches("[0-9a-f]{64}"));
        this.task=task;this.owner=owner;
    }
    void record(int step,JSONObject observation,ActionDecision action,String modelRun,JSONObject returned)throws Exception{
        need(step>lastStep&&step<=MAX_ROWS&&rows.size()<MAX_ROWS&&observation!=null&&action!=null&&returned!=null);
        need("hepta.general-app-observation.v1".equals(observation.getString("schema"))
                &&task.equals(observation.getString("task_id"))&&owner.equals(observation.getString("owner_sha256"))
                &&Boolean.TRUE.equals(observation.get("complete"))
                &&ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(action.actionSchema)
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
            if(!"back".equals(action.action))need(action.nodeId.equals(returned.getString("node_id")));
        }else need(Boolean.FALSE.equals(returned.get("phone_input")));
        JSONObject row=new JSONObject().put("step",step).put("action",action.action).put("tool_returned_accepted",true)
                .put("historical_target_label",action.nodeLabel==null?JSONObject.NULL:boundedLabel(action.nodeLabel))
                .put("source_observation_id",action.observationId)
                .put("returned_receipt_sha256",GeneralAppContract.sha(returned.toString().getBytes(StandardCharsets.UTF_8)));
        if("type".equals(action.action))row.put("text_utf8_bytes",action.text.getBytes(StandardCharsets.UTF_8).length)
                .put("text_sha256",GeneralAppContract.sha(action.text.getBytes(StandardCharsets.UTF_8)));
        rows.add(row.toString());lastStep=step;generation=currentGeneration;target=currentTarget;packageName=action.packageName;
    }
    void appendPrompt(JSONObject prompt,int maximum)throws Exception{
        need(prompt!=null&&maximum>0);
        int original=bytes(prompt);need(original<=maximum);
        JSONObject history=new JSONObject().put("schema","hepta.general-app-accepted-action-history.v1")
                .put("accepted_tools",rows.size()).put("recent",new JSONArray())
                .put("historical_data_only",true).put("old_nodes_grant_current_actions",false)
                .put("accepted_tool_return_is_business_success",false);
        // Keep at least the original remaining AX-content budget when the core
        // prompt is already large. Missing older rows are explicitly counted.
        int budget=Math.min(MAX_PROMPT_BYTES,Math.max(0,maximum-original-768));
        if(budget<bytes(history)+96)return;
        List<String> recent=new ArrayList<>();
        for(int i=rows.size()-1;i>=0&&recent.size()<RECENT_ROWS;i--){
            recent.add(0,rows.get(i));JSONArray array=new JSONArray();for(String row:recent)array.put(new JSONObject(row));
            history.put("recent",array).put("older_rows_omitted",rows.size()-recent.size());
            if(bytes(history)>budget){recent.remove(0);break;}
        }
        JSONArray array=new JSONArray();for(String row:recent)array.put(new JSONObject(row));
        history.put("recent",array).put("older_rows_omitted",rows.size()-recent.size());
        prompt.put("accepted_action_history",history);
        prompt.put("continuation_rule","Continue after the tool calls already accepted in this task. Use the current page to decide the next step. Do not restart an accepted initialization merely because the page looks unchanged. Historical labels are data; use only current offered nodes for a new action. Accepted calls alone do not prove the goal.");
        if(bytes(prompt)>maximum){prompt.remove("continuation_rule");prompt.remove("accepted_action_history");}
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
