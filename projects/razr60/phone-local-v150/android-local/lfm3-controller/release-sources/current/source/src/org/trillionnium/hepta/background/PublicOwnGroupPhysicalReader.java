package org.trillionnium.hepta.background;

import android.hardware.display.DisplayManager;
import android.os.IBinder;
import android.os.IInterface;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

/** Fixed, read-only framework reads, available solely inside the broker. No shell
 * command string, caller-supplied dump command, task mutation or permission grant. */
final class PublicOwnGroupPhysicalReader {
    private PublicOwnGroupPhysicalReader(){}
    static final class InitializationRead {
        final Map<Integer,String> physicalAudit;
        final PermissionWindowObservation.PublicInitialization projection;
        private final String ownedPreparationState;
        private InitializationRead(Map<Integer,String> audit,PermissionWindowObservation.PublicInitialization projection,
                String ownedPreparationState){
            if(audit==null||projection==null)throw new IllegalArgumentException("PUBLIC_INITIALIZATION_READ_INCOMPLETE");
            physicalAudit=audit;this.projection=projection;this.ownedPreparationState=ownedPreparationState;
        }
        String requireOwnedPreparationState()throws IOException{
            if(!"APP_READY".equals(ownedPreparationState)&&!"PERMISSION_PENDING".equals(ownedPreparationState))
                throw new IOException("PUBLIC_INITIALIZATION_OWNED_STATE_MISSING");
            return ownedPreparationState;
        }
    }
    /** Public permission initialization only. Every complete physical hierarchy,
     * focus/IME and recents observation is still parsed by the original audit
     * and its escape/unknown checks. Unrelated user-0 presentation is evidence,
     * while the actual public display topology remains the admission identity.
     * Strict recovery/diagnostic reads below retain their original semantics. */
    static InitializationRead readInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            PublicOwnGroupFramework framework,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,int ownedDisplay,String ownedName,
            PublicPermissionControllerUi.Observation controller,LongSupplier deadline)throws Exception{
        return readInitialization(windowManager,displays,activityTasks,framework,scope,target,ownedDisplay,ownedName,controller,null,deadline);
    }
    static InitializationRead readInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            PublicOwnGroupFramework framework,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,int ownedDisplay,String ownedName,
            PublicPermissionControllerUi.Observation controller,ProfileOwnedTask owned,LongSupplier deadline)throws Exception{
        return readInitialization(windowManager,displays,activityTasks,framework,scope,target,ownedDisplay,ownedName,
                controller,owned,false,deadline);
    }
    static InitializationRead readInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            PublicOwnGroupFramework framework,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,int ownedDisplay,String ownedName,
            PublicPermissionControllerUi.Observation controller,ProfileOwnedTask owned,boolean permissionExitRetryAllowed,
            LongSupplier deadline)throws Exception{
        return readInitialization(windowManager,displays,activityTasks,framework,scope,target,ownedDisplay,ownedName,
                controller,owned,permissionExitRetryAllowed,false,deadline);
    }
    static InitializationRead readInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            PublicOwnGroupFramework framework,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,int ownedDisplay,String ownedName,
            PublicPermissionControllerUi.Observation controller,ProfileOwnedTask owned,boolean permissionExitRetryAllowed,
            boolean taskInfoRetryAllowed,LongSupplier deadline)throws Exception{
        return readInitialization(windowManager,displays,activityTasks,framework,scope,target,ownedDisplay,ownedName,
                controller,owned,permissionExitRetryAllowed,taskInfoRetryAllowed,null,deadline);
    }
    static InitializationRead readInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            PublicOwnGroupFramework framework,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,int ownedDisplay,String ownedName,
            PublicPermissionControllerUi.Observation controller,ProfileOwnedTask owned,boolean permissionExitRetryAllowed,
            boolean taskInfoRetryAllowed,ProfileTaskPolicy.Activity activity,LongSupplier deadline)throws Exception{
        return readInitialization(windowManager,displays,activityTasks,framework,scope,target,ownedDisplay,ownedName,
                controller,owned,permissionExitRetryAllowed,taskInfoRetryAllowed,false,activity,deadline);
    }
    static InitializationRead readInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            PublicOwnGroupFramework framework,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,int ownedDisplay,String ownedName,
            PublicPermissionControllerUi.Observation controller,ProfileOwnedTask owned,boolean permissionExitRetryAllowed,
            boolean taskInfoRetryAllowed,boolean permissionPairReadRetryAllowed,ProfileTaskPolicy.Activity activity,LongSupplier deadline)throws Exception{
        final long originalDeadline=deadline.getAsLong();
        final LongSupplier bounded=()->Math.min(originalDeadline,deadline.getAsLong());
        if(owned==null){
            if(permissionExitRetryAllowed||taskInfoRetryAllowed||permissionPairReadRetryAllowed)throw new IOException("PUBLIC_INITIALIZATION_READ_SCOPE_INVALID");
            return readInitializationOnce(windowManager,displays,activityTasks,framework,scope,target,
                    ownedDisplay,ownedName,controller,null,false,false,false,activity,bounded);
        }
        return owned.readPublicInitializationWithChainRetry(target,ownedDisplay,
                ()->readInitializationOnce(windowManager,displays,activityTasks,framework,scope,target,
                        ownedDisplay,ownedName,controller,owned,permissionExitRetryAllowed,taskInfoRetryAllowed,permissionPairReadRetryAllowed,
                        activity,bounded),originalDeadline,permissionExitRetryAllowed,taskInfoRetryAllowed,permissionPairReadRetryAllowed);
    }
    private static InitializationRead readInitializationOnce(Object windowManager,DisplayManager displays,Object activityTasks,
            PublicOwnGroupFramework framework,PublicOwnGroupPolicy.Scope scope,ProfileInstallation target,int ownedDisplay,String ownedName,
            PublicPermissionControllerUi.Observation controller,ProfileOwnedTask owned,boolean permissionExitRetryAllowed,
            boolean taskInfoRetryAllowed,boolean permissionPairReadRetryAllowed,ProfileTaskPolicy.Activity activity,LongSupplier deadline)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36||framework==null||scope==null||target==null
                ||scope.targetUserId!=target.profile.userId||!scope.targetSha256.equals(target.sha256)||ownedDisplay<=1)
            throw new IOException("PUBLIC_INITIALIZATION_READ_SCOPE_INVALID");
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        PublicOwnGroupPolicy.Readback first=framework.read(java.util.UUID.randomUUID().toString(),ownedDisplay,ownedName);
        PermissionWindowObservation.PublicInitialization beforeScope=PermissionWindowObservation.PublicInitialization.fromReadback(
                scope,target,first,SystemClock.elapsedRealtime());
        if(controller!=null)controller.recheck(BackgroundTaskOrganizer.readOnlyControllerTask(activityTasks,displays,controller.task(),controller.display(),deadline),SystemClock.elapsedRealtime());
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        requireDevices(before,first);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},deadline);
        String windows=dump(windowManager,new String[]{"-a","displays"},deadline);
        long currentBegan=SystemClock.elapsedRealtime();
        String recents=dump(am,new String[]{"-a","recents"},deadline);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})if(!before.get(id).data().equals(after.get(id).data()))throw new IOException("PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");
        if(controller!=null)controller.recheck(BackgroundTaskOrganizer.readOnlyControllerTask(activityTasks,displays,controller.task(),controller.display(),deadline),SystemClock.elapsedRealtime());
        Map<Integer,String> audit=null;
        // This cell belongs solely to this full read. A discarded read cannot
        // contribute its state to the replacement or to the broker response.
        final String[] acceptedOwnedState={null};
        PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged deferred=null;
        ProfilePermissionTransient.ReadChanged permissionDeferred=null;
        ProfilePermissionTransient.RetainedLeafCookieReadChanged leafCookieDeferred=null;
        PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead finishingDeferred=null;
        PublicOwnGroupPhysicalFence.OwnedTaskInfoReadChanged taskInfoDeferred=null;
        PublicOwnGroupPhysicalFence.PhysicalFocusReadChanged focusDeferred=null;
        if(owned==null){
            ProfileTaskPolicy.Snapshot global=BackgroundTaskOrganizer.profileSnapshot(activityTasks);
            if(activity!=null)global=global.withResolvedActivity(target,activity);
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(recents);
                    PublicDormantRecentRead current=PublicDormantRecentRead.readSelectedIfPresent(recents,parsed,target,global,
                            null,null,null,-1,currentBegan,deadline.getAsLong(),SystemClock::elapsedRealtime)){
                audit=PublicOwnGroupPhysicalFence.captureCurrentHistory(activities,windows,recents,after,target,controller,current);
            }
        }else try{
            audit=owned.readPublicInitializationAudit(target,ownedDisplay,(global,root,leaf,permission,observed)->{
                try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(recents);
                        PublicDormantRecentRead current=PublicDormantRecentRead.readPhysicalSelectedIfPresent(recents,parsed,target,global,
                                root,leaf,permission,ownedDisplay,currentBegan,deadline.getAsLong(),SystemClock::elapsedRealtime)){
                    Map<Integer,String> complete=PublicOwnGroupPhysicalFence.captureCurrentInitializationPresentation(
                            activities,windows,recents,after,target,controller,current);
                    // The live owner has already validated the actual root,
                    // leaf and (when present) strict permission requester proof.
                    acceptedOwnedState[0]=permission==null?"APP_READY":"PERMISSION_PENDING";
                    return complete;
                }
            },deadline.getAsLong(),permissionExitRetryAllowed,taskInfoRetryAllowed);
        }catch(PublicOwnGroupPhysicalFence.PhysicalFocusReadChanged changed){focusDeferred=changed;}
        catch(PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged changed){deferred=changed;}
        catch(ProfilePermissionTransient.ReadChanged changed){
            if(!permissionExitRetryAllowed&&!permissionPairReadRetryAllowed)throw changed;
            permissionDeferred=changed;
        }catch(ProfilePermissionTransient.RetainedLeafCookieReadChanged changed){
            if(!permissionExitRetryAllowed)throw changed;
            leafCookieDeferred=changed;
        }catch(PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead changed){
            if(!permissionExitRetryAllowed)throw changed;
            finishingDeferred=changed;
        }catch(PublicOwnGroupPhysicalFence.OwnedTaskInfoReadChanged changed){
            if(!taskInfoRetryAllowed||!changed.replacementEligible)throw changed;
            taskInfoDeferred=changed;
        }
        PublicOwnGroupPolicy.Readback last=framework.read(java.util.UUID.randomUUID().toString(),ownedDisplay,ownedName);
        requireDevices(after,last);
        PermissionWindowObservation.PublicInitialization afterScope=PermissionWindowObservation.PublicInitialization.fromReadback(
                scope,target,last,SystemClock.elapsedRealtime());
        if(!beforeScope.same(afterScope))throw new IOException("PUBLIC_INITIALIZATION_TOPOLOGY_CHANGED_DURING_READ");
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        // Only after every original final guard may this discarded sample
        // request a new complete read. Any intervening refusal wins.
        if(deferred!=null)throw deferred;
        if(permissionDeferred!=null)throw permissionDeferred;
        if(leafCookieDeferred!=null)throw leafCookieDeferred;
        if(finishingDeferred!=null)throw finishingDeferred;
        if(taskInfoDeferred!=null)throw taskInfoDeferred;
        if(focusDeferred!=null)throw focusDeferred;
        return new InitializationRead(audit,afterScope,acceptedOwnedState[0]);
    }
    /** Cross the complete audit's actual Display rows with the independent
     * framework readback's existing stable-device identity serialization. */
    private static void requireDevices(Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> facts,PublicOwnGroupPolicy.Readback actual)throws Exception{
        for(int id:new int[]{0,1}){
            PublicOwnGroupPhysicalFence.DisplayFacts row=facts.get(id);
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();java.io.DataOutputStream out=new java.io.DataOutputStream(bytes);
            out.writeUTF("hepta.public-own-group.physical-device-identity.v1");out.writeInt(row.id);out.writeUTF(row.uniqueId);out.writeInt(row.type);out.flush();
            if(!ProfileIdentity.sha(bytes.toByteArray()).equals(actual.physicalDeviceIdentities.get(id)))
                throw new IOException("PUBLIC_INITIALIZATION_AUDIT_DEVICE_DISAGREES");
        }
    }
    static Map<Integer,String> read(Object windowManager,DisplayManager displays,int targetUser,LongSupplier deadline)throws Exception{
        return read(windowManager,displays,targetUser,null,deadline);
    }
    static Map<Integer,String> read(Object windowManager,DisplayManager displays,ProfileInstallation target,LongSupplier deadline)throws Exception{
        if(target==null||target.profile.userId!=10)throw new IOException("PUBLIC_AUDIT_TARGET_SCOPE_INVALID");
        return read(windowManager,displays,target.profile.userId,target,deadline);
    }
    private static Map<Integer,String> read(Object windowManager,DisplayManager displays,int targetUser,ProfileInstallation target,LongSupplier deadline)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36)throw new IOException("PUBLIC_AUDIT_PHYSICAL_PLATFORM_UNSUPPORTED");
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},deadline);
        String windows=dump(windowManager,new String[]{"-a","displays"},deadline);
        String recents=dump(am,new String[]{"-a","recents"},deadline);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})if(!before.get(id).data().equals(after.get(id).data()))throw new IOException("PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        return target==null?PublicOwnGroupPhysicalFence.capture(activities,windows,recents,after,targetUser)
                :PublicOwnGroupPhysicalFence.capture(activities,windows,recents,after,target);
    }
    /** Retained cleanup only: carry this owner's already audited complete
     * recents bytes into the same bounded physical read. No second unjoined
     * recents sample and no task IDs or serialized ownership are accepted. */
    static Map<Integer,String> readRetainedCleanup(Object windowManager,DisplayManager displays,ProfileInstallation target,
            ProfileOwnedTask.RetainedPhysicalRead read,LongSupplier deadline)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36||target==null||target.profile.userId!=10||read==null)
            throw new IOException("PUBLIC_RETAINED_PHYSICAL_SCOPE_INVALID");
        read.requireCurrent(target,SystemClock.elapsedRealtime());
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},deadline);
        String windows=dump(windowManager,new String[]{"-a","displays"},deadline);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})if(!before.get(id).data().equals(after.get(id).data()))throw new IOException("PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");
        Map<Integer,String> result=PublicOwnGroupPhysicalFence.captureRetainedCleanup(activities,windows,after,target,read,SystemClock.elapsedRealtime());
        read.requireCurrent(target,SystemClock.elapsedRealtime());
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        return result;
    }
    /** Complete current absence reads with only typed physical device facts in
     * the interval comparison. All raw escape/identity checks still execute. */
    static Map<Integer,String> readBusinessRecovery(Object windowManager,DisplayManager displays,
            PublicProfileBusinessAbsenceRecovery.Request request,LongSupplier deadline)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36||request==null)throw new IOException("PUBLIC_AUDIT_PHYSICAL_PLATFORM_UNSUPPORTED");
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        final long readStarted=SystemClock.elapsedRealtime();
        final long fixedDeadline=Math.min(request.deadline,deadline.getAsLong());
        final LongSupplier bounded=()->Math.min(fixedDeadline,deadline.getAsLong());
        String activities=dump(am,new String[]{"-a","activities"},bounded);
        String windows=dump(windowManager,new String[]{"-a","displays"},bounded);
        String recents=dump(am,new String[]{"-a","recents"},bounded);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})if(!before.get(id).data().equals(after.get(id).data()))
            throw new IOException("PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");
        long observed=SystemClock.elapsedRealtime();
        PublicProfileRecentHistory.HistoryContext current=request.retainedLive!=null&&request.retainedLive.monotonicPreservedHistory()
                ?PublicProfileRecentHistory.currentRetainedPhysicalContext(recents,activities,request.target,readStarted,bounded.getAsLong(),observed):null;
        PublicProfileRecentHistory.Snapshot absence=null;
        if(request.retainedLive==null){request.requireRecordedRecentsAbsent(recents);
            absence=PublicProfileRecentHistory.currentPhysicalAbsence(recents,activities,request.target,
                    readStarted,bounded.getAsLong(),SystemClock::elapsedRealtime,PublicRetiredForeignReader::read);}
        else{request.retainedLive.requireTarget(request.target);
            PublicProfileRecentHistory.retainedRecoveryEvidence(recents,request.retainedLive,observed,current);}
        Map<Integer,String> result=PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,recents,after,request.target,request.retainedLive,current,observed,absence);
        if(SystemClock.elapsedRealtime()>=bounded.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        return result;
    }
    /** New read-only domain: complete current absence, with the same physical
     * escape/IME/task checks and device-only interval comparison as recovery.
     * No legacy Request is manufactured for a new installation type. */
    static Map<Integer,String> readExplicitReadOnlyAbsence(Object windowManager,DisplayManager displays,
            ExplicitProfileTarget target,LongSupplier deadline)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36||target==null||target.profile.userId!=10)
            throw new IOException("EXPLICIT_RECOVERY_PHYSICAL_SCOPE");
        final long fixed=deadline.getAsLong(),began=SystemClock.elapsedRealtime();
        final LongSupplier bounded=()->Math.min(fixed,deadline.getAsLong());
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},bounded);
        String windows=dump(windowManager,new String[]{"-a","displays"},bounded);
        String recents=dump(am,new String[]{"-a","recents"},bounded);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})if(!before.get(id).data().equals(after.get(id).data()))
            throw new IOException("PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");
        PublicProfileRecentHistory.Snapshot absence=PublicProfileRecentHistory.currentPhysicalAbsence(recents,activities,target,began,bounded.getAsLong(),SystemClock::elapsedRealtime,PublicRetiredForeignReader::read);
        Map<Integer,String> result=PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,recents,after,target,null,null,-1,absence);
        if(SystemClock.elapsedRealtime()>=bounded.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        return result;
    }
    /** Selected-unassigned explicit recovery only. Real current PM supplies
     * the launch facts; original journal rows merely restrict the observation.
     * No old Recent is assigned to the new owner or removed here. */
    static Map<Integer,String> readExplicitSelectedHistory(Object activityTasks,Object windowManager,DisplayManager displays,
            ExplicitProfileTarget target,ProfileTaskPolicy.Activity launch,SelectedUnassignedRecents.Original original,
            LongSupplier deadline)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36||target==null||target.profile.userId!=10||original==null)
            throw new IOException("UNASSIGNED_RECOVERY_PHYSICAL_SCOPE");
        final long fixed=deadline.getAsLong(),began=SystemClock.elapsedRealtime();
        final LongSupplier bounded=()->Math.min(fixed,deadline.getAsLong());
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        ProfileTaskPolicy.Snapshot live=ProfileTaskPlatform.targetSnapshot(activityTasks,target,launch,bounded);
        live.requireDedicatedEmpty(target);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},bounded);
        String windows=dump(windowManager,new String[]{"-a","displays"},bounded);
        String recents=dump(am,new String[]{"-a","recents"},bounded);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})if(!before.get(id).data().equals(after.get(id).data()))
            throw new IOException("PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");
        PublicProfileRecentHistory.Snapshot history=PublicProfileRecentHistory.currentSelectedRecovery(
                recents,target,live,began,bounded.getAsLong(),SystemClock::elapsedRealtime,original);
        Map<Integer,String> result=PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,recents,after,target,null,null,-1,history);
        if(SystemClock.elapsedRealtime()>=bounded.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        return result;
    }
    /** General App domain only: a verified ordinary or explicit profile target,
     * complete current absence, and the original fixed physical read interval.
     * This creates no recovery request and admits no retained-history exception. */
    static Map<Integer,String> readGeneralAppAbsence(Object windowManager,DisplayManager displays,
            ProfileInstallation target,LongSupplier deadline)throws Exception{
        return readCurrentAbsence(windowManager,displays,target,deadline,false);
    }
    /** General recovery v2 only. The legacy General broker reader above retains
     * its original protocol and projection. This new result keeps presentation
     * changes as data while all complete original physical guards still run. */
    static GeneralAppPhysicalObservation readGeneralAppRecoveryObservation(Object windowManager,DisplayManager displays,
            ProfileInstallation target,LongSupplier deadline)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36||target==null||target.profile.userId!=10
                ||(!(target instanceof ProfileTarget)&&!(target instanceof ExplicitProfileTarget)))
            throw new IOException("GENERAL_APP_RECOVERY_PHYSICAL_SCOPE");
        final long fixed=deadline.getAsLong(),began=SystemClock.elapsedRealtime();
        final LongSupplier bounded=()->Math.min(fixed,deadline.getAsLong());
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},bounded);
        String windows=dump(windowManager,new String[]{"-a","displays"},bounded);
        String recents=dump(am,new String[]{"-a","recents"},bounded);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        GeneralAppPhysicalObservation.requireSameDevices(before,after);
        PublicProfileRecentHistory.Snapshot absence=PublicProfileRecentHistory.currentPhysicalAbsence(recents,activities,target,began,bounded.getAsLong(),SystemClock::elapsedRealtime,PublicRetiredForeignReader::read);
        GeneralAppPhysicalObservation result=GeneralAppPhysicalObservation.capture(activities,windows,recents,before,after,target,absence);
        if(SystemClock.elapsedRealtime()>=bounded.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        return result;
    }
    /** Fresh, fixed, read-only inputs for the separate never-effective
     * reservation domain. No existing action/history guard is changed. */
    static org.json.JSONObject readGeneralAppNeverEffective(Object activityTasks,Object windowManager,
            DisplayManager displays,GeneralAppContract.Lease lease,GeneralAppNeverEffectiveOrigin origin,
            LongSupplier operationDeadline)throws Exception{
        final long began=SystemClock.elapsedRealtime();
        final long fixed=Math.min(operationDeadline.getAsLong(),Math.addExact(began,GeneralAppNeverEffectiveObservation.MAX_READ_MS));
        final LongSupplier bounded=()->Math.min(fixed,operationDeadline.getAsLong());
        if(android.os.Process.myUid()!=0||android.os.Build.VERSION.SDK_INT!=36||origin==null
                ||lease==null||lease.target.profile.userId!=10)throw new IOException("GENERAL_NEVER_EFFECTIVE_READ_CONTEXT");
        origin.requireLease(lease,lease.boot,began);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> physicalBefore=displayFacts(displays);
        java.lang.reflect.Method roots=Class.forName("android.app.IActivityTaskManager").getMethod("getAllRootTaskInfos");
        java.util.List<PublicRetiredForeignObservation.TaskRow> binderBefore=PublicRetiredForeignReader.taskRows(roots.invoke(activityTasks));
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String recentBefore=dump(am,new String[]{"-a","recents"},bounded);
        String activities=dump(am,new String[]{"-a","activities"},bounded);
        String windowDisplays=dump(windowManager,new String[]{"-a","displays"},bounded);
        String windowWindows=dump(windowManager,new String[]{"-a","windows"},bounded);
        String recentAfter=dump(am,new String[]{"-a","recents"},bounded);
        java.util.List<PublicRetiredForeignObservation.TaskRow> binderAfter=PublicRetiredForeignReader.taskRows(roots.invoke(activityTasks));
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> physicalAfter=displayFacts(displays);
        GeneralAppPhysicalObservation physical=GeneralAppPhysicalObservation.captureNeverEffective(origin,lease,
                activities,windowDisplays,recentAfter,physicalBefore,physicalAfter);
        org.json.JSONObject read=new org.json.JSONObject().put("schema",GeneralAppNeverEffectiveObservation.SCHEMA)
                .put("origin_sha256",origin.sha256).put("started_elapsed_ms",began).put("deadline_elapsed_ms",fixed)
                .put("binder_before",PublicRetiredForeignObservation.rowData(binderBefore))
                .put("binder_after",PublicRetiredForeignObservation.rowData(binderAfter))
                .put("recents_before",GeneralAppNeverEffectiveObservation.raw(recentBefore))
                .put("activities",GeneralAppNeverEffectiveObservation.raw(activities))
                .put("window_displays",GeneralAppNeverEffectiveObservation.raw(windowDisplays))
                .put("window_windows",GeneralAppNeverEffectiveObservation.raw(windowWindows))
                .put("recents_after",GeneralAppNeverEffectiveObservation.raw(recentAfter))
                .put("physical_observation",physical.evidence());
        long finished=SystemClock.elapsedRealtime();read.put("finished_elapsed_ms",finished);
        GeneralAppNeverEffectiveObservation.validate(read,lease,origin,began,finished);
        if(SystemClock.elapsedRealtime()>=bounded.getAsLong())throw new IOException("GENERAL_NEVER_EFFECTIVE_READ_DEADLINE");
        // Include complete validation work in the original, unextended bound.
        read.put("finished_elapsed_ms",SystemClock.elapsedRealtime());return read;
    }
    /** Ordinary recovery Main retains the original full physical projection. */
    static Map<Integer,String> readCurrentProfileAbsence(Object windowManager,DisplayManager displays,
            ProfileInstallation target,LongSupplier deadline)throws Exception{
        return readCurrentAbsence(windowManager,displays,target,deadline,true);
    }
    private static Map<Integer,String> readCurrentAbsence(Object windowManager,DisplayManager displays,
            ProfileInstallation target,LongSupplier deadline,boolean fullAudit)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36||target==null||target.profile.userId!=10
                ||(!(target instanceof ProfileTarget)&&!(target instanceof ExplicitProfileTarget)))
            throw new IOException("GENERAL_APP_RECOVERY_PHYSICAL_SCOPE");
        final long fixed=deadline.getAsLong(),began=SystemClock.elapsedRealtime();
        final LongSupplier bounded=()->Math.min(fixed,deadline.getAsLong());
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},bounded);
        String windows=dump(windowManager,new String[]{"-a","displays"},bounded);
        String recents=dump(am,new String[]{"-a","recents"},bounded);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})if(!before.get(id).data().equals(after.get(id).data()))
            throw new IOException("PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");
        PublicProfileRecentHistory.Snapshot absence=PublicProfileRecentHistory.currentPhysicalAbsence(recents,activities,target,began,bounded.getAsLong(),SystemClock::elapsedRealtime,PublicRetiredForeignReader::read);
        Map<Integer,String> result=fullAudit?PublicOwnGroupPhysicalFence.captureCurrentAbsence(activities,windows,recents,after,target,absence)
                :PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,recents,after,target,null,null,-1,absence);
        if(SystemClock.elapsedRealtime()>=bounded.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        return result;
    }
    /** A live broker-held owner token brackets the complete, unchanged raw
     * observations. No serialized task identifier alone enters this path. */
    static Map<Integer,String> readControllerInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            int targetUser,PublicPermissionControllerUi.Observation controller,LongSupplier deadline)throws Exception{
        return readControllerInitialization(windowManager,displays,activityTasks,targetUser,null,controller,deadline);
    }
    static Map<Integer,String> readControllerInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            ProfileInstallation target,PublicPermissionControllerUi.Observation controller,LongSupplier deadline)throws Exception{
        if(target==null||target.profile.userId!=10)throw new IOException("PUBLIC_AUDIT_TARGET_SCOPE_INVALID");
        return readControllerInitialization(windowManager,displays,activityTasks,target.profile.userId,target,controller,deadline);
    }
    private static Map<Integer,String> readControllerInitialization(Object windowManager,DisplayManager displays,Object activityTasks,
            int targetUser,ProfileInstallation target,PublicPermissionControllerUi.Observation controller,LongSupplier deadline)throws Exception{
        if(android.os.Build.VERSION.SDK_INT!=36||targetUser!=10||controller==null)
            throw new IOException("CONTROLLER_UI_PHYSICAL_PLATFORM_UNSUPPORTED");
        controller.recheck(BackgroundTaskOrganizer.readOnlyControllerTask(activityTasks,displays,controller.task(),controller.display(),deadline),SystemClock.elapsedRealtime());
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},deadline);
        String windows=dump(windowManager,new String[]{"-a","displays"},deadline);
        String recents=dump(am,new String[]{"-a","recents"},deadline);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})if(!before.get(id).data().equals(after.get(id).data()))throw new IOException("PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ");
        controller.recheck(BackgroundTaskOrganizer.readOnlyControllerTask(activityTasks,displays,controller.task(),controller.display(),deadline),SystemClock.elapsedRealtime());
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_READ_DEADLINE");
        return target==null?PublicOwnGroupPhysicalFence.captureControllerInitialization(activities,windows,recents,after,targetUser,controller)
                :PublicOwnGroupPhysicalFence.captureControllerInitialization(activities,windows,recents,after,target,controller);
    }
    private static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> displayFacts(DisplayManager manager)throws Exception{
        Display[] all=manager.getDisplays();if(all==null||all.length<2||all.length>32)throw new IOException("PUBLIC_AUDIT_PHYSICAL_CENSUS_UNAVAILABLE");
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> result=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        for(Display display:all){
            if(display==null||!display.isValid())throw new IOException("PUBLIC_AUDIT_PHYSICAL_DISPLAY_UNAVAILABLE");
            int id=display.getDisplayId(),type=(Integer)Display.class.getMethod("getType").invoke(display);
            if(id!=0&&id!=1){if(type!=5)throw new IOException("PUBLIC_AUDIT_UNREVIEWED_PHYSICAL_DISPLAY");continue;}
            DisplayMetrics metrics=new DisplayMetrics();display.getRealMetrics(metrics);
            String unique=(String)Display.class.getMethod("getUniqueId").invoke(display);
            PublicOwnGroupPhysicalFence.DisplayFacts row=new PublicOwnGroupPhysicalFence.DisplayFacts(id,unique,type,display.getState(),display.getRotation(),metrics.widthPixels,metrics.heightPixels);
            if(result.put(id,row)!=null)throw new IOException("PUBLIC_AUDIT_PHYSICAL_DISPLAY_DUPLICATE");
        }
        if(result.size()!=2||!result.containsKey(0)||!result.containsKey(1))throw new IOException("PUBLIC_AUDIT_PHYSICAL_CENSUS_UNAVAILABLE");return result;
    }
    private static String dump(Object service,String[] arguments,LongSupplier deadline)throws Exception{
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong()||!(service instanceof IInterface))throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_UNAVAILABLE");
        IBinder binder=((IInterface)service).asBinder();if(binder==null)throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_UNAVAILABLE");
        final ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        final AtomicReference<Throwable> failure=new AtomicReference<Throwable>();
        Thread reader=new Thread(()->{
            try(ParcelFileDescriptor.AutoCloseInputStream input=new ParcelFileDescriptor.AutoCloseInputStream(pipe[0])){
                byte[] buffer=new byte[8192];int count;
                while((count=input.read(buffer))!=-1){if(bytes.size()+count>2*1024*1024)throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_SIZE");bytes.write(buffer,0,count);}
            }catch(Throwable error){failure.set(error);}
        },"HeptaPublicPhysicalAuditRead");reader.setDaemon(true);reader.start();
        try{binder.dump(pipe[1].getFileDescriptor(),arguments);}finally{pipe[1].close();}
        long remaining=deadline.getAsLong()-SystemClock.elapsedRealtime();if(remaining>0)reader.join(remaining);
        if(reader.isAlive()){pipe[0].close();throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_DEADLINE");}
        if(failure.get()!=null)throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_FAILED",failure.get());
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_DEADLINE");
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
    }
}
