package org.trillionnium.hepta.background;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.Task;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.Platform;
/** Authored Platform data; real lifecycle/decoder methods. No Android capability claim. */
public final class WebHelperOwnedTaskHost {
 static final String G="11111111-1111-4111-8111-111111111111",Q="22222222-2222-4222-8222-222222222222",W="33333333-3333-4333-8333-333333333333";
 static final int D=600,U=10482,R=1001,A=1002,L=1003;static int checks,cases;static final JSONArray rows=new JSONArray();
 interface Run{void run()throws Exception;}
 static void ok(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static void no(Run r,String s)throws Exception{boolean reject=false;try{r.run();}catch(Exception e){reject=true;}ok(reject,s);}
 static void test(String s,Run r)throws Exception{int n=checks;r.run();cases++;rows.put(new JSONObject().put("case",s).put("checks",checks-n).put("passed",true));}
 static BackgroundOwnedTaskPolicy.Activity act(int uid,int mode,String pkg,String component){
  return new BackgroundOwnedTaskPolicy.Activity(pkg,component,uid,mode,0,0,true,true,true,null,null,"/authored/base.apk");}
 static BackgroundOwnedTaskPolicy.Activity good(){return act(U,0,WebHelperOwnedTask.PACKAGE,WebHelperOwnedTask.COMPONENT);}
 static final class Port implements Platform{
  final Object rt=new Object(),at=new Object(),lt=new Object();Object rc,ac,lc;
  boolean root,anchor,attached,leaf,oldPackage,oldId,guardFail,ambiguous,badRecent,linger,otherRecent,extra;
  String bad="";int creates,removed,deleted;final List<Object> tokens=new ArrayList<Object>();
  public Object newCookie(){return new Object();}
  public void guard()throws Exception{if(guardFail)throw new Exception("original guard");}
  Task rt(){return new Task(R,D,0,-1,0,leaf?U:-1,leaf?1:0,rt,Arrays.asList(rc),null,leaf?WebHelperOwnedTask.COMPONENT:null,leaf?WebHelperOwnedTask.COMPONENT:null,null,null,leaf,leaf);}
  Task at(){return new Task(A,D,0,attached?R:-1,0,-1,0,at,Arrays.asList(ac),null,null,null,null,null,false,false);}
  Task lt(){return new Task(L,bad.equals("display")?0:D,bad.equals("user")?10:0,bad.equals("parent")?999:R,bad.equals("uid")?U+1:U,U,1,lt,Arrays.asList(bad.equals("cookie")?new Object():lc),WebHelperOwnedTask.COMPONENT,WebHelperOwnedTask.COMPONENT,WebHelperOwnedTask.COMPONENT,WebHelperOwnedTask.COMPONENT,null,true,true);}
  public List<Task> roots(){List<Task> x=new ArrayList<>();if(root)x.add(rt());if(anchor&&!attached)x.add(at());return x;}
  public List<Task> children(Object t){List<Task> x=new ArrayList<>();if(t==rt){if(anchor&&attached)x.add(at());if(leaf)x.add(lt());if(extra)x.add(new Task(2000,D,0,R,U,U,1,new Object(),Arrays.asList(lc),WebHelperOwnedTask.COMPONENT,WebHelperOwnedTask.COMPONENT,WebHelperOwnedTask.COMPONENT,WebHelperOwnedTask.COMPONENT,null,true,true));}return x;}
  public Set<Integer> liveTaskIds(){Set<Integer>x=new LinkedHashSet<>(Arrays.asList(7,13));if(root||oldId)x.add(R);if(anchor)x.add(A);if(leaf)x.add(L);return x;}
  public Set<Integer> liveLeafTaskIds(){Set<Integer>x=new LinkedHashSet<>(Arrays.asList(7,13));if(root&&!attached&&!leaf)x.add(R);if(anchor)x.add(A);if(leaf&&!bad.equals("live"))x.add(L);return x;}
  public String activitiesDump(){return "ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\n"+((leaf||oldPackage)?"    realActivity="+WebHelperOwnedTask.COMPONENT+"\n":"")+"  TaskOrganizerController:\n  SleepTokens=[]\n";}
  String recent(int n,int id,String c){return "  * Recent #"+n+": Task{a #"+id+" type=standard}\n    userId=0 effectiveUid="+U+"\n    taskId="+id+" rootTaskId="+id+"\n    realActivity="+c+"\n    Activities=[]\n";}
  public String recentsDump(){if(badRecent)return "truncated";return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\nmRecentsUid=1000\nmRecentsComponent=com.android.launcher/.Launcher\nmFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n  Recent tasks:\n"+recent(0,20,"com.authored.foreign/.A")+((leaf||oldPackage||linger)?recent(1,L,WebHelperOwnedTask.COMPONENT):otherRecent?recent(1,1044,WebHelperOwnedTask.COMPONENT):"")+"  Visible recent tasks (most recent first):\n";}
  public void createRoot(Object c)throws Exception{guard();creates++;if(creates==1){root=true;rc=c;if(ambiguous)throw new Exception("ambiguous create");}else if(creates==2){anchor=true;ac=c;}else throw new Exception("extra create");}
  public void reparentEmpty(Object c,Object p)throws Exception{guard();if(c!=at||p!=rt||!anchor||!root||leaf)throw new Exception("not new empty");attached=true;}
  public void bindLaunch(Object t,int id,Object c)throws Exception{guard();if(t!=rt||id!=R||!attached)throw new Exception("options");lc=c;}
  public void removeOwnedLeaf(Object t)throws Exception{if(t!=lt||!leaf)throw new Exception("wrong leaf");leaf=false;removed++;tokens.add(t);}
  public boolean deleteOwnedContainer(Object t)throws Exception{if(t==at&&anchor){anchor=false;attached=false;}else if(t==rt&&root&&!anchor&&!leaf){root=false;}else throw new Exception("wrong container");deleted++;tokens.add(t);return true;}
 }
 static final class F{
  final Port p;final WebHelperOwnedTask g;F()throws Exception{this(new Port());}
  F(Port p)throws Exception{this.p=p;g=new WebHelperOwnedTask(p,G,Q,D,good(),0x18000000);}
  void start()throws Exception{g.prepare();g.beforeDispatch();g.accepted(0);p.leaf=true;ok(g.observe(),"observed real method");}
  JSONObject response()throws Exception{return new JSONObject().put("version",1).put("generation",G).put("request_id",W).put("operation","web_window").put("state","ACTIVE").put("ok",true).put("dispatched",false).put("display_id",D).put("display_name","owned").put("expires_elapsed_ms",10000).put("web_task_launch_attempted",true).put("web_owned_window",new JSONObject(g.windowEvidence(W,71,L,()->105))).put("owned_web_task",new JSONObject(g.evidence()));}
  JSONObject close()throws Exception{return new JSONObject().put("version",1).put("generation",G).put("display_id",D).put("state","RELEASED").put("ok",true).put("web_task_launch_attempted",true).put("owned_web_task",new JSONObject(g.evidence()));}
 }
 static WebHelperWindowProof read(JSONObject o)throws Exception{return WebHelperWindowProof.read(o,G,W,D,"owned",10000,71,L,U,100,110);}
 static JSONObject request()throws Exception{return new JSONObject().put("version",1).put("request_id",W).put("generation",G).put("deadline_elapsed_ms",10000).put("op","web_window").put("package",WebHelperOwnedTask.PACKAGE).put("window_id",71).put("task_id",L);}
 static BrokerProtocol.Request parse(JSONObject o)throws Exception{return BrokerProtocol.Request.parse(o.toString().getBytes(StandardCharsets.UTF_8));}
 static BrokerProtocol.Config config(String p)throws Exception{return BrokerProtocol.Config.parse(new String[]{"--socket","hepta-bg-"+G,"--owner-uid","10481","--generation",G,"--allowed-packages",p,"--ttl-ms","540000","--expires-elapsed-ms","900000"});}

 public static void main(String[] args)throws Exception{
  test("full lifecycle and original foreign tasks preserved",()->{F f=new F();f.start();JSONObject raw=f.response();WebHelperWindowProof w=read(raw);w.requireCurrent(G,D,71,L,110);ok(w.task==L&&w.root==R&&w.anchor==A,"identities");f.g.retire();ok(f.p.removed==1&&f.p.deleted==2&&f.p.tokens.size()==3,"three retained tokens");ok(f.g.absent(),"live + recents absence");WebHelperWindowProof.cleanup(f.close(),G,D,U);ok(f.p.liveTaskIds().contains(7)&&f.p.recentsDump().contains("#20"),"foreign preserved");Files.write(Paths.get(args[0],"WINDOW.json"),raw.toString(2).getBytes(StandardCharsets.UTF_8));Files.write(Paths.get(args[0],"CLEANUP.json"),f.close().toString(2).getBytes(StandardCharsets.UTF_8));});
  test("physical 0 and 1 rejected before creation",()->{for(int d:new int[]{0,1}){Port p=new Port();no(()->new WebHelperOwnedTask(p,G,Q,d,good(),0x18000000),"physical");ok(p.creates==0,"no mutation");}});
  test("fixed user package mode and flags",()->{no(()->new WebHelperOwnedTask(new Port(),G,Q,D,act(1010482,0,WebHelperOwnedTask.PACKAGE,WebHelperOwnedTask.COMPONENT),0x18000000),"profile UID rejected by original Activity or helper gate");no(()->new WebHelperOwnedTask(new Port(),G,Q,D,act(U,2,WebHelperOwnedTask.PACKAGE,WebHelperOwnedTask.COMPONENT),0x18000000),"singleTask helper refused");no(()->new WebHelperOwnedTask(new Port(),G,Q,D,act(U,0,"com.other.app","com.other.app/.A"),0x18000000),"other package refused");ok(!WebHelperOwnedTask.eligible(good(),0x10000000),"flags");});
  test("preexisting helper never adopted",()->{Port p=new Port();p.oldPackage=true;F f=new F(p);no(()->f.g.prepare(),"old package");ok(p.creates==0,"no prior task mutation");});
  test("original guard before any effect",()->{Port p=new Port();p.guardFail=true;F f=new F(p);no(()->f.g.prepare(),"guard");ok(p.creates==0,"no create");});
  test("preexisting id and ambiguous creation remain unknown",()->{for(boolean ambiguous:new boolean[]{false,true}){Port p=new Port();p.ambiguous=ambiguous;p.oldId=!ambiguous;F f=new F(p);no(()->f.g.prepare(),"unknown create");no(()->f.g.retire(),"unknown ownership");ok(!f.g.absent()&&p.removed==0&&p.deleted==0,"no arbitrary deletion");}});
  test("reused framework launch rejected",()->{F f=new F();f.g.prepare();f.g.beforeDispatch();no(()->f.g.accepted(2),"fresh success only");});
  test("single dispatch and single retire",()->{F f=new F();f.start();no(()->f.g.beforeDispatch(),"second dispatch");f.g.retire();no(()->f.g.retire(),"second retire");ok(f.p.removed==1,"one leaf");});
  for(final String bad:new String[]{"uid","user","parent","cookie","display","live"})test("current leaf rejects "+bad,()->{F f=new F();f.start();f.p.bad=bad;no(()->f.g.windowEvidence(W,71,L,()->105),"window identity");no(()->f.g.retire(),"cleanup identity");ok(f.p.removed==0&&f.p.deleted==0&&!f.g.absent(),"unknown retained");});
  test("extra child cannot be removed",()->{F f=new F();f.start();f.p.extra=true;no(()->f.g.observe(),"extra child");no(()->f.g.retire(),"foreign child");ok(f.p.removed==0&&f.p.deleted==0,"none removed");});
  test("same-package wrong AX task refused",()->{F f=new F();f.start();no(()->f.g.windowEvidence(W,71,L+1,()->105),"wrong task");});
  test("lingering and detached helper recents block cleanup",()->{for(boolean detached:new boolean[]{false,true}){F f=new F();f.start();f.g.retire();f.p.linger=!detached;f.p.otherRecent=detached;ok(!f.g.absent(),"recent present");no(()->WebHelperWindowProof.cleanup(f.close(),G,D,U),"false absence");}});
  test("incomplete recents cannot establish absence",()->{F f=new F();f.start();f.g.retire();f.p.badRecent=true;no(()->f.g.absent(),"incomplete");});
  test("no-launch cleanup only new empty containers",()->{F f=new F();f.g.prepare();f.g.retire();ok(f.g.absent(),"empty cleanup");WebHelperWindowProof.cleanup(f.close(),G,D,U);ok(f.p.removed==0&&f.p.deleted==2,"only empty containers");});
  test("helper self-finished leaf is verified before remaining cleanup",()->{F f=new F();f.start();f.p.leaf=false;f.g.retire();ok(f.g.absent(),"complete self absence");WebHelperWindowProof.cleanup(f.close(),G,D,U);ok(f.p.removed==0&&f.p.deleted==2,"no repeated leaf removal");ok(Boolean.TRUE.equals(f.g.evidence().get("leaf_already_absent_verified")),"distinct evidence");});
  test("missing retained leaf with live recent stays unknown",()->{F f=new F();f.start();f.p.leaf=false;f.p.linger=true;no(()->f.g.retire(),"detached history");ok(f.p.removed==0&&f.p.deleted==0,"no cleanup on unknown");});
  for(final String key:new String[]{"generation","window_id","system_task_id","parent_task_id","target_uid","user_id","package","serialization_grants_authority","extra"})test("wire mutation "+key,()->{F f=new F();f.start();JSONObject r=f.response(),w=r.getJSONObject("web_owned_window");if(key.equals("generation"))w.put(key,Q);else if(key.equals("package"))w.put(key,"com.other.app");else if(key.equals("serialization_grants_authority"))w.put(key,true);else if(key.equals("extra"))w.put(key,false);else w.put(key,w.getInt(key)+1);no(()->read(r),"wire mutation");});
  test("request and physical response identity",()->{F f=new F();f.start();JSONObject a=f.response().put("request_id",Q),b=f.response().put("display_id",1);no(()->read(a),"request");no(()->read(b),"display");});
  test("1500ms and original lease bounds",()->{F f=new F();f.start();WebHelperWindowProof p=read(f.response());p.requireCurrent(G,D,71,L,1605);ok(true,"original inclusive 1500");no(()->p.requireCurrent(G,D,71,L,1606),"expired");no(()->p.requireCurrent(G,D,71,L,104),"clock");no(()->p.requireCurrent(Q,D,71,L,110),"generation");});
  test("strict boolean and integral fields",()->{F f=new F();f.start();JSONObject a=f.response().put("ok","true"),b=f.response();b.getJSONObject("web_owned_window").put("target_uid",(double)U);no(()->read(a),"boolean");no(()->read(b),"double");});
  test("protocol scope and full key closure",()->{BrokerProtocol.Request r=parse(request());ok(r.windowId==71&&r.observedTaskId==L,"real fields");r.authenticate(config(WebHelperOwnedTask.PACKAGE),10481);no(()->r.authenticate(config(WebHelperOwnedTask.PACKAGE),10482),"peer");no(()->r.authenticate(config(WebHelperOwnedTask.PACKAGE+",com.other.app"),10481),"multi-package");for(int v:new int[]{2,3,4,5}){JSONObject q=request().put("version",v);no(()->parse(q),"scope");}JSONObject a=request().put("extra",true),b=request().put("package","com.other.app"),c=request().put("op","window"),d=request().put("task_id",0);no(()->parse(a),"extra");no(()->parse(b),"package");no(()->parse(c),"generic still closed");no(()->parse(d),"task0");});
  test("old generic flags and Xiaomi eligibility are unchanged",()->{ok(!BackgroundOwnedSingleTask.eligible(good(),0x18000000),"not Xiaomi");ok(BackgroundOwnedSingleTask.eligible(act(U,2,BackgroundOwnedSingleTask.PACKAGE,BackgroundOwnedSingleTask.COMPONENT),0x18000000),"Xiaomi retained");BackgroundOwnedTaskPolicy.Plan p=BackgroundOwnedTaskPolicy.choose(G,D,WebHelperOwnedTask.PACKAGE,good(),0x18000000);ok(p.eligible&&!p.taskOwnershipVerified&&!p.recentsCleanupVerified,"no false old flag proof");});
  JSONObject o=new JSONObject().put("schema","hepta.webhelper-owned-task-host-tests.v1").put("passed",true).put("cases",cases).put("checks",checks).put("results",rows).put("fixture_kind","authored complete Platform carriers; real production lifecycle and strict decoders").put("android_runtime_capability_verified",false).put("phone_operations",0);
  JSONArray cs=new JSONArray();for(Class<?> c:new Class<?>[]{WebHelperOwnedTask.class,WebHelperWindowProof.class,BrokerProtocol.class,BackgroundOwnedSingleTask.class,BackgroundOwnedTaskPolicy.class})cs.put(new JSONObject().put("class",c.getName()).put("code_source",c.getProtectionDomain().getCodeSource().getLocation().toString()));o.put("code_sources",cs);System.out.println(o.toString(2));
 }
}
