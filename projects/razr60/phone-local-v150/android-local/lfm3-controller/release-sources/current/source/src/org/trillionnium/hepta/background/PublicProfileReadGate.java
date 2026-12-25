package org.trillionnium.hepta.background;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** Serializes current read-only profile observations. No observation is cached.
 * Waiting never updates the last successful policy time. A complete fresh owner
 * check may advance that existing time. Request-thread deadlines only shrink;
 * continuous monitor ticks keep their independent cadence and lease bounds.
 * This lock is separate from, and grants none of, the existing dispatch authority. */
final class PublicProfileReadGate {
    private static final long RECHECK_MS=10;
    private final ReentrantLock serial=new ReentrantLock(true);
    final class Permit implements AutoCloseable {
        private final Thread owner=Thread.currentThread();
        private boolean closed;
        private Permit(){}
        @Override public void close(){
            if(closed||Thread.currentThread()!=owner||!serial.isHeldByCurrentThread())
                throw new IllegalStateException("PROFILE_READ_GATE_RELEASE");
            closed=true;serial.unlock();
        }
    }
    Permit enter(LongSupplier clock,LongSupplier lastSuccessful,long lease,
            LongSupplier request,BooleanSupplier retired)throws Exception{
        return enter(clock,lastSuccessful,lease,request,retired,false);
    }
    Permit enterContinuousGeneralMonitor(LongSupplier clock,LongSupplier lastSuccessful,long lease,
            LongSupplier request,BooleanSupplier retired)throws Exception{
        return enter(clock,lastSuccessful,lease,request,retired,true);
    }
    private Permit enter(LongSupplier clock,LongSupplier lastSuccessful,long lease,
            LongSupplier request,BooleanSupplier retired,boolean continuousMonitor)throws Exception{
        ProfileTaskPolicy.need(clock!=null&&lastSuccessful!=null&&request!=null&&retired!=null&&lease>0,
                "PROFILE_READ_GATE_BINDING");
        final long entered=clock.getAsLong();
        long requestFence=Long.MAX_VALUE;
        for(;;){
            long current=request.getAsLong();
            ProfileTaskPolicy.need(current>=0,"PROFILE_MONITOR_CLOCK_INVALID");
            if(current>0)requestFence=Math.min(requestFence,current);
            long previous=lastSuccessful.getAsLong();
            long now=clock.getAsLong();
            ProfileTaskPolicy.need(now>=entered,"PROFILE_MONITOR_CLOCK_INVALID");
            long bound=continuousMonitor?current:requestFence==Long.MAX_VALUE?0:requestFence;
            ProfileTaskPolicy.MonitorRead waiting=continuousMonitor?
                    ProfileTaskPolicy.MonitorRead.continuousGeneral(now,previous,lease,bound,true):
                    new ProfileTaskPolicy.MonitorRead(now,previous,lease,bound,true);
            waiting.requireFresh(now,lease,bound,retired.getAsBoolean());
            long left=waiting.deadline()-now;
            if(serial.tryLock(Math.min(RECHECK_MS,left),TimeUnit.MILLISECONDS)){
                boolean accepted=false;
                try{
                    current=request.getAsLong();
                    ProfileTaskPolicy.need(current>=0,"PROFILE_MONITOR_CLOCK_INVALID");
                    if(current>0)requestFence=Math.min(requestFence,current);
                    previous=lastSuccessful.getAsLong();
                    now=clock.getAsLong();
                    ProfileTaskPolicy.need(now>=entered,"PROFILE_MONITOR_CLOCK_INVALID");
                    bound=continuousMonitor?current:requestFence==Long.MAX_VALUE?0:requestFence;
                    ProfileTaskPolicy.MonitorRead admitted=continuousMonitor?
                            ProfileTaskPolicy.MonitorRead.continuousGeneral(now,previous,lease,bound,true):
                            new ProfileTaskPolicy.MonitorRead(now,previous,lease,bound,true);
                    admitted.requireFresh(now,lease,bound,retired.getAsBoolean());
                    Permit permit=new Permit();accepted=true;return permit;
                }finally{if(!accepted)serial.unlock();}
            }
        }
    }
}
