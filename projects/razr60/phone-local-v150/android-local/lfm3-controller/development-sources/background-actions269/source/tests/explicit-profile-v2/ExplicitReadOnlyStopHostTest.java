package org.trillionnium.hepta.local;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;

/** Calls the actual compiled Session reservation state and actual engine lease
 * cancellation. Detached owners replace only Android Context/PM/display IO;
 * no duplicated cancellation state machine or fake successful launch is used.
 */
public final class ExplicitReadOnlyStopHostTest {
    private interface Checked { void run() throws Exception; }
    private static int cases,assertions;
    private static final Class<?> RUN;
    private static final Method BEGIN,CURRENT,PUBLISH,FINISH,START_WORKER;
    private static final Object UNSAFE;
    private static final Method ALLOCATE;
    static {
        try {
            Class<?> unsafe=Class.forName("sun.misc.Unsafe");Field field=unsafe.getDeclaredField("theUnsafe");field.setAccessible(true);
            UNSAFE=field.get(null);ALLOCATE=unsafe.getMethod("allocateInstance",Class.class);
            RUN=Class.forName("org.trillionnium.hepta.local.ExplicitReadOnlySession$Run");
            BEGIN=method("beginReservation",LocalModelEngine.ExternalRunLease.class);
            CURRENT=method("requireCurrentReservation",LocalModelEngine.ExternalRunLease.class);
            PUBLISH=method("publishRun",LocalModelEngine.ExternalRunLease.class,RUN);
            FINISH=method("finishReservation",LocalModelEngine.ExternalRunLease.class,String.class);
            START_WORKER=method("startWorker",Runnable.class,String.class,LocalModelEngine.ExternalRunLease.class);
        }catch(Exception failure){throw new ExceptionInInitializerError(failure);}
    }
    private static Method method(String name,Class<?>... types)throws Exception{
        Method value=ExplicitReadOnlySession.class.getDeclaredMethod(name,types);value.setAccessible(true);return value;
    }
    private static Object call(Method method,Object receiver,Object... values)throws Exception{
        try{return method.invoke(receiver,values);}catch(InvocationTargetException failure){
            Throwable cause=failure.getCause();if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;throw failure;
        }
    }
    private static Field field(Class<?> type,String name)throws Exception{Field f=type.getDeclaredField(name);f.setAccessible(true);return f;}
    private static void yes(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    private static void rejects(Checked action)throws Exception{
        try{action.run();throw new AssertionError("expected production state refusal");}
        catch(IllegalStateException expected){assertions++;}
    }
    private static void test(Checked action)throws Exception{action.run();cases++;}
    private static final class Owner {
        final LocalModelEngine engine;
        final LocalModelEngine.RunHandle handle;
        final LocalModelEngine.ExternalRunLease lease;
        final AtomicReference<LocalModelEngine.RunHandle> local=new AtomicReference<LocalModelEngine.RunHandle>();
        Owner()throws Exception{
            engine=(LocalModelEngine)ALLOCATE.invoke(UNSAFE,LocalModelEngine.class);
            field(LocalModelEngine.class,"active").set(engine,local);
            Constructor<LocalModelEngine.RunHandle> h=LocalModelEngine.RunHandle.class.getDeclaredConstructor();h.setAccessible(true);handle=h.newInstance();
            Constructor<LocalModelEngine.ExternalRunLease> l=LocalModelEngine.ExternalRunLease.class.getDeclaredConstructor(LocalModelEngine.class,LocalModelEngine.RunHandle.class);
            l.setAccessible(true);lease=l.newInstance(engine,handle);
        }
    }
    private static Object activeRun(ExplicitReadOnlySession session,Owner owner)throws Exception{
        Object run=ALLOCATE.invoke(UNSAFE,RUN);
        field(RUN,"this$0").set(run,session);field(RUN,"reservation").set(run,owner.lease);
        field(RUN,"state").set(run,"ACTIVE");field(RUN,"expires").setLong(run,91000L);return run;
    }
    public static void main(String[] args)throws Exception{
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);s.stop();yes(!s.running(),"Stop before admission cannot create a session");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner o=new Owner();o.lease.cancel();
            rejects(()->call(BEGIN,s,o.lease));yes(!s.running(),"cancelled lease was exposed as running");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner o=new Owner();call(BEGIN,s,o.lease);
            yes(s.running(),"reservation was not published");yes(field(ExplicitReadOnlySession.class,"active").get(s)==null,"preparation already has Run");
            s.stop();yes(o.lease.isCancellationRequested(),"preparation Stop did not cancel actual lease");
            rejects(()->call(CURRENT,s,o.lease));rejects(()->call(PUBLISH,s,o.lease,activeRun(s,o)));
            yes(field(ExplicitReadOnlySession.class,"active").get(s)==null,"cancelled preparation published Run");
            yes(Boolean.TRUE.equals(call(FINISH,s,o.lease,"cancelled before launch")),"own finish failed");yes(!s.running(),"own finish kept running");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner o=new Owner();call(BEGIN,s,o.lease);
            CountDownLatch preparing=new CountDownLatch(1),continuePreparation=new CountDownLatch(1);AtomicInteger effects=new AtomicInteger();AtomicReference<Throwable> error=new AtomicReference<Throwable>();
            Thread worker=new Thread(()->{try{preparing.countDown();if(!continuePreparation.await(2,TimeUnit.SECONDS))throw new AssertionError("preparation wait");
                call(CURRENT,s,o.lease);effects.incrementAndGet();
            }catch(IllegalStateException expected){}catch(Throwable failed){error.set(failed);}});
            worker.start();yes(preparing.await(2,TimeUnit.SECONDS),"worker did not reach preparation");s.stop();continuePreparation.countDown();worker.join(2000);
            yes(!worker.isAlive()&&error.get()==null,"preparation worker did not drain");yes(effects.get()==0,"post-preparation effect gate accepted Stop");
            call(FINISH,s,o.lease,"stopped");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner o=new Owner();call(BEGIN,s,o.lease);Object run=activeRun(s,o);
            call(PUBLISH,s,o.lease,run);s.requireReadActive();s.stop();yes(o.lease.isCancellationRequested(),"active Stop missed original lease");
            rejects(s::requireReadActive);call(FINISH,s,o.lease,"closed");yes(field(ExplicitReadOnlySession.class,"active").get(s)==null,"active Run leaked after finish");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner a=new Owner(),b=new Owner();call(BEGIN,s,a.lease);
            rejects(()->call(BEGIN,s,b.lease));rejects(()->call(CURRENT,s,b.lease));rejects(()->call(PUBLISH,s,a.lease,activeRun(s,b)));
            s.stop();yes(a.lease.isCancellationRequested()&&!b.lease.isCancellationRequested(),"Stop crossed reservation identity");call(FINISH,s,a.lease,"a finished");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner a=new Owner(),b=new Owner();call(BEGIN,s,a.lease);
            yes(!Boolean.TRUE.equals(call(FINISH,s,b.lease,"foreign terminal")),"foreign finally retired owner");yes(s.running(),"foreign finally changed running");
            call(CURRENT,s,a.lease);yes(!"foreign terminal".equals(s.message()),"foreign finally changed message");call(FINISH,s,a.lease,"real terminal");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner a=new Owner(),b=new Owner();call(BEGIN,s,a.lease);call(FINISH,s,a.lease,"a done");
            call(BEGIN,s,b.lease);yes(!Boolean.TRUE.equals(call(FINISH,s,a.lease,"late a")),"late previous finally retired new reservation");
            call(CURRENT,s,b.lease);rejects(()->call(PUBLISH,s,a.lease,activeRun(s,a)));s.stop();
            yes(!a.lease.isCancellationRequested()&&b.lease.isCancellationRequested(),"new Stop did not capture only current lease");call(FINISH,s,b.lease,"b done");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner o=new Owner();call(BEGIN,s,o.lease);call(FINISH,s,o.lease,"finished");s.stop();
            yes(!o.lease.isCancellationRequested(),"Stop after finish cancelled retired lease");yes(!s.running(),"finished Stop restarted session");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner o=new Owner();call(BEGIN,s,o.lease);call(PUBLISH,s,o.lease,activeRun(s,o));
            rejects(()->call(PUBLISH,s,o.lease,activeRun(s,o)));call(FINISH,s,o.lease,"closed");});
        test(()->{ExplicitReadOnlySession s=new ExplicitReadOnlySession(null);Owner o=new Owner();call(BEGIN,s,o.lease);o.local.set(o.handle);
            try{call(START_WORKER,s,(Runnable)()->{throw new AssertionError("worker must not start");},null,o.lease);throw new AssertionError("null thread name accepted");}
            catch(NullPointerException expected){assertions++;}
            yes(o.lease.isCancellationRequested()&&!s.running(),"thread creation failure left running reservation");
            yes(o.local.get()==null,"empty capacity not released after thread creation failure");});
        System.out.println(new JSONObject().put("schema","hepta.explicit-readonly-stop.host.v1").put("passed",true)
                .put("cases",cases).put("assertions",assertions).put("actual_production_session_state",true)
                .put("actual_external_lease_cancellation",true).put("detached_android_owner",true)
                .put("android_io_executed",false).put("real_app_loop_tested",false).put("phone_operations",0));
    }
}
