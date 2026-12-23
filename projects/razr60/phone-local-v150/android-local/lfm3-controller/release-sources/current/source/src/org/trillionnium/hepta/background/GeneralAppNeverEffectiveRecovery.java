package org.trillionnium.hepta.background;

import org.json.JSONObject;
import static org.trillionnium.hepta.background.GeneralAppNeverEffectiveOrigin.*;

/** A new proof for retiring an expired reservation that never reached listen
 * or create. It never says that pre-existing selected-app history is absent. */
public final class GeneralAppNeverEffectiveRecovery {
    public static final String SCHEMA="hepta.general-app-never-effective-reservation-recovery.v1";
    private GeneralAppNeverEffectiveRecovery(){}
    public static JSONObject requireRecovery(JSONObject p,GeneralAppContract.Lease lease,GeneralAppNeverEffectiveOrigin origin,
            String request,int boot,long started,long now)throws Exception{
        need(p!=null&&origin!=null&&lease!=null&&ProfileIdentity.uuid(request)&&started>=0&&now>=started,
                "GENERAL_NEVER_EFFECTIVE_PROOF_ARGUMENTS");
        GeneralAppContract.keys(p,"schema","request_id","task_id","generation","owner_uid","journal_sha256","target_sha256","scope_sha256",
                "current_boot_count","request_started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","never_effective_origin_sha256",
                "before","after","current_controller","physical_presentation_deltas","physical_device_identity_unchanged",
                "current_generation_resources_absent","selected_target_history_absence_claimed","original_cleanup_known",
                "reservation_may_retire","historical_cleanup_rewritten","automatic_resume","grants_action_authority");
        origin.requireLease(lease,boot,started);lease.requireExpired(boot,started);
        long finish=n(p,"finished_elapsed_ms"),deadline=Math.addExact(started,GeneralAppContract.LIMIT_MS);
        need(SCHEMA.equals(s(p,"schema"))&&request.equals(s(p,"request_id"))&&lease.task.equals(s(p,"task_id"))
                &&lease.generation.equals(s(p,"generation"))&&n(p,"owner_uid")==lease.ownerUid
                &&lease.journalSha256.equals(s(p,"journal_sha256"))&&lease.target.sha256.equals(s(p,"target_sha256"))
                &&lease.scope.sha256.equals(s(p,"scope_sha256"))&&origin.sha256.equals(s(p,"never_effective_origin_sha256")),
                "GENERAL_NEVER_EFFECTIVE_PROOF_DOMAIN");
        need(n(p,"current_boot_count")==boot&&n(p,"request_started_elapsed_ms")==started&&n(p,"deadline_elapsed_ms")==deadline
                &&finish>=started&&finish<=now&&now<deadline,"GENERAL_NEVER_EFFECTIVE_PROOF_CLOCK");
        for(String k:new String[]{"physical_device_identity_unchanged","current_generation_resources_absent","reservation_may_retire"})flag(p,k,true);
        for(String k:new String[]{"selected_target_history_absence_claimed","original_cleanup_known","historical_cleanup_rewritten","automatic_resume","grants_action_authority"})flag(p,k,false);
        PublicProfileAbsenceRecovery.requireController(p.getJSONObject("current_controller"),lease.ownerUid);
        JSONObject a=p.getJSONObject("before"),b=p.getJSONObject("after");
        JSONObject ah=sample(a,lease,origin,started,finish),bh=sample(b,lease,origin,started,finish);
        need(n(a,"finished_elapsed_ms")<=n(b,"started_elapsed_ms"),"GENERAL_NEVER_EFFECTIVE_SAMPLE_ORDER");
        JSONObject ap=a.getJSONObject("processes"),bp=b.getJSONObject("processes");
        need(n(ap,"finished_elapsed_ms")<=n(bp,"started_elapsed_ms")&&n(ap,"self_pid")==n(bp,"self_pid")
                &&n(ap,"self_start_ticks")==n(bp,"self_start_ticks"),"GENERAL_NEVER_EFFECTIVE_PROCESS_BRACKET");
        need(same(a.getJSONObject("physical"),b.getJSONObject("physical")),"GENERAL_NEVER_EFFECTIVE_PHYSICAL_IDENTITY_CHANGED");
        GeneralAppPhysicalObservation.requireBetween(p.getJSONObject("physical_presentation_deltas"),
                a.getJSONObject("observation").getJSONObject("physical_observation"),b.getJSONObject("observation").getJSONObject("physical_observation"));
        need(same(ah,bh),"GENERAL_NEVER_EFFECTIVE_HISTORY_NOT_PRESERVED");
        return new JSONObject(p.toString());
    }
    private static JSONObject sample(JSONObject sample,GeneralAppContract.Lease lease,GeneralAppNeverEffectiveOrigin origin,
            long started,long finish)throws Exception{
        GeneralAppContract.keys(sample,"started_elapsed_ms","finished_elapsed_ms","processes","displays_before","displays_after",
                "physical","observation","preserved_history","model_workers_absent","model_task_id");
        long begin=n(sample,"started_elapsed_ms"),end=n(sample,"finished_elapsed_ms");
        need(begin>=started&&end>=begin&&end<=finish&&lease.task.equals(s(sample,"model_task_id")),"GENERAL_NEVER_EFFECTIVE_SAMPLE_CLOCK");
        flag(sample,"model_workers_absent",true);
        JSONObject p=sample.getJSONObject("processes");ProfilePrelaunchRecovery.processEvidenceKeys(p,false);
        flag(p,"complete",true);flag(p,"old_creator_absent",true);
        need(n(p,"started_elapsed_ms")>=begin&&n(p,"finished_elapsed_ms")>=n(p,"started_elapsed_ms")&&n(p,"finished_elapsed_ms")<=end
                &&n(p,"self_pid")>0&&n(p,"self_start_ticks")>0&&n(p,"process_count")>0&&n(p,"process_count")<=65536
                &&n(p,"inspected_count")>0&&n(p,"inspected_count")<=n(p,"process_count")&&ProfileIdentity.hash(s(p,"inventory_sha256")),
                "GENERAL_NEVER_EFFECTIVE_PROCESS_INCOMPLETE");
        for(String k:new String[]{"displays_before","displays_after"}){
            JSONObject d=sample.getJSONObject(k);GeneralAppContract.keys(d,"complete","include_disabled","count","exact_name_absent","recorded_id_absent","snapshot_sha256");
            for(String flag:new String[]{"complete","include_disabled","exact_name_absent","recorded_id_absent"})flag(d,flag,true);
            need(n(d,"count")>=2&&n(d,"count")<=256&&ProfileIdentity.hash(s(d,"snapshot_sha256")),"GENERAL_NEVER_EFFECTIVE_DISPLAY_INCOMPLETE");
        }
        JSONObject read=sample.getJSONObject("observation");
        need(n(read,"deadline_elapsed_ms")<=started+GeneralAppContract.LIMIT_MS,"GENERAL_NEVER_EFFECTIVE_READ_DEADLINE");
        GeneralAppPhysicalObservation.requireEvidence(read.getJSONObject("physical_observation"),sample.getJSONObject("physical"));
        JSONObject history=GeneralAppNeverEffectiveObservation.validate(read,lease,origin,begin,end);
        need(same(history,sample.getJSONObject("preserved_history")),"GENERAL_NEVER_EFFECTIVE_HISTORY_PROJECTION");return history;
    }
}
