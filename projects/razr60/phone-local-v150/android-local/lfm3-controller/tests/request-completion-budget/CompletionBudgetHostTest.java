package org.trillionnium.hepta.local;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

/** Real cancellation code with deterministic Process/clock boundaries; no SDK or phone. */
public final class CompletionBudgetHostTest {
    private static final String G="11111111111111111111111111111111",T="22222222222222222222222222222222";
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static final class Clock implements OwnedWorkerCancellation.Clock {
        long now;
        public long nanoTime(){return now;}
    }
    private static final class Child extends Process {
        final Clock clock;final long termDelay,forceDelay;
        long exitAt=Long.MAX_VALUE;boolean alive=true;int terms,forces;
        Child(Clock clock,long termDelay,long forceDelay){this.clock=clock;this.termDelay=termDelay;this.forceDelay=forceDelay;}
        public InputStream getInputStream(){return new ByteArrayInputStream(new byte[0]);}
        public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        public OutputStream getOutputStream(){return new ByteArrayOutputStream();}
        public int waitFor(){throw new AssertionError("unbounded wait");}
        public boolean waitFor(long amount,TimeUnit unit){
            check(amount>=0,"wait is nonnegative");
            if(!alive)return true;
            long until=clock.now+unit.toNanos(amount);
            if(exitAt<=until){clock.now=Math.max(clock.now,exitAt);alive=false;return true;}
            clock.now=until;return false;
        }
        public int exitValue(){if(alive)throw new IllegalThreadStateException();return forces>0?137:143;}
        public boolean isAlive(){return alive;}
        public void destroy(){terms++;if(termDelay>=0)exitAt=clock.now+TimeUnit.MILLISECONDS.toNanos(termDelay);}
        public Process destroyForcibly(){forces++;if(forceDelay>=0)exitAt=clock.now+TimeUnit.MILLISECONDS.toNanos(forceDelay);return this;}
    }
    private static void drain(boolean npu,long termDelay,long forceDelay,boolean known,long elapsed){
        Clock clock=new Clock();Child child=new Child(clock,termDelay,forceDelay);
        OwnedWorkerCancellation owner=npu?OwnedWorkerCancellation.forWarmNpu(G,T,clock):
                new OwnedWorkerCancellation(G,T,clock);
        owner.attach(child,G,T);
        OwnedWorkerCancellation.Exit exit=owner.awaitCancellation();
        long actual=TimeUnit.NANOSECONDS.toMillis(clock.now);
        check(actual==elapsed,"deterministic actual worker drain elapsed");
        check(exit.observed==known,"missing actual exit is never manufactured");
        check(child.terms==1&&child.forces==(termDelay>=0?0:1),"one TERM and at most one FORCE");
        long grace=OwnedWorkerCancellation.requestCompletionGraceMillis(npu);
        check(actual+OwnedWorkerCancellation.REQUEST_DEADLINE_PADDING_MILLIS<=grace,
                "controller survives native watchdog padding and actual worker drain");
        check(grace==owner.finishFutureMillis()+OwnedWorkerCancellation.REQUEST_DEADLINE_PADDING_MILLIS,
                "callback includes existing owned cleanup/publication envelope");
        if(npu)check(actual+OwnedWorkerCancellation.REQUEST_DEADLINE_PADDING_MILLIS>17000,
                "reproducer exceeds prior controller 17s grace");
        System.out.println("drain npu="+npu+" elapsed_ms="+actual+" observed="+exit.observed+" callback_grace_ms="+grace);
    }
    private static void general(long grace,boolean allowed)throws Exception{
        Admission.cancelled=0;
        try{Admission.general(grace);check(allowed,"invalid general budget admitted");}
        catch(Admission.CleanupUnknown expected){check(!allowed,"supported general budget refused");}
        check(Admission.cancelled==(allowed?0:1),"invalid general budget cancels its captured handle");
    }
    private static void calendar(long grace,boolean allowed)throws Exception{
        Admission.cancelled=0;
        try{Admission.calendar(grace);check(allowed,"invalid calendar budget admitted");}
        catch(Admission.CleanupUnknown expected){check(!allowed,"supported calendar budget refused");}
        check(Admission.cancelled==(allowed?0:1),"calendar visual cap remains bounded");
    }
    public static void main(String[] args)throws Exception{
        drain(true,29500,-1,true,29500);
        drain(true,-1,7900,true,37900);
        drain(true,-1,-1,false,38000);
        drain(false,-1,7900,true,15900);
        check(OwnedWorkerCancellation.requestCompletionGraceMillis(true)==46000,"NPU envelope exact");
        check(OwnedWorkerCancellation.requestCompletionGraceMillis(false)==24000,"GPU envelope exact");
        for(long grace:new long[]{17000,24000,46000})general(grace,true);
        for(long grace:new long[]{0,16999,46001,Long.MAX_VALUE})general(grace,false);
        calendar(24000,true);calendar(46000,false);
        System.out.println("CompletionBudget PASS assertions="+checks+" phone_tested=false sdk_executed=false");
    }
}
