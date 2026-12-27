package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Read-only Xiaomi search parameters from the complete original instruction.
 * Data only: this is not NativeAppGoal and cannot authorize an Android input. */
final class ProductRequest {
    static final String SCHEMA="hepta.product-search-request.v1";
    static final String RECOGNITION="complete_literal_xiaomi_read_only_query.v1";
    static final int MAX_QUERY_UTF16=32;
    static final String DETAIL_SCHEMA="hepta.product-readonly-detail-request.v1";
    static final String DETAIL_RECOGNITION="complete_literal_xiaomi_search_current_detail.v1";
    static final String DETAIL_SCOPE="read_only_search_select_one_current_card_and_product_detail";
    static final String SPECIFICATION_SCHEMA="hepta.product-readonly-specification-request.v1";
    static final String SPECIFICATION_RECOGNITION="complete_literal_xiaomi_search_current_specifications.v1";
    static final String SPECIFICATION_SCOPE="read_only_search_select_one_current_card_and_visible_specification_fields";
    static final String DETAIL_OWNER="在小米商城搜索小米手环，查看真实商品名称、价格和商品详情。不加入购物车，不提交订单，不支付。";
    private static final String PREFIX="(?:请)?(?:帮我)?(?:(?:在|用)小米商城(?:APP|App|app|应用)?(?:里|中|上)?|打开小米商城(?:APP|App|app|应用)?[，,]?[ ]*)(?:搜索|查询|查找)(?:一下)?[ ]*";
    private static final String RESTRICTIONS="只查询[，,]不购买[、，,]不提交订单[、，,]不支付[。.]?";
    private static final String SUFFIX="(?:[。.]|[，,][ ]*"+RESTRICTIONS
            +"|，查看搜索结果和商品信息。只做搜索与预览，不加购物车、不下单、不支付。"
            +"|[，,][ ]*查看当前搜索结果[。.][ ]*"+RESTRICTIONS
            +"|[，,][ ]*读取实际商品页面显示的当前(?:售价|价格)并说明商品名称[。.][ ]*"+RESTRICTIONS
            +"|[，,][ ]*列出(?:当前)?搜索结果中的商品名称和(?:显示)?价格(?:[。.]|[。.][ ]*"+RESTRICTIONS+")?)?";
    private static final String DETAIL_SUFFIX="[，,][ ]*查看真实商品名称[、，,]价格和商品详情[。.]不加入购物车[，,]不提交订单[，,]不支付[。.]";
    private static final Pattern DETAIL_OWNER_PATTERN=Pattern.compile(PREFIX+"(?:“([^”\\r\\n]+)”|\"([^\"\\r\\n]+)\"|([^“”\"，,。；;\\r\\n]+?))"+DETAIL_SUFFIX);
    private static final Pattern OWNER=Pattern.compile(PREFIX+"(?:“([^”\\r\\n]+)”|\"([^\"\\r\\n]+)\"|([^“”\"，,。；;\\r\\n]+?))"+SUFFIX);
    private static final Pattern BROWSE_OWNER=Pattern.compile(PREFIX+"(?:“([^”\\r\\n]+)”|\"([^\"\\r\\n]+)\"|([^“”\"，,。；;\\r\\n]+?))[，,][ ]*([^\\r\\n]+)");
    final String owner,ownerSha256,packageName,query,recognition,contractSha256;
    final int queryStartUtf16,queryEndUtf16;
    final boolean legacy,readOnlyToolsEligible,detailRequired,specificationsRequired;
    private ProductRequest(String owner,String pkg,String query,int start,int end,NativeAppGoal prior){
        this(owner,pkg,query,start,end,prior,false);
    }
    private ProductRequest(String owner,String pkg,String query,int start,int end,NativeAppGoal prior,boolean detail){
        this(owner,pkg,query,start,end,prior,detail,false);
    }
    private ProductRequest(String owner,String pkg,String query,int start,int end,NativeAppGoal prior,boolean detail,boolean specifications){
        this.owner=owner;ownerSha256=sha(owner);packageName=pkg;this.query=query;
        queryStartUtf16=start;queryEndUtf16=end;legacy=prior!=null;
        detailRequired=!legacy&&detail&&NativeAppGoal.XIAOMI_PACKAGE.equals(pkg);
        specificationsRequired=detailRequired&&specifications;
        recognition=legacy?prior.recognition:specificationsRequired?SPECIFICATION_RECOGNITION:detailRequired?DETAIL_RECOGNITION:RECOGNITION;
        readOnlyToolsEligible=!legacy||GeneralAppProductResult.READ_ONLY_RECOGNITION.equals(prior.recognition);
        contractSha256=legacy?prior.contractSha256:sha((specificationsRequired?SPECIFICATION_SCHEMA:detailRequired?DETAIL_SCHEMA:SCHEMA)+"\n"+ownerSha256+"\n"+pkg+"\n"+start+"\n"+end+"\n"+sha(query));
    }
    static ProductRequest parse(String owner,String pkg){
        if(owner==null||!NativeAppGoal.XIAOMI_PACKAGE.equals(pkg))return null;
        NativeAppGoal prior=GeneralAppProductResult.recognize(owner,pkg);
        if(prior!=null)return new ProductRequest(owner,pkg,owner.substring(prior.modelStartUtf16,prior.modelEndUtf16),
                prior.modelStartUtf16,prior.modelEndUtf16,prior);
        if(owner.getBytes(StandardCharsets.UTF_8).length>1600)return null;
        Matcher detail=DETAIL_OWNER_PATTERN.matcher(owner);
        if(detail.matches()){
            int g=detail.group(1)!=null?1:detail.group(2)!=null?2:3;String query=detail.group(g);
            if(!literal(query)||g==3&&query.matches("(?s).*(?:然后|并且|接着|再帮|并帮|提交订单|下单|付款|支付|购买|登录|发送|删除|加入购物车).*"))return null;
            return new ProductRequest(owner,pkg,query,detail.start(g),detail.end(g),null,true);
        }
        Matcher browse=BROWSE_OWNER.matcher(owner);
        if(browse.matches()){
            int requirements=browseRequirements(browse.group(4));
            if(requirements!=0){
                int g=browse.group(1)!=null?1:browse.group(2)!=null?2:3;String query=browse.group(g);
                if(!literal(query)||g==3&&query.matches("(?s).*(?:然后|并且|接着|再帮|并帮|提交订单|下单|付款|支付|购买|登录|发送|删除|加入购物车).*"))return null;
                return new ProductRequest(owner,pkg,query,browse.start(g),browse.end(g),null,true,requirements==2);
            }
        }
        Matcher m=OWNER.matcher(owner);if(!m.matches())return null;
        int group=m.group(1)!=null?1:m.group(2)!=null?2:3;
        String query=m.group(group);
        if(!literal(query))return null;
        // Quoted payload is data. An unquoted compound instruction must not be
        // silently swallowed as a search-only task.
        if(group==3&&(query.matches("(?s).*(?:然后|并且|接着|再帮|并帮|提交订单|下单|付款|支付|购买|登录|发送|删除|加入购物车).*")
                ||query.indexOf('；')>=0||query.indexOf(';')>=0))return null;
        return new ProductRequest(owner,pkg,query,m.start(group),m.end(group),null);
    }
    /** Complete bounded requirement/restriction clauses, in any listed order.
     * Unknown clauses are never dropped. Query text remains the original span. */
    static int browseRequirements(String tail){
        if(tail==null||tail.isEmpty()||tail.length()>800)return 0;
        for(int i=0;i<tail.length();i++)if(Character.isISOControl(tail.charAt(i))
                ||Character.getType(tail.charAt(i))==Character.FORMAT)return 0;
        String[] chunks=tail.split("[、，,。.;；]",-1);if(chunks.length>18)return 0;
        java.util.Set<String> fields=new java.util.HashSet<>(),restrictions=new java.util.HashSet<>();
        boolean reading=false,openDetail=false;
        for(int i=0;i<chunks.length;i++){
            String part=chunks[i].trim();
            if(part.isEmpty()){if(i==chunks.length-1)continue;return 0;}
            // These are complete clauses, never prefix stripping or action authority.
            if(part.equals("打开一个商品详情")){
                if(openDetail)return 0;openDetail=true;continue;
            }
            if(part.equals("不下单或付款")){
                if(!restrictions.add("order")||!restrictions.add("payment"))return 0;
                continue;
            }
            String restriction=null;
            if(part.matches("只浏览|仅浏览|只做浏览|仅做浏览|只查看|仅查看|只做搜索与预览|只做搜索和预览|只搜索与浏览|只搜索和浏览"))restriction="browse";
            else if(part.matches("不加入购物车|不加购物车|不要加入购物车|不要加购物车"))restriction="cart";
            else if(part.matches("不提交订单|不下单|不要提交订单|不要下单"))restriction="order";
            else if(part.matches("不支付|不付款|不要支付|不要付款"))restriction="payment";
            else if(part.matches("不购买|不要购买"))restriction="purchase";
            if(restriction!=null){if(!restrictions.add(restriction))return 0;continue;}
            if(part.startsWith("查看")||part.startsWith("读取")||part.startsWith("核对")){
                if(reading)return 0;reading=true;part=part.substring(2).trim();
            }
            if(!reading||part.isEmpty())return 0;
            for(String item:part.split("[和及与]",-1)){
                String field=null,value=item.trim();
                if(value.matches("真实商品名称|实际商品名称|商品名称|商品名|名称"))field="name";
                else if(value.matches("真实价格|当前价格|页面价格|展示价格|价格|售价"))field="price";
                else if(value.matches("商品规格|产品规格|规格参数|产品参数|规格|参数"))field="specifications";
                else if(value.matches("商品详情|产品详情|详情|商品说明"))field="detail";
                if(field==null||!fields.add(field))return 0;
            }
        }
        if(!reading||!fields.contains("name")||!fields.contains("price")
                ||openDetail&&!fields.contains("specifications")
                ||!restrictions.contains("cart")||!restrictions.contains("order")||!restrictions.contains("payment"))return 0;
        return fields.contains("specifications")?2:fields.contains("detail")?1:0;
    }
    static boolean literal(String query){
        if(query==null||query.isEmpty()||query.length()>MAX_QUERY_UTF16||!query.equals(query.trim())
                ||!GeneralAppTextContract.permitsTypeText(query))return false;
        for(int i=0;i<query.length();){int cp=query.codePointAt(i);i+=Character.charCount(cp);
            if(Character.isISOControl(cp)||Character.getType(cp)==Character.FORMAT
                    ||Character.isWhitespace(cp)&&cp!=' ')return false;
        }
        return true;
    }
    Map<String,Object> evidence(){
        Map<String,Object> v=new LinkedHashMap<>();
        v.put("schema",specificationsRequired?SPECIFICATION_SCHEMA:detailRequired?DETAIL_SCHEMA:SCHEMA);v.put("recognition",recognition);v.put("package",packageName);
        v.put("owner_sha256",ownerSha256);v.put("query_start_utf16",queryStartUtf16);v.put("query_end_utf16",queryEndUtf16);
        v.put("query_literal",query);v.put("query_sha256",sha(query));v.put("query_utf8_bytes",query.getBytes(StandardCharsets.UTF_8).length);
        v.put("query_limit_utf16",MAX_QUERY_UTF16);v.put("permission_scope",specificationsRequired?SPECIFICATION_SCOPE:detailRequired?DETAIL_SCOPE:"read_only_search_and_current_results");
        if(detailRequired)v.put("detail_required",true);
        if(specificationsRequired){v.put("specifications_required",true);v.put("specifications_scope","current_visible_labeled_fields_only");}
        v.put("source","complete_original_owner_literal_span");v.put("contract_sha256",contractSha256);
        v.put("grants_action_authority",false);return Collections.unmodifiableMap(v);
    }
    JSONObject json(){return new JSONObject(evidence());}
    private static String sha(String x){return GeneralAppContract.sha(x.getBytes(StandardCharsets.UTF_8));}
}
