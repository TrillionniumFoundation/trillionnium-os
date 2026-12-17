package org.trillionnium.hepta.background;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import org.json.*;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.view.DisplayInfo;

/** Complete production-class replay with authored Android IO ports. No phone,
 * framework lifecycle, production shadow class, or constructed refusal is used. */
public final class FinishingRecentHostTest {
    static final String HOME=ProfileBrokerHostTest.HOME, SPLASH=ProfileBrokerHostTest.SPLASH;
    static final String GEN=ProfileBrokerHostTest.GEN, REQUEST=ProfileBrokerHostTest.REQUEST;
    static int assertions;static final List<String> cases=new ArrayList<String>();
    interface Work {void run()throws Exception;}
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);System.out.println("PASS "+name);}
    static Throwable thrown(Work work)throws Exception{
        try{work.run();throw new AssertionError("expected refusal");}
        catch(AssertionError e){throw e;}
        catch(Throwable e){while(e instanceof InvocationTargetException)e=((InvocationTargetException)e).getTargetException();return e;}
    }
    static String code(Throwable e){return e.getMessage()==null?e.getClass().getName():e.getMessage();}
    static Throwable refusal(Work work,String expected)throws Exception{
        Throwable e=thrown(work);yes(code(e).equals(expected),"refusal "+code(e)+" expected "+expected);return e;
    }
    static Object allocate(Class<?> c)throws Exception{
        Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);
        return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);
    }
    static void set(Object o,String name,Object value)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    static Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static BackgroundOwnedSingleTask.Task copy(BackgroundOwnedSingleTask.Task t,int id,int display,int user,int parent,int uid,int topUid,int count,
            Object token,List<Object> cookies,String base,String top){
        return new BackgroundOwnedSingleTask.Task(id,display,user,parent,uid,topUid,count,token,cookies,t.intentComponent,
                base,top,t.real,t.orig,t.running,t.visible);
    }
    static BackgroundOwnedSingleTask.Task normal(BackgroundOwnedSingleTask.Task t){
        return copy(t,t.id,t.display,t.user,t.parent,t.uid,t.topUid,t.activities,t.token,t.cookies,SPLASH.equals(t.base)?HOME:t.base,t.top);
    }
    static BackgroundOwnedSingleTask.Task permission(BackgroundOwnedSingleTask.Task t){
        return copy(t,t.id,t.display,t.user,t.parent,t.uid,1010335,2,t.token,t.cookies,t.base,ProfilePermissionTransient.COMPONENT);
    }
    static String ownedRow(String mode){
        String records="ActivityRecord{cc u10 "+HOME+" t300}";
        if(mode.equals("finishing"))records+=", ActivityRecord{ce u10 "+ProfilePermissionTransient.COMPONENT+" t300 f}}";
        if(mode.equals("chain"))records+=", ActivityRecord{cf u10 "+HOME+" t300}";
        if(mode.equals("foreign"))records+=", ActivityRecord{ce u10 com.example.foreign/.Main t300 f}}";
        if(mode.equals("live_permission"))records+=", ActivityRecord{ce u10 "+ProfilePermissionTransient.COMPONENT+" t300}";
        String raw="  * Recent #2: Task{cb #300 type=standard A=1010367:ctrip.android.view}\n"
                +"    userId=10 effectiveUid=1010367 mCallingUid=0\n"
                +"    affinity=1010367:ctrip.android.view\n"
                +"    autoRemoveRecents=false isPersistable=true activityType=1\n"
                +"    intent={flg=0x18000000 cmp="+SPLASH+"}\n"
                +"    taskId=300 rootTaskId=200\n    Activities=["+records+"]\n"
                +"    mActivityComponent="+SPLASH+"\n    lastActiveTime=2000 (inactive for 0s)\n    lastDisplayId=7\n";
        if(mode.equals("wrong_recent_uid"))raw=raw.replace("effectiveUid=1010367","effectiveUid=1010368");
        if(mode.equals("wrong_recent_parent"))raw=raw.replace("rootTaskId=200","rootTaskId=201");
        return raw;
    }
    static String absent(){
        String raw=PublicPhysicalAuditHostTest.recents(false);
        for(String[] v:new String[][]{{"0","100","10367","0","aa",ProfileTarget.CTRIP},{"1","101","10368","1","ba","com.example.cover"}}){
            String old=PublicPhysicalAuditHostTest.row(Integer.parseInt(v[0]),Integer.parseInt(v[1]),0,Integer.parseInt(v[2]),Integer.parseInt(v[3]),v[4],v[5]);
            raw=raw.replace(old,old.replace("    intent=","    affinity="+v[2]+":"+v[5]+"\n    intent=")
                    .replace("    lastDisplayId=","    lastActiveTime=2000 (inactive for 0s)\n    lastDisplayId="));
        }return raw;
    }
    static String recent(String mode){return absent().replace("  Visible recent tasks (most recent first):\n",ownedRow(mode)+"  Visible recent tasks (most recent first):\n");}
    static String activities(){
        String raw=PublicPhysicalAuditHostTest.activities().replace("ctrip.android.view/.Home",HOME);
        String launcher="  * Task{aa50 #50 type=standard U=0 visible=true sz=1}\n"
                +"    * Hist #0: ActivityRecord{ab50 u0 com.android.launcher3/com.android.launcher3.Launcher t50}\n";
        return raw.replace("Display #1 (activities from top to bottom):",launcher+"Display #1 (activities from top to bottom):");
    }
    static String windows(){return PublicPhysicalAuditHostTest.windows()
            .replace("ctrip.android.view/ctrip.android.view.Home",HOME).replace("ctrip.android.view/.Home",HOME)
            .replace("Window{cd u10 com.android.permissioncontroller}","Window{cd u10 "+HOME+"}")
            .replace("ActivityRecord{ce u10 com.android.permissioncontroller/.Grant t300}","ActivityRecord{cc u10 "+HOME+" t300}");}

    public static final class Rig implements ProfileOwnedTask.Platform {
        final ProfileBrokerHostTest.Fake f=new ProfileBrokerHostTest.Fake();
        final DisplayManager displays=new DisplayManager();
        final Server server=new Server(this);
        final PublicOwnGroupPolicy.Scope scope;
        final PublicOwnGroupFramework framework;
        final ProfileOwnedTask owned;
        String[] modes={"clean"};int activityReads,windowReads,recentReads,pauses,guardsAfterRecent,controllerReads;
        boolean finalGuardFailure,finalClockFailure,finalFrameworkFailure,physicalDrift,scopeDrift;
        boolean oldAuditOverload,wrongCallbackIdentity,retireOnPause;
        int rootDelta,rootDisplayDelta,rootUserDelta,rootUidDelta,leafDelta;
        Runnable onPause;long deadline=2000;long originalDeadline=2000;
        Rig()throws Exception{
            android.os.SystemClock.clock=()->f.now;
            scope=new PublicOwnGroupPolicy.Scope("00000000000000000000000000000001",ProfileBrokerHostTest.repeat('c'),GEN,10481,f.actual,900,40000,1);
            displays.values=new Display[]{display(0,1,"main","local:1000",0,0,"android",0,1224,2992),
                    display(1,1,"cover","local:1001",0,0,"android",0,1080,1272),
                    display(7,5,"hepta-bg-"+GEN,"virtual:fixture",7040,0,"com.android.shell",7,1080,2400)};
            android.app.ActivityManager.service=server;
            framework=(PublicOwnGroupFramework)allocate(PublicOwnGroupFramework.class);
            set(framework,"shell",new android.content.Context());set(framework,"displays",displays);set(framework,"scope",scope);
            set(framework,"windows",server);set(framework,"trust",server);set(framework,"activities",server);
            set(framework,"keyguardLocked",Server.class.getMethod("isKeyguardLocked"));
            set(framework,"keyguardSecure",Server.class.getMethod("isKeyguardSecure",int.class));
            set(framework,"deviceSecure",Server.class.getMethod("isDeviceSecure",int.class,int.class));
            set(framework,"deviceLocked",Server.class.getMethod("isDeviceLocked",int.class,int.class));
            set(framework,"currentUser",Server.class.getMethod("getCurrentUserId"));
            set(framework,"getIme",Server.class.getMethod("getDisplayImePolicy",int.class));
            set(framework,"getDisplayInfo",Display.class.getMethod("getDisplayInfo",DisplayInfo.class));set(framework,"infoType",DisplayInfo.class);
            set(framework,"requestedFlags",PublicOwnGroupPolicy.REQUESTED_FLAGS);set(framework,"actualFlags",7040);set(framework,"imeHide",2);set(framework,"destroyMode",1);
            PublicProfileRecentHistory.Baseline history=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(absent(),f.actual),now());
            owned=new ProfileOwnedTask(this,f.actual,GEN,REQUEST,7,history);
            owned.prepare();owned.beforeDispatch();f.launch();owned.accepted(0);yes(owned.observe(),"initial real public owner admission");
            yes(!used(),"start did not spend resample budget");
        }
        String mode(){return modes[Math.min(Math.max(activityReads-1,0),modes.length-1)];}
        boolean livePermission(){return activityReads>0&&mode().equals("permission");}
        BackgroundOwnedSingleTask.Task rootRow(){
            BackgroundOwnedSingleTask.Task r=normal(f.rootRow());
            r=copy(r,r.id+rootDelta,r.display+rootDisplayDelta,r.user+rootUserDelta,r.parent,r.uid+rootUidDelta,r.topUid,r.activities,r.token,r.cookies,r.base,r.top);
            return livePermission()?permission(r):r;
        }
        BackgroundOwnedSingleTask.Task leafRow(){BackgroundOwnedSingleTask.Task t=normal(f.leafRow());
            t=copy(t,t.id+leafDelta,t.display,t.user,t.parent,t.uid,t.topUid,t.activities,t.token,t.cookies,t.base,t.top);
            return livePermission()?permission(t):t;}
        public ProfileTarget recheck(boolean ready){return f.actual;}
        public void guard()throws Exception{
            f.guard();if(recentReads>0){guardsAfterRecent++;
                if(guardsAfterRecent==2&&finalGuardFailure)throw new ProfileTaskPolicy.Refusal("SYNTHETIC_FINAL_GUARD_REFUSAL");
                if(guardsAfterRecent==2&&finalClockFailure)f.now=originalDeadline;
            }
        }
        public long now(){return f.now;}
        public Object newCookie(){return f.newCookie();}
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            ProfileTaskPolicy.Snapshot original=f.snapshot();List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
            for(ProfileTaskPolicy.Root row:original.roots){
                if(row.id==200&&f.app){BackgroundOwnedSingleTask.Task r=rootRow();rows.add(new ProfileTaskPolicy.Root(row.id,row.display,row.user,r.activities,
                        row.visible,r.base,r.top,new int[]{f.leafId+leafDelta},new int[]{f.wrongUser?0:10},new String[]{leafRow().top},new int[][]{{0,0,1080,2400}}));}
                else rows.add(row);
            }
            String cover="com.example.cover/com.example.cover.Main";
            rows.add(new ProfileTaskPolicy.Root(101,1,0,1,false,cover,cover,new int[]{101},new int[]{0},new String[]{cover},new int[][]{{0,0,1080,1272}}));
            return new ProfileTaskPolicy.Snapshot(rows);
        }
        public ProfileTaskPolicy.Recents recents()throws Exception{throw new AssertionError("private recents fallback");}
        public String publicRecentsDump(){return f.recentsApp?recent("clean"):absent();}
        public long publicHistoryDeadline(){return originalDeadline;}
        public List<BackgroundOwnedSingleTask.Task> roots(){return f.root?Collections.singletonList(rootRow()):Collections.emptyList();}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){yes(f.rootToken.equals(token),"actual root token passed to IO");return f.app?Collections.singletonList(leafRow()):Collections.emptyList();}
        public void createRoot(Object cookie){f.createRoot(cookie);}
        public void bindRoot(Object token,Object cookie){f.bindRoot(token,cookie);}
        public void removeLeaf(Object token)throws Exception{throw new AssertionError("no device mutation permitted in read test");}
        public boolean deleteRoot(Object token)throws Exception{throw new AssertionError("no cleanup mutation permitted in read test");}
        public void pause(){pauses++;f.pause();if(onPause!=null)onPause.run();}
        public ProfilePermissionTransient.Proof permissionTransient(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf)throws Exception{
            if(livePermission())ProfilePermissionTransient.requireSameRead(f.actual,root,leaf,normal(f.rootRow()),normal(f.leafRow()));
            return null;
        }
        boolean used()throws Exception{return (Boolean)get(owned,"initializationRecentResampleUsed");}
        PublicOwnGroupPhysicalReader.InitializationRead read(boolean allowed)throws Exception{
            return PublicOwnGroupPhysicalReader.readInitialization(server,displays,null,framework,scope,f.actual,7,"hepta-bg-"+GEN,null,owned,allowed,()->deadline);
        }
        PublicOwnGroupPhysicalReader.InitializationRead readWithChangedController()throws Exception{
            String component=PublicPermissionControllerUi.COMPONENT;
            PublicPermissionControllerUi.Task first=new PublicPermissionControllerUi.Task(500,0,0,-1,10481,10481,1,server,
                    component,component,component,component,null,true,true);
            PublicPermissionControllerUi.Bound bound=PublicPermissionControllerUi.bind(
                    PublicPermissionControllerUi.fromMainActivityButton(10481,6001,500,0,900,scope.ownerSha256),
                    new PublicPermissionControllerUi.Session(scope.sha256,GEN,scope.ownerSha256,10481,10,900,40000),10481,6001,first,7,now());
            return PublicOwnGroupPhysicalReader.readInitialization(server,displays,server,framework,scope,f.actual,7,"hepta-bg-"+GEN,bound,owned,true,()->deadline);
        }
        void arm(String... sequence){modes=sequence;activityReads=windowReads=recentReads=guardsAfterRecent=0;}
        Map<?,?> diagnostics(){return (Map<?,?>)owned.evidence().get("initialization_finishing_recent_diagnostics");}
        void noRetry(){yes(pauses==0,"no pause");yes(activityReads<=1&&recentReads<=1,"no replacement read");}
        void twoReads(){yes(activityReads==2&&windowReads==2&&recentReads==2,"two complete independent dump sets");yes(pauses==1,"exactly one existing pause");yes(f.now==1020,"original 20ms pause only");}
    }
    public static final class Server implements android.os.IInterface,android.os.IBinder,android.app.IActivityTaskManager {
        final Rig r;Server(Rig r){this.r=r;}
        public android.os.IBinder asBinder(){return this;}
        public boolean isKeyguardLocked(){return false;}
        public boolean isKeyguardSecure(int user){return r.finalFrameworkFailure&&r.recentReads>0;}
        public boolean isDeviceSecure(int user,int device){return false;}
        public boolean isDeviceLocked(int user,int device){return false;}
        public int getCurrentUserId(){return 0;}
        public int getDisplayImePolicy(int id){return r.scopeDrift&&r.recentReads>0?1:2;}
        public List<Object> getAllRootTaskInfos(){r.controllerReads++;return Collections.<Object>singletonList(new ControllerRow(r.controllerReads==1?this:new Server(r)));}
        public void dump(FileDescriptor fd,String[] argv)throws IOException{
            String raw;
            if(Arrays.equals(argv,new String[]{"-a","activities"})){r.activityReads++;raw=activities();}
            else if(Arrays.equals(argv,new String[]{"-a","displays"})){r.windowReads++;raw=windows();}
            else if(Arrays.equals(argv,new String[]{"-a","recents"})){r.recentReads++;r.guardsAfterRecent=0;raw=recent(r.mode());
                if(r.physicalDrift)r.displays.values[0].state=1;
            }else throw new AssertionError("unreviewed dump request "+Arrays.toString(argv));
            android.os.ParcelFileDescriptor.write(fd,raw.getBytes(StandardCharsets.UTF_8));
        }
    }
    public static final class ControllerRow {
        public int taskId=500,displayId=0,userId=0,parentTaskId=-1,effectiveUid=10481,numActivities=1;
        public boolean visible=true,isVisible=true,isRunning=true;
        public int[] childTaskIds={500},childTaskUserIds={0};
        public String[] childTaskNames={PublicPermissionControllerUi.COMPONENT};
        public android.graphics.Rect[] childTaskBounds={new android.graphics.Rect(0,0,1224,2992)};
        public android.content.ComponentName baseActivity=new android.content.ComponentName("org.trillionnium.hepta.local","org.trillionnium.hepta.local.MainActivity");
        public android.content.ComponentName topActivity=baseActivity,realActivity=baseActivity,origActivity=null;
        public android.content.Intent baseIntent=new android.content.Intent().setComponent(baseActivity);
        public android.content.pm.ActivityInfo topActivityInfo=new android.content.pm.ActivityInfo();
        public android.window.WindowContainerToken token;
        ControllerRow(android.os.IBinder actual){
            token=new android.window.WindowContainerToken(actual);topActivityInfo.packageName="org.trillionnium.hepta.local";
            topActivityInfo.name="org.trillionnium.hepta.local.MainActivity";topActivityInfo.applicationInfo=new android.content.pm.ApplicationInfo();
            topActivityInfo.applicationInfo.uid=10481;topActivityInfo.applicationInfo.packageName=topActivityInfo.packageName;
        }
    }
    static Display display(int id,int type,String name,String unique,int flags,int owner,String pkg,int group,int width,int height){
        DisplayInfo i=new DisplayInfo();i.displayId=id;i.type=type;i.name=name;i.uniqueId=unique;i.flags=flags;i.ownerUid=owner;i.ownerPackageName=pkg;i.displayGroupId=group;
        i.removeMode=1;i.logicalWidth=width;i.logicalHeight=height;i.logicalDensityDpi=420;return new Display(i,id==1?1:2);
    }
    static void producer(Rig r,String mode)throws Exception{
        String raw=recent(mode);long began=r.now();
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw);
            PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(raw,parsed,r.f.actual,r.snapshot(),r.rootRow(),r.leafRow(),null,7,began,r.deadline,r::now)){
            PublicOwnGroupPhysicalFence.captureCurrentHistory(activities(),windows(),raw,PublicPhysicalAuditHostTest.displays(),r.f.actual,null,current);
        }
    }
    static void complete(PublicOwnGroupPhysicalReader.InitializationRead value)throws Exception{
        yes(value!=null,"replacement object exists");
        Map<?,?> map=value.physicalAudit;yes(map.size()==2&&map.containsKey(0)&&map.containsKey(1),"complete two-physical-display audit returned");
        yes(value.projection!=null,"complete framework scope returned");
    }
    public static void main(String[] args)throws Exception{
        boolean candidate=args[0].equals("candidate");
        test("authored complete target-only census passes actual producer",()->producer(new Rig(),"clean"));
        test("actual immutable finishing producer refuses original raw",()->{
            Rig r=new Rig();Throwable e=refusal(()->producer(r,"finishing"),"PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY");
            yes(e instanceof PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead,"original producer type");
            PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead t=(PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead)e;
            yes(t.root.token==r.f.rootToken&&t.leaf.token==r.f.leafToken,"producer binds actual retained tokens");
            yes(t.activityRecord.equals("ce"),"exact finishing record");r.noRetry();
        });
        test("existing stable full reader passes without pause",()->{Rig r=new Rig();complete(r.read(true));yes(r.activityReads==1&&r.windowReads==1&&r.recentReads==1,"one complete original read");r.noRetry();yes(!r.used(),"budget unspent");});
        test("APP_READY opt-in false preserves original refusal",()->{Rig r=new Rig();r.arm("finishing","clean");Throwable e=refusal(()->r.read(false),"PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY");yes(e instanceof PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead,"same typed exception");r.noRetry();yes(!r.used(),"no budget granted");});
        test("different full UID history retains original non-target read-only semantics",()->{Rig r=new Rig();r.arm("wrong_recent_uid");complete(r.read(true));r.noRetry();yes(!r.used(),"non-target row cannot spend target retry budget");});
        test("baseline/candidate real reader path difference",()->{
            Rig r=new Rig();r.arm("finishing","clean");
            if(!candidate){refusal(()->r.read(true),"PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY");r.noRetry();yes(!r.used(),"baseline has no newly spent budget");}
            else{complete(r.read(true));r.twoReads();yes(r.used(),"same lifetime budget spent");Map<?,?> d=r.diagnostics();
                yes(d!=null&&Boolean.TRUE.equals(d.get("replacement_complete")),"complete only after real replacement");
                yes(Boolean.FALSE.equals(d.get("discarded_sample_accepted"))&&Boolean.FALSE.equals(d.get("discarded_physical_audit_complete")),"discarded partial not accepted or marked complete");
                yes(Boolean.FALSE.equals(d.get("allows_input_or_cleanup")),"diagnostics no authority");}
        });
        if(candidate){
            test("final real framework refusal wins before any retry",()->{Rig r=new Rig();r.arm("finishing","clean");r.finalFrameworkFailure=true;refusal(()->r.read(true),"PUBLIC_SCOPE_CREDENTIALS_NOT_INSECURE");r.noRetry();yes(!r.used(),"final framework guard did not consume retry");});
            test("original second controller token guard wins before any retry",()->{Rig r=new Rig();r.arm("finishing","clean");refusal(()->r.readWithChangedController(),"CONTROLLER_UI_TOKEN_OR_PARENT_CHANGED");yes(r.controllerReads==2,"both original controller reads executed");r.noRetry();yes(!r.used(),"controller guard did not consume retry");});
            test("final owned coordinator guard wins before any retry",()->{Rig r=new Rig();r.arm("finishing","clean");r.finalGuardFailure=true;refusal(()->r.read(true),"SYNTHETIC_FINAL_GUARD_REFUSAL");r.noRetry();yes(!r.used(),"final owner guard did not consume retry");});
            test("final owned clock guard wins before any retry",()->{Rig r=new Rig();r.arm("finishing","clean");r.finalClockFailure=true;refusal(()->r.read(true),"PROFILE_PERMISSION_READ_DEADLINE");r.noRetry();yes(!r.used(),"final clock guard did not consume retry");});
            test("physical state changed in original dump read remains hard failure",()->{Rig r=new Rig();r.arm("finishing","clean");r.physicalDrift=true;refusal(()->r.read(true),"PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");r.noRetry();yes(!r.used(),"physical rejection cannot request retry");});
            test("same scope IME drift remains original hard failure",()->{Rig r=new Rig();r.arm("finishing","clean");r.scopeDrift=true;refusal(()->r.read(true),"PUBLIC_SCOPE_REMOVAL_IME_INVALID");r.noRetry();yes(!r.used(),"scope rejection cannot request retry");});
            test("second finishing never gets a third read",()->{Rig r=new Rig();r.arm("finishing","finishing","clean");refusal(()->r.read(true),"PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY");r.twoReads();yes(r.used(),"spent remains spent");yes(Boolean.FALSE.equals(r.diagnostics().get("replacement_complete")),"failed replacement never complete");});
            test("second permission transient never gets a third read",()->{Rig r=new Rig();r.arm("finishing","permission","clean");Throwable e=thrown(()->r.read(true));yes(e instanceof ProfilePermissionTransient.ReadChanged,"actual permission producer on second read: "+code(e));r.twoReads();yes(r.used(),"shared budget consumed");yes(Boolean.FALSE.equals(r.diagnostics().get("replacement_complete")),"second transient not complete");});
            test("second chain transient never gets a third read",()->{Rig r=new Rig();r.arm("finishing","chain","clean");Throwable e=thrown(()->r.read(true));yes(e instanceof PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged,"actual chain producer on second read: "+code(e));r.twoReads();yes(r.used(),"shared budget consumed");});
            test("later request cannot reset finishing budget",()->{Rig r=new Rig();r.arm("finishing","clean");complete(r.read(true));int pauses=r.pauses;r.arm("finishing","clean");refusal(()->r.read(true),"PROFILE_INITIALIZATION_RESAMPLE_EXHAUSTED");yes(r.pauses==pauses&&r.activityReads==1,"no second lifetime replacement");yes(Boolean.FALSE.equals(r.diagnostics().get("replacement_complete")),"new rejected attempt not complete");});
            test("prior permission resample exhausts same finishing budget",()->{Rig r=new Rig();r.arm("permission","clean");complete(r.read(true));r.twoReads();int pauses=r.pauses;r.arm("finishing","clean");refusal(()->r.read(true),"PROFILE_INITIALIZATION_RESAMPLE_EXHAUSTED");yes(r.pauses==pauses&&r.activityReads==1,"permission did not allocate separate budget");});
            test("prior chain resample exhausts same finishing budget",()->{Rig r=new Rig();r.arm("chain","clean");complete(r.read(true));r.twoReads();int pauses=r.pauses;r.arm("finishing","clean");refusal(()->r.read(true),"PROFILE_INITIALIZATION_RESAMPLE_EXHAUSTED");yes(r.pauses==pauses&&r.activityReads==1,"chain did not allocate separate budget");});
            for(String change:new String[]{"root_token","leaf_token","root_id","root_display","root_user","root_uid","root_cookie","leaf_id","leaf_display","leaf_user","leaf_uid","leaf_parent","install"}){
                test("replacement rejects changed "+change,()->{Rig r=new Rig();r.arm("finishing","clean");r.onPause=()->{
                    if(change.equals("root_token"))r.f.rootToken=new Object();if(change.equals("leaf_token"))r.f.leafToken=new Object();
                    if(change.equals("root_id"))r.rootDelta=1;if(change.equals("root_display"))r.rootDisplayDelta=1;if(change.equals("root_user"))r.rootUserDelta=1;if(change.equals("root_uid"))r.rootUidDelta=1;
                    if(change.equals("root_cookie"))r.f.missingRootCookie=true;if(change.equals("leaf_id"))r.leafDelta=1;
                    if(change.equals("leaf_display"))r.f.wrongDisplay=true;if(change.equals("leaf_user"))r.f.wrongUser=true;if(change.equals("leaf_uid"))r.f.wrongUid=true;if(change.equals("leaf_parent"))r.f.wrongParent=true;
                    if(change.equals("install"))r.f.actual=ProfileBrokerHostTest.target(11,1010367);
                };Throwable e=thrown(()->r.read(true));yes(e instanceof ProfileTaskPolicy.Refusal,"retained identity refused "+change+": "+code(e));yes(r.pauses==1&&r.activityReads<=2,"no extra budget");yes(r.used(),"failed identity retains spent budget");yes(Boolean.FALSE.equals(r.diagnostics().get("replacement_complete")),"wrong identity not complete");});
            }
            test("insufficient original deadline refuses before pause",()->{Rig r=new Rig();r.arm("finishing","clean");r.deadline=r.originalDeadline=1020;refusal(()->r.read(true),"PROFILE_PERMISSION_READ_DEADLINE");r.noRetry();yes(r.used(),"attempted retry budget never refunded");});
            test("elapsed original deadline after pause has no second read",()->{Rig r=new Rig();r.arm("finishing","clean");r.deadline=r.originalDeadline=1021;r.onPause=()->r.f.now=1021;refusal(()->r.read(true),"PROFILE_PERMISSION_READ_DEADLINE");yes(r.pauses==1&&r.activityReads==1,"no expired replacement");});
            test("external deadline extension cannot extend pinned original deadline",()->{Rig r=new Rig();r.arm("finishing","clean");r.deadline=r.originalDeadline=1021;r.onPause=()->{r.deadline=9000;r.f.now=1021;};refusal(()->r.read(true),"PROFILE_PERMISSION_READ_DEADLINE");yes(r.activityReads==1&&r.pauses==1,"fixed original deadline retained");});
            test("cancel during existing pause refuses without new read",()->{Rig r=new Rig();r.arm("finishing","clean");r.onPause=()->r.f.cancel=true;refusal(()->r.read(true),"CANCELLED");yes(r.activityReads==1&&r.pauses==1,"no postcancel read");});
            for(String mode:new String[]{"foreign","live_permission","wrong_recent_parent"})test("unclassified original raw "+mode+" has no retry",()->{Rig r=new Rig();r.arm(mode,"clean");Throwable e=thrown(()->r.read(true));yes(!(e instanceof PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead),"not exact finishing signal "+mode);r.noRetry();yes(!r.used(),"unclassified raw no new budget");});
        }
        JSONObject out=new JSONObject().put("schema","hepta.finishing-recent-host-qualification.v1").put("mode",args[0]).put("cases",cases.size())
                .put("assertions",assertions).put("all_pass",true).put("names",new JSONArray(cases)).put("phone_contacted",false)
                .put("production_shadow_classes",false).put("actual_android_framework_lifecycle_executed",false)
                .put("real_producer_reader_coordinator_executed",true).put("unsafe_allocation_scope","actual Framework object only; Android IO methods explicit fixtures");
        Files.write(Paths.get(args[1]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
