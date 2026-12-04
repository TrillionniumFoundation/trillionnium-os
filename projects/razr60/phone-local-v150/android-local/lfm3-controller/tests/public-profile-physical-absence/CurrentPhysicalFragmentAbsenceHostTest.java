package org.trillionnium.hepta.background;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.UnaryOperator;
import org.json.JSONArray;
import org.json.JSONObject;

/** Fully synthetic dumps and clocks; no device records, identity, or UI data. */
public final class CurrentPhysicalFragmentAbsenceHostTest {
    private static final long START=1000000,DEADLINE=START+7000;
    private static final JSONArray cases=new JSONArray();
    private static int checks;
    private static String activities,recents,windows;
    private static ProfileTarget target;
    private interface Work {void run()throws Exception;}
    private CurrentPhysicalFragmentAbsenceHostTest(){}
    private static void yes(boolean value){checks++;if(!value)throw new AssertionError("physical fragment expectation");}
    private static void pass(String name,Work work)throws Exception{work.run();cases.put(new JSONObject().put("case",name).put("passed",true));}
    private static void no(String name,String code,Work work)throws Exception{
        try{work.run();}catch(Exception expected){
            yes(code==null||code.equals(expected.getMessage()));
            cases.put(new JSONObject().put("case",name).put("passed",true).put("refusal",expected.getMessage()));return;
        }
        throw new AssertionError("accepted "+name);
    }
    private static String one(String raw,String from,String to){
        int at=raw.indexOf(from);yes(at>=0&&raw.indexOf(from,at+from.length())<0);return raw.substring(0,at)+to+raw.substring(at+from.length());
    }
    private static String foreignRecord(UnaryOperator<String> edit){
        int begin=recents.indexOf("  * Recent #0: Task{aa #100 "),end=recents.indexOf("  Visible recent tasks",begin);
        yes(begin>=0&&end>begin);return recents.substring(0,begin)+edit.apply(recents.substring(begin,end))+recents.substring(end);
    }
    private static LongSupplier ticks(long... values){
        return new LongSupplier(){int index;public long getAsLong(){if(index>=values.length)throw new AssertionError("unexpected clock read");return values[index++];}};
    }
    private static PublicProfileRecentHistory.Snapshot current(String r,String a,LongSupplier clock)throws Exception{
        return PublicProfileRecentHistory.currentPhysicalAbsence(r,a,target,START,DEADLINE,clock);
    }
    private static PublicProfileRecentHistory.Snapshot current(String r,String a)throws Exception{return current(r,a,()->START+20);}
    private static JSONObject evidence(PublicProfileRecentHistory.Snapshot value){return new JSONObject(value.evidence());}
    private static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> facts(){
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> values=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        // Synthetic physical displays; these values identify no actual device.
        values.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:100",1,1,0,1000,2000));
        values.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:101",1,1,0,800,1000));return values;
    }
    private static String fragment(String fragment,String activity,String component,boolean root){
        return "    * TaskFragment{"+fragment+" mode=fullscreen organizerUid=1010002 organizerProc=com.example.foreign}\n"
            +"      * Hist #0: ActivityRecord{"+activity+" u10 com.example.foreign/"+component+" t100}\n"
            +"        packageName=com.example.foreign processName=com.example.foreign\n"
            +"        app=ProcessRecord{bb 1234:com.example.foreign/u10a2}\n"
            +"        taskAffinity=1010002:com.example.foreign\n"
            +"        mActivityComponent=com.example.foreign/"+component+"\n"
            +"        rootOfTask="+root+" task=Task{aa #100 type=standard A=1010002:com.example.foreign}\n"
            +"        dataDir=/data/user/10/com.example.foreign\n";
    }
    private static String activityFixture(){
        return "ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\n"
            +"Display #0 (activities from top to bottom):\n"
            +"  * Task{aa #100 type=standard A=1010002:com.example.foreign U=10 mode=fullscreen sz=2}\n"
            +fragment("f2","a2",".Detail",false)+fragment("f1","a1",".Main",true)
            +"Display #1 (activities from top to bottom):\nActivityTaskSupervisor state:\n";
    }
    private static String recentFixture(){
        return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\nmRecentsUid=1000\n"
            +"mRecentsComponent=ComponentInfo{com.example.recents/.Main}\nmFreezeTaskListReordering=false\n"
            +"mFreezeTaskListReorderingPendingTimeout=false\nmHiddenTasks=[]\n  Recent tasks:\n"
            +"  * Recent #0: Task{aa #100 type=standard A=1010002:com.example.foreign}\n"
            +"    userId=10 effectiveUid=1010002 mCallingUid=2000 mCallingPackage=com.android.shell\n"
            +"    taskId=100 rootTaskId=100\n    affinity=1010002:com.example.foreign\n"
            +"    intent={flg=0x10000000 cmp=com.example.foreign/.Main}\n    mActivityComponent=com.example.foreign/.Main\n"
            +"    Activities=[TaskFragment{f1 mode=fullscreen}, TaskFragment{f2 mode=fullscreen}]\n"
            +"    mRootProcess=ProcessRecord{bb 1234:com.example.foreign/u10a2}\n"
            +"    lastActiveTime=2000 (inactive for 0s)\n    lastDisplayId=0\n"
            +"  Visible recent tasks (most recent first):\n  * RecentTaskInfo #0:\n"
            +"    id=100 userId=10 hasTask=true lastActiveTime=2000\n"
            +"    baseIntent=Intent { flg=0x10000000 cmp=com.example.foreign/.Main }\n"
            +"    isExcluded=false displayId=0\n    lastDisplayId=0\n";
    }
    private static String windowFixture(){
        return "WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)\n"
            +"  Display: mDisplayId=0\n  mCurrentFocus=Window{c1 u10 com.example.foreign/com.example.foreign.Detail}\n"
            +"  mFocusedApp=ActivityRecord{a2 u10 com.example.foreign/.Detail t100}\n"
            +"  mInputMethodWindow=null\n  mImeInputTarget=null\n  mImeLayeringTarget=null\n  mImeControlTarget=null\n"
            +"  Display: mDisplayId=1\n  mCurrentFocus=null\n  mFocusedApp=null\n";
    }
    private static String legacy(){
        return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\nmRecentsUid=1000\n"
            +"mRecentsComponent=ComponentInfo{com.example.recents/.Main}\nmFreezeTaskListReordering=false\n"
            +"mFreezeTaskListReorderingPendingTimeout=false\nmHiddenTasks=[]\n  Recent tasks:\n"
            +"  * Recent #0: Task{ab #100 type=standard A=10367:ctrip.android.view}\n"
            +"    userId=0 effectiveUid=10367 mCallingUid=10367\n    taskId=100 rootTaskId=100\n"
            +"    affinity=10367:ctrip.android.view\n    intent={flg=0x10000000 cmp=ctrip.android.view/.Main}\n"
            +"    mActivityComponent=ctrip.android.view/.Main\n    Activities=[]\n"
            +"    lastActiveTime=2000 (inactive for 0s)\n    lastDisplayId=0\n"
            +"  Visible recent tasks (most recent first):\n  * RecentTaskInfo #0:\n"
            +"    id=100 userId=0 hasTask=false lastActiveTime=2000\n"
            +"    baseIntent=Intent { flg=0x10000000 cmp=ctrip.android.view/.Main }\n"
            +"    isExcluded=false displayId=0\n    lastDisplayId=0\n";
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=0)throw new IllegalArgumentException("synthetic test accepts no external data");
        String hash=String.format("%064d",0);
        target=new ProfileTarget(new ProfileIdentity(10,77,0,ProfileIdentity.MANAGED),1010001,
                ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/"+ProfileTarget.CTRIP+".Main",1,
                java.util.Collections.singletonMap("base",hash),java.util.Collections.singleton(hash));
        activities=activityFixture();recents=recentFixture();windows=windowFixture();
        no("unchanged_plain_absence_requires_fragment_proof","TARGET_FOREGROUND_FRAGMENT_PROOF_REQUIRED",
                ()->PublicProfileRecentHistory.absence(recents,target));
        pass("synthetic_foreign_user10_fragments_are_fully_joined",()->{
            JSONObject value=evidence(current(recents,activities));
            yes(value.getBoolean("complete")&&value.getBoolean("target_absent")&&!value.getBoolean("profile_empty"));
            yes(!value.getBoolean("serialized_task_ids_grant_authority")&&value.getInt("target_full_uid")==1010001);
            JSONObject proof=value.getJSONObject("fragment_activity_read");
            yes(proof.getString("target_sha256").equals(target.sha256)&&proof.getInt("target_full_uid")==1010001);
            yes(proof.getString("raw_sha256").equals(ProfileIdentity.sha(activities))&&proof.getString("recents_sha256").equals(ProfileIdentity.sha(recents)));
            yes(proof.getLong("read_started_elapsed_ms")==START&&proof.getLong("operation_deadline_elapsed_ms")==DEADLINE);
            yes(!proof.getBoolean("serialized_task_ids_grant_authority"));
            boolean found=false;JSONArray foreign=value.getJSONArray("foreign_physical_records");
            for(int i=0;i<foreign.length();i++){JSONObject row=foreign.getJSONObject(i);if(row.getInt("task_id")==100){found=true;yes(row.getInt("user_id")==10&&row.getInt("full_uid")==1010002);}}
            yes(found);
        });
        pass("same_complete_activity_window_recent_physical_capture_executes",()->{
            current(recents,activities);
            Map<Integer,String> captured=PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,recents,facts(),target);
            yes(captured.size()==2&&ProfileIdentity.hash(captured.get(0))&&ProfileIdentity.hash(captured.get(1)));
        });
        pass("complete_fragment_evidence_replays_without_new_authority",()->{
            JSONObject value=evidence(current(recents,activities));PublicProfileRecentHistory.requireSameRecoveryEvidence(value,value,target,0);
        });
        no("target_uid_and_package_cannot_be_classified_foreign","PUBLIC_HISTORY_TARGET_RECENT_PRESENT",()->{
            String a=activities.replace("1010002","1010001").replace("u10a2","u10a1").replace("com.example.foreign","ctrip.android.view");
            String r=recents.replace("1010002","1010001").replace("u10a2","u10a1").replace("com.example.foreign","ctrip.android.view");
            current(r,a);
        });
        no("target_full_uid_hint_in_foreign_record_still_vetoes","PUBLIC_HISTORY_TARGET_RECENT_PRESENT",
                ()->current(foreignRecord(s->one(s,"mCallingUid=2000","mCallingUid=1010001")),activities));
        no("target_package_hint_in_foreign_record_still_vetoes","PUBLIC_HISTORY_TARGET_RECENT_PRESENT",
                ()->current(foreignRecord(s->one(s,"mCallingPackage=com.android.shell","mCallingPackage=ctrip.android.view")),activities));
        no("foreign_fragment_organizer_uid_must_match_process",null,
                ()->current(recents,activities.replace("organizerUid=1010002","organizerUid=1010003")));
        no("foreign_fragment_process_uid_must_match_organizer",null,
                ()->current(recents,activities.replace("/u10a2}","/u10a3}")));
        no("foreign_fragment_organizer_process_must_match_activity",null,
                ()->current(recents,activities.replace("organizerProc=com.example.foreign","organizerProc=com.example.other")));
        no("recent_parent_task_token_must_match",null,
                ()->current(foreignRecord(s->one(s,"Task{aa #100","Task{ab #100")),activities));
        no("recent_root_task_must_match",null,
                ()->current(foreignRecord(s->one(s,"rootTaskId=100","rootTaskId=101")),activities));
        no("recent_fragment_child_order_must_match",null,
                ()->current(foreignRecord(s->one(s,"TaskFragment{f1 mode=fullscreen}, TaskFragment{f2 mode=fullscreen}","TaskFragment{f2 mode=fullscreen}, TaskFragment{f1 mode=fullscreen}")),activities));
        no("recent_missing_fragment_must_not_be_ignored",null,
                ()->current(foreignRecord(s->one(s,"TaskFragment{f1 mode=fullscreen}, TaskFragment{f2 mode=fullscreen}","TaskFragment{f1 mode=fullscreen}")),activities));
        no("recent_unknown_fragment_token_must_not_be_ignored",null,
                ()->current(foreignRecord(s->one(s,"TaskFragment{f1 mode=fullscreen}","TaskFragment{deadbeef mode=fullscreen}")),activities));
        no("recent_nonphysical_display_cannot_be_inferred_physical",null,
                ()->current(foreignRecord(s->one(s,"lastDisplayId=0","lastDisplayId=7")),activities));
        no("fragment_activity_data_directory_user_must_match",null,
                ()->current(recents,activities.replace("/data/user/10/com.example.foreign","/data/user/11/com.example.foreign")));
        no("fragment_root_process_pid_must_match",null,
                ()->current(foreignRecord(s->one(s,"1234:com.example.foreign/u10a2","1235:com.example.foreign/u10a2")),activities));
        no("complete_activity_dump_required",null,()->current(recents,activities.substring(0,activities.indexOf("\nActivityTaskSupervisor state:\n"))));
        no("empty_activity_dump_refused",null,()->current(recents,""));
        no("missing_current_clock_refused","PUBLIC_HISTORY_PHYSICAL_READ_CONTEXT",()->current(recents,activities,null));
        no("read_started_after_deadline_refused","PUBLIC_HISTORY_PHYSICAL_READ_CONTEXT",
                ()->PublicProfileRecentHistory.currentPhysicalAbsence(recents,activities,target,START,START,()->START));
        no("read_started_negative_refused","PUBLIC_HISTORY_PHYSICAL_READ_CONTEXT",
                ()->PublicProfileRecentHistory.currentPhysicalAbsence(recents,activities,target,-1,DEADLINE,()->START));
        no("initial_read_clock_reversed_refused","PUBLIC_HISTORY_PHYSICAL_READ_STALE",()->current(recents,activities,()->START-1));
        no("exact_1500ms_boundary_refused","PUBLIC_HISTORY_PHYSICAL_READ_STALE",()->current(recents,activities,()->START+1500));
        no("operation_deadline_boundary_refused","PUBLIC_HISTORY_PHYSICAL_READ_STALE",
                ()->PublicProfileRecentHistory.currentPhysicalAbsence(recents,activities,target,START,START+20,()->START+20));
        no("proof_replay_must_finish_before_1500ms","PUBLIC_HISTORY_PHYSICAL_READ_STALE",
                ()->current(recents,activities,ticks(START+1,START+2,START+1500)));
        no("mid_read_clock_reversal_refused","PUBLIC_HISTORY_PHYSICAL_READ_STALE",
                ()->current(recents,activities,ticks(START+20,START+10,START+30)));
        no("final_read_clock_reversal_refused","PUBLIC_HISTORY_PHYSICAL_READ_STALE",
                ()->current(recents,activities,ticks(START+10,START+20,START+15)));
        no("proof_replay_must_finish_before_operation_deadline","PUBLIC_HISTORY_PHYSICAL_READ_STALE",
                ()->PublicProfileRecentHistory.currentPhysicalAbsence(recents,activities,target,START,START+100,ticks(START+1,START+2,START+100)));
        pass("1499ms_is_inside_original_fixed_read_budget",()->current(recents,activities,()->START+1499));
        pass("no_fragment_legacy_absence_evidence_is_unchanged",()->{
            JSONObject old=evidence(PublicProfileRecentHistory.absence(legacy(),target));JSONObject now=evidence(current(legacy(),activities));
            yes(PublicProfileBusinessAbsenceRecovery.same(old,now)&&!now.has("fragment_activity_read"));
        });
        no("no_fragment_final_clock_expiry_refused","PUBLIC_HISTORY_PHYSICAL_READ_STALE",
                ()->current(legacy(),activities,ticks(START+1,START+1500)));
        no("no_fragment_final_clock_reversal_refused","PUBLIC_HISTORY_PHYSICAL_READ_STALE",
                ()->current(legacy(),activities,ticks(START+10,START+9)));
        no("replayed_fragment_target_identity_change_refused",null,()->{
            JSONObject value=evidence(current(recents,activities));value.getJSONObject("fragment_activity_read").put("target_full_uid",1010002);
            PublicProfileRecentHistory.requireSameRecoveryEvidence(value,value,target,0);
        });
        no("replayed_fragment_recents_digest_change_refused",null,()->{
            JSONObject value=evidence(current(recents,activities));value.getJSONObject("fragment_activity_read").put("recents_sha256",String.format("%064d",0));
            PublicProfileRecentHistory.requireSameRecoveryEvidence(value,value,target,0);
        });
        JSONObject result=new JSONObject().put("schema","hepta.public-physical-fragment-absence-host.v1").put("passed",true)
                .put("case_count",cases.length()).put("assertions",checks).put("cases",cases).put("phone_operations",0)
                .put("all_inputs_synthetic",true).put("external_fixture_files",0)
                .put("clock_values_synthetic",true).put("android_binder_reader_executed",false)
                .put("actual_production_policies_executed",new JSONArray().put("PublicProfileRecentHistory.currentPhysicalAbsence").put("PublicOwnGroupPhysicalFence.captureBusinessRecovery"))
                .put("current_phone_absence_proven",false).put("new_task_admission_granted",false);
        System.out.println(result);
    }
}
