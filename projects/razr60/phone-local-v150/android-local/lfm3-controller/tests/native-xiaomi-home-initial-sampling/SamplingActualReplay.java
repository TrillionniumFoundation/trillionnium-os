package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Snapshot;
import org.trillionnium.hepta.local.NativeActionSnapshotCheckHostTest.Fixture;
/** Original complete device node arrays. The surrounding observer IO is explicitly a host port. */
public final class SamplingActualReplay {
    static final String PAIR_SHA="e9d5b48bf428bd1d0dcb825bc59c9d03ec043330a3800ab18ffe01cf958fbd14";
    static final String INSTALLED="ae070b251cd4977754c498f24a527de1d28e38df878fdd2628fe8cfb3f026eab";
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object value){if(!(value instanceof Map))throw new IllegalArgumentException("object");return(Map<String,Object>)value;}
    static Map<String,Object> read(String path)throws Exception{
        byte[] bytes=Files.readAllBytes(Paths.get(path));
        if(bytes.length!=159541||!NativeActionSnapshotCheck.hash(new String(bytes,StandardCharsets.UTF_8)).equals(PAIR_SHA))
            throw new IllegalArgumentException("complete actual b7f0cf pair bytes required");
        return map(XiaomiHomePairHostTest.value(new JSONObject(new String(bytes,StandardCharsets.UTF_8))));
    }
    static Fixture home(String path,boolean after)throws Exception{
        Map<String,Object> pair=read(path);
        Snapshot s=XiaomiHomePairHostTest.actual(map(pair.get(after?"after":"before")),pair,INSTALLED);
        Fixture f=new Fixture(NativeActionSnapshotCheck.SEARCH,NativeAppGoal.XIAOMI_PACKAGE);
        f.env=new TreeMap<String,Object>(s.env);f.nodes.clear();
        for(NativeActionSnapshotCheck.Node n:s.nodes.values())f.nodes.put(n.path,new TreeMap<String,Object>(n.v));
        return f;
    }
    public static void main(String[] args)throws Exception{
        Map<String,Object> pair=read(args[0]);
        Snapshot a=XiaomiHomePairHostTest.actual(map(pair.get("before")),pair,INSTALLED);
        Snapshot b=XiaomiHomePairHostTest.actual(map(pair.get("after")),pair,INSTALLED);
        Map<String,Object> proof=NativeXiaomiSearchInputObservation.compareHome(a,b);
        if(a.nodes.size()!=75||b.nodes.size()!=75||((List<?>)proof.get("changed_paths")).size()!=9
                ||!"0/0/1/0/0".equals(proof.get("blank_banner_path"))
                ||!Boolean.TRUE.equals(proof.get("all_other_nodes_exact"))
                ||!Boolean.FALSE.equals(proof.get("banner_click_authorized")))throw new AssertionError("actual complete pair");
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.xiaomi083.original-complete-pair-replay.v1");out.put("all_pass",true);
        out.put("cases",1);out.put("assertions",6);out.put("proof",proof);out.put("actual_pair_sha256",PAIR_SHA);
        out.put("original_request_remains_failed",true);out.put("actual_post_screenshot_census_available",false);
        out.put("diagnostic_request_coordinate_only",true);out.put("production_observation_id_available",false);
        out.put("phone_operations",0);out.put("grants_publication",false);out.put("business_completion_verified",false);
        Files.write(Paths.get(args[1]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
}
