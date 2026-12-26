package org.trillionnium.hepta.background;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
/** Real complete production reader; authored Android IO, no device execution. */
public final class CtripPreparePairCandidateHostTest {
 static int assertions;static final List<String> names=new ArrayList<>();
 interface Work {void run()throws Exception;}
 static void yes(boolean x,String m){assertions++;if(!x)throw new AssertionError(m);}
 static void test(String n,Work w)throws Exception{w.run();names.add(n);System.out.println("PASS "+n);}
 static Throwable refused(Work w)throws Exception{
  try{w.run();throw new AssertionError("expected refusal");}catch(AssertionError x){throw x;}catch(Throwable x){while(x instanceof InvocationTargetException)x=((InvocationTargetException)x).getCause();return x;}
 }
 static final class Race {
  final FinishingRecentHostTest.Rig r=new FinishingRecentHostTest.Rig();
  boolean permission=true,transition=true,cancelAfterPause;int pairReads;String mutation="";
  Race()throws Exception{
   r.arm("clean");
   ProfileOwnedTask.Platform io=(ProfileOwnedTask.Platform)Proxy.newProxyInstance(ProfileOwnedTask.Platform.class.getClassLoader(),new Class<?>[]{ProfileOwnedTask.Platform.class},(proxy,m,args)->{
    String n=m.getName();
    if(n.equals("guard")&&cancelAfterPause&&r.pauses>0)throw new java.io.IOException("AUTHORED_ORIGINAL_GUARD_CANCELLED");
    if(n.equals("roots"))return Collections.singletonList(permission?FinishingRecentHostTest.permission(r.rootRow()):r.rootRow());
    if(n.equals("children")){yes(args[0]==r.f.rootToken,"same actual root Binder");return r.f.app?Collections.singletonList(permission?FinishingRecentHostTest.permission(r.leafRow()):r.leafRow()):Collections.emptyList();}
    if(n.equals("snapshot"))return permission?PermissionPairRecentHostTest.permissionGlobal(r,FinishingRecentHostTest.permission(r.rootRow()),FinishingRecentHostTest.permission(r.leafRow())):r.snapshot();
    if(n.equals("permissionTransient")){
     pairReads++;BackgroundOwnedSingleTask.Task root=(BackgroundOwnedSingleTask.Task)args[0],leaf=(BackgroundOwnedSingleTask.Task)args[1];
     if(transition){permission=false;transition=false;ProfilePermissionTransient.requireSameRead(r.f.actual,root,leaf,mutation.startsWith("root-")?alter(r.rootRow(),mutation.substring(5)):r.rootRow(),mutation.startsWith("leaf-")?alter(r.leafRow(),mutation.substring(5)):r.leafRow());throw new AssertionError("changed pair was accepted");}
     return permission?PermissionPairRecentHostTest.proof(r,root,leaf):null;
    }
    try{return m.invoke(r,args);}catch(InvocationTargetException e){throw e.getCause();}
   });
   FinishingRecentHostTest.set(r.owned,"platform",io);
  }
  PublicOwnGroupPhysicalReader.InitializationRead newRead(boolean pairAllowed)throws Exception{
   return PublicOwnGroupPhysicalReader.readInitialization(r.server,r.displays,null,r.framework,r.scope,r.f.actual,
    7,"hepta-bg-"+FinishingRecentHostTest.GEN,null,r.owned,false,false,pairAllowed,null,()->r.deadline);
  }
  PublicOwnGroupPhysicalReader.InitializationRead read(boolean admitted)throws Exception{
   return PublicOwnGroupPhysicalReader.readInitialization(r.server,r.displays,null,r.framework,r.scope,r.f.actual,
    7,"hepta-bg-"+FinishingRecentHostTest.GEN,null,r.owned,admitted,()->r.deadline);
  }
 }
 static boolean gate(boolean requested)throws Exception{
  Method m=BackgroundDisplayBroker.class.getDeclaredMethod("initializationPhysicalResampleAllowed",
    String.class,boolean.class,String.class,String.class,boolean.class,boolean.class,boolean.class,boolean.class,boolean.class);
  m.setAccessible(true);return (Boolean)m.invoke(null,"prepare_state",true,"APP_READY","APP_READY",true,requested,false,false,false);
 }

 static BackgroundOwnedSingleTask.Task alter(BackgroundOwnedSingleTask.Task t,String f){
  return FinishingRecentHostTest.copy(t,t.id+(f.equals("task")?1:0),t.display+(f.equals("display")?1:0),t.user+(f.equals("user")?1:0),t.parent+(f.equals("parent")?1:0),t.uid+(f.equals("uid")?1:0),f.equals("unknown-top-uid")?-1:t.topUid,t.activities,f.equals("binder")?new Object():t.token,f.equals("cookie")?Collections.<Object>singletonList(new Object()):t.cookies,t.base,t.top);
 }
 static void authored()throws Exception{
  FinishingRecentHostTest.Rig r=new FinishingRecentHostTest.Rig();r.arm("clean");
  BackgroundOwnedSingleTask.Task ar=r.rootRow(),al=r.leafRow();
  BackgroundOwnedSingleTask.Task br=FinishingRecentHostTest.permission(ar),bl=FinishingRecentHostTest.permission(al);
  yes(br.id==ar.id&&br.display==ar.display&&br.user==ar.user&&br.parent==ar.parent&&br.uid==ar.uid&&br.token==ar.token&&br.cookies.equals(ar.cookies)
      &&bl.id==al.id&&bl.display==al.display&&bl.user==al.user&&bl.parent==al.parent&&bl.uid==al.uid&&bl.token==al.token&&bl.cookies.equals(al.cookies),
      "authored retained identity equal across permission transition");
  ProfileTarget t=r.f.actual;
  Throwable e=refused(()->ProfilePermissionTransient.requireSameRead(t,br,bl,ar,al));
  yes(e instanceof ProfilePermissionTransient.ReadChanged,"real private signal from authored permission transition");
  ProfilePermissionTransient.ReadChanged c=((ProfilePermissionTransient.ReadChanged)e).readyConfirmationExit(t);
  yes(c.root==ar&&c.leaf==al&&c.exitedRoot==br&&c.exitedLeaf==bl,"four complete authored objects pinned");
  yes(c.root.id==200&&c.leaf.id==300&&c.root.display==7,"synthetic IDs from authored rig");
 }

 static void save(Path p,boolean baseline)throws Exception{
  JSONObject o=new JSONObject().put("schema","hepta.permission-pair.synthetic-fulljar.v1").put("passed",true).put("cases",names.size()).put("assertions",assertions).put("names",new JSONArray(names)).put("baseline",baseline).put("device_permission_window_requested",JSONObject.NULL).put("original_pair_scalar_evidence_replayed",false).put("permission_pair_scalar_fixture_authored",true).put("host_binder_cookie_objects_are_authored",true).put("actual_full_production_reader",true).put("synthetic_android_io",true).put("phone_operations",0).put("business_pass_claimed",false);
  Files.write(p,(o.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(o);
 }
 public static void main(String[] argv)throws Exception{
  boolean baseline="baseline".equals(argv[0]);Path out=Paths.get(argv[1]);
  test("authored permission pair generates real private ReadChanged and exact exit",()->authored());
  test("old sticky gate refuses same typed event; device flag stays unknown",()->{
   Race x=new Race();yes(!gate(true),"old sticky gate false");
   Throwable t=refused(()->x.read(gate(true)));yes(t instanceof ProfilePermissionTransient.ReadChanged,"real original typed refusal");
   yes(x.r.activityReads==1&&x.r.windowReads==1&&x.r.recentReads==1&&x.r.pauses==0,"one full read only");
  });
  if(baseline){save(out,true);return;}
  test("old flags false new pair flag true: one complete replacement",()->{
   Race x=new Race();boolean next=BackgroundDisplayBroker.initializationGeneralPermissionPairResampleAllowed("prepare_state",true,true,true,"APP_READY",true,false,false,false);
   yes(next&&!gate(true),"new admission only");PublicOwnGroupPhysicalReader.InitializationRead v=x.newRead(next);
   yes("APP_READY".equals(v.requireOwnedPreparationState()),"fresh accepted state");
   yes(x.r.activityReads==2&&x.r.windowReads==2&&x.r.recentReads==2&&x.r.pauses==1&&x.pairReads==1,"two full independent dump sets");
   yes(x.r.used()&&x.r.f.now==1020,"original one-use budget and 20ms delay");
  });
  test("new pair flag false retains original refusal",()->{
   Race x=new Race();Throwable t=refused(()->x.newRead(false));
   yes(t instanceof ProfilePermissionTransient.ReadChanged&&x.r.pauses==0,"no default retry");
  });
  for(String f:new String[]{"root-uid","leaf-uid","root-binder","leaf-binder","root-cookie","leaf-cookie","root-display","leaf-user","leaf-parent","root-task","leaf-unknown-top-uid"}){
   test("changed "+f+" remains refusal",()->{
    Race x=new Race();x.mutation=f;Throwable t=refused(()->x.newRead(true));
    yes(!(t instanceof ProfilePermissionTransient.ReadChanged),"identity failure not retry signal");
    yes(x.r.pauses==0&&x.r.activityReads==1,"identity refusal no retry");
   });
  }

  test("final framework security guard wins before retry",()->{
   Race x=new Race();x.r.finalFrameworkFailure=true;refused(()->x.newRead(true));yes(x.r.pauses==0,"no replacement");
  });
  test("final topology guard wins before retry",()->{
   Race x=new Race();x.r.scopeDrift=true;refused(()->x.newRead(true));yes(x.r.pauses==0,"no replacement");
  });
  test("physical display drift refuses",()->{
   Race x=new Race();x.r.physicalDrift=true;refused(()->x.newRead(true));yes(x.r.pauses==0,"physical guard retained");
  });
  test("insufficient original deadline refuses",()->{
   Race x=new Race();x.r.deadline=1020;x.r.originalDeadline=1020;
   Throwable t=refused(()->x.newRead(true));yes(String.valueOf(t.getMessage()).contains("DEADLINE")&&x.r.pauses==0,"original 20ms reserve");
  });
  test("already consumed shared budget refuses without reset",()->{
   Race x=new Race();FinishingRecentHostTest.set(x.r.owned,"initializationRecentResampleUsed",true);
   Throwable t=refused(()->x.newRead(true));yes(String.valueOf(t.getMessage()).contains("RESAMPLE_EXHAUSTED")&&x.r.pauses==0&&x.r.used(),"one lifetime budget");
  });
  test("original cancellation guard during pause refuses",()->{
   Race x=new Race();x.cancelAfterPause=true;Throwable t=refused(()->x.newRead(true));
   yes("AUTHORED_ORIGINAL_GUARD_CANCELLED".equals(t.getMessage())&&x.r.pauses==1&&x.r.activityReads==1&&x.r.used(),"no read after cancellation");
  });
  test("monotonic rollback refuses",()->{
   Race x=new Race();x.r.onPause=()->x.r.f.now=999;refused(()->x.newRead(true));
   yes(x.r.pauses==1&&x.r.activityReads==1&&x.r.used(),"rollback cannot extend read");
  });
  test("deadline supplier extension cannot extend original deadline",()->{
   Race x=new Race();x.r.deadline=1025;x.r.originalDeadline=1025;
   x.r.onPause=()->{x.r.deadline=20000;x.r.f.now=1030;};refused(()->x.newRead(true));
   yes(x.r.pauses==1&&x.r.activityReads==1,"original captured deadline retained");
  });
  test("second churn refuses without third read",()->{
   Race x=new Race();x.r.onPause=()->{x.permission=true;x.transition=true;};refused(()->x.newRead(true));
   yes(x.r.pauses==1&&x.r.activityReads==2&&x.r.used(),"second change no retry");
  });
  test("lost owned leaf after pause refuses without relaunch",()->{
   Race x=new Race();x.r.onPause=()->x.r.f.app=false;refused(()->x.newRead(true));
   yes(x.r.pauses==1&&x.r.activityReads==2&&x.r.used(),"absence not readiness");
  });

  test("new flag does not admit finishing-recents typed class",()->{
   FinishingRecentHostTest.Rig r=new FinishingRecentHostTest.Rig();r.arm("finishing","clean");
   Throwable t=refused(()->PublicOwnGroupPhysicalReader.readInitialization(r.server,r.displays,null,r.framework,r.scope,r.f.actual,
     7,"hepta-bg-"+FinishingRecentHostTest.GEN,null,r.owned,false,false,true,null,()->r.deadline));
   yes(t instanceof PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead&&r.pauses==0&&r.activityReads==1,"original other typed refusal retained");
  });
  test("new flag does not admit permission recent-chain typed class",()->{
   FinishingRecentHostTest.Rig r=new FinishingRecentHostTest.Rig();final int[] reads={0};
   Throwable t=refused(()->r.owned.readPublicInitializationWithChainRetry(r.f.actual,7,
    ()->{reads[0]++;return PermissionPairRecentHostTest.sample(r,"clean");},r.deadline,false,false,true));
   yes(t instanceof PublicOwnGroupPhysicalFence.OwnedRecentChainReadChanged&&PermissionPairRecentHostTest.permissionFlag(t),"original other producer");
   yes(r.pauses==0&&reads[0]==1,"history gate not broadened");
  });
  save(out,false);
 }
}
