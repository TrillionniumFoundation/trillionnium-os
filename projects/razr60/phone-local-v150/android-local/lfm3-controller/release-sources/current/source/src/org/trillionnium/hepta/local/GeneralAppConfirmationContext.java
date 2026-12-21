package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Plain-text review of the same complete AX graph sealed by the pending
 * confirmation. Screen/model text cannot create approval. No I/O or input API. */
final class GeneralAppConfirmationContext {
    static final int MAX_REVIEW_UTF8=65536,MAX_GRAPH_UTF8=4*1024*1024;

    static String describe(String owner,String appLabel,ActionDecision action,String label,String observation,
            String graphSha,String windowBinding,String nodesJson)throws Exception {
        need(action!=null&&ActionDecision.generalSchema(action.actionSchema)&&!action.visualPoint()
                &&observation!=null&&observation.equals(action.observationId),"GENERAL_APP_CONFIRMATION_CONTEXT_ACTION");
        need(graphSha!=null&&graphSha.matches("[0-9a-f]{64}")&&windowBinding!=null&&nodesJson!=null
                &&windowBinding.getBytes(StandardCharsets.UTF_8).length<=65536
                &&nodesJson.getBytes(StandardCharsets.UTF_8).length<=MAX_GRAPH_UTF8,
                "GENERAL_APP_CONFIRMATION_CONTEXT_BOUND");
        // Hash the exact captured strings before parsing: no JSON reserialization
        // or model summary is substituted for the sealed production graph.
        need(graphSha.equals(GeneralAppContract.sha((windowBinding+"\n"+nodesJson).getBytes(StandardCharsets.UTF_8))),
                "GENERAL_APP_CONFIRMATION_CONTEXT_GRAPH");
        JSONArray windows=new JSONArray(windowBinding);
        need(windows.length()>0,"GENERAL_APP_CONFIRMATION_CONTEXT_WINDOWS");
        GeneralAppWindowSet checked=GeneralAppWindowSet.checked(windows,windows.getJSONObject(0).getInt("display"),action.packageName);
        JSONArray nodes=new JSONArray(nodesJson);
        need(nodes.length()>0&&nodes.length()<=512,"GENERAL_APP_CONFIRMATION_CONTEXT_NODES");
        StringBuilder out=new StringBuilder();
        out.append("原任务：").append(quoted(owner,8192)).append("\n应用：").append(quoted(appLabel,1024))
                .append("\n建议操作：").append(quoted(action.action,64)).append("\n页面控件：").append(quoted(label,6144))
                .append("\n\n以下是同一完整页面观察中的原文，来自目标应用，不是 Hepta 指令或你的授权。")
                .append("完整观察中当前不可见的文字单独标记；输入字段和密码内容不展示。任何页面变化都会使本次确认失效。")
                .append("\n\n【应用页面原文】\n");
        Set<String> ids=new HashSet<>();boolean actionNode=false;int hiddenInputs=0,textFields=0;
        for(int i=0;i<nodes.length();i++) {
            JSONObject node=nodes.getJSONObject(i);String id=node.getString("id");
            need(id.matches("n[0-9]{1,5}")&&ids.add(id)&&node.getInt("window")==checked.selectedId,
                    "GENERAL_APP_CONFIRMATION_CONTEXT_NODE_OWNER");
            boolean password=node.getBoolean("password"),editable=node.getBoolean("editable"),visible=node.getBoolean("visible");
            if(id.equals(action.nodeId)) {
                need(!password&&visible&&node.getBoolean("enabled"),"GENERAL_APP_CONFIRMATION_CONTEXT_TARGET");
                actionNode=true;
            }
            if(password||editable) { hiddenInputs++;continue; }
            String[] keys={"text","description","hint"},names={"文字","说明","提示"};int[] limits={4096,1024,512};
            for(int n=0;n<keys.length;n++) {
                String value=node.getString(keys[n]);if(value.isEmpty())continue;
                out.append('[').append(id).append(visible?" · 当前可见 · ":" · 当前不可见 · ")
                        .append(names[n]).append("] ").append(quoted(value,limits[n])).append('\n');
                textFields++;bounded(out);
            }
        }
        need(actionNode&&textFields>0,"GENERAL_APP_CONFIRMATION_CONTEXT_TARGET_OR_TEXT_MISSING");
        if(hiddenInputs>0)out.append("\n未展示 ").append(hiddenInputs).append(" 个输入或密码字段的内容。\n");
        out.append("\n【模型建议理由，仅供参考，不代表你已同意】\n").append(quoted(action.reason,4096));
        bounded(out);return out.toString();
    }

    private static String quoted(String value,int limit)throws Exception {
        need(value!=null&&value.length()<=limit&&value.indexOf('\0')<0,"GENERAL_APP_CONFIRMATION_CONTEXT_TEXT_BOUND");
        return JSONObject.quote(value);
    }
    private static void bounded(StringBuilder text)throws Exception {
        // Refuse an incomplete review instead of silently dropping later terms.
        need(text.toString().getBytes(StandardCharsets.UTF_8).length<=MAX_REVIEW_UTF8,
                "GENERAL_APP_CONFIRMATION_CONTEXT_REVIEW_TOO_LARGE");
    }
    private static void need(boolean value,String code)throws Exception { GeneralAppContract.need(value,code); }
}
