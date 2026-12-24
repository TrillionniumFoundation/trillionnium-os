package org.trillionnium.hepta.background;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
/** Current Group/History/Attempt/Custody on original authored platform ports.
 * No Android Binder, socket, process, display, input or historical record is modified. */
public final class ContactsReleasedAbsenceHost {
 static final String G=ContactsTwoRootLifecycleHost.G,Q=ContactsTwoRootLifecycleHost.Q,H=ContactsTwoRootLifecycleHost.H;
 static int checks,cases;static final JSONArray rows=new JSONArray(),refusals=new JSONArray();
 interface Body{void run()throws Exception;}interface Hook{void run(Fixture f,int wave)throws Exception;}interface Wire{String change(String raw)throws Exception;}
 static void ck(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 static void test(String name,Body b)throws Exception{int n=checks,old=ContactsTwoRootLifecycleHost.checks;b.run();cases++;
  rows.put(new JSONObject().put("name",name).put("checks",checks-n).put("original_fixture_checks",ContactsTwoRootLifecycleHost.checks-old));}
 static String reject(String code,Body b)throws Exception{checks++;try{b.run();}catch(Exception e){
  if(code!=null&&!e.toString().contains(code))throw new AssertionError("wrong refusal "+e+" expected "+code,e);refusals.put(new JSONObject().put("expected",code==null?JSONObject.NULL:code).put("actual",e.toString()));return e.toString();}
  throw new AssertionError("expected refusal "+code);}
 static String json(Map<String,Object> v){return new JSONObject(v).toString();}
 static BrokerProtocol.RetainedCleanupRequest parse(JSONObject v)throws Exception{return BrokerProtocol.RetainedCleanupRequest.parse(v.toString().getBytes(StandardCharsets.UTF_8));}
 static final class Fixture {
  final ContactsTwoRootLifecycleHost.F f=new ContactsTwoRootLifecycleHost.F();
  final PublicProfileRecentHistory.Baseline history;final PublicOwnGroupPolicy.Scope scope;final ContactsReadOnlyGroup group;
  Wire wire=raw->raw;String oldCleanup,oldHistory;int removed,deleted;
  Fixture(boolean child,boolean selected)throws Exception{
   ContactsReadOnlyGroup.Platform platform=(ContactsReadOnlyGroup.Platform)Proxy.newProxyInstance(
    ContactsReadOnlyGroup.Platform.class.getClassLoader(),new Class<?>[]{ContactsReadOnlyGroup.Platform.class},(proxy,m,args)->{
     try{m.setAccessible(true);Object v=m.invoke(f,args);return m.getName().equals("publicRecentsDump")?wire.change((String)v):v;}
     catch(InvocationTargetException e){throw e.getCause();}});
   scope=new PublicOwnGroupPolicy.Scope("11111111111111111111111111111111",H,G,10481,f.p.selected,1000,61000,86);
   history=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(f.publicRecentsDump(),f.p.selected),f.now);
   group=new ContactsReadOnlyGroup(platform,f.p,G,Q,403,history,scope.sha256);f.group=group;
   group.prepare();group.beforeDispatch();group.accepted(0);f.child=child;
   if(selected){f.selected=true;ck(!group.observe(),"selected launcher alone not logical ready");}
   f.logical=true;ck(group.observe(),"original declared logical task observed");
  }
  void close(boolean claim,boolean absent,boolean returned)throws Exception{
   group.beginClose(f.now,61000,()->true);group.retire(f.now+1400);group.prepareDisplayRelease();
   if(claim)group.claimDisplay();f.display=!absent;if(returned){f.now++;group.returnedDisplay();}
   group.fail();oldCleanup=json(group.cleanupEvidence());oldHistory=json(history.evidence());
   removed=f.removes;deleted=f.deletes;f.now=64000;
  }
  void unchanged(Gate gate){ck(f.removes==removed&&f.deletes==deleted&&gate.effects==0,"no second task/display effect");
   ck(oldCleanup.equals(json(group.cleanupEvidence())),"old cleanup bytes unchanged");ck(oldHistory.equals(json(history.evidence())),"old history bytes unchanged");
   ck(!group.cleanupKnown(),"old business cleanup remains unknown");ck(f.publicHistoryDeadline()==61000,"business deadline unchanged");}
  BrokerProtocol.Config config()throws Exception{return BrokerProtocol.Config.parse(new String[]{"--socket","hepta-bg-"+G,"--owner-uid","10481",
   "--generation",G,"--allowed-packages",f.p.selected.packageName,"--ttl-ms","60000","--expires-elapsed-ms","61000",
   "--explicit-profile-target-v2",f.p.selected.wire(),"--public-own-group-scope",scope.wire(),"--retained-cleanup-token-sha256",ProfileIdentity.sha(H)});}
  JSONObject requestJson()throws Exception{return new JSONObject().put("version",2).put("op","cleanup_retained_explicit_readonly").put("request_id",Q)
   .put("generation",G).put("task_id",scope.taskId).put("display_scope_sha256",scope.sha256).put("profile_target_sha256",f.p.selected.sha256)
   .put("nonce",H).put("started_elapsed_ms",f.now).put("deadline_elapsed_ms",f.now+10000);}
  BrokerProtocol.RetainedCleanupRequest request()throws Exception{return parse(requestJson());}
  ContactsReadOnlyGroup.RetainedCleanupProof confirm(Gate gate)throws Exception{return group.confirmRetainedReleased(config(),request(),gate);}
 }
 static final class Gate implements ContactsReadOnlyGroup.RetiredDisplay {
  final Fixture f;int reads,effects;long until;Hook hook=(f,n)->{};Gate(Fixture f){this.f=f;}
  public void beginFreshSample(long a,long z)throws Exception{ck(a==f.f.now&&z==Math.min(74000,a+1500),"request deadline and sample bound");until=z;hook.run(f,++reads);}
  public void requireState(boolean present)throws Exception{if(present||f.f.display)throw new IllegalStateException("AUTHORED_ORIGINAL_DISPLAY_STILL_PRESENT");
   if(f.f.now>=until)throw new IllegalStateException("AUTHORED_SAMPLE_EXPIRED");}
  public void releaseOriginalHandle(long a,long b){effects++;throw new AssertionError("absence cannot release handle");}
  public void awaitAbsent(){effects++;throw new AssertionError("absence cannot enter release wait");}
  public boolean physicalPresentationChanged(){return false;}
 }
 static Fixture absent(boolean child,boolean selected,boolean returned)throws Exception{Fixture f=new Fixture(child,selected);f.close(true,true,returned);return f;}
 static void proof(Fixture f,Gate gate,ContactsReadOnlyGroup.RetainedCleanupProof proof)throws Exception{
  ck(proof!=null&&f.group.ownsRetainedCleanupProof(proof),"private proof owner");JSONObject p=new JSONObject(proof.evidence());
  ck(p.getString("schema").equals("hepta.contacts-retained-released-absence.v1"),"new absence-only schema");
  ck(p.getBoolean("absence_only")&&p.getInt("complete_absence_samples")==2&&gate.reads==2,"two complete reads");
  ck(p.getBoolean("live_tasks_absent")&&p.getBoolean("recents_tasks_absent")&&p.getBoolean("display_absent"),"all three absence domains");
  ck(!p.getBoolean("retained_effects_attempted")&&!p.getBoolean("business_admission_restored")&&!p.getBoolean("business_deadline_extended")
   &&!p.getBoolean("request_replayed"),"no business/replay authority");
  ck(p.getLong("root_effect_entered_elapsed_ms")==-1&&p.getLong("root_effect_returned_elapsed_ms")==-1
   &&p.getLong("display_effect_entered_elapsed_ms")==-1&&p.getLong("display_effect_returned_elapsed_ms")==-1,"no invented current effect clocks");
  ck(p.getLong("original_display_effect_entered_elapsed_ms")>=0,"original entry retained");
  JSONObject h=p.getJSONObject("public_foreign_recent_history");ck(h.getInt("samples")==2&&h.getBoolean("nonphysical_history_preserved")
   &&!h.getBoolean("physical_history_frozen"),"original two-read history contract");
  JSONArray ms=p.getJSONArray("members");ck(ms.length()>=1&&ms.length()<=2,"original member set");
  for(int i=0;i<ms.length();i++)ck(ms.getJSONObject(i).getLong("retained_effect_entered_elapsed_ms")==-1
   &&ms.getJSONObject(i).getLong("retained_effect_returned_elapsed_ms")==-1,"member effect not replayed");
  f.unchanged(gate);ck(!f.group.releasedRetainedReady(),"one-use admission consumed");
 }
 static void refused(Fixture f,Gate gate,String code)throws Exception{reject(code,()->f.confirm(gate));f.unchanged(gate);}
 static void tests(JSONObject out)throws Exception{
  test("two_root_unknown_release_return_independent_absence",()->{
   Fixture f=absent(false,false,false);Gate gate=new Gate(f);BrokerProtocol.Config c=f.config();BrokerProtocol.RetainedCleanupRequest q=f.request();
   RetainedProfileCleanupAttempt a=new RetainedProfileCleanupAttempt(c,()->f.f.now);a.claim(q,10481);
   a.runContacts(f.group,r->f.group.confirmRetainedReleased(c,r,gate));ContactsReadOnlyGroup.RetainedCleanupProof p=a.completedContactsProof();proof(f,gate,p);
   ProfileDisplayCustody custody=new ProfileDisplayCustody();custody.beforeCreate();custody.unresolved();custody.retainedContactsObservedAbsent(f.group,p);
   ck(custody.known()&&!custody.retain(),"only live custody ends");reject("CONTACTS_RETAINED_ORIGINAL_OWNER_REQUIRED",()->f.group.confirmRetainedReleased(c,q,gate));
   reject("ALREADY",()->a.runContacts(f.group,r->p));f.unchanged(gate);
   out.put("completed_attempt",new JSONObject(a.evidence())).put("absence_proof",new JSONObject(p.evidence()));});
  test("old_single_root_child_absence_uses_real_parent",()->{Fixture f=absent(true,false,false);Gate g=new Gate(f);
   ContactsReadOnlyGroup.RetainedCleanupProof p=f.confirm(g);proof(f,g,p);
   ck(new JSONObject(p.evidence()).getJSONArray("members").getJSONObject(0).getInt("parent_task_id")==619,"real child parent unchanged");});
  test("two_declared_members_absent_without_new_effect",()->{Fixture f=absent(false,true,false);Gate g=new Gate(f);
   ContactsReadOnlyGroup.RetainedCleanupProof p=f.confirm(g);proof(f,g,p);ck(new JSONObject(p.evidence()).getJSONArray("members").length()==2,"both members");});
  test("known_original_release_return_lost_final_proof",()->{Fixture f=absent(false,false,true);Gate g=new Gate(f);
   ContactsReadOnlyGroup.RetainedCleanupProof p=f.confirm(g);proof(f,g,p);ck(new JSONObject(p.evidence()).getLong("original_display_effect_returned_elapsed_ms")>=0,"original return");});
  test("legacy_effect_path_still_refuses_already_attempted",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);
   reject("CONTACTS_RETAINED_DISPLAY_ALREADY_ATTEMPTED",()->f.group.cleanupRetained(f.config(),f.request(),g));ck(g.reads==0,"legacy stops before read");
   f.unchanged(g);proof(f,g,f.confirm(g));});
  test("first_display_still_present_refused",()->{Fixture f=new Fixture(false,false);f.close(true,false,false);refused(f,new Gate(f),"AUTHORED_ORIGINAL_DISPLAY_STILL_PRESENT");});
  test("second_display_reappears_refused",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);g.hook=(x,n)->{if(n==2)x.f.display=true;};
   refused(f,g,"AUTHORED_ORIGINAL_DISPLAY_STILL_PRESENT");ck(g.reads==2,"second frame checked");});
  test("owned_root_reappears_second_read_refused",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);g.hook=(x,n)->{if(n==2)x.f.root=true;};
   refused(f,g,"CONTACTS_ROOT_NOT_ABSENT");});
  test("foreign_global_root_on_absent_display_refused",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);g.hook=(x,n)->x.f.foreign=true;refused(f,g,null);});
  test("detached_owned_recent_refused",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);
   f.wire=raw->raw.replace("  Visible recent tasks (most recent first):",f.f.recent(f.f.p.logical,620,-1,"abc2",true,1)+"  Visible recent tasks (most recent first):");
   refused(f,g,null);});
  test("second_history_header_change_refused",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);g.hook=(x,n)->{if(n==2)x.f.headerChanged=true;};
   refused(f,g,"PUBLIC_HISTORY");ck(g.reads==2,"second history not skipped");});
  test("second_incomplete_recents_refused",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);
   g.hook=(x,n)->{if(n==2)x.wire=raw->raw.substring(0,raw.indexOf("  Visible recent tasks"));};refused(f,g,null);});
  test("sample_1500ms_bound_not_reset",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);g.hook=(x,n)->{if(n==2)x.f.stale=true;};refused(f,g,"CONTACTS");});
  test("request_deadline_not_extended_at_second_read",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);
   g.hook=(x,n)->{if(n==2)x.f.now+=10000;};refused(f,g,"CONTACTS");});
  test("before_original_business_expiry_refused",()->{Fixture f=absent(false,false,false);f.f.now=60000;Gate g=new Gate(f);
   refused(f,g,"BUSINESS_NOT_EXPIRED");ck(g.reads==0,"no read before expiry");});
  test("no_original_release_entry_refused",()->{Fixture f=new Fixture(false,false);f.close(false,true,false);Gate g=new Gate(f);
   refused(f,g,"CONTACTS_RETAINED_RELEASE_ENTRY_REQUIRED");ck(g.reads==0,"mere IDs do not grant absence capability");});
  test("wrong_scope_request_refused",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);
   BrokerProtocol.RetainedCleanupRequest q=parse(f.requestJson().put("display_scope_sha256",H));
   reject("CONTACTS_RETAINED_ORIGINAL_OWNER_REQUIRED",()->f.group.confirmRetainedReleased(f.config(),q,g));ck(g.reads==0,"scope before read");f.unchanged(g);});
  test("wrong_nonce_request_refused",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);
   BrokerProtocol.RetainedCleanupRequest q=parse(f.requestJson().put("nonce",String.join("",Collections.nCopies(64,"b"))));
   reject(null,()->f.group.confirmRetainedReleased(f.config(),q,g));ck(g.reads==0,"nonce before read");f.unchanged(g);});
  test("personal_physical_recent_change_allowed_by_existing_contract",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);
   g.hook=(x,n)->{if(n==2)x.wire=raw->raw.replace("9010","9011");};ContactsReadOnlyGroup.RetainedCleanupProof p=f.confirm(g);proof(f,g,p);
   ck(new JSONObject(p.evidence()).getJSONObject("public_foreign_recent_history").getBoolean("unrelated_physical_history_changes_observed"),"physical drift recorded");});
  test("proof_cannot_end_other_owner_custody",()->{Fixture f=absent(false,false,false);Gate g=new Gate(f);ContactsReadOnlyGroup.RetainedCleanupProof p=f.confirm(g);
   Fixture other=absent(false,false,false);ProfileDisplayCustody c=new ProfileDisplayCustody();c.beforeCreate();c.unresolved();
   reject("CONTACTS_RETAINED_ORIGINAL_CUSTODY_PROOF_MISSING",()->c.retainedContactsObservedAbsent(other.group,p));
   ck(c.retain()&&!c.known(),"foreign custody unchanged");proof(f,g,p);});
 }
 public static void main(String[]args)throws Exception{
  JSONObject o=new JSONObject().put("schema","hepta.contacts582.released-retained-absence-host.v1").put("phone_operations",0)
   .put("android_binder_runtime",false).put("authored_platform_ports",true).put("actual582_phone_failure_claimed",false).put("full_app_apk_built",false);
  String[] names={"org.trillionnium.hepta.background.ContactsReadOnlyGroup","org.trillionnium.hepta.background.BackgroundDisplayBroker",
   "org.trillionnium.hepta.background.PublicProfileRecentHistory","org.trillionnium.hepta.background.RetainedProfileCleanupAttempt",
   "org.trillionnium.hepta.background.ProfileDisplayCustody","org.trillionnium.hepta.background.ContactsReadOnlyPlan"};JSONArray sources=new JSONArray();
  try{for(int i=0;i<names.length;i++){Class<?> c=Class.forName(names[i],false,ContactsReleasedAbsenceHost.class.getClassLoader());
    Path p=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath(),e=Paths.get(i<2?args[1]:args[2]).toRealPath();
    ck(p.equals(e),"CodeSource "+names[i]);sources.put(new JSONObject().put("class",names[i]).put("path",p.toString()));}
   tests(o);o.put("passed",true);
  }catch(Throwable e){java.io.StringWriter w=new java.io.StringWriter();e.printStackTrace(new java.io.PrintWriter(w));o.put("passed",false).put("failure",e.toString()).put("stack",w.toString());}
  o.put("cases",cases).put("checks",checks).put("original_fixture_checks",ContactsTwoRootLifecycleHost.checks).put("case_results",rows).put("refusals",refusals).put("code_sources",sources);
  Files.write(Paths.get(args[0]),(o.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(new JSONObject().put("passed",o.getBoolean("passed")).put("cases",cases).put("checks",checks)
   .put("original_fixture_checks",ContactsTwoRootLifecycleHost.checks).put("failure",o.opt("failure")).toString());
  if(!o.getBoolean("passed"))System.exit(1);
 }
}
