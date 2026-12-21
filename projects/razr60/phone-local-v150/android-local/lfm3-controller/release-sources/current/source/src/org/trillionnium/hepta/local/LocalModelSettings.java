package org.trillionnium.hepta.local;

import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;

/** Ordinary owner settings only: no inference, navigation, task recovery or external runtime. */
final class LocalModelSettings implements AutoCloseable {
    interface Listener {void onLocalModelSettingsChanged();}
    /** Internal operation completion is independent of Activity presentation. */
    interface Completion {void completed(Operation operation);}
    static final class Operation {
        private final LocalModelEngine.RuntimeGeneration previous;
        private final Completion completion;
        final String id,selectedSha256;
        private boolean completed,succeeded;
        private LocalModelEngine.RuntimeGeneration resulting;
        private Operation(LocalModelEngine.RuntimeGeneration previous,byte[] selected,Completion completion){
            this.previous=previous;this.completion=completion;
            id=java.util.UUID.randomUUID().toString().replace("-","");
            selectedSha256=HeptaAccessibilityService.sha(selected);
        }
        LocalModelEngine.RuntimeGeneration previous(){return previous;}
        boolean completed(){return completed;}
        boolean succeeded(){return completed&&succeeded;}
        LocalModelEngine.RuntimeGeneration resulting(){return resulting;}
    }
    private final LocalProbeApplication app;
    private final LocalModelEngine engine;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final UiActivityObservers.Subscriptions<Listener> listener=new UiActivityObservers.Subscriptions<Listener>();
    private volatile boolean active,closed,restoreAvailable;
    private volatile String lastFailure;
    private volatile LocalModelEngine.SettingsMemoryCheck lastFailureMemory;
    private volatile String state="可在「选择本地模型」中查看可选模型、运行模式和可用内存门槛。";
    LocalModelSettings(LocalProbeApplication app,LocalModelEngine engine){
        this.app=app;this.engine=engine;refreshRestore();
        if(engine.settingsBlocked())state="上次模型设置未完成。新推理已暂停；空闲后可恢复上次配置。";
    }
    void bind(Listener value){listener.bind(value);publish();}
    void unbind(Listener value){listener.unbind(value);}
    boolean isBusy(){return active;}
    boolean restoreAvailable(){return restoreAvailable;}
    String state(){return state;}
    String failure(){return lastFailure;}
    String memoryFailure(String profile,String compute){
        LocalModelEngine.SettingsMemoryCheck check=lastFailureMemory;
        if(lastFailure==null||check==null||!check.configuration.profile.id.equals(profile)
                ||!check.configuration.compute.equals(compute))return null;
        long minimum=check.configuration.profile.minimumAvailableBytes;
        if(check.memory.admits(minimum))return null;
        return TaskDisplayText.forMemoryFailure(check.memory.availableBytes,minimum,
                check.memory.measurementValid,check.memory.lowMemory);
    }
    private void refreshRestore(){
        try{restoreAvailable=RuntimeConfigTransaction.restoreAvailable(RuntimeConfigTransaction.contextFiles(app));}
        catch(Exception unknown){restoreAvailable=true;}
    }
    private void publish(){listener.publish(value -> value.onLocalModelSettingsChanged());}
    private void mainOnly(){
        if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("model settings require ordinary main-thread UI");
    }
    void start(String profile,String compute,boolean restore)throws Exception{
        startSelection(profile,compute,restore,false);
    }
    void startVisualTools(String profile,String compute)throws Exception{
        startSelection(profile,compute,false,true);
    }
    Operation startAutomatic(String profile,String compute,boolean visualTools,Completion completion)throws Exception{
        if(completion==null)throw new IllegalArgumentException("automatic Start completion missing");
        return startSelection(profile,compute,false,visualTools,completion);
    }
    private void startSelection(String profile,String compute,boolean restore,boolean visualTools)throws Exception{
        startSelection(profile,compute,restore,visualTools,null);
    }
    private Operation startSelection(String profile,String compute,boolean restore,boolean visualTools,Completion completion)throws Exception{
        mainOnly();
        if(closed||active)throw new IllegalStateException("已有模型设置正在处理");
        AutomaticStartSession automatic=app.automaticStartsIfReady();
        if(completion!=null?(automatic==null||!automatic.ownsCompletion(completion)):(automatic!=null&&automatic.pending()))
            throw new IllegalStateException("模型设置不属于当前自动开始，或另一开始尚未消费");
        final byte[] selected=restore?null:visualTools?RuntimeConfigTransaction.selectedVisualTools(profile,compute):(ModelProfile.GUI_OWL_4B.id.equals(profile)
                ?RuntimeConfigTransaction.selectedVisualTools(compute):(ModelProfile.LFM3_VL_2B.id.equals(profile)||ModelProfile.SICO_GUI_4B.id.equals(profile)||ModelProfile.SICO_GUI_2B.id.equals(profile))
                ?RuntimeConfigTransaction.selectedVisualObservation(profile,compute):RuntimeConfigTransaction.selected(profile,compute));
        final HeptaAccessibilityService service=HeptaAccessibilityService.connected();
        app.requireModelSettingsIdle(service);
        final LocalModelEngine.SettingsReservation lease=engine.reserveSettings(restore);
        final Operation operation=completion==null?null:new Operation(lease.previous,selected,completion);
        active=true;lastFailure=null;lastFailureMemory=null;state=restore?"正在核验空闲状态并恢复上次模型配置……":"正在核验空闲状态、可用内存与完整模型文件……";publish();
        try{worker.execute(()->perform(lease,service,selected,restore,operation));}
        catch(RuntimeException rejected){
            active=false;engine.finishSettings(lease,!engine.settingsBlocked());
            state="模型设置未开始："+HeptaAccessibilityService.message(rejected);lastFailure=state;publish();throw rejected;
        }
        return operation;
    }
    private <T>T onMain(Callable<T> work)throws Exception{
        FutureTask<T> task=new FutureTask<T>(work);
        if(!main.post(task))throw new IOException("main-thread settings callback was not accepted");
        // Losing the actual callback never releases the reservation or assumes it executed.
        boolean interrupted=false;
        try{
            for(;;)try{return task.get();}catch(InterruptedException wait){interrupted=true;}
        }finally{if(interrupted)Thread.currentThread().interrupt();}
    }
    private void requireOwner(LocalModelEngine.SettingsReservation lease,HeptaAccessibilityService service)throws Exception{
        lease.requireOwned();
        onMain(()->{if(closed)throw new IOException("settings owner closed");app.requireModelSettingsIdle(service);lease.requireOwned();return null;});
    }
    private void requireJournals()throws Exception{app.taskSession().requireModelSettingsJournalIdle();}
    private void quiet(List<RecoveryQuiescence.Sample> samples)throws Exception{
        requireJournals();
        if(samples.isEmpty())samples.addAll(RecoveryProcessInventory.awaitInitial(app));
        else{
            samples.add(RecoveryProcessInventory.capture(app));
            RecoveryQuiescence.confirm(samples,android.os.Process.myUid(),android.os.Process.myPid());
        }
        requireJournals();
    }
    private void perform(LocalModelEngine.SettingsReservation lease,HeptaAccessibilityService service,byte[] selected,boolean restore,Operation operation){
        RuntimeConfigTransaction transaction=null;boolean committed=false;
        LocalModelEngine.SettingsMemoryCheck checkedMemory=null;
        List<RecoveryQuiescence.Sample> samples=new ArrayList<RecoveryQuiescence.Sample>();
        String message,memoryEvidenceWarning=null;
        try{
            requireOwner(lease,service);quiet(samples);
            File configFiles=RuntimeConfigTransaction.contextFiles(app);
            transaction=restore?RuntimeConfigTransaction.restore(configFiles):
                    RuntimeConfigTransaction.prepare(configFiles,selected,true);
            LocalRuntimeConfig target=RuntimeConfigTransaction.decode(transaction.target());
            ModelFileVerifier verifier;
            try{verifier=engine.verifySettingsModel(lease,target);}
            finally{
                try{
                    LocalModelEngine.SettingsMemoryCheck check=engine.settingsMemoryCheck(lease);
                    checkedMemory=check;
                    if(check!=null)transaction.recordMemoryAdmission(check.configuration,check.memory,check.elapsedMs);
                }catch(Exception evidence){
                    // Diagnostics cannot replace the original validation exception or admission result.
                    memoryEvidenceWarning="内存检查记录未保存："+HeptaAccessibilityService.message(evidence);
                }
            }
            requireOwner(lease,service);quiet(samples);
            RuntimeConfigTransaction.Snapshot applied=transaction.recoveringPending?transaction.rollbackFiles():transaction.apply();
            LocalModelEngine.RuntimeGeneration next=LocalModelEngine.generation(applied,verifier);
            requireOwner(lease,service);quiet(samples);applied.unchanged();
            onMain(()->{app.requireModelSettingsIdle(service);engine.publishSettings(lease,next);return null;});
            if(transaction.recoveringPending)transaction.finishRollback();else transaction.commit();
            committed=true;
            message=(restore?"已恢复上次配置。":"已保存本地模型配置。")+"下一次请求使用 "+target.profile.displayName
                    +" / "+(target.profile.visual()?"语言 Hexagon NPU + 图像 Adreno GPU":
                            ("npu".equals(target.compute)?"Hexagon NPU":"Adreno GPU"))
                    +(target.visualObservationOnly?"（仅观察，不执行模型工具调用）":"")
                    +"。本次没有运行推理；速度和应用操作仍需实际验证。"
                    +(memoryEvidenceWarning==null?"":" "+memoryEvidenceWarning);
            final String success=message;
            onMain(()->{engine.finishSettings(lease,true);active=false;refreshRestore();state=success;completeOperation(operation,true,next);publish();return null;});
            return;
        }catch(Exception failure){
            message="模型设置未完成："+HeptaAccessibilityService.message(failure)
                    +(memoryEvidenceWarning==null?"":"；"+memoryEvidenceWarning);
            if(committed){
                // Re-establish the durable pending marker before any attempted exact rollback.
                try{final RuntimeConfigTransaction tx=transaction;tx.retainPending();}
                catch(Exception retention){message+="；设置记录仍需人工核验。";}
            }
            boolean restored=false;
            try{
                if(transaction!=null){
                    transaction.retainPending();requireOwner(lease,service);
                    List<RecoveryQuiescence.Sample> rollbackSamples=new ArrayList<RecoveryQuiescence.Sample>();quiet(rollbackSamples);
                    RuntimeConfigTransaction.Snapshot original=transaction.rollbackFiles();
                    LocalModelEngine.RuntimeGeneration prior=LocalModelEngine.generation(original,new ModelFileVerifier());
                    original.unchanged();
                    onMain(()->{app.requireModelSettingsIdle(service);engine.publishSettings(lease,prior);return null;});
                    transaction.finishRollback();restored=true;
                }else if(lease.previous.source!=null&&!RuntimeConfigTransaction.pending(RuntimeConfigTransaction.contextFiles(app))){
                    lease.previous.source.unchanged();restored=true;
                }
            }catch(Exception rollback){message+="；原配置恢复尚未确认："+HeptaAccessibilityService.message(rollback);}
            final boolean exact=restored;
            final LocalModelEngine.SettingsMemoryCheck failedMemory=checkedMemory;
            final String result=message+(exact?"。已保留或恢复原始配置，未启动任何推理。":"。新推理继续暂停；原始配置与待恢复记录保留。");
            try{onMain(()->{engine.finishSettings(lease,exact);active=false;refreshRestore();state=result;lastFailure=result;lastFailureMemory=failedMemory;completeOperation(operation,false,engine.runtimeGeneration());publish();return null;});}
            catch(Exception unknown){
                // The shared slot remains occupied when ownership or callback completion cannot be established.
                state=result+" 设置完成回调未确认。";
            }
        }
    }
    private void completeOperation(Operation operation,boolean succeeded,LocalModelEngine.RuntimeGeneration resulting){
        if(operation==null)return;
        if(operation.completed){
            AutomaticStartSession automatic=app.automaticStartsIfReady();
            if(automatic!=null)automatic.completionDeliveryFailed(operation,new IllegalStateException("settings completion repeated"));
            return;
        }
        operation.resulting=resulting;operation.succeeded=succeeded;operation.completed=true;
        try{operation.completion.completed(operation);}
        catch(RuntimeException failed){
            // A continuation failure cannot turn a committed configuration into
            // a rollback, or make a second task attempt. Its own Start retires.
            AutomaticStartSession automatic=app.automaticStartsIfReady();
            if(automatic!=null)automatic.completionDeliveryFailed(operation,failed);
        }
    }
    @Override public void close(){closed=true;worker.shutdown();}
}
