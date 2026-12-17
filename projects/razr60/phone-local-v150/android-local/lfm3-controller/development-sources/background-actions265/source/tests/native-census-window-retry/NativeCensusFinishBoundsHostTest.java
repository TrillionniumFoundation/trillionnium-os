package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Actual production origin/evidence gates over detached Java carriers.
 * No Android window census, live controller or scheduled callback is simulated. */
public final class NativeCensusFinishBoundsHostTest {
    static final Class<?> S=NativeCensusWindowRetryHostTest.S,G=NativeCensusWindowRetryHostTest.G,R=NativeCensusWindowRetryHostTest.R;
    static final List<String> names=new ArrayList<String>(); static int assertions;
    interface Case {void run()throws Exception;}
    interface Edit {void apply(Fixture f)throws Exception;}
    static void ok(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static void test(String n,Case c)throws Exception{ok(!names.contains(n),"unique");c.run();names.add(n);System.out.println("PASS "+n);}
    static Object alloc(Class<?> c)throws Exception{return NativeCensusWindowRetryHostTest.alloc(c);}
    static void put(Object o,String n,Object v)throws Exception{NativeCensusWindowRetryHostTest.put(o,n,v);}
    static Object get(Object o,String n)throws Exception{return NativeCensusWindowRetryHostTest.get(o,n);}
    static void number(Object o,String n,long v)throws Exception{NativeCensusWindowRetryHostTest.number(o,n,v);}
    static Object call(String n,Class<?>[] t,Object o,Object...a)throws Exception{return NativeCensusWindowRetryHostTest.call(n,t,o,a);}
    static void bindFinish(Object g,Exception e)throws Exception{call("bindNativeCensusFinishWindowFailure",new Class<?>[]{G,Exception.class},null,g,e);}
    static final class Fixture {
        final Object service,graph,request; final Exception origin; final IllegalArgumentException refusal;
        Fixture(boolean candidate)throws Exception{this(candidate,1,1,0,0,100,100,100,0,200,100);}
        Fixture(boolean candidate,int visited,int retained,int l,int t,int r,int b,int rl,int rt,int rr,int rb)throws Exception{
            service=alloc(S);graph=NativeCensusRefusalHostTest.graph();request=NativeCensusWindowRetryHostTest.request();
            put(graph,"bounds",NativeCensusWindowRetryHostTest.rect(l,t,r,b));
            put(graph,"windowMetadata",ObservedWindowMetadata.observed(new int[]{l,t,r,b},"android.widget.FrameLayout",1,9,new int[]{l,t,r,b},""));
            put(graph,"collectionStats",NativeCensusRefusalHostTest.stats(visited,retained,0,0,0,0));
            NativeCensusRefusalHostTest.rows(graph).clear();NativeCensusRefusalHostTest.refs(graph).clear();
            for(int i=0;i<retained;i++){
                String id="n"+(i+1),path=i==0?"0":"0/"+(i-1);
                NativeCensusRefusalHostTest.rows(graph).add(NativeCensusRefusalHostTest.node(id,path));
                NativeCensusRefusalHostTest.refs(graph).put(id,NativeCensusRefusalHostTest.ref());
            }
            ArrayList<NativeActionSnapshotCheck.Node> raw=new ArrayList<NativeActionSnapshotCheck.Node>();
            for(int i=0;i<visited;i++)raw.add(NativeCensusRefusalHostTest.raw());
            put(graph,"nativeActionBuilding",raw);put(graph,"nativeActionNodes",null);number(graph,"nativeCensusNodeAttempts",visited);
            origin=NativeCensusWindowRetryHostTest.mismatch(service,graph,0,NativeCensusWindowRetryHostTest.rect(rl,rt,rr,rb),new int[]{l,t,r,b});
            if(candidate)bindFinish(graph,origin);
            call("recordNativeCensusCopyFailure",new Class<?>[]{G,String.class,Exception.class},null,graph,"finish",origin);
            put(graph,"nativeActionBuilding",null);
            refusal=NativeCensusWindowRetryHostTest.refused(graph);NativeCensusWindowRetryHostTest.bindSample(request,graph,refusal);
        }
        boolean evidence(long now)throws Exception{return (Boolean)call("nativeCensusFinishBoundsEvidence",new Class<?>[]{R,G,long.class},service,request,graph,now);}
        boolean begin()throws Exception{return (Boolean)call("nativeCensusBeginBoundsEvidence",new Class<?>[]{R,G,long.class},service,request,graph,1050L);}
    }
    static void reject(String name,Edit edit)throws Exception{
        test(name,()->{Fixture f=new Fixture(true);edit.apply(f);ok(!f.evidence(1050),"finish evidence refused");
            NativeCensusWindowRetryHostTest.refused(f.graph);ok(get(f.request,"nativeAxReadyPair")==null,"no pair granted");});
    }
    static void baseline()throws Exception{
        test("152_actual_shape_finish_refusal_has_no_existing_begin_retry",()->{
            Fixture f=new Fixture(false,128,79,1224,0,2448,2992,0,0,1224,2992);
            ok(NativeCensusRefusalHostTest.complete(f.graph),"compact graph was complete");
            ok("finish".equals(get(f.graph,"nativeCensusFailureStage")),"actual stage");
            ok("target_window_or_root_bounds_changed".equals(get(f.graph,"nativeCensusFailureCode")),"actual failure code");
            ok(get(f.graph,"nativeActionNodes")==null,"failed raw census discarded");
            ok(!f.begin()&&get(f.graph,"nativeCensusRefusedRequest")==null,"152 cannot bind finish as begin retry");
        });
    }
    static void candidate()throws Exception{
        test("complete_finish_same_window_translation_only_grants_read_preconditions",()->{
            Fixture f=new Fixture(true);ok(f.evidence(1050),"eligible copied evidence");ok(!f.begin(),"not a begin-origin workaround");
            ok(get(f.graph,"nativeCensusFinishWindowFailure")==get(f.graph,"nativeCensusWindowFailure"),"same actual typed exception origin");
            ok(get(f.graph,"nativeCensusRefusedRequest")==f.request,"same actual census refusal/request");
            ok(get(f.graph,"nativeActionNodes")==null&&get(f.graph,"nativeActionBuilding")==null,"raw copy remains discarded");
            ok(get(f.request,"nativeAxReadyPair")==null,"no observation pair or publication");
        });
        test("actual152_128_79_horizontal_transition_shape_is_eligible",()->{
            Fixture f=new Fixture(true,128,79,1224,0,2448,2992,0,0,1224,2992);ok(f.evidence(1050),"actual captured geometry/count shape");
            Map<String,Object> facts=NativeCensusRefusalHostTest.facts(f.graph);
            ok(Integer.valueOf(128).equals(facts.get("visited"))&&Integer.valueOf(79).equals(facts.get("retained")),"exact traversal/retention");
            ok(Integer.valueOf(128).equals(facts.get("raw_copied_before_failure")),"full raw copy before finish refusal");
            ok(Integer.valueOf(1224).equals(facts.get("expected_window_left"))&&Integer.valueOf(0).equals(facts.get("reported_window_left")),"actual translation shape");
        });
        test("detached_request_cannot_schedule_even_with_finish_evidence",()->{
            Fixture f=new Fixture(true);android.os.SystemClock.setHostElapsedRealtime(1050);
            ok(!(Boolean)call("retryNativeCensusBeginBounds",new Class<?>[]{R,G},f.service,f.request,f.graph),"live controller owner still required");
            ok(Integer.valueOf(0).equals(get(f.request,"nativeCensusBeginBoundsRetries")),"no false budget spend");
        });
        test("generic_same_message_cannot_bind_finish_origin",()->{
            Fixture f=new Fixture(true);put(f.graph,"nativeCensusFinishWindowFailure",null);put(f.graph,"nativeCensusRefusedRequest",null);
            put(f.graph,"nativeCensusFailureStage",null);put(f.graph,"nativeActionBuilding",new ArrayList<NativeActionSnapshotCheck.Node>(Collections.singletonList(NativeCensusRefusalHostTest.raw())));
            bindFinish(f.graph,new IllegalArgumentException("原生目标窗口或根范围变化"));
            ok(get(f.graph,"nativeCensusFinishWindowFailure")==null,"not the actual caught exception");
            put(f.graph,"nativeActionBuilding",null);NativeCensusWindowRetryHostTest.bindSample(f.request,f.graph,f.refusal);ok(!f.evidence(1050),"no string authority");
        });
        test("different_graph_typed_refusal_cannot_bind",()->{
            Fixture f=new Fixture(true),g=new Fixture(true);put(f.graph,"nativeCensusRefusedRequest",null);
            NativeCensusWindowRetryHostTest.bindSample(f.request,f.graph,g.refusal);ok(!f.evidence(1050),"actual census graph identity");
        });
        test("untyped_census_refusal_cannot_bind",()->{
            Fixture f=new Fixture(true);put(f.graph,"nativeCensusRefusedRequest",null);
            NativeCensusWindowRetryHostTest.bindSample(f.request,f.graph,new IllegalArgumentException("complete native AX census missing"));
            ok(!f.evidence(1050),"actual typed census refusal required");
        });
        test("resizing_window_remains_terminal",()->{Fixture f=new Fixture(true,1,1,0,0,100,100,100,0,201,100);ok(!f.evidence(1050),"not same-sized translation");});
        test("root_inside_larger_window_is_not_this_translation",()->{
            Fixture f=new Fixture(true);Object origin=get(f.graph,"nativeCensusWindowFailure");put(origin,"expected",new int[]{-1,0,100,100});
            put(f.graph,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,100,100},"Frame",1,9,new int[]{-1,0,100,100},""));
            ok(!f.evidence(1050),"expected window must be selected root");
        });
        reject("finish_missing_original_marker",f->put(f.graph,"nativeCensusFinishWindowFailure",null));
        reject("finish_begin_origin_present",f->put(f.graph,"nativeCensusBeginWindowFailure",get(f.graph,"nativeCensusWindowFailure")));
        reject("finish_missing_target",f->put(get(f.graph,"nativeCensusWindowFailure"),"knownGeometryChange",false));
        reject("finish_other_request",f->put(f.graph,"nativeCensusRefusedRequest",NativeCensusWindowRetryHostTest.request()));
        reject("finish_other_service",f->put(get(f.graph,"nativeCensusWindowFailure"),"issuer",alloc(S)));
        reject("finish_other_graph_marker",f->put(get(f.graph,"nativeCensusWindowFailure"),"graph",NativeCensusRefusalHostTest.graph()));
        reject("finish_changed_display",f->number(f.graph,"displayId",10));
        reject("finish_changed_window",f->number(f.graph,"windowId",8));
        reject("finish_changed_root",f->((android.graphics.Rect)get(f.graph,"bounds")).right=99);
        reject("finish_original_failure_stage_required",f->put(f.graph,"nativeCensusFailureStage","collect"));
        reject("finish_original_geometry_failure_required",f->put(f.graph,"nativeCensusFailureCode","reported_windows_missing"));
        reject("finish_previous_begin_budget_blocks_retry",f->number(f.request,"nativeCensusBeginBoundsRetries",1));
        reject("finish_worker_not_drained",f->number(f.request,"readWorksFinished",0));
        reject("finish_no_worker",f->{number(f.request,"readWorksStarted",0);number(f.request,"readWorksFinished",0);});
        reject("finish_old_graph",f->number(f.graph,"readStartedElapsedMs",999));
        reject("finish_reversed_read_clock",f->number(f.graph,"readCompletedElapsedMs",1009));
        reject("finish_future_read_clock",f->number(f.graph,"readCompletedElapsedMs",1051));
        reject("finish_expired_request",f->number(f.request,"deadline",1050));
        reject("finish_expired_task",f->number(f.request,"postEffectTaskDeadline",1050));
        reject("finish_expired_transition",f->number(f.request,"postEffectTransitionDeadline",1050));
        reject("finish_physical_display",f->number(f.request,"displayId",1));
        reject("finish_incomplete_graph",f->put(f.graph,"nativeObservationComplete",false));
        reject("finish_truncated_graph",f->put(f.graph,"truncated",true));
        reject("finish_pending_nodes",f->put(f.graph,"collectionStats",NativeCensusRefusalHostTest.stats(1,1,1,0,0,0)));
        reject("finish_ime_visible",f->put(f.graph,"state",new ObservationState(NativeCensusRefusalHostTest.HASH,ImeVisibility.VISIBLE)));
        reject("finish_missing_begin_windows",f->put(f.graph,"nativeActionWindows",null));
        reject("finish_incomplete_copy_attempts",f->number(f.graph,"nativeCensusNodeAttempts",0));
        reject("finish_incomplete_copy_count",f->number(f.graph,"nativeCensusCopiedBeforeFailure",0));
        reject("finish_old_raw_nodes_still_present",f->put(f.graph,"nativeActionNodes",Arrays.asList(NativeCensusRefusalHostTest.raw(),NativeCensusRefusalHostTest.raw())));
        reject("finish_raw_builder_not_discarded",f->put(f.graph,"nativeActionBuilding",new ArrayList<NativeActionSnapshotCheck.Node>()));
        test("finish_spends_same_once_budget_and_blocks_all_successors",()->{
            Fixture f=new Fixture(true);ok((Boolean)call("spendNativeCensusBeginBoundsRetry",new Class<?>[]{R},null,f.request),"same budget spent once");
            ok(!f.evidence(1050)&&!f.begin(),"neither origin can obtain a second read");
            ok(Boolean.TRUE.equals(get(f.request,"postEffectSamplingRejected")),"existing successor refusal retained");
            ok(!(Boolean)call("spendNativeCensusBeginBoundsRetry",new Class<?>[]{R},null,f.request),"no second consumption");
        });
        test("finish_refusal_diagnostic_survives_evidence_reset",()->{
            Fixture f=new Fixture(true);ObservationDiagnostics d=NativeCensusRefusalHostTest.trace();
            d.nativeCensusUnavailable(NativeCensusRefusalHostTest.facts(f.graph),1050);d.reset();d.note(ObservationDiagnostics.Event.SAMPLE_NATIVE_FINISH_BOUNDS_RETRY);
            Map<String,Object> snapshot=d.privateCensusSnapshot(1100);
            ok(snapshot.get("last_native_census_refusal")!=null,"original refusal receipt retained");
            ok(Boolean.FALSE.equals(snapshot.get("grants_publication"))&&Boolean.FALSE.equals(snapshot.get("grants_action_authority")),"receipt does not grant anything");
        });
    }
    public static void main(String[] args)throws Exception{
        boolean baseline="baseline".equals(args[0]);if(baseline)baseline();else candidate();
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("schema","hepta.native-census-finish-bounds-host.v1");
        r.put("all_pass",true);r.put("cases",names.size());r.put("assertions",assertions);r.put("case_names",names);
        r.put("baseline_finish_gap_reproduced",baseline);r.put("actual_compiled_production_methods",true);
        r.put("production_class_override",false);r.put("actual152_geometry_and_counts_as_detached_fixture",true);
        r.put("android_window_census_replayed",false);r.put("live_owner_positive_scheduling_executed",false);
        r.put("android_service_lifecycle_executed",false);r.put("phone_execution",false);
        Files.write(Paths.get(args[1]),(new JSONObject(r).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
    }
}
