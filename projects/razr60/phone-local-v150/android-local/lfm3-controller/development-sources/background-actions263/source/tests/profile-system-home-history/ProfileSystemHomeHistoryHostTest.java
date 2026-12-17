package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Synthetic public structural fixtures. Optional actual raw input stays outside
 * the source tree. Host clocks and target objects do not grant Android authority. */
public final class ProfileSystemHomeHistoryHostTest {
    private static int assertions;
    private static final List<String> cases=new ArrayList<String>();
    private interface Test {void run()throws Exception;}
    private static void check(boolean value,String reason){assertions++;if(!value)throw new AssertionError(reason);}
    private static void one(String name,Test test)throws Exception{test.run();cases.add(name);}
    private static void reject(String name,String raw,ProfileTarget target)throws Exception{
        one(name,()->{assertions++;try{PublicProfileRecentHistory.absence(raw,target);}
            catch(IllegalArgumentException expected){return;}throw new AssertionError("ambiguous history accepted: "+name);});
    }
    private static String repeat(char c){char[] v=new char[64];java.util.Arrays.fill(v,c);return new String(v);}
    private static ProfileTarget target(){return new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),
            1010777,ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/ctrip.android.view.SyntheticEntry",
            1779,Collections.singletonMap("base",repeat('a')),Collections.singleton(repeat('b')));}
    private static String app(int index,int task,int user,int appId,String pkg){
        int uid=user*100000+10000+appId;
        return "  * Recent #"+index+": Task{"+Integer.toHexString(task)+" #"+task+" type=standard A="+uid+":"+pkg+"}\n"+
            "    userId="+user+" effectiveUid=u"+user+"a"+appId+" mCallingUid=1000 mUserSetupComplete=true mCallingPackage=example.launcher mCallingFeatureId=null\n"+
            "    affinity="+uid+":"+pkg+"\n"+
            "    intent={flg=0x10000000 cmp="+pkg+"/.MainActivity}\n"+
            "    mActivityComponent="+pkg+"/.MainActivity\n"+
            "    autoRemoveRecents=false isPersistable=true activityType=1\n"+
            "    Activities=[]\n    taskId="+task+" rootTaskId="+task+"\n"+
            "    lastActiveTime=1000 (inactive for 10s)\n    lastDisplayId=0\n";
    }
    private static String home(){
        return "  * Recent #2: Task{abc123 #9003 type=home A=1001000:android nonResizable}\n"+
            "    userId=10 effectiveUid=u10s1000 mCallingUid=u10a222 mUserSetupComplete=false mCallingPackage=example.chat mCallingFeatureId=null\n"+
            "    affinity=1001000:android\n"+
            "    intent={act=android.intent.action.MAIN cat=[android.intent.category.HOME] flg=0x10800000 xflg=0x4 cmp=android/com.android.internal.app.ForwardIntentToParent}\n"+
            "    origActivity=android/com.android.internal.app.ForwardIntentToParent\n"+
            "    mActivityComponent=android/com.android.internal.app.IntentForwarderActivity\n"+
            "    autoRemoveRecents=false isPersistable=false activityType=2\n"+
            "    Activities=[]\n    taskId=9003 rootTaskId=9003\n"+
            "    hasChildPipActivity=false\n    mHasBeenVisible=true\n    isPerceptible=false\n"+
            "    lastActiveTime=1000 (inactive for 10s)\n    lastDisplayId=0\n";
    }
    private static String visible(int index,int id,int user,boolean hasTask,String intent,int display){
        return "  * RecentTaskInfo #"+index+": \n"+
            "    id="+id+" userId="+user+" hasTask="+hasTask+" lastActiveTime=1000\n"+
            "    baseIntent=Intent { "+intent+" }\n"+
            "    isExcluded=false activityType=standard windowingMode=fullscreen\n"+
            "    lastDisplayId="+display+"\n";
    }
    private static String raw(String systemHome,boolean visibleHome){
        return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"+
            "mRecentsUid=10020\nmRecentsComponent=ComponentInfo{example.launcher/example.launcher.Recents}\n"+
            "mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n"+
            "  Recent tasks:\n"+app(0,9001,0,42,"example.personal")+app(1,9002,10,222,"example.chat")+systemHome+
            "  Visible recent tasks (most recent first):\n"+
            visible(0,9001,0,false,"flg=0x10000000 cmp=example.personal/.MainActivity",0)+
            (visibleHome?visible(1,9003,10,true,"act=android.intent.action.MAIN cat=[android.intent.category.HOME] flg=0x10800000 cmp=android/com.android.internal.app.ForwardIntentToParent",0):"");
    }
    private static Map<String,Object> accepted(String raw,ProfileTarget target)throws Exception{
        PublicProfileRecentHistory.Snapshot s=PublicProfileRecentHistory.absence(raw,target);
        Map<String,Object> e=s.evidence();
        check(Boolean.TRUE.equals(e.get("target_absent")),"selected target remains absent");
        check(Boolean.FALSE.equals(e.get("serialized_task_ids_grant_authority")),"history grants no task authority");
        check(ProfileIdentity.sha(raw).equals(e.get("raw_sha256")),"complete raw history hash retained");
        check(((Number)e.get("history_record_count")).intValue()==PublicOwnGroupPhysicalFence.inspectRecents(raw).records.size(),"no row removed");
        return e;
    }
    private static void synthetic()throws Exception{
        ProfileTarget t=target();
        one("ordinary_foreign_application_history_unchanged",()->accepted(raw("",false),t));
        one("dormant_framework_profile_home_is_preserved_with_all_rows",()->{
            Map<String,Object> e=accepted(raw(home(),false),t);
            check(((List<?>)e.get("foreign_dormant_records")).size()+((List<?>)e.get("foreign_physical_records")).size()==2,"application and system home histories both preserved");
            check(Boolean.FALSE.equals(e.get("profile_empty")),"profile is not falsely called empty");
        });
        one("system_home_task_id_and_token_are_not_pinned",()->accepted(raw(home().replace("abc123","fed321").replace("9003","9876"),false),t));
        one("cover_display_history_is_observation_only",()->accepted(raw(home().replace("lastDisplayId=0","lastDisplayId=1"),false),t));
        reject("different_system_app_id",raw(home().replace("1001000","1001001").replace("u10s1000","u10s1001"),false),t);
        reject("base_component_is_not_framework_forward_alias",raw(home().replace("ForwardIntentToParent","OtherActivity"),false),t);
        reject("activity_component_is_not_framework_forwarder",raw(home().replace("IntentForwarderActivity","OtherActivity"),false),t);
        reject("standard_activity_is_not_system_home",raw(home().replace("type=home","type=standard").replace("activityType=2","activityType=1"),false),t);
        reject("home_type_field_disagrees",raw(home().replace("activityType=2","activityType=1"),false),t);
        reject("wrong_home_category",raw(home().replace("category.HOME","category.SECONDARY_HOME"),false),t);
        reject("wrong_intent_action",raw(home().replace("action.MAIN","action.VIEW"),false),t);
        reject("unexpected_intent_data",raw(home().replace(" xflg=0x4"," dat=https://example.invalid/ xflg=0x4"),false),t);
        reject("unexpected_intent_flags",raw(home().replace("0x10800000","0x10000000"),false),t);
        reject("root_task_identity_differs",raw(home().replace("rootTaskId=9003","rootTaskId=9004"),false),t);
        reject("affinity_identity_differs",raw(home().replace("    affinity=1001000:android","    affinity=1001000:other"),false),t);
        reject("unresolved_root_affinity",raw(home().replace("    affinity=1001000:android","    affinity=1001000:android\n    rootAffinity=1001000:other"),false),t);
        reject("active_framework_activity_is_not_dormant",raw(home().replace("Activities=[]","Activities=[ActivityRecord{123abc u10 android/com.android.internal.app.IntentForwarderActivity t9003}]"),false),t);
        reject("visible_home_is_not_dormant",raw(home(),true),t);
        reject("pip_activity_is_not_dormant",raw(home().replace("hasChildPipActivity=false","hasChildPipActivity=true"),false),t);
        reject("perceptible_home_is_not_dormant",raw(home().replace("isPerceptible=false","isPerceptible=true"),false),t);
        reject("virtual_display_history_cannot_use_physical_home_rule",raw(home().replace("lastDisplayId=0","lastDisplayId=75"),false),t);
        reject("selected_package_hint_still_vetoes_foreign_history",raw(home().replace("mCallingPackage=example.chat","mCallingPackage=ctrip.android.view"),false),t);
        reject("selected_uid_hint_still_vetoes_foreign_history",raw(home().replace("mCallingUid=u10a222","mCallingUid=u10a777"),false),t);
        reject("duplicate_role_field_is_ambiguous",raw(home().replace("    origActivity=android/com.android.internal.app.ForwardIntentToParent","    origActivity=android/com.android.internal.app.ForwardIntentToParent\n    origActivity=android/com.android.internal.app.ForwardIntentToParent"),false),t);
        reject("conflicting_duplicate_perceptibility_is_ambiguous",raw(home().replace("    isPerceptible=false","    isPerceptible=false\n    isPerceptible=true"),false),t);
        reject("conflicting_duplicate_pip_is_ambiguous",raw(home().replace("    hasChildPipActivity=false","    hasChildPipActivity=false\n    hasChildPipActivity=true"),false),t);
        reject("missing_activity_state_is_ambiguous",raw(home().replace("    isPerceptible=false\n",""),false),t);
        one("history_comparison_does_not_discard_system_home_changes",()->{
            PublicProfileRecentHistory.Snapshot a=PublicProfileRecentHistory.absence(raw(home(),false),t);
            PublicProfileRecentHistory.Snapshot b=PublicProfileRecentHistory.absence(raw(home().replace("mHasBeenVisible=true","mHasBeenVisible=false"),false),t);
            assertions++;try{a.requireSame(b);throw new AssertionError("system home row disappeared from comparison");}
            catch(IllegalArgumentException expected){check("PUBLIC_HISTORY_CHANGED".equals(expected.getMessage()),"complete stable body still compared");}
        });
    }
    private static Map<String,Object> actual(String marker,String recents,String activities,String expected)throws Exception{
        JSONObject m=new JSONObject(new String(Files.readAllBytes(Paths.get(marker)),StandardCharsets.UTF_8));
        ProfileTarget target=ProfileTarget.fromWire(m.getString("profile_target_wire"));
        String r=new String(Files.readAllBytes(Paths.get(recents)),StandardCharsets.UTF_8);
        String a=new String(Files.readAllBytes(Paths.get(activities)),StandardCharsets.UTF_8);
        if(expected!=null){
            try{PublicProfileRecentHistory.currentPhysicalAbsence(r,a,target,1000,6000,()->1000L);}
            catch(IllegalArgumentException rejected){
                check(expected.equals(rejected.getMessage()),"exact original error reproduced");
                return Collections.<String,Object>singletonMap("observed_expected_error",rejected.getMessage());
            }
            throw new AssertionError("original history rejection was not reproduced");
        }
        PublicProfileRecentHistory.Snapshot s=PublicProfileRecentHistory.currentPhysicalAbsence(r,a,target,1000,6000,()->1000L);
        Map<String,Object> e=s.evidence();
        check(ProfileIdentity.sha(r).equals(e.get("raw_sha256")),"complete actual recents retained byte-for-byte");
        check(((Number)e.get("history_record_count")).intValue()==PublicOwnGroupPhysicalFence.inspectRecents(r).records.size(),"all actual foreign/profile records retained");
        check(Boolean.FALSE.equals(e.get("serialized_task_ids_grant_authority")),"actual raw fixture grants no authority");
        java.util.LinkedHashMap<String,Object> result=new java.util.LinkedHashMap<String,Object>();
        for(String key:java.util.Arrays.asList("raw_sha256","raw_bytes","history_record_count","target_absent","serialized_task_ids_grant_authority"))result.put(key,e.get(key));
        result.put("activities_sha256",ProfileIdentity.sha(a));result.put("synthetic_host_read_clock",true);
        result.put("foreign_dormant_count",((List<?>)e.get("foreign_dormant_records")).size());
        result.put("foreign_physical_count",((List<?>)e.get("foreign_physical_records")).size());
        return result;
    }
    public static void main(String[] args)throws Exception{
        Map<String,Object> actual=null;
        if(args.length>1){check("actual".equals(args[1])&&(args.length==5||args.length==6),"explicit actual fixture mode");
            actual=actual(args[2],args[3],args[4],args.length==6?args[5]:null);cases.add("complete_actual_raw_history");}
        else synthetic();
        JSONObject out=new JSONObject().put("schema","hepta.profile-system-home-history-host.v1").put("passed",true)
                .put("case_count",cases.size()).put("case_names",cases).put("assertions",assertions)
                .put("phone_operations",0).put("android_runtime",false).put("model_executed",false)
                .put("business_verified",false).put("cleanup_granted",false);
        if(actual!=null)out.put("actual_raw_assessment",actual);
        Files.write(Paths.get(args[0]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(out.toString());
    }
}
