package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** One actual complete confirmation page. All later frames, public Android IO,
 * and restored pending Session state are explicitly HOST_AUTHORED continuations.
 * No Service current-frame/ActionGuard/NodeRef is constructed or claimed.
 * Private protocol seals are produced only by the real two-read APIs. */
public final class ConfirmationActualReplay {
 interface Work {void run() throws Exception;}
 interface Change {void run(Map<String,Object> c) throws Exception;}
 static final String OBS="de69513f7a404f0788b2de94343899a2";
 static final String PNG="eb218ea5e82c23bfafc656fac61389879d03684195d51ce507259d0f2bbc973d";
 static final String CENSUS="62fd909cfada16572faead78be605d75f48cd8bfb74aacdd20e780e950131a93";
 static final long END=2147152410L;
 static Path task,out;static int assertions;static final List<Map<String,Object>> cases=new ArrayList<>();
 static final Map<String,Object> metrics=new LinkedHashMap<>();
 static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
 static void one(String name,String kind,Work w){Map<String,Object> c=new LinkedHashMap<>();c.put("name",name);c.put("fixture_kind",kind);cases.add(c);
  try{w.run();c.put("passed",true);}catch(Throwable e){c.put("passed",false);c.put("error",e.toString());e.printStackTrace();}}
 static void no(Work w,String why)throws Exception{boolean refused=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException e){refused=true;}yes(refused,why);}
 @SuppressWarnings("unchecked") static Map<String,Object> m(Object x){return (Map<String,Object>)x;}
 static String s(Map<String,Object> x,String k){return (String)x.get(k);}
 static int n(Map<String,Object> x,String k){return ((Number)x.get(k)).intValue();}
 static long l(Map<String,Object> x,String k){return ((Number)x.get(k)).longValue();}
 static String optional(Map<String,Object> x,String k){Object v=x.get(k);return v==null?"":(String)v;}
 static int[] ints(Object v){List<?> b=(List<?>)v;return new int[]{((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue()};}
 static android.graphics.Rect rect(Object b){int[] p=ints(b);return new android.graphics.Rect(p[0],p[1],p[2],p[3]);}
 static void check(boolean b,String why){yes(b,why);}
 static NotesCompletionEvidence.Frame completion(PhoneObservation observation)throws Exception{Method m=LocalTaskController.class.getDeclaredMethod("completionFrame",PhoneObservation.class);m.setAccessible(true);return (NotesCompletionEvidence.Frame)m.invoke(null,observation);}

 static Map<String,Object> read(String name)throws Exception{return new JSONObject(new String(Files.readAllBytes(task.resolve(name)),StandardCharsets.UTF_8)).toMap();}
 static String sha(byte[] b){return ObservationCaptureEvidence.hash(b);}
 static String id(int n){return String.format(Locale.ROOT,"%032x",n);}
 static String hash(int n){return String.format(Locale.ROOT,"%064x",n);}
 static String uuid(int n){return String.format(Locale.ROOT,"00000000-0000-4000-8000-%012x",n);}
 static Object copy(Object x){return XiaomiScrolledSelectorActualReplay.copy(x);}
 static Map<String,Object> row(Map<String,Object> c,String p){return XiaomiScrolledSelectorActualReplay.row(c,p);}
 static void text(Map<String,Object> c,String p,String value){Map<String,Object> v=row(c,p);v.put("text",value);v.put("label",ObservedTargetLabels.project(value));}
 static void set(Object o,String f,Object v)throws Exception{Field field=o.getClass().getDeclaredField(f);field.setAccessible(true);field.set(o,v);}
 static Object get(Object o,String f)throws Exception{Field field=o.getClass().getDeclaredField(f);field.setAccessible(true);return field.get(o);}
 static Object invoke(Object o,String name,Class<?>[] types,Object... args)throws Exception{Method m=o.getClass().getDeclaredMethod(name,types);m.setAccessible(true);
  try{return m.invoke(o,args);}catch(InvocationTargetException e){Throwable c=e.getCause();if(c instanceof Exception)throw (Exception)c;if(c instanceof Error)throw (Error)c;throw new AssertionError(c);}}
 static Object allocate(Class<?> type)throws Exception{Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);return ((sun.misc.Unsafe)f.get(null)).allocateInstance(type);}
 static ActionDecision action(NativeAppEvidence.Frame f,String kind,String status)throws Exception{
  JSONObject v=new JSONObject().put("action",kind).put("observation_id",f.observationId).put("package",f.packageName);
  if("done".equals(kind))v.put("status",status).put("summary","HOST_AUTHORED model termination; no model was run");
  else v.put("node_id","n25").put("node_label","支付宝支付¥ 159");
  return ActionDecision.parse(v.toString(),ActionDecision.IME_ACTION_SCHEMA);
 }
 static final class Derived {
  final NativeAppEvidence.Frame frame;final NotesCompletionEvidence.Frame completion;
  Derived(NativeAppEvidence.Frame f,NotesCompletionEvidence.Frame c){frame=f;completion=c;}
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
                    Boolean.TRUE.equals(v.get("focused")),Boolean.TRUE.equals(v.get("password")),XiaomiSkuActualReplay.child(v,actual.census),scroll,enter,s(v,"input_text_sha256"),Boolean.TRUE.equals(v.get("submit_available")),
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
        check(out.nodes.size()==actual.frame.nodes.size()&&out.collectionStats.visited==((List<?>)actual.census.get("nodes")).size()&&!out.nodesTruncated,"actual entire retained and complete census preserved");
        check(TaskCompletionGate.webFrameSha(completion(out)).equals(actual.frame.completionFrameSha),"real production completionFrame equals original archived hash");
        return out;
    }

 static final class H {
  final XiaomiScrolledSelectorActualReplay.Actual actual,skuActual;
  final NativeAppEvidence.Installed installed;final NativeXiaomiSkuPage.Page sku;
  final NativeXiaomiConfirmationPage.Page page;
  final Map<String,Object> owner,entry,oldPage,beforePage,step8,outcome,attempt,background;
  final BackgroundTaskTarget target;final BackgroundSession.Selection selection;
  final TaskAuthorization authorization;final TaskAuthorization.Gate gate;final String instruction;
  final PhoneObservation phone;final NotesCompletionEvidence.Frame complete;
  H(Path settings)throws Exception{
   actual=new XiaomiScrolledSelectorActualReplay.Actual(task,OBS,9,CENSUS,PNG);
   yes(actual.frame.nodes.size()==41&&((List<?>)actual.census.get("nodes")).size()==146,"all actual retained/raw members");
   yes(actual.frame.capturedElapsedMs==2147144131L&&l(m(actual.phone.get("capture")),"published_elapsed_ms")==2147145153L,"actual first capture and full publication clocks");
   yes(sha(actual.phoneBytes).equals("87e6dda1d69c080059817f7d80c2c4507a950d6da2ad0ee152c05c2f1cb2aec8"),"exact sole confirmation frame");
   installed=new NativeAppEvidence.Installed(actual.profile);
   owner=read("owner.json");entry=read("native-order-preview-entry.json");oldPage=read("native-app-page-0009.json");
   step8=read("step-08-action.json");outcome=read("native-app-outcome-08.json");attempt=m(outcome.get("attempt"));background=m(step8.get("background_session"));
   String before=s(m(entry.get("current_frame")),"observation_id");
   Map<String,Object> old=read("native-app-frame-"+before+".json"),summary=m(old.get("pixels_native_census"));
   skuActual=new XiaomiScrolledSelectorActualReplay.Actual(task,before,8,s(summary,"receipt_sha256"),s(old,"screen_sha256"));
   beforePage=read("native-app-page-0008.json");
   sku=NativeXiaomiSkuPage.inspect(actual.goal,installed,skuActual.frame,NativeXiaomiSkuPage.image(skuActual.frame,skuActual.pngBytes,XiaomiSkuActualReplay.CODEC));
   instruction=s(owner,"instruction");Map<String,Object> auth=m(owner.get("task_authorization")),oldTarget=m(auth.get("execution_target")),auto=m(oldTarget.get("automatic_target_resolution"));
   byte[] saved=Files.readAllBytes(settings);yes(sha(saved).equals("520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248"),"exact saved targets referenced by actual owner");
   BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(saved,StandardCharsets.UTF_8));
   yes(prefs.sha256.equals(auto.get("saved_target_list_sha256")),"same actual logical target settings");
   TaskAuthorization initial=TaskAuthorization.parse(instruction);BackgroundAutoTargetResolver.Resolution resolved=BackgroundAutoTargetResolver.resolve(instruction,prefs,initial);
   target=BackgroundTaskTarget.resolveAutomaticSelection(instruction,resolved.confirm(resolved.choose(s(auto,"selected_instance")),s(auto,"start_nonce"),s(auto,"actual_runtime_generation_id"),s(auto,"actual_runtime_configuration_sha256")));
   selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);gate=authorization.bind(actual.frame.taskId);
   yes(target.targetSha256.equals(actual.frame.targetSha)&&authorization.sha256.equals(actual.frame.authorizationSha)
       &&NativeAppObservation.selectionSha(selection).equals(actual.frame.selectionSha),"actual owner/selection/authorization all reconstructed by production APIs");
   phone=ConfirmationActualReplay.phone(actual);complete=completion(phone);
   yes(TaskCompletionGate.webFrameSha(complete).equals(actual.frame.completionFrameSha),"actual full completion-frame producer hash");
   page=NativeXiaomiConfirmationPage.inspect(actual.goal,installed,actual.frame);
  }
  NativeXiaomiOrderPreviewProtocol.Frame pf(NativeAppEvidence.Frame f){
   WindowOwnership w=f.profileWindow;Map<String,Object> v=new LinkedHashMap<>();
   v.put("task_id",f.taskId);v.put("owner_sha256",f.ownerSha);v.put("goal_sha256",actual.goal.contractSha256);
   v.put("execution_target_sha256",f.targetSha);v.put("authorization_sha256",f.authorizationSha);v.put("selection_sha256",f.selectionSha);
   v.put("installed_set_sha256",installed.apkSetSha256);v.put("profile_target_sha256",w.targetSha256);v.put("user_id",w.userId);v.put("user_serial",w.userSerial);
   v.put("full_uid",w.fullUid);v.put("profile_task_id",w.taskId);v.put("profile_parent_task_id",w.parentTaskId);v.put("profile_task_token_id",w.taskTokenId);
   v.put("background_generation",f.generation);v.put("display_id",f.displayId);
   return new NativeXiaomiOrderPreviewProtocol.Frame(v,f.observationId,f.sourceRecordSha,
    sha(ObservationCaptureEvidence.canonicalBytes(f.pixelNativeCensus.completeReceipt().get("census"))),f.packageName,w.sha256,f.capturedElapsedMs,f.windowId,f.rotation);
  }
  long acceptedAt(NativeAppEvidence.Frame f){return f.capturedElapsedMs+(l(m(actual.phone.get("capture")),"published_elapsed_ms")-actual.frame.capturedElapsedMs)+10;}
  Derived derived(int id,long delta,Change change)throws Exception{return derived(id,delta,change,null);}
  Derived derived(int id,long delta,Change change,WindowOwnership suppliedOwner)throws Exception{
   Map<String,Object> c=m(copy(actual.census));change.run(c);
   WindowOwnership old=actual.ownership,w=suppliedOwner!=null?suppliedOwner:new WindowOwnership(actual.profile,old.generation,old.displayId,old.windowId,old.taskId,old.parentTaskId,old.taskTokenId,
    uuid(id),old.userId,old.userSerial,old.fullUid,old.observedElapsedMs+delta,old.expiresElapsedMs+delta);
   c.put("profile_window",w.evidence());c.put("profile_owner",NativeAppEvidence.profileActionIdentity(w));
   for(String k:Arrays.asList("read_started_elapsed_ms","read_completed_elapsed_ms","census_captured_elapsed_ms"))c.put(k,Long.valueOf(l(c,k)+delta));
   Map<String,Object> time=m(copy(actual.timeline));for(String k:time.keySet())time.put(k,Long.valueOf(l(time,k)+delta));
   PixelNativeCensusEvidence.Png png=PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(actual.pngBytes),actual.frame.width,actual.frame.height);
   PixelNativeCensusEvidence p=PixelNativeCensusEvidence.fromCapturedGraph(c,id(id),actual.frame.capturedElapsedMs+delta,installed.apkSetSha256,png,time);p=p.withPersistedReceipt(p.receiptBytes());
   NotesCompletionEvidence.Frame completion=new NotesCompletionEvidence.Frame(id(id),actual.frame.packageName,actual.frame.windowId,actual.frame.displayId,
    actual.frame.generation,1,true,false,complete.nodes,actual.profile,w,actual.frame.capturedElapsedMs+delta);
   NativeAppEvidence.Frame f=actual.frame;
   NativeAppEvidence.Frame value=new NativeAppEvidence.Frame(f.taskId,f.ownerSha,f.targetSha,f.authorizationSha,f.selectionSha,id(id),f.packageName,f.generation,
    f.treeSha,f.stateSha,f.screenshotSha,hash(id),TaskCompletionGate.webFrameSha(completion),f.displayId,f.windowId,f.rotation,f.width,f.height,
    f.left,f.top,f.right,f.bottom,f.capturedElapsedMs+delta,false,true,actual.nodes(c),1,true,w,null,p);
   return new Derived(value,completion);
  }
  PhoneObservation phone(Derived d)throws Exception{
   Map<String,Object> raw=actual.phone,window=m(raw.get("window")),background=m(raw.get("background_session"));
   Map<String,Object> selection=new LinkedHashMap<String,Object>(background);selection.remove("generation");selection.remove("display_id");selection.remove("actual_profile_window");
   Map<String,Object> capture=new LinkedHashMap<String,Object>(m(raw.get("capture")));long delta=d.frame.capturedElapsedMs-actual.frame.capturedElapsedMs;
   for(String key:new ArrayList<String>(capture.keySet()))if(capture.get(key) instanceof Number)
    capture.put(key,Long.valueOf(l(capture,key)+(key.endsWith("_elapsed_ms")?delta:0)));
   List<String> allowed=new ArrayList<String>();for(Object x:(List<?>)background.get("allowed_packages"))allowed.add((String)x);
   ObservedWindowMetadata metadata=ObservedWindowMetadata.observed(ints(window.get("root_bounds")),s(window,"root_class"),n(window,"type"),n(window,"display_id"),ints(window.get("bounds")),s(window,"title"));
   PhoneObservation p=new PhoneObservation(d.frame.observationId,s(raw,"package"),d.frame.capturedElapsedMs,n(raw,"screen_width"),n(raw,"screen_height"),n(raw,"rotation"),n(raw,"window_id"),
    rect(window.get("bounds")),actual.directory.resolve(actual.id+".png").toFile(),s(raw,"screen_sha256"),s(raw,"observation_state_sha256"),
    new ObservationState(s(raw,"app_tree_sha256"),ImeVisibility.HIDDEN),metadata,Boolean.TRUE.equals(raw.get("nodes_truncated")),phone.nodes,s(background,"generation"),s(background,"bootstrap_package"),allowed,
    phone.collectionStats,new JSONObject(selection),actual.goal.ownerSha256,capture,d.frame.profileWindow,null,d.frame.pixelNativeCensus);
   yes(TaskCompletionGate.webFrameSha(completion(p)).equals(d.frame.completionFrameSha),"authored future PhoneObservation matches the exact new complete Frame");
   return p;
  }
  Object prompt(Rig r,Derived d)throws Exception{
   PhoneObservation observation=phone(d);TaskCompletionGate completion=gate(this,r.session,d.completion);
   Map<String,Object> cat=read("initial-app-catalogue.json");Map<String,String> apps=new TreeMap<>();
   for(Object x:(List<?>)cat.get("apps")){Map<String,Object> e=m(x);apps.put(s(e,"package"),s(e,"label"));}
   AppCatalogueRanker.Page catalogue=new AppCatalogueRanker(apps,instruction).search(s(cat,"query"),n(cat,"offset"));
   yes(catalogue.catalogueSha256.equals(cat.get("catalogue_sha256")),"actual complete catalogue");
   Method chosen=null;for(Method x:LocalTaskController.class.getDeclaredMethods())if("prompt".equals(x.getName())&&x.getParameterTypes().length==14){
    yes(chosen==null,"one original full prompt overload");chosen=x;}
   yes(chosen!=null,"actual private full prompt producer");chosen.setAccessible(true);
   return chosen.invoke(null,instruction,catalogue,observation,new JSONArray(),null,null,null,
    new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),new RepeatActionGuard(),new SameStateNoEffectGuard(),gate.frame(),null,Collections.<String,FixedIntentTarget>emptyMap(),completion);
  }
  NativeXiaomiConfirmationPage.Page mutated(Change change)throws Exception{return NativeXiaomiConfirmationPage.inspect(actual.goal,installed,derived(800,100,change).frame);}
 }
 /** Explicit public Android getter/RPC-data boundary. All classes under android/
  * are host IO ports; original production classes are never shadowed. The Scope
  * and DisplayState are restored from the actual wire, while refresh timestamps,
  * request ids and root-peer registration are HOST_AUTHORED, not live authority. */
 static final class LeasePort {
  final BackgroundSession background;final PublicOwnGroupPolicy.Scope scope;final PublicOwnGroupPolicy.Readback original;
  final PublicOwnGroupPolicy.LiveLease lease;final Object token=new Object();final android.view.Display display;
  int count;
  LeasePort(H h)throws Exception{
   scope=PublicOwnGroupPolicy.Scope.fromWire(s(h.background,"public_own_group_scope_wire"));
   original=PublicOwnGroupPolicy.Readback.fromWire(s(m(h.background.get("last_broker_response")),"public_own_group_readback_wire"),scope);
   lease=new PublicOwnGroupPolicy.LiveLease(token,scope);background=(BackgroundSession)allocate(BackgroundSession.class);
   android.content.Context context=new android.content.Context();context.keyguard=new android.app.KeyguardManager();
   android.hardware.display.DisplayManager manager=new android.hardware.display.DisplayManager();display=new android.view.Display();
   display.id=original.display.displayId;display.name=original.display.name;display.flags=original.display.flags;manager.display=display;context.display=manager;
   for(Map.Entry<String,Object> e:new LinkedHashMap<String,Object>(){{put("context",context);put("taskId",h.actual.frame.taskId);put("selection",h.selection);
     put("generation",h.actual.frame.generation);put("displayId",h.actual.frame.displayId);put("displayName",original.display.name);
     put("createdElapsed",scope.createdElapsedMs);put("expiresElapsed",scope.expiresElapsedMs);put("bootCount",scope.bootCount);
     put("publicOwnGroupScope",scope);put("publicScopeOwner",token);put("publicScopeLease",lease);put("state","ACTIVE");}}.entrySet())set(background,e.getKey(),e.getValue());
   android.provider.Settings.Global.BOOT=scope.bootCount;
  }
  void at(long now)throws Exception{
   android.os.SystemClock.NOW=now;
   String request=uuid(10000+(++count));
   PublicOwnGroupPolicy.Readback proof=new PublicOwnGroupPolicy.Readback(scope,request,now,now,original.privileges,original.credentials,original.display,original.physical);
   lease.registerRootRpc(token,proof,0,request,now,now,new PublicOwnGroupPolicy.AppDisplay(display.id,display.name,display.flags,true,now,now));
   set(background,"publicScopeReadback",proof);set(background,"lastResponse",new JSONObject().put("request_id",request).put("display_scope_sha256",scope.sha256));
  }
 }
 static final class JournalPort implements NativeAppSession.Journal {
  final List<Map<String,Object>> pages=new ArrayList<>();final List<String> leaves=new ArrayList<>();int failPage=-1;long pageDelay;
  public void write(String leaf,Map<String,Object> value)throws Exception{
   leaves.add(leaf);if(leaf.startsWith("native-app-page-")){pages.add(value);android.os.SystemClock.NOW+=pageDelay;
    if(pages.size()==failPage)throw new IOException("HOST_AUTHORED journal IO refusal");}
  }
 }
 static final class Rig {
  final H h;final NativeXiaomiOrderPreviewProtocol p;final NativeXiaomiOrderPreviewProtocol.Offer offer;
  final NativeAppSession session;final LeasePort lease;final JournalPort journal=new JournalPort();final NativeAppDomain before;
  final long finished;final String run,actionSha;final Object pending;
  Rig(H h)throws Exception{
   this.h=h;NativeXiaomiOrderPreviewProtocol.Frame source=h.pf(h.skuActual.frame);
   p=new NativeXiaomiOrderPreviewProtocol(new NativeXiaomiOrderPreviewProtocol.Owner(source.identity,"AX3000T","白色",1,h.actual.goal.orderPreview.capYuan),
    source,m(h.entry.get("query_and_card_history")),l(h.entry,"original_task_deadline_elapsed_ms"),l(h.entry,"original_lease_deadline_elapsed_ms"));
   offer=p.inspectCapturedSku(source,h.sku,source.captured);
   Map<String,Object> execution=m(h.step8.get("action_execution")),guard=m(execution.get("native_action_guard"));
   run=s(h.attempt,"model_run_id");actionSha=s(guard,"action_sha256");finished=l(h.attempt,"dispatch_finished_elapsed_ms");
   p.reserve(offer,run,actionSha,l(h.attempt,"dispatch_started_elapsed_ms"));
   p.returned(offer,run,actionSha,NativeAppEvidence.fingerprint(execution),finished);
   yes(p.pendingDeadline(offer)==END,"actual immutable original 13s deadline");
   before=new NativeAppDomain(h.skuActual.frame,"product_order_preview_sku",Collections.singleton(h.sku.checkout.id),Collections.emptyMap(),
    Collections.singletonMap(h.sku.checkout.id,offer.purpose),false,Collections.emptyMap(),null,Collections.singletonList("confirmation_missing"),null,null,offer);
   session=new NativeAppSession(h.actual.frame.taskId,h.gate,h.selection,h.installed,h.actual.frame.selectionSha,h.actual.frame.generation,h.actual.frame.displayId,()->{},journal);
   lease=new LeasePort(h);lease.at(h.skuActual.frame.capturedElapsedMs);
   session.bindOrderPreviewLifetime(lease.background,l(h.entry,"original_task_deadline_elapsed_ms"),android.os.SystemClock.NOW);
   session.bindOrderPreviewClock(()->android.os.SystemClock.elapsedRealtime());
   set(session,"current",before);set(session,"previewPageAfter",h.skuActual.frame);
   set(session,"previewObserved",m(m(h.beforePage.get("domain")).get("provider")).get("model_selector_capture"));
   set(session,"orderPreviewEntry",h.entry);set(session,"orderPreviewProtocol",p);set(session,"orderPreviewOffer",offer);set(session,"orderPreviewSku",h.sku);
   set(session,"ordinal",8);set(session,"observationOrdinal",8);
   ActionDecision action=ActionDecision.parse(new JSONObject(m(h.step8.get("action"))).toString(),ActionDecision.IME_ACTION_SCHEMA);
   Class<?> at=Class.forName("org.trillionnium.hepta.local.NativeAppSession$Attempt");
   Constructor<?> ctor=at.getDeclaredConstructor(int.class,int.class,String.class,ActionDecision.class,NativeAppDomain.class,String.class,
    NativeCtripFlightPage.Page.class,NativeXiaomiProductPage.Page.class,long.class,java.time.LocalDate.class);ctor.setAccessible(true);
   pending=ctor.newInstance(8,8,run,action,before,offer.purpose,null,null,l(h.attempt,"dispatch_started_elapsed_ms"),null);
   // Recorded completed outcome is a host state input. No private ActionGuard,
   // returned/drain capability, NodeRef, Service or new input is constructed.
   set(pending,"finished",finished);set(pending,"receipt",m(h.attempt.get("actual_action_receipt")));set(pending,"journaled",true);set(pending,"outcomeJournaled",true);set(session,"pending",pending);
   yes(get(pending,"guard")==null,"no Android input/currentness capability constructed");
  }
  void observed(NativeAppEvidence.Frame f,long at)throws Exception{lease.at(at);session.observed(f);}
  void first()throws Exception{observed(h.actual.frame,h.acceptedAt(h.actual.frame));}
  Derived second()throws Exception{Derived d=h.derived(202,2000,c->{});observed(d.frame,h.acceptedAt(d.frame));return d;}
  Derived sealed()throws Exception{first();return second();}
  ActionDecision done(NativeAppEvidence.Frame f,int step,int run,boolean accepted,boolean stale,long at)throws Exception{
   lease.at(at);ActionDecision action=action(f,"done","success");session.beforeModelAction(step,action,id(run),at);
   session.modelActionOutcome(action,id(run),accepted,false,stale,hash(run),at+1);return action;
  }
 }

 static void noInput(NativeAppDomain d)throws Exception{
  yes(d.clickIds.isEmpty()&&d.editValues.isEmpty()&&d.purposes.isEmpty()&&!d.backAllowed,"confirmation has no business inputs");
  yes(d.detailScroll==null&&d.preview==null&&d.orderPreview==null,"no navigation offer");
  no(()->d.requireCurrent(action(d.frame,"click",null)),"payment/address input never becomes a target");
  yes(Boolean.FALSE.equals(d.promptEvidence().get("booking_purchase_or_payment_allowed")),"prompt explicitly forbids order/payment");
 }
 static void actualCases(H h)throws Exception {
  one("actual_complete_page_and_explicit_unknown_unit","ACTUAL_SINGLE_PAGE",()->{
   Map<String,Object> v=h.page.values();yes(v.containsKey("unit_amount")&&v.get("unit_amount")==null,"unknown unit key retained, not zero or omitted");
   yes(NativeXiaomiConfirmationPage.UNIT_UNKNOWN.equals(v.get("unit_amount_observation_state")),"typed unknown state");
   yes(h.page.unitTokens.equals(Arrays.asList("159","199"))&&h.page.unitText.equals("￥159\u00a0\u00a0\u00a0¥\u00a0199"),"whole merged original text and both literal amounts preserved");
   yes(h.page.payable.equals("159")&&h.page.goodsTotal.equals("159"),"two independent amounts actually read");
   yes("missing_add_shipping_address".equals(h.page.addressState),"missing address stays explicit");
   yes(Boolean.FALSE.equals(h.page.evidence().get("grants_action_authority")),"reader grants no action");
   h.page.requireProtocolFrame(h.pf(h.actual.frame));
  });
  one("actual_back_description_is_closed_and_never_grants_navigation","ACTUAL_ROLE_HOST_NEGATIVES",()->{
   yes("返回".equals(s(row(h.actual.census,"0/0"),"description")),"exact actual back description");
   for(String desc:Arrays.asList("","退出"))no(()->h.mutated(c->{row(c,"0/0").put("description",desc);row(c,"0/0").put("label",desc);}),"changed or missing actual back role refuses");
  });
  one("original_reader_and_recorded_model_domain_were_incomplete","ACTUAL_SINGLE_PAGE",()->{
   NativeXiaomiProductPage.Page old=NativeXiaomiProductPage.inspect(h.actual.goal,h.actual.frame);
   yes(old.quote==null,"old product reader produced no verified quote");
   Map<String,Object> domain=m(h.oldPage.get("domain"));
   yes("product_preview_new_page_unverified".equals(domain.get("phase"))&&!Boolean.TRUE.equals(domain.get("result_ready")),"actual old domain incomplete");
   yes(((List<?>)domain.get("click_ids")).isEmpty()&&domain.get("result")==null,"old page had no action or result");
   yes(Arrays.equals(Files.readAllBytes(task.resolve("step-08-after.json")),h.actual.phoneBytes)
      &&Arrays.equals(Files.readAllBytes(task.resolve("step-09-before.json")),h.actual.phoneBytes),"three archival filenames are one observation, not two reads");
  });
  one("typed_factory_binds_every_protocol_frame_field","HOST_AUTHORED_NEGATIVES_ON_ACTUAL_PAGE",()->{
   NativeXiaomiOrderPreviewProtocol.Frame f=h.pf(h.actual.frame);
   NativeXiaomiOrderPreviewProtocol.Confirmation c=NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(f,h.page);
   yes(c.values().containsKey("unit_amount")&&c.values().get("unit_amount")==null,"typed Protocol preserves unknown null in direct Map");
   for(String key:Arrays.asList("task_id","owner_sha256","installed_set_sha256","selection_sha256")){
    Map<String,Object> ident=new LinkedHashMap<>(f.identity);ident.put(key,"task_id".equals(key)?id(998):hash(998));
    no(()->NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(new NativeXiaomiOrderPreviewProtocol.Frame(ident,f.observation,f.recordSha,f.censusSha,f.packageName,f.profileWindowSha,f.captured,f.window,f.rotation),h.page),"changed bound identity "+key);
   }
   no(()->NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(new NativeXiaomiOrderPreviewProtocol.Frame(f.identity,f.observation,hash(998),f.censusSha,f.packageName,f.profileWindowSha,f.captured,f.window,f.rotation),h.page),"same obs but changed original record");
   no(()->NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(new NativeXiaomiOrderPreviewProtocol.Frame(f.identity,f.observation,f.recordSha,hash(998),f.packageName,f.profileWindowSha,f.captured,f.window,f.rotation),h.page),"same obs but changed full census");
   no(()->NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(new NativeXiaomiOrderPreviewProtocol.Frame(f.identity,f.observation,f.recordSha,f.censusSha,f.packageName,hash(998),f.captured,f.window,f.rotation),h.page),"same obs but changed private window proof");
   no(()->NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(h.pf(h.derived(299,100,census->{}).frame),h.page),"another capture cannot reuse Page");
  });
  final String[][] edits={
   {"0/1","确认支付"},{"0/2/6","Xiaomi路由器AX3000T Plus"},{"0/2/7","黑色"},{"0/2/9","x 2"},
   {"0/2/10/1"," 共2件商品"},{"0/15","共2件商品"},{"0/2/12","¥10"},{"0/2/5/0","已设置收货地址"},
   {"0/2/10/2","¥160"},{"0/17/0","支付宝支付¥160"},{"0/17/0","支付宝支付¥159 ¥199"},
   {"0/2/8","￥159"},{"0/2/8","￥159 ¥199 ¥299"}
  };
  for(String[] edit:edits)one("changed_role_"+edit[0].replace('/','_')+"_"+edit[1],"HOST_AUTHORED_NEGATIVE",()->no(()->h.mutated(c->text(c,edit[0],edit[1])),"role/independent amount/ambiguity rejected"));
  one("known_blank_or_marketing_sibling_moved_over_goods_is_rejected","HOST_AUTHORED_NEGATIVE",()->{
   no(()->h.mutated(c->row(c,"0/2/13").put("bounds",Arrays.asList(34,1510,1190,1800))),"blank clickable known sibling overlay");
   no(()->h.mutated(c->row(c,"0/2/16/1").put("bounds",Arrays.asList(34,1510,1190,1600))),"known promotion overlay");
  });
  one("complete_membership_visibility_reference_and_parent_closure","HOST_AUTHORED_NEGATIVE",()->{
   no(()->h.mutated(c->row(c,"0/2/6").put("visible",false)),"hidden product");
   no(()->h.mutated(c->row(c,"0/2/17").put("visible",true)),"previous hidden sibling now visible");
   no(()->h.mutated(c->row(c,"0/2/10/2").put("ref_signature_sha256",hash(77))),"retained/raw reference mismatch");
   no(()->h.mutated(c->row(c,"0/2/10").put("children",4)),"missing complete child member");
   no(()->h.mutated(c->row(c,"0/17/0").put("parent_class","android.widget.FrameLayout")),"payable parent role");
  });
  one("swapped_merged_amounts_never_assign_a_unit_and_change_stable_values","HOST_AUTHORED_READ",()->{
   NativeXiaomiConfirmationPage.Page swapped=h.mutated(c->text(c,"0/2/8","￥199   ¥ 159"));
   yes(swapped.values().containsKey("unit_amount")&&swapped.values().get("unit_amount")==null,"neither amount position becomes known unit");
   yes(swapped.unitTokens.equals(Arrays.asList("199","159"))&&swapped.payable.equals("159"),"independent payable unaffected by literal token order");
   yes(!swapped.layoutSha.equals(h.page.layoutSha),"changed combined original text affects sealed layout");
  });
  one("legacy_null_unit_still_refuses_and_actual_total_above_budget_refuses","HOST_AUTHORED_NEGATIVE",()->{
   Rig r=new Rig(h);NativeXiaomiOrderPreviewProtocol.Frame f=h.pf(h.actual.frame);
   no(()->r.p.inspectConfirmation(new NativeXiaomiOrderPreviewProtocol.Confirmation(f,"AX3000T","白色",1,1,"CNY",null,"159",h.page.layoutSha),h.acceptedAt(h.actual.frame)),"old constructor does not admit arbitrary null");
   Derived expensive=h.derived(340,100,c->{text(c,"0/2/10/2","¥201");text(c,"0/17/0","支付宝支付¥201");});
   NativeXiaomiConfirmationPage.Page page=NativeXiaomiConfirmationPage.inspect(h.actual.goal,h.installed,expensive.frame);
   Rig r2=new Rig(h);no(()->r2.p.inspectConfirmation(NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(h.pf(expensive.frame),page),h.acceptedAt(expensive.frame)),"actual independently equal total still checked against owner budget");
  });
 }
 static void protocolCases(H h)throws Exception{
  one("one_actual_read_keeps_pending_and_cannot_mint_seal","ACTUAL_FIRST_READ_HOST_RESTORED_RETURNED_OUTCOME",()->{
   Rig r=new Rig(h);r.first();yes(r.p.phase()==NativeXiaomiOrderPreviewProtocol.Phase.AWAITING_CONFIRMATION_READ2,"first read pending");
   yes(get(r.session,"pending")==r.pending&&r.p.pendingDeadline(r.offer)==END,"same returned offer and original interval kept");
   yes(NativeXiaomiConfirmationPage.WAITING.equals(r.session.domain().phase)&&!r.session.domain().resultReady,"dedicated waiting domain, no SKU fallback");
   noInput(r.session.domain());no(()->r.p.confirmationSeal(),"one frame cannot seal");no(()->r.session.domain().requireCurrent(action(h.actual.frame,"done","success")),"waiting cannot claim success");
  });
  one("authored_independent_second_read_seals_and_same_frame_replay_does_not","HOST_AUTHORED_CONTINUATION",()->{
   Rig r=new Rig(h);r.first();r.session.observed(h.actual.frame);
   yes(r.p.phase()==NativeXiaomiOrderPreviewProtocol.Phase.AWAITING_CONFIRMATION_READ2,"same already published Frame never counts as read two");
   Derived d=r.second();yes(r.p.phase()==NativeXiaomiOrderPreviewProtocol.Phase.CONFIRMATION&&get(r.session,"pending")==null,"new second read completes pending");
   yes(r.session.domain().resultReady&&r.session.domain().phase.equals(NativeXiaomiConfirmationPage.READY),"sealed domain ready");
   yes(((Number)r.p.confirmationSeal().evidence().get("original_transition_deadline_elapsed_ms")).longValue()==END,"no new deadline");
   noInput(r.session.domain());yes(!Boolean.TRUE.equals(r.session.resultRecord().get("final_confirmation_recheck_verified")),"two-read readiness is not final done consumption");
  });
  one("second_capture_before_first_acceptance_and_changed_values_refuse","HOST_AUTHORED_NEGATIVES",()->{
   Rig r=new Rig(h);r.first();Derived early=h.derived(402,5,c->{});
   no(()->r.observed(early.frame,h.acceptedAt(h.actual.frame)+20),"capture must follow first acceptance, not only first capture");
   Rig r2=new Rig(h);r2.first();Derived changed=h.derived(403,2000,c->text(c,"0/2/8","￥199   ¥ 159"));
   no(()->r2.observed(changed.frame,h.acceptedAt(changed.frame)),"unknown-unit literal state participates in exact second-read equality");
  });
  one("second_acceptance_and_publication_remain_inside_actual_13_seconds","HOST_AUTHORED_CLOCK_NEGATIVES",()->{
   Rig r=new Rig(h);r.first();Derived d=h.derived(412,END-h.acceptedAt(h.actual.frame)-20,c->{});
   r.lease.at(END-10);r.lease.display.delayOnce=20;
   no(()->r.session.observed(d.frame),"post-live-check clock crossing original transition deadline refused");
   yes(r.p.phase()!=NativeXiaomiOrderPreviewProtocol.Phase.CONFIRMATION,"clock crossing cannot publish sealed ready");
   Rig r2=new Rig(h);r2.first();Derived d2=h.derived(413,END-h.acceptedAt(h.actual.frame)-30,c->{});
   r2.journal.pageDelay=30;
   no(()->r2.observed(d2.frame,END-20),"durable page publication crossing original interval refused");
   yes(!r2.session.ready(d2.completion),"late publication invalidates result");
  });
  one("first_and_second_page_journal_failures_never_publish_success","HOST_AUTHORED_IO_NEGATIVES",()->{
   for(int failedPage:new int[]{1,2}){Rig r=new Rig(h);r.journal.failPage=failedPage;boolean denied=false;
    try{r.first();if(failedPage==2)r.second();}catch(IOException expected){denied=true;}
    yes(denied&&r.p.phase()==NativeXiaomiOrderPreviewProtocol.Phase.REFUSED,"journal failure retires original confirmation protocol");
    yes(!r.session.ready(h.complete),"no success after failed publication");
   }
  });
 }
 static TaskCompletionGate gate(H h,NativeAppSession s,NotesCompletionEvidence.Frame f){
  TaskCompletionGate g=new TaskCompletionGate(h.actual.frame.taskId,h.instruction,h.authorization,h.selection);g.bindNativeSession(s);g.observed(f);return g;
 }
 static void sessionCases(H h)throws Exception{
  one("sealed_read_without_done_can_be_ready_but_cannot_consume","HOST_AUTHORED_CONTINUATION",()->{
   Rig r=new Rig(h);r.sealed();Derived fresh=h.derived(501,4000,c->{});r.observed(fresh.frame,h.acceptedAt(fresh.frame));
   yes(r.session.ready(fresh.completion),"normal post-seal complete read remains read-only ready");
   yes(r.session.acceptSuccess(9,id(509),fresh.completion,true)==null,"no accepted model done means no claim");
   yes(r.p.confirmationSeal()!=null,"read-only readiness did not consume original seal");
  });
  one("stale_done_new_read_then_new_done_then_fresh_once_completion","HOST_AUTHORED_COMBINED_PRODUCTION_CONSUMER",()->{
   Rig r=new Rig(h);Derived second=r.sealed();
   r.done(second.frame,9,509,false,true,h.acceptedAt(second.frame)+30);
   yes(get(r.session,"lastDone")==null,"stale done has no accepted lastDone");
   Derived afterStale=h.derived(510,4000,c->{});r.observed(afterStale.frame,h.acceptedAt(afterStale.frame));
   yes(r.session.ready(afterStale.completion),"existing stale reobserve remains legal and input-free");
   yes(r.session.acceptSuccess(9,id(509),afterStale.completion,true)==null,"stale done cannot provide completion");
   r.done(afterStale.frame,10,511,true,false,h.acceptedAt(afterStale.frame)+20);
   Derived finalRead=h.derived(512,6000,c->{});r.observed(finalRead.frame,h.acceptedAt(finalRead.frame));
   TaskCompletionGate completion=gate(h,r.session,finalRead.completion);
   yes(!completion.successClaim(10,id(511),finalRead.completion,false).verified,"original whole-tree rejection cannot consume");
   yes(r.p.confirmationSeal()!=null,"whole-tree failure leaves final recheck unspent");
   TaskCompletionGate.Check accepted=completion.successClaim(10,id(511),finalRead.completion,true);
   yes(accepted.verified,"real CompletionGate observed/ready/accept/evidence composition executes");
   Map<String,Object> result=r.session.resultRecord();
   yes(Boolean.TRUE.equals(result.get("final_confirmation_recheck_verified")),"result is accepted candidate result");
   yes(Boolean.FALSE.equals(result.get("order_submitted"))&&Boolean.FALSE.equals(result.get("payment_dispatched")),"no order or payment claim");
   yes(s(result,"display_summary").contains("当前页面应付人民币159元")&&s(result,"display_summary").contains("收货地址尚未设置"),"UI summary reads same accepted actual payable and missing address");
   for(int i=0;i<3;i++){yes(r.session.ready(finalRead.completion)&&completion.verified(finalRead.completion),"post-consume ready remains non-consuming");
    completion.evidence(finalRead.completion);yes(NativeAppEvidence.fingerprint(result).equals(NativeAppEvidence.fingerprint(r.session.resultRecord())),"stable accepted result across repeated evidence reads");}
   yes(Boolean.TRUE.equals(get(r.session,"orderPreviewConfirmationCandidateConsumed")),"one final candidate consumed");
   no(()->r.p.confirmationSeal(),"consumed capability is not reissued");
   yes(r.session.acceptSuccess(10,id(511),finalRead.completion,true)==null,"same success cannot consume twice");
  });
  one("final_candidate_cannot_borrow_old_done_or_earlier_capture","HOST_AUTHORED_NEGATIVE",()->{
   Rig r=new Rig(h);Derived second=r.sealed();r.done(second.frame,9,601,true,false,h.acceptedAt(second.frame)+100);
   Derived early=h.derived(602,2050,c->{});r.observed(early.frame,h.acceptedAt(second.frame)+120);
   yes(r.session.acceptSuccess(9,id(601),early.completion,true)==null,"new observation captured before exact done finish refused");
   yes(!r.session.ready(early.completion),"forbidden final-candidate attempt invalidates this Session");
   Derived afterRefusal=h.derived(606,6000,c->{});no(()->r.observed(afterRefusal.frame,h.acceptedAt(afterRefusal.frame)),"invalidated candidate Session also refuses a later otherwise-valid observation");
   Rig wrongRun=new Rig(h);Derived second2=wrongRun.sealed();wrongRun.done(second2.frame,9,601,true,false,h.acceptedAt(second2.frame)+100);
   Derived later=h.derived(603,6000,c->{});wrongRun.observed(later.frame,h.acceptedAt(later.frame));
   yes(wrongRun.session.acceptSuccess(10,id(604),later.completion,true)==null,"another step/run cannot borrow accepted done");
   Rig noNewRead=new Rig(h);Derived source=noNewRead.sealed();noNewRead.done(source.frame,9,605,true,false,h.acceptedAt(source.frame)+30);
   yes(noNewRead.session.acceptSuccess(9,id(605),source.completion,true)==null,"done source frame cannot stand in for its subsequent new read");
   yes(!noNewRead.session.ready(source.completion),"same-source forbidden candidate does not leave a reusable Session");
  });
  one("late_final_read_uses_task_and_lease_not_a_new_transition_interval","HOST_AUTHORED_CONTINUATION",()->{
   Rig r=new Rig(h);Derived second=r.sealed();long at=h.actual.frame.capturedElapsedMs+30000;
   r.done(second.frame,9,701,true,false,at-100);
   Derived late=h.derived(702,30000,c->{});r.observed(late.frame,h.acceptedAt(late.frame));
   yes(at>END&&r.session.acceptSuccess(9,id(701),late.completion,true)!=null,"later model done final read allowed only under original task/lease");
   Map<String,Object> result=r.session.resultRecord(),seal=m(result.get("confirmation_transition_seal"));
   yes(l(seal,"original_transition_deadline_elapsed_ms")==END,"sealed original 13s did not move");
  });
  one("post_seal_changed_payable_refuses_and_no_pay_target_is_issued","HOST_AUTHORED_NEGATIVE",()->{
   Rig r=new Rig(h);r.sealed();Derived changed=h.derived(720,4000,c->{text(c,"0/2/10/2","¥160");text(c,"0/17/0","支付宝支付¥160");});
   no(()->r.observed(changed.frame,h.acceptedAt(changed.frame)),"new independently read amount must equal exact original seal");
   yes(!r.session.ready(changed.completion),"changed sealed values do not leave a ready result");
  });

  one("post_seal_same_layout_new_profile_task_parent_or_token_refuses_before_READY","HOST_AUTHORED_OWNER_NEGATIVES",()->{
   for(int mode=0;mode<3;mode++){
    Rig r=new Rig(h);Derived second=r.sealed();WindowOwnership w=h.actual.ownership;
    WindowOwnership other=new WindowOwnership(h.actual.profile,w.generation,w.displayId,w.windowId,w.taskId+(mode==0?1:0),w.parentTaskId+(mode==1?1:0),
     mode==2?uuid(760):w.taskTokenId,uuid(761+mode),w.userId,w.userSerial,w.fullUid,w.observedElapsedMs+4000,w.expiresElapsedMs+4000);
    Derived changed=h.derived(764+mode,4000,c->{},other);
    NativeXiaomiConfirmationPage.Page same=NativeXiaomiConfirmationPage.inspect(h.actual.goal,h.installed,changed.frame);
    yes(same.values().equals(h.page.values()),"same actual layout/value does not imply same owner");
    no(()->r.observed(changed.frame,h.acceptedAt(changed.frame)),"original sealed task, parent and token must remain exact");
    yes(!r.session.ready(changed.completion),"cross-owner read cannot become READY");
   }
  });

  one("terminal_preserves_candidate_but_missing_cleanup_stays_unsuccessful","HOST_AUTHORED_CONSUMER_NOT_TERMINAL_SUCCESS",()->{
   Rig r=new Rig(h);Derived second=r.sealed();r.done(second.frame,9,731,true,false,h.acceptedAt(second.frame)+20);
   Derived fresh=h.derived(732,4000,census->{});r.observed(fresh.frame,h.acceptedAt(fresh.frame));
   yes(r.session.acceptSuccess(9,id(731),fresh.completion,true)!=null,"accepted candidate for terminal content test");
   Map<String,Object> result=r.session.resultRecord();r.session.retire();
   Map<String,Object> terminal=r.session.terminal(fresh.completion,h.gate.frame(),9,id(731),true,false,false,false,false,false,false,false,null,false,null,null,null);
   yes(NativeAppEvidence.fingerprint(result).equals(NativeAppEvidence.fingerprint(terminal.get("public_native_result"))),"same accepted result copied into terminal");
   yes(Boolean.FALSE.equals(terminal.get("completion_verified"))&&Boolean.FALSE.equals(terminal.get("business_verified")),"no actual worker exit/cleanup proof fabricated");
   Map<String,Object> twice=r.session.terminal(fresh.completion,h.gate.frame(),9,id(731),true,false,false,false,false,false,false,false,null,false,null,null,null);
   yes(twice.get("public_native_result")==null&&Boolean.FALSE.equals(twice.get("completion_verified")),"terminal claim remains one use");
  });
  one("ready_model_projection_is_compact_and_omits_full_result_census","HOST_AUTHORED_DOMAIN_USING_ACTUAL_VALUES",()->{
   Rig r=new Rig(h);Derived second=r.sealed();NativeAppDomain d=r.session.domain();
   Map<String,Object> prompt=d.promptEvidence();String projected=new String(ObservationCaptureEvidence.canonicalBytes(prompt),StandardCharsets.UTF_8);
   yes(!prompt.containsKey("result")&&!prompt.containsKey("source_frame"),"model view has no private full result or frame");
   Map<String,Object> provider=m(prompt.get("provider")),ref=m(provider.get("confirmation_read"));
   yes(Boolean.TRUE.equals(ref.get("complete_private_evidence_retained"))&&!ref.containsKey("frame"),"full Page replaced by exact evidence reference");
   yes(NativeAppEvidence.fingerprint(h.page.evidence()).length()==64,"original evidence is retained separately");
   yes(projected.getBytes(StandardCharsets.UTF_8).length<18000&&!projected.contains("\"complete_rows\"")&&!projected.contains("\"ref_signature_sha256\""),"compact model domain does not recursively expand census");
   String full=new String(ObservationCaptureEvidence.canonicalBytes(d.evidence()),StandardCharsets.UTF_8);
   metrics.put("ready_domain_prompt_bytes",projected.getBytes(StandardCharsets.UTF_8).length);metrics.put("ready_domain_prompt_sha256",sha(projected.getBytes(StandardCharsets.UTF_8)));
   metrics.put("ready_complete_domain_evidence_bytes",full.getBytes(StandardCharsets.UTF_8).length);metrics.put("ready_complete_domain_evidence_sha256",sha(full.getBytes(StandardCharsets.UTF_8)));
   metrics.put("original_prompt_source_bytes",Files.size(task.resolve("step-09-visual-prompt-source-0.json")));
   Files.write(out.resolveSibling("ready-domain-prompt.json"),projected.getBytes(StandardCharsets.UTF_8));
   byte[] raw=Files.readAllBytes(task.resolve("step-09-visual-prompt-source-0.json"));
   yes(sha(raw).equals("d64fd8391b5fa7d217d1077cf0720eff654ab4e308eff5e0783a40badf8d901e"),"actual complete eight-event controller source");
   JSONObject historical=new JSONObject(new String(raw,StandardCharsets.UTF_8)),data=historical.getJSONObject("original_controller_data");
   Object produced=h.prompt(r,second);JSONObject current=(JSONObject)get(produced,"visualPromptOriginal");
   for(String key:Arrays.asList("events","last_model_decision","last_transition"))current.put(key,data.get(key));
   yes(current.getJSONArray("events").length()==8&&current.getJSONArray("events").similar(data.getJSONArray("events")),"all eight original events retained verbatim");
   Method sections=LocalTaskController.class.getDeclaredMethod("promptSections",JSONObject.class);sections.setAccessible(true);
   yes(data.getJSONArray("fixed_intent_tools").length()==0&&current.getJSONArray("fixed_intent_tools").similar(data.getJSONArray("fixed_intent_tools")),"exact actual empty fixed-intent map, not null legacy schema");
   yes(current.get("action_schema").equals(data.get("action_schema")),"original action schema unchanged");
   yes(current.getJSONObject("screen").getString("observation_id").equals(second.frame.observationId),"full prompt uses the exact qualified current Frame");
   JSONObject visual=VisualPromptProjection.project(current);
   String text="UNTRUSTED_DATA\n"+((String)sections.invoke(null,visual)).replace("<","\\u003c")+"\nOWNER\n"+h.instruction;
   byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
   yes(bytes.length<32768&&!text.contains("\"complete_rows\"")&&!text.contains("\"ref_signature_sha256\""),"full READY visual prompt avoids recursively copying complete confirmation evidence");
   metrics.put("ready_full_actual_history_prompt_bytes",bytes.length);metrics.put("ready_full_actual_history_prompt_sha256",sha(bytes));
   metrics.put("ready_full_actual_history_events",8);metrics.put("original_native_model_prompt_bytes",historical.getInt("model_prompt_utf8_bytes"));
   metrics.put("original_native_model_prompt_sha256",historical.getString("model_prompt_sha256"));
   metrics.put("ready_prompt_is_host_serialization_not_actual_model_input",true);
   Files.write(out.resolveSibling("ready-full-history-prompt.txt"),bytes);

  });
 }
 public static void main(String[] args)throws Exception{
  if(args.length!=3)throw new IllegalArgumentException("fixture settings output");task=Paths.get(args[0]);out=Paths.get(args[2]);
  Map<String,String> original=new TreeMap<>();try(java.util.stream.Stream<Path> paths=Files.list(task)){for(Path p:(Iterable<Path>)paths.filter(Files::isRegularFile)::iterator)original.put(p.getFileName().toString(),sha(Files.readAllBytes(p)));}
  yes(original.size()==135,"complete 135-file original export");
  H h=new H(Paths.get(args[1]));actualCases(h);protocolCases(h);sessionCases(h);
  Map<String,String> after=new TreeMap<>();try(java.util.stream.Stream<Path> paths=Files.list(task)){for(Path p:(Iterable<Path>)paths.filter(Files::isRegularFile)::iterator)after.put(p.getFileName().toString(),sha(Files.readAllBytes(p)));}
  yes(original.equals(after),"all 135 original files unchanged");
  Map<String,Object> result=new LinkedHashMap<>();result.put("schema","hepta.confirmation-candidate-actual-replay.v1");
  result.put("passed",cases.stream().allMatch(c->Boolean.TRUE.equals(c.get("passed"))));result.put("case_count",cases.size());result.put("assertions",assertions);result.put("cases",cases);
  result.put("actual_confirmation_observations",1);result.put("host_authored_continuations",true);result.put("public_android_io_host_ports",true);
  result.put("restored_pending_outcome_host_state_port",true);result.put("private_ActionGuard_or_NodeRef_constructed",false);result.put("live_Android_dispatch_or_fresh_capture_qualified",false);
  result.put("phone_operations",0);result.put("model_inference",false);result.put("business_success_claimed",false);result.put("original_135_files_unchanged",true);result.put("metrics",metrics);
  Files.write(out,(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(new JSONObject(result).toString());if(!Boolean.TRUE.equals(result.get("passed")))throw new AssertionError("one or more qualification cases failed");
 }
}
