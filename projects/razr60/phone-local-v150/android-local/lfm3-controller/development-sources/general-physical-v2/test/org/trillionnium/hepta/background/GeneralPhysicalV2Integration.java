package org.trillionnium.hepta.background;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Host-only integration with actual production parsers, Main.liveEvidence and
 * the v2 Contract. IO frames and request metadata are explicitly synthetic.
 * No Android service, process census, recovery or resource action executes. */
public final class GeneralPhysicalV2Integration {
    static final long START=400000,DEADLINE=412000;
    static final int OWNER=20001,BOOT=7;
    static final String REQUEST="11111111-2222-3333-4444-555555555555";
    static final ProfileTarget TARGET=new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010367,
            ProfileTarget.CTRIP,"ctrip.android.view/ctrip.android.view.Home",1,
            Collections.singletonMap("base",repeat("a",64)),Collections.singleton(repeat("b",64)));
    static final List<String> PASSED=new ArrayList<String>();
    static int assertions;
    interface Work {void run()throws Exception;}
    static String repeat(String s,int n){return String.join("",Collections.nCopies(n,s));}
    static void yes(boolean value,String detail){assertions++;if(!value)throw new AssertionError(detail);}
    static void test(String name,Work work)throws Exception{work.run();PASSED.add(name);System.out.println("PASS "+name);}
    static void reject(String code,Work work)throws Exception{
        try{work.run();throw new AssertionError("accepted "+code);}
        catch(Exception e){Throwable t=e;while(t instanceof InvocationTargetException)t=((InvocationTargetException)t).getTargetException();
            yes(code.equals(t.getMessage()),"expected "+code+", got "+t);}
    }
    static String header(){return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"
            +"mRecentsUid=1000\nmRecentsComponent=ComponentInfo{com.example.recents/.Main}\n"
            +"mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n  Recent tasks:\n";}
    static String recent(int index,int task,int uid,int display,String token,String pkg,String activity){
        return "  * Recent #"+index+": Task{"+token+" #"+task+" type=standard A="+uid+":"+pkg+"}\n"
                +"    affinity="+uid+":"+pkg+"\n    userId=0 effectiveUid="+uid+" mCallingUid=0\n"
                +"    intent={act=android.intent.action.MAIN flg=0x10000000 cmp="+pkg+"/"+pkg+"."+activity+"}\n"
                +"    mActivityComponent="+pkg+"/"+pkg+"."+activity+"\n"
                +"    autoRemoveRecents=false isPersistable=true activityType=1\n"
                +"    Activities=[ActivityRecord{"+(display==0?"ab":"bb")+" u0 "+pkg+"/."+activity+" t"+task+"}]\n"
                +"    taskId="+task+" rootTaskId="+task+"\n    hasChildPipActivity=false\n    isPerceptible=false\n"
                +"    lastActiveTime=1000 (inactive for 5s)\n    lastDisplayId="+display+"\n";
    }
    static String activityTask(int task,int display,int uid,String token,String activity,String pkg,String screen){
        return "Display #"+display+" (activities from top to bottom):\n  * Task{"+token+" #"+task
                +" type=standard A="+uid+":"+pkg+" U=0 visible="+(display==0)+" mode=fullscreen sz=1}\n"
                +"    * Hist #0: ActivityRecord{"+activity+" u0 "+pkg+"/."+screen+" t"+task+"}\n";
    }
    static final class Frame {
        String raw,activities,windows; final String mainPackage,mainScreen;final int mainUid,mainTask;
        Frame(){this(ProfileTarget.CTRIP,"Home",10367);}
        Frame(String pkg,String screen,int uid){
            mainPackage=pkg;mainScreen=screen;mainUid=uid;mainTask=pkg.equals(ProfileTarget.CTRIP)?100:102;
            raw=header()+recent(0,mainTask,uid,0,"aa",pkg,screen)
                    +recent(1,101,10368,1,"ba","com.example.cover","Main");
            activities="ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\n"
                    +activityTask(mainTask,0,uid,"aa","ab",pkg,screen)
                    +activityTask(101,1,10368,"ba","bb","com.example.cover","Main")
                    +"\nActivityTaskSupervisor state:\n  SleepTokens=[]\n";
            windows="WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)\n"
                    +"  Display: mDisplayId=0\n  mCurrentFocus=Window{ad u0 "+pkg+"/"+pkg+"."+screen+"}\n"
                    +"  mFocusedApp=ActivityRecord{ab u0 "+pkg+"/."+screen+" t"+mainTask+"}\n  mImeInputTarget=null\n"
                    +"  Display: mDisplayId=1\n  mCurrentFocus=null\n  mFocusedApp=null\n";
        }
        ProfileTaskPolicy.Snapshot live()throws Exception{
            List<ProfileTaskPolicy.Root> roots=new ArrayList<ProfileTaskPolicy.Root>();
            String first=mainPackage+"/"+mainPackage+"."+mainScreen;
            roots.add(new ProfileTaskPolicy.Root(mainTask,0,0,1,true,first,first,new int[0],new int[0],new String[0],new int[0][]));
            String second="com.example.cover/com.example.cover.Main";
            roots.add(new ProfileTaskPolicy.Root(101,1,0,1,false,second,second,new int[0],new int[0],new String[0],new int[0][]));
            return new ProfileTaskPolicy.Snapshot(roots).withPhysicalActivityReader(deadline->activities);
        }
        PublicProfileRecentHistory.Snapshot absence(long start)throws Exception{
            return PublicProfileRecentHistory.currentPhysicalAbsence(raw,activities,TARGET,start,DEADLINE,()->start+5);
        }
        GeneralAppPhysicalObservation observation(Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> first,
                Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> last,long start)throws Exception{
            return GeneralAppPhysicalObservation.capture(activities,windows,raw,first,last,TARGET,absence(start));
        }
    }
    static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> facts(int state,int rotation,int width,int height){
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        out.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:0",1,state,rotation,width,height));
        out.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:1",1,1,0,1080,1272));return out;
    }
    static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> normal(){return facts(2,0,1224,2992);}
    static JSONObject physical(GeneralAppPhysicalObservation observation)throws Exception{
        Map<Integer,String> ids=observation.deviceIdentities();return new JSONObject().put("0",ids.get(0)).put("1",ids.get(1));
    }
    static JSONObject liveEvidence(ProfileTaskPolicy.Snapshot live)throws Exception{
        Method method=GeneralAppRecoveryMain.class.getDeclaredMethod("liveEvidence",ProfileTaskPolicy.Snapshot.class,ProfileInstallation.class);
        method.setAccessible(true);return (JSONObject)method.invoke(null,live,TARGET);
    }
    static GeneralAppContract.Lease lease()throws Exception{
        String task=repeat("5",32),generation="66666666-7777-8888-9999-000000000000";
        GeneralAppTaskIntent intent=GeneralAppTaskIntent.parse("Write a synthetic test note.");
        PublicOwnGroupPolicy.Scope scope=new PublicOwnGroupPolicy.Scope(task,intent.ownerSha256,generation,OWNER,TARGET,1000,301000,BOOT);
        JSONObject j=new JSONObject().put("schema",GeneralAppContract.SCHEMA).put("capability",GeneralAppTaskIntent.CAPABILITY)
                .put("task_id",task).put("generation",generation).put("owner_uid",OWNER).put("boot_count",BOOT)
                .put("created_elapsed_ms",1000).put("expires_elapsed_ms",301000)
                .put("choice_wire",GeneralAppTarget.known(TARGET).wire()).put("target_wire",TARGET.wire()).put("target_sha256",TARGET.sha256)
                .put("scope_wire",scope.wire()).put("scope_sha256",scope.sha256).put("state","CLEANUP_UNKNOWN")
                .put("spawn_attempted",true).put("launch_attempted",true).put("display_id",901).put("last_response",JSONObject.NULL)
                .put("retained_nonce_sha256",repeat("c",64)).put("owner_instruction",intent.owner)
                .put("owner_sha256",intent.ownerSha256).put("intent_sha256",intent.sha256).put("authorization_sha256",repeat("d",64))
                .put("model_begin_attempted",false).put("model_cleanup",JSONObject.NULL);
        return new GeneralAppContract.Lease(j.toString().getBytes(StandardCharsets.UTF_8),OWNER);
    }
    static JSONObject sample(Frame f,Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> first,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> last,long start,GeneralAppContract.Lease lease)throws Exception{
        ProfileTaskPolicy.Snapshot live=f.live();
        PublicProfileRecentHistory.Snapshot history=PublicProfileRecentHistory.currentAbsence(f.raw,TARGET,live,start,DEADLINE,()->start+5);
        GeneralAppPhysicalObservation observation=f.observation(first,last,start);
        JSONObject processes=new JSONObject().put("complete",true).put("old_creator_absent",true)
                .put("started_elapsed_ms",start).put("finished_elapsed_ms",start+15).put("self_pid",700).put("self_start_ticks",100)
                .put("process_count",2).put("inspected_count",2).put("inventory_sha256",repeat("e",64))
                .put("present_defunct_count",0).put("present_defunct_pids",new JSONArray()).put("present_defunct_are_absence",false);
        JSONObject displays=new JSONObject().put("complete",true).put("include_disabled",true).put("count",2)
                .put("exact_name_absent",true).put("recorded_id_absent",true).put("snapshot_sha256",repeat("f",64));
        return new JSONObject().put("started_elapsed_ms",start).put("finished_elapsed_ms",start+20)
                .put("processes",processes).put("displays",displays).put("physical",physical(observation))
                .put("physical_observation",observation.evidence()).put("live",liveEvidence(live))
                .put("recents",new JSONObject(history.evidence())).put("model_workers_absent",true).put("model_task_id",lease.task);
    }
    static JSONObject proof(GeneralAppContract.Lease lease,JSONObject first,JSONObject last)throws Exception{
        JSONObject controller=new JSONObject().put("schema","hepta.recovery-controller-installation.v1")
                .put("package","org.trillionnium.hepta.local").put("user_id",0).put("uid",OWNER)
                .put("source_path","/data/app/synthetic/base.apk").put("source_bytes",12345).put("source_sha256",repeat("a",64))
                .put("version_code",999).put("signer_sha256",new JSONArray().put(repeat("b",64)));
        return new JSONObject().put("schema",GeneralAppContract.RECOVERY_SCHEMA).put("request_id",REQUEST)
                .put("task_id",lease.task).put("generation",lease.generation).put("owner_uid",OWNER).put("journal_sha256",lease.journalSha256)
                .put("target_sha256",TARGET.sha256).put("scope_sha256",lease.scope.sha256).put("current_boot_count",BOOT)
                .put("request_started_elapsed_ms",START).put("finished_elapsed_ms",START+100).put("deadline_elapsed_ms",DEADLINE)
                .put("before",first).put("after",last).put("current_controller",controller)
                .put("current_absence_verified",true).put("physical_device_identity_unchanged",true)
                .put("historical_cleanup_rewritten",false).put("automatic_resume",false).put("grants_action_authority",false).put("cleanup_known",true)
                .put("physical_presentation_deltas",GeneralAppPhysicalObservation.between(first.getJSONObject("physical_observation"),last.getJSONObject("physical_observation")));
    }
    static JSONObject valid(Frame a,Frame b,Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> a0,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> a1,Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> b0,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> b1)throws Exception{
        GeneralAppContract.Lease lease=lease();JSONObject p=proof(lease,sample(a,a0,a1,START,lease),sample(b,b0,b1,START+50,lease));
        JSONObject out=GeneralAppContract.requireRecovery(p,lease,REQUEST,BOOT,START,START+110);
        yes("hepta.general-app-current-absence.v2".equals(out.getString("schema")),"v2 producer/consumer");
        yes(!out.getBoolean("grants_action_authority")&&!out.getBoolean("automatic_resume"),"no action authority");
        return p;
    }
    static JSONObject ordinary()throws Exception{return valid(new Frame(),new Frame(),normal(),normal(),normal(),normal());}
    public static void main(String[] args)throws Exception{
        yes(args.length==0,"no external paths or device arguments");
        test("rotation_in_read_through_v2_contract",()->{
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> turned=facts(2,1,2992,1224);
            JSONObject p=valid(new Frame(),new Frame(),normal(),turned,turned,turned);
            yes(p.getJSONObject("before").getJSONObject("physical_observation").getJSONObject("presentation_deltas")
                    .getJSONObject("0").getJSONObject("rotation").getInt("after")==1,"rotation retained");
        });
        test("fold_dimensions_between_samples_through_v2_contract",()->{
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> folded=facts(2,0,1224,1500);
            JSONObject p=valid(new Frame(),new Frame(),normal(),normal(),folded,folded);
            yes(p.getJSONObject("physical_presentation_deltas").getJSONObject("0").getJSONObject("height").getInt("after")==1500,"fold delta retained");
        });
        test("power_off_on_through_v2_contract",()->{
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> off=facts(1,0,1224,2992);
            valid(new Frame(),new Frame(),normal(),off,off,normal());
        });
        test("main_user_zero_navigates_to_different_app_and_uid",()->{
            Frame next=new Frame("com.example.browser","Main",10400);
            valid(new Frame(),next,normal(),normal(),normal(),normal());
        });
        test("stable_unique_id_change_refused",()->{
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> changed=normal();
            changed.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:9",1,2,0,1224,2992));
            reject("GENERAL_PHYSICAL_DEVICE_IDENTITY_CHANGED",()->new Frame().observation(normal(),changed,START));
        });
        test("map_id_rebind_and_type_change_refused",()->{
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> changed=normal();changed.put(0,changed.get(1));
            reject("GENERAL_PHYSICAL_DEVICE_CENSUS",()->new Frame().observation(normal(),changed,START));
            reject("PHYSICAL_DISPLAY_IDENTITY_INVALID",()->new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:0",5,2,0,1224,2992));
        });
        test("same_read_am_wm_activity_contradiction_refused",()->{
            Frame f=new Frame();f.windows=f.windows.replace("ActivityRecord{ab u0","ActivityRecord{ac u0");
            reject("PHYSICAL_OMITTED_PERSONAL_FOCUSED_APP_JOIN",()->f.observation(normal(),normal(),START));
        });
        test("virtual_target_task_rejected_by_actual_main_live_evidence",()->{
            List<ProfileTaskPolicy.Root> roots=new ArrayList<ProfileTaskPolicy.Root>(new Frame().live().roots);
            roots.add(new ProfileTaskPolicy.Root(9001,901,10,1,true,TARGET.component,TARGET.component,new int[0],new int[0],new String[0],new int[0][]));
            reject("PROFILE_ALREADY_HAS_ROOT_TASK",()->liveEvidence(new ProfileTaskPolicy.Snapshot(roots)));
        });
        test("strict_projection_keeps_original_presentation_semantics",()->{
            Frame f=new Frame();PublicProfileRecentHistory.Snapshot absence=f.absence(START);
            Map<Integer,String> a=PublicOwnGroupPhysicalFence.captureCurrentAbsence(f.activities,f.windows,f.raw,normal(),TARGET,absence);
            Map<Integer,String> b=PublicOwnGroupPhysicalFence.captureCurrentAbsence(f.activities,f.windows,f.raw,facts(2,1,2992,1224),TARGET,absence);
            yes(!a.equals(b),"original strict hashes still bind full presentation");
        });
        test("old_v1_shape_rejected_by_v2_consumer",()->{
            JSONObject p=ordinary();p.put("schema","hepta.general-app-current-absence.v1");
            reject("GENERAL_RECOVERY_PROOF_DOMAIN",()->GeneralAppContract.requireRecovery(p,lease(),REQUEST,BOOT,START,START+110));
        });
        test("forged_delta_refused_by_v2_consumer",()->{
            JSONObject p=ordinary();p.getJSONObject("before").getJSONObject("physical_observation")
                    .getJSONObject("presentation_deltas").put("0",new JSONObject().put("rotation",new JSONObject().put("before",0).put("after",1)));
            reject("GENERAL_JSON_FIELDS",()->GeneralAppContract.requireRecovery(p,lease(),REQUEST,BOOT,START,START+110));
        });
        test("forged_stable_hash_refused_by_v2_consumer",()->{
            JSONObject p=ordinary();p.getJSONObject("before").getJSONObject("physical").put("0",repeat("a",64));
            reject("GENERAL_PHYSICAL_OBSERVATION_IDENTITY_MISMATCH",()->GeneralAppContract.requireRecovery(p,lease(),REQUEST,BOOT,START,START+110));
        });
        test("current_absence_is_still_mandatory",()->{
            Frame f=new Frame();reject("GENERAL_PHYSICAL_CURRENT_ABSENCE_REQUIRED",()->
                    GeneralAppPhysicalObservation.capture(f.activities,f.windows,f.raw,normal(),normal(),TARGET,null));
        });
        JSONObject result=new JSONObject().put("schema","hepta.general-physical-v2-host-integration.v1")
                .put("passed",PASSED.size()).put("assertions",assertions).put("tests",new JSONArray(PASSED))
                .put("synthetic_io",true).put("actual_production_parsers",true).put("android_runtime_qualified",false)
                .put("phone_commands",0).put("absence_verified",false).put("grants_action_authority",false);
        System.out.println("RESULT "+result.toString());
    }
}

