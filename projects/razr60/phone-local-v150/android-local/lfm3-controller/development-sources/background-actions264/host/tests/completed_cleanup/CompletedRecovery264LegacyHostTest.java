package org.trillionnium.hepta.background;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

public final class CompletedRecovery264LegacyHostTest {
    private static final JSONArray RESULTS=new JSONArray();
    private static int assertions;
    private static Path originalsPath,jar;
    private static final String REQUEST="22345678-1234-1234-1234-123456789abc";
    private static final String RUNTIME="eb090d06c7334f46a46dadbdff4d5be2";
    private static final String PROFILE="lfm3-vl-2b-qad-q4_0";
    private static final long OBSERVED=2832660600L;
    private static GeneralAppContract.Lease lease;
    private interface Work{void run()throws Exception;}
    private interface Change{void change(JSONObject value)throws Exception;}
    private static void yes(boolean v,String reason){assertions++;if(!v)throw new AssertionError(reason);}
    private static void one(String name,Work work)throws Exception{work.run();RESULTS.put(new JSONObject().put("name",name).put("passed",true));}
    private static void refuses(String code,Work work)throws Exception{
        try{work.run();throw new AssertionError("accepted "+code);}
        catch(Exception error){
            Throwable e=error instanceof InvocationTargetException?((InvocationTargetException)error).getCause():error;
            yes(e instanceof java.io.IOException||e instanceof IllegalArgumentException||e instanceof IllegalStateException||e instanceof JSONException||e instanceof ArithmeticException,"expected typed rejection");
            if(code!=null)yes(code.equals(e.getMessage()),"wrong rejection: "+e.getClass().getName()+" "+e.getMessage()+" expected "+code);
        }
    }
    private static void source(Class<?> type)throws Exception{
        yes(Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar.toRealPath()),"production CodeSource "+type.getName());
    }
    private static Map<String,byte[]> files()throws Exception{
        Map<String,byte[]> out=new LinkedHashMap<>();
        for(String n:new String[]{"RESULT.json","RESOURCE-RESULT.json","BROKER-DRAIN.json","broker-output-stream.txt"})out.put(n,Files.readAllBytes(originalsPath.resolve(n)));
        return out;
    }
    private static byte[] encoded(JSONObject j){return j.toString().getBytes(StandardCharsets.UTF_8);}
    private static String hash(char c){char[] a=new char[64];Arrays.fill(a,c);return new String(a);}
    private static JSONObject physical()throws Exception{
        JSONObject facts=new JSONObject();
        for(int id:new int[]{0,1})facts.put(""+id,new JSONObject().put("display_id",id).put("unique_id","local:"+(123450+id))
            .put("type",1).put("state",2).put("rotation",0).put("width",1080).put("height",2400));
        return new JSONObject().put("schema",GeneralAppPhysicalObservation.SCHEMA).put("before",facts)
            .put("after",new JSONObject(facts.toString())).put("presentation_deltas",new JSONObject());
    }
    private static GeneralAppPhysicalObservation physicalRead()throws Exception{
        Method m=GeneralAppPhysicalObservation.class.getDeclaredMethod("recorded",JSONObject.class);m.setAccessible(true);
        return (GeneralAppPhysicalObservation)m.invoke(null,physical());
    }
    private static String rawHistory()throws Exception{
        Method m=ProfileSystemHomeHistoryHostTest.class.getDeclaredMethod("raw",String.class,boolean.class);m.setAccessible(true);
        return (String)m.invoke(null,"",false);
    }
    private static JSONObject sample(long clock)throws Exception{
        JSONObject proc=new JSONObject().put("complete",true).put("old_creator_absent",true).put("started_elapsed_ms",clock)
            .put("finished_elapsed_ms",clock+1).put("self_pid",123).put("self_start_ticks",999L).put("process_count",1000)
            .put("inspected_count",80).put("inventory_sha256",hash('4'));
        JSONObject live=new JSONObject().put("complete",true).put("root_count",1).put("leaf_count",0).put("snapshot_sha256",hash('5'))
            .put("target_user_id",10).put("target_task_ids",new JSONArray()).put("all_task_ids",new JSONArray().put(100)).put("recorded_display_empty",true);
        JSONObject displays=new JSONObject().put("complete",true).put("include_disabled",true).put("count",2).put("exact_name_absent",true)
            .put("recorded_id_absent",true).put("snapshot_sha256",hash('6'));
        Map<Integer,String> ids=physicalRead().deviceIdentities();
        return new JSONObject().put("started_elapsed_ms",clock).put("finished_elapsed_ms",clock+10).put("processes",proc)
            .put("displays",displays).put("physical",new JSONObject().put("0",ids.get(0)).put("1",ids.get(1))).put("physical_observation",physical())
            .put("live",live).put("recents",new JSONObject(PublicProfileRecentHistory.absence(rawHistory(),lease.target).evidence()))
            .put("model_workers_absent",true).put("model_task_id",lease.task);
    }
    private static JSONObject proof(long started)throws Exception{
        JSONObject controller=new JSONObject().put("schema","hepta.recovery-controller-installation.v1").put("package","org.trillionnium.hepta.local")
            .put("user_id",0).put("uid",10481).put("source_path","/data/app/HOST-fixture/base.apk").put("source_bytes",49812998)
            .put("source_sha256",hash('9')).put("version_code",263).put("signer_sha256",new JSONArray().put(hash('a')));
        JSONObject before=sample(started+100),after=sample(started+300);
        return new JSONObject().put("schema",GeneralAppContract.RECOVERY_SCHEMA).put("request_id",REQUEST).put("task_id",lease.task).put("generation",lease.generation)
            .put("owner_uid",lease.ownerUid).put("journal_sha256",lease.journalSha256).put("target_sha256",lease.target.sha256).put("scope_sha256",lease.scope.sha256)
            .put("current_boot_count",lease.boot).put("request_started_elapsed_ms",started).put("finished_elapsed_ms",started+500)
            .put("deadline_elapsed_ms",Math.addExact(started,GeneralAppContract.LIMIT_MS)).put("before",before).put("after",after).put("current_controller",controller)
            .put("physical_presentation_deltas",GeneralAppPhysicalObservation.between(before.getJSONObject("physical_observation"),after.getJSONObject("physical_observation")))
            .put("current_absence_verified",true).put("physical_device_identity_unchanged",true).put("historical_cleanup_rewritten",false)
            .put("automatic_resume",false).put("grants_action_authority",false).put("cleanup_known",true);
    }
    private static void legacy()throws Exception{
        final long start=lease.expires+2001;
        one("old_v2_complete_synthetic_double_sample_accepts_after_original_expiry",()->yes(
            GeneralAppContract.requireRecovery(proof(start),lease,REQUEST,lease.boot,start,start+600).getBoolean("cleanup_known"),"old v2 complete proof"));
        one("old_v2_before_expiry_still_refuses_actual_completed_broker",()->refuses("GENERAL_RECOVERY_NOT_EXPIRED",
            ()->GeneralAppContract.requireRecovery(proof(OBSERVED+10),lease,REQUEST,lease.boot,OBSERVED+10,OBSERVED+610)));
        one("old_exact_expiry_plus2000_still_refuses",()->refuses("GENERAL_RECOVERY_NOT_EXPIRED",()->lease.requireExpired(lease.boot,lease.expires+2000)));
        one("old_expiry_plus2001_still_passes",()->{lease.requireExpired(lease.boot,lease.expires+2001);yes(true,"original expiry");});
        one("old_boot_reversal_still_refuses",()->refuses("GENERAL_RECOVERY_BOOT_CLOCK",()->lease.requireExpired(lease.boot-1,start)));
        one("old_next_boot_unchanged",()->{lease.requireExpired(lease.boot+1,10);yes(true,"next boot existing behavior");});
        one("old_v2_foreign_fields_refuse",()->refuses("GENERAL_JSON_FIELDS",()->GeneralAppContract.requireRecovery(
            proof(start).put("completed_origin_sha256",hash('b')),lease,REQUEST,lease.boot,start,start+600)));
        one("old_no_action_authority",()->refuses("GENERAL_RECOVERY_PROOF_AUTHORITY",()->GeneralAppContract.requireRecovery(
            proof(start).put("grants_action_authority",true),lease,REQUEST,lease.boot,start,start+600)));
        one("old_model_absence_required",()->refuses("GENERAL_APP_MODEL_ABSENCE_MISSING",()->{
            JSONObject v=proof(start);v.getJSONObject("after").put("model_workers_absent",false);
            GeneralAppContract.requireRecovery(v,lease,REQUEST,lease.boot,start,start+600);}));
    }
    public static void main(String[] args)throws Exception{
        yes(args.length==4,"mode full-jar originals output");String mode=args[0];jar=Paths.get(args[1]);originalsPath=Paths.get(args[2]);
        source(GeneralAppContract.class);source(GeneralAppContract.Lease.class);source(GeneralAppRecoveryMain.class);
        source(ProfileInstallation.class);source(PublicProfileRecentHistory.class);source(GeneralAppPhysicalObservation.class);
        byte[] journal=Files.readAllBytes(originalsPath.resolve("journal.json"));
        yes(GeneralAppContract.sha(journal).equals("7dbde311f26091aeebd18643c0dfabe41872c257324e31997d431e0cd87eacb0"),"actual journal exact");
        lease=new GeneralAppContract.Lease(journal,10481);legacy();JSONArray legacy=new JSONArray(RESULTS.toString());
        yes(mode.equals("baseline")||mode.equals("candidate"),"known mode");
        JSONObject out=new JSONObject().put("schema","hepta.completed-recovery264.actual-full-jar-host.v1").put("passed",true)
            .put("mode",mode).put("full_product_jar",jar.toString()).put("case_count",RESULTS.length()).put("assertions",assertions)
            .put("results",RESULTS).put("control_results",legacy).put("actual263_originals_used",true)
            .put("fresh_absence_samples_are_synthetic",true).put("android_io_executed",false).put("phone_operations",0)
            .put("model_executed",false).put("lease_retired",false).put("business_success_claimed",false);
        Files.write(Paths.get(args[3]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(out.toString());
    }
}
