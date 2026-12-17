package org.trillionnium.hepta.background;
import java.io.IOException;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import org.json.JSONObject;
/** Actual complete-JAR methods; only the existing Platform/history I/O ports
 * and Android clock are synthetic. No Android/Binder/input/performance claim. */
public final class GeneralLaunchPhase264HostTest {
 interface Work {void run()throws Exception;}
 static final List<Map<String,Object>> results=new ArrayList<Map<String,Object>>();
 static int assertions;static boolean candidate;static Method enter;
 static final String GEN="10000000-0000-4000-8000-000000000001",
 REQ="10000000-0000-4000-8000-000000000002",TASK="10000000000000000000000000000001";
 static final String HASH=repeat('a',64),EMPTY="ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"+
 "mRecentsUid=1000\nmRecentsComponent=fixture/Recents\nmFreezeTaskListReordering=false\n"+
 "mFreezeTaskListReorderingPendingTimeout=false\nmHiddenTasks=[]\n";
 static final long START=1000000,DEADLINE=1009500,LEASE=1300000;
 static final int DISPLAY=631,ROOT=900001,OWNER=10481;
 static String repeat(char c,int n){char[] r=new char[n];Arrays.fill(r,c);return new String(r);}
 static void need(boolean v,String code){assertions++;if(!v)throw new AssertionError(code);}
 static void test(String name,Work run){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);
  try{run.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false);r.put("error",e.getClass().getName());r.put("message",String.valueOf(e.getMessage()));}results.add(r);}
 static void reject(String code,Work run)throws Exception{
  try{run.run();throw new AssertionError("expected "+code);}catch(AssertionError e){throw e;}
  catch(Exception e){need(code==null||code.equals(e.getMessage()),"expected "+code+" got "+e.getMessage());}}
 static void field(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static Object allocate(Class<?> c)throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);
  return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);}
 static Object call(Method m,Object receiver,Object...args)throws Exception{
  try{return m.invoke(receiver,args);}catch(InvocationTargetException e){Throwable c=e.getCause();if(c instanceof Exception)throw(Exception)c;throw(Error)c;}}
 static ProfileInstallation target(boolean explicit,long version){
  ProfileIdentity p=new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED);
  Map<String,String> apks=Collections.singletonMap("base",HASH);Set<String> signs=Collections.singleton(repeat('b',64));
  return explicit?new ExplicitProfileTarget(p,1010383,"com.motorola.cn.calculator",
    "com.motorola.cn.calculator/com.motorola.cn.calculator.Calculator",version,apks,signs)
   :new ProfileTarget(p,1010383,ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/ctrip.android.Main",version,apks,signs);}
 static ProfileTaskPolicy.Activity activity(ProfileInstallation t,int flags){
  return new ProfileTaskPolicy.Activity(t.packageName,t.component,t.fullUid,0,0,flags,0,true,true,true,null,null,"/fixture/base.apk",t.packageName);}
 static BrokerProtocol.Config config(ProfileInstallation t,boolean general)throws Exception{
  long ttl=general?GeneralAppContract.TTL_MS:100000;
  PublicOwnGroupPolicy.Scope s=new PublicOwnGroupPolicy.Scope(TASK,HASH,GEN,OWNER,t,LEASE-ttl,LEASE,1);
  List<String> a=new ArrayList<String>(Arrays.asList("--socket","hepta-bg-"+GEN,"--owner-uid",""+OWNER,"--generation",GEN,
    "--allowed-packages",t.packageName,"--ttl-ms",""+ttl,"--expires-elapsed-ms",""+LEASE,
    t instanceof ExplicitProfileTarget?"--explicit-profile-target-v2":"--profile-target",t.wire(),
    "--public-own-group-scope",s.wire(),"--retained-cleanup-token-sha256",repeat('c',64)));
  if(general){GeneralAppTarget selected=t instanceof ExplicitProfileTarget?
    GeneralAppTarget.additional(new ExplicitProfileChoice(t.profile,t.fullUid,t.packageName,t.component,t.versionCode,"Fixture"),(ExplicitProfileTarget)t):
    GeneralAppTarget.known((ProfileTarget)t);a.add("--general-app-lease-v1");a.add(selected.wire());}
  return BrokerProtocol.Config.parse(a.toArray(new String[0]));}
 static BrokerProtocol.Request request(BrokerProtocol.Config c,String id,String op)throws Exception{
  JSONObject j=new JSONObject().put("version",c.protocolVersion()).put("op",op).put("request_id",id).put("generation",GEN)
   .put("deadline_elapsed_ms",DEADLINE).put("package",c.profileTarget.packageName).put("target_sha256",c.profileTarget.sha256)
   .put("display_scope_sha256",c.publicOwnGroupScope.sha256);
  BrokerProtocol.Request r=BrokerProtocol.Request.parse(j.toString().getBytes(StandardCharsets.UTF_8));r.authenticate(c,OWNER);return r;}
 static final class History implements ProfileOwnedTask.PublicRecentHistory{
  final Port p;int reads;boolean fail,current=true;Work after;
  History(Port p){this.p=p;}
  public boolean requiresCurrentRead(){return current;}
  public void observe(String raw,ProfileInstallation t,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long at)throws Exception{
   read(raw,t,root,leaf,display);}
  public void observeCurrentParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,ProfileInstallation t,
   BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,ProfileTaskPolicy.Snapshot global,
   ProfilePermissionTransient.Proof permission,int display,long began,long deadline,LongSupplier clock,boolean initialization)throws Exception{
   need(global!=null&&parsed!=null&&permission==null&&!initialization&&deadline==p.deadline&&began<=clock.getAsLong(),"full current read arguments");
   read(raw,t,root,leaf,display);}
  void read(String raw,ProfileInstallation t,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display)throws Exception{
   reads++;p.trace.add("history");need(raw.equals(EMPTY)&&t.same(p.target)&&root.token==p.rootToken&&leaf==null&&display==DISPLAY,"current root history IO");
   if(fail)throw new IOException("FIXTURE_HISTORY_REFUSED");if(after!=null)after.run();}
  public Set<Integer> observedIds(){return Collections.emptySet();}
  public Map<String,Object> evidence(){return Collections.emptyMap();}
 }
 static final class Port implements ProfileOwnedTask.Platform{
  final ProfileInstallation target;final Object rootToken=new Object(),rootCookie=new Object(),launchCookie=new Object();
  final List<String> trace=new ArrayList<String>();final History history=new History(this);
  ProfileTaskPolicy.Activity activity;ProfileInstallation rechecked;BrokerProtocol.Request request;
  long now=START,deadline=DEADLINE;int guards,snapshots,currentSnapshots,recents,rechecks,effects,failGuard;
  boolean wrongToken,wrongCookie,wrongUser,wrongDisplay,nonempty;Work onFirst,onSecond;
  Port(ProfileInstallation t){target=t;activity=activity(t,0);rechecked=t;}
  public ProfileInstallation recheck(boolean ready){need(ready,"original ready PM requirement");trace.add("recheck");rechecks++;return rechecked;}
  public ProfileTaskPolicy.Activity resolvedLaunchActivity(){trace.add("activity");return activity;}
  public void guard()throws Exception{
   trace.add("guard");guards++;if(guards==1&&onFirst!=null)onFirst.run();if(guards==2&&onSecond!=null)onSecond.run();
   if(guards==failGuard)throw new BrokerProtocol.Refusal("FIXTURE_FULL_GUARD_REFUSED");
   if(request!=null)request.checkDeadline(now,LEASE);}
  public long now(){return now;}
  public Object newCookie(){return new Object();}
  ProfileTaskPolicy.Snapshot raw()throws Exception{return new ProfileTaskPolicy.Snapshot(Collections.singletonList(
   new ProfileTaskPolicy.Root(ROOT,DISPLAY,0,0,false,null,null,new int[0],new int[0],new String[0],new int[0][])));}
  public ProfileTaskPolicy.Snapshot snapshot()throws Exception{trace.add("snapshot");snapshots++;return raw();}
  public ProfileTaskPolicy.Snapshot currentHistorySnapshot()throws Exception{trace.add("current-snapshot");currentSnapshots++;return raw();}
  public ProfileTaskPolicy.Recents recents()throws Exception{trace.add("legacy-recents");recents++;return ProfileTaskPolicy.Recents.parse(EMPTY);}
  public String publicRecentsDump(){trace.add("recents");recents++;return EMPTY;}
  public long publicHistoryDeadline(){return deadline;}
  BackgroundOwnedSingleTask.Task root(){return new BackgroundOwnedSingleTask.Task(ROOT,wrongDisplay?0:DISPLAY,wrongUser?10:0,-1,2000,-1,0,
   wrongToken?new Object():rootToken,Collections.singletonList(wrongCookie?new Object():rootCookie),null,null,null,null,null,false,false);}
  public List<BackgroundOwnedSingleTask.Task> roots(){trace.add("roots");return Collections.singletonList(root());}
  public List<BackgroundOwnedSingleTask.Task> children(Object token){trace.add("children");need(token==rootToken,"actual retained root token");
   return nonempty?Collections.singletonList(root()):Collections.emptyList();}
  void effect(){effects++;throw new AssertionError("unexpected effect");}
  public void createRoot(Object c){effect();}public void bindRoot(Object r,Object c){effect();}
  public void removeLeaf(Object t){effect();}public boolean deleteRoot(Object t){effect();return false;}public void pause(){effect();}
 }
 static final class Harness{
  final Port p;final ProfileOwnedTask owner;final Object broker;final BrokerProtocol.Config config;
  BrokerProtocol.Request request;ProfileTaskPolicy.Activity initial;
  Harness(boolean explicit,boolean history)throws Exception{
   android.os.SystemClock.now=START;p=new Port(target(explicit,1));initial=p.activity;config=config(p.target,true);request=request(config,REQ,"launch");p.request=request;
   owner=new ProfileOwnedTask(p,p.target,GEN,REQ,DISPLAY,history?p.history:null);
   field(owner,"rootCookie",p.rootCookie);field(owner,"launchCookie",p.launchCookie);field(owner,"root",p.root());
   field(owner,"prepared",true);field(owner,"rootAttempted",true);
   broker=allocate(BackgroundDisplayBroker.class);field(broker,"config",config);field(broker,"expires",LEASE);
   field(broker,"profileOwnedTask",owner);field(broker,"activeProfileRequest",request);field(broker,"requestDeadline",DEADLINE);
   field(broker,"state","ACTIVE");field(broker,"displayId",DISPLAY);field(broker,"closing",new AtomicBoolean());
   field(broker,"publicAdmissionRetired",new AtomicBoolean());
  }
  void run()throws Exception{
   if(candidate)call(enter,broker,request,initial);
   else{
    // Exact pinned old caller shape. Only this outer full guard is a synthetic
    // Platform IO call; actual old beforeDispatch executes from the old JAR.
    p.guard();need(initial.same(p.activity),"original ActivityInfo equality");owner.beforeDispatch();
   }
  }
  boolean marked()throws Exception{return Boolean.TRUE.equals(field(owner,"dispatchMarked"));}
  void none(){need(p.effects==0,"zero task/input effects");}
 }
 static void origin(Class<?> c,Path jar)throws Exception{
  need(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"real complete JAR "+c.getName());}
 public static void main(String[] args)throws Exception{
  candidate="candidate".equals(args[0]);need(candidate||"baseline".equals(args[0]),"mode");
  Path jar=Paths.get(args[1]).toRealPath();for(Class<?> c:new Class<?>[]{BackgroundDisplayBroker.class,ProfileOwnedTask.class,ProfileTaskPolicy.class,
   BrokerProtocol.class,ProfileTaskPlatform.class,PublicProfileRecentHistory.class,PublicRetiredForeignObservation.class})origin(c,jar);
  if(candidate){enter=BackgroundDisplayBroker.class.getDeclaredMethod("prepareGeneralProfileDispatch",BrokerProtocol.Request.class,ProfileTaskPolicy.Activity.class);enter.setAccessible(true);}
  for(boolean explicit:new boolean[]{false,true})test((explicit?"explicit":"known")+"_one_complete_same_phase_read",()->{
   Harness h=new Harness(explicit,true);h.run();
   need(h.p.guards==(candidate?2:3),"same phase full guards 3 to 2");
   need(h.p.history.reads==(candidate?1:2)&&h.p.currentSnapshots==(candidate?1:2)&&h.p.recents==(candidate?1:2),"duplicate complete current history removed once");
   need(h.p.snapshots==1&&h.p.rechecks==1&&h.marked(),"new target and prepared root fully checked");
   need(h.p.trace.indexOf("guard")<h.p.trace.indexOf("snapshot")&&h.p.trace.lastIndexOf("guard")>h.p.trace.lastIndexOf("history"),"pre/post guard retained");
   h.none();});
  test("legacy_public_beforeDispatch_unchanged",()->{Harness h=new Harness(true,true);h.owner.beforeDispatch();
   need(h.p.guards==2&&h.p.history.reads==2&&h.p.currentSnapshots==2&&h.p.recents==2&&h.marked(),"legacy actual IO shape preserved");h.none();});
  test("legacy_nonpublic_beforeDispatch_unchanged",()->{Harness h=new Harness(true,false);h.owner.beforeDispatch();
   need(h.p.guards==2&&h.p.history.reads==0&&h.p.recents==1&&h.marked(),"legacy no-public read preserved");h.none();});
  if(candidate){
   test("request_object_not_reconstructed_or_missing",()->{for(boolean absent:new boolean[]{false,true}){Harness h=new Harness(true,true);
    h.request=absent?null:BrokerProtocol.Request.parse(h.request.bytes);reject("GENERAL_LAUNCH_DISPATCH_BINDING_CHANGED",h::run);
    need(h.p.guards==0&&!h.marked(),"object rejected before I/O");h.none();}});
   test("request_scope_fields_and_original_deadline_bound",()->{
    for(String name:new String[]{"generation","packageName","profileTargetSha256","displayScopeSha256","operation"}){
     Harness h=new Harness(true,true);field(h.request,name,"changed");reject("GENERAL_LAUNCH_DISPATCH_BINDING_CHANGED",h::run);need(h.p.guards==0,"changed scope zero IO");}
    for(String name:new String[]{"requestDeadline","expires"}){Harness h=new Harness(true,true);field(h.broker,name,DEADLINE-1);
     reject("GENERAL_LAUNCH_DISPATCH_BINDING_CHANGED",h::run);need(h.p.guards==0,"deadline binding zero IO");}});
   test("preparing_dispatched_or_effect_inflight_refused",()->{for(String name:new String[]{"profilePreparing","profileRequestDispatched","effectInFlight"}){
    Harness h=new Harness(true,true);field(h.broker,name,true);reject("GENERAL_LAUNCH_DISPATCH_BINDING_CHANGED",h::run);need(h.p.guards==0&&!h.marked(),"phase refused");h.none();}});
   test("legacy_config_cannot_enter_general_path",()->{Harness h=new Harness(true,true);field(h.broker,"config",config(h.p.target,false));
    reject("GENERAL_LAUNCH_DISPATCH_BINDING_CHANGED",h::run);need(h.p.guards==0,"legacy rejected");});
   test("original_request_and_lease_expiry_before_reads",()->{for(long at:new long[]{DEADLINE,LEASE}){
    Harness h=new Harness(true,true);android.os.SystemClock.now=at;h.p.now=at;
    reject(at==LEASE?"SESSION_EXPIRED":"REQUEST_EXPIRED",h::run);need(h.p.guards==0&&!h.marked(),"expired no IO");h.none();}});
   test("closed_retired_inactive_or_physical_display_refused",()->{
    for(int kind=0;kind<6;kind++){Harness h=new Harness(true,true);String code;
     if(kind==0){field(h.broker,"closing",new AtomicBoolean(true));code="SESSION_CLOSING";}
     else if(kind==1){field(h.broker,"publicAdmissionRetired",new AtomicBoolean(true));code="PUBLIC_SCOPE_RETIRED";}
     else if(kind<4){field(h.broker,"state",kind==2?"INITIAL":"RELEASED");code="SESSION_NOT_ACTIVE";}
     else{field(h.broker,"displayId",kind==4?0:1);code="SESSION_NOT_ACTIVE";}
     reject(code,h::run);need(h.p.guards==0&&!h.marked(),"inactive no IO");h.none();}});
   test("missing_live_owner_rejected",()->{Harness h=new Harness(true,true);field(h.broker,"profileOwnedTask",null);
    reject("PROFILE_TASK_NOT_ACTIVE",h::run);need(h.p.guards==0,"owner missing no IO");});
   test("prepared_retiring_marked_and_wrong_request_id",()->{for(String name:new String[]{"prepared","retiring","dispatchMarked","requestId"}){
    Harness h=new Harness(true,true);field(h.owner,name,"requestId".equals(name)?"20000000-0000-4000-8000-000000000002":!"prepared".equals(name));
    reject("requestId".equals(name)?"PROFILE_GENERAL_DISPATCH_SCOPE":"PROFILE_LAUNCH_ALREADY_ATTEMPTED",h::run);need(h.p.guards==0,"owner lifecycle before IO");h.none();}});
   test("missing_public_history_refused_no_fallback",()->{Harness h=new Harness(true,false);
    reject("PROFILE_GENERAL_DISPATCH_SCOPE",h::run);need(h.p.guards==0&&!h.marked(),"no absent history fallback");});
   test("public_history_without_current_projection_still_supported",()->{Harness h=new Harness(true,true);h.p.history.current=false;h.run();
    need(h.p.guards==2&&h.p.history.reads==1&&h.p.currentSnapshots==0&&h.p.recents==1&&h.marked(),"original non-current public decoder preserved");h.none();});
   test("history_deadline_cannot_change",()->{Harness h=new Harness(true,true);h.p.deadline=DEADLINE+1;
    reject("PROFILE_GENERAL_DISPATCH_DEADLINE_CHANGED",h::run);need(h.p.guards==0&&!h.marked(),"no extended deadline");});
   test("original_full_pre_and_post_guards_propagate",()->{for(int stage:new int[]{1,2}){Harness h=new Harness(true,true);h.p.failGuard=stage;
    reject("FIXTURE_FULL_GUARD_REFUSED",h::run);need(h.p.guards==stage&&h.p.history.reads==(stage==1?0:1)&&!h.marked(),"full guard no retry");h.none();}});
   test("fresh_ActivityInfo_changes_rejected_before_tree",()->{for(boolean absent:new boolean[]{false,true}){Harness h=new Harness(true,true);
    h.p.activity=absent?null:activity(h.p.target,1);
    try{h.run();throw new AssertionError("ActivityInfo accepted");}
    catch(BrokerProtocol.Refusal exact){need("PROFILE_ACTIVITY_INFO_CHANGED".equals(exact.getMessage()),"same original Broker refusal class and code");}
    need(h.p.guards==1&&h.p.rechecks==1&&h.p.snapshots==0&&!h.marked(),"fresh installation comparison");h.none();}});
   test("new_installed_target_mismatch_rejected",()->{Harness h=new Harness(true,true);h.p.rechecked=target(true,2);
    reject("PROFILE_INSTALLATION_IDENTITY_CHANGED",h::run);need(h.p.snapshots==0&&!h.marked(),"target mismatch no tree");h.none();});
   test("root_token_cookie_user_display_preserved",()->{for(int kind=0;kind<4;kind++){Harness h=new Harness(true,true);
    h.p.wrongToken=kind==0;h.p.wrongCookie=kind==1;h.p.wrongUser=kind==2;h.p.wrongDisplay=kind==3;
    reject(kind==0?"PROFILE_ROOT_TOKEN_CHANGED":"PROFILE_ROOT_IDENTITY_CHANGED",h::run);
    need(h.p.history.reads==0&&!h.marked(),"wrong retained root before history");h.none();}});
   test("unexpected_owned_root_child_not_hidden",()->{Harness h=new Harness(true,true);h.p.nonempty=true;
    reject("PROFILE_PREPARED_ROOT_NOT_EMPTY",h::run);need(h.p.history.reads==0&&!h.marked(),"extra child refused");h.none();});
   test("history_refusal_stays_failure_without_retry",()->{Harness h=new Harness(true,true);h.p.history.fail=true;
    reject("FIXTURE_HISTORY_REFUSED",h::run);need(h.p.guards==1&&h.p.history.reads==1&&!h.marked(),"history failure propagated");h.none();});
   test("deadline_expiry_during_history_not_admitted",()->{Harness h=new Harness(true,true);
    h.p.history.after=()->{h.p.now=DEADLINE;android.os.SystemClock.now=DEADLINE;};
    reject("REQUEST_EXPIRED",h::run);need(h.p.guards==2&&!h.marked(),"original deadline retained");h.none();});
   test("deadline_change_during_final_guard_not_admitted",()->{Harness h=new Harness(true,true);
    h.p.onSecond=()->h.p.deadline=DEADLINE+1;
    reject("PROFILE_GENERAL_DISPATCH_DEADLINE_CHANGED",h::run);need(!h.marked(),"no renewed deadline");h.none();});
   test("final_guard_return_late_not_admitted",()->{Harness h=new Harness(true,true);
    h.p.onSecond=()->{h.p.now=DEADLINE;android.os.SystemClock.now=DEADLINE;};
    reject("REQUEST_EXPIRED",h::run);need(!h.marked(),"late full guard cannot mark");h.none();});
   test("post_read_broker_state_transition_is_not_hidden",()->{for(int kind=0;kind<3;kind++){Harness h=new Harness(true,true);final int k=kind;
    h.p.history.after=()->{if(k==0)field(h.broker,"closing",new AtomicBoolean(true));
       else if(k==1)field(h.broker,"publicAdmissionRetired",new AtomicBoolean(true));else field(h.broker,"state","RELEASED");};
    reject(kind==0?"SESSION_CLOSING":kind==1?"PUBLIC_SCOPE_RETIRED":"SESSION_NOT_ACTIVE",h::run);
    need(h.p.guards==2&&h.p.history.reads==1,"local postcheck after complete actual method");h.none();}});
   test("post_read_request_or_owner_replacement_is_not_hidden",()->{for(boolean owner:new boolean[]{false,true}){Harness h=new Harness(true,true);
    h.p.history.after=()->field(h.broker,owner?"profileOwnedTask":"activeProfileRequest",null);
    reject(owner?"PROFILE_TASK_NOT_ACTIVE":"GENERAL_LAUNCH_DISPATCH_BINDING_CHANGED",h::run);
    need(h.p.guards==2&&h.p.history.reads==1,"replacement check after full read");h.none();}});
   test("same_owner_dispatch_is_once_no_input_replay",()->{Harness h=new Harness(true,true);h.run();int reads=h.p.history.reads,guards=h.p.guards;
    reject("PROFILE_LAUNCH_ALREADY_ATTEMPTED",h::run);need(h.p.history.reads==reads&&h.p.guards==guards&&h.marked(),"marked once retained");h.none();});
   test("new_owner_reexecutes_full_IO_no_cross_request_cache",()->{Harness a=new Harness(true,true),b=new Harness(true,true);a.run();b.run();
    need(a.p.guards==2&&b.p.guards==2&&a.p.history.reads==1&&b.p.history.reads==1,"new owner fully read");a.none();b.none();});
  }
  int failures=0;for(Map<String,Object> r:results)if(!Boolean.TRUE.equals(r.get("passed")))failures++;
  JSONObject out=new JSONObject().put("schema","hepta.general-launch264.actual-method-host.v1").put("mode",args[0])
   .put("passed",failures==0).put("cases",results.size()).put("assertions",assertions).put("results",results)
   .put("actual_production_jar",jar.toString()).put("synthetic_platform_history_and_clock",true).put("actual_android_executed",false)
   .put("baseline_outer_guard_is_call_shape_control",!candidate).put("actual_broker_helper_executed",candidate)
   .put("actual_owned_method_executed",true).put("phone_operations",0).put("input_effects",0)
   .put("deadline_extended",false).put("cross_request_or_phase_cache",false).put("performance_measured",false);
  Files.write(Paths.get(args[2]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(new JSONObject().put("passed",failures==0).put("cases",results.size()).put("assertions",assertions));
  if(failures>0)System.exit(1);
 }
}
