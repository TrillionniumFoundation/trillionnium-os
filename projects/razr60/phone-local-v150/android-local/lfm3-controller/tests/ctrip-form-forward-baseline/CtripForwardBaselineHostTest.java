package org.trillionnium.hepta.local;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityEvent;
import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.*;
import java.lang.management.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Complete production methods, with a detached synthetic Service and complete
 * hand-written FORM values. Unsafe only creates data carriers and the detached
 * Android Service; no production method/class is replaced. The Session and its
 * closed permit producer run their real checks over an explicitly synthetic
 * prior durable OPEN outcome. There is no Android lifecycle, traversal,
 * scheduling, native inference, effect dispatch or phone success in this test. */
public final class CtripForwardBaselineHostTest {
    static final String PKG=NativeCtripFlightPage.PACKAGE;
    static final String OWNER="在携程查询2026-12-06北京到上海的单程机票，1位成人。";
    static final String GEN="12345678-1234-4234-8234-123456789abc";
    static final String TOKEN="22345678-1234-4234-8234-123456789abc";
    static final String PROOF="32345678-1234-4234-8234-123456789abc";
    static final Class<?> S=HeptaAccessibilityService.class,R=type("ObservationRequest"),G=type("Graph"),F=type("CtripFormSample"),M=type("ObservationEventWatermark");
    static Object unsafe;static boolean candidate;static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work {void run()throws Exception;}
    interface Change {void apply(Fixture fixture)throws Exception;}
    static Class<?> type(String n){try{return Class.forName(S.getName()+"$"+n);}catch(Exception e){throw new AssertionError(e);}}
    static Field field(Class<?> c,String name)throws Exception{for(Class<?> p=c;p!=null;p=p.getSuperclass())try{Field f=p.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(c.getName()+"."+name);}
    static Object empty(Class<?> c)throws Exception{return unsafe.getClass().getMethod("allocateInstance",Class.class).invoke(unsafe,c);}
    static void put(Object o,String name,Object value)throws Exception{field(o instanceof Class?(Class<?>)o:o.getClass(),name).set(o instanceof Class?null:o,value);}
    static Object get(Object o,String name)throws Exception{return field(o instanceof Class?(Class<?>)o:o.getClass(),name).get(o instanceof Class?null:o);}
    static long number(Object o,String name)throws Exception{return ((Number)get(o,name)).longValue();}
    static Object call(Object owner,Class<?> type,String name,Class<?>[] types,Object... args)throws Exception{
        Method m=type.getDeclaredMethod(name,types);m.setAccessible(true);
        try{return m.invoke(owner,args);}catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;if(t instanceof Error)throw (Error)t;throw e;}
    }
    static Object call(Object owner,String name,Class<?>[] types,Object... args)throws Exception{return call(owner,owner.getClass(),name,types,args);}
    static Object create(Class<?> c,Class<?>[] types,Object... args)throws Exception{Constructor<?> k=c.getDeclaredConstructor(types);k.setAccessible(true);return k.newInstance(args);}
    static String sha(String v){return NativeAppEvidence.hash(v);}
    static String id(String v){return sha(v).substring(0,32);}
    static void ok(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static void one(String name,Work work){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);cases.add(row);int before=assertions;try{work.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false);row.put("error",e.toString());e.printStackTrace();}row.put("assertions",assertions-before);}
    static Rect rect()throws Exception{Rect r=(Rect)empty(Rect.class);r.left=0;r.top=0;r.right=600;r.bottom=1000;return r;}
    static NativeActionSnapshotCheck.Node node(String path,String parent,String cls,String view,String text,String desc,int children,boolean click,boolean selected){
        Map<String,Object> n=new TreeMap<String,Object>();n.put("path",path);n.put("parent_class",parent);n.put("package",PKG);n.put("window_id",702);n.put("class",cls);
        n.put("view_id",view.isEmpty()?"":PKG+":id/"+view);n.put("text",text);n.put("description",desc);n.put("label",text.isEmpty()?desc:text);
        n.put("ref_signature_sha256",sha("synthetic-ref:"+path));n.put("bounds",Arrays.asList(0,0,600,1000));n.put("children",children);
        for(String k:Arrays.asList("visible","enabled"))n.put(k,true);
        for(String k:Arrays.asList("editable","scrollable","focused","password","checkable","checked"))n.put(k,false);
        n.put("clickable",click);n.put("action_click",click);n.put("selected",selected);n.put("scroll_actions","");n.put("ime_enter","");n.put("input_sha256",null);
        return new NativeActionSnapshotCheck.Node(n);
    }
    static List<NativeActionSnapshotCheck.Node> form(){
        List<NativeActionSnapshotCheck.Node> a=new ArrayList<NativeActionSnapshotCheck.Node>();String frame="android.widget.FrameLayout",linear="android.widget.LinearLayout",text="android.widget.TextView";
        a.add(node("0","",frame,"","","",1,false,false));a.add(node("0/0",frame,frame,"","","",1,false,false));
        a.add(node("0/0/0",frame,linear,"","","",2,false,false));
        a.add(node("0/0/0/0",linear,linear,"","","",3,false,false));
        String[] trips={"单程","往返","多程"};for(int i=0;i<3;i++)a.add(node("0/0/0/0/"+i,linear,linear,"","",trips[i],0,true,i==0));
        a.add(node("0/0/0/1",linear,linear,"","","",8,false,false));
        String[] ids={"tv_depart_city","tv_arrival_city","tv_depart_date","tv_adult_count","tv_child_count","tv_baby_count","bt_submit_inquire"};
        String[] values={"北京","上海","12月6日明天","1成人","0儿童","0婴儿","查 询"};
        for(int i=0;i<ids.length;i++)a.add(node("0/0/0/1/"+i,linear,text,ids[i],values[i],"",0,i==2||i==6,false));
        a.add(node("0/0/0/1/7",linear,linear,"","","经济舱",0,true,true));return a;
    }
    static final class Fixture {
        final String task=id("synthetic-forward-task");
        final ProfileTarget profile;final BackgroundTaskTarget target;final BackgroundSession.Selection selection;
        final TaskAuthorization.Gate auth;final NativeAppSession session;final BackgroundSession background;
        final WindowOwnership window;final HeptaAccessibilityService service;final Object request,graph,attempt,guard;
        final NativeAppSession.PostEffectReadPermit permit;final Object controller,mode;
        final AtomicBoolean cancelled=new AtomicBoolean();
        Fixture()throws Exception{
            android.os.SystemClock.setHostElapsedRealtime(1000);
            profile=new ProfileTarget(new ProfileIdentity(10,10L,0,ProfileIdentity.MANAGED),1010367,PKG,PKG+"/SyntheticActivity",
                    NativeCtripFlightPage.VERSION_CODE,Collections.singletonMap("base",NativeCtripFlightPage.BASE_APK_SHA256),Collections.singleton(sha("synthetic-signer")));
            target=BackgroundTaskTarget.resolveExplicitSelection(OWNER,PKG,Collections.singleton(PKG),profile);
            selection=new BackgroundSession.Selection(target,true,false);
            auth=TaskAuthorization.parse(OWNER).forExecutionSelection(selection).bind(task);
            session=new NativeAppSession(task,auth,selection,new NativeAppEvidence.Installed(profile),NativeAppObservation.selectionSha(selection),GEN,7,
                    ()->{},(name,value)->{NativeAppEvidence.immutableMap(value);});
            window=new WindowOwnership(profile,GEN,7,702,7021,7020,TOKEN,PROOF,10,10L,profile.fullUid,800,9800);
            NativeAppEvidence.Frame old=(NativeAppEvidence.Frame)empty(NativeAppEvidence.Frame.class);
            put(old,"taskId",task);put(old,"ownerSha",target.ownerSha256);put(old,"targetSha",target.targetSha256);put(old,"authorizationSha",auth.authorization.sha256);
            put(old,"selectionSha",session.selectionSha);put(old,"packageName",PKG);put(old,"generation",GEN);put(old,"displayId",7);put(old,"windowId",702);
            put(old,"observationId",id("synthetic-prior-home"));put(old,"profileWindow",window);put(old,"capturedElapsedMs",900L);
            NativeAppDomain domain=(NativeAppDomain)empty(NativeAppDomain.class);put(domain,"frame",old);put(session,"current",domain);
            ActionDecision action=ActionDecision.parse(new JSONObject().put("action","click").put("package",PKG).put("observation_id",old.observationId)
                    .put("node_id","n1").put("node_label","机票").toString(),ActionDecision.IME_ACTION_SCHEMA);
            Class<?> A=Class.forName(NativeAppSession.class.getName()+"$Attempt");
            attempt=create(A,new Class<?>[]{int.class,int.class,String.class,ActionDecision.class,NativeAppDomain.class,String.class,NativeCtripFlightPage.Page.class,NativeXiaomiProductPage.Page.class,long.class,LocalDate.class},
                    1,1,id("synthetic-run"),action,domain,NativeActionSnapshotCheck.OPEN,null,null,800L,null);
            guard=empty(NativeAppSession.ActionGuard.class);put(guard,"state",new AtomicInteger(2));put(attempt,"guard",guard);
            put(attempt,"journaled",true);put(attempt,"outcomeJournaled",true);put(attempt,"postEffectReadEligible",true);put(attempt,"finished",950L);
            put(attempt,"enteredExecutionSha",sha("synthetic-execution"));put(attempt,"enteredOperation",id("synthetic-operation"));
            Map<String,Object> receipt=new TreeMap<String,Object>();receipt.put("accepted",true);receipt.put("dispatched",true);receipt.put("stale",false);receipt.put("post_effect_read_recovery_available",true);put(attempt,"receipt",receipt);put(session,"pending",attempt);
            permit=session.postEffectReadPermit(action,id("synthetic-run"),old.observationId);permit.admit(false);
            background=(BackgroundSession)empty(BackgroundSession.class);put(background,"taskId",task);put(background,"generation",GEN);put(background,"ownerSha256",target.ownerSha256);put(background,"selection",selection);put(background,"displayId",7);
            service=(HeptaAccessibilityService)empty(S);put(S,"live",service);put(service,"lease",task);put(service,"taskAuthorization",auth);put(service,"taskBackground",background);put(service,"taskObservationAdmissions",1);
            controller=empty(LocalTaskController.class);put(service,"ownedController",controller);mode=empty(type("NativeAxMode"));put(service,"nativeAxMode",mode);
            put(service,"postEffectSamplingLock",new Object());put(service,"nativeSearchEventLock",new Object());
            HeptaAccessibilityService.ObservationCallback callback=new HeptaAccessibilityService.ObservationCallback(){public void onObservation(PhoneObservation x){throw new AssertionError("no publication expected");}public void onError(String x){}};
            request=create(R,new Class<?>[]{String.class,File.class,HeptaAccessibilityService.ObservationCallback.class,HeptaAccessibilityService.Cancellation.class,long.class,BackgroundSession.class},
                    task,new File("synthetic-no-io"),callback,(HeptaAccessibilityService.Cancellation)()->cancelled.get(),21000L,background);
            put(request,"readAuthorization",auth);put(request,"postEffectController",controller);put(request,"postEffectNativeTask",session);put(request,"postEffectPermit",permit);
            put(request,"postEffectTaskDeadline",60000L);put(request,"postEffectTransitionDeadline",permit.transitionDeadline());put(request,"taskReadOrdinal",1);put(request,"nativeAxMode",mode);
            put(request,"postEffectProfileBound",true);put(request,"postEffectProfileOwner",window);put(request,"readWorksStarted",1);put(service,"activeObservation",request);
            ((AtomicBoolean)get(S,"observationIoBusy")).set(true);
            graph=empty(G);put(graph,"packageName",PKG);put(graph,"windowId",702);put(graph,"displayId",7);put(graph,"rotation",0);put(graph,"bounds",rect());put(graph,"digest",sha("synthetic-graph"));
            put(graph,"nativeObservationComplete",true);put(graph,"backgroundGeneration",GEN);put(graph,"backgroundBootstrapPackage",PKG);put(graph,"backgroundOwnerSha",target.ownerSha256);
            put(graph,"backgroundAllowedPackages",selection.allowedPackages);put(graph,"backgroundSelectionRaw","synthetic-selection");put(graph,"profileWindow",window);
            put(graph,"state",new ObservationState(sha("synthetic-app-tree"),ImeVisibility.HIDDEN));
            put(graph,"windowMetadata",ObservedWindowMetadata.observed(new int[]{0,0,600,1000},"android.widget.FrameLayout",1,7,new int[]{0,0,600,1000},""));
            List<NativeActionSnapshotCheck.Node> nodes=form();put(graph,"nativeActionNodes",nodes);put(graph,"nativeActionWindows",Collections.<String,Object>singletonMap("synthetic-complete-window",true));
            put(graph,"nativeActionWidth",600);put(graph,"nativeActionHeight",1000);put(graph,"nativeActionCapturedAt",1030L);put(graph,"readStartedElapsedMs",1010L);put(graph,"readCompletedElapsedMs",1040L);
            put(graph,"nativeActionTaskId",task);put(graph,"nativeActionAuthorizationSha",auth.authorization.sha256);put(graph,"nativeActionSelectionSha",session.selectionSha);put(graph,"nativeActionTargetSha",target.targetSha256);put(graph,"nativeActionGoalSha",target.nativeGoal.contractSha256);
            PhoneObservation.CollectionStats stats=(PhoneObservation.CollectionStats)empty(PhoneObservation.CollectionStats.class);put(stats,"visited",nodes.size());put(stats,"retained",1);put(stats,"limitReasons",Collections.emptyList());put(graph,"collectionStats",stats);
            PhoneObservation.Node row=(PhoneObservation.Node)empty(PhoneObservation.Node.class);put(row,"id","n1");put(row,"packageName",PKG);put(row,"nativeTreePath","0");put(row,"selectionStateObserved",true);put(row,"observedAppTreeSignature","synthetic-root-signature");
            Object ref=empty(type("NodeRef"));put(ref,"appTreeSignature","synthetic-root-signature");put(graph,"rows",Collections.singletonList(row));put(graph,"refs",Collections.singletonMap("n1",ref));
            android.os.SystemClock.setHostElapsedRealtime(1100);
        }
        boolean owner()throws Exception{return (Boolean)call(service,S,"postEffectObservationOwner",new Class<?>[]{R},request);}
        Object marks()throws Exception{return call(request,"eventWatermark",new Class<?>[]{});}
        Object baseline()throws Exception{return candidate?get(request,"ctripFormForwardBaseline"):null;}
        Object read(Object before)throws Exception{Object mark=marks();return call(service,S,"readCtripFormSample",new Class<?>[]{R,G,F,M,M,long.class,long.class},request,graph,before,mark,mark,number(graph,"readCompletedElapsedMs")+10,number(request,"ctripFormSampleEpoch"));}
        void bind(Object read,Object before)throws Exception{call(service,S,"bindCtripFormForwardBaseline",new Class<?>[]{R,G,F,F},request,graph,before,get(read,"after"));}
        boolean currentBaseline(Object b)throws Exception{return (Boolean)call(service,S,"ctripFormForwardCurrent",new Class<?>[]{R,type("CtripFormForwardBaseline"),long.class},request,b,android.os.SystemClock.elapsedRealtime());}
        void clearForward()throws Exception{call(request,"clearCtripForwardBaseline",new Class<?>[]{});}
        void nextRead(long start,long end,long now)throws Exception{
            call(request,"worker",new Class<?>[]{boolean.class},false);call(request,"worker",new Class<?>[]{boolean.class},true);
            put(graph,"readStartedElapsedMs",start);put(graph,"readCompletedElapsedMs",end);put(graph,"nativeActionCapturedAt",start+1);android.os.SystemClock.setHostElapsedRealtime(now);
        }
        Object accept(Object read,long now)throws Exception{
            Object accepted=create(F,new Class<?>[]{F,long.class,long.class},get(read,"after"),now,now);put(request,"ctripFormSample",accepted);return accepted;
        }
        void event(int display,int window,String pkg,boolean content,int sdk)throws Exception{call(service,S,"noteObservationEvent",new Class<?>[]{int.class,int.class,String.class,boolean.class,int.class},display,window,pkg,content,sdk);}
        void currentEvent()throws Exception{event(7,702,PKG,true,AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);}
        long count(String name)throws Exception{return number(request,name);}
        void noAuthority()throws Exception{for(String n:Arrays.asList("ctripFormSample","ctripSamplingProof","nativeAxSample","nativeAxReadyPair","captured"))ok(get(request,n)==null,n+" remains absent");ok(!Boolean.TRUE.equals(get(request,"shotPending")),"no screenshot requested");ok(count("started")==1000&&count("deadline")==21000,"original clocks");}
    }
    static void smoke()throws Exception{
        one("real_closed_Session_permit_and_Service_owner",()->{Fixture f=new Fixture();ok(f.owner(),"actual owner accepts synthetic original OPEN outcome");ok(f.permit.admitted(false),"actual one-use admission");f.noAuthority();});
        one("actual_complete_FORM_producer_binds_only_forward_values",()->{Fixture f=new Fixture();Object r=f.read(null);ok(r!=null,"real complete form producer");ok((f.baseline()!=null)==candidate,"candidate-only independent identity");f.noAuthority();});
        one("later_content_event_uses_forward_identity_without_old_history_rewrite",()->{Fixture f=new Fixture();f.event(7,702,PKG,true,AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);ok(f.count("boundaryEvents")==1,"earlier event stays boundary");Object r=f.read(null);ok(r!=null,"complete source after prior boundary");f.currentEvent();ok(f.count("events")==2,"two actual synthetic events");ok(f.count("boundaryEvents")== (candidate?1:2),"only later event changes classification");ok(f.count("contentEvents")== (candidate?1:0),"actual current candidate content classification");f.noAuthority();});
    }
    static void rejectedSource(String name,Change edit)throws Exception{
        one(name,()->{Fixture f=new Fixture();edit.apply(f);Object read=f.read(null);ok(f.baseline()==null,"invalid source cannot bind forward identity");ok(get(f.request,"nativeAxReadyPair")==null,"no AX pair");});
    }
    static void rejectedOwner(String name,Change edit)throws Exception{
        one(name,()->{Fixture f=new Fixture();ok(f.read(null)!=null&&f.baseline()!=null,"real positive producer");edit.apply(f);f.currentEvent();
            ok(f.count("contentEvents")==0,"changed owner cannot classify content");ok(f.baseline()==null,"changed owner clears forward identity");f.noAuthority();});
    }
    static void rejectedEvent(String name,int display,int window,String pkg,boolean content,int type)throws Exception{
        one(name,()->{Fixture f=new Fixture();ok(f.read(null)!=null&&f.baseline()!=null,"real positive producer");f.event(display,window,pkg,content,type);
            ok(f.count("contentEvents")==0,"event is not accepted content");ok(f.count("boundaryEvents")==1,"event remains boundary");ok(f.baseline()==null,"identity cleared");f.noAuthority();});
    }
    static void qualification()throws Exception{
        one("actual_75_to_91_boundary_history_never_relabelled",()->{
            Fixture f=new Fixture();put(f.request,"events",75L);put(f.request,"contentEvents",27L);put(f.request,"boundaryEvents",48L);Object original=f.marks();
            for(int i=0;i<16;i++)f.currentEvent();
            ok(f.count("events")==91&&f.count("boundaryEvents")==64&&f.count("contentEvents")==27,"unproved interval retains original boundary counts");
            Object before=f.marks();ok(f.read(null)!=null&&f.baseline()!=null,"new complete self FORM");
            f.currentEvent();ok(f.count("events")==92&&f.count("boundaryEvents")==64&&f.count("contentEvents")==28,"one future event only");
            Object after=f.marks();ok(!(Boolean)call(after,"onlyContentSince",new Class<?>[]{M},original),"old A to new endpoint remains unclassified");
            ok((Boolean)call(after,"onlyContentSince",new Class<?>[]{M},before),"only newly bound future interval is typed");f.noAuthority();
        });
        one("main_candidate_refusal_is_not_sampling_success_or_authority",()->{
            Fixture f=new Fixture();Object read=f.read(null),baseline=f.baseline();f.currentEvent();
            ok(!(Boolean)call(f.service,S,"ctripFormSampleCurrent",new Class<?>[]{R,G,type("CtripFormSampleRead")},f.request,f.graph,read),"late endpoint rejects the old main candidate");
            long epoch=f.count("ctripFormSampleEpoch");call(f.request,"clearCtripSample",new Class<?>[]{String.class},"SAMPLE_CANDIDATE_NOT_CURRENT");
            ok(f.count("ctripFormSampleEpoch")==epoch&&f.baseline()==baseline,"only empty unchanged-epoch identity may remain");
            ok(f.currentBaseline(baseline),"current same-owner pure identity");f.noAuthority();
        });
        one("later_pair_still_requires_two_new_complete_comparisons",()->{
            Fixture f=new Fixture();Object first=f.read(null);f.currentEvent();
            ok(!(Boolean)call(f.service,S,"ctripFormSampleCurrent",new Class<?>[]{R,G,type("CtripFormSampleRead")},f.request,f.graph,first),"old main frame not current");
            f.nextRead(1200,1250,1300);Object second=f.read(null);ok(second!=null&&get(second,"comparison")==null,"new first complete read is only a seed");
            Object accepted=f.accept(second,1300);f.currentEvent();f.nextRead(1500,1550,1600);Object third=f.read(accepted);
            ok(third!=null&&get(third,"comparison")!=null,"next complete real producer performs full comparison");
            ok(get(f.request,"nativeAxReadyPair")==null&&get(f.request,"captured")==null,"comparison alone has no seal or publication");
            ok(f.count("started")==1000&&f.count("deadline")==21000,"pair uses unchanged request window");
        });
        one("changed_protected_FORM_never_becomes_a_classified_pair",()->{
            Fixture f=new Fixture();Object initial=f.read(null);Object accepted=f.accept(initial,1100);f.nextRead(1300,1350,1400);
            @SuppressWarnings("unchecked") List<NativeActionSnapshotCheck.Node> old=(List<NativeActionSnapshotCheck.Node>)get(f.graph,"nativeActionNodes");
            List<NativeActionSnapshotCheck.Node> changed=new ArrayList<NativeActionSnapshotCheck.Node>(old);Map<String,Object> node=new TreeMap<String,Object>(changed.get(8).v);node.put("text","广州");node.put("label","广州");changed.set(8,new NativeActionSnapshotCheck.Node(node));put(f.graph,"nativeActionNodes",changed);
            ok(f.read(accepted)==null,"real whole FORM comparison refuses changed departure");ok(get(f.request,"nativeAxReadyPair")==null,"no pair");
        });
        for(int type:new int[]{AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,AccessibilityEvent.TYPE_VIEW_SCROLLED,AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED})
            one("known_sdk_content_type_"+type,()->{Fixture f=new Fixture();ok(f.read(null)!=null,"complete source");f.event(7,702,PKG,true,type);ok(f.count("contentEvents")==1&&f.count("boundaryEvents")==0,"known matching future content");f.noAuthority();});
        rejectedEvent("unknown_display",-1,702,PKG,true,2048);
        rejectedEvent("different_window",7,703,PKG,true,2048);
        rejectedEvent("missing_window",7,-1,PKG,true,2048);
        rejectedEvent("foreign_package",7,702,"synthetic.foreign",true,2048);
        rejectedEvent("missing_package",7,702,null,true,2048);
        rejectedEvent("true_window_focus_event",7,702,PKG,false,AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED);
        rejectedEvent("unknown_sdk_type_cannot_borrow_content_boolean",7,702,PKG,true,-1);
        rejectedEvent("window_change_cannot_borrow_content_boolean",7,702,PKG,true,AccessibilityEvent.TYPE_WINDOWS_CHANGED);
        one("other_display_preserves_original_early_return",()->{Fixture f=new Fixture();f.read(null);Object b=f.baseline();f.event(0,702,PKG,true,2048);ok(f.count("events")==0&&f.baseline()==b,"unrelated display not counted or reclassified");f.noAuthority();});
        one("legacy_untyped_event_clears_forward",()->{Fixture f=new Fixture();f.read(null);call(f.service,S,"noteObservationEvent",new Class<?>[]{int.class},7);ok(f.count("contentEvents")==0&&f.count("events")==1&&f.baseline()==null,"legacy event cannot create typed identity");f.noAuthority();});
        rejectedOwner("controller_replaced",f->put(f.service,"ownedController",empty(LocalTaskController.class)));
        rejectedOwner("authorization_replaced",f->put(f.service,"taskAuthorization",f.auth.authorization.bind(f.task)));
        rejectedOwner("background_replaced",f->put(f.service,"taskBackground",empty(BackgroundSession.class)));
        rejectedOwner("native_mode_replaced",f->put(f.service,"nativeAxMode",empty(type("NativeAxMode"))));
        rejectedOwner("task_read_ordinal_replaced",f->put(f.request,"taskReadOrdinal",2));
        rejectedOwner("session_retired",f->put(f.session,"retired",true));
        rejectedOwner("OPEN_guard_not_closed",f->put(f.guard,"state",new AtomicInteger(1)));
        rejectedOwner("durable_OPEN_outcome_lost",f->put(f.attempt,"outcomeJournaled",false));
        rejectedOwner("permit_reused_as_retry",f->((AtomicInteger)get(f.permit,"admissions")).set(2));
        rejectedOwner("cancelled_request",f->f.cancelled.set(true));
        rejectedOwner("read_identity_rejected",f->put(f.request,"postEffectIdentityRejected",true));
        rejectedOwner("read_recovery_rejected",f->put(f.request,"readRecoveryRejected",true));
        rejectedOwner("source_epoch_changed",f->put(f.request,"ctripFormSampleEpoch",1L));
        rejectedOwner("source_older_than_next_serial_read",f->{put(f.request,"readWorksStarted",3);put(f.request,"readWorksFinished",2);});
        rejectedOwner("clock_before_forward_binding",f->android.os.SystemClock.setHostElapsedRealtime(1099));
        rejectedOwner("original_fifteen_second_settle_limit",f->android.os.SystemClock.setHostElapsedRealtime(16000));
        rejectedOwner("original_twenty_second_request_deadline",f->android.os.SystemClock.setHostElapsedRealtime(21000));
        rejectedOwner("original_task_deadline_changed",f->put(f.request,"postEffectTaskDeadline",1100L));
        rejectedOwner("original_transition_deadline_changed",f->put(f.request,"postEffectTransitionDeadline",1100L));
        one("accepted_sample_epoch_advance_clears_forward_immediately",()->{Fixture f=new Fixture();Object r=f.read(null);f.accept(r,1100);call(f.request,"clearCtripSample",new Class<?>[]{String.class},"SAMPLE_CANDIDATE_NOT_CURRENT");ok(f.count("ctripFormSampleEpoch")==1&&f.baseline()==null,"accepted epoch retired");f.noAuthority();});
        for(ObservationDiagnostics.Event event:new ObservationDiagnostics.Event[]{ObservationDiagnostics.Event.SAMPLE_NO_ROOT,ObservationDiagnostics.Event.SAMPLE_STALE_ROOT,ObservationDiagnostics.Event.SAMPLE_ERROR,ObservationDiagnostics.Event.SAMPLE_EVENT_RESET,ObservationDiagnostics.Event.CAPTURE_RETRY})
            one("actual_request_reset_"+event,()->{Fixture f=new Fixture();f.read(null);call(f.request,"note",new Class<?>[]{ObservationDiagnostics.Event.class},event);ok(f.baseline()==null,"known sample failure clears independent identity");f.noAuthority();});
        one("real_request_retirement_clears_forward",()->{Fixture f=new Fixture();f.read(null);call(f.service,S,"retireFailedObservation",new Class<?>[]{R,String.class},f.request,"synthetic failure");ok(f.baseline()==null&&Boolean.TRUE.equals(get(f.request,"finished")),"retired request cannot retain baseline");ok(get(f.service,"activeObservation")==null,"retired active request cleared");});
        one("late_main_callback_cannot_bind_after_worker_drain",()->{Fixture f=new Fixture();Object r=f.read(null);f.clearForward();call(f.request,"worker",new Class<?>[]{boolean.class},false);((AtomicBoolean)get(S,"observationIoBusy")).set(false);f.bind(r,null);ok(f.baseline()==null,"no active serial producer");f.noAuthority();});
        one("older_callback_cannot_bind_during_new_worker",()->{Fixture f=new Fixture();Object r=f.read(null);f.clearForward();f.nextRead(1200,1250,1300);f.bind(r,null);ok(f.baseline()==null,"source read ordinal cannot borrow next worker");f.noAuthority();});
        one("changed_endpoint_before_binding_is_not_reclassified",()->{Fixture f=new Fixture();Object r=f.read(null);f.clearForward();f.currentEvent();f.bind(r,null);ok(f.baseline()==null&&f.count("boundaryEvents")==1,"exact endpoint mismatch prevents binding");f.noAuthority();});
        one("changed_epoch_before_binding_is_not_reclassified",()->{Fixture f=new Fixture();Object r=f.read(null);f.clearForward();put(f.request,"ctripFormSampleEpoch",1L);f.bind(r,null);ok(f.baseline()==null,"producer epoch mismatch");f.noAuthority();});
        one("replaced_request_cannot_bind_old_callback",()->{Fixture f=new Fixture();Object r=f.read(null);f.clearForward();put(f.service,"activeObservation",null);f.bind(r,null);ok(f.baseline()==null,"old request not live");f.noAuthority();});
        one("spent_geometry_retry_does_not_extend_or_forbid_same_request_proof",()->{Fixture f=new Fixture();put(f.request,"nativeCensusBeginBoundsRetries",1);put(f.request,"postEffectSamplingRejected",true);ok(f.read(null)!=null&&f.baseline()!=null,"current fresh FORM remains eligible");f.currentEvent();ok(f.count("contentEvents")==1,"same-request future event");ok(f.count("nativeCensusBeginBoundsRetries")==1&&Boolean.TRUE.equals(get(f.request,"postEffectSamplingRejected")),"successor rejection stays spent");f.noAuthority();});
        rejectedSource("incomplete_graph",f->put(f.graph,"nativeObservationComplete",false));
        rejectedSource("truncated_graph",f->put(f.graph,"truncated",true));
        rejectedSource("pending_full_census_nodes",f->put(get(f.graph,"collectionStats"),"pending",1));
        rejectedSource("native_rows_missing",f->put(f.graph,"nativeActionNodes",null));
        rejectedSource("IME_visible",f->put(f.graph,"state",new ObservationState(sha("tree"),ImeVisibility.VISIBLE)));
        rejectedSource("foreign_actual_package",f->put(f.graph,"packageName","synthetic.foreign"));
        rejectedSource("source_task_binding_changed",f->put(f.graph,"nativeActionTaskId",id("different-task")));
        rejectedSource("source_authorization_binding_changed",f->put(f.graph,"nativeActionAuthorizationSha",sha("different-auth")));
        rejectedSource("source_target_binding_changed",f->put(f.graph,"nativeActionTargetSha",sha("different-target")));
        rejectedSource("source_goal_binding_changed",f->put(f.graph,"nativeActionGoalSha",sha("different-goal")));
        rejectedSource("full_graph_predicate_failed",f->put(f.graph,"refs",Collections.emptyMap()));
        rejectedSource("initial_request_cannot_borrow_post_OPEN_baseline",f->put(f.request,"initialController",f.controller));
        rejectedSource("physical_display_cannot_bind",f->{put(f.request,"displayId",0);put(f.graph,"displayId",0);});
        one("epoch_change_between_tentative_match_and_event_commit",()->{
            Fixture f=new Fixture();f.read(null);AtomicInteger checks=new AtomicInteger();AtomicBoolean changed=new AtomicBoolean(),underMonitor=new AtomicBoolean();
            put(f.request,"cancel",(HeptaAccessibilityService.Cancellation)()->{checks.incrementAndGet();return false;});
            ok(f.currentBaseline(f.baseline()),"real tentative owner predicate");final int firstPassCalls=checks.get();checks.set(0);
            put(f.request,"cancel",(HeptaAccessibilityService.Cancellation)()->{int n=checks.incrementAndGet();if(n==firstPassCalls+1)try{underMonitor.set(Thread.holdsLock(f.request));put(f.request,"ctripFormSampleEpoch",1L);changed.set(true);}catch(Exception e){throw new IllegalStateException(e);}return false;});
            f.currentEvent();ok(changed.get()&&underMonitor.get(),"second real owner check runs at locked event commit");ok(f.count("contentEvents")==0&&f.count("boundaryEvents")==1&&f.baseline()==null,"late epoch change not reclassified");f.noAuthority();
        });
        one("actual_Service_monitor_competition_rechecks_owner_before_event_commit",()->{
            final Fixture f=new Fixture();f.read(null);final AtomicInteger checks=new AtomicInteger();final CountDownLatch outside=new CountDownLatch(1),serviceLocked=new CountDownLatch(1);
            final AtomicReference<Throwable> error=new AtomicReference<Throwable>();final AtomicBoolean blockedAtCommit=new AtomicBoolean();
            put(f.request,"cancel",(HeptaAccessibilityService.Cancellation)()->{checks.incrementAndGet();return false;});
            ok(f.currentBaseline(f.baseline()),"real tentative owner predicate");final int firstPassCalls=checks.get();checks.set(0);
            put(f.request,"cancel",(HeptaAccessibilityService.Cancellation)()->{
                if(checks.incrementAndGet()==firstPassCalls){outside.countDown();try{if(!serviceLocked.await(3,TimeUnit.SECONDS))throw new IllegalStateException("host monitor rendezvous timed out");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}}return false;});
            Thread event=new Thread(()->{try{f.currentEvent();}catch(Throwable t){error.compareAndSet(null,t);}},"forward-event-commit");
            Thread owner=new Thread(()->{try{
                if(!outside.await(3,TimeUnit.SECONDS))throw new AssertionError("actual first current check not reached");
                synchronized(f.service){
                    serviceLocked.countDown();long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
                    while(System.nanoTime()<until){ThreadInfo info=ManagementFactory.getThreadMXBean().getThreadInfo(event.getId());
                        if(info!=null&&info.getThreadState()==Thread.State.BLOCKED&&info.getLockOwnerId()==Thread.currentThread().getId()){blockedAtCommit.set(true);break;}Thread.yield();}
                    if(!blockedAtCommit.get())throw new AssertionError("final real Service ownership monitor not reached");
                    put(f.service,"ownedController",empty(LocalTaskController.class));
                }
            }catch(Throwable t){error.compareAndSet(null,t);serviceLocked.countDown();}},"forward-owner-change");
            owner.setDaemon(true);event.setDaemon(true);owner.start();event.start();event.join(5000);owner.join(5000);
            ok(!event.isAlive()&&!owner.isAlive(),"both actual competing Service calls finish without deadlock");
            if(error.get()!=null)throw new AssertionError(error.get());
            ok(blockedAtCommit.get()&&checks.get()>firstPassCalls,"real second owner monitor was contended after tentative match");ok(f.count("contentEvents")==0&&f.count("boundaryEvents")==1&&f.baseline()==null,"owner change after tentative match is refused");f.noAuthority();
        });
    }
    public static void main(String[] args)throws Exception{
        Field uf=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");uf.setAccessible(true);unsafe=uf.get(null);candidate=args[0].equals("candidate");
        smoke();if(candidate)qualification();boolean pass=true;for(Map<String,Object> c:cases)pass&=Boolean.TRUE.equals(c.get("passed"));
        ((AtomicBoolean)get(S,"observationIoBusy")).set(false);put(S,"live",null);
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.ctrip-forward-form-host.v1");report.put("passed",pass);report.put("mode",args[0]);report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_details",cases);
        report.put("complete_production_Service_and_Session_methods",true);report.put("production_class_override",false);report.put("clock_is_declared_host_port",true);report.put("prior_OPEN_outcome_is_synthetic",true);report.put("detached_data_carriers",true);report.put("Android_lifecycle_or_worker_scheduling_executed",false);report.put("phone_operations",0);report.put("business_success",false);
        Files.write(Paths.get(args[1]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(report).toString());if(!pass)System.exit(1);
    }
}
