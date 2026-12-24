package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** A live, non-deserializable local calendar reader in one original General Run.
 * It never changes acceptsObservedImage, creates a Native Frame, renews a lease,
 * starts a second model, selects a city, or gives saved evidence input authority.
 * The original Run retains the grant even after retirement, preventing replay. */
final class GeneralAppCalendarReadGrant {
    final String id=java.util.UUID.randomUUID().toString().replace("-","");
    final GeneralAppSession.Run run;
    final GeneralAppResource resource;
    final LocalModelEngine.RuntimeGeneration runtime;
    final LocalInference inference;
    final LocalInference.CurrentTask task;
    final GeneralAppSearchOrigin origin;
    final LocalDate date;
    final String from,to,owner,ownerSha,taskId,generation,targetSha,authorizationSha,runtimeId,runtimeConfigSha;
    final String rawProposalSha,modelRun,modelReceiptSha,initialObservation,taskToken;
    final int ownerUid,targetUid,displayId,androidTask,parentTask;
    final int firstStep,initialActions,initialModelRounds;
    final long workDeadline,deadline;
    final Thread ownerThread=Thread.currentThread();
    final CtripFlightFields.Form initialForm;
    private volatile boolean retired;
    private volatile int phase; // 0 original form; 1 opening; 2 opened; 3 selecting; 4 returned.
    private String openObservation,openReceipt,dateObservation,dateReceipt;
    private String openAttempt,dateAttempt; // Original attempt IDs, audit data only.
    private long openReturned=-1,dateReturned=-1;
    private GeneralAppCalendarDateTool.Child activeChild;
    private GeneralAppCalendarGeometry.Reading selectedReading;
    private boolean readBackIssued;
    private GeneralAppObservation openingSource;
    private CtripFlightFields.Form openingForm;
    private long openingDeadline=Long.MAX_VALUE;
    private String openingReplan;
    final GeneralAppCalendarDateTool.DateReadBudget dateReadBudget=new GeneralAppCalendarDateTool.DateReadBudget();
    private GeneralAppCalendarDateTool.Child rejectedDateChild;
    private String dateReplan;
    final GeneralAppCalendarDateTool.DateReadSequence readSequence=new GeneralAppCalendarDateTool.DateReadSequence(this);

    static GeneralAppCalendarReadGrant begin(GeneralAppSession.Run run,LocalInference.CurrentTask original,
            LiteRtInferenceAdapter.SearchRequest request,LiteRtInferenceAdapter.SearchProposal proposal,
            GeneralAppObservation form,int firstStep)throws Exception {
        need(run!=null&&run.searchOrigin!=null&&run.searchOrigin.originalTask==original,"ORIGINAL_LITERT_ORIGIN_REQUIRED");
        run.searchOrigin.requireLiteRt(request,proposal);
        return begin(run,run.searchOrigin,form,firstStep);
    }
    static GeneralAppCalendarReadGrant begin(GeneralAppSession.Run run,GeneralAppSearchOrigin origin,
            GeneralAppObservation form,int firstStep)throws Exception {
        need(run!=null&&origin!=null&&origin.run==run,"RUN_AND_ORIGINAL_SEARCH_ORIGIN_REQUIRED");
        synchronized(run){
            need(run.calendarReadGrant==null&&run.modelRounds>=1&&run.round==null
                    &&run.actions+2<=run.intent.budget.maxRounds,"ONE_ORIGINAL_PROPOSAL_AND_REMAINING_INPUT_BUDGET");
            run.actionHistory.requireCalendarRoom(firstStep);origin.requireCurrent();origin.claimCalendar();
            GeneralAppCalendarReadGrant grant=new GeneralAppCalendarReadGrant(run,origin,form,firstStep);
            run.calendarReadGrant=grant;grant.requireOwnerThread();return grant;
        }
    }
    private GeneralAppCalendarReadGrant(GeneralAppSession.Run run,GeneralAppSearchOrigin origin,
            GeneralAppObservation form,int firstStep)throws Exception {
        need(origin!=null&&form!=null&&form.run==run&&run.searchOrigin==origin&&origin.run==run,
                "ORIGINAL_LIVE_MODEL_CALLBACK_REQUIRED");
        run.requireCurrent();form.requireCalendarSource();origin.requireCurrent();
        final LocalInference.CurrentTask original=origin.originalTask;
        this.run=run;task=original;this.origin=origin;
        this.firstStep=firstStep;initialActions=run.actions;initialModelRounds=run.modelRounds;
        resource=run.resource;runtime=run.runtime;inference=run.inference;
        need(GeneralAppCalendarDateTool.supports(run)&&resource.owner==run&&resource.selected==run.selected
                &&original.taskId.equals(run.task)&&original.ownerSha256.equals(run.intent.ownerSha256)
                &&original.backgroundGeneration.equals(resource.generation)&&original.packageName.equals(resource.target().packageName)
                &&original.displayId==resource.display&&original.taskDeadlineElapsedMillis==run.workDeadline()
                &&origin.originalTask==original&&"search_flights".equals(origin.spec.tool)
                &&origin.spec.owner.equals(run.intent.owner)&&origin.spec.ownerSha.equals(run.intent.ownerSha256)
                &&origin.spec.packageName.equals(CtripFlightFields.PACKAGE)
                &&hex(origin.modelRunId,32)&&hex(origin.modelReceiptSha256,64),"ORIGINAL_PROPOSAL_SCOPE");
        JSONObject parsed=origin.spec.parseProposal(origin.rawText),fields=origin.fields();
        for(String key:new String[]{"tool","from","to","departure_date","trip","cabin"})
            need(parsed.getString(key).equals(fields.getString(key)),"ORIGINAL_PROPOSAL_FIELDS");
        need(parsed.getInt("adults")==fields.getInt("adults"),"ORIGINAL_PROPOSAL_ADULTS");
        date=LocalDate.parse(parsed.getString("departure_date"));from=parsed.getString("from");to=parsed.getString("to");
        CtripFlightFields.Page page=CtripFlightFields.inspect(form.evidence.getJSONArray("nodes"),form.graph.window.id);
        need(CtripFlightFields.FORM.equals(page.phase),"ACTUAL_FORM_REQUIRED");initialForm=page.form;
        requireFormParameters(initialForm,false);
        owner=run.intent.owner;ownerSha=run.intent.ownerSha256;taskId=run.task;generation=resource.generation;
        targetSha=resource.target().sha256;authorizationSha=run.authorization.sha256;runtimeId=runtime.id;runtimeConfigSha=runtime.source.sha();
        modelRun=origin.modelRunId;modelReceiptSha=origin.modelReceiptSha256;rawProposalSha=hash(origin.rawText);
        initialObservation=form.id;openingSource=form;openingForm=initialForm;
        ownerUid=android.os.Process.myUid();targetUid=resource.target().fullUid;displayId=resource.display;
        androidTask=form.graph.window.task;parentTask=form.after.parentTaskId;taskToken=form.after.taskTokenId;
        workDeadline=run.workDeadline();deadline=Math.min(workDeadline,SystemClock.elapsedRealtime()+60000);
        need(displayId>1&&deadline>SystemClock.elapsedRealtime()&&form.graph.window.display==displayId,"ORIGINAL_DISPLAY_AND_DEADLINE");
    }
    void requireCurrent()throws Exception {
        need(!retired&&run.calendarReadGrant==this&&run.searchOrigin==origin&&origin.originalTask==task
                &&run.resource==resource&&run.runtime==runtime&&run.inference==inference
                &&resource.owner==run&&resource.selected==run.selected&&GeneralAppCalendarDateTool.supports(run)
                &&taskId.equals(run.task)&&owner.equals(run.intent.owner)&&ownerSha.equals(run.intent.ownerSha256)
                &&generation.equals(resource.generation)&&targetSha.equals(resource.target().sha256)
                &&authorizationSha.equals(run.authorization.sha256)&&runtimeId.equals(runtime.id)
                &&runtimeConfigSha.equals(runtime.source.sha())&&inference.configuration()==runtime.configuration()
                &&ownerUid==android.os.Process.myUid()&&targetUid==resource.target().fullUid&&displayId==resource.display
                &&run.workDeadline()==workDeadline&&SystemClock.elapsedRealtime()<deadline,"RETIRED_OR_CHANGED");
        run.requireCurrent();task.requireCurrent();origin.requireCurrent();resource.requireReadActive();
        need(hash(origin.rawText).equals(rawProposalSha)&&modelRun.equals(origin.modelRunId)
                &&modelReceiptSha.equals(origin.modelReceiptSha256)&&run.modelRounds==initialModelRounds&&run.round==null,
                "ORIGINAL_MODEL_PARENT_CHANGED");
        origin.spec.parseProposal(origin.rawText);
    }
    void requireOwnerThread()throws Exception {need(Thread.currentThread()==ownerThread,"OWNER_THREAD");requireCurrent();}
    void requireObservation(GeneralAppObservation view)throws Exception {
        requireCurrent();need(view!=null&&view.run==run&&view.graph.run==run,"SAME_RUN_OBSERVATION");
        view.requireCalendarSource();
        need(view.graph.window.display==displayId&&view.graph.window.task==androidTask
                &&view.after.parentTaskId==parentTask&&taskToken.equals(view.after.taskTokenId)
                &&view.started>=0&&SystemClock.elapsedRealtime()>=view.completed
                &&SystemClock.elapsedRealtime()-view.started<90000,"SAME_LIVE_TASK_DISPLAY_AND_CLOCK");
    }
    void requireRead(GeneralAppObservation view,long originalDeadline)throws Exception {
        requireObservation(view);need(originalDeadline>SystemClock.elapsedRealtime()&&originalDeadline<=deadline,
                "READ_DEADLINE_EXTENDED");
    }
    void requireCalendar(GeneralAppObservation view)throws Exception {
        requireObservation(view);need(phase>=2&&phase<=3&&openReturned>=0&&!view.id.equals(openObservation)
                &&view.started>=openReturned,"FRESH_CALENDAR_AFTER_ACTUAL_OPEN");
        CtripFlightFields.Page page=CtripFlightFields.inspect(view.evidence.getJSONArray("nodes"),view.graph.window.id);
        need(CtripFlightFields.CALENDAR.equals(page.phase),"ACTUAL_CALENDAR_REQUIRED");
    }
    CtripFlightFields.Form openingForm(GeneralAppObservation source)throws Exception {
        requireOwnerThread();requireObservation(source);
        need(source==openingSource,"ORIGINAL_OPENING_PLAN_OBJECT");return openingForm;
    }
    long openingPreparationDeadline(GeneralAppObservation source,long proposed)throws Exception {
        openingForm(source);long bounded=Math.min(proposed,openingDeadline);
        need(bounded>SystemClock.elapsedRealtime()&&bounded<=deadline,"ORIGINAL_OPENING_PREPARATION_DEADLINE");
        return bounded;
    }
    synchronized void requireUnclaimedOpening(GeneralAppCalendarDateTool.Child child)throws Exception {
        requireChild(child,false);
        need(!child.point&&child.view==openingSource&&run.actions==initialActions
                &&openAttempt==null&&dateAttempt==null&&openReturned<0&&dateReturned<0
                &&openReceipt==null&&dateReceipt==null&&!readBackIssued,"OPENING_HAS_NO_ATTEMPT_OR_INPUT");
    }
    synchronized void replanUnclaimedOpening(GeneralAppCalendarDateTool.UnclaimedOpeningFrameChanged changed,
            GeneralAppObservation current)throws Exception {
        need(changed!=null&&openingReplan==null,"ONE_PRECLAIM_REOBSERVATION");
        requireUnclaimedOpening(changed.child);requireObservation(current);
        CtripFlightFields.Page page=CtripFlightFields.inspect(current.evidence.getJSONArray("nodes"),current.graph.window.id);
        need(CtripFlightFields.FORM.equals(page.phase)&&initialForm.sameValues(page.form),"SAME_LITERAL_FORM_FOR_REPLAN");
        requireFormParameters(page.form,false);changed.child.requireReplannedOpen(current);
        JSONObject record=changed.consume(this,current);
        openingReplan=record.toString();openingDeadline=changed.preparationDeadline;
        openingSource=current;openingForm=page.form;
        // No attempt/claim state is cleared. The failed Child was permanently
        // retired at the pre-claim gate; the same grant/origin stays consumed.
        activeChild=null;phase=0;
    }
    long datePreparationDeadline(GeneralAppCalendarDateTool.Child child,long proposed)throws Exception {
        requireChild(child,true);
        need(proposed<=deadline,"DATE_PREPARATION_ORIGINAL_TOOL_DEADLINE");
        return dateReadBudget.fix(proposed,SystemClock.elapsedRealtime());
    }
    static void requireUnclaimedDateFacts(int initial,int actual,String openAttempt,String dateAttempt,
            long openReturned,long dateReturned,String openReceipt,String dateReceipt,
            boolean readBackIssued,boolean selectedReading){
        need(actual==initial+1&&openAttempt!=null&&dateAttempt==null&&openReturned>=0&&dateReturned<0
                &&openReceipt!=null&&dateReceipt==null&&!readBackIssued&&!selectedReading,
                "DATE_HAS_NO_CLAIM_SEND_OR_RETURN");
    }
    synchronized void requireUnclaimedDateRead()throws Exception {
        requireOwnerThread();
        need(phase==2&&activeChild==null&&dateReplan==null&&rejectedDateChild==null,"DATE_READING_HAS_NO_CHILD");
        requireUnclaimedDateFacts(initialActions,run.actions,openAttempt,dateAttempt,openReturned,dateReturned,
                openReceipt,dateReceipt,readBackIssued,selectedReading!=null);
    }
    synchronized void requireUnclaimedDate(GeneralAppCalendarDateTool.Child child)throws Exception {
        requireChild(child,true);
        need(child.point,"DATE_POINT_CHILD_REQUIRED");
        requireUnclaimedDateFacts(initialActions,run.actions,openAttempt,dateAttempt,openReturned,dateReturned,
                openReceipt,dateReceipt,readBackIssued,selectedReading!=null);
    }
    synchronized void beginDateReobserve(GeneralAppCalendarDateTool.UnclaimedDatePixelsChanged changed)throws Exception {
        need(changed!=null&&dateReplan==null&&rejectedDateChild==null,"ONE_DATE_PRECLAIM_REOBSERVATION");
        requireUnclaimedDate(changed.child);changed.claim(this);
        dateReadBudget.reject(changed.overall,changed.pixels.prepared.inputDeadline,SystemClock.elapsedRealtime());
        rejectedDateChild=changed.child;dateReplan=changed.evidence().toString();
    }
    synchronized void finishDateReobserve(GeneralAppCalendarDateTool.UnclaimedDatePixelsChanged changed,
            GeneralAppObservation current,GeneralAppVisualCapture full,GeneralAppVisualSemantics semantics,
            GeneralAppCalendarGeometry.Reading reading)throws Exception {
        requireUnclaimedDate(changed.child);
        need(rejectedDateChild==changed.child&&dateReplan!=null,"ORIGINAL_REJECTED_DATE_CHILD");
        requireCalendar(current);current.requireCalendarCurrent(this,dateReadBudget.original(),true);
        dateReplan=changed.complete(this,current,full,semantics,reading).toString();
        // The old Child is permanently finished; attempt/receipt/claim state is never cleared.
        activeChild=null;phase=2;
    }
    synchronized void retireSequenceDateChild(GeneralAppCalendarDateTool.UnclaimedDatePixelsChanged changed)throws Exception {
        need(changed!=null,"SEQUENCE_RETIRED_CHILD_REQUIRED");requireUnclaimedDate(changed.child);
        changed.requireSequenceRetirement(this);
        // Only the rejected private Child is retired; no claim, receipt, counter or deadline is cleared.
        activeChild=null;phase=2;
    }
    JSONObject dateReplanEvidence()throws Exception {
        requireOwnerThread();need(dateReplan!=null,"ACTUAL_DATE_REPLAN_REQUIRED");return new JSONObject(dateReplan);
    }
    JSONObject openingReplanEvidence()throws Exception {
        requireOwnerThread();need(openingReplan!=null,"ACTUAL_PRECLAIM_REPLAN_REQUIRED");
        return new JSONObject(openingReplan);
    }
    synchronized void enterChild(GeneralAppCalendarDateTool.Child child,boolean point)throws Exception {
        requireOwnerThread();need(child!=null&&child.grant==this&&activeChild==null
                &&phase==(point?2:0)&&run.actions==initialActions+(point?1:0),"CHILD_SEQUENCE");
        activeChild=child;phase=point?3:1;
    }
    synchronized void requireChild(GeneralAppCalendarDateTool.Child child,boolean point)throws Exception {
        requireOwnerThread();need(child==activeChild&&phase==(point?3:1)
                &&run.actions>=initialActions+(point?1:0)&&run.actions<=initialActions+(point?2:1),"CHILD_NOT_ACTIVE");
    }
    /** The existing caller has already allocated the real attempt UUID.
     * Recording it cannot create a child, renew a lease or issue an input. */
    synchronized void auditAttempt(GeneralAppCalendarDateTool.Child child,boolean point,JSONObject receipt)throws Exception {
        requireChild(child,point);
        String attempt=receipt.getString("attempt_id");
        need(attempt.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                &&taskId.equals(receipt.getString("task_id"))&&generation.equals(receipt.getString("generation"))
                &&ownerSha.equals(receipt.getString("owner_sha256"))&&targetSha.equals(receipt.getString("target_sha256"))
                &&authorizationSha.equals(receipt.getString("authorization_sha256"))
                &&modelRun.equals(receipt.getString("model_run_id"))&&child.view.id.equals(receipt.getString("observation_id"))
                &&displayId==receipt.getInt("display_id")&&"click".equals(receipt.getString("action"))
                &&Boolean.FALSE.equals(receipt.get("dispatch_attempted"))&&receipt.has("accepted")&&receipt.isNull("accepted"),
                "ORIGINAL_ATTEMPT_AUDIT");
        if(point){need(dateAttempt==null&&openAttempt!=null&&!attempt.equals(openAttempt),"ONE_DISTINCT_DATE_ATTEMPT");dateAttempt=attempt;}
        else {need(openAttempt==null&&dateAttempt==null,"ONE_OPEN_ATTEMPT");openAttempt=attempt;}
    }
    synchronized void returned(GeneralAppCalendarDateTool.Child child,boolean point,JSONObject receipt)throws Exception {
        requireChild(child,point);long ended=receipt.getLong("finished_elapsed_ms");
        need((point?dateAttempt:openAttempt)!=null&&(point?dateAttempt:openAttempt).equals(receipt.getString("attempt_id")),
                "RETURNED_ORIGINAL_ATTEMPT");
        need(Boolean.TRUE.equals(receipt.get("accepted"))&&Boolean.TRUE.equals(receipt.get("dispatch_attempted"))
                &&!receipt.has("error")&&Boolean.FALSE.equals(receipt.get("physical_input"))
                &&ended>=child.view.completed&&ended<=SystemClock.elapsedRealtime()&&ended<deadline,
                "ACTUAL_RETURN_REQUIRED");
        if(point){selectedReading=child.reading;dateObservation=child.view.id;dateReceipt=hash(receipt.toString());dateReturned=ended;phase=4;}
        else {openObservation=child.view.id;openReceipt=hash(receipt.toString());openReturned=ended;phase=2;}
        activeChild=null;
    }
    JSONObject readBack(GeneralAppObservation current,GeneralAppCalendarGeometry.Reading reading)throws Exception {
        requireOwnerThread();requireObservation(current);
        need(phase==4&&!readBackIssued&&run.actions==initialActions+2&&dateReturned>=0
                &&!current.id.equals(dateObservation)&&current.started>=dateReturned
                &&reading!=null&&reading==selectedReading&&date.equals(reading.date),"FRESH_FORM_AFTER_ACTUAL_DATE_RETURN");
        CtripFlightFields.Page page=CtripFlightFields.inspect(current.evidence.getJSONArray("nodes"),current.graph.window.id);
        need(CtripFlightFields.FORM.equals(page.phase),"ACTUAL_RETURNED_FORM_REQUIRED");requireFormParameters(page.form,true);
        JSONObject result=new JSONObject().put("schema","hepta.general-calendar-date-readback.v1").put("grant",evidence())
                .put("date",date.toString()).put("from",from).put("to",to).put("form",page.form.facts())
                .put("calendar_reading",reading.evidence()).put("calendar_reading_sha256",reading.sha256)
                .put("actual_open_receipt_sha256",openReceipt).put("actual_date_receipt_sha256",dateReceipt)
                .put("actual_open_attempt_id",openAttempt).put("actual_date_attempt_id",dateAttempt)
                .put("date_observation_id",dateObservation).put("readback_observation_id",current.id)
                .put("readback_graph_sha256",current.graph.sha256).put("readback_started_elapsed_ms",current.started)
                .put("date_returned_elapsed_ms",dateReturned).put("date_selected_and_read_back",true)
                .put("year_source","actual_calendar_header_bound_to_selected_literal_day_and_returned_form")
                .put("query_submitted",false).put("flight_search_completed",false).put("business_goal_verified",false)
                .put("existing_flight_progress_year_proof_updated",false).put("model_observed_image",false)
                .put("physical_input_count",0).put("serialized_record_grants_authority",false);
        readBackIssued=true;return result;
    }
    JSONObject evidence()throws Exception {
        return new JSONObject().put("schema",GeneralAppCalendarDateTool.READ_GRANT_V3)
                .put("date_read_policy",GeneralAppCalendarDateTool.sharedReadPolicy()).put("grant_id",id)
                .put("task_id",taskId).put("owner",owner).put("owner_sha256",ownerSha).put("generation",generation)
                .put("target_sha256",targetSha).put("authorization_sha256",authorizationSha)
                .put("runtime_generation",runtimeId).put("runtime_config_sha256",runtimeConfigSha)
                .put("parent_model_run_id",modelRun).put("model_receipt_sha256",modelReceiptSha)
                .put("raw_proposal_sha256",rawProposalSha).put("model_origin",origin.evidence()).put("initial_observation_id",initialObservation)
                .put("owner_uid",ownerUid).put("target_uid",targetUid).put("display_id",displayId)
                .put("task_id_android",androidTask).put("parent_task_id",parentTask).put("task_token_id",taskToken)
                .put("requested_date",date.toString()).put("original_work_deadline_elapsed_ms",workDeadline)
                .put("local_tool_deadline_elapsed_ms",deadline).put("maximum_input_attempts",2)
                .put("first_history_step",firstStep).put("initial_action_attempts",initialActions)
                .put("initial_model_rounds",initialModelRounds)
                .put("open_attempt_id",openAttempt==null?JSONObject.NULL:openAttempt)
                .put("date_attempt_id",dateAttempt==null?JSONObject.NULL:dateAttempt)
                .put("opening_replan",openingReplan==null?JSONObject.NULL:new JSONObject(openingReplan))
                .put("date_replan",dateReplan==null?JSONObject.NULL:new JSONObject(dateReplan))
                .put("screenshot_purpose","local_calendar_ocr_only").put("model_observed_image",false)
                .put("native_authority_created",false).put("deserialization_can_recreate_grant",false);
    }
    void retire(){retired=true;}
    private void requireFormParameters(CtripFlightFields.Form form,boolean matchDate){
        need(form!=null&&from.equals(form.from.text)&&to.equals(form.to.text)&&"1成人".equals(form.adults.text)
                &&"0儿童".equals(form.children.text)&&"0婴儿".equals(form.infants.text)&&form.trip.selected&&form.economy.selected
                &&(!matchDate||form.month==date.getMonthValue()&&form.day==date.getDayOfMonth()),"LITERAL_FORM_PARAMETERS");
    }
    private static boolean hex(String text,int n){return text!=null&&text.matches("[0-9a-f]{"+n+"}");}
    private static String hash(String text){return GeneralAppContract.sha(text.getBytes(StandardCharsets.UTF_8));}
    private static void need(boolean value,String why){if(!value)throw new IllegalStateException("GENERAL_CALENDAR_GRANT_"+why);}
}
