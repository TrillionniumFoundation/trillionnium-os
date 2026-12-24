package org.trillionnium.hepta.background;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Complete authored framework dump/TaskInfo boundaries; no device proof. */
public final class TargetForegroundHost {
    static final String OTHER="com.example.work",GEN="11111111-2222-3333-4444-555555555555";
    static final int UID=1010400;
    static int cases,assertions;
    interface Work{void run()throws Exception;}
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{work.run();cases++;System.out.println("PASS "+name);}
    static void refused(Work work)throws Exception{
        try{work.run();throw new AssertionError("unproved exception accepted");}
        catch(IllegalArgumentException|ProfileTaskPolicy.Refusal|BrokerProtocol.Refusal expected){assertions++;}
    }
    static ProfileTarget target(){return new ProfileTarget(new ProfileIdentity(10,37,0,ProfileIdentity.MANAGED),1010367,
            ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/ctrip.android.view.Main",123,
            Collections.singletonMap("base",String.join("",Collections.nCopies(64,"a"))),
            Collections.singleton(String.join("",Collections.nCopies(64,"b"))));}
    static String activities(){return PublicPhysicalAuditHostTest.activities()
            .replace("A=10367:ctrip.android.view U=0","A="+UID+":"+OTHER+" U=10")
            .replace("ActivityRecord{ab u0 ctrip.android.view/.Home t100}","ActivityRecord{ab u10 "+OTHER+"/.Main t100}");}
    static String windows(){return PublicPhysicalAuditHostTest.windows()
            .replace("Window{ad u0 ctrip.android.view/ctrip.android.view.Home}","Window{ad u10 "+OTHER+"/"+OTHER+".Main}")
            .replace("ActivityRecord{ab u0 ctrip.android.view/.Home t100}","ActivityRecord{ab u10 "+OTHER+"/.Main t100}");}
    static String row(int id,int root,int display,String token,String activityToken,int user,int uid,String pkg){
        return PublicPhysicalAuditHostTest.row(0,id,user,uid,display,token,pkg)
            .replace("rootTaskId="+id,"rootTaskId="+root)
            .replace("Activities=[]","Activities=[ActivityRecord{"+activityToken+" u"+user+" "+pkg+"/.Main t"+id+"}]");
    }
    static String recents(boolean owned){return PublicPhysicalAuditHostTest.recents(owned)
            .replace(PublicPhysicalAuditHostTest.row(0,100,0,10367,0,"aa",ProfileTarget.CTRIP),row(100,100,0,"aa","ab",10,UID,OTHER))
            .replace(PublicPhysicalAuditHostTest.visible(0,100,0,0,ProfileTarget.CTRIP),PublicPhysicalAuditHostTest.visible(0,100,10,0,OTHER));}
    static Map<Integer,String> capture(String a,String w,String r){return PublicOwnGroupPhysicalFence.capture(a,w,r,PublicPhysicalAuditHostTest.displays(),target());}
    static ProfileTaskPolicy.Root root(int id,int display,int user,String pkg,int child,int childUser)throws Exception{
        String comp=pkg==null?null:pkg+"/"+pkg+".Main";
        return new ProfileTaskPolicy.Root(id,display,user,pkg==null?0:1,pkg!=null,comp,comp,
                child<0?new int[]{}:new int[]{child},child<0?new int[]{}:new int[]{childUser},
                child<0?new String[]{}:new String[]{pkg==null?"unknown":comp},
                child<0?new int[][]{}:new int[][]{{0,0,100,200}});
    }
    static ProfileTaskPolicy.Snapshot live(boolean owned)throws Exception{
        List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
        rows.add(root(100,0,10,OTHER,100,10));rows.add(root(101,1,0,"com.example.cover",101,0));
        if(owned)rows.add(root(200,7,0,ProfileTarget.CTRIP,300,10));return new ProfileTaskPolicy.Snapshot(rows);
    }
    static ProfileTaskPolicy.Snapshot scoped(boolean owned)throws Exception{return live(owned).forTargetPhysical(target(),recents(owned));}
    static String history(String raw){
        String out=raw;
        for(String pkg:new String[]{OTHER,"com.example.cover"}){
            int uid=pkg.equals(OTHER)?UID:10368;
            out=out.replace("    mActivityComponent="+pkg+"/.Main\n", "    mActivityComponent="+pkg+"/.Main\n    affinity="+uid+":"+pkg+"\n    lastActiveTime=2000 (inactive for 0s)\n");
        }
        return out;
    }
    static String containerActivities(){return activities().replace(
            "  * Task{aa #100 type=standard A="+UID+":"+OTHER+" U=10 visible=true sz=1}\n    * Hist #0:",
            "  * Task{a0 #90 type=undefined U=10 visible=true sz=1}\n    * Task{aa #100 type=standard A="+UID+":"+OTHER+" U=10 visible=true sz=1}\n      * Hist #0:");}
    static String containerRecents(){return recents(true).replace("taskId=100 rootTaskId=100","taskId=100 rootTaskId=90");}
    public static void main(String[] args)throws Exception{
        test("typed foreign work-profile main activity coexists",()->yes(capture(activities(),windows(),recents(true)).size()==2,"physical devices missing"));
        test("old integer scope still refuses user10",()->refused(()->PublicPhysicalAuditHostTest.capture(activities(),windows(),recents(true))));
        test("missing actual UID refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("effectiveUid="+UID,"missingUid="+UID))));
        test("UID user contradiction refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("effectiveUid="+UID,"effectiveUid=10400"))));
        test("same UID shared-package cannot be called foreign",()->refused(()->capture(activities().replace(""+UID,"1010367"),windows(),recents(true).replace(""+UID,"1010367"))));
        test("same-user selected package cannot use other UID",()->refused(()->capture(activities().replace(OTHER,ProfileTarget.CTRIP),windows().replace(OTHER,ProfileTarget.CTRIP),recents(true).replace(OTHER,ProfileTarget.CTRIP))));
        test("different-user same package remains separate installation",()->yes(capture(PublicPhysicalAuditHostTest.activities(),PublicPhysicalAuditHostTest.windows(),PublicPhysicalAuditHostTest.recents(true)).size()==2,"personal Ctrip blocked"));
        test("same-user package suffix is not selected package",()->yes(capture(activities().replace(OTHER,ProfileTarget.CTRIP+".other"),windows().replace(OTHER,ProfileTarget.CTRIP+".other"),recents(true).replace(OTHER,ProfileTarget.CTRIP+".other")).size()==2,"package boundary lost"));
        test("no matching recent task cannot exempt live task",()->refused(()->capture(activities(),windows(),PublicPhysicalAuditHostTest.recents(true))));
        test("recent task token mismatch refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("Task{aa #100","Task{af #100"))));
        test("recent Activity token mismatch refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("ActivityRecord{ab u10","ActivityRecord{ae u10"))));
        test("recent parent mismatch refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("rootTaskId=100","rootTaskId=91"))));
        test("recent display mismatch refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("lastDisplayId=0","lastDisplayId=8"))));
        test("actual task affinity mismatch refuses",()->refused(()->capture(activities().replace("A="+UID+":"+OTHER,"A=1010401:"+OTHER),windows(),recents(true))));
        test("recent UID affinity mismatch refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("A="+UID+":"+OTHER,"A=1010401:"+OTHER))));
        test("mixed-package task is not typed unrelated exception",()->refused(()->capture(activities(),windows(),recents(true).replace("mActivityComponent="+OTHER+"/.Main","mActivityComponent=com.example.other/.Main"))));
        test("target hint in full recent body vetoes exception",()->refused(()->capture(activities(),windows(),recents(true).replace("effectiveUid="+UID+" mCallingUid=0","effectiveUid="+UID+" mCallingUid=0 targetPackage=ctrip.android.view"))));
        test("active list cannot be empty",()->refused(()->capture(activities(),windows(),recents(true).replace("Activities=[ActivityRecord{ab u10 "+OTHER+"/.Main t100}]","Activities=[]"))));
        test("missing live Activity from full recents list refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("/.Main t100}]","/.Main t100}, ActivityRecord{ae u10 "+OTHER+"/.Other t100}]"))));
        test("extra live Activity not in recents refuses",()->refused(()->capture(activities().replace("Display #1", "    * Hist #1: ActivityRecord{ae u10 "+OTHER+"/.Other t100}\nDisplay #1"),windows(),recents(true))));
        test("trailing separator in Activity list refuses",()->refused(()->capture(activities(),windows(),recents(true).replace("/.Main t100}]","/.Main t100}, ]"))));
        test("focused activity requires exact token",()->refused(()->capture(activities(),windows().replace("ActivityRecord{ab u10","ActivityRecord{af u10"),recents(true))));
        test("focused target package is not borrowed foreign scope",()->refused(()->capture(activities(),windows().replace("Window{ad u10 "+OTHER+"/"+OTHER+".Main}","Window{ad u10 ctrip.android.view/ctrip.android.view.Main}"),recents(true))));
        test("unknown same-user window title refuses",()->refused(()->capture(activities(),windows().replace(OTHER+"/"+OTHER+".Main}","PopupWindow:unknown}"),recents(true))));
        test("foreign IME target exact Activity can coexist",()->yes(capture(activities(),windows().replace("mImeInputTarget=null","mImeInputTarget=ActivityRecord{ab u10 "+OTHER+"/.Main t100}"),recents(true)).size()==2,"IME scope lost"));
        test("selected target IME escape refuses",()->refused(()->capture(activities(),windows().replace("mImeInputTarget=null","mImeInputTarget=ActivityRecord{cc u10 ctrip.android.view/.Home t300}"),recents(true))));
        test("unknown same-user IME target refuses",()->refused(()->capture(activities(),windows().replace("mImeInputTarget=null","mImeInputTarget=Window{ae u10 unknown}"),recents(true))));
        test("complete foreign structural container can coexist",()->yes(capture(containerActivities(),windows(),containerRecents()).size()==2,"proven container rejected"));
        test("empty untyped container cannot exempt user",()->refused(()->capture(containerActivities().replace("    * Task{aa #100 type=standard A="+UID+":"+OTHER+" U=10 visible=true sz=1}\n      * Hist #0: ActivityRecord{ab u10 "+OTHER+"/.Main t100}\n",""),windows(),containerRecents())));
        test("container own Activity lacks UID proof",()->refused(()->capture(containerActivities().replace("    * Task{aa", "    * Hist #0: ActivityRecord{af u10 "+OTHER+"/.Main t90}\n    * Task{aa"),windows(),containerRecents())));
        test("structural container with undeclared affinity refuses",()->refused(()->capture(containerActivities().replace("#90 type=undefined U=10","#90 type=undefined A="+UID+":"+OTHER+" U=10"),windows(),containerRecents())));
        test("unscoped original global policy remains strict",()->refused(()->live(false).requireDedicatedEmpty(target())));
        test("scoped global UID task join admits foreign root and leaf",()->{scoped(false).requireDedicatedEmpty(target());yes(true,"global scope");});
        test("scoped global still retains exact owned root leaf guard",()->{scoped(true).requireOnlyOwned(target(),7,200,300);yes(true,"owned scope");});
        test("global name not matching actual Recents refuses",()->{
            ProfileTaskPolicy.Snapshot v=new ProfileTaskPolicy.Snapshot(Arrays.asList(root(100,0,10,"com.example.changed",100,10),root(101,1,0,"com.example.cover",101,0)));
            refused(()->v.forTargetPhysical(target(),recents(false)).requireDedicatedEmpty(target()));});
        test("global parent not matching actual Recents refuses",()->{
            ProfileTaskPolicy.Snapshot v=new ProfileTaskPolicy.Snapshot(Arrays.asList(root(90,0,10,OTHER,100,10),root(101,1,0,"com.example.cover",101,0)));
            refused(()->v.forTargetPhysical(target(),recents(false)).requireDedicatedEmpty(target()));});
        test("global structural container full children join admits",()->{
            ProfileTaskPolicy.Snapshot v=new ProfileTaskPolicy.Snapshot(Arrays.asList(root(90,0,10,OTHER,100,10),root(101,1,0,"com.example.cover",101,0)));
            v.forTargetPhysical(target(),containerRecents()).requireDedicatedEmpty(target());yes(true,"container scope");});
        test("global container extra unproved activity refuses",()->{
            ProfileTaskPolicy.Root c=new ProfileTaskPolicy.Root(90,0,10,2,true,OTHER+"/.Main",OTHER+"/.Main",new int[]{100},new int[]{10},new String[]{OTHER+"/.Main"},new int[][]{{0,0,100,200}});
            ProfileTaskPolicy.Snapshot v=new ProfileTaskPolicy.Snapshot(Arrays.asList(c,root(101,1,0,"com.example.cover",101,0)));
            refused(()->v.forTargetPhysical(target(),containerRecents()).requireDedicatedEmpty(target()));});
        test("scope cannot be reused for another installation",()->{
            ProfileTarget t=new ProfileTarget(target().profile,target().fullUid,target().packageName,target().component,124,target().apkHashes,target().signerSha256);
            refused(()->scoped(false).requireDedicatedEmpty(t));});
        test("scope is not rebound from equal raw bytes",()->refused(()->scoped(false).forTargetPhysical(target(),recents(false))));
        test("retained outside proof permits unrelated Activity presentation",()->{
            ProfileTaskPolicy.Snapshot before=scoped(false);
            ProfileTaskPolicy.Root changed=new ProfileTaskPolicy.Root(100,0,10,1,true,OTHER+"/.Other",OTHER+"/.Other",new int[]{100},new int[]{10},new String[]{OTHER+"/.Other"},new int[][]{{0,0,99,199}});
            ProfileTaskPolicy.Snapshot after=new ProfileTaskPolicy.Snapshot(Arrays.asList(changed,root(101,1,0,"com.example.cover",101,0)))
                    .forTargetPhysical(target(),recents(false).replace(OTHER+"/.Main",OTHER+"/.Other"));
            after.requireDedicatedEmpty(target());yes(before.excludingRoot(200).equals(after.excludingRoot(200)),"unrelated presentation frozen");});
        test("retained outside proof keeps exact task token and UID",()->{
            ProfileTaskPolicy.Snapshot before=scoped(false);
            ProfileTaskPolicy.Snapshot changedUid=live(false).forTargetPhysical(target(),recents(false).replace(""+UID,"1010401"));
            ProfileTaskPolicy.Snapshot changedToken=live(false).forTargetPhysical(target(),recents(false).replace("Task{aa #100","Task{af #100"));
            yes(!before.excludingRoot(200).equals(changedUid.excludingRoot(200)),"foreign UID changed silently");
            yes(!before.excludingRoot(200).equals(changedToken.excludingRoot(200)),"foreign task token changed silently");});
        test("retained outside proof does not drop physical task membership",()->{
            ProfileTaskPolicy.Snapshot without=new ProfileTaskPolicy.Snapshot(Arrays.asList(root(101,1,0,"com.example.cover",101,0)));
            yes(!scoped(false).excludingRoot(200).equals(without.excludingRoot(200)),"outside disappearance hidden");});
        test("legacy location fence still refuses foreign work-profile task",()->{
            PublicOwnGroupTaskFence f=new PublicOwnGroupTaskFence(live(false),10,GEN);refused(()->f.observe(scoped(true),7,100));});
        test("selected location fence accepts independent current scope",()->{
            PublicOwnGroupTaskFence f=new PublicOwnGroupTaskFence(live(false),target(),GEN);f.observe(scoped(true),7,100);
            yes(Boolean.FALSE.equals(f.evidence().get("retired")),"retired typed scope");yes(Boolean.FALSE.equals(f.evidence().get("task_mutation_authority")),"invented task authority");});
        test("selected fence cannot use unscoped locations as foreign identity",()->{
            PublicOwnGroupTaskFence f=new PublicOwnGroupTaskFence(live(false),target(),GEN);refused(()->f.observe(live(true),7,100));});
        test("preexisting foreign task cannot move into owned VD",()->{
            PublicOwnGroupTaskFence f=new PublicOwnGroupTaskFence(live(false),target(),GEN);
            ProfileTaskPolicy.Snapshot moved=new ProfileTaskPolicy.Snapshot(Arrays.asList(root(100,7,10,OTHER,100,10),root(101,1,0,"com.example.cover",101,0)));
            refused(()->f.observe(moved,7,100));});
        test("observed owned task still cannot escape under foreign UID",()->{
            PublicOwnGroupTaskFence f=new PublicOwnGroupTaskFence(live(false),target(),GEN);f.observe(scoped(true),7,100);
            String r=recents(false).replace("#100","#300").replace("=100","=300").replace("t100","t300");
            ProfileTaskPolicy.Snapshot escaped=new ProfileTaskPolicy.Snapshot(Arrays.asList(root(300,0,10,OTHER,300,10),root(101,1,0,"com.example.cover",101,0)));
            refused(()->f.observe(escaped.forTargetPhysical(target(),r),7,101));});
        test("recent-only absence keeps exact selected UID rejection",()->refused(()->ProfileTargetForeground.requireTargetAbsentRecents(recents(true),target())));
        test("recent-only absence accepts fully typed foreign physical record",()->{ProfileTargetForeground.requireTargetAbsentRecents(recents(false),target());yes(true,"typed absence");});
        test("detached unknown profile hidden task remains refused",()->refused(()->ProfileTargetForeground.requireTargetAbsentRecents(recents(false).replace("  Recent tasks:\n","mHiddenTasks=[Task{ee #901 type=standard A="+UID+":"+OTHER+"}]\n  Recent tasks:\n"),target())));
        test("foreign physical history is recorded as physical not dormant",()->{
            Map<String,Object> value=PublicProfileRecentHistory.absence(history(recents(false)),target()).evidence();
            yes(((List<?>)value.get("foreign_physical_records")).size()==1,"missing physical record");
            yes(((List<?>)value.get("foreign_dormant_records")).isEmpty(),"active record mislabeled dormant");
            yes(Boolean.FALSE.equals(value.get("serialized_task_ids_grant_authority")),"history granted authority");});
        test("foreign user physical presentation may evolve without history refusal",()->{
            String raw=history(recents(false));PublicProfileRecentHistory.Baseline b=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(raw,target()),100);
            String later=raw.replace("lastActiveTime=2000","lastActiveTime=2001");b.requireTargetAbsent(later,target(),102);
            yes(Boolean.FALSE.equals(b.evidence().get("history_refusal_latched")),"unrelated foreground was frozen");});
        test("physical history UID change cannot be excused as presentation",()->{
            String raw=history(recents(false));PublicProfileRecentHistory.Baseline b=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(raw,target()),100);
            refused(()->b.requireTargetAbsent(raw.replace(""+UID,"1010401"),target(),102));});
        System.out.println("{\"cases\":"+cases+",\"assertions\":"+assertions+",\"all_pass\":true,\"phone_contacted\":false}");
    }
}
