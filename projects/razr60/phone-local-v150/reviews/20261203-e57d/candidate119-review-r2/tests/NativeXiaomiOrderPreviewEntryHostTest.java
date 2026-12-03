package org.trillionnium.hepta.local;

import android.net.LocalSocket;
import android.os.SystemClock;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import static org.trillionnium.hepta.local.DetailScrollHostTest.*;

/** Ordinary Session entry through the existing query/card/detail/selector
 * factories and original private Guard; no reflected page/protocol injection.
 * Existing HOST profile/clock/transport ports and synthetic pixels are explicit.
 * This does not qualify the real SKU or confirmation semantics or perform UI. */
public final class NativeXiaomiOrderPreviewEntryHostTest {
    static final String OWNER="在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
    static int assertions;
    static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
    interface Work{void run()throws Exception;}
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void no(Work work)throws Exception{boolean refused=false;try{work.run();}
        catch(IllegalArgumentException|IllegalStateException|IOException|ActionDecision.InvalidActionException expected){refused=true;}
        yes(refused,"original production gate must refuse");}
    static void test(String name,Work work){SystemClock.now=1000000;LocalSocket.reset();Map<String,Object> row=map("name",name);int start=assertions;
        try{work.run();row.put("passed",true);}catch(Throwable failure){row.put("passed",false);row.put("error",failure.toString());failure.printStackTrace();}
        row.put("assertions",assertions-start);results.add(row);}
    static void bind(H h)throws Exception{h.task.bindOrderPreviewLifetime(h.env.session,SystemClock.now+120000,SystemClock.now);}
    static List<Map<String,Object>> entries(H h){List<Map<String,Object>> values=new ArrayList<Map<String,Object>>();
        for(Map<String,Object> row:h.journal)if("native-order-preview-entry.json".equals(row.get("name")))values.add(obj(row.get("record")));return values;}
    static PreviewNavigationHostTest.Issued selector(H h)throws Exception{
        PreviewNavigationHostTest.afterOriginalVisible(h);PreviewNavigationHostTest.Issued action=new PreviewNavigationHostTest.Issued(h);
        yes(!action.offer.scroll()&&action.guard!=null,"actual selector click and original private Guard");return action;}
    static void observeAfter(H h,PreviewNavigationHostTest.Issued action,boolean seal)throws Exception{
        action.finish(action.returned(seal),true,true,false);h.observe(new Pixels(h));}
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("original shape/XML/HOST PNG and new output required");
        shape=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));fixtures=Paths.get(args[1]);pngPath=Paths.get(args[2]);
        output=Paths.get(args[3]);Files.createDirectory(output);NativeProfileIdentityHostTest.workspace=output;
        test("ordinary_owner_original_model_selector_enters_once_without_semantic_authority",()->{try(H h=new H(OWNER)){
            long deadline=SystemClock.now+120000;bind(h);PreviewNavigationHostTest.Issued action=selector(h);observeAfter(h,action,true);
            List<Map<String,Object>> rows=entries(h);yes(rows.size()==1,"one create-only ordinary entry");Map<String,Object> e=rows.get(0);
            yes("hepta.native-xiaomi-order-preview-entry.v1".equals(e.get("schema")),"typed ordinary entry");
            yes(Long.valueOf(deadline).equals(e.get("original_task_deadline_elapsed_ms"))&&Long.valueOf(h.env.session.expiresElapsed).equals(e.get("original_lease_deadline_elapsed_ms")),"original budgets copied exactly");
            Map<String,Object> f=obj(e.get("current_frame")),scope=obj(e.get("original_scope"));
            yes(h.frame.observationId.equals(f.get("observation_id"))&&h.frame.sourceRecordSha.equals(f.get("phone_observation_record_sha256")),"exact current published frame");
            yes(h.frame.profileWindow.taskTokenId.equals(scope.get("profile_task_token_id"))&&Integer.valueOf(10).equals(scope.get("user_id")),"same selected owned leaf");
            for(String field:Arrays.asList("sku_page_semantics_verified","next_action_authorized","order_submission_authorized","payment_authorized","business_verified"))yes(Boolean.FALSE.equals(e.get(field)),field+" remains false");
            NativeAppDomain d=h.task.domain();yes(d.preview==null&&d.orderPreview==null&&!d.resultReady&&d.clickIds.isEmpty()&&d.editValues.isEmpty(),"unknown actual destination remains closed");
            yes(d.toolMask(h.task.goal.toolCeiling).equals(Collections.singleton("done")),"only actual partial/failure completion available");
            no(()->d.requireCurrent(h.decision("done",null,null,"success")));
            no(()->d.requireCurrent(h.decision("click",h.frame.nodes.get(0).id,null,null)));
            h.task.observed(h.frame);yes(entries(h).size()==1,"same original frame cannot recreate entry");
            yes(NativeOrderPreviewManual.recognize(h.task.goal)==null,"ordinary owner never becomes manual fixture");
        }});
        test("diagnostic_selector_owner_does_not_create_business_entry",()->{try(H h=new H()){
            PreviewNavigationHostTest.Issued action=selector(h);observeAfter(h,action,true);yes(entries(h).isEmpty(),"manual diagnostic retains its scope");
            yes(h.task.previewSkuPageCaptured(h.frame.observationId)&&!h.task.domain().resultReady,"original capture-only outcome preserved");
        }});
        test("no_original_controller_lifetime_no_ordinary_entry",()->{try(H h=new H(OWNER)){
            PreviewNavigationHostTest.Issued action=selector(h);action.finish(action.returned(true),true,true,false);
            no(()->h.observe(new Pixels(h)));yes(entries(h).isEmpty(),"no substituted task deadline");
        }});
        test("unsealed_selector_callback_cannot_create_entry",()->{try(H h=new H(OWNER)){
            bind(h);PreviewNavigationHostTest.Issued action=selector(h);action.finish(action.returned(false),true,true,false);
            no(()->h.observe(new Pixels(h)));yes(entries(h).isEmpty(),"JSON flags cannot replace held Guard seal");
        }});
        test("changed_selector_model_identity_cannot_create_entry",()->{try(H h=new H(OWNER)){
            bind(h);PreviewNavigationHostTest.Issued action=selector(h);Map<String,Object> receipt=action.returned(true);receipt.put("model_run_id",id());
            action.finish(receipt,true,true,false);no(()->h.observe(new Pixels(h)));yes(entries(h).isEmpty(),"original model run exact");
        }});
        test("new_unqualified_page_cannot_restart_original_entry",()->{try(H h=new H(OWNER)){
            bind(h);PreviewNavigationHostTest.Issued action=selector(h);observeAfter(h,action,true);
            no(()->h.observe(new Pixels(h)));yes(entries(h).size()==1,"unqualified later page cannot replace original entry");
        }});
        test("task_retirement_prevents_entry_publication",()->{try(H h=new H(OWNER)){
            bind(h);PreviewNavigationHostTest.Issued action=selector(h);action.finish(action.returned(true),true,true,false);h.task.retire();
            no(()->h.observe(new Pixels(h)));yes(entries(h).isEmpty(),"retired owner cannot start protocol");
        }});
        test("original_task_deadline_cannot_be_extended_for_entry",()->{try(H h=new H(OWNER)){
            h.task.bindOrderPreviewLifetime(h.env.session,SystemClock.now+1,SystemClock.now);PreviewNavigationHostTest.Issued action=selector(h);
            action.finish(action.returned(true),true,true,false);no(()->h.observe(new Pixels(h)));yes(entries(h).isEmpty(),"spent original task budget stays expired");
        }});
        test("entry_needs_original_query_and_card_detail_history",()->{try(H h=new H(OWNER)){
            bind(h);h.route();Pixels p=new Pixels(h);PreviewNavigationHostTest.visible(p);h.observe(p);
            yes(h.task.domain().preview==null&&entries(h).isEmpty(),"unproved detail cannot enter selector or business protocol");
        }});
        boolean pass=true;for(Map<String,Object> row:results)pass&=Boolean.TRUE.equals(row.get("passed"));
        JSONObject result=new JSONObject().put("schema","hepta.candidate119.order-preview-entry-host.v1").put("all_pass",pass)
                .put("cases",results.size()).put("assertions",assertions).put("results",new JSONArray(results))
                .put("phone_operations",0).put("model_inference",false).put("business_verified",false).put("real_page_contract_qualified",false)
                .put("ordinary_entry_connected",true).put("normal_sku_page_transition_connected",false)
                .put("reflected_page_or_protocol_injection",false).put("original_existing_host_ports_reused",true).put("android_runtime",false);
        Files.write(output.resolve("CASES.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(result.toString());if(!pass)throw new AssertionError("ordinary entry regressions failed");
    }
}
