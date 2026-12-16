package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import static org.trillionnium.hepta.local.XiaomiScrolledSelectorActualReplay.*;
/** Actual162 retained/raw/PNG replay. Old helper reused byte-for-byte. Host only. */
public final class XiaomiHeaderOverlapActualReplay {
    static final class H {
        final Path dir;final Actual before,after;final Map<String,Object> page,observed,query,card,history;
        final BackgroundTaskTarget target;final BackgroundSession.Selection selection;final TaskAuthorization authorization;
        final TaskAuthorization.Gate gate;final NativeAppEvidence.Installed installed;final NativeXiaomiDetailScroll.Offer disclosure;
        final String owner;
        H(Path dir,Path settings)throws Exception{
            this.dir=dir;
            check(sha(Files.readAllBytes(dir.resolve("result.json"))).equals("be81daa83d9cc040d879344ae1fcccd0bc8f0770be0f7430150f3d1c4b99b48b"),"exact original failed-clean task");
            before=new Actual(dir,"9f6a8fe6de91457a9e611d2dce3cfa7c",5,"e69946a4280bf0e47262db7034651a32cff66be02825b9453d8f6ea0c702822f","a9ae60822374322752e46f6890c46a472f25880ed9df96e07cc7dcca4bc8797d");
            after=new Actual(dir,"a5a661ee19d94ca98945ee083321df1a",6,"612780031c968fd9582e8eb6e023bb4e137c5a977f8276d123888c8fad56d5be","ee8f3a2d456a3626ca3217d40414d6e628ef1f454d9139434bb741fc99de814d");
            check(rows(before.census).size()==106&&before.frame.nodes.size()==60&&rows(after.census).size()==126&&after.frame.nodes.size()==89,"real complete pre-scroll and post-scroll counts");
            Map<String,Object> o=read(dir.resolve("owner.json")),oldTarget=m(m(o.get("task_authorization")).get("execution_target")),automatic=m(oldTarget.get("automatic_target_resolution"));owner=s(o,"instruction");
            byte[] saved=Files.readAllBytes(settings);check(sha(saved).equals("520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248"),"exact captured automatic targets");
            BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(saved,StandardCharsets.UTF_8));
            check(prefs.sha256.equals(automatic.get("saved_target_list_sha256")),"same original preference fingerprint");
            TaskAuthorization initial=TaskAuthorization.parse(owner);BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,prefs,initial);
            target=BackgroundTaskTarget.resolveAutomaticSelection(owner,r.confirm(r.choose(s(automatic,"selected_instance")),s(automatic,"start_nonce"),s(automatic,"actual_runtime_generation_id"),s(automatic,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);gate=authorization.bind(after.frame.taskId);
            check(target.targetSha256.equals(oldTarget.get("target_sha256"))&&authorization.sha256.equals(o.get("task_authorization_sha256"))
                    &&NativeAppObservation.selectionSha(selection).equals(after.frame.selectionSha),"production owner/selection/authorization equal original");
            installed=new NativeAppEvidence.Installed(before.profile);
            disclosure=NativeXiaomiDetailScroll.offer(target.nativeGoal,installed,before.frame,NativeXiaomiProductPage.inspect(target.nativeGoal,before.frame));
            check(disclosure!=null&&"n0".equals(disclosure.scroll.id),"original fully qualified detail disclosure offer");
            page=read(dir.resolve("native-app-page-0006.json"));observed=m(m(page.get("progress")).get("detail_scroll_observed"));
            query=m(observed.get("historical_query"));card=m(observed.get("historical_card_detail"));
            Map<String,Object> originalDisclosure=m(observed.get("detail_disclosure"));long finished=n(m(observed.get("attempt")),"dispatch_finished_elapsed_ms");
            check(NativeAppEvidence.fingerprint(disclosure.evidence()).equals(NativeAppEvidence.fingerprint(originalDisclosure.get("original_offer"))),"same actually offered pre-scroll source");
            check(NativeAppEvidence.fingerprint(NativeXiaomiDetailScroll.capturedAfter(disclosure,after.frame,finished))
                    .equals(NativeAppEvidence.fingerprint(originalDisclosure)),"original production complete after-effect proof, under its original deadline");
            check(NativeAppEvidence.fingerprint(after.frame.evidence()).equals(NativeAppEvidence.fingerprint(observed.get("after"))),"same archived after frame");
            history=NativeAppEvidence.map();history.put("query_sha256",NativeAppEvidence.fingerprint(query));history.put("card_detail_sha256",NativeAppEvidence.fingerprint(card));
        }
        NativeAppSession session(boolean originalHistory)throws Exception{
            NativeAppSession s=new NativeAppSession(after.frame.taskId,gate,selection,installed,after.frame.selectionSha,after.frame.generation,after.frame.displayId,()->{},(name,value)->{});
            if(originalHistory){
                // Explicit host historical-state port only. These are the exact
                // archived completed disclosure facts, not new dispatch tokens,
                // a fabricated successful query, or a live Binder capability.
                set(s,"detailScrollReserved",true);set(s,"detailScrollOffer",disclosure);
                set(s,"detailScrollAfter",after.frame);set(s,"detailScrollObserved",observed);
                set(s,"detailScrollQueryHistory",query);set(s,"detailScrollOpenHistory",card);
            }
            s.observed(after.frame);return s;
        }
        NativeXiaomiPreviewNavigation.Offer offer()throws Exception{
            return NativeXiaomiPreviewNavigation.afterDisclosure(target.nativeGoal,installed,after.frame,history,disclosure);
        }
        void unchanged()throws Exception{before.unchanged();after.unchanged();check(sha(Files.readAllBytes(dir.resolve("result.json"))).equals("be81daa83d9cc040d879344ae1fcccd0bc8f0770be0f7430150f3d1c4b99b48b"),"failed task history not rewritten");}
    }
    static ActionDecision action(H h,String kind,String node,String label,String status)throws Exception{
        Map<String,String> fields=new LinkedHashMap<String,String>();fields.put("action",kind);fields.put("observation_id",h.after.id);fields.put("package",h.after.frame.packageName);
        if(label!=null)fields.put("node_label",label);if(node!=null)fields.put("node_id",node);
        if("type".equals(kind))fields.put("text","explicit host negative");
        if("scroll".equals(kind))fields.put("direction","down");
        if("done".equals(kind)){fields.put("status",status);fields.put("summary","explicit host status, no phone success");}
        StringBuilder json=new StringBuilder("{");boolean first=true;for(Map.Entry<String,String> e:fields.entrySet()){
            if(!first)json.append(',');first=false;json.append(JSONObject.quote(e.getKey())).append(':').append(JSONObject.quote(e.getValue()));}
        return ActionDecision.parse(json.append('}').toString(),ActionDecision.IME_ACTION_SCHEMA);
    }
    static Map<String,Object> header(Actual a,int bottom){
        Map<String,Object> c=m(copy(a.census));
        for(String path:Arrays.asList("0/2","0/3","0/4","0/5")){
            Map<String,Object> r=row(c,path);List<Object> b=new ArrayList<Object>((List<?>)r.get("bounds"));b.set(3,bottom);r.put("bounds",b);
        }
        return c;
    }
    static NativeActionSnapshotCheck.Node selected(Map<String,Object> census){
        return NativeActionSnapshotCheck.previewRevealedSelector(nodeMap(census));
    }
    static void denied(Actual a,Change change)throws Exception{
        Map<String,Object> c=m(copy(a.census));change.apply(c);
        boolean refused=false;try{refused=selected(c)==null;}catch(IllegalArgumentException|IllegalStateException e){refused=true;}
        check(refused,"authored changed/occluded selector must remain ungranted");
    }
    static void overlay(Map<String,Object> c,int left,int top,int right,int bottom,boolean enabled){
        Map<String,Object> r=row(c,"0/8");r.put("bounds",Arrays.asList(left,top,right,bottom));r.put("visible",true);
        r.put("enabled",enabled);r.put("clickable",false);r.put("action_click",false);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("baseline|candidate TASK SETTINGS OUT");
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"explicit mode");
        H h=new H(Paths.get(args[1]),Paths.get(args[2]));
        one("actual_126_raw_89_retained_header_overlap_is_the_baseline_cause",()->{
            Map<String,NativeActionSnapshotCheck.Node> raw=nodeMap(h.after.census);
            NativeActionSnapshotCheck.Node actual=NativeActionSnapshotCheck.previewRevealedSelector(raw);
            check(candidate?actual!=null&&"0/0/6".equals(actual.path):actual==null,"original complete current role under actual five-pixel overlap");
            for(String path:Arrays.asList("0/2","0/3","0/4","0/5"))check(raw.get(path).bounds.get(3)==297,"actual fixed header bottom");
            for(String path:Arrays.asList("0/0/5","0/0/6","0/0/6/0","0/0/6/1"))
                check(raw.get(path).bounds.get(1)==292&&raw.get(path).bounds.get(3)==338,"actual same-row semantic members");
            NativeActionSnapshotCheck.Node only=selected(header(h.after,292));
            check(only!=null&&"0/0/6".equals(only.path),"explicit counterfactual changing only four tab bottoms removes sole geometry refusal");
        });
        one("actual_archived_original_disclosure_reaches_the_same_Session_model_domain",()->{
            NativeAppDomain d=h.session(true).domain().forModel(h.gate.frame(),null);
            if(!candidate){check(d.preview==null&&d.clickIds.isEmpty()&&d.missing.contains("unique_visible_exact_product_title_required"),"baseline original history still reaches actual empty model domain");return;}
            check(d.preview!=null&&NativeXiaomiPreviewNavigation.PHASE.equals(d.phase),"actual current role is an offered selector");
            check(d.clickIds.equals(Collections.singleton("n20"))&&d.modelTargetIds().equals(Collections.singleton("n20")),"only current retained selector reaches model node projection");
            check("0/0/6".equals(d.preview.node.path)&&"Xiaomi路由器AX3000T · X1".equals(d.preview.node.label),"current raw and retained exact literal entry");
            check(d.clicks(h.after.frame.byId.keySet()).equals(Collections.singleton("n20"))&&d.edits(h.after.frame.byId.keySet()).isEmpty(),"full current node inventory restricted to actual permitted selector");
            check(d.toolMask(null).equals(new TreeSet<String>(Arrays.asList("click","done")))&&d.doneStatuses().equals(new TreeSet<String>(Arrays.asList("failure","partial"))),"model still chooses and cannot claim success");
            check(d.editValues.isEmpty()&&!d.backAllowed&&!d.resultReady&&d.orderPreview==null&&!d.preview.scroll(),"no SKU, quantity, purchase, completion or scroll effect added");
            d.requireCurrent(action(h,"click","n20",d.preview.node.label,null));
            for(String id:Arrays.asList("n0","n9","n10","n11","n12","n13","n17","n999")){
                NativeAppEvidence.Node n=h.after.frame.byId.get(id);final ActionDecision a=action(h,"click",id,n==null?"absent host negative":n.label,null);
                refuses(()->d.requireCurrent(a));
            }
            for(String kind:Arrays.asList("type","scroll")){final ActionDecision a=action(h,kind,"n20",d.preview.node.label,null);refuses(()->d.requireCurrent(a));}
            final ActionDecision success=action(h,"done",null,null,"success");refuses(()->d.requireCurrent(success));
        });
        one("actual_current_quote_and_original_failed_model_view_remain_unverified",()->{
            NativeXiaomiProductPage.Page q=NativeXiaomiProductPage.inspect(h.target.nativeGoal,h.after.frame);
            check(q.quote==null&&"product_detail_unverified".equals(q.phase)&&q.missing.contains("unique_visible_exact_product_title_required"),"review/selected text is never current quote/title authority");
            Path p=h.dir.resolve("step-06-visual-prompt-source-0.json");byte[] bytes=Files.readAllBytes(p);
            check(sha(bytes).equals("4e5145db4f4007494aed4e38086164a189157e03627f0de3ec2073295ec43fde"),"exact original model input record");
            Map<String,Object> original=m(json(bytes).get("original_controller_data")),screen=m(original.get("screen")),domain=m(m(original.get("completion")).get("native_app"));
            check(((List<?>)screen.get("nodes")).isEmpty()&&"product_detail_unverified".equals(domain.get("phase")),"original model was not supplied the missing current selector");
            check(Arrays.equals(bytes,Files.readAllBytes(p)),"private original model view untouched");
        });
        one("same_actual_frame_without_original_session_history_remains_unprivileged",()->{
            NativeAppDomain d=h.session(false).domain();check(d.preview==null&&d.clickIds.isEmpty()&&!d.resultReady,"one screenshot cannot adopt historical query/open/scroll facts");
        });
        if(candidate){
            one("original_typed_disclosure_owner_and_frame_required",()->{
                check(h.offer()!=null,"actual after disclosure constructs a current selector proposal");
                check(NativeXiaomiPreviewNavigation.afterDisclosure(h.target.nativeGoal,h.installed,h.after.frame,h.history,null)==null,"typed disclosure absent");
                check(NativeXiaomiPreviewNavigation.afterDisclosure(h.target.nativeGoal,h.installed,h.before.frame,h.history,h.disclosure)==null,"old before frame cannot be after");
                check(NativeXiaomiPreviewNavigation.afterDisclosure(h.target.nativeGoal,h.installed,h.after.frame,Collections.<String,Object>emptyMap(),h.disclosure)==null,"history bindings absent");
                check(NativeXiaomiPreviewNavigation.afterDisclosure(NativeAppGoal.parse("在小米商城查询小米路由器AX3000T的价格",NativeAppGoal.XIAOMI_PACKAGE),h.installed,h.after.frame,h.history,h.disclosure)==null,"quote owner does not grant selector navigation");
            });
            one("header_at_or_past_every_actual_member_midline_is_rejected",()->{
                for(int bottom:new int[]{315,316,338,350})check(selected(header(h.after,bottom))==null,"header covers current click centre/member midpoint");
                check(selected(header(h.after,314))!=null,"explicit counterfactual strictly before centre, not a phone observation");
                check(selected(header(h.after,292))!=null,"original wholly nonoverlapping route preserved");
            });
            one("visible_unknown_root_overlays_block_entire_remaining_row_band",()->{
                for(final boolean enabled:new boolean[]{true,false})denied(h.after,c->overlay(c,800,300,1000,480,enabled));
                denied(h.after,c->overlay(c,68,300,80,320,false));
                denied(h.after,c->overlay(c,1128,300,1204,320,true));
                Map<String,Object> touch=m(copy(h.after.census));overlay(touch,800,117,1000,297,false);
                check(selected(touch)!=null,"authored half-open boundary ends before visible band");
            });
            one("all_current_literal_members_must_remain_visible_and_usable",()->{
                for(final String path:Arrays.asList("0/0/5","0/0/6","0/0/6/0","0/0/6/1")){
                    denied(h.after,c->row(c,path).put("visible",false));denied(h.after,c->row(c,path).put("enabled",false));
                }
                for(final String flag:Arrays.asList("password","editable","checked","selected","focused"))denied(h.after,c->row(c,"0/0/6").put(flag,true));
                denied(h.after,c->row(c,"0/0/6").put("ref_signature_sha256",null));
                denied(h.after,c->row(c,"0/0/6").put("clickable",false));
                denied(h.after,c->row(c,"0/0/6").put("action_click",false));
            });
            one("same_complete_parent_child_and_exact_literals_not_relaxed",()->{
                for(final String[] value:new String[][]{{"0/0/5","text","规格"},{"0/0/6/0","text","Xiaomi路由器AX3000"},{"0/0/6/1","text"," X2"},{"0/0/6","label","立即购买"},{"0/12/0","text","提交订单"}})
                    denied(h.after,c->row(c,value[0]).put(value[1],value[2]));
                denied(h.after,c->row(c,"0/0/7").put("text","已选"));
                denied(h.after,c->row(c,"0/0/6").put("children",3));
                denied(h.after,c->rows(c).remove(row(c,"0/0/6/1")));
                denied(h.after,c->row(c,"0/0/6/1").put("parent_class","android.widget.FrameLayout"));
                denied(h.after,c->row(c,"0/0/6/1").put("bounds",Arrays.asList(580,292,638,338)));
                denied(h.after,c->row(c,"0/0/6").put("package","ctrip.android.view"));
                denied(h.after,c->row(c,"0/0/6").put("window_id",999));
                denied(h.after,c->row(c,"0/2").put("selected",false));
                denied(h.after,c->row(c,"0/3").put("selected",true));
            });
            one("unchanged_actual_service_snapshot_comparison_still_is_not_a_dispatch_token",()->{
                NativeActionSnapshotCheck.Snapshot old=snapshot(h.after);long start=h.after.frame.capturedElapsedMs+100,now=start+1;
                NativeActionSnapshotCheck.Snapshot same=fresh(old,h.after.census,now);Map<String,Object> identity=new TreeMap<String,Object>();
                for(String key:NativeActionSnapshotCheck.PROFILE_AUTHORITY)identity.put(key,old.env.get(key));
                NativeActionSnapshotCheck.Node n=old.node("0/0/6");
                NativeActionSnapshotCheck.Intent in=new NativeActionSnapshotCheck.Intent(NativeActionSnapshotCheck.PREVIEW_SKU,NativeAppGoal.XIAOMI_PACKAGE,n.path,n.label,
                    (String)n.v.get("ref_signature_sha256"),NativeAppEvidence.hash("host-only model run").substring(0,32),"n20",NativeAppEvidence.hash("host-only candidate action"),NativeAppEvidence.fingerprint(h.history),identity,start,start+7000);
                Map<String,Object> comparison=NativeActionSnapshotCheck.compare(in,old,same,now);
                check(Boolean.FALSE.equals(comparison.get("grants_dispatch"))&&Boolean.FALSE.equals(comparison.get("business_verified"))&&Boolean.TRUE.equals(comparison.get("live_node_chain_window_and_one_effect_recheck_required")),"pure comparator preserves original live gates");
                for(final String path:Arrays.asList("0/0/6","0/0/6/0","0/8","0/12","0/13")){
                    Map<String,Object> c=m(copy(h.after.census));row(c,path).put("description","explicit changed fresh row");
                    refuses(()->NativeActionSnapshotCheck.compare(in,old,fresh(old,c,now),now));
                }
                for(final String key:Arrays.asList("owner_sha256","task_id","target_sha256","authorization_sha256","background_generation","profile_task_token_id","window_id","display_id","rotation")){
                    Map<String,Object> env=new TreeMap<String,Object>(same.env);Object v=env.get(key);
                    env.put(key,v instanceof Number?Integer.valueOf(((Number)v).intValue()+1):key.contains("token")||"background_generation".equals(key)?"00000000-0000-4000-8000-000000000099":"task_id".equals(key)?"00000000000000000000000000000099":NativeAppEvidence.hash("foreign identity"));
                    refuses(()->NativeActionSnapshotCheck.compare(in,old,new NativeActionSnapshotCheck.Snapshot(env,new ArrayList<NativeActionSnapshotCheck.Node>(same.nodes.values())),now));
                }
                refuses(()->NativeActionSnapshotCheck.compare(in,old,fresh(old,h.after.census,start+7000),start+7000));
            });
        }
        one("original_pair_history_and_failed_result_unchanged",()->h.unchanged());
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.xiaomi163-actual-header-overlap-replay.v1");report.put("passed",passed);report.put("mode",args[0]);
        report.put("case_count",cases.size());report.put("assertions",assertions);report.put("cases",cases);report.put("original_observations",observations);
        report.put("phone_operations",0);report.put("input_API_invoked",false);report.put("business_success",false);report.put("model_inference",false);report.put("SKU_or_confirmation_page_observed",false);
        report.put("archived_completed_Session_state_port",true);report.put("authored_fresh_snapshot_is_live",false);report.put("counterfactual_geometry_is_device_observation",false);
        report.put("new_live_ActionGuard_or_dispatch_qualified",false);
        Files.write(Paths.get(args[3]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(report).toString());
        if(!passed)throw new AssertionError("actual header-overlap regression failed");
    }
}
