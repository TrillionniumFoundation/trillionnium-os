package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
/** Actual full controller exports using recorded Notes observations and explicit host IO.
 * No device input, model execution, provider success or speed claim. */
public final class MobiNotesPromptProjectionHostTest {
 private static Object call(Class<?> c,String n,Class<?>[] t,Object...a)throws Exception{Method m=c.getDeclaredMethod(n,t);m.setAccessible(true);return m.invoke(null,a);}
 private static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 private static void set(Class<?> c,String n,Object o)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);f.set(null,o);}
 private static void write(Path p,String s)throws Exception{Files.write(p,s.getBytes(StandardCharsets.UTF_8));}
 private static JSONObject data(String s)throws Exception{
  String first="UNTRUSTED_DATA\n",boundary="\nOWNER\n";
  if(!s.startsWith(first)||s.indexOf(boundary)<0)throw new AssertionError("actual prompt envelope");
  return new JSONObject(s.substring(first.length(),s.indexOf(boundary)));
 }
 private static void save(Path root,String name,Object f,LocalRuntimeConfig config)throws Exception{
  Path out=root.resolve(name);Files.createDirectories(out);
  if(field(f,"nativeDomain")!=null)throw new AssertionError("native domain in "+name);
  String prompt=(String)field(f,"text");
  write(out.resolve("prompt.txt"),prompt);write(out.resolve("data.json"),data(prompt).toString());
  write(out.resolve("system.txt"),(String)call(LocalTaskController.class,"systemPrompt",new Class<?>[]{LocalRuntimeConfig.class},config));
  write(out.resolve("grammar.gbnf"),((DecisionGrammar)field(f,"grammar")).text);
  Method budget=f.getClass().getDeclaredMethod("budgetJson");budget.setAccessible(true);
  write(out.resolve("budget.json"),((JSONObject)budget.invoke(f)).toString());
  JSONObject original=(JSONObject)field(f,"visualPromptOriginal");
  if(original!=null){
   write(out.resolve("original.json"),original.toString());
   Method evidence=f.getClass().getDeclaredMethod("visualPromptEvidence",String.class);evidence.setAccessible(true);
   String schema=name.startsWith("mobi-notes")?"hepta.notes-model-metadata-projection.v1":"hepta.visual-model-metadata-projection.v1";
   write(out.resolve("evidence.json"),((JSONObject)evidence.invoke(f,schema)).toString());
  }
 }
 @SuppressWarnings("unchecked")
 private static Object notes(Path fixture,LocalRuntimeConfig config,int step)throws Exception{
  byte[] bytes=Files.readAllBytes(fixture);
  if(!"160346f0506ccac079efc1b86c5f1ec957a7d01cbfa24a83e365ae5787cf5669".equals(MobiMindContract.sha(bytes)))throw new AssertionError("recorded Notes fixture changed");
  Class<?> test=NotesTaskScopeHostTest.class;
  set(test,"files",new JSONObject(new String(bytes,StandardCharsets.UTF_8)).getJSONObject("files"));
  String owner=((JSONObject)call(test,"raw",new Class<?>[]{String.class},"owner.json")).getString("instruction");
  set(test,"owner",owner);
  TaskCompletionGate completion=(TaskCompletionGate)call(test,"gate",new Class<?>[]{});
  for(int i=1;i<step;i++)call(test,"replay",new Class<?>[]{TaskCompletionGate.class,int.class},completion,i);
  String prefix=String.format(java.util.Locale.ROOT,"step-%02d-",step);
  JSONObject raw=(JSONObject)call(test,"raw",new Class<?>[]{String.class},prefix+"before.json");
  PhoneObservation phone=(PhoneObservation)call(test,"phone",new Class<?>[]{JSONObject.class},raw);
  NotesCompletionEvidence.Frame before=(NotesCompletionEvidence.Frame)call(test,"frame",new Class<?>[]{JSONObject.class},raw);
  completion.observed(before);
  JSONObject archived=data((String)call(test,"originalText",new Class<?>[]{String.class},prefix+"prompt.txt"));
  JSONArray events=(JSONArray)call(test,"history",new Class<?>[]{JSONArray.class},archived.getJSONArray("events"));
  String task="3a086c73df614b87a0cfd3cc06710942";
  TaskAuthorization auth=TaskAuthorization.parse(owner);
  Map<String,org.trillionnium.hepta.background.FixedIntentTarget> targets=
   (Map<String,org.trillionnium.hepta.background.FixedIntentTarget>)call(test,"targets",new Class<?>[]{});
  Map<String,String> apps=new LinkedHashMap<String,String>();
  apps.put(NotesCompletionEvidence.NOTES,"Moto 笔记");apps.put("org.trillionnium.hepta.local","Hepta");
  apps.put(targets.get("web.search").packageName,"浏览器");
  Object[] args={owner,new AppCatalogueRanker(apps,owner).search("",0),phone,events,null,null,null,config,
   new RepeatActionGuard(),new SameStateNoEffectGuard(),auth.bind(task).frame(),null,targets,completion,
   new NotesTaskPhaseGuard(task,auth),new CalculatorTaskInputGuard(task,auth)};
  for(Method m:LocalTaskController.class.getDeclaredMethods())
   if("prompt".equals(m.getName())&&m.getParameterTypes().length==args.length){
    m.setAccessible(true);return m.invoke(null,args);
   }
  throw new AssertionError("actual full controller prompt unavailable");
 }
 public static void main(String[] a)throws Exception{
  if(a.length==2&&"--project-json".equals(a[0])){
   JSONObject source=new JSONObject(new String(Files.readAllBytes(Paths.get(a[1])),StandardCharsets.UTF_8));
   String original=source.toString();JSONObject projected=VisualPromptProjection.project(source);
   if(!source.toString().equals(original))throw new AssertionError("projection mutated input");
   System.out.println(projected.toString());return;
  }
  Path out=Paths.get(a[0]),fixture=Paths.get(a[1]);Files.createDirectories(out);
  LocalRuntimeConfig mobi=new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",8192,4);
  LocalRuntimeConfig lfm=new LocalRuntimeConfig(ModelProfile.LFM3,"npu",8192,4);
  for(int step:new int[]{1,9,20})save(out,"mobi-notes-"+step,notes(fixture,mobi,step),mobi);
  save(out,"lfm-notes",notes(fixture,lfm,1),lfm);
  for(String name:new String[]{"mobi-ordinary","lfm-ordinary","visual-ordinary"}){
   LocalRuntimeConfig c=name.startsWith("mobi")?mobi:name.startsWith("lfm")?lfm:new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4);
   Object f=call(NonNativePromptArtifactHostTest.class,"ordinary",new Class<?>[]{LocalRuntimeConfig.class},c);save(out,name,f,c);
  }
  System.out.println("{\"passed\":true,\"modes\":7,\"phone_operations\":0,\"model_inference\":false,\"historical_failure_reclassified\":false}");
 }
}
