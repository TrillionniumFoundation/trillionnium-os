package org.trillionnium.hepta.local;
import java.util.*;
import java.io.IOException;
import org.json.*;

/** HOST synthetic state-machine regression. No Android, broker, model, network or filesystem is called. */
public final class ProductResultsStageHost {
    static int cases,checks;
    static final String QUERY="PUBLIC_STAGE_CANARY_7";
    static final String OWNER="在小米商城搜索“"+QUERY+"”。";
    static final String TASK="11111111111111111111111111111111";
    static final String MODEL="22222222222222222222222222222222";
    static final String GENERATION="aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
    static final Set<String> FIELDS=new HashSet<>(Arrays.asList("schema","event","observed_elapsed_ms",
            "submitted_elapsed_ms","ordinary_deadline_elapsed_ms","pending_deadline_elapsed_ms",
            "workflow_deadline_elapsed_ms","task_deadline_elapsed_ms","accepted_child_inputs",
            "capture_calls","last_observed_phase","normal_search_accepted","failure_kind","diagnostic_only",
            "network_observed","grants_action_authority","grants_cleanup_authority"));
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static String id(int value){return String.format(Locale.ROOT,"%032x",value);}
    static String hash(String value){return ProductSearchWorkflow.hash(value);}
    static final class Port implements ProductSearchWorkflow.IO {
        final String mode;
        final ProductSearchWorkflow workflow;
        final ProductSearchWorkflow.Binding binding;
        final List<String> events=new ArrayList<>();
        final List<JSONObject> stages=new ArrayList<>();
        long clock=1000,submittedAt=-1;
        int dispatched,captures,resultCaptures,closed,terminals,stageAttempts;
        boolean rejectNormal,rejectQuery,publisherFails;
        long publisherDelay;
        JSONObject terminal;
        Port(String mode){
            this.mode=mode;
            binding=new ProductSearchWorkflow.Binding(new Object(),TASK,OWNER,GENERATION,hash("target"),
                    hash("authorization"),id(3),hash("runtime"),MODEL,hash("model-receipt"),id(4),
                    10123,1010123,77,601000,40);
            ProductSearchWorkflow.Plan plan=ProductSearchWorkflow.Plan.parse(
                    new JSONObject().put("tool","search_products").put("query",QUERY).toString());
            workflow=new ProductSearchWorkflow(binding,plan,clock);
        }
        public long now(){return clock;}
        public void requireCurrent(ProductSearchWorkflow.Binding original){
            check(original==binding,"original live binding");
        }
        public void pause(long millis){check(millis>=0&&millis<=100,"original bounded pause");clock+=millis;}
        public ProductSearchWorkflow.Frame capture(ProductSearchWorkflow.Binding original,long deadline)throws Exception{
            requireCurrent(original);
            check(deadline<=workflow.deadline&&deadline<=binding.workDeadline,"original read deadline");
            captures++;
            ProductSearchWorkflow.Phase phase;
            String query="";
            boolean verified=false;
            List<ProductSearchWorkflow.Choice> choices=new ArrayList<>();
            if(dispatched==0){
                phase=ProductSearchWorkflow.Phase.HOME;
                choices.add(new ProductSearchWorkflow.Choice(ProductSearchWorkflow.Role.OPEN_SEARCH,"n1","搜索"));
            }else if(dispatched==1){
                phase=ProductSearchWorkflow.Phase.EDITOR;
                choices.add(new ProductSearchWorkflow.Choice(ProductSearchWorkflow.Role.QUERY_FIELD,"n2","搜索词"));
                choices.add(new ProductSearchWorkflow.Choice(ProductSearchWorkflow.Role.NORMAL_SEARCH,"n3","搜索"));
            }else if(dispatched==2){
                phase=ProductSearchWorkflow.Phase.EDITOR;query=QUERY;
                choices.add(new ProductSearchWorkflow.Choice(ProductSearchWorkflow.Role.QUERY_FIELD,"n2","搜索词"));
                choices.add(new ProductSearchWorkflow.Choice(ProductSearchWorkflow.Role.NORMAL_SEARCH,"n3","搜索"));
            }else{
                resultCaptures++;
                events.add("first_or_later_results_capture");
                if("runtime-failure".equals(mode))throw new IOException("DO_NOT_PUBLISH https://private.invalid/?account=CANARY");
                query=QUERY;
                if("ordinary-unknown".equals(mode))phase=ProductSearchWorkflow.Phase.EDITOR;
                else if(("pending-success".equals(mode)||"pending-data-error".equals(mode))&&resultCaptures==1)
                    phase=ProductSearchWorkflow.Phase.RESULTS_PENDING;
                else if("data-error".equals(mode)||"pending-data-error".equals(mode))
                    phase=ProductSearchWorkflow.Phase.APP_DATA_ERROR;
                else {phase=ProductSearchWorkflow.Phase.RESULTS;verified=true;}
            }
            events.add("capture:"+phase.name());
            long start=clock;clock+=100;
            final Port owner=this;
            return new ProductSearchWorkflow.Frame(binding,id(100+captures),hash("graph-"+captures),hash("window-set"),
                    901,701,start,clock,phase,query,verified,verified,choices){
                public void close(){owner.closed++;}
            };
        }
        public void publishClaim(ProductSearchWorkflow.Step step,ProductSearchWorkflow.Frame frame)throws Exception{
            check(step.source==frame,"original claim frame");step.requireCurrent();
            events.add("claim:"+step.role);
        }
        public ProductSearchWorkflow.Returned dispatch(ProductSearchWorkflow.Step step,ProductSearchWorkflow.Frame frame)throws Exception{
            check(step.source==frame,"original dispatch frame");step.enter(frame);dispatched++;clock+=100;
            boolean accepted=!(rejectNormal&&"normal_search".equals(step.role))
                    &&!(rejectQuery&&"query_field".equals(step.role));
            JSONObject receipt=new JSONObject().put("schema","hepta.general-app-action-attempt.v1")
                    .put("task_id",binding.task).put("owner_sha256",binding.ownerSha)
                    .put("authorization_sha256",binding.authorizationSha).put("generation",binding.generation)
                    .put("target_sha256",binding.targetSha).put("model_run_id",binding.modelRun)
                    .put("model_receipt_sha256",binding.modelReceiptSha).put("observation_id",frame.id)
                    .put("action",step.action).put("display_id",binding.displayId)
                    .put("accepted",accepted).put("dispatch_attempted",true).put("physical_input",false)
                    .put("requires_human_confirmation",false).put("actor_kind","tool_workflow").put("model_issued",false)
                    .put("finished_elapsed_ms",clock).put("tool_workflow",step.evidence())
                    .put("graph_sha256",frame.graphSha).put("node_id",step.node)
                    .put("attempt_id",String.format(Locale.ROOT,"%08x-1111-2222-3333-444444444444",dispatched))
                    .put("task_id_android",frame.androidTaskId);
            if(step.value!=null)receipt.put("text_sha256",hash(step.value)).put("text_utf8_bytes",step.value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
            if("normal_search".equals(step.role)&&accepted)submittedAt=clock;
            events.add("returned:"+step.role+":"+accepted);
            return new ProductSearchWorkflow.Returned(step,receipt);
        }
        // Deliberately not @Override: the same harness also compiles against the original baseline interface.
        public JSONObject publishResultsStage(ProductSearchWorkflow.Binding original,
                ProductSearchWorkflow.Step submitted,JSONObject stage)throws Exception{
            requireCurrent(original);
            check(submitted.binding()==binding&&"normal_search".equals(submitted.role),"original accepted normal-search subject");
            check(submittedAt>=0&&dispatched==3,"no publication before accepted normal-search");
            check(stage.keySet().equals(FIELDS),"exact privacy allowlist");
            check(stage.getBoolean("normal_search_accepted"),"accepted factual predicate");
            check(stage.getLong("submitted_elapsed_ms")==submittedAt,"real accepted receipt timestamp");
            check(stage.getLong("ordinary_deadline_elapsed_ms")==Math.min(workflow.deadline,submittedAt+10000),"ordinary deadline unchanged");
            check(stage.getLong("pending_deadline_elapsed_ms")==Math.min(workflow.deadline,submittedAt+30000),"pending deadline unchanged");
            check(stage.getLong("workflow_deadline_elapsed_ms")==workflow.deadline,"workflow deadline unchanged");
            check(stage.getLong("task_deadline_elapsed_ms")==binding.workDeadline,"task deadline unchanged");
            String payload=stage.toString();
            for(String secret:new String[]{QUERY,OWNER,TASK,MODEL,GENERATION,hash(QUERY),hash(OWNER),hash("target"),
                    "https://","account","target_uid","window_id","task_id","model_run_id"})
                check(!payload.contains(secret),"no query or identity in stage: "+secret);
            check(!stage.getBoolean("network_observed")&&!stage.getBoolean("grants_action_authority")
                    &&!stage.getBoolean("grants_cleanup_authority"),"metadata is not network/input/cleanup evidence");
            stages.add(new JSONObject(payload));stageAttempts++;
            events.add("stage:"+stage.getString("event"));
            clock+=publisherDelay; // Consumes the original budget; never changes its endpoint.
            if(publisherFails)throw new IOException("PRIVATE_PUBLICATION_FAILURE_MESSAGE");
            return new JSONObject().put("event",stage.getString("event")).put("status","HOST_STUB_RECORDED");
        }
        public void publishTerminal(JSONObject result){
            terminals++;terminal=result;events.add("terminal");
        }
        JSONObject run(boolean success)throws Exception{
            JSONObject result;
            try{result=workflow.execute(this);check(success,"expected original failure");}
            catch(ProductSearchWorkflow.Failure stopped){check(!success,"unexpected original failure: "+stopped.getMessage());result=stopped.result;}
            check(result.getBoolean("goal_verified")==success,"original outcome unchanged");
            check(terminals==1,"one original terminal");
            check(workflow.deadline==121000&&binding.workDeadline==601000,"original top-level budget unchanged");
            return result;
        }
    }
    static void enteredBeforeFirstRead(Port p){
        int stage=p.events.indexOf("stage:RESULTS_WAIT_ENTERED"),read=p.events.indexOf("first_or_later_results_capture");
        check(stage>=0&&read>stage,"entry publication precedes first result capture");
        check(p.events.indexOf("returned:normal_search:true")<stage,"entry publication follows accepted normal-search");
    }
    static void failureBeforeTerminal(Port p,String kind){
        check(p.stages.size()==2,"entry plus one failure event");
        check(p.stages.get(1).optString("event").equals("FAILURE_BEFORE_CLEANUP"),"failure event name");
        check(p.stages.get(1).optString("failure_kind").equals(kind),"bounded failure enum");
        check(p.events.indexOf("stage:FAILURE_BEFORE_CLEANUP")<p.events.indexOf("terminal"),"failure publication before original terminal/Run cleanup");
    }
    interface Case {void run()throws Exception;}
    static void one(String name,Case c,JSONArray rows)throws Exception{
        int before=checks;c.run();cases++;rows.put(new JSONObject().put("case",name).put("checks",checks-before).put("passed",true));
    }
    static JSONObject productionSources()throws Exception{
        JSONObject result=new JSONObject();
        for(Class<?> type:new Class<?>[]{ProductSearchWorkflow.class,GeneralAppProductSearchTool.class,
                org.trillionnium.hepta.background.GeneralAppContract.class,ProductRequest.class,GeneralAppProductResult.class,
                GeneralAppSearchProposal.class,GeneralAppTextContract.class,ObservedTargetLabels.class,
                NativeAppGoal.class,org.trillionnium.hepta.background.ProfileIdentity.class,ProductHomeControlContinuity.class})
            result.put(type.getName(),type.getProtectionDomain().getCodeSource().getLocation().toExternalForm());
        return result;
    }
    public static void main(String[] args)throws Exception{
        JSONArray rows=new JSONArray();
        boolean fullApplication=Arrays.asList(args).contains("--full-application");
        if(Arrays.asList(args).contains("--baseline")){
            Port p=new Port("success");p.run(true);
            check(p.stages.isEmpty()&&p.stageAttempts==0,"original baseline lacks stage callback");
            System.out.println(new JSONObject().put("schema","hepta.product-results-stage-host.v1")
                    .put("baseline_missing_publication_reproduced",true).put("cases",1).put("checks",checks)
                    .put("phone_operations",0).put("model_calls",0).put("network_calls",0)
                    .put("full_application_classpath",fullApplication).put("production_code_sources",productionSources()));
            return;
        }
        one("success_order",()->{Port p=new Port("success");p.run(true);enteredBeforeFirstRead(p);
            check(p.stages.size()==1&&p.dispatched==3&&p.captures==4&&p.closed==4,"no extra input/read or failure stage");},rows);
        one("pending_then_success",()->{Port p=new Port("pending-success");JSONObject r=p.run(true);enteredBeforeFirstRead(p);
            check(p.stages.size()==1&&r.getJSONObject("results_wait").getJSONArray("pending_observation_ids").length()==1,"original pending observation retained");},rows);
        one("data_error_before_cleanup",()->{Port p=new Port("data-error");p.run(false);enteredBeforeFirstRead(p);
            failureBeforeTerminal(p,"APP_REPORTED_DATA_ERROR");check(p.dispatched==3&&p.closed==4,"no retry; error frame closed");},rows);
        one("pending_then_data_error",()->{Port p=new Port("pending-data-error");p.run(false);enteredBeforeFirstRead(p);
            failureBeforeTerminal(p,"APP_REPORTED_DATA_ERROR");check(p.resultCaptures==2,"no additional diagnostic capture");},rows);
        one("ordinary_capture_limit",()->{Port p=new Port("ordinary-unknown");JSONObject r=p.run(false);
            failureBeforeTerminal(p,"OTHER_WORKFLOW_FAILURE");check(p.resultCaptures==12,"original ordinary twelve-capture limit");
            check(r.getString("failure_code").contains("CAPTURE_LIMIT"),"original refusal survives");},rows);
        one("unaccepted_normal_has_no_stage",()->{Port p=new Port("success");p.rejectNormal=true;p.run(false);
            check(p.stages.isEmpty()&&p.resultCaptures==0,"failed normal receipt never advertises accepted stage");},rows);
        one("unaccepted_query_has_no_stage",()->{Port p=new Port("success");p.rejectQuery=true;p.run(false);
            check(p.stages.isEmpty()&&p.dispatched==2,"pre-submit failure has no stage or retry");},rows);
        one("publication_failure_does_not_fail_success",()->{Port p=new Port("success");p.publisherFails=true;JSONObject r=p.run(true);
            check(p.stageAttempts==1&&r.getJSONArray("results_stage_publications").getJSONObject(0).getString("status").equals("UNAVAILABLE"),
                    "publication failure explicitly unavailable");
            check(!r.getJSONArray("results_stage_publications").toString().contains("PRIVATE_PUBLICATION_FAILURE_MESSAGE"),"exception message not copied");},rows);
        one("publication_failure_does_not_replace_app_error",()->{Port p=new Port("data-error");p.publisherFails=true;JSONObject r=p.run(false);
            check(p.stageAttempts==2&&r.getString("failure_code").equals("PRODUCT_SEARCH_WORKFLOW_APP_REPORTED_DATA_ERROR"),"original App error survives publisher failures");},rows);
        one("publication_time_consumes_original_budget",()->{Port p=new Port("success");p.publisherDelay=1500;JSONObject r=p.run(true);
            check(p.stages.get(0).getLong("ordinary_deadline_elapsed_ms")==p.submittedAt+10000,"no diagnostic time added to deadline");
            check(r.getJSONObject("results_wait").getLong("pending_deadline_elapsed_ms")==p.submittedAt+30000,"no pending deadline extension");},rows);
        one("opaque_runtime_exception_is_redacted",()->{Port p=new Port("runtime-failure");p.run(false);
            failureBeforeTerminal(p,"OTHER_WORKFLOW_FAILURE");
            check(!new JSONArray(p.stages).toString().contains("DO_NOT_PUBLISH"),"raw runtime error omitted");},rows);
        one("workflow_replay_still_refused",()->{Port p=new Port("success");p.run(true);int before=p.stageAttempts;
            boolean refused=false;try{p.workflow.execute(p);}catch(IllegalStateException expected){refused=expected.getMessage().contains("REPLAY");}
            check(refused&&p.stageAttempts==before&&p.dispatched==3,"original one-shot workflow gate retained");},rows);
        System.out.println(new JSONObject().put("schema","hepta.product-results-stage-host.v1").put("passed",true)
                .put("cases",cases).put("checks",checks).put("rows",rows).put("phone_operations",0)
                .put("model_calls",0).put("network_calls",0).put("android_runtime_io_executed",false)
                .put("full_application_classpath",fullApplication).put("production_code_sources",productionSources())
                .put("scope",fullApplication?
                    "real ProductSearchWorkflow with complete compiled App dependencies and authored IO; App private writer is compiled but not executed":
                    "real ProductSearchWorkflow state machine with authored IO; no full application claim"));
    }
}
