package org.trillionnium.hepta.local;
import android.view.accessibility.AccessibilityNodeInfo;
import java.lang.reflect.*;
import java.nio.file.*;
import org.json.*;

/** Focused HOST boundary fixture; it does not emulate an Android graph or produce action authority. */
public final class CalendarFinalChildReadHost {
    static boolean fixed;
    static int checks;
    static final JSONArray cases=new JSONArray();
    interface Step { Object read() throws Exception; }
    static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static Exception raised(Step action)throws Exception {
        try{action.read();}catch(Exception failure){return failure;}
        throw new AssertionError("fixture expected an actual production exception");
    }
    static Exception graphMissing()throws Exception {
        AccessibilityNodeInfo parent=new AccessibilityNodeInfo();
        if(!fixed)return raised(()->GeneralAppObservation.requireCurrentChild(parent,0,"GENERAL_APP_CHILD_UNAVAILABLE"));
        Method method=GeneralAppObservation.class.getDeclaredMethod("requireCompleteGraphChild",AccessibilityNodeInfo.class,int.class);
        check(Modifier.isPrivate(method.getModifiers())&&Modifier.isStatic(method.getModifiers()),"graph origin must remain private/static");
        method.setAccessible(true);
        Exception result=raised(()->{
            try{return method.invoke(null,parent,0);}
            catch(InvocationTargetException wrapped){
                Throwable cause=wrapped.getCause();
                if(cause instanceof Exception)throw (Exception)cause;
                throw (Error)cause;
            }
        });
        check(parent.childReads==1,"one actual child lookup");
        Field flag=GeneralAppObservation.StaleFrame.class.getDeclaredField("completeGraphChildUnavailable");
        check(Modifier.isPrivate(flag.getModifiers())&&Modifier.isFinal(flag.getModifiers()),"private/final typed flag");
        flag.setAccessible(true);check(flag.getBoolean(result),"actual child lookup alone set typed origin");
        return result;
    }
    static Exception nodeRefresh()throws Exception {
        AccessibilityNodeInfo node=new AccessibilityNodeInfo();node.fresh=false;
        Exception failure=raised(()->new GeneralAppObservation.Node("n1","0","",node,"fixture.package",7));
        check(node.refreshReads==1,"actual original node refresh branch");
        return failure;
    }
    static final class Port implements GeneralAppObservation.FinalGraphReadPort<Object> {
        final Step[] steps;final long[] times;final int rejectCurrent;
        int reads,currentReads,timeReads;
        Port(Step[] steps,long[] times,int rejectCurrent){this.steps=steps;this.times=times;this.rejectCurrent=rejectCurrent;}
        public Object read()throws Exception{int i=reads++;check(i<steps.length,"read count exceeded fixture");return steps[i].read();}
        public void requireCurrent(){currentReads++;if(currentReads==rejectCurrent)throw new IllegalStateException("AUTHORED_OWNER_OR_RUNTIME_CHANGED");}
        public long now(){int i=timeReads++;check(i<times.length,"clock read exceeded fixture");return times[i];}
    }
    static Step failure(Exception value){return ()->{throw value;};}
    static void exercise(String name,boolean accept,String reason,String code,long began,long deadline,
            Step[] reads,long[] times,int rejectCurrent,int expectedReads,int expectedCurrent)throws Exception {
        int before=checks;JSONObject audit=new JSONObject().put("graph_reads",1);
        Port p=new Port(reads,times,rejectCurrent);Object graph=null;Exception caught=null;
        try{graph=GeneralAppObservation.readCalendarFinalGraph(p,began,deadline,code,audit);}
        catch(Exception error){caught=error;}
        check((caught==null)==accept,name+" acceptance");
        if(accept)check(graph==GOOD,name+" must retain complete second-read object");
        else check(caught!=null&&reason.equals(caught.getMessage()),name+" exact refusal");
        check(p.reads==expectedReads&&p.reads<=2,name+" read bound");
        check(p.currentReads==expectedCurrent,name+" custody check count");
        if(audit.has("discarded_final_graph")){
            JSONObject discarded=audit.getJSONObject("discarded_final_graph");
            check(discarded.getLong("failed_read_started_elapsed_ms")==began,name+" original start");
            check(discarded.getLong("original_deadline_elapsed_ms")==deadline,name+" original deadline");
            check(discarded.getInt("maximum_graph_read_attempts")==2,name+" maximum remains two");
            for(String key:new String[]{"failed_graph_returned","partial_graph_reused","original_deadlines_extended","proof_renewed","input_or_model_replayed","grants_action_authority"})
                check(!discarded.getBoolean(key),name+" no "+key);
            check(audit.getInt("graph_reads")==2,name+" audit actual replacement");
        }else check(audit.getInt("graph_reads")==1,name+" no unexecuted replacement");
        cases.put(new JSONObject().put("name",name).put("passed",true).put("accepted",accept)
            .put("reads",p.reads).put("custody_checks",p.currentReads).put("checks",checks-before)
            .put("error",caught==null?JSONObject.NULL:caught.getMessage()).put("audit",audit));
    }
    static final Object GOOD=new Object();
    static final Step OK=()->GOOD;
    static void ordinary(String name,Exception first,String reason)throws Exception {
        exercise(name,false,reason,"GENERAL_APP_ACTION",1000,9000,
            new Step[]{failure(first)},new long[]{},0,1,1);
    }
    public static void main(String[] args)throws Exception {
        check(args.length==3,"mode/actual failure/source required");
        fixed=Boolean.parseBoolean(args[0]);
        Path expected=Paths.get(args[2]).toRealPath();
        JSONObject origins=new JSONObject();
        for(Class<?> type:new Class<?>[]{GeneralAppObservation.class,GeneralAppObservation.StaleFrame.class,
                GeneralAppObservation.Node.class,GeneralAppObservation.FinalGraphReadPort.class}){
            String actual=type.getProtectionDomain().getCodeSource().getLocation().toURI().toString();
            check(Paths.get(java.net.URI.create(actual)).toRealPath().equals(expected),"production origin "+type.getName());origins.put(type.getName(),actual);
        }
        JSONObject original=new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),java.nio.charset.StandardCharsets.UTF_8));
        JSONObject finalRead=original.getJSONObject("final_input_read");
        check("GENERAL_APP_CHILD_UNAVAILABLE".equals(original.getString("error")),"actual failure reason");
        check(!original.getBoolean("dispatch_attempted")&&original.isNull("accepted"),"actual failure did not dispatch");
        check(!finalRead.getBoolean("complete")&&finalRead.getInt("graph_reads")==1,"actual incomplete single read");
        long began=finalRead.getLong("started_elapsed_ms"),failed=finalRead.getLong("finished_elapsed_ms"),deadline=finalRead.getLong("read_deadline_elapsed_ms");
        exercise("same_actual_failed_read_clocks",fixed,fixed?null:"GENERAL_APP_CHILD_UNAVAILABLE","GENERAL_APP_ACTION",
            began,deadline,new Step[]{failure(graphMissing()),OK},fixed?new long[]{failed,failed+1}:new long[]{},0,fixed?2:1,fixed?2:1);
        exercise("original_node_refresh_retry",true,null,"GENERAL_APP_ACTION",1000,9000,
            new Step[]{failure(nodeRefresh()),OK},new long[]{1200,1201},0,2,2);
        exercise("original_node_refresh_second_failure",false,"GENERAL_APP_NODE_REFRESH_STALE","GENERAL_APP_ACTION",1000,9000,
            new Step[]{failure(nodeRefresh()),failure(nodeRefresh())},new long[]{1200,1201},0,2,2);
        if(fixed){
            exercise("complete_first_graph",true,null,"GENERAL_APP_ACTION",1000,9000,new Step[]{OK},new long[]{},0,1,1);
            ordinary("same_text_untyped",new GeneralAppObservation.StaleFrame("GENERAL_APP_CHILD_UNAVAILABLE"),"GENERAL_APP_CHILD_UNAVAILABLE");
            ordinary("action_path_same_text_untyped",raised(()->GeneralAppObservation.requireCurrentChild(new AccessibilityNodeInfo(),0,"GENERAL_APP_CHILD_UNAVAILABLE")),"GENERAL_APP_CHILD_UNAVAILABLE");
            ordinary("action_path_disappeared",raised(()->GeneralAppObservation.requireCurrentChild(new AccessibilityNodeInfo(),0,"GENERAL_APP_TARGET_PATH_GONE")),"GENERAL_APP_TARGET_PATH_GONE");
            AccessibilityNodeInfo root=new AccessibilityNodeInfo();root.fresh=false;
            ordinary("initial_root_refresh_failure",raised(()->{GeneralAppObservation.requireFreshRootOwner(root,7,"fixture.package");return GOOD;}),"GENERAL_APP_ROOT_REFRESH_STALE");
            AccessibilityNodeInfo foreignWindow=new AccessibilityNodeInfo();foreignWindow.window=8;
            ordinary("root_window_owner_changed",raised(()->{GeneralAppObservation.requireFreshRootOwner(foreignWindow,7,"fixture.package");return GOOD;}),"GENERAL_APP_ROOT_WINDOW_OWNER");
            AccessibilityNodeInfo foreignPackage=new AccessibilityNodeInfo();foreignPackage.pkg="other.package";
            ordinary("root_package_owner_changed",raised(()->{GeneralAppObservation.requireFreshRootOwner(foreignPackage,7,"fixture.package");return GOOD;}),"GENERAL_APP_ROOT_PACKAGE_OWNER");
            ordinary("node_owner_changed",raised(()->new GeneralAppObservation.Node("n1","0","",foreignWindow,"fixture.package",7)),"GENERAL_APP_NODE_OWNER");
            exercise("second_missing_child_stops",false,"GENERAL_APP_CHILD_UNAVAILABLE","GENERAL_APP_ACTION",1000,9000,
                new Step[]{failure(graphMissing()),failure(graphMissing())},new long[]{1200,1201},0,2,2);
            exercise("different_final_read_domain",false,"GENERAL_APP_CHILD_UNAVAILABLE","GENERAL_APP_VISUAL",1000,9000,
                new Step[]{failure(graphMissing())},new long[]{},0,1,1);
            exercise("failed_read_clock_backwards",false,"GENERAL_APP_ACTION_VALIDATION_EXPIRED","GENERAL_APP_ACTION",1000,9000,
                new Step[]{failure(graphMissing())},new long[]{999},0,1,1);
            exercise("failed_read_freshness_2500ms",false,"GENERAL_APP_ACTION_VALIDATION_EXPIRED","GENERAL_APP_ACTION",1000,9000,
                new Step[]{failure(graphMissing())},new long[]{3500},0,1,1);
            exercise("failed_read_original_deadline",false,"GENERAL_APP_ACTION_PREPARATION_EXPIRED","GENERAL_APP_ACTION",1000,1500,
                new Step[]{failure(graphMissing())},new long[]{1500},0,1,1);
            exercise("replacement_clock_backwards",false,"GENERAL_APP_ACTION_VALIDATION_EXPIRED","GENERAL_APP_ACTION",1000,9000,
                new Step[]{failure(graphMissing())},new long[]{1200,1199},0,1,2);
            exercise("replacement_freshness_2500ms",false,"GENERAL_APP_ACTION_VALIDATION_EXPIRED","GENERAL_APP_ACTION",1000,9000,
                new Step[]{failure(graphMissing())},new long[]{1200,3500},0,1,2);
            exercise("replacement_original_deadline",false,"GENERAL_APP_ACTION_PREPARATION_EXPIRED","GENERAL_APP_ACTION",1000,1500,
                new Step[]{failure(graphMissing())},new long[]{1200,1500},0,1,2);
            exercise("initial_owner_runtime_refusal",false,"AUTHORED_OWNER_OR_RUNTIME_CHANGED","GENERAL_APP_ACTION",1000,9000,
                new Step[]{OK},new long[]{},1,0,1);
            exercise("owner_runtime_changed_after_failure",false,"AUTHORED_OWNER_OR_RUNTIME_CHANGED","GENERAL_APP_ACTION",1000,9000,
                new Step[]{failure(graphMissing())},new long[]{1200},2,1,2);
            int start=checks;
            GeneralAppObservation.requireFinalInputTime(1000,3499,3499,9000,"GENERAL_APP_ACTION");
            Exception late=raised(()->{GeneralAppObservation.requireFinalInputTime(1000,3500,3500,9000,"GENERAL_APP_ACTION");return GOOD;});
            check("GENERAL_APP_ACTION_VALIDATION_EXPIRED".equals(late.getMessage()),"successful replacement completion cannot restart freshness");
            cases.put(new JSONObject().put("name","unchanged_completion_time_boundary").put("passed",true).put("checks",checks-start));
        }
        System.out.println(new JSONObject().put("schema","hepta.calendar-final-child-read.host-fixtures.v1")
            .put("passed",true).put("candidate_mode",fixed).put("cases",cases.length()).put("checks",checks)
            .put("results",cases).put("origins",origins).put("phone_operations",0).put("model_requests",0)
            .put("host_authored_port_fixture",true).put("actual_failure_clocks_only",true)
            .put("live_graph_success_not_claimed",true).put("baseline_preserved_refusal",!fixed));
    }
}
