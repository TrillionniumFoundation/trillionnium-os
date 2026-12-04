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
public final class ActualCalendarProjectionReplay {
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
    public static void main(String[] args)throws Exception{
        Path configFile=Paths.get(args[0]),out=Paths.get(args[1]);Files.createDirectory(out);
        Map<String,Object> config=json(Files.readAllBytes(configFile));
        Map<String,Object> a=json(read(config,"source_frame")),b=json(read(config,"fresh_frame")),page=json(read(config,"source_page"));
        Map<String,Object> binding=json(read(config,"binding")),ownerRecord=json(read(config,"owner"));
        Map<String,Object> registration=json(read(config,"model_registration"));String rawModel=new String(read(config,"model_raw"),StandardCharsets.UTF_8);
        byte[] apng=read(config,"source_png"),bpng=read(config,"fresh_png");String owner=str(ownerRecord,"instruction");
        ProfileTarget target=ProfileTarget.fromWire(str(map(a.get("background_session")),"profile_target_wire"));
        same(target.evidence(),binding.get("profile_target"),"same captured installed profile target");
        NativeAppGoal goal=NativeAppGoal.parse(owner,NativeAppGoal.CTRIP_PACKAGE);same(goal.evidence(),binding.get("goal"),"same complete original user goal");
        NativeAppEvidence.Frame f=frame(a,map(page.get("frame")),target);
        need(f.sourceRecordSha.equals(str(map(config.get("source_frame")),"sha256")),"source Frame names these exact original observation bytes");
        same(NativeCtripFlightPage.inspect(goal,f).evidence(),page.get("provider"),"same actual calendar provider replay");
        need(MobiMindContract.sha(apng).equals(f.screenshotSha)&&MobiMindContract.sha(bpng).equals(str(b,"screen_sha256")),"both actual PNG byte bindings");
        same(a.get("nodes"),b.get("nodes"),"all original AX node fields are exactly equal");
        same(a.get("window"),b.get("window"),"original full window facts are equal");
        for(String key:Arrays.asList("screen_width","screen_height","rotation","window_id","package","app_tree_sha256","observation_state_sha256"))
            same(a.get(key),b.get(key),"same actual frame field "+key);
        same(map(a.get("background_session")).get("profile_target_wire"),map(b.get("background_session")).get("profile_target_wire"),"same exact profile wire");
        WindowOwnership freshOwner=window(map(map(b.get("background_session")).get("actual_profile_window")),target);
        need(NativeAppEvidence.sameProfileOwner(f.profileWindow,freshOwner),"same actual owned task/UID/window lineage");
        freshOwner.requireMatches(target,str(map(b.get("background_session")),"generation"),integer(map(b.get("window")),"display_id"),
                integer(b,"window_id"),freshOwner.taskId,number(b,"captured_elapsed_ms")+10);
        need(number(b,"captured_elapsed_ms")>=number(registration,"model_received_elapsed_ms"),"actual new capture follows actual model receipt");
        Path sourceCopy=out.resolve(Paths.get(str(map(config.get("source_png")),"path")).getFileName());Files.write(sourceCopy,apng,StandardOpenOption.CREATE_NEW);
        Files.setPosixFilePermissions(sourceCopy,PosixFilePermissions.fromString("rw-------"));
        LocalInference.CurrentFrame image=new LocalInference.CurrentFrame(sourceCopy.toFile(),f.taskId,f.ownerSha,f.observationId,f.generation,f.packageName,
                f.screenshotSha,f.width,f.height,f.displayId,f.windowId,f.rotation,f.capturedElapsedMs,owner.getBytes(StandardCharsets.UTF_8),()->{
                    need(Arrays.equals(apng,Files.readAllBytes(sourceCopy)),"offline copied original bytes unchanged");});
        NativeCalendarDateEnvelope full=NativeCalendarDateEnvelope.capture(goal,f,image,target,new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),()->f.capturedElapsedMs+10);
        NativeCalendarDateEnvelope projected=full.projectForModel(new NativeCalendarDateBitmap(),()->f.capturedElapsedMs+10);
        NativeCalendarDateBitmap codec=new NativeCalendarDateBitmap();
        NativeCalendarDateProjection.Pixels sourcePixels=codec.decode(apng),freshPixels=codec.decode(bpng);
        NativeCalendarDateProjection.Pixels protectedSource=sourcePixels.crop(projected.projection.sourceRect),protectedFresh=freshPixels.crop(projected.projection.sourceRect);
        need(protectedSource.same(protectedFresh),"every actual month-title and target-month pixel is identical");
        need(protectedSource.same(codec.decode(Files.readAllBytes(projected.modelImage().image.toPath()))),"actual generated model image is exact original ROI");
        int[] ax=sourcePixels.copyArgb(),bx=freshPixels.copyArgb();long changed=0,inside=0;
        NativeCalendarDateIntent.Rect roi=projected.projection.sourceRect;
        for(int at=0;at<ax.length;at++)if(ax[at]!=bx[at]){changed++;int x=at%sourcePixels.width,y=at/sourcePixels.width;
            if(x>=roi.left&&x<roi.right&&y>=roi.top&&y<roi.bottom)inside++;}
        need(changed>0&&inside==0,"actual visual changes are wholly outside protected ROI");
        Map<String,Object> oldIntent=map(registration.get("intent"));same(oldIntent.get("cell"),full.monthRegion.evidence(),"actual old model proposed the complete month region");
        boolean projectedRejected=false,fullRejected=false;
        try{NativeCalendarDateIntent.parse(rawModel,projected);}catch(ActionDecision.InvalidActionException refused){projectedRejected=true;}
        try{NativeCalendarDateIntent.parse(rawModel,full);}catch(ActionDecision.InvalidActionException refused){fullRejected=true;}
        need(projectedRejected&&fullRejected,"actual whole-month raw output remains rejected in both coordinate modes");
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("schema","hepta.actual-calendar-projection-replay.v1");result.put("all_pass",true);
        result.put("checks",checks);result.put("task_id",f.taskId);result.put("source_nodes",list(a.get("nodes")).size());result.put("fresh_nodes",list(b.get("nodes")).size());
        result.put("full_png_bytes_identical",Arrays.equals(apng,bpng));result.put("changed_full_frame_pixels",changed);result.put("changed_protected_pixels",inside);
        result.put("projection",projected.projection.evidence());result.put("actual_model_whole_month_output_rejected",true);
        result.put("actual_source_frame_provider_and_profile_replayed",true);result.put("actual_fresh_tree_and_profile_replayed",true);
        result.put("actual_fresh_envelope_completion_hash_available",false);result.put("full_fresh_protocol_or_currentness_qualified",false);
        result.put("host_currentness_and_clock_are_offline_only",true);result.put("phone_operations",0);result.put("model_runs",0);
        result.put("original_phone_task_remains_failed",true);result.put("input_permit_issued",false);result.put("date_or_business_verified",false);
        Files.write(out.resolve("RESULT.json"),new JSONObject(result).toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject(result).toString());
    }
}
