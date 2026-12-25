package org.trillionnium.hepta.local;

import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** A pure, closed AX geometry proposal. Serialized evidence never grants input.
 * Live Run/AX handles, fresh pixels, the v8 private ticket and DispatchClaim
 * are independently required by the caller before any platform input. */
final class GeneralAppAxNodePoint {
    final String task,generation,owner,authorization,target,pkg,graph,windows,token,node,path,fingerprint;
    final int display,window,androidTask,parentTask,user,userSerial,uid,left,top,right,bottom,x,y;
    private GeneralAppAxNodePoint(JSONObject o,String selected)throws Exception{
        need("hepta.general-app-observation.v1".equals(o.getString("schema"))
                &&Boolean.TRUE.equals(o.get("complete"))&&!o.getBoolean("image_captured")
                &&!o.getBoolean("observation_alone_grants_input"),"AX_POINT_COMPLETE_TEXT_OBSERVATION");
        task=id(o,"task_id",false);generation=id(o,"generation",true);
        owner=sha(o,"owner_sha256");authorization=sha(o,"authorization_sha256");
        target=sha(o,"target_sha256");graph=sha(o,"graph_sha256");windows=sha(o,"window_set_sha256");
        pkg=o.getString("package");need("com.motorola.stylus".equals(pkg),"AX_POINT_PACKAGE");
        display=o.getInt("display_id");window=o.getInt("window_id");androidTask=o.getInt("task_id_android");
        need(display>1&&window>=0&&androidTask>0,"AX_POINT_OWNED_DISPLAY");
        JSONArray ws=o.getJSONArray("window_set");need(ws.length()==1,"AX_POINT_SINGLE_EDITOR_WINDOW");
        JSONObject w=ws.getJSONObject(0);
        need(w.getInt("id")==window&&w.getInt("display")==display&&w.getInt("task")==androidTask
                &&w.getInt("type")==1&&w.getBoolean("focused")&&w.getBoolean("root_refreshed")
                &&w.getInt("root_window")==window&&pkg.equals(w.getString("package")),"AX_POINT_WINDOW_DOMAIN");
        JSONObject after=o.getJSONObject("window_after");
        parentTask=after.getInt("parent_task_id");user=after.getInt("user_id");
        userSerial=after.getInt("user_serial");uid=after.getInt("full_uid");token=after.getString("task_token_id");
        need(parentTask>0&&user==10&&userSerial>=0&&uid/100000==user
                &&token.matches("[0-9a-f-]{36}"),"AX_POINT_PROFILE_IDENTITY");
        ownerProof(o.getJSONObject("window_before"));ownerProof(after);
        JSONObject semantics=o.getJSONObject("notes_semantics");
        need("hepta.general-notes-semantics.v1".equals(semantics.getString("schema"))
                &&semantics.getBoolean("supported_installation")&&semantics.getBoolean("editor")
                &&!semantics.getBoolean("home")&&!semantics.getBoolean("title_dialog")
                &&owner.equals(semantics.getString("owner_sha256"))&&target.equals(semantics.getString("target_sha256"))
                &&graph.equals(semantics.getString("graph_sha256"))&&windows.equals(semantics.getString("window_set_sha256"))
                &&window==semantics.getInt("selected_window_id"),"AX_POINT_TITLE_SEMANTICS");
        JSONObject progress=semantics.getJSONObject("progress");
        need(owner.equals(progress.getString("owner_sha256"))&&progress.getBoolean("local_write_requested")
                &&!progress.getBoolean("explicit_write_forbidden")&&progress.getBoolean("create_accepted")
                &&progress.getBoolean("blank_editor_observed")&&!progress.getBoolean("leave_editor_accepted")
                &&!progress.getBoolean("reopen_exact_title_accepted"),"AX_POINT_ORIGINAL_NOTE_WRITE");
        need(selected!=null&&selected.matches("n[0-9]+"),"AX_POINT_NODE_ID");node=selected;
        int meanings=0;JSONArray meaningsRaw=semantics.getJSONArray("bindings");
        for(int i=0;i<meaningsRaw.length();i++){
            JSONObject m=meaningsRaw.getJSONObject(i);
            if("open_title".equals(m.getString("role"))){
                need(node.equals(m.getString("node_id")),"AX_POINT_OTHER_TITLE_ROLE");meanings++;
            }
        }
        need(meanings==1&&count(o.getJSONArray("click_nodes"),node)==1
                &&"ordinary_local_navigation".equals(o.getJSONObject("action_policy").getString(node)),
                "AX_POINT_OFFERED_ALLOWED_TITLE");
        JSONArray nodes=o.getJSONArray("nodes");need(nodes.length()>0&&nodes.length()<=240,"AX_POINT_NODE_BOUND");
        JSONObject chosen=null;Set<String> ids=new HashSet<>();
        for(int i=0;i<nodes.length();i++){JSONObject n=nodes.getJSONObject(i);
            need(ids.add(n.getString("id"))&&n.getInt("window")==window,"AX_POINT_NODE_DOMAIN");
            if(node.equals(n.getString("id")))chosen=n;
        }
        need(chosen!=null&&chosen.getBoolean("visible")&&chosen.getBoolean("enabled")
                &&chosen.getBoolean("clickable")&&!chosen.getBoolean("editable")&&!chosen.getBoolean("password")
                &&!chosen.getBoolean("checkable")&&chosen.getInt("children")==0
                &&"android.widget.TextView".equals(chosen.getString("class"))
                &&"com.motorola.stylus:id/title".equals(chosen.getString("resource"))
                &&count(chosen.getJSONArray("actions"),16)==1,"AX_POINT_TITLE_CONTROL");
        path=chosen.getString("path");need(path.matches("0(?:/[0-9]+)*"),"AX_POINT_NODE_PATH");
        int[] b=bounds(chosen.getJSONArray("bounds"));left=b[0];top=b[1];right=b[2];bottom=b[3];
        need(left>=0&&top>=0&&right>left&&bottom>top,"AX_POINT_BOUNDS");
        x=(int)((long)left+((long)right-left)/2);y=(int)((long)top+((long)bottom-top)/2);
        String[] wb=w.getString("bounds").trim().split("\\s+");need(wb.length==4,"AX_POINT_WINDOW_BOUNDS");
        int wl=Integer.parseInt(wb[0]),wt=Integer.parseInt(wb[1]),wr=Integer.parseInt(wb[2]),wbottom=Integer.parseInt(wb[3]);
        need(wl>=0&&wt>=0&&wr>wl&&wbottom>wt&&left>=wl&&top>=wt&&right<=wr&&bottom<=wbottom,
                "AX_POINT_WITHIN_WINDOW");
        for(int i=0;i<nodes.length();i++){JSONObject n=nodes.getJSONObject(i);
            if(node.equals(n.getString("id"))||!n.getBoolean("visible"))continue;
            int[] q=bounds(n.getJSONArray("bounds"));
            if(x>=q[0]&&x<q[2]&&y>=q[1]&&y<q[3])
                need(!n.getBoolean("password")&&!n.getBoolean("clickable")&&!n.getBoolean("editable")
                        &&!n.getBoolean("checkable")&&count(n.getJSONArray("actions"),16)==0,
                        "AX_POINT_OVERLAPPING_INTERACTIVE_NODE");
        }
        fingerprint=chosen.toString();
    }
    static GeneralAppAxNodePoint inspect(JSONObject actual,String node)throws Exception{
        return new GeneralAppAxNodePoint(actual,node);
    }
    void requireSame(GeneralAppAxNodePoint other)throws Exception{
        need(other!=null&&task.equals(other.task)&&generation.equals(other.generation)&&owner.equals(other.owner)
                &&authorization.equals(other.authorization)&&target.equals(other.target)&&pkg.equals(other.pkg)
                &&graph.equals(other.graph)&&windows.equals(other.windows)&&token.equals(other.token)
                &&node.equals(other.node)&&path.equals(other.path)&&fingerprint.equals(other.fingerprint)
                &&display==other.display&&window==other.window&&androidTask==other.androidTask
                &&parentTask==other.parentTask&&user==other.user&&userSerial==other.userSerial&&uid==other.uid
                &&x==other.x&&y==other.y,"AX_POINT_FRESH_BINDING_CHANGED");
    }
    void requireGeometry(int actualDisplay,int width,int height)throws Exception{
        need(actualDisplay==display&&actualDisplay>1&&width>0&&height>0
                &&right<=width&&bottom<=height&&x>=0&&x<width&&y>=0&&y<height,"AX_POINT_DISPLAY_GEOMETRY");
    }
    JSONObject evidence()throws Exception{
        return new JSONObject().put("schema","hepta.general-ax-node-point-proposal.v1")
                .put("node_id",node).put("node_path",path).put("role","open_title")
                .put("bounds",new JSONArray(new int[]{left,top,right,bottom})).put("x",x).put("y",y)
                .put("graph_sha256",graph).put("window_set_sha256",windows)
                .put("display_id",display).put("window_id",window).put("task_id_android",androidTask)
                .put("target_uid",uid).put("point_source","fresh_complete_ax_node_bounds")
                .put("model_supplied_coordinates",false).put("image_sent_to_model",false)
                .put("fallback_after_ax_dispatch",false).put("grants_input_authority",false);
    }
    private void ownerProof(JSONObject p)throws Exception{
        need("hepta.profile-window-ownership.v1".equals(p.getString("schema"))
                &&generation.equals(p.getString("generation"))&&target.equals(p.getString("target_identity_sha256"))
                &&display==p.getInt("display_id")&&window==p.getInt("window_id")&&androidTask==p.getInt("task_id")
                &&parentTask==p.getInt("parent_task_id")&&user==p.getInt("user_id")
                &&userSerial==p.getInt("user_serial")&&uid==p.getInt("full_uid")&&token.equals(p.getString("task_token_id"))
                &&p.getLong("observed_elapsed_ms")>=0&&p.getLong("expires_elapsed_ms")>p.getLong("observed_elapsed_ms")
                &&!p.getBoolean("serialized_token_is_authority")&&!p.getBoolean("grants_action_authority"),
                "AX_POINT_WINDOW_OWNERSHIP_BINDING");
    }
    private static int[] bounds(JSONArray b)throws Exception{
        need(b.length()==4,"AX_POINT_RECT_SHAPE");return new int[]{b.getInt(0),b.getInt(1),b.getInt(2),b.getInt(3)};
    }
    private static int count(JSONArray a,Object v)throws Exception{
        int n=0;for(int i=0;i<a.length();i++)if(v.equals(a.get(i)))n++;return n;
    }
    private static String sha(JSONObject o,String key)throws Exception{
        String v=o.getString(key);need(v.matches("[0-9a-f]{64}"),"AX_POINT_SHA");return v;
    }
    private static String id(JSONObject o,String key,boolean dashed)throws Exception{
        String v=o.getString(key);need(v.matches(dashed?"[0-9a-f-]{36}":"[0-9a-f]{32}"),"AX_POINT_ID");return v;
    }
    private static void need(boolean ok,String reason)throws Exception{GeneralAppContract.need(ok,reason);}
}
