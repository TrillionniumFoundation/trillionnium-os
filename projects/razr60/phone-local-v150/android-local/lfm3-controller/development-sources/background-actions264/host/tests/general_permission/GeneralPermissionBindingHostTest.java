package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;
import org.trillionnium.hepta.background.*;

/** Tests actual pure admission/budget/worker-drain methods. Unsafe only allocates
 * explicit HOST state for routing and malformed lifecycle tests; no constructed
 * state is passed to an Android window, authenticated RPC, or input method. */
public final class GeneralPermissionBindingHostTest {
    static final String OWNER="在携程查询2027年1月5日从北京到上海的单程机票，1名成人。";
    static final String TASK="0123456789abcdef0123456789abcdef";
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<>();
    static Object unsafe;static Method allocate;
    interface Checked{void run()throws Exception;}
    static void ok(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void test(String name,Checked body)throws Exception{int before=assertions;body.run();Map<String,Object> r=new LinkedHashMap<>();r.put("name",name);r.put("passed",true);r.put("assertions",assertions-before);cases.add(r);}
    static Throwable unwrap(Throwable x){while(x instanceof InvocationTargetException)x=((InvocationTargetException)x).getCause();return x;}
    static void refuses(Checked body,String code)throws Exception{
        try{body.run();throw new AssertionError("expected refusal "+code);}catch(Exception e){Throwable cause=unwrap(e);ok(cause instanceof IllegalStateException&&(code==null||code.equals(cause.getMessage())),"wrong refusal: "+cause);}
    }
    static String hash(char c){char[] s=new char[64];Arrays.fill(s,c);return new String(s);}
    static ProfileTarget target(String pkg){return new ProfileTarget(new ProfileIdentity(10,11,0,ProfileIdentity.MANAGED),1012345,pkg,
            pkg+"/"+pkg+".Main",1,Collections.singletonMap("base",hash('d')),Collections.singleton(hash('e')));}
    static Field field(Class<?> c,String name)throws Exception{for(Class<?> at=c;at!=null;at=at.getSuperclass())try{Field f=at.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(name);}
    static void set(Object o,String name,Object value)throws Exception{field(o.getClass(),name).set(o,value);}
    static Object blank(Class<?> c)throws Exception{return allocate.invoke(unsafe,c);}
    static Object call(Object o,String name)throws Exception{Method m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);return m.invoke(o);}
    static void sources(Path jar)throws Exception{
        for(String name:Arrays.asList("GeneralAppSession","GeneralAppSession$Run","GeneralAppResource","BackgroundSession","ProfilePermissionAndroidAdapter",
                "ProfilePermissionUiSession","ProfilePermissionUiSession$Work","ProfilePermissionInitialization","NativeAppGoal","TaskAuthorization","MainActivity")){
            Class<?> c=Class.forName("org.trillionnium.hepta.local."+name,false,GeneralPermissionBindingHostTest.class.getClassLoader());
            ok(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"full JAR CodeSource: "+name);
        }
    }
    static GeneralAppPermissionPreparation.Start start()throws Exception{
        NativeAppGoal goal=NativeAppGoal.parse(OWNER,ProfileTarget.CTRIP);ok(goal!=null,"original complete owner parser");
        return GeneralAppPermissionPreparation.Start.fromOwnerButton(goal,
                PublicPermissionControllerUi.fromMainActivityButton(10481,42,9,0,900,goal.ownerSha256));
    }
    static GeneralAppPermissionPreparation ledger()throws Exception{return(GeneralAppPermissionPreparation)blank(GeneralAppPermissionPreparation.class);}
    static void candidate()throws Exception{
        test("explicit_literal_owner_and_same_known_installation_only",()->{
            GeneralAppPermissionPreparation.Start start=start();ok(GeneralAppPermissionPreparation.eligible(start,OWNER,target(ProfileTarget.CTRIP)),"same Ctrip goal");
            ok(!GeneralAppPermissionPreparation.eligible(null,OWNER,target(ProfileTarget.CTRIP)),"old API remains unchanged");
            ok(!GeneralAppPermissionPreparation.eligible(start,OWNER,target(ProfileTarget.XIAOMI)),"other App not admitted");
            refuses(()->GeneralAppPermissionPreparation.eligible(start,OWNER+"额外要求",target(ProfileTarget.CTRIP)),"GENERAL_PERMISSION_ORIGINAL_GOAL");
        });
        test("unknown_incomplete_or_same_city_goal_cannot_activate_preparation",()->{
            for(String owner:Arrays.asList("在携程查询机票","北京到上海","在携程查询2027年1月5日从北京到北京的单程机票，1名成人。","允许所有权限")){
                NativeAppGoal goal=NativeAppGoal.parse(owner,ProfileTarget.CTRIP);
                refuses(()->GeneralAppPermissionPreparation.requireGoal(goal,owner),"GENERAL_PERMISSION_ORIGINAL_GOAL");
            }
        });
        test("controller_start_hint_must_bind_the_original_owner",()->{
            NativeAppGoal goal=NativeAppGoal.parse(OWNER,ProfileTarget.CTRIP);
            refuses(()->GeneralAppPermissionPreparation.Start.fromOwnerButton(goal,null),"GENERAL_PERMISSION_START_OWNER");
            refuses(()->GeneralAppPermissionPreparation.Start.fromOwnerButton(goal,
                    PublicPermissionControllerUi.fromMainActivityButton(10481,42,9,0,900,hash('9'))),"GENERAL_PERMISSION_START_OWNER");
        });
        test("preparation_bound_preserves_work_deadline_and_21500ms_cap",()->{
            ok(GeneralAppPermissionPreparation.preparationDeadline(1000,100000)==22500,"bounded total preparation");
            ok(GeneralAppPermissionPreparation.preparationDeadline(1000,18000)==18000,"work bound wins");
            refuses(()->GeneralAppPermissionPreparation.preparationDeadline(1000,1000),"GENERAL_PERMISSION_PREPARATION_CLOCK");
            refuses(()->GeneralAppPermissionPreparation.preparationDeadline(-1,1000),"GENERAL_PERMISSION_PREPARATION_CLOCK");
            refuses(()->GeneralAppPermissionPreparation.preparationDeadline(Long.MAX_VALUE-10,Long.MAX_VALUE),"GENERAL_PERMISSION_PREPARATION_CLOCK");
        });
        test("worker_keeps_legacy_12000ms_and_original_phase_bound",()->{
            ok(GeneralAppPermissionPreparation.workerDeadline(1000,50000)==13000,"original 12 seconds");
            ok(GeneralAppPermissionPreparation.workerDeadline(1000,5000)==5000,"no renewed phase");
            refuses(()->GeneralAppPermissionPreparation.workerDeadline(1000,1000),"GENERAL_PERMISSION_WORKER_CLOCK");
            refuses(()->GeneralAppPermissionPreparation.workerDeadline(-1,1000),"GENERAL_PERMISSION_WORKER_CLOCK");
            refuses(()->GeneralAppPermissionPreparation.workerDeadline(Long.MAX_VALUE-10,Long.MAX_VALUE),"GENERAL_PERMISSION_WORKER_CLOCK");
        });
        test("actual_worker_ledger_has_one_admission_and_exact_finalizer",()->{
            GeneralAppPermissionPreparation p=ledger();Object worker=new Object();ok(p.drained(),"no worker is drained");
            p.admitted(worker);ok(!p.drained(),"admission remains occupied");
            refuses(()->p.admitted(worker),"GENERAL_PERMISSION_WORKER_ADMISSION_CHANGED");
            refuses(()->p.drained(new Object()),"GENERAL_PERMISSION_WORKER_DRAIN_CHANGED");ok(!p.drained(),"wrong completion cannot drain");
            p.drained(worker);ok(p.drained(),"exact finalizer drains");
            refuses(()->p.drained(worker),"GENERAL_PERMISSION_WORKER_DRAIN_CHANGED");
        });
        test("retirement_cannot_release_an_unreturned_worker_or_reopen_admission",()->{
            GeneralAppPermissionPreparation p=ledger();Object worker=new Object();p.admitted(worker);set(p,"retired",true);
            ok(!p.drained(),"retired worker still occupies admission");refuses(()->p.admitted(new Object()),"GENERAL_PERMISSION_WORKER_ADMISSION_CHANGED");
            p.drained(worker);ok(p.drained(),"actual finalizer may close retired worker");
            GeneralAppPermissionPreparation before=ledger();set(before,"retired",true);
            refuses(()->before.admitted(new Object()),"GENERAL_PERMISSION_WORKER_ADMISSION_CHANGED");
            refuses(()->ledger().admitted(null),"GENERAL_PERMISSION_WORKER_ADMISSION_CHANGED");
        });
        test("actual_General_Run_cleanup_waits_for_permission_and_existing_cancel_worker",()->{
            GeneralAppSession.Run run=(GeneralAppSession.Run)blank(GeneralAppSession.Run.class);
            set(run,"cancelWorkerQueued",new AtomicBoolean(false));set(run,"cancelWorkerFinished",false);
            GeneralAppPermissionPreparation p=ledger();set(run,"permissionPreparation",p);Object worker=new Object();
            ok(run.cancelWorkerDrained(),"no workers");p.admitted(worker);ok(!run.cancelWorkerDrained(),"permission worker keeps barrier");
            p.drained(worker);ok(run.cancelWorkerDrained(),"permission finalized");
            set(run,"cancelWorkerQueued",new AtomicBoolean(true));ok(!run.cancelWorkerDrained(),"old cancel barrier preserved");
            set(run,"cancelWorkerFinished",true);ok(run.cancelWorkerDrained(),"both true finally states required");
        });
        test("actual_adapter_routes_legacy_and_General_identity_without_fallback",()->{
            ProfileTarget target=target(ProfileTarget.CTRIP);
            BackgroundSession legacy=(BackgroundSession)blank(BackgroundSession.class);
            Class<?> legacySelectionType=field(BackgroundSession.class,"selection").getType();Object oldSelection=blank(legacySelectionType);
            set(oldSelection,"profileTarget",target);set(legacy,"selection",oldSelection);set(legacy,"displayId",7);
            ProfilePermissionAndroidAdapter old=(ProfilePermissionAndroidAdapter)blank(ProfilePermissionAndroidAdapter.class);set(old,"background",legacy);
            ok(((Integer)call(old,"ownedDisplayId"))==7&&call(old,"ownedTarget")==target,"legacy exact identity");
            GeneralAppResource resource=(GeneralAppResource)blank(GeneralAppResource.class);
            Object selected=blank(field(GeneralAppResource.class,"selected").getType());set(selected,"target",target);set(resource,"selected",selected);set(resource,"display",8);
            GeneralAppPermissionPreparation p=ledger();set(p,"resource",resource);
            ProfilePermissionAndroidAdapter general=(ProfilePermissionAndroidAdapter)blank(ProfilePermissionAndroidAdapter.class);set(general,"background",legacy);set(general,"general",p);
            ok(((Integer)call(general,"ownedDisplayId"))==8&&call(general,"ownedTarget")==target,"General actual captured resource; no old display fallback");
        });
        test("legacy_pure_permission_limits_and_ordinary_deny_role_unchanged",()->{
            ok(ProfilePermissionInitialization.MAX_SESSION_MS==12000,"legacy bound");
            ok(ProfilePermissionInitialization.DENY.equals(ProfilePermissionTransient.PACKAGE+":id/permission_deny_button"),"ordinary deny only");
        });
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("baseline|candidate fullJar outputJson");
        Path jar=Paths.get(args[1]).toRealPath();sources(jar);
        Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);unsafe=f.get(null);allocate=u.getMethod("allocateInstance",Class.class);
        if(args[0].equals("candidate")){ok(Paths.get(GeneralAppPermissionPreparation.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"new bridge full JAR");candidate();}
        else if(args[0].equals("baseline"))test("baseline_has_no_General_permission_adapter",()->{try{Class.forName("org.trillionnium.hepta.local.GeneralAppPermissionPreparation");throw new AssertionError("new adapter already exists");}catch(ClassNotFoundException expected){ok(true,"new adapter absent");}});
        else throw new IllegalArgumentException(args[0]);
        JSONObject out=new JSONObject().put("schema","hepta.general-permission-next.binding-host.v1").put("mode",args[0]).put("passed",true)
                .put("case_count",cases.size()).put("assertions",assertions).put("cases",cases).put("full_product_jar",jar.toString())
                .put("production_classes_shadowed",false).put("android_runtime_executed",false).put("phone_operations",0)
                .put("fixture_identities_are_synthetic",true).put("permission_input_executed",false)
                .put("live_General_Run_requireCurrent_executed",false).put("live_controller_UI_executed",false);
        Files.write(Paths.get(args[2]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
