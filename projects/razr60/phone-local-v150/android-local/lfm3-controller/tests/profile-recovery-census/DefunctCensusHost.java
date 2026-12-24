package org.trillionnium.hepta.background;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.*;
public final class DefunctCensusHost {
 static final String G="c53435cb-9c5c-4d69-811b-2084f1800c42";
 static byte[] STAT,STATUS,CMD;
 static JSONArray cases=new JSONArray();static int assertions;
 interface Go{void run()throws Exception;}
 static byte[] b(String s){return s.getBytes(StandardCharsets.UTF_8);}
 static void yes(boolean value){assertions++;if(!value)throw new AssertionError("assertion "+assertions);}
 static void caseOf(String name,Go code)throws Exception{
  try{code.run();cases.put(new JSONObject().put("case",name).put("passed",true));}
  catch(Throwable e){cases.put(new JSONObject().put("case",name).put("passed",false).put("error",e.getClass().getName()+":"+e.getMessage()));}
 }
 static void refusal(Go code,String expected)throws Exception{
  try{code.run();throw new AssertionError("unexpected acceptance");}catch(IOException e){yes(e.getMessage()!=null&&e.getMessage().contains(expected));}
 }
 static byte[] statField(byte[] raw,int field,String value){
  String text=new String(raw,StandardCharsets.UTF_8);int k=text.lastIndexOf(')');
  String[] fields=text.substring(k+2).trim().split("\\s+");fields[field]=value;
  return b(text.substring(0,k+2)+String.join(" ",fields)+"\n");
 }
 static byte[] status(byte[] raw,String key,String value){
  String s=new String(raw,StandardCharsets.UTF_8);StringBuilder out=new StringBuilder();int count=0;
  for(String line:s.split("\n",-1))if(line.startsWith(key+":")){count++;if(value!=null)out.append(key).append(":\t").append(value).append('\n');}
    else if(!line.isEmpty())out.append(line).append('\n');
  if(count!=1)throw new AssertionError("one status key");return b(out.toString());
 }
 static final class P implements Proc {
  byte[] firstStat=STAT.clone(),lastStat=STAT.clone(),firstStatus=STATUS.clone(),lastStatus=STATUS.clone(),cmd=CMD.clone();
  int statReads,statusReads,commandReads,directoryReads,lists;
  boolean directoryChange,directoryUid,deadline;
  public long now(){return deadline?13000:1000;}
  public String[] entries(){lists++;return new String[]{"99","19970"};}
  public Directory directory(int pid){
   if(pid==19970){directoryReads++;return new Directory(directoryUid?10481:0,1,19970+(directoryChange&&directoryReads>1?1:0));}
   return new Directory(0,1,99);
  }
  public byte[] read(int pid,String leaf,int max)throws Exception{
   if(pid==19970){
    if(leaf.equals("stat"))return ((statReads++&1)==0?firstStat:lastStat).clone();
    if(leaf.equals("status"))return ((statusReads++&1)==0?firstStatus:lastStatus).clone();
    if(leaf.equals("cmdline")){commandReads++;return cmd.clone();}
   }else if(pid==99){
    if(leaf.equals("stat")){String[] f=new String[20];Arrays.fill(f,"0");f[0]="S";f[1]="1";f[17]="1";f[19]="12345";return b("99 (checker) "+String.join(" ",f)+"\n");}
    if(leaf.equals("status"))return b("Name:\tchecker\nState:\tS (sleeping)\nPid:\t99\nTgid:\t99\nPPid:\t1\nUid:\t0 0 0 0\nThreads:\t1\nKthread:\t0\nTracerPid:\t0\nFDSize:\t64\n");
    if(leaf.equals("cmdline"))return b("app_process\0org.trillionnium.hepta.background.BootstrapFailureRecoveryMain\0");
   }
   throw new IOException("port");
  }
 }
 static JSONObject ordinary(P p)throws Exception{return ProfileRecoveryProcesses.capture(p,99,10481,G,1000,13000);}
 static JSONObject business(P p)throws Exception{return ProfileRecoveryProcesses.captureBusiness(p,99,10481,G,1000,13000);}
 static JSONObject measurement(P p)throws Exception{return BootstrapPresenceHost.PresenceCensus.capture(p,99,10481,G,1000,13000,null);}
 static void checkPresent(JSONObject result)throws Exception{
  yes(result.getBoolean("complete"));yes(result.getInt("process_count")==2);
  yes(result.getInt("present_defunct_count")==1);yes(result.getJSONArray("present_defunct_pids").length()==1);
  yes(result.getJSONArray("present_defunct_pids").getInt(0)==19970);yes(!result.getBoolean("present_defunct_are_absence"));
 }
 static void rejectAll(P a,P b,P c,String reason)throws Exception{
  refusal(()->ordinary(a),reason);refusal(()->business(b),reason);refusal(()->measurement(c),reason);
 }
 public static void main(String[] args)throws Exception{
  Path dir=Paths.get(args[0]);STAT=Files.readAllBytes(dir.resolve("stat-1.raw"));STATUS=Files.readAllBytes(dir.resolve("status-1.raw"));CMD=Files.readAllBytes(dir.resolve("cmdline-1.raw"));
  if(args.length==2&&args[1].equals("--original")){
   P p=new P();refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");yes(p.commandReads==3);
   P q=new P();refusal(()->business(q),"RECOVERY_PROC_CMDLINE_UNKNOWN");yes(q.commandReads==3);
   System.out.println(new JSONObject().put("passed",true).put("cases",2).put("assertions",assertions).put("original_failure_reproduced",true));return;
  }
  for(int pair=0;pair<3;pair++){final int n=pair;
   caseOf("actual_full_pair_"+(pair+1),()->{
    byte[] s1=Files.readAllBytes(dir.resolve("stat-"+(n*2+1)+".raw")),s2=Files.readAllBytes(dir.resolve("stat-"+(n*2+2)+".raw"));
    byte[] u1=Files.readAllBytes(dir.resolve("status-"+(n*2+1)+".raw")),u2=Files.readAllBytes(dir.resolve("status-"+(n*2+2)+".raw"));
    String key=ProfileRecoveryProcesses.presentDefunct(s1,u1,CMD,s2,u2,19970);yes(key!=null&&key.startsWith("present-defunct:"));
   });
  }
  caseOf("ordinary_counts_record_as_present",()->checkPresent(ordinary(new P())));
  caseOf("business_closing_census_counts_record_as_present",()->{P p=new P();checkPresent(business(p));yes(p.lists>=2);});
  caseOf("helper_measurement_same_shared_classification",()->{JSONObject r=measurement(new P());checkPresent(r);yes(!r.getBoolean("current_absence_claimed"));yes(!r.has("old_creator_absent"));});
  for(String state:new String[]{"S","R","D","T","X"}){final String value=state;
   caseOf("non_zombie_stat_"+state,()->{P p=new P();p.firstStat=p.lastStat=statField(STAT,0,value);refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");yes(p.commandReads==3);});
  }
  caseOf("leader_zombie_live_sibling_stat",()->{P p=new P();p.firstStat=p.lastStat=statField(STAT,17,"2");refusal(()->business(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");});
  caseOf("leader_zombie_live_sibling_status",()->{P p=new P();p.firstStatus=p.lastStatus=status(STATUS,"Threads","2");refusal(()->business(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");});
  caseOf("status_not_zombie",()->{P p=new P();p.firstStatus=p.lastStatus=status(STATUS,"State","S (sleeping)");refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");});
  caseOf("pf_exiting_required",()->{P p=new P();p.firstStat=p.lastStat=statField(STAT,6,"4227336");refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");});
  for(String[] mutation:new String[][]{{"Kthread","1"},{"TracerPid","88"},{"FDSize","64"},{"PPid","1995"}}){final String key=mutation[0],value=mutation[1];
   caseOf("status_reject_"+key,()->{P p=new P();p.firstStatus=p.lastStatus=status(STATUS,key,value);refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");});
  }
  for(String key:new String[]{"Threads","Kthread","State","TracerPid","FDSize","PPid"}){final String field=key;
   caseOf("missing_"+key,()->{P p=new P();p.firstStatus=p.lastStatus=status(STATUS,field,null);refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");});
  }
  caseOf("duplicate_typed_field",()->{P p=new P();p.firstStatus=p.lastStatus=b(new String(STATUS,StandardCharsets.UTF_8)+"Threads:\t1\n");refusal(()->ordinary(p),"RECOVERY_PROC_DEFUNCT_DUPLICATE");});
  caseOf("post_read_live_sibling",()->{P p=new P();p.lastStat=statField(STAT,17,"2");refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");});
  caseOf("post_read_live_state",()->{P p=new P();p.lastStatus=status(STATUS,"State","R (running)");refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_UNKNOWN");});
  caseOf("uid_changed",()->{P p=new P();p.lastStatus=status(STATUS,"Uid","10481 10481 10481 10481");refusal(()->business(p),"RECOVERY_PROC_IDENTITY_CHANGED");});
  caseOf("start_changed",()->{P p=new P();p.lastStat=statField(STAT,19,"130842734");refusal(()->business(p),"RECOVERY_PROC_IDENTITY_CHANGED");});
  caseOf("directory_changed",()->{P p=new P();p.directoryChange=true;refusal(()->business(p),"RECOVERY_PROC_IDENTITY_CHANGED");});
  caseOf("directory_uid_mismatch",()->{P p=new P();p.directoryUid=true;refusal(()->ordinary(p),"RECOVERY_PROC_DEFUNCT_DIRECTORY_UID");});
  caseOf("status_pid_mismatch",()->{P p=new P();p.firstStatus=p.lastStatus=status(STATUS,"Pid","19971");refusal(()->ordinary(p),"RECOVERY_PROC_STATUS_PID");});
  caseOf("status_tgid_mismatch",()->{P p=new P();p.firstStatus=p.lastStatus=status(STATUS,"Tgid","19971");refusal(()->ordinary(p),"RECOVERY_PROC_STATUS_TGID");});
  caseOf("parent_changed",()->{P p=new P();p.lastStat=statField(STAT,1,"1995");p.lastStatus=status(STATUS,"PPid","1995");refusal(()->ordinary(p),"RECOVERY_PROC_IDENTITY_CHANGED");});
  caseOf("positive_broker_command_not_hidden",()->{P p=new P();p.cmd=b("app_process\0"+ProfileRecoveryProcesses.BROKER+"\0");refusal(()->ordinary(p),"RECOVERY_BROKER_OR_CREATOR_STILL_VISIBLE");});
  caseOf("positive_generation_not_hidden",()->{P p=new P();p.cmd=b("sh\0"+G+"\0");refusal(()->business(p),"RECOVERY_OLD_GENERATION_STILL_VISIBLE");});
  caseOf("positive_native_worker_not_hidden",()->{P p=new P();p.cmd=b("/data/app/x/lib/arm64/libhepta_local_runner.so\0");refusal(()->measurement(p),"BOOTSTRAP_MODEL_WORKER_PRESENT");});
  caseOf("incomplete_nonempty_command_not_hidden",()->{P p=new P();p.cmd=b("app_process");refusal(()->ordinary(p),"RECOVERY_PROC_CMDLINE_INCOMPLETE");});
  caseOf("self_cannot_be_defunct",()->{P p=new P();refusal(()->ProfileRecoveryProcesses.captureBusiness(p,19970,10481,G,1000,13000),"RECOVERY_PROC_SELF_DEFUNCT");});
  caseOf("helper_self_cannot_be_defunct",()->{P p=new P();refusal(()->BootstrapPresenceHost.PresenceCensus.capture(p,19970,10481,G,1000,13000,null),"RECOVERY_PROC_SELF_DEFUNCT");});
  caseOf("recorded_pid_cannot_use_defunct_classification",()->{P p=new P();refusal(()->BootstrapPresenceHost.PresenceCensus.capture(p,99,10481,G,1000,13000,(pid,id,command)->pid==19970),"BOOTSTRAP_PREFLIGHT_RECORDED_DEFUNCT");});
  caseOf("recorded_original_command_required",()->{P p=new P();refusal(()->BootstrapPresenceHost.PresenceCensus.capture(p,99,10481,G,1000,13000,(pid,id,command)->{if(pid==19970)throw new IOException("ORIGINAL_IDENTITY_MISMATCH");return false;}),"ORIGINAL_IDENTITY_MISMATCH");});
  caseOf("deadline_unchanged",()->{P p=new P();p.deadline=true;refusal(()->ordinary(p),"RECOVERY_PROC_DEADLINE");});
  boolean pass=true;for(int i=0;i<cases.length();i++)pass&=cases.getJSONObject(i).getBoolean("passed");
  System.out.println(new JSONObject().put("passed",pass).put("case_count",cases.length()).put("assertions",assertions).put("cases",cases)
   .put("actual_rows_full_bytes",true).put("fake_directory_and_clock_ports",true).put("phone_operations",0).put("signal_operations",0).put("device_qualification",false));
  if(!pass)System.exit(1);
 }
}
