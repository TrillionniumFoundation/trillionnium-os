package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Actual published202 source and original visual decision. Mutants and clock
 * budgets are HOST tests, not missing failed B/C/D, current Android ownership,
 * a node/input API, new model inference or business success. */
public final class XiaomiVisualSearchActual202HostTest {
 static int assertions,cases;static final List<String> names=new ArrayList<String>();
 interface Work{void run()throws Exception;}
 static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
 static void one(String name,Work w)throws Exception{w.run();cases++;names.add(name);}
 static void no(Work w)throws Exception{boolean refused=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException e){refused=true;}check(refused,"production refusal required");}
 static Map<String,Object> map(Object o){return (Map<String,Object>)o;}
 static String s(Map<String,Object> m,String k){return (String)m.get(k);}
 static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
 static Map<String,Object> read(Path p)throws Exception{return new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8)).toMap();}
 static Map<String,Object> copy(Map<String,Object> x){return new JSONObject(x).toMap();}
 static String sha(byte[] b)throws Exception{StringBuilder o=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))o.append(String.format(Locale.ROOT,"%02x",v&255));return o.toString();}
 static boolean same(Object a,Object b){return NativeAppEvidence.fingerprint(a).equals(NativeAppEvidence.fingerprint(b));}
 static Map<String,Object> node(Map<String,Object> c,String path){for(Object v:(List<?>)c.get("nodes"))if(path.equals(map(v).get("path")))return map(v);throw new AssertionError("actual node absent");}
 static final class Actual {
  final Path task;final Map<String,Object> owner,history,phone,page,model,actionRecord;
  final ProfileTarget target;final NativeAppGoal goal;final NativeAppEvidence.Frame frame;final NativeAppDomain domain;
  final ActionDecision action;final String run,historySha;final int historyBytes;final long issued;
  final Map<String,Object> a,b,c;
  Actual(Path task)throws Exception{
   this.task=task;owner=read(task.resolve("owner.json"));page=read(task.resolve("native-app-page-0001.json"));Map<String,Object> f=map(page.get("frame"));String id=s(f,"observation_id");
   byte[] phoneBytes=Files.readAllBytes(task.resolve("native-app-frame-"+id+".json"));phone=new JSONObject(new String(phoneBytes,StandardCharsets.UTF_8)).toMap();
   check(sha(phoneBytes).equals(f.get("phone_observation_record_sha256")),"exact original PhoneObservation record");
   check(same(phone,read(task.resolve("step-01-before.json"))),"actual model source equals retained frame");
   byte[] png=Files.readAllBytes(task.resolve(id+".png"));check(sha(png).equals("c76d8e4def636d3dc816ef2a1434c9543fb8f21eba993e94eef75683b941ad73")&&sha(png).equals(f.get("screen_sha256")),"exact original PNG");
   BufferedImage image=ImageIO.read(new java.io.ByteArrayInputStream(png));check(image!=null&&image.getWidth()==n(phone,"screen_width")&&image.getHeight()==n(phone,"screen_height"),"actual full PNG dimensions");
   byte[] hb=Files.readAllBytes(task.resolve(id+"-home-history.json"));history=new JSONObject(new String(hb,StandardCharsets.UTF_8)).toMap();historySha=sha(hb);historyBytes=hb.length;
   Map<String,Object> reference=map(map(map(phone.get("capture")).get("home_pair_comparison")).get("complete_comparison_artifact"));
   check(reference.get("file").equals(id+"-home-history.json")&&historySha.equals(reference.get("sha256"))&&historyBytes==n(reference,"bytes"),"actual complete HOME history reference");
   check(id.equals(history.get("observation_id"))&&f.get("screen_sha256").equals(history.get("png_sha256"))&&same(f.get("captured_elapsed_ms"),history.get("captured_elapsed_ms")),"actual source pixel/history identity");
            Map<String,Object> background=map(phone.get("background_session")),w=map(background.get("actual_profile_window"));
            target=ProfileTarget.fromWire(s(background,"profile_target_wire"));
            check(target.sha256.equals(background.get("profile_target_sha256"))&&target.fullUid==1010485&&target.profile.userId==10,"actual exact profile wire");
            WindowOwnership window=new WindowOwnership(target,s(w,"generation"),(int)n(w,"display_id"),(int)n(w,"window_id"),
                    (int)n(w,"task_id"),(int)n(w,"parent_task_id"),s(w,"task_token_id"),s(w,"proof_id"),
                    (int)n(w,"user_id"),n(w,"user_serial"),(int)n(w,"full_uid"),n(w,"observed_elapsed_ms"),n(w,"expires_elapsed_ms"));
            Map<String,Object> phoneWindow=new LinkedHashMap<String,Object>(window.evidence());
            phoneWindow.put("accessibility_task_id_source","android16_a11y_public_parcel_checked_v1");
            check(same(phoneWindow,w)&&same(window.evidence(),f.get("actual_profile_window")),"all actual historical window fields and original accessibility source");
            List<NativeAppEvidence.Node> retained=new ArrayList<NativeAppEvidence.Node>();
            for(Object item:(List<?>)phone.get("nodes")){
                Map<String,Object> row=map(item),pos=map(row.get("native_tree_position")),sel=map(row.get("native_selection_state"));
                String text=row.containsKey("text")?s(row,"text"):"",desc=row.containsKey("description")?s(row,"description"):"";
                String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:"derived".equals(row.get("child_text_status"))?s(row,"child_text"):"";
                Set<String> dirs=new TreeSet<String>();for(Object v:(List<?>)row.get("scroll_directions"))dirs.add((String)v);List<?> b=(List<?>)row.get("bounds");
                retained.add(new NativeAppEvidence.Node(s(row,"id"),s(row,"package"),s(row,"class_name"),row.containsKey("view_id")?s(row,"view_id"):"",
                        text,desc,s(pos,"path"),s(pos,"parent_class"),s(row,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                        ((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                        !Boolean.TRUE.equals(row.get("disabled")),Boolean.TRUE.equals(row.get("password")),Boolean.TRUE.equals(row.get("clickable")),
                        Boolean.TRUE.equals(row.get("editable")),Boolean.TRUE.equals(row.get("scrollable")),
                        (Boolean)sel.get("selected"),(Boolean)sel.get("checkable"),(Boolean)sel.get("checked"),dirs));
            }
            Map<String,Object> collection=map(phone.get("collection")),wm=map(phone.get("window"));List<?> bounds=(List<?>)wm.get("root_bounds");
            check(!Boolean.TRUE.equals(phone.get("nodes_truncated"))&&n(collection,"retained_nodes")==retained.size()
                    &&n(collection,"pending_nodes_at_stop")==0&&n(collection,"child_slots_omitted_by_traversal_limit")==0
                    &&n(collection,"nodes_omitted_by_node_limit")==0&&n(collection,"nodes_omitted_by_text_limit")==0,"actual complete retained projection");
            frame=new NativeAppEvidence.Frame(s(f,"task_id"),s(f,"owner_sha256"),s(f,"execution_target_sha256"),s(f,"task_authorization_sha256"),s(f,"actual_selection_sha256"),
                    id,s(phone,"package"),s(background,"generation"),s(phone,"app_tree_sha256"),s(phone,"observation_state_sha256"),
                    sha(png),sha(phoneBytes),s(f,"completion_frame_sha256"),(int)n(background,"display_id"),(int)n(phone,"window_id"),(int)n(phone,"rotation"),
                    image.getWidth(),image.getHeight(),((Number)bounds.get(0)).intValue(),((Number)bounds.get(1)).intValue(),
                    ((Number)bounds.get(2)).intValue(),((Number)bounds.get(3)).intValue(),n(phone,"captured_elapsed_ms"),
                    false,true,retained,(int)n(wm,"type"),"observed".equals(wm.get("metadata_status")),window,null);
            check(same(frame.evidence(),f),"complete production Frame evidence equals actual original");
            check(frame.capture==null&&frame.pixelNativeCensus==null&&"pixels".equals(frame.captureKind),"PIXELS source is not a fabricated AX/companion");

   goal=NativeAppGoal.parse(s(owner,"instruction"),target.packageName);
   check(goal.contractSha256.equals(map(map(map(owner.get("task_authorization")).get("execution_target")).get("native_goal")).get("contract_sha256")),"exact actual goal");
   NativeXiaomiProductPage.Page parsed=NativeXiaomiProductPage.inspect(goal,frame);check(same(parsed.evidence(),page.get("provider")),"original HOME provider reproduced");
   domain=new NativeAppDomain(frame,parsed.phase,parsed.clickIds,parsed.editValues,parsed.purposes,false,parsed.modelView(),null,parsed.missing);
   check("home_search".equals(domain.phase)&&domain.clickIds.equals(Collections.singleton("n16")),"actual one offered target");
   model=read(task.resolve("step-01-model-0.json"));action=ActionDecision.parse(s(model,"raw_text"));run=s(model,"run_id");actionRecord=read(task.resolve("step-01-action.json"));issued=n(map(actionRecord.get("action_execution")),"queued_elapsed_ms");
   check(run.equals(actionRecord.get("model_run_id"))&&"click".equals(action.action)&&"n16".equals(action.nodeId),"original model click and run");
   check(Boolean.FALSE.equals(actionRecord.get("accepted"))&&Boolean.FALSE.equals(actionRecord.get("dispatched"))&&Boolean.TRUE.equals(actionRecord.get("stale"))&&Boolean.FALSE.equals(map(actionRecord.get("action_execution")).get("effect_entered")),"202 refusal is still an unentered failure");
   a=map(history.get("first_census"));b=map(history.get("second_census"));c=map(history.get("post_encoding_census"));
  }
  NativeVisualSearchIntent select(ActionDecision d,Map<String,Object>a,Map<String,Object>b,Map<String,Object>c,long now)throws Exception{return new NativeVisualSearchIntent(domain,goal,target,d,run,a,b,c,historySha,historyBytes,now);}
  NativeVisualSearchIntent actual()throws Exception{return select(action,a,b,c,issued);}
  ActionDecision changed(String key,Object value)throws Exception{return ActionDecision.parse(new JSONObject(s(model,"raw_text")).put(key,value).toString());}
 }
 public static void main(String[] args)throws Exception{
  Actual a=new Actual(Paths.get(args[0]));
  one("actual published source and original visual model selection",()->{
   NativeVisualSearchIntent v=a.actual();NativeSearchDecision d=NativeSearchDecision.fromVisualSelection(v);
   check(v.frame==a.frame&&v.originalAction==a.action&&v.modelRunId.equals(a.run),"exact original provenance");
   check(!v.role.iconAction&&"0/0/3".equals(v.role.actionPath),"same chosen switcher; no adjacent icon substitution");
   check(v.first.sha.equals(map(a.history.get("pre_encoding")).get("before_snapshot_sha256")),"original complete A digest");
   check(d.visualSelection==v&&d.observationId.equals(a.frame.observationId)&&Boolean.FALSE.equals(d.evidence().get("model_emitted_native_search_protocol")),"no invented native model output");
   check(Boolean.FALSE.equals(v.evidence().get("grants_action_authority"))&&Boolean.FALSE.equals(v.evidence().get("business_completion_verified")),"no data-only dispatch/completion grant");
   v.role.requireSameRole(v.role.compareCurrent(v.publication,v.publication,false));check(true,"retained historical C role matches; not a fresh current C/D");
  });
  one("unoffered adjacent target refused",()->no(()->a.select(a.changed("node_id","n15"),a.a,a.b,a.c,a.issued)));
  one("wrong model label refused",()->no(()->a.select(a.changed("node_label","other"),a.a,a.b,a.c,a.issued)));
  one("wrong observation refused",()->no(()->a.select(a.changed("observation_id","00000000000000000000000000000000"),a.a,a.b,a.c,a.issued)));
  one("foreign package refused",()->no(()->a.select(a.changed("package","com.example.foreign"),a.a,a.b,a.c,a.issued)));
  one("original capture age not refreshed",()->no(()->a.select(a.action,a.a,a.b,a.c,a.frame.capturedElapsedMs+90001)));
  one("incomplete B refused",()->{Map<String,Object>b=copy(a.b);b.put("complete",false);no(()->a.select(a.action,a.a,b,a.c,a.issued));});
  one("missing child B refused",()->{Map<String,Object>b=copy(a.b);List<?> rows=(List<?>)b.get("nodes");rows.remove(rows.size()-1);no(()->a.select(a.action,a.a,b,a.c,a.issued));});
  one("unknown owner B refused",()->{Map<String,Object>b=copy(a.b);map(b.get("identity")).put("owner_sha256",NativeAppEvidence.hash("HOST wrong owner"));no(()->a.select(a.action,a.a,b,a.c,a.issued));});
  one("foreign window C refused",()->{Map<String,Object>c=copy(a.c);map(c.get("identity")).put("window_id",9999);no(()->a.select(a.action,a.a,a.b,c,a.issued));});
  one("foreign profile UID C refused",()->{Map<String,Object>c=copy(a.c);map(c.get("profile_owner")).put("profile_full_uid",10485);no(()->a.select(a.action,a.a,a.b,c,a.issued));});
  one("unknown ancestor signature change refused",()->{Map<String,Object>b=copy(a.b);node(b,"0/0").put("ref_signature_sha256",NativeAppEvidence.hash("HOST changed ancestor"));no(()->a.select(a.action,a.a,b,a.c,a.issued));});
  one("source target capability change refused",()->{Map<String,Object>b=copy(a.b);node(b,"0/0/3").put("clickable",false);no(()->a.select(a.action,a.a,b,a.c,a.issued));});
  one("future source census refused",()->{Map<String,Object>c=copy(a.c);c.put("census_captured_elapsed_ms",a.issued+1);no(()->a.select(a.action,a.a,a.b,c,a.issued));});
  one("actual session profile binding must match",()->{NativeVisualSearchIntent v=a.actual();Map<String,Object>b=new LinkedHashMap<String,Object>();b.put("profile_full_uid",10485);no(()->v.requireBinding(b));});
  one("legacy exact flat native protocol preserved",()->{NativeVisualSearchIntent v=a.actual();String raw=new JSONObject().put("action",NativeSearchDecision.ACTION).put("observation_id",v.frame.observationId).put("package",v.frame.packageName).put("role_id",v.role.roleId).put("reason","Open search").toString();NativeSearchDecision d=NativeSearchDecision.parse(raw);check(d.visualSelection==null&&d.evidence().size()==5,"old protocol exact");no(()->NativeSearchDecision.parse(new JSONObject(raw).put("source_model_action",new JSONObject()).toString()));});
  Map<String,Object> diag=read(Paths.get(args[1])),trace=null;for(Object v:(List<?>)diag.get("records"))if("ad838fa0107f4ae89e1613bfee706da5".equals(map(v).get("request_id")))trace=map(v);if(trace==null)throw new AssertionError("actual failed request absent");
  final long started=n(trace,"started_elapsed_ms"),deadline=n(trace,"deadline_elapsed_ms");Map<String,Object> bf=null,cf=null;
  for(Object v:(List<?>)trace.get("native_graph_stale_reads")){Map<String,Object>x=map(v);if("screenshot_graph".equals(x.get("phase")))bf=x;if("saved_graph".equals(x.get("phase")))cf=x;}final Map<String,Object>B=bf,C=cf;
  one("actual B failure retains one complete-read budget",()->{check("child_refresh_unavailable".equals(B.get("cause"))&&Boolean.FALSE.equals(B.get("complete_graph_returned")),"actual B still missing");long now=n(B,"observed_elapsed_ms");check(deadline-now==8324,"actual B balance");XiaomiHomeScreenshotGraphReadRetry r=new XiaomiHomeScreenshotGraphReadRetry();check(r.claim(started,deadline,now,Boolean.TRUE.equals(B.get("typed_child_unavailable")),s(B,"node_path"))==now+3000,"one 3s full reread");check(r.claim(started,deadline,now+1,true,s(B,"node_path"))==-1,"single use");});
  one("actual late C does not acquire a B retry",()->{long now=n(C,"observed_elapsed_ms");check(deadline-now==2257,"actual late C balance");check(new XiaomiHomeScreenshotGraphReadRetry().claim(started,deadline,now,true,s(C,"node_path"))==-1,"deadline not renewed");});
  one("unknown nonhint child not retried",()->check(new XiaomiHomeScreenshotGraphReadRetry().claim(started,deadline,n(B,"observed_elapsed_ms"),true,"0/1")==-1,"unknown child refused"));
  one("untyped failure not retried",()->check(new XiaomiHomeScreenshotGraphReadRetry().claim(started,deadline,n(B,"observed_elapsed_ms"),false,s(B,"node_path"))==-1,"typed child only"));
  one("full C and publication reserve retained",()->check(new XiaomiHomeScreenshotGraphReadRetry().claim(started,deadline,deadline-6999,true,s(B,"node_path"))==-1,"4s reserve"));
  JSONObject result=new JSONObject().put("schema","hepta.xiaomi203.actual202-source-and-budget-host.v1").put("passed",true).put("cases",cases).put("assertions",assertions).put("case_names",names).put("actual_task",a.frame.taskId).put("actual_model_run",a.run).put("history_sha256",a.historySha).put("historical202_action_succeeded",false).put("failed_B_C_D_reconstructed",false).put("android_node_or_input_executed",false).put("fresh_C_D_device_validation",false).put("business_success",false).put("scope","actual published source, original click and bounded timing admission; not Android private publication/effect success");
  Files.write(Paths.get(args[2]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
 }
}
