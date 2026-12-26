package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** One original Qwen proposal, one public SEND draft and two observed navigation
 * children. Every effect uses the original Run claim, current full AX read,
 * authorization, owned leaf and broker. No input or Android launch API here. */
final class GeneralAppMotoNotesTool {
    static boolean target(ProfileInstallation t){try{ProfileNotesTarget.requireTarget(t);return true;}catch(RuntimeException no){return false;}}
    /** Catalogue evidence only. Live execution retains the same installation/runtime gate and every Run claim. */
    static boolean installationSupported(ProfileInstallation t,LocalRuntimeConfig config){
        return target(t)&&GeneralAppQwenNoteProposal.configured(config);
    }
    static boolean eligible(GeneralAppSession.Run r){return r!=null&&r.resource!=null
            &&installationSupported(r.resource.target(),r.runtime.configuration())&&r.notes.exactTask()&&!r.notes.writeForbidden;}
    static JSONObject execute(GeneralAppSession.Run run,LocalInference.CurrentTask originalTask,
            GeneralAppQwenNoteProposal.Request request,GeneralAppQwenNoteProposal.Proposal proposal,
            GeneralAppObservation original)throws Exception{
        final Grant grant;
        synchronized(run){
            need(run.motoNotesGrant==null&&run.notallyWriteGrant==null&&run.notes.motoWorkflow==null
                    &&run.actions==0&&run.modelRounds==1&&run.round==null,"ONE_ORIGINAL_PROPOSAL");
            grant=new Grant(run,originalTask,request,proposal,original);
            run.motoNotesGrant=grant;run.notes.motoWorkflow=grant.workflow;
        }
        return grant.execute();
    }
    static final class Grant {
        final GeneralAppSession.Run run;final GeneralAppResource resource;
        final LocalModelEngine.RuntimeGeneration runtime;final LocalInference inference;
        final LocalInference.CurrentTask task;final GeneralAppQwenNoteProposal.Request request;
        final GeneralAppQwenNoteProposal.Proposal proposal;final NotallyWriteWorkflow.Plan plan;
        final MotoNotesWriteWorkflow.Binding binding;final MotoNotesWriteWorkflow workflow;
        final File planFile,terminalFile;final Thread thread=Thread.currentThread();
        private boolean entered,retired;
        private Grant(GeneralAppSession.Run run,LocalInference.CurrentTask task,
                GeneralAppQwenNoteProposal.Request request,GeneralAppQwenNoteProposal.Proposal proposal,
                GeneralAppObservation original)throws Exception{
            need(run!=null&&task!=null&&request!=null&&proposal!=null&&original!=null&&original.run==run
                    &&request==run.qwenNoteRequest&&request.originalTask==task&&request.moto,"ORIGINAL_PROPOSAL");
            run.requireCurrent();original.requireMotoNotesWorkflowSource();proposal.requireCurrent(task,request);
            resource=run.resource;runtime=run.runtime;inference=run.inference;
            need(eligible(run)&&resource.owner==run&&resource.selected==run.selected
                    &&original.notes.progress==run.notes&&original.notes.supported&&!original.notes.notally
                    &&original.graph.window.display==resource.display&&resource.display>1
                    &&task.taskId.equals(run.task)&&task.ownerSha256.equals(run.intent.ownerSha256)
                    &&task.backgroundGeneration.equals(resource.generation)&&task.packageName.equals(resource.target().packageName)
                    &&task.displayId==resource.display&&task.taskDeadlineElapsedMillis==run.workDeadline()
                    &&request.originalInstruction.equals(run.intent.owner)&&request.expectedTitle.equals(run.notes.title)
                    &&request.expectedContent.equals(run.notes.body)&&"write_note".equals(proposal.tool)
                    &&digest(proposal.rawTextSha256)&&digest(proposal.modelReceiptSha256)
                    &&MotoNotesWriteWorkflow.hash(proposal.rawText).equals(proposal.rawTextSha256),"PROPOSAL_SCOPE");
            TaskAuthorization.Frame gate=run.gate.frame();
            need(gate.belongsTo(run.gate)&&gate.authorization==run.authorization&&gate.taskId.equals(run.task)
                    &&gate.allows("notes.create")&&gate.allows("back")&&gate.allows("click"),"ORIGINAL_TOOL_PERMISSION");
            this.run=run;this.task=task;this.request=request;this.proposal=proposal;
            plan=NotallyWriteWorkflow.Plan.parse(proposal.rawText);plan.requireOwner(run.intent.owner);
            need(plan.title.equals(proposal.title)&&plan.content.equals(proposal.content)
                    &&plan.sha.equals(proposal.rawTextSha256),"ORIGINAL_LITERAL_VALUES");
            binding=new MotoNotesWriteWorkflow.Binding(this,resource.target(),run.task,run.intent.owner,
                    resource.generation,run.authorization.sha256,runtime.id,runtime.source.sha(),
                    proposal.modelRunId,proposal.modelReceiptSha256,request.observationId,android.os.Process.myUid(),resource.display,run.workDeadline());
            workflow=new MotoNotesWriteWorkflow(binding,plan,SystemClock.elapsedRealtime());
            planFile=new File(resource.directory,"moto-notes-plan-"+workflow.id+".json");
            terminalFile=new File(resource.directory,"moto-notes-workflow-"+workflow.id+".json");
        }
        void requireCurrent()throws Exception{
            need(!retired&&Thread.currentThread()==thread&&run.motoNotesGrant==this&&run.notes.motoWorkflow==workflow
                    &&run.qwenNoteRequest==request&&request.moto&&request.originalTask==task&&request.observationId.equals(binding.requestObservation)
                    &&run.resource==resource&&run.runtime==runtime&&run.inference==inference
                    &&resource.owner==run&&resource.selected==run.selected&&resource.display==binding.display
                    &&resource.generation.equals(binding.generation)&&resource.target().same(binding.target)
                    &&android.os.Process.myUid()==binding.ownerUid&&run.authorization.sha256.equals(binding.authorizationSha)
                    &&run.intent.owner.equals(binding.owner)&&run.task.equals(binding.task)&&runtime.id.equals(binding.runtimeId)
                    &&runtime.source.sha().equals(binding.runtimeSha)&&run.workDeadline()==binding.workDeadline
                    &&inference.configuration()==runtime.configuration()&&eligible(run),"GRANT_RETIRED_OR_CHANGED");
            run.requireCurrent();task.requireCurrent();proposal.requireCurrent(task,request);resource.requireReadActive();
            need(proposal.rawTextSha256.equals(plan.sha)&&proposal.modelRunId.equals(binding.modelRun)
                    &&proposal.modelReceiptSha256.equals(binding.modelReceiptSha)&&plan.title.equals(run.notes.title)
                    &&plan.content.equals(run.notes.body)&&run.notes.intent==run.intent,"OWNER_CHANGED");
        }
        private JSONObject execute()throws Exception{
            synchronized(this){need(!entered&&!retired,"GRANT_REPLAY");entered=true;}
            try{
                requireCurrent();
                JSONObject proof=new JSONObject().put("schema","hepta.general-moto-notes-model-binding.v1")
                        .put("binding",binding.evidence()).put("workflow_id",workflow.id).put("model_run_id",binding.modelRun)
                        .put("external_model_used",false)
                        .put("raw_model_output",proposal.rawText).put("raw_model_output_sha256",proposal.rawTextSha256)
                        .put("model_receipt_sha256",proposal.modelReceiptSha256).put("proposal",plan.evidence())
                        .put("qwen_note_proposal",proposal.evidence()).put("context_observation_used_as_model_input",false)
                        .put("proposal_is_business_success",false).put("serialized_record_grants_authority",false)
                        .put("model_decisions",1).put("child_actor_kind","tool_workflow").put("physical_input_count",0);
                MobiMindPrivateFiles.writeNew(planFile,proof.toString().getBytes(StandardCharsets.UTF_8));
                return workflow.execute(new RuntimeIO(this));
            }finally{retired=true;}
        }
    }
    private static final class RuntimeIO implements MotoNotesWriteWorkflow.IO {
        final Grant grant;RuntimeIO(Grant g){grant=g;}
        public long now(){return SystemClock.elapsedRealtime();}
        public void requireCurrent(MotoNotesWriteWorkflow.Binding b)throws Exception{
            need(b==grant.binding&&b.authority==grant,"FOREIGN_BINDING");grant.requireCurrent();
        }
        public MotoNotesWriteWorkflow.Frame capture(MotoNotesWriteWorkflow.Binding b)throws Exception{
            requireCurrent(b);GeneralAppObservation view=GeneralAppObservation.capture(grant.run);boolean returned=false;
            try{requireCurrent(b);view.requireMotoNotesWorkflowSource();RuntimeFrame frame=new RuntimeFrame(grant,view);
                returned=true;return frame;}finally{if(!returned)view.close();}
        }
        public void pause(long ms)throws Exception{need(ms>0&&ms<=100,"READINESS_PAUSE");grant.requireCurrent();Thread.sleep(ms);grant.requireCurrent();}
        public void claim(MotoNotesWriteWorkflow.Step step)throws Exception{
            RuntimeFrame frame=frame(step.source);requireCurrent(step.workflow.binding);frame.requireOpen();
            need(step.workflow==grant.workflow,"FOREIGN_STEP");
            JSONObject proof=new JSONObject().put("schema","hepta.general-moto-notes-child-claim.v1")
                    .put("binding",grant.binding.evidence()).put("tool_workflow",step.evidence())
                    .put("source",frame.evidence()).put("dispatch_attempted",false).put("input_authority_granted",false)
                    .put("automatic_retry",false);
            MobiMindPrivateFiles.writeNew(new File(grant.resource.directory,"moto-notes-child-"+step.id+".claim.json"),
                    proof.toString().getBytes(StandardCharsets.UTF_8));
        }
        public JSONObject dispatch(MotoNotesWriteWorkflow.Step step)throws Exception{
            RuntimeFrame frame=frame(step.source);requireCurrent(step.workflow.binding);frame.requireOpen();
            Child child=new Child(grant,step,frame);
            ActionDecision action=ActionDecision.motoNotesWorkflowChild(child,step.action,frame.id,step.node,step.label,step.value);
            child.bind(action);child.enterService(grant.run.task,grant.run.authorization.sha256,grant.proposal.modelRunId,frame.id);
            JSONObject receipt=MotoNotesWriteWorkflow.CREATE.equals(step.action)?
                    frame.view.dispatchMotoNotesCreate(action,grant.proposal.modelRunId,child):
                    frame.view.dispatch(action,grant.proposal.modelRunId);
            child.requireDispatch(grant.run.task,grant.run.authorization.sha256,grant.proposal.modelRunId,action);
            return receipt;
        }
        public void terminal(JSONObject result)throws Exception{
            need(result!=null&&grant.workflow.id.equals(result.getString("workflow_id")),"TERMINAL_IDENTITY");
            MobiMindPrivateFiles.writeNew(grant.terminalFile,result.toString().getBytes(StandardCharsets.UTF_8));
        }
        private RuntimeFrame frame(MotoNotesWriteWorkflow.Frame f){
            need(f instanceof RuntimeFrame&&((RuntimeFrame)f).grant==grant,"ORIGINAL_RUNTIME_FRAME");return(RuntimeFrame)f;
        }
    }
    private static final class RuntimeFrame extends MotoNotesWriteWorkflow.Frame {
        final Grant grant;final GeneralAppObservation view;private boolean closed;
        RuntimeFrame(Grant g,GeneralAppObservation v)throws Exception{
            super(g.binding,v.id,v.graph.sha256,v.graph.window.set.sha256,v.graph.window.id,v.graph.window.task,
                    v.after.parentTaskId,v.after.taskTokenId,v.after.fullUid,v.graph.window.display,v.started,v.completed,
                    v.notes.home,v.notes.editor,v.grammar().actions.contains("back"),v.notes.titleText,v.notes.bodyText,
                    v.notes.exactTitleMatches,v.notes.reopenNode,v.notes.reopenTitle,
                    v.notes.reopenNode==null?null:v.labels.labels.get(v.notes.reopenNode),
                    v.notes.bodyNode,v.notes.bodyNode==null?null:v.labels.labels.get(v.notes.bodyNode));
            grant=g;view=v;
            need(v.run==g.run&&v.notes.progress==g.run.notes&&v.notes.supported&&!v.notes.notally
                    &&v.graph.window.display==g.binding.display,"FRAME_DOMAIN");
            if(v.notes.reopenNode!=null)need(v.clicks.containsKey(v.notes.reopenNode)
                    &&v.notes.reopenTitle.equals(g.plan.title)&&rowLabel!=null
                    &&rowLabel.equals(ObservedTargetLabels.project(v.notes.reopenTitle)),"OBSERVED_REOPEN_ROW");
        }
        void requireOpen()throws Exception{need(!closed,"FRAME_CLOSED");grant.requireCurrent();view.requireMotoNotesWorkflowSource();}
        public void close(){if(!closed){closed=true;view.close();}}
    }
    static final class Child implements ActionDecision.ToolChildOrigin {
        final Grant grant;final MotoNotesWriteWorkflow.Step step;private final RuntimeFrame frame;
        private ActionDecision action;private boolean entered;
        private Child(Grant g,MotoNotesWriteWorkflow.Step s,RuntimeFrame f){
            need(s.workflow==g.workflow&&s.source==f&&f.grant==g,"CHILD_BINDING");grant=g;step=s;frame=f;
        }
        private void bind(ActionDecision a){
            need(action==null&&a!=null&&a.toolChildOrigin==this&&step.action.equals(a.action)
                    &&Objects.equals(step.node,a.nodeId)&&Objects.equals(step.label,a.nodeLabel)&&Objects.equals(step.value,a.text)
                    &&frame.id.equals(a.observationId)&&ProfileNotesTarget.PACKAGE.equals(a.packageName),"CHILD_ACTION");
            action=a;
        }
        public synchronized void enterService(String task,String authorization,String run,String observation){
            try{need(!entered&&action!=null&&grant.run.task.equals(task)&&grant.run.authorization.sha256.equals(authorization)
                        &&grant.binding.modelRun.equals(run)&&frame.id.equals(observation),"CHILD_ENTRY");
                frame.requireOpen();step.enter(frame,SystemClock.elapsedRealtime());entered=true;
            }catch(Exception e){throw new IllegalStateException("MOTO_CHILD_ENTRY_REFUSED",e);}
        }
        public synchronized void requireDispatch(String task,String authorization,String run,ActionDecision actual){
            try{need(entered&&actual==action&&actual.toolChildOrigin==this&&grant.run.task.equals(task)
                        &&grant.run.authorization.sha256.equals(authorization)&&grant.binding.modelRun.equals(run),"CHILD_DISPATCH");
                frame.requireOpen();step.requireEntered(SystemClock.elapsedRealtime());
            }catch(Exception e){throw new IllegalStateException("MOTO_CHILD_DISPATCH_REFUSED",e);}
        }
        public Map<String,Object> evidence(){try{JSONObject j=step.evidence();Map<String,Object> m=new LinkedHashMap<>();
            for(Iterator<String> i=j.keys();i.hasNext();){String k=i.next();Object v=j.get(k);m.put(k,v==JSONObject.NULL?null:v);}
            return Collections.unmodifiableMap(m);}catch(Exception e){throw new IllegalStateException("MOTO_CHILD_EVIDENCE",e);}}
        void requireObservation(GeneralAppObservation source,ActionDecision a,String model){
            need(source==frame.view&&source.run==grant.run,"CHILD_SOURCE");requireDispatch(grant.run.task,grant.run.authorization.sha256,model,a);
        }
    }
    static void requireDispatch(GeneralAppObservation source,ActionDecision a,String model){
        if(a.toolChildOrigin==null)return;need(a.toolChildOrigin instanceof Child,"UNKNOWN_CHILD");
        ((Child)a.toolChildOrigin).requireObservation(source,a,model);
    }
    static void stampClaim(JSONObject receipt,GeneralAppObservation source,ActionDecision a,String model)throws Exception{
        requireDispatch(source,a,model);Child c=(Child)a.toolChildOrigin;
        receipt.put("actor_kind","tool_workflow").put("model_issued",false).put("parent_model_run_id",model)
                .put("tool_workflow",c.step.evidence()).put("model_receipt_sha256",c.grant.proposal.modelReceiptSha256);
    }
    private static boolean digest(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static void need(boolean b,String e){if(!b)throw new IllegalStateException("GENERAL_MOTO_TOOL_"+e);}
}
