package org.trillionnium.hepta.local;

import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.xml.parsers.DocumentBuilderFactory;
import org.json.*;

/** The complete actual204 receipt, settings, OWNER, clocks and prompt are replayed
 * through the production parser, Session, Offer, grammar and private awaitModel.
 * Only elapsed clock, Android BackgroundSession carrier, installed verifier and
 * inference callback are HOST ports. No real Android policy read, NPU or input is
 * claimed. The carrier deliberately has no publicOwnGroupScope; that independent
 * Android/broker current-policy boundary is outside this regression's coverage. */
public final class NativeSearchAwaitModelActual204HostTest {
    static Path originals;static Map<String,Object> owner,published,chain,binding,promptRecord;
    static byte[] receipt;static String settings,prompt,instruction;static LocalRuntimeConfig runtime;
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work{void run()throws Exception;}
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void one(String name,Work work)throws Exception{int n=assertions;work.run();Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);r.put("passed",true);r.put("assertions",assertions-n);cases.add(r);}
    static Map<String,Object> map(Object o){return (Map<String,Object>)o;}
    static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static String s(Map<String,Object> m,String k){return (String)m.get(k);}
    static Object value(Object o)throws Exception{
        if(o==JSONObject.NULL)return null;
        if(o instanceof JSONObject){Map<String,Object> m=new LinkedHashMap<String,Object>();JSONObject j=(JSONObject)o;for(Iterator<String> i=j.keys();i.hasNext();){String k=i.next();m.put(k,value(j.get(k)));}return m;}
        if(o instanceof JSONArray){List<Object> l=new ArrayList<Object>();JSONArray a=(JSONArray)o;for(int i=0;i<a.length();i++)l.add(value(a.get(i)));return l;}
        return o;
    }
    static Map<String,Object> read(String leaf)throws Exception{return map(value(new JSONObject(new String(Files.readAllBytes(originals.resolve(leaf)),StandardCharsets.UTF_8))));}
    static Field field(Class<?> c,String name)throws Exception{for(Class<?> t=c;t!=null;t=t.getSuperclass())try{Field f=t.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(name);}
    static void put(Object o,String name,Object v)throws Exception{field(o.getClass(),name).set(o,v);}
    static Object get(Object o,String name)throws Exception{return field(o.getClass(),name).get(o);}
    static <T>T allocate(Class<T> c)throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);return (T)u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);}
    static String hash(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte x:java.security.MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return s.toString();}
    static Throwable refusal(Work work)throws Exception{try{work.run();}catch(IllegalStateException|IllegalArgumentException expected){return expected;}throw new AssertionError("production method unexpectedly accepted");}
    static final class Inference implements LocalInference {
        int calls,cancels;DecisionGrammar expected;TaskAuthorization.Gate gate;
        public LocalRuntimeConfig configuration(){return runtime;}
        public Handle generate(String p,String system,File image,DecisionGrammar grammar,int maximum,long timeout,Callback callback){throw new AssertionError("controller must use its observed adapter method");}
        public Handle generateObserved(String p,String system,CurrentFrame frame,DecisionGrammar grammar,int maximum,long timeout,Callback callback){
            calls++;check(p.equals(prompt),"unaltered actual prompt reaches adapter");
            check(frame==null,"typed AX planning does not invent a visual frame");
            check(grammar==expected&&grammar.authorization.belongsTo(gate),"same actual Offer grammar and Gate reach adapter");
            check(NativeSearchDecision.SCHEMA.equals(grammar.schema)&&grammar.sha256.equals(promptRecord.get("grammar_sha256")),"actual recorded grammar hash unchanged");
            try{Field f=LocalTaskController.class.getDeclaredField("NATIVE_SEARCH_SYSTEM");f.setAccessible(true);check(system.equals(f.get(null)),"dedicated planning system stays bound");}catch(Exception e){throw new AssertionError(e);}
            check(maximum==LocalRuntimeConfig.GENERATION_TOKENS&&timeout>0&&timeout<=55000L,"original token and request timeout bounds");
            callback.onSuccess("HOST callback only; no model inference or action",NativeAppEvidence.hash("HOST explicit inference callback").substring(0,32));
            return ()->{cancels++;};
        }
    }
    static final class H {
        final BackgroundTaskTarget target;final BackgroundSession.Selection selection;final TaskAuthorization auth;final TaskAuthorization.Gate gate;
        final NativeAppSession task;final BackgroundSession background;final LocalTaskController controller;final NativeSearchSession session;
        final NativeSearchPlanning planning;final NativeSearchSession.Offer offer;final DecisionGrammar grammar;final Inference inference=new Inference();
        final Map<String,Map<String,Object>> journal=new LinkedHashMap<String,Map<String,Object>>();final long now;
        H()throws Exception{
            Map<String,Object> targetRecord=map(map(owner.get("task_authorization")).get("execution_target")),auto=map(targetRecord.get("automatic_target_resolution"));
            BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(settings);
            check(saved.sha256.equals(auto.get("saved_target_list_sha256")),"complete original preference snapshot revalidated");
            TaskAuthorization parsed=TaskAuthorization.parse(instruction);BackgroundAutoTargetResolver.Resolution resolved=BackgroundAutoTargetResolver.resolve(instruction,saved,parsed);
            target=BackgroundTaskTarget.resolveAutomaticSelection(instruction,resolved.confirm(resolved.choose(s(auto,"selected_instance")),s(auto,"start_nonce"),s(auto,"actual_runtime_generation_id"),s(auto,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);auth=parsed.forExecutionSelection(selection);gate=auth.bind(s(binding,"task_id"));
            check(target.targetSha256.equals(binding.get("target_sha256"))&&auth.sha256.equals(binding.get("authorization_sha256"))&&NativeAppObservation.selectionSha(selection).equals(binding.get("selection_sha256")),"exact actual target, OWNER authorization and selection fingerprints");
            check(target.profileTarget.sha256.equals(binding.get("profile_target_sha256")),"actual installed managed target identity");
            task=new NativeAppSession(gate.taskId,gate,selection,new NativeAppEvidence.Installed(target.profileTarget),s(binding,"selection_sha256"),s(binding,"background_generation"),(int)n(binding,"display_id"),()->{},(leaf,v)->{if(journal.put(leaf,NativeAppEvidence.immutableMap(v))!=null)throw new IllegalStateException("HOST journal duplicate");});
            background=allocate(BackgroundSession.class);put(background,"taskId",task.taskId);put(background,"generation",task.generation);put(background,"selection",selection);put(background,"displayId",task.displayId);put(background,"ownerSha256",auth.instructionSha256);
            check(!background.usesExperimentalPublicOwnGroup(),"explicit HOST transport carrier, no simulated Android policy-read success");
            controller=allocate(LocalTaskController.class);put(controller,"cancelled",new AtomicBoolean());put(controller,"handleLock",new Object());put(controller,"inference",inference);put(controller,"activeNativeTask",task);put(controller,"activeNativeBackground",background);
            session=new NativeSearchSession(controller,task,background,n(chain,"started_elapsed_ms"),n(chain,"original_task_deadline_elapsed_ms"));put(controller,"activeNativeSearch",session);
            check(session.chainDeadlineElapsed==n(chain,"chain_deadline_elapsed_ms")&&NativeSearchPlanning.equal(session.binding(),binding),"real Session reconstructs exact original binding and deadline");
            NativeSearchPlanning parsedPlanning=NativeSearchPlanning.fromSealedBytes(receipt,s(published,"receipt_sha256"),session.binding(),n(published,"persisted_elapsed_ms"));
            Map<String,Object> publication=map(published.get("publication")),w=map(publication.get("worker_window_check"));
            planning=parsedPlanning.published(n(publication,"published_elapsed_ms"),NativeSearchPlanning.EventMark.read(map(publication.get("watermark"))),new NativeSearchPlanning.WindowCheck(map(w.get("window_facts")),n(w,"started_elapsed_ms"),n(w,"completed_elapsed_ms"),NativeSearchPlanning.EventMark.read(map(w.get("before"))),NativeSearchPlanning.EventMark.read(map(w.get("after")))));
            check(NativeSearchPlanning.equal(planning.evidence(),published),"full production publication exactly reproduces actual204 evidence without restamping");
            now=n(publication,"published_elapsed_ms")+1;android.os.SystemClock.set(now);offer=session.offer(planning,now);grammar=offer.grammar();inference.expected=grammar;inference.gate=gate;
            check(grammar.sha256.equals(promptRecord.get("grammar_sha256")),"production Offer rebuilds recorded actual grammar");
            check(get(task,"current")==null&&get(task,"searchPlanning")==session,"search planning deliberately has no ordinary domain");
            check(NativeSearchPlanning.equal(map(new JSONObject(prompt).get("planning") instanceof JSONObject?value(new JSONObject(prompt).get("planning")):new JSONObject(prompt).get("planning")),offer.promptEvidence()),"actual prompt planning view equals current Offer view");
        }
        Object invoke(DecisionGrammar use,BackgroundSession bg,long deadline,PhoneObservation before,boolean nativeApp)throws Exception{
            Method m=LocalTaskController.class.getDeclaredMethod("awaitModel",String.class,DecisionGrammar.class,long.class,PhoneObservation.class,String.class,TaskAuthorization.Gate.class,BackgroundSession.class,boolean.class);m.setAccessible(true);
            try{return m.invoke(controller,prompt,use,deadline,before,instruction,gate,bg,nativeApp);}catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;if(t instanceof Error)throw (Error)t;throw e;}
        }
        Object invoke()throws Exception{return invoke(grammar,background,session.chainDeadlineElapsed,null,true);}
        void noCall(String expected,Work w)throws Exception{Throwable t=refusal(w);check(t.getMessage()!=null&&t.getMessage().contains(expected),"expected production rejection: "+expected+"; got "+t);check(inference.calls==0,"rejection precedes inference");}
    }
    static void modal()throws Exception{
        H h=new H();NativeAppDomain domain=allocate(NativeAppDomain.class);put(domain,"visualCloseClickIds",Collections.singleton("HOST declared image-modal candidate"));put(h.task,"current",domain);put(h.task,"searchPlanning",null);put(h.controller,"activeNativeSearch",null);put(h.grammar,"schema",ActionDecision.IME_ACTION_SCHEMA);
        h.noCall("图片关闭候选缺少当前后台画面",()->h.invoke());
    }
    public static void main(String[] args)throws Exception{
        String mode=args[0];check("baseline204".equals(mode)||"candidate207".equals(mode),"explicit baseline/candidate mode");originals=Paths.get(args[1]);Path output=Paths.get(args[2]);
        owner=read("owner.json");published=read("step-01-before.json");chain=read("native-search-chain.json");binding=map(published.get("binding"));promptRecord=read("step-01-native-search-prompt.json");prompt=s(promptRecord,"prompt");instruction=s(owner,"instruction");
        receipt=Files.readAllBytes(originals.resolve("077478433b8b4f839fed0536782107c3-native-search-planning.json"));check(hash(receipt).equals("028f3a69459e7d843251948521767040d8217363eda0658db6cdeb21a5508334"),"exact actual204 complete private receipt");
        org.w3c.dom.NodeList nodes=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(originals.resolve("automatic-preferences.xml").toFile()).getElementsByTagName("string");for(int i=0;i<nodes.getLength();i++)if("settings".equals(((org.w3c.dom.Element)nodes.item(i)).getAttribute("name")))settings=nodes.item(i).getTextContent();check(settings!=null,"original preference value available");
        runtime=LocalRuntimeConfig.fromFields(read("runtime-config.json"));check(runtime.profile==ModelProfile.QWEN35_4B&&"npu".equals(runtime.compute),"actual Qwen NPU runtime identity");
        if("baseline204".equals(mode))one("actual204_no_ordinary_domain_reproduces_original_failure",()->{H h=new H();h.noCall("current native observation missing",()->h.invoke());});
        else{
            one("actual204_complete_search_chain_reaches_bound_inference",()->{H h=new H();Object answer=h.invoke();check(h.inference.calls==1&&h.inference.cancels==0,"one completed HOST inference callback");check("HOST callback only; no model inference or action".equals(get(answer,"text")),"real awaitModel returns the adapter callback");check(get(h.controller,"activeInference")==null&&get(h.task,"current")==null,"handle drained without inventing an ordinary observation");check(get(h.session,"attempted")==null&&!h.session.navigationEffectRecorded(),"no tool/action authority consumed");});
            one("missing_actual_search_session_rejected",()->{H h=new H();put(h.controller,"activeNativeSearch",null);h.noCall("搜索模型必须使用同一实际 Session",()->h.invoke());});
            one("foreign_background_object_rejected",()->{H h=new H();h.noCall("搜索模型必须使用同一实际 Session",()->h.invoke(h.grammar,allocate(BackgroundSession.class),h.session.chainDeadlineElapsed,null,true));});
            one("changed_chain_deadline_rejected",()->{H h=new H();h.noCall("搜索模型必须使用同一实际 Session",()->h.invoke(h.grammar,h.background,h.session.chainDeadlineElapsed+1,null,true));});
            one("wrong_observation_grammar_rejected",()->{H h=new H();put(h.grammar,"observationId",NativeAppEvidence.hash("HOST foreign observation").substring(0,32));h.noCall("actual current search Offer grammar required",()->h.invoke());});
            one("foreign_gate_grammar_rejected",()->{H h=new H();put(h.grammar,"authorization",h.auth.bind(NativeAppEvidence.hash("HOST foreign task").substring(0,32)).frame());h.noCall("grammar must use the current actual Gate frame",()->h.invoke());});
            one("wrong_protocol_does_not_fabricate_ordinary_domain",()->{H h=new H();put(h.grammar,"schema",ActionDecision.IME_ACTION_SCHEMA);h.noCall("current native observation missing",()->h.invoke());});
            one("planning_cannot_masquerade_as_regular_observation",()->{H h=new H();h.noCall("历史搜索规划只能进入同一非视觉原生模型任务",()->h.invoke(h.grammar,h.background,h.session.chainDeadlineElapsed,allocate(PhoneObservation.class),true));});
        }
        one("ordinary_image_modal_missing_frame_remains_rejected",()->modal());
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("schema","hepta207.native-search-await-model-actual204-host.v1");result.put("passed",true);result.put("mode",mode);result.put("case_count",cases.size());result.put("assertions",assertions);result.put("cases",cases);result.put("actual_task_id",binding.get("task_id"));result.put("actual_private_receipt_sha256",hash(receipt));result.put("actual_phone_model_process_started",false);result.put("actual_phone_model_actions",0);result.put("original_clocks_unchanged",true);result.put("phone_operations",0);result.put("android_policy_io_executed",false);result.put("npu_inference_executed",false);result.put("production_shadow_classes",0);result.put("coverage_limit","HOST elapsed clock, allocated Android background/ordinary-modal carriers, installation verifier and inference callback; actual full parser/Session/Offer/grammar/private awaitModel execute. PublicOwnGroup current-policy I/O is separately outside this test.");Files.write(output,(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(result).toString());
    }
}
