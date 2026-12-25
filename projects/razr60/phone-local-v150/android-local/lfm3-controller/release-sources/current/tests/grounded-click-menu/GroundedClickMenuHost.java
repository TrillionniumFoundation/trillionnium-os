package org.trillionnium.hepta.local;
import android.graphics.Rect;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;
/** Finite HOST regression through the actual Observation constructor. Android
 * ownership, time and AX value objects are synthetic; no capture, model request,
 * input, approval or completion is executed. The policy/Node semantic methods,
 * bounded selection, removal and complete evidence publication are production. */
public final class GroundedClickMenuHost {
 static final sun.misc.Unsafe U;
 static final String PKG="com.zui.filemanager", OWNER="在所选应用中搜索“host-menu-check”文件。";
 static int checks,cases;
 static final JSONArray results=new JSONArray();
 static Path out;
 static {try{Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);U=(sun.misc.Unsafe)f.get(null);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
 @SuppressWarnings("unchecked") static <T>T blank(Class<T> c)throws Exception{return (T)U.allocateInstance(c);}
 static Field field(Class<?> c,String n)throws Exception{for(Class<?> k=c;k!=null;k=k.getSuperclass())try{Field f=k.getDeclaredField(n);f.setAccessible(true);return f;}catch(NoSuchFieldException e){}throw new NoSuchFieldException(n);}
 static void set(Object o,String n,Object v)throws Exception{field(o.getClass(),n).set(o,v);}
 static Object get(Object o,String n)throws Exception{return field(o.getClass(),n).get(o);}
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static String sha(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte v:java.security.MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}
 static String source(Class<?> c)throws Exception{return new File(c.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalPath();}
 static LocalModelEngine.RuntimeGeneration runtime(Path dir)throws Exception{
  byte[] b=RuntimeConfigTransaction.selected("qwen3.5-4b-q4_0","npu");
  Path p=dir.resolve("runtime-config.json");Files.write(p,b);Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("rw-------"));
  Method read=RuntimeConfigTransaction.class.getDeclaredMethod("read",File.class,int.class);read.setAccessible(true);
  RuntimeConfigTransaction.Snapshot s=(RuntimeConfigTransaction.Snapshot)read.invoke(null,p.toFile(),65536);
  LocalRuntimeConfig c=RuntimeConfigTransaction.decode(s);s.unchanged();return new LocalModelEngine.RuntimeGeneration(c,s,null,null);
 }
 static final class Provider implements LocalInference{
  final LocalRuntimeConfig c;final boolean image;
  Provider(LocalRuntimeConfig c,boolean image){this.c=c;this.image=image;}
  public LocalRuntimeConfig configuration(){return c;}
  public boolean acceptsObservedImage(){return image;}
  public void beginTask(String t){throw new AssertionError("no model task");}
  public Handle generate(String a,String b,File f,DecisionGrammar d,int n,long m,Callback cb){throw new AssertionError("no model request");}
  public void cancelTask(){throw new AssertionError("no cancel");}
  public TaskCleanup endTask(String t){throw new AssertionError("no close proof");}
 }
 static GeneralAppObservation.Node node(String id,String parent,String label,String hint,String resource,
         boolean click,boolean edit,boolean scroll,int children)throws Exception{
  GeneralAppObservation.Node n=blank(GeneralAppObservation.Node.class);
  set(n,"id",id);set(n,"path","0/"+id.substring(1));set(n,"parent",parent);
  set(n,"text",label);set(n,"description","");set(n,"hint",hint);set(n,"resource",resource);
  set(n,"clazz",edit?"android.widget.EditText":children>0?"android.widget.FrameLayout":"android.widget.TextView");
  set(n,"visible",true);set(n,"enabled",true);set(n,"clickable",click);set(n,"editable",edit);
  set(n,"password",false);set(n,"scrollable",scroll);set(n,"heading",false);set(n,"collection",false);
  set(n,"focused",edit);set(n,"selected",false);set(n,"checkable",false);set(n,"checked",false);
  set(n,"showingHintText",false);set(n,"children",children);set(n,"window",77);
  set(n,"bounds",new Rect(0,0,600,40));Set<Integer> a=new TreeSet<>();
  if(click)a.add(16);if(edit)a.add(2097152);if(scroll)a.add(4096);set(n,"actions",a);
  set(n,"fingerprint",n.json().toString());return n;
 }
 static List<GeneralAppObservation.Node> page()throws Exception{
  return Arrays.asList(
   node("n1","","","","",false,false,false,9),
   node("n2","n1","","",PKG+":id/search_mag_icon",true,false,false,0),
   node("n3","n1","搜索「所有设备」文件","搜索「所有设备」文件",PKG+":id/tv_search_text",true,false,false,0),
   node("n4","n1","全部","",PKG+":id/tab_title",true,false,false,0),
   node("n5","n1","删除","",PKG+":id/delete",true,false,false,0),
   node("n6","n1","","",PKG+":id/search_editor",true,true,false,0),
   node("n7","n1","","",PKG+":id/pane",true,false,true,0),
   node("n10","n1","","",PKG+":id/search_clear_btn",true,false,false,0),
   node("n11","n1","","",PKG+":id/delete_button",true,false,false,0),
   node("n12","n1","","",PKG+":id/semantic_parent",true,false,false,1),
   node("n13","n12","继续","",PKG+":id/child_text",false,false,false,0));
 }
 static final class Rig{
  final Object run;final GeneralAppObservation view;final GeneralAppObservation.Graph graph;
  final String before;final Provider provider;
  Rig(String name,List<GeneralAppObservation.Node> nodes,boolean image)throws Exception{
   Path dir=out.resolve(name);Files.createDirectory(dir);android.os.SystemClock.setNanos(10000000000L);
   LocalProbeApplication app=blank(LocalProbeApplication.class);LocalModelEngine engine=blank(LocalModelEngine.class);
   LocalModelEngine.RuntimeGeneration rt=runtime(dir);set(engine,"runtime",rt);set(app,"model",engine);set(app,"initialized",true);
   HeptaAccessibilityService service=blank(HeptaAccessibilityService.class);field(HeptaAccessibilityService.class,"live").set(null,service);
   GeneralAppSession session=new GeneralAppSession(app);set(app,"generalApp",session);
   GeneralAppTaskIntent intent=GeneralAppTaskIntent.parse(OWNER);TaskAuthorization auth=TaskAuthorization.parseForGeneralApp(OWNER);
   Class<?> rc=Class.forName("org.trillionnium.hepta.local.GeneralAppSession$Run");
   Constructor<?> runCtor=rc.getDeclaredConstructor(GeneralAppSession.class,GeneralAppPreferences.Selection.class,GeneralAppTaskIntent.class,TaskAuthorization.class,boolean.class);
   runCtor.setAccessible(true);run=runCtor.newInstance(session,null,intent,auth,true);set(session,"active",run);
   String task=(String)get(run,"task"),gen=UUID.randomUUID().toString();
   ProfileIdentity profile=new ProfileIdentity(10,10L,0,ProfileIdentity.MANAGED);
   ProfileInstallation target=new ExplicitProfileTarget(profile,1010001,PKG,PKG+"/"+PKG+".MainActivity",1L,
       Collections.singletonMap("base","d".repeat(64)),Collections.singleton("e".repeat(64)));
   GeneralAppPreferences.Selection selected=blank(GeneralAppPreferences.Selection.class);set(selected,"target",target);
   set(run,"selected",selected);
   GeneralAppResource resource=blank(GeneralAppResource.class);set(resource,"selected",selected);set(resource,"task",task);
   set(resource,"generation",gen);set(resource,"display",21);set(resource,"expires",600000L);set(run,"resource",resource);
   provider=new Provider(rt.configuration(),image);set(run,"inference",provider);
   ((GeneralAppReadTaskResult.Progress)get(run,"readTask")).bind(PKG,gen,auth.sha256,target.sha256,21,570000L);
   JSONArray rawWindows=new JSONArray().put(new JSONObject().put("id",77).put("display",21).put("task",32).put("type",1).put("layer",0)
      .put("active",true).put("focused",true).put("bounds","0 0 600 1000").put("title","Synthetic HOST page").put("package",PKG)
      .put("root_refreshed",true).put("root_window",77));
   GeneralAppWindowSet windows=GeneralAppWindowSet.checked(rawWindows,21,PKG);
   GeneralAppObservation.Window win=blank(GeneralAppObservation.Window.class);
   set(win,"id",77);set(win,"display",21);set(win,"task",32);set(win,"set",windows);set(win,"meta",windows.canonical);
   Constructor<?> gc=GeneralAppObservation.Graph.class.getDeclaredConstructor(rc,GeneralAppObservation.Window.class);gc.setAccessible(true);
   graph=(GeneralAppObservation.Graph)gc.newInstance(run,win);
   for(GeneralAppObservation.Node n:nodes)graph.nodes.put(n.id,n);
   before=graph.json().toString();set(graph,"sha256",sha((windows.canonical+"\n"+before).getBytes(StandardCharsets.UTF_8)));
   WindowOwnership a=new WindowOwnership(target,gen,21,77,32,31,UUID.randomUUID().toString(),UUID.randomUUID().toString(),10,10,1010001,9990,15000);
   WindowOwnership b=new WindowOwnership(target,gen,21,77,32,31,UUID.randomUUID().toString(),UUID.randomUUID().toString(),10,10,1010001,9995,15000);
   Constructor<?> oc=GeneralAppObservation.class.getDeclaredConstructor(rc,long.class,long.class,GeneralAppObservation.Graph.class,WindowOwnership.class,WindowOwnership.class);
   oc.setAccessible(true);
   try{view=(GeneralAppObservation)oc.newInstance(run,9990L,10000L,graph,a,b);}
   catch(InvocationTargetException e){throw new RuntimeException("actual Observation constructor: "+e.getCause(),e.getCause());}
  }
  boolean click(String id)throws Exception{JSONArray a=view.evidence.getJSONArray("click_nodes");for(int i=0;i<a.length();i++)if(id.equals(a.getString(i)))return true;return false;}
  void sameGraph()throws Exception{
   check(before.equals(graph.json().toString()),"raw AX nodes unchanged");
   check(before.equals(view.evidence.getJSONArray("nodes").toString()),"all original nodes retained in evidence");
   check(Boolean.FALSE.equals(view.evidence.get("image_captured")),"no image in synthetic constructor");
   check(!view.evidence.getBoolean("goal_verified"),"no invented result proof");
   check(view.evidence.getBoolean("requires_fresh_action_validation"),"original dispatch freshness still required");
  }
 }
 static void finishCase(String name)throws Exception{cases++;results.put(new JSONObject().put("name",name).put("passed",true));}
 public static void main(String[] args)throws Exception{
  out=Paths.get(args[0]);Files.createDirectory(out);String mode=args[1],expected=args[2],jar=args[3];
  check(source(GeneralAppObservation.class).equals(new File(expected).getCanonicalPath()),"actual Observation CodeSource");
  for(Class<?> c:new Class<?>[]{GeneralAppActionPolicy.class,GeneralAppAutonomousClickMenu.class,GeneralAppSession.class,GeneralAppReadTaskResult.class})
   check(source(c).equals(new File(jar).getCanonicalPath()),"unchanged original class "+c.getSimpleName());
  Rig r=new Rig("text",page(),false);r.sameGraph();
  GeneralAppObservation.Node n2=r.graph.nodes.get("n2"),n10=r.graph.nodes.get("n10");
  check(n2.semantic(r.graph.nodes).isEmpty()&&n10.semantic(r.graph.nodes).isEmpty(),"actual raw semantic, not resource fallback");
  for(GeneralAppObservation.Node n:Arrays.asList(n2,n10))
   check(GeneralAppActionPolicy.unlabelledUnknownClick(GeneralAppActionPolicy.Verdict.CONFIRM,OWNER,PKG,"click",n.semantic(r.graph.nodes),n.hint,n.resource,n.password,false),"same unchanged dispatch rejection");
  if("baseline".equals(mode)){
   check(r.click("n2")&&r.click("n10"),"baseline reproduces offered-but-rejected empty leaves");finishCase("original empty-label offered/rejected mismatch");
  }else{
   check(!r.click("n2")&&!r.click("n10"),"unexecutable empty leaves not advertised");check(r.click("n3"),"actual semantic search survives");
   check("ordinary_local_navigation".equals(r.view.evidence.getJSONObject("action_policy").getString("n3")),"valid navigation policy unchanged");
   finishCase("same search/clear icon defect removed and n3 retained");
   for(String id:new String[]{"n4","n5","n11","n12"}){
    check(r.click(id),"meaningful or consequential confirmation retained: "+id);
    check("human_confirmation_required".equals(r.view.evidence.getJSONObject("action_policy").getString(id)),"confirmation not promoted: "+id);
   }
   check("继续".equals(r.graph.nodes.get("n12").semantic(r.graph.nodes)),"real child semantics retained");
   finishCase("semantic and consequential confirmation remain unchanged");
   check(!r.click("n6")&&!r.click("n7"),"unknown click facet removed");
   check(r.view.evidence.getJSONArray("editable_nodes").toList().contains("n6"),"original edit facet retained");
   check(((Map<?,?>)get(r.view,"scrolls")).containsKey("n7"),"original scroll facet retained");
   finishCase("edit and scroll facets stay in the same bounded menu");
   Rig image=new Rig("image",page(),true);image.sameGraph();
   check(image.click("n2")&&image.click("n10"),"image-capable model menu unchanged");
   finishCase("image provider remains outside this text-only change");
   int max=field(GeneralAppObservation.class,"MAX_TARGETS").getInt(null);
   List<GeneralAppObservation.Node> many=new ArrayList<>();
   many.add(node("n1","","","","",false,false,false,max+2));
   for(int i=2;i<max+3;i++)many.add(node("n"+i,"n1","","",PKG+":id/icon_"+i,true,false,false,0));
   String late="n"+(max+3);many.add(node(late,"n1","搜索","",PKG+":id/search",true,false,false,0));
   Rig bounded=new Rig("bounded",many,false);bounded.sameGraph();
   check(!bounded.click(late),"removed candidates never refill original cap");
   check(bounded.view.evidence.getJSONArray("click_nodes").length()==0,"only originally offered unknown clicks removed");
   finishCase("original target cap is not refilled after removal");
  }
  JSONObject result=new JSONObject().put("passed",true).put("mode",mode).put("cases",cases).put("checks",checks).put("results",results)
   .put("actual_Observation_constructor",true).put("original_policy_and_semantic_methods",true).put("synthetic_AX_and_ownership_value_ports",true)
   .put("Phone_operations",0).put("model_requests",0).put("action_dispatches",0).put("confirmation_approvals",0).put("business_success_claimed",false)
   .put("observation_codesource",source(GeneralAppObservation.class)).put("original_full_jar",jar);
  Files.write(out.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result);
 }
}
