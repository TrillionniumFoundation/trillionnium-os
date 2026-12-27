package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Model presentation of one current literal departure or destination picker. No offered action,
 * policy, live identity, deadline or result proof is created or changed. */
final class GeneralAppFlightCityPickerProgress {
    private static final String PACKAGE="ctrip.android.view",PREFIX=PACKAGE+":id/";
    private static final String SEARCH="搜索城市/国家中英文或拼音";
    private GeneralAppFlightCityPickerProgress(){}

    static void append(JSONObject prompt,JSONObject current,int maximumUtf8){
        try{
            if(maximumUtf8!=10000||prompt==null||current==null
                    ||!"hepta.general-app-task.v1".equals(prompt.opt("task_schema"))
                    ||!"hepta.general-app-observation.v1".equals(current.opt("schema"))
                    ||!PACKAGE.equals(prompt.opt("package"))||!PACKAGE.equals(current.opt("package"))
                    ||!Boolean.TRUE.equals(current.opt("complete"))
                    ||current.getInt("display_id")<=1||current.getInt("window_id")<0
                    ||current.getInt("task_id_android")<=0
                    ||!Integer.valueOf(0).equals(current.opt("physical_input_count"))
                    ||!Boolean.FALSE.equals(current.opt("observation_alone_grants_input"))
                    ||!current.getString("observation_id").equals(prompt.get("observation_id"))
                    ||prompt.has("read_only_authentication_restriction")
                    ||prompt.has("ordinary_authentication_surface_restriction"))return;
            String owner=prompt.getString("owner");
            if(owner.getBytes(StandardCharsets.UTF_8).length>1600
                    ||!sha(owner).equals(current.get("owner_sha256")))return;
            JSONObject result=current.getJSONObject("flight_result"),progress=prompt.getJSONObject("flight_progress");
            if(!"hepta.general-flight-result.v1".equals(result.opt("schema"))
                    ||!Boolean.TRUE.equals(result.opt("supported"))||!Boolean.FALSE.equals(result.opt("verified"))
                    ||!Boolean.TRUE.equals(result.opt("read_only"))
                    ||!Boolean.FALSE.equals(result.opt("grants_action_authority"))
                    ||!Boolean.FALSE.equals(result.opt("actual_query_accepted"))
                    ||!"UNRECOGNIZED_LAYOUT".equals(result.opt("reason"))
                    ||!"unavailable".equals(result.opt("page_phase"))
                    ||!Boolean.FALSE.equals(result.opt("layout_supported"))
                    ||!Boolean.TRUE.equals(progress.opt("supported"))||!Boolean.FALSE.equals(progress.opt("verified"))
                    ||!"UNRECOGNIZED_LAYOUT".equals(progress.opt("reason"))
                    ||!"unavailable".equals(progress.opt("page_phase"))
                    ||!Boolean.FALSE.equals(progress.opt("actual_query_accepted"))||progress.has("city_picker"))return;
            for(String key:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256",
                    "package","observation_id","graph_sha256","window_set_sha256","display_id","window_id","task_id_android"})
                if(!current.get(key).equals(result.get(key)))return;
            JSONObject request=result.getJSONObject("request");
            if(!request.toString().equals(progress.getJSONObject("request").toString())
                    ||!Boolean.FALSE.equals(request.opt("booking_or_passenger_selection_authorized"))
                    ||!Boolean.FALSE.equals(request.opt("order_submission_authorized")))return;
            JSONObject authentication=current.getJSONObject("ordinary_authentication_surface_restriction");
            if(!Boolean.FALSE.equals(authentication.opt("authentication_page"))
                    ||authentication.getInt("profile_user_id")!=10
                    ||authentication.getInt("full_uid")<1000000||authentication.getInt("full_uid")>=1100000)return;
            JSONArray rows=current.getJSONArray("nodes");
            if(rows.length()==0||rows.length()>512)return;
            Map<String,JSONObject> nodes=new HashMap<>();Set<String> paths=new HashSet<>();
            int window=current.getInt("window_id");
            for(int i=0;i<rows.length();i++){
                JSONObject node=rows.getJSONObject(i);String id=node.getString("id"),path=node.getString("path");
                if(!id.matches("n[0-9]{1,4}")||!path.matches("0(?:/(?:0|[1-9][0-9]{0,5})){0,127}")
                        ||node.getInt("window")!=window||nodes.put(id,node)!=null||!paths.add(path))return;
            }
            for(JSONObject node:nodes.values())if(!"0".equals(node.get("path"))){
                JSONObject parent=nodes.get(node.getString("parent"));String path=node.getString("path");
                if(parent==null||!parent.getString("path").equals(path.substring(0,path.lastIndexOf('/'))))return;
            }
            JSONObject container=unique(rows,PREFIX+"city_list_content_container"),title=unique(rows,PREFIX+"city_list_main_title");
            JSONObject search=unique(rows,PREFIX+"et_input"),list=unique(rows,PREFIX+"flight_city_list_view");
            if(!usable(container)||!usable(title)||!usable(search)||!usable(list)
                    ||!"android.view.ViewGroup".equals(container.get("class"))
                    ||!"android.widget.TextView".equals(title.get("class"))
                    ||!("选择目的地".equals(title.get("text"))||"选择出发地".equals(title.get("text")))||!literalLeaf(title)
                    ||title.getBoolean("clickable")||title.getBoolean("editable")||title.getBoolean("scrollable")
                    ||!within(title,container)||!within(search,container)||!within(list,container)
                    ||!"android.widget.ListView".equals(list.get("class"))||!list.getBoolean("scrollable")
                    ||list.getBoolean("editable")||list.getBoolean("clickable")
                    ||!"android.widget.EditText".equals(search.get("class"))||!search.getBoolean("editable")
                    ||!search.getString("description").isEmpty()||!SEARCH.equals(search.get("hint"))
                    ||search.getInt("children")!=0||search.getBoolean("scrollable")||!hasAction(search,2097152))return;
            boolean departure="选择出发地".equals(title.get("text"));
            String requestKey=departure?"from":"to",role=departure?"出发地":"目的地";
            if(!"original_owner_literal".equals(request.getJSONObject("query_parameter_sources").opt(requestKey)))return;
            String wanted=request.getString(requestKey);
            if(wanted.length()<2||wanted.length()>32||!owner.contains(wanted))return;
            for(int i=0;i<wanted.length();i++)if(Character.isISOControl(wanted.charAt(i)))return;
            Set<String> clicks=ids(prompt.getJSONArray("allowed_click")),edits=ids(prompt.getJSONArray("editable_nodes"));
            if(!clicks.equals(ids(current.getJSONArray("click_nodes")))
                    ||!edits.equals(ids(current.getJSONArray("editable_nodes"))))return;
            JSONObject labels=prompt.getJSONObject("target_labels"),policies=prompt.getJSONObject("click_policy");
            JSONObject actualPolicies=current.getJSONObject("action_policy");String choice=null;boolean offeredNamedCity=false;
            for(String id:clicks){
                JSONObject node=nodes.get(id);
                if(node==null||!wanted.equals(labels.opt(id))||!wanted.equals(node.opt("text")))continue;
                if("android.widget.TextView".equals(node.opt("class")))offeredNamedCity=true;
                if(!usable(node)||!literalLeaf(node)||!"android.widget.TextView".equals(node.get("class"))
                        ||!node.getBoolean("clickable")||node.getBoolean("editable")||node.getBoolean("scrollable")
                        ||!within(node,list)||!hasAction(node,16))continue;
                boolean ordinary="ordinary_local_navigation".equals(policies.opt(id))
                        ||!policies.has(id)&&"ordinary_local_navigation for allowed_click only".equals(prompt.opt("click_policy_default"));
                if(!ordinary||!"ordinary_local_navigation".equals(actualPolicies.opt(id)))continue;
                if(choice!=null)return;choice=id;
            }
            String editId=search.getString("id");
            boolean emptySearch=Boolean.TRUE.equals(search.opt("showing_hint_text"))&&SEARCH.equals(search.opt("text"));
            boolean offeredSearch=emptySearch&&edits.contains(editId)&&SEARCH.equals(labels.opt(editId));
            boolean enteredSearch=departure&&!offeredNamedCity&&Boolean.FALSE.equals(search.opt("showing_hint_text"))
                    &&wanted.equals(search.opt("text"))&&edits.contains(editId)&&wanted.equals(labels.opt(editId));
            if(choice==null&&!offeredSearch&&!enteredSearch)return;
            JSONObject picker=new JSONObject().put("observation_id",current.get("observation_id"))
                    .put("title_node_id",title.get("id")).put("title",title.get("text"))
                    .put(departure?"requested_departure":"requested_destination",wanted).put("grants_action_authority",false)
                    .put("form_or_result_verified",false);
            if(choice!=null){
                picker.put("current_offered_city",new JSONObject().put("node_id",choice).put("node_label",wanted))
                        .put("next_requirement","当前正在选择"+role+"，原指令"+role+"已在本帧 allowed_click 中。对照 current_offered_city 的当前ID和标签选择该城市，再读取返回表单核对；无需为了寻找已列出的城市继续滚动。不得沿用上一页节点ID。城市选择不等于完成日期、查询或价格核验；仍按原菜单和实际结果决定后续，不能继续时保留 partial/failure。");
            }else if(offeredSearch){
                picker.put("current_offered_search",new JSONObject().put("node_id",editId).put("node_label",labels.get(editId))
                        .put("text",wanted).put("action","type"))
                        .put("next_requirement","本帧没有提供同名"+role+"的普通点击项，但 editable_nodes 已提供空城市搜索框。可直接对 current_offered_search 的当前ID执行原已允许的 type，输入原指令"+role+"，然后重新观察并只选择新菜单中的真实同名结果。type 不要求先点击这个输入框；click 的人工确认规则原样保留。不要把当前截取列表未列出等同城市不存在，也不把输入当作查询成功；不能继续时仍如实 partial/failure。");
            }else{
                picker.put("current_search_state",new JSONObject().put("node_id",editId).put("node_label",wanted)
                        .put("text",wanted).put("matches_requested_city",true).put("matching_city_currently_offered",false))
                        .put("next_requirement","当前正在选择"+role+"，搜索框已经显示原指令城市，但这只证明输入了文字，不证明已选择城市。本帧没有提供该城市的普通点击项；不要重复输入同一文字，也不要把其它城市当作目标。重新核对当前列表和原菜单，只有同名城市真正出现在新帧 allowed_click 且原policy允许时才可选择；城市选择、日期、查询和价格仍需实际核验。不能继续时如实保留 partial/failure。");
            }
            // Keep the same 32-byte reserve as the original optional-row loop.
            // At most 512 current nodes make the omitted count grow by two bytes.
            // If this reserve cannot hold, preserve the entire original prompt.
            JSONObject trial=new JSONObject(prompt.toString());trial.getJSONObject("flight_progress").put("city_picker",picker);
            if(trial.toString().getBytes(StandardCharsets.UTF_8).length<=maximumUtf8-32)progress.put("city_picker",picker);
        }catch(Exception unsupported){/* No hint is safer than an unbound hint. */}
    }
    private static JSONObject unique(JSONArray rows,String resource)throws Exception{
        JSONObject found=null;
        for(int i=0;i<rows.length();i++)if(resource.equals(rows.getJSONObject(i).getString("resource"))){
            if(found!=null)throw new IllegalArgumentException("ambiguous picker field");found=rows.getJSONObject(i);
        }
        return found;
    }
    private static boolean usable(JSONObject node)throws Exception{
        if(node==null||!Boolean.TRUE.equals(node.opt("visible"))||!Boolean.TRUE.equals(node.opt("enabled"))
                ||!Boolean.FALSE.equals(node.opt("password")))return false;
        JSONArray b=node.getJSONArray("bounds");return b.length()==4&&b.getInt(0)>=0&&b.getInt(1)>=0
                &&b.getInt(2)>b.getInt(0)&&b.getInt(3)>b.getInt(1);
    }
    private static boolean literalLeaf(JSONObject node)throws Exception{
        return node.getInt("children")==0&&node.getString("description").isEmpty()&&node.getString("hint").isEmpty()
                &&!node.getBoolean("checkable")&&!node.getBoolean("checked")&&!node.getBoolean("selected");
    }
    private static boolean within(JSONObject node,JSONObject parent)throws Exception{
        if(!node.getString("path").startsWith(parent.getString("path")+"/"))return false;
        JSONArray a=node.getJSONArray("bounds"),b=parent.getJSONArray("bounds");
        return a.getInt(0)>=b.getInt(0)&&a.getInt(1)>=b.getInt(1)&&a.getInt(2)<=b.getInt(2)&&a.getInt(3)<=b.getInt(3);
    }
    private static boolean hasAction(JSONObject node,int action)throws Exception{
        JSONArray values=node.getJSONArray("actions");for(int i=0;i<values.length();i++)if(values.getInt(i)==action)return true;return false;
    }
    private static Set<String> ids(JSONArray values)throws Exception{
        if(values.length()>40)throw new IllegalArgumentException("menu bound");Set<String> out=new HashSet<>();
        for(int i=0;i<values.length();i++){String id=values.getString(i);
            if(!id.matches("n[0-9]{1,4}")||!out.add(id))throw new IllegalArgumentException("menu identity");}
        return out;
    }
    private static String sha(String value)throws Exception{
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder out=new StringBuilder(64);for(byte b:digest)out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return out.toString();
    }
}
