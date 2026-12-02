package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Node;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Snapshot;
import org.trillionnium.hepta.local.NativeActionSnapshotCheckHostTest.Fixture;

/** Complete synthetic negative boundaries, plus an optional exact external raw
 * census replay. No Android currentness, model action or phone success is claimed. */
public final class HomePairHostTest {
    private static int assertions;private static final List<String> cases=new ArrayList<String>();
    private interface Check {void run()throws Exception;}
    private static void yes(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    private static void test(String name,Check check)throws Exception{check.run();cases.add(name);}
    private static void rejected(Check check)throws Exception{
        boolean refused=false;try{check.run();}catch(IllegalArgumentException e){refused=true;}
        yes(refused,"unsafe HOME pair accepted");
    }
    static Fixture base(){
        Fixture f=NativeActionSnapshotCheckHostTest.home();
        f.env.put("profile_target_sha256",NativeActionSnapshotCheckHostTest.H);
        f.env.put("profile_user_id",10);f.env.put("profile_user_serial",10L);f.env.put("profile_full_uid",1010367);
        f.env.put("profile_task_id",1000011);f.env.put("profile_parent_task_id",2011);
        f.env.put("profile_task_token_id",NativeActionSnapshotCheckHostTest.UUID);
        f.add("0/2","android.widget.FrameLayout","","","搜索",Arrays.asList(40,150,1000,265));f.click("0/2");
        f.add("0/2/0","android.widget.TextView","","推荐内容甲","",Arrays.asList(65,175,400,240));
        f.add("0/2/1","android.widget.TextView","","","",Arrays.asList(65,175,65,240));
        f.add("0/2/2","android.widget.TextView","","搜索","",Arrays.asList(840,155,990,260));f.click("0/2/2");
        f.nodes.get("0/2/1").put("visible",false);f.nodes.get("0/2/1").put("label",null);f.nodes.get("0/2/1").put("ref_signature_sha256",null);
        for(String p:Arrays.asList("0/2","0/2/0","0/2/1","0/2/2")){
            f.nodes.get(p).put("scroll_actions","hepta.observed-scroll-actions.v1|observed");
            f.nodes.get(p).put("ime_enter","hepta.observed-ime-enter.v1|true|false|null");
        }
        bind(f.nodes.get("0/2/0"));f.link();return f;
    }
    private static void bind(Map<String,Object> n){
        List<?> b=(List<?>)n.get("bounds");String rect="Rect("+b.get(0)+", "+b.get(1)+" - "+b.get(2)+", "+b.get(3)+")";
        String base=NativeActionSnapshotCheck.hash(n.get("package")+"\u0001"+n.get("window_id")+"\u0001"+n.get("class")+"\u0001"
                +n.get("view_id")+"\u0001"+rect+"\u0001"+n.get("text")+"\u0001"+n.get("description")+"\u0001true|false|false|false");
        n.put("label",n.get("text"));n.put("ref_signature_sha256",NativeActionSnapshotCheck.hash(ObservedChildText.notApplicable().bind(base)
                +"\nscroll_actions="+n.get("scroll_actions")+"\nime_enter="+n.get("ime_enter")+"|focused=false|full_input=null"));
    }
    static Fixture rotated(Fixture before){
        Fixture f=before.copy();f.env.put("captured_elapsed_ms",300L);
        Map<String,Object> a=f.nodes.get("0/2/0"),z=f.nodes.get("0/2/1");
        a.put("visible",false);a.put("bounds",Arrays.asList(65,175,400,90));a.put("label",null);a.put("ref_signature_sha256",null);
        z.put("visible",true);z.put("bounds",Arrays.asList(65,175,400,240));z.put("text","不同的推荐内容乙");bind(z);return f;
    }
    private static Map<String,Object> compare(Fixture a,Fixture b){return NativeCtripFormObservation.compareHome(a.snapshot(),b.snapshot());}
    private static void mutation(String name,final String path,final String field,final Object value)throws Exception{
        test(name,()->{Fixture a=base(),b=rotated(a);b.nodes.get(path).put(field,value);rejected(()->compare(a,b));});
    }
    private static Snapshot mutated(Snapshot a,String path,String field,Object value){
        List<Node> nodes=new ArrayList<Node>();for(Node n:a.nodes.values()){
            Map<String,Object> row=new TreeMap<String,Object>(n.v);if(n.path.equals(path))row.put(field,value);nodes.add(new Node(row));
        }return new Snapshot(a.env,nodes);
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> object(Object v){return(Map<String,Object>)v;}
    private static Object value(Object x){
        if(x==JSONObject.NULL)return null;
        if(x instanceof JSONObject){Map<String,Object> out=new TreeMap<String,Object>();JSONObject j=(JSONObject)x;
            for(String k:j.keySet())out.put(k,value(j.get(k)));return out;}
        if(x instanceof JSONArray){List<Object> out=new ArrayList<Object>();for(Object v:(JSONArray)x)out.add(value(v));return out;}
        return x;
    }
    private static Snapshot actual(Map<String,Object> full,Map<String,Object> pair,String installed){
        Map<String,Object> env=new TreeMap<String,Object>(object(full.get("identity"))),read=object(full.get("read"));
        env.put("origin_observation_id",pair.get("request_id"));env.put("installed_set_sha256",installed);
        env.put("window_metadata_sha256",full.get("window_metadata_sha256"));
        // This external replay adapter records the real complete reported-window
        // value digest; it cannot be a live runtime action envelope.
        env.put("reported_windows_sha256",NativeActionSnapshotCheck.hash(new JSONObject(object(read.get("reported_windows"))).toString()));
        env.put("reported_windows_complete",read.get("reported_windows_complete"));env.put("ime_visibility",read.get("ime_visibility"));
        env.put("captured_elapsed_ms",read.get("read_completed_elapsed_ms"));env.put("full_native_complete",full.get("native_nodes_complete"));
        env.put("visited",read.get("visited_nodes"));env.put("pending",read.get("pending_nodes_at_stop"));
        env.put("node_omissions",read.get("nodes_omitted_by_node_limit"));env.put("text_omissions",read.get("nodes_omitted_by_text_limit"));
        env.put("child_omissions",read.get("child_slots_omitted_by_traversal_limit"));
        List<Node> nodes=new ArrayList<Node>();for(Object row:(List<?>)full.get("native_nodes"))nodes.add(new Node(object(row)));
        return new Snapshot(env,nodes);
    }
    public static void main(String[] args)throws Exception{
        test("two_complete_home_censuses_classify_only_passive_rotation",()->{
            Fixture a=base();Map<String,Object> p=compare(a,rotated(a));
            yes(((List<?>)p.get("changed_paths")).size()==2,"all changed leaves retained");
            yes(Boolean.FALSE.equals(p.get("whole_graph_equal"))&&Boolean.FALSE.equals(p.get("grants_action_authority")),"history is not equality/authority");
            yes(Boolean.TRUE.equals(p.get("fresh_action_validation_required")),"original action refresh required");
        });
        test("equal_complete_home_is_truthfully_equal",()->{Fixture a=base(),b=a.copy();b.env.put("captured_elapsed_ms",300L);
            yes(Boolean.TRUE.equals(compare(a,b).get("whole_graph_equal")),"equal pair");});
        mutation("flight_target_geometry_change_refused","0/0/1","bounds",Arrays.asList(265,430,475,625));
        mutation("flight_pager_change_refused","0/0","children",6);
        mutation("ancestor_change_refused","0","focused",true);
        mutation("search_control_change_refused","0/2","description","其它操作");
        mutation("search_button_change_refused","0/2/2","text","取消");
        mutation("leaf_becomes_clickable_refused","0/2/1","clickable",true);
        mutation("leaf_gains_click_action_refused","0/2/1","action_click",true);
        mutation("leaf_becomes_editable_refused","0/2/1","editable",true);
        mutation("leaf_focus_change_refused","0/2/1","focused",true);
        mutation("leaf_unknown_action_metadata_refused","0/2/1","scroll_actions","unknown");
        mutation("leaf_explained_signature_required","0/2/1","ref_signature_sha256",NativeActionSnapshotCheckHostTest.H);
        mutation("hint_cannot_overlap_protected_pager","0/2/1","bounds",Arrays.asList(65,440,400,500));
        mutation("hint_cannot_overlap_actual_button","0/2/1","bounds",Arrays.asList(850,175,980,240));
        mutation("hidden_positive_rectangle_not_ignored","0/2/0","bounds",Arrays.asList(65,175,400,240));
        mutation("new_global_semantic_role_refused","0/2/1","text","机票");
        mutation("unclassified_other_node_change_refused","0/1/0","text","another scene");
        test("profile_uid_change_refused",()->{Fixture a=base(),b=rotated(a);b.env.put("profile_full_uid",1010368);rejected(()->compare(a,b));});
        test("reported_window_change_refused",()->{Fixture a=base(),b=rotated(a);b.env.put("reported_windows_sha256",NativeActionSnapshotCheck.hash("changed"));rejected(()->compare(a,b));});
        test("original_pair_budget_not_extended",()->{Fixture a=base(),b=rotated(a);b.env.put("captured_elapsed_ms",12101L);rejected(()->compare(a,b));});
        test("missing_node_never_becomes_a_scope",()->{Fixture a=base(),b=rotated(a);b.nodes.remove("0/2/0");b.env.put("visited",b.nodes.size());rejected(()->compare(a,b));});
        test("form_predicate_still_rejects_home",()->{Fixture a=base();rejected(()->NativeCtripFormObservation.compare(a.snapshot(),rotated(a).snapshot()));});
        boolean actualReplay=args.length==3;
        if(actualReplay){
            Map<String,Object> pair=object(value(new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8))));
            JSONObject terminal=new JSONObject(new String(Files.readAllBytes(Paths.get(args[2])),StandardCharsets.UTF_8));
            String installed=terminal.getJSONObject("task_authorization").getJSONObject("execution_target").getJSONObject("profile_target").getString("apk_set_sha256");
            final Snapshot a=actual(object(pair.get("before")),pair,installed),b=actual(object(pair.get("after")),pair,installed);
            test("exact_external_failed_census_is_classified_without_rewriting",()->{
                Map<String,Object> p=NativeCtripFormObservation.compareHome(a,b);
                yes(a.nodes.size()==117&&b.nodes.size()==117,"both complete actual censuses retained");
                yes(((List<?>)p.get("changed_paths")).size()==2,"exact changed node accounting");
                yes(Boolean.FALSE.equals(p.get("grants_action_authority")),"failed phone task is not relabelled");
            });
            test("exact_external_target_motion_counterexample_refused",()->{
                String target=(String)NativeCtripFormObservation.compareHome(a,b).get("home_flight_target_path");
                List<Integer> bounds=new ArrayList<Integer>(b.node(target).bounds);bounds.set(0,bounds.get(0)+1);
                rejected(()->NativeCtripFormObservation.compareHome(a,mutated(b,target,"bounds",bounds)));
            });
        }
        Map<String,Object> out=new TreeMap<String,Object>();out.put("schema","hepta.ctrip-home-observation-host-cases.v1");
        out.put("all_pass",true);out.put("cases",cases.size());out.put("case_names",cases);out.put("assertions",assertions);
        out.put("actual_failed_census_replayed",actualReplay);out.put("phone_operations",0);out.put("model_executed",false);out.put("business_completion_verified",false);
        Files.write(Paths.get(args[0]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
}
