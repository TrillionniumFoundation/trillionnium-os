package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Original ordinary observer admission and actual current production methods.
 * Real raw A/B nodes; Android/pixels/clock/transport and post-persist C are host ports. */
public final class XiaomiOrdinaryHomeHostTest{
    private static int assertions;private static final List<Map<String,Object>> records=new ArrayList<Map<String,Object>>();
    private static void yes(boolean b,String s){assertions++;if(!b)throw new AssertionError(s);}
    private static long n(Map<String,Object> x,String k){yes(x.get(k) instanceof Number,"number "+k);return ((Number)x.get(k)).longValue();}
    @SuppressWarnings("unchecked") private static Map<String,Object> obj(Object x){yes(x instanceof Map,"object");return(Map<String,Object>)x;}
    private static void run(String name,boolean accepted)throws Exception{
        Map<String,Object> r;try{r=ObserverPipelineHost.exerciseXiaomiOrdinaryScenario(name);}catch(Throwable t){System.err.println("SCENARIO "+name);throw t;}
        yes(n(r,"publications")==(accepted?1:0),name+" unexpected publication "+r);
        for(String key:Arrays.asList("prior_modal_published","ordinary_controller_captured","ordinary_initial_controller_absent",
                "ordinary_post_effect_permit_absent","original_deadline_preserved","no_action_work","all_graphs_closed",
                "all_bitmaps_recycled","all_buffers_closed","workers_drained","synthetic_host_C","actual_phone_request_remains_failed"))
            yes(Boolean.TRUE.equals(r.get(key)),name+": "+key);
        yes(Boolean.FALSE.equals(r.get("host_back_dispatch_executed"))&&Boolean.FALSE.equals(r.get("business_completion_verified")),"no invented action/business proof");
        if(accepted){
            yes(n(r,"full_reads")==7&&n(r,"second_read_full_reads")==4,"original two samples plus B/C, no additional retry");
            yes(n(r,"new_home_history_files")==1&&n(r,"new_png_files")==1,"one new exact artifact");
            yes(n(r,"capture_requested_elapsed_ms")==n(r,"captured_elapsed_ms"),"original PNG clock");
            Map<String,Object> e=obj(r.get("capture_evidence")),h=obj(r.get("home_history"));
            yes("post_encoding_xiaomi_home_pair_history".equals(e.get("mode")),"historical HOME mode");
            yes("hepta.xiaomi-home-capture-history.v1".equals(h.get("schema")),"original history schema");
            yes(Boolean.TRUE.equals(e.get("historical_home_planning_only"))&&Boolean.FALSE.equals(e.get("grants_action_authority"))
                    &&Boolean.FALSE.equals(e.get("published_pair_is_current_tree_claimed"))&&Boolean.TRUE.equals(e.get("fresh_action_validation_required")),"same original authority boundary");
            yes(NativeXiaomiSearchInputObservation.HOME_PURPOSES.equals(e.get("allowed_native_purposes")),"only original search purposes");
            Map<String,Object> p=obj(e.get("home_pair_comparison")),q=obj(e.get("post_encoding_home_pair_comparison"));
            yes(Boolean.TRUE.equals(p.get("full_census_compared"))&&Boolean.TRUE.equals(q.get("full_census_compared")),"actual complete A/B/C comparisons");
            yes(Boolean.FALSE.equals(p.get("banner_click_authorized"))&&Boolean.FALSE.equals(q.get("banner_click_authorized")),"no banner action");
            for(String k:Arrays.asList("first_census","second_census","post_encoding_census")){
                Map<String,Object> c=obj(h.get(k));yes(Boolean.TRUE.equals(c.get("complete")),"complete "+k);
                yes(((List<?>)c.get("nodes")).size()==75&&n(c,"visited")==75,"all 75 raw nodes "+k);
            }
            Map<String,Object> ref=obj(p.get("complete_comparison_artifact"));
            yes(r.get("home_history_sha256").equals(ref.get("sha256"))&&n(r,"home_history_bytes")==n(ref,"bytes"),"exact saved complete artifact");
            yes(n(e,"home_complete_census_event_watermark")==n(e,"publication_check_event_watermark"),"C endpoint not relabelled");
            if("late_owned_content".equals(name))yes(n(e,"home_content_events_after_census")>0,"late content only recorded");
        }else yes(n(r,"new_home_history_files")==0&&n(r,"new_png_files")==0,"rejected new artifact removed");
        records.add(r);
    }
    public static void main(String[] args)throws Exception{
        for(String s:Arrays.asList("actual_rotation","late_owned_content"))run(s,true);
        for(String s:Arrays.asList("controller_changed_B","controller_changed_publication","authorization_changed_publication",
                "read_before_replaced","old_identity_mutated","read_ordinal_changed","post_effect_marker",
                "foreign_leaf_entire_new_read","unknown_event_B","focus_boundary_B","wrong_window_event_B",
                "nonbanner_change_B","missing_census_C","omitted_node_C","profile_token_C","window_changed_C",
                "ime_visible_C","deadline_C","unknown_event_C","late_unknown"))run(s,false);
        List<String> names=new ArrayList<String>();for(Map<String,Object> x:records)names.add((String)x.get("scenario"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-home-ordinary-read.cases.v1");
        out.put("all_pass",true);out.put("cases",records.size());out.put("case_names",names);out.put("assertions",assertions);
        out.put("records",records);out.put("phone_operations",0);out.put("business_completion_verified",false);
        Files.write(Paths.get(args[0]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
}
