package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;import org.json.*;
public final class InitialSamplingHostTest {
    static int assertions;
    static void check(boolean yes,String s){assertions++;if(!yes)throw new AssertionError(s);}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object value){return(Map<String,Object>)value;}
    static void positive(Map<String,Object> r){
        check(((Number)r.get("publications")).intValue()==1,"one original publication");
        check(Boolean.TRUE.equals(r.get("capture_admitted"))&&Boolean.TRUE.equals(r.get("sampling_proof_present")),"classified pair admitted original capture");
        check(((Number)r.get("samples_before_capture")).intValue()==3,"original native-mode reset retained");
        check(((Number)r.get("full_reads")).intValue()==5,"three scheduled samples plus original B/C");
        Map<String,Object> h=map(r.get("history")),s=map(h.get("sampling_stability"));
        check("hepta.xiaomi-home-sampling-pair.v1".equals(s.get("schema")),"exact pair schema");
        check(r.get("observation_id").equals(s.get("observation_id")),"reserved UUID becomes real observation");
        check(!s.get("request_id").equals(s.get("observation_id")),"request ID is not publication ID");
        Map<String,Object> a=map(s.get("before_census")),b=map(s.get("after_census"));
        check(((List<?>)a.get("nodes")).size()==75&&((List<?>)b.get("nodes")).size()==75,"both complete original arrays");
        check(!s.get("before_census_sha256").equals(s.get("after_census_sha256")),"distinct actual censuses preserved");
        Map<String,Object> p=map(s.get("comparison"));
        check(((List<?>)p.get("changed_paths")).size()==9&&Boolean.TRUE.equals(p.get("all_other_nodes_exact")),"only original nine blank leaves");
        check(Boolean.FALSE.equals(p.get("banner_click_authorized"))&&Boolean.FALSE.equals(s.get("grants_action_authority")),"no action from sampling");
        check(Boolean.FALSE.equals(s.get("historic_events_reclassified")),"no retroactive event typing");
        check(((Number)r.get("history_bytes")).intValue()<=786432,"original full-history byte limit");
        check(map(r.get("capture_evidence")).containsKey("sampling_stability"),"summary points to full history");
        int nulls=0;for(Object n:(List<?>)a.get("nodes")){Map<String,Object> row=map(n);if(row.containsKey("label")&&row.get("label")==null)nulls++;}
        check(nulls>0,"actual null node values preserved");
        check(((Number)s.get("sample_gap_ms")).intValue()==200&&((Number)s.get("settle_limit_ms")).intValue()==10000,"original timing constants");
    }
    public static void main(String[] args)throws Exception{
        String[] cases={"actual_blank_banner","owned_content","nonpreview_owner","later_preview_owner","wrong_installed",
            "protected_text","missing_nodes","omitted_node","ime_visible","unfocused_window","extra_window","window_changed","profile_token","profile_full_uid",
            "generation_changed","owner_changed","task_changed","authorization_changed","selection_changed","target_changed","goal_changed",
            "unknown_event","boundary_event","other_window_event","cancelled","settle_expired","request_expired","read_before_request",
            "sample_epoch_changed","sample_ordinal_changed","protected_change_after_screenshot","unknown_after_screenshot",
            "protected_change_at_publication","unknown_at_publication","corrupt_history","capture_id_tampered",
            "controller_changed_at_publish","authorization_changed_at_publish"};
        List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();int passed=0;
        for(String name:cases){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("case",name);
            try{Map<String,Object> r=ObserverPipelineHost.exerciseInitialSampling(name);row.put("actual",r);
                boolean expected=name.equals("actual_blank_banner")||name.equals("owned_content");
                if(expected)positive(r);else check(((Number)r.get("publications")).intValue()==0,"original refusal preserved: "+name);
                for(String k:new String[]{"all_graphs_closed","all_bitmaps_recycled","all_buffers_closed","workers_drained","no_action_work","original_deadline_preserved","task_deadline_preserved"})
                    check(Boolean.TRUE.equals(r.get(k)),name+" "+k);
                check(Boolean.FALSE.equals(r.get("business_completion_verified")),"no host business claim");
                row.put("passed",true);passed++;
            }catch(Throwable failure){row.put("passed",false);row.put("error",failure.toString());
                java.io.StringWriter text=new java.io.StringWriter();failure.printStackTrace(new java.io.PrintWriter(text));row.put("traceback",text.toString());}
            rows.add(row);System.out.println((Boolean.TRUE.equals(row.get("passed"))?"PASS ":"FAIL ")+name);
        }
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi083.initial-sampling-cases.v1");
        out.put("all_pass",passed==cases.length);out.put("cases",cases.length);out.put("assertions",assertions);out.put("results",rows);
        out.put("device_graph_pair_replayed",true);out.put("surrounding_scope_clocks_pixels_and_C_are_host_ports",true);
        out.put("phone_operations",0);out.put("model_executed",false);out.put("business_completion_verified",false);
        Files.write(Paths.get(args[0]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        if(passed!=cases.length)throw new AssertionError("initial sampling cases "+passed+"/"+cases.length);
    }
}
