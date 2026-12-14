package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Host-reviewable, single-use protocol state. There is intentionally no global
 * Session registration, DecisionGrammar factory, touch port or ActionExecution.
 * No return value grants dispatch. Real model receipt + Session/Gate + slot +
 * fresh producer + privileged one-shot input proof are mandatory future seams.
 */
final class NativeCalendarDateProtocol implements AutoCloseable {
    interface Clock {long elapsedRealtime();}
    interface RawJournal {void write(String leaf,Map<String,Object> value)throws Exception;}
    static final long ACTION_MS=8000L;
    final NativeCalendarDateEnvelope source;
    final String grammar,grammarSha256;
    private boolean modelConsumed,claimConsumed,closed;
    private String runId,rawSha256;
    private long modelCompleted,deadline,taskDeadline;
    private NativeCalendarDateIntent intent;
    private Consumption consumption;
    private boolean originalOcrSource;
    private Map<String,Object> originalOcrReceipt;

    NativeCalendarDateProtocol(NativeCalendarDateEnvelope source){
        need(source!=null,"original calendar pixel envelope required");this.source=source;
        grammar=grammar(source);grammarSha256=MobiMindContract.sha(grammar.getBytes(StandardCharsets.UTF_8));
    }
    /** One original model output only; malformed or refused output cannot regain
     * this protocol instance. Caller must later prove this actual run's complete
     * GUI-Owl request/raw/grammar/frame receipt before any dispatch connection.
     */
    synchronized NativeCalendarDateIntent propose(String raw,String actualRunId,long completed,
            long originalActionDeadline,long originalTaskDeadline)throws Exception{
        return proposeInternal(raw,actualRunId,completed,originalActionDeadline,originalTaskDeadline,null,null,false);
    }
    /** Production calls this only after the opaque Adapter proof has been bound.
     * Persist the exact untrusted output before semantic parsing. This record
     * describes transport provenance, not an accepted date or input capability.
     * A write failure, malformed output or refusal spends the same model slot. */
    synchronized NativeCalendarDateIntent proposeRecorded(String raw,String actualRunId,long completed,
            long originalActionDeadline,long originalTaskDeadline,Map<String,Object> acceptedRequest,RawJournal journal)throws Exception{
        return proposeInternal(raw,actualRunId,completed,originalActionDeadline,originalTaskDeadline,acceptedRequest,journal,true);
    }
    private NativeCalendarDateIntent proposeInternal(String raw,String actualRunId,long completed,
            long originalActionDeadline,long originalTaskDeadline,Map<String,Object> acceptedRequest,RawJournal journal,boolean record)throws Exception{
        need(!closed&&!modelConsumed,"calendar protocol model slot already consumed");modelConsumed=true;
        try{
            need(NativeAppEvidence.id(actualRunId)&&completed>=source.facts.capturedElapsedMs
                    &&originalActionDeadline>completed&&originalActionDeadline-completed<=ACTION_MS
                    &&originalActionDeadline<=originalTaskDeadline,"original run and bounded unchanged task/action clocks required");
            source.requireUnchangedOriginal();
            if(record){
                need(journal!=null,"original raw journal required before semantic parsing");
                Map<String,Object> original=rawReceipt(raw,actualRunId,completed,originalActionDeadline,originalTaskDeadline,acceptedRequest);
                journal.write("native-calendar-model-raw-"+actualRunId+".json",original);
            }
            intent=NativeCalendarDateIntent.parse(raw,source);
            need(source.projection==null||NativeCalendarDateIntent.COMPACT_GRID_ACTION.equals(intent.modelAction),
                    "original compact calendar protocol reply required");
            runId=actualRunId;rawSha256=NativeAppEvidence.hash(raw);
            modelCompleted=completed;deadline=originalActionDeadline;taskDeadline=originalTaskDeadline;return intent;
        }catch(Exception failure){closed=true;throw failure;}
    }
    private Map<String,Object> rawReceipt(String raw,String actualRunId,long completed,long actionDeadline,
            long taskDeadline,Map<String,Object> accepted){
        need(raw!=null&&accepted!=null,"complete original raw and bound request evidence required");
        String hash=NativeAppEvidence.hash(raw);
        if("hepta.vlm.accepted-request.v2".equals(accepted.get("schema")))
            requireResidentRawReceipt(accepted,actualRunId,hash);
        else{
        need("hepta.vlm.accepted-request.v1".equals(accepted.get("schema"))
                &&source.facts.taskId.equals(accepted.get("task_id"))&&source.facts.ownerSha.equals(accepted.get("owner_sha256"))
                &&source.facts.observationId.equals(accepted.get("observation_id"))
                &&source.facts.generation.equals(accepted.get("background_generation"))
                &&actualRunId.equals(accepted.get("request_id"))&&hash.equals(accepted.get("raw_sha256"))
                &&source.modelImage().imageSha256.equals(accepted.get("screen_sha256"))
                &&grammarSha256.equals(accepted.get("grammar_sha256"))
                &&NativeAppEvidence.id((String)accepted.get("task_generation"))&&NativeAppEvidence.id((String)accepted.get("generation"))
                &&NativeAppEvidence.sha((String)accepted.get("app_receipt_sha256"))&&NativeAppEvidence.sha((String)accepted.get("delivery_receipt_sha256"))
                &&Boolean.TRUE.equals(accepted.get("actual_private_adapter_request"))
                &&Boolean.FALSE.equals(accepted.get("grants_android_dispatch"))&&Boolean.FALSE.equals(accepted.get("date_or_business_verified")),
                "raw record differs from the original bound model request");
        }
        Map<String,Object> e=new LinkedHashMap<String,Object>();
        e.put("schema","hepta.native-calendar-model-raw-receipt.v1");e.put("task_id",source.facts.taskId);
        e.put("request_id",actualRunId);e.put("observation_id",source.facts.observationId);
        e.put("source_screen_sha256",source.pngSha256);e.put("model_image_sha256",source.modelImage().imageSha256);
        e.put("grammar_sha256",grammarSha256);e.put("accepted_transport_request",accepted);
        e.put("raw_text",raw);e.put("raw_utf8_bytes",raw.getBytes(StandardCharsets.UTF_8).length);e.put("raw_sha256",hash);
        e.put("model_received_elapsed_ms",completed);e.put("original_action_deadline_elapsed_ms",actionDeadline);
        e.put("original_task_deadline_elapsed_ms",taskDeadline);e.put("semantic_status","not_evaluated_at_archive");
        e.put("model_slot_consumed",true);e.put("raw_model_output_rewritten",false);
        e.put("date_semantics_accepted",false);e.put("fresh_capture_consumed",false);
        e.put("calendar_permit_issued",false);e.put("android_dispatch_authority",false);
        return NativeAppEvidence.immutableMap(e);
    }
    /** Archival v2 provenance only; Session must bind its private capability first. */
    private void requireResidentRawReceipt(Map<String,Object> accepted,String actualRunId,String hash){
        Object seq=accepted.get("request_sequence");
        long sequence=seq instanceof Integer||seq instanceof Long?((Number)seq).longValue():-1L;
        need("hepta.vlm.accepted-request.v2".equals(accepted.get("schema"))
                &&source.facts.taskId.equals(accepted.get("task_id"))&&source.facts.ownerSha.equals(accepted.get("owner_sha256"))
                &&source.facts.observationId.equals(accepted.get("observation_id"))
                &&source.facts.generation.equals(accepted.get("background_generation"))
                &&actualRunId.equals(accepted.get("request_id"))&&hash.equals(accepted.get("raw_sha256"))
                &&source.modelImage().imageSha256.equals(accepted.get("screen_sha256"))
                &&grammarSha256.equals(accepted.get("grammar_sha256"))
                &&NativeAppEvidence.id((String)accepted.get("task_generation"))&&NativeAppEvidence.id((String)accepted.get("generation"))
                &&NativeAppEvidence.sha((String)accepted.get("app_receipt_sha256"))&&NativeAppEvidence.sha((String)accepted.get("delivery_receipt_sha256"))
                &&Boolean.TRUE.equals(accepted.get("actual_private_adapter_request"))
                &&Boolean.FALSE.equals(accepted.get("grants_android_dispatch"))&&Boolean.FALSE.equals(accepted.get("date_or_business_verified"))
                &&"task-resident-v2".equals(accepted.get("lifecycle_mode"))
                &&NativeAppEvidence.sha((String)accepted.get("native_retired_sha256"))
                &&NativeAppEvidence.id((String)accepted.get("request_nonce"))&&sequence>=1&&sequence<=64
                &&Boolean.TRUE.equals(accepted.get("native_request_retired"))
                &&Boolean.TRUE.equals(accepted.get("same_process_still_alive_at_acceptance"))
                &&Boolean.TRUE.equals(accepted.get("native_contract_valid"))
                &&Boolean.FALSE.equals(accepted.get("process_exit_observed"))
                &&Boolean.FALSE.equals(accepted.get("generation_cleanup_known"))
                &&Boolean.FALSE.equals(accepted.get("generation_cleanup_verified"))
                &&accepted.containsKey("native_exit_code")&&accepted.get("native_exit_code")==null,
                "raw record differs from the original bound model request");
    }
    /** Separate data provenance. This is never a model raw/AcceptedRequest and
     * cannot grant input. The Session independently owns the actual OCR producer. */
    synchronized NativeCalendarDateIntent proposeOriginalOcr(NativeCalendarOcrEvidence.DateCandidate candidate,
            String candidateId,long returned,long actionDeadline,long originalTaskDeadline,
            Map<String,Object> originalReceipt,RawJournal journal)throws Exception{
        need(!closed&&!modelConsumed,"calendar proposal slot already consumed");modelConsumed=true;
        try{
            need(candidate!=null&&NativeAppEvidence.id(candidateId)&&returned>=source.facts.capturedElapsedMs
                    &&actionDeadline>returned&&actionDeadline-returned<=ACTION_MS
                    &&actionDeadline<=originalTaskDeadline&&originalReceipt!=null&&journal!=null,
                    "typed original OCR and bounded unchanged action/task clocks required");
            candidate.requireFor(source);source.requireUnchangedOriginal();
            NativeCalendarDateIntent proposed=NativeCalendarDateIntent.fromOriginalOcr(source,candidate);
            Map<String,Object> record=new LinkedHashMap<String,Object>();
            record.put("schema","hepta.native-calendar-original-ocr-proposal.v1");
            record.put("task_id",source.facts.taskId);record.put("candidate_id",candidateId);
            record.put("original_observation",originalReceipt);record.put("candidate",candidate.evidence());
            record.put("intent",proposed.evidence());record.put("ocr_returned_elapsed_ms",returned);
            record.put("original_action_deadline_elapsed_ms",actionDeadline);
            record.put("original_task_deadline_elapsed_ms",originalTaskDeadline);
            record.put("model_raw_created",false);record.put("accepted_model_receipt_created",false);
            record.put("candidate_slot_consumed",true);record.put("grants_dispatch_authority",false);
            journal.write("native-calendar-original-ocr-proposal.json",NativeAppEvidence.immutableMap(record));
            originalOcrSource=true;originalOcrReceipt=NativeAppEvidence.immutableMap(originalReceipt);
            runId=candidateId;rawSha256=null;modelCompleted=returned;deadline=actionDeadline;
            taskDeadline=originalTaskDeadline;intent=proposed;return proposed;
        }catch(Exception refused){closed=true;throw refused;}
    }
    /** Consumes the sole local protocol claim BEFORE any failure or handoff.
     * Even an invalid/expired fresh frame cannot be retried with this object.
     * This does not mark an actual effect entered, and cannot mint an input permit.
     */
    synchronized Consumption consumeFresh(NativeCalendarDateEnvelope fresh,Clock clock)throws Exception{
        return consumeFresh(fresh,clock,null);
    }
    synchronized Consumption consumeFresh(NativeCalendarDateEnvelope fresh,Clock clock,
            NativeCalendarOcrEvidence.Grid originalOcr)throws Exception{
        need(!closed&&intent!=null&&modelConsumed&&!claimConsumed,"one unconsumed original proposal required");claimConsumed=true;
        try{
            requireDeadline(clock);
            if(originalOcr!=null)originalOcr.requireFor(source,taskDeadline);
            source.requireUnchangedOriginal();
            if(originalOcrSource){
                need(originalOcr!=null&&intent.originalOcrCandidate!=null,"same original OCR grid/candidate required");
                intent.originalOcrCandidate.requireFor(source,originalOcr);
            }
            // OCR has no model grid. Retain the entire month crop byte-for-pixel;
            // never use the model-dependent lower-price exclusion for this source.
            Map<String,Object> pixels=source.requireFreshReplacement(fresh,modelCompleted,clock,
                    originalOcrSource?null:originalOcr,intent);
            need(fresh.monthRegion.contains(intent.cell),"cell no longer belongs to the same target month");long finalNow=requireDeadline(clock);
            consumption=new Consumption(this,fresh,finalNow,pixels);return consumption;
        }catch(Exception failure){closed=true;throw failure;}
    }
    private long requireDeadline(Clock clock){need(clock!=null,"actual elapsed-realtime clock required");long now=clock.elapsedRealtime();
        need(now>=modelCompleted&&now<deadline,"original calendar action deadline expired");return now;}
    /** Only an assessment of a full later FORM, never an action/selected-date
     * receipt. In this unconnected prototype even a match leaves date_verified=false.
     * The original year fact and later month/day are explicitly separate.
     */
    synchronized Map<String,Object> assessForm(Consumption own,NativeAppEvidence.Frame after,long actualReadElapsed){
        need(!closed&&own!=null&&own==consumption&&own.protocol==this&&claimConsumed&&after!=null,"same consumed protocol required");
        NativeAppEvidence.Frame before=source.facts;
        need(after.collectionComplete&&!after.nodesTruncated&&after.metadataObserved&&after.windowType==1
                &&(after.capture==null||!after.capture.formHistory())&&!before.observationId.equals(after.observationId)
                &&after.capturedElapsedMs>own.consumedElapsed&&actualReadElapsed>=after.capturedElapsedMs
                &&actualReadElapsed-after.capturedElapsedMs<=NativeCalendarDateEnvelope.FRESH_CAPTURE_MS,
                "new complete current FORM required; history cannot close date selection");
        need(before.taskId.equals(after.taskId)&&before.ownerSha.equals(after.ownerSha)&&before.targetSha.equals(after.targetSha)
                &&before.authorizationSha.equals(after.authorizationSha)&&before.selectionSha.equals(after.selectionSha)
                &&before.generation.equals(after.generation)&&before.packageName.equals(after.packageName)
                &&before.displayId==after.displayId&&NativeAppEvidence.sameProfileOwner(before.profileWindow,after.profileWindow),
                "FORM task/lease/target/profile owner changed");
        NativeAppEvidence.requireProfileTarget(source.profile,after.profileWindow);
        need(after.profileWindow!=null,"FORM actual full-UID window missing");
        after.profileWindow.requireMatches(source.profile,after.generation,after.displayId,after.windowId,after.profileWindow.taskId,actualReadElapsed);
        NativeCtripFlightPage.Page page=NativeCtripFlightPage.inspect(source.goal,after);
        boolean match=NativeCtripFlightPage.FORM.equals(page.phase)&&page.form!=null&&page.form.matches(source.goal.departureDate);
        Map<String,Object> e=new LinkedHashMap<String,Object>();e.put("schema","hepta.native-calendar-form-assessment.v1");
        e.put("source_calendar",source.evidence());e.put("requested_date",source.goal.departureDate.toString());e.put("form_frame",after.evidence());
        e.put("target_month_day_and_route_passengers_match",match);e.put("year_observed_in_calendar",source.observedMonth.getYear());
        e.put("year_observed_in_form",false);e.put("actual_single_effect_receipt_attached",false);
        e.put("date_selection_verified",false);e.put("query_executed",false);e.put("business_verified",false);
        return NativeAppEvidence.immutableMap(e);
    }
    synchronized boolean consumed(){return claimConsumed;}
    synchronized boolean closed(){return closed;}
    @Override public synchronized void close(){closed=true;}
    static final class Consumption {
        private final NativeCalendarDateProtocol protocol;
        final NativeCalendarDateEnvelope fresh;
        final long consumedElapsed;
        private final Map<String,Object> protectedPixels;
        private Consumption(NativeCalendarDateProtocol p,NativeCalendarDateEnvelope f,long at,Map<String,Object> pixels){
            protocol=p;fresh=f;consumedElapsed=at;protectedPixels=NativeAppEvidence.immutableMap(pixels);}
        Map<String,Object> evidence(){Map<String,Object> e=new LinkedHashMap<String,Object>();
            e.put("schema",protocol.originalOcrSource?"hepta.native-calendar-ocr-protocol-consumption.v1":"hepta.native-calendar-protocol-consumption.v1");
            if(protocol.originalOcrSource){e.put("candidate_id",protocol.runId);e.put("actual_ocr_observation",protocol.originalOcrReceipt);
                e.put("model_issued",false);}
            else{e.put("model_run_id",protocol.runId);e.put("raw_sha256",protocol.rawSha256);e.put("grammar_sha256",protocol.grammarSha256);}
            e.put("source",protocol.source.evidence());e.put("fresh_capture",fresh.evidence());e.put("intent",protocol.intent.evidence());
            e.put("protected_pixel_comparison",protectedPixels);
            e.put(protocol.originalOcrSource?"ocr_returned_elapsed_ms":"model_completed_elapsed_ms",protocol.modelCompleted);e.put("original_action_deadline_elapsed_ms",protocol.deadline);
            e.put("protocol_consumed_elapsed_ms",consumedElapsed);e.put("replay_allowed",false);
            e.put("actual_input_started",false);e.put("grants_broker_or_service_authority",false);return NativeAppEvidence.immutableMap(e);}
    }
    private static String grammar(NativeCalendarDateEnvelope e){
        if(e.projection!=null)return projectedGrammar(e);
        String rule=literal("{")+" ws "+field("reason","reason-string")+comma()+field("action",value(NativeCalendarDateIntent.ACTION))
                +comma()+field("observation_id",value(e.facts.observationId))+comma()+field("package",value(NativeAppGoal.CTRIP_PACKAGE))
                +comma()+field("goal_sha256",value(e.goal.contractSha256))+comma()+field("date",value(e.goal.departureDate.toString()))
                +comma()+field("screen_sha256",value(e.pngSha256))+comma()+field("left","pixel-int")+comma()+field("top","pixel-int")
                +comma()+field("right","pixel-int")+comma()+field("bottom","pixel-int")+" ws "+literal("}");
        return "root ::= ws select-date ws\nselect-date ::= "+rule+"\nreason-string ::= "+value("选择日期")
                +"\npixel-int ::= \"0\" | [1-9] [0-9]{0,3}\nws ::= \"\"\n";
    }
    private static String projectedGrammar(NativeCalendarDateEnvelope e){
        int rows=e.projection.modelCellCandidates().size()/7;
        // V2 spends the unchanged output budget on observed slots. The original
        // Offer/grammar object and private AcceptedRequest retain all immutable
        // task/owner/package/goal/image bindings; no raw text is repaired.
        String head=literal("{")+" ws "+field("visible_days","visible-days")
                +comma()+field("action",value(NativeCalendarDateIntent.COMPACT_GRID_ACTION))
                +comma()+field("observation_id",value(e.facts.observationId))+" ws "+literal("}");
        StringBuilder grammar=new StringBuilder("root ::= ws read-days ws\nread-days ::= ").append(head);
        grammar.append("\nvisible-days ::= ").append(literal("\""));
        for(int row=0;row<rows;row++){
            if(row>0)grammar.append(" ").append(literal(";"));grammar.append(" week-row-").append(row);
        }
        grammar.append(" ").append(literal("\""));
        for(int row=0;row<rows;row++){
            grammar.append("\nweek-row-").append(row).append(" ::=");
            for(int column=0;column<7;column++){
                if(column>0)grammar.append(" ").append(literal(","));
                grammar.append(" ").append(e.projection.uniformEmptySlot(row*7+column)?literal("0"):"day");
            }
        }
        return grammar.append("\nday ::= \"0\" | [1-9] | \"1\" [0-9] | \"2\" [0-9] | \"3\" [01]")
                .append("\nreason-string ::= ").append(value("读取日期")).append("\nws ::= \"\"\n").toString();
    }
    private static String field(String key,String expression){return value(key)+" ws "+literal(":")+" ws "+expression;}
    private static String comma(){return " ws "+literal(",")+" ws ";}
    private static String value(String text){return literal("\""+jsonEscape(text)+"\"");}
    private static String literal(String text){return "\""+text.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
    private static String jsonEscape(String text){return text.replace("\\","\\\\").replace("\"","\\\"");}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
}
