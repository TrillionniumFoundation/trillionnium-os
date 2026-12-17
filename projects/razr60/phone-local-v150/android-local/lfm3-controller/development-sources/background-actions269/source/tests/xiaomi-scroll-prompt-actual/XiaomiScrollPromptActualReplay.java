package org.trillionnium.hepta.local;

import android.graphics.Rect;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Actual archived prompt input, never a live Session capability. The sole
 * reflection write installs a byte-equivalent archived Domain as an explicit
 * host prompt-input port. It does not replay or fabricate a query/effect,
 * mutate a phone record, call an input API, or qualify a SKU/checkout page. */
public final class XiaomiScrollPromptActualReplay {
    interface Work {void run() throws Exception;}
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions; static boolean candidate; static Path task,settings;
    static final String OBS="7a06c539cd0f4851ac7bbe148e15a386";
    static final String ORIGINAL_RESULT="7a5f2168520631b15995c88f2eb322e150666e4c236304b0f289b5b14453f1b2";
    static final String ORIGINAL_RECEIPT="48a95ab95e394d61cd5a8adeba92cc1294f0c59de81198f7b8a3516e5cbb3750";
    static final String ORIGINAL_PNG="857ce5da34f0e931053f4119fa43b44312c422870d1ba78d191b4866f54d4d93";
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void one(String name,Work work){Map<String,Object> v=new LinkedHashMap<String,Object>();v.put("name",name);cases.add(v);int before=assertions;
        try{work.run();v.put("passed",true);}catch(Throwable x){v.put("passed",false);v.put("error",x.toString());x.printStackTrace();}v.put("assertions",assertions-before);}
    static void refuses(Work work)throws Exception{boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException expected){refused=true;}
        check(refused,"production must refuse changed, unknown or ungranted facts");}
    static Map<String,Object> m(Object v){return XiaomiTradeInDetailReplay.m(v);}
    static Map<String,Object> read(String name)throws Exception{return XiaomiTradeInDetailReplay.read(task.resolve(name));}
    static String s(Map<String,Object> v,String k){return (String)v.get(k);}
    static String optional(Map<String,Object> v,String k){return v.get(k) instanceof String?(String)v.get(k):"";}
    static int n(Map<String,Object> v,String k){return ((Number)v.get(k)).intValue();}
    static long l(Map<String,Object> v,String k){return ((Number)v.get(k)).longValue();}
    static String sha(byte[] raw)throws Exception{return XiaomiTradeInDetailReplay.sha(raw);}
    static int[] ints(Object value){List<?> row=(List<?>)value;return new int[]{((Number)row.get(0)).intValue(),((Number)row.get(1)).intValue(),((Number)row.get(2)).intValue(),((Number)row.get(3)).intValue()};}
    static Rect rect(Object value){int[] x=ints(value);return new Rect(x[0],x[1],x[2],x[3]);}
    static Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static Object call(Method method,Object instance,Object... args)throws Exception{try{return method.invoke(instance,args);}catch(InvocationTargetException x){Throwable c=x.getCause();if(c instanceof Exception)throw (Exception)c;if(c instanceof Error)throw (Error)c;throw x;}}
    static Method method(Class<?> c,String name,Class<?>...types)throws Exception{Method m=c.getDeclaredMethod(name,types);m.setAccessible(true);return m;}
    static NotesCompletionEvidence.Frame completion(PhoneObservation observation)throws Exception{
        return (NotesCompletionEvidence.Frame)call(method(LocalTaskController.class,"completionFrame",PhoneObservation.class),null,observation);
    }
    static String originalBase(Map<String,Object> raw)throws Exception{
        int[] b=ints(raw.get("bounds"));
        // Exact frozen Service.baseNodeSignature serialization. This restores
        // the empty child-label root omitted by compact Node.json; every known
        // derived root and every final original bound node hash verifies it.
        String bounds="Rect("+b[0]+", "+b[1]+" - "+b[2]+", "+b[3]+")";
        String text=Boolean.TRUE.equals(raw.get("password"))?"<password>":s(raw,"text")+"\u0001"+s(raw,"description");
        String value=s(raw,"package")+"\u0001"+n(raw,"window_id")+"\u0001"+s(raw,"class")+"\u0001"+s(raw,"view_id")+"\u0001"+bounds+"\u0001"+text+"\u0001"+
                raw.get("enabled")+"|"+raw.get("clickable")+"|"+raw.get("editable")+"|"+raw.get("scrollable");
        return sha(value.getBytes(StandardCharsets.UTF_8));
    }
    static ObservedChildText.Result child(Map<String,Object> node,Map<String,Object> census)throws Exception{
        String text=optional(node,"child_text"),path=s(m(node.get("native_tree_position")),"path");
        String base=originalBase(XiaomiTradeInDetailReplay.row(census,path));
        if(!node.containsKey("child_text_status")){
            ObservedChildText.Result empty=ObservedChildText.notApplicable();
            check(empty.bind(base).equals(node.get("node_app_tree_sha256")),"unchanged original non-derived bound node signature");return empty;
        }
        String root=optional(node,"child_text_root_signature");
        if("derived".equals(node.get("child_text_status")))check(root.equals(base),"original populated derived-label root matches the exact producer signature");
        if("empty".equals(node.get("child_text_status"))){check(root.isEmpty(),"compact empty label omits its root signature");root=base;}
        List<ObservedChildText.Source> sources=new ArrayList<ObservedChildText.Source>();List<int[]> spans=new ArrayList<int[]>();int cursor=0;
        for(Object source:(List<?>)node.getOrDefault("child_text_sources",Collections.emptyList())){
            Map<String,Object> original=m(source);String relative=s(original,"descendant_path"),property=s(original,"property");
            Map<String,Object> raw=XiaomiTradeInDetailReplay.row(census,path+"/"+relative);
            String actual=s(raw,property);check(actual!=null,"source text must come from its original complete raw descendant");
            ObservedChildText.Source value=new ObservedChildText.Source(relative,property,actual,s(original,"node_signature"),s(original,"view_id"));
            check(value.textSha256.equals(original.get("text_sha256")),"full original derived-label source hash");sources.add(value);
            if(cursor<text.length()){
                int start=text.indexOf(actual,cursor);
                if(start>=0){spans.add(new int[]{start,start+actual.length()});cursor=start+actual.length();}
            }
        }
        Constructor<ObservedChildText.Result> c=ObservedChildText.Result.class.getDeclaredConstructor(String.class,String.class,boolean.class,int.class,List.class,List.class,String.class,boolean.class);c.setAccessible(true);
        ObservedChildText.Result restored=c.newInstance(text,s(node,"child_text_status"),Boolean.TRUE.equals(node.get("child_text_truncated")),n(node,"child_text_visited"),sources,spans,
                root,Boolean.TRUE.equals(node.get("child_text_sources_complete")));
        check(restored.bind(base).equals(node.get("node_app_tree_sha256")),"original child fingerprint and complete bound node hash unchanged");
        return restored;
    }
    static PhoneObservation phone(XiaomiTradeInDetailReplay.Actual actual)throws Exception{
        Map<String,Object> raw=actual.phone,window=m(raw.get("window")),background=m(raw.get("background_session")),collection=m(raw.get("collection"));
        List<PhoneObservation.Node> nodes=new ArrayList<PhoneObservation.Node>();
        for(Object value:(List<?>)raw.get("nodes")){
            Map<String,Object> v=m(value),position=m(v.get("native_tree_position")),selected=m(v.get("native_selection_state")),ime=m(v.get("ime_enter"));
            List<String> directions=new ArrayList<String>();for(Object x:(List<?>)v.get("scroll_directions"))directions.add((String)x);
            ObservedScrollActions scroll=Boolean.TRUE.equals(v.get("scroll_actions_observed"))?ObservedScrollActions.observed(directions):ObservedScrollActions.UNKNOWN;
            ObservedImeEnter enter=!Boolean.TRUE.equals(ime.get("observed"))?ObservedImeEnter.UNKNOWN:
                    Boolean.TRUE.equals(ime.get("present"))?ObservedImeEnter.present(s(ime,"action_label")):ObservedImeEnter.ABSENT;
            check(NativeAppEvidence.fingerprint(enter.evidence()).equals(NativeAppEvidence.fingerprint(ime)),"original IME facts unchanged");
            nodes.add(new PhoneObservation.Node(s(v,"id"),s(v,"package"),s(v,"class_name"),optional(v,"view_id"),optional(v,"text"),optional(v,"description"),rect(v.get("bounds")),
                    Boolean.TRUE.equals(v.get("clickable")),Boolean.TRUE.equals(v.get("editable")),Boolean.TRUE.equals(v.get("scrollable")),!Boolean.FALSE.equals(v.get("enabled")),
                    Boolean.TRUE.equals(v.get("focused")),Boolean.TRUE.equals(v.get("password")),child(v,actual.census),scroll,enter,s(v,"input_text_sha256"),Boolean.TRUE.equals(v.get("submit_available")),
                    s(v,"node_app_tree_sha256"),s(position,"path"),s(position,"parent_class"),(Boolean)selected.get("selected"),(Boolean)selected.get("checkable"),(Boolean)selected.get("checked")));
        }
        PhoneObservation.CollectionStats stats=new PhoneObservation.CollectionStats(n(collection,"visit_limit"),n(collection,"node_limit"),n(collection,"text_utf16_exclusive_limit"),
                n(collection,"visited_nodes"),n(collection,"retained_nodes"),n(collection,"retained_text_utf16"),n(collection,"pending_nodes_at_stop"),n(collection,"nodes_omitted_by_node_limit"),
                n(collection,"nodes_omitted_by_text_limit"),l(collection,"child_slots_omitted_by_traversal_limit"),l(collection,"elapsed_ms"));
        Map<String,Object> selection=new LinkedHashMap<String,Object>(background);selection.remove("generation");selection.remove("display_id");selection.remove("actual_profile_window");
        Map<String,Object> capture=new LinkedHashMap<String,Object>(m(raw.get("capture")));
        Map<String,Object> clocks=new LinkedHashMap<String,Object>(actual.timeline);
        // JSON has no Integer/Long distinction; the live producer's clocks are
        // long. Restore that Java representation on both sides, then require
        // the complete serialized receipt to remain byte-for-byte original.
        for(String key:new ArrayList<String>(clocks.keySet()))if(clocks.get(key) instanceof Number)clocks.put(key,Long.valueOf(l(clocks,key)));
        for(String key:new ArrayList<String>(capture.keySet()))if(capture.get(key) instanceof Number)capture.put(key,Long.valueOf(l(capture,key)));
        PixelNativeCensusEvidence.Png png=PixelNativeCensusEvidence.readPng(new java.io.ByteArrayInputStream(actual.pngBytes),n(actual.receipt,"png_width"),n(actual.receipt,"png_height"));
        PixelNativeCensusEvidence original=PixelNativeCensusEvidence.fromCapturedGraph(actual.census,actual.id,l(actual.binding,"captured_elapsed_ms"),s(actual.receipt,"installed_set_sha256"),png,clocks);
        check(Arrays.equals(original.receiptBytes(),actual.receiptBytes),"long-clock rehydration preserves exact original complete receipt bytes");
        original=original.withPersistedReceipt(actual.receiptBytes);
        List<String> allowed=new ArrayList<String>();for(Object x:(List<?>)background.get("allowed_packages"))allowed.add((String)x);
        ObservedWindowMetadata metadata=ObservedWindowMetadata.observed(ints(window.get("root_bounds")),s(window,"root_class"),n(window,"type"),n(window,"display_id"),ints(window.get("bounds")),s(window,"title"));
        check(Boolean.FALSE.equals(raw.get("ime_visible")),"actual detail IME is hidden");
        PhoneObservation out=new PhoneObservation(s(raw,"observation_id"),s(raw,"package"),l(raw,"captured_elapsed_ms"),n(raw,"screen_width"),n(raw,"screen_height"),n(raw,"rotation"),n(raw,"window_id"),
                rect(window.get("bounds")),actual.directory.resolve(actual.id+".png").toFile(),s(raw,"screen_sha256"),s(raw,"observation_state_sha256"),
                new ObservationState(s(raw,"app_tree_sha256"),ImeVisibility.HIDDEN),metadata,Boolean.TRUE.equals(raw.get("nodes_truncated")),nodes,s(background,"generation"),s(background,"bootstrap_package"),allowed,
                stats,new JSONObject(selection),actual.goal.ownerSha256,capture,actual.ownership,null,original);
        check(out.nodes.size()==60&&out.collectionStats.visited==106&&!out.nodesTruncated,"actual entire retained and complete census preserved");
        check(TaskCompletionGate.webFrameSha(completion(out)).equals(actual.frame.completionFrameSha),"real production completionFrame equals original archived hash");
        return out;
    }
    static final class H {
        final XiaomiTradeInDetailReplay.Actual actual;
        final String owner;final BackgroundTaskTarget target;final BackgroundSession.Selection selection;
        final TaskAuthorization authorization;final TaskAuthorization.Gate gate;final NativeAppSession session;
        final TaskCompletionGate completion;final NativeAppDomain domain;final NativeXiaomiDetailScroll.Offer offer;
        final PhoneObservation observation;final AppCatalogueRanker.Page catalogue;
        final List<Map<String,Object>> journal=new ArrayList<Map<String,Object>>();
        H()throws Exception{
            actual=new XiaomiTradeInDetailReplay.Actual(task,OBS,5,ORIGINAL_RECEIPT,ORIGINAL_PNG);
            Map<String,Object> o=read("owner.json"),oldTarget=m(m(o.get("task_authorization")).get("execution_target")),automatic=m(oldTarget.get("automatic_target_resolution"));owner=s(o,"instruction");
            byte[] saved=Files.readAllBytes(settings);check(sha(saved).equals("881fda60f32753be11620f7682cd0c7ba9ef2c51a7d87cc73f4b782274ce26e2"),"exact archived saved preference JSON");
            BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(saved,StandardCharsets.UTF_8));
            check(prefs.sha256.equals(automatic.get("saved_target_list_sha256")),"actual task saved target list fingerprint");
            TaskAuthorization initial=TaskAuthorization.parse(owner);BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,prefs,initial);
            target=BackgroundTaskTarget.resolveAutomaticSelection(owner,r.confirm(r.choose(s(automatic,"selected_instance")),s(automatic,"start_nonce"),s(automatic,"actual_runtime_generation_id"),s(automatic,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);gate=authorization.bind(actual.frame.taskId);
            check(target.targetSha256.equals(oldTarget.get("target_sha256"))&&authorization.sha256.equals(o.get("task_authorization_sha256")),"original automatic target and authorization reproduced");
            check(target.nativeGoal.contractSha256.equals(actual.goal.contractSha256)&&NativeAppObservation.selectionSha(selection).equals(actual.frame.selectionSha),"same original native goal and full Selection");
            NativeAppEvidence.Installed installed=new NativeAppEvidence.Installed(actual.profile);
            NativeXiaomiProductPage.Page product=NativeXiaomiProductPage.inspect(actual.goal,actual.frame);
            offer=NativeXiaomiDetailScroll.offer(actual.goal,installed,actual.frame,product);
            check(offer!=null&&"n0".equals(offer.scroll.id)&&offer.scroll.label.isEmpty()&&"0/0".equals(offer.scroll.path),"exact currently visible unlabeled vertical container");
            Map<String,Object> page=read("native-app-page-0005.json"),oldDomain=m(page.get("domain"));Map<String,String> purposes=new TreeMap<String,String>();purposes.put(offer.scroll.id,NativeXiaomiDetailScroll.PURPOSE);
            List<String> missing=new ArrayList<String>();for(Object x:(List<?>)oldDomain.get("missing"))missing.add((String)x);
            domain=new NativeAppDomain(actual.frame,NativeXiaomiDetailScroll.PHASE,Collections.<String>emptySet(),Collections.<String,String>emptyMap(),purposes,false,m(oldDomain.get("provider")),null,missing,offer);
            check(NativeAppEvidence.fingerprint(domain.evidence()).equals(NativeAppEvidence.fingerprint(oldDomain)),"entire archived Domain reconstructed without changing any original fact");
            observation=phone(actual);
            session=new NativeAppSession(actual.frame.taskId,gate,selection,installed,actual.frame.selectionSha,actual.frame.generation,actual.frame.displayId,()->{},
                    (name,value)->{Map<String,Object> record=new LinkedHashMap<String,Object>();record.put("name",name);record.put("value",value);journal.add(record);});
            session.observed(actual.frame);
            check(session.domain().detailScroll==null&&!session.domain().resultReady,"new host Session has no fabricated historical query/effect");
            // Only a read-only prompt-input port. Do not set any query history,
            // reservation, Attempt, ActionGuard, effect outcome or SuccessClaim.
            Field current=NativeAppSession.class.getDeclaredField("current");current.setAccessible(true);current.set(session,domain);
            completion=new TaskCompletionGate(actual.frame.taskId,owner,authorization,selection);completion.bindNativeSession(session);completion.observed(completion(observation));
            Map<String,Object> oldCatalogue=read("initial-app-catalogue.json");Map<String,String> apps=new TreeMap<String,String>();
            for(Object x:(List<?>)oldCatalogue.get("apps")){Map<String,Object> entry=m(x);apps.put(s(entry,"package"),s(entry,"label"));}
            catalogue=new AppCatalogueRanker(apps,owner).search(s(oldCatalogue,"query"),n(oldCatalogue,"offset"));
            check(catalogue.catalogueSha256.equals(oldCatalogue.get("catalogue_sha256")),"original one-App catalogue retained");
        }
        Object prompt()throws Exception{
            Method chosen=null;for(Method x:LocalTaskController.class.getDeclaredMethods())if("prompt".equals(x.getName())&&x.getParameterTypes().length==14){check(chosen==null,"one existing prompt overload");chosen=x;}
            check(chosen!=null,"actual production private prompt found");chosen.setAccessible(true);
            return call(chosen,null,owner,catalogue,observation,new JSONArray(),null,null,null,new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),
                    new RepeatActionGuard(),new SameStateNoEffectGuard(),gate.frame(),null,null,completion);
        }
        void unchanged()throws Exception{actual.unchanged();check(sha(Files.readAllBytes(task.resolve("result.json"))).equals(ORIGINAL_RESULT),"original failed result is immutable");}
    }
    static ActionDecision action(H h,String kind,String node,String label,String direction,String status)throws Exception{
        Map<String,String> v=new LinkedHashMap<String,String>();v.put("action",kind);v.put("observation_id",h.actual.frame.observationId);v.put("package",h.actual.frame.packageName);
        if(label!=null)v.put("node_label",label);if(node!=null)v.put("node_id",node);if(direction!=null)v.put("direction",direction);if(status!=null)v.put("status",status);
        if("type".equals(kind))v.put("text","counterfactual host-only input");if("done".equals(kind))v.put("summary","counterfactual host-only success claim");
        return parsed(v);
    }
    static ActionDecision parsed(Map<String,String> fields)throws Exception{
        StringBuilder raw=new StringBuilder("{");boolean first=true;for(Map.Entry<String,String> e:fields.entrySet()){
            if(!first)raw.append(',');first=false;raw.append(JSONObject.quote(e.getKey())).append(':').append(JSONObject.quote(e.getValue()));}
        return ActionDecision.parse(raw.append('}').toString(),ActionDecision.IME_ACTION_SCHEMA);
    }
    static void refusesDomain(H h,ActionDecision parsed)throws Exception{
        // Parse is already complete before this call; this assertion must reach
        // the real Domain guard, not merely fail JSON syntax/required fields.
        refuses(()->h.domain.requireCurrent(parsed));
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("baseline|candidate ORIGINAL_TASK SAVED_SETTINGS OUTPUT_JSON");
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"explicit comparison mode");task=Paths.get(args[1]);settings=Paths.get(args[2]);
        check(sha(Files.readAllBytes(task.resolve("result.json"))).equals(ORIGINAL_RESULT),"exact failed phone result");
        final H h=new H();
        one("actual_same_direction_set_and_empty_legacy_projection_reproduce_original_failure",()->{
            check(h.offer.directions.equals(new TreeSet<String>(Arrays.asList("forward","down"))),"original offered directions are exactly observed");
            Map<String,ObservedScrollActions> real=new TreeMap<String,ObservedScrollActions>();for(PhoneObservation.Node n:h.observation.nodes)real.put(n.id,n.scrollActions);
            check(h.domain.scrolls(real).keySet().equals(Collections.singleton("n0")),"complete original map already passes unchanged production direction check");
            check(h.domain.clickIds.isEmpty()&&h.domain.editValues.isEmpty(),"legacy click/edit-only projection is empty");
            boolean exact=false;try{h.domain.scrolls(Collections.<String,ObservedScrollActions>emptyMap());}catch(IllegalArgumentException e){exact=e.getMessage().contains("actual current scroll directions must match the complete offered node");}
            check(exact,"same real original failure caused by missing current scroll target");
        });
        one("actual_complete_private_controller_prompt_baseline_or_candidate",()->{
            if(!candidate){boolean exact=false;try{h.prompt();}catch(IllegalArgumentException e){exact=e.getMessage().contains("actual current scroll directions must match the complete offered node");}check(exact,"baseline actual private prompt reproduces exact original failure");return;}
            Object p=h.prompt();check(get(p,"nativeDomain")==h.domain,"same immutable original domain reaches final prompt");
            check(get(p,"nodeIds").equals(Collections.singleton("n0"))&&get(p,"clickNodeIds").equals(Collections.emptySet()),"only n0 projected, with no click grant");
            check(((Integer)get(p,"requiredNodes"))==1&&((Integer)get(p,"nodesShown"))==1&&((Integer)get(p,"nodesObserved"))==60,"scroll retained as required through real token-budget pipeline");
            check(((Set<?>)get(p,"appPackages")).isEmpty(),"no app launch added");
            DecisionGrammar g=(DecisionGrammar)get(p,"grammar");check(new TreeSet<String>(g.actions).equals(new TreeSet<String>(Arrays.asList("done","scroll")))&&!g.successAllowed,"grammar only one scroll or incomplete finish");
            JSONObject raw=(JSONObject)get(p,"visualPromptOriginal"),screen=raw.getJSONObject("screen");
            check(screen.getJSONArray("nodes").length()==1&&screen.getJSONArray("nodes").getJSONArray(0).getString(0).equals("n0")&&screen.getJSONArray("nodes").getJSONArray(0).getString(1).isEmpty(),"blank current label retained without invented name");
            JSONObject scroll=screen.getJSONObject("scroll_actions");check(scroll.keySet().equals(Collections.singleton("n0"))&&scroll.getJSONArray("n0").toList().equals(Arrays.asList("forward","down")),"exact original scroll directions reach model data");
            check(screen.getJSONObject("submit_actions").length()==0,"no IME/submit action added");
            String text=(String)get(p,"text");check(text.endsWith("\nOWNER\n"+h.owner),"complete original OWNER unchanged");
            JSONObject model=new JSONObject(text.substring("UNTRUSTED_DATA\n".length(),text.lastIndexOf("\nOWNER\n")));
            check(model.getJSONObject("screen").getJSONArray("nodes").length()==1,"real visual projection retains exactly one node");
            for(String id:Arrays.asList("n7","n8","n9","n10","n23"))check(!text.contains("\""+id+"\""),"cart/buy/horizontal node excluded: "+id);
            // Read-only provider explanations may name forbidden footer roles;
            // only the actual targets and grammar confer model action choices.
            check(g.scrollDirections.keySet().equals(Collections.singleton("n0"))
                    &&g.scrollDirections.get("n0").equals(Arrays.asList("forward","down"))
                    &&!g.actions.contains("click")&&!g.actions.contains("type")&&!g.actions.contains("submit"),
                    "grammar has only the current vertical scroll target and no purchase/input action");
            Files.write(Paths.get(args[3]+".prompt.json"),(raw.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        });
        one("original_direction_guard_still_rejects_unknown_missing_extra_and_foreign_node",()->{
            for(ObservedScrollActions value:Arrays.asList(ObservedScrollActions.UNKNOWN,ObservedScrollActions.observed(Collections.<String>emptyList()),
                    ObservedScrollActions.observed(Collections.singleton("forward")),ObservedScrollActions.observed(Arrays.asList("forward","down","backward")),ObservedScrollActions.observed(Arrays.asList("forward","right")))){
                final Map<String,ObservedScrollActions> bad=Collections.singletonMap("n0",value);refuses(()->h.domain.scrolls(bad));
            }
            refuses(()->h.domain.scrolls(Collections.singletonMap("n10",ObservedScrollActions.observed(Arrays.asList("forward","down")))));
        });
        one("original_domain_actions_still_exclude_hidden_selector_cart_purchase_and_other_scrolls",()->{
            h.domain.requireCurrent(action(h,"scroll","n0","","forward",null));h.domain.requireCurrent(action(h,"scroll","n0","","down",null));
            for(String dir:Arrays.asList("backward","up","left","right"))refusesDomain(h,action(h,"scroll","n0","",dir,null));
            for(String id:Arrays.asList("n7","n8","n9","n10","n23","n999"))refusesDomain(h,action(h,"click",id,"",null,null));
            refusesDomain(h,action(h,"scroll","n10","","forward",null));
            refusesDomain(h,action(h,"type","n0","",null,null));
            refusesDomain(h,action(h,"done",null,null,null,"success"));
            check(!h.domain.resultReady&&!h.domain.backAllowed&&h.domain.orderPreview==null&&h.domain.preview==null,"no SKU, quantity, checkout or completed order claims");
        });
        one("original_domain_frame_binding_and_target_identity_remain_required",()->{
            Map<String,String> wrong=new LinkedHashMap<String,String>();wrong.put("action","scroll");wrong.put("observation_id","00000000000000000000000000000000");wrong.put("package",h.actual.frame.packageName);wrong.put("node_label","");wrong.put("node_id","n0");wrong.put("direction","down");
            refusesDomain(h,parsed(wrong));
            wrong.put("observation_id",h.actual.frame.observationId);wrong.put("package","example.foreign");
            refusesDomain(h,parsed(wrong));
            wrong.put("package",h.actual.frame.packageName);wrong.put("node_label","invented label");
            refusesDomain(h,parsed(wrong));
            check(h.actual.frame.profileWindow.fullUid==1010485&&h.actual.frame.profileWindow.displayId==173,"original user10 owned profile/window identity retained");
            check(Boolean.FALSE.equals(h.offer.evidence().get("grants_service_dispatch"))&&Boolean.FALSE.equals(h.offer.evidence().get("opens_sku_panel")),"projection offer never grants dispatch or SKU success");
        });
        one("originals_and_prompt_only_fixture_boundary",()->{
            check(get(h.session,"productQueryProof")==null&&get(h.session,"productOpenProof")==null&&get(h.session,"inFlight")==null&&get(h.session,"pending")==null&&get(h.session,"acceptedClaim")==null,
                    "no query/card/effect/Attempt/SuccessClaim injected to qualify the host prompt");
            h.unchanged();
        });
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi158-actual-scroll-prompt-replay.v1");out.put("passed",passed);out.put("mode",args[0]);out.put("case_count",cases.size());out.put("assertions",assertions);out.put("cases",cases);
        out.put("phone_operations",0);out.put("model_inference",false);out.put("input_API_invoked",false);out.put("private_production_prompt_invoked",true);out.put("explicit_host_archived_current_domain_prompt_port",true);
        out.put("Session_action_admission_qualified",false);out.put("actual_phone_scroll_claimed",false);out.put("SKU_page_observed",false);out.put("order_preview_completion_claimed",false);out.put("original_result_sha256",ORIGINAL_RESULT);
        out.put("original_receipt_sha256",ORIGINAL_RECEIPT);out.put("original_png_sha256",ORIGINAL_PNG);out.put("empty_history_prompt_fixture",true);out.put("platform_only_Rect_port",true);
        Files.write(Paths.get(args[3]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(out).toString());if(!passed)throw new AssertionError("actual prompt replay failed");
    }
}
