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
    final String owner,ownerSha256,packageName,query,recognition,contractSha256;
    final int queryStartUtf16,queryEndUtf16;
    final boolean legacy,readOnlyToolsEligible,detailRequired;
    private ProductRequest(String owner,String pkg,String query,int start,int end,NativeAppGoal prior){
        this(owner,pkg,query,start,end,prior,false);
    }
    private ProductRequest(String owner,String pkg,String query,int start,int end,NativeAppGoal prior,boolean detail){
        this.owner=owner;ownerSha256=sha(owner);packageName=pkg;this.query=query;
        queryStartUtf16=start;queryEndUtf16=end;legacy=prior!=null;
        detailRequired=!legacy&&detail&&NativeAppGoal.XIAOMI_PACKAGE.equals(pkg);
        recognition=legacy?prior.recognition:detailRequired?DETAIL_RECOGNITION:RECOGNITION;
        readOnlyToolsEligible=!legacy||GeneralAppProductResult.READ_ONLY_RECOGNITION.equals(prior.recognition);
        contractSha256=legacy?prior.contractSha256:sha((detailRequired?DETAIL_SCHEMA:SCHEMA)+"\n"+ownerSha256+"\n"+pkg+"\n"+start+"\n"+end+"\n"+sha(query));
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
        v.put("schema",detailRequired?DETAIL_SCHEMA:SCHEMA);v.put("recognition",recognition);v.put("package",packageName);
        v.put("owner_sha256",ownerSha256);v.put("query_start_utf16",queryStartUtf16);v.put("query_end_utf16",queryEndUtf16);
        v.put("query_literal",query);v.put("query_sha256",sha(query));v.put("query_utf8_bytes",query.getBytes(StandardCharsets.UTF_8).length);
        v.put("query_limit_utf16",MAX_QUERY_UTF16);v.put("permission_scope",detailRequired?DETAIL_SCOPE:"read_only_search_and_current_results");
        if(detailRequired)v.put("detail_required",true);
        v.put("source","complete_original_owner_literal_span");v.put("contract_sha256",contractSha256);
        v.put("grants_action_authority",false);return Collections.unmodifiableMap(v);
    }
    JSONObject json(){return new JSONObject(evidence());}
    private static String sha(String x){return GeneralAppContract.sha(x.getBytes(StandardCharsets.UTF_8));}
}
