package org.trillionnium.hepta.local;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;
import org.trillionnium.hepta.background.*;
/** Explicit HOST framework fixtures. Actual production workflow/receipt values.
 * No Android API is called; the fixture does not claim Binder, model, UI or Phone success. */
public final class MotoLiteralConsumerProducerExport {
 static boolean literal;
 static GeneralAppNotes.Progress notesProgress;
 static JSONObject input,data,files,state;static String base;static JSONArray obs;static String title,body,owner,raw;
 static JSONObject cp(JSONObject j){return new JSONObject(j.toString());}
 static void put(String path,JSONObject value){String s=value.toString();files.put(path,new JSONObject().put("value",value).put("original_utf8",s)
 .put("bytes",s.getBytes(StandardCharsets.UTF_8).length).put("sha256",MotoNotesWriteWorkflow.hash(s)));}
 static JSONObject view(int i){return obs.getJSONObject(i);}
 static WindowOwnership win(JSONObject o){return MotoNotesProtocolHost.window(271,270,MotoNotesProtocolHost.TOKEN,72,91,o.getLong("finished_elapsed_ms"),o.getLong("finished_elapsed_ms")+10000);}
 static void fix(JSONObject o)throws Exception{
  WindowOwnership a=MotoNotesProtocolHost.window(271,270,MotoNotesProtocolHost.TOKEN,72,91,o.getLong("started_elapsed_ms"),o.getLong("started_elapsed_ms")+10000);
  WindowOwnership b=win(o);o.put("window_before",new JSONObject(a.evidence())).put("window_after",new JSONObject(b.evidence()));
  o.put("window_set_sha256",MotoNotesWriteWorkflow.hash(o.getJSONArray("window_set").toString()));
  o.put("graph_sha256",MotoNotesWriteWorkflow.hash(o.getJSONArray("window_set").toString()+"\n"+o.getJSONArray("nodes").toString()));
  o.put("target_sha256",MotoNotesProtocolHost.target().sha256);
 }
 static GeneralAppNotes.View notesView(JSONObject o)throws Exception{
  GeneralAppWindowSet windows=GeneralAppWindowSet.checked(o.getJSONArray("window_set"),o.getInt("display_id"),MotoNotesProtocolHost.target().packageName);
  if(!windows.sha256.equals(o.getString("window_set_sha256")))throw new AssertionError("actual fixture window set");
  return GeneralAppNotes.inspect(MotoNotesProtocolHost.target(),notesProgress,o.getString("graph_sha256"),windows,o.getJSONArray("nodes"));
 }
 static boolean home(int stage){return stage==0||stage==(literal?3:2);}
 static String observedBody(int stage){return literal&&stage==1?body+new String(new char[40]).replace('\0','\n'):body;}
 static final class F extends MotoNotesWriteWorkflow.Frame{
  final JSONObject o;
  F(MotoNotesWriteWorkflow.Binding b,JSONObject o,int stage)throws Exception{
   super(b,o.getString("observation_id"),o.getString("graph_sha256"),o.getString("window_set_sha256"),91,271,270,MotoNotesProtocolHost.TOKEN,
    1010382,72,o.getLong("started_elapsed_ms"),o.getLong("finished_elapsed_ms"),home(stage),!home(stage),true,
    !home(stage)?MotoLiteralConsumerProducerExport.title:"",!home(stage)?observedBody(stage):"",home(stage)&&stage>0?1:0,home(stage)&&stage>0?"n4":null,
    home(stage)&&stage>0?MotoLiteralConsumerProducerExport.title:null,home(stage)&&stage>0?ObservedTargetLabels.project(MotoLiteralConsumerProducerExport.title):null,
    !home(stage)?"n4":null,!home(stage)?ObservedTargetLabels.project("笔记正文"):null);this.o=o;}
  public void close(){}
 }
 static class Ports implements MotoNotesWriteWorkflow.IO{
  final MotoNotesWriteWorkflow w;int captures,calls;long now=5000;
  Ports(MotoNotesWriteWorkflow w){this.w=w;}
  public long now(){return now;}
  public void requireCurrent(MotoNotesWriteWorkflow.Binding b){if(b!=w.binding)throw new AssertionError("foreign original binding");}
  public void pause(long ms){throw new AssertionError("positive original fixture does not poll");}
  public MotoNotesWriteWorkflow.Frame capture(MotoNotesWriteWorkflow.Binding b)throws Exception{
   requireCurrent(b);int[] at=literal?new int[]{1,3,5,7,9,10}:new int[]{1,3,5,7,8};JSONObject o=view(at[captures++]);now=o.getLong("finished_elapsed_ms");return new F(b,o,calls);
  }
  public void claim(MotoNotesWriteWorkflow.Step s)throws Exception{
   put(base+"moto-notes-child-"+s.id+".claim.json",new JSONObject().put("schema","hepta.general-moto-notes-child-claim.v1")
    .put("binding",w.binding.evidence()).put("tool_workflow",s.evidence()).put("source",s.source.evidence())
    .put("dispatch_attempted",false).put("input_authority_granted",false).put("automatic_retry",false));
  }
  public JSONObject dispatch(MotoNotesWriteWorkflow.Step s)throws Exception{
   s.enter(s.source,now);s.requireEntered(now);JSONObject src=((F)s.source).o,fresh=view(s.ordinal*2);WindowOwnership window=win(fresh);
   String attempt=String.format("%08x-1111-2222-3333-%012x",s.ordinal,s.ordinal);
   JSONObject e=new JSONObject().put("schema","hepta.general-app-action-attempt.v1").put("attempt_id",attempt)
    .put("task_id",w.binding.task).put("generation",w.binding.generation).put("model_run_id",w.binding.modelRun)
    .put("owner_sha256",w.binding.ownerSha).put("authorization_sha256",w.binding.authorizationSha)
    .put("target_sha256",w.binding.target.sha256).put("observation_id",src.getString("observation_id"))
    .put("fresh_observation_id",fresh.getString("observation_id")).put("graph_sha256",fresh.getString("graph_sha256"))
    .put("window_set_sha256",fresh.getString("window_set_sha256")).put("action",s.action)
    .put("node_id",s.node==null?JSONObject.NULL:s.node).put("node_path",s.node==null?JSONObject.NULL:"0/3")
    .put("display_id",72).put("window_id",91).put("task_id_android",271).put("window_ownership",new JSONObject(window.evidence()))
    .put("dispatch_attempted",false).put("accepted",JSONObject.NULL).put("physical_input",false)
    .put("action_sha256",MotoNotesWriteWorkflow.hash(s.evidence().toString())).put("requires_human_confirmation",false)
    .put("confirmation_nonce",JSONObject.NULL).put("actor_kind","tool_workflow").put("model_issued",false)
    .put("parent_model_run_id",w.binding.modelRun).put("tool_workflow",s.evidence()).put("model_receipt_sha256",w.binding.modelReceiptSha);
   if(s.ordinal==1)e.put("input_route","general_app_notes_create_v10").put("text_utf8_bytes",body.getBytes(StandardCharsets.UTF_8).length)
    .put("text_sha256",MotoNotesWriteWorkflow.hash(body)).put("title_sha256",MotoNotesWriteWorkflow.hash(title));
   if("back".equals(s.action))e.put("input_route","general_app_back_v6").put("text_utf8_bytes",0).put("text_sha256",JSONObject.NULL);
   if("type".equals(s.action)||"click".equals(s.action)){
    e.remove("window_set_sha256");
    e.put("source_graph_sha256",src.getString("graph_sha256")).put("source_window_set_sha256",src.getString("window_set_sha256"))
     .put("proposed_node_id",s.node).put("target_continuity","unchanged_complete_graph")
     .put("text_utf8_bytes",s.value==null?0:s.value.getBytes(StandardCharsets.UTF_8).length)
     .put("text_sha256",s.value==null?JSONObject.NULL:MotoNotesWriteWorkflow.hash(s.value));
   }
   put(base+"attempt-"+attempt+".claim.json",cp(e));
   long end=fresh.getLong("finished_elapsed_ms");long until=end+1000;
   e.put("final_input_read",new JSONObject().put("schema","hepta.general-app-final-input-read.v1").put("complete",true).put("freshness_ms",2500)
    .put("freshness_origin","actual_final_read_start").put("expected_graph_sha256",fresh.getString("graph_sha256"))
    .put("expected_window_set_sha256",fresh.getString("window_set_sha256")).put("proof_renewed",false)
    .put("input_or_model_replayed",false).put("graph_reads",1).put("original_window_ownership",new JSONObject(window.evidence()))
    .put("started_elapsed_ms",end+1).put("finished_elapsed_ms",end+2).put("read_deadline_elapsed_ms",until)
    .put("original_preparation_deadline_elapsed_ms",until).put("complete_graph_equality_required",true)
    .put("graph_sha256",fresh.getString("graph_sha256")).put("window_set_sha256",fresh.getString("window_set_sha256"))
    .put("target_continuity","unchanged_complete_graph").put("prepared_node_id",JSONObject.NULL));
   if(s.ordinal==1){
    JSONObject q=MotoNotesProtocolHost.request(title,body).put("owner_sha256",w.binding.ownerSha).put("attempt_id",attempt)
      .put("observation_id",fresh.getString("observation_id")).put("graph_sha256",fresh.getString("graph_sha256"))
      .put("window_set_sha256",fresh.getString("window_set_sha256")).put("window_ownership_wire",window.wire())
      .put("deadline_elapsed_ms",until).put("display_scope_sha256",input.getString("scope_sha256"));
    JSONObject fixed=MotoNotesProtocolHost.proof(q).put("owned_window_before_wire",window.wire());
    JSONObject checked=GeneralAppMotoNotesReceipt.validate(q,fixed,w.binding.target,window).put("actual_root_peer_uid",0);
    JSONObject reply=new JSONObject().put("ok",true).put("dispatched",true).put("state","ACTIVE").put("display_id",72)
      .put("expires_elapsed_ms",301000).put("profile_target_wire",w.binding.target.wire()).put("profile_current_identity_verified",true)
      .put("public_scope_admission_retired",false).put("public_scope_closing",false).put("public_own_group_readback_wire",input.getString("policy_readback_wire"))
      .put("fixed_intent",fixed);
    put(base+"moto-notes-rpc-"+attempt+".json",new JSONObject().put("schema","hepta.general-moto-notes-rpc.v1")
      .put("task_id",w.binding.task).put("generation",w.binding.generation).put("attempt_id",attempt)
      .put("request",q).put("response",reply).put("actual_root_peer_uid",0).put("error",JSONObject.NULL).put("replay_allowed",false));
    e.put("root_notes_receipt",checked);
   }
   e.put("accepted",true).put("dispatch_attempted",true).put("replay_allowed",false).put("finished_elapsed_ms",end+3);
   if("type".equals(s.action)){
    GeneralAppNotes.View before=notesView(fresh);GeneralAppNotes.Meaning meaning=before.meaning(s.node);
    if(meaning==null||!GeneralAppNotes.BODY.equals(meaning.role))throw new AssertionError("actual offered AX body meaning");
    notesProgress.accepted(before,meaning,s.action,s.value);
   }
   now=end+3;calls++;put(base+"attempt-"+attempt+".result.json",e);return e;
  }
  public void terminal(JSONObject result){put(base+"moto-notes-workflow-"+w.id+".json",result);}
 }
 public static void main(String[]args)throws Exception{
  if("--facts".equals(args[0])){
   JSONObject facts=new JSONObject().put("target_wire",MotoNotesProtocolHost.target().wire()).put("target_sha256",MotoNotesProtocolHost.target().sha256)
    .put("choice_wire",GeneralAppTarget.known(MotoNotesProtocolHost.target()).wire());
   Files.write(Paths.get(args[1]),facts.toString(2).getBytes(StandardCharsets.UTF_8));return;
  }
  input=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
  literal=input.getBoolean("literal_replacement");
  data=input.getJSONObject("data");files=data.getJSONObject("files");state=input.getJSONObject("state");obs=input.getJSONArray("observations");
  title=input.getString("title");body=input.getString("body");owner=state.getString("instruction");raw=input.getString("raw_model_output");
  base="files/general-app-v1/"+MotoNotesProtocolHost.TASK+"/";
  for(int i=0;i<obs.length();i++)fix(view(i));
  MotoNotesWriteWorkflow.Binding b=new MotoNotesWriteWorkflow.Binding(new Object(),MotoNotesProtocolHost.target(),MotoNotesProtocolHost.TASK,owner,
    MotoNotesProtocolHost.GEN,input.getString("authorization_sha256"),input.getString("runtime_generation"),
    input.getString("runtime_config_sha256"),MotoNotesProtocolHost.MODEL,input.getString("model_receipt_sha256"),
    view(0).getString("observation_id"),10481,72,271000);
  NotallyWriteWorkflow.Plan plan=NotallyWriteWorkflow.Plan.parse(raw);
  MotoNotesWriteWorkflow w=new MotoNotesWriteWorkflow(b,plan,5000);
  notesProgress=new GeneralAppNotes.Progress(GeneralAppTaskIntent.parse(owner));notesProgress.motoWorkflow=w;
  JSONObject planRecord=new JSONObject().put("schema","hepta.general-moto-notes-model-binding.v1").put("binding",b.evidence())
   .put("workflow_id",w.id).put("model_run_id",b.modelRun).put("external_model_used",false).put("raw_model_output",raw)
   .put("raw_model_output_sha256",MotoNotesWriteWorkflow.hash(raw)).put("model_receipt_sha256",b.modelReceiptSha).put("proposal",plan.evidence())
   .put("qwen_note_proposal",input.getJSONObject("qwen_note_proposal")).put("context_observation_used_as_model_input",false)
   .put("proposal_is_business_success",false).put("serialized_record_grants_authority",false).put("model_decisions",1)
   .put("child_actor_kind","tool_workflow").put("physical_input_count",0);
  put(base+"moto-notes-plan-"+w.id+".json",planRecord);
  JSONObject result=w.execute(new Ports(w));
  JSONObject last=view(literal?11:9);
  GeneralAppNotes.View finalView=notesView(last);
  JSONObject proof=finalView.result();
  if(!proof.getBoolean("verified")||proof.getBoolean("body_typed_by_ax")!=literal)
   throw new AssertionError("actual strict Notes producer proof");
  if(!"hepta.general-moto-notes-saved-reopened-ax.v3-strict-body".equals(proof.getString("schema")))
   throw new AssertionError("actual strict proof schema");
  last.put("goal_proof",proof).put("goal_verified",true);
  for(int i=0;i<obs.length();i++)put(base+"observation-"+view(i).getString("observation_id")+".json",view(i));
  JSONObject terminal=input.getJSONObject("terminal").put("action_attempts",literal?4:3).put("moto_notes_tool_workflow",result).put("result_proof",proof)
   .put("last_observation_id",last.getString("observation_id"))
   .put("last_observation_sha256",files.getJSONObject(base+"observation-"+last.getString("observation_id")+".json").getString("sha256"))
   .put("steps",new JSONArray().put(new JSONObject().put("actor_kind","tool_workflow").put("model_issued",false).put("workflow",result)));
  put(base+"RESULT.json",terminal);
  JSONObject out=new JSONObject().put("fixture_kind","HOST authored AX/framework/model wrappers; actual workflow, receipt, Notes.inspect and View.result; no Phone, Binder or model execution")
   .put("data",data).put("state",state).put("identity",input.getJSONObject("identity")).put("control",input.getJSONObject("control"))
   .put("code_sources",new JSONObject().put("workflow",MotoNotesWriteWorkflow.class.getProtectionDomain().getCodeSource().getLocation().toString())
     .put("receipt",GeneralAppMotoNotesReceipt.class.getProtectionDomain().getCodeSource().getLocation().toString())
     .put("protocol",BrokerProtocol.class.getProtectionDomain().getCodeSource().getLocation().toString())
     .put("plan",NotallyWriteWorkflow.class.getProtectionDomain().getCodeSource().getLocation().toString())
     .put("notes",GeneralAppNotes.class.getProtectionDomain().getCodeSource().getLocation().toString())
     .put("window_set",GeneralAppWindowSet.class.getProtectionDomain().getCodeSource().getLocation().toString()));
  Files.write(Paths.get(args[1]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(new JSONObject().put("passed",true).put("goal_verified",result.getBoolean("goal_verified")).put("steps",result.getJSONArray("steps").length()).put("phone_operations",0));
 }
}
