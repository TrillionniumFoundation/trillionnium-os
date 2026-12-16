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
public class CalendarOcrSingleGapActual187HostTest {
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

    static void fixture()throws Exception{
        owner=read(task.resolve("owner.json"));taskId=s(owner,"task_id");ownerSha=s(owner,"instruction_utf8_sha256");
        check("b9fae7851a244c4d8d687abd4632980f".equals(taskId),"exact failed actual task");
        String instruction=s(owner,"instruction");
        check(sha(instruction.getBytes(StandardCharsets.UTF_8)).equals(ownerSha),"actual immutable owner digest");
        Map<String,Object> ex=map(map(owner.get("task_authorization")).get("execution_target"));
        goal=NativeAppGoal.parse(instruction,NativeAppGoal.CTRIP_PACKAGE);
        check(goal!=null,"production goal reader accepts exact captured owner");goalSha=goal.contractSha256;
        check(goalSha.equals(map(ex.get("native_goal")).get("contract_sha256"))&&LocalDate.of(2026,12,12).equals(goal.departureDate),
                "actual owner's complete parsed date and goal digest retained");
        offer=read(task.resolve("native-calendar-date-offer.json"));source=map(offer.get("source"));
        Map<String,Object> f=map(source.get("source_frame"));obsId=s(f,"observation_id");
        byte[] phoneBytes=bytes(task.resolve("native-app-frame-"+obsId+".json"));Map<String,Object> phone=json(phoneBytes);
        check(sha(phoneBytes).equals(f.get("phone_observation_record_sha256")),"full actual PhoneObservation hash");
        Map<String,Object> background=map(phone.get("background_session")),w=map(background.get("actual_profile_window"));
        ProfileTarget profile=ProfileTarget.fromWire(s(background,"profile_target_wire"));
        check(s(f,"execution_target_sha256").equals(ex.get("target_sha256"))
                &&s(f,"task_authorization_sha256").equals(owner.get("task_authorization_sha256")),"actual retained target and authorization identities agree");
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
        facts=new NativeAppEvidence.Frame(taskId,ownerSha,s(f,"execution_target_sha256"),s(f,"task_authorization_sha256"),s(f,"actual_selection_sha256"),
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

        originalOcr=read(task.resolve("step-04-calendar-ocr.json"));
        originalPrompt=read(task.resolve("step-04-calendar-prompt.json"));
        actualRawRecord=read(task.resolve("native-calendar-model-raw-da02e93e6750488e9bd3c4a4b44a31d7.json"));
        actualRaw=s(actualRawRecord,"raw_text");modelRaw=json(actualRaw.getBytes(StandardCharsets.UTF_8));
        check("82220a5347b0c69a61e2f55d0fd366a92d37d44317179551ad986c486975be02".equals(sha(actualRaw.getBytes(StandardCharsets.UTF_8)))
                &&n(actualRawRecord,"raw_utf8_bytes")==173,"exact actual fourth-round all-zero model output");
        check("da02e93e6750488e9bd3c4a4b44a31d7".equals(actualRawRecord.get("request_id"))
                &&obsId.equals(actualRawRecord.get("observation_id"))&&taskId.equals(actualRawRecord.get("task_id")),"same actual task/request/observation");
        check(originals.get(task.resolve("step-04-calendar-ocr.json").toAbsolutePath().toString()).equals("6cbecf6e5b1ca0b5461067bfec3226f375f1e5a9d3fa83993134a69038dccd16"),"actual OCR byte hash");
        check(originals.get(task.resolve("step-04-calendar-prompt.json").toAbsolutePath().toString()).equals("018ca702198aeb5def30e0b475dbaa2cdb1ae914ba75c29b5315f926ac360724"),"actual prompt byte hash");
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

    static NativeCalendarDateIntent.Rect gap(){return envelope.projection.completeCellPixelCover(10);}
    static void extra(Map<String,Object> o,String text,int l,int t,int r,int b){
        Map<String,Object> v=new LinkedHashMap<String,Object>();v.put("text",text);v.put("score",0.5);
        bounds(v,l,t,r,b);list(o.get("text_boxes")).add(v);
    }
    static void remove(Map<String,Object> o,String text){list(o.get("text_boxes")).remove(reading(o,text));}
    static void hostNine(Map<String,Object> o){extra(o,"9",599,339,623,391);}
    static void positive(String name,Mutation m)throws Exception{
        test(name,()->check(grid(changed(m)).originalDateCandidate()!=null,"named HOST boundary retains a data-only candidate"));
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("baseline187|candidate188 OUT TASK");
        candidate="candidate188".equals(args[0]);
        if(!candidate&&!"baseline187".equals(args[0]))throw new IllegalArgumentException("mode");
        task=Paths.get(args[2]);fixture();
        test("actual_187_missing_non_target_numeral_before_after",()->{
            NativeCalendarOcrEvidence.Grid g=grid(originalOcr);NativeCalendarOcrEvidence.DateCandidate c=g.originalDateCandidate();
            if(!candidate){check(c==null,"real187 reproduces the actual OCR fallback");return;}
            check(c!=null&&c.day==12&&c.targetIndex==13,"real188 retains directly observed target12 in original slot13");
            c.requireFor(envelope,g);Map<String,Object> e=c.evidence();actualCandidateEvidence=e;
            check("hepta.native-calendar-original-ocr-candidate.v2".equals(e.get("schema")),"one unread slot uses explicit v2");
            check(Boolean.FALSE.equals(e.get("target_row_all_seven_dates_directly_observed")),"six is never reported as seven");
            check(i(e,"target_row_direct_numeric_count")==6&&i(e,"unread_internal_non_target_slot_index")==10
                    &&i(e,"unread_slot_value")==0,"unread original slot remains zero without supplying9");
            check("12".equals(e.get("original_target_text"))&&list(e.get("original_target_bounds")).equals(Arrays.asList(1090,338,1151,392)),
                    "original target glyph and bounds unchanged");
            List<Object> seen=list(e.get("directly_observed_numeric_readings"));check(seen.size()==28,"only28 original pure integers retained");
            Set<String> text=new HashSet<String>();int inRow=0;
            for(Object raw:seen){Map<String,Object> v=map(raw);int ix=i(v,"original_reading_index");
                check(v.get("original_text").equals(map(list(originalOcr.get("text_boxes")).get(ix)).get("text")),"every reading remains verbatim");
                text.add(s(v,"original_text"));if(i(v,"slot_index")/7==1)inRow++;
            }
            check(inRow==6&&!text.contains("1")&&!text.contains("4")&&!text.contains("9"),"unknown dates remain absent from source readings");
            for(String k:Arrays.asList("missing_dates_filled","weekday_origin_inferred","model_transcript_created","ocr_is_date_correctness_proof",
                    "date_selection_verified","grants_dispatch_authority"))check(Boolean.FALSE.equals(e.get(k)),"data only: "+k);
            NativeCalendarDateIntent intent=NativeCalendarDateIntent.fromOriginalOcr(envelope,c);
            check(intent.modelVisibleDays==null&&intent.modelTargetIndex==null&&Boolean.FALSE.equals(intent.evidence().get("model_issued"))
                    &&Boolean.FALSE.equals(intent.evidence().get("grants_dispatch_authority")),"no model transcript or dispatch capability");
        });
        test("actual_all_zero_visual_output_still_rejected",()->{
            check(s(modelRaw,"visible_days").equals("0,0,0,0,0,0,0;0,0,0,0,0,0,0;0,0,0,0,0,0,0;0,0,0,0,0,0,0;0,0,0,0,0,0,0"),"original35zero output retained");
            rejects(()->NativeCalendarDateIntent.parse(actualRaw,envelope),"requested day must be read exactly once");
        });
        test("actual_OCR_presentation_and_grammar_unchanged",()->{
            NativeCalendarOcrEvidence.Grid g=grid(originalOcr);
            check(sameJson(g.presentation().toMap(),map(originalPrompt.get("bound_calendar_evidence")).get("untrusted_local_ocr")),"all original strings and slots remain");
            NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(envelope);
            check(p.grammarSha256.equals(offer.get("grammar_sha256"))&&p.grammarSha256.equals(actualRawRecord.get("grammar_sha256")),
                    "exact original grammar unchanged");p.close();
        });
        test("fact_replay_cannot_claim_live_capture_or_permission",()->{
            rejects(()->envelope.image.requireCurrent(),"no live ownership check");
            rejects(()->envelope.projection.modelFrame.requireCurrent(),"no live ownership check");
            check(NativeCalendarDateProtocol.ACTION_MS==8000&&NativeCalendarDateEnvelope.FRESH_CAPTURE_MS==2000,"original timing constants");
        });
        test("whole_month_identical_pixels_positive",()->check(comparePixels(originalCrop)==null,"identical entire actual month crop"));
        test("changed_title_pixel_refused",()->rejects(()->comparePixels(mutatePixel(30,30)),"fresh month-title and complete target-month pixels changed"));
        test("changed_target_glyph_pixel_refused",()->rejects(()->comparePixels(mutatePixel(1110,360)),"fresh month-title and complete target-month pixels changed"));
        test("changed_target_price_pixel_refused",()->rejects(()->comparePixels(mutatePixel(1110,410)),"fresh month-title and complete target-month pixels changed"));
        test("changed_unread_slot_pixel_refused",()->rejects(()->comparePixels(mutatePixel(610,360)),"fresh month-title and complete target-month pixels changed"));
        if(candidate){
            refuseCandidate("missing_target_never_inferred",o->remove(o,"12"));
            refuseCandidate("unknown_target_never_inferred",o->reading(o,"12").put("text","?"));
            refuseCandidate("duplicate_target_same_slot",o->list(o.get("text_boxes")).add(copy(reading(o,"12"))));
            refuseCandidate("duplicate_target_other_slot",o->reading(o,"19").put("text","12"));
            refuseCandidate("target_merged_text",o->reading(o,"12").put("text","11 12"));
            refuseCandidate("two_unread_non_target_slots",o->remove(o,"8"));
            refuseCandidate("unread_left_edge_slot",o->{hostNine(o);remove(o,"6");});
            refuseCandidate("unread_target_at_right_edge",o->{hostNine(o);remove(o,"12");});
            positive("other_internal_non_target_gap_is_not_hardcoded",o->{hostNine(o);remove(o,"7");});
            test("complete_seven_row_keeps_original_v1_evidence",()->{
                NativeCalendarOcrEvidence.DateCandidate c=grid(changed(o->hostNine(o))).originalDateCandidate();
                check(c!=null&&"hepta.native-calendar-original-ocr-candidate.v1".equals(c.evidence().get("schema"))
                        &&Boolean.TRUE.equals(c.evidence().get("target_row_all_seven_dates_directly_observed")),"unchanged seven-read branch");
                check(!c.evidence().containsKey("unread_slot_value"),"no new unknown metadata in old complete branch");
            });
            for(String value:Arrays.asList("","?","0"," ","¥9","9x")){
                final String text=value;refuseCandidate("unread_slot_any_original_box_"+text,o->extra(o,text,599,350,623,390));
            }
            refuseCandidate("unread_slot_crossing_empty_box",o->{NativeCalendarDateIntent.Rect g=gap();extra(o,"",g.left-1,g.top+20,g.left+1,g.top+40);});
            refuseCandidate("unread_slot_outward_rounding_gutter_box",o->{NativeCalendarDateIntent.Rect g=gap();extra(o,"?",g.left,g.top+20,g.left+1,g.top+40);});
            refuseCandidate("unread_slot_right_boundary_overlap",o->{NativeCalendarDateIntent.Rect g=gap();extra(o,"?",g.right-1,g.top+20,g.right+1,g.top+40);});
            positive("unread_slot_half_open_left_touch_is_not_overlap",o->{NativeCalendarDateIntent.Rect g=gap();extra(o,"?",g.left-1,g.top+20,g.left,g.top+40);});
            positive("unread_slot_half_open_right_touch_is_not_overlap",o->{NativeCalendarDateIntent.Rect g=gap();extra(o,"?",g.right,g.top+20,g.right+1,g.top+40);});
            refuseCandidate("original_non_target_glyph_below_date_band",o->bounds(reading(o,"8"),426,393,455,432));
            refuseCandidate("price_without_currency_cannot_replace_target",o->{
                remove(o,"12");Map<String,Object> price=reading(o,"¥240");Map<String,Object> below=map(copy(price));
                price.put("text","12");bounds(below,1081,427,1163,438);list(o.get("text_boxes")).add(below);
            });
            refuseCandidate("tiny_price_scale_target_with_separate_currency",o->bounds(reading(o,"12"),1090,350,1151,382));
            refuseCandidate("target_38px_below_quarter_scale",o->bounds(reading(o,"12"),1090,338,1151,376));
            positive("target_39px_quarter_scale_boundary",o->bounds(reading(o,"12"),1090,338,1151,377));
            refuseCandidate("non_target_38px_below_quarter_scale",o->bounds(reading(o,"7"),253,343,287,381));
            positive("non_target_39px_quarter_scale_boundary",o->bounds(reading(o,"7"),253,343,287,382));
            refuseCandidate("insufficient_common_band",o->bounds(reading(o,"8"),426,357,455,396));
            positive("exact_half_tallest_common_band",o->bounds(reading(o,"8"),426,356,455,395));
            refuseCandidate("large_merged_glyph",o->bounds(reading(o,"8"),426,310,455,387));
            refuseCandidate("wrong_row_original_numeric_box",o->bounds(reading(o,"8"),426,503,455,550));
            refuseCandidate("crossing_column_original_numeric_box",o->bounds(reading(o,"8"),520,347,540,386));
            refuseCandidate("unassigned_numeric_reading",o->extra(o,"1",30,10,50,30));
            refuseCandidate("wrong_slot_spacing_gap_is_not_filled",o->reading(o,"10").put("text","9"));
            refuseCandidate("swapped_adjacent_dates",o->{Object b=copy(reading(o,"11").get("bounds"));reading(o,"11").put("bounds",copy(reading(o,"12").get("bounds")));reading(o,"12").put("bounds",b);});
            refuseCandidate("target_price_overlaps_own_date",o->bounds(reading(o,"¥240"),1081,391,1163,425));
            refuseCandidate("target_currency_missing",o->remove(o,"¥240"));
            refuseCandidate("target_currency_duplicate",o->list(o.get("text_boxes")).add(copy(reading(o,"¥240"))));
            refuseCandidate("unknown_extra_target_text",o->extra(o,"unknown",1081,427,1163,438));
            refuseRecord("foreign_task",o->o.put("task_id","00000000000000000000000000000000"),"same actual task/owner/image");
            refuseRecord("foreign_owner",o->o.put("owner_sha256",String.join("",Collections.nCopies(64,"0"))),"same actual task/owner/image");
            refuseRecord("foreign_observation",o->o.put("observation_id","00000000000000000000000000000000"),"same actual task/owner/image");
            refuseRecord("stale_image_hash",o->o.put("image_sha256",String.join("",Collections.nCopies(64,"0"))),"same actual task/owner/image");
            refuseRecord("fractional_box",o->reading(o,"8").put("bounds",Arrays.asList(426,347.5,455,386)),"original integer OCR bounds and clocks required");
            refuseRecord("expired_original_task_clock",o->o.put("returned_elapsed_ms",o.get("original_task_deadline_elapsed_ms")),"original OCR enclosing clocks and unchanged task deadline required");
            test("wrong_observed_month",()->rejects(()->NativeCalendarOcrEvidence.Grid.from(withMonth(LocalDate.of(2027,1,1)),originalOcr),"actually observed requested month"));
            test("equivalent_copied_grid_cannot_rebind_candidate",()->{
                NativeCalendarOcrEvidence.Grid a=grid(originalOcr),b=grid(originalOcr);
                NativeCalendarOcrEvidence.DateCandidate c=a.originalDateCandidate();
                rejects(()->c.requireFor(envelope,b),"same immutable original OCR candidate/source/grid required");
            });
            test("caller_map_mutation_does_not_change_original_snapshot",()->{
                Map<String,Object> o=map(copy(originalOcr));NativeCalendarOcrEvidence.Grid g=grid(o);reading(o,"12").put("text","?");
                check("12".equals(g.originalDateCandidate().evidence().get("original_target_text")),"source snapshot immutable");
            });
        }
        for(Map.Entry<String,String> e:new TreeMap<String,String>(originals).entrySet())
            check(sha(Files.readAllBytes(Paths.get(e.getKey()))).equals(e.getValue()),"every exact input remains unchanged");
        JSONObject report=new JSONObject().put("schema","hepta.calendar-ocr-single-gap-actual187-host.v1").put("passed",true)
                .put("mode",args[0]).put("cases",cases.size()).put("assertions",assertions).put("case_names",cases)
                .put("actual_task_id",taskId).put("actual_observation_id",obsId).put("originals",originals)
                .put("actual_original_candidate_available",candidate).put("actual_all_zero_model_refused",true)
                .put("phone_operations",0).put("model_execution",false).put("fresh_phone_capture_proved",false)
                .put("date_selection_succeeded",false).put("business_succeeded",false).put("input_authority_created",false)
                .put("fixture_boundary","Persisted real Frame/goal/geometry/crop/OCR plus named HOST counterfactuals; no live currentness callback or Android input.");
        if(actualCandidateEvidence!=null)report.put("actual_candidate_evidence",actualCandidateEvidence);
        Files.write(Paths.get(args[1]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("mode",args[0]).put("passed",true).put("cases",cases.size()).put("assertions",assertions));
    }
}
