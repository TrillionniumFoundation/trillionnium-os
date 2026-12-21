package org.trillionnium.hepta.background;
import java.io.IOException;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;
/** General journal domain only. Serialized receipts never authorize task removal or journal retirement. */
public final class GeneralAppEmptyFinalization {
 public static final String FIELD="general_retained_empty_finalization";
 public static final String CAPABILITY="hepta.general-app-retained-empty-finalization.v1";
 private GeneralAppEmptyFinalization(){}
 public static boolean available(GeneralAppContract.Lease lease)throws Exception{
  Object last=lease.json().get("last_response");
  if(!(last instanceof JSONObject)||!((JSONObject)last).has(FIELD))return false;
  need(CAPABILITY.equals(s((JSONObject)last,FIELD)),"GENERAL_EMPTY_CAPABILITY_VERSION");
  need(lease.spawned&&lease.launchAttempted&&lease.display>1&&Arrays.asList("CLOSING","CLEANUP_UNKNOWN").contains(lease.state),
    "GENERAL_EMPTY_ORIGINAL_DOMAIN");
  return true;
 }
 /** A strictly identified completed live-only receipt is not a failed cleanup
  * request. It grants no socket operation, task removal or current absence. */
 public static final class NotApplicable extends IOException {
  private static final long serialVersionUID=1L;
  private final String receiptSha256;
  private NotApplicable(byte[] receipt){super("GENERAL_EMPTY_PRIOR_LIVE_ONLY_NOT_APPLICABLE");receiptSha256=sha(receipt);}
  public JSONObject evidence(){return new JSONObject().put("schema","hepta.general-app-empty-finalizer-ineligible-prior.v1")
   .put("prior_attempt_schema","hepta.retained-profile-cleanup-attempt.v2").put("prior_client_receipt_sha256",receiptSha256)
   .put("prior_broker_reported_live_only",true).put("current_absence_verified",false)
   .put("independent_current_absence_still_required",true).put("serialized_evidence_grants_authority",false);}
 }
 /** The broker appends this optional diagnostic outside its immutable attempt.
  * Keep the original client bytes/hash; only the protocol object is compared to
  * the broker's later original_cleanup_attempt, which does not contain it. */
 private static JSONObject priorResponse(JSONObject original,long began,long now)throws Exception{
  String schema=s(original,"schema");
  boolean liveOnly="hepta.retained-profile-cleanup-attempt.v2".equals(schema);
  need(liveOnly||"hepta.retained-profile-cleanup-attempt.v1".equals(schema),"GENERAL_EMPTY_PRIOR_UNSUPPORTED_SCHEMA");
  ArrayList<String> names=new ArrayList<String>(Arrays.asList("schema","request","claimed","entered","finished","finished_elapsed_ms",
   "current_absence_verified","failure","interval","business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed"));
  if(liveOnly){names.add("current_live_absence_verified");names.add("recent_history_retained");}
  if(original.has("prior_normal_cleanup_diagnostic")){
   names.add("prior_normal_cleanup_diagnostic");
   need(original.get("prior_normal_cleanup_diagnostic") instanceof JSONObject,"GENERAL_EMPTY_PRIOR_DIAGNOSTIC_OBJECT");
   requireDiagnostic(original.getJSONObject("prior_normal_cleanup_diagnostic"),began,n(original,"finished_elapsed_ms"),now);
  }
  GeneralAppContract.keys(original,names.toArray(new String[0]));
  JSONObject core=new JSONObject(original.toString());core.remove("prior_normal_cleanup_diagnostic");return core;
 }
 private static void requireDiagnostic(JSONObject d,long began,long finished,long now)throws Exception{
  ArrayList<String> names=new ArrayList<String>(Arrays.asList("schema","capture_interval","observation_scope","complete_final_worker_diagnostic",
   "original_terminal_line_sha256","normal_cleanup_worker_drained","provides_cleanup_proof","business_admission_restored",
   "old_failure_rewritten","observation","complete"));
  boolean timed=d.has("observed_elapsed_ms")||d.has("observation_bytes")||d.has("observation_sha256");
  if(timed){names.add("observed_elapsed_ms");names.add("observation_bytes");names.add("observation_sha256");}
  if(d.has("omission_reason"))names.add("omission_reason");
  GeneralAppContract.keys(d,names.toArray(new String[0]));
  need("hepta.profile-late-normal-cleanup-diagnostic.v1".equals(s(d,"schema"))
   &&"before_retained_cleanup_attempt".equals(s(d,"capture_interval"))
   &&"cached_profile_cleanup_and_normal_phase".equals(s(d,"observation_scope"))
   &&hash(s(d,"original_terminal_line_sha256"))&&d.get("normal_cleanup_worker_drained") instanceof Boolean
   &&d.get("complete") instanceof Boolean&&d.toString().getBytes(StandardCharsets.UTF_8).length<=BrokerProtocol.MAX_RESPONSE,
   "GENERAL_EMPTY_PRIOR_DIAGNOSTIC_DOMAIN");
  falseFlags(d,"complete_final_worker_diagnostic","provides_cleanup_proof","business_admission_restored","old_failure_rewritten");
  if(timed)need(n(d,"observed_elapsed_ms")>=began&&n(d,"observed_elapsed_ms")<=finished&&n(d,"observed_elapsed_ms")<=now
   &&n(d,"observation_bytes")>0&&hash(s(d,"observation_sha256")),"GENERAL_EMPTY_PRIOR_DIAGNOSTIC_METADATA");
  if(Boolean.TRUE.equals(d.get("complete"))){
   need(timed&&!d.has("omission_reason")&&d.get("observation") instanceof JSONObject,"GENERAL_EMPTY_PRIOR_DIAGNOSTIC_COMPLETE");
   JSONObject o=d.getJSONObject("observation");GeneralAppContract.keys(o,"profile_cleanup","normal_cleanup_phase");
   for(String k:Arrays.asList("profile_cleanup","normal_cleanup_phase"))
    need(o.get(k)==JSONObject.NULL||o.get(k) instanceof JSONObject,"GENERAL_EMPTY_PRIOR_DIAGNOSTIC_OBSERVATION");
  }else need(d.get("observation")==JSONObject.NULL&&d.has("omission_reason")
   &&Arrays.asList("bounded_diagnostic_size","original_reply_frame_limit","diagnostic_capture_unavailable").contains(s(d,"omission_reason")),
   "GENERAL_EMPTY_PRIOR_DIAGNOSTIC_OMITTED");
  // Diagnostic observation hashes are retained metadata, not permission or a
  // new canonical serialization claim. No diagnostic value grants an effect.
 }
 private static void requireLiveOnlyPrior(JSONObject r,GeneralAppContract.Lease lease,int root,int leaf,long began,long deadline)throws Exception{
  need(Boolean.TRUE.equals(r.get("current_live_absence_verified"))&&Boolean.TRUE.equals(r.get("recent_history_retained"))
   &&r.get("failure")==JSONObject.NULL&&r.get("interval") instanceof JSONObject,"GENERAL_EMPTY_PRIOR_LIVE_ONLY_SHAPE");
  JSONObject i=r.getJSONObject("interval");
  GeneralAppContract.keys(i,"schema","live_resources_absent","dormant_recent_retained","recent_history_removed","same_app_launch_admitted",
   "retained_dormant_recent","generation","target_sha256","display_id","root_task_id","leaf_task_id","started_elapsed_ms","finished_elapsed_ms",
   "deadline_elapsed_ms","maximum_census_to_effect_age_ms","detached_recent_task_removal_supported","leaf_remove_attempted","root_delete_attempted",
   "returned_empty_leaf_samples_discarded","original_display_release_attempted","current_tasks_absent","current_display_absent",
   "outside_nonphysical_tasks_unchanged","physical_history_frozen","physical_device_identity_verified","physical_owned_exclusion_verified",
   "physical_presentation_changes_observed","original_cleanup_known","original_identity_unknown","original_history","fresh_cleanup_history",
   "business_admission_restored","old_failure_rewritten","serialized_tokens_grant_authority");
  need("hepta.retained-profile-cleanup-interval.v3".equals(s(i,"schema"))&&lease.generation.equals(s(i,"generation"))
   &&lease.target.sha256.equals(s(i,"target_sha256"))&&lease.display==n(i,"display_id")&&root==n(i,"root_task_id")&&leaf==n(i,"leaf_task_id")
   &&n(i,"started_elapsed_ms")>=began&&n(i,"finished_elapsed_ms")>=n(i,"started_elapsed_ms")
   &&n(i,"finished_elapsed_ms")<=n(r,"finished_elapsed_ms")&&n(i,"deadline_elapsed_ms")==deadline
   &&n(i,"maximum_census_to_effect_age_ms")==1500,"GENERAL_EMPTY_PRIOR_LIVE_ONLY_IDENTITY_OR_TIME");
  for(String k:Arrays.asList("live_resources_absent","dormant_recent_retained","original_display_release_attempted","current_display_absent",
   "outside_nonphysical_tasks_unchanged","physical_device_identity_verified","physical_owned_exclusion_verified"))
   need(Boolean.TRUE.equals(i.get(k)),"GENERAL_EMPTY_PRIOR_LIVE_ONLY_PROOF");
  falseFlags(i,"recent_history_removed","same_app_launch_admitted","current_tasks_absent","business_admission_restored",
   "old_failure_rewritten","serialized_tokens_grant_authority");
  JSONObject d=i.getJSONObject("retained_dormant_recent");
  GeneralAppContract.keys(d,"schema","target_sha256","user_id","full_uid","original_root_task_id","leaf_task_id","last_display_id",
   "task_token","base_component","activity_component","raw_body_sha256","raw_census_sha256","activities_empty","visible_membership_granted",
   "live_attachment_granted","task_removal_capability","recent_history_removed","same_app_launch_admitted");
  need("hepta.retained-profile-dormant-recent.v1".equals(s(d,"schema"))&&lease.target.sha256.equals(s(d,"target_sha256"))
   &&lease.target.profile.userId==n(d,"user_id")&&lease.target.fullUid==n(d,"full_uid")&&root==n(d,"original_root_task_id")
   &&leaf==n(d,"leaf_task_id")&&lease.display==n(d,"last_display_id")&&!s(d,"task_token").isEmpty()
   &&!s(d,"base_component").isEmpty()&&!s(d,"activity_component").isEmpty()&&hash(s(d,"raw_body_sha256"))
   &&hash(s(d,"raw_census_sha256"))&&Boolean.TRUE.equals(d.get("activities_empty")),"GENERAL_EMPTY_PRIOR_DORMANT_IDENTITY");
  falseFlags(d,"visible_membership_granted","live_attachment_granted","task_removal_capability","recent_history_removed","same_app_launch_admitted");
 }
 public static final class Prior {
  public final String requestId,claimSha256,recordSha256,receiptSha256;
  public final int peerPid,rootTask,leafTask;
  private final JSONObject response;private final String journalSha256;
  private Prior(String id,int pid,int root,int leaf,byte[] claim,byte[] record,byte[] receipt,JSONObject response,String journal){
   requestId=id;peerPid=pid;rootTask=root;leafTask=leaf;claimSha256=sha(claim);recordSha256=sha(record);receiptSha256=sha(receipt);
   this.response=new JSONObject(response.toString());this.journalSha256=journal;
  }
  public JSONObject evidence(){return new JSONObject().put("prior_request_id",requestId).put("prior_claim_sha256",claimSha256)
   .put("prior_request_record_sha256",recordSha256).put("prior_client_receipt_sha256",receiptSha256).put("prior_peer_pid",peerPid)
   .put("root_task_id",rootTask).put("leaf_task_id",leafTask).put("serialized_evidence_grants_authority",false);}
 }
 public static Prior bind(GeneralAppContract.Lease lease,byte[] claimBytes,byte[] recordBytes,byte[] receiptBytes,long now)throws Exception{
  need(available(lease),"GENERAL_EMPTY_CAPABILITY_NOT_ADVERTISED");lease.requireExpired(lease.boot,now);
  JSONObject j=lease.json(),claim=object(claimBytes),record=object(recordBytes),client=object(receiptBytes);
  GeneralAppContract.keys(claim,"schema","task_id","generation","target_sha256","scope_sha256","journal_sha256","token_sha256",
    "request_id","request_record_sha256");
  String id=s(claim,"request_id");uuid(id);
  need("hepta.general-app-cleanup-claim.v1".equals(s(claim,"schema"))&&lease.task.equals(s(claim,"task_id"))
    &&lease.generation.equals(s(claim,"generation"))&&lease.target.sha256.equals(s(claim,"target_sha256"))
    &&lease.scope.sha256.equals(s(claim,"scope_sha256"))&&lease.journalSha256.equals(s(claim,"journal_sha256"))
    &&s(j,"retained_nonce_sha256").equals(s(claim,"token_sha256"))&&sha(recordBytes).equals(s(claim,"request_record_sha256")),
    "GENERAL_EMPTY_PRIOR_CLAIM_JOIN");
  GeneralAppContract.keys(record,"schema","request","request_sha256","journal_sha256","secret_archived");
  need("hepta.general-app-cleanup-request.v1".equals(s(record,"schema"))&&lease.journalSha256.equals(s(record,"journal_sha256"))
    &&hash(s(record,"request_sha256"))&&Boolean.FALSE.equals(record.get("secret_archived")),"GENERAL_EMPTY_PRIOR_RECORD");
  JSONObject request=record.getJSONObject("request");
  GeneralAppContract.keys(request,"request_id","generation","task_id","display_scope_sha256","profile_target_sha256","started_elapsed_ms","deadline_elapsed_ms");
  long began=n(request,"started_elapsed_ms"),deadline=n(request,"deadline_elapsed_ms");
  need(id.equals(s(request,"request_id"))&&lease.generation.equals(s(request,"generation"))&&lease.task.equals(s(request,"task_id"))
    &&lease.scope.sha256.equals(s(request,"display_scope_sha256"))&&lease.target.sha256.equals(s(request,"profile_target_sha256"))
    &&began>lease.expires+2000&&deadline>began&&deadline-began<=BrokerProtocol.RetainedCleanupRequest.LIMIT_MS&&began<=now,
    "GENERAL_EMPTY_PRIOR_REQUEST");
  GeneralAppContract.keys(client,"schema","request_id","generation","journal_sha256","root_peer_authenticated","peer_pid",
    "request_bytes_attempted","request_replayed","response","failure","independent_current_absence_still_required");
  need("hepta.general-app-cleanup-client.v1".equals(s(client,"schema"))&&id.equals(s(client,"request_id"))
    &&lease.generation.equals(s(client,"generation"))&&lease.journalSha256.equals(s(client,"journal_sha256"))
    &&Boolean.TRUE.equals(client.get("root_peer_authenticated"))&&Boolean.TRUE.equals(client.get("request_bytes_attempted"))
    &&Boolean.FALSE.equals(client.get("request_replayed"))&&Boolean.TRUE.equals(client.get("independent_current_absence_still_required"))
    &&client.get("failure")==JSONObject.NULL&&n(client,"peer_pid")>0&&n(client,"peer_pid")<=Integer.MAX_VALUE,
    "GENERAL_EMPTY_PRIOR_CLIENT_UNCONFIRMED");
  JSONObject response=priorResponse(client.getJSONObject("response"),began,now);
  need(same(response.getJSONObject("request"),request)
    &&Boolean.TRUE.equals(response.get("claimed"))&&Boolean.TRUE.equals(response.get("entered"))&&Boolean.TRUE.equals(response.get("finished"))
    &&n(response,"finished_elapsed_ms")>=began&&n(response,"finished_elapsed_ms")<deadline&&n(response,"finished_elapsed_ms")<=now
    &&Boolean.FALSE.equals(response.get("current_absence_verified")),"GENERAL_EMPTY_PRIOR_ATTEMPT_IDENTITY_OR_TIME");
  falseFlags(response,"business_admission_restored","business_deadline_extended","old_failure_rewritten","request_replayed");
  JSONObject cleanup=j.getJSONObject("last_response").getJSONObject("profile_cleanup");
  need("hepta.profile-task-cleanup.v1".equals(s(cleanup,"schema"))&&lease.generation.equals(s(cleanup,"generation"))
    &&lease.display==n(cleanup,"display_id")&&lease.target.sha256.equals(s(cleanup,"target_sha256"))
    &&lease.target.profile.userId==n(cleanup,"user_id")&&lease.target.profile.serial==n(cleanup,"user_serial")
    &&lease.target.fullUid==n(cleanup,"full_uid"),"GENERAL_EMPTY_ORIGINAL_TASK_DOMAIN");
  JSONArray owned=cleanup.getJSONArray("owned_tasks");need(owned.length()==1,"GENERAL_EMPTY_ORIGINAL_LEAF_NOT_UNIQUE");
  JSONObject leaf=owned.getJSONObject(0);long root=n(leaf,"parent_task_id"),task=n(leaf,"task_id");uuid(s(leaf,"task_token_id"));
  need(root>0&&task>0&&root!=task&&root<=Integer.MAX_VALUE&&task<=Integer.MAX_VALUE
    &&lease.target.profile.userId==n(leaf,"user_id")&&lease.target.profile.serial==n(leaf,"user_serial")
    &&lease.target.fullUid==n(leaf,"full_uid"),"GENERAL_EMPTY_ORIGINAL_LEAF_DOMAIN");
  if("hepta.retained-profile-cleanup-attempt.v2".equals(s(response,"schema"))){
   requireLiveOnlyPrior(response,lease,(int)root,(int)task,began,deadline);
   throw new NotApplicable(receiptBytes);
  }
  need(response.get("interval")==JSONObject.NULL&&response.get("failure") instanceof String&&!s(response,"failure").isEmpty(),
    "GENERAL_EMPTY_PRIOR_FAILED_ATTEMPT_REQUIRED");
  return new Prior(id,(int)n(client,"peer_pid"),(int)root,(int)task,claimBytes,recordBytes,receiptBytes,response,lease.journalSha256);
 }
 public static byte[] request(GeneralAppContract.Lease lease,Prior prior,String nonce,String id,long now)throws Exception{
  need(prior!=null&&prior.journalSha256.equals(lease.journalSha256)&&available(lease),"GENERAL_EMPTY_REQUEST_PRIOR_CHANGED");
  lease.requireExpired(lease.boot,now);uuid(id);
  need(!id.equals(prior.requestId)&&nonce!=null&&nonce.matches("[0-9a-f]{64}")
    &&s(lease.json(),"retained_nonce_sha256").equals(sha(nonce.getBytes(StandardCharsets.US_ASCII))),"GENERAL_EMPTY_REQUEST_SECRET_OR_ID");
  long deadline=Math.addExact(now,BrokerProtocol.RetainedCleanupRequest.LIMIT_MS);
  byte[] bytes=new JSONObject().put("version",lease.choice.known()?1:2)
   .put("op",lease.choice.known()?BrokerProtocol.RetainedEmptyDisplayRequest.PROFILE_OPERATION:BrokerProtocol.RetainedEmptyDisplayRequest.EXPLICIT_OPERATION)
   .put("request_id",id).put("prior_request_id",prior.requestId).put("generation",lease.generation).put("task_id",lease.task)
   .put("display_scope_sha256",lease.scope.sha256).put("profile_target_sha256",lease.target.sha256).put("nonce",nonce)
   .put("started_elapsed_ms",now).put("deadline_elapsed_ms",deadline).toString().getBytes(StandardCharsets.UTF_8);
  BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes);return bytes;
 }
 public static JSONObject claim(GeneralAppContract.Lease lease,Prior prior,String id,String recordSha)throws Exception{
  JSONObject v=new JSONObject().put("schema","hepta.general-app-empty-finalizer-claim.v1").put("task_id",lease.task)
   .put("generation",lease.generation).put("target_sha256",lease.target.sha256).put("scope_sha256",lease.scope.sha256)
   .put("journal_sha256",lease.journalSha256).put("token_sha256",s(lease.json(),"retained_nonce_sha256"))
   .put("prior_request_id",prior.requestId).put("prior_claim_sha256",prior.claimSha256)
   .put("request_id",id).put("request_record_sha256",recordSha);
  requireClaim(v,lease,prior.requestId,prior.claimSha256);return v;
 }
 public static void requireClaim(JSONObject v,GeneralAppContract.Lease lease,String priorId,String priorClaimSha)throws Exception{
  GeneralAppContract.keys(v,"schema","task_id","generation","target_sha256","scope_sha256","journal_sha256","token_sha256",
   "prior_request_id","prior_claim_sha256","request_id","request_record_sha256");
  need("hepta.general-app-empty-finalizer-claim.v1".equals(s(v,"schema"))&&lease.task.equals(s(v,"task_id"))
   &&lease.generation.equals(s(v,"generation"))&&lease.target.sha256.equals(s(v,"target_sha256"))&&lease.scope.sha256.equals(s(v,"scope_sha256"))
   &&lease.journalSha256.equals(s(v,"journal_sha256"))&&s(lease.json(),"retained_nonce_sha256").equals(s(v,"token_sha256"))
   &&priorId.equals(s(v,"prior_request_id"))&&priorClaimSha.equals(s(v,"prior_claim_sha256"))
   &&hash(s(v,"request_record_sha256"))&&!priorId.equals(s(v,"request_id")),"GENERAL_EMPTY_SPENT_CLAIM_CHANGED");
  uuid(s(v,"request_id"));
 }
 /** True reports the broker's resource proof only; OS process absence is checked by the separate original checker. */
 public static boolean requireReply(JSONObject value,BrokerProtocol.RetainedEmptyDisplayRequest expected,
     GeneralAppContract.Lease lease,Prior prior,long now)throws Exception{
  GeneralAppContract.keys(value,"schema","request","claimed","entered","finished","finished_elapsed_ms","current_absence_verified",
   "failure","interval","original_cleanup_attempt","original_attempt_preserved","business_admission_restored","business_deadline_extended",
   "leaf_removal_authorized","root_deletion_authorized","old_failure_rewritten","request_replayed");
  need(prior!=null&&prior.journalSha256.equals(lease.journalSha256)&&expected.priorRequestId.equals(prior.requestId)
   &&"hepta.retained-empty-display-finalization-attempt.v1".equals(s(value,"schema"))
   &&same(value.getJSONObject("request"),new JSONObject(expected.evidence()))
   &&Boolean.TRUE.equals(value.get("claimed"))&&Boolean.TRUE.equals(value.get("entered"))&&Boolean.TRUE.equals(value.get("finished"))
   &&Boolean.TRUE.equals(value.get("original_attempt_preserved"))&&same(value.getJSONObject("original_cleanup_attempt"),prior.response)
   &&n(value,"finished_elapsed_ms")>=expected.started&&n(value,"finished_elapsed_ms")<=now
   &&now<expected.deadline&&n(value,"finished_elapsed_ms")<expected.deadline,"GENERAL_EMPTY_REPLY_IDENTITY_OR_TIME");
  falseFlags(value,"business_admission_restored","business_deadline_extended","leaf_removal_authorized","root_deletion_authorized",
   "old_failure_rewritten","request_replayed");
  if(value.get("failure")!=JSONObject.NULL){
   need(value.get("failure") instanceof String&&!s(value,"failure").isEmpty()&&value.get("interval")==JSONObject.NULL
    &&Boolean.FALSE.equals(value.get("current_absence_verified")),"GENERAL_EMPTY_REPLY_FAILURE_SHAPE");return false;
  }
  JSONObject i=value.getJSONObject("interval");
  need("hepta.retained-empty-display-finalization-interval.v1".equals(s(i,"schema"))
   &&Boolean.TRUE.equals(value.get("current_absence_verified"))&&lease.generation.equals(s(i,"generation"))
   &&lease.target.sha256.equals(s(i,"target_sha256"))&&lease.display==n(i,"display_id")&&prior.rootTask==n(i,"root_task_id")
   &&prior.leafTask==n(i,"leaf_task_id")&&n(i,"maximum_census_to_effect_age_ms")==1500,"GENERAL_EMPTY_REPLY_INTERVAL_DOMAIN");
  for(String k:Arrays.asList("current_tasks_absent","current_display_absent","original_display_release_attempted","outside_nonphysical_tasks_unchanged",
    "physical_device_identity_verified","physical_owned_exclusion_verified"))need(Boolean.TRUE.equals(i.get(k)),"GENERAL_EMPTY_REPLY_INTERVAL_PROOF");
  falseFlags(i,"leaf_remove_attempted","root_delete_attempted","physical_history_frozen","business_admission_restored","old_failure_rewritten");
  return true;
 }
 private static void falseFlags(JSONObject o,String...keys)throws Exception{for(String k:keys)need(Boolean.FALSE.equals(o.get(k)),"GENERAL_EMPTY_FORBIDDEN_AUTHORITY");}
 private static void uuid(String s)throws IOException{need(s!=null&&s.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"),"GENERAL_EMPTY_UUID");}
 private static boolean hash(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
 private static JSONObject object(byte[] b)throws Exception{return GeneralAppContract.object(b);}
 private static String s(JSONObject o,String k)throws Exception{return GeneralAppContract.string(o,k);}
 private static long n(JSONObject o,String k)throws Exception{return GeneralAppContract.number(o,k);}
 private static String sha(byte[] b){return GeneralAppContract.sha(b);}
 private static boolean same(JSONObject a,JSONObject b)throws Exception{return PublicProfileBusinessAbsenceRecovery.same(a,b);}
 private static void need(boolean b,String m)throws IOException{if(!b)throw new IOException(m);}
}
