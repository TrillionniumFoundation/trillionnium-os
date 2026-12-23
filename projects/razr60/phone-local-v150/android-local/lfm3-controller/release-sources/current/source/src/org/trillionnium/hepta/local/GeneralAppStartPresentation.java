package org.trillionnium.hepta.local;

/** Main-thread presentation facts only. No task, recovery, permission or model authority. */
final class GeneralAppStartPresentation {
    static final String EMPTY_TASK="请输入本次任务内容。";
    static final String TASK_HINT="你想让手机完成什么？\n例如：记一下，明天下午3点看牙，带上检查资料。";

    static final String AUTOMATIC_TASK_HINT="请在指令开头写明工作资料中的 App 名称。\n例如：在 NotallyX 新建一条笔记，标题为看牙，正文为“明天下午3点看牙，带上检查资料。”。";
    static final String SELECTED_TASK_HINT="输入要在所选应用中完成的任务，并写清具体内容和核对要求。";

    static String taskHint(boolean general,boolean automatic){
        return !general?TASK_HINT:automatic?AUTOMATIC_TASK_HINT:SELECTED_TASK_HINT;
    }

    private GeneralAppStartPresentation(){}

    static String initialOwner(String pendingOwner){return pendingOwner==null?"":pendingOwner;}

    static boolean hasTask(String owner){
        if(owner==null)return false;
        for(int i=0;i<owner.length();){
            int value=owner.codePointAt(i);i+=Character.charCount(value);
            if(!Character.isWhitespace(value)&&!Character.isSpaceChar(value))return true;
        }
        return false;
    }

    /** A presentation can only make the original admission more restrictive. */
    static boolean enabled(boolean originalAdmission,String owner){return originalAdmission&&hasTask(owner);}

    enum Target { NONE, GENERAL_RECOVERY, READONLY_RECOVERY, AGENT_RECOVERY,
        BACKGROUND_RECOVERY, STOP, PERMISSION, MODEL_SETTINGS, MODEL_IMPORT, MODEL_STATUS, DIAGNOSTICS }

    static final class Idle {
        boolean generalCancellation,generalCatalogueCleanup,generalPending,generalRecoveryAvailable;
        String generalRecoveryWait;
        boolean taskRunning,automaticPreparing,taskRecovering,taskBlocked,backgroundLease;
        boolean readonlyRunning,readonlyPending,readonlyRecoveryAvailable;
        boolean agentRunning,agentPending,agentRecoveryAvailable;
        boolean catalogueLoading,permissionBusy,settingsBusy,importBusy,diagnosticBusy,modelBusy;
    }

    static final class Issue {
        final String message;
        final Target target;
        Issue(String message,Target target){this.message=message;this.target=target;}
    }

    /** The caller samples existing Main state after the original admission check. */
    static Issue idle(Idle value){
        if(value==null)throw new IllegalArgumentException("MAIN_IDLE_PRESENTATION_REQUIRED");
        if(value.generalCatalogueCleanup)
            return new Issue("应用列表读取尚在收尾，请等待后台空间退出核验完成。",Target.NONE);
        if(value.generalCancellation)
            return new Issue("正在停止通用任务并核验退出，请等待清理结果。",Target.STOP);
        if(value.generalPending){
            if(value.generalRecoveryWait!=null)
                return new Issue(value.generalRecoveryWait,Target.GENERAL_RECOVERY);
            return new Issue(value.generalRecoveryAvailable
                    ?"上一次通用任务的后台空间尚未确认退出。请点击“清理上一次通用任务”，核验通过后再开始。"
                    :"上一次通用任务的后台空间尚未确认退出，清理条件暂未满足。请查看上方清理按钮和任务状态。",
                    Target.GENERAL_RECOVERY);
        }
        if(value.taskRunning||value.automaticPreparing)
            return new Issue(value.automaticPreparing?"正在准备本次任务，请等待准备完成，或点击“停止”。"
                    :"已有任务正在运行，请等待结束，或点击“停止”。",Target.STOP);
        if(value.taskRecovering)
            return new Issue("正在核验上一次后台空间的退出状态，请等待清理结果。",Target.BACKGROUND_RECOVERY);
        if(value.taskBlocked||value.backgroundLease)
            return new Issue("上一次任务的退出状态尚未确认，请查看后台空间清理提示。",Target.BACKGROUND_RECOVERY);
        if(value.readonlyRunning||value.agentRunning)
            return new Issue(value.readonlyRunning?"后台首页查看仍在运行，请等待结束，或点击“停止”。"
                    :"所选应用的后台任务仍在运行，请等待结束，或点击“停止”。",Target.STOP);
        if(value.readonlyPending)
            return new Issue(value.readonlyRecoveryAvailable
                    ?"上一次后台首页查看尚未完成退出核验。请使用“清理所选应用后台空间”。"
                    :"上一次后台首页查看尚未完成退出核验。请查看所选应用的清理状态，等待清理条件满足。",
                    Target.READONLY_RECOVERY);
        if(value.agentPending)
            return new Issue(value.agentRecoveryAvailable
                    ?"所选应用的上一次后台任务尚未完成退出核验，请使用该任务的清理按钮。"
                    :"所选应用的上一次后台任务尚未完成退出核验，请查看该任务的清理状态。",
                    Target.AGENT_RECOVERY);
        if(value.catalogueLoading)
            return new Issue("正在读取可选择的应用与模型，请等待本次读取结束。",Target.NONE);
        if(value.permissionBusy)
            return new Issue("后台权限核验仍在运行或等待退出确认，请查看后台权限状态。",Target.PERMISSION);
        if(value.settingsBusy)
            return new Issue("本地模型配置正在处理，请等待配置完成。",Target.MODEL_SETTINGS);
        if(value.importBusy)
            return new Issue("本地模型文件正在导入，请等待导入完成，或使用“取消导入”。",Target.MODEL_IMPORT);
        if(value.diagnosticBusy)
            return new Issue("本地模型诊断仍在运行或等待退出确认，请查看高级诊断记录。",Target.DIAGNOSTICS);
        if(value.modelBusy)
            return new Issue("本地模型正在运行或等待退出核验，请等待当前请求结束。",Target.MODEL_STATUS);
        return new Issue("当前任务、模型或后台空间尚未满足空闲条件，请查看任务与清理状态。",Target.NONE);
    }
}
