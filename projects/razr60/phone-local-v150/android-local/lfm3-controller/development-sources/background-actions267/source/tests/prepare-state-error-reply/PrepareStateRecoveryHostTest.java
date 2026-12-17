package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Exact historical input bytes with explicitly synthetic host manifest inode,
 * current-controller and recovery-clock values. No current device proof exists
 * in these tests, and none is fabricated or accepted. */
public final class PrepareStateRecoveryHostTest {
    private static int cases,assertions;
    private static boolean productionResponseExecuted;
    private static Path productionResponsePath;
    private static final String NS="org.trillionnium.hepta.background.";
    private static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    private interface Checked{void run()throws Exception;}
    private static String reject(Checked c)throws Exception{
        try{c.run();}catch(Exception e){assertions++;return e.getClass().getName()+":"+e.getMessage();}
        throw new AssertionError("expected rejection");
    }
    private static JSONObject copy(JSONObject j){return new JSONObject(j.toString());}
    private static JSONObject object(byte[] b){return new JSONObject(new String(b,StandardCharsets.UTF_8));}
    private static byte[] bytes(JSONObject j){return j.toString().getBytes(StandardCharsets.UTF_8);}
    private static JSONObject descriptor(byte[] b,int uid,int inode)throws Exception{
        return new JSONObject().put("bytes",b.length).put("sha256",ProfileIdentity.sha(b)).put("device",1).put("inode",inode)
                .put("uid",uid).put("mode",0100600).put("nlink",1).put("mtime_seconds",1).put("mtime_nanos",0)
                .put("ctime_seconds",1).put("ctime_nanos",0);
    }
    private static final class Fixture {
        final Map<String,byte[]> originals=new LinkedHashMap<String,byte[]>();
        final JSONObject journal,result,first,terminal;
        final String task,generation,prefix;
        final int uid,display,boot;
        final long created,expires,started;
        final ProfileTarget target;
        Fixture(Path root)throws Exception{
            originals.put(PublicProfileBusinessAbsenceRecovery.JOURNAL,Files.readAllBytes(root.resolve("background-session.active.json")));
            originals.put(PublicProfileBusinessAbsenceRecovery.CONTROL,Files.readAllBytes(root.resolve("control-session.json")));
            journal=object(originals.get(PublicProfileBusinessAbsenceRecovery.JOURNAL));task=journal.getString("task_id");
            generation=journal.getString("generation");prefix="control-tasks/"+task+"/";
            for(String name:new String[]{"owner.json","scope-binding.json","background-binding.json","background-bootstrap.json",
                    "background-cleanup.json","result.json","background-broker-"+generation+".json","background-broker-"+generation+".bin"})
                originals.put(prefix+name,Files.readAllBytes(root.resolve(prefix+name)));
            result=object(originals.get(prefix+"result.json"));
            first=object(originals.get(prefix+"background-bootstrap.json")).getJSONObject("last_broker_response");
            terminal=object(originals.get(prefix+"background-broker-"+generation+".bin"));
            uid=journal.getInt("app_uid");display=journal.getInt("display_id");boot=journal.getInt("boot_count");
            created=journal.getLong("created_elapsed_ms");expires=journal.getLong("expires_elapsed_ms");started=expires+3000;
            target=ProfileTarget.fromWire(journal.getString("profile_target_wire"));
        }
        JSONObject manifest(Map<String,byte[]> files)throws Exception{
            JSONObject ds=new JSONObject();TreeSet<String> names=new TreeSet<String>();int inode=1;
            for(Map.Entry<String,byte[]> e:files.entrySet()){
                ds.put(e.getKey(),descriptor(e.getValue(),uid,inode++));
                if(e.getKey().startsWith(prefix))names.add(e.getKey().substring(prefix.length()));
            }
            // Deliberately a new installation identity. Historical producer bytes
            // stay exactly 153; the current-controller input is only a host fixture.
            JSONObject controller=new JSONObject().put("schema","hepta.recovery-controller-installation.v1")
                    .put("package","org.trillionnium.hepta.local").put("user_id",0).put("uid",uid)
                    .put("source_path","/data/app/synthetic-current154/base.apk").put("source_bytes",1)
                    .put("source_sha256",repeat('a',64)).put("version_code",154)
                    .put("signer_sha256",new JSONArray().put(repeat('b',64)));
            return new JSONObject().put("schema",PublicProfileBusinessAbsenceRecovery.REQUEST_SCHEMA)
                    .put("owner_uid",uid).put("request_id","11111111-1111-4111-8111-111111111111").put("task_id",task)
                    .put("started_elapsed_ms",started).put("boot_count",boot).put("current_controller",controller)
                    .put("origin_summary",PublicProfileBusinessAbsenceRecovery.CONTROL).put("files",ds).put("task_membership",new JSONArray(names));
        }
        PublicProfileBusinessAbsenceRecovery.Request request(Map<String,byte[]> files)throws Exception{
            return PublicProfileBusinessAbsenceRecovery.request(PublicProfileBusinessAbsenceRecovery.manifest(manifest(files)),files);
        }
        Object origin(JSONObject end,JSONObject reply,JSONObject originalResult)throws Exception{
            Class<?> cls=Class.forName(NS+"RetainedPrepareStatePhysicalFenceOrigin");
            java.lang.reflect.Method method=cls.getDeclaredMethod("bind",JSONObject.class,JSONObject.class,JSONObject.class,
                    boolean.class,ProfileTarget.class,String.class,int.class,long.class,long.class,long.class);
            method.setAccessible(true);
            try{return method.invoke(null,end,reply,originalResult,false,target,generation,display,created,expires,started);}
            catch(java.lang.reflect.InvocationTargetException e){throw (Exception)e.getCause();}
        }
        Map<String,byte[]> delivered(JSONObject reply)throws Exception{
            Map<String,byte[]> files=new LinkedHashMap<String,byte[]>(originals);
            JSONObject bootstrap=object(originals.get(prefix+"background-bootstrap.json"));
            JSONObject cleanup=object(originals.get(prefix+"background-cleanup.json"));
            bootstrap.put("state","CLEANUP_UNKNOWN").put("last_broker_response",copy(reply));
            cleanup.put("state","CLEANUP_UNKNOWN").put("last_broker_response",copy(reply));
            JSONObject produced=copy(result),failure=produced.getJSONObject("initial_failure");
            failure.put("observed_elapsed_ms",terminal.getJSONObject("profile_cleanup_diagnostics").getJSONObject("first_failure").getLong("observed_elapsed_ms")+1);
            JSONObject cause=failure.getJSONArray("causes").getJSONObject(0);
            cause.put("class","java.io.IOException").put("message","后台服务拒绝：FRAMEWORK_OPERATION_FAILED ")
                    .put("stack",new JSONArray(Arrays.asList(
                        "org.trillionnium.hepta.local.BackgroundSession.accept(BackgroundSession.java:1)",
                        "org.trillionnium.hepta.local.BackgroundSession.permissionRpc(BackgroundSession.java:1)",
                        "org.trillionnium.hepta.local.BackgroundSession.readPreparation(BackgroundSession.java:1)",
                        "org.trillionnium.hepta.local.ProfilePermissionUiSession$Work.state(ProfilePermissionUiSession.java:1)",
                        "org.trillionnium.hepta.local.ProfilePermissionUiSession$Work.readyOrPermission(ProfilePermissionUiSession.java:1)",
                        "org.trillionnium.hepta.local.ProfilePermissionUiSession$Work.run(ProfilePermissionUiSession.java:1)")));
            produced.put("background_cleanup",copy(cleanup));JSONObject session=copy(cleanup);session.remove("cleanup_known");session.remove("cleanup_error");
            produced.put("background_session",session);
            files.put(prefix+"background-bootstrap.json",bytes(bootstrap));files.put(prefix+"background-cleanup.json",bytes(cleanup));files.put(prefix+"result.json",bytes(produced));
            check(!hasSuccessfulPrepare(bootstrap)&&!hasSuccessfulPrepare(cleanup)&&!hasSuccessfulPrepare(produced),
                    "delivered path contains no fabricated or retained successful prepare response");
            return files;
        }
    }
    private static boolean hasSuccessfulPrepare(Object value){
        if(value instanceof JSONObject){JSONObject o=(JSONObject)value;
            if("prepare".equals(o.opt("operation"))&&Boolean.TRUE.equals(o.opt("ok")))return true;
            for(String k:o.keySet())if(hasSuccessfulPrepare(o.get(k)))return true;
        }else if(value instanceof JSONArray){for(Object v:(JSONArray)value)if(hasSuccessfulPrepare(v))return true;}
        return false;
    }
    /** The artifact must be serialized by the unmodified production response
     * method with explicitly synthetic in-memory evidence. It is never a
     * captured phone reply and no earlier successful response is reconstructed. */
    private static JSONObject deliveredResponse(Fixture f)throws Exception{
        check(productionResponsePath!=null,"production response artifact is mandatory for delivered contract");
        productionResponseExecuted=true;return object(Files.readAllBytes(productionResponsePath));
    }
    private static void deliveredCases(Fixture f,boolean candidate)throws Exception{
        JSONObject response=deliveredResponse(f);Map<String,byte[]> files=f.delivered(response);
        if(!candidate){String error=reject(()->f.request(files));
            check(error.contains("BUSINESS_LEAF_IDENTITY"),"baseline refuses permission-only retained owner even with complete failure reply");cases++;return;}
        PublicProfileBusinessAbsenceRecovery.Request r=f.request(files);JSONObject origin=r.recordedOwnedIdentity().getJSONObject("preparation_origin");
        check(!r.retainedPrepareStateReplyMissing&&r.retainedBeforeNativeSession&&r.retainedCurrentAbsenceRequired(),"delivered source is distinct and still requires current full absence");
        check(r.proofSchema().equals("hepta.public-profile-retained-prepare-state-physical-fence-reply-absence.v1"),"separate delivered proof schema");
        check(Boolean.TRUE.equals(origin.get("failure_reply_received"))&&origin.get("successful_prepare_request_id")==JSONObject.NULL,
                "never invent unavailable successful prepare identity");
        check(ProfileIdentity.sha(PublicProfileBusinessAbsenceRecovery.canonical(response)).equals(origin.get("failed_reply_sha256")),"exact complete failure response is bound");
        check(Boolean.FALSE.equals(origin.get("current_absence_verified"))&&Boolean.FALSE.equals(origin.get("serialized_identity_grants_mutation_authority")),"failure reply is not absence or mutation authority");cases++;
        JSONObject changed=copy(response);changed.put("request_id",f.first.get("request_id"));reject(()->f.request(f.delivered(changed)));cases++;
        JSONObject wrongVersion=copy(response);wrongVersion.put("version",1);reject(()->f.request(f.delivered(wrongVersion)));cases++;
        for(String key:new String[]{"ok","dispatched","profile_current_identity_verified","profile_cleanup_known"}){
            JSONObject mutated=copy(response);mutated.put(key,true);reject(()->f.request(f.delivered(mutated)));cases++;
        }
        for(String key:new String[]{"error","terminal_reason","profile_permission_preparation_state","profile_cleanup"}){
            JSONObject missing=copy(response);missing.remove(key);reject(()->f.request(f.delivered(missing)));cases++;
        }
        JSONObject closing=copy(response);closing.put("state","CLOSING");reject(()->f.request(f.delivered(closing)));cases++;
        JSONObject released=copy(response);released.put("state","RELEASED");reject(()->f.request(f.delivered(released)));cases++;
        JSONObject different=copy(response);different.getJSONObject("profile_last_leaf_validation").put("permission_input_allowed",true);
        reject(()->f.request(f.delivered(different)));cases++;
        JSONObject changedReason=copy(response);changedReason.put("error","PROFILE_PERMISSION_FOREIGN_ACTIVITY").put("terminal_reason","PROFILE_PERMISSION_FOREIGN_ACTIVITY");
        reject(()->f.request(f.delivered(changedReason)));cases++;
        reject(()->PublicProfileBusinessAbsenceRecovery.validate(new JSONObject(),r,r.started,r.oldBoot));cases++;
    }
    private static String repeat(char c,int count){char[] a=new char[count];Arrays.fill(a,c);return new String(a);}
    public static void main(String[] args)throws Exception{
        boolean candidate="candidate".equals(args[0]);Fixture f=new Fixture(Paths.get(args[1]));
        if(args.length>3)productionResponsePath=Paths.get(args[3]);
        Map<String,String> before=new LinkedHashMap<String,String>();
        for(Map.Entry<String,byte[]> e:f.originals.entrySet())before.put(e.getKey(),ProfileIdentity.sha(e.getValue()));
        if(!candidate){
            String error=reject(()->f.request(f.originals));check(error.contains("RETAINED_PREPARE_STATE_MISSING_REASON"),"real153 baseline refuses exact original physical-fence reason");cases++;
        }else{
            PublicProfileBusinessAbsenceRecovery.Request r=f.request(f.originals);
            check(r.retainedBeforeNativeSession&&r.modelRequests==0&&r.modelGeneration==null,"no model receipt fabricated");
            check(r.retainedCurrentAbsenceRequired()&&!r.historicalBrokerReleaseObserved(),"old broker and historical IDs never prove current absence");
            check(r.proofSchema().equals("hepta.public-profile-retained-prepare-state-physical-fence-absence.v1"),"distinct full-absence source");
            JSONObject recorded=r.recordedOwnedIdentity(),origin=recorded.getJSONObject("preparation_origin");
            check(Boolean.FALSE.equals(recorded.get("serialized_identity_grants_mutation_authority"))
                    &&Boolean.FALSE.equals(origin.get("current_absence_verified"))&&Boolean.FALSE.equals(origin.get("allows_input_or_model_resumption")),"origin grants no action or absence authority");
            check(r.controller().getLong("version_code")==154,"current upgrade identity does not rewrite or require historical producer identity");cases++;
            check(f.origin(copy(f.terminal),copy(f.first),copy(f.result))!=null,"exact historical physical source");cases++;
            for(String flag:new String[]{"business_observation_allowed","permission_input_allowed","serialized_token_is_authority"}){
                JSONObject e=copy(f.terminal);e.getJSONObject("profile_last_leaf_validation").put(flag,true);
                reject(()->f.origin(e,copy(f.first),copy(f.result)));cases++;
            }
            for(String flag:new String[]{"actual_task_token_equal_to_retained","retained_task_identity_matches","complete_global_leaf_matches","permission_transient_verified","retirement_only"}){
                JSONObject e=copy(f.terminal);e.getJSONObject("profile_last_leaf_validation").put(flag,false);
                reject(()->f.origin(e,copy(f.first),copy(f.result)));cases++;
            }
            JSONObject e=copy(f.terminal);e.put("reason","SESSION_EXPIRED");reject(()->f.origin(e,copy(f.first),copy(f.result)));cases++;
            for(String key:new String[]{"phase","code","exception_class","cause_class","category"}){
                JSONObject changed=copy(f.terminal);changed.getJSONObject("operation_failure_diagnostics").getJSONObject("first_failure").put(key,"DIFFERENT");
                reject(()->f.origin(changed,copy(f.first),copy(f.result)));cases++;
            }
            JSONObject moved=copy(f.terminal);moved.getJSONObject("profile_last_leaf_validation").put("observed_display_id",0);
            reject(()->f.origin(moved,copy(f.first),copy(f.result)));cases++;
            JSONObject owner=copy(f.terminal);owner.getJSONObject("profile_permission_first_read_mismatch").getJSONObject("leaf").getJSONObject("after").put("task_id",9999);
            reject(()->f.origin(owner,copy(f.first),copy(f.result)));cases++;
            JSONObject foreignPermission=copy(f.terminal);foreignPermission.getJSONObject("profile_last_leaf_validation").put("observed_top_activity_info_uid",1010444);
            for(String pair:new String[]{"root","leaf"})foreignPermission.getJSONObject("profile_permission_first_read_mismatch").getJSONObject(pair).getJSONObject("before").put("top_activity_info_uid",1010444);
            reject(()->f.origin(foreignPermission,copy(f.first),copy(f.result)));cases++;
            JSONObject monitor=copy(f.terminal);monitor.getJSONObject("public_policy_diagnostics").getJSONObject("first_failure").put("profile_refusal_code","PROFILE_MONITOR_STALLED");
            reject(()->f.origin(monitor,copy(f.first),copy(f.result)));cases++;
            JSONObject clock=copy(f.terminal);JSONObject read=clock.getJSONObject("public_policy_diagnostics").getJSONObject("first_failure").getJSONObject("monitor_read");read.put("fixed_deadline_elapsed_ms",read.getLong("fixed_deadline_elapsed_ms")+1);
            reject(()->f.origin(clock,copy(f.first),copy(f.result)));cases++;
            JSONObject fail=copy(f.result);fail.getJSONObject("initial_failure").getJSONArray("causes").getJSONObject(0).put("class","java.io.IOException");
            reject(()->f.origin(copy(f.terminal),copy(f.first),fail));cases++;
            Map<String,byte[]> missing=new LinkedHashMap<String,byte[]>(f.originals);missing.remove(f.prefix+"scope-binding.json");reject(()->f.request(missing));cases++;
            Map<String,byte[]> mutated=new LinkedHashMap<String,byte[]>(f.originals);JSONObject bad=copy(f.result);bad.put("external_model",true);mutated.put(f.prefix+"result.json",bytes(bad));reject(()->f.request(mutated));cases++;
            reject(()->r.requireFence(r.expires+2000,r.oldBoot));cases++;
            reject(()->r.requireFence(r.deadline,r.oldBoot));cases++;
            reject(()->r.requireFence(r.started,r.oldBoot+1));cases++;
            // The actual captured post-TERM dormant Recent must still fail the
            // unchanged complete-absence gate; process/display death is insufficient.
            if(args.length>2){String recent=new String(Files.readAllBytes(Paths.get(args[2])),StandardCharsets.UTF_8);
                String err=reject(()->r.requireRecordedRecentsAbsent(recent));
                check(err.contains("OWNED")||err.contains("REUSED"),"actual retained recent remains a meaningful absence refusal");cases++;
            }
            reject(()->PublicProfileBusinessAbsenceRecovery.validate(new JSONObject(),r,r.started,r.oldBoot));cases++;
        }
        deliveredCases(f,candidate);
        for(Map.Entry<String,byte[]> e:f.originals.entrySet())check(before.get(e.getKey()).equals(ProfileIdentity.sha(e.getValue())),"original input bytes unchanged");
        System.out.println(new JSONObject().put("schema","hepta.prepare-state-recovery-host-test.v1").put("mode",candidate?"candidate":"baseline")
                .put("cases",cases).put("assertions",assertions).put("passed",true).put("phone_operations",0)
                .put("real_historical_input_files",f.originals.size()).put("manifest_and_current_controller_metadata","synthetic_host_only")
                .put("delivered_case","host_contract_synthetic_not_phone_history").put("production_response_constructor_executed",productionResponseExecuted)
                .put("current_absence_proved",false).put("business_success_claimed",false).toString());
    }
}
