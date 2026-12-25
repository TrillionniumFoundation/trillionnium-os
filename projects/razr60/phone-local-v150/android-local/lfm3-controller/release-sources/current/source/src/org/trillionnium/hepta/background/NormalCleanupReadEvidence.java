package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.*;
import org.json.*;

/** Bounded diagnostic vocabulary only. No task, effect or cleanup capability. */
public final class NormalCleanupReadEvidence {
    private NormalCleanupReadEvidence(){}
    /** Optional bounded diagnostics are checked and removed from the common
     * phase view. They never repair cleanup flags, task identity or authority. */
    public static JSONObject fieldView(JSONObject phase)throws Exception{
        if(!phase.has("read_diagnostics"))return phase;
        JSONObject read=phase.getJSONObject("read_diagnostics");
        fields(read,"schema","first_stale_read","failed_read","complete_read_replacement_count",
                "maximum_complete_read_replacements","discarded_sample_accepted","diagnostics_grant_authority");
        int count=strictInt(read,"complete_read_replacement_count");
        if(!"hepta.normal-cleanup-read-diagnostics.v1".equals(read.getString("schema"))
                ||count>1||strictInt(read,"maximum_complete_read_replacements")!=1
                ||!Boolean.FALSE.equals(read.get("discarded_sample_accepted"))
                ||!Boolean.FALSE.equals(read.get("diagnostics_grant_authority"))
                ||read.isNull("first_stale_read")&&read.isNull("failed_read")
                ||count>0&&read.isNull("first_stale_read"))
            throw new IOException("profile normal read diagnostic differs");
        long deadline=strictLong(phase,"bounded_convergence_deadline_elapsed_ms");
        for(String key:new String[]{"first_stale_read","failed_read"})
            if(!read.isNull(key))requireNormalCleanupReadDiagnostic(read.getJSONObject(key),deadline);
        JSONObject fields=new JSONObject(phase.toString());fields.remove("read_diagnostics");return fields;
    }
    private static boolean normalCleanupReadStage(String value){
        return java.util.Arrays.asList("UNSTARTED","INSTALLATION_RECHECK","SCOPED_SNAPSHOT_BEFORE_RECENTS",
                "RECENTS_AND_DETACHED_CHECK","SCOPED_SNAPSHOT_AFTER_RECENTS","OWNED_ROOTS","OWNED_CHILDREN",
                "FINAL_ROOT_PAIR","TASK_ABSENCE").contains(value);
    }
    private static void requireNormalCleanupReadDiagnostic(JSONObject read,long deadline)throws Exception{
        fields(read,"stage","read_entered_elapsed_ms","read_returned_elapsed_ms","read_succeeded",
                "completed_reads","sample_started_elapsed_ms","observed_elapsed_ms","sample_age_ms",
                "sample_deadline_elapsed_ms","fixed_total_deadline_elapsed_ms","leaf_remove_attempted",
                "leaf_call_return_observed","root_delete_attempted","root_call_return_observed",
                "detached_recent_permit_created","detached_recent_effect_attempted",
                "detached_recent_effect_entered_elapsed_ms","detached_recent_effect_returned_elapsed_ms",
                "display_effect_entered_elapsed_ms","source_locations");
        if(!normalCleanupReadStage(read.getString("stage"))
                ||strictLong(read,"fixed_total_deadline_elapsed_ms")!=deadline)
            throw new IOException("profile normal read diagnostic stage or deadline differs");
        for(String key:new String[]{"read_entered_elapsed_ms","read_returned_elapsed_ms","sample_started_elapsed_ms",
                "sample_deadline_elapsed_ms","detached_recent_effect_entered_elapsed_ms",
                "detached_recent_effect_returned_elapsed_ms","display_effect_entered_elapsed_ms"})
            if(strictLong(read,key)<-1)throw new IOException("profile normal read diagnostic clock differs");
        long sampled=strictLong(read,"sample_started_elapsed_ms"),observed=strictLong(read,"observed_elapsed_ms");
        if(observed<0||(sampled<0?!read.isNull("sample_age_ms"):
                read.isNull("sample_age_ms")||strictLong(read,"sample_age_ms")!=observed-sampled))
            throw new IOException("profile normal read diagnostic age differs");
        for(String key:new String[]{"read_succeeded","leaf_remove_attempted","leaf_call_return_observed",
                "root_delete_attempted","root_call_return_observed","detached_recent_permit_created","detached_recent_effect_attempted"})
            if(!(read.get(key) instanceof Boolean))throw new IOException("profile normal read diagnostic effect type differs");
        JSONArray completed=read.getJSONArray("completed_reads");
        if(completed.length()>12)throw new IOException("profile normal read diagnostic stage count differs");
        for(int i=0;i<completed.length();i++){
            JSONObject item=completed.getJSONObject(i);
            fields(item,"stage","entered_elapsed_ms","returned_elapsed_ms","succeeded");
            if(!normalCleanupReadStage(item.getString("stage"))
                    ||strictLong(item,"entered_elapsed_ms")<0||strictLong(item,"returned_elapsed_ms")<0
                    ||!(item.get("succeeded") instanceof Boolean))
                throw new IOException("profile normal read diagnostic stage entry differs");
        }
        JSONArray locations=read.getJSONArray("source_locations");
        if(locations.length()>8)throw new IOException("profile normal read diagnostic source count differs");
        for(int i=0;i<locations.length();i++){
            JSONObject item=locations.getJSONObject(i);fields(item,"class","method","line");
            String name=item.getString("class"),method=item.getString("method");
            boolean allowed=name.equals("org.trillionnium.hepta.background.ProfileOwnedTask")
                    ||name.startsWith("org.trillionnium.hepta.background.ProfileOwnedTask$")
                    ||name.equals("org.trillionnium.hepta.background.ProfileTaskPlatform")
                    ||name.equals("org.trillionnium.hepta.background.BackgroundTaskOrganizer");
            if(!allowed||name.length()>192||method.length()>128
                    ||!method.matches("(?:[A-Za-z_$][A-Za-z0-9_$]*|<init>|<clinit>)")
                    ||strictLong(item,"line")<-2)
                throw new IOException("profile normal read diagnostic source differs");
        }
    }
    private static long strictLong(JSONObject value,String key)throws Exception{
        Object number=value.get(key);
        if(!(number instanceof Integer)&&!(number instanceof Long))
            throw new IOException("profile normal read diagnostic integer type differs");
        return ((Number)number).longValue();
    }
    private static int strictInt(JSONObject value,String key)throws Exception{
        long number=strictLong(value,key);
        if(number<0||number>Integer.MAX_VALUE)
            throw new IOException("profile normal read diagnostic count differs");
        return (int)number;
    }
    private static void fields(JSONObject value,String... names)throws Exception{
        Set<String> expected=new TreeSet<String>(Arrays.asList(names)),actual=new TreeSet<String>();
        Iterator<String> keys=value.keys();while(keys.hasNext())actual.add(keys.next());
        if(!actual.equals(expected))throw new IOException("profile normal read diagnostic fields differ");
    }
}
