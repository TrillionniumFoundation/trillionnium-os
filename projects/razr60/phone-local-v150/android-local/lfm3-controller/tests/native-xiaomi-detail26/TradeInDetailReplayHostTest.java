package org.trillionnium.hepta.local;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Read-only replay of exact original phone records, followed by explicitly
 * synthetic counterfactuals. No phone, inference, dispatch, clock renewal or
 * authority is exercised. Original receipts, PNGs and retained records are
 * independently hashed; the production constructors rebuild their exact bytes. */
public final class TradeInDetailReplayHostTest {
    private static final String MI=NativeAppGoal.XIAOMI_PACKAGE;
    private static final String TITLE="Xiaomi路由器AX3000T";
    private static final String PRICE="0/0/2",MIRROR=PRICE+"/0",RICH=MIRROR+"/0";
    private static final String NO_SCROLL=ObservedScrollActions.observed(Collections.<String>emptySet()).fingerprintInput();
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    private static int assertions;
    private interface Work {void run()throws Exception;}
    private interface Change {void run(Fixture f)throws Exception;}
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static void one(String name,Work body)throws Exception{
        body.run();cases.add(map("name",name,"passed",true));System.out.println("PASS "+name);
    }
    private static Map<String,Object> map(Object... pairs){
        Map<String,Object> result=new LinkedHashMap<String,Object>();
        for(int i=0;i<pairs.length;i+=2)result.put((String)pairs[i],pairs[i+1]);return result;
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> object(Object v){return (Map<String,Object>)v;}
    @SuppressWarnings("unchecked") private static List<Map<String,Object>> rows(Object v){return (List<Map<String,Object>>)v;}
    private static JSONObject json(Path p)throws Exception{return new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8));}
    private static String str(Map<String,Object> m,String k){return (String)m.get(k);}
    private static int num(Map<String,Object> m,String k){return ((Number)m.get(k)).intValue();}
    private static long lng(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    private static String hash(byte[] v){return ObservationCaptureEvidence.hash(v);}
    private static String hash(String v){return NativeAppEvidence.hash(v);}
    private static Map<String,Object> copy(Map<String,Object> v){return new JSONObject(v).toMap();}
    private static Set<String> directions(String s){
        String prefix=ObservedScrollActions.SCHEMA+"|observed";Set<String> out=new TreeSet<String>();
        if(!prefix.equals(s)&&!s.startsWith(prefix+"|"))throw new IllegalArgumentException("observed directions required");
        if(s.length()>prefix.length())out.addAll(Arrays.asList(s.substring(prefix.length()+1).split("\\|")));return out;
    }
    private static NativeAppEvidence.Node afterNode(JSONObject n){
        JSONObject pos=n.getJSONObject("native_tree_position"),selected=n.getJSONObject("native_selection_state");
        check(selected.getBoolean("observed")&&n.getBoolean("scroll_actions_observed"),"original observed native tuple");
        String text=n.optString("text",""),desc=n.optString("description","");
        String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:
                "derived".equals(n.optString("child_text_status"))?n.optString("child_text",""):"";
        JSONArray b=n.getJSONArray("bounds");Set<String> dirs=new TreeSet<String>();
        for(Object v:n.getJSONArray("scroll_directions").toList())dirs.add((String)v);
        return new NativeAppEvidence.Node(n.getString("id"),n.getString("package"),n.getString("class_name"),
                n.optString("view_id",""),text,desc,pos.getString("path"),pos.getString("parent_class"),
                n.getString("node_app_tree_sha256"),ObservedTargetLabels.project(label),
                b.getInt(0),b.getInt(1),b.getInt(2),b.getInt(3),n.optBoolean("enabled",true),n.optBoolean("password",false),
                n.optBoolean("clickable",false),n.optBoolean("editable",false),n.optBoolean("scrollable",false),
                selected.getBoolean("selected"),selected.getBoolean("checkable"),selected.getBoolean("checked"),dirs);
    }
    static final class Original {
        final Path task,pagePath,framePath,receiptPath,pngPath;
        final JSONObject page,meta,after,receipt;
        final byte[] receiptBytes,frameBytes,pngBytes;
        final NativeAppGoal goal;
        final NativeAppEvidence.Installed installed;
        final WindowOwnership window;
        final PixelNativeCensusEvidence.Png png;
        final List<NativeAppEvidence.Node> projection=new ArrayList<NativeAppEvidence.Node>();
        final Map<String,NativeAppEvidence.Node> byPath=new TreeMap<String,NativeAppEvidence.Node>();
        final String observation;
        Original(Path task,Path path)throws Exception{
            this.task=task;pagePath=path;page=json(path);meta=page.getJSONObject("frame");
            observation=meta.getString("observation_id");check(observation.matches("[0-9a-f]{32}"),"exact original id");
            goal=NativeAppGoal.parse(json(task.resolve("owner.json")).getString("instruction"),MI);
            check(goal!=null&&goal.ownerSha256.equals(meta.getString("owner_sha256")),"original owner exact");
            framePath=task.resolve("native-app-frame-"+observation+".json");frameBytes=Files.readAllBytes(framePath);after=json(framePath);
            JSONObject summary=meta.getJSONObject("pixels_native_census");
            check(summary.getString("receipt_file").equals(observation+"-pixels-native-census.json"),"exact original receipt name");
            receiptPath=task.resolve(summary.getString("receipt_file"));receiptBytes=Files.readAllBytes(receiptPath);receipt=json(receiptPath);
            check(hash(receiptBytes).equals(summary.getString("receipt_sha256")),"complete original receipt bytes");
            check(hash(frameBytes).equals(meta.getString("phone_observation_record_sha256")),"complete original published frame bytes");
            check(after.getString("observation_id").equals(observation),"same source observation id");
            check(receipt.getString("png_file").equals(observation+".png"),"exact original PNG name");
            pngPath=task.resolve(receipt.getString("png_file"));pngBytes=Files.readAllBytes(pngPath);
            try(InputStream input=Files.newInputStream(pngPath)){
                png=PixelNativeCensusEvidence.readPng(input,receipt.getInt("png_width"),receipt.getInt("png_height"));
            }
            check(hash(pngBytes).equals(png.sha256)&&png.sha256.equals(summary.getString("png_sha256"))
                    &&png.sha256.equals(after.getString("screen_sha256"))&&png.bytes==summary.getInt("png_bytes"),"complete original PNG binding");
            JSONObject target=page.getJSONObject("profile_target"),pi=target.getJSONObject("profile");
            ProfileIdentity profile=new ProfileIdentity(pi.getInt("user_id"),pi.getLong("user_serial"),pi.getInt("parent_user_id"),pi.getString("user_type"));
            Map<String,String> apks=new TreeMap<String,String>();for(String k:target.getJSONObject("apk_hashes").keySet())apks.put(k,target.getJSONObject("apk_hashes").getString(k));
            Set<String> signers=new TreeSet<String>();for(Object v:target.getJSONArray("signer_sha256").toList())signers.add((String)v);
            ProfileTarget installed=new ProfileTarget(profile,target.getInt("full_uid"),target.getString("package"),target.getString("component"),target.getLong("version_code"),apks,signers);
            this.installed=new NativeAppEvidence.Installed(installed);
            check(installed.sha256.equals(target.getString("target_identity_sha256")),"original installed profile target exact");
            JSONObject w=meta.getJSONObject("actual_profile_window");
            window=new WindowOwnership(installed,w.getString("generation"),w.getInt("display_id"),w.getInt("window_id"),w.getInt("task_id"),w.getInt("parent_task_id"),
                    w.getString("task_token_id"),w.getString("proof_id"),w.getInt("user_id"),w.getLong("user_serial"),w.getInt("full_uid"),w.getLong("observed_elapsed_ms"),w.getLong("expires_elapsed_ms"));
            check(window.sha256.equals(w.getString("proof_sha256")),"original window proof exact; no renewal");
            for(Object v:after.getJSONArray("nodes").toList()){
                NativeAppEvidence.Node n=afterNode(new JSONObject(object(v)));projection.add(n);check(byPath.put(n.path,n)==null,"unique original retained path");
            }
        }
        PixelNativeCensusEvidence carrier()throws Exception{
            Map<String,Object> typedCensus=receipt.getJSONObject("census").toMap();
            typedCensus.put("profile_window",window.evidence());
            check(Arrays.equals(ObservationCaptureEvidence.canonicalBytes(typedCensus),ObservationCaptureEvidence.canonicalBytes(receipt.getJSONObject("census").toMap())),"restore only original API numeric types");
            PixelNativeCensusEvidence p=PixelNativeCensusEvidence.fromCapturedGraph(typedCensus,observation,meta.getLong("captured_elapsed_ms"),
                    receipt.getString("installed_set_sha256"),png,receipt.getJSONObject("capture_stages").toMap());
            check(Arrays.equals(p.receiptBytes(),receiptBytes),"rebuilt production receipt equals every original byte");
            p=p.withPersistedReceipt(receiptBytes);
            check(Arrays.equals(ObservationCaptureEvidence.canonicalBytes(p.summary()),ObservationCaptureEvidence.canonicalBytes(meta.getJSONObject("pixels_native_census").toMap())),"original companion summary exact");
            Map<String,Object> published=new TreeMap<String,Object>(),binding=receipt.getJSONObject("binding").toMap();
            for(String k:"observation_id package owner_sha256 background_generation app_tree_sha256 observation_state_sha256 display_id window_id rotation width height left top right bottom captured_elapsed_ms profile_window screen_sha256".split(" "))published.put(k,binding.get(k));
            // JSON chooses Integer for this old elapsed value; the real
            // publication API boxes its long clock without changing its value.
            published.put("captured_elapsed_ms",Long.valueOf(meta.getLong("captured_elapsed_ms")));
            published.put("profile_window",window.evidence());
            p.requirePublished(published,after.getJSONObject("capture").toMap(),receipt.getJSONObject("census").getInt("visited"),projection.size());
            return p;
        }
        NativeAppEvidence.Frame frame()throws Exception{
            NativeAppEvidence.Frame f=build(receipt.getJSONObject("binding").toMap(),carrier(),projection,window,hash(frameBytes),meta.getString("completion_frame_sha256"));
            check(Arrays.equals(ObservationCaptureEvidence.canonicalBytes(f.evidence()),ObservationCaptureEvidence.canonicalBytes(meta.toMap())),"entire original Frame evidence exact");
            return f;
        }
        void unchanged()throws Exception{
            check(Arrays.equals(receiptBytes,Files.readAllBytes(receiptPath))&&Arrays.equals(frameBytes,Files.readAllBytes(framePath))
                    &&Arrays.equals(pngBytes,Files.readAllBytes(pngPath)),"original evidence unchanged after replay");
        }
        Map<String,Object> pins(){return map("page",pagePath.toString(),"observation_id",observation,"receipt_sha256",hash(receiptBytes),"frame_sha256",hash(frameBytes),"png_sha256",hash(pngBytes));}
    }
    private static NativeAppEvidence.Frame build(Map<String,Object> b,PixelNativeCensusEvidence carrier,List<NativeAppEvidence.Node> nodes,
            WindowOwnership window,String source,String completion){
        return new NativeAppEvidence.Frame(str(b,"task_id"),str(b,"owner_sha256"),str(b,"execution_target_sha256"),str(b,"task_authorization_sha256"),str(b,"actual_selection_sha256"),
                str(b,"observation_id"),str(b,"package"),str(b,"background_generation"),str(b,"app_tree_sha256"),str(b,"observation_state_sha256"),str(b,"screen_sha256"),source,completion,
                num(b,"display_id"),num(b,"window_id"),num(b,"rotation"),num(b,"width"),num(b,"height"),num(b,"left"),num(b,"top"),num(b,"right"),num(b,"bottom"),lng(b,"captured_elapsed_ms"),
                false,true,nodes,1,true,window,null,carrier);
    }
    /** In-memory counterfactual source. It cannot be represented as an original
     * capture: its changed receipt and node signatures are explicitly synthetic. */
    private static final class Fixture {
        final Original original;
        final Map<String,Object> census,binding,clocks;
        final List<Map<String,Object>> raw;
        final Set<String> rebind=new TreeSet<String>();
        Fixture(Original original){
            this.original=original;census=original.receipt.getJSONObject("census").toMap();raw=rows(census.get("nodes"));
            census.put("profile_window",original.window.evidence());
            binding=original.receipt.getJSONObject("binding").toMap();clocks=original.receipt.getJSONObject("capture_stages").toMap();
        }
        Map<String,Object> row(String path){for(Map<String,Object> r:raw)if(path.equals(r.get("path")))return r;throw new IllegalArgumentException("counterfactual source path missing");}
        void put(String path,String key,Object value){row(path).put(key,value);if(row(path).get("ref_signature_sha256")!=null)rebind.add(path);}
        void text(String path,String value){put(path,"text",value);if(row(path).get("ref_signature_sha256")!=null)put(path,"label",ObservedTargetLabels.project(value));}
        void description(String path,String value){put(path,"description",value);if(row(path).get("ref_signature_sha256")!=null)put(path,"label",ObservedTargetLabels.project(value));}
        void amount(String value,String compare){description(PRICE,value+"元划线价"+compare+"元");description(MIRROR,value+"元划线价"+compare+"元");text(RICH,"￥"+value+"0￥"+compare);}
        NativeAppEvidence.Frame frame(){
            List<NativeAppEvidence.Node> projection=new ArrayList<NativeAppEvidence.Node>();
            for(Map<String,Object> r:raw)if(r.get("ref_signature_sha256")!=null){
                String path=str(r,"path");NativeAppEvidence.Node originalNode=original.byPath.get(path);
                // A forged raw reference is not promoted to a retained node.
                // The production census count/projection checks must reject it.
                if(originalNode==null)continue;
                String tree=rebind.contains(path)?hash("EXPLICIT_SYNTHETIC_COUNTERFACTUAL\n"+new JSONObject(r).toString()):originalNode.signature;
                if(rebind.contains(path))r.put("ref_signature_sha256",hash(ObservedImeEnter.ABSENT.bindFreshness(ObservedScrollActions.observed(directions(str(r,"scroll_actions"))).bindFreshness(tree),false,null)));
                List<?> b=(List<?>)r.get("bounds");
                projection.add(new NativeAppEvidence.Node(originalNode.id,str(r,"package"),str(r,"class"),str(r,"view_id"),str(r,"text"),str(r,"description"),path,str(r,"parent_class"),tree,
                        ObservedTargetLabels.project(str(r,"label")),((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                        Boolean.TRUE.equals(r.get("enabled")),Boolean.TRUE.equals(r.get("password")),Boolean.TRUE.equals(r.get("clickable")),Boolean.TRUE.equals(r.get("editable")),Boolean.TRUE.equals(r.get("scrollable")),
                        (Boolean)r.get("selected"),(Boolean)r.get("checkable"),(Boolean)r.get("checked"),directions(str(r,"scroll_actions"))));
            }
            PixelNativeCensusEvidence value=PixelNativeCensusEvidence.fromCapturedGraph(census,original.observation,lng(binding,"captured_elapsed_ms"),original.receipt.getString("installed_set_sha256"),original.png,clocks);
            value=value.withPersistedReceipt(value.receiptBytes());
            return build(binding,value,projection,original.window,hash("EXPLICIT_SYNTHETIC_COUNTERFACTUAL_SOURCE"),hash("EXPLICIT_SYNTHETIC_COUNTERFACTUAL_COMPLETION"));
        }
    }
    private static NativeXiaomiProductPage.Page accepted(NativeAppGoal goal,NativeAppEvidence.Frame frame,String amount,String comparison){
        NativeXiaomiProductPage.Page p=NativeXiaomiProductPage.inspect(goal,frame);
        check(p.quote!=null&&"product_detail_quote".equals(p.phase),"current visible quote required: "+p.missing);
        check(amount.equals(p.quote.amountDecimal)&&comparison.equals(p.quote.comparisonAmountDecimal)&&TITLE.equals(p.quote.modelRaw),"amount/model derive from current visible descriptions");
        check(p.clickIds.isEmpty()&&p.editValues.isEmpty()&&p.purposes.isEmpty(),"read-only branch never offers actions");
        Map<String,Object> quote=p.quote.evidence(),membership=object(quote.get("same_product_membership"));
        check("sealed_pixel_native_scroll_trade_in_detail_mirrored_price_v1".equals(membership.get("shape")),"distinct pixel shape retains original capture kind");
        check(Boolean.FALSE.equals(membership.get("native_ax_capture_claimed"))&&frame.capture==null,"no invented native AX receipt");
        check(Boolean.FALSE.equals(membership.get("offscreen_selected_sku_or_quantity_used"))&&Boolean.FALSE.equals(membership.get("hidden_installment_used_as_amount")),"offscreen values never establish price, SKU or quantity");
        for(String flag:new String[]{"selected_sku_verified","delivery_address_verified","inventory_verified","final_checkout_price_verified","order_submitted","task_complete","promotions_deducted_from_amount"})
            check(Boolean.FALSE.equals(quote.get(flag)),"read-only quote boundary: "+flag);
        for(String flag:new String[]{"creates_node_reference","grants_action_authority"})check(Boolean.FALSE.equals(membership.get(flag)),"no reference/authority fabrication");
        check(((Number)membership.get("original_capture_elapsed_ms")).longValue()==frame.capturedElapsedMs,"original capture age remains unchanged");
        List<Map<String,Object>> sources=rows(quote.get("sources"));check(sources.size()==3,"exact visible title and parent/child price sources");
        String serialized=new JSONObject(quote).toString();check(!serialized.contains("\"amount_decimal\":\"49.67\""),"installment is not product price");
        check(!new JSONObject(p.modelView()).toString().contains(" X1"),"hidden selected quantity never enters model quote");
        return p;
    }
    private static void rejected(String name,Original original,Change change)throws Exception{
        one(name,()->{Fixture f=new Fixture(original);change.run(f);
            try{NativeXiaomiProductPage.Page p=NativeXiaomiProductPage.inspect(original.goal,f.frame());check(p.quote==null,"counterfactual unexpectedly quoted: "+name);check(p.clickIds.isEmpty()&&p.editValues.isEmpty(),"rejection never acquires action");}
            catch(IllegalArgumentException expected){check(expected.getMessage()!=null,"upstream complete-source rejection");}
        });
    }
    public static void main(String[] args)throws Exception{
        Path task=Paths.get(args[0]),output=Paths.get(args[1]);boolean baseline=args.length>2&&"--baseline".equals(args[2]);
        List<Original> originals=new ArrayList<Original>();List<Map<String,Object>> replays=new ArrayList<Map<String,Object>>();
        for(int ordinal=1;ordinal<=20;ordinal++){
            Path path=task.resolve(String.format(Locale.ROOT,"native-app-page-%04d.json",ordinal));JSONObject page=json(path);
            JSONObject meta=page.getJSONObject("frame"),summary=meta.optJSONObject("pixels_native_census");
            if(summary==null||summary.getInt("full_native_nodes")!=109)continue;
            Original original=new Original(task,path);originals.add(original);
            one("original_"+ordinal+"_exact_png_receipt_frame_replay",()->{
                NativeAppEvidence.Frame frame=original.frame();check(frame.nodes.size()==60,"exact original retained count");
                NativeXiaomiProductPage.Page p=NativeXiaomiProductPage.inspect(original.goal,frame);
                if(baseline)check(p.quote==null&&p.missing.contains("mirrored_price_and_direct_title_membership_required"),"baseline119 reproduces original blocker");
                else p=accepted(original.goal,frame,"159","199");
                replays.add(map("original",original.pins(),"captured_elapsed_ms",frame.capturedElapsedMs,"phase",p.phase,"missing",p.missing,"parsed",p.evidence()));original.unchanged();
            });
        }
        check(originals.size()==14,"all fourteen complete actual detail records included");
        if(!baseline){
            final Original o=originals.get(0);
            one("paired_current_amounts_are_not_hardcoded",()->{Fixture f=new Fixture(o);f.amount("167.5","219");accepted(o.goal,f.frame(),"167.5","219");});
            one("unrelated_hidden_address_is_not_a_quote_source",()->{Fixture f=new Fixture(o);f.text("0/0/22/1","HOST_COUNTERFACTUAL_UNRELATED_ADDRESS");NativeXiaomiProductPage.Page p=accepted(o.goal,f.frame(),"159","199");check(!new JSONObject(p.quote.evidence()).toString().contains("HOST_COUNTERFACTUAL_UNRELATED_ADDRESS"),"no address copied into quote");});
            rejected("parent_price_differs",o,f->f.description(PRICE,"149元划线价199元"));
            rejected("mirror_price_differs",o,f->f.description(MIRROR,"159元划线价209元"));
            rejected("price_description_loses_strike_semantics",o,f->f.description(PRICE,"159元199元"));
            rejected("rich_renderer_changed",o,f->f.text(RICH,"￥159￥199"));
            rejected("rich_renderer_other_price",o,f->f.text(RICH,"￥1490￥199"));
            rejected("visible_model_changed",o,f->f.text("0/0/6","Xiaomi路由器AX3000"));
            rejected("visible_model_removed",o,f->f.text("0/0/6",""));
            rejected("visible_second_product",o,f->f.text("0/4/0","Xiaomi路由器AX6000"));
            rejected("visible_equal_third_price",o,f->f.description("0/4/0","159元划线价199元"));
            rejected("hidden_equal_third_price",o,f->f.description("0/0/25/1","159元划线价199元"));
            rejected("hidden_currency_price",o,f->f.text("0/0/25/1","￥159"));
            rejected("hidden_other_model",o,f->f.text("0/0/20/0","Xiaomi路由器AX6000 "));
            rejected("hidden_exact_title_wrong_role",o,f->f.text("0/0/25/1",TITLE));
            rejected("hidden_installment_amount_changed",o,f->f.text("0/0/18/2","最高享3期免息，低至49.68元/期"));
            rejected("hidden_installment_plain_price",o,f->f.text("0/0/18/2","159元"));
            rejected("hidden_installment_visible",o,f->f.put("0/0/18/2","visible",true));
            rejected("hidden_installment_label_forged",o,f->f.put("0/0/18/2","label","49.67元"));
            rejected("hidden_installment_parent_other_role",o,f->f.put("0/0/18/2","parent_class","android.widget.FrameLayout"));
            rejected("hidden_installment_duplicate_child",o,f->f.put("0/0/18","children",4));
            rejected("hidden_installment_overlapping_child",o,f->f.put("0/0/18/2","bounds",Arrays.asList(300,2957,1064,2693)));
            rejected("hidden_selected_visible",o,f->f.put("0/0/20/0","visible",true));
            rejected("hidden_selected_reference_forged",o,f->f.row("0/0/20/0").put("ref_signature_sha256",hash("explicit synthetic forged ref")));
            rejected("hidden_quantity_changed",o,f->f.text("0/0/20/1"," X2"));
            rejected("hidden_heading_changed",o,f->f.text("0/0/19","推荐"));
            rejected("hidden_tradein_group_changed",o,f->f.text("0/0/14","限时促销"));
            rejected("hidden_tradein_clickability_changed",o,f->f.put("0/0/17","action_click",false));
            rejected("hidden_bounds_enter_visible_scroll",o,f->f.put("0/0/20/0","bounds",Arrays.asList(190,2400,590,2693)));
            rejected("unknown_25_child_layout",o,f->f.put("0/0","children",25));
            rejected("unknown_27_child_layout",o,f->f.put("0/0","children",27));
            rejected("census_missing_hidden_child",o,f->f.raw.remove(f.row("0/0/20/1")));
            rejected("census_duplicate_path",o,f->f.raw.add(copy(f.row("0/0/18/2"))));
            rejected("census_incomplete",o,f->f.census.put("complete",false));
            rejected("census_truncated",o,f->f.census.put("truncated",true));
            rejected("census_pending",o,f->f.census.put("pending",1));
            rejected("census_retained_count_changed",o,f->f.census.put("retained",59));
            rejected("ime_visible",o,f->f.census.put("ime_visibility","visible"));
            rejected("foreign_hidden_package",o,f->f.put("0/0/18/2","package","com.other.shop"));
            rejected("foreign_hidden_window",o,f->f.put("0/0/18/2","window_id",217));
            rejected("parent_price_hidden",o,f->f.put(PRICE,"visible",false));
            rejected("mirror_price_clickable",o,f->{f.put(MIRROR,"clickable",true);f.put(MIRROR,"action_click",true);});
            rejected("price_focused",o,f->f.put(PRICE,"focused",true));
            rejected("price_selected",o,f->f.put(PRICE,"selected",true));
            rejected("price_disabled",o,f->f.put(PRICE,"enabled",false));
            rejected("model_wrong_parent",o,f->f.put("0/0/6","parent_class","android.widget.FrameLayout"));
            rejected("model_clickable",o,f->{f.put("0/0/6","clickable",true);f.put("0/0/6","action_click",true);});
            rejected("government_promotion_changed",o,f->f.text("0/0/3","政府补贴至高减20%"));
            rejected("subsidy_plain_amount",o,f->f.text("0/0/2/1/0","99元"));
            rejected("footer_buy_removed",o,f->f.text("0/11/0","提交订单"));
            rejected("root_has_unobserved_child",o,f->f.put("0","children",13));
            rejected("scroll_no_longer_scrollable",o,f->{f.put("0/0","scrollable",false);f.put("0/0","scroll_actions",NO_SCROLL);});
            rejected("price_projection_signature_mismatch",o,f->f.row(PRICE).put("ref_signature_sha256",hash("explicit synthetic wrong binding")));
            one("other_owner_rejected_without_action",()->{
                NativeAppGoal other=NativeAppGoal.parse("在小米商城查询AX3000T的价格",MI);boolean denied=false;
                try{NativeXiaomiProductPage.inspect(other,o.frame());}catch(IllegalArgumentException expected){denied=true;}check(denied,"immutable other owner refused");
            });
            one("changed_persisted_receipt_bytes_rejected",()->{byte[] changed=o.receiptBytes.clone();changed[changed.length-1]^=1;boolean denied=false;
                PixelNativeCensusEvidence p=PixelNativeCensusEvidence.fromCapturedGraph(o.receipt.getJSONObject("census").toMap(),o.observation,o.meta.getLong("captured_elapsed_ms"),o.receipt.getString("installed_set_sha256"),o.png,o.receipt.getJSONObject("capture_stages").toMap());
                try{p.withPersistedReceipt(changed);}catch(IllegalArgumentException expected){denied=true;}check(denied,"exact actual receipt bytes required");});
        }
        Map<String,Object> report=map("schema","hepta.xiaomi-detail26-original-replay-host.v1","all_pass",true,"baseline119",baseline,
                "actual_original_frames",originals.size(),"case_count",cases.size(),"assertions",assertions,"cases",cases,"replays",replays,
                "mutation_scope","explicit in-memory counterfactuals; no changed phone evidence is claimed original","phone_operations",0,"model_inference",false,
                "android_runtime",false,"dispatch_executed",false,"business_completion_verified",false,"originals_unchanged",true);
        Files.write(output,ObservationCaptureEvidence.canonicalBytes(report));
        System.out.println(new JSONObject(map("all_pass",true,"cases",cases.size(),"assertions",assertions,"original_frames",originals.size(),"output",output.toString())).toString());
    }
}
