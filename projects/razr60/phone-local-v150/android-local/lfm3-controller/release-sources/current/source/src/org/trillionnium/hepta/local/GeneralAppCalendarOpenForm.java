package org.trillionnium.hepta.local;

import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** Data-only complete-form projection. This cannot create a Child, renew a
 * grant, replace an AX handle or authorize any input. Live identity is checked
 * separately by the original Observation/Child dispatch path. */
final class GeneralAppCalendarOpenForm {
    final String rootId,rootPath,dateId,datePath;
    final CtripFlightFields.Form form;
    private final String rowsWire,pathRowsWire;
    private final int count;
    private GeneralAppCalendarOpenForm(String rootId,String rootPath,CtripFlightFields.Form form,JSONArray rows,JSONArray pathRows)throws Exception{
        this.rootId=rootId;this.rootPath=rootPath;this.form=form;dateId=form.date.id;datePath=form.date.path;
        rowsWire=rows.toString();pathRowsWire=pathRows.toString();count=rows.length();
    }
    static GeneralAppCalendarOpenForm inspect(JSONArray complete,int window,String expectedDateId)throws Exception{
        CtripFlightFields.Page page=CtripFlightFields.inspect(complete,window);
        need(CtripFlightFields.FORM.equals(page.phase)&&page.form!=null,"ACTUAL_COMPLETE_FORM");
        CtripFlightFields.Form f=page.form;
        need(f.date.id.equals(expectedDateId),"ORIGINAL_DATE_CONTROL");
        String root=f.date.path.substring(0,f.date.path.lastIndexOf('/'));
        need(!root.equals(f.scope)&&root.startsWith(f.scope+"/"),"FORM_CONTAINER_IS_NOT_PAGE_ROOT");
        for(CtripFlightFields.Node n:new CtripFlightFields.Node[]{f.from,f.to,f.date,f.adults,f.children,f.infants,f.trip,f.economy,f.query})
            need(n.path.startsWith(root+"/"),"ALL_FORM_ROLES_IN_SAME_CONTAINER");
        Map<String,JSONObject> ordered=new TreeMap<>();String rootId=null;
        for(int i=0;i<complete.length();i++){
            JSONObject n=complete.getJSONObject(i);String path=n.getString("path");
            if(path.equals(root)||path.startsWith(root+"/")){
                need(ordered.put(path,n)==null,"UNIQUE_FORM_PATH");
                if(path.equals(root))rootId=n.getString("id");
            }
        }
        need(rootId!=null&&!rootId.equals(expectedDateId)&&ordered.size()>1,"ACTUAL_FORM_CONTAINER");
        JSONArray rows=new JSONArray();for(JSONObject n:ordered.values())rows.put(new JSONObject(n.toString()));
        return new GeneralAppCalendarOpenForm(rootId,root,f,rows,pathRows(complete,rows,root));
    }
    /** IDs and absolute child-index paths are local to one complete capture.
     * Normalize only id/parent/path relative to this form's actual root, after
     * validating unique capture IDs/paths and exact immediate parents. Raw form
     * and ancestor rows remain unchanged evidence, never a live AX witness. */
    private static JSONArray pathRows(JSONArray complete,JSONArray rows,String root)throws Exception{
        Map<String,String> idPaths=new TreeMap<>(),pathIds=new TreeMap<>();
        for(int i=0;i<complete.length();i++){
            JSONObject n=complete.getJSONObject(i);String id=n.getString("id"),path=n.getString("path");
            need(!id.isEmpty()&&!path.isEmpty()&&idPaths.put(id,path)==null&&pathIds.put(path,id)==null,
                    "UNIQUE_CAPTURE_ID_AND_PATH");
        }
        JSONArray normalized=new JSONArray();
        for(int i=0;i<rows.length();i++){
            JSONObject n=rows.getJSONObject(i);String path=n.getString("path"),parent=idPaths.get(n.getString("parent"));
            need(parent!=null&&path.lastIndexOf('/')>0&&path.substring(0,path.lastIndexOf('/')).equals(parent),
                    "EXACT_FORM_PARENT_PATH");
            need(path.equals(root)||path.startsWith(root+"/"),"FORM_RELATIVE_PATH");
            need(path.equals(root)||parent.equals(root)||parent.startsWith(root+"/"),"FORM_RELATIVE_PARENT");
            String relative="."+path.substring(root.length());
            String relativeParent=path.equals(root)?"..":"."+parent.substring(root.length());
            normalized.put(new JSONObject(n.toString()).put("id",relative).put("parent",relativeParent).put("path",relative));
        }
        return normalized;
    }
    /** Actual ancestor rows from this same capture, immediate parent first.
     * These bounded records avoid combining a final form with stale outside
     * rows when an unrelated sibling changed the form's absolute path. */
    private static JSONArray ancestorRows(JSONArray complete,String rootId)throws Exception{
        Map<String,JSONObject> byId=new TreeMap<>();
        for(int i=0;i<complete.length();i++){
            JSONObject n=complete.getJSONObject(i);
            need(byId.put(n.getString("id"),n)==null,"UNIQUE_CAPTURE_ID_AND_PATH");
        }
        JSONObject current=byId.get(rootId);need(current!=null,"ACTUAL_FORM_CONTAINER");
        JSONArray ancestors=new JSONArray();Map<String,Boolean> seen=new TreeMap<>();
        while(!current.getString("parent").isEmpty()){
            String parentId=current.getString("parent");JSONObject parent=byId.get(parentId);
            String path=current.getString("path");
            need(parent!=null&&seen.put(parentId,Boolean.TRUE)==null&&ancestors.length()<512
                    &&path.lastIndexOf('/')>0&&path.substring(0,path.lastIndexOf('/')).equals(parent.getString("path")),
                    "EXACT_FORM_ANCESTOR_PATH");
            ancestors.put(new JSONObject(parent.toString()));current=parent;
        }
        need(ancestors.length()>0&&"0".equals(current.getString("path")),"COMPLETE_FORM_ANCESTOR_CHAIN");
        return ancestors;
    }
    static void requireObservationPair(JSONObject original,JSONObject current)throws Exception{
        need(original!=null&&current!=null&&"hepta.general-app-observation.v1".equals(original.getString("schema"))
                &&"hepta.general-app-observation.v1".equals(current.getString("schema"))
                &&original.getBoolean("complete")&&current.getBoolean("complete")
                &&CtripFlightFields.PACKAGE.equals(original.getString("package"))
                &&CtripFlightFields.PACKAGE.equals(current.getString("package")),"OBSERVATION_DOMAIN");
        for(String key:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256",
                "display_id","window_id","task_id_android","window_set_sha256"})
            need(same(original.get(key),current.get(key)),"OBSERVATION_SCOPE_"+key);
        JSONObject a=original.getJSONObject("window_after"),b=current.getJSONObject("window_after");
        for(String key:new String[]{"schema","source","generation","target_identity_sha256","task_token_id",
                "display_id","window_id","task_id","parent_task_id","user_id","user_serial","full_uid",
                "serialized_token_is_authority","grants_action_authority"})
            need(same(a.get(key),b.get(key)),"WINDOW_SCOPE_"+key);
        need(original.getInt("display_id")>1&&original.getInt("window_id")>0,"OWNED_VIRTUAL_WINDOW");
        if(original!=current)need(!original.getString("observation_id").equals(current.getString("observation_id"))
                &&current.getLong("started_elapsed_ms")>=original.getLong("finished_elapsed_ms")
                &&current.getLong("finished_elapsed_ms")>=current.getLong("started_elapsed_ms")
                &&current.getLong("finished_elapsed_ms")-original.getLong("started_elapsed_ms")<90000,"FRESH_OBSERVATION_ORDER");
    }
    void requireSame(GeneralAppCalendarOpenForm current)throws Exception{
        need(current!=null&&rootId.equals(current.rootId)&&rootPath.equals(current.rootPath)
                &&dateId.equals(current.dateId)&&datePath.equals(current.datePath)&&count==current.count
                &&form.sameValues(current.form)&&same(new JSONArray(rowsWire),new JSONArray(current.rowsWire)),
                "COMPLETE_FORM_STATE_CHANGED");
    }
    /** Only the closed Child uses this after both retained live AX roles,
     * their complete subtrees and ordered ancestors pass continuity. The date's
     * relative position and every non-reference field remain exact; source,
     * self and unclaimed replan comparison still use strict raw requireSame. */
    void requireSameAfterLiveContinuity(GeneralAppCalendarOpenForm current)throws Exception{
        need(current!=null&&count==current.count
                &&datePath.substring(rootPath.length()).equals(current.datePath.substring(current.rootPath.length()))
                &&form.sameValues(current.form)&&same(new JSONArray(pathRowsWire),new JSONArray(current.pathRowsWire)),
                "COMPLETE_FORM_STATE_CHANGED");
    }
    /** New-mode data only. Legacy evidence remains the original eight keys.
     * The supplied complete rows must contain this exact raw form; ancestors
     * are then copied from those same current rows, never an older graph. */
    JSONObject liveContinuityEvidence(JSONArray complete,int window)throws Exception{
        requireSame(inspect(complete,window,dateId));
        return evidence().put("form_ancestor_rows",ancestorRows(complete,rootId))
                .put("form_ancestor_order","parent_to_ax_root");
    }
    JSONObject evidence()throws Exception{
        return new JSONObject().put("schema","hepta.general-calendar-open-form.v1")
                .put("form_root_node_id",rootId).put("form_root_path",rootPath)
                .put("date_node_id",dateId).put("date_node_path",datePath)
                .put("complete_form_node_count",count).put("complete_form_rows",new JSONArray(rowsWire))
                .put("projection_grants_input_authority",false);
    }
    private static boolean same(Object a,Object b)throws Exception{
        if(a==JSONObject.NULL||b==JSONObject.NULL)return a==b;
        if(a instanceof JSONObject&&b instanceof JSONObject){
            JSONObject x=(JSONObject)a,y=(JSONObject)b;if(x.length()!=y.length())return false;
            for(Iterator<String> it=x.keys();it.hasNext();){String k=it.next();if(!y.has(k)||!same(x.get(k),y.get(k)))return false;}
            return true;
        }
        if(a instanceof JSONArray&&b instanceof JSONArray){
            JSONArray x=(JSONArray)a,y=(JSONArray)b;if(x.length()!=y.length())return false;
            for(int i=0;i<x.length();i++)if(!same(x.get(i),y.get(i)))return false;return true;
        }
        return a!=null&&a.equals(b);
    }
    private static void need(boolean ok,String code){if(!ok)throw new IllegalStateException("GENERAL_CALENDAR_OPEN_"+code);}
}
