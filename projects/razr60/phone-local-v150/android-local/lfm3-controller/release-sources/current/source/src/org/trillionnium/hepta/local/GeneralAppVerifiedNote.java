package org.trillionnium.hepta.local;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Reads an immutable, completed note's original proof. Creates no task or authority. */
final class GeneralAppVerifiedNote {
    interface Source {
        byte[] read(String name,int maximum)throws Exception;
        default byte[] readOrdinary(String name,int maximum)throws Exception {return read(name,maximum);}
        default byte[] readMini15(String worker,String name,int maximum)throws Exception {
            throw new java.io.IOException("original Mini15 note model record unavailable");
        }
        default byte[] readLiteRtTerminal(String task,String receiptSha,int maximum)throws Exception {
            throw new java.io.IOException("original LiteRT note cleanup record unavailable");
        }
    }
    final String task,generation,workflow,title,body,terminalSha,workflowSha,planSha;
    final ProfileInstallation target;
    private GeneralAppVerifiedNote(String task,String generation,String workflow,NotallyWriteWorkflow.Plan plan,
            ProfileInstallation target,byte[] terminal,byte[] workflowBytes,byte[] planBytes){
        this.task=task;this.generation=generation;this.workflow=workflow;this.title=plan.title;this.body=plan.content;
        this.target=target;terminalSha=sha(terminal);workflowSha=sha(workflowBytes);planSha=sha(planBytes);
    }
    static GeneralAppVerifiedNote moto(String task,String generation,String workflow,NotallyWriteWorkflow.Plan plan,
            ProfileTarget target,byte[] terminal,byte[] workflowBytes,byte[] planBytes){
        return new GeneralAppVerifiedNote(task,generation,workflow,plan,target,terminal,workflowBytes,planBytes);
    }
    String applicationLabel(){return target instanceof ProfileTarget?"Moto笔记":"Notally";}
    /** Ordinary model rounds stay ordinary; there is no fabricated typed plan or child workflow. */
    static GeneralAppVerifiedNote ordinary(String task,String generation,String title,String body,
            ExplicitProfileTarget target,byte[] terminal){
        return new GeneralAppVerifiedNote(task,generation,title,body,target,terminal);
    }
    private GeneralAppVerifiedNote(String task,String generation,String title,String body,
            ExplicitProfileTarget target,byte[] terminal){
        this.task=task;this.generation=generation;this.title=title;this.body=body;this.target=target;
        workflow=null;workflowSha=null;planSha=null;terminalSha=sha(terminal);
    }
    static GeneralAppVerifiedNote read(String task,int ownerUid,Source source)throws Exception {
        need(id(task)&&ownerUid>=10000&&ownerUid<90000&&source!=null,"SUBJECT");
        byte[] ownerBytes=source.read("task-owner.json",32768),terminalBytes=source.read("RESULT.json",1048576);
        JSONObject owner=json(ownerBytes),terminal=json(terminalBytes);
        schema(owner,"hepta.general-app-task.v1");schema(terminal,"hepta.general-app-task-terminal.v1");
        eq(task,owner,"task_id");eq(task,terminal,"task_id");
        String generation=string(owner,"generation"),instruction=string(owner,"owner"),ownerSha=hash(instruction);
        need(generation.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"),"GENERATION");
        eq(ownerSha,owner,"owner_sha256");eq(ownerSha,terminal,"owner_sha256");eq(generation,terminal,"generation");
        eq(digest(owner,"intent_sha256"),terminal,"intent_sha256");
        if(terminal.opt("moto_notes_tool_workflow") instanceof JSONObject)
            return GeneralAppMotoNoteHistory.read(task,ownerUid,source,ownerBytes,terminalBytes);
        if(GeneralAppMini15NoteHistory.applies(owner)){
            // Choose an immutable proof domain; flags alone never prove a note or grant input.
            Object typed=terminal.get("tool_workflow_complete");
            for(String key:new String[]{"calculator_tool_workflow","product_search_tool_workflow","calendar_date_tool"})
                nil(terminal,key);
            if(Boolean.FALSE.equals(typed)){
                nil(terminal,"notally_tool_workflow");
                return GeneralAppMini15NoteHistory.read(task,ownerUid,source,ownerBytes,terminalBytes);
            }
            need(Boolean.TRUE.equals(typed)&&terminal.get("notally_tool_workflow") instanceof JSONObject,
                    "MINI5_TYPED_OR_ORDINARY_PROOF_DOMAIN");
            // Continue through every original typed-plan, five-child and independent-readback check.
        }
        for(String key:new String[]{"goal_verified","tool_workflow_complete","cleanup_known","cancellation_worker_drained","visual_capture_drained"})yes(terminal,key);
        for(String key:new String[]{"model_reported_complete","external_model_used","cancellation_worker_failed"})no(terminal,key);
        nil(terminal,"error");number(terminal,"physical_input_count",0);number(terminal,"model_rounds",1);number(terminal,"action_attempts",5);
        JSONObject modelCleanup=terminal.getJSONObject("model_cleanup");yes(modelCleanup,"cleanup_known");
        yes(modelCleanup,"process_exit_observed");yes(modelCleanup,"receipt_valid");eq(task,modelCleanup,"task_id");
        GeneralAppNoteModelCleanup.verify(task,ownerUid,owner,terminal,source);
        ExplicitProfileTarget target=ExplicitProfileTarget.fromWire(string(owner,"target_wire"));
        need(GeneralAppNotallyNotes.supports(target)&&target.profile.userId==10&&target.profile.parentUserId==0,"TARGET");
        eq(target.sha256,terminal,"target_sha256");
        JSONObject embedded=terminal.getJSONObject("notally_tool_workflow");String workflow=string(embedded,"workflow_id");need(id(workflow),"WORKFLOW_ID");
        byte[] workflowBytes=source.read("notally-workflow-"+workflow+".json",524288);
        byte[] planBytes=source.read("notally-plan-"+workflow+".json",32768);
        JSONObject work=json(workflowBytes),proposal=json(planBytes);need(same(work,embedded),"WORKFLOW_RECORD");
        schema(work,NotallyWriteWorkflow.SCHEMA);schema(proposal,GeneralAppNotallyWriteTool.PLAN_SCHEMA);
        eq(workflow,work,"workflow_id");eq(workflow,proposal,"workflow_id");
        yes(work,"goal_verified");nil(work,"failure_code");
        for(String key:new String[]{"model_reported_complete","cleanup_known","cleanup_claimed","automatic_retry","external_model_used","terminal_record_grants_authority","database_byte_equality_claimed"})no(work,key);
        eq("tool_workflow",work,"actor_kind");number(work,"model_decisions",1);number(work,"maximum_inputs",5);
        number(work,"child_dispatch_calls",5);number(work,"accepted_child_inputs",5);number(work,"physical_input_count",0);
        JSONObject binding=work.getJSONObject("binding");need(same(binding,proposal.getJSONObject("binding")),"PROPOSAL_BINDING");
        eq(task,binding,"task_id");eq(generation,binding,"generation");eq(ownerSha,binding,"owner_sha256");
        eq(target.sha256,binding,"target_sha256");eq(NotallyWriteWorkflow.PACKAGE,binding,"target_package");
        number(binding,"owner_uid",ownerUid);number(binding,"target_user",10);number(binding,"target_uid",target.fullUid);
        no(binding,"serialized_binding_grants_authority");int display=(int)integer(binding,"display_id");need(display>1,"DISPLAY");
        String authorization=digest(owner.getJSONObject("authorization"),"authorization_sha256");
        eq(ownerSha,owner.getJSONObject("authorization"),"instruction_sha256");eq(authorization,binding,"authorization_sha256");
        eq(string(owner,"runtime_generation"),binding,"runtime_generation");eq(string(owner,"runtime_generation"),terminal,"runtime_generation");
        eq(digest(owner,"runtime_config_sha256"),binding,"runtime_config_sha256");
        String run=string(binding,"parent_model_run_id"),modelReceipt=digest(binding,"model_receipt_sha256");need(id(run),"MODEL_RUN");
        eq(run,proposal,"model_run_id");eq(modelReceipt,proposal,"model_receipt_sha256");
        for(String key:new String[]{"proposal_is_business_success","serialized_record_grants_authority","external_model_used"})no(proposal,key);
        NotallyWriteWorkflow.Plan plan=NotallyWriteWorkflow.Plan.parse(string(proposal,"raw_model_output"));plan.requireOwner(instruction);
        eq(plan.sha,proposal,"raw_model_output_sha256");need(same(plan.evidence(),proposal.getJSONObject("proposal"))&&same(plan.evidence(),work.getJSONObject("plan")),"PLAN_HASHES");
        JSONArray steps=terminal.getJSONArray("steps");need(steps.length()==1,"TERMINAL_STEPS");JSONObject step=steps.getJSONObject(0);
        eq("tool_workflow",step,"actor_kind");no(step,"model_issued");need(same(work,step.getJSONObject("workflow")),"STEP_WORKFLOW");
        JSONArray children=work.getJSONArray("children");need(children.length()==5,"FIVE_CHILDREN");
        String[] roles={"create_note","title_value","body_value","leave_created_editor","reopen_exact_title"};
        String[] actions={"click","type","type","back","click"};
        Set<String> childIds=new HashSet<String>(),attemptIds=new HashSet<String>(),sources=new HashSet<String>();
        long deadline=integer(work,"deadline_elapsed_ms"),last=integer(work,"began_elapsed_ms");
        need(last>=0&&deadline>last&&deadline-last<=NotallyWriteWorkflow.MAX_WORKFLOW_MS&&deadline<=integer(binding,"original_work_deadline"),"ORIGINAL_BUDGET");
        String[] graphs=new String[5];
        for(int i=0;i<5;i++){
            JSONObject row=children.getJSONObject(i),child=row.getJSONObject("child"),frame=row.getJSONObject("source"),receipt=row.getJSONObject("returned_receipt");
            schema(child,NotallyWriteWorkflow.CHILD_SCHEMA);schema(receipt,"hepta.general-app-action-attempt.v1");
            String childId=string(child,"child_id"),attempt=string(receipt,"attempt_id"),observation=string(frame,"observation_id");
            need(id(childId)&&childIds.add(childId)&&attempt.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")&&attemptIds.add(attempt)&&id(observation)&&sources.add(observation),"CHILD_IDENTITY");
            eq(workflow,child,"workflow_id");number(child,"child_index",i+1);eq(roles[i],child,"semantic_role");eq(actions[i],child,"action");
            eq(run,child,"parent_model_run_id");eq(plan.sha,child,"proposal_sha256");eq(observation,child,"source_observation_id");
            eq("tool_workflow",child,"actor_kind");no(child,"model_issued");no(child,"replay_allowed");no(child,"serialized_record_grants_authority");number(child,"original_workflow_deadline",deadline);
            byte[] receiptBytes=source.read("attempt-"+attempt+".result.json",131072);
            need(same(json(receiptBytes),receipt)&&sha(receiptBytes).equals(digest(row,"returned_receipt_sha256")),"CHILD_ORIGINAL_HASH");
            for(String key:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256"})eq(string(binding,key),receipt,key);
            eq(run,receipt,"model_run_id");eq(modelReceipt,receipt,"model_receipt_sha256");eq(observation,receipt,"observation_id");
            eq(actions[i],receipt,"action");eq("tool_workflow",receipt,"actor_kind");no(receipt,"model_issued");
            yes(receipt,"accepted");yes(receipt,"dispatch_attempted");no(receipt,"physical_input");no(receipt,"requires_human_confirmation");nil(receipt,"confirmation_nonce");
            need(!receipt.has("error")&&same(child,receipt.getJSONObject("tool_workflow")),"CHILD_RETURN");number(receipt,"display_id",display);
            graphs[i]=digest(frame,"graph_sha256");eq(graphs[i],receipt,"graph_sha256");
            if(i!=3)eq(string(child,"node_id"),receipt,"node_id");
            if(i==1||i==2){String value=i==1?plan.title:plan.content;eq(hash(value),child,"value_sha256");eq(hash(value),receipt,"text_sha256");number(receipt,"text_utf8_bytes",value.getBytes(StandardCharsets.UTF_8).length);}
            long started=integer(frame,"started_elapsed_ms"),completed=integer(frame,"completed_elapsed_ms"),returned=integer(receipt,"finished_elapsed_ms");
            need(started>=last&&completed>=started&&returned>=completed&&returned<deadline,"CHILD_SEQUENCE");last=returned;
        }
        JSONObject finalFrame=work.getJSONObject("final_observation");String firstId=string(finalFrame,"observation_id"),lastId=string(terminal,"last_observation_id");
        need(id(firstId)&&id(lastId)&&!firstId.equals(lastId)&&!sources.contains(firstId)&&!sources.contains(lastId),"INDEPENDENT_READS");
        byte[] firstBytes=source.read("observation-"+firstId+".json",524288),lastBytes=source.read("observation-"+lastId+".json",524288);
        need(sha(lastBytes).equals(digest(terminal,"last_observation_sha256")),"TERMINAL_OBSERVATION_HASH");
        JSONObject first=json(firstBytes),finalRead=json(lastBytes);
        verifyObservation(first,firstId,binding,target,plan,graphs);verifyObservation(finalRead,lastId,binding,target,plan,graphs);
        eq(digest(finalFrame,"graph_sha256"),first,"graph_sha256");eq(digest(finalFrame,"window_set_sha256"),first,"window_set_sha256");
        eq(hash(plan.title),finalFrame,"title_sha256");eq(hash(plan.content),finalFrame,"content_sha256");yes(finalFrame,"editor");no(finalFrame,"home");
        number(first,"window_id",integer(finalFrame,"window_id"));number(first,"task_id_android",integer(finalFrame,"task_id_android"));
        number(first,"started_elapsed_ms",integer(finalFrame,"started_elapsed_ms"));number(first,"finished_elapsed_ms",integer(finalFrame,"completed_elapsed_ms"));
        need(integer(first,"started_elapsed_ms")>=last&&integer(finalRead,"started_elapsed_ms")>=integer(first,"finished_elapsed_ms")
                &&same(first.getJSONArray("nodes"),finalRead.getJSONArray("nodes"))&&same(first.getJSONArray("window_set"),finalRead.getJSONArray("window_set")),"INDEPENDENT_READBACK");
        eq(digest(first,"graph_sha256"),finalRead,"graph_sha256");eq(digest(first,"window_set_sha256"),finalRead,"window_set_sha256");
        need(same(terminal.getJSONObject("result_proof"),finalRead.getJSONObject("goal_proof")),"TERMINAL_GOAL_PROOF");
        return new GeneralAppVerifiedNote(task,generation,workflow,plan,target,terminalBytes,workflowBytes,planBytes);
    }
    private static void verifyObservation(JSONObject observation,String id,JSONObject binding,ExplicitProfileTarget target,
            NotallyWriteWorkflow.Plan plan,String[] graphs)throws Exception {
        schema(observation,"hepta.general-app-observation.v1");eq(id,observation,"observation_id");
        for(String key:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256"})eq(string(binding,key),observation,key);
        yes(observation,"complete");yes(observation,"goal_verified");eq(target.packageName,observation,"package");
        number(observation,"display_id",integer(binding,"display_id"));number(observation,"physical_input_count",0);no(observation,"observation_alone_grants_input");
        long start=integer(observation,"started_elapsed_ms"),end=integer(observation,"finished_elapsed_ms");need(start>=0&&end>=start,"READ_CLOCK");
        JSONArray windows=observation.getJSONArray("window_set");need(windows.length()==1,"ONE_WINDOW");JSONObject window=windows.getJSONObject(0);
        eq(target.packageName,window,"package");number(window,"id",integer(observation,"window_id"));number(window,"task",integer(observation,"task_id_android"));number(window,"display",integer(binding,"display_id"));number(window,"type",1);yes(window,"root_refreshed");
        JSONObject before=observation.getJSONObject("window_before"),after=observation.getJSONObject("window_after");
        for(JSONObject proof:new JSONObject[]{before,after}){
            schema(proof,"hepta.profile-window-ownership.v1");eq(string(binding,"generation"),proof,"generation");eq(target.sha256,proof,"target_identity_sha256");
            number(proof,"user_id",10);number(proof,"user_serial",target.profile.serial);number(proof,"full_uid",target.fullUid);
            number(proof,"display_id",integer(binding,"display_id"));number(proof,"window_id",integer(observation,"window_id"));number(proof,"task_id",integer(observation,"task_id_android"));
            need(integer(proof,"parent_task_id")>0&&integer(proof,"observed_elapsed_ms")>=start&&integer(proof,"observed_elapsed_ms")<=end&&integer(proof,"expires_elapsed_ms")>=end,"OWNERSHIP_TIME");
            no(proof,"serialized_token_is_authority");no(proof,"grants_action_authority");
        }
        eq(string(before,"task_token_id"),after,"task_token_id");number(after,"parent_task_id",integer(before,"parent_task_id"));
        JSONObject goal=observation.getJSONObject("goal_proof");schema(goal,"hepta.general-notes-saved-reopened-ax.v1");yes(goal,"verified");
        eq(string(binding,"owner_sha256"),goal,"owner_sha256");eq(target.sha256,goal,"target_sha256");eq(digest(observation,"graph_sha256"),goal,"graph_sha256");
        no(goal,"model_report_is_proof");no(goal,"database_byte_equality_claimed");eq(hash(plan.content),goal,"raw_body_sha256");eq(hash(plan.content),goal,"readback_body_sha256");
        JSONObject progress=goal.getJSONObject("progress");eq(string(binding,"owner_sha256"),progress,"owner_sha256");
        for(String key:new String[]{"exact_title_body_task","local_write_requested","create_accepted","blank_editor_observed","title_type_accepted","body_type_accepted","title_observed_in_editor","leave_editor_accepted","reopen_exact_title_accepted"})yes(progress,key);
        no(progress,"explicit_write_forbidden");String[] keys={"create_graph","title_graph","body_graph","leave_graph","reopen_graph"};for(int i=0;i<5;i++)eq(graphs[i],progress,keys[i]);
        JSONObject text=goal.getJSONObject("entry_text");
        eq(plan.title,text,"raw_title_text");eq(plan.title,text,"interpreted_title_text");eq(plan.content,text,"raw_body_text");eq(plan.content,text,"interpreted_body_text");
        for(String key:new String[]{"raw_title_sha256","interpreted_title_sha256"})eq(hash(plan.title),text,key);
        for(String key:new String[]{"raw_body_sha256","interpreted_body_sha256"})eq(hash(plan.content),text,key);
        no(text,"raw_node_text_modified");no(text,"title_hint_interpreted_as_empty");no(text,"body_hint_interpreted_as_empty");
        JSONArray nodes=observation.getJSONArray("nodes");need(nodes.length()>0&&nodes.length()<=2048,"NODE_BOUND");
        Set<String> ids=new HashSet<String>(),paths=new HashSet<String>();JSONObject title=null,body=null;
        for(int i=0;i<nodes.length();i++){JSONObject node=nodes.getJSONObject(i);String n=string(node,"id");need(ids.add(n)&&paths.add(string(node,"path")),"DUPLICATE_NODE");
            if(n.equals(string(goal,"title_node")))title=node;if(n.equals(string(goal,"body_node")))body=node;}
        need(title!=null&&body!=null&&title!=body,"READBACK_NODES");
        verifyNode(title,plan.title,"EnterTitle",integer(observation,"window_id"));verifyNode(body,plan.content,"EnterBody",integer(observation,"window_id"));
    }
    private static void verifyNode(JSONObject node,String expected,String resource,long window)throws Exception {
        eq(expected,node,"text");eq("com.philkes.notallyx:id/"+resource,node,"resource");eq("android.widget.EditText",node,"class");
        yes(node,"visible");yes(node,"enabled");yes(node,"editable");no(node,"password");no(node,"showing_hint_text");number(node,"window",window);
    }
    static JSONObject json(byte[] bytes)throws Exception {
        need(bytes!=null&&bytes.length>0,"EMPTY_RECORD");String value=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        JSONTokener tokens=new JSONTokener(value);Object parsed=tokens.nextValue();need(parsed instanceof JSONObject&&tokens.nextClean()==0,"JSON_RECORD");return (JSONObject)parsed;
    }
    static boolean same(Object a,Object b)throws Exception {
        if(a instanceof JSONObject&&b instanceof JSONObject){JSONObject x=(JSONObject)a,y=(JSONObject)b;if(x.length()!=y.length())return false;for(Iterator<String> it=x.keys();it.hasNext();){String k=it.next();if(!y.has(k)||!same(x.get(k),y.get(k)))return false;}return true;}
        if(a instanceof JSONArray&&b instanceof JSONArray){JSONArray x=(JSONArray)a,y=(JSONArray)b;if(x.length()!=y.length())return false;for(int i=0;i<x.length();i++)if(!same(x.get(i),y.get(i)))return false;return true;}
        return a==JSONObject.NULL?b==JSONObject.NULL:a!=null&&a.equals(b);
    }
    static String string(JSONObject value,String key)throws Exception {Object x=value.get(key);need(x instanceof String,"STRING_"+key);return (String)x;}
    private static String digest(JSONObject value,String key)throws Exception {String x=string(value,key);need(x.matches("[0-9a-f]{64}"),"DIGEST_"+key);return x;}
    static long integer(JSONObject value,String key)throws Exception {Object x=value.get(key);need(x instanceof Integer||x instanceof Long,"INTEGER_"+key);return ((Number)x).longValue();}
    private static void number(JSONObject value,String key,long expected)throws Exception {need(integer(value,key)==expected,"NUMBER_"+key);}
    private static void eq(String expected,JSONObject value,String key)throws Exception {need(expected.equals(string(value,key)),"MATCH_"+key);}
    private static void yes(JSONObject value,String key)throws Exception {need(Boolean.TRUE.equals(value.get(key)),"TRUE_"+key);}
    private static void no(JSONObject value,String key)throws Exception {need(Boolean.FALSE.equals(value.get(key)),"FALSE_"+key);}
    private static void nil(JSONObject value,String key)throws Exception {need(value.has(key)&&value.get(key)==JSONObject.NULL,"NULL_"+key);}
    private static void schema(JSONObject value,String expected)throws Exception {eq(expected,value,"schema");}
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    static String sha(byte[] bytes){return GeneralAppContract.sha(bytes);}
    private static String hash(String value){return sha(value.getBytes(StandardCharsets.UTF_8));}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException("VERIFIED_NOTE_"+code);}
}
