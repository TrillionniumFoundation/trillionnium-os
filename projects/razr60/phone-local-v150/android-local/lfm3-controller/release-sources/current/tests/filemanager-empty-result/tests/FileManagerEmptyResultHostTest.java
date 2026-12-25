package org.trillionnium.hepta.local;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;
/** Authored synthetic layout only; no device capture. Accepted returns are HOST synthetic. */
public final class FileManagerEmptyResultHostTest {
 static final String PKG="com.zui.filemanager";
 static int checks;static JSONArray cases=new JSONArray(),parity=new JSONArray();
 static JSONObject saved;static JSONArray actual;static ExplicitReadTaskIntent intent;
 static String before,current,literal;static Path out;
 interface Work{void run()throws Exception;}
 static void check(boolean ok,String name){checks++;if(!ok)throw new AssertionError(name);}
 static void test(String name,Work w)throws Exception{int b=checks;w.run();cases.put(new JSONObject().put("name",name).put("checks",checks-b).put("passed",true));}
 static JSONArray copy(){return new JSONArray(actual.toString());}
 static JSONObject node(JSONArray a,String id){for(int i=0;i<a.length();i++){JSONObject n=a.getJSONObject(i);if(id.equals(n.getString("id")))return n;}throw new AssertionError(id);}
 static JSONArray change(String id,String key,Object value){JSONArray a=copy();node(a,id).put(key,value);return a;}
 static void result(String name,JSONArray a,String pkg,int window,boolean effect,boolean typed,String oldHash,boolean oldApi,boolean expected)throws Exception{
  test(name,()->{
   JSONObject r=oldApi?ExplicitReadTaskResult.verify(intent,a,effect,typed,oldHash,current):
    ExplicitReadTaskResult.verify(intent,a,effect,typed,oldHash,current,pkg,window);
   check(r.getBoolean("verified")==expected,name);check(!r.getBoolean("ownership_verified_by_this_consumer"),"no ownership authority");
   if(expected){check(r.getString("reason").equals("post_query_filemanager_zero_count_and_empty_view"),"narrow reason");
    check(r.getJSONArray("positive_node_ids").toString().equals("[\"n9\",\"n42\",\"n44\"]"),"independent exact witnesses");}
   else check(r.getJSONArray("positive_node_ids").length()==0,"no partial positive");
   parity.put(new JSONObject().put("name",name).put("intent",new JSONObject().put("kind",intent.kind).put("literal",intent.literal).put("intent_sha256",intent.sha256))
    .put("nodes",a).put("effect",effect).put("query",typed).put("before",oldHash).put("current",current)
    .put("target_package",pkg==null?JSONObject.NULL:pkg).put("target_window",window).put("original_api",oldApi).put("result",r));
  });
 }
 static JSONObject frame(String owner,int ordinal,long at,JSONArray nodes,String pkg)throws Exception{
  JSONArray a=new JSONArray(nodes.toString());for(int i=0;i<a.length();i++)a.getJSONObject(i).put("window",100);
  JSONObject f=GeneralReadResultHostTest.frame(owner,ordinal,at,a);f.put("package",pkg);f.getJSONArray("window_set").getJSONObject(0).put("package",pkg);
  GeneralAppWindowSet ws=GeneralAppWindowSet.checked(f.getJSONArray("window_set"),42,pkg);
  f.put("window_set",ws.rows).put("window_set_sha256",ws.sha256).put("graph_sha256",GeneralReadResultHostTest.sha(ws.canonical+"\n"+a.toString()));
  f.put("editable_nodes",new JSONArray().put("n9"));return f;
 }
 static GeneralAppReadTaskResult.Progress progress(String pkg,String acceptedText,boolean confirmation)throws Exception{
  String owner="搜索“"+literal+"”文件";
  GeneralAppReadTaskResult.Progress p=new GeneralAppReadTaskResult.Progress(GeneralReadResultHostTest.TASK,owner,GeneralReadResultHostTest.sha(owner));
  p.bind(pkg,GeneralReadResultHostTest.GEN,GeneralReadResultHostTest.AUTH,GeneralReadResultHostTest.TARGET,42,271000);
  JSONObject source=frame(owner,1,2000,change("n9","text",""),pkg),fresh=frame(owner,2,2020,change("n9","text",""),pkg);
  JSONObject claim=GeneralReadResultHostTest.receipt(owner,source,fresh,acceptedText,false);
  claim.put("node_id","n9").put("proposed_node_id","n9").put("node_path",node(actual,"n9").getString("path"));
  JSONObject returned=GeneralReadResultHostTest.returned(claim,fresh).put("requires_human_confirmation",confirmation);
  p.accepted(source,returned,acceptedText);return p;
 }
 static JSONObject nowFrame(long at)throws Exception{return frame("搜索“"+literal+"”文件",3,at,actual,PKG);}
 static void reject(Work w,String code)throws Exception{try{w.run();throw new AssertionError("accepted "+code);}
  catch(IllegalArgumentException e){check(e.getMessage().equals(code),e.getMessage());}}
 public static void main(String[] args)throws Exception{
  saved=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));actual=saved.getJSONArray("nodes");
  literal=saved.getJSONObject("literal_read_result").getJSONObject("intent").getString("literal");
  intent=ExplicitReadTaskIntent.parse("搜索“"+literal+"”文件");
  before=saved.getJSONObject("literal_read_result").getJSONObject("last_effect").getString("before_graph_sha256");
  current=saved.getString("graph_sha256");out=Paths.get(args[1]);Files.createDirectories(out);
  boolean baseline=args.length>2&&"baseline".equals(args[2]);
  if(baseline){
   test("synthetic_strict_default_provenance_refusal",()->{
    check(actual.length()==44,"complete authored fixture");check(!saved.getJSONObject("literal_read_result").getBoolean("verified"),"strict-default rejection fixture");
    JSONObject r=ExplicitReadTaskResult.verify(intent,actual,true,true,before,current);
    check(!r.getBoolean("verified"),"old literal result rejects");check(r.getString("reason").equals("search_result_provenance_unestablished"),"same exact cause");
    check(!progress(PKG,literal,false).inspect(nowFrame(2100),2111,false).getBoolean("verified"),"old complete caller also rejects");
   });
  }else{
   result("authored44_node_empty_layout",copy(),PKG,700,true,true,before,false,true);
   result("original_api_stays_strict",copy(),null,-1,true,true,before,true,false);
   result("wrong_selected_package",copy(),"org.example.localfiles",700,true,true,before,false,false);
   result("wrong_selected_window",copy(),PKG,701,true,true,before,false,false);
   result("no_accepted_literal_query",copy(),PKG,700,true,false,before,false,false);
   result("no_accepted_effect",copy(),PKG,700,false,true,before,false,false);
   result("unchanged_graph",copy(),PKG,700,true,true,current,false,false);
   result("count_missing",change("n42","resource","com.zui.filemanager:id/other"),PKG,700,true,true,before,false,false);
   result("empty_hint_missing",change("n44","resource","com.zui.filemanager:id/other"),PKG,700,true,true,before,false,false);
   result("nonzero_count",change("n42","text","搜索到相关的1个文件"),PKG,700,true,true,before,false,false);
   result("nonexact_zero_count",change("n42","text","搜索到相关的00个文件"),PKG,700,true,true,before,false,false);
   result("different_empty_message",change("n44","text","未找到"),PKG,700,true,true,before,false,false);
   result("wrong_current_query",change("n9","text","another-query"),PKG,700,true,true,before,false,false);
   result("wrong_query_resource",change("n9","resource","com.zui.filemanager:id/other"),PKG,700,true,true,before,false,false);
   result("wrong_query_parent",change("n2","resource","com.zui.filemanager:id/other"),PKG,700,true,true,before,false,false);
   result("foreign_count_resource",change("n42","resource","org.example.localfiles:id/tv_result_count"),PKG,700,true,true,before,false,false);
   result("foreign_empty_resource",change("n44","resource","org.example.localfiles:id/empty_view_text_hint"),PKG,700,true,true,before,false,false);
   result("count_not_in_result_grid",change("n42","parent","n19"),PKG,700,true,true,before,false,false);
   result("empty_not_in_result_grid",change("n44","parent","n1"),PKG,700,true,true,before,false,false);
   result("history_ancestor",change("n40","resource","com.zui.filemanager:id/search_history"),PKG,700,true,true,before,false,false);
   result("suggestion_ancestor",change("n41","text","搜索建议"),PKG,700,true,true,before,false,false);
   result("hidden_ancestor",change("n40","visible",false),PKG,700,true,true,before,false,false);
   result("hidden_empty",change("n44","visible",false),PKG,700,true,true,before,false,false);
   result("editable_empty",change("n44","editable",true),PKG,700,true,true,before,false,false);
   result("password_empty",change("n44","password",true),PKG,700,true,true,before,false,false);
   result("hint_is_not_query",change("n9","showing_hint_text",true),PKG,700,true,true,before,false,false);
   result("evidence_other_window",change("n42","window",701),PKG,700,true,true,before,false,false);
   result("query_in_different_root",change("n2","parent",""),PKG,700,true,true,before,false,false);
   JSONArray duplicate=copy();duplicate.put(new JSONObject(node(duplicate,"n42").toString()).put("id","n45"));
   result("ambiguous_duplicate_zero_count",duplicate,PKG,700,true,true,before,false,false);
   JSONArray conflict=copy();conflict.put(new JSONObject(node(conflict,"n44").toString()).put("id","n45").put("resource","com.zui.filemanager:id/file_name").put("text","visible-file.txt"));
   result("contradictory_visible_result",conflict,PKG,700,true,true,before,false,false);
   JSONArray nested=copy();nested.put(new JSONObject(node(nested,"n44").toString()).put("id","n45").put("parent","n30").put("resource","com.zui.filemanager:id/nested_file_list").put("class","android.widget.GridView").put("collection",true).put("text",""));
   nested.put(new JSONObject(node(nested,"n44").toString()).put("id","n46").put("parent","n45").put("resource","com.zui.filemanager:id/file_name").put("text","visible-nested-file.txt"));
   result("contradictory_nested_collection_result",nested,PKG,700,true,true,before,false,false);
   JSONArray described=copy();described.put(new JSONObject(node(described,"n44").toString()).put("id","n45").put("resource","com.zui.filemanager:id/file_name").put("text","").put("description","visible-file.txt"));
   result("contradictory_description_only_result",described,PKG,700,true,true,before,false,false);
   test("synthetic_progress_accepts_only_fresh_bound_layout",()->{
    JSONObject p=progress(PKG,literal,false).inspect(nowFrame(2100),2111,false);
    check(p.getBoolean("verified"),"current outer result");check(!p.getBoolean("grants_action_authority"),"no new input grant");
    check(GeneralAppObservation.completionSuccessEligible(p),"original completion predicate");
   });
   test("outer_stale_2500ms",()->check(!progress(PKG,literal,false).inspect(nowFrame(2100),4610,false).getBoolean("verified"),"existing 2500ms boundary"));
   test("outer_deadline",()->check(!progress(PKG,literal,false).inspect(nowFrame(2100),271000,false).getBoolean("verified"),"existing original deadline"));
   test("outer_cancelled",()->check(!progress(PKG,literal,false).inspect(nowFrame(2100),2111,true).getBoolean("verified"),"existing cancellation"));
   test("outer_before_accepted_effect",()->check(!progress(PKG,literal,false).inspect(nowFrame(2040),2111,false).getBoolean("verified"),"existing input order"));
   test("outer_wrong_accepted_literal",()->check(!progress(PKG,"another-query",false).inspect(nowFrame(2100),2111,false).getBoolean("verified"),"existing accepted literal"));
   test("outer_prior_confirmed_effect",()->check(!progress(PKG,literal,true).inspect(nowFrame(2100),2111,false).getBoolean("verified"),"existing confirmation domain"));
   test("outer_wrong_package",()->reject(()->progress(PKG,literal,false).inspect(nowFrame(2100).put("package","org.example.localfiles"),2111,false),"GENERAL_READ_OBSERVATION"));
   test("outer_graph_tamper",()->reject(()->progress(PKG,literal,false).inspect(nowFrame(2100).put("graph_sha256",GeneralReadResultHostTest.sha("other")),2111,false),"GENERAL_READ_COMPLETE_GRAPH"));
  }
  JSONObject origins=new JSONObject();for(Class<?> c:new Class<?>[]{ExplicitReadTaskResult.class,GeneralAppReadTaskResult.class,GeneralAppWindowSet.class,ExplicitReadTaskIntent.class})
   origins.put(c.getName(),c.getProtectionDomain().getCodeSource().getLocation().toString());
  JSONObject result=new JSONObject().put("schema","hepta.filemanager-empty-result.host-regression.v1").put("passed",true)
   .put("baseline",baseline).put("cases",cases).put("case_count",cases.length()).put("checks",checks)
   .put("production_class_origins",origins).put("synthetic_fixture_nodes",actual.length())
   .put("accepted_returns_host_synthetic",true).put("phone_operations",0).put("new_device_business_claimed",false);
  Files.write(out.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  Files.write(out.resolve("PARITY.json"),(parity.toString()+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(result.toString());
 }
}
