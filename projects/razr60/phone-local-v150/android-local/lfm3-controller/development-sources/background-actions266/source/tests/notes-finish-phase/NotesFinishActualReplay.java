package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Frame;

/** Host replay of the already executed model steps 1..3 and actual step4 choice.
 * It does not execute that choice or replace it with a successful model report. */
public final class NotesFinishActualReplay {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  Path dir=Paths.get(args[0]),out=Paths.get(args[1]),grammarOut=Paths.get(args[2]);boolean candidate="candidate".equals(args[3]);
  JSONObject owner=NotesPairActualReplay.read(dir.resolve("owner.json")),identity=NotesPairActualReplay.read(dir.resolve("completion-installed-identity.json"));
  String instruction=owner.getString("instruction"),task=owner.getString("task_id");
  check(NotesPairActualReplay.hash(instruction).equals(owner.getString("instruction_utf8_sha256")),"exact immutable actual owner");
  TaskAuthorization auth=TaskAuthorization.parse(instruction);TaskCompletionGate gate=new TaskCompletionGate(task,instruction,auth);
  check(gate.contract.contractSha256.equals(owner.getJSONObject("completion_contract").getString("contract_sha256")),"same actual completion contract");
  check(NotesCompletionEvidence.NOTES.equals(identity.getString("package")),"archived installed Notes identity");
  Map<String,String> apks=new TreeMap<String,String>();JSONObject hashes=identity.getJSONObject("apk_hashes");for(String k:hashes.keySet())apks.put(k,hashes.getString(k));
  gate.bindInstalled(new NotesCompletionEvidence.Installed(identity.getString("package"),identity.getInt("uid"),apks));
  Frame last=null;List<Map<String,Object>> stages=new ArrayList<Map<String,Object>>();
  for(int i=1;i<=3;i++){
   String prefix=String.format(Locale.ROOT,"step-%02d-",i);JSONObject record=NotesPairActualReplay.read(dir.resolve(prefix+"action.json"));
   Frame before=NotesPairActualReplay.frame(NotesPairActualReplay.read(dir.resolve(prefix+"before.json")));
   Frame after=NotesPairActualReplay.frame(NotesPairActualReplay.read(dir.resolve(prefix+"after.json")));
   if(last!=null)check(last.observationId.equals(before.observationId),"actual successive observation continuity");
   ActionDecision decision=NotesFinishPhaseSupport.parse(NotesFinishPhaseSupport.json(record.getJSONObject("action")));
   check(record.getBoolean("model_issued")&&record.getBoolean("accepted")&&record.getBoolean("dispatched")&&!record.getBoolean("stale"),"original accepted model action");
   JSONObject fixed=record.optJSONObject("fixed_intent");
   gate.action(i,record.getString("model_run_id"),decision,true,true,false,before,after,fixed==null?null:fixed.toMap());
   check(gate.verified(after)==(i==3),"only complete original create/list/click/reopen chain verifies this observation");
   Map<String,Object> stage=new LinkedHashMap<String,Object>();stage.put("step",i);stage.put("action",decision.action);stage.put("completion_verified_at_observation",gate.verified(after));stages.add(stage);last=after;
  }
  Frame before4=NotesPairActualReplay.frame(NotesPairActualReplay.read(dir.resolve("step-04-before.json")));
  JSONObject record4=NotesPairActualReplay.read(dir.resolve("step-04-action.json")),budget4=NotesPairActualReplay.read(dir.resolve("step-04-budget-0.json"));
  check(last.observationId.equals(before4.observationId),"step4 is precisely the returned editor");
  check(record4.getBoolean("done_success_eligible")&&budget4.getBoolean("done_success_eligible"),"actual task already permitted successful done");
  check(gate.verified(before4),"current editor and same-task chain are complete before step4");
  NotesTaskPhaseGuard guard=new NotesTaskPhaseGuard(task,auth);NotesFinishPhaseSupport.Bound b=NotesFinishPhaseSupport.bind(gate,auth,guard,before4);
  check("verify_reopened_editor".equals(b.projection.phase),"exact complete phase");
  check(b.grammar.successAllowed&&b.grammar.doneStatuses.containsAll(Arrays.asList("success","partial","failure")),"unchanged truthful terminal choice set");
  ActionDecision back=NotesFinishPhaseSupport.parse(NotesFinishPhaseSupport.json(record4.getJSONObject("action")));check("back".equals(back.action),"original model chose unnecessary back");
  boolean allowed=true;String refusal=null;
  try{b.domain.requireCurrent(back);}catch(ActionDecision.InvalidActionException rejected){allowed=false;refusal=rejected.getMessage();}
  check(allowed==!candidate,"original accepts back; candidate removes its completed-phase capability");
  if(candidate){
   check(new TreeSet<String>(Arrays.asList("done","wait")).equals(b.projection.toolMask()),"candidate mask is terminal/read only");
   check(refusal!=null&&refusal.contains("tool absent from verified current-phase domain"),"refused specifically by phase capability");
   check(new TreeSet<String>(Arrays.asList("done","wait")).equals(new TreeSet<String>(b.grammar.actions)),"candidate production grammar narrowed");
  }else check(b.projection.toolMask()==null&&b.grammar.actions.contains("back"),"original mask is unbounded and actual grammar admits back");
  List<Map<String,Object>> grammarCases=new ArrayList<Map<String,Object>>();
  grammarCases.add(NotesFinishPhaseSupport.grammarCase("actual_step4_back",b.grammar,NotesFinishPhaseSupport.json(record4.getJSONObject("action")),!candidate));
  for(String status:Arrays.asList("success","partial","failure")){
   String raw=NotesFinishPhaseSupport.json(before4,"done",status);ActionDecision decision=NotesFinishPhaseSupport.parse(raw);b.domain.requireCurrent(decision);b.grammar.requireCompletionStatus(decision);
   grammarCases.add(NotesFinishPhaseSupport.grammarCase("model_may_report_"+status,b.grammar,raw,true));
  }
  String wait=NotesFinishPhaseSupport.json(before4,"wait",null);b.domain.requireCurrent(NotesFinishPhaseSupport.parse(wait));grammarCases.add(NotesFinishPhaseSupport.grammarCase("model_may_wait",b.grammar,wait,true));
  Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.notes-finish-actual-replay.v1");report.put("passed",true);report.put("candidate",candidate);report.put("assertions",checks);
  report.put("task_id",task);report.put("owner_sha256",owner.getString("instruction_utf8_sha256"));report.put("original_step4_action","back");report.put("step4_observation_id",before4.observationId);
  report.put("phase",b.projection.evidence());report.put("grammar_actions",b.grammar.actions);report.put("grammar_done_statuses",b.grammar.doneStatuses);report.put("back_allowed",allowed);report.put("back_refusal",refusal);
  report.put("replayed_original_stages",stages);report.put("completion_verified_at_replayed_step4_observation",gate.verified(before4));report.put("actual_final_task_success_claimed",false);
  report.put("phone_operations",0);report.put("model_executed",false);report.put("model_done_synthesized",false);report.put("business_verified_now",false);
  report.put("archived_collector_envelopes_reconstructed",true);report.put("live_android_readback_performed",false);
  Files.write(out,(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));Files.write(grammarOut,new JSONArray(grammarCases).toString().getBytes(StandardCharsets.UTF_8));
  System.out.println((candidate?"candidate":"original")+": phase "+b.projection.phase+", back allowed="+allowed+", actual done success eligibility retained; "+checks+" assertions");
 }
}
