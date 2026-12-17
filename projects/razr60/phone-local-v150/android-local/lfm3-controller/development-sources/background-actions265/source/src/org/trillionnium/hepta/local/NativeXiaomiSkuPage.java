package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Read-only qualification of the actually captured Xiaomi SKU modal. Native
 * selection booleans are all false in this version: the selected color and
 * purchase method are proved by their own original PNG outlines, not invented
 * accessibility state. The Page is never an input permit or a checkout total. */
final class NativeXiaomiSkuPage {
    static final String SCHEMA="hepta.native-xiaomi-observed-sku.v1";
    static final String VERSION_APK="95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373";
    private static final String TEXT="android.widget.TextView",GROUP="android.view.ViewGroup",SCROLL="android.widget.ScrollView",ROOT="android.widget.FrameLayout";
    private static final int OUTLINE=0xffff5900,FILL=0xfffff2eb,WHITE=0xffffffff,NEUTRAL=0xfff5f5f5;
    private NativeXiaomiSkuPage(){}

    /** A full bounded decode of the exact source PNG. The codec supplies only
     * pixels. Source/census hashes, geometry and all semantic tests stay here. */
    static final class Image {
        final String observation,sourceSha,pngSha,censusSha;
        final int width,height;
        private final int[] argb;
        private Image(NativeAppEvidence.Frame f,byte[] png,NativeCalendarDateProjection.Codec codec)throws Exception{
            need(f!=null&&f.pixelNativeCensus!=null&&codec!=null&&png!=null&&png.length>0
                    &&png.length<=PixelNativeCensusEvidence.MAX_PNG_BYTES,"one bounded original SKU PNG required");
            need(f.screenshotSha.equals(MobiMindContract.sha(png)),"SKU image differs from original frame");
            Map<String,Object> receipt=f.pixelNativeCensus.completeReceipt();f.pixelNativeCensus.summary();
            need(f.screenshotSha.equals(receipt.get("png_sha256"))
                    &&((Number)receipt.get("png_bytes")).longValue()==png.length,"SKU PNG/census bytes differ");
            int[] geometry=UiVenusInputContract.png(png);
            need(geometry[0]==f.width&&geometry[1]==f.height,"original SKU PNG geometry differs");
            NativeCalendarDateProjection.Pixels decoded=codec.decode(png);
            need(decoded.width==f.width&&decoded.height==f.height,"decoded SKU image geometry differs");
            observation=f.observationId;sourceSha=f.sourceRecordSha;pngSha=f.screenshotSha;
            censusSha=f.pixelNativeCensus.receiptSha256;width=decoded.width;height=decoded.height;argb=decoded.copyArgb();
        }
        private int at(int x,int y){need(x>=0&&y>=0&&x<width&&y<height,"SKU pixel outside original image");return argb[y*width+x];}
        private String region(List<Integer> b)throws Exception{
            requireBox(b,width,height);MessageDigest digest=MessageDigest.getInstance("SHA-256");
            for(int y=b.get(1);y<b.get(3);y++)for(int x=b.get(0);x<b.get(2);x++){
                int p=at(x,y);digest.update((byte)(p>>>24));digest.update((byte)(p>>>16));digest.update((byte)(p>>>8));digest.update((byte)p);
            }
            StringBuilder s=new StringBuilder(64);for(byte x:digest.digest()){s.append(Character.forDigit((x>>>4)&15,16));s.append(Character.forDigit(x&15,16));}return s.toString();
        }
    }
    static Image image(NativeAppEvidence.Frame frame,byte[] png,NativeCalendarDateProjection.Codec codec)throws Exception{return new Image(frame,png,codec);}

    static final class Page {
        final NativeAppEvidence.Frame frame;
        final NativeAppEvidence.Node checkout;
        final String model,variant,unitAmount,comparisonAmount,layoutSha;
        final int quantity;
        final Map<String,Object> facts,protectedPixels;
        private final Map<String,NativeActionSnapshotCheck.Node> rows;
        private Page(NativeAppEvidence.Frame frame,NativeAppEvidence.Node checkout,String unit,String comparison,
                Map<String,Object> facts,Map<String,Object> protectedPixels,Map<String,NativeActionSnapshotCheck.Node> rows){
            this.frame=frame;this.checkout=checkout;model="AX3000T";variant="白色";quantity=1;
            unitAmount=unit;comparisonAmount=comparison;this.facts=NativeAppEvidence.immutableMap(facts);
            this.protectedPixels=NativeAppEvidence.immutableMap(protectedPixels);this.rows=Collections.unmodifiableMap(rows);
            Map<String,Object> layout=new TreeMap<String,Object>();layout.put("facts",this.facts);layout.put("protected_pixels",this.protectedPixels);
            layoutSha=NativeAppEvidence.fingerprint(layout);
        }
        Map<String,Object> evidence(){
            Map<String,Object> v=NativeAppEvidence.map();v.put("schema",SCHEMA);v.put("observation_id",frame.observationId);
            v.put("source_record_sha256",frame.sourceRecordSha);v.put("source_png_sha256",frame.screenshotSha);
            v.put("source_census_receipt_sha256",frame.pixelNativeCensus.receiptSha256);v.put("layout_sha256",layoutSha);
            v.put("model",model);v.put("selected_variant",variant);v.put("quantity",quantity);v.put("currency","CNY");
            v.put("unit_amount",unitAmount);v.put("comparison_amount",comparisonAmount);v.put("purchase_method","立即购买");
            v.put("selection_source","same_original_PNG_exact_outline_and_fill_with_complete_native_roles");
            v.put("native_selected_flags_claimed",false);v.put("facts",facts);v.put("protected_pixels",protectedPixels);
            v.put("checkout_target",target().evidence());v.put("checkout_total",null);v.put("confirmation_page_verified",false);
            v.put("order_submission_authorized",false);v.put("payment_authorized",false);v.put("grants_dispatch",false);
            return NativeAppEvidence.immutableMap(v);
        }
        NativeXiaomiOrderPreviewProtocol.Target target(){return new NativeXiaomiOrderPreviewProtocol.Target(checkout.id,checkout.label,checkout.path,checkout.signature,false);}
        Map<String,Object> modelView(){
            Map<String,Object> v=NativeAppEvidence.map();v.put("schema",SCHEMA);v.put("observation_id",frame.observationId);
            v.put("model",model);v.put("selected_variant",variant);v.put("quantity",quantity);v.put("currency","CNY");
            v.put("unit_amount",unitAmount);v.put("comparison_amount",comparisonAmount);v.put("purchase_method","立即购买");
            v.put("original_page_evidence_sha256",NativeAppEvidence.fingerprint(evidence()));
            v.put("checkout_total",null);v.put("confirmation_page_verified",false);v.put("order_submission_authorized",false);
            return NativeAppEvidence.immutableMap(v);
        }
        void requireFresh(Page fresh,long issued,long now,long deadline){
            need(fresh!=null&&fresh!=this&&frame!=fresh.frame&&!frame.observationId.equals(fresh.frame.observationId)
                    &&fresh.frame.capturedElapsedMs>=issued&&now>=fresh.frame.capturedElapsedMs&&now<deadline,
                    "new complete SKU image within the original action deadline required");
            need(frame.taskId.equals(fresh.frame.taskId)&&frame.ownerSha.equals(fresh.frame.ownerSha)
                    &&frame.targetSha.equals(fresh.frame.targetSha)&&frame.authorizationSha.equals(fresh.frame.authorizationSha)
                    &&frame.selectionSha.equals(fresh.frame.selectionSha)&&frame.generation.equals(fresh.frame.generation)
                    &&frame.displayId==fresh.frame.displayId&&frame.windowId==fresh.frame.windowId&&frame.rotation==fresh.frame.rotation
                    &&NativeAppEvidence.sameProfileWindow(frame.profileWindow,fresh.frame.profileWindow),"fresh SKU scope differs");
            need(rows.keySet().equals(fresh.rows.keySet()),"fresh complete SKU membership differs");
            for(String path:rows.keySet())need(rows.get(path).v.equals(fresh.rows.get(path).v),"fresh complete SKU facts changed: "+path);
            need(checkout.id.equals(fresh.checkout.id)&&checkout.path.equals(fresh.checkout.path)&&checkout.signature.equals(fresh.checkout.signature)
                    &&checkout.label.equals(fresh.checkout.label)&&facts.equals(fresh.facts)
                    &&protectedPixels.equals(fresh.protectedPixels),"fresh SKU selection, quantity, price or modal footer changed");
        }
    }

    static Page inspect(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame f,Image image)throws Exception{
        need(goal!=null&&NativeAppGoal.PRODUCT_ORDER_PREVIEW.equals(goal.kind)&&goal.orderPreview!=null
                &&"AX3000T".equals(goal.productModel)&&"白色".equals(goal.orderPreview.requestedVariant)&&goal.orderPreview.quantity==1,
                "complete immutable one-unit white AX3000T preview owner required");
        need(installed!=null&&installed.profileTarget!=null&&installed.profileTarget.profile.userId==10
                &&installed.profileTarget.profile.serial==10L&&installed.versionCode==20261010L
                &&installed.apkHashes.equals(Collections.singletonMap("base",VERSION_APK)),"reviewed Xiaomi profile installation required");
        need(f!=null&&f.capture==null&&f.pixelNativeCensus!=null&&ObservationCaptureEvidence.PIXELS.equals(f.captureKind)
                &&f.collectionComplete&&!f.nodesTruncated&&f.metadataObserved&&f.windowType==1&&f.displayId>1
                &&NativeAppGoal.XIAOMI_PACKAGE.equals(f.packageName)&&goal.ownerSha256.equals(f.ownerSha),"complete actual managed SKU frame required");
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,f.profileWindow);
        Map<String,Object> receipt=f.pixelNativeCensus.completeReceipt();f.pixelNativeCensus.summary();
        Map<?,?> binding=(Map<?,?>)receipt.get("binding");
        need(goal.contractSha256.equals(binding.get("native_goal_sha256"))&&installed.apkSetSha256.equals(receipt.get("installed_set_sha256")),"SKU owner or installed census differs");
        need(image!=null&&image.observation.equals(f.observationId)&&image.sourceSha.equals(f.sourceRecordSha)
                &&image.pngSha.equals(f.screenshotSha)&&image.censusSha.equals(f.pixelNativeCensus.receiptSha256),"same original SKU pixels required");
        Map<String,NativeActionSnapshotCheck.Node> rows=rows(f);NativeActionSnapshotCheck.Node root=rows.get("0");
        need(root!=null&&ROOT.equals(root.cls)&&root.usable()&&root.bounds.equals(Arrays.asList(f.left,f.top,f.right,f.bottom)),"complete root required");
        NativeActionSnapshotCheck.Node options=null;
        for(NativeActionSnapshotCheck.Node n:rows.values())if(SCROLL.equals(n.cls)&&ROOT.equals(n.parent)
                &&direct(n.path,"0")&&hasText(rows,n.path,"购买方式")&&hasText(rows,n.path,"颜色")&&hasText(rows,n.path,"购买数量")){
            need(options==null,"ambiguous second SKU modal");options=n;
        }
        need(options!=null&&options.children==8&&neutral(options)&&!b(options,"clickable")&&!b(options,"scrollable"),"complete observed SKU option roles required");
        String p=options.path;int at=index(p);need(at>=6&&at+2<root.children,"SKU header and footer siblings required");
        NativeActionSnapshotCheck.Node unit=role(rows,"0/"+(at-5),TEXT,ROOT,0,false,null);
        NativeActionSnapshotCheck.Node comparison=role(rows,"0/"+(at-4),TEXT,ROOT,0,false,null);
        NativeActionSnapshotCheck.Node model=role(rows,"0/"+(at-2),TEXT,ROOT,0,false,"Xiaomi路由器AX3000T");
        NativeActionSnapshotCheck.Node methodTitle=role(rows,p+"/1",TEXT,SCROLL,0,false,"购买方式");
        NativeActionSnapshotCheck.Node direct=role(rows,p+"/2",GROUP,SCROLL,1,true,"");
        NativeActionSnapshotCheck.Node directLabel=role(rows,p+"/2/0",TEXT,GROUP,0,false,"立即购买");
        NativeActionSnapshotCheck.Node trade=role(rows,p+"/3",GROUP,SCROLL,2,true,"");
        role(rows,p+"/3/0",TEXT,GROUP,0,false,"可享上门服务！");
        role(rows,p+"/3/1",TEXT,GROUP,0,false,"以旧换新");
        NativeActionSnapshotCheck.Node colorTitle=role(rows,p+"/4",TEXT,SCROLL,0,false,"颜色");
        NativeActionSnapshotCheck.Node color=role(rows,p+"/5",GROUP,SCROLL,1,false,"");
        NativeActionSnapshotCheck.Node colorLabel=role(rows,p+"/5/0",TEXT,GROUP,0,false,"白色");
        NativeActionSnapshotCheck.Node quantityTitle=role(rows,p+"/6",TEXT,SCROLL,0,false,"购买数量");
        NativeActionSnapshotCheck.Node quantity=role(rows,p+"/7",TEXT,SCROLL,0,false,"1");
        NativeActionSnapshotCheck.Node cart=role(rows,"0/"+(at+1),GROUP,ROOT,1,true,"");
        NativeActionSnapshotCheck.Node checkout=role(rows,"0/"+(at+2),GROUP,ROOT,1,true,"");
        role(rows,cart.path+"/0",TEXT,GROUP,0,false,"加入购物车");
        NativeActionSnapshotCheck.Node checkoutLabel=role(rows,checkout.path+"/0",TEXT,GROUP,0,false,"立即购买");
        for(NativeActionSnapshotCheck.Node n:Arrays.asList(methodTitle,direct,trade,colorTitle,color,quantityTitle,quantity))need(n.within(options),"SKU option outside actual modal");
        need(directLabel.within(direct)&&colorLabel.within(color)&&checkoutLabel.within(checkout)
                &&unit.bounds.get(3)<=model.bounds.get(1)&&model.bounds.get(3)<options.bounds.get(1)
                &&methodTitle.bounds.get(3)<=direct.bounds.get(1)&&direct.bounds.get(0)<trade.bounds.get(0)
                &&direct.bounds.get(1).equals(trade.bounds.get(1))&&direct.bounds.get(3).equals(trade.bounds.get(3))
                &&direct.bounds.get(3)<=colorTitle.bounds.get(1)&&colorTitle.bounds.get(3)<=color.bounds.get(1)
                &&color.bounds.get(3)<=quantityTitle.bounds.get(1)&&quantityTitle.bounds.get(2)<=quantity.bounds.get(0)
                &&quantityTitle.bounds.get(1)>=quantity.bounds.get(1)&&quantityTitle.bounds.get(3)<=quantity.bounds.get(3)
                &&options.bounds.get(3)<=cart.bounds.get(1)&&cart.bounds.get(1).equals(checkout.bounds.get(1))
                &&cart.bounds.get(3).equals(checkout.bounds.get(3))&&cart.bounds.get(2)<checkout.bounds.get(0)
                &&cart.bounds.get(2)-cart.bounds.get(0)==checkout.bounds.get(2)-checkout.bounds.get(0),"SKU header/options/modal footer geometry differs");
        // The ordinary details footer remains in this App's accessibility tree.
        // It is not the adjacent two-button modal footer and never becomes a target.
        NativeAppEvidence.Node target=retained(f,checkout),priceNode=retained(f,unit),modelNode=retained(f,model),colorNode=retained(f,colorLabel),qtyNode=retained(f,quantity);
        retained(f,direct);retained(f,directLabel);retained(f,checkoutLabel);retained(f,methodTitle);retained(f,colorTitle);retained(f,quantityTitle);
        String amount=amount(unit.text),compare=amount(comparison.text);
        need(new BigDecimal(amount).signum()>0&&new BigDecimal(amount).compareTo(new BigDecimal(goal.orderPreview.capYuan))<=0
                &&new BigDecimal(compare).compareTo(new BigDecimal(amount))>=0,"observed SKU unit price outside budget");
        selected(image,direct.bounds);selected(image,color.bounds);unselectedTrade(image,trade.bounds);
        modalFooter(image,cart.bounds,checkout.bounds);
        Map<String,Object> pixels=NativeAppEvidence.map();
        pixels.put("purchase_method",pixelFact(image,direct.bounds));pixels.put("selected_color",pixelFact(image,color.bounds));
        pixels.put("unselected_trade_in",pixelFact(image,trade.bounds));pixels.put("modal_checkout",pixelFact(image,checkout.bounds));
        pixels.put("outline_argb","ffff5900");pixels.put("selected_fill_argb","fffff2eb");pixels.put("colors_inferred_from_AX",false);
        Map<String,Object> facts=NativeAppEvidence.map();facts.put("model",modelNode.fact("text"));facts.put("unit_price",priceNode.fact("text"));
        facts.put("color_label",colorNode.fact("text"));facts.put("quantity",qtyNode.fact("text"));
        facts.put("modal_options_path",options.path);facts.put("modal_checkout_path",checkout.path);
        facts.put("selected_variant","白色");facts.put("quantity_literal","1");facts.put("selected_purchase_method","立即购买");
        facts.put("native_selected_flags",false);facts.put("comparison_price_is_total",false);facts.put("reward_points_deducted",false);
        return new Page(f,target,amount,compare,facts,pixels,rows);
    }
    private static Map<String,Object> pixelFact(Image i,List<Integer> box)throws Exception{
        Map<String,Object> e=NativeAppEvidence.map();e.put("bounds",box);e.put("complete_argb_sha256",i.region(box));return e;
    }
    private static void selected(Image i,List<Integer> b){
        requireBox(b,i.width,i.height);int l=b.get(0),t=b.get(1),r=b.get(2),bot=b.get(3),w=r-l,h=bot-t;
        need(w>=80&&h>=40&&h<=200,"observed bounded selection chip required");
        // Entire central straight border runs, not a single orange pixel or a
        // nearby label. Corner anti-aliasing and label glyphs are not sampled.
        int rounded=(h+1)/2+3;need(w>2*rounded,"selected capsule straight border absent");
        for(int x=l+rounded;x<r-rounded;x++)for(int d=0;d<3;d++)need(i.at(x,t+d)==OUTLINE&&i.at(x,bot-1-d)==OUTLINE,"selected chip outline missing");
        for(int y=t+h/2-h/12;y<t+h/2+h/12;y++)for(int d=1;d<3;d++)need(i.at(l+d,y)==OUTLINE&&i.at(r-1-d,y)==OUTLINE,"selected chip side outline missing");
        for(int d=8;d<12;d++)need(i.at(l+w/3,t+d)==FILL&&i.at(r-w/3,t+d)==FILL,"selected chip fill missing");
    }
    private static void unselectedTrade(Image i,List<Integer> b){
        int l=b.get(0),t=b.get(1),r=b.get(2),bot=b.get(3),w=r-l,h=bot-t;
        for(int x=l+w/4;x<r-w/4;x++)need(i.at(x,bot-1)==WHITE&&i.at(x,bot-5)==NEUTRAL,"trade-in chip selection changed");
        // The observed upper-right service badge crosses the chip edge.
        // Its lower half and entire bottom straight band remain unselected;
        // the full original chip is still hashed for subsequent freshness.
        for(int y=t+h/2;y<bot-h/6;y++)need(i.at(l+1,y)==WHITE&&i.at(r-2,y)==WHITE,"trade-in chip side selection changed");
    }
    private static void modalFooter(Image i,List<Integer> cart,List<Integer> checkout){
        requireBox(cart,i.width,i.height);requireBox(checkout,i.width,i.height);
        int l=checkout.get(0),t=checkout.get(1),r=checkout.get(2),b=checkout.get(3),w=r-l,h=b-t;
        need(w>=200&&h>=60&&h<=240,"bounded modal footer required");
        // The full central band above its text must be the actual opaque orange
        // button. White padding on both sides excludes the narrower overlapping
        // background footer; no background target is offered even if AX-visible.
        for(int y=t+h/5;y<t+h/4;y++)for(int x=l+w/5;x<r-w/5;x++){
            int p=i.at(x,y),red=(p>>>16)&255,green=(p>>>8)&255,blue=p&255;
            need((p>>>24)==255&&red>=250&&green>=60&&green<=150&&blue<=50,"modal checkout occluded or disabled");
        }
        for(int y=t+h/3;y<b-h/3;y++)need(i.at(r+2,y)==WHITE,"modal footer right boundary changed");
    }
    private static String amount(String raw){need(raw!=null&&raw.matches("[¥￥](?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?"),"literal observed RMB SKU amount required");return raw.substring(1);}
    private static NativeActionSnapshotCheck.Node role(Map<String,NativeActionSnapshotCheck.Node> rows,String path,String cls,String parent,int children,boolean click,String text){
        NativeActionSnapshotCheck.Node n=rows.get(path);
        need(n!=null&&neutral(n)&&n.usable()&&cls.equals(n.cls)&&parent.equals(n.parent)&&n.children==children
                &&b(n,"clickable")==click&&b(n,"action_click")==click&&!b(n,"scrollable")
                &&(text==null||text.equals(n.text.trim())),"observed SKU role differs: "+path);return n;
    }
    private static boolean neutral(NativeActionSnapshotCheck.Node n){
        if(n==null||!NativeAppGoal.XIAOMI_PACKAGE.equals(n.pkg)||!n.view.isEmpty()||!n.desc.isEmpty()||!b(n,"enabled"))return false;
        for(String k:Arrays.asList("editable","password","selected","checkable","checked","focused"))if(b(n,k))return false;return true;
    }
    private static NativeAppEvidence.Node retained(NativeAppEvidence.Frame f,NativeActionSnapshotCheck.Node raw){
        NativeAppEvidence.Node n=null;for(NativeAppEvidence.Node x:f.nodes)if(raw.path.equals(x.path)){need(n==null,"duplicate retained SKU path");n=x;}
        need(n!=null&&f.usable(n)&&n.enabled&&!n.password&&!n.editable&&NativeAppEvidence.sha(n.signature)
                &&n.packageName.equals(raw.pkg)&&n.className.equals(raw.cls)&&n.parentClass.equals(raw.parent)
                &&n.viewId.equals(raw.view)&&n.text.equals(raw.text)&&n.description.equals(raw.desc)&&n.label.equals(raw.label)
                &&n.clickable==b(raw,"clickable")&&n.scrollable==b(raw,"scrollable")
                &&Boolean.FALSE.equals(n.selected)&&Boolean.FALSE.equals(n.checkable)&&Boolean.FALSE.equals(n.checked)
                &&Arrays.asList(n.left,n.top,n.right,n.bottom).equals(raw.bounds)
                &&ObservedScrollActions.observed(n.scrollDirections).fingerprintInput().equals(raw.v.get("scroll_actions"))
                &&ObservedImeEnter.ABSENT.fingerprintInput().equals(raw.v.get("ime_enter"))&&raw.v.get("input_sha256")==null
                &&NativeAppEvidence.hash(ObservedImeEnter.ABSENT.bindFreshness(ObservedScrollActions.observed(n.scrollDirections).bindFreshness(n.signature),false,null))
                    .equals(raw.v.get("ref_signature_sha256")),"retained SKU field differs from the full census: "+raw.path);return n;
    }
    private static Map<String,NativeActionSnapshotCheck.Node> rows(NativeAppEvidence.Frame f){
        Map<?,?> census=(Map<?,?>)f.pixelNativeCensus.completeReceipt().get("census");
        Map<String,NativeActionSnapshotCheck.Node> rows=new TreeMap<String,NativeActionSnapshotCheck.Node>();
        for(Object x:(List<?>)census.get("nodes")){
            @SuppressWarnings("unchecked") Map<String,Object> raw=(Map<String,Object>)x;
            NativeActionSnapshotCheck.Node n=new NativeActionSnapshotCheck.Node(raw);
            need(rows.put(n.path,n)==null&&f.packageName.equals(n.pkg)&&((Number)n.v.get("window_id")).intValue()==f.windowId,"complete same-window SKU census required");
        }
        need(rows.size()==((Number)census.get("visited")).intValue()&&f.nodes.size()==((Number)census.get("retained")).intValue(),"complete original SKU counts differ");
        for(NativeActionSnapshotCheck.Node n:rows.values()){
            for(int j=0;j<n.children;j++)need(rows.containsKey(n.path+"/"+j),"missing original SKU child slot");
            if(!"0".equals(n.path)){NativeActionSnapshotCheck.Node parent=rows.get(parent(n.path));need(parent!=null&&parent.cls.equals(n.parent)&&index(n.path)<parent.children,"SKU parent differs");}
        }
        return rows;
    }
    private static boolean hasText(Map<String,NativeActionSnapshotCheck.Node> rows,String parent,String text){int found=0;for(NativeActionSnapshotCheck.Node n:rows.values())if(direct(n.path,parent)&&text.equals(n.text))found++;return found==1;}
    private static boolean direct(String path,String parent){return path.startsWith(parent+"/")&&path.substring(parent.length()+1).indexOf('/')<0;}
    private static String parent(String path){return path.substring(0,path.lastIndexOf('/'));}
    private static int index(String path){return Integer.parseInt(path.substring(path.lastIndexOf('/')+1));}
    private static boolean b(NativeActionSnapshotCheck.Node n,String k){return Boolean.TRUE.equals(n.v.get(k));}
    private static void requireBox(List<Integer> b,int width,int height){need(b!=null&&b.size()==4&&b.get(0)>=0&&b.get(1)>=0&&b.get(2)>b.get(0)&&b.get(3)>b.get(1)&&b.get(2)<width&&b.get(3)<=height,"bounded actual SKU pixel rectangle required");}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException("native SKU: "+why);}
}
