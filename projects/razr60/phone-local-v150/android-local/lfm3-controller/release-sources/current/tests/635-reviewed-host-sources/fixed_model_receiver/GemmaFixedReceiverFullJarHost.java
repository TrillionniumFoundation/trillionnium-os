package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;
public final class GemmaFixedReceiverFullJarHost {
 static int checks;static final JSONArray cases=new JSONArray();
 static void need(boolean v,String s){checks++;if(!v)throw new AssertionError(s);}
 interface Work{void run()throws Exception;}
 static void reject(String label,Class<? extends Throwable> kind,Work w)throws Exception{
  try{w.run();throw new AssertionError("accepted "+label);}catch(Throwable e){
   Throwable t=e instanceof InvocationTargetException?e.getCause():e;need(kind.isInstance(t),label+" wrong "+t);
   cases.put(new JSONObject().put("case",label).put("rejected",true).put("exception",t.getClass().getName()));}}
 static Method method(String name,Class<?>... args)throws Exception{Method m=LocalModelReceiveProvider.class.getDeclaredMethod(name,args);m.setAccessible(true);return m;}
 static JSONObject row(String method,String route,LocalModelImportAsset a){return new JSONObject().put("method",method).put("route",route).put("id",a.id).put("filename",a.pin.filename).put("bytes",a.pin.bytes).put("sha256",a.pin.sha256).put("bundle",a.bundle);}
 public static void main(String[] argv)throws Exception{
  need(argv.length==3,"mode jar output");boolean candidate="candidate635".equals(argv[0]);need(candidate||"baseline632".equals(argv[0]),"closed mode");
  Path jar=Paths.get(argv[1]).toRealPath();JSONObject origins=new JSONObject();
  for(String n:new String[]{"LocalModelReceiveFile","LocalModelReceiveProvider","LocalModelReceiveProvider$ReceiveInput","LocalModelStagedSource","LocalModelStagedSource$CheckedInput","LocalModelStagedSource$ForeignDirectory","LocalModelStagedSource$ReceiveDirectory","LocalModelStagedSource$ReceiveDirectoryFailure","LocalModelImportAsset","LocalModelImportFile","ModelProfile","VlmResultContract"}){
   Class<?> c=Class.forName("org.trillionnium.hepta.local."+n,false,GemmaFixedReceiverFullJarHost.class.getClassLoader());
   Path origin=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
   need(origin.equals(jar),"whole production JAR "+n);origins.put(n,origin.toString());}
  Method begin=method("beginAsset",String.class),fixed=method("fixedAsset",String.class),route=method("route",LocalModelImportAsset.class);
  String[][] old={{"begin_lfm3_v1","lfm3",ModelProfile.LFM3.id+"/model"},{"begin_lfm25_v1","lfm25",ModelProfile.LFM25_8B_A1B.id+"/model"},{"begin_sico2b_model_v1","sico2b-model",ModelProfile.SICO_GUI_2B.id+"/model"},{"begin_sico2b_projector_v1","sico2b-projector",ModelProfile.SICO_GUI_2B.id+"/projector"},{"begin_guiowl2b_model_v1","guiowl2b-model",ModelProfile.GUI_OWL_2B_Q8.id+"/model"},{"begin_guiowl2b_q8_projector_v1","guiowl2b-q8-projector",ModelProfile.GUI_OWL_2B_Q8.id+"/projector"},{"begin_lfm3vl_model_v1","lfm3vl-model",ModelProfile.LFM3_VL_2B.id+"/model"},{"begin_lfm3vl_projector_v1","lfm3vl-projector",ModelProfile.LFM3_VL_2B.id+"/projector"},{"begin_sico4b_model_v1","sico4b-model",ModelProfile.SICO_GUI_4B.id+"/model"},{"begin_sico4b_projector_v1","sico4b-projector",ModelProfile.SICO_GUI_4B.id+"/projector"}};
  List<LocalModelImportAsset> assets=LocalModelStagedSource.assets();need(assets.size()==(candidate?11:10),"closed count");Set<String> ids=new HashSet<String>();JSONArray oldRows=new JSONArray();
  for(int i=0;i<old.length;i++){String[] r=old[i];LocalModelImportAsset a=LocalModelReceiveFile.fixedAsset(r[2]);
   need(assets.get(i)==a,"old order "+r[2]);need(LocalModelStagedSource.named(r[2])==a,"staged identity");need(LocalModelImportAsset.named(r[2])==a,"ordinary import identity");
   need(begin.invoke(null,r[0])==a,"begin "+r[0]);need(fixed.invoke(null,r[1])==a,"route "+r[1]);need(r[1].equals(route.invoke(null,a)),"inverse");
   need(!a.bundle&&a.pin!=null&&a.pin.bytes>0,"single fixed file");need(ids.add(a.id),"unique id");LocalModelReceiveFile.pins(a);oldRows.put(row(r[0],r[1],a));}
  LocalModelReceiveFile.pins();cases.put(new JSONObject().put("case","ten_original_routes_and_staged_order").put("passed",true));
  final String id="gemma4-e2b-litert021-gpu-text/model",meth="begin_gemma4_e2b_litert021_v1",rt="gemma4-e2b-litert021-model";JSONObject gemma=new JSONObject();
  if(candidate){LocalModelImportAsset a=LocalModelReceiveFile.fixedAsset(id);need(a==assets.get(10)&&a==LocalModelStagedSource.named(id)&&a==LocalModelImportAsset.named(id),"Gemma fixed singleton");
   need(begin.invoke(null,meth)==a&&fixed.invoke(null,rt)==a,"Gemma forward");need(rt.equals(route.invoke(null,a)),"Gemma inverse");
   need(!a.bundle&&a.pin.bytes==2481831936L&&a.pin.bytes>Integer.MAX_VALUE,"Gemma long bytes");
   need("3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415".equals(a.pin.sha256),"Gemma digest");
   need("gemma-4-E2B-it.litertlm".equals(a.pin.filename)&&id.equals(a.pin.id),"Gemma name/id");need(ids.add(id)&&ids.size()==11,"only append");
   LocalModelReceiveFile.pins(a);gemma=row(meth,rt,a);cases.put(new JSONObject().put("case","candidate_fixed_gemma_three_tables").put("passed",true));
  }else{need(begin.invoke(null,meth)==null,"baseline no method");reject("baseline_no_gemma_route",IllegalArgumentException.class,()->fixed.invoke(null,rt));reject("baseline_no_gemma_receiver",IllegalArgumentException.class,()->LocalModelReceiveFile.fixedAsset(id));reject("baseline_no_gemma_staged",IllegalArgumentException.class,()->LocalModelStagedSource.named(id));}
  for(final String bad:new String[]{null,"","begin_gemma4_e2b_litert021_v2"," "+meth,meth+" ",meth+"/../../model","begin_gemma4_e2b_v1"}){
   need(begin.invoke(null,new Object[]{bad})==null,"unknown method "+bad);cases.put(new JSONObject().put("case","unknown_begin:"+String.valueOf(bad)).put("returned_no_asset",true));}
  for(final String bad:new String[]{null,"","../model",rt+"/..","GEMMA4-E2B-LITERT021-MODEL","https://host/model","/data/user/0/model"})reject("invalid_route:"+String.valueOf(bad),IllegalArgumentException.class,()->fixed.invoke(null,new Object[]{bad}));
  for(final String bad:new String[]{null,"","../model",id+"/..","gemma4-e2b-litert021-gpu-text/projector","gemma4-e2b-qat-q4_0/model","qwen3.5-4b-q4_0/model"}){
   reject("invalid_receiver_id:"+String.valueOf(bad),IllegalArgumentException.class,()->LocalModelReceiveFile.fixedAsset(bad));
   reject("invalid_staged_id:"+String.valueOf(bad),IllegalArgumentException.class,()->LocalModelStagedSource.named(bad));}
  reject("null_asset",IllegalArgumentException.class,()->LocalModelReceiveFile.pins(null));
  reject("import_only_not_receiver",IllegalArgumentException.class,()->route.invoke(null,LocalModelImportAsset.named(ModelProfile.QWEN35_4B.id+"/model")));
  Constructor<LocalModelImportAsset> ctor=LocalModelImportAsset.class.getDeclaredConstructor(ModelProfile.class,boolean.class);ctor.setAccessible(true);
  final LocalModelImportAsset clone=ctor.newInstance(ModelProfile.LFM3,false);need(clone.id.equals(assets.get(0).id)&&clone!=assets.get(0),"authored equal-value foreign identity");
  reject("foreign_same_value_identity",IllegalArgumentException.class,()->LocalModelReceiveFile.pins(clone));reject("foreign_provider_identity",IllegalArgumentException.class,()->route.invoke(null,clone));
  reject("immutable_table_add",UnsupportedOperationException.class,()->assets.add(clone));reject("immutable_table_remove",UnsupportedOperationException.class,()->assets.remove(0));
  JSONObject result=new JSONObject().put("schema","hepta.gemma-fixed-receiver.fulljar-host.v1").put("mode",argv[0]).put("passed",true).put("checks",checks).put("cases",cases).put("original_ten",oldRows).put("gemma",gemma).put("production_code_sources",origins).put("production_overlay",false).put("android_provider_instantiated",false).put("binder_or_file_receive_executed",false).put("phone_operations",0).put("model_executions",0).put("boundary","Actual complete-JAR asset/method/route/identity contracts; no Binder, transfer, UI import or model execution.");
  Files.write(Paths.get(argv[2]),(result.toString(2)+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);System.out.println(result.toString());
 }
}
