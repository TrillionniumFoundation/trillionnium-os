package org.trillionnium.hepta.background;
import java.nio.file.*;
import java.lang.reflect.Field;
import java.util.*;
import org.json.*;

public final class InitializationAuditHostTest {
    interface Work { void run() throws Exception; }
    static int assertions,failed;
    static final JSONArray cases=new JSONArray();
    static ProfileTarget target;
    static String ready,activities,windows;
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Work work){
        JSONObject result=new JSONObject().put("name",name);int before=assertions;
        try{work.run();result.put("passed",true);}catch(Throwable failure){failed++;result.put("passed",false).put("error",causes(failure));}
        result.put("assertions",assertions-before);cases.put(result);
    }
    static String causes(Throwable e){StringBuilder s=new StringBuilder();for(Throwable t=e;t!=null;t=t.getCause())s.append(t.getClass().getSimpleName()).append(':').append(t.getMessage()).append('\n');return s.toString();}
    static void no(String code,Work work)throws Exception{
        try{work.run();}catch(Exception refusal){yes(causes(refusal).contains(code),"wrong refusal: "+causes(refusal));return;}
        throw new AssertionError("accepted "+code);
    }
    static void field(Object owner,String name,Object value)throws Exception{
        Field f=ProfileOwnedTask.class.getDeclaredField(name);f.setAccessible(true);f.set(owner,value);
    }
    static BackgroundOwnedSingleTask.Task change(BackgroundOwnedSingleTask.Task t,String field,Object value){
        int id=t.id,display=t.display,user=t.user,parent=t.parent,uid=t.uid,topUid=t.topUid,count=t.activities;
        Object token=t.token;String top=t.top;List<Object> cookies=t.cookies;boolean running=t.running,visible=t.visible;
        switch(field){
            case "token":token=value;break;case "uid":uid=(Integer)value;break;
            case "display":display=(Integer)value;break;case "user":user=(Integer)value;break;
            case "parent":parent=(Integer)value;break;case "id":id=(Integer)value;break;
            case "top":top=(String)value;break;case "topUid":topUid=(Integer)value;break;
            case "count":count=(Integer)value;break;case "cookies":cookies=Collections.emptyList();break;
            case "running":running=(Boolean)value;break;case "visible":visible=(Boolean)value;break;
            default:throw new AssertionError(field);
        }
        return new BackgroundOwnedSingleTask.Task(id,display,user,parent,uid,topUid,count,token,cookies,
            t.intentComponent,t.base,top,t.real,t.orig,running,visible);
    }
    static final class Port implements ProfileOwnedTask.Platform{
        final Object rootToken=new Object(),leafToken=new Object(),rootCookie=new Object(),launchCookie=new Object();
        BackgroundOwnedSingleTask.Task root,leaf;
        int cookie,guards,reads,effects;long clock=1000;
        Port(){
            root=new BackgroundOwnedSingleTask.Task(2370,912,0,-1,0,1010367,1,rootToken,
                Arrays.asList(rootCookie,launchCookie),null,InitializationReproduction.HOME,InitializationReproduction.HOME,null,null,true,true);
            leaf=new BackgroundOwnedSingleTask.Task(1000145,912,10,2370,1010367,1010367,1,leafToken,
                Collections.singletonList(launchCookie),InitializationReproduction.SPLASH,InitializationReproduction.HOME,
                InitializationReproduction.HOME,InitializationReproduction.SPLASH,null,true,true);
        }
        public ProfileTarget recheck(boolean ready){return target;}
        public void guard(){guards++;}
        public long now(){return clock;}
        public Object newCookie(){return cookie++==0?rootCookie:launchCookie;}
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            reads++;if(leaf!=null)return InitializationReproduction.global(root,leaf);
            return new ProfileTaskPolicy.Snapshot(Arrays.asList(
                new ProfileTaskPolicy.Root(1,0,0,0,false,null,null,new int[0],new int[0],new String[0],new int[0][]),
                new ProfileTaskPolicy.Root(2,1,0,0,false,null,null,new int[0],new int[0],new String[0],new int[0][]),
                new ProfileTaskPolicy.Root(root.id,root.display,0,0,false,null,null,
                    new int[0],new int[0],new String[0],new int[0][])));
        }
        public ProfileTaskPolicy.Recents recents()throws Exception{return ProfileTaskPolicy.Recents.parse(ready);}
        public String publicRecentsDump(){return leaf==null?InitializationReproduction.withoutLeaf(ready):ready;}
        public List<BackgroundOwnedSingleTask.Task> roots(){reads++;return Collections.singletonList(root);}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){reads++;yes(token==rootToken,"wrong root capability");
            return leaf==null?Collections.emptyList():Collections.singletonList(leaf);}
        public void createRoot(Object cookie){effects++;throw new AssertionError("no launch");}
        public void bindRoot(Object root,Object cookie){effects++;throw new AssertionError("no bind");}
        public void removeLeaf(Object token){effects++;throw new AssertionError("no remove");}
        public boolean deleteRoot(Object token){effects++;throw new AssertionError("no delete");}
        public void pause(){throw new AssertionError("no retry");}
    }
    static final class Fixture{
        final Port port=new Port();final ProfileOwnedTask owner;int callbacks;
        Fixture()throws Exception{
            PublicProfileRecentHistory.Baseline history=new PublicProfileRecentHistory.Baseline(
                PublicProfileRecentHistory.absence(InitializationReproduction.withoutLeaf(ready),target),900);
            owner=new ProfileOwnedTask(port,target,"55555555-5555-4555-8555-555555555555","66666666-6666-4666-8666-666666666666",912,history);
            // Synthetic host Binder/PM ports, never a production deserialization route.
            field(owner,"prepared",true);field(owner,"dispatchMarked",true);field(owner,"startAccepted",true);
            field(owner,"root",port.root);field(owner,"leaf",port.leaf);field(owner,"leafTokenId","fixture-live-leaf");
        }
        Map<Integer,String> audit()throws Exception{return audit(ready,windows);}
        Map<Integer,String> audit(String recents,String window)throws Exception{
            return owner.readPublicInitializationAudit(target,912,(global,root,leaf,permission,now)->{
                callbacks++;
                PublicOwnGroupPhysicalFence.OwnedPair pair=PublicOwnGroupPhysicalFence.ownedPair(target,global,root,leaf,912,permission,now);
                return PublicOwnGroupPhysicalFence.captureOwnedInitialization(activities,window,recents,
                    InitializationReproduction.displays(window),target,null,pair);
            },2000);
        }
    }
    public static void main(String[] args)throws Exception{
        Path fixture=Paths.get(args[0]);
        target=ProfileTarget.fromWire(InitializationReproduction.read(fixture.resolve("target-wire.txt")).trim());
        ready=InitializationReproduction.targetOnly(InitializationReproduction.read(fixture.resolve("sample-1-recents.txt")));
        activities=InitializationReproduction.read(fixture.resolve("inspect-r2-activities.txt"));
        windows=InitializationReproduction.read(fixture.resolve("inspect-r2-windows.txt"));
        test("active owner supplies exact live pair and complete physical audit",()->{
            Fixture f=new Fixture();Map<Integer,String> result=f.audit();
            yes(result.size()==2&&result.containsKey(0)&&result.containsKey(1),"both physical displays");
            yes(f.callbacks==1&&f.port.guards>=2&&f.port.reads>=3&&f.port.effects==0,"read-only live owner guards");
        });
        test("ordinary unproved parser still refuses actual owned row",()->{
            no("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicOwnGroupPhysicalFence.capture(activities,windows,ready,
                InitializationReproduction.displays(windows),target));
            no("PHYSICAL_INITIALIZATION_OWNED_PROOF_REQUIRED",()->PublicOwnGroupPhysicalFence.captureOwnedInitialization(
                activities,windows,ready,InitializationReproduction.displays(windows),target,null,null));
        });
        for(String changed:new String[]{"token","uid","display","user","parent","id"})test("changed live leaf "+changed+" is rejected",()->{
            Fixture f=new Fixture();Object value="token".equals(changed)?new Object():
                "uid".equals(changed)?1010368:"display".equals(changed)?913:
                "user".equals(changed)?0:"parent".equals(changed)?2371:"id".equals(changed)?1000146:0;
            f.port.leaf=change(f.port.leaf,changed,value);
            try{f.audit();throw new AssertionError("accepted foreign live leaf");}
            catch(ProfileTaskPolicy.Refusal expected){yes(f.callbacks==0&&f.port.effects==0,"rejected before parser");}
        });
        test("retained exact Binder leaf does not require launch cookie to persist",()->{
            Fixture f=new Fixture();f.port.leaf=change(f.port.leaf,"cookies",0);
            yes(f.audit().size()==2&&f.callbacks==1&&f.port.effects==0,"retained identity remains complete");
        });
        test("retired or identity-unknown owner cannot supply proof",()->{
            for(String changed:new String[]{"retiring","identityUnknown"}){
                Fixture f=new Fixture();field(f.owner,changed,true);
                no("PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED",()->f.audit());
                yes(f.callbacks==0&&f.port.effects==0,"retired owner stayed read-only");
            }
        });
        test("freshness deadline is preserved before and after callback",()->{
            Fixture early=new Fixture();early.port.clock=2000;
            no("PROFILE_PERMISSION_READ_DEADLINE",()->early.audit());
            Fixture late=new Fixture();
            no("PROFILE_PERMISSION_READ_DEADLINE",()->late.owner.readPublicInitializationAudit(target,912,
                (global,root,leaf,permission,now)->{late.port.clock=2000;return Collections.emptyMap();},2000));
            yes(early.callbacks==0&&early.port.effects+late.port.effects==0,"no effects on stale read");
        });
        test("proof cannot transfer to another display or target",()->{
            Fixture f=new Fixture();
            no("PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED",()->f.owner.readPublicInitializationAudit(target,913,
                (g,r,l,p,n)->Collections.emptyMap(),2000));
            no("PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED",()->f.owner.readPublicInitializationAudit(null,912,
                (g,r,l,p,n)->Collections.emptyMap(),2000));
        });
        test("foreign uid in current raw recents is rejected",()->{
            Fixture f=new Fixture();
            no("PHYSICAL_OWNED_RECENT",()->f.audit(ready.replace("effectiveUid=u10a367","effectiveUid=u10a368"),windows));
            yes(f.port.effects==0,"no recents mutation");
        });
        test("physical target escape stays rejected after valid owned recents",()->{
            Fixture f=new Fixture();
            int a=windows.indexOf("  Display: mDisplayId=0"),b=windows.indexOf("  Display: mDisplayId=",a+1);
            yes(a>=0,"actual physical main display block");
            String body=windows.substring(a,b<0?windows.length():b)
                .replaceAll("(?m)^  mCurrentFocus=[^\\r\\n]+$","  mCurrentFocus=Window{cafeba u10 "+InitializationReproduction.HOME+"}")
                .replaceAll("(?m)^  mFocusedApp=[^\\r\\n]+$","  mFocusedApp=ActivityRecord{deadbeef u10 "+InitializationReproduction.HOME+" t1000145}");
            String changed=windows.substring(0,a)+body+(b<0?"":windows.substring(b));
            yes(!changed.equals(windows),"physical target escape mutation");
            no("PHYSICAL_",()->f.audit(ready,changed));
            yes(f.port.effects==0,"escape never produces input");
        });
        test("permission top needs original complete runtime permission proof",()->{
            Fixture f=new Fixture();f.port.root=change(change(f.port.root,"top",ProfilePermissionTransient.COMPONENT),"topUid",1010335);
            f.port.leaf=change(change(f.port.leaf,"top",ProfilePermissionTransient.COMPONENT),"topUid",1010335);
            no("PROFILE_PERMISSION_PROOF_UNAVAILABLE",()->f.audit());
            yes(f.callbacks==0&&f.port.effects==0,"permission state not promoted");
        });
        test("strict prelaunch physical baseline succeeds with no owned target row",()->{
            Map<Integer,String> result=PublicOwnGroupPhysicalFence.capture(activities,windows,InitializationReproduction.withoutLeaf(ready),
                InitializationReproduction.displays(windows),target);
            yes(result.size()==2&&result.containsKey(0)&&result.containsKey(1),"original strict null-owner branch");
        });
        test("non-null unlaunched owner never supplies a fabricated live pair",()->{
            for(String stage:new String[]{"prepared","dispatchMarked","startAccepted","leaf"}){
                Fixture f=new Fixture();field(f.owner,stage,"leaf".equals(stage)?null:false);
                no("PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED",()->f.audit());
                yes(f.callbacks==0&&f.port.reads==0&&f.port.effects==0,"early owner cannot enter parser");
            }
        });
        test("first no-leaf WAITING stays pending until a complete first claim",()->{
            Fixture f=new Fixture();BackgroundOwnedSingleTask.Task live=f.port.leaf;
            field(f.owner,"leaf",null);f.port.leaf=null;
            yes("WAITING".equals(f.owner.initializationState(2000)),"accepted launch with no leaf waits");
            no("PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED",()->f.audit());
            yes(f.callbacks==0&&f.port.effects==0,"broker must not audit this pre-observed phase");
            f.port.leaf=live;
            yes("APP_READY".equals(f.owner.initializationState(2000)),"complete first claim");
            yes(f.audit().size()==2&&f.callbacks==1&&f.port.effects==0,"post-observed physical audit");
        });
        for(String state:new String[]{"visible","running"})test("retained WAITING from "+state+" keeps exact audit capability",()->{
            Fixture f=new Fixture();f.port.leaf=change(f.port.leaf,state,false);
            yes("WAITING".equals(f.owner.initializationState(2000)),"presentation-only WAITING");
            yes(f.audit().size()==2&&f.callbacks==1&&f.port.effects==0,"prepare_state/done audit accepts retained identity");
        });
        test("lost retained leaf refuses instead of becoming unclaimed WAITING",()->{
            Fixture f=new Fixture();f.port.leaf=null;
            no("PROFILE_OWNED_LEAF_DISAPPEARED",()->f.owner.initializationState(2000));
            no("PROFILE_FOREIGN_CHILD_TASK",()->f.audit());
            yes(f.callbacks==0&&f.port.effects==0,"no strict fallback after identity loss");
        });
        JSONObject out=new JSONObject().put("schema","hepta.public-initialization-audit-host.v1")
            .put("all_pass",failed==0).put("case_count",cases.length()).put("failed_cases",failed)
            .put("assertions",assertions).put("cases",cases).put("phone_operations",0)
            .put("binder_pm_clock_ports_synthetic",true).put("actual_historical_raw_fixture",true);
        System.out.println(out);if(failed>0)System.exit(1);
    }
}
