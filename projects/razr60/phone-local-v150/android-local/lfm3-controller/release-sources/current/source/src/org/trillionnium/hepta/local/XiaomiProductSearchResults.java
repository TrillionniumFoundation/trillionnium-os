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
