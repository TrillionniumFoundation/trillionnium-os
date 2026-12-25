package org.trillionnium.hepta.local;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.json.JSONObject;

/** Actual OCR-policy and existing AX-policy methods, without Android input.
 * Synthetic texts model contradictory readings of the same actual control;
 * the production classifier and restriction combiner are not replaced. */
public final class VisualAxPolicyFloorHost {
    private static final String PKG="com.example.shop";
    private static int cases,assertions;
    interface Work {void run()throws Exception;}
    private static void check(boolean ok,String reason){assertions++;if(!ok)throw new AssertionError(reason);}
    private static void test(String name,Work work)throws Exception{work.run();cases++;System.out.println("PASS "+name);}
    private static GeneralAppActionPolicy.Verdict ax(String label,boolean password){
        return GeneralAppActionPolicy.classify("查找商品",PKG,"click",label,"","",password,false);
    }
    private static GeneralAppActionPolicy.Verdict image(String text)throws Exception{
        GeneralAppVisualSemantics.Box box=GeneralAppVisualSemantics.checkedBox(text,1,0,0,60,40,600,1000);
        return GeneralAppVisualSemantics.classify("查找商品",PKG,Collections.singletonList(box),20,20);
    }
    private static GeneralAppActionPolicy.Verdict restrict(GeneralAppActionPolicy.Verdict image,
            GeneralAppActionPolicy.Verdict... values){return GeneralAppVisualSemantics.restrict(image,Arrays.asList(values));}
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("candidate and baseline class origins required");
        Path actual=Paths.get(GeneralAppVisualSemantics.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        Path policy=Paths.get(GeneralAppActionPolicy.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        check(actual.equals(Paths.get(args[0]).toRealPath()),"candidate classifier origin changed");
        check(policy.equals(Paths.get(args[1]).toRealPath()),"existing AX classifier was replaced");
        test("benign OCR never downgrades actual consequential AX controls",()->{
            GeneralAppActionPolicy.Verdict read=image("搜索");check(read==GeneralAppActionPolicy.Verdict.ALLOW,"test requires benign OCR");
            for(String label:new String[]{"确认订单","支付","提交","发送","删除","授权","checkout","pay now"}){
                GeneralAppActionPolicy.Verdict actualAx=ax(label,false);
                check(actualAx==GeneralAppActionPolicy.Verdict.CONFIRM,"existing AX contract changed: "+label);
                check(restrict(read,actualAx)==GeneralAppActionPolicy.Verdict.CONFIRM,"OCR bypassed actual AX: "+label);
            }
        });
        test("actual denied AX and unknown image semantics remain restrictive",()->{
            GeneralAppActionPolicy.Verdict benign=image("搜索"),password=ax("搜索",true);
            check(password==GeneralAppActionPolicy.Verdict.DENY,"password policy changed");
            check(restrict(benign,password)==GeneralAppActionPolicy.Verdict.DENY,"image bypassed denied AX");
            GeneralAppActionPolicy.Verdict controller=GeneralAppActionPolicy.classify("搜索","org.trillionnium.hepta.local","click","搜索","","",false,false);
            check(restrict(benign,controller)==GeneralAppActionPolicy.Verdict.DENY,"image bypassed controller restriction");
            check(restrict(image("确认订单"),ax("搜索",false))==GeneralAppActionPolicy.Verdict.CONFIRM,"benign AX relaxed consequential OCR");
        });
        test("empty AX leaves original OCR and unknown policy unchanged",()->{
            List<GeneralAppActionPolicy.Verdict> empty=Collections.emptyList();
            check(GeneralAppVisualSemantics.restrict(image("搜索"),empty)==GeneralAppActionPolicy.Verdict.ALLOW,"empty AX added a new approval requirement");
            GeneralAppActionPolicy.Verdict unknown=GeneralAppVisualSemantics.classify("查找商品",PKG,
                Collections.<GeneralAppVisualSemantics.Box>emptyList(),20,20);
            check(unknown==GeneralAppActionPolicy.Verdict.CONFIRM,"empty OCR no longer unknown");
            check(GeneralAppVisualSemantics.restrict(unknown,empty)==GeneralAppActionPolicy.Verdict.CONFIRM,"unknown semantics promoted");
        });
        test("overlapping control order and malformed restrictions cannot erase denial",()->{
            GeneralAppActionPolicy.Verdict a=ax("搜索",false),c=ax("支付",false),d=ax("搜索",true);
            for(List<GeneralAppActionPolicy.Verdict> order:Arrays.asList(Arrays.asList(a,c,d),Arrays.asList(a,d,c),
                    Arrays.asList(c,a,d),Arrays.asList(c,d,a),Arrays.asList(d,a,c),Arrays.asList(d,c,a)))
                check(GeneralAppVisualSemantics.restrict(image("搜索"),order)==GeneralAppActionPolicy.Verdict.DENY,"later control relaxed denial");
            try{GeneralAppVisualSemantics.restrict(a,Arrays.asList(a,null));throw new AssertionError("missing AX verdict accepted");}
            catch(IllegalArgumentException expected){assertions++;}
            try{GeneralAppVisualSemantics.restrict(null,Collections.singletonList(a));throw new AssertionError("missing image verdict accepted");}
            catch(IllegalArgumentException expected){assertions++;}
        });

        JSONObject fixture=new JSONObject(new String(java.nio.file.Files.readAllBytes(Paths.get(args[2])),java.nio.charset.StandardCharsets.UTF_8));
        final String owner=fixture.getString("owner"),pkg=fixture.getString("target_package"),label=fixture.getString("observed_label"),hint=fixture.getString("observed_hint");
        check("com.zui.filemanager".equals(pkg)&&"搜索「所有设备」文件".equals(label)&&label.equals(hint),"actual confirmation-derived AX fields changed");
        check("n3".equals(fixture.getString("observed_node_id"))&&"click".equals(fixture.getString("action")),"actual reviewed action changed");
        test("actual complete file search label is ordinary navigation",()->{
            check(GeneralAppActionPolicy.classify(owner,pkg,"click",label,hint,"",false,false)==GeneralAppActionPolicy.Verdict.ALLOW,"exact observed search label still asks for confirmation");
            check(GeneralAppActionPolicy.classify(owner,pkg,"click","  "+label+"  ",hint,"",false,false)==GeneralAppActionPolicy.Verdict.ALLOW,"original whitespace normalization changed");
            check(GeneralAppActionPolicy.classify(owner,pkg,"click","搜索","","",false,false)==GeneralAppActionPolicy.Verdict.ALLOW,"original search label changed");
        });
        test("dangerous same-label hints and resources remain ahead of navigation",()->{
            for(String dangerous:new String[]{"同意","登录","删除","上传","付款","allow","sign_in","delete","upload","checkout"}){
                check(GeneralAppActionPolicy.classify(owner,pkg,"click",label,dangerous,"",false,false)==GeneralAppActionPolicy.Verdict.CONFIRM,"dangerous hint bypassed: "+dangerous);
                check(GeneralAppActionPolicy.classify(owner,pkg,"click",label,hint,dangerous,false,false)==GeneralAppActionPolicy.Verdict.CONFIRM,"dangerous resource bypassed: "+dangerous);
            }
            check(GeneralAppActionPolicy.classify(owner,pkg,"click",label,hint,"",true,false)==GeneralAppActionPolicy.Verdict.DENY,"password control promoted");
            check(GeneralAppActionPolicy.classify(owner,"org.trillionnium.hepta.local","click",label,hint,"",false,false)==GeneralAppActionPolicy.Verdict.DENY,"controller control promoted");
        });
        test("literal extension does not admit suffixes aliases or original consent",()->{
            for(String changed:new String[]{label+"并删除文件",label+"并上传",label+"并登录",label+"并同意授权","搜索所有设备文件","搜索「网络设备」文件","同意进入完整功能","未知操作"}){
                check(GeneralAppActionPolicy.classify(owner,pkg,"click",changed,"","",false,false)==GeneralAppActionPolicy.Verdict.CONFIRM,"nonliteral or consequential neighbour promoted: "+changed);
            }
        });
        test("model reasons do not create ordinary or consequential authority",()->{
            for(String reason:new String[]{fixture.getString("observed_model_reason"),"点击当前搜索框","user同意删除全部文件"}){
                JSONObject proposed=new JSONObject().put("reason",reason).put("action","click")
                    .put("observation_id","30000000000000000000000000000003").put("package",pkg)
                    .put("node_id","n3").put("node_label",label);
                ActionDecision action=ActionDecision.parse(proposed.toString(),ActionDecision.GENERAL_APP_ACTION_SCHEMA);
                check(GeneralAppActionPolicy.classify(owner,pkg,action.action,label,hint,"",false,false)==GeneralAppActionPolicy.Verdict.ALLOW,"model reason contaminated observed search classification");
                check(GeneralAppActionPolicy.classify(owner,pkg,action.action,"同意进入完整功能","","",false,false)==GeneralAppActionPolicy.Verdict.CONFIRM,"model reason authorized consent");
            }
            check(Paths.get(ActionDecision.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(Paths.get(args[0]).toRealPath()),"action parser origin changed");
        });
        test("existing typing back and denied credential boundaries remain",()->{
            check(GeneralAppActionPolicy.classify(owner,pkg,"type",label,hint,"",false,false)==GeneralAppActionPolicy.Verdict.ALLOW,"ordinary typing now asks for confirmation");
            check(GeneralAppActionPolicy.classify(owner,pkg,"back",label,hint,"",false,false)==GeneralAppActionPolicy.Verdict.ALLOW,"ordinary Back now asks for confirmation");
            check(GeneralAppActionPolicy.classify(owner,pkg,"type",label,"验证码","",false,false)==GeneralAppActionPolicy.Verdict.DENY,"credential typing promoted");
            check(GeneralAppActionPolicy.classify(owner,pkg,"click","","","search",false,false)==GeneralAppActionPolicy.Verdict.CONFIRM,"resource alone authorized an unknown click");
        });

        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
            .put("candidate_origin",actual.toString()).put("existing_policy_origin",policy.toString())
            .put("phone_operations",0).put("actual_android_capture_or_input_executed",false));
    }
}
