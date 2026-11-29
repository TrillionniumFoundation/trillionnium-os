package org.trillionnium.hepta.local;

import android.net.LocalSocket;
import android.os.SystemClock;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
import static org.trillionnium.hepta.local.DetailScrollHostTest.*;

/** Actual recorded AX refusal + explicitly synthetic model/PNG/lifecycle continuation.
 * The real Session/Domain/Guard/ActionExecutionState/Pixel producer run here.
 * This is not phone execution, native inference, SKU semantics or an order proof. */
@SuppressWarnings("unchecked")
public final class PreviewNavigationHostTest {
    static int checked;
    static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
    static Path out;
    interface Work {void run()throws Exception;}
    interface Change {void apply(Pixels p)throws Exception;}
    static void ok(boolean v,String why){checked++;if(!v)throw new AssertionError(why);}
    static void refuses(Work w)throws Exception{
        boolean no=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|IOException|ActionDecision.InvalidActionException expected){no=true;}
        ok(no,"original production boundary must refuse");
    }
    static void one(String name,Work w){
        SystemClock.now=1000000;LocalSocket.reset();int before=checked;
        Map<String,Object> r=map("name",name);
        try{w.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false);r.put("error",e.toString());e.printStackTrace();}
        r.put("assertions",checked-before);results.add(r);System.out.println((Boolean.TRUE.equals(r.get("passed"))?"PASS ":"FAIL ")+name);
    }
    static void hidden(Pixels p,int top){
        for(String path:Arrays.asList("0/0/15","0/0/16","0/0/16/0","0/0/16/1")){
            Map<String,Object> r=p.row(path);List<?> b=(List<?>)r.get("bounds");
            r.put("bounds",Arrays.asList(b.get(0),top,b.get(2),2693));r.put("visible",false);r.put("label",null);r.put("ref_signature_sha256",null);
        }
    }
    static void visible(Pixels p){
        int i=900;
        for(String path:Arrays.asList("0/0/15","0/0/16","0/0/16/0","0/0/16/1")){
            Map<String,Object> r=p.row(path);List<?> b=(List<?>)r.get("bounds");
            r.put("bounds",Arrays.asList(b.get(0),2300,b.get(2),2350));r.put("visible",true);
            String label="0/0/16".equals(path)?"Xiaomi路由器AX3000T X1":((String)r.get("text")).trim();
            r.put("label",ObservedTargetLabels.project(label));r.put("ref_signature_sha256",hash("0/0/16".equals(path)?"visible_full_reference":"host full ref "+path));
            p.ids.put(path,"n"+i++);p.trees.put(path,hash("host app tree "+path));
        }
    }
    static Pixels afterOriginal(H h,int top)throws Exception{
        h.detail();Attempt a=h.issueScroll("down");a.finish(a.execution(),true,true,false);
        Pixels p=new Pixels(h);hidden(p,top);h.observe(p);return p;
    }
    static Pixels afterOriginalVisible(H h)throws Exception{
        h.detail();Attempt a=h.issueScroll("down");a.finish(a.execution(),true,true,false);
        Pixels p=new Pixels(h);visible(p);h.observe(p);return p;
    }
    static final class Issued {
        final H h;final NativeXiaomiPreviewNavigation.Offer offer;final ActionDecision action;
        final String run;final long began;final NativeAppSession.ActionGuard guard;
        Issued(H h)throws Exception{
            this.h=h;offer=h.task.domain().preview;ok(offer!=null,"actual model domain offers continuation");
            action=h.decision(offer.scroll()?"scroll":"click",offer.node.id,offer.scroll()?"down":null,null);
            h.task.domain().requireCurrent(action);run=id();h.auth.check(action,run);began=++SystemClock.now;
            h.task.beforeModelAction(++h.step,action,run,began);
            guard=h.task.actionGuard(action,run,h.frame.observationId,began,began+8000);
            ok(offer.scroll()?guard==null:guard!=null,"click requires private Attempt Guard; scroll uses original full-tree route");
        }
        Map<String,Object> returned(boolean seal)throws Exception{
            if(guard!=null)guard.claim(action,run,++SystemClock.now);
            ActionExecutionState state=new ActionExecutionState(id(),h.task.taskId,run,h.frame.observationId,h.auth.authorization.sha256,
                    h.frame.windowId,h.frame.displayId,h.frame.generation,began,began+8000,()->SystemClock.now);
            SystemClock.now=began+2;state.enterEffect(false,true);SystemClock.now++;state.effectReturned(true);
            SystemClock.now++;state.drained();SystemClock.now++;state.publish(false,true);
            Map<String,Object> e=new LinkedHashMap<String,Object>(state.evidence());
            if(guard!=null){e.put("native_action_guard",guard.evidence());
                if(seal)guard.closeAfterEnteredAwait(e,new AtomicBoolean(false));}
            return e;
        }
        long finish(Map<String,Object> e,boolean accepted,boolean dispatched,boolean stale)throws Exception{
            long at=++SystemClock.now;h.task.modelActionOutcome(action,run,accepted,dispatched,stale,hash("host durable selector receipt "+run),at,e);return at;
        }
    }
    static NativeActionSnapshotCheck.Snapshot snapshot(Pixels p)throws Exception{
        if(p.companion==null)p.seal();
        Field field=PixelNativeCensusEvidence.class.getDeclaredField("snapshot");field.setAccessible(true);
        return (NativeActionSnapshotCheck.Snapshot)field.get(p.companion);
    }
    static NativeActionSnapshotCheck.Snapshot fresh(NativeActionSnapshotCheck.Snapshot before,long at,String changed)throws Exception{
        Map<String,Object> env=new LinkedHashMap<String,Object>(before.env);env.put("captured_elapsed_ms",at);
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(NativeActionSnapshotCheck.Node n:before.nodes.values()){
            Map<String,Object> row=new LinkedHashMap<String,Object>(n.v);
            if(n.path.equals(changed))row.put("text",row.get("text")+" changed");
            nodes.add(new NativeActionSnapshotCheck.Node(row));
        }
        return new NativeActionSnapshotCheck.Snapshot(env,nodes);
    }
    static NativeXiaomiPreviewNavigation.Offer offer(H h,Pixels p,NativeAppEvidence.Frame previous,int remaining,boolean scroll)throws Exception{
        return NativeXiaomiPreviewNavigation.offer(h.task.goal,h.task.installed,p.frame(),
                map("query_sha256",hash("host query"),"card_detail_sha256",hash("host card")),previous,remaining,scroll);
    }
    static NativeAppEvidence.Frame withRecord(NativeAppEvidence.Frame f,String record){
        return new NativeAppEvidence.Frame(f.taskId,f.ownerSha,f.targetSha,f.authorizationSha,f.selectionSha,f.observationId,f.packageName,
                f.generation,f.treeSha,f.stateSha,f.screenshotSha,record,f.completionFrameSha,f.displayId,f.windowId,f.rotation,
                f.width,f.height,f.left,f.top,f.right,f.bottom,f.capturedElapsedMs,f.nodesTruncated,f.collectionComplete,
                f.nodes,f.windowType,f.metadataObserved,f.profileWindow,f.capture,f.pixelNativeCensus);
    }

    public static void main(String[] args)throws Exception{
        shape=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));fixtures=Paths.get(args[1]);pngPath=Paths.get(args[2]);
        out=Paths.get(args[3]);Files.createDirectories(out);output=out;NativeProfileIdentityHostTest.workspace=out;
        one("actual_old_ax_hidden_selected_rows_remain_unusable",()->{
            byte[] bytes=Files.readAllBytes(Paths.get(args[4]));
            ok(NativeOrderPreviewManual.sha256(bytes).equals("c93acaaecf09c8b5e2c6dacdaff6db5b7ba0f4249699acafe5bb0f4c905177ce"),"full original AX bytes");
            JSONObject root=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
            for(String side:Arrays.asList("first","second")){
                List<Object> raw=root.getJSONObject(side).getJSONArray("nodes").toList();
                Map<String,NativeActionSnapshotCheck.Node> rows=new TreeMap<String,NativeActionSnapshotCheck.Node>();
                for(Object v:raw){NativeActionSnapshotCheck.Node n=new NativeActionSnapshotCheck.Node((Map<String,Object>)v);rows.put(n.path,n);}
                ok(rows.size()==104,"both original complete 104-node censuses");
                ok(NativeXiaomiPreviewNavigation.visibleEntry(rows)==null,"actual hidden selector never becomes a click");
                for(String path:Arrays.asList("0/0/15","0/0/16","0/0/16/0","0/0/16/1")){
                    NativeActionSnapshotCheck.Node n=rows.get(path);ok(!n.visible()&&!n.click()&&n.label==null&&n.v.get("ref_signature_sha256")==null,"original hidden/inverted row preserved");
                }
            }
        });
        one("ordinary_public_owner_uses_distinct_authorized_navigation",()->{
            String owner="在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
            try(H h=new H(owner)){
                NativeAppGoal goal=h.task.goal;
                ok(goal!=null&&owner.equals(goal.immutableOwner)
                        &&"complete_literal_one_unit_budgeted_order_preview.v1".equals(goal.recognition)
                        &&goal.publicPreviewNavigation!=null
                        &&h.env.session.selection.publicPreviewNavigation()==goal.publicPreviewNavigation,
                        "same complete public OWNER and actual selected capability");
                ok(h.auth.requireNativePreviewNavigation(h.env.session.selection,goal)==goal.publicPreviewNavigation
                        &&h.auth.authorization.allows("click")&&h.auth.authorization.allows("scroll")
                        &&!h.auth.authorization.allows("submit")&&!h.auth.authorization.allows("home"),
                        "same bound Gate permits only the selected read-navigation scope");
                afterOriginalVisible(h);
                NativeAppDomain domain=h.task.domain();NativeXiaomiPreviewNavigation.Offer navigation=domain.preview;
                ok(navigation!=null&&!navigation.scroll()&&navigation.before==h.frame
                        &&NativeXiaomiPreviewNavigation.OPEN.equals(navigation.purpose)
                        &&domain.clickIds.equals(Collections.singleton(navigation.node.id))
                        &&domain.editValues.isEmpty()&&!domain.backAllowed,
                        "actual query/card/current visible-node domain produces one public offer");
                domain.requireCurrent(h.decision("click",navigation.node.id,null,null));
                ok(NativeOrderPreviewManual.recognize(goal)==null
                        &&!h.task.manualFixtureDetailReady(h.frame.observationId),
                        "public observation never impersonates a manual fixture");
                ok(!domain.resultReady&&domain.resultRecord()==null
                        &&domain.doneStatuses().equals(new TreeSet<String>(Arrays.asList("failure","partial"))),
                        "navigation cannot complete an unverified order");
                Map<String,Object> facts=goal.publicPreviewNavigation.evidence();
                ok(Boolean.FALSE.equals(facts.get("selected_variant_verified"))
                        &&Boolean.FALSE.equals(facts.get("quantity_verified"))
                        &&Boolean.FALSE.equals(facts.get("confirmation_page_verified"))
                        &&Boolean.FALSE.equals(facts.get("order_submission_authorized"))
                        &&Boolean.FALSE.equals(facts.get("payment_authorized"))
                        &&Boolean.FALSE.equals(facts.get("business_success")),
                        "public capability facts grant no SKU, quantity, confirmation, purchase or payment result");
                Map<String,Object> offered=navigation.evidence();
                ok(Boolean.FALSE.equals(offered.get("selected_variant_verified"))
                        &&Boolean.FALSE.equals(offered.get("quantity_verified"))
                        &&Boolean.FALSE.equals(offered.get("confirmation_page_verified"))
                        &&Boolean.FALSE.equals(offered.get("order_submission_authorized"))
                        &&Boolean.FALSE.equals(offered.get("payment_authorized"))
                        &&Boolean.FALSE.equals(offered.get("grants_service_dispatch"))
                        &&Boolean.TRUE.equals(offered.get("model_choice_required")),
                        "the offer still needs an original model proposal and service validation");
                refuses(()->domain.requireCurrent(h.decision("done",null,null,"success")));
            }
        });
        one("no_progress_after_original_scroll_keeps_old_partial",()->{
            try(H h=new H()){h.detail();Attempt a=h.issueScroll("down");a.finish(a.execution(),true,true,false);h.observe(new Pixels(h));
                ok(h.task.domain().preview==null,"unchanged hidden top cannot grant another scroll");
                ok(h.task.manualFixtureDetailReady(h.frame.observationId),"original one-scroll incomplete capture preserved");}
        });
        one("two_additional_model_scrolls_are_bounded_and_spent",()->{
            try(H h=new H()){afterOriginal(h,2850);
                for(int top:new int[]{2800,2750}){Issued a=new Issued(h);ok(a.offer.scroll(),"only observed disclosure");a.finish(a.returned(true),true,true,false);
                    Pixels next=new Pixels(h);hidden(next,top);h.observe(next);}
                ok(h.task.domain().preview==null,"third additional scroll not offered");
                ok(h.task.manualFixtureDetailReady(h.frame.observationId),"last fresh partial capture allowed");
                ok(!h.task.domain().resultReady,"bounded scrolling never completes order");}
        });
        one("model_scroll_then_current_visible_selector_and_fresh_capture",()->{
            try(H h=new H()){afterOriginal(h,2850);Issued scroll=new Issued(h);scroll.finish(scroll.returned(true),true,true,false);
                Pixels visible=new Pixels(h);visible(visible);h.observe(visible);
                NativeAppDomain domain=h.task.domain();ok(domain.preview!=null&&!domain.preview.scroll(),"fresh visible selector now model-selectable");
                ok(domain.clickIds.size()==1&&domain.toolMask(h.task.goal.toolCeiling).equals(new TreeSet<String>(Arrays.asList("click","done"))),"only one selector click and incomplete done");
                ok(!h.task.manualFixtureDetailReady(h.frame.observationId),"live model choice not intercepted by manual Request");
                Issued entry=new Issued(h);NativeActionSnapshotCheck.Snapshot old=snapshot(visible);
                Map<String,Object> compared=NativeActionSnapshotCheck.compare(entry.guard.intent("visible_full_reference"),old,fresh(old,entry.began,null),entry.began);
                ok(Boolean.FALSE.equals(compared.get("grants_dispatch")),"pure comparison is not dispatch authority");
                entry.finish(entry.returned(true),true,true,false);
                Pixels destination=new Pixels(h);h.observe(destination);
                ok(h.task.previewSkuPageCaptured(h.frame.observationId),"actual same-owned-window post-effect frame retained");
                ok(h.task.manualFixtureDetailReady(h.frame.observationId),"only after actual model effect enters capture");
                ok(h.task.domain().clickIds.isEmpty()&&h.task.domain().scrolls(Collections.<String,ObservedScrollActions>emptyMap()).isEmpty(),"unknown page grants no action");
                h.task.domain().requireCurrent(h.decision("done",null,null,"partial"));refuses(()->h.task.domain().requireCurrent(h.decision("done",null,null,"success")));
                Map<String,Object> proof=h.task.previewSkuCaptureEvidence(h.frame.observationId);
                Files.write(out.resolve("EXPLICIT-HOST-MODEL-SELECTOR-CHAIN.json"),new JSONObject(map("synthetic_model_proposals",true,"synthetic_lifecycle_authority",true,
                        "synthetic_pixel_capture",true,"phone_operations",0,"native_dispatch",false,"business_success",false,"proof",proof,"journal",h.journal)).toString(2).getBytes(StandardCharsets.UTF_8));
                ok(proof.get("historical_query")!=null&&proof.get("historical_card_detail")!=null,"real Session history kept without restoring old input authority");
            }
        });
        one("visible_layout_without_original_card_acceptance_cannot_grant_entry",()->{
            try(H h=new H()){h.route();Pixels p=new Pixels(h);visible(p);h.observe(p);
                ok(h.task.domain().preview==null,"a newly visible synthetic layout cannot manufacture missing card/detail proof");
                ok(!h.task.domain().resultReady,"neither selector nor order success follows an unproved detail");}
        });
        one("cart_and_buy_remain_outside_model_selector_domain",()->{
            try(H h=new H()){afterOriginalVisible(h);NativeAppDomain d=h.task.domain();
                for(NativeAppEvidence.Node n:h.frame.nodes)if(n.label.contains("购物车")||n.label.contains("立即购买"))
                    refuses(()->d.requireCurrent(h.decision("click",n.id,null,null)));
                ok(d.clickIds.equals(Collections.singleton(d.preview.node.id)),"no fallback buy/cart node");}
        });
        one("wrong_direction_and_repeated_model_run_rejected",()->{
            try(H h=new H()){afterOriginal(h,2850);NativeAppDomain d=h.task.domain();
                refuses(()->d.requireCurrent(h.decision("scroll",d.preview.node.id,"up",null)));
                Issued a=new Issued(h);refuses(()->h.task.beforeModelAction(++h.step,a.action,a.run,++SystemClock.now));}
        });
        one("failed_scroll_is_spent_without_retry",()->{
            try(H h=new H()){afterOriginal(h,2850);Issued a=new Issued(h);a.finish(a.returned(true),false,false,true);
                refuses(()->h.observe(new Pixels(h)));}
        });
        one("drainless_scroll_outcome_cannot_advance",()->{
            try(H h=new H()){afterOriginal(h,2850);Issued a=new Issued(h);Map<String,Object> e=a.returned(true);e.put("worker_drained",false);
                a.finish(e,true,true,false);refuses(()->h.observe(new Pixels(h)));}
        });
        one("click_requires_original_claim_and_entered_await_seal",()->{
            try(H h=new H()){afterOriginalVisible(h);Issued a=new Issued(h);Map<String,Object> e=a.returned(false);
                a.finish(e,true,true,false);refuses(()->h.observe(new Pixels(h)));}
        });
        one("single_claim_duplicate_or_closed_guard_refused",()->{
            try(H h=new H()){afterOriginalVisible(h);Issued a=new Issued(h);a.guard.claim(a.action,a.run,++SystemClock.now);
                refuses(()->a.guard.claim(a.action,a.run,++SystemClock.now));a.guard.close();refuses(()->a.guard.requireClaimed());}
        });
        one("guard_history_model_window_and_whole_census_mismatch_rejected",()->{
            try(H h=new H()){Pixels p=afterOriginalVisible(h);Issued a=new Issued(h);NativeActionSnapshotCheck.Snapshot old=snapshot(p);
                NativeActionSnapshotCheck.Intent intent=a.guard.intent("visible_full_reference");
                refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh(old,a.began,"0/0/6"),a.began));
                refuses(()->NativeActionSnapshotCheck.compare(a.guard.intent("wrong_ref"),old,fresh(old,a.began,null),a.began));
                Map<String,Object> bad=new LinkedHashMap<String,Object>(intent.identity);bad.put("profile_full_uid",1010486);
                NativeActionSnapshotCheck.Intent wrong=new NativeActionSnapshotCheck.Intent(intent.purpose,intent.pkg,intent.path,intent.label,intent.refSha256,intent.run,intent.node,
                        intent.actionSha,intent.historySha,bad,intent.started,intent.deadline);
                refuses(()->NativeActionSnapshotCheck.compare(wrong,old,fresh(old,a.began,null),a.began));
                refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh(old,a.began,null),intent.deadline));
            }
        });
        for(String key:Arrays.asList("model_run_id","task_id","observation_id","background_generation","authorization_sha256","effect_returned","callback_authority_current","deadline_elapsed_ms"))
            one("outcome_tamper_"+key,()->{
                try(H h=new H()){afterOriginalVisible(h);Issued a=new Issued(h);Map<String,Object> e=a.returned(true);
                    if(key.equals("effect_returned")||key.equals("callback_authority_current"))e.put(key,false);
                    else if(key.equals("deadline_elapsed_ms"))e.put(key,a.began+8001);
                    else e.put(key,key.equals("background_generation")?UUID.randomUUID().toString():hash("tampered"));
                    a.finish(e,true,true,false);refuses(()->h.observe(new Pixels(h)));}
            });
        one("fresh_graph_and_screenshot_clocks_separately_required",()->{
            try(H h=new H()){afterOriginalVisible(h);Issued a=new Issued(h);long finished=a.finish(a.returned(true),true,true,false);
                Pixels p=new Pixels(h);NativeAppEvidence.Frame good=p.frame();
                NativeXiaomiPreviewNavigation.capturedAfter(a.offer,good,finished);
                refuses(()->NativeXiaomiPreviewNavigation.capturedAfter(a.offer,a.offer.before,finished));
                refuses(()->NativeXiaomiPreviewNavigation.capturedAfter(a.offer,good,((Number)p.census().get("census_captured_elapsed_ms")).longValue()));
                refuses(()->NativeXiaomiPreviewNavigation.capturedAfter(a.offer,good,good.capturedElapsedMs));}
        });
        one("new_frame_after_original_fifteen_seconds_refused",()->{
            try(H h=new H()){afterOriginalVisible(h);Issued a=new Issued(h);long finished=a.finish(a.returned(true),true,true,false);
                SystemClock.now=finished+NativeAppSession.OBSERVED_TRANSITION_MS;Pixels p=new Pixels(h);
                refuses(()->NativeXiaomiPreviewNavigation.capturedAfter(a.offer,p.frame(),finished));}
        });
        one("visible_selector_shape_label_and_profile_mutants",()->{
            for(String key:Arrays.asList("visible","clickable","parent_class","text","label")){
                try(H h=new H()){h.route();Pixels p=new Pixels(h);visible(p);
                    Map<String,Object> r=p.row("0/0/16");
                    if(key.equals("visible")||key.equals("clickable"))r.put(key,false);
                    else if(key.equals("parent_class"))r.put(key,"android.widget.FrameLayout");
                    else r.put(key,key.equals("label")?"":"立即购买");
                    try{ok(offer(h,p,null,2,false)==null,"mutant selector cannot be offered");}
                    catch(IllegalArgumentException expected){ok(true,"full census refused malformed parent or value");}
                }
            }
            try(H h=new H()){h.route();Pixels p=new Pixels(h);visible(p);p.installed=hash("other APK set");
                ok(offer(h,p,null,2,false)==null,"wrong installation rejected");}
        });
        one("real_file_publisher_archives_six_originals_with_separate_partial_schema",()->{
            Path prior=pngPath;Path dir=out.resolve("model-destination-files");Files.createDirectories(dir);
            Path png=dir.resolve("capture.png");Files.copy(prior,png);pngPath=png;
            try(H h=new H()){afterOriginalVisible(h);Issued a=new Issued(h);a.finish(a.returned(true),true,true,false);
                Pixels p=new Pixels(h);PhoneObservation phone=p.phone(false);
                byte[] bytes=phone.toEvidenceJson().toString(2).getBytes(StandardCharsets.UTF_8);
                Files.write(dir.resolve("native-app-frame-"+phone.id+".json"),bytes);
                h.frame=withRecord(p.frame(),NativeOrderPreviewManual.sha256(bytes));SystemClock.now=p.at+20;h.task.observed(h.frame);
                NativeAppSession.ManualFixture fixture=h.task.beginManualFixture(h.frame.observationId,h.env.session,SystemClock.now+30000,SystemClock.now);
                try{NativeOrderPreviewManualFiles files=NativeOrderPreviewManualFiles.publish(dir.toFile(),fixture,phone,snapshot(p),hash("host build identity"),SystemClock.now);
                    files.finishModelObserved(SystemClock.now);
                    JSONObject terminal=new JSONObject(new String(Files.readAllBytes(dir.resolve("manual-order-preview/partial.json")),StandardCharsets.UTF_8));
                    ok(terminal.getString("schema").equals("hepta.order-preview.model-selector-capture-terminal.v1"),"not a manual Request schema");
                    ok(!terminal.getBoolean("request_consumed")&&terminal.getBoolean("preceding_navigation_model_issued")
                            &&!terminal.getBoolean("capture_performed_input")&&!terminal.getBoolean("business_success"),"effect history and readonly publication distinguished");
                    refuses(()->files.finishModelObserved(SystemClock.now));
                    Set<String> leaves=new TreeSet<String>();try(java.util.stream.Stream<Path> paths=Files.list(dir.resolve("manual-order-preview"))){paths.forEach(x->leaves.add(x.getFileName().toString()));}
                    ok(leaves.equals(new TreeSet<String>(Arrays.asList("before-census.json","before-frame.json","before.png","ready.json","published.json","partial.json"))),"same original six-leaf collector closure");}
                finally{fixture.close();}
            }finally{pngPath=prior;}
        });
        Map<String,Object> result=map("schema","hepta.xiaomi-preview-model-navigation.host-cases.v1","cases",results,"case_count",results.size(),"assertions",checked,
                "actual_original_ax_replayed",true,"synthetic_model_proposals",true,"synthetic_lifecycle_authority",true,"synthetic_pixel_capture",true,
                "phone_operations",0,"native_dispatch",false,"sku_panel_or_order_verified",false);
        boolean passed=true;for(Map<String,Object> r:results)passed&=Boolean.TRUE.equals(r.get("passed"));result.put("all_pass",passed);
        Files.write(out.resolve("CASES.json"),new JSONObject(result).toString(2).getBytes(StandardCharsets.UTF_8));
        if(!passed)throw new AssertionError("preview navigation host boundary failed");
    }
}
