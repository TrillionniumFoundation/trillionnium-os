package org.trillionnium.hepta.background;

import java.io.FileDescriptor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import android.view.Display;
import android.view.DisplayInfo;
import android.hardware.display.DisplayManager;

/** Executes the real task reader, binder-bound controller and complete physical
 * audit against explicit Android IO ports. It performs no Android actions. */
public final class BackgroundControlPermissionHostTest {
    static final int UID=10481,PID=6001,TASK=500,DISPLAY=42,OWNED=7;
    static final String GEN="11111111-2222-3333-4444-555555555555";
    static final String OWNER=repeat('a'),SCOPE=repeat('b');
    static final String COMPONENT=PublicPermissionControllerUi.BACKGROUND_COMPONENT;
    static final String NAME="Hepta background controller",UNIQUE="virtual:android,hepta-control,42";
    static int checks;static final List<String> cases=new ArrayList<String>();
    interface Work {void run()throws Exception;}
    static String repeat(char c){char[] b=new char[64];Arrays.fill(b,c);return new String(b);}
    static void yes(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);System.out.println("PASS "+name);}
    static void refuses(Work work,String code)throws Exception{
        try{work.run();throw new AssertionError("accepted "+code);}catch(IllegalArgumentException|IOException e){
            yes(code.equals(e.getMessage()),"expected "+code+" got "+e);}
    }
    static PublicPermissionControllerUi.Locator locator(){return PublicPermissionControllerUi.fromBackgroundControlButton(
            UID,PID,TASK,DISPLAY,900,OWNER,UNIQUE,NAME,GEN);}
    static PublicPermissionControllerUi.Session scope(){return new PublicPermissionControllerUi.Session(SCOPE,GEN,OWNER,UID,10,900,40000);}
    static Display display(int id,int type,String name,String unique,int flags){
        DisplayInfo i=new DisplayInfo();i.displayId=id;i.type=type;i.name=name;i.uniqueId=unique;i.flags=flags;
        i.logicalWidth=1080;i.logicalHeight=2400;i.logicalDensityDpi=420;return new Display(i,id==1?1:2);
    }
    public static final class Row {
        public int taskId=TASK,displayId=DISPLAY,userId=0,parentTaskId=-1,effectiveUid=UID,numActivities=1;
        public boolean visible=true,isVisible=true,isRunning=true;
        public int[] childTaskIds={TASK},childTaskUserIds={0};
        public String[] childTaskNames={COMPONENT};
        public android.graphics.Rect[] childTaskBounds={new android.graphics.Rect(0,0,1080,2400)};
        public android.content.ComponentName baseActivity=new android.content.ComponentName("org.trillionnium.hepta.local","org.trillionnium.hepta.local.BackgroundControlActivity");
        public android.content.ComponentName topActivity=baseActivity,realActivity=baseActivity,origActivity=null;
        public android.content.Intent baseIntent=new android.content.Intent().setComponent(baseActivity).setFlags(PublicPermissionControllerUi.BACKGROUND_FLAGS);
        public android.content.pm.ActivityInfo topActivityInfo=new android.content.pm.ActivityInfo();
        public android.window.WindowContainerToken token;
        Row(android.os.IBinder binder){
            token=new android.window.WindowContainerToken(binder);topActivityInfo.packageName="org.trillionnium.hepta.local";
            topActivityInfo.name="org.trillionnium.hepta.local.BackgroundControlActivity";
            topActivityInfo.taskAffinity=UID+":"+PublicPermissionControllerUi.BACKGROUND_AFFINITY;
            topActivityInfo.applicationInfo=new android.content.pm.ApplicationInfo();topActivityInfo.applicationInfo.uid=UID;
            topActivityInfo.applicationInfo.packageName=topActivityInfo.packageName;
        }
    }
    static String activities(){return PublicPhysicalAuditHostTest.activities().replace("\nActivityTaskSupervisor state:",
            "\nDisplay #42 (activities from top to bottom):\n  * Task{fa #500 type=standard A=10481:org.trillionnium.hepta.local.background_control U=0 visible=true sz=1}\n"
            +"    * Hist #0: ActivityRecord{fb u0 "+COMPONENT+" t500}\n\nActivityTaskSupervisor state:");}
    static String recents(){
        String row="  * Recent #3: Task{fa #500 type=standard A=10481:org.trillionnium.hepta.local.background_control}\n"
                +"    userId=0 effectiveUid=10481 mCallingUid=10481\n"
                +"    affinity=10481:org.trillionnium.hepta.local.background_control\n"
                +"    intent={flg=0x18800000 cmp="+COMPONENT+"}\n    taskId=500 rootTaskId=500\n"
                +"    Activities=[ActivityRecord{fb u0 "+COMPONENT+" t500}]\n"
                +"    mActivityComponent="+COMPONENT+"\n    lastDisplayId=42\n";
        return PublicPhysicalAuditHostTest.recents(true).replace("  Visible recent tasks (most recent first):\n",row+"  Visible recent tasks (most recent first):\n");
    }
    public static final class Server implements android.os.IInterface,android.os.IBinder,android.app.IActivityTaskManager {
        final Rig r;Server(Rig r){this.r=r;}
        public android.os.IBinder asBinder(){return this;}
        public List<Object> getAllRootTaskInfos(){r.reads++;return Collections.<Object>singletonList(r.row);}
        public void dump(FileDescriptor fd,String[] args)throws IOException{
            r.dumps++;String text;
            if(Arrays.equals(args,new String[]{"-a","activities"}))text=r.activities;
            else if(Arrays.equals(args,new String[]{"-a","displays"}))text=r.windows;
            else if(Arrays.equals(args,new String[]{"-a","recents"})){text=r.recents;if(r.afterRecents!=null)r.afterRecents.run();}
            else throw new AssertionError("unexpected operation "+Arrays.toString(args));
            android.os.ParcelFileDescriptor.write(fd,text.getBytes(StandardCharsets.UTF_8));
        }
    }
    static final class Rig {
        final Server server=new Server(this);final Row row=new Row(server);final DisplayManager displays=new DisplayManager();
        String activities=activities(),windows=PublicPhysicalAuditHostTest.windows(),recents=recents();
        int reads,dumps;Runnable afterRecents;
        Rig(){displays.values=new Display[]{display(0,1,"main","local:1000",0),display(1,1,"cover","local:1001",0),
                display(7,5,"app","virtual:owned",7040),display(DISPLAY,5,NAME,UNIQUE,7040)};
            android.app.ActivityManager.service=server;}
        PublicPermissionControllerUi.Task read()throws Exception{
            return BackgroundTaskOrganizer.readOnlyControllerTask(server,displays,TASK,DISPLAY,()->40000L);}
        PublicPermissionControllerUi.Bound bind()throws Exception{return PublicPermissionControllerUi.bind(
                PublicPermissionControllerUi.Locator.fromWire(locator().wire()),scope(),UID,PID,read(),OWNED,1000);}
        Map<Integer,String> audit(PublicPermissionControllerUi.Bound b)throws Exception{
            return PublicOwnGroupPhysicalReader.readControllerInitialization(server,displays,server,10,b,()->40000L);}
    }
    static PublicPermissionControllerUi.Task changed(PublicPermissionControllerUi.Task t,String field){
        String other="com.example.foreign/com.example.foreign.Main";
        return new PublicPermissionControllerUi.Task(t.id+(field.equals("task")?1:0),t.display+(field.equals("display")?1:0),
                field.equals("user")?10:t.user,field.equals("parent")?99:t.parent,t.uid+(field.equals("uid")?1:0),
                t.topUid+(field.equals("topUid")?1:0),t.activities+(field.equals("activities")?1:0),field.equals("token")?new Object():t.token,
                field.equals("intent")?other:t.intentComponent,field.equals("base")?other:t.base,field.equals("top")?other:t.top,
                field.equals("real")?other:t.real,field.equals("orig")?other:t.orig,!field.equals("running"),!field.equals("visible"),
                field.equals("state")?null:t.backgroundState);
    }
    public static void main(String[] args)throws Exception {
        test("legacy main locator remains byte compatible",()->{
            String expected="hepta.main-activity-start-locator.v1|main_activity_user_button|10481|6001|500|0|900|"+OWNER;
            PublicPermissionControllerUi.Locator l=PublicPermissionControllerUi.fromMainActivityButton(UID,PID,TASK,0,900,OWNER);
            yes(expected.equals(l.wire()),"legacy wire changed");yes(expected.equals(PublicPermissionControllerUi.Locator.fromWire(expected).wire()),"legacy parse changed");
            String c=PublicPermissionControllerUi.COMPONENT;Object token=new Object();
            PublicPermissionControllerUi.Task t=new PublicPermissionControllerUi.Task(TASK,0,0,-1,UID,UID,1,token,c,c,c,c,null,true,true);
            PublicPermissionControllerUi.Bound b=PublicPermissionControllerUi.bind(l,scope(),UID,PID,t,OWNED,1000);b.recheck(t,1001);
            yes(c.equals(b.evidence().get("component")),"legacy component changed");
        });
        test("background wire and actual Android reader bind exact virtual controller",()->{
            Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();yes(r.reads==1,"full ATM read required");
            yes(COMPONENT.equals(b.evidence().get("component")),"component lost");yes(((Integer)b.evidence().get("display_id"))==DISPLAY,"display lost");
            yes(Boolean.FALSE.equals(b.evidence().get("physical_input_authorized")),"physical authority granted");
            yes(locator().wire().equals(PublicPermissionControllerUi.Locator.fromWire(locator().wire()).wire()),"background wire changed");
        });
        test("background control cannot be placed on either physical display",()->{
            for(int d:new int[]{0,1})refuses(()->PublicPermissionControllerUi.fromBackgroundControlButton(UID,PID,TASK,d,900,OWNER,UNIQUE,NAME,GEN),"CONTROLLER_UI_LOCATOR_INVALID");
        });
        test("main source cannot claim a virtual display",()->refuses(()->PublicPermissionControllerUi.fromMainActivityButton(UID,PID,TASK,DISPLAY,900,OWNER),"CONTROLLER_UI_LOCATOR_INVALID"));
        test("unknown or mixed locator source refuses",()->{
            refuses(()->PublicPermissionControllerUi.Locator.fromWire(locator().wire().replace("background_control_user_button","main_activity_user_button")),"CONTROLLER_UI_LOCATOR_SOURCE");
            refuses(()->PublicPermissionControllerUi.Locator.fromWire(locator().wire()+"|extra"),"CONTROLLER_UI_LOCATOR_SOURCE");
        });
        test("noncanonical integer and invalid encoding refuse",()->{
            refuses(()->PublicPermissionControllerUi.Locator.fromWire(locator().wire().replace("|10481|","|010481|")),"CONTROLLER_UI_LOCATOR_INTEGER");
            String wire=locator().wire();refuses(()->PublicPermissionControllerUi.Locator.fromWire(wire.substring(0,wire.lastIndexOf('|')+1)+"_w"),"CONTROLLER_UI_LOCATOR_ENCODING");
        });
        test("background locator requires virtual unique id and generation",()->{
            refuses(()->PublicPermissionControllerUi.fromBackgroundControlButton(UID,PID,TASK,DISPLAY,900,OWNER,"local:42",NAME,GEN),"CONTROLLER_UI_BACKGROUND_LOCATOR_INVALID");
            refuses(()->PublicPermissionControllerUi.fromBackgroundControlButton(UID,PID,TASK,DISPLAY,900,OWNER,UNIQUE,NAME,"invalid"),"CONTROLLER_UI_BACKGROUND_LOCATOR_INVALID");
        });
        for(String field:new String[]{"task","display","user","uid","topUid","activities","intent","base","top","real","orig","running","visible"})
            test("actual "+field+" cannot differ from controller ownership",()->{
                Rig r=new Rig();refuses(()->PublicPermissionControllerUi.bind(locator(),scope(),UID,PID,changed(r.read(),field),OWNED,1000),"CONTROLLER_UI_ACTUAL_TASK_INVALID");});
        for(String field:new String[]{"parent","state"})test("background "+field+" is required",()->{
            Rig r=new Rig();refuses(()->PublicPermissionControllerUi.bind(locator(),scope(),UID,PID,changed(r.read(),field),OWNED,1000),"CONTROLLER_UI_BACKGROUND_STATE_MISSING");});
        test("manifest affinity spelling remains compatible",()->{Rig r=new Rig();
            r.row.topActivityInfo.taskAffinity=PublicPermissionControllerUi.BACKGROUND_AFFINITY;
            PublicPermissionControllerUi.Bound b=r.bind();yes(r.audit(b).size()==2,"full physical audit");b.recheck(r.read(),1001);});
        for(String affinity:new String[]{"10482:"+PublicPermissionControllerUi.BACKGROUND_AFFINITY,
                "10481:10481:"+PublicPermissionControllerUi.BACKGROUND_AFFINITY,
                "010481:"+PublicPermissionControllerUi.BACKGROUND_AFFINITY,
                "10481:"+PublicPermissionControllerUi.BACKGROUND_AFFINITY+".foreign"})
            test("reject noncanonical runtime affinity "+affinity,()->{Rig r=new Rig();r.row.topActivityInfo.taskAffinity=affinity;
                refuses(r::bind,"CONTROLLER_UI_BACKGROUND_IDENTITY_CHANGED");});
        test("same task id cannot replace the actual binder",()->{Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();
            refuses(()->b.recheck(changed(r.read(),"token"),1001),"CONTROLLER_UI_TOKEN_OR_PARENT_CHANGED");
            refuses(()->b.recheck(r.read(),1002),"CONTROLLER_UI_LEASE_OR_CLOCK");});
        test("peer pid and uid are authenticated independently",()->{Rig r=new Rig();
            refuses(()->PublicPermissionControllerUi.bind(locator(),scope(),UID,PID+1,r.read(),OWNED,1000),"CONTROLLER_UI_CALLER_BINDING");
            refuses(()->PublicPermissionControllerUi.bind(locator(),scope(),UID+1,PID,r.read(),OWNED,1000),"CONTROLLER_UI_CALLER_BINDING");});
        test("controller display cannot be the app operation display",()->{Rig r=new Rig();
            refuses(()->PublicPermissionControllerUi.bind(locator(),scope(),UID,PID,r.read(),DISPLAY,1000),"CONTROLLER_UI_ACTUAL_TASK_INVALID");});
        for(String field:new String[]{"unique","name","flags","type","valid","launchMode","affinity","intentFlags"})
            test("actual background "+field+" change refuses",()->{
                Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();Display d=r.displays.getDisplay(DISPLAY);
                if(field.equals("unique"))d.info.uniqueId="virtual:recycled";if(field.equals("name"))d.info.name="other";
                if(field.equals("flags"))d.info.flags=0;if(field.equals("type"))d.info.type=1;if(field.equals("valid"))d.valid=false;
                if(field.equals("launchMode"))r.row.topActivityInfo.launchMode=2;if(field.equals("affinity"))r.row.topActivityInfo.taskAffinity="org.trillionnium.hepta.local";
                if(field.equals("intentFlags"))r.row.baseIntent.setFlags(0x10000000);
                refuses(()->b.recheck(r.read(),1001),"CONTROLLER_UI_BACKGROUND_IDENTITY_CHANGED");});
        test("virtual query never silently uses the legacy physical reader",()->{Rig r=new Rig();
            refuses(()->BackgroundTaskOrganizer.readOnlyControllerTask(r.server,TASK,DISPLAY,()->40000L),"CONTROLLER_UI_QUERY_INVALID");});
        test("missing live virtual display refuses",()->{Rig r=new Rig();r.displays.values=Arrays.copyOf(r.displays.values,3);
            refuses(r::read,"CONTROLLER_UI_BACKGROUND_DISPLAY_MISSING");});
        test("activity alias refuses before display binding",()->{Rig r=new Rig();r.row.topActivityInfo.targetActivity="org.trillionnium.hepta.local.MainActivity";
            refuses(r::read,"CONTROLLER_UI_BACKGROUND_ALIAS_REFUSED");});
        test("actual ATM display mismatch refuses",()->{Rig r=new Rig();r.row.displayId=DISPLAY+1;
            refuses(r::read,"CONTROLLER_UI_GLOBAL_TASK_AMBIGUOUS");});
        test("complete initialization brackets dumps with real task and display checks",()->{Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();
            Map<Integer,String> audit=r.audit(b);yes(audit.size()==2&&audit.containsKey(0)&&audit.containsKey(1),"physical projection incomplete");
            yes(r.reads==3&&r.dumps==3,"complete before/after reader not used");});
        test("display recycled during dumps refuses after the read",()->{Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();
            r.afterRecents=()->r.displays.getDisplay(DISPLAY).info.uniqueId="virtual:recycled";
            refuses(()->r.audit(b),"CONTROLLER_UI_BACKGROUND_IDENTITY_CHANGED");yes(r.dumps==3,"full read did not occur");});
        test("task binder replaced during dumps refuses after the read",()->{Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();
            r.afterRecents=()->r.row.token=new android.window.WindowContainerToken(new Server(r));
            refuses(()->r.audit(b),"CONTROLLER_UI_TOKEN_OR_PARENT_CHANGED");});
        test("missing control hierarchy cannot be reported as initialized",()->{Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();
            r.activities=PublicPhysicalAuditHostTest.activities();refuses(()->r.audit(b),"CONTROLLER_UI_DISPLAY_NOT_IN_HIERARCHY");});
        test("different controller activity in raw hierarchy refuses",()->{Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();
            r.activities=r.activities.replace("ActivityRecord{fb u0 "+COMPONENT,"ActivityRecord{fb u0 com.example.foreign/.Main");
            refuses(()->r.audit(b),"CONTROLLER_UI_ACTIVITY_NOT_UNIQUE");});
        test("main screen task and focus continue to contribute to the physical audit",()->{Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();
            Map<Integer,String> before=r.audit(b);r.windows=r.windows.replace("mImeInputTarget=null","mImeInputTarget=Window{ae u0 input}");
            yes(!before.equals(r.audit(b)),"main screen observation was discarded");});
        test("background controller cannot escape to physical main",()->{Rig r=new Rig();PublicPermissionControllerUi.Bound b=r.bind();
            String row="  * Task{fa #500 type=standard A=10481:org.trillionnium.hepta.local.background_control U=0 visible=true sz=1}\n"
                    +"    * Hist #0: ActivityRecord{fb u0 "+COMPONENT+" t500}\n";
            r.activities=PublicPhysicalAuditHostTest.activities().replace("Display #1 (activities from top to bottom):",row+"Display #1 (activities from top to bottom):");
            refuses(()->r.audit(b),"PHYSICAL_BACKGROUND_TASK_ESCAPED");});
        System.out.println("{\"all_pass\":true,\"cases\":"+cases.size()+",\"assertions\":"+checks+",\"phone_operations\":0}");
    }
}
