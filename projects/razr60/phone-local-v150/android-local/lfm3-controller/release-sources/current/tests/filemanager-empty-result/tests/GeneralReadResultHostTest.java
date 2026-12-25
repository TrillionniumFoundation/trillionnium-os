package org.trillionnium.hepta.local;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Synthetic AX/IPC returns only. Production result/intent/window classes are real. */
public final class GeneralReadResultHostTest {
 static final String TASK="11111111111111111111111111111111",GEN="22222222-2222-2222-2222-222222222222",PKG="org.example.localfiles";
 static final String AUTH=sha("host synthetic authorization"),TARGET=sha("host synthetic installation"),TOKEN="33333333-3333-3333-3333-333333333333";
 static int checks=0;static JSONArray cases=new JSONArray(),fixtures=new JSONArray();static Path out;
 static void check(boolean v,String c){checks++;if(!v)throw new AssertionError(c);}
 interface Work{void run()throws Exception;}
 static void test(String name,Work work)throws Exception{int before=checks;work.run();cases.put(new JSONObject().put("name",name).put("checks",checks-before).put("passed",true));}
 static void reject(Work work,String code)throws Exception{try{work.run();throw new AssertionError("accepted "+code);}catch(IllegalArgumentException e){check(e.getMessage().equals(code),e.getMessage());}}
 static String sha(String s){return GeneralAppContract.sha(s.getBytes(StandardCharsets.UTF_8));}
 static JSONObject clone(JSONObject x){return new JSONObject(x.toString());}
 static String id(int n){return String.format("%032x",n);}
 static JSONObject node(String id,String parent,String text,String resource,String clazz,boolean edit,boolean clickable,boolean heading,boolean collection)throws Exception{
  return new JSONObject().put("id",id).put("path","n1".equals(id)?"0":"n3".equals(parent)?"0/1/0":"0/"+(Integer.parseInt(id.substring(1))-2)).put("parent",parent).put("text",text)
   .put("description","").put("resource",resource).put("class",clazz).put("visible",true).put("enabled",true).put("editable",edit).put("clickable",clickable)
   .put("heading",heading).put("collection",collection).put("password",false).put("window",100).put("bounds",new JSONArray(new int[]{0,0,100,100}));
 }
 static JSONArray nodes(String literal,boolean browse,boolean before,String mode)throws Exception{
  JSONArray a=new JSONArray();a.put(node("n1","","","root","android.view.ViewGroup",false,false,false,false));
  a.put(node("n2","n1",before?(browse?"首页":""):literal,browse?"toolbar_title":"search_query",browse?"android.widget.TextView":"android.widget.EditText",!browse,false,browse,false));
  String r=before?"search_suggestions":mode.equals("history")?"search_result_history":mode.equals("suggestion")?"search_result_suggestions":"search_result_list";
  a.put(node("n3","n1","",browse?"directory_contents":r,"android.widget.RecyclerView",false,false,false,true));
  a.put(node("n4","n3",browse?(before?literal:"资料.txt"):mode.equals("empty")?"没有找到":before?"输入查询":literal+".txt","row_title","android.widget.TextView",false,before,false,false));
  return a;
 }
 static JSONObject window(String owner,long a,long b)throws Exception{
  JSONObject w=new JSONObject().put("schema",WindowOwnership.SCHEMA).put("source",WindowOwnership.SOURCE).put("generation",GEN).put("target_identity_sha256",TARGET)
   .put("proof_id",String.format("44444444-4444-4444-4444-%012d",a)).put("task_token_id",TOKEN).put("display_id",42).put("window_id",100).put("task_id",777).put("parent_task_id",666)
   .put("user_id",10).put("user_serial",10L).put("full_uid",1010001).put("observed_elapsed_ms",a).put("expires_elapsed_ms",b).put("serialized_token_is_authority",false).put("grants_action_authority",false);
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(bytes);
  for(String k:new String[]{"schema","generation","target_identity_sha256","proof_id","task_token_id"})d.writeUTF(w.getString(k));
  for(String k:new String[]{"display_id","window_id","task_id","parent_task_id","user_id"})d.writeInt(w.getInt(k));
  d.writeLong(10L);d.writeInt(1010001);d.writeLong(a);d.writeLong(b);d.flush();return w.put("proof_sha256",GeneralAppContract.sha(bytes.toByteArray()));
 }
 static JSONObject frame(String owner,int ordinal,long at,JSONArray nodes)throws Exception{
  JSONArray windows=new JSONArray().put(new JSONObject().put("id",100).put("display",42).put("task",777).put("type",1).put("layer",1).put("active",true).put("focused",true)
    .put("bounds","0 0 720 1280").put("title","").put("package",PKG).put("root_refreshed",true).put("root_window",100));
  GeneralAppWindowSet set=GeneralAppWindowSet.checked(windows,42,PKG);
  return new JSONObject().put("schema","hepta.general-app-observation.v1").put("task_id",TASK).put("generation",GEN).put("owner_sha256",sha(owner)).put("authorization_sha256",AUTH)
    .put("target_sha256",TARGET).put("display_id",42).put("window_id",100).put("task_id_android",777).put("package",PKG).put("observation_id",id(ordinal))
    .put("complete",true).put("started_elapsed_ms",at).put("finished_elapsed_ms",at+10).put("window_set",set.rows).put("window_set_sha256",set.sha256).put("nodes",nodes)
    .put("graph_sha256",sha(set.canonical+"\n"+nodes.toString())).put("physical_input_count",0).put("observation_alone_grants_input",false)
    .put("window_before",window(owner,at+1,at+2000)).put("window_after",window(owner,at+8,at+2000))
    .put("editable_nodes",new JSONArray().put("n2")).put("click_nodes",new JSONArray().put("n4"));
 }
 static GeneralAppReadTaskResult.Progress progress(String owner){GeneralAppReadTaskResult.Progress p=new GeneralAppReadTaskResult.Progress(TASK,owner,sha(owner));p.bind(PKG,GEN,AUTH,TARGET,42,271000);return p;}
 static JSONObject receipt(String owner,JSONObject source,JSONObject fresh,String literal,boolean browse)throws Exception{
  return new JSONObject().put("schema","hepta.general-app-action-attempt.v1").put("task_id",TASK).put("generation",GEN).put("owner_sha256",sha(owner)).put("authorization_sha256",AUTH).put("target_sha256",TARGET)
   .put("attempt_id","55555555-5555-5555-5555-555555555555").put("model_run_id",id(999)).put("observation_id",source.getString("observation_id")).put("fresh_observation_id",fresh.getString("observation_id"))
   .put("source_graph_sha256",source.getString("graph_sha256")).put("source_window_set_sha256",source.getString("window_set_sha256")).put("graph_sha256",fresh.getString("graph_sha256"))
   .put("action",browse?"click":"type").put("node_id",browse?"n4":"n2").put("proposed_node_id",browse?"n4":"n2").put("node_path",browse?"0/1/0":"0/0")
   .put("target_continuity","unchanged_complete_graph").put("window_id",100).put("display_id",42).put("task_id_android",777).put("window_ownership",fresh.getJSONObject("window_after"))
   .put("dispatch_attempted",false).put("accepted",JSONObject.NULL).put("physical_input",false).put("requires_human_confirmation",false).put("confirmation_nonce",JSONObject.NULL)
   .put("action_sha256",sha("synthetic action")).put("text_utf8_bytes",browse?0:literal.getBytes(StandardCharsets.UTF_8).length).put("text_sha256",browse?JSONObject.NULL:sha(literal));
 }
 static JSONObject returned(JSONObject claim,JSONObject fresh)throws Exception{
  JSONObject audit=new JSONObject().put("schema","hepta.general-app-final-input-read.v1").put("complete",true).put("started_elapsed_ms",2031L).put("finished_elapsed_ms",2033L)
   .put("read_deadline_elapsed_ms",2500L).put("original_preparation_deadline_elapsed_ms",2500L).put("original_observation_finished_elapsed_ms",2030L).put("freshness_ms",2500).put("freshness_origin","actual_final_read_start")
   .put("expected_graph_sha256",fresh.getString("graph_sha256")).put("expected_window_set_sha256",fresh.getString("window_set_sha256")).put("complete_graph_equality_required",true)
   .put("target_continuity","unchanged_complete_graph").put("graph_sha256",fresh.getString("graph_sha256")).put("window_set_sha256",fresh.getString("window_set_sha256"))
   .put("original_window_ownership",fresh.getJSONObject("window_after")).put("proof_renewed",false).put("graph_reads",1).put("input_or_model_replayed",false);
  return clone(claim).put("dispatch_attempted",true).put("accepted",true).put("finished_elapsed_ms",2050L).put("final_input_read",audit);
 }
 static JSONObject rec(JSONObject v){String raw=v.toString();return new JSONObject().put("value",v).put("bytes",raw.getBytes(StandardCharsets.UTF_8).length).put("sha256",sha(raw)).put("original_utf8",raw);}
 static JSONObject fixture(String name,String owner,String literal,boolean browse,String mode)throws Exception{
  GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject source=frame(owner,1,2000,nodes(literal,browse,true,"")),fresh=frame(owner,2,2020,nodes(literal,browse,true,""));
  JSONObject claim=receipt(owner,source,fresh,literal,browse),effect=returned(claim,fresh);p.accepted(source,effect,browse?null:literal);
  JSONObject current=frame(owner,3,2100,nodes(literal,browse,false,mode));JSONObject proof=p.inspect(current,2111,false);
  current.put("goal_verified",proof.getBoolean("verified")).put("goal_proof",proof).put("literal_read_result",proof);
  check(proof.getBoolean("verified"),name);check(GeneralAppObservation.completionSuccessEligible(proof),"real completion gate");
  JSONObject ownerRecord=new JSONObject().put("schema","hepta.general-app-task.v1").put("task_id",TASK).put("generation",GEN).put("owner",owner).put("owner_sha256",sha(owner))
   .put("target_wire","synthetic-joined-wire").put("external_model_allowed",false).put("authorization",new JSONObject().put("instruction_sha256",sha(owner)).put("authorization_sha256",AUTH));
  JSONObject terminal=new JSONObject().put("schema","hepta.general-app-task-terminal.v1").put("task_id",TASK).put("generation",GEN).put("owner_sha256",sha(owner)).put("target_sha256",TARGET)
   .put("cleanup_known",true).put("goal_verified",true).put("error",JSONObject.NULL).put("physical_input_count",0).put("external_model_used",false).put("tool_workflow_complete",false)
   .put("notally_tool_workflow",JSONObject.NULL).put("calculator_tool_workflow",JSONObject.NULL).put("product_search_tool_workflow",JSONObject.NULL).put("calendar_date_tool",JSONObject.NULL)
   .put("max_model_rounds",20).put("action_attempts",1).put("last_observation_id",current.getString("observation_id")).put("last_observation_sha256",sha(current.toString())).put("result_proof",proof)
   .put("steps",new JSONArray().put(new JSONObject().put("step",1).put("observation_id",source.getString("observation_id")).put("model_run_id",id(999)).put("effect",effect)));
  String prefix="files/general-app-v1/"+TASK+"/";JSONObject files=new JSONObject().put(prefix+"task-owner.json",rec(ownerRecord)).put(prefix+"RESULT.json",rec(terminal))
   .put(prefix+"attempt-55555555-5555-5555-5555-555555555555.claim.json",rec(claim)).put(prefix+"attempt-55555555-5555-5555-5555-555555555555.result.json",rec(effect));
  for(JSONObject f:new JSONObject[]{source,fresh,current})files.put(prefix+"observation-"+f.getString("observation_id")+".json",rec(f));
  JSONObject state=new JSONObject().put("selection_mode","general").put("start_attempted",true).put("general_task_id",TASK).put("general_pre_start_task_ids",new JSONArray())
   .put("instruction",owner).put("instruction_sha256",sha(owner)).put("target_user",10).put("target_package",PKG);
  JSONObject identity=new JSONObject().put("task_id",TASK).put("generation",GEN).put("target_wire","synthetic-joined-wire").put("display_id",42)
   .put("target",new JSONObject().put("wire_bytes_sha256",TARGET).put("package",PKG).put("user",10).put("serial",10).put("uid",1010001))
   .put("raw_journal",new JSONObject().put("authorization_sha256",AUTH).put("created_elapsed_ms",1000L).put("expires_elapsed_ms",301000L));
  JSONObject bundle=new JSONObject().put("boundary","HOST synthetic AX/effects/lease/control; not a Phone success or cleanup proof")
   .put("data",new JSONObject().put("task_id",TASK).put("active_present",false).put("files",files)).put("state",state).put("identity",identity).put("owner",ownerRecord).put("terminal",terminal)
   .put("control",new JSONObject().put("runtime_verified",true).put("target_verified",true).put("cleanup_known",true).put("active",false));
  Path path=out.resolve(name+".synthetic.json");Files.write(path,bundle.toString().getBytes(StandardCharsets.UTF_8));fixtures.put(new JSONObject().put("path",path.toString()).put("bytes",Files.size(path)).put("sha256",sha(bundle.toString())));return bundle;
 }
 public static void main(String[] args)throws Exception{
  out=Paths.get(args[0]);Files.createDirectories(out);
  test("search_current_result",()->fixture("search","搜索“蓝色资料”","蓝色资料",false,""));
  test("search_explicit_empty",()->fixture("empty","查找“没有这个词”","没有这个词",false,"empty"));
  test("directory_current_heading",()->fixture("browse","浏览“下载”文件夹。","下载",true,""));
  test("unicode_literal",()->fixture("unicode","搜索“报告😀”","报告😀",false,""));
  String owner="搜索“蓝色资料”",literal="蓝色资料";
  for(String mode:new String[]{"history","suggestion"})test("reject_"+mode,()->{
   GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,true,"")),f=frame(owner,2,2020,nodes(literal,false,true,""));p.accepted(s,returned(receipt(owner,s,f,literal,false),f),literal);
   JSONObject proof=p.inspect(frame(owner,3,2100,nodes(literal,false,false,mode)),2111,false);check(!proof.getBoolean("verified"),mode);check(!GeneralAppObservation.completionSuccessEligible(proof),"no model success");
  });
  test("reject_wrong_query_current",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,true,"")),f=frame(owner,2,2020,nodes(literal,false,true,""));p.accepted(s,returned(receipt(owner,s,f,literal,false),f),literal);check(!p.inspect(frame(owner,3,2100,nodes("另一个词",false,false,"")),2111,false).getBoolean("verified"),"wrong query");});
  test("reject_stale_page_graph",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONArray ns=nodes(literal,false,false,"");JSONObject s=frame(owner,1,2000,ns),f=frame(owner,2,2020,ns);p.accepted(s,returned(receipt(owner,s,f,literal,false),f),literal);check(!p.inspect(frame(owner,3,2100,ns),2111,false).getBoolean("verified"),"same graph");});
  test("reject_old_observation",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,true,"")),f=frame(owner,2,2020,nodes(literal,false,true,""));p.accepted(s,returned(receipt(owner,s,f,literal,false),f),literal);check(!p.inspect(frame(owner,3,2040,nodes(literal,false,false,"")),2111,false).getBoolean("verified"),"before effect");});
  test("reject_wrong_accepted_text",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,true,"")),f=frame(owner,2,2020,nodes(literal,false,true,""));p.accepted(s,returned(receipt(owner,s,f,"错误",false),f),"错误");check(!p.inspect(frame(owner,3,2100,nodes(literal,false,false,"")),2111,false).getBoolean("verified"),"wrong accepted text");});
  test("reject_cross_task",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,true,""));s.put("task_id",id(888));reject(()->p.inspect(s,2011,false),"GENERAL_READ_SCOPE");});
  test("reject_cross_owner",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,true,""));s.put("owner_sha256",sha("other"));reject(()->p.inspect(s,2011,false),"GENERAL_READ_SCOPE");});
  test("reject_graph_substitution",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,true,""));s.put("graph_sha256",sha("other"));reject(()->p.inspect(s,2011,false),"GENERAL_READ_COMPLETE_GRAPH");});
  test("reject_unaccepted_or_duplicate",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,true,"")),f=frame(owner,2,2020,nodes(literal,false,true,"")),r=returned(receipt(owner,s,f,literal,false),f);reject(()->p.accepted(s,clone(r).put("accepted",false),literal),"GENERAL_READ_RETURN_BINDING");p.accepted(s,r,literal);reject(()->p.accepted(s,r,literal),"GENERAL_READ_RETURN_BINDING");});
  test("reject_no_input_and_expired",()->{GeneralAppReadTaskResult.Progress p=progress(owner);JSONObject s=frame(owner,1,2000,nodes(literal,false,false,""));check(!p.inspect(s,2011,false).getBoolean("verified"),"no input");check(!p.inspect(s,271000,false).getBoolean("verified"),"deadline");check(!p.inspect(s,2011,true).getBoolean("verified"),"cancelled");});
  test("unmatched_owner_no_authority",()->{for(String x:new String[]{"购买“资料”","浏览“资料”文件","搜索“蓝色”然后发送给好友","搜索“delete”"})check(!progress(x).matched(),x);});
  test("model_report_never_proof",()->{JSONObject proof=progress(owner).inspect(frame(owner,1,2000,nodes(literal,false,false,"")),2011,false);check(!GeneralAppObservation.completionSuccessEligible(proof),"success refused");check(GeneralAppReadTaskResult.continueUnverifiedSuccess("done","success",proof),"original loop continues");check(!GeneralAppReadTaskResult.continueUnverifiedSuccess("done","partial",proof),"partial ends");});
  JSONObject origins=new JSONObject();for(Class<?> c:new Class<?>[]{GeneralAppReadTaskResult.class,GeneralAppObservation.class,GeneralAppSession.class,ExplicitReadTaskIntent.class,ExplicitReadTaskResult.class,GeneralAppWindowSet.class})origins.put(c.getName(),c.getProtectionDomain().getCodeSource().getLocation().toString());
  JSONObject result=new JSONObject().put("schema","hepta.general-read.host-production-regression.v1").put("passed",true).put("cases",cases).put("case_count",cases.length()).put("checks",checks).put("production_class_origins",origins).put("fixtures",fixtures).put("phone_operations",0).put("device_success_claimed",false);
  Files.write(out.resolve("RESULT.json"),result.toString(2).getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
 }
}
