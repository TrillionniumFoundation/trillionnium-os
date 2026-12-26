package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.GeneralAppTaskIntent;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.ProfileNotesTarget;

/** Resource semantics for the exact observed Moto Notes installation. Raw AX
 * nodes remain unchanged. Every additional label carries the original owner,
 * installation, graph and node binding. It never performs a business action. */
final class GeneralAppNotes {
    static final String PREFIX="com.motorola.stylus:id/";
    static boolean writeRequested(String owner){return GeneralAppNoteFields.writeRequested(GeneralAppNoteFields.parse(owner));}
    static boolean writeForbidden(String owner){return GeneralAppNoteFields.writeForbidden(GeneralAppNoteFields.parse(owner));}
    static final String CREATE="create_note",TITLE="open_title",TITLE_VALUE="title_value",TITLE_OK="commit_title",BODY="body_value",ROW="reopen_exact_title";
    static final class Meaning {
        final String node,role,label;final String[] sources;
        Meaning(String node,String role,String label,String...sources){this.node=node;this.role=role;this.label=label;this.sources=sources;}
        JSONObject json()throws Exception{return new JSONObject().put("node_id",node).put("role",role).put("label",label).put("source_node_ids",new JSONArray(sources));}
    }
    /** Per-Run state. Only accepted actual tool returns may advance action
     * facts; a model's reason/summary or page text never does so. */
    static final class Progress {
        final GeneralAppTaskIntent intent;final String title,body;final boolean localWrite,writeForbidden;
        final GeneralAppNoteFields.Fields ownerFields;
        boolean created,newEditorObserved,titleTyped,bodyTyped,titleDialogRequested,titleCommitted,leftEditor,reopenAccepted;
        int editorWindow=-1;String createGraph,titleGraph,bodyGraph,leftGraph,reopenGraph;
        GeneralAppNotallyEditOrigin ordinaryNotallyCreate;
        MotoNotesWriteWorkflow motoWorkflow;
        private final Set<String> visualAttempts=new HashSet<>();
        Progress(GeneralAppTaskIntent intent){this.intent=intent;GeneralAppNoteFields.Fields fields=GeneralAppNoteFields.parse(intent.owner);ownerFields=fields;title=fields.title;body=fields.body;
            writeForbidden=GeneralAppNoteFields.writeForbidden(fields);localWrite=GeneralAppNoteFields.writeRequested(fields);}
        boolean exactTask(){return localWrite&&title!=null&&body!=null;}
        /** The original v8 return stays a coordinate receipt. Attribute only
         * its unique actual AX control to the already inspected fresh View. */
        boolean acceptedVisual(View before,JSONObject observation,JSONObject returned)throws Exception{
            if(!before.supported)return false;
            GeneralAppContract.need(intent.ownerSha256.equals(observation.getString("owner_sha256"))
                    &&before.progress==this&&before.graph.equals(observation.getString("graph_sha256"))
                    &&before.windowSet.equals(observation.getString("window_set_sha256"))
                    &&before.target.equals(observation.getString("target_sha256"))
                    &&before.window==observation.getInt("window_id"),"GENERAL_NOTES_VISUAL_VIEW_BINDING");
            JSONObject node=GeneralAppVisualActionMapping.uniqueClick(observation,returned);
            GeneralAppContract.need(visualAttempts.add(returned.getString("attempt_id")),"GENERAL_NOTES_VISUAL_RETURN_REPLAYED");
            Meaning meaning=node==null?null:before.meaning(node.getString("id"));
            if(meaning==null)return false;
            accepted(before,meaning,"click",null);return true;
        }
        void observe(View view){
            if(!view.supported)return;
            if(created&&!newEditorObserved&&view.editor&&lineEnd(view.bodyText).isEmpty()
                    &&(!view.notally||view.titleText.isEmpty()&&view.bodyText.isEmpty())){
                newEditorObserved=true;editorWindow=view.window;
            }
            if(newEditorObserved&&view.editor&&title!=null&&title.equals(view.titleText)&&(!view.notally||titleTyped))titleCommitted=true;
        }
        void accepted(View before,Meaning meaning,String action,String value){
            if(!before.supported)return;
            if(meaning!=null&&"click".equals(action)){
                if(CREATE.equals(meaning.role)){created=true;createGraph=before.graph;}
                if(TITLE.equals(meaning.role)){titleDialogRequested=true;editorWindow=before.window;}
                if(TITLE_OK.equals(meaning.role))titleDialogRequested=false;
                if(ROW.equals(meaning.role)&&leftEditor&&bodyTyped&&titleCommitted){reopenAccepted=true;reopenGraph=before.graph;}
            }
            if(meaning!=null&&"type".equals(action)){
                if(TITLE_VALUE.equals(meaning.role)&&title!=null&&title.equals(value)){titleTyped=true;titleGraph=before.graph;}
                if(BODY.equals(meaning.role)&&body!=null&&body.equals(value)){bodyTyped=true;bodyGraph=before.graph;}
            }
            if(before.editor&&created&&newEditorObserved&&bodyTyped&&titleCommitted
                    &&("back".equals(action)||meaning!=null&&"click".equals(action)&&"save_note".equals(meaning.role))){leftEditor=true;leftGraph=before.graph;}
        }
        JSONObject evidence()throws Exception{JSONObject result=new JSONObject().put("owner_sha256",intent.ownerSha256).put("exact_title_body_task",exactTask())
                .put("explicit_write_forbidden",writeForbidden).put("local_write_requested",localWrite).put("quoted_payload_is_authority",false)
                .put("labelled_payload_is_authority",false)
                .put("create_accepted",created).put("blank_editor_observed",newEditorObserved).put("title_type_accepted",titleTyped)
                .put("body_type_accepted",bodyTyped).put("title_observed_in_editor",titleCommitted).put("title_dialog_requested",titleDialogRequested)
                .put("leave_editor_accepted",leftEditor).put("reopen_exact_title_accepted",reopenAccepted)
                .put("create_graph",nil(createGraph)).put("title_graph",nil(titleGraph)).put("body_graph",nil(bodyGraph))
                .put("leave_graph",nil(leftGraph)).put("reopen_graph",nil(reopenGraph));
            Map<String,Object> sources=ownerFields.sourceEvidence(intent.owner);
            if(sources!=null)result.put("owner_field_sources",new JSONObject(sources));
            if(motoWorkflow!=null)result.put("moto_public_intent_workflow",motoWorkflow.progress());
            return result;
        }
    }
    static final class View {
        final Progress progress;final String graph,windowSet,target;final int window;
        final Map<String,Meaning> meanings=new LinkedHashMap<>();final Map<String,JSONObject> nodes=new LinkedHashMap<>();
        boolean supported,home,editor,titleDialog,notally,titleHintInterpreted,bodyHintInterpreted;String titleText="",bodyText="",titleNode,bodyNode;
        int exactTitleMatches;String reopenNode,reopenTitle;
        View(Progress p,String graph,String windowSet,String target,int window){progress=p;this.graph=graph;this.windowSet=windowSet;this.target=target;this.window=window;}
        Meaning meaning(String id){return meanings.get(id);}
        String label(String id,String fallback){Meaning m=meaning(id);return m==null?fallback:m.label;}
        boolean unknownPinnedControl(String id){JSONObject n=nodes.get(id);if(!supported||n==null)return false;String r=n.optString("resource");
            if(notally)return GeneralAppNotallyNotes.pinnedControl(r);
            return (PREFIX+"fab").equals(r)||(PREFIX+"title").equals(r)||(PREFIX+"note_item_content").equals(r)
                    ||titleDialog&&("android:id/button1".equals(r)||n.optBoolean("editable"));}
        /** Applied before the generic action classifier, including SET_TEXT. */
        GeneralAppActionPolicy.Verdict writeRestriction(String id,String action){
            if(!supported)return null;JSONObject n=nodes.get(id);String r=n==null?"":n.optString("resource");
            boolean mutation="type".equals(action)||"click".equals(action)&&n!=null
                    &&((PREFIX+"fab").equals(r)||(PREFIX+"title").equals(r)||n.optBoolean("editable")
                       ||titleDialog&&"android:id/button1".equals(r)||notally&&GeneralAppNotallyNotes.pinnedControl(r));
            if(!mutation)return null;
            if(progress.writeForbidden)return GeneralAppActionPolicy.Verdict.DENY;
            return progress.localWrite?null:GeneralAppActionPolicy.Verdict.CONFIRM;
        }
        boolean allows(Meaning meaning,String action,String typed){
            if(!supported||meaning==null||!progress.localWrite)return false;
            if("type".equals(action)){
                if(TITLE_VALUE.equals(meaning.role))return progress.title!=null&&progress.title.equals(typed);
                if(BODY.equals(meaning.role))return progress.body==null||progress.body.equals(typed);
                return false;
            }
            return "click".equals(action)&&(CREATE.equals(meaning.role)||TITLE.equals(meaning.role)||TITLE_OK.equals(meaning.role)||ROW.equals(meaning.role)||BODY.equals(meaning.role)||TITLE_VALUE.equals(meaning.role));
        }
        boolean verified(){
            if(!notally&&progress.motoWorkflow!=null)return supported&&progress.exactTask()&&editor
                    &&progress.motoWorkflow.verifiedView(target,graph,windowSet,window,titleText,bodyText);
            return supported&&progress.exactTask()&&editor&&progress.created&&progress.newEditorObserved
                &&progress.titleTyped&&progress.bodyTyped&&progress.titleCommitted&&progress.leftEditor&&progress.reopenAccepted
                &&progress.title.equals(titleText)&&progress.body.equals(notally?bodyText:lineEnd(bodyText));}
        JSONObject evidence()throws Exception{
            JSONArray bindings=new JSONArray();for(Meaning m:meanings.values())bindings.put(m.json());
            JSONObject evidence=new JSONObject().put("schema","hepta.general-notes-semantics.v1").put("supported_installation",supported)
                    .put("owner_sha256",progress.intent.ownerSha256).put("target_sha256",target).put("graph_sha256",graph)
                    .put("window_set_sha256",windowSet).put("selected_window_id",window).put("home",home).put("editor",editor)
                    .put("title_dialog",titleDialog).put("bindings",bindings).put("progress",progress.evidence())
                    .put("raw_nodes_preserved",true).put("mapping_is_business_success_proof",false);
            if(notally)evidence.put("entry_text",entryText());return evidence;
        }
        JSONObject result()throws Exception{
            if(!notally&&progress.motoWorkflow!=null)return new JSONObject()
                    .put("schema","hepta.general-moto-notes-saved-reopened-ax.v1").put("verified",verified())
                    .put("verification_scope","original public SEND draft; actual leave, unique-title reopen and two fresh owned editor reads")
                    .put("owner_sha256",progress.intent.ownerSha256).put("target_sha256",target).put("graph_sha256",graph)
                    .put("window_set_sha256",windowSet).put("title_node",nil(titleNode)).put("body_node",nil(bodyNode))
                    .put("raw_title",titleText).put("raw_body",bodyText)
                    .put("body_normalization","exact or one additional WebView document terminal LF; OWNER unchanged")
                    .put("raw_body_sha256",GeneralAppContract.sha(bodyText.getBytes(StandardCharsets.UTF_8)))
                    .put("model_report_is_proof",false).put("database_byte_equality_claimed",false)
                    .put("title_typed_by_ax",false).put("body_typed_by_ax",progress.motoWorkflow.bodyWasReplaced())
                    .put("progress",progress.evidence()).put("workflow",progress.motoWorkflow.result());
            JSONObject result=new JSONObject().put("schema","hepta.general-notes-saved-reopened-ax.v1").put("verified",verified())
                    .put("verification_scope","accepted authorized local tool edits, leave-editor, exact unique title reopen, fresh owned AX title/body readback")
                    .put("owner_sha256",progress.intent.ownerSha256).put("target_sha256",target).put("graph_sha256",graph)
                    .put("title_node",nil(titleNode)).put("body_node",nil(bodyNode)).put("model_report_is_proof",false)
                    .put("database_byte_equality_claimed",false).put("body_normalization",notally?(bodyHintInterpreted?"framework showing_hint_text: raw hint interpreted as empty input value":"none; exact title and body"):"only terminal CR/LF removed; all interior content preserved")
                    .put("raw_body_sha256",GeneralAppContract.sha(rawBody().getBytes(StandardCharsets.UTF_8)))
                    .put("readback_body_sha256",GeneralAppContract.sha((notally?bodyText:lineEnd(bodyText)).getBytes(StandardCharsets.UTF_8))).put("progress",progress.evidence());
            if(notally)result.put("entry_text",entryText());return result;
        }
        private String rawBody(){JSONObject n=bodyNode==null?null:nodes.get(bodyNode);return notally&&n!=null?n.optString("text"):bodyText;}
        private JSONObject entryText()throws Exception{
            JSONObject t=titleNode==null?null:nodes.get(titleNode),b=bodyNode==null?null:nodes.get(bodyNode);
            String rt=t==null?"":t.optString("text"),rb=rawBody();
            return new JSONObject().put("raw_title_text",rt).put("raw_body_text",rb)
                    .put("raw_title_sha256",GeneralAppContract.sha(rt.getBytes(StandardCharsets.UTF_8)))
                    .put("raw_body_sha256",GeneralAppContract.sha(rb.getBytes(StandardCharsets.UTF_8)))
                    .put("raw_title_hint",t==null?"":t.optString("hint")).put("raw_body_hint",b==null?"":b.optString("hint"))
                    .put("title_hint_interpreted_as_empty",titleHintInterpreted).put("body_hint_interpreted_as_empty",bodyHintInterpreted)
                    .put("interpreted_title_text",titleText).put("interpreted_body_text",bodyText)
                    .put("interpreted_title_sha256",GeneralAppContract.sha(titleText.getBytes(StandardCharsets.UTF_8)))
                    .put("interpreted_body_sha256",GeneralAppContract.sha(bodyText.getBytes(StandardCharsets.UTF_8)))
                    .put("raw_node_text_modified",false);
        }
    }
    static View inspect(ProfileInstallation target,Progress progress,String graph,GeneralAppWindowSet windows,JSONArray raw)throws Exception{
        View v=new View(progress,graph,windows.sha256,target.sha256,windows.selectedId);
        if(GeneralAppNotallyNotes.supports(target))return GeneralAppNotallyNotes.inspect(v,windows,raw);
        try{ProfileNotesTarget.requireTarget(target);}catch(IllegalArgumentException other){return v;}
        v.supported=true;
        for(int i=0;i<raw.length();i++){JSONObject n=raw.getJSONObject(i);String id=n.getString("id");
            GeneralAppContract.need(!v.nodes.containsKey(id)&&n.getInt("window")==windows.selectedId,"GENERAL_NOTES_RAW_NODE_DOMAIN");v.nodes.put(id,n);}
        JSONObject fab=one(v,PREFIX+"fab"),grid=one(v,PREFIX+"note_grid"),search=one(v,PREFIX+"action_search"),heading=one(v,PREFIX+"title_text");
        v.home=grid!=null&&search!=null&&heading!=null&&"所有笔记".equals(heading.optString("text"));
        if(v.home&&progress.motoWorkflow==null&&progress.localWrite&&!progress.created&&safe(fab)&&fab.optBoolean("clickable")&&action(fab,16))
            v.meanings.put(fab.getString("id"),new Meaning(fab.getString("id"),CREATE,"新建笔记",fab.getString("id"),grid.getString("id"),heading.getString("id")));
        JSONObject title=one(v,PREFIX+"title"),web=null,body=null;int webs=0,bodies=0;
        for(JSONObject n:v.nodes.values()){
            if(safe(n)&&n.optString("class").endsWith("WebView")&&"NoteEditor".equals(n.optString("text"))){web=n;webs++;}
            if(safe(n)&&n.optBoolean("editable")&&n.optString("class").endsWith("EditText")&&action(n,2097152)){body=n;bodies++;}
        }
        v.editor=safe(title)&&webs==1&&bodies==1&&descendant(v,body,web)&&!v.home;
        if(v.editor){v.titleNode=title.getString("id");v.bodyNode=body.getString("id");v.titleText=title.optString("text");v.bodyText=body.optString("text");}
        progress.observe(v);
        // Only the live original public draft may offer one real replacement.
        // Recognizing extra LF does not make the unedited page exact or saved.
        if(v.editor&&progress.motoWorkflow!=null&&progress.motoWorkflow.bodyReplacementOffered(v.titleText,v.bodyText))
            v.meanings.put(v.bodyNode,new Meaning(v.bodyNode,BODY,"笔记正文",v.bodyNode,web.getString("id"),v.titleNode));
        if(v.editor&&progress.motoWorkflow==null&&progress.localWrite&&progress.created&&progress.newEditorObserved&&!progress.reopenAccepted){
            if(progress.title!=null&&title.optBoolean("clickable")&&action(title,16))
                v.meanings.put(v.titleNode,new Meaning(v.titleNode,TITLE,"编辑笔记标题："+v.titleText,v.titleNode,web.getString("id"),v.bodyNode));
            v.meanings.put(v.bodyNode,new Meaning(v.bodyNode,BODY,"笔记正文",v.bodyNode,web.getString("id"),v.titleNode));
        }
        if(v.home&&progress.title!=null){
            JSONObject selectedRow=null,selectedTitle=null;int matches=0;
            for(JSONObject row:v.nodes.values())if((PREFIX+"note_item_content").equals(row.optString("resource"))&&safe(row)&&row.optBoolean("clickable")&&action(row,16)){
                JSONObject only=null;int count=0;
                for(JSONObject child:v.nodes.values())if((PREFIX+"note_title").equals(child.optString("resource"))&&safe(child)&&descendant(v,child,row)){only=child;count++;}
                if(count==1&&progress.title.equals(only.optString("text"))){matches++;selectedRow=row;selectedTitle=only;}
            }
            v.exactTitleMatches=matches;
            boolean publicReopen=progress.motoWorkflow!=null&&progress.motoWorkflow.left();
            if(matches==1&&(publicReopen||progress.leftEditor&&progress.bodyTyped&&progress.titleCommitted)&&!danger(progress.title)){
                v.meanings.put(selectedRow.getString("id"),new Meaning(selectedRow.getString("id"),ROW,progress.title,
                        selectedRow.getString("id"),selectedTitle.getString("id"),grid.getString("id")));
                v.reopenNode=selectedRow.getString("id");v.reopenTitle=selectedTitle.optString("text");
            }
        }
        // Only the title dialog caused by this Run's accepted title click is
        // eligible. Every actual underlying window remains in the complete set.
        if(progress.motoWorkflow==null&&progress.localWrite&&progress.titleDialogRequested&&progress.newEditorObserved&&windows.rows.length()>1&&windows.contains(progress.editorWindow)
                &&windows.selectedId!=progress.editorWindow&&!v.editor&&!v.home&&progress.title!=null){
            JSONObject edit=null,positive=null;int editCount=0,positiveCount=0;boolean titleHeading=false,destructive=false;
            for(JSONObject n:v.nodes.values())if(safe(n)){
                String label=!n.optString("description").isEmpty()?n.optString("description"):n.optString("text");
                if(label.matches("(?i)(?:标题|编辑标题|笔记标题|修改标题|title|edit title|note title)"))titleHeading=true;
                if(!n.optBoolean("editable")&&danger(label))destructive=true;
                if(n.optBoolean("editable")&&action(n,2097152)){edit=n;editCount++;}
                if("android:id/button1".equals(n.optString("resource"))&&n.optBoolean("clickable")&&action(n,16)
                        &&label.matches("(?i)(?:确定|保存|完成|ok|save|done)")){positive=n;positiveCount++;}
            }
            if(titleHeading&&!destructive&&editCount==1&&positiveCount==1){
                v.titleDialog=true;v.meanings.put(edit.getString("id"),new Meaning(edit.getString("id"),TITLE_VALUE,"笔记标题",edit.getString("id"),positive.getString("id")));
                if(progress.titleTyped&&progress.title.equals(edit.optString("text")))v.meanings.put(positive.getString("id"),
                        new Meaning(positive.getString("id"),TITLE_OK,"保存本次笔记标题",positive.getString("id"),edit.getString("id")));
            }
        }
        return v;
    }
    private static JSONObject one(View v,String resource){JSONObject only=null;int count=0;for(JSONObject n:v.nodes.values())if(resource.equals(n.optString("resource"))&&safe(n)){only=n;count++;}return count==1?only:null;}
    private static boolean safe(JSONObject n){return n!=null&&n.optBoolean("visible")&&n.optBoolean("enabled")&&!n.optBoolean("password");}
    private static boolean action(JSONObject n,int code){JSONArray a=n.optJSONArray("actions");if(a==null)return false;for(int i=0;i<a.length();i++)if(a.optInt(i)==code)return true;return false;}
    private static boolean descendant(View v,JSONObject child,JSONObject ancestor){if(child==null||ancestor==null)return false;String wanted=ancestor.optString("id"),id=child.optString("parent");
        for(int depth=0;depth<32&&!id.isEmpty();depth++){if(wanted.equals(id))return true;JSONObject n=v.nodes.get(id);if(n==null)return false;id=n.optString("parent");}return false;}
    static boolean danger(String text){return text!=null&&text.matches("(?is).*(?:支付|付款|下单|购买|结算|转账|发送|发布|删除|清空|格式化|卸载|分享|上传|授权|同意|允许|登录|注册|订阅|绑定|解绑|payment|purchase|checkout|transfer|send|publish|delete|remove|erase|format|uninstall|share|upload|grant|allow|agree|login|subscribe).*");}
    static String lineEnd(String s){int n=s.length();while(n>0&&(s.charAt(n-1)=='\r'||s.charAt(n-1)=='\n'))n--;return s.substring(0,n);}
    private static Object nil(String s){return s==null?JSONObject.NULL:s;}
}
