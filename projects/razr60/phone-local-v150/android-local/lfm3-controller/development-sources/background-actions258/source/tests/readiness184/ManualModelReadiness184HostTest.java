package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;

/** Actual 302 UI input plus pure production readiness/admission checks.
 * Installed profile/date fixtures below are HOST-authored; no Android effect,
 * model generation, saved preference change, or phone business success. */
public final class ManualModelReadiness184HostTest {
    private static final String OWNER="在备忘录里读取当前页面一段已经显示的文字。只允许打开应用、查找本机应用、等待、结束任务。";
    private static final String ACTUAL_UI_SHA="9101e740110e75bc1e3e7d9f300246867edde8ccfa137faef82105fa51d48416";
    private static final String CTRIP="在携程查询2026-12-12北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。";
    private static final String XIAOMI="在小米商城搜索小米路由器AX3000T，读取实际商品页面显示的当前售价并说明商品型号。只查询，不购买、不提交订单、不支付。";
    private static final List<String> names=new ArrayList<String>();
    private static int assertions;
    private static String digest(byte[] bytes)throws Exception{StringBuilder out=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(bytes))out.append(String.format("%02x",b&255));return out.toString();}

    private interface Work {void run()throws Exception;}
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static void one(String name,Work work)throws Exception{names.add(name);try{work.run();}catch(Throwable t){throw new AssertionError(name,t);}}
    private static LocalRuntimeConfig visual(ModelProfile p){return new LocalRuntimeConfig(p,"npu",8192,4,false);}
    private static BackgroundSession.Selection notes(boolean independent){
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveExplicitSelection(OWNER,ProfileTarget.NOTES,
                Collections.singleton(ProfileTarget.NOTES));
        return new BackgroundSession.Selection(target,false,independent);
    }
    private static TaskStartReadiness.Inputs ready(){
        TaskStartReadiness.Inputs value=new TaskStartReadiness.Inputs();
        value.accessibilityReady=true;value.configurationReady=true;value.backgroundMode=true;return value;
    }
    private static TaskStartReadiness denied(LocalRuntimeConfig runtime,String owner,BackgroundSession.Selection selected){
        TaskStartReadiness.Inputs value=ready();
        value.manualModelSelection=TaskStartReadiness.manualVisualSelection(runtime,owner,selected);
        return TaskStartReadiness.from(value);
    }
    private static String exactAdmissionError(LocalRuntimeConfig runtime,String owner,BackgroundSession.Selection selected){
        try{
            TaskAuthorization auth=TaskAuthorization.parse(owner).forExecutionSelection(selected);
            LocalTaskController.requireLfm3VlToolsSelection(runtime,owner,auth,selected,selected.taskTarget.nativeGoal);
        }catch(IllegalArgumentException e){return e.getMessage();}
        throw new AssertionError("original controller admission must reject this pairing");
    }
    private static void textNodes(Object item,List<JSONObject> out)throws Exception{
        if(item instanceof JSONObject){JSONObject object=(JSONObject)item;
            if(object.has("text")&&object.get("text") instanceof String)out.add(object);
            java.util.Iterator<String> keys=object.keys();while(keys.hasNext())textNodes(object.get(keys.next()),out);
        }else if(item instanceof JSONArray){JSONArray array=(JSONArray)item;for(int i=0;i<array.length();i++)textNodes(array.get(i),out);}
    }
    private static JSONObject node(List<JSONObject> rows,String text)throws Exception{
        JSONObject found=null;for(JSONObject row:rows)if(text.equals(row.optString("text"))){
            check(found==null,"actual UI label must be unique: "+text);found=row;}
        check(found!=null,"actual UI label present: "+text);return found;
    }
    private static BackgroundSession.Selection nativeSelection(String owner,String pkg,boolean independent,String apk){
        boolean flight=ProfileTarget.CTRIP.equals(pkg);
        ProfileTarget profile=new ProfileTarget(new ProfileIdentity(10,10L,0,ProfileIdentity.MANAGED),
                flight?1010367:1010485,pkg,pkg+"/SyntheticReadinessActivity",
                flight?NativeCtripFlightPage.VERSION_CODE:20261010L,Collections.singletonMap("base",apk),
                Collections.singleton(NativeAppEvidence.hash("explicit HOST readiness signer")));
        long wall=Instant.parse("2026-12-09T04:00:00Z").toEpochMilli();
        NativeAppGoal.DeviceDateBasis date=NativeAppGoal.DeviceDateBasis.fromDeviceSamples(
                wall,wall+1,1000,1001,"Asia/Shanghai","Asia/Shanghai");
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveExplicitSelection(owner,pkg,Collections.singleton(pkg),profile,date);
        return new BackgroundSession.Selection(target,independent,false);
    }
    public static void main(String[] args)throws Exception{
        Path out=Paths.get(args[0]),actual=Paths.get(args[1]);
        byte[] original=Files.readAllBytes(actual);
        one("actual302_manual_notes_visual_ready_mismatch_is_preserved",()->{
            check(original.length==37627&&ACTUAL_UI_SHA.equals(digest(original)),"actual unmodified UI bytes");
            JSONObject observation=new JSONObject(new String(original,StandardCharsets.UTF_8));
            check(observation.getInt("display_id")==302,"actual independent control display");
            List<JSONObject> nodes=new ArrayList<JSONObject>();textNodes(observation,nodes);
            node(nodes,OWNER);node(nodes,"可以提交本次任务");node(nodes,"已就绪，可点击「开始任务」");
            node(nodes,"当前模型：LFM3-VL 2B（视觉候选） · Hexagon NPU + Adreno GPU视觉");
            node(nodes,"本次使用：Moto 笔记（所选应用）。已保存的应用范围保持不变。");
            check(!node(nodes,"根据任务自动选择已保存的目标与模型").getBoolean("checked"),"actual manual mode");
            check(!node(nodes,"个人空间独立后台显示（备忘录、小米商城）").getBoolean("checked"),"actual pre-toggle display choice");
        });
        one("same_literal_unknown_pairing_reports_the_existing_controller_refusal",()->{
            BackgroundSession.Selection selected=notes(false);LocalRuntimeConfig runtime=visual(ModelProfile.LFM3_VL_2B);
            TaskAuthorization auth=TaskAuthorization.parse(OWNER).forExecutionSelection(selected);
            TaskCompletionGate completion=new TaskCompletionGate("18418418418418418418418418418418",OWNER,auth,selected);
            check(TaskCompletionGate.UNKNOWN.equals(completion.contract.kind)&&selected.taskTarget.nativeGoal==null,"actual owner remains UNKNOWN");
            String originalError=exactAdmissionError(runtime,OWNER,selected);
            TaskStartReadiness value=denied(runtime,OWNER,selected);
            check(!value.canStart&&value.target==TaskStartReadiness.Target.MODEL,"incompatible model is visibly blocked");
            check(value.reason.contains(originalError),"original admission reason is not replaced by a guessed predicate");
            check(value.nextStep.contains(ModelProfile.QWEN35_4B.displayName)&&value.nextStep.contains("Hexagon NPU"),"concrete existing model option");
            check(!value.title().contains("可以提交")&&value.footer("上次成功",null).startsWith("当前不能开始"),"no contradictory readiness/footer");
            check(auth.allowedTools.contains("open")&&auth.allowedTools.contains("find_app")
                    &&auth.allowedTools.contains("wait")&&auth.allowedTools.contains("done")
                    &&auth.allowedTools.size()==4,"original owner tool limit remains unchanged");
        });
        one("personal_independent_display_does_not_enable_an_unsupported_model",()->{
            check(!denied(visual(ModelProfile.LFM3_VL_2B),OWNER,notes(true)).canStart,"display choice never substitutes for model admission");
        });
        one("manual_text_qwen_remains_outside_the_visual_refusal",()->{
            LocalRuntimeConfig runtime=new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",8192,4);
            check(!TaskStartReadiness.checksManualVisualSelection(runtime),"text configuration is not restricted by this patch");
            check(TaskStartReadiness.manualVisualSelection(runtime,OWNER,notes(true))==null,"no visual mismatch invented for text");
            check(denied(runtime,OWNER,notes(true)).canStart,"same prior visible gate remains, with runtime checks still authoritative");
        });
        one("changed_owner_cannot_borrow_an_equal_looking_selection",()->{
            check(!denied(visual(ModelProfile.LFM3_VL_2B),OWNER+" ",notes(false)).canStart,"original target owner binding remains strict");
        });
        one("supported_exact_ctrip_visual_selection_remains_ready",()->{
            BackgroundSession.Selection selected=nativeSelection(CTRIP,ProfileTarget.CTRIP,true,NativeCtripFlightPage.BASE_APK_SHA256);
            check(selected.taskTarget.nativeGoal!=null,"complete HOST flight owner parsed");
            check(denied(visual(ModelProfile.LFM3_VL_2B),CTRIP,selected).canStart,"existing exact flight predicate remains usable");
        });
        one("supported_exact_xiaomi_visual_selection_remains_ready",()->{
            BackgroundSession.Selection selected=nativeSelection(XIAOMI,ProfileTarget.XIAOMI,true,
                    "95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373");
            check(denied(visual(ModelProfile.LFM3_VL_2B),XIAOMI,selected).canStart,"existing exact Xiaomi predicate remains usable");
            check(denied(visual(ModelProfile.SICO_GUI_4B),XIAOMI,selected).canStart,"existing Sico Xiaomi selection remains usable");
            check(!denied(visual(ModelProfile.GEMMA4_E2B_VL),XIAOMI,selected).canStart,"Gemma does not borrow a different model's Xiaomi admission");
        });
        one("original_profile_and_display_refusals_still_apply",()->{
            BackgroundSession.Selection selected=nativeSelection(CTRIP,ProfileTarget.CTRIP,false,NativeCtripFlightPage.BASE_APK_SHA256);
            check(!denied(visual(ModelProfile.LFM3_VL_2B),CTRIP,selected).canStart,"legacy display does not gain independent-profile admission");
            selected=nativeSelection(CTRIP,ProfileTarget.CTRIP,true,NativeAppEvidence.hash("changed HOST APK"));
            check(!denied(visual(ModelProfile.LFM3_VL_2B),CTRIP,selected).canStart,"changed installation remains refused");
        });
        one("existing_active_recovery_diagnostic_and_setup_priorities_remain",()->{
            TaskStartReadiness.Inputs value=ready();value.manualModelSelection=TaskStartReadiness.manualVisualSelection(visual(ModelProfile.LFM3_VL_2B),OWNER,notes(false));
            value.taskBlocked=true;
            check(TaskStartReadiness.from(value).target==TaskStartReadiness.Target.RECOVERY,"recovery wins over model choice");
            value.busy=true;value.activeTask=true;value.busyTarget=TaskStartReadiness.Target.STOP;
            check(TaskStartReadiness.from(value).activeTask&&!TaskStartReadiness.from(value).canStart,"active task progress remains active and blocked");
            value=ready();value.manualModelSelection=TaskStartReadiness.manualVisualSelection(visual(ModelProfile.LFM3_VL_2B),OWNER,notes(false));
            value.accessibilityReady=false;
            check(TaskStartReadiness.from(value).target==TaskStartReadiness.Target.ACCESSIBILITY,"accessibility gate retains priority");
            value.accessibilityReady=true;value.configurationReady=false;
            check(!TaskStartReadiness.from(value).reason.contains("与本次任务不匹配"),"configuration failure is not concealed");
            value.configurationReady=true;value.backgroundError="原应用选择尚未确认";
            check(TaskStartReadiness.from(value).target==TaskStartReadiness.Target.BACKGROUND_APPS,"original background gate retains priority");
            value.diagnostics=new TaskStartReadiness.Diagnostic[]{new TaskStartReadiness.Diagnostic(true,"Qwen4","原退出未知","等待退出",TaskStartReadiness.Target.QWEN4)};
            check(TaskStartReadiness.from(value).target==TaskStartReadiness.Target.QWEN4,"diagnostic cleanup retains priority");
        });
        one("no_automatic_or_observation_mode_capability_is_added",()->{
            check(!TaskStartReadiness.checksManualVisualSelection(new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,true)),"observe mode is outside this tools-only presentation patch");
            TaskStartReadiness.Inputs automatic=ready();automatic.automaticMode=true;automatic.backgroundError=TaskStartReadiness.EMPTY_AUTOMATIC_TARGETS;
            automatic.backgroundTarget=TaskStartReadiness.Target.AUTOMATIC_TARGETS;
            check(!TaskStartReadiness.from(automatic).canStart&&TaskStartReadiness.from(automatic).target==TaskStartReadiness.Target.AUTOMATIC_TARGETS,"automatic selection still uses its own resolver/gates");
            check(ACTUAL_UI_SHA.equals(digest(Files.readAllBytes(actual))),"actual UI original remains byte-identical");
        });
        JSONObject result=new JSONObject().put("schema","hepta.manual-model-readiness184.host.v1").put("passed",true)
                .put("cases",names.size()).put("assertions",assertions).put("case_names",new JSONArray(names))
                .put("actual_ui_sha256",ACTUAL_UI_SHA).put("actual_ui_original_unchanged",true)
                .put("synthetic_profile_and_date_fixtures",true).put("phone_operations",0)
                .put("task_scheduled",false).put("phone_business_verified",false);
        Files.createDirectory(out);
        Files.write(out.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(result.toString());
    }
}
