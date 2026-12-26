package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/** One planning-only proposal from the original prepared MiniCPM5 MoE15B task.
 * Saved JSON cannot reconstruct Request, Proposal or native NoteResponse. */
final class GeneralAppMini5NoteProposal {
    static final String SCHEMA="hepta.mini5-note-tool-proposal.v1";
    static final int MAX_TOKENS=256;
    private GeneralAppMini5NoteProposal() {}
    static boolean configured(LocalRuntimeConfig c){
        return c!=null&&c.profile==ModelProfile.MINICPM5_MOE_15B_Q3_COMPACT&&c.profile.runtimeAdmissionAvailable
                &&"npu".equals(c.compute)&&c.contextTokens==8192&&c.threads==4
                &&!c.visualObservationOnly&&!c.modelOnlyQualification;
    }
    static NotallyWriteWorkflow.Plan parseForOwner(String owner,String raw)throws Exception{
        GeneralAppNoteFields.Fields fields=GeneralAppNoteFields.parse(owner);
        need(!fields.ambiguous&&GeneralAppNoteFields.writeRequested(fields)
                &&!GeneralAppNoteFields.writeForbidden(fields),"ORIGINAL_OWNER_FIELDS");
        LiteRtInferenceAdapter.NoteFields.requireExpected(fields.title,fields.body);
        LiteRtInferenceAdapter.NoteFields.parse(raw,fields.title,fields.body);
        NotallyWriteWorkflow.Plan plan=NotallyWriteWorkflow.Plan.parse(raw);plan.requireOwner(owner);
        need(fields.title.equals(plan.title)&&fields.body.equals(plan.content),"MODEL_FIELDS_DIFFER_FROM_OWNER");
        return plan;
    }
    static String systemForOwner(String owner)throws Exception{
        GeneralAppNoteFields.Fields fields=GeneralAppNoteFields.parse(owner);
        need(!fields.ambiguous&&GeneralAppNoteFields.writeRequested(fields)
                &&!GeneralAppNoteFields.writeForbidden(fields),"ORIGINAL_OWNER_FIELDS");
        return LiteRtInferenceAdapter.noteSystemForOwner(owner)+"\nJSON Schema:\n"
                +LiteRtInferenceAdapter.noteSchemaForOwner(owner,fields.title,fields.body);
    }
    interface Callback {
        void onProposal(Request exact,Proposal proposal);
        void onFailure(String error,boolean cleanupKnown);
    }
    static final class Request {
        final GeneralAppSession.Run run;
        final GeneralAppResource resource;
        final LocalModelEngine.RuntimeGeneration runtime;
        final RuntimeInferenceAdapter adapter;
        final RuntimeInferenceAdapter.Mini5NoteModelBinding binding;
        final LocalRuntimeConfig config;
        final LocalInference.CurrentTask originalTask;
        final TaskAuthorization.Frame frame;
        final String originalInstruction,expectedTitle,expectedContent,observationId,system,ownerFieldSourcesJson;
        private final GeneralAppObservation source;
        private final AtomicBoolean callbackClaimed=new AtomicBoolean();
        private DecisionGrammar grammar;
        private LocalInference.CurrentObservation observation;
        private boolean grammarClaimed,submitted;
        private volatile boolean cancelled;
        private volatile Proposal accepted;
        private volatile long submittedElapsed,nativeDeadline,responseDeadline;
        private Request(GeneralAppSession.Run run,GeneralAppObservation source)throws Exception{
            need(run!=null&&source!=null&&source.run==run&&run.resource!=null
                    &&run.inference instanceof RuntimeInferenceAdapter&&configured(run.runtime.configuration())
                    &&run.mini5NoteRequest==null&&run.originalBoundModelTask!=null
                    &&run.notallyWriteGrant==null&&run.actions==0&&run.modelRounds==0&&run.round==null
                    &&run.notes.exactTask()&&!run.notes.writeForbidden,"ORIGINAL_CREATE_REQUEST");
            run.requireCurrent();source.requireNotallyWorkflowSource();
            this.run=run;this.source=source;resource=run.resource;runtime=run.runtime;config=runtime.configuration();
            adapter=(RuntimeInferenceAdapter)run.inference;originalTask=run.originalBoundModelTask;
            need(adapter.configuration()==config&&adapter.requiresObservedBinding()
                    &&!adapter.acceptsObservedImage()&&adapter.modelOutputDispatchAllowed()
                    &&GeneralAppNotallyNotes.supports(resource.target())&&resource.target().profile.userId==10
                    &&source.notes.progress==run.notes&&source.notes.supported&&source.notes.notally
                    &&resource.owner==run&&resource.selected==run.selected&&resource.display>1,"ORIGINAL_RUNTIME_AND_NOTALLY");
            originalInstruction=run.intent.owner;expectedTitle=run.notes.title;expectedContent=run.notes.body;
            system=systemForOwner(originalInstruction);
            java.util.Map<String,Object> spans=run.notes.ownerFields.sourceEvidence(originalInstruction);
            ownerFieldSourcesJson=spans==null?null:new JSONObject(spans).toString();
            LiteRtInferenceAdapter.NoteFields.requireExpected(expectedTitle,expectedContent);
            need(originalInstruction.getBytes(StandardCharsets.UTF_8).length<=1600
                    &&originalTask.taskId.equals(run.task)&&originalTask.ownerSha256.equals(run.intent.ownerSha256)
                    &&originalTask.backgroundGeneration.equals(resource.generation)
                    &&originalTask.packageName.equals(resource.target().packageName)
                    &&originalTask.displayId==resource.display&&originalTask.taskDeadlineElapsedMillis==run.workDeadline(),
                    "ORIGINAL_PREPARED_TASK");
            originalTask.requireCurrent();observationId=source.id;frame=run.gate.frame();
            need(frame.belongsTo(run.gate)&&frame.authorization==run.authorization&&run.task.equals(frame.taskId),"ORIGINAL_GATE_FRAME");
            binding=adapter.bindMini5NoteModel(originalTask,config);
        }
        void requireScope()throws Exception{
            need(run.mini5NoteRequest==this&&!cancelled&&run.resource==resource&&run.runtime==runtime
                    &&run.inference==adapter&&adapter.configuration()==config&&configured(config)
                    &&adapter.requiresObservedBinding()&&!adapter.acceptsObservedImage()&&adapter.modelOutputDispatchAllowed()
                    &&run.originalBoundModelTask==originalTask&&resource.owner==run&&resource.selected==run.selected
                    &&resource.display==originalTask.displayId&&resource.generation.equals(originalTask.backgroundGeneration)
                    &&resource.target().packageName.equals(originalTask.packageName)&&resource.target().profile.userId==10
                    &&run.task.equals(originalTask.taskId)&&run.intent.ownerSha256.equals(originalTask.ownerSha256)
                    &&run.workDeadline()==originalTask.taskDeadlineElapsedMillis
                    &&SystemClock.elapsedRealtime()<originalTask.taskDeadlineElapsedMillis
                    &&run.intent.owner.equals(originalInstruction)&&run.notes.intent==run.intent
                    &&run.notes.exactTask()&&!run.notes.writeForbidden&&expectedTitle.equals(run.notes.title)
                    &&expectedContent.equals(run.notes.body)&&GeneralAppNotallyNotes.supports(resource.target()),"REQUEST_RETIRED_OR_CHANGED");
            run.requireCurrent();run.gate.ready();originalTask.requireCurrent();
            binding.requireCurrent(originalTask,config);resource.requireReadActive();
        }
        void claimGrammar(TaskAuthorization.Frame sameFrame)throws Exception{
            requireScope();synchronized(this){
                need(!grammarClaimed&&!submitted&&sameFrame==frame&&sameFrame.belongsTo(run.gate)
                        &&sameFrame.authorization==run.authorization,"GRAMMAR_ALREADY_CLAIMED_OR_FOREIGN");
                grammarClaimed=true;
            }
        }
        void bindGrammar(DecisionGrammar value)throws Exception{
            requireScope();synchronized(this){
                need(grammarClaimed&&grammar==null&&!submitted&&value!=null&&SCHEMA.equals(value.schema)
                        &&value.authorization==frame&&observationId.equals(value.observationId)
                        &&originalTask.packageName.equals(value.currentPackage)&&value.lfm3Tools==null
                        &&!value.successAllowed&&value.doneStatuses.isEmpty()&&value.targets.labels.isEmpty()
                        &&value.actions.size()==1&&"write_note".equals(value.actions.get(0)),"GRAMMAR_BINDING");
                grammar=value;
            }
        }
        LocalInference.Handle submit(GeneralAppSession.Round round,long absoluteNativeDeadline,
                long absoluteResponseDeadline,Callback callback)throws Exception{
            requireScope();long now=SystemClock.elapsedRealtime(),grace=adapter.requestCompletionGraceMillis();
            need(callback!=null&&round!=null&&run.round==round&&observationId.equals(round.observation)
                    &&absoluteNativeDeadline-now>=1000&&absoluteNativeDeadline-now<=85000
                    &&absoluteNativeDeadline<=source.started+85000&&grace==24000
                    &&absoluteNativeDeadline<=originalTask.taskDeadlineElapsedMillis-grace-8000
                    &&absoluteResponseDeadline==Math.min(originalTask.taskDeadlineElapsedMillis,absoluteNativeDeadline+grace)
                    &&round.deadline==absoluteResponseDeadline,"ORIGINAL_REQUEST_BUDGET");
            final DecisionGrammar requestGrammar;
            synchronized(this){
                need(!submitted&&!cancelled&&grammar!=null&&observation==null,"SINGLE_SUBMISSION");
                submitted=true;submittedElapsed=now;nativeDeadline=absoluteNativeDeadline;responseDeadline=absoluteResponseDeadline;
                requestGrammar=grammar;observation=source.modelObservation(round);
            }
            final LocalInference.CurrentObservation originalObservation=observation;
            requireScope();originalObservation.requireCurrent();
            long remaining=GeneralAppSession.remainingBoundRequestTimeout(absoluteNativeDeadline,SystemClock.elapsedRealtime());
            final LocalInference.Handle actual=binding.generate(originalTask,config,originalInstruction,system,
                    originalObservation,requestGrammar,MAX_TOKENS,remaining,new Mini5MoeInferenceAdapter.NoteCallback(){
                public void onResponse(Mini5MoeInferenceAdapter.NoteResponse response){
                    if(!callbackClaimed.compareAndSet(false,true))return;
                    final long callbackElapsed=SystemClock.elapsedRealtime();
                    try{
                        requireScope();need(callbackElapsed<responseDeadline&&response!=null,"LATE_NATIVE_CALLBACK");
                        response.requireCurrent(originalTask,originalObservation,requestGrammar,originalInstruction,system);
                        recordReturned(response,callbackElapsed);
                        NotallyWriteWorkflow.Plan plan=parseForOwner(originalInstruction,response.rawText);
                        requireScope();long validatedElapsed=SystemClock.elapsedRealtime();
                        need(submittedElapsed<=callbackElapsed&&callbackElapsed<=validatedElapsed
                                &&validatedElapsed<responseDeadline,"ORIGINAL_APP_RECEIPT_TIMES");
                        Proposal proposal=new Proposal(Request.this,response,plan,callbackElapsed,validatedElapsed);
                        synchronized(Request.this){need(!cancelled&&accepted==null,"PROPOSAL_ALREADY_RETIRED");accepted=proposal;}
                        proposal.requireCurrent(originalTask,Request.this);callback.onProposal(Request.this,proposal);
                    }catch(Exception failure){cancelled=true;callback.onFailure(String.valueOf(failure),false);}
                }
                public void onFailure(String error,boolean cleanupKnown){
                    if(!callbackClaimed.compareAndSet(false,true))return;
                    cancelled=true;callback.onFailure(error,cleanupKnown);
                }
            });
            need(actual!=null,"NATIVE_HANDLE_MISSING");
            return new LocalInference.Handle(){public void cancel(){cancelled=true;actual.cancel();}};
        }
        private void recordReturned(Mini5MoeInferenceAdapter.NoteResponse response,long callbackElapsed)throws Exception{
            JSONObject data=response.evidence().put("schema","hepta.mini5-note-returned-input.v1")
                    .put("provider","original_minicpm5_npu_bound_task").put("task_id",run.task)
                    .put("runtime_generation",runtime.id).put("runtime_config_sha256",runtime.source.sha())
                    .put("model_profile",config.profile.id).put("owner_sha256",run.intent.ownerSha256)
                    .put("observation_id",observationId).put("request_submitted_elapsed_ms",submittedElapsed)
                    .put("original_native_deadline_elapsed_ms",nativeDeadline).put("original_response_deadline_elapsed_ms",responseDeadline)
                    .put("app_callback_elapsed_ms",callbackElapsed).put("raw_proposal_returned",true)
                    .put("recorded_before_strict_owner_validation",true).put("model_output_executes_tools",false)
                    .put("serialized_record_grants_authority",false).put("business_completed",false);
            MobiMindPrivateFiles.writeNew(new File(resource.directory,"mini5-note-returned-input-"+response.modelRunId+".json"),
                    data.toString().getBytes(StandardCharsets.UTF_8));
        }
    }
    static Request create(GeneralAppSession.Run run,GeneralAppObservation source)throws Exception{return new Request(run,source);}
    static final class Proposal {
        final String tool="write_note",title,content,rawText,rawTextSha256,modelRunId,modelReceiptSha256;
        private final Request request;
        private final Mini5MoeInferenceAdapter.NoteResponse response;
        private final long callbackElapsed,validatedElapsed;
        private Proposal(Request request,Mini5MoeInferenceAdapter.NoteResponse response,NotallyWriteWorkflow.Plan plan,
                long callbackElapsed,long validatedElapsed){
            this.request=request;this.response=response;this.callbackElapsed=callbackElapsed;this.validatedElapsed=validatedElapsed;
            title=plan.title;content=plan.content;rawText=response.rawText;rawTextSha256=NotallyWriteWorkflow.hash(rawText);
            modelRunId=response.modelRunId;modelReceiptSha256=response.appReceiptSha256;
        }
        void requireCurrent(LocalInference.CurrentTask exactTask,Request exactRequest)throws Exception{
            need(exactRequest==request&&exactTask==request.originalTask&&request.accepted==this
                    &&request.submitted&&request.callbackClaimed.get(),"ORIGINAL_PROPOSAL_OBJECT");
            request.requireScope();
            response.requireCurrent(exactTask,request.observation,request.grammar,request.originalInstruction,request.system);
            need(rawText.equals(response.rawText)&&modelRunId.equals(response.modelRunId)
                    &&modelReceiptSha256.equals(response.appReceiptSha256)&&rawTextSha256.equals(NotallyWriteWorkflow.hash(rawText))
                    &&title.equals(request.expectedTitle)&&content.equals(request.expectedContent),"PROPOSAL_VALUE_CHANGED");
        }
        JSONObject evidence()throws Exception{
            requireCurrent(request.originalTask,request);
            return response.evidence().put("schema","hepta.mini5-note-proposal.v1")
                    .put("provider","original_minicpm5_npu_bound_task").put("task_id",request.run.task)
                    .put("owner_sha256",request.run.intent.ownerSha256).put("runtime_generation",request.runtime.id)
                    .put("runtime_config_sha256",request.runtime.source.sha()).put("model_profile",request.config.profile.id)
                    .put("observation_id",request.observationId).put("grammar_schema",SCHEMA)
                    .put("grammar_sha256",request.grammar.sha256).put("tool",tool).put("title",title).put("content",content)
                    .put("raw_text_sha256",rawTextSha256).put("model_receipt_sha256",modelReceiptSha256)
                    .put("request_submitted_elapsed_ms",request.submittedElapsed)
                    .put("original_native_deadline_elapsed_ms",request.nativeDeadline)
                    .put("original_response_deadline_elapsed_ms",request.responseDeadline)
                    .put("app_callback_elapsed_ms",callbackElapsed).put("app_validated_elapsed_ms",validatedElapsed)
                    .put("owner_field_sources",request.ownerFieldSourcesJson==null?JSONObject.NULL:new JSONObject(request.ownerFieldSourcesJson))
                    .put("context_observation_used_as_model_input",false).put("model_output_executes_tools",false)
                    .put("serialized_record_grants_authority",false).put("business_completed",false).put("external_model_used",false);
        }
    }
    private static void need(boolean value,String reason){if(!value)throw new IllegalStateException("GENERAL_MINI5_NOTE_"+reason);}
}
