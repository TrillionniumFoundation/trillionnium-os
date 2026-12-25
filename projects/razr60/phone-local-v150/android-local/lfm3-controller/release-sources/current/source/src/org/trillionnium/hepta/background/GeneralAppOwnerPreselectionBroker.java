package org.trillionnium.hepta.background;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.net.Credentials;
import android.os.Looper;
import android.os.SystemClock;
import java.io.*;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import org.json.JSONObject;
/** Target-unbound entry in the SAME eventual BackgroundDisplayBroker process.
 * It performs authenticated reads only; no organizer, VD or effect is available. */
final class GeneralAppOwnerPreselectionBroker {
 interface PeerSource {int[] read()throws Exception;}
 interface TaskSource {PublicPermissionControllerUi.Task read(long deadline)throws Exception;}
 static final class Commit {
  final GeneralAppOwnerPreselectionProtocol.Start start;
  final BrokerProtocol.Config config;
  final PublicPermissionControllerUi.TargetUnbound owner;
  private Commit(GeneralAppOwnerPreselectionProtocol.Start start,BrokerProtocol.Config config,PublicPermissionControllerUi.TargetUnbound owner){
   this.start=start;this.config=config;this.owner=owner;
  }
 }
 static final class Prepared {
  final Commit commit;final Context system;private final LocalSocket peer;
  private final AtomicBoolean closed=new AtomicBoolean(),monitorStarted=new AtomicBoolean();
  private Thread monitor;
  private Prepared(Commit commit,Context system,LocalSocket peer){this.commit=commit;this.system=system;this.peer=peer;}
  void monitor(Runnable retire)throws Exception{
   need(retire!=null&&monitorStarted.compareAndSet(false,true)&&!closed.get(),"OWNER_PRESELECTION_MONITOR_ONCE");
   peer.setSoTimeout(0);
   monitor=new Thread(()->{
    String reason="ERROR";
    try{
     String line=GeneralAppOwnerPreselectionProtocol.readFrame(peer.getInputStream());
     need(("retire:"+commit.start.sha256).equals(line),"OWNER_PRESELECTION_RETIRE_REQUEST");
     reason="STOP";
    }catch(EOFException eof){reason="EOF";}catch(Exception failure){reason="ERROR";}
    if(!closed.get()){
     commit.owner.retire(reason,SystemClock.elapsedRealtime());
     retire.run();
    }
   },"hepta-preselection-original-owner");
   monitor.setDaemon(true);monitor.start();
  }
  void close(){
   closed.set(true);GeneralAppOwnerPreselectionBroker.close(peer);
  }
 }
 private GeneralAppOwnerPreselectionBroker(){}
 private static void need(boolean ok,String code)throws IOException{if(!ok)throw new IOException(code);}
 private static void current(GeneralAppOwnerPreselectionProtocol.Start start,LongSupplier clock,BooleanSupplier cancelled)throws IOException{
  need(!cancelled.getAsBoolean()&&clock.getAsLong()<start.context.preparationDeadline,"OWNER_PRESELECTION_EXPIRED_OR_CANCELLED");
 }
 /** Production exchange; HOST supplies only clock/stream/framework-read ports.
  * The capability is still created by the real PublicPermissionControllerUi methods. */
 static Commit exchange(GeneralAppOwnerPreselectionProtocol.Start start,int rootUid,InputStream in,OutputStream out,
    PeerSource peers,TaskSource tasks,LongSupplier clock,BooleanSupplier cancelled,Runnable bound)throws Exception{
  PublicPermissionControllerUi.TargetUnbound owner=null;boolean delivered=false;
  try{
   current(start,clock,cancelled);
   need(("bind:"+start.wire).equals(GeneralAppOwnerPreselectionProtocol.readFrame(in)),"OWNER_PRESELECTION_BIND_REQUEST");
   int[] peer=peers.read();need(peer!=null&&peer.length==2,"OWNER_PRESELECTION_PEER_MISSING");
   PublicPermissionControllerUi.Task actual=tasks.read(Math.min(start.bindDeadline(),start.context.preparationDeadline));
   current(start,clock,cancelled);
   owner=PublicPermissionControllerUi.bindBeforeTarget(start.context,start.locator,rootUid,peer[0],peer[1],actual,clock.getAsLong());
   bound.run();
   GeneralAppOwnerPreselectionProtocol.writeFrame(out,GeneralAppOwnerPreselectionProtocol.jsonObject(owner.evidence()).toString());
   String target=GeneralAppOwnerPreselectionProtocol.readFrame(in);
   current(start,clock,cancelled);need(target.startsWith("target:"),"OWNER_PRESELECTION_TARGET_REQUEST");
   BrokerProtocol.Config config=BrokerProtocol.Config.parse(GeneralAppOwnerPreselectionProtocol.decodeConfig(target.substring(7)));
   peer=peers.read();need(peer!=null&&peer.length==2,"OWNER_PRESELECTION_PEER_MISSING");
   actual=tasks.read(start.context.preparationDeadline);current(start,clock,cancelled);
   owner.commitTarget(config,peer[0],peer[1],actual,clock.getAsLong());
   GeneralAppOwnerPreselectionProtocol.writeFrame(out,GeneralAppOwnerPreselectionProtocol.jsonObject(owner.evidence()).toString());
   need(("transfer:"+start.sha256+":"+config.publicOwnGroupScope.sha256).equals(GeneralAppOwnerPreselectionProtocol.readFrame(in)),
      "OWNER_PRESELECTION_TRANSFER_REQUEST");
   current(start,clock,cancelled);peer=peers.read();need(peer!=null&&peer.length==2,"OWNER_PRESELECTION_PEER_MISSING");
   actual=tasks.read(start.context.preparationDeadline);current(start,clock,cancelled);
   owner.requireTargetCurrent(config,peer[0],peer[1],actual,clock.getAsLong());
   GeneralAppOwnerPreselectionProtocol.writeFrame(out,"transferred:"+start.sha256+":"+config.publicOwnGroupScope.sha256);
   current(start,clock,cancelled);delivered=true;return new Commit(start,config,owner);
  }catch(EOFException eof){if(owner!=null)owner.retire("EOF",clock.getAsLong());throw eof;}
  finally{if(!delivered&&owner!=null)owner.retire(cancelled.getAsBoolean()||clock.getAsLong()>=start.context.preparationDeadline?"DEADLINE":"ERROR",clock.getAsLong());}
 }
 static Prepared await(String wire)throws Exception{
  final GeneralAppOwnerPreselectionProtocol.Start start=GeneralAppOwnerPreselectionProtocol.parseStart(wire);
  need(android.os.Process.myUid()==0,"OWNER_PRESELECTION_ROOT_REQUIRED");
  need(SystemClock.elapsedRealtime()<start.bindDeadline(),"OWNER_PRESELECTION_INITIAL_EXPIRED");
  final AtomicReference<LocalSocket> accepted=new AtomicReference<LocalSocket>();
  final AtomicReference<LocalServerSocket> listener=new AtomicReference<LocalServerSocket>();
  final AtomicBoolean bound=new AtomicBoolean();
  final ProfileRecoveryBootCount bootCount=new ProfileRecoveryBootCount(SystemClock::elapsedRealtime);
  final GeneralAppOwnerPreselectionProtocol.StartupTransfer phase=new GeneralAppOwnerPreselectionProtocol.StartupTransfer(start);
  Thread watchdog=new Thread(()->{
   while(phase.pending()){
    if(phase.expire(SystemClock.elapsedRealtime(),bound.get())){
     bootCount.abortForDeadline();
     close(accepted.get());LocalServerSocket server=listener.get();if(server!=null)try{server.close();}catch(IOException ignored){}
     // No VD/organizer/launch exists on this CAS-owned side. A blocked framework
     // call or accept cannot retain an unbounded root process after its deadline.
     try{Thread.sleep(500);}catch(InterruptedException completed){return;}
     if(phase.expired())Runtime.getRuntime().halt(70);
     return;
    }
    try{Thread.sleep(20);}catch(InterruptedException stopped){return;}
   }
  },"hepta-preselection-original-deadline");
  watchdog.setDaemon(true);watchdog.start();
  Commit commit=null;
  try{
   if(Looper.getMainLooper()==null)Looper.prepareMainLooper();
   Object thread=Class.forName("android.app.ActivityThread").getMethod("systemMain").invoke(null);
   final Context system=(Context)thread.getClass().getMethod("getSystemContext").invoke(thread);
   final Context shell=system.createPackageContext("com.android.shell",0);
   final DisplayManager displays=(DisplayManager)shell.getSystemService(Context.DISPLAY_SERVICE);
   final Object tasks=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
   need(phase.pending()&&displays!=null&&tasks!=null,"OWNER_PRESELECTION_FRAMEWORK_OR_BOOT");
   // The standalone root process has no registered IApplicationThread for ContentResolver.
   // Reuse the bounded, owned SettingsService command and the original bind deadline.
   PublicOwnGroupBootIdentity.requireCurrent(bootCount,start.context.bootCount,
    SystemClock.elapsedRealtime(),start.bindDeadline());
   final LocalServerSocket server=new LocalServerSocket(start.socketName);listener.set(server);
   need(phase.pending(),"OWNER_PRESELECTION_INITIAL_EXPIRED");
   final LocalSocket socket=server.accept();accepted.set(socket);
   need(phase.pending(),"OWNER_PRESELECTION_INITIAL_EXPIRED");
   socket.setSoTimeout((int)Math.max(1,Math.min(Integer.MAX_VALUE,start.context.preparationDeadline-SystemClock.elapsedRealtime())));
   commit=exchange(start,android.os.Process.myUid(),socket.getInputStream(),socket.getOutputStream(),
    ()->{Credentials c=socket.getPeerCredentials();return c==null?null:new int[]{c.getUid(),c.getPid()};},
    deadline->BackgroundTaskOrganizer.readOnlyControllerTask(tasks,displays,start.locator.task,start.locator.display,()->deadline),
    SystemClock::elapsedRealtime,phase::expired,()->bound.set(true));
   phase.transfer(SystemClock.elapsedRealtime());
   return new Prepared(commit,system,accepted.get());
  }finally{
   phase.abort();if(!phase.transferred())close(accepted.get());
   LocalServerSocket server=listener.get();if(server!=null)try{server.close();}catch(IOException ignored){}
   watchdog.interrupt();watchdog.join(1000);
   if(commit!=null&&!phase.transferred())commit.owner.retire(phase.expired()?"DEADLINE":"ERROR",SystemClock.elapsedRealtime());
  }
 }
 private static void close(LocalSocket socket){if(socket!=null)try{socket.close();}catch(IOException ignored){}}
}
