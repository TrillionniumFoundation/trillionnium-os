package org.trillionnium.hepta.local;

import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.*;

/** Calls the real compiled private selectors/budget gates with detached Java
 * carriers. It does not execute Android readGraph, manufacture an actionable
 * Session guard, return a graph, or simulate a successful Binder dispatch. */
public final class NativePixelCensusRetryActualTest {
    static final Class<?> S=HeptaAccessibilityService.class;
    static Class<?> W,Q,E,K;static Object unsafe;
    static final String PKG="ctrip.android.view";
    static final String OWNER="在携程查询2026-12-12北京到上海的单程机票，1位成人。";
    static final String GEN="12345678-1234-4234-8234-123456789abc";
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions;static long captured,issued,deadline;static Path png;
    static final String PNG_SHA="64a8938daa33ae26dd4dcf31549f8733cacfb2e8f049855b0ee0ef6da3e84908";
    interface Work {void run()throws Exception;}
    static String hash(String s){return NativeAppEvidence.hash(s);}
    static String id(String s){return hash(s).substring(0,32);}
    static String bytesHash(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format("%02x",v&255));return s.toString();}
    static void ok(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    static void one(String name,Work w){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int n=assertions;
        try{w.run();row.put("passed",true);}catch(Throwable t){row.put("passed",false);row.put("error",t.toString());t.printStackTrace();}
        row.put("assertions",assertions-n);cases.add(row);
    }
    static Field field(Class<?> t,String name)throws Exception{for(Class<?> c=t;c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(name);}
    static Object empty(Class<?> t)throws Exception{return unsafe.getClass().getMethod("allocateInstance",Class.class).invoke(unsafe,t);}
    static void put(Object o,String name,Object value)throws Exception{field(o.getClass(),name).set(o,value);}
    static Object get(Object o,String name)throws Exception{return field(o.getClass(),name).get(o);}
    static Object call(String name,Class<?>[] types,Object...args)throws Exception{
        Method m=S.getDeclaredMethod(name,types);m.setAccessible(true);
        try{return m.invoke(null,args);}catch(InvocationTargetException t){Throwable c=t.getCause();if(c instanceof Exception)throw (Exception)c;if(c instanceof Error)throw (Error)c;throw t;}
    }
    static final class Fixture {
        final Object work,budget,guard;
        final PhoneObservation frame;
        final ActionExecutionState state;
        Fixture()throws Exception{
            android.os.SystemClock.setHostElapsedRealtime(issued);
            work=empty(W);budget=empty(Q);guard=empty(NativeAppSession.ActionGuard.class);
            NativeAppGoal goal=BackgroundTaskTarget.resolveExplicitSelection(OWNER,PKG,Collections.singleton(PKG)).nativeGoal;
            ok(goal!=null&&NativeCtripFlightPage.supported(goal),"real owner parser supplies supported goal value");
            put(guard,"purpose",NativeActionSnapshotCheck.YEAR);put(guard,"goal",goal);put(guard,"issued",issued);put(guard,"deadline",deadline);
            put(guard,"state",new AtomicInteger(0));put(work,"nativeGuard",guard);put(budget,"work",work);put(budget,"currentPath","0/0/2/5");
            state=new ActionExecutionState(id("pixel-census-operation"),id("pixel-census-task"),id("pixel-census-run"),
                    id("pixel-census-observation"),hash("pixel-census-authorization"),1037,234,GEN,issued,deadline,
                    ()->android.os.SystemClock.elapsedRealtime());
            put(work,"state",state);
            frame=(PhoneObservation)empty(PhoneObservation.class);put(frame,"captureKind",ObservationCaptureEvidence.PIXELS);
            put(frame,"screenshot",png.toFile());put(frame,"screenshotSha256",PNG_SHA);put(frame,"capturedElapsedMillis",captured+37);
        }
        boolean eligible(boolean finalCheck)throws Exception{return (Boolean)call("nativePixelFinalCensus",new Class<?>[]{W,PhoneObservation.class,boolean.class},work,frame,finalCheck);}
        boolean available(Object failure)throws Exception{return (Boolean)call("nativePixelCensusRetryAvailable",new Class<?>[]{W,Q,E},work,budget,failure);}
        boolean fits(long source,long started,long now)throws Exception{return (Boolean)call("nativePixelCensusRetryFits",new Class<?>[]{W,long.class,long.class,long.class},work,source,started,now);}
        void clock(long source,long now)throws Exception{call("requireNativePixelCensusClock",new Class<?>[]{W,long.class,long.class},work,source,now);}
        void noAuthority()throws Exception{
            ok(!state.effectEntered(),"policy did not enter an effect");
            ok(Boolean.FALSE.equals(get(work,"nativeActionRevalidated")),"policy did not forge revalidation");
            ok(get(work,"nativeActionProof")==null,"policy did not create final proof");
            ok(((AtomicInteger)get(guard,"state")).get()==0,"policy did not claim guard");
            ok(state.deadlineElapsed==deadline,"original action deadline unchanged");
        }
    }
    @SuppressWarnings({"unchecked","rawtypes"}) static Object failure(String kind,boolean flag,String path)throws Exception{
        Object e=Enum.valueOf((Class)K,kind);
        Constructor<?> c=E.getDeclaredConstructor(String.class,boolean.class,String.class,K);c.setAccessible(true);
        return c.newInstance("host-only typed descendant failure",flag,path,e);
    }
    static void clockDenied(Fixture f,long source,long now)throws Exception{
        try{f.clock(source,now);throw new AssertionError("clock veto omitted");}
        catch(IllegalArgumentException e){ok("original age/deadline/clock".equals(e.getMessage()),"original clock refusal text");}
        f.noAuthority();
    }
    static void body()throws Exception{
        one("actual_phone_clocks_and_png_bound_fixture",()->{
            ok(captured==2152717596L&&issued==2152805107L&&deadline==2152813107L,"actual original source/issue/deadline");
            ok(bytesHash(Files.readAllBytes(png)).equals(PNG_SHA),"actual original PNG SHA");
        });
        one("YEAR_QUERY_pixels_classify_only_on_final_path",()->{
            Fixture f=new Fixture();
            for(String purpose:Arrays.asList(NativeActionSnapshotCheck.YEAR,NativeActionSnapshotCheck.QUERY)){
                put(f.guard,"purpose",purpose);ok(f.eligible(true),"supported final classification "+purpose);
                ok(!f.eligible(false),"prevalidation never gains pixel retry "+purpose);
            }f.noAuthority();
        });
        one("other_purposes_cannot_classify",()->{
            Fixture f=new Fixture();
            for(String purpose:Arrays.asList(NativeActionSnapshotCheck.OPEN,NativeActionSnapshotCheck.CITY_DEPARTURE,
                    NativeActionSnapshotCheck.CITY_ARRIVAL,NativeActionSnapshotCheck.SEARCH,NativeActionSnapshotCheck.PREVIEW_SKU)){
                put(f.guard,"purpose",purpose);ok(!f.eligible(true),"other purpose excluded "+purpose);
            }f.noAuthority();
        });
        one("missing_guard_or_work_cannot_classify",()->{
            Fixture f=new Fixture();put(f.work,"nativeGuard",null);ok(!f.eligible(true),"no guard");
            ok(!(Boolean)call("nativePixelFinalCensus",new Class<?>[]{W,PhoneObservation.class,boolean.class},null,f.frame,true),"no work");
        });
        one("AX_capture_never_enters_new_pixel_route",()->{
            Fixture f=new Fixture();put(f.frame,"capture",empty(ObservationCaptureEvidence.class));ok(!f.eligible(true),"typed AX stays old branch");
            put(f.frame,"capture",null);put(f.frame,"captureKind",ObservationCaptureEvidence.NATIVE_AX);ok(!f.eligible(true),"AX kind alone not pixels");f.noAuthority();
        });
        one("missing_or_invalid_screenshot_cannot_classify",()->{
            Fixture f=new Fixture();put(f.frame,"screenshot",null);ok(!f.eligible(true),"missing original PNG");
            put(f.frame,"screenshot",png.toFile());put(f.frame,"screenshotSha256","invalid");ok(!f.eligible(true),"invalid PNG hash");
            put(f.frame,"screenshotSha256",null);ok(!f.eligible(true),"absent PNG hash");f.noAuthority();
        });
        one("exact_child_refresh_path_is_the_only_retry_failure",()->{
            Fixture f=new Fixture();ok(f.available(failure("CHILD_REFRESH_UNAVAILABLE",true,"0/0/2/5")),"exact typed descendant/path");
            ok(get(f.work,"queryCensusRetry")==null,"selector does not itself consume/reserve");
            f.noAuthority();
        });
        one("root_slot_identity_unknown_cannot_retry_even_with_true_flag",()->{
            Fixture f=new Fixture();
            for(String kind:Arrays.asList("ROOT_REFRESH_UNAVAILABLE","CHILD_SLOT_UNAVAILABLE","IDENTITY_CHANGED","HARD_OR_UNKNOWN"))
                ok(!f.available(failure(kind,true,"0/0/2/5")),"exact typed rejection "+kind);
            ok(!f.available(failure("CHILD_REFRESH_UNAVAILABLE",false,"0/0/2/5")),"false original descendant flag");f.noAuthority();
        });
        one("exception_and_current_budget_path_must_match",()->{
            Fixture f=new Fixture();ok(!f.available(failure("CHILD_REFRESH_UNAVAILABLE",true,"0/0/2/4")),"different descendant");
            ok(!f.available(failure("CHILD_REFRESH_UNAVAILABLE",true,null)),"missing exception path");
            put(f.budget,"currentPath",null);ok(!f.available(failure("CHILD_REFRESH_UNAVAILABLE",true,"0/0/2/5")),"missing budget path");f.noAuthority();
        });
        one("root_malformed_or_unbounded_path_cannot_retry",()->{
            Fixture f=new Fixture();List<String> paths=new ArrayList<String>(Arrays.asList("","0","0/-1","0/01","0/10000","1/0"));
            StringBuilder deep=new StringBuilder("0");for(int i=0;i<70;i++)deep.append("/0");paths.add(deep.toString());
            StringBuilder wide=new StringBuilder("0");for(int i=0;i<60;i++)wide.append("/1234");paths.add(wide.toString());
            for(String path:paths){put(f.budget,"currentPath",path);ok(!f.available(failure("CHILD_REFRESH_UNAVAILABLE",true,path)),"invalid bounded nonroot path");}f.noAuthority();
        });
        one("existing_same_worker_retry_quota_cannot_reset",()->{
            Fixture f=new Fixture();Object e=failure("CHILD_REFRESH_UNAVAILABLE",true,"0/0/2/5");
            ok(f.available(e),"unused quota");Map<String,Object> reserved=new LinkedHashMap<String,Object>();reserved.put("reread_started",false);
            put(f.work,"queryCensusRetry",reserved);ok(!f.available(e),"reservation already consumes the only quota");
            reserved.put("reread_started",true);reserved.put("reread_graph_returned",true);
            ok(!f.available(e),"completed reread still cannot authorize another");
            ok(get(f.work,"queryCensusRetry")==reserved,"same original quota object retained");f.noAuthority();
        });
        one("entered_effect_disables_retry_and_clock_admission",()->{
            Fixture f=new Fixture();f.state.phase("worker_started");f.state.enterEffect(false,true);
            ok(f.state.effectEntered(),"actual host execution-state effect flag");
            ok(!f.available(failure("CHILD_REFRESH_UNAVAILABLE",true,"0/0/2/5")),"no read retry after an effect");
            ok(!f.fits(captured,issued+200,issued+700),"no retry budget after effect");
            try{f.clock(captured,issued+700);throw new AssertionError("entered effect allowed");}
            catch(IllegalStateException e){ok(e.getMessage().contains("original unentered action"),"unentered original action required");}
            ok(((AtomicInteger)get(f.guard,"state")).get()==0,"policy did not claim guard");
        });
        one("ample_original_budgets_allow_only_policy_consideration",()->{
            Fixture f=new Fixture();f.clock(captured,issued+700);ok(f.fits(captured,issued+200,issued+700),"both remaining budgets exceed 500ms spent");f.noAuthority();
        });
        one("original_source_age_budget_can_veto_before_8s_deadline",()->{
            Fixture f=new Fixture();long now=captured+89500,start=now-1000;
            ok(deadline-now>1000,"action budget alone would fit");ok(90000-(now-captured)==500,"only 500ms source budget");
            ok(!f.fits(captured,start,now),"cannot repeat a 1000ms read with 500ms source budget");f.noAuthority();
        });
        one("original_action_budget_can_veto_with_fresh_source",()->{
            Fixture f=new Fixture();long source=issued-1000,now=deadline-500,start=now-1000;
            ok(90000-(now-source)>1000,"source budget alone would fit");
            ok(!f.fits(source,start,now),"cannot repeat a 1000ms read with 500ms action budget");f.noAuthority();
        });
        one("equal_remaining_read_budget_is_not_enough",()->{
            Fixture f=new Fixture();long now=deadline-1000;
            ok(!f.fits(issued-1000,now-1000,now),"equal 8s remaining bound refuses");
            now=captured+89000;ok(!f.fits(captured,now-1000,now),"equal 90s remaining bound refuses");f.noAuthority();
        });
        one("clock_at_90000_is_valid_but_cannot_start_a_replacement",()->{
            Fixture f=new Fixture();f.clock(captured,captured+90000);
            ok(!f.fits(captured,captured+89500,captured+90000),"no remaining source budget");f.noAuthority();
        });
        one("clock_one_ms_past_90000_preserves_original_hard_veto",()->clockDenied(new Fixture(),captured,captured+90001));
        one("clock_at_original_deadline_preserves_original_hard_veto",()->clockDenied(new Fixture(),issued-1000,deadline));
        one("source_after_original_issue_cannot_be_substituted",()->clockDenied(new Fixture(),issued+1,issued+100));
        one("comparison_clock_before_issue_refuses",()->clockDenied(new Fixture(),captured,issued-1));
        one("negative_or_backward_sampling_budget_refuses",()->{
            Fixture f=new Fixture();
            ok(!f.fits(-1,issued+200,issued+700),"negative original clock");
            ok(!f.fits(captured,issued-1,issued+700),"start before original issue");
            ok(!f.fits(captured,issued+700,issued+200),"clock before read start");f.noAuthority();
        });
        one("policy_gates_never_replace_original_capture_or_deadline",()->{
            Fixture f=new Fixture();long originalFrameCapture=f.frame.capturedElapsedMillis;
            for(int i=0;i<5;i++){f.available(failure("CHILD_REFRESH_UNAVAILABLE",true,"0/0/2/5"));f.fits(captured,issued+200,issued+700);f.clock(captured,issued+700);}
            ok(f.frame.capturedElapsedMillis==originalFrameCapture,"original PhoneObservation capture unchanged");
            ok(((Number)get(f.guard,"issued")).longValue()==issued,"original guard issue unchanged");
            ok(((Number)get(f.guard,"deadline")).longValue()==deadline,"original guard deadline unchanged");f.noAuthority();
        });
    }
    public static void main(String[] args)throws Exception{
        Field u=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");u.setAccessible(true);unsafe=u.get(null);
        W=Class.forName(S.getName()+"$ActionWork");Q=Class.forName(S.getName()+"$QueryGraphBudget");
        E=Class.forName(S.getName()+"$StaleObservation");K=Class.forName(E.getName()+"$AxReadFailure");
        Path fixture=Paths.get(args[0]);png=fixture.resolve("7a25e7610e364b9c885e0c08a4e73b85.png");
        JSONObject history=new JSONObject(new String(Files.readAllBytes(fixture.resolve("7a25e7610e364b9c885e0c08a4e73b85-form-history.json")),StandardCharsets.UTF_8));
        JSONObject action=new JSONObject(new String(Files.readAllBytes(fixture.resolve("step-04-action.json")),StandardCharsets.UTF_8));
        captured=history.getJSONObject("ordinary_censuses").getJSONObject("captured_census").getJSONObject("envelope").getLong("captured_elapsed_ms");
        JSONObject guard=action.getJSONObject("action_execution").getJSONObject("native_action_guard");issued=guard.getLong("issued_elapsed_ms");deadline=guard.getLong("deadline_elapsed_ms");
        body();boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.native-pixel-census-retry.compiled-policy-host.v1");
        report.put("passed",passed);report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_details",cases);
        report.put("original_phone_png_and_clock_fields_verified",true);report.put("negative_and_classification_carriers_are_host_authored",true);
        report.put("private_carrier_is_a_valid_Session_permit",false);report.put("android_Binder_readGraph_executed",false);
        report.put("successful_complete_replacement_graph_simulated",false);report.put("phone_actions",0);report.put("business_success",false);
        Files.write(Paths.get(args[1]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(report).toString());if(!passed)System.exit(1);
    }
}
