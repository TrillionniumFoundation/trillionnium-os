package org.trillionnium.hepta.background;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Production owner/history/proof/census replay with explicit Android IO ports.
 * The owned Recents row is the unmodified v185 failure except its list ordinal.
 * No private refusal or permission Proof is manufactured by this test. */
public final class FinishingPermissionDrain186HostTest {
    static final int ROOT=2946,LEAF=1000076,DISPLAY=311;
    static final String RECORD="173885302",REQUESTER="196495011";
    static final String HOME="ctrip.android.view/ctrip.android.publicproduct.home.view.CtripHomeActivity",PERM=ProfilePermissionTransient.COMPONENT;
    static String actualRow;
    static int assertions;
    static final List<String> cases=new ArrayList<String>();
    interface Work{void run()throws Exception;}
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);System.out.println("PASS "+name);}
    static Throwable refused(Work work)throws Exception{
        try{work.run();throw new AssertionError("expected refusal");}
        catch(AssertionError e){throw e;}catch(Throwable e){return e;}
    }
    static String code(Throwable e){return String.valueOf(e.getMessage());}
    static String mapped(String raw){
        return raw.replace(FinishingRecentHostTest.HOME,HOME).replace("Display #7 (","Display #311 (").replace("mDisplayId=7","mDisplayId=311")
            .replace("#200 ","#2946 ").replace("#300 ","#1000076 ").replace("t300","t1000076")
            .replace("Task{ba #101 type=standard U=0","Task{ba #101 type=standard A=10368:com.example.cover U=0")
            .replace("ActivityRecord{ce ","ActivityRecord{173885302 ").replace("ActivityRecord{cc ","ActivityRecord{196495011 ");
    }
    static String absent(){
        String raw=FinishingRecentHostTest.absent();
        raw=raw.substring(0,raw.indexOf("  Visible recent tasks (most recent first):\n"));
        raw=raw.replace("    intent=","    autoRemoveRecents=false isPersistable=true activityType=1\n    intent=")
            .replace(ProfileTarget.CTRIP+"/.Main",HOME)
            .replace("taskId=100 rootTaskId=100\n    Activities=[]",
                    "taskId=100 rootTaskId=100\n    Activities=[ActivityRecord{ab u0 "+HOME+" t100}]")
            .replace("taskId=101 rootTaskId=101\n    Activities=[]",
                    "taskId=101 rootTaskId=101\n    Activities=[ActivityRecord{bb u0 com.example.cover/.Main t101}]");
        return raw+"  * Recent #2: Task{dd #401 type=standard A=1010367:ctrip.android.view}\n"
            +"    userId=10 effectiveUid=1010367 mCallingUid=0\n"
            +"    affinity=1010367:ctrip.android.view\n"
            +"    autoRemoveRecents=false isPersistable=true activityType=1\n"
            +"    intent={flg=0x18000000 cmp="+FinishingRecentHostTest.SPLASH+"}\n"
            +"    taskId=401 rootTaskId=401\n    Activities=[]\n"
            +"    mActivityComponent="+FinishingRecentHostTest.SPLASH+"\n"
            +"    hasChildPipActivity=false\n    isPerceptible=false\n"
            +"    lastActiveTime=2000 (inactive for 0s)\n    lastDisplayId=9\n";
    }
    static String finishing(){return actualRow.replaceFirst("  \\* Recent #0:","  * Recent #3:");}
    static String clean(){
        String suffix=", ActivityRecord{"+RECORD+" u10 com.android.permissioncontroller/.permission.ui.GrantPermissionsActivity t"+LEAF+" f}}";
        yes(actualRow.contains(suffix),"original exact finishing row is present");
        return finishing().replace(suffix,"");
    }
    static String currentHome(String value){return FinishingRecentHostTest.HOME.equals(value)?HOME:value;}
    static final class Rig implements ProfileOwnedTask.Platform {
        final ProfileBrokerHostTest.Fake f=new ProfileBrokerHostTest.Fake();
        final PublicProfileRecentHistory.Baseline history;
        final ProfileOwnedTask owned;
        final FinishingRecentHostTest.Rig physical;
        final Server server=new Server(this);
        String[] modes={"clean"};int phase,rawReads,proofs,snapshots,pauses;
        String rawMutation,strictMutation;Runnable onPause;
        int rootDelta,rootDisplayDelta,rootUserDelta,rootUidDelta;
        long deadline=2500,readCost;boolean armed,escapePhysical,unknownFocus;
        Rig()throws Exception{
            physical=new FinishingRecentHostTest.Rig();
            physical.displays.values[2]=FinishingRecentHostTest.display(DISPLAY,5,
                "hepta-bg-"+FinishingRecentHostTest.GEN,"virtual:fixture",7040,0,"com.android.shell",DISPLAY,1080,2400);
            android.os.SystemClock.clock=()->f.now;
            android.app.ActivityManager.service=server;
            history=new PublicProfileRecentHistory.Baseline(
                PublicProfileRecentHistory.currentTargetHistory(absent(),f.actual,snapshot(),f.now,deadline,this::now),now());
            yes(history.requiresCurrentRead(),"actual current dormant history branch required");
            owned=new ProfileOwnedTask(this,f.actual,FinishingRecentHostTest.GEN,FinishingRecentHostTest.REQUEST,DISPLAY,history);
            owned.prepare();owned.beforeDispatch();f.launch();owned.accepted(0);
            yes(owned.observe(),"initial original live owner admitted");
        }
        String mode(){return modes[Math.min(phase,modes.length-1)];}
        boolean permission(){return armed&&mode().equals("bound");}
        BackgroundOwnedSingleTask.Task rootRow(){
            BackgroundOwnedSingleTask.Task t=FinishingRecentHostTest.normal(f.rootRow());
            t=FinishingRecentHostTest.copy(t,ROOT+rootDelta,DISPLAY+rootDisplayDelta,t.user+rootUserDelta,
                t.parent,t.uid+rootUidDelta,t.topUid,t.activities,t.token,t.cookies,currentHome(t.base),currentHome(t.top));
            return permission()?FinishingRecentHostTest.permission(t):t;
        }
        BackgroundOwnedSingleTask.Task leafRow(){
            BackgroundOwnedSingleTask.Task t=FinishingRecentHostTest.normal(f.leafRow());
            t=FinishingRecentHostTest.copy(t,t.id==300?LEAF:t.id,t.display==7?DISPLAY:t.display,t.user,
                t.parent==200?ROOT:t.parent,t.uid,t.topUid,t.activities,t.token,t.cookies,currentHome(t.base),currentHome(t.top));
            return permission()?FinishingRecentHostTest.permission(t):t;
        }
        public ProfileTarget recheck(boolean ready){return f.actual;}
        public void guard()throws Exception{f.guard();}
        public long now(){return f.now;}
        public Object newCookie(){return f.newCookie();}
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            snapshots++;List<ProfileTaskPolicy.Root> out=new ArrayList<ProfileTaskPolicy.Root>();
            for(ProfileTaskPolicy.Root row:f.snapshot().roots){
                if(row.id==200){
                    BackgroundOwnedSingleTask.Task r=rootRow();
                    out.add(new ProfileTaskPolicy.Root(r.id,r.display,r.user,r.activities,r.visible,r.base,r.top,
                        new int[]{f.app?leafRow().id:r.id},new int[]{f.app?leafRow().user:0},
                        new String[]{f.app?leafRow().top:"unknown"},new int[][]{{0,0,1080,2400}}));
                }else if(row.display==7){
                    out.add(new ProfileTaskPolicy.Root(row.id,DISPLAY,row.user,row.activities,row.visible,row.base,row.top,
                        new int[]{403},new int[]{10},new String[]{HOME},new int[][]{{0,0,1080,2400}}));
                }else out.add(row);
            }
            String cover="com.example.cover/com.example.cover.Main";
            out.add(new ProfileTaskPolicy.Root(101,1,0,1,false,cover,cover,new int[]{101},new int[]{0},new String[]{cover},new int[][]{{0,0,1080,1272}}));
            return new ProfileTaskPolicy.Snapshot(out);
        }
        public ProfileTaskPolicy.Recents recents(){throw new AssertionError("no private-history fallback");}
        String change(String row,String mutation){
            if(mutation==null)return row;
            if(mutation.equals("record"))return row.replace(RECORD,"173885303");
            if(mutation.equals("requester"))return row.replace(REQUESTER,"196495012");
            if(mutation.equals("uid"))return row.replace("effectiveUid=u10a367","effectiveUid=u10a368");
            if(mutation.equals("user"))return row.replace("userId=10 effectiveUid=u10a367","userId=0 effectiveUid=10367");
            if(mutation.equals("display"))return row.replace("lastDisplayId=311","lastDisplayId=0");
            if(mutation.equals("parent"))return row.replace("rootTaskId=2946","rootTaskId=2947");
            if(mutation.equals("not_finishing"))return row.replace(" t1000076 f}}"," t1000076}");
            if(mutation.equals("exiting_suffix"))return row.replace(" t1000076 f}}"," t1000076 f} isExiting}");
            if(mutation.equals("foreign_before"))return row.replace(HOME,"com.example.foreign/com.example.foreign.Main");
            if(mutation.equals("foreign_after"))return row.replace(" t1000076 f}}]",
                " t1000076 f}}, ActivityRecord{aa010 u10 com.example.foreign/com.example.foreign.Main t1000076}]");
            if(mutation.equals("duplicate_after"))return row.replace(" t1000076 f}}]",
                " t1000076 f}}, ActivityRecord{"+REQUESTER+" u10 "+HOME+" t1000076}]");
            if(mutation.equals("strict_foreign"))return row.replace("Activities=[ActivityRecord{"+REQUESTER+" u10 "+HOME,
                "Activities=[ActivityRecord{"+REQUESTER+" u10 com.example.foreign/com.example.foreign.Main");
            throw new AssertionError("unknown fixture mutation "+mutation);
        }
        public String publicRecentsDump(){
            if(armed){rawReads++;f.now+=readCost;}
            if(!f.recentsApp)return absent();
            String row=armed&&!mode().equals("clean")?finishing():clean();
            if(armed&&phase>0)row=change(row,rawMutation);
            if(armed&&rawReads==4)row=change(row,strictMutation);
            return absent()+row;
        }
        public long publicHistoryDeadline(){return deadline;}
        public List<BackgroundOwnedSingleTask.Task> roots(){return f.root?Collections.singletonList(rootRow()):Collections.emptyList();}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){
            yes(token==f.rootToken,"current actual retained root Binder");
            if(!f.app)return Collections.emptyList();
            if(f.extraChild)return Arrays.asList(leafRow(),leafRow());
            return Collections.singletonList(leafRow());
        }
        public void createRoot(Object cookie){f.createRoot(cookie);}
        public void bindRoot(Object token,Object cookie){f.bindRoot(token,cookie);}
        public void removeLeaf(Object token){throw new AssertionError("read-only test forbids leaf effect");}
        public boolean deleteRoot(Object token){throw new AssertionError("read-only test forbids root effect");}
        public void pause(){pauses++;f.pause();phase++;if(onPause!=null)onPause.run();}
        public ProfilePermissionTransient.Proof permissionTransient(BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf)throws Exception{
            if(!permission())return null;
            ProfilePermissionTransient.Authority authority=new ProfilePermissionTransient.Authority(10,1010335,
                ProfilePermissionTransient.PACKAGE,ProfilePermissionTransient.APK,ProfilePermissionTransient.APK_SHA,
                ProfilePermissionTransient.SIGNER,330000000L,true,true,true,true);
            ProfilePermissionTransient.Proof p=ProfilePermissionTransient.verify(
                mapped(PermissionPairRecentHostTest.permissionActivities()),f.actual,root,leaf,authority,now(),now());
            proofs++;return p;
        }
        void arm(String... values){modes=values;phase=rawReads=proofs=snapshots=pauses=0;armed=true;}
        String run()throws Exception{return owned.initializationStateWithHistoryRetry(deadline);}
        Map<?,?> drain(){return (Map<?,?>)owned.evidence().get("initialization_finishing_drain");}
        boolean used()throws Exception{return (Boolean)FinishingRecentHostTest.get(owned,"initializationRecentResampleUsed");}
        boolean failed()throws Exception{return (Boolean)FinishingRecentHostTest.get(history,"failed");}
        void noEffects(){yes(f.mutations.equals(Arrays.asList("create","bind")),"no new launch/input/cleanup effect");}
        PublicOwnGroupPhysicalReader.InitializationRead physicalRead()throws Exception{
            return PublicOwnGroupPhysicalReader.readInitialization(server,physical.displays,null,physical.framework,
                physical.scope,f.actual,DISPLAY,"hepta-bg-"+FinishingRecentHostTest.GEN,null,owned,false,()->deadline);
        }
    }
    public static final class Server implements android.os.IInterface,android.os.IBinder {
        final Rig r;Server(Rig r){this.r=r;}
        public android.os.IBinder asBinder(){return this;}
        public void dump(FileDescriptor fd,String[] args)throws IOException{
            String raw;
            if(Arrays.equals(args,new String[]{"-a","activities"})){
                raw=mapped(FinishingRecentHostTest.activities());
                if(r.escapePhysical)raw=raw.replace("ActivityRecord{ab u0","ActivityRecord{ab u10");
            }else if(Arrays.equals(args,new String[]{"-a","displays"})){
                raw=mapped(FinishingRecentHostTest.windows());
                if(r.unknownFocus)raw=raw.replace("mFocusedApp=ActivityRecord{ab u0","mFocusedApp=ActivityRecord{zz u0");
            }else if(Arrays.equals(args,new String[]{"-a","recents"}))raw=r.publicRecentsDump();
            else throw new AssertionError("unknown Android IO read "+Arrays.toString(args));
            android.os.ParcelFileDescriptor.write(fd,raw.getBytes(StandardCharsets.UTF_8));
        }
    }
    static void completed(Rig r)throws Exception{
        yes("APP_READY".equals(r.run()),"strict final app ready");
        yes(r.used()&&r.pauses>=2&&r.rawReads>=4,"one event consumed; residual observed; fresh strict final read");
        yes(!r.failed(),"discarded samples did not poison valid baseline");
        Map<?,?> d=r.drain();yes(d!=null&&Boolean.TRUE.equals(d.get("strict_replacement_complete")),"strict replacement explicitly complete");
        yes(Boolean.FALSE.equals(d.get("discarded_sample_accepted"))&&Boolean.FALSE.equals(d.get("allows_input_or_cleanup")),"rejected rows grant no authority");
        r.noEffects();
    }
    public static void main(String[] args)throws Exception{
        boolean candidate="candidate".equals(args[0]);
        actualRow=new String(Files.readAllBytes(Paths.get(args[2])),StandardCharsets.UTF_8);
        yes(ProfileIdentity.sha(actualRow).equals("b48178f4a005c8ad1746ea961be4d20c23af3728536b79daceb630299a68ea99"),"unaltered actual v185 owned row SHA");
        test("actual row reproduces CHAIN to same finishing null proof transition",()->{
            Rig r=new Rig();r.arm("bound","residual","clean");
            if(candidate){completed(r);yes(r.proofs==1&&r.rawReads==4&&r.pauses==2,"exact real-shape sequence and final ordinary read");}
            else{Throwable t=refused(r::run);yes("PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY".equals(code(t)),"v185 same terminal refusal");
                yes(r.proofs==1&&r.rawReads==2&&r.pauses==1&&r.failed(),"v185 consumes one read then latches");r.noEffects();}
        });
        test("ordinary initialization remains strict on the original finishing row",()->{
            Rig r=new Rig();r.arm("bound","residual","clean");
            refused(()->r.owned.initializationState(r.deadline));
            yes(r.pauses==0&&r.rawReads==1&&!r.used(),"ordinary path gains no drain");r.noEffects();
        });
        test("first null proof retains only the original single replacement",()->{
            Rig r=new Rig();r.arm("residual","clean");
            yes("APP_READY".equals(r.run()),"pre-existing one clean replacement unchanged");
            yes(r.pauses==1&&r.rawReads==2&&r.drain()==null,"null first proof never starts new drain");r.noEffects();
        });
        test("first null proof cannot wait through another residual",()->{
            Rig r=new Rig();r.arm("residual","residual","clean");
            refused(r::run);yes(r.pauses==1&&r.rawReads==2&&r.failed()&&r.drain()==null,"old failed replacement remains failed");r.noEffects();
        });
        if(candidate){
            test("same bound proof event may remain before TaskInfo exits",()->{
                Rig r=new Rig();r.arm("bound","bound","residual","clean");completed(r);
                yes(r.proofs==2&&r.pauses==3&&r.rawReads==5,"only same complete rejected Activities chain waits");
            });
            for(String mutation:new String[]{"record","requester","uid","user","display","parent","not_finishing","exiting_suffix","foreign_before","foreign_after","duplicate_after"})
                test("changed rejected raw "+mutation+" cannot drain",()->{
                    Rig r=new Rig();r.arm("bound","residual","clean");r.rawMutation=mutation;refused(r::run);
                    yes(r.pauses==1&&r.rawReads==2&&r.failed(),"changed raw latches without a later clean sample");
                    yes(!Boolean.TRUE.equals(r.drain().get("strict_replacement_complete")),"no ready publication");r.noEffects();
                });
            for(String mutation:new String[]{"root_token","leaf_token","root_cookie","root_id","root_display","root_user","root_uid","leaf_uid","leaf_user","leaf_parent","leaf_display","target_install","foreign_global","extra_child"})
                test("fresh owned pair "+mutation+" cannot drain",()->{
                    Rig r=new Rig();r.arm("bound","residual","clean");
                    r.onPause=()->{
                        if(mutation.equals("root_token"))r.f.rootToken=new Object();
                        if(mutation.equals("leaf_token"))r.f.leafToken=new Object();
                        if(mutation.equals("root_cookie"))r.f.missingRootCookie=true;
                        if(mutation.equals("root_id"))r.rootDelta=1;
                        if(mutation.equals("root_display"))r.rootDisplayDelta=1;
                        if(mutation.equals("root_user"))r.rootUserDelta=1;
                        if(mutation.equals("root_uid"))r.rootUidDelta=1;
                        if(mutation.equals("leaf_uid"))r.f.wrongUid=true;
                        if(mutation.equals("leaf_user"))r.f.wrongUser=true;
                        if(mutation.equals("leaf_parent"))r.f.wrongParent=true;
                        if(mutation.equals("leaf_display"))r.f.wrongDisplay=true;
                        if(mutation.equals("target_install"))r.f.actual=ProfileBrokerHostTest.target(11,1010367);
                        if(mutation.equals("foreign_global"))r.f.foreign=true;
                        if(mutation.equals("extra_child"))r.f.extraChild=true;
                    };
                    refused(r::run);yes(r.pauses==1&&r.rawReads<=2,"changed actual owner stops without retry");
                    yes(!Boolean.TRUE.equals(r.drain().get("strict_replacement_complete")),"no accepted result");r.noEffects();
                });
            test("bounded finishing event exhausts exactly eight followups",()->{
                Rig r=new Rig();r.arm("bound","residual");Throwable t=refused(r::run);
                yes("PROFILE_INITIALIZATION_FINISHING_DRAIN_EXHAUSTED".equals(code(t)),"explicit bounded exhaustion");
                yes(r.pauses==8&&r.rawReads==9&&r.used(),"no ninth followup or budget reset");
                yes(((Number)r.drain().get("discarded_sample_count")).intValue()==9,"all rejected observations recorded");r.noEffects();
                r.arm("bound","residual","clean");refused(r::run);yes(r.pauses==0,"later RPC cannot reopen the lifetime event");
            });
            test("original deadline is not renewed during a pause",()->{
                Rig r=new Rig();r.arm("bound","residual","clean");r.deadline=1040;
                r.onPause=()->{r.deadline=9000;r.f.now=1040;};
                Throwable t=refused(r::run);yes("PROFILE_PERMISSION_READ_DEADLINE".equals(code(t)),"original request deadline decisive");
                yes(r.pauses==1&&r.rawReads==1,"expired replacement never read");
                yes(((Number)r.drain().get("original_deadline_elapsed_ms")).longValue()==1040,"pinned original deadline recorded");r.noEffects();
            });
            test("one second finishing wait cap cannot be enlarged by a long RPC",()->{
                Rig r=new Rig();r.arm("bound","residual","clean");r.deadline=9000;r.onPause=()->r.f.now=2000;
                Throwable t=refused(r::run);yes("PROFILE_PERMISSION_READ_DEADLINE".equals(code(t)),"fixed event cap");
                yes(r.pauses==1&&r.rawReads==1,"cap elapsed before followup");
                yes(((Number)r.drain().get("drain_deadline_elapsed_ms")).longValue()==2000,"first event cap fixed");r.noEffects();
            });
            test("cancel during wait prevents any replacement",()->{
                Rig r=new Rig();r.arm("bound","residual","clean");r.onPause=()->r.f.cancel=true;
                Throwable t=refused(r::run);yes("CANCELLED".equals(code(t))&&r.pauses==1&&r.rawReads==1,"cancel preserved");r.noEffects();
            });
            test("strict final ordinary read remains mandatory",()->{
                Rig r=new Rig();r.arm("bound","residual","clean");r.strictMutation="strict_foreign";refused(r::run);
                yes(r.rawReads==4&&r.pauses==2&&r.failed(),"fresh final ordinary read rejects foreign");
                yes(!Boolean.TRUE.equals(r.drain().get("strict_replacement_complete")),"no earlier probe success published");r.noEffects();
            });
            test("successful wait does not reset the shared lifetime budget",()->{
                Rig r=new Rig();r.arm("bound","residual","clean");completed(r);
                Map<?,?> first=r.drain();r.arm("bound","residual","clean");refused(r::run);
                yes(r.pauses==0&&r.rawReads==1&&r.drain()==first,"later event cannot reset deadline or allowance");r.noEffects();
            });
            test("clean ordinary physical audit is still independently required",()->{
                Rig r=new Rig();r.arm("bound","residual","clean");completed(r);
                PublicOwnGroupPhysicalReader.InitializationRead read=r.physicalRead();
                yes(read.physicalAudit.size()==2&&"APP_READY".equals(read.requireOwnedPreparationState()),"complete actual physical reader after wait");r.noEffects();
            });
            for(String mutation:new String[]{"profile_on_physical","unknown_focus"})test("post-wait physical "+mutation+" remains refused",()->{
                Rig r=new Rig();r.arm("bound","residual","clean");completed(r);
                r.escapePhysical=mutation.equals("profile_on_physical");r.unknownFocus=mutation.equals("unknown_focus");
                refused(r::physicalRead);r.noEffects();
            });
        }
        JSONObject result=new JSONObject().put("schema","hepta.finishing-permission-drain186-host.v1").put("passed",true)
            .put("mode",args[0]).put("cases",cases.size()).put("assertions",assertions).put("case_names",new JSONArray(cases))
            .put("phone_operations",0).put("actual_android_lifecycle",false).put("production_shadow_classes",false)
            .put("real_owner_history_permission_producer_and_fences_executed",true)
            .put("actual185_owned_row_sha256",ProfileIdentity.sha(actualRow))
            .put("fixture_scope","Exact captured owned row plus authored complete physical/dormant history and TaskInfo IO");
        Files.write(Paths.get(args[1]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(result.toString());
    }
}
