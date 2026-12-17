package org.trillionnium.hepta.background;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.regex.*;import org.json.*;
import static org.trillionnium.hepta.background.ProfileTransient255FixtureSupport.*;
/** HOST ONLY. Untouched R3 nearby samples plus explicitly authored negative mutations.
 * Actual Android Binder callbacks, kernel proc census and the phone checker are not run. */
public final class ProfileTransient255Regression {
 static String recent,activities,wm,windows,dm;
 static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> facts;
 static final Map<String,String> refusals=new LinkedHashMap<String,String>();
 static String edit(String raw,String old,String next){check(raw.indexOf(old)>=0&&raw.indexOf(old)==raw.lastIndexOf(old),"UNIQUE_FIXTURE_EDIT");return raw.replace(old,next);}
 static String activity(String token,String old,String next){
  Matcher h=Pattern.compile("(?m)^ +\\* Hist +#[0-9]+: ActivityRecord\\{"+Pattern.quote(token)+" [^\\r\\n]+$").matcher(activities);
  check(h.find(),"ACTIVITY_FIXTURE_PRESENT");int from=h.start();check(!h.find(),"ACTIVITY_FIXTURE_UNIQUE");
  Matcher ends=Pattern.compile("(?m)^ +\\* (?:Task(?:Fragment)?\\{|Hist +#[0-9]+:)").matcher(activities);int until=activities.length();
  while(ends.find())if(ends.start()>from){until=ends.start();break;}
  return activities.substring(0,from)+edit(activities.substring(from,until),old,next)+activities.substring(until);
 }
 static Sample sample(String r,String a,String w,String details)throws Exception{return new Sample(r,a,w,details);}
 static Map<Integer,String> full(Sample s)throws Exception{
  Map<Integer,String> out=ProfileTransient255PublicProbe.complete(s,facts);check(out.size()==2,"COMPLETE_PHYSICAL_AUDIT");return out;
 }
 static void no(String name,String code,Work work){test(name,()->{
  try{work.run();throw new AssertionError("EXPECTED_PUBLIC_REFUSAL");}
  catch(IllegalArgumentException e){check(e.getMessage()!=null&&e.getMessage().matches("[A-Z0-9_]+"),"STRUCTURED_REFUSAL");
   check(code==null||code.equals(e.getMessage()),"EXPECTED_REFUSAL_"+code+"_ACTUAL_"+e.getMessage());refusals.put(name,e.getMessage());}
 });}
 static void badActivity(String name,String old,String next,String code){no(name,code,()->full(sample(recent,activity("20245990",old,next),wm,windows)));}
 public static void main(String[] args)throws Exception{
  Path root=Paths.get(args[0]),jar=Paths.get(args[1]).toRealPath(),fenceOrigin=Paths.get(args[2]).toRealPath();
  recent=read(root.resolve("before-tap-recents.txt"));activities=read(root.resolve("before-tap-activities.txt"));
  wm=read(root.resolve("before-tap-windows.txt"));windows=read(root.resolve("before-tap-window-details.txt"));dm=read(root.resolve("before-tap-displays.txt"));
  facts=ProfileTransient255PublicProbe.displays(dm);
  Map<String,String> origins=new LinkedHashMap<String,String>();
  for(Class<?> c:new Class<?>[]{PublicOwnGroupPhysicalFence.class,ProfileTaskFragments.class,PublicRetiredForeignObservation.class,
    PublicProfileRecentHistory.class,PublicRetiredForeignWindows.class,ProfileTargetForeground.class,ExplicitProfileTarget.class}){
   Path origin=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();origins.put(c.getName(),origin.toString());
   check(origin.equals(c==PublicOwnGroupPhysicalFence.class?fenceOrigin:jar),"EXACT_PRODUCTION_ORIGIN");
  }
  test("actual_before_and_after_full_selected_target_physical_audit",()->{
   Map<Integer,String> previous=null;
   for(String phase:new String[]{"before-tap","after-tap"}){
    Sample s=new Sample(root,phase);Map<Integer,String> audit=ProfileTransient255PublicProbe.complete(s,ProfileTransient255PublicProbe.displays(read(root.resolve(phase+"-displays.txt"))));
    PublicOwnGroupPhysicalFence.RecentRecord r=s.census.records.get(3335);
    check(r.uid==1010486&&r.user==10&&r.root==3335&&r.display==0&&r.token.equals("66118b2"),"FOREIGN_TASK_IDENTITY_PRESERVED");
    check(ProfileTargetForeground.activities(r).size()==3,"ALL_THREE_FOREIGN_ACTIVITIES_PRESENT");
    check(r.fragmentProof!=null&&r.fragmentProof.activitiesSha256.equals(ProfileIdentity.sha(s.activities)),"SAME_RAW_PRIVATE_PROOF");
    check(ProfileTargetForeground.foreignPhysical(r,TARGET)&&TARGET.fullUid==1010383,"TARGET_UID_NOT_FOREIGN_UID");
    PublicRetiredForeignObservation.Read live=s.live(s.data);check(Boolean.FALSE.equals(live.evidence().get("foreign_objects_removed_or_controlled")),"NO_FOREIGN_EFFECTS");
    if(previous!=null)check(audit.equals(previous),"INDEPENDENT_SAMPLES_SAME_DEVICE_IDENTITY");previous=audit;
   }
  });
  no("ordinary_recents_parser_does_not_accept_provisional_omission",null,()->PublicOwnGroupPhysicalFence.inspectRecents(recent));
  no("fragment_container_unknown",null,()->full(sample(edit(recent,"TaskFragment{ef85d09 mode=fullscreen}","UnknownFragment{ef85d09 mode=fullscreen}"),activities,wm,windows)));
  no("fragment_child_missing_in_recents",null,()->full(sample(edit(recent,", TaskFragment{ef85d09 mode=fullscreen}",""),activities,wm,windows)));
  no("fragment_child_order_changed",null,()->full(sample(edit(recent,"TaskFragment{ef85d09 mode=fullscreen}, TaskFragment{9ee5c64 mode=fullscreen}","TaskFragment{9ee5c64 mode=fullscreen}, TaskFragment{ef85d09 mode=fullscreen}"),activities,wm,windows)));
  no("fragment_organizer_full_uid_changed",null,()->full(sample(recent,edit(activities,
    "\n    * TaskFragment{ef85d09 mode=fullscreen organizerUid=1010486 organizerProc=com.tencent.mm}",
    "\n    * TaskFragment{ef85d09 mode=fullscreen organizerUid=1010487 organizerProc=com.tencent.mm}"),wm,windows)));
  no("root_process_pid_changed",null,()->full(sample(edit(recent,"mRootProcess=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}","mRootProcess=ProcessRecord{ef68cda 5374:com.tencent.mm/u10a486}"),activities,wm,windows)));
  no("root_process_uid_changed",null,()->full(sample(edit(recent,"mRootProcess=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}","mRootProcess=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a487}"),activities,wm,windows)));
  badActivity("unattached_child_wrong_state","state=INITIALIZING delayedResume=false finishing=false","state=STOPPED delayedResume=false finishing=false","FRAGMENT_ACTIVITY_PROCESS_STATE");
  badActivity("unattached_child_has_window","windows=[]","windows=[Window{abc123 u10 com.tencent.mm/com.tencent.mm.plugin.account.ui.WelcomeActivity}]","FRAGMENT_ACTIVITY_PROCESS_WINDOWS");
  badActivity("unattached_child_finishing","state=INITIALIZING delayedResume=false finishing=false","state=INITIALIZING delayedResume=false finishing=true","PHYSICAL_OMITTED_PROFILE_TRANSIENT_ACTIVITY");
  badActivity("unattached_child_delayed_resume","state=INITIALIZING delayedResume=false finishing=false","state=INITIALIZING delayedResume=true finishing=false","PHYSICAL_OMITTED_PROFILE_FRAGMENT_INITIALIZING_STATE");
  badActivity("unattached_child_cross_user_data","dataDir=/data/user/10/com.tencent.mm","dataDir=/data/user/0/com.tencent.mm","FRAGMENT_ACTIVITY_DATA_DIRECTORY");
  badActivity("unattached_child_wrong_affinity","taskAffinity=1010486:com.tencent.mm","taskAffinity=1010487:com.tencent.mm","FRAGMENT_ACTIVITY_AFFINITY");
  badActivity("unattached_child_wrong_parent","rootOfTask=false task=Task{66118b2 #3335","rootOfTask=false task=Task{66118b2 #3336","FRAGMENT_ACTIVITY_PARENT");
  badActivity("unattached_child_exiting_header","ActivityRecord{20245990 u10 com.tencent.mm/.plugin.account.ui.WelcomeActivity t3335}","ActivityRecord{20245990 u10 com.tencent.mm/.plugin.account.ui.WelcomeActivity t3335 isExiting}","PHYSICAL_OMITTED_PROFILE_TRANSIENT_ACTIVITY");
  no("foreign_live_process_still_uid_bound",null,()->full(sample(recent,activity("87616147","app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}","app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a487}"),wm,windows)));
  no("same_uid_as_selected_target_is_not_foreign",null,()->full(sample(recent.replace("1010486","1010383").replace("u10a486","u10a383"),
    activities.replace("1010486","1010383").replace("u10a486","u10a383"),wm.replace("1010486","1010383").replace("u10a486","u10a383"),windows.replace("1010486","1010383").replace("u10a486","u10a383"))));
  no("full_WM_ambiguous_foreign_focus_join_kept","PHYSICAL_BACKGROUND_FOCUS_ESCAPED",()->full(sample(recent,activities,edit(wm,"  mCurrentFocus=Window{bc9bbb0 u0 NotificationShade}","  mCurrentFocus=Window{f6d514c u10 com.tencent.mm/com.tencent.mm.plugin.account.ui.WelcomeActivity}"),windows)));
  no("prior_snapshot_cannot_cover_new_activity_identity",null,()->{
   Sample s=new Sample(recent,activities,wm,windows);PublicProfileRecentHistory.Snapshot snap=s.snapshot();
   String changed=activity("20245990","dataDir=/data/user/10/com.tencent.mm","dataDir=/data/user/0/com.tencent.mm");
   PublicOwnGroupPhysicalFence.captureBusinessRecovery(changed,s.wm,s.recent,facts,TARGET,null,null,-1,snap);
  });
  no("current_read_original_deadline_preserved","RETIRED_ORIGINAL_READ_DEADLINE",()->{
   Sample s=new Sample(recent,activities,wm,windows);PublicRetiredForeignObservation.Read live=s.live(s.data);s.now[0]=2500;live.fresh();
  });
  no("recorded_json_cannot_restore_live_authority","RETIRED_RECORDED_SCOPE_FORBIDDEN",()->{
   Sample s=new Sample(recent,activities,wm,windows);PublicRetiredForeignObservation.Read live=s.live(s.data);
   PublicRetiredForeignObservation.recorded(new JSONObject(live.evidence()),TARGET,s.census).fresh();
  });
  test("unrelated_foreground_presentation_not_frozen",()->{
   Sample original=new Sample(recent,activities,wm,windows);
   Sample changed=new Sample(recent,activities,wm,edit(windows,"  mTopFocusedDisplayId=0","  mTopFocusedDisplayId=1"));
   check(full(original).equals(full(changed)),"SAME_PHYSICAL_DEVICE_IDENTITY");
  });
  int failures=0;for(Object v:results)if(!Boolean.TRUE.equals(((Map<?,?>)v).get("passed")))failures++;
  JSONObject out=new JSONObject().put("schema","hepta255.profile-fragment-full-public-regression.v1").put("passed",failures==0)
   .put("cases",results.size()).put("assertions",checks).put("results",results).put("observed_refusals",refusals)
   .put("production_class_origins",origins).put("phone_operations",0).put("model_executions",0).put("foreign_effects",0)
   .put("target_full_uid",1010383).put("foreign_full_uid",1010486).put("foreign_task",3335)
   .put("full_android_binder_checker_executed",false).put("nearby_samples_not_internal_checker_instant",true)
   .put("synthetic_Binder_DM_metadata_and_clock",true).put("negative_mutations_authored",true);
  Files.write(Paths.get(args[3]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out);if(failures>0)System.exit(1);
 }
}
