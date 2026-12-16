package org.trillionnium.hepta.local;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AtomicFile;
import org.json.JSONObject;
import org.json.JSONArray;
import org.json.JSONTokener;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/** Application lifetime session; the Accessibility service owns the controller itself. */
public final class LocalTaskSession {
    public interface Listener { void onSessionChanged(); }
    private final Context context;
    private final LocalModelEngine engine;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final UiActivityObservers.Subscriptions<Listener> ui = new UiActivityObservers.Subscriptions<Listener>();
    private volatile LocalTaskController controller;
    private volatile HeptaAccessibilityService controllerService;
    private Runnable pendingStart;
    private String state = "输入任务，然后点击开始任务。", log = "", taskId, origin, instructionSha, nonceSha;
    private TaskAuthorization taskAuthorization;
    private BackgroundSession.Selection backgroundSelection;
    private LocalTaskController.TaskResult lastResult;
    private String expectedScopeSha,actualScopeSha;
    private volatile boolean pending, blocked, recovering;
    // UI display only. Every task/recovery admission still checks current private journals on its worker.
    private volatile boolean cachedLeaseUnreleased=true;
    private volatile long generation;
    private long recoveryIgnoredGeneration=-1;
    private final ExecutorService recoveryWorker=Executors.newSingleThreadExecutor();
    // One serial writer also orders ordinary records before recovery transactions.
    private final SessionJournalQueue journalQueue=new SessionJournalQueue(recoveryWorker,new Executor(){
        public void execute(Runnable runnable){if(!main.post(runnable))throw new RejectedExecutionException("session main handler unavailable");}
    });
    private RecoveryJournalTransaction.Proof acknowledgedSession;
    private static final int SESSION_LIMIT = 65536;
    private static final String INTERRUPTION_LATCH = "control-session.interrupted.json";
    private JSONObject startupRecovery;

    LocalTaskSession(Context context, LocalModelEngine engine) {
        this.context=context.getApplicationContext(); this.engine=engine;
        recoverPreviousSession();
        readLeaseState();
    }
    public void bind(Listener listener) { ui.bind(listener); publish(); }
    public void unbind(Listener listener) { ui.unbind(listener); }
    /** Presentation only: notify the currently bound Activity after an explicit Stop reconciliation.
     * No session journal, result, acknowledgement or blocked flag is changed here. */
    void modelRecoveryPresentationChanged(){main.post(new Runnable(){public void run(){publish();}});}
    /** UI only; a preparing Start does not rewrite any existing task journal. */
    void automaticPreparationPresentationChanged(){main.post(new Runnable(){public void run(){publish();}});}
    public boolean isRunning() { return pending || (controller!=null && controller.isRunning()); }
    public boolean isBlocked() { return blocked||journalQueue.pending()||journalQueue.failed()||hasBackgroundLease(); }
    public boolean hasBackgroundLease(){return cachedLeaseUnreleased;}
    public boolean isRecovering() { return recovering; }
    public boolean canAcknowledgeInterruption(){
        return !recovering&&!isRunning()&&!journalQueue.pending()&&!hasBackgroundLease()&&((LocalProbeApplication)context).canAcknowledgeControlRecovery();
    }
    /** Presentation only. The existing recovery admission above remains authoritative. */
    public String interruptionRecoveryUnavailableReason(){
        if(recovering)return "正在核验上次会话，请等待本次核验完成。";
        if(isRunning())return "当前任务仍在运行，请先停止任务并等待退出。";
        if(journalQueue.pending())return "会话记录正在保存，完成后才能确认中断。";
        if(hasBackgroundLease())return "上次后台空间尚未确认释放，请先清理后台空间。";
        return ((LocalProbeApplication)context).controlRecoveryUnavailableReason();
    }
    public String state() { return state; }
    public String log() { return log; }
    public String taskId() { return taskId; }
    public LocalTaskController.TaskResult lastResult() { return lastResult; }

    /** Caller first reserves this one session, then moves its Activity behind the target window. */
    public boolean schedule(final String owner,String source,String testNonceSha,long delayMillis){return schedule(owner,source,testNonceSha,null,delayMillis);}
    public boolean schedule(final String owner, String source, String testNonceSha, final String expectedScopeSha256, long delayMillis) {
        return schedule(owner,source,testNonceSha,expectedScopeSha256,TaskAuthorization.parse(owner),delayMillis);
    }
    public boolean schedule(final String owner,String source,String testNonceSha,final String expectedScopeSha256,final TaskAuthorization authorization,long delayMillis){
        return schedule(owner,source,testNonceSha,expectedScopeSha256,authorization,null,delayMillis);
    }
    public boolean schedule(final String owner,String source,String testNonceSha,final String expectedScopeSha256,final TaskAuthorization authorization,
                            final BackgroundSession.Selection selection,long delayMillis){
        return scheduleCaptured(owner,source,testNonceSha,expectedScopeSha256,authorization,selection,delayMillis,null);
    }
    boolean scheduleAutomatic(AutomaticStartSession.Handoff handoff,long delayMillis){
        if(handoff==null)throw new IllegalArgumentException("automatic Start handoff missing");
        return scheduleCaptured(handoff.owner,handoff.source,handoff.originalNonce,null,
                handoff.authorization,handoff.selection,delayMillis,handoff);
    }
    private boolean scheduleCaptured(final String owner,String source,String testNonceSha,final String expectedScopeSha256,
            final TaskAuthorization authorization,final BackgroundSession.Selection selection,long delayMillis,
            AutomaticStartSession.Handoff handoff){
        QualificationScope.expected(expectedScopeSha256);
        TaskAuthorization.require(authorization!=null,"任务授权合同缺失");authorization.requireOwner(owner);
        if (Looper.myLooper()!=Looper.getMainLooper()) throw new IllegalStateException("schedule must run on main thread");
        AutomaticStartSession automatic=((LocalProbeApplication)context).automaticStartsIfReady();
        if(handoff==null){if(automatic!=null&&automatic.pending())return false;}
        else{
            if(automatic==null||!automatic.permitsSchedule(handoff))throw new IllegalStateException("automatic Start no longer owns its handoff");
            handoff.enter(this,engine);
        }
        if (isRunning() || engine.isBusy() || isBlocked() || recovering) return false;
        if(selection!=null)selection.requireTaskTarget(owner,authorization);
        WebFlightSession.validateSelection(owner,selection);
        final HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if (service==null) throw new IllegalStateException("请先启用 Hepta 手机助手无障碍服务");
        if (owner==null || owner.trim().isEmpty()) throw new IllegalArgumentException("请先输入要完成的手机任务");
        if (controllerService!=service) { controller=service.taskController(engine); controllerService=service; }
        // Request retention during the owner Start, before the Activity moves behind its target.
        // This grants no task/tool authority; the durable reservation below still comes first.
        LocalTaskForegroundService.request(context);
        // A newly admitted task replaces an old cancelled/preparation-only presentation.
        if(automatic!=null)automatic.clearPresentation();
        final long epoch=++generation;
        origin=source; instructionSha=HeptaAccessibilityService.sha(owner.getBytes(StandardCharsets.UTF_8)); nonceSha=testNonceSha;
        taskAuthorization=authorization;backgroundSelection=selection;
        expectedScopeSha=expectedScopeSha256;actualScopeSha=null;
        taskId=null;lastResult=null;log="";pending=true;setState((selection==null?"任务已准备，正在等待前台画面稳定…":"任务已准备，正在建立后台空间…")+"\n"+authorization.summary());
        final ForegroundStartWait foregroundWait=new ForegroundStartWait();
        pendingStart=new Runnable(){public void run(){
            if(epoch!=generation||!pending||pendingStart!=this)return;
            if(journalQueue.pending()||journalQueue.failed()){
                pending=false;pendingStart=null;blocked=true;setState("会话写入尚未完成，任务未启动");return;
            }
            if(HeptaAccessibilityService.connected()!=service){
                pending=false;pendingStart=null;setState("无障碍服务已断开，任务未启动");persist("not_started",true);return;
            }
            long waitMillis=foregroundWait.nextDelay(SystemClock.elapsedRealtime(),
                    LocalTaskForegroundService.readyFor(LocalTaskSession.this));
            if(waitMillis<0){
                pending=false;pendingStart=null;
                setState("Android 后台运行服务未在3秒内就绪或已退出，任务未启动；请重新打开 Hepta 后再开始。");
                persist("not_started",true);return;
            }
            if(waitMillis>0){
                // Keep this same pending Runnable and epoch until its one FGS
                // request is ready. Stop can remove it throughout this wait.
                if(!main.postDelayed(this,waitMillis))
                    failSessionWrite(epoch,new IOException("foreground readiness callback unavailable"));
                return;
            }
            // This callback and the FGS refresh share the main Looper. No refresh
            // can run between this handoff and synchronous controller.start;
            // thereafter the controller or its terminal journal owns retention.
            pending=false;pendingStart=null;
            try{
                boolean started=controller.start(owner,expectedScopeSha256,authorization,selection,new LocalTaskController.Listener(){
                    public void onState(String value){if(epoch>recoveryIgnoredGeneration&&epoch==generation&&!pending)receiveState(value);}
                    public void onFinished(LocalTaskController.TaskResult result){
                        if(epoch<=recoveryIgnoredGeneration)return;
                        if(epoch==generation)receiveFinished(result);
                        else if(!result.cleanupKnown){
                            blocked=true;pending=false;generation++;
                            if(pendingStart!=null)main.removeCallbacks(pendingStart);pendingStart=null;
                            if(controller!=null&&controller.isRunning())controller.stop();
                            setState("上一次任务退出状态未知，已停止接受新任务");persist("blocked",false);
                        }
                    }
                });
                if(!started){setState("已有任务正在运行或退出状态待确认，任务未启动");persist("not_started",true);return;}
                taskId=controller.currentTaskId();setState("任务已启动，正在观察手机…");persist("running",true);
            }catch(Exception error){setState("无法启动："+HeptaAccessibilityService.message(error));persist("not_started",true);}
            publish();
        }};
        // A real durable non-terminal reservation still precedes every controller/model start.
        // Cancelling while the write blocks only retires this captured epoch; it never waits for IO.
        final Runnable startAfterReservation=pendingStart;
        final SessionJournalQueue.Failure reservationFailure=journalFailureHook();
        final byte[] reservation;
        try{reservation=snapshotSession("pending",true);}
        catch(Exception error){reservationFailure.failed(error);failSessionWrite(epoch,error);return false;}
        boolean submitted=journalQueue.submit(new SessionJournalQueue.Write(){public void run()throws Exception{
            LeaseState leases=readLeaseState();
            if(leases.unreleased())throw new IOException("existing background/helper lease prevents task reservation");
            writeSessionSnapshot(reservation,leases);
        }},new SessionJournalQueue.Completion(){public void finished(SessionJournalQueue.Result result){
            if(!result.success||journalQueue.failed()){failSessionWrite(epoch,result.error);return;}
            if(epoch!=generation||!pending||pendingStart!=startAfterReservation){publish();return;}
            if(HeptaAccessibilityService.connected()!=service){
                pending=false;pendingStart=null;setState("无障碍服务已断开，任务未启动");persist("not_started",true);return;
            }
            // The readiness deadline begins only after the actual durable write
            // and its main-thread acknowledgement. No repeated FGS request.
            if(!foregroundWait.reservationCompleted(SystemClock.elapsedRealtime(),delayMillis)){
                failSessionWrite(epoch,new IOException("foreground reservation timing invalid"));return;
            }
            if(!main.post(startAfterReservation)){
                failSessionWrite(epoch,new IOException("pending start callback unavailable"));return;
            }
            publish();
        }},reservationFailure);
        if(!submitted){failSessionWrite(epoch,new IOException("session reservation submission unconfirmed"));return false;}
        return true;
    }
    public void stop() {
        AutomaticStartSession automatic=((LocalProbeApplication)context).automaticStartsIfReady();
        if(automatic!=null)automatic.cancel(null);
        if(pending){pending=false;generation++;if(pendingStart!=null)main.removeCallbacks(pendingStart);pendingStart=null;setState("已停止，任务尚未开始操作");persist("cancelled_before_start",true);}
        if(controller!=null && controller.isRunning())controller.stop();
        publish();
    }
    private void receiveState(String value) { setState(value); persist("running",true); }
    private void receiveFinished(LocalTaskController.TaskResult result) {
        lastResult=result;taskId=result.taskId;pending=false;blocked=!result.cleanupKnown||journalQueue.failed();
        expectedScopeSha=result.expectedScopeSha256;actualScopeSha=result.actualScopeSha256;
        setState(result.summary);persist(result.status,result.cleanupKnown);
    }
    private void setState(String value) {
        state=value;log=log+value+"\n";
        if(log.length()>16000)log=log.substring(log.length()-16000);
        publish();
    }
    private void publish() { ui.publish(value -> value.onSessionChanged()); }

    /** Retention only. A journal/lease never authorizes resuming an old task. */
    boolean foregroundWorkPending() { return isRunning() || journalQueue.pending(); }
    long foregroundGeneration() { return generation; }
    /** Pure timing state for the actual pending-start callback. A nonnegative
     * delay retains pending; zero permits the same callback to attempt start;
     * -1 is terminal and never becomes ready on a subsequent call. */
    static final class ForegroundStartWait {
        private long committed=-1,notBefore,deadline,lastCheck;
        private boolean readyObserved,terminal;
        boolean reservationCompleted(long now,long originalDelay){
            long delay=Math.max(350,originalDelay);
            if(committed>=0||terminal||now<0||now>Long.MAX_VALUE-3000||delay>Long.MAX_VALUE-now){
                terminal=true;return false;
            }
            committed=now;lastCheck=now;notBefore=now+delay;deadline=now+3000;return true;
        }
        long nextDelay(long now,boolean ready){
            if(terminal||committed<0||now<lastCheck){terminal=true;return -1;}
            lastCheck=now;
            if(!readyObserved){
                if(now>deadline||!ready&&now==deadline){terminal=true;return -1;}
                if(!ready)return Math.min(100,deadline-now);
                readyObserved=true;
            }
            if(!ready){terminal=true;return -1;}
            return now<notBefore?notBefore-now:0;
        }
    }
    void foregroundServiceLost(long expectedGeneration) {
        if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("foreground service callback must run on main thread");
        if(expectedGeneration!=generation || !isRunning())return;
        // Reuse ordinary cancellation and cleanup. Do not manufacture a terminal result or replay.
        stop();
    }

    /** The only caller is the positive button of MainActivity's visible owner confirmation. */
    public void acknowledgeInterruptionFromOwnerButton(){
        LocalProbeApplication.requirePermissionPreparationIdle(context);
        if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("owner confirmation must run on main thread");
        if(!canAcknowledgeInterruption())throw new IllegalStateException("会话、其它诊断或模型槽状态不允许确认中断");
        final LocalProbeApplication application=(LocalProbeApplication)context;
        final LocalTaskController oldController=controller;
        final HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if(controllerService!=null&&controllerService!=service)throw new IllegalStateException("原控制器服务身份已变化，请正常重启应用后再确认");
        if(service!=null&&!service.recoveryControllerIdle(oldController))throw new IllegalStateException("屏幕观察或原控制器尚未空闲");
        if(service==null&&oldController!=null)throw new IllegalStateException("原控制器服务不可核验");
        final long retired=generation;
        recoveryIgnoredGeneration=Math.max(recoveryIgnoredGeneration,retired);
        final long epoch=++generation;
        recovering=true;state="正在保存中断记录并核验本机可见进程；旧任务不会恢复。";publish();
        final LocalModelEngine.RecoveryReservation[] reservation=new LocalModelEngine.RecoveryReservation[1];
        try{
            RecoveryDispatch.start(new RecoveryDispatch.LeaseFactory(){public RecoveryDispatch.Lease acquire(){
                    reservation[0]=application.reserveControlRecovery();return reservation[0];
                }},recoveryWorker,new Executor(){public void execute(Runnable runnable){
                    if(!main.post(runnable))throw new RejectedExecutionException("main handler unavailable");
                }},new RecoveryDispatch.Work<RecoveryJournalTransaction.Proof>(){public RecoveryJournalTransaction.Proof run()throws Exception{
                    final RecoveryJournalTransaction.Check check=new RecoveryJournalTransaction.Check(){public void check()throws Exception{
                        if(!recovering||generation!=epoch||pending||controller!=oldController
                                ||(oldController!=null&&oldController.isRunning())
                                ||reservation[0]==null||reservation[0].isCancellationRequested())
                            throw new IOException("recovery owner or shared reservation changed");
                    }};
                    check.check();if(readLeaseState().unreleased())throw new IOException("background/helper lease still requires reconciliation");
                    RecoveryJournalStore store=new RecoveryJournalStore(context);
                    try(RecoveryJournalStore.Lock held=store.lock()){
                        List<RecoveryQuiescence.Sample> samples=RecoveryProcessInventory.awaitInitial(context);check.check();
                        RecoveryJournalTransaction.Proof proof=RecoveryJournalTransaction.acknowledge(store,android.os.Process.myUid(),android.os.Process.myPid(),
                            reservation[0].transactionId(),UUID.randomUUID().toString().replace("-",""),
                            System.currentTimeMillis(),samples,check,
                            new RecoveryJournalTransaction.FreshSample(){public RecoveryQuiescence.Sample capture()throws Exception{
                                check.check();return RecoveryProcessInventory.capture(context);
                            }},new RecoveryJournalTransaction.IdleFactory(){public byte[] create(RecoveryJournalTransaction.Acknowledgement a)throws Exception{
                                return newIdleJournal(a).toString(2).getBytes(StandardCharsets.UTF_8);
                            }});
                        byte[] active=store.read(RecoveryJournalTransaction.ACTIVE);
                        if(active==null||!proof.newIdleSha256.equals(RecoveryJournalTransaction.sha(active))
                                ||!SessionRecovery.evaluate(fieldsOf(parseSessionJson(active)),android.os.Process.myUid(),false,proof).allowNewTask)
                            throw new IOException("new idle journal did not pass the actual startup policy");
                        check.check();return proof;
                    }
                }},new RecoveryDispatch.Completion<RecoveryJournalTransaction.Proof>(){
                    public void finished(RecoveryJournalTransaction.Proof proof,Exception failure){
                        try{
                            if(failure!=null)throw failure;
                            if(generation!=epoch||!recovering||reservation[0].isCancellationRequested()
                                    ||controller!=oldController||HeptaAccessibilityService.connected()!=service)
                                throw new IOException("recovery owner changed before UI completion");
                            application.completeControlRecovery(reservation[0],proof,new Runnable(){public void run(){
                                installAcknowledgedSession(proof,oldController,service);
                            }});
                        }catch(Exception error){
                            blocked=true;state="尚未解除中断："+HeptaAccessibilityService.message(error)+"。原记录已保留；可核验空闲后再次由你确认。";
                            log=log+state+"\n";
                        }finally{
                            recovering=false;
                            // Runs after RecoveryDispatch releases the slot, so the fresh UI is not left disabled.
                            main.post(new Runnable(){public void run(){publish();}});
                        }
                    }
                });
        }catch(Exception error){recovering=false;blocked=true;setState("无法开始中断确认："+HeptaAccessibilityService.message(error));}
    }

    private void installAcknowledgedSession(RecoveryJournalTransaction.Proof proof,
            LocalTaskController oldController,HeptaAccessibilityService service){
        try{
            RecoveryJournalStore store=new RecoveryJournalStore(context);
            try(RecoveryJournalStore.Lock held=store.lock()){
                byte[] active=store.read(RecoveryJournalTransaction.ACTIVE);
                RecoveryJournalTransaction.Proof current=RecoveryJournalTransaction.verifyReady(store,android.os.Process.myUid(),
                        proof.acknowledgement.transactionId,active);
                if(!current.commitSha256.equals(proof.commitSha256)||!current.newIdleSha256.equals(proof.newIdleSha256)
                        ||!SessionRecovery.evaluate(fieldsOf(parseSessionJson(active)),android.os.Process.myUid(),false,current).allowNewTask)
                    throw new IOException("new idle proof changed before owner completion");
                if(controller!=oldController||HeptaAccessibilityService.connected()!=service||pending
                        ||(oldController!=null&&oldController.isRunning()))throw new IOException("controller owner changed during acknowledgement");
                if(service!=null)service.retireControllerAfterAcknowledgement(oldController,current);
                acknowledgedSession=current;controller=null;controllerService=null;pending=false;pendingStart=null;
                taskId=null;origin=null;instructionSha=null;nonceSha=null;taskAuthorization=null;backgroundSelection=null;lastResult=null;startupRecovery=null;expectedScopeSha=null;actualScopeSha=null;
                journalQueue.acknowledgedAfterVerifiedRecovery();
                blocked=false;state="已建立新的空闲会话，可开始新任务。旧任务仍记为中断，原进程退出与清理状态仍未知。";
                log=log+state+"\n没有自动启动、恢复或重放任何任务。\n";
                if(log.length()>16000)log=log.substring(log.length()-16000);
            }
        }catch(Exception failure){throw new IllegalStateException("无法完成新会话身份核验",failure);}
    }

    /** Called only by the Application after this recovery lease actually retained its barrier. */
    void recoveryLeaseRetained(){
        if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("recovery close notification must run on main thread");
        blocked=true;recovering=false;
        state="本次会话确认未完成，模型槽仍保持阻塞；旧记录已保留，可再次由你确认。";
        try{
            File latch=new File(context.getFilesDir().getCanonicalFile(),INTERRUPTION_LATCH);
            if(!recordExists(latch)){
                JSONObject reason=new JSONObject().put("schema","hepta.recovery-handoff-retained.v1")
                        .put("decision","blocked_recovery_handoff_unreleased").put("old_native_cleanup","unknown")
                        .put("automatic_resume",false).put("native_cleanup_independently_observed",false);
                if(acknowledgedSession!=null)reason.put("acknowledgement_transaction_id",acknowledgedSession.acknowledgement.transactionId);
                // The completed idle/archive bytes are left intact; this separate barrier wins at startup.
                createInterruptionLatch(latch,reason);
            }
        }catch(Exception failure){state=state+" 阻塞凭据写入未确认，仍不接受新任务。";}
        log=log+state+"\n";if(log.length()>16000)log=log.substring(log.length()-16000);
        // App reconciliation must finish retaining its barrier before a refresh can query eligibility again.
        main.post(new Runnable(){public void run(){publish();}});
    }

    private static JSONObject newIdleJournal(RecoveryJournalTransaction.Acknowledgement a)throws Exception{
        return new JSONObject().put("schema","hepta.local-session.v1").put("status",RecoveryJournalTransaction.IDLE_STATUS)
                .put("task_id",JSONObject.NULL).put("instruction_sha256",JSONObject.NULL).put("debug_nonce_sha256",JSONObject.NULL)
                 .put("expected_scope_sha256",JSONObject.NULL).put("actual_scope_sha256",JSONObject.NULL)
                .put("origin","user_recovery_confirmation").put("state","新会话空闲；旧任务中断，原清理状态未知")
                .put("pending",false).put("running",false).put("blocked",false).put("cleanup_known",true)
                .put("app_uid",a.uid).put("updated_wall_ms",a.wallMs).put("external_model",false)
                .put("automatic_resume",false).put("goal_independently_verified",false)
                .put("session_id",a.sessionId).put("recovery_transaction_id",a.transactionId)
                .put("recovery_prepare_sha256",a.prepareSha256).put("recovery_ack_sha256",a.ackSha256)
                .put("recovery_quiescence_sha256",a.quiescenceSha256)
                .put("old_native_cleanup","unknown").put("old_session_disposition","interrupted_not_resumed")
                .put("process_inventory_scope",RecoveryJournalTransaction.SCOPE);
    }
    private static JSONObject parseSessionJson(byte[] original)throws Exception{
        String decoded=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(original)).toString();
        JSONTokener parser=new JSONTokener(decoded);Object parsed=parser.nextValue();
        if(!(parsed instanceof JSONObject)||parser.nextClean()!=0)throw new IOException("session record must be one JSON object");
        return (JSONObject)parsed;
    }
    private static Map<String,Object> fieldsOf(JSONObject prior)throws Exception{
        Map<String,Object> fields=new LinkedHashMap<String,Object>();Iterator<String> names=prior.keys();
        while(names.hasNext()){String key=names.next();Object value=prior.get(key);fields.put(key,value==JSONObject.NULL?null:value);}
        return fields;
    }

    /** Inspect only: no old controller, instruction, nonce trigger or native process is resumed. */
    private void recoverPreviousSession() {
        SessionRecovery.Decision decision=SessionRecovery.unreadableRecord();
        File[] records=null;
        File latch=null;
        boolean latchPresent=false;
        boolean recoveryPending=false;
        byte[] original=null;
        JSONObject prior=null;
        Map<String,Object> fields=null;
        String readError=null;
        try{
            File files=context.getFilesDir().getCanonicalFile();
            File base=new File(files,"control-session.json");
            latch=new File(files,INTERRUPTION_LATCH);
            latchPresent=recordExists(latch);
            RecoveryJournalStore recoveryStore=new RecoveryJournalStore(context);
            recoveryPending=!recoveryStore.pendingBarriers().isEmpty();
            records=new File[]{base,new File(files,"control-session.json.bak"),new File(files,"control-session.json.new")};
            boolean present=recordExists(records[0]);
            boolean uncommitted=recordExists(records[1])|recordExists(records[2]);
            if(!present&&!uncommitted&&!latchPresent&&!recoveryPending)return;
            if(present){
                original=readSessionRecord(base);
                prior=parseSessionJson(original);verifyTerminalEvidence(prior);fields=fieldsOf(prior);
                RecoveryJournalTransaction.Proof proof=null;
                if(RecoveryJournalTransaction.IDLE_STATUS.equals(fields.get("status"))&&!latchPresent&&!recoveryPending&&!uncommitted){
                    proof=RecoveryJournalTransaction.verifyReady(recoveryStore,android.os.Process.myUid(),
                            prior.getString("recovery_transaction_id"),original);
                }
                decision=SessionRecovery.evaluate(fields,android.os.Process.myUid(),false,proof);
                if(decision.allowNewTask&&proof!=null)acknowledgedSession=proof;
            }
            // Do not let AtomicFile silently discard an interrupted write and expose old "clean" state.
            if(uncommitted||recoveryPending)decision=SessionRecovery.unreadableRecord();
        }catch(Exception error){readError=error.getClass().getSimpleName();decision=SessionRecovery.unreadableRecord();}
        if(latchPresent)decision=SessionRecovery.evaluate(fields,android.os.Process.myUid(),true);
        taskId=decision.taskId;origin=decision.origin;instructionSha=decision.instructionSha256;nonceSha=decision.nonceSha256;
        pending=false;lastResult=null;
        if(decision.allowNewTask){
            state=acknowledgedSession==null?"上次任务已结束，退出状态已有记录；可开始新任务。"
                    :"新的空闲会话已核验，可开始新任务；旧任务仍为中断，原清理状态仍未知。";
            // The original journal and terminal checks above remain the sole
            // startup authority. This restores a previous explanation as text,
            // without recreating a result/controller or resuming the old task.
            String previousExplanation=restoredOutcomeSummary(prior);
            if(!previousExplanation.isEmpty())state=state+"\n\n上次任务结果：\n"+previousExplanation;
            log=state+"\n没有自动恢复或重放上次任务。\n";
            return;
        }
        blocked=true;
        state="上次会话中断且退出状态未确认；应用重启后已暂停新任务，不会自动恢复或重做。";
        log=state+"\n";
        try{
            startupRecovery=new JSONObject().put("schema","hepta.session-recovery.v1")
                    .put("decision","blocked_interrupted").put("reason",decision.reason)
                    .put("previous_status",decision.priorStatus==null?JSONObject.NULL:decision.priorStatus)
                    .put("previous_session_sha256",original==null?JSONObject.NULL:HeptaAccessibilityService.sha(original))
                    .put("read_error",readError==null?JSONObject.NULL:readError)
                    .put("interruption_latch",INTERRUPTION_LATCH)
                    .put("interruption_latch_observed",latchPresent)
                    .put("recovery_pending_barrier_observed",recoveryPending)
                    .put("automatic_resume",false).put("native_cleanup_independently_observed",false);
            // Never parse away, replace or clear an existing latch, including an empty/malformed one.
            if(latchPresent||recoveryPending)return;
            if(records==null||latch==null)throw new IOException("prior session location unavailable");
            // Publish an independent durable barrier before AtomicFile may remove any old sidecar.
            createInterruptionLatch(latch,startupRecovery);
            startupRecovery.put("interruption_latch_observed",true).put("interruption_latch_synced",true);
            // A previously published interruption remains blocked without growing a new archive on every launch.
            if(decision.priorRecordValid&&"interrupted".equals(decision.priorStatus)){
                return;
            }
            startupRecovery.put("preserved_records",archivePriorRecords(records));
            persistStartupRecord("interrupted",false);
        }catch(Exception error){
            // Keep the original evidence unchanged when it cannot be preserved safely. Stay blocked in memory.
            log=log+"旧会话记录无法完整保存；仍保持阻塞，不会据此认定退出完成。\n";
        }
    }

    /** Read-only presentation from an already accepted private terminal journal.
     * Old, incomplete or mismatched presentation fields simply remain hidden. */
    private static String restoredOutcomeSummary(JSONObject prior){
        try{
            if(prior==null||!prior.has("user_explanation")||!prior.has("display_summary")
                    ||!("failed".equals(prior.get("status"))||"partial".equals(prior.get("status")))
                    ||!Boolean.TRUE.equals(prior.get("cleanup_known"))||!Boolean.FALSE.equals(prior.get("completion_verified")))return "";
            JSONObject reason=prior.getJSONObject("user_explanation");
            String task=prior.getString("task_id"),owner=prior.getString("instruction_sha256");
            if(!"hepta.task-user-explanation.v1".equals(reason.get("schema"))
                    ||!task.matches("[0-9a-f]{32}")||!owner.matches("[0-9a-f]{64}")
                    ||!task.equals(reason.get("task_id"))||!owner.equals(reason.get("owner_sha256"))
                    ||!Boolean.FALSE.equals(reason.get("changes_task_status"))||!Boolean.FALSE.equals(reason.get("grants_tool_authority"))
                    ||!Boolean.FALSE.equals(reason.get("business_verified"))||!Boolean.TRUE.equals(reason.get("model_summary_preserved")))return "";
            String code=reason.getString("code"),source=reason.getString("source");
            boolean known=("native_xiaomi_login_page".equals(code)&&"version_bound_native_provider_terminal".equals(source))
                    ||("APP_ALREADY_ON_MAIN_DISPLAY".equals(code)&&"owned_background_broker_refusal".equals(source))
                    ||("goal_verifier_unavailable".equals(code)&&"completion_contract".equals(source));
            Object message=reason.get("message"),raw=prior.get("state"),display=prior.get("display_summary");
            if(!known||!(message instanceof String)||!(raw instanceof String)||!(display instanceof String)
                    ||((String)message).isEmpty()||((String)message).length()>512||((String)display).length()>4096
                    ||!display.equals(message+"\n\n任务记录："+raw))return "";
            return (String)display;
        }catch(Exception unavailable){return "";}
    }

    private static boolean recordExists(File file)throws Exception{
        try{android.system.Os.lstat(file.getPath());return true;}
        catch(android.system.ErrnoException error){if(error.errno==android.system.OsConstants.ENOENT)return false;throw error;}
    }

    /** Create once; never unlink a partial latch or mutate the old AtomicFile on failure. */
    private static void createInterruptionLatch(File latch,JSONObject reason)throws Exception{
        if(!latch.getCanonicalFile().equals(latch))throw new IOException("interruption latch path is not private");
        JSONObject value=new JSONObject().put("schema","hepta.session-interruption-latch.v1")
                .put("blocked",true).put("cleanup_known",false).put("automatic_resume",false)
                .put("app_uid",android.os.Process.myUid()).put("created_wall_ms",System.currentTimeMillis())
                .put("recovery_reason",reason);
        byte[] bytes=value.toString(2).getBytes(StandardCharsets.UTF_8);
        FileDescriptor out=android.system.Os.open(latch.getPath(),android.system.OsConstants.O_WRONLY
                |android.system.OsConstants.O_CREAT|android.system.OsConstants.O_EXCL
                |android.system.OsConstants.O_NOFOLLOW|android.system.OsConstants.O_CLOEXEC,0600);
        try{
            int offset=0;
            while(offset<bytes.length){int count=android.system.Os.write(out,bytes,offset,bytes.length-offset);
                if(count<=0)throw new IOException("interruption latch write was incomplete");offset+=count;}
            android.system.Os.fsync(out);
        }finally{android.system.Os.close(out);}
        FileDescriptor directory=android.system.Os.open(latch.getParentFile().getPath(),android.system.OsConstants.O_RDONLY
                |android.system.OsConstants.O_NOFOLLOW|android.system.OsConstants.O_CLOEXEC,0);
        try{
            android.system.StructStat parent=android.system.Os.fstat(directory);
            if(!android.system.OsConstants.S_ISDIR(parent.st_mode)||parent.st_uid!=android.os.Process.myUid())
                throw new IOException("interruption latch parent is not an owned directory");
            android.system.Os.fsync(directory);
        }finally{android.system.Os.close(directory);}
    }

    private static byte[] readSessionRecord(File file)throws Exception{
        if(!file.getCanonicalFile().equals(file))throw new IOException("session record is not a direct private file");
        android.system.StructStat stat=android.system.Os.lstat(file.getPath());
        if(!android.system.OsConstants.S_ISREG(stat.st_mode)||stat.st_uid!=android.os.Process.myUid()
                ||stat.st_nlink!=1||(stat.st_mode&0777)!=0600||stat.st_size<0||stat.st_size>SESSION_LIMIT)
            throw new IOException("session record ownership, type or size is invalid");
        try(FileInputStream in=new FileInputStream(file);ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
            byte[] buffer=new byte[4096];int n;
            while((n=in.read(buffer))!=-1){if(bytes.size()+n>SESSION_LIMIT)throw new IOException("session record too large");bytes.write(buffer,0,n);}
            return bytes.toByteArray();
        }
    }

    private JSONArray archivePriorRecords(File[] records)throws Exception{
        File dir=new File(context.getFilesDir().getCanonicalFile(),"session-recovery");
        if(!dir.getCanonicalFile().equals(dir)||(!dir.isDirectory()&&!dir.mkdir()))throw new IOException("cannot preserve prior session");
        android.system.Os.chmod(dir.getPath(),0700);
        JSONArray archived=new JSONArray();
        for(File record:records){
            if(!recordExists(record))continue;
            byte[] bytes=readSessionRecord(record);
            String sha=HeptaAccessibilityService.sha(bytes);
            File target=new File(dir,record.getName()+"."+sha+".json");
            if(target.createNewFile()){
                android.system.Os.chmod(target.getPath(),0600);
                try(FileOutputStream out=new FileOutputStream(target)){out.write(bytes);out.getFD().sync();}
            }else if(!sha.equals(HeptaAccessibilityService.sha(readSessionRecord(target)))){
                throw new IOException("prior-session archive is incomplete or differs");
            }
            archived.put(new JSONObject().put("original_name",record.getName()).put("path",target.getPath())
                    .put("sha256",sha).put("bytes",bytes.length));
        }
        return archived;
    }

    /** Only closes a previously recorded display; never resumes an interrupted controller. */
    public void reconcileBackgroundFromOwnerButton(){
        LocalProbeApplication.requirePermissionPreparationIdle(context);
        if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("background cleanup must begin on main thread");
        if(isRunning()||recovering||journalQueue.pending())throw new IllegalStateException("请先停止任务并等待会话记录真实退出");
        try{
            if(BootstrapProfileRecoveryClient.hasOrigin(context)){reconcileBootstrapFailureFromOwnerButton();return;}
            if(PublicProfileBusinessRecoveryClient.hasBusinessOrigin(context)){reconcileBusinessBackgroundFromOwnerButton();return;}
        }catch(Exception unavailable){blocked=true;setState("业务后台恢复无法开始："+HeptaAccessibilityService.message(unavailable));return;}
        final long epoch=++generation;final HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        final LocalTaskController priorController=controller;
        final BackgroundSession.ReconciliationCheck prelaunchCheck=new BackgroundSession.ReconciliationCheck(){
            public void check()throws Exception{
                if(!recovering||generation!=epoch||pending||controller!=priorController
                        ||(priorController!=null&&priorController.isRunning())||journalQueue.pending())
                    throw new IOException("启动前恢复的普通 UI 会话已变化");
                if(service==null){if(priorController!=null)throw new IOException("原控制器服务无法核验");}
                else if(service!=HeptaAccessibilityService.connected()
                        ||(!service.prelaunchReconciliationIdle(priorController)&&!service.postlaunchReconciliationIdle(priorController)
                                &&!service.publicProfileReconciliationIdle(priorController)
                                &&!service.personalNotesReconciliationIdle(priorController)))
                    throw new IOException("原控制器观察、动作或取消工作尚未排空");
            }
        };
        recovering=true;setState("正在核验并释放上一次后台空间；不会恢复或重做任务…");
        recoveryWorker.execute(new Runnable(){public void run(){
            BackgroundSession.Cleanup result=null;WebFlightSession.Cleanup webResult=null;Exception failure=null;
            try{
                // Recovery may need actual VD absence after a dead helper process.
                // Each side retains its own proof; releasing the VD never proves helper retirement.
                result=BackgroundSession.reconcile(context,prelaunchCheck);
                if(result!=null&&result.known)webResult=WebFlightSession.reconcile(context);
            }catch(Exception error){failure=error;}
            readLeaseState();
            final BackgroundSession.Cleanup observed=result;final WebFlightSession.Cleanup observedWeb=webResult;final Exception error=failure;
            main.post(new Runnable(){public void run(){
                if(generation!=epoch)return;
                recovering=false;
                if(error!=null){setState("后台空间清理未确认："+HeptaAccessibilityService.message(error));return;}
                if(observed==null||!observed.known||observedWeb==null||!observedWeb.known){setState("后台空间或网页工具仍未确认释放，继续暂停新任务；请稍后再次清理");return;}
                try{if(service!=null&&service==HeptaAccessibilityService.connected()){
                    service.acceptBackgroundReconciliation(observed);service.acceptWebReconciliation(observedWeb);
                }}
                catch(Exception mismatch){blocked=true;setState("后台释放凭据未匹配原会话："+HeptaAccessibilityService.message(mismatch));return;}
                setState("后台空间已确认释放。旧任务不会恢复；若会话仍中断，请确认中断后建立新会话。");
            }});
        }});
    }

    /** A distinct owner-button cleanup. It never completes control acknowledgement. */
    /** Separate typed bootstrap recovery; the original interruption ACK remains
     * a later owner action and continues to create the new idle session. */
    private void reconcileBootstrapFailureFromOwnerButton(){
        final LocalProbeApplication application=(LocalProbeApplication)context;
        final HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        final LocalTaskController priorController=controller;final String priorTask=taskId,priorOwner=instructionSha;
        if(service==null||priorController!=null||priorTask==null||priorOwner==null||!blocked||pending||isRunning()||recovering||journalQueue.pending()
                ||BootstrapProfileRecoveryClient.workPending()||WebFlightSession.hasUnreleased(context)
                ||!service.bootstrapFailureReconciliationIdle(priorController,priorTask,priorOwner))
            throw new IllegalStateException("启动失败恢复需要升级后的原阻塞任务和空闲服务");
        final LocalProbeApplication.BackgroundRecoveryReservation reservation=application.reserveBackgroundRecovery();
        final long epoch=++generation;recovering=true;
        final BootstrapProfileRecoveryClient.Check check=new BootstrapProfileRecoveryClient.Check(){
            public void check()throws Exception{checkOrigin(priorTask,priorOwner);}
            public void checkOrigin(String task,String owner)throws Exception{
                reservation.check();
                if(!recovering||generation!=epoch||!blocked||pending||controller!=null||journalQueue.pending()
                        ||!priorTask.equals(task)||!priorOwner.equals(owner)||!priorTask.equals(taskId)||!priorOwner.equals(instructionSha)
                        ||service!=HeptaAccessibilityService.connected()||!service.bootstrapFailureReconciliationIdle(null,task,owner)
                        ||WebFlightSession.hasUnreleased(context))
                    throw new IOException("启动失败恢复的原任务、服务或预约已变化");
            }
        };
        setState("正在独立核验启动失败后台空间的当前缺席；保留原任务和中断记录…");
        Runnable worker=new Runnable(){public void run(){
            BootstrapProfileRecoveryClient.Receipt result=null;Exception failure=null;
            try{check.check();result=BackgroundSession.reconcileBootstrapFailure(context,check);}catch(Exception error){failure=error;}
            readLeaseState();final BootstrapProfileRecoveryClient.Receipt observed=result;final Exception error=failure;
            BootstrapProfileRecoveryClient.afterOwnedCheckerDrain(new Runnable(){public void run(){
                Runnable completion=new Runnable(){public void run(){
                    try{
                        check.check();if(error!=null)throw error;
                        if(observed==null)throw new IOException("启动失败恢复没有完整当前缺席凭据");
                        service.acceptBootstrapFailureReconciliation(observed,priorTask,priorOwner);
                        setState("后台空间已独立确认缺席；启动失败原件保持不变。请另行确认中断后建立新会话。");
                    }catch(Exception mismatch){blocked=true;setState("启动失败后台恢复未完成："+HeptaAccessibilityService.message(mismatch));}
                    finally{
                        try{reservation.close();}
                        catch(RuntimeException retained){blocked=true;setState("后台恢复预约未归还，仍暂停新任务："+HeptaAccessibilityService.message(retained));}
                        finally{recovering=false;publish();}
                    }
                }};
                if(!main.post(completion)){try{reservation.close();}finally{blocked=true;recovering=false;}}
            }});
        }};
        try{recoveryWorker.execute(worker);}
        catch(RejectedExecutionException refused){try{reservation.close();}finally{recovering=false;blocked=true;}throw refused;}
        catch(RuntimeException unknown){blocked=true;setState("启动失败恢复提交状态未知；保留原预约和中断记录。");throw unknown;}
    }

    private void reconcileBusinessBackgroundFromOwnerButton(){
        final LocalProbeApplication application=(LocalProbeApplication)context;
        final HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        final LocalTaskController priorController=controller;final String priorTask=taskId,priorOwner=instructionSha;
        if(service==null||priorTask==null||priorOwner==null||!blocked||pending||isRunning()||recovering||journalQueue.pending()
                ||PublicProfileBusinessRecoveryClient.workPending())throw new IllegalStateException("业务恢复需要原阻塞任务及真实空闲服务");
        final LocalProbeApplication.BackgroundRecoveryReservation reservation=application.reserveBackgroundRecovery();
        final long epoch=++generation;recovering=true;
        final BackgroundSession.BusinessReconciliationCheck check=new BackgroundSession.BusinessReconciliationCheck(){
            public void check()throws Exception{checkBusiness(priorTask,priorOwner);}
            public void checkBusiness(String task,String owner)throws Exception{
                reservation.check();
                if(!recovering||generation!=epoch||!blocked||pending||controller!=priorController||taskId==null||instructionSha==null
                        ||!priorTask.equals(task)||!priorOwner.equals(owner)||!priorTask.equals(taskId)||!priorOwner.equals(instructionSha)
                        ||priorController!=null&&priorController.isRunning()||journalQueue.pending()
                        ||service!=HeptaAccessibilityService.connected()||!service.publicProfileBusinessReconciliationIdle(priorController,task,owner))
                    throw new IOException("业务恢复的实际任务、服务或队列预约发生变化");
            }
        };
        setState("正在独立核验旧业务退出与后台空间缺席；原任务结果和中断标记保持不变…");
        Runnable worker=new Runnable(){public void run(){
            BackgroundSession.Cleanup result=null;WebFlightSession.Cleanup webResult=null;Exception failure=null;
            try{check.check();result=BackgroundSession.reconcileBusiness(context,check);
                if(result!=null&&result.businessRetiredForRecovery())webResult=WebFlightSession.reconcile(context);
            }catch(Exception error){failure=error;}
            readLeaseState();
            final BackgroundSession.Cleanup observed=result;final WebFlightSession.Cleanup observedWeb=webResult;final Exception error=failure;
            PublicProfileBusinessRecoveryClient.afterOwnedCheckerDrain(new Runnable(){public void run(){
                Runnable completion=new Runnable(){public void run(){
                    try{
                        check.check();
                        if(error!=null)throw error;
                        if(observed==null||!observed.businessRetiredForRecovery()||observedWeb==null||!observedWeb.known)
                            throw new IOException("业务恢复或独立网页工具尚未确认退出");
                        service.acceptBackgroundReconciliation(observed);service.acceptWebReconciliation(observedWeb);
                        // Deliberately keep blocked and all old journal fields. The
                        // existing two-stage owner acknowledgement is a later action.
                        setState(observed.businessLiveRecovery==null?"后台空间已独立确认释放；旧任务结果仍保留。请另行确认中断后建立新会话。":
                                "后台实时资源已退役，Recent 历史仍保留；旧清理结果仍为未知。请另行确认中断后建立新会话，同一 App 的新任务仍须通过独立准入。");
                    }catch(Exception mismatch){blocked=true;setState("业务后台恢复未完成："+HeptaAccessibilityService.message(mismatch));}
                    finally{
                        try{reservation.close();}
                        catch(RuntimeException retained){blocked=true;setState("后台恢复预约未确认归还，仍暂停新任务："+HeptaAccessibilityService.message(retained));}
                        finally{recovering=false;publish();}
                    }
                }};
                if(!main.post(completion)){
                    // No UI acceptance is invented. Return only the actual model
                    // reservation, after the owned process/reader have really drained.
                    try{reservation.close();}finally{blocked=true;recovering=false;}
                }
            }});
        }};
        try{recoveryWorker.execute(worker);}
        catch(RejectedExecutionException refused){try{reservation.close();}finally{recovering=false;blocked=true;}throw refused;}
        catch(RuntimeException unknown){
            // An indeterminate submission may still own the worker. Its actual
            // completion alone may return the held reservation; keep the barrier.
            blocked=true;setState("业务恢复提交状态未知；仍保留原预约与中断记录。");throw unknown;
        }
    }

    /** Ordinary UI callbacks capture values only; the serial writer owns all disk operations. */
    private void persist(String status,boolean cleanupKnown) {
        final long epoch=generation;
        final SessionJournalQueue.Failure failure=journalFailureHook();
        final byte[] snapshot;
        try{snapshot=snapshotSession(status,cleanupKnown);}
        catch(Exception error){failure.failed(error);failSessionWrite(epoch,error);return;}
        boolean submitted=journalQueue.submit(new SessionJournalQueue.Write(){public void run()throws Exception{
            writeSessionSnapshot(snapshot);
        }},new SessionJournalQueue.Completion(){public void finished(SessionJournalQueue.Result result){
            if(!result.success||journalQueue.failed())failSessionWrite(epoch,result.error);else publish();
        }},failure);
        if(!submitted)failSessionWrite(epoch,new IOException("session write submission unconfirmed"));
    }
    private SessionJournalQueue.Failure journalFailureHook(){
        final LocalTaskController selected=controller;
        final String capturedTask=selected==null?null:selected.currentTaskId();
        return new SessionJournalQueue.Failure(){public void failed(Exception error){
            blocked=true;
            if(selected!=null&&capturedTask!=null)selected.stopIfTask(capturedTask);
            logJournalFailure(journalFailureDetails("queue_failure_hook",error));
        }};
    }
    /** Bounded diagnostics only: never writes a journal or grants task/recovery permission. */
    private static String journalFailureDetails(String stage,Exception error){
        final StringBuilder value=new StringBuilder("session_journal_failure stage="+stage+"\n");
        final boolean[] truncated={false};
        java.io.Writer bounded=new java.io.Writer(){
            public void write(char[] text,int offset,int count){
                int accepted=Math.min(count,Math.max(0,8192-value.length()));
                value.append(text,offset,accepted);if(accepted<count)truncated[0]=true;
            }
            public void flush(){}
            public void close(){}
        };
        java.io.PrintWriter printer=new java.io.PrintWriter(bounded);
        if(error==null)printer.println("original exception unavailable; queue failure already observed");
        else error.printStackTrace(printer);
        printer.flush();
        if(truncated[0])value.append("\n[exception diagnostic truncated at 8192 characters]");
        return value.toString();
    }
    private static void logJournalFailure(String details){
        // Small logcat records preserve the bounded original stack, including caused-by/suppressed errors.
        // A logging failure cannot release or replace the ordinary journal failure barrier.
        try{for(int offset=0;offset<details.length();offset+=1000)
            android.util.Log.e("HeptaSessionJournal",details.substring(offset,Math.min(details.length(),offset+1000)));
        }catch(RuntimeException unavailable){/* diagnostic sink only */}
    }
    private void failSessionWrite(long expectedEpoch,Exception error){
        blocked=true;
        if(expectedEpoch==generation){
            pending=false;generation++;
            if(pendingStart!=null)main.removeCallbacks(pendingStart);pendingStart=null;
        }
        // Only the job's captured failure hook can cancel a task. Never look up
        // a replacement controller in this potentially late UI callback.
        state="会话记录保存未确认；已请求停止任务，暂不接受新任务。";
        String details=journalFailureDetails("main_ack_epoch_"+expectedEpoch,error);logJournalFailure(details);
        // This log is shown only inside the existing owner-opened Advanced Diagnostics panel.
        log=log+state+"\n"+details+"\n";if(log.length()>16000)log=log.substring(log.length()-16000);
        publish();
    }
    private byte[] snapshotSession(String status,boolean cleanupKnown)throws Exception {
        final LocalTaskController.TaskResult completed=lastResult;
        if(taskId!=null&&controller!=null&&taskId.equals(controller.currentTaskId()))actualScopeSha=controller.currentActualScopeSha256();
            JSONObject value=new JSONObject().put("schema","hepta.local-session.v1").put("status",status)
                .put("task_id",taskId==null?JSONObject.NULL:taskId).put("origin",origin==null?JSONObject.NULL:origin)
                .put("instruction_sha256",instructionSha==null?JSONObject.NULL:instructionSha)
                    .put("task_authorization_sha256",taskAuthorization==null?JSONObject.NULL:taskAuthorization.sha256)
                    .put("task_authorization",taskAuthorization==null?JSONObject.NULL:new JSONObject(taskAuthorization.evidence()))
                    .put("background_request",backgroundSelection==null?JSONObject.NULL:backgroundSelection.json())
                .put("debug_nonce_sha256",nonceSha==null?JSONObject.NULL:nonceSha)
                .put("expected_scope_sha256",QualificationScopeConfig.nullable(expectedScopeSha))
                .put("actual_scope_sha256",QualificationScopeConfig.nullable(actualScopeSha))
                .put("state",state).put("pending",pending).put("running",isRunning()).put("blocked",blocked)
                .put("cleanup_known",cleanupKnown).put("app_uid",android.os.Process.myUid()).put("updated_wall_ms",System.currentTimeMillis())
                .put("external_model",false).put("automatic_resume",false).put("goal_independently_verified",false);
            if(startupRecovery!=null)value.put("startup_recovery",startupRecovery);
            if(acknowledgedSession!=null){
                RecoveryJournalTransaction.Acknowledgement a=acknowledgedSession.acknowledgement;
                value.put("session_id",a.sessionId).put("recovery_transaction_id",a.transactionId)
                    .put("recovery_ack_sha256",a.ackSha256).put("old_native_cleanup","unknown")
                    .put("old_session_disposition","interrupted_not_resumed")
                    .put("process_inventory_scope",RecoveryJournalTransaction.SCOPE);
            }
            if(completed!=null){
                value.put("evidence_directory",completed.evidenceDirectory==null?JSONObject.NULL:completed.evidenceDirectory.getPath())
                    .put("model_reported_success",completed.modelReportedSuccess).put("steps",completed.steps)
                    .put("completion_verified",completed.completionVerified)
                    .put("completion_evidence",new JSONObject(completed.completionEvidence))
                    .put("goal_independently_verified",completed.completionVerified);
                if(!completed.userExplanation.isEmpty())value.put("display_summary",completed.displaySummary)
                        .put("user_explanation",new JSONObject(completed.userExplanation));
            }
            return value.toString(2).getBytes(StandardCharsets.UTF_8);
    }
    private static final class LeaseState {
        final boolean background,web;
        LeaseState(boolean background,boolean web){this.background=background;this.web=web;}
        boolean unreleased(){return background||web;}
    }
    /** Read-only settings admission. Reuses the ordinary startup/terminal policy without acknowledging it. */
    void requireModelSettingsJournalIdle()throws Exception{
        if(Looper.myLooper()==Looper.getMainLooper())throw new IllegalStateException("settings journal read must run on a worker");
        if(isRunning()||isBlocked()||isRecovering())throw new IOException("task journal work is not idle");
        long epoch=generation;
        File files=context.getFilesDir().getCanonicalFile(),base=new File(files,"control-session.json");
        if(recordExists(new File(files,INTERRUPTION_LATCH))||recordExists(new File(files,"control-session.json.bak"))
                ||recordExists(new File(files,"control-session.json.new")))
            throw new IOException("task session has an unresolved storage marker");
        RecoveryJournalStore store=new RecoveryJournalStore(context);
        if(!store.pendingBarriers().isEmpty()||readLeaseState().unreleased())
            throw new IOException("task recovery or background/web lease is still present");
        if(recordExists(base)){
            byte[] original=readSessionRecord(base);JSONObject prior=parseSessionJson(original);verifyTerminalEvidence(prior);
            Map<String,Object> fields=fieldsOf(prior);RecoveryJournalTransaction.Proof proof=null;
            if(RecoveryJournalTransaction.IDLE_STATUS.equals(fields.get("status")))
                proof=RecoveryJournalTransaction.verifyReady(store,android.os.Process.myUid(),prior.getString("recovery_transaction_id"),original);
            if(!SessionRecovery.evaluate(fields,android.os.Process.myUid(),false,proof).allowNewTask
                    ||!java.util.Arrays.equals(original,readSessionRecord(base)))
                throw new IOException("task terminal or idle journal changed");
        }
        if(epoch!=generation||isRunning()||isBlocked()||isRecovering()||readLeaseState().unreleased()
                ||recordExists(new File(files,INTERRUPTION_LATCH))||recordExists(new File(files,"control-session.json.bak"))
                ||recordExists(new File(files,"control-session.json.new"))||!store.pendingBarriers().isEmpty())
            throw new IOException("task owner changed during settings admission");
    }
    private LeaseState readLeaseState(){
        LeaseState leases=new LeaseState(BackgroundSession.hasUnreleased(context),WebFlightSession.hasUnreleased(context));
        cachedLeaseUnreleased=leases.unreleased();return leases;
    }
    private void writeSessionSnapshot(byte[] snapshot)throws Exception {writeSessionSnapshot(snapshot,readLeaseState());}
    private void writeSessionSnapshot(byte[] snapshot,LeaseState leases)throws Exception {
        String stage="decode_snapshot";
        AtomicFile destination=null;FileOutputStream out=null;
        try{
            // This private copy cannot acquire newer task/authorization fields after queueing.
            JSONObject value=parseSessionJson(snapshot);
            stage="capture_lease_fields";
            value.put("background_lease_unreleased",leases.background).put("web_helper_lease_unreleased",leases.web);
            if(journalQueue.failed())value.put("blocked",true).put("cleanup_known",false)
                    .put("session_journal_failure_observed",true);
            stage="atomic_destination";
            destination=new AtomicFile(new File(context.getFilesDir().getCanonicalFile(),"control-session.json"));
            stage="encode_snapshot";
            byte[] written=value.toString(2).getBytes(StandardCharsets.UTF_8);
            if(written.length>SESSION_LIMIT&&value.has("completion_evidence")&&!SessionTerminalEvidence.referenced(value)){
                // Small terminal and pre-start failure records retain their original inline format.
                // Only this captured oversized result needs an independently verified external reference.
                stage="terminal_evidence_projection";
                SessionTerminalEvidence.capture(value,value.getJSONObject("completion_evidence"));
                stage="terminal_evidence_binding";bindTerminalEvidence(value);
                stage="encode_bound_terminal";written=value.toString(2).getBytes(StandardCharsets.UTF_8);
            }
            if(written.length>SESSION_LIMIT)throw new IOException("session record exceeds bounded size");
            stage="atomic_start_write";out=destination.startWrite();
            stage="private_file_mode";android.system.Os.fchmod(out.getFD(),0600);
            stage="write_flush_file_sync";out.write(written);out.flush();out.getFD().sync();
            // Android AtomicFile may log a sync/rename failure without throwing.
            // Explicit sync and byte/sidecar checks must precede the pending-start permission.
            stage="atomic_finish_write";destination.finishWrite(out);out=null;
            stage="committed_file_mode";
            File base=destination.getBaseFile();android.system.Os.chmod(base.getPath(),0600);
            stage="readback_and_sidecars";
            if(recordExists(new File(base.getPath()+".new"))||recordExists(new File(base.getPath()+".bak"))
                    ||!java.util.Arrays.equals(written,readSessionRecord(base)))
                throw new IOException("session commit readback or sidecar check failed");
            stage="canonical_parent";File parent=base.getParentFile().getCanonicalFile();
            stage="open_parent";
            FileDescriptor directory=android.system.Os.open(parent.getPath(),android.system.OsConstants.O_RDONLY
                    |android.system.OsConstants.O_NOFOLLOW|android.system.OsConstants.O_CLOEXEC,0);
            try{
                stage="verify_parent_identity";android.system.StructStat info=android.system.Os.fstat(directory);
                if(!android.system.OsConstants.S_ISDIR(info.st_mode)||info.st_uid!=android.os.Process.myUid())
                    throw new IOException("session commit parent identity differs");
                stage="parent_fsync_or_close";android.system.Os.fsync(directory);
            }finally{android.system.Os.close(directory);}
            stage="terminal_evidence_recheck";verifyTerminalEvidence(value);
        }catch(Exception error){
            IOException observed=new IOException("session journal write failed at "+stage,error);
            logJournalFailure(journalFailureDetails(stage,observed));
            if(out!=null&&destination!=null)destination.failWrite(out);
            throw observed;
        }
    }
    private void bindTerminalEvidence(JSONObject value)throws Exception {
        if(!SessionTerminalEvidence.referenced(value))return;
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);
        SessionTerminalEvidence.bind(value,root.path,android.os.Process.myUid());root.unchanged(context);
    }
    private void verifyTerminalEvidence(JSONObject value)throws Exception {
        if(!SessionTerminalEvidence.referenced(value))return;
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);
        SessionTerminalEvidence.verify(value,root.path,android.os.Process.myUid());root.unchanged(context);
    }
    /** Startup currently runs before any task or queue admission; its existing recovery boundary is retained. */
    private void persistStartupRecord(String status,boolean cleanupKnown){
        try{writeSessionSnapshot(snapshotSession(status,cleanupKnown));}
        catch(Exception error){blocked=true;logJournalFailure(journalFailureDetails("startup_record",error));
            state=state+"（会话记录保存失败，已暂停新任务）";publish();}
    }
}
