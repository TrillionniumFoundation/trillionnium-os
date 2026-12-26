package org.trillionnium.hepta.local;

import android.app.Application;

public final class LocalProbeApplication extends Application {
    private LocalModelEngine model;
    private LocalTaskSession tasks;
    private LocalModelSettings modelSettings;
    private AutomaticStartSession automaticStarts;
    private LocalModelImport modelImport;
    private MobiMindModelEngine visualDiagnostic;
    private UiVenusModelEngine uiVenusDiagnostic;
    private Mobi048AppModelEngine mobi048Diagnostic;
    private Qwen4AppModelEngine qwen4Diagnostic;
    private GuiOwlModelOnlySession guiOwlModelOnly;
    private LocalToolBenchmarkSession localToolBenchmark;
    private volatile BackgroundPermissionSession backgroundPermission;
    private ExplicitReadOnlySession explicitReadOnly;
    private ContactsModelReadSession contactsModelRead;
    private ExplicitAgentSession explicitAgent;
    private GeneralAppSession generalApp;
    private volatile boolean permissionInitialized;
    private LocalModelEngine.RecoveryBarrier recoveryBarrier;
    private LocalModelEngine.RecoveryReservation controlRecoveryAttempt;
    private BackgroundRecoveryReservation backgroundRecoveryAttempt;
    private Mobi048RecoveryReservation mobi048RecoveryAttempt;
    private Qwen4RecoveryReservation qwen4RecoveryAttempt;
    private boolean qwen4RecoveryCloseFailed;
    private boolean mobi048RecoveryCloseFailed;
    private boolean backgroundRecoveryCloseFailed;
    private boolean controlRecoveryCallbackFailed;
    private boolean reconcilingRecoveryClose;
    private boolean initialized;

    @Override public void onCreate() {
        super.onCreate();
        if (!(getPackageName()+LiteRt021Contract.PROCESS_SUFFIX).equals(Application.getProcessName())) initializeSessions();
    }

    public synchronized LocalModelEngine modelEngine() {
        initializeSessions();
        return model;
    }

    public synchronized LocalTaskSession taskSession() {
        initializeSessions();
        return tasks;
    }

    public synchronized MobiMindModelEngine mobiMindDiagnostic() {
        initializeSessions();
        return visualDiagnostic;
    }

    public synchronized UiVenusModelEngine uiVenusDiagnostic() {
        initializeSessions();
        return uiVenusDiagnostic;
    }
    public synchronized Mobi048AppModelEngine mobi048Diagnostic(){initializeSessions();return mobi048Diagnostic;}
    public synchronized BackgroundPermissionSession backgroundPermissionPreparation(){initializeSessions();return backgroundPermission;}
    synchronized ExplicitReadOnlySession explicitReadOnlySession(){initializeSessions();return explicitReadOnly;}
    synchronized ContactsModelReadSession contactsModelReadSession(){initializeSessions();return contactsModelRead;}
    ContactsModelReadSession contactsModelReadWithoutInitialize(){return contactsModelRead;}
    void requireContactsModelReadIdle(boolean recovering){
        recoveryMainThread();initializeSessions();HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if((!recovering&&service==null)||(service!=null&&!service.modelSettingsIdle())
                ||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||!otherDiagnosticsCleanWithoutExplicit()||modelSettings.isBusy()||modelImport.isBusy()
                ||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed
                ||backgroundRecoveryAttempt!=null||backgroundRecoveryCloseFailed
                ||explicitReadOnly.running()||ExplicitReadOnlySession.hasPending(this)
                ||explicitAgent.running()||ExplicitAgentSession.hasPending(this)||GeneralAppSession.blocksWork(this)
                ||contactsModelRead.running()||!model.settingsAdmissionAvailable(false)
                ||recovering!=ContactsModelReadSession.hasPending(this))
            throw new IllegalStateException("原任务、模型或后台空间尚未退出；通讯录模型只读未开始");
    }
    boolean canUseContactsModelRead(boolean recovering){try{requireContactsModelReadIdle(recovering);return true;}catch(RuntimeException refused){return false;}}
    synchronized ExplicitAgentSession explicitAgentSession(){initializeSessions();return explicitAgent;}
    ExplicitAgentSession explicitAgentWithoutInitialize(){return explicitAgent;}
    synchronized GeneralAppSession generalAppSession(){initializeSessions();return generalApp;}
    GeneralAppSession generalAppWithoutInitialize(){return generalApp;}
    void requireGeneralAppIdle(boolean recovering){
        recoveryMainThread();initializeSessions();HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if((!recovering&&service==null)||(service!=null&&!service.modelSettingsIdle())
                ||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||!otherDiagnosticsCleanWithoutExplicit()||modelSettings.isBusy()||modelImport.isBusy()
                ||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed
                ||backgroundRecoveryAttempt!=null||backgroundRecoveryCloseFailed
                ||explicitReadOnly.running()||ExplicitReadOnlySession.hasPending(this)
                ||explicitAgent.running()||ExplicitAgentSession.hasPending(this)||generalApp.running()||generalApp.cancellationPending()
                ||ContactsModelReadSession.blocksWork(this)||!model.settingsAdmissionAvailable(false)||recovering!=GeneralAppSession.hasPending(this))
            throw new IllegalStateException("任务、模型、权限或其他后台空间尚未空闲");
    }
    boolean canUseGeneralApp(boolean recovering){try{requireGeneralAppIdle(recovering);return true;}catch(RuntimeException refused){return false;}}

    void requireExplicitAgentIdle(boolean recovering){
        recoveryMainThread();initializeSessions();HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if((!recovering&&service==null)||(service!=null&&!service.modelSettingsIdle())
                ||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||!otherDiagnosticsCleanWithoutExplicit()||modelSettings.isBusy()||modelImport.isBusy()
                ||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed
                ||backgroundRecoveryAttempt!=null||backgroundRecoveryCloseFailed||explicitReadOnly.running()
                ||ExplicitReadOnlySession.hasPending(this)||explicitAgent.running()
                ||GeneralAppSession.blocksWork(this)||ContactsModelReadSession.blocksWork(this)||!model.settingsAdmissionAvailable(false)||recovering!=ExplicitAgentSession.hasPending(this))
            throw new IllegalStateException("任务、模型、权限或其他后台空间尚未空闲");
    }
    boolean canUseExplicitAgent(boolean recovering){try{requireExplicitAgentIdle(recovering);return true;}catch(RuntimeException refused){return false;}}

    void requireExplicitReadOnlyIdle(boolean recovering){
        recoveryMainThread();initializeSessions();
        HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if((!recovering&&service==null)||(service!=null&&!service.modelSettingsIdle())
                ||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||!otherDiagnosticsCleanWithoutExplicit()||modelSettings.isBusy()||modelImport.isBusy()
                ||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed
                ||backgroundRecoveryAttempt!=null||backgroundRecoveryCloseFailed||explicitReadOnly.running()
                ||explicitAgent!=null&&explicitAgent.running()||ExplicitAgentSession.hasPending(this)
                ||GeneralAppSession.blocksWork(this)||ContactsModelReadSession.blocksWork(this)||!model.settingsAdmissionAvailable(false)||recovering!=ExplicitReadOnlySession.hasPending(this))
            throw new IllegalStateException("任务、模型、权限或其他后台空间尚未空闲");
    }
    boolean canUseExplicitReadOnly(boolean recovering){
        try{requireExplicitReadOnlyIdle(recovering);return true;}catch(RuntimeException unavailable){return false;}
    }
    private void requireMobi048PeersIdle(){
        recoveryMainThread();initializeSessions();
        HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if(service==null||!service.modelSettingsIdle()||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||permissionPreparationBlocksWork()||visualDiagnostic.isBusy()||visualDiagnostic.isBlocked()
                ||uiVenusDiagnostic.isBusy()||uiVenusDiagnostic.isBlocked()||modelSettings.isBusy()||modelImport.isBusy()
                ||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed
                ||backgroundRecoveryAttempt!=null||backgroundRecoveryCloseFailed||mobi048RecoveryAttempt!=null||mobi048RecoveryCloseFailed
                ||qwen4Diagnostic.isBusy()||qwen4Diagnostic.isBlocked()||qwen4RecoveryAttempt!=null||qwen4RecoveryCloseFailed)
            throw new IllegalStateException("任务、诊断、模型设置或恢复核验尚未空闲；048 诊断未开始");
    }
    void requireMobi048StartIdle(){
        requireMobi048PeersIdle();
        if(mobi048Diagnostic.isBusy()||mobi048Diagnostic.isBlocked()||model.isBusy()||!model.settingsAdmissionAvailable(false))
            throw new IllegalStateException("本地模型进程槽或048诊断未空闲");
    }
    boolean canStartMobi048Diagnostic(){
        try{requireMobi048StartIdle();return true;}catch(RuntimeException unavailable){return false;}
    }
    java.util.Map<String,Object> mobi048ReservedIdleSnapshot(String id){
        requireMobi048PeersIdle();
        if(!mobi048Diagnostic.ownsReservation(id)||mobi048Diagnostic.isBlocked()||!model.isBusy())
            throw new IllegalStateException("048诊断不再持有其已预约进程槽");
        java.util.Map<String,Object> m=new java.util.LinkedHashMap<String,Object>();
        m.put("schema","hepta.mobi048.normal-app-admission.v1");m.put("observed_elapsed_ms",android.os.SystemClock.elapsedRealtime());
        m.put("request_id",id);m.put("app_uid",android.os.Process.myUid());m.put("app_pid",android.os.Process.myPid());
        m.put("task_running",tasks.isRunning());m.put("task_blocked",tasks.isBlocked());m.put("task_recovering",tasks.isRecovering());
        m.put("task_has_background_lease",tasks.hasBackgroundLease());m.put("model_slot_busy",model.isBusy());
        m.put("model_slot_owned_by_this_diagnostic",mobi048Diagnostic.ownsReservation(id));
        m.put("visual_diagnostic_busy",visualDiagnostic.isBusy());m.put("visual_diagnostic_blocked",visualDiagnostic.isBlocked());
        m.put("ui_venus_busy",uiVenusDiagnostic.isBusy());m.put("ui_venus_blocked",uiVenusDiagnostic.isBlocked());
        m.put("model_settings_busy",modelSettings.isBusy());m.put("model_import_busy",modelImport.isBusy());
        m.put("permission_preparation_blocks",permissionPreparationBlocksWork());
        m.put("accessibility_model_settings_idle",HeptaAccessibilityService.connected().modelSettingsIdle());
        m.put("input_actions_authorized",false);m.put("model_output_dispatch_authorized",false);
        return m;
    }
    public synchronized Qwen4AppModelEngine qwen4Diagnostic(){initializeSessions();return qwen4Diagnostic;}
    synchronized GuiOwlModelOnlySession guiOwlModelOnly(){initializeSessions();return guiOwlModelOnly;}
    synchronized LocalToolBenchmarkSession localToolBenchmark(){initializeSessions();return localToolBenchmark;}
    void requireLocalToolBenchmarkIdle(){
        requireGeneralAppIdle(false);
        if(localToolBenchmark==null||localToolBenchmark.isBusy()||localToolBenchmark.isBlocked()||model.isBusy())
            throw new IllegalStateException("原任务、模型或比较记录尚未空闲");
        LocalToolBenchmarkContract.requireConfiguration(model.configuration());
    }
    boolean canStartLocalToolBenchmark(){try{requireLocalToolBenchmarkIdle();return true;}catch(RuntimeException refused){return false;}}
    void requireLocalToolBenchmarkRecoveryPeersIdle(){
        recoveryMainThread();initializeSessions();HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if(service==null||!service.modelSettingsIdle()||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||permissionPreparationBlocksWork()||visualDiagnostic.isBlocked()||visualDiagnostic.isBusy()
                ||uiVenusDiagnostic.isBlocked()||uiVenusDiagnostic.isBusy()
                ||mobi048Diagnostic.isBlocked()||mobi048Diagnostic.isBusy()||mobi048RecoveryAttempt!=null||mobi048RecoveryCloseFailed
                ||qwen4Diagnostic.isBlocked()||qwen4Diagnostic.isBusy()||qwen4RecoveryAttempt!=null||qwen4RecoveryCloseFailed
                ||GuiOwlModelOnlySession.blocksWork(this)||modelSettings.isBusy()||modelImport.isBusy()
                ||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed
                ||backgroundRecoveryAttempt!=null||backgroundRecoveryCloseFailed
                ||explicitReadOnly.running()||ExplicitReadOnlySession.hasPending(this)
                ||explicitAgent.running()||ExplicitAgentSession.hasPending(this)
                ||generalApp.running()||generalApp.cancellationPending()||GeneralAppSession.hasPending(this)
                ||ContactsModelReadSession.blocksWork(this)||localToolBenchmark==null
                ||localToolBenchmark.coordinatorBusy()||!LocalToolBenchmarkSession.blocksWork(this))
            throw new IllegalStateException("原比较协调线程、任务、设置或其他后台域尚未空闲");
    }
    boolean canRecoverLocalToolBenchmark(){
        try{requireLocalToolBenchmarkRecoveryPeersIdle();return localToolBenchmark.recoveryAvailable();}
        catch(RuntimeException refused){return false;}
    }


    void requireGuiOwlModelOnlyIdle(){
        requireGeneralAppIdle(false);
        if(guiOwlModelOnly==null||guiOwlModelOnly.isBusy()||guiOwlModelOnly.isBlocked()||model.isBusy())
            throw new IllegalStateException("original model slot or model-only qualification is not idle");
    }
    boolean canStartGuiOwlModelOnly(){try{requireGuiOwlModelOnlyIdle();return true;}catch(RuntimeException refused){return false;}}
    /** Called on the ordinary main process's UI thread after its owned-control check. */
    LocalModelEngine.ServiceTaskLease reserveLiteRtModelOnlyQualification(String taskId,int contextTokens){
        if(!getPackageName().equals(Application.getProcessName()))
            throw new IllegalStateException("qualification must reserve the actual main-process model slot");
        requireGuiOwlModelOnlyIdle();
        return model.reserveModelOnlyService(taskId,contextTokens);
    }


    private void requireQwen4PeersIdle(){
        recoveryMainThread();initializeSessions();
        HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if(service==null||!service.modelSettingsIdle()||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||permissionPreparationBlocksWork()||visualDiagnostic.isBusy()||visualDiagnostic.isBlocked()
                ||uiVenusDiagnostic.isBusy()||uiVenusDiagnostic.isBlocked()||modelSettings.isBusy()||modelImport.isBusy()
                ||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed
                ||backgroundRecoveryAttempt!=null||backgroundRecoveryCloseFailed||qwen4RecoveryAttempt!=null||qwen4RecoveryCloseFailed
                ||mobi048Diagnostic.isBusy()||mobi048Diagnostic.isBlocked()||mobi048RecoveryAttempt!=null||mobi048RecoveryCloseFailed)
            throw new IllegalStateException("任务、诊断、模型设置或恢复核验尚未空闲；Qwen4 诊断未开始");
    }
    void requireQwen4StartIdle(){
        requireQwen4PeersIdle();
        if(qwen4Diagnostic.isBusy()||qwen4Diagnostic.isBlocked()||model.isBusy()||!model.settingsAdmissionAvailable(false))
            throw new IllegalStateException("本地模型进程槽或Qwen4诊断未空闲");
    }
    boolean canStartQwen4Diagnostic(){
        try{requireQwen4StartIdle();return true;}catch(RuntimeException unavailable){return false;}
    }
    java.util.Map<String,Object> qwen4ReservedIdleSnapshot(String id){
        requireQwen4PeersIdle();
        if(!qwen4Diagnostic.ownsReservation(id)||qwen4Diagnostic.isBlocked()||!model.isBusy())
            throw new IllegalStateException("Qwen4诊断不再持有其已预约进程槽");
        java.util.Map<String,Object> m=new java.util.LinkedHashMap<String,Object>();
        m.put("schema","hepta.mobi048.qwen4.normal-app-admission.v1");m.put("observed_elapsed_ms",android.os.SystemClock.elapsedRealtime());
        m.put("request_id",id);m.put("app_uid",android.os.Process.myUid());m.put("app_pid",android.os.Process.myPid());
        m.put("task_running",tasks.isRunning());m.put("task_blocked",tasks.isBlocked());m.put("task_recovering",tasks.isRecovering());
        m.put("task_has_background_lease",tasks.hasBackgroundLease());m.put("model_slot_busy",model.isBusy());
        m.put("model_slot_owned_by_this_diagnostic",qwen4Diagnostic.ownsReservation(id));
        m.put("visual_diagnostic_busy",visualDiagnostic.isBusy());m.put("visual_diagnostic_blocked",visualDiagnostic.isBlocked());
        m.put("ui_venus_busy",uiVenusDiagnostic.isBusy());m.put("ui_venus_blocked",uiVenusDiagnostic.isBlocked());
        m.put("model_settings_busy",modelSettings.isBusy());m.put("model_import_busy",modelImport.isBusy());
        m.put("permission_preparation_blocks",permissionPreparationBlocksWork());
        m.put("accessibility_model_settings_idle",HeptaAccessibilityService.connected().modelSettingsIdle());
        m.put("input_actions_authorized",false);m.put("model_output_dispatch_authorized",false);
        return m;
    }
    /** Does not initialize recursively when queried by the model constructor/startup inspection. */
    boolean permissionPreparationBlocksWork(){return !permissionInitialized||backgroundPermission==null||backgroundPermission.blocksOtherWork();}
    static boolean permissionPreparationBlocks(android.content.Context context){
        android.content.Context app=context.getApplicationContext();
        return !(app instanceof LocalProbeApplication)||((LocalProbeApplication)app).permissionPreparationBlocksWork()
                ||ExplicitReadOnlySession.hasPending(app)
                ||ExplicitAgentSession.blocksWork(app)&&!ExplicitAgentSession.modelCallAllowed(app)
                ||GeneralAppSession.blocksWork(app)&&!GeneralAppSession.modelCallAllowed(app)&&!GeneralAppSession.preparationCallAllowed(app)
                ||GuiOwlModelOnlySession.blocksWork(app)&&!GuiOwlModelOnlySession.modelCallAllowed(app)
                ||LocalToolBenchmarkSession.blocksWork(app)&&!LocalToolBenchmarkSession.modelCallAllowed(app)&&!LocalToolBenchmarkSession.recoveryCallAllowed(app)
                ||ContactsModelReadSession.blocksWork(app)&&!ContactsModelReadSession.modelCallAllowed(app)&&!ContactsModelReadSession.preparationCallAllowed(app);
    }
    static void requirePermissionPreparationIdle(android.content.Context context){
        if(permissionPreparationBlocks(context))throw new IllegalStateException("后台权限准备仍在运行或其进程退出未确认");
    }
    /** Only an already reserved task's closed catalogue token excludes that
     * same reservation; real preparation and either durable journal still block. */
    static void requireExplicitCataloguePreparationIdle(android.content.Context context,
            ExplicitAgentSession.CatalogueReadScope scope,
            org.trillionnium.hepta.background.ExplicitProfileChoice choice,
            org.trillionnium.hepta.background.ExplicitProfileTarget target){
        android.content.Context app=context==null?null:context.getApplicationContext();
        if(!(app instanceof LocalProbeApplication)||scope==null
                ||((LocalProbeApplication)app).permissionPreparationBlocksWork()
                ||ExplicitReadOnlySession.hasPending(app)||ExplicitAgentSession.hasPending(app)||GeneralAppSession.blocksWork(app)||ContactsModelReadSession.blocksWork(app)||LocalToolBenchmarkSession.blocksWork(app))
            throw new IllegalStateException("后台权限准备或原后台记录尚未空闲");
        scope.requireCurrent(app,choice,target);
    }
    void prepareBackgroundPermissionFromOwnerButton(){
        recoveryMainThread();initializeSessions();
        if(tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()||model.isBusy()||!otherDiagnosticsClean())
            throw new IllegalStateException("请先结束当前任务、诊断或原后台空间；权限准备不会清除这些状态");
        backgroundPermission.startFromOwnerButton();
    }

    synchronized LocalModelSettings modelSettings(){initializeSessions();return modelSettings;}
    synchronized AutomaticStartSession automaticStarts(){initializeSessions();return automaticStarts;}
    AutomaticStartSession automaticStartsIfReady(){return automaticStarts;}
    synchronized LocalModelImport modelImport(){initializeSessions();return modelImport;}
    boolean canImportLocalModel(){
        recoveryMainThread();initializeSessions();
        try{requireModelImportIdle(HeptaAccessibilityService.connected());
            return !modelImport.isBusy()&&!modelSettings.isBusy()&&model.settingsAdmissionAvailable(false);
        }catch(RuntimeException unavailable){return false;}
    }
    void requireModelImportIdle(HeptaAccessibilityService expected){
        recoveryMainThread();initializeSessions();
        if(HeptaAccessibilityService.connected()!=expected||(expected!=null&&!expected.modelSettingsIdle())
                ||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||!otherDiagnosticsClean()||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed)
            throw new IllegalStateException("请先结束任务并清理后台空间，再导入模型文件");
    }
    boolean canChangeLocalModelSettings(boolean restore){
        recoveryMainThread();initializeSessions();
        try{
            requireModelSettingsIdle(HeptaAccessibilityService.connected());
            return !modelSettings.isBusy()&&(!restore||modelSettings.restoreAvailable())&&model.settingsAdmissionAvailable(restore);
        }catch(RuntimeException unavailable){return false;}
    }
    void requireModelSettingsIdle(HeptaAccessibilityService expected){
        recoveryMainThread();initializeSessions();
        if(expected==null||HeptaAccessibilityService.connected()!=expected||!expected.modelSettingsIdle()
                ||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease()
                ||!otherDiagnosticsClean()||recoveryBarrier!=null||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed)
            throw new IllegalStateException("任务、后台空间、模型队列或屏幕读写尚未空闲；模型设置未开始");
    }

    private static void recoveryMainThread(){
        if(android.os.Looper.myLooper()!=android.os.Looper.getMainLooper())
            throw new IllegalStateException("control recovery must run on the app main thread");
    }
    private boolean otherDiagnosticsClean(){
        return otherDiagnosticsCleanWithoutExplicit()&&!ExplicitReadOnlySession.hasPending(this)
                &&(explicitReadOnly==null||!explicitReadOnly.running())
                &&!ExplicitAgentSession.hasPending(this)&&(explicitAgent==null||!explicitAgent.running())
                &&!GeneralAppSession.hasPending(this)&&(generalApp==null||!generalApp.running()&&!generalApp.cancellationPending())
                &&!ContactsModelReadSession.blocksWork(this);
    }
    private boolean otherDiagnosticsCleanWithoutExplicit(){
        return !LocalToolBenchmarkSession.blocksWork(this)&&!GuiOwlModelOnlySession.blocksWork(this)&&mobi048RecoveryAttempt==null&&!mobi048RecoveryCloseFailed&&!permissionPreparationBlocksWork()&&!visualDiagnostic.isBlocked()&&!visualDiagnostic.isBusy()
                &&!uiVenusDiagnostic.isBlocked()&&!uiVenusDiagnostic.isBusy()
                &&!mobi048Diagnostic.isBlocked()&&!mobi048Diagnostic.isBusy()
                &&qwen4RecoveryAttempt==null&&!qwen4RecoveryCloseFailed&&!qwen4Diagnostic.isBlocked()&&!qwen4Diagnostic.isBusy();
    }
    private boolean controlRecoveryEligible(){
        return !tasks.isRunning()&&otherDiagnosticsClean()
                &&backgroundRecoveryAttempt==null&&!backgroundRecoveryCloseFailed
                &&(tasks.isBlocked()||recoveryBarrier!=null);
    }


    /** Reconcile an actual close receipt, never just the earlier commit intent. */
    private void reconcileControlRecoveryClose(){
        LocalModelEngine.RecoveryReservation reservation=controlRecoveryAttempt;
        if(reconcilingRecoveryClose||controlRecoveryCallbackFailed||reservation==null||!reservation.isCloseFinished())return;
        if(!reservation.belongsTo(recoveryBarrier)){
            controlRecoveryCallbackFailed=true;
            return;
        }
        if(reservation.wasReleased()){
            recoveryBarrier=null;
            controlRecoveryAttempt=null;
            return;
        }
        reconcilingRecoveryClose=true;
        try{
            tasks.recoveryLeaseRetained();
            controlRecoveryAttempt=null;
        }catch(RuntimeException failure){
            // Keep both references and deny another borrow if the blocked-state callback failed.
            controlRecoveryCallbackFailed=true;
        }finally{
            reconcilingRecoveryClose=false;
        }
    }
    private void recoveryClosed(final LocalModelEngine.RecoveryBarrier barrier,
            final LocalModelEngine.RecoveryReservation reservation){
        Runnable reconcile=new Runnable(){@Override public void run(){
            synchronized(LocalProbeApplication.this){
                if(recoveryBarrier==barrier&&controlRecoveryAttempt==reservation)
                    reconcileControlRecoveryClose();
            }
        }};
        if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())reconcile.run();
        else{
            // If the main looper refuses the post, keep the references. A later main-thread
            // eligibility/reservation entry can reconcile the immutable close receipt.
            new android.os.Handler(android.os.Looper.getMainLooper()).post(reconcile);
        }
    }

    /** Never acknowledges a journal or releases a slot; it may reconcile an already closed attempt. */
    public synchronized boolean canAcknowledgeControlRecovery(){
        recoveryMainThread();initializeSessions();reconcileControlRecoveryClose();
        if(controlRecoveryCallbackFailed||controlRecoveryAttempt!=null||!controlRecoveryEligible())return false;
        return recoveryBarrier==null?!model.isBusy():model.canReserveRecovery(recoveryBarrier);
    }

    /** Read-only explanation after the UI has queried the existing admission gate. */
    synchronized String controlRecoveryUnavailableReason(){
        recoveryMainThread();initializeSessions();
        if(controlRecoveryCallbackFailed)return "上次恢复的收尾状态未确认，当前不能建立新会话。详情见高级诊断。";
        if(controlRecoveryAttempt!=null)return "上次中断核验仍在收尾，完成后才能建立新会话。";
        if(tasks.isRunning())return "当前任务仍在运行，请先停止任务并等待退出。";
        if(permissionPreparationBlocksWork())return "后台权限核验仍在运行或退出未确认，请先处理后台权限状态。";
        if(visualDiagnostic.isBusy()||visualDiagnostic.isBlocked())return "本地视觉诊断仍在运行或退出未确认，请先处理该诊断。";
        if(uiVenusDiagnostic.isBusy()||uiVenusDiagnostic.isBlocked())return "UiVenus 诊断仍在运行或退出未确认，请先处理该诊断。";
        if(mobi048Diagnostic.isBusy()||mobi048Diagnostic.isBlocked())return "048 诊断仍在运行或退出未确认，请查看高级诊断记录。";
        if(qwen4Diagnostic.isBusy()||qwen4Diagnostic.isBlocked())return "Qwen4 实验诊断仍在运行或需要确认中断，请查看高级诊断。";
        if(backgroundRecoveryAttempt!=null)return "后台空间核验仍在收尾，完成后才能确认中断。";
        if(backgroundRecoveryCloseFailed)return "后台空间核验的收尾状态未确认，当前不能建立新会话。详情见高级诊断。";
        if(!tasks.isBlocked()&&recoveryBarrier==null)return "当前没有待确认的中断会话。";
        if(recoveryBarrier==null?model.isBusy():!model.canReserveRecovery(recoveryBarrier))
            return "本地推理或进程核验尚未空闲，当前不能建立新会话。";
        return null;
    }

    /**
     * A background-absence check borrows the same no-child process slot, but can
     * only return it to the original interrupted-session barrier. It has no
     * commit, child attachment, journal acknowledgement or task-resume API.
     */
    final class BackgroundRecoveryReservation implements AutoCloseable {
        private final LocalModelEngine.RecoveryBarrier barrier;
        private final LocalModelEngine.RecoveryReservation reservation;
        private boolean closed;
        private BackgroundRecoveryReservation(LocalModelEngine.RecoveryBarrier barrier,
                LocalModelEngine.RecoveryReservation reservation){
            this.barrier=barrier;this.reservation=reservation;
        }
        /** May run on the serial recovery worker; every admission remains exclusive. */
        void check(){
            synchronized(LocalProbeApplication.this){
                if(closed||backgroundRecoveryAttempt!=this||recoveryBarrier!=barrier
                        ||backgroundRecoveryCloseFailed||controlRecoveryAttempt!=null
                        ||controlRecoveryCallbackFailed||!tasks.isBlocked()||tasks.isRunning()
                        ||!otherDiagnosticsClean()||modelSettings.isBusy()||modelImport.isBusy())
                    throw new IllegalStateException("background recovery no longer owns a drained blocked session");
                model.requireBackgroundRecoveryQuiescent(reservation);
            }
        }
        /** Failure and success both retain the barrier for a separate owner acknowledgement. */
        @Override public void close(){
            synchronized(LocalProbeApplication.this){
                if(closed)return;
                closed=true;
                boolean returned=false;
                try{
                    boolean same=backgroundRecoveryAttempt==this&&recoveryBarrier==barrier;
                    reservation.close();
                    if(!same||!model.backgroundRecoveryReturnedToBarrier(reservation))
                        throw new IllegalStateException("background recovery did not return its original barrier");
                    returned=true;
                }finally{
                    if(returned)backgroundRecoveryAttempt=null;
                    else backgroundRecoveryCloseFailed=true;
                }
            }
        }
    }

    /** Called only by the ordinary cleanup owner path, on the main thread. */
    synchronized BackgroundRecoveryReservation reserveBackgroundRecovery(){
        recoveryMainThread();initializeSessions();
        if(backgroundRecoveryAttempt!=null||backgroundRecoveryCloseFailed
                ||controlRecoveryAttempt!=null||controlRecoveryCallbackFailed
                ||!tasks.isBlocked()||tasks.isRunning()||!otherDiagnosticsClean()
                ||modelSettings.isBusy()||modelImport.isBusy())
            throw new IllegalStateException("background recovery or another local operation is not quiescent");
        if(recoveryBarrier==null)recoveryBarrier=model.reserveRecoveryBarrier();
        final LocalModelEngine.RecoveryReservation reservation=model.reserveRecovery(recoveryBarrier);
        final BackgroundRecoveryReservation value=new BackgroundRecoveryReservation(recoveryBarrier,reservation);
        backgroundRecoveryAttempt=value;
        try{value.check();return value;}
        catch(RuntimeException error){
            try{value.close();}catch(RuntimeException close){error.addSuppressed(close);}
            throw error;
        }
    }

    /** Only an explicit control confirmation can borrow this Application's aggregate barrier. */
    public synchronized LocalModelEngine.RecoveryReservation reserveControlRecovery(){
        recoveryMainThread();initializeSessions();reconcileControlRecoveryClose();
        if(controlRecoveryCallbackFailed||controlRecoveryAttempt!=null||!controlRecoveryEligible())
            throw new IllegalStateException("control recovery or another diagnostic is not quiescent");
        if(recoveryBarrier==null)recoveryBarrier=model.reserveRecoveryBarrier();
        final LocalModelEngine.RecoveryBarrier barrier=recoveryBarrier;
        LocalModelEngine.RecoveryReservation reservation=model.reserveRecovery(barrier);
        controlRecoveryAttempt=reservation;
        try{
            reservation.setCloseListener(closed -> recoveryClosed(barrier,closed));
            return reservation;
        }catch(RuntimeException failure){
            reservation.close();
            throw failure;
        }
    }

    /**
     * The callback freshly verifies persisted READY proof and installs the new idle session.
     * Any exception or cancellation leaves the barrier retained when the reservation closes.
     */
    public synchronized void completeControlRecovery(LocalModelEngine.RecoveryReservation reservation,
            RecoveryJournalTransaction.Proof proof,Runnable installNewSession){
        recoveryMainThread();initializeSessions();
        LocalModelEngine.RecoveryBarrier barrier=recoveryBarrier;
        if(reservation==null||reservation!=controlRecoveryAttempt||controlRecoveryCallbackFailed
                ||proof==null||installNewSession==null||barrier==null||!controlRecoveryEligible())
            throw new IllegalStateException("control recovery completion is not eligible");
        reservation.requireOwnedBy(barrier);
        RecoveryJournalTransaction.Acknowledgement ack=proof.acknowledgement;
        if(ack==null||ack.uid!=android.os.Process.myUid()||ack.uid!=getApplicationInfo().uid
                ||!reservation.transactionId().equals(ack.transactionId)
                ||ack.sessionId==null||ack.sessionId.equals(ack.transactionId)
                ||!ack.sessionId.matches("[0-9a-f]{32}")
                ||proof.newIdleSha256==null||!proof.newIdleSha256.matches("[0-9a-f]{64}")
                ||proof.commitSha256==null||!proof.commitSha256.matches("[0-9a-f]{64}"))
            throw new IllegalStateException("recovery proof belongs to another confirmation");
        installNewSession.run();
        if(tasks.isRunning()||!otherDiagnosticsClean())
            throw new IllegalStateException("another session changed during control recovery installation");
        reservation.requireOwnedBy(barrier);
        reservation.commit(barrier);
        // Keep Application ownership until close actually releases, or returns, this barrier.
    }


    private boolean mobi048RecoveryPeersIdle(){
        return !permissionPreparationBlocksWork()&&!tasks.isRunning()&&!tasks.isRecovering()&&!tasks.hasBackgroundLease()
            &&!visualDiagnostic.isBusy()&&!visualDiagnostic.isBlocked()&&!uiVenusDiagnostic.isBusy()&&!uiVenusDiagnostic.isBlocked()
            &&!modelSettings.isBusy()&&!modelImport.isBusy()&&controlRecoveryAttempt==null&&!controlRecoveryCallbackFailed
            &&backgroundRecoveryAttempt==null&&!backgroundRecoveryCloseFailed&&!mobi048RecoveryCloseFailed&&qwen4RecoveryAttempt==null&&!qwen4RecoveryCloseFailed&&!qwen4Diagnostic.isBusy();
    }
    synchronized boolean canAcknowledgeMobi048Recovery(){
        recoveryMainThread();initializeSessions();
        HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        return mobi048RecoveryAttempt==null&&mobi048Diagnostic.recoveryAvailable()&&mobi048RecoveryPeersIdle()
            &&service!=null&&service.modelSettingsIdle()
            &&(recoveryBarrier==null?!model.isBusy():model.canReserveRecovery(recoveryBarrier));
    }
    /** Dedicated no-child borrow of the same aggregate barrier; never an ExternalRunLease. */
    final class Mobi048RecoveryReservation implements RecoveryDispatch.Lease {
        final LocalModelEngine.RecoveryBarrier barrier;final LocalModelEngine.RecoveryReservation reservation;
        private boolean closed,completed;
        Mobi048RecoveryReservation(LocalModelEngine.RecoveryBarrier b,LocalModelEngine.RecoveryReservation r){barrier=b;reservation=r;}
        String transactionId(){return reservation.transactionId();}
        void check(){
            synchronized(LocalProbeApplication.this){
                if(closed||mobi048RecoveryAttempt!=this||recoveryBarrier!=barrier||!mobi048RecoveryPeersIdle()
                    ||!mobi048Diagnostic.recoveryInProgress()||mobi048Diagnostic.hasExternalReservation())
                    throw new IllegalStateException("048 recovery no longer owns a drained interrupted diagnostic");
                model.requireBackgroundRecoveryQuiescent(reservation);
            }
        }
        @Override public void close(){
            synchronized(LocalProbeApplication.this){
                if(closed)return;closed=true;
                boolean confirmed=false;
                try{
                    boolean same=mobi048RecoveryAttempt==this&&recoveryBarrier==barrier;
                    reservation.close();
                    if(!same||!reservation.isCloseFinished())throw new IllegalStateException("048 recovery close ownership unknown");
                    if(reservation.wasReleased()){
                        if(!completed)throw new IllegalStateException("uncommitted 048 recovery unexpectedly released");
                        recoveryBarrier=null;confirmed=true;
                    }
                    else if(model.backgroundRecoveryReturnedToBarrier(reservation)){
                        confirmed=true;
                        // A task barrier stays occupied for the task's separate owner acknowledgement.
                        // If this was the sole blocker, cancellation cannot strand an unreachable barrier.
                        if(completed&&!tasks.isBlocked()&&!qwen4Diagnostic.isBlocked())mobi048Diagnostic.recoveryBarrierRetained();
                    }else throw new IllegalStateException("048 recovery did not return its original barrier");
                }finally{
                    if(confirmed)mobi048RecoveryAttempt=null;
                    else{mobi048RecoveryCloseFailed=true;mobi048Diagnostic.recoveryBarrierRetained();}
                }
            }
        }
    }
    synchronized Mobi048RecoveryReservation reserveMobi048Recovery(){
        recoveryMainThread();initializeSessions();
        if(!canAcknowledgeMobi048Recovery())throw new IllegalStateException("048诊断、其它工作或当前进程槽不允许确认中断");
        if(recoveryBarrier==null)recoveryBarrier=model.reserveRecoveryBarrier();
        LocalModelEngine.RecoveryReservation r=model.reserveRecovery(recoveryBarrier);
        Mobi048RecoveryReservation value=new Mobi048RecoveryReservation(recoveryBarrier,r);mobi048RecoveryAttempt=value;
        return value;
    }
    synchronized void completeMobi048Recovery(Mobi048RecoveryReservation value,RecoveryJournalTransaction.Proof proof){
        recoveryMainThread();initializeSessions();
        if(value==null||value!=mobi048RecoveryAttempt||value.closed||!mobi048RecoveryPeersIdle()||proof==null
            ||proof.acknowledgement.uid!=android.os.Process.myUid()||proof.acknowledgement.uid!=getApplicationInfo().uid
            ||!value.transactionId().equals(proof.acknowledgement.transactionId))
            throw new IllegalStateException("048 recovery completion does not own this confirmation");
        HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if(service==null||!service.modelSettingsIdle())throw new IllegalStateException("当前控制页或读写工作尚未空闲");
        value.check();
        mobi048Diagnostic.installRecoveredIdle(proof);
        if(!tasks.isBlocked()&&!qwen4Diagnostic.isBlocked())value.reservation.commit(value.barrier);
        value.completed=true;
    }

    private boolean qwen4RecoveryPeersIdle(){
        return !permissionPreparationBlocksWork()&&!tasks.isRunning()&&!tasks.isRecovering()&&!tasks.hasBackgroundLease()
            &&!visualDiagnostic.isBusy()&&!visualDiagnostic.isBlocked()&&!uiVenusDiagnostic.isBusy()&&!uiVenusDiagnostic.isBlocked()
            &&!modelSettings.isBusy()&&!modelImport.isBusy()&&controlRecoveryAttempt==null&&!controlRecoveryCallbackFailed
            &&backgroundRecoveryAttempt==null&&!backgroundRecoveryCloseFailed&&!qwen4RecoveryCloseFailed&&mobi048RecoveryAttempt==null&&!mobi048RecoveryCloseFailed&&!mobi048Diagnostic.isBusy();
    }
    synchronized boolean canAcknowledgeQwen4Recovery(){
        recoveryMainThread();initializeSessions();
        HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        return qwen4RecoveryAttempt==null&&qwen4Diagnostic.recoveryAvailable()&&qwen4RecoveryPeersIdle()
            &&service!=null&&service.modelSettingsIdle()
            &&(recoveryBarrier==null?!model.isBusy():model.canReserveRecovery(recoveryBarrier));
    }
    /** Dedicated no-child borrow of the same aggregate barrier; never an ExternalRunLease. */
    final class Qwen4RecoveryReservation implements RecoveryDispatch.Lease {
        final LocalModelEngine.RecoveryBarrier barrier;final LocalModelEngine.RecoveryReservation reservation;
        private boolean closed,completed;
        Qwen4RecoveryReservation(LocalModelEngine.RecoveryBarrier b,LocalModelEngine.RecoveryReservation r){barrier=b;reservation=r;}
        String transactionId(){return reservation.transactionId();}
        void check(){
            synchronized(LocalProbeApplication.this){
                if(closed||qwen4RecoveryAttempt!=this||recoveryBarrier!=barrier||!qwen4RecoveryPeersIdle()
                    ||!qwen4Diagnostic.recoveryInProgress()||qwen4Diagnostic.hasExternalReservation())
                    throw new IllegalStateException("Qwen4 recovery no longer owns a drained interrupted diagnostic");
                model.requireBackgroundRecoveryQuiescent(reservation);
            }
        }
        @Override public void close(){
            synchronized(LocalProbeApplication.this){
                if(closed)return;closed=true;
                boolean confirmed=false;
                try{
                    boolean same=qwen4RecoveryAttempt==this&&recoveryBarrier==barrier;
                    reservation.close();
                    if(!same||!reservation.isCloseFinished())throw new IllegalStateException("Qwen4 recovery close ownership unknown");
                    if(reservation.wasReleased()){
                        if(!completed)throw new IllegalStateException("uncommitted Qwen4 recovery unexpectedly released");
                        recoveryBarrier=null;confirmed=true;
                    }
                    else if(model.backgroundRecoveryReturnedToBarrier(reservation)){
                        confirmed=true;
                        // A task barrier stays occupied for the task's separate owner acknowledgement.
                        // If this was the sole blocker, cancellation cannot strand an unreachable barrier.
                        if(completed&&!tasks.isBlocked()&&!mobi048Diagnostic.isBlocked())qwen4Diagnostic.recoveryBarrierRetained();
                    }else throw new IllegalStateException("Qwen4 recovery did not return its original barrier");
                }finally{
                    if(confirmed)qwen4RecoveryAttempt=null;
                    else{qwen4RecoveryCloseFailed=true;qwen4Diagnostic.recoveryBarrierRetained();}
                }
            }
        }
    }
    synchronized Qwen4RecoveryReservation reserveQwen4Recovery(){
        recoveryMainThread();initializeSessions();
        if(!canAcknowledgeQwen4Recovery())throw new IllegalStateException("Qwen4诊断、其它工作或当前进程槽不允许确认中断");
        if(recoveryBarrier==null)recoveryBarrier=model.reserveRecoveryBarrier();
        LocalModelEngine.RecoveryReservation r=model.reserveRecovery(recoveryBarrier);
        Qwen4RecoveryReservation value=new Qwen4RecoveryReservation(recoveryBarrier,r);qwen4RecoveryAttempt=value;
        return value;
    }
    synchronized void completeQwen4Recovery(Qwen4RecoveryReservation value,RecoveryJournalTransaction.Proof proof){
        recoveryMainThread();initializeSessions();
        if(value==null||value!=qwen4RecoveryAttempt||value.closed||!qwen4RecoveryPeersIdle()||proof==null
            ||proof.acknowledgement.uid!=android.os.Process.myUid()||proof.acknowledgement.uid!=getApplicationInfo().uid
            ||!value.transactionId().equals(proof.acknowledgement.transactionId))
            throw new IllegalStateException("Qwen4 recovery completion does not own this confirmation");
        HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        if(service==null||!service.modelSettingsIdle())throw new IllegalStateException("当前控制页或读写工作尚未空闲");
        value.check();
        qwen4Diagnostic.installRecoveredIdle(proof);
        if(!tasks.isBlocked()&&!mobi048Diagnostic.isBlocked())value.reservation.commit(value.barrier);
        value.completed=true;
    }

    private synchronized void initializeSessions() {
        if ((getPackageName()+LiteRt021Contract.PROCESS_SUFFIX).equals(Application.getProcessName()))
            throw new IllegalStateException("private model process cannot initialize controller sessions");
        if (initialized) return;
        if (model != null) throw new IllegalStateException("session initialization was interrupted");
        model = new LocalModelEngine(this);
        tasks = new LocalTaskSession(this, model);
        visualDiagnostic = new MobiMindModelEngine(this, model);
        uiVenusDiagnostic = new UiVenusModelEngine(this, model);
        mobi048Diagnostic = new Mobi048AppModelEngine(this,model);
        qwen4Diagnostic = new Qwen4AppModelEngine(this,model);
        guiOwlModelOnly = new GuiOwlModelOnlySession(this,model);
        localToolBenchmark = new LocalToolBenchmarkSession(this,model);
        backgroundPermission = new BackgroundPermissionSession(this,model);
        explicitReadOnly = new ExplicitReadOnlySession(this);
        contactsModelRead = new ContactsModelReadSession(this);
        explicitAgent = new ExplicitAgentSession(this);
        generalApp = new GeneralAppSession(this);
        permissionInitialized = true;
        DiagnosticStartupGate gate = new DiagnosticStartupGate(tasks.isBlocked(), visualDiagnostic.isBlocked()||mobi048Diagnostic.isBlocked()||qwen4Diagnostic.isBlocked(), uiVenusDiagnostic.isBlocked());
        gate.apply(() -> recoveryBarrier = model.reserveRecoveryBarrier());
        initialized = true;
        modelSettings = new LocalModelSettings(this,model);
        modelImport = new LocalModelImport(this,model);
        automaticStarts = new AutomaticStartSession(this,model,tasks,modelSettings,modelImport,backgroundPermission);
    }

    @Override public void onTerminate() {
        if(generalApp!=null)generalApp.stop();
        if(explicitAgent!=null)explicitAgent.stop();
        if(automaticStarts!=null)automaticStarts.close();
        if(modelImport!=null)modelImport.close();
        if(modelSettings!=null)modelSettings.close();
        if(backgroundPermission!=null)backgroundPermission.close();
        if (visualDiagnostic != null) visualDiagnostic.close();
        if (uiVenusDiagnostic != null) uiVenusDiagnostic.close();
        if (mobi048Diagnostic != null) mobi048Diagnostic.close();
        if (qwen4Diagnostic != null) qwen4Diagnostic.close();
        if (model != null) model.close();
        super.onTerminate();
    }
}

