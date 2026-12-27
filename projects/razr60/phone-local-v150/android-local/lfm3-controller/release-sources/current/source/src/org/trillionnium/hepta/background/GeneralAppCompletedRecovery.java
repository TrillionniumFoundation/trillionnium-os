package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** A bounded completed-process origin can request a new read-only census.
 * Neither serialized broker output nor this origin proves current absence.
 * Only the original complete recovery sampler may produce the separate proof. */
public final class GeneralAppCompletedRecovery {
    public static final String ORIGIN_SCHEMA="hepta.general-app-completed-broker-origin.v1";
    public static final String RECOVERY_SCHEMA="hepta.general-app-completed-current-absence.v1";
    public static final int MAX_ORIGIN=16384,MAX_BROKER=2097152,MAX_TERMINAL=2097152;
    private static final String[] BASE_FILES={"RESULT.json","RESOURCE-RESULT.json","BROKER-DRAIN.json","broker-output-stream.txt"};
    private static final String[] PERMISSION_FILES={"GENERAL-PERMISSION-START.json","GENERAL-PERMISSION-RESULT.json"};
    private GeneralAppCompletedRecovery(){}
    public interface Originals {byte[] read(String name,int maximum)throws Exception;}
    public static final class Origin {
        private final byte[] original;
        public final String sha256,task,generation,runtimeGeneration,modelProfile;
        public final long observed;
        private Origin(byte[] bytes,JSONObject value)throws Exception{
            original=bytes.clone();sha256=GeneralAppContract.sha(original);
            task=s(value,"task_id");generation=s(value,"generation");runtimeGeneration=s(value,"runtime_generation");
            modelProfile=s(value,"model_profile");observed=n(value,"observed_elapsed_ms");
        }
        public byte[] bytes(){return original.clone();}
        public JSONObject json()throws Exception{return GeneralAppContract.object(original);}
        public void requireLease(GeneralAppContract.Lease lease,int boot,long now)throws Exception{
            JSONObject value=json();
            need(lease!=null&&boot==lease.boot&&n(value,"boot_count")==boot&&now>=observed&&observed>=lease.created,
                    "GENERAL_COMPLETED_BOOT_CLOCK");
            need(task.equals(lease.task)&&generation.equals(lease.generation)&&n(value,"owner_uid")==lease.ownerUid
                    &&s(value,"journal_sha256").equals(lease.journalSha256)&&s(value,"target_sha256").equals(lease.target.sha256)
                    &&s(value,"scope_sha256").equals(lease.scope.sha256),"GENERAL_COMPLETED_LEASE_CHANGED");
        }
    }
    /** Called only after the original Run retired and the owned Process has a
     * nonblocking zero exit. Every supplied fact remains eligibility, not authority. */
    public static Origin capture(GeneralAppContract.Lease lease,String runtime,String profile,int boot,long observed,
            boolean retired,boolean cancellationDrained,boolean visualDrained,boolean permissionDrained,
            boolean processExited,Integer exitCode,boolean eof,boolean overflow,boolean readFailed,
            boolean drainWorkFinished,boolean permissionPresent,Originals originals)throws Exception{
        need(lease!=null&&originals!=null&&runtime!=null&&runtime.matches("[0-9a-f]{32}")&&profile!=null
                &&profile.length()>0&&profile.length()<=160,"GENERAL_COMPLETED_ARGUMENTS");
        need(retired&&cancellationDrained&&visualDrained&&permissionDrained&&processExited
                &&Integer.valueOf(0).equals(exitCode)&&eof&&!overflow&&!readFailed&&drainWorkFinished,
                "GENERAL_COMPLETED_OWNED_WORK_NOT_FINISHED");
        JSONObject files=new JSONObject();
        for(String name:BASE_FILES)files.put(name,pin(originals.read(name,bound(name))));
        if(permissionPresent)for(String name:PERMISSION_FILES)files.put(name,pin(originals.read(name,bound(name))));
        JSONObject value=new JSONObject().put("schema",ORIGIN_SCHEMA).put("task_id",lease.task).put("generation",lease.generation)
                .put("owner_uid",lease.ownerUid).put("target_sha256",lease.target.sha256).put("scope_sha256",lease.scope.sha256)
                .put("journal_sha256",lease.journalSha256).put("runtime_generation",runtime).put("model_profile",profile)
                .put("boot_count",boot).put("observed_elapsed_ms",observed).put("operation_retired",true)
                .put("cancellation_worker_drained",true).put("visual_capture_drained",true).put("permission_worker_drained",true)
                .put("process_exit_observed",true).put("exit_code",0).put("output_eof",true)
                .put("output_overflow",false).put("output_read_failed",false).put("drain_work_finished",true)
                .put("permission_preparation_present",permissionPresent).put("original_files",files)
                .put("independent_current_absence_required",true).put("provides_cleanup_proof",false)
                .put("historical_cleanup_rewritten",false).put("grants_action_authority",false);
        return read(value.toString().getBytes(StandardCharsets.UTF_8),lease,boot,observed,originals);
    }
    public static Origin read(byte[] bytes,GeneralAppContract.Lease lease,int boot,long now,Originals originals)throws Exception{
        need(bytes!=null&&bytes.length>0&&bytes.length<=MAX_ORIGIN&&originals!=null,"GENERAL_COMPLETED_ORIGIN_BOUND");
        JSONObject v=GeneralAppContract.object(bytes);
        GeneralAppContract.keys(v,"schema","task_id","generation","owner_uid","target_sha256","scope_sha256","journal_sha256",
                "runtime_generation","model_profile","boot_count","observed_elapsed_ms","operation_retired","cancellation_worker_drained",
                "visual_capture_drained","permission_worker_drained","process_exit_observed","exit_code","output_eof","output_overflow",
                "output_read_failed","drain_work_finished","permission_preparation_present","original_files",
                "independent_current_absence_required","provides_cleanup_proof","historical_cleanup_rewritten","grants_action_authority");
        need(ORIGIN_SCHEMA.equals(s(v,"schema"))&&s(v,"runtime_generation").matches("[0-9a-f]{32}")
                &&!s(v,"model_profile").isEmpty()&&s(v,"model_profile").length()<=160,"GENERAL_COMPLETED_ORIGIN_DOMAIN");
        for(String key:Arrays.asList("operation_retired","cancellation_worker_drained","visual_capture_drained","permission_worker_drained",
                "process_exit_observed","output_eof","drain_work_finished","independent_current_absence_required"))flag(v,key,true);
        for(String key:Arrays.asList("output_overflow","output_read_failed","provides_cleanup_proof","historical_cleanup_rewritten","grants_action_authority"))flag(v,key,false);
        need(n(v,"exit_code")==0&&v.get("permission_preparation_present") instanceof Boolean,"GENERAL_COMPLETED_ORIGIN_STATUS");
        Origin origin=new Origin(bytes,v);origin.requireLease(lease,boot,now);
        need("CLEANUP_UNKNOWN".equals(lease.state)&&lease.spawned&&lease.display>1,"GENERAL_COMPLETED_ORIGINAL_STATE");
        JSONObject refs=v.getJSONObject("original_files");boolean permission=v.getBoolean("permission_preparation_present");
        if(permission)GeneralAppContract.keys(refs,"RESULT.json","RESOURCE-RESULT.json","BROKER-DRAIN.json","broker-output-stream.txt",
                "GENERAL-PERMISSION-START.json","GENERAL-PERMISSION-RESULT.json");
        else GeneralAppContract.keys(refs,BASE_FILES);
        JSONObject originalsRead=new JSONObject();byte[] broker=null;
        for(String name:BASE_FILES){
            byte[] data=checkedOriginal(refs,name,originals);
            if(name.equals("broker-output-stream.txt"))broker=data;else originalsRead.put(name,GeneralAppContract.object(data));
        }
        requireTask(originalsRead.getJSONObject("RESULT.json"),lease,origin.runtimeGeneration,origin.modelProfile);
        JSONObject resource=originalsRead.getJSONObject("RESOURCE-RESULT.json");
        need("hepta.general-app-resource-terminal.v1".equals(s(resource,"schema")),"GENERAL_COMPLETED_RESOURCE_DOMAIN");
        identity(resource,lease);flag(resource,"cleanup_known",false);flag(resource,"cancellation_worker_drained",true);
        need(n(resource,"physical_input_count")==0,"GENERAL_COMPLETED_RESOURCE_PHYSICAL");
        requireModel(resource.getJSONObject("model_cleanup"),lease);
        need(PublicProfileBusinessAbsenceRecovery.same(resource.getJSONObject("model_cleanup"),
                originalsRead.getJSONObject("RESULT.json").getJSONObject("model_cleanup"))
                &&PublicProfileBusinessAbsenceRecovery.same(resource.getJSONObject("model_cleanup"),lease.json().getJSONObject("model_cleanup")),
                "GENERAL_COMPLETED_MODEL_IDENTITY");
        requireDrain(originalsRead.getJSONObject("BROKER-DRAIN.json"),lease,broker,origin.observed);
        requireBroker(GeneralAppContract.object(broker),lease,origin.observed);
        if(permission)requirePermission(GeneralAppContract.object(checkedOriginal(refs,PERMISSION_FILES[0],originals)),
                GeneralAppContract.object(checkedOriginal(refs,PERMISSION_FILES[1],originals)),lease,origin.observed);
        return origin;
    }
    private static byte[] checkedOriginal(JSONObject refs,String name,Originals originals)throws Exception{
        JSONObject p=refs.getJSONObject(name);GeneralAppContract.keys(p,"bytes","sha256");
        long size=n(p,"bytes");need(size>0&&size<=bound(name)&&ProfileIdentity.hash(s(p,"sha256")),"GENERAL_COMPLETED_ORIGINAL_PIN");
        byte[] bytes=originals.read(name,bound(name));
        need(bytes!=null&&bytes.length==size&&s(p,"sha256").equals(GeneralAppContract.sha(bytes)),"GENERAL_COMPLETED_ORIGINAL_CHANGED");return bytes;
    }
    private static JSONObject pin(byte[] bytes)throws Exception{
        need(bytes!=null&&bytes.length>0,"GENERAL_COMPLETED_ORIGINAL_EMPTY");
        return new JSONObject().put("bytes",bytes.length).put("sha256",GeneralAppContract.sha(bytes));
    }
    public static int bound(String name)throws Exception{
        if("broker-output-stream.txt".equals(name))return MAX_BROKER;
        // Terminal evidence is larger than the lease journal; keep the existing held-file ceiling.
        if("RESULT.json".equals(name)||"RESOURCE-RESULT.json".equals(name))return MAX_TERMINAL;
        need(Arrays.asList(BASE_FILES).contains(name)||Arrays.asList(PERMISSION_FILES).contains(name),"GENERAL_COMPLETED_ORIGINAL_NAME");
        return GeneralAppContract.MAX_JOURNAL;
    }
    static void identity(JSONObject v,GeneralAppContract.Lease l)throws Exception{
        need(l.task.equals(s(v,"task_id"))&&l.generation.equals(s(v,"generation"))
                &&l.target.sha256.equals(s(v,"target_sha256"))&&l.scope.sha256.equals(s(v,"scope_sha256")),
                "GENERAL_COMPLETED_RECORD_IDENTITY");
    }
    static void requireTask(JSONObject t,GeneralAppContract.Lease l,String runtime,String profile)throws Exception{
        need("hepta.general-app-task-terminal.v1".equals(s(t,"schema"))&&l.task.equals(s(t,"task_id"))
                &&l.generation.equals(s(t,"generation"))&&l.target.sha256.equals(s(t,"target_sha256"))
                &&l.intent.ownerSha256.equals(s(t,"owner_sha256"))&&runtime.equals(s(t,"runtime_generation"))
                &&profile.equals(s(t,"model_profile")),"GENERAL_COMPLETED_TASK_IDENTITY");
        flag(t,"cleanup_known",false);flag(t,"cancellation_worker_drained",true);flag(t,"cancellation_worker_failed",false);
        flag(t,"visual_capture_drained",true);flag(t,"external_model_used",false);
        need(n(t,"physical_input_count")==0,"GENERAL_COMPLETED_TASK_PHYSICAL");
        requireModel(t.getJSONObject("model_cleanup"),l);
    }
    static void requireModel(JSONObject m,GeneralAppContract.Lease l)throws Exception{
        GeneralAppContract.keys(m,"cleanup_known","process_started","process_exit_observed","exit_code","generation","task_id","receipt_valid","receipt_sha256");
        flag(m,"cleanup_known",true);need(l.task.equals(s(m,"task_id"))&&m.get("process_started") instanceof Boolean
                &&m.get("process_exit_observed") instanceof Boolean&&m.get("receipt_valid") instanceof Boolean,"GENERAL_COMPLETED_MODEL_DOMAIN");
        if(m.getBoolean("process_started")){
            flag(m,"process_exit_observed",true);GeneralAppContract.integer(m,"exit_code");
        }else{flag(m,"process_exit_observed",false);need(m.get("exit_code")==JSONObject.NULL,"GENERAL_COMPLETED_MODEL_NO_PROCESS");}
        Object generation=m.get("generation"),receipt=m.get("receipt_sha256");
        need((generation==JSONObject.NULL||generation instanceof String)&&
                (receipt==JSONObject.NULL||receipt instanceof String&&ProfileIdentity.hash((String)receipt)),"GENERAL_COMPLETED_MODEL_FIELDS");
    }
    private static void requireDrain(JSONObject d,GeneralAppContract.Lease l,byte[] broker,long observed)throws Exception{
        GeneralAppContract.keys(d,"schema","task_id","generation","finished_elapsed_ms","captured_bytes","captured_sha256","output_eof",
                "output_overflow","output_read_failed","stream","process_exit_observed","exit_code","exit_observation","diagnostic_only","provides_cleanup_proof");
        need("hepta.general-app-broker-drain.v1".equals(s(d,"schema"))&&l.task.equals(s(d,"task_id"))
                &&l.generation.equals(s(d,"generation"))&&n(d,"finished_elapsed_ms")>=l.created
                &&n(d,"finished_elapsed_ms")<=observed&&n(d,"captured_bytes")==broker.length
                &&s(d,"captured_sha256").equals(GeneralAppContract.sha(broker)),"GENERAL_COMPLETED_DRAIN_IDENTITY");
        flag(d,"output_eof",true);flag(d,"output_overflow",false);flag(d,"output_read_failed",false);
        flag(d,"process_exit_observed",true);flag(d,"diagnostic_only",true);flag(d,"provides_cleanup_proof",false);
        need(n(d,"exit_code")==0&&"nonblocking_after_drain".equals(s(d,"exit_observation")),"GENERAL_COMPLETED_DRAIN_EXIT");
        JSONObject stream=d.getJSONObject("stream");
        GeneralAppContract.keys(stream,"schema","file","limit_bytes","opened","bytes_written","synced","closed",
                "path_identity_checked_after_writes","drain_finished","persistence_failure","receipt_failure","diagnostic_only","provides_cleanup_proof");
        need("hepta.general-app-broker-output-stream.v1".equals(s(stream,"schema"))&&"broker-output-stream.txt".equals(s(stream,"file"))
                &&n(stream,"limit_bytes")==MAX_BROKER&&n(stream,"bytes_written")==broker.length
                &&stream.get("persistence_failure")==JSONObject.NULL&&stream.get("receipt_failure")==JSONObject.NULL,
                "GENERAL_COMPLETED_STREAM_IDENTITY");
        for(String key:Arrays.asList("opened","synced","closed","path_identity_checked_after_writes","drain_finished","diagnostic_only"))flag(stream,key,true);
        flag(stream,"provides_cleanup_proof",false);
    }
    /** Known ordinary profile cleanup shape only. Unknown/detached/retained
     * variants keep the old manual recovery path, never a guessed conversion. */
    private static void requireBroker(JSONObject b,GeneralAppContract.Lease l,long observed)throws Exception{
        need("hepta.background-broker-terminal.v1".equals(s(b,"schema"))&&l.generation.equals(s(b,"generation"))
                &&n(b,"display_id")==l.display&&"RELEASED".equals(s(b,"state"))
                &&l.scope.sha256.equals(s(b,"display_scope_sha256")),"GENERAL_COMPLETED_BROKER_IDENTITY");
        flag(b,"release_confirmed",true);flag(b,"profile_custody_retained",false);flag(b,"public_scope_admission_retired",true);
        need(b.get("boot_count_read_retirement_failure")==JSONObject.NULL,"GENERAL_COMPLETED_BROKER_BOOT");
        JSONObject p=b.getJSONObject("profile_cleanup");
        need("hepta.profile-task-cleanup.v1".equals(s(p,"schema"))&&l.generation.equals(s(p,"generation"))
                &&n(p,"display_id")==l.display&&l.target.sha256.equals(s(p,"target_sha256"))
                &&n(p,"user_id")==l.target.profile.userId&&n(p,"user_serial")==l.target.profile.serial
                &&n(p,"full_uid")==l.target.fullUid,"GENERAL_COMPLETED_PROFILE_IDENTITY");
        for(String key:Arrays.asList("cleanup_known","live_tasks_absent","recents_tasks_absent"))flag(p,key,true);
        flag(p,"foreign_tasks_present",false);flag(p,"identity_unknown",false);
        JSONArray owned=p.getJSONArray("owned_tasks");need(owned.length()<=32&&(!l.launchAttempted||owned.length()>0),"GENERAL_COMPLETED_OWNED_BOUND");
        Set<Integer> expected=new HashSet<Integer>(),leaves=new HashSet<Integer>();
        for(int i=0;i<owned.length();i++){
            JSONObject row=owned.getJSONObject(i);GeneralAppContract.keys(row,"task_id","parent_task_id","task_token_id","user_id","user_serial","full_uid","live_absent","recents_absent");
            int leaf=GeneralAppContract.integer(row,"task_id"),parent=GeneralAppContract.integer(row,"parent_task_id");
            need(leaf>0&&parent>0&&leaf!=parent&&leaves.add(leaf)&&ProfileIdentity.uuid(s(row,"task_token_id"))
                    &&n(row,"user_id")==l.target.profile.userId&&n(row,"user_serial")==l.target.profile.serial
                    &&n(row,"full_uid")==l.target.fullUid,"GENERAL_COMPLETED_OWNED_IDENTITY");
            flag(row,"live_absent",true);flag(row,"recents_absent",true);expected.add(leaf);expected.add(parent);
        }
        JSONObject h=p.getJSONObject("public_foreign_recent_history");
        if(PublicProfileRecentHistory.DETACHED_CUSTODY.equals(h.optString("schema"))){
            need(PublicProfileRecentHistory.DETACHED_SCOPE.equals(s(p,"recents_absence_scope")),"GENERAL_COMPLETED_DETACHED_SCOPE");
            PublicProfileRecentHistory.requireDetachedHistoryCustody(h,l.target,l.scope,expected,observed);return;
        }
        GeneralAppContract.keys(h,"schema","target_sha256","foreign_dormant_history_preserved","nonphysical_history_preserved",
                "history_refusal_latched","history_refusal_reason","history_preservation_scope","physical_history_frozen",
                "unrelated_physical_history_changes_observed","recents_presentation_changes_observed","protected_history_sha256",
                "current_protected_history_sha256","baseline_elapsed_ms","current_elapsed_ms","baseline_raw_sha256","current_raw_sha256",
                "nonowned_history_sha256","baseline_task_ids","owned_task_ids","owned_target_absent","serialized_task_ids_grant_authority");
        need("hepta.public-profile-history-custody.v2".equals(s(h,"schema"))&&l.target.sha256.equals(s(h,"target_sha256"))
                &&"nonphysical_and_unresolved_recents".equals(s(h,"history_preservation_scope"))
                &&h.get("history_refusal_reason")==JSONObject.NULL,"GENERAL_COMPLETED_HISTORY_DOMAIN");
        for(String key:Arrays.asList("foreign_dormant_history_preserved","nonphysical_history_preserved","owned_target_absent"))flag(h,key,true);
        for(String key:Arrays.asList("history_refusal_latched","physical_history_frozen","serialized_task_ids_grant_authority"))flag(h,key,false);
        need(h.get("unrelated_physical_history_changes_observed") instanceof Boolean
                &&h.get("recents_presentation_changes_observed") instanceof Boolean,"GENERAL_COMPLETED_HISTORY_FLAGS");
        for(String key:Arrays.asList("protected_history_sha256","current_protected_history_sha256","baseline_raw_sha256","current_raw_sha256","nonowned_history_sha256"))
            need(ProfileIdentity.hash(s(h,key)),"GENERAL_COMPLETED_HISTORY_DIGEST");
        need(s(h,"protected_history_sha256").equals(s(h,"current_protected_history_sha256"))
                &&n(h,"baseline_elapsed_ms")>=l.created&&n(h,"current_elapsed_ms")>=n(h,"baseline_elapsed_ms")
                &&n(h,"current_elapsed_ms")<=observed,"GENERAL_COMPLETED_HISTORY_CHANGED");
        Set<Integer> baseline=ids(h.getJSONArray("baseline_task_ids")),current=ids(h.getJSONArray("owned_task_ids"));
        need(current.equals(expected)&&java.util.Collections.disjoint(baseline,current)
                &&"owned_target_only_with_unrelated_physical_history_audited".equals(s(p,"recents_absence_scope")),"GENERAL_COMPLETED_HISTORY_MEMBERSHIP");
    }
    private static Set<Integer> ids(JSONArray rows)throws Exception{
        need(rows.length()<=4096,"GENERAL_COMPLETED_HISTORY_BOUND");Set<Integer> out=new HashSet<Integer>();
        for(int i=0;i<rows.length();i++){Object v=rows.get(i);need(v instanceof Integer||v instanceof Long,"GENERAL_COMPLETED_HISTORY_ID_TYPE");
            long id=((Number)v).longValue();need(id>0&&id<=Integer.MAX_VALUE&&out.add((int)id),"GENERAL_COMPLETED_HISTORY_ID");}
        return out;
    }
    static void requirePermission(JSONObject start,JSONObject terminal,GeneralAppContract.Lease l,long observed)throws Exception{
        boolean handoff="hepta.general-app-permission-start.runtime-handoff.v1".equals(s(start,"schema"))
                &&"hepta.general-app-permission-terminal.runtime-handoff.v1".equals(s(terminal,"schema"));
        need(handoff||"hepta.general-app-permission-start.v1".equals(s(start,"schema"))
                &&"hepta.general-app-permission-terminal.v1".equals(s(terminal,"schema")),"GENERAL_COMPLETED_PERMISSION_DOMAIN");
        if(!handoff)for(String key:Arrays.asList("controller_runtime_handoff","start_attempt_id","start_attempt_request_sha256",
                "runtime_handoff_observed","root_handoff_is_pending","serialized_evidence_is_authority",
                "runtime_handoff_initial","runtime_handoff_latest"))
            need(!start.has(key)&&!terminal.has(key),"GENERAL_COMPLETED_PERMISSION_MIXED_DOMAIN");
        identity(start,l);identity(terminal,l);
        for(String key:Arrays.asList("owner_sha256","authorization_sha256","owner_goal_sha256","preparation_id"))
            need(s(start,key).equals(s(terminal,key)),"GENERAL_COMPLETED_PERMISSION_IDENTITY");
        need(l.intent.ownerSha256.equals(s(start,"owner_sha256"))&&l.authorizationSha256.equals(s(start,"authorization_sha256"))
                &&ProfileIdentity.hash(s(start,"owner_goal_sha256"))&&ProfileIdentity.uuid(s(start,"preparation_id")),
                "GENERAL_COMPLETED_PERMISSION_OWNER");
        long began=n(start,"started_elapsed_ms"),deadline=n(start,"deadline_elapsed_ms");
        need(began>=l.created&&deadline>began&&deadline-began<=GeneralAppPermissionRequest.MAX_PREPARATION_MS&&deadline<=l.expires
                &&n(terminal,"started_elapsed_ms")==began&&n(terminal,"deadline_elapsed_ms")==deadline
                &&n(terminal,"finished_elapsed_ms")>=began&&n(terminal,"finished_elapsed_ms")<=observed,"GENERAL_COMPLETED_PERMISSION_CLOCK");
        flag(terminal,"worker_drained",true);flag(terminal,"retired",true);
        for(String key:Arrays.asList("permission_grant_supported","business_model_used","business_success_claimed","grants_action_authority"))flag(terminal,key,false);
        flag(start,"permission_grant_supported",false);flag(start,"business_model_used",false);flag(start,"automatic_retry",false);
        flag(start,"controller_locator_is_authority",false);
        if(handoff)requireRuntimePermission(start,terminal,l,observed);
    }

    /** Validate the immutable handoff records, not a live controller or an
     * action permit. Original retirement and independent absence are unchanged. */
    private static void requireRuntimePermission(JSONObject start,JSONObject terminal,
            GeneralAppContract.Lease l,long observed)throws Exception{
        GeneralAppContract.keys(start,"schema","task_id","generation","owner_sha256","authorization_sha256",
                "owner_goal_sha256","target_sha256","scope_sha256","preparation_id","started_elapsed_ms","deadline_elapsed_ms",
                "owner_goal","controller_ui_locator","controller_locator_is_authority","business_model_used",
                "permission_grant_supported","automatic_retry","controller_runtime_handoff","start_attempt_id",
                "start_attempt_request_sha256","runtime_handoff_observed","root_handoff_is_pending","serialized_evidence_is_authority");
        GeneralAppContract.keys(terminal,"schema","task_id","generation","owner_sha256","authorization_sha256",
                "owner_goal_sha256","target_sha256","scope_sha256","preparation_id","started_elapsed_ms","deadline_elapsed_ms",
                "preparation_completed","worker_admitted","worker_drained","retired","worker","permission_grant_supported",
                "business_model_used","business_success_claimed","grants_action_authority","error","finished_elapsed_ms",
                "controller_runtime_handoff","start_attempt_id","start_attempt_request_sha256","runtime_handoff_observed",
                "runtime_handoff_initial","runtime_handoff_latest","serialized_evidence_is_authority");
        need(GeneralAppPermissionRequest.RUNTIME_HANDOFF.equals(s(start,"controller_runtime_handoff"))
                &&s(start,"controller_runtime_handoff").equals(s(terminal,"controller_runtime_handoff"))
                &&s(start,"start_attempt_id").matches("[0-9a-f]{32}")
                &&ProfileIdentity.hash(s(start,"start_attempt_request_sha256"))
                &&s(start,"start_attempt_id").equals(s(terminal,"start_attempt_id"))
                &&s(start,"start_attempt_request_sha256").equals(s(terminal,"start_attempt_request_sha256")),
                "GENERAL_COMPLETED_HANDOFF_START_IDENTITY");
        flag(start,"runtime_handoff_observed",false);flag(start,"root_handoff_is_pending",true);
        flag(start,"serialized_evidence_is_authority",false);flag(terminal,"serialized_evidence_is_authority",false);
        flag(terminal,"runtime_handoff_observed",true);
        need(terminal.get("preparation_completed") instanceof Boolean
                &&terminal.get("worker_admitted") instanceof Boolean
                &&(terminal.get("error")==JSONObject.NULL||terminal.get("error") instanceof String),
                "GENERAL_COMPLETED_HANDOFF_TERMINAL_TYPE");
        PublicPermissionControllerUi.Locator locator=PublicPermissionControllerUi.Locator.fromWire(s(start,"controller_ui_locator"));
        need(locator.uid==l.ownerUid&&locator.ownerSha256.equals(l.intent.ownerSha256)
                &&locator.display!=l.display&&locator.captured<=l.created
                &&ProfileTarget.CTRIP.equals(l.target.packageName)
                &&n(start,"deadline_elapsed_ms")<=l.expires-30000,
                "GENERAL_COMPLETED_HANDOFF_CONTROLLER");
        JSONObject goal=start.getJSONObject("owner_goal");
        need("hepta.native-app-owner.v1".equals(s(goal,"schema"))&&"native_flight_results".equals(s(goal,"kind"))
                &&l.target.packageName.equals(s(goal,"package_name"))&&l.intent.ownerSha256.equals(s(goal,"owner_sha256"))
                &&s(start,"owner_goal_sha256").equals(s(goal,"contract_sha256")),
                "GENERAL_COMPLETED_HANDOFF_OWNER_GOAL");
        for(String key:Arrays.asList("owner_rewritten","grants_tool_authority","query_executed","business_verified"))
            flag(goal,key,false);
        if(terminal.getBoolean("worker_admitted")){
            JSONObject worker=terminal.getJSONObject("worker");
            GeneralAppContract.keys(worker,"schema","task_id","worker_pending","worker_drained","retired",
                    "owner_deny_button_requested","attempt_reserved","attempt_result_written","publication_sha256",
                    "publication_elapsed_ms","owner_visible_choice_registered","deadline_elapsed_ms","business_model_used",
                    "permission_grant_supported","automatic_retry","visible_pixels_verified","ordinary_ui_state_published",
                    "initial_window_coordination");
            need(worker.get("retired") instanceof Boolean&&worker.get("visible_pixels_verified") instanceof Boolean
                    &&worker.get("ordinary_ui_state_published") instanceof Boolean
                    &&(worker.get("initial_window_coordination")==JSONObject.NULL||worker.get("initial_window_coordination") instanceof JSONObject),
                    "GENERAL_COMPLETED_HANDOFF_WORKER_FIELDS");
            need("hepta.permission-preparation-worker.v1".equals(s(worker,"schema"))
                    &&l.task.equals(s(worker,"task_id"))&&n(worker,"deadline_elapsed_ms")>n(start,"started_elapsed_ms")
                    &&n(worker,"deadline_elapsed_ms")<=n(start,"deadline_elapsed_ms"),
                    "GENERAL_COMPLETED_HANDOFF_WORKER_IDENTITY");
            flag(worker,"worker_pending",false);flag(worker,"worker_drained",true);
            for(String key:Arrays.asList("business_model_used","permission_grant_supported","automatic_retry",
                    "owner_deny_button_requested","attempt_reserved","attempt_result_written","owner_visible_choice_registered"))
                flag(worker,key,false);
        }else need(terminal.get("worker")==JSONObject.NULL,"GENERAL_COMPLETED_HANDOFF_UNADMITTED_WORKER");
        JSONObject first=terminal.getJSONObject("runtime_handoff_initial"),last=terminal.getJSONObject("runtime_handoff_latest");
        requireRuntimeController(first,start,l,locator,n(terminal,"finished_elapsed_ms"));
        requireRuntimeController(last,start,l,locator,n(terminal,"finished_elapsed_ms"));
        for(String key:Arrays.asList("schema","generation","scope_sha256","locator_sha256","owner_uid","owner_pid",
                "task_id","display_id","owned_display_id","component","start_visible_observed_elapsed_ms",
                "handoff_elapsed_ms","preparation_id","preparation_deadline_elapsed_ms","controller_runtime_handoff"))
            need(first.get(key).equals(last.get(key)),"GENERAL_COMPLETED_HANDOFF_PAIR_CHANGED");
        need(n(last,"observed_elapsed_ms")>=n(first,"observed_elapsed_ms")
                &&n(last,"observed_elapsed_ms")<=observed,"GENERAL_COMPLETED_HANDOFF_PAIR_CLOCK");
        if(first.has("owner_preselection"))
            need(PublicProfileBusinessAbsenceRecovery.same(first.getJSONObject("owner_preselection"),
                    last.getJSONObject("owner_preselection")),"GENERAL_COMPLETED_HANDOFF_PRESELECTION_CHANGED");
    }
    private static void requireRuntimeController(JSONObject proof,JSONObject start,GeneralAppContract.Lease l,
            PublicPermissionControllerUi.Locator locator,long finished)throws Exception{
        String schema=s(proof,"schema");
        boolean preselected="hepta.permission-controller-runtime-preselection-observation.v1".equals(schema);
        need(preselected||"hepta.permission-controller-runtime-observation.v1".equals(schema),
                "GENERAL_COMPLETED_HANDOFF_OBSERVATION_DOMAIN");
        Set<String> fields=new HashSet<String>(Arrays.asList("schema","generation","scope_sha256","locator_sha256",
                "owner_uid","owner_pid","task_id","display_id","owned_display_id","component","actual_task_token_retained",
                "observed_elapsed_ms","serialized_locator_grants_authority","physical_input_authorized","observation_valid",
                "start_visible_observed_elapsed_ms","handoff_elapsed_ms","preparation_id","preparation_deadline_elapsed_ms",
                "controller_runtime_handoff","start_visibility_required","runtime_visibility_required","controller_currently_visible",
                "handoff_one_use","user_permission_choice_authorized","serialized_evidence_is_authority"));
        if(preselected)fields.add("owner_preselection");
        GeneralAppContract.keys(proof,fields.toArray(new String[0]));
        need(l.generation.equals(s(proof,"generation"))&&l.scope.sha256.equals(s(proof,"scope_sha256"))
                &&ProfileIdentity.sha(locator.wire()).equals(s(proof,"locator_sha256"))
                &&n(proof,"owner_uid")==locator.uid&&n(proof,"owner_pid")==locator.pid
                &&n(proof,"task_id")==locator.task&&n(proof,"display_id")==locator.display
                &&n(proof,"owned_display_id")==l.display&&locator.component.equals(s(proof,"component"))
                &&s(start,"preparation_id").equals(s(proof,"preparation_id"))
                &&n(start,"deadline_elapsed_ms")==n(proof,"preparation_deadline_elapsed_ms")
                &&GeneralAppPermissionRequest.RUNTIME_HANDOFF.equals(s(proof,"controller_runtime_handoff")),
                "GENERAL_COMPLETED_HANDOFF_OBSERVATION_IDENTITY");
        for(String key:Arrays.asList("actual_task_token_retained","observation_valid","start_visibility_required","handoff_one_use"))
            flag(proof,key,true);
        for(String key:Arrays.asList("runtime_visibility_required","user_permission_choice_authorized",
                "serialized_locator_grants_authority","serialized_evidence_is_authority","physical_input_authorized"))
            flag(proof,key,false);
        need(proof.get("controller_currently_visible") instanceof Boolean,"GENERAL_COMPLETED_HANDOFF_VISIBILITY_TYPE");
        long visible=n(proof,"start_visible_observed_elapsed_ms"),handoff=n(proof,"handoff_elapsed_ms"),at=n(proof,"observed_elapsed_ms");
        need(visible>=locator.captured&&visible-locator.captured<=15000&&handoff>=visible
                &&handoff>=n(start,"started_elapsed_ms")&&at>=handoff&&at<n(start,"deadline_elapsed_ms")&&at<=finished,
                "GENERAL_COMPLETED_HANDOFF_OBSERVATION_CLOCK");
        if(preselected)requireRuntimePreselection(proof.getJSONObject("owner_preselection"),proof,start,l,locator);
        else need(visible>=l.created&&handoff-locator.captured<=15000,
                "GENERAL_COMPLETED_HANDOFF_VISIBLE_BIND_CLOCK");
    }
    private static void requireRuntimePreselection(JSONObject owner,JSONObject proof,JSONObject start,
            GeneralAppContract.Lease l,PublicPermissionControllerUi.Locator locator)throws Exception{
        GeneralAppContract.keys(owner,"schema","phase","task_id","generation","owner_sha256","authorization_sha256",
                "owner_goal_sha256","start_attempt_id","start_attempt_request_sha256","owner_uid","owner_pid","boot_count",
                "locator_sha256","locator_captured_elapsed_ms","preparation_created_elapsed_ms","preparation_deadline_elapsed_ms",
                "budget_id","budget_sha256","initial_lease_ttl_ms","start_visible_observed_elapsed_ms","observed_elapsed_ms",
                "target_bound","target_commit_attempted","target_committed_elapsed_ms","target_sha256","display_scope_sha256",
                "owned_display_id","runtime_handoff_attempted","retired","refused","terminal_reason","actual_task_token_retained",
                "preselection_created_display","preselection_launched_app","permission_input_authorized","physical_input_authorized",
                "cleanup_authorized","serialized_evidence_is_authority","target_commit_one_use","runtime_handoff_one_use");
        need("hepta.general-owner-preselection.v1".equals(s(owner,"schema"))
                &&"RUNTIME_HANDOFF_CONSUMED".equals(s(owner,"phase"))&&l.task.equals(s(owner,"task_id"))
                &&l.generation.equals(s(owner,"generation"))&&l.intent.ownerSha256.equals(s(owner,"owner_sha256"))
                &&l.authorizationSha256.equals(s(owner,"authorization_sha256"))
                &&s(start,"owner_goal_sha256").equals(s(owner,"owner_goal_sha256"))
                &&s(start,"start_attempt_id").equals(s(owner,"start_attempt_id"))
                &&s(start,"start_attempt_request_sha256").equals(s(owner,"start_attempt_request_sha256"))
                &&n(owner,"owner_uid")==locator.uid&&n(owner,"owner_pid")==locator.pid&&n(owner,"boot_count")==l.boot
                &&ProfileIdentity.sha(locator.wire()).equals(s(owner,"locator_sha256"))
                &&n(owner,"locator_captured_elapsed_ms")==locator.captured
                &&l.intent.budget.id.equals(s(owner,"budget_id"))&&l.intent.budget.sha256.equals(s(owner,"budget_sha256"))
                &&n(owner,"initial_lease_ttl_ms")==l.intent.budget.ttlMs
                &&l.target.sha256.equals(s(owner,"target_sha256"))&&l.scope.sha256.equals(s(owner,"display_scope_sha256"))
                &&n(owner,"owned_display_id")==l.display,"GENERAL_COMPLETED_HANDOFF_PRESELECTION_IDENTITY");
        for(String key:Arrays.asList("target_bound","target_commit_attempted","runtime_handoff_attempted",
                "actual_task_token_retained","target_commit_one_use","runtime_handoff_one_use"))flag(owner,key,true);
        for(String key:Arrays.asList("retired","refused","preselection_created_display","preselection_launched_app",
                "permission_input_authorized","physical_input_authorized","cleanup_authorized","serialized_evidence_is_authority"))
            flag(owner,key,false);
        need(owner.get("terminal_reason")==JSONObject.NULL,"GENERAL_COMPLETED_HANDOFF_PRESELECTION_TERMINAL");
        long created=n(owner,"preparation_created_elapsed_ms"),deadline=n(owner,"preparation_deadline_elapsed_ms"),
                visible=n(owner,"start_visible_observed_elapsed_ms"),committed=n(owner,"target_committed_elapsed_ms"),
                handoff=n(proof,"handoff_elapsed_ms");
        need(created>=locator.captured&&created<=Long.MAX_VALUE-PublicPermissionControllerUi.PreselectionContext.RUN_PREPARATION_MS
                &&deadline==created+PublicPermissionControllerUi.PreselectionContext.RUN_PREPARATION_MS
                &&visible>=created&&visible==n(proof,"start_visible_observed_elapsed_ms")&&l.created>=visible
                &&committed>=l.created&&committed<=handoff&&handoff<deadline
                &&n(owner,"observed_elapsed_ms")==handoff,
                "GENERAL_COMPLETED_HANDOFF_PRESELECTION_CLOCK");
    }
    public static JSONObject requireRecovery(JSONObject proof,GeneralAppContract.Lease lease,Origin origin,String request,int boot,long started,long now)throws Exception{
        need(origin!=null,"GENERAL_COMPLETED_ORIGIN_REQUIRED");origin.requireLease(lease,boot,started);
        return GeneralAppContract.requireCompletedRecovery(proof,lease,origin,request,boot,started,now);
    }
    private static String s(JSONObject j,String k)throws Exception{return GeneralAppContract.string(j,k);}
    private static long n(JSONObject j,String k)throws Exception{return GeneralAppContract.number(j,k);}
    private static void flag(JSONObject j,String k,boolean expected)throws Exception{need(Boolean.valueOf(expected).equals(j.get(k)),"GENERAL_COMPLETED_FLAG_"+k.toUpperCase(java.util.Locale.ROOT));}
    private static void need(boolean v,String code)throws java.io.IOException{GeneralAppContract.need(v,code);}
}
