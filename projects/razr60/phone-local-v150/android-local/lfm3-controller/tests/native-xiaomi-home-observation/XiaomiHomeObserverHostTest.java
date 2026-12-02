package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Actual Service request/capture/persist/publish methods with explicit Android
 * graph/pixels/clock IO endpoints. No phone or dispatch capability is exercised. */
public final class XiaomiHomeObserverHostTest {
    private static int assertions;private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    private static void yes(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    private static long number(Map<String,Object> x,String k){yes(x.get(k) instanceof Number,"number "+k);return((Number)x.get(k)).longValue();}
    @SuppressWarnings("unchecked") private static Map<String,Object> object(Object x){yes(x instanceof Map,"actual object");return(Map<String,Object>)x;}
    private static void run(String scenario,boolean publish)throws Exception{
        Map<String,Object> r;try{r=ObserverPipelineHost.exerciseXiaomiHomeScenario(scenario);}catch(Throwable failure){System.err.println("SCENARIO "+scenario);throw failure;}
        yes(number(r,"publications")== (publish?1:0),scenario+": unexpected publication "+r);
        for(String k:Arrays.asList("original_deadline_preserved","task_deadline_preserved","no_action_work","all_graphs_closed","all_bitmaps_recycled","all_buffers_closed","workers_drained"))
            yes(Boolean.TRUE.equals(r.get(k)),scenario+": "+k);
        if(publish){
            yes(number(r,"full_reads")==4,scenario+": two original samples, B and complete C only");
            yes(number(r,"home_history_files")==1&&number(r,"png_files")==1,"one newly persisted history/pixel pair");
            yes(number(r,"captured_elapsed_ms")==number(r,"capture_requested_elapsed_ms"),"original capture clock");
            Map<String,Object> e=object(r.get("capture_evidence")),h=object(r.get("home_history"));
            yes("post_encoding_xiaomi_home_pair_history".equals(e.get("mode")),"typed historical HOME mode");
            yes(Boolean.TRUE.equals(e.get("historical_home_planning_only")),"planning-only history");
            yes(NativeXiaomiSearchInputObservation.HOME_PURPOSES.equals(e.get("allowed_native_purposes"))&&!e.containsKey("allowed_native_purpose"),"only original search entry/icon purposes");
            yes("hepta.xiaomi-home-capture-history.v1".equals(h.get("schema")),"new exact Xiaomi history schema");
            yes(Boolean.FALSE.equals(e.get("grants_action_authority"))&&Boolean.FALSE.equals(e.get("business_completion_verified")),"no authority/business success");
            yes(Boolean.FALSE.equals(e.get("published_pair_is_current_tree_claimed"))&&Boolean.TRUE.equals(e.get("fresh_action_validation_required")),"old pixels never become current target proof");
            yes(Boolean.FALSE.equals(e.get("home_later_content_relabelled_as_census_coverage")),"C watermark not rewritten");
            yes(number(e,"home_complete_census_event_watermark")==number(e,"publication_check_event_watermark"),"original C endpoint retained");
            if(scenario.equals("late_owned_content"))yes(number(e,"home_content_events_after_census")>0,"actual later content event recorded separately");
            if(scenario.equals("physical_display"))yes(number(e,"home_complete_census_event_watermark")==0,"known physical events excluded at source");
            Map<String,Object> p=object(e.get("home_pair_comparison")),q=object(e.get("post_encoding_home_pair_comparison"));
            yes(Boolean.TRUE.equals(p.get("full_census_compared"))&&Boolean.TRUE.equals(q.get("full_census_compared")),"A/B/C full census comparisons");
            for(String k:Arrays.asList("first_census","second_census","post_encoding_census")){
                Map<String,Object> c=object(h.get(k));yes(Boolean.TRUE.equals(c.get("complete")),"complete original "+k);
                yes(((List<?>)c.get("nodes")).size()==number(c,"visited"),"all nodes retained in "+k);
            }
            Map<String,Object> ref=object(p.get("complete_comparison_artifact"));
            yes(r.get("home_history_sha256").equals(ref.get("sha256"))&&number(r,"home_history_bytes")==number(ref,"bytes"),"exact persisted full history binding");
            yes(number(r,"capture_evidence_bytes")<=8192,"original metadata budget");
            yes(p.containsKey("search_role_facts_sha256")&&!p.containsKey("search_role_facts"),"compact summary keeps role digest only");
            yes(object(h.get("pre_encoding")).containsKey("search_role_facts")&&object(h.get("post_encoding")).containsKey("search_role_facts"),"complete role facts stay in hashed A/B/C artifact");
            yes(Boolean.FALSE.equals(p.get("banner_click_authorized"))&&Boolean.FALSE.equals(q.get("banner_click_authorized")),"banner never enters action authority");
        }else yes(number(r,"home_history_files")==0&&number(r,"png_files")==0,"unpublished history/pixels removed");
        cases.add(r);
    }
    public static void main(String[] args)throws Exception{
        for(String s:Arrays.asList("rotating_home","changes_only_at_C","late_owned_content","physical_display"))run(s,true);
        for(String s:Arrays.asList("nonpreview_owner","later_preview_owner","unsupported_apk","text_search_route","foreign_package","wrong_phase","other_window","focus_boundary","unknown_display",
                "late_unknown","target_changed_C","interactive_change_C","unclassified_change_C","missing_census_C","profile_token_C",
                "owner_replaced","authorization_replaced","goal_replaced_after_C","omitted_C","deadline_at_C","deadline_expired","corrupt_history"))run(s,false);
        List<String> names=new ArrayList<String>();for(Map<String,Object> c:cases)names.add((String)c.get("scenario"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-home-observer-host-cases.v1");out.put("all_pass",true);
        out.put("cases",cases.size());out.put("case_names",names);out.put("assertions",assertions);out.put("records",cases);
        out.put("phone_operations",0);out.put("model_executed",false);out.put("business_completion_verified",false);
        Files.write(Paths.get(args[0]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
}
