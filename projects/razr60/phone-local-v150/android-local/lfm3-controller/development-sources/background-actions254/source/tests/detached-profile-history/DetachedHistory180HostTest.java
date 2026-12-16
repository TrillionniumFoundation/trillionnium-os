package org.trillionnium.hepta.background;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
/** Actual dump bytes are immutable. All constructed Binder/JSON structures and
 * mutations are HOST fixtures, never phone observations or cleanup receipts. */
public final class DetachedHistory180HostTest {
 interface Work {void run() throws Exception;}
 static final List<String> cases=new ArrayList<String>(),failures=new ArrayList<String>();static int checks;
 static void yes(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 static void one(String n,Work w)throws Exception{try{w.run();cases.add(n);System.out.println("PASS "+n);}catch(Throwable e){failures.add(n+": "+e);e.printStackTrace();System.out.println("FAIL "+n+": "+e);}}
 static void reject(String n,String code,Work w)throws Exception{one(n,()->{try{w.run();}catch(Exception e){yes(code.equals(e.getMessage()),n+": expected "+code+", got "+e);return;}throw new AssertionError(n+": accepted");});}
 static String read(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
 static String hash(char c){char[] x=new char[64];Arrays.fill(x,c);return new String(x);}
 static ProfileTarget target(String pkg,int uid){return new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),uid,pkg,ProfileTarget.CTRIP.equals(pkg)?"ctrip.android.view/ctrip.business.splash.CtripSplashActivity":pkg+"/"+pkg+".SyntheticEntry",1779,Collections.singletonMap("base",hash('a')),Collections.singleton(hash('b')));}
 static ProfileTaskPolicy.Snapshot live(int... ids)throws Exception{
  List<ProfileTaskPolicy.Root> roots=new ArrayList<ProfileTaskPolicy.Root>();
  for(int id:ids)roots.add(new ProfileTaskPolicy.Root(id,0,0,0,false,null,null,new int[0],new int[0],new String[0],new int[0][]));
  return new ProfileTaskPolicy.Snapshot(roots);
 }
 static String rowChange(String raw,String from,String to){int a=raw.indexOf("  * Recent #2:"),b=raw.indexOf("  * Recent #3:",a);
  yes(a>=0&&b>a,"candidate range");String row=raw.substring(a,b);yes(row.indexOf(from)>=0&&row.indexOf(from)==row.lastIndexOf(from),"unique mutation "+from);return raw.substring(0,a)+row.replace(from,to)+raw.substring(b);}
 static PublicOwnGroupPhysicalFence.RecentCensus provisional(String r){return PublicOwnGroupPhysicalFence.inspectHistoryCandidates(r);}
 static JSONObject sample(JSONObject recents,Collection<Integer> ids)throws Exception{return new JSONObject().put("host_fixture",true).put("recents",recents).put("live",new JSONObject().put("complete",true).put("root_count",ids.size()).put("leaf_count",0).put("snapshot_sha256",hash('c')).put("target_user_id",10).put("target_task_ids",new JSONArray()).put("all_task_ids",new JSONArray(new TreeSet<Integer>(ids))));}
 static JSONObject evidence(String raw,ProfileTarget t,ProfileTaskPolicy.Snapshot s)throws Exception{return new JSONObject(PublicProfileRecentHistory.currentAbsence(raw,t,s,100,1500,()->100L).evidence());}
 static PublicProfileRecentHistory.HistoryContext ctx(JSONObject s,ProfileTarget t)throws Exception{return PublicProfileRecentHistory.recordedContext(s,t);}
 static void verify(JSONObject s,ProfileTarget t)throws Exception{PublicProfileRecentHistory.HistoryContext c=ctx(s,t);JSONObject e=s.getJSONObject("recents");PublicProfileRecentHistory.requireSameEvidence(e,e,t,0,c,c);}
 static String replaceId(String s,int a,int b){return s.replaceAll("(?<![0-9])"+a+"(?![0-9])",String.valueOf(b));}
 public static void main(String[] args)throws Exception{
  yes(args.length==2,"fixture directory and result path");Path dir=Paths.get(args[0]),out=Paths.get(args[1]);
  final String raw=read(dir.resolve("before-tap-recents.txt")),after=read(dir.resolve("after-tap-recents.txt")),activities=read(dir.resolve("before-tap-activities.txt")),windows=read(dir.resolve("before-tap-windows.txt"));
  yes(ProfileIdentity.sha(raw).equals("9c027ee063693c9a4d87e760aa879842d689def685e5fca36aa137384ebc69f4"),"exact before raw");
  yes(ProfileIdentity.sha(after).equals("04a7abea0d74d17ebfbd9d1c565490ee3f336d7a7f16d2d06a3c39e7e3a96054"),"exact after raw");
  yes(ProfileIdentity.sha(activities).equals("68275990c4a90952dbb052188628768c2e3687efc8ab6a0171f8f470ed880247"),"exact activities");
  yes(ProfileIdentity.sha(windows).equals("ea769d8700d386cc3562e1b5fc3f6908cda3232e1583218842db91aebcd8b79f"),"exact windows");
  final ProfileTarget xiaomi=target("com.xiaomi.shop",1010777),ctrip=target(ProfileTarget.CTRIP,1010367);
  final Set<Integer> observed=PublicOwnGroupPhysicalFence.currentActivityTaskIds(activities,provisional(raw),xiaomi);final ProfileTaskPolicy.Snapshot synthetic=live(1);
  reject("legacy_before_strict","PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicOwnGroupPhysicalFence.inspectRecents(raw));
  reject("legacy_after_strict","PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicOwnGroupPhysicalFence.inspectRecents(after));
  one("closed_candidates_retain_all_original_history",()->{PublicOwnGroupPhysicalFence.RecentCensus c=provisional(raw);
   yes(c.records.size()==7&&c.hiddenLabels.size()==3&&c.allIds.size()==10,"full membership");yes(c.historyCandidateIds().equals(new LinkedHashSet<Integer>(Arrays.asList(1000068,1000067))),"two candidates");yes(c.rawSha256.equals(ProfileIdentity.sha(raw)),"raw unchanged");yes(c.historyExcept(Collections.<Integer>emptySet()).contains("1000068"),"protected history retained");yes(!c.unrelatedPhysicalIds(Collections.<Integer>emptySet(),xiaomi).contains(1000068),"no live exemption");});
  one("complete_tree_keeps_virtual_main_and_cover_tasks",()->{yes(observed.contains(2906)&&observed.contains(2518)&&observed.contains(2517),"all displays");provisional(raw).requireHistoryCandidatesDetached(observed);provisional(after).requireHistoryCandidatesDetached(observed);});
  reject("no_current_membership","PHYSICAL_HISTORY_CURRENT_CENSUS_REQUIRED",()->provisional(raw).requireHistoryCandidatesDetached(null));
  for(int id:new int[]{1000068,1000067})reject("candidate_attached_"+id,"PHYSICAL_HISTORY_CANDIDATE_ATTACHED",()->{Set<Integer> ids=new LinkedHashSet<Integer>(observed);ids.add(id);provisional(raw).requireHistoryCandidatesDetached(ids);});
  String[][] bad={
   {"root","rootTaskId=1000068","rootTaskId=1000069","PHYSICAL_HISTORY_CANDIDATE_IDENTITY"},
   {"flags","flg=0x18000000","flg=0x10000000","PHYSICAL_HISTORY_CANDIDATE_IDENTITY"},
   {"activity_package","mActivityComponent=ctrip.android.view/ctrip.business.splash.CtripSplashActivity","mActivityComponent=com.example.other/com.example.other.Entry","PHYSICAL_HISTORY_CANDIDATE_IDENTITY"},
   {"affinity","    affinity=1010367:ctrip.android.view","    affinity=1010367:com.example.other","PHYSICAL_HISTORY_CANDIDATE_AFFINITY"},
   {"persistable","isPersistable=true activityType=1","isPersistable=false activityType=1","PHYSICAL_HISTORY_CANDIDATE_NOT_DETACHED"},
   {"pip","hasChildPipActivity=false","hasChildPipActivity=true","PHYSICAL_HISTORY_CANDIDATE_NOT_DETACHED"},
   {"perceptible","isPerceptible=false","isPerceptible=true","PHYSICAL_HISTORY_CANDIDATE_NOT_DETACHED"},
   {"root_process","    Activities=[]","    mRootProcess=ProcessRecord{abc 999:ctrip.android.view/u10a367}\n    Activities=[]","PHYSICAL_HISTORY_CANDIDATE_NOT_DETACHED"},
   {"missing_age","    lastActiveTime=2211293312 (inactive for 29123s)\n","","PUBLIC_HISTORY_LAST_ACTIVE"}};
  for(String[] b:bad)reject("closed_shape_"+b[0],b[3],()->provisional(rowChange(raw,b[1],b[2])));
  reject("live_activity_refused","PHYSICAL_HISTORY_CANDIDATE_IDENTITY",()->provisional(rowChange(raw,"Activities=[]","Activities=[ActivityRecord{abc u10 ctrip.android.view/ctrip.business.splash.CtripSplashActivity t1000068}]")));
  reject("token_reuse_refused","PHYSICAL_HISTORY_CANDIDATE_TOKEN_REUSED",()->provisional(rowChange(raw,"Task{e4f1fb4 #1000068","Task{34afd5d #1000068")).requireHistoryCandidatesDetached(observed));
  one("xiaomi_current_read_retains_ctrip_foreign_history",()->{PublicProfileRecentHistory.Snapshot s=PublicProfileRecentHistory.currentTargetHistory(raw,xiaomi,synthetic,100,1500,()->100L);JSONObject e=new JSONObject(s.evidence());yes(e.getInt("history_record_count")==7,"all history");yes(e.getJSONArray("foreign_dormant_records").length()==3,"Ctrip and system HOME");yes(!e.getBoolean("profile_empty")&&e.getBoolean("target_absent"),"selected absence distinct");yes(new PublicProfileRecentHistory.Baseline(s,100).requiresCurrentRead(),"fresh follow-up required");});
  reject("raw_profile_absence_stays_strict","PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicProfileRecentHistory.absence(raw,xiaomi));
  reject("selected_target_history_not_absence","PUBLIC_HISTORY_TARGET_RECENT_PRESENT",()->evidence(raw,ctrip,synthetic));
  reject("actual_selected_target_live_root_stays_rejected","PROFILE_ALREADY_HAS_ROOT_TASK",()->{ProfileTaskPolicy.Root root=new ProfileTaskPolicy.Root(1000068,283,10,0,false,null,null,new int[0],new int[0],new String[0],new int[0][]);PublicProfileRecentHistory.currentContext(raw,ctrip,new ProfileTaskPolicy.Snapshot(Collections.singletonList(root)));});
  one("all_activity_tree_supports_current_physical_absence",()->{JSONObject e=new JSONObject(PublicProfileRecentHistory.currentPhysicalAbsence(raw,activities,xiaomi,100,1500,()->100L).evidence());yes(e.getString("raw_text").equals(raw)&&e.getInt("history_record_count")==7,"raw complete");});
  for(int id:new int[]{2906,2518})reject("current_physical_checks_all_display_task_"+id,"PHYSICAL_HISTORY_CANDIDATE_ATTACHED",()->{String a=replaceId(activities,id,1000068);yes(PublicOwnGroupPhysicalFence.currentActivityTaskIds(a,provisional(raw),xiaomi).contains(1000068),"HOST derived attached task");PublicProfileRecentHistory.currentPhysicalAbsence(raw,a,xiaomi,100,1500,()->100L);});
  reject("physical_clock_not_renewed","PUBLIC_HISTORY_PHYSICAL_READ_STALE",()->PublicProfileRecentHistory.currentPhysicalAbsence(raw,activities,xiaomi,100,5000,()->1600L));
  one("full_physical_capture_on_untouched_originals",()->{Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> d=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();d.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:4630947043778501779",1,1,0,1224,2992));d.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:4630947043778501780",1,1,2,1080,1272));Map<Integer,String> result=PublicOwnGroupPhysicalFence.capture(activities,windows,raw,d,0);yes(result.size()==2&&ProfileIdentity.hash(result.get(0))&&ProfileIdentity.hash(result.get(1)),"both guards");});
  recordedTests(raw,after,observed,xiaomi,ctrip,synthetic);
  JSONObject result=new JSONObject().put("schema","hepta.detached-history180.host-tests.v1").put("passed",failures.isEmpty()).put("failures",new JSONArray(failures)).put("cases",new JSONArray(cases)).put("case_count",cases.size()).put("checks",checks).put("phone_operations",0).put("structured_sample_and_binder_inputs","HOST fixtures; not phone observations").put("actual_raw_unchanged",true).put("fixture_before_sha256",ProfileIdentity.sha(raw)).put("fixture_after_sha256",ProfileIdentity.sha(after));
  Files.write(out,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());if(!failures.isEmpty())throw new AssertionError("failed cases: "+failures.size());
 }
 static void recordedTests(String raw,String after,Set<Integer> observed,ProfileTarget xiaomi,ProfileTarget ctrip,ProfileTaskPolicy.Snapshot synthetic)throws Exception{
  final JSONObject first=sample(evidence(raw,xiaomi,synthetic),observed),last=sample(evidence(after,xiaomi,synthetic),observed);
  final JSONObject fe=first.getJSONObject("recents"),le=last.getJSONObject("recents");
  final PublicProfileRecentHistory.HistoryContext fc=ctx(first,xiaomi),lc=ctx(last,xiaomi);
  one("recorded_same_sample_reconstructs_raw",()->{verify(first,xiaomi);verify(last,xiaomi);yes(PublicProfileRecentHistory.verifiedRawText(fe,xiaomi,fc).equals(raw),"exact bytes");});
  one("two_samples_preserve_each_context_and_age_checks",()->{PublicProfileRecentHistory.requireSameEvidence(fe,le,xiaomi,5,fc,lc);PublicProfileRecentHistory.requireSameRecoveryEvidence(fe,le,xiaomi,5,fc,lc);});
  reject("before_context_cannot_back_after","PUBLIC_HISTORY_SAMPLE_CONTEXT_REBOUND",()->PublicProfileRecentHistory.requireSameEvidence(fe,le,xiaomi,5,fc,fc));
  reject("after_context_cannot_back_before","PUBLIC_HISTORY_SAMPLE_CONTEXT_REBOUND",()->PublicProfileRecentHistory.requireSameEvidence(fe,le,xiaomi,5,lc,lc));
  reject("wrong_target_context","PUBLIC_HISTORY_SAMPLE_CONTEXT_REBOUND",()->PublicProfileRecentHistory.requireSameEvidence(fe,fe,ctrip,0,fc,fc));
  reject("legacy_consumer_stays_strict","PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicProfileRecentHistory.requireSameEvidence(fe,fe,xiaomi));
  reject("missing_ids_legacy_cannot_prove_detachment","PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->{JSONObject s=new JSONObject(first.toString());s.getJSONObject("live").remove("all_task_ids");yes(ctx(s,xiaomi)==null,"no trusted context");verify(s,xiaomi);});
  for(String side:Arrays.asList("before","after"))reject("candidate_in_"+side+"_live","PHYSICAL_HISTORY_CANDIDATE_ATTACHED",()->{JSONObject a=new JSONObject(first.toString()),b=new JSONObject(last.toString()),c=side.equals("before")?a:b;c.getJSONObject("live").getJSONArray("all_task_ids").put(1000068);c.getJSONObject("live").put("root_count",observed.size()+1);PublicProfileRecentHistory.requireSameEvidence(a.getJSONObject("recents"),b.getJSONObject("recents"),xiaomi,5,ctx(a,xiaomi),ctx(b,xiaomi));});
  reject("context_rejects_later_live_mutation","PUBLIC_HISTORY_SAMPLE_CONTEXT_CHANGED",()->{JSONObject s=new JSONObject(first.toString());PublicProfileRecentHistory.HistoryContext c=ctx(s,xiaomi);s.getJSONObject("live").getJSONArray("all_task_ids").put(1000068);PublicProfileRecentHistory.verifiedRawText(s.getJSONObject("recents"),xiaomi,c);});
  reject("duplicate_ids","PUBLIC_HISTORY_SAMPLE_LIVE_ID",()->{JSONObject s=new JSONObject(first.toString());s.getJSONObject("live").put("leaf_count",1).getJSONArray("all_task_ids").put(1);ctx(s,xiaomi);});
  reject("incomplete_live","PUBLIC_HISTORY_SAMPLE_LIVE_CONTEXT",()->{JSONObject s=new JSONObject(first.toString());s.getJSONObject("live").put("complete",false);ctx(s,xiaomi);});
  reject("count_mismatch","PUBLIC_HISTORY_SAMPLE_LIVE_MEMBERSHIP",()->{JSONObject s=new JSONObject(first.toString());s.getJSONObject("live").put("root_count",observed.size()+1);ctx(s,xiaomi);});
  reject("target_live_remains_rejected","PUBLIC_HISTORY_SAMPLE_LIVE_CONTEXT",()->{JSONObject s=new JSONObject(first.toString());s.getJSONObject("live").getJSONArray("target_task_ids").put(1000068);ctx(s,xiaomi);});
  reject("forged_history_hash_recomputed","PUBLIC_HISTORY_EVIDENCE_DIFFERS",()->{JSONObject s=new JSONObject(first.toString());s.getJSONObject("recents").put("raw_sha256",hash('d'));verify(s,xiaomi);});
  reject("age_reversal","PUBLIC_HISTORY_AGE_REVERSED_OR_JUMPED",()->{JSONObject s=sample(evidence(rowChange(raw,"inactive for 29123s","inactive for 29122s"),xiaomi,synthetic),observed);PublicProfileRecentHistory.requireSameEvidence(fe,s.getJSONObject("recents"),xiaomi,5,fc,ctx(s,xiaomi));});
  reject("age_jump","PUBLIC_HISTORY_AGE_REVERSED_OR_JUMPED",()->{JSONObject s=sample(evidence(rowChange(raw,"inactive for 29123s","inactive for 29199s"),xiaomi,synthetic),observed);PublicProfileRecentHistory.requireSameRecoveryEvidence(fe,s.getJSONObject("recents"),xiaomi,5,fc,ctx(s,xiaomi));});
  reject("stable_body_still_protected","PUBLIC_HISTORY_PROTECTED_CHANGED",()->{JSONObject s=sample(evidence(rowChange(raw,"mNeverRelinquishIdentity=true","mNeverRelinquishIdentity=false"),xiaomi,synthetic),observed);PublicProfileRecentHistory.requireSameRecoveryEvidence(fe,s.getJSONObject("recents"),xiaomi,5,fc,ctx(s,xiaomi));});
 }
}
