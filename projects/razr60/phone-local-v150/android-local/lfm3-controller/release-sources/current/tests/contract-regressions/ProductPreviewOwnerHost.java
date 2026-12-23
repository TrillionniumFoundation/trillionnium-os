package org.trillionnium.hepta.local;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;import org.json.*;
/** HOST-only original production parsers; no live Run, resources, model or input. */
public final class ProductPreviewOwnerHost {
 static final String PKG="com.xiaomi.shop";
 static final String END="，查看搜索结果和商品信息。只做搜索与预览，不加购物车、不下单、不支付。";
 static int cases,checks;static boolean patched;static JSONArray rows=new JSONArray();
 static void need(boolean v,String s){checks++;if(!v)throw new AssertionError(s);}
 static String sha(String s)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}
 static Object nullable(Object v){return v==null?JSONObject.NULL:v;}
 static String quoted(String q){return "在小米商城搜索“"+q+"”";}
 static void owner(String name,String o,String pkg,String query,boolean oldOK,boolean newOK,boolean legacy)throws Exception{
  boolean expected=patched?newOK:oldOK;ProductRequest r=ProductRequest.parse(o,pkg);
  ProductRequest delegated=GeneralAppProductResult.request(o,pkg);GeneralAppSearchProposal.Spec spec=GeneralAppSearchProposal.Spec.parse(o,pkg);
  need((r!=null)==expected,name+" product request");need((delegated!=null)==expected,name+" result request");need((spec!=null)==expected,name+" proposal Spec");
  JSONObject row=new JSONObject().put("name",name).put("owner",nullable(o)).put("package",pkg).put("query",query)
   .put("expected",expected).put("baseline_expected",oldOK).put("candidate_expected",newOK).put("legacy_expected",legacy)
   .put("request",r==null?JSONObject.NULL:r.json());
  if(o!=null)row.put("owner_sha256",sha(o)).put("owner_utf8_bytes",o.getBytes(StandardCharsets.UTF_8).length);
  if(expected){
   need(r.owner.equals(o)&&r.ownerSha256.equals(sha(o)),name+" unchanged owner");
   need(r.query.equals(query)&&o.substring(r.queryStartUtf16,r.queryEndUtf16).equals(query),name+" original literal span");
   need(r.packageName.equals(pkg)&&r.legacy==legacy&&r.readOnlyToolsEligible,name+" exact read-only request");
   need(Boolean.FALSE.equals(r.evidence().get("grants_action_authority")),name+" no action authority");
   need(spec.owner.equals(o)&&spec.ownerSha.equals(sha(o))&&spec.packageName.equals(pkg)&&spec.tool.equals("search_products")&&spec.query.equals(query),name+" proposal owner");
   need(spec.genericProduct()==!legacy,name+" branch identity");
   JSONObject schema=spec.schema(),props=schema.getJSONObject("properties");
   need(schema.getString("type").equals("object")&&!schema.getBoolean("additionalProperties")&&props.length()==2,name+" closed schema");
   need(props.getJSONObject("tool").getString("const").equals("search_products")&&props.getJSONObject("query").getString("const").equals(query),name+" exact tool and query");
   need(props.getJSONObject("query").getInt("maxLength")==32&&schema.getJSONArray("required").length()==2,name+" original limits");
   JSONObject sources=spec.queryParameterSources();
   need(legacy?sources==null:sources!=null&&sources.similar(r.json()),name+" exact sources");
   JSONObject accepted=spec.parseProposal(new JSONObject().put("tool","search_products").put("query",query).toString());
   need(accepted.length()==2&&accepted.getString("query").equals(query),name+" original strict proposal parser");
   if(!legacy){String expectedContract=sha(ProductRequest.SCHEMA+"\n"+sha(o)+"\n"+pkg+"\n"+r.queryStartUtf16+"\n"+r.queryEndUtf16+"\n"+sha(query));
    need(expectedContract.equals(r.contractSha256),name+" exact original contract SHA");}
   row.put("schema",schema).put("query_parameter_sources",sources==null?JSONObject.NULL:sources);
  }
  rows.put(row);cases++;
 }
 static void invalidProposal(GeneralAppSearchProposal.Spec spec,String label,String raw)throws Exception{
  boolean refused=false;try{spec.parseProposal(raw);}catch(IllegalArgumentException e){refused=true;}catch(JSONException e){refused=true;}
  need(refused,"strict proposal "+label);cases++;
 }
 public static void main(String[] args)throws Exception{
  patched=Boolean.parseBoolean(args[1]);JSONObject plan=new JSONObject(Files.readString(Path.of(args[0]),StandardCharsets.UTF_8));String original=null;
  for(Object item:plan.getJSONArray("cases")){JSONObject c=(JSONObject)item;if(c.getString("id").equals("qwen_xiaomi_search_preview")){
   original=c.getString("owner");need(sha(original).equals(c.getString("owner_sha256"))&&original.getBytes(StandardCharsets.UTF_8).length==c.getInt("owner_utf8_bytes"),"original PLAN bytes");}}
  need(original!=null&&original.equals(quoted("小米手环")+END),"unchanged original PLAN request");
  owner("original_PLAN",original,PKG,"小米手环",false,true,false);
  owner("new_ascii_quotes","在小米商城搜索\"小米手环\""+END,PKG,"小米手环",false,true,false);
  owner("new_unquoted","在小米商城搜索小米手环"+END,PKG,"小米手环",false,true,false);
  owner("new_existing_prefix","请帮我打开小米商城APP，搜索一下“小米手环”"+END,PKG,"小米手环",false,true,false);
  owner("quoted_control_words_are_query",quoted("加入购物车")+END,PKG,"加入购物车",false,true,false);
  owner("quoted_multiapp_words_are_query",quoted("小米手环；然后打开京东支付")+END,PKG,"小米手环；然后打开京东支付",false,true,false);
  owner("quoted_payload_suffix_is_query",quoted("不下单，不支付")+END,PKG,"不下单，不支付",false,true,false);
  owner("unicode_literal",quoted("手环🙂 Pro")+END,PKG,"手环🙂 Pro",false,true,false);
  owner("limit32",quoted("x".repeat(32))+END,PKG,"x".repeat(32),false,true,false);
  owner("supplementary_limit32",quoted("🙂".repeat(16))+END,PKG,"🙂".repeat(16),false,true,false);
  String[] oldEnds={"","。",",只查询,不购买,不提交订单,不支付.","，只查询，不购买、不提交订单、不支付。",
   "，查看当前搜索结果。只查询，不购买、不提交订单、不支付。",
   "，读取实际商品页面显示的当前售价并说明商品名称。只查询，不购买、不提交订单、不支付。",
   "，列出当前搜索结果中的商品名称和显示价格。","，列出搜索结果中的商品名称和价格。只查询，不购买、不提交订单、不支付。"};
  for(int i=0;i<oldEnds.length;i++)owner("old_suffix_"+i,quoted("小米手环")+oldEnds[i],PKG,"小米手环",true,true,false);
  owner("old_ascii_quotes","在小米商城搜索\"小米手环\"。",PKG,"小米手环",true,true,false);
  owner("old_unquoted","在小米商城搜索小米手环。",PKG,"小米手环",true,true,false);
  owner("legacy_AX3000T","在小米商城搜索小米路由器AX3000T，读取实际商品页面显示的当前售价并说明商品型号。只查询，不购买、不提交订单、不支付。",PKG,"AX3000T",true,true,true);
  String[] extras={"然后加入购物车。","再支付。","打开京东。","删除笔记。","分享商品给朋友。","；发送消息","。"," 保存商品","\n"};
  for(int i=0;i<extras.length;i++)owner("extra_tail_"+i,original+extras[i],PKG,"小米手环",false,false,false);
  String[] altered={END.replace("不加购物车","加入购物车"),END.replace("不下单","下单"),END.replace("不支付","支付"),
   END.replace("不加购物车、",""),END.replace("不下单、",""),END.replace("、不支付",""),
   END.replace("只做搜索与预览","搜索后购买"),END.replace("商品信息","商品信息并收藏"),END.replace("只做搜索与预览，",""),
   END.substring(0,END.length()-1),END+"只查询，不购买、不提交订单、不支付。",END.replace("不支付。","不支付除非便宜。")};
  for(int i=0;i<altered.length;i++)owner("changed_complete_suffix_"+i,quoted("小米手环")+altered[i],PKG,"小米手环",false,false,false);
  owner("extra_before","先打开京东，然后"+original,PKG,"小米手环",false,false,false);
  owner("extra_between",quoted("小米手环")+"，加入购物车"+END,PKG,"小米手环",false,false,false);
  owner("unquoted_compound","在小米商城搜索小米手环然后支付"+END,PKG,"小米手环然后支付",false,false,false);
  owner("unquoted_multiapp","在小米商城搜索小米手环；再打开京东"+END,PKG,"小米手环；再打开京东",false,false,false);
  owner("long33",quoted("x".repeat(33))+END,PKG,"x".repeat(33),false,false,false);
  owner("supplementary34",quoted("🙂".repeat(17))+END,PKG,"🙂".repeat(17),false,false,false);
  owner("leading_space_literal",quoted(" 小米手环")+END,PKG," 小米手环",false,false,false);
  owner("trailing_space_literal",quoted("小米手环 ")+END,PKG,"小米手环 ",false,false,false);
  owner("newline_literal",quoted("小米\n手环")+END,PKG,"小米\n手环",false,false,false);
  owner("control_literal",quoted("小米\u0000手环")+END,PKG,"小米\u0000手环",false,false,false);
  owner("format_literal",quoted("小米\u200b手环")+END,PKG,"小米\u200b手环",false,false,false);
  owner("wrong_package",original,"com.example.shop","小米手环",false,false,false);
  owner("empty_owner","",PKG,"小米手环",false,false,false);
  owner("null_owner",null,PKG,"小米手环",false,false,false);
  GeneralAppSearchProposal.Spec s=GeneralAppSearchProposal.Spec.parse(patched?original:quoted("小米手环")+"。",PKG);need(s!=null,"strict proposal fixture");
  String fence=String.valueOf((char)96).repeat(3);
  String[] bad={"{\"tool\":\"search_products\",\"query\":\"小米手环2\"}","{\"tool\":\"buy\",\"query\":\"小米手环\"}",
   "{\"tool\":\"search_products\",\"query\":\"小米手环\",\"action\":\"pay\"}","{\"tool\":\"search_products\",\"query\":7}",
   "{\"tool\":\"search_products\",\"query\":null}","{\"tool\":\"search_products\",\"query\":\"小米手环\"}{}",
   fence+"json\n{\"tool\":\"search_products\",\"query\":\"小米手环\"}\n"+fence,"[]","{\"tool\":\"search_products\"}",
   "{\"tool\":\"search_products\",\"query\":\"小米手环\",\"query\":\"另一商品\"}"};
  for(int i=0;i<bad.length;i++)invalidProposal(s,"negative_"+i,bad[i]);
  need(!GeneralAppProductSearchTool.supports(null),"null live Run remains unsupported");
  need(!GeneralAppNativeSearchProposal.supports(null),"no native proposal from owner-only data");
  JSONObject origins=new JSONObject();for(Class<?> k:new Class<?>[]{ProductRequest.class,GeneralAppProductResult.class,GeneralAppSearchProposal.class,GeneralAppProductSearchTool.class,GeneralAppNativeSearchProposal.class})
   origins.put(k.getName(),k.getProtectionDomain().getCodeSource().getLocation().toString());
  System.out.println(new JSONObject().put("schema","hepta.host.product-complete-preview-owner.v1").put("passed",true).put("cases",cases).put("checks",checks)
   .put("new_complete_suffix_supported",patched).put("rows",rows).put("production_class_origins",origins).put("phone_operations",0).put("model_calls",0)
   .put("scope","pure production parser and closed proposal contracts; no live Run/resources, model, dispatch or completion proof").toString(2));
 }
}
