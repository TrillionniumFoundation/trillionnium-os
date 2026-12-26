package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.WebHelperOwnedTask;
/** Real production Selection serialization and journal discriminator; no Context or Phone. */
public final class WebJournalSelectionHost {
 static int checks,cases;static final JSONArray rows=new JSONArray();
 interface Run{void run()throws Exception;}
 static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void test(String n,Run f)throws Exception{int p=checks;f.run();cases++;rows.put(new JSONObject().put("case",n).put("checks",checks-p).put("passed",true));}
 static JSONObject actual()throws Exception{
  BackgroundSession.Selection selection=new BackgroundSession.Selection(WebHelperOwnedTask.PACKAGE,Collections.singleton(WebHelperOwnedTask.PACKAGE));
  return new JSONObject().put("selection",selection.json()).put("web_helper_task_retirement_required",true).put("owned_task_retirement_required",true);
 }
 static boolean call(JSONObject j)throws Exception{
  Method m=BackgroundSession.class.getDeclaredMethod("journalRequiresWebHelper",JSONObject.class);m.setAccessible(true);
  try{return ((Boolean)m.invoke(null,j)).booleanValue();}
  catch(InvocationTargetException x){Throwable c=x.getCause();if(c instanceof Exception)throw (Exception)c;throw x;}
 }
 static void rejected(JSONObject j,String reason)throws Exception{try{call(j);}catch(Exception good){ok(true,reason);return;}throw new AssertionError(reason);}
 public static void main(String[] args)throws Exception{
  boolean baseline=args.length==1&&args[0].equals("original-r1");
  test("actual Selection emits bootstrap_package",()->{JSONObject s=actual().getJSONObject("selection");ok(WebHelperOwnedTask.PACKAGE.equals(s.getString("bootstrap_package")),"actual key");ok(!s.has("initial_package"),"no invented alias");});
  if(baseline)test("r1 key mismatch reproduces on real serialized Selection",()->{
   try{call(actual());throw new AssertionError("baseline unexpectedly accepted");}
   catch(JSONException expected){ok(expected.getMessage().contains("initial_package"),"exact missing-key failure");}
  });
  else{
   test("actual serialized Web selection accepted",()->ok(call(actual()),"accepted"));
   test("different bootstrap package rejected",()->{JSONObject j=actual();j.getJSONObject("selection").put("bootstrap_package","com.authored.other");rejected(j,"different helper");});
   test("additional allowed package rejected",()->{JSONObject j=actual();j.getJSONObject("selection").getJSONArray("allowed_packages").put("com.authored.other");rejected(j,"extra package");});
   test("invented initial_package cannot replace real bootstrap key",()->{JSONObject j=actual();JSONObject s=j.getJSONObject("selection");s.remove("bootstrap_package");s.put("initial_package",WebHelperOwnedTask.PACKAGE);rejected(j,"missing actual wire key");});
   test("false ownership claim rejected",()->{JSONObject j=actual();j.put("owned_task_retirement_required",false);rejected(j,"ownership claim");});
   test("partial profile journal rejected",()->{JSONObject j=actual();j.put("profile_target_sha256","authored");rejected(j,"profile domain");});
   test("partial public scope rejected",()->{JSONObject j=actual();j.put("public_own_group_experimental",true);rejected(j,"public domain");});
   test("string true is not a Boolean claim",()->{JSONObject j=actual();j.put("web_helper_task_retirement_required","true");rejected(j,"typed claim");});
   test("legacy journal remains outside Web recovery",()->{JSONObject j=actual();j.remove("web_helper_task_retirement_required");ok(!call(j),"legacy path");});
  }
  JSONArray cs=new JSONArray();for(Class<?> c:new Class<?>[]{BackgroundSession.class,BackgroundSession.Selection.class,WebHelperOwnedTask.class})cs.put(new JSONObject().put("class",c.getName()).put("code_source",c.getProtectionDomain().getCodeSource().getLocation().toString()));
  System.out.println(new JSONObject().put("schema","hepta.web-journal-real-selection-host.v1").put("passed",true).put("mode",baseline?"original-r1":"candidate").put("cases",cases).put("checks",checks).put("results",rows).put("code_sources",cs).put("phone_operations",0));
 }
}
