package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Frame;

public final class NotesFinishTerminalHostTest {
 static int checks;static final List<String> cases=new ArrayList<String>();static final List<Map<String,Object>> grammars=new ArrayList<Map<String,Object>>();
 interface Case{void run()throws Exception;}
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static void test(String name,Case run)throws Exception{run.run();cases.add(name);}
 static void denied(Case run,String why)throws Exception{try{run.run();}catch(IllegalStateException|ActionDecision.InvalidActionException e){checks++;return;}throw new AssertionError("accepted "+why);}
 static final class Chain{
  final String owner;final TaskAuthorization auth;final TaskCompletionGate gate;final NotesTaskPhaseGuard guard;
  final Frame created,list,reopened;
  Chain(boolean named,boolean clickAccepted,boolean clickDispatched,boolean stale,boolean wrongTitle)throws Exception{
   owner=named?NotesPairHostTest.owner():NotesPairHostTest.unnamed();auth=TaskAuthorization.parse(owner);
   gate=new TaskCompletionGate(NotesPairHostTest.TASK,owner,auth);gate.bindInstalled(NotesPairHostTest.installed());guard=new NotesTaskPhaseGuard(gate.taskId,auth);
   created=NotesPairHostTest.create(gate,NotesPairHostTest.listing());
   list=NotesPairHostTest.listing(NotesPairHostTest.row(0,NotesPairHostTest.TITLE,NotesPairHostTest.BODY,"normal"));
   gate.action(2,NotesPairHostTest.id(902),NotesPairHostTest.action(created,"back",null,null),true,true,false,created,list,null);
   NotesCompletionEvidence.ListEvidence item=named?NotesCompletionEvidence.namedList(list,NotesPairHostTest.BODY,NotesPairHostTest.TITLE,NotesPairHostTest.installed()).list:NotesCompletionEvidence.list(list,NotesPairHostTest.BODY);
   reopened=NotesPairHostTest.editor(wrongTitle?NotesPairHostTest.OLD:NotesPairHostTest.TITLE);
   gate.action(3,NotesPairHostTest.id(903),NotesPairHostTest.action(list,"click",item.item.nodeId,item.item.label),clickAccepted,clickDispatched,stale,list,reopened,null);
  }
 }
 static void finished(Chain c)throws Exception{
  NotesFinishTerminalSupport.Bound b=NotesFinishTerminalSupport.bind(c.gate,c.auth,c.guard,c.reopened);
  check(c.gate.verified(c.reopened)&&"verify_reopened_editor".equals(b.projection.phase),"real completed chain needed");
  check(Collections.singleton("done").equals(b.projection.toolMask()),"only truthful done choices in completed phase");
  check(Collections.singleton("done").equals(new TreeSet<String>(b.grammar.actions)),"actual grammar action set matches terminal phase");
  check(b.grammar.successAllowed&&b.grammar.doneStatuses.equals(new TreeSet<String>(Arrays.asList("success","partial","failure"))),"all truthful terminal statuses retained");
  check(b.projection.evidence().get("next_goal").toString().contains("当前屏幕是同一条目重新打开后的笔记编辑器"),"current screen is explicit");
  check(Boolean.FALSE.equals(b.projection.evidence().get("automatic_dispatch"))&&Boolean.FALSE.equals(b.projection.evidence().get("grants_tool_authority")),"no automatic dispatch or new authority");
  for(String status:Arrays.asList("success","partial","failure")){
   String raw=NotesFinishTerminalSupport.json(c.reopened,"done",status);ActionDecision a=NotesFinishTerminalSupport.parse(raw);
   b.domain.requireCurrent(a);b.grammar.requireCompletionStatus(a);grammars.add(NotesFinishTerminalSupport.grammarCase("terminal_"+status,b.grammar,raw,true));checks++;
  }
  String wait=NotesFinishTerminalSupport.json(c.reopened,"wait",null);denied(()->b.domain.requireCurrent(NotesFinishTerminalSupport.parse(wait)),"wait after complete current verification");grammars.add(NotesFinishTerminalSupport.grammarCase("reject_completed_wait",b.grammar,wait,false));
  for(String tool:Arrays.asList("back","click","open","scroll","notes.create","type","submit","home","find_app")){
   String raw=NotesFinishTerminalSupport.json(c.reopened,tool,null);denied(()->b.domain.requireCurrent(NotesFinishTerminalSupport.parse(raw)),"completed phase "+tool);
   grammars.add(NotesFinishTerminalSupport.grammarCase("reject_"+tool,b.grammar,raw,false));
  }
  String foreign=NotesFinishTerminalSupport.json(c.reopened,"done","success").replace(c.reopened.observationId,NotesPairHostTest.id(9999));
  denied(()->b.domain.requireCurrent(NotesFinishTerminalSupport.parse(foreign)),"foreign observation");grammars.add(NotesFinishTerminalSupport.grammarCase("reject_foreign_observation",b.grammar,foreign,false));
  check(c.owner.equals(c.auth.immutableOwner()),"owner unchanged");
 }
 public static void main(String[] args)throws Exception{
  test("named_complete_phase_and_grammar",()->finished(new Chain(true,true,true,false,false)));
  test("unnamed_complete_phase_and_grammar",()->finished(new Chain(false,true,true,false,false)));
  for(String mode:Arrays.asList("not_accepted","not_dispatched","stale","wrong_title"))test("incomplete_"+mode,()->{
   Chain c=new Chain(true,!"not_accepted".equals(mode),!"not_dispatched".equals(mode),"stale".equals(mode),"wrong_title".equals(mode));
   NotesFinishTerminalSupport.Bound b=NotesFinishTerminalSupport.bind(c.gate,c.auth,c.guard,c.reopened);
   check(!c.gate.verified(c.reopened)&&!"verify_reopened_editor".equals(b.projection.phase),"missing click/current title cannot finish");
   check(!b.grammar.successAllowed,"success still blocked by unchanged completion predicate");
   check(!Collections.singleton("done").equals(b.projection.toolMask()),"incomplete evidence cannot force the terminal action domain");
   String raw=NotesFinishTerminalSupport.json(c.reopened,"done","success");denied(()->b.grammar.requireCompletionStatus(NotesFinishTerminalSupport.parse(raw)),"incomplete success");
   grammars.add(NotesFinishTerminalSupport.grammarCase("reject_incomplete_success_"+mode,b.grammar,raw,false));
  });
  test("body_missing_after_complete_chain",()->{
   Chain c=new Chain(true,true,true,false,false);List<NotesCompletionEvidence.Node> n=new ArrayList<NotesCompletionEvidence.Node>();
   for(NotesCompletionEvidence.Node a:c.reopened.nodes)if(!a.editable)n.add(a);
   Frame f=NotesPairHostTest.frame(n,9,NotesPairHostTest.GEN,false);c.gate.observed(f);
   NotesFinishTerminalSupport.Bound b=NotesFinishTerminalSupport.bind(c.gate,c.auth,c.guard,f);
   check(!c.gate.verified(f)&&!"verify_reopened_editor".equals(b.projection.phase)&&!b.grammar.successAllowed,"current body cannot be borrowed from past");
  });
  for(String mode:Arrays.asList("foreign_display","foreign_generation"))test(mode,()->{
   Chain c=new Chain(true,true,true,false,false);Frame f=NotesPairHostTest.frame(c.reopened.nodes,"foreign_display".equals(mode)?10:9,"foreign_generation".equals(mode)?"22222222-2222-3333-4444-555555555555":NotesPairHostTest.GEN,false);
   c.gate.observed(f);NotesFinishTerminalSupport.Bound b=NotesFinishTerminalSupport.bind(c.gate,c.auth,c.guard,f);
   check(!c.gate.verified(f)&&!"verify_reopened_editor".equals(b.projection.phase)&&!b.grammar.successAllowed,"foreign domain cannot inherit completion");
  });
  test("observation_alone_has_no_create_list_click_chain",()->{
   String owner=NotesPairHostTest.owner();TaskAuthorization auth=TaskAuthorization.parse(owner);TaskCompletionGate g=new TaskCompletionGate(NotesPairHostTest.TASK,owner,auth);g.bindInstalled(NotesPairHostTest.installed());
   Frame f=NotesPairHostTest.editor(NotesPairHostTest.TITLE);g.observed(f);
   NotesTaskPhaseGuard.Projection p=new NotesTaskPhaseGuard(g.taskId,auth).prepare(g,f);check(!g.verified(f)&&!"verify_reopened_editor".equals(p.phase),"current title/body are insufficient without this task chain");
  });
  test("prior_leave_and_reopen_actions_preserved",()->{
   String owner=NotesPairHostTest.owner();TaskAuthorization auth=TaskAuthorization.parse(owner);TaskCompletionGate g=new TaskCompletionGate(NotesPairHostTest.TASK,owner,auth);g.bindInstalled(NotesPairHostTest.installed());NotesTaskPhaseGuard guard=new NotesTaskPhaseGuard(g.taskId,auth);
   Frame e=NotesPairHostTest.create(g,NotesPairHostTest.listing());NotesFinishTerminalSupport.Bound leave=NotesFinishTerminalSupport.bind(g,auth,guard,e);
   check("leave_created_editor".equals(leave.projection.phase)&&leave.grammar.actions.contains("back")&&leave.grammar.actions.contains("wait"),"initial back and wait retained");
   String leaveWait=NotesFinishTerminalSupport.json(e,"wait",null);leave.domain.requireCurrent(NotesFinishTerminalSupport.parse(leaveWait));grammars.add(NotesFinishTerminalSupport.grammarCase("leave_wait_retained",leave.grammar,leaveWait,true));
   Frame l=NotesPairHostTest.listing(NotesPairHostTest.row(0,NotesPairHostTest.TITLE,NotesPairHostTest.BODY,"normal"));g.action(2,NotesPairHostTest.id(902),NotesPairHostTest.action(e,"back",null,null),true,true,false,e,l,null);
   NotesFinishTerminalSupport.Bound reopen=NotesFinishTerminalSupport.bind(g,auth,guard,l);check("reopen_saved_item".equals(reopen.projection.phase)&&reopen.grammar.actions.contains("click")&&reopen.grammar.actions.contains("wait"),"required reopen click and wait retained");
   String reopenWait=NotesFinishTerminalSupport.json(l,"wait",null);reopen.domain.requireCurrent(NotesFinishTerminalSupport.parse(reopenWait));grammars.add(NotesFinishTerminalSupport.grammarCase("reopen_wait_retained",reopen.grammar,reopenWait,true));
  });
  test("retired_domain_cannot_finish",()->{
   Chain c=new Chain(true,true,true,false,false);NotesFinishTerminalSupport.Bound b=NotesFinishTerminalSupport.bind(c.gate,c.auth,c.guard,c.reopened);c.guard.retire();
   denied(()->b.domain.requireCurrent(NotesFinishTerminalSupport.parse(NotesFinishTerminalSupport.json(c.reopened,"done","success"))),"retired phase");
  });
  test("replaced_domain_cannot_finish",()->{
   Chain c=new Chain(true,true,true,false,false);NotesFinishTerminalSupport.Bound b=NotesFinishTerminalSupport.bind(c.gate,c.auth,c.guard,c.reopened);
   Frame f=NotesPairHostTest.editor(NotesPairHostTest.TITLE);NotesFinishTerminalSupport.bind(c.gate,c.auth,c.guard,f);
   denied(()->b.domain.requireCurrent(NotesFinishTerminalSupport.parse(NotesFinishTerminalSupport.json(c.reopened,"done","success"))),"replaced phase");
  });
  test("other_task_cannot_bind_completion",()->{
   Chain c=new Chain(true,true,true,false,false);NotesTaskPhaseGuard other=new NotesTaskPhaseGuard(NotesPairHostTest.id(9998),c.auth);
   denied(()->other.prepare(c.gate,c.reopened),"foreign task completion");
  });
  Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("passed",true);report.put("cases",cases);report.put("case_count",cases.size());report.put("assertions",checks);
  report.put("phone_operations",0);report.put("model_executed",false);report.put("synthetic_observations",true);report.put("business_verified_on_phone",false);
  Files.write(Paths.get(args[0]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));Files.write(Paths.get(args[1]),new JSONArray(grammars).toString().getBytes(StandardCharsets.UTF_8));
  System.out.println(cases.size()+" completed-phase cases; "+checks+" assertions; "+grammars.size()+" actual grammar decisions");
 }
}
