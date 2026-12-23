package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Pure General AX + complete decoded original PNG facts for the reviewed
 * one-unit AX3000T SKU modal. No Native Frame/receipt or input authority. */
final class GeneralAppShoppingSkuPixels {
    static final String SCHEMA="hepta.general-shopping-sku-pixels.v1";
    static final int OUTLINE=0xffff5900,FILL=0xfffff2eb,WHITE=0xffffffff,NEUTRAL=0xfff5f5f5;
    private static final String TEXT="android.widget.TextView",GROUP="android.view.ViewGroup",SCROLL="android.widget.ScrollView";
    private GeneralAppShoppingSkuPixels(){}
    static final class Pixels {
        final int width,height;private final int[] argb;
        Pixels(int w,int h,int[] source){need(w>0&&h>0&&w<=8192&&h<=8192&&(long)w*h<=16777216&&source!=null&&source.length==(long)w*h,"PIXELS_BOUND");width=w;height=h;argb=source.clone();}
        int at(int x,int y){need(x>=0&&y>=0&&x<width&&y<height,"PIXEL_BOUND");return argb[y*width+x];}
        String region(CtripFlightFields.Node n)throws Exception{
            box(this,n);MessageDigest digest=MessageDigest.getInstance("SHA-256");
            for(int y=n.top;y<n.bottom;y++)for(int x=n.left;x<n.right;x++){int p=at(x,y);
                digest.update((byte)(p>>>24));digest.update((byte)(p>>>16));digest.update((byte)(p>>>8));digest.update((byte)p);}
            StringBuilder out=new StringBuilder();for(byte b:digest.digest())out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();
        }
    }
    static JSONObject inspect(GeneralAppShoppingPreview.Request request,JSONArray nodes,int window,Pixels image)throws Exception{
        need(request!=null&&request.valid&&request.ax3000t()&&request.quantity==1
                &&(request.requestedVariant==null||"白色".equals(request.requestedVariant)),"EXACT_REQUESTED_SKU");
        GeneralAppShoppingPreview.Tree t=new GeneralAppShoppingPreview.Tree(nodes,window);
        CtripFlightFields.Node root=t.path("0");need(root.right==image.width&&root.bottom==image.height,"FULL_OWNED_IMAGE_GEOMETRY");
        CtripFlightFields.Node options=null;
        for(CtripFlightFields.Node n:t.tree.nodes)if(SCROLL.equals(n.clazz)&&n.parent.equals(root.id)&&n.children==8){
            CtripFlightFields.Node method=t.path(n.path+"/1"),color=t.path(n.path+"/4"),quantity=t.path(n.path+"/6");
            if(method!=null&&color!=null&&quantity!=null&&"购买方式".equals(method.text)&&"颜色".equals(color.text)&&"购买数量".equals(quantity.text)){
                need(options==null,"UNIQUE_MODAL");options=n;
            }
        }
        need(options!=null&&t.neutral(options)&&options.usable()&&!options.clickable&&!options.scrollable&&options.text.isEmpty(),"ACTUAL_MODAL");
        int at=Integer.parseInt(options.path.substring(2));need(at>=6,"MODAL_ROOT_ORDER");
        CtripFlightFields.Node unit=t.role("0/"+(at-5),TEXT,0,false,false,null);
        CtripFlightFields.Node comparison=t.role("0/"+(at-4),TEXT,0,false,false,null);
        CtripFlightFields.Node model=t.role("0/"+(at-2),TEXT,0,false,false,"Xiaomi路由器AX3000T");
        CtripFlightFields.Node methodTitle=t.role(options.path+"/1",TEXT,0,false,false,"购买方式");
        CtripFlightFields.Node direct=t.role(options.path+"/2",GROUP,1,true,false,"");
        CtripFlightFields.Node directLabel=t.role(direct.path+"/0",TEXT,0,false,false,"立即购买");
        CtripFlightFields.Node trade=t.role(options.path+"/3",GROUP,2,true,false,"");
        t.role(trade.path+"/0",TEXT,0,false,false,"可享上门服务！");t.role(trade.path+"/1",TEXT,0,false,false,"以旧换新");
        CtripFlightFields.Node colorTitle=t.role(options.path+"/4",TEXT,0,false,false,"颜色");
        CtripFlightFields.Node color=t.role(options.path+"/5",GROUP,1,false,false,"");
        CtripFlightFields.Node colorLabel=t.role(color.path+"/0",TEXT,0,false,false,"白色");
        CtripFlightFields.Node quantityTitle=t.role(options.path+"/6",TEXT,0,false,false,"购买数量");
        CtripFlightFields.Node quantity=t.role(options.path+"/7",TEXT,0,false,false,"1");
        CtripFlightFields.Node cart=t.role("0/"+(at+1),GROUP,1,true,false,""),checkout=t.role("0/"+(at+2),GROUP,1,true,false,"");
        t.role(cart.path+"/0",TEXT,0,false,false,"加入购物车");
        CtripFlightFields.Node checkoutLabel=t.role(checkout.path+"/0",TEXT,0,false,false,"立即购买");
        for(CtripFlightFields.Node n:new CtripFlightFields.Node[]{methodTitle,direct,trade,colorTitle,color,quantityTitle,quantity})need(n.within(options),"MODAL_ROLE_MEMBERSHIP");
        need(directLabel.within(direct)&&colorLabel.within(color)&&checkoutLabel.within(checkout)
                &&unit.bottom<=model.top&&model.bottom<options.top&&methodTitle.bottom<=direct.top&&direct.left<trade.left
                &&direct.top==trade.top&&direct.bottom==trade.bottom&&direct.bottom<=colorTitle.top&&colorTitle.bottom<=color.top
                &&color.bottom<=quantityTitle.top&&quantityTitle.right<=quantity.left&&quantityTitle.top>=quantity.top
                &&quantityTitle.bottom<=quantity.bottom&&options.bottom<=cart.top&&cart.top==checkout.top&&cart.bottom==checkout.bottom
                &&cart.right<checkout.left&&cart.right-cart.left==checkout.right-checkout.left,"MODAL_ROLE_GEOMETRY");
        String amount=amount(unit.text),compared=amount(comparison.text);
        need(new BigDecimal(amount).signum()>0&&new BigDecimal(amount).compareTo(request.maximum)<=0
                &&new BigDecimal(compared).compareTo(new BigDecimal(amount))>=0,"UNIT_AMOUNT_AND_BUDGET");
        selected(image,direct);selected(image,color);unselected(image,trade);footer(image,checkout);
        JSONObject pixels=new JSONObject().put("purchase_method",pixelFact(image,direct)).put("selected_color",pixelFact(image,color))
                .put("unselected_trade_in",pixelFact(image,trade)).put("modal_checkout",pixelFact(image,checkout))
                .put("outline_argb","ffff5900").put("selected_fill_argb","fffff2eb").put("colors_inferred_from_ax",false);
        return new JSONObject().put("schema",SCHEMA).put("product",model.text).put("selected_variant",colorLabel.text).put("quantity",1)
                .put("currency","CNY").put("unit_amount",amount).put("comparison_amount",compared)
                .put("purchase_method",directLabel.text).put("checkout_node_id",checkout.id).put("checkout_node_path",checkout.path)
                .put("raw_facts",t.facts(model,unit,comparison,colorLabel,quantity,directLabel,checkoutLabel))
                .put("protected_pixels",pixels).put("selection_source","same_general_owned_png_exact_outline_and_fill_with_complete_ax_roles")
                .put("native_frame_or_receipt_claimed",false).put("ax_selected_flags_claimed",false)
                .put("opaque_sku_id",JSONObject.NULL).put("merchant",JSONObject.NULL).put("payable_total",JSONObject.NULL)
                .put("confirmation_page_verified",false).put("order_created",false).put("payment_authorized",false).put("grants_action_authority",false);
    }
    private static JSONObject pixelFact(Pixels i,CtripFlightFields.Node n)throws Exception{
        return new JSONObject().put("bounds",new JSONArray(new int[]{n.left,n.top,n.right,n.bottom})).put("complete_argb_sha256",i.region(n));
    }
    private static void selected(Pixels i,CtripFlightFields.Node n){
        box(i,n);int l=n.left,t=n.top,r=n.right,b=n.bottom,w=r-l,h=b-t;
        need(w>=80&&h>=40&&h<=200,"BOUNDED_SELECTION_CHIP");
        int round=(h+1)/2+3;need(w>2*round,"STRAIGHT_BORDER");
        for(int x=l+round;x<r-round;x++)for(int d=0;d<3;d++)need(i.at(x,t+d)==OUTLINE&&i.at(x,b-1-d)==OUTLINE,"SELECTED_BORDER");
        for(int y=t+h/2-h/12;y<t+h/2+h/12;y++)for(int d=1;d<3;d++)need(i.at(l+d,y)==OUTLINE&&i.at(r-1-d,y)==OUTLINE,"SELECTED_SIDE");
        for(int d=8;d<12;d++)need(i.at(l+w/3,t+d)==FILL&&i.at(r-w/3,t+d)==FILL,"SELECTED_FILL");
    }
    private static void unselected(Pixels i,CtripFlightFields.Node n){
        box(i,n);int l=n.left,t=n.top,r=n.right,b=n.bottom,w=r-l,h=b-t;
        for(int x=l+w/4;x<r-w/4;x++)need(i.at(x,b-1)==WHITE&&i.at(x,b-5)==NEUTRAL,"TRADE_IN_NOT_SELECTED");
        for(int y=t+h/2;y<b-h/6;y++)need(i.at(l+1,y)==WHITE&&i.at(r-2,y)==WHITE,"TRADE_IN_SIDE");
    }
    private static void footer(Pixels i,CtripFlightFields.Node n){
        box(i,n);int l=n.left,t=n.top,r=n.right,b=n.bottom,w=r-l,h=b-t;
        need(w>=200&&h>=60&&h<=240&&r+2<i.width,"MODAL_FOOTER_BOUND");
        for(int y=t+h/5;y<t+h/4;y++)for(int x=l+w/5;x<r-w/5;x++){int p=i.at(x,y),red=(p>>>16)&255,green=(p>>>8)&255,blue=p&255;
            need((p>>>24)==255&&red>=250&&green>=60&&green<=150&&blue<=50,"MODAL_CHECKOUT_VISIBLE");}
        for(int y=t+h/3;y<b-h/3;y++)need(i.at(r+2,y)==WHITE,"MODAL_RIGHT_BOUNDARY");
    }
    private static String amount(String raw){need(raw!=null&&raw.matches("[¥￥](?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?"),"LITERAL_RMB_AMOUNT");return raw.substring(1);}
    private static void box(Pixels i,CtripFlightFields.Node n){need(n!=null&&n.left>=0&&n.top>=0&&n.right>n.left&&n.bottom>n.top&&n.right<i.width&&n.bottom<=i.height,"REGION_BOUND");}
    private static void need(boolean yes,String code){if(!yes)throw new IllegalArgumentException("GENERAL_SHOPPING_SKU_"+code);}
}
