package org.trillionnium.hepta.local;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.FixedIntentTarget;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileNotesTarget;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Explicit synthetic JSON consistency tests; no phone capture, model, Android
 * runtime, Binder, live token, scope/guard or production dispatch is created. */
public final class ManagedNotesLaunchReplayHostTest {
    static Path root,sdk;static int count,assertions;static final List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();
    static final String TASK=repeat('a',32),RUN=repeat('b',32),OBS=repeat('c',32),AFTER=repeat('d',32);
    static final String GEN="11111111-1111-1111-1111-111111111111",TOKEN="22222222-2222-2222-2222-222222222222",REQUEST="33333333-3333-3333-3333-333333333333";
    static final String NOTES="com.motorola.stylus",TEXT="HEPTA118 本地验收 20261203 R1";
    static String repeat(char c,int n){char[] a=new char[n];Arrays.fill(a,c);return new String(a);}
    static String sha(byte[] b)throws Exception{StringBuilder out=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))out.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return out.toString();}
    static void ok(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static JSONObject j(Object... pairs){JSONObject o=new JSONObject();for(int i=0;i<pairs.length;i+=2)o.put((String)pairs[i],pairs[i+1]==null?JSONObject.NULL:pairs[i+1]);return o;}
    static JSONObject copyJson(JSONObject o){return new JSONObject(o.toString());}
    interface Mutation {void change(Fixture f)throws Exception;}
    static final class Fixture {
        final Path dir,out;final ProfileTarget target;
        final JSONObject owner,before,after,action,model,app,journal,result,broker,proof,same,execution,background,rawAction;
        String raw;
        Fixture(String name)throws Exception{
            dir=root.resolve("case-"+name);Files.createDirectory(dir);Files.createDirectories(dir.resolve("task"));Files.createDirectories(dir.resolve("runs/"+RUN));out=root.resolve(name+"-RESULT.json");
            ProfileIdentity identity=new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED);
            target=new ProfileTarget(identity,1010485,NOTES,NOTES+"/com.motorola.stylus.SyntheticHostLauncher",1,
                    Collections.singletonMap("base",ProfileNotesTarget.BASE_APK_SHA256),Collections.singleton(repeat('e',64)));
            ByteArrayOutputStream buf=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(buf);
            d.writeUTF(ProfileNotesTarget.SCHEMA);d.writeUTF(target.sha256);d.writeUTF("Moto笔记");d.writeUTF(ProfileNotesTarget.TASK_AFFINITY);d.writeInt(0);d.flush();
            ProfileNotesTarget notes=ProfileNotesTarget.fromWire(Base64.getUrlEncoder().withoutPadding().encodeToString(buf.toByteArray()),target);
            FixedIntentTarget fixed=FixedIntentTarget.managedNotes(notes);
            WindowOwnership w=window(96,1050,5050,"44444444-4444-4444-4444-444444444444");
            WindowOwnership a=window(97,1800,5800,"55555555-5555-5555-5555-555555555555");
            WindowOwnership live=window(96,1250,5250,"66666666-6666-6666-6666-666666666666");
            WindowOwnership server=window(96,1400,5000,"77777777-7777-7777-7777-777777777777");
            String instruction="EXPLICIT SYNTHETIC HOST fixture owner; no phone task";String ownerSha=sha(instruction.getBytes(StandardCharsets.UTF_8));
            owner=j("task_id",TASK,"instruction",instruction,"instruction_utf8_sha256",ownerSha);
            JSONObject selection=j("mode","background","main_display_fallback",false,"home_allowed",false,"allowed_packages",new JSONArray(Collections.singletonList(NOTES)),
                    "bootstrap_package",NOTES,"bootstrap_source","owner_selected_initial_app","bootstrap_model_issued",false,"profile_target_wire",target.wire(),
                    "profile_target_sha256",target.sha256,"display_scope_mode","public_own_group_no_credentials_v1","display_scope_mode_source","immutable_start_selection","display_scope_mode_grants_authority",false);
            before=frame(selection,w,OBS,1100);after=frame(selection,a,AFTER,1900);
            background=j("task_id",TASK,"owner_sha256",ownerSha,"generation",GEN,"display_id",12,"retired",false,"state","ACTIVE",
                    "profile_isolation_required",true,"profile_target_wire",target.wire(),"profile_target_sha256",target.sha256,
                    "selection",copyJson(selection),"created_elapsed_ms",1000,"expires_elapsed_ms",60000,"public_own_group_scope_sha256",repeat('f',64));
            raw="{\"action\":\"notes.create\",\"observation_id\":\""+OBS+"\",\"app_label\":\"Moto笔记\",\"package\":\"com.motorola.stylus\",\"text\":"+JSONObject.quote(TEXT)+"}";
            rawAction=new JSONObject(raw);String payload=FixedIntentTarget.payloadSha256(TEXT),attempt=FixedIntentTarget.payloadSha256(TASK+"|1|notes.create|"+payload);
            JSONObject identityRow=j("task_id",TASK,"model_run_id",RUN,"observation_id",OBS,"source_package",NOTES,"source_window_id",96,"display_id",12,
                    "background_generation",GEN,"target",new JSONObject(fixed.evidence()).put("required_permission",JSONObject.NULL),"action","notes.create","payload_sha256",payload,"attempt_id",attempt,"attempt_ordinal",1);
            journal=copyJson(identityRow).put("schema","hepta.fixed-intent-attempt.v1").put("stage","consumed_before_call").put("attempt_consumed",true).put("automatic_retry_allowed",false);
            same=j("schema","hepta.profile-notes-same-leaf.v1","generation",GEN,"target_identity_sha256",target.sha256,"component_sha256",notes.sha256,
                    "attempt_id",attempt,"display_id",12,"task_id",1234,"parent_task_id",1200,"task_token_id",TOKEN,"target_uid",1010485,"user_id",10,"user_serial",10,
                    "original_deadline_elapsed_ms",5000,"claimed",true,"api_returned",true,"framework_result",0,"same_original_leaf_confirmed",true,
                    "retained_root_and_cookie_options_bound",true,"serialized_task_id_is_authority",false,"new_leaf_allowed",false,"saved_note_verified",false);
            proof=j("schema","hepta.profile-notes-fixed-intent.v1","request_id",REQUEST,"generation",GEN,"display_id",12,"action","notes.create","attempt_id",attempt,
                    "payload_sha256",payload,"target",new JSONObject(fixed.evidence()).put("required_permission",JSONObject.NULL),"owned_window_before_wire",server.wire(),"same_leaf",same,
                    "attempt_consumed",true,"resolved_type","text/plain","saved_note_verified",false);
            broker=j("version",4,"request_id",REQUEST,"generation",GEN,"ok",true,"state","ACTIVE","display_id",12,"dispatched",true,"display_name","hepta-bg-"+GEN,
                    "expires_elapsed_ms",60000,"display_scope_sha256",repeat('f',64),"public_scope_admission_retired",false,"public_scope_closing",false,
                    "profile_target_wire",target.wire(),"operation","profile_notes_create","fixed_intent",proof);
            result=copyJson(identityRow).put("schema","hepta.fixed-intent-result.v1").put("attempt_consumed",true).put("automatic_retry_allowed",false)
                    .put("dispatch_attempted",true).put("api_accepted",true).put("result","launch_accepted").put("requested_outcome","draft_opened")
                    .put("goal_independently_verified",false).put("saved_or_search_results_verified",false).put("broker_response",broker);
            JSONArray phases=new JSONArray().put(j("phase","effect_entered","elapsed_ms",1300)).put(j("phase","effect_returned","elapsed_ms",1600))
                    .put(j("phase","worker_drained","elapsed_ms",1700)).put(j("phase","callback_published","elapsed_ms",1750));
            execution=j("schema","hepta.action-execution.v1","execution_kind","serial_action_worker","task_id",TASK,"model_run_id",RUN,"observation_id",OBS,
                    "authorization_sha256",repeat('9',64),"background_generation",GEN,"display_id",12,"window_id",96,"operation_id",repeat('8',32),
                    "effect_entered",true,"effect_returned",true,"api_accepted",true,"worker_drained",true,"callback_published",true,"callback_authority_current",true,
                    "retired",false,"retirement_reason",null,"automatic_redispatch",false,"queued_elapsed_ms",1200,"deadline_elapsed_ms",8000,
                    "worker_drained_elapsed_ms",1700,"phases_truncated",false,"phases",phases,"live_profile_before_effect",new JSONObject(live.evidence()));
            action=j("action",rawAction,"model_run_id",RUN,"model_issued",true,"accepted",true,"dispatched",true,"stale",false,
                    "task_authorization_sha256",repeat('9',64),"background_session",background,"fixed_intent",result,"action_execution",execution);
            model=j("run_id",RUN,"observation_id",OBS,"raw_text",raw,"original_instruction_sha256",ownerSha);
            app=j("run_id",RUN,"grammar_schema",ActionDecision.FIXED_INTENT_ACTION_SCHEMA,
                    "native_receipt",j("pp_tok_per_s",933.9047,"tg_tok_per_s",24.7636,"elapsed_ms",9748.874));
        }
        WindowOwnership window(int win,long at,long until,String proof){return new WindowOwnership(target,GEN,12,win,1234,1200,TOKEN,proof,10,10,1010485,at,until);}
        JSONObject frame(JSONObject selection,WindowOwnership window,String observation,long at){
            JSONObject bg=copyJson(selection).put("generation",GEN).put("display_id",12).put("actual_profile_window",new JSONObject(window.evidence())
                    .put("accessibility_task_id_source","android16_a11y_public_parcel_checked_v1"));
            return j("observation_id",observation,"package",NOTES,"window_id",window.windowId,"captured_elapsed_ms",at,"background_session",bg,
                    "window",j("metadata_status","observed","type",1,"display_id",12,"window_id",window.windowId));
        }
        void save()throws Exception{
            write("task/owner.json",owner);write("task/step-01-before.json",before);write("task/step-01-after.json",after);write("task/step-01-action.json",action);
            write("task/step-01-model-0.json",model);write("task/fixed-intent-01-attempt.json",journal);write("runs/"+RUN+"/app-receipt.json",app);
            Files.write(dir.resolve("runs/"+RUN+"/raw-text.txt"),raw.getBytes(StandardCharsets.UTF_8));
        }
        void write(String name,JSONObject o)throws Exception{Files.write(dir.resolve(name),(o.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));}
    }
    static void run(String name,Mutation change,boolean expected)throws Exception{
        Fixture f=new Fixture(name);change.change(f);f.save();int before=assertions;boolean accepted=false;String reason=null;
        try{ManagedNotesLaunchReplay.main(new String[]{f.dir.toString(),sdk.toString(),f.out.toString()});accepted=true;}
        catch(IllegalArgumentException|ActionDecision.InvalidActionException invalid){reason=invalid.getMessage();}
        ok(accepted==expected,"case "+name+" unexpected acceptance: "+reason);
        if(accepted){JSONObject r=new JSONObject(new String(Files.readAllBytes(f.out),StandardCharsets.UTF_8));
            ok(r.getBoolean("passed")&&!r.getBoolean("business_qualified")&&r.getInt("phone_operations")==0,"data-only success flags");
            ok(r.getJSONArray("parents").length()==1&&r.getJSONArray("inputs").length()==8,"complete parent and consumed input references");
            JSONObject p=r.getJSONArray("parents").getJSONObject(0);ok(p.getBoolean("fixed_intent_binding_valid")&&p.getInt("full_uid")==1010485&&p.getInt("display_id")==12,"actual SDK managed full UID accepted");
        }else ok(!Files.exists(f.out),"rejection cannot publish success output");
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);row.put("passed",true);row.put("accepted",accepted);row.put("assertions",assertions-before);rows.add(row);count++;
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("exactSDK and new fixture root");sdk=Paths.get(args[0]).toRealPath();root=Paths.get(args[1]);Files.createDirectory(root);
        run("managed_full_uid_same_leaf",f->{},true);
        run("personal_target_source",f->f.result.getJSONObject("target").put("source","installed_package_manager"),false);
        run("personal_uid_substitution",f->f.result.getJSONObject("target").put("target_uid",10485),false);
        run("component_digest_substitution",f->f.result.getJSONObject("target").getJSONObject("profile_notes_component").put("component_sha256",repeat('0',64)),false);
        run("ordinary_broker_operation",f->f.broker.put("operation","notes.create"),false);
        run("old_personal_broker_schema",f->f.proof.put("schema","hepta.background-fixed-intent.v1"),false);
        run("main_display",f->f.before.getJSONObject("background_session").put("display_id",0),false);
        run("physical_fallback",f->f.before.getJSONObject("background_session").put("main_display_fallback",true),false);
        run("scope_widened",f->f.before.getJSONObject("background_session").getJSONArray("allowed_packages").put("com.zui.browser"),false);
        for(String field:Arrays.asList("task_id","parent_task_id","target_uid","user_id","user_serial","original_deadline_elapsed_ms","framework_result"))
            run("same_leaf_number_"+field,f->f.same.put(field,f.same.getLong(field)+1),false);
        run("float_is_not_profile_identity",f->f.same.put("user_id",10.5),false);
        for(String field:Arrays.asList("claimed","api_returned","same_original_leaf_confirmed","retained_root_and_cookie_options_bound","serialized_task_id_is_authority","new_leaf_allowed","saved_note_verified"))
            run("same_leaf_flag_"+field,f->f.same.put(field,!f.same.getBoolean(field)),false);
        run("leaf_token_replaced",f->f.same.put("task_token_id","99999999-9999-9999-9999-999999999999"),false);
        run("action_worker_wrong_run",f->f.execution.put("model_run_id",repeat('e',32)),false);
        run("callback_retired",f->f.execution.put("callback_authority_current",false),false);
        run("worker_not_drained",f->f.execution.put("worker_drained",false),false);
        run("phase_clock_rewritten",f->f.execution.getJSONArray("phases").getJSONObject(1).put("elapsed_ms",9000),false);
        run("live_window_wrong_owner",f->f.execution.getJSONObject("live_profile_before_effect").put("full_uid",1010486),false);
        run("after_old_observation",f->f.after.put("observation_id",OBS),false);
        run("after_profile_token",f->f.after.getJSONObject("background_session").getJSONObject("actual_profile_window").put("task_token_id","99999999-9999-9999-9999-999999999999"),false);
        run("after_main_window",f->f.after.getJSONObject("window").put("display_id",0),false);
        run("deadline_not_original_wire",f->f.same.put("original_deadline_elapsed_ms",4999),false);
        run("payload_receipt_replaced",f->f.result.put("payload_sha256",repeat('0',64)),false);
        run("journal_attempt_replaced",f->f.journal.put("attempt_id",repeat('0',64)),false);
        run("retry_allowed",f->f.journal.put("automatic_retry_allowed",true),false);
        run("extra_consumed_attempt",f->f.write("task/fixed-intent-02-attempt.json",f.journal),false);
        run("unparsed_journal_filename",f->f.write("task/fixed-intent-invalid-attempt.json",f.journal),false);
        run("decoder_rejects_extra_model_field",f->{f.raw=f.raw.substring(0,f.raw.length()-1)+",\"component\":\"untrusted\"}";f.model.put("raw_text",f.raw);},false);
        run("decoded_model_payload_differs",f->{f.raw=f.raw.replace(TEXT,TEXT+" changed");f.model.put("raw_text",f.raw);},false);
        run("broker_proof_missing_field",f->f.proof.remove("saved_note_verified"),false);
        run("target_metadata_extra_field",f->f.result.getJSONObject("target").put("model_component_override",true),false);
        JSONObject result=j("schema","hepta.actual118.managed-notes-launch-replay-host-tests.v1","all_pass",true,"cases",count,"assertions",assertions,
                "phone_operations",0,"synthetic_json_fixtures",true,"actual_sdk118_classes",true,"android_ports",new JSONArray(),"live_authority_created",false,
                "business_qualified",false,"actual_phone_archive_replayed",false,"results",new JSONArray(rows));
        Files.write(root.resolve("CASES.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
