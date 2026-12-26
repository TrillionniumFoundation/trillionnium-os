package org.trillionnium.hepta.local;
import java.nio.file.Paths;
import org.json.*;
public final class NativeSearchHostQualification {
 static int checks;
 static void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 interface Op{void run()throws Exception;}
 static void reject(Op op,String m)throws Exception{boolean rejected=false;try{op.run();}catch(IllegalArgumentException|IllegalStateException ex){rejected=true;}ok(rejected,m);}
 static String source(Class<?> c)throws Exception{return Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();}
 public static void main(String[] args)throws Exception{
  String expected=Paths.get(args[0]).toRealPath().toString();
  for(Class<?> c:new Class<?>[]{GeneralAppNativeSearchProposal.class,GeneralAppSearchProposal.class,LocalRuntimeConfig.class,ModelProfile.class,ProductRequest.class})
   ok(source(c).equals(expected),"complete production JAR "+c.getName());
  ok(!GeneralAppNativeSearchProposal.configured(null),"null configuration rejected");
  for(ModelProfile p:new ModelProfile[]{ModelProfile.QWEN35_4B,ModelProfile.LFM3}){
   LocalRuntimeConfig good=new LocalRuntimeConfig(p,"npu",8192,4);
   ok(GeneralAppNativeSearchProposal.configured(good),p.id+" admitted");
   String tag=p==ModelProfile.LFM3?"lfm3":"qwen";
   ok(GeneralAppNativeSearchProposal.provider(good).equals("original_"+tag+"_npu_warm_task"),"profile exact provider");
   ok(GeneralAppNativeSearchProposal.callbackProvider(good).equals("original_"+tag+"_npu_search_callback"),"profile exact callback");
   for(LocalRuntimeConfig bad:new LocalRuntimeConfig[]{new LocalRuntimeConfig(p,"gpu",8192,4),new LocalRuntimeConfig(p,"npu",4096,4),new LocalRuntimeConfig(p,"npu",8192,3)}){
    ok(!GeneralAppNativeSearchProposal.configured(bad),"wrong hardware or context rejected");
    reject(()->GeneralAppNativeSearchProposal.provider(bad),"provider requires admitted configuration");
   }
  }
  LocalRuntimeConfig moe=new LocalRuntimeConfig(ModelProfile.LFM25_8B_A1B,"npu",8192,4);
  ok(!GeneralAppNativeSearchProposal.configured(moe),"unqualified MoE does not inherit search");
  reject(()->GeneralAppNativeSearchProposal.callbackProvider(moe),"unsupported callback rejected");
  String owner="在携程查询2027-01-20北京到上海的单程机票，1名成人，经济舱。查看真实航班和票价。只查询，不预订，不提交订单，不付款。";
  GeneralAppSearchProposal.Spec flight=GeneralAppSearchProposal.Spec.parse(owner,"ctrip.android.view");
  ok(flight!=null&&flight.tool.equals("search_flights"),"complete flight instruction recognized");
  JSONObject f=new JSONObject().put("tool","search_flights").put("from","北京").put("to","上海").put("departure_date","2027-01-20").put("adults",1).put("trip","one_way").put("cabin","economy");
  ok(flight.parseProposal(f.toString()).getString("departure_date").equals("2027-01-20"),"exact seven original fields");
  for(String k:new String[]{"from","to","departure_date","adults","trip","cabin","tool"}){
   JSONObject bad=new JSONObject(f.toString());bad.put(k,k.equals("adults")?2:"changed");
   reject(()->flight.parseProposal(bad.toString()),"changed flight field "+k);
  }
  reject(()->flight.parseProposal(new JSONObject(f.toString()).put("completed",true).toString()),"extra execution claim rejected");
  reject(()->flight.parseProposal(f.toString()+"{}"),"second object rejected");
  String queryOwner="在小米商城搜索“Redmi Note 15”，查看当前搜索结果。只查询，不购买、不提交订单、不支付。";
  GeneralAppSearchProposal.Spec product=GeneralAppSearchProposal.Spec.parse(queryOwner,"com.xiaomi.shop");
  ok(product!=null&&product.query.equals("Redmi Note 15"),"full product literal preserved");
  JSONObject p=new JSONObject().put("tool","search_products").put("query","Redmi Note 15");
  ok(product.parseProposal(p.toString()).length()==2,"exact product proposal");
  reject(()->product.parseProposal("{\"tool\":\"search_products\",\"query\":\"redmi note 15\"}"),"case change rejected");
  reject(()->product.parseProposal("{\"tool\":\"search_products\",\"query\":\"Redmi Note 15\",\"buy\":true}"),"purchase extension rejected");
  ok(GeneralAppSearchProposal.Spec.parse(queryOwner,"ctrip.android.view")==null,"product cannot change application");
  ok(GeneralAppSearchProposal.Spec.parse("在小米商城搜索小米手环，然后提交订单。","com.xiaomi.shop")==null,"compound purchase not swallowed as query");
  GeneralAppSearchProposal.Spec detail=GeneralAppSearchProposal.Spec.parse(ProductRequest.DETAIL_OWNER,"com.xiaomi.shop");
  ok(detail!=null&&detail.system().equals(GeneralAppSearchProposal.PRODUCT_DETAIL_QUERY_SYSTEM),"same existing detail contract");
  System.out.println(new JSONObject().put("passed",true).put("checks",checks).put("production_jar",expected).put("phone_operations",0).put("model_requests",0).put("scope","HOST production configuration and original-parameter semantics; no Android execution").toString());
 }
}
