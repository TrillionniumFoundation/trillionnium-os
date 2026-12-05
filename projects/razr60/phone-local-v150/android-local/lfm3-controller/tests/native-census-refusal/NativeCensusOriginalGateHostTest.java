package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.JSONObject;
/** The same actual original HAP gate matrix runs against each complete App jar. */
public final class NativeCensusOriginalGateHostTest {
    static final Map<String,Object> outcomes=new LinkedHashMap<String,Object>();
    static void sample(String name,NativeCensusRefusalHostTest.Change change,boolean wanted)throws Exception{
        Object g=NativeCensusRefusalHostTest.graph();change.apply(g);
        boolean accepted=false;Map<String,Object> c=null;String refusal=null;
        try{c=NativeCensusRefusalHostTest.census(g);accepted=true;}
        catch(IllegalArgumentException e){refusal=e.getMessage();}
        if(accepted!=wanted)throw new AssertionError(name+" accepted="+accepted);
        if(!wanted&&!"complete native AX census missing".equals(refusal))throw new AssertionError("changed refusal: "+refusal);
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("accepted",accepted);row.put("refusal",refusal);
        if(c!=null){byte[] digest=MessageDigest.getInstance("SHA-256").digest(new JSONObject(c).toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder h=new StringBuilder();for(byte b:digest)h.append(String.format(Locale.ROOT,"%02x",b&255));row.put("complete_census_json_sha256",h.toString());}
        outcomes.put(name,row);
    }
    public static void main(String[] args)throws Exception{
        sample("complete",g->{},true);
        sample("missing_stats",g->NativeCensusRefusalHostTest.set(g,"collectionStats",null),false);
        sample("graph_truncated",g->NativeCensusRefusalHostTest.set(g,"truncated",true),false);
        sample("pending",g->NativeCensusRefusalHostTest.set(g,"collectionStats",NativeCensusRefusalHostTest.stats(1,1,1,0,0,0)),false);
        sample("node_omission",g->NativeCensusRefusalHostTest.set(g,"collectionStats",NativeCensusRefusalHostTest.stats(2,1,0,1,0,0)),false);
        sample("text_omission",g->NativeCensusRefusalHostTest.set(g,"collectionStats",NativeCensusRefusalHostTest.stats(2,1,0,0,1,0)),false);
        sample("child_omission",g->NativeCensusRefusalHostTest.set(g,"collectionStats",NativeCensusRefusalHostTest.stats(1,1,0,0,0,1)),false);
        sample("missing_ref",g->NativeCensusRefusalHostTest.refs(g).clear(),false);
        sample("wrong_package",g->NativeCensusRefusalHostTest.set(NativeCensusRefusalHostTest.rows(g).get(0),"packageName","example.foreign"),false);
        sample("missing_path",g->NativeCensusRefusalHostTest.set(NativeCensusRefusalHostTest.rows(g).get(0),"nativeTreePath",null),false);
        sample("unknown_selection",g->NativeCensusRefusalHostTest.set(NativeCensusRefusalHostTest.rows(g).get(0),"selectionStateObserved",false),false);
        sample("missing_signature",g->NativeCensusRefusalHostTest.set(NativeCensusRefusalHostTest.rows(g).get(0),"observedAppTreeSignature",null),false);
        sample("changed_signature",g->NativeCensusRefusalHostTest.set(NativeCensusRefusalHostTest.refs(g).get("n1"),"appTreeSignature",NativeCensusRefusalHostTest.repeat('b',64)),false);
        sample("ime_unknown",g->NativeCensusRefusalHostTest.set(g,"state",new ObservationState(NativeCensusRefusalHostTest.HASH,ImeVisibility.UNKNOWN)),false);
        sample("ime_visible",g->NativeCensusRefusalHostTest.set(g,"state",new ObservationState(NativeCensusRefusalHostTest.HASH,ImeVisibility.VISIBLE)),false);
        sample("window_unknown",g->NativeCensusRefusalHostTest.set(g,"windowMetadata",ObservedWindowMetadata.unknown(new int[]{0,0,100,100},"Frame")),false);
        sample("window_other_display",g->NativeCensusRefusalHostTest.set(g,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,100,100},"Frame",1,10,new int[]{0,0,100,100},"")),false);
        sample("raw_missing",g->NativeCensusRefusalHostTest.set(g,"nativeActionNodes",null),false);
        sample("raw_count",g->NativeCensusRefusalHostTest.set(g,"nativeActionNodes",Arrays.asList(NativeCensusRefusalHostTest.raw(),NativeCensusRefusalHostTest.raw())),false);
        sample("windows_missing",g->NativeCensusRefusalHostTest.set(g,"nativeActionWindows",null),false);
        sample("dimensions_missing",g->NativeCensusRefusalHostTest.set(g,"nativeActionWidth",0),false);
        sample("native_incomplete",g->NativeCensusRefusalHostTest.set(g,"nativeObservationComplete",false),false);
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("all_pass",true);report.put("cases",outcomes.size());
        report.put("outcomes",outcomes);report.put("complete_production_jar",true);report.put("phone_execution",false);
        Files.write(Paths.get(args[0]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
    }
}
