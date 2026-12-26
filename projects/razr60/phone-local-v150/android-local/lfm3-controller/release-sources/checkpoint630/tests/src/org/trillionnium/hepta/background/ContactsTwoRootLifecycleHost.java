package org.trillionnium.hepta.background;
import java.util.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import org.json.*;
/** Authored native objects driving real Group/History; no Android effect. */
public final class ContactsTwoRootLifecycleHost {
 static final String G="aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",Q="11111111-2222-3333-4444-555555555555",H=String.join("",Collections.nCopies(64,"a"));
 static final int D=403,R=619,L=620,S=3678;static int checks,cases;static final JSONArray RESULTS=new JSONArray();
 interface Body{void run()throws Exception;}
 static void test(String n,Body b)throws Exception{int c=checks;b.run();cases++;RESULTS.put(new JSONObject().put("name",n).put("checks",checks-c));}
 static void bad(String code,Body b)throws Exception{checks++;try{b.run();}catch(Exception e){if(code==null||e.toString().contains(code))return;throw new AssertionError("wrong rejection: "+e+" expected "+code,e);}throw new AssertionError("not rejected: "+code);}
 static void ck(boolean b,String w){checks++;if(!b)throw new AssertionError(w);}
 static ContactsReadOnlyPlan plan(){ProfileIdentity p=new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED);
  return new ContactsReadOnlyPlan(new ExplicitProfileTarget(p,1010142,ContactsReadOnlyPlan.PACKAGE,ContactsReadOnlyPlan.COMPONENT,6,Collections.singletonMap("base",H),Collections.singleton(H)),
   new ContactsReadOnlyComponent(p,1010145,7,Collections.singletonMap("base",H),Collections.singleton(H)));}
 static final class F implements ContactsReadOnlyGroup.Platform{
  ContactsReadOnlyGroup group;String actualActivities=null;boolean actualRows=false;
  final ContactsReadOnlyPlan p=plan();final Object rt=new Object(),lt=new Object(),st=new Object();Object rc,lc;List<Object> cs=new ArrayList<>();
  long now=1000;boolean root,logical,selected,child,display=true,registered,badCookie,badCaller,foreign,stale,throwEffect,rebound,headerChanged,injectForeign,drainOnPause;int removes,deletes;String activityChange="";
  final Object replacement=new Object();
  public ProfileInstallation recheck(boolean b){return p.selected;}
  public void requirePlan(ContactsReadOnlyPlan p,boolean b){ck(p==this.p,"plan unchanged");if(group!=null)ck(group.ioDeadline()>now,"platform deadline belongs to current interval");}
  public void guard(){ck(display,"held display");}
  public long now(){return now;}public long publicHistoryDeadline(){return 61000;}
  public Object newCookie(){Object x=new Object();cs.add(x);return x;}
  public void createRoot(Object c){ck(!root&&c==cs.get(0),"root once");rc=c;root=true;}
  public void bindDeclaredRoot(BackgroundOwnedSingleTask.Task t,Object r,Object l){ck(root&&!registered&&t.token==rt&&r==rc&&l==cs.get(1),"registration");lc=l;registered=true;}
  public void bindRoot(Object r,Object l){throw new AssertionError("generic bind");}
  BackgroundOwnedSingleTask.Task member(int id,Object token,ProfileInstallation who,int parent,List<Object> cookies){return new BackgroundOwnedSingleTask.Task(id,D,10,parent,who.fullUid,who.fullUid,1,token,cookies,who.component,who.component,who.component,who.component,null,true,true);}
  BackgroundOwnedSingleTask.Task anchor(){List<Object> a=new ArrayList<>();a.add(rc);if(selected&&!logical||logical&&child)a.add(lc);
   ProfileInstallation top=logical&&child?p.logical:selected?p.selected:null;
   return new BackgroundOwnedSingleTask.Task(R,D,0,-1,0,top==null?-1:top.fullUid,top==null?0:(selected?1:0)+(logical&&child?1:0),rt,a,null,top==null?null:top.component,top==null?null:top.component,null,null,top!=null,top!=null);}
  BackgroundOwnedSingleTask.Task logical(){return member(L,rebound?replacement:lt,p.logical,child?R:-1,Collections.singletonList(badCookie?new Object():lc));}
  BackgroundOwnedSingleTask.Task selected(){return member(S,st,p.selected,R,logical&&!child?Collections.emptyList():Collections.singletonList(lc));}
  public List<BackgroundOwnedSingleTask.Task> roots(){List<BackgroundOwnedSingleTask.Task>a=new ArrayList<>();if(root)a.add(anchor());if(logical&&!child)a.add(logical());return a;}
  public List<BackgroundOwnedSingleTask.Task> children(Object t){ck(t==rt,"only organizer root children");List<BackgroundOwnedSingleTask.Task>a=new ArrayList<>();if(selected)a.add(selected());if(logical&&child)a.add(logical());return a;}
  ProfileTaskPolicy.Root global(BackgroundOwnedSingleTask.Task t,int[] ids,int[] users,String[] names)throws Exception{int[][]b=new int[ids.length][];for(int i=0;i<b.length;i++)b[i]=new int[]{0,0,720,1280};
   return new ProfileTaskPolicy.Root(t.id,t.display,t.user,t.activities,t.visible,t.base,t.top,ids,users,names,b);}
  public ProfileTaskPolicy.Snapshot currentHistorySnapshot()throws Exception{
   List<ProfileTaskPolicy.Root>a=new ArrayList<>();a.add(new ProfileTaskPolicy.Root(10,0,0,0,false,null,null,new int[]{10},new int[]{0},new String[]{"unknown"},new int[][]{{0,0,720,1280}}));
   if(root){List<BackgroundOwnedSingleTask.Task> c=children(rt);int[]ids=new int[c.isEmpty()?1:c.size()],us=new int[ids.length];String[]ns=new String[ids.length];
    if(c.isEmpty()){ids[0]=R;us[0]=0;ns[0]="unknown";}else for(int i=0;i<c.size();i++){ids[i]=c.get(i).id;us[i]=10;ns[i]=c.get(i).intentComponent;}a.add(global(anchor(),ids,us,ns));}
   if(logical&&!child)a.add(global(logical(),new int[]{L},new int[]{10},new String[]{p.logical.component}));
   if(foreign)a.add(new ProfileTaskPolicy.Root(900,D,10,0,false,null,null,new int[]{900},new int[]{10},new String[]{"unknown"},new int[][]{{0,0,720,1280}}));
   return new ProfileTaskPolicy.Snapshot(a).withPhysicalActivityReader(until->activities());}
  public ProfileTaskPolicy.Snapshot snapshot()throws Exception{return currentHistorySnapshot();}
  public ProfileTaskPolicy.Recents recents(){throw new AssertionError("raw recents required");}
  String recent(ProfileInstallation w,int id,int parent,String label,boolean l,int index){if(actualRows&&l)label="1eadaaa";return
   "  * Recent #"+index+": Task{"+label+" #"+id+" type=standard A="+w.fullUid+":"+w.packageName+"}\n"+
   "    userId=10 effectiveUid=u10a"+(w.fullUid%100000-10000)+" mCallingUid="+(l?(badCaller?1010143:p.selected.fullUid):10481)+" mUserSetupComplete=true mCallingPackage="+(l?p.selected.packageName:"org.trillionnium.hepta.local")+" mCallingFeatureId=null\n"+
   "    affinity="+w.fullUid+":"+w.packageName+"\n    intent={act=android.intent.action."+(l?"CONTACT":"MAIN cat=[android.intent.category.LAUNCHER]")+" flg=0x"+(l?"10000000":"18000000")+" cmp="+w.component+"}\n"+
   "    mActivityComponent="+w.component+"\n    autoRemoveRecents=false isPersistable=true activityType=1\n"+
   "    Activities=[ActivityRecord{"+(actualRows&&l?"148889983":"def"+id)+" u10 "+w.component+" t"+id+"}]\n"+
   "    taskId="+id+" rootTaskId="+(parent==-1?id:parent)+"\n    mHasBeenVisible=true\n    lastActiveTime=1000 (inactive for 0s)\n    lastDisplayId="+D+"\n";}
  String personal(){return "  * Recent #0: Task{fed #9010 type=standard A=10123:example.personal}\n"+
   "    userId=0 effectiveUid=u0a123 mCallingUid=1000 mUserSetupComplete=true mCallingPackage=example.launcher mCallingFeatureId=null\n"+
   "    affinity=10123:example.personal\n    intent={flg=0x10000000 cmp=example.personal/.MainActivity}\n"+
   "    mActivityComponent=example.personal/.MainActivity\n    autoRemoveRecents=false isPersistable=true activityType=1\n"+
   "    Activities=[]\n    taskId=9010 rootTaskId=9010\n    lastActiveTime=1000 (inactive for 0s)\n    lastDisplayId=0\n";}
  public String publicRecentsDump(){if(stale)now+=1501;return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"+
   "mRecentsUid=10020\nmRecentsComponent=ComponentInfo{example.launcher/example.launcher."+(headerChanged?"Other":"Recents")+"}\n"+
   "mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n  Recent tasks:\n"+personal()+
   (selected?recent(p.selected,S,R,"abc1",false,1):"")+(logical?recent(p.logical,L,child?R:-1,"abc2",true,selected?2:1):"")+
   "  Visible recent tasks (most recent first):\n"+
   "  * RecentTaskInfo #0: \n    id=9010 userId=0 hasTask=false lastActiveTime=1000\n"+
   "    baseIntent=Intent { flg=0x10000000 cmp=example.personal/.MainActivity }\n"+
   "    isExcluded=false activityType=standard windowingMode=fullscreen\n    lastDisplayId=0\n";}
  String activities(){if(actualActivities!=null)return actualActivities;String a="ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\nDisplay #0 (activities from top to bottom):\n  * Task{abc0 #10 type=undefined}\nDisplay #"+D+" (activities from top to bottom):\n";
   if(logical&&!child)a+="  * Task{abc2 #"+L+" type=standard A="+p.logical.fullUid+":"+p.logical.packageName+"}\n"+
    "    * Hist  #0: ActivityRecord{def"+L+" u10 "+p.logical.component+" t"+L+"}\n"+
    "      launchedFromUid="+(badCaller?1010143:p.selected.fullUid)+" launchedFromPackage="+p.selected.packageName+" launchedFromFeature=null userId=10\n"+
    "      Intent { act=android.intent.action.CONTACT flg=0x10000000 cmp="+p.logical.component+" }\n"+
    "      rootOfTask=true task=Task{abc2 #"+L+" type=standard A="+p.logical.fullUid+":"+p.logical.packageName+"}\n"+
    "      mLaunchRootTask=WCT{RemoteToken{abc3 Task{abc1 #"+R+" type=undefined}}}\n";
   if(root)a+="  * Task{abc1 #"+R+" type=undefined}\n";
   a+="ActivityTaskSupervisor state:\n  TaskOrganizerController:\n  SleepTokens=[]\n";
   if(activityChange.equals("missing_caller"))a=a.replace("launchedFromUid=","unknownCaller=");
   if(activityChange.equals("wrong_action"))a=a.replace("action.CONTACT","action.VIEW");
   if(activityChange.equals("missing_footer"))a=a.replace("  SleepTokens=[]\n","");
   if(activityChange.equals("duplicate_display"))a=a.replace("ActivityTaskSupervisor state:","Display #"+D+" (activities from top to bottom):\nActivityTaskSupervisor state:");
   if(activityChange.equals("partial_root"))a=a.replace("ActivityTaskSupervisor state:","  * Task{broken\nActivityTaskSupervisor state:");
   return a;}
  public void removeLeaf(Object t){throw new AssertionError("unguarded remove");}
  public void removeLeaf(Object t,ProfileOwnedTask.CleanupEffectCheck c)throws Exception{ck(t==lt&&logical||t==st&&selected,"held member");if(injectForeign)foreign=true;c.check();removes++;if(throwEffect)throw new IllegalStateException("AUTHORED_UNKNOWN_RETURN");if(t==lt)logical=false;else selected=false;now++;}
  public boolean deleteRoot(Object t){throw new AssertionError("unguarded root");}
  public boolean deleteRoot(Object t,ProfileOwnedTask.CleanupEffectCheck c)throws Exception{ck(t==rt&&root&&!logical&&!selected,"empty root");c.check();deletes++;root=false;now++;return true;}
  public void pause(){now+=10;if(drainOnPause){logical=false;selected=false;}}
 }
 static final class Run{final F f=new F();final PublicProfileRecentHistory.Baseline h;final ContactsReadOnlyGroup g;final PublicOwnGroupPolicy.Scope scope;
  Run()throws Exception{this(true);}
  Run(boolean scoped)throws Exception{scope=new PublicOwnGroupPolicy.Scope("11111111111111111111111111111111",H,G,10481,f.p.selected,1000,61000,86);
   h=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(f.publicRecentsDump(),f.p.selected),f.now);
   g=new ContactsReadOnlyGroup(f,f.p,G,Q,D,h,scoped?scope.sha256:null);f.group=g;g.prepare();g.beforeDispatch();g.accepted(0);}}

 static BrokerProtocol.Config config(Run r)throws Exception{return BrokerProtocol.Config.parse(new String[]{
  "--socket","hepta-bg-"+G,"--owner-uid","10481","--generation",G,"--allowed-packages",r.f.p.selected.packageName,
  "--ttl-ms","60000","--expires-elapsed-ms","61000","--explicit-profile-target-v2",r.f.p.selected.wire(),
  "--public-own-group-scope",r.scope.wire(),"--retained-cleanup-token-sha256",ProfileIdentity.sha(H)});}
 static BrokerProtocol.RetainedCleanupRequest request(Run r)throws Exception{return BrokerProtocol.RetainedCleanupRequest.parse(
  new JSONObject().put("version",2).put("op","cleanup_retained_explicit_readonly").put("request_id",Q).put("generation",G)
   .put("task_id",r.scope.taskId).put("display_scope_sha256",r.scope.sha256).put("profile_target_sha256",r.f.p.selected.sha256)
   .put("nonce",H).put("started_elapsed_ms",r.f.now).put("deadline_elapsed_ms",r.f.now+10000).toString().getBytes(StandardCharsets.UTF_8));}
 static final class VD implements ContactsReadOnlyGroup.RetiredDisplay{
  final Run r;int releases;long until;VD(Run r){this.r=r;}
  public void beginFreshSample(long a,long z){ck(a==r.f.now&&z-a<=1500&&z>a,"fixed sample");ck(r.g.ioDeadline()==z&&z>r.f.now,"retained ioDeadline uses new sample");until=z;}
  public void requireState(boolean before){ck(r.f.now<until&&r.f.display==before,"original display object state");}
  public void releaseOriginalHandle(long a,long z){ck(releases==0&&r.f.display&&!r.f.logical&&!r.f.selected&&!r.f.root&&r.f.now-a<1500&&r.f.now<z,"exact display after task absence");releases++;r.f.display=false;r.f.now++;}
  public void awaitAbsent(){ck(!r.f.display,"display absent");}
  public boolean physicalPresentationChanged(){return false;}
 }
 static void normalClose(Run r)throws Exception{r.g.beginClose(r.f.now,61000,()->true);r.g.retire(r.f.now+1400);r.g.prepareDisplayRelease();r.g.claimDisplay();r.f.display=false;r.f.now++;r.g.returnedDisplay();r.g.finalAbsence();}
 static String rawActivities;
 static void runTests(JSONObject out)throws Exception{
  test("two_roots_full_observe_window_retire",()->{Run r=new Run();r.f.logical=true;ck(r.g.observe(),"ready");
   WindowOwnership w=r.g.window(7,L,11000);ck(w.parentTaskId==-1&&w.anchorRootId==R,"actual parent");normalClose(r);
   ck(r.f.removes==1&&r.f.deletes==1&&r.g.cleanupKnown(),"once cleanup");out.put("cleanup",new JSONObject(r.g.cleanupEvidence())).put("window",new JSONObject(w.evidence()));
   bad("CONTACTS_RETIRE_ONCE",()->r.g.retire(r.f.now+1400));ck(r.f.removes==1,"normal effect not repeated");});
  test("old_single_root_logical_child_keeps_v1",()->{Run r=new Run();r.f.child=true;r.f.logical=true;ck(r.g.observe(),"old ready");
   WindowOwnership w=r.g.window(7,L,11000);ck(w.memberRole==null&&w.parentTaskId==R,"v1 real child");normalClose(r);
   ck(r.g.cleanupEvidence().get("schema").equals("hepta.contacts-readonly-cleanup.v1"),"v1 cleanup schema");});
  test("selected_cookie_transfers_once_to_independent_root",()->{Run r=new Run();r.f.selected=true;ck(!r.g.observe(),"selected alone not logical ready");
   r.f.logical=true;ck(r.g.observe(),"handoff ready");WindowOwnership w=r.g.window(7,L,11000);ck(w.parentTaskId==-1,"not reparented");
   normalClose(r);ck(r.f.removes==2&&r.f.deletes==1,"two actual members once");
   ck(Boolean.TRUE.equals(((Map<?,?>)r.g.cleanupEvidence().get("launch_root")).get("cookie_handoff_observed")),"handoff recorded");});
  test("matching_package_without_original_cookie_rejected",()->{Run r=new Run();r.f.logical=true;r.f.badCookie=true;bad("CONTACTS_LOGICAL_ROOT_LOCATION_OR_COOKIE",()->r.g.observe());ck(r.f.removes==0,"no effect");});
  test("same_task_id_different_binder_rejected",()->{Run r=new Run();r.f.logical=true;r.g.observe();r.f.rebound=true;bad("CONTACTS_LOGICAL_ROOT_REBOUND",()->r.g.observe());ck(r.f.removes==0,"no rebound effect");});
  test("wrong_full_caller_rejected",()->{Run r=new Run();r.f.logical=true;r.f.badCaller=true;bad("CONTACTS_ACTIVITY_CALLER",()->r.g.observe());ck(r.f.removes==0,"no effect");});
  for(String change:new String[]{"missing_caller","wrong_action","missing_footer","duplicate_display","partial_root"})test("complete_activity_"+change+"_rejected",()->{
   Run r=new Run();r.f.logical=true;r.f.activityChange=change;bad("CONTACTS_ACTIVIT",()->r.g.observe());ck(r.f.removes==0,"no effect");});
  test("complete_global_foreign_root_veto",()->{Run r=new Run();r.f.logical=true;r.f.foreign=true;bad(null,()->r.g.observe());ck(r.f.removes==0,"no foreign effect");});
  test("sample_1500ms_bound_preserved",()->{Run r=new Run();r.f.logical=true;r.f.stale=true;bad("CONTACTS",()->r.g.observe());ck(r.f.removes==0,"stale no effect");});
  test("foreign_root_appearing_in_final_effect_bracket_rejected",()->{Run r=new Run();r.f.logical=true;r.g.observe();r.f.injectForeign=true;
   r.g.beginClose(r.f.now,61000,()->true);bad("CONTACTS_EFFECT_FOREIGN_ROOT",()->r.g.retire(r.f.now+1400));ck(r.f.removes==0&&r.f.deletes==0,"zero effects after final guard refusal");});
  test("unscoped_legacy_constructor_cannot_adopt_independent_root",()->{Run r=new Run(false);r.f.logical=true;
   bad("CONTACTS_LOGICAL_ROOT_LOCATION_OR_COOKIE",()->r.g.observe());ck(r.f.removes==0,"no unscoped adoption");});
  test("complete_actual_r8_activities_format_with_authored_binders",()->{Run r=new Run();r.f.logical=true;r.f.actualRows=true;r.f.actualActivities=rawActivities;
   ck(r.g.observe(),"actual full raw activity shape");WindowOwnership w=r.g.window(7,L,11000);ck(w.parentTaskId==-1&&w.anchorRootId==R,"raw root is not a child");
   out.put("actual_r8_activities_sha256",ProfileIdentity.sha(rawActivities)).put("actual_r8_native_binder_identities_authored",true);});
  test("actual_r8_original_caller_mutation_rejected",()->{Run r=new Run();r.f.logical=true;r.f.actualRows=true;
   r.f.actualActivities=rawActivities.replace("launchedFromUid=1010142","launchedFromUid=1010143");bad("CONTACTS_ACTIVITY_CALLER",()->r.g.observe());});
  test("retained_independent_interval_keeps_original_latch",()->{Run r=new Run();r.f.logical=true;r.g.observe();r.f.headerChanged=true;
   bad("PUBLIC_HISTORY",()->r.g.verifyHistory());r.f.headerChanged=false;r.g.fail();Map<String,Object> old=r.g.cleanupEvidence();
   r.f.now=64000;VD d=new VD(r);BrokerProtocol.Config c=config(r);BrokerProtocol.RetainedCleanupRequest q=request(r);
   RetainedProfileCleanupAttempt a=new RetainedProfileCleanupAttempt(c,()->r.f.now);a.claim(q,10481);a.runContacts(r.g,v->r.g.cleanupRetained(c,v,d));
   ContactsReadOnlyGroup.RetainedCleanupProof proof=a.completedContactsProof();ck(proof!=null&&r.g.ownsRetainedCleanupProof(proof),"typed original owner proof");
   ck(old.equals(r.g.cleanupEvidence())&&!r.g.cleanupKnown(),"old cleanup still unknown");ck(d.releases==1&&r.f.removes==1&&r.f.deletes==1,"once current effects");
   ProfileDisplayCustody custody=new ProfileDisplayCustody();custody.beforeCreate();custody.unresolved();
   bad("CONTACTS_RETAINED_ORIGINAL_CUSTODY_PROOF_MISSING",()->custody.retainedContactsObservedAbsent(new Run().g,proof));
   custody.retainedContactsObservedAbsent(r.g,proof);ck(!custody.retain()&&custody.known(),"only live custody ends");
   bad("CONTACTS_RETAINED_ORIGINAL_OWNER_REQUIRED",()->r.g.cleanupRetained(c,q,d));bad("ALREADY",()->a.runContacts(r.g,v->proof));
   out.put("retained_attempt",new JSONObject(a.evidence()));});
  test("retained_cannot_start_before_original_expiry",()->{Run r=new Run();r.f.logical=true;r.g.observe();r.g.fail();
   bad("BUSINESS_NOT_EXPIRED",()->r.g.cleanupRetained(config(r),request(r),new VD(r)));ck(r.f.removes==0,"no early effect");});
  test("original_entered_unknown_effect_is_not_reissued",()->{Run r=new Run();r.f.logical=true;r.g.observe();r.f.throwEffect=true;
   r.g.beginClose(r.f.now,61000,()->true);bad("AUTHORED_UNKNOWN_RETURN",()->r.g.retire(r.f.now+1400));ck(r.f.removes==1,"one original entered");
   r.f.throwEffect=false;r.f.now=64000;bad("CONTACTS",()->r.g.cleanupRetained(config(r),request(r),new VD(r)));
   ck(r.f.removes==1&&r.f.deletes==0&&r.f.display,"unknown previous effect no retry");});
  test("original_entered_effect_may_only_naturally_drain",()->{Run r=new Run();r.f.logical=true;r.g.observe();r.f.throwEffect=true;
   r.g.beginClose(r.f.now,61000,()->true);bad("AUTHORED_UNKNOWN_RETURN",()->r.g.retire(r.f.now+1400));
   Map<String,Object> old=r.g.cleanupEvidence();r.f.throwEffect=false;r.f.drainOnPause=true;r.f.now=64000;VD d=new VD(r);
   ContactsReadOnlyGroup.RetainedCleanupProof proof=r.g.cleanupRetained(config(r),request(r),d);
   ck(proof!=null&&r.f.removes==1&&d.releases==1&&old.equals(r.g.cleanupEvidence()),"drain confirmed without replay");});
 }
 public static void main(String[]args)throws Exception{JSONObject o=new JSONObject().put("schema","hepta.contacts-two-root.lifecycle-host.v1").put("phone_actions",0).put("android_runtime",false).put("native_binders_authored",true);
  try{rawActivities=new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8);runTests(o);o.put("passed",true);}catch(Throwable t){java.io.StringWriter w=new java.io.StringWriter();t.printStackTrace(new java.io.PrintWriter(w));o.put("passed",false).put("failure",t.toString()).put("stack",w.toString());}
  o.put("checks",checks).put("case_count",cases).put("cases",RESULTS);Files.write(Paths.get(args[0]),(o.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(o.toString());if(!o.getBoolean("passed"))System.exit(1);}
}
