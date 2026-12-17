package org.trillionnium.hepta.local;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/** Executes the complete candidate's real Stop/CAS/claim invocation and Round
 * publication methods. Only the Android action, native handle, and engine
 * delegate are explicit HOST carriers. No Android method or model is executed. */
public final class ExplicitAgentStopContentionHostTest {
    static int assertions;
    static final JSONArray cases=new JSONArray();
    interface Work {void run()throws Exception;}
    static void yes(boolean value){assertions++;if(!value)throw new AssertionError("assertion "+assertions);}
    static void test(String label,Work work)throws Exception{
        int before=assertions;work.run();cases.put(new JSONObject().put("name",label).put("passed",true).put("assertions",assertions-before));
    }
    static void rejected(Work work)throws Exception{
        try{work.run();throw new AssertionError("unexpected admission");}
        catch(IllegalArgumentException|IllegalStateException expected){assertions++;}
    }
    static void await(CountDownLatch latch)throws Exception{yes(latch.await(3,TimeUnit.SECONDS));}
    static void blocking(CountDownLatch latch){
        try{if(!latch.await(5,TimeUnit.SECONDS))throw new AssertionError("HOST barrier timed out");}
        catch(InterruptedException error){Thread.currentThread().interrupt();throw new AssertionError(error);}
    }
    static Thread thread(String name,AtomicReference<Throwable> error,Runnable work){
        Thread t=new Thread(()->{try{work.run();}catch(Throwable x){error.compareAndSet(null,x);}},name);t.setDaemon(true);t.start();return t;
    }
    static void joined(Thread t,AtomicReference<Throwable> error)throws Exception{
        t.join(3000);yes(!t.isAlive());if(error.get()!=null)throw new AssertionError(error.get());
    }
    static String attempt(){return UUID.randomUUID().toString();}
    static String hex(char c){char[] value=new char[32];java.util.Arrays.fill(value,c);return new String(value);}
    static Object invoke(Object owner,String name,Class<?>[] types,Object... values)throws Exception{
        Method method=owner.getClass().getDeclaredMethod(name,types);method.setAccessible(true);
        try{return method.invoke(owner,values);}catch(InvocationTargetException e){Throwable x=e.getCause();if(x instanceof Exception)throw(Exception)x;throw new AssertionError(x);}
    }
    static void begin(ExplicitAgentSession session,ExplicitAgentSession.Operation op)throws Exception{
        invoke(session,"begin",new Class[]{ExplicitAgentSession.Operation.class},op);
    }
    static void finish(ExplicitAgentSession session,ExplicitAgentSession.Operation op)throws Exception{
        invoke(session,"finish",new Class[]{ExplicitAgentSession.Operation.class,String.class},op,"HOST terminal");
    }
    static final class Op extends ExplicitAgentSession.Operation {
        final CountDownLatch cancelEntered=new CountDownLatch(1),allowCancel=new CountDownLatch(1),cancelReturned=new CountDownLatch(1);
        final AtomicInteger cancelCalls=new AtomicInteger();volatile Thread cancelThread;final boolean fail;
        Op(ExplicitAgentSession session,boolean blocked,boolean fail){super(session);this.fail=fail;if(!blocked)allowCancel.countDown();}
        public void run(){}
        @Override void cancelOwned(){
            cancelCalls.incrementAndGet();cancelThread=Thread.currentThread();cancelEntered.countDown();
            try{blocking(allowCancel);if(fail)throw new IllegalStateException("declared HOST native cancel failure");}
            finally{cancelReturned.countDown();}
        }
    }
    static void cancellationFinished(ExplicitAgentSession.Operation op)throws Exception{
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
        while(!op.cancelWorkerFinished&&System.nanoTime()<deadline)Thread.yield();
        yes(op.cancelWorkerFinished);
    }
    static final class Authority implements ExplicitAgentSession.Round.Authority {
        volatile boolean cancelled;volatile ExplicitAgentSession.Round current;
        public void requireCurrent(){if(cancelled)throw new IllegalStateException("HOST original owner stopped");}
        public boolean cancelled(){return cancelled;}
        public boolean owns(ExplicitAgentSession.Round r){return current==r;}
        ExplicitAgentSession.Round round(){ExplicitAgentSession.Round r=new ExplicitAgentSession.Round(this,hex('a'),2000);current=r;return r;}
    }
    static final class Delegate implements LocalInference {
        final String task;final AtomicInteger cancels=new AtomicInteger();
        Delegate(String task){this.task=task;}
        public LocalRuntimeConfig configuration(){return null;}
        public void cancelTask(){cancels.incrementAndGet();}
        public Handle generate(String prompt,String system,File image,DecisionGrammar grammar,int tokens,long timeout,Callback callback){
            throw new AssertionError("HOST does not execute inference");
        }
    }
    static Object allocate(Class<?> type)throws Exception{
        Class<?> c=Class.forName("sun.misc.Unsafe");Field field=c.getDeclaredField("theUnsafe");field.setAccessible(true);
        return c.getMethod("allocateInstance",Class.class).invoke(field.get(null),type);
    }
    static void set(Object owner,Class<?> type,String name,Object value)throws Exception{
        Field field=type.getDeclaredField(name);field.setAccessible(true);field.set(owner,value);
    }
    /** Partial carriers bypass only Context/native constructors. They execute
     * the production Run.cancelOwned -> RuntimeInferenceAdapter.cancelTask
     * chain with two different, explicitly identified task delegates. */
    static RuntimeInferenceAdapter adapter(Delegate delegate)throws Exception{
        RuntimeInferenceAdapter adapter=(RuntimeInferenceAdapter)allocate(RuntimeInferenceAdapter.class);
        Class<?> binding=Class.forName(RuntimeInferenceAdapter.class.getName()+"$Binding");
        Constructor<?> constructor=binding.getDeclaredConstructor(String.class,LocalModelEngine.RuntimeGeneration.class,LocalInference.class);
        constructor.setAccessible(true);Object value=constructor.newInstance(delegate.task,null,delegate);
        set(adapter,RuntimeInferenceAdapter.class,"binding",value);return adapter;
    }
    static ExplicitAgentSession.Run run(ExplicitAgentSession session,LocalInference adapter,ExplicitAgentSession.Round round)throws Exception{
        ExplicitAgentSession.Run run=(ExplicitAgentSession.Run)allocate(ExplicitAgentSession.Run.class);
        set(run,ExplicitAgentSession.Operation.class,"session",session);
        set(run,ExplicitAgentSession.Operation.class,"cancelled",new AtomicBoolean());
        set(run,ExplicitAgentSession.Operation.class,"dispatchGate",new ExplicitAgentSession.DispatchGate());
        set(run,ExplicitAgentSession.Operation.class,"cancelWorkerQueued",new AtomicBoolean());
        set(run,ExplicitAgentSession.Run.class,"inference",adapter);
        set(run,ExplicitAgentSession.Run.class,"round",round);
        set(run,ExplicitAgentSession.Run.class,"consumedAttempts",new HashSet<String>());return run;
    }
    public static void main(String[] args)throws Exception{
        test("Stop before action claim permanently refuses dispatch",()->{
            ExplicitAgentSession s=new ExplicitAgentSession(null);Op op=new Op(s,false,false);begin(s,op);
            s.stop();yes(op.stopped()&&op.cancelled.get()&&op.dispatchGate.stopped());
            yes(op.dispatchGate.claim(attempt())==null);rejected(op::requireCurrent);await(op.cancelReturned);cancellationFinished(op);
            yes(op.cancelCalls.get()==1&&op.cancelThread!=Thread.currentThread());finish(s,op);
        });
        test("UI Stop returns while original platform action and native cancellation both remain blocked",()->{
            ExplicitAgentSession s=new ExplicitAgentSession(null);Op op=new Op(s,true,false);begin(s,op);
            ExplicitAgentSession.DispatchClaim claim=op.dispatchGate.claim(attempt());yes(claim!=null);
            CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1),finished=new CountDownLatch(1),stopReturned=new CountDownLatch(1);
            AtomicReference<Throwable> error=new AtomicReference<>();AtomicInteger invoked=new AtomicInteger();
            Thread action=thread("HOST-original-platform-call",error,()->{try{claim.invoke(()->{invoked.incrementAndGet();entered.countDown();blocking(release);return true;});}
                catch(Exception e){throw new AssertionError(e);}finally{finished.countDown();}});
            await(entered);
            Thread ui=thread("HOST-main-looper-carrier",error,()->{s.stop();stopReturned.countDown();});
            try{
                await(stopReturned);await(op.cancelEntered);
                yes(finished.getCount()==1&&op.cancelReturned.getCount()==1);
                yes(op.cancelThread!=ui&&op.cancelThread!=action);
                yes(claim.dispatchAttempted&&claim.accepted==null);
                yes(op.dispatchGate.claim(attempt())==null);
                for(int n=0;n<8;n++)op.stop();yes(op.cancelCalls.get()==1);
            }finally{release.countDown();op.allowCancel.countDown();}
            joined(ui,error);joined(action,error);await(op.cancelReturned);cancellationFinished(op);
            yes(invoked.get()==1&&Boolean.TRUE.equals(claim.accepted));
            yes(op.dispatchGate.stopped()&&op.dispatchGate.claim(attempt())==null);finish(s,op);
        });
        test("Claim linearized before Stop retains a subsequent true platform return",()->{
            ExplicitAgentSession.DispatchGate gate=new ExplicitAgentSession.DispatchGate();ExplicitAgentSession.DispatchClaim c=gate.claim(attempt());
            gate.stop();AtomicInteger calls=new AtomicInteger();yes(c.invoke(()->{calls.incrementAndGet();return true;}));
            yes(c.dispatchAttempted&&Boolean.TRUE.equals(c.accepted)&&calls.get()==1);yes(gate.stopped()&&gate.claim(attempt())==null);
        });
        test("Claim linearized before Stop retains a false platform return",()->{
            ExplicitAgentSession.DispatchGate gate=new ExplicitAgentSession.DispatchGate();ExplicitAgentSession.DispatchClaim c=gate.claim(attempt());gate.stop();
            yes(!c.invoke(()->false));yes(c.dispatchAttempted&&Boolean.FALSE.equals(c.accepted));yes(gate.stopped());
        });
        test("Exception after platform entry remains unknown rather than no input",()->{
            ExplicitAgentSession.DispatchGate gate=new ExplicitAgentSession.DispatchGate();ExplicitAgentSession.DispatchClaim c=gate.claim(attempt());gate.stop();
            rejected(()->c.invoke(()->{throw new IllegalStateException("declared HOST Binder failure after entry");}));
            yes(c.dispatchAttempted&&c.accepted==null&&gate.stopped());yes(gate.claim(attempt())==null);
        });
        test("A consumed original claim cannot invoke Android a second time",()->{
            ExplicitAgentSession.DispatchGate gate=new ExplicitAgentSession.DispatchGate();ExplicitAgentSession.DispatchClaim c=gate.claim(attempt());AtomicInteger calls=new AtomicInteger();
            c.invoke(()->{calls.incrementAndGet();return true;});rejected(()->c.invoke(()->{calls.incrementAndGet();return true;}));yes(calls.get()==1);
        });
        test("Outstanding claim excludes another claim and completion preserves the Stop bit",()->{
            ExplicitAgentSession.DispatchGate gate=new ExplicitAgentSession.DispatchGate();ExplicitAgentSession.DispatchClaim c=gate.claim(attempt());yes(gate.claim(attempt())==null);
            gate.stop();c.invoke(()->false);gate.stop();yes(gate.claim(attempt())==null&&gate.stopped());
        });
        test("Original Run keeps one attempt consumption even before Stop",()->{
            ExplicitAgentSession s=new ExplicitAgentSession(null);ExplicitAgentSession.Run r=run(s,null,null);String id=attempt();
            ExplicitAgentSession.DispatchClaim c=r.claimAction(id);yes(c!=null&&r.actions==1);c.invoke(()->true);
            yes(r.claimAction(id)==null&&r.actions==1);ExplicitAgentSession.DispatchClaim second=r.claimAction(attempt());yes(second!=null&&r.actions==2);
            r.dispatchGate.stop();second.invoke(()->true);yes(r.claimAction(attempt())==null&&r.actions==2);
        });
        test("Invalid attempts never reserve a platform call",()->{
            ExplicitAgentSession.DispatchGate gate=new ExplicitAgentSession.DispatchGate();rejected(()->gate.claim(null));rejected(()->gate.claim("old"));
            ExplicitAgentSession.DispatchClaim valid=gate.claim(attempt());yes(valid!=null);valid.invoke(()->false);
        });
        test("Concurrent Stop and claim has no state that reopens after completion",()->{
            for(int n=0;n<32;n++){
                ExplicitAgentSession.DispatchGate gate=new ExplicitAgentSession.DispatchGate();CountDownLatch start=new CountDownLatch(1);
                AtomicReference<ExplicitAgentSession.DispatchClaim> claimed=new AtomicReference<>();AtomicReference<Throwable> error=new AtomicReference<>();
                Thread a=thread("HOST-CAS-claim",error,()->{blocking(start);claimed.set(gate.claim(attempt()));});
                Thread b=thread("HOST-CAS-Stop",error,()->{blocking(start);gate.stop();});start.countDown();joined(a,error);joined(b,error);
                ExplicitAgentSession.DispatchClaim c=claimed.get();if(c!=null)c.invoke(()->true);
                yes(gate.stopped()&&gate.claim(attempt())==null);
            }
        });
        test("A late original Run cancellation cannot cancel the next Run or Runtime adapter",()->{
            ExplicitAgentSession s=new ExplicitAgentSession(null);Authority authority=new Authority();ExplicitAgentSession.Round oldRound=authority.round();
            CountDownLatch cancelEntered=new CountDownLatch(1),releaseCancel=new CountDownLatch(1);AtomicInteger oldHandle=new AtomicInteger();
            oldRound.publishHandle(()->{oldHandle.incrementAndGet();cancelEntered.countDown();blocking(releaseCancel);});
            Delegate oldDelegate=new Delegate(hex('b')),newDelegate=new Delegate(hex('c'));
            RuntimeInferenceAdapter oldAdapter=adapter(oldDelegate),newAdapter=adapter(newDelegate);
            ExplicitAgentSession.Run old=run(s,oldAdapter,oldRound),next=run(s,newAdapter,null);begin(s,old);s.stop();
            try{
                await(cancelEntered);yes(oldDelegate.cancels.get()==0&&newDelegate.cancels.get()==0);
                finish(s,old);begin(s,next);yes(s.running()&&!next.stopped());
            }finally{releaseCancel.countDown();}
            cancellationFinished(old);yes(oldHandle.get()==1&&oldDelegate.cancels.get()==1&&newDelegate.cancels.get()==0);
            old.stop();yes(!next.stopped()&&newDelegate.cancels.get()==0);
            ExplicitAgentSession.DispatchClaim claim=next.claimAction(attempt());yes(claim!=null);claim.invoke(()->false);finish(s,next);
        });
        test("Cancellation failure is recorded without propagating to UI or reissuing it",()->{
            ExplicitAgentSession s=new ExplicitAgentSession(null);Op op=new Op(s,false,true);begin(s,op);s.stop();await(op.cancelReturned);cancellationFinished(op);
            yes(op.cancelWorkerFailed&&op.cancelCalls.get()==1&&op.stopped());op.stop();yes(op.cancelCalls.get()==1);finish(s,op);
        });
        test("Stopped operation cannot become a new current operation",()->{
            ExplicitAgentSession s=new ExplicitAgentSession(null);Op op=new Op(s,false,false);op.stop();rejected(()->begin(s,op));yes(!s.running());await(op.cancelReturned);
        });
        test("Stop while idle creates no operation",()->{ExplicitAgentSession s=new ExplicitAgentSession(null);s.stop();yes(!s.running());});
        test("A handle returned after original Round cancellation is immediately cancelled",()->{
            Authority a=new Authority();ExplicitAgentSession.Round r=a.round();r.cancel();AtomicInteger calls=new AtomicInteger();
            r.publishHandle(calls::incrementAndGet);yes(calls.get()==1&&r.done.getCount()==0);
            r.success("{}",hex('b'),1500);rejected(r::requireAccepted);
        });
        test("Handle publication observes Stop even before cancellation worker reaches the Round",()->{
            Authority a=new Authority();ExplicitAgentSession.Round r=a.round();a.cancelled=true;AtomicInteger calls=new AtomicInteger();
            r.publishHandle(calls::incrementAndGet);yes(calls.get()==1);r.success("{}",hex('b'),1500);rejected(r::requireAccepted);
        });
        test("A retired Round cancels only its late handle and never the next Round handle",()->{
            Authority a=new Authority();ExplicitAgentSession.Round old=a.round();ExplicitAgentSession.Round next=a.round();
            AtomicInteger oldCalls=new AtomicInteger(),newCalls=new AtomicInteger();next.publishHandle(newCalls::incrementAndGet);old.publishHandle(oldCalls::incrementAndGet);
            yes(oldCalls.get()==1&&newCalls.get()==0);next.success("{}",hex('b'),1500);next.requireAccepted();yes(next.modelRunId.equals(hex('b')));
        });
        test("Repeated handle publication is rejected without cancelling the replacement",()->{
            Authority a=new Authority();ExplicitAgentSession.Round r=a.round();AtomicInteger oldCalls=new AtomicInteger(),newCalls=new AtomicInteger();
            r.publishHandle(oldCalls::incrementAndGet);rejected(()->r.publishHandle(newCalls::incrementAndGet));yes(oldCalls.get()==0&&newCalls.get()==0);r.cancel();yes(oldCalls.get()==1&&newCalls.get()==0);
        });
        test("Null handle is rejected and does not hide a later actual owned handle",()->{
            Authority a=new Authority();ExplicitAgentSession.Round r=a.round();rejected(()->r.publishHandle(null));AtomicInteger calls=new AtomicInteger();r.publishHandle(calls::incrementAndGet);r.cancel();yes(calls.get()==1);
        });
        test("Handle publication racing cancellation cannot leave the original handle unrequested",()->{
            for(int n=0;n<32;n++){
                Authority a=new Authority();ExplicitAgentSession.Round r=a.round();AtomicInteger calls=new AtomicInteger();CountDownLatch start=new CountDownLatch(1);AtomicReference<Throwable> error=new AtomicReference<>();
                Thread publish=thread("HOST-late-handle",error,()->{blocking(start);r.publishHandle(calls::incrementAndGet);});
                Thread cancel=thread("HOST-original-round-cancel",error,()->{blocking(start);r.cancel();});start.countDown();joined(publish,error);joined(cancel,error);
                yes(calls.get()>=1&&r.done.getCount()==0);r.success("{}",hex('b'),1500);rejected(r::requireAccepted);
            }
        });
        JSONObject result=new JSONObject().put("schema","hepta.explicit-agent.stop-contention-host.v1").put("passed",true)
            .put("cases",cases.length()).put("assertions",assertions).put("case_results",cases)
            .put("actual_operation_stop",true).put("actual_dispatch_gate_and_invoke",true).put("actual_round_handle_publication",true)
            .put("actual_run_cancel_owned_to_runtime_adapter_cancel",true)
            .put("partial_host_carriers","Run and Runtime adapter cancel-only carriers bypass Android/native constructors; task delegates remain distinct; no production class is shadowed")
            .put("android_io_executed",false).put("native_inference_executed",false).put("actual_android_dispatch_receipt_tested",false)
            .put("source_review_required","Observation.dispatch projects actual claim dispatchAttempted and accepted into the retained result receipt")
            .put("phone_operations",0);
        System.out.println(result);
    }
}
