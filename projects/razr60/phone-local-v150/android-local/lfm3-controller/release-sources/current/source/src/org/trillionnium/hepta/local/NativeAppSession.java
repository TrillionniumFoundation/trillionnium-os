package org.trillionnium.hepta.local;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.trillionnium.hepta.background.WindowOwnership;

/** One immutable native-App query task. This class has no Android dispatch,
 * coordinate, network, model, restart or retry API. Every transition consumes
 * the original controller's actual model decision and action receipt. */
final class NativeAppSession {
    static final String SCHEMA="hepta.native-app-session.v1";
    // Two bounded observations may follow one drained action; this
    // shared transition clock includes a fixed 5 s handoff allowance.
    // It never extends the task/lease or admits a second action.
    static final long OBSERVED_TRANSITION_MS=2*ObservationStabilityGate.TOTAL_LIMIT_MS+5000;
    static final int MAX_OBSERVATIONS=96,MAX_ACTIONS=20;
    static final long PRODUCT_HOME_LOADING_MS=15000;
    static final int MAX_PRODUCT_HOME_LOADING_WAITS=2;
    interface Journal {
        void write(String leaf,Map<String,Object> value)throws Exception;
        default NativeXiaomiSkuPage.Image skuImage(NativeAppEvidence.Frame frame)throws Exception{
            throw new IllegalStateException("original SKU image reader is not bound");
        }
    }
    interface InstalledVerifier {void verify()throws Exception;}
    interface ElapsedClock {long now();}
    final String taskId,selectionSha,generation;
    final int displayId;
    final TaskAuthorization.Gate authorization;
    final BackgroundTaskTarget.SelectionBinding selection;
    final BackgroundTaskTarget target;
    final NativeAppGoal goal;
    final NativeAppEvidence.Installed installed;
    private final Journal journal;
    private final InstalledVerifier installedVerifier;
    private final Map<String,String> observations=new LinkedHashMap<String,String>();
    private final List<Map<String,Object>> transitions=new ArrayList<Map<String,Object>>();
    private final Set<LocalDate> queryAttempts=new TreeSet<LocalDate>(),dateAttempts=new TreeSet<LocalDate>();
    private final Set<String> usedRuns=new TreeSet<String>();
    private NativeAppDomain current;
    private boolean cityProbeSpent;
    private NativeCtripCityProbe.Offer cityProbeOffer;
    private NativeAppEvidence.Frame cityProbeAfter;
    private Map<String,Object> cityProbeObserved;
    private NativeCtripFlightPage.Page flight;
    private NativeXiaomiProductPage.Page product;
    private Attempt inFlight,pending,lastDone;
    private Attempt recoverableStaleAttempt;
    private int ordinal,observationOrdinal,productHomeLoadingWaits;
    private long productHomeLoadingSince=-1;
    private boolean retired,terminalConsumed,invalid,productQueryAttempted,productModalExitAttempted;
    private boolean productLoginExitReserved;
    private String productLoginProposalObservation;
    private boolean flightPromotionCloseAttempted;
    private boolean flightLoginExitAttempted;
    private boolean flightLoginReturnedToForm;
    private String flightLoginProposalObservation;
    private String invalidReason;
    private String reservationReobserveId;
    private long reservationReobserveAfter;
    private LocalDate calendarProposedDate,confirmedFormDate,lastQueryDate;
    private Map<String,Object> calendarInspection,calendarYearProof,lastQueryProof,productQueryProof,productOpenProof;
    private String productSemantic;
    private SuccessClaim acceptedClaim;
    // Separate planning/navigation state; never an old executable Frame or pending click.
    private NativeSearchSession searchPlanning;
    private NativeSearchSession.Attempt searchNavigationAttempt;
    private Map<String,Object> searchNavigationEffect,typedSearchLoginObserved;
    private boolean productWideSearchReturnedHome,searchUsedWideEntry;
    private boolean searchNavigationObserved,searchNavigationReleased;
    private int searchNavigationOrdinal;
    private String searchNoEffectReceiptSha;
    private long searchNavigationEffectElapsed=-1;
    // The actual LTC runTask creates one Session; re-observation reuses it.
    // This field is never reset by close, failed journaling or a new Offer wrapper.
    private CalendarOffer calendarDateOffer;
    private CalendarSelectionEvidence calendarSelection;
    private volatile ManualFixture manualFixture;
    private boolean detailScrollReserved;
    private NativeXiaomiDetailScroll.Offer detailScrollOffer;
    private Map<String,Object> detailScrollQueryHistory,detailScrollOpenHistory,detailScrollObserved;
    private NativeAppEvidence.Frame detailScrollAfter;
    private int previewScrollAttempts;
    private boolean previewEntrySpent;
    private NativeXiaomiPreviewNavigation.Offer previewOffer;
    private NativeAppEvidence.Frame previewAfter,previewPageAfter;
    private Map<String,Object> previewQueryHistory,previewOpenHistory,previewObserved;
    private BackgroundSession orderPreviewBackground;
    private long orderPreviewTaskDeadline=-1;
    private NativeXiaomiOrderPreviewProtocol orderPreviewProtocol;
    private NativeXiaomiOrderPreviewProtocol.Offer orderPreviewOffer;
    private Map<String,Object> orderPreviewEntry;
    private NativeXiaomiSkuPage.Page orderPreviewSku;
    private NativeAppEvidence.Frame orderPreviewDestination;
    private Map<String,Object> orderPreviewDestinationCapture;
    private String orderPreviewSkuRefusal;
    private OrderPreviewReadOnlyWait orderPreviewReadOnlyWait;
    private ElapsedClock orderPreviewClock;
    private long orderPreviewConfirmationDeadline=-1,orderPreviewConfirmationClock=-1;
    private NativeXiaomiConfirmationPage.Page orderPreviewConfirmation,orderPreviewSealedConfirmation;
    private NativeXiaomiOrderPreviewProtocol.Frame orderPreviewConfirmationFrame;
    private NativeXiaomiOrderPreviewProtocol.ConfirmationSeal orderPreviewConfirmationSeal;
    private Map<String,Object> orderPreviewConfirmationSealEvidence;
    private String orderPreviewConfirmationRefusal;
    private boolean orderPreviewConfirmationCandidateConsumed;

    /** Controller wake-up only. Implementations must hand control back to the
     * ordinary task worker; this interface has no observation or input method. */
    interface CalendarModelSignal {
        void onModelReady();
        void onModelFailure(String detail,boolean modelCleanupKnown);
    }
    private abstract static class CalendarCandidateArrival {
        final long receivedElapsed,actionDeadlineElapsed;
        CalendarCandidateArrival(long received,long deadline){receivedElapsed=received;actionDeadlineElapsed=deadline;}
        abstract String requestId();
        abstract String rawText();
        abstract Map<String,Object> evidence();
        abstract boolean modelSource();
        abstract void requireFor(CalendarOffer offer)throws Exception;
    }
    private static final class CalendarModelArrival extends CalendarCandidateArrival {
        final VlmInferenceAdapter.AcceptedRequest accepted;
        final VlmInferenceAdapter.AcceptedResidentRequest residentAccepted;
        private CalendarModelArrival(VlmInferenceAdapter.AcceptedRequest accepted,long received,long deadline){
            super(received,deadline);this.accepted=accepted;residentAccepted=null;
        }
        private CalendarModelArrival(VlmInferenceAdapter.AcceptedResidentRequest accepted,long received,long deadline){
            super(received,deadline);this.accepted=null;residentAccepted=accepted;
        }
        boolean modelSource(){return true;}
        void requireFor(CalendarOffer offer)throws Exception{
            need(!offer.ocrRegistrationConsumed,"OCR branch cannot impersonate a model arrival");
            requireBound(offer.requireModelProducer(),offer.source.modelImage(),offer.grammar);
        }
        private void requireOne(){need((accepted!=null)^(residentAccepted!=null),"one explicit original model lifecycle proof required");}
        String requestId(){requireOne();return accepted!=null?accepted.requestId():residentAccepted.requestId();}
        String rawText(){requireOne();return accepted!=null?accepted.rawText():residentAccepted.rawText();}
        Map<String,Object> evidence(){requireOne();return accepted!=null?accepted.evidence():residentAccepted.evidence();}
        void requireBound(LocalInference producer,LocalInference.CurrentFrame frame,DecisionGrammar grammar)throws Exception{
            requireOne();
            if(accepted!=null)accepted.requireBound(producer,frame,grammar);
            else residentAccepted.requireBound(producer,frame,grammar);
        }
    }
    private static final class CalendarOcrArrival extends CalendarCandidateArrival {
        final LocalTaskController.CalendarOcrObservation original;
        final NativeCalendarOcrEvidence.DateCandidate candidate;
        private CalendarOcrArrival(LocalTaskController.CalendarOcrObservation original,
                NativeCalendarOcrEvidence.DateCandidate candidate,long deadline){
            super(original.returnedElapsed,deadline);this.original=original;this.candidate=candidate;
        }
        String requestId(){return original.candidateId;}
        String rawText(){throw new IllegalStateException("OCR candidate has no model raw text");}
        Map<String,Object> evidence(){return original.evidence();}
        boolean modelSource(){return false;}
        void requireFor(CalendarOffer offer)throws Exception{
            need(offer.ocrRegistrationConsumed&&!offer.callbackIssued&&offer.ocrArrival==this,
                    "same sole OCR arrival required; no visual callback may coexist");
            original.requireBound(offer);candidate.requireFor(offer.source,offer.originalOcr);
        }
    }
    /** Registered candidate provenance only. A later fresh producer and the actual
     * action-slot/input bridge remain necessary; no CalendarPermit exists here. */
    static class CalendarCandidateRequest {
        private final CalendarOffer offer;
        private final CalendarCandidateArrival arrival;
        private final NativeCalendarDateIntent intent;
        private final Map<String,Object> registrationAttempt;
        private boolean freshReadAttempted;
        private CalendarFreshRead freshRead;
        final long registeredElapsed;
        private CalendarCandidateRequest(CalendarOffer offer,CalendarCandidateArrival arrival,
                NativeCalendarDateIntent intent,Map<String,Object> attempted,long registered){
            this.offer=offer;this.arrival=arrival;this.intent=intent;
            registrationAttempt=NativeAppEvidence.immutableMap(attempted);registeredElapsed=registered;
        }
        String candidateId(){return arrival.requestId();}
        boolean modelSource(){return arrival.modelSource();}
        String modelRunId(){return modelSource()?arrival.requestId():null;}
        String rawText(){return arrival.rawText();}
        Map<String,Object> intentEvidence(){return intent.evidence();}
        void requireForFreshObservation()throws Exception{
            synchronized(offer){
                need(offer.modelRequest==this,"the actually registered original model request is required");
                offer.session.requireCalendarCandidateOwner(offer);
                arrival.requireFor(offer);
                offer.requireArrivalDeadline(arrival,registeredElapsed);
            }
        }
        /** Reserves the single fresh-read attempt before I/O. No new budget,
         * model call, observation fallback or failed-read retry is admitted. */
        CalendarFreshRead beginFreshObservation(BackgroundSession background)throws Exception{
            synchronized(offer){
                if(freshReadAttempted){
                    if(freshRead!=null)freshRead.close();else offer.close();
                    throw new IllegalStateException("calendar fresh-read attempt already spent");
                }
                freshReadAttempted=true;
                try{
                    requireForFreshObservation();
                    need(background!=null&&background.selection==offer.session.selection
                            &&offer.session.taskId.equals(background.taskId)&&offer.session.generation.equals(background.generation)
                            &&offer.session.displayId==background.displayId(),"same owned background required");
                    long begun=offer.requireArrivalDeadline(arrival,registeredElapsed);
                    Map<String,Object> record=NativeAppEvidence.map();
                    record.put("schema",modelSource()?"hepta.native-calendar-fresh-read-attempt.v1":"hepta.native-calendar-ocr-fresh-read-attempt.v1");
                    record.put("task_id",offer.session.taskId);record.put(modelSource()?"model_request":"ocr_candidate_request",evidence());
                    record.put("started_elapsed_ms",begun);record.put("original_action_deadline_elapsed_ms",arrival.actionDeadlineElapsed);
                    record.put("original_task_deadline_elapsed_ms",offer.taskDeadlineElapsed);
                    record.put("fresh_read_slot_consumed",true);record.put("input_attempted",false);
                    offer.session.journal.write("native-calendar-fresh-read-attempt.json",NativeAppEvidence.immutableMap(record));
                    requireForFreshObservation();offer.requireArrivalDeadline(arrival,begun);
                    CalendarFreshRead read=new CalendarFreshRead(this,background,begun);freshRead=read;
                    read.requireOriginal(offer.session,background);return read;
                }catch(Exception refused){offer.close();throw refused;}
            }
        }
        Map<String,Object> evidence(){Map<String,Object> e=NativeAppEvidence.map();
            e.put("schema",modelSource()?"hepta.native-calendar-model-request.v1":"hepta.native-calendar-ocr-request.v1");
            e.put("registration_attempt",registrationAttempt);e.put("registered_elapsed_ms",registeredElapsed);
            if(modelSource()){e.put("model_run_id",arrival.requestId());e.put("model_received_elapsed_ms",arrival.receivedElapsed);}
            else{e.put("candidate_id",arrival.requestId());e.put("source_kind","original_local_ocr");
                e.put("ocr_returned_elapsed_ms",arrival.receivedElapsed);e.put("model_issued",false);}
            e.put("intent",intent.evidence());
            e.put("original_action_deadline_elapsed_ms",arrival.actionDeadlineElapsed);
            e.put("original_task_deadline_elapsed_ms",offer.taskDeadlineElapsed);
            e.put("model_receipt_registered",modelSource());e.put("fresh_capture_consumed",false);
            e.put("calendar_permit_issued",false);e.put("android_dispatch_authority",false);
            e.put("date_selection_verified",false);return NativeAppEvidence.immutableMap(e);}
    }
    static final class CalendarModelRequest extends CalendarCandidateRequest {
        private CalendarModelRequest(CalendarOffer offer,CalendarModelArrival arrival,
                NativeCalendarDateIntent intent,Map<String,Object> attempted,long registered){
            super(offer,arrival,intent,attempted,registered);
        }
    }
    static final class CalendarOcrRequest extends CalendarCandidateRequest {
        private CalendarOcrRequest(CalendarOffer offer,CalendarOcrArrival arrival,
                NativeCalendarDateIntent intent,Map<String,Object> attempted,long registered){
            super(offer,arrival,intent,attempted,registered);
        }
    }
    /** First close caller only; no clock, platform read or authority is retained. */
    private static Map<String,Object> calendarCloseDiagnostic(String origin){
        try{
            Map<String,Object> e=NativeAppEvidence.map();e.put("origin",origin);
            List<String> stack=new ArrayList<String>();
            for(StackTraceElement frame:new Throwable().getStackTrace()){
                if(stack.size()>=5)break;String value=frame.toString();
                stack.add(value.length()<=160?value:value.substring(0,160));
            }
            e.put("stack",stack);e.put("grants_authority",false);
            return NativeAppEvidence.immutableMap(e);
        }catch(RuntimeException unavailable){return null;}
    }

    /** Sole newly captured observation request, issued on the controller worker.
     * The ordinary model/Offer budget was already spent. This class has no input
     * method; the real HA producer must bind its private published-frame proof. */
    static final class CalendarFreshRead implements AutoCloseable {
        private final CalendarCandidateRequest model;
        final NativeAppSession session;
        final BackgroundSession background;
        final NativeAppGoal goal;
        final LocalRuntimeConfig runtime;
        final LocalInference.CurrentFrame originalImage;
        final long startedElapsed,candidateReceivedElapsed,deadlineElapsed,taskDeadlineElapsed;
        final long modelReceivedElapsed; // Legacy model-only diagnostic, absent for OCR.
        private boolean acceptanceAttempted,closed,producerSubmissionConsumed;
        private Map<String,Object> firstCloseDiagnostic;
        private HeptaAccessibilityService producerService;
        private CalendarPermit permit;
        private CalendarFreshRead(CalendarCandidateRequest model,BackgroundSession background,long started){
            this.model=model;this.background=background;session=model.offer.session;goal=session.goal;
            runtime=model.offer.runtime;originalImage=model.offer.source.image;startedElapsed=started;
            candidateReceivedElapsed=model.arrival.receivedElapsed;modelReceivedElapsed=model.modelSource()?candidateReceivedElapsed:-1L;
            deadlineElapsed=model.arrival.actionDeadlineElapsed;
            taskDeadlineElapsed=model.offer.taskDeadlineElapsed;
        }
        /** A private read object may submit only one actual HA observation.
         * This method only spends a slot; it cannot construct publication proof. */
        void claimObservationProducer(HeptaAccessibilityService actual){
            synchronized(model.offer){
                if(producerSubmissionConsumed){close();throw new IllegalStateException("calendar producer submission already spent");}
                producerSubmissionConsumed=true;
                try{
                    need(!closed&&!model.offer.closed()&&model.freshRead==this&&actual!=null,
                            "live original calendar read and actual producer required");
                    producerService=actual;
                }catch(RuntimeException refused){close();throw refused;}
            }
        }
        boolean producerRetired(HeptaAccessibilityService actual){
            synchronized(model.offer){return closed||model.offer.closed()||!producerSubmissionConsumed
                    ||producerService!=actual||model.freshRead!=this;}
        }
        void requireProducerIdentity(HeptaAccessibilityService actual){
            need(!producerRetired(actual),"actual one-use calendar observation producer changed or retired");
        }
        void registerInputTracking(HeptaAccessibilityService actual,HeptaAccessibilityService.CalendarFreshObservation proof){
            synchronized(model.offer){
                requireProducerIdentity(actual);actual.registerNativeCalendarInputTracking(this,proof);
            }
        }
        void requireInputTrackingRegistration(HeptaAccessibilityService actual){
            need(Thread.holdsLock(model.offer),"calendar tracker registration requires the original read lock");
            requireProducerIdentity(actual);
        }
        /** Pure publication/currentness fence. Full original-file and installed
         * checks remain in requireOriginal on the controller worker. */
        void requirePublicationOwner(NativeAppSession actual,BackgroundSession actualBackground,long now){
            synchronized(model.offer){
                CalendarOffer offer=model.offer;session.live();
                need(!closed&&!offer.closed()&&model.freshRead==this&&offer.modelRequest==model
                        &&session.calendarDateOffer==offer&&actual==session&&actualBackground==background
                        &&session.current==offer.originalDomain&&session.current.frame==offer.source.facts
                        &&session.inFlight==null&&session.pending==null&&session.recoverableStaleAttempt==null
                        &&session.reservationReobserveId==null&&now>=startedElapsed
                        &&now<deadlineElapsed&&now<taskDeadlineElapsed,
                        "original calendar publication owner or deadline is no longer current");
                session.requireCalendarOwner(session.authorization.frame());
                requireCalendarRuntime(offer.inference,offer.runtime);offer.requireCandidateSource();
            }
        }
        void requireOriginal(NativeAppSession actual,BackgroundSession actualBackground)throws Exception{
            synchronized(model.offer){
                need(!closed&&model.freshRead==this&&actual==session&&actualBackground==background,
                        "the same private fresh-read request and owned background are required");
                model.requireForFreshObservation();
                need(background!=null&&background.selection==session.selection
                        &&session.taskId.equals(background.taskId)&&session.generation.equals(background.generation)
                        &&session.displayId==background.displayId()&&background.profileTarget()!=null
                        &&session.installed.profileTarget.same(background.profileTarget()),
                        "calendar fresh read cannot migrate to another selection, lease or profile");
                background.requireActive();model.offer.requireArrivalDeadline(model.arrival,startedElapsed);
            }
        }
        /** Worker only. The named HA type has a private production constructor;
         * it is deliberately not supplied by a map, callback boolean or test port.
         * This proposal cannot be applied until that real producer is reviewed. */
        CalendarPermit acceptFreshObservation(HeptaAccessibilityService.CalendarFreshObservation actual)throws Exception{
            synchronized(model.offer){
                if(acceptanceAttempted){close();throw new IllegalStateException("calendar fresh publication already consumed");}
                acceptanceAttempted=true;
                try{
                    // Preparation can only bind this existing private model/read.
                    // Its complete original/installed check remains mandatory on
                    // the actual action worker after the final graph.
                    requirePublicationOwner(session,background,model.offer.clock.elapsedRealtime());
                    need(actual!=null,"actual fresh publication proof required");actual.requireBound(this);
                    NativeCalendarDateEnvelope fresh=actual.readEnvelope(this);
                    session.requireFrame(fresh.facts);
                    NativeCalendarDateProtocol.Consumption consumed=model.offer.protocol.consumeFresh(fresh,model.offer.clock,model.offer.originalOcr);
                    Map<String,Object> record=NativeAppEvidence.map();
                    record.put("schema",model.modelSource()?"hepta.native-calendar-permit-attempt.v1":"hepta.native-calendar-ocr-permit-attempt.v1");
                    record.put("task_id",session.taskId);record.put(model.modelSource()?"original_model_request":"original_ocr_candidate_request",model.evidence());
                    record.put("fresh_read",evidence());record.put("actual_publication",actual.evidence());
                    record.put("protocol_consumption",consumed.evidence());
                    record.put("permit_attempt_consumed",true);record.put("action_slot_acquired",false);
                    record.put("input_attempted",false);record.put("date_selection_verified",false);
                    session.journal.write("native-calendar-permit-attempt.json",NativeAppEvidence.immutableMap(record));
                    // Keep the original private model proof, old pixel provenance
                    // and a separate current fresh producer check after all I/O.
                    requirePublicationOwner(session,background,model.offer.clock.elapsedRealtime());actual.requireBound(this);
                    fresh.requireUnchangedOriginal();
                    long sealed=model.offer.requireArrivalDeadline(model.arrival,consumed.consumedElapsed);
                    requireFreshAt(fresh,sealed);
                    CalendarPermit result=new CalendarPermit(this,actual,consumed,record,sealed);
                    permit=result;return result;
                }catch(Exception refused){close();throw refused;}
            }
        }
        private static void requireFreshAt(NativeCalendarDateEnvelope fresh,long now){
            need(now>=fresh.facts.capturedElapsedMs
                    &&now-fresh.facts.capturedElapsedMs<=NativeCalendarDateEnvelope.FRESH_CAPTURE_MS,
                    "fresh calendar capture expired before permit publication");
            fresh.facts.profileWindow.requireMatches(fresh.profile,fresh.facts.generation,fresh.facts.displayId,
                    fresh.facts.windowId,fresh.facts.profileWindow.taskId,now);
        }
        Map<String,Object> evidence(){
            Map<String,Object> e=NativeAppEvidence.map();e.put("schema",model.modelSource()?"hepta.native-calendar-fresh-read.v1":"hepta.native-calendar-ocr-fresh-read.v1");
            e.put("task_id",session.taskId);e.put(model.modelSource()?"model_run_id":"candidate_id",model.arrival.requestId());
            e.put("fresh_read_started_elapsed_ms",startedElapsed);
            e.put(model.modelSource()?"model_received_elapsed_ms":"ocr_returned_elapsed_ms",candidateReceivedElapsed);
            e.put("original_action_deadline_elapsed_ms",deadlineElapsed);e.put("original_task_deadline_elapsed_ms",taskDeadlineElapsed);
            e.put("same_private_background_object",true);e.put("fresh_read_attempts",1);
            e.put("grants_android_dispatch",false);return NativeAppEvidence.immutableMap(e);
        }
        @Override public void close(){synchronized(model.offer){
            closed=true;
            if(firstCloseDiagnostic==null)firstCloseDiagnostic=calendarCloseDiagnostic("CalendarFreshRead.close");
            model.offer.close();
            if(producerService!=null)producerService.retireNativeCalendarInputTracking(this);
        }}
    }
    /** Private model/fresh-publication capability. Its single action producer,
     * durable input claim and post-effect read are separate, non-renewable slots. */
    static final class CalendarPermit implements AutoCloseable {
        private final CalendarFreshRead read;
        private final HeptaAccessibilityService.CalendarFreshObservation publication;
        private final NativeCalendarDateProtocol.Consumption consumption;
        private final Map<String,Object> attempt;
        private HeptaAccessibilityService actionProducer;
        private HeptaAccessibilityService.CalendarInputAttempt inputAttempt;
        private boolean actionProducerConsumed,inputConsumed,selectionReadConsumed,selectionConsumed;
        private CalendarSelectionRead selectionRead;
        private Map<String,Object> inputRecord;
        private String inputRecordSha,permitRecordSha;
        private boolean inputOriginalVerificationAttempted;
        private VerifiedInput inputOriginalVerification;
        /** Only requireInputOriginal may construct this after the real final
         * graph and every original-model/installation/file verification.
         * It does not renew either the capture or the action deadline. */
        private static final class VerifiedInput {
            private final CalendarPermit permit;
            private final HeptaAccessibilityService.CalendarInputAttempt input;
            private final HeptaAccessibilityService producer;
            private final String operationId,permitSha,inputSha;
            private final long verifiedElapsed,deadlineElapsed;
            private VerifiedInput(CalendarPermit permit,HeptaAccessibilityService.CalendarInputAttempt input,
                    HeptaAccessibilityService producer,String permitSha,String inputSha,long verified){
                need(permit!=null&&input!=null&&producer!=null&&NativeAppEvidence.id(input.operationId)
                        &&NativeAppEvidence.sha(permitSha)&&NativeAppEvidence.sha(inputSha)
                        &&verified>=permit.sealedElapsed&&verified<permit.deadlineElapsed,
                        "complete original same-attempt verification required");
                this.permit=permit;this.input=input;this.producer=producer;operationId=input.operationId;
                this.permitSha=permitSha;this.inputSha=inputSha;verifiedElapsed=verified;deadlineElapsed=permit.deadlineElapsed;
            }
            private void requireFor(CalendarPermit actual,HeptaAccessibilityService.CalendarInputAttempt own,
                    HeptaAccessibilityService issuer,String actualPermitSha,String actualInputSha,long now){
                need(actual==permit&&own==input&&issuer==producer&&operationId.equals(own.operationId)
                        &&permitSha.equals(actualPermitSha)&&inputSha.equals(actualInputSha)
                        &&actual.deadlineElapsed==deadlineElapsed&&now>=verifiedElapsed&&now<deadlineElapsed,
                        "same fully verified private calendar input attempt required");
            }
        }
        final long sealedElapsed,deadlineElapsed;
        private CalendarPermit(CalendarFreshRead read,HeptaAccessibilityService.CalendarFreshObservation publication,
                NativeCalendarDateProtocol.Consumption consumption,Map<String,Object> attempt,long sealed){
            this.read=read;this.publication=publication;this.consumption=consumption;
            this.attempt=NativeAppEvidence.immutableMap(attempt);sealedElapsed=sealed;deadlineElapsed=read.deadlineElapsed;
        }
        NativeAppSession session(){return read.session;}
        BackgroundSession background(){return read.background;}
        long taskDeadlineElapsed(){return read.taskDeadlineElapsed;}
        String candidateId(){return read.model.candidateId();}
        String modelRunId(){return read.model.modelRunId();}
        NativeCalendarDateIntent intent(){return read.model.intent;}
        NativeCalendarDateEnvelope fresh(){return consumption.fresh;}
        PhoneObservation observationFor(LocalTaskController controller)throws Exception{
            return publication.observationFor(controller,read);
        }
        boolean actionRetired(){synchronized(read.model.offer){return read.closed||read.model.offer.closed();}}
        PhoneObservation observationForAction(HeptaAccessibilityService actual,LocalTaskController controller){
            return publication.observationForAction(actual,controller,read);
        }
        void requireActionCurrent(HeptaAccessibilityService actual,LocalTaskController controller){
            publication.requireActionCurrentPure(actual,controller,read);
        }
        Map<String,Object> diagnosticLifecycle(){
            try{synchronized(read.model.offer){
                Map<String,Object> e=NativeAppEvidence.map();e.put("read_closed",read.closed);
                e.put("offer_closed",read.model.offer.closed());e.put("first_read_close",read.firstCloseDiagnostic);
                e.put("first_offer_close",read.model.offer.firstCloseDiagnostic);
                e.put("input_original_verification_attempted",inputOriginalVerificationAttempted);
                e.put("input_original_verification_completed",inputOriginalVerification!=null);
                e.put("input_claim_consumed",inputConsumed);e.put("selection_read_consumed",selectionReadConsumed);
                e.put("grants_authority",false);return NativeAppEvidence.immutableMap(e);
            }}catch(RuntimeException unavailable){return null;}
        }
        void retireInputTracking(){publication.retireInputTracking();}

        void claimActionProducer(HeptaAccessibilityService actual,LocalTaskController controller){
            synchronized(read.model.offer){
                if(actionProducerConsumed){close();throw new IllegalStateException("calendar action producer already consumed");}
                actionProducerConsumed=true;actionProducer=actual;
                try{
                    read.requireProducerIdentity(actual);
                    publication.requireActionIssuer(actual,controller,read);
                    requirePureOwner(actual,read.model.offer.clock.elapsedRealtime());
                }catch(RuntimeException refused){close();throw refused;}
            }
        }
        private void requirePureOwner(HeptaAccessibilityService actual,long now){
            need(actionProducerConsumed&&actionProducer==actual&&read.permit==this,
                    "same one-use actual calendar action producer required");
            read.requireProducerIdentity(actual);read.requirePublicationOwner(read.session,read.background,now);
            need(now>=sealedElapsed&&now<deadlineElapsed&&now<read.taskDeadlineElapsed,
                    "original calendar action/task deadline expired");
        }
        void requireInputPure(HeptaAccessibilityService actual,HeptaAccessibilityService.CalendarInputAttempt own,long now){
            synchronized(read.model.offer){
                requirePureOwner(actual,now);
                need(inputConsumed&&inputAttempt==own&&inputRecord!=null&&NativeAppEvidence.sha(inputRecordSha)
                        &&NativeAppEvidence.sha(permitRecordSha)&&!selectionReadConsumed,
                        "same durable one-use input claim is required");
                CalendarFreshRead.requireFreshAt(consumption.fresh,now);
            }
        }
        /** Both the sole broker call and its final socket send require the
         * same completed worker verification, in addition to all live fences. */
        void requireVerifiedInputForSend(HeptaAccessibilityService actual,
                HeptaAccessibilityService.CalendarInputAttempt own,long now){
            synchronized(read.model.offer){
                need(inputOriginalVerification!=null,"calendar original input verification is incomplete");
                inputOriginalVerification.requireFor(this,own,actual,permitRecordSha,inputRecordSha,now);
                requireInputPure(actual,own,now);
            }
        }
        void requireForAction(NativeAppSession session,BackgroundSession background)throws Exception{
            synchronized(read.model.offer){
                need(read.permit==this,"the original private calendar permit is required");
                read.requireOriginal(session,background);publication.requireBound(read);
                consumption.fresh.requireUnchangedOriginal();
                long now=read.model.offer.requireArrivalDeadline(read.model.arrival,sealedElapsed);
                CalendarFreshRead.requireFreshAt(consumption.fresh,now);
            }
        }
        /** Preparation may only persist the already-issued private claim.
         * Keep all current object/event and clock checks here. The complete
         * original file/installed/publication verification runs once after the
         * actual final graph, before the unchanged live-effect and send fences. */
        private void requireInputPreparation(HeptaAccessibilityService.CalendarInputAttempt actual){
            actual.requirePermitProducer(this,false);
            long now=read.model.offer.clock.elapsedRealtime();
            requirePureOwner(actionProducer,now);
            CalendarFreshRead.requireFreshAt(consumption.fresh,now);
        }
        /** Runs on the original action worker. The HA object below can only be
         * privately constructed for its actual shared-slot ActionWork. */
        Map<String,Object> consumeInput(HeptaAccessibilityService.CalendarInputAttempt actual)throws Exception{
            synchronized(read.model.offer){
                if(inputConsumed){close();throw new IllegalStateException("calendar input claim already consumed");}
                inputConsumed=true;inputAttempt=actual;
                try{
                    need(actual!=null,"private actual calendar input attempt required");actual.requirePermitProducer(this,false);
                    requireInputPreparation(actual);
                    permitRecordSha=readRecord("native-calendar-permit-attempt.json",attempt);
                    Map<String,Object> record=NativeAppEvidence.map();
                    record.put("schema",modelRunId()!=null?"hepta.native-calendar-input-attempt.v1":"hepta.native-calendar-ocr-input-attempt.v1");record.put("task_id",read.session.taskId);
                    record.put(modelRunId()!=null?"model_run_id":"candidate_id",candidateId());record.put("goal_sha256",read.goal.contractSha256);
                    record.put("date",read.goal.departureDate.toString());record.put("permit_sha256",permitRecordSha);
                    record.put("fresh_observation",consumption.fresh.facts.evidence());record.put("intent",intent().evidence());
                    record.put("actual_action_execution",actual.executionBeforeInput());
                    record.put("claim_requested_elapsed_ms",read.model.offer.requireArrivalDeadline(read.model.arrival,sealedElapsed));
                    record.put("original_action_deadline_elapsed_ms",deadlineElapsed);record.put("original_task_deadline_elapsed_ms",read.taskDeadlineElapsed);
                    record.put("permit_consumed",true);record.put("input_attempted",false);record.put("replay_allowed",false);
                    record.put("model_grounding_is_date_proof",false);record.put("date_selection_verified",false);
                    inputRecord=NativeAppEvidence.immutableMap(record);
                    read.session.journal.write("native-calendar-input-attempt.json",inputRecord);
                    inputRecordSha=readRecord("native-calendar-input-attempt.json",inputRecord);
                    actual.requirePermitProducer(this,false);requireInputPreparation(actual);
                    long now=read.model.offer.requireArrivalDeadline(read.model.arrival,sealedElapsed);
                    requireInputPure(actionProducer,actual,now);
                    return inputValues();
                }catch(Exception refused){close();throw refused;}
            }
        }
        private String readRecord(String leaf,Map<String,Object> expected)throws Exception{
            java.io.File path=new java.io.File(consumption.fresh.image.image.getCanonicalFile().getParentFile(),leaf);
            MobiMindPrivateFiles.Read value=MobiMindPrivateFiles.read(path,2*1024*1024,true);
            byte[] exact=new org.json.JSONObject(expected).toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            need(java.util.Arrays.equals(exact,value.bytes),"calendar private journal bytes changed or were not durably written");
            value.unchangedPath();return MobiMindContract.sha(value.bytes);
        }
        void requireInputOriginal(HeptaAccessibilityService.CalendarInputAttempt actual)throws Exception{
            synchronized(read.model.offer){
                if(inputOriginalVerificationAttempted){
                    close();throw new IllegalStateException("calendar original input verification already consumed");
                }
                inputOriginalVerificationAttempted=true;
                try{
                    need(actual!=null&&actual==inputAttempt,"same original input attempt required");actual.requirePermitProducer(this,false);
                    requireForAction(read.session,read.background);
                    need(permitRecordSha.equals(readRecord("native-calendar-permit-attempt.json",attempt))
                            &&inputRecordSha.equals(readRecord("native-calendar-input-attempt.json",inputRecord)),
                            "calendar permit/input original changed");
                    long verified=read.model.offer.requireArrivalDeadline(read.model.arrival,sealedElapsed);
                    requireInputPure(actionProducer,actual,verified);
                    inputOriginalVerification=new VerifiedInput(this,actual,actionProducer,permitRecordSha,inputRecordSha,verified);
                }catch(Exception refused){close();throw refused;}
            }
        }
        private Map<String,Object> inputValues(){
            NativeAppEvidence.Frame f=consumption.fresh.facts;NativeCalendarDateIntent.Rect r=intent().cell;
            Map<String,Object> e=NativeAppEvidence.map();e.put("package",f.packageName);e.put("window_id",f.windowId);
            e.put("task_id",f.profileWindow.taskId);e.put("deadline_elapsed_ms",deadlineElapsed);
            e.put("owner_task_id",read.session.taskId);e.put("goal_sha256",read.goal.contractSha256);
            e.put("date",read.goal.departureDate.toString());e.put("observation_id",f.observationId);
            e.put("screen_sha256",consumption.fresh.pngSha256);e.put("permit_sha256",permitRecordSha);
            e.put("attempt_record_sha256",inputRecordSha);e.put("display_width",f.width);e.put("display_height",f.height);
            e.put("display_rotation",f.rotation);e.put("left",r.left);e.put("top",r.top);e.put("right",r.right);e.put("bottom",r.bottom);
            need(e.size()==18,"closed calendar input field set differs");return NativeAppEvidence.immutableMap(e);
        }
        boolean originalOcrOnly(){return read.model.offer.ocrOnly;}
        CalendarFreshRead originalOcrRead(){
            need(originalOcrOnly(),"only the original text-mode OCR read has this binding");
            return read;
        }
        CalendarSelectionRead claimSelectionRead(HeptaAccessibilityService.CalendarActionResult actual)throws Exception{
            synchronized(read.model.offer){
                if(selectionReadConsumed){close();throw new IllegalStateException("calendar selection read already consumed");}
                selectionReadConsumed=true;
                try{
                    // The private successful pair is historical; its own callback
                    // must have arrived within the unchanged input deadline.
                    // This separate capability never grants another input.
                    selectionRead=new CalendarSelectionRead(this,actual,read.model.offer.clock.elapsedRealtime());
                    requireSelectionOriginal(actual);
                    selectionRead.record=selectionRead.evidence();
                    read.session.journal.write("native-calendar-selection-read-attempt.json",selectionRead.record);
                    selectionRead.recordSha=readRecord("native-calendar-selection-read-attempt.json",selectionRead.record);
                    requireSelectionOriginal(actual);return selectionRead;
                }
                catch(Exception refused){close();throw refused;}
            }
        }
        private long requireSelectionLifetime(HeptaAccessibilityService.CalendarActionResult actual,long now){
            need(selectionRead!=null,"private one-use post-return calendar read required");
            selectionRead.requireFor(this,actual,now);
            CalendarOffer offer=read.model.offer;read.requireProducerIdentity(actionProducer);read.session.live();
            // Same publication owner as the input path, with only the historical
            // input clock replaced by the separately sealed read-only clock.
            need(actionProducerConsumed&&read.permit==this&&!read.closed&&!offer.closed()
                    &&read.model.freshRead==read&&offer.modelRequest==read.model
                    &&read.session.calendarDateOffer==offer&&read.session.current==offer.originalDomain
                    &&read.session.current.frame==offer.source.facts&&read.session.inFlight==null&&read.session.pending==null
                    &&read.session.recoverableStaleAttempt==null&&read.session.reservationReobserveId==null
                    &&now>=read.startedElapsed&&now<read.taskDeadlineElapsed,
                    "original calendar selection owner is no longer current");
            read.session.requireCalendarOwner(read.session.authorization.frame());
            requireCalendarRuntime(offer.inference,offer.runtime);offer.requireCandidateSource();return now;
        }
        void requireSelectionOwner(HeptaAccessibilityService.CalendarActionResult actual,long now){
            synchronized(read.model.offer){
                requireSelectionLifetime(actual,now);
                need(selectionReadConsumed&&!selectionConsumed&&inputConsumed&&inputAttempt!=null&&actual!=null,
                        "one original post-effect calendar selection read required");
                actual.requireSuccessfulOriginal(this,inputAttempt);
            }
        }
        /** Post-effect provenance is historical. It re-reads the exact old files,
         * but never asks an old fresh Phone to still be the current publication.
         * Currentness belongs exclusively to the independently new FORM producer. */
        void requireSelectionOriginal(HeptaAccessibilityService.CalendarActionResult actual)throws Exception{
            synchronized(read.model.offer){
                requireSelectionOwner(actual,read.model.offer.clock.elapsedRealtime());
                read.model.offer.session.requireCalendarCandidateOwner(read.model.offer);
                read.model.arrival.requireFor(read.model.offer);
                need(permitRecordSha.equals(readRecord("native-calendar-permit-attempt.json",attempt))
                        &&inputRecordSha.equals(readRecord("native-calendar-input-attempt.json",inputRecord)),
                        "calendar original journals changed after input");
                MobiMindPrivateFiles.Read png=MobiMindPrivateFiles.read(consumption.fresh.image.image,8*1024*1024,true);
                need(consumption.fresh.pngSha256.equals(MobiMindContract.sha(png.bytes)),"original fresh PNG changed after input");
                png.unchangedPath();publication.requireRecordedOriginal(read);
                if(selectionRead.recordSha!=null)need(selectionRead.recordSha.equals(
                        readRecord("native-calendar-selection-read-attempt.json",selectionRead.record)),
                        "calendar read-only window journal changed");
                requireSelectionOwner(actual,read.model.offer.clock.elapsedRealtime());
            }
        }
        CalendarSelectionEvidence acceptSelection(HeptaAccessibilityService.CalendarSelectionObservation actual)throws Exception{
            synchronized(read.model.offer){
                need(!selectionConsumed,"calendar selection evidence already consumed");selectionConsumed=true;
                try{
                    need(actual!=null&&selectionReadConsumed,"actual private new FORM publication required");
                    // Reserve before any I/O, while still permitting this single original verifier.
                    actual.requireBound(this);requireSelectionOriginalForAcceptance(actual.result);
                    NativeAppEvidence.Frame after=actual.frame;
                    Map<String,Object> assessment=read.model.offer.protocol.assessForm(consumption,after,read.model.offer.clock.elapsedRealtime());
                    need(Boolean.TRUE.equals(assessment.get("target_month_day_and_route_passengers_match")),
                            "actual new FORM does not confirm the requested month/day, route and passengers");
                    need(after.capturedElapsedMs>actual.result.confirmedElapsed,
                            "FORM must be captured after the one confirmed calendar input pair");
                    Map<String,Object> e=NativeAppEvidence.map();e.put("schema","hepta.native-calendar-selection-evidence.v2");
                    e.put("task_id",read.session.taskId);e.put("requested_date",read.goal.departureDate.toString());
                    e.put("original_calendar_inspection",read.model.offer.originalCalendarInspection);
                    e.put("year_observed_in_calendar",read.model.offer.source.observedMonth.getYear());
                    e.put("year_independently_observed_in_form",false);e.put("fresh_form_assessment",assessment);
                    e.put("actual_calendar_action",actual.result.evidence());e.put("actual_form_publication",actual.evidence());
                    e.put("post_return_read",selectionRead.evidence());
                    e.put("single_effect_causal_chain",true);e.put("model_grounding_is_date_proof",false);
                    e.put("date_selection_verified",true);e.put("query_executed",false);e.put("business_verified",false);
                    e.put("selection_verified_elapsed_ms",requireSelectionLifetime(actual.result,read.model.offer.clock.elapsedRealtime()));
                    Map<String,Object> sealed=NativeAppEvidence.immutableMap(e);
                    read.session.journal.write("native-calendar-selection-evidence.json",sealed);
                    String sha=readRecord("native-calendar-selection-evidence.json",sealed);
                    actual.requireBound(this);requireSelectionOriginalForAcceptance(actual.result);
                    long now=requireSelectionLifetime(actual.result,read.model.offer.clock.elapsedRealtime());
                    need(now>=after.capturedElapsedMs&&now-after.capturedElapsedMs<=NativeCalendarDateEnvelope.FRESH_CAPTURE_MS,
                            "new FORM expired during selection persistence");
                    CalendarSelectionEvidence proof=new CalendarSelectionEvidence(read.session,this,after,sealed,sha);
                    read.session.calendarYearProof=sealed;read.session.confirmedFormDate=read.goal.departureDate;
                    read.session.calendarProposedDate=null;read.session.calendarInspection=null;
                    read.session.observed(after);
                    read.session.transitions.add(sealed);read.session.calendarSelection=proof;close();return proof;
                }catch(Exception refused){read.session.invalidate("calendar_selection_not_verified");close();throw refused;}
            }
        }
        private void requireSelectionOriginalForAcceptance(HeptaAccessibilityService.CalendarActionResult actual)throws Exception{
            // The single reserved verification is allowed; no second reader/consumer can enter.
            need(selectionConsumed,"selection verification was not reserved");
            actual.requireSuccessfulOriginal(this,inputAttempt);
            read.model.offer.session.requireCalendarCandidateOwner(read.model.offer);
            read.model.arrival.requireFor(read.model.offer);
            need(permitRecordSha.equals(readRecord("native-calendar-permit-attempt.json",attempt))
                    &&inputRecordSha.equals(readRecord("native-calendar-input-attempt.json",inputRecord)),
                    "calendar originals changed during selection verification");
            publication.requireRecordedOriginal(read);
            need(selectionRead.recordSha!=null&&selectionRead.recordSha.equals(
                    readRecord("native-calendar-selection-read-attempt.json",selectionRead.record)),
                    "calendar read-only window journal changed during verification");
            requireSelectionLifetime(actual,read.model.offer.clock.elapsedRealtime());
        }
        void requireSelectionPublication(HeptaAccessibilityService.CalendarActionResult actual,long now){
            synchronized(read.model.offer){
                requireSelectionLifetime(actual,now);need(selectionReadConsumed&&inputAttempt!=null,
                        "original selection read required");actual.requireSuccessfulOriginal(this,inputAttempt);
            }
        }
        Map<String,Object> evidence(){
            Map<String,Object> e=NativeAppEvidence.map();e.put("schema","hepta.native-calendar-permit.v1");
            e.put("attempt",attempt);e.put("sealed_elapsed_ms",sealedElapsed);
            e.put("original_action_deadline_elapsed_ms",deadlineElapsed);e.put("original_task_deadline_elapsed_ms",read.taskDeadlineElapsed);
            e.put(modelRunId()!=null?"private_model_and_fresh_capture_bound":"private_ocr_and_fresh_capture_bound",true);e.put("calendar_dispatch_claim_issued",inputConsumed&&inputRecordSha!=null);
            e.put("grants_android_dispatch",false);e.put("input_attempted",false);e.put("date_selection_verified",false);
            return NativeAppEvidence.immutableMap(e);
        }
        @Override public void close(){if(selectionRead!=null)selectionRead.closed=true;publication.retireInputTracking();read.close();}
    }
    /** One read-only handoff from an actual successful, drained calendar pair.
     * It is not reconstructible from evidence and has no action/send method.
     * All dates, pixels, owner and terminal-result checks remain independent. */
    static final class CalendarSelectionRead implements AutoCloseable {
        private final CalendarPermit permit;
        private final HeptaAccessibilityService.CalendarActionResult result;
        private final CalendarFreshRead sourceRead;
        private final NativeAppSession session;
        private final BackgroundSession background;
        private final NativeAppEvidence.Frame sourceFrame;
        private final String taskId,ownerSha,generation,packageName,operationId,permitSha,inputSha;
        private final int displayId;
        final long claimedElapsed,callbackElapsed,originalActionDeadlineElapsed,taskDeadlineElapsed,leaseDeadlineElapsed,deadlineElapsed;
        private boolean producerConsumed,closed;
        private HeptaAccessibilityService producerService;
        private LocalTaskController producerController;
        private Map<String,Object> record;
        private String recordSha;
        private CalendarSelectionRead(CalendarPermit permit,HeptaAccessibilityService.CalendarActionResult result,long now){
            need(permit!=null&&result!=null&&permit.selectionReadConsumed&&!permit.selectionConsumed
                    &&permit.inputConsumed&&permit.inputAttempt!=null&&permit.inputOriginalVerification!=null
                    &&NativeAppEvidence.sha(permit.permitRecordSha)&&NativeAppEvidence.sha(permit.inputRecordSha),
                    "original consumed and verified calendar input required for read-only handoff");
            result.requireSuccessfulOriginal(permit,permit.inputAttempt);
            this.permit=permit;this.result=result;sourceRead=permit.read;session=sourceRead.session;background=sourceRead.background;
            sourceFrame=sourceRead.model.offer.source.facts;
            taskId=sourceFrame.taskId;ownerSha=sourceFrame.ownerSha;generation=sourceFrame.generation;
            packageName=sourceFrame.packageName;displayId=sourceFrame.displayId;operationId=permit.inputAttempt.operationId;
            permitSha=permit.permitRecordSha;inputSha=permit.inputRecordSha;
            claimedElapsed=now;callbackElapsed=result.publishedElapsed;originalActionDeadlineElapsed=permit.deadlineElapsed;
            taskDeadlineElapsed=sourceRead.taskDeadlineElapsed;leaseDeadlineElapsed=background.expiresElapsed;
            // Anchor to the original private callback, never the claim, an I/O
            // completion, a repeated observation or a later caller's clock.
            deadlineElapsed=ObservationStabilityGate.requestDeadline(callbackElapsed,Math.min(taskDeadlineElapsed,leaseDeadlineElapsed));
            need(callbackElapsed>=permit.sealedElapsed&&callbackElapsed<originalActionDeadlineElapsed
                    &&now>=callbackElapsed&&now<deadlineElapsed,
                    "original returned calendar pair has no read-only budget remaining");
            requireIdentity(permit,result);
        }
        CalendarPermit permit(){return permit;}
        HeptaAccessibilityService.CalendarActionResult result(){return result;}
        private void requireIdentity(CalendarPermit actual,HeptaAccessibilityService.CalendarActionResult returned){
            need(actual==permit&&returned==result&&permit.read==sourceRead&&sourceRead.session==session
                    &&sourceRead.background==background&&sourceRead.model.offer.source.facts==sourceFrame
                    &&taskId.equals(session.taskId)&&taskId.equals(background.taskId)
                    &&ownerSha.equals(background.ownerSha256)&&ownerSha.equals(session.authorization.authorization.instructionSha256)
                    &&generation.equals(session.generation)&&generation.equals(background.generation)
                    &&packageName.equals(session.installed.packageName)&&displayId==session.displayId&&displayId==background.displayId()
                    &&displayId>0&&session.selection==background.selection
                    &&operationId.equals(permit.inputAttempt.operationId)&&permitSha.equals(permit.permitRecordSha)&&inputSha.equals(permit.inputRecordSha)
                    &&originalActionDeadlineElapsed==permit.deadlineElapsed&&taskDeadlineElapsed==sourceRead.taskDeadlineElapsed
                    &&leaseDeadlineElapsed==background.expiresElapsed&&callbackElapsed==result.publishedElapsed,
                    "calendar read-only handoff crossed its original task/lease/receipt");
            result.requireSuccessfulOriginal(permit,permit.inputAttempt);
        }
        private void requireFor(CalendarPermit actual,HeptaAccessibilityService.CalendarActionResult returned,long now){
            requireIdentity(actual,returned);
            need(!closed&&permit.selectionRead==this&&permit.selectionReadConsumed&&permit.inputConsumed
                    &&now>=claimedElapsed&&now>=callbackElapsed&&now<deadlineElapsed
                    &&now<taskDeadlineElapsed&&now<leaseDeadlineElapsed,
                    "original calendar read-only deadline expired or capability retired");
        }
        void claimObservationProducer(HeptaAccessibilityService service,LocalTaskController controller)throws Exception{
            synchronized(sourceRead.model.offer){
                if(producerConsumed){close();throw new IllegalStateException("calendar selection observation already consumed");}
                producerConsumed=true;producerService=service;producerController=controller;
                try{
                    need(service!=null&&service==permit.actionProducer&&controller!=null&&record!=null&&NativeAppEvidence.sha(recordSha),
                            "same original service and durable read-only handoff required");
                    controller.requireNativeCalendarSelectionOwner(this);permit.requireSelectionOriginal(result);
                }catch(Exception refused){close();throw refused;}
            }
        }
        void requireObservationProducer(HeptaAccessibilityService service,LocalTaskController controller){
            need(!closed&&producerConsumed&&producerService==service&&producerController==controller
                    &&service==permit.actionProducer&&NativeAppEvidence.sha(recordSha),
                    "same single calendar selection observation producer required");
        }
        Map<String,Object> evidence(){
            Map<String,Object> e=NativeAppEvidence.map();e.put("schema","hepta.native-calendar-selection-read.v1");
            e.put("task_id",taskId);e.put("owner_sha256",ownerSha);e.put("background_generation",generation);
            e.put("package",packageName);e.put("display_id",displayId);e.put("operation_id",operationId);
            e.put("candidate_id",permit.candidateId());e.put("permit_record_sha256",permitSha);e.put("input_record_sha256",inputSha);
            e.put("action_confirmed_elapsed_ms",result.confirmedElapsed);e.put("original_callback_elapsed_ms",callbackElapsed);
            e.put("claimed_elapsed_ms",claimedElapsed);e.put("original_action_deadline_elapsed_ms",originalActionDeadlineElapsed);
            e.put("original_task_deadline_elapsed_ms",taskDeadlineElapsed);e.put("original_lease_deadline_elapsed_ms",leaseDeadlineElapsed);
            e.put("read_deadline_elapsed_ms",deadlineElapsed);e.put("read_cap_ms",ObservationStabilityGate.TOTAL_LIMIT_MS);
            e.put("deadline_anchor","original_successful_drained_callback");e.put("read_only",true);
            e.put("input_already_consumed",true);e.put("input_deadline_renewed",false);e.put("automatic_input_replay",false);
            e.put("serialized_evidence_grants_authority",false);e.put("date_selection_verified",false);
            return NativeAppEvidence.immutableMap(e);
        }
        @Override public void close(){synchronized(sourceRead.model.offer){closed=true;permit.close();}}
    }
    /** Calendar date only. It is neither a query result nor a business success claim. */
    static final class CalendarSelectionEvidence {
        final NativeAppSession session;final NativeAppEvidence.Frame frame;final String recordSha256;
        private final CalendarPermit permit;private final Map<String,Object> value;
        private CalendarSelectionEvidence(NativeAppSession session,CalendarPermit permit,NativeAppEvidence.Frame frame,
                Map<String,Object> value,String sha){
            this.session=session;this.permit=permit;this.frame=frame;this.value=value;recordSha256=sha;
        }
        Map<String,Object> evidence(){return value;}
    }

    /** Original model-input Offer; later model registration still grants no input. */
    static final class CalendarOffer implements AutoCloseable {
        final NativeAppSession session;
        final NativeCalendarDateEnvelope source;
        final NativeCalendarDateProtocol protocol;
        final LocalInference inference;
        final LocalRuntimeConfig runtime;
        final boolean ocrOnly;
        final long offeredElapsed,taskDeadlineElapsed;
        final LocalDate priorObservedFormDate;
        final Map<String,Object> originalCalendarInspection;
        private final NativeAppDomain originalDomain;
        private final NativeCalendarDateProtocol.Clock clock;
        private DecisionGrammar grammar;
        private boolean grammarIssued,closed;
        private Map<String,Object> firstCloseDiagnostic;
        // Set only after the first complete source/owner/runtime check succeeds.
        // Later grammar/callback use retains this immutable source; it does not
        // constitute a second capture or grant current input authority.
        private long sourceAdmittedElapsed=-1L;
        private boolean callbackIssued,callbackDelivered,modelRegistrationConsumed;
        private CalendarModelArrival modelArrival;
        private CalendarCandidateRequest modelRequest;
        private boolean ocrRegistrationConsumed;
        private CalendarOcrArrival ocrArrival;
        private VlmInferenceAdapter modelProducer;
        private RuntimeInferenceAdapter.CalendarModelBinding modelBinding;
        private NativeCalendarOcrEvidence.Grid originalOcr;
        private CalendarOffer(NativeAppSession session,NativeCalendarDateEnvelope source,
                LocalInference inference,NativeAppDomain domain,NativeCalendarDateProtocol.Clock clock,long now,long deadline){
            this.session=session;this.source=source;this.inference=inference;runtime=inference.configuration();
            ocrOnly=runtime.nativeCalendarOcrOnlyConfiguration();
            originalDomain=domain;this.clock=clock;offeredElapsed=now;taskDeadlineElapsed=deadline;
            priorObservedFormDate=session.calendarProposedDate;
            originalCalendarInspection=NativeAppEvidence.immutableMap(session.calendarInspection);
            protocol=new NativeCalendarDateProtocol(source);
        }
        synchronized DecisionGrammar grammar()throws Exception{
            TaskAuthorization.Frame frame=session.authorization.frame();
            if(grammar==null)grammar=DecisionGrammar.createNativeCalendarAuthorized(this,frame);
            else requireForGrammar(frame);
            return grammar;
        }
        void requireForGrammar(TaskAuthorization.Frame frame)throws Exception{
            session.requireCalendarOffer(this,frame);
        }
        synchronized void claimGrammar(TaskAuthorization.Frame frame)throws Exception{
            requireForGrammar(frame);need(!grammarIssued,"calendar Offer grammar was already minted");grammarIssued=true;
        }
        /** Bound once before inference; OCR only vetoes a later real model
         * transcript. It cannot mint a receipt, renew a deadline or issue input. */
        synchronized NativeCalendarOcrEvidence.Grid bindOriginalOcr(Map<String,Object> record)throws Exception{
            requireForGrammar(session.authorization.frame());
            need(!closed&&grammarIssued&&grammar!=null&&!callbackIssued&&originalOcr==null,
                    "one original OCR grid before calendar callback required");
            NativeCalendarOcrEvidence.Grid value=NativeCalendarOcrEvidence.Grid.from(source,record);
            value.requireFor(source,taskDeadlineElapsed);originalOcr=value;return value;
        }
        /** The Adapter supplies its opaque proof. Only its receipt and the real
         * callback-arrival clock are captured here, then a signal is delivered.
         * No parsing, file write, observation, claim or effect runs in callback. */
        synchronized VlmInferenceAdapter.AcceptedRequestCallback modelCallback(final CalendarModelSignal signal)throws Exception{
            requireForGrammar(session.authorization.frame());
            need(!ocrOnly&&inference.acceptsObservedImage()
                    &&grammarIssued&&grammar!=null&&!callbackIssued&&!ocrRegistrationConsumed&&signal!=null
                    &&(source.projection==null||originalOcr!=null),
                    "one actual Adapter callback for the original grammar required");
            if(inference instanceof RuntimeInferenceAdapter){
                modelBinding=((RuntimeInferenceAdapter)inference).bindCalendarModel(session.taskId,runtime);
                modelProducer=modelBinding.requireCurrent(session.taskId,runtime);
            }else{
                need(inference instanceof VlmInferenceAdapter,"actual visual Adapter producer required");
                modelProducer=(VlmInferenceAdapter)inference;
            }
            callbackIssued=true;requireModelProducer();
            return new VlmInferenceAdapter.AcceptedCalendarRequestCallback(){
                public void onSuccess(String raw,String run){onFailure("opaque accepted visual request required",false);}
                public void onFailure(String detail,boolean cleanup){
                    synchronized(CalendarOffer.this){callbackDelivered=true;close();}
                    signal.onModelFailure(detail,cleanup);
                }
                public void onAcceptedRequest(VlmInferenceAdapter.AcceptedRequest proof){
                    try{
                        synchronized(CalendarOffer.this){
                            need(!closed&&!callbackDelivered&&proof!=null,"one original calendar callback receipt required");
                            requireModelProducer();callbackDelivered=true;long arrived=clock.elapsedRealtime();
                            need(arrived>=offeredElapsed&&arrived<taskDeadlineElapsed,"original task clock expired at calendar callback");
                            long end=Math.min(taskDeadlineElapsed,Math.addExact(arrived,NativeCalendarDateProtocol.ACTION_MS));
                            need(end>arrived,"no original calendar action budget remains");
                            modelArrival=new CalendarModelArrival(proof,arrived,end);
                        }
                        signal.onModelReady();
                    }catch(Exception refused){
                        close();signal.onModelFailure("calendar model receipt delivery refused",false);
                    }
                }
                public void onAcceptedResidentRequest(VlmInferenceAdapter.AcceptedResidentRequest proof){
                    try{
                        synchronized(CalendarOffer.this){
                            need(!closed&&!callbackDelivered&&proof!=null,"one original calendar callback receipt required");
                            requireModelProducer();callbackDelivered=true;long arrived=clock.elapsedRealtime();
                            need(arrived>=offeredElapsed&&arrived<taskDeadlineElapsed,"original task clock expired at calendar callback");
                            long end=Math.min(taskDeadlineElapsed,Math.addExact(arrived,NativeCalendarDateProtocol.ACTION_MS));
                            need(end>arrived,"no original calendar action budget remains");
                            modelArrival=new CalendarModelArrival(proof,arrived,end);
                        }
                        signal.onModelReady();
                    }catch(Exception refused){
                        close();signal.onModelFailure("calendar model receipt delivery refused",false);
                    }
                }
            };
        }
        /** Keep the original task router as the owner and validate its exact
         * captured binding before naming the private receipt's actual producer. */
        private VlmInferenceAdapter requireModelProducer(){
            need(!ocrOnly&&inference.acceptsObservedImage()&&callbackIssued&&modelProducer!=null,
                    "original visual calendar model producer required; local-OCR text mode has none");
            if(modelBinding!=null){
                need(inference instanceof RuntimeInferenceAdapter
                        &&modelBinding.requireCurrent(session.taskId,runtime)==modelProducer,
                        "original runtime binding and visual delegate required");
            }else need(inference==modelProducer&&modelProducer.configuration()==runtime,
                    "original direct visual Adapter required");
            return modelProducer;
        }
        /** Called by the ordinary controller worker after callback delivery.
         * The captured arrival+8s deadline is never restarted at registration. */
        synchronized CalendarModelRequest registerModelReply()throws Exception{
            need(!closed&&callbackIssued&&callbackDelivered&&modelArrival!=null&&!modelRegistrationConsumed,
                    "one delivered private model receipt required");
            modelRegistrationConsumed=true;
            try{
                CalendarModelArrival actual=modelArrival;
                session.requireCalendarModelOwner(this);requireArrivalDeadline(actual,actual.receivedElapsed);
                actual.requireBound(requireModelProducer(),source.modelImage(),grammar);
                need(session.usedRuns.add(actual.requestId())&&++session.ordinal<=MAX_ACTIONS,
                        "same model run already consumed or native task action budget exhausted");
                NativeCalendarDateIntent intent=protocol.proposeRecorded(actual.rawText(),actual.requestId(),
                        actual.receivedElapsed,actual.actionDeadlineElapsed,taskDeadlineElapsed,actual.evidence(),
                        new NativeCalendarDateProtocol.RawJournal(){
                            public void write(String leaf,Map<String,Object> value)throws Exception{
                                session.journal.write(leaf,value);
                                // Slow persistence cannot restart the arrival+8s clock.
                                requireArrivalDeadline(actual,actual.receivedElapsed);
                            }
                        });
                Map<String,Object> ocrVeto=null;
                if(source.projection!=null){
                    need(originalOcr!=null,"original calendar OCR grid missing");
                    originalOcr.requireFor(source,taskDeadlineElapsed);
                    ocrVeto=originalOcr.requireConsistent(intent);
                }
                long requested=requireArrivalDeadline(actual,actual.receivedElapsed);
                Map<String,Object> record=NativeAppEvidence.map();
                record.put("schema","hepta.native-calendar-model-registration-attempt.v1");
                record.put("task_id",session.taskId);record.put("ordinal",session.ordinal);
                record.put("original_offer",evidence());record.put("accepted_request",actual.evidence());
                record.put("intent",intent.evidence());record.put("model_received_elapsed_ms",actual.receivedElapsed);
                if(ocrVeto!=null)record.put("original_ocr_grid_check",ocrVeto);
                record.put("original_action_deadline_elapsed_ms",actual.actionDeadlineElapsed);
                record.put("original_task_deadline_elapsed_ms",taskDeadlineElapsed);
                record.put("registration_requested_elapsed_ms",requested);
                record.put("model_slot_consumed",true);record.put("fresh_capture_consumed",false);
                record.put("calendar_permit_issued",false);record.put("android_dispatch_authority",false);
                // Existing Journal writes a create-only private task artifact.
                // Any failure leaves the offer/model slot consumed and closed.
                session.journal.write("native-calendar-model-registration.json",NativeAppEvidence.immutableMap(record));
                session.requireCalendarModelOwner(this);
                actual.requireBound(requireModelProducer(),source.modelImage(),grammar);
                long completed=requireArrivalDeadline(actual,requested);
                CalendarModelRequest accepted=new CalendarModelRequest(this,actual,intent,record,completed);
                modelRequest=accepted;return accepted;
            }catch(Exception refused){close();throw refused;}
        }
        private void requireCandidateSource(){
            if(ocrRegistrationConsumed){
                need(ocrArrival!=null&&!callbackIssued,"exclusive original OCR source required");
                ocrArrival.original.requirePureOwner(this);
            }else requireModelProducer();
        }
        synchronized CalendarOcrRequest registerOriginalOcr(LocalTaskController.CalendarOcrObservation original,
                NativeCalendarOcrEvidence.DateCandidate candidate)throws Exception{
            need(!closed&&grammarIssued&&grammar!=null&&!callbackIssued&&!modelRegistrationConsumed
                    &&!ocrRegistrationConsumed&&modelRequest==null&&originalOcr!=null,
                    "one unspent original calendar OCR branch required");
            ocrRegistrationConsumed=true;
            try{
                need(original!=null&&candidate!=null,"typed original OCR producer and candidate required");
                original.claimOriginal(this);candidate.requireFor(source,originalOcr);
                long end=Math.min(taskDeadlineElapsed,Math.addExact(original.returnedElapsed,NativeCalendarDateProtocol.ACTION_MS));
                need(end>original.returnedElapsed,"no original OCR action budget remains");
                CalendarOcrArrival actual=new CalendarOcrArrival(original,candidate,end);ocrArrival=actual;
                session.requireCalendarCandidateOwner(this);actual.requireFor(this);
                requireArrivalDeadline(actual,actual.receivedElapsed);
                need(++session.ordinal<=MAX_ACTIONS,"native task action budget exhausted");
                NativeCalendarDateIntent intent=protocol.proposeOriginalOcr(candidate,actual.requestId(),
                        actual.receivedElapsed,actual.actionDeadlineElapsed,taskDeadlineElapsed,actual.evidence(),
                        new NativeCalendarDateProtocol.RawJournal(){
                            public void write(String leaf,Map<String,Object> value)throws Exception{
                                session.journal.write(leaf,value);requireArrivalDeadline(actual,actual.receivedElapsed);
                            }});
                Map<String,Object> record=NativeAppEvidence.map();
                record.put("schema","hepta.native-calendar-ocr-registration-attempt.v1");
                record.put("task_id",session.taskId);record.put("ordinal",session.ordinal);
                record.put("original_offer",evidence());record.put("actual_ocr_observation",actual.evidence());
                record.put("intent",intent.evidence());record.put("candidate_id",actual.requestId());
                record.put("ocr_returned_elapsed_ms",actual.receivedElapsed);
                record.put("original_action_deadline_elapsed_ms",actual.actionDeadlineElapsed);
                record.put("original_task_deadline_elapsed_ms",taskDeadlineElapsed);
                record.put("candidate_slot_consumed",true);record.put("model_issued",false);
                record.put("fresh_capture_consumed",false);record.put("calendar_permit_issued",false);
                record.put("android_dispatch_authority",false);
                session.journal.write("native-calendar-ocr-registration.json",NativeAppEvidence.immutableMap(record));
                session.requireCalendarCandidateOwner(this);actual.requireFor(this);
                long completed=requireArrivalDeadline(actual,actual.receivedElapsed);
                CalendarOcrRequest result=new CalendarOcrRequest(this,actual,intent,record,completed);
                modelRequest=result;return result;
            }catch(Exception refused){close();throw refused;}
        }
        private long requireArrivalDeadline(CalendarCandidateArrival actual,long lower){
            long now=clock.elapsedRealtime();need(actual!=null&&now>=actual.receivedElapsed&&now>=lower
                    &&now<actual.actionDeadlineElapsed&&now<taskDeadlineElapsed,
                    "original callback/action/task deadline expired or clock moved backwards");return now;
        }
        @Override public synchronized void close(){closed=true;
            if(firstCloseDiagnostic==null)firstCloseDiagnostic=calendarCloseDiagnostic("CalendarOffer.close");
            protocol.close();}
        synchronized boolean closed(){return closed;}
        Map<String,Object> evidence(){Map<String,Object> e=NativeAppEvidence.map();
            e.put("schema","hepta.native-calendar-session-offer.v1");e.put("task_id",session.taskId);
            e.put("source",source.evidence());e.put("offered_elapsed_ms",offeredElapsed);
            e.put("source_admitted_elapsed_ms",sourceAdmittedElapsed);
            e.put("source_admission_max_age_ms",NativeCalendarDateEnvelope.FRESH_CAPTURE_MS);
            e.put("source_admission_is_not_current_input_authority",true);
            e.put("requested_departure_date",session.goal.departureDate.toString());
            e.put("prior_observed_form_date",priorObservedFormDate.toString());
            e.put("prior_form_date_source","original_FORM_month_day_plus_observed_calendar_year");
            e.put("calendar_inspection",originalCalendarInspection);e.put("requested_date_selected",false);
            e.put("original_task_deadline_elapsed_ms",taskDeadlineElapsed);e.put("grammar_sha256",protocol.grammarSha256);
            e.put("task_global_single_offer",true);e.put("model_receipt_registered",false);
            if(ocrOnly){e.put("calendar_reading_mode","local_ocr_only");e.put("model_image_request_allowed",false);
                e.put("visual_model_fallback_allowed",false);e.put("implicit_model_switch",false);}
            if(originalOcr!=null)e.put("original_ocr_grid",originalOcr.evidence());
            e.put("calendar_permit_issued",false);e.put("android_dispatch_authority",false);
            return NativeAppEvidence.immutableMap(e);}
    }
    CalendarOffer offerCalendarDate(NativeCalendarDateEnvelope source,LocalInference inference,
            NativeCalendarDateProtocol.Clock clock,long taskDeadlineElapsed)throws Exception{
        // The reserved Offer below performs the complete installed/source/owner
        // check once before its first freshness admission and journal publication.
        // A second earlier installed RPC spends the same two-second capture budget
        // without granting any capability. Later grammar checks remain complete.
        live();need(source!=null&&source.goal==goal&&clock!=null&&current!=null
                &&source.facts==current.frame&&calendarDateOffer==null&&inFlight==null&&pending==null
                &&recoverableStaleAttempt==null&&reservationReobserveId==null&&calendarInspection!=null
                &&calendarProposedDate!=null&&source.facts.evidence().equals(calendarInspection.get("after"))
                &&source.observedMonth.equals(goal.departureDate.withDayOfMonth(1))
                &&lastQueryProof==null&&queryAttempts.isEmpty()&&dateAttempts.isEmpty()
                &&installed.profileTarget!=null&&source.profile.same(installed.profileTarget),
                "one original prequery native calendar Offer required");
        requireFrame(source.facts);current.requireCalendarDateSource(source);requireCalendarRuntime(inference,null);
        TaskAuthorization.Frame frame=authorization.frame();requireCalendarOwner(frame);
        long now=clock.elapsedRealtime();need(now>=source.facts.capturedElapsedMs
                &&now-source.facts.capturedElapsedMs<=NativeCalendarDateEnvelope.FRESH_CAPTURE_MS
                &&taskDeadlineElapsed>now,"live original calendar and task deadline required");
        CalendarOffer offer=new CalendarOffer(this,source,inference,current,clock,now,taskDeadlineElapsed);
        calendarDateOffer=offer; // Never cleared: an exception cannot create another Offer.
        try{
            offer.requireForGrammar(frame);
            journal.write("native-calendar-date-offer.json",offer.evidence());return offer;
        }catch(Exception refused){offer.close();throw refused;}
    }
    private void requireCalendarOffer(CalendarOffer offer,TaskAuthorization.Frame frame)throws Exception{
        live();need(offer!=null&&offer.session==this&&calendarDateOffer==offer&&!offer.closed()
                &&current==offer.originalDomain&&current.frame==offer.source.facts&&inFlight==null&&pending==null,
                "the exact live original Calendar Offer is required");
        requireFrame(offer.source.facts);current.requireCalendarDateSource(offer.source);requireCalendarOwner(frame);
        requireCalendarRuntime(offer.inference,offer.runtime);verifyInstalled();offer.source.requireUnchangedOriginal();
        long now=offer.clock.elapsedRealtime();need(now>=offer.offeredElapsed&&now<offer.taskDeadlineElapsed
                &&now>=offer.source.facts.capturedElapsedMs,
                "calendar grammar requires the original source and task clock");
        if(offer.sourceAdmittedElapsed<0){
            // Admission occurs before the original offer journal. Persistence,
            // prompt construction and later callback preparation may take time;
            // they cannot turn this same accepted source into a new admission.
            need(now-offer.source.facts.capturedElapsedMs<=NativeCalendarDateEnvelope.FRESH_CAPTURE_MS,
                    "calendar grammar requires the still-fresh initial source");
            offer.sourceAdmittedElapsed=now;
        }else need(now>=offer.sourceAdmittedElapsed,
                "calendar source admission clock moved backwards");
    }
    /** Post-model identity/lifetime validation deliberately does not reuse the
     * original two-second image-admission rule. It does not claim current pixels.
     * The later fresh-observation producer must independently supply new pixels. */
    private void requireCalendarModelOwner(CalendarOffer offer)throws Exception{
        need(offer!=null&&!offer.ocrOnly&&!offer.ocrRegistrationConsumed,
                "model owner cannot accept an OCR branch or a text-only calendar Offer");
        requireCalendarCommonOwner(offer);offer.requireModelProducer();
    }
    private void requireCalendarCandidateOwner(CalendarOffer offer)throws Exception{
        if(offer!=null&&offer.ocrRegistrationConsumed){
            requireCalendarCommonOwner(offer);offer.requireCandidateSource();
        }else requireCalendarModelOwner(offer);
    }
    private void requireCalendarCommonOwner(CalendarOffer offer)throws Exception{
        live();need(offer!=null&&calendarDateOffer==offer&&offer.session==this&&!offer.closed()
                &&offer.grammarIssued&&offer.grammar!=null&&current==offer.originalDomain
                &&current.frame==offer.source.facts&&inFlight==null&&pending==null
                &&recoverableStaleAttempt==null&&reservationReobserveId==null
                &&calendarInspection!=null&&calendarInspection.equals(offer.originalCalendarInspection)
                &&calendarProposedDate!=null&&calendarProposedDate.equals(offer.priorObservedFormDate)
                &&offer.source.goal==goal&&installed.profileTarget!=null&&offer.source.profile.same(installed.profileTarget),
                "original calendar Session/Selection/Goal/domain/inspection must remain live");
        requireFrame(offer.source.facts);current.requireCalendarDateSource(offer.source);
        requireCalendarOwner(authorization.frame());requireCalendarRuntime(offer.inference,offer.runtime);
        verifyInstalled();offer.source.requireUnchangedOriginal();
        long now=offer.clock.elapsedRealtime();need(now>=offer.offeredElapsed&&now<offer.taskDeadlineElapsed,
                "original calendar task lifetime expired");
    }
    private void requireCalendarOwner(TaskAuthorization.Frame frame){
        authorization.authorization.requireExecutionSelection(selection);
        need(frame!=null&&frame.belongsTo(authorization)&&frame.authorization==authorization.authorization
                &&taskId.equals(frame.taskId)&&NativeCtripFlightPage.supported(goal)
                &&goal.toolCeiling.contains("click")&&frame.allows("click"),
                "calendar intent cannot replace the actual Gate or bypass a click deny");
    }
    private static void requireCalendarRuntime(LocalInference inference,LocalRuntimeConfig original){
        need(inference!=null&&inference.modelOutputDispatchAllowed(),
                "the selected local tools adapter is required");LocalRuntimeConfig value=inference.configuration();
        need(value!=null&&(original==null||value==original)
                &&(value.nativeCalendarToolsConfiguration()&&inference.acceptsObservedImage()
                    ||value.nativeCalendarOcrOnlyConfiguration()&&!inference.acceptsObservedImage()),
                "the same pinned visual or local-OCR-only text configuration must remain selected");
    }



    NativeAppSession(String task,TaskAuthorization.Gate auth,BackgroundTaskTarget.SelectionBinding selected,
            NativeAppEvidence.Installed installed,String selectionSha,String generation,int display,
            InstalledVerifier verifier,Journal journal)throws Exception{
        need(NativeAppEvidence.id(task)&&auth!=null&&task.equals(auth.taskId)&&selected!=null&&selected.executionTarget()!=null,"same task and Selection required");
        auth.authorization.requireCompletionSelection(selected);BackgroundTaskTarget t=selected.executionTarget();
        need(t.explicitSelection&&!t.webHelper()&&BackgroundTaskTarget.NATIVE_APP.equals(t.route)&&t.nativeGoal!=null
                &&t.effectivePackages.size()==1&&t.effectivePackages.contains(t.packageName),"recognized explicit singleton native route required");
        t.requireOwner(auth.authorization.immutableOwner());
        need(t.nativeGoal.ownerSha256.equals(auth.authorization.instructionSha256)&&t.nativeGoal.packageName.equals(t.packageName),"same immutable native goal required");
        need(NativeAppEvidence.sha(selectionSha)&&NativeAppEvidence.backgroundGeneration(generation)&&display>0&&verifier!=null&&journal!=null,"actual background lease and journal required");
        requireInstalled(t.nativeGoal,installed);
        need(t.profileTarget==null?installed.profileTarget==null:t.profileTarget.same(installed.profileTarget),
                "selected profile and independently verified installation differ");verifier.verify();
        taskId=task;authorization=auth;selection=selected;target=t;goal=t.nativeGoal;this.installed=installed;
        this.selectionSha=selectionSha;this.generation=generation;displayId=display;installedVerifier=verifier;this.journal=journal;
        Map<String,Object> e=base();e.put("installed_app",installed.evidence());e.put("selection_projection_sha256",selectionSha);
        e.put("goal",goal.evidence());e.put("background_generation",generation);e.put("display_id",display);
        e.put("model_actions_required",true);e.put("screenshots_used_as_text",false);e.put("automatic_actions_or_replay",false);
        e.put("query_result_verified",false);journal.write("native-app-binding.json",e);
    }
    /** Copy the existing Controller task deadline and actual lease once. No
     * preview path creates or extends either budget, or changes its owner. */
    void bindOrderPreviewLifetime(BackgroundSession background,long taskDeadline,long now)throws Exception{
        if(!orderPreviewOwner())return;
        live();need(orderPreviewBackground==null&&orderPreviewTaskDeadline<0&&current==null
                &&background!=null&&background.selection==selection&&taskId.equals(background.taskId)
                &&generation.equals(background.generation)&&displayId==background.displayId()
                &&background.selection.independentProfileDisplay&&!background.selection.independentPersonalDisplay
                &&background.profileTarget()!=null&&installed.profileTarget!=null
                &&background.profileTarget().same(installed.profileTarget)
                &&now>=background.createdElapsed&&now<background.expiresElapsed&&now<taskDeadline,
                "one original order-preview task lifetime and managed lease required");
        background.requireActive();orderPreviewBackground=background;orderPreviewTaskDeadline=taskDeadline;
    }
    /** This clock is supplied once by the ordinary Controller. It is used only
     * for new confirmation acceptance; captured timestamps are never restamped. */
    void bindOrderPreviewClock(ElapsedClock clock){
        if(!orderPreviewOwner())return;
        live();need(clock!=null&&orderPreviewClock==null&&orderPreviewBackground!=null&&current==null,
                "one original preview elapsed-clock provider required");
        orderPreviewClock=clock;
    }
    private boolean orderPreviewOwner(){return goal!=null&&NativeAppGoal.PRODUCT_ORDER_PREVIEW.equals(goal.kind)
            &&NativeAppGoal.XIAOMI_PACKAGE.equals(goal.packageName)&&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)
            &&"complete_literal_one_unit_budgeted_order_preview.v1".equals(goal.recognition)
            &&goal.orderPreview!=null&&goal.orderPreview.quantity==1&&"白色".equals(goal.orderPreview.requestedVariant)
            &&installed.profileTarget!=null&&installed.profileTarget.profile.userId==10
            &&installed.profileTarget.profile.serial==10L&&displayId>1;}
    private void requireOrderPreviewLifetime(long now){
        live();need(orderPreviewOwner()&&orderPreviewBackground!=null&&orderPreviewTaskDeadline>0
                &&orderPreviewBackground.selection==selection&&taskId.equals(orderPreviewBackground.taskId)
                &&generation.equals(orderPreviewBackground.generation)&&displayId==orderPreviewBackground.displayId()
                &&orderPreviewBackground.profileTarget().same(installed.profileTarget)
                &&now>=orderPreviewBackground.createdElapsed&&now<orderPreviewTaskDeadline
                &&now<orderPreviewBackground.expiresElapsed,"original order-preview owner or lifetime changed");
        orderPreviewBackground.requireActive();
    }
    /** Connect the ordinary complete owner only after its actual model-selected
     * selector effect and complete fresh observation. This creates no page
     * interpretation, offered input, new clock or completion claim. */
    private void bindOrderPreviewEntry(NativeAppEvidence.Frame frame)throws Exception{
        if(!orderPreviewOwner()||previewPageAfter!=frame)return;
        requireOrderPreviewLifetime(frame.capturedElapsedMs);
        need(orderPreviewProtocol==null&&orderPreviewEntry==null&&orderPreviewOffer==null
                &&previewEntrySpent&&previewOffer!=null&&!previewOffer.scroll()
                &&previewObserved!=null&&previewQueryHistory!=null&&previewOpenHistory!=null
                &&previewAfter==frame&&pending==null&&inFlight==null
                &&frame.profileWindow!=null&&NativeAppEvidence.sameProfileWindow(previewOffer.before.profileWindow,frame.profileWindow)
                &&frame.collectionComplete&&!frame.nodesTruncated&&frame.metadataObserved&&frame.windowType==1,
                "one original ordinary model selector outcome and complete owned page required");
        Map<?,?> navigation=(Map<?,?>)previewObserved.get("model_selector_navigation");
        need(navigation!=null&&Boolean.TRUE.equals(navigation.get("new_complete_observation"))
                &&Boolean.TRUE.equals(navigation.get("selector_click_accepted"))
                &&Boolean.FALSE.equals(navigation.get("sku_panel_semantics_verified"))
                &&Boolean.FALSE.equals(navigation.get("next_action_authorized")),
                "actual selector capture cannot become a SKU semantic or input proof");
        WindowOwnership w=frame.profileWindow;
        Map<String,Object> identity=NativeAppEvidence.map();identity.put("task_id",taskId);
        identity.put("owner_sha256",goal.ownerSha256);identity.put("goal_sha256",goal.contractSha256);
        identity.put("execution_target_sha256",target.targetSha256);identity.put("authorization_sha256",authorization.authorization.sha256);
        identity.put("selection_sha256",selectionSha);identity.put("installed_set_sha256",installed.apkSetSha256);
        identity.put("profile_target_sha256",w.targetSha256);identity.put("user_id",w.userId);
        identity.put("user_serial",w.userSerial);identity.put("full_uid",w.fullUid);
        identity.put("profile_task_id",w.taskId);identity.put("profile_parent_task_id",w.parentTaskId);
        identity.put("profile_task_token_id",w.taskTokenId);identity.put("background_generation",generation);identity.put("display_id",displayId);
        NativeXiaomiOrderPreviewProtocol.Owner owner=new NativeXiaomiOrderPreviewProtocol.Owner(identity,
                goal.productModel,goal.orderPreview.requestedVariant,goal.orderPreview.quantity,goal.orderPreview.capYuan);
        final Map<String,Object> census;final String receipt;
        if(frame.capture!=null){
            need(ObservationCaptureEvidence.NATIVE_AX.equals(frame.captureKind)&&!frame.capture.planningHistory(),
                    "ordinary complete AX required for order preview entry");
            census=frame.capture.sealedNativeAxCensus();receipt=frame.capture.receiptSha256;
        }else{
            need(ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)&&frame.pixelNativeCensus!=null,
                    "original full pixel census required for order preview entry");
            @SuppressWarnings("unchecked") Map<String,Object> raw=(Map<String,Object>)frame.pixelNativeCensus.completeReceipt().get("census");
            census=raw;receipt=frame.pixelNativeCensus.receiptSha256;
        }
        NativeXiaomiOrderPreviewProtocol.Frame captured=new NativeXiaomiOrderPreviewProtocol.Frame(identity,frame.observationId,
                frame.sourceRecordSha,ObservationCaptureEvidence.hash(ObservationCaptureEvidence.canonicalBytes(census)),
                frame.packageName,w.sha256,frame.capturedElapsedMs,frame.windowId,frame.rotation);
        Map<String,Object> history=NativeAppEvidence.map();
        history.put("query_sha256",NativeAppEvidence.fingerprint(previewQueryHistory));
        history.put("card_detail_sha256",NativeAppEvidence.fingerprint(previewOpenHistory));
        history.put("selector_effect_sha256",NativeAppEvidence.fingerprint(previewObserved));
        NativeXiaomiOrderPreviewProtocol next=new NativeXiaomiOrderPreviewProtocol(owner,captured,history,
                orderPreviewTaskDeadline,orderPreviewBackground.expiresElapsed);
        Map<String,Object> record=base();record.put("schema","hepta.native-xiaomi-order-preview-entry.v1");
        record.put("ordinary_complete_owner",true);
        record.put("original_selector_capture_sha256",NativeAppEvidence.fingerprint(previewObserved));
        record.put("original_scope",identity);record.put("query_and_card_history",history);record.put("current_frame",captured.evidence());
        record.put("source_census_receipt_sha256",receipt);record.put("original_task_deadline_elapsed_ms",orderPreviewTaskDeadline);
        record.put("original_lease_deadline_elapsed_ms",orderPreviewBackground.expiresElapsed);
        record.put("sku_page_semantics_verified",false);record.put("next_action_authorized",false);
        record.put("order_submission_authorized",false);record.put("payment_authorized",false);record.put("business_verified",false);
        Map<String,Object> frozen=NativeAppEvidence.immutableMap(record);
        try{journal.write("native-order-preview-entry.json",frozen);requireOrderPreviewLifetime(frame.capturedElapsedMs);}
        catch(Exception failure){next.retire();throw failure;}
        orderPreviewEntry=frozen;orderPreviewProtocol=next;
    }
    private NativeXiaomiOrderPreviewProtocol.Frame orderPreviewFrame(NativeAppEvidence.Frame frame){
        requireFrame(frame);need(orderPreviewProtocol!=null&&frame.profileWindow!=null&&frame.pixelNativeCensus!=null
                &&frame.collectionComplete&&!frame.nodesTruncated&&frame.metadataObserved&&frame.windowType==1,
                "same complete actual preview frame required");
        WindowOwnership w=frame.profileWindow;Map<String,Object> identity=NativeAppEvidence.map();
        identity.put("task_id",frame.taskId);identity.put("owner_sha256",frame.ownerSha);identity.put("goal_sha256",goal.contractSha256);
        identity.put("execution_target_sha256",frame.targetSha);identity.put("authorization_sha256",frame.authorizationSha);
        identity.put("selection_sha256",frame.selectionSha);identity.put("installed_set_sha256",installed.apkSetSha256);
        identity.put("profile_target_sha256",w.targetSha256);identity.put("user_id",w.userId);identity.put("user_serial",w.userSerial);
        identity.put("full_uid",w.fullUid);identity.put("profile_task_id",w.taskId);identity.put("profile_parent_task_id",w.parentTaskId);
        identity.put("profile_task_token_id",w.taskTokenId);identity.put("background_generation",frame.generation);identity.put("display_id",frame.displayId);
        Object census=frame.pixelNativeCensus.completeReceipt().get("census");
        return new NativeXiaomiOrderPreviewProtocol.Frame(identity,frame.observationId,frame.sourceRecordSha,
                ObservationCaptureEvidence.hash(ObservationCaptureEvidence.canonicalBytes(census)),frame.packageName,w.sha256,
                frame.capturedElapsedMs,frame.windowId,frame.rotation);
    }
    private void observeOrderPreviewSku(NativeAppEvidence.Frame frame)throws Exception{
        if(orderPreviewEntry==null||frame!=previewPageAfter||orderPreviewDestination!=null)return;
        need(orderPreviewSku==null&&orderPreviewSkuRefusal==null&&pending==null&&inFlight==null,"SKU source read cannot be repeated");
        try{
            NativeXiaomiSkuPage.Page page=NativeXiaomiSkuPage.inspect(goal,installed,frame,journal.skuImage(frame));
            NativeXiaomiOrderPreviewProtocol.Offer offer=orderPreviewProtocol.inspectCapturedSku(
                    orderPreviewFrame(frame),page,frame.capturedElapsedMs);
            journal.write("native-order-preview-sku-"+frame.observationId+".json",page.evidence());
            requireOrderPreviewLifetime(frame.capturedElapsedMs);orderPreviewSku=page;orderPreviewOffer=offer;
        }catch(Exception refusal){
            orderPreviewSkuRefusal=refusal.getClass().getName()+": "+String.valueOf(refusal.getMessage());
            Map<String,Object> record=base();record.put("schema","hepta.native-xiaomi-sku-reader-refusal.v1");
            record.put("frame",frame.evidence());record.put("reason",orderPreviewSkuRefusal);
            record.put("action_dispatched",false);record.put("completion_verified",false);
            journal.write("native-order-preview-sku-refusal-"+frame.observationId+".json",record);
        }
    }
    private long confirmationNow(NativeAppEvidence.Frame frame){
        need(orderPreviewClock!=null,"original confirmation elapsed clock is not bound");
        long now=orderPreviewClock.now();
        need(frame!=null&&now>=frame.capturedElapsedMs&&now>=orderPreviewConfirmationClock,
                "confirmation elapsed clock precedes original evidence");
        requireOrderPreviewLifetime(now);requireFrame(frame);
        // The live lease/display and complete-frame checks take real time.
        // Acceptance/publication uses the clock after those checks, without
        // restamping the observation or refreshing any original deadline.
        long accepted=orderPreviewClock.now();
        need(accepted>=now&&accepted<orderPreviewTaskDeadline
                &&accepted<orderPreviewBackground.expiresElapsed,
                "confirmation checks crossed the original task or lease deadline");
        need(frame.profileWindow!=null,"current confirmation profile window required");
        frame.profileWindow.requireMatches(installed.profileTarget,generation,displayId,frame.windowId,
                frame.profileWindow.taskId,accepted);
        orderPreviewConfirmationClock=accepted;return accepted;
    }
    /** A task-private counter for new reads after the one returned SKU effect.
     * Recreating a PendingObservation cannot reset it. It has no input method,
     * replacement Offer or deadline of its own. Confirmation reads also spend
     * this budget once the unchanged-SKU continuation has been admitted. */
    private final class OrderPreviewReadOnlyWait {
        final Attempt attempt;
        final long deadline;
        final NativeAppEvidence.Frame first;
        NativeAppEvidence.Frame last;
        Map<String,Object> lastUnchangedSku;
        int additionalReads;
        OrderPreviewReadOnlyWait(Attempt attempt,NativeAppEvidence.Frame first,long deadline){
            this.attempt=attempt;this.first=first;last=first;this.deadline=deadline;
        }
        void requireOriginal(Attempt value){
            need(value==attempt&&pending==attempt&&inFlight==null
                    &&attempt.before.orderPreview==orderPreviewOffer
                    &&deadline==pendingObservationDeadline(attempt),
                    "read-only SKU continuation lost its original spent attempt or deadline");
        }
        void observed(Attempt value,NativeAppEvidence.Frame frame){
            requireOriginal(value);
            need(additionalReads<2&&frame!=last&&!frame.observationId.equals(last.observationId)
                    &&frame.capturedElapsedMs>last.capturedElapsedMs,
                    "at most two distinct new checkout observations under the original attempt");
            additionalReads++;last=frame;
        }
        Map<String,Object> evidence(){
            Map<String,Object> v=NativeAppEvidence.map();
            v.put("schema","hepta.native-xiaomi-original-attempt-read-only-wait.v1");
            v.put("original_model_run_id",attempt.run);v.put("original_observation_id",attempt.before.frame.observationId);
            v.put("original_action_record_sha256",attempt.receipt.get("step_action_record_sha256"));
            v.put("dispatch_finished_elapsed_ms",attempt.finished);v.put("original_transition_deadline_elapsed_ms",deadline);
            v.put("first_unchanged_observation_id",first.observationId);v.put("first_unchanged_source_sha256",first.sourceRecordSha);
            v.put("original_sku_evidence_sha256",NativeAppEvidence.fingerprint(orderPreviewSku.evidence()));
            v.put("last_verified_unchanged_sku",lastUnchangedSku);
            v.put("latest_observation_id",last.observationId);v.put("latest_source_sha256",last.sourceRecordSha);
            v.put("latest_captured_elapsed_ms",last.capturedElapsedMs);v.put("maximum_additional_reads",2);
            v.put("additional_reads_consumed",additionalReads);v.put("action_replayed",false);
            v.put("grants_action_authority",false);v.put("model_requested",false);v.put("business_verified",false);
            return NativeAppEvidence.immutableMap(v);
        }
    }
    /** Read the new original PNG and the complete native SKU again. The
     * existing strict Page comparison is read-only; its deadline parameter is
     * the original after-effect transition interval here, never an input lease. */
    private boolean awaitUnchangedOrderPreviewSku(Attempt a,NativeAppEvidence.Frame frame,Map<String,Object> proof)throws Exception{
        if(orderPreviewSku==null||frame.capture!=null||frame.pixelNativeCensus==null
                ||!orderPreviewSku.frame.screenshotSha.equals(frame.screenshotSha))return false;
        need(a.before.orderPreview.observedSku==orderPreviewSku&&a.before.frame==orderPreviewSku.frame,
                "only the original qualified SKU of this spent offer may wait");
        long bound=pendingObservationDeadline(a),now=confirmationNow(frame);
        need(frame.capturedElapsedMs>a.finished&&now<bound,
                "new SKU observation must follow the original drained effect within its original interval");
        NativeXiaomiSkuPage.Image image=journal.skuImage(frame);
        final NativeXiaomiSkuPage.Page fresh;
        try{
            fresh=NativeXiaomiSkuPage.inspect(goal,installed,frame,image);
            orderPreviewSku.requireFresh(fresh,a.finished,now,bound);
        }catch(IllegalArgumentException|IllegalStateException changed){
            proof.put("unchanged_sku_reader_refusal",changed.getClass().getName()+": "+String.valueOf(changed.getMessage()));
            return false;
        }
        need(confirmationNow(frame)<bound,"read-only SKU checks crossed the original transition interval");
        if(orderPreviewReadOnlyWait==null)orderPreviewReadOnlyWait=new OrderPreviewReadOnlyWait(a,frame,bound);
        orderPreviewReadOnlyWait.requireOriginal(a);
        need(orderPreviewReadOnlyWait.last==frame,"read-only SKU proof belongs to another new observation");
        orderPreviewReadOnlyWait.lastUnchangedSku=fresh.evidence();
        proof.put("unchanged_sku_read",fresh.evidence());proof.put("original_attempt_read_only_wait",orderPreviewReadOnlyWait.evidence());
        proof.put("business_transition_verified",false);proof.put("next_action_authorized",false);
        return orderPreviewReadOnlyWait.additionalReads<2;
    }
    /** Consume successful observations under the already returned SKU Offer.
     * No input, replacement Offer, model retry or new interval is made here. */
    private boolean advanceConfirmation(Attempt a,NativeAppEvidence.Frame frame,Map<String,Object> proof)throws Exception{
        final NativeXiaomiConfirmationPage.Page page;
        try{page=NativeXiaomiConfirmationPage.inspect(goal,installed,frame);}
        catch(RuntimeException unknown){
            orderPreviewConfirmationRefusal=unknown.getClass().getName()+": "+String.valueOf(unknown.getMessage());
            if(orderPreviewProtocol.phase()!=NativeXiaomiOrderPreviewProtocol.Phase.AWAITING_CONFIRMATION){
                invalidate("confirmation_second_read_not_qualified");throw unknown;
            }
            if(awaitUnchangedOrderPreviewSku(a,frame,proof))return false;
            Map<String,Object> destination=orderPreviewProtocol.captureUnverifiedDestination(orderPreviewOffer,orderPreviewFrame(frame),frame.capturedElapsedMs);
            proof.put("observed_checkout_navigation",destination);proof.put("business_transition_verified",false);
            proof.put("confirmation_page_verified",false);proof.put("checkout_total_verified",false);proof.put("next_action_authorized",false);
            proof.put("confirmation_reader_refusal",orderPreviewConfirmationRefusal);
            orderPreviewDestination=frame;orderPreviewDestinationCapture=NativeAppEvidence.immutableMap(proof);return true;
        }
        long bound=orderPreviewProtocol.pendingDeadline(a.before.orderPreview);
        if(orderPreviewConfirmationDeadline<0)orderPreviewConfirmationDeadline=bound;
        need(orderPreviewConfirmationDeadline==bound,"original confirmation transition deadline changed");
        NativeXiaomiOrderPreviewProtocol.Frame original=orderPreviewFrame(frame);
        long accepted=confirmationNow(frame);need(accepted<bound,"confirmation read exceeded original transition interval");
        try{
            orderPreviewProtocol.inspectConfirmation(NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(original,page),accepted);
            orderPreviewConfirmation=page;orderPreviewConfirmationFrame=original;
            proof.put("confirmation_read",page.evidence());proof.put("business_transition_verified",false);
            proof.put("next_action_authorized",false);
            if(orderPreviewProtocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.AWAITING_CONFIRMATION_READ2){
                need(orderPreviewReadOnlyWait==null||orderPreviewReadOnlyWait.additionalReads<2,
                        "read-only continuation exhausted before the required second confirmation read");
                need(orderPreviewConfirmationSeal==null,"first confirmation read cannot replace a sealed transition");return false;
            }
            need(orderPreviewProtocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.CONFIRMATION,
                    "two original confirmation reads did not seal");
            orderPreviewConfirmationSeal=orderPreviewProtocol.confirmationSeal();
            orderPreviewConfirmationSealEvidence=orderPreviewConfirmationSeal.evidence();orderPreviewSealedConfirmation=page;
            proof.put("confirmation_transition_seal",orderPreviewConfirmationSealEvidence);
            proof.put("confirmation_page_verified",true);proof.put("current_displayed_payable_verified",true);
            proof.put("order_submitted",false);proof.put("payment_dispatched",false);return true;
        }catch(RuntimeException refused){invalidate("confirmation_transition_refused");throw refused;}
    }
    /** A complete post-seal read (including the original stale-done reobserve)
     * may retain identical read-only facts. It spends no final recheck/candidate;
     * acceptSuccess alone binds a later read to its exact accepted model done. */
    private void observeFinalConfirmation(NativeAppEvidence.Frame frame){
        if(orderPreviewConfirmationSeal==null||orderPreviewConfirmation!=null&&orderPreviewConfirmation.frame==frame)return;
        need(pending==null&&inFlight==null&&current!=null&&current.resultReady
                &&NativeXiaomiConfirmationPage.READY.equals(current.phase)
                &&orderPreviewConfirmation!=null
                &&!orderPreviewConfirmation.frame.observationId.equals(frame.observationId)
                &&frame.capturedElapsedMs>orderPreviewConfirmation.frame.capturedElapsedMs
                &&!orderPreviewConfirmationCandidateConsumed,
                "new complete read of the same live sealed confirmation required");
        try{
            NativeXiaomiConfirmationPage.Page page=NativeXiaomiConfirmationPage.inspect(goal,installed,frame);
            NativeXiaomiOrderPreviewProtocol.Frame original=orderPreviewFrame(frame);
            need(orderPreviewSealedConfirmation!=null,"original sealed confirmation owner is missing");
            NativeXiaomiOrderPreviewProtocol.Frame sealed=orderPreviewFrame(orderPreviewSealedConfirmation.frame);
            need(sealed.identity.equals(original.identity)&&sealed.window==original.window&&sealed.rotation==original.rotation,
                    "post-seal confirmation owner/window differs from the original seal");
            NativeXiaomiOrderPreviewProtocol.Confirmation value=NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(original,page);
            need(orderPreviewSealedConfirmation!=null&&orderPreviewConfirmationSealEvidence!=null
                    &&value.values().equals(orderPreviewConfirmationSealEvidence.get("confirmation")),
                    "fresh confirmation differs from the original sealed values");
            confirmationNow(frame);orderPreviewConfirmation=page;orderPreviewConfirmationFrame=original;
        }catch(RuntimeException refused){invalidate("confirmation_final_read_not_qualified");throw refused;}
    }
    private NativeAppDomain confirmationDomain(NativeAppEvidence.Frame frame,Map<String,Object> view){
        need(orderPreviewConfirmation!=null&&orderPreviewConfirmation.frame==frame&&orderPreviewConfirmationFrame!=null,
                "same complete confirmation reader Frame required");
        view.put("confirmation_read",orderPreviewConfirmation.evidence());
        view.put("current_confirmation",orderPreviewConfirmation.modelView());
        view.put("order_submission_authorized",false);view.put("payment_authorized",false);view.put("address_input_authorized",false);
        if(orderPreviewConfirmationSeal==null){
            need(pending!=null&&orderPreviewProtocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.AWAITING_CONFIRMATION_READ2,
                    "first confirmation read must retain the same pending navigation");
            view.put("next_goal","确认页首读已保存，仍需在原导航期限内取得第二次独立完整观察；当前不得报告成功或执行任何输入。");
            return new NativeAppDomain(frame,NativeXiaomiConfirmationPage.WAITING,Collections.<String>emptySet(),
                    Collections.<String,String>emptyMap(),Collections.<String,String>emptyMap(),false,view,null,
                    Collections.singletonList("independent_second_confirmation_read_required"));
        }
        need(pending==null&&orderPreviewConfirmationSealEvidence!=null&&orderPreviewSealedConfirmation!=null,
                "the original two-read confirmation seal is incomplete");
        view.put("confirmation_transition_seal_sha256",NativeAppEvidence.fingerprint(orderPreviewConfirmationSealEvidence));
        view.put("next_goal","已核对当前确认订单页的商品、白色、数量1和独立显示的应付总额，收货地址尚未设置。只需结束并说明预览结果；不可填地址、提交订单、支付或承诺设置地址后价格不变。单价合并文本中的两个金额角色未核实，不能把任一金额当已确认单价。");
        return new NativeAppDomain(frame,NativeXiaomiConfirmationPage.READY,Collections.<String>emptySet(),
                Collections.<String,String>emptyMap(),Collections.<String,String>emptyMap(),false,view,
                confirmationResult(orderPreviewConfirmation,null),Collections.<String>emptyList());
    }
    private Map<String,Object> confirmationResult(NativeXiaomiConfirmationPage.Page page,Map<String,Object> candidate){
        need(page!=null&&orderPreviewConfirmationSealEvidence!=null,"sealed confirmation result facts required");
        Map<String,Object> out=resultBase(page.frame,"hepta.native-xiaomi-confirmation-preview-result.v1");
        out.put("confirmation",page.values());out.put("original_confirmation_page",page.evidence());
        out.put("confirmation_transition_seal",orderPreviewConfirmationSealEvidence);
        out.put("final_confirmation_candidate",candidate);out.put("final_confirmation_recheck_verified",candidate!=null);
        out.put("preview_only",true);out.put("current_displayed_payable_verified",true);out.put("unit_amount_inferred",false);
        out.put("shipping_address_set",false);out.put("order_submitted",false);out.put("payment_dispatched",false);
        out.put("amount_after_address_change_verified",false);out.put("inventory_or_fulfilment_verified",false);
        out.put("grants_action_authority",false);
        out.put("display_summary","已停在小米商城“确认订单”页，核对 Xiaomi路由器AX3000T、白色、数量1；当前页面应付人民币"
                +page.payable+"元，运费显示包邮。收货地址尚未设置；未提交订单、未支付，设置地址后的价格和库存未确认。确认页合并价格文本未能区分单价与参考价。");
        return NativeAppEvidence.immutableMap(out);
    }
    /** The old model query remains real. Only its independently verified detail
     * page can enter this separate, one-use fixture phase. */
    boolean manualFixtureDetailReady(String observationId){
        NativeOrderPreviewManual.Owner owner=NativeOrderPreviewManual.recognize(goal);if(owner==null)return false;live();
        if(!"preview_open_sku".equals(owner.purpose)||manualFixture!=null||current==null
                ||!current.frame.observationId.equals(observationId)||inFlight!=null||pending!=null)return false;
        if(current.preview!=null)return false;
        if(previewAfter==current.frame&&previewObserved!=null)return true;
        if(detailScrollReserved)return detailScrollAfter==current.frame&&detailScrollObserved!=null;
        return current.detailScroll==null&&product!=null&&product.quote!=null
                &&"detail_display".equals(product.quote.kind)&&productQueryProof!=null&&productOpenProof!=null
                &&productSemantic!=null&&productSemantic.equals(product.quote.semanticFingerprint);
    }
    boolean cityProbeCaptured(String observationId){
        live();return goal.ctripCityProbeRequested()&&cityProbeSpent&&cityProbeOffer!=null
                &&current!=null&&current.frame==cityProbeAfter&&cityProbeObserved!=null
                &&current.frame.observationId.equals(observationId)&&inFlight==null&&pending==null;
    }
    Map<String,Object> cityProbeCaptureEvidence(String observationId){
        need(cityProbeCaptured(observationId),"only the fresh observed original city-field effect can be archived");
        return cityProbeObserved;
    }
    boolean previewSkuPageCaptured(String observationId){
        live();return current!=null&&previewPageAfter==current.frame&&previewAfter==current.frame
                &&current.frame.observationId.equals(observationId)&&previewObserved!=null
                &&inFlight==null&&pending==null&&previewEntrySpent&&previewOffer!=null&&!previewOffer.scroll();
    }
    Map<String,Object> previewSkuCaptureEvidence(String observationId){
        need(previewSkuPageCaptured(observationId),"only the actual fresh post-selector model chain may be archived");
        return previewObserved;
    }
    ManualFixture beginManualFixture(String observationId,BackgroundSession background,long taskDeadline,long now)throws Exception{
        need(manualFixtureDetailReady(observationId),"one real model-query/detail fixture source required");
        verifyInstalled();need(installed.profileTarget!=null&&background!=null&&background.selection==selection
                &&background.selection.independentProfileDisplay&&background.profileTarget().same(installed.profileTarget)
                &&background.displayId()==displayId&&generation.equals(background.generation)
                &&now>=current.frame.capturedElapsedMs&&now<taskDeadline&&now<background.expiresElapsed,
                "actual current managed-profile lease and original lifetime required");
        manualFixture=new ManualFixture(this,background,NativeOrderPreviewManual.recognize(goal),current.frame,taskDeadline);
        return manualFixture;
    }
    static final class ManualFixture implements AutoCloseable {
        final NativeAppSession session;
        final BackgroundSession background;
        final NativeOrderPreviewManual.Owner owner;
        final NativeAppEvidence.Frame before;
        final long taskDeadline,leaseDeadline;
        private volatile boolean closed;
        private ManualFixture(NativeAppSession session,BackgroundSession background,NativeOrderPreviewManual.Owner owner,
                NativeAppEvidence.Frame before,long taskDeadline){
            this.session=session;this.background=background;this.owner=owner;this.before=before;
            this.taskDeadline=taskDeadline;leaseDeadline=background.expiresElapsed;
        }
        void requireCurrent(long now){
            session.live();
            need(!closed&&session.manualFixture==this&&session.current!=null&&session.current.frame==before
                    &&session.inFlight==null&&session.pending==null&&session.installed.profileTarget!=null
                    &&session.selection==background.selection&&background.selection.taskTarget==session.target
                    &&session.generation.equals(background.generation)&&session.displayId==background.displayId()
                    &&now>=before.capturedElapsedMs&&now<taskDeadline&&now<leaseDeadline,
                    "manual fixture owner, lease or original lifetime ended");
        }
        Map<String,Object> binding(String controllerBuildSha){
            Map<String,Object> out=NativeAppEvidence.map();out.put("task_id",session.taskId);
            out.put("owner_sha256",owner.goal.ownerSha256);out.put("target_sha256",session.target.targetSha256);
            out.put("authorization_sha256",session.authorization.authorization.sha256);out.put("selection_sha256",session.selectionSha);
            out.put("installed_set_sha256",session.installed.apkSetSha256);out.put("goal_sha256",owner.goal.contractSha256);
            out.put("background_generation",session.generation);
            out.putAll(NativeAppEvidence.profileActionIdentity(before.profileWindow));
            out.put("controller_build_identity_sha256",controllerBuildSha);return NativeAppEvidence.immutableMap(out);
        }
        public void close(){closed=true;}
    }

    boolean canBeginVisualSearch(ActionDecision action,String run){
        live();return NativeSearchSession.eligible(this)&&goal.xiaomiVisualNavigationRequested()
                &&current!=null&&"home_search".equals(current.phase)&&!current.resultReady
                &&searchPlanning==null&&inFlight==null&&pending==null&&ordinal==0
                &&searchNavigationAttempt==null&&searchNavigationEffect==null
                &&!productQueryAttempted&&!productModalExitAttempted&&productQueryProof==null&&productOpenProof==null
                &&action!=null&&"click".equals(action.action)&&action.toolChildOrigin==null
                &&NativeAppEvidence.id(run)&&!usedRuns.contains(run)
                &&current.clickIds.contains(action.nodeId)&&current.purposes.size()==1
                &&(NativeActionSnapshotCheck.SEARCH.equals(current.purposes.get(action.nodeId))
                    ||NativeActionSnapshotCheck.SEARCH_ICON.equals(current.purposes.get(action.nodeId)));
    }
    /** The original model click and published pixel source remain in history.
     * Retire only its old executable domain before the fresh semantic C/D path. */
    void bindVisualSearchPlanning(NativeSearchSession session,NativeVisualSearchIntent selected)throws Exception{
        need(session!=null&&session.nativeTask==this&&session.visualSelection==selected
                &&selected!=null&&selected.domain==current&&canBeginVisualSearch(selected.originalAction,selected.modelRunId)
                &&current.frame==selected.frame&&current.frame.sourceRecordSha.equals(observations.get(current.frame.observationId)),
                "one actual unused model selection on the current published HOME required");
        current.requireCurrent(selected.originalAction);requireFrame(selected.frame);
        Map<String,Object> e=base();e.put("schema","hepta.native-search-visual-handoff.v1");e.put("selection",selected.evidence());
        e.put("original_domain_retired",true);e.put("original_observation_retained",true);
        e.put("new_model_requested",false);e.put("action_dispatched",false);e.put("fresh_C_D_required",true);
        journal.write("native-search-visual-handoff.json",e);
        live();need(selected.domain==current&&canBeginVisualSearch(selected.originalAction,selected.modelRunId),
                "visual source superseded during handoff journal");
        searchPlanning=session;current=null;product=null;acceptedClaim=null;
    }
    void bindSearchPlanning(NativeSearchSession session){
        live();need(session!=null&&session.nativeTask==this&&searchPlanning==null&&current==null&&observations.isEmpty()
                &&inFlight==null&&pending==null&&ordinal==0&&NativeSearchSession.eligible(this),"one explicit initial native search planning Session required");
        searchPlanning=session;
    }
    void requireSearchPlanningCurrent(NativeSearchSession session){
        live();need(session!=null&&searchPlanning==session&&session.nativeTask==this&&session.authorization==authorization
                &&session.selection==selection&&session.goal==goal,"actual native search Session differs");
    }
    void requireInitialImageModalPrelude(NativeSearchSession session){
        requireSearchPlanningCurrent(session);need(current==null&&observations.isEmpty()&&inFlight==null&&pending==null
                &&ordinal==0&&!productModalExitAttempted&&!productQueryAttempted&&productQueryProof==null&&productOpenProof==null,
                "image-modal prelude must precede every native observation/action/query");
    }
    boolean imageModalBackReady(NativeSearchSession session,ActionDecision action,String run,long now){
        requireSearchPlanningCurrent(session);Attempt a=pending;
        return a!=null&&inFlight==null&&a.action==action&&a.run.equals(run)&&a.before==current&&a.receipt!=null&&a.outcomeJournaled
                &&"back".equals(action.action)&&"dismiss_image_modal_once".equals(a.purpose)&&a.product!=null
                &&NativeXiaomiProductPage.IMAGE_MODAL.equals(a.product.phase)&&productModalExitAttempted
                &&!productQueryAttempted&&productQueryProof==null&&productOpenProof==null
                &&searchNavigationAttempt==null&&searchNavigationEffect==null&&now>=a.finished&&now-a.finished<OBSERVED_TRANSITION_MS;
    }
    long imageModalTransitionDeadline(NativeSearchSession session,ActionDecision action,String run,long now){
        need(imageModalBackReady(session,action,run,now),"same accepted model image-modal Back required");
        return pending.finished+OBSERVED_TRANSITION_MS;
    }
    void observeSearchHomeAfterImageModal(NativeSearchSession session,NativeSearchPlanning planning,long now){
        requireSearchPlanningCurrent(session);Attempt a=pending;
        need(a!=null&&imageModalBackReady(session,a.action,a.run,now)&&planning!=null
                &&NativeSearchPlanning.equal(session.binding(),planning.binding)&&planning.publication!=null
                &&planning.timing.aReadStarted>=a.finished&&planning.capturedElapsed>=a.finished
                &&planning.capturedElapsed-a.finished<=OBSERVED_TRANSITION_MS,
                "new complete owned home-search planning must follow the one accepted Back");
        Map<String,Object> e=base();e.put("schema","hepta.native-search-image-modal-home.v1");e.put("attempt",a.evidence());
        e.put("fresh_home_planning",planning.evidence());e.put("navigation_only",true);e.put("actual_return_destination","home_search");
        e.put("ordinary_frame_created",false);e.put("query_or_result_proof_created",false);e.put("business_transition_verified",false);
        try{journal.write("native-search-image-modal-home.json",e);}catch(Exception failed){throw new IllegalStateException("image-modal home receipt unavailable",failed);}
        transitions.add(NativeAppEvidence.immutableMap(e));pending=null;current=null;product=null;acceptedClaim=null;
    }
    void reserveSearchNavigation(NativeSearchSession session,NativeSearchSession.Attempt attempt)throws Exception{
        requireSearchPlanningCurrent(session);need(current==null&&inFlight==null&&pending==null
                &&searchNavigationEffect==null&&attempt!=null&&attempt.session==session
                &&(searchNavigationAttempt==null||searchNavigationReleased&&session.freshOfferFor(searchNavigationAttempt,attempt.offer))
                &&usedRuns.add(attempt.modelRunId)&&++ordinal<=MAX_ACTIONS,"one new model search navigation attempt required");
        searchNavigationAttempt=attempt;searchNavigationReleased=false;searchNavigationOrdinal++;
        Map<String,Object> e=base();e.put("schema","hepta.native-search-reservation.v1");e.put("attempt",attempt.evidence());
        e.put("model_issued",true);e.put("automatic_replay",false);e.put("navigation_only",true);e.put("query_or_price_verified",false);
        journal.write(searchNavigationOrdinal==1?"native-search-navigation-attempt.json":
                String.format(java.util.Locale.ROOT,"native-search-navigation-attempt-%02d.json",searchNavigationOrdinal),e);
    }

    void requireSearchModelPlanning(NativeSearchSession session,NativeSearchSession.Offer offer){
        requireSearchPlanningCurrent(session);need(current==null&&inFlight==null&&pending==null&&searchNavigationEffect==null
                &&offer!=null&&offer.session==session&&(searchNavigationAttempt==null
                ||searchNavigationReleased&&session.freshOfferFor(searchNavigationAttempt,offer)),
                "current first or explicitly released fresh search Offer required before the model");
    }
    void recordSearchNavigationNoEffect(NativeSearchSession session,NativeSearchSession.Attempt attempt,String receiptSha,
            HeptaAccessibilityService.NativeSearchNoEffectReplanProof proof,long now)throws Exception{
        requireSearchPlanningCurrent(session);need(searchNavigationAttempt==attempt&&attempt!=null&&attempt.session==session
                &&searchNavigationOrdinal==1&&!searchNavigationReleased&&searchNoEffectReceiptSha==null
                &&searchNavigationEffect==null&&current==null&&inFlight==null&&pending==null
                &&NativeAppEvidence.sha(receiptSha)&&proof!=null,"one original no-effect search reservation required");
        proof.requireOriginal(session,attempt,now,false);attempt.requireUnclaimedForRetirement(now);
        Map<String,Object> e=base();e.put("schema","hepta.native-search-no-effect-retirement.v1");
        e.put("attempt",attempt.evidence());e.put("failed_action_receipt_sha256",receiptSha);e.put("no_effect_proof",proof.evidence());
        e.put("recorded_elapsed_ms",now);e.put("old_model_run_remains_consumed",true);e.put("action_ordinal_preserved",ordinal);
        e.put("fresh_planning_and_new_model_required",true);e.put("automatic_redispatch",false);e.put("business_verified",false);
        journal.write("native-search-no-effect-retirement-01.json",e);
        searchNoEffectReceiptSha=receiptSha;searchNavigationReleased=true;
    }
    void requireSearchNoEffectRecorded(NativeSearchSession session,NativeSearchSession.Attempt attempt,String receiptSha){
        requireSearchPlanningCurrent(session);need(attempt!=null&&searchNavigationAttempt==attempt&&searchNavigationReleased
                &&searchNavigationOrdinal==1&&receiptSha!=null&&receiptSha.equals(searchNoEffectReceiptSha)
                &&searchNavigationEffect==null&&current==null&&inFlight==null&&pending==null,
                "durable old search outcome and unchanged reservation required");
    }

    void recordSearchNavigationEffect(NativeSearchSession session,NativeSearchSession.Attempt attempt,String receiptSha,
            Map<String,Object> execution,long at,boolean wideEntry)throws Exception{
        requireSearchPlanningCurrent(session);need(searchNavigationAttempt==attempt&&attempt!=null&&attempt.session==session
                &&searchNavigationEffect==null&&current==null&&NativeAppEvidence.sha(receiptSha)&&execution!=null
                &&at>=attempt.startedElapsed&&at<attempt.deadlineElapsed,"same first typed navigation effect required");
        Map<String,Object> e=base();e.put("schema","hepta.native-search-navigation-effect.v1");e.put("attempt",attempt.evidence());
        e.put("action_receipt_sha256",receiptSha);e.put("action_execution",execution);e.put("recorded_elapsed_ms",at);
        e.put("navigation_only",true);e.put("fresh_search_input_still_required",true);e.put("query_or_price_verified",false);
        Map<String,Object> sealed=NativeAppEvidence.immutableMap(e);journal.write("native-search-navigation-effect.json",sealed);
        searchNavigationEffect=sealed;searchNavigationEffectElapsed=at;searchUsedWideEntry=wideEntry;
    }
    private void observeSearchNavigation(NativeAppEvidence.Frame frame)throws Exception{
        if(searchPlanning==null||searchNavigationObserved||typedSearchLoginObserved!=null)return;
        if(searchPlanning.allowsImageModalObservation()){
            need(searchNavigationAttempt==null&&searchNavigationEffect==null&&pending==null&&inFlight==null
                    &&product!=null&&NativeXiaomiProductPage.IMAGE_MODAL.equals(product.phase)
                    &&!productQueryAttempted&&productQueryProof==null&&productOpenProof==null,
                    "fresh ordinary image-modal provider required before model navigation");
            return;
        }
        need(searchNavigationAttempt!=null&&searchNavigationEffect!=null&&current==null&&inFlight==null&&pending==null
                &&frame.capturedElapsedMs>=searchNavigationEffectElapsed,"fresh observed input must follow the actual typed navigation effect");

        if(product!=null&&NativeXiaomiProductPage.LOGIN.equals(product.phase)&&product.quote==null
                &&product.missing.equals(java.util.Collections.singletonList("native_login_page_observed"))
                &&product.clickIds.size()==1&&product.purposes.containsValue(NativeXiaomiProductPage.LOGIN_EXIT)
                &&product.editValues.isEmpty()){
            Map<String,Object> login=base();login.put("schema","hepta.native-search-login-observed.v1");
            login.put("attempted_wide_search",searchUsedWideEntry);login.put("phase",product.phase);login.put("effect",searchNavigationEffect);login.put("fresh_frame",frame.evidence());
            login.put("provider",product.evidence());login.put("fresh_search_contract_observed",false);
            login.put("query_or_price_verified",false);login.put("business_transition_verified",false);
            Map<String,Object> sealed=NativeAppEvidence.immutableMap(login);
            journal.write("native-search-login-observed.json",sealed);transitions.add(sealed);typedSearchLoginObserved=sealed;
            return;
        }
        need(productSearchInput(),
                "typed navigation did not produce a fresh actual native search-input contract");
        Map<String,Object> e=base();e.put("schema","hepta.native-search-navigation-observed.v1");e.put("effect",searchNavigationEffect);
        e.put("fresh_frame",frame.evidence());e.put("provider",product.evidence());e.put("navigation_only",true);
        e.put("fresh_search_contract_phase",product.phase);e.put("query_or_result_proof_created",false);e.put("business_transition_verified",false);
        Map<String,Object> sealed=NativeAppEvidence.immutableMap(e);journal.write("native-search-navigation-observed.json",sealed);
        transitions.add(sealed);searchNavigationObserved=true;
    }
    private boolean productSearchInput(){
        return product!=null&&product.quote==null&&product.missing.isEmpty()
                &&java.util.Arrays.asList("search_input","search_submit","search_suggestion").contains(product.phase);
    }
    void requireSearchNavigationObserved(NativeSearchSession session,NativeAppEvidence.Frame frame){
        requireSearchPlanningCurrent(session);need((searchNavigationObserved||typedSearchLoginObserved!=null&&NativeXiaomiProductPage.LOGIN.equals(current==null?null:current.phase))&&searchNavigationEffect!=null&&current!=null
                &&frame!=null&&current.frame.sameSource(frame),"actual same Session search-input handoff not verified");
    }
    private static void requireInstalled(NativeAppGoal goal,NativeAppEvidence.Installed value){
        need(value!=null&&goal.packageName.equals(value.packageName)&&value.apkHashes.size()==1,"complete admitted native APK identity required");
        if(goal.orderPreview!=null)need(value.profileTarget!=null,"order preparation requires the selected managed-profile application");
        if(goal.ctripCityProbeRequested())NativeCtripCityProbe.requireInstallation(goal,value);
        if(NativeCtripFlightPage.observationSupported(goal))need(value.versionCode==NativeCtripFlightPage.VERSION_CODE
                &&NativeCtripFlightPage.BASE_APK_SHA256.equals(value.apkHashes.get("base")),"Ctrip provider APK/version differs");
        else if(goal.readsXiaomiProduct()&&NativeAppGoal.XIAOMI_PACKAGE.equals(goal.packageName))
            need(value.versionCode==20261010L&&"95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373".equals(value.apkHashes.get("base")),"Xiaomi provider APK/version differs");
        else throw new IllegalArgumentException("native App provider not implemented for this immutable goal");
    }
    private void live(){need(!retired&&!invalid,"native task retired or invalid: "+invalidReason);authorization.ready();
        authorization.authorization.requireCompletionSelection(selection);need(selection.executionTarget()==target&&target.nativeGoal==goal,"native Selection object changed");
        need(target.profileTarget==null?installed.profileTarget==null:target.profileTarget.same(installed.profileTarget),
                "native profile Selection changed");}
    void verifyInstalled()throws Exception{installedVerifier.verify();}
    NativeAppDomain domain(){live();need(current!=null,"current native observation missing");return current;}
    NativeAppDomain domainFor(NotesCompletionEvidence.Frame frame){NativeAppDomain d=domain();
        need(frame!=null&&d.frame.observationId.equals(frame.observationId)&&d.frame.completionFrameSha.equals(TaskCompletionGate.webFrameSha(frame)),"native action domain is not the current actual frame");return d;}
    private void requireFrame(NativeAppEvidence.Frame f){need(f!=null&&taskId.equals(f.taskId)&&goal.ownerSha256.equals(f.ownerSha)
                &&target.targetSha256.equals(f.targetSha)&&authorization.authorization.sha256.equals(f.authorizationSha)
                &&selectionSha.equals(f.selectionSha)&&goal.packageName.equals(f.packageName)&&generation.equals(f.generation)
                &&displayId==f.displayId,"native observation task/owner/target/authorization/lease differs");
        if(f.capture!=null){
            Map<String,Object> bound=NativeAppEvidence.map();bound.put("native_goal_sha256",goal.contractSha256);
            f.capture.requireBinding(bound);
            if(f.capture.homeHistory()){
                need(NativeCtripFlightPage.observationSupported(goal)&&installed.profileTarget!=null,
                        "historical HOME requires the supported installed Ctrip profile");
                f.capture.requireHomeHistoryInstallation(installed.apkSetSha256);
            }
            if(f.capture.formHistory())need(NativeCtripFlightPage.observationSupported(goal)&&installed.profileTarget!=null,
                    "historical form requires the supported installed Ctrip profile");
            if(f.capture.inputHistory())need(goal.readsXiaomiProduct()&&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)
                    &&installed.profileTarget!=null,"historical empty input requires the supported installed Xiaomi profile");
        }
        if(f.pixelNativeCensus!=null){
            Map<?,?> receipt=f.pixelNativeCensus.completeReceipt(),bound=(Map<?,?>)receipt.get("binding");
            need((goal.xiaomiVisualNavigationRequested()||goal.ctripCityProbeRequested())&&goal.contractSha256.equals(bound.get("native_goal_sha256"))
                    &&installed.apkSetSha256.equals(receipt.get("installed_set_sha256")),
                    "pixel product companion must retain this original goal and actual installation");
        }
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,f.profileWindow);
        if(f.profileWindow!=null)f.profileWindow.requireMatches(installed.profileTarget,generation,displayId,f.windowId,
                f.profileWindow.taskId,f.capturedElapsedMs);
    }

    /** Called only after the corresponding full PhoneObservation bytes have
     * been written create-only. A later frame never replaces an earlier one. */
    void observed(NativeAppEvidence.Frame frame)throws Exception{
        live();requireFrame(frame);verifyInstalled();
        if(reservationReobserveId!=null)need(!reservationReobserveId.equals(frame.observationId)&&frame.capturedElapsedMs>=reservationReobserveAfter,
                "drained stale outcome requires a newly captured observation");
        String old=observations.get(frame.observationId);
        if(old!=null){need(old.equals(frame.sourceRecordSha)&&current!=null&&current.frame.sameSource(frame),"observation ID reused or old frame replayed");return;}
        need(inFlight==null,"native observation cannot advance before its action outcome");
        need(++observationOrdinal<=MAX_OBSERVATIONS,"native observation budget exhausted");
        if(current!=null)need(frame.capturedElapsedMs>=current.frame.capturedElapsedMs,"native observation clock moved backwards");
        observations.put(frame.observationId,frame.sourceRecordSha);acceptedClaim=null;
        flight=NativeCtripFlightPage.observationSupported(goal)?NativeCtripFlightPage.inspect(goal,frame):null;
        if(frame.capture!=null&&frame.capture.homeHistory())need(flight!=null&&NativeCtripFlightPage.HOME.equals(flight.phase),
                "historical HOME cannot become a form, calendar, result or business evidence");
        if(frame.capture!=null&&frame.capture.formHistory())need(flight!=null&&NativeCtripFlightPage.FORM.equals(flight.phase),
                "historical form cannot become results, calendar, login or business evidence");
        product=NativeAppGoal.XIAOMI_PACKAGE.equals(goal.packageName)?NativeXiaomiProductPage.inspect(goal,frame):null;
        if(frame.capture!=null&&frame.capture.inputHistory())need(product!=null&&"search_input".equals(product.phase)
                &&product.quote==null,"historical empty input cannot become results, login, submit or business evidence");
        observeSearchNavigation(frame);
        if(product!=null&&NativeXiaomiProductPage.HOME_LOADING.equals(product.phase)&&productHomeLoadingSince<0)
            productHomeLoadingSince=frame.capturedElapsedMs;
        boolean confirmationTransitionRead=pending!=null&&pending.before.orderPreview!=null;
        if(pending!=null)try{advancePending(frame);}catch(Exception refused){
            if(confirmationTransitionRead)invalidate("original_checkout_observation_refused");
            throw refused;
        }
        observeFinalConfirmation(frame);
        bindOrderPreviewEntry(frame);
        observeOrderPreviewSku(frame);
        if(detailScrollReserved&&pending==null&&detailScrollAfter==null)
            need(invalid,"spent detail-scroll attempt requires its original fresh-observation chain");
        current=buildDomain(frame);
        Map<String,Object> e=base();e.put("frame",frame.evidence());e.put("provider",flight!=null?flight.evidence():product.evidence());
        e.put("domain",current.evidence());e.put("progress",progress());
        try{
            journal.write(String.format(java.util.Locale.ROOT,"native-app-page-%04d.json",observationOrdinal),e);
            if(confirmationTransitionRead&&orderPreviewConfirmation!=null&&orderPreviewConfirmation.frame==frame)
                need(confirmationNow(frame)<orderPreviewConfirmationDeadline,
                        "confirmation evidence publication exceeded original transition interval");
            if(confirmationTransitionRead&&orderPreviewReadOnlyWait!=null)
                need(confirmationNow(frame)<orderPreviewReadOnlyWait.deadline,
                        "read-only continuation publication exceeded its original transition interval");
        }catch(Exception failed){
            if(orderPreviewConfirmation!=null||orderPreviewConfirmationSeal!=null||orderPreviewReadOnlyWait!=null)invalidate("confirmation_observation_not_durably_accepted");
            throw failed;
        }
        reservationReobserveId=null;reservationReobserveAfter=0;
    }
    private NativeAppDomain cityProbeDomain(NativeAppEvidence.Frame frame){
        if(!goal.ctripCityProbeRequested())return null;
        NativeCtripCityProbe.requireInstallation(goal,installed);
        Set<String> clicks=new TreeSet<String>();Map<String,String> edits=new TreeMap<String,String>(),purposes=new TreeMap<String,String>();
        Map<String,Object> view=NativeAppEvidence.map();List<String> missing=new ArrayList<String>();
        String phase=flight.phase;
        view.put("diagnostic_purpose",goal.ctripCityProbePurpose());view.put("maximum_city_field_attempts",1);
        view.put("city_field_attempt_spent",cityProbeSpent);view.put("city_name_input_authorized",false);
        view.put("query_authorized",false);view.put("booking_or_payment_authorized",false);
        view.put("business_verified",false);
        if(cityProbeAfter!=null){
            need(frame==cityProbeAfter&&cityProbeObserved!=null&&cityProbeSpent,
                    "the original post-click city diagnostic capture cannot be replaced");
            phase=NativeCtripCityProbe.CAPTURE_PHASE;view.put("post_click_capture",cityProbeObserved);
            view.put("next_goal","已保存一次城市字段点击后的完整页面原件；城市选择器语义与城市选定尚未核实。只能结束 partial 或 failure，不能再输入、查询或点击。");
            missing.add("city_picker_semantics_and_city_selection_unverified");
        }else if(cityProbeSpent){
            need(pending!=null,"spent city diagnostic has no verified effect/observation continuation");
            missing.add("waiting_for_original_city_field_post_click_observation");
        }else if(!frame.metadataObserved||frame.windowType!=1||!frame.collectionComplete||frame.nodesTruncated){
            cityProbeOffer=null;missing.add("complete_actual_native_application_frame_required");
        }else if(pending!=null){
            cityProbeOffer=null;missing.add("waiting_for_actual_post_action_page");
        }else if(NativeCtripFlightPage.HOME.equals(phase)){
            cityProbeOffer=null;grant(clicks,purposes,flight.homeFlight,NativeActionSnapshotCheck.OPEN);
            view.put("next_goal","由本次手机模型选择当前实际机票入口，再读取完整表单；当前只准备打开城市选择页，不查询机票。");
        }else if(NativeCtripFlightPage.PROMOTION.equals(phase)){
            cityProbeOffer=null;
            if(mayCloseFlightPromotion())grant(clicks,purposes,NativeCtripFlightPage.promotionClose(frame),NativeCtripFlightPage.CLOSE_PROMOTION);
            else missing.add("native_ctrip_startup_promotion_close_unavailable");
            view.put("next_goal","可由本次模型关闭当前唯一且已核实的启动广告，再观察机票入口；不能把关闭广告当作城市页已打开。");
        }else if(NativeCtripFlightPage.FORM.equals(phase)){
            cityProbeOffer=NativeCtripCityProbe.offer(goal,installed,flight);
            need(cityProbeOffer!=null,"complete actual city-field offer missing");
            grant(clicks,purposes,cityProbeOffer.node,cityProbeOffer.purpose);
            view.put("original_city_field_offer",cityProbeOffer.evidence());
            view.put("next_goal","只由本次模型点击本任务明确的城市字段一次。之后仅保存新页面并停止；不能输入城市、选择城市、改日期、查询机票、预订或支付。");
        }else{
            cityProbeOffer=null;missing.add(flight.missing==null?"city_diagnostic_form_not_observed":flight.missing);
            view.put("next_goal","当前页面没有本次诊断所需的完整机票表单；结束 partial 或 failure 并说明实际阻碍，不能猜测城市控件。");
        }
        return new NativeAppDomain(frame,phase,clicks,edits,purposes,false,view,null,missing);
    }
    private NativeAppDomain buildDomain(NativeAppEvidence.Frame frame){
        NativeAppDomain cityDomain=cityProbeDomain(frame);if(cityDomain!=null)return cityDomain;
        Set<String> clicks=new TreeSet<String>();Map<String,String> edits=new TreeMap<String,String>(),purposes=new TreeMap<String,String>();
        Map<String,Object> view=NativeAppEvidence.map(),result=null;List<String> missing=new ArrayList<String>();boolean back=false;
        String phase=flight!=null?flight.phase:product.phase;
        NativeAppDomain previewDomain=previewDomain(frame);
        if(previewDomain!=null)return previewDomain;
        if(!frame.metadataObserved||frame.windowType!=1||!frame.collectionComplete||frame.nodesTruncated){missing.add("complete_actual_native_application_frame_required");}
        else if(flight!=null&&flightLoginReturnedToForm){
            // This is a proved navigation destination, never a flight-result proof.
            // The one login exit has been spent; do not query or enter login again.
            view.put("login_returned_to_form_without_target_result",true);
            if(NativeCtripFlightPage.FORM.equals(phase)&&lastQueryProof!=null
                    &&goal.departureDate.equals(lastQueryDate)&&lastQueryProof.get("displayed_calendar_minimum")!=null)
                view.put("historical_calendar_minimum",lastQueryProof.get("displayed_calendar_minimum"));
            view.put("actual_return_destination",NativeCtripFlightPage.FORM);
            view.put("query_or_result_proof_created",false);
            view.put("credentials_or_agreement_actions_available",false);
            view.put("next_goal","本任务实际查询后出现登录页面；唯一一次返回已观察到机票表单，尚未取得目标日期的完整航班结果。只能结束 failure 或 partial 并说明本次未完成；不能再次查询、登录、返回、等待或声称查票成功。");
            missing.add("native_ctrip_login_returned_to_form_without_target_result");
        }
        else if(NativeCtripFlightPage.FIRST_LAUNCH_PRIVACY.equals(phase)){
            boolean queryAttempted=!queryAttempts.isEmpty()||lastQueryProof!=null;
            view.put("observed_first_launch_privacy",true);view.put("initialization_required",true);
            view.put("flight_query_attempted",queryAttempted);view.put("credentials_or_agreement_actions_available",false);
            view.put("next_goal",queryAttempted
                    ?"当前显示携程首次启动指引，尚未取得可核验的机票结果。结束 partial 或 failure，如实报告初始化阻碍。"
                    :"携程首次启动指引尚未完成，未执行机票查询。结束 partial 或 failure，如实报告初始化阻碍。");
            missing.add(flight.missing);
        }
        else if(NativeCtripFlightPage.LOGIN_REQUIRED.equals(phase)){
            NativeAppEvidence.Node loginReturn=NativeCtripFlightPage.loginReturnControl(flight);
            boolean mayReturn=pending==null&&!flightLoginExitAttempted&&loginReturn!=null
                    &&calendarYearProof!=null&&lastQueryProof!=null&&lastQueryDate!=null&&queryAttempts.contains(lastQueryDate);
            view.put("observed_login_page",true);view.put("requires_user_handling",!mayReturn);
            view.put("login_exit_attempted",flightLoginExitAttempted);
            view.put("credentials_or_agreement_actions_available",false);
            view.put("public_browsing_requires_login_verified",false);
            if(mayReturn){
                grant(clicks,purposes,loginReturn,NativeCtripFlightPage.LOGIN_EXIT);
                view.put("login_return_control",loginReturn.fact("description"));
                view.put("last_explicit_query_date",lastQueryDate.toString());
                view.put("next_goal","本任务已在携程实际执行查询并观察到对应日期结果页，当前为登录页面。可由本次模型选择当前明确的返回控件一次，再观察实际结果，或如实结束 failure。不能登录、输入账号、接受协议、注册或选择其他登录方式；返回本身不代表查询完成。");
                missing.add("native_ctrip_login_bounded_return_available");
            }else{
                view.put("next_goal","当前携程登录页面没有可用的一次返回权限；尚未取得可核验的机票结果。结束 partial 或 failure，如实报告当前阻碍，不能声称公开浏览必定要求登录。");
                missing.add(flight.missing);
            }
        }
        else if(NativeXiaomiProductPage.HOME_LOADING.equals(phase)){
            view.putAll(product.modelView());
            long elapsed=frame.capturedElapsedMs-productHomeLoadingSince;
            boolean waiting=productHomeLoadingSince>=0&&elapsed>=0&&elapsed<PRODUCT_HOME_LOADING_MS
                    &&productHomeLoadingWaits<MAX_PRODUCT_HOME_LOADING_WAITS;
            if(!waiting)phase=NativeXiaomiProductPage.HOME_LOADING_EXHAUSTED;
            view.put("loading_wait_only",waiting);view.put("loading_wait_attempts",productHomeLoadingWaits);
            view.put("loading_max_wait_attempts",MAX_PRODUCT_HOME_LOADING_WAITS);
            view.put("loading_observation_budget_ms",PRODUCT_HOME_LOADING_MS);
            view.put("loading_remaining_observed_ms",Math.max(0L,PRODUCT_HOME_LOADING_MS-elapsed));
            view.put("next_goal",waiting?"首页仅有导航栏，内容尚未就绪；由模型调用 wait，再读取新的实际页面。"
                    :"首页内容等待预算已耗尽；根据当前未就绪证据结束 failure，不能声称查询成功。");
            missing.add(waiting?"native_home_content_loading":"native_home_loading_budget_exhausted");
        }
        else if(productWideSearchReturnedHome&&!NativeXiaomiProductPage.LOGIN.equals(phase)){
            boolean home="home_search".equals(product.phase);
            phase=NativeXiaomiProductPage.LOGIN_BLOCKED;
            view.put("observed_login_page",false);view.put("returned_to_home_after_wide_search",home);
            view.put("current_provider_phase",product.phase);view.put("credentials_or_agreement_actions_available",false);
            if(home){
                view.put("actual_return_destination","home_search");
                view.put("next_goal","从小米账号登录页返回了已尝试的搜索首页，当前没有商品搜索框。结束查询并报告这次遇到的登录页面。");
                missing.add("native_login_returned_to_home_after_wide_search");
            }else{
                view.put("next_goal","登录返回以后应用页面已改变。当前页面没有已核实的商品结果；结束本次查询。");
                missing.add("native_login_return_destination_changed");
            }
        }
        else if(NativeXiaomiProductPage.LOGIN.equals(phase)){
            view.put("observed_login_page",true);view.put("login_exit_reserved",productLoginExitReserved);
            view.put("credentials_or_agreement_actions_available",false);
            view.put("public_browsing_requires_login_verified",false);
            if(productLoginExitReserved){
                phase=NativeXiaomiProductPage.LOGIN_BLOCKED;
                view.put("next_goal","返回请求的一次操作预算已占用，当前仍为或再次进入小米账号登录页面；结束 failure，说明查询尚未完成、需要用户处理当前登录页面，不能声称公开浏览必定要求登录。");
                missing.add("native_login_after_reserved_exit_requires_user");
            }else if(pending==null){
                for(String id:product.clickIds)grant(clicks,purposes,frame.byId.get(id),NativeXiaomiProductPage.LOGIN_EXIT);
                view.put("next_goal","当前完整页面为小米账号登录；可由本次模型选择当前明确的返回控件一次，再读取实际页面，或结束 failure。不能输入账号、接受协议或使用其他登录方式。");
                missing.add("native_login_page_observed");
            }else{
                phase=NativeXiaomiProductPage.LOGIN_BLOCKED;
                view.put("next_goal","当前登录页面的前序操作尚未确认；结束 failure，说明查询未完成，需要用户处理当前页面。");
                missing.add("native_login_with_unresolved_transition");
            }
        }
        else if(pending!=null){missing.add("waiting_for_actual_post_action_page");view.put("pending_purpose",pending.purpose);}
        else if(flight!=null){
            view.put("from",goal.fromCity);view.put("to",goal.toCity);view.put("requested_departure_date",goal.departureDate.toString());
            view.put("adults",goal.adults);view.put("calendar_year_proved",calendarYearProof!=null);
            view.put("last_explicit_query_date",lastQueryDate==null?null:lastQueryDate.toString());
            if(NativeCtripFlightPage.PROMOTION.equals(phase)){
                if(mayCloseFlightPromotion()){
                    grant(clicks,purposes,NativeCtripFlightPage.promotionClose(frame),NativeCtripFlightPage.CLOSE_PROMOTION);
                    view.put("next_goal","携程启动广告遮住了机票入口。可点击当前唯一的关闭广告控件，再读取实际页面继续查机票。关闭本身不会产生查询结果。");
                }else missing.add("native_ctrip_startup_promotion_close_unavailable");
            }else if(NativeCtripFlightPage.HOME.equals(phase))grant(clicks,purposes,flight.homeFlight,"open_flight_form");
            else if(NativeCtripFlightPage.FORM.equals(phase)){
                view.put("observed_form_date",flight.form.date.text);view.put("observed_passengers","1成人/0儿童/0婴儿");
                if(calendarYearProof==null){grant(clicks,purposes,flight.form.date,"inspect_departure_year");missing.add("actual_calendar_year_round_trip_missing");}
                else if(confirmedFormDate!=null&&flight.form.matches(confirmedFormDate)&&queryAttempts.size()<2&&!queryAttempts.contains(confirmedFormDate)){
                    grant(clicks,purposes,flight.form.query,"query_observed_form");view.put("query_date",confirmedFormDate.toString());
                    view.put("exploratory_non_target_query",!goal.departureDate.equals(confirmedFormDate));
                }else missing.add("new_proved_form_date_or_query_budget_missing");
            }else if(NativeCtripFlightPage.CALENDAR.equals(phase)){
                view.put("calendar_month_headers",flight.calendarMonths);back=true;purposes.put("back","return_from_calendar");
                view.put("next_goal",calendarInspection!=null&&calendarProposedDate!=null
                        ?"已观察本次日期控件打开的日历年月标题；当前未暴露可选择的日期节点。由模型选择现有 back 返回表单以核对日期，不能等待出一个可猜测的日期坐标；尚未选择或证明目标出发日期。"
                        :"当前日历未暴露可选择的日期节点。由模型选择现有 back 返回表单并重新观察；不能猜测日期坐标，也不能把日历标题当作已选择目标日期。");
                missing.add("native_day_cells_unavailable_no_coordinate_permission");
            }else if(NativeCtripFlightPage.OVERLAY.equals(phase)){
                back=true;purposes.put("back","dismiss_research_sheet");missing.add("overlay_blocks_all_underlying_results");
            }else if(NativeCtripFlightPage.RESULTS.equals(phase)){
                LocalDate shown=lastQueryDate==null?null:flight.displayedMonthDay(lastQueryDate);view.put("observed_departure_date",shown==null?null:shown.toString());
                if(lastQueryProof!=null&&goal.departureDate.equals(lastQueryDate)&&goal.departureDate.equals(shown)){
                    if(!flight.quotes.isEmpty()){
                        result=flightResult(frame);List<Map<String,Object>> quotes=new ArrayList<Map<String,Object>>();for(NativeCtripFlightPage.Quote q:flight.quotes){if(quotes.size()==3)break;quotes.add(q.modelView());}
                        view.put("current_displayed_economy_cards",quotes);view.put("additional_visible_admitted_cards",Math.max(0,flight.quotes.size()-quotes.size()));
                        if(result!=null&&result.containsKey("requested_price_comparison"))view.put("verified_displayed_fare_comparison",result.get("requested_price_comparison"));
                    }else{
                        missing.add("native_target_query_waiting_for_complete_cards");
                        view.put("next_goal","本任务已在目标日期表单执行查询，当前结果日期相同，但尚无完整可核验的航班卡片；可 wait 后读取新页面，或如实结束未完成。");
                    }
                }else if(lastQueryProof==null||shown==null){back=true;purposes.put("back","verify_form_after_result_date");missing.add("same_task_explicit_query_missing");}
                else if(goal.departureDate.equals(shown)){back=true;purposes.put("back","verify_form_after_result_date");missing.add("target_date_form_and_explicit_query_required");}
                else{
                    Map<String,LocalDate> dates=flight.resolvedDates(lastQueryDate);String chosen=null;long best=Long.MAX_VALUE;
                    long distance=java.time.temporal.ChronoUnit.DAYS.between(shown,goal.departureDate);
                    for(Map.Entry<String,LocalDate> e:dates.entrySet()){
                        long progress=java.time.temporal.ChronoUnit.DAYS.between(shown,e.getValue());long remaining=Math.abs(java.time.temporal.ChronoUnit.DAYS.between(e.getValue(),goal.departureDate));
                        if(progress!=0&&Long.signum(progress)==Long.signum(distance)&&remaining<Math.abs(distance)&&remaining<best&&!dateAttempts.contains(e.getValue())){chosen=e.getKey();best=remaining;}
                    }
                    if(chosen!=null){grant(clicks,purposes,frame.byId.get(chosen),"navigate_departure_date:"+dates.get(chosen));view.put("actual_date_target",dates.get(chosen).toString());}
                    else missing.add("no_current_native_date_target_toward_owner_date");
                }
                if(result==null&&flight.missing!=null)missing.add(flight.missing);
            }else missing.add(flight.missing==null?"native_flight_page_unrecognized":flight.missing);
        }else if(NativeXiaomiProductPage.OPTIONAL_LOCATION.equals(phase)){
            view.putAll(product.modelView());view.put("product_modal_exit_attempted",productModalExitAttempted);
            view.put("modal_exit_requires_fresh_home",true);view.put("location_enable_action_available",false);
            boolean mayDecline=optionalLocationInstallation()&&!productModalExitAttempted&&!productQueryAttempted
                    &&productQueryProof==null&&productOpenProof==null;
            view.put("decline_action_available",mayDecline);
            if(mayDecline){
                for(String id:product.clickIds)grant(clicks,purposes,frame.byId.get(id),NativeXiaomiProductPage.DECLINE_LOCATION);
                view.put("next_goal","当前完整页面是小米商城的可选定位提示。当前动作域仅允许你选择明确的「暂不开启」控件一次，再读取实际页面；不能选择「开启定位」、授予系统权限或猜坐标。只有新的实际 home_search 页面才能继续查询；本次拒绝提示本身不是查询或价格结果。");
            }else{
                view.put("click_node_ids",Collections.emptyList());view.put("purposes",Collections.emptyMap());
                missing.add("one_pinned_profile_prequery_location_decline_unavailable");
            }
            missing.addAll(product.missing);
        }else if(NativeXiaomiProductPage.IMAGE_MODAL.equals(phase)){
            // This permits one navigation attempt, not an interpretation of the images.
            // The same installed App, task, Selection, lease and current frame remain mandatory.
            view.putAll(product.modelView());view.put("product_modal_exit_attempted",productModalExitAttempted);
            view.put("modal_exit_requires_fresh_home",true);
            if(!productModalExitAttempted&&!productQueryAttempted&&productQueryProof==null&&productOpenProof==null){
                NativeAppEvidence.Node close=NativeXiaomiImageModalClose.candidate(frame);
                if(close!=null){
                    clicks.add(close.id);purposes.put(close.id,NativeXiaomiImageModalClose.PURPOSE);
                    view.put("visual_close_candidate",NativeXiaomiImageModalClose.projection(frame,close));
                    view.put("next_goal","请查看本次真实截图，判断当前提供的独立小图片候选控件是否确实显示关闭 X。只有看清它是关闭 X，才可用候选节点的原始 node_id 和原始空 node_label 选择 click 一次；没有文字标签，不要编造标签。不得点击领券大图、领取按钮、商品或购买区域，不得使用坐标，也不得用 back 代替关闭。若看不清、不是关闭 X 或画面不匹配，请 wait 或如实 done failure/partial。本次关闭只是导航，必须重新观察到真实 home_search 后才能继续查询；不能报告商品、价格或订单完成。");
                }else{
                    back=true;purposes.put("back","dismiss_image_modal_once");
                    view.put("next_goal","当前图片内容未分类，但当前动作域已允许一次 back 导航。由你选择现有 back 一次尝试返回，然后读取新页面；不必先识别图片内容或继续等待，不能猜无标签图片的用途或点击坐标。只有新的实际 home_search 页面才能继续查询；back 派发本身不是查询或价格结果。");
                }
            }else missing.add("one_prequery_modal_exit_attempt_unavailable");
            missing.addAll(product.missing);
        }else{
            view.putAll(product.modelView());
            for(String id:product.clickIds){String purpose=product.purposes.get(id);
                if("open_exact_product".equals(purpose)&&productQueryProof==null)continue;
                if(("submit_exact_suggestion".equals(purpose)||"submit_product_query".equals(purpose))&&productQueryAttempted)continue;
                grant(clicks,purposes,frame.byId.get(id),purpose);
            }
            for(Map.Entry<String,String> e:product.editValues.entrySet()){edits.put(e.getKey(),e.getValue());purposes.put(e.getKey(),product.purposes.get(e.getKey()));}
            if(product.quote!=null&&"detail_display".equals(product.quote.kind)){
                if(productOpenProof!=null&&productSemantic!=null&&productSemantic.equals(product.quote.semanticFingerprint)){
                    if(goal.orderPreview==null)result=productResult(frame);
                    else{
                        NativeXiaomiDetailScroll.Offer disclosure=detailScrollReserved?null:
                                NativeXiaomiDetailScroll.offer(goal,installed,frame,product);
                        if(disclosure!=null){
                            Map<String,Object> detailView=NativeAppEvidence.map();
                            detailView.put("actual_detail_quote",product.quote.modelView());
                            detailView.put("next_goal","本次真实查询和同一商品卡片已进入详情，目标尚未完成。当前“已选”区不可见，但已提供当前完整页面中真实可滚动的 ScrollView。下一步应先由你选择该节点及其已有方向滚动一次，读取新页面后再判断规格入口；不能仅因当前未见“已选”就报告失败。若实际页面或已执行记录显示无法安全继续，请结束 partial/failure 并说明具体阻碍。不能点击加入购物车、立即购买或隐藏节点；滚动不证明已打开规格或已完成订单。");
                            Map<String,String> scrollPurpose=new TreeMap<String,String>();
                            scrollPurpose.put(disclosure.scroll.id,NativeXiaomiDetailScroll.PURPOSE);
                            return new NativeAppDomain(frame,NativeXiaomiDetailScroll.PHASE,Collections.<String>emptySet(),
                                    Collections.<String,String>emptyMap(),scrollPurpose,false,detailView,null,
                                    Collections.singletonList("fresh_post_scroll_detail_capture_required"),disclosure);
                        }
                        Map<String,Object> review=budgetReview(frame);
                        view.put("order_preview_price_review",review);
                        view.put("next_goal",review.get("message"));missing.add("selected_sku_quantity_and_checkout_total_unverified");
                    }
                }
                else{back=true;purposes.put("back","return_to_owned_product_search");missing.add("actual_model_query_and_same_card_detail_navigation_required");}
            }
            if(product.quote!=null&&"search_card".equals(product.quote.kind)&&productQueryProof==null){back=true;purposes.put("back","return_to_owned_product_search");}
            // Provider facts must describe the same current targets as the actual domain.
            view.put("click_node_ids",new ArrayList<String>(clicks));view.put("edit_values",new TreeMap<String,String>(edits));
            view.put("purposes",new TreeMap<String,String>(purposes));
            missing.addAll(product.missing);
        }
        Map<String,Object> recovery=recoverableStaleView(frame,phase,clicks,purposes);
        if(recovery!=null)view.put("recoverable_pre_effect_stale",recovery);
        if(result==null&&missing.isEmpty())missing.add("native_query_action_chain_not_complete");
        return new NativeAppDomain(frame,phase,clicks,edits,purposes,back,view,result,missing);
    }
    private Map<String,Object> previewQueryHistory(){
        return previewQueryHistory!=null?previewQueryHistory:detailScrollReserved?detailScrollQueryHistory:productQueryProof;
    }
    private Map<String,Object> previewCardHistory(){
        return previewOpenHistory!=null?previewOpenHistory:detailScrollReserved?detailScrollOpenHistory:productOpenProof;
    }
    private NativeAppDomain previewDomain(NativeAppEvidence.Frame frame){
        if(!NativeXiaomiDetailScroll.ownerRequested(goal))return null;
        if(previewPageAfter!=null){
            need(previewObserved!=null,"original selector capture required");
            Map<String,Object> view=NativeAppEvidence.map();view.put("model_selector_capture",previewObserved);
            if(orderPreviewEntry!=null){
                need(orderPreviewProtocol!=null&&orderPreviewOwner(),"original ordinary preview entry required");
                view.put("ordinary_order_preview_entry_sha256",NativeAppEvidence.fingerprint(orderPreviewEntry));
                if(orderPreviewConfirmation!=null)return confirmationDomain(frame,view);
                if(orderPreviewDestination!=null){
                    need(frame==orderPreviewDestination&&orderPreviewDestinationCapture!=null&&pending==null,
                            "same actual original checkout-navigation destination required");
                    view.put("order_preview_destination_capture",orderPreviewDestinationCapture);
                    view.put("actual_native_page_classification",product==null?null:product.phase);
                    view.put("next_goal","已保存本次模型从真实规格弹层进入的新页面。当前尚未验证订单确认页的商品行、数量与包含运费优惠的最终总额；结束 partial/failure 并说明实际页面。不得再次点击购买、提交订单、支付或把159元单价当总额。");
                    return new NativeAppDomain(frame,NativeXiaomiPreviewNavigation.CAPTURE_PHASE,Collections.<String>emptySet(),
                            Collections.<String,String>emptyMap(),Collections.<String,String>emptyMap(),false,view,null,
                            Collections.singletonList("actual_confirmation_page_and_checkout_total_unverified"));
                }
                if(pending!=null&&pending.before.orderPreview!=null){
                    need(orderPreviewProtocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.AWAITING_CONFIRMATION
                            &&pending.before.orderPreview==orderPreviewOffer
                            &&(frame.nodes.isEmpty()||orderPreviewReadOnlyWait!=null&&orderPreviewReadOnlyWait.attempt==pending
                                &&orderPreviewReadOnlyWait.last==frame&&orderPreviewReadOnlyWait.additionalReads<2),
                            "only the original empty transition or bounded unchanged SKU read may remain pending");
                    view.put("empty_checkout_transition_observed",frame.nodes.isEmpty());
                    if(orderPreviewReadOnlyWait!=null)view.put("original_attempt_read_only_wait",orderPreviewReadOnlyWait.evidence());
                    view.put("original_transition_deadline_elapsed_ms",pendingObservationDeadline(pending));
                    view.put("model_requested",false);view.put("action_replayed",false);
                    view.put("confirmation_page_verified",false);view.put("next_action_authorized",false);
                    view.put("next_goal","已执行一次进入确认页的导航；当前尚未读取到已核实的确认页，正在原有期限内只读等待新页面。尚未核对订单预览，未提交订单或支付，不会再次点击购买。");
                    return new NativeAppDomain(frame,"product_order_preview_destination_pending",Collections.<String>emptySet(),
                            Collections.<String,String>emptyMap(),Collections.<String,String>emptyMap(),false,view,null,
                            Collections.singletonList("complete_checkout_destination_read_pending"));
                }
                if(orderPreviewSku!=null){
                    need(frame==orderPreviewSku.frame&&orderPreviewOffer!=null&&orderPreviewOffer.observedSku==orderPreviewSku
                            &&orderPreviewOffer.protocol==orderPreviewProtocol,"same actual observed SKU offer required");
                    view.put("current_sku",orderPreviewSku.modelView());
                    view.put("next_goal","本次完整规格弹层已核对AX3000T、白色、数量1及页面单价；它还不是订单确认页或总额。你可选择唯一提供的弹层立即购买按钮，导航一次后读取新页面，或结束 partial/failure。执行前会在同一原动作期限内重新核验选择像素；禁止购物车、以旧换新、提交订单和支付。");
                    return new NativeAppDomain(frame,"product_order_preview_sku",Collections.singleton(orderPreviewSku.checkout.id),
                            Collections.<String,String>emptyMap(),Collections.singletonMap(orderPreviewSku.checkout.id,orderPreviewOffer.purpose),
                            false,view,null,Collections.singletonList("actual_confirmation_page_and_checkout_total_unverified"),null,null,orderPreviewOffer);
                }
                view.put("sku_reader_refusal",orderPreviewSkuRefusal);
            }
            need(frame==previewPageAfter,"unverified selector destination cannot be replaced");
            view.put("next_goal","已保存模型点击当前可见“已选”后的新页面。规格、数量和订单确认页尚无已验证的生产解释，只能结束 partial/failure；不能选择规格、点击购买、提交订单或支付。");
            return new NativeAppDomain(frame,NativeXiaomiPreviewNavigation.CAPTURE_PHASE,Collections.<String>emptySet(),
                    Collections.<String,String>emptyMap(),Collections.<String,String>emptyMap(),false,view,null,
                    Collections.singletonList("sku_variant_quantity_confirmation_unverified"));
        }
        if(previewEntrySpent)return null;
        Map<String,Object> query=previewQueryHistory(),card=previewCardHistory();
        if(query==null||card==null)return null;
        boolean originalDetail=productOpenProof!=null&&productSemantic!=null&&product!=null&&product.quote!=null
                &&"detail_display".equals(product.quote.kind)&&productSemantic.equals(product.quote.semanticFingerprint);
        boolean afterScroll=frame==previewAfter&&previewOffer!=null&&previewOffer.scroll()&&previewObserved!=null
                ||frame==detailScrollAfter&&detailScrollObserved!=null;
        if(!originalDetail&&!afterScroll)return null;
        Map<String,Object> history=NativeAppEvidence.map();history.put("query_sha256",NativeAppEvidence.fingerprint(query));
        history.put("card_detail_sha256",NativeAppEvidence.fingerprint(card));
        NativeAppEvidence.Frame previous=frame==previewAfter&&previewOffer!=null?previewOffer.before:
                frame==detailScrollAfter&&detailScrollOffer!=null?detailScrollOffer.before:null;
        NativeXiaomiPreviewNavigation.Offer offer=NativeXiaomiPreviewNavigation.offer(goal,installed,frame,history,previous,
                NativeXiaomiPreviewNavigation.MAX_ADDITIONAL_SCROLLS-previewScrollAttempts,detailScrollReserved&&afterScroll);
        if(offer==null&&frame==detailScrollAfter&&detailScrollReserved&&detailScrollObserved!=null&&detailScrollOffer!=null)
            offer=NativeXiaomiPreviewNavigation.afterDisclosure(goal,installed,frame,history,detailScrollOffer);
        if(offer==null)return null;
        Map<String,Object> view=NativeAppEvidence.map();view.put("additional_scroll_attempts_spent",previewScrollAttempts);
        view.put("additional_scroll_attempt_limit",NativeXiaomiPreviewNavigation.MAX_ADDITIONAL_SCROLLS);
        view.put("next_goal",offer.scroll()
                ?"上一条模型滚动已完成且完整新图显示原“已选”区向可见区域推进。你可选择本次实际 ScrollView 和已观察方向继续一次滚动，或结束 partial/failure。不能点击隐藏节点、购物车或立即购买。"
                :"本次查询和同一商品详情历史已绑定，当前新图中“已选”区可见。你可选择当前提供的这个节点点击一次以采集新页面，或结束 partial/failure。该点击不证明已选规格、数量、确认页或购物成功；不能点击购物车或立即购买。");
        Map<String,String> purposes=new TreeMap<String,String>();purposes.put(offer.node.id,offer.purpose);
        return new NativeAppDomain(frame,NativeXiaomiPreviewNavigation.PHASE,
                offer.scroll()?Collections.<String>emptySet():Collections.singleton(offer.node.id),
                Collections.<String,String>emptyMap(),purposes,false,view,null,
                Collections.singletonList("fresh_model_selector_navigation_and_unverified_page_capture"),null,offer);
    }
    /** Descriptive recovery context only; every new action still needs the current
     * Domain, a new model run, the full Service comparison and its one-effect guard. */
    private Map<String,Object> recoverableStaleView(NativeAppEvidence.Frame frame,String phase,
            Set<String> clicks,Map<String,String> purposes){
        Attempt a=recoverableStaleAttempt;
        if(a==null||a.receipt==null||pending!=null||!a.before.phase.equals(phase)
                ||a.before.frame.observationId.equals(frame.observationId)||frame.capturedElapsedMs<a.finished
                ||!frame.metadataObserved||frame.windowType!=1||!frame.collectionComplete||frame.nodesTruncated)return null;
        NativeAppEvidence.Frame old=a.before.frame;
        if(!old.metadataObserved||old.windowType!=1||old.windowId!=frame.windowId||old.rotation!=frame.rotation
                ||old.width!=frame.width||old.height!=frame.height||old.left!=frame.left||old.top!=frame.top
                ||old.right!=frame.right||old.bottom!=frame.bottom)return null;
        NativeAppEvidence.Node original=old.byId.get(a.action.nodeId),fresh=null;
        if(original==null||!original.direct()||original.signature==null)return null;
        for(String id:clicks)if(a.purpose.equals(purposes.get(id))){
            NativeAppEvidence.Node n=frame.byId.get(id);
            if(fresh!=null||n==null||!n.direct()||!n.enabled||n.password||!n.clickable||n.editable
                    ||!original.path.equals(n.path)||!original.signature.equals(n.signature)
                    ||!original.packageName.equals(n.packageName)||!original.className.equals(n.className)
                    ||!original.viewId.equals(n.viewId)||!original.label.equals(n.label)
                    ||original.left!=n.left||original.top!=n.top||original.right!=n.right||original.bottom!=n.bottom)return null;
            fresh=n;
        }
        if(fresh==null)return null;
        Map<String,Object> value=NativeAppEvidence.map();value.put("schema","hepta.native-stale-recovery-context.v1");
        value.put("previous_step",a.step);value.put("previous_model_run_id",a.run);
        value.put("previous_observation_id",old.observationId);value.put("purpose",a.purpose);
        value.put("previous_action_effect_entered",false);value.put("worker_drained",true);
        value.put("durable_action_record_sha256",a.receipt.get("step_action_record_sha256"));
        value.put("current_observation_id",frame.observationId);value.put("current_node_id",fresh.id);
        value.put("current_frame_record_sha256",frame.sourceRecordSha);value.put("same_target_ref_sha256",fresh.signature);
        value.put("new_model_decision_required",true);value.put("previous_node_id_reusable",false);
        value.put("automatic_redispatch",false);value.put("business_verified",false);value.put("grants_tool_authority",false);
        return value;
    }
    /** Opaque eligibility for one controller-owned fresh observation attempt.
     * It is never an action token, read completion, or proof of a live Service lease. */
    static final class ReadRecoveryPermit {
        private final NativeAppSession session;private final Attempt attempt;
        private ReadRecoveryPermit(NativeAppSession session,Attempt attempt){this.session=session;this.attempt=attempt;}
        void requireCurrent(){session.requireReadRecovery(attempt);}
        Map<String,Object> evidence(){
            requireCurrent();Map<String,Object> value=session.base();
            value.put("schema","hepta.native-stale-read-recovery-permit.v1");
            value.put("original_model_run_id",attempt.run);value.put("original_observation_id",attempt.before.frame.observationId);
            value.put("original_action_sha256",attempt.guard.actionSha);value.put("purpose",attempt.purpose);
            value.put("original_frame_record_sha256",attempt.before.frame.sourceRecordSha);
            value.put("action_record_sha256",attempt.receipt.get("step_action_record_sha256"));
            value.put("window_id",attempt.before.frame.windowId);value.put("display_id",session.displayId);
            value.put("background_generation",session.generation);value.put("drained_outcome_elapsed_ms",attempt.finished);
            value.put("fresh_observation_and_new_model_decision_required",true);value.put("grants_action_authority",false);
            value.put("grants_service_read_authority",false);value.put("business_verified",false);return NativeAppEvidence.immutableMap(value);
        }
    }
    ReadRecoveryPermit observationRecoveryPermit(ActionDecision action,String runId,String observationId){
        Attempt a=recoverableStaleAttempt;if(a==null)return null;
        need(a.action==action&&a.run.equals(runId)&&a.before.frame.observationId.equals(observationId),
                "read recovery belongs to the original model action and observation");
        requireReadRecovery(a);return new ReadRecoveryPermit(this,a);
    }
    private void requireReadRecovery(Attempt a){
        live();need(a!=null&&a==recoverableStaleAttempt&&a.before==current&&inFlight==null&&pending==null
                &&a.journaled&&a.receipt!=null&&a.finished>=a.started
                &&Boolean.TRUE.equals(a.receipt.get("pre_effect_stale_recovery_available"))
                &&a.guard!=null&&a.guard.state.get()==2
                &&a.before.frame.observationId.equals(reservationReobserveId)&&reservationReobserveAfter==a.finished,
                "read recovery lost its durable unentered Attempt or current reobservation barrier");
        requireFrame(a.before.frame);
    }
    /** Read eligibility after one real, drained navigation effect. It cannot
     * replay that effect or extend the original pending-transition clock. */
    /** Closed read-only transport contract. Only the two private Session producers
     * below can create it; a BACK outcome never acquires the OPEN action guard. */
    static abstract class PostActionReadAccess {
        private PostActionReadAccess(){}
        abstract void requireCurrent();
        abstract String originalObservationId();
        abstract long transitionDeadline();
        abstract void requireOwner(NativeAppSession owner,Object authorization,String task,Object selection,String generation,int displayId);
        abstract void admit(boolean retry);
        abstract boolean admitted(boolean retry);
        abstract Map<String,Object> evidence();
    }
    static final class PostEffectReadPermit extends PostActionReadAccess {
        private final NativeAppSession session;private final Attempt attempt;
        private final java.util.concurrent.atomic.AtomicInteger admissions=new java.util.concurrent.atomic.AtomicInteger();
        private PostEffectReadPermit(NativeAppSession session,Attempt attempt){this.session=session;this.attempt=attempt;}
        void requireCurrent(){session.requirePostEffectRead(attempt);}
        String originalObservationId(){requireCurrent();return attempt.before.frame.observationId;}
        long transitionDeadline(){requireCurrent();return attempt.finished+OBSERVED_TRANSITION_MS;}
        void requireOwner(NativeAppSession owner,Object authorization,String task,Object selection,String generation,int displayId){
            requireCurrent();need(owner==session&&authorization==session.authorization&&session.taskId.equals(task)
                    &&selection==session.selection&&session.generation.equals(generation)&&displayId==session.displayId,
                    "post-effect read belongs to another private Session or background");
        }
        void admit(boolean retry){
            requireCurrent();need(admissions.compareAndSet(retry?1:0,retry?2:1),"post-effect read admission already consumed");
        }
        boolean admitted(boolean retry){return admissions.get()==(retry?2:1);}
        Map<String,Object> evidence(){
            requireCurrent();Map<String,Object> value=session.base();value.put("schema","hepta.native-post-effect-read-permit.v1");
            value.put("original_model_run_id",attempt.run);value.put("original_observation_id",attempt.before.frame.observationId);
            value.put("original_action_sha256",attempt.guard.actionSha);value.put("purpose",attempt.purpose);
            value.put("action_record_sha256",attempt.receipt.get("step_action_record_sha256"));
            value.put("entered_execution_projection_sha256",attempt.enteredExecutionSha);
            value.put("operation_id",attempt.enteredOperation);value.put("drained_outcome_elapsed_ms",attempt.finished);
            value.put("original_transition_deadline_elapsed_ms",transitionDeadline());
            value.put("effect_entered",true);value.put("worker_drained",true);value.put("action_replayed",false);
            value.put("grants_action_authority",false);value.put("business_verified",false);return NativeAppEvidence.immutableMap(value);
        }
    }
    PostEffectReadPermit postEffectReadPermit(ActionDecision action,String run,String observation){
        Attempt a=pending;if(a==null||!a.postEffectReadEligible)return null;
        need(a.action==action&&a.run.equals(run)&&a.before.frame.observationId.equals(observation),
                "post-effect read must follow the same accepted action");
        requirePostEffectRead(a);need(!a.postEffectPermitIssued,"post-effect read context already issued");
        a.postEffectPermitIssued=true;return new PostEffectReadPermit(this,a);
    }
    private void requirePostEffectRead(Attempt a){
        live();need(a!=null&&a==pending&&a.before==current&&inFlight==null&&a.journaled&&a.outcomeJournaled
                &&a.postEffectReadEligible&&a.guard!=null&&a.guard.state.get()==2
                &&NativeCtripFlightPage.observationSupported(goal)&&NativeActionSnapshotCheck.OPEN.equals(a.purpose)
                &&a.receipt!=null&&Boolean.TRUE.equals(a.receipt.get("accepted"))
                &&Boolean.TRUE.equals(a.receipt.get("dispatched"))&&Boolean.FALSE.equals(a.receipt.get("stale"))
                &&Boolean.TRUE.equals(a.receipt.get("post_effect_read_recovery_available"))
                &&NativeAppEvidence.sha(a.enteredExecutionSha)&&NativeAppEvidence.id(a.enteredOperation)
                &&a.finished>=a.started&&a.finished<=Long.MAX_VALUE-OBSERVED_TRANSITION_MS,
                "post-effect read lost its durable private pending navigation");
        requireFrame(a.before.frame);
    }
    /** Only the exact literal TYPE whose serial worker returned a successful
     * readback and whose Controller privately closed that claimed guard. A map
     * cannot construct this access. No query/result or action is authorized. */
    static final class ProductTypeReadAccess extends PostActionReadAccess {
        private final NativeAppSession session;private final Attempt attempt;
        private final java.util.concurrent.atomic.AtomicInteger admissions=new java.util.concurrent.atomic.AtomicInteger();
        private ProductTypeReadAccess(NativeAppSession session,Attempt attempt){this.session=session;this.attempt=attempt;}
        void requireCurrent(){session.requireProductTypeRead(attempt);}
        String originalObservationId(){requireCurrent();return attempt.before.frame.observationId;}
        long transitionDeadline(){requireCurrent();return attempt.finished+OBSERVED_TRANSITION_MS;}
        void requireOwner(NativeAppSession owner,Object authorization,String task,Object selection,String generation,int displayId){
            requireCurrent();need(owner==session&&authorization==session.authorization&&session.taskId.equals(task)
                    &&selection==session.selection&&session.generation.equals(generation)&&displayId==session.displayId,
                    "product type read belongs to another private Session or background");
        }
        void admit(boolean retry){
            requireCurrent();need(admissions.compareAndSet(retry?1:0,retry?2:1),"product type read admission already consumed");
        }
        boolean admitted(boolean retry){return admissions.get()==(retry?2:1);}
        boolean samplingTarget(org.trillionnium.hepta.background.ProfileTarget target,NativeAppGoal actualGoal){
            requireCurrent();return target!=null&&session.installed.profileTarget.same(target)&&actualGoal!=null
                    &&session.goal.contractSha256.equals(actualGoal.contractSha256)
                    &&session.goal.immutableOwner.equals(actualGoal.immutableOwner);
        }
        Map<String,Object> evidence(){
            requireCurrent();Map<String,Object> value=session.base();value.put("schema","hepta.native-product-type-read-access.v1");
            value.put("original_model_run_id",attempt.run);value.put("original_observation_id",attempt.before.frame.observationId);
            value.put("original_action_sha256",attempt.guard.actionSha);value.put("purpose",attempt.purpose);
            value.put("action_record_sha256",attempt.receipt.get("step_action_record_sha256"));
            value.put("entered_execution_projection_sha256",attempt.productTypeExecutionSha);
            value.put("operation_id",attempt.productTypeOperation);value.put("drained_outcome_elapsed_ms",attempt.finished);
            value.put("original_transition_deadline_elapsed_ms",transitionDeadline());
            value.put("literal_query_readback_verified_by_original_worker",true);
            value.put("effect_entered",true);value.put("worker_drained",true);value.put("action_replayed",false);
            value.put("grants_action_authority",false);value.put("query_submitted",false);value.put("business_verified",false);
            return NativeAppEvidence.immutableMap(value);
        }
    }
    ProductTypeReadAccess productTypeReadAccess(ActionDecision action,String run,String observation){
        Attempt a=pending;if(a==null||!a.productTypeReadEligible)return null;
        need(a.action==action&&a.run.equals(run)&&a.before.frame.observationId.equals(observation),
                "product type read must follow the same accepted literal input");
        requireProductTypeRead(a);need(!a.productTypePermitIssued,"product type read context already issued");
        a.productTypePermitIssued=true;return new ProductTypeReadAccess(this,a);
    }
    private boolean productTypeReadAttempt(Attempt a){
        return a!=null&&a.before==current&&a.product!=null&&a.product==product&&optionalLocationInstallation()
                &&a.guard!=null&&a.guard.productTypeRead()&&a.guard.action==a.action&&a.guard.frame==a.before.frame
                &&"search_input".equals(a.before.phase)&&a.before.editValues.size()==1
                &&a.action.text.equals(a.before.editValues.get(a.action.nodeId))
                &&NativeActionSnapshotCheck.SET_QUERY.equals(a.before.purposes.get(a.action.nodeId));
    }
    private void requireProductTypeRead(Attempt a){
        live();need(a!=null&&a==pending&&inFlight==null&&a.journaled&&a.outcomeJournaled
                &&a.productTypeReadEligible&&productTypeReadAttempt(a)&&a.guard.state.get()==2
                &&a.receipt!=null&&Boolean.TRUE.equals(a.receipt.get("accepted"))
                &&Boolean.TRUE.equals(a.receipt.get("dispatched"))&&Boolean.FALSE.equals(a.receipt.get("stale"))
                &&Boolean.TRUE.equals(a.receipt.get("product_type_read_recovery_available"))
                &&NativeAppEvidence.sha(a.productTypeExecutionSha)&&NativeAppEvidence.id(a.productTypeOperation)
                &&a.finished>=a.started&&a.finished<=Long.MAX_VALUE-OBSERVED_TRANSITION_MS,
                "product type read lost its durable private input outcome");
        requireFrame(a.before.frame);
    }

    /** One original calendar BACK await, issued before dispatch but granting no
     * read admission. Only the real Controller return/drain handoff can seal it. */
    static final class CalendarBackAwait {
        private final NativeAppSession session;private final Attempt attempt;
        private final long issued,deadline;private final String actionSha;
        private final java.util.concurrent.atomic.AtomicInteger state=new java.util.concurrent.atomic.AtomicInteger();
        private Map<String,Object> sealed,sealedProjection;private String sealedSha,projectionSha,returnedExecutionSha;
        private java.util.concurrent.atomic.AtomicBoolean cancellation;
        private boolean consumed;
        private CalendarBackAwait(NativeAppSession session,Attempt attempt,long issued,long deadline){
            this.session=session;this.attempt=attempt;this.issued=issued;this.deadline=deadline;
            Map<String,Object> v=NativeAppEvidence.map();v.put("action_schema",attempt.action.actionSchema);
            v.put("action",attempt.action.action);v.put("observation_id",attempt.action.observationId);
            v.put("package",attempt.action.packageName);v.put("model_run_id",attempt.run);
            v.put("purpose",attempt.purpose);v.put("ordinal",attempt.ordinal);v.put("step",attempt.step);
            v.put("before_source_sha256",attempt.before.frame.sourceRecordSha);actionSha=NativeAppEvidence.fingerprint(v);
        }
        synchronized void closeAfterReturnedAwait(Map<String,Object> execution,java.util.concurrent.atomic.AtomicBoolean cancelled){
            boolean accepted=false;
            try{
                if(execution==null||cancelled==null||cancelled.get()||state.get()!=0)return;
                Map<String,Object> value=NativeAppEvidence.immutableMap(execution);
                String hash=NativeAppEvidence.fingerprint(value);
                Map<String,Object> original=NativeAppEvidence.map();original.putAll(value);
                original.remove("phases");original.remove("live_profile_before_effect");
                Map<String,Object> projection=NativeAppEvidence.immutableMap(original);
                if(!cancelled.get()&&state.compareAndSet(0,2)){
                    sealed=value;sealedSha=hash;sealedProjection=projection;
                    projectionSha=NativeAppEvidence.fingerprint(projection);cancellation=cancelled;accepted=true;
                }
            }finally{state.set(2);if(!accepted){sealed=null;sealedSha=null;sealedProjection=null;projectionSha=null;}}
        }
        synchronized void close(){state.set(2);sealed=null;sealedSha=null;sealedProjection=null;projectionSha=null;}
        private synchronized Map<String,Object> originalExecution(Map<String,Object> projection){
            if(state.get()!=2||consumed||sealed==null||sealedProjection==null||cancellation==null||cancellation.get()
                    ||!sealedProjection.equals(projection)||!projectionSha.equals(NativeAppEvidence.fingerprint(projection)))return null;
            return sealed;
        }
        private synchronized boolean consume(Map<String,Object> execution){
            if(originalExecution(execution)==null)return false;
            consumed=true;returnedExecutionSha=sealedSha;
            sealed=null;sealedSha=null;sealedProjection=null;projectionSha=null;return !cancellation.get();
        }
        private synchronized boolean returned(){return state.get()==2&&consumed&&cancellation!=null&&!cancellation.get();}
    }
    CalendarBackAwait calendarBackAwait(ActionDecision action,String run,String observation,long issued,long deadline)throws ActionDecision.InvalidActionException{
        Attempt a=inFlight;
        if(a==null||!"return_from_calendar".equals(a.purpose)||!"back".equals(action.action)
                ||!NativeCtripFlightPage.supported(goal)||installed.profileTarget==null
                ||a.before.frame.profileWindow==null||a.before.frame.capture==null||!a.before.frame.capture.nativeText()
                ||a.flight==null||!NativeCtripFlightPage.CALENDAR.equals(a.flight.phase))return null;
        live();need(a.action==action&&a.run.equals(run)&&a.before==current&&a.journaled
                &&a.before.frame.observationId.equals(observation)&&a.started<=issued
                &&a.flight!=null&&NativeCtripFlightPage.CALENDAR.equals(a.flight.phase)&&flight==a.flight
                &&NativeCtripFlightPage.supported(goal)&&installed.profileTarget!=null
                &&a.before.frame.profileWindow!=null&&a.before.frame.capture!=null&&a.before.frame.capture.nativeText()
                &&action.toolChildOrigin==null&&action.nodeId==null&&goal.packageName.equals(action.packageName)
                &&a.guard==null&&a.calendarBackAwait==null&&pending==null&&deadline>issued&&deadline-issued<=8000,
                "calendar BACK await requires its original journaled calendar action");
        current.requireCurrent(action);requireFrame(a.before.frame);
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,a.before.frame.profileWindow);
        a.calendarBackAwait=new CalendarBackAwait(this,a,issued,deadline);return a.calendarBackAwait;
    }
    /** Distinct from OPEN: this type can continue only a typed AX B read failure.
     * It has no action claim and cannot dispatch or replay the original BACK. */
    static final class CalendarBackReadPermit extends PostActionReadAccess {
        private final NativeAppSession session;private final Attempt attempt;
        private final java.util.concurrent.atomic.AtomicInteger admissions=new java.util.concurrent.atomic.AtomicInteger();
        private CalendarBackReadPermit(NativeAppSession session,Attempt attempt){this.session=session;this.attempt=attempt;}
        void requireCurrent(){session.requireCalendarBackRead(attempt);}
        String originalObservationId(){requireCurrent();return attempt.before.frame.observationId;}
        long transitionDeadline(){requireCurrent();return attempt.finished+OBSERVED_TRANSITION_MS;}
        void requireOwner(NativeAppSession owner,Object authorization,String task,Object selection,String generation,int displayId){
            requireCurrent();need(owner==session&&authorization==session.authorization&&session.taskId.equals(task)
                    &&selection==session.selection&&session.generation.equals(generation)&&displayId==session.displayId,
                    "calendar BACK read belongs to another private Session or background");
        }
        void admit(boolean retry){requireCurrent();need(admissions.compareAndSet(retry?1:0,retry?2:1),"calendar BACK read admission already consumed");}
        boolean admitted(boolean retry){return admissions.get()==(retry?2:1);}
        Map<String,Object> evidence(){
            requireCurrent();Map<String,Object> v=session.base();v.put("schema","hepta.native-calendar-back-read-permit.v1");
            v.put("original_model_run_id",attempt.run);v.put("original_observation_id",attempt.before.frame.observationId);
            v.put("original_action_sha256",attempt.calendarBackAwait.actionSha);v.put("purpose",attempt.purpose);
            v.put("action_record_sha256",attempt.receipt.get("step_action_record_sha256"));
            v.put("entered_execution_projection_sha256",attempt.calendarBackExecutionSha);
            v.put("operation_id",attempt.calendarBackOperation);v.put("drained_outcome_elapsed_ms",attempt.finished);
            v.put("original_transition_deadline_elapsed_ms",transitionDeadline());v.put("source_calendar_window_id",attempt.before.frame.windowId);
            v.put("effect_entered",true);v.put("worker_drained",true);v.put("action_replayed",false);
            v.put("typed_ax_read_failure_only",true);v.put("grants_action_authority",false);v.put("business_verified",false);
            return NativeAppEvidence.immutableMap(v);
        }
    }
    CalendarBackReadPermit calendarBackReadPermit(ActionDecision action,String run,String observation){
        Attempt a=pending;if(a==null||!a.calendarBackReadEligible)return null;
        need(a.action==action&&a.run.equals(run)&&a.before.frame.observationId.equals(observation),
                "calendar BACK read must follow its same actual action");
        requireCalendarBackRead(a);need(!a.calendarBackPermitIssued,"calendar BACK read context already issued");
        a.calendarBackPermitIssued=true;return new CalendarBackReadPermit(this,a);
    }
    private void requireCalendarBackRead(Attempt a){
        live();need(a!=null&&a==pending&&a.before==current&&inFlight==null&&a.journaled&&a.outcomeJournaled
                &&a.calendarBackReadEligible&&a.calendarBackAwait!=null&&a.calendarBackAwait.returned()
                &&a.guard==null&&!a.postEffectReadEligible&&"return_from_calendar".equals(a.purpose)
                &&"back".equals(a.action.action)&&a.action.toolChildOrigin==null&&NativeCtripFlightPage.supported(goal)
                &&a.flight!=null&&NativeCtripFlightPage.CALENDAR.equals(a.flight.phase)
                &&a.receipt!=null&&Boolean.TRUE.equals(a.receipt.get("accepted"))
                &&Boolean.TRUE.equals(a.receipt.get("dispatched"))&&Boolean.FALSE.equals(a.receipt.get("stale"))
                &&Boolean.TRUE.equals(a.receipt.get("calendar_back_read_recovery_available"))
                &&NativeAppEvidence.sha(a.calendarBackExecutionSha)&&NativeAppEvidence.id(a.calendarBackOperation)
                &&a.finished>=a.started&&a.finished<=Long.MAX_VALUE-OBSERVED_TRANSITION_MS,
                "calendar BACK read lost its durable returned private outcome");
        requireFrame(a.before.frame);
    }
    private boolean provedReturnedCalendarBack(Attempt a,Map<String,Object> outcomeProjection,long finished){
        CalendarBackAwait w=a.calendarBackAwait;
        Map<String,Object> x=w==null?null:w.originalExecution(outcomeProjection);
        if(w==null||w.session!=this||w.attempt!=a||a.guard!=null||a.before!=current||pending!=null
                ||!"return_from_calendar".equals(a.purpose)||!"back".equals(a.action.action)
                ||a.action.toolChildOrigin!=null||a.flight==null||!NativeCtripFlightPage.CALENDAR.equals(a.flight.phase)
                ||!NativeCtripFlightPage.supported(goal)||a.before.frame.profileWindow==null||x==null)return false;
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation"))||!Boolean.FALSE.equals(x.get("retired"))
                ||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.TRUE.equals(x.get("effect_entered"))||!Boolean.TRUE.equals(x.get("effect_returned"))
                ||!Boolean.TRUE.equals(x.get("api_accepted"))||!Boolean.TRUE.equals(x.get("worker_drained"))
                ||!Boolean.TRUE.equals(x.get("callback_published"))||!Boolean.TRUE.equals(x.get("callback_authority_current"))
                ||!Boolean.FALSE.equals(x.get("automatic_redispatch"))||x.get("native_action_guard")!=null)return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),drained=executionNumber(x,"worker_drained_elapsed_ms");
        long entered=calendarBackPhase(x,"effect_entered"),returned=calendarBackPhase(x,"effect_returned");
        long drainedPhase=calendarBackPhase(x,"worker_drained"),callback=calendarBackPhase(x,"callback_published");
        if(queued<a.started||queued<w.issued||w.deadline<=queued||w.deadline-queued>8000
                ||executionNumber(x,"deadline_elapsed_ms")!=w.deadline||entered<queued||returned<entered
                ||drained<returned||drainedPhase!=drained||callback<drained||callback>finished||finished>=w.deadline)return false;
        Object profile=x.get("live_profile_before_effect");if(!(profile instanceof Map<?,?>))return false;
        Map<?,?> p=(Map<?,?>)profile;
        org.trillionnium.hepta.background.WindowOwnership owner=a.before.frame.profileWindow;
        long observed=executionNumber(p,"observed_elapsed_ms"),expires=executionNumber(p,"expires_elapsed_ms");
        if(!"hepta.profile-window-ownership.v1".equals(p.get("schema"))
                ||!generation.equals(p.get("generation"))||!owner.targetSha256.equals(p.get("target_identity_sha256"))
                ||!owner.taskTokenId.equals(p.get("task_token_id"))||executionNumber(p,"display_id")!=displayId
                ||executionNumber(p,"window_id")!=owner.windowId||executionNumber(p,"task_id")!=owner.taskId
                ||executionNumber(p,"parent_task_id")!=owner.parentTaskId||executionNumber(p,"user_id")!=owner.userId
                ||executionNumber(p,"user_serial")!=owner.userSerial||executionNumber(p,"full_uid")!=owner.fullUid
                ||observed<queued||observed>entered||expires<=entered
                ||!Boolean.FALSE.equals(p.get("serialized_token_is_authority"))||!Boolean.FALSE.equals(p.get("grants_action_authority")))return false;
        return w.consume(outcomeProjection);
    }
    private static long calendarBackPhase(Map<String,Object> x,String phase){
        Object raw=x.get("phases");if(!(raw instanceof List<?>))return -1;
        long value=-1;int count=0;
        for(Object item:(List<?>)raw){
            if(!(item instanceof Map<?,?>))return -1;Map<?,?> row=(Map<?,?>)item;
            if(phase.equals(row.get("phase"))){count++;value=executionNumber(row,"elapsed_ms");}
        }
        return count==1?value:-1;
    }

    /** The original AX product-card navigation can start one independent read.
     * This is a returned-effect carrier, never an input guard or a frame. The
     * private await is issued before dispatch and sealed by the Controller's
     * real drained callback under its existing Stop monitor. */
    static final class ProductOpenAwait {
        private final NativeAppSession session;private final Attempt attempt;
        private final long issued,deadline;private final String actionSha;
        private final java.util.concurrent.atomic.AtomicInteger state=new java.util.concurrent.atomic.AtomicInteger();
        private Map<String,Object> sealed,sealedProjection;private String sealedSha,projectionSha,returnedExecutionSha;
        private java.util.concurrent.atomic.AtomicBoolean cancellation;
        private boolean consumed;
        private ProductOpenAwait(NativeAppSession session,Attempt attempt,long issued,long deadline){
            this.session=session;this.attempt=attempt;this.issued=issued;this.deadline=deadline;
            actionSha=attemptActionSha(attempt);
        }
        synchronized void closeAfterReturnedAwait(Map<String,Object> execution,java.util.concurrent.atomic.AtomicBoolean cancelled){
            boolean accepted=false;
            try{
                if(execution==null||cancelled==null||cancelled.get()||state.get()!=0)return;
                Map<String,Object> value=NativeAppEvidence.immutableMap(execution);
                String hash=NativeAppEvidence.fingerprint(value);
                Map<String,Object> original=NativeAppEvidence.map();original.putAll(value);
                original.remove("phases");original.remove("live_profile_before_effect");original.remove("phases_truncated");
                Map<String,Object> projection=NativeAppEvidence.immutableMap(original);
                if(!cancelled.get()&&state.compareAndSet(0,2)){
                    sealed=value;sealedSha=hash;sealedProjection=projection;
                    projectionSha=NativeAppEvidence.fingerprint(projection);cancellation=cancelled;accepted=true;
                }
            }finally{state.set(2);if(!accepted){sealed=null;sealedSha=null;sealedProjection=null;projectionSha=null;}}
        }
        synchronized void close(){state.set(2);sealed=null;sealedSha=null;sealedProjection=null;projectionSha=null;}
        private synchronized Map<String,Object> originalExecution(Map<String,Object> projection){
            if(state.get()!=2||consumed||sealed==null||sealedProjection==null||cancellation==null||cancellation.get()
                    ||!sealedProjection.equals(projection)||!projectionSha.equals(NativeAppEvidence.fingerprint(projection)))return null;
            return sealed;
        }
        private synchronized boolean consume(Map<String,Object> execution){
            if(originalExecution(execution)==null)return false;
            consumed=true;returnedExecutionSha=sealedSha;
            sealed=null;sealedSha=null;sealedProjection=null;projectionSha=null;return !cancellation.get();
        }
        private synchronized boolean returned(){return state.get()==2&&consumed&&cancellation!=null&&!cancellation.get();}
    }
    private boolean productOpenReadAttempt(Attempt a){
        return a!=null&&a.before==current&&a.product!=null&&a.product==product&&a.guard==null
                &&optionalLocationInstallation()&&goal.readsXiaomiProduct()
                &&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)&&productQueryProof!=null
                &&"search_results_quote".equals(a.before.phase)&&"search_results_quote".equals(a.product.phase)
                &&"open_exact_product".equals(a.purpose)&&"click".equals(a.action.action)
                &&a.action.toolChildOrigin==null&&a.action.nodeId!=null
                &&a.purpose.equals(a.before.purposes.get(a.action.nodeId))&&a.before.clickIds.contains(a.action.nodeId)
                &&a.before.frame.profileWindow!=null&&a.before.frame.capture!=null&&a.before.frame.capture.nativeText();
    }
    ProductOpenAwait productOpenAwait(ActionDecision action,String run,String observation,long issued,long deadline)throws ActionDecision.InvalidActionException{
        Attempt a=inFlight;if(!productOpenReadAttempt(a))return null;
        live();need(a.action==action&&a.run.equals(run)&&a.journaled&&a.before.frame.observationId.equals(observation)
                &&a.started<=issued&&a.productOpenAwait==null&&a.calendarBackAwait==null&&pending==null
                &&goal.packageName.equals(action.packageName)&&deadline>issued&&deadline-issued<=8000,
                "product OPEN await requires its original journaled AX card action");
        current.requireCurrent(action);requireFrame(a.before.frame);
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,a.before.frame.profileWindow);
        a.productOpenAwait=new ProductOpenAwait(this,a,issued,deadline);return a.productOpenAwait;
    }
    /** New sampling begins only after the original returned effect. It cannot
     * import a failed Graph/PNG, clear an old identity refusal or retry input. */
    static final class ProductOpenReadAccess extends PostActionReadAccess {
        private final NativeAppSession session;private final Attempt attempt;
        private final java.util.concurrent.atomic.AtomicInteger admissions=new java.util.concurrent.atomic.AtomicInteger();
        private ProductOpenReadAccess(NativeAppSession session,Attempt attempt){this.session=session;this.attempt=attempt;}
        void requireCurrent(){session.requireProductOpenRead(attempt);}
        String originalObservationId(){requireCurrent();return attempt.before.frame.observationId;}
        long transitionDeadline(){requireCurrent();return attempt.finished+OBSERVED_TRANSITION_MS;}
        void requireOwner(NativeAppSession owner,Object authorization,String task,Object selection,String generation,int displayId){
            requireCurrent();need(owner==session&&authorization==session.authorization&&session.taskId.equals(task)
                    &&selection==session.selection&&session.generation.equals(generation)&&displayId==session.displayId,
                    "product OPEN read belongs to another private Session or background");
        }
        void admit(boolean retry){requireCurrent();need(!retry&&admissions.compareAndSet(0,1),"product OPEN permits one new read, never a failed-read retry");}
        boolean admitted(boolean retry){return !retry&&admissions.get()==1;}
        Map<String,Object> evidence(){
            requireCurrent();Map<String,Object> v=session.base();v.put("schema","hepta.native-product-open-read-access.v1");
            v.put("original_model_run_id",attempt.run);v.put("original_observation_id",attempt.before.frame.observationId);
            v.put("original_action_sha256",attempt.productOpenAwait.actionSha);v.put("purpose",attempt.purpose);
            v.put("action_record_sha256",attempt.receipt.get("step_action_record_sha256"));
            v.put("entered_execution_projection_sha256",attempt.productOpenExecutionSha);
            v.put("operation_id",attempt.productOpenOperation);v.put("drained_outcome_elapsed_ms",attempt.finished);
            v.put("original_transition_deadline_elapsed_ms",transitionDeadline());v.put("source_product_window_id",attempt.before.frame.windowId);
            v.put("effect_entered",true);v.put("worker_drained",true);v.put("action_replayed",false);
            v.put("single_new_request_only",true);v.put("old_read_identity_unchanged",true);v.put("grants_action_authority",false);v.put("business_verified",false);
            return NativeAppEvidence.immutableMap(v);
        }
    }
    ProductOpenReadAccess productOpenReadAccess(ActionDecision action,String run,String observation){
        Attempt a=pending;if(a==null||!a.productOpenReadEligible)return null;
        need(a.action==action&&a.run.equals(run)&&a.before.frame.observationId.equals(observation),
                "product OPEN read must follow its same actual action");
        requireProductOpenRead(a);need(!a.productOpenPermitIssued,"product OPEN read context already issued");
        a.productOpenPermitIssued=true;return new ProductOpenReadAccess(this,a);
    }
    private void requireProductOpenRead(Attempt a){
        live();need(a!=null&&a==pending&&inFlight==null&&a.journaled&&a.outcomeJournaled
                &&productOpenReadAttempt(a)&&a.productOpenReadEligible&&a.productOpenAwait!=null
                &&a.productOpenAwait.returned()&&a.calendarBackAwait==null&&!a.postEffectReadEligible
                &&a.receipt!=null&&Boolean.TRUE.equals(a.receipt.get("accepted"))
                &&Boolean.TRUE.equals(a.receipt.get("dispatched"))&&Boolean.FALSE.equals(a.receipt.get("stale"))
                &&Boolean.TRUE.equals(a.receipt.get("product_open_new_read_available"))
                &&NativeAppEvidence.sha(a.productOpenExecutionSha)&&NativeAppEvidence.id(a.productOpenOperation)
                &&a.finished>=a.started&&a.finished<=Long.MAX_VALUE-OBSERVED_TRANSITION_MS,
                "product OPEN read lost its durable returned private outcome");
        requireFrame(a.before.frame);
    }
    private boolean provedReturnedProductOpen(Attempt a,Map<String,Object> outcomeProjection,long finished){
        ProductOpenAwait w=a.productOpenAwait;
        Map<String,Object> x=w==null?null:w.originalExecution(outcomeProjection);
        if(w==null||w.session!=this||w.attempt!=a||!productOpenReadAttempt(a)||pending!=null
                ||x==null||!Boolean.FALSE.equals(x.get("phases_truncated")))return false;
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation"))||!Boolean.FALSE.equals(x.get("retired"))
                ||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.TRUE.equals(x.get("effect_entered"))||!Boolean.TRUE.equals(x.get("effect_returned"))
                ||!Boolean.TRUE.equals(x.get("api_accepted"))||!Boolean.TRUE.equals(x.get("worker_drained"))
                ||!Boolean.TRUE.equals(x.get("callback_published"))||!Boolean.TRUE.equals(x.get("callback_authority_current"))
                ||!Boolean.FALSE.equals(x.get("automatic_redispatch"))||x.get("native_action_guard")!=null)return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),drained=executionNumber(x,"worker_drained_elapsed_ms");
        long entered=calendarBackPhase(x,"effect_entered"),returned=calendarBackPhase(x,"effect_returned");
        long drainedPhase=calendarBackPhase(x,"worker_drained"),callback=calendarBackPhase(x,"callback_published");
        if(queued<a.started||queued<w.issued||w.deadline<=queued||w.deadline-queued>8000
                ||executionNumber(x,"deadline_elapsed_ms")!=w.deadline||entered<queued||returned<entered
                ||drained<returned||drainedPhase!=drained||callback<drained||callback>finished||finished>=w.deadline)return false;
        Object profile=x.get("live_profile_before_effect");if(!(profile instanceof Map<?,?>))return false;
        Map<?,?> p=(Map<?,?>)profile;
        org.trillionnium.hepta.background.WindowOwnership owner=a.before.frame.profileWindow;
        long observed=executionNumber(p,"observed_elapsed_ms"),expires=executionNumber(p,"expires_elapsed_ms");
        if(!"hepta.profile-window-ownership.v1".equals(p.get("schema"))
                ||!generation.equals(p.get("generation"))||!owner.targetSha256.equals(p.get("target_identity_sha256"))
                ||!owner.taskTokenId.equals(p.get("task_token_id"))||executionNumber(p,"display_id")!=displayId
                ||executionNumber(p,"window_id")!=owner.windowId||executionNumber(p,"task_id")!=owner.taskId
                ||executionNumber(p,"parent_task_id")!=owner.parentTaskId||executionNumber(p,"user_id")!=owner.userId
                ||executionNumber(p,"user_serial")!=owner.userSerial||executionNumber(p,"full_uid")!=owner.fullUid
                ||observed<queued||observed>entered||expires<=entered
                ||!Boolean.FALSE.equals(p.get("serialized_token_is_authority"))||!Boolean.FALSE.equals(p.get("grants_action_authority")))return false;
        return w.consume(outcomeProjection);
    }

    /** Read-only sampling context for the original accepted date-control transition.
     * Only the live pending Attempt can issue it. It has no effect, retry,
     * model, replacement-frame or clock-renewal authority. */
    static final class CalendarInspectionReadContext {
        private final NativeAppSession session;private final Attempt attempt;
        private final NativeAppDomain originalDomain;private final long taskDeadline,transitionDeadline,issued;
        private final Map<String,Object> originalReceipt;private final ActionGuard originalGuard;
        private final long originalFinished;
        private final java.util.concurrent.atomic.AtomicBoolean claimed=new java.util.concurrent.atomic.AtomicBoolean();
        private volatile boolean closed;
        private CalendarInspectionReadContext(NativeAppSession session,Attempt attempt,long taskDeadline,long now){
            this.session=session;this.attempt=attempt;originalDomain=session.current;
            this.taskDeadline=taskDeadline;transitionDeadline=session.pendingObservationDeadline(attempt);issued=now;
            originalReceipt=attempt.receipt;originalGuard=attempt.guard;originalFinished=attempt.finished;
        }
        void requireOwner(NativeAppSession owner,Object authorization,String task,Object selection,String generation,
                int display,long originalTaskDeadline,long now){
            session.requireCalendarInspectionRead(this);
            need(owner==session&&authorization==session.authorization&&session.taskId.equals(task)
                    &&selection==session.selection&&session.generation.equals(generation)&&display==session.displayId
                    &&originalTaskDeadline==taskDeadline&&now>=issued&&now<taskDeadline&&now<transitionDeadline,
                    "calendar inspection sampling owner or original deadline changed");
        }
        void claimRequest(NativeAppSession owner,Object authorization,String task,Object selection,String generation,
                int display,long originalTaskDeadline,long now){
            requireOwner(owner,authorization,task,selection,generation,display,originalTaskDeadline,now);
            need(claimed.compareAndSet(false,true),"calendar inspection read context already claimed");
        }
        /** PNG row/chunk work only, after claimRequest performed the full original checks.
         * Owner strings, Goal, Installed, Domain/Frame and the deep immutable receipt
         * cannot change in place. Every mutable owner/Attempt/clock predicate remains
         * live here; PNG boundaries and publication still call the full requireOwner.
         * This does not admit a frame, publish pixels or grant an input capability. */
        void requireClaimedPngWork(NativeAppSession owner,Object authorization,String task,Object selection,String generation,
                int display,long originalTaskDeadline,long now){
            session.authorization.ready();
            need(!closed&&claimed.get()&&!session.retired&&!session.invalid
                    &&owner==session&&authorization==session.authorization&&session.taskId.equals(task)
                    &&selection==session.selection&&session.selection.executionTarget()==session.target
                    &&session.target.nativeGoal==session.goal&&session.generation.equals(generation)&&display==session.displayId
                    &&originalTaskDeadline==taskDeadline&&now>=issued&&now<taskDeadline&&now<transitionDeadline
                    &&session.current==originalDomain&&session.pending==attempt&&session.inFlight==null
                    &&session.recoverableStaleAttempt==null&&session.reservationReobserveId==null&&session.calendarDateOffer==null
                    &&session.calendarInspection==null&&session.calendarProposedDate==null
                    &&attempt.journaled&&attempt.outcomeJournaled&&attempt.receipt==originalReceipt&&originalReceipt!=null
                    &&attempt.finished==originalFinished&&attempt.guard==originalGuard
                    &&(originalGuard==null||originalGuard.state.get()==2),
                    "calendar inspection PNG work owner, pending Attempt or original deadline changed");
        }
        void requireClaimed(){session.requireCalendarInspectionRead(this);need(claimed.get(),"calendar inspection read context not claimed");}
        long transitionDeadline(){session.requireCalendarInspectionRead(this);return transitionDeadline;}
        Map<String,Object> evidence(){
            session.requireCalendarInspectionRead(this);Map<String,Object> value=session.base();
            value.put("schema","hepta.native-calendar-inspection-read-context.v1");
            value.put("original_model_run_id",attempt.run);value.put("original_observation_id",attempt.before.frame.observationId);
            value.put("current_at_issue_observation_id",originalDomain.frame.observationId);
            value.put("purpose",attempt.purpose);value.put("action_record_sha256",attempt.receipt.get("step_action_record_sha256"));
            value.put("dispatch_finished_elapsed_ms",attempt.finished);value.put("issued_elapsed_ms",issued);
            value.put("original_task_deadline_elapsed_ms",taskDeadline);value.put("original_transition_deadline_elapsed_ms",transitionDeadline);
            value.put("action_replayed",false);value.put("clock_renewed",false);value.put("grants_action_authority",false);
            return NativeAppEvidence.immutableMap(value);
        }
        void close(){closed=true;}
    }
    CalendarInspectionReadContext calendarInspectionReadContext(long taskDeadline,long now){
        if(pending==null||!"inspect_departure_year".equals(pending.purpose))return null;
        CalendarInspectionReadContext value=new CalendarInspectionReadContext(this,pending,taskDeadline,now);
        value.requireOwner(this,authorization,taskId,selection,generation,displayId,taskDeadline,now);
        return value;
    }
    private void requireCalendarInspectionRead(CalendarInspectionReadContext value){
        live();Attempt a=value==null?null:value.attempt;
        need(value!=null&&value.session==this&&!value.closed&&a!=null&&a==pending&&current==value.originalDomain
                &&inFlight==null&&recoverableStaleAttempt==null&&reservationReobserveId==null&&calendarDateOffer==null
                &&calendarInspection==null&&calendarProposedDate==null&&NativeCtripFlightPage.supported(goal)
                &&"inspect_departure_year".equals(a.purpose)&&"click".equals(a.action.action)
                &&a.flight!=null&&NativeCtripFlightPage.FORM.equals(a.flight.phase)&&a.flight.form!=null
                &&a.action.toolChildOrigin==null&&a.finished>=a.started&&value.issued>=a.finished
                &&pendingObservationDeadline(a)==value.transitionDeadline,
                "calendar inspection read requires its original live durable date-control Attempt");
    }

    /** Read-only identity of one durable accepted transition. It has no action
     * admission, retry entitlement or method that can renew the original clock. */
    static final class PendingObservation {
        private final NativeAppSession session;private final Attempt attempt;private final long deadline;
        private PendingObservation(NativeAppSession session,Attempt attempt){
            this.session=session;this.attempt=attempt;deadline=session.pendingObservationDeadline(attempt);
        }
        boolean required(){
            session.live();need(session.pending==null||session.pending==attempt,"pending transition identity changed");
            if(session.pending==null)return false;session.pendingObservationDeadline(attempt);
            if(session.orderPreviewReadOnlyWait!=null){session.orderPreviewReadOnlyWait.requireOriginal(attempt);
                need(session.orderPreviewReadOnlyWait.additionalReads<2,"original read-only observation budget exhausted");}
            return true;
        }
        void requireOwner(NativeAppSession owner,Object authorization,String task,Object selection,String generation,int displayId){
            session.live();need(owner==session&&authorization==session.authorization&&session.taskId.equals(task)
                    &&selection==session.selection&&session.generation.equals(generation)&&displayId==session.displayId,
                    "pending observation belongs to another Session or background");
            need(session.inFlight==null&&(session.pending==null||session.pending==attempt),"pending observation crossed an action");
        }
        long deadline(){return deadline;}
        String originalRun(){return attempt.run;}
        Map<String,Object> evidence(){
            session.live();Map<String,Object> value=session.base();value.put("schema","hepta.native-pending-observation.v1");
            value.put("original_model_run_id",attempt.run);value.put("original_observation_id",attempt.before.frame.observationId);
            value.put("purpose",attempt.purpose);value.put("action_record_sha256",attempt.receipt.get("step_action_record_sha256"));
            value.put("dispatch_finished_elapsed_ms",attempt.finished);value.put("original_transition_deadline_elapsed_ms",deadline);
            value.put("action_replayed",false);value.put("grants_action_authority",false);value.put("business_verified",false);
            if(session.orderPreviewReadOnlyWait!=null&&session.orderPreviewReadOnlyWait.attempt==attempt)
                value.put("original_attempt_read_only_wait",session.orderPreviewReadOnlyWait.evidence());
            return NativeAppEvidence.immutableMap(value);
        }
    }
    private long pendingObservationDeadline(Attempt attempt){
        live();need(attempt!=null&&pending==attempt&&current!=null&&inFlight==null&&attempt.journaled&&attempt.outcomeJournaled
                &&attempt.receipt!=null&&Boolean.TRUE.equals(attempt.receipt.get("accepted"))
                &&Boolean.TRUE.equals(attempt.receipt.get("dispatched"))&&Boolean.FALSE.equals(attempt.receipt.get("stale"))
                &&(attempt.guard==null||attempt.guard.state.get()==2)&&attempt.finished>=attempt.started
                &&attempt.finished<=Long.MAX_VALUE-OBSERVED_TRANSITION_MS,"pending read requires its durable closed action outcome");
        requireFrame(current.frame);
        if(attempt.before.orderPreview!=null)return Math.min(attempt.finished+OBSERVED_TRANSITION_MS,
                orderPreviewProtocol.pendingDeadline(attempt.before.orderPreview));
        return attempt.finished+OBSERVED_TRANSITION_MS;
    }
    PendingObservation pendingObservation(){live();return pending==null?null:new PendingObservation(this,pending);}
    long boundedObservationDeadline(long taskDeadline,long now){
        // No pending transition adds no new condition to the original one-read
        // failure diagnostic; its Service/task authorization remains mandatory.
        if(pending==null)return taskDeadline;
        live();
        long end=pendingObservationDeadline(pending);need(now>=pending.finished,"pending observation clock precedes outcome");
        if(now>=end){invalidate("actual_native_transition_observation_deadline");live();}
        return Math.min(taskDeadline,end);
    }
    void requireModelPlanning(){live();need(calendarDateOffer==null||calendarSelection!=null,"calendar one-use model/input/selection chain has not completed");need(searchNavigationAttempt==null||searchNavigationObserved||typedSearchLoginObserved!=null,"native search navigation requires a fresh actual destination before another model decision");need(pending==null&&inFlight==null,"pending native transition requires observation before another model request");}

    private boolean mayCloseFlightPromotion(){
        return pending==null&&!flightPromotionCloseAttempted&&queryAttempts.isEmpty()&&calendarYearProof==null
                &&lastQueryProof==null&&installed.profileTarget!=null&&installed.versionCode==NativeCtripFlightPage.VERSION_CODE
                &&installed.apkHashes.equals(Collections.singletonMap("base",NativeCtripFlightPage.BASE_APK_SHA256))
                &&"ctrip.android.view/ctrip.business.splash.CtripSplashActivity".equals(installed.profileTarget.component)
                &&installed.profileTarget.signerSha256.equals(Collections.singleton(
                        "8155dc0644fed517e8ef6bef9718c363d0eb3eb2c22c06455044d88268bdcf0a"));
    }
    private static void grant(Set<String> ids,Map<String,String> purposes,NativeAppEvidence.Node node,String purpose){need(node!=null&&purpose!=null,"actual query target and purpose required");ids.add(node.id);purposes.put(node.id,purpose);}

    /** The new prompt branch is qualified only for the actual managed-profile
     * build. Existing user0 paths and image-modal Back permissions are unchanged.
     * Live selection/profile/window and installed-verifier checks remain required. */
    private boolean optionalLocationInstallation(){
        return installed.profileTarget!=null&&NativeAppGoal.XIAOMI_PACKAGE.equals(installed.packageName)
                &&installed.versionCode==20261010L&&installed.apkHashes.size()==1
                &&"95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373".equals(installed.apkHashes.get("base"))
                &&"com.xiaomi.shop/com.xiaomi.shop2.activity.MainActivity".equals(installed.profileTarget.component)
                &&installed.profileTarget.signerSha256.equals(Collections.singleton(
                        "c9009d01ebf9f5d0302bc71b2fe9aa9a47a432bba17308a3111b75d7b2149025"));
    }

    /** A private Session Attempt supplies authority; the pure comparator does not.
     * All non-atomic fields are frozen on the controller after its original
     * attempt journal completed. The worker never advances/reads Session state. */
    static final class ActionGuard {
        final ActionDecision action;final String run,purpose;
        final NativeAppEvidence.Frame frame;final NativeAppEvidence.Node targetNode;
        final BackgroundTaskTarget.SelectionBinding selection;final BackgroundTaskTarget target;
        final TaskAuthorization.Gate authorization;final NativeAppGoal goal;
        final NativeAppEvidence.Installed installed;
        final long issued,deadline,attemptStarted;
        final Map<String,Object> identity,queryHistory;
        final String actionSha,historySha;
        private final InstalledVerifier verifier;
        private final NativeXiaomiSkuPage.Page observedSku;
        private boolean previewPixelsReadAttempted;
        private volatile Map<String,Object> previewFreshPixels;
        private HeptaAccessibilityService previewPixelProducer;
        private PhoneObservation previewPixelSource;
        private volatile HeptaAccessibilityService.OrderPreviewPixelObservation previewPixelPublication;
        // close and claim have one linearization point, not two independent flags.
        private final java.util.concurrent.atomic.AtomicInteger state=new java.util.concurrent.atomic.AtomicInteger(0);
        // A normal Controller await may close an unclaimed guard before the
        // durable outcome is written. This one-use digest preserves that exact
        // handoff; it never makes a closed guard usable by an effect worker.
        private static final class UnenteredAwaitReceipt {
            final Map<String,Object> execution;final String sha;
            final java.util.concurrent.atomic.AtomicBoolean cancelled;
            UnenteredAwaitReceipt(Map<String,Object> value,java.util.concurrent.atomic.AtomicBoolean token){
                execution=NativeAppEvidence.immutableMap(value);sha=NativeAppEvidence.fingerprint(execution);cancelled=token;
            }
        }
        private final java.util.concurrent.atomic.AtomicReference<UnenteredAwaitReceipt> unenteredAwaitReceipt=
                new java.util.concurrent.atomic.AtomicReference<UnenteredAwaitReceipt>();
        private static final class EnteredAwaitReceipt {
            final Map<String,Object> execution;final String sha;
            final java.util.concurrent.atomic.AtomicBoolean cancelled;
            EnteredAwaitReceipt(Map<String,Object> value,java.util.concurrent.atomic.AtomicBoolean token){
                execution=NativeAppEvidence.immutableMap(value);sha=NativeAppEvidence.fingerprint(execution);cancelled=token;
            }
        }
        private final java.util.concurrent.atomic.AtomicReference<EnteredAwaitReceipt> enteredAwaitReceipt=
                new java.util.concurrent.atomic.AtomicReference<EnteredAwaitReceipt>();
        private ActionGuard(NativeAppSession session,Attempt attempt,long issued,long deadline){
            action=attempt.action;run=attempt.run;purpose=attempt.purpose;frame=attempt.before.frame;
            targetNode=frame.byId.get(action.nodeId);selection=session.selection;target=session.target;
            authorization=session.authorization;goal=session.goal;installed=session.installed;verifier=session.installedVerifier;
            observedSku=attempt.before.orderPreview==null?null:attempt.before.orderPreview.observedSku;
            this.issued=issued;this.deadline=deadline;attemptStarted=attempt.started;
            need(targetNode!=null&&targetNode.direct()&&targetNode.label.equals(action.nodeLabel)
                    &&targetNode.selected!=null&&targetNode.checkable!=null&&targetNode.checked!=null,
                    "original retained target/path/selection tuple required");
            Map<String,Object> id=NativeAppEvidence.map();id.put("task_id",session.taskId);
            id.put("owner_sha256",goal.ownerSha256);id.put("target_sha256",target.targetSha256);
            id.put("authorization_sha256",authorization.authorization.sha256);id.put("selection_sha256",session.selectionSha);
            id.put("installed_set_sha256",installed.apkSetSha256);id.put("goal_sha256",goal.contractSha256);
            id.put("background_generation",session.generation);id.put("origin_observation_id",frame.observationId);
            NativeAppEvidence.requireProfileTarget(installed.profileTarget,frame.profileWindow);
            if(frame.profileWindow!=null)id.putAll(NativeAppEvidence.profileActionIdentity(frame.profileWindow));
            identity=NativeAppEvidence.immutableMap(id);
            actionSha=attemptActionSha(attempt);
            if(NativeActionSnapshotCheck.QUERY.equals(purpose)){
                need(attempt.date!=null&&attempt.date.equals(session.confirmedFormDate)&&session.calendarYearProof!=null
                        &&attempt.flight==session.flight&&attempt.flight.form!=null&&attempt.flight.form.matches(attempt.date)
                        &&session.queryAttempts.contains(attempt.date)&&session.queryAttempts.size()<=2,
                        "same already-consumed query Attempt/date/year history required");
                Map<String,Object> history=NativeAppEvidence.map();history.put("date",attempt.date.toString());
                history.put("calendar_year_round_trip",session.calendarYearProof);
                history.put("form_before",attempt.flight.form.evidence());history.put("before_source_sha256",frame.sourceRecordSha);
                history.put("model_run_id",run);history.put("ordinal",attempt.ordinal);history.put("step",attempt.step);
                history.put("original_query_budget_already_consumed",true);
                queryHistory=NativeAppEvidence.immutableMap(history);historySha=NativeAppEvidence.fingerprint(queryHistory);
            }else if(NativeActionSnapshotCheck.cityProbePurpose(purpose)){
                need(session.goal.ctripCityProbeRequested()&&session.cityProbeSpent&&session.cityProbeOffer!=null
                        &&session.cityProbeOffer.before==frame&&session.cityProbeOffer.purpose.equals(purpose),
                        "same reserved city diagnostic offer required");
                session.cityProbeOffer.requireDecision(frame,action);
                Map<String,Object> history=NativeAppEvidence.map();
                history.put("city_probe_offer",session.cityProbeOffer.evidence());history.put("model_run_id",run);
                history.put("ordinal",attempt.ordinal);history.put("step",attempt.step);
                history.put("city_field_attempt_already_spent",true);
                queryHistory=NativeAppEvidence.immutableMap(history);historySha=NativeAppEvidence.fingerprint(queryHistory);
            }else if(NativeActionSnapshotCheck.PREVIEW_SKU.equals(purpose)){
                need(attempt.before.preview!=null&&!attempt.before.preview.scroll()&&session.previewEntrySpent
                        &&attempt.before.preview==session.previewOffer,"original reserved selector history required");
                queryHistory=attempt.before.preview.history;historySha=attempt.before.preview.historySha;
            }else if(NativeActionSnapshotCheck.orderPreviewPurpose(purpose)){
                need(session.orderPreviewOwner()&&session.orderPreviewProtocol!=null
                        &&attempt.before.orderPreview!=null&&attempt.before.orderPreview==session.orderPreviewOffer
                        &&attempt.before.orderPreview.protocol==session.orderPreviewProtocol
                        &&purpose.equals(attempt.before.orderPreview.purpose),"original reserved qualified order-preview offer required");
                attempt.before.orderPreview.requireDecision(action.observationId,action.packageName,action.action,action.nodeId,action.nodeLabel,action.text);
                queryHistory=attempt.before.orderPreview.evidence();historySha=NativeAppEvidence.fingerprint(queryHistory);
            }else{queryHistory=null;historySha=null;}
        }
        void requireOpen(ActionDecision expected,String expectedRun,long now){
            need(state.get()==0&&action==expected&&run.equals(expectedRun)&&now>=issued&&now<deadline,
                    "native Attempt guard retired, replaced, claimed or expired");
        }
        void verifyInstalled()throws Exception{verifier.verify();}
        boolean requiresOrderPreviewPixels(){return observedSku!=null;}
        void beginOrderPreviewPixels(NativeAppSession session,long now){
            requirePreviewSession(session,now);need(!previewPixelsReadAttempted&&previewFreshPixels==null,
                    "one fresh SKU pixel read per original action required");previewPixelsReadAttempted=true;
        }
        void requireOrderPreviewPixelReadOwner(NativeAppSession session,PhoneObservation original,BackgroundSession background,long now){
            requirePreviewSession(session,now);
            need(previewPixelsReadAttempted&&original!=null&&background!=null&&background==session.orderPreviewBackground
                    &&original.id.equals(frame.observationId)&&original.packageName.equals(frame.packageName)
                    &&original.backgroundGeneration.equals(frame.generation)&&original.windowId==frame.windowId
                    &&original.screenshot!=null&&frame.screenshotSha.equals(original.screenshotSha256),
                    "same original model snapshot/background required for SKU pixel read");
        }
        synchronized void claimOrderPreviewPixelProducer(NativeAppSession session,HeptaAccessibilityService service,
                PhoneObservation original,BackgroundSession background,long now){
            requireOrderPreviewPixelReadOwner(session,original,background,now);
            need(service!=null&&previewPixelProducer==null&&previewPixelSource==null&&previewPixelPublication==null
                    &&previewFreshPixels==null,"one actual Service producer per SKU action required");
            previewPixelProducer=service;previewPixelSource=original;
        }
        void requireOrderPreviewPixelProducer(NativeAppSession session,HeptaAccessibilityService service,
                PhoneObservation original,BackgroundSession background,long now){
            requireOrderPreviewPixelReadOwner(session,original,background,now);
            need(service!=null&&previewPixelProducer==service&&previewPixelSource==original,"original private SKU pixel producer changed");
        }
        synchronized void registerOrderPreviewPixelPublication(NativeAppSession session,
                HeptaAccessibilityService.OrderPreviewPixelObservation proof,long now){
            requirePreviewSession(session,now);
            need(previewPixelProducer!=null&&previewPixelSource!=null&&proof!=null&&previewPixelPublication==null
                    &&previewFreshPixels==null,"one private SKU publication required");previewPixelPublication=proof;
        }
        void acceptOrderPreviewPixels(LocalTaskController controller,NativeAppSession session,NativeAppEvidence.Frame fresh,
                NativeXiaomiSkuPage.Page page,HeptaAccessibilityService.OrderPreviewPixelObservation proof,long now)throws Exception{
            requirePreviewSession(session,now);need(previewPixelsReadAttempted&&previewFreshPixels==null
                    &&proof!=null&&previewPixelPublication==proof&&page!=null&&page.frame==fresh,"original one-shot fresh SKU image required");
            proof.requireFreshFrame(controller,session,this,fresh,now);
            session.requireFrame(fresh);session.verifyInstalled();observedSku.requireFresh(page,issued,now,deadline);
            Map<String,Object> e=NativeAppEvidence.map();e.put("schema","hepta.native-xiaomi-fresh-sku-selection.v1");
            e.put("original_model_run_id",run);e.put("original_action_sha256",actionSha);
            e.put("original_action_issued_elapsed_ms",issued);e.put("original_action_deadline_elapsed_ms",deadline);
            e.put("actual_private_publication",proof.evidence());
            e.put("source_sku_sha256",NativeAppEvidence.fingerprint(observedSku.evidence()));
            e.put("fresh_sku_sha256",NativeAppEvidence.fingerprint(page.evidence()));e.put("fresh_frame",fresh.evidence());
            e.put("accepted_elapsed_ms",now);e.put("complete_native_graph_unchanged",true);
            e.put("selected_color_method_and_modal_footer_pixels_unchanged",true);
            e.put("service_final_AX_NodeRef_window_and_one_effect_gate_required",true);e.put("grants_dispatch",false);
            proof.requireInputCurrent(this);previewFreshPixels=NativeAppEvidence.immutableMap(e);
        }
        private void requirePreviewSession(NativeAppSession session,long now){
            need(observedSku!=null&&NativeXiaomiOrderPreviewProtocol.OPEN_CONFIRMATION.equals(purpose)
                    &&session!=null&&session.inFlight!=null&&session.inFlight.guard==this&&session.inFlight.before==session.current
                    &&session.inFlight.action==action&&session.inFlight.run.equals(run)&&session.inFlight.before.frame==frame
                    &&session.pending==null&&state.get()==0&&now>=issued&&now<deadline,"same live unclaimed SKU action required");
            session.requireOrderPreviewLifetime(now);
        }
        Map<String,Object> freshPreviewEvidence(){return previewFreshPixels;}
        // Hash the actual composite signature, including scroll/IME/input freshness.
        NativeActionSnapshotCheck.Intent intent(String originalFullSignature){
            return new NativeActionSnapshotCheck.Intent(purpose,goal.packageName,targetNode.path,targetNode.label,
                    NativeAppEvidence.hash(originalFullSignature),run,action.nodeId,actionSha,historySha,identity,issued,deadline,
                    NativeActionSnapshotCheck.SUBMIT_QUERY.equals(purpose)?goal.immutableOwner.substring(goal.modelStartUtf16,goal.modelEndUtf16):
                        NativeActionSnapshotCheck.PREVIEW_QUANTITY.equals(purpose)?action.text:null);
        }
        void claim(ActionDecision expected,String expectedRun,long now){
            need(observedSku==null||previewPixelsReadAttempted&&previewFreshPixels!=null&&previewPixelPublication!=null,
                    "fresh actual SKU selection pixels required before original effect claim");
            if(observedSku!=null)previewPixelPublication.requireInputCurrent(this,now);
            need(action==expected&&run.equals(expectedRun)&&now>=issued&&now<deadline
                    &&state.compareAndSet(0,1),"native Attempt closed or already claimed; no second effect");
        }
        void requireClaimed(){need(state.get()==1,"native Attempt closed before effect entry");
            if(observedSku!=null)previewPixelPublication.requireInputCurrent(this);}
        private void retirePreviewPixels(){HeptaAccessibilityService.OrderPreviewPixelObservation proof=previewPixelPublication;
            if(proof!=null)proof.retire();}
        synchronized void close(){state.getAndSet(2);retirePreviewPixels();unenteredAwaitReceipt.set(null);enteredAwaitReceipt.set(null);}
        synchronized void closeAfterUnenteredAwait(Map<String,Object> execution,java.util.concurrent.atomic.AtomicBoolean cancelled){
            boolean sealed=false;
            try{
                if(execution==null||cancelled==null||cancelled.get())return;
                UnenteredAwaitReceipt receipt=new UnenteredAwaitReceipt(execution,cancelled);
                if(!cancelled.get()&&state.compareAndSet(0,2)){unenteredAwaitReceipt.set(receipt);sealed=true;}
            }finally{
                state.getAndSet(2);retirePreviewPixels();
                enteredAwaitReceipt.set(null);
                if(!sealed||cancelled==null||cancelled.get())unenteredAwaitReceipt.set(null);
            }
        }
        boolean productTypeRead(){
            return NativeActionSnapshotCheck.SET_QUERY.equals(purpose)&&"type".equals(action.action)
                    &&action.toolChildOrigin==null&&goal.readsXiaomiProduct()
                    &&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)
                    &&installed.profileTarget!=null&&frame.profileWindow!=null
                    &&frame.capture!=null&&frame.capture.nativeText()&&!frame.capture.formHistory()
                    &&targetNode!=null&&targetNode.direct()&&targetNode.editable&&targetNode.enabled&&!targetNode.password
                    &&"0/1".equals(targetNode.path)&&"android.widget.FrameLayout".equals(targetNode.parentClass)
                    &&targetNode.text.isEmpty()&&targetNode.label.equals(action.nodeLabel)
                    &&goal.immutableOwner.substring(goal.modelStartUtf16,goal.modelEndUtf16).equals(action.text);
        }
        synchronized void closeAfterEnteredAwait(Map<String,Object> execution,java.util.concurrent.atomic.AtomicBoolean cancelled){
            boolean sealed=false;
            try{
                if(execution==null||cancelled==null||cancelled.get()||!(NativeActionSnapshotCheck.OPEN.equals(purpose)||NativeActionSnapshotCheck.PREVIEW_SKU.equals(purpose)||NativeActionSnapshotCheck.orderPreviewPurpose(purpose)||NativeActionSnapshotCheck.cityProbePurpose(purpose)||productTypeRead())
                        ||!Boolean.TRUE.equals(execution.get("effect_entered"))||!Boolean.TRUE.equals(execution.get("effect_returned"))
                        ||!Boolean.TRUE.equals(execution.get("api_accepted"))||!Boolean.TRUE.equals(execution.get("worker_drained"))
                        ||!Boolean.TRUE.equals(execution.get("callback_published"))||!Boolean.TRUE.equals(execution.get("callback_authority_current")))return;
                EnteredAwaitReceipt receipt=new EnteredAwaitReceipt(execution,cancelled);
                if(!cancelled.get()&&state.compareAndSet(1,2)){enteredAwaitReceipt.set(receipt);sealed=true;}
            }finally{
                state.getAndSet(2);retirePreviewPixels();unenteredAwaitReceipt.set(null);
                if(!sealed||cancelled==null||cancelled.get())enteredAwaitReceipt.set(null);
            }
        }
        private boolean consumeEnteredOutcome(Map<String,Object> execution){
            if(state.get()!=2||execution==null)return false;
            EnteredAwaitReceipt sealed=enteredAwaitReceipt.get();
            if(sealed==null||sealed.cancelled.get()||!sealed.execution.equals(execution)
                    ||!sealed.sha.equals(NativeAppEvidence.fingerprint(execution)))return false;
            return enteredAwaitReceipt.compareAndSet(sealed,null)&&!sealed.cancelled.get();
        }
        private boolean consumeUnenteredOutcome(Map<String,Object> execution){
            if(state.get()==0)return true;
            if(state.get()!=2||execution==null)return false;
            UnenteredAwaitReceipt sealed=unenteredAwaitReceipt.get();
            if(sealed==null||sealed.cancelled.get()||!sealed.execution.equals(execution)
                    ||!sealed.sha.equals(NativeAppEvidence.fingerprint(execution)))return false;
            return unenteredAwaitReceipt.compareAndSet(sealed,null)&&!sealed.cancelled.get();
        }
        Map<String,Object> evidence(){Map<String,Object> e=NativeAppEvidence.map();e.put("purpose",purpose);
            e.put("model_run_id",run);e.put("action_sha256",actionSha);e.put("query_history_sha256",historySha);
            e.put("attempt_started_elapsed_ms",attemptStarted);e.put("issued_elapsed_ms",issued);e.put("deadline_elapsed_ms",deadline);
            if(observedSku!=null){e.put("fresh_sku_pixel_read_attempted",previewPixelsReadAttempted);e.put("fresh_sku_pixels",previewFreshPixels);}
            e.put("state",Integer.valueOf(state.get()));e.put("single_atomic_claim",true);return e;}
    }
    /** The persisted pixel companion may prove the original empty editor.
     * It stays PIXELS. The journaled literal type action must still pass the
     * unchanged complete fresh census, original NodeRef and one-use claim. */
    private boolean emptyQueryCapture(NativeAppEvidence.Frame frame){
        if(frame.capture!=null)return frame.capture.nativeText();
        if(!ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)||frame.pixelNativeCensus==null
                ||frame.profileWindow==null||!goal.readsXiaomiProduct()
                ||!NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)||!optionalLocationInstallation())return false;
        try{
            frame.pixelNativeCensus.requireEmptyQuerySource(installed.apkSetSha256,goal.contractSha256);
            return true;
        }catch(IllegalArgumentException unqualified){return false;}
    }
    /** A typed pixel companion stays PIXELS. Its complete original census may
     * qualify this filled-query Attempt, never replace the fresh Service proof. */
    private boolean filledQueryCapture(NativeAppEvidence.Frame frame){
        if(frame.capture!=null)return frame.capture.nativeText();
        if(!ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)||frame.pixelNativeCensus==null
                ||frame.profileWindow==null||!goal.readsXiaomiProduct()
                ||!NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)||!optionalLocationInstallation())return false;
        try{
            frame.pixelNativeCensus.requireFilledQuerySource(
                    goal.immutableOwner.substring(goal.modelStartUtf16,goal.modelEndUtf16),
                    installed.apkSetSha256,goal.contractSha256);
            return true;
        }catch(IllegalArgumentException unqualified){return false;}
    }
    ActionGuard actionGuard(ActionDecision action,String run,String observation,long issued,long deadline)throws ActionDecision.InvalidActionException{
        live();Attempt a=inFlight;
        need(a!=null&&a.journaled&&a.action==action&&a.run.equals(run)&&a.before==current
                &&a.before.frame.observationId.equals(observation)&&a.started<=issued,
                "guard requires the same journaled in-flight original Attempt");
        if(a.before.frame.capture!=null&&a.before.frame.capture.homeHistory()&&!java.util.Arrays.asList("wait","done").contains(action.action)){
            need("click".equals(action.action)&&NativeActionSnapshotCheck.OPEN.equals(a.purpose),
                    "historical HOME effect requires the original flight OPEN Guard");
            a.before.frame.capture.requireHomeHistoryTarget(a.before.frame.byId.get(action.nodeId).path);
        }
        if(a.before.frame.capture!=null&&a.before.frame.capture.formHistory()&&!java.util.Arrays.asList("wait","done").contains(action.action))need("click".equals(action.action)
                &&(NativeActionSnapshotCheck.YEAR.equals(a.purpose)||NativeActionSnapshotCheck.QUERY.equals(a.purpose)||NativeActionSnapshotCheck.cityProbePurpose(a.purpose)),
                "history effect requires the original date/query native Guard");
        boolean emptyInput="type".equals(action.action)&&NativeActionSnapshotCheck.SET_QUERY.equals(a.purpose)
                &&emptyQueryCapture(a.before.frame)
                &&goal.readsXiaomiProduct()&&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)
                &&installed.profileTarget!=null&&a.before.frame.profileWindow!=null&&"search_input".equals(a.before.phase)
                &&a.before.frame.byId.get(action.nodeId)!=null
                &&"0/1".equals(a.before.frame.byId.get(action.nodeId).path)
                &&"android.widget.FrameLayout".equals(a.before.frame.byId.get(action.nodeId).parentClass)
                &&a.before.frame.byId.get(action.nodeId).text.isEmpty()
                &&goal.immutableOwner.substring(goal.modelStartUtf16,goal.modelEndUtf16).equals(action.text);
        if(a.before.frame.capture!=null&&a.before.frame.capture.inputHistory())need(emptyInput,
                "historical empty input requires the original exact literal type Guard");
        boolean filledQuery="click".equals(action.action)&&NativeActionSnapshotCheck.SUBMIT_QUERY.equals(a.purpose)
                &&filledQueryCapture(a.before.frame)
                &&goal.readsXiaomiProduct()&&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)
                &&optionalLocationInstallation()&&a.before.frame.profileWindow!=null&&"search_submit".equals(a.before.phase)
                &&a.before.frame.byId.get(action.nodeId)!=null
                &&"0/2".equals(a.before.frame.byId.get(action.nodeId).path)
                &&"android.widget.FrameLayout".equals(a.before.frame.byId.get(action.nodeId).parentClass)
                &&"搜索".equals(a.before.frame.byId.get(action.nodeId).label);
        boolean orderPreview=NativeActionSnapshotCheck.orderPreviewPurpose(a.purpose)&&orderPreviewOwner()
                &&orderPreviewProtocol!=null&&a.before.orderPreview!=null&&a.before.orderPreview==orderPreviewOffer
                &&a.before.orderPreview.protocol==orderPreviewProtocol
                &&(NativeActionSnapshotCheck.PREVIEW_QUANTITY.equals(a.purpose)?"type".equals(action.action)&&"1".equals(action.text):"click".equals(action.action));
        if(orderPreview)requireOrderPreviewLifetime(issued);
        if(!emptyInput&&!filledQuery&&!orderPreview&&(!"click".equals(action.action)||!java.util.Arrays.asList(NativeActionSnapshotCheck.OPEN,
                NativeActionSnapshotCheck.YEAR,NativeActionSnapshotCheck.QUERY,NativeActionSnapshotCheck.SEARCH,NativeActionSnapshotCheck.SEARCH_ICON,NativeActionSnapshotCheck.PREVIEW_SKU,
                NativeActionSnapshotCheck.CITY_DEPARTURE,NativeActionSnapshotCheck.CITY_ARRIVAL).contains(a.purpose)))return null;
        need(action.toolChildOrigin==null&&a.guard==null&&deadline>issued&&deadline-issued<=8000,
                "one original native action worker budget required");
        current.requireCurrent(action);requireFrame(a.before.frame);
        a.guard=new ActionGuard(this,a,issued,deadline);return a.guard;
    }

    private static String attemptActionSha(Attempt attempt){
        ActionDecision action=attempt.action;Map<String,Object> a=NativeAppEvidence.map();a.put("action_schema",action.actionSchema);a.put("action",action.action);
        a.put("observation_id",action.observationId);a.put("package",action.packageName);a.put("node_id",action.nodeId);
        a.put("node_label",action.nodeLabel);a.put("text",action.text);a.put("model_run_id",attempt.run);
        a.put("ordinal",attempt.ordinal);a.put("step",attempt.step);a.put("before_source_sha256",attempt.before.frame.sourceRecordSha);
        return NativeAppEvidence.fingerprint(a);
    }
    private static final class Attempt {
        final int ordinal,step;final String run,purpose;final ActionDecision action;final NativeAppDomain before;
        final NativeCtripFlightPage.Page flight;final NativeXiaomiProductPage.Page product;final long started;
        final LocalDate date;long finished;Map<String,Object> receipt;boolean journaled;ActionGuard guard;
        boolean outcomeJournaled,postEffectReadEligible,postEffectPermitIssued;String enteredExecutionSha,enteredOperation;
        boolean productTypeReadEligible,productTypePermitIssued;String productTypeExecutionSha,productTypeOperation;
        CalendarBackAwait calendarBackAwait;boolean calendarBackReadEligible,calendarBackPermitIssued;
        String calendarBackExecutionSha,calendarBackOperation;
        ProductOpenAwait productOpenAwait;boolean productOpenReadEligible,productOpenPermitIssued;
        String productOpenExecutionSha,productOpenOperation;
        Attempt(int ordinal,int step,String run,ActionDecision action,NativeAppDomain before,String purpose,
                NativeCtripFlightPage.Page flight,NativeXiaomiProductPage.Page product,long started,LocalDate date){
            this.ordinal=ordinal;this.step=step;this.run=run;this.action=action;this.before=before;this.purpose=purpose;
            this.flight=flight;this.product=product;this.started=started;this.date=date;
        }
        Map<String,Object> evidence(){Map<String,Object> e=NativeAppEvidence.map();e.put("ordinal",ordinal);e.put("step",step);e.put("model_run_id",run);
            e.put("action",action.action);e.put("purpose",purpose);e.put("node_id",action.nodeId);e.put("node_label",action.nodeLabel);
            e.put("literal_type_text",action.text);e.put("done_status",action.status);e.put("before",before.frame.evidence());
            if(NativeXiaomiDetailScroll.PURPOSE.equals(purpose)||NativeXiaomiPreviewNavigation.SCROLL.equals(purpose))e.put("scroll_direction",action.direction);
            e.put("dispatch_started_elapsed_ms",started);e.put("dispatch_finished_elapsed_ms",finished==0?null:Long.valueOf(finished));
            e.put("expected_date",date==null?null:date.toString());e.put("actual_action_receipt",receipt);
            if(guard!=null)e.put("native_action_guard",guard.evidence());return e;}
    }
    void beforeModelAction(int step,ActionDecision action,String run,long now)throws Exception{
        live();verifyInstalled();need(reservationReobserveId==null,"drained stale outcome requires fresh observation before another model action");
        if(calendarDateOffer!=null&&calendarSelection==null)need(action!=null&&"done".equals(action.action)
                &&("failure".equals(action.status)||"partial".equals(action.status)),
                "an unconnected calendar Offer admits only incomplete termination through the legacy route");
        need(current!=null&&inFlight==null&&step>0&&step<=MAX_ACTIONS&&NativeAppEvidence.id(run)&&usedRuns.add(run),"one actual bounded model action required");
        current.requireCurrent(action);authorization.frame().requireDecision(action);need(++ordinal<=MAX_ACTIONS,"native action budget exhausted");
        if(NativeXiaomiProductPage.HOME_LOADING.equals(current.phase))
            need("wait".equals(action.action)&&++productHomeLoadingWaits<=MAX_PRODUCT_HOME_LOADING_WAITS,"bounded model-issued home loading wait required");
        String purpose="back".equals(action.action)?current.purposes.get("back"):action.nodeId==null?action.action:current.purposes.get(action.nodeId);
        LocalDate date=null;
        if(NativeActionSnapshotCheck.orderPreviewPurpose(purpose)){
            requireOrderPreviewLifetime(now);
            need(orderPreviewProtocol!=null&&current.orderPreview!=null&&pending==null
                    &&current.orderPreview.protocol==orderPreviewProtocol&&purpose.equals(current.orderPreview.purpose),
                    "same qualified current order-preview model proposal required");
            current.orderPreview.requireDecision(action.observationId,action.packageName,action.action,action.nodeId,action.nodeLabel,action.text);
            orderPreviewOffer=current.orderPreview;
        }
        if(NativeActionSnapshotCheck.cityProbePurpose(purpose)){
            need(goal.ctripCityProbeRequested()&&!cityProbeSpent&&pending==null&&cityProbeOffer!=null
                    &&cityProbeOffer.before==current.frame&&cityProbeOffer.purpose.equals(purpose),
                    "one current model city-field attempt required");
            cityProbeOffer.requireDecision(current.frame,action);
            cityProbeSpent=true; // A stale effect, cancellation or journal failure never refunds this attempt.
        }
        if(NativeXiaomiPreviewNavigation.SCROLL.equals(purpose)||NativeXiaomiPreviewNavigation.OPEN.equals(purpose)){
            need(current.preview!=null&&pending==null&&current.preview.purpose.equals(purpose)
                    &&previewQueryHistory()!=null&&previewCardHistory()!=null,"same query/card model selector history required");
            current.preview.requireDecision(current.frame,action);
            if(current.preview.scroll())need(detailScrollReserved&&++previewScrollAttempts<=NativeXiaomiPreviewNavigation.MAX_ADDITIONAL_SCROLLS,
                    "bounded new model scroll attempts exhausted");
            else {need(!previewEntrySpent,"selector entry attempt already spent");previewEntrySpent=true;}
            previewQueryHistory=previewQueryHistory();previewOpenHistory=previewCardHistory();previewOffer=current.preview;
            previewAfter=null;previewObserved=null; // Never restores an old current-query or card permit.
        }
        if(NativeXiaomiDetailScroll.PURPOSE.equals(purpose)){
            need(!detailScrollReserved&&current.detailScroll!=null&&productQueryProof!=null&&productOpenProof!=null
                    &&product!=null&&product.quote!=null&&productSemantic!=null
                    &&productSemantic.equals(product.quote.semanticFingerprint),"one real query/card/detail disclosure attempt required");
            current.detailScroll.requireDecision(current.frame,action);
            detailScrollReserved=true;detailScrollOffer=current.detailScroll;
            detailScrollQueryHistory=productQueryProof;detailScrollOpenHistory=productOpenProof;
            // Reservation is not reset on journaling failure, stale rejection or unknown effect.
        }
        if("query_observed_form".equals(purpose)){need(confirmedFormDate!=null&&flight!=null&&flight.form!=null&&flight.form.matches(confirmedFormDate)
                    &&calendarYearProof!=null&&queryAttempts.size()<2&&queryAttempts.add(confirmedFormDate),"one explicit query per proved date, maximum two");date=confirmedFormDate;}
        else if(purpose!=null&&purpose.startsWith("navigate_departure_date:")){date=LocalDate.parse(purpose.substring("navigate_departure_date:".length()));
            need(lastQueryProof!=null&&date.equals(flight.resolvedDates(lastQueryDate).get(action.nodeId))&&dateAttempts.add(date),"one actual date-strip proposal per date");}
        else if("verify_form_after_result_date".equals(purpose))date=flight==null||lastQueryDate==null?null:flight.displayedMonthDay(lastQueryDate);
        else if("submit_exact_suggestion".equals(purpose)||"submit_product_query".equals(purpose)){need(!productQueryAttempted,"native product query already attempted");productQueryAttempted=true;}
        else if(NativeXiaomiImageModalClose.PURPOSE.equals(purpose)){
            need(product!=null&&NativeXiaomiProductPage.IMAGE_MODAL.equals(product.phase)
                    &&"click".equals(action.action)&&pending==null
                    &&NativeXiaomiImageModalClose.matches(current.frame,action.nodeId)
                    &&!productModalExitAttempted&&!productQueryAttempted&&productQueryProof==null&&productOpenProof==null,
                    "one same-frame VLM selection of the bounded visible-close candidate required");
            productModalExitAttempted=true; // Shared one-exit budget; stale/unknown never refunds it.
        }
        else if("dismiss_image_modal_once".equals(purpose)){
            need(product!=null&&NativeXiaomiProductPage.IMAGE_MODAL.equals(product.phase)
                    &&!productModalExitAttempted&&!productQueryAttempted&&productQueryProof==null&&productOpenProof==null,
                    "one prequery image-modal Back proposal required");
            productModalExitAttempted=true; // Consumed even if the actual dispatch is later stale.
        }
        else if(NativeXiaomiProductPage.DECLINE_LOCATION.equals(purpose)){
            need(optionalLocationInstallation()&&product!=null&&NativeXiaomiProductPage.OPTIONAL_LOCATION.equals(product.phase)
                    &&"click".equals(action.action)&&pending==null&&product.clickIds.size()==1&&product.clickIds.contains(action.nodeId)
                    &&!productModalExitAttempted&&!productQueryAttempted&&productQueryProof==null&&productOpenProof==null,
                    "one model click on the exact pinned optional-location decline control required");
            productModalExitAttempted=true; // Shared budget; stale/rejected/unknown never authorizes a replay.
        }
        else if(NativeCtripFlightPage.CLOSE_PROMOTION.equals(purpose)){
            requireFrame(current.frame);
            need(mayCloseFlightPromotion()&&NativeCtripFlightPage.PROMOTION.equals(current.phase)&&"click".equals(action.action)
                    &&NativeCtripFlightPage.resourcePromotionCloseClick(current.frame,action.nodeId),
                    "one model proposal on the observed managed Ctrip promotion close required");
            flightPromotionCloseAttempted=true;
        }
        else if(NativeCtripFlightPage.LOGIN_EXIT.equals(purpose)){
            NativeAppEvidence.Node loginReturn=NativeCtripFlightPage.loginReturnControl(flight);
            requireFrame(current.frame);
            need("click".equals(action.action)&&pending==null&&!flightLoginExitAttempted&&loginReturn!=null
                    &&loginReturn.id.equals(action.nodeId)&&calendarYearProof!=null&&lastQueryProof!=null
                    &&lastQueryDate!=null&&queryAttempts.contains(lastQueryDate),
                    "one model proposal for the observed Ctrip return after an actual query/result chain required");
            flightLoginExitAttempted=true;flightLoginProposalObservation=current.frame.observationId;
            date=lastQueryDate; // Consumed even if dispatch is later stale, rejected or unknown.
        }
        else if(NativeXiaomiProductPage.LOGIN_EXIT.equals(purpose)){
            need(product!=null&&NativeXiaomiProductPage.LOGIN.equals(product.phase)&&pending==null
                    &&!productLoginExitReserved&&!current.frame.observationId.equals(productLoginProposalObservation),
                    "one fresh model proposal for the actual native login return control required");
            productLoginExitReserved=true;productLoginProposalObservation=current.frame.observationId;
        }
        if(!"wait".equals(action.action)&&!"done".equals(action.action)){acceptedClaim=null;lastDone=null;
            if(!"open_exact_product".equals(purpose)){productOpenProof=null;productSemantic=null;}}
        inFlight=new Attempt(ordinal,step,run,action,current,purpose,flight,product,now,date);
        if(NativeActionSnapshotCheck.orderPreviewPurpose(purpose))
            orderPreviewProtocol.reserve(orderPreviewOffer,run,attemptActionSha(inFlight),now);
        Map<String,Object> e=base();e.put("attempt",inFlight.evidence());e.put("same_owner_authorization",authorization.frame().evidence());e.put("dispatch_occurred",false);
        journal.write(String.format(java.util.Locale.ROOT,"native-app-attempt-%02d.json",ordinal),e);
        inFlight.journaled=true;recoverableStaleAttempt=null;
    }
    /** Boolean-only legacy callers cannot prove that an effect never entered. */
    void modelActionOutcome(ActionDecision action,String run,boolean accepted,boolean dispatched,boolean stale,String receiptSha,long finished)throws Exception{
        modelActionOutcome(action,run,accepted,dispatched,stale,receiptSha,finished,null);
    }
    void modelActionOutcome(ActionDecision action,String run,boolean accepted,boolean dispatched,boolean stale,String receiptSha,long finished,
            Map<String,Object> actionExecution)throws Exception{
        live();Attempt a=inFlight;need(a!=null&&a.action==action&&a.run.equals(run)&&finished>=a.started&&NativeAppEvidence.sha(receiptSha),"same native action and durable receipt required");
        boolean recovery=!accepted&&!dispatched&&stale&&provedUnenteredGuardedAction(a,actionExecution,finished);
        boolean postEffect=accepted&&dispatched&&!stale&&provedEnteredGuardedAction(a,actionExecution,finished);
        boolean productTypeRead=accepted&&dispatched&&!stale&&provedReturnedProductType(a,actionExecution,finished);
        boolean calendarBack=accepted&&dispatched&&!stale&&provedReturnedCalendarBack(a,actionExecution,finished);
        boolean productOpen=accepted&&dispatched&&!stale&&provedReturnedProductOpen(a,actionExecution,finished);
        boolean previewReturned=accepted&&dispatched&&!stale&&provedReturnedPreview(a,actionExecution,finished);
        boolean orderPreviewReturned=accepted&&dispatched&&!stale&&provedReturnedOrderPreview(a,actionExecution,finished);
        boolean cityReturned=accepted&&dispatched&&!stale&&provedReturnedCityProbe(a,actionExecution,finished);
        boolean release=recovery&&NativeActionSnapshotCheck.QUERY.equals(a.purpose)
                &&a.date!=null&&queryAttempts.contains(a.date);
        boolean loginRelease=!accepted&&!dispatched&&stale&&NativeXiaomiProductPage.LOGIN_EXIT.equals(a.purpose)
                &&productLoginExitReserved&&a.guard==null&&provedUnenteredAction(a,actionExecution,finished)
                &&actionExecution.get("native_action_guard")==null;
        boolean dateRelease=!accepted&&!dispatched&&stale&&provedUnenteredDateNavigation(a,actionExecution,finished);
        boolean productRelease=!accepted&&!dispatched&&stale&&provedUnenteredProductQuery(a,actionExecution,finished,recovery);
        if(a.guard!=null)a.guard.close();
        if(a.calendarBackAwait!=null)a.calendarBackAwait.close();
        if(a.productOpenAwait!=null)a.productOpenAwait.close();
        Map<String,Object> outcome=NativeAppEvidence.map();outcome.put("accepted",accepted);outcome.put("dispatched",dispatched);outcome.put("stale",stale);
        outcome.put("step_action_record_sha256",receiptSha);outcome.put("model_issued",true);
        outcome.put("query_reservation_released",release);
        outcome.put("login_exit_reservation_released",loginRelease);
        outcome.put("date_reservation_released",dateRelease);
        outcome.put("product_query_reservation_released",productRelease);
        outcome.put("pre_effect_stale_recovery_available",recovery);
        if(postEffect){
            outcome.put("post_effect_read_recovery_available",true);
            outcome.put("post_effect_execution_projection_sha256",NativeAppEvidence.fingerprint(actionExecution));
        }
        if(productTypeRead){
            outcome.put("product_type_read_recovery_available",true);
            outcome.put("product_type_execution_projection_sha256",NativeAppEvidence.fingerprint(actionExecution));
        }
        if(productOpen){
            outcome.put("product_open_new_read_available",true);
            outcome.put("product_open_execution_sha256",a.productOpenAwait.returnedExecutionSha);
        }
        if(calendarBack){
            outcome.put("calendar_back_read_recovery_available",true);
            outcome.put("calendar_back_execution_projection_sha256",a.calendarBackAwait.returnedExecutionSha);
        }
        if(recovery){
            Map<String,Object> proof=NativeAppEvidence.map();proof.put("schema","hepta.native-stale-recovery-proof.v1");
            proof.put("action_execution_projection_sha256",NativeAppEvidence.fingerprint(actionExecution));
            proof.put("original_observation_id",a.before.frame.observationId);proof.put("original_model_run_id",a.run);
            proof.put("operation_id",actionExecution.get("operation_id"));proof.put("worker_drained",true);
            proof.put("effect_entered",false);proof.put("guard_unclaimed",true);
            proof.put("fresh_observation_and_new_model_decision_required",true);
            proof.put("automatic_redispatch",false);proof.put("business_verified",false);outcome.put("pre_effect_stale_recovery",proof);
        }
        if(release){
            Map<String,Object> proof=NativeAppEvidence.map();proof.put("schema","hepta.native-query-reservation-release.v1");
            proof.put("date",a.date.toString());proof.put("action_execution_projection_sha256",NativeAppEvidence.fingerprint(actionExecution));
            proof.put("original_observation_id",a.before.frame.observationId);proof.put("original_model_run_id",a.run);
            proof.put("operation_id",actionExecution.get("operation_id"));proof.put("worker_drained",true);proof.put("effect_entered",false);
            proof.put("fresh_observation_and_new_model_decision_required",true);proof.put("automatic_redispatch",false);
            proof.put("business_verified",false);outcome.put("query_reservation_release",proof);
        }
        if(loginRelease){
            Map<String,Object> proof=NativeAppEvidence.map();proof.put("schema","hepta.native-login-exit-reservation-release.v1");
            proof.put("action_execution_projection_sha256",NativeAppEvidence.fingerprint(actionExecution));
            proof.put("original_observation_id",a.before.frame.observationId);proof.put("original_model_run_id",a.run);
            proof.put("operation_id",actionExecution.get("operation_id"));proof.put("worker_drained",true);proof.put("effect_entered",false);
            proof.put("fresh_observation_and_new_model_decision_required",true);proof.put("automatic_redispatch",false);
            proof.put("business_verified",false);outcome.put("login_exit_reservation_release",proof);
        }
        if(dateRelease){
            Map<String,Object> proof=NativeAppEvidence.map();proof.put("schema","hepta.native-date-reservation-release.v1");
            proof.put("date",a.date.toString());proof.put("purpose",a.purpose);proof.put("node_id",a.action.nodeId);
            proof.put("action_execution_projection_sha256",NativeAppEvidence.fingerprint(actionExecution));
            proof.put("original_observation_id",a.before.frame.observationId);proof.put("original_model_run_id",a.run);
            proof.put("operation_id",actionExecution.get("operation_id"));proof.put("worker_drained",true);proof.put("effect_entered",false);
            proof.put("fresh_observation_and_new_model_decision_required",true);proof.put("automatic_redispatch",false);
            proof.put("query_or_result_proof_created",false);proof.put("business_verified",false);
            outcome.put("date_reservation_release",proof);
        }
        if(productRelease){
            Map<String,Object> proof=NativeAppEvidence.map();proof.put("schema","hepta.native-product-query-reservation-release.v1");
            proof.put("purpose",a.purpose);proof.put("action_execution_projection_sha256",NativeAppEvidence.fingerprint(actionExecution));
            proof.put("original_observation_id",a.before.frame.observationId);proof.put("original_model_run_id",a.run);
            proof.put("operation_id",actionExecution.get("operation_id"));proof.put("worker_drained",true);proof.put("effect_entered",false);
            proof.put("fresh_observation_and_new_model_decision_required",true);proof.put("automatic_redispatch",false);
            proof.put("query_or_result_proof_created",false);proof.put("business_verified",false);
            outcome.put("product_query_reservation_release",proof);
        }
        boolean detailReturned=NativeXiaomiDetailScroll.PURPOSE.equals(a.purpose)
                &&accepted&&dispatched&&!stale&&provedReturnedDetailScroll(a,actionExecution,finished);
        if(NativeXiaomiDetailScroll.PURPOSE.equals(a.purpose)){
            outcome.put("detail_scroll_attempt_spent",true);outcome.put("detail_scroll_effect_and_drain_verified",detailReturned);
            outcome.put("automatic_scroll_retry",false);outcome.put("sku_panel_opened",false);
            if(actionExecution!=null)outcome.put("detail_scroll_execution_sha256",NativeAppEvidence.fingerprint(actionExecution));
        }
        if(a.before.preview!=null){
            outcome.put("preview_navigation_attempt_spent",true);outcome.put("preview_effect_and_drain_verified",previewReturned);
            outcome.put("automatic_retry",false);outcome.put("sku_semantics_verified",false);
            if(actionExecution!=null)outcome.put("preview_execution_sha256",NativeAppEvidence.fingerprint(actionExecution));
        }
        if(NativeActionSnapshotCheck.orderPreviewPurpose(a.purpose)){
            outcome.put("order_preview_attempt_spent",true);outcome.put("order_preview_effect_and_drain_verified",orderPreviewReturned);
            outcome.put("automatic_retry",false);outcome.put("order_submission_authorized",false);outcome.put("payment_authorized",false);
            if(actionExecution!=null)outcome.put("order_preview_execution_sha256",NativeAppEvidence.fingerprint(actionExecution));
        }
        if(NativeActionSnapshotCheck.cityProbePurpose(a.purpose)){
            outcome.put("city_field_attempt_spent",true);outcome.put("city_probe_effect_and_drain_verified",cityReturned);
            outcome.put("city_picker_semantics_verified",false);outcome.put("automatic_retry",false);
            if(actionExecution!=null)outcome.put("city_probe_execution_sha256",NativeAppEvidence.fingerprint(actionExecution));
        }
        a.finished=finished;a.receipt=NativeAppEvidence.immutableMap(outcome);
        Map<String,Object> e=base();e.put("attempt",a.evidence());journal.write(String.format(java.util.Locale.ROOT,"native-app-outcome-%02d.json",a.ordinal),e);a.outcomeJournaled=true;inFlight=null;
        if(NativeXiaomiDetailScroll.PURPOSE.equals(a.purpose)&&!detailReturned){
            invalidate("detail_scroll_effect_or_drain_not_confirmed_no_retry");return;
        }
        if(NativeActionSnapshotCheck.cityProbePurpose(a.purpose)&&!cityReturned){
            invalidate("city_probe_effect_or_drain_not_confirmed_no_retry");return;
        }
        if(a.before.preview!=null&&!previewReturned){
            invalidate("preview_effect_or_drain_not_confirmed_no_retry");return;
        }
        if(NativeActionSnapshotCheck.orderPreviewPurpose(a.purpose)){
            if(!orderPreviewReturned){invalidate("order_preview_effect_or_drain_not_confirmed_no_retry");return;}
            orderPreviewProtocol.returned(a.before.orderPreview,a.run,a.guard.actionSha,NativeAppEvidence.fingerprint(actionExecution),finished);
        }
        // Only the durable receipt above releases a reservation. The old frame
        // and old model run stay unusable; neither a result nor an action is made.
        if(release){queryAttempts.remove(a.date);requireReobservationAfterReleasedReservation(a,finished);}
        if(loginRelease){productLoginExitReserved=false;requireReobservationAfterReleasedReservation(a,finished);}
        if(dateRelease){dateAttempts.remove(a.date);requireReobservationAfterReleasedReservation(a,finished);}
        if(productRelease){productQueryAttempted=false;requireReobservationAfterReleasedReservation(a,finished);}
        if(recovery){recoverableStaleAttempt=a;requireReobservationAfterReleasedReservation(a,finished);}
        if(stale&&!dispatched)return;
        if(!accepted||stale){invalidate("native_action_receipt_not_accepted");return;}
        if("wait".equals(action.action))return;
        if("done".equals(action.action)){lastDone=a;return;}
        need(dispatched,"native action effect not dispatched");
        need(pending==null,"new native action while preceding transition unresolved");pending=a;
        if(postEffect){a.enteredExecutionSha=NativeAppEvidence.fingerprint(actionExecution);a.enteredOperation=(String)actionExecution.get("operation_id");a.postEffectReadEligible=true;}
        if(productTypeRead){a.productTypeExecutionSha=NativeAppEvidence.fingerprint(actionExecution);
            a.productTypeOperation=(String)actionExecution.get("operation_id");a.productTypeReadEligible=true;}
        if(productOpen){a.productOpenExecutionSha=a.productOpenAwait.returnedExecutionSha;
            a.productOpenOperation=(String)actionExecution.get("operation_id");a.productOpenReadEligible=true;}
        if(calendarBack){a.calendarBackExecutionSha=a.calendarBackAwait.returnedExecutionSha;
            a.calendarBackOperation=(String)actionExecution.get("operation_id");a.calendarBackReadEligible=true;}
    }
    /** An exact Controller close-and-seal handoff is mandatory; JSON alone,
     * a normal closed guard or the unentered receipt never qualifies. */
    private boolean provedEnteredGuardedAction(Attempt a,Map<String,Object> x,long finished){
        ActionGuard g=a.guard;
        if(!NativeCtripFlightPage.observationSupported(goal)||!NativeActionSnapshotCheck.OPEN.equals(a.purpose)
                ||!"click".equals(a.action.action)||a.action.toolChildOrigin!=null||a.before!=current||pending!=null
                ||g==null||g.action!=a.action||g.frame!=a.before.frame||x==null)return false;
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation"))||!Boolean.FALSE.equals(x.get("retired"))
                ||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.TRUE.equals(x.get("effect_entered"))||!Boolean.TRUE.equals(x.get("effect_returned"))
                ||!Boolean.TRUE.equals(x.get("api_accepted"))||!Boolean.TRUE.equals(x.get("worker_drained"))
                ||!Boolean.TRUE.equals(x.get("callback_published"))||!Boolean.TRUE.equals(x.get("callback_authority_current"))
                ||!Boolean.FALSE.equals(x.get("automatic_redispatch")))return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),drained=executionNumber(x,"worker_drained_elapsed_ms");
        if(queued<a.started||queued<g.issued||g.deadline<=queued||g.deadline-queued>8000
                ||executionNumber(x,"deadline_elapsed_ms")!=g.deadline||drained<queued||drained>finished||finished>=g.deadline)return false;
        Object raw=x.get("native_action_guard");if(!(raw instanceof Map<?,?>))return false;
        Map<?,?> guard=(Map<?,?>)raw;
        return a.purpose.equals(guard.get("purpose"))&&a.run.equals(guard.get("model_run_id"))
                &&g.actionSha.equals(guard.get("action_sha256"))&&guard.containsKey("query_history_sha256")
                &&g.historySha==null&&guard.get("query_history_sha256")==null
                &&executionNumber(guard,"attempt_started_elapsed_ms")==a.started
                &&executionNumber(guard,"issued_elapsed_ms")==g.issued&&executionNumber(guard,"deadline_elapsed_ms")==g.deadline
                &&executionNumber(guard,"state")==1&&Boolean.TRUE.equals(guard.get("single_atomic_claim"))
                &&g.consumeEnteredOutcome(x);
    }
    /** The original successful TYPE callback means exact readback, as produced
     * only after ACTION_SET_TEXT plus refresh/text equality. The Controller's
     * private claimed-guard seal and full serial execution are both required. */
    private boolean provedReturnedProductType(Attempt a,Map<String,Object> x,long finished){
        ActionGuard g=a.guard;
        if(!productTypeReadAttempt(a)||a.action.toolChildOrigin!=null||a.before!=current||pending!=null
                ||g==null||g.action!=a.action||g.frame!=a.before.frame||x==null)return false;
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation"))||!Boolean.FALSE.equals(x.get("retired"))
                ||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.TRUE.equals(x.get("effect_entered"))||!Boolean.TRUE.equals(x.get("effect_returned"))
                ||!Boolean.TRUE.equals(x.get("api_accepted"))||!Boolean.TRUE.equals(x.get("worker_drained"))
                ||!Boolean.TRUE.equals(x.get("callback_published"))||!Boolean.TRUE.equals(x.get("callback_authority_current"))
                ||!Boolean.FALSE.equals(x.get("automatic_redispatch")))return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),drained=executionNumber(x,"worker_drained_elapsed_ms");
        if(queued<a.started||queued<g.issued||g.deadline<=queued||g.deadline-queued>8000
                ||executionNumber(x,"deadline_elapsed_ms")!=g.deadline||drained<queued||drained>finished||finished>=g.deadline)return false;
        Object raw=x.get("native_action_guard");if(!(raw instanceof Map<?,?>))return false;
        Map<?,?> guard=(Map<?,?>)raw;
        return a.purpose.equals(guard.get("purpose"))&&a.run.equals(guard.get("model_run_id"))
                &&g.actionSha.equals(guard.get("action_sha256"))&&guard.containsKey("query_history_sha256")
                &&g.historySha==null&&guard.get("query_history_sha256")==null
                &&executionNumber(guard,"attempt_started_elapsed_ms")==a.started
                &&executionNumber(guard,"issued_elapsed_ms")==g.issued&&executionNumber(guard,"deadline_elapsed_ms")==g.deadline
                &&executionNumber(guard,"state")==1&&Boolean.TRUE.equals(guard.get("single_atomic_claim"))
                &&g.consumeEnteredOutcome(x);
    }
    /** Service lifetime facts bound to this exact private Attempt; no JSON/model claim supplies authority. */
    private boolean provedUnenteredAction(Attempt a,Map<String,Object> x,long finished){
        if(a.before!=current||pending!=null||x==null)return false;
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation")))return false;
        if(!Boolean.FALSE.equals(x.get("retired"))||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.FALSE.equals(x.get("effect_entered"))||!Boolean.FALSE.equals(x.get("effect_returned"))
                ||!x.containsKey("api_accepted")||x.get("api_accepted")!=null
                ||!Boolean.TRUE.equals(x.get("worker_drained"))||!Boolean.TRUE.equals(x.get("callback_published"))
                ||!Boolean.TRUE.equals(x.get("callback_authority_current"))||!Boolean.FALSE.equals(x.get("automatic_redispatch")))return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),drained=executionNumber(x,"worker_drained_elapsed_ms");
        long deadline=executionNumber(x,"deadline_elapsed_ms");
        return queued>=a.started&&deadline>queued&&deadline-queued<=8000
                &&drained>=queued&&drained<=finished&&finished<deadline;
    }
    /** Release only this exact visible date proposal when its serial worker is
     * proved drained before entering an effect. This cannot retry an unknown or
     * entered action, replenish an action/query/login budget, or create a query
     * proof; the caller journals before release and requires a new observation. */
    private boolean provedUnenteredDateNavigation(Attempt a,Map<String,Object> x,long finished){
        return a.guard==null&&a.date!=null&&a.flight!=null&&NativeCtripFlightPage.RESULTS.equals(a.flight.phase)
                &&lastQueryProof!=null&&lastQueryDate!=null&&dateAttempts.contains(a.date)
                &&("navigate_departure_date:"+a.date).equals(a.purpose)&&"click".equals(a.action.action)
                &&a.purpose.equals(a.before.purposes.get(a.action.nodeId))
                &&a.date.equals(a.flight.resolvedDates(lastQueryDate).get(a.action.nodeId))
                &&provedUnenteredAction(a,x,finished)&&x.get("native_action_guard")==null;
    }
    /** The actual filled search button can be proposed again only after the
     * original serial worker proves it never entered an effect. The action budget
     * remains spent; the caller persists this outcome and requires a fresh frame. */
    private boolean provedUnenteredProductQuery(Attempt a,Map<String,Object> x,long finished,boolean guardedRecovery){
        return a.product!=null&&"search_submit".equals(a.product.phase)
                &&"submit_product_query".equals(a.purpose)&&"click".equals(a.action.action)&&a.action.toolChildOrigin==null
                &&NativeAppGoal.XIAOMI_PACKAGE.equals(goal.packageName)&&productQueryAttempted
                &&productQueryProof==null&&productOpenProof==null&&a.before.clickIds.contains(a.action.nodeId)
                &&a.purpose.equals(a.before.purposes.get(a.action.nodeId))
                &&(a.guard==null&&provedUnenteredAction(a,x,finished)&&x.get("native_action_guard")==null
                    ||a.guard!=null&&guardedRecovery);
    }
    private boolean provedUnenteredGuardedAction(Attempt a,Map<String,Object> x,long finished){
        ActionGuard g=a.guard;
        if(!java.util.Arrays.asList(NativeActionSnapshotCheck.OPEN,NativeActionSnapshotCheck.YEAR,
                NativeActionSnapshotCheck.QUERY,NativeActionSnapshotCheck.SEARCH,NativeActionSnapshotCheck.SEARCH_ICON,
                NativeActionSnapshotCheck.SUBMIT_QUERY).contains(a.purpose)
                ||g==null||g.action!=a.action||g.frame!=a.before.frame||!provedUnenteredAction(a,x,finished))return false;
        if(executionNumber(x,"queued_elapsed_ms")<g.issued||executionNumber(x,"deadline_elapsed_ms")!=g.deadline)return false;
        Object raw=x.get("native_action_guard");if(!(raw instanceof Map<?,?>))return false;
        Map<?,?> guard=(Map<?,?>)raw;
        return a.purpose.equals(guard.get("purpose"))&&a.run.equals(guard.get("model_run_id"))
                &&g.actionSha.equals(guard.get("action_sha256"))&&guard.containsKey("query_history_sha256")
                &&java.util.Objects.equals(g.historySha,guard.get("query_history_sha256"))
                &&executionNumber(guard,"attempt_started_elapsed_ms")==a.started
                &&executionNumber(guard,"issued_elapsed_ms")==g.issued&&executionNumber(guard,"deadline_elapsed_ms")==g.deadline
                &&executionNumber(guard,"state")==0&&Boolean.TRUE.equals(guard.get("single_atomic_claim"))
                &&g.consumeUnenteredOutcome(x);
    }
    private void requireReobservationAfterReleasedReservation(Attempt a,long finished){
        reservationReobserveId=a.before.frame.observationId;reservationReobserveAfter=finished;
    }
    private static long executionNumber(Map<?,?> value,String key){
        Object number=value.get(key);return number instanceof Long||number instanceof Integer?((Number)number).longValue():-1;
    }
    private boolean provedReturnedCityProbe(Attempt a,Map<String,Object> x,long finished){
        NativeCtripCityProbe.Offer offer=cityProbeOffer;
        if(!goal.ctripCityProbeRequested()||!cityProbeSpent||offer==null||offer.before!=a.before.frame
                ||a.before!=current||pending!=null||x==null||!offer.purpose.equals(a.purpose))return false;
        offer.requireDecision(a.before.frame,a.action);
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation")))return false;
        for(String key:java.util.Arrays.asList("effect_entered","effect_returned","api_accepted","worker_drained",
                "callback_published","callback_authority_current"))if(!Boolean.TRUE.equals(x.get(key)))return false;
        if(!Boolean.FALSE.equals(x.get("retired"))||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.FALSE.equals(x.get("automatic_redispatch")))return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),deadline=executionNumber(x,"deadline_elapsed_ms");
        long drained=executionNumber(x,"worker_drained_elapsed_ms");
        if(queued<a.started||deadline<=queued||deadline-queued>8000||drained<queued||drained>finished||finished>=deadline)return false;
        ActionGuard g=a.guard;Object raw=x.get("native_action_guard");
        if(g==null||g.action!=a.action||g.frame!=a.before.frame||!(raw instanceof Map<?,?>)
                ||queued<g.issued||deadline!=g.deadline||g.queryHistory==null
                ||!offer.evidence().equals(g.queryHistory.get("city_probe_offer"))
                ||!Boolean.TRUE.equals(g.queryHistory.get("city_field_attempt_already_spent")))return false;
        Map<?,?> guard=(Map<?,?>)raw;
        return a.purpose.equals(guard.get("purpose"))&&a.run.equals(guard.get("model_run_id"))
                &&g.actionSha.equals(guard.get("action_sha256"))&&g.historySha.equals(guard.get("query_history_sha256"))
                &&executionNumber(guard,"attempt_started_elapsed_ms")==a.started
                &&executionNumber(guard,"issued_elapsed_ms")==g.issued&&executionNumber(guard,"deadline_elapsed_ms")==g.deadline
                &&executionNumber(guard,"state")==1&&Boolean.TRUE.equals(guard.get("single_atomic_claim"))
                &&g.consumeEnteredOutcome(x);
    }
    private boolean provedReturnedOrderPreview(Attempt a,Map<String,Object> x,long finished){
        if(!NativeActionSnapshotCheck.orderPreviewPurpose(a.purpose))return false;
        NativeXiaomiOrderPreviewProtocol.Offer offer=a.before.orderPreview;
        if(offer==null||offer!=orderPreviewOffer||orderPreviewProtocol==null||offer.protocol!=orderPreviewProtocol
                ||a.before!=current||pending!=null||x==null||!a.purpose.equals(offer.purpose))return false;
        requireOrderPreviewLifetime(finished);
        offer.requireDecision(a.action.observationId,a.action.packageName,a.action.action,a.action.nodeId,a.action.nodeLabel,a.action.text);
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation")))return false;
        for(String key:java.util.Arrays.asList("effect_entered","effect_returned","api_accepted","worker_drained",
                "callback_published","callback_authority_current"))if(!Boolean.TRUE.equals(x.get(key)))return false;
        if(!Boolean.FALSE.equals(x.get("retired"))||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.FALSE.equals(x.get("automatic_redispatch")))return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),deadline=executionNumber(x,"deadline_elapsed_ms");
        long drained=executionNumber(x,"worker_drained_elapsed_ms");
        if(queued<a.started||deadline<=queued||deadline-queued>8000||drained<queued||drained>finished||finished>=deadline)return false;
        ActionGuard guard=a.guard;Object raw=x.get("native_action_guard");
        if(guard==null||guard.action!=a.action||guard.frame!=a.before.frame||!(raw instanceof Map<?,?>)
                ||queued<guard.issued||deadline!=guard.deadline||!offer.evidence().equals(guard.queryHistory)
                ||!attemptActionSha(a).equals(guard.actionSha)
                ||!NativeAppEvidence.fingerprint(offer.evidence()).equals(guard.historySha))return false;
        Map<?,?> proof=(Map<?,?>)raw;
        return a.purpose.equals(proof.get("purpose"))&&a.run.equals(proof.get("model_run_id"))
                &&guard.actionSha.equals(proof.get("action_sha256"))&&guard.historySha.equals(proof.get("query_history_sha256"))
                &&executionNumber(proof,"attempt_started_elapsed_ms")==a.started
                &&executionNumber(proof,"issued_elapsed_ms")==guard.issued&&executionNumber(proof,"deadline_elapsed_ms")==guard.deadline
                &&executionNumber(proof,"state")==1&&Boolean.TRUE.equals(proof.get("single_atomic_claim"))
                &&guard.consumeEnteredOutcome(x);
    }
    private boolean provedReturnedPreview(Attempt a,Map<String,Object> x,long finished){
        NativeXiaomiPreviewNavigation.Offer offer=a.before.preview;
        if(offer==null||offer!=previewOffer||a.before!=current||pending!=null||x==null
                ||previewQueryHistory==null||previewOpenHistory==null||!offer.purpose.equals(a.purpose))return false;
        offer.requireDecision(a.before.frame,a.action);
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation")))return false;
        for(String key:java.util.Arrays.asList("effect_entered","effect_returned","api_accepted","worker_drained",
                "callback_published","callback_authority_current"))if(!Boolean.TRUE.equals(x.get(key)))return false;
        if(!Boolean.FALSE.equals(x.get("retired"))||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.FALSE.equals(x.get("automatic_redispatch")))return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),deadline=executionNumber(x,"deadline_elapsed_ms");
        long drained=executionNumber(x,"worker_drained_elapsed_ms");
        if(queued<a.started||deadline<=queued||deadline-queued>8000||drained<queued||drained>finished||finished>=deadline)return false;
        if(offer.scroll())return a.guard==null&&x.get("native_action_guard")==null;
        ActionGuard g=a.guard;Object raw=x.get("native_action_guard");
        if(!previewEntrySpent||g==null||g.action!=a.action||g.frame!=a.before.frame||!(raw instanceof Map<?,?>)
                ||queued<g.issued||deadline!=g.deadline)return false;
        Map<?,?> guard=(Map<?,?>)raw;
        return a.purpose.equals(guard.get("purpose"))&&a.run.equals(guard.get("model_run_id"))
                &&g.actionSha.equals(guard.get("action_sha256"))&&offer.historySha.equals(g.historySha)
                &&g.historySha.equals(guard.get("query_history_sha256"))
                &&executionNumber(guard,"attempt_started_elapsed_ms")==a.started
                &&executionNumber(guard,"issued_elapsed_ms")==g.issued&&executionNumber(guard,"deadline_elapsed_ms")==g.deadline
                &&executionNumber(guard,"state")==1&&Boolean.TRUE.equals(guard.get("single_atomic_claim"))
                &&g.consumeEnteredOutcome(x);
    }
    private boolean provedReturnedDetailScroll(Attempt a,Map<String,Object> x,long finished){
        if(!detailScrollReserved||detailScrollOffer==null||a.before.detailScroll!=detailScrollOffer
                ||a.before!=current||a.guard!=null||pending!=null||x==null
                ||detailScrollQueryHistory==null||detailScrollOpenHistory==null
                ||!NativeXiaomiDetailScroll.PURPOSE.equals(a.purpose)||!"scroll".equals(a.action.action))return false;
        detailScrollOffer.requireDecision(a.before.frame,a.action);
        if(!"hepta.action-execution.v1".equals(x.get("schema"))||!"serial_action_worker".equals(x.get("execution_kind"))
                ||!(x.get("operation_id") instanceof String)||!NativeAppEvidence.id((String)x.get("operation_id"))
                ||!taskId.equals(x.get("task_id"))||!a.run.equals(x.get("model_run_id"))
                ||!a.before.frame.observationId.equals(x.get("observation_id"))
                ||!authorization.authorization.sha256.equals(x.get("authorization_sha256"))
                ||executionNumber(x,"window_id")!=a.before.frame.windowId||executionNumber(x,"display_id")!=displayId
                ||!generation.equals(x.get("background_generation"))||x.get("native_action_guard")!=null)return false;
        for(String key:java.util.Arrays.asList("effect_entered","effect_returned","api_accepted","worker_drained",
                "callback_published","callback_authority_current"))if(!Boolean.TRUE.equals(x.get(key)))return false;
        if(!Boolean.FALSE.equals(x.get("retired"))||!x.containsKey("retirement_reason")||x.get("retirement_reason")!=null
                ||!Boolean.FALSE.equals(x.get("automatic_redispatch")))return false;
        long queued=executionNumber(x,"queued_elapsed_ms"),deadline=executionNumber(x,"deadline_elapsed_ms");
        long drained=executionNumber(x,"worker_drained_elapsed_ms");
        return queued>=a.started&&deadline>queued&&deadline-queued<=8000&&drained>=queued&&drained<=finished&&finished<deadline;
    }
    private boolean awaitEmptyOrderPreviewDestination(Attempt attempt,NativeAppEvidence.Frame frame,long now){
        if(frame.capture!=null||frame.pixelNativeCensus!=null||!frame.nodes.isEmpty())return false;
        need(orderPreviewProtocol.phase()==NativeXiaomiOrderPreviewProtocol.Phase.AWAITING_CONFIRMATION
                &&ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)
                &&frame.collectionComplete&&!frame.nodesTruncated&&frame.metadataObserved&&frame.windowType==1
                &&frame.left==0&&frame.top==0&&frame.right==frame.width&&frame.bottom==frame.height
                &&frame.profileWindow!=null&&attempt.before.frame.profileWindow!=null
                &&NativeAppEvidence.sameProfileOwner(attempt.before.frame.profileWindow,frame.profileWindow)
                &&!frame.observationId.equals(attempt.before.frame.observationId)
                &&frame.capturedElapsedMs>attempt.finished&&now>=frame.capturedElapsedMs,
                "empty checkout wait requires the same owned complete new pixel publication");
        long originalDeadline=pendingObservationDeadline(attempt);
        need(now<originalDeadline,"empty checkout read reached the original transition deadline");
        frame.profileWindow.requireMatches(installed.profileTarget,generation,displayId,frame.windowId,
                attempt.before.frame.profileWindow.taskId,now);
        return true;
    }


    private void advancePending(NativeAppEvidence.Frame frame)throws Exception{
        Attempt a=pending;need(a!=null&&a.receipt!=null&&frame.capturedElapsedMs>=a.finished,"post-action native frame precedes outcome");
        if(frame.capturedElapsedMs-a.finished>OBSERVED_TRANSITION_MS){invalidate("actual_native_transition_observation_deadline");return;}
        boolean complete=false;Map<String,Object> proof=NativeAppEvidence.map();proof.put("attempt",a.evidence());proof.put("after",frame.evidence());
        if(a.before.orderPreview!=null){
            need(orderPreviewOffer==a.before.orderPreview&&orderPreviewProtocol!=null
                    &&NativeXiaomiOrderPreviewProtocol.OPEN_CONFIRMATION.equals(a.purpose)
                    &&Boolean.TRUE.equals(a.receipt.get("order_preview_effect_and_drain_verified")),
                    "only the original drained SKU-entry effect can advance");
            if(orderPreviewReadOnlyWait!=null)orderPreviewReadOnlyWait.observed(a,frame);
            if(frame.capture==null&&frame.pixelNativeCensus==null&&frame.nodes.isEmpty()
                    &&awaitEmptyOrderPreviewDestination(a,frame,confirmationNow(frame))){
                if(orderPreviewReadOnlyWait!=null&&orderPreviewReadOnlyWait.additionalReads>=2){
                    invalidate("original_checkout_read_only_budget_exhausted_without_complete_page");live();
                }
                return;
            }
            complete=advanceConfirmation(a,frame,proof);
        }else if(NativeActionSnapshotCheck.cityProbePurpose(a.purpose)){
            need(cityProbeSpent&&cityProbeOffer!=null&&cityProbeOffer.before==a.before.frame
                    &&Boolean.TRUE.equals(a.receipt.get("city_probe_effect_and_drain_verified")),
                    "only the original durable city diagnostic effect can advance");
            Map<String,Object> observed=NativeCtripCityProbe.capturedAfter(cityProbeOffer,frame,a.finished);
            proof.put("city_field_navigation",observed);proof.put("business_transition_verified",false);
            proof.put("query_or_result_proof_created",false);proof.put("city_selection_verified",false);
            cityProbeObserved=NativeAppEvidence.immutableMap(proof);cityProbeAfter=frame;complete=true;
        }else if(a.before.preview!=null){
            need(previewOffer==a.before.preview&&Boolean.TRUE.equals(a.receipt.get("preview_effect_and_drain_verified")),
                    "only the durable original model selector outcome can advance");
            Map<String,Object> observed=NativeXiaomiPreviewNavigation.capturedAfter(previewOffer,frame,a.finished);
            proof.put("historical_query",previewQueryHistory);proof.put("historical_card_detail",previewOpenHistory);
            proof.put("model_selector_navigation",observed);proof.put("business_transition_verified",false);
            proof.put("query_or_result_proof_created",false);proof.put("selected_sku_quantity_confirmation_verified",false);
            previewObserved=NativeAppEvidence.immutableMap(proof);previewAfter=frame;complete=true;
            if(!previewOffer.scroll())previewPageAfter=frame;
        }else if(NativeXiaomiDetailScroll.PURPOSE.equals(a.purpose)){
            need(detailScrollReserved&&detailScrollOffer==a.before.detailScroll
                    &&Boolean.TRUE.equals(a.receipt.get("detail_scroll_effect_and_drain_verified")),
                    "only the durable original detail-scroll outcome can advance");
            Map<String,Object> observed=NativeXiaomiDetailScroll.capturedAfter(detailScrollOffer,frame,a.finished);
            proof.put("historical_query",detailScrollQueryHistory);proof.put("historical_card_detail",detailScrollOpenHistory);
            proof.put("detail_disclosure",observed);proof.put("business_transition_verified",false);
            proof.put("query_or_result_proof_created",false);proof.put("sku_panel_opened",false);
            detailScrollObserved=NativeAppEvidence.immutableMap(proof);detailScrollAfter=frame;complete=true;
        }else if(flight!=null){
            String p=a.purpose;
            if("inspect_departure_year".equals(p)&&NativeCtripFlightPage.CALENDAR.equals(flight.phase)&&a.flight.form!=null){
                LocalDate proposed=null;Map<String,Object> header=null;
                for(Map<String,Object> m:flight.calendarMonths)if(((Integer)m.get("month")).intValue()==a.flight.form.month){
                    need(proposed==null,"calendar has ambiguous source year for the selected form month");
                    proposed=LocalDate.of(((Integer)m.get("year")).intValue(),a.flight.form.month,a.flight.form.day);header=m;}
                need(proposed!=null&&flight.calendarYearHeadersAdmitted()&&flight.calendarYearHeaderAdmitted(header),
                        "actual same-month calendar title required");
                proof.put("calendar_month_header",header);proof.put("form_before",a.flight.form.evidence());proof.put("year_source","actual_native_calendar_month_title_after_model_date_control");
                proof.put("owner_year_used_as_observed_value",false);calendarProposedDate=proposed;calendarInspection=NativeAppEvidence.immutableMap(proof);complete=true;
            }else if("return_from_calendar".equals(p)&&NativeCtripFlightPage.FORM.equals(flight.phase)){
                if(calendarProposedDate!=null&&calendarInspection!=null&&flight.form.matches(calendarProposedDate)){
                    proof.put("inspection",calendarInspection);proof.put("form_after",flight.form.evidence());proof.put("proved_departure_date",calendarProposedDate.toString());
                    calendarYearProof=NativeAppEvidence.immutableMap(proof);confirmedFormDate=calendarProposedDate;
                }
                calendarProposedDate=null;calendarInspection=null;complete=true;
            }else if("query_observed_form".equals(p)&&NativeCtripFlightPage.RESULTS.equals(flight.phase)&&a.date.equals(flight.displayedMonthDay(a.date))){
                proof.put("calendar_year_round_trip",calendarYearProof);proof.put("query_form",a.flight.form.evidence());proof.put("query_date",a.date.toString());
                if(installed.profileTarget!=null&&a.before.frame.profileWindow!=null&&frame.profileWindow!=null
                        &&NativeAppEvidence.sameProfileOwner(a.before.frame.profileWindow,frame.profileWindow)
                        &&calendarYearProof!=null&&goal.departureDate.equals(a.date)){
                    Map<String,Object> minimum=flight.calendarMinimum(goal,a.date);
                    if(minimum!=null)proof.put("displayed_calendar_minimum",minimum);
                }
                proof.put("result_date_strip",dateEvidence(flight));lastQueryDate=a.date;lastQueryProof=NativeAppEvidence.immutableMap(proof);complete=true;
            }else if(p!=null&&p.startsWith("navigate_departure_date:")&&NativeCtripFlightPage.RESULTS.equals(flight.phase)
                    &&a.date.equals(flight.displayedMonthDay(lastQueryDate))){proof.put("actual_result_date_strip",dateEvidence(flight));proof.put("proved_date",a.date.toString());complete=true;}
            else if("verify_form_after_result_date".equals(p)&&NativeCtripFlightPage.FORM.equals(flight.phase)){
                confirmedFormDate=a.date!=null&&calendarYearProof!=null&&flight.form.matches(a.date)?a.date:null;
                proof.put("form_after",flight.form.evidence());proof.put("proved_departure_date",confirmedFormDate==null?null:confirmedFormDate.toString());complete=true;
            }else if(NativeCtripFlightPage.LOGIN_EXIT.equals(p)&&a.flight!=null
                    &&NativeCtripFlightPage.LOGIN_REQUIRED.equals(a.flight.phase)&&NativeCtripFlightPage.RESULTS.equals(flight.phase)
                    &&a.date!=null&&a.date.equals(lastQueryDate)&&lastQueryProof!=null
                    &&a.date.equals(flight.displayedMonthDay(a.date))
                    &&NativeAppEvidence.sameProfileOwner(a.before.frame.profileWindow,frame.profileWindow)){
                proof.put("navigation_only",true);proof.put("query_or_result_proof_created",false);
                proof.put("prior_actual_query_proof_sha256",NativeAppEvidence.fingerprint(lastQueryProof));
                proof.put("returned_query_date",a.date.toString());complete=true;
            }else if(NativeCtripFlightPage.LOGIN_EXIT.equals(p)&&a.flight!=null
                    &&NativeCtripFlightPage.LOGIN_REQUIRED.equals(a.flight.phase)&&NativeCtripFlightPage.FORM.equals(flight.phase)
                    &&installed.profileTarget!=null&&frame.capture!=null&&frame.capture.nativeText()
                    &&frame.metadataObserved&&frame.windowType==1&&frame.collectionComplete&&!frame.nodesTruncated
                    &&a.date!=null&&a.date.equals(lastQueryDate)&&lastQueryProof!=null&&flight.form.matches(a.date)
                    &&NativeAppEvidence.sameProfileOwner(a.before.frame.profileWindow,frame.profileWindow)){
                // The full typed post-effect census proves only where the one
                // return arrived. It does not promote history to current result
                // authority, renew a clock, or reset any proposal/query budget.
                proof.put("navigation_only",true);proof.put("query_or_result_proof_created",false);
                proof.put("business_transition_verified",false);proof.put("login_exit_ended_without_target_result",true);
                proof.put("actual_return_destination",NativeCtripFlightPage.FORM);proof.put("form_after",flight.form.evidence());
                proof.put("prior_actual_query_proof_sha256",NativeAppEvidence.fingerprint(lastQueryProof));
                proof.put("returned_form_date",a.date.toString());flightLoginReturnedToForm=true;complete=true;
            }else if(NativeCtripFlightPage.CLOSE_PROMOTION.equals(p)&&flightPromotionCloseAttempted
                    &&a.flight!=null&&NativeCtripFlightPage.PROMOTION.equals(a.flight.phase)
                    &&(NativeCtripFlightPage.HOME.equals(flight.phase)||NativeCtripFlightPage.FORM.equals(flight.phase))
                    &&(frame.capture==null||!frame.capture.formHistory())&&frame.capturedElapsedMs>a.finished
                    &&!a.before.frame.observationId.equals(frame.observationId)&&a.before.frame.profileWindow!=null
                    &&NativeAppEvidence.sameProfileOwner(a.before.frame.profileWindow,frame.profileWindow)){
                proof.put("navigation_only",true);proof.put("actual_return_destination",flight.phase);
                proof.put("query_or_result_proof_created",false);proof.put("business_transition_verified",false);complete=true;
            }else if("open_flight_form".equals(p)&&NativeCtripFlightPage.FORM.equals(flight.phase))complete=true;
            else if("dismiss_research_sheet".equals(p)&&!NativeCtripFlightPage.OVERLAY.equals(flight.phase)&&!NativeCtripFlightPage.UNAVAILABLE.equals(flight.phase))complete=true;
        }else{
            if(NativeXiaomiProductPage.LOGIN.equals(product.phase)&&!NativeXiaomiProductPage.DECLINE_LOCATION.equals(a.purpose)){
                proof.put("login_interrupted_navigation",true);proof.put("business_transition_verified",false);
                proof.put("query_or_result_proof_created",false);complete=true;
            }else if(NativeXiaomiProductPage.LOGIN_EXIT.equals(a.purpose)&&a.product!=null
                    &&NativeXiaomiProductPage.LOGIN.equals(a.product.phase)&&("home_search".equals(product.phase)||productSearchInput())){
                if(typedSearchLoginObserved!=null){
                    if(productSearchInput())searchNavigationObserved=true;
                    else if(searchUsedWideEntry)productWideSearchReturnedHome=true;
                }
                proof.put("actual_return_destination",product.phase);
                proof.put("navigation_only",true);proof.put("query_or_result_proof_created",false);complete=true;
            }else if(("dismiss_image_modal_once".equals(a.purpose)||NativeXiaomiImageModalClose.PURPOSE.equals(a.purpose))&&a.product!=null
                    &&NativeXiaomiProductPage.IMAGE_MODAL.equals(a.product.phase)&&"home_search".equals(product.phase)){
                proof.put("navigation_only",true);proof.put("query_or_result_proof_created",false);
                proof.put("modal_dismissal_action",a.action.action);
                proof.put("model_visible_close_selection",NativeXiaomiImageModalClose.PURPOSE.equals(a.purpose));complete=true;
            }else if(NativeXiaomiProductPage.DECLINE_LOCATION.equals(a.purpose)&&a.product!=null
                    &&NativeXiaomiProductPage.OPTIONAL_LOCATION.equals(a.product.phase)&&"home_search".equals(product.phase)){
                proof.put("navigation_only",true);proof.put("query_or_result_proof_created",false);
                proof.put("optional_location_decline_observed",true);proof.put("system_permission_result_claimed",false);complete=true;
            }else if(("submit_exact_suggestion".equals(a.purpose)||"submit_product_query".equals(a.purpose))&&product.quote!=null&&"search_card".equals(product.quote.kind)){
                proof.put("search_result_quote",product.quote.evidence());productQueryProof=NativeAppEvidence.immutableMap(proof);complete=true;
            }else if("open_exact_product".equals(a.purpose)&&product.quote!=null&&"detail_display".equals(product.quote.kind)){
                need(productQueryProof!=null&&a.product.quote!=null&&"search_card".equals(a.product.quote.kind)
                        &&a.product.quote.amountDecimal.equals(product.quote.amountDecimal)&&a.product.quote.currency.equals(product.quote.currency),"same queried product/card and displayed price required");
                proof.put("query",productQueryProof);proof.put("search_card",a.product.quote.evidence());proof.put("detail",product.quote.evidence());
                productOpenProof=NativeAppEvidence.immutableMap(proof);productSemantic=product.quote.semanticFingerprint;complete=true;
            }else if(a.product!=null&&"home_search".equals(a.product.phase)
                    &&(NativeActionSnapshotCheck.SEARCH.equals(a.purpose)
                    ||NativeXiaomiProductPage.SEARCH_ICON.equals(a.purpose)&&a.product.searchIconNavigationCandidate)){
                complete=java.util.Arrays.asList("search_input","search_submit","search_suggestion").contains(product.phase);
                if(complete){
                    if(typedSearchLoginObserved!=null)searchNavigationObserved=true;
                    proof.put("navigation_only",true);proof.put("fresh_search_contract_phase",product.phase);
                    proof.put("query_or_result_proof_created",false);proof.put("business_transition_verified",false);
                }
            }else if("set_product_query".equals(a.purpose)||"return_to_owned_product_search".equals(a.purpose)){
                complete=!"unrecognized_native_page".equals(product.phase)&&!"observation_unavailable".equals(product.phase)
                        &&!NativeXiaomiProductPage.HOME_LOADING.equals(product.phase);
            }
        }
        if(complete){transitions.add(NativeAppEvidence.immutableMap(proof));pending=null;}
    }
    private static List<Map<String,Object>> dateEvidence(NativeCtripFlightPage.Page page){List<Map<String,Object>> out=new ArrayList<Map<String,Object>>();for(NativeCtripFlightPage.DateCell d:page.dates)out.add(d.evidence());return out;}
    private Map<String,Object> flightResult(NativeAppEvidence.Frame f){
        Map<String,Object> comparison=goal.requestsLowestVerifiedDisplayedFare()?flight.lowestVerifiedDisplayedFare(goal,lastQueryDate):null;
        if(goal.requestsLowestVerifiedDisplayedFare()&&comparison==null)return null;
        Map<String,Object> out=resultBase(f,"hepta.native-ctrip-displayed-flight-result.v1");out.put("from_city",goal.fromCity);out.put("to_city",goal.toCity);
        out.put("departure_date",goal.departureDate.toString());out.put("adults",1);out.put("children",0);out.put("infants",0);
        out.put("calendar_year_round_trip",calendarYearProof);out.put("same_task_target_date_explicit_query",lastQueryProof);
        out.put("current_date_strip",dateEvidence(flight));List<Map<String,Object>> cards=new ArrayList<Map<String,Object>>();for(NativeCtripFlightPage.Quote q:flight.quotes)cards.add(q.evidence());out.put("displayed_cards",cards);
        out.put("tax_and_fee_status","not_stated_in_observed_card");out.put("lowest_of_all_flights_claimed",false);out.put("availability_or_checkout_price_verified",false);
        if(comparison!=null)out.put("requested_price_comparison",comparison);
        StringBuilder s=new StringBuilder("携程原生应用当前展示 ").append(goal.departureDate).append(' ').append(goal.fromCity).append("到").append(goal.toCity).append("，1名成人经济舱：");
        for(int i=0;i<Math.min(3,flight.quotes.size());i++){NativeCtripFlightPage.Quote q=flight.quotes.get(i);if(i>0)s.append("；");s.append(q.flightNumber).append(' ').append(q.departureTime).append('–').append(q.arrivalTime).append(' ').append(q.departureAirport).append('→').append(q.arrivalAirport).append("，人民币").append(q.amountDecimal).append("元");if(!q.displayTags.isEmpty())s.append("，").append(q.displayTags);}
        if(comparison!=null)s.append("。本次查询当前可验证的 ").append(comparison.get("compared_card_count"))
                .append(" 条完整显示报价中，最低为人民币 ").append(comparison.get("minimum_displayed_amount_decimal"))
                .append(" 元，对应航班 ").append(comparison.get("lowest_flight_numbers"))
                .append("；未遍历全部结果，未把条件不完整的卡片作为有效报价");
        s.append("。这是所见航班卡报价；税费及最终结算价未在本次观测中确认。");out.put("display_summary",s.toString());return out;
    }
    private Map<String,Object> budgetReview(NativeAppEvidence.Frame frame){
        NativeAppEvidence.need(goal.orderPreview!=null&&goal.orderPreview.quantity==1
                &&installed.profileTarget!=null&&frame.profileWindow!=null&&productQueryProof!=null&&productOpenProof!=null
                &&"detail_display".equals(product.quote.kind)&&"CNY".equals(product.quote.currency),"bound native product detail required");
        Map<String,Object> review=NativeAppEvidence.map();
        review.put("schema","hepta.native-xiaomi-order-price-review.v1");review.put("task_id",taskId);
        review.put("owner_sha256",goal.ownerSha256);review.put("execution_target_sha256",target.targetSha256);
        review.put("authorization_sha256",authorization.authorization.sha256);review.put("observation_id",frame.observationId);
        review.put("phone_observation_record_sha256",frame.sourceRecordSha);review.put("model",goal.productModel);
        review.put("owner_order_preview",goal.orderPreview.evidence());review.put("detail_quote",product.quote.evidence());
        review.put("actual_query_and_card_navigation_sha256",NativeAppEvidence.fingerprint(productOpenProof));
        int comparison=new java.math.BigDecimal(product.quote.amountDecimal).compareTo(new java.math.BigDecimal(goal.orderPreview.capYuan));
        review.put("displayed_unit_price_against_budget",comparison>0?"above":comparison<0?"below":"equal");
        review.put("selected_variant_verified",false);review.put("quantity_verified",false);review.put("checkout_total_verified",false);
        review.put("confirmation_page_reached",false);review.put("order_submitted",false);review.put("payment_dispatched",false);
        review.put("message",NativeAppGoal.OrderPreview.describe(product.quote.amountDecimal,goal.orderPreview.capYuan,goal.orderPreview.requestedVariant));
        return NativeAppEvidence.immutableMap(review);
    }
    private Map<String,Object> productResult(NativeAppEvidence.Frame f){Map<String,Object> out=resultBase(f,"hepta.native-xiaomi-displayed-product-price.v1");
        out.put("model",goal.productModel);out.put("actual_query_and_card_navigation",productOpenProof);out.put("detail_quote",product.quote.evidence());
        out.put("display_summary","小米商城原生应用当前展示 "+product.quote.modelRaw+"：人民币"+product.quote.amountDecimal+"元。已从本次搜索结果进入同商品详情核对；未下单，最终结算和库存未确认。");return out;}
    private Map<String,Object> resultBase(NativeAppEvidence.Frame f,String schema){Map<String,Object> e=base();e.put("schema",schema);e.put("goal",goal.evidence());
        e.put("installed_app",installed.evidence());e.put("current_frame",f.evidence());e.put("business_verified_before_terminal",false);e.put("external_model",false);return e;}
    private Map<String,Object> progress(){Map<String,Object> e=NativeAppEvidence.map();e.put("actual_model_actions",ordinal);e.put("typed_search_navigation_observed",searchNavigationObserved);e.put("typed_search_login_observed",typedSearchLoginObserved);e.put("typed_search_navigation_pending",searchPlanning!=null&&!searchNavigationObserved&&typedSearchLoginObserved==null);e.put("calendar_year_proved",calendarYearProof!=null);
        e.put("proved_form_date",confirmedFormDate==null?null:confirmedFormDate.toString());e.put("last_query_date",lastQueryDate==null?null:lastQueryDate.toString());
        List<String> dates=new ArrayList<String>();for(LocalDate d:queryAttempts)dates.add(d.toString());e.put("explicit_query_attempt_dates",dates);
        e.put("product_modal_exit_attempted",productModalExitAttempted);
        e.put("product_login_exit_reserved",productLoginExitReserved);
        e.put("product_login_proposal_observation",productLoginProposalObservation);
        e.put("flight_promotion_close_attempted",flightPromotionCloseAttempted);
        e.put("flight_login_exit_attempted",flightLoginExitAttempted);e.put("flight_login_returned_to_form",flightLoginReturnedToForm);
        e.put("flight_login_proposal_observation",flightLoginProposalObservation);
        e.put("product_home_loading_since_elapsed_ms",productHomeLoadingSince<0?null:Long.valueOf(productHomeLoadingSince));
        e.put("product_home_loading_wait_attempts",productHomeLoadingWaits);
        if(detailScrollReserved){e.put("detail_scroll_attempt_spent",true);e.put("detail_scroll_observed",detailScrollObserved);
            e.put("detail_scroll_has_order_completion_authority",false);}
        if(previewOffer!=null){e.put("preview_additional_scroll_attempts_spent",previewScrollAttempts);
            e.put("preview_selector_entry_attempt_spent",previewEntrySpent);e.put("preview_navigation_observed",previewObserved);
            e.put("preview_sku_variant_quantity_confirmation_verified",false);}
        if(orderPreviewEntry!=null){e.put("ordinary_order_preview_entry",orderPreviewEntry);
            e.put("order_preview_protocol_phase",orderPreviewProtocol.phase().name().toLowerCase(java.util.Locale.ROOT));
            e.put("order_preview_semantic_page_contract_verified",false);
            e.put("actual_sku_page",orderPreviewSku==null?null:orderPreviewSku.evidence());
            e.put("sku_reader_refusal",orderPreviewSkuRefusal);e.put("checkout_destination_capture",orderPreviewDestinationCapture);
            e.put("confirmation_reader_refusal",orderPreviewConfirmationRefusal);
            e.put("confirmation_transition_seal",orderPreviewConfirmationSealEvidence);
            e.put("confirmation_candidate_consumed",orderPreviewConfirmationCandidateConsumed);}
        if(goal.ctripCityProbeRequested()){e.put("city_field_attempt_spent",cityProbeSpent);
            e.put("city_probe_post_click_observed",cityProbeObserved);e.put("city_selection_or_query_verified",false);}
        e.put("product_query_observed",productQueryProof!=null);e.put("product_detail_navigation_observed",productOpenProof!=null);e.put("pending",pending==null?null:pending.evidence());e.put("transitions",transitions);return e;}
    private Map<String,Object> base(){Map<String,Object> e=NativeAppEvidence.map();e.put("schema",SCHEMA);e.put("task_id",taskId);
        e.put("owner_sha256",goal.ownerSha256);e.put("execution_target_sha256",target.targetSha256);e.put("authorization_sha256",authorization.authorization.sha256);
        if(installed.profileTarget!=null)e.put("profile_target",installed.profileTarget.evidence());return e;}
    private void invalidate(String reason){if(inFlight!=null&&inFlight.guard!=null)inFlight.guard.close();
        if(calendarDateOffer!=null)calendarDateOffer.close();
        if(orderPreviewProtocol!=null)orderPreviewProtocol.failedAttempt(reason);
        invalid=true;invalidReason=reason;acceptedClaim=null;}

    static final class SuccessClaim {
        final NativeAppSession session;final int step;final String run,frameSha,observation;final Map<String,Object> result;
        final WindowOwnership profileWindow;
        private SuccessClaim(NativeAppSession s,int step,String run,NativeAppEvidence.Frame frame,Map<String,Object> result){
            session=s;this.step=step;this.run=run;frameSha=frame.completionFrameSha;observation=frame.observationId;
            profileWindow=frame.profileWindow;this.result=NativeAppEvidence.immutableMap(result);
        }
    }
    boolean ready(NotesCompletionEvidence.Frame frame){return !retired&&!invalid&&!flightLoginReturnedToForm&&current!=null&&current.resultReady
            &&(current.frame.capture==null||!current.frame.capture.planningHistory())&&frame!=null
            &&current.frame.observationId.equals(frame.observationId)&&current.frame.completionFrameSha.equals(TaskCompletionGate.webFrameSha(frame))&&pending==null&&inFlight==null;}
    SuccessClaim acceptSuccess(int step,String run,NotesCompletionEvidence.Frame frame,boolean finalWholeTreeStable){
        live();acceptedClaim=null;
        if(flightLoginReturnedToForm||current!=null&&current.frame.capture!=null&&current.frame.capture.planningHistory())return null;
        if(!finalWholeTreeStable||!ready(frame)||lastDone==null||lastDone.step!=step||!lastDone.run.equals(run)
                ||!"success".equals(lastDone.action.status)||!lastDone.before.resultReady
                ||!lastDone.before.frame.treeSha.equals(current.frame.treeSha)||lastDone.before.frame.windowId!=current.frame.windowId
                ||lastDone.before.frame.rotation!=current.frame.rotation
                ||!NativeAppEvidence.sameProfileWindow(lastDone.before.frame.profileWindow,current.frame.profileWindow))return null;
        Map<String,Object> result=current.resultRecord();
        if(NativeXiaomiConfirmationPage.READY.equals(current.phase)){
            try{
                need(!orderPreviewConfirmationCandidateConsumed&&orderPreviewConfirmationSeal!=null
                        &&orderPreviewConfirmation!=null&&orderPreviewConfirmation.frame==current.frame
                        &&orderPreviewConfirmationFrame!=null&&orderPreviewSealedConfirmation!=null
                        &&current.frame!=orderPreviewSealedConfirmation.frame&&lastDone!=null
                        &&current.frame!=lastDone.before.frame
                        &&!current.frame.observationId.equals(lastDone.before.frame.observationId)
                        &&current.frame.capturedElapsedMs>=lastDone.finished,
                        "one new current confirmation after the exact accepted model done is required");
                long now=confirmationNow(current.frame);
                NativeXiaomiOrderPreviewProtocol.Confirmation page=NativeXiaomiOrderPreviewProtocol.Confirmation.fromObservedPage(
                        orderPreviewConfirmationFrame,orderPreviewConfirmation);
                NativeXiaomiOrderPreviewProtocol.FinalConfirmationRead read=orderPreviewProtocol.recheckConfirmation(
                        orderPreviewConfirmationSeal,page,now);
                Map<String,Object> candidate=orderPreviewProtocol.candidate(read,orderPreviewConfirmationFrame,confirmationNow(current.frame));
                orderPreviewConfirmationCandidateConsumed=true;result=confirmationResult(orderPreviewConfirmation,candidate);
            }catch(RuntimeException refused){invalidate("confirmation_success_candidate_refused");return null;}
        }
        acceptedClaim=new SuccessClaim(this,step,run,current.frame,result);return acceptedClaim;
    }
    void retire()throws Exception{if(retired)return;retired=true;
        if(inFlight!=null&&inFlight.guard!=null)inFlight.guard.close();
        if(calendarDateOffer!=null)calendarDateOffer.close();
        if(manualFixture!=null)manualFixture.close();
        if(orderPreviewProtocol!=null)orderPreviewProtocol.retire();
        Map<String,Object> e=base();e.put("action_domain_retired",true);e.put("pending_action",inFlight!=null||pending!=null);
        e.put("invalid",invalid);e.put("invalid_reason",invalidReason);e.put("accepted_completion_candidate",acceptedClaim!=null);
        e.put("progress",progress());journal.write("native-app-retired.json",e);
    }
    Map<String,Object> terminal(NotesCompletionEvidence.Frame frame,TaskAuthorization.Frame owner,int step,String run,
            boolean modelSuccess,boolean cleanup,boolean backgroundReleased,boolean scopeRechecked,boolean installedRechecked,
            boolean cancelled,boolean processStarted,boolean processExitObserved,Integer exitCode,boolean receiptValid,
            String workerTask,String workerGeneration,String workerReceiptSha){
        return terminal(frame,owner,step,run,modelSuccess,cleanup,backgroundReleased,scopeRechecked,installedRechecked,
                cancelled,processStarted,processExitObserved,exitCode,receiptValid,workerTask,workerGeneration,workerReceiptSha,null);
    }
    Map<String,Object> terminal(NotesCompletionEvidence.Frame frame,TaskAuthorization.Frame owner,int step,String run,
            boolean modelSuccess,boolean cleanup,boolean backgroundReleased,boolean scopeRechecked,boolean installedRechecked,
            boolean cancelled,boolean processStarted,boolean processExitObserved,Integer exitCode,boolean receiptValid,
            String workerTask,String workerGeneration,String workerReceiptSha,Map<String,Object> profileCleanup){
        SuccessClaim claim=acceptedClaim;acceptedClaim=null;boolean first=!terminalConsumed;terminalConsumed=true;
        boolean snapshot=first&&retired&&!invalid&&claim!=null&&claim.session==this&&claim.step==step&&claim.run.equals(run)
                &&frame!=null&&claim.observation.equals(frame.observationId)&&claim.frameSha.equals(TaskCompletionGate.webFrameSha(frame))
                &&frame.displayId==displayId&&generation.equals(frame.backgroundGeneration)&&inFlight==null&&pending==null
                &&current!=null&&NativeAppEvidence.sameProfileWindow(claim.profileWindow,current.frame.profileWindow)
                &&(installed.profileTarget==null?claim.profileWindow==null:claim.profileWindow!=null
                    &&installed.profileTarget.sha256.equals(claim.profileWindow.targetSha256)
                    &&installed.profileTarget.profile.userId==claim.profileWindow.userId
                    &&installed.profileTarget.profile.serial==claim.profileWindow.userSerial
                    &&installed.profileTarget.fullUid==claim.profileWindow.fullUid);
        boolean ownerBound=owner!=null&&owner.authorization==authorization.authorization&&taskId.equals(owner.taskId)&&owner.successAllowed();
        boolean nativeBound=processStarted&&processExitObserved&&Integer.valueOf(0).equals(exitCode)&&receiptValid
                &&taskId.equals(workerTask)&&NativeAppEvidence.id(workerGeneration)&&NativeAppEvidence.sha(workerReceiptSha);
        boolean profileBound=profileCleanupBound(installed.profileTarget,claim==null?null:claim.profileWindow,profileCleanup);
        boolean passed=snapshot&&modelSuccess&&cleanup&&backgroundReleased&&scopeRechecked&&installedRechecked&&ownerBound&&!cancelled&&nativeBound&&profileBound;
        Map<String,Object> e=base();e.put("schema","hepta.native-app-terminal-completion.v1");e.put("one_terminal_attempt",first);
        e.put("action_domain_retired",retired);e.put("same_final_native_result_snapshot",snapshot);e.put("model_success_claim_verified",snapshot);
        e.put("all_cleanup_known",cleanup);e.put("background_released",backgroundReleased);e.put("scope_rechecked_after_worker_exit",scopeRechecked);
        e.put("installed_app_rechecked_after_cleanup",installedRechecked);e.put("owner_rechecked",ownerBound);e.put("cancelled",cancelled);
        e.put("native_normal0_parent_session_bound",nativeBound);e.put("worker_task_id",workerTask);e.put("worker_generation",workerGeneration);e.put("worker_receipt_sha256",workerReceiptSha);
        if(installed.profileTarget!=null){
            e.put("profile_cleanup_bound_to_final_window",profileBound);
            e.put("final_actual_profile_window",claim==null||claim.profileWindow==null?null:claim.profileWindow.evidence());
            e.put("profile_cleanup",profileBound?NativeAppEvidence.immutableMap(profileCleanup):null);
        }
        e.put("completion_verified",passed);e.put("business_verified",passed);e.put("terminal_binding_and_cleanup_verified",passed);
        e.put("observation_chain_verified",snapshot);e.put("actual_query_transitions",transitions);e.put("public_native_result",claim==null?null:claim.result);
        e.put("missing",passed?Collections.emptyList():Collections.singletonList("native_final_task_identity_or_query_or_cleanup_missing"));return NativeAppEvidence.immutableMap(e);
    }
    /** Consumes only the broker/session's actual retirement projection, never an expected profile or a live-window token. */
    static boolean profileCleanupBound(org.trillionnium.hepta.background.ProfileTarget expected,
            WindowOwnership frame,Map<String,Object> cleanup){
        if(expected==null)return frame==null&&cleanup==null;
        try{
            if(frame==null||cleanup==null)return false;
            NativeAppEvidence.requireProfileTarget(expected,frame);
            Set<String> fields=new TreeSet<String>(java.util.Arrays.asList("schema","generation","display_id","target_sha256",
                    "user_id","user_serial","full_uid","cleanup_known","live_tasks_absent","recents_tasks_absent",
                    "foreign_tasks_present","identity_unknown","owned_tasks","display_absence_observed"));
            if(!cleanup.keySet().equals(fields)||!"hepta.profile-task-cleanup.v1".equals(cleanup.get("schema"))
                    ||!frame.generation.equals(cleanup.get("generation"))||!expected.sha256.equals(cleanup.get("target_sha256"))
                    ||!profileNumber(cleanup.get("display_id"),frame.displayId)||!profileNumber(cleanup.get("user_id"),frame.userId)
                    ||!profileNumber(cleanup.get("user_serial"),frame.userSerial)||!profileNumber(cleanup.get("full_uid"),frame.fullUid))return false;
            for(String name:java.util.Arrays.asList("cleanup_known","live_tasks_absent","recents_tasks_absent","display_absence_observed"))
                if(!Boolean.TRUE.equals(cleanup.get(name)))return false;
            for(String name:java.util.Arrays.asList("foreign_tasks_present","identity_unknown"))
                if(!Boolean.FALSE.equals(cleanup.get(name)))return false;
            Object values=cleanup.get("owned_tasks");if(!(values instanceof List<?>))return false;
            List<?> rows=(List<?>)values;if(rows.isEmpty()||rows.size()>32)return false;
            Set<String> rowFields=new TreeSet<String>(java.util.Arrays.asList("task_id","parent_task_id","task_token_id",
                    "user_id","user_serial","full_uid","live_absent","recents_absent"));
            Set<Long> tasks=new TreeSet<Long>();Set<String> tokens=new TreeSet<String>();int matches=0;
            for(Object value:rows){
                if(!(value instanceof Map<?,?>))return false;Map<?,?> row=(Map<?,?>)value;
                if(!row.keySet().equals(rowFields)||!profileNumber(row.get("user_id"),frame.userId)
                        ||!profileNumber(row.get("user_serial"),frame.userSerial)||!profileNumber(row.get("full_uid"),frame.fullUid)
                        ||!Boolean.TRUE.equals(row.get("live_absent"))||!Boolean.TRUE.equals(row.get("recents_absent")))return false;
                Object task=row.get("task_id"),parent=row.get("parent_task_id"),token=row.get("task_token_id");
                if(!(task instanceof Integer||task instanceof Long)||!(parent instanceof Integer||parent instanceof Long)
                        ||((Number)task).longValue()<=0||((Number)task).longValue()>Integer.MAX_VALUE
                        ||((Number)parent).longValue()<=0||((Number)parent).longValue()>Integer.MAX_VALUE
                        ||((Number)task).longValue()==((Number)parent).longValue()||!(token instanceof String)
                        ||!((String)token).matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                        ||!tasks.add(((Number)task).longValue())||!tokens.add((String)token))return false;
                if(profileNumber(task,frame.taskId)&&profileNumber(parent,frame.parentTaskId)&&frame.taskTokenId.equals(token))matches++;
            }
            return matches==1;
        }catch(RuntimeException malformed){return false;}
    }
    private static boolean profileNumber(Object value,long expected){
        return (value instanceof Integer||value instanceof Long)&&((Number)value).longValue()==expected;
    }
    Map<String,Object> evidence(){Map<String,Object> e=base();e.put("progress",progress());e.put("invalid",invalid);e.put("invalid_reason",invalidReason);e.put("action_domain_retired",retired);
        e.put("current_domain",current==null?null:current.evidence());return e;}
    Map<String,Object> promptEvidence(){return current==null?Collections.<String,Object>singletonMap("missing","current_native_observation_missing"):current.promptEvidence();}
    Map<String,Object> resultRecord(){return acceptedClaim!=null?acceptedClaim.result:current==null?null:current.resultRecord();}
    List<String> missing(){return current==null?Collections.singletonList("current_native_observation_missing"):current.missing;}
    private static void need(boolean value,String reason){NativeAppEvidence.need(value,reason);}
}

