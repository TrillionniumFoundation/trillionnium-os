package org.trillionnium.hepta.local;

import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Read-only semantic attribution of an already returned General v8 click.
 * Called only by the original live Run, after the authenticated dispatcher.
 * These JSON checks confer no input authority and create no AX action receipt.
 * Full-display screenshot pixels and getBoundsInScreen share display coordinates;
 * the actual root channel must confirm that same pixel-centre point and window. */
final class GeneralAppVisualActionMapping {
    private GeneralAppVisualActionMapping(){}

    /** Return the one actual clickable AX node under the point, or null if the
     * graph gives no unique semantic target. Never use OCR/model text as a node. */
    static JSONObject uniqueClick(JSONObject before,JSONObject returned)throws Exception {
        need(before!=null&&returned!=null&&"hepta.general-app-observation.v1".equals(before.optString("schema"))
                &&truth(before,"complete")&&truth(before,"image_captured")
                &&"hepta.general-app-action-attempt.v1".equals(returned.optString("schema"))
                &&"general_app_visual_v8".equals(returned.optString("input_route"))&&"click".equals(returned.optString("action"))
                &&truth(returned,"accepted")&&truth(returned,"dispatch_attempted")&&falsity(returned,"physical_input")
                &&falsity(returned,"replay_allowed")&&!returned.has("error")
                &&returned.has("node_id")&&returned.isNull("node_id")&&returned.has("node_path")&&returned.isNull("node_path"),"VISUAL_SEMANTIC_ACTUAL_RETURN");
        same(before,returned,"task_id","owner_sha256","generation","authorization_sha256","target_sha256",
                "observation_id","graph_sha256","window_set_sha256","display_id","window_id","task_id_android");
        need(integer(before,"display_id")>1&&hex(before.optString("observation_id"),32)
                &&uuid(returned.optString("attempt_id"))&&hex(returned.optString("model_run_id"),32),"VISUAL_SEMANTIC_SOURCE_ID");

        JSONObject source=returned.getJSONObject("visual_source"),original=before.getJSONObject("visual_input");
        need("hepta.general-app-owned-visual-input.v1".equals(source.optString("schema"))
                &&"hepta.general-app-owned-visual-input.v1".equals(original.optString("schema")),"VISUAL_SEMANTIC_IMAGE_SOURCE");
        same(before,source,"task_id","generation","owner_sha256","target_sha256","observation_id","graph_sha256",
                "window_set_sha256","display_id","window_id","task_id_android");
        same(original,source,"task_id","generation","owner_sha256","target_sha256","observation_id","graph_sha256",
                "window_set_sha256","display_id","window_id","task_id_android","width","height","rotation",
                "image_sha256","pixels_sha256","capture_requested_elapsed_ms","callback_elapsed_ms","persisted_elapsed_ms");
        same(returned,source,"image_sha256","pixels_sha256");
        for(JSONObject s:new JSONObject[]{original,source})need(truth(s,"full_display_image")&&falsity(s,"cropped")&&falsity(s,"resized")
                &&truth(s,"complete_graph_rechecked_after_png")&&truth(s,"window_owner_rechecked_after_png")
                &&truth(s,"capture_callback_drained")&&falsity(s,"physical_display_input")
                &&"AccessibilityService.takeScreenshot(owned_display_id)".equals(s.optString("capture_api")),"VISUAL_SEMANTIC_UNTRANSFORMED_IMAGE");
        int width=integer(source,"width"),height=integer(source,"height"),rotation=integer(source,"rotation");
        int x=integer(returned,"x"),y=integer(returned,"y");
        need(width>0&&height>0&&width<=8192&&height<=8192&&(long)width*height<=16777216L&&rotation>=0&&rotation<=3
                &&x>=0&&y>=0&&x<width&&y<height&&hex(source.optString("image_sha256"),64)
                &&hex(source.optString("pixels_sha256"),64),"VISUAL_SEMANTIC_PIXEL_GEOMETRY");

        JSONObject fresh=returned.getJSONObject("fresh_visual"),root=returned.getJSONObject("root_visual_receipt");
        JSONObject input=root.getJSONObject("general_app_visual_input"),prepared=input.getJSONObject("prepared_read");
        JSONObject finalRead=returned.getJSONObject("final_input_read"),channel=input.getJSONObject("channel_binding");
        need("hepta.general-app-fresh-visual-input.v1".equals(fresh.optString("schema"))
                &&truth(fresh,"different_real_capture")&&truth(fresh,"full_image_pixels_equal")
                &&source.getString("observation_id").equals(fresh.getString("source_observation_id"))
                &&source.getString("image_sha256").equals(fresh.getString("source_image_sha256"))
                &&source.getString("pixels_sha256").equals(fresh.getString("source_pixels_sha256"))
                &&source.getString("pixels_sha256").equals(fresh.getString("fresh_pixels_sha256"))
                &&hex(fresh.optString("fresh_observation_id"),32)&&hex(fresh.optString("fresh_image_sha256"),64)
                &&!source.getString("observation_id").equals(fresh.getString("fresh_observation_id")),"VISUAL_SEMANTIC_FRESH_IMAGE");
        same(source,fresh,"display_id","window_id","width","height","rotation");
        need(truth(root,"ok")&&"ACTIVE".equals(root.optString("state"))&&truth(root,"profile_current_identity_verified")
                &&falsity(root,"public_scope_admission_retired")&&falsity(root,"public_scope_closing")
                &&"hepta.general-app-visual-input.v1".equals(input.optString("schema"))
                &&"general_app_visual_click".equals(input.optString("operation"))
                &&integer(input,"input_protocol_version")==8&&truth(input,"accepted")&&truth(input,"attempt_consumed")
                &&falsity(input,"physical_input")&&falsity(input,"replay_allowed")
                &&"pair_returned_and_task_observed".equals(input.optString("phase"))
                &&hex(root.optString("display_scope_sha256"),64),"VISUAL_SEMANTIC_ROOT_RETURN");
        same(before,root,"generation","display_id");same(root,input,"request_id","display_scope_sha256");
        need(before.getString("task_id").equals(input.getString("owner_task_id")),"VISUAL_SEMANTIC_ROOT_TASK");
        same(returned,input,"generation","owner_sha256","attempt_id","model_run_id","observation_id","graph_sha256",
                "window_set_sha256","target_sha256","image_sha256","pixels_sha256","display_id","window_id","task_id_android","x","y");
        same(source,input,"width","height","rotation");
        same(fresh,input,"fresh_observation_id","fresh_image_sha256","fresh_pixels_sha256","preparation_id");
        need(uuid(fresh.optString("preparation_id"))&&"hepta.general-app-visual-prepared-read.v1".equals(prepared.optString("schema"))
                &&falsity(prepared,"deadline_extended")&&truth(prepared,"attempt_consumed"),"VISUAL_SEMANTIC_PREPARATION");
        same(input,prepared,"generation","attempt_id","owner_task_id","owner_sha256","model_run_id","observation_id","graph_sha256",
                "window_set_sha256","target_sha256","display_scope_sha256","image_sha256","pixels_sha256","display_id","window_id",
                "task_id_android","width","height","rotation","x","y","preparation_id","target_uid");
        JSONObject pair=input.getJSONObject("touch_pair");
        for(String f:new String[]{"down_attempted","down_returned","down_accepted","up_attempted","up_returned","up_accepted"})
            need(truth(pair,f),"VISUAL_SEMANTIC_TOUCH_PAIR");
        same(input,pair,"attempt_id","owner_task_id","generation","observation_id","image_sha256","fresh_image_sha256");
        need(falsity(pair,"replay_allowed")&&falsity(pair,"second_down_attempted"),"VISUAL_SEMANTIC_ONE_TOUCH_PAIR");
        need("hepta.general-app-final-input-read.v1".equals(finalRead.optString("schema"))&&truth(finalRead,"complete")
                &&falsity(finalRead,"proof_renewed")&&falsity(finalRead,"input_or_model_replayed"),"VISUAL_SEMANTIC_FINAL_AX");
        same(before,finalRead,"graph_sha256","window_set_sha256","display_id","window_id","task_id_android");
        need(before.getString("graph_sha256").equals(finalRead.getString("expected_graph_sha256"))
                &&before.getString("window_set_sha256").equals(finalRead.getString("expected_window_set_sha256")),"VISUAL_SEMANTIC_FINAL_AX_SOURCE");
        need("hepta.general-app-visual-channel-binding.v1".equals(channel.optString("schema"))&&truth(channel,"complete_census")
                &&truth(channel,"point_inside_target_touchable_region")&&before.getString("package").equals(channel.getString("target_package"))
                &&integer(before,"window_id")==integer(channel,"accessibility_window_id")
                &&channel.getDouble("logical_x")==x+0.5&&channel.getDouble("logical_y")==y+0.5,"VISUAL_SEMANTIC_CHANNEL_POINT");
        same(input,channel,"display_id","task_id_android","target_uid","width","height","rotation");
        long began=before.getLong("started_elapsed_ms"),observed=before.getLong("finished_elapsed_ms"),ended=returned.getLong("finished_elapsed_ms");
        long captured=source.getLong("capture_requested_elapsed_ms"),callback=source.getLong("callback_elapsed_ms"),persisted=source.getLong("persisted_elapsed_ms");
        long preparedAt=prepared.getLong("prepared_elapsed_ms"),deadline=prepared.getLong("input_deadline_elapsed_ms");
        long freshStart=fresh.getLong("capture_requested_elapsed_ms"),freshCallback=fresh.getLong("callback_elapsed_ms"),freshEnd=fresh.getLong("finished_elapsed_ms");
        long readStart=finalRead.getLong("started_elapsed_ms"),readEnd=finalRead.getLong("finished_elapsed_ms");
        long down=input.getLong("down_entered_elapsed_ms"),downReturned=input.getLong("down_returned_elapsed_ms"),up=input.getLong("up_entered_elapsed_ms"),upReturned=input.getLong("up_returned_elapsed_ms");
        need(began>=0&&captured>=began&&callback>=captured&&persisted>=callback&&observed>=persisted&&preparedAt>=observed
                &&deadline>preparedAt&&deadline-preparedAt<=1500&&deadline<=prepared.getLong("original_request_deadline_elapsed_ms")
                &&prepared.getLong("original_request_deadline_elapsed_ms")<=root.getLong("expires_elapsed_ms")
                &&freshStart>=preparedAt&&freshCallback>=freshStart&&freshEnd>=freshCallback
                &&freshStart==input.getLong("fresh_capture_started_elapsed_ms")&&freshEnd==input.getLong("fresh_capture_finished_elapsed_ms")
                &&readStart>=freshEnd&&readEnd>=readStart&&readEnd<finalRead.getLong("read_deadline_elapsed_ms")
                &&finalRead.getLong("read_deadline_elapsed_ms")<=deadline&&finalRead.getLong("original_preparation_deadline_elapsed_ms")==deadline
                &&down>=readEnd&&down<deadline&&downReturned>=down&&up>=downReturned&&up<deadline&&upReturned>=up
                &&input.getLong("finished_elapsed_ms")>=upReturned&&ended>=input.getLong("finished_elapsed_ms")
                &&ended-began<90000,"VISUAL_SEMANTIC_ORIGINAL_FRESHNESS");

        JSONObject found=null;Set<String> ids=new HashSet<>(),paths=new HashSet<>();JSONArray nodes=before.getJSONArray("nodes");
        for(int i=0;i<nodes.length();i++){
            JSONObject n=nodes.getJSONObject(i);need(ids.add(n.getString("id"))&&paths.add(n.getString("path"))
                    &&integer(n,"window")==integer(before,"window_id"),"VISUAL_SEMANTIC_NODE_DOMAIN");
            if(!truth(n,"visible")||!truth(n,"enabled")||!truth(n,"clickable")||!falsity(n,"password")||!click(n))continue;
            JSONArray b=n.getJSONArray("bounds");need(b.length()==4,"VISUAL_SEMANTIC_NODE_BOUNDS");
            int l=integer(b,0),t=integer(b,1),r=integer(b,2),bottom=integer(b,3);
            if(x<l||x>=r||y<t||y>=bottom)continue;
            if(l<0||t<0||r>width||bottom>height||l>=r||t>=bottom)return null;
            if(found!=null)return null;found=n;
        }
        return found;
    }

    private static boolean click(JSONObject n){JSONArray a=n.optJSONArray("actions");if(a==null)return false;for(int i=0;i<a.length();i++)if(a.optInt(i,-1)==16)return true;return false;}
    private static void same(JSONObject a,JSONObject b,String...fields)throws Exception{
        for(String f:fields){Object x=a.get(f),y=b.get(f);need(x!=JSONObject.NULL&&y!=JSONObject.NULL&&x.toString().equals(y.toString()),"VISUAL_SEMANTIC_BINDING_"+f);}
    }
    private static int integer(JSONObject o,String field)throws Exception{return exactInt(o.get(field));}
    private static int integer(JSONArray a,int i)throws Exception{return exactInt(a.get(i));}
    private static int exactInt(Object o){need(o instanceof Integer||o instanceof Long,"VISUAL_SEMANTIC_INTEGER");long n=((Number)o).longValue();need(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE,"VISUAL_SEMANTIC_INTEGER_RANGE");return(int)n;}
    private static boolean truth(JSONObject o,String f){return Boolean.TRUE.equals(o.opt(f));}
    private static boolean falsity(JSONObject o,String f){return Boolean.FALSE.equals(o.opt(f));}
    private static boolean hex(String s,int n){return s!=null&&s.matches("[0-9a-f]{"+n+"}");}
    private static boolean uuid(String s){return s!=null&&s.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalStateException(code);}
}
