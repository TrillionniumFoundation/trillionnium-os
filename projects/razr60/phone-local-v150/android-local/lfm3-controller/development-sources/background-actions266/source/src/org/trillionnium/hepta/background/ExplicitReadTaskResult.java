package org.trillionnium.hepta.background;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Conservative semantics over the complete AX graph already bound by the
 * live observer. This pure consumer cannot authorize actions or certify ownership. */
public final class ExplicitReadTaskResult {
    private ExplicitReadTaskResult(){}
    private static final class Row {
        final String id,parent,text,description,resource,clazz;
        final boolean visible,editable,clickable,heading,collection;
        Row(JSONObject j)throws Exception{
            id=s(j,"id");parent=s(j,"parent");text=s(j,"text");description=s(j,"description");resource=s(j,"resource");clazz=s(j,"class");
            visible=b(j,"visible");editable=b(j,"editable");clickable=b(j,"clickable");heading=b(j,"heading");collection=b(j,"collection");
            need(id.matches("n[1-9][0-9]{0,4}")&&(parent.isEmpty()||parent.matches("n[1-9][0-9]{0,4}")),"EXPLICIT_RESULT_NODE_ID");
        }
        String context(){return (resource+" "+clazz+" "+text+" "+description).toLowerCase(Locale.ROOT);}
    }
    public static JSONObject verify(ExplicitReadTaskIntent intent,JSONArray nodes,boolean effectAccepted,boolean queryTyped,
            String beforeGraphSha,String currentGraphSha)throws Exception{
        need(intent!=null&&nodes!=null&&nodes.length()>0&&nodes.length()<=512&&ProfileIdentity.hash(currentGraphSha),"EXPLICIT_RESULT_ARGUMENTS");
        Map<String,Row> rows=new LinkedHashMap<>();
        for(int i=0;i<nodes.length();i++){Row row=new Row(nodes.getJSONObject(i));need(rows.put(row.id,row)==null,"EXPLICIT_RESULT_DUPLICATE_NODE");}
        for(Row row:rows.values()){
            Row cursor=row;int depth=0;
            while(!cursor.parent.isEmpty()){need(++depth<=64&&rows.containsKey(cursor.parent),"EXPLICIT_RESULT_ANCESTOR_UNKNOWN");cursor=rows.get(cursor.parent);}
        }
        JSONObject result=new JSONObject().put("schema","hepta.explicit-read-task-result.v1").put("intent_sha256",intent.sha256)
                .put("current_graph_sha256",currentGraphSha).put("verified",false).put("kind",intent.kind)
                .put("scope","current selected App read task only").put("ownership_verified_by_this_consumer",false)
                .put("positive_node_ids",new JSONArray());
        if(!effectAccepted||!ProfileIdentity.hash(beforeGraphSha)||beforeGraphSha.equals(currentGraphSha))return result.put("reason","no_post_action_state_change");
        JSONArray positive=result.getJSONArray("positive_node_ids");
        if("browse".equals(intent.kind)){
            Row title=null,contents=null;
            for(Row n:rows.values())if(n.visible){
                if(n.collection||n.clazz.matches(".*(?:RecyclerView|ListView)"))contents=n;
                if(!n.editable&&!n.clickable&&intent.exactLiteral(n.text)){
                    boolean navigation=n.resource.toLowerCase(Locale.ROOT).matches(".*(?:toolbar|breadcrumb|current_path).*"),clickAncestor=false;
                    Row parent=rows.get(n.parent);
                    while(parent!=null){clickAncestor|=parent.clickable;navigation|=parent.context().matches(".*(?:toolbar|actionbar|breadcrumb|path_bar).* ".trim());parent=rows.get(parent.parent);}
                    if(!clickAncestor&&(n.heading||navigation))title=n;
                }
            }
            if(title!=null&&contents!=null&&!title.id.equals(contents.id)){
                positive.put(title.id).put(contents.id);return result.put("verified",true).put("reason","post_action_directory_heading_and_contents");
            }
            return result.put("reason","directory_heading_or_contents_not_established");
        }
        if(!queryTyped)return result.put("reason","no_accepted_literal_query_edit");
        Row query=null,actual=null;
        for(Row n:rows.values())if(n.visible){
            if(n.editable&&intent.literal.equals(n.text)){query=n;continue;}
            if(n.editable||n.text.isEmpty()||ExplicitReadTaskIntent.searchLabel(n.text))continue;
            boolean resultContainer=false,history=false;Row parent=rows.get(n.parent);
            while(parent!=null){String context=parent.context();
                history|=context.matches(".*(?:suggest|history|recent_search|recommend|搜索历史|最近搜索|搜索建议|推荐搜索).* ".trim());
                resultContainer|=context.matches(".*(?:result_list|search_result|searchresult|empty_result|no_result).* ".trim());parent=rows.get(parent.parent);}
            if(resultContainer&&!history&&(n.text.contains(intent.literal)||n.text.matches(".*(?:无搜索结果|没有找到|未找到|No results|Nothing found).*")))actual=n;
        }
        if(query!=null&&actual!=null){positive.put(query.id).put(actual.id);return result.put("verified",true).put("reason","post_query_actual_result_or_empty_container");}
        return result.put("reason","search_result_provenance_unestablished");
    }
    private static String s(JSONObject j,String k)throws Exception{return ExplicitAgentContract.string(j,k);}
    private static boolean b(JSONObject j,String k)throws Exception{need(j.get(k) instanceof Boolean,"EXPLICIT_RESULT_BOOLEAN");return j.getBoolean(k);}
    private static void need(boolean value,String code)throws Exception{ExplicitAgentContract.need(value,code);}
}
