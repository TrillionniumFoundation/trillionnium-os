package org.trillionnium.hepta.background;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Synthetic complete-dump races against actual compiled production methods.
 * No policy implementation is copied here. These facts do not prove Android
 * support, real windows, a live Binder owner, or permission to operate a phone. */
public final class KnownPhysicalPresentationHost {
    private static final String PKG="ctrip.android.view", HOME=PKG+"/ctrip.android.view.Home";
    private static final String GEN="10000000-0000-4000-8000-000000000001";
    private static final long START=1000, DEADLINE=2600;
    private static int assertions;
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work {void run()throws Exception;}
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static void test(String name,Work work)throws Exception{
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
        try{work.run();row.put("passed",true);}catch(Throwable error){row.put("passed",false);row.put("error",error.toString());
            error.printStackTrace(System.err);}
        cases.add(row);
    }
    private static void refuses(Work work)throws Exception{
        try{work.run();}catch(IllegalArgumentException|ProfileTaskPolicy.Refusal expected){assertions++;return;}
        throw new AssertionError("unproved or stale observation was accepted");
    }
    private static String hash(char c){char[] s=new char[64];Arrays.fill(s,c);return new String(s);}
    private static ProfileTarget target(){return new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),
            1010367,PKG,HOME,1779,Collections.singletonMap("base",hash('a')),Collections.singleton(hash('b')));}
    private static BackgroundOwnedSingleTask.Task root(ProfileInstallation t){return new BackgroundOwnedSingleTask.Task(
            200,7,0,-1,0,t.fullUid,1,new Object(),Collections.singletonList(new Object()),null,HOME,HOME,null,null,true,true);}
    private static BackgroundOwnedSingleTask.Task leaf(ProfileInstallation t){return new BackgroundOwnedSingleTask.Task(
            300,7,10,200,t.fullUid,t.fullUid,1,new Object(),Collections.singletonList(new Object()),HOME,HOME,HOME,HOME,null,true,true);}
    private static ProfileTaskPolicy.Root physicalRoot(int id,int display,String pkg,String top)throws Exception{
        return new ProfileTaskPolicy.Root(id,display,0,1,true,pkg+"/"+pkg+".Main",pkg+"/"+pkg+"."+top,
                new int[0],new int[0],new String[0],new int[0][]);
    }
    private static ProfileTaskPolicy.Snapshot global(boolean changed,int focused,boolean omitFocused)throws Exception{
        List<ProfileTaskPolicy.Root> all=new ArrayList<ProfileTaskPolicy.Root>();
        if(!omitFocused||focused!=100)all.add(physicalRoot(100,0,"com.example.reader",changed&&focused==100?"New":"Old"));
        if(!omitFocused||focused!=110)all.add(physicalRoot(110,0,"com.example.chat",changed&&focused==110?"New":"Old"));
        all.add(physicalRoot(101,1,"com.example.cover","Main"));
        all.add(new ProfileTaskPolicy.Root(200,7,0,1,true,HOME,HOME,new int[]{300},new int[]{10},
                new String[]{HOME},new int[][]{{0,0,600,1000}}));
        return new ProfileTaskPolicy.Snapshot(all);
    }
    private static String activity(int id,String token,String pkg,String name){return "ActivityRecord{"+token+" u0 "+pkg+"/."+name+" t"+id+"}";}
    private static String activities(){return "ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\n"
            +"Display #0 (activities from top to bottom):\n"
            +"  * Task{aa #100 type=standard A=10111:com.example.reader U=0 visible=true sz=1}\n"
            +"    * Hist #0: "+activity(100,"ab","com.example.reader","Old")+"\n"
            +"  * Task{ea #110 type=standard A=10113:com.example.chat U=0 visible=false sz=1}\n"
            +"    * Hist #0: "+activity(110,"eb","com.example.chat","Old")+"\n"
            +"Display #1 (activities from top to bottom):\n"
            +"  * Task{ba #101 type=standard A=10112:com.example.cover U=0 visible=false sz=1}\n"
            +"    * Hist #0: "+activity(101,"bb","com.example.cover","Main")+"\n"
            +"Display #7 (activities from top to bottom):\n"
            +"  * Task{ca #200 type=undefined U=0 visible=true sz=1}\n"
            +"    * Task{cb #300 type=standard A=1010367:ctrip.android.view U=10 visible=true sz=1}\n"
            +"      * Hist #0: ActivityRecord{cc u10 ctrip.android.view/.Home t300}\n"
            +"\nActivityTaskSupervisor state:\n  SleepTokens=[]\n";}
    private static String windows(boolean changed,int focused){String pkg=focused==100?"com.example.reader":"com.example.chat";
        String token=focused==100?(changed?"ac":"ab"):(changed?"ec":"eb"),name=changed?"New":"Old";
        return "WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)\n"
            +"  Display: mDisplayId=0 (ownFocus=false)\n  mCurrentFocus=Window{ad u0 "+pkg+"/"+pkg+"."+name+"}\n"
            +"  mFocusedApp="+activity(focused,token,pkg,name)+"\n  mImeInputTarget=null\n"
            +"  Display: mDisplayId=1 (ownFocus=false)\n  mCurrentFocus=null\n  mFocusedApp=null\n"
            +"  Display: mDisplayId=7 (ownFocus=true)\n  mCurrentFocus=Window{cd u10 "+HOME+"}\n"
            +"  mFocusedApp=ActivityRecord{cc u10 ctrip.android.view/.Home t300}\n";
    }
    private static String row(int index,int id,int user,int uid,int display,int root,String token,String pkg,String base,String top,String records){
        String flag=user==10?"18000000":"10000000";
        return "  * Recent #"+index+": Task{"+token+" #"+id+" type=standard A="+uid+":"+pkg+"}\n"
            +"    userId="+user+" effectiveUid="+uid+" mCallingUid=0\n"
            +"    autoRemoveRecents=true isPersistable=false activityType=1\n"
            +"    affinity="+uid+":"+pkg+"\n"
            +"    intent={flg=0x"+flag+" cmp="+pkg+"/."+base+"}\n"
            +"    taskId="+id+" rootTaskId="+root+"\n    Activities=["+records+"]\n"
            +"    mActivityComponent="+pkg+"/."+top+"\n    lastDisplayId="+display+"\n";
    }
    private static String visible(int index,int id,int user,int display,String pkg,String base){return "  * RecentTaskInfo #"+index+":\n"
            +"    id="+id+" userId="+user+" hasTask=true lastActiveTime=2000\n"
            +"    isExcluded=false supportsSplitScreenMultiWindow=true\n"
            +"    baseIntent=Intent { flg=0x"+(user==10?"18000000":"10000000")+" cmp="+pkg+"/."+base+" }\n"
            +"    lastDisplayId="+display+"\n";}
    private static String recents(boolean changed,int focused){return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"
            +"mRecentsUid=1000\nmRecentsComponent=ComponentInfo{com.example.recents/.Main}\n"
            +"mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n  Recent tasks:\n"
            +row(0,100,0,10111,0,100,"aa","com.example.reader","Main",changed&&focused==100?"New":"Old",
                activity(100,changed&&focused==100?"ac":"ab","com.example.reader",changed&&focused==100?"New":"Old"))
            +row(1,110,0,10113,0,110,"ea","com.example.chat","Main",changed&&focused==110?"New":"Old",
                activity(110,changed&&focused==110?"ec":"eb","com.example.chat",changed&&focused==110?"New":"Old"))
            +row(2,101,0,10112,1,101,"ba","com.example.cover","Main","Main",activity(101,"bb","com.example.cover","Main"))
            +row(3,300,10,1010367,7,200,"cb",PKG,"Home","Home","ActivityRecord{cc u10 ctrip.android.view/.Home t300}")
            +"  Visible recent tasks (most recent first):\n"
            +visible(0,100,0,0,"com.example.reader","Main")+visible(1,110,0,0,"com.example.chat","Main")
            +visible(2,101,0,1,"com.example.cover","Main")+visible(3,300,10,7,PKG,"Home");}
    private static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> displays(){
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> result=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        result.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:1000",1,2,0,1224,2992));
        result.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:1001",1,1,0,1080,1272));return result;
    }
    private static Map<Integer,String> invoke(boolean presentation,String a,String w,String r,ProfileTaskPolicy.Snapshot g,
            ProfileTarget t,long[] clock)throws Exception{
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(r);
                PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(r,parsed,t,g,root(t),leaf(t),null,7,
                        START,DEADLINE,()->clock[0])){
            return call(presentation,a,w,r,t,current);
        }
    }
    @SuppressWarnings("unchecked")
    private static Map<Integer,String> call(boolean presentation,String a,String w,String r,ProfileTarget t,PublicDormantRecentRead current)throws Exception{
        if(!presentation)return PublicOwnGroupPhysicalFence.captureCurrentHistory(a,w,r,displays(),t,null,current);
        Method method=PublicOwnGroupPhysicalFence.class.getDeclaredMethod("captureCurrentInitializationPresentation",String.class,String.class,
                String.class,Map.class,ProfileInstallation.class,PublicPermissionControllerUi.Bound.class,PublicDormantRecentRead.class);
        method.setAccessible(true);
        try{return (Map<Integer,String>)method.invoke(null,a,w,r,displays(),t,null,current);}
        catch(InvocationTargetException error){if(error.getCause() instanceof Exception)throw (Exception)error.getCause();throw error;}
    }
    private static Map<Integer,String> capture(boolean presentation,boolean changed,int focused)throws Exception{
        return invoke(presentation,activities(),windows(changed,focused),recents(changed,focused),global(changed,focused,false),target(),new long[]{START+5});
    }
    private static PermissionWindowObservation permission(ProfileTarget target,Map<Integer,String> audit,boolean publicScope,int group)throws Exception{
        PermissionWindowObservation.PublicInitialization projection=null;
        if(publicScope){
            PublicOwnGroupPolicy.Scope scope=new PublicOwnGroupPolicy.Scope("10000000000000000000000000000001",hash('a'),GEN,10481,target,900,6000,84);
            PublicOwnGroupPolicy.DisplayState display=new PublicOwnGroupPolicy.DisplayState(7,"hepta-bg-"+GEN,"virtual:synthetic",0,"com.android.shell",
                    PublicOwnGroupPolicy.ACTUAL_FLAGS,group,0,0,1,1,1,1);
            Map<Integer,String> devices=new LinkedHashMap<Integer,String>();devices.put(0,hash('c'));devices.put(1,hash('d'));
            PublicOwnGroupPolicy.Readback readback=new PublicOwnGroupPolicy.Readback(scope,"20000000-0000-4000-8000-000000000001",1000,1001,
                    new PublicOwnGroupPolicy.Privileges(0,0,0,0),new PublicOwnGroupPolicy.Credentials(0,false,
                        new PublicOwnGroupPolicy.UserState(0,0,false,false,false),new PublicOwnGroupPolicy.UserState(10,0,false,false,false)),
                    display,new PublicOwnGroupPolicy.PhysicalDisplays(devices,new LinkedHashMap<Integer,String>(devices)));
            projection=PermissionWindowObservation.PublicInitialization.fromReadback(scope,target,readback,1002);
        }
        Constructor<PermissionWindowObservation> ctor=PermissionWindowObservation.class.getDeclaredConstructor(ProfileInstallation.class,
                String.class,String.class,String.class,int.class,int.class,int.class,int.class,int.class,String.class,String.class,
                String.class,String.class,String.class,long.class,long.class,Map.class,PermissionWindowObservation.PublicInitialization.class);
        ctor.setAccessible(true);
        return ctor.newInstance(target,GEN,"30000000-0000-4000-8000-000000000001","40000000-0000-4000-8000-000000000001",
                7,5,200,300,1001000,"permissionActivity","requesterActivity",hash('e'),hash('f'),hash('a'),1000L,1200L,audit,projection);
    }
    public static void main(String[] args)throws Exception{
        final boolean candidate="candidate".equals(args[0]);Path expected=Paths.get(args[2]).toRealPath();
        final Path dependencies=args.length>3?Paths.get(args[3]).toRealPath():expected;
        final Map<String,Object> origins=new LinkedHashMap<String,Object>();
        for(Class<?> c:new Class<?>[]{PublicOwnGroupPhysicalFence.class,PublicDormantRecentRead.class,ProfileTaskPolicy.class,
                ProfileTaskFragments.class,ProfileTargetForeground.class,BackgroundOwnedSingleTask.class,PermissionWindowObservation.class}){
            Path path=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            check(path.equals(c==PublicOwnGroupPhysicalFence.class?expected:dependencies),"actual production class origin differs: "+c);origins.put(c.getName(),path.toString());
        }
        test("complete coherent old entry succeeds and is deterministic",()->{
            check(capture(false,false,100).equals(capture(false,false,100)),"stable complete observation differs");
            check(capture(false,false,100).size()==2,"physical membership changed");
        });
        test("strict old entry preserves the typed refusal for known personal navigation",()->{
            for(int task:new int[]{100,110}){
                try{capture(false,true,task);throw new AssertionError("strict path accepted presentation mismatch");}
                catch(PublicOwnGroupPhysicalFence.PhysicalFocusReadChanged expectedError){
                    check(Boolean.TRUE.equals(expectedError.facts.get("all_other_physical_guards_completed")),"other guards incomplete");
                    check(Boolean.FALSE.equals(expectedError.facts.get("discarded_sample_accepted")),"strict rejected sample changed");
                }
            }
        });
        if(candidate){
            test("new scoped entry leaves coherent old audit bytes unchanged",()->{
                check(capture(true,false,100).equals(capture(false,false,100)),"coherent hash changed");
            });
            test("known task within-page and cross-App focused-task transitions are presentation only",()->{
                for(int task:new int[]{100,110}){
                    Map<Integer,String> value=capture(true,true,task);
                    check(value.size()==2&&value.get(0).matches("[0-9a-f]{64}"),"bounded audit shape changed");
                    check(value.equals(capture(true,true,task)),"same raw presentation not deterministic");
                    check(!value.get(0).equals(capture(false,false,task).get(0)),"changed presentation hidden");
                    try{value.put(0,hash('f'));throw new AssertionError("mutable audit");}catch(UnsupportedOperationException expectedError){check(true,"immutable");}
                }
            });
            test("token UID ancestry package global and Visible membership counterexamples still refuse",()->{
                String a=activities(),w=windows(true,100),r=recents(true,100);ProfileTarget t=target();
                String[][] mutations={
                    {a.replace("Task{aa #100","Task{af #100"),w,r},
                    {a.replace("10111:com.example.reader","10481:com.example.reader"),w,r.replace("10111","10481")},
                    {a.replace("10111:com.example.reader","9999:com.example.reader"),w,r.replace("10111","9999")},
                    {a.replace("10111:com.example.reader","90000:com.example.reader"),w,r.replace("10111","90000")},
                    {a,w,r.replace("taskId=100 rootTaskId=100","taskId=100 rootTaskId=110")},
                    {a.replace("ActivityRecord{bb u0","ActivityRecord{ac u0"),w,r},
                    {a,w.replace("Window{ad u0","Window{ad u10"),r},
                    {a,w.replace("t100}","t999}"),r},
                    {a,w.replace("com.example.reader","com.example.other"),r.replace("com.example.reader","com.example.other")},
                    {a,w,r.replace("id=100 userId=0 hasTask=true","id=100 userId=0 hasTask=false")},
                    {a,w,r.replace("userId=0 effectiveUid=10111","userId=0 effectiveUid=1010367")}
                };
                for(String[] q:mutations)refuses(()->invoke(true,q[0],q[1],q[2],global(true,100,false),t,new long[]{START+5}));
                refuses(()->invoke(true,a,w,r,global(true,100,true),t,new long[]{START+5}));
            });
            test("unknown new task and omitted Visible shapes gain no exemption",()->{
                String r=recents(true,100),w=windows(true,100);
                refuses(()->invoke(true,activities().replace("#100","#109").replace("t100}","t109}"),w,r,
                        global(true,100,false),target(),new long[]{START+5}));
                refuses(()->invoke(true,activities(),w,r.substring(0,r.indexOf("  Visible recent tasks")),
                        global(true,100,false),target(),new long[]{START+5}));
            });
            test("target activity and IME escape checks remain mandatory",()->{
                String a=activities(),w=windows(true,100),r=recents(true,100);
                refuses(()->invoke(true,a.replace("A=10111:com.example.reader U=0","A=1010367:ctrip.android.view U=10")
                        .replace("ActivityRecord{ab u0 com.example.reader/.Old t100}","ActivityRecord{ab u10 ctrip.android.view/.Home t100}"),w,r,
                        global(true,100,false),target(),new long[]{START+5}));
                refuses(()->invoke(true,a,w.replace("mImeInputTarget=null","mImeInputTarget=Window{cc u10 ctrip.android.view/ctrip.android.view.Home}"),r,
                        global(true,100,false),target(),new long[]{START+5}));
            });
            test("null missing-owned stale replay target and thread bindings still refuse",()->{
                ProfileTarget t=target();String a=activities(),w=windows(true,100),r=recents(true,100);
                refuses(()->call(true,a,w,r,t,null));
                try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(r);
                        PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(r,parsed,t,global(true,100,false),root(t),leaf(t),null,7,
                                START,DEADLINE,()->START+5)){
                    call(true,a,w,r,t,current);
                    refuses(()->call(true,a,w,r,t,current));
                }
                for(long now:new long[]{START+1500,DEADLINE,START-1})
                    refuses(()->invoke(true,a,w,r,global(true,100,false),t,new long[]{now}));
                long[] clock={START+5};
                try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(r);
                        PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(r,parsed,t,global(true,100,false),root(t),leaf(t),null,7,
                                START,DEADLINE,()->clock[0])){
                    clock[0]=START+1500;refuses(()->call(true,a,w,r,t,current));
                }
                try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(r);
                        PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(r,parsed,t,global(true,100,false),root(t),leaf(t),null,7,
                                START,DEADLINE,()->START+5)){
                    ProfileTarget other=new ProfileTarget(t.profile,t.fullUid,PKG,HOME,t.versionCode+1,t.apkHashes,t.signerSha256);
                    refuses(()->call(true,a,w,r,other,current));
                    Throwable[] error={null};Thread thread=new Thread(()->{try{call(true,a,w,r,t,current);}catch(Throwable e){error[0]=e;}});
                    thread.start();thread.join();check(error[0] instanceof IllegalArgumentException,"foreign thread accepted");
                }
            });
            test("real permission wire binds new audit while public scope remains unchanged",()->{
                ProfileTarget t=target();Map<Integer,String> coherent=capture(true,false,100),changed=capture(true,true,100);
                PermissionWindowObservation a=permission(t,coherent,true,8),b=permission(t,changed,true,8);
                PermissionWindowObservation decoded=PermissionWindowObservation.fromWire(b.wire(),t);
                check(decoded.wire().equals(b.wire())&&decoded.physicalIdentities.equals(changed),"wire lost actual audit");
                check(a.samePhysicalScope(b)&&a.sameOwnedTask(b)&&a.sameRequest(b),"presentation altered actual owner scope");
                check(!a.sha256.equals(b.sha256),"raw audit binding lost");
                check(!b.samePhysicalScope(permission(t,changed,true,9)),"VD topology change accepted");
                check(!permission(t,coherent,false,8).samePhysicalScope(permission(t,changed,false,8)),"legacy strict audit comparison changed");
                refuses(()->decoded.requireFresh(1200));
                check(Boolean.FALSE.equals(decoded.evidence().get("serialized_evidence_is_authority")),"serialization granted authority");
                check(Boolean.FALSE.equals(decoded.evidence().get("permission_input_allowed")),"audit authorized input");
            });
        }
        boolean passed=true;for(Map<String,Object> row:cases)passed&=Boolean.TRUE.equals(row.get("passed"));
        JSONObject result=new JSONObject().put("schema","hepta.known-physical-presentation.actual-source-host.v1")
                .put("mode",args[0]).put("passed",passed).put("cases",cases).put("case_count",cases.size())
                .put("assertions",assertions).put("class_origins",origins)
                .put("synthetic_complete_framework_observations",true).put("phone_operations",0)
                .put("actual_android_binder_executed",false).put("actual_target_inputs",0)
                .put("whole_android_product_jar",false).put("production_policy_stubs",false)
                .put("coherent_strict_audit",capture(false,false,100));
        Files.write(Paths.get(args[1]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println("cases="+cases.size()+" assertions="+assertions+" passed="+passed);if(!passed)System.exit(1);
    }
}
