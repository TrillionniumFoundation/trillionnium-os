package org.trillionnium.hepta.local;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Read-only reconstruction from original retained bytes using the installed
 * source's actual compiled provider. No Session, live guard, permit or tool
 * dispatcher is instantiated. Page recognition never proves task completion. */
public final class NativeFrameReplay {
    private static void need(boolean yes,String reason){if(!yes)throw new IllegalArgumentException(reason);}
    private static String sha(byte[] raw)throws Exception{
        StringBuilder b=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(raw))
            b.append(Character.forDigit((v&255)>>>4,16)).append(Character.forDigit(v&15,16));return b.toString();
    }
    private static Object value(Object v){
        if(v==null||v==JSONObject.NULL)return null;
        if(v instanceof JSONObject){Map<String,Object> out=new LinkedHashMap<String,Object>();JSONObject j=(JSONObject)v;
            for(String k:j.keySet())out.put(k,value(j.get(k)));return out;}
        if(v instanceof JSONArray){List<Object> out=new ArrayList<Object>();for(Object x:(JSONArray)v)out.add(value(x));return out;}
        need(v instanceof String||v instanceof Boolean||v instanceof Integer||v instanceof Long,"strict integer JSON facts");return v;
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object v){need(v instanceof Map,"object fact");return (Map<String,Object>)v;}
    @SuppressWarnings("unchecked") private static List<Object> list(Object v){need(v instanceof List,"array fact");return (List<Object>)v;}
    private static Map<String,Object> obj(byte[] raw){return map(value(new JSONObject(new String(raw,StandardCharsets.UTF_8))));}
    private static String text(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof String,"string fact: "+k);return (String)v;}
    private static String optional(Map<String,Object> m,String k,String fallback){return m.containsKey(k)?text(m,k):fallback;}
    private static String nullable(Map<String,Object> m,String k){Object v=m.get(k);need(v==null||v instanceof String,"nullable string: "+k);return (String)v;}
    private static long number(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Integer||v instanceof Long,"integer fact: "+k);return ((Number)v).longValue();}
    private static int integer(Map<String,Object> m,String k){long v=number(m,k);need(v>=Integer.MIN_VALUE&&v<=Integer.MAX_VALUE,"bounded integer");return (int)v;}
    private static boolean bool(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Boolean,"boolean fact: "+k);return (Boolean)v;}
    private static boolean optionalBool(Map<String,Object> m,String k,boolean fallback){return m.containsKey(k)?bool(m,k):fallback;}
    private static int[] bounds(Object v){List<Object> a=list(v);need(a.size()==4,"four bounds");int[] b=new int[4];
        for(int i=0;i<4;i++){need(a.get(i) instanceof Integer,"integer bounds");b[i]=(Integer)a.get(i);}return b;}
    private static void equal(Object a,Object b,String why){need(NativeAppEvidence.fingerprint(a).equals(NativeAppEvidence.fingerprint(b)),why);}
    private static byte[] read(Path root,String relative)throws Exception{
        Path p=root.resolve(relative).normalize();need(p.startsWith(root)&&p.toRealPath().equals(p)&&!Files.isSymbolicLink(p)
                &&Files.isRegularFile(p)&&Files.size(p)<=32L*1024*1024,"canonical bounded original file");return Files.readAllBytes(p);
    }
    private static void loaded(Class<?> c,Path sdk)throws Exception{
        need(c.getProtectionDomain().getCodeSource()!=null&&Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(sdk),
                "production provider loaded outside exact SDK: "+c.getName());
    }
    private static String field(String v){String s=v==null?"":v;return s.length()+":"+s;}
    /** The producer serializes each source hash, not the source text. Recompute
     * its exact fingerprint from these original fields; do not invent spans. */
    private static String childFingerprint(Map<String,Object> n)throws Exception{
        String status=optional(n,"child_text_status","not_applicable"),t=optional(n,"child_text","");
        boolean truncated=optionalBool(n,"child_text_truncated",false),complete=optionalBool(n,"child_text_sources_complete",false);
        String root=optional(n,"child_text_root_signature","");
        StringBuilder b=new StringBuilder(field(ObservedChildText.SOURCE)+field(status)+field(t)
                +field(Boolean.toString(truncated))+field(root)+field(Boolean.toString(complete)));
        if(n.containsKey("child_text_sources"))for(Object x:list(n.get("child_text_sources"))){Map<String,Object> s=map(x);
            for(String k:Arrays.asList("descendant_path","property","text_sha256","node_signature","view_id"))b.append(field(text(s,k)));
        }
        return sha(b.toString().getBytes(StandardCharsets.UTF_8));
    }
    private static String label(Map<String,Object> n,boolean completion){
        String t=optional(n,"text",""),d=optional(n,"description","");
        if(!t.trim().isEmpty())return t;if(!d.trim().isEmpty())return d;
        if(!"derived".equals(optional(n,"child_text_status","not_applicable"))
                ||completion&&optionalBool(n,"child_text_truncated",false))return "";
        return optional(n,"child_text","");
    }
    private static void webField(StringBuilder b,Object v){if(v==null)b.append("|-1:");else{String s=String.valueOf(v);b.append('|').append(s.length()).append(':').append(s);}}
    private static String completionSha(Map<String,Object> o,Map<String,Object> bg,Map<String,Object> w)throws Exception{
        need(!bool(o,"nodes_truncated")&&"observed".equals(w.get("metadata_status"))&&integer(w,"display_id")>1,"complete observed completion frame");
        StringBuilder b=new StringBuilder("hepta.web-final-native-frame.v1");
        for(Object v:Arrays.asList(o.get("observation_id"),o.get("package"),o.get("window_id"),w.get("display_id"),bg.get("generation"),w.get("type"),true,false,list(o.get("nodes")).size()))webField(b,v);
        for(Object x:list(o.get("nodes"))){Map<String,Object> n=map(x);int[] r=bounds(n.get("bounds"));
            for(Object v:Arrays.asList(text(n,"id"),text(n,"package"),optional(n,"text",""),label(n,true),optional(n,"view_id",""),nullable(n,"input_text_sha256"),
                    r[0],r[1],r[2],r[3],optionalBool(n,"editable",false),optionalBool(n,"clickable",false),optionalBool(n,"scrollable",false),
                    optionalBool(n,"enabled",true),optionalBool(n,"password",false),nullable(n,"node_app_tree_sha256"),childFingerprint(n),
                    n.containsKey("child_text_visited")?integer(n,"child_text_visited"):0))webField(b,v);
        }
        return sha(b.toString().getBytes(StandardCharsets.UTF_8));
    }
    private static WindowOwnership profile(Map<String,Object> bg,ProfileTarget target){
        Map<String,Object> p=new LinkedHashMap<String,Object>(map(bg.get("actual_profile_window")));
        Object provenance=p.remove("accessibility_task_id_source");
        need("android16_a11y_public_parcel_checked_v1".equals(provenance),"original accessibility task source");
        WindowOwnership w=new WindowOwnership(target,text(p,"generation"),integer(p,"display_id"),integer(p,"window_id"),
                integer(p,"task_id"),integer(p,"parent_task_id"),text(p,"task_token_id"),text(p,"proof_id"),integer(p,"user_id"),
                number(p,"user_serial"),integer(p,"full_uid"),number(p,"observed_elapsed_ms"),number(p,"expires_elapsed_ms"));
        equal(w.evidence(),p,"complete original managed window identity");return w;
    }
    /** Verify the original persisted C descriptor in capture metadata. The
     * separate ax_capture remains the exact SDK receipt projection below. This
     * method reads no files and creates no storage, clock or action authority. */
    static void publicationArtifact(Map<String,Object> o,Map<String,Object> ax,
            Map<String,Object> metadata,byte[] raw)throws Exception{
        need("native_ax".equals(text(o,"capture_kind"))
                &&number(metadata,"publication_full_graph_recheck_count")==1,
                "one non-historical actual119 publication recheck");
        String id=text(o,"observation_id");need(id.matches("[0-9a-f]{32}"),"original C observation ID");
        String leaf=id+"-native-ax-publication-census.json";
        Map<String,Object> census=obj(raw),proof=map(ax.get("publication_recheck"));
        need(Arrays.equals(raw,ObservationCaptureEvidence.canonicalBytes(census)),"complete canonical original C bytes");
        String digest=sha(raw);
        need(digest.equals(text(proof,"complete_census_sha256"))
                &&id.equals(text(proof,"original_observation_id")),"original SDK publication C binding");
        Map<String,Object> expected=new LinkedHashMap<String,Object>();
        expected.put("schema","hepta.native-ax-publication-census-file.v1");
        expected.put("file",leaf);expected.put("bytes",raw.length);
        expected.put("source_complete_census_sha256",digest);expected.put("readback_sha256",digest);
        expected.put("canonical_original_census",true);expected.put("create_only",true);
        expected.put("original_ab_receipt_rewritten",false);expected.put("capture_clock_refreshed",false);
        expected.put("grants_action_authority",false);expected.put("business_completion_verified",false);
        equal(expected,map(metadata.get("publication_census_artifact")),"exact actual119 C descriptor and no extra fields");
        need("late_typed_content".equals(text(metadata,"publication_full_graph_recheck_reason"))
                &&bool(metadata,"publication_window_matched")&&!bool(metadata,"events_after_complete_census_admitted"),
                "original final C window and event fence");
        equal(metadata.get("publication_event_watermark"),proof.get("completed_watermark"),"same complete C publication event watermark");
        long persisted=number(proof,"receipt_persisted_elapsed_ms"),endpoint=number(proof,"complete_census_endpoint_elapsed_ms");
        long started=number(metadata,"publication_check_started_elapsed_ms"),completed=number(metadata,"publication_check_completed_elapsed_ms");
        long captured=number(o,"captured_elapsed_ms"),published=number(metadata,"published_elapsed_ms");
        need(persisted==number(metadata,"receipt_persisted_and_hashed_elapsed_ms")
                &&endpoint==number(metadata,"event_fence_complete_census_endpoint_elapsed_ms")
                &&captured==number(metadata,"capture_requested_elapsed_ms")
                &&captured>=0&&persisted>=captured&&endpoint>=persisted
                &&started>=endpoint&&completed>=started&&published>=completed
                &&published-captured==number(metadata,"capture_age_at_publication_ms"),
                "original capture clock and ordered persistence/C/window/publication endpoints");
        Map<String,Object> previous=map(metadata.get("publication_original_pair"));
        need(captured==number(previous,"captured_elapsed_ms")
                &&persisted==number(previous,"receipt_persisted_and_hashed_elapsed_ms")
                &&text(proof,"original_receipt_sha256").equals(text(previous,"receipt_sha256")),
                "unchanged original A/B receipt and capture clock");
    }
    private static ObservationCaptureEvidence capture(Path root,Map<String,Object> o)throws Exception{
        String kind=text(o,"capture_kind");if("pixels".equals(kind))return null;
        Map<String,Object> ax=map(o.get("ax_capture"));byte[] raw=read(root,"task/"+text(ax,"receipt_file"));
        need(raw.length==number(ax,"receipt_bytes")&&sha(raw).equals(text(ax,"receipt_sha256")),"original full AX receipt hash");
        Map<String,Object> receipt=obj(raw);ObservationCaptureEvidence c;
        if("native_ax".equals(kind))c=ObservationCaptureEvidence.fromSealedNativeAx(receipt,raw,sha(raw));
        else if("native_ax_form_history".equals(kind))c=ObservationCaptureEvidence.fromSealedNativeAxFormHistory(receipt,raw,sha(raw));
        else if("native_ax_empty_search_input_history".equals(kind))c=ObservationCaptureEvidence.fromSealedNativeAxInputHistory(receipt,raw,sha(raw));
        else throw new IllegalArgumentException("unrecognized exact AX kind");
        Map<String,Object> metadata=map(o.get("capture"));
        need(c.metadataSchema().equals(text(metadata,"schema")),"actual SDK capture metadata schema");
        boolean rechecked=ax.containsKey("publication_recheck");
        need(number(metadata,"publication_full_graph_recheck_count")== (rechecked?1:0)
                &&metadata.containsKey("publication_census_artifact")==rechecked,
                "one exact C artifact iff the original SDK records a recheck");
        if(rechecked){
            // Read the original complete retained C. No subset, replacement or
            // reconstructed file can be substituted for these persisted bytes.
            String name=text(o,"observation_id")+"-native-ax-publication-census.json";
            Map<String,Object> proof=map(ax.get("publication_recheck"));byte[] censusRaw=read(root,"task/"+name);
            Map<String,Object> census=obj(censusRaw);
            c=c.withPublicationRecheck(census,map(proof.get("start_watermark")),map(proof.get("completed_watermark")),
                    number(proof,"receipt_persisted_elapsed_ms"),number(proof,"complete_census_endpoint_elapsed_ms"));
            publicationArtifact(o,ax,metadata,censusRaw);
        }
        for(String key:ax.keySet())if(!"schema".equals(key))
            equal(ax.get(key),metadata.get(key),"unchanged SDK evidence in capture metadata: "+key);
        c.requireHistoricalPublication(metadata);
        equal(c.evidence(),ax,"complete AX evidence replay");return c;
    }
    private static PixelNativeCensusEvidence pixels(Path root,Map<String,Object> o)throws Exception{
        if(!o.containsKey("pixels_native_census"))return null;Map<String,Object> summary=map(o.get("pixels_native_census"));
        byte[] raw=read(root,"task/"+text(summary,"receipt_file"));need(raw.length==number(summary,"receipt_bytes")&&sha(raw).equals(text(summary,"receipt_sha256")),"original full pixel census");
        Map<String,Object> receipt=obj(raw);byte[] png=read(root,"task/"+text(receipt,"png_file"));
        PixelNativeCensusEvidence.Png actual=PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(png),integer(o,"screen_width"),integer(o,"screen_height"));
        PixelNativeCensusEvidence c=PixelNativeCensusEvidence.fromCapturedGraph(map(receipt.get("census")),text(o,"observation_id"),
                number(o,"captured_elapsed_ms"),text(receipt,"installed_set_sha256"),actual,map(receipt.get("capture_stages"))).withPersistedReceipt(raw);
        equal(c.summary(),summary,"complete pixel/census summary replay");return c;
    }
    private static NativeAppEvidence.Frame frame(Path root,Map<String,Object> binding,Map<String,Object> expected,byte[] raw)throws Exception{
        Map<String,Object> o=obj(raw),bg=map(o.get("background_session")),w=map(o.get("window"));
        need(integer(bg,"display_id")>1&&integer(bg,"display_id")==integer(w,"display_id")
                &&integer(o,"window_id")==integer(w,"window_id"),"actual owned virtual window");
        need(!bool(bg,"main_display_fallback")&&!bool(bg,"home_allowed"),"no physical fallback or home");
        Map<String,Object> selection=new LinkedHashMap<String,Object>(bg);selection.remove("generation");selection.remove("display_id");selection.remove("actual_profile_window");
        String selectionSha=NativeAppEvidence.fingerprint(selection);need(selectionSha.equals(text(binding,"selection_projection_sha256")),"original complete selection hash");
        ProfileTarget target=ProfileTarget.fromWire(text(bg,"profile_target_wire"));
        need(target.sha256.equals(text(bg,"profile_target_sha256"))&&target.profile.userId==10,"actual managed target");
        equal(target.evidence(),binding.get("profile_target"),"original installed target profile");
        WindowOwnership profile=profile(bg,target);List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
        for(Object x:list(o.get("nodes"))){Map<String,Object> n=map(x);int[] b=bounds(n.get("bounds"));String path=null,parent=null;
            if(n.containsKey("native_tree_position")){Map<String,Object> p=map(n.get("native_tree_position"));
                need("hepta.native-tree-position.v1".equals(p.get("schema"))&&"same_bounded_accessibility_traversal".equals(p.get("source"))&&!bool(p,"grants_action_capability"),"original native node source");
                path=text(p,"path");parent=text(p,"parent_class");}
            Boolean selected=null,checkable=null,checked=null;if(n.containsKey("native_selection_state")){Map<String,Object> s=map(n.get("native_selection_state"));
                need("hepta.native-selection-state.v1".equals(s.get("schema"))&&bool(s,"observed")&&!bool(s,"grants_action_capability")
                        &&"same_bounded_accessibility_traversal".equals(s.get("source")),"original selection tuple");
                selected=bool(s,"selected");checkable=bool(s,"checkable");checked=bool(s,"checked");}
            Set<String> dirs=new TreeSet<String>();if(bool(n,"scroll_actions_observed"))for(Object d:list(n.get("scroll_directions"))){need(d instanceof String,"scroll direction");dirs.add((String)d);}
            else need(n.get("scroll_directions")==null,"unknown directions stay unknown");
            nodes.add(new NativeAppEvidence.Node(text(n,"id"),text(n,"package"),text(n,"class_name"),optional(n,"view_id",""),optional(n,"text",""),optional(n,"description",""),path,parent,
                    nullable(n,"node_app_tree_sha256"),ObservedTargetLabels.project(label(n,false)),b[0],b[1],b[2],b[3],optionalBool(n,"enabled",true),optionalBool(n,"password",false),
                    optionalBool(n,"clickable",false),optionalBool(n,"editable",false),optionalBool(n,"scrollable",false),selected,checkable,checked,dirs));
        }
        Map<String,Object> stats=map(o.get("collection"));boolean complete=!bool(o,"nodes_truncated")&&number(stats,"retained_nodes")==nodes.size()&&list(stats.get("truncation_reasons")).isEmpty();
        for(String k:Arrays.asList("pending_nodes_at_stop","child_slots_omitted_by_traversal_limit","nodes_omitted_by_node_limit","nodes_omitted_by_text_limit"))complete&=number(stats,k)==0;
        String source=sha(raw),completion=text(expected,"completion_frame_sha256");
        need(completion.matches("[0-9a-f]{64}"),"original producer completion digest");
        // Empty derived-child results omit their root signature in the original
        // PhoneObservation JSON. Keep that producer digest explicitly distinct
        // from fields that can be independently recomputed from retained bytes.
        boolean fullChildFacts=true;
        for(Object x:list(o.get("nodes"))){Map<String,Object> n=map(x);
            if(!"not_applicable".equals(optional(n,"child_text_status","not_applicable"))
                    &&!n.containsKey("child_text_root_signature"))fullChildFacts=false;}
        if(fullChildFacts)need(completion.equals(completionSha(o,bg,w)),"independently recomputed completion digest");
        ObservationCaptureEvidence capture=capture(root,o);
        PixelNativeCensusEvidence pixel=pixels(root,o);int[] b=bounds(w.get("root_bounds"));
        if(capture==null){byte[] png=read(root,"task/"+text(o,"observation_id")+".png");
            PixelNativeCensusEvidence.Png checked=PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(png),integer(o,"screen_width"),integer(o,"screen_height"));
            need(checked.sha256.equals(text(o,"screen_sha256")),"original screen full hash and geometry");}
        NativeAppEvidence.Frame f=new NativeAppEvidence.Frame(text(binding,"task_id"),text(binding,"owner_sha256"),text(binding,"execution_target_sha256"),text(binding,"authorization_sha256"),selectionSha,
                text(o,"observation_id"),text(o,"package"),text(bg,"generation"),text(o,"app_tree_sha256"),text(o,"observation_state_sha256"),nullable(o,"screen_sha256"),source,completion,
                integer(bg,"display_id"),integer(o,"window_id"),integer(o,"rotation"),integer(o,"screen_width"),integer(o,"screen_height"),b[0],b[1],b[2],b[3],number(o,"captured_elapsed_ms"),
                bool(o,"nodes_truncated"),complete,nodes,integer(w,"type"),"observed".equals(w.get("metadata_status")),profile,capture,pixel);
        equal(f.evidence(),expected,"retained raw NativeFrame facts and original producer digest binding");return f;
    }
    /** The typed calendar producer stores its successful FORM under this one
     * fixed name. Read the original; do not fabricate an ordinary-frame alias. */
    static byte[] retainedFrame(Path root,Map<String,Object> binding,Map<String,Object> expected)throws Exception{
        String id=text(expected,"observation_id");
        need(id.matches("[0-9a-f]{32}"),"original observed frame ID");
        String ordinary="task/native-app-frame-"+id+".json";
        String selectionName="task/native-calendar-selection-evidence.json";
        Map<String,Object> publication=null;
        if(Files.exists(root.resolve(selectionName))){
            Map<String,Object> selection=obj(read(root,selectionName));
            need("hepta.native-calendar-selection-evidence.v1".equals(selection.get("schema"))
                    &&binding.get("task_id").equals(selection.get("task_id"))
                    &&bool(selection,"single_effect_causal_chain")&&bool(selection,"date_selection_verified")
                    &&!bool(selection,"query_executed")&&!bool(selection,"business_verified"),
                    "exact retained typed calendar selection");
            publication=map(selection.get("actual_form_publication"));
            need("hepta.native-calendar-form-publication.v1".equals(publication.get("schema"))
                    &&"native-calendar-selection-frame.json".equals(publication.get("record"))
                    &&bool(publication,"private_actual_service_producer")&&!bool(publication,"date_selection_verified"),
                    "exact original typed FORM publication");
        }
        boolean typed=publication!=null&&id.equals(map(publication.get("frame")).get("observation_id"));
        if(Files.exists(root.resolve(ordinary))){
            need(!typed,"conflicting ordinary and typed originals for one observation");
            return read(root,ordinary);
        }
        need(typed,"missing original frame; no typed FORM publication matches this observation");
        equal(publication.get("frame"),expected,"complete same original typed FORM frame");
        byte[] raw=read(root,"task/native-calendar-selection-frame.json");
        need(sha(raw).equals(publication.get("source_record_sha256"))
                &&sha(raw).equals(expected.get("phone_observation_record_sha256"))
                &&id.equals(obj(raw).get("observation_id")),"whole original typed FORM bytes/observation hash");
        return raw;
    }
    public static void main(String[] args)throws Exception{
        need(args.length==3,"collection, exact actual SDK, create-only output");Path root=Paths.get(args[0]).toRealPath(),sdk=Paths.get(args[1]).toRealPath(),output=Paths.get(args[2]);
        for(Class<?> c:new Class<?>[]{NativeAppGoal.class,NativeAppEvidence.class,NativeCtripFlightPage.class,NativeXiaomiProductPage.class,
                ProfileTarget.class,WindowOwnership.class,ObservationCaptureEvidence.class,NativeAxPublicationCensus.class,PixelNativeCensusEvidence.class,ObservedTargetLabels.class})loaded(c,sdk);
        Map<String,Object> owner=obj(read(root,"task/owner.json")),binding=obj(read(root,"task/native-app-binding.json"));String instruction=text(owner,"instruction");
        need(sha(instruction.getBytes(StandardCharsets.UTF_8)).equals(text(owner,"instruction_utf8_sha256"))
                &&owner.get("instruction_utf8_sha256").equals(binding.get("owner_sha256"))&&owner.get("task_id").equals(binding.get("task_id")),"original task owner/binding");
        NativeAppGoal goal=NativeAppGoal.parse(instruction,text(map(binding.get("installed_app")),"package"));need(goal!=null,"actual native goal");
        goal.requireBinding(instruction,goal.packageName);equal(goal.evidence(),binding.get("goal"),"actual SDK immutable goal");
        List<Path> pages=new ArrayList<Path>();try(java.util.stream.Stream<Path> stream=Files.list(root.resolve("task"))){stream.filter(p->p.getFileName().toString().matches("native-app-page-[0-9]{4}\\.json")).forEach(pages::add);}
        Collections.sort(pages,Comparator.comparing(Path::toString));need(!pages.isEmpty(),"actual native provider pages required");
        JSONArray rows=new JSONArray();Set<String> ids=new TreeSet<String>();long prior=-1;
        for(Path p:pages){Map<String,Object> page=obj(read(root,"task/"+p.getFileName())),e=map(page.get("frame"));String id=text(e,"observation_id");
            need(ids.add(id),"distinct original observed page IDs");NativeAppEvidence.Frame f=frame(root,binding,e,retainedFrame(root,binding,e));
            need(f.capturedElapsedMs>=prior,"original page order clocks");prior=f.capturedElapsedMs;
            Map<String,Object> provider=NativeAppGoal.CTRIP_PACKAGE.equals(goal.packageName)?NativeCtripFlightPage.inspect(goal,f).evidence():NativeXiaomiProductPage.inspect(goal,f).evidence();
            equal(provider,page.get("provider"),"actual SDK complete provider replay: "+p.getFileName());
            rows.put(new JSONObject().put("page_file",p.getFileName().toString()).put("observation_id",id).put("original_record_sha256",f.sourceRecordSha)
                    .put("provider_phase",provider.get("phase")).put("provider_replay_verified",true).put("display_id",f.displayId)
                    .put("completion_digest_provenance","original_source-bound_controller_record; recomputed only where all child facts were serialized"));
        }
        JSONObject result=new JSONObject().put("schema","hepta.native-frame-provider-replay.v1").put("all_provider_pages_replayed",true)
                .put("task_id",binding.get("task_id")).put("pages",rows).put("production_sdk_sha256",sha(Files.readAllBytes(sdk)))
                .put("phone_operations",0).put("action_authority_created",false).put("business_qualified",false)
                .put("query_action_history_and_terminal_cleanup_separate",true).put("android_ports",new JSONArray());
        Files.write(output,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(result.toString());
    }
}
