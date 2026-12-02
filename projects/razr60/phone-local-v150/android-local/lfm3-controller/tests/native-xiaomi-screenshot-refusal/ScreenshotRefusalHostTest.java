package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
/** Real current Service rejection branches and pure copied-census tracker.
 * Host clocks, pixels, owner lifecycle and post-screenshot mutations are fixtures. */
public final class ScreenshotRefusalHostTest {
    static int assertions;static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
    interface Work{void run()throws Exception;}
    static void check(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object value){return(Map<String,Object>)value;}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> rows(Object value){return(List<Map<String,Object>>)value;}
    static long n(Map<String,Object> x,String key){return((Number)x.get(key)).longValue();}
    static Object deepCopy(Object value){
        if(value instanceof Map){Map<String,Object> x=new LinkedHashMap<String,Object>();for(Map.Entry<String,Object> e:map(value).entrySet())x.put(e.getKey(),deepCopy(e.getValue()));return x;}
        if(value instanceof List){List<Object> x=new ArrayList<Object>();for(Object item:(List<?>)value)x.add(deepCopy(item));return x;}
        return value;
    }
    static Map<String,Object> copy(Map<String,Object> x){return map(deepCopy(x));}
    static Map<String,Object> mark(long e,long u,long c,long b){Map<String,Object> x=new LinkedHashMap<String,Object>();x.put("events",e);x.put("unknown",u);x.put("content",c);x.put("boundary",b);return x;}
    static Map<String,Object> actual,first,second;static long at;
    static ObservationDiagnostics.CensusStamp stamp(Map<String,Object> c){
        return new ObservationDiagnostics.CensusStamp(map(c.get("identity")),(String)c.get("app_tree_sha256"),
            (String)c.get("observation_state_sha256"),(String)c.get("window_metadata_sha256"),(int)n(c,"full_native_nodes"),
            rows(c.get("native_nodes")),map(c.get("read")));
    }
    static ObservationDiagnostics tracker(String pkg){
        return new ObservationDiagnostics((String)actual.get("task_id"),(String)actual.get("request_id"),(String)actual.get("owner_sha256"),
            pkg,(String)actual.get("background_generation"),(int)n(actual,"display_id"),1,n(actual,"started_elapsed_ms"),n(actual,"deadline_elapsed_ms"));
    }
    static void reject(ObservationDiagnostics d,String why,Map<String,Object> a,Map<String,Object> b){
        Map<String,Object> ar=map(first.get("read")),br=map(second.get("read"));
        d.xiaomiHomeScreenshotRejected(why,a==null?null:stamp(a),b==null?null:stamp(b),
            mark(10,0,9,1),mark(11,0,9,2),mark(11,0,9,2),n(ar,"read_completed_elapsed_ms")+1,
            n(br,"read_started_elapsed_ms"),n(br,"read_completed_elapsed_ms"),at);
    }
    static Map<String,Object> ended(ObservationDiagnostics d){d.finish("failed",at+1);return d.privateCensusSnapshot(at+1);}
    static void noAuthority(Map<String,Object> x){
        for(String k:Arrays.asList("grants_action_authority","grants_publication","business_verified","changes_deadline"))
            check(Boolean.FALSE.equals(x.get(k)),"false "+k);
        check(n(x,"additional_node_samples")==0&&n(x,"additional_screenshots")==0,"no new device read");
        check(n(x,"pair_limit_per_task")==1&&n(x,"artifact_byte_limit")==2097152,"original one-pair and byte limits");
    }
    static void rawPair(Map<String,Object> p,Map<String,Object> a,Map<String,Object> b){
        check(Boolean.TRUE.equals(p.get("complete_pair_recorded"))&&n(p,"raw_pair_count")==1,"one original complete pair");
        for(String side:Arrays.asList("before","after")){
            Map<String,Object> actualSide=map(p.get(side)),expected=side.equals("before")?a:b;
            List<Map<String,Object>> actualNodes=rows(actualSide.get("native_nodes")),wanted=rows(expected.get("native_nodes"));
            check(actualNodes.size()==75&&new JSONArray(actualNodes).similar(new JSONArray(wanted)),"all complete nodes "+side);
            check(new JSONObject(map(actualSide.get("identity"))).similar(new JSONObject(map(expected.get("identity")))),"full immutable identity "+side);
            check(actualNodes.get(0).containsKey("input_sha256"),"explicit null key survives "+side);
        }
        noAuthority(p);
    }
    static void test(String name,Work work){
        int prior=assertions;Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
        try{work.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false);row.put("error",e.toString());e.printStackTrace();}
        row.put("assertions",assertions-prior);results.add(row);System.out.println((Boolean.TRUE.equals(row.get("passed"))?"PASS ":"FAIL ")+name);
    }
    public static void main(String[] args)throws Exception{
        byte[] bytes=Files.readAllBytes(Paths.get(args[0]));
        check(bytes.length==160554&&NativeActionSnapshotCheck.hash(new String(bytes,StandardCharsets.UTF_8))
            .equals("1c978d5c6d92c94a78a5a198f3d900a21468315635ed5f73b17689e26e0c85c1"),"whole actual27 census");
        actual=map(XiaomiHomePairHostTest.value(new JSONObject(new String(bytes,StandardCharsets.UTF_8))));
        first=map(actual.get("before"));second=map(actual.get("after"));at=n(map(second.get("read")),"read_completed_elapsed_ms")+10;
        test("actual_complete_pair_with_fixed_refusal_recorded_without_new_read",()->{
            ObservationDiagnostics d=tracker(NativeAppGoal.XIAOMI_PACKAGE);reject(d,"home_comparator_rejected",first,second);
            check(n(d.privateCensusSnapshot(at),"raw_pair_count")==0,"running request never emits private arrays");
            Map<String,Object> p=ended(d);rawPair(p,first,second);
            check("xiaomi_home_screenshot_rejection".equals(p.get("selected_pair_ordinal_kind")),"specific rejected pair");
            Map<String,Object> r=map(p.get("selected_pair_xiaomi_home_rejection"));
            check("home_comparator_rejected".equals(r.get("reason")),"actual branch fixed reason");
            check(n(map(r.get("completed_watermark")),"boundary")==2,"actual boundary count is a fact, never admitted");
        });
        test("equal_pair_still_preserved_when_publication_was_rejected",()->{
            Map<String,Object> same=copy(first);same.put("read",second.get("read"));ObservationDiagnostics d=tracker(NativeAppGoal.XIAOMI_PACKAGE);
            reject(d,"boundary_or_unknown_event",first,same);Map<String,Object> p=ended(d);rawPair(p,first,same);
            check("complete_equal_pair_xiaomi_home_rejected".equals(p.get("status")),"equal does not imply accepted");
        });
        test("later_complete_sampling_does_not_hide_rejected_screenshot_pair",()->{
            ObservationDiagnostics d=tracker(NativeAppGoal.XIAOMI_PACKAGE);reject(d,"home_comparator_rejected",first,second);
            Map<String,Object> later=copy(first);later.put("read",second.get("read"));
            d.fullGraphChange("sample_graph",stamp(second),stamp(later),at+1);
            Map<String,Object> p=ended(d);rawPair(p,first,second);
            check("screenshot_graph".equals(p.get("selected_pair_stage")),"later sampling summary cannot replace refused C");
        });
        test("missing_after_never_fabricates_full_pair",()->{
            ObservationDiagnostics d=tracker(NativeAppGoal.XIAOMI_PACKAGE);reject(d,"complete_graph_unavailable",first,null);
            Map<String,Object> p=ended(d);check(n(p,"raw_pair_count")==0,"missing graph stays missing");
            check("complete_pair_unavailable".equals(map(p.get("last_xiaomi_home_screenshot_rejection")).get("status")),"explicit missing status");noAuthority(p);
        });
        test("foreign_identity_is_reported_without_retaining_foreign_pair",()->{
            Map<String,Object> other=copy(second),identity=copy(map(other.get("identity")));
            identity.put("task_id","bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb");other.put("identity",identity);
            ObservationDiagnostics d=tracker(NativeAppGoal.XIAOMI_PACKAGE);reject(d,"captured_or_fresh_identity_rejected",first,other);
            Map<String,Object> p=ended(d);check(n(p,"raw_pair_count")==0,"foreign cannot become owned pair");
            check("complete_pair_identity_mismatch".equals(map(p.get("last_xiaomi_home_screenshot_rejection")).get("status")),"identity refusal exact");noAuthority(p);
        });
        test("unknown_reason_and_other_package_get_no_rejection_record",()->{
            ObservationDiagnostics d=tracker(NativeAppGoal.XIAOMI_PACKAGE);reject(d,"guessed_search_hint_changed",first,second);
            check(!ended(d).containsKey("last_xiaomi_home_screenshot_rejection"),"only fixed executed branch codes");
            ObservationDiagnostics other=tracker("ctrip.android.view");reject(other,"home_comparator_rejected",first,second);
            check(!ended(other).containsKey("last_xiaomi_home_screenshot_rejection"),"Xiaomi diagnostic not generalized");
        });
        test("terminal_diagnostic_is_frozen_and_publication_keeps_no_raw_pair",()->{
            ObservationDiagnostics d=tracker(NativeAppGoal.XIAOMI_PACKAGE);reject(d,"home_comparator_rejected",first,second);
            Map<String,Object> p=ended(d);reject(d,"complete_graph_unavailable",first,null);
            check(new JSONObject(p).similar(new JSONObject(d.privateCensusSnapshot(at+10))),"terminal cannot rewrite evidence");
            ObservationDiagnostics published=tracker(NativeAppGoal.XIAOMI_PACKAGE);reject(published,"home_comparator_rejected",first,second);
            published.published("cccccccccccccccccccccccccccccccc",at+1);check(n(published.privateCensusSnapshot(at+2),"raw_pair_count")==0,"published result has no private failed pair");
        });
        test("current_service_protected_change_refusal_has_complete_after",()->{
            Map<String,Object> r=ObserverPipelineHost.exerciseInitialSampling("protected_change_after_screenshot");
            check(n(r,"publications")==0&&n(r,"full_reads")==4,"unchanged original rejection/read count");
            Map<String,Object> p=map(r.get("private_census")),why=map(p.get("last_xiaomi_home_screenshot_rejection"));
            check("home_comparator_rejected".equals(why.get("reason")),"real current comparator branch");
            check(Boolean.TRUE.equals(p.get("complete_pair_recorded"))&&rows(map(p.get("after")).get("native_nodes")).size()==75,"actual complete host IO graph retained");
            noAuthority(p);
            for(String k:Arrays.asList("all_graphs_closed","all_bitmaps_recycled","all_buffers_closed","workers_drained","no_action_work","original_deadline_preserved","task_deadline_preserved"))
                check(Boolean.TRUE.equals(r.get(k)),"lifecycle "+k);
        });
        test("current_service_unknown_event_keeps_rejection_and_cause",()->{
            Map<String,Object> r=ObserverPipelineHost.exerciseInitialSampling("unknown_after_screenshot");
            check(n(r,"publications")==0&&n(r,"full_reads")==4,"unknown remains rejection");
            Map<String,Object> p=map(r.get("private_census"));
            check("captured_or_fresh_identity_rejected".equals(map(p.get("last_xiaomi_home_screenshot_rejection")).get("reason")),"original unknown identity condition");
            check(Boolean.TRUE.equals(p.get("complete_pair_recorded")),"complete rejected graph retained");noAuthority(p);
        });
        test("current_service_original_accepted_pair_not_relabelled_as_rejection",()->{
            Map<String,Object> r=ObserverPipelineHost.exerciseInitialSampling("actual_blank_banner");
            check(n(r,"publications")==1&&n(r,"full_reads")==5,"same original capture and complete publication reads");
            check(!map(r.get("diagnostics")).containsKey("last_xiaomi_home_screenshot_rejection"),"no false diagnostic on accepted path");
        });
        Map<String,Object> out=new LinkedHashMap<String,Object>();boolean passed=true;for(Map<String,Object> row:results)passed&=Boolean.TRUE.equals(row.get("passed"));
        out.put("schema","hepta.xiaomi085.screenshot-refusal-host.v1");out.put("all_pass",passed);out.put("cases",results);out.put("case_count",results.size());out.put("assertions",assertions);
        out.put("actual27_source_pair_only",true);out.put("actual27_post_screenshot_graph_available",false);
        out.put("original_actual_task_still_failed",true);out.put("service_post_screenshot_values_and_clocks_are_host_io",true);
        out.put("phone_operations",0);out.put("model_executed",false);out.put("business_verified",false);
        Files.write(Paths.get(args[1]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        if(!passed)throw new AssertionError("screenshot refusal diagnostics");
    }
}
