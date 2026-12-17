package org.trillionnium.hepta.local;
import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
import static org.trillionnium.hepta.local.CalendarSelectionReadActual188HostTest.*;
/** Real189 failure and production private guards; detached HOST states are
 * not Android authority. No screenshot, input or publication is executed. */
public final class CalendarSelectionRequestActual189HostTest {
 static int cases,assertions;static final List<String> names=new ArrayList<String>();
 static Class<?> OBS,REQ;static Actual original188;
 interface Check{void run()throws Exception;}interface Edit{void apply(Fixture f)throws Exception;}
 static void ok(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
 static void test(String n,Check b)throws Exception{b.run();cases++;names.add(n);}
 static void refuses(Check b,String part)throws Exception{
  try{b.run();}catch(Throwable t){while(t instanceof InvocationTargetException)t=((InvocationTargetException)t).getTargetException();
   ok(t instanceof IllegalArgumentException||t instanceof IllegalStateException,"typed refusal: "+t);
   ok(t.getMessage()!=null&&t.getMessage().contains(part),"expected "+part+", got "+t);return;}
  throw new AssertionError("expected refusal: "+part);
 }
 static Object invoke(Object o,String n,Class<?>[] t,Object...a)throws Exception{Method m=o.getClass().getDeclaredMethod(n,t);m.setAccessible(true);return m.invoke(o,a);}
 static Object request(Fixture f)throws Exception{
  Constructor<?> c=REQ.getDeclaredConstructor(String.class,File.class,HeptaAccessibilityService.ObservationCallback.class,HeptaAccessibilityService.Cancellation.class,long.class,BackgroundSession.class);c.setAccessible(true);
  return c.newInstance(TASK,f.dir,f.observer,f.cancel,NEW_END,f.g.bg);
 }
 static final class Fixture {
  final Gate g;final Object cap,controller,observer,request;final File dir=new File("unopened-host-task");
  final AtomicBoolean cancelled=new AtomicBoolean();int delivered,errors;
  final HeptaAccessibilityService.Cancellation cancel=()->cancelled.get();
  final HeptaAccessibilityService.ObservationCallback callback=new HeptaAccessibilityService.ObservationCallback(){public void onObservation(PhoneObservation v){delivered++;}public void onError(String e){errors++;}};
  Fixture()throws Exception{
   android.os.SystemClock.setHostElapsedRealtime(READ_START);g=new Gate(original188);cap=g.cap(READ_START);controller=alloc(LocalTaskController.class);
   set(cap,"producerConsumed",true);set(cap,"producerService",g.service);set(cap,"producerController",controller);set(cap,"recordSha",INPUT_SHA);set(cap,"record",Collections.emptyMap());
   Constructor<?> c=OBS.getDeclaredConstructor(HeptaAccessibilityService.class,LocalTaskController.class,READ,File.class,HeptaAccessibilityService.Cancellation.class,long.class,HeptaAccessibilityService.ObservationCallback.class);
   c.setAccessible(true);observer=c.newInstance(g.service,controller,cap,dir,cancel,NEW_END,callback);
   request=CalendarSelectionRequestActual189HostTest.request(this);invoke(observer,"bind",new Class<?>[]{REQ},request);
   // Authored detached admission state, never a live producer claim.
   set(observer,"admitted",true);set(request,"taskReadOrdinal",6);set(g.service,"taskObservationAdmissions",6);set(request,"readAuthorization",g.gate);
  }
  void binding(long now)throws Exception{invoke(observer,"requireRequestBinding",new Class<?>[]{long.class},now);}
  PhoneObservation pixel(long at)throws Exception{PhoneObservation p=(PhoneObservation)alloc(PhoneObservation.class);set(p,"captureKind",ObservationCaptureEvidence.PIXELS);set(p,"capturedElapsedMillis",at);set(p,"screenshot",new File("unopened-host.png"));set(p,"screenshotSha256",INPUT_SHA);return p;}
  void publication(PhoneObservation p,long now)throws Exception{invoke(observer,"requirePublicationBinding",new Class<?>[]{PhoneObservation.class,long.class},p,now);}
  void finished()throws Exception{set(request,"finished",true);set(g.service,"activeObservation",null);}
 }
 static void changed(String n,Edit e,String p)throws Exception{test(n,()->{Fixture f=new Fixture();e.apply(f);refuses(()->f.binding(READ_START),p);});}
 static JSONObject pinned189(Path r,String n,String pin)throws Exception{byte[] b=Files.readAllBytes(r.resolve(n));ok(sha(b).equals(pin),"actual189 "+n);return new JSONObject(new String(b,StandardCharsets.UTF_8));}
 public static void main(String[] args)throws Exception{
  if(args.length!=4)throw new IllegalArgumentException("OUT ACTUAL188_TASK ACTUAL189_TASK EXACT_JAR");
  Path jar=Paths.get(args[3]).toRealPath(),actual=Paths.get(args[2]);
  for(Class<?> c:Arrays.asList(NativeAppSession.class,LocalTaskController.class,HeptaAccessibilityService.class))ok(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"exact JAR "+c.getSimpleName());
  original188=original(Paths.get(args[1]));configureRead();OBS=type("org.trillionnium.hepta.local.HeptaAccessibilityService$CalendarSelectionReadObserver");REQ=type("org.trillionnium.hepta.local.HeptaAccessibilityService$ObservationRequest");
  JSONObject terminal=pinned189(actual,"result.json","068e184c7eba11e65ca1f2f63f0b6a1bb635f253630146b725dfa10064edb39b");
  JSONObject read=pinned189(actual,"native-calendar-selection-read-attempt.json","c0bda8126cf16189ddbafd52d3ee6e2ef678f583434dc42a683695d5d6ae5b56");
  test("actual189_failed_business_and_distinct_caps",()->{
   ok("failed".equals(terminal.getString("status")),"old failure stays failed");ok(!terminal.getBoolean("completion_verified")&&!terminal.getBoolean("goal_independently_verified"),"no business success");
   ok(read.getLong("original_callback_elapsed_ms")==2280359542L&&read.getLong("read_deadline_elapsed_ms")==2280379542L,"callback plus20s");ok(read.getLong("original_action_deadline_elapsed_ms")==2280363155L,"input unchanged");ok(!Files.exists(actual.resolve("step-03-after.json")),"no accepted FORM invented");});
  test("actual189_settle_expired_inside_read_cap",()->{
   JSONArray a=terminal.getJSONObject("observation_diagnostics").getJSONArray("records");JSONObject last=a.getJSONObject(a.length()-1);
   ok(last.getInt("request_sequence")==6&&last.getLong("elapsed_ms")==15884,"actual sixth request");ok(last.getLong("deadline_elapsed_ms")==2280379542L&&"failed".equals(last.getString("terminal")),"read cap");ok(ObservationStabilityGate.SETTLE_LIMIT_MS==15000&&ObservationStabilityGate.TOTAL_LIMIT_MS==20000,"Gate unchanged");});
  test("private_typed_observer_no_serialized_constructor",()->{
   ok(Modifier.isPrivate(OBS.getModifiers())&&Modifier.isFinal(OBS.getModifiers()),"private final owner");for(Constructor<?> c:OBS.getDeclaredConstructors()){ok(!Modifier.isPublic(c.getModifiers()),"not public");for(Class<?> t:c.getParameterTypes())ok(t!=Map.class&&t!=JSONObject.class&&t!=String.class,"no serialized constructor");}});
  test("pure_binding_after_input_expiry_uses_original_cap",()->{Fixture f=new Fixture();f.binding(OLD_END+1);f.g.require(f.cap,OLD_END+1);ok(get(f.request,"calendarSelectionObserver")==f.observer,"exact request");ok(get(f.request,"readBefore")==null&&get(f.request,"postEffectPermit")==null,"no old calendar or OPEN authority");});
  test("exact_deadline_refuses",()->{Fixture f=new Fixture();f.binding(NEW_END-1);refuses(()->f.binding(NEW_END),"cap expired");});
  test("clock_regression_refuses",()->{Fixture f=new Fixture();refuses(()->f.binding(READ_START-1),"cap expired");});
  test("observer_cannot_bind_second_request",()->{Fixture f=new Fixture();Object second=request(f);refuses(()->invoke(f.observer,"bind",new Class<?>[]{REQ},second),"one actual callback-bound");ok(get(f.observer,"request")==f.request,"first retained");});
  changed("different_callback",f->set(f.request,"callback",f.callback),"same single admitted");
  changed("typed_observer_removed",f->set(f.request,"calendarSelectionObserver",null),"same single admitted");
  changed("cancel_object_substituted",f->set(f.request,"cancel",(HeptaAccessibilityService.Cancellation)()->false),"same single admitted");
  changed("cancelled",f->f.cancelled.set(true),"same single admitted");
  changed("different_task",f->set(f.request,"taskId","00000000000000000000000000000000"),"same single admitted");
  changed("different_background",f->set(f.request,"background",new Gate(original188).bg),"same single admitted");
  changed("different_authorization",f->set(f.request,"readAuthorization",new Gate(original188).gate),"same single admitted");
  changed("admission_ordinal_changed",f->set(f.g.service,"taskObservationAdmissions",7),"same single admitted");
  changed("admission_ordinal_zero",f->set(f.request,"taskReadOrdinal",0),"same single admitted");
  changed("extended_deadline",f->set(f.request,"deadline",NEW_END+1),"same single admitted");
  changed("not_admitted",f->set(f.observer,"admitted",false),"same single admitted");
  changed("already_delivered",f->set(f.observer,"delivered",true),"same single admitted");
  changed("sticky_identity_rejection",f->set(f.observer,"identityRejected",true),"same single admitted");
  for(String n:Arrays.asList("initialController","initialNativeTask","postEffectController","ordinaryReadController","nativeAxMode"))changed("cannot_borrow_"+n,f->set(f.request,n,new Object()),"same single admitted");
  changed("cannot_borrow_old_readBefore",f->set(f.request,"readBefore",alloc(PhoneObservation.class)),"same single admitted");
  changed("post_identity_rejected",f->set(f.request,"postEffectIdentityRejected",true),"same single admitted");
  changed("closed_cap",f->((AutoCloseable)f.cap).close(),"same single calendar selection observation producer");
  changed("different_producer_controller",f->set(f.cap,"producerController",alloc(LocalTaskController.class)),"same single calendar selection observation producer");
  changed("different_producer_service",f->set(f.cap,"producerService",alloc(HeptaAccessibilityService.class)),"same single calendar selection observation producer");
  test("second_service_entry_retires_first",()->{Fixture f=new Fixture();refuses(()->((HeptaAccessibilityService)f.g.service).observeNativeCalendarSelection((LocalTaskController)f.controller,(NativeAppSession.CalendarSelectionRead)f.cap,f.dir,f.cancel,NEW_END,f.callback),"observation already consumed");ok(Boolean.TRUE.equals(get(f.cap,"closed"))&&f.delivered==0,"no new request/publication");});
  test("read_error_stays_consumed_and_delivers_once",()->{Fixture f=new Fixture();((HeptaAccessibilityService.ObservationCallback)f.observer).onError("host-failure");((HeptaAccessibilityService.ObservationCallback)f.observer).onError("duplicate");ok(f.errors==1&&f.delivered==0,"one error only");ok(Boolean.TRUE.equals(get(f.cap,"closed"))&&Boolean.TRUE.equals(get(f.cap,"producerConsumed")),"failed cap consumed");});
  test("detached_binding_is_not_live_FORM_sampling_authority",()->{Fixture f=new Fixture();set(f.g.service,"activeObservation",f.request);ok(!(Boolean)invoke(f.g.service,"calendarSelectionObservationOwner",new Class<?>[]{REQ},f.request),"live owner refused");ok(!(Boolean)invoke(f.g.service,"ctripFormSamplingOwner",new Class<?>[]{REQ,long.class},f.request,READ_START),"FORM sampling refused");});
  test("pure_pixel_publication_exact_2s_boundary",()->{Fixture f=new Fixture();f.finished();f.publication(f.pixel(READ_START+1),READ_START+2001);ok(f.delivered==0,"pure guard is not publication");});
  test("pixel_publication_2s_plus_one_refuses",()->{Fixture f=new Fixture();f.finished();refuses(()->f.publication(f.pixel(READ_START+1),READ_START+2002),"new fresh calendar");});
  test("publication_requires_finished_request",()->{Fixture f=new Fixture();refuses(()->f.publication(f.pixel(READ_START+1),READ_START+2),"new fresh calendar");});
  test("publication_requires_retired_active_slot",()->{Fixture f=new Fixture();f.finished();set(f.g.service,"activeObservation",f.request);refuses(()->f.publication(f.pixel(READ_START+1),READ_START+2),"new fresh calendar");});
  test("publication_old_capture_refuses",()->{Fixture f=new Fixture();f.finished();refuses(()->f.publication(f.pixel(CALLBACK),READ_START+2),"new fresh calendar");});
  test("publication_future_capture_refuses",()->{Fixture f=new Fixture();f.finished();refuses(()->f.publication(f.pixel(READ_START+3),READ_START+2),"new fresh calendar");});
  for(String n:Arrays.asList("screenshot","screenshotSha256","captureKind"))test("publication_requires_"+n,()->{Fixture f=new Fixture();f.finished();PhoneObservation p=f.pixel(READ_START+1);set(p,n,null);refuses(()->f.publication(p,READ_START+2),"new fresh calendar");});
  test("publication_does_not_renew_read_cap",()->{Fixture f=new Fixture();f.finished();refuses(()->f.publication(f.pixel(NEW_END-1),NEW_END),"cap expired");});
  test("callback_rejects_detached_HOST_frame_before_delivery",()->{Fixture f=new Fixture();f.finished();((HeptaAccessibilityService.ObservationCallback)f.observer).onObservation(f.pixel(READ_START+1));ok(f.delivered==0&&f.errors==1&&Boolean.TRUE.equals(get(f.cap,"closed")),"live owner required before success");});
  test("events_refuse_boundary_unknown_untyped_regression",()->{
   Class<?> m=type("org.trillionnium.hepta.local.HeptaAccessibilityService$ObservationEventWatermark");Constructor<?> c=m.getDeclaredConstructor(long.class,long.class,long.class,long.class);c.setAccessible(true);Object before=c.newInstance(1L,0L,1L,0L);Method only=m.getDeclaredMethod("onlyContentSince",m);only.setAccessible(true);
   ok((Boolean)only.invoke(c.newInstance(2L,0L,2L,0L),before),"known content");for(long[] v:new long[][]{{2,1,1,0},{2,0,1,1},{2,0,1,0},{0,0,0,0}})ok(!(Boolean)only.invoke(c.newInstance(v[0],v[1],v[2],v[3]),before),"boundary preserved");});
  sampling();
  JSONObject report=new JSONObject().put("schema","hepta.calendar-selection-request190-host.v1").put("passed",true).put("cases",cases).put("assertions",assertions).put("case_names",new JSONArray(names))
   .put("production_jar",jar.toString()).put("production_jar_sha256",sha(Files.readAllBytes(jar))).put("actual189_task","feab8088070b4f6fb3c0aa62b6d6a253").put("immutable_cap_fixture_task",TASK)
   .put("phone_operations",0).put("input_executed",false).put("model_executions",0).put("actual_android_observation_or_publication_executed",false).put("date_or_business_completion_verified",false)
   .put("fixture_scope","Exact189 failure facts; exact188 receipt plus detached authored private states run production guards. Live owner refuses them. Complete Android sampling/capture/publication remains a phone gate.");
  Files.write(Paths.get(args[0]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions).put("result",args[0]));
 }
 static Object graph(String digest,int window)throws Exception{
  Object g=alloc(type("org.trillionnium.hepta.local.HeptaAccessibilityService$Graph"));Object r=alloc(android.graphics.Rect.class);
  set(r,"left",0);set(r,"top",0);set(r,"right",1224);set(r,"bottom",2992);set(g,"bounds",r);
  set(g,"packageName",NativeCtripFlightPage.PACKAGE);set(g,"windowId",window);set(g,"rotation",0);set(g,"digest",digest);return g;
 }
 static ObservationStabilityGate.FrameKey key(Fixture f,Object g,boolean form)throws Exception{
  Method m=HeptaAccessibilityService.class.getDeclaredMethod("calendarSelectionSamplingKey",REQ,g.getClass(),boolean.class);m.setAccessible(true);return (ObservationStabilityGate.FrameKey)m.invoke(null,f.request,g,form);
 }
 static void sampling()throws Exception{
  test("two_stable_old_calendar_samples_cannot_consume_FORM_read",()->{
   Fixture f=new Fixture();Object calendar=graph(INPUT_SHA,1584),form=graph(sha("form".getBytes(StandardCharsets.UTF_8)),1583);
   ObservationStabilityGate gate=new ObservationStabilityGate(READ_START,NEW_END);
   ok(key(f,calendar,false)==null,"old calendar has no complete FORM key");
   ok(gate.sample(READ_START+10,key(f,calendar,false),true)==ObservationStabilityGate.Result.WAIT,"first old calendar waits");
   ok(gate.sample(READ_START+210,key(f,calendar,false),true)==ObservationStabilityGate.Result.WAIT,"stable old calendar still waits");
   ok(gate.sample(READ_START+500,key(f,form,true),true)==ObservationStabilityGate.Result.WAIT,"first complete FORM seeds");
   ok(gate.sample(READ_START+700,key(f,form,true),true)==ObservationStabilityGate.Result.READY,"second same FORM ready within original budget");
  });
  test("ordinary_graph_sampling_remains_unchanged",()->{
   Fixture f=new Fixture();set(f.request,"calendarSelectionObserver",null);Object calendar=graph(INPUT_SHA,1584);ObservationStabilityGate gate=new ObservationStabilityGate(READ_START,NEW_END);
   ok(key(f,calendar,false)!=null,"ordinary key retained");ok(gate.sample(READ_START+10,key(f,calendar,false),true)==ObservationStabilityGate.Result.WAIT,"first ordinary seed");ok(gate.sample(READ_START+210,key(f,calendar,false),true)==ObservationStabilityGate.Result.READY,"ordinary equal pair unchanged");
  });
  test("non_FORM_wait_never_extends_15s_settle",()->{Fixture f=new Fixture();Object calendar=graph(INPUT_SHA,1584);ObservationStabilityGate gate=new ObservationStabilityGate(READ_START,NEW_END);ok(gate.sample(READ_START+14999,key(f,calendar,false),true)==ObservationStabilityGate.Result.WAIT,"just before settle");ok(gate.sample(READ_START+15000,key(f,calendar,false),true)==ObservationStabilityGate.Result.EXPIRED,"same 15s endpoint");});
 }
}
