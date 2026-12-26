package org.trillionnium.hepta.local;

import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Data comparison for one already-authorized typed OPEN_SEARCH. It neither
 * constructs a Child nor grants input. Live identities are supplied separately;
 * JSON evidence, node IDs and matching text cannot reconstruct that custody. */
final class ProductHomeControlContinuity {
    static final String CONTINUITY="same_live_ax_identity_and_product_home_control";
    static final String CONTEXT="hepta.product-home-entry-input.v2";
    static final String FRAME="hepta.product-home-control-dependencies.v1";
    static final String POLICY="only_read_only_hint_description_text_and_text_right_bound";
    private static final String[] STATE={"text","description","hint","showing_hint_text","resource","class",
            "visible","enabled","clickable","editable","password","scrollable","heading","collection","focused",
            "selected","checkable","checked","children","window","bounds","actions"};
    private static final String[] BOOL={"showing_hint_text","visible","enabled","clickable","editable","password",
            "scrollable","heading","collection","focused","selected","checkable","checked"};
    private static final Set<String> NODE_KEYS=new HashSet<>(Arrays.asList(STATE));
    static {NODE_KEYS.addAll(Arrays.asList("id","path","parent"));}
    private ProductHomeControlContinuity(){}

    /** Optional only on the initial source. Once selected, a later unsupported
     * frame is refused; no final-read or post-intent fallback is provided. */
    static Frame optional(JSONArray rows,int window){
        try{return inspect(rows,window);}catch(Exception unsupported){return null;}
    }
    static Frame inspect(JSONArray rows,int window)throws Exception{
        ProductSearchFields fields=ProductSearchFields.inspect(rows,window,false);
        need(fields.phase==ProductSearchWorkflow.Phase.HOME&&fields.open!=null,"COMPLETE_HOME_REQUIRED");
        return new Frame(rows,fields);
    }

    static final class Frame {
        final String targetPath,targetId,hintPath,termPath;
        final int window,count;
        private final Map<String,JSONObject> all;
        private final SortedSet<String> paths,fixed;
        private final List<String> roles;
        private final String normalized,home,evidence;
        private Frame(JSONArray rows,ProductSearchFields fields)throws Exception{
            this.window=fields.open.window;this.all=readRows(rows,window);
            need(all.size()>0&&all.size()<=512,"COMPLETE_ROW_BOUND");this.count=all.size();
            JSONObject h=fields.homeEvidence();this.home=h.toString();
            this.targetPath=fields.open.path;this.targetId=fields.open.id;
            this.hintPath=targetPath+"/0";this.termPath=hintPath+"/0";
            JSONArray p=h.getJSONArray("projection");
            List<String> roleList=new ArrayList<>();
            for(int i=0;i<6;i++)roleList.add(p.getJSONArray(i).getString(0));
            if(!p.isNull(6))roleList.add(p.getJSONArray(6).getString(0));
            this.roles=Collections.unmodifiableList(roleList);
            TreeSet<String> wanted=new TreeSet<>();
            for(String role:roles){
                String at=role;
                while(true){wanted.add(at);if("0".equals(at))break;
                    need(at.contains("/"),"DEPENDENCY_PARENT");at=at.substring(0,at.lastIndexOf('/'));}
            }
            need(wanted.size()<=32&&all.keySet().containsAll(wanted),"DEPENDENCY_BOUND");
            this.paths=Collections.unmodifiableSortedSet(wanted);
            TreeSet<String> fixedPaths=new TreeSet<>(wanted);fixedPaths.remove(hintPath);fixedPaths.remove(termPath);
            this.fixed=Collections.unmodifiableSortedSet(fixedPaths);
            Map<String,JSONObject> dependencies=subset(all,paths);requireRelatedRows(dependencies);
            this.normalized=normalize(dependencies,hintPath,termPath);
            JSONObject e=new JSONObject().put("schema",FRAME).put("complete_node_count",count)
                    .put("home_entry",h).put("dependency_rows",rows(dependencies))
                    .put("scope","typed_open_search_control_dependencies").put("grants_action_authority",false);
            this.evidence=e.toString();need(evidence.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=65536,
                    "DEPENDENCY_EVIDENCE_BOUND");
        }
        boolean sameControl(Frame other){
            return other!=null&&window==other.window&&roles.equals(other.roles)&&normalized.equals(other.normalized);
        }
        Set<String> fixedPaths(){return fixed;}
        Set<String> hintPaths(){return new TreeSet<>(Arrays.asList(hintPath,termPath));}
        JSONObject evidence()throws Exception{return new JSONObject(evidence);}
        JSONObject home()throws Exception{return new JSONObject(home);}
        boolean entryMatches(GeneralAppAxTargetContinuity.Entry entry)throws Exception{
            JSONObject n=all.get(entry.path);
            if(n==null||!entry.id.equals(n.getString("id"))||!entry.parent.equals(n.getString("parent"))
                    ||entry.children!=n.getInt("children"))return false;
            JSONObject state=new JSONObject(entry.state);
            return state(n,null,null).toString().equals(state(state,null,null).toString());
        }
        /** Independently check serialized dependency evidence against an actual
         * complete source. This returns no Frame usable by the live comparator. */
        Map<String,JSONObject> verifyEvidence(JSONObject value)throws Exception{
            keys(value,new HashSet<>(Arrays.asList("schema","complete_node_count","home_entry",
                    "dependency_rows","scope","grants_action_authority")));
            need(FRAME.equals(value.getString("schema"))
                    &&"typed_open_search_control_dependencies".equals(value.getString("scope"))
                    &&Boolean.FALSE.equals(value.get("grants_action_authority")),"EVIDENCE_DOMAIN");
            int size=integer(value.get("complete_node_count"));
            Map<String,JSONObject> current=readRows(value.getJSONArray("dependency_rows"),window);
            need(size>=current.size()&&size<=512&&current.keySet().equals(paths),"DEPENDENCY_PATHS");
            requireRelatedRows(current);
            need(normalized.equals(normalize(current,hintPath,termPath)),"CONTROL_STATE_CHANGED");
            JSONObject expectedHome=new JSONObject(home);JSONArray projection=new JSONArray();
            for(int i=0;i<4;i++)projection.put(legacyProject(current.get(roles.get(i))));
            JSONObject selectedHome=current.get(roles.get(4)),pager=current.get(roles.get(5));
            projection.put(new JSONArray().put(selectedHome.get("path")).put(selectedHome.get("resource"))
                    .put(selectedHome.get("class")).put(selectedHome.get("text")).put(selectedHome.get("selected"))
                    .put(selectedHome.get("window")).put(selectedHome.get("bounds")));
            projection.put(new JSONArray().put(pager.get("path")).put(pager.get("resource")).put(pager.get("class"))
                    .put(pager.get("window")).put(pager.get("bounds")));
            projection.put(roles.size()==6?JSONObject.NULL:legacyProject(current.get(roles.get(6))));
            expectedHome.put("node_id",current.get(targetPath).getString("id")).put("projection",projection)
                    .put("original_observed_label",ObservedTargetLabels.project(current.get(hintPath).getString("description")));
            need(same(expectedHome,value.getJSONObject("home_entry")),"ACTUAL_HOME_PROJECTION");
            return current;
        }
        private void requireRelatedRows(Map<String,JSONObject> current)throws Exception{
            need(current.keySet().equals(paths),"DEPENDENCY_PATHS");
            for(Map.Entry<String,JSONObject> row:current.entrySet()){
                String p=row.getKey();JSONObject n=row.getValue();
                if("0".equals(p))need(n.getString("parent").isEmpty(),"ROOT_PARENT");
                else{
                    String parent=p.substring(0,p.lastIndexOf('/'));JSONObject a=current.get(parent);
                    need(a!=null&&a.getString("id").equals(n.getString("parent"))
                            &&Integer.parseInt(p.substring(p.lastIndexOf('/')+1))<a.getInt("children"),"ORDERED_PARENT");
                }
            }
            JSONObject target=current.get(targetPath),hint=current.get(hintPath),term=current.get(termPath);
            need(target!=null&&hint!=null&&term!=null&&target.getInt("children")==1
                    &&hint.getInt("children")==1&&term.getInt("children")==0,"TWO_HINT_ROLES");
            Set<Integer> allowed=new TreeSet<>(Arrays.asList(4,8,64,256,512,131072,16908342));
            for(JSONObject n:Arrays.asList(hint,term)){
                need(n.getBoolean("visible")&&n.getBoolean("enabled"),"READ_ONLY_HINT_CURRENT");
                for(String k:new String[]{"clickable","editable","password","scrollable","heading","collection",
                        "focused","selected","checkable","checked","showing_hint_text"})
                    need(!n.getBoolean(k),"READ_ONLY_HINT_STATE");
                need(n.getString("hint").isEmpty()&&actions(n).equals(allowed),"READ_ONLY_HINT_ACTIONS");
            }
            need(hint.getString("text").isEmpty()&&term.getString("description").isEmpty()
                    &&!term.getString("text").trim().isEmpty()
                    &&hint.getString("description").equals("搜索"+term.getString("text")),"READ_ONLY_HINT_PAIR");
            need(within(hint.getJSONArray("bounds"),target.getJSONArray("bounds"))
                    &&within(term.getJSONArray("bounds"),hint.getJSONArray("bounds")),"READ_ONLY_HINT_GEOMETRY");
        }
    }

    /** Returned facts only. The production caller additionally presents the
     * exact entered in-process Child; this cannot authorize or replay input. */
    static void requireReturned(JSONObject source,ActionDecision action,JSONObject returned)throws Exception{
        need(action!=null&&"click".equals(action.action)&&action.toolChildOrigin instanceof GeneralAppProductSearchTool.Child,
                "RETURNED_TYPED_CHILD");
        GeneralAppProductSearchTool.Child child=(GeneralAppProductSearchTool.Child)action.toolChildOrigin;
        need("open_search".equals(child.step.role)&&child.step.source.phase==ProductSearchWorkflow.Phase.HOME,
                "RETURNED_OPEN_SEARCH_ONLY");
        child.requireDispatch(source.getString("task_id"),source.getString("authorization_sha256"),
                returned.getString("model_run_id"),action);
        requireReturnedData(source,returned);
    }
    static void requireReturnedData(JSONObject source,JSONObject returned)throws Exception{
        need(CONTINUITY.equals(returned.getString("target_continuity"))
                &&"click".equals(returned.getString("action"))
                &&"open_search".equals(returned.getJSONObject("tool_workflow").getString("semantic_role")),
                "RETURNED_DATA_DOMAIN");
        Frame original=inspect(source.getJSONArray("nodes"),source.getInt("window_id"));
        JSONObject context=returned.getJSONObject("product_home_entry_context"),last=returned.getJSONObject("final_input_read");
        keys(context,new HashSet<>(Arrays.asList("schema","task_id","generation","owner_sha256","target_sha256",
                "parent_model_run_id","source_observation_id","prepared_observation_id","source_graph_sha256",
                "prepared_graph_sha256","final_graph_sha256","window_set_sha256","display_id","window_id",
                "task_id_android","source","prepared","final","finished_elapsed_ms","original_preparation_deadline_elapsed_ms",
                "grants_action_authority","input_or_model_replayed","comparison_policy","full_subtree_identity_equality_claimed",
                "old_hint_identity_reuse_forbidden","live_control_identity_required")));
        need(CONTEXT.equals(context.getString("schema"))&&CONTINUITY.equals(last.getString("target_continuity"))
                &&POLICY.equals(context.getString("comparison_policy"))
                &&Boolean.FALSE.equals(context.get("full_subtree_identity_equality_claimed"))
                &&Boolean.TRUE.equals(context.get("old_hint_identity_reuse_forbidden"))
                &&Boolean.TRUE.equals(context.get("live_control_identity_required"))
                &&Boolean.FALSE.equals(context.get("grants_action_authority"))
                &&Boolean.FALSE.equals(context.get("input_or_model_replayed")),"RETURNED_DATA_POLICY");
        need(same(original.evidence(),context.getJSONObject("source"))
                &&same(original.home(),source.getJSONObject("product_home_entry")),"RETURNED_ORIGINAL_SOURCE");
        Map<String,JSONObject> prepared=original.verifyEvidence(context.getJSONObject("prepared"));
        Map<String,JSONObject> current=original.verifyEvidence(context.getJSONObject("final"));
        need(original.targetId.equals(returned.getString("proposed_node_id"))
                &&prepared.get(original.targetPath).getString("id").equals(returned.getString("node_id"))
                &&current.get(original.targetPath).getString("id").equals(last.getString("current_node_id"))
                &&original.targetPath.equals(returned.getString("node_path"))
                &&original.targetPath.equals(last.getString("current_node_path")),"RETURNED_TARGET");
        for(String key:new String[]{"task_id","generation","owner_sha256","target_sha256"})
            need(source.getString(key).equals(context.getString(key)),"RETURNED_SCOPE");
        need(returned.getString("model_run_id").equals(context.getString("parent_model_run_id"))
                &&source.getString("observation_id").equals(context.getString("source_observation_id"))
                &&returned.getString("fresh_observation_id").equals(context.getString("prepared_observation_id"))
                &&source.getString("graph_sha256").equals(context.getString("source_graph_sha256"))
                &&returned.getString("graph_sha256").equals(context.getString("prepared_graph_sha256"))
                &&last.getString("graph_sha256").equals(context.getString("final_graph_sha256"))
                &&source.getString("window_set_sha256").equals(context.getString("window_set_sha256")),
                "RETURNED_READ_JOIN");
        for(String key:new String[]{"display_id","window_id","task_id_android"})
            need(source.getInt(key)==context.getInt(key),"RETURNED_WINDOW");
        long finished=context.getLong("finished_elapsed_ms");
        need(context.getLong("original_preparation_deadline_elapsed_ms")==last.getLong("original_preparation_deadline_elapsed_ms")
                &&last.getLong("finished_elapsed_ms")<=finished&&finished<=returned.getLong("finished_elapsed_ms")
                &&finished<last.getLong("read_deadline_elapsed_ms"),"RETURNED_ORIGINAL_CLOCK");
    }

    private static Map<String,JSONObject> readRows(JSONArray rows,int window)throws Exception{
        need(rows!=null&&rows.length()>0&&rows.length()<=512,"ROW_BOUND");
        Map<String,JSONObject> out=new TreeMap<>();Set<String> ids=new HashSet<>();
        for(int i=0;i<rows.length();i++){
            JSONObject n=new JSONObject(rows.getJSONObject(i).toString());keys(n,NODE_KEYS);
            need(n.get("path") instanceof String&&n.get("id") instanceof String,"ID_PATH_TYPES");
            String p=n.getString("path"),id=n.getString("id");
            need(p.matches("0(?:/(?:0|[1-9][0-9]{0,2}))*")&&id.matches("n[0-9]+")
                    &&ids.add(id)&&out.put(p,n)==null,"UNIQUE_ROWS");
            for(String k:new String[]{"parent","text","description","hint","resource","class"})
                need(n.get(k) instanceof String&&n.getString(k).length()<=4096&&n.getString(k).indexOf('\0')<0,"STRING_FIELD");
            for(String k:BOOL)need(n.get(k) instanceof Boolean,"BOOLEAN_FIELD");
            int children=integer(n.get("children"));
            need(children>=0&&children<=512&&integer(n.get("window"))==window,"ROW_SCOPE");
            JSONArray b=n.getJSONArray("bounds");need(b.length()==4,"BOUNDS");
            for(int j=0;j<4;j++)integer(b.get(j));
            actions(n);
        }
        return Collections.unmodifiableMap(out);
    }
    private static int integer(Object value){
        need(value instanceof Integer||value instanceof Long,"INTEGER_FIELD");
        long x=((Number)value).longValue();need(x>=Integer.MIN_VALUE&&x<=Integer.MAX_VALUE,"INTEGER_RANGE");return (int)x;
    }
    private static Set<Integer> actions(JSONObject n)throws Exception{
        Set<Integer> out=new TreeSet<>();JSONArray a=n.getJSONArray("actions");
        need(a.length()<=128,"ACTION_BOUND");for(int i=0;i<a.length();i++){int id=integer(a.get(i));need(id>0&&out.add(id),"UNIQUE_ACTIONS");}
        return out;
    }
    private static JSONArray state(JSONObject n,String hint,String term)throws Exception{
        String path=n.optString("path","");JSONArray out=new JSONArray();
        for(String key:STATE){
            Object value=n.get(key);
            if(key.equals("actions"))value=new JSONArray(actions(n));
            else if(path.equals(hint)&&key.equals("description")||path.equals(term)&&key.equals("text"))value=JSONObject.NULL;
            else if(path.equals(term)&&key.equals("bounds")){
                JSONArray b=n.getJSONArray("bounds");value=new JSONArray().put(b.getInt(0)).put(b.getInt(1)).put(JSONObject.NULL).put(b.getInt(3));}
            out.put(value);
        }
        return out;
    }
    private static String normalize(Map<String,JSONObject> nodes,String hint,String term)throws Exception{
        JSONArray out=new JSONArray();for(Map.Entry<String,JSONObject> e:nodes.entrySet()){
            String p=e.getKey();out.put(new JSONArray().put(p).put("0".equals(p)?"":p.substring(0,p.lastIndexOf('/')))
                    .put(state(e.getValue(),hint,term)));}
        return out.toString();
    }
    private static JSONArray legacyProject(JSONObject n)throws Exception{
        JSONArray a=new JSONArray();
        for(String key:new String[]{"path","resource","class","text","description","hint","showing_hint_text",
                "visible","enabled","clickable","editable","password","scrollable","heading","collection",
                "selected","checkable","checked","children","window","bounds"})a.put(n.get(key));
        return a.put(new JSONArray(actions(n)));
    }
    private static boolean within(JSONArray b,JSONArray p)throws Exception{
        return b.getInt(0)>=p.getInt(0)&&b.getInt(1)>=p.getInt(1)&&b.getInt(2)<=p.getInt(2)
                &&b.getInt(3)<=p.getInt(3)&&b.getInt(2)>b.getInt(0)&&b.getInt(3)>b.getInt(1);
    }
    private static Map<String,JSONObject> subset(Map<String,JSONObject> all,Set<String> paths){
        Map<String,JSONObject> out=new TreeMap<>();for(String p:paths)out.put(p,all.get(p));return out;
    }
    private static JSONArray rows(Map<String,JSONObject> values){JSONArray out=new JSONArray();for(JSONObject n:values.values())out.put(n);return out;}
    private static Set<String> keys(JSONObject v){Set<String> s=new HashSet<>();Iterator<String> i=v.keys();while(i.hasNext())s.add(i.next());return s;}
    private static void keys(JSONObject v,Set<String> expected){need(keys(v).equals(expected),"EXACT_FIELDS");}
    private static boolean same(Object a,Object b)throws Exception{
        if(a instanceof JSONObject&&b instanceof JSONObject){
            JSONObject x=(JSONObject)a,y=(JSONObject)b;if(!keys(x).equals(keys(y)))return false;
            for(String k:keys(x))if(!same(x.get(k),y.get(k)))return false;return true;
        }
        if(a instanceof JSONArray&&b instanceof JSONArray){
            JSONArray x=(JSONArray)a,y=(JSONArray)b;if(x.length()!=y.length())return false;
            for(int i=0;i<x.length();i++)if(!same(x.get(i),y.get(i)))return false;return true;
        }
        return a==null?b==null:a.equals(b);
    }
    private static void need(boolean yes,String why){if(!yes)throw new IllegalArgumentException("PRODUCT_HOME_CONTROL_"+why);}
}
