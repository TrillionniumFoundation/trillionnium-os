package org.trillionnium.hepta.local;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.net.Credentials;
import android.os.SystemClock;
import android.provider.Settings;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.*;
/** One captured Run's authenticated preselection process. It cannot create a VD,
 * launch a target or send an action. The same Process is later adopted by the
 * original GeneralAppResource, which retains its complete lifecycle. */
final class GeneralAppOwnerPreselection {
 final GeneralAppSession.Run run;
 final GeneralAppPermissionPreparation.Start original;
 final GeneralAppOwnerPreselectionProtocol.Start start;
 final String generation;final int boot;
 private final LocalProbeApplication app;private final File directory;
 private final GeneralAppOwnerPreselectionProtocol.AppTransfer gate;
 private final Object lock=new Object();
 private volatile Process process;private volatile LocalSocket socket;
 private volatile boolean spawnAttempted,spawnFinished,drainStarted,drainFinished,exitObserved;
 private volatile Integer exitCode;private volatile String drainFailure;
 private volatile GeneralAppResource adopted;
 private volatile int rootPid=-1;
 private Thread drain;
 private final GeneralAppResource.BrokerOutput output=new GeneralAppResource.BrokerOutput();
 private Map<String,Object> boundProof,committedProof;private BrokerProtocol.Config selectedConfig;
 private boolean resultWritten;private volatile boolean transferAcknowledged;
 GeneralAppOwnerPreselection(LocalProbeApplication app,GeneralAppSession.Run run,
       GeneralAppPermissionPreparation.Start original,File directory)throws Exception{
  if(app==null||run==null||original==null||directory==null||!directory.isDirectory())
   throw new IllegalStateException("OWNER_PRESELECTION_ORIGINAL_RUN_REQUIRED");
  this.app=app;this.run=run;this.original=original;this.directory=directory;
  generation=UUID.randomUUID().toString();boot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT);
  start=original.claimBeforeTarget(run,generation,boot);
  gate=new GeneralAppOwnerPreselectionProtocol.AppTransfer(run,start);
 }
 private static void need(boolean ok,String code){if(!ok)throw new IllegalStateException(code);}
 private void current(){
  run.requireCurrent();original.requireBound(run);gate.require(run,SystemClock.elapsedRealtime());
  need(run.permissionStart==original&&!run.cancelled(),"OWNER_PRESELECTION_RUN_RETIRED");
 }
 void begin()throws Exception{
  run.requireCurrent();original.requireBound(run);gate.begin(run,SystemClock.elapsedRealtime());
  write("OWNER-PRESELECTION-REQUEST.json",new JSONObject().put("schema","hepta.general-owner-preselection-app-request.v1")
   .put("task_id",run.task).put("start_wire",start.wire).put("start_sha256",start.sha256)
   .put("preparation_created_elapsed_ms",run.preparationCreated).put("preparation_deadline_elapsed_ms",run.preparationDeadline)
   .put("same_captured_start_attempt",true).put("selected_target",JSONObject.NULL).put("input_authority",false));
  try{
   File apk=new File(app.getApplicationInfo().sourceDir).getCanonicalFile();need(apk.isFile(),"OWNER_PRESELECTION_INSTALLED_APK");
   String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.BackgroundDisplayBroker "
    +GeneralAppOwnerPreselectionProtocol.MODE+" "+quote(start.wire);
   current();spawnAttempted=true;
   try{process=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();}
   finally{spawnFinished=true;if(gate.phase()==GeneralAppOwnerPreselectionProtocol.AppTransfer.Phase.RETIRED)startDrain();}
   current();
   long until=Math.min(start.bindDeadline(),SystemClock.elapsedRealtime()+4500);
   while(true){
    current();LocalSocket next=new LocalSocket();
    synchronized(lock){if(gate.phase()==GeneralAppOwnerPreselectionProtocol.AppTransfer.Phase.RETIRED){next.close();throw new IOException("OWNER_PRESELECTION_CANCELLED");}socket=next;}
    try{next.connect(new LocalSocketAddress(start.socketName,LocalSocketAddress.Namespace.ABSTRACT));break;}
    catch(IOException noConnection){
     synchronized(lock){if(socket==next)socket=null;}try{next.close();}catch(IOException ignored){}
     current();if(SystemClock.elapsedRealtime()>=until)throw noConnection;Thread.sleep(50);
    }
   }
   requireRootPeer(true);setTimeout(start.bindDeadline());
   GeneralAppOwnerPreselectionProtocol.writeFrame(socket.getOutputStream(),"bind:"+start.wire);
   Map<String,Object> proof=readProof();requireRootPeer(false);
   boundProof=start.requireEvidence(proof,null,null,SystemClock.elapsedRealtime());
   gate.bound(run,SystemClock.elapsedRealtime());current();
   write("OWNER-PRESELECTION-BOUND.json",receipt("hepta.general-owner-preselection-app-bound.v1",boundProof));
  }catch(Exception|Error failed){retire();throw failed;}
 }
 boolean authenticated(){return boundProof!=null;}
 boolean pending(){return boundProof!=null&&gate.phase()!=GeneralAppOwnerPreselectionProtocol.AppTransfer.Phase.RETIRED;}
 void abandonTarget()throws Exception{
  retire();long deadline=Math.min(run.preparationDeadline,SystemClock.elapsedRealtime()+5000);
  while(!drained()&&SystemClock.elapsedRealtime()<deadline)Thread.sleep(25);
  need(drained(),"OWNER_PRESELECTION_PRIOR_PROCESS_NOT_DRAINED");
 }
 void requirePending(){
  gate.require(run,SystemClock.elapsedRealtime());original.requireBound(run);
  need(process!=null&&alive(process)&&boundProof!=null,"OWNER_PRESELECTION_PROCESS_UNAVAILABLE");
 }
 Process adopt(GeneralAppResource resource){
  current();
  synchronized(lock){
   need(adopted==null&&!drainStarted&&resource!=null&&resource.owner==run&&run.resource==resource
      &&resource.task.equals(run.task)&&resource.generation.equals(generation)&&resource.boot==boot
      &&gate.phase()==GeneralAppOwnerPreselectionProtocol.AppTransfer.Phase.BOUND
      &&process!=null&&alive(process),"OWNER_PRESELECTION_ADOPTION_CHANGED");
   adopted=resource;return process;
  }
 }
 void transfer(GeneralAppResource resource,String[] args)throws Exception{
  try{
   current();need(adopted==resource&&resource.owner==run,"OWNER_PRESELECTION_RESOURCE_CHANGED");
   gate.commit(run,SystemClock.elapsedRealtime());
   BrokerProtocol.Config config=BrokerProtocol.Config.parse(args);
   resource.scope.requireConfig(config.ownerUid,config.generation,config.expiresElapsedMs,config.profileTarget);
   need(config.generalAppLease&&config.ownerUid==start.context.appUid&&config.generation.equals(generation)
      &&config.profileTarget!=null&&config.profileTarget.same(resource.target()),"OWNER_PRESELECTION_CONFIG_CHANGED");
   selectedConfig=config;requireRootPeer(false);setTimeout(start.context.preparationDeadline);
   GeneralAppOwnerPreselectionProtocol.writeFrame(socket.getOutputStream(),"target:"+GeneralAppOwnerPreselectionProtocol.encodeConfig(args));
   committedProof=start.requireEvidence(readProof(),config,boundProof,SystemClock.elapsedRealtime());requireRootPeer(false);current();
   write("OWNER-PRESELECTION-COMMITTED.json",receipt("hepta.general-owner-preselection-app-target.v1",committedProof));
   GeneralAppOwnerPreselectionProtocol.writeFrame(socket.getOutputStream(),"transfer:"+start.sha256+":"+resource.scope.sha256);
   String reply=GeneralAppOwnerPreselectionProtocol.readFrame(socket.getInputStream());requireRootPeer(false);
   need(reply.equals("transferred:"+start.sha256+":"+resource.scope.sha256),"OWNER_PRESELECTION_TRANSFER_REPLY");
   synchronized(lock){gate.transferred(run,SystemClock.elapsedRealtime());transferAcknowledged=true;}current();
   write("OWNER-PRESELECTION-TRANSFERRED.json",receipt("hepta.general-owner-preselection-app-transferred.v1",committedProof)
    .put("target_sha256",resource.target().sha256).put("scope_sha256",resource.scope.sha256)
    .put("original_resource_adopted_same_process",true).put("created_display",false).put("launched_app",false));
   // Keep this authenticated connection alive. Stop/EOF retires only this same
   // broker scope through its original cleanup path, including during startup.
  }catch(Exception|Error failed){retire();throw failed;}
 }
 JSONObject requireRuntime(JSONObject proof,GeneralAppResource resource,String permissionId,long permissionDeadline)throws Exception{
  current();need(adopted==resource&&resource.owner==run&&selectedConfig!=null
    &&(gate.phase()==GeneralAppOwnerPreselectionProtocol.AppTransfer.Phase.TRANSFERRED
       ||gate.phase()==GeneralAppOwnerPreselectionProtocol.AppTransfer.Phase.RUNTIME),"OWNER_PRESELECTION_RUNTIME_ADOPTION");
  start.requireRuntimeEvidence(GeneralAppOwnerPreselectionProtocol.objectMap(proof),selectedConfig,boundProof,committedProof,
    resource.display,permissionId,permissionDeadline,SystemClock.elapsedRealtime());
  if(gate.phase()==GeneralAppOwnerPreselectionProtocol.AppTransfer.Phase.TRANSFERRED)gate.runtime(run,SystemClock.elapsedRealtime());
  return new JSONObject(proof.toString());
 }
 private void requireRootPeer(boolean initial)throws IOException{
  LocalSocket live=socket;need(live!=null,"OWNER_PRESELECTION_SOCKET_MISSING");
  Credentials peer=live.getPeerCredentials();
  need(peer!=null&&peer.getUid()==0&&peer.getPid()>0&&(initial?rootPid==-1:rootPid==peer.getPid()),"OWNER_PRESELECTION_ROOT_PEER_CHANGED");
  if(initial)rootPid=peer.getPid();
 }
 private void setTimeout(long deadline)throws IOException{
  long left=deadline-SystemClock.elapsedRealtime();need(left>0,"OWNER_PRESELECTION_EXPIRED");
  socket.setSoTimeout((int)Math.min(10000,left));
 }
 private Map<String,Object> readProof()throws Exception{
  return GeneralAppOwnerPreselectionProtocol.objectMap(new JSONObject(GeneralAppOwnerPreselectionProtocol.readFrame(socket.getInputStream())));
 }
 private JSONObject receipt(String schema,Map<String,Object> proof)throws Exception{
  return new JSONObject().put("schema",schema).put("task_id",run.task).put("generation",generation)
   .put("original_start_sha256",start.sha256).put("actual_root_peer_uid",0).put("actual_root_peer_pid",rootPid)
   .put("root_observation",GeneralAppOwnerPreselectionProtocol.jsonObject(proof)).put("received_elapsed_ms",SystemClock.elapsedRealtime())
   .put("serialized_evidence_is_authority",false).put("business_success_claimed",false);
 }
 void retire(){
  LocalSocket live=null;
  synchronized(lock){
   gate.retire(run);
   // Transferred scopes keep the original authenticated resource close reply.
   if(adopted==null||!transferAcknowledged){live=socket;socket=null;}
  }
  if(live!=null)try{live.close();}catch(IOException ignored){}
  if(adopted==null)startDrain();
 }
 void closeAfterResource(GeneralAppResource resource){
  LocalSocket live;
  synchronized(lock){need(adopted==null||adopted==resource,"OWNER_PRESELECTION_CLOSE_OWNER");live=socket;socket=null;}
  if(live!=null)try{live.close();}catch(IOException ignored){}
 }
 private void startDrain(){
  synchronized(lock){
   if(adopted!=null||drainStarted||process==null)return;
   drainStarted=true;final Process child=process;
   drain=new Thread(()->{
    try{
     output.read(child);int code=child.waitFor();exitCode=code;exitObserved=true;
     GeneralAppResource.BrokerOutput.Capture capture=output.capture(null);
     MobiMindPrivateFiles.writeNew(new File(directory,"OWNER-PRESELECTION-OUTPUT.bin"),capture.bytes);
     write("OWNER-PRESELECTION-DRAIN.json",new JSONObject().put("schema","hepta.general-owner-preselection-drain.v1")
      .put("task_id",run.task).put("generation",generation).put("process_exit_observed",true).put("exit_code",code)
      .put("output_complete",capture.complete()).put("output_ended",capture.eof).put("output_overflow",capture.overflow)
      .put("output_failed",capture.failed).put("output_bytes",capture.bytes.length).put("output_sha256",GeneralAppContract.sha(capture.bytes))
      .put("root_scope_adopted",false).put("created_display",false).put("input_performed",false));
     drainFinished=capture.complete();
    }catch(Throwable failed){drainFailure=failed.toString();}
   },"general-owner-preselection-drain");drain.setDaemon(true);drain.start();
  }
 }
 boolean drained(){
  if(adopted!=null)return true;
  if(!spawnAttempted)return true;
  if(spawnFinished&&process==null)return true;
  return exitObserved&&drainFinished&&drainFailure==null&&drain!=null&&!drain.isAlive();
 }
 synchronized void writeResult()throws Exception{
  if(resultWritten)return;
  write("OWNER-PRESELECTION-RESULT.json",new JSONObject().put("schema","hepta.general-owner-preselection-app-result.v1")
   .put("task_id",run.task).put("generation",generation).put("phase",gate.phase().name())
   .put("spawn_attempted",spawnAttempted).put("spawn_finished",spawnFinished).put("root_scope_adopted",adopted!=null)
   .put("process_exit_observed",exitObserved).put("exit_code",exitCode==null?JSONObject.NULL:exitCode)
   .put("output_drain_error",drainFailure==null?JSONObject.NULL:drainFailure)
   .put("unadopted_process_drained",adopted==null&&drained()).put("cleanup_delegated_to_original_resource",adopted!=null)
   .put("preselection_created_display",false).put("preselection_launched_app",false).put("preselection_input_performed",false)
   .put("business_success_claimed",false));resultWritten=true;
 }
 private void write(String name,JSONObject value)throws Exception{
  MobiMindPrivateFiles.writeNew(new File(directory,name),value.toString().getBytes(StandardCharsets.UTF_8));
 }
 private static boolean alive(Process process){try{process.exitValue();return false;}catch(IllegalThreadStateException alive){return true;}}
 private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
}
