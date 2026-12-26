package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Per-Run provenance for an ordinary MiniCPM new-note click that really returned.
 * This is not a tool child, has no JSON decoder and retains no old AX handle.
 * It supplies only the missing original-create link; every current input gate
 * and the pinned Notally empty-field commit remain in GeneralAppObservation. */
final class GeneralAppNotallyEditOrigin {
    static final String SCHEMA="hepta.general-notally-ordinary-create-origin.v1";
    private final Object liveRun;
    private final GeneralAppNotes.Progress progress;
    private final String task,generation,authorization,runtimeGeneration,target,owner;
    private final String attempt,modelRun,observation,preparedObservation,graph,windowSet,receiptSha,ownershipWire;
    private final int display,androidTask,homeWindow;
    private GeneralAppNotallyEditOrigin(Object liveRun,GeneralAppNotes.Progress progress,String task,
            String generation,String authorization,String runtimeGeneration,JSONObject returned)throws Exception {
        this.liveRun=liveRun;this.progress=progress;this.task=task;this.generation=generation;
        this.authorization=authorization;this.runtimeGeneration=runtimeGeneration;
        target=returned.getString("target_sha256");owner=returned.getString("owner_sha256");
        attempt=returned.getString("attempt_id");modelRun=returned.getString("model_run_id");
        observation=returned.getString("observation_id");preparedObservation=returned.getString("fresh_observation_id");
        graph=returned.getString("graph_sha256");windowSet=returned.getString("source_window_set_sha256");
        display=returned.getInt("display_id");androidTask=returned.getInt("task_id_android");homeWindow=returned.getInt("window_id");
        ownershipWire=returned.getJSONObject("window_ownership").toString();
        receiptSha=org.trillionnium.hepta.background.GeneralAppContract.sha(returned.toString().getBytes(StandardCharsets.UTF_8));
    }
    static boolean miniConfiguration(LocalRuntimeConfig config){
        return config!=null&&(config.profile==ModelProfile.MOBI047_35B
                ||config.profile==ModelProfile.MINICPM5_MOE_15B_Q3_COMPACT)&&!config.visualObservationOnly
                &&!config.modelOnlyQualification&&"npu".equals(config.compute)
                &&config.contextTokens==8192&&config.threads==4;
    }
    /** Only pinned ordinary text routes retain this live new-note handoff.
     * Qwen GPU keeps its ordinary per-action model loop; this is not a typed proposal. */
    static boolean ordinaryConfiguration(LocalRuntimeConfig config){
        return miniConfiguration(config)||(config!=null&&config.profile==ModelProfile.QWEN35_4B
                &&config.profile.runtimeAdmissionAvailable&&"gpu".equals(config.compute)
                &&config.contextTokens==8192&&config.threads==4
                &&!config.visualObservationOnly&&!config.modelOnlyQualification);
    }
    /** Called only after the original action result was written, and requires
     * the very claim whose synchronous input returned true. JSON alone fails. */
    static GeneralAppNotallyEditOrigin returned(Object liveRun,GeneralAppNotes.Progress progress,
            String task,String generation,String authorization,String runtimeGeneration,
            GeneralAppNotes.View before,ActionDecision action,GeneralAppSession.DispatchClaim claim,
            JSONObject returned)throws Exception {
        need(liveRun!=null&&progress!=null&&progress.ordinaryNotallyCreate==null&&before!=null&&action!=null
                &&claim!=null&&claim.dispatchAttempted&&Boolean.TRUE.equals(claim.accepted),"LIVE_RETURN_REQUIRED");
        need(before.progress==progress&&before.supported&&before.notally&&before.home&&!before.editor
                &&progress.exactTask()&&!progress.writeForbidden&&progress.created&&!progress.newEditorObserved
                &&!progress.titleTyped&&!progress.bodyTyped&&!progress.leftEditor&&!progress.reopenAccepted
                &&before.graph.equals(progress.createGraph),"ORIGINAL_NEW_NOTE_REQUIRED");
        GeneralAppNotes.Meaning meaning=before.meaning(action.nodeId);
        JSONObject node=before.nodes.get(action.nodeId);
        need(ordinary(action)&&"click".equals(action.action)&&meaning!=null
                &&GeneralAppNotes.CREATE.equals(meaning.role)&&node!=null
                &&"com.philkes.notallyx:id/TakeNote".equals(node.optString("resource")),"ORIGINAL_CREATE_CONTROL");
        need(hex(task,32)&&uuid(generation)&&hex(authorization,64)&&hex(runtimeGeneration,32)
                &&returned!=null&&"hepta.general-app-action-attempt.v1".equals(returned.get("schema"))
                &&task.equals(returned.get("task_id"))&&generation.equals(returned.get("generation"))
                &&authorization.equals(returned.get("authorization_sha256"))
                &&progress.intent.ownerSha256.equals(returned.get("owner_sha256"))
                &&before.target.equals(returned.get("target_sha256")),"ORIGINAL_OWNER_IDENTITY");
        need(claim.attempt.equals(returned.get("attempt_id"))&&uuid(claim.attempt)
                &&hex(returned.getString("model_run_id"),32)
                &&action.observationId.equals(returned.get("observation_id"))
                &&hex(returned.getString("fresh_observation_id"),32)
                &&"click".equals(returned.get("action"))&&action.nodeId.equals(returned.get("node_id"))
                &&action.nodeId.equals(returned.get("proposed_node_id"))
                &&Boolean.TRUE.equals(returned.get("dispatch_attempted"))&&Boolean.TRUE.equals(returned.get("accepted"))
                &&Boolean.FALSE.equals(returned.get("physical_input"))&&!returned.has("error")
                &&!returned.has("tool_workflow")&&Boolean.FALSE.equals(returned.get("requires_human_confirmation"))
                &&returned.isNull("confirmation_nonce"),"ORIGINAL_ACCEPTED_RETURN");
        JSONObject read=returned.getJSONObject("final_input_read"),owned=returned.getJSONObject("window_ownership");
        need(hex(before.graph,64)&&hex(before.windowSet,64)
                &&before.graph.equals(returned.get("graph_sha256"))
                &&before.graph.equals(returned.get("source_graph_sha256"))
                &&before.windowSet.equals(returned.get("source_window_set_sha256"))
                &&before.window==returned.getInt("window_id")&&returned.getInt("display_id")>1
                &&"unchanged_complete_graph".equals(returned.get("target_continuity"))
                &&"hepta.general-app-final-input-read.v1".equals(read.get("schema"))
                &&Boolean.TRUE.equals(read.get("complete"))&&Boolean.TRUE.equals(read.get("complete_graph_equality_required"))
                &&before.graph.equals(read.get("expected_graph_sha256"))&&before.graph.equals(read.get("graph_sha256"))
                &&before.windowSet.equals(read.get("expected_window_set_sha256"))&&before.windowSet.equals(read.get("window_set_sha256"))
                &&Boolean.FALSE.equals(read.get("proof_renewed"))&&Boolean.FALSE.equals(read.get("input_or_model_replayed"))
                &&read.getInt("graph_reads")==1&&read.getInt("freshness_ms")==2500
                &&returned.getLong("finished_elapsed_ms")>=read.getLong("finished_elapsed_ms")
                &&read.getLong("finished_elapsed_ms")>=read.getLong("started_elapsed_ms"),"ORIGINAL_COMPLETE_READ");
        requireOwnership(owned,task,generation,before.target,returned.getInt("display_id"),returned.getInt("task_id_android"),before.window);
        for(String key:new String[]{"display_id","window_id","task_id_android"})
            need(returned.get(key).equals(read.get(key)),"ORIGINAL_FINAL_READ_IDENTITY");
        JSONObject original=read.getJSONObject("original_window_ownership");
        for(String key:new String[]{"generation","target_identity_sha256","task_token_id","display_id","window_id",
                "task_id","parent_task_id","user_id","user_serial","full_uid","proof_sha256"})
            need(owned.get(key).equals(original.get(key)),"ORIGINAL_OWNERSHIP_CHANGED");
        return new GeneralAppNotallyEditOrigin(liveRun,progress,task,generation,authorization,runtimeGeneration,returned);
    }
    /** A new current editor observation is required. The home window may change
     * while entering the editor; the original leaf token, parent and display may not. */
    void requireEdit(Object actualRun,GeneralAppNotes.Progress actualProgress,String task,String generation,
            String authorization,String runtimeGeneration,GeneralAppNotes.View current,ActionDecision action,
            JSONObject currentOwnership)throws Exception {
        need(actualRun==liveRun&&actualProgress==progress&&progress.ordinaryNotallyCreate==this
                &&this.task.equals(task)&&this.generation.equals(generation)
                &&this.authorization.equals(authorization)&&this.runtimeGeneration.equals(runtimeGeneration),
                "SAME_LIVE_RUN_REQUIRED");
        need(current!=null&&current.progress==progress&&current.supported&&current.notally&&current.editor&&!current.home
                &&owner.equals(progress.intent.ownerSha256)&&target.equals(current.target)
                &&progress.exactTask()&&!progress.writeForbidden&&progress.created&&progress.newEditorObserved
                &&graph.equals(progress.createGraph)&&!progress.leftEditor&&!progress.reopenAccepted,
                "SAME_NEW_EDITOR_REQUIRED");
        GeneralAppNotes.Meaning meaning=current.meaning(action==null?null:action.nodeId);
        need(action!=null&&ordinary(action)&&"type".equals(action.action)&&meaning!=null
                &&(GeneralAppNotes.TITLE_VALUE.equals(meaning.role)||GeneralAppNotes.BODY.equals(meaning.role))
                &&current.allows(meaning,"type",action.text),"EXACT_ORIGINAL_FIELD_REQUIRED");
        need(GeneralAppNotes.TITLE_VALUE.equals(meaning.role)?!progress.titleTyped:!progress.bodyTyped,
                "FIELD_ALREADY_ACCEPTED");
        requireOwnership(currentOwnership,task,generation,target,display,androidTask,current.window);
        JSONObject original=new JSONObject(ownershipWire);
        for(String key:new String[]{"generation","target_identity_sha256","task_token_id"})
            need(original.get(key).equals(currentOwnership.get(key)),"ORIGINAL_LEAF_CHANGED");
        // JSON reparsing narrows small long values (notably user_serial) to Integer.
        // Compare exact integral identity values without accepting coercible strings,
        // floating point values, or a different original leaf.
        for(String key:new String[]{"display_id","task_id","parent_task_id","user_id","user_serial","full_uid"}) {
            Object before=original.get(key),after=currentOwnership.get(key);
            need((before instanceof Integer||before instanceof Long)
                    &&(after instanceof Integer||after instanceof Long)
                    &&((Number)before).longValue()==((Number)after).longValue(),"ORIGINAL_LEAF_CHANGED");
        }
    }
    JSONObject evidence()throws Exception {
        return new JSONObject().put("schema",SCHEMA).put("task_id",task).put("generation",generation)
                .put("owner_sha256",owner).put("authorization_sha256",authorization).put("runtime_generation",runtimeGeneration)
                .put("target_sha256",target).put("create_attempt_id",attempt).put("create_model_run_id",modelRun)
                .put("create_observation_id",observation).put("create_prepared_observation_id",preparedObservation)
                .put("create_graph_sha256",graph).put("create_window_set_sha256",windowSet)
                .put("create_receipt_sha256",receiptSha).put("create_window_id",homeWindow)
                .put("display_id",display).put("task_id_android",androidTask)
                .put("original_return_observed",true).put("serialized_origin_is_authority",false)
                .put("old_node_reused",false).put("grants_current_input_authority",false);
    }
    private static void requireOwnership(JSONObject value,String task,String generation,String target,
            int display,int androidTask,int window)throws Exception {
        need(value!=null&&"hepta.profile-window-ownership.v1".equals(value.get("schema"))
                &&"observed_accessibility_task_id_and_fresh_privileged_leaf".equals(value.get("source"))
                &&generation.equals(value.get("generation"))&&target.equals(value.get("target_identity_sha256"))
                &&uuid(value.getString("task_token_id"))&&display>1&&value.getInt("display_id")==display
                &&androidTask>0&&value.getInt("task_id")==androidTask&&value.getInt("parent_task_id")>0
                &&value.getInt("parent_task_id")!=androidTask&&window>=0&&value.getInt("window_id")==window
                &&value.getInt("user_id")==10&&value.getInt("full_uid")/100000==10
                &&Boolean.FALSE.equals(value.get("serialized_token_is_authority"))
                &&Boolean.FALSE.equals(value.get("grants_action_authority")),"OWNED_BACKGROUND_LEAF_REQUIRED");
    }
    private static boolean ordinary(ActionDecision action){
        return action!=null&&action.toolChildOrigin==null&&!action.visualPoint()
                &&ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(action.actionSchema)
                &&"com.philkes.notallyx".equals(action.packageName);
    }
    private static boolean hex(String value,int n){return value!=null&&value.length()==n&&value.matches("[0-9a-f]+");}
    private static boolean uuid(String value){return value!=null&&value.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static void need(boolean value,String reason){if(!value)throw new IllegalStateException("GENERAL_NOTALLY_ORDINARY_ORIGIN_"+reason);}
}
