package org.trillionnium.hepta.background;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A complete Activities-bound parsing context, not a live-resource exemption.
 * A matching Recent still needs the existing same-read Binder/DM/WM proof before
 * Snapshot or History may classify it as unrelated retained state. No I/O,
 * clock, task mutation, process-liveness inference, or serialized authority. */
final class PublicRetiredRecentShape {
    final String activities;
    final ProfileInstallation target;
    final ProfileTaskFragments.Census parsed;
    private final Map<Integer,ProfileTaskFragments.EmptyTask> empty;

    PublicRetiredRecentShape(String activities,ProfileInstallation target){
        need(target!=null&&target.profile.userId==10&&target.profile.parentUserId==0,"RETAINED_RECENT_TARGET");
        this.activities=activities;this.target=target;parsed=ProfileTaskFragments.parse(activities);
        empty=ProfileTaskFragments.emptyFragmentTasks(parsed,activities);
    }
    boolean selects(PublicOwnGroupPhysicalFence.RecentRecord row){
        return secondaryHome(row)||(row!=null&&row.user==target.profile.userId&&row.uid!=target.fullUid
                &&row.display>1&&row.activityRecords!=null&&row.activityRecords.contains("TaskFragment"));
    }
    void require(PublicOwnGroupPhysicalFence.RecentRecord row,int kind,String recents){
        need(selects(row),"RETAINED_RECENT_SCOPE");
        if(secondaryHome(row)){requireHome(row,kind,recents);return;}
        ProfileTaskFragments.EmptyTask task=empty.get(row.task);
        String pkg=ProfileTargetForeground.component(row.base).split("/",2)[0];
        need(task!=null&&kind==1&&row.task>0&&row.root==row.task&&row.user==task.user
                &&row.uid==task.uid&&row.display==task.display&&row.token.equals(task.token)
                &&row.affinity.equals(task.affinity)&&row.affinity.equals(row.uid+":"+pkg)
                &&pkg.equals(task.packageName)&&!pkg.equals(target.packageName)
                &&!pkg.equals(PublicRetiredForeignObservation.OWNER)
                &&ProfileTargetForeground.component(row.activity).equals(ProfileTargetForeground.component(row.base))
                &&"10000000".equals(row.flags)&&!row.visible&&!row.hasTask,
                "RETAINED_RECENT_REMOVED_IDENTITY");
        need("true".equals(one("^    mIsRemovalRequested=(true|false)$",task.rawBlock))
                &&"false".equals(one("^    autoRemoveRecents=(true|false) isPersistable=true activityType=1$",row.rawBody))
                &&row.affinity.equals(one("^    affinity=([^\\r\\n]+)$",row.rawBody))
                &&"false".equals(one("^    hasChildPipActivity=(true|false)$",row.rawBody))
                &&"false".equals(one("^    isPerceptible=(true|false)$",row.rawBody)),
                "RETAINED_RECENT_NOT_REMOVAL_REQUESTED");
        List<String> expected=new ArrayList<String>();
        for(int i=task.fragmentHeaders.size()-1;i>=0;i--){
            String header=task.fragmentHeaders.get(i);
            Matcher fragment=single("^\\* TaskFragment\\{([0-9a-f]+) mode=([A-Za-z0-9_-]+) organizerUid=([0-9]+) organizerProc=([^ }]+)\\}$",header);
            need(Integer.parseInt(fragment.group(3))==row.uid
                    &&fragment.group(4).equals(pkg),"RETAINED_RECENT_FRAGMENT_PROCESS");
            expected.add("TaskFragment{"+fragment.group(1)+" mode="+fragment.group(2)+"}");
        }
        need(row.activityRecords.equals("["+String.join(", ",expected)+"]"),"RETAINED_RECENT_FRAGMENT_LIST");
        Matcher process=single("^    mRootProcess=ProcessRecord\\{([0-9a-f]+) ([0-9]+):([^/ ]+)/([^ }\\r\\n]+)\\}$",row.rawBody);
        long pid=Long.parseLong(process.group(2));
        need(process.group(1).length()<=32&&pid>0&&pid<=Integer.MAX_VALUE
                &&process.group(3).equals(pkg)&&row.uid%100000>=10000&&row.uid%100000<90000
                &&process.group(4).equals("u"+row.user+"a"+(row.uid%100000-10000)),
                "RETAINED_RECENT_ROOT_PROCESS_IDENTITY");
        // The original process reference is retained and cross-checked. Its
        // existence does not claim a current Activity, Window, or live display.
        // Existing full Read brackets compare the complete stable Recent body.
        PublicProfileRecentHistory.dormantRecordEvidence(row);
    }

    static boolean secondaryHome(PublicOwnGroupPhysicalFence.RecentRecord row){
        return row!=null&&row.user==0&&row.display>1
                &&Pattern.compile("(?m)^    autoRemoveRecents=(?:true|false) isPersistable=(?:true|false) activityType=2$").matcher(row.rawBody).find();
    }
    private void requireHome(PublicOwnGroupPhysicalFence.RecentRecord row,int kind,String recents){
        String pkg=ProfileTargetForeground.component(row.base).split("/",2)[0];
        need(kind==2&&row.root==row.task&&row.task>0&&row.uid>=10000&&row.uid<90000
                &&row.affinity.equals(row.uid+":"+pkg)&&pkg.equals(ProfileTargetForeground.component(row.activity).split("/",2)[0])
                &&ProfileTargetForeground.component(row.base).equals(ProfileTargetForeground.component(row.activity))
                &&!pkg.equals(target.packageName)&&!pkg.equals(PublicRetiredForeignObservation.OWNER)
                &&"10000100".equals(row.flags)&&"[]".equals(row.activityRecords)&&!row.visible&&!row.hasTask,
                "RETAINED_HOME_IDENTITY");
        need(Integer.parseInt(one("^mRecentsUid=([0-9]+)$",recents))==row.uid,
                "RETAINED_HOME_RECENTS_AUTHORITY");
        String authority=one("^mRecentsComponent=ComponentInfo\\{([^{}\\r\\n]+)\\}$",recents);
        need(pkg.equals(ProfileTargetForeground.component(authority).split("/",2)[0]),"RETAINED_HOME_RECENTS_AUTHORITY");
        Matcher intent=single("^    intent=\\{act=android\\.intent\\.action\\.MAIN cat=\\[android\\.intent\\.category\\.SECONDARY_HOME\\] flg=0x10000100 pkg=([A-Za-z0-9_.$]+) cmp=([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+)\\}$",row.rawBody);
        need(pkg.equals(intent.group(1))&&ProfileTargetForeground.component(intent.group(2)).equals(row.base)
                &&"false".equals(one("^    autoRemoveRecents=(true|false) isPersistable=true activityType=2$",row.rawBody))
                &&row.affinity.equals(one("^    affinity=([^\\r\\n]+)$",row.rawBody))
                &&"false".equals(one("^    hasChildPipActivity=(true|false)$",row.rawBody))
                &&"false".equals(one("^    isPerceptible=(true|false)$",row.rawBody)),
                "RETAINED_HOME_STATE");
        Matcher process=single("^    mRootProcess=ProcessRecord\\{([0-9a-f]+) ([0-9]+):([^/ ]+)/([^ }\\r\\n]+)\\}$",row.rawBody);
        long pid=Long.parseLong(process.group(2));
        need(process.group(1).length()<=32&&pid>0&&pid<=Integer.MAX_VALUE&&process.group(3).equals(pkg)
                &&process.group(4).equals("u0a"+(row.uid-10000)),"RETAINED_HOME_ROOT_PROCESS");
        boolean associated=false;
        for(ProfileTaskFragments.EmptyTask task:empty.values())
            associated|=task.display==row.display&&task.user==target.profile.userId&&task.uid!=target.fullUid
                    &&!task.packageName.equals(target.packageName)&&!task.packageName.equals(PublicRetiredForeignObservation.OWNER);
        need(associated,"RETAINED_HOME_NO_SAME_REMOVED_DISPLAY_CANDIDATE");
        ProfileTaskFragments.requireTaskTokenAbsent(parsed,row.task,row.token);
        PublicProfileRecentHistory.dormantRecordEvidence(row);
    }

    void requireHomeEvidence(PublicOwnGroupPhysicalFence.RecentRecord row,String windowDisplays,String windowDetails,
            java.util.Set<Integer> before,java.util.Set<Integer> after){
        need(secondaryHome(row)&&!before.contains(row.task)&&!after.contains(row.task),"RETAINED_HOME_BINDER_PRESENT");
        ProfileTaskFragments.requireTaskTokenAbsent(parsed,row.task,row.token);
        // Both complete WM dumps were parsed by the original retained-window
        // validator immediately before this extra identity cross-join.
        String token="Task\\{"+Pattern.quote(row.token)+"(?: |\\})";
        String id="Task\\{[^\\r\\n{}]* #"+row.task+"(?= |\\})";
        String windowId="(?m)^    mDisplayId=[0-9]+ taskId="+row.task+" ";
        need(!Pattern.compile(token+"|"+id).matcher(windowDisplays).find()
                &&!Pattern.compile(token+"|"+id+"|"+windowId).matcher(windowDetails).find(),
                "RETAINED_HOME_WINDOW_OR_TASK_PRESENT");
    }

    PublicOwnGroupPhysicalFence.RecentCensus parse(String raw){
        return PublicOwnGroupPhysicalFence.inspectRetainedShapeRecents(raw,this);
    }
    PublicOwnGroupPhysicalFence.RecentCensus resolve(PublicOwnGroupPhysicalFence.RecentCensus recent){
        return ProfileTaskFragments.resolve(recent,activities,parsed);
    }
    PublicOwnGroupPhysicalFence.RecentCensus resolveCurrent(PublicOwnGroupPhysicalFence.RecentCensus recent,
            long started,long deadline,java.util.function.LongSupplier clock){
        return ProfileTaskFragments.resolveCurrent(recent,activities,target,started,deadline,clock,parsed);
    }
    private static Matcher single(String regex,String raw){
        Matcher m=Pattern.compile(regex,Pattern.MULTILINE).matcher(raw);
        need(m.find(),"RETAINED_RECENT_FIELD_MISSING");
        // Keep an independent matcher so duplicate detection cannot invalidate groups.
        Matcher value=Pattern.compile(regex,Pattern.MULTILINE).matcher(raw);need(value.find(),"RETAINED_RECENT_FIELD_MISSING");
        need(!m.find(),"RETAINED_RECENT_FIELD_DUPLICATE");return value;
    }
    private static String one(String regex,String raw){return single(regex,raw).group(1);}
    private static void need(boolean value,String code){if(!value)throw new IllegalArgumentException(code);}
}
