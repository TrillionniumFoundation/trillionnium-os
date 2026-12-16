package org.trillionnium.hepta.local;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.lang.reflect.*;
import org.json.*;
import org.trillionnium.hepta.background.*;
/** Real immutable731 inputs. The request clock, signer and future startup
 * latch/archive inputs are explicit host fixtures. The actual App snapshot serializer
 * runs with a declared Process.myUid-only port; Android IO/absence is not fabricated. */
public final class NotesInitialFailureActualReplay {
 private static final String TASK="7310459deedf4e358bcda8b5eea038de";
 private static final String GEN="4244988a-4605-4ec3-aa8e-daa9e9590c38";
 private static int checks;private static final List<String> cases=new ArrayList<String>();
 private interface Work {void run()throws Exception;}
 private static void yes(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 private static void one(String name,Work w)throws Exception{w.run();cases.add(name);}
 private static Throwable cause(Throwable t){while(t instanceof InvocationTargetException&&t.getCause()!=null)t=t.getCause();return t;}
 private static void reject(String name,Work w,String message)throws Exception{
  one(name,()->{try{w.run();throw new AssertionError("accepted "+name);}catch(Exception e){
   Throwable x=cause(e);yes(x instanceof java.io.IOException||x instanceof IllegalArgumentException||x instanceof JSONException,"closed contract rejection "+x);
   if(message!=null)yes(message.equals(x.getMessage()),"exact rejection "+message+" got "+x);
  }});
 }
 private static byte[] read(Path p)throws Exception{return Files.readAllBytes(p);}
 private static JSONObject obj(byte[] b)throws Exception{return PublicPersonalNotesAbsenceRecovery.object(b);}
 private static byte[] bytes(JSONObject j){return j.toString().getBytes(StandardCharsets.UTF_8);}
 private static JSONObject copy(JSONObject j)throws Exception{return obj(bytes(j));}
 private static String hash(byte[] b)throws Exception{byte[] d=java.security.MessageDigest.getInstance("SHA-256").digest(b);StringBuilder out=new StringBuilder();for(byte x:d)out.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return out.toString();}
 private static Map<String,byte[]> originals(Path task,Path current,boolean sidecar)throws Exception{
  Map<String,byte[]> m=new LinkedHashMap<String,byte[]>();m.put("journal",read(current.resolve("background-session.active.json")));
  String[][] names={{"owner","owner.json"},{"bootstrap","background-bootstrap.json"},{"cleanup","background-cleanup.json"},{"result","result.json"},
   {"broker_receipt","background-broker-"+GEN+".json"},{"broker_output","background-broker-"+GEN+".bin"},
   {"initial_binding","background-binding.json"},{"scope_binding","scope-binding.json"},{"completion_identity","completion-installed-identity.json"}};
  for(String[] p:names)m.put(p[0],read(task.resolve(p[1])));
  if(sidecar)m.put("initial_failure",read(task.resolve("initial-failure.json")));
  return m;
 }
 private static JSONObject controller(Path installed)throws Exception{
  JSONObject record=obj(read(installed));String h=record.getString("apk_sha256");
  yes(h.equals("842125e2eefada6f9a4258379c4ae971e8238369c162703b8ec6593700b3ac83"),"actual installed158 hash");
  // Signer and byte length only exercise the current-controller value contract.
  // This is deliberately not RecoveryControllerIdentity.read or live PM proof.
  return new JSONObject().put("schema","hepta.recovery-controller-installation.v1").put("package","org.trillionnium.hepta.local")
   .put("user_id",0).put("uid",10481).put("source_path",record.getString("apk_path")).put("source_bytes",60000000)
   .put("source_sha256",h).put("version_code",158).put("signer_sha256",new JSONArray().put(String.join("",Collections.nCopies(64,"a"))));
 }
 private static PublicPersonalNotesAbsenceRecovery.Request request(Map<String,byte[]> m,byte[] control,JSONObject controller)throws Exception{
  JSONObject j=obj(m.get("journal"));long now=j.getLong("expires_elapsed_ms")+3000;
  return PublicPersonalNotesAbsenceRecovery.request(m,control,controller,10481,"15901590-1590-4159-8159-015901590159",now,j.getInt("boot_count"));
 }
 private static JSONObject terminal(Map<String,byte[]> m)throws Exception{
  String[] lines=new String(m.get("broker_output"),StandardCharsets.UTF_8).split("\n",-1);
  yes(lines.length==3,"complete actual two-line broker output");return obj(lines[1].getBytes(StandardCharsets.UTF_8));
 }
 private static Object invoke(PublicPersonalNotesAbsenceRecovery.Request r,String name,Class<?>[] types,Object...args)throws Exception{
  Method m=r.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(r,args);
 }
 private static long commandBytes(PublicPersonalNotesAbsenceRecovery.Request r)throws Exception{
  String p=r.controller().getString("source_path");
  String command="CLASSPATH='"+p.replace("'","'\\''")+"' /system/bin/app_process / org.trillionnium.hepta.background.PublicPersonalNotesAbsenceMain --request '"+r.wire()+"'";
  int n=command.getBytes(StandardCharsets.UTF_8).length;yes(n<60000,"actual complete command preserves original60000 limit");return n;
 }
 private static void set(Object target,String name,Object value)throws Exception{
  Field field=LocalTaskSession.class.getDeclaredField(name);field.setAccessible(true);field.set(target,value);
 }
 private static byte[] startupSnapshot;
 private static byte[] startupControl(byte[] original,Map<String,byte[]> m)throws Exception{
  JSONObject old=obj(original);String sha=hash(original);
  // Latch/archive disk IO is NOT executed. These are explicit inputs shaped from
  // the real producer, retaining the complete observed blocked-control bytes.
  JSONObject reason=new JSONObject().put("schema","hepta.session-recovery.v1").put("decision","blocked_interrupted")
   .put("previous_session_sha256",sha).put("previous_status","blocked").put("read_error",JSONObject.NULL)
   .put("interruption_latch","control-session.interrupted.json").put("interruption_latch_observed",false)
   .put("recovery_pending_barrier_observed",false).put("automatic_resume",false).put("native_cleanup_independently_observed",false);
  JSONObject latch=new JSONObject().put("schema","hepta.session-interruption-latch.v1").put("app_uid",10481)
   .put("created_wall_ms",System.currentTimeMillis()).put("blocked",true).put("cleanup_known",false).put("automatic_resume",false)
   .put("recovery_reason",copy(reason));
  reason.put("interruption_latch_observed",true).put("interruption_latch_synced",true)
   .put("preserved_records",new JSONArray().put(new JSONObject().put("original_name","control-session.json").put("sha256",sha)
    .put("bytes",original.length).put("path","/data/user/0/org.trillionnium.hepta.local/files/session-recovery/control-session.json."+sha+".json")));
  // Execute the actual App serializer. Unsafe avoids Context/Handler/Executor
  // construction; the only platform override is Process.myUid() == 10481.
  Class<?> unsafeClass=Class.forName("sun.misc.Unsafe");Field singleton=unsafeClass.getDeclaredField("theUnsafe");singleton.setAccessible(true);
  Object unsafe=singleton.get(null);Object session=unsafeClass.getMethod("allocateInstance",Class.class).invoke(unsafe,LocalTaskSession.class);
  set(session,"taskId",TASK);set(session,"origin",old.isNull("origin")?null:old.getString("origin"));
  set(session,"instructionSha",old.getString("instruction_sha256"));set(session,"state","Host fixture: retained interrupted session");
  set(session,"pending",false);set(session,"blocked",true);set(session,"startupRecovery",reason);
  Method snapshot=LocalTaskSession.class.getDeclaredMethod("snapshotSession",String.class,boolean.class);snapshot.setAccessible(true);
  startupSnapshot=(byte[])snapshot.invoke(session,"interrupted",false);
  JSONObject current=obj(startupSnapshot);
  // These two flags are normally appended by writeSessionSnapshot. That Android
  // private-file IO is deliberately not invoked by this host qualification.
  current.put("background_lease_unreleased",true).put("web_helper_lease_unreleased",false);
  m.put("origin_control",original.clone());m.put("interruption_latch",bytes(latch));return bytes(current);
 }
 public static void main(String[] args)throws Exception{
  boolean baseline=args[0].equals("baseline");Path task=Paths.get(args[1]),current=Paths.get(args[2]);JSONObject controller=controller(Paths.get(args[3]));
  byte[] control=read(current.resolve("control-session.json"));Map<String,byte[]> actual=originals(task,current,true);
  yes(hash(actual.get("result")).equals("041c166c31e76c00e952ceb0eccfe854dcab124c2a74d5fcb5944e8788b4884f"),"actual result unchanged");
  yes(hash(actual.get("initial_failure")).equals("1fa1eceee53e755eb2a7d7340f772936a5e7eecec81191c47acff9caa8927ab8"),"actual sidecar unchanged");
  yes(hash(actual.get("journal")).equals("ff11cdcf5746951f5497973f4722a26a3b915ec91ffdc200730666cc725ce914"),"actual journal unchanged");
  yes(hash(control).equals("65ef6b3e6ef11088675fb6684f3aa6917c5ce2a79962da3b4883f7e16ab94f79"),"actual current blocked control");
  JSONObject metrics=new JSONObject();
  if(baseline){
   reject("actual_ten_members_reproduce_old_client_membership_error",()->{
    Method m=PublicPersonalNotesRecoveryClient.class.getDeclaredMethod("requireLostLaunchEntries",java.io.File.class,String.class);m.setAccessible(true);m.invoke(null,task.toFile(),GEN);
   },"备忘录启动恢复发现额外的任务记录");
   one("actual_terminal_reproduces_old_initialization_decoder_gap",()->{
    Map<String,byte[]> old=originals(task,current,false);
    try{request(old,control,controller);throw new AssertionError("baseline accepted operation diagnostic");}
    catch(Exception e){Throwable c=cause(e);boolean frame=false;
     for(StackTraceElement f:c.getStackTrace())if(f.getMethodName().equals("initializationTerminal"))frame=true;
     yes(frame,"actual next rejection is terminal key contract, not guessed");
     metrics.put("baseline_request_error",c.toString());
    }
   });
  }else{
   String[] members=task.toFile().list();yes(members!=null&&members.length==10,"all ten actual task members");
   one("actual_ten_member_producer_gate_accepts_only_optional_diagnostic",()->yes(PublicPersonalNotesRecoveryClient.requireLostLaunchNames(members,GEN),"diagnostic present"));
   one("counterfactual_nine_member_legacy_layout_remains_supported",()->{
    List<String> n=new ArrayList<String>(Arrays.asList(members));n.remove("initial-failure.json");
    yes(!PublicPersonalNotesRecoveryClient.requireLostLaunchNames(n.toArray(new String[0]),GEN),"old diagnostic absence legal");
   });
   for(String extra:new String[]{"unknown.json","step-01-model-0.json","initial-failure-copy.json"}){
    reject("counterfactual_uncovered_member_"+extra,()->{
     List<String> n=new ArrayList<String>(Arrays.asList(members));n.add(extra);PublicPersonalNotesRecoveryClient.requireLostLaunchNames(n.toArray(new String[0]),GEN);
    },null);
   }
   reject("counterfactual_duplicate_diagnostic_member",()->{
    List<String> n=new ArrayList<String>(Arrays.asList(members));n.add("initial-failure.json");PublicPersonalNotesRecoveryClient.requireLostLaunchNames(n.toArray(new String[0]),GEN);
   },null);
   one("actual_sidecar_is_exact_complete_result_failure",()->PublicPersonalNotesAbsenceRecovery.requireInitialFailureDiagnostic(actual.get("initial_failure"),actual.get("result")));
   final PublicPersonalNotesAbsenceRecovery.Request r=request(actual,control,controller);
   one("actual_complete_originals_to_request_and_canonical_wire",()->{
    yes(r.initializationFailed&&!r.releasedBeforeModel&&!r.postModelDrained&&!r.mobiFixedIntentReplyLost,"no model started, no Mobi inference recovery branch");
    yes(r.displayId==-1&&r.recordedTaskIds.isEmpty(),"no task/display identity invented");
    yes(r.inputHashes().length()==11&&r.inputHashes().has("initial_failure"),"all ten task files plus marker bound");
    yes(Arrays.equals(actual.get("initial_failure"),r.original("initial_failure")),"original diagnostic bytes preserved");
    PublicPersonalNotesAbsenceRecovery.Request replay=PublicPersonalNotesAbsenceRecovery.fromWire(r.wire());
    yes(replay.wire().equals(r.wire())&&replay.originalsSha256.equals(r.originalsSha256),"canonical transport roundtrip");
    yes(replay.source().equals("fresh_initialization_failure_personal_notes_absence_with_preserved_failure"),"public source unchanged");
    yes(replay.proofSchema().equals("hepta.personal-notes-initialization-current-absence.v1"),"public proof unchanged");
    yes(Boolean.FALSE.equals(replay.recordedOwnedIdentity().get("serialized_identity_grants_authority")),"history gives no authority");
    metrics.put("actual_wire_utf8_bytes",r.wire().getBytes(StandardCharsets.UTF_8).length).put("actual_command_utf8_bytes",commandBytes(r));
   });
   one("counterfactual_old_sidecar_absent_preserves_old_wire",()->{
    Map<String,byte[]> m=originals(task,current,false);PublicPersonalNotesAbsenceRecovery.Request old=request(m,control,controller);
    yes(old.inputHashes().length()==10&&!old.inputHashes().has("initial_failure"),"legacy set");
    yes(PublicPersonalNotesAbsenceRecovery.fromWire(old.wire()).wire().equals(old.wire()),"legacy canonical roundtrip");
   });
   final Map<String,byte[]> upgraded=new LinkedHashMap<String,byte[]>(actual);final byte[] upgrade=startupControl(control,upgraded);
   JSONObject newer=copy(controller).put("version_code",159).put("source_sha256",String.join("",Collections.nCopies(64,"b")));
   final PublicPersonalNotesAbsenceRecovery.Request rr=request(upgraded,upgrade,newer);
   one("actual_app_snapshot_serializer_binds_real_blocked_origin_and_authored_latch",()->{
    yes(rr.initializationFailed&&rr.inputHashes().length()==13,"actual origin plus declared authored latch");
    yes(Arrays.equals(rr.original("origin_control"),control),"old blocked bytes not rewritten");
    yes(Arrays.equals(rr.original("initial_failure"),actual.get("initial_failure")),"same original diagnostic survives upgrade");
    yes(PublicPersonalNotesAbsenceRecovery.fromWire(rr.wire()).wire().equals(rr.wire()),"startup canonical roundtrip");
    JSONObject snapshot=obj(startupSnapshot);
    for(String k:new String[]{"task_authorization_sha256","task_authorization","background_request","debug_nonce_sha256","expected_scope_sha256","actual_scope_sha256"})
     yes(snapshot.has(k)&&snapshot.isNull(k),"startup serializer does not fabricate authority "+k);
    for(String k:new String[]{"steps","completion_evidence","model_reported_success","evidence_directory"})
     yes(!snapshot.has(k),"startup serializer has no synthetic old completion "+k);
    yes(snapshot.getString("status").equals("interrupted")&&snapshot.getBoolean("blocked")&&!snapshot.getBoolean("running"),"actual startup state");
    yes(snapshot.getInt("app_uid")==10481&&!snapshot.getBoolean("automatic_resume"),"declared UID port, no resume");
    yes(!obj(upgraded.get("interruption_latch")).getJSONObject("recovery_reason").getBoolean("interruption_latch_observed")
     &&snapshot.getJSONObject("startup_recovery").getBoolean("interruption_latch_observed"),"real producer reason mutation order");
    Path out=Paths.get(args[4]).getParent();
    Files.write(out.resolve("startup-production-snapshot.json"),startupSnapshot);
    Files.write(out.resolve("startup-consumer-control.json"),upgrade);
    Files.write(out.resolve("startup-authored-latch.json"),upgraded.get("interruption_latch"));
    metrics.put("startup_snapshot_sha256",hash(startupSnapshot)).put("startup_snapshot_bytes",startupSnapshot.length)
     .put("startup_consumer_control_sha256",hash(upgrade)).put("startup_authored_latch_sha256",hash(upgraded.get("interruption_latch")));
    metrics.put("startup_wire_utf8_bytes",rr.wire().getBytes(StandardCharsets.UTF_8).length).put("startup_command_utf8_bytes",commandBytes(rr));
   });
   reject("counterfactual_startup_wrong_origin_digest",()->{
    Map<String,byte[]> m=new LinkedHashMap<String,byte[]>(upgraded);m.put("origin_control",bytes(copy(obj(control)).put("steps",1)));request(m,upgrade,newer);
   },null);
   reject("counterfactual_startup_missing_latch",()->{Map<String,byte[]> m=new LinkedHashMap<String,byte[]>(upgraded);m.remove("interruption_latch");request(m,upgrade,newer);},null);
   reject("counterfactual_sidecar_different_task",()->{Map<String,byte[]> m=new LinkedHashMap<String,byte[]>(actual);m.put("initial_failure",bytes(copy(obj(m.get("initial_failure"))).put("task_id","00000000000000000000000000000000")));request(m,control,controller);},null);
   reject("counterfactual_sidecar_changes_cleanup",()->{Map<String,byte[]> m=new LinkedHashMap<String,byte[]>(actual);m.put("initial_failure",bytes(copy(obj(m.get("initial_failure"))).put("changes_cleanup_status",true)));request(m,control,controller);},null);
   reject("counterfactual_sidecar_changed_cause",()->{
    Map<String,byte[]> m=new LinkedHashMap<String,byte[]>(actual);JSONObject d=copy(obj(m.get("initial_failure")));d.getJSONArray("causes").getJSONObject(0).put("message","changed");m.put("initial_failure",bytes(d));request(m,control,controller);
   },null);
   reject("counterfactual_request_uncovered_input",()->{Map<String,byte[]> m=new LinkedHashMap<String,byte[]>(actual);m.put("unknown",new byte[]{1});request(m,control,controller);},null);
   reject("original_request_deadline_still_exclusive",()->r.requireFence(r.deadline,r.requestBoot),"NOTES_BOOT_TTL_OR_DEADLINE");
   reject("old_lease_grace_still_required",()->PublicPersonalNotesAbsenceRecovery.request(actual,control,controller,10481,
    "15901590-1590-4159-8159-015901590159",r.expires+2000,r.requestBoot),"NOTES_BOOT_TTL_OR_DEADLINE");
   reject("original_boot_identity_still_required",()->r.requireFence(r.started,r.requestBoot+1),"NOTES_BOOT_TTL_OR_DEADLINE");
   reject("incomplete_absence_proof_still_rejected",()->PublicPersonalNotesAbsenceRecovery.validate(new JSONObject(),r,r.started,r.requestBoot),null);
   JSONObject diag=terminal(actual).getJSONObject("operation_failure_diagnostics"),result=obj(actual.get("result"));
   one("actual_initialization_diagnostic_retains_all_original_failure_values",()->invoke(r,"requireInitializationOperationDiagnostic",
    new Class<?>[]{JSONObject.class,JSONObject.class},diag,result));
   reject("counterfactual_operation_claims_effect_phase",()->{
    JSONObject d=copy(diag);d.getJSONObject("first_failure").put("phase","ACTIVE");
    invoke(r,"requireInitializationOperationDiagnostic",new Class<?>[]{JSONObject.class,JSONObject.class},d,result);
   },"NOTES_INITIALIZATION_OPERATION_IDENTITY");
   reject("counterfactual_operation_grants_authority",()->{
    JSONObject d=copy(diag).put("diagnostics_grant_authority",true);invoke(r,"requireInitializationOperationDiagnostic",new Class<?>[]{JSONObject.class,JSONObject.class},d,result);
   },null);
   reject("counterfactual_operation_wrong_source_method",()->{
    JSONObject d=copy(diag);d.getJSONObject("first_failure_source_locations").getJSONArray("frames").getJSONObject(1).put("method","perform");
    invoke(r,"requireInitializationOperationDiagnostic",new Class<?>[]{JSONObject.class,JSONObject.class},d,result);
   },"NOTES_INITIALIZATION_OPERATION_SOURCE");
   reject("counterfactual_extra_terminal_field",()->{
    String[] l=new String(actual.get("broker_output"),StandardCharsets.UTF_8).split("\n",-1);JSONObject t=obj(l[1].getBytes(StandardCharsets.UTF_8)).put("unknown",true);
    invoke(r,"initializationTerminal",new Class<?>[]{byte[].class},(Object)(l[0]+"\n"+t.toString()+"\n").getBytes(StandardCharsets.UTF_8));
   },null);
  }
  JSONObject report=new JSONObject().put("schema","hepta.notes-initial-failure-actual-replay.v1").put("passed",true).put("mode",args[0])
   .put("case_count",cases.size()).put("assertions",checks).put("case_names",cases).put("metrics",metrics)
   .put("phone_operations",0).put("actual_current_blocked_originals",true).put("actual_original_task_files",10)
   .put("current_controller_signer_and_size_are_host_authored",true).put("startup_latch_archive_and_lease_flags_are_host_authored",true)
   .put("actual_app_snapshot_serializer_executed",!baseline).put("platform_ports",new JSONArray().put("android.os.Process.myUid=10481"))
   .put("current_phone_interruption_latch_exists",false).put("android_file_io_executed",false).put("fresh_absence_observed",false)
   .put("business_verified",false).put("cleanup_granted",false);
  Files.write(Paths.get(args[4]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(report.toString());
 }
}
