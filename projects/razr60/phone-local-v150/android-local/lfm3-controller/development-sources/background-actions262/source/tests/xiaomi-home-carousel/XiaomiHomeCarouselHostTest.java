package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Snapshot;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Node;

/** Complete actual recorded censuses plus explicitly synthetic negative mutations.
 * The observation id and Intent below are comparator fixtures, never an App
 * publication, real Session attempt, current phone observation or input permit. */
public final class XiaomiHomeCarouselHostTest {
    static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static Map<String,Object> originalA,originalB;
    static String installed;
    static final String ROW="0/0/1/1/0",CARD=ROW+"/1",LEAF=CARD+"/0";
    static void yes(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object x){return (Map<String,Object>)x;}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> nodes(Map<String,Object> x){return (List<Map<String,Object>>)x.get("native_nodes");}
    static Object deepCopy(Object x){
        if(x instanceof Map){Map<String,Object> out=new LinkedHashMap<String,Object>();for(Map.Entry<String,Object> e:map(x).entrySet())out.put(e.getKey(),deepCopy(e.getValue()));return out;}
        if(x instanceof List){List<Object> out=new ArrayList<Object>();for(Object v:(List<?>)x)out.add(deepCopy(v));return out;}
        if(x==null||x instanceof String||x instanceof Boolean||x instanceof Number)return x;
        throw new AssertionError("unexpected fixture value type: "+x.getClass());
    }
    static Map<String,Object> copy(Map<String,Object> x){Map<String,Object> out=map(deepCopy(x));yes(x.equals(out),"recursive fixture copy preserves all keys including null values");return out;}
    static Map<String,Object> node(Map<String,Object> x,String path){for(Map<String,Object> n:nodes(x))if(path.equals(n.get("path")))return n;throw new AssertionError("missing fixture node "+path);}
    static Snapshot snapshot(Map<String,Object> x)throws Exception{return XiaomiActualHintReplay.snapshot(x,installed);}
    interface Mutation{void change(Map<String,Object> a,Map<String,Object> b);}
    static void record(String name,boolean accepted,String why){Map<String,Object> x=new LinkedHashMap<String,Object>();x.put("name",name);x.put("accepted",accepted);x.put("reason",why);cases.add(x);}
    static Map<String,Object> accept(String name,Map<String,Object> a,Map<String,Object> b)throws Exception{
        Snapshot left=snapshot(a),right=snapshot(b);
        Map<String,Object> proof=NativeXiaomiSearchInputObservation.compareHome(left,right);
        yes(Boolean.FALSE.equals(proof.get("grants_action_authority")),name+": no action permission");
        yes(Boolean.FALSE.equals(proof.get("banner_click_authorized")),name+": no banner input");
        yes(!Boolean.TRUE.equals(proof.get("image_carousel_click_authorized")),name+": no image card input");
        yes(Boolean.TRUE.equals(proof.get("fresh_action_validation_required")),name+": fresh validation mandatory");
        yes(Boolean.TRUE.equals(proof.get("full_census_compared")),name+": full census");
        yes(((Number)proof.get("before_visited_nodes")).intValue()==77&&((Number)proof.get("after_visited_nodes")).intValue()==77,name+": no node omissions");
        yes(left.sha.equals(proof.get("before_snapshot_sha256"))&&right.sha.equals(proof.get("after_snapshot_sha256")),name+": original complete values bound");
        record(name,true,"complete comparator only");return proof;
    }
    static void reject(String name,Mutation mutation)throws Exception{
        Map<String,Object> a=copy(originalA),b=copy(originalB);mutation.change(a,b);
        try{NativeXiaomiSearchInputObservation.compareHome(snapshot(a),snapshot(b));throw new AssertionError(name+": unexpected acceptance");}
        catch(IllegalArgumentException expected){yes(true,name);record(name,false,expected.getMessage());}
    }
    static void mutateNodeBoth(Map<String,Object> a,Map<String,Object> b,String path,String key,Object value){node(a,path).put(key,value);node(b,path).put(key,value);}
    static void replaceNode(Map<String,Object> to,Map<String,Object> from,String path){List<Map<String,Object>> list=nodes(to);for(int i=0;i<list.size();i++)if(path.equals(list.get(i).get("path"))){list.set(i,copy(node(from,path)));return;}throw new AssertionError(path);}
    static NativeActionSnapshotCheck.Intent intent(Snapshot a,String purpose,String target,long started){
        Map<String,Object> ids=new TreeMap<String,Object>();for(String key:NativeActionSnapshotCheck.PROFILE_AUTHORITY)ids.put(key,a.env.get(key));
        Node n=a.node(target);return new NativeActionSnapshotCheck.Intent(purpose,NativeActionSnapshotCheck.XIAOMI,target,n.label,
            (String)n.v.get("ref_signature_sha256"),"11111111111111111111111111111111","n1",
            "2222222222222222222222222222222222222222222222222222222222222222",null,ids,started,started+7000);
    }
    public static void main(String[] args)throws Exception{
        Map<String,Object> raw=map(XiaomiActualHintReplay.plain(new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8))));
        Map<String,Object> result=map(XiaomiActualHintReplay.plain(new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8))));
        installed=(String)map(map(result.get("completion_evidence")).get("profile_target")).get("apk_set_sha256");
        originalA=map(raw.get("before"));originalB=map(raw.get("after"));boolean candidate="candidate".equals(args[2]);
        yes(candidate||"baseline".equals(args[2]),"explicit qualification mode");
        yes(snapshot(copy(originalA)).sha.equals(snapshot(originalA).sha),"cloned real before full snapshot SHA identical");
        yes(snapshot(copy(originalB)).sha.equals(snapshot(originalB).sha),"cloned real after full snapshot SHA identical");
        String inputBefore=new JSONObject(raw).toString();
        accept("real_before_self",originalA,originalA);accept("real_after_self",originalB,originalB);
        if(candidate){
            Map<String,Object> proof=accept("actual143_rejected_screenshot_pair_now_classified",originalA,originalB);
            yes(((List<?>)proof.get("changed_paths")).size()==11,"all eleven real changes remain recorded");
            Map<String,Object> rows=map(proof.get("validated_non_target_image_carousel_rows"));
            yes(rows.size()==1&&"same_disjoint_image_carousel_row_horizontal_geometry_only".equals(rows.get(ROW)),"existing strict row predicate reused");
            Map<String,Object> compact=NativeXiaomiSearchInputObservation.homeCaptureSummary(proof,"33333333333333333333333333333333-home-history.json",1000,
                "4444444444444444444444444444444444444444444444444444444444444444","pre_encoding");
            yes(new JSONObject(compact).toString().getBytes(StandardCharsets.UTF_8).length<8192,"bounded compact history metadata");
            yes(!compact.containsKey("search_role_facts")&&compact.containsKey("search_role_facts_sha256"),"full roles remain in bound history");
        }else reject("actual143_original_refusal_reproduced",(a,b)->{});
        Map<String,Object> hintOnly=copy(originalB);
        for(int slot=0;slot<4;slot++){replaceNode(hintOnly,originalA,ROW+"/"+slot);replaceNode(hintOnly,originalA,ROW+"/"+slot+"/0");}
        accept("synthetic_combination_hint_only_still_accepted",originalA,hintOnly);
        if(candidate){Map<String,Object> rowOnly=copy(originalB);for(String path:Arrays.asList("0/0/3","0/0/3/0","0/0/3/0/0"))replaceNode(rowOnly,originalA,path);
            accept("synthetic_combination_row_only_accepted",originalA,rowOnly);}

        for(final String key:Arrays.asList("editable","password","focused","checkable","checked","selected","scrollable"))
            reject("card_capability_"+key,(a,b)->mutateNodeBoth(a,b,CARD,key,Boolean.TRUE));
        for(final String key:Arrays.asList("enabled","clickable","action_click"))
            reject("card_required_fact_"+key,(a,b)->mutateNodeBoth(a,b,CARD,key,Boolean.FALSE));
        for(final String key:Arrays.asList("editable","password","focused","checkable","checked","selected","scrollable","clickable","action_click"))
            reject("image_capability_"+key,(a,b)->mutateNodeBoth(a,b,LEAF,key,Boolean.TRUE));
        reject("image_disabled",(a,b)->mutateNodeBoth(a,b,LEAF,"enabled",Boolean.FALSE));
        for(final String path:Arrays.asList(CARD,LEAF)){
            reject("nonempty_text_"+path,(a,b)->mutateNodeBoth(a,b,path,"text","price 1"));
            reject("input_hash_"+path,(a,b)->mutateNodeBoth(a,b,path,"input_sha256",String.join("",Collections.nCopies(64,"a"))));
            reject("unknown_scroll_metadata_"+path,(a,b)->mutateNodeBoth(a,b,path,"scroll_actions","unknown"));
            reject("unknown_ime_metadata_"+path,(a,b)->mutateNodeBoth(a,b,path,"ime_enter","unknown"));
        }
        reject("image_description_changes_meaning",(a,b)->mutateNodeBoth(a,b,LEAF,"description","Buy now"));
        reject("card_description_not_empty",(a,b)->mutateNodeBoth(a,b,CARD,"description","Buy now"));
        reject("image_reference_not_recomputed",(a,b)->node(b,LEAF).put("ref_signature_sha256",String.join("",Collections.nCopies(64,"0"))));
        reject("row_itself_changed",(a,b)->node(b,ROW).put("ref_signature_sha256",String.join("",Collections.nCopies(64,"0"))));
        reject("row_children_not_four",(a,b)->mutateNodeBoth(a,b,ROW,"children",Integer.valueOf(3)));
        reject("unexpected_card_child",(a,b)->mutateNodeBoth(a,b,CARD,"children",Integer.valueOf(2)));
        reject("foreign_image_package",(a,b)->node(b,LEAF).put("package","other.app"));
        reject("foreign_image_window",(a,b)->node(b,LEAF).put("window_id",Integer.valueOf(603)));
        reject("image_vertical_geometry",(a,b)->mutateNodeBoth(a,b,LEAF,"bounds",Arrays.asList(48,1034,410,1368)));
        reject("image_outside_row",(a,b)->mutateNodeBoth(a,b,LEAF,"bounds",Arrays.asList(-1,1033,410,1368)));
        reject("visible_image_inverted",(a,b)->node(b,LEAF).put("bounds",Arrays.asList(410,1033,48,1368)));
        reject("hidden_image_keeps_positive_reference",(a,b)->node(b,LEAF).put("visible",Boolean.FALSE));
        reject("row_overlaps_query_entry",(a,b)->{
            for(Map<String,Object> s:Arrays.asList(a,b))for(Map<String,Object> n:nodes(s))if(((String)n.get("path")).equals("0/0/1/1")||((String)n.get("path")).startsWith("0/0/1/1/")){
                List<?> r=(List<?>)n.get("bounds");n.put("bounds",Arrays.asList(r.get(0),Integer.valueOf(350),r.get(2),r.get(3)));}
        });
        reject("query_entry_changed",(a,b)->node(b,"0/0/3").put("clickable",Boolean.FALSE));
        reject("search_icon_changed",(a,b)->node(b,"0/0/4").put("description","Other"));
        reject("global_navigation_changed",(a,b)->node(b,"0/5").put("selected",Boolean.FALSE));
        reject("root_ancestor_changed",(a,b)->node(b,"0").put("label","changed"));
        reject("pending_census_nodes",(a,b)->map(b.get("read")).put("pending_nodes_at_stop",Integer.valueOf(1)));
        reject("omitted_census_text",(a,b)->map(b.get("read")).put("nodes_omitted_by_text_limit",Integer.valueOf(1)));
        reject("incomplete_native_census",(a,b)->map(b.get("read")).put("native_observation_complete",Boolean.FALSE));
        reject("missing_actual_node",(a,b)->nodes(b).remove(nodes(b).size()-1));
        reject("foreign_owner",(a,b)->map(b.get("identity")).put("owner_sha256",String.join("",Collections.nCopies(64,"0"))));
        reject("foreign_profile_token",(a,b)->map(b.get("identity")).put("profile_task_token_id","55555555-5555-5555-5555-555555555555"));
        reject("expired_original_pair",(a,b)->map(b.get("read")).put("read_completed_elapsed_ms",Long.valueOf(((Number)map(a.get("read")).get("read_completed_elapsed_ms")).longValue()+12001)));
        reject("reversed_original_pair",(a,b)->map(b.get("read")).put("read_completed_elapsed_ms",Long.valueOf(((Number)map(a.get("read")).get("read_completed_elapsed_ms")).longValue()-1)));
        // Unchanged action comparator: a historical proof does not authorize card input.
        Snapshot sa=snapshot(originalA),sb=snapshot(originalB);long first=((Number)sa.env.get("captured_elapsed_ms")).longValue(),last=((Number)sb.env.get("captured_elapsed_ms")).longValue();
        Map<String,Object> action=NativeActionSnapshotCheck.compare(intent(sa,NativeActionSnapshotCheck.SEARCH,"0/0/3",first),sa,sb,last);
        yes(Boolean.FALSE.equals(action.get("grants_dispatch"))&&Boolean.TRUE.equals(action.get("live_node_chain_window_and_one_effect_recheck_required")),"original actual SEARCH predicate still requires live effect checks");
        try{NativeActionSnapshotCheck.compare(intent(sa,NativeActionSnapshotCheck.SEARCH,CARD,first),sa,sb,last);throw new AssertionError("historical image card became search target");}
        catch(IllegalArgumentException expected){record("image_card_never_becomes_search_target",false,expected.getMessage());yes(true,"card input rejected");}
        yes(inputBefore.equals(new JSONObject(raw).toString()),"original recorded values unchanged");
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-home-carousel-host.v1");out.put("passed",true);out.put("mode",args[2]);out.put("cases",cases.size());out.put("assertions",assertions);out.put("records",cases);
        out.put("real_task_id",raw.get("task_id"));out.put("original_node_values_unchanged",true);out.put("actual_search_action_comparison",action);
        out.put("unpublished_observation_id_is_synthetic_fixture",true);out.put("Intent_is_synthetic_comparator_fixture",true);out.put("phone_operations",0);out.put("input_dispatched",false);out.put("Android_lifecycle_executed",false);out.put("business_verified",false);
        Files.write(Paths.get(args[3]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject(out).toString());
    }
}
