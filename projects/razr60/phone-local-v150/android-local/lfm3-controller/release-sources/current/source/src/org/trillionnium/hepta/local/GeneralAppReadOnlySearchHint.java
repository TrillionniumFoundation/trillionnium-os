package org.trillionnium.hepta.local;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Presentation and ordering of one already offered JD search control.
 * No node, action, policy exception, input authority or result proof is added.
 * Each subsequent action retains the original live Android validation. */
final class GeneralAppReadOnlySearchHint {
    private GeneralAppReadOnlySearchHint(){}

    static String describe(String original,String currentPackage,String observationId,
            Collection<String> actions,Map<String,String> currentLabels,JSONObject prompt){
        if(original==null)return null;
        String id=search(currentPackage,observationId,actions,currentLabels,prompt);
        if(id==null)return original;
        return "本次原词尚未输入，当前菜单已有可用搜索控件。下一步在 hepta_action 选择 click：node_id="
                +id+"，node_label=搜索。点击后重新观察；仅在新菜单提供编辑框时原样输入 literal，再按新观察提交查询。"
                +"现在滚动首页、分类或推荐不能完成原词搜索；此搜索点击本身也不是完成证据。"
                +"尚未输入并读回真实查询结果时不要报告成功；若新页面要求认证或没有可用编辑控件，如实报告限制。 "
                +original;
    }

    /** Move an existing item to the front of its own enum. Never mutate the
     * prompt, change the set or reorder unrelated packages/profile dialects. */
    static JSONArray orderedClicks(String currentPackage,String observationId,
            Collection<String> actions,Map<String,String> currentLabels,JSONObject prompt,JSONArray original){
        String id=search(currentPackage,observationId,actions,currentLabels,prompt);
        if(id==null||original==null)return original;
        try{
            JSONArray offered=prompt.getJSONArray("allowed_click");
            if(!offered.toString().equals(original.toString()))return original;
            JSONArray ordered=new JSONArray().put(id);
            for(int i=0;i<original.length();i++)if(!id.equals(original.getString(i)))ordered.put(original.getString(i));
            return ordered.length()==original.length()?ordered:original;
        }catch(Exception unsupported){return original;}
    }

    private static String search(String currentPackage,String observationId,
            Collection<String> actions,Map<String,String> currentLabels,JSONObject prompt){
        try{
            if(!"com.jingdong.app.mall".equals(currentPackage)||observationId==null
                    ||!observationId.matches("[0-9a-f]{32}")||actions==null||!actions.contains("click")
                    ||currentLabels==null||prompt==null
                    ||!"hepta.general-app-task.v1".equals(prompt.get("task_schema"))
                    ||!currentPackage.equals(prompt.get("package"))
                    ||!observationId.equals(prompt.get("observation_id"))
                    ||prompt.has("read_only_authentication_restriction")
                    ||prompt.has("ordinary_authentication_surface_restriction")
                    ||prompt.has("read_only_search_proposal")
                    ||prompt.getJSONArray("editable_nodes").length()!=0)return null;
            JSONObject read=prompt.getJSONObject("literal_read_task");
            if(!"search".equals(read.get("kind"))||!Boolean.FALSE.equals(read.get("verified"))
                    ||!Boolean.FALSE.equals(read.get("grants_action_authority")))return null;
            String literal=read.getString("literal"),reason=read.getString("reason");
            if(literal.isEmpty()||literal.codePointCount(0,literal.length())>80
                    ||!("no_accepted_literal_query_edit".equals(reason)
                        ||"no_current_observation_after_accepted_input".equals(reason))
                    ||!read.getString("next_requirement").startsWith("本次原词尚未输入。")
                    ||!("在京东搜索“"+literal+"”，只查看搜索结果。").equals(prompt.get("owner")))return null;
            for(int i=0;i<literal.length();i++)if(Character.isISOControl(literal.charAt(i)))return null;
            JSONArray offered=prompt.getJSONArray("allowed_click");
            JSONObject labels=prompt.getJSONObject("target_labels"),policies=prompt.getJSONObject("click_policy");
            Set<String> seen=new HashSet<>();String selected=null;
            for(int i=0;i<offered.length();i++){
                String id=offered.getString(i);
                if(!id.matches("n[0-9]{1,6}")||!seen.add(id)||!currentLabels.containsKey(id)
                        ||!currentLabels.get(id).equals(labels.getString(id)))return null;
                if(!"搜索".equals(labels.getString(id)))continue;
                // MobiPromptProjection removes allowed ordinary entries and
                // records this exact default. Absence without it is unknown.
                boolean ordinary=policies.has(id)?"ordinary_local_navigation".equals(policies.get(id)):
                        "ordinary_local_navigation for allowed_click only".equals(prompt.opt("click_policy_default"));
                if(selected!=null||!ordinary)return null;
                selected=id;
            }
            return selected;
        }catch(Exception unsupported){return null;}
    }
}
