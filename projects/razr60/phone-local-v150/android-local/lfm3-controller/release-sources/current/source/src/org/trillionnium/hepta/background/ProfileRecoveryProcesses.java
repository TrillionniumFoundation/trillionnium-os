package org.trillionnium.hepta.background;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;
import org.json.JSONObject;

/** Bounded root-side census. It sends no signal and never infers exit from a remembered PID. */
final class ProfileRecoveryProcesses {
    static final String BROKER="org.trillionnium.hepta.background.BackgroundDisplayBroker";
    static final int STAT_MAX=16384,STATUS_MAX=65536,CMDLINE_MAX=65536,MAX_PROCESSES=65536;
    static final long PF_KTHREAD=0x00200000L;
    static final int MAX_CENSUS_ATTEMPTS=3;
    private ProfileRecoveryProcesses(){}
    interface Proc {
        String[] entries()throws Exception;
        Directory directory(int pid)throws Exception;
        byte[] read(int pid,String leaf,int maximum)throws Exception;
        long now();
    }
    static final class Directory {
        final int uid;final long device,inode;
        Directory(int uid,long device,long inode){this.uid=uid;this.device=device;this.inode=inode;}
        boolean same(Directory d){return d!=null&&uid==d.uid&&device==d.device&&inode==d.inode;}
    }
    static final class Identity {
        final int pid;final long ticks,flags;final int[] uids;
        Identity(int pid,long ticks,long flags,int[] uids){this.pid=pid;this.ticks=ticks;this.flags=flags;this.uids=uids;}
        boolean same(Identity other){return other!=null&&pid==other.pid&&ticks==other.ticks
                &&(flags&PF_KTHREAD)==(other.flags&PF_KTHREAD)&&Arrays.equals(uids,other.uids);}
        boolean inspect(int owner){for(int uid:uids)if(uid==0||uid==2000||uid==owner)return true;return false;}
        String canonical(){return pid+":"+ticks+":"+flags+":"+Arrays.toString(uids);}
    }
    static final class ProcessGone extends IOException {
        private static final long serialVersionUID=1L;
        final int pid;
        ProcessGone(int pid,Throwable cause){super("RECOVERY_PROC_GONE",cause);this.pid=pid;}
    }
    private static final class SelfPin {
        Directory directory;Identity identity;
        void observe(Directory currentDirectory,Identity currentIdentity)throws IOException{
            if(identity==null){directory=currentDirectory;identity=currentIdentity;}
            else need(directory.same(currentDirectory)&&identity.same(currentIdentity),
                    "RECOVERY_PROC_SELF_IDENTITY_CHANGED");
        }
    }
    static JSONObject capture(Proc proc,int self,ProfilePrelaunchRecovery.Request request)throws Exception{
        need(request!=null,"RECOVERY_REQUEST_MISSING");
        return capture(proc,self,request.ownerUid,request.generation,request.started,request.deadline);
    }
    static JSONObject capture(Proc proc,int self,int owner,String generation,long started,long deadline)throws Exception{
        return capture(proc,self,new CensusScope(owner,generation,started,deadline));
    }
    private static final class CensusScope {
        final int ownerUid;final String generation;final long started,deadline;final MobiScope mobi;
        CensusScope(int owner,String generation,long started,long deadline)throws IOException{
            this(owner,generation,started,deadline,null);
        }
        CensusScope(int owner,String generation,long started,long deadline,MobiScope mobi)throws IOException{
            need(owner>=10000&&owner<90000&&ProfileIdentity.uuid(generation)&&started>=0
                    &&started<=Long.MAX_VALUE-ProfilePrelaunchRecovery.LIMIT_MS
                    &&deadline==started+ProfilePrelaunchRecovery.LIMIT_MS,"RECOVERY_CENSUS_SCOPE");
            ownerUid=owner;this.generation=generation;this.started=started;this.deadline=deadline;this.mobi=mobi;
        }
    }
    /** Only the fully validated Mobi Request may activate this extra process scope. */
    static JSONObject captureMobi(Proc proc,int self,PublicPersonalNotesAbsenceRecovery.Request r)throws Exception{
        need(r!=null&&r.mobiFixedIntentReplyLost,"RECOVERY_MOBI_REQUEST_REQUIRED");
        MobiScope mobi=new MobiScope(r);
        CensusScope scope=new CensusScope(r.ownerUid,r.generation,r.started,r.deadline,mobi);
        return captureBusiness(proc,self,scope).put("mobi_current_absence",mobi.evidence());
    }
    /** Validate the extra current-process proof before the unchanged generic sample checks. */
    public static JSONObject requireMobiEvidence(JSONObject value,PublicPersonalNotesAbsenceRecovery.Request r)throws Exception{
        need(value!=null&&r!=null&&r.mobiFixedIntentReplyLost,"RECOVERY_MOBI_REQUEST_REQUIRED");
        MobiScope scope=new MobiScope(r);
        JSONObject copy=PublicPersonalNotesAbsenceRecovery.object(value.toString().getBytes(StandardCharsets.UTF_8));
        Object raw=copy.remove("mobi_current_absence");
        need(raw instanceof JSONObject,"RECOVERY_MOBI_PROCESS_PROOF_MISSING");JSONObject proof=(JSONObject)raw;
        ProfilePrelaunchRecovery.keys(proof,"schema","identity_sha256","leader_absent","group_absent","markers_absent");
        need("hepta.mobi047.current-process-absence.v1".equals(proof.get("schema"))
                &&scope.identitySha.equals(proof.get("identity_sha256"))
                &&Boolean.TRUE.equals(proof.get("leader_absent"))&&Boolean.TRUE.equals(proof.get("group_absent"))
                &&Boolean.TRUE.equals(proof.get("markers_absent")),"RECOVERY_MOBI_PROCESS_PROOF_BINDING");
        return copy;
    }
    private static final class MobiScope {
        final String identitySha,argvSha;final String[] markers;final long leaderPid,leaderStart,pgid;
        MobiScope(PublicPersonalNotesAbsenceRecovery.Request r)throws Exception{
            JSONObject id=r.mobiProcessIdentity();
            ProfilePrelaunchRecovery.keys(id,"schema","task_id","worker_generation","logical_task_generation","scope_token",
                    "owner_uid","leader_pid","leader_start_ticks","pgid","worker_argv","worker_launch_sha256","generation_identity_sha256");
            need("hepta.mobi047.recovery-process-identity.v1".equals(id.get("schema"))&&r.taskId.equals(id.get("task_id"))
                    &&PublicPersonalNotesAbsenceRecovery.number(id,"owner_uid")==r.ownerUid,"RECOVERY_MOBI_IDENTITY_BINDING");
            markers=new String[]{id.getString("task_id"),id.getString("worker_generation"),id.getString("logical_task_generation"),id.getString("scope_token")};
            Set<String> distinct=new HashSet<String>();for(String marker:markers)
                need(marker.matches("[0-9a-f]{32}")&&distinct.add(marker),"RECOVERY_MOBI_IDENTITY_MARKERS");
            leaderPid=PublicPersonalNotesAbsenceRecovery.number(id,"leader_pid");leaderStart=PublicPersonalNotesAbsenceRecovery.number(id,"leader_start_ticks");
            pgid=PublicPersonalNotesAbsenceRecovery.number(id,"pgid");
            need(leaderPid>1&&leaderPid<=Integer.MAX_VALUE&&leaderStart>0&&pgid==leaderPid,"RECOVERY_MOBI_IDENTITY_PROCESS");
            need(ProfileIdentity.hash(id.getString("worker_launch_sha256"))&&ProfileIdentity.hash(id.getString("generation_identity_sha256")),"RECOVERY_MOBI_IDENTITY_HASH");
            org.json.JSONArray argv=id.getJSONArray("worker_argv");need(argv.length()==11,"RECOVERY_MOBI_IDENTITY_ARGV");
            StringBuilder wire=new StringBuilder();for(int i=0;i<argv.length();i++){
                String argument=argv.getString(i);need(argument.length()>0&&argument.indexOf('\0')<0,"RECOVERY_MOBI_IDENTITY_ARGV");wire.append(argument).append('\0');
            }
            need("--hepta-mobi047-task-v1".equals(argv.getString(1))&&markers[1].equals(argv.getString(3))
                    &&markers[0].equals(argv.getString(4)),"RECOVERY_MOBI_IDENTITY_ARGV");
            byte[] bytes=wire.toString().getBytes(StandardCharsets.UTF_8);need(bytes.length<=CMDLINE_MAX,"RECOVERY_MOBI_IDENTITY_ARGV");
            argvSha=ProfileIdentity.sha(bytes);identitySha=ProfileIdentity.sha(PublicPersonalNotesAbsenceRecovery.canonical(id));
        }
        void command(byte[] bytes)throws Exception{
            // The original generic check has already rejected unknown/truncated command bytes.
            if(bytes.length==0)return;
            need(!argvSha.equals(ProfileIdentity.sha(bytes)),"RECOVERY_MOBI_WORKER_ARGV_STILL_VISIBLE");
            String command=decode(bytes);for(String marker:markers)
                need(!command.contains(marker),"RECOVERY_MOBI_GENERATION_STILL_VISIBLE");
        }
        String kernel(byte[] first,byte[] last,Identity id)throws Exception{
            need(id.pid!=leaderPid||id.ticks!=leaderStart,"RECOVERY_MOBI_LEADER_STILL_PRESENT");
            long before=group(first),after=group(last);
            need(before==after,"RECOVERY_MOBI_GROUP_CHANGED");
            // A numeric group still present is unknown, including a possibly reused group.
            need(before!=pgid,"RECOVERY_MOBI_GROUP_STILL_PRESENT");
            return ":mobi-group="+before+":"+ProfileIdentity.sha(first)+":"+ProfileIdentity.sha(last);
        }
        private long group(byte[] bytes)throws Exception{
            String text=decode(bytes);String[] fields=text.substring(text.lastIndexOf(')')+2).trim().split("\\s+");
            long value=decimal(fields[2]);need(value<=Integer.MAX_VALUE,"RECOVERY_MOBI_GROUP_RANGE");return value;
        }
        JSONObject evidence()throws Exception{return new JSONObject().put("schema","hepta.mobi047.current-process-absence.v1")
                .put("identity_sha256",identitySha).put("leader_absent",true).put("group_absent",true).put("markers_absent",true);}
    }
    private static JSONObject capture(Proc proc,int self,CensusScope request)throws Exception{
        long begun=proc.now();SelfPin selfPin=new SelfPin();
        for(int attempt=0;attempt<MAX_CENSUS_ATTEMPTS;attempt++){
            try{return captureAttempt(proc,self,request,begun,selfPin);}
            catch(ProcessGone gone){
                // Only the native adapter's positive disappearance signal may discard this whole census.
                // A failed close or a disappearing checker is never a retryable process absence.
                if(gone.pid<=0||gone.pid==self||gone.getSuppressed().length!=0
                        ||(gone.getCause()!=null&&gone.getCause().getSuppressed().length!=0))throw gone;
                check(proc,request);
                if(attempt+1==MAX_CENSUS_ATTEMPTS)
                    throw new IOException("RECOVERY_PROC_CENSUS_UNSTABLE",gone);
            }
        }
        throw new IOException("RECOVERY_PROC_CENSUS_UNSTABLE");
    }
    private static JSONObject captureAttempt(Proc proc,int self,CensusScope request,
            long begun,SelfPin selfPin)throws Exception{
        check(proc,request);
        String[] entries=proc.entries();
        need(entries!=null&&entries.length>0&&entries.length<=MAX_PROCESSES,"RECOVERY_PROC_ENUMERATION");
        Set<Integer> seen=new HashSet<Integer>();TreeMap<Integer,String> rows=new TreeMap<Integer,String>();
        int inspected=0;long ownTicks=-1;Set<Integer> defunctPids=new java.util.TreeSet<Integer>();
        for(String name:entries){
            check(proc,request);if(!name.matches("[0-9]+"))continue;
            int pid=positive(name);need(seen.add(pid),"RECOVERY_PROC_DUPLICATE");
            VerifiedRow row=verifyRow(proc,pid,request);rows.put(pid,row.canonical());
            if(row.inspected)inspected++;if(row.presentDefunct)defunctPids.add(pid);
            if(pid==self){requireSelf(row,selfPin);ownTicks=row.identity.ticks;}
        }
        check(proc,request);need(ownTicks>0&&inspected>0,"RECOVERY_PROC_SELF_MISSING");
        StringBuilder canonical=new StringBuilder();for(String row:rows.values())canonical.append(row).append('\n');
        return new JSONObject().put("complete",true).put("old_creator_absent",true)
                .put("started_elapsed_ms",begun).put("finished_elapsed_ms",proc.now())
                .put("self_pid",self).put("self_start_ticks",ownTicks).put("process_count",rows.size())
                .put("inspected_count",inspected).put("inventory_sha256",ProfileIdentity.sha(canonical.toString())).put("present_defunct_count",defunctPids.size())
                .put("present_defunct_pids",new org.json.JSONArray(defunctPids)).put("present_defunct_are_absence",false);
    }
    private static final class VerifiedRow {
        final Directory directory;final Identity identity;final String commandSha;final boolean inspected,presentDefunct;
        VerifiedRow(Directory directory,Identity identity,String commandSha,boolean inspected,boolean presentDefunct){
            this.directory=directory;this.identity=identity;this.commandSha=commandSha;this.inspected=inspected;this.presentDefunct=presentDefunct;
        }
        String canonical(){return identity.canonical()+":"+directory.uid+":"+directory.device+":"+directory.inode+":"+commandSha;}
    }
    private static final int MAX_EMPTY_CMDLINE_ATTEMPTS=3;
    /** Failure-only copies of the already verified row; never a new /proc read. */
    private static final class EmptyCommandRow {
        final Directory first,last;final Identity before,after;
        final byte[] beforeStat,beforeStatus,afterStat,afterStatus;
        EmptyCommandRow(Directory first,Identity before,byte[] beforeStat,byte[] beforeStatus,
                Directory last,Identity after,byte[] afterStat,byte[] afterStatus){
            this.first=first;this.last=last;
            this.before=new Identity(before.pid,before.ticks,before.flags,before.uids.clone());
            this.after=new Identity(after.pid,after.ticks,after.flags,after.uids.clone());
            this.beforeStat=beforeStat.clone();this.beforeStatus=beforeStatus.clone();
            this.afterStat=afterStat.clone();this.afterStatus=afterStatus.clone();
        }
        JSONObject evidence(int attempt)throws Exception{
            return new JSONObject().put("attempt",attempt).put("pid",before.pid).put("cmdline_bytes",0)
                    .put("before",identityEvidence(before,first)).put("after",identityEvidence(after,last))
                    .put("stat_before_sha256",ProfileIdentity.sha(beforeStat)).put("status_before_sha256",ProfileIdentity.sha(beforeStatus))
                    .put("stat_after_sha256",ProfileIdentity.sha(afterStat)).put("status_after_sha256",ProfileIdentity.sha(afterStatus));
        }
        private static JSONObject identityEvidence(Identity row,Directory directory)throws Exception{
            return new JSONObject().put("start_ticks",row.ticks).put("flags",row.flags)
                    .put("uids",new org.json.JSONArray(row.uids))
                    .put("directory",new JSONObject().put("uid",directory.uid).put("device",directory.device).put("inode",directory.inode));
        }
    }
    /** Same refusal code after the original three complete row attempts. */
    static final class CmdlineUnknown extends IOException {
        private static final long serialVersionUID=1L;
        private final EmptyCommandRow[] rows;
        private CmdlineUnknown(EmptyCommandRow[] rows){super("RECOVERY_PROC_CMDLINE_UNKNOWN");this.rows=rows.clone();}
        JSONObject diagnostic()throws Exception{
            org.json.JSONArray samples=new org.json.JSONArray();
            for(int i=0;i<rows.length;i++)samples.put(rows[i].evidence(i+1));
            JSONObject value=new JSONObject().put("schema","hepta.recovery.proc-cmdline-unknown.v1")
                    .put("error","RECOVERY_PROC_CMDLINE_UNKNOWN").put("complete_row_attempts",rows.length)
                    .put("samples",samples).put("additional_proc_reads",0).put("process_absence_verified",false)
                    .put("grants_action_authority",false);
            return value.toString().getBytes(StandardCharsets.UTF_8).length<=4096?value:null;
        }
    }
    private static VerifiedRow verifyRow(Proc proc,int pid,CensusScope request)throws Exception{
        Directory pinnedDirectory=null;Identity pinnedIdentity=null;EmptyCommandRow[] emptyRows=null;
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
                    checkCommand(command,before.flags,request.generation);
                    if(request.mobi!=null)request.mobi.command(command);
                    cmdSha=ProfileIdentity.sha(command);
                }
            }
            byte[] afterStat=proc.read(pid,"stat",STAT_MAX),afterStatus=proc.read(pid,"status",STATUS_MAX);
            Identity after=identity(afterStat,afterStatus,pid);
            // A known identity change must reject before any later directory disappearance.
            need(before.same(after),"RECOVERY_PROC_IDENTITY_CHANGED");
            Directory last=proc.directory(pid);
            need(first.same(last),"RECOVERY_PROC_IDENTITY_CHANGED");
            String mobiKernel=request.mobi==null?"":request.mobi.kernel(beforeStat,afterStat,before);
            if(emptyUnknown){
                String proved=presentDefunct(beforeStat,beforeStatus,command,afterStat,afterStatus,pid);
                if(proved!=null){
                    need(first.uid==before.uids[0],"RECOVERY_PROC_DEFUNCT_DIRECTORY_UID");
                    cmdSha=proved;emptyUnknown=false;presentDefunct=true;
                }
            }
            if(!emptyUnknown)return new VerifiedRow(first,before,cmdSha+mobiKernel,before.inspect(request.ownerUid),presentDefunct);
            // An unresolved empty command still requires a new complete row with
            // the same directory/start/UID identity. No absence is inferred.
            pinnedDirectory=first;pinnedIdentity=before;check(proc,request);
            if(emptyRows==null)emptyRows=new EmptyCommandRow[MAX_EMPTY_CMDLINE_ATTEMPTS];
            emptyRows[attempt]=new EmptyCommandRow(first,before,beforeStat,beforeStatus,last,after,afterStat,afterStatus);
        }
        throw new CmdlineUnknown(emptyRows);
    }
    private static void requireSelf(VerifiedRow row,SelfPin pin)throws IOException{
        for(int uid:row.identity.uids)need(uid==0,"RECOVERY_PROC_SELF_UID");
        need(!row.presentDefunct,"RECOVERY_PROC_SELF_DEFUNCT");
        pin.observe(row.directory,row.identity);
    }
    // The business checker brackets independent framework reads with two fresh censuses.
    // Within one census, reconcile only native-confirmed exit. Every PID in its final
    // listing has a double-read identity and a directory pin checked against that listing.
    static JSONObject captureBusiness(Proc proc,int self,int owner,String generation,long started,long deadline)throws Exception{
        return captureBusiness(proc,self,new CensusScope(owner,generation,started,deadline));
    }
    private static JSONObject captureBusiness(Proc proc,int self,CensusScope request)throws Exception{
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
            // Fully inspect new PIDs from this closing boundary now. Waiting for a
            // globally unchanged PID set can exhaust every wave on unrelated births.
            // No UID or command is exempt: each new row uses the original complete
            // identity/command checks, the same total bound and the same deadline.
            boolean closingDisappeared=false;
            for(int pid:closing){
                check(proc,request);if(rows.containsKey(pid))continue;
                need(!vanished.contains(pid),"RECOVERY_PROC_IDENTITY_CHANGED");
                need(++examined<=MAX_PROCESSES,"RECOVERY_PROC_ENUMERATION");
                try{
                    VerifiedRow row=verifyRow(proc,pid,request);
                    if(pid==self)requireSelf(row,selfPin);
                    rows.put(pid,row);
                }catch(ProcessGone gone){
                    confirmVanished(proc,pid,self,gone,vanished,request);
                    closingDisappeared=true;
                }
            }
            if(closingDisappeared){
                // A positive disappearance still needs a fresh boundary; a reused
                // PID, an unknown read, or an exhausted wave budget still refuses.
                current=listedPids(proc,request);continue;
            }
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
                    return new JSONObject().put("complete",true).put("old_creator_absent",true)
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
    private static final int MAX_BUSINESS_WAVES=6;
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
    /** A present exited record is not process absence. Require a single-thread
     * zombie in both complete kernel rows; a zombie group leader can otherwise
     * still have live siblings. Command text/comm is never an allowlist. */
    static String presentDefunct(byte[] beforeStat,byte[] beforeStatus,byte[] command,
            byte[] afterStat,byte[] afterStatus,int pid)throws Exception{
        if(command==null||command.length!=0)return null;
        String before=singleThreadDefunct(beforeStat,beforeStatus,pid);
        String after=singleThreadDefunct(afterStat,afterStatus,pid);
        if(before==null||after==null)return null;
        need(before.equals(after),"RECOVERY_PROC_IDENTITY_CHANGED");
        return "present-defunct:"+ProfileIdentity.sha(before+"\n"+ProfileIdentity.sha(beforeStat)+"\n"
                +ProfileIdentity.sha(beforeStatus)+"\n"+ProfileIdentity.sha(command)+"\n"
                +ProfileIdentity.sha(afterStat)+"\n"+ProfileIdentity.sha(afterStatus));
    }
    private static String singleThreadDefunct(byte[] statBytes,byte[] statusBytes,int pid)throws Exception{
        Identity row=identity(statBytes,statusBytes,pid);
        String stat=decode(statBytes),status=decode(statusBytes);
        String[] fields=stat.substring(stat.lastIndexOf(')')+2).trim().split("\\s+");
        if(!"Z".equals(fields[0])||!"1".equals(fields[17])||(row.flags&0x00000004L)==0
                ||(row.flags&PF_KTHREAD)!=0)return null;
        String state=null,threads=null,kthread=null,tracer=null,fdsize=null,parent=null;
        for(String line:status.split("\\n",-1)){
            if(line.startsWith("State:")){need(state==null,"RECOVERY_PROC_DEFUNCT_DUPLICATE");state=line.substring(6).trim();}
            else if(line.startsWith("Threads:")){need(threads==null,"RECOVERY_PROC_DEFUNCT_DUPLICATE");threads=line.substring(8).trim();}
            else if(line.startsWith("Kthread:")){need(kthread==null,"RECOVERY_PROC_DEFUNCT_DUPLICATE");kthread=line.substring(8).trim();}
            else if(line.startsWith("TracerPid:")){need(tracer==null,"RECOVERY_PROC_DEFUNCT_DUPLICATE");tracer=line.substring(10).trim();}
            else if(line.startsWith("FDSize:")){need(fdsize==null,"RECOVERY_PROC_DEFUNCT_DUPLICATE");fdsize=line.substring(7).trim();}
            else if(line.startsWith("PPid:")){need(parent==null,"RECOVERY_PROC_DEFUNCT_DUPLICATE");parent=line.substring(5).trim();}
        }
        if(!"Z (zombie)".equals(state)||!"1".equals(threads)||!"0".equals(kthread)
                ||!"0".equals(tracer)||!"0".equals(fdsize)||!fields[1].equals(parent))return null;
        for(int uid:row.uids)if(uid!=row.uids[0])return null;
        return row.canonical()+":parent="+decimal(fields[1])+":Z:threads=1:kthread=0:tracer=0:fdsize=0";
    }

    static void checkCommand(byte[] bytes,long flags,String generation)throws Exception{
        need(bytes!=null&&bytes.length<=CMDLINE_MAX,"RECOVERY_PROC_CMDLINE_BOUND");
        if(bytes.length==0){need((flags&PF_KTHREAD)!=0,"RECOVERY_PROC_CMDLINE_UNKNOWN");return;}
        need((flags&PF_KTHREAD)==0&&bytes[bytes.length-1]==0,"RECOVERY_PROC_CMDLINE_INCOMPLETE");
        String command=decode(bytes);
        String[] arguments=command.split("\\u0000",-1);int used=arguments.length;
        while(used>0&&arguments[used-1].isEmpty())used--;
        if(used==1&&arguments[0].matches("(?:.*/)?app_process(?:32|64)?"))
            throw new IOException("RECOVERY_PROC_BARE_APP_PROCESS_UNKNOWN");
        // Both exec'd app_process and a pending su -c / shell command retain these bytes.
        // Ambiguous broker identity also rejects; absence is never inferred from a truncated name.
        need(!command.contains(BROKER),"RECOVERY_BROKER_OR_CREATOR_STILL_VISIBLE");
        need(!command.contains(generation),"RECOVERY_OLD_GENERATION_STILL_VISIBLE");
    }
    static Identity identity(byte[] statBytes,byte[] statusBytes,int expected)throws Exception{
        need(statBytes!=null&&statBytes.length>0&&statBytes.length<=STAT_MAX
                &&statusBytes!=null&&statusBytes.length>0&&statusBytes.length<=STATUS_MAX,"RECOVERY_PROC_IDENTITY_BOUND");
        String stat=decode(statBytes),status=decode(statusBytes);
        need(stat.indexOf('\0')<0&&status.indexOf('\0')<0,"RECOVERY_PROC_IDENTITY_NUL");
        int open=stat.indexOf('('),close=stat.lastIndexOf(')');
        need(open>0&&close>open&&close+2<stat.length()&&stat.charAt(close+1)==' ',"RECOVERY_PROC_STAT_FORMAT");
        need(positive(stat.substring(0,open).trim())==expected,"RECOVERY_PROC_STAT_PID");
        String[] fields=stat.substring(close+2).trim().split("\\s+");
        need(fields.length>=20&&fields[0].length()==1,"RECOVERY_PROC_STAT_INCOMPLETE");
        // PID 1 / early kernel tasks may legitimately start at tick zero; the new checker still requires >0.
        long ticks=decimal(fields[19]),flags=decimal(fields[6]);
        int[] uids=null;boolean pid=false,tgid=false;
        for(String line:status.split("\\n",-1)){
            if(line.startsWith("Uid:")){
                need(uids==null,"RECOVERY_PROC_UID_DUPLICATE");String[] values=line.substring(4).trim().split("\\s+");
                need(values.length==4,"RECOVERY_PROC_UID_INCOMPLETE");uids=new int[4];
                for(int i=0;i<4;i++){long uid=decimal(values[i]);need(uid<=Integer.MAX_VALUE,"RECOVERY_PROC_UID_RANGE");uids[i]=(int)uid;}
            }else if(line.startsWith("Pid:")){
                need(!pid&&positive(line.substring(4).trim())==expected,"RECOVERY_PROC_STATUS_PID");pid=true;
            }else if(line.startsWith("Tgid:")){
                need(!tgid&&positive(line.substring(5).trim())==expected,"RECOVERY_PROC_STATUS_TGID");tgid=true;
            }
        }
        need(uids!=null&&pid&&tgid,"RECOVERY_PROC_IDENTITY_INCOMPLETE");
        return new Identity(expected,ticks,flags,uids);
    }
    private static long decimal(String value)throws IOException{
        try{need(value!=null&&value.matches("[0-9]{1,19}"),"RECOVERY_PROC_INTEGER");return Long.parseLong(value);}
        catch(NumberFormatException invalid){throw new IOException("RECOVERY_PROC_INTEGER_RANGE",invalid);}
    }
    private static int positive(String value)throws IOException{
        long result=decimal(value);need(result>0&&result<=Integer.MAX_VALUE,"RECOVERY_PROC_PID_RANGE");return (int)result;
    }
    private static String decode(byte[] bytes)throws Exception{
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
    }
    private static void check(Proc proc,CensusScope request)throws IOException{
        need(proc.now()>=request.started&&proc.now()<request.deadline,"RECOVERY_PROC_DEADLINE");
    }
    private static void need(boolean value,String reason)throws IOException{if(!value)throw new IOException(reason);}
}
