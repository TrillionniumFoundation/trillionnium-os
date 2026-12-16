package org.trillionnium.hepta.background;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Exercises the real permission proof producer, complete raw census/audit,
 * and retained owner's shared read coordinator. Android IO is an explicit
 * fixture from the existing full-reader suite, never a production shadow. */
public final class PermissionPairRecentHostTest {
    static final String HOME=FinishingRecentHostTest.HOME, PERM=ProfilePermissionTransient.COMPONENT;
    static int assertions;static final List<String> names=new ArrayList<String>();
    interface Work{void run()throws Exception;}
    static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static void test(String name,Work w)throws Exception{w.run();names.add(name);System.out.println("PASS "+name);}
    static Throwable refused(Work w)throws Exception{try{w.run();throw new AssertionError("expected refusal");}catch(AssertionError e){throw e;}catch(Throwable e){while(e instanceof InvocationTargetException)e=((InvocationTargetException)e).getCause();return e;}}
    static String code(Throwable t){return String.valueOf(t.getMessage());}
    static boolean typed(Throwable t){return t instanceof PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged;}
    static boolean permissionFlag(Throwable t)throws Exception{Field f=t.getClass().getDeclaredField("permissionPairReadChanged");f.setAccessible(true);return f.getBoolean(t);}
    static FinishingRecentHostTest.Rig rig()throws Exception{return new FinishingRecentHostTest.Rig();}
    static String permissionActivities(){
        String source=FinishingRecentHostTest.activities();String prefix=source.substring(0,source.indexOf("Display #7 (activities from top to bottom):"));
        return prefix+"Display #7 (activities from top to bottom):\n"
            +"  * Task{ca #200 type=undefined U=0 visible=true sz=1}\n    mCreatedByOrganizer=true\n"
            +"    * Task{cb #300 type=undefined A=1010367:ctrip.android.view U=10 visible=true sz=2}\n"
            +"      * Hist #1: ActivityRecord{ce u10 "+PERM+" t300}\n"
            +"        packageName=com.android.permissioncontroller processName=com.android.permissioncontroller\n"
            +"        launchedFromUid=1010367 launchedFromPackage=ctrip.android.view launchedFromFeature=null userId=10\n"
            +"        app=ProcessRecord{abc 20:com.android.permissioncontroller/u10a335}\n"
            +"        Intent { act="+ProfilePermissionTransient.ACTION+" pkg=com.android.permissioncontroller cmp="+PERM+" }\n"
            +"        rootOfTask=false task=Task{cb #300 type=undefined A=1010367:ctrip.android.view}\n"
            +"        mActivityComponent="+PERM+"\n        baseDir="+ProfilePermissionTransient.APK+"\n"
            +"        dataDir=/data/user_de/10/com.android.permissioncontroller\n"
            +"        taskAffinity=1010335:com.android.permissioncontroller\n"
            +"        state=RESUMED delayedResume=false finishing=false\n"
            +"        resultTo=ActivityRecord{cc u10 "+HOME+" t300} resultWho=@android:requestPermissions: resultCode=0\n"
            +"      * Hist #0: ActivityRecord{cc u10 "+HOME+" t300}\n"
            +"        app=ProcessRecord{abd 21:ctrip.android.view/u10a367}\n"
            +"        rootOfTask=true task=Task{cb #300 type=undefined A=1010367:ctrip.android.view}\n"
            +"\nActivityTaskSupervisor state:\n  TaskOrganizerController:\n  SleepTokens=[]\n";
    }
    static ProfilePermissionTransient.Proof proof(FinishingRecentHostTest.Rig r,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf)throws Exception{
        ProfilePermissionTransient.Authority authority=new ProfilePermissionTransient.Authority(10,1010335,
                ProfilePermissionTransient.PACKAGE,ProfilePermissionTransient.APK,ProfilePermissionTransient.APK_SHA,
                ProfilePermissionTransient.SIGNER,330000000L,true,true,true,true);
        return ProfilePermissionTransient.verify(permissionActivities(),r.f.actual,root,leaf,authority,r.now(),r.now());
    }
    static ProfileTaskPolicy.Snapshot permissionGlobal(FinishingRecentHostTest.Rig r,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf)throws Exception{
        List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
        for(ProfileTaskPolicy.Root row:r.snapshot().roots){
            if(row.id==root.id)rows.add(new ProfileTaskPolicy.Root(root.id,root.display,root.user,root.activities,
                    root.visible,root.base,root.top,new int[]{leaf.id},new int[]{leaf.user},new String[]{leaf.top},new int[][]{{0,0,1080,2400}}));
            else rows.add(row);
        }return new ProfileTaskPolicy.Snapshot(rows);
    }
    static Map<Integer,String> permissionSample(FinishingRecentHostTest.Rig r,String recents,String activities,String windows,boolean includeProof)throws Exception{
        BackgroundOwnedSingleTask.Task root=FinishingRecentHostTest.permission(r.rootRow()),leaf=FinishingRecentHostTest.permission(r.leafRow());
        ProfilePermissionTransient.Proof permission=includeProof?proof(r,root,leaf):null;
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(recents);
            PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(recents,parsed,r.f.actual,
                    permissionGlobal(r,root,leaf),root,leaf,permission,7,r.now(),r.deadline,r::now)){
            return PublicOwnGroupPhysicalFence.captureCurrentHistory(activities,windows,recents,PublicPhysicalAuditHostTest.displays(),r.f.actual,null,current);
        }
    }
    static Map<Integer,String> sample(FinishingRecentHostTest.Rig r,String mode)throws Exception{
        return permissionSample(r,FinishingRecentHostTest.recent(mode),permissionActivities(),FinishingRecentHostTest.windows(),true);
    }
    static Map<Integer,String> replacement(FinishingRecentHostTest.Rig r)throws Exception{
        String a=FinishingRecentHostTest.activities(),w=FinishingRecentHostTest.windows(),raw=FinishingRecentHostTest.recent("clean");
        return r.owned.readPublicInitializationAudit(r.f.actual,7,(global,root,leaf,permission,observed)->{
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw);
                PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(raw,parsed,r.f.actual,global,root,leaf,permission,7,r.now(),r.deadline,r::now)){
                return PublicOwnGroupPhysicalFence.captureCurrentHistory(a,w,raw,PublicPhysicalAuditHostTest.displays(),r.f.actual,null,current);
            }
        },r.deadline,true);
    }
    static Map<Integer,String> coordinated(FinishingRecentHostTest.Rig r,boolean allowed,int[] reads,boolean secondMismatch)throws Exception{
        return r.owned.readPublicInitializationWithChainRetry(r.f.actual,7,()->{
            reads[0]++;if(reads[0]==1||secondMismatch)return sample(r,"clean");return replacement(r);
        },r.deadline,allowed);
    }
    static void complete(Map<?,?> result){yes(result!=null&&result.size()==2&&result.containsKey(0)&&result.containsKey(1),"both physical audits complete");}
    public static void main(String[] args)throws Exception{
        boolean candidate=args[0].equals("candidate");
        test("real strict system proof accepts complete authored permission chain",()->{
            FinishingRecentHostTest.Rig r=rig();ProfilePermissionTransient.Proof p=proof(r,FinishingRecentHostTest.permission(r.rootRow()),FinishingRecentHostTest.permission(r.leafRow()));
            yes(p.evidence().get("activity_record").equals("ce")&&p.evidence().get("result_to_activity_record").equals("cc"),"actual proof chain joins requester");
            yes(Boolean.FALSE.equals(p.evidence().get("permission_input_allowed")),"proof is observation-only");
        });
        test("coherent live permission recent remains one accepted complete audit",()->{FinishingRecentHostTest.Rig r=rig();complete(sample(r,"live_permission"));yes(!r.used()&&r.pauses==0,"no budget consumed");});
        test("actual first failing producer differs only at complete mixed chain",()->{
            FinishingRecentHostTest.Rig r=rig();Throwable t=refused(()->sample(r,"clean"));yes(code(t).equals("PHYSICAL_OWNED_RECENT_ACTIVITY_CHAIN"),"same original chain code");
            yes(typed(t)==candidate,"candidate produces typed discarded complete read");
            if(candidate){PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged c=(PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged)t;
                yes(permissionFlag(c),"typed permission provenance");yes(c.root.token==r.f.rootToken&&c.leaf.token==r.f.leafToken,"real retained in-process tokens");
                yes(Boolean.TRUE.equals(c.facts.get("complete_physical_audit"))&&Boolean.FALSE.equals(c.facts.get("allows_input_or_cleanup")),"complete evidence grants no action");}
            yes(!r.used()&&r.pauses==0,"producer cannot allocate retry");
        });
        test("permission proof is still mandatory",()->{FinishingRecentHostTest.Rig r=rig();Throwable t=refused(()->permissionSample(r,FinishingRecentHostTest.recent("clean"),permissionActivities(),FinishingRecentHostTest.windows(),false));yes(!typed(t),"missing proof not typed retry");});
        test("old normal history reader remains strict",()->{
            FinishingRecentHostTest.Rig r=rig();BackgroundOwnedSingleTask.Task root=FinishingRecentHostTest.permission(r.rootRow()),leaf=FinishingRecentHostTest.permission(r.leafRow());String raw=FinishingRecentHostTest.recent("clean");
            Throwable t=refused(()->{try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw);
                PublicDormantRecentRead unused=PublicDormantRecentRead.read(raw,parsed,r.f.actual,permissionGlobal(r,root,leaf),root,leaf,proof(r,root,leaf),7,r.now(),r.deadline,r::now)){} });
            yes(!typed(t),"non-initialization reader never receives new typed permission retry");
        });
        if(candidate){
            test("original APP_READY read opt-in is required",()->{FinishingRecentHostTest.Rig r=rig();int[] reads={0};Throwable t=refused(()->coordinated(r,false,reads,false));yes(typed(t),"exact producer refusal preserved");yes(reads[0]==1&&r.pauses==0&&!r.used(),"no admission no budget no replacement");});
            test("one complete fresh target replacement succeeds under existing owner",()->{FinishingRecentHostTest.Rig r=rig();int[] reads={0};complete(coordinated(r,true,reads,false));yes(reads[0]==2&&r.pauses==1&&r.now()==1020&&r.used(),"one existing 20ms pause and one shared read");Map<?,?> d=(Map<?,?>)r.owned.evidence().get("initialization_chain_read_diagnostics");yes(Boolean.TRUE.equals(d.get("replacement_complete"))&&Boolean.FALSE.equals(d.get("discarded_sample_accepted")),"only replacement becomes complete");});
            test("second mixed read never gets third sample",()->{FinishingRecentHostTest.Rig r=rig();int[] reads={0};Throwable t=refused(()->coordinated(r,true,reads,true));yes(typed(t)&&reads[0]==2&&r.pauses==1&&r.used(),"no second retry");});
            test("later request cannot reset lifetime budget",()->{FinishingRecentHostTest.Rig r=rig();int[] reads={0};complete(coordinated(r,true,reads,false));int[] later={0};Throwable t=refused(()->coordinated(r,true,later,false));yes(code(t).equals("PROFILE_INITIALIZATION_RESAMPLE_EXHAUSTED")&&later[0]==1&&r.pauses==1,"shared budget remains spent");});
            for(String prior:new String[]{"chain","permission","finishing"})test("prior "+prior+" read shares this exact budget",()->{FinishingRecentHostTest.Rig r=rig();r.arm(prior,"clean");r.read(true);r.arm("clean");int[] reads={0};Throwable t=refused(()->coordinated(r,true,reads,false));yes(code(t).equals("PROFILE_INITIALIZATION_RESAMPLE_EXHAUSTED")&&reads[0]==1&&r.pauses==1,"no new budget after "+prior);});
            for(String change:new String[]{"root_token","leaf_token","root_cookie","root_display","leaf_uid","leaf_parent","target_install"})test("replacement refuses changed "+change,()->{
                FinishingRecentHostTest.Rig r=rig();int[] reads={0};r.onPause=()->{if(change.equals("root_token"))r.f.rootToken=new Object();if(change.equals("leaf_token"))r.f.leafToken=new Object();if(change.equals("root_cookie"))r.f.missingRootCookie=true;if(change.equals("root_display"))r.rootDisplayDelta=1;if(change.equals("leaf_uid"))r.f.wrongUid=true;if(change.equals("leaf_parent"))r.f.wrongParent=true;if(change.equals("target_install"))r.f.actual=ProfileBrokerHostTest.target(11,1010367);};
                Throwable t=refused(()->coordinated(r,true,reads,false));yes(t instanceof ProfileTaskPolicy.Refusal&&reads[0]<=2&&r.pauses==1&&r.used(),"changed capability refused, budget spent");
            });
            test("insufficient original deadline never pauses",()->{FinishingRecentHostTest.Rig r=rig();r.deadline=1020;int[] reads={0};Throwable t=refused(()->coordinated(r,true,reads,false));yes(code(t).equals("PROFILE_PERMISSION_READ_DEADLINE")&&r.pauses==0&&reads[0]==1,"original deadline retained");});
            test("cancel during pause never samples again",()->{FinishingRecentHostTest.Rig r=rig();r.onPause=()->r.f.cancel=true;int[] reads={0};Throwable t=refused(()->coordinated(r,true,reads,false));yes(code(t).equals("CANCELLED")&&reads[0]==1&&r.pauses==1,"cancelled first replacement");});
            test("new deadline cannot extend pinned request",()->{FinishingRecentHostTest.Rig r=rig();r.deadline=1021;r.onPause=()->{r.deadline=9000;r.f.now=1021;};int[] reads={0};Throwable t=refused(()->coordinated(r,true,reads,false));yes(code(t).equals("PROFILE_PERMISSION_READ_DEADLINE")&&reads[0]==1&&r.pauses==1,"fixed original deadline wins");});
            for(String mutation:new String[]{"requester","permission_token","foreign","finishing","duplicate","parent","display","partial"})test("unclassified recent "+mutation+" never acquires retry",()->{
                FinishingRecentHostTest.Rig r=rig();String raw=FinishingRecentHostTest.recent("clean");
                if(mutation.equals("requester"))raw=raw.replace("ActivityRecord{cc u10","ActivityRecord{cd u10");
                if(mutation.equals("permission_token"))raw=FinishingRecentHostTest.recent("live_permission").replace("ActivityRecord{ce u10","ActivityRecord{cf u10");
                if(mutation.equals("foreign"))raw=raw.replace(HOME,"com.example.foreign/com.example.foreign.Main");
                if(mutation.equals("finishing"))raw=FinishingRecentHostTest.recent("finishing");
                if(mutation.equals("duplicate"))raw=raw.replace("Activities=[ActivityRecord{cc", "Activities=[ActivityRecord{cc u10 "+HOME+" t300}, ActivityRecord{cc");
                if(mutation.equals("parent"))raw=raw.replace("rootTaskId=200","rootTaskId=201");
                if(mutation.equals("display"))raw=raw.replace("lastDisplayId=7","lastDisplayId=0");
                if(mutation.equals("partial"))raw=raw.substring(0,raw.indexOf("  Visible recent tasks"));
                final String input=raw;Throwable t=refused(()->permissionSample(r,input,permissionActivities(),FinishingRecentHostTest.windows(),true));yes(!typed(t),"original hard refusal for "+mutation);yes(!r.used()&&r.pauses==0,"no budget for unknown row");
            });
            test("complete physical audit still rejects same-user escape",()->{FinishingRecentHostTest.Rig r=rig();String escaped=permissionActivities().replace("ActivityRecord{ab u0","ActivityRecord{ab u10");Throwable t=refused(()->permissionSample(r,FinishingRecentHostTest.recent("clean"),escaped,FinishingRecentHostTest.windows(),true));yes(!typed(t),"escape beats discarded chain retry");});
            test("complete physical focus audit still rejects unknown focus",()->{FinishingRecentHostTest.Rig r=rig();String bad=FinishingRecentHostTest.windows().replace("mFocusedApp=ActivityRecord{ab u0","mFocusedApp=ActivityRecord{zz u0");Throwable t=refused(()->permissionSample(r,FinishingRecentHostTest.recent("clean"),permissionActivities(),bad,true));yes(!typed(t),"unknown focus cannot hide behind typed chain");});
            test("original broker eligibility rejects pending/window/effect routes",()->{
                yes(BackgroundDisplayBroker.initializationHistoryResampleAllowed("prepare_state","APP_READY",true,false,false,false,false),"only original ready no-effect admission");
                yes(!BackgroundDisplayBroker.initializationHistoryResampleAllowed("prepare_state","PERMISSION_PENDING",true,false,false,false,false),"pending cannot independently opt in");
                yes(!BackgroundDisplayBroker.initializationHistoryResampleAllowed("permission_window","APP_READY",true,false,false,false,false),"no permission window route");
                for(int i=0;i<4;i++){boolean[] flags={false,false,false,false};flags[i]=true;yes(!BackgroundDisplayBroker.initializationHistoryResampleAllowed("prepare_state","APP_READY",true,flags[0],flags[1],flags[2],flags[3]),"flag "+i+" remains forbidden");}
            });
        }
        JSONObject out=new JSONObject().put("schema","hepta.permission-pair-recent-host.v1").put("all_pass",true).put("mode",args[0]).put("cases",names.size()).put("assertions",assertions).put("names",new JSONArray(names))
                .put("phone_operations",0).put("production_shadow_classes",false).put("actual_android_lifecycle_executed",false)
                .put("original_failed_recents_raw_captured",false).put("real_permission_proof_census_physical_audit_owner_coordinator_executed",true);
        Files.write(Paths.get(args[1]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
