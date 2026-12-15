package org.trillionnium.hepta.background;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Authored synchronous framework latency. The saved Shopping246 trace pins
 * only the elapsed stage; no claim is made about its unrecorded individual IO. */
public final class NormalCleanupStaleReadHostTest {
 static int checks;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
 static long realAge;
 interface Work{void run()throws Exception;}
 static void yes(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 static Exception reject(Work w)throws Exception{try{w.run();}catch(Exception e){return e;}throw new AssertionError("EXPECTED_REFUSAL");}
 static final class Rig implements ProfileOwnedTask.Platform {
  final ProfileBrokerHostTest.Fake f=new ProfileBrokerHostTest.Fake();
  final PublicProfileRecentHistory.Baseline history;final ProfileOwnedTask owner;
  final ProfileOwnedTask.CleanupPhase phase;final long started;
  int removes,deletes,pauses,snapshots,recentReads,rootReads,stalls;
  long latency=1651,leafCallbackDelay,rootCallbackDelay,rootReturnDelay;
  boolean enabled,stall=true,alwaysStale,allowed=true,initialStale,initialDelayed,plainCode,backward;
  boolean cancelOnStall,foreignOnPause,uidOnPause,binderOnPause;
  Rig(boolean general,boolean oldApi,long request)throws Exception{
   android.os.SystemClock.clock=()->f.now;
   history=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(raw(),f.actual),f.now);
   owner=new ProfileOwnedTask(this,f.actual,ProfileBrokerHostTest.GEN,ProfileBrokerHostTest.REQUEST,7,history);
   owner.prepare();owner.beforeDispatch();f.launch();owner.accepted(0);yes(owner.observe(),"original owned leaf observed");
   started=f.now;
   phase=oldApi?owner.beginNormalCleanup(started,started+request,()->allowed)
       :owner.beginNormalCleanup(started,started+request,()->allowed,general);
   yes(phase!=null,"original normal close eligible");enabled=true;snapshots=recentReads=rootReads=0;
  }
  String raw(){return f.recentsApp?FinishingRecentHostTest.recent("clean"):FinishingRecentHostTest.absent();}
  public ProfileTarget recheck(boolean ready){return f.actual;}
  public void guard()throws Exception{f.guard();}
  public long now(){return f.now;}public Object newCookie(){return f.newCookie();}
  public long publicHistoryDeadline(){return phase==null?f.now+10000:phase.readDeadline();}
  public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
   if(enabled){snapshots++;if(initialStale&&!initialDelayed&&removes==0){initialDelayed=true;f.now+=latency;}}
   List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
   for(ProfileTaskPolicy.Root r:f.snapshot().roots){
    if(r.id==200&&f.app){BackgroundOwnedSingleTask.Task t=FinishingRecentHostTest.normal(f.rootRow());
     rows.add(new ProfileTaskPolicy.Root(r.id,r.display,r.user,t.activities,r.visible,t.base,t.top,
       new int[]{300},new int[]{10},new String[]{ProfileBrokerHostTest.HOME},new int[][]{{0,0,1080,2400}}));
    }else rows.add(r);
   }
   String cover="com.example.cover/com.example.cover.Main";
   rows.add(new ProfileTaskPolicy.Root(101,1,0,1,false,cover,cover,new int[]{101},new int[]{0},
      new String[]{cover},new int[][]{{0,0,1080,1272}}));
   return new ProfileTaskPolicy.Snapshot(rows);
  }
  public ProfileTaskPolicy.Recents recents(){throw new AssertionError("NO_PRIVATE_RECENTS");}
  public String publicRecentsDump(){if(enabled)recentReads++;return raw();}
  public List<BackgroundOwnedSingleTask.Task> roots()throws Exception{
   if(enabled)rootReads++;
   if(enabled&&removes==1&&deletes==0){
    if(plainCode)throw new ProfileTaskPolicy.Refusal("PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    if(backward){f.now=started-1;backward=false;}
    else if(stall&&(stalls==0||alwaysStale)){stalls++;f.now+=latency;if(cancelOnStall)allowed=false;}
   }
   return f.root?Collections.singletonList(FinishingRecentHostTest.normal(f.rootRow())):Collections.emptyList();
  }
  public List<BackgroundOwnedSingleTask.Task> children(Object token){
   yes(token==f.rootToken,"only original live root Binder");
   return f.app?Collections.singletonList(FinishingRecentHostTest.normal(f.leafRow())):Collections.emptyList();
  }
  public void createRoot(Object cookie){f.createRoot(cookie);}public void bindRoot(Object token,Object cookie){f.bindRoot(token,cookie);}
  public void removeLeaf(Object token)throws Exception{
   yes(token==f.leafToken&&removes==0,"original leaf effect exactly once");removes++;f.removeLeaf(token);
  }
  public boolean deleteRoot(Object token)throws Exception{
   yes(token==f.rootToken&&!f.app&&deletes==0,"one exact empty root effect");deletes++;boolean ok=f.deleteRoot(token);
   f.now+=rootReturnDelay;return ok;
  }
  public void removeLeaf(Object token,ProfileOwnedTask.CleanupEffectCheck check)throws Exception{
   f.now+=leafCallbackDelay;check.check();removeLeaf(token);
  }
  public boolean deleteRoot(Object token,ProfileOwnedTask.CleanupEffectCheck check)throws Exception{
   f.now+=rootCallbackDelay;check.check();return deleteRoot(token);
  }
  public void pause(){pauses++;f.now+=20;if(stalls>0){
   if(foreignOnPause)f.foreign=true;if(uidOnPause)f.actual=ProfileBrokerHostTest.target(10,1010368);
   if(binderOnPause)f.rootToken=new Object();
  }}
  void retire()throws Exception{owner.retire(phase.originalDeadline);}
  Map<String,Object> report(String name,String refusal){
   Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);r.put("passed",true);r.put("refusal",refusal);
   r.put("leaf_calls",removes);r.put("root_calls",deletes);r.put("pause_calls",pauses);r.put("synthetic_stalls",stalls);
   r.put("complete_snapshot_reads",snapshots);r.put("raw_recent_reads",recentReads);r.put("root_reads",rootReads);
   r.put("elapsed_ms",f.now-started);r.put("cleanup_known",owner.cleanupKnown());
   Map<String,Object> shown=new LinkedHashMap<String,Object>(phase.evidence());Object diagnostic=shown.remove("read_diagnostics");
   r.put("phase",shown);
   if(diagnostic instanceof Map){
    Map<?,?> diag=(Map<?,?>)diagnostic;Map<String,Object> summary=new LinkedHashMap<String,Object>();
    summary.put("schema",diag.get("schema"));summary.put("complete_read_replacement_count",diag.get("complete_read_replacement_count"));
    summary.put("discarded_sample_accepted",diag.get("discarded_sample_accepted"));summary.put("diagnostics_grant_authority",diag.get("diagnostics_grant_authority"));
    for(String key:Arrays.asList("first_stale_read","failed_read"))if(diag.get(key) instanceof Map){
     Map<?,?> read=(Map<?,?>)diag.get(key);Map<String,Object> one=new LinkedHashMap<String,Object>();
     for(String field:Arrays.asList("stage","sample_age_ms","leaf_remove_attempted","leaf_call_return_observed","root_delete_attempted",
       "detached_recent_permit_created","detached_recent_effect_attempted","display_effect_entered_elapsed_ms"))one.put(field,read.get(field));
     one.put("completed_stage_count",((List<?>)read.get("completed_reads")).size());one.put("source_location_count",((List<?>)read.get("source_locations")).size());summary.put(key,one);
    }
    r.put("read_diagnostic_summary",summary);
   }return r;
  }
 }
 static void actual(String file)throws Exception{
  JSONObject terminal=null;for(String line:Files.readAllLines(Paths.get(file),StandardCharsets.UTF_8))if(line.startsWith("{")){
   JSONObject q=new JSONObject(line);if("hepta.background-broker-terminal.v1".equals(q.optString("schema"))){terminal=q;break;}
  }
  yes(terminal!=null,"saved actual terminal present");
  JSONObject cleanup=terminal.getJSONObject("profile_cleanup"),p=cleanup.getJSONObject("normal_cleanup_phase");
  JSONObject fail=terminal.getJSONObject("profile_cleanup_diagnostics").getJSONObject("first_failure");
  long start=fail.getLong("cleanup_started_elapsed_ms"),when=fail.getLong("observed_elapsed_ms");
  realAge=when-p.getLong("last_sample_started_elapsed_ms");
  yes("TASK_RETIRE".equals(fail.getString("phase"))&&"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE".equals(fail.getString("code")),"actual phase and refusal retained");
  yes(realAge==1651&&p.getLong("maximum_census_to_effect_age_ms")==1500,"actual stale sample age and unchanged bound");
  yes(!p.has("read_diagnostics")&&!p.has("detached_recent_effect_attempted"),
       "original missing read/effect fields remain unknown, never interpreted as false");
  yes(p.getLong("bounded_convergence_deadline_elapsed_ms")-start==5000
    &&p.getLong("bounded_convergence_deadline_elapsed_ms")-when==2477,"total bound had remaining time");
  yes(p.getLong("leaf_effect_returned_elapsed_ms")==p.getLong("last_sample_started_elapsed_ms")
    &&p.getLong("root_effect_entered_elapsed_ms")==-1&&p.getLong("display_effect_entered_elapsed_ms")==-1,"leaf returned before stale sample, root/display unattempted");
 }
 static void failure(String name,Rig r,String expected)throws Exception{
  Exception e=reject(r::retire);yes(expected==null||expected.equals(e.getMessage()),expected+" got "+e);
  yes(!r.owner.cleanupKnown()&&r.removes<=1&&r.deletes<=1,"refusal preserves failed proof and no effect replay");
  cases.add(r.report(name,e.getMessage()));
 }
 public static void main(String[] args)throws Exception{
  boolean candidate="candidate".equals(args[0]);actual(args[1]);
  {
   Rig r=new Rig(true,false,7000);r.latency=realAge;
   if(candidate){
    r.retire();yes(r.owner.cleanupKnown()&&r.removes==1&&r.deletes==1&&!r.f.root&&!r.f.app&&!r.f.recentsApp,"fresh replacement completes original resources once");
    yes(r.stalls==1&&r.pauses==1&&r.snapshots>=4&&r.recentReads>=4,"entire source graph reread once after discard");
    Map<?,?> diagnostic=(Map<?,?>)r.phase.evidence().get("read_diagnostics");
    yes("hepta.normal-cleanup-read-diagnostics.v1".equals(diagnostic.get("schema"))
      &&Integer.valueOf(1).equals(diagnostic.get("complete_read_replacement_count"))
      &&Boolean.FALSE.equals(diagnostic.get("discarded_sample_accepted"))
      &&Boolean.FALSE.equals(diagnostic.get("diagnostics_grant_authority")),"read diagnostic has no serialized authority");
    Map<?,?> rejected=(Map<?,?>)diagnostic.get("first_stale_read");
    yes(Long.valueOf(realAge).equals(rejected.get("sample_age_ms"))
      &&Boolean.FALSE.equals(rejected.get("root_delete_attempted"))
      &&Boolean.FALSE.equals(rejected.get("detached_recent_permit_created"))
      &&Boolean.FALSE.equals(rejected.get("detached_recent_effect_attempted"))
      &&Boolean.TRUE.equals(rejected.get("leaf_call_return_observed")),"exact original effect state recorded at typed rejection");
    boolean sawSlowRoot=false;for(Object row:(List<?>)rejected.get("completed_reads")){
     Map<?,?> read=(Map<?,?>)row;
     if("OWNED_ROOTS".equals(read.get("stage"))&&((Number)read.get("returned_elapsed_ms")).longValue()
       -((Number)read.get("entered_elapsed_ms")).longValue()==realAge)sawSlowRoot=true;
    }
    yes(sawSlowRoot&&((List<?>)rejected.get("source_locations")).size()>0,"bounded new diagnostics locate authored slow Binder read and refusal call");
    yes(r.phase.convergenceDeadline==r.started+5000&&r.phase.originalDeadline==r.started+1400&&r.now()<r.phase.convergenceDeadline,"fixed original deadlines unchanged");
    if(args.length>2)Files.write(Paths.get(args[2]),new JSONObject(r.owner.cleanupEvidence()).toString().getBytes(StandardCharsets.UTF_8));
    cases.add(r.report("General one 1651ms read discarded, one complete fresh replacement permits exact root retirement",null));
   }else{
    failure("actual246 same returned-leaf stale interval fails before root",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.removes==1&&r.deletes==0&&r.stalls==1&&r.pauses==0,"baseline cannot replace old sample");
   }
  }
  if(candidate){
   {
    Rig r=new Rig(false,true,7000);failure("old API retains original 3s and no new read replacement",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.phase.convergenceDeadline==r.started+3000&&r.pauses==0&&r.deletes==0,"legacy unchanged");
   }
   {
    Rig r=new Rig(false,false,7000);failure("explicit non General phase has no new retry",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.pauses==0&&r.deletes==0,"non General unchanged");
   }
   {
    Rig r=new Rig(true,false,7000);r.alwaysStale=true;
    failure("second stale complete read remains refused",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.stalls==2&&r.pauses==1&&r.deletes==0,"one replacement ceiling, no third read or root effect");
   }
   {
    Rig r=new Rig(true,false,7000);r.initialStale=true;
    failure("initial late sample cannot use returned-leaf replacement",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.removes==0&&r.deletes==0&&r.pauses==0,"initial 1400ms leaf guard unchanged");
   }
   {
    Rig r=new Rig(true,false,7000);r.latency=5000;
    failure("fixed total deadline is never renewed",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.pauses==0&&r.deletes==0,"expired total has no replacement");
   }
   {
    Rig r=new Rig(true,false,1800);
    failure("shorter original request bounds the replacement",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.phase.convergenceDeadline==r.started+1650&&r.pauses==0&&r.deletes==0,"original request margin unchanged");
   }
   {
    Rig r=new Rig(true,false,7000);r.cancelOnStall=true;
    failure("retired normal admission cannot reopen for read retry",r,"PROFILE_NORMAL_CLEANUP_RETIRED");
    yes(r.pauses==0&&r.deletes==0,"cancellation monotonic");
   }
   {
    Rig r=new Rig(true,false,7000);r.plainCode=true;
    failure("matching error string without private marker never retries",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.pauses==0&&r.deletes==0,"no message based retry");
   }
   {
    Rig r=new Rig(true,false,7000);r.backward=true;r.stall=false;
    failure("backward time never creates stale-read permission",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.pauses==0&&r.deletes==0,"clock rollback refused");
   }
   {
    Rig r=new Rig(true,false,7000);r.foreignOnPause=true;
    failure("new foreign task in replacement remains refused",r,null);
    yes(r.pauses==1&&r.deletes==0,"full replacement membership checks remain");
   }
   {
    Rig r=new Rig(true,false,7000);r.uidOnPause=true;
    failure("PM installation changes in replacement remain refused",r,"PROFILE_INSTALLATION_IDENTITY_CHANGED");
    yes(r.pauses==1&&r.deletes==0,"full installation recheck remains");
   }
   {
    Rig r=new Rig(true,false,7000);r.binderOnPause=true;
    failure("original root Binder changes in replacement remain refused",r,null);
    yes(r.pauses==1&&r.deletes==0,"original live root retained");
   }
   {
    Rig r=new Rig(true,false,7000);r.stall=false;r.rootCallbackDelay=1500;
    failure("root effect callback becoming stale cannot be replayed",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.removes==1&&r.deletes==0&&r.pauses==0,"monotonic root attempt blocks retry");
   }
   {
    Rig r=new Rig(true,false,7000);r.stall=false;r.rootReturnDelay=1500;
    failure("late returned root effect cannot be replayed",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.removes==1&&r.deletes==1&&r.pauses==0,"accepted root effect remains exactly once");
   }
   {
    Rig r=new Rig(true,false,7000);r.stall=false;r.leafCallbackDelay=1400;
    failure("late first leaf callback cannot activate a replacement",r,"PROFILE_NORMAL_CLEANUP_CENSUS_STALE_OR_DEADLINE");
    yes(r.removes==0&&r.deletes==0&&r.pauses==0,"leaf effect entry deadline remains original");
   }
  }
  Map<String,Object> origins=new LinkedHashMap<String,Object>();
  for(Class<?> c:new Class<?>[]{ProfileOwnedTask.class,ProfileOwnedTask.CleanupPhase.class,PublicProfileRecentHistory.class,ProfileTaskPolicy.class})
   origins.put(c.getName(),c.getProtectionDomain().getCodeSource().getLocation().toString());
  System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",checks).put("phone_operations",0)
   .put("fixture_scope","authored synchronous framework reads; saved real trace anchors elapsed stage only, exact slow subcall was not recorded")
   .put("saved_real_trace",args[1]).put("production_origins",origins).toString());
 }
}
