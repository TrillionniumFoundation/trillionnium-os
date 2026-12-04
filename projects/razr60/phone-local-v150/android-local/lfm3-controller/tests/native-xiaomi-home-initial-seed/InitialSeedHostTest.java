package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
public final class InitialSeedHostTest {
    static int assertions;
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object v){return(Map<String,Object>)v;}
    public static void main(String[] args)throws Exception{
        boolean successor=Boolean.parseBoolean(args[1]);
        String[] names={"actual_blank_banner","preseed_content","preseed_every_content","preseed_boundary",
            "preseed_unknown","owned_content","boundary_event","other_window_event","unknown_event",
            "protected_text","protected_change_after_screenshot","protected_change_at_publication",
            "cancelled","settle_expired","request_expired","sample_epoch_changed","sample_ordinal_changed",
            "profile_token","authorization_changed","corrupt_history","controller_changed_at_publish"};
        List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();int passed=0;
        for(String name:names){
            Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("case",name);
            try{
                Map<String,Object> r=ObserverPipelineHost.exerciseInitialSeedScenario(name);row.put("actual",r);
                boolean expected=name.equals("actual_blank_banner")||name.equals("owned_content")
                    ||successor&&(name.equals("preseed_content")||name.equals("preseed_every_content")||name.equals("preseed_boundary"));
                check(((Number)r.get("publications")).intValue()==(expected?1:0),"expected publication "+expected+" "+name);
                if(expected)InitialSamplingHostTest.positive(r);
                for(String key:new String[]{"all_graphs_closed","all_bitmaps_recycled","all_buffers_closed","workers_drained",
                        "no_action_work","original_deadline_preserved","task_deadline_preserved"})
                    check(Boolean.TRUE.equals(r.get(key)),name+" "+key);
                check(Boolean.FALSE.equals(r.get("business_completion_verified")),"host only");
                if(name.startsWith("preseed_")){
                    List<?> events=(List<?>)r.get("seed_events");check(!events.isEmpty(),"event really injected");
                    for(Object e:events){Map<String,Object> ev=map(e),a=map(ev.get("before")),b=map(ev.get("after"));
                        check(((Number)b.get("events")).longValue()==((Number)a.get("events")).longValue()+1,"actual event recorded once");
                        if(Boolean.FALSE.equals(ev.get("baseline_before"))&&!name.equals("preseed_unknown"))
                            check(((Number)b.get("boundary")).longValue()==((Number)a.get("boundary")).longValue()+1,"prebaseline event retains boundary kind");
                    }
                }
                row.put("passed",true);passed++;
            }catch(Throwable t){row.put("passed",false);row.put("error",t.toString());
                java.io.StringWriter w=new java.io.StringWriter();t.printStackTrace(new java.io.PrintWriter(w));row.put("traceback",w.toString());}
            rows.add(row);System.out.println((Boolean.TRUE.equals(row.get("passed"))?"PASS ":"FAIL ")+name);
        }
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi086.initial-seed-host.v1");
        out.put("all_pass",passed==names.length);out.put("cases",names.length);out.put("assertions",assertions);
        out.put("source_successor",successor);out.put("results",rows);out.put("phone_operations",0);
        out.put("actual_device_pair_preserved",true);out.put("surrounding_clocks_events_scope_pixels_and_C_are_host_ports",true);
        out.put("original_phone_request_remains_failed",true);out.put("business_verified",false);
        Files.write(Paths.get(args[0]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        if(passed!=names.length)throw new AssertionError("seed cases "+passed+"/"+names.length);
    }
}
