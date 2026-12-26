package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Strict evidence validation for the new v10 domain only. No input, Binder,
 * token lookup, file write or serialized authority is created here. */
final class GeneralAppMotoNotesReceipt {
    static JSONObject validate(JSONObject request,JSONObject proof,ProfileInstallation target,
            WindowOwnership original)throws Exception{
        BrokerProtocol.Request parsed=BrokerProtocol.Request.parse(request.toString().getBytes(StandardCharsets.UTF_8));
        GeneralAppNotesCreateRequest n=parsed.generalNotes;
        need(n!=null&&original!=null,"DOMAIN");
        ProfileNotesTarget.requireTarget(target);
        GeneralAppBackRequest b=n.binding;
        WindowOwnership sent=WindowOwnership.fromWire(b.windowWire,target);
        need(NativeAppEvidence.sameProfileOwner(original,sent)&&original.windowId==sent.windowId
                &&b.windowId==original.windowId&&b.taskId==original.taskId&&n.targetUid==target.fullUid,"ORIGINAL_WINDOW");
        fields(proof,"schema","request_id","generation","display_id","action","attempt_id","payload_sha256",
                "target","owned_window_before_wire","same_leaf","attempt_consumed","resolved_type",
                "saved_note_verified","notes_title_extra_name","notes_title_sha256","general_origin","profile_notes_component_wire");
        ProfileNotesTarget metadata=ProfileNotesTarget.fromWire(proof.getString("profile_notes_component_wire"),target);
        WindowOwnership before=WindowOwnership.fromWire(proof.getString("owned_window_before_wire"),target);
        need(NativeAppEvidence.sameProfileOwner(sent,before)&&before.windowId==sent.windowId,"RETURN_WINDOW");
        need(GeneralAppNotesCreateRequest.RESULT_SCHEMA.equals(proof.getString("schema"))
                &&b.requestId.equals(proof.getString("request_id"))&&b.generation.equals(proof.getString("generation"))
                &&integer(proof,"display_id")==original.displayId&&"notes.create".equals(proof.getString("action"))
                &&n.fixedAttemptId.equals(proof.getString("attempt_id"))
                &&FixedIntentTarget.payloadSha256(n.body).equals(proof.getString("payload_sha256"))
                &&"text/plain".equals(proof.getString("resolved_type"))
                &&Boolean.TRUE.equals(proof.get("attempt_consumed"))&&Boolean.FALSE.equals(proof.get("saved_note_verified"))
                &&FixedIntentTools.NOTES_TITLE_EXTRA.equals(proof.getString("notes_title_extra_name"))
                &&FixedIntentTarget.payloadSha256(n.title).equals(proof.getString("notes_title_sha256")),"ORIGINAL_ATTEMPT");
        equal(new JSONObject(n.evidence()),proof.getJSONObject("general_origin"),"GENERAL_ORIGIN");
        equal(new JSONObject(FixedIntentTarget.managedNotes(metadata).evidence()),proof.getJSONObject("target"),"COMPONENT");
        JSONObject same=proof.getJSONObject("same_leaf");
        fields(same,"schema","generation","target_identity_sha256","component_sha256","attempt_id",
                "display_id","task_id","parent_task_id","task_token_id","target_uid","user_id","user_serial",
                "original_deadline_elapsed_ms","claimed","api_returned","framework_result","same_original_leaf_confirmed",
                "retained_root_and_cookie_options_bound","serialized_task_id_is_authority","new_leaf_allowed","saved_note_verified");
        need("hepta.profile-notes-same-leaf.v1".equals(same.getString("schema"))
                &&b.generation.equals(same.getString("generation"))&&target.sha256.equals(same.getString("target_identity_sha256"))
                &&metadata.sha256.equals(same.getString("component_sha256"))&&n.fixedAttemptId.equals(same.getString("attempt_id"))
                &&integer(same,"display_id")==original.displayId&&integer(same,"task_id")==original.taskId
                &&integer(same,"parent_task_id")==original.parentTaskId&&original.taskTokenId.equals(same.getString("task_token_id"))
                &&integer(same,"target_uid")==target.fullUid&&integer(same,"user_id")==10&&integer(same,"user_serial")==10
                &&integer(same,"original_deadline_elapsed_ms")==b.deadline&&integer(same,"framework_result")==0,
                "ORIGINAL_LEAF");
        for(String k:new String[]{"claimed","api_returned","same_original_leaf_confirmed","retained_root_and_cookie_options_bound"})
            need(Boolean.TRUE.equals(same.get(k)),"UNCONFIRMED_"+k);
        for(String k:new String[]{"serialized_task_id_is_authority","new_leaf_allowed","saved_note_verified"})
            need(Boolean.FALSE.equals(same.get(k)),"FORBIDDEN_"+k);
        return new JSONObject().put("schema","hepta.general-moto-notes-draft-receipt.v1")
                .put("validated",true).put("request_id",b.requestId).put("owner_task_id",b.ownerTask)
                .put("owner_sha256",b.ownerSha256).put("generation",b.generation).put("attempt_id",b.attemptId)
                .put("fixed_attempt_id",n.fixedAttemptId).put("target_sha256",target.sha256)
                .put("target_uid",target.fullUid).put("display_id",original.displayId).put("task_id_android",original.taskId)
                .put("fixed_intent",proof).put("outcome","draft_opened").put("saved_note_verified",false)
                .put("physical_input",false).put("replay_allowed",false);
    }
    static void equal(Object expected,Object actual,String reason)throws Exception{
        if(expected==null||expected==JSONObject.NULL){need(actual==null||actual==JSONObject.NULL,reason);return;}
        if(expected instanceof JSONObject){
            need(actual instanceof JSONObject,reason);JSONObject a=(JSONObject)expected,b=(JSONObject)actual;
            need(keys(a).equals(keys(b)),reason+"_FIELDS");
            for(String k:keys(a))equal(a.get(k),b.get(k),reason+"."+k);
        }else if(expected instanceof JSONArray){
            need(actual instanceof JSONArray,reason);JSONArray a=(JSONArray)expected,b=(JSONArray)actual;
            need(a.length()==b.length(),reason);for(int i=0;i<a.length();i++)equal(a.get(i),b.get(i),reason+"[]");
        }else if(expected instanceof Number){
            need((expected instanceof Integer||expected instanceof Long)&&(actual instanceof Integer||actual instanceof Long)
                    &&((Number)expected).longValue()==((Number)actual).longValue(),reason);
        }else need(expected.getClass()==actual.getClass()&&expected.equals(actual),reason);
    }
    private static Set<String> keys(JSONObject o){Set<String>s=new HashSet<>();for(Iterator<String> i=o.keys();i.hasNext();)s.add(i.next());return s;}
    private static void fields(JSONObject o,String...ks){need(o!=null&&keys(o).equals(new HashSet<>(Arrays.asList(ks))),"FIELDS");}
    private static long integer(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof Integer||v instanceof Long,"INTEGER");return((Number)v).longValue();}
    private static void need(boolean ok,String reason){if(!ok)throw new IllegalStateException("GENERAL_MOTO_RECEIPT_"+reason);}
}
