package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.*;
import org.json.*;
import static org.trillionnium.hepta.local.XiaomiConfirmationActualReplay.*;

/** Full b9cd... originals. No phone/input/model runs; reflection restores only
 * the already-recorded protocol/presentation state. Bytecode coupling is checked
 * separately; this test does not pretend to run the Android Controller loop. */
public final class XiaomiPendingProjectionActualReplay {
    static final String FIRST="1cd893f401214dd894d282d50b065f68";
    static final String SECOND="1449855256194d839b17768fce0a178d";
    static final String SKU="eb9c88721e914047a9d2e6c4ae8b9011";
    static final String RESULT="2f63b3abc766630a0bd1c8c471679ac8cea8ac03ec9e4e5342716e319a64be78";
    static final String PNG="eb218ea5e82c23bfafc656fac61389879d03684195d51ce507259d0f2bbc973d";
    static final class H {
        final Path fixture;
        final XiaomiScrolledSelectorActualReplay.Actual first,second,skuSource;
        final PhoneObservation firstPhone,secondPhone;
        final NativeAppEvidence.Installed installed;
        final NativeXiaomiConfirmationPage.Page firstPage,secondPage;
        final NativeXiaomiSkuPage.Page sku;
        final Map<String,Object> entry,archivedPage,attempt,actionRecord,sourceData;
        final BackgroundTaskTarget target;
        final BackgroundSession.Selection selection;
        final TaskAuthorization authorization;
        final TaskAuthorization.Gate gate;
        final String owner;
        final long finished;
        final AppCatalogueRanker.Page catalogue;
        final List<Map<String,Object>> history;
        final Map<String,Object> restoredRow;
        final ActionDecision action;
        final LastModelDecisionProjection decision;
        final ObservedTransitionProjection.Transition transition;
        H(Path fixture,Path settings)throws Exception {
            this.fixture=fixture;
            check(sha(Files.readAllBytes(fixture.resolve("result.json"))).equals(RESULT),"exact failed167 archive");
            first=new XiaomiScrolledSelectorActualReplay.Actual(fixture,FIRST,8,
                "74b08169e1535593ea438c10fbfcea76e3821f7f3f3e6789bde2088881f1d6a7",PNG);
            second=new XiaomiScrolledSelectorActualReplay.Actual(fixture,SECOND,9,
                "3f3af55210442400bc29960e34879e96566cafb51a9a7b99ab9127925c642c45",PNG);
            skuSource=new XiaomiScrolledSelectorActualReplay.Actual(fixture,SKU,7,
                "a3cd185b8867c4f9e4149b61a0113f094e71c306c2697e0884088b8354906738",
                "dde54b29f385d0b82099066a993bfa12305e2e15c5c176a16d7dcc625e97ac74");
            installed=new NativeAppEvidence.Installed(second.profile);
            firstPage=NativeXiaomiConfirmationPage.inspect(first.goal,installed,first.frame,2159359216L);
            secondPage=NativeXiaomiConfirmationPage.inspect(second.goal,installed,second.frame,2159362352L);
            firstPhone=XiaomiConfirmationPhoneReplay.phone(first);secondPhone=XiaomiConfirmationPhoneReplay.phone(second);
            sku=NativeXiaomiSkuPage.inspect(second.goal,installed,skuSource.frame,NativeXiaomiSkuPage.image(skuSource.frame,skuSource.pngBytes,CODEC));
            entry=read(fixture.resolve("native-order-preview-entry.json"));
            archivedPage=read(fixture.resolve("native-app-page-0009.json"));
            attempt=m(m(m(archivedPage.get("progress")).get("checkout_destination_capture")).get("attempt"));
            check(NativeAppEvidence.fingerprint(attempt).equals(NativeAppEvidence.fingerprint(read(fixture.resolve("native-app-outcome-07.json")).get("attempt"))),
                    "page continuation is the exact real seventh effect receipt");
            finished=l(attempt,"dispatch_finished_elapsed_ms");
            check(finished==2159353783L,"immutable real dispatch finish");
            Map<String,Object> own=read(fixture.resolve("owner.json"));
            Map<String,Object> oldTarget=m(m(own.get("task_authorization")).get("execution_target"));
            Map<String,Object> automatic=m(oldTarget.get("automatic_target_resolution"));
            owner=s(own,"instruction");
            BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(Files.readAllBytes(settings),StandardCharsets.UTF_8));
            check(prefs.sha256.equals(automatic.get("saved_target_list_sha256")),"actual167 saved target snapshot");
            TaskAuthorization initial=TaskAuthorization.parse(owner);
            BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,prefs,initial);
            target=BackgroundTaskTarget.resolveAutomaticSelection(owner,r.confirm(r.choose(s(automatic,"selected_instance")),s(automatic,"start_nonce"),
                    s(automatic,"actual_runtime_generation_id"),s(automatic,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);gate=authorization.bind(second.frame.taskId);
            check(target.targetSha256.equals(oldTarget.get("target_sha256"))&&authorization.sha256.equals(own.get("task_authorization_sha256"))
                    &&NativeAppObservation.selectionSha(selection).equals(second.frame.selectionSha),"actual task/profile/selection binding unchanged");
            Map<String,Object> cat=read(fixture.resolve("initial-app-catalogue.json"));Map<String,String> apps=new TreeMap<String,String>();
            for(Object item:(List<?>)cat.get("apps")){Map<String,Object> v=m(item);apps.put(s(v,"package"),s(v,"label"));}
            catalogue=new AppCatalogueRanker(apps,owner).search(s(cat,"query"),((Number)cat.get("offset")).intValue());
            check(catalogue.catalogueSha256.equals(cat.get("catalogue_sha256")),"original singleton catalogue unchanged");
            sourceData=m(read(fixture.resolve("step-07-visual-prompt-source-0.json")).get("original_controller_data"));
            history=new ArrayList<Map<String,Object>>();
            for(Object row:(List<?>)sourceData.get("events"))history.add(m(row));
            check(history.size()==6,"all six byte-archived previous events");
            actionRecord=read(fixture.resolve("step-07-action.json"));
            action=ActionDecision.parse(new JSONObject(m(actionRecord.get("action"))).toString(),s(sourceData,"action_schema"));
            check(Boolean.TRUE.equals(actionRecord.get("accepted"))&&Boolean.TRUE.equals(actionRecord.get("dispatched"))&&Boolean.FALSE.equals(actionRecord.get("stale"))
                    &&"click".equals(action.action)&&"n17".equals(action.nodeId)&&"立即购买".equals(action.nodeLabel),"original one accepted purchase-preview click");
            // Faithful production row serialization from exact action/before/after
            // records. This seventh row was not separately byte-archived.
            check(Boolean.FALSE.equals(skuSource.phone.get("ime_visible")),"actual SKU IME hidden");
            JSONObject row=new JSONObject().put("step",7).put("action",action.action).put("detail",actionRecord.get("detail"))
                    .put("model_issued",true).put("accepted",actionRecord.get("accepted")).put("stale",actionRecord.get("stale"))
                    .put("before_package",skuSource.frame.packageName).put("target_package",action.packageName).put("dispatched",actionRecord.get("dispatched"))
                    .put("package_after",firstPhone.packageName).put("observation_after",firstPhone.id)
                    .put("window_changed",firstPhone.state.changedFrom(new ObservationState(skuSource.frame.treeSha,ImeVisibility.HIDDEN)))
                    .put("ime_visible_before",false).put("ime_visible_after",firstPhone.state.imeVisibility.value())
                    .put("node_label",action.nodeLabel).put("node_id",action.nodeId);
            restoredRow=row.toMap();history.add(restoredRow);
            decision=LastModelDecisionProjection.fromOutcome(second.frame.taskId,7,s(actionRecord,"model_run_id"),
                    SKU,action,true,true,false);
            Map<String,Object> oldSnapshot=m(m(sourceData.get("last_transition")).get("after"));
            check(SKU.equals(oldSnapshot.get("observation_id")),"sixth archived transition after is the exact current SKU");
            ObservedTransitionProjection.Snapshot after=(ObservedTransitionProjection.Snapshot)XiaomiConfirmationPhoneReplay.call(
                    XiaomiConfirmationPhoneReplay.method(LocalTaskController.class,"transitionSnapshot",PhoneObservation.class),null,firstPhone);
            transition=ObservedTransitionProjection.between(7,snapshot(oldSnapshot),after);
        }
        NativeXiaomiOrderPreviewProtocol.Frame pf(NativeAppEvidence.Frame f){
            return new NativeXiaomiOrderPreviewProtocol.Frame(m(entry.get("original_scope")),f.observationId,f.sourceRecordSha,
                    ObservationCaptureEvidence.hash(ObservationCaptureEvidence.canonicalBytes(f.pixelNativeCensus.completeReceipt().get("census"))),
                    f.packageName,f.profileWindow.sha256,f.capturedElapsedMs,f.windowId,f.rotation);
        }
        NativeXiaomiOrderPreviewProtocol sealed()throws Exception{
            NativeXiaomiOrderPreviewProtocol p=new NativeXiaomiOrderPreviewProtocol(
                    new NativeXiaomiOrderPreviewProtocol.Owner(m(entry.get("original_scope")),"AX3000T","白色",1,second.goal.orderPreview.capYuan),
                    pf(skuSource.frame),m(entry.get("query_and_card_history")),l(entry,"original_task_deadline_elapsed_ms"),l(entry,"original_lease_deadline_elapsed_ms"));
            NativeXiaomiOrderPreviewProtocol.Offer offer=p.inspectCapturedSku(pf(skuSource.frame),sku,skuSource.frame.capturedElapsedMs);
            String run=s(attempt,"model_run_id"),digest=NativeAppEvidence.fingerprint(attempt);
            // Closed real-effect restoration only: never calls input/ActionGuard.
            p.reserve(offer,run,digest,finished-1);p.returned(offer,run,digest,digest,finished);
            check(p.pendingDeadline(offer)==2159366783L,"original 13-second deadline has not moved");
            p.inspectConfirmation(firstPage.confirmation(pf(first.frame)),2159359216L);
            p.inspectConfirmation(secondPage.confirmation(pf(second.frame)),2159362352L);
            check(p.confirmationSeal()!=null,"the two actual independent complete reads produce a preview seal");
            return p;
        }
        NativeAppSession session(NativeXiaomiOrderPreviewProtocol p)throws Exception{
            NativeAppSession s=new NativeAppSession(second.frame.taskId,gate,selection,installed,second.frame.selectionSha,second.frame.generation,second.frame.displayId,()->{},(leaf,value)->{});
            set(s,"previewPageAfter",skuSource.frame);set(s,"previewObserved",m(m(archivedPage.get("progress")).get("preview_navigation_observed")));
            set(s,"orderPreviewEntry",entry);set(s,"orderPreviewProtocol",p);set(s,"orderPreviewConfirmation",secondPage);
            set(s,"orderPreviewConfirmationSeal",p.confirmationSeal());set(s,"product",NativeXiaomiProductPage.inspect(second.goal,second.frame));
            NativeAppDomain d=(NativeAppDomain)call("previewDomain",s,new Class<?>[]{NativeAppEvidence.Frame.class},second.frame);
            set(s,"current",d);return s;
        }
        Object prompt(NativeAppSession session,ObservedTransitionProjection.Transition last)throws Exception{
            TaskCompletionGate completion=new TaskCompletionGate(second.frame.taskId,owner,authorization,selection);
            completion.bindNativeSession(session);completion.observed(XiaomiConfirmationPhoneReplay.completion(secondPhone));
            Method chosen=null;for(Method x:LocalTaskController.class.getDeclaredMethods())if("prompt".equals(x.getName())&&x.getParameterTypes().length==14){check(chosen==null,"unique actual prompt overload");chosen=x;}
            check(chosen!=null,"actual private prompt exists");chosen.setAccessible(true);
            return XiaomiConfirmationPhoneReplay.call(chosen,null,owner,catalogue,secondPhone,new JSONArray(history),last,decision,null,
                    new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),new RepeatActionGuard(),new SameStateNoEffectGuard(),gate.frame(),null,null,completion);
        }
    }
    public static void main(String[] args)throws Exception{
        H h=new H(Paths.get(args[0]),Paths.get(args[1]));boolean baseline="baseline".equals(args[3]);
        Map<String,Object> measures=new LinkedHashMap<String,Object>();
        one("two_actual_full_confirmation_reads_are_distinct_and_timely",()->{
            check(!h.first.id.equals(h.second.id)&&h.firstPhone!=h.secondPhone,"independent original read identity");
            check(h.first.frame.capturedElapsedMs==2159358230L&&h.second.frame.capturedElapsedMs==2159361374L,"original capture clocks");
            check(h.first.frame.nodes.size()==41&&h.second.frame.nodes.size()==41
                    &&XiaomiScrolledSelectorActualReplay.rows(h.first.census).size()==146&&XiaomiScrolledSelectorActualReplay.rows(h.second.census).size()==146,"both complete 41 retained / 146 raw");
            check(h.first.frame.screenshotSha.equals(h.second.frame.screenshotSha),"equal pixel bytes do not collapse read identity");
            check(h.first.ownership.expiresElapsedMs==2159361993L&&h.second.ownership.expiresElapsedMs==2159365135L,"distinct original currentness proofs");
            check(2159362769L<h.finished+13000&&2159362769L<h.second.ownership.expiresElapsedMs,"recorded failure was not an expiry");
            check("awaiting_confirmation_read2".equals(m(read(h.fixture.resolve("native-app-page-0008.json")).get("progress")).get("order_preview_protocol_phase")),"first actual read awaits its second read");
            check("confirmation".equals(m(h.archivedPage.get("progress")).get("order_preview_protocol_phase")),"second actual read completes only preview seal");
            check(Boolean.TRUE.equals(h.secondPage.facts.get("address_missing"))&&Boolean.FALSE.equals(h.secondPage.facts.get("ready_to_submit")),"actual missing address retained");
        });
        one("stale_transition_still_rejected_by_actual_private_prompt",()->{
            NativeAppSession s=h.session(h.sealed());boolean refused=false;
            try{h.prompt(s,h.transition);}catch(IllegalArgumentException expected){
                refused="transition after-observation differs from current screen".equals(expected.getMessage());
            }
            check(refused,"exact real167 failure reproduced, including unchanged strict forCurrent");
            check("failed".equals(read(h.fixture.resolve("result.json")).get("status")),"historical terminal failure unchanged");
        });
        if(!baseline) {
            one("same_observation_retains_projection_and_new_or_foreign_identity_refuses",()->{
                Map<String,Object> before=h.transition.forCurrent(FIRST,h.first.frame.packageName);
                check(FIRST.equals(m(before.get("after")).get("observation_id"))&&SKU.equals(m(before.get("before")).get("observation_id")),"same read preserves original transition");
                refuses(()->h.transition.forCurrent(SECOND,h.second.frame.packageName));
                refuses(()->h.transition.forCurrent(FIRST,"ctrip.android.view"));
                check(NativeAppEvidence.fingerprint(before).equals(NativeAppEvidence.fingerprint(h.transition.forCurrent(FIRST,h.first.frame.packageName))),"rejection does not rewrite old identity");
            });
            one("actual_prompt_with_new_read_omits_only_stale_projection",()->{
                NativeAppSession session=h.session(h.sealed());
                String historyBefore=NativeAppEvidence.fingerprint(h.history),decisionBefore=NativeAppEvidence.fingerprint(h.decision.forPrompt(h.second.frame.taskId,h.history));
                Object prompt=h.prompt(session,null);
                String body=(String)get(prompt,"text");int bytes=body.getBytes(StandardCharsets.UTF_8).length;
                check(bytes<24000,"complete original records remain within metadata budget");
                check(((Set<?>)get(prompt,"nodeIds")).isEmpty(),"no buy or pay target enters confirmation prompt");
                check(body.contains("ready_to_submit")&&body.contains("尚未填写收货地址"),"model receives actual address/readiness limitation");
                check(body.contains(SECOND),"prompt binds new current observation");
                check(historyBefore.equals(NativeAppEvidence.fingerprint(h.history))&&h.history.size()==7,"all six archived events plus faithfully restored seventh remain unchanged");
                check(decisionBefore.equals(NativeAppEvidence.fingerprint(h.decision.forPrompt(h.second.frame.taskId,h.history))),"last accepted model decision unchanged");
                NotesCompletionEvidence.Frame current=XiaomiConfirmationPhoneReplay.completion(h.secondPhone);
                check(session.ready(current),"same complete current preview frame is ready for model review");
                check(session.acceptSuccess(8,"44444444444444444444444444444444",current,true)==null,"no done/final third read means no SuccessClaim");
                measures.put("prompt_utf8_bytes",bytes);measures.put("prompt_sha256",sha(body.getBytes(StandardCharsets.UTF_8)));
                measures.put("history_sha256",historyBefore);measures.put("last_model_decision_sha256",decisionBefore);
                measures.put("reconstructed_seventh_history_row",h.restoredRow);
            });
            one("owner_history_and_current_window_checks_are_not_relaxed",()->{
                refuses(()->h.decision.forPrompt("11111111111111111111111111111111",h.history));
                List<Map<String,Object>> shortened=new ArrayList<Map<String,Object>>(h.history);shortened.remove(shortened.size()-1);
                refuses(()->h.decision.forPrompt(h.second.frame.taskId,shortened));
                refuses(()->h.secondPage.requireCurrent(h.installed,h.second.ownership.expiresElapsedMs));
                check(Boolean.FALSE.equals(h.secondPage.facts.get("order_submitted"))&&Boolean.FALSE.equals(h.secondPage.facts.get("payment_dispatched")),"no transactional business claim");
            });
        }
        h.first.unchanged();h.second.unchanged();h.skuSource.unchanged();
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("passed",passed);report.put("mode",args[3]);report.put("cases",cases);report.put("case_count",cases.size());report.put("assertions",assertions);
        report.put("full_original_checks",XiaomiScrolledSelectorActualReplay.assertions);report.put("actual_independent_confirmation_phone_reads",2);
        report.put("actual_source_observations",XiaomiScrolledSelectorActualReplay.observations);report.put("prompt_measurements",measures);
        report.put("history_provenance","six byte-archived prompt events; seventh restored by exact production serializer from pinned real action/before/after records");
        report.put("reflection_scope","restore already observed closed-effect protocol/presentation state; actual private Controller.prompt; no Android runTask/platform loop");
        report.put("phone_operations",0);report.put("model_inference",false);report.put("live_task_success_claimed",false);
        report.put("empty_wait_branch_exercised_by_this_phone_task",false);report.put("final_third_read_or_model_done_in_original",false);
        Files.write(Paths.get(args[2]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(report).toString());if(!passed)System.exit(1);
    }
}
