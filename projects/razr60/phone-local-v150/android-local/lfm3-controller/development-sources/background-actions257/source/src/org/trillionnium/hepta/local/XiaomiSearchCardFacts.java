package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Read-only facts from one complete AX tree, not a Frame, NodeRef or action.
 * The finite direct-card template comes from NativeXiaomiProductPage. The
 * primitive sealed predicates below are also used by that existing parser.
 * The caller must independently bind the tree to its current owned window.
 */
final class XiaomiSearchCardFacts {
    static final String TITLE="Xiaomi路由器AX3000T";
    private static final String VIEW="android.view.ViewGroup",TEXT="android.widget.TextView";
    private static final String MONEY="(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?";
    private static final Pattern NUMBER=Pattern.compile(MONEY),SECONDARY=Pattern.compile("[¥￥]("+MONEY+")");
    private XiaomiSearchCardFacts(){}

    /** A displayed search-card quote only. This does not establish a submitted
     * query, a detail-page price, stock, a selected SKU, checkout or an order. */
    static Map<String,Object> inspect(List<?> nodes,String pkg,int window,int[] windowBounds){
        if(nodes==null||nodes.isEmpty()||nodes.size()>512||!NativeAppGoal.XIAOMI_PACKAGE.equals(pkg)
                ||window<0||windowBounds==null||windowBounds.length!=4)return null;
        Map<String,Map<?,?>> raw=new LinkedHashMap<String,Map<?,?>>();
        for(Object value:nodes){
            if(!(value instanceof Map))return null;Map<?,?> row=(Map<?,?>)value;
            Object pathValue=row.get("path");
            if(!(pathValue instanceof String)||!((String)pathValue).matches("0(?:/(?:0|[1-9][0-9]{0,2}))*"))return null;
            String path=(String)pathValue;
            if(raw.put(path,row)!=null||!pkg.equals(row.get("package"))||!sealedInteger(row,"window_id",window)
                    ||!(row.get("visible") instanceof Boolean)||!(row.get("class") instanceof String)
                    ||!(row.get("text") instanceof String)||!(row.get("description") instanceof String)
                    ||!(row.get("view_id") instanceof String)||sealedBounds(row)==null)return null;
        }
        // Every child slot is present, including invisible nodes. Never infer
        // completeness from only the retained or model-visible projection.
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet()){
            String path=entry.getKey();Map<?,?> row=entry.getValue();Object countValue=row.get("children");
            if(!(countValue instanceof Integer||countValue instanceof Long))return null;
            long count=((Number)countValue).longValue();if(count<0||count>512)return null;
            for(int i=0;i<count;i++)if(!raw.containsKey(path+"/"+i))return null;
            if(!"0".equals(path)){
                Map<?,?> parent=raw.get(parent(path));int index=childIndex(path);
                if(parent==null||index<0||!sealedIntegerAtLeast(parent,"children",index+1)
                        ||!parent.get("class").equals(row.get("parent_class")))return null;
            }
        }
        Map<?,?> root=raw.get("0"),scroll=raw.get("0/1");Map<?,?> model=null;
        int titles=0,queries=0,sort=0,sales=0,price=0;
        for(Map<?,?> row:raw.values()){
            if(TITLE.equals(row.get("text"))){titles++;model=row;}
            if(Boolean.TRUE.equals(row.get("visible"))&&TEXT.equals(row.get("class"))){
                Object text=row.get("text");
                if(NativeAppGoal.PRODUCT_MODEL.equals(text))queries++;
                if("综合".equals(text))sort++;if("销量".equals(text))sales++;if("价格".equals(text))price++;
                if("加入购物车".equals(text)||"立即购买".equals(text)||"小米账号登录".equals(text))return null;
            }
        }
        if(titles!=1||queries!=1||sort!=1||sales!=1||price!=1||model==null)return null;
        String modelPath=(String)model.get("path"),cardPath=parent(modelPath);
        Map<?,?> card=raw.get(cardPath);
        if(!"0/1".equals(parent(cardPath))||!modelPath.equals(cardPath+"/0")
                ||!sealedBox(root,windowBounds[0],windowBounds[1],windowBounds[2],windowBounds[3])
                ||!sealedPassive(root,"android.widget.FrameLayout",false,false)||!sealedInteger(root,"children",3)
                ||!resultsContainer(scroll)||!sealedInside(scroll,root)
                ||!sealedPassive(card,VIEW,true,false)||!sealedInteger(card,"children",12)||!sealedInside(card,scroll)
                ||!empty(card,"text","description","view_id"))return null;
        String[] headerPaths={"0/0","0/0/0","0/0/0/0","0/0/0/0/0","0/0/0/0/0/0"};
        String[] headerTypes={VIEW,VIEW,"android.widget.HorizontalScrollView",VIEW,TEXT};Map<?,?> previous=root;
        for(int i=0;i<headerPaths.length;i++){
            Map<?,?> row=raw.get(headerPaths[i]);boolean query=i==headerPaths.length-1;
            if(!sealedPassive(row,headerTypes[i],i==1||i==3,false)||!sealedInteger(row,"children",query?0:1)
                    ||!sealedInside(row,previous)||!(query?NativeAppGoal.PRODUCT_MODEL:"").equals(row.get("text"))
                    ||!empty(row,"description","view_id"))return null;
            previous=row;
        }
        Map<?,?> query=raw.get(headerPaths[4]);
        if(edge(query,3)>=edge(card,1))return null;
        String[] literal={TITLE,"满血WiFi6，3000兆级无线速率","适用面积","≤120㎡","无线速率","3000M级","整机接口","WAN/LAN*4（自适应）"};
        List<Map<?,?>> children=new ArrayList<Map<?,?>>();List<String> paths=new ArrayList<String>();
        for(int i=0;i<12;i++){
            String path=cardPath+"/"+i;Map<?,?> child=raw.get(path);
            if(!sealedPassive(child,TEXT,false,false)||!sealedInteger(child,"children",0)||!sealedInside(child,card)
                    ||!VIEW.equals(child.get("parent_class"))||!empty(child,"description","view_id"))return null;
            String text=(String)child.get("text");if(text.contains("…"))return null;
            if(i<literal.length&&!literal[i].equals(text))return null;
            if(i==8&&!("￥".equals(text)||"¥".equals(text)))return null;
            if(i==9&&!NUMBER.matcher(text).matches())return null;
            if(i==10&&!SECONDARY.matcher(text).matches())return null;
            if(i==11&&!text.matches("[0-9]{1,8}(?:\\.[0-9]{1,2})?万?\\+?条评价 {1,8}(?:100|[1-9]?[0-9])%满意"))return null;
            children.add(child);paths.add(path);
        }
        for(int i=1;i<8;i++)if(edge(children.get(i),1)<edge(model,3)||edge(children.get(i),3)>edge(children.get(9),1))return null;
        if(edge(children.get(11),1)<=Math.max(edge(children.get(9),3),edge(children.get(10),3)))return null;
        int descendants=0;for(String path:raw.keySet())if(path.startsWith(cardPath+"/"))descendants++;
        if(descendants!=12||!adjacent(children.get(8),children.get(9))||!adjacent(children.get(9),children.get(10))
                ||edge(children.get(9),1)<=edge(model,3))return null;
        String amount=(String)children.get(9).get("text"),secondary=(String)children.get(10).get("text");
        BigDecimal value=new BigDecimal(amount),comparison=new BigDecimal(secondary.substring(1));
        if(value.signum()<=0||comparison.signum()<=0)return null;
        Map<String,Object> proof=new LinkedHashMap<String,Object>();
        proof.put("schema","hepta.xiaomi-complete-search-card-facts.v1");proof.put("page_kind","search_card");
        proof.put("product_model",NativeAppGoal.PRODUCT_MODEL);proof.put("product_title",TITLE);
        proof.put("amount",value.toPlainString());proof.put("currency","CNY");
        proof.put("comparison_amount",comparison.toPlainString());proof.put("comparison_kind","secondary_display_amount");
        proof.put("comparison_strikethrough_semantics_observed",false);proof.put("complete_raw_nodes",raw.size());
        proof.put("card_path",cardPath);proof.put("complete_direct_child_paths",Collections.unmodifiableList(paths));
        List<Map<String,Object>> sources=new ArrayList<Map<String,Object>>();
        for(Map<?,?> row:new Map<?,?>[]{query,model,children.get(8),children.get(9),children.get(10)})sources.add(fact(row));
        proof.put("sources",Collections.unmodifiableList(sources));proof.put("creates_node_reference",false);
        proof.put("grants_action_authority",false);return Collections.unmodifiableMap(proof);
    }
    private static Map<String,Object> fact(Map<?,?> row){
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("path",row.get("path"));value.put("field","text");value.put("value",row.get("text"));
        value.put("bounds",Collections.unmodifiableList(new ArrayList<Object>((List<?>)row.get("bounds"))));
        return Collections.unmodifiableMap(value);
    }
    private static boolean empty(Map<?,?> row,String... keys){if(row==null)return false;for(String key:keys)if(!"".equals(row.get(key)))return false;return true;}
    private static boolean resultsContainer(Map<?,?> row){
        return sealedPassive(row,"android.widget.ScrollView",false,false)||sealedPassive(row,"android.widget.ScrollView",false,true);
    }
    private static int edge(Map<?,?> row,int index){return sealedCoordinate(sealedBounds(row),index);}
    private static String parent(String path){int slash=path.lastIndexOf('/');return slash<0?"":path.substring(0,slash);}
    private static int childIndex(String path){try{return Integer.parseInt(path.substring(path.lastIndexOf('/')+1));}catch(NumberFormatException e){return -1;}}
    private static boolean adjacent(Map<?,?> a,Map<?,?> b){
        String left=(String)a.get("path"),right=(String)b.get("path");
        return parent(left).equals(parent(right))&&childIndex(right)==childIndex(left)+1
                &&edge(a,2)<=edge(b,0)&&(long)edge(b,0)-edge(a,2)<=Math.max((long)edge(a,3)-edge(a,1),(long)edge(b,3)-edge(b,1))
                &&Math.min(edge(a,3),edge(b,3))>Math.max(edge(a,1),edge(b,1));
    }

    static boolean sealedPassive(Map<?,?> row,String type,boolean clickable,boolean scrollable){
        return row!=null&&type.equals(row.get("class"))&&Boolean.TRUE.equals(row.get("visible"))
                &&Boolean.TRUE.equals(row.get("enabled"))&&Boolean.FALSE.equals(row.get("password"))
                &&Boolean.FALSE.equals(row.get("editable"))&&Boolean.FALSE.equals(row.get("focused"))
                &&Boolean.FALSE.equals(row.get("selected"))&&Boolean.FALSE.equals(row.get("checkable"))
                &&Boolean.FALSE.equals(row.get("checked"))&&Boolean.valueOf(clickable).equals(row.get("clickable"))
                &&Boolean.valueOf(clickable).equals(row.get("action_click"))&&Boolean.valueOf(scrollable).equals(row.get("scrollable"))
                &&(scrollable||ObservedScrollActions.observed(Collections.<String>emptySet()).fingerprintInput().equals(row.get("scroll_actions")));
    }
    static boolean sealedInteger(Map<?,?> row,String key,long value){
        if(row==null)return false;Object actual=row.get(key);
        return (actual instanceof Integer||actual instanceof Long)&&((Number)actual).longValue()==value;
    }
    static boolean sealedIntegerAtLeast(Map<?,?> row,String key,long value){
        Object actual=row.get(key);return (actual instanceof Integer||actual instanceof Long)&&((Number)actual).longValue()>=value;
    }
    static List<?> sealedBounds(Map<?,?> row){
        if(row==null||!(row.get("bounds") instanceof List))return null;List<?> b=(List<?>)row.get("bounds");
        if(b.size()!=4)return null;
        for(Object value:b)if(!(value instanceof Integer||value instanceof Long)
                ||((Number)value).longValue()<Integer.MIN_VALUE||((Number)value).longValue()>Integer.MAX_VALUE)return null;
        return b;
    }
    static int sealedCoordinate(List<?> b,int i){return ((Number)b.get(i)).intValue();}
    static boolean sealedBox(Map<?,?> row,int l,int t,int r,int b){
        List<?> actual=sealedBounds(row);return actual!=null&&sealedCoordinate(actual,0)==l&&sealedCoordinate(actual,1)==t
                &&sealedCoordinate(actual,2)==r&&sealedCoordinate(actual,3)==b;
    }
    static boolean sealedInside(Map<?,?> row,Map<?,?> parent){
        List<?> a=sealedBounds(row),b=sealedBounds(parent);
        return a!=null&&b!=null&&sealedCoordinate(a,2)>sealedCoordinate(a,0)&&sealedCoordinate(a,3)>sealedCoordinate(a,1)
                &&sealedCoordinate(a,0)>=sealedCoordinate(b,0)&&sealedCoordinate(a,1)>=sealedCoordinate(b,1)
                &&sealedCoordinate(a,2)<=sealedCoordinate(b,2)&&sealedCoordinate(a,3)<=sealedCoordinate(b,3);
    }
}
