package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Query provenance for General's real AX path. This class never dispatches,
 * selects a replacement node, creates a native Frame or grants authority. */
final class GeneralAppProductQuery {
    private GeneralAppProductQuery(){}
    static final class Progress {
        private final String task,owner,ownerSha;
        private ProductRequest goal;
        private String pkg,generation,authorization,target,literal,reason="THIS_TASK_QUERY_INPUT_REQUIRED";
        private int display=-1,androidTask=-1;
        private long deadline;
        private boolean bound;
        private InputContext pending;
        private Accepted typed,query;
        private final Set<String> attempts=new HashSet<>();
        Progress(String task,String owner,String ownerSha){
            need(hex(task,32)&&owner!=null&&ownerSha.equals(sha(owner)),"PRODUCT_OWNER_BINDING");
            this.task=task;this.owner=owner;this.ownerSha=ownerSha;
        }
        void bind(String pkg,String generation,String authorization,String target,int display,long deadline){
            need(!bound&&pkg!=null&&uuid(generation)&&hex(authorization,64)&&hex(target,64)&&display>1&&deadline>0,"PRODUCT_RESOURCE_BINDING");
            this.pkg=pkg;this.generation=generation;this.authorization=authorization;this.target=target;
            this.display=display;this.deadline=deadline;goal=GeneralAppProductResult.request(owner,pkg);
            literal=goal==null?null:goal.query;bound=true;
        }
        boolean supported(){return bound&&goal!=null;}
        String reason(){return reason;}
        /** The normal controller has already matched exact live AX identity. */
        InputContext prepareInputContext(JSONObject source,JSONObject prepared,String action,String proposedId,String selectedId,long now)throws Exception{
            pending=null;if(!supported())return null;
            need(currentError(source,now,false)==null&&currentError(prepared,now,false)==null,"PRODUCT_SOURCE_OR_PREPARED_BINDING");
            Toolbar a=toolbar(source),b=toolbar(prepared);
            if(a==null)return null;
            if(b==null)throw new InputChanged("PRODUCT_TOOLBAR_CHANGED_BEFORE_INPUT");
            CtripFlightFields.Node n=a.tree.byId.get(proposedId),p=b.tree.byId.get(selectedId);
            need(n!=null&&p!=null&&n.path.equals(p.path),"PRODUCT_INPUT_NODE_BINDING");
            if("click".equals(action)&&n==a.normal)
                need(literal.equals(a.field.text)&&literal.equals(b.field.text),"PRODUCT_QUERY_READBACK_DIFFERS_FROM_OWNER");
            String semantics;
            try {
                // Retain593's closed filled-editor family and all tail/bounds checks.
                semantics=a.inputSemantics(action,n);
                if(!semantics.equals(b.inputSemantics(action,p)))
                    throw new InputChanged("PRODUCT_TOOLBAR_CHANGED_BEFORE_INPUT");
            } catch(InputChanged changed) {
                // When normalization cannot admit the fresh read,594's live token
                // can discard an exact pre-claim5-to6 transition. It grants no input.
                if(onlySuggestionTopologyAdded(a,b)
                        &&unsubmittedNormalSearch(source,prepared,action,proposedId,selectedId,a,b))
                    throw new InputChanged(this,source,prepared,action,proposedId,selectedId,a,b,now);
                throw changed;
            }
            need(!source.getString("observation_id").equals(prepared.getString("observation_id"))
                    &&prepared.getLong("started_elapsed_ms")>=source.getLong("finished_elapsed_ms")
                    &&source.getInt("window_id")==prepared.getInt("window_id")
                    &&source.getInt("task_id_android")==prepared.getInt("task_id_android")
                    &&source.getString("window_set_sha256").equals(prepared.getString("window_set_sha256")),"PRODUCT_INPUT_READ_CHAIN");
            pending=new InputContext(this,source,prepared,action,n,p,semantics,now);return pending;
        }
        private boolean unsubmittedNormalSearch(JSONObject source,JSONObject prepared,String action,
                String proposedId,String selectedId,Toolbar a,Toolbar b)throws Exception{
            return typed!=null&&query==null&&pending==null&&"click".equals(action)
                    &&literal.equals(a.field.text)&&literal.equals(b.field.text)
                    &&a.normal.id.equals(proposedId)&&b.normal.id.equals(selectedId)
                    &&later(source,typed.observation,typed.returned)&&later(prepared,typed.observation,typed.returned)
                    &&source!=prepared&&!source.getString("observation_id").equals(prepared.getString("observation_id"))
                    &&!source.getString("graph_sha256").equals(prepared.getString("graph_sha256"))
                    &&prepared.getLong("started_elapsed_ms")>=source.getLong("finished_elapsed_ms")
                    &&source.getInt("window_id")==prepared.getInt("window_id")
                    &&source.getInt("task_id_android")==prepared.getInt("task_id_android")
                    &&source.getString("window_set_sha256").equals(prepared.getString("window_set_sha256"));
        }
        /** Called only by the original live Run after its actual action history. */
        void accepted(JSONObject source,JSONObject returned,String text)throws Exception{
            if(!supported())return;String action=returned.optString("action");
            if("wait".equals(action)||"done".equals(action))return;
            long at=returned.getLong("finished_elapsed_ms");
            need(currentError(source,at,false)==null,"PRODUCT_RETURN_BINDING");
            need("hepta.general-app-action-attempt.v1".equals(returned.optString("schema"))
                    &&Boolean.TRUE.equals(returned.opt("accepted"))&&Boolean.TRUE.equals(returned.opt("dispatch_attempted"))
                    &&Boolean.FALSE.equals(returned.opt("physical_input"))&&!returned.has("error"),"PRODUCT_ACCEPTED_AX_RETURN_REQUIRED");
            for(String k:new String[]{"task_id","owner_sha256","generation","authorization_sha256","target_sha256","observation_id"})
                need(source.getString(k).equals(returned.getString(k)),"PRODUCT_RETURN_"+k);
            for(String k:new String[]{"display_id","window_id","task_id_android"})need(source.getInt(k)==returned.getInt(k),"PRODUCT_RETURN_"+k);
            need(hex(returned.getString("model_run_id"),32)&&at>=source.getLong("finished_elapsed_ms"),"PRODUCT_RETURN_TIME");
            String attempt=returned.getString("attempt_id");need(uuid(attempt)&&attempts.add(attempt),"PRODUCT_RETURN_REPLAY");
            Toolbar a=toolbar(source);InputContext live=pending;pending=null;
            if(a==null){typed=query=null;reason="THIS_TASK_QUERY_INPUT_REQUIRED";return;}
            need("same_live_ax_identity_and_subtree".equals(returned.optString("target_continuity"))
                    &&live!=null,"PRODUCT_LIVE_AX_CONTEXT_REQUIRED");
            pending=live;
            try{live.consume(source,returned,a);}finally{pending=null;}
            CtripFlightFields.Node n=a.tree.byId.get(returned.getString("proposed_node_id"));
            if("type".equals(action)&&n==a.field){
                typed=query=null;
                if(!literal.equals(text)||!sha(literal).equals(returned.optString("text_sha256"))
                        ||literal.getBytes(StandardCharsets.UTF_8).length!=returned.optInt("text_utf8_bytes",-1)){
                    reason="TYPED_QUERY_DIFFERS_FROM_ORIGINAL_OWNER";return;
                }
                typed=new Accepted(source,returned,literal);reason="FRESH_QUERY_FIELD_READBACK_AND_SEARCH_REQUIRED";return;
            }
            if("click".equals(action)&&n==a.normal){
                query=null;
                if(typed==null||!literal.equals(a.field.text)||!later(source,typed.observation,typed.returned)){
                    typed=null;reason="THIS_TASK_TYPE_AND_FRESH_READBACK_REQUIRED";return;
                }
                query=new Accepted(source,returned,literal);
                reason="FRESH_MATCHING_SEARCH_CARD_AFTER_QUERY_REQUIRED";return;
            }
            typed=query=null;reason="THIS_TASK_QUERY_INPUT_REQUIRED";
        }
        /** Current price fields are checked separately. Serialized JSON cannot
         * restore this exact live type/readback/search progress. */
        Map<String,Object> resultProof(Map<String,Object> current,long now,boolean cancelled){
            if(!supported()||cancelled||now<0||now>=deadline){reason=cancelled?"CANCELLED":"ORIGINAL_QUERY_LEASE_EXPIRED";return null;}
            if(query==null||typed==null)return null;
            for(String[] pair:new String[][]{{"task_id",task},{"owner_sha256",ownerSha},{"generation",generation},
                    {"authorization_sha256",authorization},{"target_sha256",target},{"package",pkg}})
                if(!pair[1].equals(current.get(pair[0]))){reason="CURRENT_QUERY_BINDING_CHANGED";return null;}
            if(number(current,"display_id")!=display||number(current,"task_id_android")!=androidTask
                    ||number(current,"started_elapsed_ms")<query.returned||number(current,"completed_elapsed_ms")>now
                    ||query.observation.equals(current.get("observation_id"))){
                reason="FRESH_SAME_TASK_RESULT_REQUIRED";return null;
            }
            Map<String,Object> p=new LinkedHashMap<>();
            p.put("schema","hepta.general-product-query-proof.v1");p.put("task_id",task);p.put("owner_sha256",ownerSha);
            p.put("generation",generation);p.put("authorization_sha256",authorization);p.put("target_sha256",target);
            p.put("display_id",display);p.put("task_id_android",androidTask);p.put("query_literal",literal);
            p.put("type",typed.proof);p.put("query",query.proof);
            p.put("result_observation_id",current.get("observation_id"));p.put("result_graph_sha256",current.get("graph_sha256"));
            p.put("result_started_elapsed_ms",current.get("started_elapsed_ms"));
            p.put("model_report_is_proof",false);p.put("serialized_evidence_is_authority",false);p.put("grants_action_authority",false);
            return Collections.unmodifiableMap(p);
        }
        private String currentError(JSONObject x,long now,boolean cancelled)throws Exception{
            if(cancelled||!bound||now<0||now>=deadline)return "CANCELLED_OR_EXPIRED";
            if(x==null||!"hepta.general-app-observation.v1".equals(x.optString("schema"))||!Boolean.TRUE.equals(x.opt("complete")))return "INCOMPLETE";
            for(String[] pair:new String[][]{{"task_id",task},{"owner_sha256",ownerSha},{"generation",generation},
                    {"authorization_sha256",authorization},{"target_sha256",target},{"package",pkg}})
                if(!pair[1].equals(x.opt(pair[0])))return "BINDING";
            if(x.optInt("display_id",-1)!=display)return "DISPLAY";
            long a=x.optLong("started_elapsed_ms",-1),z=x.optLong("finished_elapsed_ms",-1);
            if(a<0||z<a||now<z||now-a>=90000||!hex(x.optString("observation_id"),32)
                    ||!hex(x.optString("graph_sha256"),64)||!hex(x.optString("window_set_sha256"),64))return "STALE";
            int win=x.optInt("window_id",-1),t=x.optInt("task_id_android",-1);JSONArray ws=x.optJSONArray("window_set");
            if(win<0||t<=0||ws==null||ws.length()!=1)return "WINDOW";
            JSONObject w=ws.optJSONObject(0);
            if(w==null||w.optInt("id",-1)!=win||w.optInt("display",-1)!=display||w.optInt("task",-1)!=t||w.optInt("type",-1)!=1
                    ||!pkg.equals(w.optString("package"))||!w.optBoolean("root_refreshed")||w.optInt("root_window",-1)!=win)return "WINDOW";
            if(androidTask>=0&&androidTask!=t)return "ANDROID_TASK";if(androidTask<0)androidTask=t;return null;
        }
    }
    /** Pure classification for discarding a stale read, never permission to click it. */
    static boolean onlySuggestionTopologyAdded(Toolbar a,Toolbar b)throws Exception{
        if(a==null||b==null)return false;
        JSONObject before=new JSONObject(a.semantics),after=new JSONObject(b.semantics);
        if(before.length()!=6||after.length()!=6||before.getInt("root_children")!=5||after.getInt("root_children")!=6)return false;
        for(String key:new String[]{"query_field","normal_search","normal_search_label","mode_toggle","mode_toggle_label"})
            if(!before.getJSONObject(key).toString().equals(after.getJSONObject(key).toString()))return false;
        return true;
    }
    static final class InputChanged extends Exception{
        private final Progress progress;private final JSONObject source,prepared;
        private final String action,proposed,selected,before,after;private final Accepted typed;
        private final Thread thread;private final long observedAt;private boolean consumed;
        InputChanged(String why){
            super(why);progress=null;source=prepared=null;action=proposed=selected=before=after=null;
            typed=null;thread=null;observedAt=-1;
        }
        private InputChanged(Progress progress,JSONObject source,JSONObject prepared,String action,
                String proposed,String selected,Toolbar before,Toolbar after,long now){
            super("PRODUCT_TOOLBAR_CHANGED_BEFORE_INPUT");this.progress=progress;this.source=source;this.prepared=prepared;
            this.action=action;this.proposed=proposed;this.selected=selected;this.before=before.semantics;this.after=after.semantics;
            typed=progress.typed;thread=Thread.currentThread();observedAt=now;
        }
        boolean normalSearchTopologyChange(){return progress!=null&&!consumed&&Thread.currentThread()==thread;}
        JSONObject consumeNormalSearchChange(Progress actual,JSONObject source,JSONObject prepared,
                String action,String proposed,String selected,long now)throws Exception{
            need(normalSearchTopologyChange()&&actual==progress&&this.source==source&&this.prepared==prepared
                    &&this.action.equals(action)&&this.proposed.equals(proposed)&&this.selected.equals(selected)
                    &&actual.typed==typed&&now>=observedAt,"PRODUCT_NORMAL_SEARCH_LIVE_CHANGE_CUSTODY");
            need(actual.currentError(source,now,false)==null&&actual.currentError(prepared,now,false)==null,
                    "PRODUCT_NORMAL_SEARCH_REOBSERVATION_BINDING");
            Toolbar a=toolbar(source),b=toolbar(prepared);
            need(a!=null&&b!=null&&before.equals(a.semantics)&&after.equals(b.semantics)
                    &&onlySuggestionTopologyAdded(a,b)
                    &&actual.unsubmittedNormalSearch(source,prepared,action,proposed,selected,a,b),
                    "PRODUCT_NORMAL_SEARCH_EXACT_UNSUBMITTED_TOPOLOGY");
            consumed=true;
            return new JSONObject().put("schema","hepta.product-normal-search-toolbar-change.v1")
                    .put("source_observation_id",source.getString("observation_id"))
                    .put("rejected_observation_id",prepared.getString("observation_id"))
                    .put("query_sha256",sha(actual.literal)).put("source_node_id",proposed).put("rejected_node_id",selected)
                    .put("type_attempt_id",typed.proof.getString("attempt_id"))
                    .put("type_receipt_sha256",typed.proof.getString("action_receipt_sha256"))
                    .put("toolbar_before",new JSONObject(before)).put("toolbar_after",new JSONObject(after))
                    .put("only_root_child_count_changed",true).put("input_context_issued",false)
                    .put("serialized_evidence_grants_authority",false);
        }
    }
    static final class InputContext {
        private final Progress p;private final Thread thread;
        private final String source,prepared,sourceGraph,preparedGraph,windowSet,action,sourceId,sourcePath,preparedId,preparedPath,semantics;
        private final int display,window,task;private final long preparedAt,preparedFinished,sourceStarted,sourceFinished;
        private JSONObject proof;private String proofSha,finalGraph,finalId,finalPath;private long finished;private boolean issued,used;
        private InputContext(Progress p,JSONObject a,JSONObject b,String action,CtripFlightFields.Node n,CtripFlightFields.Node m,String semantics,long now)throws Exception{
            this.p=p;thread=Thread.currentThread();this.action=action;this.semantics=semantics;
            source=a.getString("observation_id");prepared=b.getString("observation_id");sourceGraph=a.getString("graph_sha256");
            preparedGraph=b.getString("graph_sha256");windowSet=a.getString("window_set_sha256");sourceId=n.id;sourcePath=n.path;preparedId=m.id;preparedPath=m.path;
            display=a.getInt("display_id");window=a.getInt("window_id");task=a.getInt("task_id_android");
            sourceStarted=a.getLong("started_elapsed_ms");sourceFinished=a.getLong("finished_elapsed_ms");
            preparedFinished=b.getLong("finished_elapsed_ms");preparedAt=now;
        }
        private void current(long now){need(p.pending==this&&Thread.currentThread()==thread&&!used&&p.supported()&&p.androidTask==task
                &&p.display==display&&now>=preparedAt&&now<p.deadline&&now-sourceStarted<90000,"PRODUCT_LIVE_CONTEXT_CUSTODY");}
        JSONObject finish(JSONArray nodes,String graph,JSONArray windows,String set,int actualDisplay,int actualWindow,int actualTask,String node,long now)throws Exception{
            current(now);need(!issued,"PRODUCT_FINAL_READ_REUSED");issued=true;
            need(hex(graph,64)&&windowSet.equals(set)&&display==actualDisplay&&window==actualWindow&&task==actualTask
                    &&windows!=null&&windows.length()==1,"PRODUCT_FINAL_READ_BINDING");
            JSONObject w=windows.getJSONObject(0);
            need(w.getInt("id")==window&&w.getInt("display")==display&&w.getInt("task")==task&&w.getInt("type")==1
                    &&p.pkg.equals(w.getString("package"))&&Boolean.TRUE.equals(w.get("root_refreshed"))&&w.getInt("root_window")==window,"PRODUCT_FINAL_WINDOW");
            Toolbar last=Toolbar.parse(nodes,window);
            if(last==null)throw new InputChanged("PRODUCT_QUERY_TOOLBAR_CHANGED_AT_FINAL_READ");
            CtripFlightFields.Node n=last.tree.byId.get(node);need(n!=null&&preparedPath.equals(n.path),"PRODUCT_FINAL_NODE");
            if(!semantics.equals(last.inputSemantics(action,n)))throw new InputChanged("PRODUCT_QUERY_TOOLBAR_CHANGED_AT_FINAL_READ");
            finalGraph=graph;finalId=n.id;finalPath=n.path;finished=now;
            proof=new JSONObject().put("schema","hepta.general-product-input-context.v1").put("task_id",p.task).put("owner_sha256",p.ownerSha)
                    .put("generation",p.generation).put("authorization_sha256",p.authorization).put("target_sha256",p.target)
                    .put("source_observation_id",source).put("prepared_observation_id",prepared).put("source_graph_sha256",sourceGraph)
                    .put("prepared_graph_sha256",preparedGraph).put("final_graph_sha256",graph).put("window_set_sha256",windowSet)
                    .put("display_id",display).put("window_id",window).put("task_id_android",task).put("action",action)
                    .put("source_node_id",sourceId).put("prepared_node_id",preparedId).put("final_node_id",finalId)
                    .put("source_node_path",sourcePath).put("prepared_node_path",preparedPath).put("final_node_path",finalPath)
                    .put("prepared_elapsed_ms",preparedAt).put("finished_elapsed_ms",finished).put("toolbar_semantic_sha256",sha(semantics))
                    .put("business_values",new JSONObject(semantics)).put("grants_action_authority",false).put("serialized_evidence_is_authority",false);
            proofSha=sha(proof.toString());return proof;
        }
        private void consume(JSONObject sourceValue,JSONObject returned,Toolbar original)throws Exception{
            long at=returned.getLong("finished_elapsed_ms");current(at);
            need(issued&&proof!=null&&returned.opt("product_input_context")==proof&&proofSha.equals(sha(proof.toString())),"PRODUCT_REAL_INPUT_CONTEXT_REQUIRED");
            need(source.equals(sourceValue.getString("observation_id"))&&sourceGraph.equals(sourceValue.getString("graph_sha256"))
                    &&sourceStarted==sourceValue.getLong("started_elapsed_ms")&&sourceFinished==sourceValue.getLong("finished_elapsed_ms")
                    &&semantics.equals(original.inputSemantics(action,original.tree.byId.get(sourceId))),"PRODUCT_SOURCE_CHANGED");
            need(action.equals(returned.getString("action"))&&sourceId.equals(returned.getString("proposed_node_id"))
                    &&preparedId.equals(returned.getString("node_id"))&&preparedPath.equals(returned.getString("node_path"))
                    &&prepared.equals(returned.getString("fresh_observation_id"))&&preparedGraph.equals(returned.getString("graph_sha256"))
                    &&sourceGraph.equals(returned.getString("source_graph_sha256"))&&windowSet.equals(returned.getString("source_window_set_sha256")),"PRODUCT_RETURN_READ_BINDING");
            JSONObject last=returned.getJSONObject("final_input_read");
            need(finalGraph.equals(last.getString("graph_sha256"))&&finalId.equals(last.getString("current_node_id"))&&finalPath.equals(last.getString("current_node_path"))
                    &&preparedFinished==last.getLong("original_observation_finished_elapsed_ms")&&last.getLong("started_elapsed_ms")>=preparedAt
                    &&finished>=last.getLong("finished_elapsed_ms")&&at>=finished,"PRODUCT_FINAL_RETURN_BINDING");used=true;
        }
    }
    private static final class Accepted {
        final String observation;final long returned;final JSONObject proof;
        Accepted(JSONObject before,JSONObject receipt,String literal)throws Exception{
            observation=before.getString("observation_id");returned=receipt.getLong("finished_elapsed_ms");
            proof=new JSONObject().put("source_observation_id",observation).put("source_graph_sha256",before.getString("graph_sha256"))
                    .put("attempt_id",receipt.getString("attempt_id")).put("model_run_id",receipt.getString("model_run_id"))
                    .put("action_receipt_sha256",sha(receipt.toString())).put("returned_elapsed_ms",returned)
                    .put("query_literal",literal).put("actual_action",receipt.getString("action"))
                    .put("input_context_sha256",sha(receipt.getJSONObject("product_input_context").toString()));
        }
    }
    /** Only the existing generic General-node parser is reused. No Ctrip
     * page/form mapping is called; actual package identity stays with the Run. */
    static final class Toolbar {
        final CtripFlightFields.Tree tree;final CtripFlightFields.Node field,normal;final String semantics;
        private final String normalSearchSemantics;
        private Toolbar(JSONArray rows,int window)throws Exception{
            tree=new CtripFlightFields.Tree(rows,window);CtripFlightFields.Node root=tree.byPath.get("0");need(root!=null,"ROOT");
            for(CtripFlightFields.Node n:tree.nodes){
                int count=0;for(CtripFlightFields.Node child:tree.nodes)if(n.id.equals(child.parent))count++;
                need(count==n.children,"COMPLETE_DIRECT_CHILDREN");
                for(int i=0;i<n.children;i++)need(tree.byPath.containsKey(n.path+"/"+i),"CONTIGUOUS_CHILD_PATHS");
            }
            if(root.children==4){
                field=tree.path("0/1/1");normal=tree.path("0/1/2");
                semantics=nestedEditorSemantics(rows,root,field,normal);
                normalSearchSemantics=null;return;
            }
            need("android.widget.FrameLayout".equals(root.clazz)&&root.parent.isEmpty()&&root.usable()&&(root.children==5||root.children==6||root.children==7)
                    &&root.text.isEmpty()&&root.description.isEmpty()&&root.resource.isEmpty()&&!root.clickable,"DIRECT_EDITOR_ROOT");
            field=tree.path("0/1");boolean filled=!field.text.isEmpty();
            need((filled||root.children==7)&&"android.widget.EditText".equals(field.clazz)&&"android.widget.FrameLayout".equals(tree.parentClass(field))
                    &&field.children==0&&field.resource.isEmpty()&&field.description.isEmpty()&&field.editable&&!field.scrollable
                    &&field.clickable&&field.actions.contains(16)&&field.actions.contains(2097152)
                    &&!field.selected&&!field.checkable&&!field.checked,"QUERY_FIELD");
            int edits=0,searches=0;for(CtripFlightFields.Node n:tree.nodes){if(n.editable)edits++;if(n.usable()&&"搜索".equals(n.text))searches++;}
            need(edits==1&&searches==2,"ONE_EDITOR_TWO_DISTINCT_SEARCH_LABELS");
            CtripFlightFields.Node toggle=tree.path("0/0");normal=tree.path(filled?"0/2":"0/4");button(toggle);button(normal);
            need(toggle.right<normal.left&&toggle.left<=field.left&&normal.right>=field.right&&toggle.top>=field.top&&normal.top>=field.top
                    &&Math.min(toggle.bottom,normal.bottom)>Math.max(toggle.top,normal.top),"NORMAL_SEARCH_NOT_MODE_TOGGLE");
            if(root.children==5)requireFilledFiveChildEditor(root,field,toggle,normal);
            JSONObject values=new JSONObject().put("query_field",semantic(field)).put("normal_search",semantic(normal))
                    .put("normal_search_label",semantic(tree.path(normal.path+"/0"))).put("mode_toggle",semantic(toggle))
                    .put("mode_toggle_label",semantic(tree.path(toggle.path+"/0"))).put("root_children",root.children);
            semantics=values.toString();
            normalSearchSemantics=filledNormalSearchSemantics(root,field,toggle,normal,values);
        }
        /** Complete observed nested toolbar. The disabled auxiliary editor stays
         * in the graph and in every input comparison; it never receives a role.
         * This family has no optional topology normalization or new input grant. */
        private String nestedEditorSemantics(JSONArray rows,CtripFlightFields.Node root,
                CtripFlightFields.Node query,CtripFlightFields.Node search)throws Exception{
            String[] paths={"0","0/0","0/1","0/2","0/3","0/1/0","0/1/1","0/1/2","0/1/2/0"};
            String[] classes={"android.widget.FrameLayout","android.view.ViewGroup","android.view.ViewGroup",
                    "android.widget.EditText","android.widget.ScrollView","android.widget.TextView",
                    "android.widget.EditText","android.view.ViewGroup","android.widget.TextView"};
            int[] counts={4,0,3,0,0,0,0,1,0};
            need(tree.nodes.size()==paths.length&&root.parent.isEmpty()&&root.left==0&&root.top==0
                    &&root.right<=8192&&root.bottom<=8192,"NESTED_EDITOR_COMPLETE_ROOT");
            JSONArray all=new JSONArray();int actionableEditors=0,searchLabels=0;
            for(int i=0;i<paths.length;i++){
                CtripFlightFields.Node n=tree.byPath.get(paths[i]);
                need(n!=null&&classes[i].equals(n.clazz)&&n.children==counts[i]&&n.visible
                        &&n.enabled==(i!=3)&&!n.password&&!n.scrollable&&!n.selected&&!n.checkable&&!n.checked
                        &&n.resource.isEmpty()&&n.description.isEmpty(),"NESTED_EDITOR_LITERAL_NODE");
                need(n.editable==(i==3||i==6)&&n.clickable==(i==1||i==2||i==3||i==6||i==7)
                        &&(i==5||i==6||i==8||n.text.isEmpty()),"NESTED_EDITOR_NODE_ROLE");
                JSONObject raw=null;for(int j=0;j<rows.length();j++)if(n.id.equals(rows.getJSONObject(j).getString("id")))raw=rows.getJSONObject(j);
                need(raw!=null&&"".equals(raw.opt("hint"))&&Boolean.FALSE.equals(raw.opt("showing_hint_text"))
                        &&Boolean.FALSE.equals(raw.opt("heading"))&&Boolean.FALSE.equals(raw.opt("collection"))
                        &&raw.opt("focused") instanceof Boolean,"NESTED_EDITOR_NO_OTHER_FIELD_HINT");
                if(n.usable()&&n.editable&&n.actions.contains(2097152))actionableEditors++;
                if(n.usable()&&"搜索".equals(n.text))searchLabels++;
                JSONObject value=semantic(n).put("visible",n.visible).put("enabled",n.enabled).put("password",n.password)
                        .put("scrollable",n.scrollable).put("selected",n.selected).put("checkable",n.checkable).put("checked",n.checked)
                        .put("hint",raw.get("hint")).put("showing_hint_text",raw.get("showing_hint_text"))
                        .put("heading",raw.get("heading")).put("collection",raw.get("collection")).put("focused",raw.get("focused"));
                all.put(value);
            }
            CtripFlightFields.Node back=tree.path("0/0"),group=tree.path("0/1"),aux=tree.byPath.get("0/2"),
                    tail=tree.path("0/3"),placeholder=tree.path("0/1/0"),label=tree.path("0/1/2/0");
            need(actionableEditors==1&&searchLabels==1&&query.usable()&&query.actions.contains(16)&&query.actions.contains(2097152)
                    &&back.click()&&group.click()&&search.click()&&"搜索".equals(label.text),"NESTED_EDITOR_UNIQUE_QUERY_AND_SEARCH");
            need(!aux.enabled&&!aux.actions.contains(16)&&!aux.actions.contains(2097152)&&aux.left>=root.left&&aux.top>=root.top
                    &&aux.right>aux.left&&aux.bottom>aux.top&&aux.right<=back.left&&aux.bottom<=root.bottom,
                    "NESTED_EDITOR_DISABLED_AUXILIARY");
            need(group.within(root)&&back.within(root)&&tail.within(root)&&query.within(group)&&search.within(group)
                    &&placeholder.within(group)&&label.within(search)&&back.right<=group.left&&back.top>=query.top&&back.bottom<=query.bottom
                    &&search.right>query.right&&label.left>=query.right&&search.top>=query.top&&search.bottom<=query.bottom,
                    "NESTED_EDITOR_DISTINCT_CONTROL_BOUNDS");
            need(placeholder.text.length()<=256&&placeholder.left>=query.left&&placeholder.right<=query.right
                    &&placeholder.top>=query.top&&placeholder.bottom<=query.bottom&&tail.left==root.left&&tail.right==root.right
                    &&tail.bottom==root.bottom&&tail.top>Math.max(group.bottom,Math.max(back.bottom,aux.bottom)),
                    "NESTED_EDITOR_READ_ONLY_PLACEHOLDER_AND_EMPTY_TAIL");
            return new JSONObject().put("editor_layout_family","complete_nested_editor_disabled_auxiliary.v1")
                    .put("query_field",semantic(query)).put("normal_search",semantic(search)).put("normal_search_label",semantic(label))
                    .put("editor_root",semantic(root)).put("root_children",root.children).put("complete_toolbar_nodes",all).toString();
        }
        String inputSemantics(String action,CtripFlightFields.Node node)throws InputChanged{
            int children=tree.byPath.get("0").children;
            if("click".equals(action)&&node==normal&&!field.text.isEmpty()&&(children==5||children==6)){
                if(normalSearchSemantics==null)throw new InputChanged("PRODUCT_FILLED_SEARCH_REGION_UNSUPPORTED");
                return normalSearchSemantics;
            }
            return semantics;
        }
        /** Only a normal Search click can use this closed editor family. The
         * optional suggestions are below every input control and gain no role.
         * Full raw graphs retain their actual child counts and clipped nodes. */
        private String filledNormalSearchSemantics(CtripFlightFields.Node root,CtripFlightFields.Node query,
                CtripFlightFields.Node toggle,CtripFlightFields.Node search,JSONObject values){
            try{
                need(!query.text.isEmpty()&&(root.children==5||root.children==6),"FILLED_SEARCH_FAMILY");
                need(!root.editable&&!root.password&&!root.scrollable&&!root.selected&&!root.checkable&&!root.checked
                        &&query.within(root)&&toggle.within(root)&&search.within(root),"FILLED_SEARCH_ROOT");
                String historyPath=root.children==5?"0/4":"0/5";
                requireFilledEditorTail(root,query,toggle,search,historyPath);
                int floor=Math.max(query.bottom,Math.max(toggle.bottom,search.bottom));
                CtripFlightFields.Node history=tree.path(historyPath);
                need(history.top>floor,"FILLED_SEARCH_HISTORY_BELOW_CONTROLS");
                if(root.children==6){
                    CtripFlightFields.Node suggestions=tree.path("0/4");
                    need(suggestions.parent.equals(root.id)&&"android.widget.ScrollView".equals(suggestions.clazz)
                            &&suggestions.scrollable&&!suggestions.clickable&&!suggestions.editable&&!suggestions.password
                            &&!suggestions.selected&&!suggestions.checkable&&!suggestions.checked&&suggestions.children>0
                            &&suggestions.text.isEmpty()&&suggestions.description.isEmpty()&&suggestions.resource.isEmpty()
                            &&suggestions.within(root)&&suggestions.top>floor,"FILLED_SEARCH_SUGGESTION_REGION");
                }
                for(CtripFlightFields.Node n:tree.nodes){
                    boolean tail=n.path.equals(historyPath)||n.path.startsWith(historyPath+"/")
                            ||root.children==6&&(n.path.equals("0/4")||n.path.startsWith("0/4/"));
                    if(!tail)continue;
                    need(!n.editable&&!n.password,"FILLED_SEARCH_TAIL_NOT_EDITOR");
                    // Clipped/zero-area history nodes are not input candidates.
                    // Both vertical endpoints must still be below the controls.
                    if(n.visible)need(n.left>=root.left&&n.right>=root.left&&n.left<=root.right&&n.right<=root.right
                            &&n.top>floor&&n.bottom>floor&&n.top<=root.bottom&&n.bottom<=root.bottom,
                            "FILLED_SEARCH_TAIL_CANNOT_COVER_CONTROLS");
                }
                JSONObject stable=new JSONObject(values.toString()),rootValue=semantic(root);
                stable.remove("root_children");rootValue.remove("children");
                stable.put("editor_layout_family","filled_editor_optional_suggestions.v1")
                        .put("editor_root",rootValue).put("back_anchor",semantic(tree.path("0/3")));
                return stable.toString();
            }catch(Exception unsupported){return null;}
        }
        /** Actual filled editor: the two promotional placeholder siblings are
         * absent. This only recognizes the same query/search controls; it adds
         * no Back/history input role and never infers a query from the owner. */
        private void requireFilledFiveChildEditor(CtripFlightFields.Node root,CtripFlightFields.Node query,
                CtripFlightFields.Node toggle,CtripFlightFields.Node search)throws Exception{
            requireFilledEditorTail(root,query,toggle,search,"0/4");
        }
        private void requireFilledEditorTail(CtripFlightFields.Node root,CtripFlightFields.Node query,
                CtripFlightFields.Node toggle,CtripFlightFields.Node search,String historyPath)throws Exception{
            need(!query.text.isEmpty()&&query.within(root),"FILLED_FIVE_EDITOR_QUERY");
            CtripFlightFields.Node back=tree.path("0/3"),history=tree.path(historyPath),heading=tree.path(historyPath+"/0");
            need(back.parent.equals(root.id)&&"android.view.ViewGroup".equals(back.clazz)&&back.children==0
                    &&back.click()&&!back.editable&&!back.scrollable&&!back.selected&&!back.checkable&&!back.checked
                    &&back.text.isEmpty()&&back.description.isEmpty()&&back.resource.isEmpty()&&back.within(root)
                    &&back.right<=query.left&&back.top>=query.top&&back.bottom<=query.bottom,
                    "FILLED_FIVE_EDITOR_BACK_ANCHOR");
            need(history.parent.equals(root.id)&&"android.widget.ScrollView".equals(history.clazz)
                    &&history.usable()&&!history.clickable&&!history.editable&&!history.selected&&!history.checkable&&!history.checked
                    &&history.children>0&&history.text.isEmpty()&&history.description.isEmpty()&&history.resource.isEmpty()
                    &&history.within(root)&&history.top>Math.max(toggle.bottom,search.bottom),
                    "FILLED_FIVE_EDITOR_HISTORY_REGION");
            need(heading.parent.equals(history.id)&&"android.widget.TextView".equals(heading.clazz)
                    &&heading.usable()&&heading.children==0&&"搜索历史".equals(heading.text)
                    &&heading.description.isEmpty()&&heading.resource.isEmpty()&&!heading.clickable&&!heading.editable
                    &&!heading.scrollable&&!heading.selected&&!heading.checkable&&!heading.checked&&heading.within(history),
                    "FILLED_FIVE_EDITOR_HISTORY_HEADING");
        }
        private void button(CtripFlightFields.Node n)throws Exception{
            CtripFlightFields.Node label=tree.path(n.path+"/0");
            need("android.view.ViewGroup".equals(n.clazz)&&"android.widget.FrameLayout".equals(tree.parentClass(n))&&n.children==1&&n.click()
                    &&n.resource.isEmpty()&&n.text.isEmpty()&&n.description.isEmpty()&&!n.scrollable&&!n.selected&&!n.checkable&&!n.checked
                    &&"android.widget.TextView".equals(label.clazz)&&"android.view.ViewGroup".equals(tree.parentClass(label))
                    &&label.children==0&&"搜索".equals(label.text)&&label.resource.isEmpty()&&label.description.isEmpty()
                    &&!label.clickable&&!label.editable&&!label.scrollable&&label.within(n),"NORMAL_SEARCH_CONTROL");
        }
        static Toolbar parse(JSONArray nodes,int window){try{return new Toolbar(nodes,window);}catch(Exception unrecognized){return null;}}
    }
    private static JSONObject semantic(CtripFlightFields.Node n)throws Exception{
        return new JSONObject().put("path",n.path).put("class",n.clazz).put("text",n.text).put("description",n.description)
                .put("resource",n.resource).put("children",n.children).put("bounds",new JSONArray(new int[]{n.left,n.top,n.right,n.bottom}))
                .put("editable",n.editable).put("clickable",n.clickable).put("actions",new JSONArray(new TreeSet<Integer>(n.actions)));
    }
    private static Toolbar toolbar(JSONObject x){return Toolbar.parse(x.optJSONArray("nodes"),x.optInt("window_id",-1));}
    private static boolean later(JSONObject x,String observation,long returned)throws Exception{return !observation.equals(x.getString("observation_id"))&&x.getLong("started_elapsed_ms")>=returned;}
    private static long number(Map<String,Object> x,String key){Object v=x.get(key);return v instanceof Integer||v instanceof Long?((Number)v).longValue():Long.MIN_VALUE;}
    private static boolean hex(String x,int n){return x!=null&&x.matches("[0-9a-f]{"+n+"}");}
    private static boolean uuid(String x){return x!=null&&x.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static String sha(String x){return GeneralAppContract.sha(x.getBytes(StandardCharsets.UTF_8));}
    private static void need(boolean x,String why){if(!x)throw new IllegalArgumentException(why);}
}
