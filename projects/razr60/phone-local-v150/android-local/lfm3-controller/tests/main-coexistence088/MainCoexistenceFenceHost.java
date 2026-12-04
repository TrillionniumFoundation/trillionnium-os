package org.trillionnium.hepta.background;

import java.util.Map;

/** Full current production fence on complete authored dumps; no Android/device proof. */
public final class MainCoexistenceFenceHost {
    static final String P="org.trillionnium.hepta.local";
    static final String MAIN=P+"/.MainActivity";
    static int cases,assertions;
    interface Work {void run()throws Exception;}
    static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{work.run();cases++;System.out.println("PASS "+name);}
    static void refuse(Work work)throws Exception{
        try{work.run();throw new AssertionError("unsafe complete dump accepted");}
        catch(IllegalArgumentException expected){assertions++;}
    }
    static String activities(){return PublicPhysicalAuditHostTest.activities()
        .replace("A=10367:ctrip.android.view U=0","A=10481:"+P+" U=0")
        .replace("{ab u0 ctrip.android.view/.Home t100}","{ab u0 "+MAIN+" t100}");}
    static String windows(){return PublicPhysicalAuditHostTest.windows()
        .replace("u0 ctrip.android.view/ctrip.android.view.Home","u0 "+P+"/"+P+".MainActivity")
        .replace("{ab u0 ctrip.android.view/.Home t100}","{ab u0 "+MAIN+" t100}");}
    static String recents(){
        String row=PublicPhysicalAuditHostTest.row(0,100,0,10481,0,"aa",P)
            .replace(P+"/.Main",MAIN)
            .replace("Activities=[]","Activities=[ActivityRecord{ab u0 "+MAIN+" t100}]");
        String visible=PublicPhysicalAuditHostTest.visible(0,100,0,0,P).replace(P+"/.Main",MAIN);
        return PublicPhysicalAuditHostTest.recents(true)
            .replace(PublicPhysicalAuditHostTest.row(0,100,0,10367,0,"aa",ProfileTarget.CTRIP),row)
            .replace(PublicPhysicalAuditHostTest.visible(0,100,0,0,ProfileTarget.CTRIP),visible);
    }
    static Map<Integer,String> capture(String a,String w,String r){return PublicPhysicalAuditHostTest.capture(a,w,r);}
    static String otherUserActivities(int user,int uid){return activities()
        .replace("A=10481:"+P+" U=0","A="+uid+":"+P+" U="+user)
        .replace("{ab u0 ","{ab u"+user+" ");}
    static String otherUserWindows(int user){return windows().replace("{ad u0 ","{ad u"+user+" ").replace("{ab u0 ","{ab u"+user+" ");}
    static String otherUserRecents(int user,int uid){return recents().replace("A=10481:","A="+uid+":")
        .replace("userId=0 effectiveUid=10481","userId="+user+" effectiveUid="+uid)
        .replace("{ab u0 ","{ab u"+user+" ")
        .replace("id=100 userId=0","id=100 userId="+user);}
    public static void main(String[] args)throws Exception{
        test("personal Main complete recents and live task coexist",()->{
            Map<Integer,String> facts=capture(activities(),windows(),recents());
            yes(facts.size()==2&&facts.containsKey(0)&&facts.containsKey(1),"both physical displays retained");
            yes(facts.equals(capture(activities(),windows(),recents())),"same complete facts differ");
        });
        test("other-user same package is not user-zero controller",()->
            yes(capture(otherUserActivities(11,1110481),otherUserWindows(11),otherUserRecents(11,1110481)).size()==2,"foreign install rejected"));
        test("user-ten same package remains dedicated-profile escape",()->
            refuse(()->capture(otherUserActivities(10,1010481),otherUserWindows(10),otherUserRecents(10,1010481))));
        test("unrelated user-ten physical task remains dedicated-profile refusal",()->
            refuse(()->capture(otherUserActivities(10,1010481).replace(P,"com.example.unrelated"),otherUserWindows(10).replace(P,"com.example.unrelated"),otherUserRecents(10,1010481).replace(P,"com.example.unrelated"))));
        test("foreign user with user-zero affinity cannot masquerade",()->
            refuse(()->capture(otherUserActivities(11,10481),otherUserWindows(11),otherUserRecents(11,1110481))));
        test("Main without exact recent proof refuses",()->refuse(()->capture(activities(),windows(),PublicPhysicalAuditHostTest.recents(true))));
        test("recent task token mismatch refuses",()->refuse(()->capture(activities(),windows(),recents().replace("Task{aa #100","Task{af #100"))));
        test("recent activity token mismatch refuses",()->refuse(()->capture(activities(),windows(),recents().replace("ActivityRecord{ab u0","ActivityRecord{ae u0"))));
        test("recent empty activity list cannot prove personal Main",()->refuse(()->capture(activities(),windows(),recents().replace("Activities=[ActivityRecord{ab u0 "+MAIN+" t100}]","Activities=[]"))));
        test("multiple recent activities cannot prove personal Main",()->refuse(()->capture(activities(),windows(),recents().replace("Activities=[ActivityRecord{ab u0 "+MAIN+" t100}]","Activities=[ActivityRecord{ab u0 "+MAIN+" t100}, ActivityRecord{ae u0 "+MAIN+" t100}]"))));
        test("legacy multiple-task Main is not personal exception",()->refuse(()->capture(activities(),windows(),recents().replace("0x10000000","0x18800000"))));
        test("wrong full UID refuses",()->refuse(()->capture(activities(),windows(),recents().replace("effectiveUid=10481","effectiveUid=10482"))));
        test("wrong task affinity refuses",()->refuse(()->capture(activities(),windows(),recents().replace("10481:"+P,"10482:"+P))));
        test("wrong root task refuses",()->refuse(()->capture(activities(),windows(),recents().replace("taskId=100 rootTaskId=100","taskId=100 rootTaskId=99"))));
        test("wrong recent display refuses",()->refuse(()->capture(activities(),windows(),recents().replace("lastDisplayId=0","lastDisplayId=7"))));
        test("different Main task activity ID refuses",()->refuse(()->capture(activities(),windows(),recents().replace("t100}]","t101}]"))));
        test("BackgroundControlActivity on physical display refuses",()->refuse(()->capture(activities().replace(".MainActivity",".BackgroundControlActivity"),windows().replace(".MainActivity",".BackgroundControlActivity"),recents().replace(".MainActivity",".BackgroundControlActivity"))));
        test("unknown same-package physical Activity refuses",()->refuse(()->capture(activities().replace(".MainActivity",".UnknownActivity"),windows().replace(".MainActivity",".UnknownActivity"),recents().replace(".MainActivity",".UnknownActivity"))));
        test("physical focus cannot name another controller Activity",()->refuse(()->capture(activities(),windows().replace(P+".MainActivity}",P+".BackgroundControlActivity}"),recents())));
        test("physical focused Activity token remains exact",()->refuse(()->capture(activities(),windows().replace("{ab u0","{af u0"),recents())));
        test("focused other user cannot borrow personal Main record",()->refuse(()->capture(activities(),otherUserWindows(11),recents())));
        test("unknown hidden Hepta reference remains visible",()->{
            String h=recents().replace("  Recent tasks:\n","mHiddenTasks=[Task{ee #901 type=standard A=10481:"+P+"}]\n  Recent tasks:\n");
            yes(!capture(activities(),windows(),h).equals(capture(activities(),windows(),recents())),"unknown history erased");
        });
        test("hidden personal token mismatch refuses",()->refuse(()->capture(activities(),windows(),recents().replace("  Recent tasks:\n","mHiddenTasks=[Task{ef #100 type=standard A=10481:"+P+"}]\n  Recent tasks:\n"))));
        test("Main focus change still changes physical audit",()->yes(!capture(activities(),windows(),recents()).equals(capture(activities(),windows().replace("Window{ad u0","Window{ae u0"),recents())),"focus identity disappeared"));
        test("main physical facts remain in target-zero audit",()->{
            Map<Integer,String> v=PublicOwnGroupPhysicalFence.capture(activities(),windows(),recents(),PublicPhysicalAuditHostTest.displays(),0);
            yes(v.size()==2,"target zero removed physical user zero");
        });
        System.out.println("{\"cases\":"+cases+",\"assertions\":"+assertions+",\"all_pass\":true,\"phone_contacted\":false}");
    }
}
