package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Node;
import org.trillionnium.hepta.local.NativeActionSnapshotCheck.Snapshot;

/** Actual complete c228 diagnostic replay. No Service, pixels, input capability
 * or successful task is synthesized. The first failed C did not retain its A/PNG;
 * its recorded failed path and the later complete pair remain distinct facts. */
public final class XiaomiHomeParentActualReplay {
 static final String TASK="c22849f5d3d54dcfab482cc5b8c3d726";
 static final String RAW_SHA="00be3626076d7ca5a3ccad043536fd0bda20faf15ee2f2e01797e4df348be421";
 static final String RESULT_SHA="66ec6944733e99f6f13b02f5955c9a13a66f9089b5546b43e289da691d4d8363";
 static final String BINDING_SHA="704365cab63c74ce02faa54cc3a0880efb2a5ec5d2f5ea86ee23fe9a4a03489f";
 // No observation was published. This marker exists only for the pure value
 // contract and never enters a current Frame, live owner or action.
 static final String HOST_UNPUBLISHED_ID="00000000000000000000000000000164";
 static final List<Map<String,Object>> checks=new ArrayList<Map<String,Object>>();
 static int assertions;
 interface Work{void run()throws Exception;} interface Probe{boolean run()throws Exception;}
 static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
 static void one(String name,String kind,Work w)throws Exception{
  int n=assertions;w.run();Map<String,Object> r=new LinkedHashMap<String,Object>();
  r.put("name",name);r.put("input_kind",kind);r.put("passed",true);r.put("assertions",assertions-n);checks.add(r);
 }
 static void denied(String name,Probe p)throws Exception{
  one(name,"authored counterfactual of actual diagnostic",()->{
   try{yes(!p.run(),"counterfactual unexpectedly qualified");}catch(IllegalArgumentException expected){assertions++;}
  });
 }
 @SuppressWarnings("unchecked")static Map<String,Object> map(Object x){return(Map<String,Object>)x;}
 static String str(Map<String,Object>x,String k){return(String)x.get(k);}
 static long num(Map<String,Object>x,String k){return((Number)x.get(k)).longValue();}
 static Object plain(Object v){
  if(v==JSONObject.NULL)return null;
  if(v instanceof JSONObject){Map<String,Object>x=new TreeMap<String,Object>();for(String k:((JSONObject)v).keySet())x.put(k,plain(((JSONObject)v).get(k)));return x;}
  if(v instanceof JSONArray){List<Object>x=new ArrayList<Object>();for(int i=0;i<((JSONArray)v).length();i++)x.add(plain(((JSONArray)v).get(i)));return x;}
  return v;
 }
 static String sha(byte[]b)throws Exception{StringBuilder x=new StringBuilder();for(byte z:MessageDigest.getInstance("SHA-256").digest(b))x.append(String.format("%02x",z&255));return x.toString();}
 static Map<String,Object> read(Path p,String pin)throws Exception{
  byte[]b=Files.readAllBytes(p);yes(sha(b).equals(pin),"exact original bytes: "+p.getFileName());
  return map(plain(new JSONObject(new String(b,StandardCharsets.UTF_8))));
 }
 static Snapshot snapshot(Map<String,Object>raw,String installed)throws Exception{
  Map<String,Object>id=map(raw.get("identity")),r=map(raw.get("read")),e=new TreeMap<String,Object>(id);
  yes(Boolean.TRUE.equals(raw.get("native_nodes_complete"))&&Boolean.FALSE.equals(r.get("truncated")),"complete actual diagnostic");
  e.put("installed_set_sha256",installed);e.put("origin_observation_id",HOST_UNPUBLISHED_ID);
  e.put("window_metadata_sha256",raw.get("window_metadata_sha256"));
  Method fp=NativeXiaomiSearchInputObservation.class.getDeclaredMethod("axFingerprint",Object.class);fp.setAccessible(true);
  e.put("reported_windows_sha256",fp.invoke(null,r.get("reported_windows")));
  e.put("reported_windows_complete",r.get("reported_windows_complete"));e.put("ime_visibility",r.get("ime_visibility"));
  e.put("captured_elapsed_ms",r.get("read_completed_elapsed_ms"));e.put("full_native_complete",r.get("native_observation_complete"));
  e.put("visited",r.get("visited_nodes"));e.put("pending",r.get("pending_nodes_at_stop"));
  e.put("node_omissions",r.get("nodes_omitted_by_node_limit"));e.put("text_omissions",r.get("nodes_omitted_by_text_limit"));
  e.put("child_omissions",r.get("child_slots_omitted_by_traversal_limit"));
  List<Node>nodes=new ArrayList<Node>();for(Object x:(List<?>)raw.get("native_nodes"))nodes.add(new Node(map(x)));
  Snapshot s=new Snapshot(e,nodes);
  for(String k:id.keySet())yes(Objects.equals(s.env.get(k),id.get(k)),"actual identity preserved: "+k);
  for(Object x:(List<?>)raw.get("native_nodes")){Map<String,Object>n=map(x);yes(s.node(str(n,"path")).v.equals(n),"actual full node unchanged");}
  return s;
 }
 static Snapshot changed(Snapshot source,String path,String key,Object value){
  List<Node>nodes=new ArrayList<Node>();for(Node n:source.nodes.values()){
   Map<String,Object>m=new TreeMap<String,Object>(n.v);if(n.path.equals(path))m.put(key,value);nodes.add(new Node(m));
  }return new Snapshot(source.env,nodes);
 }
 static Snapshot removed(Snapshot source,String path){
  List<Node>nodes=new ArrayList<Node>();for(Node n:source.nodes.values())if(!n.path.equals(path))nodes.add(n);
  Map<String,Object>e=new TreeMap<String,Object>(source.env);e.put("visited",nodes.size());return new Snapshot(e,nodes);
 }
 static Snapshot changedEnvelope(Snapshot source,String key,Object value){
  Map<String,Object>e=new TreeMap<String,Object>(source.env);e.put(key,value);return new Snapshot(e,new ArrayList<Node>(source.nodes.values()));
 }
 static boolean eligible(Snapshot s,String path){return NativeActionSnapshotCheck.historicalHomeImageLeafRead(s,path);}
 public static void main(String[]args)throws Exception{
  if(args.length!=3)throw new IllegalArgumentException("mode fixture output");
  final boolean candidate="candidate".equals(args[0]);yes(candidate||"baseline".equals(args[0]),"exact mode");
  Path input=Paths.get(args[1]),output=Paths.get(args[2]);
  Map<String,Object>raw=read(input.resolve("failed-native-census.json"),RAW_SHA);
  Map<String,Object>result=read(input.resolve("result.json"),RESULT_SHA);
  Map<String,Object>binding=read(input.resolve("native-app-binding.json"),BINDING_SHA);
  yes(TASK.equals(raw.get("task_id"))&&TASK.equals(result.get("task_id"))&&TASK.equals(binding.get("task_id")),"same actual task");
  Map<String,Object>target=map(binding.get("profile_target")),id=map(map(raw.get("before")).get("identity"));
  yes(target.get("target_identity_sha256").equals(id.get("profile_target_sha256")),"actual installed profile identity");
  yes(target.get("full_uid").equals(id.get("profile_full_uid"))&&target.get("package").equals(id.get("package")),"same actual UID/package");
  yes(binding.get("owner_sha256").equals(id.get("owner_sha256"))&&binding.get("authorization_sha256").equals(id.get("authorization_sha256")),"same actual owner/authorization");
  String installed=str(target,"apk_set_sha256");
  yes(installed.equals(map(binding.get("installed_app")).get("apk_set_sha256")),"same actual installed set");
  final Snapshot first=snapshot(map(raw.get("before")),installed),second=snapshot(map(raw.get("after")),installed);
  yes(first.nodes.size()==77&&second.nodes.size()==77,"all 77 raw nodes per actual snapshot");
  List<Map<String,Object>>saved=new ArrayList<Map<String,Object>>();
  for(Object x:(List<?>)raw.get("native_graph_stale_reads"))if("saved_graph".equals(map(x).get("phase")))saved.add(map(x));
  yes(saved.size()==1,"one actual saved-C stale");Map<String,Object>stale=saved.get(0);
  yes("child_refresh_unavailable".equals(stale.get("cause"))&&Boolean.TRUE.equals(stale.get("typed_child_unavailable")),"actual typed failure");
  final String failed=str(stale,"node_path"),row="0/0/1/1/0",leaf=failed+"/0";
  yes((row+"/0").equals(failed),"actual failed path is parent card, not its leaf");
  Map<String,Object>rejection=map(raw.get("selected_pair_xiaomi_home_rejection"));
  yes("owner_or_graph_unavailable".equals(rejection.get("reason"))&&"inputs_not_constructed".equals(rejection.get("comparison_inputs_status")),"actual retained later pair stopped before comparator");
  yes("failed".equals(result.get("status"))&&num(result,"steps")==0&&Boolean.TRUE.equals(result.get("cleanup_known")),"actual task remains failed-clean/zero-step");
  yes(Boolean.FALSE.equals(map(result.get("model_session")).get("process_started")),"no actual model started");
  one("actual complete pair already qualifies original HOME image-row comparison","actual retained pair",()->{
   Map<String,Object>p=NativeXiaomiSearchInputObservation.compareHome(first,second);
   yes(((List<?>)p.get("changed_paths")).size()==8,"exact eight changed card/image nodes");
   yes(map(p.get("validated_non_target_image_carousel_rows")).keySet().equals(Collections.singleton(row)),"one complete original row");
   for(String k:Arrays.asList("grants_action_authority","business_completion_verified","query_or_price_verified","image_carousel_click_authorized","published_pair_is_current_tree_claimed"))
    yes(Boolean.FALSE.equals(p.get(k)),"pure classifier grants nothing: "+k);
   yes(Boolean.TRUE.equals(p.get("full_census_compared"))&&Boolean.TRUE.equals(p.get("all_other_nodes_exact")),"all other nodes exact");
  });
  one("actual failed parent: baseline refuses; candidate only permits read discard","actual path and later complete pair",()->{
   yes(eligible(first,failed)==candidate,"first actual parent");yes(eligible(second,failed)==candidate,"second actual parent");
   yes("android.widget.FrameLayout".equals(first.node(failed).cls)&&first.node(failed).children==1,"real single-child card");
   yes("android.widget.ImageView".equals(first.node(leaf).cls)&&first.node(leaf).children==0,"real unique image leaf");
  });
  one("original visible leaf eligibility unchanged","actual pair",()->{yes(eligible(first,leaf)&&eligible(second,leaf),"known leaf remains eligible");});
  one("all actual slots bounded to visible complete card/leaf pairs","actual pair",()->{
   for(Snapshot s:Arrays.asList(first,second))for(int i=0;i<4;i++){
    String card=row+"/"+i;boolean visible=s.node(card).visible()&&s.node(card+"/0").visible();
    yes(eligible(s,card)==(candidate&&visible),"exact complete visible slot "+card);
   }
  });
  one("ancestors, search targets, extra slot and unknown descendants refused","actual graph, authored wrong failed paths",()->{
   Map<String,Object>roles=NativeActionSnapshotCheck.searchPlanningRoleFacts(first);
   for(String p:Arrays.asList("0","0/0/1/1",row,row+"/4",leaf+"/0",str(roles,"target_path"),str(roles,"icon_path")))
    yes(!eligible(first,p),"wrong path refused: "+p);
  });
  denied("missing child remains incomplete",()->eligible(removed(first,leaf),failed));
  denied("parent extra child count rejected",()->eligible(changed(first,failed,"children",2),failed));
  denied("parent class changed rejected",()->eligible(changed(first,failed,"class","android.view.ViewGroup"),failed));
  denied("parent resource changed rejected",()->eligible(changed(first,failed,"view_id","com.xiaomi.shop:id/foreign"),failed));
  denied("parent click capability changed rejected",()->eligible(changed(first,failed,"clickable",false),failed));
  denied("parent text changed rejected",()->eligible(changed(first,failed,"text","different semantic role"),failed));
  denied("parent selected state changed rejected",()->eligible(changed(first,failed,"selected",true),failed));
  denied("parent reference missing rejected",()->eligible(changed(first,failed,"ref_signature_sha256",null),failed));
  denied("parent hidden rejected",()->eligible(changed(first,failed,"visible",false),failed));
  denied("parent vertical geometry changed rejected",()->{
   List<Integer>b=new ArrayList<Integer>(first.node(failed).bounds);b.set(1,b.get(1)+1);
   return eligible(changed(first,failed,"bounds",b),failed);
  });
  denied("child capability changed rejected",()->eligible(changed(first,leaf,"clickable",true),failed));
  denied("child description changed rejected",()->eligible(changed(first,leaf,"description","not an image"),failed));
  denied("child exact full reference changed rejected",()->eligible(changed(first,leaf,"ref_signature_sha256","0000000000000000000000000000000000000000000000000000000000000000"),failed));
  denied("child hidden rejected",()->eligible(changed(first,leaf,"visible",false),failed));
  denied("other card in complete family changed rejected",()->eligible(changed(first,row+"/1","text","foreign semantic role"),failed));
  denied("partial native census rejected",()->eligible(changedEnvelope(first,"full_native_complete",false),failed));
  denied("unknown IME rejected",()->eligible(changedEnvelope(first,"ime_visibility","unknown"),failed));
  denied("foreign node window rejected",()->eligible(changed(first,leaf,"window_id",((Number)first.node(leaf).v.get("window_id")).intValue()+1),failed));
  Map<String,Object>report=new LinkedHashMap<String,Object>();
  report.put("schema","hepta.xiaomi164-home-parent-actual-replay.v1");report.put("passed",true);report.put("mode",args[0]);
  report.put("cases",checks.size());report.put("assertions",assertions);report.put("checks",checks);report.put("task_id",TASK);
  report.put("actual_failed_path",failed);report.put("actual_before_snapshot_sha256",first.sha);report.put("actual_after_snapshot_sha256",second.sha);
  report.put("raw_native_node_values_modified",false);report.put("all_77_nodes_per_actual_snapshot",true);
  report.put("unpublished_observation_id_is_host_only_marker",true);
  report.put("first_failed_C_original_A_and_PNG_unavailable",true);report.put("first_runtime_recheck_eligibility_not_fully_recorded",true);
  report.put("actual_first_C_original_reconstructed",false);report.put("live_window_recheck_executed",false);
  report.put("typed_private_recheck_or_input_capability_constructed",false);report.put("observation_published",false);
  report.put("Android_service_lifecycle_executed",false);report.put("model_inference",false);report.put("business_success",false);report.put("phone_operations",0);
  Files.write(output,(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
 }
}
