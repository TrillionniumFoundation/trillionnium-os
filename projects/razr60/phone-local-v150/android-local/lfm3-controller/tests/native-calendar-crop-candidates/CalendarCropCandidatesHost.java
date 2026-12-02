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
public final class CalendarCropCandidatesHost {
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
    public static void main(String[] args)throws Exception{
        need(args.length==2,"config and fresh independent output directory required");
        Map<String,Object> config=json(Files.readAllBytes(Paths.get(args[0])));
        Path out=Paths.get(args[1]);Files.createDirectory(out);
        String mode=str(config,"mode");need("candidates".equals(mode),"closed replay mode");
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
                "actual081 first source admission within unchanged two seconds");
        need(number(offer,"source_admission_max_age_ms")==NativeCalendarDateEnvelope.FRESH_CAPTURE_MS
                &&Boolean.TRUE.equals(offer.get("source_admission_is_not_current_input_authority"))
                &&admitted<number(offer,"original_task_deadline_elapsed_ms"),"actual source admission is historical, not input authority");
        NativeCalendarDateProtocol protocol=new NativeCalendarDateProtocol(source);
        Map<String,Object> prompt=source.modelPromptEvidence();
        String promptJson=new JSONObject(prompt).toString();
        need(!promptJson.contains("\"source_rect\"")&&!promptJson.contains("\"screen_bounds\"")
                &&!promptJson.contains("\"screen_y_equals_model_y_plus\""),"model prompt exposes only crop coordinates");
        List<NativeCalendarDateIntent.Rect> candidates=source.projection.modelCellCandidates();
        need(candidates.size()==14,"actual two observed weeks yield fourteen geometry choices");
        List<Map<String,Object>> generated=new ArrayList<Map<String,Object>>();
        String oldRaw=new String(read(config,"model_raw"),StandardCharsets.UTF_8);
        int coordinateStart=oldRaw.indexOf(",\"left\":");
        need(coordinateStart>0&&coordinateStart==oldRaw.lastIndexOf(",\"left\":"),"complete actual raw prefix preserved");
        String fixed=oldRaw.substring(0,coordinateStart);
        String gridHead="{\"reason\":\"读取日期\",\"action\":\"calendar.read_days\",\"observation_id\":\""+f.observationId
                +"\",\"package\":\""+NativeAppGoal.CTRIP_PACKAGE+"\",\"goal_sha256\":\""+goal.contractSha256
                +"\",\"screen_sha256\":\""+source.pngSha256+"\"";
        for(int i=0;i<candidates.size();i++){
            NativeCalendarDateIntent.Rect c=candidates.get(i);
            String legacy=fixed+",\"left\":"+c.left+",\"top\":"+c.top+",\"right\":"+c.right+",\"bottom\":"+c.bottom+"}";
            boolean legacyRejected=false;try{NativeCalendarDateIntent.parse(legacy,source);}
            catch(ActionDecision.InvalidActionException expected){legacyRejected=true;}
            need(legacyRejected,"old coordinate-only proposal cannot authorize the projected transcription route");
            StringBuilder days=new StringBuilder();
            for(int slot=0;slot<candidates.size();slot++){
                if(slot>0)days.append(slot%7==0?';':',');
                days.append(slot==i?goal.departureDate.getDayOfMonth():0);
            }
            String proposed=gridHead+",\"visible_days\":\""+days+"\"}";
            NativeCalendarDateIntent intent=NativeCalendarDateIntent.parse(proposed,source);
            need(intent.modelCell.same(c)&&intent.cell.left==c.left+source.projection.sourceRect.left
                    &&intent.cell.top==c.top+source.projection.sourceRect.top
                    &&intent.cell.right==c.right+source.projection.sourceRect.left
                    &&intent.cell.bottom==c.bottom+source.projection.sourceRect.top,"candidate uses unchanged private 1:1 transform");
            Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("index",i);row.put("raw",proposed);
            row.put("model_bounds",c.evidence());row.put("legacy_raw",legacy);row.put("legacy_rejected",legacyRejected);row.put("intent",intent.evidence());generated.add(row);
        }
        String refusal=null;
        try{NativeCalendarDateIntent.parse(oldRaw,source);}
        catch(ActionDecision.InvalidActionException expected){refusal=expected.getMessage();}
        need("exact calendar visible-day transcription fields required".equals(refusal),"actual old rectangle is rejected by the explicit current transcription contract");
        // These are explicit host lifecycle ports, not a recreated native callback.
        long syntheticCompleted=admitted+100L,syntheticDeadline=syntheticCompleted+NativeCalendarDateProtocol.ACTION_MS;
        boolean refused=false;
        try{protocol.propose(oldRaw,"00000000000000000000000000000001",syntheticCompleted,syntheticDeadline,number(offer,"original_task_deadline_elapsed_ms"));}
        catch(ActionDecision.InvalidActionException expected){refused=true;}
        need(refused&&protocol.closed(),"refused original proposal closes the actual production protocol");
        refused=false;
        try{protocol.propose(str(generated.get(0),"raw"),"00000000000000000000000000000002",syntheticCompleted,syntheticDeadline,number(offer,"original_task_deadline_elapsed_ms"));}
        catch(IllegalArgumentException expected){refused=true;}
        need(refused,"failed proposal cannot regain model slot");
        Map<String,Object> result=new LinkedHashMap<String,Object>();
        result.put("schema","hepta.calendar-crop-candidates.host-production.v2");
        result.put("all_pass",true);result.put("checks",checks);result.put("task_id",f.taskId);
        result.put("actual_source_full_census",sourceCensus);result.put("projection",source.projection.evidence());
        result.put("model_prompt",prompt);result.put("grammar",protocol.grammar);
        result.put("candidate_proposals",generated);result.put("original_raw_refusal",refusal);
        result.put("actual_source_admission_age_ms",admitted-f.capturedElapsedMs);
        result.put("actual_source_and_crop_pngs_used",true);result.put("synthetic_model_proposals",true);
        result.put("synthetic_lifecycle_authority",true);result.put("synthetic_visible_day_transcription",true);result.put("legacy_all_coordinate_proposals_rejected",true);result.put("actual_native_model_reexecuted",false);
        result.put("phone_operations",0);result.put("grants_dispatch_authority",false);result.put("date_selection_verified",false);
        Files.write(out.resolve("RESULT.json"),new JSONObject(result).toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject(result).toString());
    }
}
