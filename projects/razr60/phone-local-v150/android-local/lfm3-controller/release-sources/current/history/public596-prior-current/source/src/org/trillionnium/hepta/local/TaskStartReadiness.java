package org.trillionnium.hepta.local;

/**
 * One captured Start-button decision and its visible explanation.
 * The shared background-mode prerequisite also guards the ordinary owner Start.
 * Task/process admission and recovery remain authoritative.
 */
final class TaskStartReadiness {
    static final String BACKGROUND_ONLY="请启用通用任务，或选择后台空间和应用。";
    static boolean backgroundExecutionAllowed(boolean generalMode,boolean backgroundMode){
        return generalMode||backgroundMode;
    }
    static final String EMPTY_AUTOMATIC_TARGETS=
            "请先选择后台应用与模型：点击「管理自动目标与首选模型」。";
    enum Target { NONE, ACCESSIBILITY, MODEL, BACKGROUND_MODE, BACKGROUND_APPS,
        AUTOMATIC_TARGETS, AUTOMATIC_INSTANCE, RECOVERY, PERMISSION, STOP,
        DIAGNOSTICS, MOBI048, QWEN4, MOBIMIND, UI_VENUS }
    static final class Diagnostic {
        final boolean blocked;
        final String name,message,nextStep;
        final Target target;
        Diagnostic(boolean blocked,String name,String message,String nextStep,Target target){
            this.blocked=blocked;this.name=name;this.message=message;this.nextStep=nextStep;this.target=target;
        }
    }
    static final class Inputs {
        // These are the existing Start UI gates, captured once by refresh().
        boolean accessibilityReady,configurationReady,busy,taskBlocked,backgroundMode,automaticMode;
        String backgroundError;
        Diagnostic[] diagnostics=new Diagnostic[0];
        Diagnostic manualModelSelection;
        // Details choose wording/navigation only; they never release a gate.
        boolean activeTask;
        String busyMessage,busyNextStep,configurationMessage,recoveryMessage;
        Target busyTarget=Target.DIAGNOSTICS,backgroundTarget=Target.BACKGROUND_APPS;
    }
    final boolean canStart,activeTask;
    final String reason,nextStep;
    final Target target;
    private TaskStartReadiness(boolean canStart,boolean activeTask,String reason,String nextStep,Target target){
        this.canStart=canStart;this.activeTask=activeTask;this.reason=reason;this.nextStep=nextStep;this.target=target;
    }
    static TaskStartReadiness from(Inputs value){
        if(value==null||value.diagnostics==null)throw new IllegalArgumentException("captured Start conditions required");
        for(Diagnostic diagnostic:value.diagnostics)
            if(diagnostic==null)throw new IllegalArgumentException("captured diagnostic state required");
        // A running task often also owns a background lease; show its live progress.
        if(value.busy&&value.activeTask)return busy(value);
        for(Diagnostic diagnostic:value.diagnostics)if(diagnostic.blocked)
            return denied(value,diagnostic.name+"诊断尚未解除阻塞。"
                    +detail(diagnostic.message,"原进程退出与清理状态尚未确认。"),
                    diagnostic.nextStep,diagnostic.target);
        if(value.taskBlocked)return denied(value,detail(value.recoveryMessage,"上次会话的退出或记录尚未确认。"),
                "查看首页的会话恢复说明，按现有按钮清理或核验后再开始。",Target.RECOVERY);
        if(value.busy)return busy(value);
        if(!value.accessibilityReady)return denied(value,"Hepta 无障碍服务尚未连接。",
                "点击「启用无障碍」检查 Hepta 服务，返回后会重新检查连接。",Target.ACCESSIBILITY);
        if(!value.configurationReady)return denied(value,detail(value.configurationMessage,"本地模型配置无法读取。"),
                "点击「选择本地模型」检查配置；需要时在高级诊断中恢复上次配置。",Target.MODEL);
        if(!backgroundExecutionAllowed(false,value.backgroundMode))
            return denied(value,"尚未启用后台任务。",BACKGROUND_ONLY,Target.BACKGROUND_MODE);
        if((value.backgroundMode&&value.backgroundError!=null)
                ||(value.automaticMode&&(!value.backgroundMode||value.backgroundError!=null)))
            return denied(value,detail(value.backgroundError,"自动目标需要启用后台空间操作。"),
                    value.automaticMode&&!value.backgroundMode?"勾选「在后台空间操作」，再检查本次目标。":
                    value.backgroundTarget==Target.AUTOMATIC_INSTANCE?"点击「选择本次应用实例」，明确本次目标。":
                    value.automaticMode?"补全任务，或点击「管理自动目标与首选模型」选择后台应用与模型。":
                    "点击「选择后台应用范围」或「选择隔离资料中的应用」，并确认本地模型。",
                    value.automaticMode&&!value.backgroundMode?Target.BACKGROUND_MODE:value.backgroundTarget);
        if(value.manualModelSelection!=null&&value.manualModelSelection.blocked)
            return denied(value,value.manualModelSelection.message,
                    value.manualModelSelection.nextStep,value.manualModelSelection.target);
        return new TaskStartReadiness(true,false,"当前开始条件已满足。",
                "点击「开始任务」。开始时仍会核验模型文件、执行权限和当前应用状态。",Target.NONE);
    }
    /** Presentation scope only. The existing controller still owns admission. */
    static boolean checksManualVisualSelection(LocalRuntimeConfig runtime){
        return runtime!=null&&!runtime.visualObservationOnly
                &&(runtime.profile==ModelProfile.LFM3_VL_2B||runtime.profile==ModelProfile.GEMMA4_E2B_VL
                ||runtime.profile==ModelProfile.SICO_GUI_4B||runtime.profile==ModelProfile.SICO_GUI_2B);
    }
    /** Reuse the original pure pre-bootstrap check; never schedule a task or create a display. */
    static Diagnostic manualVisualSelection(LocalRuntimeConfig runtime,String owner,BackgroundSession.Selection selected){
        if(!checksManualVisualSelection(runtime))return null;
        try{
            TaskAuthorization authorization=TaskAuthorization.parse(owner);
            if(selected!=null)authorization=authorization.forExecutionSelection(selected);
            LocalTaskController.requireLfm3VlToolsSelection(runtime,owner,authorization,selected,
                    selected==null||selected.taskTarget==null?null:selected.taskTarget.nativeGoal);
            return null;
        }catch(RuntimeException error){
            boolean personalNotes=selected!=null&&selected.profileTarget==null&&selected.taskTarget!=null
                    &&selected.taskTarget.explicitSelection&&!selected.taskTarget.webHelper()
                    &&selected.taskTarget.nativeGoal==null&&"com.motorola.stylus".equals(selected.initialPackage);
            String next=runtime.profile==ModelProfile.SICO_GUI_2B
                    ?"请在通用后台任务入口选择本次应用后开始。"
                    :personalNotes
                    ?"点击「选择本地模型」，改选「"+ModelProfile.QWEN35_4B.displayName+" · Hexagon NPU」，再检查本次任务。"
                    :"点击「选择本地模型」更换与本次任务匹配的模型，或调整任务与后台应用选择。";
            return new Diagnostic(true,"本地模型",runtime.profile.displayName+" 与本次任务不匹配。"
                    +detail(error.getMessage(),"当前模型不支持所选任务。"),next,runtime.profile==ModelProfile.SICO_GUI_2B?Target.NONE:Target.MODEL);
        }
    }
    private static TaskStartReadiness busy(Inputs value){
        return denied(value,detail(value.busyMessage,"本地模型队列正在使用或等待原进程退出。"),
                detail(value.busyNextStep,"查看当前任务与诊断说明，等待原请求退出确认。"),value.busyTarget);
    }
    private static TaskStartReadiness denied(Inputs value,String reason,String nextStep,Target target){
        return new TaskStartReadiness(false,value.busy&&value.activeTask,reason,
                detail(nextStep,"请先完成当前状态提示的步骤。"),target);
    }
    private static String detail(String value,String fallback){
        return value==null||value.trim().isEmpty()?fallback:value;
    }
    String title(){return canStart?"可以提交本次任务":activeTask?"本次任务进行中":"当前不能开始";}
    String message(){return reason+"\n下一步："+nextStep;}
    /** Historical task results are deliberately not an input to current readiness. */
    String footer(String liveTaskStatus,String currentStartFeedback){
        if(activeTask&&liveTaskStatus!=null&&!liveTaskStatus.isEmpty())return liveTaskStatus;
        if(!canStart)return "当前不能开始："+reason;
        return currentStartFeedback==null||currentStartFeedback.isEmpty()?"已就绪，可点击「开始任务」":currentStartFeedback;
    }
}
