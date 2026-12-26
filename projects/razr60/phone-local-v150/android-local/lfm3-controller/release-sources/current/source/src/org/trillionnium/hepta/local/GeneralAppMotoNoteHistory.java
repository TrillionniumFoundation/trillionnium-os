package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileNotesTarget;
import org.trillionnium.hepta.background.ProfileTarget;

/** Historical display only. Original proof never creates current input/cleanup authority. */
final class GeneralAppMotoNoteHistory {
    static final String WORKFLOW="hepta.general-moto-notes-workflow.v3-strict-body";
    static final String GOAL="hepta.general-moto-notes-saved-reopened-ax.v3-strict-body";
    static final String BODY_POLICY="exact OWNER title and body including CR/LF; no normalization";
    private GeneralAppMotoNoteHistory(){}
    static GeneralAppVerifiedNote read(String task,int uid,GeneralAppVerifiedNote.Source source,
            byte[] ownerBytes,byte[] terminalBytes)throws Exception {
        JSONObject owner=json(ownerBytes),terminal=json(terminalBytes);
        schema(owner,"hepta.general-app-task.v1");schema(terminal,"hepta.general-app-task-terminal.v1");
        eq(task,owner,"task_id");eq(task,terminal,"task_id");
        String instruction=text(owner,"owner"),ownerSha=hash(instruction),generation=text(owner,"generation");
        need(id(task)&&uuid(generation)&&uid>=10000&&uid<90000,"SUBJECT");
        eq(ownerSha,owner,"owner_sha256");eq(ownerSha,terminal,"owner_sha256");eq(generation,terminal,"generation");
        eq(digest(owner,"intent_sha256"),terminal,"intent_sha256");
        ProfileTarget target=ProfileTarget.fromWire(text(owner,"target_wire"));ProfileNotesTarget.requireTarget(target);
        eq(target.sha256,terminal,"target_sha256");
        for(String key:new String[]{"goal_verified","tool_workflow_complete","cleanup_known",
                "cancellation_worker_drained","visual_capture_drained"})yes(terminal,key);
        for(String key:new String[]{"model_reported_complete","external_model_used","cancellation_worker_failed"})no(terminal,key);
        nil(terminal,"error");number(terminal,"physical_input_count",0);number(terminal,"model_rounds",1);
        for(String key:new String[]{"notally_tool_workflow","calculator_tool_workflow",
                "product_search_tool_workflow","product_detail_tool_workflow","calendar_date_tool"})nil(terminal,key);
        eq(ModelProfile.QWEN35_4B.id,owner,"model_profile");eq(text(owner,"model_profile"),terminal,"model_profile");
        eq("npu",owner,"compute");
        JSONObject cleanup=terminal.getJSONObject("model_cleanup");
        yes(cleanup,"cleanup_known");yes(cleanup,"process_exit_observed");yes(cleanup,"receipt_valid");
        eq(task,cleanup,"task_id");GeneralAppNoteModelCleanup.verify(task,uid,owner,terminal,source);

        JSONObject embedded=terminal.getJSONObject("moto_notes_tool_workflow");
        String workflow=text(embedded,"workflow_id");need(id(workflow),"WORKFLOW_ID");
        byte[] workBytes=source.read("moto-notes-workflow-"+workflow+".json",524288);
        byte[] planBytes=source.read("moto-notes-plan-"+workflow+".json",32768);
        JSONObject work=json(workBytes),proposal=json(planBytes);need(same(work,embedded),"ORIGINAL_WORKFLOW");
        schema(work,WORKFLOW);schema(proposal,"hepta.general-moto-notes-model-binding.v1");
        eq(workflow,work,"workflow_id");eq(workflow,proposal,"workflow_id");
        yes(work,"goal_verified");nil(work,"error");number(work,"model_decisions",1);number(work,"physical_input_count",0);
        for(String key:new String[]{"model_reported_complete","automatic_retry","terminal_record_grants_authority",
                "saved_note_proven_by_intent","database_byte_equality_claimed","model_done_synthesized"})no(work,key);
        eq("tool_workflow",work,"actor_kind");eq("draft_opened",work,"fixed_intent_outcome");
        eq(BODY_POLICY,work,"raw_body_normalization");
        JSONObject binding=work.getJSONObject("binding");
        need(same(binding,proposal.getJSONObject("binding")),"PLAN_BINDING");
        eq(task,binding,"task_id");eq(ownerSha,binding,"owner_sha256");eq(generation,binding,"generation");
        eq(target.sha256,binding,"target_sha256");eq(target.apkHashes.get("base"),binding,"target_apk_sha256");
        eq(ProfileNotesTarget.PACKAGE,binding,"target_package");
        number(binding,"target_user",10);number(binding,"target_uid",target.fullUid);number(binding,"owner_uid",uid);
        no(binding,"serialized_binding_grants_authority");
        long display=integer(binding,"display_id");need(display>1,"OWN_DISPLAY");
        JSONObject authorization=owner.getJSONObject("authorization");
        eq(ownerSha,authorization,"instruction_sha256");
        eq(digest(authorization,"authorization_sha256"),binding,"authorization_sha256");
        String runtime=text(owner,"runtime_generation");need(id(runtime),"RUNTIME_ID");
        eq(runtime,binding,"runtime_generation");eq(runtime,terminal,"runtime_generation");
        eq(digest(owner,"runtime_config_sha256"),binding,"runtime_config_sha256");
        String model=text(binding,"parent_model_run_id"),modelReceipt=digest(binding,"model_receipt_sha256");
        need(id(model)&&id(text(binding,"request_observation_id")),"MODEL_ID");
        eq(model,proposal,"model_run_id");eq(modelReceipt,proposal,"model_receipt_sha256");
        for(String key:new String[]{"external_model_used","context_observation_used_as_model_input",
                "proposal_is_business_success","serialized_record_grants_authority"})no(proposal,key);
        number(proposal,"model_decisions",1);number(proposal,"physical_input_count",0);
        eq("tool_workflow",proposal,"child_actor_kind");
        NotallyWriteWorkflow.Plan plan=NotallyWriteWorkflow.Plan.parse(text(proposal,"raw_model_output"));
        plan.requireOwner(instruction);
        eq(plan.sha,proposal,"raw_model_output_sha256");need(same(plan.evidence(),proposal.getJSONObject("proposal")),"ORIGINAL_PLAN");
        eq(hash(plan.content),work,"expected_body_sha256");eq(hash(plan.content),work,"raw_readback_body_sha256");

        JSONObject qwen=proposal.getJSONObject("qwen_note_proposal");
        schema(qwen,GeneralAppQwenNoteProposal.SCHEMA);eq("original_qwen_npu_warm_task",qwen,"provider");
        eq(task,qwen,"task_id");eq(model,qwen,"model_run_id");eq(runtime,qwen,"runtime_generation");
        eq(digest(owner,"runtime_config_sha256"),qwen,"runtime_config_sha256");
        eq(text(owner,"model_profile"),qwen,"model_profile");eq("npu",qwen,"compute");
        number(qwen,"context_tokens",8192);eq(modelReceipt,qwen,"app_receipt_sha256");
        yes(qwen,"proposal_only");no(qwen,"grants_input_authority");no(qwen,"business_success_proven");
        JSONObject progress=work.getJSONObject("progress");
        schema(progress,"hepta.general-moto-public-draft-progress.v1");eq(workflow,progress,"workflow_id");
        need(same(binding,progress.getJSONObject("binding")),"PROGRESS_BINDING");
        for(String key:new String[]{"public_intent_accepted","created_editor_title_body_observed",
                "leave_editor_accepted","unique_title_reopen_accepted","two_fresh_reopen_reads_verified","retired"})yes(progress,key);
        for(String key:new String[]{"blank_editor_observed","title_typed_by_ax","replay_allowed"})no(progress,key);
        boolean replaced=bool(progress,"body_replacement_accepted");
        need(bool(progress,"body_replacement_attempted")==replaced&&bool(progress,"body_typed_by_ax")==replaced,"REPLACEMENT_COMPLETE");
        int count=replaced?4:3;number(terminal,"action_attempts",count);
        number(work,"body_replacement_extra_lf",replaced?40:0);
        if(replaced)eq(hash(extra(plan.content)),work,"body_replacement_source_sha256");
        else nil(work,"body_replacement_source_sha256");
        long began=integer(work,"began_elapsed_ms"),deadline=integer(work,"deadline_elapsed_ms");
        need(began>=0&&deadline>began&&deadline-began<=MotoNotesWriteWorkflow.MAX_WORKFLOW_MS
                &&deadline<=integer(binding,"original_work_deadline"),"ORIGINAL_DEADLINE");
        number(progress,"workflow_deadline_elapsed_ms",deadline);
        number(progress,"original_run_deadline_elapsed_ms",integer(binding,"original_work_deadline"));
        JSONArray outer=terminal.getJSONArray("steps");need(outer.length()==1,"ONE_MODEL_STEP");
        JSONObject originalStep=outer.getJSONObject(0);
        eq("tool_workflow",originalStep,"actor_kind");no(originalStep,"model_issued");
        need(same(work,originalStep.getJSONObject("workflow")),"TERMINAL_WORKFLOW_JOIN");

        JSONArray reads=work.getJSONArray("reads");
        need(reads.length()>=(replaced?6:5)&&reads.length()<=14,"READ_BOUND");
        Map<String,JSONObject> frames=new HashMap<>();long previous=began;
        long taskId=-1,parent=-1;String token=null;
        for(int i=0;i<reads.length();i++){
            JSONObject frame=reads.getJSONObject(i);String observation=text(frame,"observation_id");
            need(id(observation)&&frames.put(observation,frame)==null,"UNIQUE_READ");
            digest(frame,"graph_sha256");digest(frame,"window_set_sha256");
            digest(frame,"title_sha256");digest(frame,"raw_body_sha256");
            long start=integer(frame,"capture_started_elapsed_ms"),end=integer(frame,"capture_finished_elapsed_ms");
            need(start>=previous&&end>=start&&end<deadline,"READ_ORDER");previous=end;
            number(frame,"display_id",display);number(frame,"target_uid",target.fullUid);
            long t=integer(frame,"task_id_android"),p=integer(frame,"parent_task_id");
            String k=text(frame,"task_token_id");need(t>0&&p>0&&!k.isEmpty()&&integer(frame,"window_id")>=0,"OWNED_LEAF");
            if(taskId<0){taskId=t;parent=p;token=k;}
            need(t==taskId&&p==parent&&token.equals(k),"SAME_OWNED_LEAF");
            bool(frame,"home");bool(frame,"editor");
        }
        JSONArray steps=work.getJSONArray("steps");need(steps.length()==count,"CHILD_COUNT");
        String[] actions=replaced?new String[]{"notes.create","type","back","click"}:new String[]{"notes.create","back","click"};
        Set<String> childIds=new HashSet<>(),attemptIds=new HashSet<>(),usedReads=new HashSet<>();
        long returnedAt=began;
        for(int i=0;i<count;i++){
            JSONObject row=steps.getJSONObject(i),child=row.getJSONObject("child"),receipt=row.getJSONObject("return");
            schema(child,"hepta.general-moto-notes-child.v1");
            String childId=text(child,"child_id"),observation=text(child,"observation_id");
            need(uuid(childId)&&childIds.add(childId)&&usedReads.add(observation)&&frames.containsKey(observation),"CHILD_IDENTITY");
            JSONObject frame=frames.get(observation);number(child,"ordinal",i+1);
            eq(actions[i],child,"action");eq(model,child,"parent_model_run_id");
            eq("tool_workflow",child,"actor_kind");no(child,"model_issued");no(child,"replay_allowed");
            String attempt=text(receipt,"attempt_id");need(uuid(attempt)&&attemptIds.add(attempt),"ATTEMPT_IDENTITY");
            byte[] raw=source.read("attempt-"+attempt+".result.json",131072);
            need(same(json(raw),receipt),"ORIGINAL_CHILD_RECEIPT");
            schema(receipt,"hepta.general-app-action-attempt.v1");
            for(String key:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256"})
                eq(text(binding,key),receipt,key);
            eq(model,receipt,"model_run_id");eq(modelReceipt,receipt,"model_receipt_sha256");
            eq(observation,receipt,"observation_id");eq(actions[i],receipt,"action");
            eq("tool_workflow",receipt,"actor_kind");no(receipt,"model_issued");
            yes(receipt,"accepted");yes(receipt,"dispatch_attempted");no(receipt,"physical_input");
            eq(model,receipt,"parent_model_run_id");
            if(receipt.has("replay_allowed"))no(receipt,"replay_allowed");
            else {
                need(("type".equals(actions[i])||"click".equals(actions[i])||"back".equals(actions[i]))
                        &&!receipt.has("input_route")&&!receipt.has("window_set_sha256")&&!receipt.has("image_sha256"),
                        "ORIGINAL_ORDINARY_AX_CHILD_REQUIRED");
                eq("unchanged_complete_graph",receipt,"target_continuity");
                eq(digest(frame,"graph_sha256"),receipt,"source_graph_sha256");
                eq(digest(frame,"window_set_sha256"),receipt,"source_window_set_sha256");
            }
            no(receipt,"requires_human_confirmation");nil(receipt,"confirmation_nonce");
            need(!receipt.has("error")&&same(child,receipt.getJSONObject("tool_workflow")),"ACCEPTED_CHILD");
            number(receipt,"display_id",display);number(receipt,"task_id_android",taskId);
            eq(digest(frame,"graph_sha256"),receipt,"graph_sha256");
            long start=integer(frame,"capture_started_elapsed_ms"),end=integer(frame,"capture_finished_elapsed_ms");
            long finished=integer(receipt,"finished_elapsed_ms");
            need(start>=returnedAt&&finished>=end&&finished<deadline,"CHILD_SEQUENCE");returnedAt=finished;

            if(i==0){
                yes(frame,"home");number(frame,"exact_title_matches",0);
                JSONObject root=receipt.getJSONObject("root_notes_receipt");yes(root,"validated");no(root,"saved_note_verified");
            }else if("type".equals(actions[i])){
                yes(frame,"editor");eq(hash(plan.title),frame,"title_sha256");eq(hash(extra(plan.content)),frame,"raw_body_sha256");
                eq("original_owner_literal_after_observed_extra_lf",child,"replacement_kind");number(child,"observed_extra_lf",40);
                eq(hash(extra(plan.content)),child,"source_body_sha256");
                eq(text(child,"node_id"),receipt,"node_id");
                eq(hash(plan.content),child,"text_sha256");eq(hash(plan.content),receipt,"text_sha256");
                number(child,"text_utf8_bytes",plan.content.getBytes(StandardCharsets.UTF_8).length);
                number(receipt,"text_utf8_bytes",plan.content.getBytes(StandardCharsets.UTF_8).length);
                eq("unchanged_complete_graph",receipt,"target_continuity");
            }else if("back".equals(actions[i])){
                yes(frame,"editor");eq(hash(plan.title),frame,"title_sha256");eq(hash(plan.content),frame,"raw_body_sha256");
            }else {
                yes(frame,"home");number(frame,"exact_title_matches",1);
                eq(text(child,"node_id"),receipt,"node_id");
                eq(ObservedTargetLabels.project(plan.title),child,"node_label");
            }
        }
        JSONObject firstFrame=reads.getJSONObject(reads.length()-2),secondFrame=reads.getJSONObject(reads.length()-1);
        String firstId=text(firstFrame,"observation_id"),secondId=text(secondFrame,"observation_id");
        String lastId=text(terminal,"last_observation_id");
        need(id(lastId)&&!lastId.equals(firstId)&&!lastId.equals(secondId)&&!firstId.equals(secondId)
                &&!usedReads.contains(firstId)&&!usedReads.contains(secondId),"INDEPENDENT_FINAL_READS");
        byte[] firstBytes=source.read("observation-"+firstId+".json",524288);
        byte[] secondBytes=source.read("observation-"+secondId+".json",524288);
        byte[] lastBytes=source.read("observation-"+lastId+".json",524288);
        eq(sha(lastBytes),terminal,"last_observation_sha256");
        JSONObject[] originals={json(firstBytes),json(secondBytes),json(lastBytes)};
        String[] ids={firstId,secondId,lastId};JSONObject[] expectedFrames={firstFrame,secondFrame,null};
        long end=returnedAt;
        for(int i=0;i<originals.length;i++){
            JSONObject original=originals[i];
            verifyRead(original,ids[i],expectedFrames[i],binding,target,plan,work,replaced,i==2);
            need(integer(original,"started_elapsed_ms")>=end
                    &&integer(original,"finished_elapsed_ms")<=integer(binding,"original_work_deadline"),"FINAL_READ_ORDER");
            end=integer(original,"finished_elapsed_ms");
            number(original,"task_id_android",taskId);
            for(String key:new String[]{"window_before","window_after"}){
                JSONObject own=original.getJSONObject(key);
                number(own,"parent_task_id",parent);eq(token,own,"task_token_id");
            }
            if(i>0){
                for(String key:new String[]{"graph_sha256","window_set_sha256"})eq(text(originals[0],key),original,key);
                number(original,"window_id",integer(originals[0],"window_id"));
                need(same(originals[0].getJSONArray("nodes"),original.getJSONArray("nodes"))
                        &&same(originals[0].getJSONArray("window_set"),original.getJSONArray("window_set")),"STABLE_RAW_EDITOR");
            }
        }
        need(same(terminal.getJSONObject("result_proof"),originals[2].getJSONObject("goal_proof")),"FINAL_PROOF_JOIN");
        return GeneralAppVerifiedNote.moto(task,generation,workflow,plan,target,terminalBytes,workBytes,planBytes);
    }

    private static void verifyRead(JSONObject value,String id,JSONObject frame,JSONObject binding,
            ProfileTarget target,NotallyWriteWorkflow.Plan plan,JSONObject work,boolean replaced,boolean terminal)throws Exception {
        schema(value,"hepta.general-app-observation.v1");eq(id,value,"observation_id");
        for(String key:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256"})
            eq(text(binding,key),value,key);
        eq(target.packageName,value,"package");number(value,"display_id",integer(binding,"display_id"));
        yes(value,"complete");number(value,"physical_input_count",0);no(value,"observation_alone_grants_input");
        long start=integer(value,"started_elapsed_ms"),end=integer(value,"finished_elapsed_ms");
        need(start>=0&&end>=start,"CAPTURE_CLOCK");
        digest(value,"graph_sha256");digest(value,"window_set_sha256");
        if(frame!=null){
            yes(frame,"editor");no(frame,"home");
            eq(hash(plan.title),frame,"title_sha256");eq(hash(plan.content),frame,"raw_body_sha256");
            for(String key:new String[]{"graph_sha256","window_set_sha256"})eq(text(frame,key),value,key);
            for(String key:new String[]{"window_id","task_id_android"})number(value,key,integer(frame,key));
            number(value,"started_elapsed_ms",integer(frame,"capture_started_elapsed_ms"));
            number(value,"finished_elapsed_ms",integer(frame,"capture_finished_elapsed_ms"));
        }
        JSONArray windows=value.getJSONArray("window_set");need(windows.length()==1,"ONE_EDITOR_WINDOW");
        JSONObject window=windows.getJSONObject(0);
        number(window,"id",integer(value,"window_id"));number(window,"task",integer(value,"task_id_android"));
        number(window,"display",integer(binding,"display_id"));number(window,"type",1);
        eq(target.packageName,window,"package");yes(window,"root_refreshed");
        JSONObject before=value.getJSONObject("window_before"),after=value.getJSONObject("window_after");
        for(JSONObject own:new JSONObject[]{before,after}){
            schema(own,"hepta.profile-window-ownership.v1");eq(target.sha256,own,"target_identity_sha256");
            eq(text(binding,"generation"),own,"generation");
            number(own,"user_id",10);number(own,"user_serial",target.profile.serial);number(own,"full_uid",target.fullUid);
            number(own,"display_id",integer(binding,"display_id"));number(own,"window_id",integer(value,"window_id"));
            number(own,"task_id",integer(value,"task_id_android"));
            need(integer(own,"parent_task_id")>0&&!text(own,"task_token_id").isEmpty(),"OWNED_TASK_TOKEN");
            need(integer(own,"observed_elapsed_ms")>=start&&integer(own,"observed_elapsed_ms")<=end
                    &&integer(own,"expires_elapsed_ms")>=end,"OWNED_CAPTURE_INTERVAL");
            no(own,"serialized_token_is_authority");no(own,"grants_action_authority");
        }
        number(after,"parent_task_id",integer(before,"parent_task_id"));eq(text(before,"task_token_id"),after,"task_token_id");
        JSONObject proof=value.getJSONObject("goal_proof");
        schema(proof,GOAL);
        for(String key:new String[]{"owner_sha256","target_sha256","graph_sha256","window_set_sha256"})
            eq(text(value,key),proof,key);
        eq(plan.title,proof,"raw_title");eq(plan.content,proof,"raw_body");eq(hash(plan.content),proof,"raw_body_sha256");
        eq(BODY_POLICY,proof,"body_normalization");no(proof,"model_report_is_proof");no(proof,"database_byte_equality_claimed");
        if(terminal){
            yes(value,"goal_verified");yes(proof,"verified");no(proof,"title_typed_by_ax");
            need(bool(proof,"body_typed_by_ax")==replaced&&same(work,proof.getJSONObject("workflow")),"FINAL_WORKFLOW_PROOF");
        }else {
            // These captures precede workflow retirement. Raw readback is proof;
            // an earlier false goal flag must not be rewritten to a success.
            bool(value,"goal_verified");bool(proof,"verified");
        }
        JSONArray nodes=value.getJSONArray("nodes");need(nodes.length()>0&&nodes.length()<=2048,"NODE_BOUND");
        Map<String,JSONObject> byId=new HashMap<>();Set<String> paths=new HashSet<>();
        JSONObject web=null,body=null;int webs=0,bodies=0;
        for(int i=0;i<nodes.length();i++){
            JSONObject node=nodes.getJSONObject(i);String nodeId=text(node,"id");
            need(nodeId.matches("n[0-9]{1,5}")&&byId.put(nodeId,node)==null&&paths.add(text(node,"path")),"UNIQUE_RAW_NODE");
            number(node,"window",integer(value,"window_id"));
            if(safe(node)&&text(node,"class").endsWith("WebView")&&"NoteEditor".equals(text(node,"text"))){web=node;webs++;}
            if(safe(node)&&bool(node,"editable")&&text(node,"class").endsWith("EditText")&&action(node,2097152)){body=node;bodies++;}
        }
        JSONObject title=byId.get(text(proof,"title_node"));
        need(title!=null&&safe(title)&&"com.motorola.stylus:id/title".equals(text(title,"resource"))
                &&plan.title.equals(text(title,"text")),"RAW_TITLE");
        need(webs==1&&bodies==1&&body!=null&&text(proof,"body_node").equals(text(body,"id"))
                &&plan.content.equals(text(body,"text")),"RAW_LITERAL_BODY");
        String parent=text(body,"parent"),webId=text(web,"id");boolean descendant=false;
        for(int i=0;i<32&&!parent.isEmpty();i++){
            if(webId.equals(parent)){descendant=true;break;}
            JSONObject node=byId.get(parent);if(node==null)break;parent=text(node,"parent");
        }
        need(descendant,"BODY_IN_ORIGINAL_WEBVIEW");
    }

    private static boolean safe(JSONObject node)throws Exception{return bool(node,"visible")&&bool(node,"enabled")&&!bool(node,"password");}
    private static boolean action(JSONObject node,int expected)throws Exception{
        JSONArray actions=node.getJSONArray("actions");for(int i=0;i<actions.length();i++){
            Object value=actions.get(i);need(value instanceof Integer||value instanceof Long,"INTEGER_ACTION");
            if(((Number)value).longValue()==expected)return true;
        }return false;
    }
    private static JSONObject json(byte[] value)throws Exception{return GeneralAppVerifiedNote.json(value);}
    private static String sha(byte[] value){return GeneralAppVerifiedNote.sha(value);}
    private static String hash(String value){return sha(value.getBytes(StandardCharsets.UTF_8));}
    private static String text(JSONObject value,String key)throws Exception{return GeneralAppVerifiedNote.string(value,key);}
    private static long integer(JSONObject value,String key)throws Exception{return GeneralAppVerifiedNote.integer(value,key);}
    private static boolean same(Object first,Object second)throws Exception{return GeneralAppVerifiedNote.same(first,second);}
    private static boolean bool(JSONObject value,String key)throws Exception{
        Object found=value.get(key);need(found instanceof Boolean,"BOOLEAN_"+key);return Boolean.TRUE.equals(found);
    }
    private static String digest(JSONObject value,String key)throws Exception{
        String found=text(value,key);need(found.matches("[0-9a-f]{64}"),"DIGEST_"+key);return found;
    }
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    private static boolean uuid(String value){return value!=null&&value.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static void schema(JSONObject value,String expected)throws Exception{eq(expected,value,"schema");}
    private static void eq(String expected,JSONObject value,String key)throws Exception{need(expected.equals(text(value,key)),"MATCH_"+key);}
    private static void number(JSONObject value,String key,long expected)throws Exception{need(integer(value,key)==expected,"NUMBER_"+key);}
    private static void yes(JSONObject value,String key)throws Exception{need(bool(value,key),"TRUE_"+key);}
    private static void no(JSONObject value,String key)throws Exception{need(!bool(value,key),"FALSE_"+key);}
    private static void nil(JSONObject value,String key)throws Exception{need(value.has(key)&&value.get(key)==JSONObject.NULL,"NULL_"+key);}
    private static String extra(String original){StringBuilder value=new StringBuilder(original);for(int i=0;i<40;i++)value.append('\n');return value.toString();}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException("VERIFIED_MOTO_NOTE_"+code);}
}
