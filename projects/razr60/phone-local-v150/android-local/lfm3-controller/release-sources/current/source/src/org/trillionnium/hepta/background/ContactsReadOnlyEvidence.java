package org.trillionnium.hepta.background;

import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Typed interpretation of the original broker reply. It creates no removal,
 * input, launch or recovery authority. The selected target remains Contacts;
 * each actually retained child keeps its own installed identity and full UID. */
public final class ContactsReadOnlyEvidence {
    private ContactsReadOnlyEvidence(){}
    private static void need(boolean b,String c)throws Exception{ExplicitReadOnlyContract.need(b,c);}
    private static long number(JSONObject v,String k)throws Exception{return ExplicitReadOnlyContract.number(v,k);}
    private static int integer(JSONObject v,String k)throws Exception{return ExplicitReadOnlyContract.integer(v,k);}
    public static Set<Integer> cleanup(JSONObject response,ContactsReadOnlyPlan plan,PublicOwnGroupPolicy.Scope scope,
            String generation,int display,boolean launched,long now)throws Exception{
        need(response!=null&&plan!=null&&scope!=null&&now>=0,"CONTACTS_CLEANUP_ARGUMENTS");
        ContactsReadOnlyPlan reply=ContactsReadOnlyPlan.fromEvidence(response.getJSONObject("readonly_launch_plan"),plan.selected);
        need(plan.sha256.equals(reply.sha256)&&plan.selected.wire().equals(response.getString("profile_target_wire"))
                &&Boolean.TRUE.equals(response.get("ok"))&&"RELEASED".equals(response.getString("state"))
                &&integer(response,"version")==BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION
                &&generation.equals(response.getString("generation"))&&display>1&&display==integer(response,"display_id")
                &&scope.generation.equals(generation)&&scope.targetSha256.equals(plan.selected.sha256)
                &&scope.targetUserId==10&&scope.sha256.equals(response.getString("display_scope_sha256"))
                &&Boolean.TRUE.equals(response.get("public_scope_admission_retired"))
                &&Boolean.TRUE.equals(response.get("public_scope_closing"))
                &&Boolean.TRUE.equals(response.get("profile_cleanup_known"))
                &&Boolean.FALSE.equals(response.get("profile_custody_retained")),"CONTACTS_CLEANUP_REPLY");
        JSONObject value=response.getJSONObject("profile_cleanup");
        ExplicitReadOnlyContract.keys(value,"schema","generation","display_id","target_sha256","user_id","user_serial","full_uid",
                "cleanup_known","live_tasks_absent","recents_tasks_absent","foreign_tasks_present","identity_unknown","readonly_launch_plan",
                "owned_tasks","public_foreign_recent_history","recents_absence_scope","launch_root","normal_cleanup_phase");
        String schema=value.getString("schema");boolean inherited="hepta.contacts-readonly-cleanup.v2".equals(schema);
        need((inherited||"hepta.contacts-readonly-cleanup.v1".equals(schema))&&generation.equals(value.getString("generation"))
                &&display==integer(value,"display_id")&&plan.selected.sha256.equals(value.getString("target_sha256"))
                &&integer(value,"user_id")==10&&number(value,"user_serial")==plan.selected.profile.serial
                &&integer(value,"full_uid")==plan.selected.fullUid
                &&plan.sha256.equals(ContactsReadOnlyPlan.fromEvidence(value.getJSONObject("readonly_launch_plan"),plan.selected).sha256)
                &&"declared_contacts_readonly_members_only_with_foreign_history_preserved".equals(value.getString("recents_absence_scope")),
                "CONTACTS_CLEANUP_IDENTITY");
        for(String key:new String[]{"cleanup_known","live_tasks_absent","recents_tasks_absent"})need(Boolean.TRUE.equals(value.get(key)),"CONTACTS_CLEANUP_ABSENCE");
        for(String key:new String[]{"foreign_tasks_present","identity_unknown"})need(Boolean.FALSE.equals(value.get(key)),"CONTACTS_CLEANUP_UNKNOWN");
        JSONObject launch=value.getJSONObject("launch_root");
        ExplicitReadOnlyContract.keys(launch,"root_task_id","registration_attempted","registration_call_returned","registration_server_readback",
                "windowing_modes","activity_types","preexisting_task_reparented");
        int root=integer(launch,"root_task_id");need(root>0&&Boolean.TRUE.equals(launch.get("registration_attempted"))
                &&Boolean.TRUE.equals(launch.get("registration_call_returned"))&&Boolean.FALSE.equals(launch.get("registration_server_readback"))
                &&Boolean.FALSE.equals(launch.get("preexisting_task_reparented")),"CONTACTS_LAUNCH_ROOT_PROOF");
        requireLaunchModes(launch.getJSONArray("windowing_modes"),inherited?new int[]{0,1}:new int[]{1});
        requireLaunchModes(launch.getJSONArray("activity_types"),new int[]{1});
        JSONArray tasks=value.getJSONArray("owned_tasks");need(tasks.length()<=2&&(!launched||tasks.length()>0),"CONTACTS_CLEANUP_TASK_BOUND");
        Set<Integer> ids=new HashSet<Integer>(),uids=new HashSet<Integer>(),owned=new HashSet<Integer>();Set<String> tokens=new HashSet<String>();owned.add(root);
        for(int n=0;n<tasks.length();n++){
            JSONObject task=tasks.getJSONObject(n);ExplicitReadOnlyContract.keys(task,"task_id","parent_task_id","task_token_id","user_id","user_serial",
                    "full_uid","member_target_sha256","component","live_absent","recents_absent");
            int id=integer(task,"task_id"),uid=integer(task,"full_uid");ProfileInstallation member=plan.member(uid,task.getString("component"));
            String token=task.getString("task_token_id");
            need(id>0&&id!=root&&integer(task,"parent_task_id")==root&&ids.add(id)&&uids.add(uid)&&tokens.add(token)&&ProfileIdentity.uuid(token)
                    &&integer(task,"user_id")==10&&number(task,"user_serial")==member.profile.serial
                    &&member.sha256.equals(task.getString("member_target_sha256"))
                    &&Boolean.TRUE.equals(task.get("live_absent"))&&Boolean.TRUE.equals(task.get("recents_absent")),"CONTACTS_CLEANUP_MEMBER");owned.add(id);
        }
        phase(value.getJSONObject("normal_cleanup_phase"),ids,scope,number(value.getJSONObject("public_foreign_recent_history"),"current_elapsed_ms"),now);
        return java.util.Collections.unmodifiableSet(owned);
    }
    private static void requireLaunchModes(JSONArray actual,int[] expected)throws Exception{
        need(actual.length()==expected.length,"CONTACTS_LAUNCH_ROOT_DOMAIN");
        for(int i=0;i<expected.length;i++)need((actual.get(i) instanceof Integer||actual.get(i) instanceof Long)
                &&((Number)actual.get(i)).longValue()==expected[i],"CONTACTS_LAUNCH_ROOT_DOMAIN");
    }
    private static void phase(JSONObject p,Set<Integer> ids,PublicOwnGroupPolicy.Scope scope,long observed,long now)throws Exception{
        ExplicitReadOnlyContract.keys(p,"schema","started_elapsed_ms","first_effect_deadline_elapsed_ms","fixed_total_deadline_elapsed_ms",
                "maximum_census_age_ms","last_sample_started_elapsed_ms","deadline_extended","member_effects","root_entered_elapsed_ms","root_returned_elapsed_ms",
                "display_entered_elapsed_ms","display_returned_elapsed_ms","request_replayed","grants_action_authority");
        long start=number(p,"started_elapsed_ms"),first=number(p,"first_effect_deadline_elapsed_ms"),total=number(p,"fixed_total_deadline_elapsed_ms");
        need("hepta.contacts-readonly-close.v1".equals(p.getString("schema"))&&start>=scope.createdElapsedMs&&start<scope.expiresElapsedMs
                &&first-start==1400&&total>=first&&total-start<=3000&&total<=scope.expiresElapsedMs-150
                &&number(p,"maximum_census_age_ms")==1500&&Boolean.FALSE.equals(p.get("deadline_extended"))
                &&Boolean.FALSE.equals(p.get("request_replayed"))&&Boolean.FALSE.equals(p.get("grants_action_authority")),"CONTACTS_CLOSE_BUDGET");
        JSONArray effects=p.getJSONArray("member_effects");Set<Integer> seen=new HashSet<Integer>();long firstReturned=-1,lastReturned=-1;
        for(int n=0;n<effects.length();n++){JSONObject e=effects.getJSONObject(n);ExplicitReadOnlyContract.keys(e,"task_id","entered_elapsed_ms","returned_elapsed_ms");
            int id=integer(e,"task_id");long entered=number(e,"entered_elapsed_ms"),returned=number(e,"returned_elapsed_ms");
            need(ids.contains(id)&&seen.add(id),"CONTACTS_CLOSE_MEMBER_EFFECT");
            if(entered==-1){need(returned==-1,"CONTACTS_CLOSE_UNKNOWN_EFFECT");continue;}
            need(entered>=start&&entered<first&&returned>=entered&&returned<first&&returned<=now
                    &&(lastReturned<0||entered>=lastReturned),"CONTACTS_CLOSE_EFFECT_ORDER");
            firstReturned=firstReturned<0?returned:firstReturned;lastReturned=returned;
        }
        need(seen.equals(ids),"CONTACTS_CLOSE_EFFECT_COVERAGE");long bound=firstReturned<0?first:total;
        long re=number(p,"root_entered_elapsed_ms"),rr=number(p,"root_returned_elapsed_ms"),de=number(p,"display_entered_elapsed_ms"),dr=number(p,"display_returned_elapsed_ms");
        long sampled=number(p,"last_sample_started_elapsed_ms");
        need(re>=start&&(lastReturned<0||re>=lastReturned)&&rr>=re&&rr<bound&&de>=rr&&dr>=de&&dr<bound
                &&sampled>=dr&&sampled<=observed&&observed-sampled<1500&&observed<bound&&observed<=now,"CONTACTS_CLOSE_FINAL_EFFECTS");
    }
}
