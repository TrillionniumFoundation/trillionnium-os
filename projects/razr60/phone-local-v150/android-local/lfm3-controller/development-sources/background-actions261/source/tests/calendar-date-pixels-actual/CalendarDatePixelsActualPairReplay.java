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

/** Original159 model/source/fresh bytes -> production pure date-pixel comparison.
 * No CurrentFrame currentness callback, capture, AcceptedRequest, Session
 * registration, input permit or phone/model execution is supplied by this host replay.
 * Image/metadata mutations below are explicitly counterfactual negative controls. */
public final class CalendarDatePixelsActualPairReplay extends CalendarTranscriptionActualInputsReplay {
    static Map<String,Object> originalPhone,freshPhone,registration,app,nativeResult;
    static NativeCalendarDateIntent actualIntent;
    static NativeCalendarOcrEvidence.Grid originalGrid;
    static NativeCalendarDateProjection.Pixels oldPixels,freshPixels;
    static final String FRESH="30827e4ceeed42a89e6a73508d56cd4c";
    static Method compare;
    static void fixture160(Path settings)throws Exception{
        owner=read(task.resolve("owner.json"));taskId=s(owner,"task_id");ownerSha=s(owner,"instruction_utf8_sha256");
        check("aef7ebc4d5444489ad1fb5be6391adb0".equals(taskId),"exact failed actual task");
        String instruction=s(owner,"instruction");
        check(sha(instruction.getBytes(StandardCharsets.UTF_8)).equals(ownerSha),"actual immutable owner digest");
        Map<String,Object> ex=map(map(owner.get("task_authorization")).get("execution_target")),res=map(ex.get("automatic_target_resolution"));
        BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(new String(bytes(settings),StandardCharsets.UTF_8));
        check(saved.sha256.equals(res.get("saved_target_list_sha256"))&&"6593ebba5c49c669511d967ad5234eb8f5bb545ceb6d4521b81dc7048b9014d7".equals(saved.sha256),"actual saved visual target snapshot");
        TaskAuthorization initial=TaskAuthorization.parse(instruction);
        BackgroundAutoTargetResolver.Resolution resolved=BackgroundAutoTargetResolver.resolve(instruction,saved,initial);
        BackgroundAutoTargetPreferences.Entry entry=resolved.choose(s(res,"selected_instance"));
        check("gui-owl-1.5-4b-instruct-i1-q4_0".equals(entry.modelProfile)&&"npu".equals(entry.compute),"actual saved GUI-Owl image tools target");
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(instruction,resolved.confirm(entry,s(res,"start_nonce"),
                s(res,"actual_runtime_generation_id"),s(res,"actual_runtime_configuration_sha256")));
        BackgroundSession.Selection selection=new BackgroundSession.Selection(target,true,false);
        TaskAuthorization authorization=initial.forExecutionSelection(selection);
        goal=target.nativeGoal;goalSha=goal.contractSha256;
        check(target.targetSha256.equals(ex.get("target_sha256"))&&authorization.sha256.equals(owner.get("task_authorization_sha256")),"real target/authorization construction from owner");
        check(goalSha.equals(map(ex.get("native_goal")).get("contract_sha256"))&&LocalDate.of(2026,12,12).equals(goal.departureDate),"actual owner date retained privately");
        offer=read(task.resolve("native-calendar-date-offer.json"));source=map(offer.get("source"));
        Map<String,Object> f=map(source.get("source_frame"));obsId=s(f,"observation_id");
        byte[] phoneBytes=bytes(task.resolve("native-app-frame-"+obsId+".json"));Map<String,Object> phone=json(phoneBytes);originalPhone=phone;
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
        originalPrompt=map(read(task.resolve("step-03-calendar-prompt.json")).get("prompt"));
        actualRaw=new String(bytes(diag.resolve("raw.txt")),StandardCharsets.UTF_8);
        check(actualRaw.getBytes(StandardCharsets.UTF_8).length==195
                &&sha(actualRaw.getBytes(StandardCharsets.UTF_8)).equals("335f2caf9724f69e97c65be7cc4b1d87a75a17a07e13193ca3f234f89a9291a7"),
                "exact complete compact native readout preserved");
        registration=read(task.resolve("native-calendar-model-registration.json"));
        app=read(diag.resolve("app-receipt.json"));nativeResult=read(diag.resolve("native-result.json"));
        Map<String,Object> accepted=map(registration.get("accepted_request"));
        check(taskId.equals(app.get("task_id"))&&"42a7936a78374ffb805bcb12daa8d278".equals(app.get("request_id"))
                &&app.get("request_id").equals(nativeResult.get("request_id"))
                &&app.get("request_id").equals(accepted.get("request_id")),"exact third actual request");
        check(sha(bytes(diag.resolve("app-receipt.json"))).equals(accepted.get("app_receipt_sha256"))
                &&sha(actualRaw.getBytes(StandardCharsets.UTF_8)).equals(accepted.get("raw_sha256")),"actual accepted receipt/raw hashes");
        check(n(app,"actual_exit_code")==0&&Boolean.TRUE.equals(app.get("native_contract_valid"))
                &&n(nativeResult,"native_return_code")==0&&Boolean.TRUE.equals(nativeResult.get("generation_completed"))
                &&Boolean.TRUE.equals(nativeResult.get("eog_observed")),"actual native generation completed and exited zero");
        Map<String,Object> screen=map(map(app.get("original_inputs")).get("screen.png"));
        check(n(screen,"bytes")==cropPng.length&&sha(cropPng).equals(screen.get("sha256"))
                &&sha(cropPng).equals(accepted.get("screen_sha256")),"actual model input image fully linked");
        actualIntent=NativeCalendarDateIntent.parse(actualRaw,envelope);
        check(same(actualIntent.evidence(),registration.get("intent")),"all parsed intent fields exactly match actual registration");
        originalGrid=NativeCalendarOcrEvidence.Grid.from(envelope,originalOcr);
        check(n(originalOcr,"image_width")==1224&&list(originalOcr.get("text_boxes")).size()==59,"complete actual59 OCR boxes");
        Map<String,Object> veto=originalGrid.requireConsistent(actualIntent);
        check(n(veto,"target_slot_index")==13&&Boolean.TRUE.equals(veto.get("unique_original_ocr_target_same_slot"))
                &&Boolean.TRUE.equals(veto.get("nonzero_slot_spacing_consistent")),"actual correct12 at r2c7, no grid synthesis");
        freshPhone=read(task.resolve("native-calendar-fresh-frame-"+FRESH+".json"));
        check("2e612788460b3f00e49d979d10748e1a6800ba92e060354fab86f92dbf20254b".equals(sha(bytes(task.resolve("native-calendar-fresh-frame-"+FRESH+".json")))),
                "complete actual fresh PhoneObservation hash");
        for(String key:Arrays.asList("package","screen_width","screen_height","rotation","window_id","window","app_tree_sha256","observation_state_sha256","nodes"))
            check(sameJson(originalPhone.get(key),freshPhone.get(key)),"whole actual fresh identity/tree field unchanged: "+key);
        check(FRESH.equals(freshPhone.get("observation_id"))&&n(freshPhone,"captured_elapsed_ms")==2096324951L,
                "actual distinct later fresh capture, never relabelled original");
        Map<String,Object> fw=map(map(freshPhone.get("background_session")).get("actual_profile_window"));
        for(String key:Arrays.asList("generation","target_identity_sha256","task_token_id","display_id","window_id","task_id","parent_task_id","user_id","user_serial","full_uid"))
            check(sameJson(w.get(key),fw.get(key)),"actual owned profile/window identity preserved: "+key);
        check(!w.get("proof_id").equals(fw.get("proof_id"))&&n(fw,"observed_elapsed_ms")>n(w,"observed_elapsed_ms"),"new actual privileged window witness");
        byte[] freshPng=bytes(task.resolve(FRESH+".png"));
        check(sha(freshPng).equals(freshPhone.get("screen_sha256"))&&freshPng.length==473289,"complete actual fresh PNG hash/bytes");
        oldPixels=actualCrop;freshPixels=pixels(freshPng).crop(rect(map(map(proj.get("geometry")).get("source_rect"))));
        for(String id:Arrays.asList(obsId,FRESH)){
            Map<String,Object> phoneFor=id.equals(obsId)?originalPhone:freshPhone;
            Map<String,Object> c=read(task.resolve(id+"-pixels-native-census.json"));
            check(Boolean.TRUE.equals(c.get("complete_original_graph"))&&Boolean.FALSE.equals(c.get("retained_subset_used_as_full_census"))
                    &&Boolean.FALSE.equals(c.get("same_instant_pixels_and_ax_claimed"))
                    &&c.get("png_sha256").equals(phoneFor.get("screen_sha256")),"complete original full-census wrapper and PNG binding "+id);
            Map<String,Object> cc=map(phoneFor.get("collection"));
            check(n(cc,"visited_nodes")==32&&n(cc,"retained_nodes")==31&&n(cc,"pending_nodes_at_stop")==0
                    &&n(cc,"child_slots_omitted_by_traversal_limit")==0&&n(cc,"nodes_omitted_by_node_limit")==0
                    &&n(cc,"nodes_omitted_by_text_limit")==0&&!Boolean.TRUE.equals(phoneFor.get("nodes_truncated")),"complete actual traversal "+id);
        }
        if(candidate){
            compare=NativeCalendarDateProjection.class.getDeclaredMethod("compareDatePixels",NativeCalendarDateProjection.Pixels.class,
                    NativeCalendarOcrEvidence.Grid.class,NativeCalendarDateIntent.class);compare.setAccessible(true);
        }
    }
    static Object compared(NativeCalendarDateProjection.Pixels p,NativeCalendarOcrEvidence.Grid g,NativeCalendarDateIntent i)throws Exception{
        return compare.invoke(envelope.projection,p,g,i);
    }
    static Map<String,Object> evidence(Object bands)throws Exception{
        Field f=bands.getClass().getDeclaredField("evidence");f.setAccessible(true);return map(f.get(bands));
    }
    static NativeCalendarDateProjection.Pixels changed(int x,int y)throws Exception{
        int[] pixels=freshPixels.copyArgb();pixels[y*freshPixels.width+x]^=0x00010101;
        return new NativeCalendarDateProjection.Pixels(freshPixels.width,freshPixels.height,pixels);
    }
    static NativeCalendarDateProjection.Pixels block(int left,int top,int right,int bottom)throws Exception{
        int[] pixels=freshPixels.copyArgb();
        for(int y=top;y<bottom;y++)for(int x=left;x<right;x++)pixels[y*freshPixels.width+x]=0xff666666;
        return new NativeCalendarDateProjection.Pixels(freshPixels.width,freshPixels.height,pixels);
    }
    static Map<String,Object> mutatedOcr(){return map(copy(originalOcr));}
    static void changedOcrRejected(Map<String,Object> record)throws Exception{
        rejects(()->compared(freshPixels,NativeCalendarOcrEvidence.Grid.from(envelope,record),actualIntent),"date/state");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=5)throw new IllegalArgumentException("baseline|candidate OUT TASK SETTINGS DIAGNOSTIC_REQUEST_DIR");
        candidate="candidate".equals(args[0]);if(!candidate&&!"baseline".equals(args[0]))throw new IllegalArgumentException("mode");
        task=Paths.get(args[2]);diag=Paths.get(args[4]);fixture160(Paths.get(args[3]));
        Map<String,Object> details=new LinkedHashMap<String,Object>();
        test("actual_whole_month_difference_is_exactly_reproduced",()->{
            check(!oldPixels.same(freshPixels),"baseline complete crop pixel check rejects real pair");
            int[] a=oldPixels.copyArgb(),b=freshPixels.copyArgb();int count=0,left=oldPixels.width,top=oldPixels.height,right=0,bottom=0;
            for(int index=0;index<a.length;index++)if(a[index]!=b[index]){
                count++;int x=index%oldPixels.width,y=index/oldPixels.width;left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x+1);bottom=Math.max(bottom,y+1);
            }
            check(count==37346&&left==277&&top==913&&right==946&&bottom==969,"exact actual disappearing bottom-overlay difference");
            details.put("actual_changed_pixels",count);details.put("actual_changed_bounds",Arrays.asList(left,top,right,bottom));
        });
        test("actual_task_and_native_results_remain_distinct",()->{
            Map<String,Object> r=read(task.resolve("result.json")),a=read(task.resolve("native-calendar-fresh-read-attempt.json"));
            check("failed".equals(r.get("status"))&&Boolean.FALSE.equals(r.get("completion_verified"))&&Boolean.TRUE.equals(r.get("cleanup_known")),"business failure preserved");
            check(Boolean.FALSE.equals(a.get("input_attempted"))&&Boolean.TRUE.equals(a.get("fresh_read_slot_consumed")),"no date input was attempted");
            check(n(nativeResult,"generated_tokens_including_eog")>0&&n(nativeResult,"generated_tokens_including_eog")<=256,"real generation within unchanged output limit");
            check(Boolean.FALSE.equals(registration.get("calendar_permit_issued")),"actual registration alone did not issue permit");
        });
        test("private_comparison_has_no_live_authority_or_new_budget",()->{
            rejects(()->envelope.image.requireCurrent(),"no live ownership check");
            check(NativeCalendarDateProtocol.ACTION_MS==8000L&&NativeCalendarDateEnvelope.FRESH_CAPTURE_MS==2000L,"8s and2s unchanged");
            check(LocalRuntimeConfig.GENERATION_TOKENS==256,"generation limit unchanged");
        });
        if(candidate){
            test("actual_pair_passes_bound_date_state_comparison_only",()->{
                Object bands=compared(freshPixels,originalGrid,actualIntent);check(bands!=null,"actual price-band branch used");
                Map<String,Object> e=evidence(bands);details.put("candidate_regions",e);
                check(Boolean.FALSE.equals(e.get("grants_dispatch_authority"))&&Boolean.FALSE.equals(e.get("lower_price_band_proves_date_or_fare")),"comparison is no date/fare/dispatch proof");
                check(n(e,"target_slot_index")==13,"real model-selected target unchanged");
                List<Object> rows=list(e.get("rows"));check(rows.size()==5,"every observed week protected");
                check(Boolean.TRUE.equals(map(rows.get(0)).get("complete_row_retained")),"unpriced unreadable first row retains all pixels");
                check(Boolean.TRUE.equals(map(rows.get(4)).get("separated_lower_price_band")),"actual final row has complete separated date/price evidence");
                check(i(map(map(rows.get(4)).get("date_state_bounds")),"bottom")>=895,"complete observed last-row half-open digit boxes protected");
            });
            test("strict_equal_crop_remains_original_preferred_path",()->check(compared(oldPixels,null,null)==null,"no OCR needed to preserve strict whole-crop equality"));
            test("missing_original_ocr_cannot_relax_pixels",()->rejects(()->compared(freshPixels,null,actualIntent),"complete target-month"));
            test("missing_model_intent_cannot_relax_pixels",()->rejects(()->compared(freshPixels,originalGrid,null),"complete target-month"));
            test("all_actual_day_glyphs_and_disabled_glyph_colors_are_protected",()->{
                int count=0;
                for(Object raw:list(originalOcr.get("text_boxes"))){
                    Map<String,Object> box=map(raw);String text=s(box,"text");List<Object> b=list(box.get("bounds"));
                    int l=((Number)b.get(0)).intValue(),t=((Number)b.get(1)).intValue(),rr=((Number)b.get(2)).intValue(),bb=((Number)b.get(3)).intValue();
                    if(t<120||!text.matches("[1-9]|[12][0-9]|3[01]|T|△"))continue;
                    int[] image=freshPixels.copyArgb();Map<Integer,Integer> colors=new HashMap<Integer,Integer>();
                    for(int y=t;y<bb;y++)for(int x=l;x<rr;x++){
                        int color=image[y*freshPixels.width+x];colors.put(color,colors.containsKey(color)?colors.get(color)+1:1);
                    }
                    int background=0,largest=0;
                    for(Map.Entry<Integer,Integer> e:colors.entrySet())if(e.getValue()>largest){background=e.getKey();largest=e.getValue();}
                    int gx=-1,gy=-1;
                    for(int y=t;y<bb&&gx<0;y++)for(int x=l;x<rr;x++)if(image[y*freshPixels.width+x]!=background){gx=x;gy=y;break;}
                    check(gx>=0,"actual glyph has a non-background original pixel");final int x=gx,y=gy;
                    rejects(()->compared(changed(x,y),originalGrid,actualIntent),"date/state");count++;
                }
                check(count==31,"all31 actual date glyph boxes, including raw T/triangle misreads and grey disabled dates");details.put("glyph_negative_count",count);
            });
            test("selected_blue_background_is_protected",()->rejects(()->compared(changed(400,310),originalGrid,actualIntent),"date/state"));
            test("month_title_change_is_protected",()->rejects(()->compared(changed(60,45),originalGrid,actualIntent),"date/state"));
            test("complete_target_cell_includes_its_price_and_lower_background",()->{
                rejects(()->compared(changed(1120,420),originalGrid,actualIntent),"date/state");
                rejects(()->compared(changed(1100,440),originalGrid,actualIntent),"date/state");
                rejects(()->compared(changed(1038,420),originalGrid,actualIntent),"date/state");
            });
            test("overlay_covering_dates_or_target_is_rejected",()->{
                rejects(()->compared(block(277,850,946,969),originalGrid,actualIntent),"date/state");
                rejects(()->compared(block(1080,400,1160,440),originalGrid,actualIntent),"date/state");
            });
            test("counterfactual_calendar_date_row_translation_is_rejected",()->{
                int[] p=freshPixels.copyArgb(),q=p.clone();
                for(int y=792;y<900;y++)for(int x=16;x<1209;x++)q[y*freshPixels.width+x]=p[y*freshPixels.width+x-1];
                rejects(()->compared(new NativeCalendarDateProjection.Pixels(freshPixels.width,freshPixels.height,q),originalGrid,actualIntent),"date/state");
            });
            test("counterfactual_nontarget_price_band_has_no_date_or_fare_authority",()->{
                Object b=compared(changed(780,920),originalGrid,actualIntent);
                check(Boolean.FALSE.equals(evidence(b).get("lower_price_band_proves_date_or_fare")),"allowed price-only variation is not a quoted fare result");
            });
            test("missing_same_slot_day_evidence_keeps_entire_row",()->{
                Map<String,Object> o=mutatedOcr();List<Object> b=list(o.get("text_boxes"));
                for(Iterator<Object> it=b.iterator();it.hasNext();)if("29".equals(s(map(it.next()),"text"))){it.remove();break;}
                changedOcrRejected(o);
            });
            test("conflicting_same_slot_day_evidence_keeps_entire_row",()->{
                Map<String,Object> o=mutatedOcr();
                for(Object b:list(o.get("text_boxes")))if("29".equals(s(map(b),"text")))map(b).put("text","28");
                changedOcrRejected(o);
            });
            test("missing_price_layout_keeps_entire_row",()->{
                Map<String,Object> o=mutatedOcr();
                for(Object b:list(o.get("text_boxes"))){Map<String,Object> v=map(b);List<Object> p=list(v.get("bounds"));
                    if(((Number)p.get(1)).intValue()>890&&s(v,"text").startsWith("¥"))v.put("text","价格不明");}
                changedOcrRejected(o);
            });
            test("price_box_above_day_cannot_shrink_protection",()->{
                Map<String,Object> o=mutatedOcr();
                for(Object b:list(o.get("text_boxes"))){Map<String,Object> v=map(b);List<Object> p=list(v.get("bounds"));
                    if(((Number)p.get(1)).intValue()>890&&s(v,"text").startsWith("¥")){p.set(1,840);p.set(3,870);}}
                changedOcrRejected(o);
            });
            test("tiny_misread_day_box_cannot_enable_layout",()->{
                Map<String,Object> o=mutatedOcr();
                for(Object b:list(o.get("text_boxes")))if("29".equals(s(map(b),"text"))){List<Object> p=list(map(b).get("bounds"));p.set(3,((Number)p.get(1)).intValue()+1);}
                changedOcrRejected(o);
            });
            test("wrong_owner_frame_or_image_ocr_is_rejected",()->{
                for(String key:Arrays.asList("task_id","owner_sha256","observation_id","image_sha256")){
                    Map<String,Object> o=mutatedOcr();o.put(key,key.endsWith("sha256")?String.join("",Collections.nCopies(64,"0")):String.join("",Collections.nCopies(32,"0")));
                    rejects(()->NativeCalendarOcrEvidence.Grid.from(envelope,o),"same actual task/owner/image");
                }
            });
        }
        for(Map.Entry<String,String> e:originals.entrySet())check(sha(Files.readAllBytes(Paths.get(e.getKey()))).equals(e.getValue()),"every original file remains unchanged");
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("passed",true);report.put("mode",candidate?"candidate":"baseline");
        report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_names",cases);report.put("originals",originals);
        report.put("details",details);report.put("actual_model_output_rewritten",false);report.put("phone_operations",0);
        report.put("live_currentness_or_accepted_request_fabricated",false);report.put("actual_phone_date_selection_success",false);
        report.put("positive_scope","actual original/fresh pixel pair through production pure comparison only");
        Files.write(Paths.get(args[1]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("passed",true).put("mode",candidate?"candidate":"baseline").put("cases",cases.size()).put("assertions",assertions));
    }
}
