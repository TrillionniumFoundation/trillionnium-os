package org.trillionnium.hepta.background;

import java.util.Arrays;

/** A finite budget chosen before the first General profile launch is sent.
 * It changes no request bytes after dispatch and grants no effect, observation,
 * replay, history or cleanup authority. All existing fresh checks still run. */
public final class GeneralAppLaunchBudget {
    public static final long MAX_START_MS=20000;
    private GeneralAppLaunchBudget() {}

    /** Live app-side choice. A saved deadline or an equal decoded scope cannot
     * construct or reclaim this original resource/thread-bound plan. */
    public static final class Plan {
        private final Object owner;
        private final GeneralAppTarget target;
        private final PublicOwnGroupPolicy.Scope scope;
        private final Thread thread;
        private final long started;
        public final long deadline;
        private boolean claimed;
        private Plan(Object owner,GeneralAppTarget target,PublicOwnGroupPolicy.Scope scope,long now){
            if(owner==null||target==null||scope==null||target.installation.profile.userId!=10
                    ||!GeneralAppBudget.allowedTtl(scope.expiresElapsedMs-scope.createdElapsedMs)
                    ||now<scope.createdElapsedMs||now>=scope.expiresElapsedMs||now>Long.MAX_VALUE-MAX_START_MS)
                throw new IllegalArgumentException("GENERAL_LAUNCH_BUDGET_BINDING");
            scope.requireConfig(scope.appUid,scope.generation,scope.expiresElapsedMs,target.installation);
            this.owner=owner;this.target=target;this.scope=scope;thread=Thread.currentThread();started=now;
            deadline=Math.min(scope.expiresElapsedMs,now+MAX_START_MS);
        }
        public synchronized void claim(Object owner,GeneralAppTarget target,PublicOwnGroupPolicy.Scope scope,
                BrokerProtocol.Request request,boolean closingCall,long now){
            if(claimed||Thread.currentThread()!=thread||this.owner!=owner||this.target!=target||this.scope!=scope
                    ||closingCall||request==null||now<started||now>=deadline||request.deadline!=deadline
                    ||!"launch".equals(request.operation)||request.version!=target.protocolVersion()
                    ||!scope.generation.equals(request.generation)||!scope.sha256.equals(request.displayScopeSha256)
                    ||!target.installation.sha256.equals(request.profileTargetSha256)
                    ||!target.installation.packageName.equals(request.packageName)
                    ||request.windowId!=-1||request.observedTaskId!=-1
                    ||request.generalBack!=null||request.generalPermission!=null||request.generalVisual!=null)
                throw new IllegalStateException("GENERAL_LAUNCH_BUDGET_REUSED_OR_CHANGED");
            claimed=true;
        }
    }
    public static Plan choose(Object owner,GeneralAppTarget target,PublicOwnGroupPolicy.Scope scope,long now){
        return new Plan(owner,target,scope,now);
    }

    /** One broker lifetime, initialized from its parsed original configuration.
     * A larger ceiling is claimed only at acceptance of the first authenticated
     * launch, before dispatch. Later guards recognize that same in-process
     * Request object and its unchanged wire. The slot is never reset/replaced. */
    static final class BrokerState {
        private final BrokerProtocol.Config config;
        private final long expires;
        private BrokerProtocol.Request first;
        private byte[] originalWire;
        private long acceptedAt,originalDeadline;
        BrokerState(BrokerProtocol.Config config,long expires){
            if(config==null||expires<=0||expires>config.expiresElapsedMs)
                throw new IllegalArgumentException("GENERAL_LAUNCH_BROKER_BINDING");
            this.config=config;this.expires=expires;
        }
        synchronized void accept(BrokerProtocol.Request request,int actualPeerUid,long now,
                boolean launchAlreadyAttempted,boolean ownedTaskPresent)throws BrokerProtocol.Refusal{
            if(request==null)throw new BrokerProtocol.Refusal("GENERAL_LAUNCH_REQUEST_REQUIRED");
            // Actual peer UID comes from the accepted socket, not a wire field.
            request.authenticate(config,actualPeerUid);
            boolean eligible=config.generalAppLease&&config.profileTarget!=null&&config.publicOwnGroupScope!=null
                    &&"launch".equals(request.operation);
            if(eligible&&first==null&&!launchAlreadyAttempted&&!ownedTaskPresent){
                checkFirstDeadline(request,now);
                originalWire=request.bytes.clone();acceptedAt=now;originalDeadline=request.deadline;first=request;
            }
            check(request,now,expires);
        }
        synchronized void check(BrokerProtocol.Request request,long now,long actualExpires)throws BrokerProtocol.Refusal{
            if(actualExpires!=expires)throw new BrokerProtocol.Refusal("GENERAL_LAUNCH_LEASE_CHANGED");
            if(first!=null&&request==first){
                if(now<acceptedAt||request.deadline!=originalDeadline||!Arrays.equals(originalWire,request.bytes))
                    throw new BrokerProtocol.Refusal("GENERAL_LAUNCH_REQUEST_CHANGED");
                checkFirstDeadline(request,now);
            }else request.checkDeadline(now,expires);
        }
        private void checkFirstDeadline(BrokerProtocol.Request request,long now)throws BrokerProtocol.Refusal{
            if(now<0||now<config.publicOwnGroupScope.createdElapsedMs)
                throw new BrokerProtocol.Refusal("GENERAL_LAUNCH_CLOCK_INVALID");
            if(now>=expires)throw new BrokerProtocol.Refusal("SESSION_EXPIRED");
            if(now>=request.deadline)throw new BrokerProtocol.Refusal("REQUEST_EXPIRED");
            if(request.deadline>expires)throw new BrokerProtocol.Refusal("GENERAL_LAUNCH_DEADLINE_OUTSIDE_LEASE");
            if(request.deadline-now>MAX_START_MS)throw new BrokerProtocol.Refusal("REQUEST_DEADLINE_TOO_LONG");
        }
    }
}
