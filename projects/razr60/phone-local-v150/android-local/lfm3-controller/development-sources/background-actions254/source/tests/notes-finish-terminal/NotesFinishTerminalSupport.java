package org.trillionnium.hepta.local;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.FixedIntentTarget;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Frame;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Node;

/** Shared host-only use of the unchanged production phase, grammar and parser APIs. */
final class NotesFinishTerminalSupport {
 static final class Bound {
  final NotesTaskPhaseGuard.Projection projection;final NotesTaskPhaseGuard.Domain domain;final DecisionGrammar grammar;
  Bound(NotesTaskPhaseGuard.Projection p,NotesTaskPhaseGuard.Domain d,DecisionGrammar g){projection=p;domain=d;grammar=g;}
 }
 static Bound bind(TaskCompletionGate completion,TaskAuthorization auth,NotesTaskPhaseGuard guard,Frame f){
  NotesTaskPhaseGuard.Projection p=guard.prepare(completion,f);Set<String> clicks=new TreeSet<String>(),edits=new TreeSet<String>();
  Map<String,String> labels=new TreeMap<String,String>();
  for(Node n:f.nodes){labels.put(n.id,ObservedTargetLabels.project(n.label));if(n.clickable)clicks.add(n.id);if(n.editable)edits.add(n.id);}
  clicks=p.clicks(clicks);edits=p.edits(edits);
  Set<String> apps=p.openPackages(Collections.<String>emptySet());
  Map<String,ObservedScrollActions> scrolls=p.scrolls(Collections.<String,ObservedScrollActions>emptyMap());
  Map<String,ObservedImeEnter> submits=p.submits(Collections.<String,ObservedImeEnter>emptyMap());
  Map<String,FixedIntentTarget> fixed=p.fixedTargets(Collections.<String,FixedIntentTarget>emptyMap());
  ObservedTargetLabels targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,f.observationId,f.packageName,labels);
  ObservedAppLabels appLabels=ObservedAppLabels.create(ObservedAppLabels.SCHEMA,f.observationId,f.packageName,Collections.<String,String>emptyMap());
  DecisionGrammar grammar=DecisionGrammar.createFixedIntentAuthorized(f.observationId,f.packageName,apps,clicks,edits,scrolls,submits,targets,appLabels,auth.bind(completion.taskId).frame(),true,fixed,p.exactPayloads(fixed),p.toolMask(),completion.verified(f));
  NotesTaskPhaseGuard.Domain domain=p.bind(clicks,edits,submits.keySet(),fixed,apps,scrolls);guard.publish(domain);
  return new Bound(p,domain,grammar);
 }
 static String json(Frame f,String tool,String status){
  String out="{\"reason\":\"检查本次当前观察与完成证据\",\"action\":"+JSONObject.quote(tool)+",\"observation_id\":"+JSONObject.quote(f.observationId)+",";
  if("notes.create".equals(tool)||"open".equals(tool))out+="\"app_label\":\"Moto 笔记\",";
  out+="\"package\":"+JSONObject.quote(f.packageName);
  if(Arrays.asList("click","type","scroll","submit").contains(tool))out+=",\"node_label\":\"\",\"node_id\":\"n0\"";
  if("type".equals(tool)||"notes.create".equals(tool))out+=",\"text\":\"未授权的新文字\"";
  if("scroll".equals(tool))out+=",\"direction\":\"forward\"";
  if("find_app".equals(tool))out+=",\"query\":\"\",\"offset\":0";
  if("wait".equals(tool))out+=",\"duration_ms\":500";
  if("done".equals(tool))out+=",\"status\":"+JSONObject.quote(status)+",\"summary\":\"模型需根据当前证据如实结束\"";
  return out+"}";
 }
 static String json(JSONObject action){
  StringBuilder out=new StringBuilder("{");boolean first=true;
  for(String key:new String[]{"reason","action","observation_id","app_label","package","node_label","node_id","text","direction","duration_ms","query","offset","status","summary"})if(action.has(key)){
   if(!first)out.append(',');first=false;out.append(JSONObject.quote(key)).append(':');
   Object v=action.get(key);out.append(v instanceof Number?v.toString():JSONObject.quote((String)v));
  }
  return out.append('}').toString();
 }
 static ActionDecision parse(String raw)throws Exception{return ActionDecision.parse(raw,ActionDecision.FIXED_INTENT_ACTION_SCHEMA);}
 static Map<String,Object> grammarCase(String name,DecisionGrammar grammar,String raw,boolean accepted){
  Map<String,Object> o=new LinkedHashMap<String,Object>();o.put("name",name);o.put("grammar",grammar.text);o.put("json",raw);o.put("accepted",accepted);return o;
 }
}
