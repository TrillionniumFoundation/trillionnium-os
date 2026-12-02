package org.trillionnium.hepta.background;

import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.Proc;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.Directory;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.Identity;
import org.trillionnium.hepta.background.ProfileRecoveryProcesses.ProcessGone;

/** Exact current kernel identity and read-only /proc evidence. No signal API. */
final class BootstrapRecoveryKernel implements ProfileRecoveryProcesses.Proc {
    final BootstrapRecoveryArchive archive;
    final BootstrapRecoveryOrigin origin;
    final Map<Integer,JSONObject> expected=new LinkedHashMap<Integer,JSONObject>();
    final int broker,application;
    private JSONArray reads=new JSONArray();
    private int stored;
    private long started,deadline;
    BootstrapRecoveryKernel(BootstrapRecoveryArchive archive)throws Exception{
        this.archive=archive;origin=archive.origin;JSONArray rows=archive.facts.getJSONArray("processes");
        need(rows.length()==4,"BOOTSTRAP_PROCESS_COUNT");
        for(int i=0;i<rows.length();i++){JSONObject r=rows.getJSONObject(i);int pid=r.getInt("pid");
            need(pid>1&&expected.put(pid,r)==null,"BOOTSTRAP_PROCESS_DUPLICATE");}
        JSONObject listener=archive.facts.getJSONObject("retained_socket");
        int found=-1,app=-1;
        for(Map.Entry<Integer,JSONObject> e:expected.entrySet()){
            JSONObject r=e.getValue();
            if("4bca664040b89e5191d1feb3881f32d745dca171a9931d4ce19a12db2328885e".equals(r.getString("cmdline_sha256")))found=e.getKey();
        }
        // App identity is distinguished by the actual command hash, not any owner's process.
        for(Map.Entry<Integer,JSONObject> e:expected.entrySet())if(e.getValue().getInt("uid")==origin.ownerUid
                &&"2a5009aca01b69fdda70e87bd94395a74f9b4c729fd137fd0365eb3009c2c7d3".equals(e.getValue().getString("cmdline_sha256")))app=e.getKey();
        need(found>0&&app>0&&found!=app,"BOOTSTRAP_PROCESS_ROLES");broker=found;application=app;
        need(listener.getInt("broker_fd")==95&&listener.getLong("inode")==138115730
                &&listener.getString("abstract_name").equals("hepta-rc-"+origin.generation),"BOOTSTRAP_SOCKET_SOURCE");
    }
    void bounds(long start,long end){started=start;deadline=end;}
    public long now(){return SystemClock.elapsedRealtime();}
    private void check()throws Exception{need(now()>=started&&now()<deadline,"BOOTSTRAP_KERNEL_DEADLINE");}
    private void log(String path,byte[] raw)throws Exception{
        need(stored+raw.length<=33554432,"BOOTSTRAP_KERNEL_EVIDENCE_BOUND");stored+=raw.length;
        reads.put(new JSONObject().put("path",path).put("bytes",raw.length).put("sha256",ProfileIdentity.sha(raw))
                .put("base64",java.util.Base64.getEncoder().encodeToString(raw)));
    }
    JSONObject drain(String name)throws Exception{JSONObject r=archive.saveJson(name,new JSONObject().put("schema","hepta.bootstrap-kernel-raw.v1")
            .put("reads",reads));reads=new JSONArray();stored=0;return r;}
    public String[] entries()throws Exception{
        check();String[] out=new File("/proc").list();need(out!=null&&out.length<=65536,"BOOTSTRAP_PROC_ENUMERATION");
        log("/proc",String.join("\n",new TreeSet<String>(Arrays.asList(out))).getBytes(StandardCharsets.UTF_8));return out;
    }
    public ProfileRecoveryProcesses.Directory directory(int pid)throws Exception{
        check();StructStat s;try{s=Os.lstat("/proc/"+pid);}catch(ErrnoException e){
            if(e.errno==OsConstants.ENOENT)throw new ProfileRecoveryProcesses.ProcessGone(pid,e);throw e;}
        need(OsConstants.S_ISDIR(s.st_mode),"BOOTSTRAP_PROC_DIRECTORY");
        return new ProfileRecoveryProcesses.Directory(s.st_uid,s.st_dev,s.st_ino);
    }
    public byte[] read(int pid,String leaf,int maximum)throws Exception{
        need(pid>0&&Arrays.asList("stat","status","cmdline").contains(leaf),"BOOTSTRAP_PROC_LEAF");
        String path="/proc/"+pid+"/"+leaf;
        try{return procFile(path,maximum);}catch(ErrnoException e){
            if(e.errno==OsConstants.ENOENT||e.errno==OsConstants.ESRCH){
                try{Os.lstat("/proc/"+pid);}catch(ErrnoException gone){
                    if(gone.errno==OsConstants.ENOENT&&e.getSuppressed().length==0)
                        throw new ProfileRecoveryProcesses.ProcessGone(pid,e);
                    e.addSuppressed(gone);
                }
            }throw e;
        }
    }
    private byte[] procFile(String path,int maximum)throws Exception{
        check();FileDescriptor fd=Os.open(path,OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);Throwable primary=null;
        try{
            StructStat a=Os.fstat(fd);need(OsConstants.S_ISREG(a.st_mode),"BOOTSTRAP_PROC_FILE_TYPE");
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
            while((n=Os.read(fd,b,0,b.length))>0){check();need(out.size()+n<=maximum,"BOOTSTRAP_PROC_BOUND");out.write(b,0,n);}
            StructStat z=Os.fstat(fd);need(a.st_dev==z.st_dev&&a.st_ino==z.st_ino&&a.st_uid==z.st_uid&&a.st_mode==z.st_mode,
                    "BOOTSTRAP_PROC_FILE_CHANGED");
            byte[] raw=out.toByteArray();log(path,raw);check();return raw;
        }catch(Exception|Error x){primary=x;throw x;}
        finally{try{Os.close(fd);}catch(Exception|Error x){if(primary==null)throw x;primary.addSuppressed(x);}}
    }
    private static int parent(byte[] stat)throws Exception{
        String s=BootstrapRecoveryArchive.decode(stat);int k=s.lastIndexOf(')');
        need(k>0&&k+2<s.length(),"BOOTSTRAP_PROC_PARENT");String[] f=s.substring(k+2).trim().split("\\s+");
        need(f.length>=20&&f[1].matches("[0-9]+"),"BOOTSTRAP_PROC_PARENT");return Integer.parseInt(f[1]);
    }
    private void exactProcess(int pid)throws Exception{exactProcess(pid,false);}
    private void exactProcess(int pid,boolean allowExitedPending)throws Exception{
        JSONObject pin=expected.get(pid);need(pin!=null,"BOOTSTRAP_PROCESS_UNBOUND");
        ProfileRecoveryProcesses.Directory a=directory(pid);
        byte[] s=read(pid,"stat",16384),u=read(pid,"status",65536),cmd=read(pid,"cmdline",65536);
        ProfileRecoveryProcesses.Identity x=ProfileRecoveryProcesses.identity(s,u,pid);
        need(x.ticks==pin.getLong("start_ticks")&&parent(s)==pin.getInt("ppid")&&a.uid==pin.getInt("uid")
                &&(ProfileIdentity.sha(cmd).equals(pin.getString("cmdline_sha256"))
                    ||allowExitedPending&&cmd.length==0&&state(s).equals("Z")),"BOOTSTRAP_PROCESS_IDENTITY");
        for(int id:x.uids)need(id==pin.getInt("uid"),"BOOTSTRAP_PROCESS_UIDS");
        byte[] s2=read(pid,"stat",16384),u2=read(pid,"status",65536);
        need(x.same(ProfileRecoveryProcesses.identity(s2,u2,pid))&&parent(s)==parent(s2)&&a.same(directory(pid)),
                "BOOTSTRAP_PROCESS_CHANGED_DURING_READ");
    }
    static String state(byte[] stat)throws Exception{
        String s=BootstrapRecoveryArchive.decode(stat);int i=s.lastIndexOf(')');need(i>0&&i+3<s.length(),"BOOTSTRAP_PROC_STATE");
        return s.substring(i+2,i+3);
    }
    JSONObject afterTerm(long effectStarted,long effectDeadline)throws Exception{
        bounds(effectStarted,effectDeadline);boot();exactProcess(application);
        JSONArray present=new JSONArray();
        for(int pid:expected.keySet())if(pid!=application){
            boolean exists=true;try{Os.lstat("/proc/"+pid);}catch(ErrnoException e){if(e.errno==OsConstants.ENOENT)exists=false;else throw e;}
            if(exists){
                try{exactProcess(pid,true);}catch(ProfileRecoveryProcesses.ProcessGone gone){
                    // A positive concurrent disappearance is pending, never an
                    // absence sample or an authorization to resend an effect.
                    present.put(new JSONObject().put("pid",pid).put("concurrent_exit_observed",true));continue;
                }
                present.put(new JSONObject().put("pid",pid).put("same_recorded_identity",true));
            }
        }
        if(present.length()!=0)return new JSONObject().put("complete",false).put("known_processes_still_present",present)
                .put("current_absence_claimed",false).put("readonly_convergence",true);
        return absence(effectStarted,effectDeadline);
    }
    void boot()throws Exception{
        String raw=BootstrapRecoveryArchive.decode(procFile("/proc/sys/kernel/random/boot_id",128)).trim();
        need(raw.equals(archive.facts.getString("phone_boot")),"BOOTSTRAP_BOOT_ID_CHANGED");
    }
    void originalProcesses()throws Exception{
        boot();for(int pid:expected.keySet())exactProcess(pid);socket(false);
    }
    void originalBrokerHeld(int fd)throws Exception{
        originalProcesses();
        String info=BootstrapRecoveryArchive.decode(procFile("/proc/self/fdinfo/"+fd,4096));int count=0;
        for(String line:info.split("\n",-1))if(line.startsWith("Pid:")){
            need(line.substring(4).trim().equals(Integer.toString(broker)),"BOOTSTRAP_PIDFD_IDENTITY");count++;}
        need(count==1,"BOOTSTRAP_PIDFD_UNAVAILABLE");
    }
    void socket(boolean absent)throws Exception{
        String raw=BootstrapRecoveryArchive.decode(procFile("/proc/net/unix",4194304));
        String wanted="@"+archive.facts.getJSONObject("retained_socket").getString("abstract_name");
        int name=0,inode=0;
        for(String line:raw.split("\n",-1)){
            if(line.trim().isEmpty()||line.startsWith("Num"))continue;
            String[] f=line.trim().split("\\s+",8);need(f.length>=7,"BOOTSTRAP_SOCKET_CENSUS");
            if("138115730".equals(f[6]))inode++;
            if(f.length==8&&wanted.equals(f[7])){
                name++;need("00010000".equals(f[3])&&"0001".equals(f[4])&&"01".equals(f[5])&&"138115730".equals(f[6]),
                        "BOOTSTRAP_SOCKET_LISTENER_CHANGED");
            }
        }
        if(absent){need(name==0&&inode==0,"BOOTSTRAP_RETAINED_SOCKET_PRESENT");return;}
        need(name==1&&inode==1,"BOOTSTRAP_RETAINED_SOCKET_UNKNOWN");
        String fd="/proc/"+broker+"/fd/95";StructStat before=Os.lstat(fd);
        need(OsConstants.S_ISLNK(before.st_mode)&&before.st_uid==0,"BOOTSTRAP_LISTENER_FD_TYPE");
        String target=Os.readlink(fd);StructStat after=Os.lstat(fd);
        need(before.st_ino==after.st_ino&&before.st_dev==after.st_dev&&before.st_uid==after.st_uid
                &&"socket:[138115730]".equals(target),"BOOTSTRAP_LISTENER_FD_CHANGED");
        log(fd,target.getBytes(StandardCharsets.UTF_8));
    }
    JSONObject absence(long effectStarted,long effectDeadline)throws Exception{
        bounds(effectStarted,effectDeadline);boot();exactProcess(application);
        for(int pid:expected.keySet())if(pid!=application){
            try{Os.lstat("/proc/"+pid);throw new java.io.IOException("BOOTSTRAP_OLD_PROCESS_PRESENT_OR_REUSED");}
            catch(ErrnoException e){if(e.errno!=OsConstants.ENOENT)throw e;}
        }
        long censusStarted=now();
        // The original census has its own 12-second maximum. This adapter's
        // every read and final return remain bounded by the earlier 10-second
        // effect deadline; no clock or start time is backdated.
        JSONObject result=ProfileRecoveryProcesses.captureBusiness(this,android.os.Process.myPid(),origin.ownerUid,origin.generation,
                censusStarted,Math.addExact(censusStarted,ProfilePrelaunchRecovery.LIMIT_MS));
        check();
        socket(true);return result.put("old_broker_and_recorded_parent_processes_absent",true)
                .put("application_process_preserved",true);
    }
    /** Same full kernel reads as the absence checker, with recorded presence only
     * for the preflight. The result explicitly claims no absence. */
    JSONObject inspectCost()throws Exception{
        long begin=now();originalProcesses();
        JSONObject result=PresenceCensus.capture(this,android.os.Process.myPid(),origin.ownerUid,origin.generation,
                begin,Math.addExact(begin,ProfilePrelaunchRecovery.LIMIT_MS),
                new PresenceCensus.Recorded(){public boolean accept(int pid,Identity before,byte[] command)throws Exception{
                    JSONObject pin=expected.get(pid);if(pin==null)return false;
                    need(before.ticks==pin.getLong("start_ticks")&&ProfileIdentity.sha(command).equals(pin.getString("cmdline_sha256")),
                            "BOOTSTRAP_PREFLIGHT_RECORDED_IDENTITY");
                    for(int uid:before.uids)need(uid==pin.getInt("uid"),"BOOTSTRAP_PREFLIGHT_RECORDED_UID");
                    exactProcess(pid);return true;
                }});
        // Retained presence is deliberately still required for this measurement.
        originalProcesses();check();
        return result.put("finished_elapsed_ms",now()).put("full_enumeration",true)
                .put("measurement_only",true).put("current_absence_claimed",false)
                .put("census_algorithm","complete_rows_empty_command_retries_positive_disappearance_closing_pass");
    }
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
    static void need(boolean b,String c)throws java.io.IOException{BootstrapRecoveryOrigin.need(b,c);}
}
