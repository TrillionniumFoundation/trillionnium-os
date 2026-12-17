package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/**
 * Executes the production initial-window coordinator and its typed read token.
 * All Android/Binder reads in this test are explicitly authored callback ports.
 * The real task has no archived AX census; no authored window is called its
 * missing first sample. No production class or Android class is replaced.
 */
public final class PermissionInitialWindowCoordinationHostTest {
    static final String P="org.trillionnium.hepta.local.";
    static final String TARGET="ctrip.android.view";
    static final String PC=org.trillionnium.hepta.background.ProfilePermissionTransient.PACKAGE;
    static final String TASK="59e40ccbc70a4aeb99d87f9dd3f2dae2";
    static final String ORIGINAL="owned PermissionController root unavailable";
    static final long DEADLINE=12000;
    static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static Class<?> adapterClass,tokenClass,readClass,workClass;
    static Method first,consume,evidence,classify;
    static Constructor<?> tokenConstructor;
    static Object unsafe;
    static Method allocate;
    interface Checked { void run() throws Throwable; }

    static void ok(boolean value,String message) {
        assertions++;
        if(!value)throw new AssertionError(message);
    }
    static Throwable unwrap(Throwable x) {
        while(x instanceof InvocationTargetException && ((InvocationTargetException)x).getCause()!=null)
            x=((InvocationTargetException)x).getCause();
        return x;
    }
    static Throwable refuses(Checked body,String text)throws Throwable{
        Throwable got=null;
        try{body.run();}catch(Throwable x){got=unwrap(x);}
        ok(got!=null,"expected refusal: "+text);
        if(got instanceof AssertionError)throw got;
        ok(text.isEmpty()||(got.getMessage()!=null&&got.getMessage().contains(text)),"unexpected refusal: "+got);
        return got;
    }
    static void one(String name,Checked body){
        int before=assertions;
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
        try{body.run();row.put("passed",true);}
        catch(Throwable x){x=unwrap(x);row.put("passed",false);row.put("failure",x.toString());x.printStackTrace(System.err);}
        row.put("assertions",assertions-before);cases.add(row);
    }
    static Field field(Class<?> c,String name)throws Exception{
        for(Class<?> at=c;at!=null;at=at.getSuperclass()){
            try{Field f=at.getDeclaredField(name);f.setAccessible(true);return f;}
            catch(NoSuchFieldException missing){}
        }
        throw new NoSuchFieldException(c.getName()+"."+name);
    }
    static Object value(Object x,String key)throws Exception{return field(x.getClass(),key).get(x);}
    static void put(Object x,String key,Object v)throws Exception{field(x.getClass(),key).set(x,v);}
    static Object blank(Class<?> c)throws Exception{return allocate.invoke(unsafe,c);}
    static Method method(Class<?> c,String name,Class<?>... args)throws Exception{
        Method m=c.getDeclaredMethod(name,args);m.setAccessible(true);return m;
    }
    static Object call(Method m,Object target,Object... args)throws Throwable{
        try{return m.invoke(target,args);}catch(InvocationTargetException e){throw e.getCause();}
    }
    static Object adapter(long deadline)throws Exception{
        Class<?> bgClass=Class.forName(P+"BackgroundSession");
        Object bg=blank(bgClass);
        Class<?> selectionClass=field(bgClass,"selection").getType();
        Object selection=blank(selectionClass);
        Object profile=blank(field(selectionClass,"profileTarget").getType());
        put(profile,"packageName",TARGET);put(selection,"profileTarget",profile);
        put(bg,"selection",selection);put(bg,"displayId",215);
        Object adapter=blank(adapterClass);
        put(adapter,"background",bg);put(adapter,"deadline",deadline);put(adapter,"closed",false);
        return adapter;
    }
    static ProfilePermissionInitialization.Window w(int id,int display,int task,int type,int layer,
                                                    String pkg,boolean active,boolean focus){
        return new ProfilePermissionInitialization.Window(id,display,task,type,layer,pkg,active,focus);
    }
    static ProfilePermissionInitialization.Window target(){
        return w(916,215,1000046,1,0,TARGET,true,true);
    }
    static List<ProfilePermissionInitialization.Window> windows(){
        return new ArrayList<ProfilePermissionInitialization.Window>(Arrays.asList(target()));
    }
    static Object token(Object issuer,long started,long finished,List<ProfilePermissionInitialization.Window> rows)throws Throwable{
        try{return tokenConstructor.newInstance(issuer,started,finished,rows);}
        catch(InvocationTargetException e){throw e.getCause();}
    }
    @SuppressWarnings("unchecked") static Map<String,Object> facts(Object t)throws Throwable{
        return (Map<String,Object>)call(evidence,t);
    }
    static Object newWork()throws Exception{
        Object w=blank(workClass);put(w,"publicationAt",-1L);put(w,"deadline",DEADLINE);return w;
    }
    static void consume(Object t,Object issuer,long deadline,long now)throws Throwable{
        call(consume,t,issuer,deadline,now);
    }
    static int classify(List<ProfilePermissionInitialization.Window> ws,int display,String target)throws Throwable{
        return (Integer)call(classify,null,ws,display,target);
    }

    /** Explicit test IO ports, not an Android PermissionController producer.
     * The production coordinator itself chooses every state transition. */
    static final class ReadPort implements InvocationHandler {
        final Object issuer;
        final Object snapshot;
        final List<Object> observations=new ArrayList<Object>();
        final List<String> states=new ArrayList<String>(),confirmations=new ArrayList<String>();
        final List<String> trace=new ArrayList<String>();
        final long deadline;
        long now=100;
        int oi,si,ci,observeCalls,accepted,waits,stateCalls,confirmCalls,guardCalls;
        boolean repeatMissing,phaseClosed,cancelled,cancelOnWait,phaseOnWait;
        String outcome;
        Throwable failure;
        Object forcedToken;
        ReadPort()throws Exception{this(DEADLINE);}
        ReadPort(long limit)throws Exception{
            deadline=limit;issuer=adapter(limit);
            snapshot=blank(ProfilePermissionInitialization.Snapshot.class);
        }
        ReadPort obs(Object... values){observations.addAll(Arrays.asList(values));return this;}
        ReadPort states(String... values){states.addAll(Arrays.asList(values));return this;}
        ReadPort confirms(String... values){confirmations.addAll(Arrays.asList(values));return this;}
        void guard(){
            guardCalls++;
            if(phaseClosed)throw new IllegalStateException("host phase closed after preview/input");
            if(cancelled)throw new IllegalStateException("host cancellation");
            if(now>=deadline)throw new IllegalStateException("host original deadline expired");
        }
        Object run()throws Throwable{
            Object proxy=Proxy.newProxyInstance(readClass.getClassLoader(),new Class<?>[]{readClass},this);
            return call(first,null,proxy);
        }
        public Object invoke(Object proxy,Method m,Object[] args)throws Throwable{
            String n=m.getName();trace.add(n);
            if(n.equals("requireInitialWindowRead")){guard();return null;}
            if(n.equals("observe")){
                guard();observeCalls++;now+=5;guard();
                Object v=oi<observations.size()?observations.get(oi++):(repeatMissing?"missing":"no observation");
                if("missing".equals(v)){
                    Object t=forcedToken==null?token(issuer,now-5,now,windows()):forcedToken;
                    throw (Throwable)t;
                }
                if("snapshot".equals(v))return snapshot;
                if(v instanceof Throwable)throw (Throwable)v;
                if(v==null)return null;
                throw new IllegalStateException(String.valueOf(v));
            }
            if(n.equals("acceptTargetOnlyWindow")){
                guard();consume(args[0],issuer,deadline,now);accepted++;return null;
            }
            if(n.equals("waitBriefly")){
                guard();waits++;now=Math.min(deadline,now+100);
                if(cancelOnWait)cancelled=true;
                if(phaseOnWait)phaseClosed=true;
                guard();return null;
            }
            if(n.equals("readyOrPermission")){
                guard();stateCalls++;return si<states.size()?states.get(si++):"PERMISSION_PENDING";
            }
            if(n.equals("confirmReady")){
                guard();confirmCalls++;return ci<confirmations.size()?confirmations.get(ci++):"COMPLETE";
            }
            if(n.equals("initialWindowReadOutcome")){
                outcome=(String)args[0];failure=(Throwable)args[1];return null;
            }
            throw new AssertionError("unexpected callback "+n);
        }
    }

    static void actualFailure(Path dir)throws Throwable{
        JSONObject r=new JSONObject(new String(Files.readAllBytes(dir.resolve("result.json")),StandardCharsets.UTF_8));
        JSONObject f=new JSONObject(new String(Files.readAllBytes(dir.resolve("initial-failure.json")),StandardCharsets.UTF_8));
        ok(TASK.equals(r.getString("task_id"))&&TASK.equals(f.getString("task_id")),"exact task");
        ok("failed".equals(r.getString("status"))&&r.getInt("steps")==0,"actual failed before steps");
        ok(r.getBoolean("cleanup_known"),"actual cleanup known");
        ok(ORIGINAL.equals(r.getString("summary")),"actual first message");
        ok(f.similar(r.getJSONObject("initial_failure")),"sidecar equals original embedded failure");
        ok(f.getLong("observed_elapsed_ms")==2133156817L,"actual first failure time");
        ok(f.getJSONArray("causes").getJSONObject(0).getJSONArray("stack").getString(1)
                .equals(P+"ProfilePermissionAndroidAdapter.observe(ProfilePermissionAndroidAdapter.java:118)"),"actual observe118");
        JSONObject work=r.getJSONObject("profile_permission_preparation");
        ok(work.getLong("deadline_elapsed_ms")-f.getLong("observed_elapsed_ms")==11183L,"11.183s original budget remained");
        ok(work.getBoolean("worker_drained")&&!work.getBoolean("worker_pending"),"actual worker drained");
        ok(!work.getBoolean("ordinary_ui_state_published")&&work.isNull("publication_sha256")
                &&work.getLong("publication_elapsed_ms")==-1,"no actual preview");
        ok(!work.getBoolean("owner_deny_button_requested")&&!work.getBoolean("owner_visible_choice_registered")
                &&!work.getBoolean("attempt_reserved")&&!work.getBoolean("attempt_result_written"),"no original choice/input");
        ok(!r.getJSONObject("model_session").getBoolean("process_started"),"no model process");
        try(java.util.stream.Stream<Path> stream=Files.list(dir)){
            ok(stream.count()==9,"exact nine original files");
        }
        ok(!Files.exists(dir.resolve("failed-native-census.json")),"no first AX claimed");
        ok(ProfilePermissionInitialization.MAX_SESSION_MS==12000,"original twelve-second maximum");
    }

    static void candidate()throws Throwable{
        adapterClass=Class.forName(P+"ProfilePermissionAndroidAdapter");
        tokenClass=Class.forName(P+"ProfilePermissionAndroidAdapter$TargetOnlyWindowCensus");
        readClass=Class.forName(P+"ProfilePermissionUiSession$InitialWindowRead");
        workClass=Class.forName(P+"ProfilePermissionUiSession$Work");
        first=method(Class.forName(P+"ProfilePermissionUiSession"),"firstPendingWindow",readClass);
        consume=method(tokenClass,"consume",adapterClass,long.class,long.class);
        evidence=method(tokenClass,"evidence");
        classify=method(adapterClass,"targetOnlyTask",List.class,int.class,String.class);
        tokenConstructor=tokenClass.getDeclaredConstructor(adapterClass,long.class,long.class,List.class);
        tokenConstructor.setAccessible(true);
        one("target_only_classifier_accepts_complete_same_task_windows",()->{
            ok(classify(windows(),215,TARGET)==1000046,"single target window");
            List<ProfilePermissionInitialization.Window> rows=windows();
            rows.add(w(917,215,1000046,1,-1,TARGET,false,false));
            ok(classify(rows,215,TARGET)==1000046,"same task secondary window retained");
        });
        one("target_only_classifier_rejects_missing_oversize_duplicate",()->{
            refuses(()->classify(null,215,TARGET),"complete target-only");
            refuses(()->classify(new ArrayList<ProfilePermissionInitialization.Window>(),215,TARGET),"complete target-only");
            List<ProfilePermissionInitialization.Window> many=new ArrayList<ProfilePermissionInitialization.Window>();
            for(int i=0;i<17;i++)many.add(w(i,215,1000046,1,i,TARGET,i==0,i==0));
            refuses(()->classify(many,215,TARGET),"complete target-only");
            refuses(()->classify(Arrays.asList(target(),target()),215,TARGET),"identity differs");
            refuses(()->classify(Arrays.asList((ProfilePermissionInitialization.Window)null),215,TARGET),"identity differs");
        });
        one("target_only_classifier_rejects_identity_and_physical_displays",()->{
            for(int d:new int[]{0,1,-1})refuses(()->classify(windows(),d,TARGET),"complete target-only");
            refuses(()->classify(windows(),215,null),"complete target-only");
            refuses(()->classify(windows(),215,PC),"complete target-only");
            List<ProfilePermissionInitialization.Window> bad=Arrays.asList(
                w(-1,215,1000046,1,0,TARGET,true,true),w(916,0,1000046,1,0,TARGET,true,true),
                w(916,1,1000046,1,0,TARGET,true,true),w(916,216,1000046,1,0,TARGET,true,true),
                w(916,215,1000046,2,0,TARGET,true,true),w(916,215,0,1,0,TARGET,true,true),
                w(916,215,1000046,1,0,PC,true,true),w(916,215,1000046,1,0,"foreign.app",true,true));
            for(ProfilePermissionInitialization.Window row:bad)
                refuses(()->classify(Arrays.asList(row),215,TARGET),"identity differs");
            refuses(()->classify(Arrays.asList(target(),w(917,215,1000047,1,-1,TARGET,false,false)),215,TARGET),"another task");
        });
        one("target_only_classifier_rejects_ambiguous_focus_active",()->{
            refuses(()->classify(Arrays.asList(w(916,215,1000046,1,0,TARGET,false,true)),215,TARGET),"not active");
            refuses(()->classify(Arrays.asList(w(916,215,1000046,1,0,TARGET,false,false)),215,TARGET),"ambiguous");
            refuses(()->classify(Arrays.asList(w(916,215,1000046,1,0,TARGET,true,false)),215,TARGET),"ambiguous");
            refuses(()->classify(Arrays.asList(target(),w(917,215,1000046,1,1,TARGET,true,true)),215,TARGET),"ambiguous");
            refuses(()->classify(Arrays.asList(target(),w(917,215,1000046,1,1,TARGET,true,false)),215,TARGET),"ambiguous");
        });
        one("typed_token_private_issuer_and_readonly_immutable_facts",()->{
            ok(Modifier.isPrivate(tokenConstructor.getModifiers()),"declared constructor private");
            ok(Modifier.isFinal(tokenClass.getModifiers()),"token final");
            Object a=adapter(DEADLINE);
            List<ProfilePermissionInitialization.Window> rows=windows();
            Object t=token(a,100,105,rows);rows.clear();
            Map<String,Object> f=facts(t);
            ok(((List<?>)f.get("windows")).size()==1,"facts copied");
            ok(Boolean.TRUE.equals(f.get("complete_window_census_read_twice")),"receipt describes producer contract");
            ok(Boolean.TRUE.equals(f.get("permission_window_absent")),"absence only");
            for(String key:Arrays.asList("app_readiness_proved","grants_input","serialized_evidence_is_authority"))
                ok(Boolean.FALSE.equals(f.get(key)),key+" false");
            refuses(()->f.put("grants_input",true),"");
            refuses(()->((List<Object>)f.get("windows")).clear(),"");
            Map<String,Object> row=(Map<String,Object>)((List<?>)f.get("windows")).get(0);
            refuses(()->row.put("task_id",1),"");
            ok(ORIGINAL.equals(((Throwable)t).getMessage()),"original diagnostic retained");
        });
        one("typed_token_same_adapter_deadline_once_and_expiry",()->{
            Object a=adapter(DEADLINE),other=adapter(DEADLINE);
            Object t=token(a,100,105,windows());
            refuses(()->consume(t,other,DEADLINE,105),"not this live");
            refuses(()->consume(t,a,DEADLINE+1,105),"not this live");
            refuses(()->consume(t,a,DEADLINE,104),"not this live");
            refuses(()->consume(t,a,DEADLINE,DEADLINE),"not this live");
            consume(t,a,DEADLINE,105);
            refuses(()->consume(t,a,DEADLINE,106),"not this live");
        });
        one("typed_token_closed_mutated_and_invalid_read_times",()->{
            Object a=adapter(DEADLINE),t=token(a,100,105,windows());put(a,"closed",true);
            refuses(()->consume(t,a,DEADLINE,105),"not this live");
            Object b=adapter(DEADLINE),u=token(b,100,105,windows());put(b,"deadline",DEADLINE+1);
            refuses(()->consume(u,b,DEADLINE,105),"not this live");
            Object c=adapter(DEADLINE);
            refuses(()->token(c,-1,105,windows()),"read expired");
            refuses(()->token(c,105,104,windows()),"read expired");
            refuses(()->token(c,100,DEADLINE,windows()),"read expired");
        });
        one("multiple_complete_absences_then_permission_snapshot",()->{
            ReadPort p=new ReadPort().obs("missing","missing","missing","snapshot");
            ok(p.run()==p.snapshot,"actual coordinator returns new callback snapshot");
            ok(p.observeCalls==4&&p.accepted==3&&p.waits==3&&p.stateCalls==3,"three convergence reads, no arbitrary one retry");
            ok(p.confirmCalls==0&&p.deadline==DEADLINE&&p.now<DEADLINE,"no readiness fabricated/no budget extension");
            ok("permission_window_observed".equals(p.outcome),"correct outcome");
        });
        one("complete_absence_then_authenticated_complete_without_new_ax",()->{
            ReadPort p=new ReadPort().obs("missing").states("APP_READY").confirms("COMPLETE");
            ok(p.run()==null,"only confirm COMPLETE ends preparation");
            ok(p.observeCalls==1&&p.accepted==1&&p.confirmCalls==1,"no extra permission observation");
            ok("app_readiness_confirmed".equals(p.outcome),"authenticated completion");
        });
        one("ready_confirmation_waiting_pending_then_complete",()->{
            ReadPort p=new ReadPort().obs("missing").states("APP_READY","APP_READY","APP_READY")
                .confirms("WAITING","PERMISSION_PENDING","COMPLETE");
            ok(p.run()==null,"complete after authenticated transitions");
            ok(p.observeCalls==1&&p.confirmCalls==3&&p.waits==3&&p.stateCalls==3,"same readonly loop");
        });
        one("ready_confirmation_pending_returns_to_complete_new_pc_snapshot",()->{
            ReadPort p=new ReadPort().obs("missing","snapshot").states("APP_READY","PERMISSION_PENDING")
                .confirms("PERMISSION_PENDING");
            ok(p.run()==p.snapshot,"later real callback snapshot");
            ok(p.observeCalls==2&&p.confirmCalls==1&&p.waits==2,"no repeated effect or stale snapshot");
        });
        one("initial_permission_snapshot_has_no_coordination",()->{
            ReadPort p=new ReadPort().obs("snapshot");ok(p.run()==p.snapshot,"normal snapshot");
            ok(p.accepted==0&&p.waits==0&&p.stateCalls==0&&p.confirmCalls==0,"old straight path");
        });
        one("absence_until_original_deadline_refuses",()->{
            ReadPort p=new ReadPort(500);p.repeatMissing=true;
            refuses(()->p.run(),"original deadline expired");
            ok(p.now==500&&p.deadline==500&&p.observeCalls>1,"original budget, no new timeout");
            ok(p.confirmCalls==0&&"refused".equals(p.outcome),"never ready from absence");
        });
        one("cancel_during_wait_refuses_without_second_observe",()->{
            ReadPort p=new ReadPort().obs("missing","snapshot");p.cancelOnWait=true;
            refuses(()->p.run(),"host cancellation");
            ok(p.observeCalls==1&&p.stateCalls==0&&p.confirmCalls==0,"no work after cancellation");
        });
        one("preview_phase_change_during_wait_refuses",()->{
            ReadPort p=new ReadPort().obs("missing","snapshot");p.phaseOnWait=true;
            refuses(()->p.run(),"phase closed after preview/input");
            ok(p.observeCalls==1&&p.stateCalls==0,"no post-preview reentry");
        });
        one("generic_foreign_stale_missing_root_and_unknown_failures_not_retried",()->{
            for(String message:Arrays.asList("foreign package on permission preparation display",
                    "permission final census root became stale","permission accessibility child missing; no partial tree accepted",
                    "permission interactive-window census changed during node read","target-only application root is not visible",
                    "unknown window read failure",ORIGINAL)){
                ReadPort p=new ReadPort().obs(new IllegalStateException(message),"snapshot");
                Throwable t=refuses(()->p.run(),message);
                ok(t==p.failure&&p.observeCalls==1&&p.accepted==0&&p.waits==0,"only typed census enters convergence: "+message);
            }
        });
        one("null_snapshot_and_unknown_states_refuse",()->{
            ReadPort missing=new ReadPort().obs((Object)null);
            refuses(()->missing.run(),"complete initial permission snapshot missing");
            ok(missing.accepted==0&&missing.waits==0,"no null retry");
            for(String state:Arrays.asList("UNKNOWN","COMPLETE","WAITING",null)){
                ReadPort p=new ReadPort().obs("missing").states(state);
                refuses(()->p.run(),"unrecognized initial preparation state");
                ok(p.confirmCalls==0&&p.observeCalls==1,"unknown authenticated state rejected");
            }
            for(String state:Arrays.asList("UNKNOWN","APP_READY",null)){
                ReadPort p=new ReadPort().obs("missing").states("APP_READY").confirms(state);
                refuses(()->p.run(),"unrecognized initial readiness confirmation");
                ok(p.observeCalls==1&&p.confirmCalls==1,"no false readiness");
            }
        });
        one("cross_adapter_typed_exception_refuses",()->{
            ReadPort p=new ReadPort().obs("missing");
            p.forcedToken=token(adapter(DEADLINE),100,105,windows());
            refuses(()->p.run(),"not this live");
            ok(p.accepted==0&&p.waits==0&&p.stateCalls==0,"foreign token not coordinated");
        });
        one("reused_typed_exception_refuses",()->{
            ReadPort p=new ReadPort().obs("missing","missing");
            p.forcedToken=token(p.issuer,100,105,windows());
            refuses(()->p.run(),"not this live");
            ok(p.accepted==1&&p.observeCalls==2&&p.waits==1,"one consumption");
        });
        one("error_is_preserved_not_retried",()->{
            ReadPort p=new ReadPort().obs(new LinkageError("explicit host linkage failure"));
            Throwable t=refuses(()->p.run(),"explicit host linkage failure");
            ok(t instanceof LinkageError&&p.failure==t&&p.accepted==0&&p.waits==0,"same Error retained");
        });
        for(final String name:Arrays.asList("preview","publicationSha","publicationAt","waitingForOwner",
                "ownerDenyRequested","ownerChoice","attemptReserved","attemptCompleted")){
            one("real_Work_rejects_coordination_after_"+name,()->{
                Object w=newWork();Class<?> type=field(workClass,name).getType();
                Object v=type==boolean.class?Boolean.TRUE:type==long.class?Long.valueOf(0):
                    type==String.class?"captured-publication":blank(type);
                put(w,name,v);
                refuses(()->call(method(workClass,"requireInitialWindowRead"),w),
                    "only before the first preview and input");
            });
        }
        one("real_Work_retirement_refuses_before_io",()->{
            Object w=newWork();put(w,"retired",true);
            refuses(()->call(method(workClass,"requireInitialWindowRead"),w),
                "permission preparation cancelled, retired or expired");
        });
        one("real_Work_diagnostic_keeps_first_latest_and_original_deadline",()->{
            Object w=newWork();Method outcome=method(workClass,"initialWindowReadOutcome",String.class,Throwable.class);
            call(outcome,w,"unused",null);
            ok(value(w,"initialWindowCoordination")==null,"no invented sample diagnostic");
            Object a=adapter(DEADLINE);Map<String,Object> firstFacts=facts(token(a,100,105,windows()));
            Map<String,Object> lastFacts=facts(token(a,400,405,windows()));
            put(w,"initialTargetOnlyReads",4);put(w,"firstTargetOnlyRead",firstFacts);put(w,"lastTargetOnlyRead",lastFacts);
            call(outcome,w,"refused",new IllegalStateException("original deadline expired"));
            Map<String,Object> data=(Map<String,Object>)value(w,"initialWindowCoordination");
            ok(((Number)data.get("target_only_complete_reads")).intValue()==4,"actual count retained");
            ok(data.get("first_target_only_read")==firstFacts&&data.get("last_target_only_read")==lastFacts,"first/latest not rebuilt");
            ok(((Number)data.get("original_deadline_elapsed_ms")).longValue()==DEADLINE,"original deadline retained");
            ok("refused".equals(data.get("outcome"))&&"original deadline expired".equals(data.get("failure_message")),"refusal preserved");
            for(String key:Arrays.asList("effect_replayed","absence_grants_readiness","serialized_evidence_is_authority"))
                ok(Boolean.FALSE.equals(data.get(key)),key+" false");
            refuses(()->data.put("effect_replayed",true),"");
            ok(data.size()==12,"bounded diagnostics, no growing history");
        });
    }

    public static void main(String[] args)throws Throwable{
        if(args.length!=2)throw new IllegalArgumentException("candidate|baseline exact-task-directory");
        String mode=args[0];Path fixture=Paths.get(args[1]);
        Class<?> unsafeClass=Class.forName("sun.misc.Unsafe");
        Field u=unsafeClass.getDeclaredField("theUnsafe");u.setAccessible(true);unsafe=u.get(null);
        allocate=unsafeClass.getMethod("allocateInstance",Class.class);
        one("actual_162_failure_provenance_and_no_input",()->actualFailure(fixture));
        if("baseline".equals(mode)){
            one("baseline_has_no_typed_window_coordination",()->{
                try{Class.forName(P+"ProfilePermissionAndroidAdapter$TargetOnlyWindowCensus");throw new AssertionError("typed token already exists");}
                catch(ClassNotFoundException expected){ok(true,"baseline no typed token");}
                try{Class.forName(P+"ProfilePermissionUiSession$InitialWindowRead");throw new AssertionError("coordinator already exists");}
                catch(ClassNotFoundException expected){ok(true,"baseline no coordinator");}
                Class<?> a=Class.forName(P+"ProfilePermissionAndroidAdapter");
                Throwable refusal=refuses(()->call(method(a,"need",boolean.class,String.class),null,false,ORIGINAL),ORIGINAL);
                ok(refusal instanceof IllegalStateException,"actual baseline fail-closed primitive");
            });
        }else if("candidate".equals(mode))candidate();
        else throw new IllegalArgumentException(mode);
        boolean passed=true;for(Map<String,Object> row:cases)passed&=Boolean.TRUE.equals(row.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();
        report.put("schema","hepta.permission-initial-window-host.v1");report.put("mode",mode);
        report.put("passed",passed);report.put("cases",cases.size());report.put("assertions",assertions);report.put("details",cases);
        report.put("actual_task",TASK);report.put("actual_first_AX_available",false);
        report.put("android_binder_io_executed",false);report.put("phone_operations",0);
        report.put("production_classes_shadowed",false);report.put("android_classes_shadowed",false);
        report.put("coordinator_IO_and_callback_snapshots_are_explicit_host_ports",true);
        report.put("private_token_reflection_is_test_only_not_a_production_issuer",true);
        report.put("business_or_permission_input_executed",false);
        System.out.println(new JSONObject(report).toString());
        if(!passed)throw new AssertionError("qualification failed");
    }
}
