package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Current PM-bound classification of pre-existing empty, unassigned Recent
 * records. This is not a task Binder, removal capability or archived launch
 * grant. The original all-ID/token guards still require a wholly new owner. */
public final class SelectedUnassignedRecents {
    public static final String CUSTODY="hepta.public-profile-selected-unassigned-history.v1";
    static final int MAX_SELECTED_ROWS=32,MAX_BASELINE_IDS=512;
    static final String SNAPSHOT="hepta.public-profile-selected-unassigned-recents.v1";
    static final String CURRENT="hepta.current-selected-unassigned-recent.v1";
    static final String PRESERVED="hepta.preserved-selected-unassigned-history.v1";
    static final String FRESH="hepta.retained-selected-unassigned-fresh-history.v1";
    static final String INTERVAL="hepta.retained-selected-unassigned-cleanup-interval.v1";
    private static final String LAUNCH="hepta.selected-unassigned-launch-activity.v1";
    final ProfileInstallation target;
    private final ProfileTaskPolicy.Activity activity;
    private final ProfileTaskAffinity affinity;
    private SelectedUnassignedRecents(ProfileInstallation target,ProfileTaskAffinity actual)throws Exception{
        need(target instanceof ExplicitProfileTarget&&!ContactsReadOnlyPlan.applies(target)
                &&actual!=null&&actual.target.same(target),"UNASSIGNED_RECENT_EXPLICIT_CURRENT_PM_REQUIRED");
        ProfileTaskPolicy.Activity launch=actual.activity;
        need(launch!=null,"UNASSIGNED_RECENT_CURRENT_ACTIVITY_REQUIRED");
        launch.requireEligible(target);
        need(!launch.isAlias()&&launch.targetActivity==null
                &&(launch.launchMode==0||launch.launchMode==1)&&launch.documentMode==0
                &&(target.fullUid+":"+target.packageName).equals(actual.resolved),
                "UNASSIGNED_RECENT_NEW_TASK_MODE_REQUIRED");
        this.target=target;activity=launch;affinity=actual;
    }
    static SelectedUnassignedRecents current(ProfileInstallation target,ProfileTaskPolicy.Snapshot live)throws Exception{
        need(live!=null,"UNASSIGNED_RECENT_LIVE_CENSUS_REQUIRED");
        return new SelectedUnassignedRecents(target,live.launchAffinity(target));
    }
    /** Discovery does not grant admission. The returned read must still perform
     * the complete live/Recent pair, preservation and original-ID guards. */
    static SelectedUnassignedRecents detect(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot live)throws Exception{
        if(!(target instanceof ExplicitProfileTarget)||ContactsReadOnlyPlan.applies(target))return null;
        PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
        for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())
            if(row.user==target.profile.userId&&row.uid==target.fullUid&&row.display==-1)
                return current(target,live);
        return null;
    }
    void requireCurrent(ProfileInstallation expected,ProfileTaskPolicy.Snapshot live)throws Exception{
        SelectedUnassignedRecents actual=current(expected,live);
        need(target.same(expected)&&activity.same(actual.activity)&&affinity.same(actual.affinity),
                "UNASSIGNED_RECENT_CURRENT_PM_CHANGED");
    }
    void requireRow(PublicOwnGroupPhysicalFence.RecentRecord row,ProfileTaskPolicy.Snapshot live)throws Exception{
        requireCurrent(target,live);
        need(row!=null&&!live.allIds.contains(row.task),"UNASSIGNED_RECENT_BECAME_LIVE");
        requireShape(row,target);
    }
    static void requireShape(PublicOwnGroupPhysicalFence.RecentRecord row,ProfileInstallation target){
        need(target instanceof ExplicitProfileTarget&&row!=null&&row.user==10&&row.user==target.profile.userId
                &&row.uid==target.fullUid&&row.uid/100000==row.user&&row.task>0&&row.root==row.task
                &&row.display==-1&&row.token.matches("[0-9a-f]{1,32}")
                &&target.component.equals(row.base)&&target.component.equals(row.activity)
                &&(row.uid+":"+target.packageName).equals(row.affinity)
                &&row.label.equals("Task{"+row.token+" #"+row.task+" type=undefined A="+row.affinity+"}")
                &&"10200000".equals(row.flags)&&"[]".equals(row.activityRecords)
                &&!row.visible&&!row.hasTask,"UNASSIGNED_RECENT_COMPLETE_IDENTITY");
        need(row.affinity.equals(one("^    affinity=([^\\r\\n]+)$",row.rawBody))
                &&"false isPersistable=true activityType=0".equals(one("^    autoRemoveRecents=([^\\r\\n]+)$",row.rawBody))
                &&"false".equals(one("^    hasChildPipActivity=(true|false)$",row.rawBody))
                &&"false".equals(one("^    mHasBeenVisible=(true|false)$",row.rawBody))
                &&"false".equals(one("^    isPerceptible=(true|false)$",row.rawBody))
                &&!Pattern.compile("(?m)^\\s*mRootProcess\\b").matcher(row.rawBody).find(),
                "UNASSIGNED_RECENT_NOT_EMPTY");
        String component=one("^    intent=\\{act=android\\.intent\\.action\\.MAIN cat=\\[android\\.intent\\.category\\.LAUNCHER\\] flg=0x10200000 cmp=([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+)\\}$",row.rawBody);
        int slash=component.indexOf('/');
        if(component.charAt(slash+1)=='.')component=component.substring(0,slash+1)+component.substring(0,slash)+component.substring(slash+1);
        need(target.component.equals(component),"UNASSIGNED_RECENT_MAIN_LAUNCHER_IDENTITY");
    }
    Map<String,Object> evidence(){
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema",LAUNCH);value.put("target_sha256",target.sha256);value.put("apk_set_sha256",target.apkSetSha256);
        value.put("user_id",target.profile.userId);value.put("full_uid",target.fullUid);value.put("component",target.component);
        value.put("source_dir",activity.sourceDir);value.put("resolved_task_affinity",affinity.resolved);
        value.put("launch_mode",activity.launchMode);value.put("document_launch_mode",activity.documentMode);
        value.put("alias",false);value.put("capability",ExplicitProfileTarget.CAPABILITY);
        value.put("new_task_multiple_task_flags",0x18000000);value.put("serialized_value_grants_authority",false);
        return Collections.unmodifiableMap(value);
    }
    static void requireRecordedLaunch(JSONObject value,ProfileInstallation target)throws Exception{
        PublicProfileBusinessAbsenceRecovery.keys(value,"schema","target_sha256","apk_set_sha256","user_id","full_uid","component",
                "source_dir","resolved_task_affinity","launch_mode","document_launch_mode","alias","capability",
                "new_task_multiple_task_flags","serialized_value_grants_authority");
        long mode=number(value,"launch_mode");
        need(target instanceof ExplicitProfileTarget&&!ContactsReadOnlyPlan.applies(target)
                &&LAUNCH.equals(value.get("schema"))&&target.sha256.equals(value.get("target_sha256"))
                &&target.apkSetSha256.equals(value.get("apk_set_sha256"))&&number(value,"user_id")==target.profile.userId
                &&number(value,"full_uid")==target.fullUid&&target.component.equals(value.get("component"))
                &&value.get("source_dir") instanceof String&&value.getString("source_dir").startsWith("/")
                &&value.getString("source_dir").length()<=4096
                &&(target.fullUid+":"+target.packageName).equals(value.get("resolved_task_affinity"))
                &&(mode==0||mode==1)&&number(value,"document_launch_mode")==0
                &&Boolean.FALSE.equals(value.get("alias"))&&ExplicitProfileTarget.CAPABILITY.equals(value.get("capability"))
                &&number(value,"new_task_multiple_task_flags")==0x18000000
                &&Boolean.FALSE.equals(value.get("serialized_value_grants_authority")),"UNASSIGNED_RECORDED_LAUNCH_SCOPE");
    }
    static Map<Integer,JSONObject> terminalRecords(JSONArray values,ProfileInstallation target,Set<Integer> baseline,
            Set<Integer> owned,int display)throws Exception{
        need(target instanceof ExplicitProfileTarget&&baseline!=null&&owned!=null&&(display==-1||display>1)
                &&values.length()>0&&values.length()<=MAX_SELECTED_ROWS,"UNASSIGNED_TERMINAL_RECORD_BOUND");
        Map<Integer,JSONObject> out=new LinkedHashMap<Integer,JSONObject>();Set<String> tokens=new HashSet<String>();
        for(int n=0;n<values.length();n++){
            JSONObject row=values.getJSONObject(n);
            PublicProfileBusinessAbsenceRecovery.keys(row,"task_id","task_token","user_id","full_uid","root_task_id",
                    "last_display_id","label","label_affinity","affinity","root_affinity","base_component",
                    "activity_component","intent_flags","activities","last_active_time","inactive_seconds",
                    "visible_recent","visible_has_task","stable_body_sha256","resolved_launch_affinity");
            long id=number(row,"task_id");String token=string(row,"task_token"),affinity=target.fullUid+":"+target.packageName;
            need(id>0&&id<=Integer.MAX_VALUE&&baseline.contains((int)id)&&!owned.contains((int)id)
                    &&out.put((int)id,row)==null&&token.matches("[0-9a-f]{1,32}")&&tokens.add(token)
                    &&number(row,"root_task_id")==id&&number(row,"last_display_id")==-1
                    &&number(row,"user_id")==target.profile.userId&&number(row,"full_uid")==target.fullUid
                    &&target.component.equals(row.get("base_component"))&&target.component.equals(row.get("activity_component"))
                    &&"10200000".equals(row.get("intent_flags"))&&"[]".equals(row.get("activities"))
                    &&Boolean.FALSE.equals(row.get("visible_recent"))&&row.get("visible_has_task")==JSONObject.NULL
                    &&affinity.equals(row.get("affinity"))&&affinity.equals(row.get("label_affinity"))
                    &&("Task{"+token+" #"+id+" type=undefined A="+affinity+"}").equals(row.get("label"))
                    &&string(row,"root_affinity").length()<=1024&&number(row,"last_active_time")>=0
                    &&number(row,"inactive_seconds")>=0&&ProfileIdentity.hash(string(row,"stable_body_sha256")),
                    "UNASSIGNED_TERMINAL_RECORD_IDENTITY");
            JSONObject a=row.getJSONObject("resolved_launch_affinity");
            need("hepta.resolved-launch-affinity.v1".equals(a.get("schema")),"UNASSIGNED_TERMINAL_ALIAS_FORBIDDEN");
            ProfileTaskAffinity.requireRecordedComponents(target,a,affinity,target.component,target.component);
        }
        return out;
    }
    static void requireRecordPair(JSONArray before,JSONArray after,ProfileInstallation target,Set<Integer> baseline,
            Set<Integer> owned,int display,long start,long end)throws Exception{
        need(start>=0&&end>=start,"UNASSIGNED_TERMINAL_CLOCK");
        Map<Integer,JSONObject> first=terminalRecords(before,target,baseline,owned,display),
                last=terminalRecords(after,target,baseline,owned,display);
        need(first.keySet().equals(last.keySet()),"UNASSIGNED_TERMINAL_MEMBERSHIP");
        long budget=(end-start)/1000+2;
        for(int id:first.keySet()){
            JSONObject a=new JSONObject(first.get(id).toString()),b=new JSONObject(last.get(id).toString());
            long old=number(a,"inactive_seconds"),now=number(b,"inactive_seconds");
            need(now>=old&&now-old<=budget,"UNASSIGNED_TERMINAL_AGE");
            a.remove("inactive_seconds");b.remove("inactive_seconds");
            need(PublicProfileBusinessAbsenceRecovery.same(a,b),"UNASSIGNED_TERMINAL_IDENTITY_CHANGED");
        }
    }
    public static void requireCustody(JSONObject history,ProfileInstallation target,Set<Integer> baseline,
            Set<Integer> owned,int display,long before,long after)throws Exception{
        need(CUSTODY.equals(history.get("schema"))&&target.sha256.equals(history.get("target_sha256"))
                &&number(history,"target_full_uid")==target.fullUid&&number(history,"target_user_id")==target.profile.userId
                &&Boolean.FALSE.equals(history.get("target_recents_absent"))
                &&Boolean.FALSE.equals(history.get("serialized_history_grants_admission")),"UNASSIGNED_TERMINAL_TARGET");
        requireRecordedLaunch(history.getJSONObject("selected_unassigned_launch_activity"),target);
        requireRecordPair(history.getJSONArray("preserved_selected_unassigned_records"),
                history.getJSONArray("current_preserved_selected_unassigned_records"),target,baseline,owned,display,before,after);
    }

    static final String ATTEMPT="hepta.retained-selected-unassigned-cleanup-attempt.v1";
    /** Original private journal data only. This contains no task Binder, PM
     * object or operation capability; it may only restrict absence recovery. */
    static final class Original {
        final ProfileInstallation target;
        final long began,last;
        final Set<Integer> baseline,owned;
        final String protectedHash;
        private final String records,launch;
        private Original(JSONObject h,ExplicitReadOnlyContract.Lease lease)throws Exception{
            PublicProfileBusinessAbsenceRecovery.keys(h,"schema","target_sha256","target_full_uid","target_user_id",
                    "preserved_selected_unassigned_records","current_preserved_selected_unassigned_records",
                    "selected_unassigned_launch_activity","target_recents_absent","serialized_history_grants_admission",
                    "foreign_dormant_history_preserved","nonphysical_history_preserved","history_refusal_latched",
                    "history_refusal_reason","history_preservation_scope","physical_history_frozen",
                    "unrelated_physical_history_changes_observed","recents_presentation_changes_observed",
                    "protected_history_sha256","current_protected_history_sha256","baseline_elapsed_ms",
                    "current_elapsed_ms","baseline_raw_sha256","current_raw_sha256","nonowned_history_sha256",
                    "baseline_task_ids","owned_task_ids","owned_target_absent","serialized_task_ids_grant_authority");
            need(lease.contactsPlan==null&&lease.spawned&&lease.display>1,"UNASSIGNED_RECOVERY_ORIGINAL_NOT_PERSISTED");
            target=lease.target;began=number(h,"baseline_elapsed_ms");last=number(h,"current_elapsed_ms");
            need(began>=lease.created&&began<lease.expires&&last>=began,"UNASSIGNED_RECOVERY_ORIGINAL_CLOCK");
            baseline=ids(h.getJSONArray("baseline_task_ids"));owned=ids(h.getJSONArray("owned_task_ids"));
            need(Collections.disjoint(baseline,owned),"UNASSIGNED_RECOVERY_ORIGINAL_OWNED_COLLISION");
            requireCustody(h,target,baseline,owned,lease.display,began,last);
            for(String key:new String[]{"foreign_dormant_history_preserved","nonphysical_history_preserved",
                    "history_refusal_latched","physical_history_frozen","unrelated_physical_history_changes_observed",
                    "recents_presentation_changes_observed","owned_target_absent","serialized_task_ids_grant_authority"})
                need(h.get(key) instanceof Boolean,"UNASSIGNED_RECOVERY_ORIGINAL_BOOLEAN");
            boolean failed=h.getBoolean("history_refusal_latched"),physical=h.getBoolean("unrelated_physical_history_changes_observed"),
                    presentation=h.getBoolean("recents_presentation_changes_observed");
            Object reason=h.get("history_refusal_reason");
            need(h.getBoolean("nonphysical_history_preserved")==!failed
                    &&h.getBoolean("foreign_dormant_history_preserved")==(!failed&&!physical&&!presentation)
                    &&(reason==JSONObject.NULL||reason instanceof String&&((String)reason).length()<=4096)
                    &&(!failed||reason instanceof String)
                    &&"nonphysical_and_unresolved_recents".equals(h.get("history_preservation_scope"))
                    &&Boolean.FALSE.equals(h.get("physical_history_frozen"))
                    &&Boolean.FALSE.equals(h.get("serialized_task_ids_grant_authority")),
                    "UNASSIGNED_RECOVERY_ORIGINAL_HISTORY_DOMAIN");
            for(String key:new String[]{"protected_history_sha256","current_protected_history_sha256",
                    "baseline_raw_sha256","current_raw_sha256","nonowned_history_sha256"})
                need(ProfileIdentity.hash(string(h,key)),"UNASSIGNED_RECOVERY_ORIGINAL_HASH");
            protectedHash=string(h,"protected_history_sha256");
            records=h.getJSONArray("preserved_selected_unassigned_records").toString();
            launch=h.getJSONObject("selected_unassigned_launch_activity").toString();
        }
        void requireClock(ExplicitReadOnlyContract.Lease lease,int boot,long now){
            // A reboot changes the elapsed-time/age domain. Do not manufacture
            // a prior clock or permit a missing baseline after independent trim.
            need(boot==lease.boot&&now>=last,"UNASSIGNED_RECOVERY_ORIGINAL_BOOT_OR_CLOCK");
        }
        void requireCurrent(JSONObject evidence,long observed)throws Exception{
            need(SNAPSHOT.equals(evidence.get("schema"))&&observed>=last
                    &&PublicProfileBusinessAbsenceRecovery.same(new JSONObject(launch),
                        evidence.getJSONObject("selected_unassigned_launch_activity")),
                    "UNASSIGNED_RECOVERY_CURRENT_LAUNCH_CHANGED");
            requireRecordPair(new JSONArray(records),evidence.getJSONArray("preserved_selected_unassigned_records"),
                    target,baseline,owned,-1,began,observed);
        }
        void requireCurrentLaunch(SelectedUnassignedRecents current)throws Exception{
            need(current!=null&&target.same(current.target)&&PublicProfileBusinessAbsenceRecovery.same(
                    new JSONObject(launch),new JSONObject(current.evidence())),"UNASSIGNED_RECOVERY_CURRENT_PM_CHANGED");
        }
    }
    static Original original(ExplicitReadOnlyContract.Lease lease)throws Exception{
        JSONObject response=lease.json().optJSONObject("last_response");
        if(response==null)return null;
        JSONObject direct=response.optJSONObject("public_profile_recent_history");
        JSONObject cleanup=response.optJSONObject("profile_cleanup");
        JSONObject terminal=cleanup==null?null:cleanup.optJSONObject("public_foreign_recent_history");
        boolean a=direct!=null&&CUSTODY.equals(direct.optString("schema")),
                b=terminal!=null&&CUSTODY.equals(terminal.optString("schema"));
        if(!a&&!b)return null;
        if(direct!=null&&terminal!=null)need(PublicProfileBusinessAbsenceRecovery.same(direct,terminal),
                "UNASSIGNED_RECOVERY_ORIGINAL_HISTORY_DISAGREES");
        return new Original(a?direct:terminal,lease);
    }
    /** Replay data for one already validated complete recovery sample. It has
     * no in-process PM binding, cannot seed Baseline and grants no launch. */
    static final class Recorded {
        final Map<String,Object> launch,read;
        final long observed;
        private final Map<Integer,String> rows;
        private Recorded(JSONObject value,ProfileInstallation target,String raw,Set<Integer> attached,
                long sampleStarted,long sampleFinished,long operationDeadline)throws Exception{
            need(SNAPSHOT.equals(value.get("schema"))&&attached!=null,"UNASSIGNED_REPLAY_DOMAIN");
            JSONObject launchValue=value.getJSONObject("selected_unassigned_launch_activity");
            requireRecordedLaunch(launchValue,target);launch=map(launchValue);
            PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
            census.requireHistoryCandidatesDetached(attached);
            Map<Integer,JSONObject> input=terminalRecords(value.getJSONArray("preserved_selected_unassigned_records"),
                    target,census.allIds,Collections.<Integer>emptySet(),-1);
            Set<Integer> expected=new java.util.LinkedHashSet<Integer>();
            for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())
                if(row.user==target.profile.userId&&row.uid==target.fullUid){
                    requireShape(row,target);need(!attached.contains(row.task),"UNASSIGNED_REPLAY_ATTACHED");
                    expected.add(row.task);
                }
            need(input.keySet().equals(expected),"UNASSIGNED_REPLAY_CURRENT_MEMBERSHIP");
            Map<Integer,String> fixed=new LinkedHashMap<Integer,String>();
            for(Map.Entry<Integer,JSONObject> entry:input.entrySet())fixed.put(entry.getKey(),entry.getValue().toString());
            rows=Collections.unmodifiableMap(fixed);
            JSONObject r=value.getJSONObject("current_read");
            PublicProfileBusinessAbsenceRecovery.keys(r,"schema","selected_unassigned_launch_activity","target_sha256","user_id",
                    "full_uid","census_sha256","read_started_elapsed_ms","read_observed_elapsed_ms",
                    "normal_operation_deadline_elapsed_ms","selected_unassigned_count","selected_unassigned_records",
                    "history_excluded","task_adoption_or_removal_authority","same_app_launch_admitted",
                    "historical_receipt_used_as_authority","old_cleanup_known_changed","atomic_new_instance_guaranteed");
            long began=number(r,"read_started_elapsed_ms");observed=number(r,"read_observed_elapsed_ms");
            need(CURRENT.equals(r.get("schema"))&&target.sha256.equals(r.get("target_sha256"))
                    &&number(r,"user_id")==target.profile.userId&&number(r,"full_uid")==target.fullUid
                    &&census.rawSha256.equals(r.get("census_sha256"))
                    &&PublicProfileBusinessAbsenceRecovery.same(launchValue,r.getJSONObject("selected_unassigned_launch_activity"))
                    &&number(r,"normal_operation_deadline_elapsed_ms")==operationDeadline
                    &&began>=sampleStarted&&observed>=began&&observed-began<1500&&observed<operationDeadline
                    &&observed<=sampleFinished&&number(r,"selected_unassigned_count")==expected.size(),
                    "UNASSIGNED_REPLAY_CURRENT_READ_CLOCK_OR_SCOPE");
            for(String key:new String[]{"history_excluded","task_adoption_or_removal_authority","same_app_launch_admitted",
                    "historical_receipt_used_as_authority","old_cleanup_known_changed","atomic_new_instance_guaranteed"})
                need(Boolean.FALSE.equals(r.get(key)),"UNASSIGNED_REPLAY_CURRENT_READ_AUTHORITY");
            JSONArray recorded=r.getJSONArray("selected_unassigned_records");need(recorded.length()==expected.size(),"UNASSIGNED_REPLAY_CURRENT_READ_COUNT");
            int n=0;
            for(int id:expected){
                JSONObject v=recorded.getJSONObject(n++);PublicProfileBusinessAbsenceRecovery.keys(v,"task_id","task_dump_token","last_display_id","raw_body_sha256");
                PublicOwnGroupPhysicalFence.RecentRecord actual=census.records.get(id);
                need(number(v,"task_id")==id&&actual.token.equals(v.get("task_dump_token"))
                        &&number(v,"last_display_id")==-1&&ProfileIdentity.sha(actual.rawBody).equals(v.get("raw_body_sha256")),
                        "UNASSIGNED_REPLAY_CURRENT_READ_ROW");
            }
            read=map(r);
        }
        Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> records(PublicOwnGroupPhysicalFence.RecentCensus census,ProfileInstallation target){
            Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.RecentRecord>();
            for(int id:rows.keySet()){
                PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(id);
                requireShape(row,target);out.put(id,row);
            }
            return Collections.unmodifiableMap(out);
        }
        Map<String,Object> affinity(int id)throws Exception{
            need(rows.containsKey(id),"UNASSIGNED_REPLAY_AFFINITY_MISSING");
            return map(new JSONObject(rows.get(id)).getJSONObject("resolved_launch_affinity"));
        }
    }
    static Recorded recorded(JSONObject value,ProfileInstallation target,String raw,Set<Integer> attached,
            long sampleStarted,long sampleFinished,long operationDeadline)throws Exception{
        return new Recorded(value,target,raw,attached,sampleStarted,sampleFinished,operationDeadline);
    }
    private static Set<Integer> ids(JSONArray values)throws Exception{
        need(values.length()<=MAX_BASELINE_IDS,"UNASSIGNED_RECOVERY_ID_BOUND");
        Set<Integer> out=new java.util.LinkedHashSet<Integer>();
        for(int i=0;i<values.length();i++){
            Object value=values.get(i);need(value instanceof Integer||value instanceof Long,"UNASSIGNED_RECOVERY_ID_TYPE");
            long id=((Number)value).longValue();need(id>0&&id<=Integer.MAX_VALUE&&out.add((int)id),"UNASSIGNED_RECOVERY_ID");
        }
        return Collections.unmodifiableSet(out);
    }
    private static Map<String,Object> map(JSONObject value)throws Exception{
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        java.util.Iterator<String> keys=value.keys();
        while(keys.hasNext()){String key=keys.next();out.put(key,immutable(value.get(key)));}
        return Collections.unmodifiableMap(out);
    }
    private static Object immutable(Object value)throws Exception{
        if(value instanceof JSONObject)return map((JSONObject)value);
        if(value instanceof JSONArray){
            java.util.List<Object> out=new java.util.ArrayList<Object>();JSONArray a=(JSONArray)value;
            for(int i=0;i<a.length();i++)out.add(immutable(a.get(i)));return Collections.unmodifiableList(out);
        }
        return value;
    }

    private static long number(JSONObject value,String name)throws Exception{return PublicProfileBusinessAbsenceRecovery.number(value,name);}
    private static String string(JSONObject value,String name)throws Exception{return PublicProfileBusinessAbsenceRecovery.string(value,name);}
    private static String one(String regex,String text){
        Matcher m=Pattern.compile(regex,Pattern.MULTILINE).matcher(text);
        need(m.find(),"UNASSIGNED_RECENT_FIELD_MISSING");String out=m.group(1);
        need(!m.find(),"UNASSIGNED_RECENT_FIELD_DUPLICATE");return out;
    }
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
}
