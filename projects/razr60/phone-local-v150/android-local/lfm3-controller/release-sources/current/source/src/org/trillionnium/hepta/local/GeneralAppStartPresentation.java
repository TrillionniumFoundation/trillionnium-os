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
        BACKGROUND_RECOVERY, STOP, PERMISSION, MODEL_SETTINGS, MODEL_RESTORE, MODEL_IMPORT, MODEL_STATUS, DIAGNOSTICS }

    static final class Idle {
        boolean generalCancellation,generalCatalogueCleanup,generalPending,generalRecoveryAvailable;
        String generalRecoveryWait;
        boolean taskRunning,automaticPreparing,taskRecovering,taskBlocked,backgroundLease;
        boolean readonlyRunning,readonlyPending,readonlyRecoveryAvailable;
        boolean agentRunning,agentPending,agentRecoveryAvailable;
        boolean catalogueLoading,permissionBusy,settingsBusy,importBusy,diagnosticBusy,modelBusy;
        boolean settingsBlocked,settingsRecoveryAvailable;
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
        if(value.settingsBlocked)
            return new Issue(value.settingsRecoveryAvailable
                    ?"上次本地模型配置未完成。请点击“恢复上次配置”，核验通过后再开始。"
                    :"上次本地模型配置未完成，恢复条件暂未满足。请查看模型设置与任务退出状态，待“恢复上次配置”可用后再恢复。",
                    Target.MODEL_RESTORE);
        if(value.modelBusy)
            return new Issue("本地模型正在运行或等待退出核验，请等待当前请求结束。",Target.MODEL_STATUS);
        return new Issue("当前任务、模型或后台空间尚未满足空闲条件，请查看任务与清理状态。",Target.NONE);
    }

    /** Immutable display-only facts from one original Session operation. */
    static final class TaskState {
        final boolean running,stopping,recovering,backgroundCreated,recordedHistory;
        final String taskId,owner,label,packageName,message,warmRecovery;
        TaskState(boolean running,boolean stopping,boolean recovering,String taskId,String owner,
                String label,String packageName,boolean backgroundCreated,String message){
            this(running,stopping,recovering,taskId,owner,label,packageName,backgroundCreated,message,false);
        }
        private TaskState(boolean running,boolean stopping,boolean recovering,String taskId,String owner,
                String label,String packageName,boolean backgroundCreated,String message,boolean recordedHistory){
            this(running,stopping,recovering,taskId,owner,label,packageName,backgroundCreated,message,recordedHistory,null);
        }
        private TaskState(boolean running,boolean stopping,boolean recovering,String taskId,String owner,
                String label,String packageName,boolean backgroundCreated,String message,boolean recordedHistory,String warmRecovery){
            this.running=running;this.stopping=stopping;this.recovering=recovering;
            this.taskId=taskId;this.owner=owner;this.label=label;this.packageName=packageName;
            this.backgroundCreated=backgroundCreated;this.message=message==null?"":message;this.recordedHistory=recordedHistory;
            this.warmRecovery=warmRecovery;
        }
        /** Only the completed task's existing model observation may supplement its display. */
        TaskState withWarmRecovery(String recoveredTask,String presentation){
            if(running||stopping||recovering||recordedHistory||!hasTask()||!taskId.equals(recoveredTask)
                    ||presentation==null||presentation.isEmpty())return this;
            return new TaskState(running,stopping,recovering,taskId,owner,label,packageName,
                    backgroundCreated,message,recordedHistory,presentation);
        }
        static TaskState history(String original){return new TaskState(false,false,false,null,null,null,null,false,original,true);}
        boolean hasTask(){return taskId!=null&&taskId.matches("[0-9a-f]{32}")&&owner!=null&&!owner.isEmpty();}
    }
    static final class TaskView {
        final String title,summary,context,details,footer;
        final boolean hasTask;
        TaskView(String title,String summary,String context,String details,String footer,boolean hasTask){
            this.title=title;this.summary=summary;this.context=context;this.details=details;this.footer=footer;this.hasTask=hasTask;
        }
    }
    /** Text only: these facts never authorize Start, input, permission or cleanup. */
    static TaskView taskView(TaskState state,String enteredOwner,String feedback,boolean startRefused,boolean exitPending){
        if(state==null)state=new TaskState(false,false,false,null,null,null,null,false,"");
        boolean hasTask=state.hasTask(),sameInput=hasTask&&state.owner.equals(enteredOwner);
        String label=state.label==null||state.label.isEmpty()?"应用尚未确定":state.label;
        String raw=state.message;
        String details=hasTask?"任务："+state.taskId+"\n目标："+label
                +(state.packageName==null?"":"\n应用："+state.packageName)
                +"\n原指令："+state.owner+"\n\n原始状态（完整保留）：\n"+raw:raw;
        if(startRefused&&!state.running){
            String explanation=feedback==null?"本次开始未获接纳，请查看原始详情。":feedback;
            String prior=hasTask?"\n\n上一次任务记录（不是本次未派发输入）：\n"+details:"";
            return new TaskView("当前输入尚未开始",explanation,
                    "本次指令尚未开始。请处理上方提示后重试。",
                    explanation+prior,"当前输入未开始，请查看任务结果卡片。",hasTask);
        }
        if(state.recovering){
            return new TaskView("正在核验上一任务退出",body(raw),
                    "退出核验不会重新执行原业务。输入框中的新指令尚未开始。",
                    details,"正在核验退出；新指令尚未开始。",false);
        }
        if(state.running){
            String title=state.stopping?"正在停止原任务":"正在运行原任务";
            String context=hasTask?"原指令："+state.owner+"\n":"";
            context+=sameInput?"输入框与原指令相同；不会额外启动第二个任务。":"输入框内容不改变这个已开始的任务；新内容尚未执行。";
            context+="\n"+backgroundText(state,hasTask,false);
            return new TaskView(title+" · "+label,body(raw),context,details,
                    title+" · "+label+"。详情见任务结果卡片。",hasTask);
        }
        if(exitPending){
            String current=state.warmRecovery;
            String pendingDetails=current==null?details:details+"\n\n当前模型独立核验（不改写原业务结果）：\n"+current;
            return new TaskView("上一任务退出状态待核验",current==null?body(raw):current,
                    "请按现有停止或清理提示完成退出核验；不会自动重新开始。\n"+backgroundText(state,hasTask,true),
                    pendingDetails,"上一任务退出状态待核验，请查看任务与清理提示。",hasTask);
        }
        if(!hasTask&&state.recordedHistory){
            String original=body(raw),friendly=failureExplanation(original);
            return new TaskView("上一次任务记录（当前输入尚未开始）",
                    friendly==null?firstLine(original):friendly,
                    "上次任务记录；当前输入尚未执行。",
                    details,"上一次任务结果见卡片；当前输入尚未开始。",false);
        }
        if(!hasTask){
            return new TaskView("尚未开始新的任务","输入框中的指令只有点击“开始任务”后才会执行。",
                    "选择应用并填写指令后，点击“开始任务”。",
                    feedback==null?"":feedback,"当前输入尚未开始。",false);
        }
        String association=sameInput?"这是该指令最近一次执行的结果；没有自动重新开始。"
                :"这是上一次已开始任务的结果；输入框中的当前指令尚未开始。";
        String original=body(raw),friendly=failureExplanation(original);
        String summary=friendly==null?firstLine(original):friendly;
        if(summary.isEmpty())summary="任务已结束，完成情况尚待核对；请查看原始详情。";
        return new TaskView((sameInput?"该指令上一次任务已结束":"上一次任务已结束")+" · "+label,
                summary,association+"\n"+backgroundText(state,true,true),details,
                "上一次 "+label+" 任务已结束。当前输入不会自动执行；结果见上方卡片。",true);
    }
    private static String backgroundText(TaskState state,boolean hasTask,boolean historical){
        if(hasTask&&state.backgroundCreated)return historical?"任务使用了独立后台空间。":"后台运行空间已就绪。";
        return "后台运行空间尚未确认就绪。";
    }
    private static String firstLine(String text){
        int at=text.indexOf('\n');return at<0?text:text.substring(0,at);
    }
    /** Strip only the original immutable task envelope; keep the raw envelope in details. */
    private static String body(String raw){
        if(raw==null)return "";
        if(!(raw.startsWith("任务 · ")||raw.startsWith("原任务清理 · ")||raw.startsWith("原任务独立退出核验 · ")))return raw;
        int task=raw.indexOf("\n任务 ");if(task<0)return raw;
        int end=raw.indexOf('\n',task+1);
        if(end<0||end+1>=raw.length()||!raw.substring(task+4,end).matches("[0-9a-f]{32}"))return raw;
        return raw.substring(end+1);
    }
    /** Only the exact original terminal error slot is translated, never quoted model text. */
    static String failureExplanation(String terminalBody){
        if(terminalBody==null)return null;
        String[] lines=terminalBody.split("\n",-1);
        if(lines.length<2||!(lines[0].equals("本次任务已结束，后台空间和模型已退出。")
                ||lines[0].equals("本次任务退出尚未确认，原始记录保留，请先点击停止核验模型，再使用通用任务清理。")
                ||lines[0].equals("本次任务在创建应用空间前结束，原模型退出尚未确认。原记录保留；请点击停止核验原模型清理。")))return null;
        String reason=lines[1];
        if("携程后台工作资料需要登录：请先在该工作资料内完成登录，再重新发起查询。当前任务已停止，尚未读回航班和票价。".equals(reason))
            return "携程机票查询未完成：当前流程在登录页停止，尚未读回航班和票价。请先处理工作资料内的登录条件，再重新发起查询。";
        if("GENERAL_APP_CHILD_UNAVAILABLE".equals(reason))
            return "未能完整读取当前应用界面，任务尚未完成。请先核对已执行步骤与原始详情，再决定是否重新开始。";
        // This exact third line is emitted only by the bounded Product failure diagnostic.
        // Keep the original machine error and cleanup facts in the complete details.
        if(lines.length==3&&"本次任务已结束，后台空间和模型已退出。".equals(lines[0])
                &&"PRODUCT_SEARCH_WORKFLOW_STOPPED_PRODUCT_SEARCH_WORKFLOW_RESULTS_PENDING_PAGE_UNKNOWN".equals(reason)
                &&"小米商城显示“数据错误，请检查网络是否正常”。本次查询未取得可核验的商品结果；具体网络或服务原因尚未确认，原始错误与清理状态保留。".equals(lines[2]))return lines[2];
        if("GENERAL_CALENDAR_READING_TARGET_PRICE_CONFIDENCE".equals(reason))
            return "目标日期旁的票价未能可靠识别，本次机票查询未得到已核验结果。请查看原始详情，或在携程手动核对；确认退出完成后，再决定是否重新查询。";
        if("GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS".equals(reason))
            return "无法唯一确认目标应用的当前窗口，任务已停止。请查看原始详情和应用状态；确认退出完成后再决定是否重新开始。";
        if("PRODUCT_SEARCH_WORKFLOW_STOPPED_PRODUCT_SEARCH_WORKFLOW_APP_REPORTED_DATA_ERROR".equals(reason))
            return "应用报告数据错误，并提示检查网络。本次商品查询已停止，最终商品结果尚未确认。建议检查网络及应用状态；确认退出完成后再决定是否重新查询，系统不会自动重试。";
        if("PRODUCT_SEARCH_WORKFLOW_STOPPED_StaleFrame".equals(reason))
            return "商品页面在核验期间发生变化，查询流程已停止，最终商品结果尚未确认。请先核对已有操作和原始详情；确认退出完成后再决定是否重新查询。";
        if("PRODUCT_SEARCH_WORKFLOW_STOPPED_IllegalStateException".equals(reason))
            return "商品查询未通过原流程的一致性核验，最终商品结果尚未确认。请查看原始详情和已有操作；确认退出完成后再决定是否重新查询。";
        if("操作确认已到期，本次任务停止。".equals(reason))
            return "等待本人确认的动作已到期，任务已经停止，没有代替你批准该动作。请核对已有结果与原始详情，再决定下一步。";
        if(reason.matches("[A-Z][A-Za-z0-9_]+"))
            return "任务已停止，具体原因尚未归类。请展开原始详情核对停止原因和已有操作；系统不会自动重试。";
        return null;
    }

}
