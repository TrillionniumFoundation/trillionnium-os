package org.trillionnium.hepta.background;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.Proc;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.Directory;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.Identity;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.ProcessGone;
public final class BootstrapPresenceHost {
    /** Read-only cost measurement of the original complete census loop. The
     * only extra accepted rows are four exact recorded processes; no result of
     * this class can assert absence or authorize an effect. */
    static final class PresenceCensus {
        interface Recorded {boolean accept(int pid,ProfileRecoveryProcesses.Identity before,byte[] command)throws Exception;}
        static final int STAT_MAX=ProfileRecoveryProcesses.STAT_MAX,STATUS_MAX=ProfileRecoveryProcesses.STATUS_MAX,
                CMDLINE_MAX=ProfileRecoveryProcesses.CMDLINE_MAX,MAX_PROCESSES=ProfileRecoveryProcesses.MAX_PROCESSES;
        static final long PF_KTHREAD=ProfileRecoveryProcesses.PF_KTHREAD;
        private static final int MAX_EMPTY_CMDLINE_ATTEMPTS=3,MAX_BUSINESS_WAVES=6;
        private static final class SelfPin {
                Directory directory;Identity identity;
                void observe(Directory currentDirectory,Identity currentIdentity)throws IOException{
                    if(identity==null){directory=currentDirectory;identity=currentIdentity;}
                    else need(directory.same(currentDirectory)&&identity.same(currentIdentity),
                            "RECOVERY_PROC_SELF_IDENTITY_CHANGED");
                }
            }
        private static final class CensusScope {
                final int ownerUid;final String generation;final long started,deadline;final Recorded recorded;
                CensusScope(int owner,String generation,long started,long deadline,Recorded recorded)throws IOException{
                    need(owner>=10000&&owner<90000&&ProfileIdentity.uuid(generation)&&started>=0
                            &&started<=Long.MAX_VALUE-ProfilePrelaunchRecovery.LIMIT_MS
                            &&deadline==started+ProfilePrelaunchRecovery.LIMIT_MS,"RECOVERY_CENSUS_SCOPE");
                    ownerUid=owner;this.generation=generation;this.started=started;this.deadline=deadline;this.recorded=recorded;
                }
            }
        private static final class VerifiedRow {
                final Directory directory;final Identity identity;final String commandSha;final boolean inspected,presentDefunct;
                VerifiedRow(Directory directory,Identity identity,String commandSha,boolean inspected,boolean presentDefunct){
                    this.directory=directory;this.identity=identity;this.commandSha=commandSha;this.inspected=inspected;this.presentDefunct=presentDefunct;
                }
                String canonical(){return identity.canonical()+":"+directory.uid+":"+directory.device+":"+directory.inode+":"+commandSha;}
            }
        private static VerifiedRow verifyRow(Proc proc,int pid,CensusScope request)throws Exception{
        Directory pinnedDirectory=null;Identity pinnedIdentity=null;
        for(int attempt=0;attempt<MAX_EMPTY_CMDLINE_ATTEMPTS;attempt++){
            check(proc,request);
            // A retry always starts a complete row. No partial stat/status/command is reused.
            Directory first=proc.directory(pid);need(first!=null&&first.uid>=0,"RECOVERY_PROC_DIRECTORY_UNKNOWN");
            if(pinnedDirectory!=null)need(pinnedDirectory.same(first),"RECOVERY_PROC_IDENTITY_CHANGED");
            byte[] beforeStat=proc.read(pid,"stat",STAT_MAX),beforeStatus=proc.read(pid,"status",STATUS_MAX);
            Identity before=identity(beforeStat,beforeStatus,pid);
            if(pinnedIdentity!=null)need(pinnedIdentity.same(before),"RECOVERY_PROC_IDENTITY_CHANGED");
            String cmdSha="-";boolean emptyUnknown=false,presentDefunct=false;byte[] command=null;
            if(before.inspect(request.ownerUid)){
                command=proc.read(pid,"cmdline",CMDLINE_MAX);
                emptyUnknown=command!=null&&command.length==0&&(before.flags&PF_KTHREAD)==0;
                if(!emptyUnknown){
                    // Positive broker/generation evidence and every other command error are terminal.
                    if(request.recorded==null||!request.recorded.accept(pid,before,command))
                        ProfileRecoveryProcesses.checkCommand(command,before.flags,request.generation);
                    String actualCommand=new String(command,StandardCharsets.UTF_8);
                    need(!actualCommand.contains("libhepta_local_runner.so")&&!actualCommand.contains("libhepta_local_vlm_runner.so"),
                            "BOOTSTRAP_MODEL_WORKER_PRESENT");
                    cmdSha=ProfileIdentity.sha(command);
                }
            }
            byte[] afterStat=proc.read(pid,"stat",STAT_MAX),afterStatus=proc.read(pid,"status",STATUS_MAX);
            Identity after=identity(afterStat,afterStatus,pid);
            // A known identity change must reject before any later directory disappearance.
            need(before.same(after),"RECOVERY_PROC_IDENTITY_CHANGED");
            Directory last=proc.directory(pid);
            need(first.same(last),"RECOVERY_PROC_IDENTITY_CHANGED");
            if(emptyUnknown){
                String proved=ProfileRecoveryProcesses.presentDefunct(beforeStat,beforeStatus,command,afterStat,afterStatus,pid);
                if(proved!=null){
                    need(first.uid==before.uids[0],"RECOVERY_PROC_DEFUNCT_DIRECTORY_UID");
                    // A recorded expected process cannot use an anonymous exited
                    // row to replace its original complete identity/command proof.
                    if(request.recorded!=null)need(!request.recorded.accept(pid,before,command),
                            "BOOTSTRAP_PREFLIGHT_RECORDED_DEFUNCT");
                    cmdSha=proved;emptyUnknown=false;presentDefunct=true;
                }
            }
            if(!emptyUnknown)return new VerifiedRow(first,before,cmdSha,before.inspect(request.ownerUid),presentDefunct);
            // An unresolved empty command still requires a new complete row with
            // the same directory/start/UID identity. No absence is inferred.
            pinnedDirectory=first;pinnedIdentity=before;check(proc,request);
        }
        throw new IOException("RECOVERY_PROC_CMDLINE_UNKNOWN");
    }
        private static void requireSelf(VerifiedRow row,SelfPin pin)throws IOException{
                for(int uid:row.identity.uids)need(uid==0,"RECOVERY_PROC_SELF_UID");
                need(!row.presentDefunct,"RECOVERY_PROC_SELF_DEFUNCT");
                pin.observe(row.directory,row.identity);
            }
        static JSONObject capture(Proc proc,int self,int owner,String generation,long started,long deadline,Recorded recorded)throws Exception{
                CensusScope request=new CensusScope(owner,generation,started,deadline,recorded);
                long begun=proc.now();SelfPin selfPin=new SelfPin();
                TreeMap<Integer,VerifiedRow> rows=new TreeMap<Integer,VerifiedRow>();
                Set<Integer> vanished=new HashSet<Integer>();
                Set<Integer> current=listedPids(proc,request);int examined=0;
                for(int wave=0;wave<MAX_BUSINESS_WAVES;wave++){
                    for(int pid:current){
                        check(proc,request);if(rows.containsKey(pid))continue;
                        need(!vanished.contains(pid),"RECOVERY_PROC_IDENTITY_CHANGED");
                        need(++examined<=MAX_PROCESSES,"RECOVERY_PROC_ENUMERATION");
                        try{
                            VerifiedRow row=verifyRow(proc,pid,request);
                            if(pid==self)requireSelf(row,selfPin);
                            rows.put(pid,row);
                        }catch(ProcessGone gone){confirmVanished(proc,pid,self,gone,vanished,request);}
                    }
                    Set<Integer> closing=listedPids(proc,request);
                    need(closing.contains(self)&&rows.containsKey(self),"RECOVERY_PROC_SELF_MISSING");
                    for(int pid:vanished)need(!closing.contains(pid),"RECOVERY_PROC_IDENTITY_CHANGED");
                    // If an inspected PID is omitted at a boundary it cannot fill a later incarnation.
                    for(int pid:rows.keySet())if(!closing.contains(pid))vanished.add(pid);
                    rows.keySet().retainAll(closing);
                    if(rows.size()==closing.size()){
                        boolean complete=true;
                        for(int pid:closing){
                            check(proc,request);
                            try{
                                need(rows.get(pid).directory.same(proc.directory(pid)),"RECOVERY_PROC_IDENTITY_CHANGED");
                            }catch(ProcessGone gone){
                                confirmVanished(proc,pid,self,gone,vanished,request);
                                rows.remove(pid);complete=false;
                            }
                        }
                        if(complete){
                            // Pin the checker again after the closing pass.
                            VerifiedRow checker=verifyRow(proc,self,request);requireSelf(checker,selfPin);
                            long ticks=checker.identity.ticks;check(proc,request);need(ticks>0,"RECOVERY_PROC_SELF_MISSING");
                            int inspected=0;StringBuilder canonical=new StringBuilder();Set<Integer> defunctPids=new java.util.TreeSet<Integer>();
                            for(VerifiedRow row:rows.values()){
                                if(row.inspected)inspected++;if(row.presentDefunct)defunctPids.add(row.identity.pid);
                                canonical.append(row.canonical()).append('\n');
                            }
                            check(proc,request);
                            return new JSONObject().put("complete",true).put("current_absence_claimed",false).put("recorded_presence_for_measurement_only",true)
                                    .put("started_elapsed_ms",begun).put("finished_elapsed_ms",proc.now())
                                    .put("self_pid",self).put("self_start_ticks",ticks).put("process_count",rows.size())
                                    .put("inspected_count",inspected).put("inventory_sha256",ProfileIdentity.sha(canonical.toString())).put("present_defunct_count",defunctPids.size())
                                    .put("present_defunct_pids",new org.json.JSONArray(defunctPids)).put("present_defunct_are_absence",false);
                        }
                        // A directory disappeared after the closing listing. Obtain an independent listing.
                        closing=listedPids(proc,request);
                    }
                    current=closing;
                }
                throw new IOException("RECOVERY_PROC_CENSUS_UNSTABLE");
            }
        private static Set<Integer> listedPids(Proc proc,CensusScope request)throws Exception{
                check(proc,request);String[] entries=proc.entries();
                need(entries!=null&&entries.length>0&&entries.length<=MAX_PROCESSES,"RECOVERY_PROC_ENUMERATION");
                Set<Integer> ids=new java.util.LinkedHashSet<Integer>();
                for(String name:entries){
                    check(proc,request);if(!name.matches("[0-9]+"))continue;
                    need(ids.add(positive(name)),"RECOVERY_PROC_DUPLICATE");
                }
                return ids;
            }
        private static void confirmVanished(Proc proc,int pid,int self,ProcessGone gone,
                    Set<Integer> vanished,CensusScope request)throws Exception{
                if(pid==self||gone.pid!=pid||gone.getSuppressed().length!=0||gone.getCause()==null
                        ||gone.getCause().getSuppressed().length!=0)throw gone;
                check(proc,request);vanished.add(pid);
            }
        private static long decimal(String value)throws IOException{
                try{need(value!=null&&value.matches("[0-9]{1,19}"),"RECOVERY_PROC_INTEGER");return Long.parseLong(value);}
                catch(NumberFormatException invalid){throw new IOException("RECOVERY_PROC_INTEGER_RANGE",invalid);}
            }
        private static int positive(String value)throws IOException{
                long result=decimal(value);need(result>0&&result<=Integer.MAX_VALUE,"RECOVERY_PROC_PID_RANGE");return (int)result;
            }
        private static void check(Proc proc,CensusScope request)throws IOException{
                need(proc.now()>=request.started&&proc.now()<request.deadline,"RECOVERY_PROC_DEADLINE");
            }
        private static void need(boolean value,String reason)throws IOException{if(!value)throw new IOException(reason);}
        static Identity identity(byte[] stat,byte[] status,int pid)throws Exception{return ProfileRecoveryProcesses.identity(stat,status,pid);}
    }

 static final String G="c53435cb-9c5c-4d69-811b-2084f1800c42";
 static int cases,assertions;
 static void yes(boolean b){assertions++;if(!b)throw new AssertionError("assertion "+assertions);}
 static final class R {
  final int pid;int uid;long ticks;byte[] cmd;
  R(int p,int u,String c){pid=p;uid=u;ticks=p*1000;cmd=c.getBytes(StandardCharsets.UTF_8);}
 }
 static final class P implements Proc {
  final TreeMap<Integer,R> rows=new TreeMap<Integer,R>();String fault="";
  int lists,cmdReads,dirReads,selfStatReads;boolean gone;long clock=1;
  P(){rows.put(10,new R(10,0,"app_process\0org.trillionnium.hepta.background.BootstrapFailureRecoveryMain\0"));
      rows.put(11,new R(11,0,"app_process\0"+ProfileRecoveryProcesses.BROKER+"\0"+G+"\0"));
      rows.put(12,new R(12,10481,"org.trillionnium.hepta.local\0"));rows.put(13,new R(13,1000,"system_server\0"));}
  public long now(){return clock;}
  public String[] entries(){lists++;if(fault.equals("deadline"))clock=12000;
   List<String> x=new ArrayList<String>();for(int p:rows.keySet())if(!gone||p!=13||fault.equals("pid_reappears"))x.add(""+p);
   return x.toArray(new String[0]);}
  public Directory directory(int pid)throws Exception {
   dirReads++;
   if((fault.equals("gone")||fault.equals("pid_reappears")||fault.equals("gone_suppressed"))&&pid==13&&!gone){
    gone=true;ProcessGone e=new ProcessGone(pid,new IOException("native_enoent"));if(fault.equals("gone_suppressed"))e.addSuppressed(new IOException());throw e;}
   if(fault.equals("self_gone")&&pid==10)throw new ProcessGone(10,new IOException("native_enoent"));
   R r=rows.get(pid);long inode=pid+100;if(fault.equals("directory_change")&&pid==12&&lists>=2)inode++;
   return new Directory(r.uid,1,inode);
  }
  public byte[] read(int pid,String leaf,int max)throws Exception{
   R r=rows.get(pid);
   if(leaf.equals("cmdline")){
    if(pid==10)cmdReads++;
    if(pid==10&&(fault.equals("empty")||fault.equals("empty_then_ok")&&cmdReads<=2))return new byte[0];
    return r.cmd;
   }
   if(leaf.equals("status"))return ("Name:\tx\nPid:\t"+pid+"\nTgid:\t"+pid+"\nUid:\t"+r.uid+" "+r.uid+" "+r.uid+" "+r.uid+"\n").getBytes(StandardCharsets.UTF_8);
   if(leaf.equals("stat")){
    if(pid==10)selfStatReads++;
    long ticks=r.ticks+(fault.equals("self_change")&&pid==10&&selfStatReads>=3?1:0);
    String[] f=new String[20];Arrays.fill(f,"0");f[0]="S";f[1]="1";f[19]=""+ticks;
    return (pid+" (process) "+String.join(" ",f)+"\n").getBytes(StandardCharsets.UTF_8);
   }
   throw new IOException("unavailable");
  }
 }
 static PresenceCensus.Recorded allowed(P p){final byte[] expected=p.rows.get(11).cmd.clone();
  return (pid,before,command)->{if(pid!=11)return false;
   if(before.ticks!=11000||before.uids[0]!=0||!Arrays.equals(expected,command))throw new IOException("EXACT_RECORDED_IDENTITY");
   return true;};}
 interface Go{void run()throws Exception;}
 static void refuse(String name,Go g)throws Exception{cases++;try{g.run();throw new AssertionError("accepted "+name);}catch(IOException expected){yes(expected.getMessage()!=null);}}
 static JSONObject run(P p,PresenceCensus.Recorded r)throws Exception{return PresenceCensus.capture(p,10,10481,G,0,12000,r);}
 static void pass(String name,P p)throws Exception{cases++;JSONObject r=run(p,allowed(p));yes(r.getBoolean("complete"));yes(!r.getBoolean("current_absence_claimed"));
  yes(!r.has("old_creator_absent"));yes(r.getBoolean("recorded_presence_for_measurement_only"));yes(p.lists>=2);}
 public static void main(String[] args)throws Exception {
  P p=new P();pass("actual_recorded_presence_cost_only",p);
  P rejected=new P();refuse("old_broker_not_implicitly_admitted",()->run(rejected,null));
  P foreign=new P();foreign.rows.put(14,new R(14,0,"app_process\0"+ProfileRecoveryProcesses.BROKER+"\0"+G+"\0"));refuse("foreign_broker",()->run(foreign,allowed(foreign)));
  P changed=new P();PresenceCensus.Recorded pin=allowed(changed);changed.rows.get(11).cmd="other\0".getBytes(StandardCharsets.UTF_8);refuse("recorded_command_changed",()->run(changed,pin));
  P uid=new P();uid.rows.get(11).uid=10481;refuse("recorded_uid_changed",()->run(uid,allowed(uid)));
  P tick=new P();tick.rows.get(11).ticks++;refuse("recorded_start_changed",()->run(tick,allowed(tick)));
  P gen=new P();gen.rows.put(14,new R(14,0,"sh\0"+G+"\0"));refuse("foreign_generation",()->run(gen,allowed(gen)));
  P empty=new P();empty.fault="empty";refuse("three_empty_commands",()->run(empty,allowed(empty)));yes(empty.cmdReads==3);
  P eventual=new P();eventual.fault="empty_then_ok";pass("complete_row_retries",eventual);yes(eventual.cmdReads>=4);
  P gone=new P();gone.fault="gone";pass("native_confirmed_unrelated_exit",gone);yes(gone.gone);
  P selfGone=new P();selfGone.fault="self_gone";refuse("checker_exit",()->run(selfGone,allowed(selfGone)));
  P suppressed=new P();suppressed.fault="gone_suppressed";refuse("uncertain_exit",()->run(suppressed,allowed(suppressed)));
  P reappear=new P();reappear.fault="pid_reappears";refuse("pid_reappeared",()->run(reappear,allowed(reappear)));
  P dir=new P();dir.fault="directory_change";refuse("closing_directory_changed",()->run(dir,allowed(dir)));
  P self=new P();self.fault="self_change";refuse("closing_checker_changed",()->run(self,allowed(self)));
  P deadline=new P();deadline.fault="deadline";refuse("original_census_deadline",()->run(deadline,allowed(deadline)));
  P worker=new P();worker.rows.put(14,new R(14,0,"/data/app/example/lib/arm64/libhepta_local_runner.so\0"));refuse("worker",()->run(worker,allowed(worker)));
  P partial=new P();partial.rows.get(10).cmd="app_process".getBytes(StandardCharsets.UTF_8);refuse("incomplete_command",()->run(partial,allowed(partial)));
  System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
   .put("current_absence_claimed",false).put("phone_operations",0).put("signal_operations",0).toString());
 }
}
