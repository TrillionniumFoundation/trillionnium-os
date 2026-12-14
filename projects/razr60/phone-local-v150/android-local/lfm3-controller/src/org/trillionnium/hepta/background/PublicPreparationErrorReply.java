package org.trillionnium.hepta.background;

/** Only a failed, already authenticated prepare_state read may retain its
 * original response socket during retirement. This is not session, input or
 * cleanup authority. The caller never delays or enlarges either old deadline. */
final class PublicPreparationErrorReply {
    private final Object request,peer;
    private final long requestDeadline;
    private volatile long failureStarted,failureDeadline;
    private volatile boolean armed;

    private PublicPreparationErrorReply(Object request,Object peer,long deadline){
        this.request=request;this.peer=peer;requestDeadline=deadline;
    }
    static PublicPreparationErrorReply authenticated(boolean publicProfile,String operation,
            Object request,Object peer,long now,long deadline){
        if(!publicProfile||!"prepare_state".equals(operation)||request==null||peer==null
                ||now<0||deadline<=now)return null;
        return new PublicPreparationErrorReply(request,peer,deadline);
    }
    /** Publish the bound before beginCleanup makes the monitor observe closing.
     * Anchoring the fallback at this earlier time is conservative if cleanup
     * has not yet published cleanupAt/its phase. No close-response grace applies. */
    boolean arm(Object actualRequest,Object actualPeer,long now,long cleanupBudget,
            boolean alreadyClosing,boolean dispatched,boolean requestDispatched,boolean effectInFlight){
        if(armed||request!=actualRequest||peer!=actualPeer||alreadyClosing||dispatched
                ||requestDispatched||effectInFlight||now<0||now>=requestDeadline
                ||cleanupBudget<=0||now>Long.MAX_VALUE-cleanupBudget)return false;
        failureStarted=now;failureDeadline=Math.min(requestDeadline,now+cleanupBudget);
        armed=true;
        return true;
    }
    private long deadline(long cleanupDeadline){
        return cleanupDeadline>0?Math.min(failureDeadline,cleanupDeadline):failureDeadline;
    }
    boolean pending(Object actualPeer,long now,long cleanupDeadline){
        return armed&&peer==actualPeer&&now>=failureStarted&&now<deadline(cleanupDeadline);
    }
    boolean expired(Object actualPeer,long now,long cleanupDeadline){
        return armed&&peer==actualPeer&&now>=deadline(cleanupDeadline);
    }
    boolean armedFor(Object actualPeer){return armed&&peer==actualPeer;}
}
