package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileTarget;

/** Pure admission against the real exported OWNER/profile. The alternative
 * preference and its nonce are HOST inputs, not a phone setting or inference. */
public final class XiaomiQwenAdmissionActual202HostTest {
    static int checks;
    interface Work { void run() throws Exception; }
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static void reject(Work work)throws Exception{boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException expected){refused=true;}check(refused,"production admission refusal");}
    static String id(String value){return NativeAppEvidence.hash(value).substring(0,32);}
    public static void main(String[] args)throws Exception{
        JSONObject original=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        String owner=original.getString("instruction");
        ProfileTarget actual=ProfileTarget.fromWire(original.getJSONObject("background_request").getString("profile_target_wire"));
        check(actual.sha256.equals("b87c9b12660fcdd9c2bf1b8e77cc6fcf9428cdeb4ccd02908b59fc9f1b39f7c4"),"actual exported installation");
        check(NativeAppEvidence.hash(owner).equals(original.getString("instruction_utf8_sha256")),"exact original owner bytes");
        BackgroundAutoTargetPreferences.Entry qwen=BackgroundAutoTargetPreferences.captureProfile(actual).withModel(ModelProfile.QWEN35_4B);
        LocalRuntimeConfig runtime=new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",8192,4);
        check(qwen.matches(runtime)&&qwen.independentProfile()&&!qwen.independentPersonal(),"real preference accepts Qwen NPU for this profile");
        check("HTP0".equals(runtime.expectedDevice()),"explicit Hexagon target");
        BackgroundAutoTargetPreferences.Snapshot proposed=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(qwen));
        String encoded=BackgroundAutoTargetPreferences.encode(proposed);
        proposed=BackgroundAutoTargetPreferences.decode(encoded);
        check(encoded.equals(BackgroundAutoTargetPreferences.encode(proposed)),"alternative preference exact roundtrip");
        TaskAuthorization initial=TaskAuthorization.parse(owner);
        BackgroundAutoTargetResolver.Resolution resolution=BackgroundAutoTargetResolver.resolve(owner,proposed,initial);
        BackgroundAutoTargetPreferences.Entry chosen=resolution.choose(null);
        check(chosen.matches(runtime)&&resolution.matches.size()==1,"actual complete OWNER uniquely resolves the Qwen Xiaomi instance");
        BackgroundAutoTargetResolver.StartSelection start=resolution.confirm(chosen,id("HOST proposed nonce"),id("HOST proposed runtime"),NativeAppEvidence.hash("HOST proposed config"));
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(owner,start);
        BackgroundSession.Selection selection=new BackgroundSession.Selection(target,true,false);
        TaskAuthorization authorization=initial.forExecutionSelection(selection);
        TaskAuthorization.Gate gate=authorization.bind(original.getString("task_id"));
        selection.requireTaskTarget(owner,authorization);
        LocalTaskController.requireLfm3VlToolsSelection(runtime,owner,authorization,selection,target.nativeGoal);
        gate.requireNativeSearchIntent(selection,target.nativeGoal);
        gate.checkNativeSearchIntent(selection,target.nativeGoal,id("HOST model run"),id("HOST observation"),NativeAppEvidence.hash("HOST role"));
        check(target.nativeGoal.readsXiaomiProduct()&&NativeAppGoal.PRODUCT_ORDER_PREVIEW.equals(target.nativeGoal.kind),"actual order-preview goal shares derived navigation intent");
        check(!authorization.allowedTools.contains("submit")&&!authorization.allowedTools.contains("web.search"),"no submit/payment or external web tool expansion");
        check(!runtime.profile.visual(),"explicit text route, no visual fallback");
        NativeAppSession session=new NativeAppSession(original.getString("task_id"),gate,selection,new NativeAppEvidence.Installed(actual),
            NativeAppObservation.selectionSha(selection),"5ef28599-ab68-4e31-9347-85f546204c7f",381,()->{},(name,value)->{});
        check(NativeSearchSession.eligible(session),"real NativeSearchSession admission predicate accepts actual goal and installation");
        reject(()->qwen.withCompute("gpu"));
        reject(()->qwen.withCompute("cpu"));
        final BackgroundAutoTargetPreferences.Snapshot alternative=proposed;
        reject(()->BackgroundAutoTargetResolver.resolve("打开小米商城",alternative,TaskAuthorization.parse("打开小米商城")));
        final String denied=owner+"禁止点击。";
        reject(()->{
            TaskAuthorization a=TaskAuthorization.parse(denied);
            BackgroundTaskTarget t=BackgroundTaskTarget.resolveExplicitSelection(denied,actual.packageName,Collections.singleton(actual.packageName),actual);
            BackgroundSession.Selection s=new BackgroundSession.Selection(t,true,false);
            a.forExecutionSelection(s).bind(id("HOST denied task")).requireNativeSearchIntent(s,t.nativeGoal);
        });
        JSONObject result=new JSONObject().put("passed",true).put("assertions",checks).put("phone_operations",0)
            .put("actual_owner_and_installation_replayed",true).put("alternative_preference_is_HOST_only",true)
            .put("phone_runtime_selection_changed",false).put("native_inference_executed",false)
            .put("native_search_effect_executed",false).put("business_success",false)
            .put("model_profile",runtime.profile.id).put("compute",runtime.compute)
            .put("production_methods","Entry/encode/decode/resolve/confirm/resolveAutomaticSelection/Selection/TaskAuthorization/Gate/Controller admission/NativeAppSession/NativeSearchSession.eligible");
        Files.write(Paths.get(args[1]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(result.toString());
    }
}
