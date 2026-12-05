package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Calls complete current HAP methods in the real compiled application jar.
 * Detached synthetic value objects omit Android lifecycle/IPC. They are not
 * live lease, screenshot, permission or device evidence. No production class
 * or method is replaced. Each platform entry that would perform IO is absent. */
public final class XiaomiHapPeerHostTest {
 static Object unsafe;static int assertions;static final List<Map<String,Object>> cases=new ArrayList<>();
 static String mode;static final Class<?> HAP=HeptaAccessibilityService.class;
 static Object empty(Class<?> c)throws Exception{return unsafe.getClass().getMethod("allocateInstance",Class.class).invoke(unsafe,c);}
 static Field field(Class<?> c,String n)throws Exception{for(Class<?> x=c;x!=null;x=x.getSuperclass())try{Field f=x.getDeclaredField(n);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(c.getName()+"."+n);}
 static void put(Object o,String n,Object value)throws Exception{field(o.getClass(),n).set(o,value);}
 static Object get(Object o,String n)throws Exception{return field(o.getClass(),n).get(o);}
 static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
 interface Work{void run()throws Exception;}
 static void one(String name,Work w){Map<String,Object> row=new LinkedHashMap<>();row.put("name",name);int start=assertions;cases.add(row);try{w.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false);row.put("error",e.toString());e.printStackTrace();}row.put("assertions",assertions-start);}
 static boolean invoke(Object service,String name,Class<?>[] types,Object... args)throws Exception{
  Method m=HAP.getDeclaredMethod(name,types);m.setAccessible(true);
  try{return (Boolean)m.invoke(service,args);}catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;throw e;}
 }
 static final class Fixture{
  final XiaomiVisualPriceHostTest.Start start;
  final String task=XiaomiVisualPriceHostTest.id("detached-hap-peer-task");
  final TaskAuthorization.Gate auth;final BackgroundSession bg;final HeptaAccessibilityService service;
  final Object request,graph;final Class<?> requestType,graphType,budgetType;final Object budget;final WindowOwnership window;
  int budgetChecks;
  Fixture(String owner)throws Exception{
   if(owner.equals(XiaomiVisualPriceHostTest.OWNER))start=new XiaomiVisualPriceHostTest.Start(owner,XiaomiVisualPriceHostTest.exact());
   else {
    BackgroundTaskTarget t=BackgroundTaskTarget.resolveExplicitSelection(owner,XiaomiVisualPriceHostTest.PKG,Collections.singleton(XiaomiVisualPriceHostTest.PKG),XiaomiVisualPriceHostTest.exact());
    BackgroundSession.Selection selected=new BackgroundSession.Selection(t,true);
    start=(XiaomiVisualPriceHostTest.Start)empty(XiaomiVisualPriceHostTest.Start.class);
    put(start,"owner",owner);put(start,"target",t);put(start,"selection",selected);put(start,"auth",TaskAuthorization.parse(owner).forExecutionSelection(selected));
   }
   auth=start.auth.bind(task);
   bg=(BackgroundSession)empty(BackgroundSession.class);
   put(bg,"taskId",task);put(bg,"generation",XiaomiVisualPriceHostTest.GEN);put(bg,"ownerSha256",start.target.ownerSha256);
   put(bg,"selection",start.selection);put(bg,"displayId",7);
   window=new WindowOwnership(start.target.profileTarget,XiaomiVisualPriceHostTest.GEN,7,702,7021,7020,XiaomiVisualPriceHostTest.TOKEN,XiaomiVisualPriceHostTest.PROOF,10,10L,start.target.profileTarget.fullUid,1000,10000);
   service=(HeptaAccessibilityService)empty(HAP);field(HAP,"live").set(null,service);
   put(service,"lease",task);put(service,"taskAuthorization",auth);put(service,"taskBackground",bg);put(service,"taskObservationAdmissions",1);
   Object controller=empty(LocalTaskController.class);put(service,"ownedController",controller);
   requestType=Class.forName(HAP.getName()+"$ObservationRequest");request=empty(requestType);
   put(request,"taskId",task);put(request,"background",bg);put(request,"displayId",7);put(request,"readAuthorization",auth);
   put(request,"initialController",controller);put(request,"initialNativeTask",new Object());put(request,"taskReadOrdinal",1);
   put(request,"cancel",(HeptaAccessibilityService.Cancellation)()->false);
   put(request,"trace",empty(field(requestType,"trace").getType()));put(service,"activeObservation",request);
   graphType=Class.forName(HAP.getName()+"$Graph");graph=empty(graphType);
   put(graph,"packageName",XiaomiVisualPriceHostTest.PKG);put(graph,"displayId",7);
   put(graph,"backgroundGeneration",XiaomiVisualPriceHostTest.GEN);put(graph,"backgroundOwnerSha",start.target.ownerSha256);
   put(graph,"nativeActionBuilding",new ArrayList<>());put(graph,"nativeActionWindows",new LinkedHashMap<>());
   put(graph,"nativeActionWidth",100);put(graph,"nativeActionHeight",200);put(graph,"profileWindow",window);
   put(graph,"nativeActionTaskId",task);put(graph,"nativeActionAuthorizationSha",start.auth.sha256);
   put(graph,"nativeActionTargetSha",start.target.targetSha256);put(graph,"nativeActionGoalSha",start.target.nativeGoal.contractSha256);
   budgetType=Class.forName(HAP.getName()+"$GraphBudget");
   budget=Proxy.newProxyInstance(budgetType.getClassLoader(),new Class<?>[]{budgetType},(o,m,a)->{
    if(m.getName().equals("check")){budgetChecks++;return null;}if(m.getName().equals("deadline"))return 10000L;return null;});
  }
  boolean gate(String name)throws Exception{return invoke(service,name,new Class<?>[]{requestType},request);}
  boolean labels()throws Exception{return invoke(service,"capturedXiaomiLabelsAllowed",new Class<?>[]{graphType,BackgroundSession.class,budgetType},graph,bg,budget);}
  void all(boolean wanted)throws Exception{
   yes(gate("xiaomiInitialDiagnosticOwner")==wanted,"initial diagnostic owner");
   yes(gate("xiaomiObservationDiagnosticOwner")==wanted,"initial delegation of observation diagnostic owner");
   yes(gate("xiaomiHomeOwner")==wanted,"initial HOME owner");
   yes(labels()==wanted,"captured labels owner");
  }
 }
 public static void main(String[] args)throws Exception{
  mode=args[0];Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);unsafe=f.get(null);
  boolean candidate=mode.equals("candidate");
  one("price_four_real_HAP_entry_methods",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);x.all(candidate);yes(x.budgetChecks==(candidate?1:0),"budget is invoked only after accepted captured labels identity");});
  for(String owner:Arrays.asList(XiaomiVisualPriceHostTest.PREVIEW,XiaomiVisualPriceHostTest.MANUAL))
   one(owner.equals(XiaomiVisualPriceHostTest.PREVIEW)?"existing_complete_preview_preserved":"existing_manual_preview_preserved",()->{new Fixture(owner).all(true);});
  if(candidate){
   one("read_authorization_identity_changed",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);put(x.request,"readAuthorization",x.start.auth.bind(x.task));for(String n:Arrays.asList("xiaomiInitialDiagnosticOwner","xiaomiObservationDiagnosticOwner","xiaomiHomeOwner"))yes(!x.gate(n),n);});
   one("controller_identity_changed",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);put(x.request,"initialController",empty(LocalTaskController.class));for(String n:Arrays.asList("xiaomiInitialDiagnosticOwner","xiaomiObservationDiagnosticOwner","xiaomiHomeOwner"))yes(!x.gate(n),n);});
   one("physical_display_request_and_graph_refused",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);put(x.request,"displayId",0);put(x.graph,"displayId",0);x.all(false);});
   one("native_AX_mode_is_not_visual_HOME",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);put(x.request,"nativeAxMode",new Object());for(String n:Arrays.asList("xiaomiInitialDiagnosticOwner","xiaomiObservationDiagnosticOwner","xiaomiHomeOwner"))yes(!x.gate(n),n);});
   one("different_background_lease_refused",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);put(x.service,"taskBackground",empty(BackgroundSession.class));x.all(false);});
   one("replaced_service_refused",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);field(HAP,"live").set(null,empty(HAP));x.all(false);});
   one("wrong_actual_installation_refused",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);ProfileTarget bad=XiaomiVisualPriceHostTest.profile(10,10,20261010L,Collections.singletonMap("base",XiaomiVisualPriceHostTest.sha("wrong-apk")));put(x.start.selection,"profileTarget",bad);x.all(false);});
   one("price_unrecognized_owner_cannot_borrow_visual_path",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);put(x.start.target.nativeGoal,"recognition","synthetic-unrecognized");x.all(false);});
   one("price_wrong_tool_ceiling_refused",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);TreeSet<String> wrong=new TreeSet<>(x.start.target.nativeGoal.toolCeiling);wrong.add("synthetic_unavailable_tool");put(x.start.target.nativeGoal,"toolCeiling",wrong);x.all(false);});
   for(String key:Arrays.asList("nativeActionTaskId","nativeActionAuthorizationSha","nativeActionTargetSha","nativeActionGoalSha","backgroundGeneration","backgroundOwnerSha"))
    one("captured_labels_reject_changed_"+key,()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);put(x.graph,key,"wrong");yes(!x.labels(),key);yes(x.budgetChecks==0,"untrusted graph cannot consume capture budget");});
   one("captured_labels_requires_same_profile_proof",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);ProfileTarget bad=XiaomiVisualPriceHostTest.profile(11,11,20261010L,Collections.singletonMap("base",XiaomiVisualPriceHostTest.APK));put(x.graph,"profileWindow",new WindowOwnership(bad,XiaomiVisualPriceHostTest.GEN,7,702,7021,7020,XiaomiVisualPriceHostTest.TOKEN,XiaomiVisualPriceHostTest.PROOF,11,11L,bad.fullUid,1000,10000));boolean refused=false;try{x.labels();}catch(IllegalArgumentException|IllegalStateException expected){refused=true;}yes(refused,"full profile proof remains required");});
   one("captured_labels_budget_failure_propagates",()->{Fixture x=new Fixture(XiaomiVisualPriceHostTest.OWNER);Object denied=Proxy.newProxyInstance(x.budgetType.getClassLoader(),new Class<?>[]{x.budgetType},(o,m,a)->{throw new IllegalStateException("synthetic budget exhausted");});boolean refused=false;try{invoke(x.service,"capturedXiaomiLabelsAllowed",new Class<?>[]{x.graphType,BackgroundSession.class,x.budgetType},x.graph,x.bg,denied);}catch(IllegalStateException expected){refused=true;}yes(refused,"budget failure is not converted into capture eligibility");});
  }
  field(HAP,"live").set(null,null);
  boolean pass=true;for(Map<String,Object> row:cases)pass&=Boolean.TRUE.equals(row.get("passed"));
  Map<String,Object> report=new LinkedHashMap<>();report.put("schema","hepta.xiaomi137.hap-peer-host.v1");report.put("mode",mode);report.put("all_pass",pass);report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_details",cases);
  report.put("actual_full_compiled_HAP_methods_invoked",true);report.put("production_classes_replaced",false);report.put("detached_synthetic_values",true);report.put("phone_operations",0);report.put("service_constructor_or_Android_lifecycle_invoked",false);
  report.put("post_effect_TYPE_branch_executed",false);report.put("ordinary_HOME_branch_executed",false);report.put("NAO_copy_executed",false);report.put("runtime_scope_or_business_success_proved",false);
  Files.write(Paths.get(args[1]),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(report).toString());if(!pass)System.exit(1);
 }
}
