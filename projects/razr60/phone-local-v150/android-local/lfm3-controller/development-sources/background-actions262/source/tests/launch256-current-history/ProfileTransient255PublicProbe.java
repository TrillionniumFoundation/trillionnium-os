package org.trillionnium.hepta.background;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import org.json.*;
import static org.trillionnium.hepta.background.ProfileTransient255FixtureSupport.*;
/** HOST ONLY: complete untouched nearby raw; explicit constructed Binder and clock. */
public final class ProfileTransient255PublicProbe {
 static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> displays(String dm)throws Exception{
  Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
  int start=dm.indexOf("  Logical Displays: size="),end=dm.indexOf("\n  Display Groups: size=",start);
  if(start<0||end<start)throw new AssertionError("DM_LOGICAL_SECTION");dm=dm.substring(start,end);
  Matcher lines=Pattern.compile("(?m)^    mBaseDisplayInfo=([^\\r\\n]+)$").matcher(dm);
  while(lines.find()){
   String l=lines.group(1);Matcher id=Pattern.compile("\\bdisplayId ([0-9]+),").matcher(l);if(!id.find())throw new AssertionError("DM_ID");
   int d=Integer.parseInt(id.group(1));if(d!=0&&d!=1)continue;
   Matcher m=Pattern.compile("real ([0-9]+) x ([0-9]+),.*? rotation ([0-3]), state (ON|OFF),.*?type INTERNAL, uniqueId \\\"(local:[0-9]+)\\\"").matcher(l);
   if(!m.find())throw new AssertionError("DM_PHYSICAL_FIELDS");
   if(out.put(d,new PublicOwnGroupPhysicalFence.DisplayFacts(d,m.group(5),1,"OFF".equals(m.group(4))?1:2,Integer.parseInt(m.group(3)),Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2))))!=null)throw new AssertionError("DM_DUPLICATE");
  }
  if(out.size()!=2)throw new AssertionError("DM_INCOMPLETE");return out;
 }
 static Set<Integer> dmIds(String dm)throws Exception{
  Matcher declared=Pattern.compile("(?m)^  Logical Displays: size=([0-9]+)$").matcher(dm);
  if(!declared.find())throw new AssertionError("DM_DECLARED");int count=Integer.parseInt(declared.group(1));
  Set<Integer> ids=new TreeSet<Integer>();Matcher m=Pattern.compile("(?m)^  Display ([0-9]+):$").matcher(dm);
  while(m.find())if(!ids.add(Integer.parseInt(m.group(1))))throw new AssertionError("DM_DUPLICATE");
  if(ids.size()!=count||!ids.contains(0)||!ids.contains(1))throw new AssertionError("DM_MEMBERSHIP");return ids;
 }
 static Map<Integer,String> complete(Sample s,Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> facts)throws Exception{
  PublicProfileRecentHistory.Snapshot snap=s.snapshot();
  if(!new JSONObject(snap.evidence()).getBoolean("target_absent"))throw new AssertionError("TARGET_NOT_ABSENT");
  return PublicOwnGroupPhysicalFence.captureBusinessRecovery(s.activities,s.wm,s.recent,facts,TARGET,null,null,-1,snap);
 }
 public static void main(String[] args)throws Exception{
  Path dir=Paths.get(args[1]);JSONArray cases=new JSONArray();boolean passed=true;
  for(String phase:Arrays.asList("before-tap","after-tap")){
   JSONObject result=new JSONObject().put("phase",phase).put("complete_saved_raw",true).put("checker_internal_instant",false);
   try{
    Sample s=new Sample(dir,phase);String dm=read(dir.resolve(phase+"-displays.txt"));
    Set<Integer> actual=dmIds(dm),carrier=new TreeSet<Integer>();JSONArray a=s.data.getJSONObject("display_before").getJSONArray("ids");
    for(int i=0;i<a.length();i++)carrier.add(a.getInt(i));check(actual.equals(carrier),"DM_CARRIER_MEMBERSHIP");
    PublicRetiredForeignObservation.Read live=s.live(s.data);
    PublicOwnGroupPhysicalFence.RecentCensus current=s.census.withRetainedForeign(live);current.requireRetiredResolved();live.requireActivities(s.activities);
    PublicOwnGroupPhysicalFence.RecentRecord row=current.records.get(3335);
    check(row!=null&&row.uid==1010486&&row.user==10&&row.display==0&&row.root==3335,"FOREIGN_SCOPE");
    check(((Boolean)field(row,"omittedProfilePhysical"))&&ProfileTargetForeground.foreignPhysical(row,TARGET),"EXACT_FOREIGN_SELECTION");
    check(row.fragmentProof!=null&&row.fragmentProof.activitiesSha256.equals(ProfileIdentity.sha(s.activities)),"CURRENT_TYPED_FRAGMENT");
    check(ProfileTargetForeground.activities(row).size()==3,"NO_CHILD_DROPPED");
    Set<Integer> tasks=PublicOwnGroupPhysicalFence.currentActivityTaskIds(s.activities,current,TARGET);
    check(tasks.contains(3335)&&!tasks.contains(3333)&&!tasks.contains(3334)&&!tasks.contains(1000138),"OWNED_SCOPE_ABSENT");
    Map<Integer,String> audit=complete(s,displays(dm));check(audit.size()==2,"PHYSICAL_AUDIT");
    result.put("actual_dm_ids",new JSONArray(actual)).put("foreign_uid",row.uid).put("foreign_task",row.task).put("foreign_activity_count",3)
      .put("same_user_target_uid",TARGET.fullUid).put("full_current_absence_and_selected_physical_audit_passed",true)
      .put("foreign_objects_removed_or_controlled",live.evidence().get("foreign_objects_removed_or_controlled"));
    if("baseline".equals(args[0]))throw new AssertionError("BASELINE_UNEXPECTEDLY_PASSED");
    result.put("passed",true);
   }catch(Throwable e){
    result.put("error",e.getMessage()).put("exception",e.getClass().getName());
    boolean expected="baseline".equals(args[0])&&"PHYSICAL_OMITTED_PROFILE_TRANSIENT_ACTIVITY".equals(e.getMessage());
    if(!expected){passed=false;StringBuilder stack=new StringBuilder();for(StackTraceElement s:e.getStackTrace())stack.append(s).append("\n");result.put("stack",stack.toString());}
    result.put("expected_baseline_refusal",expected).put("passed",expected);
   }
   cases.put(result);
  }
  JSONObject out=new JSONObject().put("schema","hepta255.profile-fragment-public-probe.v1").put("mode",args[0]).put("passed",passed)
    .put("cases",cases).put("assertions",checks).put("phone_operations",0).put("model_executions",0)
    .put("Binder_and_clock_HOST_constructed",true).put("full_saved_WM_ATM_Recents_DM_consumed",true)
    .put("full_android_binder_checker_executed",false).put("serialized_evidence_grants_authority",false);
  Files.write(Paths.get(args[2]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out);if(!passed)System.exit(1);
 }
}
