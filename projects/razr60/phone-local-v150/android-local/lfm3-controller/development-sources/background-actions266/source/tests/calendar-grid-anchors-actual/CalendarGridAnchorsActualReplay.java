package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Exact 165 calendar failure with immutable originals. Any successful
 * transcription/clock/currentness/receipt map below is an explicitly authored
 * host control. No opaque Adapter proof, model, phone or input permit is made. */
public final class CalendarGridAnchorsActualReplay extends CalendarTranscriptionActualInputsReplay {
    static final String REQUEST="9bba296665154673b0a73189e008427f";
    static final String ACTUAL_WRONG_GRID="0,0,0,1,2,3,4;6,7,8,9,10,11,12;13,14,15,16,17,18,19;20,21,22,23,24,25,26;27,28,29,30,31,0,0";
    static Map<String,Object> request,app,nativeResult,delivery;
    static Path work;
    static int hostCurrentnessChecks;
    static final Map<String,Object> details=new LinkedHashMap<String,Object>();
    static void fixtureActual(Path settings)throws Exception{
        owner=read(task.resolve("owner.json"));taskId=s(owner,"task_id");ownerSha=s(owner,"instruction_utf8_sha256");
        check("60ca0f71a7b4470fb348a36c87a39b64".equals(taskId),"exact failed actual task");
        String instruction=s(owner,"instruction");
        check(sha(instruction.getBytes(StandardCharsets.UTF_8)).equals(ownerSha),"actual immutable owner digest");
        Map<String,Object> ex=map(map(owner.get("task_authorization")).get("execution_target")),res=map(ex.get("automatic_target_resolution"));
        BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(new String(bytes(settings),StandardCharsets.UTF_8));
        check(saved.sha256.equals(res.get("saved_target_list_sha256"))&&"cd7e4c49914f20387b574410fa2a3dd56d6600dc5e88d90ed062fb122b11a347".equals(saved.sha256),"actual saved visual target snapshot");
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
        Files.createDirectories(work.resolve("capture"));
        Path fullCopy=work.resolve("capture").resolve(obsId+".png"),cropCopy=work.resolve("capture").resolve(s(proj,"model_file_name"));
        Files.copy(task.resolve(obsId+".png"),fullCopy);Files.copy(task.resolve(s(proj,"model_file_name")),cropCopy);
        Files.setPosixFilePermissions(fullCopy,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        Files.setPosixFilePermissions(cropCopy,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        LocalInference.CurrentFrame image=new LocalInference.CurrentFrame(fullCopy.toFile(),taskId,ownerSha,obsId,facts.generation,
                facts.packageName,facts.screenshotSha,facts.width,facts.height,facts.displayId,facts.windowId,facts.rotation,facts.capturedElapsedMs,
                instruction.getBytes(StandardCharsets.UTF_8),()->{hostCurrentnessChecks++;}); // Authored host seam, NOT live Android ownership.
        original=makeEnvelope(null,image,profile);
        Class<?> geometry=Class.forName("org.trillionnium.hepta.local.NativeCalendarDateProjection$Geometry");
        Constructor<?> gc=geometry.getDeclaredConstructor(NativeCalendarDateEnvelope.class);gc.setAccessible(true);
        Object actualGeometry=gc.newInstance(original);
        Field ge=geometry.getDeclaredField("evidence");ge.setAccessible(true);
        check(same(ge.get(actualGeometry),proj.get("geometry")),"production geometry recomputed from original complete retained nodes");
        byte[] cropPng=bytes(inputs.resolve("screen.png"));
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
        NativeCalendarDateProjection projection=pc.newInstance(original,actualGeometry,noIO,actualCrop,cropCopy.toFile(),
                sha(cropPng),fullPng.length,cropPng.length);
        check(same(projection.evidence(),proj),"all production projection/whole-pixel-empty facts exactly reproduce original");
        envelope=makeEnvelope(projection,image,profile);
        originalOcr=read(task.resolve("step-03-calendar-ocr.json"));
        originalPrompt=read(inputs.resolve("prompt.txt"));
        check(sameJson(originalPrompt,map(read(task.resolve("step-03-calendar-prompt.json")).get("prompt"))),"actual native prompt equals archived controller prompt");
        originalGrammar=new String(bytes(inputs.resolve("decision.gbnf")),StandardCharsets.UTF_8);
        actualRaw=new String(bytes(inputs.resolve("raw.txt")),StandardCharsets.UTF_8);
        check("14c75c09c314d33bf93491f948edcf9a4b2f5b301738c54412102af762265a7c".equals(sha(actualRaw.getBytes(StandardCharsets.UTF_8))),"exact actual malformed-spacing raw retained");
        check(ACTUAL_WRONG_GRID.equals(new JSONObject(actualRaw).getString("visible_days")),"actual first-week shift, no raw repair");
        request=read(inputs.resolve("request.json"));app=read(inputs.resolve("app-receipt.json"));nativeResult=read(inputs.resolve("native-result.json"));
        delivery=read(inputs.resolve("app-delivery.json"));
        check(taskId.equals(request.get("task_id"))&&REQUEST.equals(request.get("request_id"))
                &&REQUEST.equals(app.get("request_id"))&&REQUEST.equals(nativeResult.get("request_id")),"exact third native request binding");
        for(String name:Arrays.asList("owner.json","prompt.txt","system.txt","screen.png","decision.gbnf","request.json")){
            Map<String,Object> stamp=map(map(app.get("original_inputs")).get(name));byte[] b=bytes(inputs.resolve(name));
            check(b.length==n(stamp,"bytes")&&sha(b).equals(stamp.get("sha256")),"actual original input stamp "+name);
        }
        check(n(request,"max_tokens")==256&&n(nativeResult,"generated_tokens_including_eog")==135
                &&Boolean.TRUE.equals(nativeResult.get("eog_observed"))&&Boolean.TRUE.equals(nativeResult.get("generation_completed"))
                &&n(nativeResult,"native_return_code")==0,"actual native output completed normally; semantics still failed");
        check(Boolean.TRUE.equals(delivery.get("success_admitted"))&&Boolean.TRUE.equals(delivery.get("cleanup_known"))
                &&Boolean.FALSE.equals(delivery.get("model_output_dispatched")),"delivery is provenance, never date/input proof");
        check(n(nativeResult,"context_tokens")==8192&&n(nativeResult,"image_tokens")==980,"actual full model crop and native context");
        presenter=LocalTaskController.class.getDeclaredMethod("calendarModelPrompt",String.class,String.class,String.class,NativeCalendarDateEnvelope.class,Map.class);
        presenter.setAccessible(true);
    }


    static String compact(String grid){return new JSONObject().put("visible_days",grid).put("action","calendar.read_days.v2")
            .put("observation_id",obsId).toString();}
    static Map<String,Object> prompt()throws Exception{return ((JSONObject)presenter.invoke(null,taskId,ownerSha,goalSha,envelope,originalOcr)).toMap();}
    static String system()throws Exception{Field f=LocalTaskController.class.getDeclaredField("NATIVE_CALENDAR_SYSTEM");f.setAccessible(true);return (String)f.get(null);}
    static NativeCalendarOcrEvidence.Grid ocr()throws Exception{return NativeCalendarOcrEvidence.Grid.from(envelope,originalOcr);}
    static List<Object> slot(Map<String,Object> p,int r,int c){return list(list(list(map(p.get("untrusted_local_ocr")).get("slot_texts")).get(r)).get(c));}
    static Map<String,Object> modelEvidence(String raw)throws Exception {
        // Reconstructed DATA map for a pure host journal test. It cannot create
        // the private AcceptedRequest which the real Session requires first.
        Map<String,Object> e=new LinkedHashMap<String,Object>(delivery);
        // These delivery-only fields are not part of AcceptedRequest.evidence().
        // In particular failure:null is omitted by JSONObject(Map); do not
        // invent it in the host map and then weaken the exact round-trip check.
        for(String k:Arrays.asList("success_admitted","callback_already_delivered","cleanup_known","model_output_dispatched","failure"))e.remove(k);
        e.put("schema","hepta.vlm.accepted-request.v1");e.put("raw_sha256",sha(raw.getBytes(StandardCharsets.UTF_8)));
        e.put("screen_sha256",envelope.modelImage().imageSha256);e.put("grammar_sha256",new NativeCalendarDateProtocol(envelope).grammarSha256);
        e.put("delivery_receipt_sha256",sha(bytes(inputs.resolve("app-delivery.json"))));
        e.put("actual_private_adapter_request",true);e.put("grants_android_dispatch",false);e.put("date_or_business_verified",false);
        return e;
    }
    interface Save {void write(String leaf,Map<String,Object> value)throws Exception;}
    static NativeCalendarDateIntent recorded(NativeCalendarDateProtocol protocol,String raw,Map<String,Object> evidence,Save save)throws Exception {
        Class<?> journal=Class.forName("org.trillionnium.hepta.local.NativeCalendarDateProtocol$RawJournal");
        Object recorder=Proxy.newProxyInstance(journal.getClassLoader(),new Class<?>[]{journal},(proxy,method,args)->{
            if("write".equals(method.getName())){save.write((String)args[0],map(args[1]));return null;}
            throw new AssertionError("unexpected host journal method "+method);
        });
        Method method=NativeCalendarDateProtocol.class.getDeclaredMethod("proposeRecorded",String.class,String.class,long.class,long.class,long.class,Map.class,journal);
        method.setAccessible(true);
        long completed=facts.capturedElapsedMs+70000L; // Authored original callback/action bounds, not phone timestamps.
        try{return (NativeCalendarDateIntent)method.invoke(protocol,raw,REQUEST,completed,completed+8000L,originalOcr.get("original_task_deadline_elapsed_ms"),evidence,recorder);}
        catch(InvocationTargetException e){Throwable t=cause(e);if(t instanceof Exception)throw (Exception)t;throw new AssertionError(t);}
    }
    static Map<String,Object> saveOriginal(NativeCalendarDateProtocol protocol,String raw,Map<String,Object> proof)throws Exception{
        final Map<String,Object> saved=new LinkedHashMap<String,Object>();
        Save sink=(leaf,value)->{
            check(saved.isEmpty(),"one create-only record");saved.putAll(value);
            check(leaf.equals("native-calendar-model-raw-"+REQUEST+".json"),"request-bound artifact leaf");
            Files.write(work.resolve(leaf),new JSONObject(value).toString(2).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
        };
        rejects(()->recorded(protocol,raw,proof,sink),"nonzero day spacing");
        return saved;
    }
    static void noAuthority(Map<String,Object> e){
        for(String k:Arrays.asList("date_semantics_accepted","fresh_capture_consumed","calendar_permit_issued","android_dispatch_authority","raw_model_output_rewritten"))
            check(Boolean.FALSE.equals(e.get(k)),"raw journal grants no "+k);
        check("not_evaluated_at_archive".equals(e.get("semantic_status"))&&!e.containsKey("intent")&&!e.containsKey("date"),"no semantic success attached");
    }
    static List<String> allText(Map<String,Object> p){
        List<String> text=new ArrayList<String>();Map<String,Object> u=map(p.get("untrusted_local_ocr"));
        for(Object row:list(u.get("slot_texts")))for(Object cell:list(row))for(Object t:list(list(cell).get(1)))text.add((String)t);
        for(Object t:list(u.get("unassigned_texts")))text.add((String)t);Collections.sort(text);return text;
    }
    static void budget(String label,Map<String,Object> p)throws Exception{
        String full=new JSONObject(p).toString(),sys=system();LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4,false);
        ConservativeTokenBudget b=ConservativeTokenBudget.estimate(sys,full,config);
        int stress=b.systemBytesUpper+b.promptBytesUpper+ConservativeTokenBudget.TEMPLATE_BOUND+ConservativeTokenBudget.BOS_EOS_BOUND+1024+256+256;
        check(b.contextTokens==8192&&ConservativeTokenBudget.GENERATION==256,"original native context/output budgets");
        check(b.mayAttemptNative(),"original native exact-token admission may be attempted");
        check(stress<8192,"complete fixture prompt plus one-byte sizing stress/image ceiling/reserves fits context");
        Map<String,Object> item=new LinkedHashMap<String,Object>();item.put("system_utf8_bytes",b.systemBytesUpper);item.put("prompt_utf8_bytes",b.promptBytesUpper);
        item.put("java_text_only_token_projection",b.promptTokensUpper);item.put("java_text_only_total_projection",b.totalContextUpper);
        item.put("byte_sizing_stress_with_image_ceiling_template_output_reserves",stress);item.put("image_token_ceiling",1024);
        item.put("context_tokens",8192);item.put("output_tokens",256);item.put("exact_tokenization_executed",false);
        item.put("native_rendered_image_prompt_count_still_required",true);item.put("original_data_truncated",false);
        details.put(label,item);
        Files.write(work.resolve(label+"-prompt.json"),full.getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        Files.write(work.resolve(label+"-system.txt"),sys.getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=7)throw new IllegalArgumentException("baseline|candidate OUT TASK SETTINGS REQUEST_DIR WORK SOURCE");
        candidate="candidate".equals(args[0]);Path out=Paths.get(args[1]);task=Paths.get(args[2]);inputs=Paths.get(args[4]);diag=inputs;
        work=Paths.get(args[5]);Files.createDirectories(work);fixtureActual(Paths.get(args[3]));
        test("actual complete EOG raw remains a refused shifted first week",()->{
            rejects(()->NativeCalendarDateIntent.parse(actualRaw,envelope),"nonzero day spacing");
            NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(envelope);
            long done=facts.capturedElapsedMs+70000L;
            rejects(()->p.propose(actualRaw,REQUEST,done,done+8000L,n(originalOcr,"original_task_deadline_elapsed_ms")),"nonzero day spacing");
            check(p.closed()&&!p.consumed(),"actual bad raw cannot obtain fresh claim/input");
            rejects(()->p.propose(compact(AUTHORED_GRID),REQUEST,done,done+8000L,n(originalOcr,"original_task_deadline_elapsed_ms")),"already consumed");
        });
        test("authored correctly located and unreadable-zero controls remain proposals only",()->{
            NativeCalendarDateIntent good=NativeCalendarDateIntent.parse(compact(AUTHORED_GRID),envelope);
            check(good.modelTargetIndex.intValue()==13,"human observed target in original r2c7; not model success");
            check(Boolean.FALSE.equals(good.evidence().get("grants_dispatch_authority")),"pure proposal cannot click");
            ocr().requireConsistent(good);
            for(int unknown:Arrays.asList(2,5)){
                String grid=mutatedSlot(AUTHORED_GRID,unknown,"0");
                NativeCalendarDateIntent one=NativeCalendarDateIntent.parse(compact(grid),envelope);
                check(one.modelTargetIndex.intValue()==13,"unreadable stays in its original slot");
                ocr().requireConsistent(one);
            }
        });
        test("unknown target duplicate date shifted date and proven-empty fill still refused",()->{
            rejects(()->NativeCalendarDateIntent.parse(compact(mutatedSlot(AUTHORED_GRID,13,"0")),envelope),"requested day");
            rejects(()->NativeCalendarDateIntent.parse(compact(mutatedSlot(AUTHORED_GRID,14,"12")),envelope),"unique and ordered");
            rejects(()->NativeCalendarDateIntent.parse(compact(mutatedSlot(AUTHORED_GRID,13,"13")),envelope),"spacing");
            rejects(()->NativeCalendarDateIntent.parse(compact(mutatedSlot(AUTHORED_GRID,0,"1")),envelope),"uniform whole-cell");
        });
        test("original crop full pixels grammar and OCR text values are unchanged",()->{
            check(originalGrammar.equals(new NativeCalendarDateProtocol(envelope).grammar),"exact original decision grammar unchanged");
            Map<String,Object> p=prompt();check(allText(p).equals(allText(originalPrompt)),"every raw OCR string retained without edits or filtering");
            List<String> originalTexts=new ArrayList<String>();for(Object v:list(originalOcr.get("text_boxes")))originalTexts.add(s(map(v),"text"));
            Collections.sort(originalTexts);check(originalTexts.equals(allText(p))&&originalTexts.size()==57,"all 57 original OCR boxes retained");
            check(list(slot(p,0,2).get(1)).isEmpty(),"missing pale one OCR remains absent, never filled");
            check(list(slot(p,0,5).get(1)).equals(Collections.singletonList("△")),"misrecognized OCR triangle remains uncorrected");
            check(list(slot(p,1,6).get(1)).equals(Arrays.asList("12","¥240")),"original target and price both retained, no date filtering");
            check(Boolean.FALSE.equals(p.get("requested_day_disclosed"))&&Boolean.FALSE.equals(map(p.get("untrusted_local_ocr")).get("ocr_is_date_proof")),"OCR remains untrusted target-neutral input");
        });
        test("fixed slot anchors remain derived from original geometry only",()->{
            Map<String,Object> p=prompt(),u=map(p.get("untrusted_local_ocr"));
            check(list(u.get("slot_texts")).size()==5,"all five original rows");
            List<NativeCalendarDateIntent.Rect> cells=envelope.projection.modelCellCandidates();
            for(int row=0;row<5;row++)for(int column=0;column<7;column++){
                List<Object> item=slot(p,row,column);check(("r"+(row+1)+"c"+(column+1)).equals(item.get(0)),"stable observed slot id");
                if(candidate){NativeCalendarDateIntent.Rect c=cells.get(row*7+column);
                    check(item.size()==3&&list(item.get(2)).equals(Arrays.asList(c.left,c.top,c.right,c.bottom)),"same item exact original inner pixel bounds");
                }else check(item.size()==2,"165 baseline has no per-slot pixel anchor");
            }
            if(candidate)check(i(u,"slot_count")==35&&"crop_pixels".equals(u.get("slot_bounds_coordinate_space"))
                    &&Boolean.FALSE.equals(u.get("slot_bounds_identify_dates")),"35 complete coordinate anchors not date labels");
        });
        test("complete actual 35-slot prompt and explicit 42-slot sizing control",()->{
            Map<String,Object> p=prompt();budget("actual35",p);
            Map<String,Object> more=map(copy(p)),u=map(more.get("untrusted_local_ocr")),cal=map(more.get("calendar"));
            List<Object> rows=list(u.get("slot_texts"));int richest=0,most=0;
            for(int i=0;i<rows.size();i++){int bytes=new JSONArray(list(rows.get(i))).toString().getBytes(StandardCharsets.UTF_8).length;if(bytes>most){most=bytes;richest=i;}}
            List<Object> extra=list(copy(rows.get(richest)));for(int col=0;col<7;col++){
                List<Object> item=list(extra.get(col));item.set(0,"r6c"+(col+1));
                if(candidate){List<Object> b=list(item.get(2));b.set(1,960);b.set(3,1113);}
            }
            rows.add(extra);u.put("slot_count",42);cal.put("transcription_rows",6);cal.put("model_image_height",1137);
            List<Object> week=list(cal.get("observed_week_rows"));Map<String,Object> extraWeek=map(copy(week.get(4)));
            extraWeek.put("node_id","authored-size-only-row");map(extraWeek.get("model_bounds")).put("top",960);map(extraWeek.get("model_bounds")).put("bottom",1113);week.add(extraWeek);
            budget("authored42-sizing-only",more);
            details.put("authored_42_scope","copy of densest original OCR week for prompt byte stress only; never a capture, model request or semantic fixture");
        });
        if(candidate){
            test("raw is durably recorded before actual spacing rejection",()->{
                NativeCalendarDateProtocol protocol=new NativeCalendarDateProtocol(envelope);
                Map<String,Object> saved=saveOriginal(protocol,actualRaw,modelEvidence(actualRaw));
                check(saved.get("raw_text").equals(actualRaw)&&saved.get("raw_sha256").equals(sha(bytes(inputs.resolve("raw.txt")))),"exact UTF-8 raw and SHA retained");
                check(i(saved,"raw_utf8_bytes")==195,"all actual raw bytes retained");noAuthority(saved);
                Map<String,Object> reread=read(work.resolve("native-calendar-model-raw-"+REQUEST+".json"));
                check(sameJson(saved,reread),"written raw receipt round-trips unchanged");
                check(protocol.closed()&&!protocol.consumed(),"recorded failure closes unchanged slot");
                rejects(()->recorded(protocol,compact(AUTHORED_GRID),modelEvidence(compact(AUTHORED_GRID)),(a,b)->{throw new AssertionError("retry wrote");}),"already consumed");
            });
            test("successful authored raw is archived before proposal and confers no permit",()->{
                String raw=compact(AUTHORED_GRID);NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(envelope);
                final int[] writes={0};NativeCalendarDateIntent v=recorded(p,raw,modelEvidence(raw),(leaf,value)->{
                    writes[0]++;check(raw.equals(value.get("raw_text")),"authored control exact raw");noAuthority(value);
                });
                check(writes[0]==1&&v.modelTargetIndex.intValue()==13&&!p.consumed(),"proposal only, no fresh consumption");
                check(Boolean.FALSE.equals(v.evidence().get("grants_dispatch_authority")),"accepted parse is not input authority");p.close();
            });
            test("malformed JSON raw is retained then rejected",()->{
                String raw="{bad";NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(envelope);final int[] writes={0};
                rejects(()->recorded(p,raw,modelEvidence(raw),(leaf,value)->{writes[0]++;check(raw.equals(value.get("raw_text")),"malformed exact original retained");}),"");
                check(writes[0]==1&&p.closed()&&!p.consumed(),"parse rejection cannot suppress raw archive");
            });
            test("journal failure permanently consumes the original proposal",()->{
                NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(envelope);
                try{
                    recorded(p,actualRaw,modelEvidence(actualRaw),(leaf,value)->{throw new IOException("authored journal failure");});
                    throw new AssertionError("persistence failure was swallowed");
                }catch(IOException expected){check("authored journal failure".equals(expected.getMessage()),"original persistence failure retained");}
                check(p.closed()&&!p.consumed(),"failed persistence cannot parse or grant fresh claim");
                rejects(()->recorded(p,actualRaw,modelEvidence(actualRaw),(leaf,value)->{throw new AssertionError("write retry");}),"already consumed");
            });
            test("raw receipt cannot borrow foreign task request image grammar or output",()->{
                for(String key:Arrays.asList("task_id","owner_sha256","observation_id","background_generation","request_id","raw_sha256","screen_sha256","grammar_sha256",
                        "task_generation","generation","app_receipt_sha256","delivery_receipt_sha256","actual_private_adapter_request","grants_android_dispatch","date_or_business_verified")){
                    Map<String,Object> proof=modelEvidence(actualRaw);
                    proof.put(key,key.equals("actual_private_adapter_request")?Boolean.FALSE:
                        key.equals("grants_android_dispatch")||key.equals("date_or_business_verified")?Boolean.TRUE:"different");
                    NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(envelope);
                    rejects(()->recorded(p,actualRaw,proof,(leaf,value)->{throw new AssertionError("foreign record reached journal "+key);}),"original bound model request");
                    check(p.closed()&&!p.consumed(),"binding failure closes "+key);
                }
            });
        }else test("165 baseline has no pre-semantic raw journal entry",()->{
            boolean exists=false;for(Method m:NativeCalendarDateProtocol.class.getDeclaredMethods())if("proposeRecorded".equals(m.getName()))exists=true;
            check(!exists,"reproduced baseline diagnostic gap, actual spacing failure still rejected");
        });
        for(Map.Entry<String,String> e:originals.entrySet())check(e.getValue().equals(sha(Files.readAllBytes(Paths.get(e.getKey())))),"fixture original still unchanged "+e.getKey());
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.calendar-grid-anchors-actual-host.v1");
        report.put("passed",true);report.put("candidate",candidate);report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_names",cases);
        report.put("actual_task",taskId);report.put("actual_request",REQUEST);report.put("actual_raw_sha256",sha(actualRaw.getBytes(StandardCharsets.UTF_8)));
        report.put("actual_phone_task_remains_failed",true);report.put("actual_model_misread_not_corrected",true);
        report.put("android_operations",0);report.put("model_execution",false);report.put("opaque_accepted_request_created",false);
        report.put("host_currentness_callbacks_are_authored",true);report.put("host_currentness_callback_count",hostCurrentnessChecks);
        report.put("authoritative_live_session_registration_executed",false);report.put("live_input_permit_issued",false);
        report.put("sizing_and_scope",details);report.put("original_sha256",originals);
        Files.write(out,new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("passed",true).put("candidate",candidate).put("cases",cases.size()).put("assertions",assertions));
    }
}
