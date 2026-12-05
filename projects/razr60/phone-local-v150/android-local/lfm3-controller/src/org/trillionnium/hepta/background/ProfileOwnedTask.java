package org.trillionnium.hepta.background;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * One new organizer root and one new profile app leaf. The root is only a container;
 * initial launch has no launchTaskId/inTask bypass, existing-task reparent, global organizer or user switch.
 * Managed Notes may open its compiled standard editor only in this already retained original leaf.
 */
public final class ProfileOwnedTask {
    public interface Platform {
        ProfileTarget recheck(boolean requireReady)throws Exception;
        void guard()throws Exception;
        long now();
        Object newCookie();
        ProfileTaskPolicy.Snapshot snapshot()throws Exception;
        ProfileTaskPolicy.Recents recents()throws Exception;
        default String publicRecentsDump()throws Exception{throw new IllegalStateException("PUBLIC_HISTORY_PLATFORM_UNAVAILABLE");}
        default long publicHistoryDeadline(){throw new IllegalStateException("PUBLIC_HISTORY_DEADLINE_UNAVAILABLE");}
        List<BackgroundOwnedSingleTask.Task> roots()throws Exception;
        List<BackgroundOwnedSingleTask.Task> children(Object token)throws Exception;
        void createRoot(Object cookie)throws Exception;
        void bindRoot(Object rootToken,Object launchCookie)throws Exception;
        void removeLeaf(Object token)throws Exception;
        boolean deleteRoot(Object token)throws Exception;
        default void removeLeaf(Object token,CleanupEffectCheck check)throws Exception{check.check();removeLeaf(token);}
        default boolean deleteRoot(Object token,CleanupEffectCheck check)throws Exception{check.check();return deleteRoot(token);}
        void pause()throws Exception;
        default Map<String,Object> permissionReadMismatchEvidence(){return Collections.emptyMap();}
        default ProfilePermissionTransient.Proof permissionTransient(BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf)throws Exception{return null;}
    }
    interface CleanupEffectCheck {void check()throws Exception;}
    private CleanupPhase normalCleanupPhase;
    private ReturnedLeafRetirementRead returnedLeafRetirementRead;

    /** Only this live, non-normal retirement may record its actual returned
     * removal. It grants read-discard/re-read only, inside the original deadline;
     * diagnostic fields and later leaf absence cannot construct this object. */
    private static final class ReturnedLeafRetirementRead {
        private final ProfileOwnedTask owner;
        private final long started,deadline;
        private long entered=-1,returned=-1,sampleStarted=-1;
        private int discardedSamples;
        private String stage="leaf_remove_not_entered",discardedReason=null,failureCode=null,failureClass=null;
        private ReturnedLeafRetirementRead(ProfileOwnedTask owner,long deadline){
            this.owner=owner;this.started=owner.platform.now();this.deadline=deadline;
        }
        private void requireOwner(ProfileOwnedTask expected)throws Exception{
            need(owner==expected&&owner.returnedLeafRetirementRead==this&&owner.normalCleanupPhase==null
                    &&owner.publicHistory!=null&&owner.retiring&&!owner.identityUnknown
                    &&owner.root!=null&&owner.leaf!=null,
                    "PROFILE_RETURNED_LEAF_READ_OWNER_RETIRED");
        }
        private void entered(ProfileOwnedTask expected)throws Exception{
            requireOwner(expected);long now=owner.platform.now();
            need(entered<0&&returned<0&&!owner.leafRemoveAttempted&&!owner.leafRemoved
                    &&now>=started&&now<deadline,"PROFILE_RETURNED_LEAF_CALL_REPLAY_OR_LATE");
            entered=now;stage="leaf_remove_call_entered";
        }
        private void returned(ProfileOwnedTask expected)throws Exception{
            requireOwner(expected);returned=owner.platform.now();stage="leaf_remove_call_returned";
            need(entered>=started&&returned>=entered&&returned<deadline
                    &&owner.leafRemoveAttempted&&owner.leafRemoved,
                    "PROFILE_RETURNED_LEAF_CALL_RETURN_UNCONFIRMED");
        }
        private void beginRead(ProfileOwnedTask expected)throws Exception{
            requireOwner(expected);long now=owner.platform.now();
            need(returned>=entered&&entered>=started&&now>=returned
                    &&(sampleStarted<0||now>=sampleStarted)&&now<deadline,
                    "PROFILE_RETURNED_LEAF_READ_DEADLINE");
            sampleStarted=now;stage="retirement_census_started";
        }
        private void requireFresh(ProfileOwnedTask expected)throws Exception{
            requireOwner(expected);long now=owner.platform.now();
            need(sampleStarted>=returned&&returned>=entered&&entered>=started
                    &&now>=sampleStarted&&now<deadline&&now-sampleStarted<1500,
                    "PROFILE_RETURNED_LEAF_CENSUS_STALE_OR_DEADLINE");
        }
        private void requireReturnedRead(ProfileOwnedTask expected)throws Exception{
            requireFresh(expected);
            need(owner.leafRemoveAttempted&&owner.leafRemoved&&!owner.rootDeleteAttempted
                    &&returned<deadline,"PROFILE_RETURNED_LEAF_READ_REQUIRES_ACTUAL_RETURN");
        }
        private void discarded(ProfileOwnedTask expected,String reason)throws Exception{
            requireReturnedRead(expected);discardedSamples++;discardedReason=reason;
            stage="returned_leaf_sample_discarded";
        }
        private Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.profile-returned-leaf-retirement-read.v1");
            out.put("original_deadline_elapsed_ms",deadline);out.put("started_elapsed_ms",started);
            out.put("leaf_effect_entered_elapsed_ms",entered);out.put("leaf_effect_returned_elapsed_ms",returned);
            out.put("leaf_call_return_observed",returned>=0);out.put("last_sample_started_elapsed_ms",sampleStarted);
            out.put("discarded_sample_count",discardedSamples);out.put("last_discarded_reason",discardedReason);
            out.put("last_stage",stage);out.put("failure_code",failureCode);out.put("failure_exception_class",failureClass);
            out.put("maximum_census_age_ms",1500);out.put("deadline_extended",false);
            out.put("business_admission_restored",false);out.put("serialized_evidence_is_authority",false);
            return Collections.unmodifiableMap(out);
        }
    }

    /** One authenticated ordinary close. Only a returned, original leaf removal
     * can open its bounded read-convergence interval. No wire/JSON constructor. */
    static final class CleanupPhase {
        private final ProfileOwnedTask owner;
        private final java.util.function.BooleanSupplier normalAllowed;
        final long started,originalDeadline,convergenceDeadline;
        private volatile boolean activated,failed;
        private volatile long sampleStarted=-1,sampleDeadline=-1;
        private volatile long leafEntered=-1,leafReturned=-1,rootEntered=-1,rootReturned=-1;
        private volatile long displayEntered=-1,displayReturned=-1;
        private CleanupPhase(ProfileOwnedTask owner,long started,long requestDeadline,
                java.util.function.BooleanSupplier normalAllowed){
            this.owner=owner;this.started=started;this.normalAllowed=normalAllowed;
            originalDeadline=started+1400;
            convergenceDeadline=Math.min(started+3000,requestDeadline-150);
        }
        private void requireOwner(ProfileOwnedTask expected)throws Exception{
            need(expected==owner&&owner.normalCleanupPhase==this&&!failed&&!owner.identityUnknown
                    &&normalAllowed.getAsBoolean(),"PROFILE_NORMAL_CLEANUP_RETIRED");
        }
        void beginRead(ProfileOwnedTask expected)throws Exception{
            requireOwner(expected);long now=owner.platform.now();
            need(now>=started&&now<readDeadline(),"PROFILE_NORMAL_CLEANUP_READ_DEADLINE");
            sampleStarted=now;sampleDeadline=Math.min(readDeadline(),now+1500);
        }
        private long freshNow(ProfileOwnedTask expected)throws Exception{
            requireOwner(expected);long now=owner.platform.now();
            need(sampleStarted>=started&&now>=sampleStarted&&now<sampleDeadline&&now<readDeadline()
                    &&now-sampleStarted<1500,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
            return now;
        }
        void requireFresh(ProfileOwnedTask expected)throws Exception{freshNow(expected);}
        private void requireReturnedLeafRead(ProfileOwnedTask expected)throws Exception{
            long now=freshNow(expected);
            need(activated&&leafEntered>=started&&leafReturned>=leafEntered
                    &&leafReturned<originalDeadline&&sampleStarted>=leafReturned&&now>=leafReturned
                    &&owner.leafRemoveAttempted&&owner.leafRemoved&&!owner.rootDeleteAttempted,
                    "PROFILE_NORMAL_CLEANUP_RETURNED_LEAF_READ_REQUIRED");
        }
        private void claimLeaf(ProfileOwnedTask expected)throws Exception{
            long now=freshNow(expected);
            need(!activated&&leafEntered<0&&now<originalDeadline,
                    "PROFILE_NORMAL_CLEANUP_LEAF_ALREADY_ATTEMPTED_OR_LATE");
            leafEntered=now;
        }
        private void returnedLeaf(ProfileOwnedTask expected)throws Exception{
            long now=freshNow(expected);
            need(leafEntered>=started&&leafReturned<0&&now>=leafEntered&&now<originalDeadline
                    &&owner.leafRemoveAttempted&&owner.leafRemoved,
                    "PROFILE_NORMAL_CLEANUP_LEAF_RETURN_UNCONFIRMED");
            leafReturned=now;activated=true;
        }
        private void claimRoot(ProfileOwnedTask expected)throws Exception{
            long now=freshNow(expected);need(rootEntered<0,"PROFILE_NORMAL_CLEANUP_ROOT_ALREADY_ATTEMPTED");
            rootEntered=now;
        }
        private void returnedRoot(ProfileOwnedTask expected)throws Exception{
            long now=freshNow(expected);need(rootEntered>=started&&rootReturned<0&&owner.rootRemoved,
                    "PROFILE_NORMAL_CLEANUP_ROOT_RETURN_UNCONFIRMED");
            rootReturned=now;
        }
        void claimDisplay(ProfileOwnedTask expected)throws Exception{
            long now=freshNow(expected);
            need(owner.cleanupKnown()&&displayEntered<0,"PROFILE_NORMAL_CLEANUP_DISPLAY_NOT_READY_OR_REPLAY");
            displayEntered=now;
        }
        void returnedDisplay(ProfileOwnedTask expected)throws Exception{
            long now=freshNow(expected);need(displayEntered>=started&&displayReturned<0,
                    "PROFILE_NORMAL_CLEANUP_DISPLAY_RETURN_UNCONFIRMED");
            displayReturned=now;
        }
        long readDeadline(){return activated?convergenceDeadline:originalDeadline;}
        long ioDeadline(){return sampleDeadline<0?readDeadline():Math.min(readDeadline(),sampleDeadline);}
        long watchdogDeadline(){return activated&&!failed?convergenceDeadline+100:started+1500;}
        boolean mayAwait(long now){return activated&&!failed&&normalAllowed.getAsBoolean()
                &&now>=started&&now<convergenceDeadline;}
        void fail(){failed=true;}
        Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.profile-normal-cleanup-phase.v1");
            out.put("original_task_reads_deadline_elapsed_ms",originalDeadline);
            out.put("bounded_convergence_deadline_elapsed_ms",convergenceDeadline);
            out.put("maximum_census_to_effect_age_ms",1500);
            out.put("read_convergence_activated",activated);out.put("failed",failed);
            out.put("last_sample_started_elapsed_ms",sampleStarted);
            out.put("leaf_effect_entered_elapsed_ms",leafEntered);out.put("leaf_effect_returned_elapsed_ms",leafReturned);
            out.put("root_effect_entered_elapsed_ms",rootEntered);out.put("root_effect_returned_elapsed_ms",rootReturned);
            out.put("display_effect_entered_elapsed_ms",displayEntered);out.put("display_effect_returned_elapsed_ms",displayReturned);
            out.put("business_admission_restored",false);out.put("serialized_evidence_is_authority",false);
            return Collections.unmodifiableMap(out);
        }
    }
    /** The live owner, never a serialized ID, creates this optional close phase.
     * Private, unlaunched and already unknown paths keep their old deadline. */
    synchronized CleanupPhase beginNormalCleanup(long started,long requestDeadline,
            java.util.function.BooleanSupplier normalAllowed)throws Exception{
        if(publicHistory==null||!prepared||!dispatchMarked||!startAccepted||root==null||leaf==null
                ||retiring||identityUnknown||cleanupKnown||normalAllowed==null||!normalAllowed.getAsBoolean()
                ||requestDeadline<=started+1550)return null;
        need(normalCleanupPhase==null&&platform.now()>=started&&platform.now()<started+1400,
                "PROFILE_NORMAL_CLEANUP_PHASE_ALREADY_BOUND_OR_LATE");
        normalCleanupPhase=new CleanupPhase(this,started,requestDeadline,normalAllowed);return normalCleanupPhase;
    }
    private long retirementReadDeadline(long original){return normalCleanupPhase==null?original:normalCleanupPhase.readDeadline();}
    private void beginNormalRead()throws Exception{if(normalCleanupPhase!=null)normalCleanupPhase.beginRead(this);}
    private void requireNormalFresh()throws Exception{if(normalCleanupPhase!=null)normalCleanupPhase.requireFresh(this);}
    /** Final complete live identity after the same fresh public recents read.
     * It does not freeze unrelated physical-screen activity. */
    private void normalCleanupFinalPair(boolean requireLeafNow)throws Exception{
        requireNormalFresh();actual(false);
        ProfileTaskPolicy.Snapshot all=platform.snapshot();personalAudit=all.personalAudit(target,personal);
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==1,"PROFILE_NORMAL_CLEANUP_FINAL_ROOT_MISSING");
        BackgroundOwnedSingleTask.Task currentRoot=roots.get(0);requireRootIdentity(currentRoot);
        List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
        if(requireLeafNow){
            need(children.size()==1&&sameTask(leaf,children.get(0))&&leaf.uid==children.get(0).uid,
                    "PROFILE_NORMAL_CLEANUP_FINAL_LEAF_CHANGED");
            ProfilePermissionTransient.Proof permission=permissionForOwnedPair(currentRoot,children.get(0),all);
            if(permission==null){requireRoot(currentRoot,true);requireLeaf(children.get(0),all);}
            all.requireOnlyOwned(target,display,root.id,leaf.id);
        }else{
            need(children.isEmpty(),"PROFILE_NORMAL_CLEANUP_FINAL_ROOT_NOT_EMPTY");
            requireRoot(currentRoot,false);all.requireDedicatedEmpty(target);
            all.requireOnlyOwned(target,display,root.id,-1);
            need(leaf==null||!all.allIds.contains(leaf.id),"PROFILE_NORMAL_CLEANUP_FINAL_LEAF_MOVED");
        }
        requireNormalFresh();
    }
    synchronized void prepareNormalDisplayRelease(CleanupPhase phase)throws Exception{
        need(phase!=null&&phase==normalCleanupPhase&&retiring&&cleanupKnown(),
                "PROFILE_NORMAL_CLEANUP_DISPLAY_UNBOUND");
        phase.beginRead(this);need(absent(),"PROFILE_NORMAL_CLEANUP_PRE_RELEASE_ABSENCE");
        phase.requireFresh(this);
    }

    /** Package-local public-mode observation seam. The default private path has
     * no dependency on public recents/JSON adapters and retains its strict gate. */
    interface PublicRecentHistory {
        default boolean currentDormantHistory(){return false;}
        /** Read selection is distinct from permission to preserve selected dormant history. */
        default boolean requiresCurrentRead(){return currentDormantHistory();}
        default void observeCurrentParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,
                ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                ProfileTaskPolicy.Snapshot global,ProfilePermissionTransient.Proof permission,int display,
                long began,long deadline,java.util.function.LongSupplier clock,boolean initialization)throws Exception{
            throw new IllegalStateException("PUBLIC_HISTORY_CURRENT_READ_UNAVAILABLE");
        }
        void observe(String raw,ProfileTarget target,BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception;
        default void observeParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            need(parsed!=null,"PROFILE_RECENT_OBSERVATION_MISSING");parsed.claim(raw);
            observe(raw,target,root,leaf,display,elapsed);
        }
        default void observeOwnedParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,ProfileTaskPolicy.Snapshot global,
                ProfilePermissionTransient.Proof permission,int display,long elapsed)throws Exception{
            observeParsed(raw,parsed,target,root,leaf,display,elapsed);
        }
        default void observeInitializationOwnedParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,
                ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                ProfileTaskPolicy.Snapshot global,ProfilePermissionTransient.Proof permission,int display,long elapsed)throws Exception{
            observeOwnedParsed(raw,parsed,target,root,leaf,global,permission,display,elapsed);
        }
        Set<Integer> observedIds();
        Map<String,Object> evidence();
        default RetainedRecentHistory beginRetainedCleanup(String raw,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            throw new IllegalStateException("PROFILE_RETAINED_HISTORY_UNAVAILABLE");
        }
        default RetainedRecentHistory beginRetainedCleanup(String raw,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed,
                PublicOwnGroupPhysicalFence.OwnedPair owned)throws Exception{
            need(owned==null,"PROFILE_RETAINED_OWNED_HISTORY_UNAVAILABLE");
            return beginRetainedCleanup(raw,target,root,leaf,display,elapsed);
        }
    }
    /** Fresh cleanup observations have their own baseline; the business latch is never reset. */
    interface RetainedRecentHistory {
        void observe(String raw,long elapsed)throws Exception;
        default void observe(String raw,long elapsed,PublicOwnGroupPhysicalFence.OwnedPair owned)throws Exception{
            need(owned==null,"PROFILE_RETAINED_OWNED_HISTORY_UNAVAILABLE");observe(raw,elapsed);
        }
        Set<Integer> observedIds();
        Map<String,Object> evidence();
        /** Default remains the strict legacy projection. Only complete current
         * history may provide the narrower user-0 physical observation join. */
        default List<List<?>> outsideTasks(ProfileTaskPolicy.Snapshot live,int root)throws Exception{return live.excludingRoot(root);}
        default RetainedRecentIdentity retainedRecent(){return null;}
        default boolean dormantRecentRetained(){return false;}
        default Map<String,Object> dormantRecentEvidence(){return Collections.emptyMap();}
        default boolean preservedTargetHistory(){return false;}
        default void requireProtectedNoLive(ProfileTaskPolicy.Snapshot live)throws Exception{}
        default Map<String,Object> preservedTargetEvidence(){return Collections.emptyMap();}
    }
    private final Platform platform;
    private final ProfileTarget target;
    private final PublicRecentHistory publicHistory;
    private final String generation,requestId;
    private final int display;
    private final Object rootCookie,launchCookie;
    private final Set<Integer> beforeIds=new LinkedHashSet<Integer>();
    private Map<Integer,ProfileTaskPolicy.Leaf> personal=Collections.emptyMap();
    private Map<String,Object> personalAudit=Collections.emptyMap();
    private volatile Map<String,Object> lastLeafValidation=Collections.emptyMap();
    private volatile Map<String,Object> firstRootRefusal=Collections.emptyMap();
    private Map<String,Object> permissionEvidence=Collections.emptyMap();
    private BackgroundOwnedSingleTask.Task root,leaf;
    private String leafTokenId;
    private boolean rootAttempted,prepared,dispatchMarked,startAccepted,retiring,rootRemoved,leafRemoved;
    private boolean identityUnknown,foreignTasks,cleanupKnown,liveAbsent,recentsAbsent;
    private boolean retainedReleaseChecked,rootDeleteAttempted,leafRemoveAttempted,retainedCleanupClaimed;
    private String recentsBeforeSha,recentsAfterSha;
    private boolean initializationRecentProbe,initializationRecentResampleUsed;
    private PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged initializationChainRetry;
    private ProfilePermissionTransient.ReadChanged initializationPermissionRetry;
    private volatile Map<String,Object> initializationChainReadDiagnostics=Collections.emptyMap();
    /** In-process read coordination only. No parser/wire can turn it into custody. */
    static final class InitializationRecentReadChanged extends Exception {
        private static final long serialVersionUID=1L;
        final BackgroundOwnedSingleTask.Task root,leaf;
        InitializationRecentReadChanged(BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf,Exception original){
            super("PROFILE_INITIALIZATION_RECENT_READ_CHANGED",original);this.root=root;this.leaf=leaf;
        }
    }
    public ProfileOwnedTask(Platform platform,ProfileTarget target,String generation,String requestId,int display)throws Exception{
        this(platform,target,generation,requestId,display,null);
    }
    public ProfileOwnedTask(Platform platform,ProfileTarget target,String generation,String requestId,int display,
            PublicRecentHistory publicHistory)throws Exception{
        need(platform!=null&&target!=null&&ProfileIdentity.uuid(generation)&&ProfileIdentity.uuid(requestId)&&display>0,
                "PROFILE_OWNED_ARGUMENTS_INVALID");
        this.platform=platform;this.target=target;this.generation=generation;this.requestId=requestId;this.display=display;
        this.publicHistory=publicHistory;need(publicHistory==null||display>1,"PUBLIC_HISTORY_DISPLAY_INVALID");
        rootCookie=platform.newCookie();launchCookie=platform.newCookie();
        need(rootCookie!=null&&launchCookie!=null&&!rootCookie.equals(launchCookie),"PROFILE_COOKIE_INVALID");
    }
    public synchronized void prepare()throws Exception{
        need(!rootAttempted&&!prepared,"PROFILE_LAUNCH_ALREADY_ATTEMPTED");
        platform.guard();actual(true);
        ProfileTaskPolicy.Snapshot before=platform.snapshot();before.requireDedicatedEmpty(target);
        ProfileTaskPolicy.Recents recents=readRecents();requireRecentEmpty(recents);
        beforeIds.addAll(before.allIds);beforeIds.addAll(recentIds(recents));personal=before.personalTargets(target);
        personalAudit=before.personalAudit(target,personal);
        recentsBeforeSha=recents.sha256;
        need(checked(platform.roots()).isEmpty(),"PROFILE_DISPLAY_NOT_EMPTY");
        platform.guard();if(publicHistory!=null)requireRecentEmpty(readRecents());rootAttempted=true;platform.createRoot(rootCookie);
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==1,"PROFILE_NEW_ROOT_NOT_UNIQUE");root=roots.get(0);
        requireRoot(root,false);
        need(!beforeIds.contains(root.id)&&checked(platform.children(root.token)).isEmpty(),"PROFILE_ROOT_PREEXISTED");
        requirePrepared();platform.guard();if(publicHistory!=null)requireRecentEmpty(readRecents());platform.bindRoot(root.token,launchCookie);prepared=true;
    }
    public synchronized void beforeDispatch()throws Exception{
        need(prepared&&!dispatchMarked&&!retiring,"PROFILE_LAUNCH_ALREADY_ATTEMPTED");
        platform.guard();actual(true);requirePrepared();
        requireRecentEmpty(readRecents());platform.guard();dispatchMarked=true;
    }
    public synchronized void accepted(int result)throws Exception{
        need(dispatchMarked&&!startAccepted&&result==0,"PROFILE_START_NOT_FRESH_SUCCESS");startAccepted=true;
    }
    public synchronized boolean observe()throws Exception{
        need(startAccepted&&!retiring,"PROFILE_TASK_NOT_ACTIVE");
        return observeTree(true)!=null;
    }
    /** A separate owner-only preparation state. The private marker is created
     * only after the original complete permission proof; no text/error matching.
     * Ordinary observe/window never accept a permission top. */
    public synchronized String initializationState(long deadline)throws Exception{
        need(startAccepted&&!retiring,"PROFILE_TASK_NOT_ACTIVE");platform.guard();actual(true);
        need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        String result;
        try{result=observeStateSample(true,deadline,"PROFILE_PERMISSION_READ_DEADLINE")==null?"WAITING":"APP_READY";}
        catch(VerifiedPermissionPending pending){result="PERMISSION_PENDING";}
        platform.guard();need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");return result;
    }
    /** Existing APP_READY preparation polling only. A fully audited mixed
     * global/TaskInfo read may consume the same single initialization resample
     * used by response verification. The rejected graph grants no authority. */
    public synchronized String initializationStateWithHistoryRetry(long deadline)throws Exception{
        need(publicHistory!=null&&prepared&&dispatchMarked&&startAccepted&&!retiring&&!identityUnknown
                &&root!=null&&leaf!=null&&!initializationRecentProbe,"PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED");
        platform.guard();actual(true);
        need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        try{
            initializationRecentProbe=!initializationRecentResampleUsed;
            try{return initializationState(deadline);}
            catch(InitializationRecentReadChanged changed){
                initializationRecentProbe=false;initializationRecentResampleUsed=true;
                requireRootIdentity(changed.root);
                need(leaf!=null&&sameTask(leaf,changed.leaf)&&changed.leaf.uid==target.fullUid,
                        "PROFILE_INITIALIZATION_RECENT_LEAF_CHANGED");
                platform.guard();actual(true);long now=platform.now();
                need(now<deadline&&deadline-now>20,"PROFILE_PERMISSION_READ_DEADLINE");
                platform.pause();platform.guard();actual(true);
                need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
                // The complete replacement uses the unchanged ordinary path.
                // A second mismatch fails and latches; prepare_done stays strict.
                return initializationState(deadline);
            }
        }finally{initializationRecentProbe=false;}
    }
    /** Read-only final preparation confirmation. Only an exact, already owned
     * permission-to-target transition may discard one mixed sample. It grants no
     * permission/window/input authority; the replacement graph is read in full. */
    public synchronized boolean confirmInitializationReady(long deadline)throws Exception{
        need(startAccepted&&!retiring,"PROFILE_TASK_NOT_ACTIVE");
        platform.guard();actual(true);need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        BackgroundOwnedSingleTask.Task current;
        try{
            try{current=observeTreeSample(true);}
            catch(ProfilePermissionTransient.ReadChanged changed){
                ProfilePermissionTransient.ReadChanged pinned=changed.readyConfirmationExit(target);
                requireRootIdentity(pinned.exitedRoot);requireRootIdentity(pinned.root);
                need(leaf!=null&&sameTask(leaf,pinned.exitedLeaf)&&sameTask(leaf,pinned.leaf)
                        &&pinned.exitedLeaf.uid==target.fullUid&&pinned.leaf.uid==target.fullUid,
                        "PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ");
                platform.guard();actual(true);long now=platform.now();
                need(now<deadline&&deadline-now>20,"PROFILE_PERMISSION_READ_DEADLINE");
                platform.pause();platform.guard();actual(true);
                need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
                // No second retry: every field of the complete after-pair must
                // still match, followed by the normal global/recents/leaf checks.
                current=observeTreeSample(true,pinned);
            }
        }catch(VerifiedPermissionPending pending){
            platform.guard();actual(true);need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
            ProfileTaskPolicy.Refusal refused=new ProfileTaskPolicy.Refusal("PROFILE_PERMISSION_SETUP_REQUIRED");
            refused.initCause(pending);throw refused;
        }
        platform.guard();actual(true);need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        return current!=null;
    }
    /** Only an actual complete retained-task permission observation carries this private cause. */
    public static boolean verifiedPermissionDuringConfirmation(ProfileTaskPolicy.Refusal refused){
        return refused!=null&&refused.getCause() instanceof VerifiedPermissionPending;
    }
    /** Read-only state coordination inside the caller's original request deadline.
     * A verified permission top is only a reason to read again, never a business
     * window or input grant. Ordinary observe/window and retirement stay separate. */
    public synchronized boolean observeStateUntil(long deadline)throws Exception{
        need(startAccepted&&!retiring,"PROFILE_TASK_NOT_ACTIVE");
        boolean permissionPending=false;
        while(true){
            platform.guard();
            need(platform.now()<deadline,permissionPending?"PROFILE_PERMISSION_SETUP_REQUIRED":"PROFILE_STATE_READ_DEADLINE");
            actual(true);
            need(platform.now()<deadline,permissionPending?"PROFILE_PERMISSION_SETUP_REQUIRED":"PROFILE_STATE_READ_DEADLINE");
            try{
                BackgroundOwnedSingleTask.Task current=observeStateSample(true,deadline,"PROFILE_STATE_READ_DEADLINE");
                platform.guard();
                need(platform.now()<deadline,"PROFILE_STATE_READ_DEADLINE");
                return current!=null;
            }catch(VerifiedPermissionPending pending){
                platform.guard();
                long now=platform.now();
                // The ordinary platform pause is 20 ms. Never start it without
                // room in this same deadline; a late return cannot become success.
                need(now<deadline&&deadline-now>20,"PROFILE_PERMISSION_SETUP_REQUIRED");
                permissionPending=true;platform.pause();
            }
        }
    }
    /** Private live capability, distinct from serialized WindowOwnership facts. */
    public static final class NotesLaunch {
        private final ProfileOwnedTask owner;
        private final ProfileNotesTarget component;
        private final WindowOwnership before;
        private final String attemptId;
        private final long deadline;
        private boolean claimed,optionsBound,returned,confirmed;
        private int result=-1;
        private NotesLaunch(ProfileOwnedTask owner,ProfileNotesTarget component,WindowOwnership before,String attempt,long deadline){
            this.owner=owner;this.component=component;this.before=before;attemptId=attempt;this.deadline=deadline;
        }
        public Map<String,Object> evidence(){
            Map<String,Object> v=new LinkedHashMap<String,Object>();v.put("schema","hepta.profile-notes-same-leaf.v1");
            v.put("generation",owner.generation);v.put("target_identity_sha256",owner.target.sha256);
            v.put("component_sha256",component.sha256);v.put("attempt_id",attemptId);
            v.put("display_id",owner.display);v.put("task_id",before.taskId);v.put("parent_task_id",before.parentTaskId);
            v.put("task_token_id",before.taskTokenId);v.put("target_uid",owner.target.fullUid);
            v.put("user_id",owner.target.profile.userId);v.put("user_serial",owner.target.profile.serial);
            v.put("original_deadline_elapsed_ms",deadline);v.put("claimed",claimed);v.put("api_returned",returned);
            v.put("framework_result",result);v.put("same_original_leaf_confirmed",confirmed);
            v.put("retained_root_and_cookie_options_bound",optionsBound);
            v.put("serialized_task_id_is_authority",false);v.put("new_leaf_allowed",false);v.put("saved_note_verified",false);
            return Collections.unmodifiableMap(v);
        }
    }
    private NotesLaunch notesLaunch;
    public synchronized NotesLaunch prepareNotes(ProfileNotesTarget component,WindowOwnership before,String attempt,long deadline)throws Exception{
        ProfileNotesTarget.requireTarget(target);
        need(notesLaunch==null&&startAccepted&&!retiring&&!identityUnknown&&component!=null&&target.same(component.target)
                &&before!=null&&attempt!=null&&attempt.matches("[0-9a-f]{64}"),"PROFILE_NOTES_LAUNCH_UNAVAILABLE");
        platform.guard();actual(true);BackgroundOwnedSingleTask.Task current=observeTree(true);
        requireNotesWindow(before,current,deadline);
        notesLaunch=new NotesLaunch(this,component,before,attempt,deadline);return notesLaunch;
    }
    private void requireNotesWindow(WindowOwnership before,BackgroundOwnedSingleTask.Task current,long deadline)throws Exception{
        long now=platform.now();need(!retiring&&!identityUnknown&&now<deadline&&current!=null&&root!=null&&leaf!=null
                &&sameTask(leaf,current)&&root.id==before.parentTaskId&&current.id==before.taskId
                &&leafTokenId.equals(before.taskTokenId),"PROFILE_NOTES_ORIGINAL_LEAF_CHANGED");
        before.requireMatches(target,generation,display,before.windowId,current.id,now);platform.guard();
    }
    /** Binds only retained live tokens to a fresh Android options object. No wire constructor. */
    public interface NotesOptionsBinding {void bind(Object rootToken,Object launchCookie,int leafId)throws Exception;}
    /** Consumes once before the Android call. Numeric task lookup alone is not a missing-task fence. */
    public synchronized int claimNotes(NotesLaunch plan,ProfileNotesTarget fresh,NotesOptionsBinding binding)throws Exception{
        need(plan!=null&&plan==notesLaunch&&plan.owner==this&&!plan.claimed&&!plan.returned
                &&plan.component.same(fresh)&&binding!=null,"PROFILE_NOTES_ATTEMPT_RETIRED_OR_CHANGED");
        platform.guard();actual(true);requireNotesWindow(plan.before,observeTree(true),plan.deadline);
        plan.claimed=true;
        binding.bind(root.token,launchCookie,leaf.id);
        platform.guard();actual(true);requireNotesWindow(plan.before,observeTree(true),plan.deadline);
        plan.optionsBound=true;return leaf.id;
    }
    public synchronized void notesReturned(NotesLaunch plan,int result)throws Exception{
        need(plan!=null&&plan==notesLaunch&&plan.owner==this&&plan.claimed&&plan.optionsBound&&!plan.returned,
                "PROFILE_NOTES_RETURN_WITHOUT_ORIGINAL_ATTEMPT");
        plan.returned=true;plan.result=result;need(result==0,"PROFILE_NOTES_START_NOT_FRESH_SUCCESS");
    }
    public synchronized boolean confirmNotes(NotesLaunch plan)throws Exception{
        need(plan!=null&&plan==notesLaunch&&plan.owner==this&&plan.claimed&&plan.optionsBound&&plan.returned&&plan.result==0,
                "PROFILE_NOTES_CONFIRM_WITHOUT_ORIGINAL_RETURN");
        platform.guard();actual(true);BackgroundOwnedSingleTask.Task current=observeTree(true);
        requireNotesWindow(plan.before,current,plan.deadline);
        if(!(ProfileNotesTarget.PACKAGE+"/"+ProfileNotesTarget.CLASS).equals(current.top))return false;
        plan.confirmed=true;return true;
    }
    public synchronized WindowOwnership window(int windowId,int observedTaskId,long deadline)throws Exception{
        need(startAccepted&&!retiring&&windowId>=0&&observedTaskId>0,"PROFILE_WINDOW_REQUEST_INVALID");
        platform.guard();ProfileTarget fresh=actual(true);
        long at=platform.now();
        BackgroundOwnedSingleTask.Task current=observeTree(true);
        need(current!=null&&current.id==observedTaskId,"PROFILE_WINDOW_TASK_MISMATCH");
        platform.guard();need(platform.now()<deadline,"PROFILE_WINDOW_DEADLINE");
        return new WindowOwnership(fresh,generation,display,windowId,current.id,current.parent,
                leafTokenId,UUID.randomUUID().toString(),current.user,fresh.profile.serial,current.topUid,
                at,Math.min(deadline,at+10000));
    }
    /** A separate, read-only permission identity. It never becomes WindowOwnership,
     * a business observation, or an input permit. The caller still needs a separate
     * owner-bound initialization policy and a live accessibility-window corroboration. */
    public synchronized PermissionRead permissionForInitialization(int windowId,int observedTaskId,long deadline)throws Exception{
        need(startAccepted&&!retiring&&windowId>=0&&observedTaskId>0,"PROFILE_PERMISSION_READ_INVALID");
        platform.guard();actual(true);
        need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        ProfileTaskPolicy.Snapshot global=platform.snapshot();personalAudit=global.personalAudit(target,personal);
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==1,"PROFILE_DISPLAY_ROOT_CHANGED");
        BackgroundOwnedSingleTask.Task currentRoot=roots.get(0);requireRootIdentity(currentRoot);
        List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
        need(children.size()==1,"PROFILE_FOREIGN_CHILD_TASK");
        BackgroundOwnedSingleTask.Task candidate=children.get(0);
        need(candidate.id==observedTaskId,"PROFILE_PERMISSION_WINDOW_TASK_MISMATCH");
        ProfilePermissionTransient.Proof proof=permissionForOwnedPair(currentRoot,candidate,global);
        need(proof!=null,"PROFILE_PERMISSION_PROOF_UNAVAILABLE");
        if(leaf==null){leaf=candidate;leafTokenId=UUID.randomUUID().toString();}
        else need(sameTask(leaf,candidate),"PROFILE_LEAF_TOKEN_CHANGED");
        requireRecentOnlyOwned(readRecents(currentRoot,candidate,global,proof),candidate.id);platform.guard();
        long now=platform.now();need(now<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        proof.requireMatches(target,currentRoot,candidate,now);
        return new PermissionRead(target,generation,windowId,currentRoot,candidate,leafTokenId,proof,now,deadline);
    }
    /** Private construction from this live owned task. There is deliberately no
     * fromWire/fromJson constructor and no flag that promotes the retirement proof. */
    public static final class PermissionRead {
        public final ProfileTarget target;
        public final String generation,leafTokenId,activityRecord,resultToActivityRecord;
        public final int displayId,windowId,rootTaskId,taskId,permissionUid;
        public final long observedElapsedMs,expiresElapsedMs;
        private final BackgroundOwnedSingleTask.Task root,leaf;
        private final ProfilePermissionTransient.Proof proof;
        private PermissionRead(ProfileTarget target,String generation,int windowId,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,String leafTokenId,
                ProfilePermissionTransient.Proof proof,long now,long deadline)throws Exception{
            this.target=target;this.generation=generation;this.windowId=windowId;this.root=root;this.leaf=leaf;
            this.leafTokenId=leafTokenId;this.proof=proof;displayId=leaf.display;rootTaskId=root.id;taskId=leaf.id;
            Map<String,Object> facts=proof.evidence();permissionUid=((Number)facts.get("permission_uid")).intValue();
            activityRecord=(String)facts.get("activity_record");resultToActivityRecord=(String)facts.get("result_to_activity_record");
            long proofStart=((Number)facts.get("observed_start_elapsed_ms")).longValue();
            observedElapsedMs=now;expiresElapsedMs=Math.min(deadline,proofStart+ProfilePermissionTransient.MAX_AGE_MS);
            requireFresh(now);
        }
        public void requireFresh(long now)throws Exception{
            need(now>=observedElapsedMs&&now<expiresElapsedMs,"PROFILE_PERMISSION_READ_STALE");
            proof.requireMatches(target,root,leaf,now);
        }
        public boolean sameOwnedTask(PermissionRead other){
            return other!=null&&target.same(other.target)&&generation.equals(other.generation)
                    &&displayId==other.displayId&&leafTokenId.equals(other.leafTokenId)
                    &&sameTask(root,other.root)&&sameTask(leaf,other.leaf);
        }
        public boolean sameRequest(PermissionRead other){
            return sameOwnedTask(other)&&windowId==other.windowId&&permissionUid==other.permissionUid
                    &&activityRecord.equals(other.activityRecord)&&resultToActivityRecord.equals(other.resultToActivityRecord);
        }
        public Map<String,Object> evidence(){
            Map<String,Object> value=new LinkedHashMap<String,Object>(proof.evidence());
            value.put("schema","hepta.profile-permission-initialization-read.v1");
            value.put("generation",generation);value.put("window_id",windowId);
            value.put("observed_elapsed_ms",observedElapsedMs);value.put("expires_elapsed_ms",expiresElapsedMs);
            value.put("business_observation_allowed",false);value.put("permission_input_allowed",false);
            value.put("serialized_evidence_is_authority",false);return Collections.unmodifiableMap(value);
        }
    }
    public synchronized void retire(long deadline)throws Exception{
        need(!retiring,"PROFILE_RETIRE_ALREADY_ATTEMPTED");retiring=true;
        try{
            if(normalCleanupPhase!=null)need(deadline==normalCleanupPhase.originalDeadline,"PROFILE_NORMAL_CLEANUP_DEADLINE_BINDING");
            beginNormalRead();actual(false);
            if(!rootAttempted){
                platform.snapshot().requireDedicatedEmpty(target);requireRecentEmpty(readRecents());
                need(checked(platform.roots()).isEmpty(),"PROFILE_FOREIGN_ROOT_ON_DISPLAY");
                liveAbsent=true;recentsAbsent=true;cleanupKnown=true;return;
            }
            need(root!=null,"PROFILE_ROOT_CREATE_UNRESOLVED");
            ProfileTaskPolicy.Snapshot global=platform.snapshot();personalAudit=global.personalAudit(target,personal);
            List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
            if(!roots.isEmpty()){
                need(roots.size()==1,"PROFILE_FOREIGN_ROOT_ON_DISPLAY");
                BackgroundOwnedSingleTask.Task currentRoot=roots.get(0);
                if(ProfilePermissionTransient.COMPONENT.equals(currentRoot.top))requireRootIdentity(currentRoot);
                else requireRoot(currentRoot,true);
                List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
                need(children.size()<=1,"PROFILE_FOREIGN_CHILD_TASK");
                if(!children.isEmpty()){
                    BackgroundOwnedSingleTask.Task candidate=children.get(0);
                    ProfilePermissionTransient.Proof permission=permissionForOwnedPair(currentRoot,candidate,global);
                    if(permission==null){requireRoot(currentRoot,true);requireLeaf(candidate,global);}
                    if(leaf==null){leaf=candidate;leafTokenId=UUID.randomUUID().toString();}
                    else need(sameTask(leaf,candidate),"PROFILE_LEAF_TOKEN_CHANGED");
                    global.requireOnlyOwned(target,display,root.id,leaf.id);
                    requireRecentOnlyOwned(readRecents(currentRoot,candidate,global,permission),leaf.id);
                    if(permission!=null)permission.requireMatches(target,currentRoot,candidate,platform.now());
                    // Retained real WindowContainerToken only. No removal by arbitrary task ID.
                    if(normalCleanupPhase==null){
                        if(publicHistory!=null){
                            need(returnedLeafRetirementRead==null,"PROFILE_RETURNED_LEAF_CALL_REPLAY_OR_LATE");
                            returnedLeafRetirementRead=new ReturnedLeafRetirementRead(this,deadline);
                            returnedLeafRetirementRead.entered(this);
                        }
                        leafRemoveAttempted=true;platform.removeLeaf(leaf.token);leafRemoved=true;
                        if(returnedLeafRetirementRead!=null)returnedLeafRetirementRead.returned(this);
                    }
                    else{
                        normalCleanupFinalPair(true);need(!leafRemoveAttempted,"PROFILE_NORMAL_CLEANUP_LEAF_REPLAY");
                        leafRemoveAttempted=true;platform.removeLeaf(leaf.token,()->normalCleanupPhase.claimLeaf(this));
                        leafRemoved=true;normalCleanupPhase.returnedLeaf(this);
                    }
                }else{
                    requireRoot(currentRoot,true);
                    global.requireDedicatedEmpty(target);
                    if(leaf!=null)need(!global.allIds.contains(leaf.id)&&!recentIds(readRecents()).contains(leaf.id),
                            "PROFILE_DETACHED_RECENT_LEAF_UNRESOLVED");
                }
                while(platform.now()<retirementReadDeadline(deadline)){
                    beginNormalRead();
                    if(returnedLeafRetirementRead!=null)returnedLeafRetirementRead.beginRead(this);
                    actual(false);
                    // Normal public cleanup records complete history before the final live census.
                    // A waiting live leaf must retain a freshly validated owner pair.
                    // The unchanged final live pair and effect guard still fence root deletion.
                    ProfileTaskPolicy.Recents normalRecent;
                    try{
                        normalRecent=normalCleanupPhase!=null&&publicHistory!=null
                                ?readRetirementRecents(platform.snapshot()):null;
                    }catch(ReturnedEmptyLeafPending pending){
                        // No recents/history sample or effect survives this transitional TaskInfo.
                        // Only the original phase deadline permits another complete read.
                        requireNormalFresh();platform.pause();continue;
                    }
                    ProfileTaskPolicy.Snapshot current=platform.snapshot();personalAudit=current.personalAudit(target,personal);
                    boolean liveLeafGone=leaf==null||!current.allIds.contains(leaf.id);
                    List<BackgroundOwnedSingleTask.Task> sampledRoots=null,sampledChildren=null;
                    if(publicHistory!=null&&liveLeafGone){
                        // Keep actual retained root/children from the same bounded interval.
                        // Without a normal phase, the original history-last ordering remains.
                        sampledRoots=checked(platform.roots());
                        if(sampledRoots.size()==1){
                            requireRootIdentity(sampledRoots.get(0));
                            sampledChildren=checked(platform.children(root.token));
                        }
                    }
                    ProfileTaskPolicy.Recents recent;
                    try{recent=normalRecent==null?readRetirementRecents(current):normalRecent;}
                    catch(ReturnedEmptyLeafPending pending){
                        // Non-normal cleanup keeps its original history-last order.
                        // No mixed raw/history/census escapes into root deletion.
                        need(returnedLeafRetirementRead!=null,"PROFILE_RETURNED_LEAF_READ_REQUIRES_ACTUAL_RETURN");
                        returnedLeafRetirementRead.requireReturnedRead(this);platform.pause();continue;
                    }
                    recentsAfterSha=recent.sha256;
                    requireRecentOnlyOwned(recent,leaf==null?-1:leaf.id);requireNormalFresh();
                    if(returnedLeafRetirementRead!=null)returnedLeafRetirementRead.requireFresh(this);
                    boolean noLeaf=(leaf==null||(!current.allIds.contains(leaf.id)&&!recentIds(recent).contains(leaf.id)));
                    if(noLeaf){
                        current.requireDedicatedEmpty(target);requireRecentEmpty(recent);
                        List<BackgroundOwnedSingleTask.Task> currentRoots=sampledRoots==null?checked(platform.roots()):sampledRoots;
                        need(currentRoots.size()==1,"PROFILE_ROOT_CHANGED_DURING_RETIRE");requireRoot(currentRoots.get(0),false);
                        List<BackgroundOwnedSingleTask.Task> currentChildren=sampledChildren==null
                                ?checked(platform.children(root.token)):sampledChildren;
                        need(currentChildren.isEmpty(),"PROFILE_ROOT_CHILDREN_REMAIN");
                        if(normalCleanupPhase==null){
                            if(returnedLeafRetirementRead!=null)returnedLeafRetirementRead.requireFresh(this);
                            rootDeleteAttempted=true;
                            need(platform.deleteRoot(root.token),"PROFILE_ROOT_DELETE_NOT_ACCEPTED");rootRemoved=true;
                        }else{
                            normalCleanupFinalPair(false);need(!rootDeleteAttempted,"PROFILE_NORMAL_CLEANUP_ROOT_REPLAY");
                            rootDeleteAttempted=true;
                            need(platform.deleteRoot(root.token,()->normalCleanupPhase.claimRoot(this)),"PROFILE_ROOT_DELETE_NOT_ACCEPTED");
                            rootRemoved=true;normalCleanupPhase.returnedRoot(this);
                        }
                        break;
                    }
                    // Any unrelated profile leaf or task on this display vetoes further cleanup.
                    current.requireOnlyOwned(target,display,root.id,liveLeafGone?-1:leaf.id);
                    platform.pause();
                }
                need(rootRemoved,"PROFILE_LEAF_RETIRE_NOT_CONFIRMED");
            }else{
                need(!global.allIds.contains(root.id),"PROFILE_ROOT_MOVED_OUTSIDE_DISPLAY");
                if(leaf!=null)need(!global.allIds.contains(leaf.id),"PROFILE_LEAF_MOVED_OUTSIDE_DISPLAY");
            }
            while(platform.now()<retirementReadDeadline(deadline)){
                beginNormalRead();boolean gone=absent();requireNormalFresh();
                if(gone)return;platform.pause();
            }
            need(false,"PROFILE_RETIRE_ABSENCE_UNCONFIRMED");
        }catch(Exception error){
            if(normalCleanupPhase!=null)normalCleanupPhase.fail();
            if(returnedLeafRetirementRead!=null){
                returnedLeafRetirementRead.failureCode=error instanceof ProfileTaskPolicy.Refusal
                        ?"PROFILE_POLICY_REFUSAL":"OTHER_RETIREMENT_EXCEPTION";
                String type=error.getClass().getName();
                returnedLeafRetirementRead.failureClass=type.length()<=160?type:"OTHER_EXCEPTION_CLASS";
            }
            identityUnknown=true;
            if(error.getMessage()!=null&&error.getMessage().contains("FOREIGN"))foreignTasks=true;
            throw error;
        }
    }
    public synchronized boolean absent()throws Exception{
        if(identityUnknown||!retiring)return false;
        actual(false);ProfileTaskPolicy.Snapshot global=platform.snapshot();personalAudit=global.personalAudit(target,personal);
        ProfileTaskPolicy.Recents recent=readRecents();recentsAfterSha=recent.sha256;
        global.requireDedicatedEmpty(target);requireRecentEmpty(recent);
        List<BackgroundOwnedSingleTask.Task> remaining=checked(platform.roots());
        if(!remaining.isEmpty()){
            need(rootRemoved&&remaining.size()==1,"PROFILE_FOREIGN_ROOT_ON_DISPLAY");
            requireRoot(remaining.get(0),false);
            need(checked(platform.children(root.token)).isEmpty(),"PROFILE_FOREIGN_CHILD_TASK");
            return false;
        }
        liveAbsent=(root==null||!global.allIds.contains(root.id))&&(leaf==null||!global.allIds.contains(leaf.id));
        recentsAbsent=(root==null||!recentIds(recent).contains(root.id))&&(leaf==null||!recentIds(recent).contains(leaf.id));
        cleanupKnown=liveAbsent&&recentsAbsent&&(!dispatchMarked||leaf!=null);
        return cleanupKnown;
    }
    /** Owned by this broker only; the callback has no task launch, remove or input operation. */
    interface RetiredDisplay {
        default void beginFreshSample(long started,long deadline)throws Exception{}
        void requireState(boolean beforeRelease)throws Exception;
        default void requireState(boolean beforeRelease,RetainedPhysicalRead read)throws Exception{
            need(read==null||read.owned==null,"PROFILE_RETAINED_PHYSICAL_OWNED_READ_UNAVAILABLE");
            requireState(beforeRelease);
        }
        /** Diagnostic only; never authorizes a task or display effect. */
        default boolean physicalPresentationChanged(){return false;}
        void awaitAbsent()throws Exception;
        void releaseOriginalHandle()throws Exception;
        default void releaseOriginalHandle(long observedStarted,long deadline)throws Exception{releaseOriginalHandle();}
    }
    /** The exact complete recents observation already checked by this retired
     * owner and its fresh cleanup history. Only the synchronous physical audit
     * may claim it, on this thread and inside the original census deadline.
     * It carries no launch/removal/retry capability and cannot be serialized. */
    static final class RetainedPhysicalRead implements AutoCloseable {
        private final ProfileOwnedTask owner;
        private final String raw;
        private final PublicOwnGroupPhysicalFence.OwnedPair owned;
        private final RetainedRecentIdentity recentOnly;
        private final long started,deadline;
        private final Thread thread=Thread.currentThread();
        private boolean active=true,claimed;
        private RetainedPhysicalRead(ProfileOwnedTask owner,String raw,PublicOwnGroupPhysicalFence.OwnedPair owned,
                RetainedRecentIdentity recentOnly,long started,long deadline)throws ProfileTaskPolicy.Refusal{
            need(owner!=null&&raw!=null&&started>=0&&deadline>started,"PROFILE_RETAINED_PHYSICAL_READ_SCOPE");
            this.owner=owner;this.raw=raw;this.owned=owned;this.recentOnly=recentOnly;this.started=started;this.deadline=deadline;
        }
        void requireCurrent(ProfileTarget target,long now)throws ProfileTaskPolicy.Refusal{
            need(active&&thread==Thread.currentThread()&&target!=null&&owner.target.same(target)
                    &&owner.retainedCleanupClaimed&&owner.retiring&&owner.identityUnknown
                    &&now>=started&&now<deadline&&now-started<1500,"PROFILE_RETAINED_PHYSICAL_READ_STALE_OR_CLOSED");
            if(owned!=null)need(owned.target.same(target)&&owned.display==owner.display
                    &&sameTask(owner.root,owned.root)&&sameTask(owner.leaf,owned.leaf)
                    &&owner.leaf.uid==owned.leaf.uid,"PROFILE_RETAINED_PHYSICAL_OWNER_CHANGED");
        }
        String raw(ProfileTarget target,long now)throws ProfileTaskPolicy.Refusal{requireCurrent(target,now);return raw;}
        RetainedRecentIdentity retainedRecent(ProfileTarget target,long now)throws ProfileTaskPolicy.Refusal{
            requireCurrent(target,now);need(claimed,"PROFILE_RETAINED_PHYSICAL_READ_NOT_CLAIMED");return owned==null?recentOnly:null;
        }
        RetainedRecentIdentity protectedRecent(ProfileTarget target,long now)throws ProfileTaskPolicy.Refusal{
            requireCurrent(target,now);need(claimed,"PROFILE_RETAINED_PHYSICAL_READ_NOT_CLAIMED");
            return recentOnly!=null&&recentOnly.preservesTargetHistory()?recentOnly:owned==null?recentOnly:null;
        }
        PublicOwnGroupPhysicalFence.OwnedPair claim(ProfileTarget target,long now)throws ProfileTaskPolicy.Refusal{
            requireCurrent(target,now);need(!claimed,"PROFILE_RETAINED_PHYSICAL_READ_ALREADY_CLAIMED");claimed=true;return owned;
        }
        @Override public void close()throws ProfileTaskPolicy.Refusal{need(thread==Thread.currentThread(),"PROFILE_RETAINED_PHYSICAL_READ_THREAD");active=false;}
    }
    /** A private-construction proof for a separate cleanup interval. It does not
     * change the original task's cleanupKnown/identityUnknown/history fields. */
    static final class RetainedCleanupProof {
        private final ProfileOwnedTask owner;
        private final Map<String,Object> facts;
        private RetainedCleanupProof(ProfileOwnedTask owner,Map<String,Object> facts){
            this.owner=owner;this.facts=Collections.unmodifiableMap(new LinkedHashMap<String,Object>(facts));
        }
        Map<String,Object> evidence(){return facts;}
        boolean preservedTargetHistory(){return "hepta.retained-profile-cleanup-interval.v4".equals(facts.get("schema"));}
        boolean liveOnly(){return preservedTargetHistory()||Boolean.TRUE.equals(facts.get("dormant_recent_retained"));}
    }
    private static final class RetainedSample {
        final boolean rootLive,leafLive,rootRecent,leafRecent;
        final List<List<?>> outside;
        final long started;final RetainedRecentHistory history;
        RetainedSample(boolean rootLive,boolean leafLive,boolean rootRecent,boolean leafRecent,List<List<?>> outside,long started,
                RetainedRecentHistory history){
            this.rootLive=rootLive;this.leafLive=leafLive;this.rootRecent=rootRecent;this.leafRecent=leafRecent;this.outside=outside;this.started=started;
            this.history=history;
        }
        boolean tasksAbsent(){return !rootLive&&!leafLive&&!rootRecent&&!leafRecent;}
        boolean leafAbsent(){return !leafLive&&!leafRecent;}
        boolean liveLeafRetired(){return !leafLive&&(!leafRecent||history.dormantRecentRetained());}
        boolean liveResourcesRetired(){return !rootLive&&!rootRecent&&liveLeafRetired();}
    }
    /** Cleanup-only access to this object's originally retained Binder capabilities.
     * Serialized IDs are never accepted. Each original or new effect is attempted
     * at most once, including a call that threw before its result was observed. */
    synchronized RetainedCleanupProof cleanupRetained(long deadline,RetiredDisplay handle)throws Exception{
        need(!retainedCleanupClaimed&&!retainedReleaseChecked&&publicHistory!=null&&retiring&&identityUnknown
                &&root!=null&&leaf!=null&&prepared&&dispatchMarked&&startAccepted&&handle!=null,
                "PROFILE_RETAINED_CLEANUP_NOT_ELIGIBLE");
        retainedCleanupClaimed=true;
        need(platform.now()<deadline&&deadline-platform.now()<=10000,"PROFILE_RETAINED_CLEANUP_DEADLINE");
        Map<String,Object> historical=new LinkedHashMap<String,Object>(publicHistory.evidence());
        long began=platform.now();
        // Establish the new history only after this interval's complete live
        // census. An omitted Visible section alone never proves an owned leaf.
        RetainedSample current=retainedCleanupSample(null,null,deadline,handle,true);
        RetainedRecentHistory fresh=current.history;
        final List<List<?>> outside=current.outside;
        platform.pause();current=retainedCleanupSample(fresh,outside,deadline,handle,true);
        boolean leafAttempted=false,rootAttemptedNow=false,releaseAttempted=false;
        need(current.leafLive||current.liveLeafRetired(),"PROFILE_RETAINED_RECENT_ONLY_IDENTITY_UNPROVED");
        if(current.leafLive){
            need(!leafRemoveAttempted,"PROFILE_RETAINED_LEAF_EFFECT_ALREADY_ATTEMPTED");
            retainedCleanupFinalPair(true,fresh,outside,current.started,deadline);
            requireRetainedFresh(current.started,deadline);
            leafAttempted=true;leafRemoveAttempted=true;
            platform.removeLeaf(leaf.token);
        }
        while(!current.liveLeafRetired()){
            platform.pause();current=retainedCleanupSample(fresh,outside,deadline,handle,true);
        }
        // A separate read proves no live leaf. Any exact detached Recent is
        // preserved, not mistaken for a WCT-removable attached task.
        platform.pause();current=retainedCleanupSample(fresh,outside,deadline,handle,true);
        need(current.liveLeafRetired(),"PROFILE_RETAINED_LEAF_REAPPEARED");
        if(current.rootLive){
            need(!rootDeleteAttempted,"PROFILE_RETAINED_ROOT_EFFECT_ALREADY_ATTEMPTED");
            retainedCleanupFinalPair(false,fresh,outside,current.started,deadline);
            requireRetainedFresh(current.started,deadline);
            rootAttemptedNow=true;rootDeleteAttempted=true;
            need(platform.deleteRoot(root.token),"PROFILE_RETAINED_ROOT_DELETE_NOT_ACCEPTED");
        }
        while(!current.liveResourcesRetired()){
            platform.pause();current=retainedCleanupSample(fresh,outside,deadline,handle,true);
        }
        platform.pause();current=retainedCleanupSample(fresh,outside,deadline,handle,true);
        need(current.liveResourcesRetired(),"PROFILE_RETAINED_TASK_REAPPEARED");
        if(current.leafRecent||fresh.preservedTargetHistory()){
            current=retainedCleanupSample(fresh,outside,deadline,handle,true);
            need(current.liveResourcesRetired(),"PROFILE_RETAINED_PRE_RELEASE_LIVE_REAPPEARED");
        }else handle.requireState(true);
        requireRetainedFresh(current.started,deadline);
        releaseAttempted=true;handle.releaseOriginalHandle(current.started,deadline);handle.awaitAbsent();
        for(int i=0;i<2;i++){
            platform.pause();current=retainedCleanupSample(fresh,outside,deadline,handle,false);
            need(current.liveResourcesRetired(),"PROFILE_RETAINED_POST_TASK_PRESENT");
        }
        need(historical.equals(publicHistory.evidence()),"PROFILE_RETAINED_ORIGINAL_HISTORY_CHANGED");
        Map<String,Object> facts=new LinkedHashMap<String,Object>();
        boolean preserved=fresh.preservedTargetHistory(),liveOnly=current.leafRecent||preserved;
        facts.put("schema",preserved?"hepta.retained-profile-cleanup-interval.v4"
                :liveOnly?"hepta.retained-profile-cleanup-interval.v3":"hepta.retained-profile-cleanup-interval.v2");
        if(liveOnly){facts.put("live_resources_absent",true);facts.put("dormant_recent_retained",current.leafRecent);
            facts.put("recent_history_removed",false);facts.put("same_app_launch_admitted",false);
            facts.put("retained_dormant_recent",current.leafRecent?fresh.dormantRecentEvidence():org.json.JSONObject.NULL);}
        if(preserved){
            facts.put("preserved_target_history",fresh.preservedTargetEvidence());
            facts.put("owned_recent_identity",fresh.retainedRecent().recordedEvidence());
            facts.put("current_owned_tasks_absent",current.tasksAbsent());
            facts.put("target_recents_absent",false);
        }
        facts.put("generation",generation);
        facts.put("target_sha256",target.sha256);facts.put("display_id",display);facts.put("root_task_id",root.id);facts.put("leaf_task_id",leaf.id);
        facts.put("started_elapsed_ms",began);facts.put("finished_elapsed_ms",platform.now());facts.put("deadline_elapsed_ms",deadline);
        facts.put("maximum_census_to_effect_age_ms",1500);facts.put("detached_recent_task_removal_supported",false);
        facts.put("leaf_remove_attempted",leafAttempted);facts.put("root_delete_attempted",rootAttemptedNow);
        facts.put("original_display_release_attempted",releaseAttempted);facts.put("current_tasks_absent",current.tasksAbsent());
        facts.put("current_display_absent",true);facts.put("outside_nonphysical_tasks_unchanged",true);
        facts.put("physical_history_frozen",false);facts.put("physical_device_identity_verified",true);
        facts.put("physical_owned_exclusion_verified",true);facts.put("physical_presentation_changes_observed",handle.physicalPresentationChanged());
        facts.put("original_cleanup_known",cleanupKnown());facts.put("original_identity_unknown",identityUnknown);
        facts.put("original_history",Collections.unmodifiableMap(historical));facts.put("fresh_cleanup_history",fresh.evidence());
        facts.put("business_admission_restored",false);facts.put("old_failure_rewritten",false);facts.put("serialized_tokens_grant_authority",false);
        return new RetainedCleanupProof(this,facts);
    }
    private RetainedSample retainedCleanupSample(RetainedRecentHistory history,List<List<?>> baseline,long deadline,
            RetiredDisplay handle,boolean beforeRelease)throws Exception{
        long began=platform.now();need(began<deadline,"PROFILE_RETAINED_CLEANUP_DEADLINE");
        handle.beginFreshSample(began,Math.min(deadline,began+1500));actual(false);
        ProfileTaskPolicy.Snapshot all=platform.snapshot();List<BackgroundOwnedSingleTask.Task> roots=beforeRelease?
                checked(platform.roots()):Collections.<BackgroundOwnedSingleTask.Task>emptyList();
        boolean rootLive=!roots.isEmpty(),leafLive=false;
        PublicOwnGroupPhysicalFence.OwnedPair owned=null;
        if(rootLive){
            need(roots.size()==1,"PROFILE_RETAINED_FOREIGN_ROOT");BackgroundOwnedSingleTask.Task currentRoot=roots.get(0);
            requireRootIdentity(currentRoot);List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
            need(children.size()<=1,"PROFILE_RETAINED_FOREIGN_CHILD");
            if(!children.isEmpty()){
                BackgroundOwnedSingleTask.Task currentLeaf=children.get(0);
                need(sameTask(leaf,currentLeaf)&&leaf.uid==currentLeaf.uid,"PROFILE_RETAINED_LEAF_TOKEN_CHANGED");
                ProfilePermissionTransient.Proof permission=permissionForOwnedPair(currentRoot,currentLeaf,all);
                if(permission==null){requireRoot(currentRoot,true);requireLeaf(currentLeaf,all);}
                all.requireOnlyOwned(target,display,root.id,leaf.id);leafLive=true;
                owned=PublicOwnGroupPhysicalFence.ownedPair(target,all,currentRoot,currentLeaf,display,permission,platform.now());
            }else{requireRoot(currentRoot,false);all.requireOnlyOwned(target,display,root.id,-1);all.requireDedicatedEmpty(target);
                need(!all.allIds.contains(leaf.id),"PROFILE_RETAINED_LEAF_MOVED");}
        }else{
            all.requireDedicatedEmpty(target);need(!all.allIds.contains(root.id)&&!all.allIds.contains(leaf.id),"PROFILE_RETAINED_TASK_MOVED");
            for(ProfileTaskPolicy.Root row:all.roots)need(row.display!=display,"PROFILE_RETAINED_FOREIGN_DISPLAY_TASK");
        }
        String raw=platform.publicRecentsDump();long observed=platform.now();requireRetainedFresh(began,deadline);
        if(history==null){
            need(beforeRelease&&baseline==null,"PROFILE_RETAINED_HISTORY_START_SCOPE");
            history=publicHistory.beginRetainedCleanup(raw,target,root,leaf,display,observed,owned);
        }else history.observe(raw,observed,owned);
        history.requireProtectedNoLive(all);
        if(!leafLive&&history.retainedRecent()!=null)history.retainedRecent().requireNoLiveLeaf(all);
        List<List<?>> outside=history.outsideTasks(all,root.id);
        need(baseline==null||baseline.equals(outside),"PROFILE_RETAINED_OUTSIDE_TASK_CHANGED");
        Set<Integer> ids=history.observedIds();
        try(RetainedPhysicalRead read=new RetainedPhysicalRead(this,raw,owned,history.retainedRecent(),began,deadline)){
            handle.requireState(beforeRelease,read);requireRetainedFresh(began,deadline);
        }
        return new RetainedSample(rootLive,leafLive,ids.contains(root.id),ids.contains(leaf.id),outside,began,history);
    }
    private void retainedCleanupFinalPair(boolean requireLeafNow,RetainedRecentHistory history,List<List<?>> baseline,long observedStarted,long deadline)throws Exception{
        requireRetainedFresh(observedStarted,deadline);actual(false);
        ProfileTaskPolicy.Snapshot all=platform.snapshot();
        need(baseline.equals(history.outsideTasks(all,root.id)),"PROFILE_RETAINED_FINAL_OUTSIDE_CHANGED");
        history.requireProtectedNoLive(all);
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());need(roots.size()==1,"PROFILE_RETAINED_FINAL_ROOT_MISSING");
        requireRootIdentity(roots.get(0));List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
        if(requireLeafNow){
            need(children.size()==1&&sameTask(leaf,children.get(0))&&leaf.uid==children.get(0).uid,"PROFILE_RETAINED_FINAL_LEAF_CHANGED");
            ProfilePermissionTransient.Proof permission=permissionForOwnedPair(roots.get(0),children.get(0),all);
            if(permission==null){requireRoot(roots.get(0),true);requireLeaf(children.get(0),all);}
            all.requireOnlyOwned(target,display,root.id,leaf.id);
        }else{
            need(children.isEmpty(),"PROFILE_RETAINED_FINAL_ROOT_NOT_EMPTY");requireRoot(roots.get(0),false);
            all.requireDedicatedEmpty(target);all.requireOnlyOwned(target,display,root.id,-1);
        }
        requireRetainedFresh(observedStarted,deadline);
    }
    private void requireRetainedFresh(long observedStarted,long deadline)throws Exception{
        long now=platform.now();need(now>=observedStarted&&now<deadline&&now-observedStarted<1500,"PROFILE_RETAINED_CENSUS_STALE_OR_DEADLINE");
    }
    synchronized boolean ownsRetainedCleanupProof(RetainedCleanupProof proof){return proof!=null&&proof.owner==this&&retainedCleanupClaimed;}
    synchronized void closeRetainedEmptyDisplay(long deadline,RetiredDisplay displayHandle)throws Exception{
        need(!retainedReleaseChecked&&publicHistory!=null&&retiring&&identityUnknown&&!foreignTasks
                &&root!=null&&leaf!=null&&startAccepted&&dispatchMarked&&!rootDeleteAttempted,
                "PROFILE_RETAINED_EMPTY_NOT_ELIGIBLE");
        retainedReleaseChecked=true;
        List<List<?>> protectedFacts=retainedEmptySample(true,deadline,displayHandle);
        platform.pause();
        need(retainedEmptySample(true,deadline,displayHandle).equals(protectedFacts),"PROFILE_RETAINED_LIVE_CHANGED");
        need(platform.now()<deadline,"PROFILE_RETAINED_READ_DEADLINE");
        // No task removal is replayed. The sole authorized effect is the release of this
        // broker's original, verified destroy-content VD after its own empty root was reread.
        displayHandle.releaseOriginalHandle();
        displayHandle.awaitAbsent();
        for(int sample=0;sample<2;sample++){
            platform.pause();
            need(retainedEmptySample(false,deadline,displayHandle).equals(protectedFacts),"PROFILE_RETAINED_POST_CHANGED");
        }
        liveAbsent=true;recentsAbsent=true;cleanupKnown=true;identityUnknown=false;
    }
    private List<List<?>> retainedEmptySample(boolean before,long deadline,RetiredDisplay displayHandle)throws Exception{
        need(platform.now()<deadline,"PROFILE_RETAINED_READ_DEADLINE");
        actual(false);ProfileTaskPolicy.Snapshot all=platform.snapshot();
        all.requireDedicatedEmpty(target);
        need(!all.allIds.contains(leaf.id),"PROFILE_RETAINED_LEAF_LIVE");
        ProfileTaskPolicy.Recents recents=readRecents();requireRecentEmpty(recents);
        Set<Integer> recent=recentIds(recents);
        need(!recent.contains(root.id)&&!recent.contains(leaf.id),"PROFILE_RETAINED_TASK_IN_RECENTS");
        if(before){
            List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
            all.requireOnlyOwned(target,display,root.id,-1);
            need(roots.size()==1,"PROFILE_RETAINED_ROOT_NOT_UNIQUE");
            requireRoot(roots.get(0),false);
            need(checked(platform.children(root.token)).isEmpty(),"PROFILE_RETAINED_ROOT_HAS_CHILD");
        }else{
            need(!all.allIds.contains(root.id),"PROFILE_RETAINED_ROOT_LIVE");
            for(ProfileTaskPolicy.Root row:all.roots)need(row.display!=display,"PROFILE_RETAINED_DISPLAY_TASK");
        }
        displayHandle.requireState(before);
        need(platform.now()<deadline,"PROFILE_RETAINED_READ_DEADLINE");
        return all.excludingRoot(root.id);
    }
    synchronized boolean retainedAbsenceVerified(){return retainedReleaseChecked&&cleanupKnown()&&liveAbsent&&recentsAbsent;}
    public synchronized boolean cleanupKnown(){return cleanupKnown&&!identityUnknown&&!foreignTasks;}
    public synchronized boolean started(){return dispatchMarked;}
    public synchronized Map<String,Object> personalAudit(){return personalAudit;}
    /** Diagnostic readback only; neither serialized identifiers nor these booleans grant authority. */
    public Map<String,Object> lastLeafValidation(){return lastLeafValidation;}
    /** First rejected root sample only. It neither claims a task nor changes any admission rule. */
    public Map<String,Object> firstRootRefusal(){return firstRootRefusal;}
    /** First bounded platform sampling mismatch; it never grants task or input authority. */
    public Map<String,Object> firstPermissionReadMismatch(){return platform.permissionReadMismatchEvidence();}
    public synchronized Map<String,Object> cleanupEvidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.profile-task-cleanup.v1");out.put("generation",generation);out.put("display_id",display);
        out.put("target_sha256",target.sha256);out.put("user_id",target.profile.userId);out.put("user_serial",target.profile.serial);
        out.put("full_uid",target.fullUid);out.put("cleanup_known",cleanupKnown());out.put("live_tasks_absent",liveAbsent);
        out.put("recents_tasks_absent",recentsAbsent);out.put("foreign_tasks_present",foreignTasks);out.put("identity_unknown",identityUnknown);
        List<Map<String,Object>> owned=new ArrayList<Map<String,Object>>();
        if(leaf!=null){
            Map<String,Object> item=new LinkedHashMap<String,Object>();item.put("task_id",leaf.id);item.put("parent_task_id",leaf.parent);
            item.put("task_token_id",leafTokenId);item.put("user_id",leaf.user);item.put("user_serial",target.profile.serial);
            item.put("full_uid",leaf.uid);item.put("live_absent",liveAbsent);item.put("recents_absent",recentsAbsent);owned.add(item);
        }
        out.put("owned_tasks",owned);
        if(normalCleanupPhase!=null)out.put("normal_cleanup_phase",normalCleanupPhase.evidence());
        if(returnedLeafRetirementRead!=null)out.put("returned_leaf_retirement_read",returnedLeafRetirementRead.evidence());
        if(publicHistory!=null){Map<String,Object> history=publicHistory.evidence();out.put("public_foreign_recent_history",history);
            out.put("recents_absence_scope","hepta.public-profile-history-custody.v3".equals(history.get("schema"))
                    ?"owned_target_only_with_preserved_target_dormant_history"
                    :"hepta.public-profile-history-custody.v2".equals(history.get("schema"))
                    ?"owned_target_only_with_unrelated_physical_history_audited":"owned_target_only_with_foreign_history_preserved");}
        return Collections.unmodifiableMap(out);
    }
    public synchronized Map<String,Object> evidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.profile-owned-task.v1");out.put("generation",generation);out.put("request_id",requestId);
        out.put("target_sha256",target.sha256);out.put("display_id",display);out.put("prepared",prepared);
        out.put("dispatch_marked",dispatchMarked);out.put("start_fresh_success",startAccepted);
        out.put("root_create_attempted",rootAttempted);out.put("root_task_id",root==null?null:root.id);
        out.put("leaf_task_id",leaf==null?null:leaf.id);out.put("leaf_token_id",leafTokenId);
        out.put("root_removal_requested",rootRemoved);out.put("leaf_removal_requested",leafRemoved);
        out.put("recents_before_sha256",recentsBeforeSha);out.put("recents_after_sha256",recentsAfterSha);
        out.put("launch_task_id_override",false);out.put("preexisting_task_reparented",false);
        out.put("default_cross_profile_filters_modified",false);out.put("serialized_token_is_authority",false);
        out.put("personal_task_audit",personalAudit);
        out.put("last_leaf_validation",lastLeafValidation);
        out.put("permission_transient",permissionEvidence);
        out.put("permission_first_read_mismatch",firstPermissionReadMismatch());
        if(!initializationChainReadDiagnostics.isEmpty())
            out.put("initialization_chain_read_diagnostics",initializationChainReadDiagnostics);
        if(publicHistory!=null)out.put("public_foreign_recent_history",publicHistory.evidence());
        out.put("cleanup",cleanupEvidence());return Collections.unmodifiableMap(out);
    }
    private ProfileTarget actual(boolean ready)throws Exception{
        ProfileTarget actual=platform.recheck(ready);
        need(target.same(actual),"PROFILE_INSTALLATION_IDENTITY_CHANGED");return actual;
    }
    private void requirePrepared()throws Exception{
        ProfileTaskPolicy.Snapshot global=platform.snapshot();
        global.requireDedicatedEmpty(target);personalAudit=global.personalAudit(target,personal);
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==1,"PROFILE_PREPARED_ROOT_CHANGED");requireRoot(roots.get(0),false);
        need(checked(platform.children(root.token)).isEmpty(),"PROFILE_PREPARED_ROOT_NOT_EMPTY");
        global.requireOnlyOwned(target,display,root.id,-1);
        if(publicHistory!=null)requireRecentEmpty(readRecents());
    }
    private static final class VerifiedPermissionPending extends Exception {
        private static final long serialVersionUID=1L;
        private VerifiedPermissionPending(){}
    }
    private BackgroundOwnedSingleTask.Task observeTree(boolean visible)throws Exception{
        try{return observeTreeSample(visible);}
        catch(VerifiedPermissionPending pending){throw new ProfileTaskPolicy.Refusal("PROFILE_PERMISSION_SETUP_REQUIRED");}
    }
    /** Retry only a typed, identity-stable presentation change while reading init/state.
     * Every retry re-reads the complete graph. The first live pair stays pinned even
     * before the first leaf claim; ordinary window, permission input and cleanup do not retry. */
    private BackgroundOwnedSingleTask.Task observeStateSample(boolean visible,long deadline,String deadlineCode)throws Exception{
        ProfilePermissionTransient.ReadChanged pinned=null;
        for(int attempt=0;attempt<3;attempt++){
            try{return observeTreeSample(visible,pinned);}
            catch(ProfilePermissionTransient.ReadChanged changed){
                if(changed.exitedRoot!=null){
                    // A discarded permission-to-App pair is not a first claim or a proof.
                    // Both samples must retain this coordinator's actual owned capabilities.
                    requireRootIdentity(changed.exitedRoot);requireRootIdentity(changed.root);
                    need(leaf!=null&&sameTask(leaf,changed.exitedLeaf)&&sameTask(leaf,changed.leaf)
                            &&changed.exitedLeaf.uid==target.fullUid&&changed.leaf.uid==target.fullUid,
                            "PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ");
                }
                if(pinned==null)pinned=changed;else pinned.requireAttempt(changed);
                need(attempt<2,changed.code);
                platform.guard();long now=platform.now();
                need(now<deadline&&deadline-now>20,deadlineCode);platform.pause();
                platform.guard();actual(true);need(platform.now()<deadline,deadlineCode);
            }
        }
        throw new AssertionError("bounded state sampling exhausted");
    }
    private BackgroundOwnedSingleTask.Task observeTreeSample(boolean visible)throws Exception{
        return observeTreeSample(visible,null);
    }
    private BackgroundOwnedSingleTask.Task observeTreeSample(boolean visible,ProfilePermissionTransient.ReadChanged pinned)throws Exception{
        ProfileTaskPolicy.Snapshot global=platform.snapshot();personalAudit=global.personalAudit(target,personal);
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==1,"PROFILE_DISPLAY_ROOT_CHANGED");
        if(pinned!=null)pinned.requireRoot(roots.get(0));
        if(ProfilePermissionTransient.COMPONENT.equals(roots.get(0).top)){
            // A verified permission transient can retain ownership, never a business window.
            requireRootIdentity(roots.get(0));
            List<BackgroundOwnedSingleTask.Task> permissionChildren=checked(platform.children(root.token));
            need(permissionChildren.size()==1,"PROFILE_FOREIGN_CHILD_TASK");
            BackgroundOwnedSingleTask.Task candidate=permissionChildren.get(0);
            if(pinned!=null)pinned.requireLeaf(candidate);
            ProfilePermissionTransient.Proof permission=permissionForOwnedPair(roots.get(0),candidate,global);
            requireRootActivity(permission!=null,"permission_root_without_verified_leaf",roots.get(0),candidate);
            if(leaf==null){leaf=candidate;leafTokenId=UUID.randomUUID().toString();}
            else need(sameTask(leaf,candidate),"PROFILE_LEAF_TOKEN_CHANGED");
            global.requireOnlyOwned(target,display,root.id,candidate.id);
            if(publicHistory!=null)requireRecentOnlyOwned(readRecents(roots.get(0),candidate,global,permission),candidate.id);
            throw new VerifiedPermissionPending();
        }
        requireRoot(roots.get(0),true);
        List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
        need(children.size()<=1,"PROFILE_FOREIGN_CHILD_TASK");
        if(children.isEmpty()){
            if(pinned!=null)pinned.requireLeaf(null);
            need(leaf==null,"PROFILE_OWNED_LEAF_DISAPPEARED");
            global.requireOnlyOwned(target,display,root.id,-1);
            if(publicHistory!=null)requireRecentEmpty(readRecents());return null;
        }
        BackgroundOwnedSingleTask.Task candidate=children.get(0);
        if(pinned!=null)pinned.requireLeaf(candidate);
        requireLeaf(candidate,global);
        if(leaf==null){leaf=candidate;leafTokenId=UUID.randomUUID().toString();}
        else need(sameTask(leaf,candidate),"PROFILE_LEAF_TOKEN_CHANGED");
        global.requireOnlyOwned(target,display,root.id,candidate.id);
        if(publicHistory!=null)requireRecentOnlyOwned(readRecents(roots.get(0),candidate,global,null),candidate.id);
        if(visible&&(!candidate.running||!candidate.visible||candidate.activities<1))return null;
        return candidate;
    }
    /** Private read-only wait; no wire/JSON constructor and no task capability. */
    private static final class ReturnedEmptyLeafPending extends Exception {
        private static final long serialVersionUID=1L;
        private ReturnedEmptyLeafPending(){}
    }
    private static boolean emptyRetirementLeaf(BackgroundOwnedSingleTask.Task current){
        return current!=null&&current.activities==0&&current.base==null&&current.top==null
                &&current.topUid==-1&&!current.running&&!current.visible;
    }
    private void awaitReturnedEmptyLeaf(BackgroundOwnedSingleTask.Task currentRoot,
            BackgroundOwnedSingleTask.Task current,ProfileTaskPolicy.Snapshot global)throws Exception{
        if(normalCleanupPhase!=null)normalCleanupPhase.requireReturnedLeafRead(this);
        else{
            need(returnedLeafRetirementRead!=null,"PROFILE_RETURNED_LEAF_READ_REQUIRES_ACTUAL_RETURN");
            returnedLeafRetirementRead.requireReturnedRead(this);
        }
        requireRoot(currentRoot,true);
        need(dispatchMarked&&startAccepted&&retiring&&!identityUnknown&&leaf!=null
                &&emptyRetirementLeaf(current)&&sameTask(leaf,current)
                &&current.id>0&&current.id!=root.id&&!beforeIds.contains(current.id)
                &&current.token!=null&&!Objects.equals(root.token,current.token)
                &&current.display==display&&current.user==target.profile.userId&&current.parent==root.id
                &&current.uid==target.fullUid&&leaf.uid==current.uid
                &&inPackage(current.intentComponent)&&Objects.equals(current.intentComponent,leaf.intentComponent)
                &&inPackage(current.real)&&Objects.equals(current.real,leaf.real)
                &&(current.orig==null||inPackage(current.orig))&&Objects.equals(current.orig,leaf.orig),
                "PROFILE_RETIRE_EMPTY_LEAF_IDENTITY_CHANGED");
        ProfileTaskPolicy.Leaf actual=global.leaves.get(current.id);
        need(actual!=null&&actual.user==current.user&&actual.parent==root.id&&actual.display==display,
                "PROFILE_LEAF_NOT_IN_COMPLETE_GLOBAL_SNAPSHOT");
        global.requireOnlyOwned(target,display,currentRoot.id,current.id);
        requireNormalFresh();
        if(returnedLeafRetirementRead!=null)returnedLeafRetirementRead.discarded(this,"same_owned_empty_taskinfo");
        throw new ReturnedEmptyLeafPending();
    }
    /** Observation only after this owner's original leaf-removal call returned.
     * A surviving live leaf must be joined again to its current Binder pair.
     * A detached or unknown leaf never gains authority from retained task IDs. */
    private ProfileTaskPolicy.Recents readRetirementRecents(ProfileTaskPolicy.Snapshot global)throws Exception{
        if(publicHistory==null)return platform.recents();
        need(global!=null,"PROFILE_RETIRE_READ_GLOBAL_REQUIRED");
        if(leaf==null||!global.allIds.contains(leaf.id))return readRecents();
        need(retiring&&!identityUnknown&&root!=null&&leafRemoveAttempted&&leafRemoved,
                "PROFILE_RETIRE_READ_OWNER_UNAVAILABLE");
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==1,"PROFILE_RETIRE_READ_ROOT_MISSING");
        BackgroundOwnedSingleTask.Task currentRoot=roots.get(0);requireRootIdentity(currentRoot);
        List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
        if(children.isEmpty()&&(normalCleanupPhase!=null||returnedLeafRetirementRead!=null)){
            // The earlier global snapshot may precede asynchronous leaf disappearance.
            // Discard the whole sample only after this object's actual returned call.
            if(normalCleanupPhase!=null)normalCleanupPhase.requireReturnedLeafRead(this);
            else returnedLeafRetirementRead.requireReturnedRead(this);
            requireRoot(currentRoot,true);
            global.requireOnlyOwned(target,display,currentRoot.id,leaf.id);
            requireNormalFresh();
            if(returnedLeafRetirementRead!=null)returnedLeafRetirementRead.discarded(this,"global_leaf_precedes_empty_children");
            throw new ReturnedEmptyLeafPending();
        }
        need(children.size()==1,"PROFILE_RETIRE_READ_LEAF_MISSING");
        BackgroundOwnedSingleTask.Task currentLeaf=children.get(0);
        need(sameTask(leaf,currentLeaf),"PROFILE_LEAF_TOKEN_CHANGED");
        if((normalCleanupPhase!=null||returnedLeafRetirementRead!=null)&&emptyRetirementLeaf(currentLeaf))
            awaitReturnedEmptyLeaf(currentRoot,currentLeaf,global);
        ProfilePermissionTransient.Proof permission=permissionForOwnedPair(currentRoot,currentLeaf,global);
        if(permission==null){requireRoot(currentRoot,true);requireLeaf(currentLeaf,global);}
        global.requireOnlyOwned(target,display,currentRoot.id,currentLeaf.id);
        ProfileTaskPolicy.Recents recent=readRecents(currentRoot,currentLeaf,global,permission);
        if(permission!=null)permission.requireMatches(target,currentRoot,currentLeaf,platform.now());
        return recent;
    }
    private ProfileTaskPolicy.Recents readRecents()throws Exception{
        if(publicHistory==null)return platform.recents();
        if(publicHistory.requiresCurrentRead()){
            long began=platform.now(),deadline=platform.publicHistoryDeadline();
            ProfileTaskPolicy.Snapshot global=platform.snapshot();String raw=platform.publicRecentsDump();
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
                publicHistory.observeCurrentParsed(raw,parsed,target,root,leaf,global,null,display,
                        began,deadline,platform::now,false);return parsed.result();
            }
        }
        String raw=platform.publicRecentsDump();
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
            publicHistory.observeParsed(raw,parsed,target,root,leaf,display,platform.now());return parsed.result();
        }
    }
    private ProfileTaskPolicy.Recents readRecents(BackgroundOwnedSingleTask.Task currentRoot,
            BackgroundOwnedSingleTask.Task currentLeaf,ProfileTaskPolicy.Snapshot global,
            ProfilePermissionTransient.Proof permission)throws Exception{
        if(publicHistory==null)return platform.recents();
        if(publicHistory.requiresCurrentRead()){
            long began=platform.now(),deadline=platform.publicHistoryDeadline();
            ProfileTaskPolicy.Snapshot current=platform.snapshot();String raw=platform.publicRecentsDump();
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
                publicHistory.observeCurrentParsed(raw,parsed,target,currentRoot,currentLeaf,current,permission,display,
                        began,deadline,platform::now,initializationRecentProbe);return parsed.result();
            }
        }
        String raw=platform.publicRecentsDump();
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
            if(initializationRecentProbe)
                publicHistory.observeInitializationOwnedParsed(raw,parsed,target,currentRoot,currentLeaf,global,permission,display,platform.now());
            else publicHistory.observeOwnedParsed(raw,parsed,target,currentRoot,currentLeaf,global,permission,display,platform.now());
            return parsed.result();
        }
    }
    /** The reader supplies an entire new physical observation, not an old raw
     * string or an input operation. Both history and physical initialization
     * share this owner's existing one-resample lifetime budget. */
    interface PublicInitializationRead<T>{T read()throws Exception;}
    synchronized <T> T readPublicInitializationWithChainRetry(ProfileTarget expected,int expectedDisplay,
            PublicInitializationRead<T> read,long deadline)throws Exception{
        return readPublicInitializationWithChainRetry(expected,expectedDisplay,read,deadline,false);
    }
    synchronized <T> T readPublicInitializationWithChainRetry(ProfileTarget expected,int expectedDisplay,
            PublicInitializationRead<T> read,long deadline,boolean permissionExitRetryAllowed)throws Exception{
        need(publicHistory!=null&&read!=null&&target.same(expected)&&display==expectedDisplay&&display>1
                &&prepared&&dispatchMarked&&startAccepted&&!retiring&&!identityUnknown&&root!=null&&leaf!=null
                &&initializationChainRetry==null&&initializationPermissionRetry==null&&!initializationRecentProbe,
                "PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED");
        platform.guard();actual(true);need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        try{return read.read();}
        catch(PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged changed){
            requireInitializationChainPair(changed,changed.root,changed.leaf);
            long observed=platform.now();
            recordInitializationChainRead(changed,observed,deadline,"REJECTED",false);
            need(!initializationRecentResampleUsed,"PROFILE_INITIALIZATION_RESAMPLE_EXHAUSTED");
            // A consumed budget remains consumed even if the replacement fails.
            initializationRecentResampleUsed=true;initializationChainRetry=changed;
            try{
                platform.guard();actual(true);long now=platform.now();
                need(now>=observed&&now<deadline&&deadline-now>20,"PROFILE_PERMISSION_READ_DEADLINE");
                recordInitializationChainRead(changed,observed,deadline,"RESAMPLE_REQUESTED",false);
                platform.pause();platform.guard();actual(true);
                need(platform.now()>=now&&platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
                // There is no catch around this second full read.
                T result=read.read();
                platform.guard();actual(true);need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
                recordInitializationChainRead(changed,observed,deadline,"REPLACEMENT_COMPLETE",true);
                return result;
            }finally{
                if(!Boolean.TRUE.equals(initializationChainReadDiagnostics.get("replacement_complete")))
                    recordInitializationChainRead(changed,observed,deadline,"REPLACEMENT_REFUSED",false);
                initializationChainRetry=null;
            }
        }catch(ProfilePermissionTransient.ReadChanged changed){
            if(!permissionExitRetryAllowed)throw changed;
            // Only the broker's existing APP_READY prepare_state gate opts in.
            // The reader completed its final topology/clock guards before this
            // typed signal; none of its raw observations may be reused.
            ProfilePermissionTransient.ReadChanged pinned=changed.readyConfirmationExit(target);
            requireRootIdentity(pinned.exitedRoot);requireRootIdentity(pinned.root);
            need(leaf!=null&&sameTask(leaf,pinned.exitedLeaf)&&sameTask(leaf,pinned.leaf)
                    &&pinned.exitedLeaf.uid==target.fullUid&&pinned.leaf.uid==target.fullUid,
                    "PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ");
            need(!initializationRecentResampleUsed,"PROFILE_INITIALIZATION_RESAMPLE_EXHAUSTED");
            initializationRecentResampleUsed=true;initializationPermissionRetry=pinned;
            try{
                platform.guard();actual(true);long now=platform.now();
                need(now<deadline&&deadline-now>20,"PROFILE_PERMISSION_READ_DEADLINE");
                platform.pause();platform.guard();actual(true);
                need(platform.now()>=now&&platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
                // The callback starts a new complete framework/windows/recents
                // read. There is no catch or second retry around this call.
                T result=read.read();
                platform.guard();actual(true);need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
                return result;
            }finally{initializationPermissionRetry=null;}
        }
    }
    private void requireInitializationChainPair(PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged changed,
            BackgroundOwnedSingleTask.Task currentRoot,BackgroundOwnedSingleTask.Task currentLeaf)throws Exception{
        need(changed!=null&&root!=null&&leaf!=null,"PROFILE_INITIALIZATION_CHAIN_IDENTITY");
        requireRootIdentity(changed.root);requireRootIdentity(currentRoot);
        // Launch cookies belong to the activity admission, not to the retained task.
        // Android may remove them while the same owned task finishes its splash activity.
        // Both root samples still require our root cookie; both leaf samples must keep
        // the retained actual token, complete task tuple and installed target UID.
        need(sameTask(root,changed.root)&&root.uid==changed.root.uid&&sameTask(changed.root,currentRoot)
                &&changed.root.uid==currentRoot.uid
                &&sameTask(leaf,changed.leaf)&&changed.leaf.uid==target.fullUid
                &&sameTask(changed.leaf,currentLeaf)&&currentLeaf.uid==target.fullUid,
                "PROFILE_INITIALIZATION_CHAIN_IDENTITY");
    }
    private void recordInitializationChainRead(PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged changed,
            long observed,long deadline,String stage,boolean complete){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.profile-initialization-chain-read.v1");
        out.put("first_rejected_sample",initializationChainReadDiagnostics.isEmpty()?changed.facts:
                initializationChainReadDiagnostics.get("first_rejected_sample"));
        out.put("first_observed_elapsed_ms",initializationChainReadDiagnostics.isEmpty()?observed:
                initializationChainReadDiagnostics.get("first_observed_elapsed_ms"));
        out.put("original_deadline_elapsed_ms",initializationChainReadDiagnostics.isEmpty()?deadline:
                initializationChainReadDiagnostics.get("original_deadline_elapsed_ms"));
        out.put("stage",stage);out.put("lifetime_resample_budget_used",initializationRecentResampleUsed);
        out.put("replacement_complete",complete);out.put("discarded_sample_accepted",false);
        out.put("serialized_evidence_is_authority",false);out.put("allows_input_or_cleanup",false);
        initializationChainReadDiagnostics=Collections.unmodifiableMap(out);
    }
    /** Observation-only callback over this owner's freshly revalidated live pair.
     * It cannot be reconstructed from a task ID, wire, or historical cleanup receipt. */
    interface PublicInitializationAudit {
        Map<Integer,String> read(ProfileTaskPolicy.Snapshot global,BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf,ProfilePermissionTransient.Proof permission,long observed)throws Exception;
    }
    synchronized Map<Integer,String> readPublicInitializationAudit(ProfileTarget expected,int expectedDisplay,
            PublicInitializationAudit audit,long deadline)throws Exception{
        need(publicHistory!=null&&audit!=null&&target.same(expected)&&display==expectedDisplay&&display>1
                &&prepared&&dispatchMarked&&startAccepted&&!retiring&&!identityUnknown&&root!=null&&leaf!=null,
                "PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED");
        long began=platform.now();need(began<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        platform.guard();actual(true);
        ProfileTaskPolicy.Snapshot global=platform.snapshot();
        List<BackgroundOwnedSingleTask.Task> roots=checked(platform.roots());
        need(roots.size()==1,"PROFILE_DISPLAY_ROOT_CHANGED");
        BackgroundOwnedSingleTask.Task currentRoot=roots.get(0);requireRootIdentity(currentRoot);
        List<BackgroundOwnedSingleTask.Task> children=checked(platform.children(root.token));
        need(children.size()==1,"PROFILE_FOREIGN_CHILD_TASK");
        BackgroundOwnedSingleTask.Task currentLeaf=children.get(0);
        need(sameTask(leaf,currentLeaf)&&leaf.uid==currentLeaf.uid,"PROFILE_LEAF_TOKEN_CHANGED");
        if(initializationChainRetry!=null)requireInitializationChainPair(initializationChainRetry,currentRoot,currentLeaf);
        if(initializationPermissionRetry!=null){
            initializationPermissionRetry.requireRoot(currentRoot);initializationPermissionRetry.requireLeaf(currentLeaf);
        }
        ProfilePermissionTransient.Proof permission=permissionForOwnedPair(currentRoot,currentLeaf,global);
        if(permission==null){requireRoot(currentRoot,true);requireLeaf(currentLeaf,global);}
        global.requireOnlyOwned(target,display,currentRoot.id,currentLeaf.id);
        long observed=platform.now();need(observed>=began&&observed<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        Map<Integer,String> result=null;
        PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged deferred=null;
        try{result=audit.read(global,currentRoot,currentLeaf,permission,observed);}
        catch(PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged changed){
            need(changed.root==currentRoot&&changed.leaf==currentLeaf,"PROFILE_INITIALIZATION_CHAIN_SAMPLE_DIFFERENT");
            deferred=changed;
        }
        platform.guard();actual(true);
        need(platform.now()>=observed&&platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        if(deferred!=null)throw deferred;
        return result;
    }
    /** One read-only resample before a preparation response. The caller still
     * holds the original authenticated request and has issued no input authority.
     * A rejected sample is never committed, replayed, or used for cleanup. */
    public synchronized void verifyPublicInitializationRecentHistory(long deadline)throws Exception{
        need(publicHistory!=null&&prepared&&dispatchMarked&&startAccepted&&!retiring&&!identityUnknown
                &&root!=null&&leaf!=null&&!initializationRecentProbe,"PROFILE_INITIALIZATION_LIVE_OWNER_REQUIRED");
        platform.guard();actual(true);
        need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        try{
            initializationRecentProbe=!initializationRecentResampleUsed;
            try{verifyPublicRecentHistory();}
            catch(InitializationRecentReadChanged changed){
                initializationRecentProbe=false;initializationRecentResampleUsed=true;
                requireRootIdentity(changed.root);
                need(leaf!=null&&sameTask(leaf,changed.leaf)&&changed.leaf.uid==target.fullUid,
                        "PROFILE_INITIALIZATION_RECENT_LEAF_CHANGED");
                platform.guard();actual(true);long now=platform.now();
                need(now<deadline&&deadline-now>20,"PROFILE_PERMISSION_READ_DEADLINE");
                platform.pause();platform.guard();actual(true);
                need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
                // No second exception is caught: the new graph and new raw census
                // pass the unchanged strict history path, or its failure is latched.
                verifyPublicRecentHistory();
            }catch(ProfilePermissionTransient.ReadChanged changed){
                // The response may straddle an owned permission-to-target exit.
                // The rejected pair grants no proof; use the existing exact exit
                // classification and the same lifetime resample budget as history.
                ProfilePermissionTransient.ReadChanged pinned=changed.readyConfirmationExit(target);
                need(!initializationRecentResampleUsed,"PROFILE_INITIALIZATION_RESAMPLE_EXHAUSTED");
                initializationRecentProbe=false;initializationRecentResampleUsed=true;
                requireRootIdentity(pinned.exitedRoot);requireRootIdentity(pinned.root);
                need(leaf!=null&&sameTask(leaf,pinned.exitedLeaf)&&sameTask(leaf,pinned.leaf)
                        &&pinned.exitedLeaf.uid==target.fullUid&&pinned.leaf.uid==target.fullUid,
                        "PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ");
                platform.guard();actual(true);long now=platform.now();
                need(now<deadline&&deadline-now>20,"PROFILE_PERMISSION_READ_DEADLINE");
                platform.pause();platform.guard();actual(true);
                need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
                // A single new complete graph must match the after-pair before
                // strict global/leaf/history checks. No replacement is retried.
                observeTreeSample(false,pinned);
            }
            platform.guard();actual(true);need(platform.now()<deadline,"PROFILE_PERMISSION_READ_DEADLINE");
        }finally{initializationRecentProbe=false;}
    }
    public synchronized void verifyPublicRecentHistory()throws Exception{
        if(publicHistory==null)return;
        if(root==null||leaf==null){readRecents();return;}
        // Broker responses have no current pair to carry: re-read the unchanged
        // complete owner validators. A permission observation is read-only only.
        try{observeTreeSample(false);}catch(VerifiedPermissionPending observed){/* History was fully checked above. */}
    }
    private Set<Integer> recentIds(ProfileTaskPolicy.Recents recent){return publicHistory==null?recent.ids:publicHistory.observedIds();}
    private void requireRecentEmpty(ProfileTaskPolicy.Recents recent)throws Exception{
        if(publicHistory==null)recent.requireDedicatedEmpty(target);
        else need(leaf==null||!publicHistory.observedIds().contains(leaf.id),"PUBLIC_HISTORY_OWNED_TARGET_RECENT_REMAINS");
    }
    private void requireRecentOnlyOwned(ProfileTaskPolicy.Recents recent,int id)throws Exception{
        if(publicHistory==null)recent.requireOnlyOwned(target,id);
        else need(id<0||leaf!=null&&leaf.id==id,"PUBLIC_HISTORY_OWNED_TARGET_UNBOUND");
    }
    private void requireRoot(BackgroundOwnedSingleTask.Task current,boolean mayHaveActivities)throws Exception{
        requireRootIdentity(current);
        if(!mayHaveActivities)need(current.activities==0&&!current.running&&!current.visible
                &&current.base==null&&current.top==null&&current.topUid==-1,"PROFILE_ROOT_NOT_EMPTY");
        else requireRootActivity((current.base==null||inPackage(current.base))&&(current.top==null||inPackage(current.top))
                &&(current.topUid==-1||current.topUid==target.fullUid),"root_activity",current,null);
    }
    private void requireRootActivity(boolean allowed,String phase,BackgroundOwnedSingleTask.Task current,
            BackgroundOwnedSingleTask.Task candidate)throws Exception{
        if(!allowed&&firstRootRefusal.isEmpty()){
            Map<String,Object> detail=new LinkedHashMap<String,Object>();
            detail.put("schema","hepta.profile-first-root-refusal.v1");detail.put("phase",phase);
            detail.put("refusal_code","PROFILE_ROOT_FOREIGN_ACTIVITY");
            detail.put("generation",generation);detail.put("request_id",requestId);
            detail.put("target_sha256",target.sha256);detail.put("expected_display_id",display);
            detail.put("expected_target_user_id",target.profile.userId);detail.put("expected_target_full_uid",target.fullUid);
            detail.put("serialized_evidence_is_authority",false);detail.put("allows_input_or_model_resumption",false);
            try{
                detail.put("observed_elapsed_ms",platform.now());detail.put("during_retirement",retiring);
                detail.put("root",rootRefusalTask(current,root));
                detail.put("candidate_read_in_this_path",candidate!=null);
                detail.put("candidate",rootRefusalTask(candidate,leaf));
                detail.put("retained_leaf",rootRefusalTask(leaf,leaf));
                detail.put("retained_leaf_is_current_sample",false);
                detail.put("prior_leaf_validation",lastLeafValidation);
                Map<String,Object> checks=new LinkedHashMap<String,Object>();
                checks.put("root_base_package_or_null",current!=null&&(current.base==null||inPackage(current.base)));
                checks.put("root_top_package_or_null",current!=null&&(current.top==null||inPackage(current.top)));
                checks.put("root_top_uid_target_or_absent",current!=null&&(current.topUid==-1||current.topUid==target.fullUid));
                checks.put("root_top_is_permission_component",current!=null&&ProfilePermissionTransient.COMPONENT.equals(current.top));
                checks.put("candidate_top_is_permission_component",candidate!=null&&ProfilePermissionTransient.COMPONENT.equals(candidate.top));
                checks.put("root_and_candidate_top_uid_equal",current!=null&&candidate!=null&&current.topUid==candidate.topUid);
                checks.put("candidate_top_uid_is_target_user",candidate!=null&&candidate.topUid/100000==target.profile.userId);
                detail.put("checks",Collections.unmodifiableMap(checks));detail.put("diagnostic_capture_complete",true);
            }catch(RuntimeException unavailable){
                // Diagnostic failure must not replace the original refusal or obstruct owned cleanup.
                detail.put("diagnostic_capture_complete",false);
                detail.put("diagnostic_failure_type",unavailable.getClass().getName());
            }
            firstRootRefusal=Collections.unmodifiableMap(detail);
        }
        need(allowed,"PROFILE_ROOT_FOREIGN_ACTIVITY");
    }
    private Map<String,Object> rootRefusalTask(BackgroundOwnedSingleTask.Task current,
            BackgroundOwnedSingleTask.Task retained){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("present",current!=null);
        if(current==null)return Collections.unmodifiableMap(out);
        out.put("task_id",current.id);out.put("parent_task_id",current.parent);out.put("display_id",current.display);
        out.put("user_id",current.user);out.put("effective_uid",current.uid);out.put("top_activity_info_uid",current.topUid);
        out.put("num_activities",current.activities);out.put("running",current.running);out.put("visible",current.visible);
        out.put("actual_token_present",current.token!=null);out.put("retained_present",retained!=null);
        out.put("actual_token_equal_to_retained",retained!=null&&Objects.equals(retained.token,current.token));
        out.put("retained_identity_matches",retained!=null&&sameTask(retained,current)&&retained.uid==current.uid);
        out.put("root_cookie_present",current.cookies.contains(rootCookie));
        out.put("launch_cookie_present",current.cookies.contains(launchCookie));out.put("cookie_count",current.cookies.size());
        Map<String,Object> components=new LinkedHashMap<String,Object>();
        String[] names={"intent","base","top","real","orig"};
        String[] values={current.intentComponent,current.base,current.top,current.real,current.orig};
        for(int i=0;i<names.length;i++){
            String value=values[i];Map<String,Object> component=new LinkedHashMap<String,Object>();
            component.put("present",value!=null);component.put("utf16_length",value==null?0:value.length());
            component.put("truncated",value!=null&&value.length()>512);
            component.put("value",value==null?"":value.substring(0,Math.min(value.length(),512)));
            components.put(names[i],Collections.unmodifiableMap(component));
        }
        out.put("components",Collections.unmodifiableMap(components));out.put("serialized_token_is_authority",false);
        return Collections.unmodifiableMap(out);
    }
    private void requireRootIdentity(BackgroundOwnedSingleTask.Task current)throws Exception{
        need(current!=null&&current.id>0&&current.token!=null&&current.display==display&&current.user==0
                &&current.parent==-1&&current.cookies.contains(rootCookie)&&current.intentComponent==null
                &&current.real==null&&current.orig==null,"PROFILE_ROOT_IDENTITY_CHANGED");
        if(root!=null)need(sameTask(root,current)&&root.uid==current.uid,"PROFILE_ROOT_TOKEN_CHANGED");
    }
    private void requireLeaf(BackgroundOwnedSingleTask.Task current,ProfileTaskPolicy.Snapshot global)throws Exception{
        requireLeaf(current,global,null,null);
    }
    private void requireLeaf(BackgroundOwnedSingleTask.Task current,ProfileTaskPolicy.Snapshot global,
            BackgroundOwnedSingleTask.Task currentRoot,ProfilePermissionTransient.Proof permission)throws Exception{
        // Typed fresh proof is the sole exception for a permission top; every stable identity
        // and retained-Binder rule below is the upstream validator, including its diagnostics.
        if(permission!=null)permission.requireMatches(target,currentRoot,current,platform.now());
        final boolean retained=leaf!=null;
        final boolean cookiePresent=current!=null&&current.cookies.contains(launchCookie);
        Map<String,Boolean> checks=new LinkedHashMap<String,Boolean>();
        checks.put("dispatch_marked",dispatchMarked);
        checks.put("task_info_present",current!=null);
        checks.put("task_id_positive",current!=null&&current.id>0);
        checks.put("task_id_differs_from_root",current!=null&&current.id!=root.id);
        checks.put("task_id_absent_before_launch",current!=null&&!beforeIds.contains(current.id));
        checks.put("actual_task_token_present",current!=null&&current.token!=null);
        checks.put("actual_task_token_differs_from_root",current!=null&&current.token!=null&&!root.token.equals(current.token));
        checks.put("display_matches",current!=null&&current.display==display);
        checks.put("user_matches",current!=null&&current.user==target.profile.userId);
        checks.put("parent_matches",current!=null&&current.parent==root.id);
        checks.put("full_uid_matches",current!=null&&current.uid==target.fullUid);
        checks.put("top_activity_info_uid_matches",current!=null&&current.topUid==target.fullUid);
        // Activity launch cookies are admission proof, not a durable Task identity. Once claimed,
        // only the retained actual token and exact task tuple can authorize another observation.
        // The retained leaf is never cleared or replaced, including after disappearance/refusal.
        checks.put("first_claim_launch_cookie",retained||cookiePresent);
        checks.put("intent_package_matches",current!=null&&inPackage(current.intentComponent));
        checks.put("base_package_matches",current!=null&&inPackage(current.base));
        checks.put("top_package_matches",current!=null&&inPackage(current.top));
        checks.put("real_package_matches",current!=null&&inPackage(current.real));
        checks.put("orig_package_matches",current!=null&&(current.orig==null||inPackage(current.orig)));
        boolean identity=true;
        for(Map.Entry<String,Boolean> check:checks.entrySet()){
            boolean provedPermissionTop=permission!=null&&("top_activity_info_uid_matches".equals(check.getKey())
                    ||"top_package_matches".equals(check.getKey()));
            if(!provedPermissionTop)identity&=check.getValue();
        }
        boolean retainedIdentity=!retained||sameTask(leaf,current);
        ProfileTaskPolicy.Leaf actual=global.leaves.get(current==null?-1:current.id);
        boolean complete=actual!=null&&current!=null&&actual.user==current.user
                &&actual.parent==root.id&&actual.display==display;
        String refusal=!identity?"PROFILE_NEW_LEAF_NOT_PROVEN":!retainedIdentity?"PROFILE_LEAF_TOKEN_CHANGED"
                :!complete?"PROFILE_LEAF_NOT_IN_COMPLETE_GLOBAL_SNAPSHOT":null;
        Map<String,Object> detail=new LinkedHashMap<String,Object>();
        detail.put("schema","hepta.profile-leaf-validation.v1");detail.put("observed_elapsed_ms",platform.now());
        detail.put("phase",retained?"retained_leaf":"first_claim");detail.put("valid",refusal==null);
        detail.put("refusal_code",refusal);detail.put("launch_cookie_present",cookiePresent);
        detail.put("retained_task_id",retained?leaf.id:null);
        detail.put("actual_task_token_equal_to_retained",retained&&current!=null?Objects.equals(leaf.token,current.token):null);
        detail.put("retained_task_identity_matches",retained?retainedIdentity:null);
        detail.put("complete_global_leaf_matches",complete);detail.put("checks",Collections.unmodifiableMap(checks));
        detail.put("observed_task_id",current==null?null:current.id);
        detail.put("observed_parent_id",current==null?null:current.parent);
        detail.put("observed_display_id",current==null?null:current.display);
        detail.put("observed_user_id",current==null?null:current.user);
        detail.put("observed_full_uid",current==null?null:current.uid);
        detail.put("observed_top_activity_info_uid",current==null?null:current.topUid);
        detail.put("serialized_token_is_authority",false);
        if(permission!=null){
            // Keep the actual target-top check values false; this is cleanup ownership only.
            detail.put("permission_transient_verified",true);detail.put("business_observation_allowed",false);
            detail.put("permission_input_allowed",false);detail.put("retirement_only",true);
        }
        lastLeafValidation=Collections.unmodifiableMap(detail);
        need(refusal==null,refusal);
    }
    private void requirePermissionLeafIdentity(BackgroundOwnedSingleTask.Task current,
            ProfileTaskPolicy.Snapshot global)throws Exception{
        // Read-only proof admission. A first claim still needs its own launch cookie; an
        // already retained leaf uses its exact actual Binder/tuple and is never re-claimed.
        need(dispatchMarked&&current!=null&&current.id>0&&current.id!=root.id&&!beforeIds.contains(current.id)
                &&current.token!=null&&!root.token.equals(current.token)&&current.display==display
                &&current.user==target.profile.userId&&current.parent==root.id&&current.uid==target.fullUid
                &&(leaf!=null||current.cookies.contains(launchCookie))
                &&inPackage(current.intentComponent)&&inPackage(current.base)
                &&inPackage(current.real)&&(current.orig==null||inPackage(current.orig)),"PROFILE_NEW_LEAF_NOT_PROVEN");
        if(leaf!=null)need(sameTask(leaf,current),"PROFILE_LEAF_TOKEN_CHANGED");
        ProfileTaskPolicy.Leaf actual=global.leaves.get(current.id);
        need(actual!=null&&actual.user==current.user&&actual.parent==root.id&&actual.display==display,
                "PROFILE_LEAF_NOT_IN_COMPLETE_GLOBAL_SNAPSHOT");
    }
    private ProfilePermissionTransient.Proof permissionForOwnedPair(BackgroundOwnedSingleTask.Task currentRoot,
            BackgroundOwnedSingleTask.Task candidate,ProfileTaskPolicy.Snapshot global)throws Exception{
        // A lone foreign leaf top remains an ordinary upstream refusal, including its error code.
        if(!ProfilePermissionTransient.COMPONENT.equals(currentRoot.top)
                ||!ProfilePermissionTransient.COMPONENT.equals(candidate.top))return null;
        requireRootIdentity(currentRoot);requirePermissionLeafIdentity(candidate,global);
        requireRootActivity((currentRoot.base==null||inPackage(currentRoot.base))
                &&currentRoot.topUid==candidate.topUid&&candidate.topUid/100000==target.profile.userId,
                "permission_pair",currentRoot,candidate);
        global.requireOnlyOwned(target,display,root.id,candidate.id);
        ProfilePermissionTransient.Proof proof=platform.permissionTransient(currentRoot,candidate);
        need(proof!=null,"PROFILE_PERMISSION_PROOF_UNAVAILABLE");
        requireLeaf(candidate,global,currentRoot,proof);
        permissionEvidence=proof.evidence();return proof;
    }
    private static List<BackgroundOwnedSingleTask.Task> checked(List<BackgroundOwnedSingleTask.Task> rows)throws Exception{
        need(rows!=null&&rows.size()<=2048,"PROFILE_TASK_QUERY_INCOMPLETE");
        Set<Integer> ids=new HashSet<Integer>();Set<Object> tokens=new HashSet<Object>();
        for(BackgroundOwnedSingleTask.Task row:rows)need(row!=null&&row.id>0&&row.token!=null
                &&row.activities>=0&&row.activities<=2048&&ids.add(row.id)&&tokens.add(row.token),"PROFILE_TASK_QUERY_INVALID");
        return rows;
    }
    private static boolean sameTask(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
        return a!=null&&b!=null&&a.id==b.id&&a.user==b.user&&a.parent==b.parent&&a.display==b.display&&Objects.equals(a.token,b.token);
    }
    private boolean inPackage(String component){return component!=null&&component.startsWith(target.packageName+"/");}
    private static void need(boolean value,String reason)throws ProfileTaskPolicy.Refusal{ProfileTaskPolicy.need(value,reason);}
}
