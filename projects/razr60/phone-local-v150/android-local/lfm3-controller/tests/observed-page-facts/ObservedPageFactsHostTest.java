package org.trillionnium.hepta.local;

import android.graphics.Rect;
import android.os.SystemClock;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Actual new production predicates and complete Controller; Android IO/model
 * outputs are explicit synthetic host fixtures, never phone qualification. */
public final class ObservedPageFactsHostTest {
    static final String PKG="com.android.settings",OTHER="org.example.inventory";
    static final String OWNER="读取当前页面的一项名称并原样报告。只允许 open、wait、done。";
    static final String TASK="11111111111111111111111111111111",RUN="22222222222222222222222222222222";
    static final String H="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
    static final String H2="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
    static Path output;static final List<String> cases=new ArrayList<String>();static int assertions;
    interface Check {void run()throws Exception;}
    static void check(boolean ok,String message){assertions++;if(!ok)throw new AssertionError(message);}
    static void test(String name,Check body)throws Exception{body.run();cases.add(name);System.out.println("PASS "+name);}
    static void rejects(Check body)throws Exception{try{body.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException expected){return;}throw new AssertionError("expected refusal");}
    static byte[] bytes(String value){return value.getBytes(StandardCharsets.UTF_8);}
    static String hash(String value){return MobiMindContract.sha(bytes(value));}
    static Set<String> set(String... values){return new TreeSet<String>(Arrays.asList(values));}
    static PhoneObservation.Node node(String pkg,String id,String text,String desc,String path,String signature,boolean password){
        return new PhoneObservation.Node(id,pkg,"TextView","test:id/"+id,text,desc,new Rect(10,10,500,150),
                false,false,false,true,false,password,ObservedChildText.notApplicable(),ObservedScrollActions.UNKNOWN,
                ObservedImeEnter.UNKNOWN,null,false,signature,path,"FrameLayout");
    }
    static JSONObject action(PhoneObservation source,Map<String,String> field)throws Exception{
        JSONObject row=new JSONObject().put("reason","逐字核对这项文字").put("action","done")
                .put("observation_id",source.id).put("package",source.packageName).put("status","partial")
                .put("summary",ActionDecision.OBSERVED_FACT_SUMMARY);
        for(String key:new String[]{"node_label","node_id","observed_field","observed_value"})row.put(key,field.get(key));
        return row;
    }
    static ActionDecision parse(JSONObject value)throws Exception{return ActionDecision.parse(value.toString(),ActionDecision.OBSERVED_FACT_ACTION_SCHEMA);}
    static final class Env implements AutoCloseable {
        final QualificationScopeHostTest.Env io;
        final BackgroundSession.Selection selection;
        final TaskAuthorization auth;final TaskAuthorization.Gate gate;final TaskCompletionGate completion;
        final BackgroundSession background;final QualificationScopeConfig.CompletionInstalledIdentity installed;
        final ObservedPageFacts facts;final long deadline;final String pkg;
        Env()throws Exception{this(PKG);}
        Env(String pkg)throws Exception{
            this.pkg=pkg;io=new QualificationScopeHostTest.Env(false);addPackage(io,pkg);
            selection=new BackgroundSession.Selection(BackgroundTaskTarget.resolveExplicitSelection(OWNER,pkg,set(pkg)));
            auth=TaskAuthorization.parse(OWNER).forExecutionSelection(selection);gate=auth.bind(TASK);
            completion=new TaskCompletionGate(TASK,OWNER,auth,selection);
            BackgroundSession.controllerDisplay=42;
            background=new BackgroundSession(io.service,TASK,OWNER,selection,null);
            installed=QualificationScopeConfig.CompletionInstalledIdentity.captureObservedPage(io.service,gate,background);
            deadline=SystemClock.elapsedRealtime()+120000;
            facts=new ObservedPageFacts(completion,gate,background,installed,0,deadline);
        }
        PhoneObservation frame(int number,String value)throws Exception{return frame(number,value,42,background.generation,H,"0/0",H,false);}
        PhoneObservation frame(int number,String value,int display,String generation,String tree,String path,String signature,boolean password)throws Exception{
            List<PhoneObservation.Node> nodes=Arrays.asList(node(pkg,"n0",value,"描述甲",path,signature,password),node(pkg,"n1","第二项","描述乙","0/1",H,false));
            return new PhoneObservation(String.format(Locale.ROOT,"%032x",number),pkg,SystemClock.elapsedRealtime(),1080,2400,0,7,
                    new Rect(0,0,1080,2400),new File(io.dir.toFile(),"synthetic.png"),H,tree,new ObservationState(tree,ImeVisibility.HIDDEN),
                    ObservedWindowMetadata.observed(new int[]{0,0,1080,2400},"FrameLayout",1,display,new int[]{0,0,1080,2400},"Title"),false,nodes,
                    generation,pkg,selection.allowedPackages,null,selection.json(),auth.instructionSha256);
        }
        ObservedPageFacts.Offer offer(PhoneObservation f){return facts.offer(f,set("n0","n1"),gate.frame());}
        Map<String,Object> candidate()throws Exception{
            PhoneObservation before=frame(31,"第一项"),after=frame(32,"第一项");ObservedPageFacts.Offer offer=offer(before);
            return facts.accept(offer,parse(action(before,offer.tuples().get("n0:text"))),1,RUN,before,after,true,false,false,H,H,SystemClock.elapsedRealtime());
        }
        public void close(){io.close();BackgroundSession.controllerDisplay=-1;}
    }
    static void addPackage(QualificationScopeHostTest.Env env,String pkg)throws Exception{
        if(env.pm.packages.containsKey(pkg))return;
        android.content.pm.PackageInfo p=new android.content.pm.PackageInfo();p.packageName=pkg;p.version=23;
        p.applicationInfo=new android.content.pm.ApplicationInfo();p.applicationInfo.packageName=pkg;p.applicationInfo.uid=10345;
        Path apk=env.dir.resolve("installed/extra.apk");QualificationScopeHostTest.write(apk,bytes("synthetic-apk-"+pkg),0644);
        p.applicationInfo.sourceDir=apk.toString();env.pm.packages.put(pkg,p);env.service.launchable.put(pkg,"清单");
    }
    static DecisionGrammar grammar(Env e,PhoneObservation before,ObservedPageFacts.Offer offer){
        Map<String,String> labels=new TreeMap<String,String>();for(PhoneObservation.Node n:before.nodes)labels.put(n.id,ObservedTargetLabels.project(n.label()));
        ObservedTargetLabels targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,before.id,before.packageName,labels);
        ObservedAppLabels apps=ObservedAppLabels.create(ObservedAppLabels.SCHEMA,before.id,e.pkg,Collections.<String,String>emptyMap());
        DecisionGrammar original=DecisionGrammar.createImeAuthorized(before.id,e.pkg,Collections.<String>emptySet(),Collections.<String>emptySet(),
                Collections.<String>emptySet(),Collections.<String,ObservedScrollActions>emptyMap(),Collections.<String,ObservedImeEnter>emptyMap(),targets,apps,e.gate.frame(),true,null,false);
        return original.forObservedPageFacts(offer.tuples());
    }
    static void parserAndGrammar()throws Exception{
        try(Env e=new Env()){
            PhoneObservation before=e.frame(10,"第一项\"\\\n值");ObservedPageFacts.Offer offer=e.offer(before);DecisionGrammar grammar=grammar(e,before,offer);
            JSONObject good=action(before,offer.tuples().get("n0:text"));ActionDecision parsed=parse(good);grammar.requireCompletionStatus(parsed);
            check("第一项\"\\\n值".equals(parsed.observedValue)&&!grammar.successAllowed,"exact escaped value, no success");
            check(grammar.actions.equals(Arrays.asList("wait","done"))&&grammar.fixedIntentTargets.isEmpty()&&grammar.submitNodes.isEmpty(),"no input branches");
            DecisionGrammar compact=grammar.compactReasonAndWhitespace();compact.requireCompletionStatus(parsed);
            check(compact.pageFacts==grammar.pageFacts&&compact.authorization==grammar.authorization,"compact format retains exact authority");
            Files.write(output.resolve("facts.gbnf"),bytes(grammar.text));Files.write(output.resolve("facts-compact.gbnf"),bytes(compact.text));
            Files.write(output.resolve("valid.json"),bytes(good.toString()));
            JSONArray rejects=new JSONArray();
            for(String field:new String[]{"node_label","node_id","observed_field","observed_value"}){
                JSONObject row=new JSONObject(good.toString()).put(field,"wrong");rejects.put(row);
                rejects(()->{ActionDecision a=parse(row);grammar.requireCompletionStatus(a);});
            }
            for(String status:new String[]{"success","failure"}){JSONObject row=new JSONObject(good.toString()).put("status",status);rejects.put(row);rejects(()->parse(row));}
            for(String kind:new String[]{"click","open","back","type","submit","notes.create"}){JSONObject row=new JSONObject(good.toString()).put("action",kind);rejects.put(row);rejects(()->parse(row));}
            JSONObject swapped=new JSONObject(good.toString()).put("node_id","n1").put("node_label","第二项");rejects.put(swapped);rejects(()->grammar.requireCompletionStatus(parse(swapped)));
            JSONObject extra=new JSONObject(good.toString()).put("arbitrary_success",true);rejects.put(extra);rejects(()->parse(extra));
            JSONObject missing=new JSONObject(good.toString());missing.remove("observed_value");rejects.put(missing);rejects(()->parse(missing));
            rejects(()->ActionDecision.parse(good.toString(),ActionDecision.FIXED_INTENT_ACTION_SCHEMA));
            rejects(()->parse(new JSONObject(good.toString()).put("observed_value","\u0000")));
            rejects(()->parse(new JSONObject(good.toString()).put("observed_value",String.join("",Collections.nCopies(97,"甲")))));
            JSONObject plain=new JSONObject().put("reason","没有合适字段").put("action","done").put("observation_id",before.id).put("package",e.pkg).put("status","partial").put("summary","仅返回未完成说明");
            grammar.requireCompletionStatus(parse(plain));Files.write(output.resolve("plain.json"),bytes(plain.toString()));
            Files.write(output.resolve("invalid.json"),bytes(rejects.toString()));
        }
    }
    static void bindingCases()throws Exception{
        test("explicit_read_only_unknown_two_distinct_apps_eligible",()->{for(String pkg:new String[]{PKG,OTHER})try(Env e=new Env(pkg)){
            check(ObservedPageFacts.eligible(e.completion,e.auth,e.selection),"real explicit UNKNOWN selection");
            check(TaskCompletionGate.UNKNOWN.equals(e.completion.contract.kind),"business contract stays UNKNOWN");
            TaskAuthorization unrestricted=TaskAuthorization.parse("读取当前页面名称").forExecutionSelection(new BackgroundSession.Selection(
                    BackgroundTaskTarget.resolveExplicitSelection("读取当前页面名称",pkg,set(pkg))));
            check(!ObservedPageFacts.eligible(e.completion,unrestricted,e.selection),"authority mismatch cannot qualify");
        }});
        test("source_offer_excludes_main_display_wrong_generation_unshown_password_or_ambiguous_projection",()->{try(Env e=new Env()){
            rejects(()->e.frame(10,"第一项",0,e.background.generation,H,"0/0",H,false));
            check(e.offer(e.frame(10,"第一项",1,e.background.generation,H,"0/0",H,false))==null,"cover display excluded");
            check(e.offer(e.frame(11,"第一项",42,"foreign-generation",H,"0/0",H,false))==null,"foreign generation excluded");
            PhoneObservation source=e.frame(12,"第一项");check(e.facts.offer(source,Collections.<String>emptySet(),e.gate.frame())==null,"unshown source excluded");
            ObservedPageFacts.Offer masked=e.offer(e.frame(13,"第一项",42,e.background.generation,H,"0/0",H,true));check(!masked.tuples().containsKey("n0:text"),"password excluded");
            ObservedPageFacts.Offer longField=e.offer(e.frame(14,String.join("",Collections.nCopies(96,"甲"))));check(!longField.tuples().containsKey("n0:text"),"possible truncated field excluded");
        }});
        test("old_offer_source_copy_wrong_run_deadline_and_owner_retirement_refused",()->{try(Env e=new Env()){
            PhoneObservation before=e.frame(20,"第一项");ObservedPageFacts.Offer offer=e.offer(before);ActionDecision a=parse(action(before,offer.tuples().get("n0:text")));
            rejects(()->e.facts.requireLive(offer,a,"bad",before,SystemClock.elapsedRealtime()));
            rejects(()->e.facts.requireLive(offer,a,RUN,before,e.deadline));
            rejects(()->e.facts.requireLive(offer,a,RUN,e.frame(20,"第一项"),SystemClock.elapsedRealtime()));
            e.offer(e.frame(21,"第一项"));rejects(()->e.facts.requireLive(offer,a,RUN,before,SystemClock.elapsedRealtime()));
            ObservedPageFacts.Offer last=e.offer(before);e.gate.retire();rejects(()->e.facts.requireLive(last,a,RUN,before,SystemClock.elapsedRealtime()));
        }});
        for(int variation=0;variation<7;variation++){final int shape=variation;test("accept_refuses_changed_source_or_effect_flag_"+shape,()->{try(Env e=new Env()){
            PhoneObservation before=e.frame(20,"第一项"),after=e.frame(21,shape==0?"改名":"第一项",42,e.background.generation,shape==1?H2:H,shape==2?"0/9":"0/0",shape==3?H2:H,false);
            ObservedPageFacts.Offer offer=e.offer(before);ActionDecision a=parse(action(before,offer.tuples().get("n0:text")));
            rejects(()->e.facts.accept(offer,a,1,RUN,before,after,shape!=4,shape==5,shape==6,H,H,SystemClock.elapsedRealtime()));
        }});}
        test("candidate_is_single_use_and_never_grants_business_completion",()->{try(Env e=new Env()){
            PhoneObservation before=e.frame(20,"第一项"),after=e.frame(21,"第一项");ObservedPageFacts.Offer offer=e.offer(before);ActionDecision a=parse(action(before,offer.tuples().get("n0:text")));
            Map<String,Object> pending=e.facts.accept(offer,a,1,RUN,before,after,true,false,false,H,H,SystemClock.elapsedRealtime());
            check(Boolean.FALSE.equals(pending.get("observation_result_verified")),"candidate is not verified");
            rejects(()->e.facts.accept(offer,a,1,RUN,before,after,true,false,false,H,H,SystemClock.elapsedRealtime()));
            e.background.close();Map<String,Object> result=e.facts.terminal(after,true,true,true,true,true,false,true,true,0,true,TASK,RUN,H);
            check(Boolean.TRUE.equals(result.get("observation_result_verified")),"complete observation-only chain");
            check(Boolean.FALSE.equals(result.get("business_verified"))&&Boolean.FALSE.equals(result.get("complete_owner_goal_verified"))&&Boolean.FALSE.equals(result.get("persistent_storage_verified")),"claims remain narrowly scoped");
            rejects(()->e.facts.terminal(after,true,true,true,true,true,false,true,true,0,true,TASK,RUN,H));
            Files.write(output.resolve("synthetic-fact-result.json"),bytes(new JSONObject(result).toString()));
        }});
        for(int variation=0;variation<10;variation++){final int shape=variation;test("terminal_refuses_incomplete_or_foreign_evidence_"+shape,()->{try(Env e=new Env()){
            PhoneObservation before=e.frame(20,"第一项"),after=e.frame(21,"第一项");ObservedPageFacts.Offer offer=e.offer(before);ActionDecision a=parse(action(before,offer.tuples().get("n0:text")));
            e.facts.accept(offer,a,1,RUN,before,after,true,false,false,H,H,SystemClock.elapsedRealtime());e.background.close();
            Map<String,Object> result=e.facts.terminal(shape==0?e.frame(22,"第一项"):after,shape!=1,shape!=2,shape!=3,shape!=4,shape!=5,shape==6,true,true,shape==7?1:0,shape!=8,shape==9?RUN:TASK,RUN,H);
            check(Boolean.FALSE.equals(result.get("observation_result_verified")),"unresolved terminal cannot verify");
        }});}
    }
    static final class Model implements LocalInference {
        final QualificationScopeHostTest.Env env;final String variant;String task,lastSystem,lastPrompt;int calls;
        Model(QualificationScopeHostTest.Env env,String variant){this.env=env;this.variant=variant;}
        public LocalRuntimeConfig configuration(){return env.runtime;}
        public void beginTask(String id){task=id;}
        public Handle generate(String prompt,String system,File image,DecisionGrammar grammar,int n,long timeout,Callback callback){
            calls++;try{
                check(ActionDecision.OBSERVED_FACT_ACTION_SCHEMA.equals(grammar.schema)&&!grammar.pageFacts.isEmpty(),"Controller must issue actual new fact domain");
                check(prompt.contains("observed_page_facts")&&prompt.contains("complete OWNER goal unverified"),"actual complete prompt contains scope");
                check(system.contains(ActionDecision.schemaGuide(grammar.schema))&&system.contains("本轮不宣称业务完成")
                        &&!system.contains("done(status,summary)")&&!system.contains("全部目标按原顺序实现"),
                        "actual model system must describe typed v7 fields and must not retain contradictory legacy completion instructions");
                lastSystem=system;lastPrompt=prompt;
                Map<String,String> field=grammar.pageFacts.values().iterator().next();
                JSONObject row=new JSONObject().put("reason","核对本轮实际文字").put("action","done").put("observation_id",grammar.observationId)
                        .put("package",grammar.currentPackage).put("status","partial").put("summary",ActionDecision.OBSERVED_FACT_SUMMARY);
                for(String key:new String[]{"node_label","node_id","observed_field","observed_value"})row.put(key,field.get(key));
                if(variant.startsWith("plain-")){
                    for(String key:new String[]{"node_label","node_id","observed_field","observed_value"})row.remove(key);
                    row.put("status","plain-partial".equals(variant)?"partial":"failure").put("summary","任务成功，所有业务都已完成");
                }
                Files.write(env.dir.resolve("host-actual-prompt.txt"),bytes(prompt));Files.write(env.dir.resolve("host-actual-system.txt"),bytes(system));
                Files.write(env.dir.resolve("host-actual-grammar.gbnf"),bytes(grammar.text));
                callback.onSuccess(row.toString(),RUN);
            }catch(Exception failure){throw new IllegalStateException(failure);}return ()->{};
        }
        public TaskCleanup endTask(){
            if("cancel".equals(variant))env.controller.stop();
            if(variant.contains("apk-change"))env.pm.packages.get(env.service.root.pkg).version++;
            if("no-worker".equals(variant))return TaskCleanup.noWorker(task);
            return new TaskCleanup(!variant.startsWith("cleanup-unknown"),true,true,"exit-nonzero".equals(variant)?1:0,RUN,task,!"receipt-invalid".equals(variant),H);
        }
    }
    static void controllerCase(String pkg,String variant,boolean expected)throws Exception{
        try(QualificationScopeHostTest.Env env=new QualificationScopeHostTest.Env(false)){
            addPackage(env,pkg);env.service.prepare(pkg);env.service.root.window.display=42;env.service.node.window.display=42;
            env.service.node.text="实际当前名称";env.service.node.editable=false;env.service.node.clickable=false;env.service.node.scrollable=false;
            env.service.observationRows=()->Arrays.asList(node(pkg,"n0",env.service.node.text,"","0/0",H,false));
            BackgroundSession.Selection selection=new BackgroundSession.Selection(BackgroundTaskTarget.resolveExplicitSelection(OWNER,pkg,set(pkg)));
            TaskAuthorization auth=TaskAuthorization.parse(OWNER).forExecutionSelection(selection);BackgroundSession.controllerDisplay=42;
            Model model=new Model(env,variant);env.service.testInference=model;env.controller=new LocalTaskController(env.service,model);
            final LocalTaskController.TaskResult[] box=new LocalTaskController.TaskResult[1];CountDownLatch done=new CountDownLatch(1);
            check(env.controller.start(OWNER,null,auth,selection,new LocalTaskController.Listener(){public void onState(String value){}public void onFinished(LocalTaskController.TaskResult result){box[0]=result;done.countDown();}}),"actual Controller starts");
            check(done.await(15,TimeUnit.SECONDS),"Controller must finish");LocalTaskController.TaskResult task=box[0];
            JSONObject result=new JSONObject(new String(Files.readAllBytes(task.evidenceDirectory.toPath().resolve("result.json")),StandardCharsets.UTF_8));
            check(result.getBoolean("observation_result_verified")==expected,"observation verification expected="+expected+" actual="+result.toString());
            check(!task.completionVerified&&!result.getBoolean("goal_independently_verified")&&!result.getBoolean("completion_verified"),"original UNKNOWN business remains unverified");
            check(env.service.effects()==0&&model.calls==1,"no platform input or additional model replay");
            JSONObject budget=new JSONObject(new String(Files.readAllBytes(task.evidenceDirectory.toPath().resolve("step-01-budget-0.json")),StandardCharsets.UTF_8));
            check(budget.getInt("system_utf8_upper")==bytes(model.lastSystem).length
                    &&budget.getInt("prompt_utf8_upper")==bytes(model.lastPrompt).length,
                    "recorded complete prompt budget must match the exact actual model system and prompt");
            if(variant.startsWith("cleanup-unknown"))check("blocked".equals(task.status)&&!task.cleanupKnown,
                    "unknown cleanup remains blocked even when the final installed identity also changes");
            if(expected){check("partial".equals(task.status)&&task.summary.contains("实际当前名称"),"user result states exact observed field");
                check(result.getJSONObject("observed_page_fact_result").getJSONObject("field").getString("observed_value").equals("实际当前名称"),"real source value retained");}
            if(variant.startsWith("plain-"))check(!task.summary.contains("任务成功")&&!task.summary.contains("部分完成")
                    &&task.summary.contains("未取得已核验"),"unverified model prose cannot display task success");
            Files.write(output.resolve("controller-"+pkg+"-"+variant+".json"),bytes(result.toString()));
            if(expected){Files.write(output.resolve("controller-"+pkg+"-system.txt"),bytes(model.lastSystem));
                Files.write(output.resolve("controller-"+pkg+"-prompt.txt"),bytes(model.lastPrompt));
                Files.write(output.resolve("controller-"+pkg+"-budget.json"),bytes(budget.toString()));}
        }finally{BackgroundSession.controllerDisplay=-1;}
    }
    public static void main(String[] argv)throws Exception{
        output=Paths.get(argv[0]);Files.createDirectories(output);QualificationScopeHostTest.output=output;
        test("actual_v7_parser_and_tuple_grammar",()->parserAndGrammar());bindingCases();
        for(String pkg:new String[]{PKG,OTHER})test("complete_controller_observation_only_"+pkg,()->controllerCase(pkg,"pass",true));
        for(String variant:new String[]{"no-worker","exit-nonzero","receipt-invalid","cleanup-unknown","cleanup-unknown-apk-change","apk-change","cancel","plain-partial","plain-failure"})
            test("complete_controller_refuses_"+variant,()->controllerCase(PKG,variant,false));
        JSONObject result=new JSONObject().put("schema","hepta.observed-page-facts-host-tests.v1").put("passed",cases.size()).put("assertions",assertions)
                .put("cases",new JSONArray(cases)).put("phone_operations",0).put("android_runtime",false).put("native_inference",false)
                .put("actual_controller_and_new_validators_executed",true).put("model_android_and_display_io","synthetic_host_fixture");
        Files.write(output.resolve("RESULT.json"),bytes(result.toString()+"\n"));System.out.println(result.toString());
    }
}
