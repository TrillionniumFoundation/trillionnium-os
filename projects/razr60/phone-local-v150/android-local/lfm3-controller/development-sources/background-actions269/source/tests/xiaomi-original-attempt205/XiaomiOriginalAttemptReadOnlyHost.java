package org.trillionnium.hepta.local;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Actual 40dae input bytes never change. All later frames, clock/lease IO and
 * restored pending state are HOST_AUTHORED. No Service, ActionGuard or NodeRef
 * is constructed; real production Session/protocol/readers run unchanged. */
public final class XiaomiOriginalAttemptReadOnlyHost {
 interface Work {void run()throws Exception;}
 interface Change {void run(Map<String,Object> census)throws Exception;}
 static Path task;static boolean candidate;static int assertions;
 static final List<Map<String,Object>> cases=new ArrayList<>();
 static final String SOURCE="d285b3f219e346719008be1ae9e95d0d",AFTER="c8ade50bbbe442c69cedd4f9c01ea6fb";
 static final String PNG="b1cc9bc05aa5dab503cf3da2f0bfdf95ec5f7bfbf8e2b46a8eb710150281ba27";
 static final long END=2425967212L,PUBLISHED=2425957610L;
 static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
 static void one(String name,Work w){Map<String,Object> c=new LinkedHashMap<>();c.put("name",name);cases.add(c);int before=assertions;try{w.run();c.put("passed",true);}catch(Throwable e){c.put("passed",false);c.put("error",e.toString());e.printStackTrace();}c.put("assertions",assertions-before);}
 static void no(Work w)throws Exception{boolean refused=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException e){refused=true;}yes(refused,"real production boundary refuses");}
 @SuppressWarnings("unchecked") static Map<String,Object> m(Object o){return (Map<String,Object>)o;}
 static String s(Map<String,Object> v,String k){return (String)v.get(k);}
 static long n(Map<String,Object> v,String k){return ((Number)v.get(k)).longValue();}
 static String id(int n){return String.format(Locale.ROOT,"%032x",n);}
 static String hash(int n){return String.format(Locale.ROOT,"%064x",n);}
 static String uuid(int n){return String.format(Locale.ROOT,"00000000-0000-4000-8000-%012x",n);}
 static String sha(byte[] b){return ObservationCaptureEvidence.hash(b);}
 static Object copy(Object o){return XiaomiScrolledSelectorActualReplay.copy(o);}
 static Map<String,Object> read(String leaf)throws Exception{return new JSONObject(new String(Files.readAllBytes(task.resolve(leaf)),StandardCharsets.UTF_8)).toMap();}
 static Object get(Object o,String f)throws Exception{Field v=o.getClass().getDeclaredField(f);v.setAccessible(true);return v.get(o);}
 static void put(Object o,String f,Object v)throws Exception{Field k=o.getClass().getDeclaredField(f);k.setAccessible(true);k.set(o,v);}
 static Object allocate(Class<?> c)throws Exception{Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);return ((sun.misc.Unsafe)f.get(null)).allocateInstance(c);}
 static final class H {
  final XiaomiScrolledSelectorActualReplay.Actual source,after;
  final NativeAppEvidence.Installed installed;final NativeXiaomiSkuPage.Page sku;
  final Map<String,Object> owner,entry,sourcePage,action,outcome,attempt,background;
  final BackgroundTaskTarget target;final BackgroundSession.Selection selection;final TaskAuthorization authorization;
  H(Path settings)throws Exception{
   yes(sha(Files.readAllBytes(task.resolve("result.json"))).equals("6d0a6528e66851ea7aa6f73b3fe437650c78e45b65a61481ff558931ed4f5322"),"exact failed203 result");
   source=new XiaomiScrolledSelectorActualReplay.Actual(task,SOURCE,8,"1042c5726b91499580d747d90a3a5433bb926b5125d24168022dc6dae9b5836f",PNG);
   after=new XiaomiScrolledSelectorActualReplay.Actual(task,AFTER,9,"875b25e44efb3f2f624ece730ac931ffbfd0dd8715601e2c78278f1c1ba68158",PNG);
   installed=new NativeAppEvidence.Installed(source.profile);
   sku=NativeXiaomiSkuPage.inspect(source.goal,installed,source.frame,NativeXiaomiSkuPage.image(source.frame,source.pngBytes,XiaomiSkuActualReplay.CODEC));
   owner=read("owner.json");entry=read("native-order-preview-entry.json");sourcePage=read("native-app-page-0008.json");action=read("step-08-action.json");outcome=read("native-app-outcome-08.json");attempt=m(outcome.get("attempt"));background=m(action.get("background_session"));
   Map<String,Object> auto=m(m(m(owner.get("task_authorization")).get("execution_target")).get("automatic_target_resolution"));
   BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(Files.readAllBytes(settings),StandardCharsets.UTF_8));
   yes(prefs.sha256.equals(auto.get("saved_target_list_sha256")),"actual owner saved preferences match exactly");
   TaskAuthorization initial=TaskAuthorization.parse(s(owner,"instruction"));BackgroundAutoTargetResolver.Resolution resolved=BackgroundAutoTargetResolver.resolve(s(owner,"instruction"),prefs,initial);
   target=BackgroundTaskTarget.resolveAutomaticSelection(s(owner,"instruction"),resolved.confirm(resolved.choose(s(auto,"selected_instance")),s(auto,"start_nonce"),s(auto,"actual_runtime_generation_id"),s(auto,"actual_runtime_configuration_sha256")));
   selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);
   yes(target.targetSha256.equals(after.frame.targetSha)&&authorization.sha256.equals(after.frame.authorizationSha)&&NativeAppObservation.selectionSha(selection).equals(after.frame.selectionSha),"production target/authorization/selection equal original");
   yes(after.frame.capturedElapsedMs==2425956302L&&n(m(after.phone.get("capture")),"published_elapsed_ms")==PUBLISHED,"actual capture and publication timestamps unchanged");
  }
  NativeXiaomiOrderPreviewProtocol.Frame pf(NativeAppEvidence.Frame f){
   WindowOwnership w=f.profileWindow;Map<String,Object> v=new LinkedHashMap<>();
   v.put("task_id",f.taskId);v.put("owner_sha256",f.ownerSha);v.put("goal_sha256",target.nativeGoal.contractSha256);v.put("execution_target_sha256",f.targetSha);v.put("authorization_sha256",f.authorizationSha);v.put("selection_sha256",f.selectionSha);
   v.put("installed_set_sha256",installed.apkSetSha256);v.put("profile_target_sha256",w.targetSha256);v.put("user_id",w.userId);v.put("user_serial",w.userSerial);v.put("full_uid",w.fullUid);v.put("profile_task_id",w.taskId);v.put("profile_parent_task_id",w.parentTaskId);v.put("profile_task_token_id",w.taskTokenId);v.put("background_generation",f.generation);v.put("display_id",f.displayId);
   return new NativeXiaomiOrderPreviewProtocol.Frame(v,f.observationId,f.sourceRecordSha,sha(ObservationCaptureEvidence.canonicalBytes(f.pixelNativeCensus.completeReceipt().get("census"))),f.packageName,w.sha256,f.capturedElapsedMs,f.windowId,f.rotation);
  }
  NativeAppEvidence.Frame derived(int tag,long delta,Change change,byte[] pixels,WindowOwnership supplied)throws Exception{
   Map<String,Object> c=m(copy(after.census));change.run(c);WindowOwnership old=after.ownership;
   WindowOwnership w=supplied!=null?supplied:new WindowOwnership(after.profile,old.generation,old.displayId,old.windowId,old.taskId,old.parentTaskId,old.taskTokenId,uuid(tag),old.userId,old.userSerial,old.fullUid,old.observedElapsedMs+delta,old.expiresElapsedMs+delta);
   c.put("profile_window",w.evidence());c.put("profile_owner",NativeAppEvidence.profileActionIdentity(w));
   for(String k:Arrays.asList("read_started_elapsed_ms","read_completed_elapsed_ms","census_captured_elapsed_ms"))c.put(k,Long.valueOf(n(c,k)+delta));
   Map<String,Object> clocks=m(copy(after.timeline));for(String k:clocks.keySet())clocks.put(k,Long.valueOf(n(clocks,k)+delta));
   byte[] raw=pixels==null?after.pngBytes:pixels;NativeAppEvidence.Frame f=after.frame;PixelNativeCensusEvidence.Png png=PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(raw),f.width,f.height);
   PixelNativeCensusEvidence proof=PixelNativeCensusEvidence.fromCapturedGraph(c,id(tag),f.capturedElapsedMs+delta,installed.apkSetSha256,png,clocks);proof=proof.withPersistedReceipt(proof.receiptBytes());
   return new NativeAppEvidence.Frame(f.taskId,f.ownerSha,f.targetSha,f.authorizationSha,f.selectionSha,id(tag),f.packageName,f.generation,f.treeSha,f.stateSha,sha(raw),hash(tag),hash(tag+20000),f.displayId,f.windowId,f.rotation,f.width,f.height,f.left,f.top,f.right,f.bottom,f.capturedElapsedMs+delta,false,true,after.nodes(c),1,true,w,null,proof);
  }
  NativeAppEvidence.Frame later(int tag,long delta)throws Exception{return derived(tag,delta,c->{},null,null);}
 }
 /** Actual scope/display facts plus authored Android getter and time carriers. */
 static final class LeasePort {
  final BackgroundSession background;final PublicOwnGroupPolicy.Scope scope;final PublicOwnGroupPolicy.Readback original;final PublicOwnGroupPolicy.LiveLease lease;final Object token=new Object();final android.view.Display display;int count;
  LeasePort(H h)throws Exception{
   scope=PublicOwnGroupPolicy.Scope.fromWire(s(h.background,"public_own_group_scope_wire"));original=PublicOwnGroupPolicy.Readback.fromWire(s(m(h.background.get("last_broker_response")),"public_own_group_readback_wire"),scope);lease=new PublicOwnGroupPolicy.LiveLease(token,scope);background=(BackgroundSession)allocate(BackgroundSession.class);
   android.content.Context context=new android.content.Context();context.keyguard=new android.app.KeyguardManager();android.hardware.display.DisplayManager manager=new android.hardware.display.DisplayManager();display=new android.view.Display();display.id=original.display.displayId;display.name=original.display.name;display.flags=original.display.flags;manager.display=display;context.display=manager;
   Map<String,Object> fields=new LinkedHashMap<>();fields.put("context",context);fields.put("taskId",h.after.frame.taskId);fields.put("selection",h.selection);fields.put("generation",h.after.frame.generation);fields.put("displayId",h.after.frame.displayId);fields.put("displayName",original.display.name);fields.put("createdElapsed",scope.createdElapsedMs);fields.put("expiresElapsed",scope.expiresElapsedMs);fields.put("bootCount",scope.bootCount);fields.put("publicOwnGroupScope",scope);fields.put("publicScopeOwner",token);fields.put("publicScopeLease",lease);fields.put("state","ACTIVE");for(Map.Entry<String,Object> e:fields.entrySet())put(background,e.getKey(),e.getValue());android.provider.Settings.Global.BOOT=scope.bootCount;
  }
  void at(long now)throws Exception{android.os.SystemClock.NOW=now;String request=uuid(30000+(++count));PublicOwnGroupPolicy.Readback proof=new PublicOwnGroupPolicy.Readback(scope,request,now,now,original.privileges,original.credentials,original.display,original.physical);lease.registerRootRpc(token,proof,0,request,now,now,new PublicOwnGroupPolicy.AppDisplay(display.id,display.name,display.flags,true,now,now));put(background,"publicScopeReadback",proof);put(background,"lastResponse",new JSONObject().put("request_id",request).put("display_scope_sha256",scope.sha256));}
 }
 static final class Journal implements NativeAppSession.Journal {
  final H h;final Map<String,Map<String,Object>> values=new LinkedHashMap<>();final Map<String,byte[]> pixels=new HashMap<>();long delay;boolean ioFail,imageFail;
  Journal(H h){this.h=h;pixels.put(SOURCE,h.source.pngBytes);pixels.put(AFTER,h.after.pngBytes);}
  public void write(String leaf,Map<String,Object> value)throws Exception{if(ioFail)throw new IOException("HOST_AUTHORED journal refusal");yes(!values.containsKey(leaf),"create-only fixture journal");values.put(leaf,NativeAppEvidence.immutableMap(value));android.os.SystemClock.NOW+=delay;}
  public NativeXiaomiSkuPage.Image skuImage(NativeAppEvidence.Frame f)throws Exception{if(imageFail)throw new IOException("HOST_AUTHORED new PNG read refusal");byte[] raw=pixels.get(f.observationId);yes(raw!=null,"specific original or labeled authored image required");return NativeXiaomiSkuPage.image(f,raw,XiaomiSkuActualReplay.CODEC);}
 }
 static final class Rig {
  final H h;final NativeAppSession session;final NativeXiaomiOrderPreviewProtocol protocol;final NativeXiaomiOrderPreviewProtocol.Offer offer;final LeasePort lease;final Journal journal;final TaskAuthorization.Gate gate;final Object pending;final long finished;final String run;
  Rig(H h)throws Exception{
   this.h=h;journal=new Journal(h);gate=h.authorization.bind(h.after.frame.taskId);NativeXiaomiOrderPreviewProtocol.Frame source=h.pf(h.source.frame);
   protocol=new NativeXiaomiOrderPreviewProtocol(new NativeXiaomiOrderPreviewProtocol.Owner(source.identity,"AX3000T","白色",1,h.target.nativeGoal.orderPreview.capYuan),source,m(h.entry.get("query_and_card_history")),n(h.entry,"original_task_deadline_elapsed_ms"),n(h.entry,"original_lease_deadline_elapsed_ms"));offer=protocol.inspectCapturedSku(source,h.sku,source.captured);
   Map<String,Object> execution=m(h.action.get("action_execution")),guard=m(execution.get("native_action_guard"));run=s(h.attempt,"model_run_id");finished=n(h.attempt,"dispatch_finished_elapsed_ms");protocol.reserve(offer,run,s(guard,"action_sha256"),n(h.attempt,"dispatch_started_elapsed_ms"));protocol.returned(offer,run,s(guard,"action_sha256"),NativeAppEvidence.fingerprint(execution),finished);yes(protocol.pendingDeadline(offer)==END,"actual immutable original 13 second deadline");
   NativeAppDomain before=new NativeAppDomain(h.source.frame,"product_order_preview_sku",Collections.singleton(h.sku.checkout.id),Collections.emptyMap(),Collections.singletonMap(h.sku.checkout.id,offer.purpose),false,Collections.emptyMap(),null,Collections.singletonList("confirmation_missing"),null,null,offer);
   session=new NativeAppSession(h.after.frame.taskId,gate,h.selection,h.installed,h.after.frame.selectionSha,h.after.frame.generation,h.after.frame.displayId,()->{},journal);lease=new LeasePort(h);lease.at(h.source.frame.capturedElapsedMs);session.bindOrderPreviewLifetime(lease.background,n(h.entry,"original_task_deadline_elapsed_ms"),android.os.SystemClock.NOW);session.bindOrderPreviewClock(()->android.os.SystemClock.elapsedRealtime());
   put(session,"current",before);put(session,"previewPageAfter",h.source.frame);put(session,"previewObserved",m(m(h.sourcePage.get("domain")).get("provider")).get("model_selector_capture"));put(session,"orderPreviewEntry",h.entry);put(session,"orderPreviewProtocol",protocol);put(session,"orderPreviewOffer",offer);put(session,"orderPreviewSku",h.sku);put(session,"ordinal",8);put(session,"observationOrdinal",8);
   ActionDecision a=ActionDecision.parse(new JSONObject(m(h.action.get("action"))).toString(),ActionDecision.IME_ACTION_SCHEMA);Class<?> type=Class.forName("org.trillionnium.hepta.local.NativeAppSession$Attempt");Constructor<?> c=type.getDeclaredConstructor(int.class,int.class,String.class,ActionDecision.class,NativeAppDomain.class,String.class,NativeCtripFlightPage.Page.class,NativeXiaomiProductPage.Page.class,long.class,java.time.LocalDate.class);c.setAccessible(true);pending=c.newInstance(8,8,run,a,before,offer.purpose,null,null,n(h.attempt,"dispatch_started_elapsed_ms"),null);
   put(pending,"finished",finished);put(pending,"receipt",m(h.attempt.get("actual_action_receipt")));put(pending,"journaled",true);put(pending,"outcomeJournaled",true);put(session,"pending",pending);yes(get(pending,"guard")==null,"no input guard or Service effect capability constructed");
  }
  void observe(NativeAppEvidence.Frame f,long now)throws Exception{journal.pixels.putIfAbsent(f.observationId,h.after.pngBytes);lease.at(now);session.observed(f);}
  void first()throws Exception{observe(h.after.frame,PUBLISHED+1);}
  void later(int tag,long delta)throws Exception{observe(h.later(tag,delta),PUBLISHED+delta+1);}
  int count()throws Exception{return ((Number)get(get(session,"orderPreviewReadOnlyWait"),"additionalReads")).intValue();}
  void noActions(){NativeAppDomain d=session.domain();yes(d.clickIds.isEmpty()&&d.editValues.isEmpty()&&d.purposes.isEmpty()&&!d.backAllowed&&!d.resultReady,"pending/unknown domain grants no input or success");}
 }
 public static void main(String[] args)throws Exception{
  if(args.length!=4)throw new IllegalArgumentException("baseline|candidate ACTUAL_TASK SETTINGS_JSON OUT_JSON");candidate="candidate".equals(args[0]);task=Paths.get(args[1]);H h=new H(Paths.get(args[2]));
  one("actual_complete_source_and_after_are_same_strict_SKU",()->{NativeXiaomiSkuPage.Page p=NativeXiaomiSkuPage.inspect(h.target.nativeGoal,h.installed,h.after.frame,NativeXiaomiSkuPage.image(h.after.frame,h.after.pngBytes,XiaomiSkuActualReplay.CODEC));h.sku.requireFresh(p,n(h.attempt,"dispatch_finished_elapsed_ms"),PUBLISHED+1,END);yes(h.sku.layoutSha.equals(p.layoutSha)&&Arrays.equals(h.source.pngBytes,h.after.pngBytes),"full actual PNG and complete native facts equal");no(()->NativeXiaomiConfirmationPage.inspect(h.target.nativeGoal,h.installed,h.after.frame));});
  one("actual_first_after_baseline_terminal_candidate_read_only_pending",()->{Rig r=new Rig(h);r.first();r.noActions();if(candidate){yes(r.session.pendingObservation().required()&&r.protocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.AWAITING_CONFIRMATION,"original spent attempt stays pending");yes(r.count()==0,"exactly two further reads");no(()->r.session.requireModelPlanning());}else yes(r.session.pendingObservation()==null&&r.protocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.DESTINATION_UNVERIFIED,"old actual stop reproduced");});
  if(candidate){
   one("two_additional_frames_exhaust_without_reinput",()->{Rig r=new Rig(h);r.first();r.later(101,1000);r.noActions();yes(r.count()==1&&r.session.pendingObservation().required(),"one read remains");r.later(102,2000);r.noActions();yes(r.count()==2&&r.session.pendingObservation()==null&&r.protocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.DESTINATION_UNVERIFIED,"second unchanged read ends incomplete");no(()->r.later(103,3000));});
   one("duplicate_current_frame_and_new_pending_wrappers_do_not_refill",()->{Rig r=new Rig(h);r.first();Object first=get(r.session,"orderPreviewReadOnlyWait");r.session.observed(h.after.frame);yes(r.count()==0&&get(r.session,"orderPreviewReadOnlyWait")==first,"duplicate does not allocate");for(int i=0;i<4;i++)yes(r.session.pendingObservation().required(),"same original pending identity");r.later(111,1000);r.later(112,2000);yes(r.count()==2&&r.session.pendingObservation()==null,"wrappers cannot regain count");});
   one("exact_original_deadline_rejects_new_acceptance",()->{Rig r=new Rig(h);r.first();no(()->r.observe(h.later(120,1000),END));});
   one("bounded_deadline_never_renews",()->{Rig r=new Rig(h);r.first();yes(r.session.boundedObservationDeadline(END+9000,PUBLISHED+1)==END,"original13seconds retained");no(()->r.session.boundedObservationDeadline(END+9000,END));no(()->r.later(121,1000));});
   one("journal_delay_cannot_publish_after_original_deadline",()->{Rig r=new Rig(h);r.journal.delay=END-PUBLISHED;no(()->r.first());no(()->r.session.domain());});
   one("Stop_authorization_gate_refuses_later_frame",()->{Rig r=new Rig(h);r.first();r.gate.retire();no(()->r.later(130,1000));});
   one("retired_Session_refuses_later_frame",()->{Rig r=new Rig(h);r.first();r.session.retire();no(()->r.later(131,1000));});
   one("different_background_generation_refuses",()->{Rig r=new Rig(h);r.first();put(r.lease.background,"generation",uuid(140));no(()->r.later(140,1000));});
   one("original_task_deadline_controls",()->{Rig r=new Rig(h);r.first();put(r.session,"orderPreviewTaskDeadline",PUBLISHED+500);no(()->r.later(141,1000));});
   one("original_lease_deadline_controls",()->{Rig r=new Rig(h);r.first();put(r.lease.background,"expiresElapsed",PUBLISHED+500);no(()->r.later(142,1000));});
   one("another_Attempt_cannot_adopt_budget",()->{Rig r=new Rig(h);r.first();Rig other=new Rig(h);put(r.session,"pending",other.pending);no(()->r.later(150,1000));});
   one("another_Offer_cannot_adopt_budget",()->{Rig r=new Rig(h);r.first();Rig other=new Rig(h);put(r.session,"orderPreviewOffer",other.offer);no(()->r.later(151,1000));});
   one("protocol_deadline_change_refuses",()->{Rig r=new Rig(h);r.first();put(r.protocol,"transitionDeadline",END-1);no(()->r.later(152,1000));});
   one("new_id_same_capture_time_cannot_renew",()->{Rig r=new Rig(h);r.first();no(()->r.observe(h.later(160,0),PUBLISHED+1));});
   one("pre_effect_frame_is_not_a_new_read",()->{Rig r=new Rig(h);r.first();no(()->r.observe(h.source.frame,PUBLISHED+1));});
   one("new_PNG_IO_failure_cannot_be_retried",()->{Rig r=new Rig(h);r.journal.imageFail=true;boolean refused=false;try{r.first();}catch(IOException e){refused=true;}yes(refused,"image IO failure preserved");no(()->r.session.domain());});
   one("journal_failure_invalidates_scope",()->{Rig r=new Rig(h);r.journal.ioFail=true;boolean refused=false;try{r.first();}catch(IOException e){refused=true;}yes(refused,"journal IO failure preserved");no(()->r.session.domain());});
   one("changed_quantity_is_not_same_SKU",()->{Rig r=new Rig(h);r.first();NativeAppEvidence.Frame f=h.derived(170,1000,c->{for(Object v:(List<?>)c.get("nodes")){Map<String,Object> row=m(v);if("1".equals(row.get("text"))){row.put("text","2");row.put("label","2");}}},null,null);r.observe(f,PUBLISHED+1001);r.noActions();yes(r.session.pendingObservation()==null,"conflicting page ends incomplete");});
   one("single_pixel_change_does_not_wait",()->{Rig r=new Rig(h);r.first();NativeCalendarDateProjection.Pixels p=XiaomiSkuActualReplay.CODEC.decode(h.after.pngBytes);int[] pixels=p.copyArgb();pixels[0]^=1;byte[] b=XiaomiSkuActualReplay.CODEC.encode(new NativeCalendarDateProjection.Pixels(p.width,p.height,pixels));NativeAppEvidence.Frame f=h.derived(171,1000,c->{},b,null);r.journal.pixels.put(f.observationId,b);r.observe(f,PUBLISHED+1001);r.noActions();yes(r.session.pendingObservation()==null,"full PNG mismatch cannot wait");});
   one("count_evidence_preserves_false_authority",()->{Rig r=new Rig(h);r.first();r.later(180,1000);Map<String,Object> e=m(r.session.pendingObservation().evidence().get("original_attempt_read_only_wait"));yes(n(e,"additional_reads_consumed")==1&&n(e,"maximum_additional_reads")==2&&n(e,"original_transition_deadline_elapsed_ms")==END,"durable original count/clock");yes(Boolean.FALSE.equals(e.get("grants_action_authority"))&&Boolean.FALSE.equals(e.get("action_replayed"))&&Boolean.FALSE.equals(e.get("model_requested")),"no input or model authority");yes(m(e.get("last_verified_unchanged_sku")).get("source_png_sha256").equals(PNG),"image provenance retained");});
  }
  one("actual_failed_history_and_images_unchanged",()->{h.source.unchanged();h.after.unchanged();yes(sha(Files.readAllBytes(task.resolve("result.json"))).equals("6d0a6528e66851ea7aa6f73b3fe437650c78e45b65a61481ff558931ed4f5322"),"failed original retained");});
  boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));Map<String,Object> report=new LinkedHashMap<>();report.put("schema","hepta.xiaomi-original-attempt-read-only.host.v1");report.put("mode",args[0]);report.put("passed",passed);report.put("case_count",cases.size());report.put("assertions",assertions);report.put("cases",cases);report.put("actual_task",h.after.frame.taskId);report.put("actual_two_frames_reconstructed",true);report.put("later_frames_are_host_authored",true);report.put("restored_completed_attempt_is_host_state_input",true);report.put("real_Service_or_input_capability_created",false);report.put("phone_operations",0);report.put("model_runs",0);report.put("business_success_claimed",false);
  Files.write(Paths.get(args[3]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(report).toString());if(!passed)System.exit(1);
 }
}
