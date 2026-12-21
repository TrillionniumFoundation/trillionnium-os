package org.trillionnium.hepta.local;

/** Presentation only; this class never grants recovery or starts work. */
final class BackgroundRecoveryPresentation {
    final boolean visible;
    final String title,message;
    private BackgroundRecoveryPresentation(boolean visible,String title,String message){
        this.visible=visible;this.title=title;this.message=message;
    }
    static BackgroundRecoveryPresentation from(boolean running,boolean recovering,boolean lease,
            boolean blocked,boolean canAcknowledge,String unavailableReason){
        return from(running,recovering,lease,blocked,canAcknowledge,unavailableReason,null);
    }
    /** Current completed-attempt wording only; no lease, queue or button gate is changed. */
    static BackgroundRecoveryPresentation from(boolean running,boolean recovering,boolean lease,
            boolean blocked,boolean canAcknowledge,String unavailableReason,String currentStatus){
        if(recovering)return new BackgroundRecoveryPresentation(true,"正在核验上次会话",
                "请等待核验完成，再按提示继续。当前不会开始新任务。");
        if(running||(!lease&&!blocked&&!canAcknowledge))
            return new BackgroundRecoveryPresentation(false,"","");
        boolean failed=completedFailure(currentStatus);
        if(lease)return new BackgroundRecoveryPresentation(true,failed?"第 1 步未完成：后台清理待确认":"第 1 步：清理上一次后台空间",
                withCompletedFailure(failed?"当前仍暂停新任务。处理上述原因后，再手动点击「清理上一次后台空间」。核验通过后才能确认中断；原任务不会自动重做。":
                        "核验完成后，再确认中断并建立新会话。原任务不会自动重做。",currentStatus));
        return new BackgroundRecoveryPresentation(true,failed?"第 2 步未完成：中断确认待核验":"第 2 步：确认中断并开始新会话",
                withCompletedFailure(canAcknowledge?"原任务记录会保留。确认后只建立空闲会话，不会自动开始任务。":
                        unavailableReason==null?"上次会话的恢复条件尚未满足，请查看当前状态。":unavailableReason,currentStatus));
    }
    private static boolean completedFailure(String currentStatus){
        if(currentStatus==null)return false;
        for(String prefix:new String[]{"后台空间清理未确认：","后台空间或网页工具仍未确认释放，",
                "后台释放凭据未匹配原会话：","业务后台恢复无法开始：","启动失败后台恢复未完成：",
                "后台恢复预约未归还，仍暂停新任务：","业务后台恢复未完成：",
                "后台恢复预约未确认归还，仍暂停新任务：","无法开始中断确认：",
                "尚未解除中断：","本次会话确认未完成，"})
            if(currentStatus.startsWith(prefix))return true;
        return false;
    }
    private static String withCompletedFailure(String message,String currentStatus){
        if(completedFailure(currentStatus)){
            String explanation=currentStatus.endsWith("RECOVERY_PROC_CENSUS_UNSTABLE")
                    ?"\n核验未能取得稳定的进程清单，本次没有确认后台资源已退出。":"";
            return currentStatus+explanation+"\n"+message;
        }
        return message;
    }
}
