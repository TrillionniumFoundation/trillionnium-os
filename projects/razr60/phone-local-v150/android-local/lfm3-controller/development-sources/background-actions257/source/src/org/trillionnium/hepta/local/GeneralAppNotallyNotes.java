package org.trillionnium.hepta.local;

import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileInstallation;

/** Fixed NotallyX 7.11.4 resource semantics. The complete live owned graph and
 * installation have already passed GeneralAppObservation's original checks.
 * No input, activity launch, global Back or file access exists in this mapper.
 * Official layout expectations still require actual complete AX at runtime. */
final class GeneralAppNotallyNotes {
    static final String PACKAGE="com.philkes.notallyx",PREFIX=PACKAGE+":id/";
    static final String COMPONENT=PACKAGE+"/"+PACKAGE+".presentation.activity.main.MainActivity";
    static final String APK="aae56d6be2a3dff87d28faa4c3a7b33072ad22871804e7e69e75912ff987ce33";
    static final String SIGNER="d214b6057b79f82509ddcd1e351965b3c6ecc4b2a3896e5cdf885a70a0b61dfd";

    static boolean supports(ProfileInstallation target){
        return target instanceof ExplicitProfileTarget&&PACKAGE.equals(target.packageName)
                &&COMPONENT.equals(target.component)&&target.versionCode==71140
                &&target.profile.userId==10&&target.profile.serial==10&&target.profile.parentUserId==0
                &&ProfileIdentity.MANAGED.equals(target.profile.type)&&target.fullUid/100000==10
                &&target.fullUid%100000>=10000&&target.fullUid%100000<90000
                &&target.apkHashes.size()==1&&APK.equals(target.apkHashes.get("base"))
                &&target.signerSha256.size()==1&&target.signerSha256.contains(SIGNER);
    }
    static boolean pinnedControl(String resource){
        return (PREFIX+"TakeNote").equals(resource)||(PREFIX+"EnterTitle").equals(resource)
                ||(PREFIX+"EnterBody").equals(resource);
    }
    static GeneralAppNotes.View inspect(GeneralAppNotes.View v,GeneralAppWindowSet windows,JSONArray raw)throws Exception{
        v.supported=true;v.notally=true;
        for(int i=0;i<raw.length();i++){
            JSONObject n=raw.getJSONObject(i);String id=n.getString("id");
            GeneralAppContract.need(!v.nodes.containsKey(id)&&n.getInt("window")==windows.selectedId,
                    "GENERAL_NOTALLY_RAW_NODE_DOMAIN");v.nodes.put(id,n);
        }
        // Dialogs, extra same-App windows and unknown layouts get no shortcut.
        // The original complete-window owner/freshness checks are unchanged.
        if(windows.rows.length()!=1)return v;
        JSONObject create=one(v,"TakeNote"),list=one(v,"MainListView"),content=one(v,"ContentLayout");
        JSONObject title=one(v,"EnterTitle"),body=one(v,"EnterBody");
        v.home=safe(create)&&clickable(create)&&safe(list)&&list.optString("class").endsWith("RecyclerView")
                &&title==null&&body==null;
        int edits=0;for(JSONObject n:v.nodes.values())if(safe(n)&&n.optBoolean("editable"))edits++;
        v.editor=!v.home&&create==null&&editable(title)&&editable(body)&&edits==2&&safe(content)
                &&descendant(v,title,content)&&descendant(v,body,content)&&validHint(title)&&validHint(body);
        if(v.editor){
            v.titleNode=title.getString("id");v.bodyNode=body.getString("id");
            v.titleHintInterpreted=Boolean.TRUE.equals(title.opt("showing_hint_text"));
            v.bodyHintInterpreted=Boolean.TRUE.equals(body.opt("showing_hint_text"));
            v.titleText=v.titleHintInterpreted?"":title.optString("text");
            v.bodyText=v.bodyHintInterpreted?"":body.optString("text");
        }
        GeneralAppNotes.Progress p=v.progress;p.observe(v);
        // Explicit original owner text is required. Quoted page text, model
        // reasons or an existing note never supply creation/edit authority.
        if(!p.exactTask()||p.writeForbidden)return v;
        if(v.home&&!p.created){
            put(v,create,GeneralAppNotes.CREATE,"新建笔记",create,list);
        }
        if(v.editor&&p.created&&p.newEditorObserved&&!p.leftEditor&&!p.reopenAccepted){
            put(v,title,GeneralAppNotes.TITLE_VALUE,"笔记标题",title,body,content);
            put(v,body,GeneralAppNotes.BODY,"笔记正文",body,title,content);
        }
        if(v.home&&p.leftEditor&&p.titleTyped&&p.bodyTyped&&p.titleCommitted&&!GeneralAppNotes.danger(p.title)){
            JSONObject titleRow=null;int matches=0;
            for(JSONObject n:v.nodes.values())if(resource(n,"Title")&&safe(n)&&p.title.equals(n.optString("text"))){titleRow=n;matches++;}
            if(matches==1&&descendant(v,titleRow,list)){
                JSONObject row=clickableAncestor(v,titleRow,list);
                int titles=0;for(JSONObject n:v.nodes.values())if(resource(n,"Title")&&safe(n)&&descendant(v,n,row))titles++;
                if(row!=null&&titles==1)put(v,row,GeneralAppNotes.ROW,p.title,row,titleRow,list);
            }
        }
        return v;
    }
    private static void put(GeneralAppNotes.View v,JSONObject n,String role,String label,JSONObject...sources)throws Exception{
        String[] ids=new String[sources.length];for(int i=0;i<sources.length;i++)ids[i]=sources[i].getString("id");
        String id=n.getString("id");v.meanings.put(id,new GeneralAppNotes.Meaning(id,role,label,ids));
    }
    private static JSONObject clickableAncestor(GeneralAppNotes.View v,JSONObject title,JSONObject list){
        String parent=title.optString("parent");Set<String> seen=new HashSet<>();
        while(!parent.isEmpty()&&seen.add(parent)&&seen.size()<=32){
            JSONObject n=v.nodes.get(parent);if(n==null||n==list)return null;
            if(clickable(n)&&descendant(v,n,list))return n;
            parent=n.optString("parent");
        }
        return null;
    }
    // Android exposes an empty EditText's hint through getText(). Only the
    // original boolean property can distinguish it from entered literal text.
    // Raw node text/hint are retained unchanged, including in the graph hash.
    private static boolean validHint(JSONObject n){
        if(n.has("showing_hint_text")&&!(n.opt("showing_hint_text") instanceof Boolean))return false;
        return !Boolean.TRUE.equals(n.opt("showing_hint_text"))
                ||!n.optString("hint").isEmpty()&&n.optString("text").equals(n.optString("hint"));
    }
    private static boolean resource(JSONObject n,String name){return n!=null&&(PREFIX+name).equals(n.optString("resource"));}
    private static JSONObject one(GeneralAppNotes.View v,String name){
        JSONObject found=null;int count=0;for(JSONObject n:v.nodes.values())if(resource(n,name)&&safe(n)){found=n;count++;}
        return count==1?found:null;
    }
    private static boolean safe(JSONObject n){return n!=null&&n.optBoolean("visible")&&n.optBoolean("enabled")&&!n.optBoolean("password");}
    private static boolean clickable(JSONObject n){return safe(n)&&n.optBoolean("clickable")&&action(n,16);}
    private static boolean editable(JSONObject n){return safe(n)&&n.optBoolean("editable")&&action(n,2097152)
            &&("android.widget.EditText".equals(n.optString("class"))
               ||"androidx.appcompat.widget.AppCompatEditText".equals(n.optString("class"))
               ||(PACKAGE+".presentation.view.misc.StylableEditTextWithHistory").equals(n.optString("class")));}
    private static boolean action(JSONObject n,int code){
        JSONArray a=n==null?null:n.optJSONArray("actions");if(a==null)return false;
        for(int i=0;i<a.length();i++)if(a.optInt(i)==code)return true;return false;
    }
    private static boolean descendant(GeneralAppNotes.View v,JSONObject child,JSONObject ancestor){
        if(child==null||ancestor==null)return false;String wanted=ancestor.optString("id"),id=child.optString("parent");
        Set<String> seen=new HashSet<>();while(!id.isEmpty()&&seen.add(id)&&seen.size()<=32){
            if(wanted.equals(id))return true;JSONObject n=v.nodes.get(id);if(n==null)return false;id=n.optString("parent");
        }
        return false;
    }
}
