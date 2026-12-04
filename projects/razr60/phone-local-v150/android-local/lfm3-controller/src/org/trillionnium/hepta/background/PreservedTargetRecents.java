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
    final ProfileTarget target;
    final long observedAt;
    private final Map<Integer,String> rows;
    private PreservedTargetRecents(ProfileTarget target,JSONArray records,Set<Integer> baseline,
            Set<Integer> owned,int display,long observedAt)throws Exception{
        need(target!=null&&observedAt>=0,"PRESERVED_RECENTS_SCOPE");
        Map<Integer,JSONObject> checked=PublicProfileRecentHistory.terminalDormantRecords(
                records,target,baseline,owned,display);
        Map<Integer,String> copy=new LinkedHashMap<Integer,String>();
        for(Map.Entry<Integer,JSONObject> row:checked.entrySet())
            copy.put(row.getKey(),canonical(row.getValue()));
        this.target=target;this.observedAt=observedAt;rows=Collections.unmodifiableMap(copy);
    }
    /** Caller is the original in-memory baseline or the authenticated retirement
     * archive binder. This data constructor itself never performs admission. */
    static PreservedTargetRecents recorded(ProfileTarget target,JSONArray records,Set<Integer> baseline,
            Set<Integer> owned,int display,long observedAt)throws Exception{
        return new PreservedTargetRecents(target,records,baseline,owned,display,observedAt);
    }
    boolean contains(int id){return rows.containsKey(id);}
    Set<Integer> ids(){return Collections.unmodifiableSet(new LinkedHashSet<Integer>(rows.keySet()));}
    boolean token(String value){
        for(String raw:rows.values())if(value.equals(value(object(raw),"task_token")))return true;
        return false;
    }
    void requireNoLive(ProfileTaskPolicy.Snapshot live){
        need(live!=null,"PRESERVED_RECENTS_LIVE_CENSUS_MISSING");requireNoAttached(live.allIds);
    }
    void requireNoAttached(Set<Integer> ids){
        need(ids!=null,"PRESERVED_RECENTS_ACTIVITY_CENSUS_MISSING");
        for(int id:rows.keySet())need(!ids.contains(id),"PRESERVED_RECENTS_BECAME_LIVE");
    }
    void requireRecord(PublicOwnGroupPhysicalFence.RecentRecord row){
        need(row!=null&&rows.containsKey(row.task)&&!row.visible&&!row.hasTask
                &&"[]".equals(row.activityRecords),"PRESERVED_RECENTS_UNBOUND_OR_ACTIVE");
        JSONObject before=object(rows.get(row.task));
        JSONObject current=new JSONObject(PublicProfileRecentHistory.dormantRecordEvidence(row));
        long oldAge=number(before,"inactive_seconds"),
                age=number(current,"inactive_seconds");
        need(age>=oldAge,"PRESERVED_RECENTS_AGE_REVERSED");
        before.remove("inactive_seconds");current.remove("inactive_seconds");
        need(canonical(before).equals(canonical(current)),"PRESERVED_RECENTS_IDENTITY_CHANGED");
    }
    void requireCensus(PublicOwnGroupPhysicalFence.RecentCensus census,long now){
        need(census!=null&&now>=observedAt,"PRESERVED_RECENTS_CURRENT_CENSUS_OR_CLOCK");
        long budget=(now-observedAt)/1000+2;
        for(Map.Entry<Integer,String> expected:rows.entrySet()){
            PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(expected.getKey());
            requireRecord(row);
            JSONObject current=new JSONObject(PublicProfileRecentHistory.dormantRecordEvidence(row));
            long age=number(current,"inactive_seconds"),
                    oldAge=number(object(expected.getValue()),"inactive_seconds");
            need(age-oldAge<=budget,"PRESERVED_RECENTS_AGE_JUMPED");
        }
        for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())if(!contains(row.task))
            need(!token(row.token),"PRESERVED_RECENTS_TOKEN_REUSED");
    }
    JSONArray recordedEvidence(){
        JSONArray out=new JSONArray();for(String value:rows.values())out.put(object(value));return out;
    }
    List<Map<String,Object>> currentEvidence(PublicOwnGroupPhysicalFence.RecentCensus census){
        List<Map<String,Object>> out=new ArrayList<Map<String,Object>>();
        for(int id:rows.keySet()){
            PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(id);requireRecord(row);
            out.add(PublicProfileRecentHistory.dormantRecordEvidence(row));
        }
        return Collections.unmodifiableList(out);
    }
    Map<String,Object> evidence(PublicOwnGroupPhysicalFence.RecentCensus census,long now){
        requireCensus(census,now);Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.preserved-target-dormant-history.v1");out.put("target_sha256",target.sha256);
        out.put("target_user_id",target.profile.userId);out.put("target_full_uid",target.fullUid);
        out.put("baseline_elapsed_ms",observedAt);out.put("current_elapsed_ms",now);
        List<Map<String,Object>> old=new ArrayList<Map<String,Object>>();
        for(String raw:rows.values()){
            JSONObject row=object(raw);Map<String,Object> copy=new LinkedHashMap<String,Object>();
            java.util.Iterator<String> keys=row.keys();while(keys.hasNext()){String key=keys.next();copy.put(key,value(row,key));}
            old.add(Collections.unmodifiableMap(copy));
        }
        out.put("preserved_target_dormant_records",Collections.unmodifiableList(old));
        out.put("current_preserved_target_dormant_records",currentEvidence(census));
        out.put("target_recents_absent",false);out.put("serialized_history_grants_authority",false);
        return Collections.unmodifiableMap(out);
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
