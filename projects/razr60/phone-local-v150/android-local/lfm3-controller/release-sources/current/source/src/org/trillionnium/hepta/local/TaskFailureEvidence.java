package org.trillionnium.hepta.local;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Bounded private diagnostics. Never changes task status or cleanup authority. */
final class TaskFailureEvidence {
    private final String taskId;
    private JSONObject first;
    TaskFailureEvidence(String taskId){this.taskId=taskId;}
    void capture(Throwable error,int steps,long observedElapsed){
        if(first!=null||error==null)return;
        try{
            JSONArray causes=new JSONArray();
            Set<Throwable> seen=Collections.newSetFromMap(new IdentityHashMap<Throwable,Boolean>());
            Throwable current=error;
            while(current!=null&&causes.length()<4&&seen.add(current)){
                JSONArray stack=new JSONArray();
                StackTraceElement[] frames=current.getStackTrace();
                for(int i=0;i<Math.min(6,frames.length);i++)stack.put(limited(frames[i].toString(),256));
                causes.put(new JSONObject().put("class",limited(current.getClass().getName(),256))
                        .put("message",current.getMessage()==null?JSONObject.NULL:limited(current.getMessage(),384))
                        .put("stack",stack));
                current=current.getCause();
            }
            first=new JSONObject().put("schema","hepta.original-task-failure.v1").put("task_id",taskId)
                    .put("source","controller_catch_before_cleanup").put("observed_elapsed_ms",observedElapsed)
                    .put("steps",steps).put("causes",causes).put("cause_chain_truncated",current!=null)
                    .put("grants_action_authority",false).put("changes_cleanup_status",false);
        }catch(Exception unavailable){/* Diagnostic failure cannot replace the original exception. */}
    }
    Object evidence(){
        try{return first==null?JSONObject.NULL:new JSONObject(first.toString());}
        catch(Exception unavailable){return JSONObject.NULL;}
    }
    private static String limited(String text,int max){return text.length()<=max?text:text.substring(0,max);}
}
