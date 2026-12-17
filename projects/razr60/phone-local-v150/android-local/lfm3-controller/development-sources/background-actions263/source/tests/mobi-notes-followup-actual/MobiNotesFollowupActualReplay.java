package org.trillionnium.hepta.local;

import android.graphics.Rect;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Archived inputs only. Replays recorded accepted actions into the original
 * completion checker, never into Android or an input API. A private immutable
 * child-label constructor restores only original retained descendant text and
 * verified hashes/spans. No live NodeRef, Service, inference or success is made. */
public final class MobiNotesFollowupActualReplay {
    interface Work {void run() throws Exception;}
    static boolean candidate;
    static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static final List<Map<String,Object>> measurements=new ArrayList<Map<String,Object>>();
    static final Set<String> hostNullOmissions=new TreeSet<String>();
    static final String MOBI_TASK="debd54f6192348c4bd3565b0cee3fa39";
    static final String NOTES_TASK="82740abb9e1b49fa9cc7a1004725f133";
    static Path mobiTask,notesTask,mobiSettings,notesSettings,nativeRoot,out;
    static final LocalRuntimeConfig MOBI=new LocalRuntimeConfig(ModelProfile.named("minicpm47-35b-a3b-mobi047"),"npu",8192,4);
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void one(String name,Work work){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);cases.add(row);int before=assertions;
        try{work.run();row.put("passed",true);}catch(Throwable x){row.put("passed",false);row.put("error",x.toString());x.printStackTrace();}
        row.put("assertions",assertions-before);}
    static void refuses(Work work)throws Exception{boolean failed=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException expected){failed=true;}
        check(failed,"changed/foreign inputs must be refused");}
    static JSONObject read(Path p)throws Exception{return new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8));}
    static JSONObject copy(JSONObject v){return new JSONObject(v.toString());}
    static String sha(byte[] b){return MobiMindContract.sha(b);}
    static String sha(String s){return sha(s.getBytes(StandardCharsets.UTF_8));}
    static Object get(Object o,String key)throws Exception{Field f=o.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(o);}
    static Object maybe(Object o,String key)throws Exception{try{return get(o,key);}catch(NoSuchFieldException absent){return null;}}
    static Method method(Class<?> c,String name,Class<?>...types)throws Exception{Method m=c.getDeclaredMethod(name,types);m.setAccessible(true);return m;}
    static Object call(Method m,Object receiver,Object...args)throws Exception{try{return m.invoke(receiver,args);}catch(InvocationTargetException x){Throwable t=x.getCause();if(t instanceof Exception)throw (Exception)t;if(t instanceof Error)throw (Error)t;throw x;}}
    static String str(JSONObject v,String key){return v.isNull(key)?null:v.getString(key);}
    static int[] ints(JSONArray a){return new int[]{a.getInt(0),a.getInt(1),a.getInt(2),a.getInt(3)};}
    static Rect rect(JSONArray a){int[] b=ints(a);return new Rect(b[0],b[1],b[2],b[3]);}
    static List<String> strings(JSONArray a){List<String> s=new ArrayList<String>();if(a!=null)for(int i=0;i<a.length();i++)s.add(a.getString(i));return s;}
    static boolean sameJson(Object a,Object b){
        if(a instanceof JSONObject)a=((JSONObject)a).toMap();if(b instanceof JSONObject)b=((JSONObject)b).toMap();
        if(a instanceof JSONArray)a=((JSONArray)a).toList();if(b instanceof JSONArray)b=((JSONArray)b).toList();
        if(a instanceof Map&&b instanceof Map){Map<?,?> x=(Map<?,?>)a,y=(Map<?,?>)b;if(!x.keySet().equals(y.keySet()))return false;
            for(Object k:x.keySet())if(!sameJson(x.get(k),y.get(k)))return false;return true;}
        if(a instanceof List&&b instanceof List){List<?> x=(List<?>)a,y=(List<?>)b;if(x.size()!=y.size())return false;
            for(int i=0;i<x.size();i++)if(!sameJson(x.get(i),y.get(i)))return false;return true;}
        if(a==JSONObject.NULL)a=null;if(b==JSONObject.NULL)b=null;
        if(a instanceof Number&&b instanceof Number)return a.toString().equals(b.toString());
        return Objects.equals(a,b);
    }
    static boolean sameAndroidMapJson(Object current,Object archived,String path){
        if(current instanceof JSONObject)current=((JSONObject)current).toMap();if(archived instanceof JSONObject)archived=((JSONObject)archived).toMap();
        if(current instanceof JSONArray)current=((JSONArray)current).toList();if(archived instanceof JSONArray)archived=((JSONArray)archived).toList();
        if(current instanceof Map&&archived instanceof Map){
            Map<?,?> a=(Map<?,?>)current,b=(Map<?,?>)archived;if(!b.keySet().containsAll(a.keySet()))return false;
            for(Object k:b.keySet()){
                if(!a.containsKey(k)){if(b.get(k)!=null)return false;hostNullOmissions.add(path+"/"+k);continue;}
                if(!sameAndroidMapJson(a.get(k),b.get(k),path+"/"+k))return false;
            }return true;
        }
        if(current instanceof List&&archived instanceof List){List<?> a=(List<?>)current,b=(List<?>)archived;if(a.size()!=b.size())return false;
            for(int i=0;i<a.size();i++)if(!sameAndroidMapJson(a.get(i),b.get(i),path+"/"+i))return false;return true;}
        return sameJson(current,archived);
    }
    static JSONObject promptData(String text,String owner){
        String prefix="UNTRUSTED_DATA\n",suffix="\nOWNER\n"+owner;
        check(text.startsWith(prefix)&&text.endsWith(suffix),"complete unchanged original OWNER framing");
        return new JSONObject(text.substring(prefix.length(),text.length()-suffix.length()));
    }
    static NotesCompletionEvidence.Frame frame(PhoneObservation observation)throws Exception{
        return (NotesCompletionEvidence.Frame)call(method(LocalTaskController.class,"completionFrame",PhoneObservation.class),null,observation);
    }
    static String originalBase(JSONObject raw,int window){
        JSONArray b=raw.getJSONArray("bounds");String bounds="Rect("+b.getInt(0)+", "+b.getInt(1)+" - "+b.getInt(2)+", "+b.getInt(3)+")";
        String text=raw.optBoolean("password")?"<password>":raw.optString("text","")+"\u0001"+raw.optString("description","");
        return sha(raw.getString("package")+"\u0001"+window+"\u0001"+raw.getString("class_name")+"\u0001"+raw.optString("view_id","")+"\u0001"+bounds+"\u0001"+text+"\u0001"+
                raw.optBoolean("enabled",true)+"|"+raw.optBoolean("clickable")+"|"+raw.optBoolean("editable")+"|"+raw.optBoolean("scrollable"));
    }
    static ObservedChildText.Result child(JSONObject node,JSONObject observation,boolean verifyOriginal)throws Exception{
        String base=originalBase(node,observation.getInt("window_id"));
        if(!node.has("child_text_status")){
            ObservedChildText.Result v=ObservedChildText.notApplicable();
            if(verifyOriginal)check(v.bind(base).equals(node.getString("node_app_tree_sha256")),"original complete non-derived node signature");
            return v;
        }
        String status=node.getString("child_text_status"),label=node.optString("child_text",""),root=node.optString("child_text_root_signature","");
        if("empty".equals(status)){check(root.isEmpty(),"archived compact empty root signature omitted");root=base;}
        if("derived".equals(status))check(root.equals(base),"original derived parent base signature");
        List<ObservedChildText.Source> sources=new ArrayList<ObservedChildText.Source>();List<int[]> spans=new ArrayList<int[]>();
        JSONArray actualSources=node.optJSONArray("child_text_sources");StringBuilder joined=new StringBuilder();
        if(actualSources!=null)for(int i=0;i<actualSources.length();i++){
            JSONObject s=actualSources.getJSONObject(i);String path=node.getJSONObject("native_tree_position").getString("path")+"/"+s.getString("descendant_path");
            JSONObject descendant=null;JSONArray all=observation.getJSONArray("nodes");
            for(int k=0;k<all.length();k++){JSONObject n=all.getJSONObject(k);JSONObject p=n.optJSONObject("native_tree_position");
                if(p!=null&&path.equals(p.getString("path"))){check(descendant==null,"unique original descendant path");descendant=n;}}
            check(descendant!=null,"actual retained original descendant required; no invented text/span");
            String raw=descendant.optString(s.getString("property"),"");
            ObservedChildText.Source source=new ObservedChildText.Source(s.getString("descendant_path"),s.getString("property"),raw,s.getString("node_signature"),s.getString("view_id"));
            check(source.textSha256.equals(s.getString("text_sha256"))&&originalBase(descendant,observation.getInt("window_id")).equals(s.getString("node_signature")),
                    "original full descendant text and native base signature verified");
            check(descendant.optString("view_id","").equals(s.getString("view_id")),"source resource membership unchanged");sources.add(source);
            String value=raw.trim(),separator=joined.length()==0?"":" · ";int available=ObservedChildText.MAX_CHARACTERS-joined.length()-separator.length();
            check(available>0&&!value.isEmpty(),"original collector retained this nonempty source");
            String part=value;if(part.length()>available){int end=Math.max(0,available-1);if(end>0&&Character.isHighSurrogate(part.charAt(end-1)))end--;part=part.substring(0,end)+"…";}
            joined.append(separator);int begin=joined.length();joined.append(part);spans.add(new int[]{begin,begin+part.length()-(part.length()<value.length()?1:0)});
        }
        if("derived".equals(status))check(label.equals(joined.toString()),"exact archived label recovered from its original descendant strings");
        Constructor<ObservedChildText.Result> ctor=ObservedChildText.Result.class.getDeclaredConstructor(String.class,String.class,boolean.class,int.class,List.class,List.class,String.class,boolean.class);
        ctor.setAccessible(true);ObservedChildText.Result v=ctor.newInstance(label,status,node.optBoolean("child_text_truncated"),node.getInt("child_text_visited"),sources,spans,root,node.getBoolean("child_text_sources_complete"));
        if(verifyOriginal)check(v.bind(base).equals(node.getString("node_app_tree_sha256")),"full original composite node hash unchanged");
        return v;
    }
    static PhoneObservation phone(Path dir,JSONObject raw,String ownerSha)throws Exception{return phone(dir,raw,ownerSha,true);}
    static PhoneObservation phone(Path dir,JSONObject raw,String ownerSha,boolean verifyOriginal)throws Exception{
        JSONObject w=raw.getJSONObject("window"),bg=raw.getJSONObject("background_session"),cs=raw.getJSONObject("collection");
        List<PhoneObservation.Node> nodes=new ArrayList<PhoneObservation.Node>();
        JSONArray rows=raw.getJSONArray("nodes");
        for(int i=0;i<rows.length();i++){
            JSONObject n=rows.getJSONObject(i),pos=n.optJSONObject("native_tree_position"),sel=n.optJSONObject("native_selection_state"),ime=n.getJSONObject("ime_enter");
            ObservedChildText.Result child=child(n,raw,verifyOriginal);
            ObservedScrollActions scroll=n.getBoolean("scroll_actions_observed")?ObservedScrollActions.observed(strings(n.optJSONArray("scroll_directions"))):ObservedScrollActions.UNKNOWN;
            ObservedImeEnter enter=!ime.getBoolean("observed")?ObservedImeEnter.UNKNOWN:ime.getBoolean("present")?ObservedImeEnter.present(str(ime,"action_label")):ObservedImeEnter.ABSENT;
            PhoneObservation.Node node=new PhoneObservation.Node(n.getString("id"),n.getString("package"),n.getString("class_name"),n.optString("view_id",""),
                    n.optString("text",""),n.optString("description",""),rect(n.getJSONArray("bounds")),n.optBoolean("clickable"),n.optBoolean("editable"),n.optBoolean("scrollable"),
                    n.optBoolean("enabled",true),n.optBoolean("focused"),n.optBoolean("password"),child,scroll,enter,str(n,"input_text_sha256"),n.getBoolean("submit_available"),
                    str(n,"node_app_tree_sha256"),pos==null?null:pos.getString("path"),pos==null?null:pos.getString("parent_class"),
                    sel==null?null:sel.getBoolean("selected"),sel==null?null:sel.getBoolean("checkable"),sel==null?null:sel.getBoolean("checked"));
            check(sameJson(enter.evidence(),n.getJSONObject("ime_enter")),"complete original typed IME map includes null values");
            JSONObject nodeJson=node.json(),fullIme=new JSONObject();for(Map.Entry<String,Object> e:enter.evidence().entrySet())fullIme.put(e.getKey(),e.getValue()==null?JSONObject.NULL:e.getValue());
            // org.json 20240303 Map constructor drops null entries, unlike the
            // Android producer. Compare the full original typed map, then its
            // explicit null-preserving test serialization; no Node is changed.
            nodeJson.put("ime_enter",fullIme);
            check(sameJson(nodeJson,n),"all original node fields survive archived reconstruction, including source digests");nodes.add(node);
        }
        PhoneObservation.CollectionStats stats=new PhoneObservation.CollectionStats(cs.getInt("visit_limit"),cs.getInt("node_limit"),cs.getInt("text_utf16_exclusive_limit"),
                cs.getInt("visited_nodes"),cs.getInt("retained_nodes"),cs.getInt("retained_text_utf16"),cs.getInt("pending_nodes_at_stop"),cs.getInt("nodes_omitted_by_node_limit"),
                cs.getInt("nodes_omitted_by_text_limit"),cs.getLong("child_slots_omitted_by_traversal_limit"),cs.getLong("elapsed_ms"));
        check(sameJson(stats.json(),cs),"all original traversal counters retained");
        JSONObject selection=copy(bg);selection.remove("generation");selection.remove("display_id");
        Map<String,Object> capture=raw.getJSONObject("capture").toMap();
        for(String k:new ArrayList<String>(capture.keySet()))if(capture.get(k) instanceof Number)capture.put(k,Long.valueOf(((Number)capture.get(k)).longValue()));
        Path png=dir.resolve(raw.getString("observation_id")+".png");
        check(sha(Files.readAllBytes(png)).equals(raw.getString("screen_sha256")),"original full PNG hash; no pixel collection rerun");
        ObservedWindowMetadata metadata=ObservedWindowMetadata.observed(ints(w.getJSONArray("root_bounds")),w.getString("root_class"),w.getInt("type"),w.getInt("display_id"),
                ints(w.getJSONArray("bounds")),w.getString("title"));
        ImeVisibility ime=raw.isNull("ime_visible")?ImeVisibility.UNKNOWN:raw.getBoolean("ime_visible")?ImeVisibility.VISIBLE:ImeVisibility.HIDDEN;
        return new PhoneObservation(raw.getString("observation_id"),raw.getString("package"),raw.getLong("captured_elapsed_ms"),raw.getInt("screen_width"),
                raw.getInt("screen_height"),raw.getInt("rotation"),raw.getInt("window_id"),rect(w.getJSONArray("bounds")),png.toFile(),raw.getString("screen_sha256"),
                raw.getString("observation_state_sha256"),new ObservationState(raw.getString("app_tree_sha256"),ime),metadata,raw.getBoolean("nodes_truncated"),nodes,
                bg.getString("generation"),bg.getString("bootstrap_package"),strings(bg.getJSONArray("allowed_packages")),stats,selection,ownerSha,capture);
    }

    static final class H {
        final Path dir;final JSONObject ownerRecord;final String owner,task;
        final TaskAuthorization authorization;final TaskAuthorization.Gate gate;final TaskCompletionGate completion;
        final BackgroundSession.Selection selection;final NotesCompletionEvidence.Installed installedIdentity;
        final PhoneObservation observation;final NotesCompletionEvidence.Frame current;
        final NotesTaskPhaseGuard.Projection phase;final AppCatalogueRanker.Page catalogue;
        final JSONArray history;final LastModelDecisionProjection lastDecision;final ObservedTransitionProjection.Transition transition;
        final JSONObject archivedSource;final int step;
        H(Path dir,Path settings,int currentStep)throws Exception{
            this.dir=dir;step=currentStep;ownerRecord=read(dir.resolve("owner.json"));owner=ownerRecord.getString("instruction");task=ownerRecord.getString("task_id");
            check(sha(owner).equals(ownerRecord.getString("instruction_utf8_sha256")),"exact archived immutable OWNER digest");
            JSONObject oldTarget=ownerRecord.getJSONObject("task_authorization").getJSONObject("execution_target"),auto=oldTarget.getJSONObject("automatic_target_resolution");
            BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(Files.readAllBytes(settings),StandardCharsets.UTF_8));
            check(prefs.sha256.equals(auto.getString("saved_target_list_sha256")),"actual task original saved preference fingerprint");
            TaskAuthorization initial=TaskAuthorization.parse(owner);BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,prefs,initial);
            BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(owner,r.confirm(r.choose(auto.getString("selected_instance")),auto.getString("start_nonce"),
                    auto.getString("actual_runtime_generation_id"),auto.getString("actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,false,true);
            authorization=initial.forExecutionSelection(selection);gate=authorization.bind(task);
            check(target.targetSha256.equals(oldTarget.getString("target_sha256"))&&authorization.sha256.equals(ownerRecord.getString("task_authorization_sha256")),
                    "exact actual saved selection and task authorization reconstructed");
            completion=new TaskCompletionGate(task,owner,authorization,selection);
            check(completion.contract.contractSha256.equals(ownerRecord.getJSONObject("completion_contract").getString("contract_sha256")),"same original complete task contract");
            JSONObject installed=read(dir.resolve("completion-installed-identity.json"));Map<String,String> hashes=new TreeMap<String,String>();
            for(String k:installed.getJSONObject("apk_hashes").keySet())hashes.put(k,installed.getJSONObject("apk_hashes").getString(k));
            installedIdentity=new NotesCompletionEvidence.Installed(installed.getString("package"),installed.getInt("uid"),hashes);completion.bindInstalled(installedIdentity);
            PhoneObservation first=phone(dir,read(dir.resolve("step-01-before.json")),sha(owner));completion.observed(frame(first));
            LastModelDecisionProjection last=null;ObservedTransitionProjection.Transition trans=null;
            List<JSONObject> previous=new ArrayList<JSONObject>();
            for(int i=1;i<step;i++){
                JSONObject record=read(dir.resolve(String.format(Locale.ROOT,"step-%02d-action.json",i)));
                check(record.getBoolean("model_issued"),"every replayed action came from actual model receipt");
                PhoneObservation before=phone(dir,read(dir.resolve(String.format(Locale.ROOT,"step-%02d-before.json",i))),sha(owner));
                Path afterFile=dir.resolve(String.format(Locale.ROOT,"step-%02d-after.json",i));
                if(!Files.exists(afterFile))afterFile=dir.resolve(String.format(Locale.ROOT,"step-%02d-before.json",i+1));
                PhoneObservation after=phone(dir,read(afterFile),sha(owner));
                ActionDecision action=ActionDecision.parse(record.getJSONObject("action").toString(),ActionDecision.FIXED_INTENT_ACTION_SCHEMA);
                JSONObject fixed=record.optJSONObject("fixed_intent");
                completion.action(i,record.getString("model_run_id"),action,record.getBoolean("accepted"),record.getBoolean("dispatched"),record.getBoolean("stale"),
                        frame(before),frame(after),fixed==null?null:fixed.toMap());
                LastModelDecisionProjection next=LastModelDecisionProjection.fromOutcome(task,i,record.getString("model_run_id"),before.id,action,
                        record.getBoolean("accepted"),record.getBoolean("dispatched"),record.getBoolean("stale"));if(next!=null)last=next;
                trans=(ObservedTransitionProjection.Transition)call(method(LocalTaskController.class,"observedTransition",int.class,PhoneObservation.class,PhoneObservation.class),null,i,before,after);
                previous.add(historyRow(i,record,action,before,after));
            }
            observation=phone(dir,read(dir.resolve(String.format(Locale.ROOT,"step-%02d-before.json",step))),sha(owner));current=frame(observation);completion.observed(current);
            gate.observed(observation.packageName,observation.id);
            phase=new NotesTaskPhaseGuard(task,authorization).prepare(completion,current);
            Path source=dir.resolve(String.format(Locale.ROOT,"step-%02d-notes-prompt-source-0.json",step));
            archivedSource=Files.exists(source)?read(source).getJSONObject("original_controller_data"):null;
            // Mobi has original prompt-source history, which is replayed without
            // removing any row. Notes155 uses a projection of its actual action
            // records solely for the runtime-independent follow-up view probe.
            history=archivedSource!=null?new JSONArray(archivedSource.getJSONArray("events").toString()):new JSONArray(previous);
            lastDecision=last;transition=trans;
            JSONObject cat=read(dir.resolve("initial-app-catalogue.json"));Map<String,String> apps=new TreeMap<String,String>();
            for(Object x:cat.getJSONArray("apps").toList()){Map<?,?> a=(Map<?,?>)x;apps.put((String)a.get("package"),(String)a.get("label"));}
            catalogue=new AppCatalogueRanker(apps,owner).search(cat.getString("query"),cat.getInt("offset"));
            check(catalogue.catalogueSha256.equals(cat.getString("catalogue_sha256")),"actual original catalogue unchanged");
        }
        Object prompt(LocalRuntimeConfig config,JSONObject repair)throws Exception{
            Method chosen=null;for(Method m:LocalTaskController.class.getDeclaredMethods())if(m.getName().equals("prompt")&&m.getParameterTypes().length==14){check(chosen==null,"unique production prompt");chosen=m;}
            check(chosen!=null,"actual private controller prompt located");chosen.setAccessible(true);
            return call(chosen,null,owner,catalogue,observation,history,transition,lastDecision,repair,config,new RepeatActionGuard(),new SameStateNoEffectGuard(),gate.frame(),null,
                    Collections.<String,org.trillionnium.hepta.background.FixedIntentTarget>emptyMap(),completion);
        }
        Object view(Object pf)throws Exception{return maybe(pf,"mobiNotesFollowup");}
    }
    static JSONObject historyRow(int step,JSONObject record,ActionDecision action,PhoneObservation before,PhoneObservation after)throws Exception{
        JSONObject v=new JSONObject().put("step",step).put("action",action.action).put("before_package",before.packageName).put("target_package",action.packageName)
                .put("package_after",after.packageName).put("model_issued",record.getBoolean("model_issued")).put("accepted",record.getBoolean("accepted"))
                .put("dispatched",record.getBoolean("dispatched")).put("stale",record.getBoolean("stale")).put("detail",record.getString("detail"))
                .put("observation_after",after.id).put("ime_visible_before",before.state.imeVisibility.value()).put("ime_visible_after",after.state.imeVisibility.value());
        if(action.nodeId!=null)v.put("node_id",action.nodeId);if(action.nodeLabel!=null)v.put("node_label",action.nodeLabel);if(action.text!=null)v.put("text",action.text);
        return v;
    }
    static Object create(H h,Object pf,JSONObject original,LocalRuntimeConfig config,NotesTaskPhaseGuard.Projection phase,
            NotesCompletionEvidence.Frame frame,DecisionGrammar grammar)throws Exception{
        Class<?> c=Class.forName("org.trillionnium.hepta.local.MobiNotesFollowupPrompt");
        return call(method(c,"create",LocalRuntimeConfig.class,String.class,TaskAuthorization.Frame.class,TaskCompletionGate.class,
                NotesTaskPhaseGuard.Projection.class,NotesCompletionEvidence.Frame.class,DecisionGrammar.class,JSONObject.class),
                null,config,h.owner,grammar.authorization,h.completion,phase,frame,grammar,original);
    }
    static String system(Object view)throws Exception{return (String)call(method(view.getClass(),"budgetSystem"),view);}
    static String request(Object view,H h,DecisionGrammar grammar,NotesCompletionEvidence.Frame frame,String text,TaskAuthorization.Gate gate,LocalRuntimeConfig config,String owner,boolean nativeApp)throws Exception{
        return (String)call(method(view.getClass(),"requireRequest",LocalRuntimeConfig.class,String.class,DecisionGrammar.class,TaskAuthorization.Gate.class,
                NotesCompletionEvidence.Frame.class,String.class,boolean.class),view,config,owner,grammar,gate,frame,text,nativeApp);
    }
    static JSONObject audit(Object view,JSONObject original)throws Exception{return (JSONObject)call(method(view.getClass(),"audit",JSONObject.class),view,original);}
    static Object probe(H h,String label)throws Exception{
        Object pf=h.prompt(MOBI,null);DecisionGrammar g=(DecisionGrammar)get(pf,"grammar");String text=(String)get(pf,"text");
        JSONObject original=(JSONObject)get(pf,"visualPromptOriginal"),model=promptData(text,h.owner);
        check(sameJson(original.getJSONObject("screen"),model.getJSONObject("screen")),"complete current screen/each node/all text unchanged");
        check(sameJson(original.getJSONArray("events"),model.getJSONArray("events")),"every actual history row remains");
        check(sameJson(VisualPromptProjection.project(original).getJSONObject("task_phase"),model.getJSONObject("task_phase")),"entire phase view unchanged");
        check(sameJson(VisualPromptProjection.project(original).getJSONObject("completion"),model.getJSONObject("completion")),"entire completion view unchanged");
        for(String key:new String[]{"last_transition","last_model_decision"})check(sameJson(original.opt(key),model.opt(key)),"complete "+key+" unchanged");
        if(h.archivedSource!=null)check(sameAndroidMapJson(original,h.archivedSource,"controller"),"actual private controller data faithfully reproduced except explicitly listed platform Map-null omissions");
        Object view=h.view(pf);String system;
        if(candidate){
            check(view!=null,"candidate activates only typed actual follow-up phase");
            system=system(view);
            check(system.equals(request(view,h,g,h.current,text,h.gate,MOBI,h.owner,false)),"budget and original generate entry use identical system/text");
            check(sameJson(model.getJSONArray("allowed_actions"),new JSONArray(g.actions)),"allowed_actions are copied from original grammar");
            check(!model.getJSONObject("task_authorization").getJSONObject("execution_target").has("automatic_target_resolution"),"only copy metadata path removed");
            check(!model.getJSONObject("background_session").has("owner_task_selection"),"only duplicate owner selection removed");
            check(original.getJSONObject("task_authorization").getJSONObject("execution_target").has("automatic_target_resolution")
                    &&original.getJSONObject("background_session").has("owner_task_selection"),"private original retains both complete metadata objects");
            JSONObject a=audit(view,original);check(sameJson(a.getJSONObject("original_controller_data"),original),"private audit retains whole original");
            check(!a.getBoolean("metadata_projection_filtered_screen_or_history")&&!a.getBoolean("grammar_or_dispatch_authority_changed"),"audit does not claim filtering or authority");
        }else{
            check(view==null,"baseline contains no follow-up helper");
            system=(String)call(method(LocalTaskController.class,"systemPrompt",LocalRuntimeConfig.class,boolean.class,DecisionGrammar.class),null,MOBI,false,g);
        }
        ConservativeTokenBudget budget=(ConservativeTokenBudget)get(pf,"budget"),same=ConservativeTokenBudget.estimate(system,text,MOBI);
        check(budget.systemBytesUpper==same.systemBytesUpper&&budget.promptBytesUpper==same.promptBytesUpper&&budget.mayAttemptNative()==same.mayAttemptNative(),
                "actual private prompt budget uses exact submitted model view");
        int controllerBytes=text.getBytes(StandardCharsets.UTF_8).length;
        long actualSystemBudget=-1,actualPromptBudget=-1;
        if(h.archivedSource!=null){
            // Exact Android-persisted source, not the host JSONObject(Map)
            // rendering. No key/value is normalized, filled or removed here.
            JSONObject actual=copy(h.archivedSource);String untouched=actual.toString();
            if(candidate){
                Object actualView=create(h,pf,actual,MOBI,h.phase,h.current,g);
                check(actualView!=null,"actual original Android source selects same typed view");
                text=(String)get(actualView,"text");model=promptData(text,h.owner);
                check(system.equals(system(actualView))&&system.equals(request(actualView,h,g,h.current,text,h.gate,MOBI,h.owner,false)),
                        "actual-source generate and budget systems exactly agree");
                ConservativeTokenBudget exactBudget=ConservativeTokenBudget.estimate(system,text,MOBI);
                actualSystemBudget=exactBudget.systemBytesUpper;actualPromptBudget=exactBudget.promptBytesUpper;
                check(exactBudget.mayAttemptNative(),"exact archived Android-source view has the original conservative admission budget");
                JSONObject completeProjected=VisualPromptProjection.project(actual);
                for(String k:new String[]{"screen","events","last_transition","last_model_decision","task_phase","completion"})
                    check(sameJson(completeProjected.opt(k),model.opt(k)),"all exact Android-source "+k+" retained including nulls");
                check(untouched.equals(actual.toString())&&sameJson(audit(actualView,actual).getJSONObject("original_controller_data"),h.archivedSource),
                        "complete original Android source unchanged and preserved");
            }else{
                JSONObject actualModel=VisualPromptProjection.project(actual);
                text="UNTRUSTED_DATA\n"+(String)call(method(LocalTaskController.class,"promptSections",JSONObject.class),null,actualModel)+"\nOWNER\n"+h.owner;
                model=promptData(text,h.owner);
            }
        }
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("fixture",label);m.put("phase",h.phase.phase);m.put("prompt_utf8_bytes",text.getBytes(StandardCharsets.UTF_8).length);
        m.put("actual_source_system_budget_bytes_upper",actualSystemBudget);m.put("actual_source_prompt_budget_bytes_upper",actualPromptBudget);
        m.put("system_utf8_bytes",system.getBytes(StandardCharsets.UTF_8).length);m.put("host_controller_prompt_utf8_bytes",controllerBytes);m.put("actual_android_source_preserved",h.archivedSource!=null);m.put("grammar_sha256",g.sha256);m.put("actions",g.actions);m.put("statuses",g.doneStatuses);
        m.put("visible_text_omitted",model.getJSONObject("screen").getInt("visible_text_omitted"));m.put("nodes",model.getJSONObject("screen").getJSONArray("nodes").length());m.put("events",model.getJSONArray("events").length());m.put("model_executed",false);measurements.add(m);
        Files.write(out.resolve(label+"-prompt.txt"),text.getBytes(StandardCharsets.UTF_8));Files.write(out.resolve(label+"-system.txt"),system.getBytes(StandardCharsets.UTF_8));
        Files.write(out.resolve(label+"-grammar.gbnf"),g.text.getBytes(StandardCharsets.UTF_8));Files.write(out.resolve(label+"-source.json"),(original.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        return pf;
    }
    static ActionDecision action(H h,String kind,String node,String label,String status)throws Exception{
        JSONObject v=new JSONObject().put("reason","宿主反例，未执行").put("action",kind).put("observation_id",h.observation.id).put("package",h.observation.packageName);
        if(node!=null)v.put("node_id",node).put("node_label",label);
        if("type".equals(kind)||"notes.create".equals(kind))v.put("text","明确反例");
        if("notes.create".equals(kind))v.put("app_label","Moto 笔记");
        if("wait".equals(kind))v.put("duration_ms",100);
        if("done".equals(kind))v.put("status",status).put("summary","仅宿主反例");
        return ActionDecision.parse(v.toString(),ActionDecision.FIXED_INTENT_ACTION_SCHEMA);
    }
    static void phaseRefuses(Object pf,ActionDecision action)throws Exception{
        NotesTaskPhaseGuard.Domain d=(NotesTaskPhaseGuard.Domain)get(pf,"phaseDomain");refuses(()->d.requireAction(action));
    }
    public static void main(String[] args)throws Exception{
        candidate="candidate".equals(args[0]);mobiTask=Paths.get(args[1]);mobiSettings=Paths.get(args[2]);notesTask=Paths.get(args[3]);notesSettings=Paths.get(args[4]);
        nativeRoot=Paths.get(args[5]);out=Paths.get(args[6]);Files.createDirectories(out);
        final H h=new H(mobiTask,mobiSettings,2);final Object[] initial=new Object[1];
        one("actual_debd_step2_complete_private_prompt",()->{
            initial[0]=probe(h,"mobi-step02");Object pf=initial[0];DecisionGrammar g=(DecisionGrammar)get(pf,"grammar");
            check(h.phase.phase.equals("leave_created_editor")&&h.observation.nodes.size()==11,"actual complete editor eleven nodes");
            check(g.actions.equals(Arrays.asList("back","wait","done"))&&!g.successAllowed,"original phase keeps model choice and refuses early success");
            check(g.sha256.equals("2455407fc1b22020845b020e5697bf531804777826ada992d5bb03fba20a6a93"),"exact actual native grammar unchanged");
            check(g.text.equals(new String(Files.readAllBytes(nativeRoot.resolve("505bef2b70364ba0a9e309a73b93684f/grammar.gbnf")),StandardCharsets.UTF_8)),"full native grammar bytes identical");
            String priorSystem=new String(Files.readAllBytes(nativeRoot.resolve("505bef2b70364ba0a9e309a73b93684f/system.txt")),StandardCharsets.UTF_8);
            JSONObject prior=promptData(new String(Files.readAllBytes(nativeRoot.resolve("505bef2b70364ba0a9e309a73b93684f/prompt.txt")),StandardCharsets.UTF_8),h.owner);
            check(priorSystem.getBytes(StandardCharsets.UTF_8).length==7415,"actual old system size");
            if(!candidate)check(sameAndroidMapJson(promptData((String)get(pf,"text"),h.owner),prior,"model"),"baseline actual model data reproduced except explicit host-null serialization differences");
            else check(((String)get(pf,"text")).getBytes(StandardCharsets.UTF_8).length<8849&&system(h.view(pf)).getBytes(StandardCharsets.UTF_8).length<7415,"strict byte reduction only, no token or speed claim");
            JSONObject record=read(mobiTask.resolve("step-02-action.json"));
            check(record.getBoolean("stale")&&!record.getBoolean("accepted")&&!record.getBoolean("dispatched"),"original correct back was stale and never executed");
        });
        one("actual_stale_history_all_rows_preserved",()->{H next=new H(mobiTask,mobiSettings,3);Object p=probe(next,"mobi-step03");
            check(next.phase.phase.equals("leave_created_editor")&&next.history.length()==2&&!next.completion.verified(next.current),"rejected historical back adds no save/reopen fact");
            check(!((DecisionGrammar)get(p,"grammar")).successAllowed,"current history does not invent success");});
        for(int step=2;step<=4;step++){final int n=step;one("actual_notes155_phase_"+step,()->{
            H other=new H(notesTask,notesSettings,n);Object p=probe(other,"notes155-step0"+n);
            String expected=n==2?"leave_created_editor":n==3?"reopen_saved_item":"verify_reopened_editor";
            check(expected.equals(other.phase.phase),"actual accepted create/back/click history produces original phase");
            DecisionGrammar g=(DecisionGrammar)get(p,"grammar");
            if(n==3){JSONObject sameScreen=promptData((String)get(p,"text"),other.owner).getJSONObject("screen");
                check(sameScreen.getInt("visible_text_omitted")==17&&sameScreen.getJSONArray("nodes").length()==40
                    &&sameScreen.getInt("nodes_omitted")==0&&sameScreen.getInt("editable_fields_omitted")==0&&!sameScreen.getBoolean("tree_truncated"),
                    "original auxiliary visible summary omits seventeen, while all forty node rows remain unchanged");
                check(g.actions.contains("click")&&!g.actions.contains("back")&&!g.successAllowed,"only current same-note reopen navigation");
                NotesTaskPhaseGuard.Domain d=(NotesTaskPhaseGuard.Domain)get(p,"phaseDomain");check(d.clickIds.size()==1&&d.clickIds.contains(other.completion.notesPhase(other.current).currentListItem),"exact original matching list item only");}
            if(n==4)check(g.actions.equals(Collections.singletonList("done"))&&g.successAllowed&&other.completion.verified(other.current),"actual saved/reopened evidence allows model terminal proposal, not live success");
        });}
        one("original_phase_denies_recreate_edit_and_foreign_click",()->{Object p=h.prompt(MOBI,null);
            phaseRefuses(p,action(h,"notes.create",null,null,null));phaseRefuses(p,action(h,"type","n10",((DecisionGrammar)get(p,"grammar")).targets.labels.get("n10"),null));
            phaseRefuses(p,action(h,"click","n0","",null));
            ((NotesTaskPhaseGuard.Domain)get(p,"phaseDomain")).requireAction(action(h,"back",null,null,null));
            ((NotesTaskPhaseGuard.Domain)get(p,"phaseDomain")).requireAction(action(h,"wait",null,null,null));check(true,"model retains both original navigation and wait choices");});
        one("unmodified_nonmobi_fallback",()->{Object p=h.prompt(new LocalRuntimeConfig(ModelProfile.named("qwen3.5-4b-q4_0"),"npu",8192,4),null);
            check(h.view(p)==null,"no change to Qwen text path");check(((DecisionGrammar)get(p,"grammar")).sha256.equals("2455407fc1b22020845b020e5697bf531804777826ada992d5bb03fba20a6a93"),"same authority under another text model");});
        if(candidate){
            final Object pf=h.prompt(MOBI,null),view=h.view(pf);final DecisionGrammar grammar=(DecisionGrammar)get(pf,"grammar");final JSONObject original=(JSONObject)get(pf,"visualPromptOriginal");
            one("deep_copy_entire_original_and_two_nested_metadata",()->{JSONObject d=copy(original);String before=d.toString();Object p=create(h,pf,d,MOBI,h.phase,h.current,grammar);
                check(p!=null&&before.equals(d.toString()),"create never mutates original JSON serialization");
                check(sameJson(d.getJSONObject("task_authorization"),original.getJSONObject("task_authorization"))&&sameJson(d.getJSONObject("background_session"),original.getJSONObject("background_session")),"both deep nested original objects unchanged");
                audit(p,d);d.getJSONObject("screen").put("unexpected","changed");refuses(()->audit(p,d));});
            one("nested_identical_names_in_screen_and_history_are_preserved",()->{JSONObject d=copy(original);d.getJSONObject("screen").put("automatic_target_resolution","观察文字").put("owner_task_selection","原文本");
                d.getJSONArray("events").getJSONObject(0).put("owner_task_selection","历史数据");
                Object p=create(h,pf,d,MOBI,h.phase,h.current,grammar);JSONObject model=promptData((String)get(p,"text"),h.owner);
                check(sameJson(d.getJSONObject("screen"),model.getJSONObject("screen"))&&sameJson(d.getJSONArray("events"),model.getJSONArray("events")),"no recursive name-based stripping");});
            one("format_correction_retains_original_fallback",()->{JSONObject repair=new JSONObject().put("error","host-only malformed-output control");Object p=h.prompt(MOBI,repair);
                check(h.view(p)==null&&promptData((String)get(p,"text"),h.owner).has("format_correction"),"repair remains complete generic path");});
            one("unsupported_initial_phase_does_not_select_followup",()->{H first=new H(mobiTask,mobiSettings,1);Object p=first.prompt(MOBI,null);check(first.phase.phase.equals("create_required")&&first.view(p)==null,"no follow-up before actual create");});
            one("absent_create_history_cannot_be_minted_from_json",()->{
                TaskCompletionGate empty=new TaskCompletionGate(h.task,h.owner,h.authorization,h.selection);
                empty.bindInstalled(h.installedIdentity);empty.observed(h.current);
                NotesTaskPhaseGuard.Projection unknown=new NotesTaskPhaseGuard(h.task,h.authorization).prepare(empty,h.current);
                check(!"leave_created_editor".equals(unknown.phase),"current same title/body cannot prove this task created it");
                check(create(h,pf,original,MOBI,unknown,h.current,grammar)==null,"JSON leave phase cannot replace missing typed create history");
            });
            one("foreign_owner_request_refused",()->refuses(()->request(view,h,grammar,h.current,(String)get(pf,"text"),h.gate,MOBI,h.owner+"改",false)));
            one("different_gate_same_serialized_owner_refused",()->refuses(()->request(view,h,grammar,h.current,(String)get(pf,"text"),h.authorization.bind(h.task),MOBI,h.owner,false)));
            one("equivalent_new_grammar_object_refused",()->{Object other=h.prompt(MOBI,null);DecisionGrammar g=(DecisionGrammar)get(other,"grammar");check(g!=grammar&&g.sha256.equals(grammar.sha256),"equal grammar bytes are not request identity");
                refuses(()->request(view,h,g,h.current,(String)get(pf,"text"),h.gate,MOBI,h.owner,false));});
            one("changed_prompt_or_native_mode_refused",()->{refuses(()->request(view,h,grammar,h.current,(String)get(pf,"text")+" ",h.gate,MOBI,h.owner,false));
                refuses(()->request(view,h,grammar,h.current,(String)get(pf,"text"),h.gate,MOBI,h.owner,true));});
            one("foreign_observation_time_and_full_content_refused",()->{JSONObject raw=read(mobiTask.resolve("step-02-before.json"));
                PhoneObservation other=phone(mobiTask,read(mobiTask.resolve("step-03-before.json")),sha(h.owner));
                refuses(()->request(view,h,grammar,frame(other),(String)get(pf,"text"),h.gate,MOBI,h.owner,false));
                JSONObject changed=copy(raw);changed.getJSONArray("nodes").getJSONObject(10).put("text","明确改动的正文");
                PhoneObservation altered=phoneWithoutOriginalNodeEquality(mobiTask,changed,sha(h.owner));
                refuses(()->request(view,h,grammar,frame(altered),(String)get(pf,"text"),h.gate,MOBI,h.owner,false));});
            for(final String key:new String[]{"task_id","owner_sha256","contract_sha256","observation_id","background_generation"})
                one("private_phase_"+key+"_mismatch_refused",()->{JSONObject d=copy(original);d.getJSONObject("task_phase").put(key,"wrong");
                    refuses(()->create(h,pf,d,MOBI,h.phase,h.current,grammar));});
            one("omission_not_promoted_to_compact_complete_view",()->{JSONObject d=copy(original);d.getJSONObject("screen").put("nodes_omitted",1);
                check(create(h,pf,d,MOBI,h.phase,h.current,grammar)==null,"unsupported incomplete rendering falls back, no new capability");});
            one("changed_allowed_terminal_status_refused",()->{JSONObject d=copy(original);d.getJSONObject("completion").getJSONArray("allowed_done_statuses").put("success");
                refuses(()->create(h,pf,d,MOBI,h.phase,h.current,grammar));});
            one("changed_current_node_label_refused",()->{JSONObject d=copy(original);d.getJSONObject("screen").getJSONArray("nodes").getJSONArray(0).put(1,"假的目标");
                refuses(()->create(h,pf,d,MOBI,h.phase,h.current,grammar));});
        }
        boolean pass=true;for(Map<String,Object> c:cases)if(!Boolean.TRUE.equals(c.get("passed")))pass=false;
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.mobi-notes-followup-actual-host.v1");report.put("passed",pass);
        report.put("candidate",candidate);report.put("case_count",cases.size());report.put("assertions",assertions);report.put("cases",cases);report.put("measurements",measurements);
        report.put("host_JSON_Map_null_serialization_omissions",hostNullOmissions);report.put("exact_actual_Android_source_separately_rendered_without_null_omissions",true);
        report.put("phone_operations",0);report.put("native_model_executed",false);report.put("token_count_measured",false);report.put("speed_qualified",false);
        report.put("live_action_or_success_claim_minted",false);report.put("archived_completeness_port","original retained Notes descendants, full text/base/parent hashes and read-only child spans; no NodeRef or Service");
        report.put("Notes155_runtime_probe","actual Qwen-origin archived frame/accepted chain, rendered with Mobi configuration on host only");
        Files.write(out.resolve("RESULT.json"),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println((candidate?"candidate":"baseline")+": "+cases.size()+" cases / "+assertions+" assertions / passed="+pass);
        if(!pass)throw new AssertionError("actual host qualification failed");
    }
    // Explicit negative-only mutation: the original files remain hash-pinned.
    static PhoneObservation phoneWithoutOriginalNodeEquality(Path dir,JSONObject changed,String owner)throws Exception{return phone(dir,changed,owner,false);}
}
