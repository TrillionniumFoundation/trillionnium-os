package org.trillionnium.hepta.local;

import android.graphics.Rect;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Complete current Service diagnostic methods; detached synthetic values only.
 * The host SystemClock port supplies time. No Android Service constructor,
 * accessibility node/window query, screenshot, input, retry or dispatch runs.
 * Every product class comes from one complete compiled application jar.
 */
public final class XiaomiScreenshotRejectionHostTest {
    static final Class<?> HAP=HeptaAccessibilityService.class;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions;static boolean candidate;
    interface Work{void run()throws Exception;}
    static void yes(boolean v,String m){assertions++;if(!v)throw new AssertionError(m);}
    static void one(String name,Work w)throws Exception {
        int before=assertions;w.run();Map<String,Object> row=new LinkedHashMap<String,Object>();
        row.put("name",name);row.put("passed",true);row.put("assertions",assertions-before);cases.add(row);
    }
    static Object empty(Class<?> c)throws Exception{return XiaomiHapPeerHostTest.empty(c);}
    static void set(Object o,String k,Object v)throws Exception{XiaomiHapPeerHostTest.put(o,k,v);}
    static Object get(Object o,String k)throws Exception{return XiaomiHapPeerHostTest.get(o,k);}
    static Object invoke(Object target,String name,Class<?>[] types,Object... args)throws Exception {
        Method m=HAP.getDeclaredMethod(name,types);m.setAccessible(true);
        try{return m.invoke(target,args);}catch(InvocationTargetException e){
            Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;if(t instanceof Error)throw (Error)t;throw e;}
    }
    static Map<String,Object> map(Object... kv){Map<String,Object> m=new LinkedHashMap<String,Object>();for(int i=0;i<kv.length;i+=2)m.put((String)kv[i],kv[i+1]);return m;}
    @SuppressWarnings("unchecked")static Map<String,Object> obj(Object x){return (Map<String,Object>)x;}
    static String hash(String s){return XiaomiVisualPriceHostTest.sha(s);}
    static Object mark(long events,long unknown,long content,long boundary)throws Exception {
        Class<?> c=Class.forName(HAP.getName()+"$ObservationEventWatermark");
        Constructor<?> k=c.getDeclaredConstructor(long.class,long.class,long.class,long.class);k.setAccessible(true);
        return k.newInstance(events,unknown,content,boundary);
    }
    static NativeActionSnapshotCheck.Node node(String path,String parent,int children,String text){
        Map<String,Object> m=map("path",path,"parent_class",parent,"package",XiaomiVisualPriceHostTest.PKG,
            "window_id",702,"class","android.widget.FrameLayout","view_id","","text",text,"description","",
            "label",text,"ref_signature_sha256",hash("fixture-ref-"+text),"bounds",Arrays.asList(0,0,100,200),
            "visible",true,"enabled",true,"clickable",false,"editable",false,"scrollable",false,"focused",false,
            "password",false,"selected",false,"checkable",false,"checked",false,"children",children,
            "scroll_actions","hepta.observed-scroll-actions.v1|observed","ime_enter","hepta.observed-ime-enter.v1|true|false|null",
            "input_sha256",null,"action_click",false);
        return new NativeActionSnapshotCheck.Node(m);
    }
    static final class Fixture {
        final XiaomiHapPeerHostTest.Fixture owner;
        final Object before,after,identity,product;
        final Class<?> productType;
        final ObservationDiagnostics trace;
        Fixture(boolean sampledProof)throws Exception {
            owner=new XiaomiHapPeerHostTest.Fixture(XiaomiVisualPriceHostTest.OWNER);
            set(owner.request,"started",0L);set(owner.request,"deadline",10000L);set(owner.request,"initialTaskDeadline",10000L);
            set(owner.request,"requestId","d6dd0a22cdf54f659224debc600725fd");
            trace=new ObservationDiagnostics(owner.task,"d6dd0a22cdf54f659224debc600725fd",owner.start.target.ownerSha256,
                    XiaomiVisualPriceHostTest.PKG,XiaomiVisualPriceHostTest.GEN,7,1,0,10000);
            set(owner.request,"trace",trace);set(owner.request,"events",12L);set(owner.request,"contentEvents",12L);
            before=graph("fixture-A",500,900);after=graph("fixture-B",2100,2900);set(owner.request,"captured",before);
            Class<?> identityType=Class.forName(HAP.getName()+"$CaptureIdentity");identity=empty(identityType);
            set(identity,"eventWatermark",mark(10,0,10,0));set(identity,"capturedAt",1000L);
            productType=Class.forName(HAP.getName()+"$ObservationProduct");product=empty(productType);
            set(product,"identity",identity);set(product,"pairCompletedWatermark",mark(12,0,12,0));
            set(product,"pairStartedAt",2000L);set(product,"pairCompletedAt",3000L);
            if(sampledProof)set(product,"xiaomiHomeSamplingProof",Collections.emptyMap());
        }
        Object graph(String label,long began,long ended)throws Exception {
            Object g=empty(owner.graphType);
            set(g,"packageName",XiaomiVisualPriceHostTest.PKG);set(g,"displayId",7);set(g,"windowId",702);
            set(g,"backgroundGeneration",XiaomiVisualPriceHostTest.GEN);set(g,"backgroundOwnerSha",owner.start.target.ownerSha256);
            set(g,"nativeActionTaskId",owner.task);set(g,"nativeActionAuthorizationSha",owner.start.auth.sha256);
            set(g,"nativeActionTargetSha",owner.start.target.targetSha256);set(g,"nativeActionGoalSha",owner.start.target.nativeGoal.contractSha256);
            set(g,"nativeActionSelectionSha",NativeAppObservation.selectionSha(owner.start.selection));
            set(g,"nativeActionWidth",100);set(g,"nativeActionHeight",200);set(g,"profileWindow",owner.window);
            Rect r=(Rect)empty(Rect.class);r.left=0;r.top=0;r.right=100;r.bottom=200;set(g,"bounds",r);
            set(g,"nativeObservationComplete",true);set(g,"nativeActionNodes",Arrays.asList(node("0","",1,""),node("0/0","android.widget.FrameLayout",0,label)));
            set(g,"state",new ObservationState(hash("tree-"+label),ImeVisibility.HIDDEN));set(g,"digest",hash("state-"+label));
            set(g,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,100,200},"android.widget.FrameLayout",1,0,new int[]{0,0,100,200},XiaomiVisualPriceHostTest.PKG));
            set(g,"nativeActionWindows",map("display_id",7,"target_window_id",702,"target_layer",0,
                    "other_window_roots_traversed",false,"unreported_windows_excluded",false,"windows",Collections.singletonList(
                    map("active",false,"bounds",Arrays.asList(0,0,100,200),"display_id",7,"focused",true,"layer",0,"type",1,"window_id",702))));
            set(g,"collectionStats",new PhoneObservation.CollectionStats(1536,1536,32768,2,2,label.length(),0,0,0,0,ended-began));
            set(g,"nativeActionText",label.length());set(g,"nativeActionBytes",1024);set(g,"readStartedElapsedMs",began);set(g,"readCompletedElapsedMs",ended);
            set(g,"rows",new ArrayList<PhoneObservation.Node>());set(g,"refs",new HashMap<String,Object>());
            return g;
        }
        void record(Object after,String reason)throws Exception {
            invoke(owner.service,"recordXiaomiHomeScreenshotRefusal",new Class<?>[]{owner.requestType,productType,owner.graphType,String.class},owner.request,product,after,reason);
        }
        ObservationDiagnostics.CensusStamp stamp(Object g)throws Exception {
            return (ObservationDiagnostics.CensusStamp)invoke(null,"nativeDiagnosticCensus",new Class<?>[]{owner.graphType},g);
        }
        Map<String,Object> result(){trace.finish("failed",6000);return trace.privateCensusSnapshot(6000);}
    }
    static void hasPair(Map<String,Object> r,boolean wanted){
        yes(Boolean.valueOf(wanted).equals(r.get("complete_pair_recorded")),"expected pair presence");
        yes(((Number)r.get("raw_pair_count")).intValue()==(wanted?1:0),"at most one actual copied pair");
        for(String k:Arrays.asList("grants_action_authority","grants_publication","business_verified","changes_deadline"))yes(Boolean.FALSE.equals(r.get(k)),k);
        yes(((Number)r.get("additional_node_samples")).intValue()==0,"no new node read");
        yes(((Number)r.get("additional_screenshots")).intValue()==0,"no new screenshot");
    }
    public static void main(String[] args)throws Exception {
        candidate=args[0].equals("candidate");Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);XiaomiHapPeerHostTest.unsafe=f.get(null);
        one("equal_sampling_no_classified_proof_records_actual_refusal",()->{
            Fixture x=new Fixture(false);yes(x.owner.gate("xiaomiHomeOwner"),"unchanged actual HOME owner gate");x.record(x.after,"boundary_or_unknown_event");
            Map<String,Object> r=x.result();hasPair(r,candidate);yes(get(x.product,"xiaomiHomeSamplingProof")==null,"no classified proof fabricated");
            yes((Long)get(x.owner.request,"deadline")==10000L&&(Long)get(x.owner.request,"events")==12L,"original deadline and event count unchanged");
            if(candidate)yes("boundary_or_unknown_event".equals(obj(r.get("selected_pair_xiaomi_home_rejection")).get("reason")),"actual fixed reason retained");
        });
        one("existing_classified_sampling_diagnostic_preserved",()->{Fixture x=new Fixture(true);x.record(x.after,"pair_seal_rejected");hasPair(x.result(),true);});
        one("missing_after_is_not_invented_complete_pair",()->{Fixture x=new Fixture(false);x.record(null,"complete_graph_unavailable");Map<String,Object> r=x.result();hasPair(r,false);if(candidate)yes("complete_pair_unavailable".equals(obj(r.get("last_xiaomi_home_screenshot_rejection")).get("status")),"missing after remains unknown");});
        one("incomplete_after_is_not_repaired",()->{Fixture x=new Fixture(false);set(x.after,"nativeObservationComplete",false);x.record(x.after,"home_comparator_rejected");hasPair(x.result(),false);});
        one("same_complete_values_remain_diagnostic_not_stability",()->{Fixture x=new Fixture(false);Object same=x.graph("fixture-A",2100,2900);x.record(same,"pair_seal_rejected");Map<String,Object> r=x.result();hasPair(r,candidate);if(candidate)yes(Boolean.TRUE.equals(obj(r.get("last_xiaomi_home_screenshot_rejection")).get("pair_equal")),"equal facts not fabricated as difference");});
        one("later_sample_does_not_replace_rejected_screenshot_pair",()->{Fixture x=new Fixture(false);x.record(x.after,"home_comparator_rejected");Object later=x.graph("fixture-C",4100,4500);x.trace.fullGraphChange("sample_graph",x.stamp(x.after),x.stamp(later),5500);Map<String,Object> r=x.result();hasPair(r,true);yes((candidate?"screenshot_graph":"sample_graph").equals(r.get("selected_pair_stage")),"source priority is explicit");if(candidate)yes(hash("tree-fixture-B").equals(obj(r.get("after")).get("app_tree_sha256")),"original rejected screenshot after value retained");});
        one("foreign_read_authorization_no_diagnostic_raw_copy",()->{Fixture x=new Fixture(false);set(x.owner.request,"readAuthorization",x.owner.start.auth.bind(x.owner.task));x.record(x.after,"owner_or_graph_unavailable");hasPair(x.result(),false);});
        one("foreign_controller_no_diagnostic_raw_copy",()->{Fixture x=new Fixture(false);set(x.owner.request,"initialController",empty(LocalTaskController.class));x.record(x.after,"owner_or_graph_unavailable");hasPair(x.result(),false);});
        one("physical_display_no_diagnostic_raw_copy",()->{Fixture x=new Fixture(false);set(x.owner.request,"displayId",0);x.record(x.after,"owner_or_graph_unavailable");hasPair(x.result(),false);});
        one("cancelled_owner_no_diagnostic_raw_copy",()->{Fixture x=new Fixture(false);set(x.owner.request,"cancel",(HeptaAccessibilityService.Cancellation)()->true);x.record(x.after,"owner_or_graph_unavailable");hasPair(x.result(),false);});
        one("rejected_home_identity_does_not_suppress_failure_evidence",()->{Fixture x=new Fixture(false);set(x.owner.request,"initialHomeIdentityRejected",true);yes(!x.owner.gate("xiaomiHomeOwner"),"publication owner remains rejected");x.record(x.after,"owner_or_graph_unavailable");hasPair(x.result(),candidate);yes(!x.owner.gate("xiaomiHomeOwner"),"diagnostic cannot restore admission");});
        one("foreign_graph_identity_is_not_copied_as_same_pair",()->{Fixture x=new Fixture(false);set(x.after,"backgroundGeneration","aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");x.record(x.after,"captured_or_fresh_identity_rejected");hasPair(x.result(),false);});
        one("unknown_reason_ignored",()->{Fixture x=new Fixture(false);x.record(x.after,"invented-reason");hasPair(x.result(),false);});
        one("missing_capture_identity_is_not_filled",()->{Fixture x=new Fixture(false);set(x.product,"identity",null);x.record(x.after,"home_comparator_rejected");hasPair(x.result(),false);});
        one("missing_endpoint_watermark_is_not_filled",()->{Fixture x=new Fixture(false);set(x.product,"pairCompletedWatermark",null);x.record(x.after,"home_comparator_rejected");hasPair(x.result(),false);});
        one("terminal_trace_cannot_be_rewritten",()->{Fixture x=new Fixture(false);x.trace.finish("failed",4000);Map<String,Object> old=x.trace.privateCensusSnapshot(4000);x.record(x.after,"home_comparator_rejected");yes(old.equals(x.trace.privateCensusSnapshot(4000)),"terminal remains immutable");});
        if(candidate)one("native_census_refusal_remains_same_exception_contract",()->{
            Fixture x=new Fixture(false);set(x.after,"nativeObservationComplete",false);Exception original=null,wrapped=null;
            try{invoke(null,"nativeAxCensus",new Class<?>[]{x.owner.graphType},x.after);}catch(Exception e){original=e;}
            try{invoke(x.owner.service,"nativeXiaomiHomeCensus",new Class<?>[]{x.owner.requestType,x.owner.graphType},x.owner.request,x.after);}catch(Exception e){wrapped=e;}
            yes(original!=null&&wrapped!=null&&original.getClass()==wrapped.getClass()&&Objects.equals(original.getMessage(),wrapped.getMessage()),"same original refusal class/message");
            yes("nativeAxCensus".equals(wrapped.getStackTrace()[0].getMethodName()),"exception retains actual original origin");
            Map<String,Object> r=x.result();hasPair(r,false);yes(r.containsKey("last_native_census_refusal"),"already read scalar refusal preserved");
        });
        XiaomiHapPeerHostTest.field(HAP,"live").set(null,null);
        Map<String,Object> report=map("schema","hepta.xiaomi142-service-diagnostic-host.v1","passed",true,"mode",args[0],"cases",cases.size(),"assertions",assertions,"checks",cases,
            "actual_complete_production_methods_invoked",true,"production_class_overrides",false,"Android_clock_is_explicit_test_port",true,
            "detached_synthetic_values",true,"Android_service_lifecycle_executed",false,"phone_operations",0,"model_executed",false,"business_completed",false);
        Files.write(Paths.get(args[1]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject(report).toString());
    }
}
