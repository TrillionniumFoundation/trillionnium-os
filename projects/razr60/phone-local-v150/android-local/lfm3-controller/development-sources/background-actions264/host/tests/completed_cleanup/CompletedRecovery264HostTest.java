package org.trillionnium.hepta.background;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

public final class CompletedRecovery264HostTest {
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
    private static GeneralAppCompletedRecovery.Originals reader(Map<String,byte[]> files){
        return (name,max)->{byte[] b=files.get(name);if(b==null)throw new java.io.IOException("HOST_MISSING_ORIGINAL");yes(b.length<=max,"requested bound");return b.clone();};
    }
    private static GeneralAppCompletedRecovery.Origin origin(Map<String,byte[]> f)throws Exception{
        return GeneralAppCompletedRecovery.capture(lease,RUNTIME,PROFILE,lease.boot,OBSERVED,true,true,true,true,true,0,true,false,false,true,false,reader(f));
    }
    private static void changed(Map<String,byte[]> f,String file,Change change)throws Exception{
        JSONObject v=GeneralAppContract.object(f.get(file));change.change(v);f.put(file,encoded(v));
        if(file.equals("broker-output-stream.txt")){
            JSONObject d=GeneralAppContract.object(f.get("BROKER-DRAIN.json"));
            d.put("captured_bytes",f.get(file).length).put("captured_sha256",GeneralAppContract.sha(f.get(file)));
            d.getJSONObject("stream").put("bytes_written",f.get(file).length);f.put("BROKER-DRAIN.json",encoded(d));
        }
    }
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
    private static JSONObject completedProof(GeneralAppCompletedRecovery.Origin origin,long started)throws Exception{
        return proof(started).put("schema",GeneralAppCompletedRecovery.RECOVERY_SCHEMA).put("completed_origin_sha256",origin.sha256);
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
    private static void candidate()throws Exception{
        source(GeneralAppCompletedRecovery.class);source(GeneralAppCompletedRecovery.Origin.class);source(GeneralAppCompletedRecovery.Originals.class);
        final Map<String,byte[]> actual=files();final GeneralAppCompletedRecovery.Origin accepted=origin(actual);
        one("actual263_original_unknown_and_late_zero_exit_bind_without_rewrite",()->{
            yes(!GeneralAppContract.object(actual.get("RESULT.json")).getBoolean("cleanup_known"),"actual task stays unknown");
            yes(!GeneralAppContract.object(actual.get("RESOURCE-RESULT.json")).getBoolean("broker_exit_observed"),"original early wait stays false");
            yes(GeneralAppContract.object(actual.get("BROKER-DRAIN.json")).getInt("exit_code")==0,"later actual process exit");
            yes(accepted.task.equals(lease.task)&&accepted.generation.equals(lease.generation),"exact original identity");
            yes(!accepted.json().getBoolean("provides_cleanup_proof")&&!accepted.json().getBoolean("grants_action_authority"),"origin no authority");
            yes(accepted.json().getBoolean("independent_current_absence_required"),"fresh census mandatory");
        });
        one("origin_defensive_original_bytes",()->{byte[] b=accepted.bytes();b[0]=0;yes(accepted.bytes()[0]=='{',"origin bytes cloned");
            JSONObject j=accepted.json();j.put("task_id",hash('b').substring(0,32));yes(accepted.json().getString("task_id").equals(lease.task),"json cloned");});
        for(final String field:new String[]{"task_id","generation","journal_sha256","target_sha256","scope_sha256"}){
            one("origin_wrong_"+field,()->{JSONObject v=accepted.json();v.put(field,field.equals("generation")?REQUEST:field.equals("task_id")?hash('b').substring(0,32):hash('b'));
                refuses("GENERAL_COMPLETED_LEASE_CHANGED",()->GeneralAppCompletedRecovery.read(encoded(v),lease,lease.boot,OBSERVED,reader(actual)));});
        }
        one("origin_wrong_boot",()->refuses("GENERAL_COMPLETED_BOOT_CLOCK",()->GeneralAppCompletedRecovery.read(accepted.bytes(),lease,lease.boot+1,OBSERVED,reader(actual))));
        one("origin_future_observation",()->refuses("GENERAL_COMPLETED_BOOT_CLOCK",()->GeneralAppCompletedRecovery.read(accepted.bytes(),lease,lease.boot,OBSERVED-1,reader(actual))));
        one("origin_extra_field",()->refuses("GENERAL_JSON_FIELDS",()->GeneralAppCompletedRecovery.read(encoded(accepted.json().put("grants_input",false)),lease,lease.boot,OBSERVED,reader(actual))));
        one("origin_wrong_hash",()->{JSONObject v=accepted.json();v.getJSONObject("original_files").getJSONObject("RESULT.json").put("sha256",hash('b'));
            refuses("GENERAL_COMPLETED_ORIGINAL_CHANGED",()->GeneralAppCompletedRecovery.read(encoded(v),lease,lease.boot,OBSERVED,reader(actual)));});
        one("origin_missing_original",()->{Map<String,byte[]> f=files();f.remove("BROKER-DRAIN.json");
            refuses("HOST_MISSING_ORIGINAL",()->GeneralAppCompletedRecovery.read(accepted.bytes(),lease,lease.boot,OBSERVED,reader(f)));});
        one("origin_unlisted_file",()->{JSONObject v=accepted.json();v.getJSONObject("original_files").put("../other",new JSONObject());
            refuses("GENERAL_JSON_FIELDS",()->GeneralAppCompletedRecovery.read(encoded(v),lease,lease.boot,OBSERVED,reader(actual)));});
        one("origin_oversized",()->refuses("GENERAL_COMPLETED_ORIGIN_BOUND",()->GeneralAppCompletedRecovery.read(new byte[GeneralAppCompletedRecovery.MAX_ORIGIN+1],lease,lease.boot,OBSERVED,reader(actual))));
        one("origin_invalid_utf8",()->refuses(null,()->GeneralAppCompletedRecovery.read(new byte[]{(byte)0xff},lease,lease.boot,OBSERVED,reader(actual))));
        for(int at=0;at<11;at++){final int index=at;one("owned_runtime_gate_"+index,()->{
            boolean retired=true,cancel=true,visual=true,permission=true,exited=true,eof=true,overflow=false,failed=false,drain=true;Integer code=0;
            switch(index){case 0:retired=false;break;case 1:cancel=false;break;case 2:visual=false;break;case 3:permission=false;break;
                case 4:exited=false;break;case 5:code=null;break;case 6:code=1;break;case 7:eof=false;break;case 8:overflow=true;break;case 9:failed=true;break;case 10:drain=false;break;}
            final boolean a=retired,b=cancel,c=visual,d=permission,e=exited,f=eof,g=overflow,h=failed,i=drain;final Integer ec=code;
            refuses("GENERAL_COMPLETED_OWNED_WORK_NOT_FINISHED",()->GeneralAppCompletedRecovery.capture(lease,RUNTIME,PROFILE,lease.boot,OBSERVED,
                a,b,c,d,e,ec,f,g,h,i,false,reader(actual)));
        });}
        one("original_task_other_runtime",()->{Map<String,byte[]> f=files();changed(f,"RESULT.json",v->v.put("runtime_generation",hash('b').substring(0,32)));
            refuses("GENERAL_COMPLETED_TASK_IDENTITY",()->origin(f));});
        one("original_model_cleanup_unknown",()->{Map<String,byte[]> f=files();changed(f,"RESULT.json",v->v.getJSONObject("model_cleanup").put("cleanup_known",false));
            refuses("GENERAL_COMPLETED_FLAG_CLEANUP_KNOWN",()->origin(f));});
        one("original_cancellation_not_drained",()->{Map<String,byte[]> f=files();changed(f,"RESULT.json",v->v.put("cancellation_worker_drained",false));
            refuses("GENERAL_COMPLETED_FLAG_CANCELLATION_WORKER_DRAINED",()->origin(f));});
        one("original_visual_not_drained",()->{Map<String,byte[]> f=files();changed(f,"RESULT.json",v->v.put("visual_capture_drained",false));
            refuses("GENERAL_COMPLETED_FLAG_VISUAL_CAPTURE_DRAINED",()->origin(f));});
        one("drain_eof_false",()->{Map<String,byte[]> f=files();changed(f,"BROKER-DRAIN.json",v->v.put("output_eof",false));
            refuses("GENERAL_COMPLETED_FLAG_OUTPUT_EOF",()->origin(f));});
        one("drain_nonzero",()->{Map<String,byte[]> f=files();changed(f,"BROKER-DRAIN.json",v->v.put("exit_code",1));
            refuses("GENERAL_COMPLETED_DRAIN_EXIT",()->origin(f));});
        one("drain_timestamp_after_observed",()->{Map<String,byte[]> f=files();changed(f,"BROKER-DRAIN.json",v->v.put("finished_elapsed_ms",OBSERVED+1));
            refuses("GENERAL_COMPLETED_DRAIN_IDENTITY",()->origin(f));});
        one("stream_not_durable",()->{Map<String,byte[]> f=files();changed(f,"BROKER-DRAIN.json",v->v.getJSONObject("stream").put("synced",false));
            refuses("GENERAL_COMPLETED_FLAG_SYNCED",()->origin(f));});
        one("broker_not_released",()->{Map<String,byte[]> f=files();changed(f,"broker-output-stream.txt",v->v.put("state","CLEANUP_UNKNOWN"));
            refuses("GENERAL_COMPLETED_BROKER_IDENTITY",()->origin(f));});
        one("broker_foreign_generation",()->{Map<String,byte[]> f=files();changed(f,"broker-output-stream.txt",v->v.put("generation",REQUEST));
            refuses("GENERAL_COMPLETED_BROKER_IDENTITY",()->origin(f));});
        one("broker_wrong_display",()->{Map<String,byte[]> f=files();changed(f,"broker-output-stream.txt",v->v.put("display_id",632));
            refuses("GENERAL_COMPLETED_BROKER_IDENTITY",()->origin(f));});
        one("broker_retained",()->{Map<String,byte[]> f=files();changed(f,"broker-output-stream.txt",v->v.put("profile_custody_retained",true));
            refuses("GENERAL_COMPLETED_FLAG_PROFILE_CUSTODY_RETAINED",()->origin(f));});
        one("broker_profile_unknown",()->{Map<String,byte[]> f=files();changed(f,"broker-output-stream.txt",v->v.getJSONObject("profile_cleanup").put("identity_unknown",true));
            refuses("GENERAL_COMPLETED_FLAG_IDENTITY_UNKNOWN",()->origin(f));});
        one("broker_owned_history_membership_differs",()->{Map<String,byte[]> f=files();changed(f,"broker-output-stream.txt",v->v.getJSONObject("profile_cleanup")
            .getJSONObject("public_foreign_recent_history").put("owned_task_ids",new JSONArray().put(3407)));
            refuses("GENERAL_COMPLETED_HISTORY_MEMBERSHIP",()->origin(f));});
        one("broker_protected_history_changed",()->{Map<String,byte[]> f=files();changed(f,"broker-output-stream.txt",v->v.getJSONObject("profile_cleanup")
            .getJSONObject("public_foreign_recent_history").put("current_protected_history_sha256",hash('b')));
            refuses("GENERAL_COMPLETED_HISTORY_CHANGED",()->origin(f));});
        one("broker_release_flag_required",()->{Map<String,byte[]> f=files();changed(f,"broker-output-stream.txt",v->v.put("release_confirmed",false));
            refuses("GENERAL_COMPLETED_FLAG_RELEASE_CONFIRMED",()->origin(f));});
        one("broker_json_trailing_bytes_refused",()->{Map<String,byte[]> f=files();byte[] old=f.get("broker-output-stream.txt");byte[] extra=Arrays.copyOf(old,old.length+1);extra[old.length]='x';
            f.put("broker-output-stream.txt",extra);JSONObject d=GeneralAppContract.object(f.get("BROKER-DRAIN.json"));d.put("captured_bytes",extra.length).put("captured_sha256",GeneralAppContract.sha(extra));
            d.getJSONObject("stream").put("bytes_written",extra.length);f.put("BROKER-DRAIN.json",encoded(d));refuses("GENERAL_JSON_OBJECT",()->origin(f));});
        final long start=OBSERVED+10;
        one("new_typed_proof_accepts_complete_synthetic_current_census_before_old_expiry",()->{
            JSONObject p=completedProof(accepted,start);JSONObject checked=GeneralAppCompletedRecovery.requireRecovery(p,lease,accepted,REQUEST,lease.boot,start,start+600);
            yes(checked.getBoolean("current_absence_verified"),"current absent");
            yes(!checked.getBoolean("historical_cleanup_rewritten")&&!checked.getBoolean("automatic_resume"),"history and no resume");
        });
        one("v2_cannot_be_used_as_new_proof",()->refuses("GENERAL_JSON_FIELDS",()->GeneralAppCompletedRecovery.requireRecovery(proof(start),lease,accepted,REQUEST,lease.boot,start,start+600)));
        one("origin_alone_not_absence_proof",()->refuses("GENERAL_JSON_FIELDS",()->GeneralAppCompletedRecovery.requireRecovery(accepted.json(),lease,accepted,REQUEST,lease.boot,start,start+600)));
        one("new_proof_wrong_origin",()->refuses("GENERAL_COMPLETED_PROOF_ORIGIN",()->GeneralAppCompletedRecovery.requireRecovery(
            completedProof(accepted,start).put("completed_origin_sha256",hash('b')),lease,accepted,REQUEST,lease.boot,start,start+600)));
        one("new_proof_late_delivery",()->refuses("GENERAL_COMPLETED_PROOF_ORIGIN",()->GeneralAppCompletedRecovery.requireRecovery(
            completedProof(accepted,start),lease,accepted,REQUEST,lease.boot,start,start+12000)));
        one("new_proof_wrong_request",()->refuses("GENERAL_RECOVERY_PROOF_DOMAIN",()->GeneralAppCompletedRecovery.requireRecovery(
            completedProof(accepted,start).put("request_id",lease.generation),lease,accepted,REQUEST,lease.boot,start,start+600)));
        one("new_proof_wrong_boot",()->refuses("GENERAL_COMPLETED_BOOT_CLOCK",()->GeneralAppCompletedRecovery.requireRecovery(
            completedProof(accepted,start),lease,accepted,REQUEST,lease.boot+1,start,start+600)));
        one("new_proof_cannot_rewrite_history",()->refuses("GENERAL_RECOVERY_PROOF_AUTHORITY",()->GeneralAppCompletedRecovery.requireRecovery(
            completedProof(accepted,start).put("historical_cleanup_rewritten",true),lease,accepted,REQUEST,lease.boot,start,start+600)));
        for(final String side:new String[]{"before","after"}){
            one("new_"+side+"_model_missing",()->refuses("GENERAL_APP_MODEL_ABSENCE_MISSING",()->{JSONObject p=completedProof(accepted,start);
                p.getJSONObject(side).put("model_workers_absent",false);GeneralAppCompletedRecovery.requireRecovery(p,lease,accepted,REQUEST,lease.boot,start,start+600);}));
            one("new_"+side+"_process_incomplete",()->refuses("GENERAL_RECOVERY_PROCESS_INCOMPLETE",()->{JSONObject p=completedProof(accepted,start);
                p.getJSONObject(side).getJSONObject("processes").put("complete",false);GeneralAppCompletedRecovery.requireRecovery(p,lease,accepted,REQUEST,lease.boot,start,start+600);}));
            one("new_"+side+"_display_disabled_omitted",()->refuses("GENERAL_RECOVERY_DISPLAY_INCOMPLETE",()->{JSONObject p=completedProof(accepted,start);
                p.getJSONObject(side).getJSONObject("displays").put("include_disabled",false);GeneralAppCompletedRecovery.requireRecovery(p,lease,accepted,REQUEST,lease.boot,start,start+600);}));
            one("new_"+side+"_target_display_present",()->refuses("GENERAL_RECOVERY_LIVE_DISPLAY_PRESENT",()->{JSONObject p=completedProof(accepted,start);
                p.getJSONObject(side).getJSONObject("live").put("recorded_display_empty",false);GeneralAppCompletedRecovery.requireRecovery(p,lease,accepted,REQUEST,lease.boot,start,start+600);}));
        }
        one("new_history_raw_hash_recomputed",()->refuses(null,()->{JSONObject p=completedProof(accepted,start);
            p.getJSONObject("after").getJSONObject("recents").put("raw_text",rawHistory()+"unparsed\n");
            GeneralAppCompletedRecovery.requireRecovery(p,lease,accepted,REQUEST,lease.boot,start,start+600);}));
        one("new_clock_overflow_refused",()->refuses(null,()->GeneralAppCompletedRecovery.requireRecovery(
            completedProof(accepted,start),lease,accepted,REQUEST,lease.boot,Long.MAX_VALUE-10,Long.MAX_VALUE)));
    }
    public static void main(String[] args)throws Exception{
        yes(args.length==4,"mode full-jar originals output");String mode=args[0];jar=Paths.get(args[1]);originalsPath=Paths.get(args[2]);
        source(GeneralAppContract.class);source(GeneralAppContract.Lease.class);source(GeneralAppRecoveryMain.class);
        source(ProfileInstallation.class);source(PublicProfileRecentHistory.class);source(GeneralAppPhysicalObservation.class);
        byte[] journal=Files.readAllBytes(originalsPath.resolve("journal.json"));
        yes(GeneralAppContract.sha(journal).equals("7dbde311f26091aeebd18643c0dfabe41872c257324e31997d431e0cd87eacb0"),"actual journal exact");
        lease=new GeneralAppContract.Lease(journal,10481);legacy();JSONArray legacy=new JSONArray(RESULTS.toString());
        if(mode.equals("candidate"))candidate();else yes(mode.equals("baseline"),"known mode");
        JSONObject out=new JSONObject().put("schema","hepta.completed-recovery264.actual-full-jar-host.v1").put("passed",true)
            .put("mode",mode).put("full_product_jar",jar.toString()).put("case_count",RESULTS.length()).put("assertions",assertions)
            .put("results",RESULTS).put("control_results",legacy).put("actual263_originals_used",true)
            .put("fresh_absence_samples_are_synthetic",true).put("android_io_executed",false).put("phone_operations",0)
            .put("model_executed",false).put("lease_retired",false).put("business_success_claimed",false);
        Files.write(Paths.get(args[3]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(out.toString());
    }
}
