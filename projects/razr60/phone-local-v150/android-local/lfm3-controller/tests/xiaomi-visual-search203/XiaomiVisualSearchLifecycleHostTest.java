package org.trillionnium.hepta.local;

import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.xml.parsers.DocumentBuilderFactory;
import org.json.*;
import org.trillionnium.hepta.background.WindowOwnership;

/** Actual202 source/model/preferences plus explicit HOST Android/I/O carriers.
 * Production Session, private-publication constructor/consumer, C/D comparison,
 * ActionExecutionState/Slot, observed destination, finish and next-query methods
 * execute unchanged. Fresh C/D and INPUT are declared HOST fixtures, NOT the
 * missing failed202 trees, an Android effect or a business success. */
public final class XiaomiVisualSearchLifecycleHostTest {
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static XiaomiVisualSearchActual202HostTest.Actual actual;static String settings;
    interface Work{void run()throws Exception;}
    static void check(boolean x,String why){assertions++;if(!x)throw new AssertionError(why);}
    static void one(String name,Work w)throws Exception{int before=assertions;w.run();Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);r.put("passed",true);r.put("assertions",assertions-before);cases.add(r);}
    static void no(Work w)throws Exception{boolean x=false;try{w.run();}catch(IllegalStateException|IllegalArgumentException|ActionDecision.InvalidActionException e){x=true;}check(x,"production boundary must refuse");}
    static Map<String,Object> map(Object o){return (Map<String,Object>)o;}
    static String s(Map<String,Object> m,String k){return (String)m.get(k);}
    static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static String hash(String s){return NativeAppEvidence.hash(s);}
    static String id(String s){return hash(s).substring(0,32);}
    static Field field(Class<?> c,String name)throws Exception{for(Class<?> k=c;k!=null;k=k.getSuperclass())try{Field f=k.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(name);}
    static Object get(Object o,String name)throws Exception{return field(o instanceof Class?(Class<?>)o:o.getClass(),name).get(o instanceof Class?null:o);}
    static void put(Object o,String name,Object value)throws Exception{field(o instanceof Class?(Class<?>)o:o.getClass(),name).set(o instanceof Class?null:o,value);}
    static <T>T allocated(Class<T> c)throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);return (T)u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);}
    static Class<?> nested(String name)throws Exception{return Class.forName(HeptaAccessibilityService.class.getName()+"$"+name);}
    static Object call(Object owner,String name,Class<?>[] types,Object...args)throws Exception{
        Method m=(owner instanceof Class?(Class<?>)owner:owner.getClass()).getDeclaredMethod(name,types);m.setAccessible(true);
        try{return m.invoke(owner instanceof Class?null:owner,args);}catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;if(t instanceof Error)throw (Error)t;throw e;}
    }
    static final class Start {
        final BackgroundTaskTarget target;final BackgroundSession.Selection selection;final TaskAuthorization auth;final TaskAuthorization.Gate gate;
        Start()throws Exception{
            Map<String,Object> original=map(map(actual.owner.get("task_authorization")).get("execution_target")),r=map(original.get("automatic_target_resolution"));
            BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(settings);
            check(saved.sha256.equals(r.get("saved_target_list_sha256")),"complete original preference snapshot");
            TaskAuthorization initial=TaskAuthorization.parse(s(actual.owner,"instruction"));
            BackgroundAutoTargetResolver.Resolution resolution=BackgroundAutoTargetResolver.resolve(s(actual.owner,"instruction"),saved,initial);
            target=BackgroundTaskTarget.resolveAutomaticSelection(s(actual.owner,"instruction"),resolution.confirm(resolution.choose(s(r,"selected_instance")),s(r,"start_nonce"),s(r,"actual_runtime_generation_id"),s(r,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);auth=initial.forExecutionSelection(selection);gate=auth.bind(actual.frame.taskId);
            check(target.targetSha256.equals(actual.frame.targetSha)&&auth.sha256.equals(actual.frame.authorizationSha)
                    &&NativeAppObservation.selectionSha(selection).equals(actual.frame.selectionSha)&&target.profileTarget.same(actual.target),"exact original owner/authorization/selection/profile fingerprints");
        }
    }
    static String fullRef(NativeActionSnapshotCheck.Snapshot snapshot,NativeActionSnapshotCheck.Node node)throws Exception{
        ObservedChildText.Result child=(ObservedChildText.Result)call(NativeActionSnapshotCheck.class,"searchHintChildren",new Class<?>[]{Map.class,NativeActionSnapshotCheck.Node.class},snapshot.nodes,node);
        String base=(String)call(NativeActionSnapshotCheck.class,"searchHintBase",new Class<?>[]{NativeActionSnapshotCheck.Node.class},node);
        return child.bind(base)+"\nscroll_actions="+node.v.get("scroll_actions")+"\nime_enter="+node.v.get("ime_enter")+"|focused="+node.v.get("focused")+"|full_input="+node.v.get("input_sha256");
    }
    static NativeActionSnapshotCheck.Snapshot at(NativeActionSnapshotCheck.Snapshot old,long time,String key,Object changed){
        Map<String,Object> env=new LinkedHashMap<String,Object>(old.env);env.put("captured_elapsed_ms",time);if(key!=null)env.put(key,changed);
        return new NativeActionSnapshotCheck.Snapshot(env,new ArrayList<NativeActionSnapshotCheck.Node>(old.nodes.values()));
    }
    static PhoneObservation phoneCarrier(NativeAppEvidence.Frame frame)throws Exception{
        PhoneObservation p=allocated(PhoneObservation.class);put(p,"id",frame.observationId);put(p,"packageName",frame.packageName);
        put(p,"capturedElapsedMillis",frame.capturedElapsedMs);put(p,"screenshotSha256",frame.screenshotSha);
        return p;
    }
    static final class H {
        final Start start;final NativeAppSession task;final BackgroundSession background;final LocalTaskController controller;
        final HeptaAccessibilityService service;final QualificationScopeConfig.Bound scope;
        final NativeVisualSearchIntent visual;final HeptaAccessibilityService.VisualSearchPublication publication;
        final Map<String,Map<String,Object>> journal=new LinkedHashMap<String,Map<String,Object>>();
        final PhoneObservation source;final Object sourceGraph;
        NativeSearchSession session;NativeSearchSession.Offer offer;NativeSearchSession.Attempt attempt;
        ActionExecutionState execution;ActionExecutionState.Slot slot;long now;
        HeptaAccessibilityService.ActionOutcome outcome;
        NativeAppEvidence.Frame input;PhoneObservation inputPhone;
        H()throws Exception{
            start=new Start();now=actual.issued;android.os.SystemClock.set(now);
            task=new NativeAppSession(actual.frame.taskId,start.gate,start.selection,new NativeAppEvidence.Installed(start.target.profileTarget),actual.frame.selectionSha,actual.frame.generation,actual.frame.displayId,
                    ()->{},(leaf,value)->{if(journal.put(leaf,NativeAppEvidence.immutableMap(value))!=null)throw new IllegalStateException("HOST journal create-only collision");});
            task.observed(actual.frame);check("home_search".equals(task.domain().phase),"actual provider through full NativeAppSession");
            visual=new NativeVisualSearchIntent(task.domain(),task.goal,start.target.profileTarget,actual.action,actual.run,actual.a,actual.b,actual.c,actual.historySha,actual.historyBytes,now);
            background=allocated(BackgroundSession.class);put(background,"taskId",task.taskId);put(background,"generation",task.generation);put(background,"selection",start.selection);put(background,"displayId",task.displayId);
            controller=allocated(LocalTaskController.class);service=allocated(HeptaAccessibilityService.class);scope=allocated(QualificationScopeConfig.Bound.class);put(scope,"taskId",task.taskId);
            put(service,"lease",task.taskId);put(service,"taskAuthorization",start.gate);put(service,"taskBackground",background);put(service,"taskScope",scope);put(service,"ownedController",controller);put(service,"nativeSearchEventLock",new Object());put(HeptaAccessibilityService.class,"live",service);
            source=phoneCarrier(actual.frame);put(service,"current",source);
            sourceGraph=allocated(nested("Graph"));PhoneObservation.Node row=allocated(PhoneObservation.Node.class);put(row,"id",actual.action.nodeId);put(row,"nativeTreePath",visual.role.actionPath);
            Object ref=allocated(nested("NodeRef"));String signature=fullRef(visual.first,visual.first.node(visual.role.actionPath));
            check(hash(signature).equals(visual.first.node(visual.role.actionPath).v.get("ref_signature_sha256")),"original complete raw reference rederived from actual full census");
            put(ref,"signature",signature);put(sourceGraph,"rows",new ArrayList<PhoneObservation.Node>(Collections.singletonList(row)));
            Map<String,Object> refs=new HashMap<String,Object>();refs.put(row.id,ref);put(sourceGraph,"refs",refs);put(service,"currentGraph",sourceGraph);
            Object request=allocated(nested("ObservationRequest"));put(request,"taskId",task.taskId);put(request,"readAuthorization",start.gate);put(request,"background",background);put(request,"directory",actual.task.toFile());
            Object product=allocated(nested("ObservationProduct"));put(product,"homeHistoryPath",actual.task.resolve(actual.frame.observationId+"-home-history.json").toFile());put(product,"homeHistoryDigest",actual.historySha);put(product,"homeHistoryBytes",actual.historyBytes);put(product,"homeFirstCensus",actual.a);put(product,"homeSecondCensus",actual.b);put(product,"homePublicationCensus",actual.c);
            Constructor<?> c=HeptaAccessibilityService.VisualSearchPublication.class.getDeclaredConstructor(HeptaAccessibilityService.class,nested("ObservationRequest"),PhoneObservation.class,nested("Graph"),nested("ObservationProduct"));c.setAccessible(true);
            publication=(HeptaAccessibilityService.VisualSearchPublication)c.newInstance(service,request,source,sourceGraph,product);put(service,"visualSearchPublication",publication);
            check(!((AtomicBoolean)get(publication,"consumed")).get(),"HOST private publication initially unconsumed");
        }
        void bind()throws Exception{
            session=new NativeSearchSession(controller,task,background,actual.frame.capturedElapsedMs,actual.frame.capturedElapsedMs+174000,visual,publication);
            put(service,"nativeSearchSession",session);offer=session.visualOffer();
            check(get(task,"current")==null&&get(task,"searchPlanning")==session,"old executable domain retired; actual task retains search session");
            check(((Map<?,?>)get(task,"observations")).containsKey(actual.frame.observationId),"old source record retained");
            Map<String,Object> handoff=journal.get("native-search-visual-handoff.json");check(handoff!=null&&Boolean.FALSE.equals(handoff.get("action_dispatched")),"real create-only handoff precedes any effect");
        }
        void reserve()throws Exception{
            NativeSearchDecision decision=NativeSearchDecision.fromVisualSelection(visual);attempt=offer.reserve(decision,actual.run,now,now+24000);
            check(((Set<?>)get(task,"usedRuns")).contains(actual.run)&&((Number)get(task,"ordinal")).intValue()==1,"original model run spent exactly once");
            check(Boolean.FALSE.equals(decision.evidence().get("model_emitted_native_search_protocol")),"no fabricated model native protocol");
        }
        void revalidate()throws Exception{
            // Declared HOST current-census fixtures. Actual source node values stay
            // exact; only clocks are made current for this isolated state machine.
            NativeActionSnapshotCheck.Snapshot c=at(visual.publication,now+100,null,null),d=at(visual.publication,now+200,null,null);
            attempt.revalidate(c,d,now+250);now+=300;attempt.requireUnclaimedRevalidated(now);
            check(Boolean.FALSE.equals(map(attempt.evidence().get("revalidation")).get("grants_dispatch")),"complete C/D semantic proof alone grants no input");
        }
        void enterAndDrain(boolean drain)throws Exception{
            slot=(ActionExecutionState.Slot)get(HeptaAccessibilityService.class,"actionSlot");
            final long[] clock={attempt.startedElapsed};
            execution=new ActionExecutionState(id("HOST execution "+actual.run),task.taskId,actual.run,actual.frame.observationId,start.auth.sha256,actual.frame.windowId,actual.frame.displayId,actual.frame.generation,attempt.startedElapsed,attempt.deadlineElapsed,()->clock[0]);
            check(slot.acquire(execution),"real shared action slot acquired");
            clock[0]=now;execution.phase("worker_started");attempt.claim(now);execution.enterEffect(false,true);
            clock[0]=++now;execution.effectReturned(Boolean.TRUE); // explicit HOST effect-return port, no Android call
            if(drain){clock[0]=++now;execution.drained();slot.release(execution);clock[0]=++now;check(execution.publish(false,true),"real lifecycle publishes only after physical HOST drain");}
            outcome=new HeptaAccessibilityService.ActionOutcome(true,true,false,"HOST declared effect-return carrier; no Android input")
                    .withAuthorization(new JSONObject().put("callback_lease_current",true).put("callback_cancelled",false))
                    .withActionExecution(new JSONObject(execution.evidence()));
        }
        void accept()throws Exception{
            session.acceptOutcome(attempt,outcome,hash("HOST durable action receipt "+actual.run),++now);
            check(session.navigationEffectRecorded()&&journal.containsKey("native-search-navigation-effect.json"),"real Session accepted drained outcome and wrote effect journal");
        }
        void input()throws Exception{
            input=hostInput(actual.frame,now+100);inputPhone=phoneCarrier(input);
            // Model no longer receives the old HOME references. This is the
            // state that production clearSnapshot/new ordinary observation sets.
            put(service,"current",inputPhone);put(service,"currentGraph",null);put(service,"visualSearchPublication",null);
            task.observed(input);session.navigationObserved(input);now=input.capturedElapsedMs;android.os.SystemClock.set(now);
            check("search_input".equals(task.domain().phase)&&task.domain().editValues.containsValue("AX3000T"),"complete ordinary pixel INPUT reaches real query domain");
            check(Boolean.TRUE.equals(map(task.evidence().get("progress")).get("typed_search_navigation_observed")),"typed navigation progress committed");
        }
        void finishAndQuery()throws Exception{
            service.finishVisualSearch(controller,session,input);
            check(get(service,"nativeSearchSession")==null&&get(task,"searchPlanning")==session,"Service detaches while NativeAppSession retains consumed history");
            no(()->session.requireLive(now));
            Map<String,Object> progress=map(task.evidence().get("progress"));check(Boolean.FALSE.equals(progress.get("typed_search_navigation_pending")),"no stale planning blocker after observed handoff");
            String target=task.domain().editValues.keySet().iterator().next();NativeAppEvidence.Node node=input.byId.get(target);
            ActionDecision query=ActionDecision.parse(new JSONObject().put("action","type").put("package",input.packageName).put("observation_id",input.observationId).put("node_id",target).put("node_label",node.label).put("text","AX3000T").toString(),ActionDecision.IME_ACTION_SCHEMA);
            String run=id("HOST next visual query");start.gate.check(query,run);task.beforeModelAction(2,query,run,now+1);
            check(((Set<?>)get(task,"usedRuns")).containsAll(Arrays.asList(actual.run,run))&&((Number)get(task,"ordinal")).intValue()==2,"next distinct model query reserves successfully without refunding original run");
            check(journal.containsKey("native-app-attempt-02.json"),"real next-query Attempt durably journaled");
            check(!task.domain().resultReady,"navigation and query reservation never imply business result");
        }
    }
    static NativeAppEvidence.Frame hostInput(NativeAppEvidence.Frame old,long at)throws Exception{
        // Explicit synthetic complete HOST toolbar used solely to exercise the
        // real parser and session transition after the real state-machine drain.
        String pkg=old.packageName,view="android.view.ViewGroup",text="android.widget.TextView";
        List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
        nodes.add(node(0,pkg,view,"0","", "",false,false,0,0,old.width,old.height));
        nodes.add(node(1,pkg,view,"0/0",view,"",false,false,0,100,old.width,300));
        nodes.add(node(2,pkg,view,"0/0/0",view,"",true,false,0,130,120,250));
        nodes.add(node(3,pkg,text,"0/0/0/2",view,"搜索",false,false,10,150,100,220));
        nodes.add(new NativeAppEvidence.Node("n4",pkg,"android.widget.EditText","","","搜索商品","0/0/1",view,hash("HOST query field"),"搜索商品",150,130,old.width-200,250,true,false,true,true,false,false,false,false,Collections.<String>emptySet()));
        nodes.add(node(5,pkg,view,"0/0/3",view,"",true,false,old.width-180,130,old.width,250));
        nodes.add(node(6,pkg,text,"0/0/3/1",view,"搜索",false,false,old.width-160,150,old.width-20,220));
        WindowOwnership w=old.profileWindow;
        WindowOwnership fresh=new WindowOwnership(actual.target,w.generation,w.displayId,w.windowId,w.taskId,w.parentTaskId,w.taskTokenId,w.proofId,w.userId,w.userSerial,w.fullUid,at-1,at+9999);
        String observation=id("HOST destination "+at),seed=hash("HOST new pixel carrier "+at);
        return new NativeAppEvidence.Frame(old.taskId,old.ownerSha,old.targetSha,old.authorizationSha,old.selectionSha,observation,pkg,old.generation,seed,seed,seed,hash("HOST persisted observation "+at),hash("HOST completion "+at),old.displayId,old.windowId,old.rotation,old.width,old.height,old.left,old.top,old.right,old.bottom,at,false,true,nodes,1,true,fresh,null);
    }
    static NativeAppEvidence.Node node(int id,String pkg,String cls,String path,String parent,String label,boolean click,boolean edit,int l,int t,int r,int b){
        return new NativeAppEvidence.Node("n"+id,pkg,cls,"",label,"",path,parent,hash("HOST node "+path),label,l,t,r,b,true,false,click,edit,false,false,false,false,Collections.<String>emptySet());
    }
    public static void main(String[] args)throws Exception{
        actual=new XiaomiVisualSearchActual202HostTest.Actual(Paths.get(args[0]));
        DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        org.w3c.dom.NodeList strings=factory.newDocumentBuilder().parse(new File(args[1])).getElementsByTagName("string");
        for(int i=0;i<strings.getLength();i++)if("settings".equals(((org.w3c.dom.Element)strings.item(i)).getAttribute("name")))settings=strings.item(i).getTextContent();
        if(settings==null)throw new AssertionError("actual preferences missing");
        one("full visual reserve C D drained outcome INPUT finish next query lifecycle",()->{H h=new H();h.bind();h.reserve();h.revalidate();h.enterAndDrain(true);h.accept();h.input();h.finishAndQuery();
            Map<String,Object> handoff=h.journal.get("native-search-visual-handoff.json");Map<String,Object> selection=map(handoff.get("selection"));
            check(actual.historySha.equals(selection.get("home_history_sha256"))||actual.historySha.equals(selection.get("source_history_sha256"))||new JSONObject(selection).toString().contains(actual.historySha),"original history fingerprint retained in durable handoff");
            check(new JSONObject(selection).toString().contains(actual.run)&&new JSONObject(selection).toString().contains(actual.frame.screenshotSha),"original model run and PNG remain in evidence");});
        one("source publication different controller refused",()->{H h=new H();no(()->h.publication.requireSelection(new Object(),h.task,h.background,h.visual));check(!((AtomicBoolean)get(h.publication,"consumed")).get(),"failed ownership did not consume source");});
        one("source publication different background refused",()->{H h=new H();BackgroundSession other=allocated(BackgroundSession.class);no(()->h.publication.requireSelection(h.controller,h.task,other,h.visual));});
        one("source current observation replacement refused",()->{H h=new H();put(h.service,"current",phoneCarrier(actual.frame));no(()->h.publication.requireSelection(h.controller,h.task,h.background,h.visual));});
        one("source private cap consumed only once",()->{H h=new H();h.publication.requireSelection(h.controller,h.task,h.background,h.visual);no(()->h.publication.requireSelection(h.controller,h.task,h.background,h.visual));});
        one("same serialized selection cannot impersonate exact visual object",()->{H h=new H();h.bind();NativeVisualSearchIntent other=new NativeVisualSearchIntent(h.visual.domain,h.task.goal,actual.target,actual.action,actual.run,actual.a,actual.b,actual.c,actual.historySha,actual.historyBytes,actual.issued);NativeSearchDecision decision=NativeSearchDecision.fromVisualSelection(other);no(()->h.offer.reserve(decision,actual.run,h.now,h.now+24000));check(((Set<?>)get(h.task,"usedRuns")).isEmpty(),"cross-source decision never spends model run");});
        one("claim without actual complete current C D refused",()->{H h=new H();h.bind();h.reserve();no(()->h.attempt.claim(h.now+1));});
        one("foreign current C D binding and stale clocks refused",()->{H h=new H();h.bind();h.reserve();no(()->h.attempt.revalidate(at(h.visual.publication,h.now+1,"profile_full_uid",10485),at(h.visual.publication,h.now+2,null,null),h.now+3));no(()->h.attempt.revalidate(at(h.visual.publication,h.now-1,null,null),at(h.visual.publication,h.now+2,null,null),h.now+3));h.revalidate();check(true,"prior failures did not fabricate proof");});
        one("same model run cannot reserve twice and claim cannot repeat",()->{H h=new H();h.bind();h.reserve();no(()->h.offer.reserve(NativeSearchDecision.fromVisualSelection(h.visual),actual.run,h.now+1,h.now+24000));h.revalidate();h.attempt.claim(h.now);no(()->h.attempt.claim(h.now+1));});
        one("undrained outcome cannot produce navigation fact",()->{H h=new H();h.bind();h.reserve();h.revalidate();h.enterAndDrain(false);try{no(()->h.accept());check(!h.session.navigationEffectRecorded(),"no outcome accepted before drain");}finally{h.execution.drained();h.slot.release(h.execution);}});
        one("INPUT and finish cannot precede accepted drained outcome",()->{H h=new H();h.bind();h.reserve();h.revalidate();no(()->h.session.navigationObserved(hostInput(actual.frame,h.now+100)));no(()->h.service.finishVisualSearch(h.controller,h.session,actual.frame));});
        one("finish rejects foreign controller and leaves current session",()->{H h=new H();h.bind();h.reserve();h.revalidate();h.enterAndDrain(true);h.accept();h.input();no(()->h.service.finishVisualSearch(allocated(LocalTaskController.class),h.session,h.input));check(get(h.service,"nativeSearchSession")==h.session,"failed finish preserves current session");h.service.finishVisualSearch(h.controller,h.session,h.input);});
        JSONObject result=new JSONObject().put("schema","hepta.xiaomi203.visual-search-lifecycle-host.v1").put("passed",true).put("case_count",cases.size()).put("assertions",assertions).put("cases",cases).put("actual202_source_model_preferences",true).put("original_history_sha256",actual.historySha).put("original_model_run_id",actual.run).put("production_session_and_action_state_executed",true).put("private_publication_constructor_and_consumer_executed",true).put("service_finish_executed",true).put("next_query_attempt_reached",true).put("android_context_node_and_read_IO_carriers",true).put("fresh_C_D_and_INPUT_are_explicit_HOST_fixtures",true).put("android_effect_executed",false).put("failed202_trees_reconstructed",false).put("phone_operations",0).put("business_success",false);
        Files.write(Paths.get(args[2]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
