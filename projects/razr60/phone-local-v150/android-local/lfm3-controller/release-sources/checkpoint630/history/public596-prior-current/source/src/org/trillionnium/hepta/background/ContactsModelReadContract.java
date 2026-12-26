package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.json.JSONObject;

/** Original private journal of the independent Contacts model-read domain.
 * Decoding supplies no live model, display, input or recovery authority. */
public final class ContactsModelReadContract {
    public static final String JOURNAL="contacts-model-read.active.v1.json";
    public static final String SCHEMA="hepta.contacts-model-read-session.v1";
    public static final String CAPABILITY="contacts-model-read.qwen-text.v1";
    public static final int MAX_JOURNAL=196608,MAX_RECOVERY_OUTPUT=8388608;
    public static final long LIMIT_MS=12000;
    public static final String RECOVERY_SCHEMA="hepta.contacts-model-read-current-absence.v1";
    public static final long TTL_MS=90000L,CLEANUP_RESERVE_MS=20000L;
    private ContactsModelReadContract(){}
    public static final class Lease {
        public final String task,generation,state,journalSha256,owner,authorizationSha,runtimeGeneration,runtimeConfigSha,modelProfile;
        public final int ownerUid,boot,display;
        public final long created,expires,workDeadline;
        public final ExplicitProfileChoice choice;
        public final ExplicitProfileTarget target;
        public final PublicOwnGroupPolicy.Scope scope;
        public final ContactsReadOnlyPlan contactsPlan;
        public final boolean spawned,launchAttempted,modelReservationAttempted,modelBeginReturned,modelRequestAttempted;
        private final byte[] original;
        public Lease(byte[] bytes,int expectedOwner)throws Exception{
            ExplicitReadOnlyContract.need(bytes!=null&&bytes.length>0&&bytes.length<=MAX_JOURNAL,"CONTACTS_MODEL_JOURNAL_BOUND");
            JSONObject j=ExplicitReadOnlyContract.object(bytes);
            ExplicitReadOnlyContract.keys(j,"schema","capability","task_id","generation","owner_uid","boot_count",
                    "created_elapsed_ms","expires_elapsed_ms","work_deadline_elapsed_ms","choice_wire","target_wire","target_sha256",
                    "scope_wire","scope_sha256","state","spawn_attempted","launch_attempted","display_id","last_response",
                    "retained_nonce_sha256","original_owner","authorization_sha256","runtime_generation","runtime_config_sha256",
                    "model_profile","compute","context_tokens","threads","model_reservation_attempted","model_begin_returned","model_request_attempted","model_cleanup");
            need(SCHEMA.equals(text(j,"schema"))&&CAPABILITY.equals(text(j,"capability")),"CONTACTS_MODEL_JOURNAL_DOMAIN");
            ownerUid=integer(j,"owner_uid");boot=integer(j,"boot_count");display=integer(j,"display_id");
            need(ownerUid==expectedOwner&&ownerUid>=10000&&ownerUid<90000&&boot>=0&&(display==-1||display>1),"CONTACTS_MODEL_JOURNAL_OWNER");
            task=text(j,"task_id");generation=text(j,"generation");state=text(j,"state");
            need(task.matches("[0-9a-f]{32}")&&ProfileIdentity.uuid(generation)&&Arrays.asList("RESERVED","STARTING","ACTIVE","CLOSING","CLEANUP_UNKNOWN","RELEASED").contains(state),"CONTACTS_MODEL_JOURNAL_IDENTITY");
            created=number(j,"created_elapsed_ms");expires=number(j,"expires_elapsed_ms");workDeadline=number(j,"work_deadline_elapsed_ms");
            need(created>=0&&expires>created&&expires-created==TTL_MS&&workDeadline==expires-CLEANUP_RESERVE_MS,"CONTACTS_MODEL_JOURNAL_DEADLINE");
            choice=ExplicitProfileChoice.fromWire(text(j,"choice_wire"));target=ExplicitProfileTarget.fromWire(text(j,"target_wire"));choice.requireTarget(target);
            need(ContactsReadOnlyPlan.applies(target)&&target.sha256.equals(text(j,"target_sha256")),"CONTACTS_MODEL_JOURNAL_TARGET");
            owner=text(j,"original_owner");authorizationSha=text(j,"authorization_sha256");
            runtimeGeneration=text(j,"runtime_generation");runtimeConfigSha=text(j,"runtime_config_sha256");modelProfile=text(j,"model_profile");
            need(!owner.isEmpty()&&owner.length()<=8192&&owner.indexOf('\0')<0&&ProfileIdentity.hash(authorizationSha)
                    &&runtimeGeneration.matches("[0-9a-f]{32}")&&ProfileIdentity.hash(runtimeConfigSha)
                    &&modelProfile.equals("qwen3.5-4b-q4_0")&&"npu".equals(text(j,"compute"))&&integer(j,"context_tokens")==8192&&integer(j,"threads")==4,"CONTACTS_MODEL_JOURNAL_ORIGINAL_OWNER_RUNTIME");
            scope=PublicOwnGroupPolicy.Scope.fromWire(text(j,"scope_wire"));scope.requireConfig(ownerUid,generation,expires,target);
            need(scope.taskId.equals(task)&&scope.bootCount==boot&&scope.createdElapsedMs==created&&scope.sha256.equals(text(j,"scope_sha256"))
                    &&scope.ownerSha256.equals(ProfileIdentity.sha(owner.getBytes(StandardCharsets.UTF_8))),"CONTACTS_MODEL_JOURNAL_SCOPE");
            spawned=bool(j,"spawn_attempted");launchAttempted=bool(j,"launch_attempted");modelReservationAttempted=bool(j,"model_reservation_attempted");
            modelBeginReturned=bool(j,"model_begin_returned");modelRequestAttempted=bool(j,"model_request_attempted");
            need((!modelBeginReturned||modelReservationAttempted)&&(!modelRequestAttempted||modelBeginReturned),"CONTACTS_MODEL_JOURNAL_MODEL_ORDER");
            need(!spawned||modelBeginReturned,"CONTACTS_MODEL_SPAWN_REQUIRES_BOUND_MODEL");
            need(!launchAttempted||spawned&&display>1,"CONTACTS_MODEL_JOURNAL_LAUNCH_ORDER");
            need(ProfileIdentity.hash(text(j,"retained_nonce_sha256")),"CONTACTS_MODEL_JOURNAL_NONCE");
            Object response=j.get("last_response");need(response==JSONObject.NULL||response instanceof JSONObject,"CONTACTS_MODEL_JOURNAL_RESPONSE");
            ContactsReadOnlyPlan plan=null;
            if(response instanceof JSONObject){JSONObject r=(JSONObject)response;
                need(number(r,"version")==BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION&&generation.equals(text(r,"generation"))
                        &&target.wire().equals(text(r,"profile_target_wire"))&&scope.sha256.equals(text(r,"display_scope_sha256"))
                        &&(display==-1||number(r,"display_id")==display),"CONTACTS_MODEL_JOURNAL_RESPONSE_DOMAIN");
                if(r.has("readonly_launch_plan"))plan=ContactsReadOnlyPlan.fromEvidence(r.getJSONObject("readonly_launch_plan"),target);
            }
            need(!launchAttempted||plan!=null,"CONTACTS_MODEL_PLAN_MUST_PRECEDE_LAUNCH");
            need(!modelRequestAttempted||launchAttempted,"CONTACTS_MODEL_REQUEST_REQUIRES_LAUNCH_RECORD");
            contactsPlan=plan;
            Object model=j.get("model_cleanup");need(model==JSONObject.NULL||model instanceof JSONObject,"CONTACTS_MODEL_JOURNAL_MODEL");
            if(model instanceof JSONObject){
                JSONObject cleanup=(JSONObject)model;requireModelCleanup(cleanup,task);
                if(bool(cleanup,"cleanup_known")&&!bool(cleanup,"process_started")&&!cleanup.isNull("generation"))
                    need(modelReservationAttempted&&modelBeginReturned,"CONTACTS_MODEL_CLEANUP_RESERVED_NO_CHILD");
            }
            original=bytes.clone();journalSha256=ProfileIdentity.sha(bytes);
        }
        public byte[] bytes(){return original.clone();}
        public JSONObject json()throws Exception{return ExplicitReadOnlyContract.object(original);}
        public void requireExpired(int currentBoot,long now)throws Exception{
            need(currentBoot>=boot&&now>=0,"CONTACTS_MODEL_RECOVERY_BOOT_CLOCK");need(currentBoot!=boot||now>expires+2000,"CONTACTS_MODEL_RECOVERY_NOT_EXPIRED");
        }
    }
    public static void requireModelCleanup(JSONObject v,String task)throws Exception{
        ExplicitReadOnlyContract.keys(v,"cleanup_known","process_started","process_exit_observed","exit_code","generation","task_id","receipt_valid","receipt_sha256");
        need(task.equals(text(v,"task_id")),"CONTACTS_MODEL_CLEANUP_TASK");
        boolean known=bool(v,"cleanup_known"),started=bool(v,"process_started"),exited=bool(v,"process_exit_observed"),valid=bool(v,"receipt_valid");
        if(started){need(v.opt("generation") instanceof String&&text(v,"generation").matches("[0-9a-f]{32}"),"CONTACTS_MODEL_CLEANUP_GENERATION");
            if(known)need(exited&&(v.opt("exit_code") instanceof Integer||v.opt("exit_code") instanceof Long),"CONTACTS_MODEL_CLEANUP_STARTED");
            if(valid)need(v.opt("receipt_sha256") instanceof String&&ProfileIdentity.hash(text(v,"receipt_sha256")),"CONTACTS_MODEL_CLEANUP_RECEIPT");
        }else if(known){
            need(!exited&&valid&&v.isNull("exit_code"),"CONTACTS_MODEL_CLEANUP_EMPTY");
            boolean empty=v.isNull("generation")&&v.isNull("receipt_sha256");
            boolean reserved=v.opt("generation") instanceof String&&text(v,"generation").matches("[0-9a-f]{32}")
                    &&v.opt("receipt_sha256") instanceof String&&ProfileIdentity.hash(text(v,"receipt_sha256"));
            need(empty||reserved,"CONTACTS_MODEL_CLEANUP_NO_CHILD_IDENTITY");
        }
    }
    public static JSONObject requireRecovery(JSONObject proof,Lease lease,String request,int boot,long started,long now)throws Exception{
        need(proof!=null&&lease!=null&&ProfileIdentity.uuid(request)&&started>=0&&now>=started,"EXPLICIT_RECOVERY_PROOF_ARGUMENTS");
        need(!lease.launchAttempted||lease.contactsPlan!=null,"CONTACTS_MODEL_ORIGINAL_PLAN_UNAVAILABLE");
        ExplicitReadOnlyContract.keys(proof,"schema","request_id","task_id","generation","owner_uid","journal_sha256","target_sha256","scope_sha256",
                "current_boot_count","request_started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","before","after",
                "current_controller","current_absence_verified","physical_device_identity_unchanged","historical_cleanup_rewritten",
                "automatic_resume","grants_action_authority","cleanup_known","original_owner_sha256","runtime_generation","runtime_config_sha256","model_workers_currently_absent","resource_domain","logical_member_absence_proven");
        need(RECOVERY_SCHEMA.equals(text(proof,"schema"))&&request.equals(text(proof,"request_id"))
                &&lease.task.equals(text(proof,"task_id"))&&lease.generation.equals(text(proof,"generation"))
                &&number(proof,"owner_uid")==lease.ownerUid&&lease.journalSha256.equals(text(proof,"journal_sha256"))
                &&lease.target.sha256.equals(text(proof,"target_sha256"))&&lease.scope.sha256.equals(text(proof,"scope_sha256")),
                "EXPLICIT_RECOVERY_PROOF_DOMAIN");
        need((lease.contactsPlan==null?"prelaunch_original_scope":"declared_contacts_pair").equals(text(proof,"resource_domain"))
                &&Boolean.valueOf(lease.contactsPlan!=null).equals(proof.get("logical_member_absence_proven")),
                "CONTACTS_MODEL_RECOVERY_DECLARED_DOMAIN");
        need(lease.scope.ownerSha256.equals(text(proof,"original_owner_sha256"))
                &&lease.runtimeGeneration.equals(text(proof,"runtime_generation"))
                &&lease.runtimeConfigSha.equals(text(proof,"runtime_config_sha256"))
                &&Boolean.TRUE.equals(proof.get("model_workers_currently_absent")),"CONTACTS_MODEL_RECOVERY_ORIGINAL_RUNTIME");
        long finish=number(proof,"finished_elapsed_ms"),deadline=Math.addExact(started,LIMIT_MS);
        need(number(proof,"current_boot_count")==boot&&number(proof,"request_started_elapsed_ms")==started
                &&number(proof,"deadline_elapsed_ms")==deadline&&finish>=started&&finish<=now&&finish<deadline,
                "EXPLICIT_RECOVERY_PROOF_CLOCK");
        lease.requireExpired(boot,started);
        for(String key:Arrays.asList("current_absence_verified","physical_device_identity_unchanged","cleanup_known"))
            need(Boolean.TRUE.equals(proof.get(key)),"EXPLICIT_RECOVERY_PROOF_FLAGS");
        for(String key:Arrays.asList("historical_cleanup_rewritten","automatic_resume","grants_action_authority"))
            need(Boolean.FALSE.equals(proof.get(key)),"EXPLICIT_RECOVERY_PROOF_AUTHORITY");
        PublicProfileAbsenceRecovery.requireController(proof.getJSONObject("current_controller"),lease.ownerUid);
        JSONObject first=proof.getJSONObject("before"),last=proof.getJSONObject("after");
        PublicProfileRecentHistory.HistoryContext a=sample(first,lease,started,finish),b=sample(last,lease,started,finish);
        need(number(first,"finished_elapsed_ms")<=number(last,"started_elapsed_ms"),"EXPLICIT_RECOVERY_SAMPLE_ORDER");
        JSONObject fp=first.getJSONObject("processes"),lp=last.getJSONObject("processes");
        need(number(fp,"finished_elapsed_ms")<=number(lp,"started_elapsed_ms")&&number(fp,"self_pid")==number(lp,"self_pid")
                &&number(fp,"self_start_ticks")==number(lp,"self_start_ticks"),"EXPLICIT_RECOVERY_PROCESS_BRACKET");
        need(first.getJSONObject("physical").toString().equals(last.getJSONObject("physical").toString()),"EXPLICIT_RECOVERY_PHYSICAL_CHANGED");
        PublicProfileRecentHistory.requireSameRecoveryEvidence(first.getJSONObject("recents"),last.getJSONObject("recents"),
                lease.target,(finish-started)/1000+2,a,b);
        return new JSONObject(proof.toString());
    }
    private static PublicProfileRecentHistory.HistoryContext sample(JSONObject sample,Lease lease,long started,long finish)throws Exception{
        if(lease.contactsPlan==null)ExplicitReadOnlyContract.keys(sample,"started_elapsed_ms","finished_elapsed_ms","processes","displays","physical","live","recents","model_workers_absent","model_task_id");
        else ExplicitReadOnlyContract.keys(sample,"started_elapsed_ms","finished_elapsed_ms","processes","displays","physical","live","recents","declared_members_absence","model_workers_absent","model_task_id");
        need(Boolean.TRUE.equals(sample.get("model_workers_absent"))&&lease.task.equals(text(sample,"model_task_id")),
                "CONTACTS_MODEL_CURRENT_WORKER_ABSENCE_REQUIRED");
        long begin=number(sample,"started_elapsed_ms"),end=number(sample,"finished_elapsed_ms");
        need(begin>=started&&end>=begin&&end<=finish,"EXPLICIT_RECOVERY_SAMPLE_CLOCK");
        JSONObject p=sample.getJSONObject("processes");ProfilePrelaunchRecovery.processEvidenceKeys(p,false);
        need(Boolean.TRUE.equals(p.get("complete"))&&Boolean.TRUE.equals(p.get("old_creator_absent"))
                &&number(p,"started_elapsed_ms")>=begin&&number(p,"finished_elapsed_ms")>=number(p,"started_elapsed_ms")
                &&number(p,"finished_elapsed_ms")<=end&&number(p,"self_pid")>0&&number(p,"self_start_ticks")>0
                &&number(p,"process_count")>0&&number(p,"process_count")<=65536&&number(p,"inspected_count")>0
                &&number(p,"inspected_count")<=number(p,"process_count")&&ProfileIdentity.hash(text(p,"inventory_sha256")),
                "EXPLICIT_RECOVERY_PROCESS_INCOMPLETE");
        JSONObject d=sample.getJSONObject("displays");ExplicitReadOnlyContract.keys(d,"complete","include_disabled","count","exact_name_absent","recorded_id_absent","snapshot_sha256");
        need(Boolean.TRUE.equals(d.get("complete"))&&Boolean.TRUE.equals(d.get("include_disabled"))&&number(d,"count")>=2&&number(d,"count")<=256
                &&Boolean.TRUE.equals(d.get("exact_name_absent"))&&Boolean.TRUE.equals(d.get("recorded_id_absent"))
                &&ProfileIdentity.hash(text(d,"snapshot_sha256")),"EXPLICIT_RECOVERY_DISPLAY_INCOMPLETE");
        JSONObject physical=sample.getJSONObject("physical");ExplicitReadOnlyContract.keys(physical,"0","1");
        need(ProfileIdentity.hash(text(physical,"0"))&&ProfileIdentity.hash(text(physical,"1")),"EXPLICIT_RECOVERY_PHYSICAL_INCOMPLETE");
        JSONObject live=sample.getJSONObject("live");ExplicitReadOnlyContract.keys(live,"complete","root_count","leaf_count","snapshot_sha256","target_user_id",
                "target_task_ids","all_task_ids","recorded_display_empty");
        need(Boolean.TRUE.equals(live.get("recorded_display_empty")),"EXPLICIT_RECOVERY_LIVE_DISPLAY_PRESENT");
        PublicProfileRecentHistory.HistoryContext context=PublicProfileRecentHistory.recordedContext(sample,lease.target);
        need(context!=null,"EXPLICIT_RECOVERY_LIVE_MEMBERSHIP_MISSING");
        JSONObject recents=sample.getJSONObject("recents");
        String raw=PublicProfileRecentHistory.verifiedRawText(recents,lease.target,context);
        if(lease.contactsPlan!=null)ContactsReadOnlyAbsence.require(sample.getJSONObject("declared_members_absence"),lease.contactsPlan,live,raw);
        need(Boolean.TRUE.equals(recents.get("target_absent")),"EXPLICIT_RECOVERY_TARGET_HISTORY_PRESENT");
        return context;
    }

    private static String text(JSONObject j,String k)throws Exception{return ExplicitReadOnlyContract.string(j,k);}
    private static int integer(JSONObject j,String k)throws Exception{return ExplicitReadOnlyContract.integer(j,k);}
    private static long number(JSONObject j,String k)throws Exception{return ExplicitReadOnlyContract.number(j,k);}
    private static boolean bool(JSONObject j,String k)throws Exception{need(j.opt(k) instanceof Boolean,"CONTACTS_MODEL_BOOLEAN_"+k);return j.getBoolean(k);}
    private static void need(boolean ok,String reason)throws java.io.IOException{if(!ok)throw new java.io.IOException(reason);}
}
