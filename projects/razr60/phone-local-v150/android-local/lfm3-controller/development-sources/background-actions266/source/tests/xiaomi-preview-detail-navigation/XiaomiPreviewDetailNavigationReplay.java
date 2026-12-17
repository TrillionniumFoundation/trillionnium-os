package org.trillionnium.hepta.local;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Immutable real detail facts plus explicitly marked host-only authority and
 * visibility counterfactuals. No phone APIs, live NodeRef, input, model, SKU
 * reader qualification, order preview completion, or device success claim. */
public final class XiaomiPreviewDetailNavigationReplay {
    interface Work { void run() throws Exception; }
    interface Change { void run(Map<String,Object> census) throws Exception; }
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions; static boolean candidate;
    static final String OWNER="在小米商城准备购买1台小米路由器AX3000T（白色），预算不超过200元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void one(String name,Work work){
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);cases.add(r);int start=assertions;
        try{work.run();r.put("passed",true);}catch(Throwable t){r.put("passed",false);r.put("error",t.toString());t.printStackTrace();}
        r.put("assertions",assertions-start);
    }
    static void refuses(Work work)throws Exception{
        boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException expected){refused=true;}
        check(refused,"production boundary must refuse");
    }
    static Map<String,Object> m(Object x){return XiaomiTradeInDetailReplay.m(x);}
    static Map<String,Object> copy(Map<String,Object> x){return m(XiaomiTradeInDetailReplay.copy(x));}
    static Map<String,Object> row(Map<String,Object> c,String p){return XiaomiTradeInDetailReplay.row(c,p);}
    static String hash(String x){return NativeAppEvidence.hash(x);}
    static Map<String,NativeActionSnapshotCheck.Node> rows(Map<String,Object> census){
        Map<String,NativeActionSnapshotCheck.Node> out=new TreeMap<String,NativeActionSnapshotCheck.Node>();
        for(Map<String,Object> r:XiaomiTradeInDetailReplay.rows(census)){
            NativeActionSnapshotCheck.Node n=new NativeActionSnapshotCheck.Node(r);check(out.put(n.path,n)==null,"unique raw path");
        }return out;
    }
    static NativeActionSnapshotCheck.Snapshot snapshot(PixelNativeCensusEvidence p)throws Exception{
        Field f=PixelNativeCensusEvidence.class.getDeclaredField("snapshot");f.setAccessible(true);
        return (NativeActionSnapshotCheck.Snapshot)f.get(p);
    }
    static Map<String,Object> history(){Map<String,Object> v=new TreeMap<String,Object>();
        v.put("query_sha256",hash("explicit host-only query history value; no actual action claim"));
        v.put("card_detail_sha256",hash("explicit host-only card history value; no actual action claim"));return v;}
    static ActionDecision action(NativeAppEvidence.Frame f,String action,String node,String label,String direction,String status)throws Exception{
        JSONObject j=new JSONObject().put("action",action).put("observation_id",f.observationId).put("package",f.packageName);
        if(node!=null)j.put("node_id",node);if(label!=null)j.put("node_label",label);
        if(direction!=null)j.put("direction",direction);if(status!=null)j.put("status",status);
        return ActionDecision.parse(j.toString(),ActionDecision.IME_ACTION_SCHEMA);
    }
    /** New host-only authority values. Raw node facts and PNG bytes stay exact.
     * This does not turn a historical quote OWNER into a phone preview OWNER. */
    static final class HostAuthority {
        final XiaomiTradeInDetailReplay.Actual original;
        final BackgroundTaskTarget target;final BackgroundSession.Selection selection;
        final TaskAuthorization authorization;final TaskAuthorization.Gate gate;
        final NativeAppEvidence.Installed installed;final NativeAppEvidence.Frame frame;
        final PixelNativeCensusEvidence proof;final NativeAppGoal goal;
        final List<Map<String,Object>> journal=new ArrayList<Map<String,Object>>();
        HostAuthority(XiaomiTradeInDetailReplay.Actual a)throws Exception{this(a,0);}
        HostAuthority(XiaomiTradeInDetailReplay.Actual a,int hiddenTopDelta)throws Exception{
            original=a;target=BackgroundTaskTarget.resolveExplicitSelection(OWNER,NativeAppGoal.XIAOMI_PACKAGE,
                    Collections.singleton(NativeAppGoal.XIAOMI_PACKAGE),a.profile);
            selection=new BackgroundSession.Selection(target,true,false);goal=target.nativeGoal;
            check(NativeXiaomiDetailScroll.ownerRequested(goal),"complete explicit preview OWNER accepted by existing goal parser");
            authorization=TaskAuthorization.parse(OWNER).forExecutionSelection(selection);gate=authorization.bind(a.frame.taskId);
            installed=new NativeAppEvidence.Installed(a.profile);String selected=NativeAppObservation.selectionSha(selection);
            Map<String,Object> c=copy(a.census),id=m(c.get("identity"));
            id.put("owner_sha256",goal.ownerSha256);id.put("execution_target_sha256",target.targetSha256);
            id.put("task_authorization_sha256",authorization.sha256);id.put("actual_selection_sha256",selected);
            id.put("native_goal_sha256",goal.contractSha256);
            // Separate explicit host geometry counterfactual for the existing
            // bounded continuation predicate. These remain hidden raw rows;
            // no retained node, label, NodeRef, or captured movement is invented.
            if(hiddenTopDelta!=0)for(String path:Arrays.asList("0/0/19","0/0/20","0/0/20/0","0/0/20/1")){
                Map<String,Object> r=row(c,path);List<?> box=(List<?>)r.get("bounds");
                r.put("bounds",Arrays.asList(((Number)box.get(0)).intValue(),((Number)box.get(1)).intValue()+hiddenTopDelta,
                        ((Number)box.get(2)).intValue(),((Number)box.get(3)).intValue()));
                check(Boolean.FALSE.equals(r.get("visible"))&&r.get("label")==null&&r.get("ref_signature_sha256")==null,
                        "host movement counterfactual preserves unavailable hidden-node references");
            }
            PixelNativeCensusEvidence p=a.unpersisted(c,a.pngBytes);proof=p.withPersistedReceipt(p.receiptBytes());
            NativeAppEvidence.Frame f=a.frame;
            frame=new NativeAppEvidence.Frame(f.taskId,goal.ownerSha256,target.targetSha256,authorization.sha256,selected,
                    f.observationId,f.packageName,f.generation,f.treeSha,f.stateSha,f.screenshotSha,
                    hash("host authority frame source "+f.sourceRecordSha),hash("host authority completion "+f.completionFrameSha),
                    f.displayId,f.windowId,f.rotation,f.width,f.height,f.left,f.top,f.right,f.bottom,f.capturedElapsedMs,
                    f.nodesTruncated,f.collectionComplete,f.nodes,f.windowType,f.metadataObserved,f.profileWindow,null,proof);
            check(frame.nodes.size()==a.frame.nodes.size()&&frame.nodes.get(0)==a.frame.nodes.get(0),
                    "every retained original Node object retained; only explicit host identity is rebound");
            if(hiddenTopDelta==0)check(XiaomiTradeInDetailReplay.rows(c).equals(XiaomiTradeInDetailReplay.rows(a.census)),"all complete raw node fields unchanged by host OWNER binding");
        }
        NativeAppSession session()throws Exception{
            return new NativeAppSession(frame.taskId,gate,selection,installed,frame.selectionSha,frame.generation,frame.displayId,
                    ()->{},(name,value)->{Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);r.put("value",value);journal.add(r);});
        }
    }
    static Map<String,Object> visibleCounterfactual(XiaomiTradeInDetailReplay.Actual a){
        Map<String,Object> c=copy(a.census);
        String[] paths={"0/0/19","0/0/20","0/0/20/0","0/0/20/1"};
        String[] labels={"已选","Xiaomi路由器AX3000T X1","Xiaomi路由器AX3000T "," X1"};
        for(int i=0;i<paths.length;i++){
            Map<String,Object> r=row(c,paths[i]);List<?> old=(List<?>)r.get("bounds");
            r.put("bounds",Arrays.asList(((Number)old.get(0)).intValue(),2400,((Number)old.get(2)).intValue(),2480));
            r.put("visible",true);r.put("label",labels[i]);r.put("ref_signature_sha256",hash("explicit synthetic visible ref "+paths[i]));
        }return c;
    }
    static NativeActionSnapshotCheck.Snapshot snap(NativeActionSnapshotCheck.Snapshot source,Map<String,Object> c,long clock){
        Map<String,Object> env=new TreeMap<String,Object>(source.env);env.put("captured_elapsed_ms",clock);
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>(rows(c).values());env.put("visited",nodes.size());
        return new NativeActionSnapshotCheck.Snapshot(env,nodes);
    }
    static NativeActionSnapshotCheck.Intent intent(NativeActionSnapshotCheck.Snapshot s,long started){
        Map<String,Object> identity=new TreeMap<String,Object>();
        for(String k:NativeActionSnapshotCheck.PROFILE_AUTHORITY)identity.put(k,s.env.get(k));
        NativeActionSnapshotCheck.Node n=s.node("0/0/20");
        return new NativeActionSnapshotCheck.Intent(NativeActionSnapshotCheck.PREVIEW_SKU,NativeAppGoal.XIAOMI_PACKAGE,n.path,n.label,
                (String)n.v.get("ref_signature_sha256"),hash("explicit host run").substring(0,32),"n999",hash("explicit host action"),
                NativeAppEvidence.fingerprint(history()),identity,started,started+7000);
    }
    static void noLayout(Map<String,Object> c){
        Map<String,NativeActionSnapshotCheck.Node> rows=rows(c);
        check(NativeActionSnapshotCheck.previewScrollContainer(rows)==null,"changed required semantic membership cannot offer scroll");
        check(NativeActionSnapshotCheck.previewVisibleSelector(rows)==null,"changed required semantic membership cannot offer click");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("baseline|candidate ORIGINAL155 ORIGINAL156 OUTPUT_JSON");
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"explicit mode");
        List<XiaomiTradeInDetailReplay.Actual> actual=new ArrayList<XiaomiTradeInDetailReplay.Actual>();
        String[][] fixtures={
            {args[1],"f177cf88b2b14b2d83c7705b4c962369","6","8d4f0e9d10616b8b4cff5007070168750794321bd60d79f1076efc957bce0c78","d1977205983e22eb41208590ef8e87ce922f5b654a0623080b32646ab8663307"},
            {args[1],"b49e1c6ba6a941ed93b6ae975f53bf5d","19","e7593a43140e1e4a687d10a9c735e7de898cc26bd522bab2ffede6a0cfc29f9d","0f80b85f27c5c22eda9b1d3a05d778a49655fb4f6d672c88876eb5d02d20b726"},
            {args[2],"bf008ec431f4404d8225c4de553191a1","6","d08fa7320a9c38e8ff2125677381bdabcda7357118de76ac21d3823f38ef0348","e635d18dab72803c731ebadaf2f841f7d33d3429bdc0557455497844b22bc26e"},
            {args[2],"69492d83c4c14a10a2c8ec281b2d7720","7","f7af889c30836799c793565f1e50d14451655d5e203dc94e5c19978c6170ab41","857ce5da34f0e931053f4119fa43b44312c422870d1ba78d191b4866f54d4d93"}
        };
        for(String[] f:fixtures){
            one("actual_"+f[1]+"_exact_PNG_receipt_Frame_and_navigation_mapping",()->{
                XiaomiTradeInDetailReplay.Actual a=new XiaomiTradeInDetailReplay.Actual(Paths.get(f[0]),f[1],Integer.parseInt(f[2]),f[3],f[4]);actual.add(a);
                NativeActionSnapshotCheck.Snapshot s=snapshot(a.proof);
                check(s.sha.equals(a.receipt.get("snapshot_sha256")),"full source snapshot agrees with original receipt");
                check(s.nodes.size()==106&&s.node("0").children==10&&s.node("0/0").children==26,"real 106/10/26 layout");
                check((candidate?"0/0/20":"0/0/16").equals(NativeActionSnapshotCheck.previewSelectorEntryPath(s.nodes)),
                        "baseline wrong path reproduced; candidate original selected container identified");
                NativeActionSnapshotCheck.Node scroll=NativeActionSnapshotCheck.previewScrollContainer(s.nodes);
                check(candidate?scroll!=null&&"0/0".equals(scroll.path):scroll==null,"candidate returns only the original visible ScrollView");
                check(NativeActionSnapshotCheck.previewVisibleSelector(s.nodes)==null,"actual clipped selector remains unavailable for click");
                check(!s.node("0/0/20").visible()&&s.node("0/0/20").label==null&&s.node("0/0/20").v.get("ref_signature_sha256")==null,
                        "no NodeRef or visible label synthesized for actual hidden entry");
                NativeXiaomiProductPage.Page p=NativeXiaomiProductPage.inspect(a.goal,a.frame);
                check(p.quote!=null&&"159".equals(p.quote.amountDecimal)&&p.clickIds.isEmpty()&&p.editValues.isEmpty(),"original 159 quote stays read-only");
                NativeAppEvidence.Installed installed=new NativeAppEvidence.Installed(a.profile);
                check(NativeXiaomiDetailScroll.offer(a.goal,installed,a.frame,p)==null,"actual quote OWNER cannot acquire preview disclosure");
                check(NativeXiaomiPreviewNavigation.offer(a.goal,installed,a.frame,history(),null,2,true)==null,"history hashes alone do not elevate quote OWNER");
                NativeAppGoal preview=NativeAppGoal.parse(OWNER,NativeAppGoal.XIAOMI_PACKAGE);
                check(NativeXiaomiPreviewNavigation.offer(preview,installed,a.frame,history(),null,2,true)==null,"different preview OWNER cannot reuse original quote-bound Frame");
            });
        }
        check(actual.size()==4,"all four exact real frames restored");
        final XiaomiTradeInDetailReplay.Actual a=actual.get(2);
        one("host_authority_only_original_nodes_first_disclosure_and_Domain_boundaries",()->{
            HostAuthority h=new HostAuthority(a);NativeXiaomiProductPage.Page p=NativeXiaomiProductPage.inspect(h.goal,h.frame);
            NativeXiaomiDetailScroll.Offer offer=NativeXiaomiDetailScroll.offer(h.goal,h.installed,h.frame,p);
            check(offer!=null&&"0/0".equals(offer.scroll.path),"first disclosure selects only actual visible original scroll node");
            check(Boolean.FALSE.equals(offer.evidence().get("grants_service_dispatch"))&&Boolean.FALSE.equals(offer.evidence().get("opens_sku_panel")),"Offer is not dispatch or SKU success");
            Map<String,String> purposes=new TreeMap<String,String>();purposes.put(offer.scroll.id,NativeXiaomiDetailScroll.PURPOSE);
            NativeAppDomain d=new NativeAppDomain(h.frame,NativeXiaomiDetailScroll.PHASE,Collections.<String>emptySet(),
                    Collections.<String,String>emptyMap(),purposes,false,Collections.<String,Object>emptyMap(),null,
                    Collections.singletonList("host-only no actual action chain"),offer);
            d.requireCurrent(action(h.frame,"scroll",offer.scroll.id,offer.scroll.label,"forward",null));
            check(!d.resultReady&&d.clickIds.isEmpty(),"one disclosure offers no click or completed order");
            refuses(()->d.requireCurrent(action(h.frame,"scroll",offer.scroll.id,offer.scroll.label,"backward",null)));
            refuses(()->d.requireCurrent(action(h.frame,"click",offer.scroll.id,offer.scroll.label,null,null)));
            refuses(()->d.requireCurrent(action(h.frame,"click","n999","Xiaomi路由器AX3000T X1",null,null)));
            refuses(()->d.requireCurrent(action(h.frame,"done",null,null,null,"success")));
            check(NativeXiaomiPreviewNavigation.offer(h.goal,h.installed,h.frame,history(),null,2,true)==null,"no actual previous returned scroll means no continuation");
        });
        one("host_authority_only_production_Session_requires_actual_query_card_chain",()->{
            HostAuthority h=new HostAuthority(a);NativeAppSession session=h.session();session.observed(h.frame);
            NativeAppDomain d=session.domain();
            check(d.clickIds.isEmpty()&&d.detailScroll==null&&d.preview==null&&!d.resultReady,"Session does not adopt host history values or manufacture prior effects");
            check(!h.journal.isEmpty(),"real production Session journal path exercised using memory-only port");
            String run=hash("host no history run").substring(0,32);
            for(NativeAppEvidence.Node n:h.frame.nodes)if(n.clickable){
                ActionDecision click=action(h.frame,"click",n.id,n.label,null,null);
                refuses(()->session.beforeModelAction(1,click,run,h.frame.capturedElapsedMs+1));break;
            }
            session.retire();refuses(()->session.observed(h.frame));
        });
        one("host_authority_only_actual_unchanged_detail_pair_cannot_repeat_scroll",()->{
            HostAuthority first=new HostAuthority(actual.get(2)),next=new HostAuthority(actual.get(3));
            check(row(actual.get(2).census,"0/0/20").get("bounds").equals(row(actual.get(3).census,"0/0/20").get("bounds")),"actual pair has no selector movement");
            check(NativeXiaomiPreviewNavigation.offer(next.goal,next.installed,next.frame,history(),first.frame,2,true)==null,"motionless original pair supplies no repeat scroll");
        });
        one("synthetic_hidden_movement_existing_bounded_continuation_Domain",()->{
            HostAuthority first=new HostAuthority(actual.get(2)),next=new HostAuthority(actual.get(3),-100);
            NativeXiaomiPreviewNavigation.Offer offer=NativeXiaomiPreviewNavigation.offer(next.goal,next.installed,next.frame,history(),first.frame,2,true);
            check(candidate?offer!=null:offer==null,"baseline count mismatch blocks hypothetical continuation; candidate classifies the preserved exact roles");
            if(!candidate)return;
            check(offer.scroll()&&"0/0".equals(offer.node.path)&&Boolean.FALSE.equals(offer.evidence().get("grants_service_dispatch")),
                    "only original visible ScrollView may be offered; history is not dispatch authority");
            Map<String,String> purposes=new TreeMap<String,String>();purposes.put(offer.node.id,offer.purpose);
            NativeAppDomain d=new NativeAppDomain(next.frame,NativeXiaomiPreviewNavigation.PHASE,Collections.<String>emptySet(),
                    Collections.<String,String>emptyMap(),purposes,false,Collections.<String,Object>emptyMap(),null,
                    Collections.singletonList("explicit host movement only"),null,offer);
            d.requireCurrent(action(next.frame,"scroll",offer.node.id,offer.node.label,"forward",null));
            check(d.clickIds.isEmpty()&&!d.resultReady,"continuation remains a read-oriented scroll, not selector click or order result");
            refuses(()->d.requireCurrent(action(next.frame,"click",offer.node.id,offer.node.label,null,null)));
            refuses(()->d.requireCurrent(action(next.frame,"done",null,null,null,"success")));
            check(NativeXiaomiPreviewNavigation.offer(next.goal,next.installed,next.frame,history(),first.frame,0,true)==null,
                    "spent existing additional-scroll budget remains closed");
            check(NativeXiaomiPreviewNavigation.offer(next.goal,next.installed,next.frame,history(),first.frame,2,false)==null,
                    "original returned-scroll admission remains mandatory");
        });
        if(candidate){
            String[][] bad={{"0/0/6","text","Xiaomi路由器AX3000"},{"0/0/19","text","推荐"},{"0/0/20/0","text","Xiaomi路由器AX3000"},
                    {"0/0/20/1","text"," X2"},{"0/0/18/2","text","立即购买"},{"0/0/14","parent_class","android.view.ViewGroup"},
                    {"0/0/20","class","android.widget.TextView"},{"0/0/6","package","example.foreign"}};
            for(String[] b:bad)one("synthetic_required_role_negative_"+b[0].replace('/','_')+"_"+b[1],()->{
                Map<String,Object> c=copy(a.census);row(c,b[0]).put(b[1],b[2]);noLayout(c);
            });
            one("synthetic_incomplete_child_or_wrong_window_never_classifies",()->{
                Map<String,Object> c=copy(a.census);XiaomiTradeInDetailReplay.rows(c).remove(row(c,"0/0/18/2"));noLayout(c);
                c=copy(a.census);row(c,"0/0/20/1").put("window_id",a.frame.windowId+1);noLayout(c);
                c=copy(a.census);row(c,"0/0/20").put("action_click",false);noLayout(c);
                c=copy(a.census);row(c,"0/0/19").put("enabled",false);noLayout(c);
            });
            one("synthetic_unrelated_complete_root_leaf_count_does_not_change_role",()->{
                Map<String,Object> c=copy(a.census),extra=new LinkedHashMap<String,Object>(row(c,"0/0/14"));
                row(c,"0").put("children",11);extra.put("path","0/10");extra.put("parent_class","android.widget.FrameLayout");
                extra.put("text","explicit host unrelated label");extra.put("label","explicit host unrelated label");XiaomiTradeInDetailReplay.rows(c).add(extra);
                NativeActionSnapshotCheck.Snapshot s=snap(snapshot(a.proof),c,a.frame.capturedElapsedMs);
                check(s.nodes.size()==107&&"0/0/20".equals(NativeActionSnapshotCheck.previewSelectorEntryPath(s.nodes)),"semantic roles survive explicit complete harmless sibling variation");
                check(NativeActionSnapshotCheck.previewVisibleSelector(s.nodes)==null,"extra marketing row never makes hidden selector visible");
            });
        }
        one("synthetic_visible_geometry_only_whole_snapshot_comparison_never_dispatches",()->{
            NativeActionSnapshotCheck.Snapshot original=snapshot(a.proof);Map<String,Object> visible=visibleCounterfactual(a);
            long first=a.frame.capturedElapsedMs,start=first+100,now=start+1;
            NativeActionSnapshotCheck.Snapshot old=snap(original,visible,first),fresh=snap(original,visible,now);
            check((NativeActionSnapshotCheck.previewVisibleSelector(old.nodes)!=null)==candidate,"only explicit host visibility counterfactual can exercise visible selector equality");
            NativeActionSnapshotCheck.Intent intent=intent(old,start);
            if(!candidate){refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh,now));return;}
            Map<String,Object> proof=NativeActionSnapshotCheck.compare(intent,old,fresh,now);
            check(Boolean.FALSE.equals(proof.get("grants_dispatch"))&&Boolean.FALSE.equals(proof.get("business_verified")),"pure comparator result grants no action or business success");
            check(Boolean.TRUE.equals(proof.get("live_node_chain_window_and_one_effect_recheck_required")),"real current NodeRef/lease/one-effect checks still required");
            for(String[] b:new String[][]{{"0/0/6","text","wrong model"},{"0/0/20/1","text"," X2"},{"0/0/20","ref_signature_sha256",hash("different ref")},
                    {"0/0/20","label","购物车"},{"0/0/2","description","149元划线价199元"}}){
                Map<String,Object> changed=copy(visible);row(changed,b[0]).put(b[1],b[2]);
                refuses(()->NativeActionSnapshotCheck.compare(intent,old,snap(original,changed,now),now));
            }
            Map<String,Object> changed=copy(visible);row(changed,"0/0/20").put("visible",false);
            refuses(()->NativeActionSnapshotCheck.compare(intent,old,snap(original,changed,now),now));
            for(String k:Arrays.asList("owner_sha256","target_sha256","profile_task_token_id","window_id","display_id")){
                Map<String,Object> env=new TreeMap<String,Object>(fresh.env);
                env.put(k,k.endsWith("_id")&&!k.contains("token")?Integer.valueOf(((Number)env.get(k)).intValue()+1):k.contains("token")?"00000000-0000-4000-8000-000000000099":hash("wrong identity"));
                refuses(()->NativeActionSnapshotCheck.compare(intent,old,new NativeActionSnapshotCheck.Snapshot(env,new ArrayList<NativeActionSnapshotCheck.Node>(fresh.nodes.values())),now));
            }
            refuses(()->NativeActionSnapshotCheck.compare(intent,old,snap(original,visible,start+7000),start+7000));
            check(!NativeXiaomiOrderPreviewProtocol.safeTargetLabel("加入购物车")&&!NativeXiaomiOrderPreviewProtocol.safeTargetLabel("提交订单"),"existing transaction boundary unchanged");
        });
        for(XiaomiTradeInDetailReplay.Actual original:actual)one("original_"+original.id+"_bytes_unchanged",()->original.unchanged());
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi157-detail-preview-navigation-replay.v1");out.put("passed",passed);
        out.put("mode",args[0]);out.put("case_count",cases.size());out.put("assertions",assertions+XiaomiTradeInDetailReplay.assertions);out.put("cases",cases);
        out.put("actual_original_observations",XiaomiTradeInDetailReplay.observations);out.put("phone_operations",0);out.put("input_api_invoked",false);
        out.put("native_model_executed",false);out.put("host_authority_and_visible_geometry_are_explicit_counterfactuals",true);
        out.put("actual_preview_owner_or_scroll_capture_claimed",false);out.put("sku_reader_qualified",false);out.put("order_confirmation_reached",false);out.put("business_success_claimed",false);
        Files.write(Paths.get(args[3]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(out).toString());if(!passed)throw new AssertionError("navigation replay failed");
    }
}
