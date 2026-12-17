package org.trillionnium.hepta.local;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Method;
import java.util.*;
import org.json.*;

/** Private retained-diagnostic replay; no Android service, graph or authority.
 * The failed request did not publish an observation. The required observation
 * identifier below is explicitly a synthetic comparator-only fixture value.
 * Every actual node, window digest and profile/task field remains unmodified.
 */
public final class XiaomiActualHintReplay {
    static Object plain(Object v) {
        if(v == JSONObject.NULL) return null;
        if(v instanceof JSONObject) {
            Map<String,Object> m=new TreeMap<String,Object>();
            for(String k:((JSONObject)v).keySet())m.put(k,plain(((JSONObject)v).get(k)));
            return m;
        }
        if(v instanceof JSONArray) {
            List<Object> a=new ArrayList<Object>();
            for(int i=0;i<((JSONArray)v).length();i++)a.add(plain(((JSONArray)v).get(i)));
            return a;
        }
        return v;
    }
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object x){return (Map<String,Object>)x;}
    static NativeActionSnapshotCheck.Snapshot snapshot(Map<String,Object> raw,String installed) throws Exception {
        Map<String,Object> env=new TreeMap<String,Object>(map(raw.get("identity"))),read=map(raw.get("read"));
        env.put("installed_set_sha256",installed);
        env.put("origin_observation_id","f1483e3d5d644a5f8d504c640fe9c501");
        env.put("window_metadata_sha256",raw.get("window_metadata_sha256"));
        Method digest=NativeXiaomiSearchInputObservation.class.getDeclaredMethod("axFingerprint",Object.class);
        digest.setAccessible(true);
        env.put("reported_windows_sha256",digest.invoke(null,read.get("reported_windows")));
        env.put("reported_windows_complete",read.get("reported_windows_complete"));
        env.put("ime_visibility",read.get("ime_visibility"));
        env.put("captured_elapsed_ms",read.get("read_completed_elapsed_ms"));
        env.put("full_native_complete",read.get("native_observation_complete"));
        env.put("visited",read.get("visited_nodes"));
        env.put("pending",read.get("pending_nodes_at_stop"));
        env.put("node_omissions",read.get("nodes_omitted_by_node_limit"));
        env.put("text_omissions",read.get("nodes_omitted_by_text_limit"));
        env.put("child_omissions",read.get("child_slots_omitted_by_traversal_limit"));
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(Object node:(List<?>)raw.get("native_nodes"))nodes.add(new NativeActionSnapshotCheck.Node(map(node)));
        return new NativeActionSnapshotCheck.Snapshot(env,nodes);
    }
    interface Probe{Object run()throws Exception;}
    static Map<String,Object> check(String name,Probe p){
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
        try{row.put("value",p.run());row.put("accepted",true);}
        catch(Exception e){row.put("accepted",false);row.put("exception",e.getClass().getName());row.put("message",e.getMessage());
            List<String> stack=new ArrayList<String>();for(StackTraceElement s:e.getStackTrace())stack.add(s.toString());row.put("stack",stack);}
        return row;
    }
    public static void main(String[] args)throws Exception {
        Map<String,Object> raw=map(plain(new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8))));
        Map<String,Object> result=map(plain(new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8))));
        Map<String,Object> completion=map(result.get("completion_evidence"));
        String installed=(String)map(completion.get("profile_target")).get("apk_set_sha256");
        final NativeActionSnapshotCheck.Snapshot a=snapshot(map(raw.get("before")),installed),b=snapshot(map(raw.get("after")),installed);
        List<Object> checks=new ArrayList<Object>();
        checks.add(check("actual_before_roles",()->NativeActionSnapshotCheck.searchPlanningRoleFacts(a)));
        checks.add(check("actual_after_roles",()->NativeActionSnapshotCheck.searchPlanningRoleFacts(b)));
        checks.add(check("actual_before_self_pair",()->NativeXiaomiSearchInputObservation.compareHome(a,a)));
        checks.add(check("actual_after_self_pair",()->NativeXiaomiSearchInputObservation.compareHome(b,b)));
        checks.add(check("actual_retained_pair",()->NativeXiaomiSearchInputObservation.compareHome(a,b)));
        checks.add(check("actual_existing_image_carousel_classifier",()->{
            Method m=NativeActionSnapshotCheck.class.getDeclaredMethod("xiaomiSearchImageCarouselVariation",NativeActionSnapshotCheck.Snapshot.class,NativeActionSnapshotCheck.Snapshot.class,String.class);
            m.setAccessible(true);return m.invoke(null,a,b,(String)NativeActionSnapshotCheck.searchPlanningRoleFacts(a).get("target_path"));
        }));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-actual-hint-classifier-replay.v1");
        out.put("checks",checks);out.put("input_nodes",Arrays.asList(a.nodes.size(),b.nodes.size()));
        out.put("native_node_values_modified",false);out.put("unpublished_observation_id_is_synthetic_test_only",true);
        out.put("observation_published",false);out.put("android_service_lifecycle_tested",false);out.put("phone_operations",0);
        System.out.println(new JSONObject(out).toString(2));
    }
}
