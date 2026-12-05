package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Real compiled production methods over explicitly constructed Java carriers.
 * Only the Android monotonic clock is a declared host port. No Service lifecycle,
 * Binder/window read, phone replay or new publication authority is simulated. */
public final class NativeCensusRefusalHostTest {
    static final String HASH=repeat('a',64), TASK=repeat('1',32), REQUEST=repeat('2',32);
    static final String GEN="11111111-2222-3333-4444-555555555555",PKG="ctrip.android.view";
    static final Class<?> SERVICE=HeptaAccessibilityService.class;
    static final Class<?> GRAPH=type("Graph"),REF=type("NodeRef"),REQUEST_TYPE=type("ObservationRequest");
    static final Class<?> BUDGET=type("GraphBudget");
    static final Object UNSAFE=unsafe();
    static final List<String> names=new ArrayList<String>();
    static int assertions;
    interface Case {void run()throws Exception;}
    interface Change {void apply(Object graph)throws Exception;}
    static String repeat(char c,int n){char[] a=new char[n];Arrays.fill(a,c);return new String(a);}
    static Class<?> type(String simple){try{return Class.forName(SERVICE.getName()+"$"+simple);}catch(Exception e){throw new RuntimeException(e);}}
    static Object unsafe(){try{Class<?> c=Class.forName("sun.misc.Unsafe");Field f=c.getDeclaredField("theUnsafe");f.setAccessible(true);return f.get(null);}catch(Exception e){throw new RuntimeException(e);}}
    static Object allocate(Class<?> c)throws Exception{return UNSAFE.getClass().getMethod("allocateInstance",Class.class).invoke(UNSAFE,c);}
    static void set(Object o,String name,Object value)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    static Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static Method method(String name,Class<?>... args)throws Exception{Method m=SERVICE.getDeclaredMethod(name,args);m.setAccessible(true);return m;}
    static Object call(String name,Class<?>[] types,Object receiver,Object...args)throws Exception{
        try{return method(name,types).invoke(receiver,args);}catch(InvocationTargetException e){
            Throwable c=e.getCause();if(c instanceof Exception)throw (Exception)c;if(c instanceof Error)throw (Error)c;throw e;
        }
    }
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void test(String name,Case c)throws Exception{check(!names.contains(name),"unique case");c.run();names.add(name);System.out.println("PASS "+name);}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object o){return (Map<String,Object>)o;}
    @SuppressWarnings("unchecked") static List<PhoneObservation.Node> rows(Object g)throws Exception{return (List<PhoneObservation.Node>)get(g,"rows");}
    @SuppressWarnings("unchecked") static Map<String,Object> refs(Object g)throws Exception{return (Map<String,Object>)get(g,"refs");}
    static PhoneObservation.CollectionStats stats(int visited,int retained,int pending,int nodes,int text,long slots){
        return new PhoneObservation.CollectionStats(512,256,32768,visited,retained,1,pending,nodes,text,slots,40);
    }
    static PhoneObservation.Node node(String id,String path)throws Exception{
        PhoneObservation.Node n=(PhoneObservation.Node)allocate(PhoneObservation.Node.class);
        set(n,"id",id);set(n,"packageName",PKG);set(n,"nativeTreePath",path);
        set(n,"selectionStateObserved",true);set(n,"observedAppTreeSignature",HASH);
        return n;
    }
    static Object ref()throws Exception{Object r=allocate(REF);set(r,"appTreeSignature",HASH);return r;}
    static NativeActionSnapshotCheck.Node raw(){
        Map<String,Object> n=new LinkedHashMap<String,Object>();
        n.put("path","0");n.put("parent_class","");n.put("package",PKG);n.put("window_id",7);
        n.put("class","android.widget.FrameLayout");n.put("view_id","");n.put("text","");n.put("description","");
        n.put("label","");n.put("ref_signature_sha256",HASH);n.put("bounds",Arrays.asList(0,0,100,100));
        for(String k:Arrays.asList("visible","enabled"))n.put(k,true);
        for(String k:Arrays.asList("clickable","editable","scrollable","focused","password","selected","checkable","checked","action_click"))n.put(k,false);
        n.put("children",0);n.put("scroll_actions","");n.put("ime_enter","");n.put("input_sha256",null);
        return new NativeActionSnapshotCheck.Node(n);
    }
    static Object graph()throws Exception{
        Constructor<?> c=GRAPH.getDeclaredConstructor();c.setAccessible(true);Object g=c.newInstance();
        android.graphics.Rect rect=(android.graphics.Rect)allocate(android.graphics.Rect.class);
        rect.left=0;rect.top=0;rect.right=100;rect.bottom=100;
        set(g,"bounds",rect);set(g,"packageName",PKG);set(g,"windowId",7);set(g,"displayId",9);
        set(g,"digest",HASH);set(g,"backgroundGeneration",GEN);set(g,"backgroundOwnerSha",HASH);
        set(g,"nativeActionTaskId",TASK);
        for(String k:Arrays.asList("nativeActionAuthorizationSha","nativeActionSelectionSha","nativeActionTargetSha","nativeActionGoalSha"))set(g,k,HASH);
        set(g,"state",new ObservationState(HASH,ImeVisibility.HIDDEN));
        set(g,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,100,100},"android.widget.FrameLayout",1,9,new int[]{0,0,100,100},""));
        set(g,"collectionStats",stats(1,1,0,0,0,0));rows(g).add(node("n1","0"));refs(g).put("n1",ref());
        set(g,"nativeObservationComplete",true);set(g,"nativeActionNodes",Collections.singletonList(raw()));
        set(g,"nativeActionWindows",Collections.emptyMap());set(g,"nativeActionWidth",100);set(g,"nativeActionHeight",100);
        set(g,"nativeActionCapturedAt",1030L);set(g,"readStartedElapsedMs",1010L);set(g,"readCompletedElapsedMs",1040L);
        return g;
    }
    static boolean complete(Object g)throws Exception{return (Boolean)call("completeNativeObservationGraph",new Class<?>[]{GRAPH},null,g);}
    static Map<String,Object> census(Object g)throws Exception{return map(call("nativeAxCensus",new Class<?>[]{GRAPH},null,g));}
    static Map<String,Object> facts(Object g)throws Exception{return map(call("nativeCensusRefusalValues",new Class<?>[]{GRAPH},null,g));}
    static ObservationDiagnostics trace(){return new ObservationDiagnostics(TASK,REQUEST,HASH,PKG,GEN,9,1,1000,21000);}
    static void record(ObservationDiagnostics d,Object g)throws Exception{
        Object r=allocate(REQUEST_TYPE);set(r,"trace",d);android.os.SystemClock.setHostElapsedRealtime(1050L);
        call("recordNativeCensusRefusal",new Class<?>[]{REQUEST_TYPE,GRAPH},null,r,g);
    }
    static void rejected(Object g)throws Exception{
        try{census(g);throw new AssertionError("incomplete census admitted");}
        catch(IllegalArgumentException expected){check("complete native AX census missing".equals(expected.getMessage()),"original exact refusal");}
    }
    static void negative(String name,Change change,String key,Object value)throws Exception{
        test(name,()->{Object g=graph();change.apply(g);rejected(g);Map<String,Object> f=facts(g);
            check(Objects.equals(f.get(key),value),"actual copied predicate "+key);
            ObservationDiagnostics d=trace();d.note(ObservationDiagnostics.Event.SAMPLE_START);record(d,g);d.finish("failed",1100);
            Map<String,Object> a=d.privateCensusSnapshot(1100);
            check(a.containsKey("last_native_census_refusal"),"refusal retained");
            check(!Boolean.TRUE.equals(a.get("complete_pair_recorded"))&&Integer.valueOf(0).equals(a.get("raw_pair_count")),"partial not promoted");
            check(!Boolean.TRUE.equals(a.get("grants_publication"))&&!Boolean.TRUE.equals(a.get("grants_action_authority")),"no authority");
        });
    }
    static void body()throws Exception{
        test("complete_census_original_acceptance_and_no_refusal",()->{
            Object g=graph();ObservationDiagnostics d=trace();
            check(complete(g),"original complete predicate");
            Map<String,Object> c=census(g);check(Boolean.TRUE.equals(c.get("complete")),"real complete copy");
            check(((List<?>)c.get("nodes")).size()==1,"complete raw node copied");
            check(!d.snapshot(1050).containsKey("last_native_census_refusal"),"success path adds no diagnostic");
            check(!d.privateCensusSnapshot(1050).containsKey("last_native_census_refusal"),"no invented incomplete artifact");
        });
        negative("missing_stats",g->set(g,"collectionStats",null),"stats_present",false);
        negative("graph_truncated",g->set(g,"truncated",true),"graph_truncated",true);
        negative("pending_nodes",g->set(g,"collectionStats",stats(1,1,1,0,0,0)),"pending",1);
        negative("node_omission",g->set(g,"collectionStats",stats(2,1,0,1,0,0)),"node_budget_omissions",1);
        negative("text_omission",g->set(g,"collectionStats",stats(2,1,0,0,1,0)),"text_budget_omissions",1);
        negative("child_slot_omission",g->set(g,"collectionStats",stats(1,1,0,0,0,2)),"child_slots_omitted",2L);
        negative("empty_retained_rows",g->{rows(g).clear();refs(g).clear();set(g,"collectionStats",stats(1,0,0,0,0,0));},"row_count",0);
        negative("retained_count_mismatch",g->set(g,"collectionStats",stats(2,2,0,0,0,0)),"retained",2);
        negative("missing_reference",g->refs(g).clear(),"missing_reference_count",1);
        negative("foreign_row_package",g->set(rows(g).get(0),"packageName","example.foreign"),"package_mismatch_count",1);
        negative("missing_native_path",g->set(rows(g).get(0),"nativeTreePath",null),"missing_native_path_count",1);
        negative("duplicate_native_path",g->{rows(g).add(node("n2","0"));refs(g).put("n2",ref());set(g,"collectionStats",stats(2,2,0,0,0,0));},"duplicate_native_path_count",1);
        negative("selection_unobserved",g->set(rows(g).get(0),"selectionStateObserved",false),"unobserved_selection_count",1);
        negative("missing_signature",g->set(rows(g).get(0),"observedAppTreeSignature",null),"missing_signature_count",1);
        negative("signature_changed",g->set(refs(g).get("n1"),"appTreeSignature",repeat('b',64)),"signature_mismatch_count",1);
        negative("ime_unknown",g->set(g,"state",new ObservationState(HASH,ImeVisibility.UNKNOWN)),"ime_visibility","unknown");
        negative("ime_visible",g->set(g,"state",new ObservationState(HASH,ImeVisibility.VISIBLE)),"ime_visibility","visible");
        negative("window_unknown",g->set(g,"windowMetadata",ObservedWindowMetadata.unknown(new int[]{0,0,100,100},"Frame")),"window_status","unknown");
        negative("window_wrong_type",g->set(g,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,100,100},"Frame",2,9,new int[]{0,0,100,100},"")),"window_type",2);
        negative("window_wrong_display",g->set(g,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,100,100},"Frame",1,10,new int[]{0,0,100,100},"")),"window_display_matches",false);
        negative("root_bounds_changed",g->set(g,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,90,100},"Frame",1,9,new int[]{0,0,100,100},"")),"root_bounds_match",false);
        negative("window_excludes_root",g->set(g,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,100,100},"Frame",1,9,new int[]{0,0,90,100},"")),"window_contains_root",false);
        negative("raw_census_absent",g->set(g,"nativeActionNodes",null),"raw_census_available",false);
        negative("raw_count_mismatch",g->set(g,"nativeActionNodes",Arrays.asList(raw(),raw())),"raw_count_matches_visited",false);
        negative("reported_windows_absent",g->set(g,"nativeActionWindows",null),"reported_windows_available",false);
        negative("native_dimensions_absent",g->set(g,"nativeActionWidth",0),"native_width",0);
        negative("native_complete_not_proven",g->set(g,"nativeObservationComplete",false),"native_observation_complete",false);
        test("actual_begin_catch_preserves_authorization_refusal",()->{
            Object g=graph(),service=allocate(SERVICE);set(g,"nativeActionNodes",null);
            call("beginNativeActionCensus",new Class<?>[]{GRAPH,BackgroundSession.class,BUDGET},service,g,null,null);
            check("begin".equals(get(g,"nativeCensusFailureStage")),"actual begin catch");
            check("task_authorization_unavailable".equals(get(g,"nativeCensusFailureCode")),"exact authorization code");
            check(get(g,"nativeActionBuilding")==null&&get(g,"nativeActionWindows")==null,"old clearing behavior");
            rejected(g);
        });
        test("actual_collect_cap_catch_preserves_raw_refusal",()->{
            Object g=graph();set(g,"nativeActionBuilding",new ArrayList<NativeActionSnapshotCheck.Node>(Collections.nCopies(NativeActionSnapshotCheck.MAX_NODES,raw())));
            call("collectNativeActionNode",new Class<?>[]{GRAPH,android.view.accessibility.AccessibilityNodeInfo.class,String.class,String.class,PhoneObservation.Node.class,REF},null,g,null,"0","",null,null);
            check("collect".equals(get(g,"nativeCensusFailureStage")),"actual collect catch");
            check("raw_node_limit".equals(get(g,"nativeCensusFailureCode")),"actual raw cap cause");
            check(Integer.valueOf(NativeActionSnapshotCheck.MAX_NODES).equals(get(g,"nativeCensusCopiedBeforeFailure")),"actual preclear raw count");
            check(Integer.valueOf(1).equals(get(g,"nativeCensusNodeAttempts")),"actual attempted count");
            check(get(g,"nativeActionBuilding")==null&&get(g,"nativeActionNodes")==null,"old clearing behavior");rejected(g);
        });
        test("actual_finish_incomplete_catch_preserves_refusal",()->{
            Object g=graph();set(g,"nativeActionBuilding",new ArrayList<NativeActionSnapshotCheck.Node>(Collections.singletonList(raw())));
            set(g,"nativeObservationComplete",false);Object service=allocate(SERVICE);
            call("finishNativeActionCensus",new Class<?>[]{GRAPH,BUDGET},service,g,null);
            check("finish".equals(get(g,"nativeCensusFailureStage")),"actual finish catch");
            check("complete_snapshot_ime_or_window_set_changed".equals(get(g,"nativeCensusFailureCode")),"compound reason remains honest");
            check(Integer.valueOf(1).equals(get(g,"nativeCensusCopiedBeforeFailure")),"actual preclear raw count");
            check(get(g,"nativeActionBuilding")==null&&get(g,"nativeActionNodes")==null,"old clearing behavior");rejected(g);
        });
        test("unknown_exception_text_is_not_copied_or_guessed",()->{
            Object g=graph();call("recordNativeCensusCopyFailure",new Class<?>[]{GRAPH,String.class,Exception.class},null,g,"collect",new IllegalStateException("PRIVATE_UNKNOWN_TEXT_123"));
            Map<String,Object> f=facts(g);check("unclassified_exception".equals(f.get("failure_code")),"honest unknown");
            check(!new JSONObject(f).toString().contains("PRIVATE_UNKNOWN_TEXT_123"),"exception text excluded");
        });
        test("first_failure_retained_before_later_cleanup",()->{
            Object g=graph();call("recordNativeCensusCopyFailure",new Class<?>[]{GRAPH,String.class,Exception.class},null,g,"begin",new IllegalStateException("原生动作窗口集合缺失"));
            call("recordNativeCensusCopyFailure",new Class<?>[]{GRAPH,String.class,Exception.class},null,g,"finish",new IllegalStateException("原生显示已退休"));
            check("begin".equals(get(g,"nativeCensusFailureStage"))&&"reported_windows_missing".equals(get(g,"nativeCensusFailureCode")),"first original cause retained");
        });
        test("all_known_cause_codes_preserve_fixed_static_messages",()->{
            String[][] pairs={{"原生完整快照没有当前任务授权","task_authorization_unavailable"},{"原生显示尺寸或旋转未知","display_or_rotation_unknown"},{"原生显示范围未知","display_dimensions_unknown"},{"原生动作窗口集合或元数据不可用","window_metadata_or_capability_unavailable"},{"原生动作窗口集合缺失","reported_windows_missing"},{"原生动作窗口集合超出完整预算","reported_windows_budget"},{"原生动作窗口身份未知","reported_window_identity_unknown"},{"原生动作窗口范围未知","reported_window_bounds_unknown"},{"原生动作窗口身份重复","reported_window_identity_duplicate"},{"原生目标窗口类型变化","target_window_type_changed"},{"原生导航复核要求已知隐藏输入法","reported_ime_present"},{"原生目标窗口或根范围变化","target_window_or_root_bounds_changed"},{"原生目标根被报告窗口覆盖","target_root_covered_by_reported_window"},{"native census node cap","raw_node_limit"},{"native census text/byte cap","raw_text_or_byte_limit"},{"原生完整快照、输入法或窗口集合变化","complete_snapshot_ime_or_window_set_changed"},{"原生显示已退休","display_retired"},{"原生显示尺寸或旋转变化","display_dimensions_or_rotation_changed"}};
            for(String[] p:pairs)for(String prefix:new String[]{"","stale:"})
                check(p[1].equals(call("nativeCensusCopyFailureCode",new Class<?>[]{Exception.class},null,new IllegalStateException(prefix+p[0]))),"fixed code "+p[1]);
        });
        test("refusal_values_are_copied_immutable_and_failure_only",()->{
            Object g=graph();set(g,"nativeActionNodes",null);ObservationDiagnostics d=trace();d.note(ObservationDiagnostics.Event.SAMPLE_START);
            Map<String,Object> f=new LinkedHashMap<String,Object>(facts(g));d.nativeCensusUnavailable(f,1050);f.put("visited",999);
            d.finish("failed",1100);Map<String,Object> a=d.privateCensusSnapshot(1200),r=map(a.get("last_native_census_refusal"));
            check(Integer.valueOf(1).equals(map(r.get("facts")).get("visited")),"copied before caller mutation");
            check(Long.valueOf(21000).equals(a.get("deadline_elapsed_ms")),"original deadline");
            check(Integer.valueOf(0).equals(a.get("raw_pair_count"))&&!Boolean.TRUE.equals(a.get("complete_pair_recorded")),"not a census pair");
            check(!Boolean.TRUE.equals(a.get("sent_to_model"))&&!Boolean.TRUE.equals(r.get("grants_publication"))&&!Boolean.TRUE.equals(r.get("grants_action_authority")),"not a capability");
            Map<String,Object> summary=map(d.snapshot(1200).get("last_native_census_refusal"));
            check(!summary.containsKey("facts")&&Boolean.TRUE.equals(summary.get("details_in_failure_artifact")),"bounded summary only");
            check(new JSONObject(d.snapshot(1200)).toString().getBytes(StandardCharsets.UTF_8).length<ObservationDiagnostics.MAX_JSON_BYTES,"actual UTF8 summary bound");
            try{map(r.get("facts")).put("visited",2);throw new AssertionError("mutable");}catch(UnsupportedOperationException expected){check(true,"immutable facts");}
        });
        test("terminal_trace_cannot_be_rewritten",()->{
            ObservationDiagnostics d=trace();Map<String,Object> f=facts(graph());d.finish("failed",1100);d.nativeCensusUnavailable(f,1200);
            check(!d.privateCensusSnapshot(1200).containsKey("last_native_census_refusal"),"terminal freeze unchanged");
        });
        test("invalid_nested_or_textual_diagnostics_are_ignored",()->{
            for(Object bad:Arrays.asList(Collections.emptyMap(),"private payload with spaces",repeat('x',161))){
                ObservationDiagnostics d=trace();Map<String,Object> f=new LinkedHashMap<String,Object>();f.put("bad",bad);d.nativeCensusUnavailable(f,1050);
                check(!d.snapshot(1050).containsKey("last_native_census_refusal"),"bounded scalars only");
            }
        });
        test("record_has_no_invented_cause_when_original_flags_absent",()->{
            Object g=graph();set(g,"nativeActionNodes",null);Map<String,Object> f=facts(g);
            check("none".equals(f.get("failure_stage"))&&"none".equals(f.get("failure_code")),"no retrospective cause inference");
            check("hidden".equals(f.get("ime_visibility")),"actual flags copied separately from unknown reason");
        });
    }
    public static void main(String[] args)throws Exception{
        body();Map<String,Object> report=new LinkedHashMap<String,Object>();
        report.put("schema","hepta.native-census-refusal-host.v1");report.put("all_pass",true);
        report.put("cases",names.size());report.put("assertions",assertions);report.put("case_names",names);
        report.put("actual_compiled_production_methods",true);report.put("production_class_override",false);
        report.put("clock_is_explicit_host_port",true);report.put("detached_java_carriers",true);
        report.put("android_service_lifecycle_executed",false);report.put("phone_execution",false);
        report.put("actual137_failure_cause_reconstructed",false);report.put("retry_added",false);
        Files.write(Paths.get(args[0]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
    }
}
