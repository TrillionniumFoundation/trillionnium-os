package org.trillionnium.hepta.background;

import java.util.*;
import java.util.function.LongSupplier;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicReference;
import org.json.*;

/** Complete deterministic IO fixtures passed through the production read and
 * final physical-consumer chain. No production class is replaced; no Android
 * service executes. The real Source interface supplies typed observations;
 * live() must validate all carriers with the actual production parsers.
 * Successful fixtures are not device absence or Android qualification. */
public final class RetiredReadIntegration {
    static final int RETIRED=9001, HOME=9002, DISPLAY=901, FOREIGN_UID=1010492;
    static final String FOREIGN="org.example.foreign", OWNER="org.trillionnium.hepta.local";
    static int assertions; static final List<String> names=new ArrayList<String>();
    interface Work { void run() throws Exception; }
    static void yes(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    static void test(String name,Work work)throws Exception{work.run();names.add(name);System.out.println("PASS "+name);}
    static void reject(String code,Work work)throws Exception{
        try{work.run();throw new AssertionError("accepted invalid input: "+code);}
        catch(IllegalArgumentException expected){yes(code.equals(expected.getMessage()),"expected "+code+", got "+expected);}
    }
    static ProfileTarget target(){
        return new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010367,
                ProfileTarget.CTRIP,"ctrip.android.view/ctrip.android.view.Home",1,
                Collections.singletonMap("base",String.join("",Collections.nCopies(64,"a"))),
                Collections.singleton(String.join("",Collections.nCopies(64,"b"))));
    }
    static String header(){return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"
            +"mRecentsUid=1000\nmRecentsComponent=ComponentInfo{com.example.recents/.Main}\n"
            +"mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n  Recent tasks:\n";}
    static String recent(int index,int task,int user,int uid,int display,String token,String pkg,
            String component,String records,int kind,String process){
        String flags=kind==2?"10000100":"10000000";
        String intent=kind==2?"act=android.intent.action.MAIN cat=[android.intent.category.SECONDARY_HOME] flg=0x"+flags+" pkg="+pkg+" cmp="+component
                :"act=android.intent.action.MAIN flg=0x"+flags+" cmp="+component;
        return "  * Recent #"+index+": Task{"+token+" #"+task+" type="+(kind==2?"home":"standard")+" A="+uid+":"+pkg+"}\n"
                +"    affinity="+uid+":"+pkg+"\n    userId="+user+" effectiveUid="+uid+" mCallingUid=0\n"
                +"    intent={"+intent+"}\n    mActivityComponent="+component+"\n"
                +"    autoRemoveRecents=false isPersistable=true activityType="+kind+"\n    Activities="+records+"\n"+process
                +"    taskId="+task+" rootTaskId="+task+"\n    hasChildPipActivity=false\n    isPerceptible=false\n"
                +"    lastActiveTime=1000 (inactive for 5s)\n    lastDisplayId="+display+"\n";
    }
    static String physicalTask(int task,int display,String token,String activity,String pkg,String screen){
        return "Display #"+display+" (activities from top to bottom):\n  * Task{"+token+" #"+task
                +" type=standard A="+(display==0?10367:10368)+":"+pkg+" U=0 visible="+(display==0)+" mode=fullscreen sz=1}\n"
                +"    * Hist #0: ActivityRecord{"+activity+" u0 "+pkg+"/."+screen+" t"+task+"}\n";
    }
    static String retiredTask(){return "  * Task{a901 #9001 type=standard A=1010492:"+FOREIGN
            +" U=10 visible=false visibleRequested=false mode=fullscreen sz=1}";}
    static String fragment(){return "    * TaskFragment{b901 mode=fullscreen organizerUid=1010492 organizerProc="+FOREIGN+"}";}
    static String windowDetails(){return "WINDOW MANAGER WINDOWS (dumpsys window windows)\n"
            +"  Window #0 Window{ad u0 ctrip.android.view/ctrip.android.view.Home}:\n"
            +"    mDisplayId=0 taskId=100 mSession=Session{d0 1234:u0a367} mClient=android.os.BinderProxy@e0\n"
            +"    mOwnerUid=10367 showForAllUsers=false package=ctrip.android.view appop=NONE\n"
            +"    mBaseLayer=21000 mSubLayer=0 mToken=ActivityRecord{ab u0 ctrip.android.view/.Home t100}\n"
            +"    mAttrs={ ty=BASE_APPLICATION }\n      fl=LAYOUT_IN_SCREEN\n"
            +"    mViewVisibility=0x0 mHaveFrame=true\n"
            +"    mHasSurface=true isReadyForDisplay()=true mWindowRemovalAllowed=false\n"
            +"      mDrawState=HAS_DRAWN mLastHidden=false\n    isOnScreen=true\n    isVisible=true\n"
            +"    mIsImWindow=false mIsWallpaper=false\n"
            +"  mGlobalConfiguration={}\n  mTopFocusedDisplayId=0\n  mInputMethodWindow=null\n"
            +"AccessibilityController:\n  AccessibilityWindowsPopulator\n    mWindowsNotificationEnabled: true\n"
            +"    0 visible windows: []\n    0 window handles on display(s):\n  Animation settings: disabled\n";}
    static JSONObject displayTable(Set<Integer> candidates){
        JSONArray infos=new JSONArray(),lookups=new JSONArray();
        for(int i=0;i<2;i++)infos.put(new JSONObject().put("display_id",i).put("name","physical"+i)
                .put("unique_id","local:"+i).put("type",1).put("flags",0).put("state",i==0?2:1)
                .put("owner_uid",0).put("owner_package",JSONObject.NULL));
        for(int id:candidates)lookups.put(new JSONObject().put("display_id",id).put("returned_null",true));
        return new JSONObject().put("source","IDisplayManager.getDisplayIds(true)").put("include_disabled",true)
                .put("ids",new JSONArray(new int[]{0,1})).put("infos",infos).put("candidate_lookups",lookups);
    }
    static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> physical(){
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        out.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:0",1,2,0,1224,2992));
        out.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:1",1,1,0,1080,1272));return out;
    }
    static final class Rig implements PublicRetiredForeignObservation.Source {
        final ProfileTarget target=target(); final boolean fragments,home; final long[] now={1100};
        String raw,activities,windows,details; int calls; boolean nullRead,recordedRead;
        Consumer<JSONObject> dataMutation;
        PublicOwnGroupPhysicalFence.RecentCensus original; PublicRetiredForeignObservation.Read read;
        final List<PublicRetiredForeignObservation.TaskRow> rows=new ArrayList<PublicRetiredForeignObservation.TaskRow>();
        Rig(boolean process,boolean fragments,boolean home)throws Exception{
            this.fragments=fragments;this.home=home;
            raw=header()+recent(0,100,0,10367,0,"aa",ProfileTarget.CTRIP,"ctrip.android.view/ctrip.android.view.Home",
                    "[ActivityRecord{ab u0 ctrip.android.view/.Home t100}]",1,"")
                    +recent(1,101,0,10368,1,"ba","com.example.cover","com.example.cover/com.example.cover.Main",
                    "[ActivityRecord{bb u0 com.example.cover/.Main t101}]",1,"")
                    +recent(2,RETIRED,10,FOREIGN_UID,DISPLAY,"a901",FOREIGN,FOREIGN+"/"+FOREIGN+".Main",
                    fragments?"[TaskFragment{b901 mode=fullscreen}]":"[]",1,
                    process?"    mRootProcess=ProcessRecord{f00d 1234:"+FOREIGN+"/u10a492}\n":"");
            if(home)raw+=recent(3,HOME,0,10493,DISPLAY,"a902","org.example.launcher","org.example.launcher/org.example.launcher.Home","[]",2,"");
            activities="ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\n"
                    +physicalTask(100,0,"aa","ab",ProfileTarget.CTRIP,"Home")+physicalTask(101,1,"ba","bb","com.example.cover","Main")
                    +(fragments?"Display #901 (activities from top to bottom):\n"+retiredTask()+"\n"+fragment()+"\n":"")
                    +"\nActivityTaskSupervisor state:\n  SleepTokens=[]\n";
            windows="WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)\n"
                    +"  Display: mDisplayId=0\n  mCurrentFocus=Window{ad u0 ctrip.android.view/ctrip.android.view.Home}\n"
                    +"  mFocusedApp=ActivityRecord{ab u0 ctrip.android.view/.Home t100}\n  mImeInputTarget=null\n"
                    +"  Display: mDisplayId=1\n  mCurrentFocus=null\n  mFocusedApp=null\n";
            if(fragments)windows+="  Display: mDisplayId=901\n"+retiredTask()+"\n"+fragment()+"\n"
                    +"  mCurrentFocus=null\n  mFocusedApp=null\n  mHoldScreenWindow=null\n  mObscuringWindow=null\n  mWallpaperTarget=null\n"
                    +"    mIsImeShowing=false\n    mImeShowing=false mClientVisible=false mImeRequester=null\n"
                    +"    showImePostLayout not scheduled\n    InsetsSource id=1 type=ime visible=false\n";
            details=windowDetails();
            rows.add(row(100,0,0,10367,ProfileTarget.CTRIP+"/"+ProfileTarget.CTRIP+".Home",false));
            rows.add(row(101,1,0,10368,"com.example.cover/com.example.cover.Main",false));
            if(fragments)rows.add(row(RETIRED,DISPLAY,10,FOREIGN_UID,FOREIGN+"/"+FOREIGN+".Main",true));
        }
        PublicRetiredForeignObservation.TaskRow row(int id,int display,int user,int uid,String component,boolean empty)throws Exception{
            return new PublicRetiredForeignObservation.TaskRow(id,display,user,empty?0:1,!empty,empty?null:component,empty?null:component,
                    new int[]{id},new int[]{user},new String[]{component},new int[][]{{0,0,100,100}},uid,-1,!empty,!empty,false,!empty,
                    component,null,component,0,true,new Object());
        }
        public PublicRetiredForeignObservation.Read read(PublicOwnGroupPhysicalFence.RecentCensus original,ProfileInstallation target,
                long started,long deadline,LongSupplier clock,PublicRetiredForeignObservation.Parser parser)throws Exception{
            calls++;this.original=original;
            yes(original.fragmentRead!=null&&original.fragmentRead.recentsSha256.equals(ProfileIdentity.sha(raw)),"fresh fragment carrier reaches Source");
            if(nullRead)return null;
            Set<Integer> candidates=PublicRetiredForeignObservation.candidateDisplays(original,target,10481);
            JSONObject data=new JSONObject().put("target_sha256",target.sha256).put("recents_sha256",original.rawSha256)
                    .put("original_activities_sha256",ProfileIdentity.sha(original.fragmentRead.raw)).put("owner_uid",10481)
                    .put("started_elapsed_ms",started).put("finished_elapsed_ms",clock.getAsLong()).put("deadline_elapsed_ms",deadline)
                    .put("display_before",displayTable(candidates)).put("display_after",displayTable(candidates))
                    .put("tasks_before",PublicRetiredForeignObservation.rowData(rows)).put("tasks_after",PublicRetiredForeignObservation.rowData(rows))
                    .put("candidate_token_equal",new JSONArray(fragments?new int[]{RETIRED}:new int[]{}))
                    .put("recents_before",raw).put("activities",activities).put("window_displays",windows).put("window_details",details)
                    .put("recents_after",raw);
            if(dataMutation!=null)dataMutation.accept(data);
            read=PublicRetiredForeignObservation.live(target,original,data,rows,rows,parser,clock);
            return recordedRead?PublicRetiredForeignObservation.recorded(new JSONObject(read.evidence()),target,original):read;
        }
        PublicProfileRecentHistory.Snapshot absence()throws Exception{
            return PublicProfileRecentHistory.currentPhysicalAbsence(raw,activities,target,1000,2000,()->now[0],this);
        }
        Map<Integer,String> strict(PublicProfileRecentHistory.Snapshot snapshot)throws Exception{
            return PublicOwnGroupPhysicalFence.captureCurrentAbsence(activities,windows,raw,physical(),target,snapshot);
        }
        Map<Integer,String> business(PublicProfileRecentHistory.Snapshot snapshot)throws Exception{
            return PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,raw,physical(),target,null,null,-1,snapshot);
        }
        void navigateMain()throws Exception{
            raw=raw.replace("ctrip.android.view.Home","ctrip.android.view.Details").replace("ctrip.android.view/.Home","ctrip.android.view/.Details");
            activities=activities.replace("ctrip.android.view/.Home","ctrip.android.view/.Details");
            windows=windows.replace("ctrip.android.view.Home","ctrip.android.view.Details").replace("ctrip.android.view/.Home","ctrip.android.view/.Details");
            details=details.replace("ctrip.android.view.Home","ctrip.android.view.Details").replace("ctrip.android.view/.Home","ctrip.android.view/.Details");
            rows.set(0,row(100,0,0,10367,"ctrip.android.view/ctrip.android.view.Details",false));
        }
        void switchMainApp()throws Exception{
            String component="com.example.browser/com.example.browser.Main";
            raw+=recent(3,102,0,10400,0,"da","com.example.browser",component,
                    "[ActivityRecord{db u0 com.example.browser/.Main t102}]",1,"");
            String browser="  * Task{da #102 type=standard A=10400:com.example.browser U=0 visible=true mode=fullscreen sz=1}\n"
                    +"    * Hist #0: ActivityRecord{db u0 com.example.browser/.Main t102}\n";
            activities=activities.replace("Display #0 (activities from top to bottom):\n",
                    "Display #0 (activities from top to bottom):\n"+browser)
                    .replace("A=10367:ctrip.android.view U=0 visible=true","A=10367:ctrip.android.view U=0 visible=false");
            windows=windows.replace("Window{ad u0 ctrip.android.view/ctrip.android.view.Home}","Window{dc u0 "+component+"}")
                    .replace("ActivityRecord{ab u0 ctrip.android.view/.Home t100}","ActivityRecord{db u0 com.example.browser/.Main t102}");
            details=details.replace("Window{ad u0 ctrip.android.view/ctrip.android.view.Home}","Window{dc u0 "+component+"}")
                    .replace("ActivityRecord{ab u0 ctrip.android.view/.Home t100}","ActivityRecord{db u0 com.example.browser/.Main t102}")
                    .replace("taskId=100","taskId=102").replace("mOwnerUid=10367","mOwnerUid=10400")
                    .replace("package=ctrip.android.view","package=com.example.browser").replace("u0a367","u0a400");
            String ctrip="ctrip.android.view/ctrip.android.view.Home";
            rows.set(0,new PublicRetiredForeignObservation.TaskRow(100,0,0,1,false,ctrip,ctrip,
                    new int[]{100},new int[]{0},new String[]{ctrip},new int[][]{{0,0,100,100}},10367,-1,true,false,false,false,
                    ctrip,null,ctrip,0,true,new Object()));
            rows.add(row(102,0,0,10400,component,false));
        }
    }
    public static void main(String[] args)throws Exception{
        final boolean candidate=args.length==1&&"candidate".equals(args[0]);
        yes(args.length==1&&(candidate||"baseline".equals(args[0])),"explicit mode required");
        test("complete explicit-process detached control reaches both consumers",()->{
            Rig r=new Rig(true,false,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            yes(r.calls==1&&r.strict(snapshot).size()==2&&r.business(snapshot).size()==2,"legacy complete read remains valid");
            yes(r.original.records.size()==3&&r.original.allIds.containsAll(Arrays.asList(100,101,RETIRED)),"every original task remains in census");
        });
        if(!candidate){
            test("baseline omission fails before a current resource reader is called",()->{
                Rig r=new Rig(false,false,false);
                reject("PHYSICAL_OMITTED_PROFILE_PROCESS_MISSING",()->r.absence());
                yes(r.calls==0,"baseline cannot reach resource provider on missing field");
            });
            result(candidate);return;
        }
        test("complete no-process detached read reaches both final consumers",()->{
            Rig r=new Rig(false,false,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            yes(r.calls==1&&r.strict(snapshot).size()==2&&r.business(snapshot).size()==2,"completed current read reaches final capture");
            yes(r.original.records.size()==3&&r.original.records.get(RETIRED).retiredDetachedCandidate,"candidate retains original membership");
            yes(Boolean.FALSE.equals(r.read.evidence().get("all_framework_objects_absent")),"no broad framework-absence claim");
        });
        test("complete no-process empty-fragment read reaches both consumers",()->{
            Rig r=new Rig(false,true,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            yes(r.strict(snapshot).size()==2&&r.business(snapshot).size()==2,"empty-fragment current chain completes");
            yes(r.original.records.get(RETIRED).fragmentProof!=null&&r.original.records.get(RETIRED).retiredFragmentCandidate,
                    "actual current fragment proof is joined before resource read");
        });
        test("companion secondary HOME requires the independently verified detached display",()->{
            Rig r=new Rig(false,false,true);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            yes(r.strict(snapshot).size()==2&&r.business(snapshot).size()==2,"companion HOME survives full current proof");
            yes(r.original.records.size()==4&&r.read.secondaryHome(r.original.records.get(HOME)),"HOME remains independently joined");
        });
        test("missing foreign read cannot promote provisional absence",()->{
            Rig r=new Rig(false,false,false);r.nullRead=true;
            reject("PHYSICAL_RETIRED_CURRENT_JOIN_REQUIRED",()->r.absence());yes(r.calls==1,"real provider boundary was reached");
        });
        test("raw-only public parser remains strict",()->{
            Rig r=new Rig(false,false,false);
            reject("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicOwnGroupPhysicalFence.inspectRecents(r.raw));
        });
        test("recorded observations cannot become either current physical consumer",()->{
            Rig r=new Rig(false,false,false);r.recordedRead=true;PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            reject("RETIRED_RECORDED_SCOPE_FORBIDDEN",()->r.strict(snapshot));
            reject("RETIRED_RECORDED_SCOPE_FORBIDDEN",()->r.business(snapshot));
        });
        test("completed read keeps its original deadline at both consumers",()->{
            Rig r=new Rig(false,false,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();r.now[0]=2000;
            reject("RETIRED_ORIGINAL_READ_DEADLINE",()->r.strict(snapshot));
            reject("RETIRED_ORIGINAL_READ_DEADLINE",()->r.business(snapshot));
        });
        test("completed read cannot cross threads",()->{
            Rig r=new Rig(false,false,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            AtomicReference<Throwable> outcome=new AtomicReference<Throwable>();
            Thread worker=new Thread(()->{try{r.business(snapshot);outcome.set(new AssertionError("thread rebound accepted"));}
                catch(Throwable expected){outcome.set(expected);}},"RetiredReadIntegrationOtherThread");
            worker.start();worker.join(2000);yes(!worker.isAlive(),"other-thread check completed");
            yes(outcome.get() instanceof IllegalArgumentException&&"RETIRED_RECORDED_SCOPE_FORBIDDEN".equals(outcome.get().getMessage()),"thread binding retained");
        });
        test("new recents bytes cannot reuse a completed snapshot",()->{
            Rig r=new Rig(false,false,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            r.raw=r.raw.replace("inactive for 5s","inactive for 6s");
            reject("PUBLIC_HISTORY_PHYSICAL_CENSUS_BINDING",()->r.strict(snapshot));
            reject("PUBLIC_HISTORY_PHYSICAL_CENSUS_BINDING",()->r.business(snapshot));
        });
        test("changed installation identity cannot reuse a completed snapshot",()->{
            Rig r=new Rig(false,false,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            ProfileTarget other=new ProfileTarget(new ProfileIdentity(10,11,0,ProfileIdentity.MANAGED),r.target.fullUid,
                    r.target.packageName,r.target.component,1,r.target.apkHashes,r.target.signerSha256);
            reject("PUBLIC_HISTORY_PHYSICAL_CENSUS_BINDING",()->PublicOwnGroupPhysicalFence.captureCurrentAbsence(
                    r.activities,r.windows,r.raw,physical(),other,snapshot));
        });
        test("a detached task reappearing in complete AM invalidates prior proof",()->{
            Rig r=new Rig(false,false,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            r.activities=r.activities.replace("\nActivityTaskSupervisor state:","Display #901 (activities from top to bottom):\n"
                    +retiredTask().replace("sz=1","sz=0")+"\n\nActivityTaskSupervisor state:");
            reject("RETIRED_DETACHED_ATM_ATTACHED",()->r.strict(snapshot));
            reject("RETIRED_DETACHED_ATM_ATTACHED",()->r.business(snapshot));
        });
        test("DM lookup presence refuses before current absence is returned",()->{
            Rig r=new Rig(false,false,false);r.dataMutation=data->data.getJSONObject("display_after")
                    .getJSONArray("candidate_lookups").getJSONObject(0).put("returned_null",false);
            reject("RETIRED_DM_LOOKUP_NOT_ABSENT",()->r.absence());
        });
        test("personal user-zero Ctrip navigation is not target-user business identity",()->{
            Rig a=new Rig(false,false,false),b=new Rig(false,false,false);b.navigateMain();
            PublicProfileRecentHistory.Snapshot sa=a.absence(),sb=b.absence();
            yes(!a.strict(sa).equals(b.strict(sb)),"strict audit retains main-screen presentation");
            yes(a.business(sa).equals(b.business(sb)),"business recovery compares stable physical device identity across complete reads");
            yes(sa.physicalCensus(a.raw,a.activities,a.target).records.containsKey(100)
                    &&sb.physicalCensus(b.raw,b.activities,b.target).records.containsKey(100),"personal task is preserved in both reads");
        });
        test("navigation between nonmatching recents and AM remains a discarded sample",()->{
            Rig r=new Rig(false,false,false);
            r.activities=r.activities.replace("ctrip.android.view/.Home","ctrip.android.view/.Details");
            PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            reject("PHYSICAL_FOCUSED_ACTIVITY_NOT_IN_DISPLAY",()->r.strict(snapshot));
            reject("PHYSICAL_OMITTED_PERSONAL_ACTIVITY_JOIN",()->r.business(snapshot));
        });
        test("switching main to a different user-zero App preserves business device identity",()->{
            Rig a=new Rig(false,false,false),b=new Rig(false,false,false);b.switchMainApp();
            PublicProfileRecentHistory.Snapshot sa=a.absence(),sb=b.absence();
            yes(!a.strict(sa).equals(b.strict(sb)),"strict audit observes changed focus and physical task presentation");
            yes(a.business(sa).equals(b.business(sb)),"different personal App and UID do not freeze business recovery");
            PublicOwnGroupPhysicalFence.RecentCensus c=sb.physicalCensus(b.raw,b.activities,b.target);
            yes(c.records.get(102).uid==10400&&c.records.get(102).user==0&&c.records.containsKey(100),
                    "new personal App and previous Ctrip both remain in full history");
        });
        test("target profile on main is refused before foreign-resource source",()->{
            Rig r=new Rig(false,false,false);
            r.activities=r.activities.replace("A=10367:ctrip.android.view U=0","A=1010367:ctrip.android.view U=10")
                    .replace("ActivityRecord{ab u0","ActivityRecord{ab u10");
            reject("PHYSICAL_BACKGROUND_TASK_ESCAPED",()->r.absence());yes(r.calls==0,"escaped target never reaches resource reader");
        });
        test("target identity cannot masquerade as detached foreign candidate",()->{
            Rig r=new Rig(false,false,false);r.raw=r.raw.replace("1010492","1010367");
            reject("RETIRED_DETACHED_TARGET_OR_OWNER_COLLISION",()->r.absence());
        });
        test("main-screen target IME is still fenced after foreign proof",()->{
            Rig r=new Rig(false,false,false);PublicProfileRecentHistory.Snapshot snapshot=r.absence();
            r.windows=r.windows.replace("mImeInputTarget=null","mImeInputTarget=Window{e1 u10 ctrip.android.view/ctrip.android.view.Home}");
            reject("PHYSICAL_BACKGROUND_IME_ESCAPED",()->r.strict(snapshot));
            reject("PHYSICAL_BACKGROUND_IME_ESCAPED",()->r.business(snapshot));
        });
        result(candidate);
    }
    static void result(boolean candidate){
        yes(android.os.SystemClock.elapsedRealtimeCalls.get()==0&&android.os.SystemClock.constructorCalls.get()==0,
                "Android link header never executes");
        System.out.println(new JSONObject().put("schema","hepta.retired-read.integration.v1").put("all_pass",true)
                .put("mode",candidate?"candidate":"baseline").put("cases",names.size()).put("assertions",assertions).put("names",names)
                .put("framework_time_calls",android.os.SystemClock.elapsedRealtimeCalls.get())
                .put("framework_constructor_calls",android.os.SystemClock.constructorCalls.get())
                .put("phone_operations",0).put("actual239_qualification",false).put("android_qualification",false));
    }
}
