package org.trillionnium.hepta.local;

/**
 * In-memory ownership of one explicitly scheduled task's foreground service.
 * This class never parses an instruction, creates a controller, or replays work.
 * Mutations are confined to the creating (Android main) thread; queries may be
 * called by the existing settings/recovery workers.
 */
final class TaskForegroundOwner {
    enum State { WAITING, READY, STOPPING, UNKNOWN, CLOSED }
    interface Starter { void start(Lease lease); }
    interface Cancellation { void stop(Lease lease, String reason); }
    interface ServiceHandle {
        void describe(Lease lease, State state);
        void close(Lease lease);
    }
    static final class Lease {
        final long generation;
        final String token;
        private State state = State.WAITING;
        private ServiceHandle service;
        private Runnable afterReservation;
        private boolean reservationReady, continuationDelivered, workClaimed, cancellationSent;
        private Lease(long generation, String token) { this.generation=generation; this.token=token; }
    }

    private final Thread ownerThread=Thread.currentThread();
    private final Starter starter;
    private final Cancellation cancellation;
    private Lease active;
    private long lastGeneration=-1;

    TaskForegroundOwner(Starter starter, Cancellation cancellation) {
        if(starter==null||cancellation==null)throw new IllegalArgumentException("foreground callbacks required");
        this.starter=starter;this.cancellation=cancellation;
    }
    private void mainThread() {
        if(Thread.currentThread()!=ownerThread)throw new IllegalStateException("foreground mutation requires owner thread");
    }
    synchronized Lease begin(long generation,String token) {
        mainThread();
        if(active!=null)throw new IllegalStateException("previous foreground lease remains owned");
        if(generation<=lastGeneration||token==null||!token.matches("[0-9a-f]{32}"))
            throw new IllegalArgumentException("fresh generation and random token required");
        final Lease lease=new Lease(generation,token);active=lease;lastGeneration=generation;
        try{starter.start(lease);}
        catch(RuntimeException error){
            // A late Android delivery has no in-memory authority after this retirement.
            if(active==lease){active=null;lease.state=State.CLOSED;lease.afterReservation=null;}
            throw error;
        }
        return lease;
    }
    synchronized Lease current(){return active;}
    synchronized boolean hasLease(){return active!=null;}
    synchronized boolean isCurrent(Lease lease){return lease!=null&&active==lease;}
    synchronized boolean matches(long generation,String token){
        return active!=null&&active.generation==generation&&active.token.equals(token);
    }
    synchronized boolean expectsPromotion(){return active!=null&&active.state==State.WAITING;}
    synchronized boolean ownsService(ServiceHandle service){return active!=null&&active.service==service;}
    synchronized State state(Lease lease){return isCurrent(lease)?lease.state:State.CLOSED;}

    /** A stale Start may create a Service, but cannot satisfy the new lease's readiness barrier. */
    synchronized Lease trackUnreadyService(ServiceHandle service){
        mainThread();
        if(service==null||active==null||active.state!=State.WAITING
                ||active.service!=null&&active.service!=service)return null;
        active.service=service;return active;
    }
    synchronized boolean promoted(long generation,String token,ServiceHandle service){
        mainThread();
        if(!matches(generation,token)||service==null)return false;
        Lease lease=active;
        if(lease.service!=null&&lease.service!=service)return false;
        lease.service=service;
        if(lease.state==State.WAITING)lease.state=State.READY;
        describe(lease);deliverReady(lease);return isCurrent(lease);
    }
    synchronized void reservationCommitted(Lease lease,Runnable continuation){
        mainThread();
        if(!isCurrent(lease))return;
        if(continuation==null||lease.reservationReady)throw new IllegalStateException("reservation completion must be unique");
        lease.reservationReady=true;lease.afterReservation=continuation;deliverReady(lease);
    }
    private void deliverReady(Lease lease){
        if(!isCurrent(lease)||lease.state!=State.READY||lease.service==null||!lease.reservationReady
                ||lease.continuationDelivered)return;
        lease.continuationDelivered=true;
        Runnable continuation=lease.afterReservation;lease.afterReservation=null;
        if(continuation!=null)continuation.run();
    }
    /** Called immediately before the existing controller.start, after all original gates. */
    synchronized boolean claimWork(Lease lease){
        mainThread();
        if(!isCurrent(lease)||lease.state!=State.READY||lease.service==null||!lease.reservationReady
                ||!lease.continuationDelivered||lease.workClaimed)return false;
        lease.workClaimed=true;return true;
    }
    synchronized void noteStopping(Lease lease){
        mainThread();
        if(!isCurrent(lease))return;
        if(lease.state!=State.UNKNOWN)lease.state=State.STOPPING;
        lease.afterReservation=null;describe(lease);
    }
    synchronized void requestStop(long generation,String token,String reason){
        mainThread();
        if(!matches(generation,token))return;
        Lease lease=active;noteStopping(lease);cancelOnce(lease,reason);
    }
    synchronized void promotionFailed(long generation,String token,String reason){
        mainThread();
        if(!matches(generation,token))return;
        Lease lease=active;
        if(lease.workClaimed)lease.state=State.UNKNOWN;
        else lease.state=State.STOPPING;
        lease.afterReservation=null;describe(lease);cancelOnce(lease,reason);
    }
    synchronized void promotionExpired(long generation,String token){
        mainThread();
        if(matches(generation,token)&&active.state==State.WAITING)
            requestStop(generation,token,"foreground_promotion_timeout");
    }
    synchronized void serviceDestroyed(long generation,String token,ServiceHandle service){
        mainThread();
        if(!matches(generation,token)||active.service!=service)return;
        Lease lease=active;lease.service=null;lease.state=State.UNKNOWN;lease.afterReservation=null;
        cancelOnce(lease,"foreground_service_destroyed");
    }
    private void cancelOnce(Lease lease,String reason){
        if(!isCurrent(lease)||lease.cancellationSent)return;
        lease.cancellationSent=true;cancellation.stop(lease,reason);
    }
    synchronized void cleanupUnknown(Lease lease){
        mainThread();
        if(!isCurrent(lease))return;
        lease.state=State.UNKNOWN;lease.afterReservation=null;describe(lease);
    }
    /** Stop/UNKNOWN alone cannot remove protection. All three facts must come from the session. */
    synchronized boolean finish(Lease lease,boolean workersDrained,boolean cleanupKnown,boolean journalSettled){
        mainThread();
        if(!isCurrent(lease)||!workersDrained||!journalSettled)return false;
        if(!cleanupKnown){cleanupUnknown(lease);return false;}
        ServiceHandle service=lease.service;
        active=null;lease.state=State.CLOSED;lease.afterReservation=null;lease.service=null;
        // Retire first: reentrant onDestroy and old Stop intents cannot select a successor.
        if(service!=null)service.close(lease);
        return true;
    }
    private void describe(Lease lease){
        if(lease.service!=null)lease.service.describe(lease,lease.state);
    }
}
