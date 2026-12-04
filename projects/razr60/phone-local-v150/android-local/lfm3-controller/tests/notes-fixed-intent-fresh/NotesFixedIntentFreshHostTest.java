package org.trillionnium.hepta.local;

import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.graphics.Rect;
import android.os.SystemClock;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.FixedIntentDispatch;
import org.trillionnium.hepta.background.FixedIntentTarget;

/** Saved model/owner/AX inputs, actual Controller/Router/Service/ledger execution.
 * Framework, native inference and broker endpoint are controlled host IO ports.
 * A successful endpoint call here is not a Phone save or a business completion. */
public final class NotesFixedIntentFreshHostTest {
    static final String P=NotesCompletionEvidence.NOTES;
    static final String TASK="1c9224dcdcdc407ab7c668b37028ce04";
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static Path output,fixtureRoot;static JSONObject manifest;static int checks;
    interface Call {void run()throws Exception;}
    interface Mutation {void run(Rig r)throws Exception;}
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static JSONObject json(Path path)throws Exception{return new JSONObject(new String(Files.readAllBytes(path),StandardCharsets.UTF_8));}
    static void record(Path path,Object value)throws Exception{Files.write(path,(new JSONObject((Map<?,?>)value).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));}
    static JSONObject saved(String name)throws Exception{
        JSONObject p=manifest.getJSONObject("files").getJSONObject(name);Path path=fixtureRoot.resolve(p.getString("relative"));
        byte[] b=Files.readAllBytes(path);check(b.length==p.getInt("bytes")&&QualificationScope.hash(b).equals(p.getString("sha256")),"complete unchanged saved bytes "+name);
        return new JSONObject(new String(b,StandardCharsets.UTF_8));
    }
    static Object get(Object o,String name)throws Exception{Class<?> c=o instanceof Class<?>?(Class<?>)o:o.getClass();Field f=c.getDeclaredField(name);f.setAccessible(true);return f.get(o instanceof Class<?>?null:o);}
    static void set(Object o,String name,Object value)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    static Object invoke(Object o,String name,int argc,Object... args)throws Exception{
        Class<?> c=o instanceof Class<?>?(Class<?>)o:o.getClass();
        Method selected=null;
        for(Method m:c.getDeclaredMethods())if(m.getName().equals(name)&&m.getParameterTypes().length==argc){
            if(selected!=null)throw new AssertionError("ambiguous exact production member "+name);selected=m;
        }
        if(selected==null)throw new AssertionError("production member missing "+name);
        selected.setAccessible(true);
        try{return selected.invoke(o instanceof Class<?>?null:o,args);}
        catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;if(t instanceof Error)throw (Error)t;throw e;}
    }
    static void at(long now){SystemClock.offset=now-System.nanoTime()/1000000L;}
    static int[] ints(JSONArray a)throws Exception{return new int[]{((Number)a.get(0)).intValue(),((Number)a.get(1)).intValue(),((Number)a.get(2)).intValue(),((Number)a.get(3)).intValue()};}
    static Rect rect(int[] b){return new Rect(b[0],b[1],b[2],b[3]);}
    static String str(JSONObject o,String k,String fallback)throws Exception{return o.has(k)&&o.get(k)!=JSONObject.NULL?o.getString(k):fallback;}
    static PhoneObservation phone(JSONObject raw,BackgroundSession bg)throws Exception{
        List<PhoneObservation.Node> nodes=new ArrayList<PhoneObservation.Node>();JSONArray array=raw.getJSONArray("nodes");
        for(int i=0;i<array.length();i++){
            JSONObject n=array.getJSONObject(i);
            nodes.add(new PhoneObservation.Node(n.getString("id"),n.getString("package"),str(n,"class_name",""),str(n,"view_id",""),
                str(n,"text",""),str(n,"description",""),rect(ints(n.getJSONArray("bounds"))),
                n.optBoolean("clickable",false),n.optBoolean("editable",false),n.optBoolean("scrollable",false),n.optBoolean("enabled",true),
                n.optBoolean("focused",false),n.optBoolean("password",false),ObservedChildText.notApplicable(),
                ObservedScrollActions.UNKNOWN,ObservedImeEnter.UNKNOWN,str(n,"input_text_sha256",null),false));
        }
        JSONObject w=raw.getJSONObject("window");
        ObservedWindowMetadata window=ObservedWindowMetadata.observed(ints(w.getJSONArray("root_bounds")),w.getString("root_class"),
                w.getInt("type"),w.getInt("display_id"),ints(w.getJSONArray("bounds")),w.getString("title"));
        return new PhoneObservation(raw.getString("observation_id"),raw.getString("package"),raw.getLong("captured_elapsed_ms"),
            raw.getInt("screen_width"),raw.getInt("screen_height"),raw.getInt("rotation"),raw.getInt("window_id"),
            rect(ints(w.getJSONArray("bounds"))),new File("host-saved-input-not-a-current-screenshot"),raw.getString("screen_sha256"),
            raw.getString("observation_state_sha256"),new ObservationState(raw.getString("app_tree_sha256"),raw.getBoolean("ime_visible")?ImeVisibility.VISIBLE:ImeVisibility.HIDDEN),
            window,raw.getBoolean("nodes_truncated"),nodes,bg.generation,bg.selection.initialPackage,bg.selection.allowedPackages,null,bg.selection.json(),bg.ownerSha256);
    }
    static final class Delegate implements LocalInference {
        final LocalRuntimeConfig config;Delegate(LocalRuntimeConfig c){config=c;}
        public LocalRuntimeConfig configuration(){return config;}
        public boolean requiresObservedBinding(){return config.profile.mobi047();}
        public Handle generate(String p,String s,File image,DecisionGrammar g,int n,long t,Callback callback){throw new AssertionError("native worker is not executed by this host mechanism test");}
    }
    static final class Rig implements AutoCloseable {
        final QualificationScopeHostTest.Env env;final HeptaAccessibilityService service;final LocalTaskController controller;
        final LocalRuntimeConfig config;final LocalModelEngine engine;final RuntimeInferenceAdapter router;
        final RuntimeInferenceAdapter.NotesModelBinding runtimeBinding;final BackgroundSession background;
        final QualificationScopeConfig.CompletionInstalledIdentity installed;final TaskAuthorization.Gate authorization;
        final NotesTaskPhaseGuard phase;final NotesTaskPhaseGuard.Projection projection;final NotesTaskPhaseGuard.Domain domain;final FixedIntentTarget target;
        final PhoneObservation before;final ActionDecision action;final JSONObject original;final String owner,run;
        final FixedIntentAttemptGuard attempts;final Path evidence;final long originalQueued,taskDeadline;
        LocalTaskController.NotesCreateFresh permit;ActionDecision dispatchAction;FixedIntentTarget dispatchTarget;String dispatchRun;Runnable journalHook;boolean journalFailure;int journalWrites,readsAtJournal,readsAtEndpoint;
        Rig(int seq)throws Exception{this(seq,null);}
        Rig(int seq,String newOwner)throws Exception{
            SystemClock.offset=0;BackgroundSession.fixedCalls=0;BackgroundSession.effectHook=null;BackgroundSession.policyHook=null;BackgroundSession.effectThrows=false;
            JSONObject raw=saved(String.format("step-%02d-before.json",seq));original=saved(String.format("step-%02d-action.json",seq));
            owner=newOwner==null?saved("owner.json").getString("instruction"):newOwner;run=original.getString("model_run_id");
            check(!original.getBoolean("accepted")&&!original.getBoolean("dispatched")&&original.getBoolean("stale")
                    &&!original.getJSONObject("action_execution").getBoolean("effect_entered"),"original Phone rejection remains false");
            originalQueued=original.getJSONObject("action_execution").getLong("queued_elapsed_ms");taskDeadline=originalQueued+120000;
            at(raw.getLong("captured_elapsed_ms"));env=new QualificationScopeHostTest.Env(false);service=env.service;
            ActivityInfo activity=FixedIntentIntegrationHostTest.install(env,"notes.create",10382);
            PackageInfo info=new PackageInfo();info.packageName=P;info.version=360003421;info.applicationInfo=activity.applicationInfo;
            Path apk=env.dir.resolve("installed/notes.apk");QualificationScopeHostTest.write(apk,QualificationScopeHostTest.bytes("explicit synthetic Notes APK; not phone hash"),0644);
            info.applicationInfo.sourceDir=apk.toString();env.pm.packages.put(P,info);env.pm.labels.put(P,"Moto 笔记");
            config=new LocalRuntimeConfig(ModelProfile.named("minicpm47-35b-a3b-mobi047"),"npu",8192,4);
            QualificationScopeHostTest.write(env.dir.resolve("model/runtime-config.json"),
                QualificationScopeHostTest.bytes("{\"schema\":\"hepta.local-runtime.v2\",\"model_profile\":\"minicpm47-35b-a3b-mobi047\",\"compute\":\"npu\",\"context_tokens\":8192,\"threads\":4}"),0600);
            engine=new LocalModelEngine(env.dir.resolve("model/host-unused.gguf").toFile(),config);
            router=new RuntimeInferenceAdapter(engine,c->new Delegate(c));router.beginTask(TASK);runtimeBinding=router.bindNotesModel(TASK,config);
            controller=new LocalTaskController(service,router);service.ownedController=controller;service.testInference=router;
            set(controller,"running",Boolean.TRUE);set(controller,"currentTaskId",TASK);
            check(service.acquireTask(TASK,()->{}),"original task lease acquired");
            QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(service);
            QualificationScopeConfig.Bound bound=QualificationScopeConfig.capture(service,TASK,null,config,root);
            bound.requireReady();service.bindQualificationScope(TASK,bound);
            BackgroundTaskTarget selected=BackgroundTaskTarget.resolveExplicitSelection(owner,P,Collections.singleton(P));
            BackgroundSession.Selection selection=new BackgroundSession.Selection(selected,false,true);
            TaskAuthorization parsed=TaskAuthorization.parse(owner).forExecutionSelection(selection);
            service.bindTaskAuthorization(TASK,parsed);authorization=service.taskAuthorization;
            phase=service.notesTaskPhaseFor(TASK,authorization);
            BackgroundSession.controllerDisplay=raw.getJSONObject("window").getInt("display_id");
            background=new BackgroundSession(service,TASK,owner,selection,root);
            set(background,"generation",raw.getJSONObject("background_session").getString("generation"));
            background.leaseDeadline=taskDeadline;service.prepare(P);service.bindBackgroundSession(TASK,background);
            service.root.windowId=raw.getInt("window_id");service.root.window.id=service.root.windowId;service.root.window.display=background.displayId();
            service.root.bounds=rect(ints(raw.getJSONObject("window").getJSONArray("root_bounds")));
            before=phone(raw,background);service.current=before;set(service,"currentGraph",invoke(service,"readGraph",0));service.freshGraphReads=0;
            JSONObject originalAction=new JSONObject(original.getJSONObject("action").toString());
            if(newOwner!=null)originalAction.put("text",phase.contract.body);
            action=ActionDecision.parse(originalAction.toString(),ActionDecision.FIXED_INTENT_ACTION_SCHEMA);dispatchAction=action;dispatchRun=run;
            target=FixedIntentDispatch.inspect(service,android.os.Process.myUid(),"notes.create");dispatchTarget=target;
            installed=QualificationScopeConfig.CompletionInstalledIdentity.captureNotes(service);
            TaskCompletionGate completion=new TaskCompletionGate(TASK,owner,parsed,selection);
            completion.bindInstalled(new NotesCompletionEvidence.Installed(P,installed.uid,installed.apkHashes));
            NotesCompletionEvidence.Frame frame=(NotesCompletionEvidence.Frame)invoke(LocalTaskController.class,"completionFrame",1,before);
            completion.observed(frame);
            projection=phase.prepare(completion,frame);
            Map<String,FixedIntentTarget> fixed=projection.fixedTargets(Collections.singletonMap("notes.create",target));
            check(fixed.containsKey("notes.create"),"original actual Notes phase offers create");
            domain=projection.bind(Collections.<String>emptySet(),Collections.<String>emptySet(),Collections.<String>emptySet(),fixed);phase.publish(domain);
            evidence=Files.createDirectory(env.dir.resolve("notes-action-journal"));
            attempts=new FixedIntentAttemptGuard(TASK,a->{
                journalWrites++;readsAtJournal=service.freshGraphReads;
                if(journalFailure)throw new java.io.IOException("host journal failure");
                invoke(LocalTaskController.class,"record",3,evidence.toFile(),String.format("fixed-intent-%02d-attempt.json",a.ordinal),new JSONObject(a.journal()));
                if(journalHook!=null)journalHook.run();
            });
            service.bindFixedIntentAttempts(TASK,attempts);
            BackgroundSession.effectHook=()->{readsAtEndpoint=service.freshGraphReads;};
            permit=(LocalTaskController.NotesCreateFresh)invoke(controller,"notesCreateFresh",13,TASK,before,action,target,authorization,run,phase,domain,installed,background,config,runtimeBinding,taskDeadline);
            check(permit!=null,"private original personal Notes permit issued");
            at(originalQueued);
        }
        LocalTaskController.NotesCreateFresh permitFor(ActionDecision selected)throws Exception{return (LocalTaskController.NotesCreateFresh)invoke(controller,"notesCreateFresh",13,TASK,before,selected,target,authorization,run,phase,domain,installed,background,config,runtimeBinding,taskDeadline);}
        HeptaAccessibilityService.ActionOutcome run(boolean fresh)throws Exception{return run(fresh,dispatchAction,dispatchTarget,dispatchRun);}
        HeptaAccessibilityService.ActionOutcome run(boolean fresh,ActionDecision chosen,FixedIntentTarget chosenTarget,String chosenRun)throws Exception{
            ObservedTargetLabels labels=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,before.id,P,Collections.<String,String>emptyMap());
            return (HeptaAccessibilityService.ActionOutcome)invoke(controller,"awaitAction",9,TASK,before,chosen,labels,chosenTarget,authorization,chosenRun,taskDeadline,fresh?permit:null);
        }
        void closeCleanly()throws Exception{
            service.graphHook=null;BackgroundSession.policyHook=null;BackgroundSession.effectHook=null;service.awaitWorkers();
            set(controller,"running",Boolean.FALSE);set(controller,"activeInference",null);background.close();router.endTask();controller.close();service.releaseTask(TASK);
            SystemClock.offset=0;BackgroundSession.controllerDisplay=-1;env.close();
        }
        public void close(){try{closeCleanly();}catch(Exception e){throw new IllegalStateException("host rig cleanup failed",e);}}
    }
    static Map<String,Object> row(String name){Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("name",name);m.put("host_only",true);m.put("passed",true);cases.add(m);return m;}
    static void oldRefusal(int seq)throws Exception{try(Rig r=new Rig(seq)){
        HeptaAccessibilityService.ActionOutcome o=r.run(false);
        check(!o.accepted&&!o.dispatched&&o.stale&&o.detail.contains("观察已过期"),"original no-permit route still refuses stale observation: "+o.detail+" / "+o.accepted+"/"+o.dispatched+"/"+o.stale+" / "+o.actionExecution);
        check(BackgroundSession.fixedCalls==0&&r.journalWrites==0&&r.service.freshGraphReads==0,"no-permit stale rejection is before fresh graph/journal/effect");
        row("saved_seq"+seq+"_original90s_refusal_retained");
    }}
    static void positive(int seq)throws Exception{try(Rig r=new Rig(seq)){
        HeptaAccessibilityService.ActionOutcome o=r.run(true);
        check(o.accepted&&o.dispatched&&!o.stale,"fresh fixed-intent must reach endpoint: "+o.detail);
        check(BackgroundSession.fixedCalls==1&&r.journalWrites==1&&r.readsAtJournal==1&&r.readsAtEndpoint==2,"two actual original graph reads surround original durable journal");
        JSONObject e=o.actionExecution,n=e.getJSONObject("notes_create_fresh_dispatch");
        check(e.getBoolean("effect_entered")&&e.getBoolean("worker_drained")&&e.getBoolean("callback_published"),"actual serial work exits and callback is drained");
        check(e.getLong("deadline_elapsed_ms")-e.getLong("queued_elapsed_ms")<=8000,"original 8-second ActionWork limit");
        check(n.getString("original_observation_id").equals(r.before.id)&&n.getLong("original_captured_elapsed_ms")==r.before.capturedElapsedMillis
                &&n.getLong("original_age_at_queue_ms")>=r.originalQueued-r.before.capturedElapsedMillis,"old model observation and slow age remain truthful");
        check(!n.getBoolean("original_observation_replaced")&&!n.getBoolean("old_nodes_reused")&&n.getInt("fresh_read_count")==2,"no old-node or fake observation replacement");
        check(!o.fixedIntent.getBoolean("saved_or_search_results_verified"),"fixed intent endpoint is not saved-business proof");
        Map<String,Object> row=row("saved_seq"+seq+"_fresh_original_controller_service_dispatch");row.put("receipt",o.actionExecution.toString());row.put("fixed_intent",o.fixedIntent.toString());
    }}

    static void denied(String name,Mutation mutation)throws Exception{try(Rig r=new Rig(1)){
        mutation.run(r);String error=null;HeptaAccessibilityService.ActionOutcome reply=null;
        try{reply=r.run(true);}catch(Exception expected){error=expected.getClass().getName()+": "+expected.getMessage();}
        r.service.awaitWorkers();
        check(reply==null||!reply.accepted,"mutated authority must not accept: "+name);
        check(BackgroundSession.fixedCalls==0&&r.service.effects()==0,"mutated authority must not enter any endpoint: "+name);
        if(reply!=null&&reply.actionExecution!=null)check(!reply.actionExecution.getBoolean("effect_entered")&&reply.actionExecution.getBoolean("worker_drained"),"refused actual action drained without effect");
        Map<String,Object> row=row(name);row.put("detail",reply==null?error:reply.detail);row.put("journal_writes",r.journalWrites);
        if(reply!=null&&reply.actionExecution!=null)row.put("receipt",reply.actionExecution.toString());
    }}
    static ActionDecision changed(Rig r,String key,Object value)throws Exception{
        JSONObject v=new JSONObject(r.original.getJSONObject("action").toString());v.put(key,value);
        return ActionDecision.parse(v.toString(),ActionDecision.FIXED_INTENT_ACTION_SCHEMA);
    }
    static void negativeCases()throws Exception{
        denied("original_owner_literal_cannot_change",r->{r.dispatchAction=changed(r,"text",r.action.text+" altered");r.permit=r.permitFor(r.dispatchAction);});
        denied("same_value_different_decision_cannot_borrow_capability",r->r.dispatchAction=changed(r,"reason","another model decision object"));
        denied("foreign_model_run_cannot_borrow_capability",r->r.dispatchRun="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        denied("controller_task_changed",r->set(r.controller,"currentTaskId","bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"));
        denied("current_observation_object_replaced",r->r.service.current=null);
        denied("foreign_controller_cannot_use_private_capability",r->r.service.ownedController=new LocalTaskController(r.service,r.router));
        denied("active_native_request_prevents_effect",r->set(r.controller,"activeInference",(LocalInference.Handle)()->{}));
        denied("cancelled_before_action",r->((AtomicBoolean)get(r.controller,"cancelled")).set(true));
        denied("runtime_generation_changed_same_configuration",r->r.engine.runtime=new LocalModelEngine(r.env.dir.resolve("model/host-unused.gguf").toFile(),r.config).runtime);
        denied("reserved_runtime_retired",r->r.router.endTask(TASK));
        denied("runtime_source_bytes_changed_valid_json",r->{
            Path p=r.env.dir.resolve("model/runtime-config.json");byte[] old=Files.readAllBytes(p);byte[] next=java.util.Arrays.copyOf(old,old.length+1);next[old.length]=(byte)'\n';Files.write(p,next);
        });
        denied("installed_full_uid_changed",r->r.env.pm.packages.get(P).applicationInfo.uid=10383);
        denied("installed_version_changed",r->r.env.pm.packages.get(P).version++);
        denied("installed_apk_replaced_same_bytes",r->{
            Path p=Paths.get(r.env.pm.packages.get(P).applicationInfo.sourceDir);byte[] b=Files.readAllBytes(p);Path replacement=p.resolveSibling("notes-replacement.apk");QualificationScopeHostTest.write(replacement,b,0644);Files.move(replacement,p,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        });
        denied("fixed_target_object_replaced",r->r.dispatchTarget=new FixedIntentTarget("notes.create","Moto 笔记",10382,null));
        denied("original_notes_domain_replaced",r->r.phase.publish(r.projection.bind(Collections.<String>emptySet(),Collections.<String>emptySet(),Collections.<String>emptySet(),Collections.singletonMap("notes.create",r.target))));
        denied("original_notes_phase_retired",r->r.phase.retire());
        denied("owned_display_lease_expired",r->r.background.leaseDeadline=SystemClock.elapsedRealtime());
        denied("actual_root_missing",r->r.service.root=null);
        denied("same_app_window_replaced_before_first_read",r->{r.service.root.windowId++;r.service.root.window.id++;});
        denied("window_changed_after_durable_attempt",r->r.journalHook=()->{r.service.root.windowId++;r.service.root.window.id++;});
        denied("display_changed_after_durable_attempt",r->r.journalHook=()->r.service.root.window.display=0);
        denied("generation_changed_after_durable_attempt",r->r.journalHook=()->{try{set(r.background,"generation","aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");}catch(Exception e){throw new IllegalStateException(e);}});
        denied("fresh_graph_missing_actual_read_clocks",r->r.service.missingGraphTimes=true);
        denied("owner_phase_retired_after_durable_attempt",r->r.journalHook=r.phase::retire);
        denied("journal_failure_keeps_attempt_consumed",r->r.journalFailure=true);
        denied("cancel_at_original_before_effect_policy",r->BackgroundSession.policyHook=()->{try{((AtomicBoolean)get(r.controller,"cancelled")).set(true);}catch(Exception e){throw new IllegalStateException(e);}});
        denied("original_8s_deadline_not_extended_by_fresh_graph",r->r.service.graphHook=()->SystemClock.offset+=8001);
        denied("original_task_absolute_deadline_not_extended",r->at(r.taskDeadline+1));
    }
    static void exactOnceAndUnknown()throws Exception{
        try(Rig r=new Rig(1)){
            HeptaAccessibilityService.ActionOutcome first=r.run(true);check(first.accepted&&BackgroundSession.fixedCalls==1,"first actual host endpoint");
            HeptaAccessibilityService.ActionOutcome second=r.run(true);check(!second.accepted&&BackgroundSession.fixedCalls==1,"same tool cannot be replayed by fresh binding");
            check(!r.attempts.available("notes.create")&&r.journalWrites==1,"one original durable attempt remains consumed");row("same_capability_cannot_rearm_once_only_tool");
        }
        try(Rig r=new Rig(1)){
            BackgroundSession.effectThrows=true;HeptaAccessibilityService.ActionOutcome first=r.run(true);
            check(!first.accepted&&first.dispatched&&BackgroundSession.fixedCalls==1,"unknown endpoint reply preserves actual effect entry");
            check(first.actionExecution.getBoolean("effect_entered")&&first.actionExecution.getBoolean("worker_drained"),"unknown effect still physically drained");
            BackgroundSession.effectThrows=false;HeptaAccessibilityService.ActionOutcome again=r.run(true);
            check(!again.accepted&&BackgroundSession.fixedCalls==1&&!r.attempts.available("notes.create"),"unknown cannot retry through a fresh observation admission");
            row("unknown_broker_reply_is_never_rearmed");
        }
    }
    static void originalSlotWhileCancelled()throws Exception{try(Rig r=new Rig(1)){
        CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);final Throwable[] error=new Throwable[1];
        r.service.graphHook=()->{entered.countDown();try{if(!release.await(5,TimeUnit.SECONDS))throw new AssertionError("host release timeout");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}};
        Thread waiter=new Thread(()->{try{r.run(true);}catch(Throwable value){error[0]=value;}},"notes-fresh-original-await");waiter.start();
        check(entered.await(5,TimeUnit.SECONDS),"actual worker entered original read port");
        ((AtomicBoolean)get(r.controller,"cancelled")).set(true);r.service.retireActionWork(TASK,"cancelled");
        ActionExecutionState.Slot slot=(ActionExecutionState.Slot)get(HeptaAccessibilityService.class,"actionSlot");
        check(slot.pending()&&r.service.actionWorkPending(),"logical cancel must retain actual global worker slot");
        long now=SystemClock.elapsedRealtime();ActionExecutionState foreign=new ActionExecutionState("eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee",TASK,r.run,r.before.id,r.authorization.authorization.sha256,
            r.before.windowId,r.background.displayId(),r.background.generation,now,now+8000,SystemClock::elapsedRealtime);
        check(!slot.acquire(foreign),"second operation cannot acquire pending slot");
        release.countDown();waiter.join(5000);check(!waiter.isAlive(),"original await exits after actual worker drain");
        r.service.graphHook=null;r.service.awaitWorkers();check(!slot.pending()&&!r.service.actionWorkPending(),"only actual drained worker releases slot");
        check(BackgroundSession.fixedCalls==0,"cancelled blocked read cannot dispatch");
        Map<String,Object> row=row("cancel_does_not_release_slot_before_worker_drains");row.put("await_error",error[0]==null?null:error[0].getClass().getName());
    }}
    static void newOwnerStillLiteral()throws Exception{
        String owner="在Moto笔记中新建并保存一条笔记，正文为“新一轮主机边界 N082 不借用旧笔记正文”，然后从列表重新打开并核对正文。";
        try(Rig r=new Rig(1,owner)){
            HeptaAccessibilityService.ActionOutcome o=r.run(true);
            check(o.accepted&&o.dispatched&&BackgroundSession.fixedCalls==1,"new exact supported owner literal is not hardcoded to old N076");
            check(r.phase.contract.body.equals(r.action.text)&&!r.action.text.equals(r.original.getJSONObject("action").getString("text")),"new body is a new synthetic owner, not relabelled old phone proof");
            row("new_exact_owner_not_hardcoded_to_saved_N076");
        }
    }


    /** Full public Controller.start/runTask entry: no private task flags or manual beginTask. */
    static void fullControllerStart(boolean oldOrderExpected)throws Exception{
        SystemClock.offset=0;BackgroundSession.controllerDisplay=-1;BackgroundSession.fixedCalls=0;
        try(QualificationScopeHostTest.Env e=new QualificationScopeHostTest.Env(false)){
            String owner=saved("owner.json").getString("instruction");
            ActivityInfo activity=FixedIntentIntegrationHostTest.install(e,"notes.create",10382);
            PackageInfo info=new PackageInfo();info.packageName=P;info.version=360003421;info.applicationInfo=activity.applicationInfo;
            Path apk=e.dir.resolve("installed/start-notes.apk");
            QualificationScopeHostTest.write(apk,QualificationScopeHostTest.bytes("synthetic startup Notes APK"),0644);
            info.applicationInfo.sourceDir=apk.toString();e.pm.packages.put(P,info);e.pm.labels.put(P,"Moto 笔记");
            e.service.prepare(P);
            LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.LFM3,"npu",8192,4);
            QualificationScopeHostTest.write(e.dir.resolve("model/runtime-config.json"),
                QualificationScopeHostTest.bytes(new JSONObject().put("schema","hepta.local-runtime.v2").put("model_profile",config.profile.id).put("compute","npu").put("context_tokens",8192).put("threads",4).toString()),0600);
            LocalModelEngine engine=new LocalModelEngine(e.dir.resolve("model/unused.gguf").toFile(),config);
            final RuntimeInferenceAdapter[] router=new RuntimeInferenceAdapter[1];
            final String[] begun={null},callbackFailure={null};final int[] generated={0},bindings={0};
            router[0]=new RuntimeInferenceAdapter(engine,c->new LocalInference(){
                public LocalRuntimeConfig configuration(){return c;}
                public void beginTask(String task){begun[0]=task;}
                public Handle generate(String prompt,String system,File image,DecisionGrammar grammar,int maximum,long timeout,Callback callback){
                    generated[0]++;
                    try{
                        check(begun[0]!=null,"original beginTask ran before first request");
                        router[0].bindNotesModel(begun[0],c).requireCurrent(begun[0],c);bindings[0]++;
                        check(grammar.fixedIntentTargets.containsKey("notes.create"),"full initial phase still offers exact Notes fixed intent");
                    }catch(Exception bad){callbackFailure[0]=bad.toString();}
                    callback.onFailure("host-start-chain-reached-no-native-or-effect",true);return ()->{};
                }
            });
            LocalTaskController controller=new LocalTaskController(e.service,router[0]);
            e.controller=controller;e.service.ownedController=controller;e.service.testInference=router[0];
            final LocalTaskController.TaskResult[] result={null};CountDownLatch done=new CountDownLatch(1);
            check(controller.start(owner,null,new LocalTaskController.Listener(){
                public void onState(String state){}
                public void onFinished(LocalTaskController.TaskResult terminal){result[0]=terminal;done.countDown();}
            }),"public Controller.start admitted");
            check(done.await(10,TimeUnit.SECONDS),"full startup terminal returned");
            check(result[0]!=null&&result[0].cleanupKnown&&!result[0].modelReportedSuccess,"startup bridge is not a business success");
            JSONObject terminal=json(result[0].evidenceDirectory.toPath().resolve("result.json"));
            if(oldOrderExpected){
                check(begun[0]==null&&generated[0]==0&&bindings[0]==0,"r2 actually refuses before original beginTask");
                check(terminal.toString().contains("no current task owns the captured runtime generation"),"old failure is exact missing reservation");
            }else{
                check(begun[0]!=null&&generated[0]==1&&bindings[0]==1,"real startup reserved and retained exact runtime before binding/request");
                check(callbackFailure[0]==null,"same actual runtime source bytes accepted: "+callbackFailure[0]);
                check(terminal.toString().contains("host-start-chain-reached-no-native-or-effect"),"original controller records intentional host inference stop");
            }
            check(e.service.effects()==0&&BackgroundSession.fixedCalls==0,"startup check dispatches no action or phone endpoint");
            Map<String,Object> r=row(oldOrderExpected?"r2_original_start_order_reproduces_no_reserved_runtime":"public_controller_start_reserves_before_notes_runtime_binding");
            r.put("delegate_begin_task",begun[0]);r.put("requests",generated[0]);r.put("runtime_rechecks",bindings[0]);
            r.put("terminal_raw_json",terminal.toString());r.put("native_inference",false);r.put("background_or_phone_execution",false);
        }finally{SystemClock.offset=0;}
    }

    public static void main(String[] args)throws Exception{
        output=Paths.get(args[0]);Files.createDirectory(output);QualificationScopeHostTest.output=output;
        Path mf=Paths.get(args[1]);fixtureRoot=mf.getParent();manifest=json(mf);
        if(args.length==3&&"--old-start-order".equals(args[2]))fullControllerStart(true);
        else {oldRefusal(1);oldRefusal(2);positive(1);positive(2);negativeCases();exactOnceAndUnknown();originalSlotWhileCancelled();newOwnerStillLiteral();fullControllerStart(false);}
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.notes-fresh-mechanism-cases.v1");out.put("passed",true);out.put("case_count",cases.size());out.put("assertions",checks);out.put("cases",cases);
        out.put("native_inference",false);out.put("phone_operations",0);out.put("business_success",false);record(output.resolve("RESULT.json"),out);
        System.out.println("PASS "+cases.size()+" cases "+checks+" checks");
    }
}
