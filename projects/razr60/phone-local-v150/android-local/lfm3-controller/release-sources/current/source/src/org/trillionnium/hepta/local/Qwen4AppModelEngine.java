package org.trillionnium.hepta.local;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.system.Os;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;
import org.trillionnium.hepta.mobi048.Qwen4AppOwnedBridgeMain;
import org.trillionnium.hepta.mobi048.Qwen4Files;
import org.trillionnium.hepta.mobi048.Qwen4SidecarTransaction;
import org.trillionnium.hepta.mobi048.Qwen4SidecarRecovery;
import org.trillionnium.hepta.mobi048.AndroidQwen4FileOps;
import org.trillionnium.hepta.mobi048.AndroidQwen4AppMemoryMonitor;
import org.trillionnium.hepta.mobi048.Qwen4DiskAdmission;

/** One direct child launched by the normal App; never loads the 048 native runtime in this process. */
public final class Qwen4AppModelEngine implements AutoCloseable {
    private static final long MIN_AVAILABLE_BYTES=8421225472L;
    private final LocalProbeApplication app;private final LocalModelEngine broker;
    private final File files,root,journal,latch;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private volatile LocalModelEngine.ExternalRunLease active;
    private volatile boolean blocked,closed,recovering;private volatile String recoveryMessage="";
    private volatile Result lastResult;
    Qwen4AppModelEngine(LocalProbeApplication application,LocalModelEngine engine){
        app=application;broker=engine;
        try{files=app.getFilesDir().getCanonicalFile();}catch(IOException ex){throw new IllegalStateException(ex);}
        root=new File(files,"mobi048-qwen4-app-owned");journal=new File(files,"mobi048-qwen4-app-session.json");latch=new File(files,"mobi048-qwen4-app-interrupted.json");
        recover();
    }
    public interface Listener{void onFinished(Result result);}
    public static final class Result{
        public final String runId,status,rawText;public final File runDirectory;public final boolean cleanupKnown,bridgeLifecycleCompleted;
        public final Integer exitCode;public final JSONObject receipt;
        Result(String id,String state,String raw,File dir,boolean clean,boolean completed,Integer code,JSONObject record){
            runId=id;status=state;rawText=raw;runDirectory=dir;cleanupKnown=clean;bridgeLifecycleCompleted=completed;exitCode=code;receipt=record;
        }
    }
    public boolean isBusy(){return active!=null||recovering;}
    public boolean isBlocked(){return blocked;}
    public String recoveryMessage(){return active!=null&&blocked?recoveryMessage+" 请先停止并正常重启应用，再在此确认中断。":recoveryMessage;}
    public Result lastResult(){return lastResult;}
    boolean ownsReservation(String id){LocalModelEngine.ExternalRunLease l=active;return l!=null&&l.requestId().equals(id);}
    public void cancelActive(){LocalModelEngine.ExternalRunLease l=active;if(l!=null)l.cancel();}

    boolean hasExternalReservation(){return active!=null;}
    boolean recoveryAvailable(){return blocked&&!closed&&active==null&&!recovering;}
    boolean recoveryInProgress(){return recovering&&!closed&&blocked&&active==null;}
    public boolean canAcknowledgeInterruption(){return app.canAcknowledgeQwen4Recovery();}
    public interface RecoveryListener{void onRecoveryFinished(String message,boolean blocked);}
    /** Called only by the positive button of the visible Qwen4 owner confirmation. */
    public void acknowledgeInterruptionFromOwnerButton(RecoveryListener listener)throws Exception{
        if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("Qwen4 recovery requires the App main thread");
        if(listener==null||!app.canAcknowledgeQwen4Recovery())throw new IllegalStateException("Qwen4当前不能确认中断；请先等待其它工作退出");
        final LocalProbeApplication.Qwen4RecoveryReservation[] owned=new LocalProbeApplication.Qwen4RecoveryReservation[1];
        try{
            RecoveryDispatch.<RecoveryJournalTransaction.Proof>start(()->{
                owned[0]=app.reserveQwen4Recovery();recovering=true;
                recoveryMessage="正在保存Qwen4中断记录并核验当前本应用进程；旧推理不会重放。";return owned[0];
            },worker,runnable->{if(!main.post(runnable))throw new java.util.concurrent.RejectedExecutionException("main handler unavailable");},
            ()->{
                owned[0].check();
                Qwen4RecoveryStore store=new Qwen4RecoveryStore(app);
                try(Qwen4RecoveryStore.Lock held=store.lock()){
                    Qwen4RecoveryEvidence evidence=Qwen4RecoveryEvidence.capture(app,store);
                    java.util.List<RecoveryQuiescence.Sample> samples=RecoveryProcessInventory.awaitInitial(app);
                    evidence.check();owned[0].check();
                    byte[] historical=org.trillionnium.hepta.mobi048.StrictJson.write(evidence.record).getBytes(StandardCharsets.UTF_8);
                    String historySha=MobiMindContract.sha(historical),dir="session-acknowledgements/"+owned[0].transactionId()+"/";
                    store.create(dir+"HISTORICAL.json",historical);store.sync();
                    final Qwen4Files.Scope metadataScope=Qwen4Files.Scope.production(new AndroidQwen4FileOps());
                    Qwen4Files.Guard modelGuard=phase->{owned[0].check();evidence.check();};
                    final Qwen4Files.Snapshot closure=Qwen4SidecarRecovery.recover(metadataScope,owned[0].transactionId(),
                        UUID.randomUUID().toString().replace("-",""),modelGuard);
                    RecoveryJournalTransaction.Proof proof=RecoveryJournalTransaction.acknowledge(store,android.os.Process.myUid(),android.os.Process.myPid(),
                        owned[0].transactionId(),UUID.randomUUID().toString().replace("-",""),System.currentTimeMillis(),samples,
                        ()->{owned[0].check();evidence.check();Qwen4SidecarRecovery.verifyClosure(metadataScope,owned[0].transactionId(),closure.sha,modelGuard);},
                        ()->{owned[0].check();evidence.check();Qwen4SidecarRecovery.verifyClosure(metadataScope,owned[0].transactionId(),closure.sha,modelGuard);
                            RecoveryQuiescence.Sample sample=RecoveryProcessInventory.capture(app);evidence.check();return sample;},
                        a->org.trillionnium.hepta.mobi048.StrictJson.write(Qwen4RecoveryContract.newIdle(a,evidence.priorId,historySha,closure.sha)).getBytes(StandardCharsets.UTF_8));
                    verifyRecovered(store,proof);owned[0].check();evidence.check();return proof;
                }
            },(proof,failure)->{
                try{
                    if(failure!=null)throw failure;
                    app.completeQwen4Recovery(owned[0],proof);
                }catch(Exception error){
                    blocked=true;recoveryMessage="Qwen4中断尚未解除："+HeptaAccessibilityService.message(error)+"。原记录已保留；可待空闲后再次确认。";
                    persistInterruption(error);
                }finally{
                    recovering=false;
                    // Delivery runs after RecoveryDispatch closes and verifies the actual shared slot return.
                    main.post(()->listener.onRecoveryFinished(recoveryMessage(),blocked));
                }
            });
        }catch(Exception error){recovering=false;blocked=true;recoveryMessage="无法开始Qwen4中断确认："+HeptaAccessibilityService.message(error);throw error;}
    }
    private Map<String,Object> verifyRecovered(Qwen4RecoveryStore store,RecoveryJournalTransaction.Proof expected)throws Exception{
        byte[] raw=store.read(RecoveryJournalTransaction.ACTIVE);
        if(raw==null)throw new IOException("missing acknowledged Qwen4 idle");
        Map<String,Object> value=MobiMindContract.jsonObject(raw);
        Object tx=value.get("recovery_transaction_id");
        if(!Qwen4AppSessionContract.id(tx))throw new IOException("invalid Qwen4 recovery transaction");
        RecoveryJournalTransaction.Proof proof=RecoveryJournalTransaction.verifyReady(store,android.os.Process.myUid(),(String)tx,raw);
        if(expected!=null&&(!proof.commitSha256.equals(expected.commitSha256)||!proof.newIdleSha256.equals(expected.newIdleSha256)))
            throw new IOException("Qwen4 recovery completion differs from persisted READY");
        Qwen4RecoveryContract.idle(value,android.os.Process.myUid(),proof);
        Qwen4RecoveryEvidence.verifyHistorical(store,value,proof);
        Qwen4SidecarRecovery.verifyClosure(Qwen4Files.Scope.production(new AndroidQwen4FileOps()),(String)tx,
            (String)value.get("model_sidecar_closure_sha256"),readOnlyNormalAppGuard());return value;
    }
    void installRecoveredIdle(RecoveryJournalTransaction.Proof proof){
        try{
            Qwen4RecoveryStore store=new Qwen4RecoveryStore(app);
            try(Qwen4RecoveryStore.Lock held=store.lock()){verifyRecovered(store,proof);}
            blocked=false;recoveryMessage="Qwen4旧推理已保留为中断，清理状态仍未知；当前本应用进程核验通过，已建立新的空闲状态。没有重放推理。";
        }catch(Exception error){throw new IllegalStateException("Qwen4 acknowledged idle did not pass its actual startup verifier",error);}
    }
    void recoveryBarrierRetained(){
        blocked=true;recoveryMessage="Qwen4恢复的进程槽仍保留；原记录不变，请等待取消收尾后再次确认。";
        persistInterruption(new IOException("aggregate recovery barrier retained"));
    }

    public void start(Listener listener)throws Exception{
        if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("Qwen4 diagnostic starts on the App main thread");
        if(listener==null||closed||blocked||active!=null||recovering)throw new IllegalStateException("Qwen4 diagnostic is not idle");
        app.requireQwen4StartIdle();
        final String id=UUID.randomUUID().toString().replace("-","");
        final LocalModelEngine.ExternalRunLease lease=broker.reserveExternal(id);active=lease;
        File run=new File(root,id);
        try{
            MobiMindPrivateFiles.directory(root,false);MobiMindPrivateFiles.directory(run,true);
            worker.execute(()->execute(id,run,lease,listener));
        }catch(Exception failure){
            boolean published=false;
            try{
                Map<String,Object>receipt=new LinkedHashMap<String,Object>();
                receipt.put("schema","hepta.mobi048.qwen4.app-owned-receipt.v1");receipt.put("request_id",id);
                receipt.put("status","submission_failed");receipt.put("error",failure.toString());receipt.put("launch_attempted",false);
                receipt.put("process_started",false);receipt.put("process_exit_observed",false);receipt.put("cleanup_known",true);
                byte[]raw=new JSONObject(receipt).toString(2).getBytes(StandardCharsets.UTF_8);
                MobiMindPrivateFiles.writeNew(new File(run,"app-receipt.json"),raw);
                // No launch or model mutation occurred; preserve the previous global journal.
                lease.releaseAfterTerminalPublication(true);active=null;published=true;
            }catch(Exception publication){blocked=true;recoveryMessage="Qwen4 诊断预约记录未能可靠收尾；新本地请求已暂停。";persistInterruption(publication);}
            if(!published)blocked=true;
            throw failure;
        }
    }
    private Map<String,Object> reservedGate(String id)throws Exception{
        AtomicReference<Map<String,Object>>value=new AtomicReference<Map<String,Object>>();
        AtomicReference<Throwable>error=new AtomicReference<Throwable>();CountDownLatch finished=new CountDownLatch(1);
        if(!main.post(()->{try{value.set(app.qwen4ReservedIdleSnapshot(id));}catch(Throwable ex){error.set(ex);}finally{finished.countDown();}}))
            throw new IOException("App main thread refused diagnostic admission");
        if(!finished.await(5,TimeUnit.SECONDS))throw new IOException("App diagnostic admission deadline");
        if(error.get()!=null)throw new IOException("App diagnostic gate changed",error.get());
        if(value.get()==null)throw new IOException("missing App diagnostic gate observation");
        return value.get();
    }
    private Map<String,Object> memory()throws Exception{
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
        ActivityManager am=(ActivityManager)app.getSystemService(Context.ACTIVITY_SERVICE);if(am==null)throw new IOException("ActivityManager unavailable");am.getMemoryInfo(info);
        MemoryAvailability available=MemoryAvailability.read(info.availMem,info.totalMem,info.lowMemory);
        Map<String,Object>m=new LinkedHashMap<String,Object>();
        m.put("observed_elapsed_ms",SystemClock.elapsedRealtime());m.put("available_memory_bytes",available.availableBytes);
        m.put("available_memory_source",available.source);m.put("activity_manager_available_bytes",info.availMem);
        m.put("activity_manager_total_bytes",info.totalMem);m.put("activity_manager_threshold_bytes",info.threshold);m.put("activity_manager_low_memory",info.lowMemory);
        m.put("minimum_available_bytes",MIN_AVAILABLE_BYTES);m.put("threshold_is_not_peak_memory_measurement",true);
        if(!available.admits(MIN_AVAILABLE_BYTES))throw new IOException("Qwen4 text smoke requires actual available RAM >= 8421225472 bytes and lowMemory=false");
        return m;
    }
    private static void cancelled(LocalModelEngine.ExternalRunLease lease)throws IOException{
        if(lease.isCancellationRequested())throw new IOException("Qwen4 diagnostic cancelled");
    }
    private Map<String,Object> disk(Qwen4Files.Scope scope,Map<String,Object> receipt,String key)throws Exception{
        Qwen4DiskAdmission.Sample sample=Qwen4DiskAdmission.capture(scope);
        Map<String,Object> record=sample.record();receipt.put(key,record);sample.requireReserve();return record;
    }
    /** Fresh authority validation before preserving/replacing the previous global journal. */
    private Qwen4Files.Snapshot priorJournal(Qwen4Files.Scope scope,Qwen4Files.Guard guard)throws Exception{
        Qwen4RecoveryStore store=new Qwen4RecoveryStore(app);
        if(!store.pendingBarriers().isEmpty()||MobiMindPrivateFiles.exists(latch)
                ||MobiMindPrivateFiles.exists(new File(journal+".bak"))||MobiMindPrivateFiles.exists(new File(journal+".new")))
            throw new IOException("prior Qwen4 journal has unresolved markers");
        if(scope.absent(journal))return null;
        Qwen4Files.Snapshot before=Qwen4Files.read(scope,journal,65536,guard);
        Map<String,Object> value=MobiMindContract.jsonObject(before.data);
        if(Qwen4RecoveryContract.IDLE_SCHEMA.equals(value.get("schema")))verifyRecovered(store,null);
        else{
            if(!Qwen4AppSessionContract.cleanTerminal(value,android.os.Process.myUid()))throw new IOException("prior Qwen4 journal is not a clean terminal");
            File record=new File(new File(root,(String)value.get("request_id")),"app-receipt.json");
            if(!value.get("app_receipt_sha256").equals(MobiMindContract.sha(MobiMindPrivateFiles.read(record,1048576,true).bytes)))
                throw new IOException("prior Qwen4 terminal receipt differs");
        }
        Qwen4Files.Snapshot after=Qwen4Files.read(scope,journal,65536,guard);
        if(!before.stat.stable(after.stat)||!before.sha.equals(after.sha))throw new IOException("prior journal changed during admission");
        return before;
    }
    private static boolean sameIdentity(Map<String,Object>a,Map<String,Object>b){
        if(a==null||b==null||!a.keySet().equals(b.keySet()))return false;
        for(String key:a.keySet()){
            Object x=a.get(key),y=b.get(key);
            if(x instanceof Number&&y instanceof Number){if(((Number)x).longValue()!=((Number)y).longValue())return false;}
            else if(x==null?y!=null:!x.equals(y))return false;
        }
        return true;
    }
    private void requireOwnedReservation(String id,LocalModelEngine.ExternalRunLease lease)throws Exception{
        if(active!=lease||!lease.requestId().equals(id))throw new IOException("Qwen4 no longer owns its exact external reservation");
        Qwen4AppOwnedBridgeMain.recoveryOwnerSnapshot();
    }
    private Qwen4Files.Guard readOnlyNormalAppGuard()throws Exception{
        final Map<String,Object>owner=Qwen4AppOwnedBridgeMain.recoveryOwnerSnapshot();
        return phase->{Map<String,Object>now=Qwen4AppOwnedBridgeMain.recoveryOwnerSnapshot();
            if(!owner.get("boot_id").equals(now.get("boot_id"))||!sameIdentity(MobiMindContract.object(owner.get("process")),MobiMindContract.object(now.get("process"))))
                throw new IOException("normal App identity changed during model metadata observation");};
    }
    private void execute(String id,File run,LocalModelEngine.ExternalRunLease lease,Listener listener){
        long started=SystemClock.elapsedRealtime(),terminationAt=0;Process process=null;Integer exit=null;
        boolean journalPublished=false,sidecarMutationAttempted=false,sidecarsReady=false,memoryFailure=false;
        Qwen4Files.Scope scope=null;AndroidQwen4AppMemoryMonitor memoryMonitor=null;
        Qwen4SidecarTransaction.PriorJournal preserved=null;
        boolean attempted=false,observed=false,terminated=false,forced=false,timedOut=false,logLimit=false,lifecycle=false;
        String status="preflight_failed",error=null,raw="";Qwen4AppOwnedBridgeMain.Prepared request=null;
        Map<String,Object>receipt=new LinkedHashMap<String,Object>();Map<String,Object>nativeResult=null;
        receipt.put("schema","hepta.mobi048.qwen4.app-owned-receipt.v1");receipt.put("request_id",id);
        receipt.put("app_uid",android.os.Process.myUid());receipt.put("app_pid",android.os.Process.myPid());
        receipt.put("external_model_used",false);receipt.put("tool_dispatch_attempted",false);receipt.put("automatic_retry",false);
        receipt.put("separate_supervisor_process",false);receipt.put("os_pdeathsig_installed",false);
        receipt.put("parent_guard_poll_ms",250);receipt.put("parent_guard_is_best_effort",true);
        try{
            cancelled(lease);
            PackageInfo pi=app.getPackageManager().getPackageInfo(app.getPackageName(),PackageManager.GET_PERMISSIONS);
            if(pi.requestedPermissions!=null)for(String permission:pi.requestedPermissions)if("android.permission.INTERNET".equals(permission))
                throw new IOException("Qwen4 local smoke requires an APK without INTERNET permission");
            receipt.put("internet_permission_declared",false);receipt.put("installed_version_code",pi.getLongVersionCode());receipt.put("installed_version_name",pi.versionName);
            Map<String,Object>admission=reservedGate(id);admission.put("memory",memory());
            scope=Qwen4Files.Scope.production(new AndroidQwen4FileOps());
            admission.put("disk",disk(scope,receipt,"disk_initial"));
            final Qwen4Files.Guard admissionGuard=phase->{cancelled(lease);requireOwnedReservation(id,lease);};
            try(Qwen4RecoveryStore.Lock lock=new Qwen4RecoveryStore(app).lock()){
                if(!new Qwen4RecoveryStore(app).pendingBarriers().isEmpty())throw new IOException("pending Qwen4 acknowledgement");
                Qwen4SidecarTransaction.validateStartup(scope,admissionGuard);
                Qwen4Files.Snapshot prior;
                try{prior=priorJournal(scope,admissionGuard);}catch(Exception invalid){
                    blocked=true;recoveryMessage="Qwen4旧终态记录未通过当前核验；原字节和进程槽已保留。请正常重启应用，再确认 Qwen4 诊断中断。";persistInterruption(invalid);throw invalid;
                }
                preserved=Qwen4SidecarTransaction.preservePriorJournal(scope,id,prior,admissionGuard);
                receipt.put("prior_global_journal_preservation",preserved.record());
                if(Qwen4SidecarTransaction.hasSidecars(scope,admissionGuard)){
                    sidecarMutationAttempted=true;
                    receipt.put("prior_model_sidecar_archive",Qwen4SidecarTransaction.archiveKnownClosed(scope,id,admissionGuard));
                }
                Qwen4SidecarTransaction.requireAbsent(scope,admissionGuard);sidecarsReady=true;
                // The old terminal chain stays intact until its metadata is safely archived.
                preserved.verifyForPrepare(id,run);preserved.verifyBeforeReplacement();
                publish(id,"pending",false,false,false,null,false,false,null);journalPublished=true;
            }
            request=Qwen4AppOwnedBridgeMain.prepare(app,id,admission,preserved);
            receipt.put("request_sha256",request.requestSha);receipt.put("installed_apk_sha256",request.apkSha);
            receipt.put("app_process",request.appIdentity());receipt.put("app_selinux_context",request.appSelinux);
            receipt.put("admission_before_launch",reservedGate(id));receipt.put("memory_before_launch",memory());
            disk(scope,receipt,"disk_before_launch");
            final Qwen4AppOwnedBridgeMain.Prepared monitorRequest=request;
            memoryMonitor=new AndroidQwen4AppMemoryMonitor(app,id,request.requestSha,
                phase->{cancelled(lease);requireOwnedReservation(id,lease);monitorRequest.checkAppOwnedLease();},request.issued,request.deadline);
            memoryMonitor.preLaunch();
            cancelled(lease);
            if(SystemClock.elapsedRealtime()>=request.deadline-15000)throw new IOException("diagnostic deadline consumed before launch");
            ProcessBuilder builder=request.processBuilder();receipt.put("argv",builder.command());
            publish(id,"launching",false,false,false,null,false,false,null);
            cancelled(lease);attempted=true;process=builder.start();lease.attach(process);
            publish(id,"running",true,true,false,null,false,false,null);
            request.bindStartedChild(process,()->lease.isCancellationRequested());
            receipt.put("startup_worker_identity",request.workerIdentity());receipt.put("startup_challenge_sha256",request.startupChallengeSha());
            receipt.put("actual_process_binding_method","direct Process stdin challenge and ACK");
            while(true){
                if(process.waitFor(100,TimeUnit.MILLISECONDS)){observed=true;exit=process.exitValue();break;}
                if(!lease.isCancellationRequested())try{memoryMonitor.observe();}catch(Exception memoryError){memoryFailure=true;throw memoryError;}
                long now=SystemClock.elapsedRealtime();
                if(now>=request.deadline)timedOut=true;
                if(request.stdout.length()>8L*1024*1024||request.stderr.length()>8L*1024*1024)logLimit=true;
                if(lease.isCancellationRequested()||timedOut||logLimit){
                    if(terminationAt==0){terminationAt=now;request.requestCancel("App cancel, deadline or log bound");process.destroy();terminated=true;}
                    if(now-terminationAt>=2000&&!forced){process.destroyForcibly();forced=true;}
                    if(now-terminationAt>=12000)break;
                }
            }
            File output=new File(run,"raw.txt");
            if(MobiMindPrivateFiles.exists(output))raw=MobiMindContract.utf8(MobiMindPrivateFiles.read(output,131072,true).bytes);
            File nr=new File(run,"worker-result.json");
            if(MobiMindPrivateFiles.exists(nr))nativeResult=MobiMindContract.jsonObject(MobiMindPrivateFiles.read(nr,1048576,true).bytes);
            if(nativeResult!=null){
                receipt.put("native_receipt",nativeResult);
                Map<String,Object>parent=MobiMindContract.object(nativeResult.get("parent"));
                Map<String,Object>child=MobiMindContract.object(nativeResult.get("worker"));
                if(!Qwen4AppOwnedBridgeMain.SCHEMA.equals(nativeResult.get("schema"))||!id.equals(nativeResult.get("nonce"))
                        ||!request.requestSha.equals(nativeResult.get("request_sha256"))||!request.apkSha.equals(nativeResult.get("installed_apk_sha256"))
                        ||!request.appSelinux.equals(nativeResult.get("process_selinux_context"))
                        ||!sameIdentity(request.appIdentity(),parent))
                    throw new IOException("worker receipt does not bind this admitted normal App request");
                if(!sameIdentity(request.workerIdentity(),child)||!request.startupChallengeSha().equals(nativeResult.get("startup_challenge_sha256")))
                    throw new IOException("terminal is not from the actual stdin-bound worker");
                if(!(child.get("ppid") instanceof Number)||((Number)child.get("ppid")).longValue()!=android.os.Process.myPid()
                        ||!(child.get("uid") instanceof Number)||((Number)child.get("uid")).longValue()!=android.os.Process.myUid()
                        ||!request.appSelinux.equals(child.get("selinux_context")))
                    throw new IOException("worker direct-parent/UID/SELinux receipt differs");
                if(!MobiMindContract.sha(raw.getBytes(StandardCharsets.UTF_8)).equals(nativeResult.get("raw_sha256")))
                    throw new IOException("worker raw output hash differs");
                lifecycle=observed&&exit!=null&&exit==0&&nativeResult.get("error")==null
                    &&Boolean.TRUE.equals(nativeResult.get("initialized"))&&Boolean.TRUE.equals(nativeResult.get("loaded"))
                    &&Boolean.TRUE.equals(nativeResult.get("prepared"))&&Boolean.TRUE.equals(nativeResult.get("unload_returned"))
                    &&Boolean.TRUE.equals(nativeResult.get("shutdown_returned"))&&Boolean.TRUE.equals(nativeResult.get("protected_files_unchanged"))
                    &&Boolean.TRUE.equals(nativeResult.get("text_content_contract_passed"))&&!memoryFailure
                    &&!lease.isCancellationRequested()&&!timedOut&&!forced&&!logLimit;
            }
            status=!observed?"cleanup_unknown":lease.isCancellationRequested()?"cancelled":timedOut?"timed_out":
                lifecycle?"diagnostic_returned":"native_failed";
        }catch(Exception failure){
            error=failure.toString();lifecycle=false;
            status=attempted?"native_failed":lease.isCancellationRequested()?"cancelled_before_start":"preflight_failed";
        }finally{
            if(process!=null&&!observed){
                try{
                    long remaining=terminationAt==0?12000:Math.max(0,terminationAt+12000-SystemClock.elapsedRealtime());
                    long soft=Math.min(2000,remaining);
                    Mobi048DirectProcessReaper.Result ended=Mobi048DirectProcessReaper.terminateAndObserve(process,soft,remaining-soft);
                    terminated|=ended.terminationSent;forced|=ended.forceSent;
                    if(ended.exitObserved){observed=true;exit=ended.exitCode;}
                }catch(InterruptedException interrupted){Thread.currentThread().interrupt();error=(error==null?"":error+"; ")+"wait interrupted";}
                if(!process.isAlive()){observed=true;exit=process.exitValue();}
            }
            if(memoryMonitor!=null)try{memoryMonitor.close();}catch(Exception memoryError){
                memoryFailure=true;lifecycle=false;error=(error==null?"":error+"; ")+"memory evidence: "+memoryError;
            }
            boolean alive=process!=null&&process.isAlive();
            boolean cleanupKnown=Qwen4AppSessionContract.cleanupKnown(attempted,process!=null,observed,alive);
            boolean sidecarsClosed=false;String sidecarSeal=null,sidecarError=null;
            if(cleanupKnown)try{
                if(scope==null)scope=Qwen4Files.Scope.production(new AndroidQwen4FileOps());
                final Qwen4AppOwnedBridgeMain.Prepared completeRequest=request;
                Qwen4Files.Guard terminalGuard=phase->{requireOwnedReservation(id,lease);if(completeRequest!=null)completeRequest.checkAppOwnedIdentity();};
                if(!journalPublished&&!sidecarMutationAttempted){
                    Qwen4SidecarTransaction.validateStartup(scope,terminalGuard);sidecarsClosed=true;
                }else if(sidecarsReady){
                    if(!Qwen4SidecarTransaction.hasSidecars(scope,terminalGuard))sidecarsClosed=true;
                    else if(request!=null){
                        String claimed=nativeResult!=null&&nativeResult.get("qwen4_sidecar_seal_sha256") instanceof String?(String)nativeResult.get("qwen4_sidecar_seal_sha256"):null;
                        sidecarSeal=Qwen4SidecarTransaction.currentSeal(scope,id,request.requestSha,claimed,terminalGuard);sidecarsClosed=true;
                    }
                }
            }catch(Exception metadata){sidecarError=metadata.toString();}
            if(!sidecarsClosed){blocked=true;lifecycle=false;if(cleanupKnown)status="model_sidecar_recovery_required";
                recoveryMessage="Qwen4 模型元数据未可靠封存；原记录和进程槽已保留。请正常重启应用，再确认 Qwen4 诊断中断。";
            }
            if(!cleanupKnown){status="cleanup_unknown";blocked=true;}
            else if(lease.isCancellationRequested())status=!attempted?"cancelled_before_start":(exit!=null&&exit==0?"cancel_race":"cancelled");
            else if(timedOut)status="timed_out";
            receipt.put("model_sidecars_known_closed",sidecarsClosed);receipt.put("qwen4_sidecar_seal_sha256",sidecarSeal);
            receipt.put("model_sidecar_error",sidecarError);receipt.put("global_session_journal_published",journalPublished);
            receipt.put("diagnostic_recovery_blocked",blocked);
            receipt.put("memory_monitor_failed",memoryFailure);receipt.put("memory_sampling_interval_ms",500);
            receipt.put("memory_budget_is_allocator_hard_cap",false);receipt.put("physical_process_cleanup_is_separate_from_model_metadata",true);
            receipt.put("status",status);receipt.put("error",error);receipt.put("launch_attempted",attempted);receipt.put("process_started",process!=null);
            receipt.put("process_exit_observed",observed);receipt.put("exit_code",exit);receipt.put("cleanup_known",cleanupKnown);
            receipt.put("cancel_requested",lease.isCancellationRequested());receipt.put("timeout_observed",timedOut);
            receipt.put("log_limit_observed",logLimit);receipt.put("termination_sent",terminated);receipt.put("force_destroy_sent",forced);
            receipt.put("bridge_lifecycle_completed",lifecycle);receipt.put("smoke_output_matches_42","42".equals(raw.trim()));
            receipt.put("native_success_claimed",false);receipt.put("hardware_backend_independently_verified",false);
            receipt.put("native_null_is_not_independent_EOS_proof",true);receipt.put("context_integrity_independently_verified",false);
            receipt.put("sdk_cleanup_reported",nativeResult!=null&&Boolean.TRUE.equals(nativeResult.get("unload_returned"))&&Boolean.TRUE.equals(nativeResult.get("shutdown_returned")));
            receipt.put("elapsed_ms",SystemClock.elapsedRealtime()-started);receipt.put("raw_sha256_read",MobiMindContract.sha(raw.getBytes(StandardCharsets.UTF_8)));
            JSONObject result=new JSONObject(receipt);
            try{
                byte[]record=result.toString(2).getBytes(StandardCharsets.UTF_8);
                MobiMindPrivateFiles.writeNew(new File(run,"app-receipt.json"),record);
                if(journalPublished)publish(id,"terminal",attempted,process!=null,observed,exit,cleanupKnown,sidecarsClosed,MobiMindContract.sha(record));
                if(Qwen4AppSessionContract.canRelease(cleanupKnown,sidecarsClosed,true,blocked)){lease.releaseAfterTerminalPublication(true);active=null;}
                else persistInterruption(new IOException(blocked?"diagnostic recovery barrier retained":(!cleanupKnown?"actual direct Process exit unconfirmed":"model sidecar closure unconfirmed")));
            }catch(Exception publication){
                lifecycle=false;blocked=true;status="terminal_publication_unknown";
                recoveryMessage="Qwen4 诊断终态记录未确认；原进程槽保留，请正常重启应用后确认中断。";persistInterruption(publication);
                try{result.put("terminal_publication_error",publication.toString()).put("terminal_publication_confirmed",false);}catch(Exception ignored){}
            }
            if(!cleanupKnown&&recoveryMessage.isEmpty())recoveryMessage="Qwen4 诊断进程退出尚未确认；不会自动重放。";
            lastResult=new Result(id,status,raw,run,cleanupKnown,lifecycle,exit,result);
            final Result delivered=lastResult;main.post(()->{try{listener.onFinished(delivered);}catch(RuntimeException ignored){}});
        }
    }
    private void publish(String id,String phase,boolean attempted,boolean processStarted,boolean observed,Integer exit,boolean cleanup,boolean sidecarsClosed,String receiptSha)throws Exception{
        if(!new Qwen4RecoveryStore(app).pendingBarriers().isEmpty()||MobiMindPrivateFiles.exists(latch)||MobiMindPrivateFiles.exists(new File(journal+".bak"))||MobiMindPrivateFiles.exists(new File(journal+".new")))
            throw new IOException("Qwen4 diagnostic journal has an unresolved interruption");
        JSONObject v=new JSONObject().put("schema",Qwen4AppSessionContract.SCHEMA).put("request_id",id).put("app_uid",android.os.Process.myUid())
            .put("phase",phase).put("pending",!"terminal".equals(phase)).put("running","running".equals(phase)||"launching".equals(phase))
            .put("launch_attempted",attempted).put("process_started",processStarted).put("process_exit_observed",observed)
            .put("exit_code",exit==null?JSONObject.NULL:exit).put("cleanup_known",cleanup).put("model_sidecars_known_closed",sidecarsClosed).put("automatic_resume",false)
            .put("app_receipt_sha256",receiptSha==null?JSONObject.NULL:receiptSha).put("updated_elapsed_ms",SystemClock.elapsedRealtime());
        AtomicFile f=new AtomicFile(journal);FileOutputStream out=null;
        try{out=f.startWrite();out.write(v.toString(2).getBytes(StandardCharsets.UTF_8));out.getFD().sync();f.finishWrite(out);out=null;
            Os.chmod(journal.getPath(),0600);MobiMindPrivateFiles.syncDirectory(files);}
        finally{if(out!=null)f.failWrite(out);}
    }
    private void recover(){
        try{
            Qwen4RecoveryStore store=new Qwen4RecoveryStore(app);
            boolean pendingRecovery=!store.pendingBarriers().isEmpty();
            boolean exists=MobiMindPrivateFiles.exists(journal);
            if(!exists&&!pendingRecovery&&!MobiMindPrivateFiles.exists(latch)&&!MobiMindPrivateFiles.exists(new File(journal+".bak"))&&!MobiMindPrivateFiles.exists(new File(journal+".new"))){
                Qwen4SidecarTransaction.requireAbsent(Qwen4Files.Scope.production(new AndroidQwen4FileOps()),readOnlyNormalAppGuard());return;
            }
            if(!exists||pendingRecovery||MobiMindPrivateFiles.exists(latch)||MobiMindPrivateFiles.exists(new File(journal+".bak"))||MobiMindPrivateFiles.exists(new File(journal+".new")))
                throw new IOException("Qwen4 diagnostic has unresolved journal/latch");
            Map<String,Object>v=MobiMindContract.jsonObject(MobiMindPrivateFiles.read(journal,65536,true).bytes);
            if(Qwen4RecoveryContract.IDLE_SCHEMA.equals(v.get("schema"))){verifyRecovered(store,null);return;}
            if(!Qwen4AppSessionContract.cleanTerminal(v,android.os.Process.myUid()))throw new IOException("Qwen4 diagnostic has no committed clean terminal");
            File record=new File(new File(root,(String)v.get("request_id")),"app-receipt.json");
            if(!v.get("app_receipt_sha256").equals(MobiMindContract.sha(MobiMindPrivateFiles.read(record,1048576,true).bytes)))
                throw new IOException("Qwen4 terminal receipt missing or changed");
            Qwen4SidecarTransaction.validateStartup(Qwen4Files.Scope.production(new AndroidQwen4FileOps()),readOnlyNormalAppGuard());
        }catch(Exception failure){
            blocked=true;recoveryMessage="上次 Qwen4 诊断未确认退出或终态记录不完整；不会自动重放。";persistInterruption(failure);
        }
    }
    private void persistInterruption(Exception ex){
        try{if(!MobiMindPrivateFiles.exists(latch))MobiMindPrivateFiles.writeNew(latch,new JSONObject().put("schema","hepta.mobi048.qwen4.app-interruption.v1")
                .put("blocked",true).put("cleanup_known",false).put("automatic_resume",false).put("reason",ex.getClass().getSimpleName())
                .put("app_uid",android.os.Process.myUid()).toString(2).getBytes(StandardCharsets.UTF_8));}catch(Exception ignored){}
    }
    @Override public void close(){closed=true;cancelActive();worker.shutdown();}
}
