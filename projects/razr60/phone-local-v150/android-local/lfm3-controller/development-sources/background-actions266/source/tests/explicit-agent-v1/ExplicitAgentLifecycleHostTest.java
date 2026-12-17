package org.trillionnium.hepta.local;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.json.JSONObject;

/** Actual Session preparation/Stop state and actual Round callback gate.
 * HOST Handler/Looper only deliver notifications; no Android/model IO runs. */
public final class ExplicitAgentLifecycleHostTest {
    static int cases,assertions;
    static String id(char c){char[] b=new char[32];Arrays.fill(b,c);return new String(b);}
    interface Work{void run()throws Exception;}
    static void yes(boolean b){assertions++;if(!b)throw new AssertionError();}
    static void reject(Work w)throws Exception{cases++;try{w.run();throw new AssertionError("retired owner admitted");}catch(IllegalStateException|IllegalArgumentException expected){assertions++;}}
    static final class Authority implements ExplicitAgentSession.Round.Authority {
        boolean cancelled,serviceChanged;ExplicitAgentSession.Round active;
        public void requireCurrent(){if(cancelled||serviceChanged)throw new IllegalStateException("declared HOST owner changed");}
        public boolean cancelled(){return cancelled;}
        public boolean owns(ExplicitAgentSession.Round value){return active==value;}
        ExplicitAgentSession.Round round(){ExplicitAgentSession.Round r=new ExplicitAgentSession.Round(this,id('a'),1000);active=r;return r;}
    }
    static Object invoke(Object owner,String name,Class<?>[] types,Object... args)throws Exception{
        Method m=owner.getClass().getDeclaredMethod(name,types);m.setAccessible(true);
        try{return m.invoke(owner,args);}catch(InvocationTargetException error){Throwable cause=error.getCause();if(cause instanceof Exception)throw(Exception)cause;throw error;}
    }
    static final class Op extends ExplicitAgentSession.Operation {
        volatile int cancelCalls;final java.util.concurrent.CountDownLatch cancelDone=new java.util.concurrent.CountDownLatch(1);Op(ExplicitAgentSession owner){super(owner);}
        public void run(){}@Override void cancelOwned(){cancelCalls++;cancelDone.countDown();}
    }
    static void begin(ExplicitAgentSession s,Op o)throws Exception{invoke(s,"begin",new Class[]{ExplicitAgentSession.Operation.class},o);}
    static void finish(ExplicitAgentSession s,Op o)throws Exception{invoke(s,"finish",new Class[]{ExplicitAgentSession.Operation.class,String.class},o,"done");}
    public static void main(String[] args)throws Exception{
        Authority a=new Authority();ExplicitAgentSession.Round first=a.round();cases++;first.success("{}",id('b'),999);first.requireAccepted();yes(first.modelRunId.equals(id('b')));
        cases++;first.success("changed",id('c'),999);yes(first.raw.equals("{}")&&first.modelRunId.equals(id('b')));
        Authority cancelled=new Authority();ExplicitAgentSession.Round c=cancelled.round();cancelled.cancelled=true;c.success("{}",id('b'),999);reject(c::requireAccepted);
        Authority deadline=new Authority();ExplicitAgentSession.Round expired=deadline.round();expired.success("{}",id('b'),1000);reject(expired::requireAccepted);
        Authority replaced=new Authority();ExplicitAgentSession.Round stale=replaced.round();replaced.round();stale.success("{}",id('b'),999);reject(stale::requireAccepted);
        Authority service=new Authority();ExplicitAgentSession.Round changed=service.round();service.serviceChanged=true;changed.success("{}",id('b'),999);reject(changed::requireAccepted);
        Authority invalid=new Authority();ExplicitAgentSession.Round bad=invalid.round();bad.success("{}","missing-native-run",999);reject(bad::requireAccepted);
        Authority late=new Authority();ExplicitAgentSession.Round retired=late.round();retired.retire();retired.success("{}",id('b'),999);reject(retired::requireAccepted);
        Authority failed=new Authority();ExplicitAgentSession.Round f=failed.round();f.failure("native failed",900);f.success("{}",id('b'),999);reject(f::requireAccepted);
        Authority big=new Authority();ExplicitAgentSession.Round huge=big.round();char[] chars=new char[17000];Arrays.fill(chars,'x');huge.success(new String(chars),id('b'),999);reject(huge::requireAccepted);
        Authority handle=new Authority();ExplicitAgentSession.Round stopped=handle.round();final int[] calls={0};stopped.handle=()->calls[0]++;stopped.cancel();cases++;yes(calls[0]==1);stopped.success("{}",id('b'),999);reject(stopped::requireAccepted);
        reject(()->new ExplicitAgentSession.Round(new Authority(),"stale",1000));
        ExplicitAgentSession session=new ExplicitAgentSession(null);Op preparing=new Op(session);begin(session,preparing);cases++;yes(session.running());preparing.requireCurrent();assertions++;
        // Stop during the exact published preparation operation, before a Run,
        // model slot, journal or display need exist.
        session.stop();if(!preparing.cancelDone.await(3,java.util.concurrent.TimeUnit.SECONDS))throw new AssertionError("actual asynchronous cancellation did not run");cases++;yes(preparing.cancelled.get()&&preparing.cancelCalls==1);reject(preparing::requireCurrent);
        finish(session,preparing);cases++;yes(!session.running());
        Op next=new Op(session);begin(session,next);finish(session,preparing);cases++;yes(session.running());next.requireCurrent();assertions++;
        reject(()->begin(session,new Op(session)));finish(session,next);cases++;yes(!session.running());
        session.stop();cases++;yes(next.cancelCalls==0&&!session.running());
        System.out.println(new JSONObject().put("schema","hepta.explicit-agent.lifecycle-host.v1").put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("actual_session_preparation_stop",true).put("actual_round_callback_gate",true).put("android_notification_carriers_replaced",true)
                .put("android_io_executed",false).put("local_model_executed",false).put("phone_operations",0));
    }
}
