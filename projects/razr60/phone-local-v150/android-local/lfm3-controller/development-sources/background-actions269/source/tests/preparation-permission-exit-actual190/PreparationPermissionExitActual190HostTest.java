package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import org.json.*;

/** Real 190 files; descriptor/inode, current-controller and recovery clock are HOST fixtures.
 * This runs original validation only. It never samples Android or proves current absence. */
public final class PreparationPermissionExitActual190HostTest {
    static int cases,assertions;
    static final JSONArray results=new JSONArray();
    interface Work { void run() throws Exception; }
    interface Mutation { void apply(JSONObject value) throws Exception; }
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static String reject(String name,String reason,Work work)throws Exception{
        try {work.run();} catch(Exception e) {
            String text=e.getClass().getName()+":"+e.getMessage();
            check(reason==null||text.contains(reason),name+" wrong rejection: "+text);
            results.put(new JSONObject().put("case",name).put("accepted",false).put("reason",text));
            cases++;return text;
        }
        throw new AssertionError(name+" unexpectedly accepted");
    }
    static void accept(String name,Work work)throws Exception{work.run();cases++;results.put(new JSONObject().put("case",name).put("accepted",true));}
    static JSONObject copy(JSONObject v){return new JSONObject(v.toString());}
    static JSONObject json(byte[] b){return new JSONObject(new String(b,StandardCharsets.UTF_8));}
    static byte[] bytes(JSONObject v){return v.toString().getBytes(StandardCharsets.UTF_8);}
    static JSONObject failure(JSONObject t){return t.getJSONObject("operation_failure_diagnostics").getJSONObject("first_failure");}
    static JSONObject retire(JSONObject t){return t.getJSONObject("profile_cleanup_diagnostics").getJSONObject("first_failure");}
    static JSONObject detach(JSONObject t){return t.getJSONObject("public_surface_detach");}
    static JSONObject history(JSONObject t){return t.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history");}
    static long time(JSONObject t,String key){return t.getLong(key);}
    static String repeat(char c){char[] s=new char[64];Arrays.fill(s,c);return new String(s);}

    static final class Fixture {
        final Map<String,byte[]> originals=new LinkedHashMap<>();
        final Map<String,String> hashes=new TreeMap<>();
        final JSONObject journal,control,result,first,terminal;
        final String task,generation,prefix,brokerName;
        final int uid,display,boot;
        final long created,expires,started;
        final ProfileTarget target;
        Fixture(Path taskRoot,Path journalFile,Path controlFile)throws Exception{
            byte[] jb=Files.readAllBytes(journalFile),cb=Files.readAllBytes(controlFile);
            journal=json(jb);control=json(cb);
            task=journal.getString("task_id");generation=journal.getString("generation");
            prefix="control-tasks/"+task+"/";brokerName="background-broker-"+generation;
            originals.put(PublicProfileBusinessAbsenceRecovery.JOURNAL,jb);
            originals.put(PublicProfileBusinessAbsenceRecovery.CONTROL,cb);
            for(String name:new String[]{"owner.json","scope-binding.json","background-binding.json",
                    "background-bootstrap.json","background-cleanup.json","result.json",brokerName+".json",brokerName+".bin","initial-failure.json"})
                originals.put(prefix+name,Files.readAllBytes(taskRoot.resolve(prefix+name)));
            result=json(originals.get(prefix+"result.json"));
            first=json(originals.get(prefix+"background-bootstrap.json")).getJSONObject("last_broker_response");
            terminal=json(originals.get(prefix+brokerName+".bin"));
            uid=journal.getInt("app_uid");display=journal.getInt("display_id");boot=journal.getInt("boot_count");
            created=journal.getLong("created_elapsed_ms");expires=journal.getLong("expires_elapsed_ms");
            started=expires+3000; // HOST scope/TTL test, not a captured current device clock.
            target=ProfileTarget.fromWire(journal.getString("profile_target_wire"));
            for(Map.Entry<String,byte[]> e:originals.entrySet())hashes.put(e.getKey(),ProfileIdentity.sha(e.getValue()));
        }
        JSONObject manifest(Map<String,byte[]> files)throws Exception{
            JSONObject desc=new JSONObject();TreeSet<String> names=new TreeSet<>();int inode=1;
            for(Map.Entry<String,byte[]> e:files.entrySet()){
                desc.put(e.getKey(),new JSONObject().put("bytes",e.getValue().length).put("sha256",ProfileIdentity.sha(e.getValue()))
                    .put("device",1).put("inode",inode++).put("uid",uid).put("mode",0100600).put("nlink",1)
                    .put("mtime_seconds",1).put("mtime_nanos",0).put("ctime_seconds",1).put("ctime_nanos",0));
                if(e.getKey().startsWith(prefix))names.add(e.getKey().substring(prefix.length()));
            }
            JSONObject controller=new JSONObject().put("schema","hepta.recovery-controller-installation.v1")
                .put("package","org.trillionnium.hepta.local").put("user_id",0).put("uid",uid)
                .put("source_path","/data/app/host-fixture191/base.apk").put("source_bytes",1).put("source_sha256",repeat('a'))
                .put("version_code",191).put("signer_sha256",new JSONArray().put(repeat('b')));
            return new JSONObject().put("schema",PublicProfileBusinessAbsenceRecovery.REQUEST_SCHEMA)
                .put("owner_uid",uid).put("request_id","11111111-1111-4111-8111-111111111111").put("task_id",task)
                .put("started_elapsed_ms",started).put("boot_count",boot).put("current_controller",controller)
                .put("origin_summary",PublicProfileBusinessAbsenceRecovery.CONTROL).put("files",desc).put("task_membership",new JSONArray(names));
        }
        PublicProfileBusinessAbsenceRecovery.Request request(Map<String,byte[]> files)throws Exception{
            return PublicProfileBusinessAbsenceRecovery.request(PublicProfileBusinessAbsenceRecovery.manifest(manifest(files)),files);
        }
        RetainedPreparationPermissionExitOrigin origin(JSONObject t)throws Exception{
            JSONObject response=copy(first);
            for(String k:new String[]{"profile_last_leaf_validation","profile_permission_first_read_mismatch",
                "profile_cleanup_diagnostics","operation_failure_diagnostics","public_surface_detach","profile_cleanup"})
                response.put(k,t.get(k));
            return RetainedPreparationPermissionExitOrigin.bind(t,response,false,target,generation,display,created,expires,started);
        }
        void negative(String name,String reason,Mutation mutation)throws Exception{
            JSONObject t=copy(terminal);mutation.apply(t);reject(name,reason,()->origin(t));
        }
        Map<String,byte[]> historyMutation(Mutation mutation)throws Exception{
            // Derived negative bundle only; all original bytes remain untouched.
            JSONObject old=history(terminal),replacement=copy(old);mutation.apply(replacement);
            JSONObject next=copy(terminal);next.getJSONObject("profile_cleanup").put("public_foreign_recent_history",replacement);
            byte[] output=(next.toString()+"\n").getBytes(StandardCharsets.UTF_8);String oldHash=ProfileIdentity.sha(originals.get(prefix+brokerName+".bin"));
            Map<String,byte[]> changed=new LinkedHashMap<>(originals);
            changed.put(prefix+brokerName+".bin",output);
            for(String name:new String[]{"background-bootstrap.json","background-cleanup.json","result.json",brokerName+".json"}){
                JSONObject v=json(originals.get(prefix+name));
                replaceHistoryAndTransport(v,old,replacement,oldHash,output);
                changed.put(prefix+name,bytes(v));
            }
            return changed;
        }
        void historyNegative(String name,String reason,Mutation mutation)throws Exception{
            Map<String,byte[]> changed=historyMutation(mutation);reject(name,reason,()->request(changed));
        }
    }
    static void replaceHistoryAndTransport(Object value,JSONObject old,JSONObject replacement,String oldHash,byte[] output)throws Exception{
        if(value instanceof JSONObject){
            JSONObject o=(JSONObject)value;
            if("hepta.background-broker-output.v1".equals(o.optString("schema"))){
                check(oldHash.equals(o.getString("stored_sha256")),"negative fixture keeps exact full broker prefix");
                o.put("stored_sha256",ProfileIdentity.sha(output)).put("stored_bytes",output.length).put("observed_bytes",output.length);
            }
            for(String k:new ArrayList<String>(o.keySet())){
                if("public_foreign_recent_history".equals(k)){
                    check(PublicProfileBusinessAbsenceRecovery.same(o.get(k),old),"negative fixture replaces only actual bound history");
                    o.put(k,copy(replacement));
                }else replaceHistoryAndTransport(o.get(k),old,replacement,oldHash,output);
            }
        }else if(value instanceof JSONArray)for(Object v:(JSONArray)value)replaceHistoryAndTransport(v,old,replacement,oldHash,output);
    }
    static void baseline(Fixture f)throws Exception{
        reject("actual190 complete Request","PREPARATION_PERMISSION_EXIT_FAILURE_ORDER",()->f.request(f.originals));
        JSONObject a=copy(f.terminal);failure(a).put("observed_elapsed_ms",a.getJSONObject("profile_permission_first_read_mismatch").getLong("observed_elapsed_ms"));
        reject("derived same-millisecond failure reaches surface guard","PREPARATION_PERMISSION_EXIT_SURFACE_RETIREMENT_ORDER",()->f.origin(a));
        JSONObject b=copy(a);detach(b).put("began_elapsed_ms",retire(b).getLong("cleanup_started_elapsed_ms"));
        reject("derived surface equality reaches v3 kind guard","PREPARATION_PERMISSION_EXIT_HISTORY_KIND",()->f.origin(b));
    }
    static void candidate(Fixture f)throws Exception{
        final PublicProfileBusinessAbsenceRecovery.Request r=f.request(f.originals);
        accept("actual190 complete immutable Request",()->{
            check(r.retainedBeforeNativeSession&&r.retainedBeforeFirstModel&&r.steps==0&&r.modelRequests==0&&r.modelGeneration==null,"no native work invented");
            check(r.retainedCurrentAbsenceRequired()&&!r.historicalBrokerReleaseObserved(),"requires fresh retained absence");
            JSONObject e=r.recordedOwnedIdentity().getJSONObject("preparation_origin");
            for(String k:new String[]{"historical_leaf_remove_api_return_verified","historical_leaf_validation_valid",
                    "serialized_identity_grants_mutation_authority","current_absence_verified","allows_input_or_model_resumption"})
                check(Boolean.FALSE.equals(e.get(k)),"non-authority "+k);
            check("hepta.public-profile-pre-native-permission-exit-absence.v1".equals(r.proofSchema()),"same proof kind");
            check("blocked".equals(f.result.getString("status"))&&!f.result.getBoolean("cleanup_known"),"original failure stays UNKNOWN");
        });
        accept("same-millisecond causal boundaries",()->{
            JSONObject t=copy(f.terminal);long at=retire(t).getLong("cleanup_started_elapsed_ms");
            t.getJSONObject("profile_permission_first_read_mismatch").put("observed_elapsed_ms",at);failure(t).put("observed_elapsed_ms",at);
            detach(t).put("began_elapsed_ms",at);check(f.origin(t)!=null,"equality remains valid");
        });
        accept("surface may finish before task cleanup clock",()->{
            JSONObject t=copy(f.terminal);detach(t).put("ended_elapsed_ms",detach(t).getLong("began_elapsed_ms"));
            check(f.origin(t)!=null,"independent worker end is bounded by its own begin and leaf read");
        });
        f.negative("failure before reader diagnostic","FAILURE_ORDER",t->failure(t).put("observed_elapsed_ms",t.getJSONObject("profile_permission_first_read_mismatch").getLong("observed_elapsed_ms")-1));
        f.negative("failure after cleanup started","FAILURE_ORDER",t->failure(t).put("observed_elapsed_ms",retire(t).getLong("cleanup_started_elapsed_ms")+1));
        f.negative("surface begins before failure","SURFACE_RETIREMENT_ORDER",t->detach(t).put("began_elapsed_ms",failure(t).getLong("observed_elapsed_ms")-1));
        f.negative("surface begins after cleanup timestamp","SURFACE_RETIREMENT_ORDER",t->detach(t).put("began_elapsed_ms",retire(t).getLong("cleanup_started_elapsed_ms")+1));
        f.negative("surface ends before begin","SURFACE_RETIREMENT_ORDER",t->detach(t).put("ended_elapsed_ms",detach(t).getLong("began_elapsed_ms")-1));
        f.negative("surface ends after failed leaf sample","SURFACE_RETIREMENT_ORDER",t->detach(t).put("ended_elapsed_ms",t.getJSONObject("profile_last_leaf_validation").getLong("observed_elapsed_ms")+1));
        f.negative("original 1400ms budget cannot increase","FAILURE_ORDER",t->retire(t).put("task_reads_deadline_elapsed_ms",retire(t).getLong("task_reads_deadline_elapsed_ms")+1));
        f.negative("retirement observation at deadline","FAILURE_ORDER",t->retire(t).put("observed_elapsed_ms",retire(t).getLong("task_reads_deadline_elapsed_ms")));
        for(String k:new String[]{"api_returned","worker_finished","admission_irrevocably_retired"})
            f.negative("surface missing "+k,"EXPECTED_TRUE_"+k,t->detach(t).put(k,false));
        f.negative("surface shutdown is not an absence proof","EXPECTED_FALSE_provides_task_or_display_cleanup_proof",t->detach(t).put("provides_task_or_display_cleanup_proof",true));
        f.negative("wrong operation request","FIRST_FAILURE",t->failure(t).put("request_id","22222222-2222-4222-8222-222222222222"));
        f.negative("foreign full UID","PAIR_OWNER",t->t.getJSONObject("profile_permission_first_read_mismatch").getJSONObject("leaf").getJSONObject("after").put("full_uid",1010999));
        f.negative("physical display","PAIR_OWNER",t->t.getJSONObject("profile_permission_first_read_mismatch").getJSONObject("leaf").getJSONObject("after").put("display_id",0));
        f.negative("unmatched actual Binder","EXPECTED_TRUE_actual_binder",t->t.getJSONObject("profile_permission_first_read_mismatch").getJSONObject("leaf").getJSONObject("equal_fields").put("actual_binder",false));
        f.negative("unknown history schema","HISTORY_KIND",t->history(t).put("schema","hepta.public-profile-history-custody.v4"));
        f.negative("latched history refusal","HISTORY_KIND",t->history(t).put("history_refusal_latched",true).put("history_refusal_reason","FOREIGN"));
        f.negative("protected history digest changed","HISTORY_PRESERVED",t->history(t).put("current_protected_history_sha256",repeat('f')));
        f.historyNegative("v3 target UID mismatch","PUBLIC_HISTORY_TERMINAL_TARGET",h->h.put("target_full_uid",1010999));
        f.historyNegative("v3 target user mismatch","PUBLIC_HISTORY_TERMINAL_TARGET",h->h.put("target_user_id",0));
        f.historyNegative("v3 missing required field","BUSINESS_PRESERVED_HISTORY_FIELD",h->h.remove("target_full_uid"));
        f.historyNegative("v3 admission authority flag","PUBLIC_HISTORY_TERMINAL_TARGET",h->h.put("serialized_history_grants_admission",true));
        f.historyNegative("v3 claimed full target absence","PUBLIC_HISTORY_TERMINAL_TARGET",h->h.put("target_recents_absent",true));
        f.historyNegative("v3 foreign dormant UID","PUBLIC_HISTORY_TERMINAL_RECORD_IDENTITY",h->h.getJSONArray("current_preserved_target_dormant_records").getJSONObject(0).put("full_uid",1010999));
        f.historyNegative("v3 physical dormant display","PUBLIC_HISTORY_TERMINAL_RECORD_ID",h->h.getJSONArray("current_preserved_target_dormant_records").getJSONObject(0).put("last_display_id",0));
        f.historyNegative("v3 record on owned display","PUBLIC_HISTORY_TERMINAL_RECORD_ID",h->h.getJSONArray("current_preserved_target_dormant_records").getJSONObject(0).put("last_display_id",f.display));
        f.historyNegative("v3 remaining live activity","PUBLIC_HISTORY_TERMINAL_RECORD_IDENTITY",h->h.getJSONArray("current_preserved_target_dormant_records").getJSONObject(0).put("activities","[active]"));
        f.historyNegative("v3 membership missing","PUBLIC_HISTORY_TERMINAL_MEMBERSHIP",h->h.getJSONArray("current_preserved_target_dormant_records").remove(0));
        f.historyNegative("v3 reversed inactivity age","PUBLIC_HISTORY_TERMINAL_AGE",h->h.getJSONArray("current_preserved_target_dormant_records").getJSONObject(0).put("inactive_seconds",0));
        f.historyNegative("v3 dormant body changed","PUBLIC_HISTORY_TERMINAL_RECORD_CHANGED",h->h.getJSONArray("current_preserved_target_dormant_records").getJSONObject(0).put("stable_body_sha256",repeat('f')));
        reject("no fresh current absence receipt",null,()->PublicProfileBusinessAbsenceRecovery.validate(new JSONObject(),r,r.started,r.oldBoot));
        reject("recovery cannot use another boot","BUSINESS_BOOT_TTL_OR_DEADLINE",()->r.requireFence(r.started,r.oldBoot+1));
        reject("no recovery at original lease expiry","BUSINESS_BOOT_TTL_OR_DEADLINE",()->r.requireFence(r.expires,r.oldBoot));
        reject("no recovery at new read deadline","BUSINESS_BOOT_TTL_OR_DEADLINE",()->r.requireFence(r.deadline,r.oldBoot));
        JSONObject altered=copy(f.terminal);failure(altered).put("observed_elapsed_ms",failure(altered).getLong("observed_elapsed_ms")+1);
        reject("terminal and failed response diagnostics must match","ORIGINAL_DIAGNOSTICS_CHANGED",()->
            RetainedPreparationPermissionExitOrigin.bind(altered,copy(f.first),false,f.target,f.generation,f.display,f.created,f.expires,f.started));
    }
    public static void main(String[] args)throws Exception{
        boolean current="candidate191".equals(args[0]);check(current||"baseline190".equals(args[0]),"mode");
        Fixture f=new Fixture(Paths.get(args[2]),Paths.get(args[3]),Paths.get(args[4]));
        if(current)candidate(f);else baseline(f);
        for(Map.Entry<String,byte[]> e:f.originals.entrySet())check(f.hashes.get(e.getKey()).equals(ProfileIdentity.sha(e.getValue())),"original bytes unchanged");
        JSONObject report=new JSONObject().put("schema","hepta.permission-exit-actual190-host-test.v1").put("mode",args[0])
            .put("passed",true).put("cases",cases).put("assertions",assertions).put("results",results)
            .put("original_hashes",new JSONObject(f.hashes)).put("originals_unchanged",true)
            .put("actual_task",f.task).put("phone_operations",0).put("current_absence_proved",false)
            .put("historical_cleanup_unknown_preserved",true)
            .put("metadata_port","synthetic HOST inode/controller/recovery clock; original files from separate recorded reads, not atomic current census");
        Files.write(Paths.get(args[1]),report.toString(2).getBytes(StandardCharsets.UTF_8));System.out.println(report.toString());
    }
}
