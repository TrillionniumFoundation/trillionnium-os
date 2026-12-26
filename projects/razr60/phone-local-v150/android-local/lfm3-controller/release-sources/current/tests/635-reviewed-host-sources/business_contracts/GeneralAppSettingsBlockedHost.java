package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Tests the actual production presentation class; no Android or task stand-ins. */
public final class GeneralAppSettingsBlockedHost {
    private static final List<String> passed=new ArrayList<>();
    private static GeneralAppStartPresentation.Idle blocked(boolean recoverable){
        GeneralAppStartPresentation.Idle value=new GeneralAppStartPresentation.Idle();
        value.settingsBlocked=true;value.settingsRecoveryAvailable=recoverable;
        // LocalModelEngine.isBusy includes settingsBlocked even without a model process.
        value.modelBusy=true;
        return value;
    }
    private static void need(boolean value,String message){
        if(!value)throw new AssertionError(message);
    }
    private static void result(String name,GeneralAppStartPresentation.Idle value,
            GeneralAppStartPresentation.Target expected,String fragment){
        GeneralAppStartPresentation.Issue issue=GeneralAppStartPresentation.idle(value);
        need(issue.target==expected,name+": wrong next step "+issue.target);
        need(issue.message.contains(fragment),name+": wrong explanation "+issue.message);
        passed.add(name);
    }
    private static void precedence(String name,Consumer<GeneralAppStartPresentation.Idle> change,
            GeneralAppStartPresentation.Target expected,String fragment){
        GeneralAppStartPresentation.Idle value=blocked(true);change.accept(value);
        result(name,value,expected,fragment);
    }
    public static void main(String[] args){
        result("blocked_configuration_restores_instead_of_waiting_for_model",blocked(true),
                GeneralAppStartPresentation.Target.MODEL_RESTORE,"请点击“恢复上次配置”");
        result("blocked_configuration_reports_restore_unavailable",blocked(false),
                GeneralAppStartPresentation.Target.MODEL_RESTORE,"恢复条件暂未满足");
        GeneralAppStartPresentation.Idle independent=blocked(true);independent.modelBusy=false;
        result("configuration_cause_does_not_depend_on_aggregate_busy",independent,
                GeneralAppStartPresentation.Target.MODEL_RESTORE,"核验通过后再开始");
        precedence("active_configuration_transaction_keeps_wait_state",v->v.settingsBusy=true,
                GeneralAppStartPresentation.Target.MODEL_SETTINGS,"正在处理");
        precedence("prior_general_cleanup_keeps_original_recovery",v->{v.generalPending=true;v.generalRecoveryAvailable=true;},
                GeneralAppStartPresentation.Target.GENERAL_RECOVERY,"清理上一次通用任务");
        precedence("prior_general_recovery_wait_is_preserved",v->{v.generalPending=true;v.generalRecoveryWait="原退出证据尚未齐备";},
                GeneralAppStartPresentation.Target.GENERAL_RECOVERY,"原退出证据尚未齐备");
        precedence("active_task_keeps_stop_target",v->v.taskRunning=true,
                GeneralAppStartPresentation.Target.STOP,"已有任务正在运行");
        precedence("active_cancellation_keeps_stop_target",v->v.generalCancellation=true,
                GeneralAppStartPresentation.Target.STOP,"正在停止通用任务");
        precedence("retained_background_lease_keeps_recovery",v->v.backgroundLease=true,
                GeneralAppStartPresentation.Target.BACKGROUND_RECOVERY,"退出状态尚未确认");
        precedence("pending_readonly_cleanup_keeps_recovery",v->v.readonlyPending=true,
                GeneralAppStartPresentation.Target.READONLY_RECOVERY,"后台首页查看尚未完成退出核验");
        precedence("pending_agent_cleanup_keeps_recovery",v->v.agentPending=true,
                GeneralAppStartPresentation.Target.AGENT_RECOVERY,"上一次后台任务尚未完成退出核验");
        precedence("permission_work_keeps_its_existing_target",v->v.permissionBusy=true,
                GeneralAppStartPresentation.Target.PERMISSION,"后台权限核验");
        precedence("model_import_keeps_its_existing_target",v->v.importBusy=true,
                GeneralAppStartPresentation.Target.MODEL_IMPORT,"本地模型文件正在导入");
        precedence("diagnostic_cleanup_keeps_its_existing_target",v->v.diagnosticBusy=true,
                GeneralAppStartPresentation.Target.DIAGNOSTICS,"诊断仍在运行");
        GeneralAppStartPresentation.Idle model=new GeneralAppStartPresentation.Idle();model.modelBusy=true;
        result("real_model_busy_keeps_existing_explanation",model,
                GeneralAppStartPresentation.Target.MODEL_STATUS,"本地模型正在运行");
        model.settingsRecoveryAvailable=true;
        result("available_restore_button_alone_does_not_change_busy_cause",model,
                GeneralAppStartPresentation.Target.MODEL_STATUS,"本地模型正在运行");
        result("no_known_blocker_keeps_original_fallback",new GeneralAppStartPresentation.Idle(),
                GeneralAppStartPresentation.Target.NONE,"尚未满足空闲条件");
        need(!GeneralAppStartPresentation.enabled(false,"记录本次任务"),"presentation must not grant rejected admission");
        passed.add("rejected_original_admission_remains_rejected");
        need(!GeneralAppStartPresentation.enabled(true,"　 \n"),"empty instruction must remain disabled");
        passed.add("empty_instruction_remains_disabled");
        need(GeneralAppStartPresentation.enabled(true,"记录本次任务"),"valid unchanged admission should remain enabled");
        passed.add("valid_original_admission_remains_unchanged");
        System.out.print("{\"passed\":true,\"cases\":"+passed.size()+",\"names\":[");
        for(int i=0;i<passed.size();i++)System.out.print((i==0?"":",")+"\""+passed.get(i)+"\"");
        System.out.println("]}");
    }
}
