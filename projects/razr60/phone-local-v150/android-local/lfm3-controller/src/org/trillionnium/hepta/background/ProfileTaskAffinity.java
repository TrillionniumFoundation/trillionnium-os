package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** Exact launch-Activity affinity from the current, APK-bound PM read. This
 * value is never deserialized into a current read or a task capability. */
final class ProfileTaskAffinity {
    private static final String SCHEMA="hepta.resolved-launch-affinity.v1";
    final ProfileInstallation target;
    final String declared,resolved;
    private ProfileTaskAffinity(ProfileInstallation target,ProfileTaskPolicy.Activity actual){
        need(target!=null&&actual!=null&&target.packageName.equals(actual.packageName)
                &&target.component.equals(actual.component)&&target.fullUid==actual.uid
                &&actual.uid/100000==target.profile.userId&&actual.targetActivity==null
                &&actual.sourceDir!=null&&actual.sourceDir.startsWith("/")
                &&actual.sourceDir.length()<=4096,"PROFILE_AFFINITY_ACTIVITY_IDENTITY");
        this.target=target;declared=actual.affinity;resolved=normalize(target.fullUid,declared);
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
        return other!=null&&target.same(other.target)&&declared.equals(other.declared)&&resolved.equals(other.resolved);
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
    Map<String,Object> evidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SCHEMA);
        out.put("target_sha256",target.sha256);out.put("apk_set_sha256",target.apkSetSha256);
        out.put("full_uid",target.fullUid);out.put("component",target.component);
        out.put("activity_info_task_affinity",declared);out.put("resolved_task_affinity",resolved);
        out.put("serialized_value_grants_authority",false);return Collections.unmodifiableMap(out);
    }
    /** Terminal/archive data validation only. No current instance is returned.
     * Every later live read still needs its independently obtained PM binding. */
    static void requireRecorded(ProfileInstallation target,JSONObject value,String affinity)throws Exception{
        PublicProfileBusinessAbsenceRecovery.keys(value,"schema","target_sha256","apk_set_sha256","full_uid",
                "component","activity_info_task_affinity","resolved_task_affinity","serialized_value_grants_authority");
        need(target!=null&&SCHEMA.equals(PublicProfileBusinessAbsenceRecovery.string(value,"schema"))
                &&target.sha256.equals(PublicProfileBusinessAbsenceRecovery.string(value,"target_sha256"))
                &&target.apkSetSha256.equals(PublicProfileBusinessAbsenceRecovery.string(value,"apk_set_sha256"))
                &&target.fullUid==PublicProfileBusinessAbsenceRecovery.number(value,"full_uid")
                &&target.component.equals(PublicProfileBusinessAbsenceRecovery.string(value,"component"))
                &&Boolean.FALSE.equals(value.get("serialized_value_grants_authority")),"PROFILE_AFFINITY_RECORDED_IDENTITY");
        String normalized=normalize(target.fullUid,PublicProfileBusinessAbsenceRecovery.string(value,"activity_info_task_affinity"));
        need(normalized.equals(affinity)&&normalized.equals(PublicProfileBusinessAbsenceRecovery.string(value,"resolved_task_affinity")),
                "PROFILE_AFFINITY_RECORDED_VALUE");
    }
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
}
