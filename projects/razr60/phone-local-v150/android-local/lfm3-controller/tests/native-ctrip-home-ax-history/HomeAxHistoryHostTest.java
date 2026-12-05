package org.trillionnium.hepta.local;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.WindowOwnership;

/** Public self-contained host qualification. All nodes, windows, clocks and
 * authority contexts are synthetic fixture values. No private phone data or
 * production override is needed; actual compiled production classes are tested. */
public final class HomeAxHistoryHostTest {
 static final String GEN="11111111-1111-1111-1111-111111111111";
 static final String PKG="ctrip.android.view";
 static Map<String,Object> rawA,rawB;static ProfileTarget target;static WindowOwnership profile;
 static final List<String> names=new ArrayList<String>();static final Map<String,String> reasons=new LinkedHashMap<String,String>();static int assertions;
 interface Work {void run()throws Exception;}
 static void yes(boolean b){assertions++;if(!b)throw new AssertionError("false assertion");}
 static void test(String n,Work w)throws Exception{if(names.contains(n))throw new AssertionError("duplicate case");try{w.run();names.add(n);}catch(Exception|AssertionError e){throw new AssertionError(n,e);}}
 static void reject(String name,Work w)throws Exception{test(name,()->{try{w.run();}catch(IllegalArgumentException e){assertions++;reasons.put(name,e.getMessage());return;}throw new AssertionError("expected rejection");});}
 static String str(char c,int n){char[] a=new char[n];Arrays.fill(a,c);return new String(a);}
 static String h(char c){return str(c,64);}
 static Map<String,Object> m(){return new TreeMap<String,Object>();}
 @SuppressWarnings("unchecked") static Map<String,Object> obj(Object x){return (Map<String,Object>)x;}
 @SuppressWarnings("unchecked") static List<Object> arr(Object x){return (List<Object>)x;}
 static Map<String,Object> at(Map<String,Object>x,String k){return obj(x.get(k));}
 static Object copy(Object x){if(x instanceof Map){Map<String,Object>o=m();for(Map.Entry<String,Object>e:obj(x).entrySet())o.put(e.getKey(),copy(e.getValue()));return o;}if(x instanceof List){List<Object>o=new ArrayList<Object>();for(Object a:arr(x))o.add(copy(a));return o;}return x;}
 static Map<String,Object> cloneMap(Map<String,Object>x){return obj(copy(x));}
 static Map<String,Object> mark(long content){Map<String,Object>v=m();v.put("events",content);v.put("content",content);v.put("unknown",0L);v.put("boundary",0L);return v;}
 static Map<String,Object> binding(char tree,long captured,long censusClock){
  Map<String,Object>b=m();b.put("task_id",str('a',32));b.put("owner_sha256",h('a'));b.put("execution_target_sha256",h('b'));
  b.put("task_authorization_sha256",h('c'));b.put("actual_selection_sha256",h('d'));b.put("native_goal_sha256",h('e'));
  b.put("observation_id",str('b',32));b.put("package",PKG);b.put("background_generation",GEN);
  b.put("app_tree_sha256",h(tree));b.put("observation_state_sha256",h(tree));
  b.put("display_id",90);b.put("window_id",498);b.put("rotation",0);b.put("width",1224);b.put("height",2992);
  b.put("left",0);b.put("top",0);b.put("right",1224);b.put("bottom",2992);
  b.put("captured_elapsed_ms",captured);b.put("original_census_captured_elapsed_ms",censusClock);
  b.put("profile_window",profile.evidence());b.put("profile_action_identity",NativeAppEvidence.profileActionIdentity(profile));return b;
 }
 static Map<String,Object> census(Map<String,Object>b,Map<String,Object>raw,long start,long end){
  Map<String,Object>c=m(),id=cloneMap(b);
  for(String k:Arrays.asList("observation_id","captured_elapsed_ms","original_census_captured_elapsed_ms","profile_window","profile_action_identity"))id.remove(k);
  c.put("identity",id);c.put("nodes",copy(raw.get("native_nodes")));c.put("reported_windows",copy(at(raw,"read").get("reported_windows")));
  Map<String,Object>w=m();w.put("metadata","SYNTHETIC_HOST_WINDOW_METADATA_NOT_A_PHONE_OBSERVATION");
  for(String k:Arrays.asList("package","window_id","display_id","rotation","width","height","left","top","right","bottom"))w.put(k,b.get(k));
  c.put("window",w);c.put("complete",true);c.put("truncated",false);c.put("visited",arr(raw.get("native_nodes")).size());c.put("retained",arr(raw.get("native_nodes")).size());
  for(String k:Arrays.asList("pending","child_slots_omitted","node_budget_omissions","text_budget_omissions"))c.put(k,0);
  c.put("profile_window",b.get("profile_window"));c.put("profile_owner",b.get("profile_action_identity"));
  c.put("census_captured_elapsed_ms",start+2);c.put("read_started_elapsed_ms",start);c.put("read_completed_elapsed_ms",end);c.put("ime_visibility","hidden");return c;
 }
 static Map<String,Object> history(Map<String,Object>a,Map<String,Object>z,Map<String,Object>b){
  Map<String,Object>v=m();v.put("phase",NativeCtripFlightPage.HOME);v.put("installed_set_sha256",target.apkSetSha256);
  v.put("provider_version_code",target.versionCode);v.put("provider_base_apk_sha256",target.apkHashes.get("base"));
  v.put("comparison",NativeCtripFormObservation.compareHomeAxCensuses(a,z,b,target.apkSetSha256));return v;
 }
 static Map<String,Object> receipt(){
  Map<String,Object>b=binding('f',220,202),a=census(b,rawA,200,210),z=census(binding('1',220,202),rawB,230,240);
  Map<String,Object>r=m();r.put("schema","hepta.native-ax-ctrip-home-history.v1");r.put("kind",ObservationCaptureEvidence.NATIVE_AX_HOME_HISTORY);r.put("binding",b);
  r.put("first",a);r.put("second",z);r.put("home_history",history(a,z,b));r.put("historical_home_planning_only",true);r.put("published_pair_is_current_tree_claimed",false);
  for(String k:Arrays.asList("visual_model","screenshot_present","publication_refreshes_capture_age","grants_action_authority","business_completion_verified"))r.put(k,false);
  r.put("request_started_elapsed_ms",100L);r.put("request_deadline_elapsed_ms",12000L);r.put("sealed_elapsed_ms",250L);r.put("complete_census_endpoint_elapsed_ms",240L);
  r.put("capture_watermark",mark(0));r.put("second_start_watermark",mark(0));r.put("second_completed_watermark",mark(1));r.put("complete_census_endpoint_frozen",true);return r;
 }
 static Map<String,Object> sampledReceipt(){
  Map<String,Object>b=binding('1',920,902),first=census(b,rawB,900,910),last=census(binding('f',920,902),rawA,930,940);
  Map<String,Object>r=receipt();r.put("binding",b);r.put("first",first);r.put("second",last);r.put("home_history",history(first,last,b));
  r.put("sealed_elapsed_ms",950L);r.put("complete_census_endpoint_elapsed_ms",940L);r.put("capture_watermark",mark(1));r.put("second_start_watermark",mark(1));r.put("second_completed_watermark",mark(2));
  Map<String,Object>a=census(binding('f',220,202),rawA,200,210),s=m();
  s.put("schema","hepta.ctrip-home-ax-sampling.v1");s.put("request_id",str('c',32));s.put("observation_id",b.get("observation_id"));
  s.put("first",a);s.put("second",first);s.put("comparison",NativeCtripFormObservation.compareHomeAxCensuses(a,first,b,target.apkSetSha256));
  s.put("request_started_elapsed_ms",100L);s.put("request_deadline_elapsed_ms",12000L);s.put("initial_task_deadline_elapsed_ms",15000L);
  s.put("sample_ordinals",Arrays.asList(1,2));s.put("first_accepted_elapsed_ms",220L);s.put("first_gate_accepted_elapsed_ms",220L);s.put("first_checkpoint_elapsed_ms",215L);
  s.put("second_completed_elapsed_ms",910L);s.put("second_checkpoint_elapsed_ms",915L);s.put("sampling_admitted_elapsed_ms",916L);
  s.put("first_completed_watermark",mark(0));s.put("second_start_watermark",mark(0));s.put("second_completed_watermark",mark(1));
  s.put("sampling_only",true);s.put("historical_events_reclassified",false);s.put("grants_action_authority",false);r.put("home_sampling",s);return r;
 }
 static ObservationCaptureEvidence capture(Map<String,Object>r){byte[]b=ObservationCaptureEvidence.nativeAxHomeHistoryBytes(r);return ObservationCaptureEvidence.fromSealedNativeAxHomeHistory(r,b,ObservationCaptureEvidence.hash(b));}
 static Map<String,Object> publication(ObservationCaptureEvidence c){Map<String,Object>p=cloneMap(c.evidence());p.put("schema",c.metadataSchema());p.put("mode","complete_native_ax_ctrip_home_history");
  p.put("capture_requested_elapsed_ms",220L);p.put("published_elapsed_ms",260L);p.put("publication_event_watermark",mark(1));p.put("events_after_complete_census_admitted",false);
  p.put("post_census_events_use","historical_home_planning_only");p.put("publication_window_matched",true);return p;}
 static Map<String,Object> node(Map<String,Object>c,String path){for(Object n:arr(c.get("nodes")))if(path.equals(obj(n).get("path")))return obj(n);throw new AssertionError("missing path "+path);}
 static String idFor(List<NativeAppEvidence.Node>nodes,String path){for(NativeAppEvidence.Node n:nodes)if(path.equals(n.path))return n.id;throw new AssertionError(path);}
 static List<NativeAppEvidence.Node> projection(Map<String,Object>c){
  List<NativeAppEvidence.Node>o=new ArrayList<NativeAppEvidence.Node>();int i=0;
  for(Object x:arr(c.get("nodes"))){Map<String,Object>n=obj(x);List<Object>b=arr(n.get("bounds"));String label=(String)n.get("label");
   o.add(new NativeAppEvidence.Node("n"+(++i),PKG,(String)n.get("class"),(String)n.get("view_id"),(String)n.get("text"),(String)n.get("description"),
    (String)n.get("path"),(String)n.get("parent_class"),(String)n.get("ref_signature_sha256"),label==null?"":label,
    ((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
    (Boolean)n.get("enabled"),(Boolean)n.get("password"),(Boolean)n.get("clickable"),(Boolean)n.get("editable"),(Boolean)n.get("scrollable"),
    (Boolean)n.get("selected"),(Boolean)n.get("checkable"),(Boolean)n.get("checked"),Collections.<String>emptySet()));
  }return o;
 }
 static NativeAppEvidence.Frame frame(Map<String,Object>r,ObservationCaptureEvidence c){
  Map<String,Object>b=at(r,"binding");return new NativeAppEvidence.Frame((String)b.get("task_id"),(String)b.get("owner_sha256"),(String)b.get("execution_target_sha256"),
   (String)b.get("task_authorization_sha256"),(String)b.get("actual_selection_sha256"),(String)b.get("observation_id"),PKG,GEN,
   (String)b.get("app_tree_sha256"),(String)b.get("observation_state_sha256"),null,h('7'),h('8'),90,498,0,1224,2992,0,0,1224,2992,
   ((Number)b.get("captured_elapsed_ms")).longValue(),false,true,projection(at(r,"first")),1,true,profile,c);
 }
 static NativeAppDomain domain(NativeAppEvidence.Frame f,String phase,String path,String purpose,boolean back,Map<String,Object>result){
  String id=idFor(f.nodes,path);return new NativeAppDomain(f,phase,Collections.singleton(id),Collections.<String,String>emptyMap(),
   Collections.singletonMap(id,purpose),back,Collections.<String,Object>emptyMap(),result,Collections.<String>emptyList());
 }
 public static void main(String[]args)throws Exception{
  if(args.length!=1)throw new IllegalArgumentException("report path required");
  rawA=SyntheticHomeFixture.raw(false);rawB=SyntheticHomeFixture.raw(true);
  target=new ProfileTarget(new ProfileIdentity(10,10L,0,"android.os.usertype.profile.MANAGED"),1012345,
   PKG,PKG+"/ctrip.android.view.HostFixtureActivity",1779L,
   Collections.singletonMap("base","666ce1e8234682c89247d5109c5cfa36451c6e67238ee38a545c2d84c88360fa"),Collections.singleton(h('6')));
  profile=new WindowOwnership(target,GEN,90,498,101,100,"22222222-2222-2222-2222-222222222222","33333333-3333-3333-3333-333333333333",10,10L,target.fullUid,150L,2000L);
  final Map<String,Object>r=receipt();final ObservationCaptureEvidence c=capture(r);
  test("explicit_home_kind_has_no_current_tree_or_action_authority",()->{yes(c.homeHistory()&&c.planningHistory()&&c.nativeText()&&!c.formHistory()&&!c.inputHistory());
   yes(Boolean.FALSE.equals(c.homeHistoryEvidence().get("grants_action_authority")));yes(Boolean.FALSE.equals(c.homeHistoryEvidence().get("business_completion_verified")));
   yes(Boolean.FALSE.equals(c.homeHistoryEvidence().get("search_action_permitted")));yes("0/0/1".equals(c.homeHistoryEvidence().get("home_flight_target_path")));});
  test("actual_canonical_bytes_and_hash_required",()->{byte[]b=ObservationCaptureEvidence.nativeAxHomeHistoryBytes(r);c.requirePersistedBytes(b);yes(c.receiptSha256.equals(ObservationCaptureEvidence.hash(b)));});
  reject("missing_readback_cannot_construct",()->ObservationCaptureEvidence.fromSealedNativeAxHomeHistory(r,null,h('a')));
  reject("modified_readback_rejected",()->{byte[]b=ObservationCaptureEvidence.nativeAxHomeHistoryBytes(r);b[3]^=1;ObservationCaptureEvidence.fromSealedNativeAxHomeHistory(r,b,ObservationCaptureEvidence.hash(b));});
  reject("ordinary_factory_refuses_home_kind",()->ObservationCaptureEvidence.nativeAxBytes(r));
  reject("ordinary_kind_cannot_hide_home_semantics",()->{Map<String,Object>x=cloneMap(r);x.put("kind","native_ax");x.put("schema","hepta.native-ax-capture.v1");at(x,"second").put("nodes",copy(at(x,"first").get("nodes")));at(x,"second").put("identity",copy(at(x,"first").get("identity")));ObservationCaptureEvidence.nativeAxBytes(x);});
  reject("form_factory_refuses_home_kind",()->ObservationCaptureEvidence.nativeAxFormHistoryBytes(r));
  reject("home_cannot_carry_input_history",()->{Map<String,Object>x=cloneMap(r);x.put("input_history",Collections.emptyMap());capture(x);});
  reject("home_cannot_carry_form_history",()->{Map<String,Object>x=cloneMap(r);x.put("form_history",Collections.emptyMap());capture(x);});
  reject("provider_base_hash_changed",()->{Map<String,Object>x=cloneMap(r);at(x,"home_history").put("provider_base_apk_sha256",h('9'));capture(x);});
  reject("provider_version_changed",()->{Map<String,Object>x=cloneMap(r);at(x,"home_history").put("provider_version_code",1780L);capture(x);});
  reject("forged_comparison_rejected",()->{Map<String,Object>x=cloneMap(r);at(at(x,"home_history"),"comparison").put("home_flight_target_path","0/5");capture(x);});
  reject("current_tree_claim_rejected",()->{Map<String,Object>x=cloneMap(r);x.put("published_pair_is_current_tree_claimed",true);capture(x);});
  for(final String path:Arrays.asList("0/5/2","0/6","0/0/1"))reject("changed_control_"+path,()->{Map<String,Object>x=cloneMap(r);node(at(x,"second"),path).put("description","DIFFERENT_HOST_FIXTURE_CONTROL");capture(x);});
  for(final String flag:Arrays.asList("clickable","editable","focused"))reject("hint_gains_"+flag,()->{Map<String,Object>x=cloneMap(r);node(at(x,"second"),"0/5/0").put(flag,true);capture(x);});
  reject("different_generation",()->{Map<String,Object>x=cloneMap(r);at(at(x,"second"),"identity").put("background_generation","99999999-9999-9999-9999-999999999999");capture(x);});
  reject("different_profile_task",()->{Map<String,Object>x=cloneMap(r);at(at(x,"second"),"profile_owner").put("profile_task_id",1000018);capture(x);});
  reject("incomplete_census",()->{Map<String,Object>x=cloneMap(r);at(x,"second").put("pending",1);capture(x);});
  reject("unknown_ime",()->{Map<String,Object>x=cloneMap(r);at(x,"second").put("ime_visibility","unknown");capture(x);});
  reject("physical_display",()->{Map<String,Object>x=cloneMap(r);at(at(x,"second"),"identity").put("display_id",0);capture(x);});
  reject("expired_receipt",()->{Map<String,Object>x=cloneMap(r);x.put("sealed_elapsed_ms",12000L);capture(x);});
  reject("boundary_during_seal",()->{Map<String,Object>x=cloneMap(r);at(x,"second_completed_watermark").put("boundary",1L);capture(x);});
  test("installed_set_and_original_target_are_exact",()->{c.requireHomeHistoryInstallation(target.apkSetSha256);c.requireHomeHistoryTarget("0/0/1");});
  reject("foreign_installation",()->c.requireHomeHistoryInstallation(h('9')));
  for(final String path:Arrays.asList("0/5","0/5/0","0/5/2","0/6","0/0/0"))reject("nonflight_target_"+path,()->c.requireHomeHistoryTarget(path));
  test("publication_retains_history_and_original_clock",()->c.requireHistoricalPublication(publication(c)));
  test("recorded_content_after_endpoint_is_only_history",()->{Map<String,Object>p=publication(c);p.put("publication_event_watermark",mark(2));p.put("events_after_complete_census_admitted",true);c.requireHistoricalPublication(p);});
  reject("publication_boundary_rejected",()->{Map<String,Object>p=publication(c);at(p,"publication_event_watermark").put("boundary",1L);c.requireHistoricalPublication(p);});
  reject("publication_unknown_rejected",()->{Map<String,Object>p=publication(c);at(p,"publication_event_watermark").put("unknown",1L);c.requireHistoricalPublication(p);});
  reject("publication_current_claim_rejected",()->{Map<String,Object>p=publication(c);p.put("published_pair_is_current_tree_claimed",true);c.requireHistoricalPublication(p);});
  reject("publication_window_changed",()->{Map<String,Object>p=publication(c);p.put("publication_window_matched",false);c.requireHistoricalPublication(p);});
  reject("publication_capture_age_not_renewed",()->{Map<String,Object>p=publication(c);p.put("capture_requested_elapsed_ms",260L);c.requireHistoricalPublication(p);});
  reject("publication_deadline_not_renewed",()->{Map<String,Object>p=publication(c);p.put("published_elapsed_ms",12000L);c.requireHistoricalPublication(p);});
  reject("publication_cannot_switch_to_form",()->{Map<String,Object>p=publication(c);p.put("mode","complete_native_ax_form_history");c.requireHistoricalPublication(p);});
  final Map<String,Object>sr=sampledReceipt();
  test("classified_sampling_retains_original_pair_and_new_seal",()->{ObservationCaptureEvidence sc=capture(sr);yes(sc.homeHistoryEvidence().containsKey("sampling_history_sha256"));});
  reject("sampling_cannot_replace_retained_B",()->{Map<String,Object>x=cloneMap(sr);at(at(x,"home_sampling"),"second").put("retained",114);capture(x);});
  reject("sampling_cannot_replay_nonconsecutive_read",()->{Map<String,Object>x=cloneMap(sr);at(x,"home_sampling").put("sample_ordinals",Arrays.asList(1,3));capture(x);});
  reject("sampling_cannot_renew_deadline",()->{Map<String,Object>x=cloneMap(sr);at(x,"home_sampling").put("request_deadline_elapsed_ms",13000L);capture(x);});
  reject("sampling_keeps_original_gate_clock",()->{Map<String,Object>x=cloneMap(sr);at(x,"home_sampling").put("first_gate_accepted_elapsed_ms",221L);capture(x);});
  reject("sampling_boundary_rejected",()->{Map<String,Object>x=cloneMap(sr);at(at(x,"home_sampling"),"second_completed_watermark").put("boundary",1L);capture(x);});
  reject("sampling_prior_events_not_reclassified",()->{Map<String,Object>x=cloneMap(sr);at(x,"home_sampling").put("historical_events_reclassified",true);capture(x);});
  reject("sampling_publication_id_cannot_change",()->{Map<String,Object>x=cloneMap(sr);at(x,"home_sampling").put("observation_id",str('d',32));capture(x);});
  final NativeAppEvidence.Frame f=frame(r,c);
  test("real_frame_and_domain_expose_only_open_flight",()->{NativeAppDomain d=domain(f,NativeCtripFlightPage.HOME,"0/0/1",NativeActionSnapshotCheck.OPEN,false,null);yes(d.clickIds.size()==1&&!d.resultReady&&!d.backAllowed);yes(Boolean.TRUE.equals(d.promptEvidence().get("historical_home_planning_only")));});
  reject("domain_search_button_not_authorized",()->domain(f,NativeCtripFlightPage.HOME,"0/5/2",NativeActionSnapshotCheck.OPEN,false,null));
  reject("domain_search_purpose_not_authorized",()->domain(f,NativeCtripFlightPage.HOME,"0/0/1",NativeActionSnapshotCheck.SEARCH,false,null));
  reject("domain_back_not_authorized",()->domain(f,NativeCtripFlightPage.HOME,"0/0/1",NativeActionSnapshotCheck.OPEN,true,null));
  reject("domain_result_not_authorized",()->domain(f,NativeCtripFlightPage.HOME,"0/0/1",NativeActionSnapshotCheck.OPEN,false,Collections.<String,Object>singletonMap("forged",true)));
  reject("domain_cannot_relabel_home_as_form",()->domain(f,NativeCtripFlightPage.FORM,"0/0/1",NativeActionSnapshotCheck.OPEN,false,null));
  Map<String,Object>report=m();report.put("schema","hepta.ctrip-home-ax-history-host.v1");report.put("all_pass",true);report.put("cases",names.size());report.put("assertions",assertions);report.put("case_names",names);report.put("negative_reasons",reasons);
  report.put("fixture_source","SyntheticHomeFixture.java");report.put("synthetic_nodes_not_modified_by_receipt_adapter",true);report.put("receipt_window_clock_and_authority_context","EXPLICIT_SYNTHETIC_HOST_FIXTURE_NOT_PHONE_OBSERVATION");
  report.put("production_classes_used",true);report.put("production_stubs",false);report.put("phone_contacted",false);report.put("platform_dispatch_executed",false);report.put("business_completion_verified",false);
  Files.write(Paths.get(args[0]),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(report).toString());
 }
}
