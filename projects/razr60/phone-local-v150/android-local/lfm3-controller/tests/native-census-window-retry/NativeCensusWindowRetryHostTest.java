package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Runs actual compiled HAP origin-binding and copied-evidence methods.
 * Detached carriers do not simulate a controller, Binder, a live lease or an
 * Android callback. Live scheduling is still subject to the original owners. */
public final class NativeCensusWindowRetryHostTest {
    static final Class<?> S=NativeCensusRefusalHostTest.SERVICE,G=NativeCensusRefusalHostTest.GRAPH,R=NativeCensusRefusalHostTest.REQUEST_TYPE;
    static final List<String> cases=new ArrayList<String>();static int assertions;
    interface Check {void run()throws Exception;}
    interface Edit {void run(Fixture f)throws Exception;}
    static void ok(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Check run)throws Exception{ok(!cases.contains(name),"unique");run.run();cases.add(name);System.out.println("PASS "+name);}
    static Object alloc(Class<?> c)throws Exception{return NativeCensusRefusalHostTest.allocate(c);}
    static void put(Object o,String k,Object v)throws Exception{NativeCensusRefusalHostTest.set(o,k,v);}
    static Object get(Object o,String k)throws Exception{return NativeCensusRefusalHostTest.get(o,k);}
    static void number(Object o,String k,long n)throws Exception{
        Field f=o.getClass().getDeclaredField(k);f.setAccessible(true);
        if(f.getType()==int.class)f.setInt(o,(int)n);else if(f.getType()==long.class)f.setLong(o,n);else throw new AssertionError(k);
    }
    static Object call(String n,Class<?>[] ts,Object receiver,Object...args)throws Exception{return NativeCensusRefusalHostTest.call(n,ts,receiver,args);}
    static android.graphics.Rect rect(int l,int t,int r,int b)throws Exception{
        android.graphics.Rect x=(android.graphics.Rect)alloc(android.graphics.Rect.class);x.left=l;x.top=t;x.right=r;x.bottom=b;return x;
    }
    static Object request()throws Exception{
        Object r=alloc(R);number(r,"started",1000);number(r,"deadline",21000);
        number(r,"postEffectTaskDeadline",21000);number(r,"postEffectTransitionDeadline",21000);
        number(r,"displayId",9);number(r,"readWorksStarted",1);number(r,"readWorksFinished",1);
        put(r,"gate",new ObservationStabilityGate(1000,21000));return r;
    }
    static Exception mismatch(Object service,Object graph,int layer,android.graphics.Rect reported,int[] expected)throws Exception{
        try{call("requireNativeTargetWindowBounds",new Class<?>[]{G,int.class,android.graphics.Rect.class,int[].class},service,graph,layer,reported,expected);
            throw new AssertionError("existing mismatch must throw");
        }catch(RuntimeException failure){
            ok(failure.getClass().getName().endsWith("$StaleObservation"),"original StaleObservation preserved");
            ok(failure.getMessage().endsWith("原生目标窗口或根范围变化"),"original refusal text preserved");return failure;
        }
    }
    static void bindBegin(Object graph,Exception failure)throws Exception{
        call("bindNativeCensusBeginWindowFailure",new Class<?>[]{G,Exception.class},null,graph,failure);
    }
    static void bindSample(Object request,Object graph,IllegalArgumentException failure)throws Exception{
        call("bindNativeCensusSampleRefusal",new Class<?>[]{R,G,IllegalArgumentException.class},null,request,graph,failure);
    }
    static IllegalArgumentException refused(Object graph)throws Exception{
        try{NativeCensusRefusalHostTest.census(graph);throw new AssertionError("partial admitted");}
        catch(IllegalArgumentException failure){ok("complete native AX census missing".equals(failure.getMessage()),"exact original gate message");return failure;}
    }
    static final class Fixture {
        final Object service,graph,request;final Exception origin;final IllegalArgumentException refusal;
        Fixture()throws Exception{
            service=alloc(S);graph=NativeCensusRefusalHostTest.graph();request=request();
            origin=mismatch(service,graph,3,rect(0,0,110,100),new int[]{0,0,100,100});
            bindBegin(graph,origin);
            put(graph,"nativeActionNodes",null);put(graph,"nativeActionWindows",null);
            refusal=refused(graph);bindSample(request,graph,refusal);
        }
        boolean evidence(long now)throws Exception{return (Boolean)call("nativeCensusBeginBoundsEvidence",new Class<?>[]{R,G,long.class},service,request,graph,now);}
    }
    static void reject(String name,Edit edit)throws Exception{
        test(name,()->{Fixture f=new Fixture();edit.run(f);ok(!f.evidence(1050),"copied evidence rejected");
            refused(f.graph);ok(get(f.request,"nativeAxReadyPair")==null,"no pair granted");});
    }
    static ObservationStabilityGate.FrameKey key(String digest){return new ObservationStabilityGate.FrameKey("ctrip.android.view",7,0,0,0,100,100,digest,false);}
    static void body()throws Exception{
        test("typed_begin_same_worker_and_actual_census_gate_bound",()->{
            Fixture f=new Fixture();ok(f.evidence(1050),"only copied preconditions satisfied");
            ok(f.refusal.getClass().getName().endsWith("$NativeCensusUnavailable"),"actual typed gate");
            ok(get(f.graph,"nativeCensusRefusedRequest")==f.request,"same request");
            ok(get(f.graph,"nativeCensusBeginWindowFailure")==get(f.graph,"nativeCensusWindowFailure"),"same original typed failure");
            ok(get(f.request,"nativeAxReadyPair")==null,"not a publication");
        });
        test("copied_evidence_without_actual_live_owner_does_not_schedule",()->{
            Fixture f=new Fixture();android.os.SystemClock.setHostElapsedRealtime(1050);
            boolean retried=(Boolean)call("retryNativeCensusBeginBounds",new Class<?>[]{R,G},f.service,f.request,f.graph);
            ok(!retried,"unowned detached request fails original live owner");
            ok(((Number)get(f.request,"nativeCensusBeginBoundsRetries")).intValue()==0,"no retry consumed");
        });
        test("same_message_untyped_gate_is_insufficient",()->{
            Fixture f=new Fixture();put(f.graph,"nativeCensusRefusedRequest",null);
            bindSample(f.request,f.graph,new IllegalArgumentException("complete native AX census missing"));
            ok(!f.evidence(1050),"string is not origin authority");
        });
        test("different_graph_typed_gate_is_insufficient",()->{
            Fixture f=new Fixture(),other=new Fixture();put(f.graph,"nativeCensusRefusedRequest",null);
            bindSample(f.request,f.graph,other.refusal);ok(!f.evidence(1050),"different actual graph refused");
        });
        test("begin_binding_requires_identical_original_exception",()->{
            Fixture f=new Fixture();put(f.graph,"nativeCensusBeginWindowFailure",null);put(f.graph,"nativeCensusRefusedRequest",null);
            bindBegin(f.graph,new IllegalArgumentException("原生目标窗口或根范围变化"));
            bindSample(f.request,f.graph,f.refusal);ok(!f.evidence(1050),"message cannot replace caught begin exception");
        });
        test("finish_window_mismatch_does_not_gain_begin_origin",()->{
            Fixture f=new Fixture();put(f.graph,"nativeCensusBeginWindowFailure",null);put(f.graph,"nativeCensusRefusedRequest",null);
            mismatch(f.service,f.graph,3,rect(0,0,120,100),new int[]{0,0,100,100});
            bindSample(f.request,f.graph,f.refusal);ok(!f.evidence(1050),"no actual begin catch binding");
        });
        test("missing_target_still_terminal_with_diagnostic_scalars",()->{
            Fixture f=new Fixture();Exception absent=mismatch(f.service,f.graph,-1,null,new int[]{0,0,100,100});
            bindBegin(f.graph,absent);bindSample(f.request,f.graph,refused(f.graph));
            ok(!f.evidence(1050),"target absence not retryable");
            Map<String,Object> facts=NativeCensusRefusalHostTest.facts(f.graph);
            ok(Boolean.FALSE.equals(facts.get("target_window_found"))&&Boolean.FALSE.equals(facts.get("window_geometry_only")),"absence explicit");
            ok(Integer.valueOf(-1).equals(facts.get("reported_window_right")),"no invented bounds");
        });
        test("unknown_expected_bounds_still_terminal",()->{
            Fixture f=new Fixture();Exception unknown=mismatch(f.service,f.graph,3,rect(0,0,110,100),null);
            bindBegin(f.graph,unknown);bindSample(f.request,f.graph,refused(f.graph));
            ok(!f.evidence(1050),"metadata absence not retryable");
            ok(Boolean.FALSE.equals(NativeCensusRefusalHostTest.facts(f.graph).get("expected_window_bounds_known")),"known flag");
        });
        reject("another_request",f->put(f.graph,"nativeCensusRefusedRequest",request()));
        reject("another_service",f->{Object marker=get(f.graph,"nativeCensusWindowFailure");put(marker,"issuer",alloc(S));});
        reject("changed_display",f->number(f.graph,"displayId",10));
        reject("changed_window",f->number(f.graph,"windowId",8));
        reject("changed_selected_root",f->((android.graphics.Rect)get(f.graph,"bounds")).right=99);
        reject("changed_expected_window",f->put(f.graph,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,100,100},"Frame",1,9,new int[]{0,0,101,100},"")));
        reject("already_retried_once",f->number(f.request,"nativeCensusBeginBoundsRetries",1));
        reject("worker_not_drained",f->number(f.request,"readWorksFinished",0));
        reject("no_started_worker",f->{number(f.request,"readWorksStarted",0);number(f.request,"readWorksFinished",0);});
        reject("graph_started_before_request",f->number(f.graph,"readStartedElapsedMs",999));
        reject("graph_read_clock_reversed",f->number(f.graph,"readCompletedElapsedMs",1009));
        reject("graph_completed_after_current_time",f->number(f.graph,"readCompletedElapsedMs",1051));
        reject("request_deadline_reached",f->number(f.request,"deadline",1050));
        reject("task_deadline_reached",f->number(f.request,"postEffectTaskDeadline",1050));
        reject("transition_deadline_reached",f->number(f.request,"postEffectTransitionDeadline",1050));
        reject("physical_display",f->number(f.request,"displayId",0));
        reject("incomplete_native_graph",f->put(f.graph,"nativeObservationComplete",false));
        reject("pending_nodes",f->put(f.graph,"collectionStats",NativeCensusRefusalHostTest.stats(1,1,1,0,0,0)));
        reject("ime_not_hidden",f->put(f.graph,"state",new ObservationState(NativeCensusRefusalHostTest.HASH,ImeVisibility.VISIBLE)));
        reject("raw_copy_already_attempted",f->number(f.graph,"nativeCensusNodeAttempts",1));
        reject("raw_build_exists",f->put(f.graph,"nativeActionBuilding",new ArrayList<NativeActionSnapshotCheck.Node>()));
        reject("reported_windows_already_available",f->put(f.graph,"nativeActionWindows",Collections.emptyMap()));
        test("window_diagnostics_are_existing_scalar_copies_under_original_cap",()->{
            Fixture f=new Fixture();Map<String,Object> facts=NativeCensusRefusalHostTest.facts(f.graph);
            ok(facts.size()==63,"45 original plus 18 scalar fields");
            ok(Boolean.TRUE.equals(facts.get("target_window_found"))&&Boolean.TRUE.equals(facts.get("window_geometry_only")),"explicit known target");
            ok(Integer.valueOf(100).equals(facts.get("expected_window_right"))&&Integer.valueOf(110).equals(facts.get("reported_window_right")),"both existing bounds");
            ok(Integer.valueOf(100).equals(facts.get("selected_root_right")),"selected root");
            ObservationDiagnostics trace=NativeCensusRefusalHostTest.trace();trace.nativeCensusUnavailable(facts,1050);
            Map<String,Object> failure=NativeCensusRefusalHostTest.map(trace.privateCensusSnapshot(1050).get("last_native_census_refusal"));
            ok(failure!=null&&Integer.valueOf(0).equals(failure.get("additional_reads")),"no new IO for diagnosis");
            ok(Boolean.FALSE.equals(failure.get("grants_publication"))&&Boolean.FALSE.equals(failure.get("grants_action_authority")),"diagnostic grants nothing");
        });
        test("spent_retry_locks_successor_budget_without_rejecting_identity",()->{
            Fixture f=new Fixture();
            ok((Boolean)call("spendNativeCensusBeginBoundsRetry",new Class<?>[]{R},null,f.request),"first budget consumption");
            ok(Boolean.TRUE.equals(get(f.request,"postEffectSamplingRejected")),"existing successor candidate refusal latched");
            ok(!Boolean.TRUE.equals(get(f.request,"postEffectIdentityRejected"))&&!Boolean.TRUE.equals(get(f.request,"readRecoveryRejected")),"identity/recovery authority unchanged");
            ok(((Number)get(f.request,"nativeCensusBeginBoundsRetries")).intValue()==1&&!f.evidence(1050),"no second same-request retry");
            ok(!(Boolean)call("spendNativeCensusBeginBoundsRetry",new Class<?>[]{R},null,f.request),"second consumption denied");
            ok(((Number)get(f.request,"nativeCensusBeginBoundsRetries")).intValue()==1,"no reset or extra budget");
        });
        test("spent_successor_flag_does_not_renew_or_retire_current_gate",()->{
            Fixture f=new Fixture();ObservationStabilityGate gate=(ObservationStabilityGate)get(f.request,"gate");
            ok(gate.sample(1050,null,true)==ObservationStabilityGate.Result.WAIT,"discarded sample has no key");
            ok((Boolean)call("spendNativeCensusBeginBoundsRetry",new Class<?>[]{R},null,f.request),"spend once");
            ok(gate.sample(1250,key("new"),true)==ObservationStabilityGate.Result.WAIT,"current first new frame");
            ok(gate.sample(1450,key("new"),true)==ObservationStabilityGate.Result.READY,"current second new frame");
            ok(gate.sample(16000,null,true)==ObservationStabilityGate.Result.EXPIRED,"original settle deadline retained");
            ok(Boolean.TRUE.equals(get(f.request,"postEffectSamplingRejected")),"successor remains rejected");
        });
        test("old_evidence_reset_requires_two_new_gate_samples",()->{
            ObservationStabilityGate gate=new ObservationStabilityGate(1000,21000);
            ok(gate.sample(1000,key("before"),true)==ObservationStabilityGate.Result.WAIT,"old seed");
            ok(gate.sample(1050,null,true)==ObservationStabilityGate.Result.WAIT,"failed graph contributes no key");
            gate.resetEvidence();
            ok(gate.sample(1250,key("fresh"),true)==ObservationStabilityGate.Result.WAIT,"first fresh insufficient");
            ok(gate.sample(1450,key("fresh"),true)==ObservationStabilityGate.Result.READY,"second complete caller key under old gate");
        });
        test("original_fifteen_second_settle_deadline_is_not_renewed",()->{
            ObservationStabilityGate gate=new ObservationStabilityGate(1000,21000);
            ok(gate.sample(15999,null,true)==ObservationStabilityGate.Result.WAIT,"last original settle millisecond");
            gate.resetEvidence();
            ok(gate.nextSampleDelay(15999)==1,"delay clipped to original settle");
            ok(gate.sample(16000,null,true)==ObservationStabilityGate.Result.EXPIRED,"original 15 seconds");
            ok(gate.requestAlive(20999,true),"original capture reserve remains");
            ok(!gate.requestAlive(21000,true),"original 20 seconds ends");
        });
        test("clipped_deadline_and_retired_gate_stay_terminal",()->{
            ObservationStabilityGate gate=new ObservationStabilityGate(1000,2000);
            ok(gate.sample(1999,null,true)==ObservationStabilityGate.Result.WAIT,"clipped last millisecond");
            ok(gate.sample(2000,null,true)==ObservationStabilityGate.Result.EXPIRED,"task clip");
            gate=new ObservationStabilityGate(1000,21000);gate.retire();
            ok(gate.sample(1050,null,true)==ObservationStabilityGate.Result.CANCELLED,"retired original request");
        });
    }
    public static void main(String[] args)throws Exception{
        body();Map<String,Object> report=new LinkedHashMap<String,Object>();
        report.put("schema","hepta.native-census-window-retry-host.v1");report.put("all_pass",true);
        report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_names",cases);
        report.put("actual_compiled_production_methods",true);report.put("production_class_override",false);
        report.put("clock_is_explicit_host_port",true);report.put("detached_java_carriers",true);
        report.put("live_owner_positive_scheduling_executed",false);report.put("android_service_lifecycle_executed",false);
        report.put("phone_execution",false);report.put("actual139_geometry_subcase_inferred",false);
        Files.write(Paths.get(args[0]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
    }
}
