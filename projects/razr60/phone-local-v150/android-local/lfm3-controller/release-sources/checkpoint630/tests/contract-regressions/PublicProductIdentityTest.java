package org.trillionnium.hepta.local;
import java.nio.file.*;import java.util.*;import org.json.*;
/** Synthetic object identities. This test grants no live Graph, input, or retry authority. */
public final class PublicProductIdentityTest {
 interface Work{void run()throws Exception;}static int cases,checks;
 static final String T="0/0/3",H=T+"/0",L=H+"/0";
 static void need(boolean x,String why){checks++;if(!x)throw new AssertionError(why);}
 static void pass(Work w)throws Exception{w.run();cases++;}
 static void no(Work w)throws Exception{boolean refused=false;try{w.run();}catch(Exception e){refused=true;}need(refused,"refusal required");cases++;}
 static Map<String,Object> old(){Map<String,Object> m=new LinkedHashMap<>();for(String p:new String[]{"0","0/0",T,H,L,"0/1","0/2",T+"/1"})m.put(p,new Object());return m;}
 static Map<String,Object> hint(Map<String,Object> a){Map<String,Object>b=new LinkedHashMap<>(a);b.put(H,new Object());b.put(L,new Object());return b;}
 static void check(Map<String,Object>a,Map<String,Object>b){GeneralAppProductSearchTool.requireHomeHintRebuildIdentities(a,b,T);}
 public static void main(String[] args)throws Exception{
  need(Paths.get(GeneralAppProductSearchTool.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(Paths.get(args[0]).toRealPath()),"complete JAR origin");
  Map<String,Object>a=old(),b=hint(a);pass(()->check(a,b));
  Map<String,Object>outside=new LinkedHashMap<>(b);outside.put("0/1",new Object());pass(()->check(a,outside));
  no(()->check(a,a));
  for(String p:new String[]{"0","0/0",T,T+"/1"}){Map<String,Object>x=new LinkedHashMap<>(b);x.put(p,new Object());no(()->check(a,x));}
  Map<String,Object>alone=new LinkedHashMap<>(a);alone.put("0/1",new Object());no(()->check(a,alone));
  Map<String,Object>moved=new LinkedHashMap<>(b);moved.put("0/1",a.get(H));no(()->check(a,moved));
  Map<String,Object>swap=new LinkedHashMap<>(b);swap.put("0/1",a.get("0/2"));swap.put("0/2",a.get("0/1"));no(()->check(a,swap));
  Map<String,Object>duplicate=new LinkedHashMap<>(b);duplicate.put("0/1",b.get("0/2"));no(()->check(a,duplicate));
  Map<String,Object>missing=new LinkedHashMap<>(b);missing.remove("0/1");no(()->check(a,missing));
  Map<String,Object>extra=new LinkedHashMap<>(b);extra.put("0/9",new Object());no(()->check(a,extra));
  Map<String,Object>nil=new LinkedHashMap<>(b);nil.put("0/1",null);no(()->check(a,nil));
  System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("checks",checks).put("identity_objects","synthetic").put("full_HOME_or_live_guard_executed",false).put("phone_operations",0));
 }
}
