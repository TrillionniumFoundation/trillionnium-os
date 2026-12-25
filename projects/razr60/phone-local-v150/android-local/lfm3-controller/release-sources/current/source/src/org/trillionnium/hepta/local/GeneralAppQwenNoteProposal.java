package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/** A single planning-only write_note on the original Qwen NPU warm task.
 * Saved JSON is evidence, never a constructor for this live proposal authority. */
final class GeneralAppQwenNoteProposal {
    static final String SCHEMA="hepta.qwen-note-tool-proposal.v1";
    static final int MAX_TOKENS=384;
    static final String SYSTEM=LiteRtInferenceAdapter.NOTE_SYSTEM+"\nJSON Schema:\n"+LiteRtInferenceAdapter.NOTE_SCHEMA;
    private GeneralAppQwenNoteProposal() {}

    static boolean configured(LocalRuntimeConfig c){
        return c!=null&&c.profile==ModelProfile.QWEN35_4B&&c.profile.runtimeAdmissionAvailable
                &&"npu".equals(c.compute)&&c.contextTokens==8192&&c.threads==4
                &&!c.visualObservationOnly&&!c.modelOnlyQualification;
    }

    /** Values come only from the existing complete immutable-owner parser. */
    static String systemForOwner(String owner){
        GeneralAppNoteFields.Fields fields=GeneralAppNoteFields.parse(owner);
        if(fields.naturalOwner==null)return LiteRtInferenceAdapter.nativeNoteSystemForOwner(owner);
        need(!fields.ambiguous&&GeneralAppNoteFields.writeRequested(fields)
                &&!GeneralAppNoteFields.writeForbidden(fields),"ORIGINAL_NATURAL_OWNER_FIELDS");
        LiteRtInferenceAdapter.NoteFields.requireExpected(fields.title,fields.body);
        String schema="{\"type\":\"object\",\"properties\":{\"tool\":{\"const\":\"write_note\"},"
                +"\"title\":{\"type\":\"string\",\"minLength\":1,\"maxLength\":120,\"enum\":["
                +DecisionGrammar.jsonText(fields.title)+"]},"
                +"\"content\":{\"type\":\"string\",\"minLength\":1,\"maxLength\":2048,\"enum\":["
                +DecisionGrammar.jsonText(fields.body)+"]}},"
                +"\"required\":[\"tool\",\"title\",\"content\"],\"additionalProperties\":false}";
        return LiteRtInferenceAdapter.noteSystemForOwner(owner)+"\nJSON Schema:\n"+schema;
    }

    interface Callback {
        void onProposal(Request exact,Proposal proposal);
        void onFailure(String error,boolean cleanupKnown);
    }

    /** Kept once in the original Run. No JSON decoder and no second model slot. */
    static final class Request {
        final GeneralAppSession.Run run;
        final GeneralAppResource resource;
        final LocalModelEngine.RuntimeGeneration runtime;
        final RuntimeInferenceAdapter adapter;
        final RuntimeInferenceAdapter.NativeSearchModelBinding binding;
        final LocalRuntimeConfig config;
        final LocalInference.CurrentTask originalTask;
        final TaskAuthorization.Frame frame;
        final String originalInstruction,expectedTitle,expectedContent,observationId,system,ownerFieldSourcesJson;
        final File files;
        final boolean moto;
        private final AtomicBoolean callbackClaimed=new AtomicBoolean();
        private DecisionGrammar grammar;
        private boolean grammarClaimed,submitted;
        private volatile boolean cancelled;
        private volatile Proposal accepted;
        private volatile long nativeDeadline,responseDeadline,submittedElapsed;
        private Request(GeneralAppSession.Run run,GeneralAppObservation context,File files)throws Exception{
            need(run!=null&&context!=null&&context.run==run&&run.resource!=null
                    &&run.inference instanceof RuntimeInferenceAdapter&&configured(run.runtime.configuration())
                    &&run.qwenNoteRequest==null&&run.originalBoundModelTask==null
                    &&run.notallyWriteGrant==null&&run.motoNotesGrant==null&&run.actions==0&&run.modelRounds==0&&run.round==null
                    &&run.notes.exactTask()&&!run.notes.writeForbidden,"ORIGINAL_CREATE_REQUEST");
            run.requireCurrent();moto=GeneralAppMotoNotesTool.target(run.resource.target());
            if(moto)context.requireMotoNotesWorkflowSource();else context.requireNotallyWorkflowSource();
            this.run=run;resource=run.resource;runtime=run.runtime;config=runtime.configuration();
            adapter=(RuntimeInferenceAdapter)run.inference;
            need(adapter.configuration()==config&&!adapter.requiresObservedBinding()
                    &&!adapter.acceptsObservedImage()&&adapter.modelOutputDispatchAllowed()
                    &&(moto?GeneralAppMotoNotesTool.eligible(run):GeneralAppNotallyNotes.supports(resource.target()))
                    &&context.notes.progress==run.notes&&context.notes.supported&&(moto?!context.notes.notally:context.notes.notally)
                    &&resource.owner==run&&resource.selected==run.selected&&resource.display>1,
                    "ORIGINAL_RUNTIME_AND_NOTALLY");
            this.files=files;
            need(files!=null&&files.isAbsolute()&&files.equals(files.getCanonicalFile()),"TRUSTED_FILES_ROOT");
            originalInstruction=run.intent.owner;expectedTitle=run.notes.title;expectedContent=run.notes.body;
            system=systemForOwner(originalInstruction);
            java.util.Map<String,Object> sources=run.notes.ownerFields.sourceEvidence(originalInstruction);
            ownerFieldSourcesJson=sources==null?null:new JSONObject(sources).toString();
            LiteRtInferenceAdapter.NoteFields.requireExpected(expectedTitle,expectedContent);
            need(originalInstruction!=null&&originalInstruction.getBytes(StandardCharsets.UTF_8).length<=1600,
                    "ORIGINAL_OWNER_BOUND");
            observationId=context.id;frame=run.gate.frame();
            need(frame.belongsTo(run.gate)&&frame.authorization==run.authorization
                    &&run.task.equals(frame.taskId),"ORIGINAL_GATE_FRAME");
            binding=adapter.bindNativeSearchModel(run.task,config);
            originalTask=new LocalInference.CurrentTask(run.task,run.intent.ownerSha256,resource.generation,
                    resource.target().packageName,resource.display,run.workDeadline(),
                    originalInstruction.getBytes(StandardCharsets.UTF_8),this::requireScope);
        }
        void requireScope()throws Exception{
            need(run.qwenNoteRequest==this&&!cancelled&&run.resource==resource&&run.runtime==runtime
                    &&run.inference==adapter&&adapter.configuration()==config&&configured(config)
                    &&!adapter.requiresObservedBinding()&&!adapter.acceptsObservedImage()
                    &&adapter.modelOutputDispatchAllowed()&&resource.owner==run
                    &&resource.selected==run.selected&&resource.display==originalTask.displayId
                    &&resource.generation.equals(originalTask.backgroundGeneration)
                    &&resource.target().packageName.equals(originalTask.packageName)
                    &&run.task.equals(originalTask.taskId)&&run.intent.ownerSha256.equals(originalTask.ownerSha256)
                    &&run.workDeadline()==originalTask.taskDeadlineElapsedMillis
                    &&SystemClock.elapsedRealtime()<originalTask.taskDeadlineElapsedMillis
                    &&run.intent.owner.equals(originalInstruction)&&run.notes.intent==run.intent
                    &&run.notes.exactTask()&&!run.notes.writeForbidden
                    &&expectedTitle.equals(run.notes.title)&&expectedContent.equals(run.notes.body)
                    &&(moto?GeneralAppMotoNotesTool.eligible(run):GeneralAppNotallyNotes.supports(resource.target())),"REQUEST_RETIRED_OR_CHANGED");
            run.requireCurrent();run.gate.ready();binding.requireCurrent(run.task,config);resource.requireReadActive();
        }
        void claimGrammar(TaskAuthorization.Frame sameFrame)throws Exception{
            requireScope();
            synchronized(this){
                need(!grammarClaimed&&!submitted&&sameFrame==frame&&sameFrame.belongsTo(run.gate)
                        &&sameFrame.authorization==run.authorization,"GRAMMAR_ALREADY_CLAIMED_OR_FOREIGN");
                grammarClaimed=true;
            }
        }
        void bindGrammar(DecisionGrammar value)throws Exception{
            requireScope();
            synchronized(this){
                need(grammarClaimed&&grammar==null&&!submitted&&value!=null&&SCHEMA.equals(value.schema)
                        &&value.authorization==frame&&observationId.equals(value.observationId)
                        &&originalTask.packageName.equals(value.currentPackage)
                        &&value.lfm3Tools==null&&!value.successAllowed&&value.doneStatuses.isEmpty()
                        &&value.targets.labels.isEmpty()&&value.actions.size()==1
                        &&"write_note".equals(value.actions.get(0)),"GRAMMAR_BINDING");
                grammar=value;
            }
        }
        DecisionGrammar grammar(){synchronized(this){need(grammar!=null,"GRAMMAR_NOT_BOUND");return grammar;}}
        LocalInference.Handle submit(long absoluteNativeDeadline,long absoluteResponseDeadline,Callback callback)throws Exception{
            requireScope();long now=SystemClock.elapsedRealtime(),grace=adapter.requestCompletionGraceMillis();
            need(callback!=null&&absoluteNativeDeadline-now>=1000&&absoluteNativeDeadline-now<=45000
                    &&grace>=0&&grace<=60000
                    &&absoluteResponseDeadline==Math.min(originalTask.taskDeadlineElapsedMillis,absoluteNativeDeadline+grace)
                    &&absoluteResponseDeadline<=originalTask.taskDeadlineElapsedMillis,"ORIGINAL_REQUEST_BUDGET");
            final DecisionGrammar requestGrammar;
            synchronized(this){
                need(!submitted&&!cancelled&&grammar!=null,"SINGLE_SUBMISSION");
                requestGrammar=grammar;submitted=true;submittedElapsed=now;nativeDeadline=absoluteNativeDeadline;responseDeadline=absoluteResponseDeadline;
            }
            requireScope();long remaining=absoluteNativeDeadline-SystemClock.elapsedRealtime();
            need(remaining>=1000&&remaining<=45000,"ORIGINAL_NATIVE_DEADLINE_EXPIRED");
            final LocalInference.Handle actual=adapter.generate(originalInstruction,system,null,requestGrammar,
                    MAX_TOKENS,remaining,new LocalInference.Callback(){
                public void onSuccess(String raw,String runId){
                    if(!callbackClaimed.compareAndSet(false,true))return;
                    final long callbackElapsed=SystemClock.elapsedRealtime();
                    try{
                        requireScope();need(SystemClock.elapsedRealtime()<responseDeadline,"LATE_NATIVE_CALLBACK");
                        LocalInference.TaskCleanup.requireTaskId(runId);
                        Receipt proof=readReceipt(runId,raw);
                        recordReturnedInput(runId,proof,callbackElapsed);
                        NotallyWriteWorkflow.Plan plan=NotallyWriteWorkflow.Plan.parse(raw);
                        plan.requireOwner(originalInstruction);
                        need(expectedTitle.equals(plan.title)&&expectedContent.equals(plan.content),"MODEL_FIELDS_DIFFER_FROM_OWNER");
                        requireScope();need(SystemClock.elapsedRealtime()<responseDeadline,"LATE_RECEIPT_VALIDATION");
                        long validatedElapsed=SystemClock.elapsedRealtime();
                        need(submittedElapsed<=callbackElapsed&&callbackElapsed<=validatedElapsed&&validatedElapsed<responseDeadline,"ORIGINAL_APP_RECEIPT_TIMES");
                        Proposal proposal=new Proposal(Request.this,runId,raw,plan,proof,callbackElapsed,validatedElapsed);
                        synchronized(Request.this){need(!cancelled&&accepted==null,"PROPOSAL_ALREADY_RETIRED");accepted=proposal;}
                        proposal.requireCurrent(originalTask,Request.this);callback.onProposal(Request.this,proposal);
                    }catch(Throwable error){cancelled=true;callback.onFailure(String.valueOf(error),false);}
                }
                public void onFailure(String error,boolean cleanupKnown){
                    if(!callbackClaimed.compareAndSet(false,true))return;
                    cancelled=true;callback.onFailure(error,cleanupKnown);
                }
            });
            need(actual!=null,"NATIVE_HANDLE_MISSING");
            return new LocalInference.Handle(){public void cancel(){cancelled=true;actual.cancel();}};
        }

        /** Immutable callback evidence only. Neither an accepted Plan nor a successful round. */
        private void recordReturnedInput(String runId,Receipt proof,long callbackElapsed)throws Exception{
            LocalInference.TaskCleanup.requireTaskId(proof.worker);
            JSONObject value=new JSONObject().put("schema","hepta.qwen-note-returned-input.v1")
                    .put("task_id",run.task).put("worker_generation",proof.worker).put("worker_pid",proof.workerPid)
                    .put("model_run_id",runId).put("runtime_generation",runtime.id)
                    .put("runtime_config_sha256",runtime.source.sha()).put("model_profile",config.profile.id)
                    .put("owner_sha256",run.intent.ownerSha256).put("observation_id",observationId)
                    .put("request_submitted",submitted).put("raw_proposal_returned",true)
                    .put("recorded_before_strict_owner_validation",true)
                    .put("business_proposal_accepted",JSONObject.NULL)
                    .put("grants_input_authority",false).put("business_success_proven",false)
                    .put("model_request_started_elapsed_ms",submittedElapsed).put("app_callback_elapsed_ms",callbackElapsed)
                    .put("app_receipt_file",proof.appFile).put("app_receipt_sha256",proof.appSha)
                    .put("app_receipt_bytes",proof.appBytes).put("raw_text_file",proof.rawFile)
                    .put("raw_text_sha256",proof.rawSha).put("raw_text_bytes",proof.rawBytes)
                    .put("system_sha256",hash(system.getBytes(StandardCharsets.UTF_8)))
                    .put("grammar_sha256",grammar().sha256)
                    .put("expected_title_sha256",hash(expectedTitle.getBytes(StandardCharsets.UTF_8)))
                    .put("expected_content_sha256",hash(expectedContent.getBytes(StandardCharsets.UTF_8)));
            if(ownerFieldSourcesJson!=null)value.put("owner_field_sources",new JSONObject(ownerFieldSourcesJson));
            File directory=new File(new File(files,"runs"),proof.worker);
            File record=new File(directory,"qwen-note-returned-"+runId+".json");
            byte[] bytes=value.toString(2).getBytes(StandardCharsets.UTF_8);
            need(bytes.length<=16384,"RETURNED_INPUT_AUDIT_BOUND");
            MobiMindPrivateFiles.writeNew(record,bytes);
            MobiMindPrivateFiles.Read saved=MobiMindPrivateFiles.read(record,16384,true);
            need(Arrays.equals(bytes,saved.bytes),"RETURNED_INPUT_AUDIT_BYTES");
            saved.unchangedPath();
        }

        private Receipt readReceipt(String runId,String raw)throws Exception{
            File runDirectory=new File(new File(files,"runs"),runId);
            File appFile=new File(runDirectory,"app-receipt.json"),rawFile=new File(runDirectory,"raw-text.txt");
            MobiMindPrivateFiles.Read app=MobiMindPrivateFiles.read(appFile,262144,true);
            MobiMindPrivateFiles.Read actualRaw=MobiMindPrivateFiles.read(rawFile,16384,true);
            need(raw!=null&&Arrays.equals(raw.getBytes(StandardCharsets.UTF_8),actualRaw.bytes),"CALLBACK_RAW_BYTES");
            JSONObject value=new JSONObject(new String(app.bytes,StandardCharsets.UTF_8));
            Expected expected=new Expected(config,run.task,runId,runtime.id,runtime.source.sha(),
                    originalInstruction,grammar(),rawFile.getPath(),android.os.Process.myUid(),android.os.Process.myPid());
            validateReceipt(expected,raw,value);
            app.unchangedPath();actualRaw.unchangedPath();
            return new Receipt(appFile.getPath(),hash(app.bytes),app.bytes.length,
                    rawFile.getPath(),hash(actualRaw.bytes),actualRaw.bytes.length,
                    value.getString("worker_generation"),value.getLong("worker_pid"));
        }
    }
    static Request create(GeneralAppSession.Run run,GeneralAppObservation context,File trustedFiles)throws Exception{
        return new Request(run,context,trustedFiles);
    }

    /** Only a successful callback of the exact Request can construct this value. */
    static final class Proposal {
        final String tool="write_note",title,content,rawText,rawTextSha256,modelRunId,modelReceiptSha256;
        private final Request request;
        private final Receipt receipt;
        private final long callbackElapsed,validatedElapsed;
        private Proposal(Request request,String runId,String raw,NotallyWriteWorkflow.Plan plan,Receipt receipt,long callbackElapsed,long validatedElapsed){
            this.request=request;this.receipt=receipt;this.callbackElapsed=callbackElapsed;this.validatedElapsed=validatedElapsed;modelRunId=runId;rawText=raw;rawTextSha256=plan.sha;
            title=plan.title;content=plan.content;modelReceiptSha256=receipt.appSha;
        }
        void requireCurrent(LocalInference.CurrentTask exactTask,Request exactRequest)throws Exception{
            need(exactRequest==request&&exactTask==request.originalTask&&request.accepted==this
                    &&request.submitted&&request.callbackClaimed.get()&&!request.cancelled
                    &&rawTextSha256.equals(hash(rawText.getBytes(StandardCharsets.UTF_8)))
                    &&modelReceiptSha256.equals(receipt.appSha),"ORIGINAL_CALLBACK_PROPOSAL");
            request.requireScope();
        }
        JSONObject evidence()throws Exception{
            JSONObject result=new JSONObject().put("schema",SCHEMA).put("provider","original_qwen_npu_warm_task")
                    .put("task_id",request.originalTask.taskId).put("model_run_id",modelRunId)
                    .put("runtime_generation",request.runtime.id).put("runtime_config_sha256",request.runtime.source.sha())
                    .put("model_profile",request.config.profile.id).put("compute","npu").put("context_tokens",8192)
                    .put("proposal_only",true).put("grants_input_authority",false).put("business_success_proven",false)
                    .put("hardware_execution_independently_verified",false)
                    .put("app_receipt_file",receipt.appFile).put("app_receipt_sha256",receipt.appSha)
                    .put("app_receipt_bytes",receipt.appBytes).put("raw_text_file",receipt.rawFile)
                    .put("raw_text_sha256",receipt.rawSha).put("raw_text_bytes",receipt.rawBytes)
                    .put("worker_generation",receipt.worker).put("worker_pid",receipt.workerPid)
                    .put("native_receipt_embedded_in_original_app_receipt",true)
                    .put("native_result_file_independently_read",false)
                    .put("model_request_started_elapsed_ms",request.submittedElapsed)
                    .put("app_callback_elapsed_ms",callbackElapsed).put("app_receipt_validated_elapsed_ms",validatedElapsed)
                    .put("elapsed_clock_source","android.os.SystemClock.elapsedRealtime_at_original_app_callsite")
                    .put("binder_callback_observed",false)
                    .put("native_request_deadline_elapsed_ms",request.nativeDeadline)
                    .put("response_deadline_elapsed_ms",request.responseDeadline);
            if(request.ownerFieldSourcesJson!=null)result.put("owner_field_sources",new JSONObject(request.ownerFieldSourcesJson));
            return result;
        }
    }
    private static final class Receipt {
        final String appFile,appSha,rawFile,rawSha,worker;final int appBytes,rawBytes;final long workerPid;
        Receipt(String appFile,String appSha,int appBytes,String rawFile,String rawSha,int rawBytes,String worker,long workerPid){
            this.appFile=appFile;this.appSha=appSha;this.appBytes=appBytes;this.rawFile=rawFile;this.rawSha=rawSha;
            this.rawBytes=rawBytes;this.worker=worker;this.workerPid=workerPid;
        }
    }

    /** Data-only receipt expectations. Passing this validator creates no live proposal. */
    static final class Expected {
        final LocalRuntimeConfig config;final String task,run,runtime,source,promptSha,systemSha,grammarSha,observation,pkg,rawFile;
        final int uid,pid;
        Expected(LocalRuntimeConfig config,String task,String run,String runtime,String source,String prompt,
                DecisionGrammar grammar,String rawFile,int uid,int pid){
            need(configured(config)&&grammar!=null&&SCHEMA.equals(grammar.schema),"EXPECTED_PROFILE_AND_SCHEMA");
            LocalInference.TaskCleanup.requireTaskId(task);LocalInference.TaskCleanup.requireTaskId(run);
            need(runtime!=null&&runtime.matches("[0-9a-f]{32}")&&source!=null&&source.matches("[0-9a-f]{64}")
                    &&uid>0&&pid>0&&rawFile!=null,"EXPECTED_IDENTITY");
            this.config=config;this.task=task;this.run=run;this.runtime=runtime;this.source=source;
            promptSha=hash(prompt.getBytes(StandardCharsets.UTF_8));grammarSha=grammar.sha256;
            systemSha=hash(systemForOwner(prompt).getBytes(StandardCharsets.UTF_8));
            observation=grammar.observationId;pkg=grammar.currentPackage;this.rawFile=rawFile;this.uid=uid;this.pid=pid;
        }
    }
    static void validateReceipt(Expected e,String raw,JSONObject a)throws Exception{
        need(e!=null&&a!=null&&raw!=null&&!raw.isEmpty()&&raw.getBytes(StandardCharsets.UTF_8).length<=16384,"BOUNDED_NATIVE_RECEIPT");
        need(eq(a,"schema","hepta.local-model.task-request.v1")&&eq(a,"run_id",e.run)&&eq(a,"task_id",e.task)
                &&integer(a,"app_uid",e.uid)&&integer(a,"app_pid",e.pid)
                &&eq(a,"runtime_generation_id",e.runtime)&&eq(a,"runtime_configuration_sha256",e.source)
                &&eq(a,"model_profile",e.config.profile.id)&&eq(a,"compute_requested","npu")&&integer(a,"context_tokens",8192)
                &&bool(a,"fallback_allowed",false)&&bool(a,"image_sent_to_model",false)
                &&eq(a,"grammar_schema",SCHEMA)&&eq(a,"grammar_sha256",e.grammarSha)
                &&eq(a,"grammar_observation_id",e.observation)&&eq(a,"grammar_current_package",e.pkg)
                &&eq(a,"prompt_sha256",e.promptSha)&&eq(a,"raw_text_file",e.rawFile)
                &&eq(a,"raw_text_sha256_read",hash(raw.getBytes(StandardCharsets.UTF_8)))
                &&eq(a,"status","request_completed")&&bool(a,"request_committed",true)&&bool(a,"inference_completed",true)
                &&bool(a,"native_result_binding_valid",true)&&bool(a,"grammar_binding_valid",true)
                &&bool(a,"runtime_device_selection_valid",true)&&bool(a,"native_context_budget_valid",true)
                &&bool(a,"cancel_requested",false)&&bool(a,"timeout_observed",false)
                &&a.has("error")&&a.isNull("error"),"ORIGINAL_APP_RECEIPT");
        JSONObject n=a.optJSONObject("native_receipt"),inputs=n==null?null:n.optJSONObject("input_sha256");
        need(n!=null&&inputs!=null&&eq(n,"schema","hepta.geniex-task-request.result.v1")
                &&eq(n,"request_id",e.run)&&eq(n,"task_id",e.task)
                &&eq(n,"runtime",LocalRuntimeConfig.RUNTIME)&&eq(n,"mode",LocalRuntimeConfig.MODE)
                &&eq(n,"model_profile",e.config.profile.id)&&eq(n,"compute_requested","npu")
                &&eq(n,"model_sha256_verified",e.config.profile.sha256)&&integer(n,"model_bytes_verified",e.config.profile.bytes)
                &&integer(n,"n_ctx_create",8192)&&integer(n,"max_tokens",MAX_TOKENS)&&bool(n,"automatic_cpu_fallback",false)
                &&bool(n,"generation_complete",true)&&bool(n,"raw_text_utf8",true)&&bool(n,"raw_text_truncated",false)
                &&eq(n,"raw_text_sha256",hash(raw.getBytes(StandardCharsets.UTF_8)))
                &&integer(n,"raw_text_bytes",raw.getBytes(StandardCharsets.UTF_8).length)
                &&eq(inputs,"prompt",e.promptSha)&&eq(inputs,"system",e.systemSha)
                &&eq(inputs,"grammar",e.grammarSha)&&eq(a,"device_resolved",n.opt("device_resolved"))
                &&e.config.matchesResolvedDevice(n.optString("device_resolved"),
                        !n.has("device_warning")||!n.isNull("device_warning"),n.optInt("n_gpu_layers_create",0))
                &&n.opt("worker_generation") instanceof String
                &&((String)n.opt("worker_generation")).matches("[0-9a-f]{32}")
                &&!e.task.equals(n.opt("worker_generation"))&&eq(a,"worker_generation",n.opt("worker_generation"))
                &&number(a.opt("worker_pid"))>0&&integer(n,"pid",number(a.opt("worker_pid")))
                &&number(a.opt("request_sequence"))>0&&integer(n,"request_sequence",number(a.opt("request_sequence")))
                &&integer(n,"request_status",0)&&bool(n,"worker_retained",true)&&bool(n,"process_exit_observed",false),
                "ORIGINAL_NATIVE_RECEIPT");
    }
    private static boolean eq(JSONObject o,String key,Object expected){return expected!=null&&expected.equals(o.opt(key));}
    private static boolean bool(JSONObject o,String key,boolean expected){return Boolean.valueOf(expected).equals(o.opt(key));}
    private static boolean integer(JSONObject o,String key,long expected){Object n=o.opt(key);return (n instanceof Integer||n instanceof Long)&&((Number)n).longValue()==expected;}
    private static long number(Object n){return n instanceof Integer||n instanceof Long?((Number)n).longValue():-1;}
    private static String hash(byte[] bytes){return MobiMindContract.sha(bytes);}
    private static void need(boolean condition,String why){if(!condition)throw new IllegalStateException("QWEN_NOTE_"+why);}
}
