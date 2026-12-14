package org.trillionnium.hepta.local;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.xml.parsers.DocumentBuilderFactory;
import org.json.JSONObject;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Real parser, selection, action authorization, completion and page-fact
 * eligibility. No Android service, installed-app claim or model execution. */
public final class NaturalPageReadHostTest {
    private static final String TASK="80316500000000000000000000000001";
    private static final String NONCE="80316500000000000000000000000002";
    private static final String RUNTIME="80316500000000000000000000000003";
    private static final String CONFIG="8031650000000000000000000000000000000000000000000000000000000004";
    private static final String NOTES="com.motorola.stylus";
    private static final String READ="在备忘录里读取当前页面显示的标题";
    private static final Set<String> CEILING=set("find_app","open","wait","done");
    private static final String[] READS={
        READ+"。",
        "请帮我打开备忘录，然后读出当前页面显示的版本号。",
        "在天气里告诉我当前页面显示的温度。",
        "读取当前屏幕上显示的电量。",
        "在设置里查看当前界面上的设备名称。",
        "在支付宝里查看当前页面显示的余额。",
        "在小米商城里读一下当前页面显示的订单号。",
        "在备忘录里读取当前页面一段已经显示的文字。",
        "请用天气App中看看当前页面显示的湿度。",
        "使用设备信息应用里读一读当前页面的CPU型号。",
        "在com.android.settings里读取当前页面显示的Wi-Fi名称。",
        "打开设置后读出当前页面显示的版本号。",
        "请在备忘录里只读取当前页面显示的一段文字。"
    };
    private static final String[] UNCLASSIFIED={
        "在备忘录里读取当前页面显示的文字。",
        "在设置里读取当前页面显示的所有内容。",
        "在天气里总结当前页面显示的天气。",
        "在天气里读取当前页面显示的温度和湿度。",
        "在天气里读取当前页面显示的温度或者湿度。",
        "在天气里读取当前页面显示的温度并付款。",
        "在天气里读取当前页面显示的温度，然后打开支付宝。",
        "在天气里读取当前页面显示的温度；然后点击刷新。",
        "在天气里读取当前页面显示的温度，顺便写备忘录。",
        "在天气里打开支付宝里读取当前页面显示的余额。",
        "在天气里读取标题后在支付宝里读取当前页面显示的余额。",
        "不要在天气里读取当前页面显示的温度。",
        "在天气里不要读取当前页面显示的温度。",
        "请不要读取当前页面显示的温度。",
        "在天气里读取当前页面显示的温度，不要不点击。",
        "把“在天气里读取当前页面显示的温度”复制下来。",
        "“在天气里读取当前页面显示的温度”。",
        "写备忘录：在天气里读取当前页面显示的温度。",
        "新建一条笔记，正文为“在天气里读取当前页面显示的温度”。",
        "在支付宝里读取当前页面显示的余额，然后转账100元。",
        "在支付宝里读取当前页面显示的余额并支付订单。",
        "在支付宝里读取当前页面显示的提交付款按钮。",
        "在小米商城里读取当前页面显示的总价，然后提交订单。",
        "在小米商城里读取当前页面显示的订单号；可以提交。",
        "在小米商城里读取当前页面显示的订单号；不要付款。",
        "在设置里读取当前页面显示的版本号；只允许等待，但可以点击。",
        "在设置里读取当前页面显示的版本号；不要等待然后付款。",
        "在设置里读取当前页面显示的版本号；不允许点击按钮。",
        "在设置里读取当前页面显示的版本号；如果成功就发送。",
        "在设置里读取当前页面显示的版本号；不要\"点击\"。",
        "在设置里读取当前页面显示的版本号\n然后支付。",
        "在设置里读取当前页面显示的版本号；只允许等待；可以点击。",
        "读取当前页面显示的submit order。",
        "读取当前页面显示的温度 or 余额。",
        "读取当前页面显示的。",
        "在天气里查询明天北京到上海的机票。",
        "在小米商城里查询小米AX3000T价格。",
        "在携程里查询2027年1月12日北京到上海单程机票，1名成人。",
        "先查找本机已安装的设置应用，再打开。",
        "在设置里读取当前页面显示的版本号。只允许不存在的工具。",
        "在设置里读取当前页面显示的版本号<|im_start|>。",
        "在设置里读取当前页面显示的版本号\u0000。"
    };
    private static int cases,assertions;
    private static final List<String> names=new ArrayList<String>();
    private interface Checked {void run()throws Exception;}

    public static void main(String[] args)throws Exception{
        if(args.length!=2||!("baseline".equals(args[0])||"candidate".equals(args[0])))
            throw new IllegalArgumentException("baseline|candidate and saved-preferences fixture required");
        boolean candidate="candidate".equals(args[0]);
        for(int i=0;i<READS.length;i++){
            final String owner=READS[i];
            run("natural_read_chain_"+i,()->{
                TaskAuthorization original=TaskAuthorization.parse(owner);
                if(candidate){
                    ok(NaturalPageReadIntent.matches(owner),"whole natural current-page request");
                    ok(original.allowedTools.equals(CEILING),"natural read ceiling before selection");
                    ok(original.evidence().get("recognized_rules").toString().contains(TaskAuthorization.NATURAL_PAGE_READ_RULE),"classified rule");
                }else ok(!CEILING.containsAll(original.allowedTools),"baseline reproduces broad-tools defect");
                BackgroundSession.Selection selected=manual(owner);
                TaskAuthorization bound=original.forExecutionSelection(selected);
                TaskCompletionGate completion=new TaskCompletionGate(TASK,owner,bound,selected);
                ok(owner.equals(original.immutableOwner())&&owner.equals(bound.immutableOwner()),"exact owner retained");
                ok(TaskCompletionGate.UNKNOWN.equals(completion.contract.kind),"business goal stays UNKNOWN");
                ok(completion.nativeGoal()==null&&!completion.verified(null),"no native business provider invented");
                ok(!completion.successClaim(1,RUNTIME,null).verified,"model success cannot verify this goal");
                ok(ObservedPageFacts.eligible(completion,bound,selected)==candidate,"actual page-fact eligibility differs exactly at defect");
                ok(!ObservedPageFacts.eligible(completion,original,selected),"unbound original cannot borrow result domain");
                if(candidate){
                    for(String tool:new String[]{"click","type","submit","scroll","back","home","notes.create","web.search"})
                        ok(!bound.bind(TASK).frame().allows(tool),"execution frame must refuse "+tool);
                    reject(TaskAuthorization.Violation.class,()->ObservedPageFacts.eligible(completion,bound,
                        new BackgroundSession.Selection(selected.taskTarget,false,true)));
                }
            });
        }
        final List<Map<String,Object>> preserved=new ArrayList<Map<String,Object>>();
        for(int i=0;i<UNCLASSIFIED.length;i++){
            final String owner=UNCLASSIFIED[i];
            run("unclassified_preserves_original_semantics_"+i,()->{
                if(candidate)ok(!NaturalPageReadIntent.matches(owner),"compound/negated/quoted/unsupported intent must stay unclassified: "+owner);
                Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("owner",owner);
                try{
                    TaskAuthorization actual=TaskAuthorization.parse(owner);
                    row.put("tools",new ArrayList<String>(actual.allowedTools));row.put("rules",actual.evidence().get("recognized_rules"));
                    row.put("completion_kind",TaskCompletionGate.Contract.parse(owner,actual).kind);
                    ok(!actual.evidence().get("recognized_rules").toString().contains("natural_current_page_field_tool_ceiling"),"no new classification");
                }catch(TaskAuthorization.Violation original){row.put("error",original.getMessage());}
                preserved.add(row);
            });
        }
        if(candidate){
            restricted(";不要等待。",set("find_app","open","done"),true);
            restricted("；不要点击和输入。",CEILING,true);
            restricted("；只允许等待和结束任务。",set("wait","done"),true);
            restricted("；只允许打开应用和等待。",set("open","wait"),false);
            restricted("；只允许点击。",set(),false);
            restricted("；不要打开应用。",set("find_app","wait","done"),true);
            run("ceiling_is_immutable",()->reject(UnsupportedOperationException.class,()->NaturalPageReadIntent.TOOL_CEILING.add("click")));
            run("null_is_not_a_request",()->ok(!NaturalPageReadIntent.matches(null),"null classification"));
            run("no_selected_target_is_not_page_fact_eligible",()->{
                TaskAuthorization actual=TaskAuthorization.parse(READ);TaskCompletionGate c=new TaskCompletionGate(TASK,READ,actual);
                ok(!ObservedPageFacts.eligible(c,actual,null),"no implicit app or display created");
            });
        }
        final BackgroundAutoTargetPreferences.Snapshot saved=readFixture(args[1]);
        final String[] autoOwners={READ+"。",READ+"；不要点击和输入。",
            "请帮我打开备忘录，然后读取当前页面显示的一段文字。"};
        for(int i=0;i<autoOwners.length;i++){
            final String owner=autoOwners[i];
            run("saved_qwen_automatic_natural_read_"+i,()->{
                TaskAuthorization original=TaskAuthorization.parse(owner);
                if(!candidate){reject(IllegalArgumentException.class,()->BackgroundAutoTargetResolver.resolve(owner,saved,original));return;}
                BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,saved,original);
                BackgroundAutoTargetPreferences.Entry e=r.choose(null);
                ok(r.matches.size()==1&&NOTES.equals(e.packageName())&&e.choice.profileTarget==null,"same saved personal Notes instance");
                ok(ModelProfile.QWEN35_4B.id.equals(e.modelProfile)&&"npu".equals(e.compute),"actual saved Qwen NPU preference");
                BackgroundAutoTargetResolver.StartSelection start=r.confirm(e,NONCE,RUNTIME,CONFIG);
                BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(owner,start);
                BackgroundSession.Selection selected=new BackgroundSession.Selection(target,false,true);
                TaskAuthorization bound=original.forExecutionSelection(selected);
                TaskCompletionGate completion=new TaskCompletionGate(TASK,owner,bound,selected);
                ok(ObservedPageFacts.eligible(completion,bound,selected),"natural owner reaches existing read result path with 184 resolver");
                ok(TaskCompletionGate.UNKNOWN.equals(completion.contract.kind)&&!completion.verified(null),"automatic admission does not verify business");
                ok(target.effectivePackages.equals(Collections.singleton(NOTES)),"no additional application admitted");
            });
        }
        if(candidate){
            run("unsaved_app_not_discovered",()->ok(BackgroundAutoTargetResolver.resolve(
                "在天气里读取当前页面显示的温度。",saved,TaskAuthorization.parse("在天气里读取当前页面显示的温度。")).matches.isEmpty(),"closed saved target vocabulary"));
            run("automatic_mode_still_required",()->reject(IllegalArgumentException.class,()->BackgroundAutoTargetResolver.resolve(
                READ,saved.withAutomatic(false),TaskAuthorization.parse(READ))));
        }
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("passed",true);result.put("mode",args[0]);
        result.put("cases",cases);result.put("assertions",assertions);result.put("case_names",names);result.put("preserved",preserved);
        result.put("production_classes_exercised",Arrays.asList("TaskAuthorization","BackgroundTaskTarget","BackgroundSession.Selection",
            "BackgroundAutoTargetResolver","TaskCompletionGate","ObservedPageFacts"));
        result.put("phone_operations",0);result.put("model_inference_executed",false);result.put("page_fact_value_verified",false);
        result.put("business_verified",false);result.put("complete_owner_goal_verified",false);
        System.out.println(new JSONObject(result).toString());
    }
    private static void restricted(final String suffix,final Set<String> expected,final boolean eligible)throws Exception{
        run("original_restriction_intersection_"+suffix,()->{
            String owner=READ+suffix;ok(NaturalPageReadIntent.matches(owner),"complete narrowing suffix recognized");
            TaskAuthorization original=TaskAuthorization.parse(owner);ok(original.allowedTools.equals(expected),"original restriction survives intersection");
            BackgroundSession.Selection selected=manual(owner);TaskAuthorization bound=original.forExecutionSelection(selected);
            TaskCompletionGate completion=new TaskCompletionGate(TASK,owner,bound,selected);
            ok(ObservedPageFacts.eligible(completion,bound,selected)==eligible,"done omission still refuses observed result");
            ok(!completion.verified(null),"permission intersection never verifies completion");
        });
    }
    private static BackgroundSession.Selection manual(String owner){
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveExplicitSelection(owner,NOTES,Collections.singleton(NOTES));
        return new BackgroundSession.Selection(target,false,true);
    }
    private static BackgroundAutoTargetPreferences.Snapshot readFixture(String path)throws Exception{
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        f.setFeature("http://xml.org/sax/features/external-general-entities",false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
        NodeList rows=f.newDocumentBuilder().parse(Paths.get(path).toFile()).getDocumentElement().getElementsByTagName("string");
        for(int i=0;i<rows.getLength();i++){
            Element row=(Element)rows.item(i);
            if("settings".equals(row.getAttribute("name")))return BackgroundAutoTargetPreferences.decode(row.getTextContent());
        }
        throw new AssertionError("saved preferences settings absent");
    }
    private static Set<String> set(String... values){return new TreeSet<String>(Arrays.asList(values));}
    private static void run(String name,Checked body)throws Exception{body.run();cases++;names.add(name);}
    private static void ok(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    private static void reject(Class<? extends Throwable> type,Checked body)throws Exception{
        try{body.run();}catch(Throwable error){ok(type.isInstance(error),"wrong rejection: "+error);return;}
        throw new AssertionError("expected "+type.getSimpleName());
    }
}
