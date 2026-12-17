package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.JSONObject;

/** Actual retained Xiaomi152 node values exercise the real diagnostic accumulator.
 * The rejection/comparison call sequence is a host regression, not a claim that
 * the lost first real pair can be reconstructed. Wrapper fixtures are explicitly
 * synthetic producer-shaped inputs; no Android reads, screenshot or effect. */
public final class XiaomiFirstRejectedPairHostTest {
    static boolean candidate;static int assertions;
    static final List<Map<String,Object>> checks=new ArrayList<Map<String,Object>>();
    static Map<String,Object> original;static long now;
    interface Work {void run()throws Exception;}
    static void yes(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void one(String name,Work work)throws Exception {int a=assertions;work.run();checks.add(map("name",name,"passed",true,"assertions",assertions-a));}
    static Map<String,Object> map(Object... pairs){Map<String,Object> v=new LinkedHashMap<String,Object>();for(int i=0;i<pairs.length;i+=2)v.put((String)pairs[i],pairs[i+1]);return v;}
    @SuppressWarnings("unchecked")static Map<String,Object> obj(Object o){return (Map<String,Object>)o;}
    @SuppressWarnings("unchecked")static List<Map<String,Object>> rows(Object o){return (List<Map<String,Object>>)o;}
    static long number(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static String str(Map<String,Object> m,String k){return (String)m.get(k);}
    static Map<String,Object> copy(Map<String,Object> m){return obj(deep(m));}
    static Object deep(Object value){
        if(value instanceof Map){Map<String,Object> out=new LinkedHashMap<String,Object>();for(Map.Entry<?,?> e:((Map<?,?>)value).entrySet())out.put((String)e.getKey(),deep(e.getValue()));return out;}
        if(value instanceof List){List<Object> out=new ArrayList<Object>();for(Object item:(List<?>)value)out.add(deep(item));return out;}
        return value;
    }
    static String hash(String s)throws Exception {StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)))out.append(String.format("%02x",b&255));return out.toString();}
    static ObservationDiagnostics trace(){return new ObservationDiagnostics(str(original,"task_id"),str(original,"request_id"),str(original,"owner_sha256"),str(original,"package"),
        str(original,"background_generation"),((Number)original.get("display_id")).intValue(),((Number)original.get("request_sequence")).intValue(),
        number(original,"started_elapsed_ms"),number(original,"deadline_elapsed_ms"));}
    static ObservationDiagnostics.CensusStamp stamp(Map<String,Object> raw){return new ObservationDiagnostics.CensusStamp(obj(raw.get("identity")),str(raw,"app_tree_sha256"),
        str(raw,"observation_state_sha256"),str(raw,"window_metadata_sha256"),rows(raw.get("native_nodes")).size(),rows(raw.get("native_nodes")),obj(raw.get("read")));}
    static Map<String,Object> watermark(){return map("events",0L,"unknown",0L,"content",0L,"boundary",0L);}
    static void record(ObservationDiagnostics d,ObservationDiagnostics.CensusStamp a,ObservationDiagnostics.CensusStamp b,String reason,long t){
        d.xiaomiHomeScreenshotRejected(reason,a,b,watermark(),watermark(),watermark(),number(original,"started_elapsed_ms"),
            a==null?-1:number(a.privateReadContext,"read_started_elapsed_ms"),b==null?-1:number(b.privateReadContext,"read_completed_elapsed_ms"),t);
    }
    static void recordInputs(ObservationDiagnostics d,ObservationDiagnostics.CensusStamp a,ObservationDiagnostics.CensusStamp b,
            Map<String,Object> first,Map<String,Object> second,String phase,String message,long t)throws Exception {
        d.xiaomiHomeScreenshotRejected("home_comparator_rejected",a,b,watermark(),watermark(),watermark(),number(original,"started_elapsed_ms"),
            number(a.privateReadContext,"read_started_elapsed_ms"),number(b.privateReadContext,"read_completed_elapsed_ms"),t,
            phase,"home_ax_comparison","java.lang.IllegalArgumentException",message,first,second,
            map("observation_id","11111111111111111111111111111111"),hash("synthetic-installed-set-fixture"));
    }
    static Map<String,Object> failed(ObservationDiagnostics d,long t){d.finish("failed",t);Map<String,Object> out=d.privateCensusSnapshot(t);
        for(String k:Arrays.asList("grants_action_authority","grants_publication","business_verified","changes_deadline","sent_to_model"))
            yes(Boolean.FALSE.equals(out.get(k)),k+" remains false");
        yes(number(out,"additional_node_samples")==0&&number(out,"additional_screenshots")==0,"no extra sampling");
        yes(new JSONObject(out).toString().getBytes(StandardCharsets.UTF_8).length<=ObservationDiagnostics.MAX_PRIVATE_JSON_BYTES,"original 2 MiB limit");
        return out;}
    static void pair(Map<String,Object> m,boolean value){yes(Boolean.valueOf(value).equals(m.get("complete_pair_recorded")),"pair presence");yes(number(m,"raw_pair_count")== (value?1:0),"single pair bound");}
    static String selectedReason(Map<String,Object> out){return str(obj(out.get("selected_pair_xiaomi_home_rejection")),"reason");}
    static final class WrapperFixture {
        final Map<String,Object> before=copy(obj(original.get("before"))),after=copy(obj(original.get("after")));
        final Map<String,Object> first,second;final ObservationDiagnostics.CensusStamp a,b;
        WrapperFixture(boolean hugeMetadata)throws Exception {
            String metadata=hugeMetadata?String.join("",Collections.nCopies(20000,"m")):"synthetic exact AX window metadata fixture";
            before.put("window_metadata_sha256",hash(metadata));after.put("window_metadata_sha256",hash(metadata));
            // Preserve the Service's extra statistics and int counters. axCensus
            // uses long counters and omits these two fields, so raw Map.equals is invalid.
            for(Map<String,Object> raw:Arrays.asList(before,after)){
                Map<String,Object> c=obj(raw.get("read"));
                yes(c.containsKey("native_text_utf16")&&c.containsKey("native_node_value_bytes"),"actual Service context statistics retained");
                c.put("visited_nodes",Integer.valueOf(rows(raw.get("native_nodes")).size()));
                c.put("retained_nodes",Integer.valueOf(((Number)c.get("retained_nodes")).intValue()));
            }
            a=stamp(before);b=stamp(after);first=raw(before,metadata);second=raw(after,metadata);
        }
        static Map<String,Object> raw(Map<String,Object> value,String metadata){
            Map<String,Object> old=obj(value.get("identity")),r=obj(value.get("read")),id=map();
            for(String k:Arrays.asList("task_id","owner_sha256","package","background_generation","display_id","window_id","rotation","width","height"))id.put(k,old.get(k));
            id.put("task_authorization_sha256",old.get("authorization_sha256"));id.put("actual_selection_sha256",old.get("selection_sha256"));
            id.put("execution_target_sha256",old.get("target_sha256"));id.put("native_goal_sha256",old.get("goal_sha256"));
            id.put("app_tree_sha256",value.get("app_tree_sha256"));id.put("observation_state_sha256",value.get("observation_state_sha256"));
            List<?> bounds=(List<?>)old.get("root_bounds");String[] sides={"left","top","right","bottom"};for(int i=0;i<4;i++)id.put(sides[i],bounds.get(i));
            Map<String,Object> window=map("metadata",metadata);for(String k:Arrays.asList("package","window_id","display_id","rotation","left","top","right","bottom","width","height"))window.put(k,id.get(k));
            Map<String,Object> owner=map(),profile=map();String[] a={"profile_target_sha256","profile_user_id","profile_user_serial","profile_full_uid","profile_task_id","profile_parent_task_id","profile_task_token_id"};
            String[] b={"target_identity_sha256","user_id","user_serial","full_uid","task_id","parent_task_id","task_token_id"};
            for(int i=0;i<a.length;i++){owner.put(a[i],old.get(a[i]));profile.put(b[i],old.get(a[i]));}
            return map("identity",id,"complete",true,"truncated",false,
                "read_started_elapsed_ms",r.get("read_started_elapsed_ms"),"read_completed_elapsed_ms",r.get("read_completed_elapsed_ms"),
                "census_captured_elapsed_ms",r.get("read_completed_elapsed_ms"),"ime_visibility","hidden",
                "visited",r.get("visited_nodes"),"retained",r.get("retained_nodes"),"pending",0,"child_slots_omitted",0,"node_budget_omissions",0,"text_budget_omissions",0,
                "reported_windows",r.get("reported_windows"),"window",window,"profile_window",profile,"profile_owner",owner,"nodes",value.get("native_nodes"));
        }
    }
    public static void main(String[] args)throws Exception {
        candidate="candidate".equals(args[0]);original=new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8)).toMap();now=number(original,"snapshot_elapsed_ms");
        final ObservationDiagnostics.CensusStamp a=stamp(obj(original.get("before"))),b=stamp(obj(original.get("after")));
        one("actual_values_rejection_then_saved_then_sample",()->{
            ObservationDiagnostics d=trace();record(d,a,b,"home_comparator_rejected",now);
            d.fullGraphChange("saved_graph",a,b,now+1);d.fullGraphChange("sample_graph",a,b,now+2);
            Map<String,Object> out=failed(d,now+3);pair(out,true);
            yes((candidate?"screenshot_graph":"sample_graph").equals(out.get("selected_pair_stage")),"first refusal vs baseline overwrite");
            yes(number(out,"full_graph_change_count")==2,"later compact comparison count remains live");
            yes(b.appTree.equals(obj(out.get("after")).get("app_tree_sha256"))&&b.identity.equals(obj(out.get("after")).get("identity")),"actual original node identity unchanged");
            if(candidate)yes("home_comparator_rejected".equals(selectedReason(out))&&number(out,"selected_pair_ordinal")==1,"first reason and ordinal retained");
        });
        one("second_complete_refusal_never_replaces_first",()->{
            ObservationDiagnostics d=trace();record(d,a,b,"home_comparator_rejected",now);record(d,a,b,"pair_seal_rejected",now+1);
            Map<String,Object> out=failed(d,now+2);pair(out,true);yes((candidate?"home_comparator_rejected":"pair_seal_rejected").equals(selectedReason(out)),"first precise refusal");
            yes(number(out,"xiaomi_home_screenshot_rejection_count")==2,"later refusals counted");
        });
        one("raw_pair_never_exposed_while_request_running",()->{
            ObservationDiagnostics d=trace();record(d,a,b,"home_comparator_rejected",now);Map<String,Object> out=d.privateCensusSnapshot(now);pair(out,false);
            yes(!out.containsKey("before")&&!out.containsKey("selected_pair_comparison_inputs"),"terminal-only private values");
        });
        one("published_clears_raw_failed_pair",()->{
            ObservationDiagnostics d=trace();record(d,a,b,"home_comparator_rejected",now);d.published("11111111111111111111111111111111",now+1);
            Map<String,Object> out=d.privateCensusSnapshot(now+2);pair(out,false);yes(!out.containsKey("before")&&!out.containsKey("selected_pair_comparison_inputs"),"success cannot carry failure nodes");
        });
        one("terminal_is_immutable",()->{
            ObservationDiagnostics d=trace();record(d,a,b,"home_comparator_rejected",now);Map<String,Object> out=failed(d,now+1);
            d.fullGraphChange("saved_graph",a,b,now+2);record(d,a,b,"pair_seal_rejected",now+2);
            yes(out.equals(d.privateCensusSnapshot(now+3)),"no terminal rewrite");
        });
        one("missing_pair_does_not_preempt_first_complete_pair",()->{
            ObservationDiagnostics d=trace();record(d,a,null,"complete_graph_unavailable",now);record(d,a,b,"home_comparator_rejected",now+1);
            Map<String,Object> out=failed(d,now+2);pair(out,true);yes(number(out,"selected_pair_ordinal")==2,"first complete pair selected");
        });
        one("incomplete_context_remains_unavailable",()->{
            Map<String,Object> raw=copy(obj(original.get("after")));obj(raw.get("read")).put("native_observation_complete",false);
            ObservationDiagnostics d=trace();record(d,a,stamp(raw),"home_comparator_rejected",now);pair(failed(d,now+1),false);
        });
        for(final String key:Arrays.asList("task_id","owner_sha256","background_generation","display_id")){
            one("foreign_"+key+"_does_not_pin",()->{
                Map<String,Object> raw=copy(obj(original.get("after")));Map<String,Object> id=obj(raw.get("identity"));
                if("task_id".equals(key))id.put(key,"22222222222222222222222222222222");
                else if("owner_sha256".equals(key))id.put(key,hash("foreign-owner"));
                else if("background_generation".equals(key))id.put(key,"aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
                else id.put(key,152);
                ObservationDiagnostics d=trace();record(d,a,stamp(raw),"home_comparator_rejected",now);pair(failed(d,now+1),false);
            });
        }
        one("first_complete_pair_over_budget_is_explicit_not_truncated_or_replaced",()->{
            Map<String,Object> huge=copy(obj(original.get("before")));String label=String.join("",Collections.nCopies(4096,"b"));
            for(Map<String,Object> node:rows(huge.get("native_nodes")))node.put("label",label);
            Map<String,Object> second=copy(huge);second.put("read",copy(obj(obj(original.get("after")).get("read"))));
            ObservationDiagnostics d=trace();record(d,stamp(huge),stamp(second),"home_comparator_rejected",now);
            d.fullGraphChange("saved_graph",a,b,now+1);
            Map<String,Object> out=failed(d,now+2);pair(out,!candidate);
            if(candidate)yes("complete_pair_value_budget_exceeded".equals(out.get("status")),"budget refusal retained");
        });
        if(candidate){
            one("producer_shaped_metadata_accepts_int_long_and_service_only_statistics",()->{
                WrapperFixture f=new WrapperFixture(false);ObservationDiagnostics d=trace();recordInputs(d,f.a,f.b,f.first,f.second,"screenshot_graph","exact synthetic comparator exception",now);
                Map<String,Object> out=failed(d,now+1);pair(out,true);Map<String,Object> inputs=obj(out.get("selected_pair_comparison_inputs"));
                yes(inputs!=null,"original AX metadata is replayable");Map<String,Object> first=obj(inputs.get("first"));
                yes("hidden".equals(first.get("ime_visibility"))&&first.containsKey("census_captured_elapsed_ms"),"producer fields preserved");
                List<String> order=new ArrayList<String>();for(Map<String,Object> node:rows(f.first.get("nodes")))order.add(str(node,"path"));
                yes(order.equals(first.get("original_node_order")),"original input order copied exactly");
                yes(obj(out.get("selected_pair_xiaomi_home_rejection")).get("comparison_stage").equals("home_ax_comparison"),"exact comparison layer");
                d.fullGraphChange("saved_graph",a,b,now+2);yes(out.equals(d.privateCensusSnapshot(now+3)),"terminal metadata frozen");
            });
            for(final String kind:Arrays.asList("owner","node","reported_window","read_clock")){
                one("metadata_"+kind+"_mismatch_does_not_replace_or_grant_pair",()->{
                    WrapperFixture f=new WrapperFixture(false);Map<String,Object> bad=copy(f.second);
                    if(kind.equals("owner"))obj(bad.get("identity")).put("owner_sha256",hash("different-owner"));
                    if(kind.equals("node"))rows(bad.get("nodes")).get(0).put("label","different price or page text");
                    if(kind.equals("reported_window"))obj(bad.get("reported_windows")).put("target_layer",3);
                    if(kind.equals("read_clock"))bad.put("read_completed_elapsed_ms",number(bad,"read_completed_elapsed_ms")+1);
                    ObservationDiagnostics d=trace();recordInputs(d,f.a,f.b,f.first,bad,"screenshot_graph","fixture",now);
                    Map<String,Object> out=failed(d,now+1);pair(out,true);yes(!out.containsKey("selected_pair_comparison_inputs"),"unbound metadata omitted");
                    yes("copied_inputs_unavailable_or_not_bound_to_pair".equals(obj(out.get("selected_pair_xiaomi_home_rejection")).get("comparison_inputs_status")),"reason is explicit");
                });
            }
            one("metadata_respects_existing_64KiB_budget_without_losing_pair",()->{
                WrapperFixture f=new WrapperFixture(true);ObservationDiagnostics d=trace();recordInputs(d,f.a,f.b,f.first,f.second,"screenshot_graph","fixture",now);
                Map<String,Object> out=failed(d,now+1);pair(out,true);yes(!out.containsKey("selected_pair_comparison_inputs"),"bounded metadata omission");
            });
            one("actual_private_serializer_drops_metadata_with_overbudget_pair",()->{
                WrapperFixture f=new WrapperFixture(false);ObservationDiagnostics d=trace();recordInputs(d,f.a,f.b,f.first,f.second,"screenshot_graph","fixture",now);d.finish("failed",now+1);
                // Deliberate serialization fault injection after ordinary admission.
                // No actual capture or accepted census is presented as over-budget.
                java.lang.reflect.Field field=ObservationDiagnostics.class.getDeclaredField("privatePairXiaomiHomeInputs");field.setAccessible(true);
                field.set(d,map("original_nodes_preserved",true,"node_values_source","selected_rejected_pair_before_and_after_native_nodes",
                    "padding",String.join("",Collections.nCopies(ObservationDiagnostics.MAX_PRIVATE_JSON_BYTES,"z"))));
                Class<?> type=Class.forName("org.trillionnium.hepta.local.HeptaAccessibilityService$PrivateCensusSnapshot");
                java.lang.reflect.Constructor<?> constructor=type.getDeclaredConstructor(ObservationDiagnostics.class);constructor.setAccessible(true);
                java.util.concurrent.Callable<?> serializer=(java.util.concurrent.Callable<?>)constructor.newInstance(d);
                Map<String,Object> out=new JSONObject((String)serializer.call()).toMap();pair(out,false);
                yes("serialization_budget_exceeded".equals(out.get("status")),"actual fallback executed");
                yes(!out.containsKey("before")&&!out.containsKey("after")&&!out.containsKey("selected_pair_comparison_inputs"),"raw values and dependent replay metadata omitted together");
            });
            one("saved_graph_rejection_keeps_actual_phase_and_bounded_exception",()->{
                WrapperFixture f=new WrapperFixture(false);ObservationDiagnostics d=trace();recordInputs(d,f.a,f.b,f.first,f.second,"saved_graph",String.join("",Collections.nCopies(500,"e")),now);
                Map<String,Object> out=failed(d,now+1);pair(out,true);Map<String,Object> reason=obj(out.get("selected_pair_xiaomi_home_rejection"));
                yes("saved_graph".equals(out.get("selected_pair_stage"))&&"saved_graph".equals(reason.get("phase")),"correct publication comparison phase");
                yes(str(reason,"exception_message").length()==384&&Boolean.TRUE.equals(reason.get("exception_message_truncated")),"original exception remains bounded");
                yes("java.lang.IllegalArgumentException".equals(reason.get("exception_class")),"original exception class");
            });
        }
        Map<String,Object> report=map("schema","hepta.xiaomi-first-rejected-pair-host.v1","mode",args[0],"passed",true,"cases",checks.size(),"assertions",assertions,"checks",checks,
            "production_diagnostic_class_executed",true,"production_class_overrides",false,"actual_retained_node_values",true,"first_lost_real_pair_reconstructed",false,
            "sequence_is_host_regression",true,"explicit_platform_clock_port",true,"serializer_fault_injection_is_synthetic",true,"wrapper_fixtures_are_synthetic_producer_shaped",true,"phone_operations",0,"model_executed",false,"business_completed",false);
        Files.write(Paths.get(args[2]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject(report).toString());
    }
}
