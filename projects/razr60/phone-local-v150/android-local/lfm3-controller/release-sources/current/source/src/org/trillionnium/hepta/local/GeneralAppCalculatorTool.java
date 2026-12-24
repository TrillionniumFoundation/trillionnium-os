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
    static boolean eligible(GeneralAppSession.Run run){
        return run!=null&&!run.pageRead.requested&&run.resource!=null&&run.runtime!=null&&configured(run.runtime.configuration())
                &&GeneralAppCalculatorKeys.supported(run.resource.target())&&run.lfmToolsHistory!=null
                &&run.originalBoundModelTask==null&&run.inference instanceof RuntimeInferenceAdapter
                &&!run.inference.requiresObservedBinding()&&!run.inference.acceptsObservedImage()
                &&run.inference.modelOutputDispatchAllowed();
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
            modelBinding=adapter.bindCalculatorModel(run.task,runtime.configuration());
            need(resource.owner==run&&resource.selected==run.selected&&context.graph.run==run&&context.graph.window.display==resource.display
                    &&resource.display>1&&run.originalBoundModelTask==null
                    &&inference.configuration()==runtime.configuration()
                    &&run.gate.frame().allows("click")&&GeneralAppCalculatorResult.toolPage(context.evidence),"ORIGINAL_MODEL_RESOURCE");
            plan=GeneralAppCalculatorResult.ToolPlan.fromOwner(run.intent.owner,run.intent.budget.maxRounds);
            run.calculator.requireToolStart(plan,run.task,run.intent.ownerSha256);
            target=resource.target().sha256;generation=resource.generation;ownerSha=run.intent.ownerSha256;authorization=run.authorization.sha256;
            configSha=runtime.source.sha();uid=resource.target().fullUid;display=resource.display;ownerUid=android.os.Process.myUid();deadline=run.workDeadline();
            // This is the same already reserved native task, not a bound-model preparation.
            task=new LocalInference.CurrentTask(run.task,ownerSha,generation,resource.target().packageName,
                    display,deadline,run.intent.owner.getBytes(StandardCharsets.UTF_8),this::requireScope);
        }
        private void requireScope()throws Exception {
            need(!retired&&Thread.currentThread()==thread&&run.calculatorToolGrant==this&&eligible(run)
                    &&run.resource==resource&&resource.owner==run&&resource.selected==run.selected&&run.runtime==runtime
                    &&run.inference==inference&&run.originalBoundModelTask==null&&inference.configuration()==runtime.configuration()
                    &&target.equals(resource.target().sha256)&&uid==resource.target().fullUid&&display==resource.display
                    &&generation.equals(resource.generation)&&ownerUid==android.os.Process.myUid()
                    &&ownerSha.equals(run.intent.ownerSha256)&&plan.ownerSha.equals(ownerSha)&&authorization.equals(run.authorization.sha256)
                    &&configSha.equals(runtime.source.sha())&&deadline==run.workDeadline()
                    &&run.actions<=plan.keys.size()&&run.modelRounds<=1,"GRANT_CHANGED_OR_RETIRED");
            run.requireCurrent();run.gate.ready();modelBinding.requireCurrent(run.task,runtime.configuration());resource.requireReadActive();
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
            return planningPrompt(run.intent.owner,context.id,plan,context.calculatorResult);
        }
        void acceptCurrentRound(GeneralAppObservation view,DecisionGrammar policy,GeneralAppSession.Round reply)throws Exception {
            requireCurrent();need(actualRound==null&&!executed&&view==context&&policy==grammar&&reply!=null&&run.round==reply
                    &&run.modelRounds==0&&run.actions==0&&context.id.equals(reply.observation),"ORIGINAL_MODEL_CALLBACK");
            reply.requireAccepted();GeneralLfmToolProtocol.Decoded decoded=reply.lfm3Call;
            need(decoded!=null&&decoded.exchange.history==run.lfmToolsHistory&&decoded.exchange.policy==grammar
                    &&decoded.modelRun.equals(reply.modelRunId)&&decoded.raw.equals(reply.raw)
                    &&"calculate".equals(decoded.action.action)&&decoded.action.toolChildOrigin==null
                    &&context.id.equals(decoded.action.observationId)&&GeneralAppCalculatorResult.PACKAGE.equals(decoded.action.packageName),"ORIGINAL_CALCULATE_PROPOSAL");
            File published=new File(resource.directory,"model-"+reply.modelRunId+".json");
            MobiMindPrivateFiles.Read original=MobiMindPrivateFiles.read(published,65536,true);
            JSONObject record=new JSONObject(new String(original.bytes,StandardCharsets.UTF_8));
            need("hepta.general-app-model-response.v1".equals(record.getString("schema"))&&run.task.equals(record.getString("task_id"))
                    &&context.id.equals(record.getString("observation_id"))&&reply.modelRunId.equals(record.getString("model_run_id"))
                    &&reply.raw.equals(record.getString("raw"))&&grammar.sha256.equals(record.getString("grammar_sha256"))
                    &&runtime.id.equals(record.getString("runtime_generation"))&&Boolean.FALSE.equals(record.get("external_model_used")),"PUBLISHED_MODEL_RESPONSE");
            actualRound=reply;rawSha=GeneralAppCalculatorWorkflow.hash(reply.raw);modelRun=reply.modelRunId;
            recordSha=org.trillionnium.hepta.background.GeneralAppContract.sha(original.bytes);
            binding=new GeneralAppCalculatorWorkflow.Binding(this,run.intent.owner,modelRun,recordSha,deadline,context.evidence);
            need(binding.uid==uid&&binding.display==display&&binding.task.equals(run.task)&&binding.ownerSha.equals(ownerSha),"MODEL_PROPOSAL_BINDING");
        }
        JSONObject execute(GeneralAppSession.Round reply)throws Exception {
            requireCurrent();need(!executed&&actualRound==reply&&reply!=null&&binding!=null&&run.round==null&&run.modelRounds==1
                    &&run.actions==0&&modelRun.equals(reply.modelRunId)&&rawSha.equals(GeneralAppCalculatorWorkflow.hash(reply.raw)),"ONE_ORIGINAL_PROPOSAL");
            executed=true;plan.requireProposal(reply.lfm3Call.action.text);
            workflow=new GeneralAppCalculatorWorkflow(binding,plan,run.calculator);
            terminalFile=new File(resource.directory,"calculator-workflow-"+workflow.id+".json");
            JSONObject proof=new JSONObject().put("schema","hepta.general-calculator-proposal-binding.v1")
                    .put("workflow_id",workflow.id).put("binding",binding.evidence()).put("plan",plan.evidence())
                    .put("model_raw_sha256",rawSha).put("model_response_filename","model-"+modelRun+".json")
                    .put("grammar_sha256",grammar.sha256).put("input_authority_serialized",false);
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
    private static void need(boolean value,String why){GeneralAppCalculatorWorkflow.need(value,why);}
}
