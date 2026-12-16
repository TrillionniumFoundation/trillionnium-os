package org.trillionnium.hepta.background;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import android.util.DisplayMetrics;
import android.view.Display;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;
import org.json.JSONArray;
import org.json.JSONObject;

/** App-owned, deadline-bound read-only checker for the typed bootstrap failure.
 * No Binder task effect, retained cleanup socket call, signal, input or journal write. */
public final class BootstrapProfileAbsenceMain {
    private BootstrapProfileAbsenceMain(){}
    public static void main(String[] args){
        final AtomicBoolean emitted=new AtomicBoolean();BootstrapProfileAbsenceRecovery.Request request=null;int exit=70;
        final ProfileRecoveryBootCount bootCount=new ProfileRecoveryBootCount(SystemClock::elapsedRealtime);
        try{
            need(android.os.Process.myUid()==0&&android.os.Build.VERSION.SDK_INT==36&&args.length==2&&"--request".equals(args[0]),"BOOTSTRAP_APP_ROOT_ARGUMENTS");
            final BootstrapProfileAbsenceRecovery.Manifest manifest=BootstrapProfileAbsenceRecovery.fromWire(args[1]);
            Thread watchdog=new Thread(()->{
                while(SystemClock.elapsedRealtime()<manifest.deadline){try{Thread.sleep(Math.max(1,Math.min(100,manifest.deadline-SystemClock.elapsedRealtime())));}catch(InterruptedException ignored){}}
                try{bootCount.abortForDeadline();}finally{try{emit(emitted,new JSONObject().put("schema",BootstrapProfileAbsenceRecovery.SCHEMA).put("request_id",manifest.requestId).put("cleanup_known",false).put("error","BOOTSTRAP_APP_DEADLINE"));}
                    catch(Throwable ignored){}Runtime.getRuntime().halt(70);}
            },"HeptaBootstrapAbsenceDeadline");watchdog.setDaemon(true);watchdog.start();
            manifest.requireClock(SystemClock.elapsedRealtime());need(bootCount.read(manifest.deadline)==manifest.boot,"BOOTSTRAP_APP_BOOT");
            if(Looper.getMainLooper()==null)Looper.prepareMainLooper();
            Object thread=Class.forName("android.app.ActivityThread").getMethod("systemMain").invoke(null);
            Context system=(Context)thread.getClass().getMethod("getSystemContext").invoke(thread);
            Context shell=system.createPackageContext("com.android.shell",0);
            JSONObject controller=RecoveryControllerIdentity.read(shell,manifest.ownerUid,manifest.deadline);
            need(BootstrapProfileAbsenceRecovery.same(controller,manifest.controller()),"BOOTSTRAP_APP_EXECUTING_INSTALLATION_CHANGED");
            OriginalReader originals=new OriginalReader(system,manifest);request=BootstrapProfileAbsenceRecovery.request(manifest,originals.readAll());
            request.requireFence(SystemClock.elapsedRealtime(),bootCount.read(request.deadline));
            Object atm=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
            Object wm=Class.forName("android.view.WindowManagerGlobal").getMethod("getWindowManagerService").invoke(null);
            DisplayManager dm=(DisplayManager)shell.getSystemService(Context.DISPLAY_SERVICE);
            need(atm!=null&&wm!=null&&dm!=null,"BOOTSTRAP_APP_FRAMEWORK_SERVICE");
            ProfilePackages pm=new ProfilePackages(shell);AndroidProc proc=new AndroidProc(request);long begin=SystemClock.elapsedRealtime();
            JSONObject before=sample(request,proc,pm,atm,wm,dm,true),after=sample(request,proc,pm,atm,wm,dm,false);
            originals.readAll();need(BootstrapProfileAbsenceRecovery.same(controller,RecoveryControllerIdentity.read(shell,request.ownerUid,request.deadline)),"BOOTSTRAP_APP_EXECUTING_INSTALLATION_CHANGED");
            int boot=bootCount.read(request.deadline);request.requireFence(SystemClock.elapsedRealtime(),boot);
            JSONObject proof=new JSONObject().put("schema",BootstrapProfileAbsenceRecovery.SCHEMA).put("source",BootstrapProfileAbsenceRecovery.SOURCE)
                    .put("request_id",request.requestId).put("task_id",request.taskId).put("generation",request.generation)
                    .put("owner_uid",request.ownerUid).put("owner_sha256",request.ownerSha256).put("journal_sha256",request.journalSha256)
                    .put("originals_sha256",request.originalsSha256).put("manifest_sha256",request.manifest.sha256).put("origin",request.origin.evidence())
                    .put("current_controller",controller).put("request_started_elapsed_ms",request.started).put("started_elapsed_ms",begin)
                    .put("finished_elapsed_ms",SystemClock.elapsedRealtime()).put("deadline_elapsed_ms",request.deadline)
                    .put("old_boot_count",request.oldBoot).put("current_boot_count",boot).put("before",before).put("after",after)
                    .put("current_absence_verified",true).put("cleanup_known",true).put("foreign_dormant_history_preserved",true).put("recovery_interval_physical_unchanged",true)
                    .put("historical_cleanup_known",false).put("native_app_session_created",false).put("model_generation",JSONObject.NULL)
                    .put("historical_model_exit_claimed",false).put("automatic_resume",false).put("broker_release_response",false)
                    .put("rewrites_original_task_result",false).put("acknowledges_control_session",false);
            BootstrapProfileAbsenceRecovery.validate(proof,request,SystemClock.elapsedRealtime(),boot);emit(emitted,proof);exit=0;
        }catch(Throwable failure){String code=failure.getMessage();if(code==null||!code.matches("[A-Z0-9_]{1,96}"))code="BOOTSTRAP_APP_UNAVAILABLE";
            try{emit(emitted,new JSONObject().put("schema",BootstrapProfileAbsenceRecovery.SCHEMA).put("request_id",request==null?JSONObject.NULL:request.requestId)
                    .put("cleanup_known",false).put("error",code));}catch(Throwable ignored){System.err.println("bootstrap_absence_output_failed");}}
        System.exit(exit);
    }
    private static JSONObject sample(BootstrapProfileAbsenceRecovery.Request r,AndroidProc proc,ProfilePackages pm,Object atm,Object wm,DisplayManager dm,boolean first)throws Exception{
        long begin=SystemClock.elapsedRealtime();JSONObject processes=first?processes(proc,r):null;
        ProfilePackages.Readback installation=pm.read(r.target.profile.userId,r.target.packageName,true,r.deadline);
        need(r.target.same(installation.target),"BOOTSTRAP_APP_TARGET_INSTALLATION_CHANGED");
        ProfileTaskPolicy.Snapshot live=ProfileTaskPlatform.targetSnapshot(atm,r.target,()->r.deadline);r.requireRecordedLiveAbsent(live);
        String raw=BackgroundTaskOrganizer.profileRecents(()->r.deadline);r.requireRecordedRecentsAbsent(raw);
        PublicProfileRecentHistory.Snapshot recents=PublicProfileRecentHistory.absence(raw,r.target);
        JSONObject displays=displays(dm,r),socket=socketAbsence(r);
        Map<Integer,String> physical=physical(wm,dm,r,()->r.deadline);
        JSONArray pids=recordedProcessesAbsent(r);
        if(!first)processes=processes(proc,r);
        r.manifest.requireClock(SystemClock.elapsedRealtime());
        return new JSONObject().put("started_elapsed_ms",begin).put("finished_elapsed_ms",SystemClock.elapsedRealtime())
                .put("process",processes).put("live",liveEvidence(live,r)).put("recents",new JSONObject(recents.evidence()))
                .put("displays",displays).put("physical",new JSONObject().put("schema",PublicOwnGroupPhysicalFence.BUSINESS_RECOVERY_SCHEMA).put("0",physical.get(0)).put("1",physical.get(1)))
                .put("target_sha256",installation.target.sha256).put("firmware_fingerprint_sha256",RecoveryControllerIdentity.firmwareFingerprintSha256())
                .put("retained_socket",socket).put("recorded_process_ids_absent",pids);
    }
    private static JSONObject processes(AndroidProc proc,BootstrapProfileAbsenceRecovery.Request r)throws Exception{
        return ProfileRecoveryProcesses.captureBusiness(proc,android.os.Process.myPid(),r.ownerUid,r.generation,r.started,r.deadline).put("model_worker_absent",true);
    }
    private static JSONArray recordedProcessesAbsent(BootstrapProfileAbsenceRecovery.Request r)throws Exception{
        JSONArray rows=new JSONArray();for(int pid:new int[]{8078,8097,8098}){
            r.manifest.requireClock(SystemClock.elapsedRealtime());
            try{Os.lstat("/proc/"+pid);throw new IOException("BOOTSTRAP_APP_RECORDED_PROCESS_PRESENT");}
            catch(ErrnoException gone){if(gone.errno!=OsConstants.ENOENT||gone.getSuppressed().length!=0)throw gone;}
            rows.put(pid);
        }return rows;
    }
    private static JSONObject liveEvidence(ProfileTaskPolicy.Snapshot s,BootstrapProfileAbsenceRecovery.Request r)throws Exception{
        r.requireRecordedLiveAbsent(s);TreeMap<Integer,String> roots=new TreeMap<Integer,String>(),leaves=new TreeMap<Integer,String>();
        for(ProfileTaskPolicy.Root row:s.roots)roots.put(row.id,row.id+":"+row.display+":"+row.user+":"+row.activities+":"+row.visible+":"+row.base+":"+row.top);
        for(ProfileTaskPolicy.Leaf row:s.leaves.values())leaves.put(row.id,row.id+":"+row.parent+":"+row.display+":"+row.user+":"+row.name);
        StringBuilder canonical=new StringBuilder("roots\n");for(String row:roots.values())canonical.append(row).append('\n');canonical.append("leaves\n");for(String row:leaves.values())canonical.append(row).append('\n');
        return new JSONObject().put("complete",true).put("root_count",roots.size()).put("leaf_count",leaves.size()).put("snapshot_sha256",ProfileIdentity.sha(canonical.toString()))
                .put("target_user_id",r.target.profile.userId).put("target_task_ids",new JSONArray()).put("all_task_ids",new JSONArray(new TreeSet<Integer>(s.allIds)))
                .put("recorded_owned_ids_absent",true).put("recorded_display_empty",true);
    }
    private static JSONObject displays(DisplayManager dm,BootstrapProfileAbsenceRecovery.Request r)throws Exception{
        Display[] all=dm.getDisplays((String)DisplayManager.class.getField("DISPLAY_CATEGORY_ALL_INCLUDING_DISABLED").get(null));
        need(all!=null&&all.length>=2&&all.length<=256,"BOOTSTRAP_APP_DISPLAY_CENSUS");
        Set<Integer> ids=new HashSet<Integer>();TreeMap<Integer,String> rows=new TreeMap<Integer,String>();
        for(Display d:all){need(d!=null&&d.isValid(),"BOOTSTRAP_APP_DISPLAY_UNKNOWN");int id=d.getDisplayId();String name=d.getName(),unique=(String)Display.class.getMethod("getUniqueId").invoke(d);
            need(id>=0&&ids.add(id)&&name!=null&&name.length()<=512&&name.indexOf('\0')<0&&unique!=null&&!unique.isEmpty()&&unique.length()<=1024,"BOOTSTRAP_APP_DISPLAY_IDENTITY");
            need(id!=r.displayId&&!r.displayName.equals(name)&&!r.origin.displayUniqueId.equals(unique),"BOOTSTRAP_APP_OWNED_DISPLAY_PRESENT");
            rows.put(id,id+":"+name+":"+unique+":"+d.getFlags()+":"+d.getState());
        }
        need(ids.contains(0)&&ids.contains(1),"BOOTSTRAP_APP_PHYSICAL_MISSING");StringBuilder raw=new StringBuilder();for(String row:rows.values())raw.append(row).append('\n');
        return new JSONObject().put("complete",true).put("count",rows.size()).put("snapshot_sha256",ProfileIdentity.sha(raw.toString()))
                .put("exact_name_absent",true).put("recorded_id_absent",true).put("including_disabled",true);
    }
    private static JSONObject socketAbsence(BootstrapProfileAbsenceRecovery.Request r)throws Exception{
        r.manifest.requireClock(SystemClock.elapsedRealtime());FileDescriptor fd=Os.open("/proc/net/unix",OsConstants.O_RDONLY|OsConstants.O_CLOEXEC|OsConstants.O_NOFOLLOW,0);Throwable primary=null;byte[] bytes;
        try{StructStat before=Os.fstat(fd);need(OsConstants.S_ISREG(before.st_mode),"BOOTSTRAP_APP_SOCKET_TYPE");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[8192];int n;
            while((n=Os.read(fd,block,0,block.length))>0){r.manifest.requireClock(SystemClock.elapsedRealtime());need(out.size()+n<=4194304,"BOOTSTRAP_APP_SOCKET_BOUND");out.write(block,0,n);}
            StructStat after=Os.fstat(fd);need(before.st_dev==after.st_dev&&before.st_ino==after.st_ino&&before.st_uid==after.st_uid&&before.st_mode==after.st_mode,"BOOTSTRAP_APP_SOCKET_CHANGED");bytes=out.toByteArray();
        }catch(Exception|Error e){primary=e;throw e;}finally{try{Os.close(fd);}catch(Exception|Error e){if(primary==null)throw e;if(primary!=e)primary.addSuppressed(e);}}
        JSONObject result=BootstrapProfileAbsenceRecovery.socketAbsence(bytes,r);r.manifest.requireClock(SystemClock.elapsedRealtime());return result;
    }
    /** Same original full physical read, with the new typed absence request. */
    private static Map<Integer,String> physical(Object wm,DisplayManager displays,BootstrapProfileAbsenceRecovery.Request r,LongSupplier deadline)throws Exception{
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> before=displayFacts(displays);
        Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        String activities=dump(am,new String[]{"-a","activities"},deadline),windows=dump(wm,new String[]{"-a","displays"},deadline),recents=dump(am,new String[]{"-a","recents"},deadline);
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> after=displayFacts(displays);
        for(int id:new int[]{0,1})need(before.get(id).data().equals(after.get(id).data()),"BOOTSTRAP_APP_PHYSICAL_CHANGED_DURING_READ");
        r.requireRecordedRecentsAbsent(recents);PublicProfileRecentHistory.absence(recents,r.target);
        Map<Integer,String> result=PublicOwnGroupPhysicalFence.captureBusinessRecovery(activities,windows,recents,after,r.target);
        r.manifest.requireClock(SystemClock.elapsedRealtime());return result;
    }
    private static final class OriginalReader {
        final BootstrapProfileAbsenceRecovery.Manifest manifest;final File root,task;final String rootKey,taskKey;
        OriginalReader(Context system,BootstrapProfileAbsenceRecovery.Manifest m)throws Exception{
            manifest=m;android.content.pm.ApplicationInfo app=system.getPackageManager().getApplicationInfo(BootstrapProfileAbsenceRecovery.CONTROLLER,0);
            need(app.uid==m.ownerUid&&app.dataDir!=null,"BOOTSTRAP_APP_PRIVATE_ROOT");root=new File(app.dataDir,"files").getCanonicalFile();rootKey=directory(root);
            task=new File(root,"control-tasks/"+m.taskId);taskKey=directory(task);membership();
        }
        Map<String,byte[]> readAll()throws Exception{membership();Map<String,byte[]> files=new TreeMap<String,byte[]>();for(String path:manifest.paths())files.put(path,read(path));membership();return files;}
        private void membership()throws Exception{
            check();need(rootKey.equals(directory(root))&&taskKey.equals(directory(task)),"BOOTSTRAP_APP_DIRECTORY_CHANGED");
            String[] rows=task.list();need(rows!=null&&rows.length==8,"BOOTSTRAP_APP_TASK_MEMBERSHIP");
            TreeSet<String> actual=new TreeSet<String>();for(String row:rows)need(actual.add(row),"BOOTSTRAP_APP_TASK_MEMBERSHIP");
            need(actual.equals(manifest.taskFiles()),"BOOTSTRAP_APP_TASK_MEMBERSHIP");
            absent(new File(root,"control-session.json.bak"));absent(new File(root,"control-session.json.new"));
        }
        private String directory(File path)throws Exception{
            check();need(path.getAbsoluteFile().equals(path.getCanonicalFile()),"BOOTSTRAP_APP_PRIVATE_DIRECTORY_ALIAS");
            StructStat s=Os.lstat(path.getPath());need(OsConstants.S_ISDIR(s.st_mode)&&s.st_uid==manifest.ownerUid&&(s.st_mode&0777)==0700,"BOOTSTRAP_APP_PRIVATE_DIRECTORY_OWNER");
            return s.st_dev+":"+s.st_ino+":"+s.st_uid+":"+s.st_mode;
        }
        private byte[] read(String relative)throws Exception{
            int limit=BootstrapProfileAbsenceRecovery.limit(relative);File file=new File(root,relative);need(file.getAbsoluteFile().equals(file.getCanonicalFile()),"BOOTSTRAP_APP_PRIVATE_FILE_ALIAS");
            File parent=file.getParentFile();while(!parent.equals(root)){directory(parent);parent=parent.getParentFile();need(parent!=null,"BOOTSTRAP_APP_PRIVATE_PARENT");}
            JSONObject expected=manifest.descriptor(relative);FileDescriptor fd=Os.open(file.getPath(),OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);Throwable primary=null;
            try{StructStat first=Os.fstat(fd);need(OsConstants.S_ISREG(first.st_mode)&&first.st_size>0&&first.st_size<=limit&&first.st_uid==manifest.ownerUid&&(first.st_mode&0777)==0600&&first.st_nlink==1,"BOOTSTRAP_APP_PRIVATE_FILE_OWNER");
                ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[65536];int n;while((n=Os.read(fd,block,0,block.length))>0){check();need(out.size()+n<=limit,"BOOTSTRAP_APP_PRIVATE_FILE_BOUND");out.write(block,0,n);}
                byte[] raw=out.toByteArray();JSONObject observed=descriptor(first,raw);
                need(BootstrapProfileAbsenceRecovery.same(expected,observed)&&BootstrapProfileAbsenceRecovery.same(observed,descriptor(Os.fstat(fd),raw))
                        &&BootstrapProfileAbsenceRecovery.same(observed,descriptor(Os.lstat(file.getPath()),raw)),"BOOTSTRAP_APP_PRIVATE_FILE_CHANGED");
                BootstrapProfileAbsenceRecovery.requireFixed(relative,raw);check();return raw;
            }catch(Exception|Error e){primary=e;throw e;}finally{try{Os.close(fd);}catch(Exception|Error e){if(primary==null)throw e;if(primary!=e)primary.addSuppressed(e);}}
        }
        private void absent(File file)throws Exception{try{Os.lstat(file.getPath());throw new IOException("BOOTSTRAP_APP_UNCOMMITTED_SOURCE");}catch(ErrnoException e){if(e.errno!=OsConstants.ENOENT)throw e;}check();}
        private void check()throws Exception{manifest.requireClock(SystemClock.elapsedRealtime());}
    }
    private static JSONObject descriptor(StructStat s,byte[] raw)throws Exception{
        need(s.st_size==raw.length,"BOOTSTRAP_APP_PRIVATE_FILE_SIZE");return new JSONObject().put("bytes",raw.length).put("sha256",ProfileIdentity.sha(raw)).put("device",s.st_dev).put("inode",s.st_ino)
                .put("uid",s.st_uid).put("gid",s.st_gid).put("mode",s.st_mode).put("nlink",s.st_nlink).put("mtime_seconds",time(s,"st_mtim","tv_sec")).put("mtime_nanos",time(s,"st_mtim","tv_nsec"))
                .put("ctime_seconds",time(s,"st_ctim","tv_sec")).put("ctime_nanos",time(s,"st_ctim","tv_nsec"));
    }
    private static long time(StructStat s,String field,String part)throws Exception{Object t=StructStat.class.getField(field).get(s);need(t!=null,"BOOTSTRAP_APP_STAT_TIME");Object n=t.getClass().getField(part).get(t);need(n instanceof Long,"BOOTSTRAP_APP_STAT_TIME");return(Long)n;}
    private static void need(boolean b,String code)throws IOException{BootstrapProfileAbsenceRecovery.need(b,code);}
    private static void emit(AtomicBoolean emitted,JSONObject proof){if(emitted.compareAndSet(false,true)){System.out.println(proof.toString());System.out.flush();}}
    private static final class AndroidProc implements ProfileRecoveryProcesses.Proc {
        final BootstrapProfileAbsenceRecovery.Request request;
        AndroidProc(BootstrapProfileAbsenceRecovery.Request request){this.request=request;}
        public long now(){return SystemClock.elapsedRealtime();}
        public String[] entries()throws Exception{check();String[] rows=new File("/proc").list();
            ProfilePrelaunchRecovery.need(rows!=null,"RECOVERY_PROC_ENUMERATION");return rows;}
        public ProfileRecoveryProcesses.Directory directory(int pid)throws Exception{
            check();StructStat s;
            try{s=Os.lstat("/proc/"+pid);}
            catch(ErrnoException failure){
                if(failure.errno==OsConstants.ENOENT&&failure.getSuppressed().length==0)
                    throw new ProfileRecoveryProcesses.ProcessGone(pid,failure);
                throw failure;
            }
            ProfilePrelaunchRecovery.need(OsConstants.S_ISDIR(s.st_mode),"RECOVERY_PROC_NOT_DIRECTORY");
            return new ProfileRecoveryProcesses.Directory(s.st_uid,s.st_dev,s.st_ino);
        }
        public byte[] read(int pid,String leaf,int maximum)throws Exception{
            check();ProfilePrelaunchRecovery.need("stat".equals(leaf)||"status".equals(leaf)||"cmdline".equals(leaf),"RECOVERY_PROC_LEAF");
            FileDescriptor fd=open(pid,leaf);
            Throwable primary=null;
            try{
                ByteArrayOutputStream output=new ByteArrayOutputStream();
                StructStat before=Os.fstat(fd);ProfilePrelaunchRecovery.need(OsConstants.S_ISREG(before.st_mode),"RECOVERY_PROC_FILE_TYPE");
                byte[] buffer=new byte[4096];int count;
                while((count=Os.read(fd,buffer,0,buffer.length))>0){check();ProfilePrelaunchRecovery.need(output.size()+count<=maximum,"RECOVERY_PROC_FILE_BOUND");output.write(buffer,0,count);}
                StructStat after=Os.fstat(fd);
                ProfilePrelaunchRecovery.need(before.st_dev==after.st_dev&&before.st_ino==after.st_ino&&before.st_uid==after.st_uid
                        &&before.st_mode==after.st_mode,"RECOVERY_PROC_FILE_CHANGED");check();byte[] raw=output.toByteArray();
                if("cmdline".equals(leaf)&&raw.length>0){
                    String command=java.nio.charset.StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(raw)).toString();
                    need(!command.contains("libhepta_local_runner.so")&&!command.contains(org.trillionnium.hepta.local.VlmPins.WORKER),
                            "BUSINESS_MODEL_WORKER_STILL_VISIBLE");
                }
                return raw;
            }catch(Exception|Error failure){primary=failure;throw failure;}
            finally{
                try{Os.close(fd);}
                catch(Exception|Error closeFailure){
                    if(primary==null)throw closeFailure;
                    if(closeFailure!=primary)primary.addSuppressed(closeFailure);
                }
            }
        }
        private FileDescriptor open(int pid,String leaf)throws Exception{
            try{return Os.open("/proc/"+pid+"/"+leaf,
                    OsConstants.O_RDONLY|OsConstants.O_CLOEXEC|OsConstants.O_NOFOLLOW,0);}
            catch(ErrnoException failure){
                // No FD was acquired. A missing leaf alone does not establish process exit.
                if((failure.errno==OsConstants.ENOENT||failure.errno==OsConstants.ESRCH)
                        &&failure.getSuppressed().length==0){
                    check();
                    try{Os.lstat("/proc/"+pid);}
                    catch(ErrnoException confirmation){
                        if(confirmation.errno==OsConstants.ENOENT&&confirmation.getSuppressed().length==0){
                            check();throw new ProfileRecoveryProcesses.ProcessGone(pid,failure);
                        }
                        if(confirmation!=failure)failure.addSuppressed(confirmation);
                    }
                }
                throw failure;
            }
        }
        private void check()throws IOException{
            ProfilePrelaunchRecovery.need(now()>=request.started&&now()<request.deadline,"RECOVERY_PROC_DEADLINE");
        }
    }
    private static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> displayFacts(DisplayManager manager)throws Exception{
        Display[] all=manager.getDisplays();if(all==null||all.length<2||all.length>32)throw new IOException("PUBLIC_AUDIT_PHYSICAL_CENSUS_UNAVAILABLE");
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> result=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        for(Display display:all){
            if(display==null||!display.isValid())throw new IOException("PUBLIC_AUDIT_PHYSICAL_DISPLAY_UNAVAILABLE");
            int id=display.getDisplayId(),type=(Integer)Display.class.getMethod("getType").invoke(display);
            if(id!=0&&id!=1){if(type!=5)throw new IOException("PUBLIC_AUDIT_UNREVIEWED_PHYSICAL_DISPLAY");continue;}
            DisplayMetrics metrics=new DisplayMetrics();display.getRealMetrics(metrics);
            String unique=(String)Display.class.getMethod("getUniqueId").invoke(display);
            PublicOwnGroupPhysicalFence.DisplayFacts row=new PublicOwnGroupPhysicalFence.DisplayFacts(id,unique,type,display.getState(),display.getRotation(),metrics.widthPixels,metrics.heightPixels);
            if(result.put(id,row)!=null)throw new IOException("PUBLIC_AUDIT_PHYSICAL_DISPLAY_DUPLICATE");
        }
        if(result.size()!=2||!result.containsKey(0)||!result.containsKey(1))throw new IOException("PUBLIC_AUDIT_PHYSICAL_CENSUS_UNAVAILABLE");return result;
    }
    private static String dump(Object service,String[] arguments,LongSupplier deadline)throws Exception{
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong()||!(service instanceof IInterface))throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_UNAVAILABLE");
        IBinder binder=((IInterface)service).asBinder();if(binder==null)throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_UNAVAILABLE");
        final ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        final AtomicReference<Throwable> failure=new AtomicReference<Throwable>();
        Thread reader=new Thread(()->{
            try(ParcelFileDescriptor.AutoCloseInputStream input=new ParcelFileDescriptor.AutoCloseInputStream(pipe[0])){
                byte[] buffer=new byte[8192];int count;
                while((count=input.read(buffer))!=-1){if(bytes.size()+count>2*1024*1024)throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_SIZE");bytes.write(buffer,0,count);}
            }catch(Throwable error){failure.set(error);}
        },"HeptaPublicPhysicalAuditRead");reader.setDaemon(true);reader.start();
        try{binder.dump(pipe[1].getFileDescriptor(),arguments);}finally{pipe[1].close();}
        long remaining=deadline.getAsLong()-SystemClock.elapsedRealtime();if(remaining>0)reader.join(remaining);
        if(reader.isAlive()){pipe[0].close();throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_DEADLINE");}
        if(failure.get()!=null)throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_FAILED",failure.get());
        if(SystemClock.elapsedRealtime()>=deadline.getAsLong())throw new IOException("PUBLIC_AUDIT_PHYSICAL_DUMP_DEADLINE");
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
    }
}
