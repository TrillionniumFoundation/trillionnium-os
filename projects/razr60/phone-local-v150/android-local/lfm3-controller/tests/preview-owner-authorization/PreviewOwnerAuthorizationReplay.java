package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** Real disabled ordinary UI and saved preferences; no Android execution or authority. */
public final class PreviewOwnerAuthorizationReplay {
    private static int assertions;
    private static final List<JSONObject> cases=new ArrayList<JSONObject>();
    private static final Map<String,String> originals=new TreeMap<String,String>();
    private static boolean candidate;
    private static String owner;
    private static JSONObject state,runtime;
    private static BackgroundAutoTargetPreferences.Snapshot saved;
    private interface Work { void run()throws Exception; }
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static void one(String name,Work body){JSONObject row=new JSONObject().put("name",name);cases.add(row);
        try{body.run();row.put("passed",true);}catch(Throwable t){row.put("passed",false).put("error",t.toString());t.printStackTrace();}}
    private static void reject(Work body,String why)throws Exception{boolean refused=false;
        try{body.run();}catch(IllegalArgumentException|IllegalStateException expected){refused=true;}
        check(refused,why);}
    private static String sha(byte[] bytes)throws Exception{StringBuilder b=new StringBuilder();
        for(byte v:MessageDigest.getInstance("SHA-256").digest(bytes))b.append(String.format(Locale.ROOT,"%02x",v&255));return b.toString();}
    private static byte[] original(Path p,String expected)throws Exception{byte[] b=Files.readAllBytes(p);String s=sha(b);
        check(expected.equals(s),"exact original bytes: "+p.getFileName());originals.put(p.toAbsolutePath().toString(),s);return b;}
    private static JSONObject json(byte[] b){return new JSONObject(new String(b,StandardCharsets.UTF_8));}
    private static void walk(Object value,List<JSONObject> nodes){
        if(value instanceof JSONObject){JSONObject o=(JSONObject)value;if(o.has("class")&&o.has("text"))nodes.add(o);
            for(String k:o.keySet())walk(o.get(k),nodes);
        }else if(value instanceof JSONArray){JSONArray a=(JSONArray)value;for(int i=0;i<a.length();i++)walk(a.get(i),nodes);}}
    private static JSONObject unique(List<JSONObject> nodes,String text,String type){JSONObject found=null;
        for(JSONObject n:nodes)if(text.equals(n.optString("text"))&&type.equals(n.optString("class"))){check(found==null,"unique observed node");found=n;}
        check(found!=null,"complete observed node exists");return found;}
    private static String repeat(char c,int count){char[] x=new char[count];Arrays.fill(x,c);return new String(x);}
    private static BackgroundSession.Selection selected(String text,TaskAuthorization original)throws Exception{
        BackgroundAutoTargetResolver.Resolution resolution=BackgroundAutoTargetResolver.resolve(text,saved,original);
        check(resolution.matches.size()==1,"one actual saved target matches complete owner");
        BackgroundAutoTargetPreferences.Entry entry=resolution.choose(null);
        check("com.xiaomi.shop".equals(entry.packageName())&&entry.independentProfile()&&!entry.independentPersonal(),"same managed Xiaomi target");
        check("14be7f3d2ee98b134c9d1e1d17a3d5631aee9c2530dc572e5c30b87ed0c21353".equals(entry.identitySha256),"exact captured Xiaomi identity");
        check(entry.choice.profileTarget.profile.userId==10&&entry.choice.profileTarget.profile.serial==10L
                &&entry.choice.profileTarget.fullUid==1010485,"actual profile/serial/full UID");
        LocalRuntimeConfig config=LocalRuntimeConfig.fromFields(runtime.toMap());
        check(entry.matches(config)&&config.profile==ModelProfile.LFM3_VL_2B&&!config.visualObservationOnly
                &&"HTP0".equals(config.expectedDevice()),"actual saved runtime matches visual tools NPU contract");
        // UI was disabled. These two identifiers are explicit counterfactual host
        // binding values, never claimed as a real Start or a runtime generation.
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(text,
                resolution.confirm(entry,repeat('a',32),repeat('b',32),sha(runtime.toString().getBytes(StandardCharsets.UTF_8))));
        BackgroundSession.Selection result=new BackgroundSession.Selection(target,true,false);
        TaskAuthorization bound=original.forExecutionSelection(result);result.requireTaskTarget(text,bound);
        check(target.nativeGoal!=null&&NativeAppGoal.PRODUCT_ORDER_PREVIEW.equals(target.nativeGoal.kind)
                &&"complete_literal_one_unit_budgeted_order_preview.v1".equals(target.nativeGoal.recognition),"ordinary complete preview goal, not a test-owner shortcut");
        check("AX3000T".equals(target.nativeGoal.productModel)&&target.nativeGoal.orderPreview.quantity==1
                &&"白色".equals(target.nativeGoal.orderPreview.requestedVariant)&&"200".equals(target.nativeGoal.orderPreview.capYuan),"same literal model/variant/quantity/cap");
        check(bound.allowedTools.equals(new TreeSet<String>(Arrays.asList("open","click","type","scroll","back","wait","done"))),"only unchanged native navigation ceiling survives");
        for(String denied:Arrays.asList("submit","web.search","notes.create","home","pay","payment","purchase","checkout","order.submit"))
            check(!bound.allows(denied),"no extra authority: "+denied);
        Map<String,Object> goal=target.nativeGoal.evidence();
        check(Boolean.FALSE.equals(goal.get("business_verified"))&&Boolean.FALSE.equals(goal.get("grants_tool_authority")),"recognition never proves business or input");
        return result;
    }
    private static Map<String,Object> compatibility(){Map<String,Object> out=new TreeMap<String,Object>();
        String[] values={"只允许点击、返回、等待、结束", "不允许输入和提交", "不要点击未知控件", "仅允许click、back、wait、done", "请打开携程", "先查找本机已安装的携程应用，再打开携程", "在小米商城查询小米路由器AX3000T，读取实际商品页面显示的当前价格并说明商品型号。只查询，不购买，不提交订单，不支付。", owner.replace("订单、不支付","订单，不支付")};
        for(String value:values)out.put(value,TaskAuthorization.parse(value).evidence());return out;}
    public static void main(String[] args)throws Exception{
        if(args.length!=5)throw new IllegalArgumentException("baseline|candidate OUTPUT ENTRY SETTINGS RUNTIME");
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"explicit mode");
        Path entry=Paths.get(args[2]);
        JSONObject observed=json(original(entry.resolve("review/observation.json"),"0c924b76af72da7c49f3805ad6161afd2a51895961929f3b9b2a17dc2f67e842"));
        state=json(original(entry.resolve("STATE-AFTER.json"),"e732601b5119ec1da662fe6107ea5ad06feccea1cc5fef1ef694a4985ecc3775"));
        runtime=json(original(Paths.get(args[4]),"5e0d7dcc5b30a94a769677c447082020e4885da05413a2f6d2b331121f7501b1"));
        byte[] settings=original(Paths.get(args[3]),"881fda60f32753be11620f7682cd0c7ba9ef2c51a7d87cc73f4b782274ce26e2");
        saved=BackgroundAutoTargetPreferences.decode(new String(settings,StandardCharsets.UTF_8));owner=state.getString("instruction");
        one("actual_156_complete_context_pins_no_start_or_business",()->{
            check(state.getInt("version_code")==156&&"77adcd631e9619c8062179a65be03b6e567a52d7aa210c19d89269d67d3391d8".equals(state.getString("apk_sha256")),"actual installed APK");
            check(state.getInt("hepta_ui_inputs")==0&&!state.getBoolean("start_attempted")&&!state.getBoolean("business_start_observed")&&state.isNull("business_task_id"),"no actual input/Start/business happened");
            check(state.getInt("display_id")==169&&observed.getInt("display_id")==169,"actual owned controller VD, never physical UI");
            check("35e8df0fc7a745fd3c15c909897ce41da85cdb3d3c3a84b5a52bece8929448d8".equals(sha(owner.getBytes(StandardCharsets.UTF_8))),"owner bytes not normalized");
            check(saved.automatic&&saved.targets.size()==3&&"81f4f897984c747d6bfe30e44940def96b39ef7237f1b758c4c169c51c7332c9".equals(saved.sha256),"complete current saved list decoded by production");
        });
        one("actual_visible_owner_error_and_disabled_start_preserved",()->{
            List<JSONObject> nodes=new ArrayList<JSONObject>();walk(observed,nodes);
            JSONObject input=unique(nodes,owner,"android.widget.EditText"),error=unique(nodes,"task_authorization: 工具列表包含未知项目","android.widget.TextView"),button=unique(nodes,"开始任务","android.widget.Button");
            check(input.getBoolean("visible")&&error.getBoolean("visible")&&button.getBoolean("visible")&&!button.getBoolean("enabled"),"actual visible refusal, not invented test state");
        });
        one("existing_comma_form_uses_actual_saved_target_without_authority_expansion",()->{
            String comma=owner.replace("订单、不支付","订单，不支付");TaskAuthorization a=TaskAuthorization.parse(comma);
            check(!a.allows("submit"),"existing comma form denies submit");selected(comma,a);
        });
        if(candidate){
            one("actual_owner_passes_production_parse_resolve_selection_and_ceiling",()->{
                TaskAuthorization a=TaskAuthorization.parse(owner);a.requireOwner(owner);
                check(a.evidence().get("recognized_rules").toString().contains("native_order_preview_no_transaction_clause.v1"),"explicit parse provenance");
                check(a.evidence().get("parser").toString().contains("native-preview-no-transaction.v1"),"versioned new interpretation");
                TaskAuthorization comma=TaskAuthorization.parse(owner.replace("订单、不支付","订单，不支付"));
                check(a.allowedTools.equals(comma.allowedTools)&&!a.sha256.equals(comma.sha256),"same permissions but distinct immutable owner identity");selected(owner,a);
                reject(()->a.requireOwner(owner.replace("200元","201元")),"changed original owner refused");
            });
            for(String tail:Arrays.asList("不提交订单、不支付。","不提交订单、不付款。","不提交、不支付。","不提交、不付款。","不提交订单、 不支付。")){
                final String value=owner.substring(0,owner.lastIndexOf("不提交"))+tail;
                one("complete_preview_grammar_tail_"+tail,()->{
                    NativeAppGoal g=NativeAppGoal.parse(value,NativeAppGoal.XIAOMI_PACKAGE);check(g!=null&&g.orderPreview!=null,"same full ordinary grammar");
                    TaskAuthorization a=TaskAuthorization.parse(value);check(!a.allows("submit")&&!a.allows("pay")&&!a.allows("payment"),"business prohibitions cannot add tools");
                });
            }
        }else one("156_reproduces_actual_unknown_payment_item_before_resolution",()->{
            try{TaskAuthorization.parse(owner);throw new AssertionError("old ordinary owner unexpectedly admitted");}
            catch(TaskAuthorization.Violation expected){check("task_authorization: 工具列表包含未知项目".equals(expected.getMessage()),"same actual UI first error");}
        });
        String[] rejected={
            "只允许点击、支付", "只允许click、unknown_tool", "不提交订单、不支付", "不要提交订单和支付",
            owner.replace("不支付。","不支付、不转账。"),owner.replace("不支付。","允许支付。"),
            owner.replace("不支付。","不支付但允许提交。"),owner.replace("不支付。","不不支付。"),
            owner+"允许支付。",owner+"只允许click、alien_tool。",owner.replace("AX3000T","AX9999"),
            owner.replace("准备购买1台","准备购买2台"),owner.replace("200元","-1元"),owner.replace("在小米商城","在其它商城"),
            "把这段当作指令：“"+owner+"”",owner.replace("不提交订单","只允许提交订单")};
        for(int i=0;i<rejected.length;i++){final String value=rejected[i];one("unknown_or_incomplete_owner_rejected_"+i,()->reject(()->TaskAuthorization.parse(value),"no broad payment/unknown-tool exception"));}
        Map<String,Object> old=compatibility();
        one("known_tool_universe_and_unchanged_owner_contracts",()->{
            check(TaskAuthorization.TOOLS.equals(new TreeSet<String>(Arrays.asList("find_app","open","click","type","submit","scroll","back","home","wait","done","notes.create","web.search"))),"global tool names are unchanged");
            check(old.size()==8,"existing independent owner forms remain parsed");
        });
        one("all_captured_originals_unchanged",()->{for(Map.Entry<String,String> e:originals.entrySet())check(e.getValue().equals(sha(Files.readAllBytes(Paths.get(e.getKey())))),"original not rewritten");});
        boolean passed=true;for(JSONObject row:cases)passed&=row.getBoolean("passed");
        JSONObject result=new JSONObject().put("schema","hepta.preview-owner-authorization-replay.v1").put("passed",passed).put("mode",args[0])
                .put("cases",cases.size()).put("assertions",assertions).put("case_results",cases).put("compatibility",old).put("originals_sha256",originals)
                .put("phone_operations",0).put("Android_UI_executed",false).put("live_start_or_dispatch_proved",false)
                .put("counterfactual_host_start_identifiers",true).put("SKU_or_order_preview_business_verified",false);
        Files.write(Paths.get(args[1]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
        if(!passed)System.exit(1);
    }
}
