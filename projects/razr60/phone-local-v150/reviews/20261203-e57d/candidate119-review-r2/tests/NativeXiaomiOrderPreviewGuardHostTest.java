package org.trillionnium.hepta.local;

import android.net.LocalSocket;
import android.os.SystemClock;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
import static org.trillionnium.hepta.local.DetailScrollHostTest.*;

/** Boundary tests only. Reuses the recorded HOST profile/clock/transport ports.
 * The qualified-page handoff is explicitly injected through test reflection to
 * isolate the real Session/Domain/Attempt/private Guard and receipt consumer.
 * No reflected injection exists in production. This never qualifies a page,
 * supplies Android input, invokes an LLM or proves shopping completion. */
public final class NativeXiaomiOrderPreviewGuardHostTest {
    static final String OWNER="在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
    static int checked;static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
    interface Work{void run()throws Exception;}
    static void ok(boolean v,String reason){checked++;if(!v)throw new AssertionError(reason);}
    static void no(Work work)throws Exception{boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|IOException|ActionDecision.InvalidActionException expected){refused=true;}ok(refused,"original production gate must refuse");}
    static void one(String name,Work work){SystemClock.now=1000000;LocalSocket.reset();int start=checked;Map<String,Object> row=map("name",name);
        try{work.run();row.put("passed",true);}catch(Throwable error){row.put("passed",false);row.put("error",error.toString());error.printStackTrace();}
        row.put("assertions",checked-start);results.add(row);System.out.println((Boolean.TRUE.equals(row.get("passed"))?"PASS ":"FAIL ")+name);}
    static Object get(Object target,String field)throws Exception{Field f=target.getClass().getDeclaredField(field);f.setAccessible(true);return f.get(target);}
    static void set(Object target,String field,Object value)throws Exception{Field f=target.getClass().getDeclaredField(field);f.setAccessible(true);f.set(target,value);}
    static Map<String,Object> scope(H h){NativeAppEvidence.Frame f=h.frame;org.trillionnium.hepta.background.WindowOwnership w=f.profileWindow;
        return map("task_id",f.taskId,"owner_sha256",f.ownerSha,"goal_sha256",h.task.goal.contractSha256,
                "execution_target_sha256",f.targetSha,"authorization_sha256",f.authorizationSha,"selection_sha256",f.selectionSha,
                "installed_set_sha256",h.task.installed.apkSetSha256,"profile_target_sha256",w.targetSha256,
                "user_id",w.userId,"user_serial",w.userSerial,"full_uid",w.fullUid,
                "profile_task_id",w.taskId,"profile_parent_task_id",w.parentTaskId,"profile_task_token_id",w.taskTokenId,
                "background_generation",f.generation,"display_id",f.displayId);}
    static final class Fixture implements AutoCloseable {
        final H h;final Pixels pixels;final NativeXiaomiOrderPreviewProtocol protocol;
        final NativeXiaomiOrderPreviewProtocol.Offer offer;final NativeAppDomain domain;
        final String purpose,targetPath,reference;
        Fixture(String purpose)throws Exception{
            this.purpose=purpose;h=new H(OWNER);
            h.task.bindOrderPreviewLifetime(h.env.session,SystemClock.now+120000,SystemClock.now);
            h.detail();pixels=new Pixels(h);Map<String,Object> chosen=null;
            for(Map<String,Object> row:pixels.raw)if("立即购买".equals(row.get("label"))&&row.get("children") instanceof Number&&((Number)row.get("children")).longValue()==0){
                ok(chosen==null,"one host baseline leaf for synthetic downstream control");chosen=row;}
            ok(chosen!=null,"recorded host detail fixture has the target leaf");targetPath=(String)chosen.get("path");
            ok(Boolean.FALSE.equals(chosen.get("clickable")),"original fixture text leaf has no click authority; the following synthetic handoff is test-only");
            String label=NativeActionSnapshotCheck.PREVIEW_VARIANT.equals(purpose)?"白色":NativeActionSnapshotCheck.PREVIEW_QUANTITY.equals(purpose)?"2":"HOST到确认页";
            boolean edit=NativeActionSnapshotCheck.PREVIEW_QUANTITY.equals(purpose);
            chosen.put("text",label);chosen.put("label",label);chosen.put("description","");chosen.put("editable",edit);
            chosen.put("clickable",!edit);chosen.put("action_click",!edit);chosen.put("class",edit?"android.widget.EditText":"android.widget.TextView");
            chosen.put("input_sha256",edit?hash("2"):null);chosen.put("selected",false);chosen.put("checkable",false);chosen.put("checked",false);
            reference="explicit HOST synthetic full reference "+purpose;chosen.put("ref_signature_sha256",hash(reference));
            pixels.trees.put(targetPath,hash("explicit HOST synthetic retained tree "+purpose));h.observe(pixels);
            NativeAppEvidence.Node node=null;for(NativeAppEvidence.Node n:h.frame.nodes)if(targetPath.equals(n.path)){ok(node==null,"unique retained path");node=n;}
            ok(node!=null,"published synthetic retained node");
            NativeXiaomiOrderPreviewProtocol.Owner owner=new NativeXiaomiOrderPreviewProtocol.Owner(scope(h),"AX3000T","白色",1,"500");
            NativeXiaomiOrderPreviewProtocol.Frame value=new NativeXiaomiOrderPreviewProtocol.Frame(scope(h),h.frame.observationId,h.frame.sourceRecordSha,
                    h.frame.pixelNativeCensus.receiptSha256,MI,h.frame.profileWindow.sha256,h.frame.capturedElapsedMs,h.frame.windowId,h.frame.rotation);
            Map<String,Object> history=map("query_sha256",NativeAppEvidence.fingerprint(get(h.task,"productQueryProof")),
                    "card_detail_sha256",NativeAppEvidence.fingerprint(get(h.task,"productOpenProof")),"selector_effect_sha256",hash("EXPLICIT HOST injected selector receipt; no actual source qualification"));
            protocol=new NativeXiaomiOrderPreviewProtocol(owner,value,history,SystemClock.now+60000,h.env.session.expiresElapsed);
            NativeXiaomiOrderPreviewProtocol.Target target=new NativeXiaomiOrderPreviewProtocol.Target(node.id,node.label,node.path,node.signature,node.editable);
            NativeXiaomiOrderPreviewProtocol.NavigationRoute route=new NativeXiaomiOrderPreviewProtocol.NavigationRoute(hash("HOST-only layout"),hash("HOST-only unqualified navigation"),node.path,node.label);
            NativeXiaomiOrderPreviewProtocol.Sku page=new NativeXiaomiOrderPreviewProtocol.Sku(value,"AX3000T",
                    NativeActionSnapshotCheck.PREVIEW_VARIANT.equals(purpose)?"黑色":"白色",edit?2:1,"CNY","189",hash("HOST-only layout"),
                    NativeActionSnapshotCheck.PREVIEW_VARIANT.equals(purpose)?target:null,edit?target:null,
                    NativeActionSnapshotCheck.PREVIEW_CONFIRM.equals(purpose)?target:null,NativeActionSnapshotCheck.PREVIEW_CONFIRM.equals(purpose)?route:null);
            offer=protocol.inspectSku(page,SystemClock.now);
            Set<String> clicks=edit?Collections.<String>emptySet():Collections.singleton(node.id);
            Map<String,String> edits=edit?Collections.singletonMap(node.id,"1"):Collections.<String,String>emptyMap();
            domain=new NativeAppDomain(h.frame,"product_order_preview_sku",clicks,edits,Collections.singletonMap(node.id,purpose),false,
                    map("EXPLICIT_HOST_SYNTHETIC_PAGE_HANDOFF",true),null,Collections.singletonList("real_page_contract_not_qualified"),null,null,offer);
            // Only the pure boundary test injects the page handoff. All following
            // proposal, reservation, Guard creation and outcome logic is original
            // complete production code from the actual candidate source.
            set(h.task,"orderPreviewProtocol",protocol);set(h.task,"current",domain);
        }
        ActionDecision decision()throws Exception{
            JSONObject j=new JSONObject().put("action",offer.literal==null?"click":"type").put("package",MI)
                    .put("observation_id",h.frame.observationId).put("node_id",offer.target.node).put("node_label",offer.target.label);
            if(offer.literal!=null)j.put("text",offer.literal);return ActionDecision.parse(j.toString(),ActionDecision.IME_ACTION_SCHEMA);
        }
        public void close()throws IOException{h.close();}
    }
    static final class Issued {
        final Fixture f;final ActionDecision action;final String run;final long started;final NativeAppSession.ActionGuard guard;
        Issued(Fixture f)throws Exception{this.f=f;action=f.decision();f.domain.requireCurrent(action);run=id();f.h.auth.check(action,run);started=++SystemClock.now;
            f.h.task.beforeModelAction(++f.h.step,action,run,started);guard=f.h.task.actionGuard(action,run,f.h.frame.observationId,started,started+8000);
            ok(guard!=null,"actual original private Session Guard required for every new purpose");}
        Map<String,Object> returned(boolean claim,boolean seal,AtomicBoolean cancelled)throws Exception{
            if(claim)guard.claim(action,run,++SystemClock.now);
            ActionExecutionState state=new ActionExecutionState(id(),f.h.task.taskId,run,f.h.frame.observationId,f.h.auth.authorization.sha256,
                    f.h.frame.windowId,f.h.frame.displayId,f.h.frame.generation,started,started+8000,()->SystemClock.now);
            SystemClock.now=Math.max(SystemClock.now,started+2);state.enterEffect(false,true);SystemClock.now++;state.effectReturned(true);
            SystemClock.now++;state.drained();SystemClock.now++;state.publish(false,true);
            Map<String,Object> e=new LinkedHashMap<String,Object>(state.evidence());e.put("native_action_guard",guard.evidence());
            if(seal)guard.closeAfterEnteredAwait(e,cancelled);return e;
        }
        void finish(Map<String,Object> receipt)throws Exception{f.h.task.modelActionOutcome(action,run,true,true,false,hash("HOST durable record "+run),++SystemClock.now,receipt);}
        boolean lastFlag(String key){Map<String,Object> record=f.h.journal.get(f.h.journal.size()-1);
            return Boolean.TRUE.equals(obj(obj(obj(record.get("record")).get("attempt")).get("actual_action_receipt")).get(key));}
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("shape, XML fixture directory, explicit host PNG and new output required");
        shape=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));fixtures=Paths.get(args[1]);pngPath=Paths.get(args[2]);
        output=Paths.get(args[3]);Files.createDirectory(output);NativeProfileIdentityHostTest.workspace=output;
        for(String purpose:Arrays.asList(NativeActionSnapshotCheck.PREVIEW_VARIANT,NativeActionSnapshotCheck.PREVIEW_QUANTITY,NativeActionSnapshotCheck.PREVIEW_CONFIRM))
            one("real_session_guard_and_private_return_seal_"+purpose,()->{try(Fixture f=new Fixture(purpose)){
                Issued a=new Issued(f);NativeActionSnapshotCheck.Intent intent=a.guard.intent(f.reference);
                ok(purpose.equals(intent.purpose)&&intent.historySha!=null,"typed purpose and same original offer history");
                ok(NativeActionSnapshotCheck.PREVIEW_QUANTITY.equals(purpose)?"1".equals(intent.productQuery):intent.productQuery==null,"literal input carries no owner free text");
                a.finish(a.returned(true,true,new AtomicBoolean(false)));ok(a.lastFlag("order_preview_effect_and_drain_verified"),"same exact sealed-and-drained effect consumed");
                ok(get(f.h.task,"pending")!=null,"ordinary Session still requires a new actual page after effect");
                no(()->f.h.task.requireModelPlanning());ok(!f.domain.resultReady,"downstream effect is not a completion candidate");
            }});
        one("boolean_only_legacy_success_does_not_advance",()->{try(Fixture f=new Fixture(NativeActionSnapshotCheck.PREVIEW_CONFIRM)){
            Issued a=new Issued(f);f.h.task.modelActionOutcome(a.action,a.run,true,true,false,hash("HOST only booleans"),++SystemClock.now);
            ok(!a.lastFlag("order_preview_effect_and_drain_verified"),"boolean receipt not sufficient");no(()->f.h.task.domain());
        }});
        for(boolean claimed:new boolean[]{false,true})one(claimed?"claimed_without_held_return_seal_refused":"unclaimed_guard_with_return_flags_refused",()->{
            try(Fixture f=new Fixture(NativeActionSnapshotCheck.PREVIEW_CONFIRM)){Issued a=new Issued(f);a.finish(a.returned(claimed,false,new AtomicBoolean(false)));
                ok(!a.lastFlag("order_preview_effect_and_drain_verified"),"private held guard seal required");no(()->f.h.task.domain());}
        });
        one("cancelled_after_seal_refused",()->{try(Fixture f=new Fixture(NativeActionSnapshotCheck.PREVIEW_CONFIRM)){
            Issued a=new Issued(f);AtomicBoolean cancel=new AtomicBoolean(false);Map<String,Object> e=a.returned(true,true,cancel);cancel.set(true);a.finish(e);
            ok(!a.lastFlag("order_preview_effect_and_drain_verified"),"cancelled original private seal unavailable");no(()->f.h.task.domain());
        }});
        for(String key:Arrays.asList("model_run_id","task_id","observation_id","authorization_sha256","background_generation","display_id","window_id",
                "effect_entered","effect_returned","api_accepted","worker_drained","callback_published","callback_authority_current","retired","automatic_redispatch","deadline_elapsed_ms"))
            one("receipt_replacement_"+key,()->{try(Fixture f=new Fixture(NativeActionSnapshotCheck.PREVIEW_CONFIRM)){
                Issued a=new Issued(f);Map<String,Object> e=a.returned(true,true,new AtomicBoolean(false));Object before=e.get(key);
                e.put(key,before instanceof Boolean?!((Boolean)before):before instanceof Number?((Number)before).longValue()+1:id());
                a.finish(e);ok(!a.lastFlag("order_preview_effect_and_drain_verified"),"returned record cannot replace sealed original "+key);no(()->f.h.task.domain());
            }});
        one("repeated_guard_and_action_attempt_refused",()->{try(Fixture f=new Fixture(NativeActionSnapshotCheck.PREVIEW_CONFIRM)){
            Issued a=new Issued(f);a.guard.claim(a.action,a.run,++SystemClock.now);no(()->a.guard.claim(a.action,a.run,++SystemClock.now));
            no(()->f.h.task.beforeModelAction(++f.h.step,a.action,a.run,++SystemClock.now));a.guard.close();no(()->a.guard.requireClaimed());
        }});
        one("retired_before_outcome_cannot_publish_progress",()->{try(Fixture f=new Fixture(NativeActionSnapshotCheck.PREVIEW_CONFIRM)){
            Issued a=new Issued(f);Map<String,Object> e=a.returned(true,true,new AtomicBoolean(false));f.h.task.retire();no(()->a.finish(e));
            ok(f.protocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.RETIRED,"original task retirement closes progress protocol");
        }});
        one("lifetime_cannot_be_rebound_after_original_binding",()->{try(Fixture f=new Fixture(NativeActionSnapshotCheck.PREVIEW_CONFIRM)){
            no(()->f.h.task.bindOrderPreviewLifetime(f.h.env.session,SystemClock.now+900000,SystemClock.now));
        }});
        boolean pass=true;for(Map<String,Object> row:results)pass&=Boolean.TRUE.equals(row.get("passed"));
        JSONObject result=new JSONObject().put("schema","hepta.candidate119.private-order-preview-guard-host.v1").put("all_pass",pass)
                .put("cases",results.size()).put("assertions",checked).put("results",new JSONArray(results)).put("phone_operations",0).put("native_model_inference",false)
                .put("android_runtime",false).put("original_existing_host_ports_reused",true).put("synthetic_page_handoff_reflection_in_test_only",true)
                .put("normal_business_page_transition_connected",false).put("real_page_contract_qualified",false).put("real_service_dispatch_tested",false).put("business_verified",false);
        Files.write(output.resolve("CASES.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("all_pass",pass).put("cases",results.size()).put("assertions",checked).toString());
        if(!pass)throw new AssertionError("private guard boundary regressions failed");
    }
}
