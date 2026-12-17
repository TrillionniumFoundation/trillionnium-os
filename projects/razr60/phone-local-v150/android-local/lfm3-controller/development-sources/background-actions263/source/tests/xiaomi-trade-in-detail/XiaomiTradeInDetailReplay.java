package org.trillionnium.hepta.local;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Read-only production reader replay against externally supplied original
 * phone records, PNG bytes, full census receipts, and immutable OWNER.
 * Explicit synthetic negative/robustness cases are not device observations. */
public final class XiaomiTradeInDetailReplay {
    interface Work { void run() throws Exception; }
    interface Change { void apply(Map<String,Object> census) throws Exception; }
    static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static final List<Map<String,Object>> observations=new ArrayList<Map<String,Object>>();
    static boolean candidate;
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void one(String name,Work w){
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);cases.add(r);int before=assertions;
        try{w.run();r.put("passed",true);}catch(Throwable t){r.put("passed",false);r.put("error",t.toString());t.printStackTrace();}
        r.put("assertions",assertions-before);
    }
    static void rejects(Work w)throws Exception{
        boolean rejected=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|IOException expected){rejected=true;}
        check(rejected,"production must refuse invalid or differently bound source");
    }
    @SuppressWarnings("unchecked") static Map<String,Object> m(Object v){return(Map<String,Object>)v;}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> rows(Map<String,Object> c){return(List<Map<String,Object>>)c.get("nodes");}
    static String s(Map<String,Object> v,String k){return(String)v.get(k);}
    static long n(Map<String,Object> v,String k){return((Number)v.get(k)).longValue();}
    static Map<String,Object> json(byte[] raw){
        String v=new String(raw,StandardCharsets.UTF_8);
        if(!Arrays.equals(raw,v.getBytes(StandardCharsets.UTF_8)))throw new IllegalArgumentException("exact UTF8 source required");
        return new JSONObject(v).toMap();
    }
    static Map<String,Object> read(Path p)throws Exception{return json(Files.readAllBytes(p));}
    static String sha(byte[] v)throws Exception{
        StringBuilder b=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(v))b.append(String.format(Locale.ROOT,"%02x",x&255));return b.toString();
    }
    static Object copy(Object value){
        if(value instanceof Map){Map<String,Object> r=new LinkedHashMap<String,Object>();for(Map.Entry<String,Object> e:m(value).entrySet())r.put(e.getKey(),copy(e.getValue()));return r;}
        if(value instanceof List){List<Object> r=new ArrayList<Object>();for(Object x:(List<?>)value)r.add(copy(x));return r;}return value;
    }
    static Map<String,Object> row(Map<String,Object> c,String path){
        for(Map<String,Object> r:rows(c))if(path.equals(r.get("path")))return r;throw new IllegalArgumentException("missing original path "+path);
    }
    static void text(Map<String,Object> c,String path,String value){Map<String,Object> r=row(c,path);r.put("text",value);r.put("label",value);}
    static void description(Map<String,Object> c,String path,String value){Map<String,Object> r=row(c,path);r.put("description",value);r.put("label",value);}
    static final class Actual {
        final Path directory;
        final String id;
        final Map<String,Object> phone,receipt,binding,census,timeline,originalFrame;
        final byte[] receiptBytes,pngBytes,phoneBytes;
        final ProfileTarget profile;
        final WindowOwnership ownership;
        final NativeAppGoal goal;
        final PixelNativeCensusEvidence proof;
        final NativeAppEvidence.Frame frame;
        Actual(Path dir,String observation,int page,String receiptSha,String pngSha)throws Exception{
            directory=dir;id=observation;
            phoneBytes=Files.readAllBytes(dir.resolve("native-app-frame-"+id+".json"));phone=json(phoneBytes);
            receiptBytes=Files.readAllBytes(dir.resolve(id+"-pixels-native-census.json"));receipt=json(receiptBytes);
            pngBytes=Files.readAllBytes(dir.resolve(id+".png"));binding=m(receipt.get("binding"));
            census=m(copy(receipt.get("census")));timeline=m(receipt.get("capture_stages"));
            originalFrame=m(read(dir.resolve(String.format("native-app-page-%04d.json",page))).get("frame"));
            goal=NativeAppGoal.parse(s(read(dir.resolve("owner.json")),"instruction"),s(binding,"package"));
            check(goal!=null&&goal.contractSha256.equals(binding.get("native_goal_sha256")),"exact original immutable goal");
            check(sha(receiptBytes).equals(receiptSha)&&sha(pngBytes).equals(pngSha),"externally pinned original census/PNG pair");
            check(sha(pngBytes).equals(receipt.get("png_sha256"))&&pngBytes.length==n(receipt,"png_bytes"),"original PNG hash and size");
            Map<String,Object> summary=m(phone.get("pixels_native_census"));
            check(receiptSha.equals(summary.get("receipt_sha256"))&&receiptBytes.length==n(summary,"receipt_bytes"),"original phone record references exact receipt bytes");
            check(id.equals(phone.get("observation_id"))&&id.equals(binding.get("observation_id"))&&id.equals(originalFrame.get("observation_id")),"one original observation");
            check(rows(census).size()==106&&n(census,"visited")==106&&n(census,"retained")==60,"actual complete 106/60 graph");
            profile=ProfileTarget.fromWire(s(m(phone.get("background_session")),"profile_target_wire"));
            Map<String,Object> window=m(census.get("profile_window"));
            ownership=new WindowOwnership(profile,s(window,"generation"),(int)n(window,"display_id"),(int)n(window,"window_id"),
                    (int)n(window,"task_id"),(int)n(window,"parent_task_id"),s(window,"task_token_id"),s(window,"proof_id"),
                    (int)n(window,"user_id"),n(window,"user_serial"),(int)n(window,"full_uid"),n(window,"observed_elapsed_ms"),n(window,"expires_elapsed_ms"));
            check(Objects.equals(ownership.evidence().get("proof_sha256"),window.get("proof_sha256")),"original historical window proof");
            Map<String,Object> typedOwner=NativeAppEvidence.profileActionIdentity(ownership);
            check(PixelNativeCensusEvidence.fingerprint(census.get("profile_window")).equals(PixelNativeCensusEvidence.fingerprint(ownership.evidence()))
                    &&PixelNativeCensusEvidence.fingerprint(census.get("profile_owner")).equals(PixelNativeCensusEvidence.fingerprint(typedOwner)),
                    "numeric rehydration changes no original window/owner facts");
            census.put("profile_window",ownership.evidence());census.put("profile_owner",typedOwner);
            PixelNativeCensusEvidence p=unpersisted(census,pngBytes);
            check(Arrays.equals(p.receiptBytes(),receiptBytes),"production full receipt reconstruction byte exact");
            proof=p.withPersistedReceipt(receiptBytes);frame=frame(census,proof,binding);
            check(NativeAppEvidence.fingerprint(frame.evidence()).equals(NativeAppEvidence.fingerprint(originalFrame)),"reconstructed full Frame evidence equals original");
            Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("observation_id",id);out.put("receipt_sha256",receiptSha);out.put("png_sha256",pngSha);
            out.put("source_record_sha256",originalFrame.get("phone_observation_record_sha256"));out.put("frame_sha256",originalFrame.get("completion_frame_sha256"));
            observations.add(out);
        }
        PixelNativeCensusEvidence unpersisted(Map<String,Object> c,byte[] png)throws Exception{
            PixelNativeCensusEvidence.Png pixels=PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(png),(int)n(receipt,"png_width"),(int)n(receipt,"png_height"));
            return PixelNativeCensusEvidence.fromCapturedGraph(c,id,n(binding,"captured_elapsed_ms"),s(receipt,"installed_set_sha256"),pixels,timeline);
        }
        List<NativeAppEvidence.Node> nodes(Map<String,Object> c){
            List<NativeAppEvidence.Node> result=new ArrayList<NativeAppEvidence.Node>();
            for(Object value:(List<?>)phone.get("nodes")){
                Map<String,Object> v=m(value),position=m(v.get("native_tree_position"));
                Set<String> directions=new TreeSet<String>();for(Object x:(List<?>)v.get("scroll_directions"))directions.add((String)x);
                if(c==census){
                    // Actual replay takes every retained value from the original
                    // published phone record, independently of the raw census.
                    List<?> box=(List<?>)v.get("bounds");Map<String,Object> selected=m(v.get("native_selection_state"));
                    String text=v.containsKey("text")?s(v,"text"):"",desc=v.containsKey("description")?s(v,"description"):"";
                    String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:
                            "derived".equals(v.get("child_text_status"))?s(v,"child_text"):"";
                    result.add(new NativeAppEvidence.Node(s(v,"id"),s(v,"package"),s(v,"class_name"),
                        v.containsKey("view_id")?s(v,"view_id"):"",text,desc,s(position,"path"),s(position,"parent_class"),
                        s(v,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                        ((Number)box.get(0)).intValue(),((Number)box.get(1)).intValue(),((Number)box.get(2)).intValue(),((Number)box.get(3)).intValue(),
                        !Boolean.TRUE.equals(v.get("disabled")),Boolean.TRUE.equals(v.get("password")),Boolean.TRUE.equals(v.get("clickable")),
                        Boolean.TRUE.equals(v.get("editable")),Boolean.TRUE.equals(v.get("scrollable")),
                        (Boolean)selected.get("selected"),(Boolean)selected.get("checkable"),(Boolean)selected.get("checked"),directions));
                }else{
                    // These are explicitly synthetic semantic mutations. They
                    // never alter a source file or claim a captured phone frame.
                    Map<String,Object> r=row(c,s(position,"path"));List<?> box=(List<?>)r.get("bounds");
                    result.add(new NativeAppEvidence.Node(s(v,"id"),s(r,"package"),s(r,"class"),s(r,"view_id"),s(r,"text"),s(r,"description"),
                        s(r,"path"),s(r,"parent_class"),s(v,"node_app_tree_sha256"),ObservedTargetLabels.project(s(r,"label")),
                        ((Number)box.get(0)).intValue(),((Number)box.get(1)).intValue(),((Number)box.get(2)).intValue(),((Number)box.get(3)).intValue(),
                        Boolean.TRUE.equals(r.get("enabled")),Boolean.TRUE.equals(r.get("password")),Boolean.TRUE.equals(r.get("clickable")),
                        Boolean.TRUE.equals(r.get("editable")),Boolean.TRUE.equals(r.get("scrollable")),
                        (Boolean)r.get("selected"),(Boolean)r.get("checkable"),(Boolean)r.get("checked"),directions));
                }
            }
            return result;
        }
        NativeAppEvidence.Frame frame(Map<String,Object> c,PixelNativeCensusEvidence p,Map<String,Object> b){
            return new NativeAppEvidence.Frame(s(b,"task_id"),s(b,"owner_sha256"),s(b,"execution_target_sha256"),s(b,"task_authorization_sha256"),
                    s(b,"actual_selection_sha256"),s(b,"observation_id"),s(b,"package"),s(b,"background_generation"),s(b,"app_tree_sha256"),
                    s(b,"observation_state_sha256"),s(b,"screen_sha256"),s(originalFrame,"phone_observation_record_sha256"),
                    s(originalFrame,"completion_frame_sha256"),(int)n(b,"display_id"),(int)n(b,"window_id"),(int)n(b,"rotation"),
                    (int)n(b,"width"),(int)n(b,"height"),(int)n(b,"left"),(int)n(b,"top"),(int)n(b,"right"),(int)n(b,"bottom"),
                    n(b,"captured_elapsed_ms"),false,true,nodes(c),1,true,ownership,null,p);
        }
        NativeXiaomiProductPage.Page mutated(Change change)throws Exception{
            Map<String,Object> c=m(copy(census));change.apply(c);PixelNativeCensusEvidence p=unpersisted(c,pngBytes);
            return NativeXiaomiProductPage.inspect(goal,frame(c,p.withPersistedReceipt(p.receiptBytes()),binding));
        }
        void refuse(Change change)throws Exception{
            boolean rejected=false;try{NativeXiaomiProductPage.Page p=mutated(change);rejected=p.quote==null;}
            catch(IllegalArgumentException|IllegalStateException expected){rejected=true;}
            check(rejected,"synthetic changed facts must not become a verified quote");
        }
        void unchanged()throws Exception{
            check(Arrays.equals(receiptBytes,Files.readAllBytes(directory.resolve(id+"-pixels-native-census.json"))),"original receipt unchanged");
            check(Arrays.equals(pngBytes,Files.readAllBytes(directory.resolve(id+".png"))),"original PNG unchanged");
            check(Arrays.equals(phoneBytes,Files.readAllBytes(directory.resolve("native-app-frame-"+id+".json"))),"original phone record unchanged");
        }
    }
    static void quote(NativeXiaomiProductPage.Page p)throws Exception{
        check("product_detail_quote".equals(p.phase)&&p.quote!=null,"actual trade-in detail quote recognized");
        NativeXiaomiProductPage.Quote q=p.quote;
        check("159".equals(q.amountDecimal)&&"199".equals(q.comparisonAmountDecimal)&&"CNY".equals(q.currency),"dual full descriptions supply 159/199 CNY");
        check("Xiaomi路由器AX3000T".equals(q.modelRaw)&&"detail_display".equals(q.kind),"actual exact model and detail scope");
        check(p.clickIds.isEmpty()&&p.editValues.isEmpty()&&p.purposes.isEmpty(),"no subsidy/exchange/cart/buy control offered");
        Map<String,Object> e=q.evidence(),membership=m(e.get("same_product_membership"));
        for(String k:Arrays.asList("selected_sku_verified","delivery_address_verified","inventory_verified","final_checkout_price_verified","order_submitted","task_complete"))
            check(Boolean.FALSE.equals(e.get(k)),"quote does not claim "+k);
        check(Boolean.FALSE.equals(membership.get("hidden_installment_used_as_amount"))
                &&Boolean.FALSE.equals(membership.get("offscreen_selected_sku_or_quantity_used")),"hidden monthly amount/selection supplies no item price or SKU facts");
        check(Boolean.FALSE.equals(membership.get("merged_child_text_used_as_amount"))
                &&Boolean.FALSE.equals(membership.get("subsidy_controls_offered")),"rich text1590 is not an amount and subsidy is not offered");
        check("home_service_offer".equals(membership.get("trade_in_offer_variant")),"the real non-government service offer is named");
        boolean offer=false,header=false;
        for(Map<String,Object> c:q.conditions){
            offer|="点击领换新补贴".equals(c.get("raw"));
            header|="换新补贴可享上门服务！ | 至高享3期免息".equals(c.get("raw"));
            check(!"政府补贴至高减10%".equals(c.get("raw")),"no removed government footer fabricated");
        }
        check(offer&&header,"actual visible offer conditions preserved");
        check(Boolean.FALSE.equals(p.evidence().get("dispatch_authority"))&&Boolean.FALSE.equals(p.evidence().get("task_completion_authority")),"reader grants no dispatch/completion authority");
    }
    public static void main(String[]args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("candidate|baseline ORIGINAL_TASK OUTPUT_JSON");
        candidate="candidate".equals(args[0]);if(!candidate&&!"baseline".equals(args[0]))throw new IllegalArgumentException("mode required");
        Path dir=Paths.get(args[1]);
        String[] ids={"f177cf88b2b14b2d83c7705b4c962369","b49e1c6ba6a941ed93b6ae975f53bf5d"};
        String[] receipts={"8d4f0e9d10616b8b4cff5007070168750794321bd60d79f1076efc957bce0c78","e7593a43140e1e4a687d10a9c735e7de898cc26bd522bab2ffede6a0cfc29f9d"};
        String[] pngs={"d1977205983e22eb41208590ef8e87ce922f5b654a0623080b32646ab8663307","0f80b85f27c5c22eda9b1d3a05d778a49655fb4f6d672c88876eb5d02d20b726"};
        Actual first=null;
        for(int i=0;i<ids.length;i++){
            final Actual a=new Actual(dir,ids[i],i==0?6:19,receipts[i],pngs[i]);if(first==null)first=a;
            one("original_"+(i==0?6:19)+"_byte_exact_full_Frame_and_product_quote",()->{
                NativeXiaomiProductPage.Page p=NativeXiaomiProductPage.inspect(a.goal,a.frame);
                if(candidate)quote(p);else check(p.quote==null&&"product_detail_unverified".equals(p.phase)
                        &&p.missing.contains("complete_observed_trade_in_detail_membership_required"),"baseline reproduces exact real rejection");
            });
            one("original_"+i+"_missing_companion_and_altered_receipt_refused",()->{
                check(NativeXiaomiProductPage.inspect(a.goal,a.frame(a.census,null,a.binding)).quote==null,"retained subset cannot replace complete census");
                byte[] bad=a.receiptBytes.clone();bad[bad.length-1]^=1;rejects(()->a.unpersisted(a.census,a.pngBytes).withPersistedReceipt(bad));
                rejects(()->a.unpersisted(a.census,Arrays.copyOf(a.pngBytes,a.pngBytes.length-1)));
            });
            one("original_"+i+"_identity_window_and_capture_binding_refused",()->{
                for(String key:Arrays.asList("task_id","observation_id","owner_sha256","screen_sha256","window_id","display_id","background_generation")){
                    Map<String,Object> b=m(copy(a.binding));Object old=b.get(key);
                    b.put(key,old instanceof Number?Integer.valueOf(((Number)old).intValue()+1):
                        "background_generation".equals(key)?"00000000-0000-4000-8000-000000000000":
                        ("task_id".equals(key)||"observation_id".equals(key))?"00000000000000000000000000000000":NativeAppEvidence.hash("explicit changed "+key));
                    rejects(()->a.frame(a.census,a.proof,b));
                }
            });
            a.unchanged();
        }
        if(candidate){
            final Actual a=first;
            one("synthetic_mismatched_outer_and_inner_complete_price",()->a.refuse(c->description(c,"0/0/2","149元划线价199元")));
            one("synthetic_third_visible_price_description",()->a.refuse(c->description(c,"0/0/10","159元划线价199元")));
            one("synthetic_hidden_competing_amount",()->a.refuse(c->row(c,"0/0/20/0").put("description","149元")));
            one("synthetic_hidden_competing_product",()->a.refuse(c->row(c,"0/0/20/0").put("text","Xiaomi路由器AX3000 ")));
            one("synthetic_same_shape_other_product",()->a.refuse(c->text(c,"0/0/6","Xiaomi路由器AX3000")));
            one("synthetic_price_title_overlap",()->a.refuse(c->row(c,"0/0/6").put("bounds",Arrays.asList(68,1500,1156,1582))));
            one("synthetic_wrong_title_parent_membership",()->a.refuse(c->row(c,"0/0/6").put("parent_class","android.widget.FrameLayout")));
            one("synthetic_service_marker_without_exact_mirror",()->a.refuse(c->description(c,"0/0/2/0","159元")));
            one("synthetic_unknown_rich_price_renderer",()->a.refuse(c->text(c,"0/0/2/0/0","￥49.67")));
            one("synthetic_offer_label_without_matching_header",()->a.refuse(c->text(c,"0/0/3","政府补贴至高减10% | 换新补贴可享上门服务！ | 至高享3期免息")));
            one("synthetic_unknown_offer_control",()->a.refuse(c->text(c,"0/0/2/1/0","点击领取159元")));
            one("synthetic_installment_without_explicit_activity_role",()->a.refuse(c->row(c,"0/0/18/0").put("text","商品价格")));
            one("synthetic_hidden_installment_currency_shape",()->a.refuse(c->row(c,"0/0/18/2").put("text","最高享3期免息，低至49.67元")));
            one("synthetic_hidden_installment_outside_closed_parent",()->a.refuse(c->row(c,"0/0/18/2").put("bounds",Arrays.asList(353,2900,1064,2829))));
            one("synthetic_per_period_amount_under_unrelated_marketing",()->a.refuse(c->text(c,"0/0/10/0","最高享3期免息，低至49.67元/期")));
            one("synthetic_clipped_service_role_must_end_at_viewport_edge",()->a.refuse(c->row(c,"0/0/14").put("bounds",Arrays.asList(364,2780,945,2820))));
            one("synthetic_clipped_exchange_text_outside_parent",()->a.refuse(c->row(c,"0/0/17/0").put("bounds",Arrays.asList(900,2815,1108,2829))));
            one("synthetic_hidden_sku_does_not_become_visible_or_selected",()->{
                a.refuse(c->row(c,"0/0/20").put("visible",true));
                a.refuse(c->row(c,"0/0/20/0").put("selected",true));
            });
            one("synthetic_missing_price_subtree_child",()->a.refuse(c->rows(c).remove(row(c,"0/0/2/0/0"))));
            one("synthetic_incomplete_census",()->a.refuse(c->c.put("complete",false)));
            one("synthetic_wrong_package_or_window",()->{
                a.refuse(c->row(c,"0/0/6").put("package","example.foreign"));
                a.refuse(c->row(c,"0/0/6").put("window_id",Integer.valueOf(734)));
            });
            one("synthetic_purchase_or_subsidy_flags_not_relaxed",()->{
                a.refuse(c->row(c,"0/0/2/1").put("action_click",false));
                a.refuse(c->text(c,"0/9/0","提交订单"));
            });
            one("synthetic_changed_retained_value_cannot_reuse_original_seal",()->{
                Map<String,Object> c=m(copy(a.census));text(c,"0/0/6","Xiaomi路由器AX3000");
                boolean rejected=false;
                try{rejected=NativeXiaomiProductPage.inspect(a.goal,a.frame(c,a.proof,a.binding)).quote==null;}
                catch(IllegalArgumentException|IllegalStateException invalid){rejected=true;}
                check(rejected,"original full census cannot authenticate a different retained projection");
            });
            one("synthetic_unrelated_empty_raw_sibling_does_not_define_product_shape",()->{
                NativeXiaomiProductPage.Page p=a.mutated(c->{
                    Map<String,Object> extra=m(copy(row(c,"0")));extra.put("path","0/10");extra.put("parent_class","android.widget.FrameLayout");
                    extra.put("class","android.view.ViewGroup");extra.put("children",Integer.valueOf(0));extra.put("visible",false);extra.put("bounds",Arrays.asList(0,0,0,0));
                    rows(c).add(extra);row(c,"0").put("children",Integer.valueOf(11));c.put("visited",Integer.valueOf(107));
                });quote(p);
            });
            one("actual_hidden_selector_descriptor_is_not_a_visible_target",()->{
                NativeXiaomiProductPage.TradeInDetailLayout layout=NativeXiaomiProductPage.sealedTradeInDetailLayout(a.frame);
                check(layout!=null&&layout.frame==a.frame&&layout.source==null,"known hidden selection layout uses the original pixel Frame");
                check("0/0/19".equals(layout.selectedLabelPath)&&"0/0/20".equals(layout.entryPath),"observed entry coordinates remain tree roles");
                for(NativeAppEvidence.Node node:a.frame.nodes)
                    check(!layout.entryPath.equals(node.path)&&!layout.selectedLabelPath.equals(node.path),"no retained visible selector fabricated");
                check(Boolean.FALSE.equals(row(a.census,layout.entryPath).get("visible")),"actual selector remains hidden");
            });
            a.unchanged();
        }
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-trade-in-detail-replay.v1");
        out.put("mode",args[0]);out.put("passed",passed);out.put("case_count",cases.size());out.put("assertions",assertions);out.put("cases",cases);out.put("actual_original_observations",observations);
        out.put("phone_operations",0);out.put("synthetic_cases_are_device_observations",false);out.put("production_class_overrides",false);
        out.put("input_or_model_executed",false);out.put("recorded_history_is_live_permission",false);out.put("business_success_claimed",false);
        Files.write(Paths.get(args[2]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(out).toString());if(!passed)throw new AssertionError("actual detail replay failed");
    }
}
