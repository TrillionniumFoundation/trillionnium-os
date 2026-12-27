package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Complete JD request data only. No page mapper, input or runtime authority. */
final class GeneralAppJdReadOnlyRequest {
 static final String PACKAGE="com.jingdong.app.mall";
 static final String SCHEMA="hepta.jd-readonly-product-request.v1";
 static final String RECOGNITION="complete_literal_jd_search_detail_visible_specifications.v1";
 static final int MAX_OWNER_UTF8=1600,MAX_QUERY_UTF16=32;
 private static final int NAME=1,PRICE=2,SPECS=4,DETAIL=8,NO_CART=16,NO_ORDER=32,NO_PAYMENT=64;
 private static final int REQUIRED=NAME|PRICE|SPECS|DETAIL|NO_CART|NO_ORDER|NO_PAYMENT;
 private static final String PREFIX="(?:请)?(?:帮我)?(?:(?:在|用)京东(?:APP|App|app|应用)?(?:里|中|上)?|打开京东(?:APP|App|app|应用)?[，,]?[ ]*)(?:搜索|查询|查找)(?:一下)?[ ]*";
 private static final Pattern OWNER=Pattern.compile(PREFIX+"(?:“([^”\\r\\n]+)”|\"([^\"\\r\\n]+)\"|([^“”\"，,。；;\\r\\n]+?))[，,。；;][ ]*([^\\r\\n]+)");
 private static final Pattern FIELDS=Pattern.compile("(?:核对|查看|读取)(?:页面实际显示的|当前页面显示的|实际显示的|真实|实际|当前)?(.+)");
 private static final Pattern OPEN=Pattern.compile("(?:打开|查看)(?:一个|一件)?商品(?:的)?详情(?:页面|页)?");
 private static final Pattern CART=Pattern.compile("(?:不|不要)(?:加入|添加|加)(?:到)?购物车");
 private static final Pattern ORDER=Pattern.compile("(?:不|不要)(?:下单|提交订单)");
 private static final Pattern PAYMENT=Pattern.compile("(?:不|不要)(?:付款|支付)");
 private static final Pattern ORDER_PAYMENT=Pattern.compile("(?:不|不要)(?:下单|提交订单)(?:或|和)(?:付款|支付)");
 final String owner,ownerSha256,packageName,query,querySha256,contractSha256;
 final int queryStartUtf16,queryEndUtf16,queryUtf8Bytes;
 private GeneralAppJdReadOnlyRequest(String owner,String query,int start,int end){
  this.owner=owner;ownerSha256=sha(owner);packageName=PACKAGE;this.query=query;
  querySha256=sha(query);queryStartUtf16=start;queryEndUtf16=end;queryUtf8Bytes=query.getBytes(StandardCharsets.UTF_8).length;
  contractSha256=sha(SCHEMA+"\n"+ownerSha256+"\n"+PACKAGE+"\n"+start+"\n"+end+"\n"+querySha256+"\n"+REQUIRED);
 }
 /** Complete owner only: no dropped suffix, App substitution or reduced goal. */
 static GeneralAppJdReadOnlyRequest parse(String owner,String selectedPackage){
  if(owner==null||!PACKAGE.equals(selectedPackage)||owner.getBytes(StandardCharsets.UTF_8).length>MAX_OWNER_UTF8||hasControl(owner))return null;
  Matcher m=OWNER.matcher(owner);if(!m.matches())return null;
  int group=m.group(1)!=null?1:m.group(2)!=null?2:3;String query=m.group(group);
  if(!literal(query))return null;
  if(group==3&&query.matches("(?s).*(?:然后|并且|接着|再帮|并帮|提交订单|下单|付款|支付|购买|登录|发送|删除|加入购物车).*"))return null;
  if(requirements(m.group(4))!=REQUIRED)return null;
  return new GeneralAppJdReadOnlyRequest(owner,query,m.start(group),m.end(group));
 }

 /** Data-only short search recognition. The selected-target wrapper is not
  * available to this projection API, so require the entire JD sentence first,
  * then reuse the production literal parser for its exact action substring. */
 static final class Search {
  final String owner,ownerSha256,query,querySha256,contractSha256;
  final int queryStartUtf16,queryEndUtf16;
  private Search(String owner,String query,int start,int end){
   this.owner=owner;ownerSha256=sha(owner);this.query=query;querySha256=sha(query);
   queryStartUtf16=start;queryEndUtf16=end;
   contractSha256=sha("hepta.jd-readonly-search-request.v1\n"+ownerSha256+"\n"+PACKAGE+"\n"+start+"\n"+end+"\n"+querySha256);
  }
  Map<String,Object> evidence(){
   Map<String,Object> out=new LinkedHashMap<>();
   out.put("schema","hepta.jd-readonly-search-request.v1");out.put("owner",owner);out.put("owner_sha256",ownerSha256);
   out.put("package",PACKAGE);out.put("kind","search");out.put("query_literal",query);out.put("query_sha256",querySha256);
   out.put("query_start_utf16",queryStartUtf16);out.put("query_end_utf16",queryEndUtf16);out.put("contract_sha256",contractSha256);
   out.put("detail_required",false);out.put("query_executed",false);out.put("business_verified",false);
   out.put("grants_action_authority",false);out.put("grants_tool_authority",false);
   return Collections.unmodifiableMap(out);
  }
 }
 private static final Pattern SEARCH_OWNER=Pattern.compile("[ ]*(?:请)?(?:帮我)?(?:在|用|使用)京东(?:APP|App|app|应用)?(?:中|里|上)?[ ]*"
   +"((?:搜索|查找)[ ]*(?:“([^”\\r\\n]{1,80})”|\"([^\"\\r\\n]{1,80})\"|「([^」\\r\\n]{1,80})」|『([^』\\r\\n]{1,80})』))"
   +"[，,][ ]*(?:只|仅)(?:查看|浏览)(?:搜索)?结果[。.!]?[ ]*");
 static Search parseSearch(String owner,String selectedPackage){
  if(owner==null||!PACKAGE.equals(selectedPackage)||owner.getBytes(StandardCharsets.UTF_8).length>MAX_OWNER_UTF8||hasControl(owner))return null;
  Matcher m=SEARCH_OWNER.matcher(owner);if(!m.matches())return null;
  int group=2;while(group<=5&&m.group(group)==null)group++;
  if(group>5)return null;String query=m.group(group);if(!literal(query))return null;
  try{
   org.trillionnium.hepta.background.ExplicitReadTaskIntent parsed=
      org.trillionnium.hepta.background.ExplicitReadTaskIntent.parse(m.group(1));
   if(!"search".equals(parsed.kind)||!query.equals(parsed.literal))return null;
   return new Search(owner,query,m.start(group),m.end(group));
  }catch(IllegalArgumentException rejected){return null;}
 }

 private static int requirements(String tail){
  if(tail==null||tail.isEmpty()||tail.length()>800||hasControl(tail))return -1;
  String body=tail;
  if(body.endsWith("。")||body.endsWith("."))body=body.substring(0,body.length()-1);
  if(body.isEmpty())return -1;
  body=body.replaceAll("、(?=不)","，");int seen=0;boolean readOnlyClause=false;
  for(String raw:body.split("[，,。.;；]",-1)){
   String clause=raw.trim();if(clause.isEmpty())return -1;int bits;
   if(OPEN.matcher(clause).matches())bits=DETAIL;
   else if(CART.matcher(clause).matches())bits=NO_CART;
   else if(ORDER_PAYMENT.matcher(clause).matches())bits=NO_ORDER|NO_PAYMENT;
   else if(ORDER.matcher(clause).matches())bits=NO_ORDER;
   else if(PAYMENT.matcher(clause).matches())bits=NO_PAYMENT;
   else if(clause.matches("(?:只|仅)(?:浏览|查询|做搜索与预览)|只读")){
    if(readOnlyClause)return -1;readOnlyClause=true;continue;
   }else{
    Matcher f=FIELDS.matcher(clause);if(!f.matches())return -1;bits=0;
    String values=f.group(1).replace("以及","、").replace("和","、").replace("及","、");
    for(String value:values.split("、",-1)){
     String word=value.trim();int bit;
     if(word.matches("商品名称|商品标题|名称"))bit=NAME;
     else if(word.matches("商品价格|页面展示价格|显示价格|展示价|价格|售价"))bit=PRICE;
     else if(word.matches("商品规格|规格参数|规格|参数"))bit=SPECS;
     else return -1;
     if((bits&bit)!=0)return -1;bits|=bit;
    }
   }
   if((seen&bits)!=0)return -1;seen|=bits;
  }
  return seen;
 }
 private static boolean literal(String value){
  return value!=null&&!value.isEmpty()&&value.length()<=MAX_QUERY_UTF16&&value.equals(value.trim())
    &&!hasControl(value)&&GeneralAppTextContract.permitsTypeText(value);
 }
 private static boolean hasControl(String value){
  for(int i=0;i<value.length();){int cp=value.codePointAt(i);i+=Character.charCount(cp);
   if(Character.isISOControl(cp)||Character.getType(cp)==Character.FORMAT)return true;
  }return false;
 }
 Map<String,Object> evidence(){
  Map<String,Object> out=new LinkedHashMap<>();
  out.put("schema",SCHEMA);out.put("recognition",RECOGNITION);out.put("owner",owner);out.put("owner_sha256",ownerSha256);
  out.put("package",packageName);out.put("query_literal",query);out.put("query_sha256",querySha256);
  out.put("query_start_utf16",queryStartUtf16);out.put("query_end_utf16",queryEndUtf16);out.put("query_utf8_bytes",queryUtf8Bytes);
  out.put("query_limit_utf16",MAX_QUERY_UTF16);out.put("contract_sha256",contractSha256);
  out.put("detail_required",true);out.put("product_name_required",true);out.put("displayed_price_required",true);
  out.put("visible_labeled_specifications_required",true);out.put("cart_allowed",false);out.put("order_allowed",false);out.put("payment_allowed",false);
  out.put("selected_sku_claimed",false);out.put("complete_specification_catalog_claimed",false);
  out.put("live_mapper_integrated",false);out.put("grants_action_authority",false);out.put("grants_tool_authority",false);
  out.put("query_executed",false);out.put("business_verified",false);return Collections.unmodifiableMap(out);
 }
 private static String sha(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
}
