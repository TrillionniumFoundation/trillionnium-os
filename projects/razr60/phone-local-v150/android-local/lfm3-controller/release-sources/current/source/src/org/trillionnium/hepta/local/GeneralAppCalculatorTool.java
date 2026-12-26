package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

/** Live original-Run custody for calculate(expression). No input API lives here:
 * each finite Child enters the unchanged ordinary complete-graph dispatch. */
final class GeneralAppCalculatorTool {
    private GeneralAppCalculatorTool(){}
    static boolean configured(LocalRuntimeConfig config){
        return config!=null&&(config.profile==ModelProfile.LFM3||config.profile==ModelProfile.QWEN35_4B)
                &&config.profile.runtimeAdmissionAvailable&&"npu".equals(config.compute)
                &&config.contextTokens==8192&&config.threads==4&&!config.visualObservationOnly&&!config.modelOnlyQualification;
    }
    static boolean liteRtConfigured(LocalRuntimeConfig config){
        return config!=null&&config.profile==ModelProfile.GEMMA4_E2B_LITERT021
                &&config.profile.runtimeAdmissionAvailable&&"gpu".equals(config.compute)
                &&config.contextTokens==4096&&config.threads==4&&!config.visualObservationOnly&&!config.modelOnlyQualification;
    }
    static boolean eligible(GeneralAppSession.Run run){
        if(run==null||run.pageRead.requested||run.resource==null||run.runtime==null
                ||!GeneralAppCalculatorKeys.supported(run.resource.target())||!(run.inference instanceof RuntimeInferenceAdapter)
                ||run.inference.acceptsObservedImage()||!run.inference.modelOutputDispatchAllowed())return false;
        if(liteRtConfigured(run.runtime.configuration()))
            return !run.automatic&&run.lfmToolsHistory==null&&run.originalBoundModelTask!=null&&run.inference.requiresObservedBinding();
        return configured(run.runtime.configuration())&&run.lfmToolsHistory!=null&&run.originalBoundModelTask==null
                &&!run.inference.requiresObservedBinding();
    }
    static Grant begin(GeneralAppSession.Run run,GeneralAppObservation context)throws Exception {
        synchronized(run){
            need(run.calculatorToolGrant==null&&run.actions==0&&run.modelRounds==0&&run.round==null,"ONE_PLAN_BEFORE_INPUT");
            Grant grant=new Grant(run,context);run.calculatorToolGrant=grant;
            grant.grammar=DecisionGrammar.createCalculatorProposal(grant,run.gate.frame());return grant;
        }
    }
    static final class Grant {
        final GeneralAppSession.Run run;final GeneralAppObservation context;
        final GeneralAppResource resource;final LocalModelEngine.RuntimeGeneration runtime;
        final LocalInference inference;final LocalInference.CurrentTask task;
        final RuntimeInferenceAdapter adapter;final RuntimeInferenceAdapter.CalculatorModelBinding modelBinding;
        final boolean liteRt;final RuntimeInferenceAdapter.LiteRtCalculatorModelBinding liteRtBinding;
        private ActionDecision proposed;private JSONObject liteRtProof;private String liteRtPrompt;
        final GeneralAppCalculatorResult.ToolPlan plan;final Thread thread=Thread.currentThread();
        final String target,generation,ownerSha,authorization,configSha;final int uid,display,ownerUid;
        final long deadline;DecisionGrammar grammar;private boolean retired,executed,grammarClaimed;
        private GeneralAppSession.Round actualRound;private String rawSha,modelRun,recordSha;
        private GeneralAppCalculatorWorkflow.Binding binding;private GeneralAppCalculatorWorkflow workflow;
        private File terminalFile;private JSONObject publishedTerminal;
        private Grant(GeneralAppSession.Run run,GeneralAppObservation context)throws Exception {
            need(eligible(run)&&context!=null&&context.run==run,"ORIGINAL_CONTEXT");run.requireCurrent();
            this.run=run;this.context=context;resource=run.resource;runtime=run.runtime;inference=run.inference;
            adapter=(RuntimeInferenceAdapter)inference;
            liteRt=liteRtConfigured(runtime.configuration());
            modelBinding=liteRt?null:adapter.bindCalculatorModel(run.task,runtime.configuration());
            need(resource.owner==run&&resource.selected==run.selected&&context.graph.run==run&&context.graph.window.display==resource.display
                    &&resource.display>1&&(liteRt?run.originalBoundModelTask!=null:run.originalBoundModelTask==null)
                    &&inference.configuration()==runtime.configuration()
                    &&run.gate.frame().allows("click")&&GeneralAppCalculatorResult.toolPage(context.evidence),"ORIGINAL_MODEL_RESOURCE");
            plan=GeneralAppCalculatorResult.ToolPlan.fromOwner(run.intent.owner,run.intent.budget.maxRounds);
            run.calculator.requireToolStart(plan,run.task,run.intent.ownerSha256);
            target=resource.target().sha256;generation=resource.generation;ownerSha=run.intent.ownerSha256;authorization=run.authorization.sha256;
            configSha=runtime.source.sha();uid=resource.target().fullUid;display=resource.display;ownerUid=android.os.Process.myUid();deadline=run.workDeadline();
            // Keep the original prepared task for LiteRT; native keeps its original read-only task binding.
            task=liteRt?run.originalBoundModelTask:new LocalInference.CurrentTask(run.task,ownerSha,generation,resource.target().packageName,
                    display,deadline,run.intent.owner.getBytes(StandardCharsets.UTF_8),this::requireScope);
            liteRtBinding=liteRt?adapter.bindLiteRtCalculatorModel(task,runtime.configuration()):null;
        }
        private void requireScope()throws Exception {
            need(!retired&&Thread.currentThread()==thread&&run.calculatorToolGrant==this&&eligible(run)
                    &&run.resource==resource&&resource.owner==run&&resource.selected==run.selected&&run.runtime==runtime
                    &&run.inference==inference&&(liteRt?run.originalBoundModelTask==task:run.originalBoundModelTask==null)
                    &&inference.configuration()==runtime.configuration()
                    &&target.equals(resource.target().sha256)&&uid==resource.target().fullUid&&display==resource.display
                    &&generation.equals(resource.generation)&&ownerUid==android.os.Process.myUid()
                    &&ownerSha.equals(run.intent.ownerSha256)&&plan.ownerSha.equals(ownerSha)&&authorization.equals(run.authorization.sha256)
                    &&configSha.equals(runtime.source.sha())&&deadline==run.workDeadline()
                    &&run.actions<=plan.keys.size()&&run.modelRounds<=1,"GRANT_CHANGED_OR_RETIRED");
            run.requireCurrent();run.gate.ready();
            if(liteRt)liteRtBinding.requireCurrent(task,runtime.configuration());else modelBinding.requireCurrent(run.task,runtime.configuration());
            resource.requireReadActive();
        }
        void requireCurrent()throws Exception {requireScope();task.requireCurrent();}
        void requireGrammar(TaskAuthorization.Frame frame)throws Exception {
            requireCurrent();need(!grammarClaimed&&grammar==null&&frame.authorization==run.authorization
                    &&frame.taskId.equals(run.task)&&frame.allows("click"),"GRAMMAR_ONCE");grammarClaimed=true;
        }
        void bindGrammar(DecisionGrammar value)throws Exception {
            requireCurrent();need(grammarClaimed&&grammar==null&&value!=null&&value.authorization.authorization==run.authorization
                    &&value.observationId.equals(context.id)&&value.actions.equals(Collections.singletonList("calculate")),"GRAMMAR_BINDING");grammar=value;
        }
        String prompt(GeneralAppObservation view,DecisionGrammar policy)throws Exception {
            requireCurrent();need(!executed&&actualRound==null&&view==context&&policy==grammar,"PLANNING_CONTEXT_CHANGED");
            String value=planningPrompt(run.intent.owner,context.id,plan,context.calculatorResult);
            if(liteRt){need(liteRtPrompt==null,"ONE_LITERT_PLANNING_PROMPT");liteRtPrompt=value;}return value;
        }
        void acceptCurrentRound(GeneralAppObservation view,DecisionGrammar policy,GeneralAppSession.Round reply)throws Exception {
            requireCurrent();need(actualRound==null&&!executed&&view==context&&policy==grammar&&reply!=null&&run.round==reply
                    &&run.modelRounds==0&&run.actions==0&&context.id.equals(reply.observation),"ORIGINAL_MODEL_CALLBACK");
            reply.requireAccepted();GeneralLfmToolProtocol.Decoded decoded=reply.lfm3Call;
            if(liteRt){
                need(decoded==null&&liteRtPrompt!=null,"LITERT_ORIGINAL_CALLBACK_ROUTE");
                proposed=ActionDecision.parse(reply.raw,ActionDecision.GENERAL_APP_ACTION_SCHEMA);
                need("calculate".equals(proposed.action)&&proposed.toolChildOrigin==null
                        &&context.id.equals(proposed.observationId)&&GeneralAppCalculatorResult.PACKAGE.equals(proposed.packageName),
                        "ORIGINAL_LITERT_CALCULATE_PROPOSAL");
            }else{
                need(decoded!=null&&decoded.exchange.history==run.lfmToolsHistory&&decoded.exchange.policy==grammar
                        &&decoded.modelRun.equals(reply.modelRunId)&&decoded.raw.equals(reply.raw)
                        &&"calculate".equals(decoded.action.action)&&decoded.action.toolChildOrigin==null
                        &&context.id.equals(decoded.action.observationId)&&GeneralAppCalculatorResult.PACKAGE.equals(decoded.action.packageName),"ORIGINAL_CALCULATE_PROPOSAL");
                proposed=decoded.action;
            }
            File published=new File(resource.directory,"model-"+reply.modelRunId+".json");
            MobiMindPrivateFiles.Read original=MobiMindPrivateFiles.read(published,65536,true);
            JSONObject record=new JSONObject(new String(original.bytes,StandardCharsets.UTF_8));
            need("hepta.general-app-model-response.v1".equals(record.getString("schema"))&&run.task.equals(record.getString("task_id"))
                    &&context.id.equals(record.getString("observation_id"))&&reply.modelRunId.equals(record.getString("model_run_id"))
                    &&reply.raw.equals(record.getString("raw"))&&grammar.sha256.equals(record.getString("grammar_sha256"))
                    &&runtime.id.equals(record.getString("runtime_generation"))&&Boolean.FALSE.equals(record.get("external_model_used")),"PUBLISHED_MODEL_RESPONSE");
            if(liteRt){
                need(runtime.configuration().profile.id.equals(record.getString("model_profile"))
                        &&ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(record.getString("grammar_schema"))
                        &&record.getInt("model_maximum_tokens")==256&&Boolean.FALSE.equals(record.get("image_captured"))
                        &&record.isNull("image_sha256")&&record.isNull("lfm3_tools")
                        &&GeneralAppCalculatorWorkflow.hash(liteRtPrompt).equals(record.getString("prompt_sha256")),
                        "LITERT_PUBLISHED_MODEL_DOMAIN");
                liteRtProof=liteRtBinding.receipt(task,runtime.configuration(),reply.modelRunId,reply.raw,context.id,
                        org.trillionnium.hepta.background.GeneralAppContract.sha(context.evidence.toString().getBytes(StandardCharsets.UTF_8)),
                        liteRtPrompt,grammar.liteRtJsonSchema(),record);
            }
            actualRound=reply;rawSha=GeneralAppCalculatorWorkflow.hash(reply.raw);modelRun=reply.modelRunId;
            recordSha=org.trillionnium.hepta.background.GeneralAppContract.sha(original.bytes);
            binding=new GeneralAppCalculatorWorkflow.Binding(this,run.intent.owner,modelRun,recordSha,deadline,context.evidence);
            need(binding.uid==uid&&binding.display==display&&binding.task.equals(run.task)&&binding.ownerSha.equals(ownerSha),"MODEL_PROPOSAL_BINDING");
        }
        JSONObject execute(GeneralAppSession.Round reply)throws Exception {
            requireCurrent();need(!executed&&actualRound==reply&&reply!=null&&binding!=null&&run.round==null&&run.modelRounds==1
                    &&run.actions==0&&modelRun.equals(reply.modelRunId)&&rawSha.equals(GeneralAppCalculatorWorkflow.hash(reply.raw)),"ONE_ORIGINAL_PROPOSAL");
            executed=true;need(proposed!=null&&(!liteRt||liteRtProof!=null),"ACCEPTED_ORIGINAL_PROPOSAL");plan.requireProposal(proposed.text);
            workflow=new GeneralAppCalculatorWorkflow(binding,plan,run.calculator);
            terminalFile=new File(resource.directory,"calculator-workflow-"+workflow.id+".json");
            JSONObject proof=new JSONObject().put("schema","hepta.general-calculator-proposal-binding.v1")
                    .put("workflow_id",workflow.id).put("binding",binding.evidence()).put("plan",plan.evidence())
                    .put("model_raw_sha256",rawSha).put("model_response_filename","model-"+modelRun+".json")
                    .put("grammar_sha256",grammar.sha256).put("input_authority_serialized",false);
            if(liteRt)proof.put("litert_calculator_proposal",new JSONObject(liteRtProof.toString()));
            MobiMindPrivateFiles.writeNew(new File(resource.directory,"calculator-plan-"+workflow.id+".json"),proof.toString().getBytes(StandardCharsets.UTF_8));
            return workflow.execute(new RuntimeIO(this));
        }
        JSONObject terminalReference()throws Exception{return publishedTerminal==null?null:new JSONObject(publishedTerminal.toString());}
        void retire(){retired=true;}
    }
    static String planningPrompt(String owner,String observation,GeneralAppCalculatorResult.ToolPlan plan,JSONObject current)throws Exception {
        need(plan!=null&&plan.ownerSha.equals(GeneralAppCalculatorWorkflow.hash(owner))&&GeneralAppCalculatorWorkflow.hex(observation,32),"PLANNING_OWNER");
        JSONObject value=new JSONObject().put("schema","hepta.general-calculator-planning.v1").put("owner",owner)
                .put("observation_id",observation).put("package",GeneralAppCalculatorResult.PACKAGE)
                .put("calculator_progress",GeneralAppCalculatorResult.prompt(current))
                .put("calculate",new JSONObject().put("argument","expression").put("expression_must_match_original_owner_ast",true)
                    .put("required_input_slots",plan.keys.size()).put("original_maximum_inputs",plan.maximumInputs)
                    .put("instruction","Propose the exact requested arithmetic expression, not its answer. The local tool uses only current verified calculator keys and reads back each key and the final expression/result. Do not propose individual keys or a precomputed answer."))
                .put("no_model_success_authority",true);
        String result=value.toString();need(result.getBytes(StandardCharsets.UTF_8).length<=GeneralAppObservation.MAX_PROMPT_UTF8,"PROMPT_BUDGET");return result;
    }
    private static final class RuntimeIO implements GeneralAppCalculatorWorkflow.IO {
        final Grant grant;RuntimeIO(Grant grant){this.grant=grant;}
        public long now(){return SystemClock.elapsedRealtime();}
        public void requireCurrent(GeneralAppCalculatorWorkflow.Binding value)throws Exception {
            need(value==grant.binding&&value.origin==grant&&grant.executed,"IO_BINDING");grant.requireCurrent();
        }
        public GeneralAppCalculatorWorkflow.Frame capture(GeneralAppCalculatorWorkflow.Binding value)throws Exception {
            requireCurrent(value);GeneralAppObservation view=GeneralAppObservation.capture(grant.run);
            try{return new RuntimeFrame(grant,view);}catch(Exception e){view.close();throw e;}
        }
        public void publishClaim(GeneralAppCalculatorWorkflow.Step step)throws Exception {
            requireCurrent(step.workflow.binding);RuntimeFrame source=frame(step.source);source.requireOpen();
            need(step.workflow==grant.workflow&&grant.run.actions==step.ordinal-1,"CHILD_INPUT_SLOT");
            MobiMindPrivateFiles.writeNew(new File(grant.resource.directory,"calculator-child-"+step.id+".claim.json"),
                    step.evidence().toString().getBytes(StandardCharsets.UTF_8));
        }
        public JSONObject dispatch(GeneralAppCalculatorWorkflow.Step step)throws Exception {
            requireCurrent(step.workflow.binding);RuntimeFrame source=frame(step.source);source.requireOpen();
            need(grant.run.actions==step.ordinal-1,"CHILD_INPUT_SLOT");Child child=new Child(grant,step,source);
            ActionDecision action=ActionDecision.calculatorWorkflowChild(child,source.id,step.node,step.label);child.bindAction(action);
            child.enterService(grant.run.task,grant.authorization,grant.modelRun,source.id);
            JSONObject returned=source.view.dispatch(action,grant.modelRun);
            child.requireDispatch(grant.run.task,grant.authorization,grant.modelRun,action);
            need(grant.run.actions==step.ordinal,"ORIGINAL_DISPATCH_SLOT_MISSING");return returned;
        }
        public void accepted(GeneralAppCalculatorWorkflow.Step step,JSONObject receipt)throws Exception {
            RuntimeFrame frame=frame(step.source);Child child=frame.actualChild;
            need(child!=null&&child.step==step&&child.action!=null,"RETURNED_CHILD");
            grant.run.actionHistory.record(step.ordinal,frame.view.evidence,child.action,grant.modelRun,receipt);
        }
        public void publishTerminal(JSONObject value)throws Exception {
            need(value!=null&&grant.workflow.id.equals(value.getString("workflow_id")),"TERMINAL_IDENTITY");
            byte[] bytes=value.toString().getBytes(StandardCharsets.UTF_8);
            MobiMindPrivateFiles.writeNew(grant.terminalFile,bytes);
            grant.publishedTerminal=publishedWorkflowReference(value,bytes);
        }
        private RuntimeFrame frame(GeneralAppCalculatorWorkflow.Frame value){
            need(value instanceof RuntimeFrame&&((RuntimeFrame)value).grant==grant,"ORIGINAL_RUNTIME_FRAME");return (RuntimeFrame)value;
        }
    }
    private static final class RuntimeFrame extends GeneralAppCalculatorWorkflow.Frame {
        final Grant grant;final GeneralAppObservation view;private Child actualChild;
        RuntimeFrame(Grant grant,GeneralAppObservation view)throws Exception {
            super(grant.binding,view.evidence,view.labels.labels);this.grant=grant;this.view=view;
            need(view.run==grant.run&&view.graph.run==grant.run&&view.graph.window.display==grant.display,"FRAME_ORIGIN");
        }
        void requireOpen()throws Exception{super.requireOpen();grant.requireCurrent();}
        public void close(){super.close();view.close();}
    }
    /** No JSON constructor. One actual Frame, Step, Run and ActionDecision. */
    static final class Child implements ActionDecision.ToolChildOrigin {
        final Grant grant;final GeneralAppCalculatorWorkflow.Step step;final RuntimeFrame frame;
        private ActionDecision action;private boolean entered;
        private Child(Grant grant,GeneralAppCalculatorWorkflow.Step step,RuntimeFrame frame){
            need(step.workflow==grant.workflow&&step.source==frame&&frame.grant==grant&&frame.actualChild==null,"CHILD_ORIGIN");
            this.grant=grant;this.step=step;this.frame=frame;frame.actualChild=this;
        }
        private void bindAction(ActionDecision value){
            need(action==null&&value!=null&&value.toolChildOrigin==this&&"click".equals(value.action)
                    &&step.node.equals(value.nodeId)&&step.label.equals(value.nodeLabel)&&value.text==null
                    &&frame.id.equals(value.observationId)&&GeneralAppCalculatorResult.PACKAGE.equals(value.packageName),"CHILD_ACTION");action=value;
        }
        public synchronized void enterService(String task,String authorization,String run,String observation){
            try{
                need(!entered&&action!=null&&grant.run.task.equals(task)&&grant.authorization.equals(authorization)
                        &&grant.modelRun.equals(run)&&frame.id.equals(observation),"CHILD_ENTRY");
                frame.requireOpen();step.enter(frame);entered=true;
            }catch(Exception e){throw new IllegalStateException("CALCULATE_CHILD_ENTRY_REFUSED",e);}
        }
        public synchronized void requireDispatch(String task,String authorization,String run,ActionDecision actual){
            try{
                need(entered&&action==actual&&actual.toolChildOrigin==this&&grant.run.task.equals(task)
                        &&grant.authorization.equals(authorization)&&grant.modelRun.equals(run),"CHILD_DISPATCH");
                frame.requireOpen();step.requireEntered();
            }catch(Exception e){throw new IllegalStateException("CALCULATE_CHILD_DISPATCH_REFUSED",e);}
        }
        public Map<String,Object> evidence(){
            try{JSONObject value=step.evidence();Map<String,Object> out=new LinkedHashMap<>();
                for(Iterator<String> it=value.keys();it.hasNext();){String key=it.next();Object v=value.get(key);out.put(key,v==JSONObject.NULL?null:v);}
                return Collections.unmodifiableMap(out);
            }catch(Exception e){throw new IllegalStateException("CALCULATE_CHILD_EVIDENCE",e);}
        }
        void requireObservation(GeneralAppObservation original,ActionDecision actual,String modelRun){
            need(original==frame.view&&original.run==grant.run,"CHILD_SOURCE_CHANGED");
            requireDispatch(grant.run.task,grant.authorization,modelRun,actual);
        }
    }
    static void requireDispatch(GeneralAppObservation source,ActionDecision action,String modelRun){
        if(action.toolChildOrigin==null)return;need(action.toolChildOrigin instanceof Child,"FOREIGN_TOOL_CHILD");
        ((Child)action.toolChildOrigin).requireObservation(source,action,modelRun);
    }
    static void stampClaim(JSONObject receipt,GeneralAppObservation source,ActionDecision action,String modelRun)throws Exception {
        requireDispatch(source,action,modelRun);Child child=(Child)action.toolChildOrigin;
        receipt.put("actor_kind","tool_workflow").put("model_issued",false).put("parent_model_run_id",modelRun)
                .put("parent_model_response_sha256",child.grant.recordSha).put("tool_workflow",child.step.evidence());
    }
    /** A content reference after original writeNew returns. It grants no action
     * or result authority and does not replace independent HOST consumption. */
    static JSONObject publishedWorkflowReference(JSONObject value,byte[] original)throws Exception {
        need(value!=null&&original!=null&&original.length>0&&original.length<=262144
                &&Arrays.equals(original,value.toString().getBytes(StandardCharsets.UTF_8))
                &&GeneralAppCalculatorWorkflow.SCHEMA.equals(value.getString("schema")),"PUBLISHED_WORKFLOW_BYTES");
        String workflow=value.getString("workflow_id"),task=value.getJSONObject("binding").getString("task_id");
        need(GeneralAppCalculatorWorkflow.hex(workflow,32)&&GeneralAppCalculatorWorkflow.hex(task,32),"PUBLISHED_WORKFLOW_IDENTITY");
        return new JSONObject().put("schema","hepta.general-calculator-workflow-reference.v1")
                .put("task_id",task).put("workflow_id",workflow)
                .put("filename","calculator-workflow-"+workflow+".json").put("bytes",original.length)
                .put("sha256",org.trillionnium.hepta.background.GeneralAppContract.sha(original))
                .put("grants_action_authority",false).put("self_reported_goal_is_proof",false);
    }

    /** Data-only validation of original SDK files; this does not create a Grant or Child. */
    static JSONObject litertReplyProof(JSONObject scope,byte[] requestBytes,byte[] responseBytes,
            String expectedPrompt,String expectedSchema,String raw)throws Exception{
        need(scope!=null&&"gemma4-e2b-litert021-gpu-text".equals(scope.getString("model_profile"))
                &&"gpu".equals(scope.getString("compute"))&&scope.getInt("context_tokens")==4096&&scope.getInt("threads")==4
                &&ModelProfile.GEMMA4_E2B_LITERT021.sha256.equals(scope.getString("model_sha256"))
                &&ModelProfile.GEMMA4_E2B_LITERT021.bytes==scope.getLong("model_bytes")
                &&LiteRt021Pins.MODULE_SHA256.equals(scope.getString("module_sha256")),"LITERT_FIXED_MODEL");
        for(String k:new String[]{"task_id","worker_generation","request_id","runtime_generation","observation_id"})
            need(GeneralAppCalculatorWorkflow.hex(scope.getString(k),32),"LITERT_SCOPE_"+k);
        for(String k:new String[]{"owner_sha256","runtime_config_sha256","observation_sha256","display_lease_sha256"})
            need(GeneralAppCalculatorWorkflow.hex(scope.getString(k),64),"LITERT_SCOPE_"+k);
        need(GeneralAppCalculatorResult.PACKAGE.equals(scope.getString("package"))
                &&scope.getInt("display_id")>1&&scope.getInt("app_uid")>=10000&&scope.getInt("worker_pid")>0
                &&scope.getLong("task_deadline_elapsed_ms")>0,"LITERT_SCOPE");
        JSONObject request=originalJson(requestBytes),response=originalJson(responseBytes);
        for(String k:new String[]{"task_id","worker_generation","request_id","runtime_generation","runtime_config_sha256",
                "owner_sha256","observation_id","observation_sha256","display_lease_sha256","package"})
            need(scope.getString(k).equals(request.getString(k)),"LITERT_REQUEST_"+k);
        need(integer(request.get("display_id"),scope.getInt("display_id"))
                &&integer(request.get("max_output_tokens"),256),"LITERT_REQUEST_BUDGET");
        long deadline=request.getLong("request_deadline_elapsed_ms");
        need(integer(request.get("request_deadline_elapsed_ms"),deadline)&&deadline>0
                &&deadline<=scope.getLong("task_deadline_elapsed_ms"),"LITERT_REQUEST_DEADLINE");
        need(expectedPrompt.equals(request.getString("prompt"))
                &&hash(expectedPrompt).equals(request.getString("prompt_sha256"))
                &&expectedSchema.equals(request.getJSONObject("response_schema").toString())
                &&hash(expectedSchema).equals(request.getString("response_schema_sha256")),"LITERT_ORIGINAL_PROMPT_SCHEMA");
        LiteRt021Contract.bytes(request.getString("system"),16384);
        need(hash(request.getString("system")).equals(request.getString("system_sha256")),"LITERT_SYSTEM_SHA");
        need(LiteRt021Contract.DESCRIPTOR.equals(response.getString("contract"))&&"generated".equals(response.getString("kind"))
                &&"litert_lm".equals(response.getString("runtime"))&&LiteRt021Pins.SDK_VERSION.equals(response.getString("sdk_version"))
                &&LiteRt021Pins.MODULE_SHA256.equals(response.getString("module_sha256"))
                &&"org.trillionnium.hepta.local:litert021".equals(response.getString("worker_process"))
                &&Boolean.FALSE.equals(response.get("model_only_qualification"))&&Boolean.FALSE.equals(response.get("cleanup_only"))
                &&response.isNull("cleanup_deadline_elapsed_ms"),"LITERT_RESPONSE_DOMAIN");
        for(String k:new String[]{"task_id","worker_generation","request_id"})
            need(scope.getString(k).equals(response.getString(k)),"LITERT_RESPONSE_"+k);
        need(integer(response.get("uid"),scope.getInt("app_uid"))&&integer(response.get("pid"),scope.getInt("worker_pid"))
                &&integer(response.get("task_deadline_elapsed_ms"),scope.getLong("task_deadline_elapsed_ms")),"LITERT_RESPONSE_IDENTITY");
        JSONObject callback=response.getJSONObject("client_callback_transport");
        need("hepta.litert021.client-binder-observation.v1".equals(callback.getString("schema"))
                &&integer(callback.get("calling_uid"),scope.getInt("app_uid"))&&integer(callback.get("calling_pid"),scope.getInt("worker_pid"))
                &&integer(callback.get("transaction_flags"),callback.getLong("transaction_flags"))&&(callback.getLong("transaction_flags")&1)==0
                &&Boolean.FALSE.equals(callback.get("oneway"))&&Boolean.TRUE.equals(callback.get("reply_present"))
                &&Boolean.FALSE.equals(callback.get("pid_is_sole_authority"))&&Boolean.FALSE.equals(callback.get("observation_grants_authority")),"LITERT_CALLBACK");
        long observed=callback.getLong("observed_elapsed_ms"),began=scope.getLong("model_request_started_elapsed_ms"),
                accepted=scope.getLong("app_callback_elapsed_ms"),recorded=scope.getLong("app_model_record_elapsed_ms");
        long modelDeadline=scope.getLong("original_model_deadline_elapsed_ms"),roundDeadline=scope.getLong("original_round_deadline_elapsed_ms");
        need(integer(callback.get("observed_elapsed_ms"),observed)&&began>=0&&began<deadline&&deadline<=modelDeadline
                &&modelDeadline<=roundDeadline&&roundDeadline<=scope.getLong("task_deadline_elapsed_ms")
                &&observed>=began&&observed<=accepted&&accepted<=recorded&&recorded<roundDeadline&&observed<deadline,
                "LITERT_CALLBACK_ORDER");
        JSONObject result=response.getJSONObject("body");LiteRt021Contract.successfulInference(result);
        need(Boolean.TRUE.equals(result.get("inference_completed"))&&Boolean.TRUE.equals(result.get("input_token_budget_verified"))
                &&Boolean.FALSE.equals(result.get("manual_input_truncation"))&&Boolean.TRUE.equals(result.get("conversation_close_returned"))
                &&scope.getString("request_id").equals(result.getString("request_id"))
                &&raw.equals(result.getString("raw_text")),"LITERT_ORIGINAL_MODEL_OUTPUT");
        need("hepta.litert021.sdk-module.v1".equals(result.getString("schema"))&&"generate".equals(result.getString("operation"))
                &&LiteRt021Pins.SDK_VERSION.equals(result.getString("sdk_version"))&&"GPU".equals(result.getString("backend"))
                &&scope.getString("task_id").equals(result.getString("task_id"))
                &&scope.getString("worker_generation").equals(result.getString("worker_generation"))
                &&integer(result.get("pid"),scope.getInt("worker_pid"))&&integer(result.get("phone_tools_executed"),0)
                &&integer(result.get("context_tokens"),4096)&&integer(result.get("max_output_tokens"),256)
                &&Boolean.FALSE.equals(result.get("automatic_tool_calling"))&&integer(result.get("tools_registered"),0),
                "LITERT_MODULE_BINDING");
        for(String k:new String[]{"system_sha256","prompt_sha256","response_schema_sha256"})
            need(request.getString(k).equals(result.getString(k)),"LITERT_RESULT_"+k);
        ActionDecision action=ActionDecision.parse(raw,ActionDecision.GENERAL_APP_ACTION_SCHEMA);
        need("calculate".equals(action.action)&&action.toolChildOrigin==null
                &&scope.getString("observation_id").equals(action.observationId)
                &&GeneralAppCalculatorResult.PACKAGE.equals(action.packageName)
                &&action.reason!=null&&!action.reason.isEmpty()&&action.reason.codePointCount(0,action.reason.length())<=96
                &&action.text.matches("[0-9.,+*/ \\-]{1,160}"),"LITERT_CALCULATE_PROPOSAL");
        JSONObject planning=new JSONObject(expectedPrompt);
        need("hepta.general-calculator-planning.v1".equals(planning.getString("schema"))
                &&scope.getString("owner_sha256").equals(hash(planning.getString("owner")))
                &&scope.getString("observation_id").equals(planning.getString("observation_id"))
                &&GeneralAppCalculatorResult.PACKAGE.equals(planning.getString("package")),"LITERT_ORIGINAL_OWNER_PROMPT");
        GeneralAppCalculatorResult.ToolPlan.fromOwner(planning.getString("owner"),
                planning.getJSONObject("calculate").getInt("original_maximum_inputs")).requireProposal(action.text);
        String mid=scope.getString("request_id");
        return new JSONObject(scope.toString()).put("schema","hepta.litert021.calculator-proposal.v1")
                .put("provider","original_litert021_calculator_callback")
                .put("raw_text_sha256",hash(raw)).put("system_sha256",request.getString("system_sha256"))
                .put("prompt_sha256",request.getString("prompt_sha256")).put("response_schema_sha256",request.getString("response_schema_sha256"))
                .put("request",originalRef("request-"+mid+".json",requestBytes))
                .put("result",originalRef("result-"+mid+".json",responseBytes))
                .put("model_output_executes_tools",false).put("serialized_record_grants_authority",false);
    }
    private static JSONObject originalRef(String name,byte[] bytes)throws Exception{
        return new JSONObject().put("filename",name).put("bytes",bytes.length).put("sha256",LiteRt021Contract.sha(bytes));
    }
    private static JSONObject originalJson(byte[] bytes)throws Exception{
        need(bytes!=null&&bytes.length>0&&bytes.length<=LiteRt021Contract.WIRE_LIMIT+1,"LITERT_ORIGINAL_BYTES");
        String text=StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        org.json.JSONTokener tokens=new org.json.JSONTokener(text);Object value=tokens.nextValue();
        need(value instanceof JSONObject&&tokens.nextClean()==0,"LITERT_ORIGINAL_JSON");return (JSONObject)value;
    }
    private static boolean integer(Object value,long expected){
        return (value instanceof Integer||value instanceof Long)&&((Number)value).longValue()==expected;
    }
    private static String hash(String value){return GeneralAppCalculatorWorkflow.hash(value);}

    private static void need(boolean value,String why){GeneralAppCalculatorWorkflow.need(value,why);}
}
