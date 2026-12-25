package org.trillionnium.hepta.background;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import org.json.JSONObject;
import org.json.JSONTokener;

/** New ordinary read-only session domain. No legacy journal or claim is parsed here. */
public final class ExplicitReadOnlyContract {
    public static final String JOURNAL="explicit-readonly.active.v2.json";
    public static final String SCHEMA="hepta.explicit-readonly-session.v2";
    public static final String RECOVERY_SCHEMA="hepta.explicit-readonly-current-absence.v2";
    public static final String SELECTED_RECOVERY_SCHEMA="hepta.explicit-readonly-selected-unassigned-absence.v1";
    public static final int MAX_JOURNAL=196608,MAX_RECOVERY_OUTPUT=8388608;
    public static final long TTL_MS=90000,LIMIT_MS=12000;
    private ExplicitReadOnlyContract(){}
    public static final class Lease {
        public final String task,generation,journalSha256,state;
        public final int ownerUid,boot,display;
        public final long created,expires;
        public final ExplicitProfileChoice choice;
        public final ExplicitProfileTarget target;
        public final PublicOwnGroupPolicy.Scope scope;
        public final ContactsReadOnlyPlan contactsPlan;
        public final boolean spawned,launchAttempted;
        private final byte[] original;
        public Lease(byte[] bytes,int expectedOwner)throws Exception{
            need(bytes!=null&&bytes.length>0&&bytes.length<=MAX_JOURNAL,"EXPLICIT_JOURNAL_BOUND");
            JSONObject j=object(bytes);keys(j,"schema","capability","task_id","generation","owner_uid","boot_count",
                    "created_elapsed_ms","expires_elapsed_ms","choice_wire","target_wire","target_sha256","scope_wire","scope_sha256",
                    "state","spawn_attempted","launch_attempted","display_id","last_response","retained_nonce_sha256");
            need(SCHEMA.equals(string(j,"schema"))&&ExplicitProfileTarget.CAPABILITY.equals(string(j,"capability")),"EXPLICIT_JOURNAL_DOMAIN");
            ownerUid=integer(j,"owner_uid");boot=integer(j,"boot_count");display=integer(j,"display_id");
            need(ownerUid==expectedOwner&&ownerUid>=10000&&ownerUid<90000&&boot>=0&&(display==-1||display>1),"EXPLICIT_JOURNAL_OWNER_DISPLAY");
            task=string(j,"task_id");generation=string(j,"generation");state=string(j,"state");
            need(task.matches("[0-9a-f]{32}")&&ProfileIdentity.uuid(generation)
                    &&Arrays.asList("RESERVED","STARTING","ACTIVE","CLOSING","CLEANUP_UNKNOWN","RELEASED").contains(state),"EXPLICIT_JOURNAL_IDENTITY_STATE");
            created=number(j,"created_elapsed_ms");expires=number(j,"expires_elapsed_ms");
            need(created>=0&&expires>created&&expires-created==TTL_MS,"EXPLICIT_JOURNAL_LIFETIME");
            choice=ExplicitProfileChoice.fromWire(string(j,"choice_wire"));target=ExplicitProfileTarget.fromWire(string(j,"target_wire"));choice.requireTarget(target);
            need(target.sha256.equals(string(j,"target_sha256")),"EXPLICIT_JOURNAL_TARGET_HASH");
            scope=PublicOwnGroupPolicy.Scope.fromWire(string(j,"scope_wire"));scope.requireConfig(ownerUid,generation,expires,target);
            need(scope.sha256.equals(string(j,"scope_sha256"))&&scope.taskId.equals(task)&&scope.bootCount==boot&&scope.createdElapsedMs==created
                    &&scope.ownerSha256.equals(ownerSha(choice)),"EXPLICIT_JOURNAL_SCOPE");
            need(j.get("spawn_attempted") instanceof Boolean&&j.get("launch_attempted") instanceof Boolean,"EXPLICIT_JOURNAL_BOOLEAN");
            spawned=j.getBoolean("spawn_attempted");launchAttempted=j.getBoolean("launch_attempted");
            need(!launchAttempted||spawned&&display>1,"EXPLICIT_JOURNAL_LAUNCH_ORDER");
            need(ProfileIdentity.hash(string(j,"retained_nonce_sha256")),"EXPLICIT_JOURNAL_NONCE_COMMITMENT");
            Object response=j.get("last_response");need(response==JSONObject.NULL||response instanceof JSONObject,"EXPLICIT_JOURNAL_RESPONSE");
            ContactsReadOnlyPlan declared=null;
            if(response instanceof JSONObject){JSONObject r=(JSONObject)response;
                need(number(r,"version")==BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION&&generation.equals(string(r,"generation"))
                        &&target.wire().equals(string(r,"profile_target_wire"))&&scope.sha256.equals(string(r,"display_scope_sha256"))
                        &&(display==-1||number(r,"display_id")==display),"EXPLICIT_JOURNAL_RESPONSE_DOMAIN");
                if(r.has("readonly_launch_plan"))declared=ContactsReadOnlyPlan.fromEvidence(r.getJSONObject("readonly_launch_plan"),target);
            }
            contactsPlan=declared;
            original=bytes.clone();journalSha256=ProfileIdentity.sha(original);
        }
        public byte[] bytes(){return original.clone();}
        public JSONObject json()throws Exception{return object(original);}
        public void requireExpired(int currentBoot,long now)throws Exception{
            need(currentBoot>=0&&currentBoot>=boot&&now>=0,"EXPLICIT_RECOVERY_BOOT_CLOCK");
            need(currentBoot!=boot||now>expires+2000,"EXPLICIT_RECOVERY_NOT_EXPIRED");
        }
    }
    public static String ownerSha(ExplicitProfileChoice choice){return ProfileIdentity.sha("hepta.explicit.readonly.home.v2\n"+choice.wire());}
    /** The authenticated root producer and the app both validate this new proof.
     * It reports current absence only; a historical failed close is never changed. */
    public static JSONObject requireRecovery(JSONObject proof,Lease lease,String request,int boot,long started,long now)throws Exception{
        need(proof!=null&&lease!=null&&ProfileIdentity.uuid(request)&&started>=0&&now>=started,"EXPLICIT_RECOVERY_PROOF_ARGUMENTS");
        SelectedUnassignedRecents.Original selected=SelectedUnassignedRecents.original(lease);
        if(selected!=null||SELECTED_RECOVERY_SCHEMA.equals(proof.optString("schema")))
            return requireSelectedRecovery(proof,lease,request,boot,started,now,selected);
        keys(proof,"schema","request_id","task_id","generation","owner_uid","journal_sha256","target_sha256","scope_sha256",
                "current_boot_count","request_started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","before","after",
                "current_controller","current_absence_verified","physical_device_identity_unchanged","historical_cleanup_rewritten",
                "automatic_resume","grants_action_authority","cleanup_known");
        need(RECOVERY_SCHEMA.equals(string(proof,"schema"))&&request.equals(string(proof,"request_id"))
                &&lease.task.equals(string(proof,"task_id"))&&lease.generation.equals(string(proof,"generation"))
                &&number(proof,"owner_uid")==lease.ownerUid&&lease.journalSha256.equals(string(proof,"journal_sha256"))
                &&lease.target.sha256.equals(string(proof,"target_sha256"))&&lease.scope.sha256.equals(string(proof,"scope_sha256")),
                "EXPLICIT_RECOVERY_PROOF_DOMAIN");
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
        if(lease.contactsPlan==null)keys(sample,"started_elapsed_ms","finished_elapsed_ms","processes","displays","physical","live","recents");
        else keys(sample,"started_elapsed_ms","finished_elapsed_ms","processes","displays","physical","live","recents","declared_members_absence");
        long begin=number(sample,"started_elapsed_ms"),end=number(sample,"finished_elapsed_ms");
        need(begin>=started&&end>=begin&&end<=finish,"EXPLICIT_RECOVERY_SAMPLE_CLOCK");
        JSONObject p=sample.getJSONObject("processes");ProfilePrelaunchRecovery.processEvidenceKeys(p,false);
        need(Boolean.TRUE.equals(p.get("complete"))&&Boolean.TRUE.equals(p.get("old_creator_absent"))
                &&number(p,"started_elapsed_ms")>=begin&&number(p,"finished_elapsed_ms")>=number(p,"started_elapsed_ms")
                &&number(p,"finished_elapsed_ms")<=end&&number(p,"self_pid")>0&&number(p,"self_start_ticks")>0
                &&number(p,"process_count")>0&&number(p,"process_count")<=65536&&number(p,"inspected_count")>0
                &&number(p,"inspected_count")<=number(p,"process_count")&&ProfileIdentity.hash(string(p,"inventory_sha256")),
                "EXPLICIT_RECOVERY_PROCESS_INCOMPLETE");
        JSONObject d=sample.getJSONObject("displays");keys(d,"complete","include_disabled","count","exact_name_absent","recorded_id_absent","snapshot_sha256");
        need(Boolean.TRUE.equals(d.get("complete"))&&Boolean.TRUE.equals(d.get("include_disabled"))&&number(d,"count")>=2&&number(d,"count")<=256
                &&Boolean.TRUE.equals(d.get("exact_name_absent"))&&Boolean.TRUE.equals(d.get("recorded_id_absent"))
                &&ProfileIdentity.hash(string(d,"snapshot_sha256")),"EXPLICIT_RECOVERY_DISPLAY_INCOMPLETE");
        JSONObject physical=sample.getJSONObject("physical");keys(physical,"0","1");
        need(ProfileIdentity.hash(string(physical,"0"))&&ProfileIdentity.hash(string(physical,"1")),"EXPLICIT_RECOVERY_PHYSICAL_INCOMPLETE");
        JSONObject live=sample.getJSONObject("live");keys(live,"complete","root_count","leaf_count","snapshot_sha256","target_user_id",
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
    private static JSONObject requireSelectedRecovery(JSONObject proof,Lease lease,String request,int boot,long started,long now,
            SelectedUnassignedRecents.Original selected)throws Exception{
        need(proof!=null&&lease!=null&&ProfileIdentity.uuid(request)&&started>=0&&now>=started,"EXPLICIT_RECOVERY_PROOF_ARGUMENTS");
        need(selected!=null,"UNASSIGNED_RECOVERY_ORIGINAL_REQUIRED");
        selected.requireClock(lease,boot,started);
        keys(proof,"schema","request_id","task_id","generation","owner_uid","journal_sha256","target_sha256","scope_sha256",
                "current_boot_count","request_started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","before","after",
                "current_controller","current_owned_absence_verified","preserved_selected_history_verified","physical_device_identity_unchanged","historical_cleanup_rewritten",
                "automatic_resume","grants_action_authority","cleanup_known");
        need(SELECTED_RECOVERY_SCHEMA.equals(string(proof,"schema"))&&request.equals(string(proof,"request_id"))
                &&lease.task.equals(string(proof,"task_id"))&&lease.generation.equals(string(proof,"generation"))
                &&number(proof,"owner_uid")==lease.ownerUid&&lease.journalSha256.equals(string(proof,"journal_sha256"))
                &&lease.target.sha256.equals(string(proof,"target_sha256"))&&lease.scope.sha256.equals(string(proof,"scope_sha256")),
                "EXPLICIT_RECOVERY_PROOF_DOMAIN");
        long finish=number(proof,"finished_elapsed_ms"),deadline=Math.addExact(started,LIMIT_MS);
        need(number(proof,"current_boot_count")==boot&&number(proof,"request_started_elapsed_ms")==started
                &&number(proof,"deadline_elapsed_ms")==deadline&&finish>=started&&finish<=now&&finish<deadline,
                "EXPLICIT_RECOVERY_PROOF_CLOCK");
        lease.requireExpired(boot,started);
        for(String key:Arrays.asList("current_owned_absence_verified","preserved_selected_history_verified","physical_device_identity_unchanged","cleanup_known"))
            need(Boolean.TRUE.equals(proof.get(key)),"EXPLICIT_RECOVERY_PROOF_FLAGS");
        for(String key:Arrays.asList("historical_cleanup_rewritten","automatic_resume","grants_action_authority"))
            need(Boolean.FALSE.equals(proof.get(key)),"EXPLICIT_RECOVERY_PROOF_AUTHORITY");
        PublicProfileAbsenceRecovery.requireController(proof.getJSONObject("current_controller"),lease.ownerUid);
        JSONObject first=proof.getJSONObject("before"),last=proof.getJSONObject("after");
        PublicProfileRecentHistory.Snapshot a=selectedSample(first,lease,started,finish,deadline,selected),
                b=selectedSample(last,lease,started,finish,deadline,selected);
        need(number(first,"finished_elapsed_ms")<=number(last,"started_elapsed_ms"),"EXPLICIT_RECOVERY_SAMPLE_ORDER");
        JSONObject fp=first.getJSONObject("processes"),lp=last.getJSONObject("processes");
        need(number(fp,"finished_elapsed_ms")<=number(lp,"started_elapsed_ms")&&number(fp,"self_pid")==number(lp,"self_pid")
                &&number(fp,"self_start_ticks")==number(lp,"self_start_ticks"),"EXPLICIT_RECOVERY_PROCESS_BRACKET");
        need(first.getJSONObject("physical").toString().equals(last.getJSONObject("physical").toString()),"EXPLICIT_RECOVERY_PHYSICAL_CHANGED");
        PublicProfileRecentHistory.requireSameSelectedRecovery(a,b,(finish-started)/1000+2);
        return new JSONObject(proof.toString());
    }
    private static PublicProfileRecentHistory.Snapshot selectedSample(JSONObject sample,Lease lease,long started,long finish,
            long deadline,SelectedUnassignedRecents.Original selected)throws Exception{
        need(lease.contactsPlan==null,"UNASSIGNED_RECOVERY_CONTACTS_DOMAIN");
        keys(sample,"started_elapsed_ms","finished_elapsed_ms","processes","displays","physical","live","recents");
        long begin=number(sample,"started_elapsed_ms"),end=number(sample,"finished_elapsed_ms");
        need(begin>=started&&end>=begin&&end<=finish,"EXPLICIT_RECOVERY_SAMPLE_CLOCK");
        JSONObject p=sample.getJSONObject("processes");ProfilePrelaunchRecovery.processEvidenceKeys(p,false);
        need(Boolean.TRUE.equals(p.get("complete"))&&Boolean.TRUE.equals(p.get("old_creator_absent"))
                &&number(p,"started_elapsed_ms")>=begin&&number(p,"finished_elapsed_ms")>=number(p,"started_elapsed_ms")
                &&number(p,"finished_elapsed_ms")<=end&&number(p,"self_pid")>0&&number(p,"self_start_ticks")>0
                &&number(p,"process_count")>0&&number(p,"process_count")<=65536&&number(p,"inspected_count")>0
                &&number(p,"inspected_count")<=number(p,"process_count")&&ProfileIdentity.hash(string(p,"inventory_sha256")),
                "EXPLICIT_RECOVERY_PROCESS_INCOMPLETE");
        JSONObject d=sample.getJSONObject("displays");keys(d,"complete","include_disabled","count","exact_name_absent","recorded_id_absent","snapshot_sha256");
        need(Boolean.TRUE.equals(d.get("complete"))&&Boolean.TRUE.equals(d.get("include_disabled"))&&number(d,"count")>=2&&number(d,"count")<=256
                &&Boolean.TRUE.equals(d.get("exact_name_absent"))&&Boolean.TRUE.equals(d.get("recorded_id_absent"))
                &&ProfileIdentity.hash(string(d,"snapshot_sha256")),"EXPLICIT_RECOVERY_DISPLAY_INCOMPLETE");
        JSONObject physical=sample.getJSONObject("physical");keys(physical,"0","1");
        need(ProfileIdentity.hash(string(physical,"0"))&&ProfileIdentity.hash(string(physical,"1")),"EXPLICIT_RECOVERY_PHYSICAL_INCOMPLETE");
        JSONObject live=sample.getJSONObject("live");keys(live,"complete","root_count","leaf_count","snapshot_sha256","target_user_id",
                "target_task_ids","all_task_ids","recorded_display_empty");
        need(Boolean.TRUE.equals(live.get("recorded_display_empty")),"EXPLICIT_RECOVERY_LIVE_DISPLAY_PRESENT");
        PublicProfileRecentHistory.HistoryContext context=PublicProfileRecentHistory.recordedContext(sample,lease.target);
        need(context!=null,"EXPLICIT_RECOVERY_LIVE_MEMBERSHIP_MISSING");
        need(Boolean.FALSE.equals(sample.getJSONObject("recents").get("target_absent")),
                "UNASSIGNED_RECOVERY_MUST_NOT_CLAIM_TARGET_ABSENCE");
        return PublicProfileRecentHistory.replaySelectedRecovery(sample,lease.target,context,deadline,selected);
    }
    public static String sha(byte[] bytes){return ProfileIdentity.sha(bytes);}
    public static JSONObject object(byte[] bytes)throws Exception{
        String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        JSONTokener t=new JSONTokener(text);Object o=t.nextValue();need(o instanceof JSONObject&&t.nextClean()==0,"EXPLICIT_JSON_OBJECT");return (JSONObject)o;
    }
    public static void keys(JSONObject j,String... names)throws Exception{
        Set<String> expected=new HashSet<String>(Arrays.asList(names)),actual=new HashSet<String>();Iterator<String> i=j.keys();while(i.hasNext())actual.add(i.next());
        need(actual.equals(expected),"EXPLICIT_JSON_FIELDS");
    }
    public static long number(JSONObject j,String key)throws Exception{Object v=j.get(key);need(v instanceof Integer||v instanceof Long,"EXPLICIT_JSON_NUMBER");return ((Number)v).longValue();}
    public static int integer(JSONObject j,String key)throws Exception{long n=number(j,key);need(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE,"EXPLICIT_JSON_INTEGER");return (int)n;}
    public static String string(JSONObject j,String key)throws Exception{Object v=j.get(key);need(v instanceof String,"EXPLICIT_JSON_STRING");return (String)v;}
    public static void need(boolean b,String code)throws java.io.IOException{if(!b)throw new java.io.IOException(code);}
}
