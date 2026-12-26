package org.trillionnium.hepta.local;

import org.json.JSONObject;

/** Historical note presentation only. Original bytes never grant current task/input authority. */
final class GeneralAppNoteModelCleanup {
    static final int MAX_TERMINAL_BYTES=65536;
    private GeneralAppNoteModelCleanup(){}
    static void verify(String task,int ownerUid,JSONObject owner,JSONObject business,
            GeneralAppVerifiedNote.Source source)throws Exception {
        JSONObject summary=business.getJSONObject("model_cleanup");
        String profile=text(owner,"model_profile");
        eq(profile,business,"model_profile");
        ModelProfile selected=ModelProfile.named(profile);
        if(!selected.litert021()){
            // Preserve the native Process contract. A null/boolean/string is not exit code zero.
            number(summary,"exit_code",0);
            return;
        }
        eq("gpu",owner,"compute");nil(summary,"exit_code");yes(summary,"process_started");
        need(summary.length()==8,"SUMMARY_SHAPE");
        String worker=LiteRt021Contract.id(text(summary,"generation"));
        String receipt=digest(summary,"receipt_sha256");
        byte[] raw=source.readLiteRtTerminal(task,receipt,MAX_TERMINAL_BYTES);
        need(raw!=null&&raw.length>0&&raw.length<=MAX_TERMINAL_BYTES
                &&receipt.equals(GeneralAppVerifiedNote.sha(raw)),"ORIGINAL_TERMINAL_HASH");
        JSONObject value=GeneralAppVerifiedNote.json(raw);
        eq("hepta.litert021.task-terminal.v1",value,"schema");
        LiteRt021Contract.owner(value,task,worker);
        String runtime=LiteRt021Contract.id(text(owner,"runtime_generation"));
        eq(runtime,business,"runtime_generation");eq(runtime,value,"runtime_generation");
        eq(digest(owner,"runtime_config_sha256"),value,"runtime_config_sha256");
        eq(profile,value,"model_profile");eq("litert_lm",value,"runtime");
        eq(LiteRt021Pins.SDK_VERSION,value,"sdk_version");eq(LiteRt021Pins.MODULE_SHA256,value,"module_sha256");
        eq("GPU",value,"requested_backend");
        eq("original_binder_death_and_unregistered",value,"cleanup_basis");
        for(String key:new String[]{"bind_dispatched","worker_binder_attached","owned_binder_death_observed",
                "cleanup_known","unbind_returned","bind_call_returned"})yes(value,key);
        nil(value,"error");no(value,"external_model_used");number(value,"phone_tools_executed_by_worker",0);
        JSONObject reconciled=value.getJSONObject("cleanup_reconciliation");
        eq("hepta.litert021.cleanup-binding.v1",reconciled,"schema");
        LiteRt021Contract.owner(reconciled,task,worker);
        eq(text(value,"cleanup_basis"),reconciled,"cleanup_basis");
        number(reconciled,"attempt_count",0);nil(reconciled,"last_attempt");
        yes(reconciled,"model_request_ever_dispatched");no(reconciled,"current_absence_alone_retires_slot");
        long pid=integer(value,"acknowledged_worker_pid");need(pid>1&&pid<=4194304,"ACKNOWLEDGED_PID");
        JSONObject observed=value.getJSONObject("last_callback_transport");
        callback(observed,ownerUid,pid);
        JSONObject close=value.getJSONObject("close_response");
        eq(LiteRt021Contract.DESCRIPTOR,close,"contract");eq("closed",close,"kind");
        LiteRt021Contract.owner(close,task,worker);
        LiteRt021Contract.id(text(close,"request_id"));
        number(close,"pid",pid);number(close,"uid",ownerUid);
        eq("org.trillionnium.hepta.local"+LiteRt021Contract.PROCESS_SUFFIX,close,"worker_process");
        eq("litert_lm",close,"runtime");eq(LiteRt021Pins.SDK_VERSION,close,"sdk_version");
        eq(LiteRt021Pins.MODULE_SHA256,close,"module_sha256");
        no(close,"model_only_qualification");no(close,"cleanup_only");nil(close,"cleanup_deadline_elapsed_ms");
        JSONObject preparation=business.getJSONObject("model_preparation");
        eq("hepta.general-app-model-preparation.v1",preparation,"schema");
        LiteRt021Contract.owner(preparation,task,worker);
        long originalDeadline=integer(preparation,"original_task_deadline_elapsed_ms");
        need(originalDeadline>0,"ORIGINAL_DEADLINE");
        number(close,"task_deadline_elapsed_ms",originalDeadline);
        JSONObject delivered=close.getJSONObject("client_callback_transport");
        callback(delivered,ownerUid,pid);
        need(GeneralAppVerifiedNote.same(observed,delivered),"CLOSE_CALLBACK_JOIN");
        JSONObject body=close.getJSONObject("body");
        eq("hepta.litert021.sdk-module.v1",body,"schema");eq("close",body,"operation");eq("closed",body,"status");
        LiteRt021Contract.owner(body,task,worker);
        number(body,"pid",pid);eq("GPU",body,"backend");eq(LiteRt021Pins.SDK_VERSION,body,"sdk_version");
        yes(body,"engine_close_returned");number(body,"phone_tools_executed",0);
        need(integer(value,"recorded_elapsed_ms")>=integer(observed,"observed_elapsed_ms"),"TERMINAL_AFTER_CLOSE");
        // This is an immutable historical result. Do not inspect a reused PID, start a
        // service, reconcile a model slot, or replace the controller's current-absence gate.
    }
    private static void callback(JSONObject value,int uid,long pid)throws Exception {
        eq("hepta.litert021.client-binder-observation.v1",value,"schema");
        number(value,"calling_uid",uid);number(value,"calling_pid",pid);
        long flags=integer(value,"transaction_flags");need(flags>=0&&flags<=Integer.MAX_VALUE
                &&(flags&android.os.IBinder.FLAG_ONEWAY)==0,"SYNCHRONOUS_FLAGS");
        no(value,"oneway");yes(value,"reply_present");no(value,"pid_is_sole_authority");no(value,"observation_grants_authority");
        need(integer(value,"observed_elapsed_ms")>0,"CALLBACK_CLOCK");
    }
    private static String text(JSONObject value,String key)throws Exception{return GeneralAppVerifiedNote.string(value,key);}
    private static long integer(JSONObject value,String key)throws Exception{return GeneralAppVerifiedNote.integer(value,key);}
    private static String digest(JSONObject value,String key)throws Exception {
        String found=text(value,key);need(found.matches("[0-9a-f]{64}"),"DIGEST_"+key);return found;
    }
    private static void eq(String expected,JSONObject value,String key)throws Exception{need(expected.equals(text(value,key)),"MATCH_"+key);}
    private static void number(JSONObject value,String key,long expected)throws Exception{need(integer(value,key)==expected,"NUMBER_"+key);}
    private static void yes(JSONObject value,String key)throws Exception{need(Boolean.TRUE.equals(value.get(key)),"TRUE_"+key);}
    private static void no(JSONObject value,String key)throws Exception{need(Boolean.FALSE.equals(value.get(key)),"FALSE_"+key);}
    private static void nil(JSONObject value,String key)throws Exception{need(value.has(key)&&value.get(key)==JSONObject.NULL,"NULL_"+key);}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException("VERIFIED_NOTE_MODEL_"+code);}
}
