package org.trillionnium.hepta.local;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.SystemClock;
import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
import org.trillionnium.hepta.background.WindowOwnership;

/** Actual complete cd2 census replay plus explicit detached Service lifecycle ports.
 * The original first failed C did not retain its A/PNG. No such A/PNG is invented.
 * The retained later complete pair is used unchanged for classifier coverage.
 * Returned-window proof construction below is a host-only platform boundary, not
 * an Android read or claim that the old task would have completed successfully. */
public final class XiaomiSavedImageChildActualReplay {
    static final Class<?> H=HeptaAccessibilityService.class;
    static final String TASK="cd2a37b11606403198c8deb7a144f409";
    static final String FAILED="0/0/1/1/0/0/0";
    static final String PREFIX=H.getName()+"$";
    static final List<Map<String,Object>> checks=new ArrayList<Map<String,Object>>();
    static final Object U;
    static int assertions;static boolean candidate;static Path input,out;
    static Map<String,Object> raw,owner,budget;static NativeActionSnapshotCheck.Snapshot original,later;
    static TaskAuthorization authorization;static TaskAuthorization.Gate auth;
    static BackgroundTaskTarget target;static BackgroundSession.Selection selection;
    static {try{Class<?> c=Class.forName("sun.misc.Unsafe");Field f=c.getDeclaredField("theUnsafe");f.setAccessible(true);U=f.get(null);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
    interface Work{void run()throws Exception;}
    interface Change{void apply(Fixture f)throws Exception;}
    static void yes(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void one(String name,Work w)throws Exception{int a=assertions;w.run();Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);r.put("passed",true);r.put("assertions",assertions-a);checks.add(r);}
    static Object empty(Class<?> c)throws Exception{return U.getClass().getMethod("allocateInstance",Class.class).invoke(U,c);}
    static Class<?> type(String name)throws Exception{return Class.forName(PREFIX+name);}
    static Field field(Class<?> c,String name)throws Exception {for(Class<?> k=c;k!=null;k=k.getSuperclass())try{Field f=k.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException missing){}throw new NoSuchFieldException(c.getName()+"."+name);}
    static Object get(Object o,String key)throws Exception{return field(o.getClass(),key).get(o);}
    static void set(Object o,String key,Object value)throws Exception{field(o.getClass(),key).set(o,value);}
    static Object call(Object o,Class<?> c,String name,Class<?>[] types,Object...args)throws Exception{
        Method m=c.getDeclaredMethod(name,types);m.setAccessible(true);
        try{return m.invoke(o,args);}catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw(Exception)t;if(t instanceof Error)throw(Error)t;throw e;}
    }
    static Object make(Class<?> c,Class<?>[] types,Object...args)throws Exception{Constructor<?> k=c.getDeclaredConstructor(types);k.setAccessible(true);return k.newInstance(args);}
    @SuppressWarnings("unchecked")static Map<String,Object> m(Object x){return(Map<String,Object>)x;}
    static String s(Map<String,Object>x,String k){return(String)x.get(k);}
    static long n(Map<String,Object>x,String k){return((Number)x.get(k)).longValue();}
    static Map<String,Object> read(Path path)throws Exception{return m(XiaomiActualHintReplay.plain(new JSONObject(new String(Files.readAllBytes(path),StandardCharsets.UTF_8))));}
    static String sha(byte[] b)throws Exception{StringBuilder x=new StringBuilder();for(byte z:MessageDigest.getInstance("SHA-256").digest(b))x.append(String.format("%02x",z&255));return x.toString();}
    static Object mark(long e,long u,long c,long b)throws Exception{return make(type("ObservationEventWatermark"),new Class<?>[]{long.class,long.class,long.class,long.class},e,u,c,b);}
    static void load(Path settings)throws Exception {
        yes(sha(Files.readAllBytes(input.resolve("result.json"))).equals("d2c1d6db536c124f6a63bdf36f36d045fa80e84e25fa9c523316e44faa93f792"),"exact original failed task");
        yes(sha(Files.readAllBytes(input.resolve("failed-native-census.json"))).equals("f11c19dbdb8225930bd4eef017a04c472a30b7d7148da68ff86b61afdeb0db86"),"exact complete retained diagnostic");
        owner=read(input.resolve("owner.json"));raw=read(input.resolve("failed-native-census.json"));budget=read(input.resolve("native-initial-observation-budget.json"));
        Map<String,Object> oldTarget=m(m(owner.get("task_authorization")).get("execution_target")),auto=m(oldTarget.get("automatic_target_resolution"));
        String instruction=s(owner,"instruction");BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(Files.readAllBytes(settings),StandardCharsets.UTF_8));
        yes(prefs.sha256.equals(auto.get("saved_target_list_sha256")),"actual saved target snapshot");
        TaskAuthorization initial=TaskAuthorization.parse(instruction);BackgroundAutoTargetResolver.Resolution resolution=BackgroundAutoTargetResolver.resolve(instruction,prefs,initial);
        target=BackgroundTaskTarget.resolveAutomaticSelection(instruction,resolution.confirm(resolution.choose(s(auto,"selected_instance")),s(auto,"start_nonce"),s(auto,"actual_runtime_generation_id"),s(auto,"actual_runtime_configuration_sha256")));
        selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);auth=authorization.bind(TASK);
        yes(target.targetSha256.equals(oldTarget.get("target_sha256"))&&authorization.sha256.equals(owner.get("task_authorization_sha256")),"actual owner target and authorization hashes");
        yes(target.nativeGoal.xiaomiVisualNavigationRequested(),"preview is already within exact visual HOME owner eligibility");
        original=XiaomiActualHintReplay.snapshot(m(raw.get("before")),selection.profileTarget.apkSetSha256);
        later=XiaomiActualHintReplay.snapshot(m(raw.get("after")),selection.profileTarget.apkSetSha256);
        yes(NativeAppObservation.selectionSha(selection).equals(original.env.get("selection_sha256")),"actual selection digest");
        yes(original.nodes.size()==77&&later.nodes.size()==77,"all 77 raw nodes each retained");
    }
    static final class Fixture implements AutoCloseable {
        final HeptaAccessibilityService service;
        final Object request,graph,identity,product,readStart;
        final BackgroundSession background;
        final Bitmap pixels=new Bitmap(1224,2992);
        final Class<?> requestType,graphType,identityType,productType,markType,proofType;
        final long started=n(raw,"started_elapsed_ms"),deadline=n(raw,"deadline_elapsed_ms"),settle=n(budget,"absolute_settle_deadline_elapsed_ms"),taskDeadline=n(budget,"original_task_deadline_elapsed_ms");
        final long captured=n(m(raw.get("selected_pair_xiaomi_home_rejection")),"captured_elapsed_ms");
        final long paired=n(m(m(raw.get("after")).get("read")),"read_completed_elapsed_ms");
        final long now=paired+8;
        Fixture(String phase)throws Exception{
            SystemClock.set(started);
            requestType=type("ObservationRequest");graphType=type("Graph");identityType=type("CaptureIdentity");productType=type("ObservationProduct");markType=type("ObservationEventWatermark");proofType=type("InitialHomeChildWindowCheck");
            service=(HeptaAccessibilityService)empty(H);background=(BackgroundSession)empty(BackgroundSession.class);
            set(background,"taskId",TASK);set(background,"generation",raw.get("background_generation"));set(background,"ownerSha256",raw.get("owner_sha256"));set(background,"selection",selection);set(background,"displayId",(int)n(raw,"display_id"));
            request=make(requestType,new Class<?>[]{String.class,File.class,HeptaAccessibilityService.ObservationCallback.class,HeptaAccessibilityService.Cancellation.class,long.class,BackgroundSession.class},
                TASK,out.toFile(),null,(HeptaAccessibilityService.Cancellation)()->false,deadline,background);
            set(request,"requestId",raw.get("request_id"));
            set(request,"gate",ObservationStabilityGate.initialXiaomi(n(budget,"first_initial_start_elapsed_ms"),started,deadline,taskDeadline,n(budget,"original_lease_expiry_elapsed_ms")));
            Object controller=empty(LocalTaskController.class);
            set(request,"initialController",controller);set(request,"initialNativeTask",empty(NativeAppSession.class));set(request,"initialTaskDeadline",taskDeadline);set(request,"taskReadOrdinal",1);
            set(request,"readAuthorization",auth);set(request,"nativeSample",true);set(request,"readWorksStarted",1);set(request,"readWorksFinished",0);set(request,"phase",phase);set(request,"token",7L);
            set(service,"lease",TASK);set(service,"taskBackground",background);set(service,"taskAuthorization",auth);set(service,"ownedController",controller);set(service,"taskObservationAdmissions",1);set(service,"activeObservation",request);field(H,"live").set(null,service);
            ((AtomicBoolean)field(H,"observationIoBusy").get(null)).set(true);
            graph=make(graphType,new Class<?>[]{});
            Map<String,Object> id=m(m(raw.get("before")).get("identity")),rd=m(m(raw.get("before")).get("read"));List<?> bounds=(List<?>)id.get("root_bounds");
            WindowOwnership window=new WindowOwnership(selection.profileTarget,s(id,"background_generation"),(int)n(id,"display_id"),(int)n(id,"window_id"),
                (int)n(id,"profile_task_id"),(int)n(id,"profile_parent_task_id"),s(id,"profile_task_token_id"),"b9be79f1-2b21-4e5f-87f2-9fbeb69690d0",
                (int)n(id,"profile_user_id"),n(id,"profile_user_serial"),(int)n(id,"profile_full_uid"),n(rd,"read_started_elapsed_ms"),n(rd,"read_started_elapsed_ms")+10000);
            Rect rect=new Rect(((Number)bounds.get(0)).intValue(),((Number)bounds.get(1)).intValue(),((Number)bounds.get(2)).intValue(),((Number)bounds.get(3)).intValue());
            set(graph,"bounds",rect);set(graph,"packageName",id.get("package"));set(graph,"displayId",(int)n(id,"display_id"));set(graph,"windowId",(int)n(id,"window_id"));set(graph,"rotation",(int)n(id,"rotation"));
            set(graph,"backgroundGeneration",id.get("background_generation"));set(graph,"backgroundOwnerSha",id.get("owner_sha256"));set(graph,"backgroundBootstrapPackage",id.get("package"));set(graph,"backgroundAllowedPackages",selection.allowedPackages);
            set(graph,"backgroundSelectionRaw","explicit_host_scope_port");set(graph,"profileWindow",window);set(request,"initialProfileOwner",window);set(request,"initialProfileBound",true);
            set(graph,"nativeObservationComplete",true);set(graph,"state",new ObservationState(s(m(raw.get("before")),"app_tree_sha256"),ImeVisibility.HIDDEN));set(graph,"digest",m(raw.get("before")).get("observation_state_sha256"));
            Map<String,Object> root=m(((List<?>)m(raw.get("before")).get("native_nodes")).get(0));
            List<?> windows=(List<?>)m(rd.get("reported_windows")).get("windows");
            yes(windows.size()==1,"actual complete single API window");
            Map<String,Object> observedWindow=m(windows.get(0));List<?> wb=(List<?>)observedWindow.get("bounds");
            yes(n(observedWindow,"window_id")==n(id,"window_id")&&n(observedWindow,"display_id")==n(id,"display_id"),"actual API window identity");
            String label=s(m(((List<?>)read(input.resolve("initial-app-catalogue.json")).get("apps")).get(0)),"label");
            String suffix=" · 工作资料 "+n(id,"profile_user_id");yes(label.endsWith(suffix),"actual installed catalogue work-profile label");
            String reconstructedTitle=label.substring(0,label.length()-suffix.length());
            // The raw title is not a separate diagnostic field. Its reconstruction
            // from the installed label is accepted only if the full original
            // metadata digest (including actual display194) matches below.
            ObservedWindowMetadata meta=ObservedWindowMetadata.observed(new int[]{rect.left,rect.top,rect.right,rect.bottom},s(root,"class"),(int)n(observedWindow,"type"),(int)n(observedWindow,"display_id"),
                new int[]{((Number)wb.get(0)).intValue(),((Number)wb.get(1)).intValue(),((Number)wb.get(2)).intValue(),((Number)wb.get(3)).intValue()},reconstructedTitle);
            set(graph,"windowMetadata",meta);yes(sha(meta.bindFreshness("").getBytes(StandardCharsets.UTF_8)).equals(m(raw.get("before")).get("window_metadata_sha256")),"restored complete window metadata matches actual digest");
            List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();for(Object node:(List<?>)m(raw.get("before")).get("native_nodes"))nodes.add(new NativeActionSnapshotCheck.Node(m(node)));
            set(graph,"nativeActionNodes",nodes);set(graph,"nativeActionWindows",rd.get("reported_windows"));set(graph,"nativeActionWidth",(int)n(id,"width"));set(graph,"nativeActionHeight",(int)n(id,"height"));
            set(graph,"readStartedElapsedMs",n(rd,"read_started_elapsed_ms"));set(graph,"readCompletedElapsedMs",n(rd,"read_completed_elapsed_ms"));
            set(request,"captured",graph);
            Object cap=mark(84,0,46,38);set(request,"events",98L);set(request,"unknownEvents",0L);set(request,"contentEvents",60L);set(request,"boundaryEvents",38L);
            readStart=mark(98,0,60,38);
            identity=make(identityType,new Class<?>[]{graphType,long.class,markType,boolean.class},graph,captured,cap,true);
            product=make(productType,new Class<?>[]{identityType,long.class},identity,captured+1);
            set(product,"bitmap",pixels);set(product,"pairStartedAt",captured+25);
            if("saved_graph".equals(phase)){
                set(product,"id","7b25112ebf654755b683155b999eeb15");set(product,"digest","7b25112ebf654755b683155b999eeb157b25112ebf654755b683155b999eeb15");
                set(product,"path",out.resolve("host-owned-failed-capture-"+UUID.randomUUID()+".png").toFile());
                Object seal=empty(type("ObservationPairSeal"));set(seal,"identity",identity);set(seal,"authorization",auth);set(product,"seal",seal);
                set(product,"pairCompletedWatermark",readStart);set(product,"postEncodingStartWatermark",readStart);
                set(product,"pairCompletedAt",paired);set(product,"encodeStartedAt",paired+1);set(product,"encodeCompletedAt",paired+2);set(product,"persistedAt",paired+3);set(product,"publicationCheckStartedAt",paired+4);
                set(product,"homePair",NativeXiaomiSearchInputObservation.compareHome(original,later));set(product,"homeFirstCensus",m(raw.get("before")));set(product,"homeSecondCensus",m(raw.get("after")));
            }
            SystemClock.set(now);
        }
        boolean ownerGate()throws Exception{return(Boolean)call(service,H,"xiaomiHomeOwner",new Class<?>[]{requestType},request);}
        boolean productGate()throws Exception{return(Boolean)call(null,H,"initialHomeImageChildProduct",new Class<?>[]{requestType,productType,markType},request,product,readStart);}
        Object returnedWindowPort()throws Exception{
            // The actual Android fresh-window read is NOT executed. This private
            // constructor is an explicit boundary port for its successful return.
            set(request,"initialHomeChildRecheckAttempted",true);
            return make(proofType,new Class<?>[]{H,requestType,identityType,markType,long.class,Map.class},service,request,identity,readStart,now,Collections.singletonMap("host_returned_window_boundary",true));
        }
        boolean current(Object proof)throws Exception{return(Boolean)call(proof,proofType,"current",new Class<?>[]{requestType},request);}
        void note(Object proof,ObservationDiagnostics.Event event,boolean typed)throws Exception{
            call(request,requestType,"note",new Class<?>[]{ObservationDiagnostics.Event.class,boolean.class,type("PostEffectChildWindowCheck"),boolean.class,proofType},event,typed,null,false,proof);
        }
        void sameBudget()throws Exception{
            yes(((Long)get(request,"deadline"))==deadline&&((Long)get(request,"initialTaskDeadline"))==taskDeadline,"original request/task deadlines not changed");
            yes(((ObservationStabilityGate)get(request,"gate")).settleDeadlineElapsed()==settle,"original absolute settle limit not renewed");
        }
        void closeProduct()throws Exception{call(product,productType,"close",new Class<?>[]{});}
        public void close()throws Exception{field(H,"live").set(null,null);((AtomicBoolean)field(H,"observationIoBusy").get(null)).set(false);}
    }
    static void proofRefusal(String name,Change change)throws Exception{
        one(name,()->{try(Fixture f=new Fixture("saved_graph")){Object p=f.returnedWindowPort();change.apply(f);
            long originalRequestLimit=(Long)get(f.request,"deadline"),originalTaskLimit=(Long)get(f.request,"initialTaskDeadline");
            long originalSettleLimit=((ObservationStabilityGate)get(f.request,"gate")).settleDeadlineElapsed();
            yes(!f.current(p),"changed original boundary must reject");f.note(p,ObservationDiagnostics.Event.SAVED_GRAPH_STALE,true);
            yes((Boolean)get(f.request,"initialHomeIdentityRejected"),"refusal remains permanently latched");
            yes(((Long)get(f.request,"deadline"))==originalRequestLimit&&((Long)get(f.request,"initialTaskDeadline"))==originalTaskLimit
                &&((ObservationStabilityGate)get(f.request,"gate")).settleDeadlineElapsed()==originalSettleLimit,"refusal never renews any original limit");
        }});
    }
    static void productRefusal(String name,Change change)throws Exception{
        one(name,()->{try(Fixture f=new Fixture("saved_graph")){change.apply(f);yes(!f.productGate(),"not the actual original sealed/persisted C");}});
    }
    public static void main(String[] args)throws Exception {
        candidate="candidate".equals(args[0]);input=Paths.get(args[1]);Path settings=Paths.get(args[2]);out=Paths.get(args[3]).getParent();load(settings);
        one("actual_later_complete_pair_is_already_classified_by_formal160",()->{
            Map<String,Object> p=NativeXiaomiSearchInputObservation.compareHome(original,later);
            yes(((List<?>)p.get("changed_paths")).size()==8&&Boolean.TRUE.equals(p.get("full_census_compared")),"all eight carousel changes, complete original pair");
            yes(Boolean.FALSE.equals(p.get("grants_action_authority"))&&Boolean.FALSE.equals(p.get("business_completion_verified")),"historical comparison grants no effect or business success");
            yes(NativeActionSnapshotCheck.historicalHomeImageLeafRead(original,FAILED)&&NativeActionSnapshotCheck.historicalHomeImageLeafRead(later,FAILED),"actual recorded later image family contains the failed path");
            yes(!NativeActionSnapshotCheck.historicalHomeImageLeafRead(original,"0/0/4")&&!NativeActionSnapshotCheck.historicalHomeImageLeafRead(original,"0/0/1/1/0/0"),"search icon and image card are not eligible image leaves");
            yes(!NativeActionSnapshotCheck.historicalHomeImageLeafRead(original,"0/0/1/1/0/9/0")&&!NativeActionSnapshotCheck.historicalHomeImageLeafRead(original,"0"),"unknown leaf/root cannot qualify");
        });
        one("original_untyped_saved_failure_reproduces_permanent_home_refusal",()->{try(Fixture f=new Fixture("saved_graph")){
            yes(f.ownerGate(),"actual admitted preview owner");f.note(null,ObservationDiagnostics.Event.SAVED_GRAPH_STALE,true);
            yes((Boolean)get(f.request,"initialIdentityRejected")&&(Boolean)get(f.request,"initialHomeIdentityRejected")&&!f.ownerGate(),"original terminal HOME rejection reproduced without resetting its state");f.sameBudget();
        }});
        one("returned_same_window_C_port_keeps_only_original_normal_sampling_eligible",()->{try(Fixture f=new Fixture("saved_graph")){
            yes(f.ownerGate(),"same exact original owner remains mandatory");if(candidate)yes(f.productGate(),"actual shaped complete A/B plus persisted PNG must precede C");
            Object p=f.returnedWindowPort();yes(f.current(p)==candidate,"baseline rejects C phase; candidate admits only same current private C boundary");
            f.note(p,ObservationDiagnostics.Event.SAVED_GRAPH_STALE,true);yes((Boolean)get(f.request,"initialIdentityRejected"),"initial successor recovery remains rejected");
            yes(((Boolean)get(f.request,"initialHomeIdentityRejected"))!=candidate&&f.ownerGate()==candidate,"only normal same-request HOME sampling survives one admitted discard");
            yes(get(f.request,"initialRetrySubmission")==null&&get(f.product,"published").equals(false),"no successor request or published failed PNG synthesized");f.sameBudget();
        }});
        one("existing_B_returned_window_behavior_is_unchanged",()->{try(Fixture f=new Fixture("screenshot_graph")){
            if(candidate)yes(f.productGate(),"unpublished B has no saved artifacts");
            Object p=f.returnedWindowPort();yes(f.current(p),"old B identity boundary remains current");
            f.note(p,ObservationDiagnostics.Event.SCREENSHOT_GRAPH_STALE,true);
            yes((Boolean)get(f.request,"initialIdentityRejected")&&!(Boolean)get(f.request,"initialHomeIdentityRejected"),"old B discard keeps only HOME sampling");f.sameBudget();
        }});
        one("failed_unpublished_product_is_retired_not_reused",()->{try(Fixture f=new Fixture("saved_graph")){
            File path=(File)get(f.product,"path");Files.write(path.toPath(),new byte[]{1,2,3},StandardOpenOption.CREATE_NEW);
            f.closeProduct();yes(!path.exists()&&f.pixels.isRecycled()&&f.pixels.recycleCalls==1,"actual product.close deletes host-owned failed artifact and recycles its bitmap");
            yes(!((Boolean)get(f.product,"published")),"resource retirement does not publish");
        }});
        if(candidate){
            one("second_child_failure_cannot_reuse_first_window_result",()->{try(Fixture f=new Fixture("saved_graph")){
                Object p=f.returnedWindowPort();f.note(p,ObservationDiagnostics.Event.SAVED_GRAPH_STALE,true);
                yes(!f.current(p),"first failed C permanently retires this initial proof's recovery eligibility");
                f.note(p,ObservationDiagnostics.Event.SAVED_GRAPH_STALE,true);
                yes((Boolean)get(f.request,"initialHomeIdentityRejected")&&!f.ownerGate(),"second failure remains permanent rejection");f.sameBudget();
            }});
            one("B_proof_cannot_be_relabelled_C",()->{try(Fixture f=new Fixture("screenshot_graph")){
                Object p=f.returnedWindowPort();set(f.request,"phase","saved_graph");yes(!f.current(p),"captured phase is identity");
                f.note(p,ObservationDiagnostics.Event.SAVED_GRAPH_STALE,true);yes((Boolean)get(f.request,"initialHomeIdentityRejected"),"cross-phase proof cannot prevent refusal");
            }});
            one("proof_event_type_must_match_actual_phase",()->{try(Fixture f=new Fixture("saved_graph")){
                Object p=f.returnedWindowPort();f.note(p,ObservationDiagnostics.Event.SCREENSHOT_GRAPH_STALE,true);
                yes((Boolean)get(f.request,"initialHomeIdentityRejected"),"C proof not accepted as B event");
            }});
            one("untyped_failure_cannot_borrow_window_proof",()->{try(Fixture f=new Fixture("saved_graph")){
                Object p=f.returnedWindowPort();f.note(p,ObservationDiagnostics.Event.SAVED_GRAPH_STALE,false);
                yes((Boolean)get(f.request,"initialHomeIdentityRejected"),"typed actual child failure mandatory");
            }});
            productRefusal("no_original_AB_seal",f->set(f.product,"seal",null));
            productRefusal("seal_from_another_capture",f->set(get(f.product,"seal"),"identity",empty(f.identityType)));
            productRefusal("seal_from_another_authorization",f->set(get(f.product,"seal"),"authorization",authorization.bind(TASK)));
            productRefusal("no_actual_persisted_png_path",f->set(f.product,"path",null));
            productRefusal("no_actual_png_digest",f->set(f.product,"digest",null));
            productRefusal("png_persistence_before_encode_return",f->set(f.product,"persistedAt",f.paired));
            productRefusal("encoding_before_complete_AB",f->set(f.product,"encodeStartedAt",f.paired-1));
            productRefusal("C_read_not_after_persistence",f->set(f.product,"publicationCheckStartedAt",f.paired));
            productRefusal("already_published_product",f->set(f.product,"published",true));
            productRefusal("different_C_read_watermark_object",f->set(f.product,"postEncodingStartWatermark",mark(98,0,60,38)));
            productRefusal("C_already_completed",f->set(f.product,"postEncodingCompletedWatermark",f.readStart));
            productRefusal("already_classified_C_cannot_be_reused",f->set(f.product,"postEncodingHomePair",Collections.emptyMap()));
            productRefusal("C_publication_census_already_exists",f->set(f.product,"homePublicationCensus",Collections.emptyMap()));
            productRefusal("foreign_form_comparison_not_HOME",f->set(f.product,"formPair",Collections.emptyMap()));
            productRefusal("missing_complete_original_A",f->set(f.product,"homeFirstCensus",null));
            productRefusal("missing_complete_original_B",f->set(f.product,"homeSecondCensus",null));
            productRefusal("wrong_historical_pair_schema",f->set(f.product,"homePair",Collections.singletonMap("schema","unrelated")));
            productRefusal("unknown_read_phase",f->set(f.request,"phase","sample_graph"));
            one("sealed_byte_equal_AB_is_also_real_original_evidence",()->{try(Fixture f=new Fixture("saved_graph")){
                set(f.product,"homePair",null);set(f.product,"homeFirstCensus",null);set(f.product,"homeSecondCensus",null);set(f.product,"nativeGraphRechecked",true);
                yes(f.productGate(),"actual sealed equal-native A/B can discard C without fabricating HOME history");
                set(f.product,"nativeGraphRechecked",false);yes(!f.productGate(),"no actual complete pair means refusal");
            }});
            proofRefusal("original_request_deadline",f->SystemClock.set(f.deadline));
            proofRefusal("original_settle_deadline",f->SystemClock.set(f.settle));
            proofRefusal("original_task_deadline",f->set(f.request,"initialTaskDeadline",f.now));
            proofRefusal("clock_regression",f->SystemClock.set(f.now-1));
            proofRefusal("cancelled_request",f->set(f.request,"cancel",(HeptaAccessibilityService.Cancellation)()->true));
            proofRefusal("request_already_finished",f->set(f.request,"finished",true));
            proofRefusal("other_active_request",f->set(f.service,"activeObservation",empty(f.requestType)));
            proofRefusal("other_original_controller",f->set(f.service,"ownedController",empty(LocalTaskController.class)));
            proofRefusal("foreign_read_authorization",f->set(f.request,"readAuthorization",authorization.bind(TASK)));
            proofRefusal("different_capture_token",f->set(f.request,"token",8L));
            proofRefusal("unknown_event_after_recheck",f->{set(f.request,"unknownEvents",1L);set(f.request,"events",99L);});
            proofRefusal("boundary_event_after_recheck",f->{set(f.request,"boundaryEvents",39L);set(f.request,"events",99L);});
            proofRefusal("content_event_after_recheck",f->{set(f.request,"contentEvents",61L);set(f.request,"events",99L);});
            proofRefusal("physical_display_cannot_be_admitted",f->set(f.request,"displayId",0));
            proofRefusal("replaced_background_session",f->set(f.service,"taskBackground",empty(BackgroundSession.class)));
            proofRefusal("window_id_changed",f->set(f.graph,"windowId",884));
            proofRefusal("root_geometry_changed",f->set(f.graph,"bounds",new Rect(0,0,1223,2992)));
            proofRefusal("complete_graph_lost",f->set(f.graph,"nativeObservationComplete",false));
            proofRefusal("profile_UID_changed",f->{Object old=get(f.graph,"profileWindow"),changed=empty(old.getClass());for(Field v:old.getClass().getDeclaredFields())if(!Modifier.isStatic(v.getModifiers())){v.setAccessible(true);v.set(changed,v.get(old));}set(changed,"fullUid",1010486);set(f.graph,"profileWindow",changed);});
            proofRefusal("worker_already_drained",f->set(f.request,"readWorksFinished",1));
            proofRefusal("earlier_home_refusal",f->set(f.request,"initialHomeIdentityRejected",true));
            proofRefusal("earlier_initial_identity_refusal",f->set(f.request,"initialIdentityRejected",true));
            proofRefusal("shared_once_attempt_not_consumed",f->set(f.request,"initialHomeChildRecheckAttempted",false));
            proofRefusal("new_screenshot_pending",f->set(f.service,"capturePending",true));
        }
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("schema","hepta.xiaomi161-saved-image-child-host.v1");result.put("passed",true);result.put("mode",args[0]);result.put("cases",checks.size());result.put("assertions",assertions);result.put("checks",checks);
        result.put("actual_complete_raw_nodes",Arrays.asList(77,77));result.put("first_failed_C_original_A_and_PNG_available",false);
        result.put("original_retained_later_pair_modified",false);result.put("returned_window_constructor_is_explicit_host_port",true);
        result.put("fresh_android_window_read_executed",false);result.put("request_queue_or_Binder_executed",false);result.put("phone_operations",0);
        result.put("observation_published",false);result.put("model_inference",false);result.put("business_completion_claimed",false);
        Files.write(Paths.get(args[3]),(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject(result).toString());
    }
}
