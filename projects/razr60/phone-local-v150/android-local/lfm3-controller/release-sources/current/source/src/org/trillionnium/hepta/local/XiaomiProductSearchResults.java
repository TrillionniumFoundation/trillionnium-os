package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read-only current search results in the retained Xiaomi result-page shape.
 * The literal query, complete graph and returned query chain are separately
 * joined by GeneralAppProductResult. No selector or Android authority is made. */
final class XiaomiProductSearchResults {
    static final String SCHEMA="hepta.xiaomi-current-search-results.v1";
    private static final String VIEW="android.view.ViewGroup",TEXT="android.widget.TextView";
    private static final String MONEY="(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?";
    private XiaomiProductSearchResults(){}
    static Map<String,Object> inspect(List<?> nodes,String pkg,int window,int[] windowBounds,String query){
        if(nodes==null||nodes.isEmpty()||nodes.size()>512||!NativeAppGoal.XIAOMI_PACKAGE.equals(pkg)
                ||window<0||windowBounds==null||windowBounds.length!=4||!ProductRequest.literal(query))return null;
        Map<String,Map<?,?>> raw=new LinkedHashMap<>();
        for(Object x:nodes){
            if(!(x instanceof Map))return null;Map<?,?> row=(Map<?,?>)x;Object p=row.get("path");
            if(!(p instanceof String)||!((String)p).matches("0(?:/(?:0|[1-9][0-9]{0,2}))*")
                    ||raw.put((String)p,row)!=null||!pkg.equals(row.get("package"))||!eq(row,"window_id",window)
                    ||!(row.get("visible") instanceof Boolean)||!(row.get("class") instanceof String)
                    ||!(row.get("text") instanceof String)||!(row.get("description") instanceof String)
                    ||!(row.get("view_id") instanceof String)||XiaomiSearchCardFacts.sealedBounds(row)==null)return null;
        }
        for(Map.Entry<String,Map<?,?>> e:raw.entrySet()){
            String p=e.getKey();Map<?,?> row=e.getValue();Object v=row.get("children");
            if(!(v instanceof Integer||v instanceof Long))return null;long count=((Number)v).longValue();
            if(count<0||count>512)return null;
            for(int i=0;i<count;i++)if(!raw.containsKey(p+"/"+i))return null;
            if(!"0".equals(p)){
                Map<?,?> parent=raw.get(parent(p));int index=index(p);
                if(parent==null||index<0||!XiaomiSearchCardFacts.sealedIntegerAtLeast(parent,"children",index+1)
                        ||!parent.get("class").equals(row.get("parent_class")))return null;
            }
            if(Boolean.TRUE.equals(row.get("visible"))&&forbidden((String)row.get("text")))return null;
        }
        Map<?,?> root=raw.get("0"),scroll=raw.get("0/1"),sort=raw.get("0/2");
        if(passive(sort,VIEW,true,false)&&eq(sort,"children",0))
            return inlineResults(raw,root,scroll,sort,windowBounds,query);
        if(!XiaomiSearchCardFacts.sealedBox(root,windowBounds[0],windowBounds[1],windowBounds[2],windowBounds[3])
                ||!passive(root,"android.widget.FrameLayout",false,false)||!eq(root,"children",3)
                ||!(passive(scroll,"android.widget.ScrollView",false,false)||passive(scroll,"android.widget.ScrollView",false,true))
                ||!inside(scroll,root)||!empty(scroll)||!passive(sort,VIEW,false,false)||!eq(sort,"children",3)
                ||!inside(sort,root)||!empty(sort))return null;
        String[] hp={"0/0","0/0/0","0/0/0/0","0/0/0/0/0","0/0/0/0/0/0"};
        String[] ht={VIEW,VIEW,"android.widget.HorizontalScrollView",VIEW,TEXT};Map<?,?> prior=root;
        for(int i=0;i<hp.length;i++){
            Map<?,?> row=raw.get(hp[i]);boolean last=i==hp.length-1;
            if(!passive(row,ht[i],i==1||i==3,false)||!eq(row,"children",last?0:1)||!inside(row,prior)
                    ||!(last?query:"").equals(row.get("text"))||!"".equals(row.get("description"))||!"".equals(row.get("view_id")))return null;
            prior=row;
        }
        Map<?,?> queryRow=prior;
        String[] labels={"综合","销量","价格"};
        for(int i=0;i<3;i++){
            Map<?,?> n=raw.get("0/2/"+i);
            if(!text(n)||!inside(n,sort)||!labels[i].equals(n.get("text")))return null;
        }
        if(edge(queryRow,3)>=edge(scroll,1))return null;
        List<Map<String,Object>> cards=new ArrayList<>();Map<?,?> emptyRow=null;int count=((Number)scroll.get("children")).intValue();
        if(count<1||count>12)return null;
        for(int i=0;i<count;i++){
            String path="0/1/"+i;Map<?,?> row=raw.get(path);
            if(emptyLabel(row==null?null:row.get("text"))){
                if(count!=1||emptyRow!=null||!text(row)||!inside(row,scroll))return null;
                emptyRow=row;continue;
            }
            Map<String,Object> card=card(raw,row,path,scroll);
            if(card==null)return null;cards.add(card);
        }
        if(cards.isEmpty()==(emptyRow==null))return null;
        Map<String,Object> out=new LinkedHashMap<>();
        out.put("schema",SCHEMA);out.put("page_kind",emptyRow==null?"search_cards":"empty_search_results");
        out.put("query_literal",query);out.put("query_sha256",ProductSearchWorkflow.hash(query));out.put("query_source",fact(queryRow));
        out.put("results_container_path","0/1");out.put("complete_raw_nodes",raw.size());
        out.put("displayed_result_count",cards.size());out.put("cards",Collections.unmodifiableList(cards));
        out.put("empty_source",emptyRow==null?JSONObject.NULL:fact(emptyRow));out.put("query_relevance_verified",false);
        out.put("creates_node_reference",false);out.put("grants_action_authority",false);return Collections.unmodifiableMap(out);
    }
    private static Map<String,Object> card(Map<String,Map<?,?>> raw,Map<?,?> row,String path,Map<?,?> scroll){
        if(!passive(row,VIEW,true,false)||!inside(row,scroll)||!empty(row))return null;
        Object cv=row.get("children");if(!(cv instanceof Integer||cv instanceof Long))return null;
        int count=((Number)cv).intValue();if(count<3||count>32)return null;
        List<Map<?,?>> children=new ArrayList<>();List<String> paths=new ArrayList<>();int currency=-1;
        for(int i=0;i<count;i++){
            String p=path+"/"+i;Map<?,?> n=raw.get(p);
            if(!text(n)||!inside(n,row)||!VIEW.equals(n.get("parent_class"))||!visibleText((String)n.get("text")))return null;
            children.add(n);paths.add(p);
            if("￥".equals(n.get("text"))||"¥".equals(n.get("text"))){if(currency>=0)return null;currency=i;}
        }
        int descendants=0;for(String p:raw.keySet())if(p.startsWith(path+"/"))descendants++;
        if(descendants!=count||currency<1||currency+1>=count)return null;
        Map<?,?> title=children.get(0),yen=children.get(currency),price=children.get(currency+1);
        String titleText=(String)title.get("text"),amount=(String)price.get("text");
        if(titleText.matches(MONEY)||emptyLabel(titleText)||!amount.matches(MONEY)||new BigDecimal(amount).signum()<=0
                ||edge(price,1)<=edge(title,3)||!adjacent(yen,price))return null;
        // The title and price must be distinct ordered fields in one current
        // card, never a cross-card or suggestion-list association.
        for(int i=1;i<currency;i++)if(edge(children.get(i),1)<edge(title,3)||edge(children.get(i),3)>edge(price,1))return null;
        Map<String,Object> value=new LinkedHashMap<>();value.put("card_path",path);
        value.put("product_title",titleText);value.put("amount",amount);value.put("currency","CNY");
        value.put("complete_direct_child_paths",Collections.unmodifiableList(paths));
        value.put("title_source",fact(title));value.put("currency_source",fact(yen));value.put("amount_source",fact(price));
        return Collections.unmodifiableMap(value);
    }
    /** The native inline-sort layout is a second closed AX family.  Every
     * node remains in the graph; clipped children never supply a price. */
    private static Map<String,Object> inlineResults(Map<String,Map<?,?>> raw,Map<?,?> root,Map<?,?> scroll,
            Map<?,?> overlay,int[] wb,String query){
        if(!XiaomiSearchCardFacts.sealedBox(root,wb[0],wb[1],wb[2],wb[3])
                ||!passive(root,"android.widget.FrameLayout",false,false)||!eq(root,"children",3)||!empty(root)
                ||!passive(scroll,"android.widget.ScrollView",false,true)||!inside(scroll,root)||!empty(scroll)
                ||!passive(overlay,VIEW,true,false)||!eq(overlay,"children",0)||!inside(overlay,root)||!empty(overlay))return null;
        for(Map<?,?> n:raw.values())if(Boolean.TRUE.equals(n.get("visible"))
                &&((String)n.get("text")).matches("(?s).*(?:广告|加载中|正在加载|网络异常|网络错误|网络不给力|网络连接|请求失败|重新加载|点击重试|暂无网络|无网络|暂时无法|服务异常).*"))return null;
        String[] hp={"0/0","0/0/0","0/0/0/0","0/0/0/0/0","0/0/0/0/0/0"};
        String[] types={VIEW,VIEW,"android.widget.HorizontalScrollView",VIEW,TEXT};
        Map<?,?> previous=root,queryRow=null;
        for(int i=0;i<hp.length;i++){
            Map<?,?> n=raw.get(hp[i]);boolean last=i==4;
            if(!passive(n,types[i],i==1||i==3,false)||!eq(n,"children",last?0:1)||!inside(n,previous)
                    ||!(last?query:"").equals(n.get("text"))||!"".equals(n.get("description"))||!"".equals(n.get("view_id")))return null;
            String mirror="0/1/0"+hp[i].substring(3);Map<?,?> m=raw.get(mirror);
            if(!hiddenPassive(m,types[i],i==1||i==3)||!eq(m,"children",last?0:1)
                    ||!n.get("text").equals(m.get("text"))||!"".equals(m.get("description"))||!"".equals(m.get("view_id"))
                    ||!n.get("bounds").equals(m.get("bounds")))return null;
            previous=n;queryRow=n;
        }
        int children=((Number)scroll.get("children")).intValue();
        if(children<8||children>19)return null;
        String[] labels={"综合","销量","价格","新品优先","筛选"};
        int sortBottom=-1,sortTop=-1,lastRight=Integer.MIN_VALUE;
        for(int i=0;i<labels.length;i++){
            String path="0/1/"+(i+1);Map<?,?> group=raw.get(path),label=raw.get(path+"/0");
            if(!passive(group,VIEW,true,false)||!eq(group,"children",1)||!inside(group,scroll)||!empty(group)
                    ||!text(label)||!inside(label,group)||!labels[i].equals(label.get("text"))
                    ||edge(group,1)<=edge(queryRow,3)||edge(group,0)<lastRight)return null;
            if(i==0){sortTop=edge(group,1);sortBottom=edge(group,3);}
            else if(edge(group,1)!=sortTop||edge(group,3)!=sortBottom)return null;
            lastRight=edge(group,2);
        }
        Map<?,?> filters=raw.get("0/1/6");
        if(!passive(filters,"android.widget.HorizontalScrollView",false,false)||!inside(filters,scroll)||!empty(filters)
                ||edge(filters,1)!=sortBottom||!eq(filters,"children",4))return null;
        // Retained native filter labels identify this result-page family.
        String[] filterLabels={"价格区间","屏幕","电池容量","蓝牙"};lastRight=Integer.MIN_VALUE;
        for(int i=0;i<filterLabels.length;i++){
            String p="0/1/6/"+i;Map<?,?> group=raw.get(p),label=raw.get(p+"/0");
            if(!passive(group,VIEW,true,false)||!eq(group,"children",1)||!inside(group,filters)||!empty(group)
                    ||!text(label)||!inside(label,group)||!filterLabels[i].equals(label.get("text"))
                    ||edge(group,0)<lastRight)return null;
            lastRight=edge(group,2);
        }
        List<Map<String,Object>> cards=new ArrayList<>();List<String> excluded=new ArrayList<>();
        int lastBottom=edge(filters,3);
        for(int i=7;i<children;i++){
            String p="0/1/"+i;Map<?,?> row=raw.get(p);
            if(!passive(row,VIEW,true,false)||!inside(row,scroll)||!empty(row)||edge(row,1)<lastBottom)return null;
            Map<String,Object> c=quotedCard(raw,row,p,scroll);
            if(c==null){
                if(i!=children-1||!clippedBottomCard(raw,row,p,scroll))return null;
                excluded.add(p);
            }else cards.add(c);
            lastBottom=edge(row,3);
        }
        if(cards.isEmpty()||cards.size()>12)return null;
        Map<String,Object> out=new LinkedHashMap<>();
        out.put("schema",SCHEMA);out.put("page_kind","search_cards");out.put("page_layout","inline_sort_filters.v1");
        out.put("query_literal",query);out.put("query_sha256",ProductSearchWorkflow.hash(query));out.put("query_source",fact(queryRow));
        out.put("results_container_path","0/1");out.put("complete_raw_nodes",raw.size());
        out.put("displayed_result_count",cards.size());out.put("observed_card_count",children-7);
        out.put("excluded_incomplete_card_paths",Collections.unmodifiableList(excluded));
        out.put("cards",Collections.unmodifiableList(cards));out.put("empty_source",JSONObject.NULL);
        out.put("query_relevance_verified",false);out.put("creates_node_reference",false);out.put("grants_action_authority",false);
        return Collections.unmodifiableMap(out);
    }
    private static boolean hiddenPassive(Map<?,?> n,String type,boolean click){
        if(n==null||!Boolean.FALSE.equals(n.get("visible")))return false;
        Map<Object,Object> visible=new LinkedHashMap<>();visible.putAll(n);visible.put("visible",true);
        return passive(visible,type,click,false);
    }
    private static boolean clippedBottomCard(Map<String,Map<?,?>> raw,Map<?,?> row,String p,Map<?,?> scroll){
        if(edge(row,3)!=edge(scroll,3)||!XiaomiSearchCardFacts.sealedIntegerAtLeast(row,"children",3))return false;
        int count=((Number)row.get("children")).intValue();if(count>32)return false;
        for(int i=0;i<count;i++){
            Map<?,?> n=raw.get(p+"/"+i);
            if(!hiddenPassive(n,TEXT,false)||!eq(n,"children",0)||!"".equals(n.get("description"))||!"".equals(n.get("view_id"))
                    ||edge(n,1)<edge(scroll,3)||edge(n,3)!=edge(scroll,3)||edge(n,0)<edge(row,0)
                    ||edge(n,2)>edge(row,2)||edge(n,2)<=edge(n,0))return false;
        }
        int descendants=0;for(String path:raw.keySet())if(path.startsWith(p+"/"))descendants++;
        return descendants==count;
    }
    private static Map<String,Object> quotedCard(Map<String,Map<?,?>> raw,Map<?,?> row,String p,Map<?,?> scroll){
        Map<String,Object> base=card(raw,row,p,scroll);if(base==null)return null;
        Map<?,?> source=(Map<?,?>)base.get("currency_source");int yen=index((String)source.get("path"));
        int count=((Number)row.get("children")).intValue(),next=yen+2;
        Map<?,?> price=raw.get(p+"/"+(yen+1)),prior=price,qualifier=null;
        if(next<count&&"起".equals(raw.get(p+"/"+next).get("text"))){
            qualifier=raw.get(p+"/"+next++);if(!adjacent(prior,qualifier))return null;prior=qualifier;
        }
        Map<String,Object> comparison=null;
        if(next<count){
            Map<?,?> n=raw.get(p+"/"+next);String s=(String)n.get("text");
            String label="",role="unlabelled_comparison";
            if(s.startsWith("原价")){label="原价";role="labelled_original";s=s.substring(2);}
            else if(s.startsWith("参考价")){label="参考价";role="labelled_reference";s=s.substring(3);}
            if(s.matches("[￥¥]"+MONEY)){
                if(!adjacent(prior,n)||new BigDecimal(s.substring(1)).signum()<=0)return null;
                comparison=new LinkedHashMap<>();comparison.put("amount",s.substring(1));comparison.put("currency","CNY");
                comparison.put("meaning",role);comparison.put("source",fact(n));
                comparison.put("original_price_label_verified","原价".equals(label));
                comparison.put("historical_original_price_verified",false);prior=n;next++;
            }
        }
        if(next<count){
            Map<?,?> review=raw.get(p+"/"+next++);String s=(String)review.get("text");
            if(!s.matches("[0-9]+(?:\\.[0-9]+)?[万亿]?\\+?条评价[ ]+[0-9]{1,3}%满意")
                    ||edge(review,1)<=edge(price,3))return null;
            int pct=Integer.parseInt(s.substring(s.lastIndexOf(' ')+1,s.indexOf('%')));if(pct>100)return null;
        }
        if(next!=count)return null;
        // A bare amount elsewhere cannot stand in for another product's price.
        for(int i=1;i<yen;i++){
            String s=(String)raw.get(p+"/"+i).get("text");
            if(s.matches("[￥¥]"+MONEY)||s.equals("起")||s.startsWith("原价")||s.startsWith("参考价"))return null;
        }
        Map<String,Object> quote=new LinkedHashMap<>();
        quote.put("schema","hepta.product-displayed-quote.v1");quote.put("amount",base.get("amount"));quote.put("currency","CNY");
        quote.put("price_kind",qualifier==null?"displayed":"starting_from");quote.put("amount_source",base.get("amount_source"));
        quote.put("currency_source",base.get("currency_source"));quote.put("qualifier_source",qualifier==null?JSONObject.NULL:fact(qualifier));
        quote.put("comparison_price",comparison==null?JSONObject.NULL:Collections.unmodifiableMap(comparison));
        quote.put("checkout_price_verified",false);
        Map<String,Object> out=new LinkedHashMap<>(base);out.put("displayed_quote",Collections.unmodifiableMap(quote));
        return Collections.unmodifiableMap(out);
    }
    static String summary(Map<?,?> facts){
        if(facts==null||!SCHEMA.equals(facts.get("schema"))||!(facts.get("query_literal") instanceof String))return null;
        String query=(String)facts.get("query_literal");
        if("empty_search_results".equals(facts.get("page_kind"))&&facts.get("empty_source") instanceof Map){
            Object text=((Map<?,?>)facts.get("empty_source")).get("value");if(!emptyLabel(text))return null;
            return "小米商城搜索“"+query+"”后，当前页面显示“"+text+"”。";
        }
        if(!"search_cards".equals(facts.get("page_kind"))||!(facts.get("cards") instanceof List))return null;
        List<?> cards=(List<?>)facts.get("cards");if(cards.isEmpty()||cards.size()>12)return null;
        StringBuilder out=new StringBuilder("小米商城搜索“").append(query).append("”，当前结果卡显示：");
        for(int i=0;i<cards.size();i++){
            if(!(cards.get(i) instanceof Map))return null;Map<?,?> c=(Map<?,?>)cards.get(i);
            if(!(c.get("product_title") instanceof String)||!(c.get("amount") instanceof String)||!"CNY".equals(c.get("currency"))
                    ||!((String)c.get("amount")).matches(MONEY))return null;
            if(i>0)out.append("；");out.append(c.get("product_title")).append("，人民币 ").append(c.get("amount")).append(" 元");
            if(c.get("displayed_quote") instanceof Map){
                Map<?,?> q=(Map<?,?>)c.get("displayed_quote");
                if("starting_from".equals(q.get("price_kind")))out.append("起");
                else if(!"displayed".equals(q.get("price_kind")))return null;
                if(q.get("comparison_price") instanceof Map){
                    Map<?,?> cp=(Map<?,?>)q.get("comparison_price");Object amount=cp.get("amount");
                    if(!(amount instanceof String)||!((String)amount).matches(MONEY))return null;
                    if("labelled_original".equals(cp.get("meaning")))out.append("（页面标示原价 ").append(amount).append(" 元，历史成交价未核验）");
                    else if("labelled_reference".equals(cp.get("meaning")))out.append("（页面参考价 ").append(amount).append(" 元）");
                    else if("unlabelled_comparison".equals(cp.get("meaning")))out.append("（另列对比价 ").append(amount).append(" 元，原价含义未核验）");
                    else return null;
                }
            }
        }
        return out.append("。此为当前读取的页面展示价，未核验商品匹配、库存、所选规格或结算价。").toString();
    }
    private static boolean emptyLabel(Object value){return "没有找到相关商品".equals(value)||"未找到相关商品".equals(value)
            ||"暂无相关商品".equals(value)||"暂无搜索结果".equals(value);}
    private static boolean forbidden(String s){return s.matches(".*(?:搜索历史|历史搜索|热门搜索|搜索建议|猜你想搜|猜你想买|猜你喜欢|为你推荐|为您推荐|加入购物车|立即购买|提交订单|小米账号登录).*");}
    private static boolean visibleText(String s){return s!=null&&!s.isEmpty()&&s.length()<=256&&!s.contains("…")
            &&GeneralAppTextContract.permitsTypeText(s)&&!s.matches("(?s).*[\\x00-\\x1f\\x7f].*");}
    private static Map<String,Object> fact(Map<?,?> n){Map<String,Object> r=new LinkedHashMap<>();
        r.put("path",n.get("path"));r.put("field","text");r.put("value",n.get("text"));
        r.put("bounds",Collections.unmodifiableList(new ArrayList<Object>((List<?>)n.get("bounds"))));return Collections.unmodifiableMap(r);}
    private static boolean text(Map<?,?> n){return passive(n,TEXT,false,false)&&eq(n,"children",0)
            &&"".equals(n.get("description"))&&"".equals(n.get("view_id"));}
    private static boolean empty(Map<?,?> n){return n!=null&&"".equals(n.get("text"))&&"".equals(n.get("description"))&&"".equals(n.get("view_id"));}
    private static boolean passive(Map<?,?> n,String c,boolean click,boolean scroll){return XiaomiSearchCardFacts.sealedPassive(n,c,click,scroll);}
    private static boolean eq(Map<?,?> n,String k,long v){return XiaomiSearchCardFacts.sealedInteger(n,k,v);}
    private static boolean inside(Map<?,?> a,Map<?,?> b){return XiaomiSearchCardFacts.sealedInside(a,b);}
    private static int edge(Map<?,?> n,int i){return XiaomiSearchCardFacts.sealedCoordinate(XiaomiSearchCardFacts.sealedBounds(n),i);}
    private static String parent(String p){int i=p.lastIndexOf('/');return i<0?"":p.substring(0,i);}
    private static int index(String p){try{return Integer.parseInt(p.substring(p.lastIndexOf('/')+1));}catch(NumberFormatException e){return -1;}}
    private static boolean adjacent(Map<?,?> a,Map<?,?> b){return edge(a,2)<=edge(b,0)
            &&(long)edge(b,0)-edge(a,2)<=Math.max((long)edge(a,3)-edge(a,1),(long)edge(b,3)-edge(b,1))
            &&Math.min(edge(a,3),edge(b,3))>Math.max(edge(a,1),edge(b,1));}
}
