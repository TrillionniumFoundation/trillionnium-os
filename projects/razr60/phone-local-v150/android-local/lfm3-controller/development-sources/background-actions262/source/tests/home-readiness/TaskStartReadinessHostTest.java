package org.trillionnium.hepta.local;

/** Executes the compiled production gate. No Android ports or phone actions. */
public final class TaskStartReadinessHostTest {
    private static int cases,assertions;
    private static void check(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    private static boolean bit(int mask,int index){return (mask&(1<<index))!=0;}
    private static TaskStartReadiness.Inputs ready(){
        TaskStartReadiness.Inputs value=new TaskStartReadiness.Inputs();
        value.accessibilityReady=true;value.configurationReady=true;value.backgroundMode=true;
        return value;
    }
    private static TaskStartReadiness.Diagnostic diagnostic(boolean blocked,int index,String next){
        String[] names={"048","Qwen4","MobiMind","UI-Venus"};
        TaskStartReadiness.Target[] targets={TaskStartReadiness.Target.MOBI048,TaskStartReadiness.Target.QWEN4,
                TaskStartReadiness.Target.MOBIMIND,TaskStartReadiness.Target.UI_VENUS};
        return new TaskStartReadiness.Diagnostic(blocked,names[index],"原退出与清理状态未知",next,targets[index]);
    }
    private static void legacyGateEquivalence(){
        // The independent oracle is the ed10 MainActivity Start expression plus
        // its four later diagnostic disable branches, before this refactor.
        for(int mask=0;mask<(1<<11);mask++)for(boolean active:new boolean[]{false,true}){
            TaskStartReadiness.Inputs value=new TaskStartReadiness.Inputs();
            value.accessibilityReady=bit(mask,0);value.configurationReady=bit(mask,1);
            value.busy=bit(mask,2);value.taskBlocked=bit(mask,3);
            value.backgroundMode=bit(mask,4);value.automaticMode=bit(mask,5);
            value.backgroundError=bit(mask,6)?"当前目标不可用":null;value.activeTask=active;
            value.diagnostics=new TaskStartReadiness.Diagnostic[4];
            for(int i=0;i<4;i++)value.diagnostics[i]=diagnostic(bit(mask,7+i),i,"查看原诊断记录");
            boolean oldStart=bit(mask,0)&&bit(mask,1)&&!bit(mask,2)&&!bit(mask,3)
                    &&(!bit(mask,4)||!bit(mask,6))
                    &&(!bit(mask,5)||(bit(mask,4)&&!bit(mask,6)))
                    &&(mask&0x780)==0;
            TaskStartReadiness actual=TaskStartReadiness.from(value);cases++;
            check(actual.canStart==oldStart,"legacy gate changed for "+mask+"/"+active);
            check(!actual.reason.isEmpty()&&!actual.nextStep.isEmpty(),"missing current explanation");
            check(!actual.footer("上次成功",null).contains("上次成功")||value.busy&&value.activeTask,
                    "historical success hid current readiness");
        }
    }
    private static void blockedDiagnosticsRemainBlocked(){
        for(int i=0;i<4;i++){
            TaskStartReadiness.Inputs value=ready();value.diagnostics=new TaskStartReadiness.Diagnostic[]{diagnostic(true,i,"等待退出确认")};
            TaskStartReadiness waiting=TaskStartReadiness.from(value);cases++;
            check(!waiting.canStart,"unknown diagnostic cleanup admitted");
            check(waiting.reason.contains(value.diagnostics[0].name),"diagnostic identity hidden");
            check(waiting.target==value.diagnostics[0].target,"wrong existing diagnostic destination");
            check(waiting.footer("成功：已完成旧任务",null).startsWith("当前不能开始"),"old success won over blocker");
            // A newly available recovery button only changes guidance. It is not exit proof.
            value.diagnostics=new TaskStartReadiness.Diagnostic[]{diagnostic(true,i,"点击现有恢复按钮核验")};
            check(!TaskStartReadiness.from(value).canStart,"recovery availability released cleanup gate");
            value.diagnostics=new TaskStartReadiness.Diagnostic[]{diagnostic(false,i,"旧诊断说明保留")};
            check(TaskStartReadiness.from(value).canStart,"historical text created a new gate");
        }
    }
    private static void readinessTransitions(){
        TaskStartReadiness.Inputs value=ready();value.automaticMode=true;
        value.backgroundError=TaskStartReadiness.EMPTY_AUTOMATIC_TARGETS;
        value.backgroundTarget=TaskStartReadiness.Target.AUTOMATIC_TARGETS;
        TaskStartReadiness empty=TaskStartReadiness.from(value);cases++;
        check(!empty.canStart&&empty.message().contains("先选择后台应用与模型"),"empty target onboarding missing");
        check(empty.target==TaskStartReadiness.Target.AUTOMATIC_TARGETS,"empty target destination");
        value.backgroundError=null;cases++;
        check(TaskStartReadiness.from(value).canStart,"fresh valid target still disabled");
        value.backgroundMode=false;cases++;
        check(!TaskStartReadiness.from(value).canStart,"automatic start fell back to foreground");
        check(TaskStartReadiness.from(value).target==TaskStartReadiness.Target.BACKGROUND_MODE,"background next step missing");
        value=ready();value.accessibilityReady=false;cases++;
        check(TaskStartReadiness.from(value).target==TaskStartReadiness.Target.ACCESSIBILITY,"accessibility destination missing");
        value=ready();value.configurationReady=false;value.configurationMessage="当前配置无法核验";cases++;
        check(!TaskStartReadiness.from(value).canStart&&TaskStartReadiness.from(value).message().contains("当前配置无法核验"),"config failure hidden");
        value=ready();value.taskBlocked=true;value.recoveryMessage="上次后台空间尚未确认释放";cases++;
        check(!TaskStartReadiness.from(value).canStart&&TaskStartReadiness.from(value).target==TaskStartReadiness.Target.RECOVERY,"retained lease bypassed");
        value=ready();value.busy=true;value.activeTask=true;value.taskBlocked=true;cases++;
        check(TaskStartReadiness.from(value).footer("本次正在第2轮",null).equals("本次正在第2轮"),"live task progress hidden");
        check(!TaskStartReadiness.from(value).canStart,"running owner lease admitted a second Start");
        value=ready();cases++;
        check(TaskStartReadiness.from(value).footer("旧任务成功",null).equals("已就绪，可点击「开始任务」"),"idle footer retained old success");
        check(TaskStartReadiness.from(value).footer("旧任务成功","本次准备未完成").equals("本次准备未完成"),"current start feedback lost");
    }
    public static void main(String[] args){
        legacyGateEquivalence();blockedDiagnosticsRemainBlocked();readinessTransitions();
        System.out.println("{\"passed\":true,\"cases\":"+cases+",\"assertions\":"+assertions+",\"phone_operations\":0}");
    }
}
