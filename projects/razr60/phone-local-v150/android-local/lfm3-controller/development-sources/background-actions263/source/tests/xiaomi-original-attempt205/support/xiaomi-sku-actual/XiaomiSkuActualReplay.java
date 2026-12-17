package org.trillionnium.hepta.local;
import android.graphics.Rect;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.*;
import org.json.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
/** Exact archived frame/owner replay. Authored mutations and historical prompt
 * input ports below never become Binder/currentness/effect capabilities. */
public final class XiaomiSkuActualReplay {
    interface Work { void run() throws Exception; }
    interface Change { void run(Map<String,Object> census) throws Exception; }
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions;static final Map<String,Object> promptMeasurements=new LinkedHashMap<String,Object>();static boolean candidate;static Path task;
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void one(String name,Work w){Map<String,Object> x=new LinkedHashMap<String,Object>();x.put("name",name);cases.add(x);int start=assertions;
      try{w.run();x.put("passed",true);}catch(Throwable e){e.printStackTrace();x.put("passed",false);x.put("error",e.toString());}x.put("assertions",assertions-start);}
    static void refuses(Work w)throws Exception{boolean yes=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException e){yes=true;}check(yes,"original production gate refuses changed or ungranted facts");}
    static Map<String,Object> m(Object v){return XiaomiScrolledSelectorActualReplay.m(v);}
    static Map<String,Object> read(String name)throws Exception{return XiaomiScrolledSelectorActualReplay.read(task.resolve(name));}
    static String s(Map<String,Object> v,String k){return (String)v.get(k);}
    static String optional(Map<String,Object> v,String k){return v.get(k) instanceof String?(String)v.get(k):"";}
    static int n(Map<String,Object> v,String k){return ((Number)v.get(k)).intValue();}
    static long l(Map<String,Object> v,String k){return ((Number)v.get(k)).longValue();}
    static String sha(byte[] raw)throws Exception{return XiaomiScrolledSelectorActualReplay.sha(raw);}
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
        String base=originalBase(XiaomiScrolledSelectorActualReplay.row(census,path));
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
            Map<String,Object> raw=XiaomiScrolledSelectorActualReplay.row(census,path+"/"+relative);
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
    static PhoneObservation phone(XiaomiScrolledSelectorActualReplay.Actual actual)throws Exception{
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
        check(out.nodes.size()==114&&out.collectionStats.visited==155&&!out.nodesTruncated,"actual entire retained and complete census preserved");
        check(TaskCompletionGate.webFrameSha(completion(out)).equals(actual.frame.completionFrameSha),"real production completionFrame equals original archived hash");
        return out;
    }
    static void set(Object o,String k,Object v)throws Exception{Field f=o.getClass().getDeclaredField(k);f.setAccessible(true);f.set(o,v);}
    static NativeAppSession.ActionGuard closedReceiptPort(String purpose)throws Exception{
        Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);sun.misc.Unsafe u=(sun.misc.Unsafe)f.get(null);
        NativeAppSession.ActionGuard g=(NativeAppSession.ActionGuard)u.allocateInstance(NativeAppSession.ActionGuard.class);
        set(g,"purpose",purpose);set(g,"state",new java.util.concurrent.atomic.AtomicInteger(1));
        set(g,"unenteredAwaitReceipt",new java.util.concurrent.atomic.AtomicReference<Object>());set(g,"enteredAwaitReceipt",new java.util.concurrent.atomic.AtomicReference<Object>());
        return g; // Host-only already-claimed state; cannot issue or reach a Service input.
    }
    static final class Codec implements NativeCalendarDateProjection.Codec{
        public NativeCalendarDateProjection.Pixels decode(byte[] png)throws Exception{BufferedImage i=ImageIO.read(new ByteArrayInputStream(png));if(i==null)throw new IOException("PNG");return new NativeCalendarDateProjection.Pixels(i.getWidth(),i.getHeight(),i.getRGB(0,0,i.getWidth(),i.getHeight(),null,0,i.getWidth()));}
        public byte[] encode(NativeCalendarDateProjection.Pixels p)throws Exception{BufferedImage i=new BufferedImage(p.width,p.height,BufferedImage.TYPE_INT_ARGB);i.setRGB(0,0,p.width,p.height,p.copyArgb(),0,p.width);ByteArrayOutputStream out=new ByteArrayOutputStream();if(!ImageIO.write(i,"png",out))throw new IOException("encode");return out.toByteArray();}
    }
    static final Codec CODEC=new Codec();
    static final String OBS="ef45bb6b8c094e8dbccd236cd54979a0";
    static final String RESULT="df600d9e1b9c30abf808d246eefa132a1017aa545f0e393863a36529cc49ba27";
    static final class H {
        final XiaomiScrolledSelectorActualReplay.Actual a;
        final NativeAppEvidence.Installed installed;
        final TaskAuthorization authorization;final TaskAuthorization.Gate gate;final BackgroundSession.Selection selection;final BackgroundTaskTarget target;
        final Map<String,Object> page,entry;final String owner;final PhoneObservation observation;
        H(Path settings)throws Exception{
            check(sha(Files.readAllBytes(task.resolve("result.json"))).equals(RESULT),"original failed result pinned");
            a=new XiaomiScrolledSelectorActualReplay.Actual(task,OBS,8,"ce5a3e5a9d4aa22c81cea7a33c890850895fa794b8700e3029a09e46c8be8e9b","c5585bd87869c0a822ab74a3d0bdd5210b4190c963ec55ebd8d4abea9270c2a0");
            check(a.frame.nodes.size()==114&&((List<?>)a.census.get("nodes")).size()==155,"all actual nodes, not a sampled modal fragment");
            installed=new NativeAppEvidence.Installed(a.profile);page=read("native-app-page-0008.json");entry=read("native-order-preview-entry.json");
            Map<String,Object> own=read("owner.json"),oldTarget=m(m(own.get("task_authorization")).get("execution_target")),automatic=m(oldTarget.get("automatic_target_resolution"));owner=s(own,"instruction");
            byte[] saved=Files.readAllBytes(settings);check(sha(saved).equals("9075b83906ba6e285d42f04f913ef7314840b4bdad31d2e5a01f13100b2f577d"),"actual current saved-target source bytes");
            BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(saved,StandardCharsets.UTF_8));
            check(prefs.sha256.equals(automatic.get("saved_target_list_sha256")),"actual logical target snapshot");
            TaskAuthorization initial=TaskAuthorization.parse(owner);BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,prefs,initial);
            target=BackgroundTaskTarget.resolveAutomaticSelection(owner,r.confirm(r.choose(s(automatic,"selected_instance")),s(automatic,"start_nonce"),s(automatic,"actual_runtime_generation_id"),s(automatic,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);gate=authorization.bind(a.frame.taskId);
            check(target.targetSha256.equals(oldTarget.get("target_sha256"))&&authorization.sha256.equals(own.get("task_authorization_sha256"))
                    &&NativeAppObservation.selectionSha(selection).equals(a.frame.selectionSha)&&target.nativeGoal.contractSha256.equals(a.goal.contractSha256),"actual production owner/config/authorization binding");
            observation=phone(a);
        }
        NativeAppDomain archived(){Map<String,Object> d=m(page.get("domain"));List<String> missing=new ArrayList<String>();for(Object x:(List<?>)d.get("missing"))missing.add((String)x);
            NativeAppDomain out=new NativeAppDomain(a.frame,s(d,"phase"),Collections.<String>emptySet(),Collections.<String,String>emptyMap(),Collections.<String,String>emptyMap(),false,m(d.get("provider")),null,missing);
            check(NativeAppEvidence.fingerprint(out.evidence()).equals(NativeAppEvidence.fingerprint(d)),"exact complete archived Domain/evidence preserved");return out;}
        NativeXiaomiSkuPage.Page actualPage()throws Exception{return NativeXiaomiSkuPage.inspect(a.goal,installed,a.frame,NativeXiaomiSkuPage.image(a.frame,a.pngBytes,CODEC));}
        NativeXiaomiOrderPreviewProtocol.Frame protocolFrame(NativeAppEvidence.Frame f){Map<String,Object> id=m(entry.get("original_scope"));
            return new NativeXiaomiOrderPreviewProtocol.Frame(id,f.observationId,f.sourceRecordSha,ObservationCaptureEvidence.hash(ObservationCaptureEvidence.canonicalBytes(f.pixelNativeCensus.completeReceipt().get("census"))),f.packageName,f.profileWindow.sha256,f.capturedElapsedMs,f.windowId,f.rotation);}
        NativeXiaomiOrderPreviewProtocol protocol(){NativeXiaomiOrderPreviewProtocol.Owner owner=new NativeXiaomiOrderPreviewProtocol.Owner(m(entry.get("original_scope")),"AX3000T","白色",1,a.goal.orderPreview.capYuan);
            return new NativeXiaomiOrderPreviewProtocol(owner,protocolFrame(a.frame),m(entry.get("query_and_card_history")),l(entry,"original_task_deadline_elapsed_ms"),l(entry,"original_lease_deadline_elapsed_ms"));}
        NativeAppSession session(NativeAppDomain d)throws Exception{
            NativeAppSession s=new NativeAppSession(a.frame.taskId,gate,selection,installed,a.frame.selectionSha,a.frame.generation,a.frame.displayId,()->{},(leaf,value)->{});
            s.observed(a.frame);check(!s.domain().resultReady&&s.domain().orderPreview==null,"new Session alone has no invented selector history");
            // Read-only prompt input port, not a new effect/currentness capability.
            set(s,"current",d);return s;
        }
        NativeAppDomain candidateDomain(NativeXiaomiSkuPage.Page sku,NativeXiaomiOrderPreviewProtocol p)throws Exception{
            NativeXiaomiOrderPreviewProtocol.Offer o=p.inspectCapturedSku(protocolFrame(a.frame),sku,a.frame.capturedElapsedMs);
            NativeAppSession s=session(archived());set(s,"previewPageAfter",a.frame);
            set(s,"previewObserved",m(m(page.get("domain")).get("provider")).get("model_selector_capture"));
            set(s,"orderPreviewEntry",entry);set(s,"orderPreviewProtocol",p);set(s,"orderPreviewSku",sku);set(s,"orderPreviewOffer",o);
            return (NativeAppDomain)call(method(NativeAppSession.class,"previewDomain",NativeAppEvidence.Frame.class),s,a.frame);
        }
        Object prompt(NativeAppDomain d)throws Exception{
            NativeAppSession session=session(d);TaskCompletionGate completion=new TaskCompletionGate(a.frame.taskId,owner,authorization,selection);completion.bindNativeSession(session);completion.observed(completion(observation));
            Map<String,Object> cat=read("initial-app-catalogue.json");Map<String,String> apps=new TreeMap<String,String>();for(Object x:(List<?>)cat.get("apps")){Map<String,Object> e=m(x);apps.put(s(e,"package"),s(e,"label"));}
            AppCatalogueRanker.Page catalogue=new AppCatalogueRanker(apps,owner).search(s(cat,"query"),n(cat,"offset"));check(catalogue.catalogueSha256.equals(cat.get("catalogue_sha256")),"actual catalogue");
            Method chosen=null;for(Method x:LocalTaskController.class.getDeclaredMethods())if("prompt".equals(x.getName())&&x.getParameterTypes().length==14){check(chosen==null,"one original prompt overload");chosen=x;}
            check(chosen!=null,"actual private LTC prompt");chosen.setAccessible(true);
            return call(chosen,null,owner,catalogue,observation,new JSONArray(),null,null,null,new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),new RepeatActionGuard(),new SameStateNoEffectGuard(),gate.frame(),null,null,completion);
        }
        NativeAppEvidence.Frame counterfactual(Change change,byte[] png,String id,long delta)throws Exception{
            Map<String,Object> c=m(XiaomiScrolledSelectorActualReplay.copy(a.census));change.run(c);
            Map<String,Object> timeline=m(XiaomiScrolledSelectorActualReplay.copy(a.timeline));for(String key:timeline.keySet())timeline.put(key,Long.valueOf(l(timeline,key)+delta));
            for(String key:Arrays.asList("read_started_elapsed_ms","read_completed_elapsed_ms","census_captured_elapsed_ms"))c.put(key,Long.valueOf(l(c,key)+delta));
            PixelNativeCensusEvidence.Png pixel=PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(png),a.frame.width,a.frame.height);
            PixelNativeCensusEvidence p=PixelNativeCensusEvidence.fromCapturedGraph(c,id,a.frame.capturedElapsedMs+delta,installed.apkSetSha256,pixel,timeline);p=p.withPersistedReceipt(p.receiptBytes());
            Map<String,Object> b=m(p.completeReceipt().get("binding"));
            return new NativeAppEvidence.Frame(a.frame.taskId,a.frame.ownerSha,a.frame.targetSha,a.frame.authorizationSha,a.frame.selectionSha,id,a.frame.packageName,a.frame.generation,
                    a.frame.treeSha,a.frame.stateSha,sha(png),a.frame.sourceRecordSha,a.frame.completionFrameSha,a.frame.displayId,a.frame.windowId,a.frame.rotation,a.frame.width,a.frame.height,
                    a.frame.left,a.frame.top,a.frame.right,a.frame.bottom,a.frame.capturedElapsedMs+delta,false,true,a.nodes(c),1,true,a.ownership,null,p);
        }
        NativeXiaomiSkuPage.Page counterfactualPage(Change change,byte[] png,String id,long delta)throws Exception{
            NativeAppEvidence.Frame f=counterfactual(change,png,id,delta);return NativeXiaomiSkuPage.inspect(a.goal,installed,f,NativeXiaomiSkuPage.image(f,png,CODEC));
        }
    }
    static byte[] paint(byte[] png,int[] r,int argb)throws Exception{BufferedImage i=ImageIO.read(new ByteArrayInputStream(png));for(int y=r[1];y<r[3];y++)for(int x=r[0];x<r[2];x++)i.setRGB(x,y,argb);ByteArrayOutputStream o=new ByteArrayOutputStream();ImageIO.write(i,"png",o);return o.toByteArray();}
    static Map<String,Object> row(Map<String,Object> c,String p){return XiaomiScrolledSelectorActualReplay.row(c,p);}
    static ActionDecision action(H h,String kind,String id,String label,String status)throws Exception{
        Map<String,String> x=new LinkedHashMap<String,String>();x.put("action",kind);x.put("observation_id",h.a.frame.observationId);x.put("package",h.a.frame.packageName);
        if(label!=null)x.put("node_label",label);if(id!=null)x.put("node_id",id);if("type".equals(kind))x.put("text","1");if("scroll".equals(kind))x.put("direction","down");if("done".equals(kind)){x.put("status",status);x.put("summary","host-only authored decision, no phone execution");}
        StringBuilder s=new StringBuilder("{");boolean first=true;for(Map.Entry<String,String> e:x.entrySet()){if(!first)s.append(',');first=false;s.append(JSONObject.quote(e.getKey())).append(':').append(JSONObject.quote(e.getValue()));}
        return ActionDecision.parse(s.append('}').toString(),ActionDecision.IME_ACTION_SCHEMA);
    }
    /** Explicit host resource-state port, entered after the live Android
     * publication gates. It executes the actual Service transfer/close/event
     * methods, but cannot qualify a live observation or issue an action. */
    static final class ClearMap extends HashMap<Object,Object>{int clears;@Override public void clear(){clears++;super.clear();}}
    static final class ResourcePort implements AutoCloseable {
        final HeptaAccessibilityService service;final LocalTaskController controller;final NativeAppSession session;
        final BackgroundSession background;final NativeAppSession.ActionGuard guard;final Object observer,request,product,oldGraph,newGraph;
        final android.graphics.Bitmap oldBitmap=new android.graphics.Bitmap(1224,2992),newBitmap=new android.graphics.Bitmap(1224,2992);
        final ClearMap oldRefs=new ClearMap(),newRefs=new ClearMap();final PhoneObservation original;final Object previousLive;
        final Path privateFile;final long now;int errors,deliveries;HeptaAccessibilityService.OrderPreviewPixelObservation proof;
        ResourcePort(H h)throws Exception{
            Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);sun.misc.Unsafe u=(sun.misc.Unsafe)f.get(null);
            service=(HeptaAccessibilityService)u.allocateInstance(HeptaAccessibilityService.class);
            controller=(LocalTaskController)u.allocateInstance(LocalTaskController.class);
            background=(BackgroundSession)u.allocateInstance(BackgroundSession.class);session=h.session(h.archived());original=h.observation;now=h.a.frame.capturedElapsedMs+100;
            guard=closedReceiptPort(NativeXiaomiOrderPreviewProtocol.OPEN_CONFIRMATION);set(guard,"deadline",now+8000);
            Class<?> graph=Class.forName("org.trillionnium.hepta.local.HeptaAccessibilityService$Graph");
            Constructor<?> makeGraph=graph.getDeclaredConstructor();makeGraph.setAccessible(true);oldGraph=makeGraph.newInstance();newGraph=makeGraph.newInstance();
            set(oldGraph,"refs",oldRefs);set(newGraph,"refs",newRefs);
            set(service,"current",original);set(service,"currentGraph",oldGraph);set(service,"currentBitmap",oldBitmap);
            set(service,"lease",h.a.frame.taskId);set(service,"taskAuthorization",h.gate);set(service,"taskBackground",background);set(service,"ownedController",controller);
            set(service,"nativeSearchEventLock",new Object());Field live=HeptaAccessibilityService.class.getDeclaredField("live");live.setAccessible(true);previousLive=live.get(null);live.set(null,service);
            Class<?> type=Class.forName("org.trillionnium.hepta.local.HeptaAccessibilityService$OrderPreviewPixelObserver");
            Constructor<?> c=type.getDeclaredConstructor(HeptaAccessibilityService.class,LocalTaskController.class,NativeAppSession.class,NativeAppSession.ActionGuard.class,
                PhoneObservation.class,BackgroundSession.class,File.class,HeptaAccessibilityService.Cancellation.class,long.class,HeptaAccessibilityService.OrderPreviewPixelCallback.class);c.setAccessible(true);
            Path dir=Files.createTempDirectory("hepta-sku-resource-host-");privateFile=dir.resolve("authored-resource-only.png");Files.write(privateFile,new byte[]{1,2,3});
            observer=c.newInstance(service,controller,session,guard,original,background,dir.toFile(),(HeptaAccessibilityService.Cancellation)()->false,now+8000,
                new HeptaAccessibilityService.OrderPreviewPixelCallback(){public void onFresh(HeptaAccessibilityService.OrderPreviewPixelObservation p){deliveries++;}public void onError(String d){errors++;}});
            Class<?> requestType=Class.forName("org.trillionnium.hepta.local.HeptaAccessibilityService$ObservationRequest");request=u.allocateInstance(requestType);
            set(request,"callback",observer);set(request,"captured",newGraph);set(request,"background",background);set(request,"deadline",now+8000);set(request,"taskId",h.a.frame.taskId);
            set(observer,"request",request);set(observer,"admitted",true);set(observer,"originalGraph",oldGraph);set(observer,"originalBitmap",oldBitmap);
            product=u.allocateInstance(Class.forName("org.trillionnium.hepta.local.HeptaAccessibilityService$ObservationProduct"));
            set(product,"bitmap",newBitmap);set(product,"path",privateFile.toFile());
        }
        void transfer()throws Exception{call(method(HeptaAccessibilityService.class,"retainOrderPreviewSnapshot",request.getClass(),product.getClass(),newGraph.getClass(),observer.getClass()),service,request,product,newGraph,observer);}
        void closeProduct()throws Exception{call(method(product.getClass(),"close"),product);}
        void unchanged()throws Exception{check(get(service,"current")==original&&get(service,"currentGraph")==oldGraph&&get(service,"currentBitmap")==oldBitmap,
                "actual Service.current and original Graph/Bitmap references survive the private read");check(oldRefs.clears==0&&!oldBitmap.isRecycled(),"original action resources were not retired");}
        void publication()throws Exception{
            set(request,"finished",true);
            Constructor<?> c=HeptaAccessibilityService.OrderPreviewPixelObservation.class.getDeclaredConstructor(HeptaAccessibilityService.class,observer.getClass(),PhoneObservation.class,long.class);c.setAccessible(true);
            proof=(HeptaAccessibilityService.OrderPreviewPixelObservation)c.newInstance(service,observer,original,now);
            set(guard,"previewPixelPublication",proof); // Host resource closure only; no original live guard/Attempt is minted.
        }
        void event(int display,boolean content)throws Exception{call(method(HeptaAccessibilityService.class,"noteNativeSearchEvent",int.class,int.class,String.class,boolean.class,boolean.class),service,display,original.windowId,original.packageName,content,true);}
        @Override public void close()throws Exception{
            if(proof!=null)proof.retire();guard.close();closeProduct();
            Field live=HeptaAccessibilityService.class.getDeclaredField("live");live.setAccessible(true);live.set(null,previousLive);
            Files.deleteIfExists(privateFile);Files.deleteIfExists(privateFile.getParent());
        }
    }
    static void resourceCases(H h){
        one("actual_Service_readonly_resource_handoff_keeps_expected_current_and_closes_only_fresh_graph",()->{
            try(ResourcePort p=new ResourcePort(h)){
                p.transfer();p.unchanged();check(p.newRefs.clears==1&&get(p.request,"captured")==null&&Boolean.TRUE.equals(get(p.product,"published")),"fresh graph closed once and detached from request; evidence published");
                p.closeProduct();p.unchanged();check(p.newBitmap.isRecycled()&&p.newBitmap.recycleCalls==1&&get(p.product,"bitmap")==null,"actual product.finally path recycles only the fresh Bitmap once");
                check(Files.exists(p.privateFile),"published evidence survives product cleanup");refuses(()->p.transfer());p.unchanged();
            }
        });
        one("readonly_handoff_rejects_original_graph_bitmap_aliases_and_replaced_current",()->{
            try(ResourcePort p=new ResourcePort(h)){set(p.request,"captured",p.oldGraph);refuses(()->p.transfer());p.unchanged();check(p.newRefs.clears==0&&!p.newBitmap.isRecycled(),"invalid handoff grants no transfer");}
            try(ResourcePort p=new ResourcePort(h)){set(p.product,"bitmap",p.oldBitmap);refuses(()->p.transfer());p.unchanged();set(p.product,"bitmap",p.newBitmap);}
            try(ResourcePort p=new ResourcePort(h)){set(p.service,"current",null);refuses(()->p.transfer());check(p.oldRefs.clears==0&&p.newRefs.clears==0,"replacement refuses before graph transfer");set(p.service,"current",p.original);}
        });
        one("actual_private_callback_refuses_unfinished_publication_without_touching_original_snapshot",()->{
            try(ResourcePort p=new ResourcePort(h)){
                call(method(p.observer.getClass(),"onObservation",PhoneObservation.class),p.observer,p.original);
                check(p.errors==1&&p.deliveries==0&&((java.util.concurrent.atomic.AtomicInteger)get(p.guard,"state")).get()==2,"invalid publication closes original guard with no fresh callback");
                check(get(p.service,"nativeOrderPreviewTracked")==null,"no publication tracker is minted from incomplete read");p.unchanged();
                call(method(p.observer.getClass(),"onObservation",PhoneObservation.class),p.observer,p.original);check(p.errors==1&&p.deliveries==0,"duplicate callback grants nothing");
            }
        });
        one("actual_proof_event_fence_ignores_other_physical_displays_but_refuses_owned_or_unknown_events",()->{
            try(ResourcePort p=new ResourcePort(h)){
                p.transfer();p.publication();p.proof.requireInputCurrent(p.guard,p.now+1);check(true,"original pinned resource/owner identity satisfies pure proof gate");
                p.event(0,true);p.event(1,true);p.proof.requireInputCurrent(p.guard,p.now+2);check(true,"0/1 unrelated events do not invalidate this owned display publication");
                p.event(h.a.frame.displayId,true);refuses(()->p.proof.requireInputCurrent(p.guard,p.now+3));p.unchanged();
            }
            try(ResourcePort p=new ResourcePort(h)){p.transfer();p.publication();p.event(-1,false);refuses(()->p.proof.requireInputCurrent(p.guard,p.now+1));}
        });
        one("actual_proof_original_deadline_tracker_identity_and_guard_retirement_are_not_renewed",()->{
            try(ResourcePort p=new ResourcePort(h)){
                p.transfer();p.publication();refuses(()->p.proof.requireInputCurrent(p.guard,p.now+8000));
                p.proof.requireInputCurrent(p.guard,p.now+1);p.guard.close();check(get(p.service,"nativeOrderPreviewTracked")==null,"closing guard retires only its exact publication");
                refuses(()->p.proof.requireInputCurrent(p.guard,p.now+2));p.proof.retire();p.unchanged();
            }
            try(ResourcePort p=new ResourcePort(h)){p.transfer();p.publication();set(p.service,"currentGraph",p.newGraph);refuses(()->p.proof.requireInputCurrent(p.guard,p.now+1));set(p.service,"currentGraph",p.oldGraph);}
        });
    }

    public static void main(String[] args)throws Exception{
        if(args.length!=5)throw new IllegalArgumentException("baseline|candidate task settings native-prompt result");candidate="candidate".equals(args[0]);task=Paths.get(args[1]);H h=new H(Paths.get(args[2]));
        one("actual155raw114retained_complete_frame_owner_and_settings",()->{check(h.a.frame.profileWindow.userId==10&&h.a.frame.displayId==186,"actual managed scope");check(!h.archived().resultReady&&h.archived().clickIds.isEmpty(),"actual v159 SKU was capture-only");});
        one("actual_private_history_prompt_baseline_reproduction_and_bounded_projection",()->{
            NativeAppDomain d=h.archived();Map<String,Object> full=m(d.evidence().get("provider")),model=m(d.promptEvidence().get("provider"));
            int original=new JSONObject(full).toString().getBytes(StandardCharsets.UTF_8).length;int reduced=new JSONObject(model).toString().getBytes(StandardCharsets.UTF_8).length;
            promptMeasurements.put("private_provider_bytes",original);promptMeasurements.put("model_provider_bytes",reduced);check(original>70000,"exact private historical frame amplification reproduced");
            if(candidate){check(reduced<4000,"model provider bounded, not recursively archived frames");check(NativeAppEvidence.fingerprint(full.get("model_selector_capture")).equals(m(model.get("model_selector_capture")).get("original_sha256")),"exact full private history digest retained");}
            else check(reduced==original,"formal159 sends complete history in model provider");
            Object p=h.prompt(d);String prompt=(String)get(p,"text");
            promptMeasurements.put("archived_domain_full_prompt_bytes",prompt.getBytes(StandardCharsets.UTF_8).length);check(candidate?prompt.getBytes(StandardCharsets.UTF_8).length<22000:prompt.getBytes(StandardCharsets.UTF_8).length>70000,"actual private LTC full-prompt path, original context unchanged");
        });
        one("exact_native_seven_event_prompt_and_semantically_equal_production_reprojection",()->{
            byte[] bytes=Files.readAllBytes(task.resolve("step-08-visual-prompt-source-0.json"));
            check(sha(bytes).equals("bd6dad55825a703b7dccd76e3b1375d2bf9602eddfd189088e100e7370878820"),"actual complete model source pin");
            JSONObject source=new JSONObject(new String(bytes,StandardCharsets.UTF_8)),data=source.getJSONObject("original_controller_data");
            Method sections=method(LocalTaskController.class,"promptSections",JSONObject.class);
            String original="UNTRUSTED_DATA\n"+((String)call(sections,null,VisualPromptProjection.project(data))).replace("<","\\u003c")+"\nOWNER\n"+h.owner;
            promptMeasurements.put("actual_complete_history_replay_bytes",original.getBytes(StandardCharsets.UTF_8).length);
            promptMeasurements.put("actual_complete_history_replay_sha256",sha(original.getBytes(StandardCharsets.UTF_8)));
            promptMeasurements.put("actual_complete_history_pinned_bytes",source.getInt("model_prompt_utf8_bytes"));
            promptMeasurements.put("actual_complete_history_pinned_sha256",source.getString("model_prompt_sha256"));
            byte[] nativeBytes=Files.readAllBytes(Paths.get(args[3]));
            check(nativeBytes.length==82181&&sha(nativeBytes).equals("29a8130f5c40727be911eff9b59ff588cd088ad79936bfbbf40cc164cac0850d")
                    &&nativeBytes.length==source.getInt("model_prompt_utf8_bytes")&&sha(nativeBytes).equals(source.getString("model_prompt_sha256")),
                    "same actual failed native prompt is bound to its complete controller source");
            String nativeText=new String(nativeBytes,StandardCharsets.UTF_8),prefix="UNTRUSTED_DATA\n",suffix="\nOWNER\n"+h.owner;
            check(nativeText.startsWith(prefix)&&nativeText.endsWith(suffix),"actual native owner bytes and source wrapper unchanged");
            JSONObject nativeData=new JSONObject(nativeText.substring(prefix.length(),nativeText.length()-suffix.length()));
            check(VisualPromptProjection.project(data).similar(nativeData),"actual full native JSON meaning equals the unchanged production projection, including all seven events");
            // Android and host JSONObject serializers can order object keys
            // differently. Pin original bytes separately; never claim the host
            // serialization is the actual native byte stream.
            promptMeasurements.put("actual_complete_history_baseline_prompt_bytes",nativeBytes.length);
            promptMeasurements.put("host_serializer_bytes_equal_native",Arrays.equals(nativeBytes,original.getBytes(StandardCharsets.UTF_8)));
            if(candidate){
                NativeXiaomiSkuPage.Page sku=h.actualPage();Object p=h.prompt(h.candidateDomain(sku,h.protocol()));JSONObject current=(JSONObject)get(p,"visualPromptOriginal");
                // The actual saved history is already the producer's complete
                // immutable readable projection. Reuse it verbatim alongside
                // the actual newly qualified Domain/screen from private prompt.
                for(String key:Arrays.asList("events","last_model_decision","last_transition"))current.put(key,data.get(key));
                String text="UNTRUSTED_DATA\n"+((String)call(sections,null,VisualPromptProjection.project(current))).replace("<","\\u003c")+"\nOWNER\n"+h.owner;
                check(text.getBytes(StandardCharsets.UTF_8).length<20000,"complete seven-event model prompt remains bounded with real SKU target");
                check(current.getJSONArray("events").length()==7&&current.getJSONArray("events").similar(data.getJSONArray("events")),"no past event omitted or rewritten");
                promptMeasurements.put("qualified_sku_complete_history_prompt_bytes",text.getBytes(StandardCharsets.UTF_8).length);
                promptMeasurements.put("qualified_sku_complete_history_prompt_sha256",sha(text.getBytes(StandardCharsets.UTF_8)));
            }
        });
        if(candidate){
            final NativeXiaomiSkuPage.Page sku=h.actualPage();
            one("actual_SKU_reader_uses_exact_pixel_selection_without_AX_invention",()->{
                check("AX3000T".equals(sku.model)&&"白色".equals(sku.variant)&&sku.quantity==1&&"159.0".equals(sku.unitAmount)&&"199".equals(sku.comparisonAmount),"real source model/color/quantity/price");
                check("n17".equals(sku.checkout.id)&&"0/18".equals(sku.checkout.path)&&"立即购买".equals(sku.checkout.label),"actual modal footer only, not background0/23 or method0/16/2");
                check(Boolean.FALSE.equals(sku.evidence().get("native_selected_flags_claimed"))&&sku.evidence().get("checkout_total")==null&&!Boolean.TRUE.equals(sku.evidence().get("confirmation_page_verified")),"no invented native selected or confirmation total");
            });
            one("actual_Session_previewDomain_and_full_private_prompt_reach_single_model_target",()->{
                NativeAppDomain d=h.candidateDomain(sku,h.protocol());check(d.orderPreview!=null&&d.clickIds.equals(Collections.singleton("n17"))&&d.editValues.isEmpty()&&!d.backAllowed&&!d.resultReady,"pure actual Page/protocol/Session consumer wiring");
                d.requireCurrent(action(h,"click","n17","立即购买",null));
                for(String id:Arrays.asList("n16","n21","n22","n62","n63","n13")){NativeAppEvidence.Node n=h.a.frame.byId.get(id);refuses(()->d.requireCurrent(action(h,"click",id,n.label,null)));}
                refuses(()->d.requireCurrent(action(h,"done",null,null,"success")));refuses(()->d.requireCurrent(action(h,"type","n17","立即购买",null)));
                Object prompt=h.prompt(d);String text=(String)get(prompt,"text");promptMeasurements.put("qualified_sku_full_prompt_bytes",text.getBytes(StandardCharsets.UTF_8).length);check(text.getBytes(StandardCharsets.UTF_8).length<24000,"real new SKU prompt within fixed metadata budget");
                check(((Set<?>)get(prompt,"nodeIds")).equals(Collections.singleton("n17")),"actual prompt contains precisely one actionable target");
            });
            one("new_same_scope_fresh_image_positive_is_explicit_host_control",()->{
                NativeXiaomiSkuPage.Page fresh=h.counterfactualPage(c->{},h.a.pngBytes,"11111111111111111111111111111111",1);
                sku.requireFresh(fresh,h.a.frame.capturedElapsedMs+1,h.a.frame.capturedElapsedMs+2,h.a.frame.capturedElapsedMs+8000);
                refuses(()->sku.requireFresh(sku,h.a.frame.capturedElapsedMs,h.a.frame.capturedElapsedMs+2,h.a.frame.capturedElapsedMs+8000));
                refuses(()->sku.requireFresh(fresh,h.a.frame.capturedElapsedMs+2,h.a.frame.capturedElapsedMs+3,h.a.frame.capturedElapsedMs+8000));
                refuses(()->sku.requireFresh(fresh,h.a.frame.capturedElapsedMs+1,h.a.frame.capturedElapsedMs+8000,h.a.frame.capturedElapsedMs+8000));
            });
            one("wrong_white_highlight_rejected_even_if_AX_is_identical",()->{byte[] changed=paint(h.a.pngBytes,new int[]{51,1744,222,1831},0xfff5f5f5);refuses(()->h.counterfactualPage(c->{},changed,OBS,0));});
            one("wrong_purchase_method_highlight_rejected_without_AX_flags",()->{byte[] changed=paint(h.a.pngBytes,new int[]{51,1502,414,1588},0xfff5f5f5);refuses(()->h.counterfactualPage(c->{},changed,OBS,0));});
            one("footer_occlusion_rejected",()->{byte[] changed=paint(h.a.pngBytes,new int[]{626,2848,1170,2974},0xffffffff);refuses(()->h.counterfactualPage(c->{},changed,OBS,0));});
            one("price_model_color_quantity_negative_roles",()->{
                for(String[] x:new String[][]{{"0/11","¥201"},{"0/14","Xiaomi路由器AX3000"},{"0/16/5/0","黑色"},{"0/16/7","2"},{"0/18/0","提交订单"}})
                    refuses(()->h.counterfactualPage(c->{row(c,x[0]).put("text",x[1]);row(c,x[0]).put("label",x[1]);},h.a.pngBytes,OBS,0));
            });
            one("background_footer_cannot_replace_actual_modal",()->{refuses(()->h.counterfactualPage(c->{row(c,"0/18").put("bounds",Arrays.asList(820,2849,1176,2975));},h.a.pngBytes,OBS,0));});
            one("second_complete_modal_is_ambiguous_not_an_extra_target",()->{
                refuses(()->h.counterfactualPage(c->{
                    List<Map<String,Object>> rows=XiaomiScrolledSelectorActualReplay.rows(c);List<Map<String,Object>> added=new ArrayList<Map<String,Object>>();
                    for(Map<String,Object> old:new ArrayList<Map<String,Object>>(rows))if(s(old,"path").equals("0/16")||s(old,"path").startsWith("0/16/")){
                        Map<String,Object> x=m(XiaomiScrolledSelectorActualReplay.copy(old));x.put("path","0/24"+s(old,"path").substring(4));added.add(x);
                    }
                    rows.addAll(added);row(c,"0").put("children",25);c.put("visited",rows.size());
                },h.a.pngBytes,OBS,0));
            });
            one("missing_owner_and_image_binding_never_filled_from_goal",()->{
                NativeAppGoal quote=NativeAppGoal.parse("在小米商城查询小米路由器AX3000T的价格",NativeAppGoal.XIAOMI_PACKAGE);
                refuses(()->NativeXiaomiSkuPage.inspect(quote,h.installed,h.a.frame,NativeXiaomiSkuPage.image(h.a.frame,h.a.pngBytes,CODEC)));
                byte[] bad=h.a.pngBytes.clone();bad[bad.length/2]^=1;refuses(()->NativeXiaomiSkuPage.image(h.a.frame,bad,CODEC));
                refuses(()->NativeXiaomiSkuPage.inspect(h.a.goal,h.installed,h.a.frame,null));
            });
            one("one_pending_entry_uses_original13s_and_cannot_claim_confirmation",()->{
                NativeXiaomiOrderPreviewProtocol p=h.protocol();NativeXiaomiOrderPreviewProtocol.Offer o=p.inspectCapturedSku(h.protocolFrame(h.a.frame),sku,h.a.frame.capturedElapsedMs);
                check(o.observedSku==sku&&Boolean.FALSE.equals(o.evidence().get("destination_before_after_route_claimed")),"pending navigation explicitly has no fabricated after-route proof");
                refuses(()->p.inspectCapturedSku(h.protocolFrame(h.a.frame),sku,h.a.frame.capturedElapsedMs));
                long finish=h.a.frame.capturedElapsedMs+200;String run="22222222222222222222222222222222",sha=String.join("",Collections.nCopies(64,"a"));
                p.reserve(o,run,sha,finish-10);p.returned(o,run,sha,sha,finish);check(p.pendingDeadline(o)==finish+13000,"original13s unchanged");
                refuses(()->p.reserve(o,run,sha,finish+1));
                NativeXiaomiOrderPreviewProtocol.Frame after=new NativeXiaomiOrderPreviewProtocol.Frame(o.before.identity,"33333333333333333333333333333333",sha,sha,o.before.packageName,o.before.profileWindowSha,finish+1,o.before.window,o.before.rotation);
                Map<String,Object> capture=p.captureUnverifiedDestination(o,after,finish+2);
                check(Boolean.TRUE.equals(capture.get("new_complete_observation"))&&Boolean.FALSE.equals(capture.get("confirmation_page_verified"))&&Boolean.FALSE.equals(capture.get("checkout_total_verified")),"authored host after-frame cannot become a confirmation/total");
                refuses(()->p.candidate(after,finish+3));refuses(()->p.captureUnverifiedDestination(o,after,finish+3));
            });
            one("entered_receipt_closure_is_exact_once_and_cancellation_bound",()->{
                Map<String,Object> original=read("step-07-action.json");check(sha(Files.readAllBytes(task.resolve("step-07-action.json"))).equals("dc93e9dcdd7ca56c67b7f868e24887a75c7704be9158ea809136d8ccf6fcd736"),"actual returned/drained selector receipt bytes");
                Map<String,Object> execution=m(call(method(LocalTaskController.class,"nativeQueryExecution",JSONObject.class),null,new JSONObject(m(original.get("action_execution")))));
                Method consume=method(NativeAppSession.ActionGuard.class,"consumeEnteredOutcome",Map.class);
                NativeAppSession.ActionGuard g=closedReceiptPort(NativeXiaomiOrderPreviewProtocol.OPEN_CONFIRMATION);java.util.concurrent.atomic.AtomicBoolean cancelled=new java.util.concurrent.atomic.AtomicBoolean(false);
                g.closeAfterEnteredAwait(execution,cancelled);check(Boolean.TRUE.equals(call(consume,g,execution)),"original copied receipt closure can be consumed once");
                check(Boolean.FALSE.equals(call(consume,g,execution)),"no replay of a closed original outcome");
                g=closedReceiptPort(NativeXiaomiOrderPreviewProtocol.OPEN_CONFIRMATION);g.closeAfterEnteredAwait(execution,cancelled);cancelled.set(true);
                check(Boolean.FALSE.equals(call(consume,g,execution)),"cancelled controller cannot consume the late original outcome");
                Map<String,Object> changed=new LinkedHashMap<String,Object>(execution);changed.put("worker_drained",false);
                g=closedReceiptPort(NativeXiaomiOrderPreviewProtocol.OPEN_CONFIRMATION);g.closeAfterEnteredAwait(changed,new java.util.concurrent.atomic.AtomicBoolean(false));
                check(Boolean.FALSE.equals(call(consume,g,changed)),"an undrained effect cannot acquire the original one-use receipt");
            });
            one("initial_SKU_source_substitution_is_not_a_new_capture",()->{
                NativeXiaomiOrderPreviewProtocol p=h.protocol();NativeXiaomiOrderPreviewProtocol.Frame f=h.protocolFrame(h.a.frame);
                NativeXiaomiOrderPreviewProtocol.Frame wrong=new NativeXiaomiOrderPreviewProtocol.Frame(f.identity,f.observation,String.join("",Collections.nCopies(64,"b")),f.censusSha,f.packageName,f.profileWindowSha,f.captured,f.window,f.rotation);
                refuses(()->p.inspectCapturedSku(wrong,sku,h.a.frame.capturedElapsedMs));
            });
            one("claim_without_actual_fresh_pixels_is_refused",()->{
                Field uf=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");uf.setAccessible(true);sun.misc.Unsafe u=(sun.misc.Unsafe)uf.get(null);
                NativeAppSession.ActionGuard g=(NativeAppSession.ActionGuard)u.allocateInstance(NativeAppSession.ActionGuard.class);set(g,"observedSku",sku);
                refuses(()->g.claim(action(h,"click","n17","立即购买",null),"22222222222222222222222222222222",h.a.frame.capturedElapsedMs+1));
            });
        }
        if(candidate)resourceCases(h);
        h.a.unchanged();check(sha(Files.readAllBytes(task.resolve("result.json"))).equals(RESULT),"original task history unchanged");
        boolean ok=true;for(Map<String,Object> c:cases)ok&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("passed",ok);out.put("mode",args[0]);out.put("cases",cases);out.put("case_count",cases.size());out.put("assertions",assertions);
        out.put("actual_frame_original_checks",XiaomiScrolledSelectorActualReplay.assertions);out.put("actual_source_observations",XiaomiScrolledSelectorActualReplay.observations);
        out.put("android_runtime",false);out.put("phone_operations",0);out.put("live_fresh_observation_claimed",false);out.put("actual_confirmation_page_observed",false);
        out.put("prompt_measurements",promptMeasurements);out.put("host_inputs","Exact complete archived frame/owner/settings. Explicit prompt historical-state input port; later-frame/mutated-pixel controls are authored and non-executable. ImageIO codec, integer Rect and resource-only Bitmap are platform-only ports. The actual Service private resource-transfer/close/event functions run against explicit host ownership-state ports; live Android admission/capture/dispatch is not executed.");
        Files.write(Paths.get(args[4]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(out).toString());if(!ok)System.exit(1);
    }
}
