package org.trillionnium.hepta.local;

import org.json.JSONObject;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Exercises the candidate presentation using real immutable Engine.Result objects. */
public final class PrefillDiagnosticPresentationHost {
    private static int checks;
    private static final List<String> cases=new ArrayList<String>();
    private static void need(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
    private static LocalModelEngine.Result result(String caseId,Object diagnostic,Object binding,
            String status,Integer exit,boolean observed,boolean completed)throws Exception{
        JSONObject receipt=new JSONObject();
        if(caseId!=null)receipt.put("prefill_case",caseId);
        if(diagnostic!=null)receipt.put("prefill_diagnostic_only",diagnostic);
        if(binding!=null)receipt.put("prefill_evidence_binding_valid",binding);
        return new LocalModelEngine.Result("synthetic-run",status,"synthetic raw output",exit,
                observed,completed,new JSONObject(),receipt,new File("synthetic-run"));
    }
    private static void negative(String name,LocalModelEngine.PrefillCase selected,LocalModelEngine.Result result,String message){
        cases.add(name);
        String text=MainActivity.prefillDiagnosticSummary(selected,result);
        need(text.contains(message),name+" reason");
        need(!text.contains("原始数据采集完成"),name+" not completed");
        need(text.contains("数值一致性尚未比较"),name+" no numerical acceptance");
        need(!text.contains("验证通过"),name+" no pass claim");
    }
    private static void source(Class<?> type,String expected)throws Exception{
        need(new File(type.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalPath()
                .equals(new File(expected).getCanonicalPath()),"CodeSource "+type.getName());
    }
    public static void main(String[] args)throws Exception{
        need(args.length==2,"candidate classes and original full JAR required");
        source(MainActivity.class,args[0]);
        source(LocalModelEngine.class,args[1]);
        source(LocalModelEngine.Result.class,args[1]);
        source(LocalModelEngine.PrefillCase.class,args[1]);
        need(LocalModelEngine.PrefillCase.values().length==5,"original five cases");
        for(LocalModelEngine.PrefillCase selected:LocalModelEngine.PrefillCase.values()){
            cases.add("completed_"+selected.id);
            LocalModelEngine.Result r=result(selected.id,true,true,"completed",0,true,true);
            String text=MainActivity.prefillDiagnosticSummary(selected,r);
            need(MainActivity.prefillDiagnosticCase(r)==selected,"exact diagnostic identity");
            need(text.startsWith(selected.label+"："),"matching label");
            need(text.contains("原始数据采集完成"),"collection complete");
            need(text.contains("进程已退出（0）"),"observed zero exit");
            need(text.contains("数值一致性尚未比较"),"comparison pending");
            need(!text.contains("验证通过"),"no numeric PASS");
        }
        LocalModelEngine.PrefillCase cpu=LocalModelEngine.PrefillCase.CPU;
        negative("exit_unknown",cpu,result("cpu",true,true,"completed",0,false,true),"退出尚未确认");
        negative("exit_code_absent",cpu,result("cpu",true,true,"completed",null,true,true),"退出尚未确认");
        negative("nonzero_exit",cpu,result("cpu",true,true,"completed",143,true,true),"执行未成功");
        negative("inference_incomplete",cpu,result("cpu",true,true,"completed",0,true,false),"推理未完整完成");
        negative("failed_status",cpu,result("cpu",true,true,"failed",0,true,true),"推理未完整完成");
        negative("binding_absent",cpu,result("cpu",true,null,"completed",0,true,true),"绑定未确认");
        negative("binding_string_not_boolean",cpu,result("cpu",true,"true","completed",0,true,true),"绑定未确认");
        negative("wrong_case",cpu,result("htp16",true,true,"completed",0,true,true),"绑定未确认");
        LocalModelEngine.Result ordinary=result("cpu",null,true,"completed",0,true,true);
        negative("ordinary_probe",cpu,ordinary,"绑定未确认");
        need(MainActivity.prefillDiagnosticCase(ordinary)==null,"ordinary probe cannot replace diagnostic presentation");
        LocalModelEngine.Result wrongDomain=result("cpu","true",true,"completed",0,true,true);
        negative("domain_string_not_boolean",cpu,wrongDomain,"绑定未确认");
        need(MainActivity.prefillDiagnosticCase(wrongDomain)==null,"nonboolean domain cannot restore");
        LocalModelEngine.Result unknown=result("other",true,true,"completed",0,true,true);
        negative("unknown_case",cpu,unknown,"绑定未确认");
        need(MainActivity.prefillDiagnosticCase(unknown)==null,"unknown case cannot restore");
        negative("no_result",cpu,null,"尚未取得执行结果");
        need(MainActivity.prefillDiagnosticCase(null)==null,"no result cannot restore");
        for(int mask=0;mask<8;mask++){
            cases.add("button_busy_blocked_pending_"+mask);
            boolean enabled=MainActivity.prefillDiagnosticControlsEnabled((mask&1)!=0,(mask&2)!=0,(mask&4)!=0);
            need(enabled==(mask==0),"all five controls enabled only when idle without local pending");
        }
        JSONObject out=new JSONObject().put("passed",true).put("cases",cases.size()).put("checks",checks)
                .put("case_names",cases).put("scope","candidate Main presentation plus unchanged real Engine.Result")
                .put("production_overlay",args[0].equals(args[1])?"none":"MainActivity family only; remaining production classes from full 616 JAR")
                .put("actual_android_ui_executed",false).put("phone_commands",0).put("model_runs",0)
                .put("native_calls",0).put("numerical_equivalence_verified",false);
        System.out.println(out.toString());
    }
}
