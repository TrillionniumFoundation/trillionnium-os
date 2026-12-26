package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** A permission-initialization observation of the actual Start-button owner.
 * A serialized locator is never task/input authority. The broker must bind it
 * to its authenticated socket peer and retain a real, freshly read task token. */
public final class PublicPermissionControllerUi {
    public static final String COMPONENT="org.trillionnium.hepta.local/org.trillionnium.hepta.local.MainActivity";
    public static final String BACKGROUND_COMPONENT="org.trillionnium.hepta.local/org.trillionnium.hepta.local.BackgroundControlActivity";
    public static final String BACKGROUND_AFFINITY="org.trillionnium.hepta.local.background_control";
    public static final int BACKGROUND_FLAGS=0x18800000;
    private static final String LOCATOR="hepta.main-activity-start-locator.v1";
    private static final String BACKGROUND_LOCATOR="hepta.background-control-start-locator.v1";
    private static final String MAIN_VD_LOCATOR="hepta.ordinary-main-vd-start-locator.v1";
    private static final long MAX_START_AGE_MS=15000;
    private PublicPermissionControllerUi(){}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}

    public static final class Locator {
        public static final int MAX_WIRE_CHARS=1700;
        public final int uid,pid,task,display;
        public final long captured;
        public final String ownerSha256,component,displayUniqueId,displayName,controlGeneration;
        public final boolean background,ordinaryMainVirtual;
        private Locator(int uid,int pid,int task,int display,long captured,String owner){
            this(uid,pid,task,display,captured,owner,null,null,null);
        }
        private Locator(int uid,int pid,int task,int display,long captured,String owner,
                String unique,String name,String generation){
            this(uid,pid,task,display,captured,owner,unique,name,generation,false);
        }
        private Locator(int uid,int pid,int task,int display,long captured,String owner,
                String unique,String name,String generation,boolean ordinaryMainVirtual){
            this.ordinaryMainVirtual=ordinaryMainVirtual;
            background=!ordinaryMainVirtual&&(unique!=null||name!=null||generation!=null);
            boolean virtual=background||ordinaryMainVirtual;
            need(uid>=10000&&uid<90000&&pid>0&&task>0&&(virtual?display>1:(display==0||display==1))
                    &&captured>=0&&ProfileIdentity.hash(owner),"CONTROLLER_UI_LOCATOR_INVALID");
            if(virtual)need(label(unique)&&unique.startsWith("virtual:")&&label(name)
                    &&ProfileIdentity.uuid(generation),"CONTROLLER_UI_BACKGROUND_LOCATOR_INVALID");
            this.uid=uid;this.pid=pid;this.task=task;this.display=display;this.captured=captured;ownerSha256=owner;
            component=background?BACKGROUND_COMPONENT:COMPONENT;displayUniqueId=unique;displayName=name;controlGeneration=generation;
        }
        public String wire(){
            String prefix=ordinaryMainVirtual?MAIN_VD_LOCATOR+"|ordinary_main_vd_user_button":
                    background?BACKGROUND_LOCATOR+"|background_control_user_button":LOCATOR+"|main_activity_user_button";
            return prefix+"|"+uid+"|"+pid+"|"+task+"|"+display+"|"+captured+"|"+ownerSha256
                    +((background||ordinaryMainVirtual)?"|"+controlGeneration+"|"+encode(displayUniqueId)+"|"+encode(displayName):"");
        }
        public static Locator fromWire(String wire){
            need(wire!=null&&wire.length()<=MAX_WIRE_CHARS,"CONTROLLER_UI_LOCATOR_INVALID");
            String[] p=wire.split("\\|",-1);
            boolean main=p.length==8&&LOCATOR.equals(p[0])&&"main_activity_user_button".equals(p[1]);
            boolean background=p.length==11&&BACKGROUND_LOCATOR.equals(p[0])&&"background_control_user_button".equals(p[1]);
            boolean mainVd=p.length==11&&MAIN_VD_LOCATOR.equals(p[0])&&"ordinary_main_vd_user_button".equals(p[1]);
            need(main||background||mainVd,"CONTROLLER_UI_LOCATOR_SOURCE");
            for(int i=2;i<=6;i++)need(p[i].matches("0|[1-9][0-9]*"),"CONTROLLER_UI_LOCATOR_INTEGER");
            try{
                Locator out=main?new Locator(Integer.parseInt(p[2]),Integer.parseInt(p[3]),Integer.parseInt(p[4]),Integer.parseInt(p[5]),Long.parseLong(p[6]),p[7]):
                        new Locator(Integer.parseInt(p[2]),Integer.parseInt(p[3]),Integer.parseInt(p[4]),Integer.parseInt(p[5]),Long.parseLong(p[6]),p[7],decode(p[9]),decode(p[10]),p[8],mainVd);
                need(out.wire().equals(wire),"CONTROLLER_UI_LOCATOR_NONCANONICAL");return out;
            }catch(NumberFormatException bad){throw new IllegalArgumentException("CONTROLLER_UI_LOCATOR_INTEGER",bad);}
        }
    }
    /** Called only after the app has checked its real focused MainActivity on
     * the main thread. The broker still treats this result solely as a hint. */
    public static Locator fromMainActivityButton(int uid,int pid,int task,int display,long captured,String ownerSha256){
        return new Locator(uid,pid,task,display,captured,ownerSha256);
    }
    /** The final BackgroundControlActivity supplies its current entry identity.
     * Serialized values remain hints; the broker independently reads the real
     * task token, component, manifest mode and virtual display identity. */
    public static Locator fromBackgroundControlButton(int uid,int pid,int task,int display,long captured,String ownerSha256,
            String unique,String name,String generation){
        return new Locator(uid,pid,task,display,captured,ownerSha256,unique,name,generation);
    }
    /** Distinct MainActivity-on-VD role. This does not reinterpret either old wire role. */
    public static Locator fromOrdinaryMainVirtualButton(int uid,int pid,int task,int display,long captured,String ownerSha256,
            String unique,String name,String generation){
        return new Locator(uid,pid,task,display,captured,ownerSha256,unique,name,generation,true);
    }
    private static boolean label(String value){
        if(value==null||value.isEmpty()||value.length()>256)return false;
        for(int i=0;i<value.length();i++)if(value.charAt(i)<32||value.charAt(i)==127)return false;
        return value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=512;
    }
    private static String encode(String value){return java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    private static String decode(String value){
        try{return java.nio.charset.StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(java.util.Base64.getUrlDecoder().decode(value))).toString();}
        catch(Exception invalid){throw new IllegalArgumentException("CONTROLLER_UI_LOCATOR_ENCODING",invalid);}
    }

    /** Actual framework observations only; no wire deserializer or effect. */
    public static final class BackgroundState {
        final int display,type,flags,launchMode,intentFlags;
        final String unique,name,affinity;
        final boolean valid;
        public BackgroundState(int display,int type,int flags,String unique,String name,boolean valid,
                int launchMode,String affinity,int intentFlags){
            this.display=display;this.type=type;this.flags=flags;this.unique=unique;this.name=name;this.valid=valid;
            this.launchMode=launchMode;this.affinity=affinity;this.intentFlags=intentFlags;
        }
        void require(Locator locator){
            need((locator.background||locator.ordinaryMainVirtual)&&display==locator.display&&display>1&&type==5&&flags==7040&&valid
                    &&locator.displayUniqueId.equals(unique)&&locator.displayName.equals(name)
                    // Android TaskInfo may expose the UID-qualified runtime affinity.
                    // Only the bound App UID or the exact manifest spelling is admitted.
                    &&((locator.background&&launchMode==0&&(BACKGROUND_AFFINITY.equals(affinity)
                        ||(locator.uid+":"+BACKGROUND_AFFINITY).equals(affinity)))
                        ||(locator.ordinaryMainVirtual&&launchMode==2&&("org.trillionnium.hepta.local".equals(affinity)
                            ||(locator.uid+":org.trillionnium.hepta.local").equals(affinity))))
                    &&intentFlags==BACKGROUND_FLAGS,
                    "CONTROLLER_UI_BACKGROUND_IDENTITY_CHANGED");
        }
    }

    /** Broker copies these values from its already authenticated live scope. */
    public static final class Session {
        final String sha256,generation,ownerSha256;
        final int appUid,targetUserId;
        final long createdElapsedMs,expiresElapsedMs;
        public Session(String scopeSha,String generation,String owner,int uid,int targetUser,long created,long expires){
            need(ProfileIdentity.hash(scopeSha)&&ProfileIdentity.uuid(generation)&&ProfileIdentity.hash(owner)
                    &&uid>=10000&&uid<90000&&targetUser==10&&created>=0&&expires>created,"CONTROLLER_UI_SESSION_INVALID");
            sha256=scopeSha;this.generation=generation;ownerSha256=owner;appUid=uid;targetUserId=targetUser;
            createdElapsedMs=created;expiresElapsedMs=expires;
        }
    }
    /** Complete fields actually read from TaskInfo. There is deliberately no
     * deserializer: the token must stay a real broker-held Binder object. */
    public static final class Task {
        final int id,display,user,parent,uid,topUid,activities;
        final Object token;
        final String intentComponent,base,top,real,orig;
        final boolean running,visible;
        final BackgroundState backgroundState;
        public Task(int id,int display,int user,int parent,int uid,int topUid,int activities,Object token,
                String intentComponent,String base,String top,String real,String orig,boolean running,boolean visible){
            this(id,display,user,parent,uid,topUid,activities,token,intentComponent,base,top,real,orig,running,visible,null);
        }
        public Task(int id,int display,int user,int parent,int uid,int topUid,int activities,Object token,
                String intentComponent,String base,String top,String real,String orig,boolean running,boolean visible,
                BackgroundState backgroundState){
            this.id=id;this.display=display;this.user=user;this.parent=parent;this.uid=uid;this.topUid=topUid;this.activities=activities;
            this.token=token;this.intentComponent=intentComponent;this.base=base;this.top=top;this.real=real;this.orig=orig;
            this.running=running;this.visible=visible;this.backgroundState=backgroundState;
        }
    }


    /** Target-free copy of one already admitted App Run. The values are hints,
     * not authority; bindBeforeTarget additionally requires a root process, the
     * authenticated original socket peer and complete live TaskInfo.
     *
     * The 90 seconds are the EXISTING GeneralAppSession.Run preparation pair:
     * preparationCreated / preparationDeadline. PreparationRecord.begin already
     * requires deadline == created + 90000. This constructor neither samples a
     * clock nor starts, adds to or renews that preparation window. */
    public static final class PreselectionContext {
        public static final long RUN_PREPARATION_MS=90000;
        public final String taskId,generation,ownerSha256,authorizationSha256,ownerGoalSha256;
        public final String attemptId,attemptRequestSha256;
        public final int appUid,appPid,bootCount;
        public final long preparationCreated,preparationDeadline;
        public final GeneralAppBudget budget;
        public PreselectionContext(String task,String generation,String owner,String authorization,String goal,
                String attempt,String attemptRequest,int uid,int pid,int boot,long created,long deadline,GeneralAppBudget budget){
            need(task!=null&&task.matches("[0-9a-f]{32}")&&ProfileIdentity.uuid(generation)
                    &&ProfileIdentity.hash(owner)&&ProfileIdentity.hash(authorization)&&ProfileIdentity.hash(goal)
                    &&attempt!=null&&attempt.matches("[0-9a-f]{32}")&&ProfileIdentity.hash(attemptRequest)
                    &&uid>=10000&&uid<90000&&pid>0&&boot>=0
                    &&created>=0&&created<=Long.MAX_VALUE-RUN_PREPARATION_MS
                    &&deadline==created+RUN_PREPARATION_MS
                    &&(budget==GeneralAppBudget.STANDARD||budget==GeneralAppBudget.EXTENDED),
                    "CONTROLLER_PRESELECTION_CONTEXT_INVALID");
            taskId=task;this.generation=generation;ownerSha256=owner;authorizationSha256=authorization;ownerGoalSha256=goal;
            attemptId=attempt;attemptRequestSha256=attemptRequest;appUid=uid;appPid=pid;bootCount=boot;
            preparationCreated=created;preparationDeadline=deadline;this.budget=budget;
        }
    }

    /** Root-held state while the routing model has not chosen an installation.
     * No wire constructor, Display, launch, input or cleanup API is available.
     * Only the actual original Task Binder is retained. A failed/retired object
     * never admits another target, even if later caller values become valid. */
    public static final class TargetUnbound {
        private final PreselectionContext context;
        private final Locator locator;
        private final Task original;
        private final long visibleBoundAt;
        private long observed,targetCommittedAt=-1;
        private BrokerProtocol.Config targetConfig;
        private RuntimeIdentity runtimeIdentity;
        private boolean refused,retired,targetAttempted,handoffAttempted;
        private String terminalReason;
        private int finalOwnedDisplay=-1;
        private TargetUnbound(PreselectionContext context,Locator locator,int rootUid,
                int peerUid,int peerPid,Task actual,long now){
            need(rootUid==0&&context!=null&&locator!=null&&context.appUid==peerUid&&context.appPid==peerPid
                    &&locator.uid==peerUid&&locator.pid==peerPid&&context.ownerSha256.equals(locator.ownerSha256),
                    "CONTROLLER_PRESELECTION_CALLER_BINDING");
            need(locator.captured<=context.preparationCreated&&now>=context.preparationCreated
                    &&now>=locator.captured&&now-locator.captured<=MAX_START_AGE_MS
                    &&now<context.preparationDeadline,"CONTROLLER_UI_START_EXPIRED");
            this.context=context;this.locator=locator;
            requireActual(actual,null,true);
            original=actual;visibleBoundAt=now;observed=now;
        }
        private void requireActual(Task actual,Task original,boolean requireVisible){
            need(actual!=null&&actual.id==locator.task&&actual.display==locator.display
                    &&actual.user==0&&actual.uid==locator.uid&&actual.topUid==locator.uid
                    &&actual.token!=null&&actual.running&&(!requireVisible||actual.visible)&&actual.activities==1
                    &&locator.component.equals(actual.intentComponent)&&locator.component.equals(actual.base)
                    &&locator.component.equals(actual.top)&&locator.component.equals(actual.real)
                    &&(actual.orig==null||locator.component.equals(actual.orig)),
                    "CONTROLLER_UI_ACTUAL_TASK_INVALID");
            if(locator.background||locator.ordinaryMainVirtual){
                need(actual.parent<0&&actual.backgroundState!=null,"CONTROLLER_UI_BACKGROUND_STATE_MISSING");
                actual.backgroundState.require(locator);
            }
            if(original!=null)need(actual.parent==original.parent&&Objects.equals(actual.token,original.token),
                    "CONTROLLER_UI_TOKEN_OR_PARENT_CHANGED");
        }
        private void current(long now){
            need(!refused&&!retired&&now>=observed,
                    "CONTROLLER_PRESELECTION_RETIRED_OR_CLOCK");
            long deadline=runtimeIdentity==null?context.preparationDeadline:targetConfig.expiresElapsedMs;
            need(now<deadline,"CONTROLLER_PRESELECTION_EXPIRED");
        }
        private void peer(int uid,int pid){
            need(uid==context.appUid&&pid==context.appPid,"CONTROLLER_UI_CALLER_CHANGED");
        }
        private void fail(RuntimeException error){
            refused=true;if(terminalReason==null)terminalReason=error.getMessage();
            if(runtimeIdentity!=null)synchronized(runtimeIdentity.start){runtimeIdentity.start.refused=true;}
        }
        public synchronized void requirePeer(int uid,int pid){
            try{need(!refused&&!retired,"CONTROLLER_PRESELECTION_RETIRED_OR_CLOCK");peer(uid,pid);}
            catch(RuntimeException invalid){fail(invalid);throw invalid;}
        }
        public synchronized void recheckBeforeTarget(int peerUid,int peerPid,Task actual,long now){
            try{
                current(now);need(!targetAttempted&&targetConfig==null,"CONTROLLER_PRESELECTION_TARGET_ALREADY_ATTEMPTED");
                peer(peerUid,peerPid);requireActual(actual,original,false);observed=now;
            }catch(RuntimeException invalid){fail(invalid);throw invalid;}
        }
        /** The caller supplies the result of the UNCHANGED complete Config.parse.
         * The original root process retains this exact Config object. There is
         * no package-only shortcut, default target, rewritten timestamp or retry.
         * Commit does not end or restart the original routing preparation window.
         * Only the successful RuntimeIdentity handoff leaves that window; the
         * original Config and permission Sequence retain their own later bounds. */
        public synchronized BrokerProtocol.Config commitTarget(BrokerProtocol.Config selected,
                int peerUid,int peerPid,Task actual,long now){
            try{
                current(now);
                need(!targetAttempted&&targetConfig==null,"CONTROLLER_PRESELECTION_TARGET_ALREADY_ATTEMPTED");
                targetAttempted=true;
                peer(peerUid,peerPid);requireActual(actual,original,false);
                need(now<context.preparationDeadline&&selected!=null&&selected.generalAppLease
                        &&selected.profileTarget!=null&&selected.profileTarget.profile.userId==10
                        &&selected.publicOwnGroupScope!=null&&selected.ownerUid==context.appUid
                        &&context.generation.equals(selected.generation)
                        &&("hepta-bg-"+context.generation).equals(selected.socketName)
                        &&selected.packages.size()==1&&selected.packages.contains(selected.profileTarget.packageName)
                        &&ProfileIdentity.hash(selected.retainedCleanupTokenSha256),
                        "CONTROLLER_PRESELECTION_TARGET_CONFIG");
                PublicOwnGroupPolicy.Scope scope=selected.publicOwnGroupScope;
                need(context.taskId.equals(scope.taskId)&&context.ownerSha256.equals(scope.ownerSha256)
                        &&scope.appUid==context.appUid&&context.generation.equals(scope.generation)
                        &&scope.targetUserId==10&&selected.profileTarget.sha256.equals(scope.targetSha256)
                        &&scope.bootCount==context.bootCount
                        &&scope.createdElapsedMs>=visibleBoundAt&&scope.createdElapsedMs<=now
                        &&scope.createdElapsedMs<context.preparationDeadline
                        &&selected.ttlMs==context.budget.ttlMs
                        &&scope.expiresElapsedMs-scope.createdElapsedMs==context.budget.ttlMs
                        &&selected.expiresElapsedMs==scope.expiresElapsedMs,
                        "CONTROLLER_PRESELECTION_TARGET_SCOPE");
                targetConfig=selected;targetCommittedAt=now;observed=now;return selected;
            }catch(RuntimeException invalid){fail(invalid);throw invalid;}
        }
        synchronized void requireTargetCurrent(BrokerProtocol.Config selected,int peerUid,int peerPid,Task actual,long now){
            try{current(now);need(targetConfig!=null&&selected==targetConfig&&!handoffAttempted,
                    "CONTROLLER_PRESELECTION_TARGET_CURRENT");peer(peerUid,peerPid);
                requireActual(actual,original,false);observed=now;
            }catch(RuntimeException invalid){fail(invalid);throw invalid;}
        }
        /** Package-private: only the broker's ORIGINAL General permission
         * Sequence can supply RuntimeHandoff. The ordinary visible Bound path
         * and its 15-second handoff check remain unchanged. */
        synchronized RuntimeIdentity handoff(BrokerProtocol.Config selected,Session scope,
                GeneralAppPermissionRequest.RuntimeHandoff grant,int peerUid,int peerPid,
                Task actual,int ownedDisplay,long now){
            try{
                current(now);
                need(targetConfig!=null&&selected==targetConfig&&!handoffAttempted&&grant!=null,
                        "CONTROLLER_PRESELECTION_HANDOFF_OWNER");
                handoffAttempted=true;
                peer(peerUid,peerPid);requireActual(actual,original,false);
                need(scope!=null&&scope.sha256.equals(selected.publicOwnGroupScope.sha256)
                        &&scope.generation.equals(context.generation)&&scope.ownerSha256.equals(context.ownerSha256)
                        &&scope.appUid==context.appUid&&scope.targetUserId==10
                        &&scope.createdElapsedMs==selected.publicOwnGroupScope.createdElapsedMs
                        &&scope.expiresElapsedMs==selected.expiresElapsedMs
                        &&ownedDisplay>1&&ownedDisplay!=locator.display,
                        "CONTROLLER_PRESELECTION_HANDOFF_SCOPE");
                grant.claimPreselected(selected,scope,locator,context,now);
                finalOwnedDisplay=ownedDisplay;observed=now;
                Bound start=new Bound(this,scope,ownedDisplay,now);
                runtimeIdentity=new RuntimeIdentity(start,grant,now,visibleBoundAt,evidence());
                runtimeIdentity.visible=actual.visible;
                return runtimeIdentity;
            }catch(RuntimeException invalid){fail(invalid);throw invalid;}
        }
        /** Stop, peer EOF and an exceptional exit retire the SAME object. This
         * cannot release a task/display, restart a Run or renew either deadline. */
        public synchronized void retire(String reason,long now){
            need("STOP".equals(reason)||"EOF".equals(reason)||"ERROR".equals(reason)||"DEADLINE".equals(reason),
                    "CONTROLLER_PRESELECTION_RETIRE_REASON");
            retired=true;
            if(terminalReason==null)terminalReason=reason;
            if(now<observed){refused=true;}else observed=now;
            if(runtimeIdentity!=null)synchronized(runtimeIdentity.start){runtimeIdentity.start.refused=true;}
        }
        public synchronized boolean observeDeadline(long now){
            if(retired||refused)return true;
            if(now<observed){fail(new IllegalArgumentException("CONTROLLER_PRESELECTION_RETIRED_OR_CLOCK"));return true;}
            long deadline=runtimeIdentity==null?context.preparationDeadline:targetConfig.expiresElapsedMs;
            if(now>=deadline){retire("DEADLINE",now);return true;}return false;
        }
        public synchronized Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.general-owner-preselection.v1");
            out.put("phase",retired?"RETIRED":refused?"REFUSED":handoffAttempted?"RUNTIME_HANDOFF_CONSUMED":
                    targetConfig!=null?"TARGET_COMMITTED":"TARGET_UNBOUND");
            out.put("task_id",context.taskId);out.put("generation",context.generation);
            out.put("owner_sha256",context.ownerSha256);out.put("authorization_sha256",context.authorizationSha256);
            out.put("owner_goal_sha256",context.ownerGoalSha256);out.put("start_attempt_id",context.attemptId);
            out.put("start_attempt_request_sha256",context.attemptRequestSha256);
            out.put("owner_uid",context.appUid);out.put("owner_pid",context.appPid);out.put("boot_count",context.bootCount);
            out.put("locator_sha256",ProfileIdentity.sha(locator.wire()));out.put("locator_captured_elapsed_ms",locator.captured);
            out.put("preparation_created_elapsed_ms",context.preparationCreated);
            out.put("preparation_deadline_elapsed_ms",context.preparationDeadline);
            out.put("budget_id",context.budget.id);out.put("budget_sha256",context.budget.sha256);
            out.put("initial_lease_ttl_ms",context.budget.ttlMs);
            out.put("start_visible_observed_elapsed_ms",visibleBoundAt);out.put("observed_elapsed_ms",observed);
            out.put("target_bound",targetConfig!=null);out.put("target_commit_attempted",targetAttempted);
            out.put("target_committed_elapsed_ms",targetConfig==null?null:targetCommittedAt);
            out.put("target_sha256",targetConfig==null?null:targetConfig.profileTarget.sha256);
            out.put("display_scope_sha256",targetConfig==null?null:targetConfig.publicOwnGroupScope.sha256);
            out.put("owned_display_id",finalOwnedDisplay<0?null:finalOwnedDisplay);
            out.put("runtime_handoff_attempted",handoffAttempted);out.put("retired",retired);out.put("refused",refused);
            out.put("terminal_reason",terminalReason);out.put("actual_task_token_retained",true);
            out.put("preselection_created_display",false);out.put("preselection_launched_app",false);
            out.put("permission_input_authorized",false);out.put("physical_input_authorized",false);
            out.put("cleanup_authorized",false);out.put("serialized_evidence_is_authority",false);
            out.put("target_commit_one_use",true);out.put("runtime_handoff_one_use",true);
            return Collections.unmodifiableMap(out);
        }
    }
    public static TargetUnbound bindBeforeTarget(PreselectionContext context,Locator locator,int rootUid,
            int peerUid,int peerPid,Task actual,long now){
        return new TargetUnbound(context,locator,rootUid,peerUid,peerPid,actual,now);
    }

    /** Closed broker-side observation hierarchy. No wire constructor, external
     * implementation or effect method exists. The original Bound stays strict. */
    public abstract static class Observation {
        private Observation(){}
        public abstract void requirePeer(int uid,int pid);
        public abstract void recheck(Task actual,long now);
        abstract int task();
        abstract int display();
        abstract String component();
        abstract int uid();
        abstract int rootTask();
        abstract int ownedDisplay();
        abstract void requireValid();
        abstract boolean taskRow(int display,int task,int user,String affinity,String intent);
        abstract boolean activityRow(int display,int task,int user,String component);
        public abstract Map<String,Object> evidence();
    }

    public static final class Bound extends Observation {
        private final Locator locator;
        private final Session scope;
        private final Task original;
        private final int ownedDisplay;
        private long observed;
        private boolean refused;
        private boolean runtimeHandedOff;
        private Bound(Locator locator,Session scope,int peerUid,int peerPid,
                Task actual,int ownedDisplay,long now){
            need(locator!=null&&scope!=null&&scope.targetUserId==10&&ownedDisplay>1
                    &&locator.uid==scope.appUid&&locator.uid==peerUid&&locator.pid==peerPid
                    &&locator.ownerSha256.equals(scope.ownerSha256),"CONTROLLER_UI_CALLER_BINDING");
            need(locator.captured<=scope.createdElapsedMs&&now>=scope.createdElapsedMs
                    &&now>=locator.captured&&now-locator.captured<=MAX_START_AGE_MS&&now<scope.expiresElapsedMs,
                    "CONTROLLER_UI_START_EXPIRED");
            this.locator=locator;this.scope=scope;this.ownedDisplay=ownedDisplay;
            requireActual(actual);original=actual;observed=now;
        }

        /** Only a consumed root-held target-unbound object can reach this
         * private constructor; the ordinary Bound constructor is unchanged. */
        private Bound(TargetUnbound early,Session scope,int ownedDisplay,long now){
            locator=early.locator;this.scope=scope;original=early.original;this.ownedDisplay=ownedDisplay;
            observed=now;runtimeHandedOff=true;
        }
        private void requireActual(Task actual){
            need(actual!=null&&actual.id==locator.task&&actual.display==locator.display&&actual.display!=ownedDisplay
                    &&actual.user==0&&actual.uid==locator.uid&&actual.topUid==locator.uid&&actual.token!=null
                    &&actual.running&&actual.visible&&actual.activities==1
                    &&locator.component.equals(actual.intentComponent)&&locator.component.equals(actual.base)
                    &&locator.component.equals(actual.top)&&locator.component.equals(actual.real)
                    &&(actual.orig==null||locator.component.equals(actual.orig)),"CONTROLLER_UI_ACTUAL_TASK_INVALID");
            if(locator.background||locator.ordinaryMainVirtual){
                need(actual.parent<0&&actual.backgroundState!=null,"CONTROLLER_UI_BACKGROUND_STATE_MISSING");
                actual.backgroundState.require(locator);
            }
        }
        public synchronized void requirePeer(int uid,int pid){
            try{need(!refused&&uid==locator.uid&&pid==locator.pid,"CONTROLLER_UI_CALLER_CHANGED");}
            catch(RuntimeException invalid){refused=true;throw invalid;}
        }
        public synchronized void recheck(Task actual,long now){
            try{
                need(!refused&&now>=observed&&now<scope.expiresElapsedMs,"CONTROLLER_UI_LEASE_OR_CLOCK");
                requireActual(actual);
                need(actual.parent==original.parent&&Objects.equals(actual.token,original.token),"CONTROLLER_UI_TOKEN_OR_PARENT_CHANGED");
                observed=now;
            }catch(RuntimeException invalid){refused=true;throw invalid;}
        }
        /** Only the exact admitted General sequence can consume the already
         * visible, framework-bound start. No serialized evidence enters here. */
        synchronized RuntimeIdentity handoff(Session expected,GeneralAppPermissionRequest.RuntimeHandoff grant,
                int peerUid,int peerPid,long now){
            try{
                need(!refused&&!runtimeHandedOff&&expected==scope&&grant!=null,
                        "CONTROLLER_UI_HANDOFF_OWNER");
                requirePeer(peerUid,peerPid);
                need(now>=observed&&now-locator.captured<=MAX_START_AGE_MS&&now<scope.expiresElapsedMs,
                        "CONTROLLER_UI_HANDOFF_CLOCK");
                grant.claim(scope,locator,now);
                runtimeHandedOff=true;
                return new RuntimeIdentity(this,grant,now);
            }catch(RuntimeException invalid){refused=true;throw invalid;}
        }
        int task(){return locator.task;}
        int display(){return locator.display;}
        String component(){return locator.component;}
        int uid(){return locator.uid;}
        int rootTask(){return original.parent<0?original.id:original.parent;}
        int ownedDisplay(){return ownedDisplay;}
        synchronized void requireValid(){need(!refused,"CONTROLLER_UI_PREVIOUS_REFUSAL");}
        boolean taskRow(int display,int task,int user,String affinity,String intent){
            return !refused&&display==locator.display&&task==locator.task&&user==0
                    &&((locator.uid+":"+(locator.background?BACKGROUND_AFFINITY:"org.trillionnium.hepta.local")).equals(affinity)||locator.component.equals(intent));
        }
        boolean activityRow(int display,int task,int user,String component){
            return !refused&&display==locator.display&&task==locator.task&&user==0&&locator.component.equals(component);
        }
        public synchronized Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.permission-controller-ui-observation.v1");
            out.put("generation",scope.generation);out.put("scope_sha256",scope.sha256);
            out.put("locator_sha256",ProfileIdentity.sha(locator.wire()));out.put("owner_uid",locator.uid);out.put("owner_pid",locator.pid);
            out.put("task_id",locator.task);out.put("display_id",locator.display);out.put("owned_display_id",ownedDisplay);
            out.put("component",locator.component);out.put("actual_task_token_retained",true);out.put("observed_elapsed_ms",observed);
            out.put("observation_valid",!refused);
            out.put("serialized_locator_grants_authority",false);out.put("physical_input_authorized",false);
            return Collections.unmodifiableMap(out);
        }
    }

    /** Runtime identity derived once from an actual visible Bound and the
     * original authenticated General preparation. It is never a VisibleOwner,
     * OwnerChoice, input permit or cleanup permit. Visibility is observation
     * after handoff; all other original TaskInfo identity remains mandatory. */
    public static final class RuntimeIdentity extends Observation {
        private final Bound start;
        private final GeneralAppPermissionRequest.RuntimeHandoff grant;
        private final long visibleObserved,handoff;
        private final Map<String,Object> ownerPreselection;
        private long observed;
        private boolean visible=true;
        private RuntimeIdentity(Bound start,GeneralAppPermissionRequest.RuntimeHandoff grant,long now){
            this(start,grant,now,start.observed,null);
        }
        private RuntimeIdentity(Bound start,GeneralAppPermissionRequest.RuntimeHandoff grant,long now,
                long visibleAt,Map<String,Object> preselection){
            this.start=start;this.grant=grant;visibleObserved=visibleAt;handoff=now;observed=now;
            ownerPreselection=preselection;
        }
        public synchronized void requirePeer(int uid,int pid){start.requirePeer(uid,pid);}
        public synchronized void recheck(Task actual,long now){
            synchronized(start){
                try{
                    need(!start.refused&&start.runtimeHandedOff&&now>=observed
                            &&now<start.scope.expiresElapsedMs&&now<grant.deadline(),
                            "CONTROLLER_RUNTIME_LEASE_OR_CLOCK");
                    Locator locator=start.locator;
                    need(actual!=null&&actual.id==locator.task&&actual.display==locator.display
                            &&actual.display!=start.ownedDisplay&&actual.user==0&&actual.uid==locator.uid
                            &&actual.topUid==locator.uid&&actual.token!=null&&actual.running&&actual.activities==1
                            &&locator.component.equals(actual.intentComponent)&&locator.component.equals(actual.base)
                            &&locator.component.equals(actual.top)&&locator.component.equals(actual.real)
                            &&(actual.orig==null||locator.component.equals(actual.orig)),
                            "CONTROLLER_RUNTIME_ACTUAL_TASK_INVALID");
                    if(locator.background||locator.ordinaryMainVirtual){
                        need(actual.parent<0&&actual.backgroundState!=null,"CONTROLLER_UI_BACKGROUND_STATE_MISSING");
                        actual.backgroundState.require(locator);
                    }
                    need(actual.parent==start.original.parent&&Objects.equals(actual.token,start.original.token),
                            "CONTROLLER_UI_TOKEN_OR_PARENT_CHANGED");
                    observed=now;visible=actual.visible;
                }catch(RuntimeException invalid){start.refused=true;throw invalid;}
            }
        }
        int task(){return start.task();}
        int display(){return start.display();}
        String component(){return start.component();}
        int uid(){return start.uid();}
        int rootTask(){return start.rootTask();}
        int ownedDisplay(){return start.ownedDisplay();}
        synchronized void requireValid(){start.requireValid();}
        boolean taskRow(int display,int task,int user,String affinity,String intent){
            return start.taskRow(display,task,user,affinity,intent);
        }
        boolean activityRow(int display,int task,int user,String component){
            return start.activityRow(display,task,user,component);
        }
        public synchronized Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>(start.evidence());
            out.put("schema","hepta.permission-controller-runtime-observation.v1");
            out.put("observed_elapsed_ms",observed);
            out.put("start_visible_observed_elapsed_ms",visibleObserved);
            out.put("handoff_elapsed_ms",handoff);
            out.put("preparation_id",grant.preparationId());
            out.put("preparation_deadline_elapsed_ms",grant.deadline());
            out.put("controller_runtime_handoff",GeneralAppPermissionRequest.RUNTIME_HANDOFF);
            out.put("start_visibility_required",true);out.put("runtime_visibility_required",false);
            out.put("controller_currently_visible",visible);out.put("handoff_one_use",true);
            out.put("user_permission_choice_authorized",false);out.put("serialized_evidence_is_authority",false);
            if(ownerPreselection!=null){
                out.put("schema","hepta.permission-controller-runtime-preselection-observation.v1");
                out.put("owner_preselection",ownerPreselection);
            }
            return Collections.unmodifiableMap(out);
        }
    }
    public static Bound bind(Locator locator,Session scope,int peerUid,int peerPid,
            Task actual,int ownedDisplay,long now){
        return new Bound(locator,scope,peerUid,peerPid,actual,ownedDisplay,now);
    }
}
