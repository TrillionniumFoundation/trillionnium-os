package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Uses the unchanged NaturalCtripFareHostTest Env and original XML provider fixture.
 * Reflection accesses that test fixture only; positive pending Attempts are created
 * by actual Session.beforeModelAction/modelActionOutcome, never fabricated private state.
 * Identity, journal and recorded-outcome ports are explicit HOST ports; no Android input. */
public final class CalendarInspectionReadContext182HostTest {
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static Class<?> envType;
    interface Work {void run()throws Exception;}
    static void check(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    static void test(String name,Work work){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int n=assertions;
        try{work.run();row.put("passed",true);}catch(Throwable t){row.put("passed",false);row.put("error",t.toString());t.printStackTrace();}row.put("assertions",assertions-n);cases.add(row);}
    static void refuses(String message,Work work)throws Exception{try{work.run();throw new AssertionError("missing refusal "+message);}
        catch(IllegalArgumentException|IllegalStateException e){check(e.getMessage()!=null&&e.getMessage().contains(message),"specific production refusal: "+e);}}
    static Object get(Object instance,String name)throws Exception{Field f=instance.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(instance);}
    static Object call(Object instance,String name,Class<?>[] types,Object...args)throws Exception{Method m=instance.getClass().getDeclaredMethod(name,types);m.setAccessible(true);
        try{return m.invoke(instance,args);}catch(InvocationTargetException e){Throwable c=e.getCause();if(c instanceof Exception)throw (Exception)c;if(c instanceof Error)throw (Error)c;throw e;}}
    static final class H {
        final Object env;final NativeAppSession session;final Object authorization,selection;final String task;
        H(String name)throws Exception{Constructor<?> ctor=envType.getDeclaredConstructor(String.class);ctor.setAccessible(true);env=ctor.newInstance("pixel182:"+name);
            session=(NativeAppSession)get(env,"session");authorization=get(env,"owner");selection=get(env,"selected");task=(String)get(env,"task");
            call(env,"observe",new Class<?>[]{String.class},"form14.xml");}
        NativeAppEvidence.Frame frame()throws Exception{return (NativeAppEvidence.Frame)get(env,"frame");}
        long now()throws Exception{return ((Number)get(env,"time")).longValue();}
        long deadline()throws Exception{return now()+100000L;}
        ActionDecision action(String purpose)throws Exception{return (ActionDecision)call(env,"action",new Class<?>[]{String.class},purpose);}
        void issue(String purpose,boolean accepted,boolean dispatched,boolean stale)throws Exception{
            call(env,"issue",new Class<?>[]{ActionDecision.class,boolean.class,boolean.class,boolean.class},action(purpose),accepted,dispatched,stale);}
        NativeAppSession.CalendarInspectionReadContext pending()throws Exception{issue("inspect_departure_year",true,true,false);return context();}
        NativeAppSession.CalendarInspectionReadContext context()throws Exception{return session.calendarInspectionReadContext(deadline(),now());}
        void require(NativeAppSession.CalendarInspectionReadContext c,long deadline,long now)throws Exception{
            NativeAppEvidence.Frame f=frame();c.requireOwner(session,authorization,task,selection,f.generation,f.displayId,deadline,now);}
        void claim(NativeAppSession.CalendarInspectionReadContext c,long deadline,long now)throws Exception{
            NativeAppEvidence.Frame f=frame();c.claimRequest(session,authorization,task,selection,f.generation,f.displayId,deadline,now);}
    }
    static void contractCases(){
        test("original_form_observation_alone_cannot_issue_context",()->{H h=new H("no-action");check(h.context()==null,"only actual pending date-control transition qualifies");});
        test("actual_session_durable_pending_inspection_issues_readonly_once_claim",()->{H h=new H("valid");NativeAppSession.CalendarInspectionReadContext c=h.pending();
            check(c!=null,"real Session outcome creates context");NativeAppSession.PendingObservation p=h.session.pendingObservation();
            check(p!=null&&c.transitionDeadline()==p.deadline()&&c.transitionDeadline()==h.now()+45000,"original pending 45-second deadline unchanged");
            h.require(c,h.deadline(),h.now());Map<String,Object> e=c.evidence();
            check("inspect_departure_year".equals(e.get("purpose"))&&Boolean.FALSE.equals(e.get("action_replayed"))
                    &&Boolean.FALSE.equals(e.get("clock_renewed"))&&Boolean.FALSE.equals(e.get("grants_action_authority")),"read-only original transition identity");
            check(Objects.equals(e.get("original_model_run_id"),p.originalRun())
                    &&Objects.equals(e.get("action_record_sha256"),p.evidence().get("action_record_sha256")),"same durable pending record, no substituted claim");
            refuses("not claimed",()->c.requireClaimed());h.claim(c,h.deadline(),h.now());c.requireClaimed();
            refuses("already claimed",()->h.claim(c,h.deadline(),h.now()));check(h.session.pendingObservation().required(),"read context does not consume transition");c.close();});
        test("closed_read_context_cannot_be_reused",()->{H h=new H("closed");NativeAppSession.CalendarInspectionReadContext c=h.pending();h.claim(c,h.deadline(),h.now());c.close();
            refuses("original live durable date-control Attempt",()->c.requireClaimed());check(h.session.pendingObservation().required(),"closing observation context does not invent completed transition");});
        test("context_expires_at_original_transition_boundary",()->{H h=new H("transition-deadline");NativeAppSession.CalendarInspectionReadContext c=h.pending();
            h.require(c,h.deadline(),c.transitionDeadline()-1);refuses("owner or original deadline changed",()->h.require(c,h.deadline(),c.transitionDeadline()));c.close();});
        test("earlier_task_deadline_is_preserved",()->{H h=new H("task-deadline");h.issue("inspect_departure_year",true,true,false);long taskEnd=h.now()+10;
            NativeAppSession.CalendarInspectionReadContext c=h.session.calendarInspectionReadContext(taskEnd,h.now());h.require(c,taskEnd,taskEnd-1);
            refuses("owner or original deadline changed",()->h.require(c,taskEnd,taskEnd));refuses("owner or original deadline changed",()->h.require(c,taskEnd+1,h.now()));c.close();});
        test("clock_before_context_issue_is_refused",()->{H h=new H("clock");NativeAppSession.CalendarInspectionReadContext c=h.pending();
            refuses("owner or original deadline changed",()->h.require(c,h.deadline(),h.now()-1));c.close();});
        test("wrong_session_is_refused",()->{H h=new H("owner"),other=new H("other");NativeAppSession.CalendarInspectionReadContext c=h.pending();NativeAppEvidence.Frame f=h.frame();
            refuses("owner or original deadline changed",()->c.requireOwner(other.session,h.authorization,h.task,h.selection,f.generation,f.displayId,h.deadline(),h.now()));c.close();});
        test("wrong_authorization_identity_is_refused",()->{H h=new H("auth");NativeAppSession.CalendarInspectionReadContext c=h.pending();NativeAppEvidence.Frame f=h.frame();
            refuses("owner or original deadline changed",()->c.requireOwner(h.session,new Object(),h.task,h.selection,f.generation,f.displayId,h.deadline(),h.now()));c.close();});
        test("wrong_selection_identity_is_refused",()->{H h=new H("selection");NativeAppSession.CalendarInspectionReadContext c=h.pending();NativeAppEvidence.Frame f=h.frame();
            refuses("owner or original deadline changed",()->c.requireOwner(h.session,h.authorization,h.task,new Object(),f.generation,f.displayId,h.deadline(),h.now()));c.close();});
        test("wrong_task_is_refused",()->{H h=new H("task");NativeAppSession.CalendarInspectionReadContext c=h.pending();NativeAppEvidence.Frame f=h.frame();
            refuses("owner or original deadline changed",()->c.requireOwner(h.session,h.authorization,"different-task",h.selection,f.generation,f.displayId,h.deadline(),h.now()));c.close();});
        test("wrong_generation_is_refused",()->{H h=new H("generation");NativeAppSession.CalendarInspectionReadContext c=h.pending();NativeAppEvidence.Frame f=h.frame();
            refuses("owner or original deadline changed",()->c.requireOwner(h.session,h.authorization,h.task,h.selection,"different-generation",f.displayId,h.deadline(),h.now()));c.close();});
        for(final int display:Arrays.asList(0,1,999))test("foreign_or_physical_display_"+display+"_is_refused",()->{H h=new H("display"+display);NativeAppSession.CalendarInspectionReadContext c=h.pending();NativeAppEvidence.Frame f=h.frame();
            refuses("owner or original deadline changed",()->c.requireOwner(h.session,h.authorization,h.task,h.selection,f.generation,display,h.deadline(),h.now()));c.close();});
        test("new_observation_invalidates_original_current_binding",()->{H h=new H("current");NativeAppSession.CalendarInspectionReadContext c=h.pending();h.claim(c,h.deadline(),h.now());
            call(h.env,"observe",new Class<?>[]{String.class},"form14.xml");refuses("original live durable date-control Attempt",()->c.requireClaimed());c.close();});
        test("real_calendar_observation_advances_original_pending_without_new_authority",()->{H h=new H("advance");NativeAppSession.CalendarInspectionReadContext c=h.pending();NativeAppSession.PendingObservation p=h.session.pendingObservation();
            h.claim(c,h.deadline(),h.now());call(h.env,"observe",new Class<?>[]{String.class},"calendar14.xml");
            check(!p.required()&&h.session.calendarInspectionReadContext(h.deadline(),h.now())==null,"only actual original observed() completes inspection");
            refuses("original live durable date-control Attempt",()->c.requireClaimed());check(!h.session.domain().resultReady,"calendar publication cannot claim flight completion");c.close();});
        test("unentered_stale_model_action_cannot_issue_inspection_context",()->{H h=new H("stale");h.issue("inspect_departure_year",false,false,true);
            check(h.context()==null,"unentered action does not make durable accepted pending inspection");});
        test("accepted_false_action_cannot_issue_inspection_context",()->{H h=new H("rejected");h.issue("inspect_departure_year",false,false,false);
            check(h.context()==null,"rejected action does not qualify");});
        test("other_pending_query_keeps_old_observation_path",()->{H h=new H("query");call(h.env,"year",new Class<?>[]{});h.issue("query_observed_form",true,true,false);
            NativeAppSession.PendingObservation p=h.session.pendingObservation();check(p!=null&&p.required()&&h.context()==null,"non-inspection pending has no new context");});
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("OUT UNCHANGED_ORIGINAL_XML_FIXTURES");
        Class<?> original=Class.forName("org.trillionnium.hepta.local.NaturalCtripFareHostTest");Field fixtures=original.getDeclaredField("fixtures");fixtures.setAccessible(true);fixtures.set(null,Paths.get(args[1]));
        envType=Class.forName("org.trillionnium.hepta.local.NaturalCtripFareHostTest$Env");contractCases();
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));Map<String,Object> report=new LinkedHashMap<String,Object>();
        report.put("schema","hepta.calendar-inspection-read-context182.host.v1");report.put("passed",passed);report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_results",cases);
        report.put("fixture","unchanged NaturalCtripFareHostTest.Env and original provider XML");report.put("private_production_pending_state_injected",false);
        report.put("host_ports",Arrays.asList("synthetic existing fixture identity and clock","unchanged installed verifier and journal","Session recorded-outcome public consumer; no Android worker"));
        report.put("phone_operations",0);report.put("model_executions",0);report.put("Android_effect_executed",false);report.put("business_goal_complete",false);
        Files.write(Paths.get(args[0]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("passed",passed).put("cases",cases.size()).put("assertions",assertions));if(!passed)throw new AssertionError("context cases failed");
    }
}
