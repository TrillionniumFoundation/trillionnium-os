package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Read-only replay of the real 018149 step-six prompt. Historical proof maps
 * are explicit host value inputs, never reconstructed live action capabilities. */
public final class XiaomiDisclosureGuidanceActualReplay {
    static final String TASK="01814980310f4e9b92ac41f478bb76f3";
    static final String OBS="fca0ef4fa0ee4da4b2ff6a37ac67b656";
    static final String RESULT="462863a5c7543393638a90e73fd33510ee17b9465aac1661b7b7cde381b9e110";
    static final String RECEIPT="d77a611a8630455794fa442a1e93f06d3301dcdfa33f8029b7f0a8801ad9ddd8";
    static final String PNG="a391c3f4801524757b9365f9bb9ad2cf7d8e160a14e0f81179ace4ac8049eee6";
    static final String SETTINGS="520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248";
    static final String RAW="b7f13cccc60f1d5fb02926d9adb52abf0a875bfde6fc3ae5f94c5717c2472af7";
    static Path task,settings,out;
    static boolean candidate;static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work{void run()throws Exception;}
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void one(String name,Work w){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int n=assertions;cases.add(row);
        try{w.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false);row.put("error",e.toString());e.printStackTrace();}row.put("assertions",assertions-n);}
    static void refuses(Work w)throws Exception{boolean yes=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException e){yes=true;}check(yes,"unchanged production guard must reject");}
    static Map<String,Object> m(Object x){return XiaomiTradeInDetailReplay.m(x);}
    static String s(Map<String,Object> x,String k){return (String)x.get(k);}
    static int n(Map<String,Object> x,String k){return ((Number)x.get(k)).intValue();}
    static Map<String,Object> read(String file)throws Exception{return XiaomiTradeInDetailReplay.read(task.resolve(file));}
    static String sha(byte[] b)throws Exception{return XiaomiTradeInDetailReplay.sha(b);}
    static Object copy(Object x){return XiaomiTradeInDetailReplay.copy(x);}
    static Object get(Object x,String name)throws Exception{return XiaomiScrollPromptActualReplay.get(x,name);}
    static void set(Object x,String name,Object value)throws Exception{Field f=x.getClass().getDeclaredField(name);f.setAccessible(true);f.set(x,value);}
    static Object invoke(Method f,Object x,Object...args)throws Exception{return XiaomiScrollPromptActualReplay.call(f,x,args);}
    static Method method(Class<?> c,String name,Class<?>...types)throws Exception{return XiaomiScrollPromptActualReplay.method(c,name,types);}
    static boolean same(Object a,Object b){
        if(a==JSONObject.NULL)a=null;if(b==JSONObject.NULL)b=null;
        if(a==null||b==null)return a==b;
        if(a instanceof Number&&b instanceof Number)return new java.math.BigDecimal(a.toString()).compareTo(new java.math.BigDecimal(b.toString()))==0;
        if(a instanceof Map&&b instanceof Map){Map<?,?> x=(Map<?,?>)a,y=(Map<?,?>)b;if(!x.keySet().equals(y.keySet()))return false;for(Object k:x.keySet())if(!same(x.get(k),y.get(k)))return false;return true;}
        if(a instanceof List&&b instanceof List){List<?> x=(List<?>)a,y=(List<?>)b;if(x.size()!=y.size())return false;for(int i=0;i<x.size();i++)if(!same(x.get(i),y.get(i)))return false;return true;}
        return a.equals(b);
    }
    static ObservedTransitionProjection.Snapshot snapshot(Map<String,Object> row){
        Map<String,Object> window=m(row.get("window"));List<ObservedTransitionProjection.Field> fields=new ArrayList<ObservedTransitionProjection.Field>();
        for(Object x:(List<?>)row.get("editable_fields")){Map<String,Object> f=m(x);fields.add(ObservedTransitionProjection.field(s(row,"package"),s(row,"package"),s(f,"node_id"),s(f,"view_id"),s(f,"text"),true,false));}
        return ObservedTransitionProjection.snapshot(s(row,"observation_id"),s(row,"package"),Boolean.TRUE.equals(row.get("nodes_truncated")),s(window,"title"),Boolean.TRUE.equals(window.get("title_truncated")),(Boolean)row.get("ime_visible"),fields);
    }
    static final class H {
        final XiaomiTradeInDetailReplay.Actual actual;
        final PhoneObservation phone;
        final Map<String,Object> oldPage,oldDomain,source,original,originalQuery,originalOpen;
        final String owner;final BackgroundTaskTarget target;final BackgroundSession.Selection selection;
        final TaskAuthorization authorization;final TaskAuthorization.Gate gate;final NativeAppSession session;
        final NativeXiaomiProductPage.Page product;final NativeAppDomain domain;final TaskCompletionGate completion;
        final AppCatalogueRanker.Page catalogue;final JSONArray history;
        final ObservedTransitionProjection.Transition lastTransition;
        final LastModelDecisionProjection lastDecision;
        H()throws Exception{
            actual=new XiaomiTradeInDetailReplay.Actual(task,OBS,6,RECEIPT,PNG);
            phone=XiaomiScrollPromptActualReplay.phone(actual);
            Map<String,Object> own=read("owner.json"),oldTarget=m(m(own.get("task_authorization")).get("execution_target")),automatic=m(oldTarget.get("automatic_target_resolution"));owner=s(own,"instruction");
            check(sha(Files.readAllBytes(settings)).equals(SETTINGS),"exact saved-target preferences");
            BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(Files.readAllBytes(settings),StandardCharsets.UTF_8));
            check(prefs.sha256.equals(automatic.get("saved_target_list_sha256")),"actual saved list fingerprint");
            TaskAuthorization initial=TaskAuthorization.parse(owner);BackgroundAutoTargetResolver.Resolution resolved=BackgroundAutoTargetResolver.resolve(owner,prefs,initial);
            target=BackgroundTaskTarget.resolveAutomaticSelection(owner,resolved.confirm(resolved.choose(s(automatic,"selected_instance")),s(automatic,"start_nonce"),s(automatic,"actual_runtime_generation_id"),s(automatic,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);gate=authorization.bind(TASK);
            check(target.targetSha256.equals(oldTarget.get("target_sha256"))&&authorization.sha256.equals(own.get("task_authorization_sha256")),"actual automatic target and owner authorization reproduced");
            check(NativeAppObservation.selectionSha(selection).equals(actual.frame.selectionSha),"actual full Selection fingerprint");
            oldPage=read("native-app-page-0006.json");oldDomain=m(oldPage.get("domain"));source=read("step-06-visual-prompt-source-0.json");original=m(source.get("original_controller_data"));
            List<?> transitions=(List<?>)m(oldPage.get("progress")).get("transitions");
            check(transitions.size()==5,"all five actual prior transitions retained");
            originalQuery=m(transitions.get(3));originalOpen=m(transitions.get(4));
            check(n(m(originalQuery.get("attempt")),"step")==4&&"submit_product_query".equals(m(originalQuery.get("attempt")).get("purpose")),"actual query transition only");
            check(n(m(originalOpen.get("attempt")),"step")==5&&"open_exact_product".equals(m(originalOpen.get("attempt")).get("purpose")),"actual card/detail transition only");
            check(s(m(originalOpen.get("after")),"observation_id").equals(OBS)&&same(originalOpen.get("query"),originalQuery),"exact current after-frame and nested real query chain");
            for(int step=4;step<=5;step++){
                Map<String,Object> attempt=m(m(transitions.get(step-1)).get("attempt")),receipt=m(attempt.get("actual_action_receipt"));
                check(Boolean.TRUE.equals(receipt.get("accepted"))&&Boolean.TRUE.equals(receipt.get("dispatched"))&&Boolean.FALSE.equals(receipt.get("stale")),"original accepted effect receipt");
                check(sha(Files.readAllBytes(task.resolve(String.format(Locale.ROOT,"step-%02d-action.json",step)))).equals(receipt.get("step_action_record_sha256")),"transition references the complete immutable action bytes");
            }
            NativeAppEvidence.Installed installed=new NativeAppEvidence.Installed(actual.profile);
            product=NativeXiaomiProductPage.inspect(actual.goal,actual.frame);
            check(product.quote!=null&&"detail_display".equals(product.quote.kind),"actual detail reader admits the archived complete frame");
            check(same(product.quote.evidence(),originalOpen.get("detail")),"original opened detail is exactly the current production quote");
            session=new NativeAppSession(TASK,gate,selection,installed,actual.frame.selectionSha,actual.frame.generation,actual.frame.displayId,()->{},(name,value)->{});
            session.observed(actual.frame);
            check(session.domain().detailScroll==null,"no history-free Session manufactures the disclosure offer");
            // Explicit historical read-model port, populated only with original
            // returned step4/step5 proof values. No Attempt/guard/effect is replayed.
            set(session,"productQueryProof",NativeAppEvidence.immutableMap(originalQuery));
            set(session,"productOpenProof",NativeAppEvidence.immutableMap(originalOpen));
            set(session,"productSemantic",product.quote.semanticFingerprint);
            domain=rebuild();
            check(domain.detailScroll!=null&&"product_detail_disclosure".equals(domain.phase),"actual typed disclosure branch is executed");
            Map<String,Object> expected=m(copy(oldDomain));
            if(candidate)m(expected.get("provider")).put("next_goal",m(domain.evidence().get("provider")).get("next_goal"));
            check(same(expected,domain.evidence()),"entire original Domain differs only in its qualified next_goal text");
            set(session,"current",domain);
            completion=new TaskCompletionGate(TASK,owner,authorization,selection);completion.bindNativeSession(session);completion.observed(XiaomiScrollPromptActualReplay.completion(phone));
            Map<String,Object> oldCatalogue=read("initial-app-catalogue.json");Map<String,String> apps=new TreeMap<String,String>();
            for(Object x:(List<?>)oldCatalogue.get("apps")){Map<String,Object> a=m(x);apps.put(s(a,"package"),s(a,"label"));}
            catalogue=new AppCatalogueRanker(apps,owner).search(s(oldCatalogue,"query"),n(oldCatalogue,"offset"));
            check(catalogue.catalogueSha256.equals(oldCatalogue.get("catalogue_sha256")),"exact actual App catalogue");
            JSONObject input=new JSONObject(new String(Files.readAllBytes(task.resolve("step-06-visual-prompt-source-0.json")),StandardCharsets.UTF_8)).getJSONObject("original_controller_data");
            history=input.getJSONArray("events");check(history.length()==5,"no prior event removed or added");
            Map<String,Object> oldTransition=m(original.get("last_transition"));
            lastTransition=ObservedTransitionProjection.between(5,snapshot(m(oldTransition.get("before"))),snapshot(m(oldTransition.get("after"))));
            check(same(lastTransition.forCurrent(OBS,actual.frame.packageName),oldTransition),"complete actual final transition reproduced");
            Map<String,Object> priorModel=read("step-05-model-0.json");ActionDecision prior=ActionDecision.parse(s(priorModel,"raw_text"),s(original,"action_schema"));
            lastDecision=LastModelDecisionProjection.fromOutcome(TASK,5,s(priorModel,"run_id"),prior.observationId,prior,true,true,false);
        }
        NativeAppDomain rebuild()throws Exception{return (NativeAppDomain)invoke(method(NativeAppSession.class,"buildDomain",NativeAppEvidence.Frame.class),session,actual.frame);}
        Object prompt()throws Exception{
            Method chosen=null;for(Method x:LocalTaskController.class.getDeclaredMethods())if("prompt".equals(x.getName())&&x.getParameterTypes().length==14){check(chosen==null,"one production overload");chosen=x;}
            check(chosen!=null,"actual private prompt method");chosen.setAccessible(true);
            return invoke(chosen,null,owner,catalogue,phone,history,lastTransition,lastDecision,null,new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),
                    new RepeatActionGuard(),new SameStateNoEffectGuard(),gate.frame(),null,Collections.emptyMap(),completion);
        }
    }
    static ActionDecision action(H h,String kind,String node,String label,String direction,String status)throws Exception{
        Map<String,String> v=new LinkedHashMap<String,String>();v.put("action",kind);v.put("observation_id",OBS);v.put("package",h.actual.frame.packageName);
        if(label!=null)v.put("node_label",label);if(node!=null)v.put("node_id",node);if(direction!=null)v.put("direction",direction);if(status!=null)v.put("status",status);
        if("done".equals(kind))v.put("summary","explicit host-only boundary check");if("type".equals(kind))v.put("text","explicit host-only boundary check");
        return XiaomiScrollPromptActualReplay.parsed(v);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("baseline|candidate ORIGINAL_TASK SETTINGS OUTPUT_JSON");
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"explicit mode");task=Paths.get(args[1]);settings=Paths.get(args[2]);out=Paths.get(args[3]);
        check(sha(Files.readAllBytes(task.resolve("result.json"))).equals(RESULT),"real failed result preserved");
        check(sha(Files.readAllBytes(task.resolve("step-06-model-0.json"))).equals(RAW),"exact original model failure bytes");
        final H h=new H();final Object prompt=h.prompt();final DecisionGrammar grammar=(DecisionGrammar)get(prompt,"grammar");
        final JSONObject produced=(JSONObject)get(prompt,"visualPromptOriginal");
        final String text=(String)get(prompt,"text");final String goal=s(m(h.domain.evidence().get("provider")),"next_goal");
        one("actual_model_chose_failure_with_a_complete_allowed_scroll",()->{
            Map<String,Object> r=read("result.json"),model=read("step-06-model-0.json");ActionDecision failure=ActionDecision.parse(s(model,"raw_text"),s(h.original,"action_schema"));
            check(r.get("initial_failure")==null&&n(r,"steps")==6&&"failed".equals(r.get("status")),"actual voluntary failure, no parser/observation exception");
            check("done".equals(failure.action)&&"failure".equals(failure.status)&&failure.observationId.equals(OBS),"preserved actual failure choice");
            String oldGoal=s(m(h.oldDomain.get("provider")),"next_goal");
            check(failure.summary.endsWith("也可结束为 partial/failure。")&&oldGoal.startsWith(failure.summary),"raw model summary copied the actual permissive instruction prefix");
            h.domain.requireCurrent(failure);check(!h.domain.resultReady,"original failure remains legal and does not become success");
        });
        one("production_guidance_is_only_inside_the_existing_qualified_disclosure_branch",()->{
            if(candidate){check(goal.contains("下一步应先由你选择该节点及其已有方向滚动一次")&&!goal.contains("也可结束为 partial/failure"),"first safe continuation clearly stated");
                check(goal.contains("若实际页面或已执行记录显示无法安全继续")&&goal.contains("partial/failure 并说明具体阻碍"),"concrete obstruction exit remains explicit");}
            else check(goal.equals(s(m(h.oldDomain.get("provider")),"next_goal")),"baseline reproduces exact actual next_goal");
            check(goal.contains("不能点击加入购物车、立即购买或隐藏节点")&&goal.contains("滚动不证明已打开规格或已完成订单"),"unchanged action and completion limits");
            Object saved=get(h.session,"productOpenProof");try{set(h.session,"productOpenProof",null);check(h.rebuild().detailScroll==null,"no card proof means no continuation hint/offer");}finally{set(h.session,"productOpenProof",saved);}
            saved=get(h.session,"productSemantic");try{set(h.session,"productSemantic","not-the-original-semantic-fingerprint");check(h.rebuild().detailScroll==null,"mismatched product means no continuation hint/offer");}finally{set(h.session,"productSemantic",saved);}
            saved=get(h.session,"detailScrollReserved");try{set(h.session,"detailScrollReserved",Boolean.TRUE);check(h.rebuild().detailScroll==null,"spent scroll allowance is not renewed");}finally{set(h.session,"detailScrollReserved",saved);}
        });
        one("actual_complete_private_prompt_keeps_all_five_events_and_original_scope",()->{
            Map<String,Object> expected=m(copy(h.original));if(candidate)m(m(m(expected.get("completion")).get("native_app")).get("provider")).put("next_goal",goal);
            Map<String,Object> compared=m(copy(produced.toMap())),actualAuth=m(expected.get("task_authorization")),hostAuth=m(compared.get("task_authorization"));
            Map<String,Object> typedAuth=h.gate.frame().evidence();
            // org.json 20240303 drops null values when JSONObject(Map) is used;
            // Android preserves these three original, explicitly-null facts.
            // Restore only the comparison copy, never the prompt or any input.
            for(String key:Arrays.asList("find_query","discovery_run_id","opened_package")){
                check(actualAuth.containsKey(key)&&actualAuth.get(key)==null&&typedAuth.containsKey(key)&&typedAuth.get(key)==null,"original and production typed authorization agree on null "+key);
                check(!hostAuth.containsKey(key),"only the documented host JSONObject null serialization difference");
                hostAuth.put(key,null);
            }
            check(same(expected,compared),"full original controller data differs only by next_goal and three explicitly verified host-null serialization keys");
            check(same(produced.getJSONArray("events").toList(),h.original.get("events"))&&produced.getJSONArray("events").length()==5,"all original history preserved");
            check(text.endsWith("\nOWNER\n"+h.owner),"complete immutable owner preserved");
            check(get(prompt,"nativeDomain")==h.domain&&get(prompt,"nodeIds").equals(Collections.singleton("n0"))&&get(prompt,"clickNodeIds").equals(Collections.emptySet()),"same typed Domain, sole actual scroll and no click");
            check(((Integer)get(prompt,"requiredNodes"))==1&&((Integer)get(prompt,"nodesShown"))==1&&((Integer)get(prompt,"nodesObserved"))==60,"original complete 60 nodes and one required projection target");
            JSONObject screen=produced.getJSONObject("screen");check(screen.getJSONArray("nodes").length()==1&&screen.getJSONArray("nodes").getJSONArray(0).getString(1).isEmpty(),"original empty label retained");
            check(screen.getJSONObject("scroll_actions").getJSONArray("n0").toList().equals(Arrays.asList("forward","down")),"exact observed directions");
            check(new TreeSet<String>(grammar.actions).equals(new TreeSet<String>(Arrays.asList("scroll","done")))&&!grammar.successAllowed,"only existing scroll or incomplete finish");
            check(grammar.scrollDirections.keySet().equals(Collections.singleton("n0"))&&grammar.scrollDirections.get("n0").equals(Arrays.asList("forward","down")),"no grammar expansion");
        });
        one("partial_failure_remain_legal_but_success_purchase_foreign_targets_do_not",()->{
            h.domain.requireCurrent(action(h,"done",null,null,null,"failure"));h.domain.requireCurrent(action(h,"done",null,null,null,"partial"));
            h.domain.requireCurrent(action(h,"scroll","n0","","down",null));h.domain.requireCurrent(action(h,"scroll","n0","","forward",null));
            refuses(()->h.domain.requireCurrent(action(h,"done",null,null,null,"success")));
            for(String id:Arrays.asList("n7","n8","n9","n10","n23","n999"))refuses(()->h.domain.requireCurrent(action(h,"click",id,"",null,null)));
            refuses(()->h.domain.requireCurrent(action(h,"scroll","n10","","forward",null)));
            refuses(()->h.domain.requireCurrent(action(h,"scroll","n0","invented label","down",null)));
            refuses(()->h.domain.requireCurrent(action(h,"scroll","n0","","up",null)));
            refuses(()->h.domain.scrolls(Collections.singletonMap("n0",ObservedScrollActions.UNKNOWN)));
            refuses(()->h.domain.scrolls(Collections.singletonMap("n0",ObservedScrollActions.observed(Arrays.asList("forward","down","right")))));
        });
        one("historical_value_port_is_not_a_live_action_or_completion_capability",()->{
            check(get(h.session,"inFlight")==null&&get(h.session,"pending")==null&&get(h.session,"acceptedClaim")==null&&get(h.session,"lastDone")==null,"no Attempt, effect, success or done record installed");
            check(get(h.session,"orderPreviewProtocol")==null&&!h.domain.resultReady&&h.domain.orderPreview==null,"no SKU or confirmation proof manufactured");
            check(h.actual.frame.profileWindow.fullUid==1010485&&h.actual.frame.profileWindow.displayId==202&&h.actual.frame.windowId==914,"exact original owned scope");
            check(Boolean.TRUE.equals(h.domain.detailScroll.evidence().get("one_attempt"))&&Boolean.FALSE.equals(h.domain.detailScroll.evidence().get("grants_service_dispatch")),"original one-attempt offer grants no dispatch by itself");
            h.actual.unchanged();
        });
        Files.write(Paths.get(args[3]+".prompt-source.json"),(produced.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        Files.write(Paths.get(args[3]+".prompt.txt"),text.getBytes(StandardCharsets.UTF_8));
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.xiaomi162-actual-disclosure-guidance-replay.v1");report.put("passed",passed);report.put("mode",args[0]);report.put("case_count",cases.size());report.put("assertions",assertions);report.put("cases",cases);
        report.put("restored_original_graph_assertions",XiaomiTradeInDetailReplay.assertions+XiaomiScrollPromptActualReplay.assertions);
        report.put("original_result_sha256",RESULT);report.put("original_model_output_sha256",RAW);report.put("original_prompt_sha256",h.source.get("model_prompt_sha256"));report.put("original_prompt_bytes",h.source.get("model_prompt_utf8_bytes"));
        report.put("produced_prompt_sha256",sha(text.getBytes(StandardCharsets.UTF_8)));report.put("produced_prompt_bytes",text.getBytes(StandardCharsets.UTF_8).length);report.put("grammar_sha256",grammar.sha256);report.put("next_goal",goal);
        report.put("phone_operations",0);report.put("model_inference",false);report.put("effect_API_invoked",false);report.put("actual_model_improvement_proved",false);report.put("confirmation_page_proved",false);
        report.put("private_production_domain_and_prompt_invoked",true);report.put("archived_query_open_values_are_explicit_host_inputs",true);report.put("live_Session_action_admission_qualified",false);report.put("platform_only_Rect_port",true);report.put("host_JSON_null_transport_differences",Arrays.asList("task_authorization.find_query","task_authorization.discovery_run_id","task_authorization.opened_package"));
        Files.write(out,(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(report).toString());if(!passed)throw new AssertionError("actual disclosure guidance replay failed");
    }
}
