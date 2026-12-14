package org.trillionnium.hepta.local;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;
public final class ConfirmationBaselineActualReplay {
 public static void main(String[] a)throws Exception{
  Path root=Paths.get(a[0]);XiaomiScrolledSelectorActualReplay.Actual original=new XiaomiScrolledSelectorActualReplay.Actual(root,"de69513f7a404f0788b2de94343899a2",9,
   "62fd909cfada16572faead78be605d75f48cd8bfb74aacdd20e780e950131a93","eb218ea5e82c23bfafc656fac61389879d03684195d51ce507259d0f2bbc973d");
  NativeXiaomiProductPage.Page p=NativeXiaomiProductPage.inspect(original.goal,original.frame);
  if(p.quote!=null)throw new AssertionError("old product page cannot produce confirmation");
  JSONObject recorded=new JSONObject(new String(Files.readAllBytes(root.resolve("native-app-page-0009.json")),StandardCharsets.UTF_8)).getJSONObject("domain");
  if(recorded.getBoolean("result_ready")||!recorded.getString("phase").equals("product_preview_new_page_unverified"))throw new AssertionError("original old incomplete phase");
  boolean missing=false;try{Class.forName("org.trillionnium.hepta.local.NativeXiaomiConfirmationPage");}catch(ClassNotFoundException expected){missing=true;}
  if(!missing)throw new AssertionError("baseline must not contain new reader");
  JSONObject r=new JSONObject().put("passed",true).put("case_count",3).put("assertions",3).put("actual_confirmation_observations",1).put("fixture_kind","actual_archived_page_baseline")
    .put("phone_operations",0).put("business_success_claimed",false);
  Files.write(Paths.get(a[1]),(r.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(r.toString());
 }
}
