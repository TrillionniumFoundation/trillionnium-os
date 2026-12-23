package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** General recovery v2 only. Device identity and presentation are distinct data.
 * A successful capture still executes the original complete physical audit.
 * Parsed observations are data only and never create resource or action authority. */
final class GeneralAppPhysicalObservation {
    static final String SCHEMA="hepta.general-app-physical-observation.v1";
    private static final String IDENTITY_SCHEMA="hepta.general-app-physical-device-identity.v1";
    private static final String[] PRESENTATION={"state","rotation","width","height"};
    private final Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before,after;
    private GeneralAppPhysicalObservation(Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after)throws Exception{
        this.before=copy(before);this.after=copy(after);requireSameDevices(this.before,this.after);
    }
    static GeneralAppPhysicalObservation capture(String activities,String windows,String recents,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after,ProfileInstallation target,
            PublicProfileRecentHistory.Snapshot absence)throws Exception{
        GeneralAppContract.need(absence!=null,"GENERAL_PHYSICAL_CURRENT_ABSENCE_REQUIRED");
        GeneralAppPhysicalObservation out=new GeneralAppPhysicalObservation(before,after);
        // Do not replace or weaken any Activity, Window, recents, target or IME guard.
        PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,recents,out.after,
                target,null,null,-1,absence);
        return out;
    }
    /** Independent before-listen recovery only. The caller separately joins
     * every preserved hidden label to complete ATM/Binder/WM absence reads.
     * This calls the original full physical audit without claiming target
     * history absence or manufacturing a foreign-task/custodian capability. */
    static GeneralAppPhysicalObservation captureNeverEffective(GeneralAppNeverEffectiveOrigin origin,
            GeneralAppContract.Lease lease,String activities,String windows,String recents,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after)throws Exception{
        GeneralAppContract.need(origin!=null&&lease!=null&&origin.journalSha256.equals(lease.journalSha256),
                "GENERAL_NEVER_EFFECTIVE_PHYSICAL_ORIGIN");
        GeneralAppPhysicalObservation out=new GeneralAppPhysicalObservation(before,after);
        PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,recents,out.after,lease.target);
        return out;
    }
    static void requireNeverEffectiveEvidence(GeneralAppNeverEffectiveOrigin origin,GeneralAppContract.Lease lease,
            String activities,String windows,String recents,JSONObject evidence)throws Exception{
        GeneralAppPhysicalObservation read=recorded(evidence);
        captureNeverEffective(origin,lease,activities,windows,recents,read.before,read.after);
    }
    private static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> copy(
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> source)throws Exception{
        GeneralAppContract.need(source!=null&&source.size()==2&&source.containsKey(0)&&source.containsKey(1),
                "GENERAL_PHYSICAL_DEVICE_CENSUS");
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        for(int id:new int[]{0,1}){
            PublicOwnGroupPhysicalFence.DisplayFacts row=source.get(id);
            GeneralAppContract.need(row!=null&&row.id==id,"GENERAL_PHYSICAL_DEVICE_CENSUS");
            // Retain the production field constraints, including supported state/type.
            out.put(id,new PublicOwnGroupPhysicalFence.DisplayFacts(row.id,row.uniqueId,row.type,
                    row.state,row.rotation,row.width,row.height));
        }
        GeneralAppContract.need(!out.get(0).uniqueId.equals(out.get(1).uniqueId),"GENERAL_PHYSICAL_DEVICE_CENSUS");
        return Collections.unmodifiableMap(out);
    }
    static void requireSameDevices(Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> first,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> last)throws Exception{
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> a=copy(first),b=copy(last);
        for(int id:new int[]{0,1}){
            PublicOwnGroupPhysicalFence.DisplayFacts x=a.get(id),y=b.get(id);
            GeneralAppContract.need(x.id==y.id&&x.uniqueId.equals(y.uniqueId)&&x.type==y.type,
                    "GENERAL_PHYSICAL_DEVICE_IDENTITY_CHANGED");
        }
    }
    Map<Integer,String> deviceIdentities()throws Exception{return identities(after);}
    private static Map<Integer,String> identities(Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> rows)throws Exception{
        Map<Integer,String> out=new LinkedHashMap<Integer,String>();
        for(int id:new int[]{0,1}){
            PublicOwnGroupPhysicalFence.DisplayFacts row=rows.get(id);
            String value=IDENTITY_SCHEMA+"\n"+row.id+"\n"+row.uniqueId+"\n"+row.type+"\n";
            out.put(id,ProfileIdentity.sha(value.getBytes(StandardCharsets.UTF_8)));
        }
        return Collections.unmodifiableMap(out);
    }
    JSONObject evidence()throws Exception{
        return new JSONObject().put("schema",SCHEMA).put("before",facts(before)).put("after",facts(after))
                .put("presentation_deltas",deltas(before,after));
    }
    private static JSONObject facts(Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> rows)throws Exception{
        JSONObject out=new JSONObject();
        for(int id:new int[]{0,1}){
            PublicOwnGroupPhysicalFence.DisplayFacts row=rows.get(id);
            out.put(String.valueOf(id),new JSONObject().put("display_id",row.id).put("unique_id",row.uniqueId)
                    .put("type",row.type).put("state",row.state).put("rotation",row.rotation)
                    .put("width",row.width).put("height",row.height));
        }
        return out;
    }
    private static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> recordedFacts(JSONObject value)throws Exception{
        GeneralAppContract.keys(value,"0","1");
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        for(int id:new int[]{0,1}){
            JSONObject row=value.getJSONObject(String.valueOf(id));
            GeneralAppContract.keys(row,"display_id","unique_id","type","state","rotation","width","height");
            GeneralAppContract.need(GeneralAppContract.integer(row,"display_id")==id,"GENERAL_PHYSICAL_DEVICE_CENSUS");
            out.put(id,new PublicOwnGroupPhysicalFence.DisplayFacts(id,GeneralAppContract.string(row,"unique_id"),
                    GeneralAppContract.integer(row,"type"),GeneralAppContract.integer(row,"state"),
                    GeneralAppContract.integer(row,"rotation"),GeneralAppContract.integer(row,"width"),
                    GeneralAppContract.integer(row,"height")));
        }
        return copy(out);
    }
    private static GeneralAppPhysicalObservation recorded(JSONObject value)throws Exception{
        GeneralAppContract.keys(value,"schema","before","after","presentation_deltas");
        GeneralAppContract.need(SCHEMA.equals(GeneralAppContract.string(value,"schema")),"GENERAL_PHYSICAL_OBSERVATION_SCHEMA");
        GeneralAppPhysicalObservation out=new GeneralAppPhysicalObservation(recordedFacts(value.getJSONObject("before")),
                recordedFacts(value.getJSONObject("after")));
        requireSameJson(value.getJSONObject("presentation_deltas"),deltas(out.before,out.after));
        return out;
    }
    static Map<Integer,String> recordedDeviceIdentities(JSONObject value)throws Exception{return recorded(value).deviceIdentities();}
    static void requireEvidence(JSONObject value,JSONObject physical)throws Exception{
        GeneralAppPhysicalObservation read=recorded(value);GeneralAppContract.keys(physical,"0","1");
        Map<Integer,String> expected=read.deviceIdentities();
        for(int id:new int[]{0,1})GeneralAppContract.need(expected.get(id).equals(GeneralAppContract.string(physical,String.valueOf(id))),
                "GENERAL_PHYSICAL_OBSERVATION_IDENTITY_MISMATCH");
    }
    /** The gap between two adjacent bounded samples is observation, not a freeze. */
    static JSONObject between(JSONObject first,JSONObject last)throws Exception{
        GeneralAppPhysicalObservation a=recorded(first),b=recorded(last);
        requireSameDevices(a.after,b.before);return deltas(a.after,b.before);
    }
    static void requireBetween(JSONObject value,JSONObject first,JSONObject last)throws Exception{
        requireSameJson(value,between(first,last));
    }
    private static JSONObject deltas(Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before,
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after)throws Exception{
        JSONObject out=new JSONObject();
        for(int id:new int[]{0,1}){
            PublicOwnGroupPhysicalFence.DisplayFacts a=before.get(id),b=after.get(id);
            int[] x={a.state,a.rotation,a.width,a.height},y={b.state,b.rotation,b.width,b.height};
            JSONObject changes=new JSONObject();
            for(int i=0;i<PRESENTATION.length;i++)if(x[i]!=y[i])changes.put(PRESENTATION[i],
                    new JSONObject().put("before",x[i]).put("after",y[i]));
            if(changes.length()>0)out.put(String.valueOf(id),changes);
        }
        return out;
    }
    private static void requireSameJson(JSONObject actual,JSONObject expected)throws Exception{
        java.util.List<String> names=new java.util.ArrayList<String>();Iterator<String> keys=expected.keys();
        while(keys.hasNext())names.add(keys.next());GeneralAppContract.keys(actual,names.toArray(new String[0]));
        for(String key:names){Object value=expected.get(key);
            if(value instanceof JSONObject)requireSameJson(actual.getJSONObject(key),(JSONObject)value);
            else GeneralAppContract.need(GeneralAppContract.number(actual,key)==((Number)value).longValue(),
                    "GENERAL_PHYSICAL_PRESENTATION_DELTA_MISMATCH");
        }
    }
}
