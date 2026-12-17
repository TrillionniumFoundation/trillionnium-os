package org.trillionnium.hepta.local;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.zip.CRC32;

/** Complete census of the very graph published with original pixels.
 * This is read-only historical evidence, not a native_ax capture, a fresh tree,
 * a simultaneous screenshot claim, a NodeRef, or an action/completion permit. */
final class PixelNativeCensusEvidence {
    // Complete pure members copied byte-for-byte from NativeAppEvidence; the host gate
    // checks all three full bodies against that source before any compilation.
    static String fingerprint(Object value){StringBuilder out=new StringBuilder();canonical(out,value,0);return hash(out.toString());}
    private static void canonical(StringBuilder out,Object value,int depth){
        need(depth<=16,"evidence nesting budget");
        if(value==null){out.append('n');return;}
        if(value instanceof String){String s=(String)value;out.append('s').append(s.getBytes(StandardCharsets.UTF_8).length).append(':').append(s);return;}
        if(value instanceof Boolean){out.append(Boolean.TRUE.equals(value)?'t':'f');return;}
        if(value instanceof Byte||value instanceof Short||value instanceof Integer||value instanceof Long){out.append('i').append(value).append(';');return;}
        if(value instanceof Map<?,?>){TreeMap<String,Object> sorted=new TreeMap<String,Object>();for(Map.Entry<?,?> e:((Map<?,?>)value).entrySet()){
            need(e.getKey() instanceof String,"evidence map key");sorted.put((String)e.getKey(),e.getValue());}
            out.append('{');for(Map.Entry<String,Object> e:sorted.entrySet()){canonical(out,e.getKey(),depth+1);canonical(out,e.getValue(),depth+1);}out.append('}');return;}
        if(value instanceof Iterable<?>){out.append('[');for(Object x:(Iterable<?>)value)canonical(out,x,depth+1);out.append(']');return;}
        throw new IllegalArgumentException("native evidence scalar type: "+Objects.toString(value.getClass()));
    }
    static String hash(String value){
        try{byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));StringBuilder out=new StringBuilder(64);
            char[] h="0123456789abcdef".toCharArray();for(byte b:bytes)out.append(h[(b>>>4)&15]).append(h[b&15]);return out.toString();
        }catch(NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    static final int MAX_PNG_BYTES=16*1024*1024;
    private static final String SCHEMA="hepta.pixels-native-census.v1";
    private static final Set<String> CENSUS_KEYS=keys("identity complete truncated read_started_elapsed_ms read_completed_elapsed_ms census_captured_elapsed_ms ime_visibility visited retained pending child_slots_omitted node_budget_omissions text_budget_omissions reported_windows window profile_window profile_owner nodes");
    private static final Set<String> FRAME_KEYS=keys("observation_id package owner_sha256 background_generation app_tree_sha256 observation_state_sha256 display_id window_id rotation width height left top right bottom captured_elapsed_ms profile_window screen_sha256");
    private static final String[] CLOCK_KEYS={"sample_graph_started_elapsed_ms","sample_graph_completed_elapsed_ms",
        "capture_requested_elapsed_ms","screenshot_callback_elapsed_ms","pair_graph_started_elapsed_ms",
        "pair_graph_completed_elapsed_ms","pair_sealed_elapsed_ms","png_encode_started_elapsed_ms",
        "png_encode_completed_elapsed_ms","png_persisted_and_hashed_elapsed_ms",
        "publication_check_started_elapsed_ms","publication_check_completed_elapsed_ms"};
    static final String CALENDAR_POST_PERSISTENCE_MODE="post_encoding_calendar_pair_history";
    private static final String LEGACY_MODE="pre_encoding_paired_history";
    static final String FILLED_QUERY_READ_MODE="post_encoding_filled_query_readonly_history";
    private static final String[] CALENDAR_CLOCK_KEYS={"sample_graph_started_elapsed_ms","sample_graph_completed_elapsed_ms",
        "capture_requested_elapsed_ms","screenshot_callback_elapsed_ms","png_encode_started_elapsed_ms",
        "png_encode_completed_elapsed_ms","png_persisted_and_hashed_elapsed_ms","publication_check_started_elapsed_ms",
        "pair_graph_started_elapsed_ms","pair_graph_completed_elapsed_ms","pair_sealed_elapsed_ms",
        "publication_check_completed_elapsed_ms"};
    private final String captureMode;
    final String receiptSha256;
    final int receiptBytes;
    private final byte[] raw;
    private final Map<String,Object> receipt,binding,clocks;
    private final NativeActionSnapshotCheck.Snapshot snapshot;
    private final boolean persisted;

    /** Obtained by one full bounded read of the original PNG, not a caller-supplied hash. */
    static final class Png {
        final String sha256;final int bytes,width,height;
        private Png(String sha256,int bytes,int width,int height){this.sha256=sha256;this.bytes=bytes;this.width=width;this.height=height;}
    }
    static Png readPng(InputStream stream,int expectedWidth,int expectedHeight)throws IOException{
        need(stream!=null&&expectedWidth>0&&expectedHeight>0,"actual original PNG input/dimensions");
        final MessageDigest digest;
        try{digest=MessageDigest.getInstance("SHA-256");}
        catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
        byte[] header=new byte[33],tail=new byte[12],buffer=new byte[16384];int count=0,got;
        while((got=stream.read(buffer))!=-1){
            if(got==0)throw new IOException("PNG read made no progress");
            if(got>MAX_PNG_BYTES-count)throw new IOException("original PNG exceeds fixed byte bound");
            digest.update(buffer,0,got);
            for(int i=0;i<got;i++){if(count<33)header[count]=buffer[i];tail[count%12]=buffer[i];count++;}
        }
        need(count>=45,"complete original PNG header/end");
        byte[] signature={(byte)137,80,78,71,13,10,26,10};
        for(int i=0;i<8;i++)need(header[i]==signature[i],"original PNG signature");
        need(u32(header,8)==13&&header[12]=='I'&&header[13]=='H'&&header[14]=='D'&&header[15]=='R',"original PNG IHDR");
        long width=u32(header,16),height=u32(header,20);
        need(width==expectedWidth&&height==expectedHeight,"original PNG dimensions differ from published graph");
        CRC32 crc=new CRC32();crc.update(header,12,17);need(crc.getValue()==u32(header,29),"original PNG IHDR checksum");
        byte[] end={0,0,0,0,73,69,78,68,(byte)174,66,96,(byte)130};
        for(int i=0;i<12;i++)need(tail[(count+i)%12]==end[i],"original PNG terminal chunk");
        return new Png(hex(digest.digest()),count,expectedWidth,expectedHeight);
    }

    static PixelNativeCensusEvidence fromCapturedGraph(Map<String,Object> input,String observationId,long capturedAt,
            String installedSetSha256,Png png,Map<String,Object> timeline){
        return new PixelNativeCensusEvidence(input,observationId,capturedAt,installedSetSha256,png,timeline);
    }
    /** Read-only evidence of the actual new complete calendar graph after PNG persistence.
     * Only the Service private same-read product chooses this factory; no input authority is created. */
    static PixelNativeCensusEvidence fromCalendarPostPersistencePair(Map<String,Object> input,String observationId,long capturedAt,
            String installedSetSha256,Png png,Map<String,Object> timeline,Map<String,Object> postPersistenceCensus){
        need(postPersistenceCensus!=null,"actual complete post-persistence calendar census required");
        return new PixelNativeCensusEvidence(input,observationId,capturedAt,installedSetSha256,png,timeline,postPersistenceCensus);
    }
    private PixelNativeCensusEvidence(Map<String,Object> input,String id,long capturedAt,String installed,Png png,Map<String,Object> timeline){
        this(input,id,capturedAt,installed,png,timeline,null);
    }
    private PixelNativeCensusEvidence(Map<String,Object> input,String id,long capturedAt,String installed,Png png,
            Map<String,Object> timeline,Map<String,Object> postPersistenceCensus){
        captureMode=postPersistenceCensus==null?LEGACY_MODE:CALENDAR_POST_PERSISTENCE_MODE;
        Map<String,Object> census=ObservationCaptureEvidence.freezeMap(input);
        need(census.keySet().equals(CENSUS_KEYS),"exact complete census fields");
        need(Boolean.TRUE.equals(census.get("complete"))&&Boolean.FALSE.equals(census.get("truncated"))
            &&"hidden".equals(census.get("ime_visibility")),"complete untruncated census with known IME");
        Map<String,Object> identity=map(census,"identity"),window=map(census,"window"),owner=map(census,"profile_owner");
        need(id!=null&&id.matches("[0-9a-f]{32}")&&sha(installed)&&png!=null,"original observation/installed set/PNG");
        need(png.width==number(identity,"width")&&png.height==number(identity,"height"),"same original PNG/census dimensions");
        need(number(identity,"display_id")>1&&owner.keySet().equals(NativeActionSnapshotCheck.PROFILE_IDENTITY),"actual managed profile census");
        need(census.get("profile_window") instanceof Map,"actual profile window witness");
        for(String key:new String[]{"package","window_id","display_id","rotation","left","top","right","bottom","width","height"})
            need(Objects.equals(window.get(key),identity.get(key)),"same full census window "+key);
        need(window.get("metadata") instanceof String&&!((String)window.get("metadata")).isEmpty(),"actual window metadata");
        Map<String,Object> windows=map(census,"reported_windows");
        need(number(windows,"display_id")==number(identity,"display_id")
            &&number(windows,"target_window_id")==number(identity,"window_id"),"same reported display/window");
        need(windows.get("windows") instanceof List&&!((List<?>)windows.get("windows")).isEmpty(),"complete reported windows");
        Map<String,Object> env=new TreeMap<String,Object>();
        env.put("task_id",identity.get("task_id"));env.put("owner_sha256",identity.get("owner_sha256"));
        env.put("target_sha256",identity.get("execution_target_sha256"));env.put("authorization_sha256",identity.get("task_authorization_sha256"));
        env.put("selection_sha256",identity.get("actual_selection_sha256"));env.put("installed_set_sha256",installed);
        env.put("goal_sha256",identity.get("native_goal_sha256"));env.put("background_generation",identity.get("background_generation"));
        env.put("origin_observation_id",id);env.putAll(owner);
        for(String key:new String[]{"package","display_id","window_id","rotation","width","height"})env.put(key,identity.get(key));
        env.put("root_bounds",Arrays.asList(integer(identity,"left"),integer(identity,"top"),integer(identity,"right"),integer(identity,"bottom")));
        env.put("window_metadata_sha256",ObservationCaptureEvidence.hash(((String)window.get("metadata")).getBytes(StandardCharsets.UTF_8)));
        env.put("reported_windows_sha256",fingerprint(windows));env.put("reported_windows_complete",true);
        env.put("ime_visibility","hidden");env.put("captured_elapsed_ms",Long.valueOf(number(census,"census_captured_elapsed_ms")));
        env.put("full_native_complete",true);env.put("visited",integer(census,"visited"));env.put("pending",integer(census,"pending"));
        env.put("node_omissions",integer(census,"node_budget_omissions"));env.put("text_omissions",integer(census,"text_budget_omissions"));
        env.put("child_omissions",integer(census,"child_slots_omitted"));
        need(census.get("nodes") instanceof List,"complete original node list");
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();
        int retained=0;
        for(Object value:(List<?>)census.get("nodes")){
            need(value instanceof Map,"actual complete node");
            Map<String,Object> row=stringMap((Map<?,?>)value);
            nodes.add(new NativeActionSnapshotCheck.Node(row));
            if(row.get("ref_signature_sha256")!=null)retained++;
        }
        snapshot=new NativeActionSnapshotCheck.Snapshot(env,nodes);
        need(retained==number(census,"retained"),"full census retained projection count");
        clocks=ObservationCaptureEvidence.freezeMap(timeline);
        Set<String> required=new TreeSet<String>(Arrays.asList(CLOCK_KEYS));
        required.addAll(Arrays.asList("request_started_elapsed_ms","request_deadline_elapsed_ms","proof_copied_elapsed_ms"));
        need(clocks.keySet().equals(required),"exact original clock domain");
        long previous=number(clocks,"request_started_elapsed_ms");need(previous>=0,"original elapsed clock");
        for(String key:postPersistenceCensus==null?CLOCK_KEYS:CALENDAR_CLOCK_KEYS){
            long at=number(clocks,key);need(at>=previous,"original capture timeline "+key);previous=at;
        }
        long copied=number(clocks,"proof_copied_elapsed_ms"),deadline=number(clocks,"request_deadline_elapsed_ms");
        need(copied>=previous&&copied<deadline,"proof within original request deadline");
        need(number(clocks,"sample_graph_started_elapsed_ms")==number(census,"read_started_elapsed_ms")
            &&number(clocks,"sample_graph_completed_elapsed_ms")==number(census,"read_completed_elapsed_ms")
            &&number(census,"census_captured_elapsed_ms")>=number(census,"read_started_elapsed_ms")
            &&number(census,"census_captured_elapsed_ms")<=number(census,"read_completed_elapsed_ms")
            &&number(clocks,"capture_requested_elapsed_ms")==capturedAt,"original graph and capture clocks");
        Map<String,Object> bound=new TreeMap<String,Object>(identity);
        bound.put("observation_id",id);bound.put("captured_elapsed_ms",Long.valueOf(capturedAt));
        bound.put("profile_window",census.get("profile_window"));bound.put("screen_sha256",png.sha256);
        need(sha((String)identity.get("app_tree_sha256"))&&sha((String)identity.get("observation_state_sha256")),"actual graph hashes");
        binding=ObservationCaptureEvidence.freezeMap(bound);
        Map<String,Object> value=new TreeMap<String,Object>();
        value.put("schema",SCHEMA);value.put("capture_kind",ObservationCaptureEvidence.PIXELS);
        value.put("binding",binding);value.put("png_file",id+".png");value.put("png_sha256",png.sha256);value.put("png_bytes",png.bytes);
        value.put("png_width",png.width);value.put("png_height",png.height);
        value.put("installed_set_sha256",installed);value.put("snapshot_sha256",snapshot.sha);
        value.put("census",census);value.put("capture_stages",clocks);
        if(postPersistenceCensus!=null){
            Map<String,Object> actual=ObservationCaptureEvidence.freezeMap(postPersistenceCensus);
            need(actual.keySet().equals(CENSUS_KEYS)&&Boolean.TRUE.equals(actual.get("complete"))
                &&Boolean.FALSE.equals(actual.get("truncated"))&&"hidden".equals(actual.get("ime_visibility")),
                "actual complete post-persistence census fields");
            // These are the existing Service nativeAxEqual full-value fields, including every node/ref.
            for(String key:new String[]{"identity","nodes","reported_windows","window","profile_owner"})
                need(Objects.equals(census.get(key),actual.get(key)),"post-persistence complete calendar census changed: "+key);
            for(String key:new String[]{"visited","retained","pending","child_slots_omitted","node_budget_omissions","text_budget_omissions"})
                need(Objects.equals(census.get(key),actual.get(key)),"post-persistence complete census counter changed: "+key);
            need(actual.get("profile_window") instanceof Map,"actual new profile-window witness");
            long began=number(actual,"read_started_elapsed_ms"),ended=number(actual,"read_completed_elapsed_ms");
            need(began>=number(clocks,"pair_graph_started_elapsed_ms")&&began>=number(clocks,"png_persisted_and_hashed_elapsed_ms")
                &&ended>=began&&ended<=number(clocks,"pair_graph_completed_elapsed_ms")
                &&number(actual,"census_captured_elapsed_ms")>=began&&number(actual,"census_captured_elapsed_ms")<=ended
                &&number(clocks,"publication_check_started_elapsed_ms")==number(clocks,"pair_graph_started_elapsed_ms"),
                "same actual post-persistence calendar read clocks");
            value.put("capture_order",captureMode);value.put("post_persistence_pair_census",actual);
            value.put("post_persistence_pair_census_sha256",fingerprint(actual));
        }
        value.put("complete_original_graph",true);value.put("retained_subset_used_as_full_census",false);
        value.put("same_instant_pixels_and_ax_claimed",false);value.put("current_tree_claimed",false);
        value.put("publication_refreshes_capture_age",false);value.put("grants_action_authority",false);
        value.put("business_completion_verified",false);value.put("navigation_route_bound",false);
        receipt=ObservationCaptureEvidence.freezeMap(value);raw=ObservationCaptureEvidence.canonicalBytes(receipt);
        receiptBytes=raw.length;receiptSha256=ObservationCaptureEvidence.hash(raw);persisted=false;
    }
    /** A/B/C are actual complete reads in one ordinary filled-query request.
     * This new mode records classified history; the legacy equal and calendar
     * factories keep their existing order and predicates unchanged. */
    static PixelNativeCensusEvidence fromFilledQueryReadHistory(Map<String,Object> input,String observationId,long capturedAt,
            String installedSetSha256,Png png,Map<String,Object> timeline,Map<String,Object> pairedCensus,
            Map<String,Object> publicationCensus,String literal,String goalSha,Map<String,Object> readScope){
        PixelNativeCensusEvidence original=fromCapturedGraph(input,observationId,capturedAt,installedSetSha256,png,timeline);
        return new PixelNativeCensusEvidence(original,pairedCensus,publicationCensus,literal,goalSha,readScope);
    }
    private PixelNativeCensusEvidence(PixelNativeCensusEvidence original,Map<String,Object> paired,
            Map<String,Object> publication,String literal,String goalSha,Map<String,Object> readScope){
        need(!original.persisted&&LEGACY_MODE.equals(original.captureMode),"one original pre-encoding filled-query pair");
        captureMode=FILLED_QUERY_READ_MODE;binding=original.binding;clocks=original.clocks;snapshot=original.snapshot;
        need(sha(goalSha)&&goalSha.equals(snapshot.env.get("goal_sha256")),"same complete filled-query goal");
        Map<String,Object> first=map(original.receipt,"census"),second=ObservationCaptureEvidence.freezeMap(paired),
                third=ObservationCaptureEvidence.freezeMap(publication);
        requireFilledReadInterval(second,number(clocks,"pair_graph_started_elapsed_ms"),number(clocks,"pair_graph_completed_elapsed_ms"));
        requireFilledReadInterval(third,number(clocks,"publication_check_started_elapsed_ms"),number(clocks,"publication_check_completed_elapsed_ms"));
        need(number(third,"read_started_elapsed_ms")>=number(clocks,"png_persisted_and_hashed_elapsed_ms"),
                "filled-query C must be a new complete post-persistence read");
        Map<String,Object> sourceBinding=new TreeMap<String,Object>(binding);
        sourceBinding.put("profile_action_identity",first.get("profile_owner"));
        String installed=(String)original.receipt.get("installed_set_sha256");
        Map<String,Object> ab=NativeXiaomiSearchInputObservation.compareFilledQueryReadOnlyCensuses(
                first,second,sourceBinding,installed,literal,goalSha);
        Map<String,Object> ac=NativeXiaomiSearchInputObservation.compareFilledQueryReadOnlyCensuses(
                first,third,sourceBinding,installed,literal,goalSha);
        Map<String,Object> scope=ObservationCaptureEvidence.freezeMap(readScope);
        need(scope.keySet().equals(keys("request_id capture_events pair_completed_events post_encoding_completed_events"))
                &&scope.get("request_id") instanceof String&&((String)scope.get("request_id")).matches("[0-9a-f]{32}"),
                "same original filled-query read scope");
        requireFilledContentMarks(scope.get("capture_events"),scope.get("pair_completed_events"));
        requireFilledContentMarks(scope.get("pair_completed_events"),scope.get("post_encoding_completed_events"));
        Map<String,Object> history=new TreeMap<String,Object>();
        history.put("schema","hepta.xiaomi-filled-query-pixel-read-history.v1");history.put("purpose","observe_filled_product_query");
        history.put("query_literal",literal);history.put("goal_sha256",goalSha);history.put("read_scope",scope);
        history.put("paired_census",second);history.put("publication_census",third);
        history.put("paired_comparison",ab);history.put("publication_comparison",ac);
        history.put("read_only",true);history.put("grants_action_authority",false);history.put("grants_publication",false);
        history.put("business_completion_verified",false);history.put("published_pair_is_current_tree_claimed",false);
        Map<String,Object> value=new TreeMap<String,Object>(original.receipt);
        value.put("capture_order",captureMode);value.put("filled_query_readonly_history",history);
        receipt=ObservationCaptureEvidence.freezeMap(value);raw=ObservationCaptureEvidence.canonicalBytes(receipt);
        need(raw.length<=ObservationCaptureEvidence.MAX_RECEIPT_BYTES,"complete filled-query receipt byte bound");
        receiptBytes=raw.length;receiptSha256=ObservationCaptureEvidence.hash(raw);persisted=false;
    }
    private static void requireFilledReadInterval(Map<String,Object> census,long started,long completed){
        need(census.keySet().equals(CENSUS_KEYS)&&Boolean.TRUE.equals(census.get("complete"))
                &&Boolean.FALSE.equals(census.get("truncated"))&&"hidden".equals(census.get("ime_visibility")),
                "exact complete filled-query census fields");
        need(census.get("nodes") instanceof List&&number(census,"visited")==((List<?>)census.get("nodes")).size()
                &&number(census,"pending")==0&&number(census,"child_slots_omitted")==0
                &&number(census,"node_budget_omissions")==0&&number(census,"text_budget_omissions")==0,
                "all filled-query census nodes and child slots required");
        int retained=0;for(Object value:(List<?>)census.get("nodes")){
            need(value instanceof Map,"actual filled-query node value");
            if(((Map<?,?>)value).get("ref_signature_sha256")!=null)retained++;
        }
        need(retained==number(census,"retained"),"complete filled-query retained reference count");
        long a=number(census,"read_started_elapsed_ms"),b=number(census,"read_completed_elapsed_ms"),at=number(census,"census_captured_elapsed_ms");
        need(started>=0&&a>=started&&b>=a&&b<=completed&&at>=a&&at<=b,"actual complete filled-query read interval");
    }
    private static void requireFilledContentMarks(Object before,Object after){
        need(before instanceof List&&after instanceof List&&((List<?>)before).size()==4&&((List<?>)after).size()==4,
                "full original event watermarks");
        List<?> a=(List<?>)before,b=(List<?>)after;long[] x=new long[4],y=new long[4];
        for(int i=0;i<4;i++){
            need((a.get(i) instanceof Long||a.get(i) instanceof Integer)&&(b.get(i) instanceof Long||b.get(i) instanceof Integer),
                    "actual event counts");
            x[i]=((Number)a.get(i)).longValue();y[i]=((Number)b.get(i)).longValue();
            need(x[i]>=0&&y[i]>=0,"nonnegative event counts");
        }
        need(x[1]==0&&y[1]==0&&x[3]==y[3]&&y[0]>=x[0]&&y[2]>=x[2]&&y[0]-x[0]==y[2]-x[2],
                "filled-query read admits only same-boundary known content history");
    }
    Map<String,Object> filledQueryReadSummary(){
        need(persisted&&FILLED_QUERY_READ_MODE.equals(captureMode),"persisted explicit filled-query history");
        Map<String,Object> h=map(receipt,"filled_query_readonly_history"),scope=map(h,"read_scope"),out=new TreeMap<String,Object>();
        out.put("schema","hepta.xiaomi-filled-query-pixel-read-summary.v1");out.put("purpose","observe_filled_product_query");
        out.put("query_literal",h.get("query_literal"));out.put("goal_sha256",h.get("goal_sha256"));
        out.put("request_id",scope.get("request_id"));out.put("receipt_sha256",receiptSha256);out.put("receipt_bytes",receiptBytes);
        out.put("original_census_sha256",fingerprint(receipt.get("census")));
        out.put("paired_census_sha256",fingerprint(h.get("paired_census")));
        out.put("publication_census_sha256",fingerprint(h.get("publication_census")));
        out.put("paired_comparison_sha256",fingerprint(h.get("paired_comparison")));
        out.put("publication_comparison_sha256",fingerprint(h.get("publication_comparison")));
        out.put("complete_census_event_watermark",scope.get("post_encoding_completed_events"));
        out.put("historical_planning_only",true);out.put("grants_action_authority",false);
        out.put("grants_publication",false);out.put("business_completion_verified",false);
        return ObservationCaptureEvidence.freezeMap(out);
    }
    private PixelNativeCensusEvidence(PixelNativeCensusEvidence original){
        captureMode=original.captureMode;
        raw=original.raw;receipt=original.receipt;binding=original.binding;clocks=original.clocks;snapshot=original.snapshot;
        receiptBytes=original.receiptBytes;receiptSha256=original.receiptSha256;persisted=true;
    }
    PixelNativeCensusEvidence withPersistedReceipt(byte[] actual){
        need(!persisted&&actual!=null&&Arrays.equals(raw,actual),"complete actual persisted pixel/census receipt bytes");
        return new PixelNativeCensusEvidence(this);
    }
    /** Read-only eligibility of the persisted original pixel companion. This
     * classifies historical source content only; the Session's original model
     * Attempt and Service's fresh complete census/NodeRef/claim remain required. */
    void requireFilledQuerySource(String literal,String installedSetSha256,String goalSha256){
        need(persisted&&sha(installedSetSha256)&&sha(goalSha256)
                &&installedSetSha256.equals(receipt.get("installed_set_sha256"))
                &&goalSha256.equals(snapshot.env.get("goal_sha256")),
                "same persisted pixel query installation and goal required");
        NativeXiaomiSearchInputObservation.compareFilledQuery(snapshot,snapshot,literal);
    }
    /** The same persisted original census may qualify an empty-query source.
     * No pixels are reinterpreted as native text and no fresh input is granted. */
    void requireEmptyQuerySource(String installedSetSha256,String goalSha256){
        need(persisted&&sha(installedSetSha256)&&sha(goalSha256)
                &&installedSetSha256.equals(receipt.get("installed_set_sha256"))
                &&goalSha256.equals(snapshot.env.get("goal_sha256")),
                "same persisted pixel empty-query installation and goal required");
        NativeXiaomiSearchInputObservation.compare(snapshot,snapshot);
    }
    byte[] receiptBytes(){return raw.clone();}
    Map<String,Object> completeReceipt(){return receipt;}
    Map<String,Object> summary(){
        need(persisted,"actual persisted census required");
        Map<String,Object> out=new TreeMap<String,Object>();
        out.put("schema",SCHEMA);out.put("capture_kind",ObservationCaptureEvidence.PIXELS);
        out.put("receipt_file",binding.get("observation_id")+"-pixels-native-census.json");
        out.put("receipt_sha256",receiptSha256);out.put("receipt_bytes",receiptBytes);
        out.put("png_file",receipt.get("png_file"));out.put("png_sha256",receipt.get("png_sha256"));out.put("png_bytes",receipt.get("png_bytes"));
        out.put("snapshot_sha256",snapshot.sha);out.put("full_native_nodes",snapshot.nodes.size());
        out.put("original_capture_elapsed_ms",binding.get("captured_elapsed_ms"));
        out.put("complete_original_graph",true);out.put("same_instant_pixels_and_ax_claimed",false);
        out.put("current_tree_claimed",false);out.put("grants_action_authority",false);
        out.put("business_completion_verified",false);out.put("navigation_route_bound",false);
        if(FILLED_QUERY_READ_MODE.equals(captureMode))out.put("filled_query_readonly_history",filledQueryReadSummary());
        return ObservationCaptureEvidence.freezeMap(out);
    }
    void requirePublished(Map<String,Object> actual,Map<String,Object> capture,int visited,int retained){
        need(persisted,"actual persisted census required");
        need(actual!=null&&actual.keySet().equals(FRAME_KEYS),"complete actual published pixel identity");
        for(String key:FRAME_KEYS)need(Objects.equals(binding.get(key),actual.get(key)),"published pixel/census identity changed: "+key);
        need(capture!=null&&"hepta.observation-capture.v1".equals(capture.get("schema"))
            &&captureMode.equals(capture.get("mode")),"same original pixel pair capture order required");
        for(String key:CLOCK_KEYS)if(!key.startsWith("publication_check_"))
            need(Objects.equals(clocks.get(key),capture.get(key)),"published capture stage changed: "+key);
        long rechecks=number(capture,"post_effect_window_recheck_count");
        need(rechecks==0||rechecks==1,"original bounded publication recheck");
        if(CALENDAR_POST_PERSISTENCE_MODE.equals(captureMode))need(rechecks==0,
                "calendar post-persistence pair cannot borrow a post-effect recheck");
        if(rechecks==0){
            for(String key:new String[]{"publication_check_started_elapsed_ms","publication_check_completed_elapsed_ms"})
                need(Objects.equals(clocks.get(key),capture.get(key)),"published original window check differs");
        }else{
            need(Objects.equals(clocks.get("publication_check_started_elapsed_ms"),capture.get("first_publication_check_started_elapsed_ms"))
                &&Objects.equals(clocks.get("publication_check_completed_elapsed_ms"),capture.get("first_publication_check_completed_elapsed_ms"))
                &&Boolean.TRUE.equals(capture.get("historical_pair_after_known_target_event")),"original window-check history missing");
            need(number(capture,"publication_check_started_elapsed_ms")>=number(clocks,"proof_copied_elapsed_ms")
                &&number(capture,"publication_check_completed_elapsed_ms")>=number(capture,"publication_check_started_elapsed_ms"),"later original window check clock");
        }
        if(FILLED_QUERY_READ_MODE.equals(captureMode)){
            need(rechecks==0,"filled-query history cannot borrow a post-effect recheck");
            need(Boolean.TRUE.equals(capture.get("historical_filled_query_planning_only"))
                    &&Boolean.FALSE.equals(capture.get("filled_query_later_content_relabelled_as_census_coverage"))
                    &&Boolean.FALSE.equals(capture.get("filled_query_later_content_grants_dispatch")),
                    "explicit read-only filled-query publication");
            need(Objects.equals(filledQueryReadSummary(),capture.get("filled_query_readonly_history")),
                    "same persisted complete filled-query receipt");
            Map<String,Object> scope=map(map(receipt,"filled_query_readonly_history"),"read_scope");
            Object endpoint=scope.get("post_encoding_completed_events"),publishedMarks=capture.get("filled_query_publication_event_watermark");
            need(Objects.equals(endpoint,capture.get("filled_query_complete_census_event_watermark")),
                    "later content cannot advance the complete census endpoint");
            requireFilledContentMarks(endpoint,publishedMarks);
            need(number(capture,"publication_check_event_watermark")==((Number)((List<?>)endpoint).get(0)).longValue(),
                    "publication retains the actual complete C watermark");
        }
        long published=number(capture,"published_elapsed_ms"),at=number(binding,"captured_elapsed_ms");
        need(published>=number(clocks,"proof_copied_elapsed_ms")&&published>=number(capture,"publication_check_completed_elapsed_ms")
            &&published<number(clocks,"request_deadline_elapsed_ms")
            &&number(capture,"capture_age_at_publication_ms")==published-at,"original publication clock/deadline");
        for(String key:new String[]{"same_instant_pixels_and_ax_claimed","publication_refreshes_capture_age","grants_action_authority","business_completion_verified"})
            need(Boolean.FALSE.equals(capture.get(key)),"pixels evidence cannot grant "+key);
        need(Boolean.TRUE.equals(capture.get("fresh_action_validation_required")),"original action gate retained");
        need(visited==snapshot.nodes.size()&&retained==number(map(receipt,"census"),"retained"),"published complete counters differ");
    }
    static String retainedValue(String text,int max){if(text.length()<=max)return text;int end=max;if(end>0&&Character.isHighSurrogate(text.charAt(end-1)))end--;return text.substring(0,end)+"…";}
    private static Set<String> keys(String value){return Collections.unmodifiableSet(new TreeSet<String>(Arrays.asList(value.split(" "))));}
    private static Map<String,Object> map(Map<String,Object> value,String key){need(value.get(key) instanceof Map,"map "+key);return stringMap((Map<?,?>)value.get(key));}
    private static Map<String,Object> stringMap(Map<?,?> value){
        Map<String,Object> result=new TreeMap<String,Object>();
        for(Map.Entry<?,?> entry:value.entrySet()){need(entry.getKey() instanceof String,"string evidence key");result.put((String)entry.getKey(),entry.getValue());}
        return result;
    }
    private static long number(Map<String,Object> value,String key){
        Object n=value.get(key);need(n instanceof Integer||n instanceof Long,"integer original evidence "+key);
        return ((Number)n).longValue();
    }
    private static int integer(Map<String,Object> value,String key){long n=number(value,key);need(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE,"bounded integer "+key);return (int)n;}
    private static boolean sha(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static long u32(byte[] value,int at){return ((long)(value[at]&255)<<24)|((long)(value[at+1]&255)<<16)|((long)(value[at+2]&255)<<8)|(value[at+3]&255);}
    private static String hex(byte[] bytes){StringBuilder out=new StringBuilder();for(byte b:bytes){out.append(Character.forDigit((b&255)>>>4,16)).append(Character.forDigit(b&15,16));}return out.toString();}
    private static void need(boolean value,String why){if(!value)throw new IllegalArgumentException(why);}
}
