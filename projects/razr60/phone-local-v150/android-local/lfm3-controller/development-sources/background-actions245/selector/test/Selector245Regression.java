package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.GeneralAppContract;
/** HOST-only immutable Offer/Entry fixtures; no live Gate/resolve or model. */
public final class Selector245Regression {
 static int cases,assertions;static List<String> names=new ArrayList<>();
 static Object unsafe;static Method allocate;
 static {try{Class<?> c=Class.forName("sun.misc.Unsafe");Field f=c.getDeclaredField("theUnsafe");
  f.setAccessible(true);unsafe=f.get(null);allocate=c.getMethod("allocateInstance",Class.class);
 }catch(Exception e){throw new ExceptionInInitializerError(e);}}
 interface Work{void run()throws Exception;}
 static void check(boolean b,String m){assertions++;if(!b)throw new AssertionError(m);}
 static void test(String n,Work w)throws Exception{cases++;names.add(n);try{w.run();}catch(Throwable t){throw new AssertionError(n,t);}}
 static void refuse(Work w)throws Exception{boolean r=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException x){r=true;}check(r,"refusal");}
 static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
 static Object blank(Class<?> c)throws Exception{return allocate.invoke(unsafe,c);}
 static String sha(String s){return GeneralAppContract.sha(s.getBytes(StandardCharsets.UTF_8));}
 static String array(String raw){int start=raw.indexOf("\"candidates\":");start=raw.indexOf('[',start);
  int depth=0;boolean quote=false,escape=false;
  for(int i=start;i<raw.length();i++){char c=raw.charAt(i);
   if(quote){if(escape)escape=false;else if(c=='\\')escape=true;else if(c=='"')quote=false;continue;}
   if(c=='"'){quote=true;continue;}if(c=='[')depth++;else if(c==']'&&--depth==0)return raw.substring(start,i+1);
  }throw new IllegalArgumentException("array end");
 }
 static GeneralAppAutoSelection.Offer fixture(JSONObject a,String owner,String catalogue)throws Exception{
  GeneralAppAutoSelection.Offer o=(GeneralAppAutoSelection.Offer)blank(GeneralAppAutoSelection.Offer.class);
  String[] fields={"id","task","runtimeGeneration","configurationSha256"};
  String[] keys={"selection_id","task_id","runtime_generation","runtime_config_sha256"};
  for(int i=0;i<fields.length;i++)set(o,fields[i],a.getString(keys[i]));
  set(o,"owner",owner);set(o,"ownerSha256",sha(owner));set(o,"catalogue",catalogue);set(o,"catalogueSha256",sha(catalogue));
  List<GeneralAppAutoSelection.Entry> entries=new ArrayList<>();JSONArray rows=new JSONArray(catalogue);
  for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);
   GeneralAppAutoSelection.Entry e=(GeneralAppAutoSelection.Entry)blank(GeneralAppAutoSelection.Entry.class);
   String[] ef={"id","label","packageName","component","identity"};
   String[] ek={"candidate_id","label","package","component","catalogue_identity_sha256"};
   for(int k=0;k<ef.length;k++)set(e,ef[k],row.getString(ek[k]));
   set(e,"uid",row.getInt("uid"));set(e,"version",row.getLong("version_code"));entries.add(e);
  }
  set(o,"entries",Collections.unmodifiableList(entries));
  set(o,"promptCatalogue",new GeneralAppAutoSelection.PromptCatalogue(owner,catalogue));
  set(o,"grammarClaimed",true);return o;
 }
 static String reply(GeneralAppAutoSelection.Offer o,String status,String id){
  return "{\"selection_id\":\""+o.id+"\",\"status\":\""+status+"\",\"candidate_id\":"+
    (id==null?"null":"\""+id+"\"")+",\"reason\":\"按明确应用名选择\"}";
 }
 static List<String> ids(String owner,String catalogue)throws Exception{return new GeneralAppAutoSelection.PromptCatalogue(owner,catalogue).candidateIds;}
 static void origin(Class<?> c,String expected)throws Exception{
  check(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toString().equals(expected),"origin "+c.getName());
 }
 public static void main(String[] args)throws Exception{
  Path out=Paths.get(args[1]);Files.createDirectories(out);
  String raw=new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8);
  JSONObject a=new JSONObject(raw);String catalogue=array(raw),owner=a.getString("owner"),catalogueSha=a.getString("catalogue_sha256");
  test("saved_actual52_named_calculator_projection",()->{
   check(new JSONArray(catalogue).length()==52&&sha(catalogue).equals(catalogueSha),"actual full catalogue bytes");
   GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);JSONObject p=new JSONObject(o.prompt());
   check(o.entries.size()==52&&o.promptCatalogue.totalCount==52,"full evidence retained");
   check(o.promptCatalogue.candidateIds.equals(Collections.singletonList("a047")),"actual explicit candidate");
   check(p.getString("schema").equals("hepta.general-app-selection-prompt.v2"),"v2 prompt");
   check(p.getString("original_user_instruction").equals(owner)&&p.getString("owner_sha256").equals(a.getString("owner_sha256")),"owner unchanged");
   check(p.getString("catalogue_sha256").equals(catalogueSha),"full identity hash");
   check(p.getString("candidate_scope").equals("explicit_app_prefix")&&p.getInt("catalogue_candidate_count")==52,"scope declared");
   JSONObject r=p.getJSONArray("candidates").getJSONObject(0);
   check(r.length()==3&&r.getString("package").equals("com.motorola.cn.calculator")&&r.getString("label").equals("计算器"),"three exact semantic fields");
   check(o.evidence().getJSONArray("candidates").length()==52&&o.evidence().getString("catalogue_sha256").equals(catalogueSha),"original evidence remains complete");
   check(o.prompt().getBytes(StandardCharsets.UTF_8).length<2500,"prompt bytes reduced");
   Files.write(out.resolve("actual52-prompt.json"),o.prompt().getBytes(StandardCharsets.UTF_8));
   Files.write(out.resolve("system.txt"),GeneralAppAutoSelection.SYSTEM.getBytes(StandardCharsets.UTF_8));
  });
  test("no_explicit_prefix_keeps_all52",()->{
   GeneralAppAutoSelection.Offer o=fixture(a,"计算137乘29并读取屏幕",catalogue);
   check(o.promptCatalogue.scope.equals("complete_catalogue")&&o.promptCatalogue.candidateIds.size()==52,"full semantic catalogue");
   JSONArray r=new JSONArray(o.promptCatalogue.json);
   for(int i=0;i<52;i++)check(r.getJSONObject(i).getString("candidate_id").equals(String.format("a%03d",i))&&r.getJSONObject(i).length()==3,"stable ID/order");
   check(o.prompt().getBytes(StandardCharsets.UTF_8).length<7000,"compact whole catalogue");
   Files.write(out.resolve("full52-prompt.json"),o.prompt().getBytes(StandardCharsets.UTF_8));
  });
  test("actual_saved_Notally_owner_with_space",()->{
   String noteRaw=new String(Files.readAllBytes(Paths.get(args[4])),StandardCharsets.UTF_8);
   JSONObject note=new JSONObject(noteRaw);
   String no=note.getString("owner");
   check(no.startsWith("在 NotallyX 应用"),"actual spaced owner");
   GeneralAppAutoSelection.Offer o=fixture(note,no,array(noteRaw));
   check(o.promptCatalogue.candidateIds.equals(Collections.singletonList("a008")),"actual Notally prefix retrieved");
   check(o.consume(reply(o,"selected","a008")).id.equals("a008"),"same actual model ID remains required");
   Files.write(out.resolve("notally-prompt.json"),o.prompt().getBytes(StandardCharsets.UTF_8));
  });
  test("prefix_space_is_horizontal_and_bounded",()->{
   check(ids("在        NotallyX应用中记录",catalogue).equals(Collections.singletonList("a008")),"eight spaces admitted");
   check(ids("在         NotallyX应用中记录",catalogue).size()==52,"nine spaces not a recognized prefix");
   check(ids("在\nNotallyX应用中记录",catalogue).size()==52,"no body-line scan");
   check(ids("在\u00a0NotallyX应用中记录",catalogue).size()==52,"no unbounded Unicode whitespace");
  });
  test("explicit_package",()->check(ids("在com.philkes.notallyx应用中新建笔记",catalogue).equals(Collections.singletonList("a008")),"package prefix"));
  test("note_body_does_not_choose_app",()->{
   check(ids("在NotallyX应用中新建笔记，正文为“打开计算器应用”。",catalogue).equals(Collections.singletonList("a008")),"leading name only");
   check(ids("写备忘录，正文为“打开计算器应用”。",catalogue).size()==52,"no body scan");
  });
  test("literal_prefix_boundary",()->{
   check(ids("在计算器增强版中计算",catalogue).size()==52,"no fuzzy prefix");
   check(ids("在百度地图应用中查位置",catalogue).equals(Collections.singletonList("a041")),"longer name");
   check(!GeneralAppAutoSelection.namesAtStart("在Memo1中记录","Memo[1]")&&GeneralAppAutoSelection.namesAtStart("在Memo[1]中记录","Memo[1]"),"literal regex quoting");
  });
  test("same_label_two_packages_not_first_match",()->{
   JSONArray rows=new JSONArray(catalogue);rows.getJSONObject(40).put("label","计算器");
   GeneralAppAutoSelection.Offer o=fixture(a,owner,rows.toString());
   check(o.promptCatalogue.candidateIds.equals(Arrays.asList("a040","a047")),"all equally named candidates");
   refuse(()->o.consume(reply(o,"selected","a047")));
  });
  test("same_package_two_components_remain_distinct",()->{
   JSONArray rows=new JSONArray(catalogue);JSONObject r=new JSONObject(rows.getJSONObject(47).toString());
   r.put("candidate_id","a052").put("component","com.motorola.cn.calculator/SyntheticOtherActivity");rows.put(r);
   GeneralAppAutoSelection.Offer o=fixture(a,owner,rows.toString());
   check(o.promptCatalogue.candidateIds.equals(Arrays.asList("a047","a052")),"all package instances");
   check(o.consume(reply(o,"selected","a052")).id.equals("a052"),"model ID not replaced by first");
  });
  test("immutable_candidate_ids",()->{
   List<String> ids=ids(owner,catalogue);boolean r=false;
   try{ids.add("a008");}catch(UnsupportedOperationException expected){r=true;}
   check(r&&ids.size()==1,"immutable list");
  });
  test("one_choice_one_consumption",()->{
   GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);
   check(o.consume(reply(o,"selected","a047"))==o.entries.get(47),"original Entry identity");
   refuse(()->o.consume(reply(o,"selected","a047")));
  });
  for(String id:new String[]{"a008","a999"})test("unshown_id_"+id,()->{
   GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);refuse(()->o.consume(reply(o,"selected",id)));
  });
  test("selected_null",()->{GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);refuse(()->o.consume(reply(o,"selected",null)));});
  for(String status:new String[]{"ambiguous","unavailable"}){
   test(status+"_with_candidate",()->{GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);refuse(()->o.consume(reply(o,status,"a047")));});
   test(status+"_not_choice_or_retry",()->{GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);refuse(()->o.consume(reply(o,status,null)));refuse(()->o.consume(reply(o,"selected","a047")));});
  }
  test("foreign_selection_id",()->{
   GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);
   refuse(()->o.consume(reply(o,"selected","a047").replace(o.id,"00000000000000000000000000000000")));
  });
  test("duplicate_unknown_wrapped_extra_json",()->{
   for(int k=0;k<4;k++){GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);String r=reply(o,"selected","a047");
    if(k==0)r=r.replace("\"status\":\"selected\"","\"status\":\"selected\",\"status\":\"selected\"");
    if(k==1)r=r.replace("\"selected\"","\"complete\"");if(k==2)r="["+r+"]";if(k==3)r=r+r;
    final String bad=r;refuse(()->o.consume(bad));
   }
  });
  test("unclaimed_grammar",()->{GeneralAppAutoSelection.Offer o=fixture(a,owner,catalogue);set(o,"grammarClaimed",false);refuse(()->o.consume(reply(o,"selected","a047")));});
  test("production_class_origins",()->{
   origin(GeneralAppAutoSelection.class,args[2]);origin(GeneralAppAutoSelection.Offer.class,args[2]);
   origin(GeneralAppAutoSelection.PromptCatalogue.class,args[2]);origin(DecisionGrammar.class,args[2]);origin(GeneralAppContract.class,args[3]);
  });
  JSONObject result=new JSONObject().put("schema","hepta245.selector-projection-host-regression.v1").put("passed",true)
   .put("cases",cases).put("assertions",assertions).put("names",new JSONArray(names))
   .put("saved_offer_sha256",sha(raw)).put("saved_catalogue_sha256",catalogueSha)
   .put("phone_operations",0).put("model_executions",0).put("model_selection_quality_verified",false)
   .put("Offer_Entry_identity_fixtures_synthetic",true).put("live_authorization_or_resolve_tested",false);
  Files.write(out.resolve("JAVA-RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(result.toString());
 }
}
