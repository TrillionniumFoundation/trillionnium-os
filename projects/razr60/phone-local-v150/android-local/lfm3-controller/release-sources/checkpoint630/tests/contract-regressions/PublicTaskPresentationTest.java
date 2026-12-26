package org.trillionnium.hepta.local;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
public final class PublicTaskPresentationTest {
    static int cases,checks;
    static final List<String> names=new ArrayList<String>();
    static final String T="11111111111111111111111111111111",X="22222222222222222222222222222222";
    static final String OWNER="在携程查询2029年1月20日北京到上海的单程机票，1名成人，查看真实航班和票价。不提交订单，不支付。";
    static final String PRODUCT="在小米商城搜索小米15，查看真实商品和价格，不下单，不支付。";
    static final String ENDED="本次任务已结束，后台空间和模型已退出。";
    static final String PRICE="GENERAL_CALENDAR_READING_TARGET_PRICE_CONFIDENCE";
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static void run(String name,Runnable work){work.run();cases++;names.add(name);}
    static GeneralAppStartPresentation.TaskState state(boolean running,boolean stopping,boolean recovery,String task,
            String owner,String label,boolean broker,String body){
        return new GeneralAppStartPresentation.TaskState(running,stopping,recovery,task,owner,label,
                "携程".equals(label)?"ctrip.android.view":"com.xiaomi.shop",broker,
                task==null?body:"任务 · "+label+"（工作资料）\n"+("携程".equals(label)?"ctrip.android.view":"com.xiaomi.shop")+"\n任务 "+task+"\n"+body);
    }
    static GeneralAppStartPresentation.TaskView view(GeneralAppStartPresentation.TaskState s,String input,boolean pending){
        return GeneralAppStartPresentation.taskView(s,input,null,false,pending);
    }
    public static void main(String[] args)throws Exception{
        File expected=new File(args[0]).getCanonicalFile();
        String[] types={"GeneralAppStartPresentation","MainActivity","GeneralAppNoteResultUi","GeneralAppSession"};
        for(String type:types){
            Class<?> c=Class.forName("org.trillionnium.hepta.local."+type,false,PublicTaskPresentationTest.class.getClassLoader());
            check(expected.equals(new File(c.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalFile()),"real candidate CodeSource "+type);
        }
        run("authored_ctrip_error_same_owner",()->{
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,OWNER,"携程",true,ENDED+"\n"+PRICE),OWNER,false);
            check(v.title.contains("该指令上一次"),"same owner still previous execution");
            check(v.summary.contains("票价未能可靠识别"),"specific human explanation");
            check(v.details.contains(PRICE)&&v.details.contains(T)&&v.details.contains(OWNER),"full exact detail");
            check(v.context.contains("任务使用了独立后台空间。"),"broker fact separate");
        });
        run("new_xiaomi_input_old_ctrip_failure",()->{
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,OWNER,"携程",true,ENDED+"\n"+PRICE),PRODUCT,false);
            check(v.title.equals("上一次任务已结束 · 携程"),"never relabel old target");
            check(v.context.contains("当前指令尚未开始"),"new input remains unstarted");
            check(!v.footer.contains("小米"),"footer retains actual old app");
        });
        run("active_xiaomi_does_not_borrow_old_error",()->{
            GeneralAppStartPresentation.TaskView v=view(state(true,false,false,X,PRODUCT,"小米商城",true,"正在读取当前商品页面。"),PRODUCT,true);
            check(v.title.equals("正在运行原任务 · 小米商城"),"active title");
            check(!v.summary.contains(PRICE)&&!v.title.contains("携程"),"no old failure");
            check(v.context.contains("不会额外启动第二个任务"),"same input is not second start");
        });
        run("edited_input_cannot_relabel_running_task",()->{
            GeneralAppStartPresentation.TaskView v=view(state(true,false,false,T,OWNER,"携程",true,"正在读取日期。"),PRODUCT,true);
            check(v.title.contains("携程"),"actual target retained");
            check(v.context.contains("新内容尚未执行")&&v.context.contains(OWNER),"old original owner retained");
        });
        run("active_journal_is_not_terminal_cleanup",()->{
            GeneralAppStartPresentation.TaskView v=view(state(true,false,false,T,OWNER,"携程",true,"正在读取。"),OWNER,true);
            check(v.title.startsWith("正在运行")&&!v.title.contains("退出状态待核验"),"pending active journal no false terminal");
        });
        run("stopping_original_task",()->{
            GeneralAppStartPresentation.TaskView v=view(state(true,true,false,T,OWNER,"携程",true,"正在停止并核验退出。"),OWNER,true);
            check(v.title.startsWith("正在停止原任务"),"stopping distinguished");
        });
        run("precreate_unverified",()->{
            GeneralAppStartPresentation.TaskView v=view(state(true,false,false,T,OWNER,"携程",false,"正在准备。"),OWNER,true);
            check(v.context.contains("后台运行空间尚未确认就绪。"),"no claimed broker start");
            check(!v.context.contains("后台运行空间已就绪。")&&!v.context.contains("任务使用了独立后台空间。"),"no fallback proof");
        });
        run("broker_created_is_not_success_or_permanent_permission",()->{
            GeneralAppStartPresentation.TaskView v=view(state(true,false,false,T,OWNER,"携程",true,"正在准备。"),OWNER,true);
            check(v.context.contains("后台运行空间已就绪。"),"exact positive display fact");
            check(!v.summary.contains("业务成功")&&!v.context.contains("root"),"no authority");
        });
        run("terminal_without_broker_fact",()->{
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,OWNER,"携程",false,ENDED+"\n"+PRICE),OWNER,false);
            check(v.context.contains("后台运行空间尚未确认就绪。")&&!v.context.contains("任务使用了独立后台空间。"),"cleanup not broker proof");
        });
        run("pending_cleanup_not_complete",()->{
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,OWNER,"携程",true,ENDED+"\n"+PRICE),PRODUCT,true);
            check(v.title.equals("上一任务退出状态待核验"),"pending exit exact");
            check(v.context.contains("不会自动重新开始"),"no retry");
        });
        run("recovery_does_not_borrow_completed_run",()->{
            GeneralAppStartPresentation.TaskView v=view(state(true,false,true,null,null,null,false,"正在核验原任务退出。"),PRODUCT,true);
            check(v.title.equals("正在核验上一任务退出"),"recovery category");
            check(!v.context.contains("后台运行空间已就绪。")&&!v.context.contains("任务使用了独立后台空间。")&&!v.hasTask,"no prior broker reuse");
        });
        run("current_refusal_separate_from_previous_result",()->{
            GeneralAppStartPresentation.TaskView v=GeneralAppStartPresentation.taskView(state(false,false,false,T,OWNER,"携程",true,ENDED+"\n"+PRICE),PRODUCT,"本次开始未获接纳。",true,false);
            check(v.title.equals("当前输入尚未开始"),"refused new input");
            check(v.details.contains("上一次任务记录（不是本次未派发输入）"),"separate old detail");
            check(!v.context.contains("后台运行空间已就绪。")&&!v.context.contains("任务使用了独立后台空间。"),"old broker not current");
        });
        run("null_snapshot_no_fabricated_task",()->{
            GeneralAppStartPresentation.TaskView v=view(null,PRODUCT,false);
            check(!v.hasTask&&v.title.equals("尚未开始新的任务"),"unknown no result");
            check(v.details.isEmpty(),"no fake detail");
        });
        run("malformed_task_id_not_display_proof",()->{
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,"invalid",OWNER,"携程",true,ENDED),OWNER,false);
            check(!v.hasTask&&!v.context.contains("后台运行空间已就绪。")&&!v.context.contains("任务使用了独立后台空间。"),"invalid identity no claim");
        });
        run("missing_owner_not_display_proof",()->{
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,null,"携程",true,ENDED),OWNER,false);
            check(!v.hasTask&&!v.context.contains("后台运行空间已就绪。")&&!v.context.contains("任务使用了独立后台空间。"),"missing owner no claim");
        });
        run("exact_owner_unicode_and_spacing",()->{
            GeneralAppStartPresentation.TaskView a=view(state(false,false,false,T,OWNER+" 😀","携程",true,ENDED),OWNER+" 😀",false);
            GeneralAppStartPresentation.TaskView b=view(state(false,false,false,T,OWNER+" 😀","携程",true,ENDED),OWNER+" 😀 ",false);
            check(a.title.startsWith("该指令上一次")&&b.title.startsWith("上一次任务"),"no trim or Unicode rewrite");
        });
        run("model_report_not_independent_goal",()->{
            String body="本机模型报告任务完成，后台空间和模型已退出。请核对所选应用中的实际结果。";
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,OWNER,"携程",true,body),OWNER,false);
            check(v.summary.equals(body),"original caveat retained");
            check(!v.summary.contains("已核验成功"),"no model to goal conversion");
        });
        run("verified_note_summary_retained",()->{
            String body="本机模型提出 write_note 工具调用；后台已保存、重新打开并逐字核验标题和正文，后台空间和模型已退出。";
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,OWNER,"携程",true,body),OWNER,false);
            check(v.summary.equals(body),"no alteration to verified source message");
            check(v.context.contains("没有自动重新开始"),"not a new save");
        });
        run("model_quoted_price_code_not_error_slot",()->{
            check(GeneralAppStartPresentation.failureExplanation(ENDED+"\n模型报告："+PRICE)==null,"quoted model text not error");
            check(GeneralAppStartPresentation.failureExplanation("模型报告："+ENDED+"\n"+PRICE)==null,"model text not terminal prefix");
        });
        run("embedded_code_or_free_text_not_translated",()->{
            check(GeneralAppStartPresentation.failureExplanation(PRICE)==null,"no guessed terminal");
            check(GeneralAppStartPresentation.failureExplanation(ENDED+"\nprefix "+PRICE)==null,"no substring oracle");
        });
        run("stale_frame_actionable_without_no_effect_claim",()->{
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,X,PRODUCT,"小米商城",true,ENDED+"\nPRODUCT_SEARCH_WORKFLOW_STOPPED_StaleFrame\n原始补充说明"),PRODUCT,false);
            check(v.summary.contains("页面在核验期间发生变化"),"specific stale explanation");
            check(v.summary.contains("已有操作")&&!v.summary.contains("未发出任何"),"unknown effects preserved");
            check(v.details.endsWith("原始补充说明"),"full detail not dropped");
        });
        run("illegal_state_actionable_without_guessed_mismatch",()->{
            String v=GeneralAppStartPresentation.failureExplanation(ENDED+"\nPRODUCT_SEARCH_WORKFLOW_STOPPED_IllegalStateException");
            check(v.contains("一致性核验")&&!v.contains("Binder"),"no fabricated external mismatch");
        });
        run("focused_window_is_not_permission_diagnosis",()->{
            String v=GeneralAppStartPresentation.failureExplanation(ENDED+"\nGENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");
            check(v.contains("无法唯一确认")&&!v.contains("root"),"specific window problem");
        });
        run("confirmation_expiry_never_approved",()->{
            String v=GeneralAppStartPresentation.failureExplanation(ENDED+"\n操作确认已到期，本次任务停止。");
            check(v.contains("没有代替你批准")&&v.contains("已有结果"),"no bypass or all-effect denial");
        });
        run("unknown_code_keeps_original_detail",()->{
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,OWNER,"携程",true,ENDED+"\nUNRECOGNIZED_NEW_REASON"),OWNER,false);
            check(v.summary.contains("尚未归类")&&v.details.contains("UNRECOGNIZED_NEW_REASON"),"unknown safely disclosed");
        });
        run("full_raw_multiline_preserved",()->{
            String body=ENDED+"\n"+PRICE+"\n细节😀\n原样\"引号\"与\\反斜线";
            GeneralAppStartPresentation.TaskView v=view(state(false,false,false,T,OWNER,"携程",true,body),PRODUCT,false);
            check(v.details.endsWith(body),"raw exact multiline");
        });
        run("actual_readonly_session_getter_empty",()->{
            GeneralAppSession session=new GeneralAppSession(null);
            GeneralAppStartPresentation.TaskState s=session.uiTaskState();
            check(!s.running&&!s.hasTask()&&!s.recordedHistory&&!s.backgroundCreated,"actual empty getter no claimed facts");
        });
        run("actual_readonly_getter_preserves_result_after_recovery",()->{
            try{
                GeneralAppSession session=new GeneralAppSession(null);
                java.lang.reflect.Field last=GeneralAppSession.class.getDeclaredField("lastTaskResult");
                java.lang.reflect.Field message=GeneralAppSession.class.getDeclaredField("message");
                last.setAccessible(true);message.setAccessible(true);
                String raw=state(false,false,false,T,OWNER,"携程",true,ENDED+"\n"+PRICE).message;
                last.set(session,raw);message.set(session,"原任务退出核验已完成。");
                GeneralAppStartPresentation.TaskState s=session.uiTaskState();
                GeneralAppStartPresentation.TaskView v=view(s,PRODUCT,false);
                check(s.recordedHistory&&!s.hasTask()&&!s.backgroundCreated,"retained text not live task/permission");
                check(v.title.equals("上一次任务记录（当前输入尚未开始）"),"history remains visible after completed Run cleared");
                check(v.summary.contains("票价未能可靠识别")&&v.details.equals(raw),"business error preserved independently from recovery");
                check(v.context.equals("上次任务记录；当前输入尚未执行。"),"no reused root grant");
                check(last.get(session).equals(raw)&&message.get(session).equals("原任务退出核验已完成。"),"getter does not mutate original Session state");
            }catch(ReflectiveOperationException e){throw new AssertionError(e);}
        });
        StringBuilder j=new StringBuilder("{\"passed\":true,\"cases\":").append(cases).append(",\"checks\":").append(checks).append(",\"case_names\":[");
        for(int i=0;i<names.size();i++){if(i>0)j.append(',');j.append('"').append(names.get(i)).append('"');}
        System.out.println(j.append("],\"phone_operations\":0,\"android_ui_executed\":false,\"synthetic_presentation_envelopes\":true,\"actual_recorded_error_text_case\":false,\"authored_error_text_cases\":true}"));
    }
}
