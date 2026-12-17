package org.trillionnium.hepta.local;

import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Real archived data through the real offer method. Only external installation,
 * currentness, journal and elapsed-clock seams are authored host ports.
 * No Android Service, model generation, AcceptedRequest, dispatch or phone action. */
public final class CalendarInitialAdmissionActualReplay {
    static final String TASK="e5a19f4eee864538890121bd4e2e339c";
    static final String OBS="ffe55650961d46d6a7c12166bba74d95";
    static final long CAPTURE=2146417721L,PROJECT_END=2146419478L,FAILURE=2146419746L;
    static int cases,assertions,fixtureOrdinal;
    static boolean candidate;
    static Path originals,work;
    static Map<String,Object> owner,page,phone,frameRecord,inspection,result;
    static BackgroundTaskTarget target;
    static BackgroundSession.Selection selection;
    static TaskAuthorization auth;
    static NativeAppGoal goal;
    static ProfileTarget profile,foreignProfile;
    static String instruction,ownerSha,selectionSha;
    static List<String> names=new ArrayList<String>();
    static Map<String,Object> detail=new LinkedHashMap<String,Object>();
    interface Action {void run()throws Exception;}
    static void check(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    static void test(String name,Action a)throws Exception{a.run();cases++;names.add(name);}
    static Throwable rejects(Action a,String fragment)throws Exception {
        try{a.run();}catch(Throwable t){
            while(t instanceof InvocationTargetException)t=((InvocationTargetException)t).getTargetException();
            check(t instanceof Exception,"production refuses with an Exception, not a host assertion: "+t);
            check(fragment==null||String.valueOf(t.getMessage()).contains(fragment),"expected "+fragment+" got "+t);
            return t;
        }throw new AssertionError("expected refusal: "+fragment);
    }
    static Field field(Class<?> c,String name)throws Exception{Field f=c.getDeclaredField(name);f.setAccessible(true);return f;}
    static Object get(Object o,String name)throws Exception{return field(o.getClass(),name).get(o);}
    static void set(Object o,String name,Object v)throws Exception{field(o.getClass(),name).set(o,v);}
    static Object json(Object o){
        if(o==JSONObject.NULL)return null;
        if(o instanceof JSONObject){Map<String,Object> m=new LinkedHashMap<String,Object>();for(String k:((JSONObject)o).keySet())m.put(k,json(((JSONObject)o).get(k)));return m;}
        if(o instanceof JSONArray){List<Object> l=new ArrayList<Object>();for(int i=0;i<((JSONArray)o).length();i++)l.add(json(((JSONArray)o).get(i)));return l;}
        return o;
    }
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object o){return (Map<String,Object>)o;}
    @SuppressWarnings("unchecked") static List<Object> list(Object o){return (List<Object>)o;}
    static Map<String,Object> read(Path p)throws Exception{return map(json(new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8))));}
    static String s(Map<String,Object> m,String k){return (String)m.get(k);}
    static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static int i(Map<String,Object> m,String k){return ((Number)m.get(k)).intValue();}
    static String sha(byte[] b)throws Exception{StringBuilder v=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))v.append(String.format("%02x",x&255));return v.toString();}
    static boolean same(Object a,Object b){
        if(a==b)return true;if(a==null||b==null)return false;
        if(a instanceof Number&&b instanceof Number)return new java.math.BigDecimal(a.toString()).compareTo(new java.math.BigDecimal(b.toString()))==0;
        if(a instanceof Map&&b instanceof Map){Map<?,?> x=(Map<?,?>)a,y=(Map<?,?>)b;if(!x.keySet().equals(y.keySet()))return false;for(Object k:x.keySet())if(!same(x.get(k),y.get(k)))return false;return true;}
        if(a instanceof List&&b instanceof List){List<?> x=(List<?>)a,y=(List<?>)b;if(x.size()!=y.size())return false;for(int k=0;k<x.size();k++)if(!same(x.get(k),y.get(k)))return false;return true;}
        return a.equals(b);
    }
    static void load(Path settings)throws Exception {
        owner=read(originals.resolve("owner.json"));page=read(originals.resolve("native-app-page-0003.json"));
        result=read(originals.resolve("result.json"));frameRecord=map(page.get("frame"));
        byte[] raw=Files.readAllBytes(originals.resolve("native-app-frame-"+OBS+".json"));
        phone=map(json(new JSONObject(new String(raw,StandardCharsets.UTF_8))));
        check(sha(raw).equals(frameRecord.get("phone_observation_record_sha256")),"exact retained full PhoneObservation hash");
        instruction=s(owner,"instruction");ownerSha=s(owner,"instruction_utf8_sha256");
        check(TASK.equals(owner.get("task_id"))&&sha(instruction.getBytes(StandardCharsets.UTF_8)).equals(ownerSha),"exact immutable OWNER");
        Map<String,Object> ex=map(map(owner.get("task_authorization")).get("execution_target")),r=map(ex.get("automatic_target_resolution"));
        BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(new String(Files.readAllBytes(settings),StandardCharsets.UTF_8));
        check(saved.sha256.equals(r.get("saved_target_list_sha256")),"actual saved target list");
        TaskAuthorization initial=TaskAuthorization.parse(instruction);
        BackgroundAutoTargetResolver.Resolution resolved=BackgroundAutoTargetResolver.resolve(instruction,saved,initial);
        BackgroundAutoTargetPreferences.Entry chosen=resolved.choose(s(r,"selected_instance"));
        target=BackgroundTaskTarget.resolveAutomaticSelection(instruction,resolved.confirm(chosen,s(r,"start_nonce"),
                s(r,"actual_runtime_generation_id"),s(r,"actual_runtime_configuration_sha256")));
        selection=new BackgroundSession.Selection(target,true,false);auth=initial.forExecutionSelection(selection);
        selectionSha=NativeAppObservation.selectionSha(selection);profile=target.profileTarget;goal=target.nativeGoal;
        for(BackgroundAutoTargetPreferences.Entry e:saved.targets)if("com.xiaomi.shop".equals(e.packageName()))foreignProfile=e.choice.profileTarget;
        check(target.targetSha256.equals(ex.get("target_sha256"))&&auth.sha256.equals(owner.get("task_authorization_sha256"))
                &&selectionSha.equals(frameRecord.get("actual_selection_sha256")),"real factory reproduces target, Gate and Selection identities");
        check(goal.contractSha256.equals(map(ex.get("native_goal")).get("contract_sha256")),"same literal goal contract");
        for(Object rawTransition:list(map(page.get("progress")).get("transitions"))){
            Map<String,Object> t=map(rawTransition);if(t.containsKey("calendar_month_header")){check(inspection==null,"one original calendar opening transition");inspection=t;}
        }
        check(inspection!=null&&same(inspection.get("after"),frameRecord),"full original model-click transition to this calendar");
    }
    static NativeAppEvidence.Frame actualFrame()throws Exception {
        Map<String,Object> bg=map(phone.get("background_session")),w=map(bg.get("actual_profile_window"));
        check(profile.same(ProfileTarget.fromWire(s(bg,"profile_target_wire"))),"actual full profile wire");
        WindowOwnership window=new WindowOwnership(profile,s(w,"generation"),i(w,"display_id"),i(w,"window_id"),
                i(w,"task_id"),i(w,"parent_task_id"),s(w,"task_token_id"),s(w,"proof_id"),i(w,"user_id"),
                n(w,"user_serial"),i(w,"full_uid"),n(w,"observed_elapsed_ms"),n(w,"expires_elapsed_ms"));
        check(same(window.evidence(),frameRecord.get("actual_profile_window")),"full original window ownership retained");
        List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
        for(Object raw:list(phone.get("nodes"))){
            Map<String,Object> row=map(raw),pos=map(row.get("native_tree_position")),sel=map(row.get("native_selection_state"));
            String text=row.containsKey("text")?s(row,"text"):"",desc=row.containsKey("description")?s(row,"description"):"";
            String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:"derived".equals(row.get("child_text_status"))?s(row,"child_text"):"";
            Set<String> directions=new TreeSet<String>();for(Object d:list(row.get("scroll_directions")))directions.add((String)d);
            List<Object> b=list(row.get("bounds"));
            nodes.add(new NativeAppEvidence.Node(s(row,"id"),s(row,"package"),s(row,"class_name"),row.containsKey("view_id")?s(row,"view_id"):"",
                    text,desc,s(pos,"path"),s(pos,"parent_class"),s(row,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                    ((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                    !Boolean.TRUE.equals(row.get("disabled")),Boolean.TRUE.equals(row.get("password")),Boolean.TRUE.equals(row.get("clickable")),
                    Boolean.TRUE.equals(row.get("editable")),Boolean.TRUE.equals(row.get("scrollable")),(Boolean)sel.get("selected"),
                    (Boolean)sel.get("checkable"),(Boolean)sel.get("checked"),directions));
        }
        Map<String,Object> c=map(phone.get("collection"));List<Object> b=list(map(phone.get("window")).get("root_bounds"));
        check(nodes.size()==31&&n(c,"retained_nodes")==31&&!Boolean.TRUE.equals(phone.get("nodes_truncated"))
                &&n(c,"pending_nodes_at_stop")==0&&n(c,"child_slots_omitted_by_traversal_limit")==0
                &&n(c,"nodes_omitted_by_node_limit")==0&&n(c,"nodes_omitted_by_text_limit")==0,"complete actual 31-node calendar");
        NativeAppEvidence.Frame f=new NativeAppEvidence.Frame(TASK,ownerSha,target.targetSha256,auth.sha256,selectionSha,
                OBS,s(frameRecord,"package"),s(frameRecord,"background_generation"),s(frameRecord,"app_tree_sha256"),
                s(frameRecord,"observation_state_sha256"),s(frameRecord,"screen_sha256"),s(frameRecord,"phone_observation_record_sha256"),
                s(frameRecord,"completion_frame_sha256"),i(frameRecord,"display_id"),i(frameRecord,"window_id"),i(frameRecord,"rotation"),
                i(phone,"screen_width"),i(phone,"screen_height"),((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),
                ((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),n(frameRecord,"captured_elapsed_ms"),
                false,true,nodes,1,true,window,null);
        check(same(f.evidence(),frameRecord)&&f.capturedElapsedMs==CAPTURE,"entire Frame evidence equals immutable original");
        return f;
    }
    static final class Clock implements NativeCalendarDateProtocol.Clock {long now;public long elapsedRealtime(){return now;}}
    static final class Verifier implements NativeAppSession.InstalledVerifier {
        final Clock clock;int calls;long delay;boolean fail;
        Verifier(Clock c){clock=c;}
        public void verify()throws Exception{calls++;clock.now+=delay;if(fail)throw new IOException("host installed identity verification refused");}
    }
    static final class Journal implements NativeAppSession.Journal {
        final Map<String,Map<String,Object>> rows=new LinkedHashMap<String,Map<String,Object>>();boolean failOffer;
        public void write(String leaf,Map<String,Object> value)throws Exception {
            if(failOffer&&"native-calendar-date-offer.json".equals(leaf))throw new IOException("host journal persistence refused");
            check(!rows.containsKey(leaf),"create-only host journal "+leaf);rows.put(leaf,NativeAppEvidence.immutableMap(value));
        }
    }
    static final class Adapter implements LocalInference {
        LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4,false);
        public LocalRuntimeConfig configuration(){return config;}
        public boolean acceptsObservedImage(){return true;}
        public Handle generate(String p,String s,File f,DecisionGrammar g,int n,long t,Callback cb){throw new AssertionError("no inference allowed");}
    }
    static NativeCalendarDateProjection.Pixels pixels(byte[] b)throws Exception {
        BufferedImage image=ImageIO.read(new ByteArrayInputStream(b));check(image!=null,"decode archived PNG");
        int w=image.getWidth(),h=image.getHeight();return new NativeCalendarDateProjection.Pixels(w,h,image.getRGB(0,0,w,h,null,0,w));
    }
    static final class Fixture {
        final Clock clock=new Clock();final Verifier verifier=new Verifier(clock);final Journal journal=new Journal();final Adapter adapter=new Adapter();
        final NativeAppEvidence.Frame facts;final NativeAppSession session;final NativeCalendarDateEnvelope source;
        final Path full,crop;final LocalInference.CurrentFrame image;int ownerChecks;int failOwnerAt;long ownerDelay;
        final long deadline=CAPTURE+10000L; // Authored host task bound, within the archived lease, never a refreshed phone deadline.
        Fixture()throws Exception {
            Path dir=work.resolve("case-"+(++fixtureOrdinal));Files.createDirectory(dir);
            full=dir.resolve(OBS+".png");crop=dir.resolve("native-calendar-model-"+OBS+".png");
            Files.copy(originals.resolve(full.getFileName()),full);Files.copy(originals.resolve(crop.getFileName()),crop);
            Files.setPosixFilePermissions(full,PosixFilePermissions.fromString("rw-------"));
            Files.setPosixFilePermissions(crop,PosixFilePermissions.fromString("rw-------"));
            facts=actualFrame();clock.now=CAPTURE+1182;
            session=new NativeAppSession(TASK,auth.bind(TASK),selection,new NativeAppEvidence.Installed(profile),selectionSha,
                    facts.generation,facts.displayId,verifier,journal);
            Map<String,Object> actualInspection=new LinkedHashMap<String,Object>(inspection);
            actualInspection.put("after",facts.evidence()); // Restore Java long/int field types; JSON values are independently compared above.
            check(same(actualInspection,inspection),"no archived transition value changed");
            set(session,"calendarInspection",NativeAppEvidence.immutableMap(actualInspection));
            Map<String,Object> form=map(inspection.get("form_before"));
            check("12月10日明天".equals(map(form.get("departure_date")).get("raw"))
                    &&i(map(inspection.get("calendar_month_header")),"year")==2026,"exact prior observed form date");
            set(session,"calendarProposedDate",LocalDate.of(2026,12,10));
            session.observed(facts);
            check(same(session.domain().evidence(),page.get("domain")),"real provider/domain equals actual calendar domain");
            image=new LocalInference.CurrentFrame(full.toFile(),TASK,ownerSha,OBS,facts.generation,facts.packageName,facts.screenshotSha,
                    facts.width,facts.height,facts.displayId,facts.windowId,facts.rotation,CAPTURE,instruction.getBytes(StandardCharsets.UTF_8),
                    new LocalInference.Currentness(){public void requireCurrent()throws Exception{
                        ownerChecks++;clock.now+=ownerDelay;if(failOwnerAt>0&&ownerChecks>=failOwnerAt)throw new IOException("host live owner refused");
                    }});
            NativeCalendarDateEnvelope original=NativeCalendarDateEnvelope.capture(goal,facts,image,profile,adapter.config,clock);
            Class<?> geometry=Class.forName("org.trillionnium.hepta.local.NativeCalendarDateProjection$Geometry");
            Constructor<?> gc=geometry.getDeclaredConstructor(NativeCalendarDateEnvelope.class);gc.setAccessible(true);Object geom=gc.newInstance(original);
            NativeCalendarDateIntent.Rect rect=(NativeCalendarDateIntent.Rect)field(geometry,"crop").get(geom);
            byte[] fullPng=Files.readAllBytes(full),cropPng=Files.readAllBytes(crop);
            NativeCalendarDateProjection.Pixels cropPixels=pixels(cropPng);
            check(sha(fullPng).equals(facts.screenshotSha)&&cropPixels.same(pixels(fullPng).crop(rect)),"exact archived full/crop pixels and geometry");
            NativeCalendarDateProjection.Codec noCodec=new NativeCalendarDateProjection.Codec(){
                public NativeCalendarDateProjection.Pixels decode(byte[] b){throw new AssertionError("no derived decode in offer");}
                public byte[] encode(NativeCalendarDateProjection.Pixels p){throw new AssertionError("no image generation in offer");}
            };
            Constructor<NativeCalendarDateProjection> pc=NativeCalendarDateProjection.class.getDeclaredConstructor(NativeCalendarDateEnvelope.class,
                    geometry,NativeCalendarDateProjection.Codec.class,NativeCalendarDateProjection.Pixels.class,File.class,String.class,int.class,int.class);
            pc.setAccessible(true);NativeCalendarDateProjection projection=pc.newInstance(original,geom,noCodec,cropPixels,crop.toFile(),sha(cropPng),fullPng.length,cropPng.length);
            Constructor<NativeCalendarDateEnvelope> ec=NativeCalendarDateEnvelope.class.getDeclaredConstructor(NativeAppGoal.class,NativeAppEvidence.Frame.class,
                    LocalInference.CurrentFrame.class,ProfileTarget.class,NativeCalendarDateIntent.Rect.class,String.class,String.class,LocalDate.class,File.class,NativeCalendarDateProjection.class);
            ec.setAccessible(true);source=ec.newInstance(goal,facts,image,profile,original.monthRegion,original.pngSha256,original.ownerEvidenceSha256,
                    original.observedMonth,full.toFile().getCanonicalFile(),projection);
            clock.now=PROJECT_END;verifier.calls=0;ownerChecks=0;
        }
        NativeAppSession.CalendarOffer offer()throws Exception{return session.offerCalendarDate(source,adapter,clock,deadline);}
        NativeAppSession.CalendarOffer stored()throws Exception{return (NativeAppSession.CalendarOffer)get(session,"calendarDateOffer");}
        void noPublishedOffer(){check(!journal.rows.containsKey("native-calendar-date-offer.json"),"refusal publishes no offer journal");}
    }
    static void corrupt(Path p)throws Exception{byte[] b=Files.readAllBytes(p);b[b.length-1]^=1;Files.write(p,b);}
    public static void main(String[] a)throws Exception {
        candidate="candidate".equals(a[0]);check(candidate||"baseline".equals(a[0]),"mode");
        originals=Paths.get(a[2]);work=Paths.get(a[4]);Files.createDirectory(work);load(Paths.get(a[3]));
        test("actual_164_failed_before_calendar_offer_or_model_input",()->{
            check("failed".equals(result.get("status"))&&n(result,"steps")==3&&Boolean.TRUE.equals(result.get("cleanup_known"))
                    &&Boolean.FALSE.equals(result.get("completion_verified")),"historical task stays failed and clean");
            check(n(map(result.get("initial_failure")),"observed_elapsed_ms")==FAILURE,"exact failure clock");
            check(FAILURE-CAPTURE==2025&&PROJECT_END-CAPTURE==1757,"recorded preparation and failure ages");
            check(!Files.exists(originals.resolve("native-calendar-date-offer.json"))&&!Files.exists(originals.resolve("step-03-model-0.json")),"no calendar Offer or model output existed");
            for(Path p:Files.newDirectoryStream(originals,"*.json"))check(!new String(Files.readAllBytes(p),StandardCharsets.UTF_8).contains("refused_input_census"),"no unobserved input census claimed");
            detail.put("actual_capture_elapsed_ms",CAPTURE);detail.put("actual_projection_end_elapsed_ms",PROJECT_END);
            detail.put("actual_failure_elapsed_ms",FAILURE);detail.put("actual_post_projection_interval_ms",FAILURE-PROJECT_END);
            detail.put("individual_installed_rpc_cost_measured",false);
        });
        test("same_actual_source_134ms_host_verifier_baseline_fails_candidate_passes",()->{
            Fixture f=new Fixture();f.verifier.delay=134; // Explicit counterfactual, not a measured per-RPC cost.
            if(candidate){
                NativeAppSession.CalendarOffer o=f.offer();
                check(f.verifier.calls==1&&f.clock.now-CAPTURE==1891,"one complete installed verifier before admission");
                check(n(o.evidence(),"source_admitted_elapsed_ms")==CAPTURE+1891&&o.source.facts==f.facts&&o.source.image.capturedElapsedMillis==CAPTURE,"same original source admitted without rebasing");
                check(f.ownerChecks==2&&f.journal.rows.containsKey("native-calendar-date-offer.json"),"both currentness checks and complete source read occurred");
                check(Boolean.FALSE.equals(o.evidence().get("android_dispatch_authority")),"offer grants no Android input");o.close();
            }else{
                rejects(()->f.offer(),"still-fresh initial source");
                check(f.verifier.calls==2&&f.clock.now==FAILURE,"two installed verifier calls spend the authored 268ms interval");
                check(f.stored()!=null&&f.stored().closed()&&n(f.stored().evidence(),"source_admitted_elapsed_ms")==-1,"failed sole offer remains consumed and unadmitted");
                f.noPublishedOffer();
            }
            detail.put("host_authored_installed_verifier_ms",134);detail.put("phone_timing_improvement_measured",false);
        });
        test("actual_late_2025ms_source_remains_rejected",()->{Fixture f=new Fixture();f.clock.now=FAILURE;rejects(()->f.offer(),"live original calendar");f.noPublishedOffer();});
        test("original_2000ms_inclusive_endpoint_is_preserved",()->{
            Fixture f=new Fixture();f.clock.now=CAPTURE+2000;NativeAppSession.CalendarOffer o=f.offer();
            check(n(o.evidence(),"source_admitted_elapsed_ms")==CAPTURE+2000,"no shortened or extended age");o.close();
        });
        test("2001ms_source_is_rejected_without_grace",()->{Fixture f=new Fixture();f.clock.now=CAPTURE+2001;rejects(()->f.offer(),"live original calendar");f.noPublishedOffer();});
        test("single_slow_complete_validation_still_crosses_and_refuses",()->{
            Fixture f=new Fixture();f.verifier.delay=244;rejects(()->f.offer(),candidate?"still-fresh initial source":"live original calendar");
            check(f.clock.now-CAPTURE==2001,"single 244ms validation receives no exemption");f.noPublishedOffer();
            if(candidate)check(f.stored()!=null&&f.stored().closed(),"slow complete check closes consumed offer");
        });
        test("source_checks_themselves_cannot_run_past_admission_bound",()->{
            Fixture f=new Fixture();f.ownerDelay=122;rejects(()->f.offer(),"still-fresh initial source");
            check(f.ownerChecks==2&&f.clock.now-CAPTURE==2001,"both source owners were checked and late result refused");f.noPublishedOffer();
        });
        test("complete_installed_verifier_failure_cannot_return_an_offer",()->{
            Fixture f=new Fixture();f.verifier.fail=true;rejects(()->f.offer(),"installed identity verification refused");f.noPublishedOffer();
            if(candidate){check(f.stored()!=null&&f.stored().closed(),"reserved offer closed on installer failure");f.verifier.fail=false;rejects(()->f.offer(),"one original prequery");}
        });
        test("first_and_last_original_owner_checks_remain_mandatory",()->{
            for(int at:new int[]{1,2}){Fixture f=new Fixture();f.failOwnerAt=at;rejects(()->f.offer(),"host live owner refused");f.noPublishedOffer();check(f.stored().closed(),"owner refusal closes the one offer");}
        });
        test("changed_original_png_is_not_accepted",()->{Fixture f=new Fixture();corrupt(f.full);rejects(()->f.offer(),"sealed screenshot bytes changed");f.noPublishedOffer();});
        test("changed_model_crop_is_not_accepted",()->{Fixture f=new Fixture();corrupt(f.crop);rejects(()->f.offer(),"sealed model crop bytes changed");f.noPublishedOffer();});
        test("real_host_private_file_mode_must_still_be_0600",()->{
            Fixture f=new Fixture();Files.setPosixFilePermissions(f.full,PosixFilePermissions.fromString("rw-r--r--"));
            rejects(()->f.offer(),"file ownership/type/size/mode mismatch");f.noPublishedOffer();
        });
        test("equal_serialized_frame_cannot_replace_exact_domain_frame",()->{
            Fixture f=new Fixture();NativeAppEvidence.Frame equal=actualFrame();check(equal!=f.facts&&same(equal.evidence(),f.facts.evidence()),"authored equal copy");
            set(f.source,"facts",equal);rejects(()->f.offer(),"one original prequery");f.noPublishedOffer();
        });
        test("foreign_profile_is_still_refused",()->{
            Fixture f=new Fixture();check(foreignProfile!=null,"different archived selected profile app available");
            set(f.source,"profile",foreignProfile);rejects(()->f.offer(),"one original prequery");f.noPublishedOffer();
        });
        test("generation_change_is_still_refused",()->{
            Fixture f=new Fixture();set(f.facts,"generation","00000000-0000-0000-0000-000000000000");
            rejects(()->f.offer(),"one original prequery");f.noPublishedOffer();
        });
        test("runtime_observe_mode_cannot_receive_a_tools_offer",()->{
            Fixture f=new Fixture();f.adapter.config=new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4,true);
            rejects(()->f.offer(),"same pinned visual tools");f.noPublishedOffer();
        });
        test("retired_original_authorization_cannot_receive_offer",()->{
            Fixture f=new Fixture();f.session.authorization.retire();rejects(()->f.offer(),"任务授权已退休");f.noPublishedOffer();
        });
        test("unchanged_task_deadline_applies_after_slow_validation",()->{
            Fixture f=new Fixture();f.verifier.delay=134;
            rejects(()->f.session.offerCalendarDate(f.source,f.adapter,f.clock,CAPTURE+1800),candidate?"original source and task clock":"live original calendar");
            f.noPublishedOffer();
        });
        test("clock_before_original_capture_still_refuses",()->{
            Fixture f=new Fixture();f.clock.now=CAPTURE-1;rejects(()->f.offer(),"live original calendar");f.noPublishedOffer();
        });
        test("successful_offer_cannot_be_reissued",()->{
            Fixture f=new Fixture();NativeAppSession.CalendarOffer o=f.offer();rejects(()->f.offer(),"one original prequery");o.close();
            rejects(()->f.offer(),"one original prequery");
        });
        test("later_grammar_rechecks_installed_identity_without_new_admission",()->{
            Fixture f=new Fixture();NativeAppSession.CalendarOffer o=f.offer();long admitted=n(o.evidence(),"source_admitted_elapsed_ms");int checks=f.verifier.calls;
            f.clock.now=CAPTURE+3000;o.grammar();
            check(f.verifier.calls>checks&&n(o.evidence(),"source_admitted_elapsed_ms")==admitted
                    &&o.source.facts.capturedElapsedMs==CAPTURE,"later grammar fully checks immutable source and never refreshes original capture/admission");
            f.verifier.fail=true;rejects(()->o.grammar(),"installed identity verification refused");o.close();
        });
        test("backwards_clock_after_admission_still_refuses",()->{
            Fixture f=new Fixture();NativeAppSession.CalendarOffer o=f.offer();f.clock.now=PROJECT_END-1;
            rejects(()->o.requireForGrammar(f.session.authorization.frame()),"original source and task clock");o.close();
        });
        test("journal_failure_closes_original_offer_without_retry",()->{
            Fixture f=new Fixture();f.journal.failOffer=true;rejects(()->f.offer(),"journal persistence refused");
            check(f.stored().closed(),"failed original publication closes offer");f.noPublishedOffer();
            f.journal.failOffer=false;rejects(()->f.offer(),"one original prequery");
        });
        test("source_capture_function_keeps_original_two_second_guard",()->{
            Fixture f=new Fixture();f.clock.now=CAPTURE+2001;
            rejects(()->NativeCalendarDateEnvelope.capture(goal,f.facts,f.image,profile,f.adapter.config,f.clock),"original two-second bound");
            check(NativeCalendarDateEnvelope.FRESH_CAPTURE_MS==2000&&NativeCalendarDateProtocol.ACTION_MS==8000,"original capture and action limits");
        });
        if(candidate)test("bounded_memory_timing_includes_offer_and_failed_admission",()->{
            android.os.SystemClock.now=PROJECT_END;LocalTaskController.CalendarPhaseTiming t=new LocalTaskController.CalendarPhaseTiming(TASK);
            t.bind(3,OBS,s(frameRecord,"background_generation"),CAPTURE);t.begin(3);t.scope(29);
            android.os.SystemClock.now=FAILURE;t.scope(30);t.failed();t.end();
            JSONObject j=t.terminalEvidence();JSONArray events=j.getJSONArray("events");
            check(events.length()==5&&"calendar_offer_begin".equals(events.getJSONObject(1).getString("phase"))
                    &&"calendar_offer_end".equals(events.getJSONObject(2).getString("phase"))
                    &&events.getJSONObject(2).getLong("capture_age_ms")==2025,"late end remains visible, not labelled admission success");
            check(!j.getBoolean("timestamps_grant_authority")&&!j.getBoolean("capture_timestamp_refreshed")
                    &&j.getInt("dropped")==0,"diagnostics cannot grant authority or refresh clocks");
        });
        check(android.system.Os.openCount()==0&&android.system.Os.opens==android.system.Os.closes,"every actual host source read closed");
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.calendar-initial-admission-host-replay.v1");
        report.put("passed",true);report.put("mode",a[0]);report.put("cases",cases);report.put("assertions",assertions);report.put("case_names",names);report.put("details",detail);
        report.put("actual_task",TASK);report.put("fixture_scope","unchanged actual owner/automatic settings/full 31-node Frame/full PNG/crop and calendar-opening transition");
        report.put("authored_host_seams",Arrays.asList("InstalledVerifier cost/refusal","CurrentFrame Currentness","in-memory create-only Journal","original elapsed clock","private prior Session transition/projection assembly"));
        report.put("android_ports",Arrays.asList("Process host UID","Os read-only actual Unix filesystem","StructStat","OsConstants","ErrnoException","SystemClock diagnostic only"));
        report.put("full_android_pm_verifier_executed",false);report.put("phone_operations",0);report.put("model_generation",false);
        report.put("input_dispatch_or_business_success",false);report.put("phone_performance_measured",false);
        Files.write(Paths.get(a[1]),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(report).toString());
    }
}
