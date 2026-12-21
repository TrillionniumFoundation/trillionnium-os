package org.trillionnium.hepta.local;
import android.content.Context;import android.net.*;import android.os.*;import android.provider.Settings;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;import org.trillionnium.hepta.background.*;
/** The ordinary General recovery page's separate one-shot empty-display client.
 * It cannot remove tasks, retire a journal, resume business, or retry an unknown send. */
final class GeneralAppEmptyFinalizer {
 private GeneralAppEmptyFinalizer(){}
 private static final class Originals {
  final MobiMindPrivateFiles.Read record,receipt;final String directory;
  Originals(MobiMindPrivateFiles.Read a,MobiMindPrivateFiles.Read b,String directory){record=a;receipt=b;this.directory=directory;}
  void unchanged()throws Exception{record.unchangedPath();receipt.unchangedPath();}
 }
 private static Originals originals(File task,String expectedRecordSha)throws Exception{
  File[] entries=task.listFiles();if(entries==null||entries.length>256)throw new IOException("GENERAL_EMPTY_PRIOR_DIRECTORY_BOUND");
  Arrays.sort(entries,Comparator.comparing(File::getName));Originals found=null;int candidates=0;
  for(File entry:entries){
   if(!entry.getName().matches("recovery-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))continue;
   if(++candidates>64)throw new IOException("GENERAL_EMPTY_PRIOR_ATTEMPT_BOUND");
   File dir=MobiMindPrivateFiles.directory(entry,false),path=new File(dir,"cleanup-request.json");
   if(!MobiMindPrivateFiles.exists(path))continue;
   MobiMindPrivateFiles.Read record=MobiMindPrivateFiles.read(path,32768,true);
   if(!expectedRecordSha.equals(GeneralAppContract.sha(record.bytes)))continue;
   if(found!=null)throw new IOException("GENERAL_EMPTY_PRIOR_RECORD_NOT_UNIQUE");
   found=new Originals(record,MobiMindPrivateFiles.read(new File(dir,"cleanup-attempt.json"),BrokerProtocol.MAX_RESPONSE+32768,true),entry.getName());
  }
  if(found==null)throw new IOException("GENERAL_EMPTY_PRIOR_RECORD_MISSING");return found;
 }
 static void once(Context context,QualificationScopeConfig.FilesRoot root,File task,File attempt,
    GeneralAppSession.RecoveryPermit permit,MobiMindPrivateFiles.Read originalClaim,JSONObject claim)throws Exception{
  GeneralAppContract.Lease lease=permit.lease;
  JSONObject report=new JSONObject().put("schema","hepta.general-app-empty-finalizer-client.v1").put("task_id",lease.task)
   .put("generation",lease.generation).put("journal_sha256",lease.journalSha256).put("root_peer_authenticated",false)
   .put("claim_written",false).put("request_bytes_attempted",false).put("reply_identity_verified",false)
   .put("broker_reported_resources_absent",false).put("request_replayed",false).put("original_result_rewritten",false)
   .put("independent_current_absence_still_required",true).put("journal_retired",false);
  MobiMindPrivateFiles.Read key=null;byte[] bytes=null;AtomicBoolean done=new AtomicBoolean();
  try{
   if(Looper.myLooper()==Looper.getMainLooper()||permit.completed!=null)throw new IOException("GENERAL_EMPTY_ORDINARY_RECOVERY_WORKER_REQUIRED");
   permit.requireCurrent(context);root.unchanged(context);
   if(!GeneralAppEmptyFinalization.available(lease)){report.put("status","original_broker_did_not_advertise_capability");return;}
   if(Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT)!=lease.boot)throw new IOException("GENERAL_EMPTY_BOOT_CHANGED");
   String priorId=GeneralAppContract.string(claim,"request_id"),priorSha=GeneralAppContract.sha(originalClaim.bytes);
   File oncePath=new File(task,"retained-empty-finalizer.claim.agent.v1.json");
   if(MobiMindPrivateFiles.exists(oncePath)){
    JSONObject spent=GeneralAppContract.object(MobiMindPrivateFiles.read(oncePath,8192,true).bytes);
    GeneralAppEmptyFinalization.requireClaim(spent,lease,priorId,priorSha);
    report.put("status","prior_empty_finalizer_claim_preserved").put("consumed_request_id",spent.getString("request_id"));return;
   }
   Originals originals=originals(task,GeneralAppContract.string(claim,"request_record_sha256"));
   GeneralAppEmptyFinalization.Prior prior=GeneralAppEmptyFinalization.bind(lease,originalClaim.bytes,originals.record.bytes,originals.receipt.bytes,SystemClock.elapsedRealtime());
   report.put("originals",prior.evidence()).put("prior_attempt_directory",originals.directory);
   key=MobiMindPrivateFiles.read(new File(task,"cleanup.key"),64,true);String nonce=new String(key.bytes,StandardCharsets.US_ASCII);
   String id=UUID.randomUUID().toString();long began=SystemClock.elapsedRealtime();
   bytes=GeneralAppEmptyFinalization.request(lease,prior,nonce,id,began);
   BrokerProtocol.RetainedEmptyDisplayRequest request=BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes);
   final long deadline=request.deadline;
   JSONObject requestRecord=new JSONObject().put("schema","hepta.general-app-empty-finalizer-request.v1")
    .put("request",new JSONObject(request.evidence())).put("request_sha256",GeneralAppContract.sha(bytes))
    .put("journal_sha256",lease.journalSha256).put("originals",prior.evidence()).put("secret_archived",false);
   byte[] record=requestRecord.toString().getBytes(StandardCharsets.UTF_8);
   MobiMindPrivateFiles.writeNew(new File(attempt,"empty-finalizer-request.json"),record);MobiMindPrivateFiles.syncDirectory(attempt);
   report.put("request_id",id).put("prior_request_id",priorId).put("request_record_sha256",GeneralAppContract.sha(record))
    .put("started_elapsed_ms",began).put("deadline_elapsed_ms",deadline);
   try(LocalSocket socket=new LocalSocket()){
    Thread closer=new Thread(()->{
     while(!done.get()&&SystemClock.elapsedRealtime()<deadline)try{Thread.sleep(Math.max(1,Math.min(50,deadline-SystemClock.elapsedRealtime())));}
      catch(InterruptedException stopped){Thread.currentThread().interrupt();break;}
     if(!done.get())try{socket.close();}catch(IOException ignored){}
    },"hepta-general-empty-finalizer-deadline");closer.setDaemon(true);closer.start();
    socket.connect(new LocalSocketAddress(BrokerProtocol.retainedCleanupSocket(lease.generation),LocalSocketAddress.Namespace.ABSTRACT));
    Credentials peer=socket.getPeerCredentials();
    if(peer==null||peer.getUid()!=0||peer.getPid()!=prior.peerPid)throw new IOException("GENERAL_EMPTY_ORIGINAL_ROOT_PEER_CHANGED");
    report.put("root_peer_authenticated",true).put("peer_pid",peer.getPid());
    permit.requireCurrent(context);root.unchanged(context);originalClaim.unchangedPath();originals.unchanged();key.unchangedPath();
    if(Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT)!=lease.boot)throw new IOException("GENERAL_EMPTY_BOOT_CHANGED");
    lease.requireExpired(lease.boot,SystemClock.elapsedRealtime());timeout(socket,deadline);
    JSONObject once=GeneralAppEmptyFinalization.claim(lease,prior,id,GeneralAppContract.sha(record));
    MobiMindPrivateFiles.writeNew(oncePath,once.toString().getBytes(StandardCharsets.UTF_8));MobiMindPrivateFiles.syncDirectory(task);
    report.put("claim_written",true);
    timeout(socket,deadline);report.put("request_bytes_attempted",true);BrokerProtocol.writeFrame(socket.getOutputStream(),bytes);
    timeout(socket,deadline);DataInputStream input=new DataInputStream(socket.getInputStream());int size=input.readInt();
    if(size<=0||size>BrokerProtocol.MAX_RESPONSE)throw new IOException("GENERAL_EMPTY_REPLY_SIZE");
    byte[] reply=new byte[size];input.readFully(reply);timeout(socket,deadline);
    MobiMindPrivateFiles.writeNew(new File(attempt,"empty-finalizer-reply.json"),reply);
    JSONObject value=GeneralAppContract.object(reply);
    boolean absent=GeneralAppEmptyFinalization.requireReply(value,request,lease,prior,SystemClock.elapsedRealtime());
    report.put("reply_identity_verified",true).put("broker_reported_resources_absent",absent)
     .put("reply_sha256",GeneralAppContract.sha(reply)).put("status",absent?"broker_resource_release_reported":"original_broker_refused")
     .put("broker_failure",value.get("failure"));
   }
  }catch(GeneralAppEmptyFinalization.NotApplicable inactive){
   // No key, claim, socket or effect follows this strictly identified prior
   // domain. GeneralAppRecoveryClient still runs its independent current census.
   report.put("status","not_applicable_prior_live_only").put("failure",inactive.getMessage()).put("prior_attempt_domain",inactive.evidence());
  }catch(Exception failure){report.put("status","unconfirmed").put("failure",failure.getMessage()==null?failure.getClass().getName():failure.getMessage());}
  finally{
   done.set(true);if(bytes!=null)Arrays.fill(bytes,(byte)0);if(key!=null)Arrays.fill(key.bytes,(byte)0);
   report.put("finished_elapsed_ms",SystemClock.elapsedRealtime());root.unchanged(context);
   MobiMindPrivateFiles.writeNew(new File(attempt,"empty-finalizer-attempt.json"),report.toString().getBytes(StandardCharsets.UTF_8));
   MobiMindPrivateFiles.syncDirectory(attempt);
  }
 }
 private static void timeout(LocalSocket socket,long deadline)throws Exception{
  long left=deadline-SystemClock.elapsedRealtime();if(left<=0)throw new IOException("GENERAL_EMPTY_REQUEST_DEADLINE");
  socket.setSoTimeout((int)Math.min(Integer.MAX_VALUE,left));
 }
}
