package org.trillionnium.hepta.local;

import android.os.Looper;
import java.io.File;
import java.util.UUID;

/** One live owner Start, independent of the Activity that presented its button.
 * There is no deserializer, replay, background UI input or model fallback here.
 * The ordinary task reservation remains the only transition into execution. */
final class AutomaticStartSession {
    /** Created only inside MainActivity's existing focused owner-button checks.
     * Captures contain no Activity, View, window token or later UI text supplier. */
    static final class Capture {
        final BackgroundAutoTargetResolver.Resolution resolution;
        final BackgroundAutoTargetPreferences.Entry entry;
        final String owner,source,originalNonce,nonce;
        final TaskAuthorization originalAuthorization;
        final LocalModelEngine.RuntimeGeneration previousRuntime;
        final HeptaAccessibilityService service;
        Capture(BackgroundAutoTargetResolver.Resolution resolution,
                BackgroundAutoTargetPreferences.Entry entry,String source,String originalNonce,
                LocalModelEngine.RuntimeGeneration previous,HeptaAccessibilityService service){
            if(resolution==null||entry==null||previous==null||service==null||!"user_button".equals(source))
                throw new IllegalArgumentException("自动开始缺少同一次可见按钮捕获");
            this.resolution=resolution;this.entry=entry;this.source=source;this.originalNonce=originalNonce;
            owner=resolution.owner;previousRuntime=previous;this.service=service;
            originalAuthorization=TaskAuthorization.parse(owner);
            if(originalAuthorization.requireFindAppBeforeOpen||!originalAuthorization.allowedTools.contains("open"))
                throw new IllegalArgumentException("当前指令不允许打开应用，任务未开始");
            if(!resolution.same(owner,resolution.snapshot))throw new IllegalArgumentException("自动目标捕获不一致");
            nonce=UUID.randomUUID().toString().replace("-","");
        }
    }

    /** A private live handoff, never restored from a task or settings journal. */
    static final class Handoff {
        private final AutomaticStartSession session;
        private final Work work;
        final String owner,source,originalNonce;
        final TaskAuthorization authorization;
        final BackgroundSession.Selection selection;
        final LocalModelEngine.RuntimeGeneration runtime;
        private boolean entered;
        private Handoff(AutomaticStartSession session,Work work,
                TaskAuthorization authorization,BackgroundSession.Selection selection,
                LocalModelEngine.RuntimeGeneration runtime){
            this.session=session;this.work=work;owner=work.capture.owner;source=work.capture.source;
            originalNonce=work.capture.originalNonce;this.authorization=authorization;
            this.selection=selection;this.runtime=runtime;
        }
        void enter(LocalTaskSession tasks,LocalModelEngine engine){
            session.platform.mainOnly();
            if(entered||session.active!=work||work.cancelled||!work.scheduleAttempted
                    ||work.handoff!=this||!session.platform.owns(tasks,engine)
                    ||runtime!=session.platform.runtime()||!work.capture.entry.matches(runtime.configuration()))
                throw new IllegalStateException("自动开始没有当前一次性会话交接");
            entered=true; // A refused/unknown reservation cannot retry this Start.
        }
        boolean belongsTo(AutomaticStartSession expected){return session==expected;}
    }

    /** Platform seams are private to the real constructor; host tests may port
     * Android/settings completion, never supply a live effect capability. */
    interface Platform {
        void mainOnly();
        void requireIdle(Capture capture)throws Exception;
        void requireCurrent(Capture capture)throws Exception;
        LocalModelEngine.RuntimeGeneration runtime();
        boolean settingsBusy();
        boolean settingsBlocked();
        LocalModelSettings.Operation settings(Capture capture,LocalModelSettings.Completion completion)throws Exception;
        String settingsFailure(Capture capture);
        boolean schedule(Handoff handoff)throws Exception;
        boolean owns(LocalTaskSession tasks,LocalModelEngine engine);
        void publish();
    }
    private final Platform platform;
    private Work active;
    private String presentation;
    private boolean closed;
    private static final class Work {
        final Capture capture;
        LocalModelSettings.Completion completion;
        LocalModelSettings.Operation operation;
        boolean settingsStarted,cancelled,finishing,scheduleAttempted;
        Handoff handoff;
        Work(Capture capture){this.capture=capture;}
    }
    AutomaticStartSession(LocalProbeApplication app,LocalModelEngine engine,LocalTaskSession tasks,
            LocalModelSettings settings,LocalModelImport imports,BackgroundPermissionSession permissions){
        this(new LivePlatform(app,engine,tasks,settings,imports,permissions));
    }
    private AutomaticStartSession(Platform platform){
        if(platform==null)throw new NullPointerException("automatic Start platform");this.platform=platform;
    }
    boolean pending(){return active!=null;}
    String presentation(){return presentation;}
    /** Presentation only: no ticket or authorization can be reconstructed from this text. */
    String owner(){return active==null?null:active.capture.owner;}
    boolean ownsCompletion(LocalModelSettings.Completion completion){
        platform.mainOnly();return active!=null&&!active.cancelled&&active.settingsStarted
                &&active.operation==null&&active.completion==completion;
    }
    boolean permitsSchedule(Handoff handoff){
        platform.mainOnly();return handoff!=null&&handoff.belongsTo(this)&&active!=null
                &&active.handoff==handoff&&active.scheduleAttempted&&!active.cancelled;
    }
    void begin(Capture capture)throws Exception{
        platform.mainOnly();
        if(closed||active!=null||capture==null)throw new IllegalStateException("已有自动开始正在准备");
        platform.requireIdle(capture);platform.requireCurrent(capture);
        if(capture.previousRuntime!=platform.runtime())throw new IllegalStateException("实际模型代已变化");
        final Work work=new Work(capture);active=work;presentation=null;
        try{
            if(capture.entry.matches(capture.previousRuntime.configuration())){
                finish(work);return;
            }
            work.settingsStarted=true;
            work.completion=new LocalModelSettings.Completion(){
                public void completed(LocalModelSettings.Operation operation){settingsCompleted(work,operation);}
            };
            presentation="正在准备 "+capture.entry.label()+" 的首选模型 "+capture.entry.modelLabel()+"，完成后开始本次任务……";
            work.operation=platform.settings(capture,work.completion);
            if(work.operation==null||work.operation.previous()!=capture.previousRuntime)
                throw new IllegalStateException("模型设置操作没有绑定本次开始来源");
            publish();
        }catch(Exception failure){fail(work,"自动任务未开始："+HeptaAccessibilityService.message(failure));throw failure;}
    }
    private void settingsCompleted(Work work,LocalModelSettings.Operation operation){
        platform.mainOnly();
        // An explicit cancellation retires the Start only. Its settings operation
        // still finishes/rolls back normally and cannot reanimate the old task.
        if(active!=work||work.cancelled||closed)return;
        try{
            if(!work.settingsStarted||operation==null||operation!=work.operation
                    ||!operation.completed()||operation.previous()!=work.capture.previousRuntime)
                throw new IllegalStateException("模型设置完成不属于本次自动开始");
            if(!operation.succeeded()||operation.resulting()!=platform.runtime()){
                String detail=platform.settingsFailure(work.capture);
                throw new IllegalStateException(detail==null?"首选模型设置未成功完成":detail);
            }
            finish(work);
        }catch(Exception failure){fail(work,"自动任务未开始："+HeptaAccessibilityService.message(failure));}
    }
    void completionDeliveryFailed(LocalModelSettings.Operation operation,RuntimeException failure){
        platform.mainOnly();Work work=active;
        if(work!=null&&work.operation==operation)fail(work,"自动任务未开始：模型设置完成通知未能确认");
    }
    private void finish(Work work)throws Exception{
        if(active!=work||work.cancelled||work.finishing||work.scheduleAttempted||closed)
            throw new IllegalStateException("本次自动开始已取消或已消费");
        work.finishing=true;
        Capture capture=work.capture;
        platform.requireIdle(capture);platform.requireCurrent(capture);
        LocalModelEngine.RuntimeGeneration actual=platform.runtime();
        if(actual==null||actual.source==null||platform.settingsBusy()||platform.settingsBlocked()
                ||!capture.entry.matches(actual.configuration())
                ||(!work.settingsStarted&&actual!=capture.previousRuntime)
                ||(work.settingsStarted&&(actual==capture.previousRuntime||work.operation==null
                    ||!work.operation.succeeded()||work.operation.resulting()!=actual)))
            throw new IllegalStateException("首选模型没有形成已核验的实际配置代");
        actual.source.unchanged();platform.requireCurrent(capture);
        if(actual!=platform.runtime())throw new IllegalStateException("模型代在开始前发生变化");
        BackgroundAutoTargetResolver.StartSelection confirmed=capture.resolution.confirm(
                capture.entry,capture.nonce,actual.id,actual.source.sha());
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(capture.owner,confirmed);
        // Deliberately use the already existing strict no-controller-exception
        // path. A captured Start is not a renewed visible-button locator.
        BackgroundSession.Selection selection=new BackgroundSession.Selection(target,
                capture.entry.independentProfile(),capture.entry.independentPersonal());
        TaskAuthorization authorization=capture.originalAuthorization.forExecutionSelection(selection);
        selection.requireTaskTarget(capture.owner,authorization);
        if(authorization.requireFindAppBeforeOpen||!authorization.allowedTools.contains("open"))
            throw new IllegalStateException("当前指令不允许打开所选后台起始应用");
        actual.source.unchanged();platform.requireCurrent(capture);
        if(actual!=platform.runtime())throw new IllegalStateException("实际模型代已变化");
        work.scheduleAttempted=true;
        work.handoff=new Handoff(this,work,authorization,selection,actual);
        if(!platform.schedule(work.handoff))throw new IllegalStateException("本地任务未能取得唯一会话");
        if(!work.handoff.entered)throw new IllegalStateException("自动任务交接未消费");
        active=null;presentation=null;publish();
    }
    boolean cancel(String reason){
        platform.mainOnly();Work work=active;if(work==null)return false;
        work.cancelled=true;active=null;
        presentation=reason==null?"已取消任务开始。正在进行的模型设置会正常收尾，不会自动启动任务。":reason;
        publish();return true;
    }
    void clearPresentation(){platform.mainOnly();if(active==null)presentation=null;}
    void close(){platform.mainOnly();closed=true;cancel("自动任务未开始：应用会话已关闭。");}
    private void fail(Work work,String reason){
        if(active!=work)return;work.cancelled=true;active=null;presentation=reason;publish();
    }
    private void publish(){platform.publish();}

    private static final class LivePlatform implements Platform {
        final LocalProbeApplication app;final LocalModelEngine engine;final LocalTaskSession tasks;
        final LocalModelSettings settings;final LocalModelImport imports;final BackgroundPermissionSession permissions;
        LivePlatform(LocalProbeApplication app,LocalModelEngine engine,LocalTaskSession tasks,
                LocalModelSettings settings,LocalModelImport imports,BackgroundPermissionSession permissions){
            this.app=app;this.engine=engine;this.tasks=tasks;this.settings=settings;this.imports=imports;this.permissions=permissions;
        }
        public void mainOnly(){if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("自动开始必须在应用主线程协调");}
        public void requireIdle(Capture capture)throws Exception{
            mainOnly();
            if(!app.canChangeLocalModelSettings(false)||settings.isBusy()||imports.isBusy()||permissions.blocksOtherWork()
                    ||tasks.isRunning()||tasks.isBlocked()||tasks.isRecovering()||tasks.hasBackgroundLease())
                throw new IllegalStateException("任务、模型设置或后台清理尚未空闲");
            if(HeptaAccessibilityService.connected()!=capture.service)
                throw new IllegalStateException("捕获的无障碍服务已变化，任务未开始");
        }
        public void requireCurrent(Capture capture)throws Exception{
            mainOnly();
            if(HeptaAccessibilityService.connected()!=capture.service||!BackgroundUiPreferences.mode(app))
                throw new IllegalStateException("后台模式或无障碍服务已变化，任务未开始");
            BackgroundAutoTargetPreferences.requireSame(app,capture.resolution.snapshot);
            if(!capture.resolution.snapshot.automatic||!capture.resolution.same(capture.owner,capture.resolution.snapshot))
                throw new IllegalStateException("自动目标快照已变化，任务未开始");
            capture.originalAuthorization.requireOwner(capture.owner);capture.entry.requireCurrent(app);
            capture.resolution.requireDeviceDateCurrent(NativeOwnerDateClock.forOwner(capture.owner));
            QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(app);
            if(MobiMindPrivateFiles.exists(new File(root.path,QualificationScope.FILE_NAME)))
                throw new IllegalStateException("当前 qualification scope 已启用，自动任务未开始");
        }
        public LocalModelEngine.RuntimeGeneration runtime(){return engine.runtimeGeneration();}
        public boolean settingsBusy(){return settings.isBusy();}
        public boolean settingsBlocked(){return engine.settingsBlocked();}
        public LocalModelSettings.Operation settings(Capture capture,LocalModelSettings.Completion completion)throws Exception{
            return settings.startAutomatic(capture.entry.modelProfile,capture.entry.compute,
                    ModelProfile.named(capture.entry.modelProfile).visual(),completion);
        }
        public String settingsFailure(Capture capture){
            String memory=settings.memoryFailure(capture.entry.modelProfile,capture.entry.compute);
            return memory==null?settings.failure():memory;
        }
        public boolean schedule(Handoff handoff)throws Exception{
            if(!engine.modelFile().isFile())throw new IllegalStateException("所选本地模型尚未导入");
            LocalRuntimeConfig selected=handoff.runtime.configuration();
            if(selected.profile.visual()&&!new File(engine.modelDirectory(),VlmResultContract.named(selected.profile.id).projectorFilename).isFile())
                throw new IllegalStateException("本地视觉投影文件尚未导入");
            return tasks.scheduleAutomatic(handoff,500);
        }
        public boolean owns(LocalTaskSession taskSession,LocalModelEngine model){return taskSession==tasks&&model==engine;}
        public void publish(){tasks.automaticPreparationPresentationChanged();}
    }
}
