package org.trillionnium.hepta.local;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.GeneralAppBudget;
import org.trillionnium.hepta.background.GeneralAppTaskIntent;

/** Historical, read-only Mini15 ordinary Note proof. No input, lease, retry or live claim is created. */
final class GeneralAppMini15NoteHistory {
    static final String PROFILE="minicpm5-moe15b-q3k-compact-r1";
    static final String PKG="com.philkes.notallyx",P="hepta.minicpm5-moe15b.";
    static boolean applies(JSONObject owner){return PROFILE.equals(owner.opt("model_profile"));}
    private final GeneralAppVerifiedNote.Source source;
    private final JSONObject owner,terminal,journal,resource;
    private final ExplicitProfileTarget target;
    private final GeneralAppNotes.Progress progress;
    private final String task,generation,ownerSha,authorization,runtime,scope;
    private final int uid,display;
    private final long created,expires,deadline;
    private final Map<String,byte[]> cache=new LinkedHashMap<>();
    private final Map<String,Model> models=new LinkedHashMap<>();
    private final Set<String> attempts=new HashSet<>(),usedModels=new HashSet<>();
    private JSONObject createReceipt;private byte[] createReceiptBytes;
    private long previous;
    private GeneralAppMini15NoteHistory(String task,int uid,GeneralAppVerifiedNote.Source source,
            byte[] ownerBytes,byte[] terminalBytes)throws Exception{
        this.task=task;this.uid=uid;this.source=source;owner=json(ownerBytes);terminal=json(terminalBytes);
        schema(owner,"hepta.general-app-task.v1");schema(terminal,"hepta.general-app-task-terminal.v1");
        eq(task,owner,"task_id");eq(task,terminal,"task_id");
        generation=s(owner,"generation");need(uuid(generation),"GENERATION");
        ownerSha=sha(utf(s(owner,"owner")));eq(ownerSha,owner,"owner_sha256");eq(ownerSha,terminal,"owner_sha256");
        eq(PROFILE,owner,"model_profile");eq(PROFILE,terminal,"model_profile");eq("npu",owner,"compute");
        no(owner,"external_model_allowed");runtime=s(owner,"runtime_generation");need(id(runtime),"RUNTIME_GENERATION");
        eq(runtime,terminal,"runtime_generation");digest(owner,"runtime_config_sha256");
        JSONObject auth=owner.getJSONObject("authorization");authorization=digest(auth,"authorization_sha256");
        eq(ownerSha,auth,"instruction_sha256");
        GeneralAppBudget budget=GeneralAppBudget.parse(s(owner,"budget_id"));
        GeneralAppTaskIntent intent=Boolean.TRUE.equals(owner.get("budget_selection_explicit"))?
                GeneralAppTaskIntent.parse(s(owner,"owner"),budget):GeneralAppTaskIntent.parse(s(owner,"owner"));
        eq(intent.sha256,owner,"intent_sha256");eq(intent.sha256,terminal,"intent_sha256");
        for(JSONObject row:new JSONObject[]{owner,terminal}){
            eq(budget.id,row,"budget_id");eq(budget.sha256,row,"budget_sha256");
            num(row,"max_model_rounds",budget.maxRounds);num(row,"lease_ttl_ms",budget.ttlMs);
        }
        target=ExplicitProfileTarget.fromWire(s(owner,"target_wire"));
        need(GeneralAppNotallyNotes.supports(target),"FIXED_NOTALLY_TARGET");eq(target.sha256,terminal,"target_sha256");
        for(String k:new String[]{"goal_verified","cleanup_known","cancellation_worker_drained","visual_capture_drained"})yes(terminal,k);
        for(String k:new String[]{"tool_workflow_complete","external_model_used","cancellation_worker_failed"})no(terminal,k);
        need(terminal.get("model_reported_complete") instanceof Boolean,"MODEL_REPORTED_TYPE");
        for(String k:new String[]{"error","notally_tool_workflow","calculator_tool_workflow","product_search_tool_workflow","calendar_date_tool"})nil(terminal,k);
        num(terminal,"physical_input_count",0);eq(generation,terminal,"generation");
        progress=new GeneralAppNotes.Progress(intent);
        need(progress.exactTask()&&!progress.writeForbidden,"EXACT_NEW_NOTE_OWNER");
        journal=taskRecord("final-journal.json");resource=taskRecord("RESOURCE-RESULT.json");
        schema(journal,"hepta.general-app-session.v2");schema(resource,"hepta.general-app-resource-terminal.v1");
        for(JSONObject row:new JSONObject[]{journal,resource}){
            eq(task,row,"task_id");eq(generation,row,"generation");eq(target.sha256,row,"target_sha256");
        }
        eq("RELEASED",journal,"state");eq(s(owner,"owner"),journal,"owner_instruction");
        eq(ownerSha,journal,"owner_sha256");eq(authorization,journal,"authorization_sha256");eq(intent.sha256,journal,"intent_sha256");
        eq(s(owner,"target_wire"),journal,"target_wire");num(journal,"owner_uid",uid);
        display=(int)n(journal,"display_id");need(display>1,"BACKGROUND_DISPLAY");
        created=n(journal,"created_elapsed_ms");expires=n(journal,"expires_elapsed_ms");deadline=expires-30000;
        need(created>=0&&expires-created==budget.ttlMs&&deadline>created,"ORIGINAL_BUDGET");previous=created;
        scope=digest(journal,"scope_sha256");eq(scope,resource,"scope_sha256");
        need(sha(Base64.getUrlDecoder().decode(s(journal,"scope_wire"))).equals(scope),"SCOPE_WIRE_HASH");
        for(String k:new String[]{"cleanup_known","display_cleanup_known","broker_exit_observed","cancellation_worker_drained"})yes(resource,k);
        num(resource,"broker_exit_code",0);num(resource,"physical_input_count",0);yes(resource,"business_goal_verified");
        nil(resource,"error");nil(resource,"display_close_error");
        need(same(resource.get("model_cleanup"),terminal.get("model_cleanup"))&&same(journal.get("model_cleanup"),terminal.get("model_cleanup")),"CLEANUP_SUMMARY_JOIN");
        JSONObject cleanup=resource.getJSONObject("cleanup");
        schema(cleanup,"hepta.profile-task-cleanup.v1");eq(generation,cleanup,"generation");eq(target.sha256,cleanup,"target_sha256");
        num(cleanup,"display_id",display);num(cleanup,"user_id",10);num(cleanup,"user_serial",10);num(cleanup,"full_uid",target.fullUid);
        for(String k:new String[]{"cleanup_known","live_tasks_absent","recents_tasks_absent"})yes(cleanup,k);
        no(cleanup,"identity_unknown");no(cleanup,"foreign_tasks_present");
    }
    static GeneralAppVerifiedNote read(String task,int uid,GeneralAppVerifiedNote.Source source,
            byte[] ownerBytes,byte[] terminalBytes)throws Exception{
        GeneralAppMini15NoteHistory h=new GeneralAppMini15NoteHistory(task,uid,source,ownerBytes,terminalBytes);
        h.verifyModels();h.verifySteps();
        return GeneralAppVerifiedNote.ordinary(task,h.generation,h.progress.title,h.progress.body,h.target,terminalBytes);
    }
    private byte[] taskBytes(String name)throws Exception{
        byte[] b=cache.get(name);if(b==null){b=source.readOrdinary(name,1048576);cache.put(name,b);}return b;
    }
    private JSONObject taskRecord(String name)throws Exception{return json(taskBytes(name));}
    private JSONObject observed(String observation)throws Exception{
        need(id(observation),"OBSERVATION_ID");byte[] raw=taskBytes("observation-"+observation+".json");JSONObject o=json(raw);
        schema(o,"hepta.general-app-observation.v1");eq(observation,o,"observation_id");common(o);
        eq(PKG,o,"package");yes(o,"complete");num(o,"physical_input_count",0);no(o,"observation_alone_grants_input");
        long a=n(o,"started_elapsed_ms"),b=n(o,"finished_elapsed_ms");
        need(created<=a&&a<=b&&b<deadline,"AX_ORIGINAL_CLOCK");
        JSONArray windows=o.getJSONArray("window_set");need(windows.length()==1,"ONE_COMPLETE_WINDOW");
        GeneralAppWindowSet checked=GeneralAppWindowSet.checked(windows,display,PKG);
        num(o,"window_id",checked.selectedId);num(o,"task_id_android",checked.task);
        need(sha(member(raw,"window_set")).equals(digest(o,"window_set_sha256")),"WINDOW_BYTES");
        byte[] w=member(raw,"window_set"),nodes=member(raw,"nodes");
        byte[] joined=new byte[w.length+1+nodes.length];System.arraycopy(w,0,joined,0,w.length);
        joined[w.length]=10;System.arraycopy(nodes,0,joined,w.length+1,nodes.length);
        need(sha(joined).equals(digest(o,"graph_sha256")),"GRAPH_BYTES");
        JSONObject before=o.getJSONObject("window_before"),after=o.getJSONObject("window_after");
        ownership(before,o);ownership(after,o);
        need(sameLeaf(before,after)&&a<=n(before,"observed_elapsed_ms")
                &&n(before,"observed_elapsed_ms")<=n(after,"observed_elapsed_ms")
                &&n(after,"observed_elapsed_ms")<=b&&b<n(after,"expires_elapsed_ms"),"AX_OWNERSHIP_BRACKET");
        JSONArray rawNodes=o.getJSONArray("nodes");need(rawNodes.length()>0&&rawNodes.length()<=2048,"COMPLETE_NODE_BOUND");
        Set<String> ids=new HashSet<>(),paths=new HashSet<>();
        for(int i=0;i<rawNodes.length();i++){JSONObject v=rawNodes.getJSONObject(i);need(ids.add(s(v,"id"))&&paths.add(s(v,"path")),"DUPLICATE_NODE");num(v,"window",checked.selectedId);}
        for(int i=0;i<rawNodes.length();i++){JSONObject v=rawNodes.getJSONObject(i);String parent=s(v,"parent");Set<String> seen=new HashSet<>();
            while(!parent.isEmpty()){need(seen.add(parent)&&seen.size()<=64,"NODE_ANCESTRY");JSONObject p=node(o,parent);need(p!=null,"NODE_PARENT");parent=s(p,"parent");}}
        return o;
    }
    private GeneralAppNotes.View view(JSONObject o)throws Exception{
        GeneralAppWindowSet windows=GeneralAppWindowSet.checked(o.getJSONArray("window_set"),display,PKG);
        GeneralAppNotes.View v=new GeneralAppNotes.View(progress,s(o,"graph_sha256"),
                s(o,"window_set_sha256"),target.sha256,windows.selectedId);
        return GeneralAppNotallyNotes.inspect(v,windows,o.getJSONArray("nodes"));
    }
    private void common(JSONObject o)throws Exception{
        eq(task,o,"task_id");eq(generation,o,"generation");eq(ownerSha,o,"owner_sha256");
        eq(authorization,o,"authorization_sha256");eq(target.sha256,o,"target_sha256");num(o,"display_id",display);
    }
    private void ownership(JSONObject p,JSONObject o)throws Exception{
        schema(p,"hepta.profile-window-ownership.v1");eq("observed_accessibility_task_id_and_fresh_privileged_leaf",p,"source");
        eq(generation,p,"generation");eq(target.sha256,p,"target_identity_sha256");
        num(p,"display_id",display);num(p,"window_id",n(o,"window_id"));num(p,"task_id",n(o,"task_id_android"));
        num(p,"user_id",10);num(p,"user_serial",target.profile.serial);num(p,"full_uid",target.fullUid);
        need(uuid(s(p,"proof_id"))&&uuid(s(p,"task_token_id"))&&n(p,"parent_task_id")>0&&n(p,"parent_task_id")!=n(p,"task_id"),"OWNED_LEAF");
        no(p,"serialized_token_is_authority");no(p,"grants_action_authority");
        long a=n(p,"observed_elapsed_ms"),b=n(p,"expires_elapsed_ms");need(a>=0&&a<b&&b-a<=10000,"OWNERSHIP_TTL");
        ByteArrayOutputStream buf=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(buf);
        for(String k:new String[]{"schema","generation","target_identity_sha256","proof_id","task_token_id"})out.writeUTF(s(p,k));
        for(String k:new String[]{"display_id","window_id","task_id","parent_task_id","user_id"})out.writeInt((int)n(p,k));
        out.writeLong(n(p,"user_serial"));out.writeInt((int)n(p,"full_uid"));out.writeLong(a);out.writeLong(b);out.flush();
        eq(sha(buf.toByteArray()),p,"proof_sha256");
    }
    private static boolean sameLeaf(JSONObject a,JSONObject b)throws Exception{
        for(String k:new String[]{"generation","target_identity_sha256","task_token_id"})if(!s(a,k).equals(s(b,k)))return false;
        for(String k:new String[]{"display_id","task_id","parent_task_id","user_id","user_serial","full_uid"})if(n(a,k)!=n(b,k))return false;
        return true;
    }
    private static JSONObject node(JSONObject o,String id)throws Exception{
        JSONArray rows=o.getJSONArray("nodes");for(int i=0;i<rows.length();i++)if(id.equals(s(rows.getJSONObject(i),"id")))return rows.getJSONObject(i);return null;
    }
    private final class Model {
        final String request,observation,grammar;final ActionDecision action;final byte[] sourceBytes;
        final long acceptedElapsed;
        Model(String request,String observation,String grammar,ActionDecision action,byte[] sourceBytes,long acceptedElapsed){
            this.request=request;this.observation=observation;this.grammar=grammar;this.action=action;this.sourceBytes=sourceBytes;this.acceptedElapsed=acceptedElapsed;
        }
    }
    private byte[] miniBytes(String worker,String name)throws Exception{
        need(id(worker),"WORKER_ID");String key="runs/"+worker+"/"+name;byte[] b=cache.get(key);
        if(b==null){b=source.readMini15(worker,name,1048576);cache.put(key,b);}return b;
    }
    private byte[] linked(String worker,String name,JSONObject ref)throws Exception{
        eq("/data/data/org.trillionnium.hepta.local/files/runs/"+worker+"/"+name,ref,"path");
        byte[] b=miniBytes(worker,name);num(ref,"bytes",b.length);eq(sha(b),ref,"sha256");return b;
    }
    private void modelBase(JSONObject v,String schema,String worker,String logical,String lease)throws Exception{
        schema(v,P+schema);eq(task,v,"task_id");eq(worker,v,"worker_generation");eq(logical,v,"logical_task_generation");
        eq(PROFILE,v,"model_profile");num(v,"app_uid",uid);num(v,"display_id",display);eq(lease,v,"display_lease_sha256");
        eq(Mini5MoePins.SOURCE_COMMIT,v,"source_commit");
        eq(Mini5MoeWorkerDescriptor.MINICPM5_MOE15B.modelSourceCommit,v,"model_source_commit");
    }
    private void verifyModels()throws Exception{
        JSONObject cleanup=terminal.getJSONObject("model_cleanup");
        for(String k:new String[]{"cleanup_known","process_started","process_exit_observed","receipt_valid"})yes(cleanup,k);
        eq(task,cleanup,"task_id");num(cleanup,"exit_code",0);
        String worker=s(cleanup,"generation");need(id(worker),"MODEL_WORKER_ID");
        byte[] aggregateBytes=miniBytes(worker,"minicpm5-moe15b-task-terminal.json");
        eq(sha(aggregateBytes),cleanup,"receipt_sha256");JSONObject aggregate=json(aggregateBytes);
        String logical=s(aggregate,"logical_task_generation");need(id(logical)&&!logical.equals(worker),"LOGICAL_GENERATION");
        String lease=digest(aggregate,"display_lease_sha256");
        modelBase(aggregate,"app-task-terminal.v1",worker,logical,lease);
        for(String k:new String[]{"process_started","process_exit_observed","cleanup_known","native_contract_valid"})yes(aggregate,k);
        for(String k:new String[]{"business_completion_verified","external_model_used","automatic_retry","automatic_restart","cross_task_reuse"})no(aggregate,k);
        num(aggregate,"actual_exit_code",0);
        JSONObject workerEnd=json(linked(worker,"minicpm5-moe15b-worker-terminal.json",aggregate.getJSONObject("worker_terminal")));
        modelBase(workerEnd,"app-worker-terminal.v1",worker,logical,lease);
        for(String k:new String[]{"process_started","direct_process_exit_observed","cleanup_known","native_terminal_valid","control_reader_created"})yes(workerEnd,k);
        nil(workerEnd,"failure");num(workerEnd,"exit_code",0);no(workerEnd,"automatic_retry");no(workerEnd,"external_model_used");
        JSONObject drain=workerEnd.getJSONObject("control_reader_drain");
        schema(drain,P+"retained-control-drain.v1");eq(task,drain,"task_id");eq(worker,drain,"worker_generation");
        yes(drain,"reader_exit_observed");yes(drain,"complete_control_stream");no(drain,"native_success_claimed");
        eq("worker control stream ended",drain,"reader_failure");
        JSONObject g=workerEnd.getJSONObject("generation_cleanup");
        schema(g,"hepta.worker-generation.app-cleanup.v1");eq(task,g,"task_id");eq(worker,g,"worker_generation");
        num(g,"app_uid",uid);yes(g,"cleanup_known");yes(g,"direct_process_exit_observed");
        yes(g,"helper_started");yes(g,"helper_exit_observed");num(g,"helper_exit_code",0);
        no(g,"helper_force_destroy_sent");no(g,"helper_currently_alive");no(g,"automatic_retry");nil(g,"error");
        WorkerGenerationProof.Expected expected=new WorkerGenerationProof.Expected(task,worker,s(g,"scope_token"),s(g,"boot_id"),uid,n(g,"app_pid"),n(g,"app_start_ticks"));
        WorkerGenerationProof.Identity identity=WorkerGenerationProof.identity(miniBytes(worker,"worker-generation.identity"),expected);
        eq(identity.sha256,g,"identity_sha256");
        String cleanupName="generation-cleanup-"+s(g,"cleanup_nonce")+".json";
        byte[] gc=miniBytes(worker,cleanupName);eq(sha(gc),g,"native_receipt_sha256");
        eq("/data/data/org.trillionnium.hepta.local/files/runs/"+worker+"/"+cleanupName,g,"native_receipt_file");
        JSONObject nativeCleanup=json(gc);need(same(nativeCleanup,g.getJSONObject("native_cleanup")),"NATIVE_CLEANUP_ORIGINAL");
        WorkerGenerationProof.bindCleanup(identity,s(g,"cleanup_nonce"),n(g,"submitted_monotonic_ns"),n(g,"deadline_monotonic_ns"),
                n(g,"finisher_submitted_monotonic_ns"),n(g,"finisher_deadline_monotonic_ns"),nativeCleanup,true,0,false);
        for(JSONObject row:new JSONObject[]{aggregate,workerEnd}){
            num(row,"finisher_submitted_monotonic_ns",n(g,"finisher_submitted_monotonic_ns"));
            num(row,"finisher_deadline_monotonic_ns",n(g,"finisher_deadline_monotonic_ns"));
        }
        Mini5MoeContract.Task protocol=new Mini5MoeContract.Task(task,worker,uid,(int)expected.appPid,display,lease,Mini5MoePins.RUNTIME_MANIFEST_SHA256);
        JSONObject launch=json(miniBytes(worker,"app-launch.json"));
        modelBase(launch,"app-launch.v1",worker,logical,lease);
        Mini5MoeWorkerDescriptor descriptor=Mini5MoeWorkerDescriptor.MINICPM5_MOE15B;
        eq(descriptor.workerSha256,launch,"worker_sha256");
        eq(descriptor.modelManifestSha256,launch,"model_manifest_sha256");
        eq(Mini5MoePins.RUNTIME_MANIFEST_SHA256,launch,"runtime_manifest_sha256");
        num(launch,"text_subset_members",descriptor.modelFiles().length);
        yes(launch,"task_timeout_is_not_deadline_extension");
        JSONArray argv=launch.getJSONArray("argv");need(argv.length()==11,"EXACT_WORKER_ARGV");
        need(argv.getString(0).startsWith("/data/app/")&&argv.getString(0).endsWith("/lib/arm64/"+descriptor.worker),"INSTALLED_PINNED_WORKER");
        String[] fixed={descriptor.workerArgument,"/data/data/org.trillionnium.hepta.local/files",worker,task,
                Long.toString(expected.appPid),Integer.toString(uid),Integer.toString(display),lease,"8192"};
        for(int i=0;i<fixed.length;i++)need(fixed[i].equals(argv.get(i+1)),"WORKER_ARGV_"+i);
        need(argv.get(10) instanceof String&&argv.getString(10).matches("[1-9][0-9]{0,5}")
                &&Long.parseLong(argv.getString(10))<=expires-created,"WORKER_ORIGINAL_TIMEOUT");
        byte[] readyBytes=miniBytes(worker,"native-ready-frame.json");
        Mini5MoeContract.ready(MobiMindContract.jsonObject(readyBytes),protocol,identity.leaderPid);
        byte[] controlBytes=linked(worker,"control.ndjson",workerEnd.getJSONObject("control_trace"));
        String[] frames=text(controlBytes).split("\n",-1);
        JSONArray rows=aggregate.getJSONArray("requests");
        need(rows.length()>0&&rows.length()<=40&&rows.length()==n(terminal,"model_rounds")
                &&frames.length==rows.length()+3&&frames[frames.length-1].isEmpty(),"REQUEST_AND_CONTROL_COUNT");
        need(same(json(utf(frames[0])),json(readyBytes)),"CONTROL_READY_ORIGINAL");
        byte[] pendingBytes=linked(logical,"minicpm5-moe15b-task-pending.json",aggregate.getJSONObject("original_pending"));
        JSONObject pendingTask=json(pendingBytes);eq(task,pendingTask,"task_id");eq(worker,pendingTask,"worker_generation");
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);String request=s(row,"request_id");need(id(request)&&!models.containsKey(request),"UNIQUE_REQUEST");
            num(row,"request_sequence",i+1);yes(row,"accepted");String prefix="requests/"+request+"/";
            byte[] appBytes=linked(worker,prefix+"app-receipt.json",row.getJSONObject("app_receipt"));JSONObject app=json(appBytes);
            modelBase(app,"app-request.v1",worker,logical,lease);eq(request,app,"request_id");num(app,"request_sequence",i+1);
            for(String k:new String[]{"native_contract_valid","worker_retained_for_same_task"})yes(app,k);
            for(String k:new String[]{"generation_cleanup_proven","external_model_used","model_output_dispatched"})no(app,k);
            String[] inNames={"prompt.txt","system.txt","grammar.gbnf","observation.json","owner.txt","display-lease.txt","app-pending.json","app-run.json"};
            String[] outNames={"receipt.json","raw.txt","formatted-prompt.txt","input-ids.json"};
            Map<String,byte[]> bytes=new LinkedHashMap<>();JSONArray ins=app.getJSONArray("original_inputs"),outs=app.getJSONArray("native_outputs");
            need(ins.length()==inNames.length&&outs.length()==outNames.length,"EXACT_MODEL_INPUTS");
            for(int k=0;k<inNames.length;k++)bytes.put(inNames[k],linked(worker,prefix+inNames[k],ins.getJSONObject(k)));
            for(int k=0;k<outNames.length;k++)bytes.put(outNames[k],linked(worker,prefix+outNames[k],outs.getJSONObject(k)));
            need(same(app.getJSONObject("native_receipt"),outs.getJSONObject(0)),"ORIGINAL_NATIVE_RECEIPT");
            need(Arrays.equals(bytes.get("owner.txt"),utf(s(owner,"owner")))&&sha(bytes.get("display-lease.txt")).equals(lease),"MODEL_OWNER_AND_DISPLAY_BYTES");
            JSONObject obs=json(bytes.get("observation.json"));common(obs);yes(obs,"complete");no(obs,"image_captured");
            String obsId=s(obs,"observation_id");need(id(obsId),"MODEL_OBSERVATION_ID");
            JSONObject pending=json(bytes.get("app-pending.json")),run=json(bytes.get("app-run.json"));
            modelBase(pending,"app-request-pending.v1",worker,logical,lease);
            eq(request,pending,"request_id");num(pending,"request_sequence",i+1);no(pending,"model_output_dispatched");
            num(pending,"original_task_deadline_elapsed_ms",deadline);
            long submitted=n(pending,"original_request_submitted_monotonic_ns"),until=n(pending,"original_request_deadline_monotonic_ns"),accepted=n(app,"accepted_monotonic_ns");
            need(submitted>0&&submitted<=accepted&&accepted<until&&until-submitted<=600000000000L,"ORIGINAL_NATIVE_DEADLINE");
            num(app,"original_request_deadline_monotonic_ns",until);
            Mini5MoeContract.Request nativeRequest=new Mini5MoeContract.Request(protocol,request,i+1,sha(bytes.get("observation.json")),
                    bytes.get("prompt.txt"),bytes.get("system.txt"),bytes.get("grammar.gbnf"),(int)n(run,"max_tokens"),n(run,"timeout_ms"));
            need(same(json(Mini5MoeContract.json(nativeRequest.message())),run),"ORIGINAL_NATIVE_RUN");
            Map<String,Object> nr=Mini5MoeContract.receipt(bytes.get("receipt.json"),nativeRequest,identity.leaderPid,
                    bytes.get("raw.txt"),bytes.get("formatted-prompt.txt"),bytes.get("input-ids.json"));
            Mini5MoeContract.done(MobiMindContract.jsonObject(utf(frames[i+1])),nativeRequest,bytes.get("receipt.json"),bytes.get("raw.txt"),
                    Mini5MoeContract.integer(nr.get("total_prompt_tokens")),Mini5MoeContract.integer(nr.get("generated_tokens")));
            JSONObject delivery=json(linked(worker,prefix+"app-delivery.json",row.getJSONObject("delivery")));
            modelBase(delivery,"app-request-delivery.v1",worker,logical,lease);eq(request,delivery,"request_id");
            yes(delivery,"success_admitted");no(delivery,"model_output_dispatched");no(delivery,"business_completion_verified");
            need(same(delivery.get("app_receipt"),row.get("app_receipt")),"ORIGINAL_APP_DELIVERY");
            JSONObject model=taskRecord("model-"+request+".json");
            schema(model,"hepta.general-app-model-response.v1");eq(task,model,"task_id");eq(request,model,"model_run_id");
            eq(runtime,model,"runtime_generation");eq(PROFILE,model,"model_profile");eq(obsId,model,"observation_id");
            eq(sha(bytes.get("grammar.gbnf")),model,"grammar_sha256");eq(sha(bytes.get("prompt.txt")),model,"prompt_sha256");
            num(model,"prompt_utf8_bytes",bytes.get("prompt.txt").length);num(model,"model_maximum_tokens",n(run,"max_tokens"));
            no(model,"image_captured");no(model,"external_model_used");eq(text(bytes.get("raw.txt")),model,"raw");
            long began=n(model,"model_request_started_elapsed_ms"),callback=n(model,"app_callback_elapsed_ms"),recorded=n(model,"app_model_record_elapsed_ms");
            need(n(obs,"finished_elapsed_ms")<=began&&began<=callback&&callback<=recorded&&recorded<deadline
                    &&callback<n(model,"original_round_deadline_elapsed_ms")
                    &&n(model,"original_round_deadline_elapsed_ms")<=n(model,"original_model_deadline_elapsed_ms")
                    &&n(model,"original_model_deadline_elapsed_ms")<=deadline,"MODEL_CALLBACK_ORIGINAL_BUDGET");
            ActionDecision action=ActionDecision.parse(text(bytes.get("raw.txt")),ActionDecision.GENERAL_APP_ACTION_SCHEMA);
            need(action.toolChildOrigin==null&&!action.visualPoint()&&PKG.equals(action.packageName)&&obsId.equals(action.observationId),"ORDINARY_MODEL_ACTION");
            models.put(request,new Model(request,obsId,sha(bytes.get("grammar.gbnf")),action,bytes.get("observation.json"),recorded));
        }
        byte[] nativeEnd=linked(worker,"minicpm5-moe15b-terminal.json",workerEnd.getJSONObject("native_terminal"));
        Map<String,Object> end=Mini5MoeContract.terminal(nativeEnd,protocol,identity.leaderPid,rows.length(),rows.length(),0);
        Mini5MoeContract.terminalFrame(MobiMindContract.jsonObject(utf(frames[rows.length()+1])),protocol,nativeEnd,(String)end.get("status"),(String)end.get("error"));
    }
    private void verifySteps()throws Exception{
        JSONArray steps=terminal.getJSONArray("steps"),rejections=terminal.getJSONArray("grounding_rejections");
        need(rejections.length()==0,"ORDINARY_HISTORY_REQUIRES_ORIGINAL_ACCEPTED_CHAIN");
        need(steps.length()>0&&steps.length()<=n(terminal,"max_model_rounds"),"STEP_BOUND");
        long lastStep=0;int inputCount=0;boolean reported=false;JSONObject doneView=null;
        for(int i=0;i<steps.length();i++){
            JSONObject step=steps.getJSONObject(i);long number=n(step,"step");
            need(number>lastStep&&number<=n(terminal,"max_model_rounds"),"STEP_ORDER");lastStep=number;
            if(Boolean.TRUE.equals(step.opt("stale_action_discarded"))){
                throw new SecurityException("MINI15_ORDINARY_NOTE_HISTORY_UNJOINED_STALE_MODEL");
            }
            String request=s(step,"model_run_id");Model model=models.get(request);
            need(model!=null&&usedModels.add(request),"ORIGINAL_MODEL_ONCE");
            eq(model.observation,step,"observation_id");eq(model.grammar,step,"grammar_sha256");
            JSONObject original=observed(model.observation);
            need(Arrays.equals(model.sourceBytes,taskBytes("observation-"+model.observation+".json")),"MODEL_AX_ORIGINAL_BYTES");
            GeneralAppNotes.View before=view(original);ActionDecision action=model.action;JSONObject effect=step.getJSONObject("effect");
            need(n(original,"started_elapsed_ms")>=previous,"ORIGINAL_ACTION_ORDER");
            eq(action.action,effect,"action");yes(effect,"accepted");
            if("wait".equals(action.action)||"done".equals(action.action)){
                no(effect,"phone_input");need(!effect.has("attempt_id"),"NONINPUT_HAS_CLAIM");
                if("done".equals(action.action)){
                    need(i==steps.length()-1&&"success".equals(action.status)&&before.verified(),"DONE_AFTER_EXACT_READBACK");
                    yes(effect,"goal_verified");yes(effect,"model_reported_complete");reported=true;doneView=original;
                }
                previous=Math.max(n(original,"finished_elapsed_ms"),model.acceptedElapsed);continue;
            }
            String attempt=s(effect,"attempt_id");need(uuid(attempt)&&attempts.add(attempt),"ATTEMPT_ONCE");
            byte[] returnedBytes=taskBytes("attempt-"+attempt+".result.json");
            JSONObject returned=json(returnedBytes),claim=taskRecord("attempt-"+attempt+".claim.json");
            need(same(returned,effect),"ORIGINAL_ACTION_RESULT");common(returned);common(claim);
            schema(returned,"hepta.general-app-action-attempt.v1");schema(claim,"hepta.general-app-action-attempt.v1");
            no(claim,"dispatch_attempted");nil(claim,"accepted");
            for(java.util.Iterator<String> keys=claim.keys();keys.hasNext();){String key=keys.next();
                if(!"dispatch_attempted".equals(key)&&!"accepted".equals(key))need(returned.has(key)&&same(claim.get(key),returned.get(key)),"ORIGINAL_CLAIM_CHANGED");}
            yes(returned,"dispatch_attempted");no(returned,"physical_input");no(returned,"requires_human_confirmation");nil(returned,"confirmation_nonce");
            need(!returned.has("error")&&!returned.has("tool_workflow")&&!returned.has("actor_kind")&&!returned.has("image_sha256"),"ORDINARY_NOT_TYPED_OR_PIXEL");
            eq(request,returned,"model_run_id");eq(model.observation,returned,"observation_id");
            eq(GeneralAppConfirmation.actionHash(action),returned,"action_sha256");
            JSONObject fresh=observed(s(returned,"fresh_observation_id"));
            need(!s(fresh,"observation_id").equals(model.observation)
                    &&n(original,"finished_elapsed_ms")<=model.acceptedElapsed
                    &&model.acceptedElapsed<=n(fresh,"started_elapsed_ms"),"FRESH_AFTER_MODEL_RETURN");
            for(String key:new String[]{"graph_sha256","window_set_sha256"})need(s(original,key).equals(s(fresh,key)),"NO_OLD_NODE_OR_CHANGED_GRAPH");
            for(String key:new String[]{"display_id","window_id","task_id_android"}){num(fresh,key,n(original,key));num(returned,key,n(fresh,key));}
            need(sameLeaf(original.getJSONObject("window_after"),fresh.getJSONObject("window_after"))
                    &&same(returned.getJSONObject("window_ownership"),fresh.getJSONObject("window_after")),"CURRENT_WINDOW_IDENTITY");
            eq(s(fresh,"graph_sha256"),returned,"graph_sha256");verifyFinalRead(returned,fresh);
            GeneralAppNotes.View current=view(fresh);GeneralAppNotes.Meaning meaning=current.meaning(action.nodeId);
            if("back".equals(action.action)){
                need(current.editor&&progress.created&&progress.newEditorObserved&&progress.titleTyped&&progress.bodyTyped
                        &&progress.titleCommitted&&!progress.leftEditor&&!progress.reopenAccepted,"SAVE_ORIGINAL_NEW_EDITOR");
                eq("general_app_back_v6",returned,"input_route");nil(returned,"node_id");nil(returned,"node_path");no(returned,"replay_allowed");
                JSONObject back=returned.getJSONObject("root_back_receipt");yes(back,"ok");yes(back,"dispatched");
                eq(generation,back,"generation");num(back,"display_id",display);eq(scope,back,"display_scope_sha256");
                eq(s(owner,"target_wire"),back,"profile_target_wire");num(back,"expires_elapsed_ms",expires);
                progress.accepted(current,null,"back",null);
            }else{
                need("click".equals(action.action)||"type".equals(action.action),"NOTE_INPUT_KIND");
                eq(s(original,"graph_sha256"),returned,"source_graph_sha256");eq(s(original,"window_set_sha256"),returned,"source_window_set_sha256");
                eq("unchanged_complete_graph",returned,"target_continuity");
                eq(action.nodeId,returned,"node_id");eq(action.nodeId,returned,"proposed_node_id");
                JSONObject node=node(fresh,action.nodeId);need(node!=null&&meaning!=null,"CURRENT_NOTE_SEMANTIC");
                eq(s(node,"path"),returned,"node_path");yes(node,"visible");yes(node,"enabled");no(node,"password");
                need(meaning.label.equals(action.nodeLabel)&&current.allows(meaning,action.action,action.text),"EXACT_PROPOSED_ROLE_AND_LABEL");
                if("click".equals(action.action)){
                    need(GeneralAppNotes.CREATE.equals(meaning.role)||GeneralAppNotes.ROW.equals(meaning.role)
                            ||GeneralAppNotes.TITLE_VALUE.equals(meaning.role)||GeneralAppNotes.BODY.equals(meaning.role),"ONLY_ORIGINAL_NOTE_CONTROLS");
                    if(GeneralAppNotes.CREATE.equals(meaning.role)){
                        need(createReceipt==null&&current.home&&!progress.created&&!progress.newEditorObserved,"ONE_ORIGINAL_CREATE");
                        createReceipt=returned;createReceiptBytes=returnedBytes;
                    }
                    progress.accepted(current,meaning,"click",null);
                }else{
                    boolean title=GeneralAppNotes.TITLE_VALUE.equals(meaning.role);
                    need(title||GeneralAppNotes.BODY.equals(meaning.role),"EXACT_NOTE_FIELD");
                    String value=title?progress.title:progress.body;
                    need(value.equals(action.text)&&current.editor&&progress.created&&progress.newEditorObserved
                            &&!progress.leftEditor&&!progress.reopenAccepted&&(title?!progress.titleTyped:!progress.bodyTyped),"NEW_NOTE_FIELD_ONLY");
                    verifyOrigin(returned,fresh);eq(sha(utf(value)),returned,"text_sha256");num(returned,"text_utf8_bytes",utf(value).length);
                    verifyEdit(returned,returnedBytes,value,title);progress.accepted(current,meaning,"type",value);
                }
            }
            previous=n(returned,"finished_elapsed_ms");inputCount++;
        }

        num(terminal,"action_attempts",inputCount);
        need(inputCount>=5&&reported==Boolean.TRUE.equals(terminal.get("model_reported_complete"))
                &&(reported||n(terminal,"model_rounds")==n(terminal,"max_model_rounds")),"ACCEPTED_ORDINARY_COMPLETION");
        need(usedModels.size()==models.size(),"EVERY_ORIGINAL_MODEL_ACCOUNTED");
        JSONObject last=observed(s(terminal,"last_observation_id"));
        need((doneView==null||!s(last,"observation_id").equals(s(doneView,"observation_id")))
                &&n(last,"started_elapsed_ms")>=previous,"INDEPENDENT_FINAL_READ");
        eq(sha(taskBytes("observation-"+s(last,"observation_id")+".json")),terminal,"last_observation_sha256");
        GeneralAppNotes.View finalView=view(last);
        need(finalView.verified()&&createReceipt!=null&&sameLeaf(createReceipt.getJSONObject("window_ownership"),last.getJSONObject("window_after")),"SAVED_REOPENED_ORIGINAL_LEAF");
        need(same(finalView.result(),terminal.getJSONObject("result_proof")),"INDEPENDENT_RESULT_PROOF");
        JSONObject end=resource.getJSONObject("cleanup");
        JSONArray owned=end.getJSONArray("owned_tasks");need(owned.length()==1,"ONE_OWNED_NOTE_LEAF");
        JSONObject leaf=owned.getJSONObject(0),proof=last.getJSONObject("window_after");
        for(String k:new String[]{"task_id","parent_task_id","user_id","user_serial","full_uid"})num(leaf,k,n(proof,k));
        eq(s(proof,"task_token_id"),leaf,"task_token_id");yes(leaf,"live_absent");yes(leaf,"recents_absent");
    }
    private void verifyFinalRead(JSONObject returned,JSONObject fresh)throws Exception{
        JSONObject r=returned.getJSONObject("final_input_read");schema(r,"hepta.general-app-final-input-read.v1");
        for(String k:new String[]{"complete","complete_graph_equality_required"})yes(r,k);
        for(String k:new String[]{"proof_renewed","input_or_model_replayed"})no(r,k);
        num(r,"graph_reads",1);num(r,"freshness_ms",2500);eq("actual_final_read_start",r,"freshness_origin");
        eq("unchanged_complete_graph",r,"target_continuity");
        for(String k:new String[]{"graph_sha256","window_set_sha256"}){
            eq(s(fresh,k),r,k);eq(s(fresh,k),r,"expected_"+k);
        }
        for(String k:new String[]{"display_id","window_id","task_id_android"})num(r,k,n(fresh,k));
        need(same(r.getJSONObject("original_window_ownership"),fresh.getJSONObject("window_after")),"UNCHANGED_FINAL_READ_PROOF");
        num(r,"original_observation_finished_elapsed_ms",n(fresh,"finished_elapsed_ms"));
        long began=n(r,"started_elapsed_ms"),ended=n(r,"finished_elapsed_ms"),inputUntil=n(r,"original_preparation_deadline_elapsed_ms");
        long readUntil=Math.min(inputUntil,n(fresh.getJSONObject("window_after"),"expires_elapsed_ms"));
        num(r,"read_deadline_elapsed_ms",readUntil);
        need(n(fresh,"finished_elapsed_ms")<=began&&began<=ended&&ended<readUntil
                &&ended-began<=2500&&inputUntil<=deadline&&ended<=n(returned,"finished_elapsed_ms")
                &&n(returned,"finished_elapsed_ms")<deadline,"FINAL_READ_ORIGINAL_BUDGET");
    }
    private void verifyOrigin(JSONObject returned,JSONObject fresh)throws Exception{
        need(createReceipt!=null&&createReceiptBytes!=null,"ORIGINAL_CREATE_REQUIRED");
        JSONObject origin=returned.getJSONObject("ordinary_notally_create");
        schema(origin,GeneralAppNotallyEditOrigin.SCHEMA);commonWithoutDisplay(origin);eq(runtime,origin,"runtime_generation");
        for(String[] pair:new String[][]{{"create_attempt_id","attempt_id"},{"create_model_run_id","model_run_id"},
                {"create_observation_id","observation_id"},{"create_prepared_observation_id","fresh_observation_id"},
                {"create_graph_sha256","graph_sha256"},{"create_window_set_sha256","source_window_set_sha256"}})
            eq(s(createReceipt,pair[1]),origin,pair[0]);
        eq(sha(createReceiptBytes),origin,"create_receipt_sha256");
        num(origin,"create_window_id",n(createReceipt,"window_id"));num(origin,"display_id",display);
        num(origin,"task_id_android",n(createReceipt,"task_id_android"));
        yes(origin,"original_return_observed");no(origin,"serialized_origin_is_authority");
        no(origin,"old_node_reused");no(origin,"grants_current_input_authority");
        need(sameLeaf(createReceipt.getJSONObject("window_ownership"),fresh.getJSONObject("window_after")),"CREATE_TO_NEW_EDITOR_LEAF");
    }
    private void commonWithoutDisplay(JSONObject o)throws Exception{
        eq(task,o,"task_id");eq(generation,o,"generation");eq(ownerSha,o,"owner_sha256");
        eq(authorization,o,"authorization_sha256");eq(target.sha256,o,"target_sha256");
    }

    private void verifyEdit(JSONObject receipt,byte[] returnedBytes,String text,boolean title)throws Exception{
        String attempt=s(receipt,"attempt_id"),field=PKG+":id/"+(title?"EnterTitle":"EnterBody"),stagedText=text+" ";
        JSONObject edit=receipt.getJSONObject("notally_text_commit");
        schema(edit,"hepta.notally-text-commit.v1");eq(field,edit,"field_resource");eq("returned",edit,"phase");
        need(!edit.has("error")&&!edit.has("failure_phase"),"EDIT_ERROR");
        for(String k:new String[]{"stage_attempted","stage_returned","stage_accepted","delete_call_attempted",
                "delete_call_returned","final_text_verified","accepted"})yes(edit,k);
        for(String k:new String[]{"model_issued_substeps","clipboard_used","ime_configuration_changed","replay_allowed"})no(edit,k);
        num(edit,"logical_type_actions",1);num(edit,"virtual_key_event_budget",2);num(edit,"virtual_key_events_accepted",2);num(edit,"physical_input_count",0);
        Object focus=edit.get("focus_attempted");need(focus instanceof Boolean&&same(focus,edit.get("focus_returned")),"EDIT_FOCUS");
        if(Boolean.TRUE.equals(focus))yes(edit,"focus_accepted");else nil(edit,"focus_accepted");
        eq("20",edit,"staged_suffix_utf8_hex");num(edit,"staged_utf16_length",stagedText.length());
        eq(sha(utf(text)),edit,"final_text_sha256");eq(sha(utf(stagedText)),edit,"staged_text_sha256");
        need(utf(text).length<4096,"EDIT_SIZE");
        JSONObject details=edit.getJSONObject("details"),initial=details.getJSONObject("initial_field"),
                staged=details.getJSONObject("staged_field"),last=details.getJSONObject("final_field");
        need(same(last,details.getJSONObject("last_field_read")),"EDIT_LAST_READ");
        long actionDeadline=n(details,"original_action_deadline_elapsed_ms");
        need(actionDeadline>0&&actionDeadline<=deadline,"EDIT_ORIGINAL_DEADLINE");
        eq(s(receipt,"graph_sha256"),details,"complete_graph_sha256_before_staging");
        long previous=0;JSONObject[] fields={initial,staged,last};String[] values={"",stagedText,text};
        for(int i=0;i<fields.length;i++){
            JSONObject v=fields[i];eq(field,v,"field_resource");eq(s(receipt,"node_id"),v,"field_node_id");eq(s(receipt,"node_path"),v,"field_node_path");
            num(v,"display_id",display);num(v,"window_id",n(receipt,"window_id"));num(v,"task_id_android",n(receipt,"task_id_android"));
            num(v,"target_uid",target.fullUid);num(v,"user_id",10);
            eq("refreshed_live_AX_handle_and_window_input_focus",v,"source");no(v,"serialized_record_grants_authority");
            need(!s(v,"class").isEmpty()&&s(v,"class").equals(s(initial,"class")),"EDIT_FIELD_CLASS");
            eq(values[i],v,"text");need(v.get("focused") instanceof Boolean&&v.get("showing_hint_text") instanceof Boolean,"EDIT_FIELD_FLAGS");
            long a=n(v,"started_elapsed_ms"),b=n(v,"finished_elapsed_ms");
            need(previous<=a&&a<=b&&b<actionDeadline,"EDIT_FIELD_CLOCK");previous=b;
            if(i>0){yes(v,"focused");no(v,"showing_hint_text");num(v,"selection_start",values[i].length());num(v,"selection_end",values[i].length());}
        }
        JSONObject finalRead=receipt.getJSONObject("final_input_read"),owned=receipt.getJSONObject("window_ownership");
        num(finalRead,"original_preparation_deadline_elapsed_ms",actionDeadline);
        need(n(finalRead,"finished_elapsed_ms")<=n(initial,"started_elapsed_ms"),"EDIT_AFTER_FINAL_READ");
        byte[] stagedWire=member(member(member(returnedBytes,"notally_text_commit"),"details"),"staged_field");
        JSONObject rpc=taskRecord("edit-rpc-"+attempt+".json");
        schema(rpc,"hepta.general-app-notally-edit-rpc.v1");eq(task,rpc,"task_id");eq(generation,rpc,"generation");eq(attempt,rpc,"attempt_id");
        num(rpc,"actual_root_peer_uid",0);nil(rpc,"error");no(rpc,"replay_allowed");
        JSONObject request=rpc.getJSONObject("request"),response=rpc.getJSONObject("response");
        num(request,"version",9);eq("general_app_notally_edit_commit",request,"op");need(uuid(s(request,"request_id")),"EDIT_REQUEST_UUID");
        eq(PKG,request,"package");num(request,"task_id",n(receipt,"task_id_android"));
        eq(field,request,"field_resource");eq(s(receipt,"node_id"),request,"field_node_id");eq(s(receipt,"node_path"),request,"field_node_path");
        eq(sha(stagedWire),request,"field_fingerprint_sha256");eq(sha(utf(text)),request,"final_text_sha256");
        eq(sha(utf(stagedText)),request,"staged_text_sha256");num(request,"staged_utf16_length",stagedText.length());
        num(request,"staged_elapsed_ms",n(staged,"finished_elapsed_ms"));
        editJoin(request,receipt,attempt);eq(s(finalRead,"window_set_sha256"),request,"window_set_sha256");
        String wire=s(request,"window_ownership_wire");need(wire.matches("[A-Za-z0-9_-]+"),"EDIT_OWNERSHIP_WIRE");
        long expectedDeadline=Math.min(Math.min(expires,actionDeadline),n(staged,"finished_elapsed_ms")+7000);
        num(request,"deadline_elapsed_ms",expectedDeadline);
        yes(response,"ok");yes(response,"dispatched");eq("ACTIVE",response,"state");eq(s(request,"request_id"),response,"request_id");
        eq(generation,response,"generation");eq(s(request,"op"),response,"operation");num(response,"display_id",display);
        eq(scope,response,"display_scope_sha256");eq(s(owner,"target_wire"),response,"profile_target_wire");num(response,"expires_elapsed_ms",expires);
        yes(response,"profile_current_identity_verified");no(response,"public_scope_admission_retired");no(response,"public_scope_closing");nil(response,"error");
        JSONObject broker=details.getJSONObject("broker");num(broker,"actual_root_peer_uid",0);
        JSONObject input=broker.getJSONObject("input");need(same(input,response.getJSONObject("general_app_edit_commit_input")),"EDIT_RESPONSE_BYTES");
        schema(input,"hepta.general-app-notally-edit-commit.v1");num(input,"input_protocol_version",9);
        eq(s(request,"op"),input,"operation");num(input,"key_code",67);yes(input,"accepted");yes(input,"attempt_consumed");
        eq("key_pair_returned_and_task_observed",input,"phase");num(input,"virtual_key_event_budget",2);
        eq("20",input,"staged_suffix_utf8_hex");num(input,"maximum_staged_age_ms",5000);
        for(String k:new String[]{"physical_input","replay_allowed","global_back_used","clipboard_used","ime_configuration_changed",
                "serialized_window_is_authority","node_focus_atomic_with_key_dispatch"})no(input,k);
        need(!input.has("first_failure")&&!input.has("listener_close_failure"),"EDIT_BROKER_FAILURE");
        editJoin(input,receipt,attempt);num(input,"display_id",display);num(input,"target_uid",target.fullUid);
        num(input,"task_id_android",n(receipt,"task_id_android"));
        for(String k:new String[]{"request_id","window_set_sha256","field_resource","field_node_id","field_node_path",
                "field_fingerprint_sha256","final_text_sha256","staged_text_sha256","staged_utf16_length","staged_elapsed_ms"})
            need(same(input.get(k),request.get(k)),"EDIT_REQUEST_RETURN_JOIN");

        JSONObject pair=input.getJSONObject("key_pair");schema(pair,"hepta.general-app-notally-edit-key-pair.v1");
        num(pair,"input_protocol_version",9);eq(s(request,"op"),pair,"operation");num(pair,"key_code",67);
        yes(pair,"attempt_consumed");eq("returned",pair,"phase");no(pair,"replay_allowed");yes(pair,"phone_input_attempted");
        for(String k:new String[]{"down_attempted","down_returned","down_accepted","up_attempted","up_returned","up_accepted"})yes(pair,k);
        editJoin(pair,receipt,attempt);eq(s(request,"request_id"),pair,"request_id");
        eq(s(request,"window_set_sha256"),pair,"window_set_sha256");num(pair,"task_id_android",n(receipt,"task_id_android"));
        String[] timeKeys={"entered_elapsed_ms","down_entered_elapsed_ms","down_returned_elapsed_ms",
                "up_entered_elapsed_ms","up_returned_elapsed_ms","finished_elapsed_ms"};
        long prior=n(staged,"finished_elapsed_ms");
        for(String k:timeKeys){long at=n(input,k);need(prior<=at,"EDIT_KEY_CLOCK");prior=at;}
        need(prior<=n(last,"started_elapsed_ms")&&n(input,"up_entered_elapsed_ms")<n(staged,"finished_elapsed_ms")+5000
                &&n(input,"up_returned_elapsed_ms")<=expectedDeadline,"EDIT_KEY_ORIGINAL_DEADLINE");
        num(input,"original_deadline_elapsed_ms",expectedDeadline);yes(input,"down_return_boolean");yes(input,"up_return_boolean");
        need(n(last,"finished_elapsed_ms")<=n(receipt,"finished_elapsed_ms")&&n(receipt,"finished_elapsed_ms")<deadline,"EDIT_RETURN_CLOCK");
        JSONObject listener=input.getJSONObject("listener_lifecycle");
        schema(listener,"hepta.window-infos-listener-lifecycle.v1");nil(listener,"failure");
        for(String k:new String[]{"registration_attempted","registration_returned","retired","unregister_attempted","unregister_returned","local_callbacks_drained"})yes(listener,k);
        for(String k:new String[]{"unregister_failed","retains_current_census","surfaceflinger_removal_queue_drain_observed"})no(listener,k);
        num(listener,"callbacks_in_flight",0);need(n(listener,"callback_arrivals")>=1,"EDIT_CALLBACK_OBSERVED");
        num(listener,"callback_finishes",n(listener,"callback_arrivals"));
        JSONObject before=input.getJSONObject("window_before"),after=input.getJSONObject("window_after");
        JSONObject obs=new JSONObject().put("window_id",n(receipt,"window_id")).put("task_id_android",n(receipt,"task_id_android"));
        ownership(before,obs);ownership(after,obs);
        need(sameLeaf(owned,before)&&sameLeaf(owned,after)
                &&n(before,"observed_elapsed_ms")<=n(after,"observed_elapsed_ms")
                &&n(after,"observed_elapsed_ms")<=n(input,"down_entered_elapsed_ms")
                &&n(input,"up_entered_elapsed_ms")<n(after,"expires_elapsed_ms"),"EDIT_ACTUAL_WINDOW_CUSTODY");
    }
    private void editJoin(JSONObject v,JSONObject receipt,String attempt)throws Exception{
        eq(generation,v,"generation");eq(attempt,v,"attempt_id");eq(task,v,"owner_task_id");eq(ownerSha,v,"owner_sha256");
        eq(s(receipt,"model_run_id"),v,"model_run_id");eq(s(receipt,"observation_id"),v,"observation_id");
        eq(s(receipt,"graph_sha256"),v,"graph_sha256");eq(target.sha256,v,"target_sha256");eq(scope,v,"display_scope_sha256");
        num(v,"window_id",n(receipt,"window_id"));
    }

    private static JSONObject json(byte[] bytes)throws Exception{
        MobiMindContract.jsonObject(bytes);return GeneralAppVerifiedNote.json(bytes);
    }
    private static String text(byte[] bytes)throws Exception{return MobiMindContract.utf8(bytes);}
    private static byte[] utf(String value){return value.getBytes(StandardCharsets.UTF_8);}
    private static String sha(byte[] bytes){return GeneralAppVerifiedNote.sha(bytes);}
    private static String s(JSONObject v,String key)throws Exception{return GeneralAppVerifiedNote.string(v,key);}
    private static long n(JSONObject v,String key)throws Exception{return GeneralAppVerifiedNote.integer(v,key);}
    private static String digest(JSONObject v,String key)throws Exception{String d=s(v,key);need(d.matches("[0-9a-f]{64}"),"DIGEST_"+key);return d;}
    private static boolean id(String v){return v!=null&&v.matches("[0-9a-f]{32}");}
    private static boolean uuid(String v){return v!=null&&v.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static void eq(String expected,JSONObject v,String key)throws Exception{need(expected!=null&&expected.equals(s(v,key)),"MATCH_"+key);}
    private static void schema(JSONObject v,String expected)throws Exception{eq(expected,v,"schema");}
    private static void num(JSONObject v,String key,long expected)throws Exception{need(n(v,key)==expected,"NUMBER_"+key);}
    private static void yes(JSONObject v,String key)throws Exception{need(Boolean.TRUE.equals(v.get(key)),"TRUE_"+key);}
    private static void no(JSONObject v,String key)throws Exception{need(Boolean.FALSE.equals(v.get(key)),"FALSE_"+key);}
    private static void nil(JSONObject v,String key)throws Exception{need(v.has(key)&&v.get(key)==JSONObject.NULL,"NULL_"+key);}
    private static boolean same(Object a,Object b)throws Exception{
        if(a instanceof JSONObject&&b instanceof JSONObject){
            JSONObject x=(JSONObject)a,y=(JSONObject)b;if(x.length()!=y.length())return false;
            for(java.util.Iterator<String> it=x.keys();it.hasNext();){String key=it.next();if(!y.has(key)||!same(x.get(key),y.get(key)))return false;}return true;
        }
        if(a instanceof JSONArray&&b instanceof JSONArray){
            JSONArray x=(JSONArray)a,y=(JSONArray)b;if(x.length()!=y.length())return false;
            for(int i=0;i<x.length();i++)if(!same(x.get(i),y.get(i)))return false;return true;
        }
        if((a instanceof Integer||a instanceof Long)&&(b instanceof Integer||b instanceof Long))return ((Number)a).longValue()==((Number)b).longValue();
        return a==JSONObject.NULL?b==JSONObject.NULL:a!=null&&a.equals(b);
    }

    /** Preserve the producer's exact nested object bytes; JSONObject key order is not a seal. */
    private static byte[] member(byte[] bytes,String wanted)throws Exception{
        String raw=text(bytes);int p=ws(raw,0);need(p<raw.length()&&raw.charAt(p++)=='{',"RAW_OBJECT");
        Set<String> seen=new HashSet<>();
        while(true){
            p=ws(raw,p);need(p<raw.length()&&raw.charAt(p)=='"',"RAW_MEMBER");
            int end=quoted(raw,p);String key=new org.json.JSONTokener(raw.substring(p,end)).nextValue().toString();
            need(seen.add(key),"RAW_DUPLICATE");p=ws(raw,end);need(p<raw.length()&&raw.charAt(p++)==':',"RAW_COLON");
            p=ws(raw,p);int begin=p;p=valueEnd(raw,p,0);
            if(wanted.equals(key))return utf(raw.substring(begin,p));
            p=ws(raw,p);need(p<raw.length()&&raw.charAt(p)==',',"RAW_MISSING_MEMBER_"+wanted);p++;
        }
    }
    private static int ws(String s,int p){while(p<s.length()&&" \t\r\n".indexOf(s.charAt(p))>=0)p++;return p;}
    private static int quoted(String s,int p){
        need(p<s.length()&&s.charAt(p++)=='"',"RAW_STRING");
        while(p<s.length()){char c=s.charAt(p++);if(c=='"')return p;if(c=='\\'){need(p<s.length(),"RAW_ESCAPE");p++;}else need(c>=32,"RAW_CONTROL");}
        throw new IllegalArgumentException("MINI15_NOTE_RAW_UNTERMINATED_STRING");
    }
    private static int valueEnd(String s,int p,int depth){
        need(depth<=64&&p<s.length(),"RAW_DEPTH");char c=s.charAt(p);
        if(c=='"')return quoted(s,p);
        if(c=='{'||c=='['){
            char close=c=='{'?'}':']';p++;
            while(true){p=ws(s,p);need(p<s.length(),"RAW_END");c=s.charAt(p);if(c==close)return p+1;
                if(c==','||c==':'){p++;continue;}p=valueEnd(s,p,depth+1);}
        }
        int start=p;while(p<s.length()&&",]} \t\r\n".indexOf(s.charAt(p))<0)p++;
        need(p>start,"RAW_PRIMITIVE");return p;
    }
    private static void need(boolean yes,String code){if(!yes)throw new IllegalArgumentException("MINI15_NOTE_"+code);}
}
