package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import static org.trillionnium.hepta.background.PreparationPermissionExitActual190HostTest.*;

/** Normative HOST continuation of the exact failed190 files, never an Android
 * receipt. The claim/peer/cleanup reply/clock are explicit synthetic test ports. */
public final class PermissionExitPreservedLiveActual190HostTest {
    static final String ID="33333333-3333-4333-8333-333333333333";
    interface LiveMutation {void apply(Live value)throws Exception;}
    static final class Live {
        final Fixture f;
        final PublicProfileBusinessAbsenceRecovery.Request prior;
        final JSONObject oldManifest,asked,reply,record,claim,client;
        final String cp,rp,pp,mp;
        long started;
        Live(Fixture fixture)throws Exception{
            f=fixture;prior=f.request(f.originals);
            oldManifest=prior.manifest.json();
            long begin=f.started+100,end=begin+300,readEnd=end-10;
            started=end+1000;
            asked=new JSONObject().put("request_id",ID).put("generation",f.generation).put("task_id",f.task)
                .put("display_scope_sha256",prior.publicScope.sha256).put("profile_target_sha256",f.target.sha256)
                .put("started_elapsed_ms",begin).put("deadline_elapsed_ms",begin+10000);
            JSONObject original=prior.originalHistoryRefusal();
            long baseline=original.getLong("baseline_elapsed_ms");
            JSONArray oldRows=original.getJSONArray("preserved_target_dormant_records");
            JSONArray currentRows=new JSONArray(oldRows.toString());
            long advance=(readEnd-baseline)/1000;
            for(Object o:currentRows){JSONObject row=(JSONObject)o;row.put("inactive_seconds",row.getLong("inactive_seconds")+advance);}
            JSONObject preserved=new JSONObject().put("schema","hepta.preserved-target-dormant-history.v1")
                .put("target_sha256",f.target.sha256).put("target_user_id",f.target.profile.userId).put("target_full_uid",f.target.fullUid)
                .put("baseline_elapsed_ms",baseline).put("current_elapsed_ms",readEnd)
                .put("preserved_target_dormant_records",new JSONArray(oldRows.toString()))
                .put("current_preserved_target_dormant_records",currentRows)
                .put("target_recents_absent",false).put("serialized_history_grants_authority",false);
            JSONObject identity=new JSONObject().put("schema","hepta.retained-owned-recent-identity.v1")
                .put("target_sha256",f.target.sha256).put("user_id",f.target.profile.userId).put("full_uid",f.target.fullUid)
                .put("original_root_task_id",prior.ownedRootTaskId).put("leaf_task_id",prior.ownedLeafTaskId)
                .put("last_display_id",f.display).put("task_token","abcdef").put("serialized_identity_grants_authority",false);
            JSONObject fresh=new JSONObject().put("schema","hepta.retained-profile-fresh-history.v4")
                .put("retained_dormant_recent",JSONObject.NULL).put("target_sha256",f.target.sha256).put("display_id",f.display)
                .put("owned_task_ids",new JSONArray().put(prior.ownedRootTaskId).put(prior.ownedLeafTaskId))
                .put("started_elapsed_ms",begin+1).put("finished_elapsed_ms",readEnd).put("samples",2)
                .put("before_raw_sha256",repeat('c')).put("after_raw_sha256",repeat('d')).put("foreign_history_sha256",repeat('e'))
                .put("nonphysical_history_preserved",true).put("physical_history_frozen",false)
                .put("unrelated_physical_history_changes_observed",false).put("recents_presentation_changes_observed",false)
                .put("protected_history_sha256",repeat('f')).put("current_protected_history_sha256",repeat('f'))
                .put("original_history_reset",false).put("serialized_task_ids_grant_authority",false)
                .put("preserved_target_history",preserved).put("owned_recent_identity",identity)
                .put("current_owned_tasks_absent",true).put("target_recents_absent",false);
            JSONObject interval=new JSONObject().put("schema","hepta.retained-profile-cleanup-interval.v4")
                .put("live_resources_absent",true).put("dormant_recent_retained",false)
                .put("recent_history_removed",false).put("same_app_launch_admitted",false).put("retained_dormant_recent",JSONObject.NULL)
                .put("preserved_target_history",preserved).put("owned_recent_identity",identity)
                .put("current_owned_tasks_absent",true).put("target_recents_absent",false)
                .put("generation",f.generation).put("target_sha256",f.target.sha256).put("display_id",f.display)
                .put("root_task_id",prior.ownedRootTaskId).put("leaf_task_id",prior.ownedLeafTaskId)
                .put("started_elapsed_ms",begin).put("finished_elapsed_ms",end).put("deadline_elapsed_ms",begin+10000)
                .put("maximum_census_to_effect_age_ms",1500).put("detached_recent_task_removal_supported",false)
                .put("leaf_remove_attempted",false).put("root_delete_attempted",false).put("returned_empty_leaf_samples_discarded",0)
                .put("original_display_release_attempted",true).put("current_tasks_absent",true).put("current_display_absent",true)
                .put("outside_nonphysical_tasks_unchanged",true).put("physical_history_frozen",false)
                .put("physical_device_identity_verified",true).put("physical_owned_exclusion_verified",true)
                .put("physical_presentation_changes_observed",false).put("original_cleanup_known",false)
                .put("original_identity_unknown",true).put("original_history",original).put("fresh_cleanup_history",fresh)
                .put("business_admission_restored",false).put("old_failure_rewritten",false).put("serialized_tokens_grant_authority",false);
            reply=new JSONObject().put("schema",RetainedLiveRecovery.PRESERVED_ATTEMPT_SCHEMA).put("request",asked)
                .put("claimed",true).put("entered",true).put("finished",true).put("finished_elapsed_ms",end)
                .put("current_absence_verified",false).put("failure",JSONObject.NULL).put("interval",interval)
                .put("business_admission_restored",false).put("business_deadline_extended",false)
                .put("old_failure_rewritten",false).put("request_replayed",false)
                .put("current_live_absence_verified",true).put("recent_history_retained",true)
                .put("current_owned_absence_verified",true).put("target_recents_absent",false);
            String commitment=f.journal.getString("retained_cleanup_token_sha256");
            record=new JSONObject().put("schema","hepta.retained-profile-cleanup-request.v1").put("request",asked)
                .put("request_bytes_sha256",repeat('a')).put("token_sha256",commitment).put("journal_sha256",prior.journalSha256)
                .put("originals_sha256",ProfileIdentity.sha(prior.archiveBytes())).put("manifest_sha256","set-on-serialization")
                .put("secret_archived",false).put("business_resumed",false).put("original_result_rewritten",false);
            claim=new JSONObject().put("schema","hepta.retained-profile-cleanup-claim.v1").put("task_id",f.task)
                .put("generation",f.generation).put("scope_sha256",prior.publicScope.sha256).put("token_sha256",commitment)
                .put("journal_sha256",prior.journalSha256).put("request_id",ID).put("request_record_sha256","set-on-serialization");
            client=new JSONObject().put("schema","hepta.retained-profile-cleanup-client.v1")
                .put("request_id",ID).put("task_id",f.task).put("generation",f.generation).put("journal_sha256",prior.journalSha256)
                .put("socket_peer_uid",0).put("socket_peer_pid",12345).put("request_bytes_attempted",true).put("request_replayed",false)
                .put("finished_elapsed_ms",end+1).put("response",reply).put("failure",JSONObject.NULL)
                .put("original_result_rewritten",false).put("independent_current_absence_still_required",true)
                .put("lease_retired",false).put("control_session_acknowledged",false);
            cp=RetainedLiveRecovery.claimPath(f.generation);rp=RetainedLiveRecovery.attemptPath(ID,"request.json");
            pp=RetainedLiveRecovery.attemptPath(ID,"receipt.json");mp=RetainedLiveRecovery.attemptPath(ID,"manifest.json");
        }
        Map<String,byte[]> files()throws Exception{
            Map<String,byte[]> map=new LinkedHashMap<>(f.originals);
            byte[] manifest=PublicProfileBusinessAbsenceRecovery.canonical(oldManifest).getBytes(StandardCharsets.UTF_8);
            record.put("manifest_sha256",ProfileIdentity.sha(manifest));
            byte[] rb=bytes(record);claim.put("request_record_sha256",ProfileIdentity.sha(rb));
            map.put(cp,bytes(claim));map.put(rp,rb);map.put(pp,bytes(client));map.put(mp,manifest);return map;
        }
        PublicProfileBusinessAbsenceRecovery.Request request()throws Exception{return request(files());}
        PublicProfileBusinessAbsenceRecovery.Request request(Map<String,byte[]> map)throws Exception{
            JSONObject m=f.manifest(map).put("schema",RetainedLiveRecovery.REQUEST_SCHEMA).put("started_elapsed_ms",started);
            return PublicProfileBusinessAbsenceRecovery.request(PublicProfileBusinessAbsenceRecovery.liveManifest(m),map);
        }
    }
    static void negative(Fixture f,String name,String reason,LiveMutation mutation)throws Exception{
        Live live=new Live(f);mutation.apply(live);reject(name,reason,()->live.request());
    }

    static long replayClock(Fixture f,String raw)throws Exception{
        PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
        JSONObject original=history(f.terminal);long age=0;
        for(Object o:original.getJSONArray("preserved_target_dormant_records")){
            JSONObject old=(JSONObject)o;
            PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(old.getInt("task_id"));
            check(row!=null,"actual capture retains each protected record");
            JSONObject actual=new JSONObject(PublicProfileRecentHistory.dormantRecordEvidence(row));
            age=Math.max(age,actual.getLong("inactive_seconds")-old.getLong("inactive_seconds"));
            actual.remove("inactive_seconds");JSONObject stable=copy(old);stable.remove("inactive_seconds");
            check(PublicProfileBusinessAbsenceRecovery.same(actual,stable),"actual unchanged dormant identity");
        }
        return Math.max(f.started+2000,original.getLong("baseline_elapsed_ms")+age*1000+1000);
    }
    static JSONObject sample(PublicProfileBusinessAbsenceRecovery.Request r,String raw,JSONObject parsed,long begin)throws Exception{
        JSONObject liveRows=parsed.getJSONObject("tasks").getJSONObject("live_tasks");
        JSONArray ids=new JSONArray();int roots=0,leaves=0;
        for(String id:liveRows.keySet()){
            int number=Integer.parseInt(id);
            if(number==r.ownedRootTaskId||number==r.ownedLeafTaskId)continue;
            JSONObject row=liveRows.getJSONObject(id);ids.put(number);
            if(row.get("parent_task_id")==JSONObject.NULL)roots++;else leaves++;
        }
        JSONObject live=new JSONObject().put("complete",true).put("root_count",roots).put("leaf_count",leaves)
            .put("snapshot_sha256",repeat('a')).put("target_user_id",r.target.profile.userId).put("target_task_ids",new JSONArray())
            .put("all_task_ids",ids).put("recorded_owned_ids_absent",true).put("recorded_display_empty",true);
        JSONObject process=new JSONObject().put("complete",true).put("old_creator_absent",true).put("model_worker_absent",true)
            .put("started_elapsed_ms",begin+1).put("finished_elapsed_ms",begin+2).put("self_pid",12346)
            .put("self_start_ticks",12346).put("process_count",1).put("inspected_count",1).put("inventory_sha256",repeat('b'));
        JSONObject displays=new JSONObject().put("complete",true).put("count",3).put("snapshot_sha256",repeat('c'))
            .put("exact_name_absent",true).put("recorded_id_absent",true).put("including_disabled",true);
        JSONObject physical=new JSONObject().put("schema",PublicOwnGroupPhysicalFence.BUSINESS_RECOVERY_SCHEMA)
            .put("0",repeat('d')).put("1",repeat('e'));
        JSONObject out=new JSONObject().put("started_elapsed_ms",begin).put("finished_elapsed_ms",begin+6)
            .put("process",process).put("live",live).put("displays",displays).put("physical",physical)
            .put("target_sha256",r.target.sha256).put("firmware_fingerprint_sha256",repeat('f'))
            .put("recents",new JSONObject().put("raw_text",raw));
        PublicProfileRecentHistory.HistoryContext context=PublicProfileRecentHistory.recordedContext(out,r.target);
        out.put("recents",PublicProfileRecentHistory.retainedRecoveryEvidence(raw,r.retainedLive,begin+4,context));
        return out;
    }
    static JSONObject proof(PublicProfileBusinessAbsenceRecovery.Request r,String raw,JSONObject parsed)throws Exception{
        JSONObject before=sample(r,raw,parsed,r.started+10),after=sample(r,raw,parsed,r.started+30);
        return new JSONObject().put("schema",r.proofSchema()).put("source",r.source()).put("request_id",r.requestId)
            .put("task_id",r.taskId).put("generation",r.generation).put("owner_uid",r.ownerUid).put("owner_sha256",r.ownerSha256)
            .put("journal_sha256",r.journalSha256).put("manifest_sha256",r.manifest.sha256).put("originals_sha256",r.originalsSha256)
            .put("public_scope_wire",r.publicScope.wire()).put("public_scope_sha256",r.publicScope.sha256)
            .put("profile_target_wire",r.target.wire()).put("target_sha256",r.target.sha256).put("display_name",r.displayName)
            .put("old_boot_count",r.oldBoot).put("current_boot_count",r.oldBoot).put("lease_expires_elapsed_ms",r.expires)
            .put("request_started_elapsed_ms",r.started).put("started_elapsed_ms",r.started+5).put("finished_elapsed_ms",r.started+40)
            .put("deadline_elapsed_ms",r.deadline).put("current_controller",r.controller()).put("before",before).put("after",after)
            .put("current_absence_verified",false).put("current_live_absence_verified",true)
            .put("retained_recent_history_origin",r.retainedLive.evidence()).put("recent_history_removed",false)
            .put("same_app_launch_admitted",false).put("current_owned_absence_verified",true).put("target_recents_absent",false)
            .put("recovery_interval_physical_unchanged",true).put("foreign_dormant_history_preserved",true)
            .put("cleanup_known",false).put("automatic_resume",false).put("broker_release_response",false)
            .put("business_steps",r.steps).put("model_requests",r.modelRequests).put("model_generation",JSONObject.NULL)
            .put("historical_model_exit_verified",false).put("historical_broker_release_observed",false)
            .put("business_dispatch_absent_in_original_receipts",true).put("recorded_owned_identity",r.recordedOwnedIdentity())
            .put("rewrites_business_outcome",false).put("acknowledges_control_session",false)
            .put("original_history_refusal",r.originalHistoryRefusal()).put("historical_broker_process",r.historicalBrokerProcess());
    }
    static void freshCases(PublicProfileBusinessAbsenceRecovery.Request r,String raw,JSONObject parsed,String activities)throws Exception{
        JSONObject current=proof(r,raw,parsed);long now=r.started+41;
        accept("complete fresh validator over HOST after-retirement ports and exact captured Recents",()->{
            JSONObject verified=RetainedLiveRecovery.validate(current,r,now,r.oldBoot);
            check(Boolean.TRUE.equals(verified.get("current_live_absence_verified")),"typed mode accepted");
            for(String key:new String[]{"cleanup_known","current_absence_verified","same_app_launch_admitted","recent_history_removed","rewrites_business_outcome"})
                check(Boolean.FALSE.equals(verified.get(key)),"fresh contract still excludes "+key);
        });
        reject("exact target dormant Recents still veto full absence","PUBLIC_HISTORY_TARGET_RECENT_PRESENT",()->
            PublicProfileRecentHistory.currentPhysicalAbsence(raw,activities,r.target,now,now+1000,()->now));
        JSONObject rootPresent=copy(current);JSONObject live=rootPresent.getJSONObject("after").getJSONObject("live");
        live.getJSONArray("all_task_ids").put(r.ownedRootTaskId);live.put("root_count",live.getInt("root_count")+1);
        reject("actual unreleased empty root would still block","PUBLIC_POSTLAUNCH_OWNED_ID_REUSED",()->RetainedLiveRecovery.validate(rootPresent,r,now,r.oldBoot));
        JSONObject oldProcess=copy(current);oldProcess.getJSONObject("after").getJSONObject("process").put("old_creator_absent",false);
        reject("old broker must actually exit","PUBLIC_RECOVERY_PROCESS_SAMPLE",()->RetainedLiveRecovery.validate(oldProcess,r,now,r.oldBoot));
        JSONObject display=copy(current);display.getJSONObject("after").getJSONObject("displays").put("recorded_id_absent",false);
        reject("old display must actually disappear","PUBLIC_POSTLAUNCH_DISPLAY_ID_REUSED",()->RetainedLiveRecovery.validate(display,r,now,r.oldBoot));
        JSONObject foreign=copy(current);JSONObject occupied=foreign.getJSONObject("after").getJSONObject("live");
        occupied.getJSONArray("all_task_ids").put(1000076);occupied.put("leaf_count",occupied.getInt("leaf_count")+1);
        reject("protected old target may not become live","PRESERVED_RECOVERY_OLD_ID_BECAME_LIVE",()->RetainedLiveRecovery.validate(foreign,r,now,r.oldBoot));
        JSONObject moved=copy(current);moved.getJSONObject("after").getJSONObject("physical").put("0",repeat('f'));
        reject("physical identity must stay unchanged","BUSINESS_DOUBLE_SAMPLE",()->RetainedLiveRecovery.validate(moved,r,now,r.oldBoot));
        JSONObject launch=copy(current);launch.put("same_app_launch_admitted",true);
        reject("fresh live proof cannot authorize same-App launch","BUSINESS_EXPECTED_FALSE_same_app_launch_admitted",()->RetainedLiveRecovery.validate(launch,r,now,r.oldBoot));
        JSONObject cleanup=copy(current);cleanup.put("cleanup_known",true);
        reject("preserved target cannot be called full cleanup","BUSINESS_EXPECTED_FALSE_cleanup_known",()->RetainedLiveRecovery.validate(cleanup,r,now,r.oldBoot));
    }

    public static void main(String[] args)throws Exception{
        boolean current="candidate191".equals(args[0]);check(current||"pre-live".equals(args[0]),"mode");
        Fixture f=new Fixture(Paths.get(args[2]),Paths.get(args[3]),Paths.get(args[4]));
        String raw=new String(Files.readAllBytes(Paths.get(args[5])),StandardCharsets.UTF_8);
        JSONObject parsed=new JSONObject(new String(Files.readAllBytes(Paths.get(args[6])),StandardCharsets.UTF_8));
        Live live=new Live(f);live.started=replayClock(f,raw);
        accept("production requireReply accepts normative preserved attempt.v3",()->RetainedLiveRecovery.requireReply(live.reply,live.asked,live.prior));
        if(!current){
            reject("old origin rejects reachable live-only continuation","PREPARATION_PERMISSION_EXIT_MODE",()->live.request());
        }else{
            PublicProfileBusinessAbsenceRecovery.Request r=live.request();
            accept("full claim to private Scope binds",()->{
                check(r.manifest.liveOnly&&r.retainedLive!=null&&r.retainedLive.preservesTargetHistory(),"actual production private typed Scope");
                check(RetainedLiveRecovery.PRESERVED_SCHEMA.equals(r.proofSchema()),"separate retained live schema");
                JSONObject e=r.retainedLive.evidence();
                for(String k:new String[]{"cleanup_known","historical_failure_rewritten","current_absence_proven_by_origin",
                        "serialized_identity_grants_mutation_authority","same_app_launch_admitted"})
                    check(Boolean.FALSE.equals(e.get(k)),"no authority "+k);
                check(!f.result.getBoolean("cleanup_known")&&"blocked".equals(f.result.getString("status")),"old failure remains unknown");
                check(e.getJSONObject("preserved_target_history").getJSONArray("preserved_target_dormant_records").length()==3,"three exact original target records retained");
            });
            freshCases(r,raw,parsed,new String(Files.readAllBytes(Paths.get(args[7])),StandardCharsets.UTF_8));
            reject("full-absence validator refuses live-only mode","BUSINESS_FULL_ABSENCE_MODE_REQUIRED",()->PublicProfileBusinessAbsenceRecovery.validate(new JSONObject(),r,r.started,r.oldBoot));
            reject("typed archived Scope cannot replace fresh proof",null,()->RetainedLiveRecovery.validate(new JSONObject(),r,r.started,r.oldBoot));
            reject("asserted current flags cannot replace fresh proof",null,()->RetainedLiveRecovery.validate(
                new JSONObject().put("current_live_absence_verified",true).put("current_owned_absence_verified",true),r,r.started,r.oldBoot));
            Live missing=new Live(f);Map<String,byte[]> incomplete=missing.files();incomplete.remove(missing.cp);
            reject("missing durable claim","BUSINESS_INPUT_MISSING",()->missing.request(incomplete));
            negative(f,"claim generation mismatch","LIVE_RECOVERY_CLAIM_BINDING",x->x.claim.put("generation","44444444-4444-4444-8444-444444444444"));
            negative(f,"claim token mismatch","LIVE_RECOVERY_CLAIM_BINDING",x->x.claim.put("token_sha256",repeat('f')));
            negative(f,"claim journal mismatch","LIVE_RECOVERY_CLAIM_BINDING",x->x.claim.put("journal_sha256",repeat('f')));
            negative(f,"socket peer UID is not root","LIVE_RECOVERY_AUTHENTICATED_CLIENT",x->x.client.put("socket_peer_uid",f.uid));
            negative(f,"socket peer PID missing","LIVE_RECOVERY_AUTHENTICATED_CLIENT",x->x.client.put("socket_peer_pid",0));
            negative(f,"request was not attempted","LIVE_RECOVERY_EXPECTED_TRUE_request_bytes_attempted",x->x.client.put("request_bytes_attempted",false));
            negative(f,"request replay flag","LIVE_RECOVERY_EXPECTED_FALSE_request_replayed",x->x.client.put("request_replayed",true));
            negative(f,"unknown client failure","LIVE_RECOVERY_CLIENT_FAILURE",x->x.client.put("failure","UNKNOWN_FAILURE"));
            negative(f,"prior original archive mismatch","LIVE_RECOVERY_BEFORE_EFFECT_ARCHIVE",x->x.record.put("originals_sha256",repeat('f')));
            negative(f,"prior descriptor mismatch","LIVE_RECOVERY_OLD_INPUT_METADATA_CHANGED",x->{
                JSONObject d=x.oldManifest.getJSONObject("files").getJSONObject(f.prefix+"owner.json");d.put("bytes",d.getLong("bytes")+1);
            });
            negative(f,"prior manifest live-only recursion",null,x->x.oldManifest.put("schema",RetainedLiveRecovery.REQUEST_SCHEMA));
            negative(f,"wrong cleanup scope","LIVE_RECOVERY_REQUEST_IDENTITY",x->x.asked.put("display_scope_sha256",repeat('f')));
            negative(f,"cleanup ten-second budget extension","LIVE_RECOVERY_REQUEST_IDENTITY",x->x.asked.put("deadline_elapsed_ms",x.asked.getLong("deadline_elapsed_ms")+1));
            negative(f,"reply arrives at deadline","PRESERVED_RECOVERY_ATTEMPT_CLOCK",x->x.reply.put("finished_elapsed_ms",x.asked.getLong("deadline_elapsed_ms")));
            negative(f,"client receipt arrives at deadline","LIVE_RECOVERY_CLIENT_CLOCK",x->x.client.put("finished_elapsed_ms",x.asked.getLong("deadline_elapsed_ms")));
            negative(f,"current epoch precedes client receipt","LIVE_RECOVERY_CLIENT_CLOCK",x->x.started=x.client.getLong("finished_elapsed_ms")-1);
            negative(f,"same-App launch flag","LIVE_RECOVERY_EXPECTED_FALSE_same_app_launch_admitted",x->x.reply.getJSONObject("interval").put("same_app_launch_admitted",true));
            negative(f,"claims full target absence","LIVE_RECOVERY_EXPECTED_FALSE_target_recents_absent",x->x.reply.put("target_recents_absent",true));
            negative(f,"old business failure rewritten","LIVE_RECOVERY_EXPECTED_FALSE_old_failure_rewritten",x->x.reply.put("old_failure_rewritten",true));
            negative(f,"retained target records changed","PRESERVED_RECOVERY_ORIGINAL_ROWS_CHANGED",x->x.reply.getJSONObject("interval").getJSONObject("preserved_target_history")
                .getJSONArray("preserved_target_dormant_records").getJSONObject(0).put("full_uid",1010999));
            negative(f,"current dormant UID changed","PUBLIC_HISTORY_TERMINAL_RECORD_IDENTITY",x->x.reply.getJSONObject("interval").getJSONObject("preserved_target_history")
                .getJSONArray("current_preserved_target_dormant_records").getJSONObject(0).put("full_uid",1010999));
            negative(f,"current target record missing","PUBLIC_HISTORY_TERMINAL_MEMBERSHIP",x->x.reply.getJSONObject("interval").getJSONObject("preserved_target_history")
                .getJSONArray("current_preserved_target_dormant_records").remove(0));
            JSONObject v2=copy(f.terminal);history(v2).put("schema","hepta.public-profile-history-custody.v2");
            JSONObject response=copy(f.first);response.put("profile_cleanup",v2.get("profile_cleanup"));
            reject("v2 does not gain live-only mode","PREPARATION_PERMISSION_EXIT_LIVE_HISTORY_KIND",()->
                RetainedPreparationPermissionExitOrigin.bind(v2,response,true,f.target,f.generation,f.display,f.created,f.expires,f.started));
            reject("live proof wrong boot","BUSINESS_BOOT_TTL_OR_DEADLINE",()->RetainedLiveRecovery.validate(new JSONObject(),r,r.started,r.oldBoot+1));
        }
        for(Map.Entry<String,byte[]> e:f.originals.entrySet())check(f.hashes.get(e.getKey()).equals(ProfileIdentity.sha(e.getValue())),"11 actual originals unchanged");
        JSONObject result=new JSONObject().put("schema","hepta.permission-exit-preserved-live-host-test.v1").put("mode",args[0])
            .put("passed",true).put("cases",cases).put("assertions",assertions).put("results",results)
            .put("original_hashes",new JSONObject(f.hashes)).put("originals_unchanged",true).put("phone_operations",0)
            .put("current_absence_proved",false).put("actual_task",f.task)
            .put("fixture_scope","11 exact190 original files and exact captured Recents; derived HOST claim, peer, attempt.v3, clock, process/display absence and removal of owned root from live IDs; no actual cleanup executed");
        Files.write(Paths.get(args[1]),result.toString(2).getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
