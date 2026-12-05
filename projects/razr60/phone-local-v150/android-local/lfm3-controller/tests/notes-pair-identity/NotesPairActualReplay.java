package org.trillionnium.hepta.local;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.FixedIntentTarget;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Frame;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Node;

/** Private archived observations, not live evidence or authority.
 * Reconstructs recorded source digests and verifies their original parent binding.
 * Does not rerun Android collection, native inference, a model action or cleanup. */
public final class NotesPairActualReplay {
 static int assertions;
 static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
 static String hash(String s){return FixedIntentTarget.payloadSha256(s);}
 static JSONObject read(Path p)throws Exception{return new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8));}
 static ObservedChildText.Result child(JSONObject row)throws Exception{
  if(!row.has("child_text_status"))return ObservedChildText.notApplicable();
  List<ObservedChildText.Source> sources=new ArrayList<ObservedChildText.Source>();JSONArray a=row.optJSONArray("child_text_sources");
  if(a!=null)for(int i=0;i<a.length();i++){
   JSONObject s=a.getJSONObject(i);
   ObservedChildText.Source source=new ObservedChildText.Source(s.getString("descendant_path"),s.getString("property"),"",s.getString("node_signature"),s.getString("view_id"));
   Field digest=ObservedChildText.Source.class.getDeclaredField("textSha256");digest.setAccessible(true);digest.set(source,s.getString("text_sha256"));sources.add(source);
  }
  Constructor<ObservedChildText.Result> ctor=ObservedChildText.Result.class.getDeclaredConstructor(String.class,String.class,boolean.class,int.class,List.class,List.class,String.class,boolean.class);
  ctor.setAccessible(true);
  ObservedChildText.Result result=ctor.newInstance(row.optString("child_text",""),row.getString("child_text_status"),row.optBoolean("child_text_truncated"),row.optInt("child_text_visited"),sources,Collections.<int[]>emptyList(),row.optString("child_text_root_signature",""),row.optBoolean("child_text_sources_complete"));
  if("derived".equals(result.status))check(result.bind(result.rootSignature).equals(row.getString("node_app_tree_sha256")),"exact archived source/parent binding");
  return result;
 }
 static Frame frame(JSONObject raw)throws Exception{
  List<Node> nodes=new ArrayList<Node>();JSONArray rows=raw.getJSONArray("nodes");
  for(int i=0;i<rows.length();i++){
   JSONObject n=rows.getJSONObject(i);ObservedChildText.Result child=child(n);
   String text=n.optString("text",""),description=n.optString("description",""),label=ObservedChildText.displayLabel(text,description,child);
   if(text.trim().isEmpty()&&description.trim().isEmpty()&&(child.truncated||!"derived".equals(child.status)))label="";
   JSONArray b=n.getJSONArray("bounds");int[] bounds={b.getInt(0),b.getInt(1),b.getInt(2),b.getInt(3)};JSONObject pos=n.optJSONObject("native_tree_position");
   nodes.add(new Node(n.getString("id"),n.getString("package"),text,label,n.optString("view_id",""),n.isNull("input_text_sha256")?null:n.optString("input_text_sha256",null),bounds,
    n.optBoolean("editable"),n.optBoolean("clickable"),n.optBoolean("scrollable"),n.optBoolean("enabled",true),n.optBoolean("password"),child,n.optString("node_app_tree_sha256",null),n.optString("class_name",null),pos==null?null:pos.getString("path")));
  }
  JSONObject w=raw.getJSONObject("window"),bg=raw.optJSONObject("background_session");
  return new Frame(raw.getString("observation_id"),raw.getString("package"),raw.getInt("window_id"),w.getInt("display_id"),bg==null?null:bg.getString("generation"),w.getInt("type"),"observed".equals(w.getString("metadata_status")),raw.getBoolean("nodes_truncated"),nodes);
 }
 static String actionJson(JSONObject action){
  StringBuilder out=new StringBuilder("{");boolean first=true;
  for(String key:new String[]{"action","observation_id","app_label","package","text","reason"})if(action.has(key)){
   if(!first)out.append(',');first=false;out.append(JSONObject.quote(key)).append(':').append(JSONObject.quote(action.getString(key)));
  }
  return out.append('}').toString();
 }
 public static void main(String[] args)throws Exception{
  Path dir=Paths.get(args[0]),out=Paths.get(args[1]);boolean candidate="candidate".equals(args[2]);
  JSONObject owner=read(dir.resolve("owner.json")),action=read(dir.resolve("step-01-action.json"));
  JSONObject beforeJson=read(dir.resolve("step-01-before.json")),afterJson=read(dir.resolve("step-01-after.json"));
  String instruction=owner.getString("instruction"),task=owner.getString("task_id");
  check(hash(instruction).equals(owner.getString("instruction_utf8_sha256")),"original immutable OWNER digest");
  TaskAuthorization authorization=TaskAuthorization.parse(instruction);TaskCompletionGate gate=new TaskCompletionGate(task,instruction,authorization);
  check(gate.contract.contractSha256.equals(owner.getJSONObject("completion_contract").getString("contract_sha256")),"same actual completion contract");
  JSONObject fixed=action.getJSONObject("fixed_intent");int uid=fixed.getJSONObject("target").getInt("target_uid");
  NotesCompletionEvidence.Installed installed=new NotesCompletionEvidence.Installed(NotesCompletionEvidence.NOTES,uid,Collections.singletonMap("base",NotesCompletionEvidence.OBSERVED_BASE_APK_SHA256));gate.bindInstalled(installed);
  Frame before=frame(beforeJson),after=frame(afterJson);
  check(before.displayId==after.displayId&&before.backgroundGeneration.equals(after.backgroundGeneration),"same archived background scope");
  check(NotesCompletionEvidence.list(before,gate.contract.body).matched,"before has complete same-body list item");
  check(NotesCompletionEvidence.editor(after,gate.contract.body,installed).matched,"actual create-after body matches");
  ActionDecision decision=ActionDecision.parse(actionJson(action.getJSONObject("action")),ActionDecision.FIXED_INTENT_ACTION_SCHEMA);
  check(action.getBoolean("model_issued")&&"notes.create".equals(decision.action),"actual model chose create");
  gate.action(1,action.getString("model_run_id"),decision,action.getBoolean("accepted"),action.getBoolean("dispatched"),action.getBoolean("stale"),before,after,fixed.toMap());
  NotesTaskPhaseGuard.Projection phase=new NotesTaskPhaseGuard(task,authorization).prepare(gate,after);
  check((candidate?"leave_created_editor":"create_required").equals(phase.phase),"expected original/candidate phase");
  check(Boolean.valueOf(candidate).equals(gate.prompt(after).get("notes_launch_observed")),"proper composite clearance required");
  check(Boolean.valueOf(!candidate).equals(gate.prompt(after).get("prior_visible_body_collision")),"original collision vs explicit title distinction");
  check(!gate.verified(after),"replay does not claim saved/list/reopened business completion");
  if(candidate){check(gate.notesPhase(after).editorObserved&&gate.notesPhase(after).currentTitle,"actual editor title/body recognized");
   check(phase.toolMask().contains("back")&&phase.toolMask().contains("wait")&&phase.toolMask().contains("done"),"navigation available without synthesizing actions");}
  Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.notes-pair-actual-replay.v1");report.put("passed",true);report.put("candidate",candidate);report.put("assertions",assertions);
  report.put("owner_sha256",hash(instruction));report.put("before_observation_id",before.observationId);report.put("after_observation_id",after.observationId);report.put("phase",phase.phase);report.put("completion_evidence",gate.evidence(after));
  report.put("installed_identity_basis","compiled_known_notes_apk_pin_and_archived_fixed_target_uid; no_live_package_manager_readback");
  report.put("archived_observation_reconstruction",true);report.put("phone_operations",0);report.put("native_model_executed",false);report.put("android_collection_rerun",false);report.put("business_verified",false);
  Files.write(out,(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println((candidate?"candidate":"original")+": "+phase.phase+"; "+assertions+" assertions; completion remains false");
 }
}
