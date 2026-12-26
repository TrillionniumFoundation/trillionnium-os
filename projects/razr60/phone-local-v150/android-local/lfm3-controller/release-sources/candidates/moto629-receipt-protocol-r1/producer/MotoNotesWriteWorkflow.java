package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.FixedIntentTools;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.ProfileNotesTarget;

/** One original Qwen write_note proposal: public SEND draft, an optional single
 * literal body replacement, scoped Back and the exact observed title row.
 * Extra LF is never normalized into success. A replacement is an actual type
 * effect and must be followed by the unchanged exact readback contract.
 * No input API here; draft acceptance alone never proves a saved note. */
final class MotoNotesWriteWorkflow {
    static final String SCHEMA="hepta.general-moto-notes-workflow.v2-literal-body";
    static final long MAX_WORKFLOW_MS=45000,MAX_FRAME_AGE_MS=5000,READINESS_MS=4000;
    static final int MAX_READINESS_READS=3;
    static final String CREATE="notes.create";
    static final int OBSERVED_EXTRA_LF=40;
    static final class Binding {
        final Object authority;
        final ProfileInstallation target;
        final String task,owner,ownerSha,generation,authorizationSha,runtimeId,runtimeSha,modelRun,modelReceiptSha,requestObservation;
        final int ownerUid,display;
        final long workDeadline;
        Binding(Object authority,ProfileInstallation target,String task,String owner,String generation,
                String authorizationSha,String runtimeId,String runtimeSha,String modelRun,String modelReceiptSha,String requestObservation,
                int ownerUid,int display,long workDeadline)throws Exception {
            ProfileNotesTarget.requireTarget(target);
            need(authority!=null&&id(task)&&id(runtimeId)&&id(modelRun)&&id(requestObservation)&&digest(authorizationSha)
                    &&digest(runtimeSha)&&digest(modelReceiptSha)&&generation!=null
                    &&generation.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                    &&ownerUid>=10000&&ownerUid<90000&&display>1&&workDeadline>0,"BINDING");
            this.authority=authority;this.target=target;this.task=task;this.owner=owner;ownerSha=hash(owner);
            this.generation=generation;this.authorizationSha=authorizationSha;this.runtimeId=runtimeId;
            this.runtimeSha=runtimeSha;this.modelRun=modelRun;this.modelReceiptSha=modelReceiptSha;this.requestObservation=requestObservation;
            this.ownerUid=ownerUid;this.display=display;this.workDeadline=workDeadline;
        }
        JSONObject evidence()throws Exception{return new JSONObject().put("task_id",task).put("owner_sha256",ownerSha)
                .put("generation",generation).put("authorization_sha256",authorizationSha).put("target_sha256",target.sha256)
                .put("target_apk_sha256",target.apkHashes.get("base")).put("target_uid",target.fullUid)
                .put("target_user",10).put("target_package",ProfileNotesTarget.PACKAGE).put("display_id",display)
                .put("owner_uid",ownerUid).put("runtime_generation",runtimeId).put("runtime_config_sha256",runtimeSha)
                .put("parent_model_run_id",modelRun).put("model_receipt_sha256",modelReceiptSha).put("request_observation_id",requestObservation)
                .put("original_work_deadline",workDeadline).put("serialized_binding_grants_authority",false);}
    }
    /** Original complete AX capture and original owned-window proof. Subclasses
     * retain their actual source object; arbitrary JSON cannot enter runtime IO. */
    static abstract class Frame implements AutoCloseable {
        final Binding binding;final String id,graph,windowSet,taskToken,title,body,rowId,rowTitle,rowLabel,bodyNode,bodyLabel;
        final int window,task,parent,targetUid,display,titleMatches;
        final long began,finished;final boolean home,editor,back;
        Frame(Binding b,String id,String graph,String set,int window,int task,int parent,String token,
                int targetUid,int display,long began,long finished,boolean home,boolean editor,boolean back,
                String title,String body,int titleMatches,String rowId,String rowTitle,String rowLabel){
            this(b,id,graph,set,window,task,parent,token,targetUid,display,began,finished,home,editor,back,
                    title,body,titleMatches,rowId,rowTitle,rowLabel,null,null);
        }
        Frame(Binding b,String id,String graph,String set,int window,int task,int parent,String token,
                int targetUid,int display,long began,long finished,boolean home,boolean editor,boolean back,
                String title,String body,int titleMatches,String rowId,String rowTitle,String rowLabel,
                String bodyNode,String bodyLabel){
            need(b!=null&&id(id)&&digest(graph)&&digest(set)&&window>=0&&task>0&&parent>0
                    &&token!=null&&!token.isEmpty()&&targetUid==b.target.fullUid&&display==b.display
                    &&began>=0&&finished>=began&&title!=null&&body!=null&&titleMatches>=0,
                    "FRAME");
            binding=b;this.id=id;this.graph=graph;windowSet=set;this.window=window;this.task=task;this.parent=parent;
            taskToken=token;this.targetUid=targetUid;this.display=display;this.began=began;this.finished=finished;
            this.home=home;this.editor=editor;this.back=back;this.title=title;this.body=body;
            this.titleMatches=titleMatches;this.rowId=rowId;this.rowTitle=rowTitle;this.rowLabel=rowLabel;this.bodyNode=bodyNode;this.bodyLabel=bodyLabel;
        }
        JSONObject evidence()throws Exception{return new JSONObject().put("observation_id",id).put("graph_sha256",graph)
                .put("window_set_sha256",windowSet).put("window_id",window).put("task_id_android",task)
                .put("parent_task_id",parent).put("task_token_id",taskToken).put("target_uid",targetUid)
                .put("display_id",display).put("capture_started_elapsed_ms",began).put("capture_finished_elapsed_ms",finished)
                .put("home",home).put("editor",editor).put("title_sha256",hash(title)).put("raw_body_sha256",hash(body))
                .put("exact_title_matches",titleMatches);}
        public abstract void close();
    }
    static final class Step {
        final MotoNotesWriteWorkflow workflow;final Frame source;final int ordinal;
        final String id=UUID.randomUUID().toString(),action,node,label,value;
        private boolean entered,finished;
        private Step(MotoNotesWriteWorkflow w,Frame source,int ordinal,String action,String node,String label){
            workflow=w;this.source=source;this.ordinal=ordinal;this.action=action;this.node=node;this.label=label;value="type".equals(action)?w.plan.content:null;
        }
        void enter(Frame exact,long now){workflow.frame(exact,now);workflow.current(this,now);need(source==exact&&!entered&&!finished,"STEP_REPLAY_OR_SOURCE");entered=true;}
        void requireEntered(long now){workflow.current(this,now);need(entered&&!finished,"STEP_NOT_ENTERED");}
        JSONObject evidence()throws Exception{
            JSONObject result=new JSONObject().put("schema","hepta.general-moto-notes-child.v1")
                .put("child_id",id).put("ordinal",ordinal).put("action",action).put("observation_id",source.id)
                .put("node_id",node==null?JSONObject.NULL:node).put("node_label",label==null?JSONObject.NULL:label)
                .put("parent_model_run_id",workflow.binding.modelRun).put("actor_kind","tool_workflow")
                .put("model_issued",false).put("replay_allowed",false);
            if(value!=null)result.put("replacement_kind","original_owner_literal_after_observed_extra_lf")
                    .put("observed_extra_lf",OBSERVED_EXTRA_LF).put("source_body_sha256",hash(source.body))
                    .put("text_sha256",hash(value)).put("text_utf8_bytes",value.getBytes(StandardCharsets.UTF_8).length);
            return result;
        }
    }
    interface IO {
        long now();
        void requireCurrent(Binding exact)throws Exception;
        Frame capture(Binding exact)throws Exception;
        void pause(long millis)throws Exception;
        void claim(Step step)throws Exception;
        JSONObject dispatch(Step step)throws Exception;
        void terminal(JSONObject terminal)throws Exception;
    }
    final Binding binding;final NotallyWriteWorkflow.Plan plan;
    final String id=UUID.randomUUID().toString().replace("-","");
    final long started,deadline;
    private Step active;private boolean entered,retired,createAccepted,draftObserved,leftAccepted,reopenAccepted,complete,bodyReplacementIssued,bodyReplacementAccepted;
    private int anchorTask=-1,anchorParent=-1,issued;
    private String anchorToken,finalGraph,finalSet,finalTitle,finalBody,replacementSourceBodySha;
    private int finalWindow=-1;
    private final JSONArray steps=new JSONArray(),reads=new JSONArray();
    private String failure;
    MotoNotesWriteWorkflow(Binding binding,NotallyWriteWorkflow.Plan plan,long now){
        need(binding!=null&&plan!=null&&now>=0&&now<binding.workDeadline&&now<=Long.MAX_VALUE-MAX_WORKFLOW_MS,"ORIGINAL_BUDGET");
        plan.requireOwner(binding.owner);
        FixedIntentTools.validateNotesTitle(FixedIntentTools.NOTES_CREATE,plan.title);
        FixedIntentTools.forAction(FixedIntentTools.NOTES_CREATE).validatePayload(plan.content);
        this.binding=binding;this.plan=plan;started=now;deadline=Math.min(binding.workDeadline,now+MAX_WORKFLOW_MS);
    }
    private void live(long now){need(!retired&&now>=started&&now<deadline&&now<binding.workDeadline,"RETIRED_OR_EXPIRED");}
    private void frame(Frame f,long now){
        live(now);need(f!=null&&f.binding==binding&&f.finished<=now&&now-f.finished<MAX_FRAME_AGE_MS
                &&f.display==binding.display&&f.targetUid==binding.target.fullUid,"FRAME_STALE_OR_FOREIGN");
        if(anchorTask<0){anchorTask=f.task;anchorParent=f.parent;anchorToken=f.taskToken;}
        need(f.task==anchorTask&&f.parent==anchorParent&&f.taskToken.equals(anchorToken),"ORIGINAL_OWNED_LEAF_CHANGED");
    }
    private Step issue(Frame f,String action,String node,String label,long now){
        frame(f,now);need(active==null&&issued<4,"CHILD_LIMIT");
        if(CREATE.equals(action))need(issued==0&&!createAccepted&&f.home&&f.titleMatches==0,"NEW_DRAFT_SOURCE");
        else if("type".equals(action)){
            need(issued==1&&createAccepted&&!bodyReplacementIssued&&!draftObserved&&!leftAccepted
                    &&f.editor&&bodyReplacementOffered(f.title,f.body)&&node!=null&&node.matches("n[0-9]{1,5}")
                    &&node.equals(f.bodyNode)&&label!=null&&!label.isEmpty()&&label.equals(f.bodyLabel),"ORIGINAL_DRAFT_BODY_REPLACEMENT_REQUIRED");
            bodyReplacementIssued=true;replacementSourceBodySha=hash(f.body);
        }
        else if("back".equals(action))need(issued==(bodyReplacementAccepted?2:1)&&createAccepted&&draftObserved&&!leftAccepted
                &&(!bodyReplacementIssued||bodyReplacementAccepted)&&f.editor&&f.back&&exact(f),"CREATED_EDITOR_BACK_REQUIRED");
        else need("click".equals(action)&&issued==(bodyReplacementAccepted?3:2)&&leftAccepted&&!reopenAccepted&&f.home
                &&f.titleMatches==1&&node!=null&&node.equals(f.rowId)&&plan.title.equals(f.rowTitle)&&label!=null&&label.equals(f.rowLabel),"UNIQUE_SAVED_ROW_REQUIRED");
        active=new Step(this,f,++issued,action,node,label);return active;
    }
    private void current(Step step,long now){live(now);need(active==step&&step.workflow==this,"FOREIGN_CHILD");}
    /** Receipt data never authorizes a replay. The live Step has already entered
     * through the original Run claim. Ordinary AX records the no-replay contract
     * in its exact child evidence; direct SEND/system Back also publish it at the
     * top level. A present top-level value must always be the Boolean false. */
    private void requireReturnedChild(Step step,JSONObject receipt)throws Exception{
        JSONObject expected=step.evidence(),actual=receipt.getJSONObject("tool_workflow");
        need(actual.length()==expected.length(),"RETURN_CHILD_SHAPE");
        for(java.util.Iterator<String> keys=expected.keys();keys.hasNext();){
            String key=keys.next();
            need(java.util.Objects.equals(expected.get(key),actual.get(key)),"RETURN_CHILD_BINDING");
        }
        need("tool_workflow".equals(receipt.getString("actor_kind"))
                &&Boolean.FALSE.equals(receipt.get("model_issued"))
                &&binding.modelRun.equals(receipt.getString("parent_model_run_id"))
                &&binding.modelReceiptSha.equals(receipt.getString("model_receipt_sha256")),"RETURN_CHILD_PARENT");
        if(receipt.has("replay_allowed")){
            need(Boolean.FALSE.equals(receipt.get("replay_allowed")),"RETURN_REPLAY_NOT_FORBIDDEN");
        }else{
            need(("type".equals(step.action)||"click".equals(step.action)||"back".equals(step.action))
                    &&!receipt.has("input_route")&&!receipt.has("window_set_sha256")&&!receipt.has("image_sha256")
                    &&"unchanged_complete_graph".equals(receipt.getString("target_continuity"))
                    &&step.source.graph.equals(receipt.getString("source_graph_sha256"))
                    &&step.source.windowSet.equals(receipt.getString("source_window_set_sha256")),"RETURN_ORDINARY_AX_CHILD_REQUIRED");
        }
    }
    private void returned(Step step,JSONObject receipt,long now)throws Exception{
        current(step,now);need(step.entered&&!step.finished&&receipt!=null,"RETURN_WITHOUT_ORIGINAL_ENTRY");
        need(Boolean.TRUE.equals(receipt.get("accepted"))&&Boolean.TRUE.equals(receipt.get("dispatch_attempted"))
                &&Boolean.FALSE.equals(receipt.get("physical_input"))
                &&binding.task.equals(receipt.getString("task_id"))&&binding.generation.equals(receipt.getString("generation"))
                &&binding.ownerSha.equals(receipt.getString("owner_sha256"))
                &&binding.authorizationSha.equals(receipt.getString("authorization_sha256"))
                &&binding.target.sha256.equals(receipt.getString("target_sha256"))
                &&binding.modelRun.equals(receipt.getString("model_run_id"))
                &&step.source.id.equals(receipt.getString("observation_id"))
                &&step.action.equals(receipt.getString("action"))&&receipt.getInt("display_id")==binding.display
                &&receipt.getInt("task_id_android")==anchorTask,"RETURN_BINDING_OR_EFFECT_UNCONFIRMED");
        requireReturnedChild(step,receipt);
        if(CREATE.equals(step.action)){
            need(receipt.has("root_notes_receipt")&&receipt.getJSONObject("root_notes_receipt").getBoolean("validated")
                    &&!receipt.getJSONObject("root_notes_receipt").getBoolean("saved_note_verified"),"DRAFT_RECEIPT_REQUIRED");
            createAccepted=true;
        }else if("type".equals(step.action)){
            need(bodyReplacementIssued&&!bodyReplacementAccepted&&step.value.equals(plan.content)
                    &&step.node.equals(receipt.getString("node_id"))
                    &&hash(plan.content).equals(receipt.getString("text_sha256"))
                    &&receipt.getInt("text_utf8_bytes")==plan.content.getBytes(StandardCharsets.UTF_8).length
                    &&"unchanged_complete_graph".equals(receipt.getString("target_continuity")),
                    "ORIGINAL_LITERAL_BODY_EFFECT_REQUIRED");
            bodyReplacementAccepted=true;
        }else if("back".equals(step.action))leftAccepted=true;
        else reopenAccepted=true;
        step.finished=true;active=null;steps.put(new JSONObject().put("child",step.evidence()).put("return",receipt));
    }
    private boolean exact(Frame f){return plan.title.equals(f.title)&&bodyMatches(plan.content,f.body);}
    /** Preserve all OWNER characters. Only the renderer's single final LF may
     * be additional; never trim or normalize the supplied payload itself. */
    static boolean bodyMatches(String expected,String actual){return expected!=null&&actual!=null
            &&(expected.equals(actual)||(expected+"\n").equals(actual));}
    /** This recognizes only the observed mutation and grants no success. It
     * preserves every OWNER character, including its original terminal LF. */
    static boolean originalBodyWithExtraLf(String expected,String actual){
        if(expected==null||actual==null||actual.length()!=expected.length()+OBSERVED_EXTRA_LF
                ||!actual.startsWith(expected))return false;
        for(int i=expected.length();i<actual.length();i++)if(actual.charAt(i)!='\n')return false;
        return true;
    }
    boolean bodyReplacementOffered(String title,String body){
        return !retired&&createAccepted&&!draftObserved&&!leftAccepted&&!bodyReplacementAccepted
                &&(!bodyReplacementIssued||active!=null&&"type".equals(active.action))
                &&plan.title.equals(title)&&originalBodyWithExtraLf(plan.content,body);
    }
    boolean bodyWasReplaced(){return bodyReplacementAccepted;}
    private Frame ready(IO io,boolean editor)throws Exception{return ready(io,editor,false);}
    private Frame ready(IO io,boolean editor,boolean offerLiteralReplacement)throws Exception{
        final long until=Math.min(deadline,io.now()+READINESS_MS);
        for(int i=0;i<MAX_READINESS_READS;i++){
            io.requireCurrent(binding);need(io.now()<until,"READINESS_DEADLINE");
            Frame f=io.capture(binding);boolean keep=false;
            try{need(io.now()<until,"READINESS_DEADLINE");frame(f,io.now());reads.put(f.evidence());
                if(editor?f.editor&&(exact(f)||offerLiteralReplacement&&bodyReplacementOffered(f.title,f.body)):f.home){keep=true;return f;}
            }finally{if(!keep)f.close();}
            if(i+1<MAX_READINESS_READS){need(io.now()+100<until,"READINESS_DEADLINE");io.pause(100);}
        }
        throw new IllegalStateException("MOTO_NOTES_EXPECTED_PAGE_NOT_READ_BACK");
    }
    JSONObject execute(IO io)throws Exception{
        need(io!=null&&!entered&&!retired,"WORKFLOW_REPLAY");entered=true;
        try{
            io.requireCurrent(binding);
            try(Frame first=io.capture(binding)){
                frame(first,io.now());reads.put(first.evidence());
                Step create=issue(first,CREATE,null,null,io.now());io.claim(create);
                returned(create,io.dispatch(create),io.now());
            }
            try(Frame draft=ready(io,true,true)){
                if(!exact(draft)){
                    Step replace=issue(draft,"type",draft.bodyNode,draft.bodyLabel,io.now());io.claim(replace);
                    returned(replace,io.dispatch(replace),io.now());
                }else leave(io,draft);
            }
            if(bodyReplacementAccepted)try(Frame corrected=ready(io,true)){
                leave(io,corrected);
            }
            try(Frame list=ready(io,false)){
                Step reopen=issue(list,"click",list.rowId,list.rowLabel,io.now());io.claim(reopen);
                returned(reopen,io.dispatch(reopen),io.now());
            }
            try(Frame reopened=ready(io,true);Frame stable=io.capture(binding)){
                frame(stable,io.now());reads.put(stable.evidence());io.requireCurrent(binding);
                need(!reopened.id.equals(stable.id)&&reopened.window==stable.window&&reopened.graph.equals(stable.graph)
                        &&reopened.windowSet.equals(stable.windowSet)&&stable.editor&&exact(stable)
                        &&reopened.title.equals(stable.title)&&reopened.body.equals(stable.body),"REOPEN_READBACK_NOT_STABLE");
                finalGraph=stable.graph;finalSet=stable.windowSet;finalWindow=stable.window;finalTitle=stable.title;finalBody=stable.body;complete=true;
            }
        }catch(Exception error){failure=error.getClass().getSimpleName()+": "+String.valueOf(error.getMessage());throw error;}
        finally{retired=true;io.terminal(result());}
        return result();
    }
    private void leave(IO io,Frame draft)throws Exception{
        need(draft.editor&&exact(draft),"EXACT_DRAFT_VALUES_REQUIRED");
        draftObserved=true;
        Step back=issue(draft,"back",null,null,io.now());io.claim(back);
        returned(back,io.dispatch(back),io.now());
    }
    boolean left(){return createAccepted&&draftObserved&&leftAccepted;}
    boolean verifiedView(String target,String graph,String set,int window,String title,String body){
        return complete&&retired&&binding.target.sha256.equals(target)&&finalGraph.equals(graph)&&finalSet.equals(set)
                &&window==finalWindow&&finalTitle.equals(title)&&finalBody.equals(body)
                &&plan.title.equals(title)&&bodyMatches(plan.content,body);
    }
    JSONObject progress()throws Exception{return new JSONObject().put("schema","hepta.general-moto-public-draft-progress.v1")
            .put("workflow_id",id).put("binding",binding.evidence()).put("public_intent_accepted",createAccepted)
            .put("created_editor_title_body_observed",draftObserved).put("leave_editor_accepted",leftAccepted)
            .put("unique_title_reopen_accepted",reopenAccepted).put("two_fresh_reopen_reads_verified",complete)
            .put("blank_editor_observed",false).put("title_typed_by_ax",false).put("body_typed_by_ax",bodyReplacementAccepted)
            .put("body_replacement_attempted",bodyReplacementIssued).put("body_replacement_accepted",bodyReplacementAccepted)
            .put("replay_allowed",false).put("retired",retired).put("workflow_deadline_elapsed_ms",deadline)
            .put("original_run_deadline_elapsed_ms",binding.workDeadline);}
    JSONObject result()throws Exception{return new JSONObject().put("schema",SCHEMA).put("workflow_id",id)
            .put("binding",binding.evidence()).put("progress",progress()).put("goal_verified",complete)
            .put("began_elapsed_ms",started).put("deadline_elapsed_ms",deadline).put("actor_kind","tool_workflow")
            .put("model_decisions",1).put("model_reported_complete",false).put("automatic_retry",false)
            .put("terminal_record_grants_authority",false)
            .put("fixed_intent_outcome","draft_opened").put("saved_note_proven_by_intent",false)
            .put("body_replacement_source_sha256",replacementSourceBodySha==null?JSONObject.NULL:replacementSourceBodySha)
            .put("body_replacement_extra_lf",bodyReplacementIssued?OBSERVED_EXTRA_LF:0)
            .put("raw_body_normalization","exact or one additional WebView document terminal LF; OWNER unchanged")
            .put("raw_readback_body_sha256",finalBody==null?JSONObject.NULL:hash(finalBody))
            .put("expected_body_sha256",hash(plan.content)).put("steps",steps).put("reads",reads)
            .put("error",failure==null?JSONObject.NULL:failure).put("physical_input_count",0)
            .put("database_byte_equality_claimed",false).put("model_done_synthesized",false);}
    static String hash(String value){need(value!=null,"TEXT_REQUIRED");return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    private static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static boolean digest(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static void need(boolean ok,String error){if(!ok)throw new IllegalStateException("MOTO_NOTES_"+error);}
}
