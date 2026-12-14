package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import static org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery.*;

public final class ReleasedCreateRecoveryHostTest {
    static int cases,assertions;
    interface Work { void run() throws Exception; }
    interface Change { void run(JSONObject value) throws Exception; }
    static final String TASK="fc44227b15a4427882db79f5d28c402c";
    static final String GEN="81641ff9-039f-4fc7-8274-108df9ff4607";
    static final String P="control-tasks/"+TASK+"/";
    static Path fixture;
    static void check(boolean ok,String message){assertions++;if(!ok)throw new AssertionError(message);}
    static void pass(String name,Work work)throws Exception{work.run();cases++;System.out.println("PASS "+name);}
    static void reject(String name,Work work)throws Exception{
        boolean refused=false;try{work.run();}catch(Exception expected){refused=true;}
        check(refused,name+" accepted");cases++;System.out.println("PASS "+name);
    }
    static JSONObject json(Map<String,byte[]> files,String path)throws Exception{return object(files.get(path));}
    static void put(Map<String,byte[]> files,String path,JSONObject value)throws Exception{files.put(path,value.toString().getBytes(StandardCharsets.UTF_8));}
    static JSONObject copy(JSONObject value)throws Exception{return object(value.toString().getBytes(StandardCharsets.UTF_8));}
    static Map<String,byte[]> files()throws Exception{
        Map<String,byte[]> out=new TreeMap<String,byte[]>();
        for(String name:new String[]{JOURNAL,CONTROL})out.put(name,Files.readAllBytes(fixture.resolve(name)));
        try(java.util.stream.Stream<Path> paths=Files.list(fixture.resolve(P))){
            for(Iterator<Path> i=paths.iterator();i.hasNext();){Path p=i.next();out.put(P+p.getFileName().toString(),Files.readAllBytes(p));}
        }
        return out;
    }
    static JSONObject controller(int uid)throws Exception{
        String hash=ProfileIdentity.sha("host-test-explicit-current-installation-port");
        return new JSONObject().put("schema","hepta.recovery-controller-installation.v1").put("package",CONTROLLER)
                .put("user_id",0).put("uid",uid).put("source_path","/data/app/host-test/base.apk")
                .put("source_bytes",1).put("source_sha256",hash).put("version_code",151).put("signer_sha256",new JSONArray().put(hash));
    }
    static Request request(Map<String,byte[]> files)throws Exception{
        JSONObject journal=json(files,JOURNAL),control=json(files,CONTROL);
        int uid=journal.getInt("app_uid");JSONObject descriptors=new JSONObject();JSONArray members=new JSONArray();
        JSONObject reference=control.optJSONObject("task_result_reference");long inode=1;
        for(Map.Entry<String,byte[]> e:files.entrySet()){
            String path=e.getKey();byte[] bytes=e.getValue();
            JSONObject d=new JSONObject().put("bytes",bytes.length).put("sha256",ProfileIdentity.sha(bytes)).put("device",1)
                    .put("inode",inode++).put("uid",uid).put("mode",0100600).put("nlink",1)
                    .put("mtime_seconds",0).put("mtime_nanos",0).put("ctime_seconds",0).put("ctime_nanos",0);
            if(path.equals(P+"result.json")&&reference!=null){
                d.put("device",reference.getLong("file_device")).put("inode",reference.getLong("file_inode"))
                        .put("uid",reference.getInt("file_uid")).put("mode",reference.getInt("file_mode")).put("nlink",reference.getInt("file_nlink"));
            }
            descriptors.put(path,d);if(path.startsWith(P))members.put(path.substring(P.length()));
        }
        JSONObject manifest=new JSONObject().put("schema",REQUEST_SCHEMA).put("owner_uid",uid)
                .put("request_id","00000000-0000-4000-8000-000000000151").put("task_id",TASK)
                .put("started_elapsed_ms",journal.getLong("expires_elapsed_ms")+3000).put("boot_count",journal.getInt("boot_count"))
                .put("current_controller",controller(uid)).put("origin_summary",CONTROL).put("files",descriptors).put("task_membership",members);
        return PublicProfileBusinessAbsenceRecovery.request(manifest(manifest),files);
    }
    static void updateResult(Map<String,byte[]> files,JSONObject result)throws Exception{
        put(files,P+"result.json",result);
        JSONObject control=json(files,CONTROL),ref=control.optJSONObject("task_result_reference");
        if(ref!=null){byte[] raw=files.get(P+"result.json");ref.put("bytes",raw.length).put("sha256",ProfileIdentity.sha(raw));put(files,CONTROL,control);}
    }
    static void updateCleanup(Map<String,byte[]> files,JSONObject cleanup)throws Exception{
        put(files,P+"background-cleanup.json",cleanup);JSONObject result=json(files,P+"result.json");
        result.put("background_cleanup",cleanup);JSONObject session=copy(cleanup);session.remove("cleanup_known");session.remove("cleanup_error");
        result.put("background_session",session);updateResult(files,result);
    }
    static void mutateTerminal(Map<String,byte[]> files,Change mutation)throws Exception{
        String bin=P+"background-broker-"+GEN+".bin",receipt=P+"background-broker-"+GEN+".json";
        JSONObject terminal=json(files,bin);mutation.run(terminal);byte[] raw=(terminal.toString()+"\n").getBytes(StandardCharsets.UTF_8);files.put(bin,raw);
        JSONObject r=json(files,receipt);r.put("observed_bytes",raw.length).put("stored_bytes",raw.length).put("stored_sha256",ProfileIdentity.sha(raw));
        put(files,receipt,r);JSONObject cleanup=json(files,P+"background-cleanup.json");cleanup.put("broker_output",r);updateCleanup(files,cleanup);
    }
    static void requireClose(JSONObject last)throws Exception{
        ProfileTarget target=ProfileTarget.fromWire(last.getString("profile_target_wire"));
        ReleasedUndispatchedProfileOrigin.requireClosedResponse(last,target,last.getString("generation"),last.getInt("display_id"),
                last.getString("display_name"),last.getLong("expires_elapsed_ms"),last.getString("display_scope_sha256"));
    }
    static void badClose(String name,Change change)throws Exception{
        reject(name,()->{JSONObject last=json(files(),P+"background-cleanup.json").getJSONObject("last_broker_response");change.run(last);requireClose(last);});
    }
    static JSONObject proof(Request r,String raw)throws Exception{
        JSONObject before=sample(r,raw,r.started+1,r.started+2),after=sample(r,raw,r.started+3,r.started+4);
        return new JSONObject().put("schema",r.proofSchema()).put("source",r.source()).put("request_id",r.requestId).put("task_id",r.taskId)
                .put("generation",r.generation).put("owner_uid",r.ownerUid).put("owner_sha256",r.ownerSha256)
                .put("journal_sha256",r.journalSha256).put("manifest_sha256",r.manifest.sha256).put("originals_sha256",r.originalsSha256)
                .put("public_scope_wire",r.publicScope.wire()).put("public_scope_sha256",r.publicScope.sha256)
                .put("profile_target_wire",r.target.wire()).put("target_sha256",r.target.sha256).put("display_name",r.displayName)
                .put("old_boot_count",r.oldBoot).put("current_boot_count",r.requestBoot).put("lease_expires_elapsed_ms",r.expires)
                .put("request_started_elapsed_ms",r.started).put("started_elapsed_ms",r.started+1).put("finished_elapsed_ms",r.started+4)
                .put("deadline_elapsed_ms",r.deadline).put("current_controller",r.controller()).put("before",before).put("after",after)
                .put("current_absence_verified",true).put("recovery_interval_physical_unchanged",true).put("foreign_dormant_history_preserved",true)
                .put("cleanup_known",true).put("automatic_resume",false).put("broker_release_response",false).put("business_steps",0)
                .put("model_requests",0).put("model_generation",JSONObject.NULL).put("historical_model_exit_verified",false)
                .put("historical_broker_release_observed",true).put("business_dispatch_absent_in_original_receipts",true)
                .put("recorded_owned_identity",r.recordedOwnedIdentity()).put("rewrites_business_outcome",false).put("acknowledges_control_session",false)
                .put("original_history_refusal",r.originalHistoryRefusal()).put("historical_broker_process",r.historicalBrokerProcess());
    }
    static JSONObject sample(Request r,String raw,long begin,long end)throws Exception{
        String hash=ProfileIdentity.sha("explicit-host-current-absence-port");
        JSONObject process=new JSONObject().put("complete",true).put("old_creator_absent",true).put("model_worker_absent",true)
                .put("started_elapsed_ms",begin).put("finished_elapsed_ms",end).put("self_pid",100).put("self_start_ticks",200)
                .put("process_count",2).put("inspected_count",2).put("inventory_sha256",hash);
        JSONObject live=new JSONObject().put("complete",true).put("root_count",1).put("leaf_count",0).put("snapshot_sha256",hash)
                .put("target_user_id",10).put("target_task_ids",new JSONArray()).put("all_task_ids",new JSONArray().put(2))
                .put("recorded_owned_ids_absent",true).put("recorded_display_empty",true);
        JSONObject displays=new JSONObject().put("complete",true).put("count",2).put("snapshot_sha256",hash)
                .put("exact_name_absent",true).put("recorded_id_absent",true).put("including_disabled",true);
        JSONObject physical=new JSONObject().put("schema",PublicOwnGroupPhysicalFence.BUSINESS_RECOVERY_SCHEMA).put("0",hash).put("1",hash);
        return new JSONObject().put("started_elapsed_ms",begin).put("finished_elapsed_ms",end).put("process",process).put("live",live)
                .put("recents",new JSONObject(PublicProfileRecentHistory.absence(raw,r.target).evidence())).put("displays",displays)
                .put("physical",physical).put("target_sha256",r.target.sha256).put("firmware_fingerprint_sha256",hash);
    }
    public static void main(String[] args)throws Exception{
        fixture=Paths.get(args[0]);Map<String,byte[]> baseline=files();JSONObject result=json(baseline,P+"result.json");
        pass("actual current historical route",()->requirePreModelRecoveryOriginal(result,TASK));
        pass("actual shared completed close parser",()->requireClose(json(baseline,P+"background-cleanup.json").getJSONObject("last_broker_response")));
        final Request r=request(baseline);
        pass("actual eight originals complete Request",()->{
            check(r.releasedWithoutBootstrapDispatch,"wrong origin");check(r.historicalBrokerExitObserved&&r.historicalBrokerExitCode==0,"exit lost");
            check(r.retainedBeforeNativeSession&&r.modelRequests==0&&r.modelGeneration==null,"native model invented");
            check(r.historicalBrokerReleaseObserved()&&r.retainedCurrentAbsenceRequired(),"fresh absence weakened");
            check(r.recordedOwnedIdentity().isNull("root_task_id")&&r.recordedOwnedIdentity().isNull("leaf_task_id"),"task identity invented");
            check(r.proofSchema().equals(ReleasedUndispatchedProfileOrigin.PROOF_SCHEMA),"schema");});
        pass("original bytes remain unchanged",()->{for(Map.Entry<String,byte[]> entry:baseline.entrySet())check(Arrays.equals(entry.getValue(),r.original(entry.getKey())),entry.getKey());});
        reject("prior task identity cannot be reused",()->requirePreModelRecoveryOriginal(result,"20d00950118e4bb2b727078c3cb7e7f3"));
        for(String key:new String[]{"bootstrap_dispatched","bootstrap_model_issued"}){
            final String k=key;reject("routing refuses "+k,()->{JSONObject v=copy(result);v.getJSONObject("background_cleanup").put(k,true);requirePreModelRecoveryOriginal(v,TASK);});
        }
        reject("routing refuses uncertain process exit",()->{JSONObject v=copy(result);v.getJSONObject("background_cleanup").put("broker_process_exit_observed",false);requirePreModelRecoveryOriginal(v,TASK);});
        reject("routing refuses nonzero exit",()->{JSONObject v=copy(result);v.getJSONObject("background_cleanup").put("broker_process_exit_code",137);requirePreModelRecoveryOriginal(v,TASK);});
        reject("routing refuses allocated model generation",()->{JSONObject v=copy(result);v.getJSONObject("model_session").put("worker_generation","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");requirePreModelRecoveryOriginal(v,TASK);});
        badClose("close refuses launched preparation",v->v.put("profile_permission_preparation_state","APP_READY"));
        badClose("close refuses unknown cleanup",v->v.getJSONObject("profile_cleanup").put("identity_unknown",true));
        badClose("close refuses owned leaf",v->v.getJSONObject("profile_cleanup").getJSONArray("owned_tasks").put(new JSONObject()));
        badClose("close refuses live presence",v->v.getJSONObject("profile_cleanup").put("live_tasks_absent",false));
        badClose("close refuses recent presence",v->v.getJSONObject("profile_cleanup").put("recents_tasks_absent",false));
        badClose("close refuses custody",v->v.put("profile_custody_retained",true));
        badClose("close refuses dispatched",v->v.put("dispatched",true));
        badClose("close refuses leaf evidence",v->v.put("profile_last_leaf_validation",new JSONObject()));
        badClose("close refuses first operation failure",v->v.getJSONObject("operation_failure_diagnostics").put("first_failure",new JSONObject()));
        badClose("close refuses wrong target UID",v->v.getJSONObject("profile_cleanup").put("full_uid",1000));
        badClose("close refuses wrong user serial",v->v.getJSONObject("profile_cleanup").put("user_serial",11));
        badClose("close refuses retired false",v->v.put("public_scope_admission_retired",false));
        badClose("close refuses foreign history mutation",v->v.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history").put("foreign_dormant_history_preserved",false));
        badClose("close refuses new unknown field",v->v.put("allows_task_removal",true));
        reject("full origin requires complete terminal",()->{Map<String,byte[]> fs=files();mutateTerminal(fs,v->v.put("release_confirmed",false));request(fs);});
        reject("full origin refuses stale broker generation",()->{Map<String,byte[]> fs=files();mutateTerminal(fs,v->v.put("generation","00000000-0000-4000-8000-000000000999"));request(fs);});
        reject("full origin refuses no release return",()->{Map<String,byte[]> fs=files();mutateTerminal(fs,v->v.getJSONObject("public_screen_lease").put("release_returned",false));request(fs);});
        reject("full origin refuses initial task evidence",()->{Map<String,byte[]> fs=files();JSONObject b=json(fs,P+"background-bootstrap.json");b.getJSONObject("last_broker_response").getJSONObject("profile_cleanup").getJSONArray("owned_tasks").put(new JSONObject());put(fs,P+"background-bootstrap.json",b);request(fs);});
        reject("full origin refuses current marker task rollover",()->{Map<String,byte[]> fs=files();JSONObject j=json(fs,JOURNAL);j.put("task_id","20d00950118e4bb2b727078c3cb7e7f3");put(fs,JOURNAL,j);request(fs);});
        reject("full origin refuses another control task",()->{Map<String,byte[]> fs=files();JSONObject c=json(fs,CONTROL);c.put("task_id","20d00950118e4bb2b727078c3cb7e7f3");put(fs,CONTROL,c);request(fs);});
        reject("full origin refuses extra task member",()->{Map<String,byte[]> fs=files();fs.put(P+"unexpected-model-run.json","{}".getBytes(StandardCharsets.UTF_8));request(fs);});
        String raw=new String(Files.readAllBytes(fixture.resolve("current-recents.txt")),StandardCharsets.UTF_8);
        pass("no invented minus-one root rejects unrelated recents",()->r.requireRecordedRecentsAbsent(raw));
        final JSONObject proof=proof(r,raw);
        pass("full current absence proof accepted",()->validate(proof,r,r.started+5,r.requestBoot));
        for(String key:new String[]{"old_creator_absent","model_worker_absent","complete"}){
            final String k=key;reject("current proof requires process "+k,()->{JSONObject v=copy(proof);v.getJSONObject("after").getJSONObject("process").put(k,false);validate(v,r,r.started+5,r.requestBoot);});
        }
        reject("current proof rejects display ID reuse",()->{JSONObject v=copy(proof);v.getJSONObject("after").getJSONObject("displays").put("recorded_id_absent",false);validate(v,r,r.started+5,r.requestBoot);});
        reject("current proof includes disabled displays",()->{JSONObject v=copy(proof);v.getJSONObject("after").getJSONObject("displays").put("including_disabled",false);validate(v,r,r.started+5,r.requestBoot);});
        reject("current proof requires physical identity stability",()->{JSONObject v=copy(proof);v.getJSONObject("after").getJSONObject("physical").put("0",ProfileIdentity.sha("changed"));validate(v,r,r.started+5,r.requestBoot);});
        reject("current proof requires same firmware",()->{JSONObject v=copy(proof);v.getJSONObject("after").put("firmware_fingerprint_sha256",ProfileIdentity.sha("changed"));validate(v,r,r.started+5,r.requestBoot);});
        reject("current proof never rewrites old outcome",()->{JSONObject v=copy(proof);v.put("rewrites_business_outcome",true);validate(v,r,r.started+5,r.requestBoot);});
        reject("current proof never acknowledges controller",()->{JSONObject v=copy(proof);v.put("acknowledges_control_session",true);validate(v,r,r.started+5,r.requestBoot);});
        reject("current proof rejects invented owned task",()->{JSONObject v=copy(proof);v.getJSONObject("recorded_owned_identity").put("root_task_id",2701);validate(v,r,r.started+5,r.requestBoot);});
        reject("current proof deadline not extended",()->validate(proof,r,r.deadline,r.requestBoot));
        reject("current proof wrong boot",()->validate(proof,r,r.started+5,r.requestBoot+1));
        pass("historical cleanup remains unknown after proof",()->{check(!json(baseline,P+"result.json").getBoolean("cleanup_known"),"history rewritten");check(!json(baseline,P+"background-cleanup.json").getBoolean("cleanup_known"),"cleanup rewritten");});
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("actual_fixture_task",TASK).put("host_metadata_ports_explicit",true).put("phone_mutations",0));
    }
}
