package org.trillionnium.hepta.background;
import java.util.*;import org.json.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;
import org.trillionnium.hepta.local.ContactsCrossRootLocalPair;
/** Real Group + Snapshot producers; platform/Binder/AX are explicitly authored HOST objects. */
public final class ContactsCrossRootPairHost {
 static JSONObject one(boolean child,boolean transfer)throws Exception{
  ContactsTwoRootLifecycleHost.F f=new ContactsTwoRootLifecycleHost.F();
  PublicOwnGroupPolicy.Scope scope=new PublicOwnGroupPolicy.Scope("11111111111111111111111111111111",
   ContactsCrossRootLocalPair.ownerSha(),ContactsTwoRootLifecycleHost.G,10481,f.p.selected,1000,61000,86);
  PublicProfileRecentHistory.Baseline h=new PublicProfileRecentHistory.Baseline(
   PublicProfileRecentHistory.absence(f.publicRecentsDump(),f.p.selected),f.now);
  ContactsReadOnlyGroup g=new ContactsReadOnlyGroup(f,f.p,ContactsTwoRootLifecycleHost.G,ContactsTwoRootLifecycleHost.Q,403,h,scope.sha256);
  f.group=g;g.prepare();g.beforeDispatch();g.accepted(0);f.child=child;
  if(transfer){f.selected=true;if(g.observe())throw new AssertionError("selected is not logical");}
  f.logical=true;if(!g.observe())throw new AssertionError("logical not ready");
  f.now=2001;WindowOwnership a=g.window(7,620,12001);
  f.now=2003;WindowOwnership z=g.window(7,620,12003);
  JSONObject pair=ContactsCrossRootLocalPair.produce(f.p,scope,a,z);
  f.now=2004;g.beginClose(f.now,61000,()->true);g.retire(f.now+1400);
  g.prepareDisplayRelease();g.claimDisplay();f.display=false;f.now++;g.returnedDisplay();g.finalAbsence();
  if(!g.cleanupKnown())throw new AssertionError("normal cleanup unknown");
  pair.put("cleanup",new JSONObject(g.cleanupEvidence())).put("before_wire",a.wire()).put("after_wire",z.wire())
   .put("before",new JSONObject(a.evidence())).put("after",new JSONObject(z.evidence()))
   .put("plan",new JSONObject(f.p.evidence())).put("scope_wire",scope.wire()).put("scope_sha256",scope.sha256)
   .put("scope_created",scope.createdElapsedMs).put("scope_expires",scope.expiresElapsedMs)
   .put("selected_wire",f.p.selected.wire()).put("logical_wire",f.p.logical.wire())
   .put("now_ms",f.now).put("selected_transfer",transfer).put("original_single_root",child);
  return pair;
 }
 public static void main(String[] args)throws Exception{
  JSONObject o=new JSONObject().put("schema","hepta.contacts-crossroot.java-python-producer.v1")
   .put("phone_actions",0).put("model_executions",0).put("native_binders_authored",true).put("ax_authored",true)
   .put("actual_android_broker_executed",false);
  try{
   o.put("cases",new JSONArray().put(one(false,false)).put(one(true,false)).put(one(false,true)));
   JSONObject sources=new JSONObject();
   String[] names={"background.ContactsReadOnlyGroup","background.ProfileTaskPolicy","background.PublicProfileRecentHistory",
    "background.WindowOwnership","background.ContactsReadOnlyEvidence","background.BackgroundDisplayBroker",
    "background.RetainedProfileCleanupAttempt","background.ProfileDisplayCustody","local.ContactsModelReadResource",
    "local.ExplicitReadOnlySession","local.ContactsModelReadResult","local.ExplicitReadOnlyObservation",
    "local.ContactsModelReadRecoveryClient","local.ExplicitReadOnlyRecoveryClient","background.ContactsReadOnlyPlan","background.PublicOwnGroupPolicy"};
   for(String n:names){Class<?> c=Class.forName("org.trillionnium.hepta."+n,false,ContactsCrossRootPairHost.class.getClassLoader());
    sources.put(c.getName(),c.getProtectionDomain().getCodeSource().getLocation().toString());}
   o.put("code_sources",sources).put("passed",true);
  }catch(Throwable t){java.io.StringWriter w=new java.io.StringWriter();t.printStackTrace(new java.io.PrintWriter(w));o.put("passed",false).put("error",t.toString()).put("stack",w.toString());}
  Files.write(Paths.get(args[0]),(o.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(new JSONObject().put("passed",o.getBoolean("passed")).put("error",o.opt("error")).put("case_count",o.optJSONArray("cases")==null?0:o.getJSONArray("cases").length()).toString());
  if(!o.getBoolean("passed"))System.exit(1);
 }
}