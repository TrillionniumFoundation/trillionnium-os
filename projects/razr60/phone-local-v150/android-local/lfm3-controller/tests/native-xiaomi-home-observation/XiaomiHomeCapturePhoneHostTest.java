package org.trillionnium.hepta.local;

import android.graphics.Rect;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** Complete production pixel consumer, using bytes actually persisted by the
 * Service-body observer test. Android Rect/frame values remain explicit host
 * ports; this test grants neither profile authority nor a device qualification. */
public final class XiaomiHomeCapturePhoneHostTest {
    private static int checks;
    private static final List<String> names=new ArrayList<String>();
    interface Body {void run()throws Exception;}
    private static void need(boolean okay,String why){checks++;if(!okay)throw new AssertionError(why);}
    private static void run(String name,Body body)throws Exception{body.run();names.add(name);System.out.println("PASS "+name);}
    private static void equal(Object a,Object b,String why){need(Arrays.equals(ObservationCaptureEvidence.canonicalBytes(a),ObservationCaptureEvidence.canonicalBytes(b)),why);}
    private static String sha(byte[] bytes)throws Exception{
        StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();
    }
    private static Map<String,Object> evidence(JSONObject row){
        Map<String,Object> e=row.getJSONObject("capture_evidence").toMap();
        // The transport loses Integer/Long distinctions. Restore only the long
        // supplied by the real producer; do not change its observed value.
        e.put("capture_requested_elapsed_ms",Long.valueOf(((Number)e.get("capture_requested_elapsed_ms")).longValue()));return e;
    }
    private static Map<String,Object> census(JSONObject raw){
        Map<String,Object> out=raw.toMap();List<Map<String,Object>> nodes=new ArrayList<Map<String,Object>>();
        JSONArray rows=raw.getJSONArray("nodes");
        for(int i=0;i<rows.length();i++){
            Map<String,Object> wire=rows.getJSONObject(i).toMap(),node=new TreeMap<String,Object>(wire);
            // The pinned host JSONObject(Map) omits null entries. Only these
            // three fields are nullable in the unchanged production Node.
            // Never fill missing required fields or replace a present value.
            for(String key:Arrays.asList("label","ref_signature_sha256","input_sha256"))if(!node.containsKey(key))node.put(key,null);
            new NativeActionSnapshotCheck.Node(node);
            equal(new JSONObject(node).toMap(),wire,"same host serializer wire round-trip for nullable fields");nodes.add(node);
        }
        out.put("nodes",nodes);return out;
    }
    private static JSONObject artifact(JSONObject row)throws Exception{
        byte[] bytes=Base64.getDecoder().decode(row.getString("home_history_base64"));
        need(bytes.length==row.getInt("home_history_bytes"),"actual complete artifact length");
        String digest=sha(bytes);need(digest.equals(row.getString("home_history_sha256")),"actual complete artifact SHA");
        JSONObject actual=new JSONObject(new String(bytes,StandardCharsets.UTF_8));equal(actual.toMap(),row.getJSONObject("home_history").toMap(),"full recorded artifact equals its original bytes");
        need("hepta.xiaomi-home-capture-history.v1".equals(actual.getString("schema")),"exact Xiaomi full-history schema");
        Map<String,Object> binding=Collections.<String,Object>singletonMap("observation_id",actual.getString("observation_id"));
        for(String part:Arrays.asList("pre_encoding","post_encoding")){
            Map<String,Object> proof=NativeXiaomiSearchInputObservation.compareHomeAxCensuses(
                    census(actual.getJSONObject("first_census")),census(actual.getJSONObject(part.equals("pre_encoding")?"second_census":"post_encoding_census")),
                    binding,row.getString("installed_set_sha256"));
            equal(new JSONObject(proof).toMap(),actual.getJSONObject(part).toMap(),"complete original A/B/C recomputation through same wire serializer: "+part);
            JSONObject summary=row.getJSONObject("capture_evidence").getJSONObject(part.equals("pre_encoding")?"home_pair_comparison":"post_encoding_home_pair_comparison");
            JSONObject ref=summary.getJSONObject("complete_comparison_artifact");
            need(ref.getInt("bytes")==bytes.length&&ref.getString("sha256").equals(digest)&&ref.getString("part").equals(part),"original byte-bound proof reference: "+part);
            need(ref.getString("file").equals(actual.getString("observation_id")+"-home-history.json"),"same actual observation artifact name");
            equal(new JSONObject(NativeXiaomiSearchInputObservation.homeCaptureSummary(proof,ref.getString("file"),bytes.length,digest,part)).toMap(),summary.toMap(),"production compact summary recomputed from complete bytes: "+part);
        }
        return actual;
    }
    private static PhoneObservation current(Map<String,Object> e,JSONObject artifact)throws Exception{
        long at=((Number)e.get("capture_requested_elapsed_ms")).longValue();String digest=artifact.getString("png_sha256");
        return new PhoneObservation(artifact.getString("observation_id"),"com.xiaomi.shop",at,1224,2992,0,96,
                new Rect(0,0,1224,2992),new File("host-only-not-created.png"),digest,digest,
                new ObservationState(digest,ImeVisibility.HIDDEN),
                ObservedWindowMetadata.observed(new int[]{0,0,1224,2992},"android.widget.FrameLayout",1,0,new int[]{0,0,1224,2992},"com.xiaomi.shop"),
                false,Collections.<PhoneObservation.Node>emptyList(),null,null,Collections.<String>emptyList(),null,null,null,e);
    }
    private static void refused(Map<String,Object> e,JSONObject artifact,String why)throws Exception{
        boolean rejected=false;try{current(e,artifact);}catch(IllegalArgumentException expected){rejected=true;need(why.equals(expected.getMessage()),"original constructor reason: "+expected.getMessage());}need(rejected,"actual constructor refusal");
    }
    private static void badArtifact(JSONObject row)throws Exception{
        boolean rejected=false;try{artifact(row);}catch(AssertionError|IllegalArgumentException expected){rejected=true;}need(rejected,"changed full artifact/summary refused");
    }
    public static void main(String[] args)throws Exception{
        JSONObject source=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        Map<String,JSONObject> rows=new LinkedHashMap<String,JSONObject>();JSONArray records=source.getJSONArray("records");
        for(int i=0;i<records.length();i++){JSONObject row=records.getJSONObject(i);String name=row.getString("scenario");if(Arrays.asList("rotating_home","changes_only_at_C","late_owned_content","physical_display").contains(name))rows.put(name,row);}
        need(rows.size()==4,"all actual published Service cases");
        for(Map.Entry<String,JSONObject> entry:rows.entrySet())run(entry.getKey()+"_complete_bytes_and_actual_pixel_consumer",()->{
            JSONObject row=entry.getValue(),a=artifact(row);PhoneObservation actual=current(evidence(row),a);
            JSONObject journal=actual.toEvidenceJson(),capture=journal.getJSONObject("capture");
            need(capture.toString().getBytes(StandardCharsets.UTF_8).length<=8192,"original 8192-byte UTF8 cap");
            need(actual.capturedElapsedMillis==row.getLong("captured_elapsed_ms")&&journal.getLong("captured_elapsed_ms")==row.getLong("capture_requested_elapsed_ms"),"original screenshot capture time");
            need(ObservationCaptureEvidence.PIXELS.equals(actual.captureKind)&&actual.capture==null,"visual HOME stays original pixel kind");
            need("post_encoding_xiaomi_home_pair_history".equals(capture.getString("mode")),"exact new publication mode preserved");
            equal(capture.getJSONArray("allowed_native_purposes").toList(),NativeXiaomiSearchInputObservation.HOME_PURPOSES,"original search entry and icon purpose list");
            need(!capture.has("allowed_native_purpose"),"no Ctrip singleton purpose substituted");
            need(!capture.getBoolean("grants_action_authority")&&!capture.getBoolean("publication_refreshes_capture_age")&&!capture.getBoolean("business_completion_verified"),"no age replacement or action/business authority");
            need(actual.screenshotSha256.equals(a.getString("png_sha256")),"same screenshot hash");
            need(!actual.toJson().has("capture"),"diagnostics do not enter semantic action data");
        });
        final JSONObject first=rows.get("rotating_home"),a=artifact(first);
        run("full_inline_role_facts_still_exceed_original_cap",()->{Map<String,Object> e=evidence(first);e.put("home_pair_comparison",a.getJSONObject("pre_encoding").toMap());need(new JSONObject(e).toString().getBytes(StandardCharsets.UTF_8).length>8192,"actual full proof overflows original cap");refused(e,a,"capture evidence exceeds fixed byte bound");});
        run("UTF8_overflow_still_refused",()->{Map<String,Object> e=evidence(first);StringBuilder extra=new StringBuilder();for(int i=0;i<3000;i++)extra.append('中');e.put("host_only_extra",extra.toString());refused(e,a,"capture evidence exceeds fixed byte bound");});
        run("age_and_authority_replacement_still_refused",()->{
            for(String key:Arrays.asList("grants_action_authority","publication_refreshes_capture_age","business_completion_verified")){Map<String,Object> e=evidence(first);e.put(key,true);refused(e,a,"capture evidence cannot replace observation age or grant authority");}
            Map<String,Object> e=evidence(first);e.put("capture_requested_elapsed_ms",Integer.valueOf(((Number)e.get("capture_requested_elapsed_ms")).intValue()));refused(e,a,"capture evidence cannot replace observation age or grant authority");
        });
        run("full_artifact_reference_frozen_by_actual_constructor",()->{
            Map<String,Object> e=evidence(first);PhoneObservation actual=current(e,a);String before=actual.toEvidenceJson().toString();e.put("home_pair_comparison",Collections.singletonMap("changed","invalid"));need(before.equals(actual.toEvidenceJson().toString()),"caller cannot mutate frozen capture");actual.toEvidenceJson().getJSONObject("capture").put("home_pair_comparison","invalid");need(before.equals(actual.toEvidenceJson().toString()),"returned JSON cannot mutate capture");
        });
        run("changed_original_artifact_bytes_refused",()->{JSONObject row=new JSONObject(first.toString());byte[] bytes=Base64.getDecoder().decode(row.getString("home_history_base64"));bytes[bytes.length/2]^=1;row.put("home_history_base64",Base64.getEncoder().encodeToString(bytes));badArtifact(row);});
        run("changed_compact_reference_refused",()->{JSONObject row=new JSONObject(first.toString());row.getJSONObject("capture_evidence").getJSONObject("post_encoding_home_pair_comparison").getJSONObject("complete_comparison_artifact").put("bytes",row.getInt("home_history_bytes")+1);badArtifact(row);});
        run("changed_inline_full_census_refused",()->{JSONObject row=new JSONObject(first.toString());row.getJSONObject("home_history").getJSONObject("post_encoding_census").put("complete",false);badArtifact(row);});
        run("missing_required_node_field_never_restored",()->{JSONObject raw=new JSONObject(a.getJSONObject("first_census").toString());raw.getJSONArray("nodes").getJSONObject(0).remove("action_click");boolean rejected=false;try{census(raw);}catch(IllegalArgumentException expected){rejected=true;}need(rejected,"only declared nullable omissions may round-trip");});
        run("historical_pixels_cannot_be_relabelled_native_AX",()->{
            byte[] raw=Base64.getDecoder().decode(first.getString("home_history_base64"));boolean rejected=false;
            try{ObservationCaptureEvidence.fromSealedNativeAx(a.toMap(),raw,sha(raw));}catch(IllegalArgumentException expected){rejected=true;}need(rejected,"original sealed AX schema required");
        });
        run("original_text_and_visual_mode_admission_unchanged",()->{
            need(ObservationCaptureEvidence.nativeTextMode(true,false,false),"ordinary native text remains text");need(!ObservationCaptureEvidence.nativeTextMode(true,true,true),"visual StageA remains pixels");need(!ObservationCaptureEvidence.nativeTextMode(false,false,false),"unsupported goal is not native text");boolean rejected=false;try{ObservationCaptureEvidence.nativeTextMode(true,true,false);}catch(IllegalArgumentException expected){rejected=true;}need(rejected,"actual runtime/image adapter mismatch still refused");
        });
        JSONObject report=new JSONObject().put("schema","hepta.xiaomi-home-actual-phone-consumer-host.v1").put("all_pass",true).put("cases",names.size()).put("assertions",checks).put("case_names",names)
                .put("actual_PhoneObservation_full_class",true).put("actual_ObservationCaptureEvidence_full_class",true).put("complete_original_artifact_bytes_recomputed",true)
                .put("android_Rect_and_frame_values_synthetic",true).put("phone_operations",0).put("phone_qualified",false).put("business_completion_verified",false);
        Files.write(Paths.get(args[1]),report.toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
}
