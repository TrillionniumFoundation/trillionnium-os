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

/** Separate general selected-App domain. Neither old tasks nor phase1 read-only journals are parsed here. */
public final class GeneralAppContract {
    public static final String JOURNAL="general-app.active.v1.json";
    public static final String SCHEMA="hepta.general-app-session.v1";
    public static final String BUDGET_SCHEMA="hepta.general-app-session.v2";
    public static final String RECOVERY_SCHEMA="hepta.general-app-current-absence.v2";
    public static final int MAX_JOURNAL=196608,MAX_RECOVERY_OUTPUT=8388608;
    public static final long TTL_MS=300000,LIMIT_MS=12000;
    private GeneralAppContract(){}
    public static final class Lease {
        public final String task,generation,journalSha256,state,authorizationSha256;
        public final GeneralAppTaskIntent intent;
        public final int ownerUid,boot,display;
        public final long created,expires;
        public final GeneralAppTarget choice;
        public final ProfileInstallation target;
        public final PublicOwnGroupPolicy.Scope scope;
        public final boolean spawned,launchAttempted;
        private final byte[] original;
        public Lease(byte[] bytes,int expectedOwner)throws Exception{
            need(bytes!=null&&bytes.length>0&&bytes.length<=MAX_JOURNAL,"GENERAL_JOURNAL_BOUND");
            JSONObject j=object(bytes);
            boolean selectedBudget=BUDGET_SCHEMA.equals(string(j,"schema"));
            String[] fields=new String[]{"schema","capability","task_id","generation","owner_uid","boot_count",
                    "created_elapsed_ms","expires_elapsed_ms","choice_wire","target_wire","target_sha256","scope_wire","scope_sha256",
                    "state","spawn_attempted","launch_attempted","display_id","last_response","retained_nonce_sha256",
                    "owner_instruction","owner_sha256","intent_sha256","authorization_sha256","model_begin_attempted","model_cleanup"};
            if(selectedBudget){int n=fields.length;fields=Arrays.copyOf(fields,n+2);fields[n]="budget_id";fields[n+1]="budget_sha256";}
            keys(j,fields);
            need((SCHEMA.equals(string(j,"schema"))||selectedBudget)&&GeneralAppTaskIntent.CAPABILITY.equals(string(j,"capability")),"GENERAL_JOURNAL_DOMAIN");
            intent=selectedBudget?GeneralAppTaskIntent.parse(string(j,"owner_instruction"),GeneralAppBudget.parse(string(j,"budget_id"))):
                    GeneralAppTaskIntent.parse(string(j,"owner_instruction"));
            if(selectedBudget)need(intent.budget.sha256.equals(string(j,"budget_sha256")),"GENERAL_JOURNAL_BUDGET_HASH");
            authorizationSha256=string(j,"authorization_sha256");
            need(intent.ownerSha256.equals(string(j,"owner_sha256"))&&intent.sha256.equals(string(j,"intent_sha256"))
                    &&ProfileIdentity.hash(authorizationSha256)&&j.get("model_begin_attempted") instanceof Boolean
                    &&(j.get("model_cleanup")==JSONObject.NULL||j.get("model_cleanup") instanceof JSONObject),"GENERAL_APP_TASK_DOMAIN");
            ownerUid=integer(j,"owner_uid");boot=integer(j,"boot_count");display=integer(j,"display_id");
            need(ownerUid==expectedOwner&&ownerUid>=10000&&ownerUid<90000&&boot>=0&&(display==-1||display>1),"GENERAL_JOURNAL_OWNER_DISPLAY");
            task=string(j,"task_id");generation=string(j,"generation");state=string(j,"state");
            need(task.matches("[0-9a-f]{32}")&&ProfileIdentity.uuid(generation)
                    &&Arrays.asList("RESERVED","STARTING","ACTIVE","CLOSING","CLEANUP_UNKNOWN","RELEASED").contains(state),"GENERAL_JOURNAL_IDENTITY_STATE");
            created=number(j,"created_elapsed_ms");expires=number(j,"expires_elapsed_ms");
            need(created>=0&&expires>created&&expires-created==intent.budget.ttlMs,"GENERAL_JOURNAL_LIFETIME");
            choice=GeneralAppTarget.fromWire(string(j,"choice_wire"));target=choice.installation;
            need(target.wire().equals(string(j,"target_wire")),"GENERAL_JOURNAL_TARGET_DOMAIN");
            need(target.sha256.equals(string(j,"target_sha256")),"GENERAL_JOURNAL_TARGET_HASH");
            scope=PublicOwnGroupPolicy.Scope.fromWire(string(j,"scope_wire"));scope.requireConfig(ownerUid,generation,expires,target);
            need(scope.sha256.equals(string(j,"scope_sha256"))&&scope.taskId.equals(task)&&scope.bootCount==boot&&scope.createdElapsedMs==created
                    &&scope.ownerSha256.equals(intent.ownerSha256),"GENERAL_JOURNAL_SCOPE");
            need(j.get("spawn_attempted") instanceof Boolean&&j.get("launch_attempted") instanceof Boolean,"GENERAL_JOURNAL_BOOLEAN");
            spawned=j.getBoolean("spawn_attempted");launchAttempted=j.getBoolean("launch_attempted");
            need(!launchAttempted||spawned&&display>1,"GENERAL_JOURNAL_LAUNCH_ORDER");
            need(ProfileIdentity.hash(string(j,"retained_nonce_sha256")),"GENERAL_JOURNAL_NONCE_COMMITMENT");
            Object response=j.get("last_response");need(response==JSONObject.NULL||response instanceof JSONObject,"GENERAL_JOURNAL_RESPONSE");
            if(response instanceof JSONObject){JSONObject r=(JSONObject)response;
                need(number(r,"version")==choice.protocolVersion()&&generation.equals(string(r,"generation"))
                        &&target.wire().equals(string(r,"profile_target_wire"))&&scope.sha256.equals(string(r,"display_scope_sha256"))
                        &&(display==-1||number(r,"display_id")==display),"GENERAL_JOURNAL_RESPONSE_DOMAIN");
            }
            original=bytes.clone();journalSha256=ProfileIdentity.sha(original);
        }
        public byte[] bytes(){return original.clone();}
        public JSONObject json()throws Exception{return object(original);}
        public void requireExpired(int currentBoot,long now)throws Exception{
            need(currentBoot>=0&&currentBoot>=boot&&now>=0,"GENERAL_RECOVERY_BOOT_CLOCK");
            need(currentBoot!=boot||now>expires+2000,"GENERAL_RECOVERY_NOT_EXPIRED");
        }
    }
    /** The authenticated root producer and the app both validate this new proof.
     * It reports current absence only; a historical failed close is never changed. */
    public static JSONObject requireRecovery(JSONObject proof,Lease lease,String request,int boot,long started,long now)throws Exception{
        return requireRecoveryProof(proof,lease,null,request,boot,started,now);
    }
    static JSONObject requireCompletedRecovery(JSONObject proof,Lease lease,GeneralAppCompletedRecovery.Origin origin,
            String request,int boot,long started,long now)throws Exception{
        need(origin!=null,"GENERAL_COMPLETED_ORIGIN_REQUIRED");
        return requireRecoveryProof(proof,lease,origin,request,boot,started,now);
    }
    static JSONObject requireRetiredOwnerRecovery(JSONObject proof,Lease lease,GeneralAppRetiredOwnerRecovery.Origin origin,
            String request,int boot,long started,long now)throws Exception{
        need(origin!=null,"GENERAL_RETIRED_OWNER_ORIGIN_REQUIRED");
        return requireRecoveryProof(proof,lease,null,origin,request,boot,started,now);
    }
    private static JSONObject requireRecoveryProof(JSONObject proof,Lease lease,GeneralAppCompletedRecovery.Origin origin,
            String request,int boot,long started,long now)throws Exception{
        return requireRecoveryProof(proof,lease,origin,null,request,boot,started,now);
    }
    private static JSONObject requireRecoveryProof(JSONObject proof,Lease lease,GeneralAppCompletedRecovery.Origin origin,
            GeneralAppRetiredOwnerRecovery.Origin retired,String request,int boot,long started,long now)throws Exception{
        need(origin==null||retired==null,"GENERAL_RECOVERY_ORIGIN_DOMAIN");
        final String originKey=retired==null?"completed_origin_sha256":"retired_owner_origin_sha256";
        need(proof!=null&&lease!=null&&ProfileIdentity.uuid(request)&&started>=0&&now>=started,"GENERAL_RECOVERY_PROOF_ARGUMENTS");
        if(origin!=null||retired!=null)keys(proof,"schema","request_id","task_id","generation","owner_uid","journal_sha256","target_sha256","scope_sha256",
                "current_boot_count","request_started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","before","after",
                "current_controller","current_absence_verified","physical_device_identity_unchanged","historical_cleanup_rewritten",
                "automatic_resume","grants_action_authority","cleanup_known","physical_presentation_deltas",originKey);
        else keys(proof,"schema","request_id","task_id","generation","owner_uid","journal_sha256","target_sha256","scope_sha256",
                "current_boot_count","request_started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","before","after",
                "current_controller","current_absence_verified","physical_device_identity_unchanged","historical_cleanup_rewritten",
                "automatic_resume","grants_action_authority","cleanup_known","physical_presentation_deltas");
        need((retired!=null?GeneralAppRetiredOwnerRecovery.RECOVERY_SCHEMA:origin==null?RECOVERY_SCHEMA:GeneralAppCompletedRecovery.RECOVERY_SCHEMA).equals(string(proof,"schema"))&&request.equals(string(proof,"request_id"))
                &&lease.task.equals(string(proof,"task_id"))&&lease.generation.equals(string(proof,"generation"))
                &&number(proof,"owner_uid")==lease.ownerUid&&lease.journalSha256.equals(string(proof,"journal_sha256"))
                &&lease.target.sha256.equals(string(proof,"target_sha256"))&&lease.scope.sha256.equals(string(proof,"scope_sha256")),
                "GENERAL_RECOVERY_PROOF_DOMAIN");
        long finish=number(proof,"finished_elapsed_ms"),deadline=Math.addExact(started,LIMIT_MS);
        need(number(proof,"current_boot_count")==boot&&number(proof,"request_started_elapsed_ms")==started
                &&number(proof,"deadline_elapsed_ms")==deadline&&finish>=started&&finish<=now&&finish<deadline,
                "GENERAL_RECOVERY_PROOF_CLOCK");
        if(retired!=null){retired.requireLease(lease,boot,started);
            need(now<deadline&&retired.sha256.equals(string(proof,"retired_owner_origin_sha256")),"GENERAL_RETIRED_OWNER_PROOF_ORIGIN");}
        else if(origin==null)lease.requireExpired(boot,started);
        else{origin.requireLease(lease,boot,started);need(now<deadline&&origin.sha256.equals(string(proof,"completed_origin_sha256")),"GENERAL_COMPLETED_PROOF_ORIGIN");}
        for(String key:Arrays.asList("current_absence_verified","physical_device_identity_unchanged","cleanup_known"))
            need(Boolean.TRUE.equals(proof.get(key)),"GENERAL_RECOVERY_PROOF_FLAGS");
        for(String key:Arrays.asList("historical_cleanup_rewritten","automatic_resume","grants_action_authority"))
            need(Boolean.FALSE.equals(proof.get(key)),"GENERAL_RECOVERY_PROOF_AUTHORITY");
        PublicProfileAbsenceRecovery.requireController(proof.getJSONObject("current_controller"),lease.ownerUid);
        JSONObject first=proof.getJSONObject("before"),last=proof.getJSONObject("after");
        PublicProfileRecentHistory.HistoryContext a=sample(first,lease,started,finish),b=sample(last,lease,started,finish);
        need(number(first,"finished_elapsed_ms")<=number(last,"started_elapsed_ms"),"GENERAL_RECOVERY_SAMPLE_ORDER");
        JSONObject fp=first.getJSONObject("processes"),lp=last.getJSONObject("processes");
        need(number(fp,"finished_elapsed_ms")<=number(lp,"started_elapsed_ms")&&number(fp,"self_pid")==number(lp,"self_pid")
                &&number(fp,"self_start_ticks")==number(lp,"self_start_ticks"),"GENERAL_RECOVERY_PROCESS_BRACKET");
        need(first.getJSONObject("physical").toString().equals(last.getJSONObject("physical").toString()),"GENERAL_RECOVERY_PHYSICAL_CHANGED");
        GeneralAppPhysicalObservation.requireBetween(proof.getJSONObject("physical_presentation_deltas"),
                first.getJSONObject("physical_observation"),last.getJSONObject("physical_observation"));
        PublicProfileRecentHistory.requireSameRecoveryEvidence(first.getJSONObject("recents"),last.getJSONObject("recents"),
                lease.target,(finish-started)/1000+2,a,b);
        return new JSONObject(proof.toString());
    }
    private static PublicProfileRecentHistory.HistoryContext sample(JSONObject sample,Lease lease,long started,long finish)throws Exception{
        keys(sample,"started_elapsed_ms","finished_elapsed_ms","processes","displays","physical","physical_observation","live","recents","model_workers_absent","model_task_id");
        need(Boolean.TRUE.equals(sample.get("model_workers_absent"))&&lease.task.equals(string(sample,"model_task_id")),"GENERAL_APP_MODEL_ABSENCE_MISSING");
        long begin=number(sample,"started_elapsed_ms"),end=number(sample,"finished_elapsed_ms");
        need(begin>=started&&end>=begin&&end<=finish,"GENERAL_RECOVERY_SAMPLE_CLOCK");
        JSONObject p=sample.getJSONObject("processes");ProfilePrelaunchRecovery.processEvidenceKeys(p,false);
        need(Boolean.TRUE.equals(p.get("complete"))&&Boolean.TRUE.equals(p.get("old_creator_absent"))
                &&number(p,"started_elapsed_ms")>=begin&&number(p,"finished_elapsed_ms")>=number(p,"started_elapsed_ms")
                &&number(p,"finished_elapsed_ms")<=end&&number(p,"self_pid")>0&&number(p,"self_start_ticks")>0
                &&number(p,"process_count")>0&&number(p,"process_count")<=65536&&number(p,"inspected_count")>0
                &&number(p,"inspected_count")<=number(p,"process_count")&&ProfileIdentity.hash(string(p,"inventory_sha256")),
                "GENERAL_RECOVERY_PROCESS_INCOMPLETE");
        JSONObject d=sample.getJSONObject("displays");keys(d,"complete","include_disabled","count","exact_name_absent","recorded_id_absent","snapshot_sha256");
        need(Boolean.TRUE.equals(d.get("complete"))&&Boolean.TRUE.equals(d.get("include_disabled"))&&number(d,"count")>=2&&number(d,"count")<=256
                &&Boolean.TRUE.equals(d.get("exact_name_absent"))&&Boolean.TRUE.equals(d.get("recorded_id_absent"))
                &&ProfileIdentity.hash(string(d,"snapshot_sha256")),"GENERAL_RECOVERY_DISPLAY_INCOMPLETE");
        JSONObject physical=sample.getJSONObject("physical");keys(physical,"0","1");
        need(ProfileIdentity.hash(string(physical,"0"))&&ProfileIdentity.hash(string(physical,"1")),"GENERAL_RECOVERY_PHYSICAL_INCOMPLETE");
        GeneralAppPhysicalObservation.requireEvidence(sample.getJSONObject("physical_observation"),physical);
        JSONObject live=sample.getJSONObject("live");keys(live,"complete","root_count","leaf_count","snapshot_sha256","target_user_id",
                "target_task_ids","all_task_ids","recorded_display_empty");
        need(Boolean.TRUE.equals(live.get("recorded_display_empty")),"GENERAL_RECOVERY_LIVE_DISPLAY_PRESENT");
        PublicProfileRecentHistory.HistoryContext context=PublicProfileRecentHistory.recordedContext(sample,lease.target);
        need(context!=null,"GENERAL_RECOVERY_LIVE_MEMBERSHIP_MISSING");
        JSONObject recents=sample.getJSONObject("recents");
        PublicProfileRecentHistory.verifiedRawText(recents,lease.target,context);
        need(Boolean.TRUE.equals(recents.get("target_absent")),"GENERAL_RECOVERY_TARGET_HISTORY_PRESENT");
        return context;
    }
    public static String sha(byte[] bytes){return ProfileIdentity.sha(bytes);}
    public static JSONObject object(byte[] bytes)throws Exception{
        String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        JSONTokener t=new JSONTokener(text);Object o=t.nextValue();need(o instanceof JSONObject&&t.nextClean()==0,"GENERAL_JSON_OBJECT");return (JSONObject)o;
    }
    public static void keys(JSONObject j,String... names)throws Exception{
        Set<String> expected=new HashSet<String>(Arrays.asList(names)),actual=new HashSet<String>();Iterator<String> i=j.keys();while(i.hasNext())actual.add(i.next());
        need(actual.equals(expected),"GENERAL_JSON_FIELDS");
    }
    public static long number(JSONObject j,String key)throws Exception{Object v=j.get(key);need(v instanceof Integer||v instanceof Long,"GENERAL_JSON_NUMBER");return ((Number)v).longValue();}
    public static int integer(JSONObject j,String key)throws Exception{long n=number(j,key);need(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE,"GENERAL_JSON_INTEGER");return (int)n;}
    public static String string(JSONObject j,String key)throws Exception{Object v=j.get(key);need(v instanceof String,"GENERAL_JSON_STRING");return (String)v;}
    public static void need(boolean b,String code)throws java.io.IOException{if(!b)throw new java.io.IOException(code);}
}
