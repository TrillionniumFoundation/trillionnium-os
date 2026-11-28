package org.trillionnium.hepta.local;

import java.util.*;
import org.json.*;
import static org.trillionnium.hepta.local.PublicProfileTerminalBridgeHostTest.*;

/** Real normal-close producer and strict consumer on the existing host IO ports. */
final class NormalCleanupPhaseHostTest {
    private NormalCleanupPhaseHostTest(){}
    private static Env normal(String name)throws Exception{
        Env e=new Env(name,true);e.normalPhase=true;return e;
    }
    private static void badPhase(String name,Change change)throws Exception{
        one(name,()->{try(Env e=normal(name)){
            e.closeValidated(true,null);need(e.cleanup.known,"actual normal cleanup must first be known");
            JSONObject original=new JSONObject(e.cleanup.evidence.toString());
            JSONObject changed=new JSONObject(original.toString());
            change.apply(changed.getJSONObject("profile_cleanup").getJSONObject("normal_cleanup_phase"));
            need(projected(new BackgroundSession.Cleanup(true,changed))==null,"malformed diagnostic crossed bridge");
            JSONObject response=new JSONObject(e.wireResponse.toString());
            change.apply(response.getJSONObject("profile_cleanup").getJSONObject("normal_cleanup_phase"));
            try{PublicProfileCleanupHostTest.checked(response,e.target,e.scope,e.background.generation,7,true);
                throw new AssertionError("original strict consumer accepted malformed phase");}
            catch(java.io.IOException expected){need(!expected.getMessage().isEmpty(),"actual strict refusal required");}
            intact(e.cleanup,original.toString());
        }});
    }
    static void run()throws Exception{
        one("normal_phase_old78_bridge_reproduces_terminal_refusal",()->{try(Env e=normal("phase-old78")){
            readyAndClose(e,true);String original=e.cleanup.evidence.toString();
            need(e.produced.length()==16&&e.cleanup.evidence.getJSONObject("profile_cleanup").length()==17,"actual normal producer/app shape");
            Map<String,Object> old=ControllerProfileCleanupFixture.beforeNormalPhase(e.cleanup);
            need(old==null,"exact old78 bridge must retain its actual refusal");
            Map<String,Object> terminal=e.terminal(old,false,0,true);
            need(!yes(terminal,"completion_verified")&&!yes(terminal,"profile_cleanup_bound_to_final_window"),"old78 terminal refusal absent");
            for(String key:Arrays.asList("same_final_native_result_snapshot","model_success_claim_verified","all_cleanup_known","background_released",
                    "scope_rechecked_after_worker_exit","installed_app_rechecked_after_cleanup","owner_rechecked","native_normal0_parent_session_bound"))
                need(yes(terminal,key),"old78 counterexample has another failure: "+key);
            intact(e.cleanup,original);samples.add(terminal);
        }});
        one("normal_phase_actual_producer_strict_consumer_and_terminal_complete",()->{try(Env e=normal("phase-current")){
            readyAndClose(e,true);String original=e.cleanup.evidence.toString();
            JSONObject proof=e.cleanup.evidence.getJSONObject("profile_cleanup"),phase=proof.getJSONObject("normal_cleanup_phase");
            need(phase.getBoolean("read_convergence_activated")&&!phase.getBoolean("failed"),"actual returned original leaf phase required");
            Map<String,Object> map=projected(e.cleanup);need(map!=null&&map.size()==14,"original fourteen-field terminal contract required");
            need(NativeAppSession.profileCleanupBound(e.target,e.window,map),"actual retained final leaf must bind");
            Map<String,Object> terminal=e.terminal(map,false,0,true);
            need(yes(terminal,"completion_verified")&&yes(terminal,"profile_cleanup_bound_to_final_window"),"actual full terminal did not consume normal cleanup");
            intact(e.cleanup,original);samples.add(terminal);
        }});
        badPhase("normal_phase_missing_required_field",p->p.remove("maximum_census_to_effect_age_ms"));
        badPhase("normal_phase_unknown_field",p->p.put("unknown",true));
        badPhase("normal_phase_wrong_schema",p->p.put("schema","unknown"));
        badPhase("normal_phase_changed_freshness_bound",p->p.put("maximum_census_to_effect_age_ms",1501));
        badPhase("normal_phase_untyped_convergence_flag",p->p.put("read_convergence_activated","true"));
        badPhase("normal_phase_untyped_failure_flag",p->p.put("failed","false"));
        badPhase("normal_phase_invalid_deadline",p->p.put("original_task_reads_deadline_elapsed_ms",0));
        badPhase("normal_phase_invalid_clock",p->p.put("leaf_effect_entered_elapsed_ms",-2));
        badPhase("normal_phase_cannot_restore_business_admission",p->p.put("business_admission_restored",true));
        badPhase("normal_phase_serialization_cannot_grant_authority",p->p.put("serialized_evidence_is_authority",true));
        one("normal_phase_missing_core_or_history_still_refused",()->{try(Env e=normal("phase-missing")){
            e.closeValidated(false,null);need(e.cleanup.known,"actual normal cleanup required");
            for(String key:Arrays.asList("display_absence_observed","public_foreign_recent_history","recents_absence_scope")){
                JSONObject raw=new JSONObject(e.cleanup.evidence.toString());raw.getJSONObject("profile_cleanup").remove(key);
                need(projected(new BackgroundSession.Cleanup(true,raw))==null,"missing original core/history field accepted: "+key);
            }
        }});
        one("normal_phase_final_task_parent_token_and_uid_remain_bound",()->{try(Env e=normal("phase-identity")){
            readyAndClose(e,true);Map<String,Object> map=projected(e.cleanup);need(map!=null,"normal projection required");
            for(String key:Arrays.asList("task_id","parent_task_id","task_token_id","full_uid")){
                JSONObject raw=new JSONObject(map);JSONObject row=raw.getJSONArray("owned_tasks").getJSONObject(0);
                row.put(key,"task_token_id".equals(key)?"00000000-0000-0000-0000-000000000000":Integer.valueOf(10367));
                need(!NativeAppSession.profileCleanupBound(e.target,e.window,raw.toMap()),"foreign final identity accepted: "+key);
            }
            Map<String,Object> terminal=e.terminal(map,true,0,true);
            need(yes(terminal,"profile_cleanup_bound_to_final_window")&&!yes(terminal,"completion_verified"),"normal phase bypassed cancellation");
        }});
        one("normal_phase_changed_history_remains_strictly_refused",()->{try(Env e=normal("phase-history")){
            e.completeQuery();e.closeValidated(true,r->r.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history")
                    .put("current_protected_history_sha256",hash("changed protected history")));
            need(e.actualConsumerRefusal!=null&&!e.cleanup.known,"actual history mismatch must retain unknown cleanup");
            need(projected(e.cleanup)==null,"unknown history cleanup crossed bridge");
            Map<String,Object> terminal=e.terminal(null,false,0,true);
            need(!yes(terminal,"completion_verified"),"history mismatch became terminal success");
        }});
    }
}
