package org.trillionnium.hepta.local;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import org.json.JSONObject;

/** Original 26-child frames are read without changing any capture or authority.
 * Subsequent scroll/visible-selector states are explicitly synthetic fixtures.
 * No phone, model, service dispatch, actual new pixels, SKU or order is proved. */
public final class TradeInNavigationReplayHostTest {
    private static final String TITLE="Xiaomi路由器AX3000T",ENTRY="0/0/20",HINT="0/0/19";
    private static int assertions;
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    private interface Work {void run()throws Exception;}
    private interface Change {void run(Synthetic source)throws Exception;}
    private static Map<String,Object> map(Object... pairs){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        for(int i=0;i<pairs.length;i+=2)out.put((String)pairs[i],pairs[i+1]);return out;
    }
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static void one(String name,Work work)throws Exception{
        int before=assertions;work.run();cases.add(map("name",name,"passed",true,"assertions",assertions-before));
    }
    private static void refuses(Work work)throws Exception{
        boolean denied=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException expected){denied=true;}
        check(denied,"original production boundary must reject");
    }
    private static String hash(String value){return NativeAppEvidence.hash(value);}
    private static Map<String,Object> history(){return map("query_sha256",hash("EXPLICIT HOST QUERY HISTORY"),"card_detail_sha256",hash("EXPLICIT HOST CARD HISTORY"));}
    @SuppressWarnings("unchecked") private static Map<String,Object> object(Object value){return (Map<String,Object>)value;}
    @SuppressWarnings("unchecked") private static List<Map<String,Object>> list(Object value){return (List<Map<String,Object>>)value;}
    private static int number(Map<String,Object> value,String key){return ((Number)value.get(key)).intValue();}
    private static String text(Map<String,Object> value,String key){return (String)value.get(key);}
    private static Set<String> directions(Map<String,Object> row){
        Set<String> values=new TreeSet<String>();String raw=text(row,"scroll_actions");
        String prefix=ObservedScrollActions.SCHEMA+"|observed";
        if(raw.length()>prefix.length())values.addAll(Arrays.asList(raw.substring(prefix.length()+1).split("\\|")));
        return values;
    }
    private static NativeAppEvidence.Installed installed(TradeInDetailReplayHostTest.Original original){
        return original.installed;
    }
    private static Map<String,NativeActionSnapshotCheck.Node> nodeRows(List<Map<String,Object>> raw){
        Map<String,NativeActionSnapshotCheck.Node> result=new TreeMap<String,NativeActionSnapshotCheck.Node>();
        for(Map<String,Object> value:raw){NativeActionSnapshotCheck.Node node=new NativeActionSnapshotCheck.Node(value);check(result.put(node.path,node)==null,"unique complete raw path");}
        return result;
    }
    private static final class Synthetic {
        final TradeInDetailReplayHostTest.Original original;
        final Map<String,Object> census,identity,clocks;
        final List<Map<String,Object>> raw;
        final Map<String,String> trees=new TreeMap<String,String>(),ids=new TreeMap<String,String>();
        final String observation=hash("EXPLICIT SYNTHETIC NAVIGATION "+UUID.randomUUID()).substring(0,32);
        final long at;
        PixelNativeCensusEvidence carrier;
        Synthetic(TradeInDetailReplayHostTest.Original original){
            this.original=original;at=original.meta.getLong("captured_elapsed_ms")+2000;
            census=original.receipt.getJSONObject("census").toMap();raw=list(census.get("nodes"));identity=object(census.get("identity"));
            census.put("profile_window",original.window.evidence());
            check(Arrays.equals(ObservationCaptureEvidence.canonicalBytes(census.get("profile_owner")),ObservationCaptureEvidence.canonicalBytes(NativeAppEvidence.profileActionIdentity(original.window))),"restore only original profile numeric API types");
            census.put("profile_owner",NativeAppEvidence.profileActionIdentity(original.window));
            census.put("read_started_elapsed_ms",at-2);census.put("read_completed_elapsed_ms",at-1);census.put("census_captured_elapsed_ms",at-2);
            identity.put("app_tree_sha256",hash("EXPLICIT SYNTHETIC TREE "+observation));
            identity.put("observation_state_sha256",hash("EXPLICIT SYNTHETIC STATE "+observation));
            for(NativeAppEvidence.Node n:original.projection){trees.put(n.path,n.signature);ids.put(n.path,n.id);}
            clocks=map("request_started_elapsed_ms",at-3,"request_deadline_elapsed_ms",at+1000,
                    "sample_graph_started_elapsed_ms",at-2,"sample_graph_completed_elapsed_ms",at-1,
                    "capture_requested_elapsed_ms",at,"screenshot_callback_elapsed_ms",at+1,
                    "pair_graph_started_elapsed_ms",at+2,"pair_graph_completed_elapsed_ms",at+3,"pair_sealed_elapsed_ms",at+4,
                    "png_encode_started_elapsed_ms",at+5,"png_encode_completed_elapsed_ms",at+6,"png_persisted_and_hashed_elapsed_ms",at+7,
                    "publication_check_started_elapsed_ms",at+8,"publication_check_completed_elapsed_ms",at+9,"proof_copied_elapsed_ms",at+10);
        }
        Map<String,Object> row(String path){for(Map<String,Object> value:raw)if(path.equals(value.get("path")))return value;throw new IllegalArgumentException("missing synthetic path");}
        void rebind(String path){
            Map<String,Object> r=row(path);String tree=hash("EXPLICIT SYNTHETIC NODE "+observation+" "+new JSONObject(r));
            trees.put(path,tree);
            r.put("ref_signature_sha256",hash(ObservedImeEnter.ABSENT.bindFreshness(ObservedScrollActions.observed(directions(r)).bindFreshness(tree),false,null)));
        }
        void hidden(int top){
            int bottom=((Number)((List<?>)row("0/0").get("bounds")).get(3)).intValue();
            for(String path:Arrays.asList(HINT,ENTRY,ENTRY+"/0",ENTRY+"/1")){
                Map<String,Object> r=row(path);List<?> b=(List<?>)r.get("bounds");
                r.put("bounds",Arrays.asList(b.get(0),top,b.get(2),bottom));r.put("visible",false);r.put("label",null);r.put("ref_signature_sha256",null);
                trees.remove(path);ids.remove(path);
            }
        }
        void visible(){
            int index=900;
            for(String path:Arrays.asList(HINT,ENTRY,ENTRY+"/0",ENTRY+"/1")){
                Map<String,Object> r=row(path);List<?> b=(List<?>)r.get("bounds");
                r.put("bounds",Arrays.asList(b.get(0),2300,b.get(2),2350));r.put("visible",true);
                r.put("label",ObservedTargetLabels.project(ENTRY.equals(path)?TITLE+" X1":text(r,"text").trim()));
                ids.put(path,"n"+index++);rebind(path);
            }
        }
        NativeAppEvidence.Frame frame(){
            List<NativeAppEvidence.Node> retained=new ArrayList<NativeAppEvidence.Node>();int count=0;
            for(Map<String,Object> r:raw)if(r.get("ref_signature_sha256")!=null){
                count++;String path=text(r,"path");if(!ids.containsKey(path)||!trees.containsKey(path))continue;
                List<?> b=(List<?>)r.get("bounds");
                retained.add(new NativeAppEvidence.Node(ids.get(path),text(r,"package"),text(r,"class"),text(r,"view_id"),text(r,"text"),text(r,"description"),path,text(r,"parent_class"),trees.get(path),
                        ObservedTargetLabels.project(text(r,"label")),((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                        Boolean.TRUE.equals(r.get("enabled")),Boolean.TRUE.equals(r.get("password")),Boolean.TRUE.equals(r.get("clickable")),Boolean.TRUE.equals(r.get("editable")),Boolean.TRUE.equals(r.get("scrollable")),
                        (Boolean)r.get("selected"),(Boolean)r.get("checkable"),(Boolean)r.get("checked"),directions(r)));
            }
            census.put("retained",count);
            carrier=PixelNativeCensusEvidence.fromCapturedGraph(census,observation,at,original.receipt.getString("installed_set_sha256"),original.png,clocks);
            carrier=carrier.withPersistedReceipt(carrier.receiptBytes());
            Map<String,Object> b=object(carrier.completeReceipt().get("binding"));
            return new NativeAppEvidence.Frame(text(b,"task_id"),text(b,"owner_sha256"),text(b,"execution_target_sha256"),text(b,"task_authorization_sha256"),text(b,"actual_selection_sha256"),
                    observation,text(b,"package"),text(b,"background_generation"),text(b,"app_tree_sha256"),text(b,"observation_state_sha256"),text(b,"screen_sha256"),
                    hash("EXPLICIT SYNTHETIC RECORD "+observation),hash("EXPLICIT SYNTHETIC COMPLETION "+observation),number(b,"display_id"),number(b,"window_id"),number(b,"rotation"),number(b,"width"),number(b,"height"),
                    number(b,"left"),number(b,"top"),number(b,"right"),number(b,"bottom"),at,false,true,retained,1,true,original.window,null,carrier);
        }
        NativeActionSnapshotCheck.Snapshot snapshot()throws Exception{
            if(carrier==null)frame();Field field=PixelNativeCensusEvidence.class.getDeclaredField("snapshot");field.setAccessible(true);
            return (NativeActionSnapshotCheck.Snapshot)field.get(carrier);
        }
    }
    private static NativeXiaomiPreviewNavigation.Offer offer(Synthetic source,NativeAppEvidence.Frame previous,int remaining,boolean scroll){
        return NativeXiaomiPreviewNavigation.offer(source.original.goal,installed(source.original),source.frame(),history(),previous,remaining,scroll);
    }
    private static void mutation(String name,TradeInDetailReplayHostTest.Original original,Change change)throws Exception{
        one(name,()->{Synthetic source=new Synthetic(original);source.visible();change.run(source);
            try{check(offer(source,null,0,false)==null,"changed current visible selector must not be offered");}
            catch(IllegalArgumentException|IllegalStateException expected){check(true,"complete source rejected upstream");}});
    }
    private static NativeActionSnapshotCheck.Snapshot fresh(NativeActionSnapshotCheck.Snapshot old,long at,String changed){
        Map<String,Object> env=new LinkedHashMap<String,Object>(old.env);env.put("captured_elapsed_ms",at);
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(NativeActionSnapshotCheck.Node n:old.nodes.values()){
            Map<String,Object> value=new LinkedHashMap<String,Object>(n.v);if(n.path.equals(changed))value.put("text",n.text+" CHANGED");
            nodes.add(new NativeActionSnapshotCheck.Node(value));
        }
        return new NativeActionSnapshotCheck.Snapshot(env,nodes);
    }
    public static void main(String[] args)throws Exception{
        Path task=Paths.get(args[0]),output=Paths.get(args[1]);
        List<TradeInDetailReplayHostTest.Original> originals=new ArrayList<TradeInDetailReplayHostTest.Original>();
        for(int ordinal=7;ordinal<=20;ordinal++){
            TradeInDetailReplayHostTest.Original original=new TradeInDetailReplayHostTest.Original(task,task.resolve(String.format(Locale.ROOT,"native-app-page-%04d.json",ordinal)));
            originals.add(original);
            one("original_"+ordinal+"_visible_scroll_only_hidden_selector_never_click",()->{
                NativeAppEvidence.Frame frame=original.frame();NativeXiaomiProductPage.Page page=NativeXiaomiProductPage.inspect(original.goal,frame);
                check(page.quote!=null,"original current visible quote recognized");
                NativeXiaomiDetailScroll.Offer value=NativeXiaomiDetailScroll.offer(original.goal,installed(original),frame,page);
                check(value!=null&&value.before==frame&&"0/0".equals(value.scroll.path)&&frame.usable(value.scroll),"only original retained visible ScrollView is offered");
                check(value.directions.equals(new TreeSet<String>(Arrays.asList("forward","down"))),"exact original observed scroll actions");
                check(Boolean.FALSE.equals(value.evidence().get("opens_sku_panel"))&&Boolean.FALSE.equals(value.evidence().get("business_success")),"offer never claims SKU or completion");
                check(NativeXiaomiPreviewNavigation.offer(original.goal,installed(original),frame,history(),null,0,false)==null,"original hidden 19/20 cannot be clicked");
                Map<String,NativeActionSnapshotCheck.Node> rows=nodeRows(list(original.receipt.getJSONObject("census").toMap().get("nodes")));
                check(NativeXiaomiPreviewNavigation.visibleEntry(rows)==null,"shared currentness predicate rejects original hidden selector");
                original.unchanged();
            });
        }
        final TradeInDetailReplayHostTest.Original original=originals.get(0);
        one("synthetic_fresh_visible_selector_requires_full_projection_and_preserves_owner",()->{
            Synthetic source=new Synthetic(original);source.visible();NativeAppEvidence.Frame after=source.frame(),before=original.frame();
            NativeXiaomiPreviewNavigation.Offer value=NativeXiaomiPreviewNavigation.offer(original.goal,installed(original),after,history(),before,2,true);
            check(value!=null&&!value.scroll()&&ENTRY.equals(value.node.path)&&"n901".equals(value.node.id),"only current retained visible 20 selector is offered");
            check(value.before==after&&after.usable(value.node)&&after.nodes.contains(value.node),"no offscreen NodeRef promotion outside explicit host fixture");
            check(Boolean.FALSE.equals(value.evidence().get("selected_variant_verified"))&&Boolean.FALSE.equals(value.evidence().get("order_submission_authorized")),"visible selector still not selected SKU or checkout authorization");
            NativeXiaomiDetailScroll.Offer disclosure=NativeXiaomiDetailScroll.offer(original.goal,installed(original),before,NativeXiaomiProductPage.inspect(original.goal,before));
            Map<String,Object> observed=NativeXiaomiDetailScroll.capturedAfter(disclosure,after,before.capturedElapsedMs+1000);
            check(Boolean.FALSE.equals(observed.get("next_action_authorized")),"fresh capture is not next-action authority");
            refuses(()->NativeXiaomiDetailScroll.capturedAfter(disclosure,before,before.capturedElapsedMs));
            refuses(()->NativeXiaomiDetailScroll.capturedAfter(disclosure,after,after.capturedElapsedMs));
            NativeAppGoal other=NativeAppGoal.parse("在小米商城查询AX3000T的价格",NativeAppGoal.XIAOMI_PACKAGE);
            check(NativeXiaomiPreviewNavigation.offer(other,installed(original),after,history(),before,2,true)==null,"other owner cannot use the current selector");
        });
        one("synthetic_hidden_progress_offers_only_bounded_visible_scroll",()->{
            NativeAppEvidence.Frame before=original.frame();Synthetic source=new Synthetic(original);
            int top=((Number)((List<?>)source.row(ENTRY).get("bounds")).get(1)).intValue();source.hidden(top-100);
            NativeXiaomiPreviewNavigation.Offer value=offer(source,before,2,true);
            check(value!=null&&value.scroll()&&"0/0".equals(value.node.path),"actual downward movement allows only observed visible container");
            check(offer(source,before,0,true)==null&&offer(source,before,3,true)==null&&offer(source,before,2,false)==null,"same finite model scroll budget retained");
            check(offer(source,null,2,true)==null,"prior original observation required");
            source.hidden(top);check(offer(source,before,2,true)==null,"motionless scroll cannot be replayed");
            source.hidden(top+1);check(offer(source,before,2,true)==null,"reverse movement cannot be replayed");
        });
        mutation("synthetic_visible_wrong_model",original,s->{s.row(ENTRY+"/0").put("text","Xiaomi路由器AX6000");s.rebind(ENTRY+"/0");});
        mutation("synthetic_visible_wrong_quantity",original,s->{s.row(ENTRY+"/1").put("text"," X2");s.rebind(ENTRY+"/1");});
        mutation("synthetic_visible_wrong_heading",original,s->{s.row(HINT).put("text","推荐");s.rebind(HINT);});
        mutation("synthetic_visible_entry_without_ref",original,s->s.row(ENTRY).put("ref_signature_sha256",null));
        mutation("synthetic_visible_entry_not_retained",original,s->s.ids.remove(ENTRY));
        mutation("synthetic_visible_entry_ref_mismatch",original,s->s.row(ENTRY).put("ref_signature_sha256",hash("wrong full ref")));
        mutation("synthetic_visible_child_hidden",original,s->{s.row(ENTRY+"/0").put("visible",false);s.rebind(ENTRY+"/0");});
        mutation("synthetic_visible_entry_disabled",original,s->{s.row(ENTRY).put("enabled",false);s.rebind(ENTRY);});
        mutation("synthetic_visible_entry_password",original,s->{s.row(ENTRY).put("password",true);s.rebind(ENTRY);});
        mutation("synthetic_visible_entry_not_clickable",original,s->{s.row(ENTRY).put("action_click",false);s.rebind(ENTRY);});
        mutation("synthetic_visible_entry_offscreen",original,s->{s.row(ENTRY).put("bounds",Arrays.asList(190,3000,1110,3050));s.rebind(ENTRY);});
        mutation("synthetic_visible_heading_not_same_row",original,s->{s.row(HINT).put("bounds",Arrays.asList(62,2290,160,2340));s.rebind(HINT);});
        mutation("synthetic_unknown_scroll_layout",original,s->{s.row("0/0").put("children",25);s.rebind("0/0");});
        mutation("synthetic_unknown_root_layout",original,s->{s.row("0").put("children",11);s.rebind("0");});
        mutation("synthetic_foreign_hidden_package",original,s->s.row("0/0/18/2").put("package","com.other.shop"));
        mutation("synthetic_foreign_hidden_window",original,s->s.row("0/0/18/2").put("window_id",217));
        mutation("synthetic_missing_tradein_anchor",original,s->s.row("0/0/14").put("text","unknown promotion"));
        mutation("synthetic_tree_membership_changed",original,s->s.raw.remove(s.row("0/0/25/1")));
        one("synthetic_currentness_checks_same_20_target_whole_tree_and_profile",()->{
            Synthetic source=new Synthetic(original);source.visible();NativeXiaomiPreviewNavigation.Offer value=offer(source,null,0,false);
            check(value!=null&&!value.scroll(),"explicit current visible host fixture");
            NativeActionSnapshotCheck.Snapshot old=source.snapshot();Map<String,Object> identity=new TreeMap<String,Object>();
            for(String key:NativeActionSnapshotCheck.PROFILE_AUTHORITY)identity.put(key,old.env.get(key));
            long started=source.at+1,now=source.at+2;
            NativeActionSnapshotCheck.Intent intent=new NativeActionSnapshotCheck.Intent(NativeActionSnapshotCheck.PREVIEW_SKU,NativeAppGoal.XIAOMI_PACKAGE,ENTRY,value.node.label,
                    text(source.row(ENTRY),"ref_signature_sha256"),hash("SYNTHETIC RUN").substring(0,32),value.node.id,hash("SYNTHETIC ACTION"),value.historySha,identity,started,started+8000);
            Map<String,Object> compared=NativeActionSnapshotCheck.compare(intent,old,fresh(old,now,null),now);
            check(Boolean.FALSE.equals(compared.get("grants_dispatch"))&&Arrays.asList("0","0/0",ENTRY).equals(compared.get("checked_ancestors")),"new path remains pure whole-tree comparison without dispatch");
            refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh(old,now,"0/4/0"),now));
            refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh(old,now,ENTRY+"/1"),now));
            refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh(old,now,"0/0/18/2"),now));
            refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh(old,now,null),intent.deadline));
            Map<String,Object> wrong=new TreeMap<String,Object>(identity);wrong.put("profile_full_uid",1010486);
            NativeActionSnapshotCheck.Intent alien=new NativeActionSnapshotCheck.Intent(intent.purpose,intent.pkg,intent.path,intent.label,intent.refSha256,intent.run,intent.node,intent.actionSha,intent.historySha,wrong,intent.started,intent.deadline);
            refuses(()->NativeActionSnapshotCheck.compare(alien,old,fresh(old,now,null),now));
        });
        for(TradeInDetailReplayHostTest.Original value:originals)value.unchanged();
        Map<String,Object> result=map("schema","hepta.xiaomi-detail26-navigation-host.v1","all_pass",true,"case_count",cases.size(),"assertions",assertions,"cases",cases,
                "actual_original_frames",originals.size(),"actual_frames_scope","original current quote and visible ScrollView only; hidden selector rejected",
                "post_scroll_frames_are_synthetic",true,"original_png_reused_only_as_host_fixture",true,"phone_operations",0,"model_inference",false,
                "dispatch_executed",false,"actual_new_visible_sku_observed",false,"business_completion_verified",false,"originals_unchanged",true);
        Files.write(output,ObservationCaptureEvidence.canonicalBytes(result));
        System.out.println(new JSONObject(map("all_pass",true,"cases",cases.size(),"assertions",assertions,"output",output.toString())).toString());
    }
}
