package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Read-only General AX recognition of the reviewed missing-address Xiaomi
 * confirmation layout. No Native Frame is constructed and the payment-labelled
 * footer is never exposed as an action. A preview is not an order or approval. */
final class GeneralAppShoppingConfirmationPreview {
    static final String SCHEMA="hepta.general-shopping-confirmation-preview.v1";
    private static final String TEXT="android.widget.TextView",GROUP="android.view.ViewGroup",SCROLL="android.widget.ScrollView";
    private static final String MONEY="(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?";
    private static final Pattern AMOUNT=Pattern.compile("[¥￥] ?("+MONEY+")");
    private static final Pattern COMBINED=Pattern.compile("[¥￥] ?("+MONEY+") {1,8}[¥￥] ?("+MONEY+")");
    private GeneralAppShoppingConfirmationPreview(){}

    static JSONObject inspect(GeneralAppShoppingPreview.Request request,GeneralAppShoppingPreview.Tree t)throws Exception{
        need(request.valid&&request.ax3000t()&&request.quantity==1
                &&(request.requestedVariant==null||"白色".equals(request.requestedVariant)),"ORIGINAL_PREVIEW_REQUEST");
        Set<String> visible=new TreeSet<>();
        CtripFlightFields.Node root=role(t,visible,"0","android.widget.FrameLayout",18,false,false,"","");
        role(t,visible,"0/0",GROUP,0,true,false,"","返回");
        CtripFlightFields.Node title=role(t,visible,"0/1",TEXT,0,false,false,"确认订单","");
        CtripFlightFields.Node scroll=role(t,visible,"0/2",SCROLL,21,false,true,"","");
        for(int i=0;i<3;i++)role(t,visible,"0/2/"+i,GROUP,1,true,false,"","");
        String[] notices={"政府补贴订单：手机/平板/电脑等3C商品下单15日内签收，其他商品12月31日前签收，到期自动退单。",
                "政府补贴订单：依据国补政策要求，须下单后40日内且12月31日前签收，到期订单自动取消。",
                "政府补贴订单：依据国补政策要求，须下单后20日内且12月31日前签收，到期订单自动取消。"};
        for(int i=0;i<3;i++)role(t,visible,"0/2/"+i+"/0",TEXT,0,false,false,notices[i],"");
        role(t,visible,"0/2/3",GROUP,1,true,false,"","");
        role(t,visible,"0/2/3/0",TEXT,0,false,false,"立即购买","");
        role(t,visible,"0/2/4",GROUP,2,true,false,"","");
        role(t,visible,"0/2/4/0",TEXT,0,false,false,"送给TA","");
        role(t,visible,"0/2/4/1",GROUP,0,true,false,"","");
        CtripFlightFields.Node address=role(t,visible,"0/2/5",GROUP,1,true,false,"","");
        CtripFlightFields.Node addressText=role(t,visible,"0/2/5/0",TEXT,0,false,false,"新增收货地址","");
        CtripFlightFields.Node model=role(t,visible,"0/2/6",TEXT,0,false,false,"Xiaomi路由器AX3000T","");
        CtripFlightFields.Node variant=role(t,visible,"0/2/7",TEXT,0,false,false,"白色","");
        CtripFlightFields.Node merged=role(t,visible,"0/2/8",TEXT,0,false,false,null,"");
        CtripFlightFields.Node qty=role(t,visible,"0/2/9",TEXT,0,false,false,"x 1","");
        CtripFlightFields.Node goods=role(t,visible,"0/2/10",GROUP,3,true,false,"","");
        CtripFlightFields.Node goodsLabel=role(t,visible,"0/2/10/0",TEXT,0,false,false,"商品总价","");
        CtripFlightFields.Node goodsCount=role(t,visible,"0/2/10/1",TEXT,0,false,false," 共1件商品","");
        CtripFlightFields.Node goodsAmount=role(t,visible,"0/2/10/2",TEXT,0,false,false,null,"");
        CtripFlightFields.Node shipping=role(t,visible,"0/2/11",TEXT,0,false,false,"运费","");
        CtripFlightFields.Node shippingValue=role(t,visible,"0/2/12",TEXT,0,false,false,"包邮","");
        role(t,visible,"0/2/13",GROUP,0,true,false,"","");
        role(t,visible,"0/2/14",TEXT,0,false,false,"支付工具","");
        role(t,visible,"0/2/15",GROUP,2,true,false,"","");
        role(t,visible,"0/2/15/0",TEXT,0,false,false,"云闪付","");
        role(t,visible,"0/2/15/1",TEXT,0,false,false,"中国银联股份有限公司","");
        role(t,visible,"0/2/16",GROUP,3,true,false,"","");
        role(t,visible,"0/2/16/0",TEXT,0,false,false,"小米支付","");
        role(t,visible,"0/2/16/1",TEXT,0,false,false,"单单随机减，最高188元","");
        role(t,visible,"0/2/16/2",TEXT,0,false,false,"捷付睿通（内蒙古）支付股份有限公司","");
        role(t,visible,"0/14",TEXT,0,false,false,"明细 ","");
        CtripFlightFields.Node footerCount=role(t,visible,"0/15",TEXT,0,false,false,"共1件商品","");
        role(t,visible,"0/16",GROUP,1,true,false,"","");
        role(t,visible,"0/16/0",TEXT,0,false,false,"享包邮","");
        CtripFlightFields.Node pay=role(t,visible,"0/17",GROUP,1,true,false,"","");
        CtripFlightFields.Node payable=role(t,visible,"0/17/0",TEXT,0,false,false,null,"");
        clipped(t,visible,scroll);
        Set<String> actual=new TreeSet<>();
        for(CtripFlightFields.Node n:t.tree.nodes)if(n.visible){
            need(n.usable()&&(n==root||n.within(t.id(n.parent))),"VISIBLE_PARENT_GEOMETRY");actual.add(n.path);
        }
        need(actual.equals(visible),"CLOSED_VISIBLE_MEMBERSHIP");
        need(title.bottom<=scroll.top&&address.bottom<=model.top&&model.bottom<=variant.top
                &&variant.bottom<=merged.top&&merged.right<=qty.left&&overlapY(merged,qty)
                &&Math.max(merged.bottom,qty.bottom)<=goods.top&&goodsLabel.right==goodsCount.left
                &&goodsCount.right==goodsAmount.left&&overlapY(goodsLabel,goodsAmount)
                &&goods.bottom<=shipping.top&&shipping.right<shippingValue.left&&overlapY(shipping,shippingValue)
                &&scroll.bottom<footerCount.top&&footerCount.bottom<pay.top,"ORDERED_VALUE_ASSOCIATION");
        Matcher unit=COMBINED.matcher(merged.text.replace('\u00a0',' '));
        need(unit.matches(),"UNRESOLVED_UNIT_FIELD_HAS_TWO_LITERAL_AMOUNTS");
        JSONArray tokens=new JSONArray().put(positive(unit.group(1))).put(positive(unit.group(2)));
        String subtotal=amount(goodsAmount.text);
        need(payable.text.startsWith("支付宝支付"),"REAL_PAYMENT_LABEL_NOT_SUBMIT");
        String total=amount(payable.text.substring("支付宝支付".length()));
        need(new BigDecimal(total).compareTo(new BigDecimal(subtotal))==0
                &&new BigDecimal(total).compareTo(request.maximum)<=0,"CURRENT_DISPLAYED_TOTAL_AND_BUDGET");
        CtripFlightFields.Node[] readable={title,model,variant,merged,qty,goodsLabel,goodsCount,goodsAmount,
                shipping,shippingValue,addressText,footerCount,payable};
        for(CtripFlightFields.Node text:readable)for(CtripFlightFields.Node peer:t.tree.nodes){
            if(!peer.visible||text==peer||text.path.startsWith(peer.path+"/")||peer.path.startsWith(text.path+"/"))continue;
            need(!overlapY(text,peer)||text.right<=peer.left||peer.right<=text.left,"READABLE_ROLE_OCCLUDED");
        }
        JSONObject values=new JSONObject().put("product",model.text).put("selected_variant",variant.text).put("quantity",1)
                .put("line_items",1).put("currency","CNY").put("goods_total",subtotal).put("payable_total",total)
                .put("shipping_display",shippingValue.text).put("shipping_address_state","missing_add_shipping_address")
                .put("merchant",JSONObject.NULL).put("opaque_sku_id",JSONObject.NULL).put("unit_amount",JSONObject.NULL)
                .put("unit_amount_observation_state","unknown_combined_native_price_text")
                .put("combined_unit_price_raw_text",merged.text).put("combined_unit_price_literal_amounts",tokens)
                .put("payment_control_raw_text",payable.text);
        return new JSONObject().put("schema",SCHEMA).put("displayed",values).put("raw_facts",t.facts(readable))
                .put("currency_basis","reviewed_CN_Xiaomi_installation_and_literal_yuan_amounts")
                .put("current_payable_independently_read",true).put("unit_amount_inferred",false)
                .put("native_frame_or_receipt_claimed",false).put("confirmation_page_verified",true)
                .put("order_ready",false).put("order_created",false).put("address_input_authorized",false)
                .put("order_submission_authorized",false).put("payment_authorized",false).put("grants_action_authority",false);
    }

    private static CtripFlightFields.Node role(GeneralAppShoppingPreview.Tree t,Set<String> visible,String path,
            String kind,int children,boolean click,boolean scroll,String text,String description)throws Exception{
        CtripFlightFields.Node n=t.path(path);JSONObject r=n==null?null:t.raw.get(n.id);
        need(n!=null&&n.usable()&&kind.equals(n.clazz)&&n.children==children&&n.clickable==click
                &&n.actions.contains(16)==click&&n.scrollable==scroll&&n.resource.isEmpty()
                &&description.equals(n.description)&&(text==null||text.equals(n.text))&&n.enabled
                &&!n.password&&!n.editable&&!n.selected&&!n.checkable&&!n.checked
                &&!r.getBoolean("focused")&&!r.getBoolean("heading")&&!r.getBoolean("collection")
                &&!r.getBoolean("showing_hint_text")&&r.getString("hint").isEmpty(),"LITERAL_ROLE_"+path);
        need(visible.add(path),"UNIQUE_ROLE");return n;
    }
    private static void clipped(GeneralAppShoppingPreview.Tree t,Set<String> visible,CtripFlightFields.Node scroll)throws Exception{
        CtripFlightFields.Node raw=t.path("0/2/17");if(raw==null||!raw.visible)return;
        CtripFlightFields.Node n=role(t,visible,"0/2/17",GROUP,3,true,false,"","");
        CtripFlightFields.Node previous=t.path("0/2/16");
        need(previous!=null&&n.left==previous.left&&n.right==previous.right&&n.top==previous.bottom
                &&n.bottom==scroll.bottom&&n.bottom-n.top>0&&n.bottom-n.top<=12&&n.within(scroll),"CLIPPED_PAYMENT_STRIP");
        String[] labels={"支付宝支付","推荐","支付宝（中国）网络技术有限公司"};int top=scroll.bottom;
        for(int i=0;i<labels.length;i++){
            CtripFlightFields.Node c=t.path(n.path+"/"+i);
            need(c!=null&&!c.visible&&t.neutral(c)&&TEXT.equals(c.clazz)&&c.children==0&&labels[i].equals(c.text)
                    &&!c.clickable&&!c.scrollable&&!c.actions.contains(16)&&c.left>=n.left&&c.right<=n.right
                    &&c.left<c.right&&c.top>top&&c.bottom==scroll.bottom,"HIDDEN_PAYMENT_CHILD");top=c.top;
        }
    }
    private static boolean overlapY(CtripFlightFields.Node a,CtripFlightFields.Node b){return Math.max(a.top,b.top)<Math.min(a.bottom,b.bottom);}
    private static String amount(String raw){Matcher m=AMOUNT.matcher(raw);need(m.matches(),"LITERAL_AMOUNT");return positive(m.group(1));}
    private static String positive(String raw){need(new BigDecimal(raw).signum()>0,"POSITIVE_AMOUNT");return raw;}
    private static void need(boolean yes,String reason){if(!yes)throw new IllegalArgumentException("GENERAL_SHOPPING_CONFIRMATION_"+reason);}
}
