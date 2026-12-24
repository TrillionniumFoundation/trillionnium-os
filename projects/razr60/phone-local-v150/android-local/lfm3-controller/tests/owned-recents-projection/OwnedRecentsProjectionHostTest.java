package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.json.*;

/** Real complete activity/recents bytes. TaskInfo, Binder, PM and elapsed time
 * are explicit host ports; this program grants no device or cleanup authority. */
public final class OwnedRecentsProjectionHostTest {
    interface Work { void run() throws Exception; }
    static final JSONArray cases=new JSONArray();
    static int checks,failed;
    static ProfileTarget target;
    static String raw1,raw2,activity1,activity2;
    static final String HOME="ctrip.android.view/ctrip.android.publicproduct.home.view.CtripHomeActivity";
    static final String SPLASH="ctrip.android.view/ctrip.business.splash.CtripSplashActivity";
    static final String PERMISSION=ProfilePermissionTransient.COMPONENT;
    static void yes(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static String causes(Throwable e){StringBuilder s=new StringBuilder();for(Throwable t=e;t!=null;t=t.getCause())s.append(t.getClass().getSimpleName()).append(':').append(t.getMessage()).append('\n');return s.toString();}
    static void no(String code,Work work)throws Exception{
        try{work.run();}catch(Exception expected){yes(causes(expected).contains(code),"expected "+code+" but "+causes(expected));return;}
        throw new AssertionError("accepted refusal vector "+code);
    }
    static void test(String name,Work work){
        int before=checks;JSONObject item=new JSONObject();item.put("name",name);
        try{work.run();item.put("passed",true);}catch(Throwable error){failed++;item.put("passed",false);item.put("error",causes(error));}
        item.put("assertions",checks-before);cases.put(item);
    }
    static String read(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
    static final class Ctx{
        final Object rootToken=new Object(),leafToken=new Object(),rootCookie=new Object(),launchCookie=new Object();
        final BackgroundOwnedSingleTask.Task root,leaf;
        Ctx(){
            root=new BackgroundOwnedSingleTask.Task(2370,912,0,-1,0,1010335,2,rootToken,
                Arrays.asList(rootCookie,launchCookie),null,HOME,PERMISSION,null,null,true,false);
            leaf=new BackgroundOwnedSingleTask.Task(1000145,912,10,2370,1010367,1010335,2,leafToken,
                Collections.singletonList(launchCookie),SPLASH,HOME,PERMISSION,SPLASH,null,true,false);
        }
        ProfilePermissionTransient.Authority authority()throws Exception{
            return new ProfilePermissionTransient.Authority(10,1010335,ProfilePermissionTransient.PACKAGE,
                ProfilePermissionTransient.APK,ProfilePermissionTransient.APK_SHA,ProfilePermissionTransient.SIGNER,
                330000000L,true,true,true,true);
        }
        ProfilePermissionTransient.RecoveryObservation observation(String activity,long started,long now)throws Exception{
            return ProfilePermissionTransient.observeRecovery(activity,target,root,leaf,authority(),started,now);
        }
        ProfilePermissionTransient.Proof proof(String activity,long started,long now)throws Exception{
            ProfilePermissionTransient.Authority authority=new ProfilePermissionTransient.Authority(10,1010335,
                ProfilePermissionTransient.PACKAGE,ProfilePermissionTransient.APK,ProfilePermissionTransient.APK_SHA,
                ProfilePermissionTransient.SIGNER,330000000L,true,true,true,true);
            return ProfilePermissionTransient.verify(activity,target,root,leaf,authority,started,now);
        }
    }
    static BackgroundOwnedSingleTask.Task change(BackgroundOwnedSingleTask.Task t,String field,Object value){
        int id=t.id,display=t.display,user=t.user,parent=t.parent,uid=t.uid,topUid=t.topUid,count=t.activities;
        Object token=t.token;List<Object> cookies=t.cookies;
        String intent=t.intentComponent,base=t.base,top=t.top,real=t.real,orig=t.orig;
        boolean running=t.running,visible=t.visible;
        switch(field){
            case "id":id=(Integer)value;break;case "display":display=(Integer)value;break;
            case "user":user=(Integer)value;break;case "parent":parent=(Integer)value;break;
            case "uid":uid=(Integer)value;break;case "topUid":topUid=(Integer)value;break;
            case "count":count=(Integer)value;break;case "token":token=value;break;
            case "intent":intent=(String)value;break;case "base":base=(String)value;break;
            case "top":top=(String)value;break;case "real":real=(String)value;break;
            case "orig":orig=(String)value;break;case "running":running=(Boolean)value;break;
            case "visible":visible=(Boolean)value;break;
            case "noCookies":cookies=Collections.emptyList();break;
            default:throw new AssertionError(field);
        }
        return new BackgroundOwnedSingleTask.Task(id,display,user,parent,uid,topUid,count,token,cookies,intent,base,top,real,orig,running,visible);
    }
    static ProfileTaskPolicy.Snapshot global(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf)throws Exception{
        List<ProfileTaskPolicy.Root> roots=new ArrayList<ProfileTaskPolicy.Root>();
        roots.add(new ProfileTaskPolicy.Root(1,0,0,0,false,null,null,new int[0],new int[0],new String[0],new int[0][]));
        roots.add(new ProfileTaskPolicy.Root(2,1,0,0,false,null,null,new int[0],new int[0],new String[0],new int[0][]));
        if(root!=null)roots.add(new ProfileTaskPolicy.Root(root.id,root.display,root.user,root.activities,root.visible,root.base,root.top,
            new int[]{leaf==null?root.id:leaf.id},new int[]{leaf==null?0:leaf.user},
            new String[]{leaf==null?"unknown":leaf.base},new int[][]{{0,0,1224,2992}}));
        return new ProfileTaskPolicy.Snapshot(roots);
    }
    static ProfileTaskPolicy.Snapshot foreignGlobal(Ctx c)throws Exception{
        List<ProfileTaskPolicy.Root> roots=new ArrayList<ProfileTaskPolicy.Root>(global(c.root,c.leaf).roots);
        roots.add(new ProfileTaskPolicy.Root(3000,913,0,1,true,HOME,HOME,new int[]{1000146},new int[]{10},new String[]{HOME},new int[][]{{0,0,1224,2992}}));
        return new ProfileTaskPolicy.Snapshot(roots);
    }
    static PublicProfileRecentHistory.RecoveryRead start(Ctx c,String raw,String activity,long at)throws Exception{
        return PublicProfileRecentHistory.recoveryRead(raw,target,global(c.root,c.leaf),c.root,c.leaf,912,c.observation(activity,at,at+1),at,at+1);
    }
    static String permissionText(String raw,String from,String to){
        int a=raw.indexOf("      * Hist  #1: ActivityRecord{64005598"),b=raw.indexOf("      * Hist  #0:",a);
        if(a<0||b<a)throw new AssertionError("actual permission span");
        String block=raw.substring(a,b);
        if(block.indexOf(from)<0||block.indexOf(from)!=block.lastIndexOf(from))throw new AssertionError("nonunique permission mutation");
        return raw.substring(0,a)+block.replace(from,to)+raw.substring(b);
    }
    static String resumed(String raw){
        return permissionText(raw,"state=STOPPED delayedResume=false finishing=false","state=RESUMED delayedResume=false finishing=false");
    }
    static String withoutLeaf(String raw){
        int a=raw.indexOf("  * Recent #0:"),b=raw.indexOf("  * Recent #1:");
        if(a<0||b<a)throw new AssertionError("actual source shape");
        return (raw.substring(0,a)+raw.substring(b)).replace("Recent #1:","Recent #0:").replace("Recent #2:","Recent #1:").replace("Recent #3:","Recent #2:");
    }
    static String targetOnly(String raw){
        return raw.replace(", ActivityRecord{64005598 u10 com.android.permissioncontroller/.permission.ui.GrantPermissionsActivity t1000145}","");
    }
    static BackgroundOwnedSingleTask.Task targetTask(BackgroundOwnedSingleTask.Task t){
        return change(change(change(t,"top",HOME),"topUid",1010367),"count",1);
    }
    static BackgroundOwnedSingleTask.Task emptyRoot(Ctx c){
        return new BackgroundOwnedSingleTask.Task(c.root.id,912,0,-1,0,-1,0,c.rootToken,
            Collections.singletonList(c.rootCookie),null,null,null,null,null,false,false);
    }
    static PublicProfileRecentHistory.Baseline baseline(String raw)throws Exception{
        return new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(withoutLeaf(raw),target),900);
    }
    static void observe(PublicProfileRecentHistory.Baseline history,String raw,Ctx c,ProfilePermissionTransient.Proof proof,long at)throws Exception{
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
            history.observeOwnedParsed(raw,parsed,target,c.root,c.leaf,global(c.root,c.leaf),proof,912,at);
        }
    }
    static void oldParsed(String raw)throws Exception{
        Constructor<PublicProfileRecentHistory.Snapshot> ctor=PublicProfileRecentHistory.Snapshot.class.getDeclaredConstructor(
            String.class,ProfileTarget.class,ProfileTaskPolicy.Recents.Observation.class);
        ctor.setAccessible(true);
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){ctor.newInstance(raw,target,parsed);}
    }
    static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> displays(){return PublicPhysicalAuditHostTest.displays();}
    public static void main(String[] args)throws Exception{
        Path fixture=Paths.get(args[0]);target=ProfileTarget.fromWire(read(fixture.resolve("target-wire.txt")).trim());
        raw1=read(fixture.resolve("sample-1-recents.txt"));raw2=read(fixture.resolve("sample-2-recents.txt"));
        activity1=read(fixture.resolve("sample-1-activities.txt"));activity2=read(fixture.resolve("sample-2-activities.txt"));
        final Ctx c=new Ctx();
        test("actual target wire and both complete raw memberships",()->{
            yes(target.fullUid==1010367&&target.profile.userId==10&&target.profile.parentUserId==0
                &&target.sha256.equals("9942e17c0f4526996f2d88dc8c52d4c54fe409715814d14e5ebf8d303e6f2e13"),"actual target");
            yes(ProfileTaskPolicy.Recents.parse(raw1).ids.contains(1000145)&&ProfileTaskPolicy.Recents.parse(raw2).ids.contains(1000145),"actual membership");
        });
        test("original formal three-argument carrier still refuses actual sample 1",()->no("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->oldParsed(raw1)));
        test("original formal three-argument carrier still refuses actual sample 2",()->no("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->oldParsed(raw2)));
        test("original runtime Proof remains RESUMED-only on both actual STOPPED samples",()->{
            no("PROFILE_PERMISSION_ACTIVITY_IDENTITY_UNPROVEN",()->c.proof(activity1,1000,1001));
            no("PROFILE_PERMISSION_ACTIVITY_IDENTITY_UNPROVEN",()->c.proof(activity2,1100,1101));
        });
        test("recovery observation cannot be converted to runtime Proof",()->{
            yes(!ProfilePermissionTransient.Proof.class.isAssignableFrom(ProfilePermissionTransient.RecoveryObservation.class),"separate proof types");
            int declared=0;for(Constructor<?> ctor:ProfilePermissionTransient.RecoveryObservation.class.getDeclaredConstructors())
                if(!ctor.isSynthetic()){declared++;yes(Modifier.isPrivate(ctor.getModifiers()),"private declared recovery construction");}
            yes(declared==1,"exactly one declared recovery constructor");
            yes(Boolean.FALSE.equals(c.observation(activity1,1000,1001).evidence().get("input_or_cleanup_authority")),"read only proof");
        });
        test("recovery observation accepts original RESUMED path without changing runtime verify",()->{
            String port=resumed(activity1);yes(c.proof(port,1000,1001)!=null,"original proof still works");
            yes(c.observation(port,1000,1001)!=null,"read-only resumed observation");
        });
        test("STOPPED but visible permission row refused",()->no("PROFILE_PERMISSION_ACTIVITY_IDENTITY_UNPROVEN",()->c.observation(
            permissionText(activity1,"mVisibleRequested=false mVisible=false mClientVisible=false reportedDrawn=false reportedVisible=false",
                "mVisibleRequested=false mVisible=true mClientVisible=false reportedDrawn=false reportedVisible=false"),1000,1001)));
        test("STOPPED but client-visible permission row refused",()->no("PROFILE_PERMISSION_ACTIVITY_IDENTITY_UNPROVEN",()->c.observation(
            permissionText(activity1,"mVisibleRequested=false mVisible=false mClientVisible=false reportedDrawn=false reportedVisible=false",
                "mVisibleRequested=false mVisible=false mClientVisible=true reportedDrawn=false reportedVisible=false"),1000,1001)));
        test("STOPPED but app-stopped false refused",()->no("PROFILE_PERMISSION_ACTIVITY_IDENTITY_UNPROVEN",()->c.observation(
            permissionText(activity1,"mAppStopped=true","mAppStopped=false"),1000,1001)));
        test("STOPPED finishing permission row refused",()->no("PROFILE_PERMISSION_ACTIVITY_IDENTITY_UNPROVEN",()->c.observation(
            permissionText(activity1,"state=STOPPED delayedResume=false finishing=false","state=STOPPED delayedResume=false finishing=true"),1000,1001)));
        test("STOPPED permission foreign caller chain refused",()->no("PROFILE_PERMISSION_CALLER_UNPROVEN",()->c.observation(
            permissionText(activity1,"launchedFromUid=1010367","launchedFromUid=1010368"),1000,1001)));
        test("STOPPED permission wrong activity user refused",()->no("PROFILE_PERMISSION_CHAIN_IDENTITY_CHANGED",()->c.observation(
            permissionText(activity1,"ActivityRecord{64005598 u10","ActivityRecord{64005598 u0"),1000,1001)));
        test("STOPPED permission wrong result-to token refused",()->no("PROFILE_PERMISSION",()->c.observation(
            permissionText(activity1,"resultTo=ActivityRecord{238763524","resultTo=ActivityRecord{238763525"),1000,1001)));
        test("actual sample 1 full STOPPED recovery observation and owned read",()->{
            try(PublicProfileRecentHistory.RecoveryRead r=start(c,raw1,activity1,1000)){
                yes(r.observedIds().contains(1000145),"actual leaf observed");
                yes(Boolean.FALSE.equals(r.evidence().get("old_baseline_reset"))&&Boolean.FALSE.equals(r.evidence().get("input_or_cleanup_authority")),"read only");
            }
        });
        test("actual sample 2 full STOPPED recovery observation and owned read",()->{
            try(PublicProfileRecentHistory.RecoveryRead r=start(c,raw2,activity2,1100)){yes(r.observedIds().contains(1000145),"actual leaf 2");}
        });
        test("normal Baseline reads actual recents with explicit counterfactual empty baseline and RESUMED activity ports",()->{
            PublicProfileRecentHistory.Baseline b=baseline(raw1);
            observe(b,raw1,c,c.proof(resumed(activity1),1000,1001),1001);
            observe(b,raw2,c,c.proof(resumed(activity2),1100,1101),1101);
            yes(b.observedIds().contains(1000145),"normal current leaf");
            yes(!Boolean.TRUE.equals(b.evidence().get("history_failed")),"no failure");
        });
        test("normal legacy observeParsed cannot use retained task fields as fresh proof",()->{
            final PublicProfileRecentHistory.Baseline b=baseline(raw1);
            no("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->{
                try(ProfileTaskPolicy.Recents.Observation p=ProfileTaskPolicy.Recents.parseObservation(raw1)){
                    b.observeParsed(raw1,p,target,c.root,c.leaf,912,1001);
                }
            });
        });
        test("current owned scope never grants target absence",()->no("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicProfileRecentHistory.absence(raw1,target)));
        test("normal requireTargetAbsent remains strict with owned leaf",()->no("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->baseline(raw1).requireTargetAbsent(raw1,target,1001)));
        test("wrong full leaf UID refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,change(c.leaf,"uid",1010368),912,null,1001)));
        test("wrong profile user refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,change(c.leaf,"user",0),912,null,1001)));
        test("wrong parent refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,change(c.leaf,"parent",2371),912,null,1001)));
        test("wrong display refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,change(c.leaf,"display",913),912,null,1001)));
        test("root cookie missing refused",()->no("PHYSICAL_OWNED_RECENT_TASKINFO",()->PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),change(c.root,"noCookies",null),c.leaf,912,null,1001)));
        test("foreign managed leaf in complete global census refused",()->no("PROFILE_FOREIGN_TARGET_LEAF",()->PublicOwnGroupPhysicalFence.ownedPair(target,foreignGlobal(c),c.root,c.leaf,912,c.proof(resumed(activity1),1000,1001),1001)));
        test("global visible and organizer isVisible remain distinct presentation facts",()->{
            BackgroundOwnedSingleTask.Task other=change(c.root,"visible",true);
            yes(PublicOwnGroupPhysicalFence.ownedPair(target,global(other,c.leaf),c.root,c.leaf,912,c.proof(resumed(activity1),1000,1001),1001)!=null,
                "distinct visibility fields must not become an identity equality");
        });
        test("permission top requires complete typed proof",()->no("PHYSICAL_OWNED_RECENT_PERMISSION_MISSING",()->PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,c.leaf,912,null,1001)));
        test("stale typed permission proof refused",()->no("PROFILE_PERMISSION_PROOF_STALE_OR_CHANGED",()->PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,c.leaf,912,c.proof(resumed(activity1),1000,1001),3001)));
        test("permission proof for replaced live Binder token refused",()->no("PROFILE_PERMISSION_PROOF_STALE_OR_CHANGED",()->PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,change(c.leaf,"token",new Object()),912,c.proof(resumed(activity1),1000,1001),1001)));
        test("current row flags changed refused",()->no("PHYSICAL_OWNED_RECENT_TUPLE",()->{try(PublicProfileRecentHistory.RecoveryRead ignored=start(c,raw1.replace("flg=0x18000000","flg=0x10000000"),activity1,1000)){ignored.evidence();}}));
        test("foreign activity in current managed leaf refused",()->no("PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY",()->{try(PublicProfileRecentHistory.RecoveryRead ignored=start(c,raw1.replace("ctrip.android.publicproduct.home.view.CtripHomeActivity t1000145","foreign.Home t1000145").replace("ctrip.android.view/foreign.Home","foreign.pkg/foreign.Home"),activity1,1000)){ignored.evidence();}}));
        test("permission recent record token differs from full activity proof",()->no("PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY",()->{try(PublicProfileRecentHistory.RecoveryRead ignored=start(c,raw1.replace("ActivityRecord{64005598","ActivityRecord{64005599"),activity1,1000)){ignored.evidence();}}));
        test("activity order cannot be invented from target package",()->{
            String a="ActivityRecord{238763524 u10 "+HOME+" t1000145}",b="ActivityRecord{64005598 u10 com.android.permissioncontroller/.permission.ui.GrantPermissionsActivity t1000145}";
            no("PHYSICAL_OWNED_RECENT_ACTIVITY_CHAIN",()->{try(PublicProfileRecentHistory.RecoveryRead ignored=start(c,raw1.replace(a+", "+b,b+", "+a),activity1,1000)){ignored.evidence();}});
        });
        test("missing permission activity in recents cannot satisfy TaskInfo count",()->no("PHYSICAL_OWNED_RECENT_ACTIVITY_CHAIN",()->{try(PublicProfileRecentHistory.RecoveryRead ignored=start(c,targetOnly(raw1),activity1,1000)){ignored.evidence();}}));
        test("truncated raw refused before scoped interpretation",()->no("PHYSICAL_OMITTED_VISIBLE_PARTIAL_SECTION",()->{try(PublicProfileRecentHistory.RecoveryRead ignored=start(c,raw1.substring(0,raw1.length()/2),activity1,1000)){ignored.evidence();}}));
        test("unknown omitted physical row remains refused",()->{
            String altered=raw1.replace("activityType=2","activityType=1");
            no("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->{try(PublicProfileRecentHistory.RecoveryRead ignored=start(c,altered,activity1,1000)){ignored.evidence();}});
        });
        test("single membership carrier cannot be claimed twice",()->{
            PublicOwnGroupPhysicalFence.OwnedPair pair=PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,c.leaf,912,c.proof(resumed(activity1),1000,1001),1001);
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw1)){
                PublicOwnGroupPhysicalFence.inspectOwnedRecents(raw1,parsed,pair);
                no("PROFILE_RECENT_OBSERVATION_REUSED",()->PublicOwnGroupPhysicalFence.inspectOwnedRecents(raw1,parsed,pair));
            }
        });
        test("equal bytes from another String are not the same carrier",()->{
            PublicOwnGroupPhysicalFence.OwnedPair pair=PublicOwnGroupPhysicalFence.ownedPair(target,global(c.root,c.leaf),c.root,c.leaf,912,c.proof(resumed(activity1),1000,1001),1001);
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw1)){
                no("PROFILE_RECENT_OBSERVATION_RAW_MISMATCH",()->PublicOwnGroupPhysicalFence.inspectOwnedRecents(new String(raw1),parsed,pair));
            }
        });
        test("target-only current leaf can be read without permission authority",()->{
            BackgroundOwnedSingleTask.Task root=targetTask(c.root),leaf=targetTask(c.leaf);String raw=targetOnly(raw1);
            try(PublicProfileRecentHistory.RecoveryRead r=PublicProfileRecentHistory.recoveryRead(raw,target,global(root,leaf),root,leaf,912,null,1000,1001)){
                yes(r.observedIds().contains(1000145),"target-only leaf");
            }
        });
        test("recovery pair transition compares exact live tokens and protected history",()->{
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000);
                PublicProfileRecentHistory.RecoveryRead next=first.next(raw2,global(c.root,c.leaf),c.root,c.leaf,c.observation(activity2,1100,1101),1100,1101)){
                first.requireSame(next,10);yes(next.observedIds().contains(1000145),"pair remains observed");
            }
        });
        test("recovery root-only then gone keeps strict absence parser",()->{
            String absent=withoutLeaf(raw2);BackgroundOwnedSingleTask.Task empty=emptyRoot(c);
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000);
                PublicProfileRecentHistory.RecoveryRead rootOnly=first.next(absent,global(empty,null),empty,null,null,1100,1101);
                PublicProfileRecentHistory.RecoveryRead gone=rootOnly.next(absent,global(null,null),null,null,null,1200,1201)){
                first.requireSame(gone,10);yes(!gone.observedIds().contains(1000145),"counterfactual removal");
                yes(Boolean.FALSE.equals(gone.evidence().get("root_live"))&&Boolean.FALSE.equals(gone.evidence().get("leaf_live")),"both gone host port");
            }
        });
        test("root-only cannot hide surviving managed leaf",()->{
            BackgroundOwnedSingleTask.Task empty=emptyRoot(c);
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000)){
                no("PUBLIC_RECOVERY_EMPTY_ROOT_CHANGED",()->first.next(withoutLeaf(raw1),global(c.root,c.leaf),empty,null,null,1100,1101));
            }
        });
        test("removed leaf cannot reappear under earlier capability",()->{
            BackgroundOwnedSingleTask.Task empty=emptyRoot(c);
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000);
                PublicProfileRecentHistory.RecoveryRead next=first.next(withoutLeaf(raw1),global(empty,null),empty,null,null,1100,1101)){
                no("PUBLIC_RECOVERY_REMOVED_CAPABILITY_RETURNED",()->next.next(raw2,global(c.root,c.leaf),c.root,c.leaf,c.observation(activity2,1200,1201),1200,1201));
            }
        });
        test("changed root capability refused on next read",()->{
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000)){
                no("PUBLIC_RECOVERY_ROOT_CAPABILITY_CHANGED",()->first.next(raw2,global(c.root,c.leaf),change(c.root,"token",new Object()),c.leaf,c.observation(activity2,1100,1101),1100,1101));
            }
        });
        test("hidden unresolved record change remains refused",()->{
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000)){
                no("HISTORY",()->first.next(raw2.replace("Task{2bbd66 #1182","Task{2bbd67 #1182"),global(c.root,c.leaf),c.root,c.leaf,c.observation(activity2,1100,1101),1100,1101));
            }
        });
        test("normal user physical presentation changes are audited",()->{
            String nextRaw=raw2.replace("lastActiveTime=1297769130","lastActiveTime=1297769131");
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000);
                PublicProfileRecentHistory.RecoveryRead next=first.next(nextRaw,global(c.root,c.leaf),c.root,c.leaf,c.observation(activity2,1100,1101),1100,1101)){
                first.requireSame(next,10);yes(Boolean.TRUE.equals(next.evidence().get("unrelated_physical_history_changes_observed")),"physical change audited");
            }
        });
        test("fresh read age uses original two-second bound",()->no("PUBLIC_RECOVERY_READ_SCOPE_OR_AGE",()->PublicProfileRecentHistory.recoveryRead(raw1,target,global(c.root,c.leaf),c.root,c.leaf,912,c.observation(activity1,1000,1001),1000,3001)));
        test("recovery comparison ten seconds means elapsed seconds",()->{
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000);
                PublicProfileRecentHistory.RecoveryRead next=first.next(raw2,global(c.root,c.leaf),c.root,c.leaf,c.observation(activity2,12000,12001),12000,12001)){
                no("PUBLIC_RECOVERY_READ_INTERVAL_EXPIRED",()->first.requireSame(next,10));
            }
        });
        test("recovery clock cannot reverse",()->{
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000)){
                no("PUBLIC_RECOVERY_READ_SEQUENCE",()->first.next(raw2,global(c.root,c.leaf),c.root,c.leaf,c.observation(activity2,1000,1001),1000,1001));
            }
        });
        test("read cannot transfer to another thread",()->{
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000)){
                AtomicReference<Throwable> result=new AtomicReference<Throwable>();
                Thread t=new Thread(()->{try{first.observedIds();}catch(Throwable error){result.set(error);}});
                t.start();t.join();yes(result.get()!=null&&causes(result.get()).contains("PUBLIC_RECOVERY_READ_THREAD"),"thread boundary");
            }
        });
        test("closed read cannot authorize another sample",()->{
            PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000);first.close();
            no("PUBLIC_RECOVERY_READ_CLOSED",()->first.next(raw2,global(c.root,c.leaf),c.root,c.leaf,c.observation(activity2,1100,1101),1100,1101));
        });
        test("physical audit uses already claimed same recents and permission activity bytes",()->{
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000)){
                Map<Integer,String> audit=PublicOwnGroupPhysicalFence.captureBootstrapRecovery(activity1,PublicPhysicalAuditHostTest.windows(),raw1,displays(),target,first,1001);
                yes(audit.size()==2&&audit.containsKey(0)&&audit.containsKey(1),"original physical display audit");
                no("PUBLIC_RECOVERY_READ_STALE_OR_DIFFERENT",()->PublicOwnGroupPhysicalFence.captureBootstrapRecovery(activity1,PublicPhysicalAuditHostTest.windows(),new String(raw1),displays(),target,first,1001));
                no("PUBLIC_RECOVERY_PERMISSION_ACTIVITY_READ_CHANGED",()->PublicOwnGroupPhysicalFence.captureBootstrapRecovery(activity2,PublicPhysicalAuditHostTest.windows(),raw1,displays(),target,first,1001));
            }
        });
        test("physical target escape remains refused",()->{
            try(PublicProfileRecentHistory.RecoveryRead first=start(c,raw1,activity1,1000)){
                no("PHYSICAL_BACKGROUND_FOCUS_ESCAPED",()->PublicOwnGroupPhysicalFence.captureBootstrapRecovery(activity1,
                    PublicPhysicalAuditHostTest.windows().replace("Window{ad u0","Window{ad u10"),raw1,displays(),target,first,1001));
            }
        });
        JSONObject out=new JSONObject();out.put("schema","hepta.owned-recents-projection-host.v1");out.put("all_pass",failed==0);
        out.put("cases",cases);out.put("case_count",cases.length());out.put("assertions",checks);out.put("failed_cases",failed);
        out.put("actual_recents_and_activities_complete",true);out.put("actual_target_wire",true);
        out.put("binder_global_pm_clock_ports_synthetic",true);out.put("counterfactual_absence_is_device_evidence",false);
        out.put("phone_operations",0);out.put("cleanup_executed",false);out.put("model_executed",false);
        System.out.println(out.toString(2));if(failed!=0)System.exit(1);
    }
}
