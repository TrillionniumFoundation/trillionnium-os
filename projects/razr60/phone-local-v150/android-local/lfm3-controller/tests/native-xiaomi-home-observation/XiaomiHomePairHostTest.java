package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Node;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Snapshot;
import org.trillionnium.hepta.local.NativeActionSnapshotCheckHostTest.Fixture;

/** Complete current production read predicate; fixtures are explicit host IO. */
public final class XiaomiHomePairHostTest {
    static final String BANNER="0/0/2/0/0",FIRST=BANNER+"/0",SECOND=BANNER+"/1";
    private static final List<String> names=new ArrayList<String>();
    private static int assertions;
    interface Check {void run()throws Exception;}
    static void yes(boolean value,String detail){assertions++;if(!value)throw new AssertionError(detail);}
    static void test(String name,Check check)throws Exception{check.run();names.add(name);}
    static void reject(Check check)throws Exception{boolean rejected=false;try{check.run();}catch(IllegalArgumentException e){rejected=true;}yes(rejected,"changed evidence must refuse");}
    static List<Integer> rect(int a,int b,int c,int d){return Arrays.asList(a,b,c,d);}
    static Fixture base(){
        Fixture f=NativeActionSnapshotCheckHostTest.xiaomi();f.env.put("profile_target_sha256",NativeActionSnapshotCheckHostTest.H);
        f.env.put("profile_user_id",10);f.env.put("profile_user_serial",10L);f.env.put("profile_full_uid",1010485);
        f.env.put("profile_task_id",1000134);f.env.put("profile_parent_task_id",2307);f.env.put("profile_task_token_id","7110a52f-a0da-4f0b-a30c-654513c981aa");
        f.nodes.get("0/0").put("bounds",rect(0,0,1224,2992));f.nodes.get("0/0").put("scrollable",true);
        f.add("0/0/2","androidx.recyclerview.widget.RecyclerView","com.xiaomi.shop:id/recyclerView","","",rect(0,0,1224,2700));
        f.nodes.get("0/0/2").put("scrollable",true);
        f.add("0/0/2/0","android.widget.FrameLayout","","","",rect(0,0,1224,931));f.click("0/0/2/0");
        f.add(BANNER,"androidx.viewpager.widget.ViewPager","com.xiaomi.shop:id/bannerViewPager","","",rect(0,0,1224,931));
        f.nodes.get(BANNER).put("scrollable",true);
        f.add(FIRST,"android.widget.FrameLayout","","","",rect(0,0,1224,931));f.click(FIRST);
        f.add(SECOND,"android.widget.FrameLayout","","","",rect(1224,0,1224,931));f.click(SECOND);
        f.nodes.get(SECOND).put("visible",false);f.link();blankRef(f,FIRST);blankRef(f,SECOND);return f;
    }
    static Fixture rotated(Fixture a){Fixture b=a.copy();b.env.put("captured_elapsed_ms",300L);
        b.nodes.get(FIRST).put("bounds",rect(0,0,4,931));b.nodes.get(SECOND).put("bounds",rect(4,0,1224,931));
        b.nodes.get(SECOND).put("visible",true);blankRef(b,FIRST);blankRef(b,SECOND);return b;}
    static String baseSignature(Map<String,Object> n){List<?> r=(List<?>)n.get("bounds");String box="Rect("+r.get(0)+", "+r.get(1)+" - "+r.get(2)+", "+r.get(3)+")";
        return NativeActionSnapshotCheck.hash(n.get("package")+"\u0001"+n.get("window_id")+"\u0001"+n.get("class")+"\u0001"+n.get("view_id")+"\u0001"+box+"\u0001"
                +n.get("text")+"\u0001"+n.get("description")+"\u0001"+n.get("enabled")+"|"+n.get("clickable")+"|"+n.get("editable")+"|"+n.get("scrollable"));}
    static void blankRef(Fixture f,String path){final Map<String,Object> n=f.nodes.get(path);
        n.put("scroll_actions","hepta.observed-scroll-actions.v1|observed");n.put("ime_enter","hepta.observed-ime-enter.v1|true|false|null");
        if(!Boolean.TRUE.equals(n.get("visible"))){n.put("label",null);n.put("ref_signature_sha256",null);return;}
        final String base=baseSignature(n);
        ObservedChildText.Result child=ObservedChildText.collect(n,new ObservedChildText.Reader<Map<String,Object>>(){
            public ObservedChildText.Metadata metadata(Map<String,Object> v){return new ObservedChildText.Metadata(true,true,true,true,false,false,true);}
            public String text(Map<String,Object> v){return(String)v.get("text");}
            public String description(Map<String,Object> v){return(String)v.get("description");}
            public String identity(Map<String,Object> v){return base;}
            public String viewId(Map<String,Object> v){return(String)v.get("view_id");}
            public int childCount(Map<String,Object> v){return 0;}
            public Map<String,Object> child(Map<String,Object> v,int index){throw new AssertionError("blank leaf has no child");}
            public void release(Map<String,Object> v){}
        });
        n.put("label","");n.put("ref_signature_sha256",NativeActionSnapshotCheck.hash(child.bind(base)+"\nscroll_actions="+n.get("scroll_actions")
                +"\nime_enter="+n.get("ime_enter")+"|focused="+n.get("focused")+"|full_input="+n.get("input_sha256")));
    }
    static Map<String,Object> compare(Fixture a,Fixture b){return NativeXiaomiSearchInputObservation.compareHome(a.snapshot(),b.snapshot());}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object value){return(Map<String,Object>)value;}
    static Object value(Object x){if(x==JSONObject.NULL)return null;if(x instanceof JSONObject){Map<String,Object> m=new TreeMap<String,Object>();
        for(String k:((JSONObject)x).keySet())m.put(k,value(((JSONObject)x).get(k)));return m;}
        if(x instanceof JSONArray){List<Object> a=new ArrayList<Object>();for(Object v:(JSONArray)x)a.add(value(v));return a;}return x;}
    static Snapshot actual(Map<String,Object> full,Map<String,Object> pair,String installed){
        Map<String,Object> e=new TreeMap<String,Object>(map(full.get("identity"))),r=map(full.get("read"));
        // External diagnostic correlation only. The failed read has no published
        // observation ID and this adapter is never a runtime authority envelope.
        e.put("origin_observation_id",pair.get("request_id"));e.put("installed_set_sha256",installed);
        e.put("window_metadata_sha256",full.get("window_metadata_sha256"));
        e.put("reported_windows_sha256",NativeActionSnapshotCheck.hash(new JSONObject(map(r.get("reported_windows"))).toString()));
        e.put("reported_windows_complete",r.get("reported_windows_complete"));e.put("ime_visibility",r.get("ime_visibility"));
        e.put("captured_elapsed_ms",r.get("read_completed_elapsed_ms"));e.put("full_native_complete",full.get("native_nodes_complete"));
        e.put("visited",r.get("visited_nodes"));e.put("pending",r.get("pending_nodes_at_stop"));
        e.put("node_omissions",r.get("nodes_omitted_by_node_limit"));e.put("text_omissions",r.get("nodes_omitted_by_text_limit"));
        e.put("child_omissions",r.get("child_slots_omitted_by_traversal_limit"));
        List<Node> nodes=new ArrayList<Node>();for(Object row:(List<?>)full.get("native_nodes"))nodes.add(new Node(map(row)));
        return new Snapshot(e,nodes);
    }
    public static void main(String[] args)throws Exception{
        test("equal_complete_home",()->{Fixture a=base(),b=a.copy();b.env.put("captured_elapsed_ms",300L);
            yes(Boolean.TRUE.equals(compare(a,b).get("whole_graph_equal")),"actual whole equality retained");});
        test("only_complete_blank_banner_coverage_varies",()->{Fixture a=base();Map<String,Object> p=compare(a,rotated(a));
            yes(BANNER.equals(p.get("blank_banner_path")),"actual banner path");yes(((List<?>)p.get("changed_paths")).size()==2,"both changed leaves retained");
            for(String k:Arrays.asList("grants_action_authority","banner_click_authorized","published_pair_is_current_tree_claimed","query_or_price_verified","business_completion_verified"))
                yes(Boolean.FALSE.equals(p.get(k)),"readonly flag "+k);
            yes(Boolean.TRUE.equals(p.get("all_other_nodes_exact")),"every non-banner node exact");});
        for(final String mode:Arrays.asList("gap","overlap","vertical_shift","capability","label","reference","visible_hidden_positive")){
            test("banner_"+mode+"_refused",()->{Fixture a=base(),b=rotated(a);Map<String,Object> n=b.nodes.get(SECOND);
                if(mode.equals("gap"))n.put("bounds",rect(5,0,1224,931));
                if(mode.equals("overlap"))n.put("bounds",rect(3,0,1224,931));
                if(mode.equals("vertical_shift"))n.put("bounds",rect(4,1,1224,931));
                if(mode.equals("capability"))n.put("editable",true);
                blankRef(b,SECOND);
                if(mode.equals("label"))n.put("label","action");
                if(mode.equals("reference"))n.put("ref_signature_sha256",NativeActionSnapshotCheckHostTest.H);
                if(mode.equals("visible_hidden_positive")){n.put("visible",false);blankRef(b,SECOND);}
                reject(()->compare(a,b));});
        }
        for(final String path:Arrays.asList("0","0/0","0/0/0","0/0/1","0/1/0","0/2/0","0/0/0/0/0")){
            test("nonbanner_change_"+path,()->{Fixture a=base(),b=rotated(a);b.nodes.get(path).put("description","changed");reject(()->compare(a,b));});
        }
        test("new_search_role_refused",()->{Fixture a=base(),b=rotated(a);b.nodes.get("0/2/0").put("view_id","com.xiaomi.shop.plugin.homepage:id/searchIcon");reject(()->compare(a,b));});
        test("missing_banner_child_refused",()->{Fixture a=base(),b=rotated(a);b.nodes.remove(SECOND);b.link();reject(()->compare(a,b));});
        test("extra_banner_child_refused",()->{Fixture a=base(),b=rotated(a);b.add(BANNER+"/2","android.widget.FrameLayout","","","",rect(1224,0,1224,931));b.link();reject(()->compare(a,b));});
        for(final String key:Arrays.asList("window_id","display_id","profile_full_uid","profile_task_id","profile_parent_task_id","profile_user_id","profile_user_serial","visited","pending","node_omissions","text_omissions","child_omissions")){
            test("identity_or_completeness_"+key,()->{Fixture a=base(),b=rotated(a);Number old=(Number)b.env.get(key);b.env.put(key,old instanceof Long?Long.valueOf(old.longValue()+1):Integer.valueOf(old.intValue()+1));reject(()->compare(a,b));});
        }
        for(final String key:Arrays.asList("profile_target_sha256","window_metadata_sha256","reported_windows_sha256","installed_set_sha256")){
            test("hash_binding_"+key,()->{Fixture a=base(),b=rotated(a);b.env.put(key,NativeActionSnapshotCheckHostTest.repeat('b',64));reject(()->compare(a,b));});
        }
        test("token_changed",()->{Fixture a=base(),b=rotated(a);b.env.put("profile_task_token_id","11111111-2222-3333-4444-555555555555");reject(()->compare(a,b));});
        test("clock_regression",()->{Fixture a=base(),b=rotated(a);b.env.put("captured_elapsed_ms",99L);reject(()->compare(a,b));});
        test("original_pair_budget_exhausted",()->{Fixture a=base(),b=rotated(a);b.env.put("captured_elapsed_ms",12101L);reject(()->compare(a,b));});
        test("unknown_ime",()->{Fixture a=base(),b=rotated(a);b.env.put("ime_visibility","unknown");reject(()->compare(a,b));});
        test("capture_summary_binds_full_private_proof",()->{Fixture a=base();Map<String,Object> p=compare(a,rotated(a));
            Map<String,Object> q=NativeXiaomiSearchInputObservation.homeCaptureSummary(p,NativeActionSnapshotCheckHostTest.ID+"-home-history.json",1234,NativeActionSnapshotCheckHostTest.H,"pre_encoding");
            yes(!q.containsKey("search_role_facts")&&q.containsKey("search_role_facts_sha256"),"large facts stay in exact artifact");
            yes(Boolean.TRUE.equals(q.get("search_role_facts_in_complete_artifact")),"no dropped-role claim");
            yes(new JSONObject(q).toString().getBytes(StandardCharsets.UTF_8).length<3000,"bounded capture summary");});
        test("banner_cannot_be_search_action",()->{Fixture a=base(),b=a.copy();b.env.put("captured_elapsed_ms",300L);
            Map<String,Object> id=new TreeMap<String,Object>();for(String k:NativeActionSnapshotCheck.PROFILE_AUTHORITY)id.put(k,a.env.get(k));
            NativeActionSnapshotCheck.Intent action=new NativeActionSnapshotCheck.Intent(NativeActionSnapshotCheck.SEARCH,NativeActionSnapshotCheck.XIAOMI,FIRST,"",(String)a.nodes.get(FIRST).get("ref_signature_sha256"),
                NativeActionSnapshotCheckHostTest.ID,"n1",NativeActionSnapshotCheckHostTest.H,null,id,200L,8000L);
            reject(()->NativeActionSnapshotCheck.compare(action,a.snapshot(),b.snapshot(),400L));});
        Map<String,Object> actualProof=null;
        if(args.length==3){
            byte[] raw=Files.readAllBytes(Paths.get(args[1]));yes(raw.length==159595&&NativeActionSnapshotCheck.hash(new String(raw,StandardCharsets.UTF_8)).equals("4bcec55cdd5c4f999b07547460539abfbbd90453e1999a1152374b4b0285a82b"),"exact original failed StageA census");
            Map<String,Object> pair=map(value(new JSONObject(new String(raw,StandardCharsets.UTF_8))));Snapshot a=actual(map(pair.get("before")),pair,args[2]),b=actual(map(pair.get("after")),pair,args[2]);
            actualProof=NativeXiaomiSearchInputObservation.compareHome(a,b);
            yes(a.nodes.size()==75&&b.nodes.size()==75&&((List<?>)actualProof.get("changed_paths")).size()==9,"all actual 75 nodes / 9 changed paths");
            names.add("actual78_complete_pair_classified_without_publication");
        }
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-home-pair-host.v1");out.put("all_pass",true);out.put("cases",names.size());out.put("case_names",names);out.put("assertions",assertions);
        out.put("actual_failed_census_proof",actualProof);out.put("failed_request_used_only_as_diagnostic_correlation",actualProof!=null);
        out.put("production_observation_id_available",false);out.put("phone_operations",0);out.put("phone_qualified",false);out.put("business_completion_verified",false);
        Files.write(Paths.get(args[0]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
}
