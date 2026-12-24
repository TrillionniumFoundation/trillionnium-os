package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Comparison/evidence only for the private original typed OPEN_SEARCH child.
 * No serialized ID, label, projection or receipt creates an input capability.
 * The generic AX comparator, original live grant, deadlines and claim stay in
 * their original callers. Only two non-input hint rows have variable fields. */
final class GeneralAppProductHomeContinuity {
    static final String MODE="same_live_typed_product_home_open_semantics";
    static final String SCHEMA="hepta.product-home-entry-input.v2";
    static final String ORIGINAL_MODE="same_live_ax_identity_and_subtree";
    private static final int MAX_RAW_BYTES=65536,MAX_CONTEXT_BYTES=131072;
    private GeneralAppProductHomeContinuity(){}

    static String currentTarget(JSONArray before,Collection<GeneralAppAxTargetContinuity.Entry> oldEntries,
            JSONArray current,Collection<GeneralAppAxTargetContinuity.Entry> newEntries,int window,
            String originalId)throws Exception{
        ProductSearchFields a=requirePair(before,current,window);
        need(a.open.id.equals(originalId),"ORIGINAL_TYPED_SWITCHER");
        ProductSearchFields b=home(current,window);
        String result=GeneralAppAxTargetContinuity.currentTarget(
                entries(before,oldEntries,a.open.path,window),
                entries(current,newEntries,b.open.path,window),originalId);
        need(b.open.id.equals(result),"CURRENT_TYPED_SWITCHER");
        return result;
    }
    /** Full HOME recognition is unchanged. Other raw selected-subtree fields,
     * ordered ancestor state and the complete HOME projection remain exact. */
    static ProductSearchFields requirePair(JSONArray before,JSONArray current,int window)throws Exception{
        ProductSearchFields a=home(before,window),b=home(current,window);
        need(a.open.path.equals(b.open.path)
                &&same(projection(a.homeEvidence()),projection(b.homeEvidence())),"COMPLETE_HOME_SEMANTICS");
        Map<String,JSONObject> old=rows(before,window),now=rows(current,window);
        String path=a.open.path;
        for(String suffix:new String[]{"","/0","/0/0"}){
            JSONObject left=old.get(path+suffix),right=now.get(path+suffix);
            need(left!=null&&right!=null,"COMPLETE_HINT_SUBTREE");
            need(same(state(left,false,path,true),state(right,false,path,true)),"NON_HINT_STATE_CHANGED");
        }
        String parent=path;
        while(parent.contains("/")){
            parent=parent.substring(0,parent.lastIndexOf('/'));
            need(old.containsKey(parent)&&now.containsKey(parent)
                    &&same(state(old.get(parent),true,path,false),state(now.get(parent),true,path,false)),
                    "ORDERED_ANCESTOR_STATE");
        }
        return a;
    }
    private static ProductSearchFields home(JSONArray value,int window)throws Exception{
        rows(value,window);
        ProductSearchFields fields=ProductSearchFields.inspect(value,window,false);
        need(fields.phase==ProductSearchWorkflow.Phase.HOME&&fields.open!=null,"COMPLETE_PINNED_HOME");
        return fields;
    }
    private static JSONArray projection(JSONObject home)throws Exception{
        JSONArray p=new JSONArray(home.getJSONArray("projection").toString());
        need(p.length()==7,"HOME_PROJECTION_SIZE");
        p.getJSONArray(1).put(4,""); // non-input LinearLayout.description only
        p.getJSONArray(2).put(3,""); // non-input TextView.text only
        p.getJSONArray(2).getJSONArray(20).put(2,0); // TextView right bound only
        return p;
    }
    private static JSONObject state(JSONObject raw,boolean ancestor,String root,boolean semantic)throws Exception{
        JSONObject value=new JSONObject(raw.toString());
        value.remove("id");value.remove("parent");value.remove("path");
        if(ancestor)value.remove("children");
        if(semantic&&raw.getString("path").equals(root+"/0"))value.put("description","");
        if(semantic&&raw.getString("path").equals(root+"/0/0")){
            value.put("text","");value.getJSONArray("bounds").put(2,0);
        }
        return value;
    }
    private static List<GeneralAppAxTargetContinuity.Entry> entries(JSONArray raw,
            Collection<GeneralAppAxTargetContinuity.Entry> supplied,String root,int window)throws Exception{
        Map<String,JSONObject> paths=rows(raw,window);Map<String,JSONObject> ids=new HashMap<>();
        for(JSONObject row:paths.values())need(ids.put(row.getString("id"),row)==null,"DUPLICATE_RAW_ID");
        need(supplied!=null&&supplied.size()==raw.length(),"LIVE_INVENTORY_SIZE");
        List<GeneralAppAxTargetContinuity.Entry> out=new ArrayList<>();Set<String> used=new HashSet<>();
        for(GeneralAppAxTargetContinuity.Entry e:supplied){
            need(e!=null&&e.identity!=null&&used.add(e.id),"LIVE_ENTRY_REQUIRED");
            JSONObject n=ids.get(e.id);
            need(n!=null&&n.getString("parent").equals(e.parent)&&n.getString("path").equals(e.path)
                    &&n.getInt("children")==e.children
                    &&same(new JSONObject(e.state),state(n,false,root,false))
                    &&same(new JSONObject(e.ancestorState),state(n,true,root,false)),"RAW_LIVE_ENTRY_BINDING");
            out.add(new GeneralAppAxTargetContinuity.Entry(e.id,e.parent,e.path,e.children,e.identity,
                    state(n,false,root,true).toString(),e.ancestorState));
        }
        return out;
    }
    private static Map<String,JSONObject> rows(JSONArray raw,int window)throws Exception{
        need(raw!=null&&raw.length()>0&&raw.length()<=512&&window>=0,"COMPLETE_RAW_ROWS");
        Set<String> keys=new HashSet<>(Arrays.asList("id","path","parent","text","description","hint",
                "showing_hint_text","resource","class","visible","enabled","clickable","editable","password",
                "scrollable","heading","collection","focused","selected","checkable","checked",
                "children","window","bounds","actions"));
        Map<String,JSONObject> paths=new LinkedHashMap<>();Set<String> ids=new HashSet<>();
        for(int i=0;i<raw.length();i++){
            JSONObject n=raw.getJSONObject(i);need(n.length()==keys.size(),"RAW_NODE_FIELDS");
            for(Iterator<String> it=n.keys();it.hasNext();)need(keys.contains(it.next()),"RAW_NODE_FIELDS");
            for(String k:new String[]{"id","path","parent","text","description","hint","resource","class"})
                need(n.get(k) instanceof String,"RAW_NODE_STRING");
            for(String k:new String[]{"showing_hint_text","visible","enabled","clickable","editable","password",
                    "scrollable","heading","collection","focused","selected","checkable","checked"})
                need(n.get(k) instanceof Boolean,"RAW_NODE_BOOLEAN");
            need(n.getString("id").matches("n[0-9]{1,5}")&&n.getString("path").matches("0(?:/(?:0|[1-9][0-9]{0,2}))*")
                    &&ids.add(n.getString("id"))&&paths.put(n.getString("path"),n)==null,"RAW_NODE_UNIQUE");
            need(integer(n.get("window"))&&n.getInt("window")==window&&integer(n.get("children"))
                    &&n.getInt("children")>=0&&n.getInt("children")<=512,"RAW_NODE_INTEGER");
            JSONArray box=n.getJSONArray("bounds"),actions=n.getJSONArray("actions");need(box.length()==4,"RAW_BOUNDS");
            for(int j=0;j<4;j++)need(integer(box.get(j)),"RAW_BOUNDS_INTEGER");
            Set<Integer> offered=new HashSet<>();need(actions.length()<=128,"RAW_ACTION_BOUND");
            for(int j=0;j<actions.length();j++)need(integer(actions.get(j))&&offered.add(actions.getInt(j)),"RAW_ACTIONS");
        }
        need(paths.containsKey("0")&&paths.get("0").getString("parent").isEmpty(),"RAW_ROOT");
        for(Map.Entry<String,JSONObject> row:paths.entrySet()){
            String path=row.getKey();JSONObject n=row.getValue();int count=0;
            for(String candidate:paths.keySet())if(candidate.startsWith(path+"/")
                    &&candidate.lastIndexOf('/')==path.length())count++;
            need(count==n.getInt("children"),"RAW_COMPLETE_CHILDREN");
            for(int j=0;j<count;j++)need(paths.containsKey(path+"/"+j),"RAW_CONTIGUOUS_CHILDREN");
            if(!"0".equals(path)){
                JSONObject parent=paths.get(path.substring(0,path.lastIndexOf('/')));
                need(parent!=null&&parent.getString("id").equals(n.getString("parent")),"RAW_PARENT");
            }
        }
        return paths;
    }
    static String continuityForIntent(JSONObject row,JSONObject source,JSONObject prepared)throws Exception{
        if(!MODE.equals(row.optString("target_continuity")))return ORIGINAL_MODE;
        requireKind(row);
        need(source.getInt("window_id")==prepared.getInt("window_id"),"INTENT_WINDOW");
        requirePair(source.getJSONArray("nodes"),prepared.getJSONArray("nodes"),source.getInt("window_id"));
        return MODE;
    }
    static void requireKind(JSONObject row)throws Exception{
        JSONObject child=row.getJSONObject("tool_workflow");
        need(MODE.equals(row.getString("target_continuity"))&&"click".equals(row.getString("action"))
                &&"tool_workflow".equals(row.getString("actor_kind"))&&Boolean.FALSE.equals(row.get("model_issued"))
                &&"open_search".equals(child.getString("semantic_role"))&&"click".equals(child.getString("action"))
                &&"tool_workflow".equals(child.getString("actor_kind"))&&Boolean.FALSE.equals(child.get("model_issued")),
                "ORIGINAL_TYPED_OPEN_SEARCH_ONLY");
    }
    static void attachFinal(JSONObject context,JSONArray nodes,String windowMeta)throws Exception{
        String raw=nodes.toString();
        need(raw.getBytes(StandardCharsets.UTF_8).length<=MAX_RAW_BYTES&&windowMeta!=null
                &&windowMeta.getBytes(StandardCharsets.UTF_8).length<=8192,"FINAL_RAW_BOUND");
        need(hash(windowMeta).equals(context.getString("window_set_sha256"))
                &&hash(windowMeta+"\n"+raw).equals(context.getString("final_graph_sha256")),"FINAL_RAW_HASH");
        context.put("target_continuity",MODE).put("final_nodes_json",raw).put("final_window_set_json",windowMeta)
                .put("same_live_target_and_ordered_ancestors",true).put("same_live_hint_children",true)
                .put("permitted_hint_fields",new JSONArray(Arrays.asList("hint.description","term.text","term.bounds.right")));
        need(context.toString().getBytes(StandardCharsets.UTF_8).length<=MAX_CONTEXT_BYTES,"FINAL_CONTEXT_BOUND");
    }
    /** History-only validation; the caller still holds the actual original Child.
     * A successful original final read is required, never invented from C. */
    static void requireReturned(JSONObject source,JSONObject returned)throws Exception{
        requireKind(returned);JSONObject ctx=returned.getJSONObject("product_home_entry_context");
        JSONObject last=returned.getJSONObject("final_input_read");
        need(SCHEMA.equals(ctx.getString("schema"))&&MODE.equals(ctx.getString("target_continuity"))
                &&MODE.equals(last.getString("target_continuity"))&&Boolean.TRUE.equals(last.get("complete"))
                &&Boolean.TRUE.equals(ctx.get("same_live_target_and_ordered_ancestors"))
                &&Boolean.TRUE.equals(ctx.get("same_live_hint_children"))
                &&Boolean.FALSE.equals(ctx.get("grants_action_authority"))
                &&Boolean.FALSE.equals(ctx.get("input_or_model_replayed"))
                &&same(ctx.get("permitted_hint_fields"),new JSONArray(Arrays.asList("hint.description","term.text","term.bounds.right"))),
                "RETURNED_SEMANTIC_KIND");
        String raw=ctx.getString("final_nodes_json"),meta=ctx.getString("final_window_set_json");
        need(raw.getBytes(StandardCharsets.UTF_8).length<=MAX_RAW_BYTES&&meta.getBytes(StandardCharsets.UTF_8).length<=8192
                &&ctx.toString().getBytes(StandardCharsets.UTF_8).length<=MAX_CONTEXT_BYTES,"RETURNED_RAW_BOUND");
        need(hash(meta).equals(last.getString("window_set_sha256"))
                &&hash(meta+"\n"+raw).equals(last.getString("graph_sha256"))
                &&same(new JSONArray(meta),source.getJSONArray("window_set")),"RETURNED_RAW_HASH");
        for(String k:new String[]{"task_id","generation","owner_sha256","target_sha256"})
            need(ctx.getString(k).equals(source.getString(k))&&ctx.getString(k).equals(returned.getString(k)),"RETURNED_SCOPE");
        need(ctx.getString("parent_model_run_id").equals(returned.getString("model_run_id"))
                &&ctx.getString("source_observation_id").equals(source.getString("observation_id"))
                &&ctx.getString("prepared_observation_id").equals(returned.getString("fresh_observation_id"))
                &&ctx.getString("source_graph_sha256").equals(source.getString("graph_sha256"))
                &&ctx.getString("prepared_graph_sha256").equals(returned.getString("graph_sha256"))
                &&ctx.getString("final_graph_sha256").equals(last.getString("graph_sha256"))
                &&ctx.getString("window_set_sha256").equals(last.getString("window_set_sha256")),"RETURNED_GRAPH_JOIN");
        for(String k:new String[]{"display_id","window_id","task_id_android"})
            need(ctx.getInt(k)==source.getInt(k)&&ctx.getInt(k)==returned.getInt(k)&&ctx.getInt(k)==last.getInt(k),"RETURNED_WINDOW");
        JSONArray nodes=new JSONArray(raw);ProductSearchFields initial=requirePair(source.getJSONArray("nodes"),nodes,source.getInt("window_id"));
        ProductSearchFields finalHome=home(nodes,source.getInt("window_id"));
        need(same(initial.homeEvidence(),ctx.get("source"))&&same(finalHome.homeEvidence(),ctx.get("final"))
                &&same(projection(initial.homeEvidence()),projection(ctx.getJSONObject("prepared")))
                &&initial.open.id.equals(returned.getString("proposed_node_id"))
                &&finalHome.open.id.equals(last.getString("current_node_id"))
                &&finalHome.open.path.equals(last.getString("current_node_path"))
                &&ctx.getJSONObject("prepared").getString("node_id").equals(returned.getString("node_id")),"RETURNED_COMPLETE_HOME");
        long finished=ctx.getLong("finished_elapsed_ms"),deadline=last.getLong("original_preparation_deadline_elapsed_ms");
        need(ctx.getLong("original_preparation_deadline_elapsed_ms")==deadline
                &&last.getLong("finished_elapsed_ms")<=finished&&finished<=returned.getLong("finished_elapsed_ms")
                &&finished<last.getLong("read_deadline_elapsed_ms")&&last.getLong("read_deadline_elapsed_ms")<=deadline,"RETURNED_TIME");
    }
    private static boolean integer(Object value){return value instanceof Integer||value instanceof Long;}
    private static String hash(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    private static boolean same(Object a,Object b)throws Exception{
        if(a==JSONObject.NULL||b==JSONObject.NULL)return a==b;
        if(a instanceof JSONObject&&b instanceof JSONObject){
            JSONObject x=(JSONObject)a,y=(JSONObject)b;if(x.length()!=y.length())return false;
            for(Iterator<String> keys=x.keys();keys.hasNext();){String k=keys.next();if(!y.has(k)||!same(x.get(k),y.get(k)))return false;}
            return true;
        }
        if(a instanceof JSONArray&&b instanceof JSONArray){
            JSONArray x=(JSONArray)a,y=(JSONArray)b;if(x.length()!=y.length())return false;
            for(int i=0;i<x.length();i++)if(!same(x.get(i),y.get(i)))return false;return true;
        }
        return a!=null&&b!=null&&a.getClass()==b.getClass()&&a.equals(b);
    }
    private static void need(boolean ok,String code){if(!ok)throw new IllegalStateException("GENERAL_PRODUCT_HOME_SEMANTIC_"+code);}
}
