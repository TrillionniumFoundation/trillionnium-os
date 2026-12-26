package org.trillionnium.hepta.background;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Immutable observation of the target's pre-existing detached history. This
 * is neither a live owner nor a removal/start capability. A current complete
 * census must still reproduce every protected identity, and every associated
 * ID must remain absent from the independent live task census. */
final class PreservedTargetRecents {
    final ProfileInstallation target;
    final long observedAt;
    private final Map<Integer,String> rows;
    private final boolean monotonic;
    private final SelectedUnassignedRecents selected;
    private final Set<Integer> requiredAbsent;
    private final Observation observation;
    /** A current read binding is in-process only. Archived membership can seed
     * tombstones, but cannot create a current read or a removal capability. */
    private static final class Observation {
        final String rawSha256;
        final Set<Integer> liveIds;
        final long started,observed,deadline;
        final Thread thread=Thread.currentThread();
        Set<Integer> absent,recentIds;
        Observation(String raw,Set<Integer> live,long started,long observed,long deadline){
            need(raw!=null&&live!=null&&!live.isEmpty()&&live.size()<=ProfileTaskPolicy.MAX_ROOTS+ProfileTaskPolicy.MAX_LEAVES
                    &&started>=0&&observed>=started&&observed-started<1500&&observed<deadline
                    &&deadline<=started+1500,"PRESERVED_RECENTS_FRESH_READ_REQUIRED");
            rawSha256=ProfileIdentity.sha(raw);liveIds=Collections.unmodifiableSet(new java.util.TreeSet<Integer>(live));
            for(int id:liveIds)need(id>0,"PRESERVED_RECENTS_LIVE_ID");
            this.started=started;this.observed=observed;this.deadline=deadline;
        }
    }
    private PreservedTargetRecents(PreservedTargetRecents original,Set<Integer> absent,Observation observation){
        target=original.target;observedAt=original.observedAt;rows=original.rows;monotonic=true;selected=original.selected;
        need(absent!=null&&rows.keySet().containsAll(absent),"PRESERVED_RECENTS_ABSENT_SCOPE");
        requiredAbsent=Collections.unmodifiableSet(new java.util.TreeSet<Integer>(absent));this.observation=observation;
    }
    private PreservedTargetRecents(ProfileInstallation target,JSONArray records,Set<Integer> baseline,
            Set<Integer> owned,int display,long observedAt)throws Exception{
        this(target,records,baseline,owned,display,observedAt,null);
    }
    private PreservedTargetRecents(ProfileInstallation target,JSONArray records,Set<Integer> baseline,
            Set<Integer> owned,int display,long observedAt,SelectedUnassignedRecents selected)throws Exception{
        need(target!=null&&observedAt>=0,"PRESERVED_RECENTS_SCOPE");
        this.selected=selected;
        need(selected==null||selected.target.same(target),"UNASSIGNED_PRESERVED_TARGET_CHANGED");
        Map<Integer,JSONObject> checked=selected==null?PublicProfileRecentHistory.terminalDormantRecords(
                records,target,baseline,owned,display):SelectedUnassignedRecents.terminalRecords(records,target,baseline,owned,display);
        Map<Integer,String> copy=new LinkedHashMap<Integer,String>();
        for(Map.Entry<Integer,JSONObject> row:checked.entrySet())
            copy.put(row.getKey(),canonical(row.getValue()));
        this.target=target;this.observedAt=observedAt;rows=Collections.unmodifiableMap(copy);
        monotonic=false;requiredAbsent=Collections.emptySet();observation=null;
    }
    /** Caller is the original in-memory baseline or the authenticated retirement
     * archive binder. This data constructor itself never performs admission. */
    static PreservedTargetRecents recorded(ProfileInstallation target,JSONArray records,Set<Integer> baseline,
            Set<Integer> owned,int display,long observedAt)throws Exception{
        return new PreservedTargetRecents(target,records,baseline,owned,display,observedAt);
    }
    static PreservedTargetRecents retirement(ProfileInstallation target,JSONArray records,Set<Integer> baseline,
            Set<Integer> owned,int display,long observedAt)throws Exception{
        return new PreservedTargetRecents(recorded(target,records,baseline,owned,display,observedAt),
                Collections.<Integer>emptySet(),null);
    }
    static PreservedTargetRecents retirementUnassigned(ProfileInstallation target,JSONArray records,Set<Integer> baseline,
            Set<Integer> owned,int display,long observedAt,SelectedUnassignedRecents selected)throws Exception{
        need(selected!=null,"UNASSIGNED_ORIGINAL_PM_BINDING_REQUIRED");
        return new PreservedTargetRecents(new PreservedTargetRecents(target,records,baseline,owned,display,observedAt,selected),
                Collections.<Integer>emptySet(),null);
    }
    boolean unassigned(){return selected!=null;}
    Map<String,Object> selectedLaunchEvidence(){return selected==null?Collections.<String,Object>emptyMap():selected.evidence();}
    boolean monotonic(){return monotonic;}
    Set<Integer> absentIds(){
        return observation!=null&&observation.absent!=null?observation.absent:requiredAbsent;
    }
    PreservedTargetRecents currentRead(String raw,Set<Integer> liveIds,long started,long now,long deadline){
        need(monotonic&&now>=observedAt&&(observation==null||now>=observation.observed),
                "PRESERVED_RECENTS_CURRENT_READ_SCOPE");
        requireNoAttached(liveIds);
        return new PreservedTargetRecents(this,absentIds(),new Observation(raw,liveIds,started,now,deadline));
    }
    private long readClock(long now){
        if(!monotonic)return now;
        need(observation!=null&&observation.thread==Thread.currentThread(),"PRESERVED_RECENTS_FRESH_READ_REQUIRED");
        need(now==Long.MAX_VALUE||now==observation.observed,"PRESERVED_RECENTS_OBSERVATION_CLOCK");
        return observation.observed;
    }
    boolean contains(int id){return rows.containsKey(id);}
    Set<Integer> ids(){return Collections.unmodifiableSet(new LinkedHashSet<Integer>(rows.keySet()));}
    boolean token(String value){
        for(String raw:rows.values())if(value.equals(value(object(raw),"task_token")))return true;
        return false;
    }
    void requireNoLive(ProfileTaskPolicy.Snapshot live){
        need(live!=null,"PRESERVED_RECENTS_LIVE_CENSUS_MISSING");requireNoAttached(live.allIds);
        if(selected!=null)try{selected.requireCurrent(target,live);}
        catch(Exception invalid){throw new IllegalArgumentException("UNASSIGNED_PRESERVED_CURRENT_PM_CHANGED",invalid);}
    }
    void requireNoAttached(Set<Integer> ids){
        need(ids!=null,"PRESERVED_RECENTS_ACTIVITY_CENSUS_MISSING");
        for(int id:rows.keySet())need(!ids.contains(id),"PRESERVED_RECENTS_BECAME_LIVE");
    }
    Map<String,Object> affinityEvidence(int id){
        JSONObject original=object(rows.get(id));
        if(!original.has("resolved_launch_affinity"))return null;
        try{
            JSONObject binding=original.getJSONObject("resolved_launch_affinity");
            ProfileTaskAffinity.requireRecorded(target,binding,(String)value(original,"affinity"));
            Map<String,Object> copy=new LinkedHashMap<String,Object>();
            java.util.Iterator<String> keys=binding.keys();while(keys.hasNext()){String key=keys.next();copy.put(key,binding.get(key));}
            return Collections.unmodifiableMap(copy);
        }catch(Exception invalid){throw new IllegalArgumentException("PRESERVED_RECENTS_AFFINITY_DATA",invalid);}
    }
    private Map<String,Object> currentRecordEvidence(PublicOwnGroupPhysicalFence.RecentRecord row){
        Map<String,Object> out=new LinkedHashMap<String,Object>(PublicProfileRecentHistory.dormantRecordEvidence(row));
        Map<String,Object> binding=affinityEvidence(row.task);
        if(binding!=null){
            try{ProfileTaskAffinity.requireRecorded(target,new JSONObject(binding),row.affinity);}
            catch(Exception invalid){throw new IllegalArgumentException("PRESERVED_RECENTS_AFFINITY_CHANGED",invalid);}
            // Recorded data preserves an already admitted identity. It never
            // creates the independent current PM binding needed for admission.
            out.put("resolved_launch_affinity",binding);
        }
        return Collections.unmodifiableMap(out);
    }
    void requireRecord(PublicOwnGroupPhysicalFence.RecentRecord row){
        if(monotonic&&row!=null)need(!requiredAbsent.contains(row.task),"PRESERVED_RECENTS_REAPPEARED");
        need(row!=null&&rows.containsKey(row.task)&&!row.visible&&!row.hasTask
                &&"[]".equals(row.activityRecords),"PRESERVED_RECENTS_UNBOUND_OR_ACTIVE");
        if(selected!=null)SelectedUnassignedRecents.requireShape(row,target);
        JSONObject before=object(rows.get(row.task));
        JSONObject current=new JSONObject(currentRecordEvidence(row));
        long oldAge=number(before,"inactive_seconds"),
                age=number(current,"inactive_seconds");
        need(age>=oldAge,"PRESERVED_RECENTS_AGE_REVERSED");
        before.remove("inactive_seconds");current.remove("inactive_seconds");
        need(canonical(before).equals(canonical(current)),"PRESERVED_RECENTS_IDENTITY_CHANGED");
    }
    void requireCensus(PublicOwnGroupPhysicalFence.RecentCensus census,long now){
        now=readClock(now);
        need(census!=null&&now>=observedAt,"PRESERVED_RECENTS_CURRENT_CENSUS_OR_CLOCK");
        if(monotonic)need(census.rawSha256.equals(observation.rawSha256),"PRESERVED_RECENTS_READ_REBOUND");
        Set<Integer> missing=new java.util.TreeSet<Integer>();
        long budget=(now-observedAt)/1000+2;
        for(Map.Entry<Integer,String> expected:rows.entrySet()){
            PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(expected.getKey());
            if(monotonic&&selected==null&&row==null){
                need(!census.allIds.contains(expected.getKey())&&!observation.liveIds.contains(expected.getKey()),
                        "PRESERVED_RECENTS_MISSING_ID_STILL_PRESENT");
                missing.add(expected.getKey());continue;
            }
            requireRecord(row);
            JSONObject current=new JSONObject(currentRecordEvidence(row));
            long age=number(current,"inactive_seconds"),
                    oldAge=number(object(expected.getValue()),"inactive_seconds");
            need(age-oldAge<=budget,"PRESERVED_RECENTS_AGE_JUMPED");
        }
        for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())if(!contains(row.task))
            need(!token(row.token),"PRESERVED_RECENTS_TOKEN_REUSED");
        if(monotonic){
            requireNoAttached(observation.liveIds);
            need(missing.containsAll(requiredAbsent),"PRESERVED_RECENTS_REAPPEARED");
            for(Map.Entry<Integer,String> hidden:census.hiddenLabels.entrySet())if(!contains(hidden.getKey()))
                for(String original:rows.values())need(!hidden.getValue().contains("Task{"+value(object(original),"task_token")+" #"),
                        "PRESERVED_RECENTS_HIDDEN_TOKEN_REUSED");
            Set<Integer> recent=new java.util.TreeSet<Integer>(census.allIds);
            need(observation.absent==null||observation.absent.equals(missing)&&observation.recentIds.equals(recent),
                    "PRESERVED_RECENTS_READ_REBOUND");
            observation.absent=Collections.unmodifiableSet(missing);
            observation.recentIds=Collections.unmodifiableSet(recent);
        }
    }
    JSONArray recordedEvidence(){
        JSONArray out=new JSONArray();for(String value:rows.values())out.put(object(value));return out;
    }
    List<Map<String,Object>> currentEvidence(PublicOwnGroupPhysicalFence.RecentCensus census){
        if(monotonic)requireCensus(census,Long.MAX_VALUE);
        List<Map<String,Object>> out=new ArrayList<Map<String,Object>>();
        for(int id:rows.keySet()){
            PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(id);
            if(monotonic&&selected==null&&row==null){need(absentIds().contains(id),"PRESERVED_RECENTS_MISSING_UNPROVED");continue;}
            requireRecord(row);
            out.add(currentRecordEvidence(row));
        }
        return Collections.unmodifiableList(out);
    }
    Map<String,Object> evidence(PublicOwnGroupPhysicalFence.RecentCensus census,long now){
        requireCensus(census,now);Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema",selected!=null?SelectedUnassignedRecents.PRESERVED:monotonic?"hepta.preserved-target-dormant-history.v2":"hepta.preserved-target-dormant-history.v1");out.put("target_sha256",target.sha256);
        out.put("target_user_id",target.profile.userId);out.put("target_full_uid",target.fullUid);
        out.put("baseline_elapsed_ms",observedAt);out.put("current_elapsed_ms",now);
        List<Map<String,Object>> old=new ArrayList<Map<String,Object>>();
        for(String raw:rows.values()){
            JSONObject row=object(raw);Map<String,Object> copy=new LinkedHashMap<String,Object>();
            java.util.Iterator<String> keys=row.keys();while(keys.hasNext()){String key=keys.next();copy.put(key,value(row,key));}
            old.add(Collections.unmodifiableMap(copy));
        }
        out.put(selected==null?"preserved_target_dormant_records":"preserved_selected_unassigned_records",Collections.unmodifiableList(old));
        out.put(selected==null?"current_preserved_target_dormant_records":"current_preserved_selected_unassigned_records",currentEvidence(census));
        if(selected!=null)out.put("selected_unassigned_launch_activity",selected.evidence());
        if(monotonic){
            Map<String,Object> read=new LinkedHashMap<String,Object>();
            read.put("schema","hepta.preserved-target-current-observation.v1");
            read.put("started_elapsed_ms",observation.started);read.put("observed_elapsed_ms",observation.observed);
            read.put("deadline_elapsed_ms",observation.deadline);read.put("maximum_census_age_ms",1500);
            read.put("recents_raw_sha256",observation.rawSha256);
            read.put("all_live_task_ids",new ArrayList<Integer>(observation.liveIds));
            read.put("all_recent_task_ids",new ArrayList<Integer>(observation.recentIds));
            read.put("live_census_complete",true);read.put("recents_census_complete",true);
            read.put("serialized_observation_grants_authority",false);
            out.put("absent_original_task_ids",new ArrayList<Integer>(observation.absent));
            out.put("current_observation",Collections.unmodifiableMap(read));
        }
        out.put("target_recents_absent",false);out.put("serialized_history_grants_authority",false);
        return Collections.unmodifiableMap(out);
    }
    /** Strict v2 archive validation. It returns only original identity plus
     * monotonic tombstones. A subsequent currentRead is still mandatory. */
    static PreservedTargetRecents recordedV2(JSONObject p,ProfileInstallation target,Set<Integer> baseline,
            Set<Integer> owned,int display,long recorded,long earliest,long latest,long outerDeadline)throws Exception{
        PublicProfileBusinessAbsenceRecovery.keys(p,"schema","target_sha256","target_user_id","target_full_uid",
                "baseline_elapsed_ms","current_elapsed_ms","preserved_target_dormant_records",
                "current_preserved_target_dormant_records","target_recents_absent","serialized_history_grants_authority",
                "absent_original_task_ids","current_observation");
        need("hepta.preserved-target-dormant-history.v2".equals(value(p,"schema"))
                &&target.sha256.equals(value(p,"target_sha256"))&&number(p,"target_user_id")==target.profile.userId
                &&number(p,"target_full_uid")==target.fullUid&&number(p,"baseline_elapsed_ms")==recorded
                &&Boolean.FALSE.equals(value(p,"target_recents_absent"))
                &&Boolean.FALSE.equals(value(p,"serialized_history_grants_authority")),"PRESERVED_RECENTS_V2_SCOPE");
        long now=number(p,"current_elapsed_ms");
        need(recorded>=0&&now>=recorded&&now>=earliest&&now<=latest&&now<outerDeadline,"PRESERVED_RECENTS_V2_CLOCK");
        PreservedTargetRecents original=recorded(target,p.getJSONArray("preserved_target_dormant_records"),baseline,owned,display,recorded);
        JSONArray current=p.getJSONArray("current_preserved_target_dormant_records");
        Map<Integer,JSONObject> actual=current.length()==0?Collections.<Integer,JSONObject>emptyMap():
                PublicProfileRecentHistory.terminalDormantRecords(current,target,baseline,owned,display);
        Set<Integer> absent=integerIds(p.getJSONArray("absent_original_task_ids"),ProfileTaskPolicy.MAX_LEAVES,false);
        need(original.rows.keySet().containsAll(actual.keySet())&&original.rows.keySet().containsAll(absent),
                "PRESERVED_RECENTS_V2_PARTITION");
        Set<Integer> all=new java.util.TreeSet<Integer>(actual.keySet());
        for(int id:absent)need(all.add(id),"PRESERVED_RECENTS_V2_PARTITION");
        need(all.equals(original.rows.keySet()),"PRESERVED_RECENTS_V2_PARTITION");
        long budget=(now-recorded)/1000+2;
        for(Map.Entry<Integer,JSONObject> entry:actual.entrySet()){
            JSONObject before=object(original.rows.get(entry.getKey())),after=object(entry.getValue().toString());
            long oldAge=number(before,"inactive_seconds"),age=number(after,"inactive_seconds");
            need(age>=oldAge&&age-oldAge<=budget,"PRESERVED_RECENTS_V2_AGE");
            before.remove("inactive_seconds");after.remove("inactive_seconds");
            need(canonical(before).equals(canonical(after)),"PRESERVED_RECENTS_V2_IDENTITY_CHANGED");
        }
        JSONObject read=p.getJSONObject("current_observation");
        PublicProfileBusinessAbsenceRecovery.keys(read,"schema","started_elapsed_ms","observed_elapsed_ms","deadline_elapsed_ms",
                "maximum_census_age_ms","recents_raw_sha256","all_live_task_ids","all_recent_task_ids","live_census_complete",
                "recents_census_complete","serialized_observation_grants_authority");
        long began=number(read,"started_elapsed_ms"),end=number(read,"deadline_elapsed_ms");
        need("hepta.preserved-target-current-observation.v1".equals(value(read,"schema"))
                &&began>=earliest&&now>=began&&now-began<1500&&number(read,"observed_elapsed_ms")==now
                &&now<end&&end<=outerDeadline&&end<=began+1500&&number(read,"maximum_census_age_ms")==1500
                &&ProfileIdentity.hash((String)value(read,"recents_raw_sha256"))
                &&Boolean.TRUE.equals(value(read,"live_census_complete"))&&Boolean.TRUE.equals(value(read,"recents_census_complete"))
                &&Boolean.FALSE.equals(value(read,"serialized_observation_grants_authority")),"PRESERVED_RECENTS_V2_COMPLETE_READ");
        Set<Integer> live=integerIds(read.getJSONArray("all_live_task_ids"),ProfileTaskPolicy.MAX_ROOTS+ProfileTaskPolicy.MAX_LEAVES,true),
                recent=integerIds(read.getJSONArray("all_recent_task_ids"),ProfileTaskPolicy.MAX_LEAVES*2,false);
        original.requireNoAttached(live);
        for(int id:original.rows.keySet())need(recent.contains(id)==actual.containsKey(id),"PRESERVED_RECENTS_V2_CURRENT_MEMBERSHIP");
        return new PreservedTargetRecents(original,absent,null);
    }
    static Set<Integer> integerIds(JSONArray values,int limit,boolean nonempty)throws Exception{
        need(values!=null&&values.length()<=limit&&(!nonempty||values.length()>0),"PRESERVED_RECENTS_V2_ID_BOUND");
        Set<Integer> out=new java.util.TreeSet<Integer>();long previous=0;
        for(int i=0;i<values.length();i++){
            Object value=values.get(i);need(value instanceof Integer||value instanceof Long,"PRESERVED_RECENTS_V2_ID_TYPE");
            long id=((Number)value).longValue();
            need(id>previous&&id<=Integer.MAX_VALUE&&out.add((int)id),"PRESERVED_RECENTS_V2_ID_ORDER");previous=id;
        }
        return Collections.unmodifiableSet(out);
    }
    static void requireMonotonic(PreservedTargetRecents before,PreservedTargetRecents after){
        need(before!=null&&after!=null&&before.monotonic&&after.monotonic&&before.target.same(after.target)
                &&before.observedAt==after.observedAt&&before.rows.equals(after.rows)
                &&before.selectedLaunchEvidence().equals(after.selectedLaunchEvidence())
                &&after.absentIds().containsAll(before.absentIds()),"PRESERVED_RECENTS_REAPPEARED");
    }
    private static JSONObject object(String raw){
        try{return new JSONObject(raw);}catch(Exception invalid){throw new IllegalArgumentException("PRESERVED_RECENTS_JSON",invalid);}
    }
    private static Object value(JSONObject row,String key){
        try{return row.get(key);}catch(Exception invalid){throw new IllegalArgumentException("PRESERVED_RECENTS_FIELD",invalid);}
    }
    private static long number(JSONObject row,String key){
        Object raw=value(row,key);need(raw instanceof Integer||raw instanceof Long,"PRESERVED_RECENTS_INTEGER");return ((Number)raw).longValue();
    }
    private static String canonical(JSONObject row){
        try{return PublicProfileBusinessAbsenceRecovery.canonical(row);}
        catch(Exception invalid){throw new IllegalArgumentException("PRESERVED_RECENTS_CANONICAL",invalid);}
    }
    private static void need(boolean value,String why){if(!value)throw new IllegalArgumentException(why);}
}
