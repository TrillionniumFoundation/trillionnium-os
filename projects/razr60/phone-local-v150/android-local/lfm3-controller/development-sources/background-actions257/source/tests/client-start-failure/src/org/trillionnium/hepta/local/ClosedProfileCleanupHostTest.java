package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Runs the actual private cleanup consumer on an original failed zero-launch receipt. */
public final class ClosedProfileCleanupHostTest {
    interface Change {void run(JSONObject value)throws Exception;}
    static int assertions,cases;
    static JSONObject source;static ProfileTarget target;static PublicOwnGroupPolicy.Scope scope;
    static String generation;static int display;static Method consume;
    static JSONObject call(JSONObject value,boolean launched,PublicOwnGroupPolicy.Scope selected)throws Exception{
        try{return (JSONObject)consume.invoke(null,value,target,selected,generation,display,launched);}
        catch(InvocationTargetException failed){throw (Exception)failed.getCause();}
    }
    static void yes(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    static void reject(String name,Change change)throws Exception{
        JSONObject value=new JSONObject(source.toString());change.run(value);
        try{call(value,true,scope);throw new AssertionError("accepted "+name);}
        catch(AssertionError failure){throw failure;}
        catch(Exception expected){assertions++;cases++;}
    }
    public static void main(String[] args)throws Exception{
        JSONObject original=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        source=original.getJSONObject("last_broker_response");
        scope=PublicOwnGroupPolicy.Scope.fromWire(original.getString("public_own_group_scope_wire"));
        target=ProfileTarget.fromWire(original.getString("profile_target_wire"));
        generation=original.getString("generation");display=original.getInt("display_id");
        android.os.SystemClock.now=original.getLong("expires_elapsed_ms")-1;
        yes(original.getBoolean("profile_launch_attempted"),"original conservative attempt flag");
        yes(!original.getBoolean("bootstrap_dispatched"),"original App false flag, insufficient by itself");
        yes(!original.getBoolean("cleanup_known"),"original failed consumer result retained");
        consume=BackgroundSession.class.getDeclaredMethod("checkedProfileCleanup",JSONObject.class,ProfileTarget.class,
                PublicOwnGroupPolicy.Scope.class,String.class,int.class,boolean.class);consume.setAccessible(true);
        if("baseline".equals(args[1])){
            try{call(source,true,scope);throw new AssertionError("baseline unexpectedly accepted");}
            catch(java.io.IOException expected){yes("profile owned task cleanup incomplete".equals(expected.getMessage()),"exact original rejection");}
            System.out.println(new JSONObject().put("passed",true).put("mode","baseline").put("cases",1).put("assertions",assertions));return;
        }
        JSONObject accepted=call(source,true,scope);
        yes(accepted.getBoolean("cleanup_known")&&accepted.getJSONArray("owned_tasks").length()==0,"strict original released/NOT_STARTED receipt accepted");
        yes(accepted.getJSONObject("public_foreign_recent_history").getBoolean("owned_target_absent"),"history checked");
        cases++;
        reject("dispatched",x->x.put("dispatched",true));
        reject("preparation begun",x->x.put("profile_permission_state","PREPARING"));
        reject("custody retained",x->x.put("profile_custody_retained",true));
        reject("not released",x->x.put("state","CLOSING"));
        reject("missing original diagnostics",x->x.remove("operation_failure_diagnostics"));
        reject("wrong generation",x->x.put("generation","00000000-0000-0000-0000-000000000001"));
        reject("different expiry",x->x.put("expires_elapsed_ms",x.getLong("expires_elapsed_ms")+1));
        reject("different display name",x->x.put("display_name","hepta-bg-other"));
        reject("foreign task unknown",x->x.getJSONObject("profile_cleanup").put("identity_unknown",true));
        reject("owned leaf evidence appeared",x->x.put("profile_last_leaf_validation",new JSONObject()));
        reject("wrong cleanup UID",x->x.getJSONObject("profile_cleanup").put("full_uid",1));
        reject("false cleanup",x->x.put("profile_cleanup_known",false));
        reject("different preserved history",x->x.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history").put("current_protected_history_sha256","0000000000000000000000000000000000000000000000000000000000000000"));
        reject("future history sample",x->x.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history").put("current_elapsed_ms",android.os.SystemClock.now+1));
        System.out.println(new JSONObject().put("passed",true).put("mode","candidate").put("cases",cases).put("assertions",assertions)
                .put("original_app_failure_preserved",true).put("phone_operations",0));
    }
}
