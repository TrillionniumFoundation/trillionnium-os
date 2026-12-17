package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.*;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;

/** Original phone A/B census replay and explicitly authored host clock controls.
 * Detached carriers are used ONLY for denial/classification checks. They are not
 * Session capabilities, Android window evidence or a simulated phone dispatch. */
public final class NativeFinalCensusActualReplay {
    static final String HISTORY="7a25e7610e364b9c885e0c08a4e73b85-form-history.json";
    static final String HISTORY_SHA="813732bf572b581aff69d9fbb5e1d1bbfe0e6417de985eb39733b823509f9e35";
    static final String ACTION="step-04-action.json";
    static final String PKG="ctrip.android.view";
    static final String OWNER="在携程查询2026-12-12北京到上海的单程机票，1位成人。";
    static final String GEN="12345678-1234-4234-8234-123456789abc";
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions;static boolean candidate;
    static NativeActionSnapshotCheck.Snapshot before,paired;
    static JSONObject record,originalGuard,actualAction;static String operation,run,actionSha;
    static long first,issued,deadline;static Object unsafe;
    interface Work {void run()throws Exception;}
    static void ok(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    static void one(String name,Work w){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);int n=assertions;
        try{w.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false);r.put("error",e.toString());e.printStackTrace();}
        r.put("assertions",assertions-n);cases.add(r);
    }
    static String hash(String s){return NativeActionSnapshotCheck.hash(s);}
    static String id(String s){return hash(s).substring(0,32);}
    static Object value(Object x)throws Exception{
        if(x==JSONObject.NULL)return null;
        if(x instanceof JSONObject){Map<String,Object> m=new TreeMap<String,Object>();JSONObject j=(JSONObject)x;
            for(Iterator<String> it=j.keys();it.hasNext();){String k=it.next();m.put(k,value(j.get(k)));}return m;}
        if(x instanceof JSONArray){List<Object> a=new ArrayList<Object>();JSONArray j=(JSONArray)x;for(int i=0;i<j.length();i++)a.add(value(j.get(i)));return a;}
        if(x instanceof String||x instanceof Boolean||x instanceof Integer||x instanceof Long)return x;
        throw new IllegalArgumentException("unsupported fixture value "+x);
    }
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object x){return (Map<String,Object>)x;}
    static JSONObject read(Path p)throws Exception{return new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8));}
    static NativeActionSnapshotCheck.Snapshot snapshot(JSONObject j)throws Exception{
        List<NativeActionSnapshotCheck.Node> rows=new ArrayList<NativeActionSnapshotCheck.Node>();
        JSONArray a=j.getJSONArray("nodes");for(int i=0;i<a.length();i++)rows.add(new NativeActionSnapshotCheck.Node(map(value(a.getJSONObject(i)))));
        NativeActionSnapshotCheck.Snapshot s=new NativeActionSnapshotCheck.Snapshot(map(value(j.getJSONObject("envelope"))),rows);
        ok(s.sha.equals(j.getString("snapshot_sha256")),"exact original census SHA");return s;
    }
    static NativeActionSnapshotCheck.Snapshot at(NativeActionSnapshotCheck.Snapshot s,long clock){
        Map<String,Object> e=new TreeMap<String,Object>(s.env);e.put("captured_elapsed_ms",clock);
        return new NativeActionSnapshotCheck.Snapshot(e,new ArrayList<NativeActionSnapshotCheck.Node>(s.nodes.values()));
    }
    static NativeActionSnapshotCheck.Snapshot env(NativeActionSnapshotCheck.Snapshot s,String k,Object v){
        Map<String,Object> e=new TreeMap<String,Object>(s.env);e.put(k,v);
        return new NativeActionSnapshotCheck.Snapshot(e,new ArrayList<NativeActionSnapshotCheck.Node>(s.nodes.values()));
    }
    static NativeActionSnapshotCheck.Snapshot node(NativeActionSnapshotCheck.Snapshot s,String path,String k,Object v){
        List<NativeActionSnapshotCheck.Node> rows=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(NativeActionSnapshotCheck.Node n:s.nodes.values()){if(!path.equals(n.path)){rows.add(n);continue;}
            Map<String,Object> changed=new TreeMap<String,Object>(n.v);changed.put(k,v);rows.add(new NativeActionSnapshotCheck.Node(changed));}
        return new NativeActionSnapshotCheck.Snapshot(s.env,rows);
    }
    static NativeActionSnapshotCheck.Intent intent(String purpose,long start,long end){
        String path=NativeActionSnapshotCheck.YEAR.equals(purpose)?"0/0/2/5":"0/0/2/13";
        NativeActionSnapshotCheck.Node n=before.node(path);Map<String,Object> identity=new TreeMap<String,Object>();
        for(String k:NativeActionSnapshotCheck.PROFILE_AUTHORITY)identity.put(k,before.env.get(k));
        // A QUERY history below is explicitly a pure-comparator control. It is
        // never passed into a Session or accepted as actual phone year history.
        return new NativeActionSnapshotCheck.Intent(purpose,PKG,path,n.label,(String)n.v.get("ref_signature_sha256"),
                run,NativeActionSnapshotCheck.YEAR.equals(purpose)?"n33":"n9999",actionSha,
                NativeActionSnapshotCheck.QUERY.equals(purpose)?hash("host-only-not-a-query-history-permit"):null,identity,start,end);
    }
    static Map<String,Object> accepted(NativeActionSnapshotCheck.Intent in,NativeActionSnapshotCheck.Snapshot fresh,long now){
        Map<String,Object> p=NativeActionSnapshotCheck.compare(in,before,fresh,now);
        ok(Boolean.FALSE.equals(p.get("grants_dispatch")),"pure comparison never grants dispatch");
        ok(Boolean.FALSE.equals(p.get("business_verified")),"pure comparison never verifies business");
        return p;
    }
    static String refusal(NativeActionSnapshotCheck.Intent in,NativeActionSnapshotCheck.Snapshot fresh,long now,String wanted){
        try{NativeActionSnapshotCheck.compare(in,before,fresh,now);throw new AssertionError("comparison unexpectedly accepted");}
        catch(IllegalArgumentException e){ok(e.getMessage().contains(wanted),"original comparison veto: "+e.getMessage());return e.getMessage();}
    }
    static Map<String,Object> clocks(NativeActionSnapshotCheck.Intent in,NativeActionSnapshotCheck.Snapshot fresh,long now,String reason){
        Map<String,Object> c=NativeActionSnapshotCheck.clockRejectionEvidence(in,before,fresh,now,operation,reason);
        ok(NativeActionSnapshotCheck.MAX_CLOCK_DIAGNOSTIC_BYTES==4096,"independent fixed 4KiB budget");
        ok(new JSONObject(c).toString().getBytes(StandardCharsets.UTF_8).length<=4096,"actual JSONObject UTF8 bound");
        for(String k:Arrays.asList("grants_dispatch","business_verified","changes_deadline","clock_resampled","original_capture_clock_replaced"))
            ok(Boolean.FALSE.equals(c.get(k)),"diagnostic has no authority: "+k);
        ok(Long.valueOf(now).equals(c.get("compared_elapsed_ms")),"same comparison timestamp, not resampled");
        ok(Long.valueOf(first).equals(c.get("original_census_captured_elapsed_ms")),"original census timestamp retained");
        ok(Long.valueOf(in.deadline).equals(c.get("original_action_deadline_elapsed_ms")),"original deadline retained");
        Map<String,Object> b=map(c.get("clock_conditions"));long last=((Number)fresh.env.get("captured_elapsed_ms")).longValue();
        ok(Boolean.valueOf(first<=in.started).equals(b.get("original_capture_at_or_before_issue")),"exact predicate 1");
        ok(Boolean.valueOf(in.started<=last).equals(b.get("issue_at_or_before_fresh_capture")),"exact predicate 2");
        ok(Boolean.valueOf(last<=now).equals(b.get("fresh_capture_at_or_before_comparison")),"exact predicate 3");
        ok(Boolean.valueOf(now<in.deadline).equals(b.get("comparison_before_original_deadline")),"exact predicate 4");
        ok(Boolean.valueOf(now-first<=90000).equals(b.get("original_capture_age_at_most_90000_ms")),"exact predicate 5");
        ok(Boolean.valueOf(first<=in.started&&in.started<=last&&last<=now&&now<in.deadline&&now-first<=90000)
                .equals(c.get("all_clock_conditions_hold")),"exact compound predicate");
        ok(hash(reason).equals(c.get("comparison_refusal_sha256")),"exact refusal hash");
        return c;
    }
    static void deniedClock(String name,long start,long freshAt,long now,String falseKey)throws Exception{
        one(name,()->{NativeActionSnapshotCheck.Intent in=intent(NativeActionSnapshotCheck.YEAR,start,start+8000);
            NativeActionSnapshotCheck.Snapshot fresh=at(paired,freshAt);String reason=refusal(in,fresh,now,"original age/deadline/clock");
            if(candidate){Map<String,Object> c=clocks(in,fresh,now,reason);
                ok(Boolean.TRUE.equals(c.get("original_clock_veto")),"original need exception message retained");
                ok(Boolean.FALSE.equals(map(c.get("clock_conditions")).get(falseKey)),"specific false clock predicate");}
        });
    }
    static void core()throws Exception{
        one("unmodified_phone_pair_complete_and_exact_hashes",()->{
            ok(before.nodes.size()==281&&paired.nodes.size()==281,"full 281-node pair, no retained subset");
            ok("2729dbb0da235e19153dab9b94204a9e877f00c3298361fe752db63eb372d54a".equals(before.sha),"actual source SHA");
            ok("93aad1c29e37a12609cde6163b89556b3598138a2c9288864406ab23fbd76f61".equals(paired.sha),"actual paired SHA");
            ok(first==2152717596L&&issued==2152805107L&&deadline==2152813107L,"original recorded source/issue/deadline");
            ok(!record.getBoolean("accepted")&&!record.getBoolean("dispatched"),"actual failure has no accepted/dispatched action");
            ok(!record.getJSONObject("action_execution").getBoolean("effect_entered"),"actual no effect");
            ok(!record.getJSONObject("action_execution").has("native_action_rejection_census"),"old full rejection diagnostic was absent, no cause invented");
        });
        for(String purpose:Arrays.asList(NativeActionSnapshotCheck.YEAR,NativeActionSnapshotCheck.QUERY))one("actual_pair_semantics_"+purpose,()->{
            long last=((Number)paired.env.get("captured_elapsed_ms")).longValue();
            Map<String,Object> p=accepted(intent(purpose,first+1,first+8001),paired,last+1);
            ok(Boolean.FALSE.equals(p.get("query_history_proved_by_comparator")),"query history not inferred from snapshot");
        });
        one("authored_final_compare_at_exact_90000_boundary_still_allowed",()->{
            NativeActionSnapshotCheck.Intent in=intent(NativeActionSnapshotCheck.YEAR,issued,deadline);
            NativeActionSnapshotCheck.Snapshot fresh=at(paired,first+89000);
            accepted(in,fresh,first+90000);
        });
        deniedClock("authored_final_compare_one_ms_after_original_age_refuses",issued,first+89000,first+90001,
                "original_capture_age_at_most_90000_ms");
        one("authored_final_compare_one_ms_before_deadline_allowed",()->{
            NativeActionSnapshotCheck.Intent in=intent(NativeActionSnapshotCheck.YEAR,first+100,first+8100);
            accepted(in,at(paired,first+1000),first+8099);
        });
        deniedClock("authored_final_compare_at_original_deadline_refuses",first+100,first+1000,first+8100,
                "comparison_before_original_deadline");
        deniedClock("original_capture_after_issue_refuses",first-1,first+100,first+101,
                "original_capture_at_or_before_issue");
        deniedClock("fresh_capture_before_original_issue_refuses",first+2000,first+1000,first+2001,
                "issue_at_or_before_fresh_capture");
        deniedClock("comparison_clock_before_fresh_capture_refuses",first+1,first+1000,first+999,
                "fresh_capture_at_or_before_comparison");
        one("original_deadline_cannot_be_extended_past_8000",()->{
            try{intent(NativeActionSnapshotCheck.YEAR,first+1,first+8002);throw new AssertionError("extended deadline");}
            catch(IllegalArgumentException e){ok("original action deadline".equals(e.getMessage()),"unchanged original 8s constructor");}
        });
        one("other_task_same_scene_refuses",()->{
            refusal(intent(NativeActionSnapshotCheck.YEAR,first+1,first+8001),env(paired,"task_id",id("another-task")),first+2000,"binding changed: task_id");
        });
        one("other_profile_task_same_scene_refuses",()->{
            refusal(intent(NativeActionSnapshotCheck.YEAR,first+1,first+8001),env(paired,"profile_task_id",1000053),first+2000,"binding changed: profile_task_id");
        });
        one("changed_window_metadata_refuses_with_valid_clocks",()->{
            NativeActionSnapshotCheck.Intent in=intent(NativeActionSnapshotCheck.YEAR,first+1,first+8001);
            NativeActionSnapshotCheck.Snapshot fresh=env(paired,"window_metadata_sha256",hash("changed-current-window"));
            String why=refusal(in,fresh,first+2000,"window/display/IME/authority differs");
            if(candidate){Map<String,Object> c=clocks(in,fresh,first+2000,why);ok(Boolean.TRUE.equals(c.get("all_clock_conditions_hold")),"semantic refusal not mislabelled as clock failure");ok(Boolean.FALSE.equals(c.get("original_clock_veto")),"real reason hashed, clock veto false");}
        });
        one("changed_original_date_target_refuses",()->{
            refusal(intent(NativeActionSnapshotCheck.YEAR,first+1,first+8001),node(paired,"0/0/2/5","text","12月11日后天"),first+2000,"target facts changed");
        });
        one("hidden_date_target_refuses",()->{
            refusal(intent(NativeActionSnapshotCheck.YEAR,first+1,first+8001),node(paired,"0/0/2/5","visible",false),first+2000,"original target/ref/label");
        });
        one("changed_protected_departure_city_refuses",()->{
            String path=null;for(NativeActionSnapshotCheck.Node n:paired.nodes.values())if(n.view.equals(PKG+":id/tv_depart_city"))path=n.path;
            ok(path!=null,"actual protected city found");NativeActionSnapshotCheck.Snapshot fresh=node(paired,path,"text","广州");
            try{NativeActionSnapshotCheck.compare(intent(NativeActionSnapshotCheck.YEAR,first+1,first+8001),before,fresh,first+2000);throw new AssertionError("changed city accepted");}
            catch(IllegalArgumentException e){ok(!"original age/deadline/clock".equals(e.getMessage()),"full semantic protection still rejects valid-clock scene");}
        });
        one("incomplete_pending_census_not_promoted",()->{
            try{env(paired,"pending",1);throw new AssertionError("partial graph admitted");}
            catch(IllegalArgumentException e){ok("collection omitted pending".equals(e.getMessage()),"complete census required");}
        });
        one("visible_ime_not_promoted",()->{
            try{env(paired,"ime_visibility","visible");throw new AssertionError("visible IME admitted");}
            catch(IllegalArgumentException e){ok(e.getMessage().contains("actual complete census/known hidden IME"),"original IME veto");}
        });
    }
    static Field field(Class<?> t,String n)throws Exception{for(Class<?> c=t;c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(n);f.setAccessible(true);return f;}catch(NoSuchFieldException e){}throw new NoSuchFieldException(n);}
    static Object empty(Class<?> c)throws Exception{return unsafe.getClass().getMethod("allocateInstance",Class.class).invoke(unsafe,c);}
    static void set(Object o,String n,Object v)throws Exception{field(o.getClass(),n).set(o,v);}
    static Object get(Object o,String n)throws Exception{return field(o.getClass(),n).get(o);}
    static Class<?> serviceType(String n)throws Exception{return Class.forName(HeptaAccessibilityService.class.getName()+"$"+n);}
    static Object call(Object o,Class<?> c,String n,Class<?>[] t,Object...v)throws Exception{
        Method m=c.getDeclaredMethod(n,t);m.setAccessible(true);
        try{return m.invoke(o,v);}catch(InvocationTargetException e){Throwable x=e.getCause();if(x instanceof Exception)throw (Exception)x;if(x instanceof Error)throw (Error)x;throw e;}
    }
    static ActionDecision action(String type)throws Exception{
        ActionDecision a=ActionDecision.parse(actualAction.toString(),ActionDecision.IME_ACTION_SCHEMA);
        // An adversarial detached carrier. No parsed model command is modified in production.
        if(!"click".equals(type))set(a,"action",type);return a;
    }
    static NativeAppSession detachedSession(ActionDecision action,String purpose)throws Exception{
        ProfileTarget p=new ProfileTarget(new ProfileIdentity(10,10L,0,ProfileIdentity.MANAGED),1010367,PKG,PKG+"/SyntheticActivity",
                NativeCtripFlightPage.VERSION_CODE,Collections.singletonMap("base",NativeCtripFlightPage.BASE_APK_SHA256),Collections.singleton(hash("synthetic-signer")));
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveExplicitSelection(OWNER,PKG,Collections.singleton(PKG),p);
        BackgroundSession.Selection selected=new BackgroundSession.Selection(target,true,false);
        TaskAuthorization.Gate auth=TaskAuthorization.parse(OWNER).forExecutionSelection(selected).bind(id("detached-guard-negative"));
        NativeAppSession s=new NativeAppSession(auth.taskId,auth,selected,new NativeAppEvidence.Installed(p),
                NativeAppObservation.selectionSha(selected),GEN,7,()->{},(n,v)->{});
        NativeAppEvidence.Frame frame=(NativeAppEvidence.Frame)empty(NativeAppEvidence.Frame.class);set(frame,"observationId",action.observationId);
        NativeAppDomain domain=(NativeAppDomain)empty(NativeAppDomain.class);set(domain,"frame",frame);set(s,"current",domain);
        Class<?> a=Class.forName(NativeAppSession.class.getName()+"$Attempt");
        Constructor<?> c=a.getDeclaredConstructor(int.class,int.class,String.class,ActionDecision.class,NativeAppDomain.class,String.class,
                NativeCtripFlightPage.Page.class,NativeXiaomiProductPage.Page.class,long.class,LocalDate.class);c.setAccessible(true);
        Object attempt=c.newInstance(1,1,run,action,domain,purpose,null,null,issued-1,null);set(attempt,"journaled",true);set(s,"inFlight",attempt);
        return s;
    }
    static void guardNegatives()throws Exception{
        for(String purpose:Arrays.asList(NativeActionSnapshotCheck.YEAR,NativeActionSnapshotCheck.QUERY))one("compiled_Session_never_issues_"+purpose+"_guard_for_nonclick",()->{
            for(String type:Arrays.asList("type","submit","scroll","back","home","wait","done")){
                ActionDecision a=action(type);NativeAppSession s=detachedSession(a,purpose);
                ok(s.actionGuard(a,run,a.observationId,issued,deadline)==null,"no native guard for "+purpose+"/"+type);
            }
        });
        one("compiled_guard_producer_rejects_other_model_run",()->{
            ActionDecision a=action("click");NativeAppSession s=detachedSession(a,NativeActionSnapshotCheck.YEAR);
            try{s.actionGuard(a,id("another-run"),a.observationId,issued,deadline);throw new AssertionError("wrong run admitted");}
            catch(IllegalArgumentException e){ok(e.getMessage().contains("same journaled in-flight original Attempt"),"same run identity required");}
        });
        one("compiled_guard_producer_rejects_other_action_target_instance",()->{
            ActionDecision a=action("click"),other=action("click");set(other,"nodeId","n34");NativeAppSession s=detachedSession(a,NativeActionSnapshotCheck.YEAR);
            try{s.actionGuard(other,run,a.observationId,issued,deadline);throw new AssertionError("wrong action admitted");}
            catch(IllegalArgumentException e){ok(e.getMessage().contains("same journaled in-flight original Attempt"),"same exact ActionDecision required");}
        });
        one("compiled_guard_producer_rejects_other_observation",()->{
            ActionDecision a=action("click");NativeAppSession s=detachedSession(a,NativeActionSnapshotCheck.YEAR);
            try{s.actionGuard(a,run,id("another-observation"),issued,deadline);throw new AssertionError("wrong observation admitted");}
            catch(IllegalArgumentException e){ok(e.getMessage().contains("same journaled in-flight original Attempt"),"same original observation required");}
        });
        if(!candidate)return;
        one("ordinary_no_private_guard_cannot_defer_prevalidation",()->{
            Class<?> w=serviceType("ActionWork");Object work=empty(w);
            ok(Boolean.FALSE.equals(call(null,HeptaAccessibilityService.class,"nativeCtripFormFinalGuard",new Class<?>[]{w},new Object[]{null})),"null work remains ordinary");
            ok(Boolean.FALSE.equals(call(null,HeptaAccessibilityService.class,"nativeCtripFormFinalGuard",new Class<?>[]{w},work)),"ordinary no-guard work remains ordinary");
            try{set(work,"nativeGuard",Collections.singletonMap("purpose",NativeActionSnapshotCheck.YEAR));throw new AssertionError("wire map became guard");}
            catch(IllegalArgumentException expected){ok(true,"field is actual private typed guard, not map/string");}
            ok(Boolean.FALSE.equals(get(work,"nativeActionRevalidated")),"classification did not invent revalidation");
        });
        one("complete_final_check_refuses_no_guard_without_effect",()->{
            Class<?> w=serviceType("ActionWork");Object work=empty(w);HeptaAccessibilityService service=(HeptaAccessibilityService)empty(HeptaAccessibilityService.class);
            android.os.SystemClock.setHostElapsedRealtime(issued);
            ActionExecutionState state=new ActionExecutionState(operation,(String)before.env.get("task_id"),run,
                    actualAction.getString("observation_id"),(String)before.env.get("authorization_sha256"),1037,234,
                    (String)before.env.get("background_generation"),issued,deadline,()->android.os.SystemClock.elapsedRealtime());
            set(work,"state",state);
            try{call(service,HeptaAccessibilityService.class,"finalNativeActionCheck",new Class<?>[]{String.class,PhoneObservation.class,ActionDecision.class,w},
                    before.env.get("task_id"),null,action("click"),work);throw new AssertionError("missing guard admitted");}
            catch(IllegalStateException expected){ok(expected.getMessage().contains("原生动作缺少同次独立工作与会话"),"original private guard gate refuses");}
            ok(!state.effectEntered(),"real execution state has no effect entry");
            ok(Boolean.FALSE.equals(get(work,"nativeActionRevalidated")),"no forged revalidation flag");
            ok(get(work,"nativeActionProof")==null,"no final proof from refusal");
        });
    }
    static void diagnostics()throws Exception{
        one("small_clock_evidence_survives_full_original_pair_budget_rejection",()->{
            NativeActionSnapshotCheck.Intent in=intent(NativeActionSnapshotCheck.YEAR,issued,deadline);
            NativeActionSnapshotCheck.Snapshot fresh=at(paired,first+89000);long now=first+90001;
            String reason=refusal(in,fresh,now,"original age/deadline/clock");
            Map<String,Object> small=clocks(in,fresh,now,reason);
            try{NativeActionSnapshotCheck.rejectionEvidence(in,before,fresh,now,operation,
                    "64a8938daa33ae26dd4dcf31549f8733cacfb2e8f049855b0ee0ef6da3e84908",
                    "5deb1070887a881905b17eab51800b6d35f7a9cca82e1eb9d30a162e1fedb6d0",reason);
                throw new AssertionError("complete actual pair unexpectedly fits old diagnostic budget");
            }catch(IllegalArgumentException expected){ok("complete rejection diagnostic byte budget".equals(expected.getMessage()),"actual 281-node pair full diagnostic exceeds its own bound");}
            ok(Boolean.FALSE.equals(small.get("all_clock_conditions_hold")),"small exact clocks remain independently available");
            ok(!small.containsKey("before")&&!small.containsKey("nodes"),"no partial census masquerading as complete evidence");
            try{small.put("grants_dispatch",true);throw new AssertionError("mutable diagnostic");}catch(UnsupportedOperationException expected){ok(true,"immutable outer diagnostic");}
            try{map(small.get("clock_conditions")).put("comparison_before_original_deadline",true);throw new AssertionError("mutable nested diagnostic");}catch(UnsupportedOperationException expected){ok(true,"immutable clock predicates");}
        });
        one("clock_diagnostic_refuses_foreign_operation_and_identity",()->{
            NativeActionSnapshotCheck.Intent in=intent(NativeActionSnapshotCheck.YEAR,first+1,first+8001);
            try{NativeActionSnapshotCheck.clockRejectionEvidence(in,before,paired,first+2000,"bad-operation","refusal");throw new AssertionError("bad operation");}
            catch(IllegalArgumentException expected){ok(true,"bounded original operation required");}
            try{NativeActionSnapshotCheck.clockRejectionEvidence(in,before,env(paired,"task_id",id("foreign-task")),first+2000,operation,"refusal");throw new AssertionError("foreign identity");}
            catch(IllegalArgumentException expected){ok(expected.getMessage().contains("cannot cross original identity"),"same original task/identity");}
        });
        one("refusal_text_hash_is_bounded_and_not_a_new_clock",()->{
            StringBuilder b=new StringBuilder();for(int i=0;i<4096;i++)b.append('界');String why=b.toString();
            Map<String,Object> c=clocks(intent(NativeActionSnapshotCheck.YEAR,first+1,first+8001),paired,first+2000,why);
            ok(!new JSONObject(c).toString().contains("界"),"arbitrary refusal text is hashed");
            ok(Boolean.FALSE.equals(c.get("original_clock_veto")),"arbitrary text cannot impersonate original clock veto");
        });
    }
    public static void main(String[] args)throws Exception{
        candidate="candidate".equals(args[0]);Path fixtures=Paths.get(args[1]);
        Field f=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");f.setAccessible(true);unsafe=f.get(null);
        String history=new String(Files.readAllBytes(fixtures.resolve(HISTORY)),StandardCharsets.UTF_8);
        ok(HISTORY_SHA.equals(hash(history)),"immutable original history file SHA");
        JSONObject h=new JSONObject(history).getJSONObject("ordinary_censuses");
        before=snapshot(h.getJSONObject("captured_census"));paired=snapshot(h.getJSONObject("paired_census"));
        record=read(fixtures.resolve(ACTION));actualAction=record.getJSONObject("action");
        JSONObject execution=record.getJSONObject("action_execution");originalGuard=execution.getJSONObject("native_action_guard");
        first=((Number)before.env.get("captured_elapsed_ms")).longValue();issued=originalGuard.getLong("issued_elapsed_ms");deadline=originalGuard.getLong("deadline_elapsed_ms");
        operation=execution.getString("operation_id");run=originalGuard.getString("model_run_id");actionSha=originalGuard.getString("action_sha256");
        core();guardNegatives();if(candidate)diagnostics();
        boolean pass=true;for(Map<String,Object> row:cases)pass&=Boolean.TRUE.equals(row.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.native-final-census.actual-host.v1");
        report.put("passed",pass);report.put("mode",args[0]);report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_details",cases);
        report.put("phone_fixture_task","e6a225237ee04ed09306189875d43358");report.put("complete_original_pair_nodes",281);
        report.put("comparison_times_after_original_pair_are_authored_host_controls",true);
        report.put("actual_failed_comparison_timestamp_reconstructed",false);
        report.put("captured_pair_lineage_preserved_not_relabelled_as_action_snapshot",true);
        report.put("query_history_test_hash_is_not_session_authority",true);
        report.put("private_carriers_used_only_for_negative_method_tests",true);
        report.put("full_android_final_census_or_Binder_effect_executed",false);report.put("phone_actions",0);report.put("business_success",false);
        Files.write(Paths.get(args[2]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(report).toString());if(!pass)System.exit(1);
    }
}
