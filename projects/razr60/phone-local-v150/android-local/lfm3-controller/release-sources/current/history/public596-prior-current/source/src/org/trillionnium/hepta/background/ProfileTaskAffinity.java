package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** Exact launch-Activity affinity from the current, APK-bound PM read. This
 * value is never deserialized into a current read or a task capability. */
final class ProfileTaskAffinity {
    private static final String SCHEMA="hepta.resolved-launch-affinity.v1";
    private static final String ALIAS_SCHEMA="hepta.resolved-launch-alias-affinity.v1";
    final ProfileInstallation target;
    final ProfileTaskPolicy.Activity activity;
    final String declared,resolved,realComponent;
    final boolean alias;
    private ProfileTaskAffinity(ProfileInstallation target,ProfileTaskPolicy.Activity actual){
        need(target!=null&&actual!=null&&target.packageName.equals(actual.packageName)
                &&target.component.equals(actual.component)&&target.fullUid==actual.uid
                &&actual.uid/100000==target.profile.userId
                &&actual.sourceDir!=null&&actual.sourceDir.startsWith("/")
                &&actual.sourceDir.length()<=4096,"PROFILE_AFFINITY_ACTIVITY_IDENTITY");
        try{actual.requireIdentity(target);}catch(ProfileTaskPolicy.Refusal rejected){
            throw new IllegalArgumentException("PROFILE_AFFINITY_ACTIVITY_IDENTITY",rejected);
        }
        this.target=target;activity=actual;declared=actual.affinity;resolved=normalize(target.fullUid,declared);
        alias=actual.isAlias();realComponent=actual.realComponent();
    }
    static ProfileTaskAffinity current(ProfileInstallation target,ProfileTaskPolicy.Activity actual){
        return new ProfileTaskAffinity(target,actual);
    }
    /** PM usually supplies the unqualified string. TaskInfo may already carry
     * ActivityRecord's UID prefix. Accept exactly that full prefix once; a
     * different numeric prefix, duplicate prefix or malformed value is refused. */
    static String normalize(int uid,String value){
        need(uid>0&&value!=null&&value.length()>0&&value.length()<=512,"PROFILE_AFFINITY_VALUE");
        String prefix=uid+":";
        String suffix=value.startsWith(prefix)?value.substring(prefix.length()):value;
        need(suffix.matches("[A-Za-z_.$][A-Za-z0-9_.$]*(?::[A-Za-z_.$][A-Za-z0-9_.$]*)*"),
                "PROFILE_AFFINITY_VALUE");
        return prefix+suffix;
    }
    boolean same(ProfileTaskAffinity other){
        return other!=null&&target.same(other.target)&&declared.equals(other.declared)&&resolved.equals(other.resolved)
                &&alias==other.alias&&realComponent.equals(other.realComponent);
    }
    boolean matches(ProfileInstallation expected,String component,String value){
        need(expected!=null&&target.same(expected),"PROFILE_AFFINITY_INSTALLATION_CHANGED");
        return target.component.equals(component)&&resolved.equals(value);
    }
    static boolean owned(ProfileTaskAffinity current,ProfileInstallation target,String component,String value){
        return current==null?(target.fullUid+":"+target.packageName).equals(value):current.matches(target,component,value);
    }
    static boolean dormant(ProfileTaskAffinity current,ProfileInstallation target,String component,String value){
        if(current!=null)return current.matches(target,component,value);
        return value!=null&&value.startsWith(target.fullUid+":")
                &&value.substring(String.valueOf(target.fullUid).length()+1).matches("[A-Za-z0-9_.$]+");
    }
    static boolean real(ProfileTaskAffinity current,ProfileInstallation target,String component){
        if(current==null)return target.component.equals(component);
        need(current.target.same(target),"PROFILE_AFFINITY_INSTALLATION_CHANGED");
        return current.realComponent.equals(component);
    }
    static boolean components(ProfileTaskAffinity current,ProfileInstallation target,String base,String activity){
        return target.component.equals(base)&&real(current,target,activity);
    }
    /** TaskInfo's base activity can retain the launch alias while the actual
     * ActivityRecord names its target. This exact pair is the sole extra case. */
    static boolean baseActivity(ProfileTaskAffinity current,ProfileInstallation target,String taskInfo,String record){
        if(java.util.Objects.equals(taskInfo,record))return true;
        return current!=null&&current.alias&&current.target.same(target)
                &&target.component.equals(taskInfo)&&current.realComponent.equals(record);
    }
    /** Global RootTaskInfo may retain the launch alias as topActivity while
     * organizer TaskInfo reports its real Activity. Permit only that exact
     * directional pair from this snapshot's current PM alias binding. The
     * caller still verifies the root/leaf identity, UID, display and original
     * alias task components; neither serialized target data nor package-name
     * equality alone establishes this correspondence. */
    static boolean globalTopActivity(ProfileTaskAffinity current,ProfileInstallation target,
            String globalTop,String taskInfoTop){
        if(java.util.Objects.equals(globalTop,taskInfoTop))return true;
        return current!=null&&current.alias&&current.target.same(target)
                &&target.component.equals(globalTop)&&current.realComponent.equals(taskInfoTop);
    }
    boolean originalTask(ProfileInstallation expected,BackgroundOwnedSingleTask.Task task){
        need(target.same(expected),"PROFILE_AFFINITY_INSTALLATION_CHANGED");
        return !alias||task!=null&&target.component.equals(task.intentComponent)
                &&realComponent.equals(task.real)&&target.component.equals(task.orig);
    }
    Map<String,Object> evidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",alias?ALIAS_SCHEMA:SCHEMA);
        out.put("target_sha256",target.sha256);out.put("apk_set_sha256",target.apkSetSha256);
        out.put("full_uid",target.fullUid);out.put("component",target.component);
        out.put("activity_info_task_affinity",declared);out.put("resolved_task_affinity",resolved);
        if(alias)out.put("real_activity_component",realComponent);
        out.put("serialized_value_grants_authority",false);return Collections.unmodifiableMap(out);
    }
    /** Terminal/archive data validation only. No current instance is returned.
     * Every later live read still needs its independently obtained PM binding. */
    static void requireRecorded(ProfileInstallation target,JSONObject value,String affinity)throws Exception{
        boolean alias=ALIAS_SCHEMA.equals(PublicProfileBusinessAbsenceRecovery.string(value,"schema"));
        String[] fields=alias?new String[]{"schema","target_sha256","apk_set_sha256","full_uid","component",
                "activity_info_task_affinity","resolved_task_affinity","serialized_value_grants_authority","real_activity_component"}
                :new String[]{"schema","target_sha256","apk_set_sha256","full_uid","component",
                "activity_info_task_affinity","resolved_task_affinity","serialized_value_grants_authority"};
        PublicProfileBusinessAbsenceRecovery.keys(value,fields);
        need(target!=null&&(alias||SCHEMA.equals(PublicProfileBusinessAbsenceRecovery.string(value,"schema")))
                &&target.sha256.equals(PublicProfileBusinessAbsenceRecovery.string(value,"target_sha256"))
                &&target.apkSetSha256.equals(PublicProfileBusinessAbsenceRecovery.string(value,"apk_set_sha256"))
                &&target.fullUid==PublicProfileBusinessAbsenceRecovery.number(value,"full_uid")
                &&target.component.equals(PublicProfileBusinessAbsenceRecovery.string(value,"component"))
                &&Boolean.FALSE.equals(value.get("serialized_value_grants_authority")),"PROFILE_AFFINITY_RECORDED_IDENTITY");
        if(alias){String real=PublicProfileBusinessAbsenceRecovery.string(value,"real_activity_component");
            need(target instanceof ExplicitProfileTarget&&!target.component.equals(real)
                    &&real.startsWith(target.packageName+"/")&&real.length()<=512
                    &&real.substring(target.packageName.length()+1).matches("[A-Za-z_$][A-Za-z0-9_.$]*"),
                    "PROFILE_ALIAS_RECORDED_COMPONENT");
        }
        String normalized=normalize(target.fullUid,PublicProfileBusinessAbsenceRecovery.string(value,"activity_info_task_affinity"));
        need(normalized.equals(affinity)&&normalized.equals(PublicProfileBusinessAbsenceRecovery.string(value,"resolved_task_affinity")),
                "PROFILE_AFFINITY_RECORDED_VALUE");
    }
    /** Terminal/archive format validation only; this returns no current value. */
    static void requireRecordedComponents(ProfileInstallation target,JSONObject value,String affinity,
            String base,String activity)throws Exception{
        requireRecorded(target,value,affinity);
        boolean alias=ALIAS_SCHEMA.equals(PublicProfileBusinessAbsenceRecovery.string(value,"schema"));
        need(target.component.equals(base)&&(alias?PublicProfileBusinessAbsenceRecovery.string(value,"real_activity_component")
                :target.component).equals(activity),"PROFILE_AFFINITY_RECORDED_COMPONENTS");
    }
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
}
