package org.trillionnium.hepta.local;
import java.util.*;
import org.json.*;
final class XiaomiInitialCensusHostTest {
 static void check(boolean v,String why){DiagnosticChecks.check(v,why);}
 static ObservationDiagnostics tracker(String pkg){return new ObservationDiagnostics(DiagnosticChecks.TASK,DiagnosticChecks.REQUEST,DiagnosticChecks.OWNER,pkg,DiagnosticChecks.GENERATION,9,1,1000,13000);}
 static DiagnosticGraphHost.Graph graph(String pkg,long start,long end,String text){
  DiagnosticGraphHost.Graph g=DiagnosticGraphHost.fullGraph(3);g.packageName=pkg;
  for(int i=0;i<3;i++)DiagnosticGraphHost.change(g,i,"package",pkg);
  g.profileWindow=new DiagnosticGraphHost.ProfileIdentity(DiagnosticGraphHost.profile(401,"11111111-2222-3333-4444-555555555555"));
  g.readStartedElapsedMs=start;g.readCompletedElapsedMs=end;DiagnosticGraphHost.change(g,2,"text",text);return g;
 }
 static Map<String,Object> mark(long e,long c,long b){Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("events",e);m.put("unknown",0L);m.put("content",c);m.put("boundary",b);return m;}
 static void sample(ObservationDiagnostics d,DiagnosticGraphHost.Graph g,long at){
  d.note(ObservationDiagnostics.Event.SAMPLE_START);d.sampleCensus(DiagnosticGraphHost.fullStamp(g),mark(0,0,0),mark(0,0,0),at,at);
 }
 static JSONObject raw(ObservationDiagnostics d){JSONObject v=new JSONObject(d.privateCensusSnapshot(1800));
  check(v.getInt("additional_node_samples")==0&&v.getInt("additional_screenshots")==0&&!v.getBoolean("changes_deadline"),"no reads or time extension");
  check(!v.getBoolean("grants_publication")&&!v.getBoolean("grants_action_authority")&&!v.getBoolean("business_verified")&&!v.getBoolean("sent_to_model"),"private diagnostic only");return v;}
 static void absent(ObservationDiagnostics d){JSONObject v=raw(d);check(!v.getBoolean("complete_pair_recorded")&&v.getInt("raw_pair_count")==0&&!v.has("before")&&!v.has("after"),"no invented partial pair");}
 public static void main(String[] args)throws Exception{
  DiagnosticChecks.run("xiaomi_last_completed_difference_survives_equal_sample_and_stale_screenshot",()->{
   ObservationDiagnostics d=tracker("com.xiaomi.shop");
   DiagnosticGraphHost.Graph a=graph("com.xiaomi.shop",1010,1100,"BEFORE_VALUE"),b=graph("com.xiaomi.shop",1200,1300,"AFTER_VALUE"),c=graph("com.xiaomi.shop",1500,1600,"AFTER_VALUE");
   sample(d,a,1100);sample(d,b,1300);sample(d,c,1600);
   d.graphStale("screenshot_graph","stale:后台子节点已不可用，需重新观察",true,"0/1",mark(49,0,49),mark(54,5,49),1650);
   absent(d);d.finish("failed",1700);JSONObject v=raw(d);
   check(v.getBoolean("complete_pair_recorded")&&v.getString("status").equals("complete_difference_pair"),"actual changed pair retained");
   check(v.getString("selected_pair_stage").equals("sample_graph")&&v.getLong("selected_pair_compared_elapsed_ms")==1300,"older pair remains explicitly older");
   check(v.getJSONObject("before").getJSONObject("read").getLong("read_completed_elapsed_ms")==1100&&v.getJSONObject("after").getJSONObject("read").getLong("read_completed_elapsed_ms")==1300,"not the failed screenshot endpoint");
   check(v.toString().contains("BEFORE_VALUE")&&v.toString().contains("AFTER_VALUE"),"complete actual supplied node content");
   JSONObject fail=v.getJSONArray("native_graph_stale_reads").getJSONObject(0);
   check(fail.getString("phase").equals("screenshot_graph")&&fail.getString("cause").equals("child_refresh_unavailable")&&!fail.getBoolean("complete_graph_returned"),"real exception remains incomplete");
   check(fail.getJSONObject("failure_watermark").getLong("content")==5&&fail.getLong("observed_elapsed_ms")==1650,"original typed endpoint preserved");
   String frozen=v.toString();a.nativeActionNodes.clear();b.nativeActionNodes.clear();c.nativeActionNodes.clear();check(frozen.equals(raw(d).toString()),"no aliases");
   check(!new JSONObject(d.snapshot(1800)).toString().contains("BEFORE_VALUE"),"private raw does not leak into summary");
  });
  DiagnosticChecks.run("complete_screenshot_difference_keeps_its_actual_stage",()->{
   ObservationDiagnostics d=tracker("com.xiaomi.shop");DiagnosticGraphHost.Graph a=graph("com.xiaomi.shop",1010,1100,"SAMPLE_A"),b=graph("com.xiaomi.shop",1200,1300,"SAMPLE_B"),c=graph("com.xiaomi.shop",1500,1600,"SCREENSHOT_C");
   sample(d,a,1100);sample(d,b,1300);d.fullGraphChange("screenshot_graph",DiagnosticGraphHost.fullStamp(b),DiagnosticGraphHost.fullStamp(c),1650);d.finish("failed",1700);
   JSONObject v=raw(d);check(v.getString("selected_pair_stage").equals("screenshot_graph")&&v.toString().contains("SCREENSHOT_C")&&!v.toString().contains("SAMPLE_A"),"latest complete difference stage not relabelled");
  });
  DiagnosticChecks.run("incomplete_screenshot_without_two_completed_samples_has_no_pair",()->{
   ObservationDiagnostics d=tracker("com.xiaomi.shop");sample(d,graph("com.xiaomi.shop",1010,1100,"ONE"),1100);
   d.graphStale("screenshot_graph","stale:profile 同任务窗口在完整读取中换代",false,null,mark(1,0,1),mark(2,0,2),1200);
   d.finish("failed",1300);absent(d);check(raw(d).getJSONArray("native_graph_stale_reads").getJSONObject(0).getString("cause").equals("profile_window_changed_during_read"),"no guess from content hashes");
  });
  for(final String mode:Arrays.asList("task","owner","generation","display","window","uid","token","leaf","selection","authorization","goal","profile","clock","deadline","incomplete")){
   DiagnosticChecks.run("pair_refuses_"+mode,()->{
    ObservationDiagnostics d=tracker("com.xiaomi.shop");DiagnosticGraphHost.Graph a=graph("com.xiaomi.shop",1010,1100,"A"),b=graph("com.xiaomi.shop",1200,1300,"B");
    if(mode.equals("task"))b.nativeActionTaskId=DiagnosticChecks.repeat('9',32);
    if(mode.equals("owner"))b.backgroundOwnerSha=DiagnosticChecks.repeat('9',64);
    if(mode.equals("generation"))b.backgroundGeneration="99999999-2222-3333-4444-555555555555";
    if(mode.equals("display"))b.displayId=10;
    if(mode.equals("window")){b.windowId=72;for(int i=0;i<3;i++)DiagnosticGraphHost.change(b,i,"window_id",72);}
    if(mode.equals("uid"))b.profileWindow.fields.put("profile_full_uid",1010486);
    if(mode.equals("token"))b.profileWindow.fields.put("profile_task_token_id","99999999-2222-3333-4444-555555555555");
    if(mode.equals("leaf"))b.profileWindow.fields.put("profile_task_id",402);
    if(mode.equals("selection"))b.nativeActionSelectionSha=DiagnosticChecks.repeat('9',64);
    if(mode.equals("authorization"))b.nativeActionAuthorizationSha=DiagnosticChecks.repeat('9',64);
    if(mode.equals("goal"))b.nativeActionGoalSha=DiagnosticChecks.repeat('9',64);
    if(mode.equals("profile"))b.profileWindow=null;
    if(mode.equals("clock"))b.readStartedElapsedMs=1099;
    if(mode.equals("deadline"))b.readCompletedElapsedMs=13000;
    if(mode.equals("incomplete"))b.nativeObservationComplete=false;
    sample(d,a,1100);sample(d,b,mode.equals("deadline")?13000:1300);d.finish("failed",13100);absent(d);
   });
  }
  DiagnosticChecks.run("same_pair_is_only_unpublished_sample_not_stability_proof",()->{
   ObservationDiagnostics d=tracker("com.xiaomi.shop");sample(d,graph("com.xiaomi.shop",1010,1100,"SAME"),1100);sample(d,graph("com.xiaomi.shop",1200,1300,"SAME"),1300);d.finish("failed",1400);
   JSONObject v=raw(d);check(v.getBoolean("complete_pair_recorded")&&v.getString("status").equals("complete_sample_pair_unpublished"),"equal copied pair retained only as samples");
   JSONObject p=v.getJSONObject("selected_pair_sampling");check(!p.getBoolean("published_pair")&&!p.getBoolean("stability_proved")&&!p.getBoolean("events_admitted_for_publication"),"no stable grant");
  });
  DiagnosticChecks.run("published_request_clears_private_raw",()->{
   ObservationDiagnostics d=tracker("com.xiaomi.shop");sample(d,graph("com.xiaomi.shop",1010,1100,"A"),1100);sample(d,graph("com.xiaomi.shop",1200,1300,"B"),1300);d.finish("published",1400);absent(d);
   check(raw(d).getString("status").equals("request_published"),"success raw not exposed");
  });
  DiagnosticChecks.run("whole_pair_value_budget_refuses_without_truncation",()->{
   ObservationDiagnostics d=tracker("com.xiaomi.shop");DiagnosticGraphHost.Graph a=DiagnosticGraphHost.fullGraph(120),b=DiagnosticGraphHost.fullGraph(120);
   a.profileWindow=new DiagnosticGraphHost.ProfileIdentity(DiagnosticGraphHost.profile(401,"11111111-2222-3333-4444-555555555555"));b.profileWindow=new DiagnosticGraphHost.ProfileIdentity(DiagnosticGraphHost.profile(401,"11111111-2222-3333-4444-555555555555"));
   a.readStartedElapsedMs=1010;a.readCompletedElapsedMs=1100;b.readStartedElapsedMs=1200;b.readCompletedElapsedMs=1300;
   for(int i=0;i<120;i++){DiagnosticGraphHost.change(a,i,"label",DiagnosticChecks.repeat('A',1900));DiagnosticGraphHost.change(b,i,"label",DiagnosticChecks.repeat('B',1900));}
   sample(d,a,1100);sample(d,b,1300);d.finish("failed",1400);absent(d);check(raw(d).getBoolean("raw_pair_omitted_for_budget"),"unchanged bound explicit");
  });
  DiagnosticChecks.run("cause_path_limit_and_terminal_freeze",()->{
   ObservationDiagnostics d=tracker("com.xiaomi.shop");for(int i=0;i<7;i++)d.graphStale("screenshot_graph","stale:SECRET_UNCLASSIFIED",false,i==6?DiagnosticChecks.repeat('9',241):"0/1",mark(i,0,i),mark(i+1,0,i+1),1100+i);
   d.finish("failed",1200);JSONObject v=raw(d);check(v.getInt("native_graph_stale_read_limit")==4&&v.getLong("native_graph_stale_read_count")==7&&v.getJSONArray("native_graph_stale_reads").length()==4,"four actual bounded failures");
   JSONObject last=v.getJSONArray("native_graph_stale_reads").getJSONObject(3);check(last.getString("cause").equals("unclassified_stale")&&!last.getBoolean("node_path_recorded")&&!v.toString().contains("SECRET"),"no free text or invented path");
   String old=v.toString();d.graphStale("sample_graph","stale:后台根节点已不可用，需重新观察",false,null,mark(0,0,0),mark(0,0,0),1300);check(old.equals(raw(d).toString()),"terminal immutable");
  });
  DiagnosticChecks.run("ctrip_original_last_two_samples_behavior_unchanged",()->{
   ObservationDiagnostics d=tracker("ctrip.android.view");sample(d,graph("ctrip.android.view",1010,1100,"FIRST"),1100);sample(d,graph("ctrip.android.view",1200,1300,"SECOND"),1300);sample(d,graph("ctrip.android.view",1500,1600,"LAST"),1600);
   d.graphStale("screenshot_graph","stale:后台根节点已不可用，需重新观察",false,null,mark(0,0,0),mark(0,0,0),1650);d.finish("failed",1700);
   JSONObject v=raw(d);check(v.getString("status").equals("complete_sample_pair_unpublished")&&v.toString().contains("SECOND")&&v.toString().contains("LAST")&&!v.toString().contains("FIRST"),"Ctrip latest samples unchanged");
   check(!v.has("native_graph_stale_reads")&&v.getLong("full_graph_change_count")==0,"Ctrip phase and full comparison count unchanged");
  });
  DiagnosticChecks.run("unknown_package_and_wrong_phase_not_diagnostic_admission",()->{
   ObservationDiagnostics d=tracker("foreign.app");sample(d,graph("foreign.app",1010,1100,"A"),1100);sample(d,graph("foreign.app",1200,1300,"B"),1300);d.graphStale("screenshot_graph","stale:后台根节点已不可用，需重新观察",false,null,mark(0,0,0),mark(0,0,0),1400);d.finish("failed",1500);absent(d);check(!raw(d).has("native_graph_stale_reads"),"unknown package closed");
   d=tracker("com.xiaomi.shop");d.graphStale("ax_seal_graph","stale:后台根节点已不可用，需重新观察",false,null,mark(0,0,0),mark(0,0,0),1100);d.finish("failed",1200);check(!raw(d).has("native_graph_stale_reads"),"Xiaomi only sampled/screenshot phases");
  });
  InitialDiagnosticServiceHost.run();
  DiagnosticChecks.finish(args[0]);
 }
}
