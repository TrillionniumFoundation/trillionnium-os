package org.trillionnium.hepta.local;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import org.trillionnium.hepta.mobi048.StrictJson;
/** Produces real production-validated terminal and ACK fixture bytes for the storage handoff. */
public final class Qwen4HandoffAuthorityFixtures {
 public static void main(String[]args)throws Exception{
  File dir=new File(args[0]);if(!dir.mkdir())throw new IllegalStateException("new authority fixture directory");
  Map<String,Object> terminal=Qwen4AppSessionContractTest.terminal();
  if(!Qwen4AppSessionContract.cleanTerminal(terminal,10481))throw new AssertionError("actual terminal validator");
  byte[] t=StrictJson.write(terminal).getBytes(StandardCharsets.UTF_8);
  Files.write(new File(dir,"terminal.json").toPath(),t);
  Qwen4RecoveryQualificationTest.Memory store=new Qwen4RecoveryQualificationTest.Memory();
  Qwen4RecoveryQualificationTest.Outcome out=Qwen4RecoveryQualificationTest.recover(store,-1);
  Qwen4RecoveryContract.idle(out.idle,10481,out.proof);
  RecoveryJournalTransaction.verifyReady(store,10481,Qwen4RecoveryQualificationTest.TX,store.read(RecoveryJournalTransaction.ACTIVE));
  byte[] a=StrictJson.write(out.idle).getBytes(StandardCharsets.UTF_8);
  Files.write(new File(dir,"ack-idle.json").toPath(),a);
  System.out.println("{\"passed\":true,\"actual_terminal_validator\":true,\"actual_ACK_transaction_and_READY_validator\":true,\"Android_execution\":false}");
 }
}
