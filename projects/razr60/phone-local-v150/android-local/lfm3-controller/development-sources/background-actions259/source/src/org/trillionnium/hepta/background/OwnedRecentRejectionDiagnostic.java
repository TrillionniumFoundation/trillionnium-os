package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Failure-only metadata. No parser exemption, retry, Binder token, input or cleanup API. */
final class OwnedRecentRejectionDiagnostic extends Throwable {
    private static final long serialVersionUID=1L;
    private final Thread thread=Thread.currentThread();
    private final PublicOwnGroupPhysicalFence.RecentRecord row;
    private final long pairObserved;
    private final Map<String,Object> record;
    private Map<String,Object> bound;

    private OwnedRecentRejectionDiagnostic(PublicOwnGroupPhysicalFence.OwnedPair pair,
            PublicOwnGroupPhysicalFence.RecentRecord row,String token,int user,String component,
            int task,String suffix,int index,boolean permissionRow,String activityChain){
        super("owned_recent_rejection_diagnostic",null,false,false);
        this.row=row;pairObserved=pair.observedElapsedMs;
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema","hepta.owned-recent-rejected-record.v1");
        value.put("refusal_code","PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY");
        value.put("target_sha256",pair.target.sha256);value.put("target_package",bounded(pair.target.packageName,256));
        value.put("target_full_uid",pair.target.fullUid);value.put("target_user_id",pair.target.profile.userId);
        value.put("owned_display_id",pair.display);value.put("owned_root_task_id",pair.root.id);value.put("owned_leaf_task_id",pair.leaf.id);
        value.put("recent_user_id",row.user);value.put("recent_full_uid",row.uid);value.put("recent_task_id",row.task);
        value.put("recent_root_task_id",row.root);value.put("recent_display_id",row.display);
        value.put("recent_task_dump_token",bounded(row.token,64));
        value.put("record_index",index);value.put("activity_record_token",bounded(token,64));
        value.put("activity_user_id",user);value.put("activity_task_id",task);value.put("activity_component",bounded(component,1024));
        value.put("activity_suffix",suffix);value.put("finishing",suffix!=null&&suffix.contains(" f}"));
        value.put("is_exiting",suffix!=null&&suffix.contains("isExiting"));value.put("permission_component",permissionRow);
        value.put("permission_proof_present",pair.permissionActivity!=null);
        value.put("permission_activity_record_token",bounded(pair.permissionActivity,64));
        value.put("permission_requester_record_token",bounded(pair.permissionResult,64));
        value.put("permission_activities_sha256",pair.permissionActivitiesSha);
        value.put("current_leaf_base",bounded(pair.leaf.base,1024));value.put("current_leaf_top",bounded(pair.leaf.top,1024));
        value.put("current_leaf_top_uid",pair.leaf.topUid);value.put("current_leaf_activity_count",pair.leaf.activities);
        value.put("owned_row_body_sha256",ProfileIdentity.sha(row.rawBody));
        value.put("owned_activity_chain_sha256",ProfileIdentity.sha(activityChain));
        value.put("raw_census_or_app_text_recorded",false);value.put("binder_or_cleanup_token_recorded",false);
        value.put("diagnostics_grant_authority",false);value.put("allows_retry_input_model_or_cleanup",false);
        record=Collections.unmodifiableMap(value);
    }
    private static String bounded(String value,int limit){return value==null||value.length()<=limit?value:null;}
    static void attach(Throwable failure,PublicOwnGroupPhysicalFence.OwnedPair pair,
            PublicOwnGroupPhysicalFence.RecentRecord row,String token,int user,String component,
            int task,String suffix,int index,boolean permissionRow,String activityChain){
        try{failure.addSuppressed(new OwnedRecentRejectionDiagnostic(pair,row,token,user,component,task,suffix,index,permissionRow,activityChain));}
        catch(Throwable unavailable){/* The original refusal still propagates unchanged. */}
    }
    private synchronized void bind(PublicOwnGroupPhysicalFence.RecentCensus census,long started,long deadline,long observed){
        if(bound!=null||Thread.currentThread()!=thread||census==null||census.records.get(row.task)!=row
                ||started<0||deadline<=started||pairObserved<started||observed<pairObserved)return;
        Map<String,Object> value=new LinkedHashMap<String,Object>(record);
        value.put("census_sha256",census.rawSha256);value.put("census_read_started_elapsed_ms",started);
        value.put("census_original_deadline_elapsed_ms",deadline);value.put("owned_pair_observed_elapsed_ms",pairObserved);
        value.put("rejection_observed_elapsed_ms",observed);value.put("same_in_process_census_record",true);
        bound=Collections.unmodifiableMap(value);
    }
    static void bindCensus(Throwable failure,PublicOwnGroupPhysicalFence.RecentCensus census,
            long started,long deadline,long observed){
        try{
            Throwable[] suppressed=failure.getSuppressed();if(suppressed.length>4)return;
            OwnedRecentRejectionDiagnostic found=null;
            for(Throwable value:suppressed)if(value instanceof OwnedRecentRejectionDiagnostic){
                if(found!=null)return;found=(OwnedRecentRejectionDiagnostic)value;
            }
            if(found!=null)found.bind(census,started,deadline,observed);
        }catch(Throwable unavailable){/* Never replace or suppress the original failure. */}
    }
    private synchronized Map<String,Object> evidence(){return bound;}
    static Map<String,Object> fromFailure(Throwable failure){
        try{
            IdentityHashMap<Throwable,Boolean> seen=new IdentityHashMap<Throwable,Boolean>();
            Map<String,Object> found=null;
            for(int depth=0;failure!=null&&depth<8;depth++,failure=failure.getCause()){
                if(seen.put(failure,Boolean.TRUE)!=null)return null;
                Throwable[] suppressed=failure.getSuppressed();if(suppressed.length>4)return null;
                for(Throwable value:suppressed)if(value instanceof OwnedRecentRejectionDiagnostic){
                    Map<String,Object> current=((OwnedRecentRejectionDiagnostic)value).evidence();
                    if(current!=null){if(found!=null)return null;found=current;}
                }
            }
            return found;
        }catch(Throwable unavailable){return null;}
    }
}
