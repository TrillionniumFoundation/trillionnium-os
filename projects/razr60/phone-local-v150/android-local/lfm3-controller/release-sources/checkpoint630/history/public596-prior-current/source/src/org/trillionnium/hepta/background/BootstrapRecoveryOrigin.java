package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Typed historical bootstrap failure. This is a read-only origin, never a Binder,
 * a model receipt, current absence, or permission to send an input. */
public final class BootstrapRecoveryOrigin {
    public static final String SCHEMA="hepta.profile-bootstrap-failure-origin.v1";
    public final String taskId,generation,ownerSha,authorizationSha,displayName,keyPath,tokenSha;
    public final int ownerUid,display,rootTask,leafTask,oldBoot;
    public final long created,expires;
    public final ProfileTarget target;
    public final PublicOwnGroupPolicy.Scope scope;
    public final String displayUniqueId,displayOwnerPackage;
    public final int displayGroup,displayFlags;
    public final Set<String> taskMembers;
    private BootstrapRecoveryOrigin(JSONObject journal,JSONObject control,Map<String,byte[]> files)throws Exception {
        eq(journal,"schema","hepta.background-session.v1");eq(control,"schema","hepta.local-session.v1");
        taskId=string(journal,"task_id");generation=string(journal,"generation");ownerSha=string(journal,"owner_sha256");
        need(taskId.matches("[0-9a-f]{32}")&&ProfileIdentity.uuid(generation)&&ownerSha.matches("[0-9a-f]{64}"),"BOOTSTRAP_ORIGIN_IDENTITY");
        ownerUid=journal.getInt("app_uid");display=journal.getInt("display_id");oldBoot=journal.getInt("boot_count");
        created=journal.getLong("created_elapsed_ms");expires=journal.getLong("expires_elapsed_ms");
        need(ownerUid>=10000&&ownerUid<90000&&display>1&&oldBoot>=0&&created>0&&expires>created&&expires-created<=900000,"BOOTSTRAP_ORIGIN_CLOCK");
        displayName=string(journal,"display_name");need(displayName.equals("hepta-bg-"+generation),"BOOTSTRAP_ORIGIN_DISPLAY");
        eq(journal,"socket",displayName);eq(journal,"state","CLEANUP_UNKNOWN");
        yes(journal,"profile_launch_attempted");yes(journal,"owned_task_retirement_required");yes(journal,"profile_isolation_required");
        eq(journal,"retained_cleanup_schema","hepta.retained-profile-cleanup-bootstrap.v1");
        eq(journal,"retained_cleanup_socket","hepta-rc-"+generation);tokenSha=string(journal,"retained_cleanup_token_sha256");
        keyPath="session-recovery/retained-cleanup-keys/"+generation+".json";eq(journal,"retained_cleanup_key_path",keyPath);
        target=ProfileTarget.fromWire(string(journal,"profile_target_wire"));
        scope=PublicOwnGroupPolicy.Scope.fromWire(string(journal,"public_own_group_scope_wire"));
        need(target.profile.userId==10&&target.profile.parentUserId==0&&target.fullUid/100000==10
                &&target.sha256.equals(string(journal,"profile_target_sha256")),"BOOTSTRAP_ORIGIN_TARGET");
        eq(journal,"public_own_group_scope_sha256",scope.sha256);
        need(scope.taskId.equals(taskId)&&scope.generation.equals(generation)&&scope.ownerSha256.equals(ownerSha)
                &&scope.appUid==ownerUid&&scope.targetUserId==target.profile.userId&&scope.targetSha256.equals(target.sha256)
                &&scope.bootCount==oldBoot&&scope.createdElapsedMs==created&&scope.expiresElapsedMs==expires,
                "BOOTSTRAP_ORIGIN_SCOPE_BINDING");
        // The real producer's complete scope evidence is cross-checked below, never re-created.
        JSONObject selection=journal.getJSONObject("selection");eq(selection,"mode","background");
        eq(selection,"profile_target_wire",target.wire());eq(selection,"profile_target_sha256",target.sha256);
        no(selection,"bootstrap_model_issued");no(selection,"main_display_fallback");no(selection,"home_allowed");
        JSONArray allowed=selection.getJSONArray("allowed_packages");
        need(allowed.length()==1&&target.packageName.equals(allowed.getString(0)),"BOOTSTRAP_ORIGIN_PACKAGE_SCOPE");
        eq(control,"task_id",taskId);eq(control,"instruction_sha256",ownerSha);eq(control,"status","blocked");
        need(control.getInt("app_uid")==ownerUid&&control.getInt("steps")==0,"BOOTSTRAP_ORIGIN_CONTROL");
        yes(control,"blocked");yes(control,"background_lease_unreleased");
        for(String k:Arrays.asList("pending","running","cleanup_known","external_model","automatic_resume","completion_verified","goal_independently_verified","web_helper_lease_unreleased"))no(control,k);
        authorizationSha=string(control,"task_authorization_sha256");need(authorizationSha.matches("[0-9a-f]{64}"),"BOOTSTRAP_ORIGIN_OWNER");
        JSONObject auth=control.getJSONObject("task_authorization");eq(auth,"instruction_sha256",ownerSha);eq(auth,"authorization_sha256",authorizationSha);
        String prefix="control-tasks/"+taskId+"/";
        taskMembers=Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
                "owner.json","result.json","background-binding.json","background-bootstrap.json",
                "background-cleanup.json","scope-binding.json","background-broker-"+generation+".bin","background-broker-"+generation+".json")));
        Set<String> wanted=new LinkedHashSet<String>(Arrays.asList("background-session.active.json","control-session.json",keyPath));
        for(String n:taskMembers)wanted.add(prefix+n);
        need(files.keySet().equals(wanted),"BOOTSTRAP_ORIGIN_EXACT_FILES");
        JSONObject owner=object(files,prefix+"owner.json"),qualification=object(files,prefix+"scope-binding.json");
        eq(owner,"schema","hepta.local-owner.v1");eq(owner,"task_id",taskId);eq(owner,"instruction_utf8_sha256",ownerSha);
        eq(owner,"task_authorization_sha256",authorizationSha);
        need(ProfileIdentity.sha(string(owner,"instruction").getBytes(StandardCharsets.UTF_8)).equals(ownerSha),
                "BOOTSTRAP_ORIGIN_OWNER_LITERAL");
        need(jsonSame(owner.getJSONObject("task_authorization"),auth),"BOOTSTRAP_ORIGIN_OWNER_AUTHORIZATION");
        no(owner,"external_model");no(owner,"automatic_resume");
        JSONObject request=owner.getJSONObject("background_request");
        need(jsonSame(request,selection),"BOOTSTRAP_ORIGIN_OWNER_SELECTION");
        eq(qualification,"schema","hepta.qualification-task-scope.v1");eq(qualification,"task_id",taskId);
        for(String k:Arrays.asList("restricted","scope_loaded","scope_refused"))no(qualification,k);
        for(String k:Arrays.asList("expected_scope_sha256","actual_scope_sha256","qualification_id","build_identity_sha256","runtime_config_sha256","refusal"))nil(qualification,k);
        need(jsonSame(qualification,owner.getJSONObject("qualification_scope")),"BOOTSTRAP_ORIGIN_QUALIFICATION_BINDING");
        JSONObject result=object(files,prefix+"result.json"),bootstrap=object(files,prefix+"background-bootstrap.json");
        JSONObject cleanup=object(files,prefix+"background-cleanup.json"),binding=object(files,prefix+"background-binding.json");
        for(JSONObject x:Arrays.asList(bootstrap,cleanup,binding)){
            eq(x,"task_id",taskId);eq(x,"generation",generation);eq(x,"owner_sha256",ownerSha);
            need(x.getInt("app_uid")==ownerUid&&x.getInt("boot_count")==oldBoot&&x.getLong("created_elapsed_ms")==created
                    &&x.getLong("expires_elapsed_ms")==expires,"BOOTSTRAP_ORIGIN_BOOTSTRAP_BINDING");
            eq(x,"profile_target_wire",target.wire());eq(x,"public_own_group_scope_wire",scope.wire());
            eq(x,"retained_cleanup_key_path",keyPath);eq(x,"retained_cleanup_token_sha256",tokenSha);
        }
        eq(binding,"state","INITIAL");need(binding.getInt("display_id")==-1,"BOOTSTRAP_ORIGIN_INITIAL_BINDING");
        for(String k:Arrays.asList("retired","spawn_attempted","bootstrap_dispatched","profile_launch_attempted"))no(binding,k);
        for(JSONObject x:Arrays.asList(bootstrap,cleanup)){
            eq(x,"state","CLEANUP_UNKNOWN");need(x.getInt("display_id")==display,"BOOTSTRAP_ORIGIN_BOOTSTRAP_DISPLAY");
            for(String k:Arrays.asList("retired","spawn_attempted","bootstrap_dispatched","profile_launch_attempted"))yes(x,k);
            no(x,"bootstrap_model_issued");no(x,"broker_process_exit_observed");nil(x,"broker_process_exit_code");
        }
        no(cleanup,"cleanup_known");
        eq(result,"task_id",taskId);eq(result,"task_authorization_sha256",authorizationSha);
        need(result.getInt("steps")==0,"BOOTSTRAP_ORIGIN_NOT_ZERO_STEP");
        for(String k:Arrays.asList("cleanup_known","external_model","automatic_replay","goal_independently_verified",
                "completion_verified","observation_read_worker_pending_at_terminal","action_worker_pending_at_terminal","native_cancel_worker_pending_at_terminal"))no(result,k);
        nil(result,"last_action_execution");nil(result,"final_observation_id");nil(result,"profile_permission_preparation");
        JSONObject model=result.getJSONObject("model_session");eq(model,"task_id",taskId);
        for(String k:Arrays.asList("worker_generation","exit_code","app_receipt_sha256"))nil(model,k);
        no(model,"process_started");no(model,"process_exit_observed");
        JSONObject cancel=result.getJSONObject("native_cancellation");eq(cancel,"schema","hepta.native-cancel-work.v1");eq(cancel,"task_id",taskId);eq(cancel,"identity_kind","task");
        yes(cancel,"native_cleanup_known");nil(cancel,"run_id");nil(cancel,"error_class");
        for(String k:Arrays.asList("request_reserved","automatic_requeue","native_exit_proved_by_this_record","executor_accepted","worker_started",
                "signal_entered","signal_returned","worker_drained","queue_rejected","submission_unknown","skipped_after_cleanup","skipped_after_lease_retired"))no(cancel,k);
        JSONObject completed=result.getJSONObject("completion_evidence");eq(completed,"schema","hepta.task-completion.v1");eq(completed,"task_id",taskId);
        no(completed,"completion_verified");nil(completed,"controller_native_parent_session_bound");
        need(completed.getJSONArray("proofs").length()==0&&completed.getJSONArray("model_success_claims").length()==0,"BOOTSTRAP_ORIGIN_COMPLETION");
        JSONObject terminal=object(files,prefix+"background-broker-"+generation+".bin");
        eq(terminal,"schema","hepta.background-broker-terminal.v1");eq(terminal,"generation",generation);eq(terminal,"state","CLEANUP_UNKNOWN");
        need(terminal.getInt("display_id")==display,"BOOTSTRAP_ORIGIN_TERMINAL");
        no(terminal,"release_confirmed");yes(terminal,"profile_custody_retained");yes(terminal,"public_scope_admission_retired");
        JSONObject old=terminal.getJSONObject("profile_cleanup");eq(old,"generation",generation);eq(old,"target_sha256",target.sha256);
        need(old.getInt("display_id")==display&&old.getInt("user_id")==target.profile.userId&&old.getLong("user_serial")==target.profile.serial
                &&old.getInt("full_uid")==target.fullUid,"BOOTSTRAP_ORIGIN_OLD_TREE");
        for(String k:Arrays.asList("cleanup_known","live_tasks_absent","recents_tasks_absent","foreign_tasks_present"))no(old,k);
        yes(old,"identity_unknown");JSONArray owned=old.getJSONArray("owned_tasks");need(owned.length()==1,"BOOTSTRAP_ORIGIN_OLD_TREE");
        JSONObject leaf=owned.getJSONObject(0);leafTask=leaf.getInt("task_id");rootTask=leaf.getInt("parent_task_id");
        need(rootTask>0&&leafTask>0&&rootTask!=leafTask&&leaf.getInt("user_id")==target.profile.userId
                &&leaf.getLong("user_serial")==target.profile.serial&&leaf.getInt("full_uid")==target.fullUid,"BOOTSTRAP_ORIGIN_OLD_TREE");
        no(leaf,"live_absent");no(leaf,"recents_absent");
        JSONObject response=bootstrap.getJSONObject("last_broker_response");eq(response,"generation",generation);eq(response,"operation","prepare");
        yes(response,"dispatched");no(response,"ok");yes(response,"profile_custody_retained");yes(response,"public_scope_admission_retired");
        need(response.getInt("display_id")==display,"BOOTSTRAP_ORIGIN_PREPARE");
        JSONObject projection=response.getJSONObject("profile_initialization_physical_audit").getJSONObject("ownership_projection");
        eq(projection,"generation",generation);eq(projection,"scope_sha256",scope.sha256);eq(projection,"target_sha256",target.sha256);
        eq(projection,"display_name",displayName);need(projection.getInt("display_id")==display&&projection.getInt("owner_uid")==0,"BOOTSTRAP_ORIGIN_DISPLAY_PRODUCER");
        displayUniqueId=string(projection,"display_unique_id");displayOwnerPackage=string(projection,"owner_package");
        displayGroup=projection.getInt("display_group_id");displayFlags=projection.getInt("flags");
        need(displayUniqueId.startsWith("virtual:com.android.shell,0,"+displayName+",")&&"com.android.shell".equals(displayOwnerPackage)
                &&displayGroup>0&&displayFlags==PublicOwnGroupPolicy.ACTUAL_FLAGS,"BOOTSTRAP_ORIGIN_DISPLAY_PRODUCER");
        JSONObject key=object(files,keyPath);eq(key,"schema","hepta.retained-profile-cleanup-bootstrap.v1");
        eq(key,"task_id",taskId);eq(key,"generation",generation);eq(key,"token_sha256",tokenSha);eq(key,"scope_sha256",scope.sha256);eq(key,"owner_sha256",ownerSha);need(key.getInt("owner_uid")==ownerUid,"BOOTSTRAP_ORIGIN_KEY_OWNER");
        String nonce=string(key,"nonce");need(nonce.matches("[0-9a-f]{64}")&&ProfileIdentity.sha(nonce.getBytes(StandardCharsets.UTF_8)).equals(tokenSha),"BOOTSTRAP_ORIGIN_KEY");
    }
    public static BootstrapRecoveryOrigin parse(Map<String,byte[]> originals)throws Exception {
        need(originals!=null,"BOOTSTRAP_ORIGIN_MISSING");
        return new BootstrapRecoveryOrigin(object(originals,"background-session.active.json"),object(originals,"control-session.json"),originals);
    }
    public void requireExpired(int boot,long now)throws Exception{need(boot==oldBoot&&now>expires+2000,"BOOTSTRAP_ORIGIN_NOT_EXPIRED_SAME_BOOT");}
    public JSONObject evidence()throws Exception{return new JSONObject().put("schema",SCHEMA).put("task_id",taskId).put("generation",generation)
            .put("owner_uid",ownerUid).put("owner_sha256",ownerSha).put("target_sha256",target.sha256).put("scope_sha256",scope.sha256)
            .put("display_id",display).put("root_task_id",rootTask).put("leaf_task_id",leafTask)
            .put("model_generation",JSONObject.NULL).put("native_app_session_created",false).put("historical_model_exit_claimed",false)
            .put("historical_cleanup_known",false).put("serialized_origin_grants_effect_authority",false);}
    private static boolean jsonSame(Object a,Object b)throws Exception{
        if(a==JSONObject.NULL||a==null)return b==JSONObject.NULL||b==null;
        if(a instanceof JSONObject&&b instanceof JSONObject){
            JSONObject x=(JSONObject)a,y=(JSONObject)b;if(x.length()!=y.length())return false;
            java.util.Iterator<String> it=x.keys();while(it.hasNext()){String k=it.next();if(!y.has(k)||!jsonSame(x.get(k),y.get(k)))return false;}return true;
        }
        if(a instanceof JSONArray&&b instanceof JSONArray){JSONArray x=(JSONArray)a,y=(JSONArray)b;if(x.length()!=y.length())return false;for(int i=0;i<x.length();i++)if(!jsonSame(x.get(i),y.get(i)))return false;return true;}
        return a.getClass()==b.getClass()&&a.equals(b);
    }
    static JSONObject object(Map<String,byte[]> files,String path)throws Exception{
        byte[] b=files.get(path);need(b!=null&&b.length>0&&b.length<=1048576,"BOOTSTRAP_ORIGIN_FILE");
        String s=StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(b)).toString();
        return new JSONObject(s);
    }
    static String string(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof String&&!((String)v).isEmpty(),"BOOTSTRAP_FIELD_"+k.toUpperCase(java.util.Locale.ROOT));return (String)v;}
    static void eq(JSONObject o,String k,String v)throws Exception{need(v.equals(string(o,k)),"BOOTSTRAP_FIELD_"+k.toUpperCase(java.util.Locale.ROOT));}
    static void yes(JSONObject o,String k)throws Exception{need(Boolean.TRUE.equals(o.get(k)),"BOOTSTRAP_FIELD_"+k.toUpperCase(java.util.Locale.ROOT));}
    static void no(JSONObject o,String k)throws Exception{need(Boolean.FALSE.equals(o.get(k)),"BOOTSTRAP_FIELD_"+k.toUpperCase(java.util.Locale.ROOT));}
    static void nil(JSONObject o,String k)throws Exception{need(o.has(k)&&o.isNull(k),"BOOTSTRAP_FIELD_"+k.toUpperCase(java.util.Locale.ROOT));}
    static void need(boolean ok,String code)throws java.io.IOException{if(!ok)throw new java.io.IOException(code);}
}
