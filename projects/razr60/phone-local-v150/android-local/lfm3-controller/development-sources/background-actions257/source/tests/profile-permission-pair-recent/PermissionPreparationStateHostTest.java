package org.trillionnium.hepta.background;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Calls the real full physical reader and the broker's real accepted-read
 * consumer. Framework IO is explicitly authored; no Android lifecycle or phone
 * action is claimed. Real permission Proof objects come only from verify(). */
public final class PermissionPreparationStateHostTest {
    static int assertions;static final List<String> names=new ArrayList<String>();
    interface Work{void run()throws Exception;}
    static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static void test(String name,Work w)throws Exception{w.run();names.add(name);System.out.println("PASS "+name);}
    static Throwable refused(Work w)throws Exception{try{w.run();throw new AssertionError("expected refusal");}catch(AssertionError e){throw e;}catch(Throwable e){while(e instanceof InvocationTargetException)e=((InvocationTargetException)e).getCause();return e;}}
    static String code(Throwable e){return String.valueOf(e.getMessage());}
    static Object get(Object o,String n)throws Exception{return FinishingRecentHostTest.get(o,n);}
    static void set(Object o,String n,Object v)throws Exception{FinishingRecentHostTest.set(o,n,v);}
    static Object allocate(Class<?> c)throws Exception{return FinishingRecentHostTest.allocate(c);}
    static boolean permission(FinishingRecentHostTest.Rig r){return r.mode().equals("coherent_permission")||r.mode().equals("mixed_permission");}
    static BackgroundOwnedSingleTask.Task root(FinishingRecentHostTest.Rig r){BackgroundOwnedSingleTask.Task t=r.rootRow();return permission(r)?FinishingRecentHostTest.permission(t):t;}
    static BackgroundOwnedSingleTask.Task leaf(FinishingRecentHostTest.Rig r){BackgroundOwnedSingleTask.Task t=r.leafRow();return permission(r)?FinishingRecentHostTest.permission(t):t;}
    static FinishingRecentHostTest.Rig rig(String... modes)throws Exception{
        final FinishingRecentHostTest.Rig r=new FinishingRecentHostTest.Rig();r.arm(modes);
        ProfileOwnedTask.Platform p=(ProfileOwnedTask.Platform)Proxy.newProxyInstance(ProfileOwnedTask.Platform.class.getClassLoader(),
                new Class<?>[]{ProfileOwnedTask.Platform.class},(proxy,m,args)->{
            String n=m.getName();
            if(n.equals("roots"))return r.f.root?Collections.singletonList(root(r)):Collections.emptyList();
            if(n.equals("children")){yes(args[0]==r.f.rootToken,"same actual root token used by port");return r.f.app?Collections.singletonList(leaf(r)):Collections.emptyList();}
            if(n.equals("snapshot"))return permission(r)?PermissionPairRecentHostTest.permissionGlobal(r,root(r),leaf(r)):r.snapshot();
            if(n.equals("permissionTransient"))return permission(r)?PermissionPairRecentHostTest.proof(r,(BackgroundOwnedSingleTask.Task)args[0],(BackgroundOwnedSingleTask.Task)args[1]):null;
            try{return m.invoke(r,args);}catch(InvocationTargetException e){throw e.getCause();}
        });
        // The live owner was admitted by the original fixture. Replace only its
        // explicit IO port, retaining its original root/leaf tokens and cookies.
        set(r.owned,"platform",p);android.app.ActivityManager.service=new StateServer(r);return r;
    }
    public static final class StateServer implements android.os.IInterface,android.os.IBinder {
        final FinishingRecentHostTest.Rig r;StateServer(FinishingRecentHostTest.Rig r){this.r=r;}
        public android.os.IBinder asBinder(){return this;}
        public void dump(FileDescriptor fd,String[] argv)throws IOException{
            String raw;
            if(Arrays.equals(argv,new String[]{"-a","activities"})){r.activityReads++;raw=permission(r)?PermissionPairRecentHostTest.permissionActivities():FinishingRecentHostTest.activities();}
            else if(Arrays.equals(argv,new String[]{"-a","displays"})){r.windowReads++;raw=FinishingRecentHostTest.windows();}
            else if(Arrays.equals(argv,new String[]{"-a","recents"})){r.recentReads++;r.guardsAfterRecent=0;
                String mode=r.mode().equals("coherent_permission")?"live_permission":r.mode().equals("mixed_permission")?"clean":r.mode();
                raw=FinishingRecentHostTest.recent(mode);if(r.physicalDrift)r.displays.values[0].state=1;
            }else throw new AssertionError("unexpected read "+Arrays.toString(argv));
            android.os.ParcelFileDescriptor.write(fd,raw.getBytes(StandardCharsets.UTF_8));
        }
    }
    static PublicOwnGroupPhysicalReader.InitializationRead read(FinishingRecentHostTest.Rig r,boolean allowed)throws Exception{
        return PublicOwnGroupPhysicalReader.readInitialization(new StateServer(r),r.displays,null,r.framework,r.scope,r.f.actual,
                7,"hepta-bg-"+FinishingRecentHostTest.GEN,null,r.owned,allowed,()->r.deadline);
    }
    static BackgroundDisplayBroker broker(FinishingRecentHostTest.Rig r,PublicOwnGroupPhysicalReader.InitializationRead sample,String before)throws Exception{
        BackgroundDisplayBroker b=(BackgroundDisplayBroker)allocate(BackgroundDisplayBroker.class);
        BrokerProtocol.Config config=(BrokerProtocol.Config)allocate(BrokerProtocol.Config.class);set(config,"publicOwnGroupScope",r.scope);set(b,"config",config);
        set(b,"profilePreparationState",before);set(b,"permissionPhysicalBaseline",sample.physicalAudit);set(b,"permissionPhysicalAudit",sample.physicalAudit);
        set(b,"permissionProjectionBaseline",sample.projection);set(b,"permissionProjectionCurrent",sample.projection);return b;
    }
    static void accept(BackgroundDisplayBroker b,PublicOwnGroupPhysicalReader.InitializationRead sample)throws Exception{
        Method m=BackgroundDisplayBroker.class.getDeclaredMethod("acceptPermissionPreparationRead",PublicOwnGroupPhysicalReader.InitializationRead.class);m.setAccessible(true);m.invoke(b,sample);
    }
    static void complete(FinishingRecentHostTest.Rig r,PublicOwnGroupPhysicalReader.InitializationRead sample,String state,int count)throws Exception{
        yes(sample.physicalAudit.size()==2&&sample.physicalAudit.containsKey(0)&&sample.physicalAudit.containsKey(1),"both physical audits complete");
        yes(state.equals(sample.requireOwnedPreparationState()),"state is from accepted owned sample");
        yes(r.activityReads==count&&r.windowReads==count&&r.recentReads==count,"no additional raw read for state propagation");
    }
    public static void main(String[] args)throws Exception{
        test("normal complete read supplies actual ready state",()->{FinishingRecentHostTest.Rig r=rig("clean");PublicOwnGroupPhysicalReader.InitializationRead v=read(r,true);complete(r,v,"APP_READY",1);yes(!r.used()&&r.pauses==0,"no retry on stable app");});
        test("strict live permission proof supplies pending without ready shortcut",()->{FinishingRecentHostTest.Rig r=rig("coherent_permission");PublicOwnGroupPhysicalReader.InitializationRead v=read(r,true);complete(r,v,"PERMISSION_PENDING",1);yes(!r.used()&&r.pauses==0,"no retry on stable permission");});
        test("real preliminary pending is superseded by accepted complete replacement",()->{
            FinishingRecentHostTest.Rig r=rig("mixed_permission","clean");String preliminary=r.owned.initializationState(r.deadline);yes("PERMISSION_PENDING".equals(preliminary),"real state producer observed pending");
            PublicOwnGroupPhysicalReader.InitializationRead v=read(r,true);complete(r,v,"APP_READY",2);yes(r.used()&&r.pauses==1&&r.now()==1020,"one existing retry and original clock");
            BackgroundDisplayBroker b=broker(r,v,preliminary);accept(b,v);yes("APP_READY".equals(get(b,"profilePreparationState")),"actual broker consumer replaces stale pending");
        });
        test("replacement that still has permission remains pending",()->{FinishingRecentHostTest.Rig r=rig("mixed_permission","coherent_permission");PublicOwnGroupPhysicalReader.InitializationRead v=read(r,true);complete(r,v,"PERMISSION_PENDING",2);BackgroundDisplayBroker b=broker(r,v,"APP_READY");accept(b,v);yes("PERMISSION_PENDING".equals(get(b,"profilePreparationState")),"accepted permission evidence never changed to ready");});
        test("stable ready consumer uses no extra IO",()->{FinishingRecentHostTest.Rig r=rig("clean");PublicOwnGroupPhysicalReader.InitializationRead v=read(r,false);BackgroundDisplayBroker b=broker(r,v,"PERMISSION_PENDING");accept(b,v);complete(r,v,"APP_READY",1);yes(r.pauses==0&&!r.used(),"consumer allocated no retry");});
        test("permission mixed read without original opt in cannot publish state",()->{FinishingRecentHostTest.Rig r=rig("mixed_permission","clean");Throwable t=refused(()->read(r,false));yes(t instanceof PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged,"exact typed refusal retained");yes(r.activityReads==1&&r.pauses==0&&!r.used(),"no replacement permission granted");});
        test("second mixed read fails without publishing earlier state",()->{FinishingRecentHostTest.Rig r=rig("mixed_permission","mixed_permission","clean");Throwable t=refused(()->read(r,true));yes(t instanceof PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged,"second mixed graph rejected");yes(r.activityReads==2&&r.pauses==1&&r.used(),"no third read");});
        for(String failure:new String[]{"framework","guard","clock","physical","scope"})test("final "+failure+" refusal prevents state publication",()->{
            FinishingRecentHostTest.Rig r=rig("clean");if(failure.equals("framework"))r.finalFrameworkFailure=true;if(failure.equals("guard"))r.finalGuardFailure=true;
            if(failure.equals("clock"))r.finalClockFailure=true;if(failure.equals("physical"))r.physicalDrift=true;if(failure.equals("scope"))r.scopeDrift=true;
            refused(()->read(r,true));yes(r.pauses==0&&!r.used(),"final refusal does not create a retry");
        });
        for(String change:new String[]{"root_token","leaf_uid","root_cookie"})test("replacement "+change+" refuses before state publish",()->{FinishingRecentHostTest.Rig r=rig("mixed_permission","clean");r.onPause=()->{if(change.equals("root_token"))r.f.rootToken=new Object();if(change.equals("leaf_uid"))r.f.wrongUid=true;if(change.equals("root_cookie"))r.f.missingRootCookie=true;};Throwable t=refused(()->read(r,true));yes(t instanceof ProfileTaskPolicy.Refusal&&r.used()&&r.pauses==1,"real ownership rejection remains decisive");});
        test("consumer rejects a different audit object before changing pending",()->{FinishingRecentHostTest.Rig r=rig("clean");PublicOwnGroupPhysicalReader.InitializationRead v=read(r,true);BackgroundDisplayBroker b=broker(r,v,"PERMISSION_PENDING");set(b,"permissionPhysicalAudit",new LinkedHashMap<Integer,String>(v.physicalAudit));Throwable t=refused(()->accept(b,v));yes(code(t).equals("PROFILE_PERMISSION_PUBLIC_OWNERSHIP_CHANGED"),"actual identity guard rejects copied audit");yes("PERMISSION_PENDING".equals(get(b,"profilePreparationState")),"old state preserved on refusal");});
        test("consumer rejects missing current projection before state update",()->{FinishingRecentHostTest.Rig r=rig("clean");PublicOwnGroupPhysicalReader.InitializationRead v=read(r,true);BackgroundDisplayBroker b=broker(r,v,"PERMISSION_PENDING");set(b,"permissionProjectionCurrent",null);refused(()->accept(b,v));yes("PERMISSION_PENDING".equals(get(b,"profilePreparationState")),"pending preserved after projection failure");});
        for(String missing:new String[]{null,"WAITING","NOT_STARTED"})test("non owned state "+missing+" cannot become ready",()->{FinishingRecentHostTest.Rig r=rig("clean");PublicOwnGroupPhysicalReader.InitializationRead actual=read(r,true);
            Constructor<PublicOwnGroupPhysicalReader.InitializationRead> c=PublicOwnGroupPhysicalReader.InitializationRead.class.getDeclaredConstructor(Map.class,PermissionWindowObservation.PublicInitialization.class,String.class);c.setAccessible(true);
            // Explicitly malformed consumer input, not a manufactured successful owner proof.
            PublicOwnGroupPhysicalReader.InitializationRead v=c.newInstance(actual.physicalAudit,actual.projection,missing);BackgroundDisplayBroker b=broker(r,v,"PERMISSION_PENDING");Throwable t=refused(()->accept(b,v));yes(code(t).equals("PUBLIC_INITIALIZATION_OWNED_STATE_MISSING"),"missing owned state rejected");yes("PERMISSION_PENDING".equals(get(b,"profilePreparationState")),"no ready fallback");});
        JSONObject out=new JSONObject().put("schema","hepta.permission-preparation-state-host.v1").put("all_pass",true).put("cases",names.size()).put("assertions",assertions).put("names",new JSONArray(names))
                .put("phone_operations",0).put("production_shadow_classes",false).put("actual_android_lifecycle_executed",false).put("real_full_reader_and_broker_consumer_executed",true);
        Files.write(Paths.get(args[0]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
