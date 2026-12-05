package org.trillionnium.hepta.background;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/** Replays original diagnostic values, not Android Binder capabilities or a subsequent phone observation. */
public final class ProfilePermissionRootLagActualReplay {
    static int assertions;
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static String text(JSONObject o,String k)throws Exception{return o.isNull(k)?null:o.getString(k);}
    static BackgroundOwnedSingleTask.Task row(JSONObject j,Object token,List<Object> cookies)throws Exception{
        return new BackgroundOwnedSingleTask.Task(j.getInt("task_id"),j.getInt("display_id"),j.getInt("user_id"),
            j.getInt("parent_task_id"),j.getInt("full_uid"),j.getInt("top_activity_info_uid"),j.getInt("activity_count"),
            token,cookies,text(j,"intent"),text(j,"base"),text(j,"top"),text(j,"real"),text(j,"orig"),
            j.getBoolean("running"),j.getBoolean("visible"));
    }
    static void capabilities(JSONObject difference)throws Exception{
        yes(difference.getBoolean("complete_identity_equal"),"original diagnostic does not retain identity");
        JSONObject e=difference.getJSONObject("equal_fields");
        for(String k:new String[]{"task_id","display_id","user_id","parent_task_id","full_uid","actual_binder",
                "actual_cookies","intent","base","real","orig"})yes(e.getBoolean(k),"original capability changed: "+k);
        JSONObject a=difference.getJSONObject("before"),b=difference.getJSONObject("after");
        yes(a.getBoolean("actual_binder_present")&&b.getBoolean("actual_binder_present"),"Binder not observed");
        yes(a.getInt("cookie_count")==b.getInt("cookie_count"),"cookie count changed");
    }
    static List<Object> cookies(int count){
        if(count<0||count>8)throw new IllegalArgumentException("bounded cookie fixture required");
        List<Object> result=new ArrayList<Object>();for(int i=0;i<count;i++)result.add(new Object());return result;
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||!("baseline".equals(args[0])||"candidate".equals(args[0])))throw new IllegalArgumentException("mode result-path exact-sha");
        Path path=Paths.get(args[1]);byte[] raw=Files.readAllBytes(path);
        yes(raw.length<=2*1024*1024&&ProfileIdentity.sha(raw).equals(args[2]),"original fixture bytes changed");
        JSONObject result=new JSONObject(new String(raw,java.nio.charset.StandardCharsets.UTF_8));
        yes(result.getInt("steps")==0&&"failed".equals(result.getString("status")),"not original pre-model failure");
        yes(result.getString("summary").contains("PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ"),"different failure");
        JSONObject bg=result.getJSONObject("background_session"),reply=bg.getJSONObject("last_broker_response");
        ProfileTarget target=ProfileTarget.fromWire(bg.getString("profile_target_wire"));
        JSONObject m=reply.getJSONObject("profile_permission_first_read_mismatch");
        yes("hepta.profile-permission-read-mismatch.v1".equals(m.getString("schema"))&&m.getInt("root_count")==1&&m.getInt("leaf_count")==1,"incomplete mismatch");
        yes(!m.getBoolean("serialized_evidence_is_authority")&&!m.getBoolean("allows_input_or_model_resumption"),"historical diagnostic claims authority");
        JSONObject r=m.getJSONObject("root"),l=m.getJSONObject("leaf");capabilities(r);capabilities(l);
        yes(r.getBoolean("complete_taskinfo_equal")&&!l.getBoolean("complete_taskinfo_equal"),"not the exact root-lag shape");
        List<Object> rc=cookies(r.getJSONObject("before").getInt("cookie_count")),lc=cookies(l.getJSONObject("before").getInt("cookie_count"));
        Object rt=new Object(),lt=new Object();
        BackgroundOwnedSingleTask.Task rb=row(r.getJSONObject("before"),rt,rc),ra=row(r.getJSONObject("after"),rt,rc);
        BackgroundOwnedSingleTask.Task lb=row(l.getJSONObject("before"),lt,lc),la=row(l.getJSONObject("after"),lt,lc);
        yes(ProfilePermissionTransient.sameTaskInfo(rb,ra),"root values differ");
        ProfilePermissionTransient.ReadChanged changed;
        try{ProfilePermissionTransient.requireSameRead(target,rb,lb,ra,la);throw new AssertionError("mixed sample returned proof");}
        catch(ProfilePermissionTransient.ReadChanged original){changed=original;assertions++;}
        yes("PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ".equals(changed.code),"original typed mismatch differs");
        boolean marker=false;
        if("baseline".equals(args[0])){
            try{changed.readyConfirmationExit(target);throw new AssertionError("baseline should reject this original pair");}
            catch(ProfileTaskPolicy.Refusal refused){yes(changed.code.equals(refused.code),"baseline rejection changed");}
        }else{
            ProfilePermissionTransient.ReadChanged pinned=changed.readyConfirmationExit(target);marker=true;
            yes(pinned.exitedRoot==rb&&pinned.exitedLeaf==lb&&pinned.root==ra&&pinned.leaf==la,"original four task objects not retained");
            try{pinned.requireRoot(ra);throw new AssertionError("unchanged permission aggregate became a current target");}
            catch(ProfileTaskPolicy.Refusal refused){yes("PROFILE_PERMISSION_ROOT_CHANGED_DURING_READ".equals(refused.code),"wrong convergence failure");}
            pinned.requireLeaf(la);assertions++;
            yes(!ProfilePermissionTransient.Proof.class.isInstance(pinned),"typed signal became permission proof");
        }
        JSONObject out=new JSONObject().put("schema","hepta.profile-permission-root-lag-actual-values-replay.v1")
            .put("passed",true).put("mode",args[0]).put("assertions",assertions).put("original_result_sha256",ProfileIdentity.sha(raw))
            .put("original_mismatch_preserved",true).put("read_coordination_marker_accepted",marker)
            .put("taskinfo_values_from_original_failure",true).put("binder_cookie_objects_are_synthetic_host_placeholders",true)
            .put("only_reported_within_role_identity_equality_reconstructed",true).put("cross_role_cookie_identity_inferred",false)
            .put("subsequent_phone_root_convergence_observed",false).put("business_ready_or_input_authority_produced",false)
            .put("phone_operations",0);
        System.out.println(out.toString());
    }
}
