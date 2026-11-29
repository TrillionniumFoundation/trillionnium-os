package org.trillionnium.hepta.local;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Whole actual Session and byte-exact controller predicate. Android observation,
 * installation, clock and action receipt are explicit synthetic host ports.
 * No model, Android dispatch, private calendar permit or business proof is run. */
public final class CalendarSameDateHostTest {
    private static final long START=1000000L;
    private static final String TASK="55555555555555555555555555555555";
    private static final String GEN="11111111-1111-4111-8111-111111111111";
    private static final String TOKEN="22222222-2222-4222-8222-222222222222";
    private static final String ACTUAL_OWNER="在携程查询2026-11-30北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。";
    private static int assertions;
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    private interface Work {void run()throws Exception;}
    private static String id(){return UUID.randomUUID().toString().replace("-","");}
    private static String hash(String s){return NativeAppEvidence.hash(s);}
    private static String owner(int day){return "在携程查询2026年11月"+day+"日北京到上海的单程机票，1名成人";}
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static void reject(Work body)throws Exception{
        boolean refused=false;
        try{body.run();}catch(IllegalArgumentException|IllegalStateException|IOException|ActionDecision.InvalidActionException expected){refused=true;}
        check(refused,"required original-consumer refusal missing");
    }
    private static void one(String name,Work body){
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);int n=assertions;
        try{body.run();r.put("passed",true);}catch(Throwable e){
            r.put("passed",false);r.put("error",e.toString());
            java.io.StringWriter trace=new java.io.StringWriter();e.printStackTrace(new java.io.PrintWriter(trace));r.put("stack",trace.toString());
        }
        r.put("assertions",assertions-n);cases.add(r);
    }
    private static boolean returnRoute(NativeAppSession session,String observation)throws Exception{
        // Reflection permits the same source test to compile against the exact
        // predecessor class, which deliberately has no newly added method.
        Method method=NativeAppSession.class.getDeclaredMethod("calendarReturnForRequestedDate",String.class);
        method.setAccessible(true);
        try{return ((Boolean)method.invoke(session,observation)).booleanValue();}
        catch(InvocationTargetException e){
            Throwable cause=e.getCause();if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;throw e;
        }
    }
    private static final class ModelPort implements LocalInference {
        final LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
        boolean images=true,dispatch=true;int calls;
        public LocalRuntimeConfig configuration(){return config;}
        public boolean acceptsObservedImage(){return images;}
        public boolean modelOutputDispatchAllowed(){return dispatch;}
        public Handle generate(String prompt,String system,File image,DecisionGrammar grammar,int max,long timeout,Callback callback){
            calls++;throw new AssertionError("no model execution is available in this host test");
        }
    }
    private static final class Scenario {
        final ProfileTarget profile=NativeProfileIdentityHostTest.ctrip();
        final BackgroundSession.Selection selected;
        final TaskAuthorization auth;final TaskAuthorization.Gate gate;final NativeAppGoal goal;
        final NativeAppSession session;final ModelPort model=new ModelPort();
        final CalendarSameDateControllerProbe controller;
        final Map<String,Map<String,Object>> journal=new LinkedHashMap<String,Map<String,Object>>();
        NativeAppEvidence.Frame calendar,form;ActionDecision back;String backRun;
        int installationChecks;boolean installation=true;
        Scenario(String text,int priorDay,boolean inspection)throws Exception{
            selected=NativeProfileIdentityHostTest.selection(text,profile);
            auth=TaskAuthorization.parse(text).forExecutionSelection(selected);gate=auth.bind(TASK);goal=selected.taskTarget.nativeGoal;
            session=new NativeAppSession(TASK,gate,selected,new NativeAppEvidence.Installed(profile),hash("selection"),GEN,15,
                ()->{installationChecks++;if(!installation)throw new IllegalStateException("synthetic installed identity unavailable");},
                (leaf,value)->journal.put(leaf,NativeAppEvidence.immutableMap(value)));
            controller=new CalendarSameDateControllerProbe(session,model);
            if(inspection){
                form=frame(formNodes(priorDay),START,id(),"");
                session.observed(form);NativeAppDomain domain=session.domain();
                check(domain.clickIds.size()==1,"only original actual year-inspection control");
                ActionDecision open=action(form,"click",null,domain.clickIds.iterator().next());String run=id();
                session.beforeModelAction(1,open,run,START+50);
                session.modelActionOutcome(open,run,true,true,false,hash("synthetic-original-date-control-receipt"),START+100);
            }
            calendar=frame(NativeCalendarDateSessionHostTest.calendarNodes(),START+200,id(),"");
            session.observed(calendar);
            check(NativeCtripFlightPage.CALENDAR.equals(session.domain().phase),"actual provider calendar phase");
        }
        NativeAppEvidence.Frame frame(List<NativeAppEvidence.Node> nodes,long time,String obs,String wrong){
            String generation="generation".equals(wrong)?"33333333-3333-4333-8333-333333333333":GEN;
            WindowOwnership window=new WindowOwnership(profile,generation,15,96,1234,1200,TOKEN,UUID.randomUUID().toString(),
                profile.profile.userId,profile.profile.serial,profile.fullUid,time,time+8000);
            return new NativeAppEvidence.Frame("task".equals(wrong)?id():TASK,
                "owner".equals(wrong)?hash("foreign-owner"):goal.ownerSha256,
                selected.taskTarget.targetSha256,auth.sha256,hash("selection"),obs,NativeAppGoal.CTRIP_PACKAGE,generation,
                hash("tree-"+obs),hash("state-"+obs),hash("synthetic-no-model-image"),hash("record-"+obs),hash("completion-"+obs),
                15,96,0,1224,2992,0,0,1224,2992,time,false,true,nodes,1,true,window);
        }
        void startBack()throws Exception{
            back=action(calendar,"back",null,null);backRun=id();
            session.beforeModelAction(2,back,backRun,START+250);
        }
        void finishBack(boolean accepted,boolean dispatched)throws Exception{
            session.modelActionOutcome(back,backRun,accepted,dispatched,false,hash("synthetic-original-back-receipt"),START+300);
        }
        void observeForm(int day,long time)throws Exception{
            session.observed(frame(formNodes(day),time,id(),""));
        }
        boolean yearProved(){
            Map<String,Object> last=null;
            for(Map.Entry<String,Map<String,Object>> e:journal.entrySet())if(e.getKey().startsWith("native-app-page-"))last=e.getValue();
            return last!=null&&Boolean.TRUE.equals(((Map<?,?>)last.get("progress")).get("calendar_year_proved"));
        }
        boolean canQuery(){return session.domain().purposes.containsValue("query_observed_form");}
        boolean specialRound(){return controller.requested(calendar.observationId,model.config);}
    }
    private static List<NativeAppEvidence.Node> formNodes(int day){
        NativeActionSnapshotCheckHostTest.Fixture f=NativeActionSnapshotCheckHostTest.form(NativeActionSnapshotCheck.YEAR);
        String date="11月"+day+"日"+(day==30?"明天":"周日");
        f.nodes.get("0/0/2/5").put("text",date);f.nodes.get("0/0/2/5").put("label",date);
        List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();int index=1;
        for(Map<String,Object> v:f.nodes.values()){
            List<?> b=(List<?>)v.get("bounds");
            nodes.add(new NativeAppEvidence.Node("n"+(index++),NativeAppGoal.CTRIP_PACKAGE,
                (String)v.get("class"),(String)v.get("view_id"),(String)v.get("text"),(String)v.get("description"),
                (String)v.get("path"),(String)v.get("parent_class"),(String)v.get("ref_signature_sha256"),(String)v.get("label"),
                (Integer)b.get(0),(Integer)b.get(1),(Integer)b.get(2),(Integer)b.get(3),
                (Boolean)v.get("enabled"),(Boolean)v.get("password"),(Boolean)v.get("clickable"),(Boolean)v.get("editable"),
                (Boolean)v.get("scrollable"),(Boolean)v.get("selected"),(Boolean)v.get("checkable"),(Boolean)v.get("checked"),
                Collections.<String>emptySet()));
        }
        return nodes;
    }
    private static ActionDecision action(NativeAppEvidence.Frame frame,String kind,String status,String node)throws Exception{
        return NativeCalendarDateSessionHostTest.action(frame,kind,status,node);
    }
    private static void incomplete(Scenario e)throws Exception{
        check(!e.yearProved()&&!e.canQuery()&&!e.session.domain().resultReady,"no premature year, query or result");
        check(e.model.calls==0,"no hidden model execution");
    }
    public static void main(String[] args)throws Exception{
        Path output=Paths.get(args[0]);boolean baseline="baseline".equals(args[1]);initializeFixture(output.resolve("synthetic-work"));
        if(baseline){
            one("predecessor_forces_special_round_for_prior22_equal_goal22",()->{
                Scenario e=new Scenario(owner(22),22,true);check(e.specialRound(),"reproduce old forced-special route");incomplete(e);
                check(e.session.domain().backAllowed,"original ordinary Back already existed");
            });
            one("predecessor_forces_special_round_for_actual_owner_prior30_equal_goal30",()->{
                Scenario e=new Scenario(ACTUAL_OWNER,30,true);check(e.specialRound(),"reproduce actual-owner same-date forced selection");incomplete(e);
            });
            one("predecessor_different_date_requires_special_round",()->{
                Scenario e=new Scenario(owner(25),22,true);check(e.specialRound(),"old different-date route");incomplete(e);
            });
        }else{
            one("same22_routes_only_to_existing_ordinary_back_without_state_mutation",()->{
                Scenario e=new Scenario(owner(22),22,true);NativeAppDomain d=e.session.domain();int written=e.journal.size();
                check(returnRoute(e.session,e.calendar.observationId),"exact inspected equal date can return");
                check(!e.specialRound(),"dedicated selection is not requested");
                check(d==e.session.domain()&&written==e.journal.size(),"routing mints no new observation, record or authority");
                check(d.backAllowed&&"return_from_calendar".equals(d.purposes.get("back")),"existing model Back domain retained");incomplete(e);
            });
            one("actual_owner_prior30_matches_observed2026_header_but_is_not_completion",()->{
                Scenario e=new Scenario(ACTUAL_OWNER,30,true);
                check(e.goal.departureDate.toString().equals("2026-11-30"),"full actual owner date retained");
                check(returnRoute(e.session,e.calendar.observationId)&&!e.specialRound(),"same 30 preserves return path");incomplete(e);
            });
            one("model_back_original_receipt_and_fresh_matching_form_enable_only_existing_query",()->{
                Scenario e=new Scenario(ACTUAL_OWNER,30,true);check(!e.specialRound(),"ordinary path");
                e.startBack();check(!returnRoute(e.session,e.calendar.observationId),"in-flight cannot be reused");
                e.finishBack(true,true);check(!returnRoute(e.session,e.calendar.observationId),"pending return requires new FORM");
                e.observeForm(30,START+400);
                check(e.yearProved()&&e.canQuery(),"original round-trip and FORM.matches consumer advances");
                check(!e.session.domain().resultReady,"no flight or fare result from routing");
                reject(()->e.session.beforeModelAction(3,action(e.session.domain().frame,"done","success",null),id(),START+450));
            });
            one("different_day_preserves_special_visual_round",()->{
                Scenario e=new Scenario(owner(25),22,true);
                check(!returnRoute(e.session,e.calendar.observationId)&&e.specialRound(),"prior22 cannot substitute target25");incomplete(e);
            });
            one("requested_year_does_not_replace_actual_calendar_year",()->{
                Scenario e=new Scenario("在携程查询2027年11月22日北京到上海的单程机票，1名成人",22,true);
                check(!returnRoute(e.session,e.calendar.observationId)&&e.specialRound(),"month/day equality cannot hide year mismatch");incomplete(e);
            });
            one("calendar_without_original_inspection_receipt_has_no_equal_date_route",()->{
                Scenario e=new Scenario(owner(22),22,false);
                check(!returnRoute(e.session,e.calendar.observationId)&&e.specialRound(),"uninspected calendar is not bound prior FORM evidence");incomplete(e);
            });
            one("foreign_observation_and_new_calendar_cannot_borrow_original_after_frame",()->{
                Scenario e=new Scenario(owner(22),22,true);
                check(!returnRoute(e.session,id())&&!e.controller.requested(id(),e.model.config),"foreign before rejected by both exact predicates");
                NativeAppEvidence.Frame newer=e.frame(NativeCalendarDateSessionHostTest.calendarNodes(),START+350,id(),"");
                e.session.observed(newer);
                check(!returnRoute(e.session,newer.observationId)&&e.controller.requested(newer.observationId,e.model.config),"new frame cannot borrow old inspection");incomplete(e);
            });
            one("foreign_task_owner_or_generation_frame_refused_by_original_session",()->{
                for(String kind:new String[]{"task","owner","generation"}){
                    Scenario e=new Scenario(owner(22),22,true);NativeAppDomain original=e.session.domain();
                    reject(()->e.session.observed(e.frame(NativeCalendarDateSessionHostTest.calendarNodes(),START+350,id(),kind)));
                    check(e.session.domain()==original&&returnRoute(e.session,e.calendar.observationId),"refused foreign frame did not replace original");
                }
            });
            one("missing_back_outcome_cannot_advance_to_form",()->{
                Scenario e=new Scenario(owner(22),22,true);e.startBack();
                reject(()->e.observeForm(22,START+400));
                check(!returnRoute(e.session,e.calendar.observationId),"unsettled action remains blocked");incomplete(e);
            });
            one("rejected_back_outcome_cannot_create_roundtrip",()->{
                Scenario e=new Scenario(owner(22),22,true);e.startBack();e.finishBack(false,false);
                reject(()->e.observeForm(22,START+400));check(!e.yearProved(),"refused receipt has no year proof");
            });
            one("changed_date_on_return_has_no_query_or_yearproof",()->{
                Scenario e=new Scenario(ACTUAL_OWNER,30,true);e.startBack();e.finishBack(true,true);e.observeForm(29,START+400);
                incomplete(e);check(e.session.domain().purposes.containsValue("inspect_departure_year"),"existing reinspection remains necessary");
            });
            one("form_before_original_receipt_time_is_refused",()->{
                Scenario e=new Scenario(owner(22),22,true);e.startBack();e.finishBack(true,true);
                reject(()->e.observeForm(22,START+299));check(!e.yearProved(),"clock cannot be rewritten into a year proof");
            });
            one("spent_visual_offer_even_closed_cannot_become_return_shortcut",()->{
                NativeCalendarDateSessionHostTest.Env e=new NativeCalendarDateSessionHostTest.Env(owner(22));
                check(returnRoute(e.session,e.calendarFrame.observationId),"eligible before offer");
                NativeAppSession.CalendarOffer offer=e.offer();
                check(!returnRoute(e.session,e.calendarFrame.observationId),"original spent slot respected");
                offer.close();check(!returnRoute(e.session,e.calendarFrame.observationId),"close does not restore route or budget");
                reject(()->e.session.beforeModelAction(2,action(e.calendarFrame,"back",null,null),id(),START+250));
            });
            one("retired_session_and_authorization_are_refused",()->{
                Scenario e=new Scenario(owner(22),22,true);e.session.retire();reject(()->returnRoute(e.session,e.calendar.observationId));
                Scenario f=new Scenario(owner(22),22,true);f.gate.retire();reject(()->returnRoute(f.session,f.calendar.observationId));
            });
            one("original_runtime_image_dispatch_background_web_and_observation_conditions_retained",()->{
                Scenario e=new Scenario(owner(25),22,true);check(e.specialRound(),"different-date original eligibility");
                e.model.images=false;check(!e.specialRound(),"image required");e.model.images=true;
                e.model.dispatch=false;check(!e.specialRound(),"dispatch required");e.model.dispatch=true;
                e.controller.activeNativeBackground=null;check(!e.specialRound(),"background required");e.controller.activeNativeBackground=new Object();
                e.controller.activeWebTask=new Object();check(!e.specialRound(),"no overlapping web task");e.controller.activeWebTask=null;
                check(!e.controller.requested(null,e.model.config),"before observation required");
                check(!e.controller.requested(e.calendar.observationId,new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,true)),"observe-only is not tools");
                check(e.specialRound(),"no original eligibility lost");
            });
            one("equal_date_does_not_admit_model_done_success",()->{
                Scenario e=new Scenario(owner(22),22,true);
                reject(()->e.session.beforeModelAction(2,action(e.calendar,"done","success",null),id(),START+250));
                check(!e.yearProved()&&!e.session.domain().resultReady,"failed success claim adds no proof");
            });
        }
        boolean all=true;for(Map<String,Object> r:cases)all&=Boolean.TRUE.equals(r.get("passed"));
        Map<String,Object> result=new LinkedHashMap<String,Object>();
        result.put("schema","hepta.calendar-same-date-host-cases.v1");result.put("mode",baseline?"baseline":"candidate");
        result.put("all_pass",all);result.put("cases",cases.size());result.put("assertions",assertions);result.put("results",cases);
        result.put("whole_production_session",true);result.put("exact_production_controller_predicate",true);
        result.put("full_android_controller_executed",false);result.put("synthetic_android_observation_clock_installation_and_receipt_ports",true);
        result.put("phone_operations",0);result.put("model_executions",0);result.put("business_success_claimed",false);
        Files.write(output.resolve("CASES.json"),(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println("calendar same-date "+(baseline?"baseline":"candidate")+" "+cases.size()+" / "+assertions+" passed="+all);
        if(!all)throw new AssertionError("same-date host regression failed");
    }
    private static void initializeFixture(Path work)throws Exception {
        try{
            NativeCalendarDateSessionHostTest.work=Files.createDirectory(work);
            BufferedImage image=new BufferedImage(1224,2992,BufferedImage.TYPE_INT_RGB);
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            if(!ImageIO.write(image,"png",bytes))throw new IOException("synthetic PNG writer");
            NativeCalendarDateSessionHostTest.png=bytes.toByteArray();
        }catch(Exception failure){throw new ExceptionInInitializerError(failure);}
    }
}
