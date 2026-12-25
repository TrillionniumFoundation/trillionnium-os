package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.json.JSONObject;

/** Eligibility of the original in-memory retired General owner.
 * These bytes grant no launch, input, cleanup or journal-retirement authority.
 * A separately authenticated held broker and a full independent absence proof
 * remain necessary; old failed terminal records are never rewritten.
 */
public final class GeneralAppRetiredOwnerRecovery {
    public static final String ORIGIN_SCHEMA="hepta.general-app-retired-owner-origin.v1";
    public static final String RECOVERY_SCHEMA="hepta.general-app-retired-owner-current-absence.v1";
    public static final int MAX_ORIGIN=16384;
    private static final String[] FILES={"RESULT.json","RESOURCE-RESULT.json"};
    private static final String[] PERMISSION={"GENERAL-PERMISSION-START.json","GENERAL-PERMISSION-RESULT.json"};
    private GeneralAppRetiredOwnerRecovery(){}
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
            JSONObject v=json();
            need(lease!=null&&boot==lease.boot&&n(v,"boot_count")==boot&&observed>=lease.created&&now>=observed,
                    "GENERAL_RETIRED_OWNER_BOOT_CLOCK");
            need(task.equals(lease.task)&&generation.equals(lease.generation)&&n(v,"owner_uid")==lease.ownerUid
                    &&s(v,"journal_sha256").equals(lease.journalSha256)&&s(v,"target_sha256").equals(lease.target.sha256)
                    &&s(v,"scope_sha256").equals(lease.scope.sha256)&&n(v,"original_expires_elapsed_ms")==lease.expires,
                    "GENERAL_RETIRED_OWNER_LEASE_CHANGED");
        }
    }
    /** The caller must also hold the private Run/Resource/RecoveryPermit checks.
     * All supplied booleans describe that exact owner, never an Intent or model request. */
    public static Origin capture(GeneralAppContract.Lease lease,String runtime,String profile,int boot,long observed,
            boolean ownerRequested,boolean retired,boolean cancellationDrained,boolean visualDrained,
            boolean permissionDrained,boolean modelIdle,boolean permissionPresent,
            GeneralAppCompletedRecovery.Originals originals)throws Exception{
        need(lease!=null&&originals!=null&&runtime!=null&&runtime.matches("[0-9a-f]{32}")
                &&profile!=null&&!profile.isEmpty()&&profile.length()<=160,"GENERAL_RETIRED_OWNER_ARGUMENTS");
        need(ownerRequested&&retired&&cancellationDrained&&visualDrained&&permissionDrained&&modelIdle,
                "GENERAL_RETIRED_OWNER_WORK_NOT_FINISHED");
        JSONObject files=new JSONObject();
        for(String name:FILES)files.put(name,pin(name,originals.read(name,GeneralAppCompletedRecovery.bound(name))));
        if(permissionPresent)for(String name:PERMISSION)files.put(name,pin(name,originals.read(name,GeneralAppCompletedRecovery.bound(name))));
        JSONObject v=new JSONObject().put("schema",ORIGIN_SCHEMA).put("task_id",lease.task).put("generation",lease.generation)
                .put("owner_uid",lease.ownerUid).put("target_sha256",lease.target.sha256).put("scope_sha256",lease.scope.sha256)
                .put("journal_sha256",lease.journalSha256).put("runtime_generation",runtime).put("model_profile",profile)
                .put("boot_count",boot).put("observed_elapsed_ms",observed).put("original_expires_elapsed_ms",lease.expires)
                .put("owner_cleanup_requested",true).put("operation_retired",true).put("action_claim_drained",true)
                .put("cancellation_worker_drained",true).put("visual_capture_drained",true).put("permission_worker_drained",true)
                .put("model_task_cleanup_known",true).put("permission_preparation_present",permissionPresent)
                .put("original_files",files).put("broker_exit_claimed",false).put("provides_cleanup_proof",false)
                .put("independent_current_absence_required",true).put("business_deadline_extended",false)
                .put("historical_cleanup_rewritten",false).put("grants_action_authority",false);
        return read(v.toString().getBytes(StandardCharsets.UTF_8),lease,boot,observed,originals);
    }

    public static Origin read(byte[] bytes,GeneralAppContract.Lease lease,int boot,long now,
            GeneralAppCompletedRecovery.Originals originals)throws Exception{
        need(bytes!=null&&bytes.length>0&&bytes.length<=MAX_ORIGIN&&originals!=null,"GENERAL_RETIRED_OWNER_ORIGIN_BOUND");
        JSONObject v=GeneralAppContract.object(bytes);
        GeneralAppContract.keys(v,"schema","task_id","generation","owner_uid","target_sha256","scope_sha256","journal_sha256",
                "runtime_generation","model_profile","boot_count","observed_elapsed_ms","original_expires_elapsed_ms",
                "owner_cleanup_requested","operation_retired","action_claim_drained","cancellation_worker_drained",
                "visual_capture_drained","permission_worker_drained","model_task_cleanup_known","permission_preparation_present",
                "original_files","broker_exit_claimed","provides_cleanup_proof","independent_current_absence_required",
                "business_deadline_extended","historical_cleanup_rewritten","grants_action_authority");
        need(ORIGIN_SCHEMA.equals(s(v,"schema"))&&s(v,"runtime_generation").matches("[0-9a-f]{32}")
                &&!s(v,"model_profile").isEmpty()&&s(v,"model_profile").length()<=160,"GENERAL_RETIRED_OWNER_DOMAIN");
        for(String key:Arrays.asList("owner_cleanup_requested","operation_retired","action_claim_drained","cancellation_worker_drained",
                "visual_capture_drained","permission_worker_drained","model_task_cleanup_known","independent_current_absence_required"))flag(v,key,true);
        for(String key:Arrays.asList("broker_exit_claimed","provides_cleanup_proof","business_deadline_extended",
                "historical_cleanup_rewritten","grants_action_authority"))flag(v,key,false);
        need(v.get("permission_preparation_present") instanceof Boolean,"GENERAL_RETIRED_OWNER_PERMISSION_TYPE");
        Origin origin=new Origin(bytes,v);origin.requireLease(lease,boot,now);
        need("CLEANUP_UNKNOWN".equals(lease.state)&&lease.spawned&&lease.launchAttempted&&lease.display>1,
                "GENERAL_RETIRED_OWNER_POSTLAUNCH_STATE");
        JSONObject refs=v.getJSONObject("original_files");boolean permission=v.getBoolean("permission_preparation_present");
        if(permission)GeneralAppContract.keys(refs,"RESULT.json","RESOURCE-RESULT.json",
                "GENERAL-PERMISSION-START.json","GENERAL-PERMISSION-RESULT.json");
        else GeneralAppContract.keys(refs,FILES);
        JSONObject terminal=GeneralAppContract.object(checked(refs,FILES[0],originals));
        JSONObject resource=GeneralAppContract.object(checked(refs,FILES[1],originals));
        GeneralAppCompletedRecovery.requireTask(terminal,lease,origin.runtimeGeneration,origin.modelProfile);
        need(terminal.get("goal_verified") instanceof Boolean,"GENERAL_RETIRED_OWNER_GOAL_TYPE");
        need("hepta.general-app-resource-terminal.v1".equals(s(resource,"schema")),"GENERAL_RETIRED_OWNER_RESOURCE_DOMAIN");
        GeneralAppCompletedRecovery.identity(resource,lease);flag(resource,"cleanup_known",false);
        flag(resource,"cancellation_worker_drained",true);
        need(terminal.get("goal_verified").equals(resource.get("business_goal_verified")),"GENERAL_RETIRED_OWNER_ORIGINAL_GOAL_CHANGED");
        need(n(resource,"physical_input_count")==0,"GENERAL_RETIRED_OWNER_PHYSICAL");
        GeneralAppCompletedRecovery.requireModel(resource.getJSONObject("model_cleanup"),lease);
        need(PublicProfileBusinessAbsenceRecovery.same(resource.getJSONObject("model_cleanup"),terminal.getJSONObject("model_cleanup"))
                &&PublicProfileBusinessAbsenceRecovery.same(resource.getJSONObject("model_cleanup"),lease.json().getJSONObject("model_cleanup")),
                "GENERAL_RETIRED_OWNER_MODEL_IDENTITY");
        if(permission)GeneralAppCompletedRecovery.requirePermission(
                GeneralAppContract.object(checked(refs,PERMISSION[0],originals)),
                GeneralAppContract.object(checked(refs,PERMISSION[1],originals)),lease,origin.observed);
        return origin;
    }
    /** Transport receipt only. It never substitutes for the independent absence proof. */
    public static void requireAttempt(JSONObject response,GeneralAppContract.Lease lease,Origin origin,
            BrokerProtocol.RetiredOwnerCleanupRequest request,long now)throws Exception{
        need(origin!=null&&request!=null&&response!=null,"GENERAL_RETIRED_OWNER_ATTEMPT_REQUIRED");
        BrokerProtocol.RetainedCleanupRequest old=request.original;origin.requireLease(lease,lease.boot,old.started);
        need(origin.sha256.equals(request.originSha256)&&lease.task.equals(old.taskId)&&lease.generation.equals(old.generation)
                &&lease.target.sha256.equals(old.targetSha256)&&lease.scope.sha256.equals(old.scopeSha256)
                &&old.started<=now&&now<old.deadline,"GENERAL_RETIRED_OWNER_ATTEMPT_IDENTITY");
        need("hepta.retired-general-owner-cleanup-attempt.v1".equals(s(response,"schema"))
                &&PublicProfileBusinessAbsenceRecovery.same(response.getJSONObject("request"),new JSONObject(request.evidence())),
                "GENERAL_RETIRED_OWNER_ATTEMPT_DOMAIN");
        JSONObject inner=response.getJSONObject("original_retained_attempt");
        JSONObject normalized=new JSONObject(response.toString());normalized.remove("original_retained_attempt");
        normalized.put("schema",inner.get("schema")).put("request",new JSONObject(old.evidence()));
        need(s(inner,"schema").matches("hepta\\.retained-profile-cleanup-attempt\\.v[1-4]")
                &&PublicProfileBusinessAbsenceRecovery.same(normalized,inner),"GENERAL_RETIRED_OWNER_ATTEMPT_PAIR");
        for(String key:Arrays.asList("claimed","entered","finished"))flag(inner,key,true);
        for(String key:Arrays.asList("business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed"))flag(inner,key,false);
        need(n(inner,"finished_elapsed_ms")>=old.started&&n(inner,"finished_elapsed_ms")<old.deadline,
                "GENERAL_RETIRED_OWNER_ATTEMPT_DEADLINE");
    }
    private static byte[] checked(JSONObject refs,String name,GeneralAppCompletedRecovery.Originals originals)throws Exception{
        JSONObject p=refs.getJSONObject(name);GeneralAppContract.keys(p,"bytes","sha256");
        long n=n(p,"bytes");need(n>0&&n<=GeneralAppCompletedRecovery.bound(name)&&ProfileIdentity.hash(s(p,"sha256")),
                "GENERAL_RETIRED_OWNER_ORIGINAL_PIN");
        byte[] bytes=originals.read(name,GeneralAppCompletedRecovery.bound(name));
        need(bytes!=null&&bytes.length==n&&s(p,"sha256").equals(GeneralAppContract.sha(bytes)),"GENERAL_RETIRED_OWNER_ORIGINAL_CHANGED");
        return bytes;
    }
    private static JSONObject pin(String name,byte[] bytes)throws Exception{
        need(bytes!=null&&bytes.length>0&&bytes.length<=GeneralAppCompletedRecovery.bound(name),"GENERAL_RETIRED_OWNER_ORIGINAL_BOUND");
        return new JSONObject().put("bytes",bytes.length).put("sha256",GeneralAppContract.sha(bytes));
    }
    public static JSONObject requireRecovery(JSONObject proof,GeneralAppContract.Lease lease,Origin origin,
            String request,int boot,long started,long now)throws Exception{
        need(origin!=null,"GENERAL_RETIRED_OWNER_ORIGIN_REQUIRED");origin.requireLease(lease,boot,started);
        return GeneralAppContract.requireRetiredOwnerRecovery(proof,lease,origin,request,boot,started,now);
    }
    private static String s(JSONObject j,String k)throws Exception{return GeneralAppContract.string(j,k);}
    private static long n(JSONObject j,String k)throws Exception{return GeneralAppContract.number(j,k);}
    private static void flag(JSONObject j,String k,boolean v)throws Exception{need(Boolean.valueOf(v).equals(j.get(k)),"GENERAL_RETIRED_OWNER_FLAG_"+k.toUpperCase(java.util.Locale.ROOT));}
    private static void need(boolean v,String c)throws java.io.IOException{GeneralAppContract.need(v,c);}
}
