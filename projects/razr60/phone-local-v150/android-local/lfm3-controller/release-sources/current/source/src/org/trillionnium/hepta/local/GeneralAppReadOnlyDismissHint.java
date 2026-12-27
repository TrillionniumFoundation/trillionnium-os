package org.trillionnium.hepta.local;

import java.util.Collection;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Presentation of a current, already offered optional login dismissal.
 * No action, policy, owner, node, grammar alternative or completion proof is
 * added here. The original dispatcher still reobserves and validates input. */
final class GeneralAppReadOnlyDismissHint {
    private GeneralAppReadOnlyDismissHint(){}

    static String describe(String original,String currentPackage,String observationId,
            Collection<String> actions,Map<String,String> currentLabels,JSONObject prompt){
        if(original==null)return null;
        try{
            if(!"com.jingdong.app.mall".equals(currentPackage)||observationId==null
                    ||!observationId.matches("[0-9a-f]{32}")||actions==null||!actions.contains("click")
                    ||currentLabels==null||prompt==null
                    ||!"hepta.general-app-task.v1".equals(prompt.get("task_schema"))
                    ||!currentPackage.equals(prompt.get("package"))
                    ||!observationId.equals(prompt.get("observation_id")))return original;
            JSONObject read=prompt.getJSONObject("literal_read_task");
            if(!"search".equals(read.get("kind"))||!Boolean.FALSE.equals(read.get("verified"))
                    ||!Boolean.FALSE.equals(read.get("grants_action_authority")))return original;
            String literal=read.getString("literal"),reason=read.getString("reason");
            if(literal.isEmpty()||literal.codePointCount(0,literal.length())>80
                    ||!("no_current_observation_after_accepted_input".equals(reason)
                        ||"no_accepted_literal_query_edit".equals(reason)))return original;
            JSONObject readOnly=prompt.getJSONObject("read_only_authentication_restriction");
            JSONObject authentication=prompt.getJSONObject("ordinary_authentication_surface_restriction");
            if(!Boolean.TRUE.equals(readOnly.get("authentication_not_requested"))
                    ||!Boolean.FALSE.equals(authentication.get("automatic_authentication_available"))
                    ||!restricted(readOnly)||!restricted(authentication)
                    ||prompt.getJSONArray("editable_nodes").length()!=0
                    ||prompt.getJSONObject("allowed_scroll").length()!=0
                    ||!Boolean.FALSE.equals(prompt.get("back_available")))return original;
            JSONArray offered=prompt.getJSONArray("allowed_click");
            if(offered.length()!=1)return original;
            String id=offered.getString(0);
            if(!id.matches("n[0-9]{1,6}")||!only(readOnly.getJSONArray("observed_dismiss_clicks"),id)
                    ||!only(authentication.getJSONArray("observed_dismiss_clicks"),id)
                    ||!"关闭".equals(prompt.getJSONObject("target_labels").get(id))
                    ||!"关闭".equals(currentLabels.get(id)))return original;
            JSONObject policies=prompt.getJSONObject("click_policy");
            if(policies.has(id)&&!"ordinary_local_navigation".equals(policies.get(id)))return original;
            return "当前观察的只读搜索被可关闭的登录提示挡住。请在本次 hepta_action 选择已提供的 click：node_id="
                    +id+"，node_label=关闭。关闭后重新观察，再按新菜单继续原词搜索。等待不会关闭此提示，尚未查询不能报告成功。"
                    +"只可使用当前已提供的关闭控件；不得填写账号或验证码、获取验证码、勾选协议或登录。若关闭后仍要求认证，如实报告 blocked by authentication。 "
                    +original;
        }catch(Exception unsupported){return original;}
    }

    private static boolean restricted(JSONObject value)throws Exception{
        return Boolean.TRUE.equals(value.get("only_observed_dismiss_clicks_offered"))
                &&Boolean.FALSE.equals(value.get("grants_action_authority"));
    }
    private static boolean only(JSONArray values,String id)throws Exception{
        return values.length()==1&&id.equals(values.get(0));
    }
}
