package org.trillionnium.hepta.local;
import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import static org.trillionnium.hepta.local.CtripForwardBaselineHostTest.*;
import org.trillionnium.hepta.background.WindowOwnership;

/** Real complete 9f7c census values exercise the unchanged classifier.
 * The private publication contract uses an explicitly authored detached Service
 * fixture and the declared clock port. No Android root/window IO, callback queue,
 * screenshot, live publication, model or effect is executed. */
public final class CtripFormPublicationActualHostTest {
    static final Class<?> SERVICE=HeptaAccessibilityService.class, REQUEST=type("ObservationRequest"),
            PRODUCT=type("ObservationProduct"), IDENTITY=type("CaptureIdentity"), MARK=type("ObservationEventWatermark"),
            WINDOW=type("FrozenObservationWindow"), GRAPH=type("Graph");
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static Map<String,Object> real,proof;static Path originalDir;
    interface Test {void run()throws Exception;}
    interface Edit {void run(Contract f)throws Exception;}
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void test(String name,Test body){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);cases.add(r);int a=assertions;
        try{body.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false);r.put("error",e.toString());e.printStackTrace();}
        r.put("assertions",assertions-a);}
    static Object value(Object v)throws Exception{
        if(v==JSONObject.NULL)return null;
        if(v instanceof JSONObject){Map<String,Object> o=new TreeMap<String,Object>();JSONObject j=(JSONObject)v;
            for(String k:j.keySet())o.put(k,value(j.get(k)));return o;}
        if(v instanceof JSONArray){List<Object> o=new ArrayList<Object>();JSONArray a=(JSONArray)v;
            for(int i=0;i<a.length();i++)o.add(value(a.get(i)));return o;}return v;}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object v){return (Map<String,Object>)v;}
    static Map<String,Object> read(String n)throws Exception{return map(value(new JSONObject(new String(Files.readAllBytes(originalDir.resolve(n)),StandardCharsets.UTF_8))));}
    static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> rows(Object v){return (List<Map<String,Object>>)v;}
    static NativeActionSnapshotCheck.Snapshot snapshot(Map<String,Object> census)throws Exception{
        Map<String,Object> e=new TreeMap<String,Object>(map(census.get("identity"))),r=map(census.get("read"));
        Map<String,Object> binding=read("native-app-binding.json");
        e.put("origin_observation_id","7dcd8d4cfbf442c390ecd64369beaf74");
        e.put("installed_set_sha256",map(binding.get("installed_app")).get("apk_set_sha256"));
        List<Map<String,Object>> raw=rows(census.get("native_nodes"));e.put("root_bounds",raw.get(0).get("bounds"));
        e.put("window_metadata_sha256",census.get("window_metadata_sha256"));
        e.put("reported_windows_sha256",NativeAppEvidence.fingerprint(r.get("reported_windows")));
        e.put("reported_windows_complete",r.get("reported_windows_complete"));e.put("ime_visibility",r.get("ime_visibility"));
        // This host adapter uses the recorded actual read completion. The original
        // private Snapshot capturedAt was not archived; no original Snapshot SHA is claimed.
        e.put("captured_elapsed_ms",r.get("read_completed_elapsed_ms"));
        e.put("full_native_complete",r.get("native_observation_complete"));e.put("visited",r.get("visited_nodes"));
        e.put("pending",r.get("pending_nodes_at_stop"));e.put("node_omissions",r.get("nodes_omitted_by_node_limit"));
        e.put("text_omissions",r.get("nodes_omitted_by_text_limit"));e.put("child_omissions",r.get("child_slots_omitted_by_traversal_limit"));
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(Map<String,Object> row:raw)nodes.add(new NativeActionSnapshotCheck.Node(row));
        return new NativeActionSnapshotCheck.Snapshot(e,nodes);
    }
    static Object mark(long events,long unknown,long content,long boundary)throws Exception{
        return create(MARK,new Class<?>[]{long.class,long.class,long.class,long.class},events,unknown,content,boundary);}
    static final class Contract {
        final CtripForwardBaselineHostTest.Fixture base;
        final Object product,identity,history,census,afterWindow;final PhoneObservation old;
        final Map<String,Object> scope=Collections.<String,Object>singletonMap("host_authored_opaque_scope",true);
        Contract()throws Exception{
            base=new CtripForwardBaselineHostTest.Fixture();
            put(base.request,"postEffectController",null);put(base.request,"postEffectNativeTask",null);
            put(base.request,"postEffectPermit",null);put(base.request,"nativeAxMode",null);
            put(base.request,"taskReadOrdinal",2);put(base.service,"taskObservationAdmissions",2);
            put(base.request,"ordinaryReadController",base.controller);
            old=(PhoneObservation)empty(PhoneObservation.class);put(old,"id",id("authored-ordinary-before"));
            put(base.service,"current",old);put(base.service,"currentGraph",base.graph);
            put(base.request,"readBefore",old);
            put(base.request,"readIdentity",create(type("NativeReadIdentity"),new Class<?>[]{GRAPH},base.graph));
            put(base.request,"captured",base.graph);put(base.request,"token",23L);
            identity=create(IDENTITY,new Class<?>[]{GRAPH,long.class,MARK,boolean.class},base.graph,1050L,mark(10,0,10,0),true);
            product=create(PRODUCT,new Class<?>[]{IDENTITY,long.class},identity,1060L);
            Object seal=empty(type("ObservationPairSeal"));put(seal,"identity",identity);put(seal,"authorization",base.auth);
            put(seal,"events",11L);put(seal,"unknownEvents",0L);put(seal,"sealedAt",1070L);put(product,"seal",seal);
            census=mark(12,0,12,0);afterWindow=mark(13,0,13,0);
            put(product,"pairCompletedWatermark",mark(11,0,11,0));put(product,"postEncodingStartWatermark",mark(11,0,11,0));
            put(product,"postEncodingCompletedWatermark",census);put(product,"persistedAt",1080L);
            put(product,"postEncodingFormPair",proof);put(product,"ordinaryFormReadScope",scope);
            put(product,"ordinaryFormFirstCensus",map(real.get("before")));put(product,"ordinaryFormPublicationCensus",map(real.get("after")));
            put(product,"path",new File("unopened-authored-capture.png"));put(product,"digest",sha("authored-capture"));
            put(product,"formHistoryPath",new File(id("authored-capture")+"-form-history.json"));put(product,"formHistoryDigest",sha("authored-history"));
            put(product,"formHistoryBytes",4000);put(product,"frozenWindowRechecked",true);put(product,"checkedEvents",12L);
            put(product,"publicationCheckStartedAt",1090L);put(product,"publicationCheckCompletedAt",1130L);
            put(base.request,"events",13L);put(base.request,"contentEvents",13L);
            Object window=get(identity,"frozenWindow");
            history=create(type("CtripFormPublicationHistory"),new Class<?>[]{SERVICE,REQUEST,PRODUCT,WINDOW,MARK,long.class,long.class},
                    base.service,base.request,product,window,afterWindow,1110L,1120L);
            put(product,"formPublicationHistory",history);android.os.SystemClock.setHostElapsedRealtime(1140);
            ((java.util.concurrent.atomic.AtomicBoolean)get(SERVICE,"observationIoBusy")).set(false);
        }
        Object now()throws Exception{return call(base.request,"eventWatermark",new Class<?>[]{});}
        boolean accepted()throws Exception{return (Boolean)call(base.service,SERVICE,"historicalFormPublication",
                new Class<?>[]{REQUEST,PRODUCT,MARK},base.request,product,now());}
        void events(long e,long u,long c,long b)throws Exception{put(base.request,"events",e);put(base.request,"unknownEvents",u);
            put(base.request,"contentEvents",c);put(base.request,"boundaryEvents",b);}
        void unchanged()throws Exception{
            check(number(product,"checkedEvents")==12,"C coverage watermark never advanced");
            check(get(product,"postEncodingCompletedWatermark")==census,"C endpoint retains exact object");
            check(get(base.service,"current")==old,"no observation published by contract test");
            check(get(base.request,"captured")==base.graph,"no source graph replaced");
            check(number(base.request,"started")==1000&&number(base.request,"deadline")==21000,"original deadline unchanged");
        }
    }
    static void reject(String name,Edit edit){test(name,()->{Contract f=new Contract();edit.run(f);boolean accepted=false;
        try{accepted=f.accepted();}catch(IllegalArgumentException failClosed){}catch(RuntimeException failClosed){if(!failClosed.getClass().getName().endsWith("$ProfileOwnershipViolation"))throw failClosed;}check(!accepted,"counterfactual must reject");});}
    static void actual()throws Exception{
        real=read("failed-native-census.json");
        test("actual_283_node_pair_unchanged_classifier_accepts_all_29_changes",()->{
            NativeActionSnapshotCheck.Snapshot a=snapshot(map(real.get("before"))),b=snapshot(map(real.get("after")));
            check(a.nodes.size()==283&&b.nodes.size()==283,"complete original nodes");
            proof=NativeCtripFormObservation.compare(a,b);
            check(((List<?>)proof.get("changed_paths")).size()==29,"all 29 real changed paths accounted");
            check(Boolean.TRUE.equals(proof.get("full_census_compared")),"full census checked");
            check(Boolean.FALSE.equals(proof.get("grants_action_authority")),"comparison grants no action");
            check(a.node("0/0/2/5").v.equals(b.node("0/0/2/5").v),"actual n33 date entirely unchanged");
        });
        test("actual_phone_rejection_is_preserved_and_no_date_input_dispatched",()->{
            Map<String,Object> result=read("result.json"),action=read("step-02-action.json");
            check("failed".equals(result.get("status")),"original failed status");
            check(Boolean.FALSE.equals(action.get("accepted"))&&Boolean.FALSE.equals(action.get("dispatched"))&&Boolean.TRUE.equals(action.get("stale")),"original stale action unchanged");
            check("12月10日明天".equals(map(action.get("action")).get("node_label")),"actual date label");
            Map<String,Object> diagnostics=map(result.get("observation_diagnostics"));
            List<Map<String,Object>> rec=rows(diagnostics.get("records"));Map<String,Object> last=rec.get(rec.size()-1);
            check("CLASSIFIER_ACCEPTED".equals(map(map(last.get("ctrip_native_read")).get("last_helper")).get("reason")),"actual pure classifier passed before failure");
            check("failed".equals(last.get("terminal"))&&n(last,"elapsed_ms")==16434,"original failed bounded read");
        });
        test("actual_pair_changed_date_is_rejected",()->{
            NativeActionSnapshotCheck.Snapshot a=snapshot(map(real.get("before"))),b=snapshot(map(real.get("after")));
            List<NativeActionSnapshotCheck.Node> changed=new ArrayList<NativeActionSnapshotCheck.Node>();
            for(NativeActionSnapshotCheck.Node row:b.nodes.values()){
                if("0/0/2/5".equals(row.path)){Map<String,Object> v=new TreeMap<String,Object>(row.v);v.put("text","12月11日后天");v.put("label","12月11日后天");changed.add(new NativeActionSnapshotCheck.Node(v));}
                else changed.add(row);
            }
            boolean rejected=false;try{NativeCtripFormObservation.compare(a,new NativeActionSnapshotCheck.Snapshot(b.env,changed));}
            catch(IllegalArgumentException expected){rejected=true;}check(rejected,"date facts are never admitted as dynamic recommendation");
        });
    }
    static void candidate()throws Exception{
        test("private_contract_retains_late_content_as_history_without_advancing_C",()->{Contract f=new Contract();check(f.accepted(),"same exact private provenance and typed content");f.unchanged();
            f.events(15,0,15,0);check(f.accepted(),"additional same-window content remains later historical evidence");f.unchanged();});
        reject("unknown_event_after_C",f->f.events(14,1,13,0));
        reject("window_boundary_after_C",f->f.events(14,0,13,1));
        reject("unclassified_event_after_C",f->f.events(14,0,13,0));
        reject("event_clock_regression",f->f.events(12,0,12,0));
        reject("controller_replaced",f->put(f.base.service,"ownedController",empty(LocalTaskController.class)));
        reject("request_controller_replaced",f->put(f.base.request,"ordinaryReadController",empty(LocalTaskController.class)));
        reject("request_no_longer_active",f->put(f.base.service,"activeObservation",null));
        reject("Service_instance_replaced",f->put(SERVICE,"live",empty(SERVICE)));
        reject("before_observation_replaced",f->put(f.base.service,"current",empty(PhoneObservation.class)));
        reject("capture_token_replaced",f->put(f.base.request,"token",24L));
        reject("task_admission_replaced",f->put(f.base.service,"taskObservationAdmissions",3));
        reject("authorization_revoked",f->put(f.base.request,"readAuthorization",null));
        reject("cancelled_request",f->f.base.cancelled.set(true));
        reject("read_identity_refused",f->put(f.base.request,"readRecoveryRejected",true));
        reject("same_value_census_endpoint_substituted",f->put(f.product,"postEncodingCompletedWatermark",mark(12,0,12,0)));
        reject("same_value_comparison_substituted",f->put(f.product,"postEncodingFormPair",new TreeMap<String,Object>(proof)));
        reject("original_census_reference_substituted",f->put(f.product,"ordinaryFormFirstCensus",new TreeMap<String,Object>(map(real.get("before")))));
        reject("current_window_census_changed",f->{
            Object w=get(f.identity,"frozenWindow");
            Object changed=create(WINDOW,new Class<?>[]{String.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class,String.class,Map.class,WindowOwnership.class},
                get(w,"packageName"),703,7,0,0,0,600,1000,600,1000,get(w,"metadata"),get(w,"windows"),get(w,"profileWindow"));
            put(f.history,"window",changed);
        });
        reject("profile_task_token_changed",f->{
            Object w=get(f.identity,"frozenWindow");
            WindowOwnership changedOwner=new WindowOwnership(f.base.profile,GEN,7,702,7021,7020,
                "42345678-1234-4234-8234-123456789abc",PROOF,10,10L,f.base.profile.fullUid,800,9800);
            Object changed=create(WINDOW,new Class<?>[]{String.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class,String.class,Map.class,WindowOwnership.class},
                get(w,"packageName"),702,7,0,0,0,600,1000,600,1000,get(w,"metadata"),get(w,"windows"),changedOwner);
            put(f.history,"window",changed);
        });
        reject("original_deadline_reached",f->android.os.SystemClock.setHostElapsedRealtime(21000));
        reject("clock_before_window_read_completed",f->android.os.SystemClock.setHostElapsedRealtime(1119));
        reject("history_not_persisted",f->put(f.product,"formHistoryPath",null));
        test("capture_metadata_does_not_claim_late_content_covered_or_effect_authority",()->{
            Contract f=new Contract();check(f.accepted(),"private gate before capture metadata");
            put(f.product,"formPublishedWatermark",f.now());
            Map<String,Object> e=map(call(f.product,"captureEvidence",new Class<?>[]{long.class},1140L));
            check(n(e,"form_complete_census_event_watermark")==12&&n(e,"form_publication_observed_event_watermark")==13,"both real endpoint meanings kept separate");
            check(Boolean.TRUE.equals(e.get("form_pair_events_after_census_completion_admitted")),"late history is explicitly disclosed");
            for(String k:Arrays.asList("form_later_content_relabelled_as_census_coverage","form_later_content_grants_dispatch","published_pair_is_current_tree_claimed","grants_action_authority","business_completion_verified","publication_refreshes_capture_age"))
                check(Boolean.FALSE.equals(e.get(k)),k+" remains false");
            f.unchanged();
        });
    }
    public static void main(String[] args)throws Exception{
        originalDir=Paths.get(args[1]);Field u=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");u.setAccessible(true);
        CtripForwardBaselineHostTest.unsafe=u.get(null);
        actual();if("candidate".equals(args[0]))candidate();
        boolean passed=true;for(Map<String,Object> r:cases)passed&=Boolean.TRUE.equals(r.get("passed"));
        JSONObject out=new JSONObject();out.put("passed",passed);out.put("cases",cases.size());out.put("assertions",assertions);out.put("case_details",cases);
        out.put("actual_census_nodes_per_side",283);out.put("actual_original_snapshot_sha_claimed",false);
        out.put("actual_Android_window_IO_executed",false);out.put("actual_Service_callback_queue_executed",false);
        out.put("private_gate_owner_fixture","host-authored detached Service and original clock port");
        out.put("phone_operations",0);out.put("business_success",false);
        Files.write(Paths.get(args[2]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        if(!passed)throw new AssertionError("host cases failed");
    }
}
