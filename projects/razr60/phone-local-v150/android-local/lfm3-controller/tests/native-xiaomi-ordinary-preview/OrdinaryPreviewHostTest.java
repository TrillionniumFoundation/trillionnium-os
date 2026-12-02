package org.trillionnium.hepta.local;

import android.net.LocalSocket;
import android.os.SystemClock;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import static org.trillionnium.hepta.local.DetailScrollHostTest.*;

/** The normal complete OWNER uses the actual Session/Domain/Attempt/Guard path.
 * Device IO, model proposals and pixel companions are explicit host fixtures.
 * This does not recognize a SKU panel, a quantity or an order confirmation. */
public final class OrdinaryPreviewHostTest {
    static final String NORMAL="在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
    static int checks;
    static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
    interface Work {void run()throws Exception;}
    static void ok(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
    static void refuses(Work w)throws Exception{
        boolean refused=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|java.io.IOException|ActionDecision.InvalidActionException e){refused=true;}
        ok(refused,"original production must reject");
    }
    static void test(String name,Work w){
        SystemClock.now=1000000;LocalSocket.reset();int n=checks;Map<String,Object> result=map("name",name);
        try{w.run();result.put("passed",true);}catch(Throwable e){result.put("passed",false);result.put("error",e.toString());e.printStackTrace();}
        result.put("assertions",checks-n);results.add(result);System.out.println((Boolean.TRUE.equals(result.get("passed"))?"PASS ":"FAIL ")+name);
    }
    static void untouched(H h){
        ok(NativeOrderPreviewManual.recognize(h.task.goal)==null,"ordinary owner never recognized as a manual request");
        ok(!h.task.manualFixtureDetailReady(h.frame.observationId),"ordinary owner never intercepted by ManualFixture");
        ok(!h.task.domain().resultReady,"navigation is not business completion");
    }
    public static void main(String[] args)throws Exception{
        shape=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        fixtures=Paths.get(args[1]);pngPath=Paths.get(args[2]);output=Paths.get(args[3]);Files.createDirectories(output);
        NativeProfileIdentityHostTest.workspace=output;
        test("complete_literal_normal_owner_retains_budget_and_no_submission",()->{
            for(String owner:Arrays.asList(NORMAL,NORMAL.replace("（白色）","（标准版）"),NORMAL.replace("（白色）",""),NORMAL.replace("500元","100元"))){
                NativeAppGoal g=NativeAppGoal.parse(owner,MI);ok(g!=null&&NativeXiaomiDetailScroll.ownerRequested(g),"complete bounded preview recognized");
                g.requireBinding(owner,MI);ok(g.immutableOwner.equals(owner)&&g.orderPreview.quantity==1,"original literal and quantity retained");
                ok(g.toolCeiling.equals(new TreeSet<String>(Arrays.asList("open","click","type","scroll","back","wait","done"))),"same original observed-tool ceiling");
                ok(!g.toolCeiling.contains("submit")&&NativeOrderPreviewManual.recognize(g)==null,"no submission or manual authority");
            }
        });
        test("incomplete_unsupported_or_payment_owner_does_not_gain_navigation",()->{
            for(String owner:Arrays.asList(NORMAL.replace("1件","2件"),NORMAL.replace("AX3000T","AX6000"),
                    NORMAL.replace("不提交订单，不支付。",""),NORMAL+"并支付。",NORMAL.replace("预算不超过500元，",""))){
                ok(NativeAppGoal.parse(owner,MI)==null,"no partial parse or inferred transaction authority");
            }
            NativeAppGoal price=NativeAppGoal.parse("在小米商城查询小米路由器AX3000T的价格",MI);
            ok(price!=null&&!NativeXiaomiDetailScroll.ownerRequested(price),"plain price owner not converted to preview");
            ok(NativeAppGoal.parse(NORMAL,NativeAppGoal.CTRIP_PACKAGE)==null,"same explicit package required");
        });
        test("later_manual_purposes_remain_unbound",()->{
            for(String purpose:Arrays.asList("preview_select_requested_variant","preview_open_confirmation")){
                NativeAppGoal goal=NativeAppGoal.parse("测试采集订单预览["+purpose+"]："+NORMAL,MI);
                ok(goal!=null&&!NativeXiaomiDetailScroll.ownerRequested(goal),"later manual page route gains no scroll");
                ok(!goal.toolCeiling.contains("scroll")&&!goal.toolCeiling.contains("submit"),"later purpose ceiling unchanged");
            }
        });
        test("normal_detail_offers_original_model_scroll_without_manual_capture",()->{
            try(H h=new H(NORMAL)){h.detail();untouched(h);
                ok(h.task.domain().detailScroll!=null&&h.task.domain().preview==null,"original hidden selected row requires initial disclosure");
                ok(h.task.domain().toolMask(h.task.goal.toolCeiling).equals(new TreeSet<String>(Arrays.asList("scroll","done"))),"only actual scroll or incomplete done");
                h.task.domain().requireCurrent(h.decision("done",null,null,"partial"));
                refuses(()->h.task.domain().requireCurrent(h.decision("done",null,null,"success")));
            }
        });
        test("normal_original_scroll_two_model_continuations_selector_fresh_page",()->{
            try(H h=new H(NORMAL)){
                PreviewNavigationHostTest.afterOriginal(h,2850);untouched(h);
                for(int i=0;i<2;i++){
                    PreviewNavigationHostTest.Issued issued=new PreviewNavigationHostTest.Issued(h);
                    ok(issued.offer.scroll(),"each additional scroll is an actual model-domain choice");
                    issued.finish(issued.returned(true),true,true,false);
                    Pixels next=new Pixels(h);
                    if(i==0)PreviewNavigationHostTest.hidden(next,2800);else PreviewNavigationHostTest.visible(next);
                    h.observe(next);untouched(h);
                }
                ok(h.task.domain().preview!=null&&!h.task.domain().preview.scroll(),"only now is the visible selected entry available");
                ok(h.task.domain().clickIds.size()==1&&h.task.domain().toolMask(h.task.goal.toolCeiling).equals(new TreeSet<String>(Arrays.asList("click","done"))),"no buy/cart/checkout action");
                PreviewNavigationHostTest.Issued entry=new PreviewNavigationHostTest.Issued(h);
                ok(entry.guard!=null,"actual private model Attempt Guard retained");
                entry.finish(entry.returned(true),true,true,false);
                h.observe(new Pixels(h));untouched(h);
                ok(h.task.previewSkuPageCaptured(h.frame.observationId),"same task fresh destination observed after drained real fixture effect");
                NativeAppDomain d=h.task.domain();
                ok(NativeXiaomiPreviewNavigation.CAPTURE_PHASE.equals(d.phase),"unknown destination remains explicit");
                ok(d.clickIds.isEmpty()&&d.editValues.isEmpty()&&!d.backAllowed,"unknown SKU/quantity/confirmation gets no input");
                ok(d.toolMask(h.task.goal.toolCeiling).equals(Collections.singleton("done")),"only incomplete termination");
                d.requireCurrent(h.decision("done",null,null,"partial"));
                refuses(()->d.requireCurrent(h.decision("done",null,null,"success")));
                Map<String,Object> proof=h.task.previewSkuCaptureEvidence(h.frame.observationId);
                Files.write(output.resolve("SYNTHETIC-NORMAL-SELECTOR-CHAIN.json"),(new JSONObject(proof).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
            }
        });
        test("normal_no_progress_does_not_repeat_scroll_or_enter_manual_capture",()->{
            try(H h=new H(NORMAL)){
                h.detail();Attempt a=h.issueScroll("down");a.finish(a.execution(),true,true,false);h.observe(new Pixels(h));untouched(h);
                ok(h.task.domain().preview==null&&h.task.domain().detailScroll==null,"motionless scroll does not authorize another");
                ok(!h.task.domain().toolMask(h.task.goal.toolCeiling).contains("scroll"),"no automatic replay");
            }
        });
        test("normal_third_additional_scroll_refused",()->{
            try(H h=new H(NORMAL)){
                PreviewNavigationHostTest.afterOriginal(h,2850);
                for(int top:new int[]{2800,2750}){
                    PreviewNavigationHostTest.Issued a=new PreviewNavigationHostTest.Issued(h);a.finish(a.returned(true),true,true,false);
                    Pixels p=new Pixels(h);PreviewNavigationHostTest.hidden(p,top);h.observe(p);
                }
                untouched(h);ok(h.task.domain().preview==null,"unchanged two-additional limit");
                ok(!h.task.domain().toolMask(h.task.goal.toolCeiling).contains("scroll"),"third model scroll cannot be offered");
            }
        });
        test("normal_old_pre_selector_frame_cannot_be_destination",()->{
            try(H h=new H(NORMAL)){
                PreviewNavigationHostTest.afterOriginalVisible(h);
                NativeAppEvidence.Frame old=h.frame;PreviewNavigationHostTest.Issued e=new PreviewNavigationHostTest.Issued(h);
                e.finish(e.returned(true),true,true,false);
                NativeAppDomain prior=h.task.domain();h.task.observed(old);
                ok(h.task.domain()==prior&&!h.task.previewSkuPageCaptured(old.observationId),"idempotent old graph does not advance the pending transition");
                refuses(()->new PreviewNavigationHostTest.Issued(h));
            }
        });
        test("manual_detail_owner_preserves_separate_capture_behavior",()->{
            try(H h=new H()){
                h.detail();Attempt a=h.issueScroll("down");a.finish(a.execution(),true,true,false);h.observe(new Pixels(h));
                ok(NativeOrderPreviewManual.recognize(h.task.goal)!=null&&h.task.manualFixtureDetailReady(h.frame.observationId),"original explicit manual partial path preserved");
                ok(!h.task.domain().resultReady,"manual capture still not business success");
            }
        });
        boolean passed=true;for(Map<String,Object> r:results)passed&=Boolean.TRUE.equals(r.get("passed"));
        Map<String,Object> result=map("schema","hepta.xiaomi-ordinary-preview.host.v1","all_pass",passed,"cases",results,"assertions",checks,
            "actual_session_domain_guard_executed",true,"synthetic_model_and_android_io",true,"synthetic_pixel_companion",true,
            "phone_operations",0,"native_inference",false,"sku_panel_semantics_verified",false,"quantity_verified",false,
            "confirmation_page_verified",false,"order_submitted",false,"payment_attempted",false,"business_verified",false);
        Files.write(output.resolve("RESULT.json"),(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        if(!passed)System.exit(1);
    }
}
