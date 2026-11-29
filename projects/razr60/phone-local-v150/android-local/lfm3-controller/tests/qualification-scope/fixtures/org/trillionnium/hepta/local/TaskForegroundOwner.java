package org.trillionnium.hepta.local;

/**
 * Explicit legacy qualification IO port, NOT the production foreground owner.
 * Simulates successful promotion only. These fixtures have an inline Handler,
 * no Android main loop and no actual keepalive. Therefore hasLease() is false:
 * keepalive retention/retirement and its asynchronous polling are not exercised.
 *
 * The startup ticket cannot admit work until the unchanged production Session
 * delivers its actual successful durable-reservation callback. Original pending,
 * writer-failure, authorization and controller assertions are not bypassed.
 * Real Owner/Service lifecycle cases live in tools/check_task_foreground.py.
 */
final class TaskForegroundOwner {
    interface Cancellation { void stop(Lease lease,String reason); }
    static final class Lease {
        final long generation;final String token;
        boolean committed,claimed,cancelled;
        Lease(long generation,String token){this.generation=generation;this.token=token;}
    }
    private Lease ticket;
    TaskForegroundOwner(Cancellation cancellation){
        if(cancellation==null)throw new AssertionError("explicit synthetic cancellation boundary required");
    }
    synchronized Lease begin(long generation,String token){
        if(ticket!=null)throw new IllegalStateException("previous synthetic startup ticket remains");
        ticket=new Lease(generation,token);return ticket;
    }
    // No Android Service is constructed or retained by this legacy IO fixture.
    boolean hasLease(){return false;}
    synchronized Lease current(){return ticket;}
    synchronized boolean isCurrent(Lease lease){return lease!=null&&ticket==lease;}
    synchronized void reservationCommitted(Lease lease,Runnable continuation){
        if(!isCurrent(lease)||lease.cancelled)return;
        if(lease.committed||continuation==null)throw new AssertionError("one real reservation acknowledgement required");
        lease.committed=true;continuation.run();
    }
    synchronized boolean claimWork(Lease lease){
        if(!isCurrent(lease)||!lease.committed||lease.cancelled||lease.claimed)return false;
        lease.claimed=true;ticket=null;return true;
    }
    synchronized void noteStopping(Lease lease){
        if(isCurrent(lease)){lease.cancelled=true;ticket=null;}
    }
    synchronized void cleanupUnknown(Lease lease){
        // Does not change any production Session result/journal/blocked flag.
        if(isCurrent(lease)){lease.cancelled=true;ticket=null;}
    }
    synchronized boolean finish(Lease lease,boolean drained,boolean clean,boolean journaled){
        if(!isCurrent(lease)||!drained||!clean||!journaled)return false;
        ticket=null;return true;
    }
}
