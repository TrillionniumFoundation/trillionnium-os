package org.trillionnium.hepta.background;

import android.content.Context;
import android.os.Looper;
import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/** Read-only current worker absence. No worker signal, task, display or private write. */
public final class LocalToolBenchmarkRecoveryMain {
    private LocalToolBenchmarkRecoveryMain(){}
    private static void need(boolean b,String code)throws Exception{LocalToolBenchmarkRecoveryContract.need(b,code);}
    public static void main(String[] args){
        AtomicBoolean emitted=new AtomicBoolean();String request=null;int exit=70;
        ProfileRecoveryBootCount bootReader=new ProfileRecoveryBootCount(SystemClock::elapsedRealtime);
        try{
            need(args.length==14&&"--owner-uid".equals(args[0])&&"--journal-sha256".equals(args[2])
                    &&"--request-id".equals(args[4])&&"--started".equals(args[6])&&"--boot".equals(args[8])
                    &&"--caller-pid".equals(args[10])&&"--caller-start".equals(args[12])
                    &&android.os.Process.myUid()==0,"BENCH_RECOVERY_ARGUMENTS");
            int owner=Integer.parseInt(args[1]),boot=Integer.parseInt(args[9]),caller=Integer.parseInt(args[11]);
            long ticks=Long.parseLong(args[13]),started=Long.parseLong(args[7]);
            long deadline=Math.addExact(started,LocalToolBenchmarkRecoveryContract.LIMIT_MS);
            request=args[5];String hash=args[3];final String requestId=request;
            need(owner>=10000&&owner<90000&&boot>=0&&caller>1&&ticks>0&&ProfileIdentity.hash(hash)
                    &&ProfileIdentity.uuid(request)&&SystemClock.elapsedRealtime()>=started&&SystemClock.elapsedRealtime()<deadline,
                    "BENCH_RECOVERY_REQUEST");
            Thread watchdog=new Thread(()->{
                while(SystemClock.elapsedRealtime()<deadline)try{Thread.sleep(Math.max(1,Math.min(100,deadline-SystemClock.elapsedRealtime())));}
                    catch(InterruptedException ignored){}
                try{bootReader.abortForDeadline();}finally{emitFailure(emitted,requestId,"BENCH_RECOVERY_DEADLINE");Runtime.getRuntime().halt(70);}
            },"HeptaBenchmarkAbsenceDeadline");watchdog.setDaemon(true);watchdog.start();
            if(Looper.getMainLooper()==null)Looper.prepareMainLooper();
            Object thread=Class.forName("android.app.ActivityThread").getMethod("systemMain").invoke(null);
            Context system=(Context)thread.getClass().getMethod("getSystemContext").invoke(thread);
            Context shell=system.createPackageContext("com.android.shell",0);
            android.content.pm.ApplicationInfo app=shell.getPackageManager().getApplicationInfo("org.trillionnium.hepta.local",0);
            need(app.uid==owner&&app.dataDir!=null,"BENCH_RECOVERY_APP_UID");
            File root=new File(app.dataDir,"files").getCanonicalFile();StructStat rootStat=Os.lstat(root.getPath());
            need(OsConstants.S_ISDIR(rootStat.st_mode)&&rootStat.st_uid==owner,"BENCH_RECOVERY_PRIVATE_ROOT");
            File path=new File(root,LocalToolBenchmarkRecoveryContract.PENDING);byte[] original=privateFile(path,owner,deadline);
            LocalToolBenchmarkRecoveryContract.Original o=new LocalToolBenchmarkRecoveryContract.Original(original,owner);
            need(hash.equals(o.sha),"BENCH_RECOVERY_ORIGINAL_CHANGED");
            need(bootReader.read(deadline)==boot,"BENCH_RECOVERY_BOOT_CHANGED");String bootId=bootId(deadline);
            JSONObject controller=RecoveryControllerIdentity.read(shell,owner,deadline);
            JSONObject before=sample(o,caller,ticks,started,deadline);
            long pauseUntil=SystemClock.elapsedRealtime()+LocalToolBenchmarkRecoveryContract.SAMPLE_GAP_MS;
            while(SystemClock.elapsedRealtime()<pauseUntil){need(SystemClock.elapsedRealtime()<deadline,"BENCH_RECOVERY_DEADLINE");
                Thread.sleep(Math.max(1,Math.min(100,pauseUntil-SystemClock.elapsedRealtime())));}
            JSONObject after=sample(o,caller,ticks,started,deadline);
            need(Arrays.equals(original,privateFile(path,owner,deadline)),"BENCH_RECOVERY_ORIGINAL_CHANGED");
            need(controller.toString().equals(RecoveryControllerIdentity.read(shell,owner,deadline).toString()),
                    "BENCH_RECOVERY_CONTROLLER_CHANGED");
            need(bootReader.read(deadline)==boot&&bootId.equals(bootId(deadline)),"BENCH_RECOVERY_BOOT_CHANGED");
            JSONObject proof=new JSONObject().put("schema",LocalToolBenchmarkRecoveryContract.SCHEMA).put("request_id",request)
                    .put("benchmark_id",o.benchmark).put("journal_sha256",hash).put("owner_uid",owner)
                    .put("caller_pid",caller).put("caller_start_ticks",ticks).put("current_boot_count",boot).put("current_boot_id",bootId)
                    .put("request_started_elapsed_ms",started).put("deadline_elapsed_ms",deadline)
                    .put("finished_elapsed_ms",SystemClock.elapsedRealtime()).put("current_controller",controller)
                    .put("before",before).put("after",after).put("current_workers_absent",true)
                    .put("original_cleanup_rewritten",false).put("historical_native_exit_asserted",false)
                    .put("grants_action_authority",false).put("automatic_resume",false).put("input_count",0)
                    .put("original_app_relation",o.originalLifetime(bootId,caller,ticks)
                            ?"same_original_app_lifetime":"original_app_identity_absent");
            LocalToolBenchmarkRecoveryContract.require(proof,o,request,boot,bootId,started,SystemClock.elapsedRealtime(),caller,ticks);
            emit(emitted,proof);exit=0;
        }catch(Throwable failure){
            String message=failure.getMessage();emitFailure(emitted,request,
                    message!=null&&message.matches("[A-Z0-9_]{1,96}")?message:"BENCH_RECOVERY_UNAVAILABLE");
        }
        System.exit(exit);
    }
    private static JSONObject sample(LocalToolBenchmarkRecoveryContract.Original original,int caller,long ticks,long started,long deadline)throws Exception{
        long began=SystemClock.elapsedRealtime();AndroidProc proc=new AndroidProc(started,deadline,original,caller,ticks);
        JSONObject census=ProfileRecoveryProcesses.captureBusiness(proc,android.os.Process.myPid(),original.uid,original.generation,started,deadline);
        proc.requireCaller();
        return new JSONObject().put("started_elapsed_ms",began).put("finished_elapsed_ms",SystemClock.elapsedRealtime())
                .put("processes",census).put("only_current_app_uid_process",true).put("caller_pid",caller)
                .put("caller_start_ticks",ticks).put("caller_cmdline_sha256",proc.callerCommandSha).put("model_markers_absent",true);
    }
    private static String bootId(long deadline)throws Exception{
        FileDescriptor fd=Os.open("/proc/sys/kernel/random/boot_id",OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
        try{
            byte[] b=new byte[81];int n=Os.read(fd,b,0,b.length);
            need(n==37&&b[36]=='\n'&&Os.read(fd,b,37,1)==0&&SystemClock.elapsedRealtime()<deadline,"BENCH_RECOVERY_BOOT_ID");
            String value=new String(b,0,36,StandardCharsets.US_ASCII);need(ProfileIdentity.uuid(value),"BENCH_RECOVERY_BOOT_ID");return value;
        }finally{Os.close(fd);}
    }
    private static byte[] privateFile(File path,int owner,long deadline)throws Exception{
        FileDescriptor fd=Os.open(path.getPath(),OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);Throwable primary=null;
        try{StructStat a=Os.fstat(fd);need(OsConstants.S_ISREG(a.st_mode)&&a.st_uid==owner&&a.st_nlink==1&&(a.st_mode&0777)==0600
                    &&a.st_size>0&&a.st_size<=LocalToolBenchmarkRecoveryContract.MAX_PENDING,"EXPLICIT_RECOVERY_PRIVATE_FILE");
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
            while((n=Os.read(fd,b,0,b.length))>0){need(SystemClock.elapsedRealtime()<deadline&&out.size()+n<=LocalToolBenchmarkRecoveryContract.MAX_PENDING,"EXPLICIT_RECOVERY_PRIVATE_BOUND");out.write(b,0,n);}
            need(out.size()==a.st_size&&same(a,Os.fstat(fd))&&same(a,Os.lstat(path.getPath())),"EXPLICIT_RECOVERY_PRIVATE_CHANGED");return out.toByteArray();
        }catch(Exception|Error e){primary=e;throw e;}finally{try{Os.close(fd);}catch(Exception|Error e){if(primary==null)throw e;primary.addSuppressed(e);}}
    }
    private static boolean same(StructStat a,StructStat b)throws Exception{return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_uid==b.st_uid&&a.st_gid==b.st_gid
            &&a.st_mode==b.st_mode&&a.st_nlink==b.st_nlink&&a.st_size==b.st_size&&a.st_mtime==b.st_mtime&&a.st_ctime==b.st_ctime
            &&time(a,"st_mtim").equals(time(b,"st_mtim"))&&time(a,"st_ctim").equals(time(b,"st_ctim"));}
    private static String time(StructStat stat,String name)throws Exception{
        Object value=StructStat.class.getField(name).get(stat);need(value!=null,"EXPLICIT_RECOVERY_STAT_UNKNOWN");
        Object seconds=value.getClass().getField("tv_sec").get(value),nanos=value.getClass().getField("tv_nsec").get(value);
        need(seconds instanceof Long&&nanos instanceof Long&&(Long)nanos>=0&&(Long)nanos<1000000000L,"EXPLICIT_RECOVERY_STAT_UNKNOWN");
        return seconds+":"+nanos;
    }

    private static void emitFailure(AtomicBoolean emitted,String request,String error){
        try{emit(emitted,new JSONObject().put("schema",LocalToolBenchmarkRecoveryContract.SCHEMA)
                .put("request_id",request==null?JSONObject.NULL:request).put("current_workers_absent",false).put("error",error));}
        catch(Throwable ignored){}
    }
    private static void emit(AtomicBoolean emitted,JSONObject value){
        if(emitted.compareAndSet(false,true)){System.out.println(value);System.out.flush();}
    }
    private static final class AndroidProc implements ProfileRecoveryProcesses.Proc {
        final long started,deadline,ticks;final int caller;final LocalToolBenchmarkRecoveryContract.Original original;
        final Map<Integer,byte[]> stats=new HashMap<>();String callerCommandSha;boolean callerIdentity;
        AndroidProc(long started,long deadline,LocalToolBenchmarkRecoveryContract.Original original,int caller,long ticks){
            this.started=started;this.deadline=deadline;this.original=original;this.caller=caller;this.ticks=ticks;
        }
        public long now(){return SystemClock.elapsedRealtime();}
        void check()throws Exception{need(now()>=started&&now()<deadline,"BENCH_RECOVERY_PROC_DEADLINE");}
        void requireCaller()throws Exception{need(callerIdentity&&callerCommandSha!=null,"BENCH_RECOVERY_CALLER_MISSING");}
        public String[] entries()throws Exception{check();String[] rows=new File("/proc").list();need(rows!=null,"RECOVERY_PROC_ENUMERATION");return rows;}
        public ProfileRecoveryProcesses.Directory directory(int pid)throws Exception{
            check();try{StructStat s=Os.lstat("/proc/"+pid);need(OsConstants.S_ISDIR(s.st_mode),"RECOVERY_PROC_NOT_DIRECTORY");
                return new ProfileRecoveryProcesses.Directory(s.st_uid,s.st_dev,s.st_ino);}
            catch(ErrnoException error){if(error.errno==OsConstants.ENOENT&&error.getSuppressed().length==0)
                throw new ProfileRecoveryProcesses.ProcessGone(pid,error);throw error;}
        }
        public byte[] read(int pid,String leaf,int max)throws Exception{
            check();need(Arrays.asList("stat","status","cmdline").contains(leaf),"RECOVERY_PROC_LEAF");FileDescriptor fd;
            try{fd=Os.open("/proc/"+pid+"/"+leaf,OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);}
            catch(ErrnoException error){
                if((error.errno==OsConstants.ENOENT||error.errno==OsConstants.ESRCH)&&error.getSuppressed().length==0){
                    try{Os.lstat("/proc/"+pid);}catch(ErrnoException gone){
                        if(gone.errno==OsConstants.ENOENT&&gone.getSuppressed().length==0){check();throw new ProfileRecoveryProcesses.ProcessGone(pid,error);}
                        error.addSuppressed(gone);
                    }
                }throw error;
            }
            Throwable primary=null;
            try{
                StructStat a=Os.fstat(fd);need(OsConstants.S_ISREG(a.st_mode),"RECOVERY_PROC_FILE_TYPE");
                ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;
                while((n=Os.read(fd,b,0,b.length))>0){check();need(out.size()+n<=max,"RECOVERY_PROC_FILE_BOUND");out.write(b,0,n);}
                StructStat z=Os.fstat(fd);
                need(a.st_dev==z.st_dev&&a.st_ino==z.st_ino&&a.st_uid==z.st_uid&&a.st_mode==z.st_mode,"RECOVERY_PROC_FILE_CHANGED");
                check();byte[] bytes=out.toByteArray();
                if("stat".equals(leaf))stats.put(pid,bytes);
                else if("status".equals(leaf)){
                    ProfileRecoveryProcesses.Identity row=ProfileRecoveryProcesses.identity(stats.get(pid),bytes,pid);
                    boolean own=LocalToolBenchmarkRecoveryContract.requireProcessIdentity(original,caller,ticks,
                            bootId(deadline),pid,row.ticks,row.uids);
                    if(own)callerIdentity=true;
                }else{
                    LocalToolBenchmarkRecoveryContract.requireCommand(original,pid,caller,bytes);
                    if(pid==caller)callerCommandSha=ExplicitReadOnlyContract.sha(bytes);
                }
                return bytes;
            }catch(Exception|Error e){primary=e;throw e;}
            finally{try{Os.close(fd);}catch(Exception|Error e){if(primary==null)throw e;primary.addSuppressed(e);}}
        }
    }
}
