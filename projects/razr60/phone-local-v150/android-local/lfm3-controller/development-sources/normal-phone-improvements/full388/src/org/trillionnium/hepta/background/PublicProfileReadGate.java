package org.trillionnium.hepta.background;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** Serializes current read-only profile observations. No observation is cached.
 * Waiting never updates the last successful policy time. A complete fresh owner
 * check may advance that existing time; every observed request deadline only shrinks.
 * This lock is separate from, and grants none of, the existing dispatch authority. */
final class PublicProfileReadGate {
    private static final long RECHECK_MS=10;
    private final ReentrantLock serial=new ReentrantLock(true);
    final class Permit implements AutoCloseable {
        private final Thread owner=Thread.currentThread();
        private boolean closed;
        // The earliest authenticated request bound observed while waiting.
        // Zero means that no positive request bound was observed.
        private final long requestFence;
        private Permit(long requestFence){this.requestFence=requestFence;}
        long bindRequestDeadline(long current)throws ProfileTaskPolicy.Refusal{
            ProfileTaskPolicy.need(!closed&&Thread.currentThread()==owner&&serial.isHeldByCurrentThread(),
                    "PROFILE_READ_GATE_BINDING");
            ProfileTaskPolicy.need(current>=0,"PROFILE_MONITOR_CLOCK_INVALID");
            return requestFence==0?current:current==0?requestFence:Math.min(requestFence,current);
        }
        @Override public void close(){
            if(closed||Thread.currentThread()!=owner||!serial.isHeldByCurrentThread())
                throw new IllegalStateException("PROFILE_READ_GATE_RELEASE");
            closed=true;serial.unlock();
        }
    }
    Permit enter(LongSupplier clock,LongSupplier lastSuccessful,long lease,
            LongSupplier request,BooleanSupplier retired)throws Exception{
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
            long bound=requestFence==Long.MAX_VALUE?0:requestFence;
            ProfileTaskPolicy.MonitorRead waiting=new ProfileTaskPolicy.MonitorRead(
                    now,previous,lease,bound,true);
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
                    bound=requestFence==Long.MAX_VALUE?0:requestFence;
                    ProfileTaskPolicy.MonitorRead admitted=new ProfileTaskPolicy.MonitorRead(
                            now,previous,lease,bound,true);
                    admitted.requireFresh(now,lease,bound,retired.getAsBoolean());
                    Permit permit=new Permit(bound);accepted=true;return permit;
                }finally{if(!accepted)serial.unlock();}
            }
        }
    }
}
