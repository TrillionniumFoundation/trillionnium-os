package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import java.util.jar.*;
import org.json.*;

/** Actual owner/settings bytes and real production lifecycle/coordinator methods.
 * The Android/settings-committed/scheduler boundary is an explicit host port.
 * No live settings transaction, service/Binder admission, durable task start,
 * model, UI input, phone file or execution success is fabricated. */
public final class AutomaticStartLifecycleActualReplay {
    static int assertions;static final List<String> cases=new ArrayList<String>();
    static final sun.misc.Unsafe U;
    static Path output;static String appJar,owner;static BackgroundAutoTargetPreferences.Snapshot saved;
    static {try{Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);U=(sun.misc.Unsafe)f.get(null);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
    interface Run {void run()throws Exception;}
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void test(String name,Run run)throws Exception{run.run();cases.add(name);}
    static Throwable reject(Run run,String why)throws Exception{
        try{run.run();}catch(IllegalArgumentException|IllegalStateException|IOException good){assertions++;return good;}
        throw new AssertionError("not refused: "+why);
    }
    @SuppressWarnings("unchecked") static <T>T blank(Class<T> c)throws Exception{return (T)U.allocateInstance(c);}
    static Field field(Class<?> c,String n)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);return f;}
    static void set(Object o,String n,Object v)throws Exception{field(o.getClass(),n).set(o,v);}
    static Method method(Class<?> c,String n,Class<?>...types)throws Exception{Method m=c.getDeclaredMethod(n,types);m.setAccessible(true);return m;}
    static Object call(Object o,String n,Class<?>[] types,Object...args)throws Exception{
        try{return method(o.getClass(),n,types).invoke(o,args);}catch(InvocationTargetException e){Throwable x=e.getCause();if(x instanceof Exception)throw (Exception)x;if(x instanceof Error)throw (Error)x;throw e;}
    }
    static String sha(byte[] b){return HeptaAccessibilityService.sha(b);}
    static byte[] selected(BackgroundAutoTargetPreferences.Entry e)throws Exception{
        return ModelProfile.named(e.modelProfile).visual()?RuntimeConfigTransaction.selectedVisualTools(e.modelProfile,e.compute):RuntimeConfigTransaction.selected(e.modelProfile,e.compute);
    }
    static LocalModelEngine.RuntimeGeneration runtime(byte[] bytes)throws Exception{
        Path dir=Files.createTempDirectory(output,"config-");Path path=dir.resolve("runtime-config.json");
        Files.write(path,bytes);Files.setPosixFilePermissions(path,PosixFilePermissions.fromString("rw-------"));
        RuntimeConfigTransaction.Snapshot source=(RuntimeConfigTransaction.Snapshot)method(RuntimeConfigTransaction.class,"read",File.class,int.class).invoke(null,path.toFile(),65536);
        LocalRuntimeConfig config=RuntimeConfigTransaction.decode(source);source.unchanged();
        return new LocalModelEngine.RuntimeGeneration(config,source,null,null);
    }
    static final class Port implements AutomaticStartSession.Platform {
        final LocalProbeApplication app;final LocalModelSettings settings;final LocalTaskSession tasks;final LocalModelEngine engine;
        final HeptaAccessibilityService service;final BackgroundAutoTargetResolver.Resolution resolution;
        final BackgroundAutoTargetPreferences.Entry entry;
        final AutomaticStartSession session;final AutomaticStartSession.Capture capture;
        LocalModelEngine.RuntimeGeneration current;LocalModelSettings.Operation operation;
        LocalModelSettings.Completion completion;AutomaticStartSession.Handoff handoff;
        boolean idle=true,fresh=true,busy,blocked,acceptSchedule=true,consume=true,throwSchedule;
        int schedules,settingsCalls,publishes,currentChecks;
        Port(String instruction,boolean sameConfig)throws Exception{
            resolution=BackgroundAutoTargetResolver.resolve(instruction,saved,TaskAuthorization.parse(instruction));
            entry=resolution.choose(null);app=blank(LocalProbeApplication.class);settings=blank(LocalModelSettings.class);
            tasks=blank(LocalTaskSession.class);engine=blank(LocalModelEngine.class);service=blank(HeptaAccessibilityService.class);
            current=AutomaticStartLifecycleActualReplay.runtime(sameConfig?selected(entry):RuntimeConfigTransaction.selected(ModelProfile.LFM3.id,"npu"));
            Constructor<AutomaticStartSession> ctor=AutomaticStartSession.class.getDeclaredConstructor(AutomaticStartSession.Platform.class);ctor.setAccessible(true);session=ctor.newInstance(this);
            set(app,"automaticStarts",session);set(settings,"app",app);
            capture=new AutomaticStartSession.Capture(resolution,entry,"user_button",null,current,service);
        }
        public void mainOnly(){if(android.os.Looper.myLooper()!=android.os.Looper.getMainLooper())throw new IllegalStateException("host not main");}
        public void requireIdle(AutomaticStartSession.Capture c){mainOnly();if(!idle)throw new IllegalStateException("ported real admission unavailable");}
        public void requireCurrent(AutomaticStartSession.Capture c){mainOnly();currentChecks++;if(!fresh)throw new IllegalStateException("ported current target/config/owner unavailable");}
        public LocalModelEngine.RuntimeGeneration runtime(){return current;}
        public boolean settingsBusy(){return busy;}
        public boolean settingsBlocked(){return blocked;}
        public LocalModelSettings.Operation settings(AutomaticStartSession.Capture c,LocalModelSettings.Completion cb)throws Exception{
            check(session.ownsCompletion(cb),"actual internal callback admitted only to its current Work");settingsCalls++;completion=cb;
            Constructor<LocalModelSettings.Operation> ctor=LocalModelSettings.Operation.class.getDeclaredConstructor(LocalModelEngine.RuntimeGeneration.class,byte[].class,LocalModelSettings.Completion.class);
            ctor.setAccessible(true);operation=ctor.newInstance(current,selected(entry),cb);busy=true;return operation;
        }
        public String settingsFailure(AutomaticStartSession.Capture c){return "explicit host completion failure";}
        public boolean schedule(AutomaticStartSession.Handoff h)throws Exception{
            schedules++;handoff=h;check(session.permitsSchedule(h),"production current handoff check before host scheduler port");
            if(consume)h.enter(tasks,engine);if(throwSchedule)throw new IOException("explicit unconfirmed reservation port");return acceptSchedule;
        }
        public boolean owns(LocalTaskSession t,LocalModelEngine e){return t==tasks&&e==engine;}
        public void publish(){publishes++;}
        void begin()throws Exception{session.begin(capture);}
        void delivered(boolean succeeded,boolean desired)throws Exception{
            busy=false;if(desired)current=AutomaticStartLifecycleActualReplay.runtime(selected(entry));
            call(settings,"completeOperation",new Class<?>[]{LocalModelSettings.Operation.class,boolean.class,LocalModelEngine.RuntimeGeneration.class},operation,succeeded,current);
        }
        MainActivity activity()throws Exception{MainActivity a=blank(MainActivity.class);set(a,"automaticStarts",session);return a;}
        void completedExactlyOnce()throws Exception{
            check(schedules==1&&!session.pending(),"one host scheduler handoff and no pending Start");
            handoff.authorization.requireOwner(capture.owner);
            check(handoff.owner.equals(capture.owner)&&capture.originalAuthorization.allowedTools.containsAll(handoff.authorization.allowedTools),"exact owner and no added tools");
            check(handoff.runtime==current&&entry.matches(current.configuration()),"exact current model generation and saved config");
            check(handoff.selection.controllerUi==null,"no captured, renewed or fabricated visible locator");
            check(handoff.selection.taskTarget.packageName.equals(entry.packageName()),"saved target unchanged");
            reject(()->handoff.enter(tasks,engine),"handoff already entered");
            check(!session.permitsSchedule(handoff),"retired handoff not current");
        }
    }
    static android.text.TextWatcher watcher(MainActivity a)throws Exception{
        try(JarFile jar=new JarFile(appJar)){
            Enumeration<JarEntry> it=jar.entries();
            while(it.hasMoreElements()){
                String n=it.nextElement().getName();
                if(!n.matches("org/trillionnium/hepta/local/MainActivity\\$[0-9]+\\.class"))continue;
                Class<?> c=Class.forName(n.substring(0,n.length()-6).replace('/','.'),false,AutomaticStartLifecycleActualReplay.class.getClassLoader());
                if(android.text.TextWatcher.class.isAssignableFrom(c)){
                    Constructor<?> ctor=c.getDeclaredConstructor(MainActivity.class);ctor.setAccessible(true);return (android.text.TextWatcher)ctor.newInstance(a);
                }
            }
        }throw new AssertionError("actual Main TextWatcher unavailable");
    }
    static android.os.Bundle restored(String owner){android.os.Bundle b=new android.os.Bundle();b.putBoolean("scope_ui_saved",true);b.putString("scope_ui_task",owner);return b;}
    static android.widget.EditText presented(MainActivity a,String text)throws Exception{
        android.widget.EditText edit=new android.widget.EditText(a);edit.setText(text);set(a,"taskInput",edit);edit.addTextChangedListener(watcher(a));return edit;
    }
    public static void main(String[] args)throws Exception{
        appJar=args[0];Path settings=Paths.get(args[1]),original=Paths.get(args[2]);output=Paths.get(args[3]);Files.createDirectories(output);
        byte[] rawSettings=Files.readAllBytes(settings),rawOwner=Files.readAllBytes(original);
        check(sha(rawSettings).equals("520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248"),"actual saved settings bytes");
        saved=BackgroundAutoTargetPreferences.decode(new String(rawSettings,StandardCharsets.UTF_8));
        check(saved.sha256.equals("cd7e4c49914f20387b574410fa2a3dd56d6600dc5e88d90ed062fb122b11a347"),"actual logical snapshot");
        JSONObject originalOwner=new JSONObject(new String(rawOwner,StandardCharsets.UTF_8));owner=originalOwner.getString("instruction");
        check(owner.contains("Hepta本地验收20261208-161-Qwen"),"actual Notes161 complete instruction");
        check(originalOwner.getJSONObject("task_authorization").getJSONObject("execution_target").getJSONObject("automatic_target_resolution")
            .getString("saved_target_list_sha256").equals(saved.sha256),"actual owner was bound to these archived preferences");
        JSONObject xiaomi=new JSONObject(new String(Files.readAllBytes(Paths.get(args[4])),StandardCharsets.UTF_8));
        JSONObject ctrip=new JSONObject(new String(Files.readAllBytes(Paths.get(args[5])),StandardCharsets.UTF_8));
        for(JSONObject actual:Arrays.asList(xiaomi,ctrip))check(actual.getJSONObject("task_authorization").getJSONObject("execution_target")
            .getJSONObject("automatic_target_resolution").getString("saved_target_list_sha256").equals(saved.sha256),"actual profile owner bound to same unchanged saved snapshot");
        test("stopped-and-destroyed-Activity-does-not-retire-owned-Start",()->{
            Port p=new Port(owner,false);p.begin();MainActivity a=p.activity();
            check(p.session.owner().equals(owner),"pending owner presentation is exact");
            call(a,"onStop",new Class<?>[0]);call(a,"onDestroy",new Class<?>[0]);
            check(p.session.pending()&&p.settingsCalls==1&&p.schedules==0,"actual Main lifecycle leaves settings ticket pending");
            p.delivered(true,true);p.completedExactlyOnce();
            p.delivered(true,false);check(p.schedules==1,"actual repeated completeOperation does not deliver second task");
        });
        test("same-owner-restoration-does-not-call-editor-watcher",()->{
            Port p=new Port(owner,false);p.begin();MainActivity replacement=p.activity();
            android.widget.EditText edit=presented(replacement,p.session.owner());int before=edit.sets;
            call(replacement,"restoreScopeUi",new Class<?>[]{android.os.Bundle.class},restored(owner));
            check(edit.sets==before&&p.session.pending(),"exact same UI restore does not create edit or cancel");
            check(field(MainActivity.class,"scopeLaunchError").get(replacement)==null,"original unscoped restore validated");
            p.delivered(true,true);p.completedExactlyOnce();
        });
        test("different-saved-owner-still-invokes-real-edit-cancellation",()->{
            Port p=new Port(owner,false);p.begin();MainActivity a=p.activity();android.widget.EditText e=presented(a,p.session.owner());
            call(a,"restoreScopeUi",new Class<?>[]{android.os.Bundle.class},restored(owner+"\n更改本次指令"));
            check(e.sets==2&&!p.session.pending(),"different restore still went through real watcher");p.delivered(true,true);check(p.schedules==0,"cancelled restore never schedules");
        });
        test("actual-user-text-watcher-retires-Start",()->{
            Port p=new Port(owner,false);p.begin();MainActivity a=p.activity();android.widget.EditText e=presented(a,p.session.owner());e.setText(owner+"编辑");
            check(!p.session.pending(),"actual watcher cancels");p.delivered(true,true);check(p.schedules==0,"late setting callback not a Start");
        });
        test("scope-restore-validation-not-weakened",()->{
            Port p=new Port(owner,false);p.begin();MainActivity a=p.activity();presented(a,owner);android.os.Bundle b=restored(owner);b.putBoolean("scope_ui_consumed",true);
            call(a,"restoreScopeUi",new Class<?>[]{android.os.Bundle.class},b);
            check(field(MainActivity.class,"scopeLaunchError").get(a)!=null,"original inconsistent unscoped claim still fails");p.session.cancel("test end");
        });
        test("explicit-cancel-allows-settings-finish-without-task",()->{
            Port p=new Port(owner,false);p.begin();check(p.session.cancel("owner Stop"),"Stop consumes pending ticket");
            p.delivered(true,true);check(p.schedules==0&&!p.session.pending()&&"owner Stop".equals(p.session.presentation()),"settings commit does not reanimate cancelled task");
            p.session.clearPresentation();check(p.session.presentation()==null,"next accepted task may clear old presentation");
        });
        test("presentation-clear-cannot-retire-current-ticket",()->{
            Port p=new Port(owner,false);p.begin();String text=p.session.presentation();p.session.clearPresentation();check(text.equals(p.session.presentation())&&p.session.pending(),"active preparation remains shown");p.session.cancel("end");
        });
        test("actual-LocalTaskSession-Stop-retires-preparation",()->{
            Port p=new Port(owner,false);p.begin();set(p.tasks,"context",p.app);set(p.tasks,"ui",new UiActivityObservers.Subscriptions<LocalTaskSession.Listener>());
            p.tasks.stop();check(!p.session.pending(),"real TaskSession Stop retired the application ticket");p.delivered(true,true);check(p.schedules==0,"Stop followed by successful settings cannot schedule");
        });
        test("actual-manual-task-admission-cannot-compete-with-preparation",()->{
            Port p=new Port(owner,false);p.begin();set(p.tasks,"context",p.app);set(p.tasks,"engine",p.engine);
            check(!p.tasks.schedule(owner,"user_button",null,500),"actual TaskSession early admission refuses competing manual start");
            check(p.schedules==0&&p.session.pending(),"original preparation remains the only owner");p.session.cancel("end");
        });
        test("actual-settings-entry-rejects-manual-or-foreign-completion",()->{
            Port p=new Port(owner,false);p.begin();
            reject(()->p.settings.start(ModelProfile.LFM3.id,"npu",false),"manual settings cannot replace automatic operation");
            reject(()->p.settings.startAutomatic(p.entry.modelProfile,p.entry.compute,false,(op)->{}),"foreign completion is not owned");
            check(p.settingsCalls==1&&p.session.pending(),"no competing settings or cancellation induced by rejected API");p.session.cancel("end");
        });
        test("wrong-completion-object-refused",()->{
            Port p=new Port(owner,false);p.begin();Port other=new Port(owner,false);other.begin();
            p.completion.completed(other.operation);check(!p.session.pending()&&p.schedules==0,"wrong operation cannot complete this ticket");
            p.delivered(true,true);check(p.schedules==0,"original completion cannot revive failed ticket");other.session.cancel("end");
        });
        test("unfinished-completion-refused",()->{
            Port p=new Port(owner,false);p.begin();p.completion.completed(p.operation);check(!p.session.pending()&&p.schedules==0,"uncompleted operation refused");
        });
        test("failed-settings-completion-refused",()->{
            Port p=new Port(owner,false);p.begin();p.delivered(false,false);check(p.schedules==0&&!p.session.pending(),"failure cannot begin business");
        });
        test("same-runtime-is-not-a-settings-commit",()->{
            Port p=new Port(owner,false);p.begin();p.delivered(true,false);check(p.schedules==0&&!p.session.pending(),"previous generation cannot masquerade as committed desired runtime");
        });
        test("current-admission-change-refuses-continuation",()->{
            Port p=new Port(owner,false);p.begin();p.idle=false;p.delivered(true,true);check(p.schedules==0&&!p.session.pending(),"task/lease admission still current");
        });
        test("owner-settings-profile-date-or-service-change-refuses-continuation",()->{
            Port p=new Port(owner,false);p.begin();p.fresh=false;p.delivered(true,true);check(p.schedules==0&&!p.session.pending(),"live platform guard refusal has no fallback");
        });
        test("settings-blocked-refuses-continuation",()->{
            Port p=new Port(owner,false);p.begin();p.blocked=true;p.delivered(true,true);check(p.schedules==0&&!p.session.pending(),"unsettled settings retains barrier");
        });
        test("actual-source-bytes-changed-refuses-same-generation",()->{
            Port p=new Port(owner,true);Files.write(p.current.source.path.toPath(),new byte[]{'x'});
            reject(()->p.begin(),"actual config source changed");check(p.schedules==0&&!p.session.pending(),"real unchanged source check refused");
        });
        test("same-config-immediate-start-still-once",()->{
            Port p=new Port(owner,true);p.begin();check(p.settingsCalls==0,"no redundant settings");p.completedExactlyOnce();
        });
        test("refused-task-reservation-not-retried",()->{
            Port p=new Port(owner,false);p.begin();p.acceptSchedule=false;p.delivered(true,true);p.delivered(true,false);
            check(p.schedules==1&&!p.session.pending(),"one refused attempt and no retry");reject(()->p.handoff.enter(p.tasks,p.engine),"consumed refused handoff");
        });
        test("unknown-task-reservation-not-retried",()->{
            Port p=new Port(owner,false);p.begin();p.throwSchedule=true;p.delivered(true,true);p.delivered(true,false);
            check(p.schedules==1&&!p.session.pending(),"one unknown attempt and no retry");
        });
        test("scheduler-must-consume-real-handoff",()->{
            Port p=new Port(owner,false);p.begin();p.consume=false;p.delivered(true,true);check(p.schedules==1&&!p.session.pending()&&p.session.presentation()!=null,"unconsumed handoff never treated as accepted");
        });
        test("second-begin-while-pending-refused",()->{
            Port p=new Port(owner,false);p.begin();reject(()->p.begin(),"already pending");check(p.settingsCalls==1,"one owned operation");p.session.cancel("end");
        });
        test("late-cancelled-operation-cannot-complete-new-ticket",()->{
            Port p=new Port(owner,false);p.begin();LocalModelSettings.Operation old=p.operation;p.session.cancel("old");
            AutomaticStartSession.Capture next=new AutomaticStartSession.Capture(p.resolution,p.entry,"user_button",null,p.current,p.service);p.session.begin(next);
            call(p.settings,"completeOperation",new Class<?>[]{LocalModelSettings.Operation.class,boolean.class,LocalModelEngine.RuntimeGeneration.class},old,true,p.current);
            check(p.session.pending()&&p.schedules==0,"old callback ignored while new work owns settings");p.delivered(true,true);p.completedExactlyOnce();
        });
        test("application-close-cannot-resume",()->{
            Port p=new Port(owner,false);p.begin();p.session.close();p.delivered(true,true);check(p.schedules==0&&!p.session.pending(),"closed app session has no continuation");reject(()->p.begin(),"closed session");
        });
        test("captured-source-and-service-mandatory",()->{
            Port p=new Port(owner,false);
            reject(()->new AutomaticStartSession.Capture(p.resolution,p.entry,"debug",null,p.current,p.service),"no debug origin");
            reject(()->new AutomaticStartSession.Capture(p.resolution,p.entry,"user_button",null,p.current,null),"no missing source service");
        });
        test("capture-retains-no-Activity-View-or-controller-locator",()->{
            for(Field f:AutomaticStartSession.Capture.class.getDeclaredFields()){
                check(!android.app.Activity.class.isAssignableFrom(f.getType())&&!android.view.View.class.isAssignableFrom(f.getType()),"no Activity/View in immutable capture");
                check(!f.getType().getName().contains("ControllerUi"),"no old locator in capture");
            }
        });
        test("actual-Xiaomi-owner-retains-target-model-and-no-submit-after-detach",()->{
            Port p=new Port(xiaomi.getString("instruction"),false);p.begin();MainActivity a=p.activity();call(a,"onStop",new Class<?>[0]);p.delivered(true,true);p.completedExactlyOnce();
            check(p.handoff.selection.independentProfileDisplay&&p.handoff.selection.profileTarget.profile.userId==10,"same exact managed profile scope");
            check(p.handoff.selection.taskTarget.packageName.equals("com.xiaomi.shop")&&!p.handoff.authorization.allowedTools.contains("submit"),"no order/payment submission authority added");
            check(p.handoff.runtime.configuration().profile==ModelProfile.LFM3_VL_2B,"actual saved visual model preserved");
        });
        test("actual-Ctrip-owner-handoff-does-not-mint-visible-locator",()->{
            Port p=new Port(ctrip.getString("instruction"),false);p.begin();MainActivity a=p.activity();call(a,"onStop",new Class<?>[0]);p.delivered(true,true);p.completedExactlyOnce();
            check(p.handoff.selection.independentProfileDisplay&&p.handoff.selection.profileTarget.profile.userId==10,"same isolated Ctrip profile");
            check(p.handoff.selection.taskTarget.packageName.equals("ctrip.android.view")&&!p.handoff.authorization.allowedTools.contains("submit"),"read-only query authority preserved");
            check(p.handoff.runtime.configuration().profile==ModelProfile.GUI_OWL_4B,"actual saved GUI model preserved");
        });
        check(android.system.Os.openCount()==0&&android.system.Os.opens==android.system.Os.closes,"all real host configuration reads closed");
        JSONObject result=new JSONObject().put("passed",true).put("cases",cases.size()).put("assertions",assertions).put("case_names",cases)
            .put("actual_owner_sha256",sha(rawOwner)).put("settings_sha256",sha(rawSettings)).put("logical_settings_sha256",saved.sha256)
            .put("phone_operations",0).put("business_starts",0).put("model_inference",false).put("host_platform_ports",true)
            .put("real_config_source_reads",android.system.Os.opens).put("App_started_without_visible_activity_on_phone",false);
        Files.write(output.resolve("candidate.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result);
    }
}
