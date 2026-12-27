package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/**
 * Five bounded children of one accepted local-model write_note proposal.
 * This class has no Android input, process, network, shell or file API.
 * Production IO must retain the original General capture/dispatch/lease gates.
 */
final class NotallyWriteWorkflow {
    static final String SCHEMA="hepta.notally-write-workflow.v1";
    static final String PLAN_SCHEMA="hepta.notally-write-plan.v1";
    static final String CHILD_SCHEMA="hepta.notally-write-child.v1";
    static final String PACKAGE="com.philkes.notallyx";
    static final long MAX_WORKFLOW_MS=120000,MAX_FRAME_AGE_MS=5000;
    static final int INPUTS=5,MAX_RAW_BYTES=16384;

    static final class Plan {
        final String raw,title,content,sha;
        private Plan(String raw,String title,String content){
            this.raw=raw;this.title=title;this.content=content;sha=hash(raw);
        }
        static Plan parse(String raw){
            need(raw!=null&&raw.getBytes(StandardCharsets.UTF_8).length<=MAX_RAW_BYTES,"PLAN_SIZE");
            java.util.Map<String,String> fields=new FlatStrings(raw).read();
            need(fields.size()==3&&fields.containsKey("tool")&&fields.containsKey("title")&&fields.containsKey("content"),
                    "PLAN_FIELDS");
            need("write_note".equals(fields.get("tool")),"PLAN_TOOL");
            String title=fields.get("title"),content=fields.get("content");
            text(title);text(content);need(title.codePointCount(0,title.length())<=120,"PLAN_TITLE_BOUND");
            need(GeneralAppTextContract.permitsTypeText(title)&&GeneralAppTextContract.permitsTypeText(content),"PLAN_TEXT_BOUND");
            return new Plan(raw,title,content);
        }
        void requireOwner(String owner){
            GeneralAppNoteFields.Fields fields=GeneralAppNoteFields.parse(owner);
            need(!fields.ambiguous&&GeneralAppNoteFields.writeRequested(fields)
                    &&!GeneralAppNoteFields.writeForbidden(fields)
                    &&title.equals(fields.title)&&content.equals(fields.body),"PLAN_DIFFERS_FROM_EXPLICIT_OWNER");
            // The existing Notally reopen mapper offers no dangerous title as a row.
            need(!GeneralAppNotes.danger(title),"TITLE_NOT_ELIGIBLE_FOR_EXISTING_REOPEN_CONTRACT");
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("schema",PLAN_SCHEMA).put("tool","write_note")
                    .put("raw_proposal_sha256",sha).put("title_sha256",hash(title)).put("content_sha256",hash(content))
                    .put("title_utf8_bytes",bytes(title)).put("content_utf8_bytes",bytes(content))
                    .put("model_values_grant_authority",false);
        }
    }

    /** Live object identity is authority; these strings only describe its subject. */
    static final class Binding {
        final Object authority;
        final String task,owner,ownerSha,generation,targetSha,authorizationSha,runtimeGeneration,runtimeConfigSha;
        final String modelRun,modelReceiptSha,requestObservation;
        final int ownerUid,targetUid,displayId;
        final long workDeadline;
        Binding(Object authority,String task,String owner,String generation,String targetSha,String authorizationSha,
                String runtimeGeneration,String runtimeConfigSha,String modelRun,String modelReceiptSha,String requestObservation,
                int ownerUid,int targetUid,int displayId,long workDeadline){
            need(authority!=null&&id(task)&&id(runtimeGeneration)&&id(modelRun)&&id(requestObservation)
                    &&generation!=null&&generation.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")&&digest(targetSha)&&digest(modelReceiptSha)
                    &&digest(authorizationSha)&&digest(runtimeConfigSha)&&owner!=null
                    &&ownerUid>=10000&&ownerUid<90000&&targetUid/100000==10
                    &&targetUid%100000>=10000&&targetUid%100000<90000&&displayId>1&&workDeadline>0,"BINDING");
            this.authority=authority;this.task=task;this.owner=owner;ownerSha=hash(owner);this.generation=generation;
            this.targetSha=targetSha;this.authorizationSha=authorizationSha;this.runtimeGeneration=runtimeGeneration;
            this.runtimeConfigSha=runtimeConfigSha;this.modelRun=modelRun;this.modelReceiptSha=modelReceiptSha;this.requestObservation=requestObservation;
            this.ownerUid=ownerUid;this.targetUid=targetUid;this.displayId=displayId;this.workDeadline=workDeadline;
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("task_id",task).put("owner_sha256",ownerSha).put("generation",generation)
                    .put("target_sha256",targetSha).put("authorization_sha256",authorizationSha)
                    .put("runtime_generation",runtimeGeneration).put("runtime_config_sha256",runtimeConfigSha)
                    .put("parent_model_run_id",modelRun).put("model_receipt_sha256",modelReceiptSha).put("request_observation_id",requestObservation)
                    .put("owner_uid",ownerUid).put("target_user",10).put("target_uid",targetUid)
                    .put("target_package",PACKAGE).put("display_id",displayId).put("original_work_deadline",workDeadline)
                    .put("serialized_binding_grants_authority",false);
        }
    }

    enum Role {CREATE,TITLE,BODY,REOPEN}
    static final class Choice {
        final Role role;final String node,label;
        Choice(Role role,String node,String label){
            need(role!=null&&node!=null&&node.matches("n[0-9]{1,5}")&&label!=null&&!label.isEmpty(),"CHOICE");
            ObservedTargetLabels.requireProjectedLabel(label);this.role=role;this.node=node;this.label=label;
        }
    }
    /** Immutable facts copied from one still-owned complete live General observation. */
    static abstract class Frame implements AutoCloseable {
        final Binding binding;final String id,graphSha,windowSetSha,title,content;
        final int windowId,androidTaskId;final long started,completed;
        final boolean home,editor,backOffered,existingTitleVisible,created,blankObserved,titleAccepted,bodyAccepted,
                titleCommitted,leftAccepted,reopenAccepted,independentVerified;
        final List<Choice> choices;
        Frame(Binding binding,String id,String graphSha,String windowSetSha,int windowId,int androidTaskId,
                long started,long completed,String title,String content,boolean home,boolean editor,
                boolean backOffered,boolean existingTitleVisible,boolean created,boolean blankObserved,
                boolean titleAccepted,boolean bodyAccepted,boolean titleCommitted,boolean leftAccepted,
                boolean reopenAccepted,boolean independentVerified,List<Choice> choices){
            need(binding!=null&&id(id)&&digest(graphSha)&&digest(windowSetSha)&&windowId>=0&&androidTaskId>0
                    &&started>=0&&completed>=started&&title!=null&&content!=null&&choices!=null,"FRAME_FIELDS");
            this.binding=binding;this.id=id;this.graphSha=graphSha;this.windowSetSha=windowSetSha;
            this.windowId=windowId;this.androidTaskId=androidTaskId;this.started=started;this.completed=completed;
            this.title=title;this.content=content;this.home=home;this.editor=editor;this.backOffered=backOffered;
            this.existingTitleVisible=existingTitleVisible;this.created=created;this.blankObserved=blankObserved;
            this.titleAccepted=titleAccepted;this.bodyAccepted=bodyAccepted;this.titleCommitted=titleCommitted;
            this.leftAccepted=leftAccepted;this.reopenAccepted=reopenAccepted;this.independentVerified=independentVerified;
            this.choices=Collections.unmodifiableList(new ArrayList<Choice>(choices));
        }
        Choice one(Role role){
            Choice only=null;int count=0;for(Choice choice:choices)if(choice.role==role){only=choice;count++;}
            need(count==1,"ROLE_MISSING_OR_AMBIGUOUS_"+role);return only;
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("observation_id",id).put("graph_sha256",graphSha)
                    .put("window_set_sha256",windowSetSha).put("window_id",windowId).put("task_id_android",androidTaskId)
                    .put("started_elapsed_ms",started).put("completed_elapsed_ms",completed)
                    .put("home",home).put("editor",editor).put("title_sha256",hash(title)).put("content_sha256",hash(content));
        }
        public abstract void close()throws Exception;
    }

    interface IO {
        long now();
        void requireCurrent(Binding original)throws Exception;
        Frame capture(Binding original)throws Exception;
        void publishClaim(Step original,Frame source)throws Exception;
        Returned dispatch(Step original,Frame source)throws Exception;
        void publishTerminal(JSONObject result)throws Exception;
    }
    static final class Returned {
        final Step step;final JSONObject receipt;
        Returned(Step step,JSONObject receipt){need(step!=null&&receipt!=null,"RETURN_REQUIRED");this.step=step;this.receipt=receipt;}
    }

    static final class Step {
        private final NotallyWriteWorkflow workflow;
        final String id=UUID.randomUUID().toString().replace("-","");
        final int ordinal;
        final Frame source;
        final String action,node,label,value,role;
        private boolean entered,returned;
        private Step(NotallyWriteWorkflow owner,int ordinal,Frame source,String action,Choice choice,String value,String role){
            workflow=owner;this.ordinal=ordinal;this.source=source;this.action=action;
            node=choice==null?null:choice.node;label=choice==null?null:choice.label;this.value=value;this.role=role;
        }
        Binding binding(){return workflow.binding;}
        String workflowId(){return workflow.id;}
        synchronized void enter(Frame actual)throws Exception{
            need(!entered&&!returned&&source==actual,"CHILD_REPLAY_OR_FOREIGN_FRAME");requireCurrent();entered=true;
        }
        void requireCurrent()throws Exception{workflow.requireStep(this);}
        synchronized void requireEntered()throws Exception{requireCurrent();need(entered&&!returned,"CHILD_NOT_IN_FLIGHT");}
        JSONObject evidence()throws Exception{
            return new JSONObject().put("schema",CHILD_SCHEMA).put("workflow_id",workflow.id).put("child_id",id)
                    .put("child_index",ordinal).put("actor_kind","tool_workflow").put("model_issued",false)
                    .put("parent_model_run_id",binding().modelRun).put("proposal_sha256",workflow.plan.sha)
                    .put("source_observation_id",source.id).put("semantic_role",role).put("action",action)
                    .put("node_id",nil(node)).put("value_sha256",value==null?JSONObject.NULL:hash(value))
                    .put("original_workflow_deadline",workflow.deadline)
                    .put("replay_allowed",false).put("serialized_record_grants_authority",false);
        }
    }
    static final class Failure extends Exception {
        final JSONObject result;
        Failure(String code,Exception cause,JSONObject result){super(code,cause);this.result=result;}
    }

    final String id=UUID.randomUUID().toString().replace("-","");
    final Binding binding;final Plan plan;final long began,deadline;
    private final Thread thread=Thread.currentThread();
    private final Set<String> observations=new HashSet<>();
    private final JSONArray children=new JSONArray();
    private boolean used,retired;private Step active;private IO io;
    private int dispatched,accepted;private long lastObserved;
    NotallyWriteWorkflow(Binding binding,Plan plan,long now){
        need(binding!=null&&plan!=null&&now>=0&&now<binding.workDeadline&&now<=Long.MAX_VALUE-MAX_WORKFLOW_MS,
                "WORKFLOW_BUDGET");
        plan.requireOwner(binding.owner);
        this.binding=binding;this.plan=plan;began=now;lastObserved=now;deadline=Math.min(binding.workDeadline,now+MAX_WORKFLOW_MS);
    }

    JSONObject execute(IO runtime)throws Failure{
        synchronized(this){need(!used&&!retired&&runtime!=null&&Thread.currentThread()==thread,"WORKFLOW_REPLAY_OR_THREAD");used=true;io=runtime;}
        String phase="workflow_preparation";
        try{
            requireCurrent();
            for(int index=0;index<INPUTS;index++){
                phase="child_source_capture";requireCurrent();
                try(Frame frame=runtime.capture(binding)){
                    phase="child_preparation";requireFrame(frame);
                    Step step=choose(index,frame);
                    active=step;
                    phase="child_claim_publication";runtime.publishClaim(step,frame);
                    phase="child_currentness";requireStep(step);
                    dispatched++;
                    phase="child_dispatch";Returned response=runtime.dispatch(step,frame);
                    phase="child_return_validation";
                    need(response!=null&&response.step==step,"FOREIGN_CHILD_RETURN");
                    step.requireEntered();
                    validateReturned(step,response.receipt);
                    step.returned=true;accepted++;
                    children.put(new JSONObject().put("child",step.evidence()).put("source",frame.evidence())
                            .put("returned_receipt_sha256",hash(response.receipt.toString()))
                            .put("returned_receipt",response.receipt));
                    active=null;phase="child_source_close";
                }
            }
            JSONObject result;
            phase="final_source_capture";
            try(Frame finalFrame=runtime.capture(binding)){
                phase="final_validation";requireFrame(finalFrame);requireFinal(finalFrame);
                result=result(true,null).put("final_observation",finalFrame.evidence())
                        .put("verification_scope","fresh owned Notally AX after this workflow created, edited, left and reopened the unique title")
                        .put("database_byte_equality_claimed",false);
                phase="final_source_close";
            }
            phase="terminal_publication";requireCurrent();
            runtime.publishTerminal(result);
            return result;
        }catch(Exception failure){
            JSONObject result;
            try{result=result(false,code(failure));}
            catch(Exception evidenceFailure){failure.addSuppressed(evidenceFailure);result=new JSONObject();}
            try{result.put("failure_diagnostic",failureDiagnostic(failure,phase,active));}
            catch(Exception diagnosticUnavailable){failure.addSuppressed(diagnosticUnavailable);}
            try{runtime.publishTerminal(result);}catch(Exception publication){failure.addSuppressed(publication);}
            throw new Failure("NOTALLY_WORKFLOW_STOPPED_"+code(failure),failure,result);
        }finally{retired=true;active=null;io=null;}
    }
    private void requireCurrent()throws Exception{
        need(used&&!retired&&Thread.currentThread()==thread&&io!=null,"WORKFLOW_RETIRED");
        io.requireCurrent(binding);
        long now=io.now();need(now>=began&&now<deadline,"WORKFLOW_DEADLINE");
    }
    private void requireFrame(Frame frame)throws Exception{
        requireCurrent();long now=io.now();
        need(frame!=null&&frame.binding==binding&&frame.started>=lastObserved&&frame.completed>=frame.started
                &&frame.completed<=now&&now-frame.completed<=MAX_FRAME_AGE_MS&&observations.add(frame.id),"FRAME_STALE_OR_FOREIGN");
        lastObserved=frame.completed;
    }
    private Step choose(int index,Frame frame){
        switch(index){
            case 0:
                need(frame.home&&!frame.editor&&!frame.created&&!frame.leftAccepted&&!frame.reopenAccepted
                        &&!frame.existingTitleVisible,"INITIAL_NEW_NOTE_LIST_REQUIRED");
                return new Step(this,1,frame,"click",frame.one(Role.CREATE),null,"create_note");
            case 1:
                need(frame.editor&&!frame.home&&frame.created&&frame.blankObserved&&!frame.titleAccepted&&!frame.bodyAccepted
                        &&!frame.leftAccepted&&!frame.reopenAccepted&&frame.title.isEmpty()&&frame.content.isEmpty(),"NEW_BLANK_EDITOR_REQUIRED");
                return new Step(this,2,frame,"type",frame.one(Role.TITLE),plan.title,"title_value");
            case 2:
                need(frame.editor&&frame.created&&frame.blankObserved&&frame.titleAccepted&&frame.titleCommitted
                        &&!frame.bodyAccepted&&!frame.leftAccepted&&!frame.reopenAccepted
                        &&plan.title.equals(frame.title)&&frame.content.isEmpty(),"TITLE_READBACK_REQUIRED");
                return new Step(this,3,frame,"type",frame.one(Role.BODY),plan.content,"body_value");
            case 3:
                need(frame.editor&&frame.created&&frame.blankObserved&&frame.titleAccepted&&frame.titleCommitted
                        &&frame.bodyAccepted&&!frame.leftAccepted&&!frame.reopenAccepted&&frame.backOffered
                        &&plan.title.equals(frame.title)&&plan.content.equals(frame.content),"EDITOR_READBACK_REQUIRED");
                return new Step(this,4,frame,"back",null,null,"leave_created_editor");
            case 4:
                need(frame.home&&!frame.editor&&frame.created&&frame.blankObserved&&frame.titleAccepted
                        &&frame.bodyAccepted&&frame.titleCommitted&&frame.leftAccepted&&!frame.reopenAccepted,"RETURNED_LIST_REQUIRED");
                return new Step(this,5,frame,"click",frame.one(Role.REOPEN),null,"reopen_exact_title");
            default:throw new IllegalStateException("NOTALLY_WORKFLOW_CHILD_LIMIT");
        }
    }
    private void requireFinal(Frame frame){
        need(accepted==INPUTS&&frame.editor&&!frame.home&&frame.created&&frame.blankObserved&&frame.titleAccepted
                &&frame.bodyAccepted&&frame.titleCommitted&&frame.leftAccepted&&frame.reopenAccepted
                &&frame.independentVerified&&plan.title.equals(frame.title)&&plan.content.equals(frame.content),"FINAL_REOPEN_READBACK_REQUIRED");
    }
    private void requireStep(Step step)throws Exception{
        requireCurrent();need(step!=null&&step.workflow==this&&active==step&&!step.returned
                &&step.ordinal==accepted+1&&step.ordinal<=INPUTS&&step.source.binding==binding
                &&io.now()>=step.source.completed&&io.now()-step.source.completed<=90000,"CHILD_RETIRED_OR_REPLAYED");
    }
    private void validateReturned(Step step,JSONObject value)throws Exception{
        need("hepta.general-app-action-attempt.v1".equals(value.getString("schema"))
                &&binding.task.equals(value.getString("task_id"))&&binding.ownerSha.equals(value.getString("owner_sha256"))
                &&binding.authorizationSha.equals(value.getString("authorization_sha256"))
                &&binding.generation.equals(value.getString("generation"))&&binding.targetSha.equals(value.getString("target_sha256"))
                &&binding.modelRun.equals(value.getString("model_run_id"))&&binding.modelReceiptSha.equals(value.getString("model_receipt_sha256"))
                &&step.source.id.equals(value.getString("observation_id"))
                &&step.action.equals(value.getString("action"))&&value.getInt("display_id")==binding.displayId
                &&Boolean.TRUE.equals(value.get("accepted"))&&Boolean.TRUE.equals(value.get("dispatch_attempted"))
                &&Boolean.FALSE.equals(value.get("physical_input"))&&!value.has("error")
                &&"tool_workflow".equals(value.getString("actor_kind"))&&Boolean.FALSE.equals(value.get("model_issued")),
                "CHILD_RETURN_NOT_ACCEPTED");
        JSONObject child=value.getJSONObject("tool_workflow");
        need(id.equals(child.getString("workflow_id"))&&step.id.equals(child.getString("child_id"))
                &&step.ordinal==child.getInt("child_index")&&plan.sha.equals(child.getString("proposal_sha256"))
                &&binding.modelRun.equals(child.getString("parent_model_run_id")),"CHILD_RETURN_PROVENANCE");
        need(step.source.graphSha.equals(value.getString("graph_sha256")),"CHILD_RETURN_GRAPH");
        if(!"back".equals(step.action))need(step.node.equals(value.getString("node_id")),"CHILD_RETURN_NODE");
        if(step.value!=null)need(hash(step.value).equals(value.getString("text_sha256"))
                &&bytes(step.value)==value.getInt("text_utf8_bytes"),"CHILD_RETURN_TEXT");
    }
    private JSONObject result(boolean verified,String failure)throws Exception{
        return new JSONObject().put("schema",SCHEMA).put("workflow_id",id).put("binding",binding.evidence())
                .put("plan",plan.evidence()).put("actor_kind","tool_workflow").put("model_decisions",1)
                .put("child_dispatch_calls",dispatched).put("accepted_child_inputs",accepted).put("maximum_inputs",INPUTS)
                .put("children",children).put("goal_verified",verified).put("model_reported_complete",false)
                .put("cleanup_known",false).put("cleanup_claimed",false).put("physical_input_count",0)
                .put("external_model_used",false).put("began_elapsed_ms",began).put("deadline_elapsed_ms",deadline)
                .put("effects_may_have_occurred",dispatched>0).put("automatic_retry",false)
                .put("failure_code",nil(failure)).put("terminal_record_grants_authority",false);
    }

    private static final class FlatStrings {
        private final String raw;private int pos;
        FlatStrings(String raw){this.raw=raw;}
        java.util.Map<String,String> read(){
            java.util.Map<String,String> values=new java.util.LinkedHashMap<>();
            ws();take('{');ws();
            if(peek('}')){pos++;ws();need(pos==raw.length(),"PLAN_TRAILING_DATA");return values;}
            while(true){
                ws();String key=string();ws();take(':');ws();String value=string();
                need(!values.containsKey(key),"PLAN_DUPLICATE_FIELD");values.put(key,value);
                need(values.size()<=3,"PLAN_EXTRA_FIELD");ws();
                if(peek('}')){pos++;break;}
                take(',');
            }
            ws();need(pos==raw.length(),"PLAN_TRAILING_DATA");return values;
        }
        private String string(){
            take('"');StringBuilder out=new StringBuilder();boolean ended=false;
            while(pos<raw.length()){
                char c=raw.charAt(pos++);
                if(c=='"'){ended=true;break;}
                need(c>=0x20,"PLAN_CONTROL_CHARACTER");
                if(c=='\\'){
                    need(pos<raw.length(),"PLAN_ESCAPE");char escaped=raw.charAt(pos++);
                    switch(escaped){
                        case '"':out.append('"');break;case '\\':out.append('\\');break;case '/':out.append('/');break;
                        case 'b':out.append('\b');break;case 'f':out.append('\f');break;case 'n':out.append('\n');break;
                        case 'r':out.append('\r');break;case 't':out.append('\t');break;
                        case 'u':
                            need(pos+4<=raw.length(),"PLAN_UNICODE_ESCAPE");int number=0;
                            for(int i=0;i<4;i++){int n=Character.digit(raw.charAt(pos++),16);need(n>=0,"PLAN_UNICODE_ESCAPE");number=(number<<4)|n;}
                            out.append((char)number);break;
                        default:throw new IllegalStateException("NOTALLY_WORKFLOW_PLAN_ESCAPE");
                    }
                }else out.append(c);
            }
            need(ended,"PLAN_UNTERMINATED_STRING");String value=out.toString();unicode(value);return value;
        }
        private boolean peek(char c){return pos<raw.length()&&raw.charAt(pos)==c;}
        private void take(char c){need(peek(c),"PLAN_JSON_SYNTAX");pos++;}
        private void ws(){while(pos<raw.length()&&" \t\r\n".indexOf(raw.charAt(pos))>=0)pos++;}
    }
    static String hash(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    private static int bytes(String value){return value.getBytes(StandardCharsets.UTF_8).length;}
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    private static boolean digest(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static void text(String value){
        need(value!=null&&!value.isEmpty()&&!value.trim().isEmpty()&&value.length()<=2048&&bytes(value)<=4096,"PLAN_TEXT_BOUND");
        unicode(value);
        for(int i=0;i<value.length();i++){char c=value.charAt(i);need(!Character.isISOControl(c)||c=='\r'||c=='\n'||c=='\t',"PLAN_TEXT_CONTROL");}
    }
    private static void unicode(String value){
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if(Character.isHighSurrogate(c)){need(i+1<value.length()&&Character.isLowSurrogate(value.charAt(i+1)),"PLAN_UNPAIRED_SURROGATE");i++;}
            else need(!Character.isLowSurrogate(c),"PLAN_UNPAIRED_SURROGATE");
        }
    }
    /** Diagnostic only. A typed stale code is not evidence of zero effects. */
    private static JSONObject failureDiagnostic(Exception failure,String phase,Step pending)throws Exception{
        String originalCode=null;
        if(failure instanceof GeneralAppObservation.StaleFrame){
            String value=failure.getMessage();
            if(value!=null&&value.matches("GENERAL_APP_[A-Z0-9_]{1,100}"))originalCode=value;
        }
        return new JSONObject().put("schema","hepta.notally-workflow-failure-diagnostic.v1")
                .put("phase",phase).put("exception_class",failure.getClass().getName())
                .put("original_stale_code",nil(originalCode))
                .put("pending_child_id",pending==null?JSONObject.NULL:pending.id)
                .put("pending_child_index",pending==null?JSONObject.NULL:pending.ordinal)
                .put("source_observation_id",pending==null?JSONObject.NULL:pending.source.id)
                .put("input_effects_classified",false).put("grants_action_authority",false);
    }
    private static String code(Exception failure){
        String message=failure.getMessage();
        return message!=null&&message.matches("NOTALLY_WORKFLOW_[A-Z0-9_]{1,100}")?message:failure.getClass().getSimpleName();
    }
    private static Object nil(String value){return value==null?JSONObject.NULL:value;}
    private static void need(boolean value,String code){if(!value)throw new IllegalStateException("NOTALLY_WORKFLOW_"+code);}
}
