package org.trillionnium.hepta.local;

import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/**
 * Original task/input bytes -> real production goal, Frame, geometry, projection,
 * OCR candidate, grammar and strict grid parser. Private constructors assemble
 * persisted facts for these pure contracts only: capture/currentness, live Android
 * input, model generation and a date-selection permit are never exercised.
 * The CurrentFrame has NO live currentness callback and must refuse one.
 * OCR/decoded-pixel mutations below are named host counterfactuals,
 * not model outputs or a successful phone date selection.
 */
public class CalendarOcrCommonBandActual181HostTest {
    static Path task;static boolean candidate;static int assertions;
    static final List<String> cases=new ArrayList<String>();
    static final Map<String,String> originals=new TreeMap<String,String>();
    static String taskId,ownerSha,goalSha,obsId;
    static Map<String,Object> owner,offer,source,originalOcr,originalPrompt,modelRaw;
    static NativeAppGoal goal;static NativeAppEvidence.Frame facts;
    static NativeCalendarDateEnvelope original,envelope;
    static String actualRaw;
    static NativeCalendarDateProjection.Pixels originalCrop;
    static Map<String,Object> actualRawRecord;
    static Map<String,Object> actualCandidateEvidence;

    interface Work {void run()throws Exception;}
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void test(String name,Work w)throws Exception{cases.add(name);try{w.run();}catch(Throwable e){throw new AssertionError(name,e);}}
    static Throwable cause(Throwable t){while(t instanceof InvocationTargetException&&t.getCause()!=null)t=t.getCause();return t;}
    static void rejects(Work w,String contains)throws Exception{
        boolean refused=false;
        try{w.run();}catch(Throwable t){Throwable e=cause(t);if(!(e instanceof IllegalArgumentException||e instanceof IllegalStateException||e instanceof ActionDecision.InvalidActionException||e instanceof JSONException))throw new AssertionError("unexpected exception class",e);
            refused=contains==null||(e.getMessage()!=null&&e.getMessage().contains(contains));}
        check(refused,"actual production method refuses expected boundary: "+contains);
    }
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object x){return (Map<String,Object>)x;}
    @SuppressWarnings("unchecked") static List<Object> list(Object x){return (List<Object>)x;}
    static String s(Map<String,Object> x,String k){return (String)x.get(k);}
    static int i(Map<String,Object> x,String k){return ((Number)x.get(k)).intValue();}
    static long n(Map<String,Object> x,String k){return ((Number)x.get(k)).longValue();}
    static String sha(byte[] b)throws Exception{StringBuilder out=new StringBuilder();for(byte c:MessageDigest.getInstance("SHA-256").digest(b))out.append(String.format(Locale.ROOT,"%02x",c&255));return out.toString();}
    static byte[] bytes(Path p)throws Exception{byte[] b=Files.readAllBytes(p);String h=sha(b),old=originals.put(p.toAbsolutePath().toString(),h);check(old==null||old.equals(h),"original bytes unchanged");return b;}
    static Map<String,Object> json(byte[] b){return new JSONObject(new String(b,StandardCharsets.UTF_8)).toMap();}
    static Map<String,Object> read(Path p)throws Exception{return json(bytes(p));}
    static boolean same(Object a,Object b){return NativeAppEvidence.fingerprint(a).equals(NativeAppEvidence.fingerprint(b));}
    // OCR scores are decimal JSON values; production identity fingerprinting intentionally
    // accepts only integral scalars. Keep that identity check for Frame/geometry/projection,
    // and compare complete prompt JSON structurally without dropping any score or field.
    static boolean sameJson(Object a,Object b){
        if(a==b)return true;if(a==null||b==null)return false;
        if(a instanceof Number&&b instanceof Number)
            return new java.math.BigDecimal(a.toString()).compareTo(new java.math.BigDecimal(b.toString()))==0;
        if(a instanceof Map&&b instanceof Map){
            Map<String,Object> x=map(a),y=map(b);if(!x.keySet().equals(y.keySet()))return false;
            for(String k:x.keySet())if(!sameJson(x.get(k),y.get(k)))return false;return true;
        }
        if(a instanceof List&&b instanceof List){
            List<Object> x=list(a),y=list(b);if(x.size()!=y.size())return false;
            for(int k=0;k<x.size();k++)if(!sameJson(x.get(k),y.get(k)))return false;return true;
        }
        return a.equals(b);
    }
    static Object copy(Object x){
        if(x instanceof Map){Map<String,Object> o=new LinkedHashMap<String,Object>();for(Map.Entry<String,Object> e:map(x).entrySet())o.put(e.getKey(),copy(e.getValue()));return o;}
        if(x instanceof List){List<Object> o=new ArrayList<Object>();for(Object e:list(x))o.add(copy(e));return o;}
        return x;
    }
    static NativeCalendarDateIntent.Rect rect(Map<String,Object> x){return new NativeCalendarDateIntent.Rect(i(x,"left"),i(x,"top"),i(x,"right"),i(x,"bottom"));}
    static NativeCalendarDateProjection.Pixels pixels(byte[] png)throws Exception{
        BufferedImage b=ImageIO.read(new ByteArrayInputStream(png));check(b!=null,"actual PNG decodes on host");
        return new NativeCalendarDateProjection.Pixels(b.getWidth(),b.getHeight(),b.getRGB(0,0,b.getWidth(),b.getHeight(),null,0,b.getWidth()));
    }
    static NativeCalendarDateEnvelope makeEnvelope(NativeCalendarDateProjection projection,LocalInference.CurrentFrame image,ProfileTarget profile)throws Exception{
        Constructor<NativeCalendarDateEnvelope> c=NativeCalendarDateEnvelope.class.getDeclaredConstructor(NativeAppGoal.class,NativeAppEvidence.Frame.class,
                LocalInference.CurrentFrame.class,ProfileTarget.class,NativeCalendarDateIntent.Rect.class,String.class,String.class,LocalDate.class,File.class,NativeCalendarDateProjection.class);
        c.setAccessible(true);
        return c.newInstance(goal,facts,image,profile,rect(map(source.get("month_region"))),s(source,"screen_sha256"),
                s(source,"task_owner_evidence_sha256"),LocalDate.parse(s(source,"observed_calendar_month")),image.image.getCanonicalFile(),projection);
    }

    static void fixture(Path settings)throws Exception{
        owner=read(task.resolve("owner.json"));taskId=s(owner,"task_id");ownerSha=s(owner,"instruction_utf8_sha256");
        check("38659cdcad0b47ab8232d039cba12598".equals(taskId),"exact failed actual task");
        String instruction=s(owner,"instruction");
        check(sha(instruction.getBytes(StandardCharsets.UTF_8)).equals(ownerSha),"actual immutable owner digest");
        Map<String,Object> ex=map(map(owner.get("task_authorization")).get("execution_target")),res=map(ex.get("automatic_target_resolution"));
        BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(new String(bytes(settings),StandardCharsets.UTF_8));
        check(saved.sha256.equals(res.get("saved_target_list_sha256"))&&"81f4f897984c747d6bfe30e44940def96b39ef7237f1b758c4c169c51c7332c9".equals(saved.sha256),"actual saved visual target snapshot");
        TaskAuthorization initial=TaskAuthorization.parse(instruction);
        BackgroundAutoTargetResolver.Resolution resolved=BackgroundAutoTargetResolver.resolve(instruction,saved,initial);
        BackgroundAutoTargetPreferences.Entry entry=resolved.choose(s(res,"selected_instance"));
        check("lfm3-vl-2b-qad-q4_0".equals(entry.modelProfile)&&"npu".equals(entry.compute),"actual saved LFM image tools target");
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(instruction,resolved.confirm(entry,s(res,"start_nonce"),
                s(res,"actual_runtime_generation_id"),s(res,"actual_runtime_configuration_sha256")));
        BackgroundSession.Selection selection=new BackgroundSession.Selection(target,true,false);
        TaskAuthorization authorization=initial.forExecutionSelection(selection);
        goal=target.nativeGoal;goalSha=goal.contractSha256;
        check(target.targetSha256.equals(ex.get("target_sha256"))&&authorization.sha256.equals(owner.get("task_authorization_sha256")),"real target/authorization construction from owner");
        check(goalSha.equals(map(ex.get("native_goal")).get("contract_sha256"))&&LocalDate.of(2026,12,12).equals(goal.departureDate),"actual owner date retained privately");
        offer=read(task.resolve("native-calendar-date-offer.json"));source=map(offer.get("source"));
        Map<String,Object> f=map(source.get("source_frame"));obsId=s(f,"observation_id");
        byte[] phoneBytes=bytes(task.resolve("native-app-frame-"+obsId+".json"));Map<String,Object> phone=json(phoneBytes);
        check(sha(phoneBytes).equals(f.get("phone_observation_record_sha256")),"full actual PhoneObservation hash");
        ProfileTarget profile=target.profileTarget;
        Map<String,Object> background=map(phone.get("background_session")),w=map(background.get("actual_profile_window"));
        check(profile.same(ProfileTarget.fromWire(s(background,"profile_target_wire"))),"actual original profile wire");
        WindowOwnership window=new WindowOwnership(profile,s(w,"generation"),i(w,"display_id"),i(w,"window_id"),i(w,"task_id"),i(w,"parent_task_id"),
                s(w,"task_token_id"),s(w,"proof_id"),i(w,"user_id"),n(w,"user_serial"),i(w,"full_uid"),n(w,"observed_elapsed_ms"),n(w,"expires_elapsed_ms"));
        check(window.evidence().get("proof_sha256").equals(w.get("proof_sha256")),"original window proof identity, no live freshness claim");
        List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
        for(Object raw:list(phone.get("nodes"))){
            Map<String,Object> row=map(raw),pos=map(row.get("native_tree_position")),sel=map(row.get("native_selection_state"));
            String text=row.containsKey("text")?s(row,"text"):"",desc=row.containsKey("description")?s(row,"description"):"";
            String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:"derived".equals(row.get("child_text_status"))?s(row,"child_text"):"";
            Set<String> dirs=new TreeSet<String>();for(Object d:list(row.get("scroll_directions")))dirs.add((String)d);
            List<Object> b=list(row.get("bounds"));
            nodes.add(new NativeAppEvidence.Node(s(row,"id"),s(row,"package"),s(row,"class_name"),row.containsKey("view_id")?s(row,"view_id"):"",
                    text,desc,s(pos,"path"),s(pos,"parent_class"),s(row,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                    ((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                    !Boolean.TRUE.equals(row.get("disabled")),Boolean.TRUE.equals(row.get("password")),Boolean.TRUE.equals(row.get("clickable")),
                    Boolean.TRUE.equals(row.get("editable")),Boolean.TRUE.equals(row.get("scrollable")),(Boolean)sel.get("selected"),
                    (Boolean)sel.get("checkable"),(Boolean)sel.get("checked"),dirs));
        }
        Map<String,Object> collection=map(phone.get("collection"));List<Object> bounds=list(map(phone.get("window")).get("root_bounds"));
        check(!Boolean.TRUE.equals(phone.get("nodes_truncated"))&&n(collection,"retained_nodes")==nodes.size()
                &&n(collection,"pending_nodes_at_stop")==0&&n(collection,"child_slots_omitted_by_traversal_limit")==0
                &&n(collection,"nodes_omitted_by_node_limit")==0&&n(collection,"nodes_omitted_by_text_limit")==0,"complete actual retained frame");
        facts=new NativeAppEvidence.Frame(taskId,ownerSha,target.targetSha256,authorization.sha256,NativeAppObservation.selectionSha(selection),
                obsId,s(f,"package"),s(f,"background_generation"),s(f,"app_tree_sha256"),s(f,"observation_state_sha256"),s(f,"screen_sha256"),
                sha(phoneBytes),s(f,"completion_frame_sha256"),i(f,"display_id"),i(f,"window_id"),i(f,"rotation"),
                i(phone,"screen_width"),i(phone,"screen_height"),((Number)bounds.get(0)).intValue(),((Number)bounds.get(1)).intValue(),
                ((Number)bounds.get(2)).intValue(),((Number)bounds.get(3)).intValue(),n(f,"captured_elapsed_ms"),false,true,nodes,1,true,window,null);
        check(same(facts.evidence(),f),"complete production Frame exactly equals original source frame");
        check(NativeCtripFlightPage.CALENDAR.equals(NativeCtripFlightPage.inspect(goal,facts).phase),"actual calendar recognized by production reader");
        byte[] fullPng=bytes(task.resolve(obsId+".png"));Map<String,Object> proj=map(source.get("model_input_projection"));
        check(sha(fullPng).equals(source.get("screen_sha256"))&&fullPng.length==n(proj,"source_png_bytes"),"original full screenshot unchanged");
        LocalInference.CurrentFrame image=new LocalInference.CurrentFrame(task.resolve(obsId+".png").toFile(),taskId,ownerSha,obsId,facts.generation,
                facts.packageName,facts.screenshotSha,facts.width,facts.height,facts.displayId,facts.windowId,facts.rotation,facts.capturedElapsedMs,
                instruction.getBytes(StandardCharsets.UTF_8)); // deliberately NO currentness callback.
        original=makeEnvelope(null,image,profile);
        Class<?> geometry=Class.forName("org.trillionnium.hepta.local.NativeCalendarDateProjection$Geometry");
        Constructor<?> gc=geometry.getDeclaredConstructor(NativeCalendarDateEnvelope.class);gc.setAccessible(true);
        Object actualGeometry=gc.newInstance(original);
        Field ge=geometry.getDeclaredField("evidence");ge.setAccessible(true);
        check(same(ge.get(actualGeometry),proj.get("geometry")),"production geometry recomputed from original complete retained nodes");
        byte[] cropPng=bytes(task.resolve(s(proj,"model_file_name")));
        check(sha(cropPng).equals(proj.get("model_png_sha256"))&&cropPng.length==n(proj,"model_png_bytes")
                &&Arrays.equals(cropPng,bytes(task.resolve(s(proj,"model_file_name")))),"actual model crop bytes preserved");
        NativeCalendarDateProjection.Pixels actualCrop=pixels(cropPng),actualFull=pixels(fullPng);
        originalCrop=actualCrop;
        check(actualCrop.same(actualFull.crop(rect(map(map(proj.get("geometry")).get("source_rect"))))),"all original crop pixels equal full screenshot region; no resizing");
        NativeCalendarDateProjection.Codec noIO=new NativeCalendarDateProjection.Codec(){
            public NativeCalendarDateProjection.Pixels decode(byte[] png){throw new AssertionError("no codec/capture callback is permitted in pure host assembly");}
            public byte[] encode(NativeCalendarDateProjection.Pixels p){throw new AssertionError("no new image is written");}
        };
        Constructor<NativeCalendarDateProjection> pc=NativeCalendarDateProjection.class.getDeclaredConstructor(NativeCalendarDateEnvelope.class,geometry,
                NativeCalendarDateProjection.Codec.class,NativeCalendarDateProjection.Pixels.class,File.class,String.class,int.class,int.class);
        pc.setAccessible(true);
        NativeCalendarDateProjection projection=pc.newInstance(original,actualGeometry,noIO,actualCrop,task.resolve(s(proj,"model_file_name")).toFile(),
                sha(cropPng),fullPng.length,cropPng.length);
        check(same(projection.evidence(),proj),"all production projection/whole-pixel-empty facts exactly reproduce original");
        envelope=makeEnvelope(projection,image,profile);

        originalOcr=read(task.resolve("step-03-calendar-ocr.json"));
        originalPrompt=read(task.resolve("step-03-calendar-prompt.json"));
        actualRawRecord=read(task.resolve("native-calendar-model-raw-10cc6a482d9f4f149d1d3f72e1274163.json"));
        actualRaw=s(actualRawRecord,"raw_text");modelRaw=json(actualRaw.getBytes(StandardCharsets.UTF_8));
        check("d7fb8f1a0188cd62d92cfd52e5b1fee151af409b0131a44d2abfd06c4b36e0bd".equals(sha(actualRaw.getBytes(StandardCharsets.UTF_8)))
                &&n(actualRawRecord,"raw_utf8_bytes")==173,"exact actual third-round all-zero model output");
        check("10cc6a482d9f4f149d1d3f72e1274163".equals(actualRawRecord.get("request_id"))
                &&obsId.equals(actualRawRecord.get("observation_id"))&&taskId.equals(actualRawRecord.get("task_id")),"same actual task/request/observation");
        check(originals.get(task.resolve("step-03-calendar-ocr.json").toAbsolutePath().toString()).equals("37f53b894fd4b3298b8228ea894a79120e4c7ba139416b929f362b15f707ba50"),"actual OCR byte hash");
        check(originals.get(task.resolve("step-03-calendar-prompt.json").toAbsolutePath().toString()).equals("2421e6926e2d25f0b1ef57711fcfee0709a158967fc82bbd1d26c42775254eea"),"actual prompt byte hash");
        check(sha(bytes(settings)).equals("881fda60f32753be11620f7682cd0c7ba9ef2c51a7d87cc73f4b782274ce26e2"),"actual settings decoded from pinned original XML");
    }
    interface Mutation {void apply(Map<String,Object> o)throws Exception;}
    static Map<String,Object> reading(Map<String,Object> o,String text){
        Map<String,Object> found=null;
        for(Object raw:list(o.get("text_boxes")))if(text.equals(map(raw).get("text"))){
            if(found!=null)throw new AssertionError("fixture reading not unique: "+text);found=map(raw);
        }
        if(found==null)throw new AssertionError("fixture reading absent: "+text);return found;
    }
    static void bounds(Map<String,Object> b,int l,int t,int r,int bottom){b.put("bounds",Arrays.asList(l,t,r,bottom));}
    static Map<String,Object> changed(Mutation m)throws Exception{Map<String,Object> o=map(copy(originalOcr));m.apply(o);return o;}
    static NativeCalendarOcrEvidence.Grid grid(Map<String,Object> o)throws Exception{return NativeCalendarOcrEvidence.Grid.from(envelope,o);}
    static void refuseCandidate(String name,Mutation m)throws Exception{
        test(name,()->check(grid(changed(m)).originalDateCandidate()==null,"named counterfactual cannot produce a candidate"));
    }
    static void refuseRecord(String name,Mutation m,String why)throws Exception{
        test(name,()->{Map<String,Object> o=changed(m);rejects(()->grid(o),why);});
    }
    static NativeCalendarDateEnvelope withMonth(LocalDate month)throws Exception{
        Constructor<NativeCalendarDateEnvelope> c=NativeCalendarDateEnvelope.class.getDeclaredConstructor(NativeAppGoal.class,NativeAppEvidence.Frame.class,
                LocalInference.CurrentFrame.class,ProfileTarget.class,NativeCalendarDateIntent.Rect.class,String.class,String.class,LocalDate.class,File.class,NativeCalendarDateProjection.class);
        c.setAccessible(true);return c.newInstance(goal,facts,envelope.image,envelope.profile,envelope.monthRegion,envelope.pngSha256,
                envelope.ownerEvidenceSha256,month,envelope.image.image.getCanonicalFile(),envelope.projection);
    }
    static Object comparePixels(NativeCalendarDateProjection.Pixels p)throws Exception{
        Method m=NativeCalendarDateProjection.class.getDeclaredMethod("compareDatePixels",NativeCalendarDateProjection.Pixels.class,
                NativeCalendarOcrEvidence.Grid.class,NativeCalendarDateIntent.class);m.setAccessible(true);
        // This is the existing OCR route: no price exclusion, no live capture claim.
        return m.invoke(envelope.projection,p,null,null);
    }
    static NativeCalendarDateProjection.Pixels mutatePixel(int x,int y){
        int[] p=originalCrop.copyArgb();p[y*originalCrop.width+x]^=1;
        return new NativeCalendarDateProjection.Pixels(originalCrop.width,originalCrop.height,p);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("baseline180|candidate181 OUT TASK SETTINGS");
        candidate="candidate181".equals(args[0]);if(!candidate&&!"baseline180".equals(args[0]))throw new IllegalArgumentException("mode");
        task=Paths.get(args[2]);fixture(Paths.get(args[3]));
        test("actual_original_ocr_candidate_before_after",()->{
            NativeCalendarOcrEvidence.Grid g=grid(originalOcr);NativeCalendarOcrEvidence.DateCandidate c=g.originalDateCandidate();
            if(!candidate){check(c==null,"real180 reproduces the actual OCR fallback");return;}
            check(c!=null&&c.day==12&&c.targetIndex==13,"real original target row yields its observed12 candidate");c.requireFor(envelope,g);
            Map<String,Object> e=c.evidence();actualCandidateEvidence=e;
            check("12".equals(e.get("original_target_text"))&&list(e.get("original_target_bounds")).equals(Arrays.asList(1090,338,1151,392)),"unchanged original target glyph/bounds");
            List<Object> observed=list(e.get("directly_observed_numeric_readings"));check(observed.size()==29,"only29 explicit original numbers; unread1/4 not supplied");
            Set<String> seen=new HashSet<String>();
            for(Object raw:observed){Map<String,Object> v=map(raw);int ix=i(v,"original_reading_index");
                check(v.get("original_text").equals(map(list(originalOcr.get("text_boxes")).get(ix)).get("text")),"every value comes verbatim from its original source index");
                seen.add(s(v,"original_text"));}
            check(!seen.contains("1")&&!seen.contains("4"),"no date arithmetic fills unseen first-row values");
            for(String k:Arrays.asList("missing_dates_filled","weekday_origin_inferred","model_transcript_created","ocr_is_date_correctness_proof","date_selection_verified","grants_dispatch_authority"))
                check(Boolean.FALSE.equals(e.get(k)),"candidate stays data only: "+k);
            NativeCalendarDateIntent intent=NativeCalendarDateIntent.fromOriginalOcr(envelope,c);
            check(intent.modelVisibleDays==null&&intent.modelTargetIndex==null&&Boolean.FALSE.equals(intent.evidence().get("model_issued"))
                    &&Boolean.FALSE.equals(intent.evidence().get("grants_dispatch_authority")),"existing OCR intent creates no model transcript or dispatch authority");
        });
        test("actual_all_zero_model_output_still_refused",()->{
            check(s(modelRaw,"visible_days").equals("0,0,0,0,0,0,0;0,0,0,0,0,0,0;0,0,0,0,0,0,0;0,0,0,0,0,0,0;0,0,0,0,0,0,0"),"exact actual35 zeros");
            rejects(()->NativeCalendarDateIntent.parse(actualRaw,envelope),"requested day must be read exactly once");
        });
        test("actual_presentation_and_grammar_are_unchanged",()->{
            NativeCalendarOcrEvidence.Grid g=grid(originalOcr);
            check(sameJson(g.presentation().toMap(),map(originalPrompt.get("bound_calendar_evidence")).get("untrusted_local_ocr")),"all56 original OCR boxes and35 slots preserved");
            NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(envelope);
            check(p.grammarSha256.equals(offer.get("grammar_sha256"))&&p.grammarSha256.equals(actualRawRecord.get("grammar_sha256")),"actual production grammar byte hash unchanged");p.close();
        });
        test("legacy_aligned_row_positive_remains_supported",()->{
            Map<String,Object> o=changed(v->{for(int day=6;day<=12;day++){Map<String,Object>b=reading(v,Integer.toString(day));List<Object> xy=list(b.get("bounds"));bounds(b,((Number)xy.get(0)).intValue(),340,((Number)xy.get(2)).intValue(),390);}});
            NativeCalendarOcrEvidence.DateCandidate c=grid(o).originalDateCandidate();check(c!=null&&c.targetIndex==13,"named counterfactual accepted by original aligned-row contract");
        });
        test("fact_replay_cannot_claim_live_capture_or_permission",()->{
            rejects(()->envelope.image.requireCurrent(),"no live ownership check");
            rejects(()->envelope.projection.modelFrame.requireCurrent(),"no live ownership check");
            check(NativeCalendarDateProtocol.ACTION_MS==8000&&NativeCalendarDateEnvelope.FRESH_CAPTURE_MS==2000,"unchanged action and capture bounds");
            check(!Boolean.TRUE.equals(envelope.evidence().get("grants_dispatch_authority")),"no input capability in fact assembly");
        });
        test("pure_whole_month_pixel_comparison_identical_positive",()->check(comparePixels(originalCrop)==null,"identical actual decoded pixels compare exactly; not a fresh capture proof"));
        test("changed_title_pixel_still_refused",()->rejects(()->comparePixels(mutatePixel(30,30)),"fresh month-title and complete target-month pixels changed"));
        test("changed_target_glyph_pixel_still_refused",()->rejects(()->comparePixels(mutatePixel(1110,360)),"fresh month-title and complete target-month pixels changed"));
        test("changed_target_price_pixel_still_refused",()->rejects(()->comparePixels(mutatePixel(1110,410)),"fresh month-title and complete target-month pixels changed"));
        if(candidate){
            refuseCandidate("unknown_target_is_not_inferred",o->reading(o,"12").put("text","?"));
            refuseCandidate("missing_target_is_not_inferred",o->list(o.get("text_boxes")).remove(reading(o,"12")));
            refuseCandidate("unknown_other_target_row_cell_is_not_filled",o->reading(o,"9").put("text","0"));
            refuseCandidate("missing_other_target_row_cell_is_not_filled",o->list(o.get("text_boxes")).remove(reading(o,"8")));
            refuseCandidate("duplicate12_same_slot_refused",o->list(o.get("text_boxes")).add(copy(reading(o,"12"))));
            refuseCandidate("duplicate12_other_slot_refused",o->reading(o,"19").put("text","12"));
            refuseCandidate("two_dates_merged_in_one_text_refused",o->reading(o,"12").put("text","11 12"));
            refuseCandidate("lower_price_band_numeric_box_refused",o->bounds(reading(o,"8"),426,393,455,425));
            refuseCandidate("lower_price_as_target_with_currency_below_refused",o->{
                list(o.get("text_boxes")).remove(reading(o,"12"));Map<String,Object> price=reading(o,"¥240");
                Map<String,Object> extra=map(copy(price));price.put("text","12");bounds(extra,1081,427,1163,438);list(o.get("text_boxes")).add(extra);
            });
            refuseCandidate("box_crossing_two_rows_refused",o->bounds(reading(o,"9"),599,430,623,470));
            refuseCandidate("box_from_next_row_refused",o->bounds(reading(o,"9"),599,503,623,535));
            refuseCandidate("box_crossing_columns_refused",o->bounds(reading(o,"9"),690,350,710,382));
            refuseCandidate("high_low_misaligned_box_refused",o->bounds(reading(o,"9"),599,290,623,322));
            refuseCandidate("oversized_merged_glyph_refused",o->bounds(reading(o,"9"),599,300,623,400));
            refuseCandidate("entire_row_of_tiny_price_scale_boxes_refused",o->{for(int d=6;d<=12;d++){Map<String,Object>b=reading(o,Integer.toString(d));List<Object> xy=list(b.get("bounds"));bounds(b,((Number)xy.get(0)).intValue(),350,((Number)xy.get(2)).intValue(),370);}});
            refuseCandidate("insufficient_common_text_band_refused",o->bounds(reading(o,"9"),599,357,623,383));
            test("substantial_common_band_boundary_positive",()->check(grid(changed(o->bounds(reading(o,"9"),599,356,623,383))).originalDateCandidate()!=null,"named same-row counterfactual has substantial shared glyph band"));
            refuseCandidate("target_price_overlap_date_refused",o->bounds(reading(o,"¥240"),1081,391,1163,425));
            refuseCandidate("target_currency_missing_refused",o->list(o.get("text_boxes")).remove(reading(o,"¥240")));
            refuseCandidate("target_currency_duplicated_refused",o->list(o.get("text_boxes")).add(copy(reading(o,"¥240"))));
            refuseCandidate("unknown_extra_target_slot_text_refused",o->{Map<String,Object>b=map(copy(reading(o,"¥240")));b.put("text","unknown");list(o.get("text_boxes")).add(b);});
            refuseCandidate("unassigned_numeric_reading_refused",o->{Map<String,Object>b=map(copy(reading(o,"12")));b.put("text","1");bounds(b,30,10,50,30);list(o.get("text_boxes")).add(b);});
            refuseCandidate("swapped_adjacent_dates_refused",o->{Object a=copy(reading(o,"11").get("bounds"));reading(o,"11").put("bounds",copy(reading(o,"12").get("bounds")));reading(o,"12").put("bounds",a);});
            refuseRecord("different_task_record_refused",o->o.put("task_id","00000000000000000000000000000000"),"same actual task/owner/image");
            refuseRecord("different_owner_record_refused",o->o.put("owner_sha256",String.join("",Collections.nCopies(64,"0"))),"same actual task/owner/image");
            refuseRecord("different_observation_record_refused",o->o.put("observation_id","00000000000000000000000000000000"),"same actual task/owner/image");
            refuseRecord("different_image_record_refused",o->o.put("image_sha256",String.join("",Collections.nCopies(64,"0"))),"same actual task/owner/image");
            refuseRecord("fractional_box_coordinate_refused",o->reading(o,"9").put("bounds",Arrays.asList(599,350.5,623,382)),"original integer OCR bounds and clocks required");
            refuseRecord("expired_original_ocr_record_refused",o->o.put("returned_elapsed_ms",o.get("original_task_deadline_elapsed_ms")),"original OCR enclosing clocks and unchanged task deadline required");
            test("different_month_refused",()->rejects(()->NativeCalendarOcrEvidence.Grid.from(withMonth(LocalDate.of(2027,1,1)),originalOcr),"actually observed requested month"));
            test("candidate_cannot_rebind_equivalent_copied_grid",()->{
                NativeCalendarOcrEvidence.Grid a=grid(originalOcr),b=grid(originalOcr);NativeCalendarOcrEvidence.DateCandidate c=a.originalDateCandidate();
                rejects(()->c.requireFor(envelope,b),"same immutable original OCR candidate/source/grid required");
            });
            test("immutable_grid_does_not_follow_mutated_caller_map",()->{
                Map<String,Object> o=map(copy(originalOcr));NativeCalendarOcrEvidence.Grid g=grid(o);reading(o,"12").put("text","?");
                check(g.originalDateCandidate()!=null&&"12".equals(g.originalDateCandidate().evidence().get("original_target_text")),"original copied snapshot remains bound");
            });
        }
        for(Map.Entry<String,String> e:new TreeMap<String,String>(originals).entrySet())check(sha(Files.readAllBytes(Paths.get(e.getKey()))).equals(e.getValue()),"every fixture original remains unchanged");
        JSONObject report=new JSONObject().put("schema","hepta.calendar-ocr-common-band-actual181-host.v1").put("passed",true)
                .put("mode",args[0]).put("cases",cases.size()).put("assertions",assertions).put("case_names",cases)
                .put("actual_task_id",taskId).put("actual_observation_id",obsId).put("originals",originals)
                .put("actual_original_candidate_available",candidate).put("actual_all_zero_model_refused",true)
                .put("phone_operations",0).put("model_execution",false).put("fresh_phone_capture_proved",false)
                .put("date_selection_succeeded",false).put("business_succeeded",false).put("input_authority_created",false)
                .put("fixture_boundary","Persisted real Frame/goal/geometry/crop/OCR and pure production methods only; no live currentness callback or Android input.");
        if(actualCandidateEvidence!=null)report.put("actual_candidate_evidence",actualCandidateEvidence);
        Files.write(Paths.get(args[1]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("mode",args[0]).put("passed",true).put("cases",cases.size()).put("assertions",assertions));
    }
}
