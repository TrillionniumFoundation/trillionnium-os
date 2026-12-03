package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** HOST metadata-parser tests only. A real archive additionally executes the
 * unchanged actual SDK A/B constructor, full C comparison, publication contract
 * and exact evidence equality. These tiny synthetic maps are not AX receipts,
 * observed frames, source admission, live authority or business evidence. */
public final class PublicationArtifactHostTest {
    interface Mutation {void run(F f)throws Exception;}
    static int cases;
    static void need(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    static final class F {
        final String id="1".repeat(32),receipt="2".repeat(64);
        final Map<String,Object> observation=new LinkedHashMap<>(),ax=new LinkedHashMap<>(),metadata=new LinkedHashMap<>(),
                artifact=new LinkedHashMap<>(),proof=new LinkedHashMap<>(),previous=new LinkedHashMap<>();
        byte[] raw;
        F(){
            Map<String,Object> data=new LinkedHashMap<>();data.put("fixture_scope","HOST descriptor grammar only");
            raw=ObservationCaptureEvidence.canonicalBytes(data);String sha=ObservationCaptureEvidence.hash(raw);
            observation.put("observation_id",id);observation.put("capture_kind","native_ax");observation.put("captured_elapsed_ms",10L);
            proof.put("complete_census_sha256",sha);proof.put("original_observation_id",id);proof.put("original_receipt_sha256",receipt);
            proof.put("receipt_persisted_elapsed_ms",20L);proof.put("complete_census_endpoint_elapsed_ms",30L);
            proof.put("completed_watermark",new LinkedHashMap<String,Object>());ax.put("publication_recheck",proof);
            artifact.put("schema","hepta.native-ax-publication-census-file.v1");artifact.put("file",id+"-native-ax-publication-census.json");
            artifact.put("bytes",raw.length);artifact.put("source_complete_census_sha256",sha);artifact.put("readback_sha256",sha);
            artifact.put("canonical_original_census",true);artifact.put("create_only",true);artifact.put("original_ab_receipt_rewritten",false);
            artifact.put("capture_clock_refreshed",false);artifact.put("grants_action_authority",false);artifact.put("business_completion_verified",false);
            metadata.put("publication_census_artifact",artifact);metadata.put("publication_full_graph_recheck_count",1);
            metadata.put("publication_full_graph_recheck_reason","late_typed_content");metadata.put("publication_window_matched",true);
            metadata.put("events_after_complete_census_admitted",false);metadata.put("publication_event_watermark",new LinkedHashMap<String,Object>());
            metadata.put("receipt_persisted_and_hashed_elapsed_ms",20L);metadata.put("event_fence_complete_census_endpoint_elapsed_ms",30L);
            metadata.put("publication_check_started_elapsed_ms",40L);metadata.put("publication_check_completed_elapsed_ms",45L);
            metadata.put("capture_requested_elapsed_ms",10L);metadata.put("published_elapsed_ms",50L);metadata.put("capture_age_at_publication_ms",40L);
            previous.put("captured_elapsed_ms",10L);previous.put("receipt_persisted_and_hashed_elapsed_ms",20L);previous.put("receipt_sha256",receipt);
            metadata.put("publication_original_pair",previous);
        }
    }
    static void test(String name,boolean accept,Mutation mutation)throws Exception{
        F f=new F();mutation.run(f);boolean rejected=false;
        try{NativeFrameReplay.publicationArtifact(f.observation,f.ax,f.metadata,f.raw);}
        catch(IllegalArgumentException expected){rejected=true;}
        need(rejected!=accept,"closed original descriptor case: "+name);cases++;
    }
    public static void main(String[] args)throws Exception{
        need(args.length==1,"exact current SDK path");
        for(Class<?> type:Arrays.asList(ObservationCaptureEvidence.class,NativeAxPublicationCensus.class,NativeAppEvidence.class))
            need(Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(Paths.get(args[0]).toRealPath()),"real119 SDK CodeSource");
        test("canonical descriptor",true,f->{});
        test("unknown extra",false,f->f.artifact.put("extra",false));
        test("missing descriptor",false,f->f.metadata.remove("publication_census_artifact"));
        test("wrong file",false,f->f.artifact.put("file","foreign-native-ax-publication-census.json"));
        test("wrong size",false,f->f.artifact.put("bytes",f.raw.length+1));
        test("wrong hash",false,f->f.artifact.put("readback_sha256","3".repeat(64)));
        test("noncanonical bytes",false,f->f.raw=(new String(f.raw,StandardCharsets.UTF_8)+"\n").getBytes(StandardCharsets.UTF_8));
        test("false authority",false,f->f.artifact.put("grants_action_authority",true));
        test("refreshed capture",false,f->f.artifact.put("capture_clock_refreshed",true));
        test("second recheck",false,f->f.metadata.put("publication_full_graph_recheck_count",2));
        test("historical C",false,f->f.observation.put("capture_kind","native_ax_form_history"));
        test("window mismatch",false,f->f.metadata.put("publication_window_matched",false));
        test("event mismatch",false,f->{Map<String,Object> v=new LinkedHashMap<>();v.put("changed",1);f.metadata.put("publication_event_watermark",v);});
        test("clock mismatch",false,f->f.metadata.put("capture_age_at_publication_ms",0));
        test("A/B rewritten",false,f->f.previous.put("receipt_sha256","3".repeat(64)));
        need(cases==15,"all finite descriptor cases executed");
        System.out.println(new JSONObject().put("schema","hepta.actual119.original-C-descriptor.host-tests.v1")
                .put("passed",true).put("cases",cases).put("positive",1).put("rejections",14)
                .put("actual_sdk_canonical_encoding",true).put("whole_AX_receipt_test",false)
                .put("phone_operations",0).put("business_qualified",false).toString());
    }
}
