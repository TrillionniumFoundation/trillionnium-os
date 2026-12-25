package org.trillionnium.hepta.local;

import java.io.*;
import java.util.concurrent.TimeUnit;

public final class OwnedWorkerForceHost {
    static final String GENERATION="11111111111111111111111111111111";
    static final String TASK="22222222222222222222222222222222";
    static int checks,cases;
    static void require(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
    static final class Clock implements OwnedWorkerCancellation.Clock {
        long now=1000000000L;
        public long nanoTime(){return now;}
    }
    /** Matches the measured Android API shape: inherited destroyForcibly delegates SIGTERM. */
    static class TermOnlyProcess extends Process {
        final Clock clock; boolean alive=true; int terms,code; long firstTerm;
        boolean exitOnTerm,earlyWait;
        TermOnlyProcess(Clock clock){this.clock=clock;}
        public OutputStream getOutputStream(){return new ByteArrayOutputStream();}
        public InputStream getInputStream(){return new ByteArrayInputStream(new byte[0]);}
        public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        public int waitFor(){if(alive)throw new IllegalStateException("test requires bounded wait");return code;}
        public boolean waitFor(long duration,TimeUnit unit){
            if(!alive)return true;
            if(!earlyWait)clock.now+=Math.max(0,unit.toNanos(duration));
            return !alive;
        }
        public int exitValue(){if(alive)throw new IllegalThreadStateException();return code;}
        public void destroy(){terms++;if(terms==1)firstTerm=clock.now;if(exitOnTerm)finish(143);}
        void finish(int exit){alive=false;code=exit;}
    }
    static final class NativeForce implements OwnedWorkerCancellation.ForceAction {
        final TermOnlyProcess expected; final Clock clock; final long grace;
        int calls; long deadline; boolean throwFailure,reported=true,finish=true;
        NativeForce(TermOnlyProcess process,long grace){expected=process;clock=process.clock;this.grace=grace;}
        public boolean force(Process actual,String generation,String task,long end)throws Exception{
            calls++;deadline=end;
            require(actual==expected,"force receives original Process object");
            require(GENERATION.equals(generation)&&TASK.equals(task),"force owner remains exact");
            require(clock.now-expected.firstTerm>=grace,"force never precedes original grace");
            require(end==expected.firstTerm+grace+8000000000L,"original total deadline is unchanged");
            if(throwFailure)throw new IOException("pidfd denied");
            clock.now+=2000000000L;
            if(finish)expected.finish(137);
            return reported;
        }
    }
    static OwnedWorkerCancellation warm(Clock c){return OwnedWorkerCancellation.forWarmNpu(GENERATION,TASK,c);}
    static void attach(OwnedWorkerCancellation c,TermOnlyProcess p){c.attach(p,GENERATION,TASK);}
    interface Throwing {void run()throws Exception;}
    static void rejected(Throwing action,String message)throws Exception{
        boolean rejected=false;try{action.run();}catch(IllegalArgumentException expected){rejected=true;}
        require(rejected,message);
    }
    static void inheritedApiIsNotForce(){
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);
        OwnedWorkerCancellation c=new OwnedWorkerCancellation(GENERATION,TASK,clock);attach(c,p);
        OwnedWorkerCancellation.Exit result=c.awaitCancellation();
        require(!result.observed&&!result.forceSent,"inherited API cannot prove force or exit");
        require(p.terms==1,"no second SIGTERM disguised as force");
        require(c.snapshot().forceAttempts==1&&!c.snapshot().forceReturned,"one refused attempt remains visible");
        require(c.snapshot().signalError.contains("native force authority missing"),"explicit missing authority");
        cases++;
    }
    static void nativeWarmForce(){
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);OwnedWorkerCancellation c=warm(clock);
        NativeForce action=new NativeForce(p,30000000000L);
        c.bindForceAction(action,GENERATION,TASK);attach(c,p);c.cancel();
        require(c.isCancellationRequested(),"cancellation is immediate");
        OwnedWorkerCancellation.Exit result=c.awaitCancellation();
        require(result.observed&&Integer.valueOf(137).equals(result.code)&&result.forceSent,"bound force waits for real exit result");
        require(p.terms==1&&action.calls==1,"one TERM and one native force");
        require(clock.now-p.firstTerm==32000000000L,"helper cost uses existing force observation budget");
        require(c.snapshot().finishFutureMillis==44000,"warm total policy is not extended");
        c.cancel();c.awaitCancellation();
        require(p.terms==1&&action.calls==1,"duplicate Stop never repeats signals");
        cases++;
    }
    static void gracefulCloseEscalates(){
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);OwnedWorkerCancellation c=warm(clock);
        NativeForce action=new NativeForce(p,30000000000L);c.bindForceAction(action,GENERATION,TASK);attach(c,p);
        long start=clock.now;OwnedWorkerCancellation.Exit result=c.awaitGracefulClose();
        require(result.observed&&result.forceSent,"graceful close has the same true force path");
        require(p.firstTerm-start==2000000000L,"normal close allowance stays two seconds");
        require(clock.now-start==34000000000L,"normal close plus force stays in original 44 seconds");
        cases++;
    }
    static void deniedSignalStaysUnknown(){
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);OwnedWorkerCancellation c=warm(clock);
        NativeForce action=new NativeForce(p,30000000000L);action.throwFailure=true;
        c.bindForceAction(action,GENERATION,TASK);attach(c,p);
        OwnedWorkerCancellation.Exit result=c.awaitCancellation();
        require(!result.observed&&!result.forceSent,"denied pidfd does not create success");
        require(c.snapshot().signalError.contains("pidfd denied"),"native failure preserved");
        require(clock.now-p.firstTerm==38000000000L,"failed helper does not renew force deadline");
        c.awaitCancellation();require(action.calls==1&&p.terms==1,"failure is not retried by duplicate Stop");
        cases++;
    }
    static void noSignalReceiptStaysUnknown(){
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);OwnedWorkerCancellation c=warm(clock);
        NativeForce action=new NativeForce(p,30000000000L);action.reported=false;action.finish=false;
        c.bindForceAction(action,GENERATION,TASK);attach(c,p);
        OwnedWorkerCancellation.Exit result=c.awaitCancellation();
        require(!result.observed&&!result.forceSent&&action.calls==1,"false callback is not signal proof");
        require(clock.now-p.firstTerm==38000000000L,"false callback consumes original remaining time");
        cases++;
    }
    static void cooperativeExitSkipsForce(){
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);p.exitOnTerm=true;
        OwnedWorkerCancellation c=warm(clock);NativeForce action=new NativeForce(p,30000000000L);
        c.bindForceAction(action,GENERATION,TASK);attach(c,p);
        OwnedWorkerCancellation.Exit result=c.awaitCancellation();
        require(result.observed&&Integer.valueOf(143).equals(result.code)&&!result.forceSent,"cooperative exit remains independently observed");
        require(action.calls==0&&c.snapshot().forceAttempts==0,"no force after observed exit");
        cases++;
    }
    static void earlyWaitCannotShortenGrace(){
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);p.earlyWait=true;
        OwnedWorkerCancellation c=warm(clock);NativeForce action=new NativeForce(p,30000000000L);
        c.bindForceAction(action,GENERATION,TASK);attach(c,p);
        OwnedWorkerCancellation.Exit result=c.awaitCancellation();
        require(!result.observed&&action.calls==0,"early wait return grants no force authority");
        clock.now+=30000000000L;p.earlyWait=false;
        result=c.awaitCancellation();
        require(result.observed&&action.calls==1,"same original deadline can later mature");
        cases++;
    }
    static void forceBindingCannotBeReplaced()throws Exception{
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);OwnedWorkerCancellation c=warm(clock);
        NativeForce action=new NativeForce(p,30000000000L);
        rejected(()->c.bindForceAction(action,TASK,TASK),"foreign generation rejected");
        rejected(()->c.bindForceAction(action,GENERATION,GENERATION),"foreign task rejected");
        rejected(()->c.bindForceAction(null,GENERATION,TASK),"null action rejected");
        c.bindForceAction(action,GENERATION,TASK);
        rejected(()->c.bindForceAction(action,GENERATION,TASK),"duplicate bind rejected");
        attach(c,p);
        rejected(()->c.bindForceAction(new NativeForce(p,30000000000L),GENERATION,TASK),"late replacement rejected");
        require(action.calls==0&&p.terms==0,"binding checks have no process effects");
        cases++;
    }
    static void cancelBeforeAttachKeepsAuthority(){
        Clock clock=new Clock();TermOnlyProcess p=new TermOnlyProcess(clock);OwnedWorkerCancellation c=warm(clock);
        NativeForce action=new NativeForce(p,30000000000L);c.bindForceAction(action,GENERATION,TASK);
        c.cancel();require(c.isCancellationRequested()&&p.terms==0,"pre-spawn Stop is immediate without signal");
        attach(c,p);require(p.terms==1,"original process gets first TERM on attach");
        OwnedWorkerCancellation.Exit result=c.awaitCancellation();
        require(result.observed&&action.calls==1,"pre-spawn cancellation uses bound native force");
        cases++;
    }
    public static void main(String[] args)throws Exception{
        inheritedApiIsNotForce();nativeWarmForce();gracefulCloseEscalates();deniedSignalStaysUnknown();
        noSignalReceiptStaysUnknown();cooperativeExitSkipsForce();earlyWaitCannotShortenGrace();
        forceBindingCannotBeReplaced();cancelBeforeAttachKeepsAuthority();
        System.out.println("{\"passed\":true,\"cases\":"+cases+",\"checks\":"+checks+",\"phone_operations\":0,\"real_native_signals\":0}");
    }
}
