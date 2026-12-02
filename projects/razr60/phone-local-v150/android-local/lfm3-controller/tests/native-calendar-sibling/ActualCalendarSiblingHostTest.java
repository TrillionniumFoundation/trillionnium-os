package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Historical bytes and explicit host clocks only. This gate cannot dispatch an
 * input, run a model, create an Offer or qualify a date/flight business result. */
public final class ActualCalendarSiblingHostTest {
    static Map<String,Object> original,originalPage,binding;
    static String owner;static Path image;static int assertions;
    static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
    interface Work {void run()throws Exception;}
    interface Change {void change(Map<String,Object> raw);}
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object o){return (Map<String,Object>)o;}
    @SuppressWarnings("unchecked") static List<Object> list(Object o){return (List<Object>)o;}
    static String s(Map<String,Object> m,String k){return (String)m.get(k);}
    static int i(Map<String,Object> m,String k){return ((Number)m.get(k)).intValue();}
    static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static boolean b(Map<String,Object> m,String k,boolean fallback){return m.containsKey(k)?(Boolean)m.get(k):fallback;}
    static String text(Map<String,Object> m,String k){return m.containsKey(k)?(String)m.get(k):"";}
    static Map<String,Object> copy(Map<String,Object> value)throws Exception{
        return VlmResultContract.jsonObject(VlmResultContract.canonicalJson(value).getBytes(StandardCharsets.UTF_8));
    }
    static void equal(Object a,Object z,String why){
        check(ObservationCaptureEvidence.hash(ObservationCaptureEvidence.canonicalBytes(a)).equals(
                ObservationCaptureEvidence.hash(ObservationCaptureEvidence.canonicalBytes(z))),why);
    }
    static Map<String,Object> node(Map<String,Object> raw,String id){
        for(Object v:list(raw.get("nodes")))if(id.equals(map(v).get("id")))return map(v);
        throw new AssertionError("fixture node missing: "+id);
    }
    static void path(Map<String,Object> raw,String id,String value){map(node(raw,id).get("native_tree_position")).put("path",value);}
    static void bounds(Map<String,Object> raw,String id,int l,int t,int r,int z){node(raw,id).put("bounds",Arrays.asList(l,t,r,z));}
    static void reject(Work work)throws Exception{boolean rejected=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException e){rejected=true;}check(rejected,"required geometry/currentness refusal missing");}
    static void test(String name,Work work){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);int before=assertions;
        try{work.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false);r.put("error",e.toString());}
        r.put("assertions",assertions-before);results.add(r);
    }
    static NativeAppEvidence.Frame frame(Map<String,Object> raw,ProfileTarget profile,boolean actual){
        Map<String,Object> f=map(originalPage.get("frame"));Map<String,Object> w=map(f.get("actual_profile_window"));
        WindowOwnership ownership=new WindowOwnership(profile,s(w,"generation"),i(w,"display_id"),i(w,"window_id"),
                i(w,"task_id"),i(w,"parent_task_id"),s(w,"task_token_id"),s(w,"proof_id"),i(w,"user_id"),
                n(w,"user_serial"),i(w,"full_uid"),n(w,"observed_elapsed_ms"),n(w,"expires_elapsed_ms"));
        equal(ownership.evidence(),w,"actual original profile ownership encoding");
        List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
        for(Object value:list(raw.get("nodes"))){Map<String,Object> q=map(value),p=map(q.get("native_tree_position")),sel=map(q.get("native_selection_state"));
            List<Object> box=list(q.get("bounds"));String txt=text(q,"text"),description=text(q,"description"),label=txt.trim().isEmpty()?description:txt;
            if(label.trim().isEmpty()&&"derived".equals(q.get("child_text_status"))&&!b(q,"child_text_truncated",false))label=text(q,"child_text");
            Set<String> dirs=new TreeSet<String>();if(q.get("scroll_directions")!=null)for(Object d:list(q.get("scroll_directions")))dirs.add((String)d);
            nodes.add(new NativeAppEvidence.Node(s(q,"id"),s(q,"package"),s(q,"class_name"),text(q,"view_id"),txt,description,
                    p==null?null:s(p,"path"),p==null?null:s(p,"parent_class"),s(q,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                    ((Number)box.get(0)).intValue(),((Number)box.get(1)).intValue(),((Number)box.get(2)).intValue(),((Number)box.get(3)).intValue(),
                    b(q,"enabled",true),b(q,"password",false),b(q,"clickable",false),b(q,"editable",false),b(q,"scrollable",false),
                    sel==null?null:(Boolean)sel.get("selected"),sel==null?null:(Boolean)sel.get("checkable"),sel==null?null:(Boolean)sel.get("checked"),dirs));
        }
        List<Object> box=list(map(raw.get("window")).get("root_bounds"));
        NativeAppEvidence.Frame result=new NativeAppEvidence.Frame(s(f,"task_id"),s(f,"owner_sha256"),s(f,"execution_target_sha256"),
                s(f,"task_authorization_sha256"),s(f,"actual_selection_sha256"),s(f,"observation_id"),s(f,"package"),s(f,"background_generation"),
                s(f,"app_tree_sha256"),s(f,"observation_state_sha256"),s(f,"screen_sha256"),s(f,"phone_observation_record_sha256"),s(f,"completion_frame_sha256"),
                i(f,"display_id"),i(f,"window_id"),i(f,"rotation"),i(raw,"screen_width"),i(raw,"screen_height"),
                ((Number)box.get(0)).intValue(),((Number)box.get(1)).intValue(),((Number)box.get(2)).intValue(),((Number)box.get(3)).intValue(),
                n(f,"captured_elapsed_ms"),false,true,nodes,1,true,ownership);
        if(actual)equal(result.evidence(),f,"original full Frame value encoding");return result;
    }
    static NativeCalendarDateEnvelope capture(Map<String,Object> raw,boolean actual,long age,boolean retired)throws Exception{
        ProfileTarget profile=ProfileTarget.fromWire(s(map(raw.get("background_session")),"profile_target_wire"));
        equal(profile.evidence(),binding.get("profile_target"),"original selected App/profile");
        NativeAppGoal goal=NativeAppGoal.parse(owner,NativeAppGoal.CTRIP_PACKAGE);equal(goal.evidence(),binding.get("goal"),"original complete owner");
        NativeAppEvidence.Frame f=frame(raw,profile,actual);
        if(actual)equal(NativeCtripFlightPage.inspect(goal,f).evidence(),originalPage.get("provider"),"original provider replay");
        LocalInference.CurrentFrame current=new LocalInference.CurrentFrame(image.toFile(),f.taskId,f.ownerSha,f.observationId,f.generation,
                f.packageName,f.screenshotSha,f.width,f.height,f.displayId,f.windowId,f.rotation,f.capturedElapsedMs,
                owner.getBytes(StandardCharsets.UTF_8),()->{if(retired)throw new IllegalStateException("explicit host retired currentness");});
        return NativeCalendarDateEnvelope.capture(goal,f,current,profile,new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),()->f.capturedElapsedMs+age);
    }
    static void mutate(Change change)throws Exception{Map<String,Object> raw=copy(original);change.change(raw);reject(()->capture(raw,false,10,false));}
    static byte[] read(Path root,String name,String digest)throws Exception{byte[] raw=Files.readAllBytes(root.resolve(name));check(MobiMindContract.sha(raw).equals(digest),"actual immutable fixture SHA: "+name);return raw;}
    public static void main(String[] args)throws Exception{
        Path root=Paths.get(args[0]),out=Paths.get(args[1]);String mode=args[2];
        original=VlmResultContract.jsonObject(read(root,"step-03-before.json","942642d3e5632d16d6ceb1239ddc462825066c15d8a41148635dbf294d9249bc"));
        originalPage=VlmResultContract.jsonObject(read(root,"native-app-page-0003.json","a342fcf1b0a0d3e609836559a77a4dd739811d82a44efc38250726d5ec146f75"));
        binding=VlmResultContract.jsonObject(read(root,"native-app-binding.json","e0b535a78a40f3693b20e4fcfc93c6944434602817e6ddf26e8075b72e5a8388"));
        owner=s(VlmResultContract.jsonObject(read(root,"owner.json","874638bd641eefe3a7012ccbc8ca3b5d9aca842c0e49cc95a20ef5dfce111389")),"instruction");
        byte[] png=read(root,"85164221218449d28fc1d122de5c7cc2.png","37130ec94d41eac2516b44181b348f3e78f118258428165507910d0323b481d2");
        image=out.resolve("actual-calendar-copy.png");Files.write(image,png,StandardOpenOption.CREATE_NEW);Files.setPosixFilePermissions(image,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        if("baseline".equals(mode)){
            test("frozen74_reproduces_exact_real_sibling_rejection",()->{try{capture(original,true,10,false);throw new AssertionError("original must reject actual sibling graph");}
                catch(IllegalArgumentException rejected){check("actual month title must belong to the same calendar list".equals(rejected.getMessage()),"exact original real failure");}});
        }else{
            check("candidate".equals(mode),"closed host test mode");
            test("actual_unchanged_frame_and_png_admit_only_observed_month_region",()->{NativeCalendarDateEnvelope e=capture(original,true,10,false);
                equal(Arrays.asList(e.monthRegion.left,e.monthRegion.top,e.monthRegion.right,e.monthRegion.bottom),Arrays.asList(0,613,1224,973),"actual bounded region");
                check(Boolean.FALSE.equals(e.evidence().get("grants_dispatch_authority")),"data envelope cannot authorize input");});
            test("missing_or_duplicate_original_sibling_layout_refused",()->{
                mutate(raw->list(raw.get("nodes")).remove(node(raw,"n5")));
                mutate(raw->{Map<String,Object> q=new LinkedHashMap<String,Object>(node(raw,"n5"));q.put("id","duplicate-layout");list(raw.get("nodes")).add(q);});});
            test("foreign_parent_nonadjacent_or_wrong_first_child_refused",()->{
                mutate(raw->path(raw,"n23","9/5/0"));mutate(raw->path(raw,"n23","0/6/0"));mutate(raw->path(raw,"n23","0/5/2"));});
            test("wrong_layout_resource_class_or_parent_class_refused",()->{
                mutate(raw->node(raw,"n5").put("view_id","other"));mutate(raw->node(raw,"n5").put("class_name","android.view.View"));
                mutate(raw->map(node(raw,"n5").get("native_tree_position")).put("parent_class","android.widget.LinearLayout"));});
            test("top_or_width_misalignment_refused",()->{mutate(raw->bounds(raw,"n5",0,509,1224,613));mutate(raw->bounds(raw,"n5",1,508,1224,613));});
            test("interactive_or_unusable_title_and_layout_refused",()->{
                for(String k:Arrays.asList("password","editable","scrollable"))mutate(raw->node(raw,"n5").put(k,true));
                mutate(raw->node(raw,"n23").put("clickable",true));mutate(raw->node(raw,"n5").put("enabled",false));});
            test("title_outside_layout_or_list_refused",()->{mutate(raw->bounds(raw,"n23",48,517,350,620));mutate(raw->bounds(raw,"n23",48,490,350,604));});
            test("second_detached_month_refused",()->{mutate(raw->path(raw,"n25","0/5/3"));});
            test("missing_later_month_or_nonconsecutive_calendar_refused",()->{
                mutate(raw->{list(raw.get("nodes")).remove(node(raw,"n25"));list(raw.get("nodes")).remove(node(raw,"n27"));});
                mutate(raw->node(raw,"n25").put("text","2027年2月"));mutate(raw->node(raw,"n27").put("text","2026年10月"));});
            test("later_content_title_overlapping_sticky_layout_refused",()->{mutate(raw->bounds(raw,"n25",48,600,365,687));});
            test("original_two_second_capture_bound_unchanged",()->reject(()->capture(original,true,2001,false)));
            test("original_current_frame_retirement_check_unchanged",()->reject(()->capture(original,true,10,true)));
        }
        boolean pass=true;for(Map<String,Object> r:results)if(!Boolean.TRUE.equals(r.get("passed")))pass=false;
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.actual-ctrip-sibling-host.v1");report.put("mode",mode);report.put("all_pass",pass);
        report.put("cases",results.size());report.put("assertions",assertions);report.put("checks",results);report.put("actual_original_fixture_replayed",true);
        report.put("negative_mutations_are_host_synthetic",true);report.put("live_currentness_tested",false);report.put("model_runs",0);report.put("phone_actions",0);report.put("date_or_business_verified",false);
        Files.write(out.resolve("CASES.json"),VlmResultContract.canonicalJson(report).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(VlmResultContract.canonicalJson(report));if(!pass)throw new AssertionError("actual sibling host gate failed");
    }
}
