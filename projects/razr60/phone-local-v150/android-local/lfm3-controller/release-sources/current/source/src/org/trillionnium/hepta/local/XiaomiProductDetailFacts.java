package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Pure fields from complete General AX rows. No NativeAppEvidence.Frame,
 * purchase request, NodeRef, input authority or serialized progress is made. */
final class XiaomiProductDetailFacts {
    static final String SCHEMA="hepta.xiaomi-current-product-detail.v1";
    static final String PACKAGE=NativeAppGoal.XIAOMI_PACKAGE;
    static final String GROUP="android.view.ViewGroup",TEXT="android.widget.TextView",SCROLL="android.widget.ScrollView";
    private static final String MONEY="(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?";
    private static final Pattern AMOUNT=Pattern.compile("("+MONEY+")元(?:划线价("+MONEY+")元)?");
    private XiaomiProductDetailFacts(){}

    static final class Tree {
        final CtripFlightFields.Tree tree;final Map<String,JSONObject> raw=new LinkedHashMap<>();
        Tree(JSONArray rows,int window)throws Exception{
            tree=new CtripFlightFields.Tree(rows,window);
            CtripFlightFields.Node root=tree.byPath.get("0");
            need(root!=null&&root.parent.isEmpty()&&root.usable()&&"android.widget.FrameLayout".equals(root.clazz)
                    &&root.left==0&&root.top==0&&root.right<=8192&&root.bottom<=8192,"COMPLETE_ROOT");
            for(int i=0;i<rows.length();i++){
                JSONObject r=rows.getJSONObject(i);String id=s(r,"id");raw.put(id,r);
                for(String k:new String[]{"visible","enabled","password","editable","clickable","scrollable","selected","checkable","checked","focused","heading","collection","showing_hint_text"})
                    bool(r,k);
                for(String k:new String[]{"text","description","hint","resource","class","path","parent"})s(r,k);
                need(integer(r.get("window"))==window&&integer(r.get("children"))>=0
                        &&integer(r.get("children"))<=512,"EXACT_INTEGER_WINDOW_AND_CHILDREN");
                JSONArray bounds=r.getJSONArray("bounds");need(bounds.length()==4,"FOUR_BOUNDS");
                for(int k=0;k<4;k++){long value=integer(bounds.get(k));
                    need(value>=Integer.MIN_VALUE&&value<=Integer.MAX_VALUE,"EXACT_INTEGER_BOUNDS");}
                JSONArray actions=r.getJSONArray("actions");Set<Long> seen=new HashSet<>();
                for(int k=0;k<actions.length();k++){long value=integer(actions.get(k));
                    need(value>=Integer.MIN_VALUE&&value<=Integer.MAX_VALUE&&seen.add(value),"EXACT_UNIQUE_INTEGER_ACTION");}
            }
            for(CtripFlightFields.Node n:tree.nodes){
                need(n.children>=0&&n.children<=512,"CHILD_BOUND");int count=0;
                for(CtripFlightFields.Node c:tree.nodes)if(n.id.equals(c.parent))count++;
                need(count==n.children,"COMPLETE_CHILD_COUNT");
                for(int i=0;i<n.children;i++)need(tree.byPath.containsKey(n.path+"/"+i),"COMPLETE_CHILD_INDEX");
                if(!"0".equals(n.path))need(!n.parent.isEmpty(),"ONE_ROOT");
                if(n.visible)need(n.usable()&&n.left>=root.left&&n.top>=root.top&&n.right<=root.right&&n.bottom<=root.bottom,"VISIBLE_ROOT_BOUNDS");
            }
        }
        CtripFlightFields.Node path(String p){return tree.byPath.get(p);}
        CtripFlightFields.Node id(String id){return tree.byId.get(id);}
        boolean neutral(CtripFlightFields.Node n){
            if(n==null||!n.enabled||!n.resource.isEmpty()||!n.description.isEmpty()||n.editable||n.password||n.selected||n.checkable||n.checked)return false;
            JSONObject r=raw.get(n.id);return !r.optBoolean("focused")&&!r.optBoolean("heading")&&!r.optBoolean("collection")
                    &&!r.optBoolean("showing_hint_text")&&r.optString("hint").isEmpty();
        }
        CtripFlightFields.Node role(String p,String clazz,int children,boolean click,boolean scroll,String text)throws Exception{
            CtripFlightFields.Node n=path(p);
            need(n!=null&&neutral(n)&&n.usable()&&clazz.equals(n.clazz)&&n.children==children
                    &&n.clickable==click&&n.actions.contains(16)==click&&n.scrollable==scroll
                    &&(text==null||text.equals(n.text)),"LITERAL_ROLE_"+p);
            return n;
        }
        JSONArray facts(CtripFlightFields.Node... nodes)throws Exception{
            JSONArray a=new JSONArray();for(CtripFlightFields.Node n:nodes)a.put(n.fact("text"));return a;
        }
        List<Map<String,Object>> neutralRows()throws Exception{
            List<Map<String,Object>> out=new ArrayList<>();
            for(CtripFlightFields.Node n:tree.nodes){
                JSONObject r=raw.get(n.id);Map<String,Object> v=new LinkedHashMap<>();
                v.put("path",n.path);v.put("package",PACKAGE);v.put("window_id",n.window);v.put("class",n.clazz);
                v.put("text",n.text);v.put("description",n.description);v.put("view_id",n.resource);
                v.put("parent_class",n.parent.isEmpty()?"":tree.byId.get(n.parent).clazz);v.put("children",n.children);
                v.put("bounds",Arrays.asList(n.left,n.top,n.right,n.bottom));
                for(String k:new String[]{"visible","enabled","password","editable","focused","selected","checkable","checked","clickable","scrollable"})
                    v.put(k,r.getBoolean(k));
                v.put("action_click",n.actions.contains(16));
                Set<String> directions=new TreeSet<>();
                for(int a:n.actions){if(a==4096)directions.add("forward");if(a==8192)directions.add("backward");
                    if(a==16908344)directions.add("up");if(a==16908345)directions.add("left");if(a==16908346)directions.add("down");if(a==16908347)directions.add("right");}
                v.put("scroll_actions",ObservedScrollActions.observed(directions).fingerprintInput());out.add(v);
            }return out;
        }
    }

    static JSONObject searchCards(JSONArray nodes,int window,String query)throws Exception{
        need(ProductRequest.literal(query),"LITERAL_QUERY");
        Tree t=new Tree(nodes,window);CtripFlightFields.Node root=t.path("0");
        Map<String,Object> actual=XiaomiProductSearchResults.inspect(t.neutralRows(),PACKAGE,window,
                new int[]{root.left,root.top,root.right,root.bottom},query);
        need(actual!=null&&"search_cards".equals(actual.get("page_kind")),"CURRENT_COMPLETE_SEARCH_CARDS");
        JSONObject out=new JSONObject(actual);JSONArray all=out.getJSONArray("cards"),offered=new JSONArray();
        Set<String> names=new HashSet<>();
        for(int i=0;i<all.length();i++){
            JSONObject card=all.getJSONObject(i);String name=s(card,"product_title");
            CtripFlightFields.Node node=t.path(s(card,"card_path"));
            need(node!=null&&node.click(),"CURRENT_CLICKABLE_CARD");
            if(literal(name,256)&&name.contains(query)){
                need(names.add(name),"DISTINCT_CURRENT_PRODUCT_TITLES");
                offered.put(new JSONObject(card.toString()).put("node_id",node.id)
                        .put("card_source",node.fact("text")).put("query_title_literal_matched",true));
            }
        }
        need(offered.length()>0&&offered.length()<=12,"MATCHING_CURRENT_CARD_REQUIRED");
        return new JSONObject().put("schema","hepta.xiaomi-readonly-detail-card-offer.v1")
                .put("query_literal",query).put("query_sha256",sha(query)).put("cards",offered)
                .put("complete_results",out).put("source","current_complete_general_ax_search_results")
                .put("model_selection_required",true).put("default_card_selected",false)
                .put("grants_action_authority",false);
    }

    static JSONObject card(JSONObject offer,String node)throws Exception{
        need("hepta.xiaomi-readonly-detail-card-offer.v1".equals(s(offer,"schema")),"CARD_OFFER_SCHEMA");
        JSONObject found=null;JSONArray cards=offer.getJSONArray("cards");
        for(int i=0;i<cards.length();i++){JSONObject value=cards.getJSONObject(i);
            if(node.equals(s(value,"node_id"))){need(found==null,"UNIQUE_CARD_ID");found=value;}}
        need(found!=null,"MODEL_SELECTED_CURRENT_CARD");return new JSONObject(found.toString());
    }

    /** A known native detail relationship, read directly from General rows.
     * Unlike the old fixed AX3000T parser, the exact title is the live model-
     * selected search card. The amount comes only from a complete accessible
     * description, never styled/concatenated child text or the search price. */
    static JSONObject inspect(JSONArray nodes,int window,JSONObject selected,String query)throws Exception{
        Tree t=new Tree(nodes,window);String title=s(selected,"product_title");
        need(ProductRequest.literal(query)&&literal(title,256)&&title.contains(query)
                &&Boolean.TRUE.equals(selected.opt("query_title_literal_matched")),"SELECTED_LITERAL_TITLE");
        CtripFlightFields.Node root=t.path("0"),scroll=t.path("0/0");
        need(root!=null&&scroll!=null&&SCROLL.equals(scroll.clazz)&&scroll.usable()&&scroll.scrollable
                &&!scroll.clickable&&!scroll.actions.contains(16)&&t.neutral(scroll)&&scroll.text.isEmpty()
                &&scroll.parent.equals(root.id)&&scroll.within(root),"ONE_CURRENT_DETAIL_SCROLL");
        for(CtripFlightFields.Node n:t.tree.nodes)if(n.visible){
            need(!n.editable&&!n.password,"NO_EDITOR_OR_PASSWORD_DETAIL");
            need(!Arrays.asList("综合","销量","搜索历史","热门搜索","小米账号登录","提交订单","确认订单","立即支付","付款成功").contains(n.text),"NOT_SEARCH_LOGIN_OR_CHECKOUT");
        }
        CtripFlightFields.Node model=null;
        for(CtripFlightFields.Node n:t.tree.nodes)if(n.visible&&title.equals(n.text)){
            need(model==null&&TEXT.equals(n.clazz)&&plain(t,n,false)&&n.children==0
                    &&n.parent.equals(scroll.id)&&n.within(scroll),"UNIQUE_VISIBLE_DIRECT_DETAIL_TITLE");model=n;
        }
        need(model!=null,"CURRENT_DETAIL_EXACT_SELECTED_TITLE");

        // Both footer controls are identification evidence only. This domain
        // never offers, prepares or dispatches either control.
        CtripFlightFields.Node[] footer=new CtripFlightFields.Node[2],labels=new CtripFlightFields.Node[2];
        String[] values={"加入购物车","立即购买"};
        for(int i=0;i<2;i++){
            CtripFlightFields.Node label=null;
            for(CtripFlightFields.Node n:t.tree.nodes)if(n.visible&&values[i].equals(n.text)){
                need(label==null&&TEXT.equals(n.clazz)&&plain(t,n,false)&&n.children==0,"UNIQUE_DETAIL_FOOTER_LABEL");label=n;
            }
            need(label!=null,"CURRENT_DETAIL_FOOTER");
            CtripFlightFields.Node button=t.tree.byId.get(label.parent);
            need(button!=null&&GROUP.equals(button.clazz)&&plain(t,button,true)&&button.text.isEmpty()
                    &&button.children==1&&button.parent.equals(root.id)&&label.within(button)
                    &&button.within(root)&&button.top>=scroll.bottom,"DETAIL_FOOTER_OUTSIDE_PRODUCT_SCROLL");
            footer[i]=button;labels[i]=label;
        }
        need(footer[0].right<=footer[1].left&&Math.min(footer[0].bottom,footer[1].bottom)>Math.max(footer[0].top,footer[1].top),"DISTINCT_ORDERED_DETAIL_FOOTER");

        CtripFlightFields.Node price=null,mirror=null;Matcher matched=null;
        List<CtripFlightFields.Node> descriptions=new ArrayList<>();
        for(CtripFlightFields.Node n:t.tree.nodes)if(n.visible&&AMOUNT.matcher(n.description).matches()){
            need(GROUP.equals(n.clazz)&&plainDescription(t,n)&&n.within(scroll),"PASSIVE_PRICE_DESCRIPTION");
            descriptions.add(n);
            if(n.parent.equals(scroll.id)){
                need(price==null,"UNIQUE_DIRECT_DETAIL_PRICE_GROUP");price=n;matched=AMOUNT.matcher(n.description);need(matched.matches(),"PRICE_DESCRIPTION");
            }
        }
        need(price!=null&&price.bottom<=model.top,"PRICE_ABOVE_SELECTED_TITLE");
        if(descriptions.size()==2){
            for(CtripFlightFields.Node n:descriptions)if(n!=price)mirror=n;
            need(mirror!=null&&mirror.parent.equals(price.id)&&mirror.description.equals(price.description)
                    &&mirror.within(price)&&mirror.children==1,"EXACT_PARENT_CHILD_PRICE_MIRROR");
        }else need(descriptions.size()==1,"NO_COMPETING_DETAIL_PRICE");
        String amount=matched.group(1),comparison=matched.group(2);
        need(new BigDecimal(amount).signum()>0&&(comparison==null||new BigDecimal(comparison).signum()>0),"POSITIVE_CURRENT_DISPLAY_PRICE");
        for(CtripFlightFields.Node n:t.tree.nodes)if(n.visible){
            boolean withinPrice=n==price||n.path.startsWith(price.path+"/");
            if(!withinPrice&&n.description.matches(".*[0-9].*(?:元|[¥￥]).*"))
                need(n.description.matches("(?:分期最高减|预计得)[0-9]+(?:\\.[0-9]{1,2})?(?:元|米金)"),"NO_COMPETING_ACCESSIBLE_PRICE");
        }

        // Retain only consecutive, literal visible product-description rows
        // immediately following the exact title in the same product scroll.
        // Stop at a section/control boundary; never infer offscreen details.
        JSONArray details=new JSONArray();int at=index(model.path)+1,last=model.bottom;
        for(;at<scroll.children;at++){
            CtripFlightFields.Node n=t.path(scroll.path+"/"+at);
            if(n==null||!n.visible||!TEXT.equals(n.clazz)||!plain(t,n,false)||n.children!=0
                    ||!n.within(scroll)||n.top<last||!literal(n.text,256)||section(n.text))break;
            need(!n.text.matches(".*(?:加入购物车|提交订单|立即购买|确认支付|立即支付|小米账号登录).*"),"DETAIL_TEXT_IS_NOT_ACTION");
            need(details.length()<8,"VISIBLE_DESCRIPTION_BOUND");
            details.put(n.fact("text"));last=n.bottom;
        }
        need(details.length()>0,"CURRENT_VISIBLE_PRODUCT_DESCRIPTION_REQUIRED");
        JSONArray sources=new JSONArray().put(model.fact("text")).put(price.fact("description"));
        if(mirror!=null)sources.put(mirror.fact("description"));
        sources.put(labels[0].fact("text")).put(labels[1].fact("text"));
        return new JSONObject().put("schema",SCHEMA).put("page_kind","product_detail")
                .put("product_title",title).put("amount",amount).put("currency","CNY")
                .put("comparison_amount",comparison==null?JSONObject.NULL:comparison)
                .put("comparison_kind",comparison==null?JSONObject.NULL:"explicit_strikethrough_label")
                .put("selected_search_card_path",s(selected,"card_path")).put("selected_search_card_title",title)
                .put("selected_search_card_displayed_amount",s(selected,"amount"))
                .put("same_selected_title_verified",true).put("complete_raw_nodes",nodes.length())
                .put("product_scroll_path",scroll.path).put("title_path",model.path).put("price_path",price.path)
                .put("price_source","complete_accessibility_description").put("sources",sources).put("visible_detail_texts",details)
                .put("native_capture_claimed",false).put("search_price_used_as_detail_price",false)
                .put("merged_child_text_used_as_amount",false).put("selected_sku_verified",false)
                .put("stock_verified",false).put("checkout_price_verified",false)
                .put("order_or_payment_verified",false).put("grants_action_authority",false);
    }

    private static boolean plain(Tree t,CtripFlightFields.Node n,boolean click){
        return n!=null&&t.neutral(n)&&n.usable()&&n.clickable==click&&n.actions.contains(16)==click&&!n.scrollable;
    }
    private static boolean plainDescription(Tree t,CtripFlightFields.Node n)throws Exception{
        if(n==null||!n.usable()||n.clickable||n.actions.contains(16)||n.editable||n.password||n.scrollable
                ||n.selected||n.checkable||n.checked||!n.text.isEmpty()||!n.resource.isEmpty())return false;
        JSONObject r=t.raw.get(n.id);
        return !bool(r,"focused")&&!bool(r,"heading")&&!bool(r,"collection")&&!bool(r,"showing_hint_text")&&s(r,"hint").isEmpty();
    }
    private static boolean section(String s){
        for(String p:new String[]{"已选","配送","送至","服务","活动","优惠","评价","商品评价","详情","商品详情","推荐",
                "猜你喜欢","为你推荐","购买须知","规格参数","更多优惠","政府补贴","以旧换新","实名后","预计得"})
            if(s.startsWith(p))return true;return false;
    }
    private static int index(String path){try{return Integer.parseInt(path.substring(path.lastIndexOf('/')+1));}catch(RuntimeException x){return -1;}}
    static boolean literal(String s,int max){
        if(s==null||s.isEmpty()||s.length()>max||!s.equals(s.trim())||s.contains("…"))return false;
        for(int i=0;i<s.length();){int c=s.codePointAt(i);i+=Character.charCount(c);
            if(Character.isISOControl(c)||Character.getType(c)==Character.FORMAT||c==0xfffd
                    ||c>=0xd800&&c<=0xdfff||Character.isWhitespace(c)&&c!=' ')return false;}
        return true;
    }
    static String sha(String s){return GeneralAppContract.sha(s.getBytes(StandardCharsets.UTF_8));}
    static String s(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof String,"STRING_"+k);return (String)v;}
    static long integer(Object v){need(v instanceof Integer||v instanceof Long,"INTEGER");return ((Number)v).longValue();}
    static long n(JSONObject o,String k)throws Exception{return integer(o.get(k));}
    static boolean bool(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof Boolean,"BOOLEAN_"+k);return Boolean.TRUE.equals(v);}
    static void need(boolean yes,String code){if(!yes)throw new IllegalArgumentException("GENERAL_PRODUCT_DETAIL_"+code);}
}
