package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.Platform;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.Task;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.RecentTasks;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A bounded owner of two newly-created organizer containers and one normal app leaf.
 * Fixed user-0 WebHelper branch. The existing Android organizer supplies real
 * TaskInfo/token/cookie observations. Host doubles do not establish Android capability.
 * The existing Xiaomi and other standard/document policies are unchanged.
 */
public final class WebHelperOwnedTask {
    public static final String PACKAGE = "org.trillionnium.hepta.webhelper";
    public static final String COMPONENT = PACKAGE + "/org.trillionnium.hepta.webhelper.PageActivity";
    public static final String SCHEMA = "hepta.webhelper-owned-task.v1";
    private static final int FLAGS = BackgroundOwnedTaskPolicy.NEW_TASK | BackgroundOwnedTaskPolicy.MULTIPLE_TASK;
    private static final int FORBIDDEN_MANIFEST_FLAGS = 0x0040 | 0x1000;
    public static final int MAX_DUMP_BYTES = 1024 * 1024;

    public static final class Refusal extends Exception {
        private static final long serialVersionUID=1L;
        public final String code;
        Refusal(String code) { super(code); this.code=code; }
    }

    public static boolean eligible(BackgroundOwnedTaskPolicy.Activity a, int flags) {
        return a != null && PACKAGE.equals(a.packageName) && COMPONENT.equals(a.component)
            && a.uid >= 10000 && a.uid < 100000 && a.launchMode == 0 && a.documentLaunchMode == 0
            && a.enabled && a.applicationEnabled && a.exported && a.targetActivity == null
            && (a.permission == null || a.permission.length() == 0)
            && (a.manifestFlags & FORBIDDEN_MANIFEST_FLAGS) == 0 && flags == FLAGS;
    }

    private final Platform platform;
    private final String generation, requestId;
    private final int display, uid;
    private final Object rootCookie, anchorCookie, launchCookie;
    private final Set<Integer> beforeIds = new LinkedHashSet<Integer>();
    private Task root, anchor, leaf;
    private boolean rootCreateAttempted, anchorCreateAttempted, prepared, dispatchMarked;
    private boolean frameworkAccepted, ownershipVerified, removalAttempted, leafRemovalRequested;
    private boolean anchorRemovalRequested, rootRemovalRequested, cleanupVerified, identityUnknown;
    private boolean leafAlreadyAbsentVerified;
    private String activitiesSha, recentsBeforeSha, recentsAfterSha;
    private int activitiesBytes, recentsBeforeBytes, recentsAfterBytes, recentsBeforeCount;

    public WebHelperOwnedTask(Platform platform, String generation, String requestId,
                                    int display, BackgroundOwnedTaskPolicy.Activity activity, int flags)
            throws Refusal {
        String uuid="[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
        need(platform != null && generation != null && generation.matches(uuid)
            && requestId != null && requestId.matches(uuid) && display > 1
            && eligible(activity, flags), "OWNED_TASK_ACTIVITY_NOT_ELIGIBLE");
        this.platform=platform; this.generation=generation; this.requestId=requestId;
        this.display=display; this.uid=activity.uid;
        rootCookie=platform.newCookie(); anchorCookie=platform.newCookie(); launchCookie=platform.newCookie();
        need(rootCookie != null && anchorCookie != null && launchCookie != null
            && rootCookie != anchorCookie && rootCookie != launchCookie && anchorCookie != launchCookie,
            "OWNED_TASK_COOKIE_INVALID");
    }

    public void prepare() throws Exception {
        need(!rootCreateAttempted && !prepared, "OWNED_TASK_CREATE_ALREADY_ATTEMPTED");
        platform.guard();
        String activities=platform.activitiesDump();
        validateDump(activities, "ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)");
        need(Pattern.compile("^  TaskOrganizerController:$",Pattern.MULTILINE).matcher(activities).find()
            && Pattern.compile("^  SleepTokens=.+$",Pattern.MULTILINE).matcher(activities).find(),
            "ACTIVITIES_DUMP_TAIL_INCOMPLETE");
        RecentTasks recents=RecentTasks.parse(platform.recentsDump());
        need(!packageMentioned(activities) && !packageMentioned(recents.text), "APP_ALREADY_HAS_TASK");
        activitiesSha=sha(activities); activitiesBytes=bytes(activities);
        recentsBeforeSha=recents.sha256; recentsBeforeBytes=recents.bytes; recentsBeforeCount=recents.ids.size();
        beforeIds.addAll(platform.liveTaskIds()); beforeIds.addAll(recents.ids);
        need(checked(platform.roots()).isEmpty(), "OWNED_DISPLAY_NOT_EMPTY");
        platform.guard();
        rootCreateAttempted=true;
        platform.createRoot(rootCookie);
        root=createdRoot(rootCookie, checked(platform.roots()), 1);
        need(checked(platform.children(root.token)).isEmpty(), "OWNED_ROOT_NOT_LEAF_EMPTY");
        platform.guard();
        anchorCreateAttempted=true;
        platform.createRoot(anchorCookie);
        List<Task> roots=checked(platform.roots());
        sameRoot(findToken(roots, root.token), false);
        anchor=createdRoot(anchorCookie, roots, 2);
        need(anchor.id != root.id && !Objects.equals(anchor.token, root.token), "OWNED_CONTAINER_COLLISION");
        need(checked(platform.children(anchor.token)).isEmpty(), "OWNED_ANCHOR_NOT_LEAF_EMPTY");
        platform.guard();
        // Only these two new, cookie-bound empty tokens are ever reparented.
        platform.reparentEmpty(anchor.token, root.token);
        verifyPrepared();
        platform.bindLaunch(root.token, root.id, launchCookie);
        prepared=true;
    }

    /** The caller rechecks PM and the original display/main-screen guard before this final read. */
    public void beforeDispatch() throws Exception {
        need(prepared && !dispatchMarked, "OWNED_TASK_DISPATCH_ALREADY_ATTEMPTED");
        platform.guard(); verifyPrepared(); platform.guard();
        dispatchMarked=true;
    }

    public void accepted(int result) throws Refusal {
        need(dispatchMarked && !frameworkAccepted && result == 0, "OWNED_TASK_START_NOT_FRESH_SUCCESS");
        frameworkAccepted=true;
    }

    public boolean observe() throws Exception {
        need(frameworkAccepted && !removalAttempted, "OWNED_TASK_START_NOT_ACCEPTED");
        // The broker checks the current request. Do not reuse the already-finished launch deadline.
        List<Task> roots=checked(platform.roots());
        need(roots.size() == 1, "OWNED_DISPLAY_ROOT_CHANGED");
        Task currentRoot=findToken(roots, root.token); sameRoot(currentRoot, true);
        List<Task> children=checked(platform.children(root.token));
        Task currentAnchor=findToken(children, anchor.token); sameAnchor(currentAnchor);
        root=currentRoot; anchor=currentAnchor; // Retain the actual verified parent-bearing TaskInfo rows.
        if (children.size() == 1) return false;
        need(children.size() == 2, "OWNED_TASK_CHILDREN_CHANGED");
        Task candidate=children.get(0).token.equals(anchor.token) ? children.get(1) : children.get(0);
        requireLeaf(candidate);
        if (leaf != null) need(sameIdentity(leaf,candidate), "OWNED_LEAF_IDENTITY_CHANGED");
        leaf=candidate;
        if (!candidate.visible || !candidate.running || candidate.activities < 1) return false;
        ownershipVerified=true;
        return true;
    }

    /** A request from the authenticated App supplies an AX window/task pair.
     * The task half is independently re-read through the retained organizer.
     * The App must still re-read its actual Android window/task before an input. */
    public Map<String,Object> windowEvidence(String request,int windowId,int taskId,java.util.function.LongSupplier clock)throws Exception{
        need(request!=null&&request.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                &&windowId>=0&&taskId>0&&clock!=null,"WEB_WINDOW_REQUEST_INVALID");
        long began=clock.getAsLong();need(began>=0,"WEB_WINDOW_CLOCK");
        need(observe()&&leaf!=null&&leaf.id==taskId,"WEB_WINDOW_TASK_NOT_OWNED");
        LinkedHashMap<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.webhelper-owned-window.v1");out.put("request_id",request);
        out.put("launch_request_id",requestId);out.put("generation",generation);
        out.put("display_id",display);out.put("window_id",windowId);out.put("system_task_id",leaf.id);
        out.put("root_task_id",root.id);out.put("anchor_task_id",anchor.id);out.put("parent_task_id",leaf.parent);
        out.put("user_id",0);out.put("target_uid",uid);out.put("package",PACKAGE);out.put("component",COMPONENT);
        out.put("observed_started_elapsed_ms",began);out.put("observed_ended_elapsed_ms",clock.getAsLong());
        out.put("task_source","retained_TaskOrganizer_TaskInfo_token_and_cookies");
        out.put("window_id_source","authenticated_App_AX_pair_not_broker_window_observation");
        out.put("serialization_grants_authority",false);
        return Collections.unmodifiableMap(out);
    }

    /** A literal unknown name is allowed only for this still-empty, independently re-read anchor. */
    boolean provesEmptyAnchor(int observedDisplay,int observedRootId,int observedChildId) throws Exception {
        if(!frameworkAccepted || root==null || anchor==null || observedDisplay!=display
            || observedRootId!=root.id || observedChildId!=anchor.id) return false;
        // No activeCheck/locationCheck/guard callback: snapshot itself calls this method.
        List<Task> roots=checked(platform.roots());
        need(roots.size()==1,"OWNED_DISPLAY_ROOT_CHANGED");
        sameRoot(findToken(roots,root.token),true);
        List<Task> children=checked(platform.children(root.token));
        need(children.size()>=1 && children.size()<=2,"OWNED_TASK_CHILDREN_CHANGED");
        sameAnchor(findToken(children,anchor.token));
        Set<Integer> leaves=platform.liveLeafTaskIds();
        need(leaves.contains(anchor.id) && !leaves.contains(root.id),"OWNED_ROOT_NOT_NONLEAF");
        return true;
    }

    /** Called by the normal close path; every removal uses a retained framework token. */
    public void retire() throws Exception {retireChecked(()->{});}
    private void retireChecked(CleanupCheck check) throws Exception {
        need(check!=null,"WEB_CLEANUP_CHECK_REQUIRED");check.check();
        need(!removalAttempted, "OWNED_TASK_REMOVAL_ALREADY_ATTEMPTED");
        removalAttempted=true;
        try {
            // A failed/ambiguous create is not repaired by deleting arbitrary tasks.
            need(!rootCreateAttempted || root != null, "OWNED_ROOT_CREATE_UNRESOLVED");
            need(!anchorCreateAttempted || anchor != null, "OWNED_ANCHOR_CREATE_UNRESOLVED");
            if (root == null) return;
            List<Task> roots=checked(platform.roots());
            Task currentRoot=findToken(roots, root.token); sameRoot(currentRoot, dispatchMarked);
            List<Task> children=checked(platform.children(root.token));
            if (anchor != null) {
                Task currentAnchor=findToken(children, anchor.token);
                if (currentAnchor == null) {
                    // Only the pre-reparent failure state may have the anchor still as its own root.
                    need(!prepared && !dispatchMarked, "OWNED_ANCHOR_MISSING");
                    currentAnchor=findToken(roots, anchor.token); empty(currentAnchor, -1, anchorCookie);
                } else sameAnchor(currentAnchor);
                for (Task child:children) {
                    if (Objects.equals(child.token,anchor.token)) continue;
                    need(dispatchMarked && frameworkAccepted, "OWNED_UNEXPECTED_APP_CHILD");
                    requireLeaf(child);
                    if (leaf != null) need(sameIdentity(leaf,child), "OWNED_LEAF_IDENTITY_CHANGED");
                    leaf=child;
                }
                need(children.size() <= (dispatchMarked ? 2 : 1), "OWNED_UNEXPECTED_CHILDREN");
            } else need(children.isEmpty(), "OWNED_UNEXPECTED_CHILDREN");
            // The original root guard still vetoes a target task on another display.
            // On close the adapter uses this location check without renewing an expired request.
            if (leaf != null) {
                Task currentLeaf=findToken(children,leaf.token);
                if(currentLeaf==null){
                    // The fixed helper may finish its own Activity during CLOSE.
                    // Absence is independently read; a missing child alone is never enough.
                    RecentTasks recents=RecentTasks.parse(platform.recentsDump());
                    String activities=platform.activitiesDump();
                    validateDump(activities,"ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)");
                    need(Pattern.compile("^  TaskOrganizerController:$",Pattern.MULTILINE).matcher(activities).find()
                        && Pattern.compile("^  SleepTokens=.+$",Pattern.MULTILINE).matcher(activities).find(),
                        "ACTIVITIES_DUMP_TAIL_INCOMPLETE");
                    need(!platform.liveTaskIds().contains(leaf.id)&&!recents.ids.contains(leaf.id)
                        &&!packageMentioned(activities)&&!packageMentioned(recents.text),"WEB_RETAINED_LEAF_ABSENCE_UNKNOWN");
                    leafAlreadyAbsentVerified=true;
                }else{
                    requireLeaf(currentLeaf);
                    check.check();leafRemovalAttempted=true;platform.removeOwnedLeaf(leaf.token);
                    leafRemovalRequested=true;
                }
            }
            if (anchor != null) {
                check.check();anchorRemovalAttempted=true;
                need(platform.deleteOwnedContainer(anchor.token), "OWNED_ANCHOR_DELETE_NOT_ACCEPTED");
                anchorRemovalRequested=true;
            }
            check.check();rootRemovalAttempted=true;
            need(platform.deleteOwnedContainer(root.token), "OWNED_ROOT_DELETE_NOT_ACCEPTED");
            rootRemovalRequested=true;
        } catch (Exception e) { identityUnknown=true; throw e; }
    }

    /** Actual complete live-ID and unfiltered raw-recents readback, after the removal requests. */
    public boolean absent() throws Exception {
        if (identityUnknown || !removalAttempted) return false;
        if (rootCreateAttempted && (!rootRemovalRequested || root == null)) return false;
        if (anchorCreateAttempted && (!anchorRemovalRequested || anchor == null)) return false;
        if (leaf != null && !leafRemovalRequested && !leafAlreadyAbsentVerified) return false;
        Set<Integer> live=platform.liveTaskIds();
        RecentTasks recents=RecentTasks.parse(platform.recentsDump());
        recentsAfterSha=recents.sha256; recentsAfterBytes=recents.bytes;
        for (Task t:new Task[]{root,anchor,leaf}) if (t != null && (live.contains(t.id)||recents.ids.contains(t.id))) return false;
        String activities=platform.activitiesDump();
        validateDump(activities,"ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)");
        need(Pattern.compile("^  TaskOrganizerController:$",Pattern.MULTILINE).matcher(activities).find()
            && Pattern.compile("^  SleepTokens=.+$",Pattern.MULTILINE).matcher(activities).find(),
            "ACTIVITIES_DUMP_TAIL_INCOMPLETE");
        // Also cover an accepted launch that ended before a leaf could be retained.
        // Initial preabsence plus complete current reads never treats a detached recent as gone.
        if(packageMentioned(activities)||packageMentioned(recents.text))return false;
        cleanupVerified=true;
        return true;
    }


    /** Display custody is independent from business success and survives an unknown close. */
    public static final class DisplayCustody {
        public static final String SCHEMA="hepta.webhelper-held-display-cleanup.v1";
        public interface Operations {
            void requireIdentity(Object held,long deadline)throws Exception;
            boolean displayAbsent(Object held,long deadline)throws Exception;
            void release(Object held)throws Exception;
            void closeSurface()throws Exception;
        }
        private Object held;
        private boolean createAttempted,normalStarted,normalDone,normalUnknown,retainedStarted;
        private boolean inFlight,releaseAttempted,known,ownedAbsent,displayAbsent,destroyVerified;
        private int destroyMode=-1,destroyConstant=-1;
        private String normalError,retainedError;
        public synchronized void beforeCreate()throws Refusal{
            need(!createAttempted,"WEB_DISPLAY_CREATE_ALREADY_ATTEMPTED");createAttempted=true;
        }
        public synchronized void bind(Object value)throws Refusal{
            need(createAttempted&&value!=null&&held==null,"WEB_DISPLAY_HANDLE_UNRESOLVED");held=value;
        }
        public synchronized void destroyMode(int actual,int expected)throws Refusal{
            need(expected>0&&actual==expected,"WEB_DISPLAY_REMOVE_MODE_NOT_DESTROY");
            destroyMode=actual;destroyConstant=expected;destroyVerified=true;
        }
        public synchronized boolean retain(){return createAttempted&&!known;}
        public synchronized boolean known(){return known;}
        public synchronized boolean inFlight(){return inFlight;}
        public synchronized void noCreate()throws Refusal{
            need(!createAttempted&&held==null,"WEB_DISPLAY_CREATE_STATE_UNKNOWN");known=true;displayAbsent=true;ownedAbsent=true;
        }
        private static void fresh(java.util.function.LongSupplier clock,long began,long deadline)throws Refusal{
            long now=clock.getAsLong();need(now>=began&&now<deadline,"WEB_CLEANUP_DEADLINE");
        }
        /** Both phases use the same held object. The second phase grants no launch/input authority. */
        public boolean close(Object value,WebHelperOwnedTask task,long began,long deadline,
                java.util.function.LongSupplier clock,Operations ops,boolean retained)throws Exception{
            synchronized(this){
                need(value!=null&&value==held&&createAttempted&&!known&&!inFlight
                        &&clock!=null&&ops!=null&&began>=0&&deadline>began&&deadline-began<=3500,
                        "WEB_CLEANUP_HELD_OBJECT_OR_BUDGET");
                if(retained){need(normalDone&&normalUnknown&&!retainedStarted,"WEB_RETAINED_CLOSE_ALREADY_ATTEMPTED");retainedStarted=true;}
                else{need(!normalStarted,"WEB_NORMAL_CLOSE_ALREADY_ATTEMPTED");normalStarted=true;}
                inFlight=true;
            }
            String error=null;
            try{
                fresh(clock,began,deadline);ops.requireIdentity(value,deadline);fresh(clock,began,deadline);
                if(task!=null){
                    if(retained)task.retireRemaining(()->{fresh(clock,began,deadline);ops.requireIdentity(value,deadline);fresh(clock,began,deadline);});
                    else task.retireChecked(()->fresh(clock,began,deadline));
                }
                while(true){
                    fresh(clock,began,deadline);long census=clock.getAsLong();
                    ops.requireIdentity(value,deadline);
                    boolean absent=task==null||task.closeAbsence(retained);
                    fresh(clock,began,deadline);
                    if(absent){
                        synchronized(this){ownedAbsent=true;}
                        boolean release;
                        synchronized(this){release=!releaseAttempted;}
                        if(release){
                            ops.requireIdentity(value,deadline);fresh(clock,began,deadline);
                            need(clock.getAsLong()-census<1500,"WEB_CLEANUP_CENSUS_STALE");
                            synchronized(this){
                                need(value==held&&!releaseAttempted&&destroyVerified,"WEB_DISPLAY_RELEASE_NOT_ADMITTED");
                                releaseAttempted=true;
                            }
                            try{ops.release(value);}catch(Exception api){error=api.getClass().getSimpleName()+":"+api.getMessage();}
                        }
                        boolean gone=ops.displayAbsent(value,deadline);fresh(clock,began,deadline);
                        if(gone&&(task==null||task.closeAbsence(retained))){
                            fresh(clock,began,deadline);ops.closeSurface();
                            synchronized(this){known=true;displayAbsent=true;}
                            return true;
                        }
                    }
                    Thread.sleep(25);
                }
            }catch(Exception refusal){
                error=refusal.getClass().getSimpleName()+":"+refusal.getMessage();throw refusal;
            }finally{
                synchronized(this){
                    inFlight=false;
                    if(retained)retainedError=error;
                    else{normalDone=true;normalUnknown=!known;normalError=error;}
                }
            }
        }
        public synchronized Map<String,Object> evidence(){
            LinkedHashMap<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema",SCHEMA);out.put("create_attempted",createAttempted);out.put("held_object_present",held!=null);
            out.put("normal_cleanup_attempted",normalStarted);out.put("normal_cleanup_done",normalDone);
            out.put("normal_cleanup_unknown",normalUnknown);out.put("normal_cleanup_error",normalError);
            out.put("retained_cleanup_attempted",retainedStarted);out.put("retained_cleanup_error",retainedError);
            out.put("cleanup_in_flight",inFlight);out.put("display_release_attempted",releaseAttempted);
            out.put("cleanup_known",known);out.put("custodian_retained",createAttempted&&!known);
            out.put("owned_live_and_recents_absence_verified",ownedAbsent);out.put("held_display_absence_verified",displayAbsent);
            out.put("destroy_mode_verified",destroyVerified);out.put("destroy_mode",destroyMode);out.put("destroy_constant",destroyConstant);
            out.put("business_admission_resumed",false);out.put("serialized_task_ids_grant_authority",false);
            return Collections.unmodifiableMap(out);
        }
    }

    public interface CleanupCheck {void check()throws Exception;}
    private boolean leafRemovalAttempted,anchorRemovalAttempted,rootRemovalAttempted;
    private boolean retainedCleanupAttempted,retainedCleanupVerified;
    /** One distinct cleanup continuation. Already attempted effects are never dispatched twice. */
    public void retireRemaining(CleanupCheck check)throws Exception{
        need(!retainedCleanupAttempted&&check!=null,"WEB_RETAINED_TASK_CLOSE_NOT_ADMITTED");
        retainedCleanupAttempted=true;check.check();
        if(!removalAttempted){retireChecked(check);check.check();need(allHeldAbsent(),"WEB_RETAINED_COMPLETE_ABSENCE_UNKNOWN");retainedCleanupVerified=true;return;}
        need(!rootCreateAttempted||root!=null,"OWNED_ROOT_CREATE_UNRESOLVED");
        need(!anchorCreateAttempted||anchor!=null,"OWNED_ANCHOR_CREATE_UNRESOLVED");
        if(root==null){need(allHeldAbsent(),"WEB_RETAINED_EMPTY_TASKS_UNKNOWN");retainedCleanupVerified=true;return;}
        List<Task> roots=checked(platform.roots());Task currentRoot=findToken(roots,root.token);
        if(currentRoot==null){need(allHeldAbsent(),"WEB_RETAINED_ROOT_ABSENCE_UNKNOWN");retainedCleanupVerified=true;return;}
        sameRoot(currentRoot,dispatchMarked);need(roots.size()==1,"WEB_RETAINED_DISPLAY_ROOT_CHANGED");
        List<Task> children=checked(platform.children(root.token));
        for(Task child:children){
            if(anchor!=null&&Objects.equals(child.token,anchor.token)){sameAnchor(child);continue;}
            need(leaf!=null&&sameIdentity(leaf,child),"WEB_RETAINED_UNHELD_CHILD");
            requireLeaf(child);
        }
        if(leaf!=null){
            Task current=findToken(children,leaf.token);
            if(current!=null){
                requireLeaf(current);
                if(!leafRemovalAttempted){check.check();leafRemovalAttempted=true;platform.removeOwnedLeaf(leaf.token);leafRemovalRequested=true;}
            }
            awaitHeldAbsent(leaf,check);leafAlreadyAbsentVerified=true;
        }
        // A previously accepted but never retained child cannot be reconstructed from a numeric ID.
        if(leaf==null)need(!packageMentioned(completeActivities())&&!packageMentioned(RecentTasks.parse(platform.recentsDump()).text),
                "WEB_RETAINED_UNHELD_HELPER");
        if(anchor!=null){
            check.check();List<Task> now=checked(platform.children(root.token));Task current=findToken(now,anchor.token);
            if(current!=null){
                sameAnchor(current);need(now.size()==1&&!anchorRemovalAttempted,"WEB_RETAINED_ANCHOR_EFFECT_UNCERTAIN");
                check.check();anchorRemovalAttempted=true;
                need(platform.deleteOwnedContainer(anchor.token),"OWNED_ANCHOR_DELETE_NOT_ACCEPTED");anchorRemovalRequested=true;
            }
            awaitHeldAbsent(anchor,check);
        }
        check.check();currentRoot=findToken(checked(platform.roots()),root.token);
        if(currentRoot!=null){
            sameRoot(currentRoot,true);need(checked(platform.children(root.token)).isEmpty()&&!rootRemovalAttempted,
                    "WEB_RETAINED_ROOT_EFFECT_UNCERTAIN");
            check.check();rootRemovalAttempted=true;
            need(platform.deleteOwnedContainer(root.token),"OWNED_ROOT_DELETE_NOT_ACCEPTED");rootRemovalRequested=true;
        }
        check.check();need(allHeldAbsent(),"WEB_RETAINED_COMPLETE_ABSENCE_UNKNOWN");retainedCleanupVerified=true;
    }
    private String completeActivities()throws Exception{
        String text=platform.activitiesDump();validateDump(text,"ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)");
        need(Pattern.compile("^  TaskOrganizerController:$",Pattern.MULTILINE).matcher(text).find()
            &&Pattern.compile("^  SleepTokens=.+$",Pattern.MULTILINE).matcher(text).find(),"ACTIVITIES_DUMP_TAIL_INCOMPLETE");
        return text;
    }
    private void awaitHeldAbsent(Task task,CleanupCheck check)throws Exception{
        while(true){check.check();if(heldAbsent(task)){check.check();return;}Thread.sleep(25);}
    }
    private boolean heldAbsent(Task task)throws Exception{
        Set<Integer> live=platform.liveTaskIds();RecentTasks recents=RecentTasks.parse(platform.recentsDump());
        return task!=null&&!live.contains(task.id)&&!recents.ids.contains(task.id);
    }
    private boolean allHeldAbsent()throws Exception{
        Set<Integer> live=platform.liveTaskIds();RecentTasks recents=RecentTasks.parse(platform.recentsDump());
        String activities=completeActivities();
        for(Task task:new Task[]{root,anchor,leaf})if(task!=null&&(live.contains(task.id)||recents.ids.contains(task.id)))return false;
        recentsAfterSha=recents.sha256;recentsAfterBytes=recents.bytes;
        return !packageMentioned(activities)&&!packageMentioned(recents.text);
    }
    private boolean closeAbsence(boolean retained)throws Exception{
        return retained?retainedCleanupVerified&&allHeldAbsent():absent();
    }
    private void verifyPrepared() throws Exception {
        List<Task> roots=checked(platform.roots());
        need(roots.size()==1, "OWNED_DISPLAY_ROOT_CHANGED");
        sameRoot(findToken(roots,root.token),false);
        List<Task> children=checked(platform.children(root.token));
        need(children.size()==1, "OWNED_ANCHOR_NOT_UNIQUE");
        sameAnchor(children.get(0));
        Set<Integer> leaves=platform.liveLeafTaskIds();
        need(leaves.contains(anchor.id) && !leaves.contains(root.id), "OWNED_ROOT_NOT_NONLEAF");
        root=findToken(roots,root.token); anchor=children.get(0);
    }

    private Task createdRoot(Object cookie, List<Task> roots, int count) throws Exception {
        need(roots.size()==count, "OWNED_CREATE_ROOT_COUNT");
        Task found=null;
        for (Task t:roots) if(t.cookie(cookie)) { need(found==null,"OWNED_COOKIE_NOT_UNIQUE"); found=t; }
        empty(found,-1,cookie);
        need(!beforeIds.contains(found.id), "OWNED_CREATED_ID_PREEXISTED");
        need(platform.liveLeafTaskIds().contains(found.id), "OWNED_CREATED_ROOT_NOT_LEAF");
        return found;
    }

    private void sameRoot(Task current, boolean mayHaveActivity) throws Refusal {
        need(current!=null && sameIdentity(root,current) && current.parent==-1 && current.cookie(rootCookie),
            "OWNED_ROOT_IDENTITY_CHANGED");
        need(current.uid==root.uid && current.intentComponent==null && current.real==null && current.orig==null,
            "OWNED_CONTAINER_TASK_IDENTITY_CHANGED");
        if(!mayHaveActivity) need(current.activities==0 && !current.running && current.base==null && current.top==null,
            "OWNED_ROOT_NOT_EMPTY");
    }

    private void sameAnchor(Task current) throws Refusal {
        need(current!=null && sameIdentity(anchor,current) && current.uid==anchor.uid, "OWNED_ANCHOR_IDENTITY_CHANGED");
        empty(current,root.id,anchorCookie);
    }

    private void empty(Task t,int parent,Object cookie) throws Refusal {
        need(t!=null && t.id>0 && t.token!=null && t.display==display && t.user==0 && t.parent==parent
            && t.activities==0 && !t.running && !t.visible && t.intentComponent==null && t.base==null
            && t.top==null && t.real==null && t.orig==null && t.topUid==-1 && t.cookie(cookie),
            "OWNED_CONTAINER_NOT_PROVEN_EMPTY");
    }

    private void requireLeaf(Task t) throws Exception {
        need(t!=null && t.id>0 && t.token!=null && t.display==display && t.user==0 && t.parent==root.id
            && t.uid==uid && t.topUid==uid && t.cookie(launchCookie) && !beforeIds.contains(t.id)
            && t.id!=root.id && t.id!=anchor.id && !Objects.equals(t.token,root.token)
            && !Objects.equals(t.token,anchor.token) && COMPONENT.equals(t.intentComponent)
            && COMPONENT.equals(t.real) && t.orig==null && COMPONENT.equals(t.base) && COMPONENT.equals(t.top),
            "OWNED_NEW_LEAF_IDENTITY_NOT_PROVEN");
        need(platform.liveLeafTaskIds().contains(t.id), "OWNED_APP_TASK_NOT_LEAF");
    }

    private boolean sameIdentity(Task a,Task b) {
        return a!=null && b!=null && a.id==b.id && a.display==b.display && a.user==b.user
            && Objects.equals(a.token,b.token);
    }
    private static boolean inPackage(String component) {return component!=null && component.startsWith(PACKAGE+"/");}
    private static Task findToken(List<Task> rows,Object token) throws Refusal {
        Task found=null;
        for(Task t:rows)if(Objects.equals(t.token,token)){need(found==null,"OWNED_DUPLICATE_TOKEN");found=t;}
        return found;
    }
    private static List<Task> checked(List<Task> rows) throws Refusal {
        need(rows!=null && rows.size()<=2048,"OWNED_TASK_QUERY_INCOMPLETE");
        Set<Integer> ids=new HashSet<Integer>(); Set<Object> tokens=new HashSet<Object>();
        for(Task t:rows)need(t!=null && t.id>0 && t.token!=null && t.activities>=0 && t.activities<=2048
            && ids.add(t.id) && tokens.add(t.token),"OWNED_TASK_QUERY_INVALID");
        return rows;
    }
    private static void need(boolean value,String code) throws Refusal {if(!value)throw new Refusal(code);}

    static boolean packageMentioned(String text) {
        String p=Pattern.quote(PACKAGE);
        return Pattern.compile("(?:ActivityRecord\\{[^\\n]*\\bu[0-9]+\\s+|(?:mActivityComponent|realActivity|origActivity|cmp|baseActivity|topActivity)=)"+p+"/").matcher(text).find()
            || Pattern.compile("(?:^|[\\s{])(?:affinity=|rootAffinity=|A=)[0-9]+:"+p+"(?=[\\s}]|$)",Pattern.MULTILINE).matcher(text).find()
            || Pattern.compile("(?:^|\\s)mCallingPackage="+p+"(?=\\s|$)",Pattern.MULTILINE).matcher(text).find();
    }

    private static void validateDump(String text,String header) throws Refusal {
        need(text!=null&&bytes(text)>0&&bytes(text)<=MAX_DUMP_BYTES&&!text.contains("\0")
            &&text.startsWith(header+"\n")&&text.indexOf(header,header.length())<0,
            "TASK_DUMP_INCOMPLETE");
    }
    private static int bytes(String s){return s.getBytes(StandardCharsets.UTF_8).length;}
    private static String sha(String s) throws Exception {
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
        StringBuilder out=new StringBuilder();for(byte b:digest)out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return out.toString();
    }

    public Map<String,Object> evidence() {
        LinkedHashMap<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema",SCHEMA);out.put("generation",generation);out.put("request_id",requestId);
        out.put("display_id",display);out.put("package",PACKAGE);out.put("component",COMPONENT);out.put("target_uid",uid);
        out.put("original_standard_policy_unchanged",true);out.put("explicit_nonleaf_launch_task_id_configured",false);
        out.put("launch_root_and_cookie_readback_verified",prepared);
        out.put("root_create_attempted",rootCreateAttempted);out.put("anchor_create_attempted",anchorCreateAttempted);
        out.put("prepared",prepared);out.put("dispatch_marked",dispatchMarked);out.put("framework_start_success",frameworkAccepted);
        out.put("new_leaf_ownership_verified",ownershipVerified);out.put("identity_unknown",identityUnknown);
        out.put("root",taskEvidence(root));out.put("anchor",taskEvidence(anchor));out.put("leaf",taskEvidence(leaf));
        out.put("activities_before_bytes",activitiesBytes);out.put("activities_before_sha256",activitiesSha);
        out.put("recents_before_bytes",recentsBeforeBytes);out.put("recents_before_sha256",recentsBeforeSha);out.put("recents_before_count",recentsBeforeCount);
        out.put("recents_after_bytes",recentsAfterBytes);out.put("recents_after_sha256",recentsAfterSha);
        out.put("leaf_removal_requested",leafRemovalRequested);out.put("leaf_already_absent_verified",leafAlreadyAbsentVerified);out.put("leaf_removal_platform_kill_process_argument",true);
        out.put("anchor_removal_requested",anchorRemovalRequested);out.put("root_removal_requested",rootRemovalRequested);
        out.put("helper_package_live_and_recents_absence_verified",cleanupVerified);
        out.put("retained_cleanup_attempted",retainedCleanupAttempted);out.put("retained_cleanup_verified",retainedCleanupVerified);
        out.put("leaf_removal_attempted",leafRemovalAttempted);out.put("anchor_removal_attempted",anchorRemovalAttempted);out.put("root_removal_attempted",rootRemovalAttempted);
        out.put("owned_live_and_recents_absence_verified",cleanupVerified);out.put("arbitrary_task_id_removal_used",false);
        out.put("force_stop_used",false);out.put("global_task_organizer_registered",false);
        return Collections.unmodifiableMap(out);
    }
    private Map<String,Object> taskEvidence(Task t) {
        if(t==null)return null;LinkedHashMap<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("task_id",t.id);out.put("display_id",t.display);out.put("user_id",t.user);out.put("parent_task_id",t.parent);
        out.put("effective_uid",t.uid);out.put("top_activity_uid",t.topUid);out.put("num_activities",t.activities);
        out.put("base_intent_component",t.intentComponent);out.put("base_activity",t.base);out.put("top_activity",t.top);
        out.put("real_activity",t.real);out.put("orig_activity",t.orig);out.put("token_identity_in_this_process",System.identityHashCode(t.token));
        out.put("token_identity_is_not_serialized_authority",true);return out;
    }
}
