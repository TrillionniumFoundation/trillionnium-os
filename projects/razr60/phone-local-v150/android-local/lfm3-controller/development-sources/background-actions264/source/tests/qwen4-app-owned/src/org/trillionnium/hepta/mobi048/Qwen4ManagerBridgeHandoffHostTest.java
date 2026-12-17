package org.trillionnium.hepta.mobi048;
import java.io.File;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Exercises the actual preservation producer then the exact Bridge.prepare storage consumer. */
public final class Qwen4ManagerBridgeHandoffHostTest {
 static int checks;static File root,authorities;
 static final String ID="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",OTHER="cccccccccccccccccccccccccccccccc";
 static final Qwen4Files.Guard LIVE=s->{};
 interface Work{void run()throws Exception;}
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static void reject(String why,Work w)throws Exception{checks++;try{w.run();}catch(Exception expected){return;}throw new AssertionError("accepted "+why);}
 static final class F {
  final File files,run,journal;final Qwen4Files.Scope scope;
  Qwen4SidecarTransaction.PriorJournal proof;
  F(String name,byte[] old)throws Exception{this(name,old,new HostNioFileOps(),LIVE);}
  F(String name,byte[] old,HostNioFileOps ops,Qwen4Files.Guard guard)throws Exception{
   files=Files.createTempDirectory(root.toPath(),name+"-").toFile();Qwen4FileComponentsHostTest.chmod(files,"rwx------");
   scope=Qwen4Files.Scope.fixture(ops,files);scope.makeDirectory(scope.path("mobi048-qwen4-app-owned"));run=scope.session(ID);scope.makeDirectory(run);
   journal=scope.path("mobi048-qwen4-app-session.json");
   Qwen4Files.Snapshot before=null;
   if(old!=null){Qwen4FileComponentsHostTest.raw(journal,old);before=Qwen4Files.read(scope,journal,65536,LIVE);}
   proof=Qwen4SidecarTransaction.preservePriorJournal(scope,ID,before,guard);
  }
  File record(){return new File(run,"prior-global-journal-preservation.json");}
  File copy(){return new File(run,"prior-global-journal.bin");}
  void gate()throws Exception{Qwen4AppOwnedBridgeMain.requirePreservedSession(proof,ID,run);}
  void publishPending()throws Exception{
   proof.verifyBeforeReplacement();
   Qwen4FileComponentsHostTest.raw(journal,("{\"request_id\":\""+ID+"\",\"phase\":\"pending\"}").getBytes(StandardCharsets.UTF_8));
  }
 }
 static void routes()throws Exception{
  for(String kind:Arrays.asList("absence","terminal","ack-idle")){
   byte[] old=kind.equals("absence")?null:Files.readAllBytes(new File(authorities,kind+".json").toPath());
   F f=new F(kind,old);f.proof.verifyBeforeReplacement();f.gate();
   check(f.run.list().length==(old==null?1:2),"only exact preservation members for "+kind);
   check(f.run.list().length>0,"regression fixture exposes old unconditional empty-directory rejection for "+kind);
   f.publishPending();f.gate();
   check(true,"actual consumer accepts same preserved proof after legitimate pending publication for "+kind);
   if(old==null)check(!f.copy().exists(),"absence never fabricates old original");
   else check(Arrays.equals(old,Files.readAllBytes(f.copy().toPath())),"exact original survives pending publication for "+kind);
   reject("old global source is no longer old after pending",f.proof::verifyBeforeReplacement);
  }
 }
 static void negatives()throws Exception{
  byte[] old=Files.readAllBytes(new File(authorities,"terminal.json").toPath());
  F missing=new F("missing-token",null);
  reject("missing actual preservation capability",()->Qwen4AppOwnedBridgeMain.requirePreservedSession(null,ID,missing.run));
  reject("another nonce cannot reuse preservation",()->Qwen4AppOwnedBridgeMain.requirePreservedSession(missing.proof,OTHER,missing.run));
  missing.scope.makeDirectory(missing.scope.session(OTHER));
  reject("another private run cannot reuse preservation",()->Qwen4AppOwnedBridgeMain.requirePreservedSession(missing.proof,ID,missing.scope.session(OTHER)));
  F extra=new F("unknown-file",null);Qwen4FileComponentsHostTest.raw(new File(extra.run,"request.json"),new byte[]{1});
  reject("unknown file is not implicitly blessed by two-member allowlist",extra::gate);
  F dir=new F("unknown-directory",null);dir.scope.makeDirectory(new File(dir.run,"other"));
  reject("unknown directory blocks",dir::gate);
  F absentCopy=new F("fake-copy",null);Qwen4FileComponentsHostTest.raw(absentCopy.copy(),new byte[]{1});
  reject("absence proof cannot accept unexpected bin",absentCopy::gate);
  F corrupt=new F("changed-proof",old);Qwen4FileComponentsHostTest.raw(corrupt.record(),"{\"next_nonce\":\"bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb\"}".getBytes(StandardCharsets.UTF_8));
  reject("same name does not replace complete bound receipt bytes",corrupt::gate);
  F changed=new F("changed-copy",old);Qwen4FileComponentsHostTest.raw(changed.copy(),new byte[]{1});
  reject("copy bytes changed",changed::gate);
  F missingCopy=new F("missing-copy",old);Files.delete(missingCopy.copy().toPath());
  reject("known original copy disappeared",missingCopy::gate);
  F mode=new F("public-mode",old);Qwen4FileComponentsHostTest.chmod(mode.record(),"rw-rw----");
  reject("writable foreign group mode rejected",mode::gate);
  F link=new F("two-links",old);Files.createLink(new File(link.files,"extra-link.bin").toPath(),link.copy().toPath());
  reject("private input two links rejected",link::gate);
  F symbolic=new F("symlink",old);File moved=new File(symbolic.files,"moved.bin");
  Files.move(symbolic.copy().toPath(),moved.toPath());Files.createSymbolicLink(symbolic.copy().toPath(),moved.toPath());
  reject("symlink in allowed name rejected",symbolic::gate);
  final boolean[] cancel={false};F cancelled=new F("cancelled-owner",old,new HostNioFileOps(),s->{if(cancel[0])throw new java.io.IOException("actual owner guard refused");});
  cancel[0]=true;reject("lost original owner guard blocks handoff",cancelled::gate);
  final File[] inject={null};F concurrent=new F("listing-race",null,new HostNioFileOps(),s->{
   if("prior-journal-session-admission-complete".equals(s)&&inject[0]!=null)Qwen4FileComponentsHostTest.raw(new File(inject[0],"appeared.json"),new byte[]{1});
  });
  inject[0]=concurrent.run;reject("unexpected file appears during evidence verification",concurrent::gate);
  F replay=new F("replay",old);replay.gate();Qwen4FileComponentsHostTest.raw(new File(replay.run,"system.txt"),new byte[]{1});
  reject("prepare cannot be replayed on partially populated input run",replay::gate);
 }
 public static void main(String[]args)throws Exception{
  root=new File(args[0]);authorities=new File(args[1]);routes();negatives();
  System.out.println(StrictJson.write(Qwen4Files.map("passed",true,"checks",checks,"actual_preservation_producer",true,
   "actual_Bridge_prepare_storage_consumer",true,"actual_host_files",true,"Android_Context_or_App_UID_executed",false,"phone_operations",0)));
 }
}
