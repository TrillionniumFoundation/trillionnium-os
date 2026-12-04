package org.trillionnium.hepta.local;

import java.nio.file.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.json.*;
import org.w3c.dom.*;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

/** Original saved result XML + actual provider/Session/TCG.
 * Identity, task/lease/model/outcome/cleanup values are explicit synthetic ports;
 * price mutations are separate host fixtures, never edits of the saved XML. */
public final class NaturalCtripFareHostTest {
    private static final String OWNER="查询2026-11-17北京到上海最便宜机票";
    private static final String GENERATION=NativeAppProviderHostTest.GENERATION;
    private static final List<String> names=new ArrayList<String>();private static int checks;
    private static Path fixtures,out;
    private interface Work {void run()throws Exception;}
    private static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    private static void test(String name,Work work)throws Exception{names.add(name);try{work.run();}catch(Throwable t){throw new AssertionError(name,t);}}
    private static String sha(String s){return NativeAppEvidence.hash(s);}
    private static String id(String s){return sha(s).substring(0,32);}
    private static NativeAppGoal.DeviceDateBasis basis(){
        long w=Instant.parse("2026-11-14T04:00:00Z").toEpochMilli();
        return NativeAppGoal.DeviceDateBasis.fromDeviceSamples(w,w+1,100,101,"Asia/Shanghai","Asia/Shanghai");
    }
    private static final class Binding implements BackgroundTaskTarget.SelectionBinding {
        final BackgroundTaskTarget target=BackgroundTaskTarget.resolveExplicitSelection(OWNER,NativeAppGoal.CTRIP_PACKAGE,
                Collections.singleton(NativeAppGoal.CTRIP_PACKAGE),null,basis());
        public BackgroundTaskTarget executionTarget(){return target;}
    }
    private static final class Env {
        final String task;final Binding selected=new Binding();final NativeAppGoal goal=selected.target.nativeGoal;
        final TaskAuthorization auth;final TaskAuthorization.Gate owner;final TaskCompletionGate gate;final NativeAppSession session;
        NativeAppEvidence.Frame frame;NotesCompletionEvidence.Frame completion;int observation,step;long time=1000;String lastRun;
        final List<Map<String,Object>> journal=new ArrayList<Map<String,Object>>();
        Env(String name)throws Exception{
            task=id("synthetic-natural-fare-task:"+name);auth=TaskAuthorization.parse(OWNER).forExecutionSelection(selected);
            owner=auth.bind(task);gate=new TaskCompletionGate(task,OWNER,auth,selected);
            session=new NativeAppSession(task,owner,selected,
                    new NativeAppEvidence.Installed(NativeAppGoal.CTRIP_PACKAGE,10367,1779,Collections.singletonMap("base",NativeCtripFlightPage.BASE_APK_SHA256)),
                    sha("synthetic-selection-wire:"+selected.target.targetSha256),GENERATION,7,
                    new NativeAppSession.InstalledVerifier(){public void verify(){/* explicit unchanged host identity port */}},
                    new NativeAppSession.Journal(){public void write(String leaf,Map<String,Object> value){journal.add(NativeAppEvidence.immutableMap(value));}});
            gate.bindNativeSession(session);
        }
        NativeAppEvidence.Frame frame(Path fixture)throws Exception{
            NativeXmlFixture.Snapshot raw=NativeXmlFixture.read(fixture);observation++;time+=10;
            String obs=id(task+":synthetic-observation:"+observation);
            List<NotesCompletionEvidence.Node> retained=new ArrayList<NotesCompletionEvidence.Node>();
            for(NativeAppEvidence.Node n:raw.nodes)retained.add(new NotesCompletionEvidence.Node(n.id,n.packageName,n.text,n.label,n.viewId,null,
                    new int[]{n.left,n.top,n.right,n.bottom},n.editable,n.clickable,n.scrollable,n.enabled,n.password,ObservedChildText.notApplicable(),n.signature));
            completion=new NotesCompletionEvidence.Frame(obs,NativeAppGoal.CTRIP_PACKAGE,70,7,GENERATION,1,true,false,retained);
            return new NativeAppEvidence.Frame(task,goal.ownerSha256,selected.target.targetSha256,auth.sha256,
                    sha("synthetic-selection-wire:"+selected.target.targetSha256),obs,NativeAppGoal.CTRIP_PACKAGE,GENERATION,
                    raw.sourceSha256,raw.sourceSha256,sha("synthetic-screenshot:"+observation),sha("synthetic-phone-record:"+observation+":"+raw.sourceSha256),
                    TaskCompletionGate.webFrameSha(completion),7,70,0,1224,2992,0,0,1224,2992,time,false,true,raw.nodes,1,true);
        }
        NativeAppEvidence.Frame frame(String name)throws Exception{return frame(fixtures.resolve(name));}
        void observe(String name)throws Exception{frame=frame(name);session.observed(frame);gate.observed(completion);}
        String target(String purpose){for(Map.Entry<String,String> e:session.domain().purposes.entrySet())if(e.getValue().equals(purpose)||e.getValue().startsWith(purpose))return e.getKey();return null;}
        ActionDecision action(String purpose)throws Exception{
            String node=target(purpose);check(node!=null,"same actual provider purpose: "+purpose);
            JSONObject o=new JSONObject().put("action","back".equals(node)?"back":"click").put("package",NativeAppGoal.CTRIP_PACKAGE).put("observation_id",frame.observationId);
            if(!"back".equals(node))o.put("node_id",node).put("node_label",frame.byId.get(node).label);
            return ActionDecision.parse(o.toString(),ActionDecision.IME_ACTION_SCHEMA);
        }
        void issue(ActionDecision a,boolean accepted,boolean dispatched,boolean stale)throws Exception{
            step++;lastRun=id(task+":synthetic-model-run:"+step);time+=10;owner.check(a,lastRun);
            session.beforeModelAction(step,a,lastRun,time);
            session.modelActionOutcome(a,lastRun,accepted,dispatched,stale,sha("synthetic-durable-action:"+step),++time);
        }
        void perform(String purpose,String next)throws Exception{issue(action(purpose),true,true,false);observe(next);}
        void year()throws Exception{
            observe("form14.xml");check(target("query_observed_form")==null,"device entry date does not bypass old observed calendar/year gate");
            perform("inspect_departure_year","calendar14.xml");perform("return_from_calendar","form14.xml");
            check(target("query_observed_form")!=null,"actual original calendar roundtrip");
        }
        void ready()throws Exception{
            year();perform("query_observed_form","result14.xml");check(!gate.verified(completion),"wrong query date remains incomplete");
            String p=null;for(String v:session.domain().purposes.values())if(v.startsWith("navigate_departure_date:"))p=v;
            check(p!=null,"actual date navigation");
            if(p.endsWith("2026-11-16")){perform(p,"result16.xml");p="navigate_departure_date:2026-11-17";}
            perform(p,"result17.xml");check(!gate.verified(completion),"date strip alone is still insufficient");
            perform("verify_form_after_result_date","form17.xml");perform("query_observed_form","result17.xml");
            check(gate.verified(completion)&&session.domain().resultReady,"same target-date form and query chain");
        }
        void claim()throws Exception{
            JSONObject o=new JSONObject().put("action","done").put("package",NativeAppGoal.CTRIP_PACKAGE).put("observation_id",frame.observationId)
                    .put("status","success").put("summary","Synthetic host claim, not a phone result");
            issue(ActionDecision.parse(o.toString(),ActionDecision.IME_ACTION_SCHEMA),true,false,false);observe("result17-second.xml");
            check(gate.successClaim(step,lastRun,completion,true).verified,"same current complete result after actual synthetic claim");
        }
        Map<String,Object> terminal(boolean cleanup)throws Exception{
            session.retire();return gate.terminalNativeCheck(session,completion,owner.frame(),step,lastRun,true,cleanup,true,true,true,false,
                    true,true,0,true,task,id("synthetic-worker"),sha("synthetic-parent-receipt")).evidence;
        }
    }
    private static Map<String,Object> compare(Env e,NativeAppEvidence.Frame f){
        return NativeCtripFlightPage.inspect(e.goal,f).lowestVerifiedDisplayedFare(e.goal,LocalDate.of(2026,11,17));
    }
    private static Path prices(String label,String mf,String ca)throws Exception{
        DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        Document document=factory.newDocumentBuilder().parse(fixtures.resolve("result17.xml").toFile());
        NodeList nodes=document.getElementsByTagName("node");int changed=0;
        for(int i=0;i<nodes.getLength();i++){
            Element n=(Element)nodes.item(i);String role=n.getAttribute("resource-id");
            if("第MF8561航班价格".equals(role)){n.setAttribute("text",mf);changed++;}
            if("第CA1883航班价格".equals(role)){n.setAttribute("text",ca);changed++;}
        }
        check(changed==2,"exact original price nodes only, no invented source field");
        Path p=out.resolve(label+".synthetic.xml");check(!Files.exists(p),"fresh synthetic price fixture");
        TransformerFactory.newInstance().newTransformer().transform(new DOMSource(document),new StreamResult(p.toFile()));
        return p;
    }
    public static void main(String[] args)throws Exception{
        fixtures=Paths.get(args[0]);out=Paths.get(args[1]);Files.createDirectory(out);
        test("actual_saved_cards_yield_lowest_of_admitted_quotes_only",()->{
            Env e=new Env("actual");Map<String,Object> c=compare(e,e.frame("result17.xml"));check(c!=null,"actual saved two-card comparison");
            check("450".equals(c.get("minimum_displayed_amount_decimal"))&&Collections.singletonList("MF8561").equals(c.get("lowest_flight_numbers")),"minimum belongs to exact original MF8561 quote");
            check(Integer.valueOf(2).equals(c.get("compared_card_count"))&&Integer.valueOf(4).equals(c.get("excluded_visible_card_count")),"conditioned/clipped cards are not silently eligible");
            check(Boolean.FALSE.equals(c.get("lowest_of_all_flights_claimed"))&&Boolean.FALSE.equals(c.get("availability_or_checkout_price_verified")),"bounded displayed prices only");
        });
        test("numeric_comparison_not_first_card_or_lexicographic_order",()->{
            Env e=new Env("numeric");Map<String,Object> c=compare(e,e.frame(prices("numeric","1200","500")));
            check("500".equals(c.get("minimum_displayed_amount_decimal"))&&Collections.singletonList("CA1883").equals(c.get("lowest_flight_numbers")),"actual second card is cheaper numerically");
        });
        test("decimal_ties_retain_all_equal_lowest_quotes",()->{
            Env e=new Env("ties");Map<String,Object> c=compare(e,e.frame(prices("ties","450","450.00")));
            check("450".equals(c.get("minimum_displayed_amount_decimal"))&&Arrays.asList("MF8561","CA1883").equals(c.get("lowest_flight_numbers")),"no arbitrary sole winner for same price");
        });
        test("invalid_zero_or_exponent_price_uses_original_card_rejection",()->{
            Env e=new Env("invalid");Map<String,Object> c=compare(e,e.frame(prices("invalid","1e2","500")));
            check(Integer.valueOf(1).equals(c.get("compared_card_count"))&&Integer.valueOf(5).equals(c.get("excluded_visible_card_count"))
                    &&"500".equals(c.get("minimum_displayed_amount_decimal")),"unparseable amount never becomes low quote");
            check(compare(e,e.frame(prices("zero","0","0")))==null,"no admitted price means no comparison");
        });
        test("original_overlay_cannot_supply_lowest_quote",()->{Env e=new Env("overlay");check(compare(e,e.frame("overlay14.xml"))==null,"underlying cards remain unavailable");});
        test("wrong_query_date_cannot_relabel_same_cards",()->{
            Env e=new Env("date");NativeCtripFlightPage.Page p=NativeCtripFlightPage.inspect(e.goal,e.frame("result17.xml"));
            check(p.lowestVerifiedDisplayedFare(e.goal,LocalDate.of(2026,11,16))==null,"same actual target date required");
        });
        test("foreign_owner_and_incomplete_frame_still_refuse",()->{
            Env e=new Env("identity");NativeAppEvidence.Frame f=e.frame("result17.xml");
            check(compare(e,NativeAppProviderHostTest.altered(f,sha("other owner"),f.targetSha,f.generation,true,false))==null,"wrong owner");
            check(compare(e,NativeAppProviderHostTest.altered(f,f.ownerSha,f.targetSha,f.generation,false,true))==null,"complete census required");
        });
        test("comparison_is_not_query_or_completion_authority",()->{
            Env e=new Env("cached");e.observe("result17.xml");
            check(compare(e,e.frame)!=null,"the displayed comparison can be a pure value");
            check(!e.session.domain().resultReady&&e.session.domain().resultRecord()==null&&!e.gate.verified(e.completion),"cached results cannot gain same-task query provenance");
        });
        test("stale_undispatched_query_never_publishes_comparison_result",()->{
            Env e=new Env("stale");e.year();e.issue(e.action("query_observed_form"),false,false,true);e.observe("result17.xml");
            check(!e.session.domain().resultReady&&e.session.domain().resultRecord()==null,"original effect gate is necessary");
        });
        test("actual_session_publication_binds_query_year_and_compared_cards",()->{
            Env e=new Env("full");e.ready();Map<String,Object> result=e.session.domain().resultRecord();
            Object c=result.get("requested_price_comparison");check(c instanceof Map,"new preference is executed by the actual private result producer");
            check("450".equals(((Map<?,?>)c).get("minimum_displayed_amount_decimal")),"actual result producer attaches comparison");
            check(result.get("same_task_target_date_explicit_query")!=null&&result.get("calendar_year_round_trip")!=null,"original full query/year proof remains");
            String text=String.valueOf(result.get("display_summary"));
            check(text.contains("最低为人民币 450")&&text.contains("未遍历全部结果")&&text.contains("税费及最终结算价未在本次观测中确认"),"owner receives price and factual limits");
            Map<?,?> provider=(Map<?,?>)e.session.domain().promptEvidence().get("provider");
            check(provider.get("verified_displayed_fare_comparison").equals(c),"model sees this same source-derived comparison");
            e.claim();check(Boolean.TRUE.equals(e.terminal(true).get("completion_verified")),"original full typed terminal still applies with synthetic lifecycle/worker boundary");
        });
        test("unknown_cleanup_still_revokes_cheapest_request_completion",()->{
            Env e=new Env("cleanup");e.ready();e.claim();check(!Boolean.TRUE.equals(e.terminal(false).get("completion_verified")),"comparison does not weaken terminal cleanup");
        });
        test("comparison_maps_and_original_quote_refs_are_immutable",()->{
            Env e=new Env("immutable");Map<String,Object> c=compare(e,e.frame("result17.xml"));
            boolean refused=false;try{((List<?>)c.get("compared_cards")).clear();}catch(UnsupportedOperationException expected){refused=true;}
            check(refused,"comparison retains deep immutable list");
            check(((List<?>)c.get("compared_cards")).size()==2,"complete input quote index retained");
        });
        JSONObject result=new JSONObject().put("schema","hepta.natural-ctrip-displayed-fare.host.v1").put("passed",true)
                .put("cases",names.size()).put("assertions",checks).put("case_names",new JSONArray(names))
                .put("saved_xml_source_original",true).put("synthetic_price_mutations_explicit",true)
                .put("synthetic_identity_clock_model_effect_and_cleanup_ports",true)
                .put("phone_operations",0).put("query_executed_on_phone",false).put("phone_business_verified",false);
        Files.write(out.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(result.toString());
    }
}
