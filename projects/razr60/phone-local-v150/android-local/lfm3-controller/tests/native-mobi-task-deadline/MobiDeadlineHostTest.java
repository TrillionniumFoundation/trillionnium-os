package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Real full Adapter. Synthetic elapsed clock/queue only; no assets, child, or phone. */
public final class MobiDeadlineHostTest {
    private static final String TASK="11111111111111111111111111111111";
    private static final String OWNER="请在后台写备忘录：明天带伞。",PACKAGE="com.example.notes";
    private static Path root;
    private static int assertions;
    private static final List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();
    private interface Work {void run()throws Exception;}
    private static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    private static Object field(Object target,String name)throws Exception{
        Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);
    }
    private static Object invoke(Object target,String name)throws Exception{
        Method m=target.getClass().getDeclaredMethod(name);m.setAccessible(true);
        try{return m.invoke(target);}catch(InvocationTargetException x){
            Throwable c=x.getCause();if(c instanceof Exception)throw (Exception)c;if(c instanceof Error)throw (Error)c;
            throw new IllegalStateException(c);
        }
    }
    private static void test(String name,Work work)throws Exception{
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);int n=assertions;
        try{work.run();r.put("passed",true);}finally{SystemClock.reset();r.put("assertions",assertions-n);rows.add(r);}
    }
    private static void rejected(Work work,String expected)throws Exception{
        boolean ok=false;
        try{work.run();}catch(IllegalArgumentException|IllegalStateException x){
            String all=x.toString()+" "+String.valueOf(x.getCause());ok=all.contains(expected);
        }
        check(ok,"original rejection must contain "+expected);
    }
    private static final class Callback implements LocalInference.Callback {
        int success,failure;String error;
        @Override public void onSuccess(String raw,String id){success++;}
        @Override public void onFailure(String reason,boolean known){failure++;error=reason;}
    }
    /** Reuses the exact original fixture Environment/engine lease/queue/finisher. */
    private static final class Harness implements AutoCloseable {
        final Object environment,executor;
        final Mobi047InferenceAdapter adapter;
        Harness(String name)throws Exception{
            Class<?> c=Class.forName("org.trillionnium.hepta.local.Mobi047AdapterHostTest$Environment");
            Constructor<?> constructor=c.getDeclaredConstructor(String.class);constructor.setAccessible(true);
            environment=constructor.newInstance(name);executor=field(environment,"executor");
            adapter=(Mobi047InferenceAdapter)field(environment,"adapter");adapter.beginTask(TASK);
        }
        Object task()throws Exception{return invoke(environment,"task");}
        Object round()throws Exception{return field(task(),"current");}
        int queued()throws Exception{return (Integer)invoke(executor,"size");}
        void runOne()throws Exception{((Runnable)invoke(executor,"take")).run();}
        void finish()throws Exception{
            adapter.cancelTask();
            while(queued()!=0)runOne();
            LocalInference.TaskCleanup c=(LocalInference.TaskCleanup)invoke(environment,"finish");
            check(!c.processStarted&&!c.receiptValid,"no native launch or successful inference in host clock gate");
        }
        @Override public void close(){
            try{((AutoCloseable)environment).close();}
            catch(Exception e){throw new IllegalStateException("original fixture close failed",e);}
        }
    }
    private static LocalInference.CurrentObservation observation(final long end,final long jump,final boolean live){
        byte[] owner=OWNER.getBytes(StandardCharsets.UTF_8);
        return new LocalInference.CurrentObservation(TASK,Mobi047Contract.hash(owner),"original-ax","background-generation",PACKAGE,789,end,
            "{\"actual_host_fixture\":true}".getBytes(StandardCharsets.UTF_8),owner,new LocalInference.Currentness(){
                private boolean first=true;
                @Override public void requireCurrent(){
                    if(!live)throw new IllegalStateException("retired original task");
                    if(first&&jump>=0){first=false;SystemClock.set(jump);}
                }});
    }
    private static DecisionGrammar grammar(){return new DecisionGrammar(TASK,OWNER,"original-ax",PACKAGE);}
    private static void admit(Harness h,LocalInference.CurrentObservation o,long timeout,Callback c){
        h.adapter.generateBound("original complete host prompt","system",o,grammar(),256,timeout,c);
    }
    private static long duration(Object r)throws Exception{
        return TimeUnit.NANOSECONDS.toMillis((Long)field(r,"deadline")-(Long)field(r,"submitted"));
    }
    private static long remaining(Object r)throws Exception{return (Long)invoke(r,"remainingBeforeRun");}
    private static void noWorker(Harness h)throws Exception{
        check(field(h.task(),"process")==null,"no process created");
        check(!Boolean.TRUE.equals(field(h.task(),"reserved")),"no native generation reservation");
    }
    private static void oldReproduction()throws Exception{
        test("original_relative_resample_refusal_after_25ms",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("old25")){
                LocalInference.CurrentObservation o=observation(152000,100025,true);
                rejected(()->admit(h,o,52000,new Callback()),"request exceeds original task deadline");
                check(o.taskDeadlineElapsedMillis==152000,"original immutable task end preserved");
                check(h.queued()==0&&h.round()==null,"original race rejects before request queue");
                noWorker(h);h.finish();
            }
        });
    }
    private static void successor()throws Exception{
        test("same_25ms_elapsed_admits_smaller_original_budget",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("new25")){
                LocalInference.CurrentObservation o=observation(152000,100025,true);
                admit(h,o,52000,new Callback());
                check(h.queued()==1&&h.round()!=null,"one original request queued");
                check(duration(h.round())==51975,"25ms elapsed is subtracted, never appended");
                check((Long)field(h.task(),"taskDeadlineElapsed")==152000&&o.taskDeadlineElapsedMillis==152000,"immutable task end unchanged");
                noWorker(h);h.finish();
            }
        });
        test("smaller_caller_request_budget_is_not_increased",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("smaller")){
                admit(h,observation(500000,-1,true),5000,new Callback());
                check(duration(h.round())==5000,"original smaller requested bound wins");noWorker(h);h.finish();
            }
        });
        test("original_240second_maximum_unchanged",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("max")){
                admit(h,observation(500000,-1,true),240000,new Callback());
                check(duration(h.round())==240000,"original 240000ms cap kept");h.finish();
            }
            try(Harness h=new Harness("overmax")){
                rejected(()->admit(h,observation(500000,-1,true),240001,new Callback()),"bounded request required");
                check(h.queued()==0,"oversized request never queued");h.finish();
            }
        });
        test("minimum_1000ms_survives_but_999ms_remaining_refuses",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("min")){
                admit(h,observation(101000,-1,true),1000,new Callback());
                check(duration(h.round())==1000,"original minimum is admitted at exact boundary");h.finish();
            }
            SystemClock.set(100000);
            try(Harness h=new Harness("short")){
                rejected(()->admit(h,observation(101000,100001,true),1000,new Callback()),"original task budget exhausted before request admission");
                check(h.queued()==0&&h.round()==null,"999ms is not rounded up or retried");h.finish();
            }
        });
        test("already_expired_task_refuses_before_queue",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("expired")){
                rejected(()->admit(h,observation(101000,101000,true),1000,new Callback()),"original task budget exhausted before request admission");
                check(h.queued()==0&&h.round()==null,"expired absolute end never admitted");h.finish();
            }
        });
        test("queued_delay_expires_at_original_current_guard",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("queued")){
                Callback c=new Callback();admit(h,observation(110000,-1,true),10000,c);
                Object round=h.round();SystemClock.set(110000);h.runOne();
                check(c.success==0&&c.failure==1&&c.error.contains("original request/task deadline expired"),"actual execute stops before native work at unchanged task deadline");
                check(Boolean.TRUE.equals(field(round,"finished"))&&h.queued()==0,"one original queue item drained; no retry");
                noWorker(h);h.finish();
            }
        });
        test("actual_preRUN_method_clamps_to_absolute_remaining",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("prerun")){
                LocalInference.CurrentObservation o=observation(120000,-1,true);
                admit(h,o,20000,new Callback());Object r=h.round();SystemClock.set(119700);
                check(remaining(r)==300,"actual wire-budget method uses remaining absolute300ms");
                check(duration(r)==20000&&o.taskDeadlineElapsedMillis==120000,"request deadline and immutable task end not extended");h.finish();
            }
        });
        test("actual_preRUN_method_respects_smaller_nanotime_round",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("nano")){
                admit(h,observation(500000,-1,true),5000,new Callback());
                long n=remaining(h.round());
                check(n>0&&n<=5000,"original nano request budget wins over larger task remaining");h.finish();
            }
        });
        test("actual_preRUN_method_refuses_elapsed_task_expiry",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("wire-expired")){
                admit(h,observation(120000,-1,true),20000,new Callback());Object r=h.round();SystemClock.set(120000);
                boolean refused=false;try{remaining(r);}catch(IOException x){refused=x.getMessage().contains("request/task budget exhausted before RUN");}
                check(refused,"no positive RUN timeout after absolute expiry");noWorker(h);h.finish();
            }
        });
        test("actual_preRUN_method_refuses_real_nanotime_expiry",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("nano-expired")){
                admit(h,observation(500000,-1,true),1000,new Callback());Object r=h.round();
                Thread.sleep(1100);
                boolean refused=false;try{remaining(r);}catch(IOException x){refused=x.getMessage().contains("request/task budget exhausted before RUN");}
                check(refused,"monotonic original request expiry still refuses despite synthetic elapsed clock staying fixed");
                noWorker(h);h.finish();
            }
        });
        test("retired_owner_check_still_precedes_budget_admission",()->{
            SystemClock.set(100000);
            try(Harness h=new Harness("retired")){
                rejected(()->admit(h,observation(120000,100025,false),20000,new Callback()),"retired original task");
                check(h.queued()==0&&h.round()==null,"no budget clamp can bypass live owner");h.finish();
            }
        });
    }
    public static void main(String[] args)throws Exception{
        root=Paths.get(args[0]);Files.createDirectories(root);
        Field field=Mobi047AdapterHostTest.class.getDeclaredField("root");field.setAccessible(true);field.set(null,root);
        boolean old=args.length==3&&"old".equals(args[2]);
        try{if(old)oldReproduction();else successor();}
        finally{SystemClock.reset();LocalModelEngine.fixtureShutdownCancellation();}
        Map<String,Object> report=new LinkedHashMap<String,Object>();
        report.put("schema","hepta.mobi047.absolute-deadline-host.v1");report.put("all_pass",true);
        report.put("cases",rows);report.put("assertions",assertions);report.put("actual_original_adapter",true);
        report.put("historical_adapter_mode",old);report.put("synthetic_elapsed_clock",true);
        report.put("original_monotonic_clock",true);report.put("original_fixture_environment",true);
        report.put("actual_native_RUN_sent",false);report.put("phone_operations",0);report.put("native_model_executed",false);
        report.put("actual080_third_admission_cause_proven",false);
        Files.write(Paths.get(args[1]),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println("MobiDeadlineHostTest PASS "+rows.size()+" cases / "+assertions+" assertions; old="+old+"; no native or Phone");
    }
}
