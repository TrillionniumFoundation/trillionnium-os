package org.trillionnium.hepta.local;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;

/** Actual production requireIdle scheduling entry with explicitly declared HOST
 * main-executor, service-currentness, cancellation and monotonic-clock carriers.
 * This does not instantiate Android Looper, AccessibilityService or a display.
 */
public final class ExplicitReadOnlyIdleHostTest {
    interface Checked {void run()throws Exception;}
    static int cases,assertions;
    static void yes(boolean b,String m){assertions++;if(!b)throw new AssertionError(m);}
    static void reject(String code,Checked c)throws Exception{
        try{c.run();throw new AssertionError("expected "+code);}catch(Exception error){yes(code.equals(error.getMessage()),"wrong refusal "+error);}
    }
    static void test(Checked c)throws Exception{c.run();cases++;}
    static final class Carrier implements ExplicitReadOnlyObservation.IdleCarrier,AutoCloseable {
        final Thread caller=Thread.currentThread();
        final ExecutorService main=Executors.newSingleThreadExecutor();
        final AtomicInteger idleCalls=new AtomicInteger(),submitted=new AtomicInteger();
        final AtomicReference<Runnable> held=new AtomicReference<Runnable>();
        volatile Thread mainThread;volatile boolean stopped,current=true,idle=true,hold,wrongThread,stopAtMain,replaceDuringIdle,stopDuringIdle;
        public void requireLive(){if(stopped)throw new IllegalStateException("HOST_STOPPED");if(!current)throw new IllegalStateException("HOST_SERVICE_CHANGED");}
        public long now(){return TimeUnit.NANOSECONDS.toMillis(System.nanoTime());}
        public void executeOnMain(Runnable read){
            submitted.incrementAndGet();if(hold){held.set(read);return;}if(wrongThread){read.run();return;}
            main.execute(()->{mainThread=Thread.currentThread();if(stopAtMain)stopped=true;read.run();});
        }
        public boolean mainThreadIdle(){
            if(Thread.currentThread()!=mainThread||Thread.currentThread()==caller)throw new IllegalStateException("HOST_WRONG_MAIN_THREAD");
            idleCalls.incrementAndGet();if(replaceDuringIdle)current=false;if(stopDuringIdle)stopped=true;return idle;
        }
        public void close()throws Exception{main.shutdown();if(!main.awaitTermination(2,TimeUnit.SECONDS))throw new AssertionError("HOST executor did not drain");}
    }
    public static void main(String[] args)throws Exception{
        test(()->{try(Carrier c=new Carrier()){ExplicitReadOnlyObservation.requireIdle(c,c.now()+1000);yes(c.idleCalls.get()==1,"main idle read missing");yes(c.mainThread!=c.caller,"read ran on worker");}});
        test(()->{try(Carrier c=new Carrier()){c.idle=false;reject("EXPLICIT_OBSERVATION_SERVICE_BUSY",()->ExplicitReadOnlyObservation.requireIdle(c,c.now()+1000));yes(c.idleCalls.get()==1,"busy carrier not read");}});
        test(()->{try(Carrier c=new Carrier()){c.hold=true;long deadline=c.now()+25;reject("EXPLICIT_OBSERVATION_MAIN_READ_TIMEOUT",()->ExplicitReadOnlyObservation.requireIdle(c,deadline));
            yes(c.held.get()!=null&&c.idleCalls.get()==0,"timeout read was accepted");c.held.get().run();yes(c.idleCalls.get()==0,"late callback performed idle read");}});
        test(()->{try(Carrier c=new Carrier()){c.stopAtMain=true;reject("HOST_STOPPED",()->ExplicitReadOnlyObservation.requireIdle(c,c.now()+1000));yes(c.idleCalls.get()==0,"stopped session reached idle API");}});
        test(()->{try(Carrier c=new Carrier()){c.replaceDuringIdle=true;reject("HOST_SERVICE_CHANGED",()->ExplicitReadOnlyObservation.requireIdle(c,c.now()+1000));yes(c.idleCalls.get()==1,"replacement scenario not exercised");}});
        test(()->{try(Carrier c=new Carrier()){c.stopDuringIdle=true;reject("HOST_STOPPED",()->ExplicitReadOnlyObservation.requireIdle(c,c.now()+1000));yes(c.idleCalls.get()==1,"stop after idle check not exercised");}});
        test(()->{try(Carrier c=new Carrier()){c.wrongThread=true;reject("HOST_WRONG_MAIN_THREAD",()->ExplicitReadOnlyObservation.requireIdle(c,c.now()+1000));yes(c.idleCalls.get()==0,"wrong thread accepted");}});
        test(()->{try(Carrier c=new Carrier()){long expired=c.now()-1;reject("EXPLICIT_OBSERVATION_DEADLINE",()->ExplicitReadOnlyObservation.requireIdle(c,expired));yes(c.submitted.get()==0,"expired request replenished deadline");}});
        System.out.println(new JSONObject().put("schema","hepta.explicit-readonly-main-read.host.v1").put("passed",true)
                .put("cases",cases).put("assertions",assertions).put("actual_production_scheduling_entry",true)
                .put("android_carriers_replaced",true).put("android_io_executed",false).put("phone_operations",0));
    }
}
