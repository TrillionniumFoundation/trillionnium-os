package org.trillionnium.hepta.local;

import android.content.*;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.*;
import org.json.JSONObject;

/** One current General task and one private LiteRT service generation. */
final class LiteRtInferenceAdapter implements LocalInference {
    private final Context context;
    private final LocalModelEngine engine;
    private final LocalModelEngine.RuntimeGeneration runtime;
    private final LocalRuntimeConfig config;
    private volatile State state;
    LiteRtInferenceAdapter(Context context,LocalModelEngine engine){
        this.context=context.getApplicationContext();this.engine=engine;runtime=engine.runtimeGeneration();
        config=runtime.configuration();LiteRt021Contract.profile(config);
    }
    @Override public LocalRuntimeConfig configuration(){return config;}
    @Override public boolean requiresObservedBinding(){return true;}
    @Override public long requestCompletionGraceMillis(){return LiteRt021Contract.CLEANUP_MILLIS;}
    @Override public synchronized void beginTask(String taskId){
        TaskCleanup.requireTaskId(taskId);
        if(state!=null||runtime!=engine.runtimeGeneration())throw new IllegalStateException("LiteRT prior task or runtime still owns this adapter");
        final File evidenceFiles;
        try{evidenceFiles=LiteRt021PrivatePaths.files(context);}
        catch(Exception failure){throw new IllegalStateException("private inference root unavailable before reservation",failure);}
        State s=new State(engine.reserveTaskService(taskId),evidenceFiles);state=s;
        s.lease.cancellation(new Runnable(){public void run(){s.signalCancellation();}});
    }
    private State current(){
        State s=state;
        if(s==null||s.ending||!s.lease.current()||runtime!=engine.runtimeGeneration())throw new IllegalStateException("no current LiteRT task");
        return s;
    }
    @Override public void cancelTask(){State s=state;if(s!=null)s.lease.cancel();}
    @Override public Handle generate(String prompt,String system,File image,DecisionGrammar grammar,int maximum,long timeout,Callback callback){
        throw new IllegalArgumentException("LiteRT ordinary tasks require a fresh owned background observation");
    }
    @Override public Handle prepareTask(final CurrentTask task,final long deadline,final PreparationCallback callback){
        final State s=current();
        if(task==null||callback==null||!s.lease.taskId.equals(task.taskId)||deadline<=SystemClock.elapsedRealtime()
                ||deadline>task.taskDeadlineElapsedMillis)throw new IllegalArgumentException("original LiteRT preparation required");
        synchronized(s){if(s.owner!=null)throw new IllegalStateException("LiteRT preparation already issued");s.owner=task;}
        try{engine.submitTaskService(s.lease,new Runnable(){public void run(){
            try{
                s.check(task::requireCurrent,deadline);
                LiteRt021Pins.requireBuilt();
                File model=engine.modelFile().getCanonicalFile();
                runtime.verifier.verify(model,config.profile,()->s.lease.cancelled()||SystemClock.elapsedRealtime()>=deadline);
                s.check(task::requireCurrent,deadline);
                String request=id();
                JSONObject body=new JSONObject().put("task_id",task.taskId).put("worker_generation",s.worker())
                        .put("runtime_generation",runtime.id).put("runtime_config_sha256",runtime.source.sha())
                        .put("model_path",model.getPath()).put("model_sha256",config.profile.sha256).put("model_bytes",config.profile.bytes)
                        .put("context_tokens",config.contextTokens).put("backend","GPU")
                        .put("task_deadline_elapsed_ms",task.taskDeadlineElapsedMillis).put("prepare_deadline_elapsed_ms",deadline)
                        .put("display_id",task.displayId).put("owner_sha256",task.ownerSha256)
                        .put("display_lease_sha256",task.displayLeaseSha256);
                s.record("prepare-request-"+request+".json",body);
                s.connect(deadline,task::requireCurrent);
                JSONObject response=s.call(LiteRt021Contract.PREPARE,"prepared",request,body,deadline,task::requireCurrent,false);
                JSONObject result=response.getJSONObject("body");
                LiteRt021Contract.require(result.getBoolean("engine_initialized"),"LiteRT Engine did not initialize");
                s.check(task::requireCurrent,deadline);
                byte[] saved=s.record("prepare-result-"+request+".json",response);
                if(saved.length>65536)throw new IOException("preparation receipt exceeds bound");
                s.ready=true;
                callback.onReady(new PreparedTask(task.taskId,s.worker(),LiteRt021Contract.sha(saved),saved.length,SystemClock.elapsedRealtime()));
            }catch(Throwable failure){s.lease.cancel();callback.onFailure(String.valueOf(failure),false);}
        }});}catch(RuntimeException failure){s.lease.cancel();callback.onFailure(String.valueOf(failure),false);}
        return new Handle(){public void cancel(){s.lease.cancel();}};
    }
    @Override public Handle generateBound(final String prompt,final String system,final CurrentObservation observation,
            final DecisionGrammar grammar,final int maximum,final long timeout,final Callback callback){
        final State s=current();
        if(observation==null||callback==null||!s.ready||s.owner==null||!s.lease.taskId.equals(observation.taskId)
                ||!s.owner.displayLeaseSha256.equals(observation.displayLeaseSha256)||!s.owner.packageName.equals(observation.packageName)
                ||s.owner.taskDeadlineElapsedMillis!=observation.taskDeadlineElapsedMillis||maximum!=256||timeout<1||timeout>90000
                ||grammar==null||!observation.observationId.equals(grammar.observationId)||!observation.packageName.equals(grammar.currentPackage))
            throw new IllegalArgumentException("same prepared task and current General action domain required");
        LiteRt021Contract.bytes(prompt,65536);LiteRt021Contract.bytes(system,16384);
        final String schema=grammar.liteRtJsonSchema();
        final String request=id();
        final long deadline=SystemClock.elapsedRealtime()+timeout;
        if(deadline>observation.taskDeadlineElapsedMillis)throw new IllegalArgumentException("inference cannot extend original task");
        try{engine.submitTaskService(s.lease,new Runnable(){public void run(){
            try{
                s.check(observation::requireCurrent,deadline);
                JSONObject body=new JSONObject().put("task_id",observation.taskId).put("worker_generation",s.worker()).put("request_id",request)
                        .put("runtime_generation",runtime.id).put("runtime_config_sha256",runtime.source.sha())
                        .put("system",system).put("prompt",prompt).put("response_schema",new JSONObject(schema))
                        .put("system_sha256",LiteRt021Contract.sha(system.getBytes(StandardCharsets.UTF_8)))
                        .put("prompt_sha256",LiteRt021Contract.sha(prompt.getBytes(StandardCharsets.UTF_8)))
                        .put("response_schema_sha256",LiteRt021Contract.sha(schema.getBytes(StandardCharsets.UTF_8)))
                        .put("max_output_tokens",maximum).put("request_deadline_elapsed_ms",deadline)
                        .put("observation_id",observation.observationId).put("observation_sha256",observation.observationSha256)
                        .put("owner_sha256",observation.ownerSha256).put("display_id",observation.displayId)
                        .put("display_lease_sha256",observation.displayLeaseSha256).put("package",observation.packageName);
                s.record("request-"+request+".json",body);
                JSONObject response=s.call(LiteRt021Contract.GENERATE,"generated",request,body,deadline,observation::requireCurrent,false);
                String raw=recordGeneratedReceiptAndRequireInference(response,
                        value->s.record("result-"+request+".json",value));
                // Same production parser and completion predicate; execution remains in GeneralAppSession.
                grammar.requireCompletionStatus(ActionDecision.parse(raw,grammar.schema));
                s.check(observation::requireCurrent,deadline);
                callback.onSuccess(raw,request);
            }catch(Throwable failure){s.lease.cancel();callback.onFailure(String.valueOf(failure),false);}
        }});}catch(RuntimeException failure){s.lease.cancel();callback.onFailure(String.valueOf(failure),false);}
        return new Handle(){public void cancel(){s.lease.cancel();}};
    }

    /** Same prepared service task, with no new model reservation or input authority. */
    void requireCalculatorTask(CurrentTask original)throws Exception{
        State s=current();
        if(original==null||original!=s.owner||!s.ready||s.lease.deathObserved()
                ||!GeneralAppCalculatorTool.liteRtConfigured(config)||s.noteRequest!=null||s.searchRequest!=null)
            throw new IllegalStateException("original prepared LiteRT calculator task required");
        s.check(original::requireCurrent,original.taskDeadlineElapsedMillis);
    }
    JSONObject calculatorReceipt(CurrentTask original,String requestId,String raw,String observationId,String observationSha,
            String prompt,String schema,JSONObject modelRecord)throws Exception{
        requireCalculatorTask(original);LiteRt021Contract.id(requestId);State s=current();
        JSONObject scope=new JSONObject().put("task_id",original.taskId).put("owner_sha256",original.ownerSha256)
                .put("worker_generation",s.worker()).put("request_id",requestId)
                .put("runtime_generation",runtime.id).put("runtime_config_sha256",runtime.source.sha())
                .put("model_profile",config.profile.id).put("compute",config.compute)
                .put("context_tokens",config.contextTokens).put("threads",config.threads)
                .put("model_sha256",config.profile.sha256).put("model_bytes",config.profile.bytes)
                .put("module_sha256",LiteRt021Pins.MODULE_SHA256)
                .put("app_uid",android.os.Process.myUid()).put("worker_pid",s.workerPid)
                .put("display_id",original.displayId).put("display_lease_sha256",original.displayLeaseSha256)
                .put("package",original.packageName).put("task_deadline_elapsed_ms",original.taskDeadlineElapsedMillis)
                .put("observation_id",observationId).put("observation_sha256",observationSha);
        for(String k:new String[]{"model_request_started_elapsed_ms","original_model_deadline_elapsed_ms","original_round_deadline_elapsed_ms","app_callback_elapsed_ms","app_model_record_elapsed_ms"})
            scope.put(k,modelRecord.getLong(k));
        MobiMindPrivateFiles.Read request=MobiMindPrivateFiles.read(new File(s.directory,"request-"+requestId+".json"),LiteRt021Contract.WIRE_LIMIT+1,true);
        MobiMindPrivateFiles.Read response=MobiMindPrivateFiles.read(new File(s.directory,"result-"+requestId+".json"),LiteRt021Contract.WIRE_LIMIT+1,true);
        JSONObject proof=GeneralAppCalculatorTool.litertReplyProof(scope,request.bytes,response.bytes,prompt,schema,raw);
        requireCalculatorTask(original);return proof;
    }
    /** Retain the already authenticated reply before applying the unchanged inference gates. */
    interface GeneratedReceiptRecorder { void record(JSONObject response)throws Exception; }
    static String recordGeneratedReceiptAndRequireInference(JSONObject response,GeneratedReceiptRecorder recorder)throws Exception{
        recorder.record(response);
        JSONObject result=response.getJSONObject("body");
        LiteRt021Contract.successfulInference(result);
        return result.getString("raw_text");
    }
    /** A single explicit write_note proposal on the already prepared task. */
    static final String NOTE_SYSTEM="你是运行在手机本地的指令规划器。根据用户指令提出一次 write_note 工具调用。title 和 content 必须原样提取，不能补充、删改或宣称已执行。只输出与提供 JSON Schema 一致的 JSON。后续 App 操作和结果核对由工具完成。";
    static final String NOTE_BODY_PREFIX_SYSTEM=NOTE_SYSTEM+"\n"+"对于完整的明确新建笔记请求，如果没有单独给出标题，title 必须取完整正文开头到首个分隔符（，,。.!！?？;；或换行）之前的原文前缀，最多24个Unicode标量；不去空格、不概括、不补字。content 必须保留完整正文。正文中的时间只作笔记内容，不推断或设置提醒。";
    /** Select data instructions from the complete immutable owner parser only. */
    static String noteSystemForOwner(String owner){
        return GeneralAppNoteFields.parse(owner).naturalOwner==null?NOTE_SYSTEM:NOTE_BODY_PREFIX_SYSTEM;
    }
    static String nativeNoteSystemForOwner(String owner){
        return noteSystemForOwner(owner)+"\nJSON Schema:\n"+NOTE_SCHEMA;
    }
    static final String NOTE_SCHEMA="{\"type\":\"object\",\"properties\":{\"tool\":{\"const\":\"write_note\"},\"title\":{\"type\":\"string\",\"minLength\":1,\"maxLength\":120},\"content\":{\"type\":\"string\",\"minLength\":1,\"maxLength\":2048}},\"required\":[\"tool\",\"title\",\"content\"],\"additionalProperties\":false}";
    static final String NOTE_OWNER_SCHEMA_CONTRACT="hepta.litert021.note-owner-exact-schema.v1";
    /** Data-only restriction from the original parser; it creates no write authority. */
    static String noteSchemaForOwner(String owner,String expectedTitle,String expectedContent)throws Exception{
        GeneralAppNoteFields.Fields fields=GeneralAppNoteFields.parse(owner);
        LiteRt021Contract.require(!fields.ambiguous&&GeneralAppNoteFields.writeRequested(fields)
                &&!GeneralAppNoteFields.writeForbidden(fields),"complete original note owner required");
        NoteFields.requireExpected(fields.title,fields.body);
        LiteRt021Contract.require(fields.title.equals(expectedTitle)&&fields.body.equals(expectedContent),
                "note schema fields differ from the complete original owner");
        JSONObject schema=new JSONObject(NOTE_SCHEMA),properties=schema.getJSONObject("properties");
        properties.getJSONObject("title").put("const",fields.title);
        properties.getJSONObject("content").put("const",fields.body);
        String wire=schema.toString();LiteRt021Contract.bytes(wire,65536);return wire;
    }
    interface NoteEvidenceSink { void record(String name,JSONObject value)throws Exception; }
    /** Preserve returned data before accepting it. This record never grants a proposal or tool. */
    static NoteFields recordedNoteFields(JSONObject response,String requestId,String systemSha,String promptSha,
            String schemaSha,String expectedTitle,String expectedContent,NoteEvidenceSink evidence)throws Exception{
        return recordedNoteFields(response,requestId,systemSha,promptSha,schemaSha,expectedTitle,expectedContent,evidence,null);
    }
    /** The validated diagnostic follows request identity checks and precedes owner-field acceptance. */
    static NoteFields recordedNoteFields(JSONObject response,String requestId,String systemSha,String promptSha,
            String schemaSha,String expectedTitle,String expectedContent,NoteEvidenceSink evidence,
            NoteEvidenceSink validatedDiagnostic)throws Exception{
        LiteRt021Contract.id(requestId);
        String responseWire=response.toString();
        byte[] responseBytes=LiteRt021Contract.bytes(responseWire,LiteRt021Contract.WIRE_LIMIT);
        JSONObject unadmitted=new JSONObject().put("schema","hepta.litert021.note-generated-unadmitted.v1")
                .put("request_id",requestId).put("proposal_admitted",false).put("business_success",false)
                .put("model_output_executes_tools",false).put("serialized_record_grants_authority",false)
                .put("response_payload_utf8_bytes",responseBytes.length)
                .put("response_payload_sha256",LiteRt021Contract.sha(responseBytes))
                .put("generated_response",new JSONObject(responseWire));
        evidence.record("note-generated-unadmitted-"+requestId+".json",unadmitted);
        JSONObject result=response.getJSONObject("body");LiteRt021Contract.successfulInference(result);
        if(!requestId.equals(result.getString("request_id"))
                ||!systemSha.equals(result.getString("system_sha256"))
                ||!promptSha.equals(result.getString("prompt_sha256"))
                ||!schemaSha.equals(result.getString("response_schema_sha256")))
            throw new IOException("note inference receipt differs from the complete original request");
        if(validatedDiagnostic!=null)validatedDiagnostic.record("note-response-"+requestId+".json",response);
        return NoteFields.parse(result.getString("raw_text"),expectedTitle,expectedContent);
    }
    static final class NoteRequest {
        final CurrentTask originalTask;
        final String originalInstruction,expectedTitle,expectedContent,modelRunId,system,ownerFieldSourcesJson,schemaWire;
        private final LiteRtInferenceAdapter adapter;
        private final State originalState;
        private volatile boolean submitted;
        private NoteRequest(LiteRtInferenceAdapter adapter,State state,CurrentTask task,
                String instruction,String title,String content)throws Exception{
            this.adapter=adapter;originalState=state;originalTask=task;originalInstruction=instruction;
            expectedTitle=title;expectedContent=content;modelRunId=id();system=noteSystemForOwner(instruction);
            schemaWire=noteSchemaForOwner(instruction,title,content);
            java.util.Map<String,Object> sources=GeneralAppNoteFields.parse(instruction).sourceEvidence(instruction);
            ownerFieldSourcesJson=sources==null?null:new JSONObject(sources).toString();
        }
    }
    interface NoteProposalCallback {
        void onProposal(NoteRequest exactRequest,NoteProposal proposal);
        void onFailure(String error,boolean cleanupKnown);
    }
    final class NoteProposal {
        final String tool="write_note",title,content,rawText,rawTextSha256,modelRunId,modelReceiptSha256;
        private final NoteRequest request;
        private NoteProposal(NoteRequest request,NoteFields fields,String raw,String receipt){
            this.request=request;title=fields.title;content=fields.content;rawText=raw;
            rawTextSha256=LiteRt021Contract.sha(raw.getBytes(StandardCharsets.UTF_8));
            modelRunId=request.modelRunId;modelReceiptSha256=receipt;
        }
        void requireCurrent(CurrentTask sameTask,NoteRequest sameRequest)throws Exception{
            if(sameRequest!=request||sameTask!=request.originalTask)
                throw new IllegalStateException("note proposal belongs to another original task/request object");
            requireNoteRequest(request,false);
        }
    }
    /** Shared parser for the model's three data fields; no Android authority can be decoded here. */
    static final class NoteFields {
        final String title,content;
        private NoteFields(String title,String content){this.title=title;this.content=content;}
        static void requireExpected(String title,String content){
            if(title==null||content==null||title.isEmpty()||content.isEmpty()
                    ||!GeneralAppTextContract.permitsTypeText(title)||!GeneralAppTextContract.permitsTypeText(content)
                    ||title.codePointCount(0,title.length())>120)
                throw new IllegalArgumentException("note title requires 1..120 scalars; content 1..1024 scalars; each <=4096 UTF-8 bytes, unchanged");
        }
        static NoteFields parse(String raw,String expectedTitle,String expectedContent)throws Exception{
            requireExpected(expectedTitle,expectedContent);LiteRt021Contract.bytes(raw,65536);
            org.json.JSONTokener tokens=new org.json.JSONTokener(raw);Object value=tokens.nextValue();
            if(!(value instanceof JSONObject)||tokens.nextClean()!=0)throw new IllegalArgumentException("one complete note proposal JSON object required");
            JSONObject object=(JSONObject)value;
            if(object.length()!=3||!object.has("tool")||!object.has("title")||!object.has("content")
                    ||!(object.opt("tool") instanceof String)||!(object.opt("title") instanceof String)
                    ||!(object.opt("content") instanceof String)||!"write_note".equals(object.getString("tool")))
                throw new IllegalArgumentException("only tool/title/content with write_note are allowed");
            String title=object.getString("title"),content=object.getString("content");requireExpected(title,content);
            if(!expectedTitle.equals(title)||!expectedContent.equals(content))
                throw new IllegalArgumentException("model note fields differ from the original user fields");
            return new NoteFields(title,content);
        }
    }
    NoteRequest noteRequest(CurrentTask task,String originalInstruction,String expectedTitle,String expectedContent)throws Exception{
        State s=current();
        if(task==null||task!=s.owner||!s.ready||!config.litert021TextToolsConfiguration())
            throw new IllegalArgumentException("original prepared CurrentTask and exact LiteRT profile configuration required");
        LiteRt021Contract.bytes(originalInstruction,65536);NoteFields.requireExpected(expectedTitle,expectedContent);
        LiteRt021Contract.require(task.ownerSha256.equals(LiteRt021Contract.sha(originalInstruction.getBytes(StandardCharsets.UTF_8))),
                "note instruction differs from the original prepared task owner");
        s.check(task::requireCurrent,task.taskDeadlineElapsedMillis);
        synchronized(s){
            if(s.noteRequest!=null||s.searchRequest!=null)throw new IllegalStateException("one high-level proposal request per original task");
            NoteRequest request=new NoteRequest(this,s,task,originalInstruction,expectedTitle,expectedContent);
            s.noteRequest=request;return request;
        }
    }
    private State requireNoteRequest(NoteRequest request,boolean beforeSubmission)throws Exception{
        State s=current();
        if(request==null||request.adapter!=this||request.originalState!=s||request!=s.noteRequest
                ||request.originalTask!=s.owner||!s.ready||s.lease.deathObserved()
                ||(beforeSubmission&&request.submitted))
            throw new IllegalStateException("note request is no longer the prepared original task");
        s.check(request.originalTask::requireCurrent,request.originalTask.taskDeadlineElapsedMillis);return s;
    }
    Handle proposeNote(final NoteRequest request,final long timeout,final NoteProposalCallback callback)throws Exception{
        if(request==null||callback==null||timeout<1||timeout>90000)throw new IllegalArgumentException("bounded note proposal callback required");
        final State s;
        synchronized(request){s=requireNoteRequest(request,true);request.submitted=true;}
        final CurrentTask task=request.originalTask;
        final long deadline=SystemClock.elapsedRealtime()+timeout;
        if(deadline>task.taskDeadlineElapsedMillis)throw new IllegalArgumentException("note proposal cannot extend original task");
        try{engine.submitTaskService(s.lease,new Runnable(){public void run(){
            try{
                requireNoteRequest(request,false);s.check(task::requireCurrent,deadline);
                JSONObject schema=new JSONObject(request.schemaWire);
                String schemaWire=schema.toString();
                String systemSha=LiteRt021Contract.sha(request.system.getBytes(StandardCharsets.UTF_8));
                String promptSha=LiteRt021Contract.sha(request.originalInstruction.getBytes(StandardCharsets.UTF_8));
                String schemaSha=LiteRt021Contract.sha(schemaWire.getBytes(StandardCharsets.UTF_8));
                JSONObject body=new JSONObject().put("task_id",task.taskId).put("worker_generation",s.worker())
                        .put("request_id",request.modelRunId).put("runtime_generation",runtime.id)
                        .put("runtime_config_sha256",runtime.source.sha()).put("system",request.system)
                        .put("prompt",request.originalInstruction).put("response_schema",schema)
                        .put("system_sha256",systemSha).put("prompt_sha256",promptSha).put("response_schema_sha256",schemaSha)
                        .put("max_output_tokens",256).put("request_deadline_elapsed_ms",deadline)
                        .put("owner_sha256",task.ownerSha256).put("display_id",task.displayId)
                        .put("display_lease_sha256",task.displayLeaseSha256).put("package",task.packageName)
                        .put("proposal_contract","hepta.local-note-tool-proposal.v1").put("model_output_executes_tools",false)
                        .put("note_schema_contract",NOTE_OWNER_SCHEMA_CONTRACT);
                if(request.ownerFieldSourcesJson!=null)body.put("owner_field_sources",new JSONObject(request.ownerFieldSourcesJson));
                s.record("note-request-"+request.modelRunId+".json",body);
                JSONObject response=s.call(LiteRt021Contract.GENERATE,"generated",request.modelRunId,body,deadline,task::requireCurrent,false);
                NoteFields fields=recordedNoteFields(response,request.modelRunId,systemSha,promptSha,schemaSha,
                        request.expectedTitle,request.expectedContent,s::record,(diagnosticName,validatedResponse)->{
                        String validatedRaw=validatedResponse.getJSONObject("body").getString("raw_text");
                        // Preserve the validated local response even when strict owner fields reject it.
                        // This diagnostic never substitutes for the accepted note-result below.
                        s.record(diagnosticName,new JSONObject()
                                .put("schema","hepta.litert021.note-response-diagnostic.v1")
                                .put("task_id",task.taskId).put("worker_generation",s.worker())
                                .put("runtime_generation",runtime.id).put("request_id",request.modelRunId)
                                .put("owner_sha256",task.ownerSha256)
                                .put("recorded_elapsed_ms",SystemClock.elapsedRealtime())
                                .put("response_identity_validated",true).put("note_fields_checked",false)
                                .put("business_accepted",false).put("grants_action_authority",false)
                                .put("raw_text_sha256",LiteRt021Contract.sha(validatedRaw.getBytes(StandardCharsets.UTF_8)))
                                .put("response",validatedResponse));
                    });
                String raw=response.getJSONObject("body").getString("raw_text");
                requireNoteRequest(request,false);s.check(task::requireCurrent,deadline);
                byte[] saved=s.record("note-result-"+request.modelRunId+".json",response);
                NoteProposal proposal=new NoteProposal(request,fields,raw,LiteRt021Contract.sha(saved));
                proposal.requireCurrent(task,request);callback.onProposal(request,proposal);
            }catch(Throwable failure){s.lease.cancel();callback.onFailure(String.valueOf(failure),false);}
        }});}catch(RuntimeException failure){s.lease.cancel();callback.onFailure(String.valueOf(failure),false);}
        return new Handle(){public void cancel(){s.lease.cancel();}};
    }

    interface SearchEvidenceSink { void record(String name,JSONObject value)throws Exception; }
    /** Retain the original generated response even if its owner fields fail.
     * This immutable diagnostic is never an accepted proposal or tool permit. */
    static JSONObject recordedSearchFields(JSONObject response,String requestId,String systemSha,String promptSha,
            String schemaSha,GeneralAppSearchProposal.Spec spec,SearchEvidenceSink evidence)throws Exception{
        LiteRt021Contract.id(requestId);
        if(response==null||spec==null||evidence==null)throw new IllegalArgumentException("original search response and evidence sink required");
        String wire=response.toString();byte[] bytes=LiteRt021Contract.bytes(wire,LiteRt021Contract.WIRE_LIMIT);
        JSONObject unadmitted=new JSONObject().put("schema","hepta.litert021.search-generated-unadmitted.v1")
                .put("request_id",requestId).put("owner_sha256",spec.ownerSha).put("tool",spec.tool)
                .put("proposal_admitted",false).put("business_success",false)
                .put("model_output_executes_tools",false).put("serialized_record_grants_authority",false)
                .put("response_payload_utf8_bytes",bytes.length).put("response_payload_sha256",LiteRt021Contract.sha(bytes))
                .put("generated_response",new JSONObject(wire));
        evidence.record("search-generated-unadmitted-"+requestId+".json",unadmitted);
        JSONObject result=response.getJSONObject("body");LiteRt021Contract.successfulInference(result);
        if(!requestId.equals(result.getString("request_id"))||!systemSha.equals(result.getString("system_sha256"))
                ||!promptSha.equals(result.getString("prompt_sha256"))||!schemaSha.equals(result.getString("response_schema_sha256")))
            throw new IOException("search inference receipt differs from the complete original request");
        return spec.parseProposal(result.getString("raw_text"));
    }
    /** One real high-level search proposal on the already prepared worker. */
    static final class SearchRequest {
        final CurrentTask originalTask;final GeneralAppSearchProposal.Spec spec;final String modelRunId;
        private final LiteRtInferenceAdapter adapter;private final State originalState;private boolean submitted;
        private SearchRequest(LiteRtInferenceAdapter a,State s,CurrentTask t,GeneralAppSearchProposal.Spec spec){
            adapter=a;originalState=s;originalTask=t;this.spec=spec;modelRunId=id();
        }
    }
    interface SearchProposalCallback {
        void onProposal(SearchRequest exactRequest,SearchProposal proposal);
        void onFailure(String error,boolean cleanupKnown);
    }
    final class SearchProposal {
        final String rawText,modelRunId,modelReceiptSha256;
        final GeneralAppSearchProposal.Spec spec;
        private final SearchRequest request;
        private final String fieldsJson;
        private SearchProposal(SearchRequest request,JSONObject fields,String raw,String receipt){
            this.request=request;spec=request.spec;fieldsJson=fields.toString();rawText=raw;
            modelRunId=request.modelRunId;modelReceiptSha256=receipt;
        }
        JSONObject fields()throws Exception{return new JSONObject(fieldsJson);}
        void requireCurrent(CurrentTask original,SearchRequest same)throws Exception{
            if(same!=request||original!=request.originalTask)throw new IllegalStateException("search proposal belongs to another original task/request");
            requireSearchRequest(request,false);
        }
    }
    SearchRequest searchRequest(CurrentTask task,String originalInstruction)throws Exception{
        State s=current();GeneralAppSearchProposal.Spec spec=GeneralAppSearchProposal.Spec.parse(originalInstruction,task==null?null:task.packageName);
        if(task==null||task!=s.owner||!s.ready||!config.litert021TextToolsConfiguration()||spec==null||!task.ownerSha256.equals(spec.ownerSha))
            throw new IllegalArgumentException("original prepared exact-profile LiteRT task and complete literal search owner required");
        s.check(task::requireCurrent,task.taskDeadlineElapsedMillis);
        synchronized(s){
            if(s.noteRequest!=null||s.searchRequest!=null)throw new IllegalStateException("one high-level proposal per original task");
            SearchRequest request=new SearchRequest(this,s,task,spec);s.searchRequest=request;return request;
        }
    }
    private State requireSearchRequest(SearchRequest r,boolean before)throws Exception{
        State s=current();
        if(r==null||r.adapter!=this||r.originalState!=s||r!=s.searchRequest||r.originalTask!=s.owner
                ||!s.ready||s.lease.deathObserved()||(before&&r.submitted))
            throw new IllegalStateException("search request is no longer the prepared original task");
        s.check(r.originalTask::requireCurrent,r.originalTask.taskDeadlineElapsedMillis);return s;
    }
    Handle proposeSearch(final SearchRequest request,final long timeout,final SearchProposalCallback callback)throws Exception{
        if(request==null||callback==null||timeout<1||timeout>90000)throw new IllegalArgumentException("bounded search proposal callback required");
        final State s;synchronized(request){s=requireSearchRequest(request,true);request.submitted=true;}
        final CurrentTask task=request.originalTask;final long deadline=SystemClock.elapsedRealtime()+timeout;
        if(deadline>task.taskDeadlineElapsedMillis)throw new IllegalArgumentException("search proposal cannot extend original task");
        try{engine.submitTaskService(s.lease,new Runnable(){public void run(){
            try{
                requireSearchRequest(request,false);s.check(task::requireCurrent,deadline);
                JSONObject schema=request.spec.schema();String schemaWire=schema.toString();
                String systemSha=LiteRt021Contract.sha(request.spec.system().getBytes(StandardCharsets.UTF_8));
                String promptSha=LiteRt021Contract.sha(request.spec.owner.getBytes(StandardCharsets.UTF_8));
                String schemaSha=LiteRt021Contract.sha(schemaWire.getBytes(StandardCharsets.UTF_8));
                JSONObject body=new JSONObject().put("task_id",task.taskId).put("worker_generation",s.worker())
                        .put("request_id",request.modelRunId).put("runtime_generation",runtime.id)
                        .put("runtime_config_sha256",runtime.source.sha()).put("system",request.spec.system())
                        .put("prompt",request.spec.owner).put("response_schema",schema)
                        .put("system_sha256",systemSha).put("prompt_sha256",promptSha).put("response_schema_sha256",schemaSha)
                        .put("max_output_tokens",256).put("request_deadline_elapsed_ms",deadline)
                        .put("owner_sha256",task.ownerSha256).put("display_id",task.displayId).put("display_lease_sha256",task.displayLeaseSha256)
                        .put("package",task.packageName).put("proposal_contract","hepta.local-read-only-search-proposal.v1")
                        .put("model_output_executes_tools",false);
                s.record("search-request-"+request.modelRunId+".json",body);
                JSONObject response=s.call(LiteRt021Contract.GENERATE,"generated",request.modelRunId,body,deadline,task::requireCurrent,false);
                JSONObject fields=recordedSearchFields(response,request.modelRunId,systemSha,promptSha,schemaSha,request.spec,
                        new SearchEvidenceSink(){public void record(String name,JSONObject value)throws Exception{s.record(name,value);}});
                String raw=response.getJSONObject("body").getString("raw_text");
                requireSearchRequest(request,false);s.check(task::requireCurrent,deadline);
                byte[] saved=s.record("search-result-"+request.modelRunId+".json",response);
                SearchProposal proposal=new SearchProposal(request,fields,raw,LiteRt021Contract.sha(saved));
                proposal.requireCurrent(task,request);callback.onProposal(request,proposal);
            }catch(Throwable failure){s.lease.cancel();callback.onFailure(String.valueOf(failure),false);}
        }});}catch(RuntimeException failure){s.lease.cancel();callback.onFailure(String.valueOf(failure),false);}
        return new Handle(){public void cancel(){s.lease.cancel();}};
    }

    @Override public TaskCleanup endTask(){State s=state;return s==null?TaskCleanup.noWorker():endTask(s.lease.taskId);}
    @Override public TaskCleanup endTask(String expectedTask){
        return finishTask(expectedTask,SystemClock.elapsedRealtime()+LiteRt021Contract.CLEANUP_MILLIS);
    }
    private TaskCleanup finishTask(String expectedTask,long deadline){
        LiteRt021BindingCleanup.requireOffMain();
        TaskCleanup.requireTaskId(expectedTask);final State s;
        synchronized(this){
            s=state;if(s==null)return TaskCleanup.noWorker(expectedTask);
            if(!expectedTask.equals(s.lease.taskId)||s.finishing)throw new IllegalStateException("foreign or concurrent LiteRT cleanup");
            s.finishing=true;s.ending=true;s.lease.endRequests();
        }
        JSONObject close=null;String error=null;
        try{
            IBinder bound=s.remote;
            if(bound!=null&&!s.lease.deathObserved()&&s.pending==null){
                try{close=s.call(LiteRt021Contract.CLOSE,"closed",id(),new JSONObject().put("task_id",expectedTask)
                        .put("worker_generation",s.worker()),Math.min(deadline-2000,SystemClock.elapsedRealtime()+10000),null,true);}
                catch(Exception failure){error=failure.toString();s.lease.cancel();}
            }else if(s.lease.dispatchedAny()&&!s.lease.deathObserved())s.lease.cancel();
            s.unbind();
            while(!s.lease.cleanupKnown()&&SystemClock.elapsedRealtime()<deadline){
                s.unbind();
                if(!s.lease.workerAttached()||s.lease.cleanupBindingActive())try{s.bindingCleanup.attempt(deadline,s.owner==null?0:s.owner.taskDeadlineElapsedMillis);}catch(Exception unavailable){error=unavailable.toString();}
                if(!s.lease.cleanupKnown())s.death.await(Math.min(100,Math.max(1,deadline-SystemClock.elapsedRealtime())),TimeUnit.MILLISECONDS);
            }
            JSONObject receipt=new JSONObject().put("schema","hepta.litert021.task-terminal.v1")
                    .put("task_id",expectedTask).put("worker_generation",s.worker()).put("runtime_generation",runtime.id)
                    .put("runtime_config_sha256",runtime.source.sha()).put("model_profile",config.profile.id)
                    .put("runtime","litert_lm").put("sdk_version",LiteRt021Pins.SDK_VERSION)
                    .put("module_sha256",LiteRt021Pins.MODULE_SHA256).put("requested_backend","GPU")
                    .put("bind_dispatched",s.lease.dispatchedAny()).put("worker_binder_attached",s.lease.workerAttached())
                    .put("owned_binder_death_observed",s.lease.deathObserved()).put("cleanup_known",s.lease.cleanupKnown())
                    .put("unbind_returned",s.unbound).put("bind_call_returned",s.bindReturned)
                    .put("cleanup_basis",s.lease.cleanupBasis())
                    .put("cleanup_reconciliation",s.bindingCleanup.evidence())
                    .put("acknowledged_worker_pid",s.workerPid)
                    .put("last_callback_transport",s.lastCallbackTransport==null?JSONObject.NULL:s.lastCallbackTransport)
                    .put("close_response",close==null?JSONObject.NULL:close)
                    .put("error",error==null?JSONObject.NULL:error).put("external_model_used",false)
                    .put("phone_tools_executed_by_worker",0).put("recorded_elapsed_ms",SystemClock.elapsedRealtime());
            byte[] raw=s.record("terminal-"+id()+".json",receipt);
            TaskCleanup proof=s.lease.publishTerminal(LiteRt021Contract.sha(raw));
            if(proof.cleanupKnown){s.reaper.shutdownNow();synchronized(this){if(state==s)state=null;}}
            return proof;
        }catch(Throwable failure){
            s.lease.cancel();return new TaskCleanup(false,s.lease.workerAttached(),s.lease.deathObserved(),null,s.worker(),expectedTask,false,null);
        }finally{
            s.finishing=false;
            if(s.lease.current()&&!s.lease.cleanupKnown())try{
                s.lease.retainForUserReconciliation(new LocalModelEngine.RetainedTaskReconciliation(){
                    public long windowNanos(){return TimeUnit.MILLISECONDS.toNanos(LiteRt021Contract.CLEANUP_MILLIS);}
                    public void reconcile(long submitted,long until){
                        long remaining=TimeUnit.NANOSECONDS.toMillis(until-System.nanoTime());
                        if(remaining>0&&state==s&&!s.finishing)finishTask(expectedTask,SystemClock.elapsedRealtime()+remaining);
                    }
                });
            }catch(RuntimeException ignored){}
        }
    }
    private static String id(){return UUID.randomUUID().toString().replace("-","");}
    private final class State {
        final LocalModelEngine.ServiceTaskLease lease;
        final CountDownLatch connected=new CountDownLatch(1),death=new CountDownLatch(1);
        final ScheduledExecutorService reaper=Executors.newSingleThreadScheduledExecutor();
        final File directory;
        final LiteRt021BindingCleanup bindingCleanup;
        volatile CurrentTask owner;
        volatile NoteRequest noteRequest;
        volatile SearchRequest searchRequest;
        volatile boolean ready,ending,finishing,bindAttempted,bindReturned,bindRegistered,unbound,unbinding;
        volatile IBinder remote;
        volatile int workerPid=-1;
        volatile JSONObject lastCallbackTransport;
        volatile String connectionError;
        volatile Rpc pending;
        State(LocalModelEngine.ServiceTaskLease lease,File evidenceFiles){this.lease=lease;bindingCleanup=new LiteRt021BindingCleanup(context,lease);directory=new File(new File(evidenceFiles,"litert021-runs"),lease.taskId);}
        String worker(){return lease.generation();}
        void check(Currentness current,long deadline)throws Exception{
            if(!lease.current()||lease.cancelled()||ending||runtime!=engine.runtimeGeneration()
                    ||SystemClock.elapsedRealtime()>=deadline)throw new IOException("LiteRT task/request is cancelled, changed or expired");
            runtime.source.unchanged();if(current!=null)current.requireCurrent();
        }
        byte[] record(String name,JSONObject value)throws Exception{
            if(!LiteRt021PrivatePaths.files(context).equals(directory.getParentFile().getParentFile()))throw new IOException("inference Context root changed");
            if(!directory.getCanonicalFile().equals(directory.getAbsoluteFile()))throw new IOException("LiteRT evidence directory is linked");
            if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("cannot create LiteRT task evidence directory");
            if(!directory.getCanonicalFile().equals(directory.getAbsoluteFile()))throw new IOException("LiteRT evidence directory is linked");
            byte[] raw=(value.toString()+"\n").getBytes(StandardCharsets.UTF_8);
            MobiMindPrivateFiles.writeNew(new File(directory,name),raw);return raw;
        }
        void connect(long deadline,Currentness current)throws Exception{
            check(current,deadline);lease.dispatched();
            Intent intent=new Intent(context,LiteRt021Service.class).putExtra("task_id",lease.taskId)
                    .putExtra("worker_generation",worker()).putExtra("task_deadline_elapsed_ms",owner.taskDeadlineElapsedMillis);
            bindAttempted=true;
            try{bindRegistered=context.bindService(intent,connection,Context.BIND_AUTO_CREATE|Context.BIND_IMPORTANT);}
            finally{lease.bindReturned();bindReturned=true;}
            if(!bindRegistered)throw new IOException("private LiteRT bind was not accepted; dispatch remains unproven");
            while(!connected.await(100,TimeUnit.MILLISECONDS))check(current,deadline);
            check(current,deadline);
            if(connectionError!=null||remote==null||!remote.isBinderAlive())throw new IOException("private LiteRT connection failed: "+connectionError);
        }
        final ServiceConnection connection=new ServiceConnection(){
            public void onServiceConnected(ComponentName name,IBinder binder){
                try{
                    if(!new ComponentName(context,LiteRt021Service.class).equals(name))throw new IOException("private component identity differs");
                    synchronized(State.this){if(remote!=null)throw new IOException("private service reconnected unexpectedly");lease.attach(binder);remote=binder;}
                    final IBinder held=binder;
                    try{held.linkToDeath(new IBinder.DeathRecipient(){public void binderDied(){died(held);}},0);}
                    catch(RemoteException alreadyDead){died(held);}
                    connected.countDown();
                    if(lease.cancelled()||ending){signalCancellation();unbind();}
                }catch(Exception failure){connectionError=failure.toString();connected.countDown();signalCancellation();}
            }
            public void onServiceDisconnected(ComponentName name){connectionError="service disconnected";}
            public void onBindingDied(ComponentName name){connectionError="service binding died";connected.countDown();}
            public void onNullBinding(ComponentName name){connectionError="service returned no binder";connected.countDown();}
        };
        void died(IBinder binder){
            lease.observedDeath(binder);death.countDown();
            Rpc p=pending;if(p!=null){p.failure="owned service process exited";p.done.countDown();}
        }
        final Binder resultBinder=new Binder(){
            @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags)throws RemoteException{
                if(code==INTERFACE_TRANSACTION){if(reply!=null)reply.writeString(LiteRt021Contract.CALLBACK);return true;}
                if(code!=LiteRt021Contract.RESULT)return super.onTransact(code,data,reply,flags);
                int fromUid=Binder.getCallingUid(),fromPid=Binder.getCallingPid(),ack=LiteRt021Callback.REJECTED;
                Rpc matched=null;
                try{
                    JSONObject transport=LiteRt021Callback.observe(flags,reply,fromUid,fromPid);lastCallbackTransport=transport;
                    LiteRt021Callback.requireSynchronous(flags,reply);
                    if(fromUid!=context.getApplicationInfo().uid)throw new SecurityException("private worker UID differs");
                    data.enforceInterface(LiteRt021Contract.CALLBACK);
                    JSONObject message=LiteRt021Contract.decode(data.readString());
                    String request=LiteRt021Contract.id(message.getString("request_id"));
                    Rpc current=pending;if(current!=null&&current.id.equals(request))matched=current;
                    LiteRt021Contract.owner(message,lease.taskId,worker());
                    LiteRt021Contract.require(lease.current()&&remote!=null
                            &&LiteRt021Contract.DESCRIPTOR.equals(message.getString("contract"))
                            &&LiteRt021Pins.MODULE_SHA256.equals(message.getString("module_sha256"))
                            &&LiteRt021Pins.SDK_VERSION.equals(message.getString("sdk_version"))
                            &&"litert_lm".equals(message.getString("runtime"))
                            &&!message.getBoolean("model_only_qualification")&&!message.getBoolean("cleanup_only")
                            &&(context.getPackageName()+LiteRt021Contract.PROCESS_SUFFIX).equals(message.getString("worker_process"))
                            &&fromPid>0&&fromPid!=android.os.Process.myPid()
                            &&message.getInt("pid")==fromPid&&message.getInt("uid")==fromUid,
                            "worker model/process/mode identity differs");
                    synchronized(State.this){
                        if(workerPid>0&&workerPid!=fromPid)throw new SecurityException("worker PID changed");
                        workerPid=fromPid;
                    }
                    LiteRt021Callback.stamp(message,transport);
                    if(matched==null||pending!=matched){ack=LiteRt021Callback.IGNORED;return true;}
                    synchronized(matched){
                        if(matched.value!=null||matched.failure!=null||SystemClock.elapsedRealtime()>=matched.deadline){
                            ack=LiteRt021Callback.IGNORED;return true;
                        }
                        String kind=message.getString("kind");
                        if(!matched.kind.equals(kind)&&!"failed".equals(kind))throw new IOException("unexpected model response kind");
                        matched.value=message;ack=LiteRt021Callback.ACCEPTED;matched.done.countDown();
                    }
                }catch(Exception failure){
                    if(matched!=null&&pending==matched)synchronized(matched){
                        if(matched.value==null&&matched.failure==null){matched.failure=failure.toString();matched.done.countDown();}
                    }
                }finally{LiteRt021Callback.acknowledge(reply,flags,ack);}
                return true;
            }
        };
        JSONObject call(int code,String kind,String request,JSONObject body,long deadline,Currentness current,boolean cleanup)throws Exception{
            Rpc rpc=new Rpc(request,kind,deadline);
            synchronized(this){
                if(pending!=null||remote==null||!lease.current()||(!cleanup&&(ending||lease.cancelled())))
                    throw new IOException("model request is not exclusively owned");
                pending=rpc;
            }
            try{
                transmit(code,request,body);
                while(!rpc.done.await(100,TimeUnit.MILLISECONDS)){
                    if(cleanup){if(SystemClock.elapsedRealtime()>=deadline)throw new IOException("model close deadline expired");}
                    else check(current,deadline);
                }
                if(!cleanup)check(current,deadline);
                if(rpc.failure!=null||rpc.value==null)throw new IOException("model response failed: "+rpc.failure);
                if("failed".equals(rpc.value.getString("kind")))throw new IOException(rpc.value.getJSONObject("body").toString());
                return rpc.value;
            }finally{synchronized(this){if(pending==rpc)pending=null;}}
        }
        void transmit(int code,String request,JSONObject body)throws Exception{
            String raw=LiteRt021Contract.message("request",lease.taskId,worker(),request,body).toString();
            LiteRt021Contract.bytes(raw,LiteRt021Contract.WIRE_LIMIT);
            IBinder binder=remote;if(binder==null)throw new IOException("private service is not connected");
            if(code==LiteRt021Contract.PREPARE||code==LiteRt021Contract.GENERATE)lease.modelRequestDispatched(binder);
            Parcel data=Parcel.obtain();
            try{data.writeInterfaceToken(LiteRt021Contract.DESCRIPTOR);data.writeString(raw);data.writeStrongBinder(resultBinder);
                if(!binder.transact(code,data,null,IBinder.FLAG_ONEWAY))throw new IOException("private model transaction rejected");
            }finally{data.recycle();}
        }
        void signalCancellation(){
            try{if(remote!=null)transmit(LiteRt021Contract.CANCEL,id(),new JSONObject());}catch(Exception ignored){}
            try{reaper.schedule(new Runnable(){public void run(){unbind();}},2500,TimeUnit.MILLISECONDS);}catch(RejectedExecutionException ignored){}
        }
        void unbind(){
            synchronized(this){if(!bindAttempted||!bindReturned||unbound||unbinding)return;unbinding=true;}
            try{context.unbindService(connection);lease.connectionUnregistered();unbound=true;}
            catch(RuntimeException failure){connectionError=failure.toString();}
            finally{unbinding=false;}
        }
    }
    private static final class Rpc {
        final String id,kind;final long deadline;final CountDownLatch done=new CountDownLatch(1);
        volatile JSONObject value;volatile String failure;
        Rpc(String id,String kind,long deadline){this.id=id;this.kind=kind;this.deadline=deadline;}
    }
}
