package org.trillionnium.hepta.background;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.Task;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.Platform;
/** Authored Platform data; real lifecycle/decoder methods. No Android capability claim. */
public final class WebCustodyFaultHost {
 static final String G="11111111-1111-4111-8111-111111111111",Q="22222222-2222-4222-8222-222222222222",W="33333333-3333-4333-8333-333333333333";
 static final int D=600,U=10482,R=1001,A=1002,L=1003;static int checks,cases;static final JSONArray rows=new JSONArray();
 interface Run{void run()throws Exception;}
 static void ok(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static void no(Run r,String s)throws Exception{boolean reject=false;try{r.run();}catch(Exception e){reject=true;}ok(reject,s);}
 static void test(String s,Run r)throws Exception{int n=checks;r.run();cases++;rows.put(new JSONObject().put("case",s).put("checks",checks-n).put("passed",true));}
 static BackgroundOwnedTaskPolicy.Activity act(int uid,int mode,String pkg,String component){
  return new BackgroundOwnedTaskPolicy.Activity(pkg,component,uid,mode,0,0,true,true,true,null,null,"/authored/base.apk");}
 static BackgroundOwnedTaskPolicy.Activity good(){return act(U,0,WebHelperOwnedTask.PACKAGE,WebHelperOwnedTask.COMPONENT);}
 static class Port implements Platform{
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


 static final class FPort extends Port{
  boolean rootsFail,leafFailBefore,leafFailAfter;int deleteFailAfter,leafCalls,deleteCalls;
  public List<Task> roots(){if(rootsFail)throw new IllegalStateException("authored roots unavailable");return super.roots();}
  public void removeOwnedLeaf(Object t)throws Exception{leafCalls++;if(leafFailBefore)throw new Exception("ambiguous leaf entry");super.removeOwnedLeaf(t);if(leafFailAfter)throw new Exception("ambiguous leaf reply");}
  public boolean deleteOwnedContainer(Object t)throws Exception{deleteCalls++;boolean ok=super.deleteOwnedContainer(t);if(deleteCalls==deleteFailAfter)throw new Exception("ambiguous container reply");return ok;}
 }
 static final class Hold implements WebHelperOwnedTask.DisplayCustody.Operations{
  final FPort p;final WebHelperOwnedTask.DisplayCustody c=new WebHelperOwnedTask.DisplayCustody();final Object held=new Object();
  long time=1000,step=5;int mode=1,releases,unsafeReleases,reads;boolean display=true,releaseBefore,releaseAfter,wrongIdentity,surfaceClosed;
  Hold(FPort p)throws Exception{this.p=p;c.beforeCreate();c.bind(held);}
  public void requireIdentity(Object v,long deadline)throws Exception{reads++;time+=step;if(v!=held||wrongIdentity)throw new Exception("different held identity");c.destroyMode(mode,1);}
  public boolean displayAbsent(Object v,long deadline)throws Exception{if(v!=held)throw new Exception("different handle");time+=25;return !display;}
  public void release(Object v)throws Exception{if(v!=held)throw new Exception("different handle");releases++;if(p.leaf)unsafeReleases++;if(releaseBefore)throw new Exception("release entry unknown");display=false;if(releaseAfter)throw new Exception("release reply unknown");}
  public void closeSurface(){surfaceClosed=true;}
  boolean close(F f,boolean retained)throws Exception{long begin=time;return c.close(held,f.g,begin,begin+220,()->time,this,retained);}
  JSONObject result(F f)throws Exception{return f.close().put("request_id",W).put("operation","close").put("dispatched",false)
       .put("web_retained_close",true).put("web_original_business_retired",true)
       .put("web_retained_started_elapsed_ms",1000).put("web_retained_deadline_elapsed_ms",4500)
       .put("web_display_cleanup",new JSONObject(c.evidence()));}
 }
 public static void main(String[] args)throws Exception{

  test("normal close proves tasks absent before one display release",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);ok(h.close(f,false),"closed");ok(h.releases==1&&h.unsafeReleases==0&&!h.c.retain()&&h.surfaceClosed,"one safe release");ok(p.leafCalls==1&&p.deleteCalls==2,"exact tokens once");});
  test("retire read refusal retains owner then fresh same objects finish",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);p.rootsFail=true;no(()->h.close(f,false),"normal refusal");ok(h.c.retain()&&h.releases==0&&p.leafCalls==0&&p.deleteCalls==0,"custody no effect");p.rootsFail=false;ok(h.close(f,true),"fresh cleanup");ok(!h.c.retain()&&h.releases==1&&h.unsafeReleases==0,"closed after task absence");ok(Boolean.TRUE.equals(h.c.evidence().get("normal_cleanup_unknown"))&&Boolean.TRUE.equals(f.g.evidence().get("identity_unknown")),"old latches preserved");WebHelperWindowProof.retainedCleanup(h.result(f),G,W,D,U,1000,4500);ok(true,"distinct actual decoder");});
  test("actual non-destroy policy refuses before any removal",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);h.mode=0;no(()->h.close(f,false),"mode");ok(h.c.retain()&&h.releases==0&&p.leafCalls==0,"no removal or release");h.mode=1;ok(h.close(f,true),"fresh destroy readback");ok(h.releases==1&&h.unsafeReleases==0,"same held display");});
  test("deadline cannot authorize late original release",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);h.step=300;no(()->h.close(f,false),"deadline");ok(h.releases==0&&h.c.retain()&&p.leafCalls==0,"late phase retained");h.step=5;ok(h.close(f,true),"separate finite recovery");ok(h.releases==1&&Boolean.TRUE.equals(h.c.evidence().get("normal_cleanup_unknown")),"original remains unknown");});
  test("leaf call applied but reply lost is never repeated",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);p.leafFailAfter=true;no(()->h.close(f,false),"lost reply");ok(p.leafCalls==1&&!p.leaf&&h.releases==0,"held after ambiguous effect");p.leafFailAfter=false;ok(h.close(f,true),"read absence then remaining tokens");ok(p.leafCalls==1&&p.deleteCalls==2&&h.releases==1,"no replay");});
  test("ambiguous leaf still live never repeats or releases",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);p.leafFailBefore=true;no(()->h.close(f,false),"entry");p.leafFailBefore=false;no(()->h.close(f,true),"still live");ok(p.leafCalls==1&&p.deleteCalls==0&&h.releases==0&&h.c.retain(),"uncertain effect remains UNKNOWN");});

  for(final int point:new int[]{1,2})test("container reply lost "+point+" uses absence and only remaining tokens",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);p.deleteFailAfter=point;no(()->h.close(f,false),"container reply");ok(h.c.retain()&&h.releases==0,"retained");p.deleteFailAfter=0;ok(h.close(f,true),"remaining");ok(p.leafCalls==1&&p.deleteCalls==2&&h.releases==1&&h.unsafeReleases==0,"original token calls at most once");});
  for(final String bad:new String[]{"uid","user","parent","cookie","display","live"})test("retained fresh identity refuses "+bad,()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);p.rootsFail=true;no(()->h.close(f,false),"prior refusal");p.rootsFail=false;p.bad=bad;no(()->h.close(f,true),"changed identity");ok(p.leafCalls==0&&p.deleteCalls==0&&h.releases==0&&h.c.retain(),"no repair of identity");});
  test("unheld extra child cannot authorize cleanup",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);p.extra=true;no(()->h.close(f,false),"unexpected child");no(()->h.close(f,true),"still extra");ok(h.releases==0&&p.leafCalls==0&&p.deleteCalls==0,"no taskid authority");});
  test("linger in complete recents retains display until independent absence",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);p.linger=true;no(()->h.close(f,false),"recent not absent");ok(h.c.retain()&&h.releases==0,"no release based only on live rows");p.linger=false;ok(h.close(f,true),"fresh complete absence");ok(p.leafCalls==1&&p.deleteCalls==2&&h.releases==1,"no repeated remove");});
  test("display release reply loss can be closed only by actual absence",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);h.releaseAfter=true;ok(h.close(f,false),"fresh absence decisive");ok(h.releases==1&&!h.c.retain()&&h.unsafeReleases==0,"one release");});
  test("display release with unknown effect is never retried",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);h.releaseBefore=true;no(()->h.close(f,false),"display remains");h.releaseBefore=false;no(()->h.close(f,true),"no repeat");ok(h.releases==1&&h.c.retain()&&h.display,"unknown held display");});
  test("different held object and repeated phase are rejected",()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);no(()->h.c.close(new Object(),f.g,1000,1220,()->h.time,h,false),"different object");ok(h.releases==0&&p.leafCalls==0,"no effect");ok(h.close(f,false),"original closes");no(()->h.close(f,false),"normal not replayed");ok(h.releases==1,"one release");});

  test("stalled cleanup remains owned when original deadline expires",()->{FPort p=new FPort();F f=new F(p);f.start();Object held=new Object();WebHelperOwnedTask.DisplayCustody c=new WebHelperOwnedTask.DisplayCustody();c.beforeCreate();c.bind(held);
   java.util.concurrent.CountDownLatch entered=new java.util.concurrent.CountDownLatch(1),leave=new java.util.concurrent.CountDownLatch(1);java.util.concurrent.atomic.AtomicInteger releases=new java.util.concurrent.atomic.AtomicInteger();
   long begin=System.nanoTime()/1000000L;java.util.function.LongSupplier clock=()->System.nanoTime()/1000000L;
   WebHelperOwnedTask.DisplayCustody.Operations ops=new WebHelperOwnedTask.DisplayCustody.Operations(){public void requireIdentity(Object h,long d)throws Exception{entered.countDown();leave.await();c.destroyMode(1,1);}public boolean displayAbsent(Object h,long d){return false;}public void release(Object h){releases.incrementAndGet();}public void closeSurface(){}};
   Thread worker=new Thread(()->{try{c.close(held,f.g,begin,begin+60,clock,ops,false);}catch(Exception expected){}});worker.start();ok(entered.await(1,java.util.concurrent.TimeUnit.SECONDS),"entered");
   no(()->c.close(held,f.g,clock.getAsLong(),clock.getAsLong()+100,clock,ops,true),"inflight refused");
   Thread.sleep(80);ok(c.retain()&&releases.get()==0,"main/watchdog custody predicate retains");leave.countDown();worker.join(1000);ok(!worker.isAlive()&&c.retain()&&releases.get()==0&&p.leafCalls==0,"late return cannot release");});
  for(final String field:new String[]{"normal_cleanup_unknown","retained_cleanup_attempted","cleanup_known","owned_live_and_recents_absence_verified","held_display_absence_verified","destroy_mode_verified"})test("retained decoder rejects "+field,()->{FPort p=new FPort();F f=new F(p);f.start();Hold h=new Hold(p);p.rootsFail=true;no(()->h.close(f,false),"prior");p.rootsFail=false;ok(h.close(f,true),"recovered");JSONObject r=h.result(f);r.getJSONObject("web_display_cleanup").put(field,false);no(()->WebHelperWindowProof.retainedCleanup(r,G,W,D,U,1000,4500),"strict proof");});
  JSONObject result=new JSONObject().put("schema","hepta.web-custody-fault-host.v1").put("passed",true).put("cases",cases).put("checks",checks).put("results",rows)
      .put("fixture_kind","authored organizer/display operations with actual production task, custody, decoder and real thread deadline").put("phone_operations",0)
      .put("android_remove_mode_or_physical_migration_measured",false).put("release_callbacks_with_live_owned_leaf",0);
  JSONArray cs=new JSONArray();for(String name:new String[]{"org.trillionnium.hepta.background.WebHelperOwnedTask","org.trillionnium.hepta.background.WebHelperOwnedTask$DisplayCustody","org.trillionnium.hepta.background.WebHelperWindowProof","org.trillionnium.hepta.background.BackgroundDisplayBroker","org.trillionnium.hepta.local.BackgroundSession"}){
   Class<?> c=Class.forName(name,false,WebCustodyFaultHost.class.getClassLoader());cs.put(new JSONObject().put("class",name).put("code_source",c.getProtectionDomain().getCodeSource().getLocation().toString()));}
  result.put("code_sources",cs);System.out.println(result.toString(2));
 }
}
