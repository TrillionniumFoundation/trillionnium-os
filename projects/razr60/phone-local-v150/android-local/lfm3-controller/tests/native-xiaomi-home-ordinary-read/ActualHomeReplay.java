package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Snapshot;
import org.trillionnium.hepta.local.NativeActionSnapshotCheckHostTest.Fixture;

/** Actual complete diagnostic values; never a published observation or authority. */
public final class ActualHomeReplay {
    static final String PAIR_SHA="9aae42b99a60eae6438e555e62d9657198381530f7a64d4958465ebfa0804972";
    static final String MODAL_SHA="6c23ff913da2ef469e5781195ac5ca7f1e2d9bc5818d25aa968eac74623ae38f";
    static final String INSTALLED="ae070b251cd4977754c498f24a527de1d28e38df878fdd2628fe8cfb3f026eab";
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object x){if(!(x instanceof Map))throw new IllegalArgumentException("object");return(Map<String,Object>)x;}
    static Map<String,Object> read(String path,String expected,int size)throws Exception{
        byte[] raw=Files.readAllBytes(Paths.get(path));
        if(raw.length!=size||!NativeActionSnapshotCheck.hash(new String(raw,StandardCharsets.UTF_8)).equals(expected))
            throw new IllegalArgumentException("complete actual bytes required");
        return map(XiaomiHomePairHostTest.value(new JSONObject(new String(raw,StandardCharsets.UTF_8))));
    }
    static Fixture home(String path,boolean after)throws Exception{
        Map<String,Object> pair=read(path,PAIR_SHA,159596);
        Snapshot s=XiaomiHomePairHostTest.actual(map(pair.get(after?"after":"before")),pair,INSTALLED);
        Fixture f=new Fixture(NativeActionSnapshotCheck.SEARCH,NativeAppGoal.XIAOMI_PACKAGE);
        f.env=new TreeMap<String,Object>(s.env);f.nodes.clear();
        for(NativeActionSnapshotCheck.Node n:s.nodes.values())f.nodes.put(n.path,new TreeMap<String,Object>(n.v));
        return f;
    }
    static Fixture modal(String path)throws Exception{
        Map<String,Object> raw=read(path,MODAL_SHA,7920),c=map(raw.get("census")),id=map(c.get("identity"));
        Fixture f=new Fixture("diagnostic_modal_read_only",NativeAppGoal.XIAOMI_PACKAGE);
        f.nodes.clear();for(Object row:(List<?>)c.get("nodes")){
            Map<String,Object> n=map(row);f.nodes.put((String)n.get("path"),new TreeMap<String,Object>(n));
        }
        f.env.put("window_id",id.get("window_id"));
        f.env.put("root_bounds",Arrays.asList(id.get("left"),id.get("top"),id.get("right"),id.get("bottom")));
        f.env.put("visited",c.get("visited"));return f;
    }
    public static void main(String[] args)throws Exception{
        Map<String,Object> pair=read(args[0],PAIR_SHA,159596);
        Snapshot a=XiaomiHomePairHostTest.actual(map(pair.get("before")),pair,INSTALLED);
        Snapshot b=XiaomiHomePairHostTest.actual(map(pair.get("after")),pair,INSTALLED);
        Map<String,Object> proof=NativeXiaomiSearchInputObservation.compareHome(a,b);
        if(a.nodes.size()!=75||b.nodes.size()!=75||((List<?>)proof.get("changed_paths")).size()!=9
                ||!"0/0/1/0/0".equals(proof.get("blank_banner_path"))
                ||!Boolean.TRUE.equals(proof.get("all_other_nodes_exact"))
                ||!Boolean.FALSE.equals(proof.get("banner_click_authorized")))throw new AssertionError("actual complete pair");
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-ordinary-home.actual-pair-replay.v1");
        out.put("all_pass",true);out.put("cases",1);out.put("assertions",6);out.put("proof",proof);
        out.put("actual_pair_sha256",PAIR_SHA);out.put("correlation_request_id_only",true);
        out.put("production_observation_id_available",false);out.put("actual_post_persistence_census_available",false);
        out.put("actual_phone_request_remains_failed",true);out.put("phone_operations",0);
        out.put("business_completion_verified",false);out.put("grants_publication",false);
        Files.write(Paths.get(args[1]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
}
