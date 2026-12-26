package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Finite data/receipt state machine. Only RuntimeIO's live Child can perform a
 * key. This class owns no Android, shell, display, model or serialized authority. */
final class GeneralAppCalculatorWorkflow {
    static final String SCHEMA="hepta.general-calculator-workflow.v1";
    final String id=UUID.randomUUID().toString().replace("-","");
    final Binding binding;final GeneralAppCalculatorResult.ToolPlan plan;
    final GeneralAppCalculatorResult.Progress progress;
    private final Thread thread=Thread.currentThread();
    private boolean entered,retired;private int dispatchCalls,accepted;
    private final Set<String> attempts=new HashSet<>(),observations=new HashSet<>();
    private final JSONArray children=new JSONArray();
    private JSONObject lastChild;

    static final class Binding {
        final Object origin;final String task,owner,ownerSha,generation,target,authorization,modelRun,modelRecordSha;
        final String token,windowSet,windowIdentity;final int display,window,androidTask,parent,user,serial,uid;
        final long deadline;
        Binding(Object origin,String owner,String modelRun,String modelRecordSha,long deadline,JSONObject original)throws Exception {
            need(origin!=null&&owner!=null&&hex(modelRun,32)&&hex(modelRecordSha,64)&&deadline>0,"BINDING");
            this.origin=origin;this.owner=owner;this.ownerSha=hash(owner);this.modelRun=modelRun;this.modelRecordSha=modelRecordSha;
            task=original.getString("task_id");generation=original.getString("generation");target=original.getString("target_sha256");
            authorization=original.getString("authorization_sha256");display=original.getInt("display_id");
            window=original.getInt("window_id");androidTask=original.getInt("task_id_android");windowSet=original.getString("window_set_sha256");
            windowIdentity=windowIdentity(original.getJSONArray("window_set"));
            JSONObject w=original.getJSONObject("window_after");token=w.getString("task_token_id");parent=w.getInt("parent_task_id");
            user=w.getInt("user_id");serial=w.getInt("user_serial");uid=w.getInt("full_uid");this.deadline=deadline;
            need(hex(task,32)&&hex(target,64)&&hex(authorization,64)&&hex(windowSet,64)&&uuid(token)
                    &&!generation.isEmpty()&&generation.length()<=128&&display>1&&window>=0&&androidTask>=0
                    &&parent>=0&&user==10&&serial==10&&uid==1010383&&ownerSha.equals(original.getString("owner_sha256")),"BINDING_IDENTITY");
            require(original,original.getLong("finished_elapsed_ms"));
        }
        void require(JSONObject value,long now)throws Exception {
            need(now>=0&&now<deadline&&"hepta.general-app-observation.v1".equals(value.getString("schema"))
                    &&Boolean.TRUE.equals(value.get("complete"))&&GeneralAppCalculatorResult.PACKAGE.equals(value.getString("package"))
                    &&hex(value.getString("observation_id"),32)&&hex(value.getString("graph_sha256"),64),"CURRENT_OBSERVATION");
            for(String k:new String[]{"task_id","owner_sha256","generation","target_sha256","authorization_sha256"}) {
                String wanted=k.equals("task_id")?task:k.equals("owner_sha256")?ownerSha:k.equals("generation")?generation:
                        k.equals("target_sha256")?target:authorization;
                need(wanted.equals(value.getString(k)),"CURRENT_"+k);
            }
            need(display==value.getInt("display_id")&&window==value.getInt("window_id")&&androidTask==value.getInt("task_id_android"),"CURRENT_WINDOW");
            long start=value.getLong("started_elapsed_ms"),end=value.getLong("finished_elapsed_ms");
            need(start>=0&&end>=start&&now>=end&&now-start<90000,"CURRENT_TIME");
            requireWindow(value.getJSONObject("window_before"),now);requireWindow(value.getJSONObject("window_after"),now);
            JSONArray all=value.getJSONArray("window_set");need(all.length()==1,"WINDOW_SET");JSONObject w=all.getJSONObject(0);
            need(w.getInt("id")==window&&w.getInt("display")==display&&w.getInt("task")==androidTask
                    &&w.getInt("root_window")==window&&w.getInt("type")==1&&Boolean.TRUE.equals(w.get("root_refreshed"))
                    &&GeneralAppCalculatorResult.PACKAGE.equals(w.getString("package")),"WINDOW_SET_IDENTITY");
            // The proposal contains an expression, not a location. A newly captured
            // frame may have new bounds, but no other window metadata or owner.
            GeneralAppWindowSet.checked(all,display,GeneralAppCalculatorResult.PACKAGE);
            need(hash(all.toString()).equals(value.getString("window_set_sha256")),"CURRENT_WINDOW_SET_HASH");
            need(windowIdentity.equals(windowIdentity(all)),"CURRENT_WINDOW_IDENTITY");
            need(GeneralAppCalculatorResult.toolPage(value),"UNSUPPORTED_PAGE");
        }
        private static String windowIdentity(JSONArray rows)throws Exception {
            need(rows!=null&&rows.length()==1,"WINDOW_SET");
            JSONObject w=rows.getJSONObject(0);
            need(w.length()==12,"WINDOW_SET_FIELDS");
            String bounds=w.getString("bounds");
            need(bounds.matches("-?[0-9]{1,10} -?[0-9]{1,10} -?[0-9]{1,10} -?[0-9]{1,10}"),"WINDOW_BOUNDS");
            String[] parts=bounds.split(" ",-1);int left=Integer.parseInt(parts[0]),top=Integer.parseInt(parts[1]),
                    right=Integer.parseInt(parts[2]),bottom=Integer.parseInt(parts[3]);
            need(right>left&&bottom>top,"WINDOW_BOUNDS");
            return new JSONArray().put(w.getInt("id")).put(w.getInt("display")).put(w.getInt("task"))
                    .put(w.getInt("type")).put(w.getInt("layer")).put(w.getBoolean("active")).put(w.getBoolean("focused"))
                    .put(w.getString("title")).put(w.getString("package")).put(w.getBoolean("root_refreshed"))
                    .put(w.getInt("root_window")).toString();
        }
        void requireWindow(JSONObject w,long now)throws Exception {
            need("hepta.profile-window-ownership.v1".equals(w.getString("schema"))
                    &&"observed_accessibility_task_id_and_fresh_privileged_leaf".equals(w.getString("source"))
                    &&generation.equals(w.getString("generation"))&&target.equals(w.getString("target_identity_sha256"))
                    &&token.equals(w.getString("task_token_id"))&&display==w.getInt("display_id")&&window==w.getInt("window_id")
                    &&androidTask==w.getInt("task_id")&&parent==w.getInt("parent_task_id")&&user==w.getInt("user_id")
                    &&serial==w.getInt("user_serial")&&uid==w.getInt("full_uid")
                    &&uuid(w.getString("proof_id"))&&hex(w.getString("proof_sha256"),64)
                    &&w.getLong("observed_elapsed_ms")<=now&&w.getLong("expires_elapsed_ms")>now
                    &&Boolean.FALSE.equals(w.get("serialized_token_is_authority"))&&Boolean.FALSE.equals(w.get("grants_action_authority")),"WINDOW_OWNERSHIP");
        }
        JSONObject evidence()throws Exception {
            return new JSONObject().put("task_id",task).put("owner_sha256",ownerSha).put("generation",generation)
                    .put("authorization_sha256",authorization).put("target_sha256",target).put("display_id",display)
                    .put("window_id",window).put("task_id_android",androidTask).put("parent_task_id",parent)
                    .put("task_token_id",token).put("user_id",user).put("user_serial",serial).put("full_uid",uid)
                    .put("parent_model_run_id",modelRun).put("parent_model_response_sha256",modelRecordSha)
                    .put("original_work_deadline_elapsed_ms",deadline).put("serialized_token_is_authority",false);
        }
    }
    static class Frame implements AutoCloseable {
        final Binding binding;final String raw,sha,id;final Map<String,String> labels;private boolean closed;
        Frame(Binding binding,JSONObject evidence,Map<String,String> labels)throws Exception {
            need(binding!=null&&labels!=null,"FRAME");this.binding=binding;raw=evidence.toString();sha=hash(raw);
            id=evidence.getString("observation_id");this.labels=Collections.unmodifiableMap(new TreeMap<>(labels));
        }
        final JSONObject value()throws Exception {need(!closed&&sha.equals(hash(raw)),"FRAME_CLOSED_OR_CHANGED");return new JSONObject(raw);}
        void requireOpen()throws Exception{value();}
        public void close(){closed=true;}
    }
    static final class Step {
        final GeneralAppCalculatorWorkflow workflow;final Frame source;final int ordinal;final String key,node,path,label,id=UUID.randomUUID().toString().replace("-","");
        private boolean published,entered,finished;
        Step(GeneralAppCalculatorWorkflow workflow,Frame source,int ordinal,String key,JSONObject node,String label)throws Exception {
            this.workflow=workflow;this.source=source;this.ordinal=ordinal;this.key=key;this.node=node.getString("id");this.path=node.getString("path");this.label=label;
        }
        void enter(Frame current)throws Exception {need(published&&!entered&&!finished&&current==source&&workflow.entered&&!workflow.retired,"CHILD_REPLAY_OR_FOREIGN");source.requireOpen();entered=true;}
        void requireEntered(){need(entered&&!finished&&!workflow.retired&&Thread.currentThread()==workflow.thread,"CHILD_NOT_CURRENT");}
        JSONObject evidence()throws Exception {return new JSONObject().put("schema","hepta.general-calculator-child.v1")
                .put("workflow_id",workflow.id).put("child_id",id).put("ordinal",ordinal).put("key_role",key)
                .put("binding",workflow.binding.evidence()).put("source_observation_id",source.id).put("source_evidence_sha256",source.sha)
                .put("node_id",node).put("node_path",path).put("node_label",label).put("action","click")
                .put("model_issued",false).put("automatic_retry",false);}
    }
    interface IO {
        long now();void requireCurrent(Binding binding)throws Exception;Frame capture(Binding binding)throws Exception;
        void publishClaim(Step step)throws Exception;JSONObject dispatch(Step step)throws Exception;
        void accepted(Step step,JSONObject receipt)throws Exception;void publishTerminal(JSONObject value)throws Exception;
    }
    static final class Failure extends Exception {
        final JSONObject result;Failure(JSONObject result,Throwable cause){super("CALCULATE_STOPPED_"+cause.getClass().getSimpleName()+": "+cause.getMessage(),cause);this.result=result;}
    }
    GeneralAppCalculatorWorkflow(Binding binding,GeneralAppCalculatorResult.ToolPlan plan,GeneralAppCalculatorResult.Progress progress) {
        need(binding!=null&&plan!=null&&progress!=null&&binding.ownerSha.equals(plan.ownerSha),"PLAN_OWNER");
        progress.requireToolStart(plan,binding.task,binding.ownerSha);this.binding=binding;this.plan=plan;this.progress=progress;
    }
    JSONObject execute(IO io)throws Exception {
        need(!entered&&!retired&&Thread.currentThread()==thread&&io!=null,"WORKFLOW_ONCE");entered=true;
        Frame current=null;JSONObject proof=null,result=null;Throwable error=null;
        try{
            io.requireCurrent(binding);current=io.capture(binding);check(io,current,null,-1);
            // Resolve the complete finite key alphabet before the first clear.
            for(String key:new LinkedHashSet<>(plan.keys))choice(current,key);
            for(int i=0;i<plan.keys.size();i++){
                io.requireCurrent(binding);check(io,current,null,-1);
                JSONObject before=current.value();String key=plan.keys.get(i);JSONObject n=choice(current,key);
                Step step=new Step(this,current,i+1,key,n,current.labels.get(n.getString("id")));
                lastChild=step.evidence();
                io.publishClaim(step);step.published=true;
                io.requireCurrent(binding);need(dispatchCalls==i&&dispatchCalls<plan.maximumInputs,"ORIGINAL_INPUT_SLOTS");
                dispatchCalls++;JSONObject receipt=io.dispatch(step);
                validateReturned(step,receipt,io.now());step.requireEntered();
                need(attempts.add(receipt.getString("attempt_id")),"REPLAYED_ATTEMPT");
                // Original action history first, then the original arithmetic verifier.
                io.accepted(step,receipt);progress.accepted(before,receipt,null);step.finished=true;accepted++;
                children.put(new JSONObject().put("child",step.evidence()).put("attempt_id",receipt.getString("attempt_id"))
                        .put("returned_receipt_sha256",hash(receipt.toString())).put("accepted",true)
                        .put("finished_elapsed_ms",receipt.getLong("finished_elapsed_ms")));
                String previous=current.id;long returned=receipt.getLong("finished_elapsed_ms");current.close();current=null;
                io.requireCurrent(binding);current=io.capture(binding);check(io,current,previous,returned);
                proof=progress.inspect(current.value(),io.now(),false);
                if("CLEAR".equals(key))need(proof.optBoolean("clear_observed")&&!proof.optBoolean("pending_key_readback"),"CLEAR_READBACK_REQUIRED");
                else if("EQUALS".equals(key))need(proof.optBoolean("verified")&&proof.optBoolean("equals_accepted")
                        &&"equals_then_current_formula_and_result".equals(proof.optString("verification_mode")),"FINAL_ARITHMETIC_READBACK_REQUIRED");
                else need(!proof.optBoolean("pending_key_readback")&&proof.getInt("accepted_key_count")==i
                        &&("REQUESTED_EXPRESSION_NOT_OBSERVED".equals(proof.optString("reason"))
                            ||"CURRENT_COMPUTED_RESULT_REQUIRED".equals(proof.optString("reason"))
                            ||proof.optBoolean("verified")),"KEY_READBACK_REQUIRED");
            }
            need(accepted==plan.keys.size()&&proof!=null&&proof.optBoolean("verified"),"INCOMPLETE_TOOL");
            result=terminal(io.now(),true,proof,null);
        }catch(Exception stopped){error=stopped;result=terminal(io.now(),false,proof,stopped);}
        finally{retired=true;if(current!=null)current.close();}
        io.publishTerminal(result);
        if(error!=null)throw new Failure(result,error);return result;
    }
    private JSONObject terminal(long now,boolean success,JSONObject proof,Throwable error)throws Exception {
        return new JSONObject().put("schema",SCHEMA).put("workflow_id",id).put("binding",binding.evidence()).put("plan",plan.evidence())
                .put("goal_verified",success).put("child_dispatch_calls",dispatchCalls).put("accepted_child_count",accepted)
                .put("children",children).put("result_proof",proof==null?JSONObject.NULL:proof).put("finished_elapsed_ms",now)
                .put("last_planned_child",lastChild==null?JSONObject.NULL:lastChild)
                .put("error",error==null?JSONObject.NULL:error.getClass().getSimpleName()+": "+error.getMessage())
                .put("automatic_retry",false).put("answer_typed",false).put("physical_input_count",0)
                .put("model_response_is_result_proof",false).put("cleanup_known",false);
    }
    private void check(IO io,Frame frame,String previous,long returned)throws Exception {
        need(frame!=null&&frame.binding==binding,"FRAME_BINDING");frame.requireOpen();JSONObject v=frame.value();binding.require(v,io.now());
        if(previous!=null)need(!previous.equals(frame.id)&&!observations.contains(frame.id)
                &&v.getLong("started_elapsed_ms")>=returned,"READBACK_ORDER_OR_REPLAY");
        observations.add(frame.id);
    }
    private static JSONObject choice(Frame frame,String key)throws Exception {
        JSONObject value=frame.value();JSONArray nodes=value.getJSONArray("nodes"),offered=value.getJSONArray("click_nodes");
        JSONObject policy=value.getJSONObject("action_policy"),found=null;
        for(int i=0;i<nodes.length();i++){JSONObject node=nodes.getJSONObject(i);
            if(key.equals(GeneralAppCalculatorResult.toolKey(node))){need(found==null,"AMBIGUOUS_KEY");found=node;}}
        need(found!=null&&found.getInt("window")==value.getInt("window_id"),"KEY_NOT_OBSERVED");
        String id=found.getString("id"),label=frame.labels.get(id);int count=0;
        for(int i=0;i<offered.length();i++)if(id.equals(offered.getString(i)))count++;
        need(count==1&&label!=null&&!label.isEmpty()&&"ordinary_local_navigation".equals(policy.getString(id)),"KEY_NOT_ORIGINALLY_OFFERED");
        ObservedTargetLabels.requireProjectedLabel(label);return found;
    }
    static void validateReturned(Step step,JSONObject receipt,long now)throws Exception {
        need(receipt!=null,"UNKNOWN_RETURN");JSONObject before=step.source.value();Binding b=step.workflow.binding;
        need("hepta.general-app-action-attempt.v1".equals(receipt.getString("schema"))&&Boolean.TRUE.equals(receipt.get("accepted"))
                &&Boolean.TRUE.equals(receipt.get("dispatch_attempted"))&&Boolean.FALSE.equals(receipt.get("physical_input"))
                &&Boolean.FALSE.equals(receipt.get("requires_human_confirmation"))&&!receipt.has("error")
                &&"click".equals(receipt.getString("action"))&&uuid(receipt.getString("attempt_id")),"UNACCEPTED_RETURN");
        for(String field:new String[]{"task_id","owner_sha256","generation","authorization_sha256","target_sha256","observation_id","graph_sha256"})
            need(before.getString(field).equals(receipt.getString(field)),"RECEIPT_"+field);
        need(b.modelRun.equals(receipt.getString("model_run_id"))&&step.node.equals(receipt.getString("node_id"))
                &&step.node.equals(receipt.getString("proposed_node_id"))&&step.path.equals(receipt.getString("node_path"))
                &&before.getString("graph_sha256").equals(receipt.getString("source_graph_sha256"))
                &&before.getString("window_set_sha256").equals(receipt.getString("source_window_set_sha256"))
                &&"unchanged_complete_graph".equals(receipt.getString("target_continuity"))
                &&receipt.getInt("text_utf8_bytes")==0&&receipt.isNull("text_sha256")
                &&b.display==receipt.getInt("display_id")&&b.window==receipt.getInt("window_id")
                &&b.androidTask==receipt.getInt("task_id_android"),"RECEIPT_KEY_OR_SCOPE");
        long ended=receipt.getLong("finished_elapsed_ms");need(ended>=before.getLong("finished_elapsed_ms")&&now>=ended&&now<b.deadline,"RECEIPT_TIME");
        JSONObject last=receipt.getJSONObject("final_input_read");long start=last.getLong("started_elapsed_ms"),end=last.getLong("finished_elapsed_ms");
        need("hepta.general-app-final-input-read.v1".equals(last.getString("schema"))&&Boolean.TRUE.equals(last.get("complete"))
                &&Boolean.TRUE.equals(last.get("complete_graph_equality_required"))&&Boolean.FALSE.equals(last.get("proof_renewed"))
                &&Boolean.FALSE.equals(last.get("input_or_model_replayed"))&&last.getInt("graph_reads")==1
                &&last.getInt("freshness_ms")==2500&&"actual_final_read_start".equals(last.getString("freshness_origin"))
                &&"unchanged_complete_graph".equals(last.getString("target_continuity"))
                &&start>=before.getLong("finished_elapsed_ms")&&end>=start&&end-start<2500&&ended>=end
                &&last.getLong("read_deadline_elapsed_ms")>end&&last.getLong("read_deadline_elapsed_ms")<=b.deadline
                &&last.getLong("read_deadline_elapsed_ms")<=last.getLong("original_preparation_deadline_elapsed_ms"),"FINAL_READ_REQUIRED");
        for(String k:new String[]{"graph_sha256","expected_graph_sha256"})need(before.getString("graph_sha256").equals(last.getString(k)),"FINAL_GRAPH");
        for(String k:new String[]{"window_set_sha256","expected_window_set_sha256"})need(before.getString("window_set_sha256").equals(last.getString(k)),"FINAL_WINDOW_SET");
        need(last.getInt("display_id")==b.display&&last.getInt("window_id")==b.window&&last.getInt("task_id_android")==b.androidTask,"FINAL_WINDOW");
        b.requireWindow(last.getJSONObject("original_window_ownership"),end);b.requireWindow(receipt.getJSONObject("window_ownership"),end);
        need("tool_workflow".equals(receipt.getString("actor_kind"))&&Boolean.FALSE.equals(receipt.get("model_issued"))
                &&b.modelRun.equals(receipt.getString("parent_model_run_id"))
                &&b.modelRecordSha.equals(receipt.getString("parent_model_response_sha256")),"CHILD_PARENT");
        JSONObject child=receipt.getJSONObject("tool_workflow");
        JSONObject expected=step.evidence();need(child.length()==expected.length(),"CHILD_RETURN_FIELDS");
        for(Iterator<String> it=expected.keys();it.hasNext();){String k=it.next();
            if("binding".equals(k))continue;
            need(expected.get(k).equals(child.get(k)),"CHILD_RETURN_"+k);
        }
        JSONObject actualBinding=child.getJSONObject("binding"),wantedBinding=expected.getJSONObject("binding");
        need(actualBinding.length()==wantedBinding.length(),"CHILD_RETURN_BINDING_FIELDS");
        for(Iterator<String> it=wantedBinding.keys();it.hasNext();){String k=it.next();
            need(wantedBinding.get(k).equals(actualBinding.get(k)),"CHILD_RETURN_BINDING_"+k);
        }
    }
    static String hash(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    static boolean hex(String value,int n){return value!=null&&value.matches("[0-9a-f]{"+n+"}");}
    static boolean uuid(String value){return value!=null&&value.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    static void need(boolean value,String why){if(!value)throw new IllegalStateException("CALCULATE_"+why);}
}
