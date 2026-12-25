package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONObject;

/** Strict decoding only. A serialized value grants no task, window, or input authority.
 * The App additionally requires its original root socket peer and two actual AX reads. */
public final class WebHelperWindowProof {
    public final int display,window,task,uid,root,anchor;
    public final long began,ended,expires;
    public final String generation,request;
    private final String wire;
    private WebHelperWindowProof(JSONObject value,String generation,String request,int display,int window,
            int task,int uid,int root,int anchor,long began,long ended,long expires){
        this.generation=generation;this.request=request;this.display=display;this.window=window;this.task=task;
        this.uid=uid;this.root=root;this.anchor=anchor;this.began=began;this.ended=ended;this.expires=expires;
        this.wire=value.toString();
    }
    public JSONObject evidence()throws Exception{return new JSONObject(wire);}
    public void requireCurrent(String gen,int display,int window,int task,long now)throws IOException{
        need(this.generation.equals(gen)&&this.display==display&&this.window==window&&this.task==task
                &&now>=ended&&now>=began&&now-began<=1500&&now<expires,"WEB_INPUT_WINDOW_PROOF_RETIRED");
    }
    public static WebHelperWindowProof read(JSONObject response,String gen,String request,int display,
            String name,long expires,int window,int task,int uid,long sent,long now)throws Exception{
        need(response!=null&&display>1&&window>=0&&task>0&&uid>=10000&&uid<100000
                &&sent>=0&&now>=sent&&now-sent<=1500&&now<expires,"WEB_WINDOW_RESPONSE_BOUNDS");
        need(number(response,"version")==BrokerProtocol.VERSION&&gen.equals(text(response,"generation"))
                &&request.equals(text(response,"request_id"))&&"web_window".equals(text(response,"operation"))
                &&"ACTIVE".equals(text(response,"state"))&&truth(response,"ok")&&!truth(response,"dispatched")
                &&number(response,"display_id")==display&&name.equals(text(response,"display_name"))
                &&number(response,"expires_elapsed_ms")==expires,"WEB_WINDOW_RESPONSE_IDENTITY");
        JSONObject value=response.getJSONObject("web_owned_window");
        keys(value,"schema","request_id","launch_request_id","generation","display_id","window_id","system_task_id",
                "root_task_id","anchor_task_id","parent_task_id","user_id","target_uid","package","component",
                "observed_started_elapsed_ms","observed_ended_elapsed_ms","task_source","window_id_source","serialization_grants_authority");
        long begin=number(value,"observed_started_elapsed_ms"),end=number(value,"observed_ended_elapsed_ms");
        int root=integer(value,"root_task_id"),anchor=integer(value,"anchor_task_id");
        need("hepta.webhelper-owned-window.v1".equals(text(value,"schema"))
                &&request.equals(text(value,"request_id"))&&gen.equals(text(value,"generation"))
                &&number(value,"display_id")==display&&number(value,"window_id")==window
                &&number(value,"system_task_id")==task&&number(value,"parent_task_id")==root
                &&number(value,"user_id")==0&&number(value,"target_uid")==uid
                &&WebHelperOwnedTask.PACKAGE.equals(text(value,"package"))&&WebHelperOwnedTask.COMPONENT.equals(text(value,"component"))
                &&root>0&&anchor>0&&root!=anchor&&root!=task&&anchor!=task
                &&begin>=sent&&end>=begin&&end<=now&&now-begin<=1500
                &&"retained_TaskOrganizer_TaskInfo_token_and_cookies".equals(text(value,"task_source"))
                &&"authenticated_App_AX_pair_not_broker_window_observation".equals(text(value,"window_id_source"))
                &&!truth(value,"serialization_grants_authority"),"WEB_WINDOW_PROOF_IDENTITY");
        JSONObject owned=response.getJSONObject("owned_web_task");
        checkBase(owned,gen,display,uid);
        need(truth(response,"web_task_launch_attempted")&&truth(owned,"prepared")&&truth(owned,"dispatch_marked")
                &&truth(owned,"framework_start_success")&&truth(owned,"new_leaf_ownership_verified")
                &&truth(owned,"launch_root_and_cookie_readback_verified")
                &&text(value,"launch_request_id").equals(text(owned,"request_id")),"WEB_WINDOW_TASK_NOT_VERIFIED");
        JSONObject r=owned.getJSONObject("root"),a=owned.getJSONObject("anchor"),l=owned.getJSONObject("leaf");
        task(r,root,display,0,-1);task(a,anchor,display,0,root);task(l,task,display,uid,root);
        need(number(a,"num_activities")==0&&a.isNull("base_activity")&&a.isNull("top_activity")
                &&number(l,"top_activity_uid")==uid&&number(l,"num_activities")>0
                &&WebHelperOwnedTask.COMPONENT.equals(text(l,"base_intent_component"))
                &&WebHelperOwnedTask.COMPONENT.equals(text(l,"base_activity"))
                &&WebHelperOwnedTask.COMPONENT.equals(text(l,"top_activity"))
                &&WebHelperOwnedTask.COMPONENT.equals(text(l,"real_activity"))&&l.isNull("orig_activity"),
                "WEB_WINDOW_LEAF_CHANGED");
        return new WebHelperWindowProof(value,gen,request,display,window,task,uid,root,anchor,begin,end,expires);
    }
    public static JSONObject cleanup(JSONObject response,String gen,int display,int uid)throws Exception{
        need(response!=null&&display>1&&number(response,"version")==BrokerProtocol.VERSION
                &&gen.equals(text(response,"generation"))&&number(response,"display_id")==display
                &&"RELEASED".equals(text(response,"state")),"WEB_CLEANUP_RESPONSE_IDENTITY");
        // An early rejected launch may report ok=false and still carry actual cleanup evidence.
        truth(response,"ok");
        boolean attempted=truth(response,"web_task_launch_attempted");
        if(!attempted){
            need(response.has("owned_web_task")&&response.isNull("owned_web_task"),"WEB_CLEANUP_UNATTEMPTED_DISAGREES");
            return new JSONObject().put("schema","hepta.webhelper-app-cleanup.v1").put("generation",gen)
                    .put("display_id",display).put("launch_attempted",false).put("no_task_creation_attempted",true);
        }
        JSONObject owned=response.getJSONObject("owned_web_task");checkBase(owned,gen,display,uid);
        need(truth(owned,"owned_live_and_recents_absence_verified")
                &&truth(owned,"helper_package_live_and_recents_absence_verified")
                &&number(owned,"recents_after_bytes")>0&&text(owned,"recents_after_sha256").matches("[0-9a-f]{64}"),
                "WEB_CLEANUP_COMPLETE_ABSENCE_REQUIRED");
        for(String type:new String[]{"root","anchor"}){
            boolean created=truth(owned,type+"_create_attempted");
            if(created)need(!owned.isNull(type)&&truth(owned,type+"_removal_requested"),"WEB_CLEANUP_CONTAINER_UNRESOLVED");
            else need(owned.isNull(type)&&!truth(owned,type+"_removal_requested"),"WEB_CLEANUP_CONTAINER_UNEXPECTED");
        }
        if(!owned.isNull("leaf"))need(truth(owned,"leaf_removal_requested")||truth(owned,"leaf_already_absent_verified"),"WEB_CLEANUP_LEAF_UNRESOLVED");
        return new JSONObject().put("schema","hepta.webhelper-app-cleanup.v1").put("generation",gen)
                .put("display_id",display).put("launch_attempted",true).put("owned_task",new JSONObject(owned.toString()));
    }

    /** Separate recovery proof. It never changes the original normal-close UNKNOWN evidence. */
    public static JSONObject retainedCleanup(JSONObject response,String gen,String request,int display,int uid,
            long began,long deadline)throws Exception{
        need(response!=null&&display>1&&number(response,"version")==BrokerProtocol.VERSION
                &&gen.equals(text(response,"generation"))&&request.equals(text(response,"request_id"))
                &&number(response,"display_id")==display&&"RELEASED".equals(text(response,"state"))
                &&truth(response,"ok")&&!truth(response,"dispatched")&&"close".equals(text(response,"operation"))
                &&truth(response,"web_retained_close")&&truth(response,"web_original_business_retired")
                &&number(response,"web_retained_started_elapsed_ms")>=began
                &&number(response,"web_retained_deadline_elapsed_ms")==deadline
                &&deadline>began&&deadline-began<=3500,"WEB_RETAINED_RESPONSE_IDENTITY");
        JSONObject held=response.getJSONObject("web_display_cleanup");
        need(WebHelperOwnedTask.DisplayCustody.SCHEMA.equals(text(held,"schema"))
                &&truth(held,"normal_cleanup_attempted")&&truth(held,"normal_cleanup_done")
                &&truth(held,"normal_cleanup_unknown")&&truth(held,"retained_cleanup_attempted")
                &&!truth(held,"cleanup_in_flight")&&truth(held,"cleanup_known")&&!truth(held,"custodian_retained")
                &&truth(held,"owned_live_and_recents_absence_verified")&&truth(held,"held_display_absence_verified")
                &&truth(held,"destroy_mode_verified")&&number(held,"destroy_constant")>0
                &&number(held,"destroy_mode")==number(held,"destroy_constant")
                &&!truth(held,"business_admission_resumed")&&!truth(held,"serialized_task_ids_grant_authority"),
                "WEB_RETAINED_HELD_DISPLAY_PROOF");
        if(truth(response,"web_task_launch_attempted")){
            JSONObject task=response.getJSONObject("owned_web_task");
            need(WebHelperOwnedTask.SCHEMA.equals(text(task,"schema"))&&gen.equals(text(task,"generation"))
                    &&number(task,"display_id")==display&&number(task,"target_uid")==uid
                    &&WebHelperOwnedTask.PACKAGE.equals(text(task,"package"))&&WebHelperOwnedTask.COMPONENT.equals(text(task,"component"))
                    &&truth(task,"retained_cleanup_attempted")&&truth(task,"retained_cleanup_verified")
                    &&!truth(task,"arbitrary_task_id_removal_used")&&!truth(task,"force_stop_used")
                    &&number(task,"recents_after_bytes")>0&&text(task,"recents_after_sha256").matches("[0-9a-f]{64}"),
                    "WEB_RETAINED_TOKEN_ABSENCE_PROOF");
            truth(task,"identity_unknown"); // Preserve the historical latch; it is not reset by recovery.
        }else need(response.isNull("owned_web_task"),"WEB_RETAINED_UNEXPECTED_TASK");
        return new JSONObject().put("schema","hepta.webhelper-app-retained-cleanup.v1").put("generation",gen)
                .put("request_id",request).put("display_id",display).put("cleanup_known",true)
                .put("original_normal_cleanup_unknown",true).put("business_admission_resumed",false)
                .put("held_display",new JSONObject(held.toString()));
    }

    private static void checkBase(JSONObject value,String gen,int display,int uid)throws Exception{
        need(WebHelperOwnedTask.SCHEMA.equals(text(value,"schema"))&&gen.equals(text(value,"generation"))
                &&text(value,"request_id").matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                &&number(value,"display_id")==display&&number(value,"target_uid")==uid
                &&WebHelperOwnedTask.PACKAGE.equals(text(value,"package"))&&WebHelperOwnedTask.COMPONENT.equals(text(value,"component"))
                &&!truth(value,"identity_unknown")&&!truth(value,"explicit_nonleaf_launch_task_id_configured")
                &&!truth(value,"arbitrary_task_id_removal_used")&&!truth(value,"force_stop_used")
                &&!truth(value,"global_task_organizer_registered"),"WEB_OWNED_TASK_PROOF_INVALID");
    }
    private static void task(JSONObject t,int id,int display,int uid,int parent)throws Exception{
        need(number(t,"task_id")==id&&number(t,"display_id")==display&&number(t,"user_id")==0
                &&number(t,"parent_task_id")==parent&&(uid==0||number(t,"effective_uid")==uid)
                &&truth(t,"token_identity_is_not_serialized_authority"),"WEB_TASK_ROW_CHANGED");
    }
    private static void keys(JSONObject v,String... names)throws Exception{
        Set<String> actual=new HashSet<String>();java.util.Iterator<String> it=v.keys();while(it.hasNext())actual.add(it.next());
        need(actual.equals(new HashSet<String>(Arrays.asList(names))),"WEB_WINDOW_FIELDS");
    }
    private static String text(JSONObject v,String k)throws Exception{
        Object o=v.get(k);need(o instanceof String,"WEB_TEXT_TYPE");return (String)o;
    }
    private static long number(JSONObject v,String k)throws Exception{
        Object o=v.get(k);need(o instanceof Integer||o instanceof Long,"WEB_NUMBER_TYPE");return ((Number)o).longValue();
    }
    private static int integer(JSONObject v,String k)throws Exception{
        long n=number(v,k);need(n>=0&&n<=Integer.MAX_VALUE,"WEB_INT_RANGE");return (int)n;
    }
    private static boolean truth(JSONObject v,String k)throws Exception{
        Object o=v.get(k);need(o instanceof Boolean,"WEB_BOOLEAN_TYPE");return (Boolean)o;
    }
    private static void need(boolean ok,String code)throws IOException{if(!ok)throw new IOException(code);}
}
