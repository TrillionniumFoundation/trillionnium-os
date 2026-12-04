package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Exact historical pixel/tree replay. Input refs are supplied outside source
 * control. Its host Currentness/clock cannot authorize a phone or a date action. */
public final class CalendarVisibleDaysHost {
    private static int checks;
    private static void need(boolean ok,String why){checks++;if(!ok)throw new IllegalArgumentException(why);}
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object v){return (Map<String,Object>)v;}
    @SuppressWarnings("unchecked") private static List<Object> list(Object v){return (List<Object>)v;}
    private static String str(Map<String,Object> o,String k){Object v=o.get(k);need(v instanceof String,"string field "+k);return (String)v;}
    private static long number(Map<String,Object> o,String k){Object v=o.get(k);need(v instanceof Integer||v instanceof Long,"integer field "+k);return ((Number)v).longValue();}
    private static int integer(Map<String,Object> o,String k){return Math.toIntExact(number(o,k));}
    private static int integer(Object v){need(v instanceof Integer||v instanceof Long,"integer coordinate");return Math.toIntExact(((Number)v).longValue());}
    private static String text(Map<String,Object> o,String k){Object v=o.get(k);need(v==null||v instanceof String,"text field "+k);return v==null?"":(String)v;}
    private static boolean flag(Map<String,Object> o,String k,boolean fallback){if(!o.containsKey(k))return fallback;need(o.get(k) instanceof Boolean,"boolean field "+k);return (Boolean)o.get(k);}
    private static void same(Object a,Object b,String why){need(Arrays.equals(ObservationCaptureEvidence.canonicalBytes(a),ObservationCaptureEvidence.canonicalBytes(b)),why);}
    private static byte[] read(Map<String,Object> config,String name)throws Exception{
        Map<String,Object> r=map(config.get(name));byte[] bytes=Files.readAllBytes(Paths.get(str(r,"path")));
        need(bytes.length==number(r,"bytes")&&MobiMindContract.sha(bytes).equals(str(r,"sha256")),"complete immutable input "+name);return bytes;
    }
    private static Map<String,Object> json(byte[] bytes){return new JSONObject(new String(bytes,StandardCharsets.UTF_8)).toMap();}
    private static WindowOwnership window(Map<String,Object> w,ProfileTarget profile){
        WindowOwnership result=new WindowOwnership(profile,str(w,"generation"),integer(w,"display_id"),integer(w,"window_id"),
                integer(w,"task_id"),integer(w,"parent_task_id"),str(w,"task_token_id"),str(w,"proof_id"),integer(w,"user_id"),
                number(w,"user_serial"),integer(w,"full_uid"),number(w,"observed_elapsed_ms"),number(w,"expires_elapsed_ms"));
        Map<String,Object> typed=new LinkedHashMap<String,Object>(w);
        if(typed.containsKey("accessibility_task_id_source")){
            need(PhoneObservation.PROFILE_WINDOW_TASK_SOURCE.equals(typed.remove("accessibility_task_id_source")),"actual public SDK task-id source required");
        }
        same(result.evidence(),typed,"exact original typed window encoding");return result;
    }
    private static NativeAppEvidence.Frame frame(Map<String,Object> raw,Map<String,Object> f,ProfileTarget profile){
        WindowOwnership owned=window(map(f.get("actual_profile_window")),profile);
        List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
        for(Object value:list(raw.get("nodes"))){
            Map<String,Object> q=map(value),p=map(q.get("native_tree_position")),sel=map(q.get("native_selection_state"));
            List<Object> b=list(q.get("bounds"));String t=text(q,"text"),d=text(q,"description"),label=t.trim().isEmpty()?d:t;
            if(label.trim().isEmpty()&&"derived".equals(q.get("child_text_status"))&&!flag(q,"child_text_truncated",false))label=text(q,"child_text");
            Set<String> dirs=new TreeSet<String>();if(q.get("scroll_directions")!=null)for(Object v:list(q.get("scroll_directions")))dirs.add((String)v);
            nodes.add(new NativeAppEvidence.Node(str(q,"id"),str(q,"package"),str(q,"class_name"),text(q,"view_id"),t,d,
                    p==null?null:str(p,"path"),p==null?null:str(p,"parent_class"),str(q,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                    integer(b.get(0)),integer(b.get(1)),integer(b.get(2)),integer(b.get(3)),flag(q,"enabled",true),flag(q,"password",false),
                    flag(q,"clickable",false),flag(q,"editable",false),flag(q,"scrollable",false),
                    sel==null?null:(Boolean)sel.get("selected"),sel==null?null:(Boolean)sel.get("checkable"),sel==null?null:(Boolean)sel.get("checked"),dirs));
        }
        Map<String,Object> stats=map(raw.get("collection"));
        need(number(stats,"retained_nodes")==nodes.size()&&number(stats,"pending_nodes_at_stop")==0
                &&number(stats,"child_slots_omitted_by_traversal_limit")==0&&number(stats,"nodes_omitted_by_node_limit")==0
                &&number(stats,"nodes_omitted_by_text_limit")==0&&!flag(raw,"nodes_truncated",true),"actual full source collection required");
        List<Object> b=list(map(raw.get("window")).get("root_bounds"));
        NativeAppEvidence.Frame result=new NativeAppEvidence.Frame(str(f,"task_id"),str(f,"owner_sha256"),str(f,"execution_target_sha256"),
                str(f,"task_authorization_sha256"),str(f,"actual_selection_sha256"),str(raw,"observation_id"),str(raw,"package"),str(f,"background_generation"),
                str(raw,"app_tree_sha256"),str(raw,"observation_state_sha256"),str(raw,"screen_sha256"),str(f,"phone_observation_record_sha256"),
                str(f,"completion_frame_sha256"),integer(f,"display_id"),integer(raw,"window_id"),integer(raw,"rotation"),
                integer(raw,"screen_width"),integer(raw,"screen_height"),integer(b.get(0)),integer(b.get(1)),integer(b.get(2)),integer(b.get(3)),
                number(raw,"captured_elapsed_ms"),false,true,nodes,integer(f,"window_type"),flag(f,"window_metadata_observed",false),owned);
        same(result.evidence(),f,"exact actual full source native Frame replay");return result;
    }
    private static LocalInference.CurrentFrame copiedImage(Path directory,Map<String,Object> config,String pngName,
            NativeAppEvidence.Frame frame,byte[] owner)throws Exception{
        byte[] bytes=read(config,pngName);
        need(MobiMindContract.sha(bytes).equals(frame.screenshotSha),"original full PNG matches this complete frame");
        String leaf=frame.observationId+".png";
        Path file=directory.resolve(leaf);
        Files.write(file,bytes,StandardOpenOption.CREATE_NEW);
        Files.setPosixFilePermissions(file,PosixFilePermissions.fromString("rw-------"));
        return new LocalInference.CurrentFrame(file.toFile(),frame.taskId,frame.ownerSha,frame.observationId,frame.generation,
                frame.packageName,frame.screenshotSha,frame.width,frame.height,frame.displayId,frame.windowId,frame.rotation,
                frame.capturedElapsedMs,owner,()->need(Arrays.equals(bytes,Files.readAllBytes(file)),
                        "historical copied original bytes unchanged; no live phone authority"));
    }
    private static void originalScope(NativeAppEvidence.Frame f,Map<String,Object> session){
        same(f.taskId,session.get("task_id"),"same original task");
        same(f.ownerSha,session.get("owner_sha256"),"same complete instruction digest");
        same(f.targetSha,session.get("execution_target_sha256"),"same execution target");
        same(f.authorizationSha,session.get("authorization_sha256"),"same original authorization");
        same(f.selectionSha,session.get("selection_projection_sha256"),"same actual selected instance");
        same(f.generation,session.get("background_generation"),"same original background generation");
        need(f.displayId==integer(session,"display_id")&&f.displayId>1,"same original nonphysical display");
    }

    /** Replay the original persisted full BFS, not only the retained Frame rows.
     * Small JSON integers are restored to the producer's typed Snapshot ports;
     * recorded clocks/profile serials stay long. No live authority is recreated. */
    private static Object longNumbers(Object value){
        if(value instanceof Integer)return Long.valueOf(((Integer)value).longValue());
        if(value instanceof Map){
            Map<String,Object> out=new java.util.TreeMap<String,Object>();
            for(Map.Entry<String,Object> entry:map(value).entrySet())out.put(entry.getKey(),longNumbers(entry.getValue()));
            return out;
        }
        if(value instanceof List){
            List<Object> out=new ArrayList<Object>();for(Object v:list(value))out.add(longNumbers(v));return out;
        }
        return value;
    }
    private static void intFields(Map<String,Object> value,String fields){
        for(String key:fields.split(" "))value.put(key,Integer.valueOf(integer(value,key)));
    }
    private static Map<String,Object> typedCensus(Map<String,Object> original){
        Map<String,Object> value=map(longNumbers(original));
        intFields(map(value.get("identity")),"display_id window_id rotation width height left top right bottom");
        intFields(map(value.get("window")),"display_id window_id rotation width height left top right bottom");
        intFields(map(value.get("profile_owner")),"profile_user_id profile_full_uid profile_task_id profile_parent_task_id");
        for(Object v:list(value.get("nodes"))){
            Map<String,Object> node=map(v);intFields(node,"children window_id");
            List<Object> old=list(node.get("bounds"));need(old.size()==4,"four original full-census bounds");
            List<Integer> bounds=new ArrayList<Integer>();for(Object b:old)bounds.add(Integer.valueOf(integer(b)));
            node.put("bounds",bounds);
        }
        same(value,original,"typed full census must preserve every canonical value");return value;
    }
    private static void retainedProjection(Map<String,Object> raw,Map<String,Object> graph){
        Map<String,Map<String,Object>> nodes=new java.util.TreeMap<String,Map<String,Object>>();
        for(Object value:list(graph.get("nodes"))){
            Map<String,Object> row=map(value);need(nodes.put(str(row,"path"),row)==null,"unique full census path");
        }
        List<Object> retained=list(raw.get("nodes"));
        need(retained.size()==number(graph,"retained"),"full census and retained count");
        Set<String> seen=new TreeSet<String>();
        for(Object value:retained){
            Map<String,Object> row=map(value),position=map(row.get("native_tree_position"));
            String path=str(position,"path");need(seen.add(path)&&nodes.containsKey(path),"unique retained full census path");
            Map<String,Object> full=nodes.get(path),selection=map(row.get("native_selection_state"));
            same(row.get("bounds"),full.get("bounds"),"full census retained bounds");
            same(row.get("package"),full.get("package"),"full census retained package");
            same(row.get("class_name"),full.get("class"),"full census retained class");
            same(position.get("parent_class"),full.get("parent_class"),"full census retained parent");
            // Ctrip uses the original readGraph 96-UTF16 text/description/view-id
            // bound; full census preserves the complete raw values.
            for(String key:Arrays.asList("text","description","view_id"))
                same(text(row,key),PixelNativeCensusEvidence.retainedValue(text(full,key),96),
                        "original retained text projection "+key);
            for(String key:Arrays.asList("enabled","password","clickable","editable","scrollable"))
                need(flag(row,key,"enabled".equals(key))==flag(full,key,"enabled".equals(key)),
                        "full census retained flag "+key);
            for(String key:Arrays.asList("selected","checkable","checked"))
                same(selection.get(key),full.get(key),"full census retained selection "+key);
            need(full.get("ref_signature_sha256") instanceof String,"retained full node signature required");
            String label=text(row,"text");if(label.trim().isEmpty())label=text(row,"description");
            if(label.trim().isEmpty()&&"derived".equals(row.get("child_text_status"))&&!flag(row,"child_text_truncated",false))
                label=text(row,"child_text");
            same(ObservedTargetLabels.project(label),full.get("label"),"original retained label projection");
        }
        for(Map<String,Object> row:nodes.values())if(row.get("ref_signature_sha256")!=null)
            need(seen.contains(str(row,"path")),"original retained node missing from full census projection");
    }
    private static Map<String,Object> completeCensus(Map<String,Object> config,String name,String pngName,
            Map<String,Object> original,NativeAppEvidence.Frame f,ProfileTarget target,NativeAppGoal goal)throws Exception{
        need(config.containsKey(name),"complete original pixels census required: "+name);
        byte[] bytes=read(config,name),png=read(config,pngName);
        Map<String,Object> census=map(longNumbers(json(bytes))),raw=map(longNumbers(original));
        need("pixels".equals(raw.get("capture_kind"))&&!flag(raw,"nodes_truncated",true),"full census requires original complete pixels");
        Map<String,Object> summary=map(raw.get("pixels_native_census"));
        need((f.observationId+"-pixels-native-census.json").equals(summary.get("receipt_file"))
                &&number(summary,"receipt_bytes")==bytes.length
                &&MobiMindContract.sha(bytes).equals(summary.get("receipt_sha256")),"whole original full-census reference");
        need(MobiMindContract.sha(png).equals(f.screenshotSha),"whole original full-census PNG");
        Map<String,Object> bg=map(raw.get("background_session")),actualWindow=map(bg.get("actual_profile_window"));
        same(window(actualWindow,target).evidence(),f.profileWindow.evidence(),"full census original profile window");
        same(ProfileTarget.fromWire(str(bg,"profile_target_wire")).evidence(),target.evidence(),"full census original target");
        same(bg.get("allowed_packages"),Arrays.asList(goal.packageName),"full census single allowed package");
        need(goal.packageName.equals(bg.get("bootstrap_package"))&&!flag(bg,"main_display_fallback",true),
                "full census no physical fallback");
        Map<String,Object> graph=typedCensus(map(census.get("census")));
        PixelNativeCensusEvidence.Png fullPng=PixelNativeCensusEvidence.readPng(
                new java.io.ByteArrayInputStream(png),f.width,f.height);
        PixelNativeCensusEvidence replayed=PixelNativeCensusEvidence.fromCapturedGraph(graph,f.observationId,
                f.capturedElapsedMs,str(census,"installed_set_sha256"),fullPng,map(census.get("capture_stages")))
                .withPersistedReceipt(bytes);
        same(replayed.completeReceipt(),census,"entire original full-census producer bytes");
        same(replayed.summary(),summary,"complete original full-census summary");
        Map<String,Object> published=new java.util.TreeMap<String,Object>();
        for(String key:Arrays.asList("observation_id","package","captured_elapsed_ms","app_tree_sha256",
                "observation_state_sha256","screen_sha256","window_id","rotation"))published.put(key,raw.get(key));
        published.put("owner_sha256",f.ownerSha);published.put("background_generation",f.generation);
        published.put("display_id",f.displayId);published.put("width",f.width);published.put("height",f.height);
        published.put("left",f.left);published.put("top",f.top);published.put("right",f.right);published.put("bottom",f.bottom);
        Map<String,Object> originalWindow=new LinkedHashMap<String,Object>(actualWindow);
        originalWindow.remove("accessibility_task_id_source");published.put("profile_window",originalWindow);
        intFields(published,"display_id window_id rotation width height left top right bottom");
        replayed.requirePublished(published,map(raw.get("capture")),integer(map(raw.get("collection")),"visited_nodes"),f.nodes.size());
        Map<String,Object> binding=map(census.get("binding")),encoded=f.evidence();
        for(String key:Arrays.asList("task_id","owner_sha256","execution_target_sha256","task_authorization_sha256",
                "actual_selection_sha256","background_generation","display_id","window_id","rotation"))
            same(binding.get(key),encoded.get(key),"full census original Frame scope "+key);
        same(binding.get("native_goal_sha256"),goal.contractSha256,"full census complete owner goal");
        retainedProjection(raw,graph);
        Map<String,Object> result=new LinkedHashMap<String,Object>();
        result.put("receipt_sha256",MobiMindContract.sha(bytes));result.put("receipt_bytes",bytes.length);
        result.put("complete_nodes",list(graph.get("nodes")).size());result.put("retained_nodes",f.nodes.size());
        result.put("snapshot_sha256",census.get("snapshot_sha256"));
        result.put("original_producer_and_projection_replayed",true);result.put("grants_dispatch_authority",false);
        return result;
    }

    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    private static void test(String name,boolean ok){
        need(ok,name);Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);row.put("passed",true);cases.add(row);
    }
    private static String proposal(NativeCalendarDateEnvelope e,String days){
        return "{\"reason\":\"读取日期\",\"action\":\"calendar.read_days\",\"observation_id\":\""+e.facts.observationId
            +"\",\"package\":\""+NativeAppGoal.CTRIP_PACKAGE+"\",\"goal_sha256\":\""+e.goal.contractSha256
            +"\",\"screen_sha256\":\""+e.pngSha256+"\",\"visible_days\":\""+days+"\"}";
    }
    private static String refusal(String raw,NativeCalendarDateEnvelope e)throws Exception{
        try{NativeCalendarDateIntent.parse(raw,e);return null;}
        catch(ActionDecision.InvalidActionException expected){return expected.getMessage();}
    }

    public static void main(String[] args)throws Exception{
        need(args.length==2,"config and fresh independent output directory required");
        Map<String,Object> config=json(Files.readAllBytes(Paths.get(args[0])));
        Path out=Paths.get(args[1]);Files.createDirectory(out);
        String mode=str(config,"mode");need("visible-days".equals(mode),"closed replay mode");
        Map<String,Object> raw=json(read(config,"source_frame")),offer=json(read(config,"offer"));
        Map<String,Object> session=json(read(config,"session"));
        byte[] owner=read(config,"owner");String instruction=new String(owner,StandardCharsets.UTF_8);
        Map<String,Object> envelope=map(offer.get("source"));
        Map<String,Object> published=map(envelope.get("model_input_projection"));
        need("hepta.native-calendar-session-offer.v1".equals(offer.get("schema"))&&published!=null,
                "actual original projected calendar offer required");
        NativeAppGoal goal=NativeAppGoal.parse(instruction,NativeAppGoal.CTRIP_PACKAGE);
        same(goal.evidence(),session.get("goal"),"complete original goal semantics");
        need(MobiMindContract.sha(owner).equals(str(session,"owner_sha256")),"complete exact task owner bytes");
        ProfileTarget target=ProfileTarget.fromWire(str(map(raw.get("background_session")),"profile_target_wire"));
        same(target.evidence(),session.get("profile_target"),"same original installed target");
        NativeAppEvidence.Frame f=frame(raw,map(envelope.get("source_frame")),target);
        originalScope(f,session);
        same(offer.get("task_id"),f.taskId,"original offer task");
        same(offer.get("requested_departure_date"),goal.departureDate.toString(),"original requested date");
        need(f.sourceRecordSha.equals(str(map(config.get("source_frame")),"sha256")),"complete raw frame byte binding");
        Map<String,Object> sourceCensus=completeCensus(config,"source_census","source_png",raw,f,target,goal);
        same(published.get("source_file_name"),f.observationId+".png","exact durable source basename");
        same(published.get("model_file_name"),"native-calendar-model-"+f.observationId+".png","exact durable model basename");
        final byte[] model=read(config,"model_png");
        final NativeCalendarDateBitmap decoder=new NativeCalendarDateBitmap();
        NativeCalendarDateProjection.Codec exactActualEncoding=new NativeCalendarDateProjection.Codec(){
            public NativeCalendarDateProjection.Pixels decode(byte[] png)throws Exception{return decoder.decode(png);}
            public byte[] encode(NativeCalendarDateProjection.Pixels pixels)throws Exception{
                need(pixels.same(decoder.decode(model)),"collected crop preserves every actual source ROI pixel");
                return model.clone();
            }
        };
        long offered=number(offer,"offered_elapsed_ms");
        need(offered<number(offer,"original_task_deadline_elapsed_ms"),"original offer within task deadline");
        LocalRuntimeConfig runtime=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
        LocalInference.CurrentFrame image=copiedImage(out,config,"source_png",f,owner);
        NativeCalendarDateEnvelope source=NativeCalendarDateEnvelope.capture(goal,f,image,target,runtime,()->offered)
                .projectForModel(exactActualEncoding,()->offered);
        same(source.evidence(),envelope,"complete original projected envelope and fingerprint replay");
        same(source.projection.evidence(),published,"complete projection geometry and file identities");
        need(Arrays.equals(model,Files.readAllBytes(source.modelImage().image.toPath())),"same original collected crop encoding");
        long admitted=number(offer,"source_admitted_elapsed_ms");
        need(admitted>=offered&&admitted>=f.capturedElapsedMs&&admitted-f.capturedElapsedMs<=NativeCalendarDateEnvelope.FRESH_CAPTURE_MS,
                "actual082 first source admission within unchanged two seconds");
        need(number(offer,"source_admission_max_age_ms")==NativeCalendarDateEnvelope.FRESH_CAPTURE_MS
                &&Boolean.TRUE.equals(offer.get("source_admission_is_not_current_input_authority"))
                &&admitted<number(offer,"original_task_deadline_elapsed_ms"),"actual source admission is historical, not input authority");

        NativeCalendarDateProtocol protocol=new NativeCalendarDateProtocol(source);
        Map<String,Object> prompt=source.modelPromptEvidence();
        Map<String,Object> fullPrompt=CalendarPromptHost.prompt(f.taskId,f.ownerSha,goal.contractSha256,source).toMap();
        String promptJson=new JSONObject(fullPrompt).toString();
        test("original_full_source_and_crop_replayed_without_rescaling",Arrays.equals(model,Files.readAllBytes(source.modelImage().image.toPath())));
        test("actual_source_admission_1788ms_preserved",admitted-f.capturedElapsedMs==1788);
        test("model_does_not_receive_original_instruction_goal_date_or_prior_date",
                !fullPrompt.containsKey("original_instruction")&&!fullPrompt.containsKey("goal")&&!fullPrompt.containsKey("prior_form_date")
                &&!promptJson.contains("\"requested_departure_date\"")&&!promptJson.contains("\"date\"")
                &&!promptJson.contains(goal.departureDate.toString())&&!promptJson.contains(instruction));
        test("model_does_not_receive_candidate_order_or_source_coordinates",
                !promptJson.contains("\"candidate_cells\"")&&!promptJson.contains("\"source_rect\"")
                &&!promptJson.contains("\"screen_bounds\"")&&!promptJson.contains("\"screen_y_equals_model_y_plus\""));
        test("all_actual_two_rows_and_seven_columns_remain",integer(prompt,"transcription_rows")==2&&integer(prompt,"columns_per_week")==7
                &&source.projection.modelCellCandidates().size()==14);
        test("grammar_does_not_force_target_date_or_one_rectangle",!protocol.grammar.contains(goal.departureDate.toString())
                &&!protocol.grammar.contains("model-cell")&&!protocol.grammar.contains("pixel-int"));
        String oldRaw=new String(read(config,"model_raw"),StandardCharsets.UTF_8);
        Map<String,Object> old=ActionDecision.strictFields(oldRaw);
        test("actual082_selected_first_gray22_rectangle_preserved",Integer.valueOf(15).equals(old.get("left"))
                &&Integer.valueOf(120).equals(old.get("top"))&&Integer.valueOf(185).equals(old.get("right"))
                &&Integer.valueOf(273).equals(old.get("bottom"))&&goal.departureDate.toString().equals(old.get("date")));
        String oldRefusal=refusal(oldRaw,source);
        test("old_forced_date_and_rectangle_is_not_transcription",oldRefusal!=null);
        // Only this model reading is synthetic: the immutable source/census/PNG
        // are real 082 artifacts. It does not assert a new phone model outcome.
        String days="22,23,24,25,26,27,28;29,30,0,0,0,0,0";
        String good=proposal(source,days);
        NativeCalendarDateIntent intent=NativeCalendarDateIntent.parse(good,source);
        test("unique_read_target_maps_to_second_row_second_column",intent.modelTargetIndex.intValue()==8
                &&intent.modelCell.same(new NativeCalendarDateIntent.Rect(186,288,356,441)));
        test("private_original_transform_retained",intent.cell.same(new NativeCalendarDateIntent.Rect(186,796,356,949))
                &&source.projection.sourceRect.top==508);
        test("model_reading_still_not_date_or_dispatch_evidence",
                Boolean.FALSE.equals(intent.evidence().get("visible_day_semantics_independently_verified"))
                &&Boolean.FALSE.equals(intent.evidence().get("grants_dispatch_authority"))
                &&Boolean.TRUE.equals(intent.evidence().get("cell_is_model_grounding_claim")));
        String[][] invalid={
            {"all_zero","0,0,0,0,0,0,0;0,0,0,0,0,0,0"},
            {"unknown_target","22,23,24,25,26,27,28;29,0,0,0,0,0,0"},
            {"duplicate_target","22,23,24,25,26,27,28;29,30,30,0,0,0,0"},
            {"reverse_order","28,27,26,25,24,23,22;29,30,0,0,0,0,0"},
            {"answer_at_first_slot","30,23,24,25,26,27,28;29,0,0,0,0,0,0"},
            {"neighbor_month_day31","22,23,24,25,26,27,28;29,30,31,0,0,0,0"},
            {"seven_slots_missing_one","22,23,24,25,26,27;29,30,0,0,0,0,0"},
            {"missing_row","22,23,24,25,26,27,28"},
            {"extra_row","22,23,24,25,26,27,28;29,30,0,0,0,0,0;0,0,0,0,0,0,0"},
            {"out_of_range","22,23,24,25,26,27,28;29,32,0,0,0,0,0"},
            {"negative","22,23,24,25,26,27,28;29,-30,0,0,0,0,0"},
            {"leading_zero","22,23,24,25,26,27,28;29,030,0,0,0,0,0"},
            {"fraction","22,23,24,25,26,27,28;29,30.0,0,0,0,0,0"},
            {"whitespace","22,23,24,25,26,27,28;29, 30,0,0,0,0,0"}
        };
        for(String[] row:invalid)test("reject_"+row[0],refusal(proposal(source,row[1]),source)!=null);
        test("unknown_non_target_remains_unknown",NativeCalendarDateIntent.parse(
                proposal(source,"22,0,24,25,26,27,28;29,30,0,0,0,0,0"),source).modelTargetIndex.intValue()==8);
        test("wrong_observation_refused",refusal(good.replace(source.facts.observationId,"00000000000000000000000000000000"),source)!=null);
        test("wrong_goal_refused",refusal(good.replace(source.goal.contractSha256,new String(new char[64]).replace('\0','0')),source)!=null);
        test("wrong_source_png_refused",refusal(good.replace(source.pngSha256,new String(new char[64]).replace('\0','0')),source)!=null);
        test("forced_date_extra_field_refused",refusal(good.substring(0,good.length()-1)+",\"date\":\"2026-11-30\"}",source)!=null);
        test("model_rectangle_extra_field_refused",refusal(good.substring(0,good.length()-1)+",\"left\":15}",source)!=null);
        test("old_action_name_refused",refusal(good.replace("calendar.read_days","calendar.select_date"),source)!=null);
        long syntheticCompleted=admitted+100L,syntheticDeadline=syntheticCompleted+NativeCalendarDateProtocol.ACTION_MS;
        boolean rejected=false;
        try{protocol.propose(oldRaw,"00000000000000000000000000000001",syntheticCompleted,syntheticDeadline,number(offer,"original_task_deadline_elapsed_ms"));}
        catch(ActionDecision.InvalidActionException expected){rejected=true;}
        test("bad_original_proposal_consumes_protocol",rejected&&protocol.closed());
        rejected=false;
        try{protocol.propose(good,"00000000000000000000000000000002",syntheticCompleted,syntheticDeadline,number(offer,"original_task_deadline_elapsed_ms"));}
        catch(IllegalArgumentException expected){rejected=true;}
        test("no_formatting_or_model_repair",rejected);
        NativeCalendarDateProtocol freshProtocol=new NativeCalendarDateProtocol(source);
        NativeCalendarDateIntent accepted=freshProtocol.propose(good,"00000000000000000000000000000003",syntheticCompleted,
                syntheticDeadline,number(offer,"original_task_deadline_elapsed_ms"));
        test("actual_protocol_accepts_only_untrusted_transcription_not_effect",accepted.modelTargetIndex.intValue()==8&&!freshProtocol.consumed());
        Map<String,Object> result=new LinkedHashMap<String,Object>();
        result.put("schema","hepta.calendar083.visible-days-host.v1");result.put("all_pass",true);result.put("checks",checks);
        result.put("case_count",cases.size());result.put("cases",cases);result.put("task_id",f.taskId);
        result.put("actual_source_full_census",sourceCensus);result.put("projection",source.projection.evidence());
        result.put("model_prompt",fullPrompt);result.put("grammar",protocol.grammar);result.put("synthetic_good_raw",good);
        result.put("synthetic_good_intent",intent.evidence());result.put("original_raw_refusal",oldRefusal);
        result.put("actual_source_admission_age_ms",admitted-f.capturedElapsedMs);
        result.put("actual_source_and_crop_pngs_used",true);result.put("synthetic_model_transcription",true);
        result.put("synthetic_lifecycle_authority",true);result.put("actual_native_model_reexecuted",false);
        result.put("phone_operations",0);result.put("grants_dispatch_authority",false);result.put("date_selection_verified",false);
        Files.write(out.resolve("RESULT.json"),new JSONObject(result).toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject(result).toString());
    }
}
