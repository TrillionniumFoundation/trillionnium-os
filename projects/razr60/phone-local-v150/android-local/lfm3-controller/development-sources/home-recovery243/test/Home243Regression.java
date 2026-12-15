package org.trillionnium.hepta.background;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.function.UnaryOperator;
import java.lang.reflect.*;
import org.json.*;
import static org.trillionnium.hepta.background.Home243FixtureSupport.*;
/** HOST ONLY: saved raw carriers; synthetic Binder/DM/target/clock. No phone IO. */
public final class Home243Regression {
 static String mode;static Path actualDir,sharedDir;static int assertions;
 static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
 interface Work{void run()throws Exception;}interface Mutate{void run(Sample s,JSONObject d)throws Exception;}
 static void yes(boolean v,String s){assertions++;if(!v)throw new AssertionError(s);}
 static void test(String name,Work w){Map<String,Object> r=new LinkedHashMap<>();r.put("name",name);try{w.run();r.put("passed",true);}catch(Throwable t){r.put("passed",false);r.put("error",t.toString());}results.add(r);System.out.println("CASE "+new JSONObject(r));}
 static void no(String code,Work w)throws Exception{try{w.run();throw new AssertionError("expected refusal "+code);}catch(Exception e){yes(code==null||code.equals(e.getMessage()),"expected "+code+" got "+e);}}
 static JSONObject copy(JSONObject d){return new JSONObject(d.toString());}
 static Sample actual()throws Exception{return new Sample(actualDir,"after-capture");}
 static Sample mod(Sample s,String r)throws Exception{return new Sample(r,s.activities,s.wm,s.windows);}
 static void mutate(String name,String code,Mutate m){test(name,()->{Sample s=actual();JSONObject d=copy(s.data);m.run(s,d);no(code,()->s.live(d));});}
 static String edit(String raw,UnaryOperator<String> change){
  Matcher m=Pattern.compile("(?m)^  \\* Recent #\\d+: Task\\{[^\\r\\n]* #([0-9]+) [^\\r\\n]*\\r?\\n").matcher(raw);int b=-1,e=raw.length();
  while(m.find()){if(b>=0){e=m.start();break;}if(Integer.parseInt(m.group(1))==3279)b=m.start();}
  if(b<0)throw new AssertionError("home block missing");return raw.substring(0,b)+change.apply(raw.substring(b,e))+raw.substring(e);
 }
 static String duplicate(Sample s,boolean tokenReuse){
  final String[] b={null};edit(s.recent,v->{b[0]=v;return v;});
  Matcher m=Pattern.compile("(?m)^  \\* Recent #([0-9]+):").matcher(s.recent);int n=-1;while(m.find())n=Math.max(n,Integer.parseInt(m.group(1)));
  String extra=b[0].replaceFirst("Recent #\\d+:","Recent #"+(n+1)+":").replace("3279","73279");if(!tokenReuse)extra=extra.replace("9198a05","ad243aa");
  return s.recent+(s.recent.endsWith("\n")?"":"\n")+extra;
 }
 static void joined(Sample s,PublicRetiredForeignObservation.Read r)throws Exception{
  s.census.withRetainedForeign(r).requireRetiredResolved();yes(r.secondaryHome(s.census.records.get(3279)),"HOME joined");
  yes(!r.scoped(TARGET,3279),"HOME not live task scope");yes(Boolean.FALSE.equals(r.evidence().get("foreign_objects_removed_or_controlled")),"no foreign effects");
 }
 static JSONObject lookup(JSONObject d,String phase){JSONArray a=d.getJSONObject(phase).getJSONArray("candidate_lookups");for(int i=0;i<a.length();i++)if(a.getJSONObject(i).getInt("display_id")==528)return a.getJSONObject(i);throw new AssertionError("missing HOME lookup");}
 static void dmPresent(JSONObject d,String phase){JSONObject v=d.getJSONObject(phase);v.getJSONArray("ids").put(528);JSONObject i=copy(v.getJSONArray("infos").getJSONObject(0));i.put("display_id",528);v.getJSONArray("infos").put(i);}
 static PublicRetiredForeignObservation.TaskRow root(int id,int display)throws Exception{
  String c="com.motorola.launcher3/SyntheticAttached";return new PublicRetiredForeignObservation.TaskRow(id,display,0,0,false,null,null,new int[]{id},new int[]{0},new String[]{c},new int[][]{{0,0,10,10}},10282,-1,false,false,false,false,c,null,c,0,true,new Object());
 }
 static void rows(Sample s,List<PublicRetiredForeignObservation.TaskRow> rows,String code)throws Exception{
  JSONObject d=copy(s.data);d.put("tasks_before",PublicRetiredForeignObservation.rowData(rows)).put("tasks_after",PublicRetiredForeignObservation.rowData(rows));
  no(code,()->PublicRetiredForeignObservation.live(TARGET,s.census,d,rows,rows,PublicOwnGroupPhysicalFence::inspectHistoryCandidates,()->s.now[0]));
 }
 static void identity(PublicOwnGroupPhysicalFence.RecentRecord h)throws Exception{
  Method m=PublicRetiredForeignObservation.class.getDeclaredMethod("homeIdentity",PublicOwnGroupPhysicalFence.RecentRecord.class,ProfileInstallation.class,int.class);m.setAccessible(true);
  try{m.invoke(null,h,TARGET,10481);}catch(InvocationTargetException e){if(e.getCause() instanceof Exception)throw (Exception)e.getCause();throw e;}
 }
 public static void main(String[] args)throws Exception{
  mode=args[0];actualDir=Paths.get(args[1]);sharedDir=Paths.get(args[2]);Path jar=Paths.get(args[3]).toRealPath();
  for(Class<?> c:new Class<?>[]{PublicRetiredForeignObservation.class,PublicRetiredForeignObservation.Read.class,PublicRetiredForeignReader.class,PublicRetiredForeignWindows.class,PublicOwnGroupPhysicalFence.class,ProfileTaskFragments.class})
   yes(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"whole product JAR origin "+c.getName());
  test("actual_saved_HOME_identity_and_producer_candidates",()->{Sample s=actual();PublicOwnGroupPhysicalFence.RecentRecord h=s.census.records.get(3279);yes(h.retiredHomeCandidate&&h.user==0&&h.uid==10282&&h.display==528&&h.root==3279,"actual identity");yes(s.candidates.isEmpty(),"no fragment roots");yes(!s.census.records.get(1000073).retiredHomeCandidate,"physical profile HOME unchanged");yes(PublicRetiredForeignObservation.candidateDisplays(s.census,TARGET,10481).contains(528)==mode.equals("candidate"),"standalone HOME candidate");});
  test("actual_saved_raw_full_Read_with_synthetic_Binder_DM",()->{Sample s=actual();if(mode.equals("baseline"))no("RETIRED_HOME_DISPLAY_NOT_PROVED",()->s.live(s.data));else{PublicRetiredForeignObservation.Read r=s.live(s.data);joined(s,r);r.requireActivities(s.activities);}});
  for(String phase:new String[]{"before-tap","after-tap"})test("legacy_shared_fragment_HOME_"+phase,()->{Sample s=new Sample(sharedDir,phase);PublicRetiredForeignObservation.Read r=s.live(s.data);s.census.withRetainedForeign(r).requireRetiredResolved();yes(s.candidates.size()==8,"eight fragment roots");yes(r.secondaryHome(s.census.records.get(3201))&&!r.scoped(TARGET,3201)&&r.scoped(TARGET,3202),"shared HOME unchanged");});
  test("synthetic_HOME_only_no_hidden_or_fragment",()->{Sample a=actual();String raw=a.recent.replaceAll("(?m)^mHiddenTasks=\\[[^\\r\\n]*\\]$","mHiddenTasks=[]");if(mode.equals("baseline"))no("RETIRED_NO_COMPLETE_CANDIDATES",()->mod(a,raw));else{Sample s=mod(a,raw);yes(s.candidates.isEmpty()&&s.census.hiddenLabels.isEmpty(),"HOME only");PublicRetiredForeignObservation.Read r=s.live(s.data);joined(s,r);r.requireActivities(s.activities);}});
  if(mode.equals("candidate"))negative();
  int failures=0;for(Map<String,Object> r:results)if(!Boolean.TRUE.equals(r.get("passed")))failures++;
  System.out.println("RESULT "+new JSONObject().put("schema","hepta243.independent-home-regression.v1").put("mode",mode).put("passed",failures==0).put("cases",results.size()).put("assertions",assertions).put("failures",failures).put("phone_operations",0).put("live_cleanup_proof",false).put("Binder_DM_target_clock_are_synthetic",true).put("production_jar",jar.toString()).put("results",new JSONArray(results)));
  if(failures!=0)throw new AssertionError("HOME regression failures="+failures);
 }
 static void negative()throws Exception{
  test("two_HOME_records_same_display",()->{Sample a=actual(),s=mod(a,duplicate(a,false));PublicRetiredForeignObservation.Read r=s.live(s.data);joined(s,r);yes(r.secondaryHome(s.census.records.get(73279)),"second HOME joined");});
  mutate("first_DM_display_present","RETIRED_DM_CANDIDATE_PRESENT",(s,d)->dmPresent(d,"display_before"));
  mutate("second_DM_display_present","RETIRED_DM_CANDIDATE_PRESENT",(s,d)->dmPresent(d,"display_after"));
  mutate("first_getDisplayInfo_nonnull","RETIRED_DM_LOOKUP_NOT_ABSENT",(s,d)->lookup(d,"display_before").put("returned_null",false));
  mutate("second_getDisplayInfo_nonnull","RETIRED_DM_LOOKUP_NOT_ABSENT",(s,d)->lookup(d,"display_after").put("returned_null",false));
  mutate("missing_HOME_lookup","RETIRED_DM_COMPLETE_TABLE",(s,d)->d.getJSONObject("display_before").getJSONArray("candidate_lookups").remove(0));
  mutate("owner_full_UID_collision","RETIRED_HOME_TARGET_OR_OWNER_COLLISION",(s,d)->d.put("owner_uid",10282));
  test("target_package_collision",()->{Sample s=actual();no(null,()->mod(s,edit(s.recent,b->b.replace("com.motorola.launcher3",TARGET.packageName))));});
  test("owner_package_collision",()->{Sample s=actual();no(null,()->mod(s,edit(s.recent,b->b.replace("com.motorola.launcher3",PublicRetiredForeignObservation.OWNER))));});
  test("target_full_UID_not_user0_HOME",()->{Sample s=actual();no(null,()->mod(s,edit(s.recent,b->b.replace("u0a282","u10a999").replace("10282:","1010999:"))));});
  test("wrong_user_HOME_no_retired_scope",()->{Sample s=actual();String raw=edit(s.recent,b->b.replace("userId=0 ","userId=10 ").replace("u0a282","u10a282").replace("10282:","1010282:"));no(null,()->identity(PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw).records.get(3279)));});
  test("physical_display_HOME_no_retired_scope",()->{Sample s=actual();String raw=edit(s.recent,b->b.replace("lastDisplayId=528","lastDisplayId=0"));no(null,()->identity(PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw).records.get(3279)));});
  mutate("recent_fingerprint_changed",null,(s,d)->d.put("recents_after",edit(s.recent,b->b.replace("lastActiveTime=2668176480","lastActiveTime=2668176481"))));
  mutate("recent_token_changed",null,(s,d)->d.put("recents_after",s.recent.replace("Task{9198a05 #3279","Task{9198a06 #3279")));
  test("HOME_token_reuse",()->{Sample s=actual();no(null,()->{Sample v=mod(s,duplicate(s,true));v.live(v.data);});});
  test("HOME_Binder_root_attachment",()->{Sample s=actual();List<PublicRetiredForeignObservation.TaskRow> r=new ArrayList<>(s.rows);r.add(root(3279,0));rows(s,r,"RETIRED_HOME_BINDER_ATTACHED");});
  test("independent_display_other_Binder_root",()->{Sample s=actual();List<PublicRetiredForeignObservation.TaskRow> r=new ArrayList<>(s.rows);r.add(root(73379,528));rows(s,r,"RETIRED_EXTRA_BINDER_ROOT");});
  test("HOME_Binder_child_attachment",()->{
   Sample s=actual();List<PublicRetiredForeignObservation.TaskRow> r=new ArrayList<>(s.rows);int at=-1;
   for(int i=0;i<r.size();i++)if(r.get(i).root.user==0&&r.get(i).root.display==0){at=i;break;}yes(at>=0,"physical root");
   PublicRetiredForeignObservation.TaskRow x=r.get(at);int n=x.childIds.length;
   int[] ids=Arrays.copyOf(x.childIds,n+1),users=Arrays.copyOf(x.childUsers,n+1);String[] names=Arrays.copyOf(x.childNames,n+1);int[][] bounds=Arrays.copyOf(x.childBounds,n+1);
   ids[n]=3279;users[n]=0;names[n]="com.motorola.launcher3/SyntheticChild";bounds[n]=new int[]{0,0,10,10};
   r.set(at,new PublicRetiredForeignObservation.TaskRow(x.root.id,x.root.display,x.root.user,x.root.activities,x.root.visible,x.root.base,x.root.top,ids,users,names,bounds,x.uid,x.parent,x.running,x.isVisible,x.focused,x.visibleRequested,x.real,x.orig,x.intent,x.cookies,x.tokenPresent,new Object()));
   rows(s,r,"RETIRED_HOME_BINDER_ATTACHED");
  });
  mutate("current_ATM_home_reference","RETIRED_HOME_CURRENT_ATM_PRESENT",(s,d)->d.put("activities",s.activities.replace("ActivityTaskSupervisor state:","ActivityTaskSupervisor state:\n  pendingTaskId=3279")));
  mutate("current_WM_home_reference","RETIRED_HOME_WM_PRESENT",(s,d)->d.put("window_details",s.windows.replaceFirst("    mOwnerUid=","    mActivityRecord=ActivityRecord{abc12 u0 com.motorola.launcher3/.Synthetic t3279}\n    mOwnerUid=")));
  test("independent_WM_display_present_despite_DM_absence",()->{
   Sample s=actual(),v=mod(s,edit(s.recent,b->b.replace("lastDisplayId=528","lastDisplayId=532")));
   v.rows.removeIf(row->row.root.display==532);JSONObject d=v.data(v.census);
   no("RETIRED_FOREIGN_WM_DETACHED_DISPLAY_PRESENT",()->v.live(d));
  });
  test("recorded_roundtrip_no_live_authority",()->{
   Sample s=actual();PublicRetiredForeignObservation.Read r=s.live(s.data);
   PublicRetiredForeignObservation.Read q=PublicRetiredForeignObservation.recorded(new JSONObject(r.evidence()),TARGET,s.census);
   yes(q.identity.equals(r.identity),"recorded identity");s.census.withRetainedForeign(q).requireRetiredResolved();
   no("RETIRED_RECORDED_SCOPE_FORBIDDEN",q::fresh);no("RETIRED_RECORDED_SCOPE_FORBIDDEN",()->q.requireActivities(s.activities));
  });
  test("original_deadline_preserved",()->{Sample s=actual();PublicRetiredForeignObservation.Read r=s.live(s.data);s.now[0]=2500;no("RETIRED_ORIGINAL_READ_DEADLINE",r::fresh);});
 }
}
