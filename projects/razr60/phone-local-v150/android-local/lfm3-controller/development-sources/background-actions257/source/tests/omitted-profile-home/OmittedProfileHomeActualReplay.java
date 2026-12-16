package org.trillionnium.hepta.background;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.lang.reflect.*;
import org.json.JSONObject;
/** Exact current phone dump bytes, never the unrecorded first-failure instant.
 * Mutations are labelled host counterfactuals and grant no runtime authority. */
public final class OmittedProfileHomeActualReplay {
 private static int checks;private static final List<String> cases=new ArrayList<String>();
 private interface Work {void run()throws Exception;}
 private static void yes(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 private static void one(String name,Work w)throws Exception{w.run();cases.add(name);}
 private static Throwable unwrap(Throwable t){while(t instanceof InvocationTargetException&&t.getCause()!=null)t=t.getCause();return t;}
 private static void reject(String name,Work w,String code)throws Exception{
  one(name,()->{try{w.run();throw new AssertionError("accepted "+name);}catch(Exception e){
   Throwable x=unwrap(e);yes(x instanceof IllegalArgumentException,"typed rejection "+name);
   if(code!=null)yes(code.equals(x.getMessage()),"exact rejection "+name+": "+x);
  }});
 }
 private static String read(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
 private static String change(String raw,String from,String to){
  int a=raw.indexOf("  * Recent #2:"),b=raw.indexOf("  * Recent #3:",a);
  if(a<0||b<0)throw new AssertionError("exact actual system row");
  String row=raw.substring(a,b);int n=row.indexOf(from);
  if(n<0||n!=row.lastIndexOf(from))throw new AssertionError("unambiguous field: "+from);
  return raw.substring(0,a)+row.replace(from,to)+raw.substring(b);
 }
 private static PublicOwnGroupPhysicalFence.RecentCensus parsed(String raw){return PublicOwnGroupPhysicalFence.inspectRecents(raw);}
 private static void joined(String raw,String activities,String windows)throws Exception{
  PublicOwnGroupPhysicalFence.RecentCensus c=parsed(raw);
  Class<?> personal=Class.forName(PublicOwnGroupPhysicalFence.class.getName()+"$PersonalMain");
  Constructor<?> ctor=personal.getDeclaredConstructor(PublicOwnGroupPhysicalFence.RecentCensus.class);ctor.setAccessible(true);
  Object p=ctor.newInstance(c);
  Method a=null,j=null;
  for(Method m:PublicOwnGroupPhysicalFence.class.getDeclaredMethods()){
   if(m.getName().equals("activities")&&m.getParameterTypes().length==5)a=m;
   if(m.getName().equals("requireOmittedPersonalJoin"))j=m;
  }
  yes(a!=null&&j!=null,"actual production complete hierarchy and cross-join methods");
  a.setAccessible(true);j.setAccessible(true);
  Object hierarchy=a.invoke(null,activities,0,null,p,null);
  j.invoke(null,c,hierarchy,windows);
 }
 private static ProfileTarget target(){
  char[] a=new char[64],b=new char[64];Arrays.fill(a,'a');Arrays.fill(b,'b');
  return new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010367,ProfileTarget.CTRIP,
   ProfileTarget.CTRIP+"/ctrip.android.view.SyntheticEntry",1779,Collections.singletonMap("base",new String(a)),Collections.singleton(new String(b)));
 }
 public static void main(String[] args)throws Exception{
  boolean baseline=args[0].equals("baseline");Path dir=Paths.get(args[1]);String raw=read(dir.resolve("recents.stdout"));
  String acts=read(dir.resolve("activities.stdout")),windows=read(dir.resolve("windows.stdout"));
  yes(ProfileIdentity.sha(raw).equals("9384cf66186fa27a97644fa2d747267d49b1d8a731aab2bd460abd57803695c6"),"exact actual recents");
  yes(ProfileIdentity.sha(acts).equals("149e77377bcdbe2f5e06885b21bc116a31f69d84852a2dec659eef9bb0560e6e"),"exact actual activities");
  yes(ProfileIdentity.sha(windows).equals("8257f405eb8a358a2b433bac0c929f5a68ded22f10e4a90ea796370227a7629d"),"exact windows retained, not the displays endpoint");
  if(baseline){
   reject("actual_current_complete_recents_exact_708_rejection",()->parsed(raw),"PHYSICAL_OMITTED_VISIBLE_HOME");
  }else{
   one("actual_complete_recents_retains_system_home_and_hidden_membership",()->{
    PublicOwnGroupPhysicalFence.RecentCensus c=parsed(raw);PublicOwnGroupPhysicalFence.RecentRecord h=c.records.get(1000016);
    yes(c.records.size()==5&&c.hiddenLabels.size()==3&&c.allIds.size()==8,"all actual membership retained");
    yes(c.rawSha256.equals(ProfileIdentity.sha(raw)),"raw bytes hashed unchanged");
    yes(h!=null&&h.user==10&&h.uid==1001000&&h.root==h.task&&h.display==0,"actual full identity");
    yes(h.activityRecords.equals("[]")&&!h.visible&&!h.hasTask,"only detached history");
    yes(c.historyExcept(Collections.<Integer>emptySet()).contains("1000016"),"system history is not omitted");
    yes(!c.unrelatedPhysicalIds(Collections.<Integer>emptySet(),1010367).contains(1000016),"no broad physical-runtime exemption");
    yes(!c.unrelatedPhysicalIds(Collections.<Integer>emptySet(),target()).contains(1000016),"no target-relative live exemption");
   });
   one("actual_complete_activity_hierarchy_confirms_system_task_detached",()->joined(raw,acts,windows));
   one("existing_complete_profile_history_keeps_system_record",()->{
    Map<String,Object> e=PublicProfileRecentHistory.absence(raw,target()).evidence();
    yes(Boolean.FALSE.equals(e.get("serialized_task_ids_grant_authority")),"no removal/launch authority");
    yes(ProfileIdentity.sha(raw).equals(e.get("raw_sha256")),"full history raw retained");
    yes(((Number)e.get("history_record_count")).intValue()==5,"complete internal history");
   });
   one("counterfactual_cover_history_same_strict_identity",()->parsed(change(raw,"lastDisplayId=0","lastDisplayId=1")));
   one("counterfactual_token_change_remains_protected_history",()->{
    String r=change(raw,"Task{13eedc #1000016","Task{13eedd #1000016");
    yes(!parsed(raw).historyExcept(Collections.<Integer>emptySet()).equals(parsed(r).historyExcept(Collections.<Integer>emptySet())),"token change not discarded");
   });
   String[][] changes={
    {"wrong_system_uid","effectiveUid=u10s1000","effectiveUid=u10s1001"},
    {"different_user","userId=10 effectiveUid=u10s1000","userId=11 effectiveUid=u11s1000"},
    {"wrong_base_alias","cmp=android/com.android.internal.app.ForwardIntentToParent","cmp=android/com.android.internal.app.Other"},
    {"wrong_activity","mActivityComponent=android/com.android.internal.app.IntentForwarderActivity","mActivityComponent=android/com.android.internal.app.Other"},
    {"wrong_orig_alias","origActivity=android/com.android.internal.app.ForwardIntentToParent","origActivity=android/com.android.internal.app.Other"},
    {"duplicate_orig_alias","    origActivity=android/com.android.internal.app.ForwardIntentToParent\n","    origActivity=android/com.android.internal.app.ForwardIntentToParent\n    origActivity=android/com.android.internal.app.ForwardIntentToParent\n"},
    {"virtual_display","lastDisplayId=0","lastDisplayId=182"},
    {"wrong_root","rootTaskId=1000016","rootTaskId=1000017"},
    {"wrong_type","activityType=2","activityType=1"},
    {"wrong_label","type=home A=1001000:android","type=standard A=1001000:android"},
    {"wrong_affinity","    affinity=1001000:android","    affinity=1001000:other"},
    {"root_affinity","    affinity=1001000:android","    affinity=1001000:android\n    rootAffinity=1001000:other"},
    {"wrong_intent_flags","flg=0x10800000","flg=0x10000000"},
    {"wrong_intent_category","cat=[android.intent.category.HOME]","cat=[android.intent.category.SECONDARY_HOME]"},
    {"intent_data"," xflg=0x4"," dat=https://example.invalid/ xflg=0x4"},
    {"active_list","Activities=[]","Activities=[ActivityRecord{aa u10 android/com.android.internal.app.IntentForwarderActivity t1000016}]"},
    {"root_process","Activities=[]","Activities=[]\n    mRootProcess=ProcessRecord{aa 123:android/u10s1000}"},
    {"pip","hasChildPipActivity=false","hasChildPipActivity=true"},
    {"perceptible","isPerceptible=false","isPerceptible=true"},
    {"missing_perceptible","    isPerceptible=false\n",""},
    {"duplicate_perceptible","    isPerceptible=false\n","    isPerceptible=false\n    isPerceptible=true\n"}
   };
   for(String[] item:changes)reject("counterfactual_"+item[0],()->parsed(change(raw,item[1],item[2])),null);
   for(String display:new String[]{"0","182"}){
    String injected=acts.replace("Display #"+display+" (activities from top to bottom):\n",
     "Display #"+display+" (activities from top to bottom):\n  * Task{13eedc #1000016 type=home A=1001000:android U=10 visible=false sz=0}\n");
    reject("counterfactual_live_system_task_on_display_"+display,()->joined(raw,injected,windows),"PHYSICAL_SYSTEM_HOME_ATTACHED");
   }
   reject("counterfactual_incomplete_hierarchy_stays_rejected",()->joined(raw,acts.replace("ActivityTaskSupervisor state:","partial:"),windows),null);
   reject("counterfactual_truncated_recents_stays_rejected",()->parsed(raw.replaceFirst("\\n+$","")),null);
  }
  JSONObject result=new JSONObject().put("schema","hepta.omitted-profile-home-actual-replay.v1").put("passed",true)
   .put("mode",args[0]).put("case_count",cases.size()).put("assertions",checks).put("case_names",cases)
   .put("original_failure_row_captured",false).put("current_census_not_atomic",true).put("phone_operations",0)
   .put("framework_or_model_executed",false).put("business_verified",false).put("cleanup_granted",false)
   .put("actual_positive_scope","complete recents parser plus complete Activities hierarchy and production dormant cross-join; windows original is WINDOWS endpoint, not a full physical displays capture");
  Files.write(Paths.get(args[2]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
 }
}
