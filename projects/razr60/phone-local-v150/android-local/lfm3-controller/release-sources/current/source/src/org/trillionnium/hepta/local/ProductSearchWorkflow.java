package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** At most three search inputs and one explicitly scoped initial Back. Pure
 * state machine: no Android input, process, network, file or model APIs. */
final class ProductSearchWorkflow {
    static final String SCHEMA="hepta.product-search-workflow.v1";
    static final String PLAN_SCHEMA="hepta.product-search-plan.v1";
    static final String CHILD_SCHEMA="hepta.product-search-child.v1";
    static final String PACKAGE="com.xiaomi.shop";
    static final long MAX_WORKFLOW_MS=120000,MAX_FRAME_AGE_MS=5000,TRANSITION_MS=10000;
    static final int INPUTS=3,MAX_INITIAL_BACK_INPUTS=1,MAX_INPUTS_WITH_INITIAL_BACK=INPUTS+MAX_INITIAL_BACK_INPUTS,MAX_RAW_BYTES=16384;
    // Reserve the original eight home reads, one preclaim reobservation, and
    // twelve complete reads for each of the three independent transitions.
    // The original transition/workflow deadlines and input budgets still apply.
    static final int MAX_HOME_PENDING_CAPTURES=8,MAX_TRANSITION_CAPTURES=12;
    static final int MAX_CAPTURES=MAX_HOME_PENDING_CAPTURES+1+3*MAX_TRANSITION_CAPTURES;
    static final long HOME_STARTUP_MS=30000,HOME_PAUSE_MS=4000,HOME_DIAGNOSTIC_MS=8000;
    static final long RESULTS_WAIT_MS=30000;
    static final int MAX_RESULTS_CAPTURES=36;
    static final class Plan {
        final String raw,query,sha;
        private Plan(String raw,String query){this.raw=raw;this.query=query;sha=hash(raw);}
        static Plan parse(String raw){
            need(raw!=null&&bytes(raw)<=MAX_RAW_BYTES,"PLAN_SIZE");
            Map<String,String> fields=new FlatStrings(raw).read();
            need(fields.size()==2&&"search_products".equals(fields.get("tool"))&&fields.containsKey("query"),"PLAN_FIELDS");
            String query=fields.get("query");text(query);
            need(query.codePointCount(0,query.length())<=32&&GeneralAppTextContract.permitsTypeText(query),"PLAN_QUERY_BOUND");
            return new Plan(raw,query);
        }
        void requireOwner(String owner){
            ProductRequest goal=GeneralAppProductResult.request(owner,PACKAGE);
            need(goal!=null&&goal.readOnlyToolsEligible&&goal.query.equals(query),
                    "COMPLETE_READ_ONLY_OWNER_AND_LITERAL_QUERY_REQUIRED");
            try{GeneralAppSearchProposal.Spec spec=GeneralAppSearchProposal.Spec.parse(owner,PACKAGE);
                need(spec!=null&&spec.parseProposal(raw).getString("query").equals(query),"PLAN_DIFFERS_FROM_OWNER");
            }catch(Exception invalid){throw new IllegalStateException("PRODUCT_SEARCH_WORKFLOW_PLAN_DIFFERS_FROM_OWNER",invalid);}
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("schema",PLAN_SCHEMA).put("tool","search_products")
                    .put("raw_proposal_sha256",sha).put("query",query).put("query_sha256",hash(query))
                    .put("query_utf8_bytes",bytes(query)).put("model_values_grant_authority",false);
        }
    }

    /** Live object identity is authority; these strings only describe its subject. */
    static final class Binding {
        final Object authority;
        final String task,owner,ownerSha,generation,targetSha,authorizationSha,runtimeGeneration,runtimeConfigSha;
        final String modelRun,modelReceiptSha,requestObservation;
        final int ownerUid,targetUid,displayId,parentActionBudget,maximumInputs;
        final long workDeadline;
        Binding(Object authority,String task,String owner,String generation,String targetSha,String authorizationSha,
                String runtimeGeneration,String runtimeConfigSha,String modelRun,String modelReceiptSha,String requestObservation,
                int ownerUid,int targetUid,int displayId,long workDeadline){
            this(authority,task,owner,generation,targetSha,authorizationSha,runtimeGeneration,runtimeConfigSha,
                    modelRun,modelReceiptSha,requestObservation,ownerUid,targetUid,displayId,workDeadline,INPUTS);
        }
        Binding(Object authority,String task,String owner,String generation,String targetSha,String authorizationSha,
                String runtimeGeneration,String runtimeConfigSha,String modelRun,String modelReceiptSha,String requestObservation,
                int ownerUid,int targetUid,int displayId,long workDeadline,int parentActionBudget){
            need(parentActionBudget>=INPUTS,"PARENT_INPUT_BUDGET");
            this.parentActionBudget=parentActionBudget;maximumInputs=Math.min(MAX_INPUTS_WITH_INITIAL_BACK,parentActionBudget);
            need(authority!=null&&id(task)&&id(runtimeGeneration)&&id(modelRun)&&id(requestObservation)
                    &&generation!=null&&generation.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")&&digest(targetSha)&&digest(modelReceiptSha)
                    &&digest(authorizationSha)&&digest(runtimeConfigSha)&&owner!=null
                    &&ownerUid>=10000&&ownerUid<90000&&targetUid/100000==10
                    &&targetUid%100000>=10000&&targetUid%100000<90000&&displayId>1&&workDeadline>0,"BINDING");
            this.authority=authority;this.task=task;this.owner=owner;ownerSha=hash(owner);this.generation=generation;
            this.targetSha=targetSha;this.authorizationSha=authorizationSha;this.runtimeGeneration=runtimeGeneration;
            this.runtimeConfigSha=runtimeConfigSha;this.modelRun=modelRun;this.modelReceiptSha=modelReceiptSha;this.requestObservation=requestObservation;
            this.ownerUid=ownerUid;this.targetUid=targetUid;this.displayId=displayId;this.workDeadline=workDeadline;
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("task_id",task).put("owner_sha256",ownerSha).put("generation",generation)
                    .put("target_sha256",targetSha).put("authorization_sha256",authorizationSha)
                    .put("runtime_generation",runtimeGeneration).put("runtime_config_sha256",runtimeConfigSha)
                    .put("parent_model_run_id",modelRun).put("model_receipt_sha256",modelReceiptSha).put("request_observation_id",requestObservation)
                    .put("owner_uid",ownerUid).put("target_user",10).put("target_uid",targetUid)
                    .put("target_package",PACKAGE).put("display_id",displayId).put("original_work_deadline",workDeadline)
                    .put("parent_action_budget",parentActionBudget).put("maximum_input_budget",maximumInputs)
                    .put("maximum_search_inputs",INPUTS).put("maximum_initial_scoped_back_inputs",MAX_INITIAL_BACK_INPUTS)
                    .put("serialized_binding_grants_authority",false);
        }
    }


    enum Role {OPEN_SEARCH,QUERY_FIELD,NORMAL_SEARCH,INITIAL_SCOPED_BACK}
    enum Phase {HOME,EDITOR,RESULTS,UNAVAILABLE,HOME_PENDING,RESULTS_ENTRY,RESULTS_PENDING,APP_DATA_ERROR}
    static final class Choice {
        final Role role;final String node,label;
        Choice(Role role,String node,String label){
            need(role!=null,"CHOICE");
            if(role==Role.INITIAL_SCOPED_BACK)need(node==null&&label==null,"INITIAL_BACK_HAS_NO_AX_NODE");
            else{
                need(node!=null&&node.matches("n[0-9]{1,5}")&&label!=null&&!label.isEmpty(),"CHOICE");
                ObservedTargetLabels.requireProjectedLabel(label);
            }
            this.role=role;this.node=node;this.label=label;
        }
    }
    static abstract class Frame implements AutoCloseable {
        final Binding binding;final String id,graphSha,windowSetSha,query;
        final int windowId,androidTaskId;final long started,completed;
        final Phase phase;final boolean independentVerified,queryVerified;
        final List<Choice> choices;
        Frame(Binding binding,String id,String graphSha,String windowSetSha,int windowId,int androidTaskId,
                long started,long completed,Phase phase,String query,boolean verified,boolean queryVerified,List<Choice> choices){
            need(binding!=null&&id(id)&&digest(graphSha)&&digest(windowSetSha)&&windowId>=0&&androidTaskId>0
                    &&started>=0&&completed>=started&&phase!=null&&query!=null&&choices!=null,"FRAME_FIELDS");
            this.binding=binding;this.id=id;this.graphSha=graphSha;this.windowSetSha=windowSetSha;
            this.windowId=windowId;this.androidTaskId=androidTaskId;this.started=started;this.completed=completed;
            this.phase=phase;this.query=query;independentVerified=verified;this.queryVerified=queryVerified;
            this.choices=Collections.unmodifiableList(new ArrayList<Choice>(choices));
        }
        Choice one(Role role){
            Choice only=null;int count=0;for(Choice choice:choices)if(choice.role==role){only=choice;count++;}
            need(count==1,"ROLE_MISSING_OR_AMBIGUOUS_"+role);return only;
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("observation_id",id).put("graph_sha256",graphSha)
                    .put("window_set_sha256",windowSetSha).put("window_id",windowId).put("task_id_android",androidTaskId)
                    .put("started_elapsed_ms",started).put("completed_elapsed_ms",completed)
                    .put("phase",phase.name()).put("query_sha256",hash(query))
                    .put("independently_verified",independentVerified).put("this_task_submitted_query_verified",queryVerified);
        }
        public abstract void close()throws Exception;
    }
    interface IO {
        long now();
        void requireCurrent(Binding original)throws Exception;
        Frame capture(Binding original,long originalReadDeadline)throws Exception;
        default JSONObject diagnosePendingHome(Binding original,Frame source,long originalStartupDeadline)throws Exception{
            throw new IllegalStateException("PRODUCT_SEARCH_WORKFLOW_HOME_DIAGNOSTIC_UNAVAILABLE");
        }
        void pause(long millis)throws Exception;
        void publishClaim(Step original,Frame source)throws Exception;
        Returned dispatch(Step original,Frame source)throws Exception;
        /** Optional diagnostic publication; the original live workflow remains authority. */
        default JSONObject publishResultsStage(Binding original,Step submitted,JSONObject stage)throws Exception{return null;}
        void publishTerminal(JSONObject result)throws Exception;
    }
    static final class Returned {
        final Step step;final JSONObject receipt;
        Returned(Step step,JSONObject receipt){need(step!=null&&receipt!=null,"RETURN_REQUIRED");this.step=step;this.receipt=receipt;}
    }
    static final class Step {
        private final ProductSearchWorkflow workflow;
        final String id=UUID.randomUUID().toString().replace("-","");
        final int ordinal;final Frame source;final String action,node,label,value,role;
        private boolean entered,returned,discarded;
        private Step(ProductSearchWorkflow owner,Frame source,String action,Choice choice,String value,String role){
            workflow=owner;ordinal=owner.accepted+1;this.source=source;this.action=action;
            node=choice.node;label=choice.label;this.value=value;this.role=role;
        }
        Binding binding(){return workflow.binding;}
        boolean initialBack(){return workflow.initialBack&&ordinal==1&&"initial_scoped_back".equals(role)&&"back".equals(action);}
        synchronized void enter(Frame actual)throws Exception{
            need(!entered&&!returned&&source==actual,"CHILD_REPLAY_OR_FOREIGN_FRAME");requireCurrent();entered=true;
        }
        void requireCurrent()throws Exception{workflow.requireStep(this);}
        synchronized void requireEntered()throws Exception{requireCurrent();need(entered&&!returned,"CHILD_NOT_IN_FLIGHT");}
        long homePreparationDeadline(long proposed)throws Exception{
            requireEntered();need("open_search".equals(role)&&"click".equals(action)&&(source.phase==Phase.HOME||source.phase==Phase.RESULTS_ENTRY),
                    "HOME_PREPARATION_ROLE");
            long limit=Math.min(proposed,workflow.deadline);
            if(workflow.homeChange!=null)limit=Math.min(limit,workflow.homeChange.preparationDeadline);
            need(workflow.io.now()<limit,"HOME_PREPARATION_DEADLINE");return limit;
        }
        long normalSearchPreparationDeadline(long proposed)throws Exception{
            requireEntered();need("normal_search".equals(role)&&"click".equals(action)
                    &&source.phase==Phase.EDITOR,"NORMAL_SEARCH_PREPARATION_ROLE");
            long limit=Math.min(proposed,workflow.deadline);
            if(workflow.normalSearchChange!=null)limit=Math.min(limit,workflow.normalSearchChange.preparationDeadline);
            need(workflow.io.now()<limit,"NORMAL_SEARCH_PREPARATION_DEADLINE");return limit;
        }
        UnclaimedNormalSearchPreparationChanged normalSearchChangedBeforeClaim(String rejectedId,String rejectedGraph,
                String rejectedWindowSet,long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,
                long failedAt,int actionClaims,Set<String> consumedAttempts,JSONObject toolbarChange)throws Exception{
            requireEntered();
            need(workflow.normalSearchChange==null&&!discarded&&consumedAttempts!=null,
                    "ONE_UNCLAIMED_NORMAL_SEARCH_CHANGE");
            String prefix=workflow.acceptedNormalSearchPrefix(this);
            Set<String> originalAttempts=new HashSet<>();
            for(Step prior:workflow.acceptedSteps){
                JSONObject value=workflow.children.getJSONObject(prior.ordinal-1).getJSONObject("returned_receipt");
                need(originalAttempts.add(value.getString("attempt_id")),"NORMAL_SEARCH_PREFIX_ATTEMPT_UNIQUE");
            }
            need(actionClaims==workflow.accepted&&originalAttempts.equals(consumedAttempts),
                    "NORMAL_SEARCH_NO_UNACCOUNTED_INPUT_CLAIM");
            need(id(rejectedId)&&!source.id.equals(rejectedId)&&!binding().requestObservation.equals(rejectedId)
                    &&digest(rejectedGraph)&&!source.graphSha.equals(rejectedGraph)
                    &&source.windowSetSha.equals(rejectedWindowSet)
                    &&preparationStarted>=source.completed&&readStarted>=preparationStarted
                    &&readCompleted>=readStarted&&failedAt>=readCompleted&&failedAt<=workflow.io.now()
                    &&failedAt<preparationDeadline&&preparationDeadline<=workflow.deadline,
                    "NORMAL_SEARCH_EXACT_PRECLAIM_PREPARATION_READ");
            need(toolbarChange!=null&&"hepta.product-normal-search-toolbar-change.v1".equals(toolbarChange.getString("schema"))
                    &&source.id.equals(toolbarChange.getString("source_observation_id"))
                    &&rejectedId.equals(toolbarChange.getString("rejected_observation_id"))
                    &&node.equals(toolbarChange.getString("source_node_id"))
                    &&hash(workflow.plan.query).equals(toolbarChange.getString("query_sha256"))
                    &&Boolean.TRUE.equals(toolbarChange.get("only_root_child_count_changed"))
                    &&Boolean.FALSE.equals(toolbarChange.get("input_context_issued"))
                    &&Boolean.FALSE.equals(toolbarChange.get("serialized_evidence_grants_authority")),
                    "NORMAL_SEARCH_ORIGINAL_LIVE_TOOLBAR_CHANGE");
            Step typed=workflow.acceptedSteps.get(workflow.accepted-1);
            JSONObject typeReceipt=workflow.children.getJSONObject(workflow.accepted-1).getJSONObject("returned_receipt");
            need("query_field".equals(typed.role)
                    &&typeReceipt.getString("attempt_id").equals(toolbarChange.getString("type_attempt_id"))
                    &&hash(typeReceipt.toString()).equals(toolbarChange.getString("type_receipt_sha256")),
                    "NORMAL_SEARCH_ORIGINAL_TYPE_RECEIPT");
            UnclaimedNormalSearchPreparationChanged changed=new UnclaimedNormalSearchPreparationChanged(this,
                    rejectedId,rejectedGraph,rejectedWindowSet,readStarted,readCompleted,preparationStarted,
                    preparationDeadline,failedAt,prefix,toolbarChange.toString(),actionClaims);
            discarded=true;workflow.normalSearchChange=changed;return changed;
        }
        /** Read-only prefix check. The only earlier action may be this workflow's
         * already-returned initial Back; no serialized receipt creates custody. */
        String requireUnclaimedHomeInputPrefix(int actionClaims,Set<String> consumedAttempts)throws Exception{
            requireEntered();
            need(consumedAttempts!=null&&workflow.homeChange==null&&!discarded
                    &&"click".equals(action)&&"open_search".equals(role)&&source.phase==Phase.HOME,
                    "FIRST_HOME_INPUT_PREFIX");
            if(!workflow.initialBack){
                need(ordinal==1&&workflow.accepted==0&&workflow.dispatched==1
                        &&actionClaims==0&&consumedAttempts.isEmpty(),"FIRST_HOME_WITHOUT_ANY_INPUT_CLAIM_REQUIRED");
                return null;
            }
            String prior=workflow.acceptedInitialBackPrefix(this);
            JSONObject back=new JSONObject(prior);
            need(actionClaims==1&&consumedAttempts.size()==1
                    &&consumedAttempts.contains(back.getString("attempt_id")),"ONLY_ORIGINAL_INITIAL_BACK_CONSUMED");
            return prior;
        }
        UnclaimedHomePreparationChanged changedBeforeClaim(String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,
                int actionClaims,int consumedAttempts)throws Exception{
            return changedBeforeClaimReason(rejectedId,rejectedGraph,rejectedWindowSet,readStarted,readCompleted,
                    preparationStarted,preparationDeadline,failedAt,actionClaims,consumedAttempts,"target_subtree_state_changed");
        }
        UnclaimedHomePreparationChanged changedHintSubtreeBeforeClaim(String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,
                int actionClaims,int consumedAttempts)throws Exception{
            return changedBeforeClaimReason(rejectedId,rejectedGraph,rejectedWindowSet,readStarted,readCompleted,
                    preparationStarted,preparationDeadline,failedAt,actionClaims,consumedAttempts,"target_hint_subtree_rebuilt");
        }
        UnclaimedHomePreparationChanged changedFinalReadBeforeClaim(String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,
                int actionClaims,int consumedAttempts,String reason,JSONObject intent)throws Exception{
            return changedFinalReadBeforeClaim(rejectedId,rejectedGraph,rejectedWindowSet,readStarted,readCompleted,
                    preparationStarted,preparationDeadline,failedAt,actionClaims,consumedAttempts,reason,intent,null);
        }
        UnclaimedHomePreparationChanged changedFinalReadAfterInputPrefix(String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,
                int actionClaims,Set<String> consumedAttempts,String reason,JSONObject intent)throws Exception{
            String prior=requireUnclaimedHomeInputPrefix(actionClaims,consumedAttempts);
            need(prior==null||"target_subtree_state_changed".equals(reason),"INITIAL_BACK_FINAL_TARGET_STATE_ONLY");
            return changedFinalReadBeforeClaim(rejectedId,rejectedGraph,rejectedWindowSet,readStarted,readCompleted,
                    preparationStarted,preparationDeadline,failedAt,actionClaims,consumedAttempts.size(),reason,intent,prior);
        }
        private UnclaimedHomePreparationChanged changedFinalReadBeforeClaim(String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,
                int actionClaims,int consumedAttempts,String reason,JSONObject intent,String priorInitialBack)throws Exception{
            requireEntered();
            need(intent!=null&&"hepta.product-home-unclaimed-final-read.v1".equals(intent.getString("schema"))
                    &&intent.getString("attempt_id").matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                    &&Boolean.TRUE.equals(intent.get("durable_intent_written"))&&Boolean.TRUE.equals(intent.get("failed_result_written"))
                    &&Boolean.FALSE.equals(intent.get("dispatch_claim_issued"))&&Boolean.FALSE.equals(intent.get("platform_input_attempted"))
                    &&Boolean.FALSE.equals(intent.get("input_replayed"))&&Boolean.FALSE.equals(intent.get("original_deadlines_extended"))
                    &&Boolean.FALSE.equals(intent.get("grants_action_authority"))
                    &&intent.getLong("original_preparation_started_elapsed_ms")==preparationStarted
                    &&intent.getLong("original_preparation_deadline_elapsed_ms")==preparationDeadline
                    &&intent.getLong("attempt_finished_elapsed_ms")<=readStarted,
                    "WRITTEN_UNCLAIMED_FINAL_READ_BEFORE_NEW_COMPLETE_CAPTURE");
            return changedBeforeClaimReason(rejectedId,rejectedGraph,rejectedWindowSet,readStarted,readCompleted,
                    preparationStarted,preparationDeadline,failedAt,actionClaims,consumedAttempts,reason,intent.toString(),priorInitialBack);
        }
        private UnclaimedHomePreparationChanged changedBeforeClaimReason(String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,
                int actionClaims,int consumedAttempts,String reason)throws Exception{
            return changedBeforeClaimReason(rejectedId,rejectedGraph,rejectedWindowSet,readStarted,readCompleted,
                    preparationStarted,preparationDeadline,failedAt,actionClaims,consumedAttempts,reason,null,null);
        }
        private UnclaimedHomePreparationChanged changedBeforeClaimReason(String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,
                int actionClaims,int consumedAttempts,String reason,String unclaimedIntent,String priorInitialBack)throws Exception{
            requireEntered();
            boolean untouched=!workflow.initialBack&&ordinal==1&&workflow.accepted==0&&workflow.dispatched==1
                    &&actionClaims==0&&consumedAttempts==0&&priorInitialBack==null;
            boolean afterBack=priorInitialBack!=null&&unclaimedIntent!=null&&actionClaims==1&&consumedAttempts==1
                    &&"target_subtree_state_changed".equals(reason)
                    &&priorInitialBack.equals(workflow.acceptedInitialBackPrefix(this));
            need((untouched||afterBack)&&workflow.homeChange==null&&!discarded
                    &&"click".equals(action)&&"open_search".equals(role)&&source.phase==Phase.HOME,
                    "FIRST_HOME_WITHOUT_ANY_UNACCOUNTED_INPUT_CLAIM");
            need(id(rejectedId)&&!source.id.equals(rejectedId)&&!binding().requestObservation.equals(rejectedId)
                    &&digest(rejectedGraph)&&!source.graphSha.equals(rejectedGraph)
                    &&source.windowSetSha.equals(rejectedWindowSet)
                    &&preparationStarted>=source.completed&&readStarted>=preparationStarted
                    &&readCompleted>=readStarted&&failedAt>=readCompleted&&failedAt<=workflow.io.now()
                    &&failedAt<preparationDeadline&&preparationDeadline<=workflow.deadline,
                    "EXACT_PRECLAIM_PREPARATION_READ");
            UnclaimedHomePreparationChanged changed=new UnclaimedHomePreparationChanged(this,rejectedId,rejectedGraph,
                    rejectedWindowSet,readStarted,readCompleted,preparationStarted,preparationDeadline,failedAt,reason,unclaimedIntent,priorInitialBack);
            discarded=true;workflow.homeChange=changed;return changed;
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("schema",CHILD_SCHEMA).put("workflow_id",workflow.id).put("child_id",id)
                    .put("child_index",ordinal).put("actor_kind","tool_workflow").put("model_issued",false)
                    .put("parent_model_run_id",binding().modelRun).put("proposal_sha256",workflow.plan.sha)
                    .put("source_observation_id",source.id).put("semantic_role",role).put("action",action)
                    .put("node_id",node==null?JSONObject.NULL:node).put("value_sha256",value==null?JSONObject.NULL:hash(value))
                    .put("original_workflow_deadline",workflow.deadline).put("replay_allowed",false)
                    .put("serialized_record_grants_authority",false);
        }
    }
    /** In-process pre-claim witness. No serialized value can construct one. */
    static final class UnclaimedHomePreparationChanged extends Exception {
        final Step step;final String rejectedId,rejectedGraph,rejectedWindowSet,reason;
        final long readStarted,readCompleted,preparationStarted,preparationDeadline,failedAt;
        private final String unclaimedIntent,priorInitialBack;
        private boolean consumed;
        private UnclaimedHomePreparationChanged(Step step,String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,String reason,String unclaimedIntent,String priorInitialBack){
            super("PRODUCT_SEARCH_WORKFLOW_HOME_PRECLAIM_READ_CHANGED");
            this.unclaimedIntent=unclaimedIntent;this.priorInitialBack=priorInitialBack;
            need("target_subtree_state_changed".equals(reason)||"target_hint_subtree_rebuilt".equals(reason),"PRECLAIM_REASON");
            this.reason=reason;this.step=step;this.rejectedId=rejectedId;
            this.rejectedGraph=rejectedGraph;this.rejectedWindowSet=rejectedWindowSet;this.readStarted=readStarted;
            this.readCompleted=readCompleted;this.preparationStarted=preparationStarted;
            this.preparationDeadline=preparationDeadline;this.failedAt=failedAt;
        }
        JSONObject evidence()throws Exception{
            JSONObject intent=unclaimedIntent==null?null:new JSONObject(unclaimedIntent);
            JSONObject value=new JSONObject().put("schema",priorInitialBack!=null?"hepta.product-home-preclaim-discard.v3":
                    intent==null?"hepta.product-home-preclaim-discard.v1":"hepta.product-home-preclaim-discard.v2")
                    .put("binding",step.binding().evidence()).put("child",step.evidence()).put("source",step.source.evidence())
                    .put("rejected_observation_id",rejectedId).put("rejected_graph_sha256",rejectedGraph)
                    .put("window_set_sha256",rejectedWindowSet).put("rejected_started_elapsed_ms",readStarted)
                    .put("rejected_finished_elapsed_ms",readCompleted).put("rejected_elapsed_ms",failedAt)
                    .put("original_preparation_started_elapsed_ms",preparationStarted)
                    .put("original_preparation_deadline_elapsed_ms",preparationDeadline)
                    .put("reason",reason).put("action_claims",priorInitialBack==null?0:1).put("consumed_attempts",priorInitialBack==null?0:1)
                    .put("general_attempt_id",intent==null?JSONObject.NULL:intent.getString("attempt_id")).put("dispatch_claim_issued",false)
                    .put("platform_input_attempted",false).put("old_child_retired",true).put("input_replayed",false)
                    .put("model_redecision",false).put("maximum_fresh_reobservations",1)
                    .put("original_deadlines_extended",false).put("serialized_record_grants_authority",false);
            if(intent!=null)value.put("unclaimed_final_read",intent);
            if(priorInitialBack!=null)value.put("prior_initial_scoped_back",new JSONObject(priorInitialBack));
            return value;
        }
    }
    /** Only the live entered Step can create this pre-dispatch discard. */
    static final class UnclaimedNormalSearchPreparationChanged extends Exception {
        final Step step;final String rejectedId,rejectedGraph,rejectedWindowSet;
        final long readStarted,readCompleted,preparationStarted,preparationDeadline,failedAt;
        private final String acceptedPrefix,toolbarChange;private final int priorClaims;private boolean consumed;
        private UnclaimedNormalSearchPreparationChanged(Step step,String rejectedId,String rejectedGraph,String rejectedWindowSet,
                long readStarted,long readCompleted,long preparationStarted,long preparationDeadline,long failedAt,
                String acceptedPrefix,String toolbarChange,int priorClaims){
            super("PRODUCT_SEARCH_WORKFLOW_NORMAL_SEARCH_PRECLAIM_READ_CHANGED");
            this.step=step;this.rejectedId=rejectedId;this.rejectedGraph=rejectedGraph;this.rejectedWindowSet=rejectedWindowSet;
            this.readStarted=readStarted;this.readCompleted=readCompleted;this.preparationStarted=preparationStarted;
            this.preparationDeadline=preparationDeadline;this.failedAt=failedAt;this.acceptedPrefix=acceptedPrefix;
            this.toolbarChange=toolbarChange;this.priorClaims=priorClaims;
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("schema","hepta.product-normal-search-preclaim-discard.v1")
                    .put("binding",step.binding().evidence()).put("child",step.evidence()).put("source",step.source.evidence())
                    .put("rejected_observation_id",rejectedId).put("rejected_graph_sha256",rejectedGraph)
                    .put("window_set_sha256",rejectedWindowSet).put("rejected_started_elapsed_ms",readStarted)
                    .put("rejected_finished_elapsed_ms",readCompleted).put("rejected_elapsed_ms",failedAt)
                    .put("original_preparation_started_elapsed_ms",preparationStarted)
                    .put("original_preparation_deadline_elapsed_ms",preparationDeadline)
                    .put("reason","normal_search_suggestion_topology_added")
                    .put("accepted_prefix",new JSONArray(acceptedPrefix)).put("toolbar_change",new JSONObject(toolbarChange))
                    .put("action_claims",priorClaims).put("consumed_attempts",priorClaims)
                    .put("workflow_child_intent_written",true).put("general_action_intent_written",false)
                    .put("general_attempt_id",JSONObject.NULL).put("dispatch_claim_issued",false)
                    .put("platform_input_attempted",false).put("old_child_retired",true)
                    .put("input_replayed",false).put("model_redecision",false).put("maximum_fresh_reobservations",1)
                    .put("original_deadlines_extended",false).put("serialized_record_grants_authority",false);
        }
    }
    static final class Failure extends Exception {
        final JSONObject result;
        Failure(String code,Exception cause,JSONObject result){super(code,cause);this.result=result;}
    }
    final String id=UUID.randomUUID().toString().replace("-","");
    final Binding binding;final Plan plan;final long began,deadline;
    private final Thread thread=Thread.currentThread();
    private final Set<String> observations=new HashSet<>();
    private final JSONArray children=new JSONArray(),reads=new JSONArray(),transitions=new JSONArray();
    private boolean used,retired,initialBack;private Step active;private IO io;
    private int dispatched,accepted,captures,homeReobservations;private long lastObserved;
    private UnclaimedHomePreparationChanged homeChange;
    private UnclaimedNormalSearchPreparationChanged normalSearchChange;
    private int normalSearchReobservations;
    private final List<Step> acceptedSteps=new ArrayList<>();
    private Step acceptedInitialBack;
    private String acceptedInitialBackReceipt;
    private JSONObject homeReadiness;
    private Step acceptedNormalSearch;
    private String acceptedNormalSearchReceipt;
    private JSONObject resultsWait;
    private final JSONArray resultsStagePublications=new JSONArray();
    ProductSearchWorkflow(Binding binding,Plan plan,long now){
        need(binding!=null&&plan!=null&&now>=0&&now<binding.workDeadline&&now<=Long.MAX_VALUE-MAX_WORKFLOW_MS,"WORKFLOW_BUDGET");
        plan.requireOwner(binding.owner);this.binding=binding;this.plan=plan;began=now;lastObserved=now;
        deadline=Math.min(binding.workDeadline,now+MAX_WORKFLOW_MS);
    }
    JSONObject execute(IO runtime)throws Failure{
        synchronized(this){need(!used&&!retired&&runtime!=null&&Thread.currentThread()==thread,"WORKFLOW_REPLAY_OR_THREAD");used=true;io=runtime;}
        try{
            requireCurrent();boolean enteredHome;
            Frame initial=capture();
            try{
                if(initial.phase==Phase.HOME_PENDING){Frame pending=initial;initial=null;initial=awaitHomeContent(pending);}
                if(initial.phase==Phase.UNAVAILABLE){
                    need(!initialBack&&accepted==0&&dispatched==0&&active==null
                            &&binding.maximumInputs>=MAX_INPUTS_WITH_INITIAL_BACK,"INITIAL_BACK_BUDGET_OR_REPLAY");
                    Choice back=initial.one(Role.INITIAL_SCOPED_BACK);
                    initialBack=true;
                    dispatch(initial,"back",back,null,"initial_scoped_back");
                    initial.close();initial=null;
                    // Only one accepted Back. The next complete capture must
                    // independently offer HOME, the exact existing-results search header, or EDITOR; no further Back.
                    initial=capture();
                    need(initial.phase==Phase.HOME||initial.phase==Phase.EDITOR||initial.phase==Phase.RESULTS_ENTRY,"AFTER_INITIAL_BACK_HOME_OR_EDITOR_REQUIRED");
                }
                enteredHome=initial.phase==Phase.HOME||initial.phase==Phase.RESULTS_ENTRY;
                need(enteredHome||initial.phase==Phase.EDITOR,"INITIAL_HOME_OR_EDITOR_REQUIRED");
                if(enteredHome){
                    try{dispatch(initial,"click",initial.one(Role.OPEN_SEARCH),null,"open_search");}
                    catch(UnclaimedHomePreparationChanged changed){
                        Frame prior=initial;initial=null;prior.close();
                        initial=reobserveHome(changed);
                        dispatch(initial,"click",initial.one(Role.OPEN_SEARCH),null,"open_search");
                    }
                }
                else dispatch(initial,"type",initial.one(Role.QUERY_FIELD),plan.query,"query_field");
            }finally{if(initial!=null)initial.close();}
            if(enteredHome)try(Frame editor=await(Phase.EDITOR,false)){
                dispatch(editor,"type",editor.one(Role.QUERY_FIELD),plan.query,"query_field");
            }
            Frame readback=await(Phase.EDITOR,true);
            try{
                need(plan.query.equals(readback.query),"EXACT_TYPED_QUERY_READBACK_REQUIRED");
                try{dispatch(readback,"click",readback.one(Role.NORMAL_SEARCH),null,"normal_search");}
                catch(UnclaimedNormalSearchPreparationChanged changed){
                    Frame prior=readback;readback=null;prior.close();
                    readback=reobserveNormalSearch(changed);
                    dispatch(readback,"click",readback.one(Role.NORMAL_SEARCH),null,"normal_search");
                }
            }finally{if(readback!=null)readback.close();}
            JSONObject result;
            try(Frame finalFrame=awaitResults()){
                int searchInputs=accepted-(initialBack?1:0);
                need((searchInputs==2||searchInputs==3)&&finalFrame.independentVerified&&finalFrame.queryVerified,
                        "THIS_TASK_QUERY_AND_FRESH_PRICE_PROOF_REQUIRED");
                result=result(true,null).put("final_observation",finalFrame.evidence())
                        .put("verification_scope",ProductRequest.parse(binding.owner,PACKAGE).legacy
                                ?"this task typed the actual model proposal, read back and submitted it; fresh owned search card displayed price"
                                :"this task typed the actual model proposal, read back and submitted it; current search-card titles and displayed prices or explicit empty results")
                        .put("detail_or_stock_or_checkout_claimed",false);
            }
            requireCurrent();runtime.publishTerminal(result);return result;
        }catch(Exception failure){
            publishResultsStage("FAILURE_BEFORE_CLEANUP",failure);
            JSONObject result;
            try{result=result(false,code(failure));}catch(Exception evidenceFailure){failure.addSuppressed(evidenceFailure);result=new JSONObject();}
            try{runtime.publishTerminal(result);}catch(Exception publication){failure.addSuppressed(publication);}
            throw new Failure("PRODUCT_SEARCH_WORKFLOW_STOPPED_"+code(failure),failure,result);
        }finally{retired=true;active=null;io=null;}
    }
    /** Before any claim only: discard complete empty-home frames, never replay model or input. */
    private Frame awaitHomeContent(Frame first)throws Exception{
        Frame current=first;boolean returned=false;JSONArray discarded=new JSONArray();
        final long end=first.started+Math.min(deadline-first.started,HOME_STARTUP_MS);
        homeReadiness=new JSONObject().put("schema","hepta.product-home-content-readiness.v2")
                .put("recognition","complete_empty_selected_home.v1").put("started_elapsed_ms",first.started)
                .put("deadline_elapsed_ms",end).put("maximum_pending_captures",MAX_HOME_PENDING_CAPTURES)
                .put("maximum_pause_ms",HOME_PAUSE_MS).put("maximum_startup_observation_ms",HOME_STARTUP_MS)
                .put("maximum_diagnostic_images",1).put("diagnostic_attempted",false).put("diagnostic",JSONObject.NULL)
                .put("discarded_observation_ids",discarded)
                .put("ready",false).put("input_claims_created_during_readiness",0).put("model_or_input_replayed",false)
                .put("original_deadlines_extended",false).put("grants_action_authority",false);
        try{
            while(true){
                requireCurrent();need(io.now()<end,"INITIAL_HOME_CONTENT_DEADLINE");
                need(current.windowId==first.windowId&&current.androidTaskId==first.androidTaskId
                        &&current.windowSetSha.equals(first.windowSetSha),"INITIAL_HOME_CONTENT_SAME_OWNED_WINDOW");
                need(!initialBack&&accepted==0&&dispatched==0&&active==null&&children.length()==0
                        &&homeChange==null,"INITIAL_HOME_CONTENT_PRECLAIM_ONLY");
                if(current.phase!=Phase.HOME_PENDING){
                    need(current.phase==Phase.HOME||current.phase==Phase.EDITOR,"INITIAL_HOME_CONTENT_READY_PAGE_REQUIRED");
                    need(captures<=MAX_HOME_PENDING_CAPTURES,"INITIAL_HOME_CONTENT_CAPTURE_RESERVE");
                    homeReadiness.put("ready",true).put("ready_observation_id",current.id);
                    returned=true;return current;
                }
                need(current.choices.isEmpty()&&current.query.isEmpty()&&!current.independentVerified&&!current.queryVerified,
                        "INITIAL_HOME_CONTENT_NO_INPUT_ROLE");
                if(!homeReadiness.getBoolean("diagnostic_attempted")){
                    homeReadiness.put("diagnostic_attempted",true);
                    JSONObject diagnostic=io.diagnosePendingHome(binding,current,end);
                    need(diagnostic!=null,"INITIAL_HOME_DIAGNOSTIC_RECORD_REQUIRED");
                    homeReadiness.put("diagnostic",diagnostic);
                    requireDiagnosticContinuation(diagnostic);
                    requireCurrent();need(io.now()<end,"INITIAL_HOME_CONTENT_DEADLINE");
                }
                discarded.put(current.id);current.close();current=null;
                need(discarded.length()<MAX_HOME_PENDING_CAPTURES,"INITIAL_HOME_CONTENT_NOT_READY");
                requireCurrent();need(io.now()<end,"INITIAL_HOME_CONTENT_DEADLINE");
                io.pause(Math.min(HOME_PAUSE_MS,end-io.now()));requireCurrent();
                need(io.now()<end,"INITIAL_HOME_CONTENT_DEADLINE");
                // Graph.read has a strict 1000 ms reserve. Do not begin a
                // complete read when this original startup window cannot admit it.
                need(end-io.now()>1000,"INITIAL_HOME_CONTENT_DEADLINE_CAPTURE_RESERVE");
                current=capture(end);
            }
        }finally{
            if(!returned&&current!=null)current.close();
            homeReadiness.put("finished_elapsed_ms",io.now());
        }
    }
    /** Optional diagnostic bytes never grant an input. Uncertain custody/drain
     * still stops; an explicitly unavailable image requires a fresh AX read. */
    static void requireDiagnosticContinuation(JSONObject value)throws Exception{
        need(value!=null&&"hepta.product-empty-home-diagnostic-reference.v2".equals(value.optString("schema"))
                &&value.optBoolean("continuation_allowed")&&value.optBoolean("capture_callback_drained")
                &&value.optBoolean("ownership_revalidated"),"INITIAL_HOME_DIAGNOSTIC_UNSAFE");
        boolean complete=value.getBoolean("complete"),record=value.getBoolean("record_available");
        String failure=value.isNull("availability_error")?null:value.getString("availability_error");
        need(complete?record&&failure==null:("SCREENSHOT_UNAVAILABLE".equals(failure)
                ||"ENCODING_UNAVAILABLE".equals(failure)||"STORAGE_UNAVAILABLE".equals(failure)
                ||"DIAGNOSTIC_DEADLINE".equals(failure)),"INITIAL_HOME_DIAGNOSTIC_OUTCOME");
        need(record?value.getInt("bytes")>0&&digest(value.getString("sha256")):
                value.isNull("bytes")&&value.isNull("sha256"),"INITIAL_HOME_DIAGNOSTIC_RECORD");
    }
    private Frame reobserveHome(UnclaimedHomePreparationChanged changed)throws Exception{
        requireCurrent();
        need(changed!=null&&homeChange==changed&&!changed.consumed&&active==changed.step
                &&active.discarded&&homeReobservations==0
                &&io.now()>=changed.failedAt&&io.now()<changed.preparationDeadline,
                "ONE_ORIGINAL_UNCLAIMED_HOME_REOBSERVATION");
        need((!initialBack&&accepted==0&&dispatched==1&&changed.priorInitialBack==null)
                ||(changed.priorInitialBack!=null&&changed.unclaimedIntent!=null
                    &&changed.priorInitialBack.equals(acceptedInitialBackPrefix(changed.step))),
                "UNCHANGED_ACCEPTED_INPUT_PREFIX");
        changed.consumed=true;active=null;homeReobservations=1;
        lastObserved=Math.max(lastObserved,changed.failedAt);
        Frame fresh=capture(changed.preparationDeadline);boolean returned=false;
        try{
            need(io.now()<changed.preparationDeadline&&fresh.phase==Phase.HOME
                    &&fresh.windowId==changed.step.source.windowId&&fresh.androidTaskId==changed.step.source.androidTaskId
                    &&fresh.windowSetSha.equals(changed.rejectedWindowSet)&&!fresh.id.equals(changed.rejectedId)
                    &&fresh.started>=changed.failedAt&&fresh.completed<changed.preparationDeadline,
                    "FRESH_SAME_OWNED_HOME_WITHIN_ORIGINAL_PREPARATION");
            fresh.one(Role.OPEN_SEARCH);returned=true;return fresh;
        }finally{if(!returned)fresh.close();}
    }
    private Frame reobserveNormalSearch(UnclaimedNormalSearchPreparationChanged changed)throws Exception{
        requireCurrent();
        need(changed!=null&&normalSearchChange==changed&&!changed.consumed&&active==changed.step
                &&active.discarded&&normalSearchReobservations==0&&acceptedNormalSearch==null
                &&io.now()>=changed.failedAt&&io.now()<changed.preparationDeadline
                &&changed.acceptedPrefix.equals(acceptedNormalSearchPrefix(changed.step)),
                "ONE_ORIGINAL_UNCLAIMED_NORMAL_SEARCH_REOBSERVATION");
        changed.consumed=true;active=null;normalSearchReobservations=1;
        lastObserved=Math.max(lastObserved,changed.failedAt);
        Frame fresh=capture(changed.preparationDeadline);boolean returned=false;
        try{
            need(io.now()<changed.preparationDeadline&&fresh.phase==Phase.EDITOR&&plan.query.equals(fresh.query)
                    &&fresh.windowId==changed.step.source.windowId&&fresh.androidTaskId==changed.step.source.androidTaskId
                    &&fresh.windowSetSha.equals(changed.rejectedWindowSet)&&!fresh.id.equals(changed.rejectedId)
                    &&fresh.started>=changed.failedAt&&fresh.completed<changed.preparationDeadline,
                    "FRESH_SAME_OWNED_EDITOR_WITHIN_ORIGINAL_PREPARATION");
            fresh.one(Role.NORMAL_SEARCH);returned=true;return fresh;
        }finally{if(!returned)fresh.close();}
    }
    private Frame capture()throws Exception{return capture(deadline);}
    private Frame capture(long originalReadDeadline)throws Exception{
        requireCurrent();need(originalReadDeadline<=deadline&&io.now()<originalReadDeadline,"ORIGINAL_READ_DEADLINE");
        need(captures<MAX_CAPTURES,"FRESH_CAPTURE_LIMIT");captures++;
        Frame frame=io.capture(binding,originalReadDeadline);boolean returned=false;
        try{requireFrame(frame);reads.put(frame.evidence());need(frame.phase!=Phase.APP_DATA_ERROR,"APP_REPORTED_DATA_ERROR");returned=true;return frame;}finally{if(!returned&&frame!=null)frame.close();}
    }
    /** A distinct, finite read-only result wait anchored to the one accepted
     * normal-search return. The twelve-read editor transitions are unchanged.
     * Recognized loading may use at most thirty seconds and thirty-six total
     * result reads, within the original forty-five/workflow/task bounds. */
    private Frame awaitResults()throws Exception{
        requireCurrent();Step submittedStep=acceptedNormalSearch;
        need(submittedStep!=null&&acceptedNormalSearchReceipt!=null&&submittedStep.workflow==this
                &&submittedStep.returned&&!submittedStep.discarded&&submittedStep.source.binding==binding
                &&submittedStep.source.phase==Phase.EDITOR&&plan.query.equals(submittedStep.source.query)
                &&"normal_search".equals(submittedStep.role)&&"click".equals(submittedStep.action)
                &&active==null&&accepted-(initialBack?1:0)>=2&&accepted-(initialBack?1:0)<=3
                &&children.length()==accepted,"RESULTS_ACCEPTED_NORMAL_SEARCH_REQUIRED");
        JSONObject returned=new JSONObject(acceptedNormalSearchReceipt);
        validateReturned(submittedStep,returned);
        JSONObject lastChild=children.getJSONObject(children.length()-1);
        need(lastChild.getJSONObject("child").getString("child_id").equals(submittedStep.id)
                &&lastChild.getString("returned_receipt_sha256").equals(hash(acceptedNormalSearchReceipt))
                &&hash(lastChild.getJSONObject("returned_receipt").toString()).equals(hash(acceptedNormalSearchReceipt))
                &&returned.getInt("task_id_android")==submittedStep.source.androidTaskId
                &&returned.getString("attempt_id").matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"),
                "RESULTS_ORIGINAL_ACCEPTED_RETURN");
        final long submitted=returned.getLong("finished_elapsed_ms"),started=io.now();
        need(submitted>=submittedStep.source.completed&&submitted<=started&&submitted<=Long.MAX_VALUE-RESULTS_WAIT_MS,
                "RESULTS_ORIGINAL_SUBMIT_TIME");
        final long ordinaryEnd=Math.min(deadline,submitted+TRANSITION_MS),pendingEnd=Math.min(deadline,submitted+RESULTS_WAIT_MS);
        final int stageBudget=Math.min(MAX_RESULTS_CAPTURES,MAX_CAPTURES-captures);
        final int ordinaryBudget=Math.min(MAX_TRANSITION_CAPTURES,stageBudget);
        need(stageBudget>0,"FRESH_CAPTURE_LIMIT");
        JSONArray pendingIds=new JSONArray();
        resultsWait=new JSONObject().put("schema","hepta.product-submitted-results-wait.v1")
                .put("child_id",submittedStep.id).put("attempt_id",returned.getString("attempt_id"))
                .put("source_observation_id",submittedStep.source.id)
                .put("returned_receipt_sha256",hash(acceptedNormalSearchReceipt))
                .put("submitted_elapsed_ms",submitted).put("ordinary_deadline_elapsed_ms",ordinaryEnd)
                .put("pending_deadline_elapsed_ms",pendingEnd).put("maximum_wait_ms",RESULTS_WAIT_MS)
                .put("maximum_captures",MAX_RESULTS_CAPTURES).put("maximum_total_captures",MAX_CAPTURES)
                .put("query_sha256",hash(plan.query)).put("source_window_id",submittedStep.source.windowId)
                .put("source_window_set_sha256",submittedStep.source.windowSetSha)
                .put("task_id_android",submittedStep.source.androidTaskId)
                .put("pending_observation_ids",pendingIds).put("input_or_model_replayed",false)
                .put("workflow_or_task_deadline_extended",false).put("grants_action_authority",false);
        publishResultsStage("RESULTS_WAIT_ENTERED",null);
        JSONObject transition=new JSONObject().put("phase",Phase.RESULTS.name()).put("exact_query_required",false)
                .put("started_elapsed_ms",started).put("original_deadline_elapsed_ms",ordinaryEnd)
                .put("maximum_captures",MAX_TRANSITION_CAPTURES).put("capture_calls",0)
                .put("selected",false).put("grants_action_authority",false);
        transitions.put(transition);
        boolean pending=false;int transitionCaptures=0;
        try{
            for(int sample=0;sample<stageBudget;sample++){
                if(!pending&&sample>=ordinaryBudget)throw new IllegalStateException("PRODUCT_SEARCH_WORKFLOW_RESULTS_PAGE_UNKNOWN_CAPTURE_LIMIT");
                final long end=pending?pendingEnd:ordinaryEnd;
                final int slots=pending?stageBudget:ordinaryBudget;
                final long span=Math.max(0,end-started-2000);
                final long due=started+(slots<=1?0:span*sample/(slots-1));
                while(true){
                    requireCurrent();long now=io.now();
                    need(now<end,pending?"RESULTS_PENDING_DEADLINE":"RESULTS_PAGE_UNKNOWN_DEADLINE");
                    if(now>=due)break;
                    io.pause(Math.min(100,due-now));
                }
                requireCurrent();need(end-io.now()>1000,
                        pending?"RESULTS_PENDING_DEADLINE_CAPTURE_RESERVE":"RESULTS_PAGE_UNKNOWN_DEADLINE_CAPTURE_RESERVE");
                need(transitionCaptures<MAX_RESULTS_CAPTURES,"RESULTS_PENDING_CAPTURE_LIMIT");
                transition.put("capture_calls",++transitionCaptures);
                Frame frame=capture(end);boolean selected=false;
                try{
                    need(io.now()<end,pending?"RESULTS_PENDING_DEADLINE":"RESULTS_PAGE_UNKNOWN_DEADLINE");
                    need(frame.started>=submitted&&frame.androidTaskId==submittedStep.source.androidTaskId,
                            "RESULTS_SAME_SUBMITTED_TASK_REQUIRED");
                    if(frame.phase==Phase.RESULTS){
                        transition.put("selected",true).put("selected_observation_id",frame.id);
                        selected=true;return frame;
                    }
                    if(frame.phase==Phase.RESULTS_PENDING){
                        need(plan.query.equals(frame.query),"RESULTS_PENDING_QUERY_CHANGED");
                        need(frame.windowId==submittedStep.source.windowId
                                &&frame.windowSetSha.equals(submittedStep.source.windowSetSha)
                                &&frame.choices.isEmpty()&&!frame.independentVerified&&!frame.queryVerified,
                                "RESULTS_PENDING_SAME_WINDOW_NO_INPUT_ROLE");
                        pendingIds.put(frame.id);pending=true;
                        transition.put("original_deadline_elapsed_ms",pendingEnd)
                                .put("maximum_captures",MAX_RESULTS_CAPTURES);
                    }else{
                        if(frame.phase==Phase.EDITOR)need(plan.query.equals(frame.query),"RESULTS_QUERY_CHANGED");
                        need(!pending,"RESULTS_PENDING_PAGE_UNKNOWN");
                    }
                }finally{if(!selected)frame.close();}
            }
            need(captures<MAX_CAPTURES,"FRESH_CAPTURE_LIMIT");
            throw new IllegalStateException(pending?"PRODUCT_SEARCH_WORKFLOW_RESULTS_PENDING_CAPTURE_LIMIT":
                    "PRODUCT_SEARCH_WORKFLOW_RESULTS_PAGE_UNKNOWN_CAPTURE_LIMIT");
        }finally{transition.put("finished_elapsed_ms",io.now());}
    }

    /** Only facts already observed by this workflow. No query, hash, account,
     * task, window, UID or device identity is copied to the diagnostic payload. */
    private void publishResultsStage(String event,Exception failure){
        if(io==null||acceptedNormalSearch==null||resultsWait==null)return;
        JSONObject receipt=null;
        try{
            String phase="UNKNOWN";
            if(reads.length()>0){
                String observed=reads.getJSONObject(reads.length()-1).optString("phase");
                for(Phase candidate:Phase.values())if(candidate.name().equals(observed))phase=observed;
            }
            JSONObject stage=new JSONObject().put("schema","hepta.product-results-stage.v1")
                    .put("event",event).put("observed_elapsed_ms",io.now())
                    .put("submitted_elapsed_ms",resultsWait.getLong("submitted_elapsed_ms"))
                    .put("ordinary_deadline_elapsed_ms",resultsWait.getLong("ordinary_deadline_elapsed_ms"))
                    .put("pending_deadline_elapsed_ms",resultsWait.getLong("pending_deadline_elapsed_ms"))
                    .put("workflow_deadline_elapsed_ms",deadline).put("task_deadline_elapsed_ms",binding.workDeadline)
                    .put("accepted_child_inputs",accepted).put("capture_calls",captures)
                    .put("last_observed_phase",phase).put("normal_search_accepted",true)
                    .put("failure_kind",failure==null?"NONE":
                        "PRODUCT_SEARCH_WORKFLOW_APP_REPORTED_DATA_ERROR".equals(code(failure))?
                        "APP_REPORTED_DATA_ERROR":"OTHER_WORKFLOW_FAILURE")
                    .put("diagnostic_only",true).put("network_observed",false)
                    .put("grants_action_authority",false).put("grants_cleanup_authority",false);
            receipt=io.publishResultsStage(binding,acceptedNormalSearch,stage);
        }catch(Exception unavailable){
            try{receipt=new JSONObject().put("event",event).put("status","UNAVAILABLE")
                    .put("failure_class",unavailable.getClass().getName()).put("diagnostic_only",true)
                    .put("network_observed",false).put("grants_action_authority",false);}
            catch(Exception ignored){/* Preserve the original task result. */}
        }
        if(receipt!=null)resultsStagePublications.put(receipt);
    }
    private Frame await(Phase phase,boolean exactQuery)throws Exception{
        final long started=io.now(),end=Math.min(deadline,started+TRANSITION_MS);
        // Keep the peer's independent twelve-read stage cap and total forty-five.
        // Spread these reads over this original window; never extend its deadline.
        final int stageBudget=Math.min(MAX_TRANSITION_CAPTURES,MAX_CAPTURES-captures);
        need(stageBudget>0,"FRESH_CAPTURE_LIMIT");
        final long sampleSpan=Math.max(0,end-started-2000);
        int transitionCaptures=0;
        JSONObject transition=new JSONObject().put("phase",phase.name()).put("exact_query_required",exactQuery)
                .put("started_elapsed_ms",started).put("original_deadline_elapsed_ms",end)
                .put("maximum_captures",MAX_TRANSITION_CAPTURES).put("capture_calls",0)
                .put("selected",false).put("grants_action_authority",false);
        transitions.put(transition);
        try{
            for(int sample=0;sample<stageBudget;sample++){
                final long due=started+(stageBudget==1?sampleSpan:sampleSpan*sample/(stageBudget-1));
                while(true){
                    requireCurrent();long now=io.now();need(now<end,"TRANSITION_DEADLINE");
                    if(now>=due)break;
                    io.pause(Math.min(100,due-now));
                }
                requireCurrent();need(end-io.now()>1000,"TRANSITION_DEADLINE");
                need(transitionCaptures<MAX_TRANSITION_CAPTURES,"TRANSITION_CAPTURE_LIMIT");
                transition.put("capture_calls",++transitionCaptures);
                Frame frame=capture(end);boolean selected=false;
                try{
                    need(io.now()<end,"TRANSITION_DEADLINE");
                    if(frame.phase==phase){
                        if(exactQuery)need(plan.query.equals(frame.query),"EXACT_TYPED_QUERY_READBACK_REQUIRED");
                        transition.put("selected",true).put("selected_observation_id",frame.id);
                        selected=true;return frame;
                    }
                }finally{if(!selected)frame.close();}
            }
            throw new IllegalStateException("PRODUCT_SEARCH_WORKFLOW_TRANSITION_CAPTURE_LIMIT");
        }finally{transition.put("finished_elapsed_ms",io.now());}
    }
    private void dispatch(Frame source,String action,Choice choice,String value,String role)throws Exception{
        int maximum=INPUTS+(initialBack?1:0);
        need(accepted<maximum&&maximum<=binding.maximumInputs
                &&dispatched==accepted+(homeChange==null?0:1)+(normalSearchChange==null?0:1),"NO_REPLAY_OR_EXTRA_INPUT");
        if(normalSearchChange!=null)need(normalSearchChange.consumed&&normalSearchReobservations==1
                &&"normal_search".equals(role)&&"click".equals(action)&&source.phase==Phase.EDITOR
                &&plan.query.equals(source.query)&&io.now()<normalSearchChange.preparationDeadline,
                "NORMAL_SEARCH_REOBSERVATION_ONLY");
        if("back".equals(action))need(initialBack&&accepted==0&&dispatched==0
                &&source.phase==Phase.UNAVAILABLE&&choice.role==Role.INITIAL_SCOPED_BACK
                &&choice.node==null&&choice.label==null&&value==null&&"initial_scoped_back".equals(role),"INITIAL_BACK_ONLY");
        else need(choice.role!=Role.INITIAL_SCOPED_BACK,"INITIAL_BACK_ACTION_REQUIRED");
        Step step=new Step(this,source,action,choice,value,role);active=step;
        io.publishClaim(step,source);requireStep(step);dispatched++;
        Returned response=io.dispatch(step,source);
        need(response!=null&&response.step==step,"FOREIGN_CHILD_RETURN");step.requireEntered();
        validateReturned(step,response.receipt);step.returned=true;accepted++;
        if(step.initialBack()){
            need(acceptedInitialBack==null&&acceptedInitialBackReceipt==null,"INITIAL_BACK_RETURN_ONCE");
            acceptedInitialBack=step;acceptedInitialBackReceipt=response.receipt.toString();
        }
        if("normal_search".equals(role)){
            need(acceptedNormalSearch==null&&acceptedNormalSearchReceipt==null,"ONE_ACCEPTED_NORMAL_SEARCH");
            acceptedNormalSearch=step;acceptedNormalSearchReceipt=response.receipt.toString();
        }
        lastObserved=Math.max(lastObserved,response.receipt.getLong("finished_elapsed_ms"));
        children.put(new JSONObject().put("child",step.evidence()).put("source",source.evidence())
                .put("returned_receipt_sha256",hash(response.receipt.toString())).put("returned_receipt",response.receipt));
        acceptedSteps.add(step);
        active=null;
    }
    /** Validates the original live returned prefix; serialized values grant no custody. */
    private String acceptedNormalSearchPrefix(Step search)throws Exception{
        int offset=initialBack?1:0,searchInputs=accepted-offset;
        need(search==active&&search.workflow==this&&search.entered&&!search.returned
                &&search.ordinal==accepted+1&&search.source.binding==binding
                &&search.source.phase==Phase.EDITOR&&plan.query.equals(search.source.query)
                &&"normal_search".equals(search.role)&&"click".equals(search.action)&&search.value==null
                &&search.node.equals(search.source.one(Role.NORMAL_SEARCH).node)
                &&acceptedNormalSearch==null&&acceptedNormalSearchReceipt==null
                &&(searchInputs==1||searchInputs==2)&&children.length()==accepted&&acceptedSteps.size()==accepted
                &&dispatched==accepted+1+(homeChange==null?0:1),"EXACT_ACCEPTED_PREFIX_BEFORE_NORMAL_SEARCH");
        JSONArray prefix=new JSONArray();
        for(int i=0;i<accepted;i++){
            Step prior=acceptedSteps.get(i);JSONObject item=children.getJSONObject(i),receipt=item.getJSONObject("returned_receipt");
            String role=i<offset?"initial_scoped_back":i==accepted-1?"query_field":"open_search";
            need(prior.workflow==this&&prior.returned&&!prior.discarded&&prior.ordinal==i+1&&prior.source.binding==binding
                    &&role.equals(prior.role)&&prior.id.equals(item.getJSONObject("child").getString("child_id"))
                    &&hash(receipt.toString()).equals(item.getString("returned_receipt_sha256")),
                    "ORIGINAL_ACCEPTED_NORMAL_SEARCH_PREFIX");
            validateReturned(prior,receipt);
            need(receipt.getString("attempt_id").matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                    &&receipt.getLong("finished_elapsed_ms")<=search.source.started
                    &&receipt.getInt("task_id_android")==search.source.androidTaskId,
                    "NORMAL_SEARCH_PREFIX_FRESH_SAME_TASK");
            if(i==accepted-1)need("type".equals(prior.action)&&plan.query.equals(prior.value)
                    &&prior.source.phase==Phase.EDITOR,"NORMAL_SEARCH_ORIGINAL_TYPED_QUERY");
            else need(i<offset?prior.initialBack():"click".equals(prior.action)
                    &&(prior.source.phase==Phase.HOME||prior.source.phase==Phase.RESULTS_ENTRY),
                    "NORMAL_SEARCH_ONLY_ORIGINAL_OPEN_OR_BACK");
            prefix.put(new JSONObject().put("child_id",prior.id).put("child_index",prior.ordinal)
                    .put("semantic_role",prior.role).put("action",prior.action)
                    .put("attempt_id",receipt.getString("attempt_id"))
                    .put("source_observation_id",prior.source.id).put("source_graph_sha256",prior.source.graphSha)
                    .put("returned_receipt_sha256",item.getString("returned_receipt_sha256"))
                    .put("finished_elapsed_ms",receipt.getLong("finished_elapsed_ms")));
        }
        return prefix.toString();
    }
    /** Retained live Step plus the immutable bytes returned through the original
     * RuntimeIO history validator. This summary is evidence, not input authority. */
    private String acceptedInitialBackPrefix(Step home)throws Exception{
        Step back=acceptedInitialBack;
        need(initialBack&&accepted==1&&dispatched==2&&children.length()==1
                &&back!=null&&acceptedInitialBackReceipt!=null&&back.workflow==this
                &&back.returned&&!back.discarded&&back.initialBack()&&back.ordinal==1
                &&back.source.phase==Phase.UNAVAILABLE&&back.source.binding==binding
                &&home==active&&home.workflow==this&&home.ordinal==2&&!home.returned
                &&home.source.binding==binding&&home.source.phase==Phase.HOME
                &&"click".equals(home.action)&&"open_search".equals(home.role),
                "EXACT_RETURNED_INITIAL_BACK_THEN_FIRST_HOME");
        JSONObject receipt=new JSONObject(acceptedInitialBackReceipt);
        validateReturned(back,receipt);
        String attempt=receipt.getString("attempt_id");
        need(attempt.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                &&receipt.getLong("finished_elapsed_ms")<=home.source.started
                &&receipt.getInt("task_id_android")==back.source.androidTaskId
                &&back.source.androidTaskId==home.source.androidTaskId
                &&children.getJSONObject(0).getJSONObject("child").getString("child_id").equals(back.id)
                &&children.getJSONObject(0).getString("returned_receipt_sha256").equals(hash(acceptedInitialBackReceipt))
                &&hash(children.getJSONObject(0).getJSONObject("returned_receipt").toString()).equals(hash(acceptedInitialBackReceipt)),
                "ORIGINAL_INITIAL_BACK_RECEIPT_AND_FRESH_HOME");
        return new JSONObject().put("schema","hepta.product-home-prior-initial-back.v1")
                .put("child_id",back.id).put("child_index",1).put("attempt_id",attempt)
                .put("source_observation_id",back.source.id).put("source_graph_sha256",back.source.graphSha)
                .put("window_set_sha256",back.source.windowSetSha).put("task_id_android",back.source.androidTaskId)
                .put("display_id",binding.displayId).put("returned_receipt_sha256",hash(acceptedInitialBackReceipt))
                .put("finished_elapsed_ms",receipt.getLong("finished_elapsed_ms"))
                .put("accepted",true).put("dispatch_attempted",true).put("input_replayed",false)
                .put("serialized_record_grants_authority",false).toString();
    }
    private void requireCurrent()throws Exception{
        need(used&&!retired&&Thread.currentThread()==thread&&io!=null,"WORKFLOW_RETIRED");io.requireCurrent(binding);
        long now=io.now();need(now>=began&&now<deadline,"WORKFLOW_DEADLINE");
    }
    private void requireFrame(Frame frame)throws Exception{
        requireCurrent();long now=io.now();
        need(frame!=null&&frame.binding==binding&&frame.started>=lastObserved&&frame.completed<=now
                &&now-frame.completed<=MAX_FRAME_AGE_MS&&observations.add(frame.id),"FRAME_STALE_OR_FOREIGN");
        lastObserved=frame.completed;
    }
    private void requireStep(Step step)throws Exception{
        requireCurrent();need(step!=null&&step.workflow==this&&active==step&&!step.returned&&!step.discarded
                &&step.ordinal==accepted+1&&step.ordinal<=INPUTS+(initialBack?1:0)
                &&step.ordinal<=binding.maximumInputs&&step.source.binding==binding
                &&io.now()>=step.source.completed&&io.now()-step.source.completed<=90000,"CHILD_RETIRED_OR_REPLAYED");
    }
    static void validateReturned(Step step,JSONObject value)throws Exception{
        ProductSearchWorkflow w=step.workflow;Binding binding=w.binding;
        need("hepta.general-app-action-attempt.v1".equals(value.getString("schema"))
                &&binding.task.equals(value.getString("task_id"))&&binding.ownerSha.equals(value.getString("owner_sha256"))
                &&binding.authorizationSha.equals(value.getString("authorization_sha256"))
                &&binding.generation.equals(value.getString("generation"))&&binding.targetSha.equals(value.getString("target_sha256"))
                &&binding.modelRun.equals(value.getString("model_run_id"))&&binding.modelReceiptSha.equals(value.getString("model_receipt_sha256"))
                &&step.source.id.equals(value.getString("observation_id"))&&step.action.equals(value.getString("action"))
                &&value.getInt("display_id")==binding.displayId&&Boolean.TRUE.equals(value.get("accepted"))
                &&Boolean.TRUE.equals(value.get("dispatch_attempted"))&&Boolean.FALSE.equals(value.get("physical_input"))
                &&Boolean.FALSE.equals(value.get("requires_human_confirmation"))&&!value.has("error")
                &&"tool_workflow".equals(value.getString("actor_kind"))&&Boolean.FALSE.equals(value.get("model_issued"))
                &&value.getLong("finished_elapsed_ms")>=step.source.completed,"CHILD_RETURN_NOT_ACCEPTED");
        JSONObject child=value.getJSONObject("tool_workflow");
        need(w.id.equals(child.getString("workflow_id"))&&step.id.equals(child.getString("child_id"))
                &&step.ordinal==child.getInt("child_index")&&w.plan.sha.equals(child.getString("proposal_sha256"))
                &&binding.modelRun.equals(child.getString("parent_model_run_id")),"CHILD_RETURN_PROVENANCE");
        if(step.initialBack()){
            need(step.source.graphSha.equals(value.getString("graph_sha256"))
                    &&step.source.windowSetSha.equals(value.getString("window_set_sha256"))
                    &&value.isNull("node_id")&&value.isNull("node_path")
                    &&"general_app_back_v6".equals(value.getString("input_route"))
                    &&Boolean.TRUE.equals(value.getJSONObject("root_back_receipt").get("ok"))
                    &&value.has("product_initial_scoped_back")&&value.has("product_initial_scoped_back_final"),
                    "INITIAL_BACK_RETURN_SOURCE");
        }else{
            boolean productHome=ProductHomeControlContinuity.CONTINUITY.equals(value.optString("target_continuity"));
            if(productHome)need("open_search".equals(step.role)&&"click".equals(step.action)
                    &&step.source.phase==Phase.HOME&&ProductHomeControlContinuity.CONTEXT.equals(
                        value.getJSONObject("product_home_entry_context").getString("schema")),"HOME_CONTROL_RETURN_DOMAIN");
            boolean dynamic=productHome||"same_live_ax_identity_and_subtree".equals(value.optString("target_continuity"));
            need(step.source.graphSha.equals(value.getString(dynamic?"source_graph_sha256":"graph_sha256"))
                    &&step.node.equals(value.getString(dynamic?"proposed_node_id":"node_id")),"CHILD_RETURN_SOURCE");
        }
        if(step.value!=null)need(hash(step.value).equals(value.getString("text_sha256"))
                &&bytes(step.value)==value.getInt("text_utf8_bytes"),"CHILD_RETURN_TEXT");
        // Production bridge additionally calls the real ActionHistory validator
        // (including final-input-read continuity) before Progress.accepted.
    }
    private JSONObject result(boolean verified,String failure)throws Exception{
        JSONObject value=new JSONObject().put("schema",SCHEMA).put("workflow_id",id).put("binding",binding.evidence()).put("plan",plan.evidence())
                .put("actor_kind","tool_workflow").put("model_decisions",1).put("child_dispatch_calls",dispatched)
                .put("accepted_child_inputs",accepted).put("maximum_inputs",INPUTS+(initialBack?1:0)).put("maximum_captures",MAX_CAPTURES)
                .put("initial_scoped_back_selected",initialBack).put("maximum_initial_scoped_back_inputs",MAX_INITIAL_BACK_INPUTS)
                .put("search_child_inputs",accepted-(initialBack&&accepted>0?1:0))
                .put("children",children).put("fresh_observations",reads).put("transitions",transitions)
                .put("maximum_captures_per_transition",MAX_TRANSITION_CAPTURES).put("goal_verified",verified).put("model_reported_complete",false)
                .put("cleanup_known",false).put("cleanup_claimed",false).put("physical_input_count",0).put("external_model_used",false)
                .put("began_elapsed_ms",began).put("deadline_elapsed_ms",deadline).put("effects_may_have_occurred",dispatched>0)
                .put("automatic_retry",false).put("failure_code",nil(failure)).put("terminal_record_grants_authority",false);
        if(resultsWait!=null)value.put("results_wait",resultsWait);
        if(resultsStagePublications.length()>0)value.put("results_stage_publications",resultsStagePublications);
        if(homeChange!=null)value.put("preclaim_home_discard",homeChange.evidence())
                .put("preclaim_home_reobservations",homeReobservations);
        if(normalSearchChange!=null)value.put("preclaim_normal_search_discard",normalSearchChange.evidence())
                .put("preclaim_normal_search_reobservations",normalSearchReobservations);
        if(homeReadiness!=null)value.put("initial_home_readiness",homeReadiness);
        return value;
    }
    private static final class FlatStrings {
        private final String raw;private int pos;
        FlatStrings(String raw){this.raw=raw;}
        java.util.Map<String,String> read(){
            java.util.Map<String,String> values=new java.util.LinkedHashMap<>();
            ws();take('{');ws();
            if(peek('}')){pos++;ws();need(pos==raw.length(),"PLAN_TRAILING_DATA");return values;}
            while(true){
                ws();String key=string();ws();take(':');ws();String value=string();
                need(!values.containsKey(key),"PLAN_DUPLICATE_FIELD");values.put(key,value);
                need(values.size()<=2,"PLAN_EXTRA_FIELD");ws();
                if(peek('}')){pos++;break;}
                take(',');
            }
            ws();need(pos==raw.length(),"PLAN_TRAILING_DATA");return values;
        }
        private String string(){
            take('"');StringBuilder out=new StringBuilder();boolean ended=false;
            while(pos<raw.length()){
                char c=raw.charAt(pos++);
                if(c=='"'){ended=true;break;}
                need(c>=0x20,"PLAN_CONTROL_CHARACTER");
                if(c=='\\'){
                    need(pos<raw.length(),"PLAN_ESCAPE");char escaped=raw.charAt(pos++);
                    switch(escaped){
                        case '"':out.append('"');break;case '\\':out.append('\\');break;case '/':out.append('/');break;
                        case 'b':out.append('\b');break;case 'f':out.append('\f');break;case 'n':out.append('\n');break;
                        case 'r':out.append('\r');break;case 't':out.append('\t');break;
                        case 'u':
                            need(pos+4<=raw.length(),"PLAN_UNICODE_ESCAPE");int number=0;
                            for(int i=0;i<4;i++){int n=Character.digit(raw.charAt(pos++),16);need(n>=0,"PLAN_UNICODE_ESCAPE");number=(number<<4)|n;}
                            out.append((char)number);break;
                        default:throw new IllegalStateException("PRODUCT_SEARCH_WORKFLOW_PLAN_ESCAPE");
                    }
                }else out.append(c);
            }
            need(ended,"PLAN_UNTERMINATED_STRING");String value=out.toString();unicode(value);return value;
        }
        private boolean peek(char c){return pos<raw.length()&&raw.charAt(pos)==c;}
        private void take(char c){need(peek(c),"PLAN_JSON_SYNTAX");pos++;}
        private void ws(){while(pos<raw.length()&&" \t\r\n".indexOf(raw.charAt(pos))>=0)pos++;}
    }

    static String hash(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    private static int bytes(String value){return value.getBytes(StandardCharsets.UTF_8).length;}
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    private static boolean digest(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static void text(String value){
        need(value!=null&&!value.isEmpty()&&!value.trim().isEmpty()&&value.length()<=2048&&bytes(value)<=4096,"PLAN_TEXT_BOUND");
        unicode(value);
        for(int i=0;i<value.length();i++){char c=value.charAt(i);need(!Character.isISOControl(c)||c=='\r'||c=='\n'||c=='\t',"PLAN_TEXT_CONTROL");}
    }
    private static void unicode(String value){
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if(Character.isHighSurrogate(c)){need(i+1<value.length()&&Character.isLowSurrogate(value.charAt(i+1)),"PLAN_UNPAIRED_SURROGATE");i++;}
            else need(!Character.isLowSurrogate(c),"PLAN_UNPAIRED_SURROGATE");
        }
    }
    private static String code(Exception failure){
        String message=failure.getMessage();
        return message!=null&&message.matches("PRODUCT_SEARCH_WORKFLOW_[A-Z0-9_]{1,100}")?message:failure.getClass().getSimpleName();
    }
    private static Object nil(String value){return value==null?JSONObject.NULL:value;}
    private static void need(boolean value,String code){if(!value)throw new IllegalStateException("PRODUCT_SEARCH_WORKFLOW_"+code);}
}
