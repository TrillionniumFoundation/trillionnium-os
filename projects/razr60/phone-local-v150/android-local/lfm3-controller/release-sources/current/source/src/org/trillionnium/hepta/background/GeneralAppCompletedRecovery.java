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
        need("hepta.general-app-permission-start.v1".equals(s(start,"schema"))
                &&"hepta.general-app-permission-terminal.v1".equals(s(terminal,"schema")),"GENERAL_COMPLETED_PERMISSION_DOMAIN");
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
