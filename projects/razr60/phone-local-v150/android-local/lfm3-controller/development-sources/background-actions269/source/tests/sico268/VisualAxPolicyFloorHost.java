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
        if(args.length!=2)throw new IllegalArgumentException("candidate and baseline class origins required");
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
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
            .put("candidate_origin",actual.toString()).put("existing_policy_origin",policy.toString())
            .put("phone_operations",0).put("actual_android_capture_or_input_executed",false));
    }
}
