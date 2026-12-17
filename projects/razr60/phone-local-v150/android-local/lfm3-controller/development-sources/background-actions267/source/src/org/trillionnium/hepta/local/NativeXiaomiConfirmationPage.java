package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.trillionnium.hepta.background.WindowOwnership;

/** Read-only recognition of the complete, actually captured confirmation page.
 * It creates no NodeRef, action target, current-frame capability or SuccessClaim.
 * The payable is read independently from the payment label; a merged AX unit/
 * comparison-price string is deliberately not assigned a current unit price. */
final class NativeXiaomiConfirmationPage {
    static final String SCHEMA="hepta.native-xiaomi-confirmation-page.v1";
    static final String WAITING="product_confirmation_waiting_second_read";
    static final String READY="product_confirmation_preview_ready";
    static final String UNIT_UNKNOWN="unknown_combined_native_price_text";
    static final String UNIT_REASON="one_native_text_node_contains_two_amounts_without_per_span_price_roles";
    private static final String ROOT="android.widget.FrameLayout",TEXT="android.widget.TextView",
            GROUP="android.view.ViewGroup",SCROLL="android.widget.ScrollView";
    private static final String MONEY="(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?";
    private static final Pattern AMOUNT=Pattern.compile("[¥￥] ?("+MONEY+")");
    private static final Pattern COMBINED=Pattern.compile("[¥￥] ?("+MONEY+") {1,8}[¥￥] ?("+MONEY+")");
    private NativeXiaomiConfirmationPage(){}

    /** Only inspect() constructs this immutable page. Serialized page evidence
     * cannot reconstruct a Page, a protocol seal, or a completion capability. */
    static final class Page {
        final NativeAppEvidence.Frame frame;
        final String model,variant,currency,unitText,goodsTotal,payable,shipping,addressState,layoutSha;
        final int quantity,lineItems;
        final List<String> unitTokens;
        final Map<String,Object> facts;
        private final Map<String,Object> protocolFrame;
        private Page(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame f,
                Map<String,NativeActionSnapshotCheck.Node> rows,Map<String,Object> facts,
                String unitText,List<String> unitTokens,String goods,String payable){
            frame=f;model="AX3000T";variant="白色";quantity=1;lineItems=1;currency="CNY";
            this.unitText=unitText;this.unitTokens=Collections.unmodifiableList(new ArrayList<String>(unitTokens));
            goodsTotal=goods;this.payable=payable;shipping="包邮";addressState="missing_add_shipping_address";
            this.facts=NativeAppEvidence.immutableMap(facts);
            Map<String,Object> layout=NativeAppEvidence.map();List<Map<String,Object>> complete=new ArrayList<Map<String,Object>>();
            for(NativeActionSnapshotCheck.Node n:rows.values()){
                Map<String,Object> value=new TreeMap<String,Object>(n.v);
                // Every row's actual reference is checked independently below.
                // A per-observation reference digest is not a layout value.
                value.remove("ref_signature_sha256");complete.add(value);
            }
            layout.put("complete_rows",complete);layout.put("retained_paths",retainedPaths(f));
            layout.put("observed_values",values());layoutSha=NativeAppEvidence.fingerprint(layout);
            WindowOwnership w=f.profileWindow;Map<String,Object> identity=NativeAppEvidence.map();
            identity.put("task_id",f.taskId);identity.put("owner_sha256",f.ownerSha);identity.put("goal_sha256",goal.contractSha256);
            identity.put("execution_target_sha256",f.targetSha);identity.put("authorization_sha256",f.authorizationSha);
            identity.put("selection_sha256",f.selectionSha);identity.put("installed_set_sha256",installed.apkSetSha256);
            identity.put("profile_target_sha256",w.targetSha256);identity.put("user_id",w.userId);identity.put("user_serial",w.userSerial);
            identity.put("full_uid",w.fullUid);identity.put("profile_task_id",w.taskId);identity.put("profile_parent_task_id",w.parentTaskId);
            identity.put("profile_task_token_id",w.taskTokenId);identity.put("background_generation",f.generation);identity.put("display_id",f.displayId);
            Object census=f.pixelNativeCensus.completeReceipt().get("census");
            protocolFrame=new NativeXiaomiOrderPreviewProtocol.Frame(identity,f.observationId,f.sourceRecordSha,
                    ObservationCaptureEvidence.hash(ObservationCaptureEvidence.canonicalBytes(census)),f.packageName,w.sha256,
                    f.capturedElapsedMs,f.windowId,f.rotation).evidence();
        }
        void requireProtocolFrame(NativeXiaomiOrderPreviewProtocol.Frame supplied){
            need(supplied!=null&&protocolFrame.equals(supplied.evidence()),"confirmation Protocol frame differs from the complete original page");
        }
        Map<String,Object> values(){
            Map<String,Object> v=NativeAppEvidence.map();v.put("model",model);v.put("variant",variant);v.put("quantity",quantity);
            v.put("line_items",lineItems);v.put("currency",currency);v.put("unit_amount",null);
            v.put("unit_amount_observation_state",UNIT_UNKNOWN);v.put("unit_amount_observation_reason",UNIT_REASON);
            v.put("combined_unit_price_raw_text",unitText);v.put("combined_unit_price_literal_amounts",unitTokens);
            v.put("goods_total",goodsTotal);v.put("current_displayed_payable",payable);v.put("shipping_display",shipping);
            v.put("shipping_address_state",addressState);return NativeAppEvidence.immutableMap(v);
        }
        Map<String,Object> evidence(){
            Map<String,Object> v=NativeAppEvidence.map();v.put("schema",SCHEMA);v.put("frame",frame.evidence());
            v.put("source_record_sha256",frame.sourceRecordSha);v.put("source_png_sha256",frame.screenshotSha);
            v.put("source_census_receipt_sha256",frame.pixelNativeCensus.receiptSha256);v.put("layout_sha256",layoutSha);
            v.put("values",values());v.put("observed_roles",facts);v.put("protocol_frame",protocolFrame);
            v.put("current_displayed_payable_independently_read",true);v.put("unit_amount_inferred",false);
            v.put("address_input_authorized",false);v.put("order_submission_authorized",false);v.put("payment_authorized",false);
            v.put("grants_action_authority",false);v.put("business_verified",false);return NativeAppEvidence.immutableMap(v);
        }
        Map<String,Object> modelView(){
            Map<String,Object> v=new TreeMap<String,Object>(values());v.put("schema",SCHEMA);
            v.put("observation_id",frame.observationId);v.put("original_page_evidence_sha256",NativeAppEvidence.fingerprint(evidence()));
            v.put("layout_sha256",layoutSha);v.put("order_submitted",false);v.put("payment_dispatched",false);
            v.put("address_input_authorized",false);return NativeAppEvidence.immutableMap(v);
        }
    }

    static Page inspect(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame f){
        need(goal!=null&&NativeAppGoal.PRODUCT_ORDER_PREVIEW.equals(goal.kind)&&goal.orderPreview!=null
                &&"AX3000T".equals(goal.productModel)&&"白色".equals(goal.orderPreview.requestedVariant)&&goal.orderPreview.quantity==1,
                "complete original white one-unit AX3000T preview goal required");
        need(installed!=null&&installed.profileTarget!=null&&installed.profileTarget.profile.userId==10
                &&installed.profileTarget.profile.serial==10L&&installed.versionCode==20261010L
                &&installed.apkHashes.equals(Collections.singletonMap("base",NativeXiaomiSkuPage.VERSION_APK)),
                "reviewed managed Xiaomi installation required");
        need(f!=null&&f.capture==null&&ObservationCaptureEvidence.PIXELS.equals(f.captureKind)&&f.pixelNativeCensus!=null
                &&f.collectionComplete&&!f.nodesTruncated&&f.metadataObserved&&f.windowType==1&&f.displayId>1
                &&NativeAppGoal.XIAOMI_PACKAGE.equals(f.packageName)&&goal.ownerSha256.equals(f.ownerSha),
                "complete original managed confirmation frame required");
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,f.profileWindow);
        Map<String,Object> receipt=f.pixelNativeCensus.completeReceipt();f.pixelNativeCensus.summary();
        Map<?,?> binding=(Map<?,?>)receipt.get("binding");
        need(goal.contractSha256.equals(binding.get("native_goal_sha256"))
                &&installed.apkSetSha256.equals(receipt.get("installed_set_sha256"))
                &&f.screenshotSha.equals(receipt.get("png_sha256")),"original confirmation goal, installation or PNG differs");
        Map<String,NativeActionSnapshotCheck.Node> rows=rows(f);Set<String> visible=new TreeSet<String>();
        NativeActionSnapshotCheck.Node root=role(rows,visible,"0",ROOT,"",18,false,false,"");
        need(root.bounds.equals(Arrays.asList(f.left,f.top,f.right,f.bottom)),"confirmation root geometry differs");
        role(rows,visible,"0/0",GROUP,ROOT,0,true,false,"","返回");
        NativeActionSnapshotCheck.Node title=role(rows,visible,"0/1",TEXT,ROOT,0,false,false,"确认订单");
        NativeActionSnapshotCheck.Node scroll=role(rows,visible,"0/2",SCROLL,ROOT,21,false,true,"");
        for(int i=0;i<3;i++)role(rows,visible,"0/2/"+i,GROUP,SCROLL,1,true,false,"");
        role(rows,visible,"0/2/0/0",TEXT,GROUP,0,false,false,"政府补贴订单：手机/平板/电脑等3C商品下单15日内签收，其他商品12月31日前签收，到期自动退单。");
        role(rows,visible,"0/2/1/0",TEXT,GROUP,0,false,false,"政府补贴订单：依据国补政策要求，须下单后40日内且12月31日前签收，到期订单自动取消。");
        role(rows,visible,"0/2/2/0",TEXT,GROUP,0,false,false,"政府补贴订单：依据国补政策要求，须下单后20日内且12月31日前签收，到期订单自动取消。");
        role(rows,visible,"0/2/3",GROUP,SCROLL,1,true,false,"");
        role(rows,visible,"0/2/3/0",TEXT,GROUP,0,false,false,"立即购买");
        role(rows,visible,"0/2/4",GROUP,SCROLL,2,true,false,"");
        role(rows,visible,"0/2/4/0",TEXT,GROUP,0,false,false,"送给TA");
        role(rows,visible,"0/2/4/1",GROUP,GROUP,0,true,false,"");
        NativeActionSnapshotCheck.Node address=role(rows,visible,"0/2/5",GROUP,SCROLL,1,true,false,"");
        NativeActionSnapshotCheck.Node addressText=role(rows,visible,"0/2/5/0",TEXT,GROUP,0,false,false,"新增收货地址");
        NativeActionSnapshotCheck.Node model=role(rows,visible,"0/2/6",TEXT,SCROLL,0,false,false,"Xiaomi路由器AX3000T");
        NativeActionSnapshotCheck.Node variant=role(rows,visible,"0/2/7",TEXT,SCROLL,0,false,false,"白色");
        NativeActionSnapshotCheck.Node merged=role(rows,visible,"0/2/8",TEXT,SCROLL,0,false,false,null);
        NativeActionSnapshotCheck.Node qty=role(rows,visible,"0/2/9",TEXT,SCROLL,0,false,false,"x 1");
        NativeActionSnapshotCheck.Node goods=role(rows,visible,"0/2/10",GROUP,SCROLL,3,true,false,"");
        NativeActionSnapshotCheck.Node goodsLabel=role(rows,visible,"0/2/10/0",TEXT,GROUP,0,false,false,"商品总价");
        NativeActionSnapshotCheck.Node goodsCount=role(rows,visible,"0/2/10/1",TEXT,GROUP,0,false,false," 共1件商品");
        NativeActionSnapshotCheck.Node goodsAmount=role(rows,visible,"0/2/10/2",TEXT,GROUP,0,false,false,null);
        NativeActionSnapshotCheck.Node shipping=role(rows,visible,"0/2/11",TEXT,SCROLL,0,false,false,"运费");
        NativeActionSnapshotCheck.Node shippingValue=role(rows,visible,"0/2/12",TEXT,SCROLL,0,false,false,"包邮");
        role(rows,visible,"0/2/13",GROUP,SCROLL,0,true,false,"");
        role(rows,visible,"0/2/14",TEXT,SCROLL,0,false,false,"支付工具");
        role(rows,visible,"0/2/15",GROUP,SCROLL,2,true,false,"");
        role(rows,visible,"0/2/15/0",TEXT,GROUP,0,false,false,"云闪付");
        role(rows,visible,"0/2/15/1",TEXT,GROUP,0,false,false,"中国银联股份有限公司");
        role(rows,visible,"0/2/16",GROUP,SCROLL,3,true,false,"");
        role(rows,visible,"0/2/16/0",TEXT,GROUP,0,false,false,"小米支付");
        // A conditional payment promotion is not an applied order discount.
        role(rows,visible,"0/2/16/1",TEXT,GROUP,0,false,false,"单单随机减，最高188元");
        role(rows,visible,"0/2/16/2",TEXT,GROUP,0,false,false,"捷付睿通（内蒙古）支付股份有限公司");
        role(rows,visible,"0/14",TEXT,ROOT,0,false,false,"明细 ");
        NativeActionSnapshotCheck.Node footerCount=role(rows,visible,"0/15",TEXT,ROOT,0,false,false,"共1件商品");
        role(rows,visible,"0/16",GROUP,ROOT,1,true,false,"");
        role(rows,visible,"0/16/0",TEXT,GROUP,0,false,false,"享包邮");
        NativeActionSnapshotCheck.Node pay=role(rows,visible,"0/17",GROUP,ROOT,1,true,false,"");
        NativeActionSnapshotCheck.Node payable=role(rows,visible,"0/17/0",TEXT,GROUP,0,false,false,null);
        clippedPaymentOption(rows,visible,scroll);
        Set<String> actualVisible=new TreeSet<String>();
        for(NativeActionSnapshotCheck.Node n:rows.values())if(Boolean.TRUE.equals(n.v.get("visible"))){
            need(n.usable(),"visible confirmation row is unusable");actualVisible.add(n.path);
            if(!"0".equals(n.path))need(n.within(rows.get(parent(n.path))),"confirmation child geometry escapes its complete parent");
        }
        need(visible.equals(actualVisible),"unknown visible confirmation role or missing original member");
        need(title.bounds.get(3)<=scroll.bounds.get(1)&&address.bounds.get(3)<=model.bounds.get(1)
                &&model.bounds.get(3)<=variant.bounds.get(1)&&variant.bounds.get(3)<=merged.bounds.get(1)
                &&merged.bounds.get(2)<=qty.bounds.get(0)&&overlapY(merged,qty)
                &&Math.max(merged.bounds.get(3),qty.bounds.get(3))<=goods.bounds.get(1)
                &&goodsLabel.bounds.get(2).equals(goodsCount.bounds.get(0))
                &&goodsCount.bounds.get(2).equals(goodsAmount.bounds.get(0))
                &&overlapY(goodsLabel,goodsAmount)&&goods.bounds.get(3)<=shipping.bounds.get(1)
                &&shipping.bounds.get(2)<shippingValue.bounds.get(0)&&overlapY(shipping,shippingValue)
                &&scroll.bounds.get(3)<footerCount.bounds.get(1)&&footerCount.bounds.get(3)<pay.bounds.get(1),
                "confirmation role ordering or value association differs");
        String combined=merged.text.replace('\u00a0',' ');Matcher unit=COMBINED.matcher(combined);
        need(unit.matches(),"two literal amounts in the one unresolved unit/comparison AX field required");
        List<String> tokens=Arrays.asList(positive(unit.group(1)),positive(unit.group(2)));
        String subtotal=amount(goodsAmount.text);
        need(payable.text.startsWith("支付宝支付"),"independent displayed payable label required");
        String total=amount(payable.text.substring("支付宝支付".length()));
        need(new BigDecimal(total).compareTo(new BigDecimal(subtotal))==0,
                "displayed payable and goods total differ; adjustment semantics are not qualified");
        // An already known blank sibling may still cover a readable role.
        // Bind the complete visible geometry, not just the accepted path set.
        List<NativeActionSnapshotCheck.Node> readable=Arrays.asList(title,model,variant,merged,qty,goodsLabel,goodsCount,
                goodsAmount,shipping,shippingValue,addressText,footerCount,payable);
        for(NativeActionSnapshotCheck.Node text:readable)for(NativeActionSnapshotCheck.Node peer:rows.values()){
            if(!Boolean.TRUE.equals(peer.v.get("visible"))||text.path.equals(peer.path)
                    ||text.path.startsWith(peer.path+"/")||peer.path.startsWith(text.path+"/"))continue;
            need(!overlapY(text,peer)||text.bounds.get(2)<=peer.bounds.get(0)||peer.bounds.get(2)<=text.bounds.get(0),
                    "non-ancestor visible member overlaps a readable confirmation role");
        }
        // Closed visible membership and exact surrounding labels above exclude
        // another line item, fee, total or unapplied amount from this read.
        Map<String,Object> facts=NativeAppEvidence.map();
        for(NativeActionSnapshotCheck.Node n:readable)facts.put(n.path,retained(f,n).fact("text"));
        return new Page(goal,installed,f,rows,facts,merged.text,tokens,subtotal,total);
    }

    /** A recorded payment-option row can be visible only as a blank strip at
     * the scroll viewport's lower edge. Its clipped children remain hidden
     * structural evidence, never readable facts or an action target. */
    private static void clippedPaymentOption(Map<String,NativeActionSnapshotCheck.Node> rows,
            Set<String> visible,NativeActionSnapshotCheck.Node scroll){
        NativeActionSnapshotCheck.Node raw=rows.get("0/2/17");
        if(raw==null||!Boolean.TRUE.equals(raw.v.get("visible")))return;
        NativeActionSnapshotCheck.Node n=role(rows,visible,"0/2/17",GROUP,SCROLL,3,true,false,"");
        NativeActionSnapshotCheck.Node previous=rows.get("0/2/16");
        String noScroll=ObservedScrollActions.observed(Collections.<String>emptySet()).fingerprintInput();
        need("".equals(n.label)&&NativeAppEvidence.sha((String)n.v.get("ref_signature_sha256"))
                &&noScroll.equals(n.v.get("scroll_actions"))&&previous!=null
                &&n.bounds.get(0).equals(previous.bounds.get(0))&&n.bounds.get(2).equals(previous.bounds.get(2))
                &&n.bounds.get(1).equals(previous.bounds.get(3))&&n.bounds.get(3).equals(scroll.bounds.get(3))
                &&n.bounds.get(3)-n.bounds.get(1)>0&&n.bounds.get(3)-n.bounds.get(1)<=12&&n.within(scroll),
                "payment option is not the recorded blank viewport-edge strip");
        String[] labels={"支付宝支付","推荐","支付宝（中国）网络技术有限公司"};
        int previousTop=scroll.bounds.get(3);
        for(int i=0;i<labels.length;i++){
            NativeActionSnapshotCheck.Node child=rows.get("0/2/17/"+i);
            need(child!=null&&TEXT.equals(child.cls)&&GROUP.equals(child.parent)&&child.children==0
                    &&labels[i].equals(child.text)&&child.view.isEmpty()&&child.desc.isEmpty()
                    &&child.label==null&&Boolean.FALSE.equals(child.v.get("visible"))&&b(child,"enabled")
                    &&child.v.get("ref_signature_sha256")==null&&child.v.get("input_sha256")==null
                    &&ObservedImeEnter.ABSENT.fingerprintInput().equals(child.v.get("ime_enter"))
                    &&noScroll.equals(child.v.get("scroll_actions")),
                    "clipped payment option hidden child differs");
            for(String key:Arrays.asList("clickable","action_click","scrollable","editable","password",
                    "selected","checkable","checked","focused"))
                need(Boolean.FALSE.equals(child.v.get(key)),"clipped payment option child has an unexpected state");
            // Preserve the actual Android clipping, including bottom < top.
            // Do not normalize it into a visible rectangle.
            need(child.bounds.get(0)>=n.bounds.get(0)&&child.bounds.get(2)<=n.bounds.get(2)
                    &&child.bounds.get(0)<child.bounds.get(2)&&child.bounds.get(1)>previousTop
                    &&child.bounds.get(3).equals(scroll.bounds.get(3)),
                    "clipped payment option child escapes its recorded hidden viewport geometry");
            previousTop=child.bounds.get(1);
        }
    }

    private static NativeActionSnapshotCheck.Node role(Map<String,NativeActionSnapshotCheck.Node> rows,Set<String> visible,
            String path,String cls,String parent,int children,boolean click,boolean scroll,String text){
        return role(rows,visible,path,cls,parent,children,click,scroll,text,"");
    }
    private static NativeActionSnapshotCheck.Node role(Map<String,NativeActionSnapshotCheck.Node> rows,Set<String> visible,
            String path,String cls,String parent,int children,boolean click,boolean scroll,String text,String description){
        NativeActionSnapshotCheck.Node n=rows.get(path);
        need(n!=null&&n.usable()&&cls.equals(n.cls)&&parent.equals(n.parent)&&n.children==children
                &&n.view.isEmpty()&&description.equals(n.desc)&&b(n,"enabled")&&b(n,"clickable")==click
                &&b(n,"action_click")==click&&b(n,"scrollable")==scroll&&(text==null||text.equals(n.text)),
                "confirmation role differs: "+path);
        for(String k:Arrays.asList("editable","password","selected","checkable","checked","focused"))
            need(Boolean.FALSE.equals(n.v.get(k)),"unexpected confirmation role state: "+path+"/"+k);
        need(n.v.get("input_sha256")==null&&ObservedImeEnter.ABSENT.fingerprintInput().equals(n.v.get("ime_enter")),
                "confirmation role has an input capability");
        need(visible.add(path),"duplicate confirmation role");return n;
    }
    private static Map<String,NativeActionSnapshotCheck.Node> rows(NativeAppEvidence.Frame f){
        Map<?,?> census=(Map<?,?>)f.pixelNativeCensus.completeReceipt().get("census");
        need("hidden".equals(census.get("ime_visibility")),"confirmation IME must be observed hidden");
        Map<String,NativeActionSnapshotCheck.Node> out=new TreeMap<String,NativeActionSnapshotCheck.Node>();
        for(Object value:(List<?>)census.get("nodes")){
            @SuppressWarnings("unchecked") Map<String,Object> raw=(Map<String,Object>)value;
            NativeActionSnapshotCheck.Node n=new NativeActionSnapshotCheck.Node(raw);
            need(out.put(n.path,n)==null&&f.packageName.equals(n.pkg)
                    &&((Number)n.v.get("window_id")).intValue()==f.windowId,"complete same-window confirmation census required");
        }
        need(out.size()==((Number)census.get("visited")).intValue()
                &&f.nodes.size()==((Number)census.get("retained")).intValue(),"complete confirmation counts differ");
        for(NativeActionSnapshotCheck.Node n:out.values()){
            for(int i=0;i<n.children;i++)need(out.containsKey(n.path+"/"+i),"missing confirmation child slot");
            if(!"0".equals(n.path)){
                NativeActionSnapshotCheck.Node parent=out.get(parent(n.path));
                need(parent!=null&&parent.cls.equals(n.parent)&&index(n.path)<parent.children,"confirmation parent differs");
            }
        }
        Set<String> retained=new TreeSet<String>();
        for(NativeAppEvidence.Node n:f.nodes){
            need(n.path!=null&&retained.add(n.path)&&out.containsKey(n.path),"retained confirmation membership differs");
            retained(f,out.get(n.path));
        }
        for(NativeActionSnapshotCheck.Node n:out.values())
            need((n.v.get("ref_signature_sha256")!=null)==retained.contains(n.path),"complete raw/retained confirmation projection differs");
        return out;
    }
    private static NativeAppEvidence.Node retained(NativeAppEvidence.Frame f,NativeActionSnapshotCheck.Node raw){
        NativeAppEvidence.Node n=null;
        for(NativeAppEvidence.Node x:f.nodes)if(raw.path.equals(x.path)){need(n==null,"duplicate retained confirmation path");n=x;}
        need(n!=null&&f.usable(n)&&NativeAppEvidence.sha(n.signature)&&n.packageName.equals(raw.pkg)
                &&n.className.equals(raw.cls)&&n.parentClass.equals(raw.parent)&&n.viewId.equals(raw.view)
                &&n.text.equals(raw.text)&&n.description.equals(raw.desc)&&n.label.equals(raw.label)
                &&n.enabled==b(raw,"enabled")&&n.password==b(raw,"password")&&n.editable==b(raw,"editable")
                &&n.clickable==b(raw,"clickable")&&n.scrollable==b(raw,"scrollable")
                &&Objects.equals(n.selected,raw.v.get("selected"))&&Objects.equals(n.checkable,raw.v.get("checkable"))
                &&Objects.equals(n.checked,raw.v.get("checked"))&&Arrays.asList(n.left,n.top,n.right,n.bottom).equals(raw.bounds)
                &&ObservedScrollActions.observed(n.scrollDirections).fingerprintInput().equals(raw.v.get("scroll_actions"))
                &&ObservedImeEnter.ABSENT.fingerprintInput().equals(raw.v.get("ime_enter"))&&raw.v.get("input_sha256")==null
                &&NativeAppEvidence.hash(ObservedImeEnter.ABSENT.bindFreshness(
                    ObservedScrollActions.observed(n.scrollDirections).bindFreshness(n.signature),false,null))
                    .equals(raw.v.get("ref_signature_sha256")),"retained confirmation field/reference differs: "+raw.path);
        return n;
    }
    private static List<String> retainedPaths(NativeAppEvidence.Frame frame){
        List<String> out=new ArrayList<String>();for(NativeAppEvidence.Node n:frame.nodes)out.add(n.path);
        Collections.sort(out);return out;
    }
    private static boolean overlapY(NativeActionSnapshotCheck.Node a,NativeActionSnapshotCheck.Node b){
        return a.bounds.get(1)<b.bounds.get(3)&&b.bounds.get(1)<a.bounds.get(3);
    }
    private static String amount(String raw){Matcher m=AMOUNT.matcher(raw.replace('\u00a0',' '));
        need(m.matches(),"one independent literal RMB amount required");return positive(m.group(1));}
    private static String positive(String value){need(new BigDecimal(value).signum()>0,"positive observed amount required");return value;}
    private static boolean b(NativeActionSnapshotCheck.Node n,String key){return Boolean.TRUE.equals(n.v.get(key));}
    private static String parent(String path){return path.substring(0,path.lastIndexOf('/'));}
    private static int index(String path){return Integer.parseInt(path.substring(path.lastIndexOf('/')+1));}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException("native confirmation: "+why);}
}
