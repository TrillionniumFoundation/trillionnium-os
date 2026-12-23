package org.trillionnium.hepta.local;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;

/** Pure replay of one completed MiniCPM Mobi0510 request and its independent, unforced exit.
 * The caller supplies held private originals and separately proves background
 * absence. This class cannot dispatch, retry, grant custody or prove a saved note. */
public final class Mobi0510DrainedRecoveryProof {
    private Mobi0510DrainedRecoveryProof() {}
    private static final String PACKAGE="org.trillionnium.hepta.local";
    private static final String COMMON="schema task_id worker_generation app_uid logical_task_generation display_id display_lease_sha256 model_profile source_commit model_source_commit";
    private static final String[] MODEL_KEYS={
        "mobi_task_pending","mobi_worker_launch","mobi_control","mobi_task_terminal",
        "mobi_worker_terminal","mobi_native_terminal","generation_identity","generation_cleanup_receipt",
        "mobi_app_delivery","mobi_app_pending","mobi_app_receipt","mobi_app_run",
        "mobi_display_lease","mobi_formatted_prompt","mobi_grammar","mobi_input_ids",
        "mobi_observation","mobi_owner","mobi_prompt","mobi_raw","mobi_receipt","mobi_system"
    };

    public static void require(Map<String,byte[]> originals,String taskId,int ownerUid,
            int displayId,String backgroundGeneration,String ownerSha256)throws Exception {
        need(originals!=null&&Mobi0510Contract.id(taskId)&&ownerUid>=10000&&displayId>1
                &&uuid(backgroundGeneration)&&Mobi0510Contract.sha(ownerSha256),"immutable recovery owner required");
        for(String key:MODEL_KEYS)raw(originals,key,1024*1024);
        Map<String,Object> owner=json(originals,"owner"),result=json(originals,"result");
        eq(owner,"schema","hepta.local-owner.v1");eq(owner,"task_id",taskId);
        eq(owner,"instruction_utf8_sha256",ownerSha256);eq(owner,"external_model",Boolean.FALSE);
        byte[] ownerBytes=text(owner,"instruction").getBytes(StandardCharsets.UTF_8);
        need(Arrays.equals(ownerBytes,raw(originals,"mobi_owner",256*1024))
                &&ownerSha256.equals(hash(ownerBytes)),"complete original owner differs");
        eq(result,"task_id",taskId);eq(result,"external_model",Boolean.FALSE);num(result,"steps",1);
        for(String key:new String[]{"observation_read_worker_pending_at_terminal","action_worker_pending_at_terminal",
                "native_cancel_worker_pending_at_terminal"})eq(result,key,Boolean.FALSE);

        Map<String,Object> aggregate=json(originals,"mobi_task_terminal");
        String worker=id(aggregate,"worker_generation"),logical=id(aggregate,"logical_task_generation");
        Map<String,Object> pending=json(originals,"mobi_task_pending");String token=id(pending,"scope_token");
        Map<String,Object> model=json(originals,"step_model");String requestId=id(model,"run_id");
        need(new HashSet<String>(Arrays.asList(taskId,worker,logical,token,requestId)).size()==5,
                "task, worker, logical reservation, scope and request identities must be distinct");
        byte[] lease=raw(originals,"mobi_display_lease",4096);String leaseSha=hash(lease);
        String leaseText="hepta.mobi047.display-binding.v1\n"+field(taskId)+field(ownerSha256)
                +field(backgroundGeneration)+field(Integer.toString(displayId));
        need(Arrays.equals(lease,leaseText.getBytes(StandardCharsets.UTF_8)),"original display lease differs");

        exact(pending,COMMON+" scope_token automatic_retry automatic_restart external_model_used");
        common(pending,"hepta.mobi0510.app-task-pending.v1",taskId,worker,logical,ownerUid,0,null);
        flags(pending,false,"automatic_retry automatic_restart external_model_used");
        exact(aggregate,COMMON+" original_pending worker_terminal requests memory_samples process_started process_exit_observed actual_exit_code cleanup_known native_contract_valid business_completion_verified external_model_used automatic_retry automatic_restart cross_task_reuse full_ram_peak_measured finisher_submitted_monotonic_ns finisher_deadline_monotonic_ns");
        common(aggregate,"hepta.mobi0510.app-task-terminal.v1",taskId,worker,logical,ownerUid,displayId,leaseSha);
        flags(aggregate,true,"process_started process_exit_observed cleanup_known native_contract_valid");num(aggregate,"actual_exit_code",0);
        flags(aggregate,false,"business_completion_verified external_model_used automatic_retry automatic_restart cross_task_reuse full_ram_peak_measured");
        list(aggregate.get("memory_samples")); // Diagnostics only; no peak-memory or cleanup authority.
        Map<String,Object> session=object(result.get("model_session"));
        exact(session,"worker_generation task_id process_started process_exit_observed exit_code receipt_valid app_receipt_sha256");
        eq(session,"task_id",taskId);eq(session,"worker_generation",worker);num(session,"exit_code",0);
        flags(session,true,"process_started process_exit_observed receipt_valid");
        eq(session,"app_receipt_sha256",hash(raw(originals,"mobi_task_terminal",1024*1024)));

        Map<String,Object> launch=json(originals,"mobi_worker_launch");
        exact(launch,COMMON+" argv task_timeout_is_not_deadline_extension model_manifest_sha256 text_subset_members runtime_manifest_sha256 worker_sha256 complete_ram_peak_measured");
        common(launch,"hepta.mobi0510.app-launch.v1",taskId,worker,logical,ownerUid,displayId,leaseSha);
        eq(launch,"task_timeout_is_not_deadline_extension",Boolean.TRUE);num(launch,"text_subset_members",43);
        eq(launch,"complete_ram_peak_measured",Boolean.FALSE);
        eq(launch,"worker_sha256",Mobi0510Pins.WORKER_SHA256);
        eq(launch,"runtime_manifest_sha256",Mobi0510Pins.RUNTIME_MANIFEST_SHA256);
        eq(launch,"model_manifest_sha256",Mobi0510Pins.MODEL_MANIFEST_SHA256);
        List<?> argv=list(launch.get("argv"));need(argv.size()==11,"exact native launch argument count required");
        for(Object arg:argv)need(arg instanceof String&&((String)arg).indexOf('\0')<0,"native argument type");
        String root=(String)argv.get(2);
        need(root.equals("/data/data/"+PACKAGE+"/files")||root.equals("/data/user/0/"+PACKAGE+"/files"),
                "original launch private root required");
        String executable=(String)argv.get(0);
        need(executable.startsWith("/data/app/")&&executable.endsWith("/lib/arm64/"+Mobi0510Pins.WORKER)
                &&!executable.contains("/../")&&!executable.contains("/./")&&!executable.contains("//"),"installed native worker path required");
        long parent=decimal((String)argv.get(5));need(parent>1&&parent<=Integer.MAX_VALUE,"original App process identity required");
        need(argv.get(1).equals("--hepta-mobi0510-adaptive-task-v1")&&argv.get(3).equals(worker)&&argv.get(4).equals(taskId)
                &&argv.get(6).equals(Integer.toString(ownerUid))&&argv.get(7).equals(Integer.toString(displayId))
                &&argv.get(8).equals(leaseSha)&&argv.get(9).equals("8192")
                &&decimal((String)argv.get(10))>0&&decimal((String)argv.get(10))<=900000,"native launch owner binding differs");
        String workerRoot=root+"/runs/"+worker+"/",requestRoot=workerRoot+"requests/"+requestId+"/";
        descriptor(aggregate.get("original_pending"),root+"/runs/"+logical+"/mobi0510-task-pending.json",originals,"mobi_task_pending");
        descriptor(aggregate.get("worker_terminal"),workerRoot+"mobi0510-worker-terminal.json",originals,"mobi_worker_terminal");

        Map<String,Object> workerTerminal=json(originals,"mobi_worker_terminal");
        exact(workerTerminal,COMMON+" process_started direct_process_exit_observed exit_code cleanup_known native_terminal_valid failure native_terminal native_memory control_trace generation_cleanup finisher_submitted_monotonic_ns finisher_deadline_monotonic_ns automatic_retry external_model_used");
        common(workerTerminal,"hepta.mobi0510.app-worker-terminal.v1",taskId,worker,logical,ownerUid,displayId,leaseSha);
        flags(workerTerminal,true,"process_started direct_process_exit_observed cleanup_known native_terminal_valid");
        flags(workerTerminal,false,"automatic_retry external_model_used");num(workerTerminal,"exit_code",0);nil(workerTerminal,"failure");
        descriptor(workerTerminal.get("native_terminal"),workerRoot+"mobi0510-terminal.json",originals,"mobi_native_terminal");
        descriptor(workerTerminal.get("control_trace"),workerRoot+"control.ndjson",originals,"mobi_control");
        diagnosticDescriptor(workerTerminal.get("native_memory"),workerRoot+"memory.ndjson");
        long finishSubmitted=integer(workerTerminal,"finisher_submitted_monotonic_ns");
        long finishDeadline=integer(workerTerminal,"finisher_deadline_monotonic_ns");
        num(aggregate,"finisher_submitted_monotonic_ns",finishSubmitted);num(aggregate,"finisher_deadline_monotonic_ns",finishDeadline);
        WorkerGenerationProof.Identity identity=requireGeneration(originals,workerTerminal,taskId,worker,token,
                ownerUid,parent,workerRoot,finishSubmitted,finishDeadline);

        Mobi0510Contract.Task task=new Mobi0510Contract.Task(taskId,worker,ownerUid,(int)parent,displayId,leaseSha,Mobi0510Pins.RUNTIME_MANIFEST_SHA256);
        List<Map<String,Object>> frames=control(raw(originals,"mobi_control",3*(Mobi0510Contract.FRAME_LIMIT+1)));
        Mobi0510Contract.ready(frames.get(0),task,identity.leaderPid);
        Map<String,Object> run=json(originals,"mobi_app_run");
        Mobi0510Contract.Request request=new Mobi0510Contract.Request(task,requestId,1,
                hash(raw(originals,"mobi_observation",1024*1024)),raw(originals,"mobi_prompt",256*1024),
                raw(originals,"mobi_system",128*1024),raw(originals,"mobi_grammar",64*1024),
                positiveInt(run,"max_tokens"),integer(run,"timeout_ms"));
        need(same(run,request.message()),"complete original RUN differs");
        Map<String,Object> receipt=Mobi0510Contract.receipt(raw(originals,"mobi_receipt",65536),request,identity.leaderPid,
                raw(originals,"mobi_raw",1024*1024),raw(originals,"mobi_formatted_prompt",512*1024),raw(originals,"mobi_input_ids",128*1024));
        Mobi0510Contract.done(frames.get(1),request,raw(originals,"mobi_receipt",65536),raw(originals,"mobi_raw",1024*1024),
                integer(receipt,"total_prompt_tokens"),integer(receipt,"generated_tokens"));
        Map<String,Object> nativeTerminal=Mobi0510Contract.terminal(raw(originals,"mobi_native_terminal",65536),task,identity.leaderPid,1,1,0);
        eq(nativeTerminal,"status","closed");eq(nativeTerminal,"error","");
        Mobi0510Contract.terminalFrame(frames.get(2),task,raw(originals,"mobi_native_terminal",65536),"closed","");

        Map<String,Object> requestPending=json(originals,"mobi_app_pending"),app=json(originals,"mobi_app_receipt"),delivery=json(originals,"mobi_app_delivery");
        exact(requestPending,COMMON+" request_id request_sequence original_request_submitted_monotonic_ns original_request_deadline_monotonic_ns original_task_deadline_elapsed_ms model_output_dispatched");
        common(requestPending,"hepta.mobi0510.app-request-pending.v1",taskId,worker,logical,ownerUid,displayId,leaseSha);
        exact(app,COMMON+" request_id request_sequence native_receipt original_inputs native_outputs original_request_deadline_monotonic_ns accepted_monotonic_ns native_contract_valid worker_retained_for_same_task generation_cleanup_proven external_model_used model_output_dispatched");
        common(app,"hepta.mobi0510.app-request.v1",taskId,worker,logical,ownerUid,displayId,leaseSha);
        exact(delivery,COMMON+" request_id app_receipt success_admitted model_output_dispatched business_completion_verified");
        common(delivery,"hepta.mobi0510.app-request-delivery.v1",taskId,worker,logical,ownerUid,displayId,leaseSha);
        for(Map<String,Object> row:Arrays.asList(requestPending,app,delivery))eq(row,"request_id",requestId);
        num(requestPending,"request_sequence",1);num(app,"request_sequence",1);eq(requestPending,"model_output_dispatched",Boolean.FALSE);
        flags(app,true,"native_contract_valid worker_retained_for_same_task");
        flags(app,false,"generation_cleanup_proven external_model_used model_output_dispatched");
        eq(delivery,"success_admitted",Boolean.TRUE);flags(delivery,false,"model_output_dispatched business_completion_verified");
        descriptor(app.get("native_receipt"),requestRoot+"receipt.json",originals,"mobi_receipt");
        descriptor(delivery.get("app_receipt"),requestRoot+"app-receipt.json",originals,"mobi_app_receipt");
        descriptors(app.get("original_inputs"),requestRoot,originals,
                "mobi_prompt mobi_system mobi_grammar mobi_observation mobi_owner mobi_display_lease mobi_app_pending mobi_app_run",
                "prompt.txt system.txt grammar.gbnf observation.json owner.txt display-lease.txt app-pending.json app-run.json");
        descriptors(app.get("native_outputs"),requestRoot,originals,
                "mobi_receipt mobi_raw mobi_formatted_prompt mobi_input_ids","receipt.json raw.txt formatted-prompt.txt input-ids.json");
        List<?> requests=list(aggregate.get("requests"));need(requests.size()==1,"one complete original model request required");
        Map<String,Object> admitted=object(requests.get(0));exact(admitted,"request_id request_sequence accepted app_receipt delivery");
        eq(admitted,"request_id",requestId);num(admitted,"request_sequence",1);eq(admitted,"accepted",Boolean.TRUE);
        descriptor(admitted.get("app_receipt"),requestRoot+"app-receipt.json",originals,"mobi_app_receipt");
        descriptor(admitted.get("delivery"),requestRoot+"app-delivery.json",originals,"mobi_app_delivery");
        long submitted=integer(requestPending,"original_request_submitted_monotonic_ns"),deadline=integer(requestPending,"original_request_deadline_monotonic_ns");
        long accepted=integer(app,"accepted_monotonic_ns");num(app,"original_request_deadline_monotonic_ns",deadline);
        need(submitted>0&&deadline>submitted&&deadline-submitted<=240000000000L
                &&request.timeoutMillis<=(deadline-submitted)/1000000L&&accepted>=submitted&&accepted<=deadline
                &&finishSubmitted>=accepted,"request delivery or finisher outside original monotonic ordering");
        requireModelBinding(originals,model,requestId,ownerSha256,displayId,backgroundGeneration,
                request,integer(requestPending,"original_task_deadline_elapsed_ms"));
    }

    private static WorkerGenerationProof.Identity requireGeneration(Map<String,byte[]> originals,Map<String,Object> terminal,
            String task,String worker,String token,int uid,long parent,String root,long submitted,long deadline)throws Exception {
        Map<String,Object> g=object(terminal.get("generation_cleanup"));
        eq(g,"schema","hepta.worker-generation.app-cleanup.v1");eq(g,"task_id",task);eq(g,"worker_generation",worker);
        eq(g,"scope_token",token);num(g,"app_uid",uid);num(g,"app_pid",parent);
        flags(g,true,"cleanup_known descendant_force_known direct_process_exit_observed generation_unforced helper_exit_observed helper_started");
        flags(g,false,"automatic_retry descendant_force_used helper_currently_alive helper_force_destroy_sent");
        num(g,"helper_exit_code",0);num(g,"helper_finalization_reserve_ns",WorkerGenerationProof.FINALIZATION_RESERVE_NANOS);
        eq(g,"scope","pinned_sdk_inheriting_process_group_and_generation_markers");nil(g,"error");
        num(g,"finisher_submitted_monotonic_ns",submitted);num(g,"finisher_deadline_monotonic_ns",deadline);
        String nonce=id(g,"cleanup_nonce");
        eq(g,"identity_file",root+"worker-generation.identity");eq(g,"native_receipt_file",root+"generation-cleanup-"+nonce+".json");
        byte[] identityRaw=raw(originals,"generation_identity",WorkerGenerationProof.IDENTITY_LIMIT);
        byte[] cleanupRaw=raw(originals,"generation_cleanup_receipt",WorkerGenerationProof.RECEIPT_LIMIT);
        eq(g,"identity_sha256",hash(identityRaw));eq(g,"native_receipt_sha256",hash(cleanupRaw));
        WorkerGenerationProof.Expected expected=new WorkerGenerationProof.Expected(task,worker,token,text(g,"boot_id"),uid,parent,integer(g,"app_start_ticks"));
        WorkerGenerationProof.Identity identity=WorkerGenerationProof.identity(identityRaw,expected);
        Map<String,Object> cleanup=MobiMindContract.jsonObject(cleanupRaw);
        JSONObject original=new JSONObject(MobiMindContract.utf8(cleanupRaw));
        JSONObject verified=WorkerGenerationProof.bindCleanup(identity,nonce,integer(g,"submitted_monotonic_ns"),
                integer(g,"deadline_monotonic_ns"),submitted,deadline,original,true,Integer.valueOf(0),false);
        need(same(cleanup,g.get("native_cleanup"))&&same(cleanup,MobiMindContract.jsonObject(verified.toString().getBytes(StandardCharsets.UTF_8))),
                "independent generation cleanup copy differs");
        need(WorkerGenerationProof.boundForceAttempts(identity,nonce,original)==0,"generation force audit differs");
        num(cleanup,"term_attempts",0);num(cleanup,"kill_attempts",0);
        need(list(cleanup.get("targets")).isEmpty(),"unforced original generation required");
        need(integer(cleanup,"empty_readbacks")>=3&&list(cleanup.get("group_presence_observations")).size()>=3,
                "three independent original generation absence reads required");
        return identity;
    }

    private static void requireModelBinding(Map<String,byte[]> originals,Map<String,Object> model,String requestId,
            String ownerSha,int display,String generation,Mobi0510Contract.Request request,long taskDeadline)throws Exception {
        eq(model,"original_instruction_sha256",ownerSha);eq(model,"raw_text",MobiMindContract.utf8(raw(originals,"mobi_raw",1024*1024)));
        String observation=id(model,"observation_id");Map<String,Object> observed=json(originals,"mobi_observation");
        eq(observed,"observation_id",observation);need(integer(observed,"captured_elapsed_ms")>0
                &&taskDeadline>integer(observed,"captured_elapsed_ms"),"original task observation deadline differs");
        Map<String,Object> background=object(observed.get("background_session"));eq(background,"mode","background");
        eq(background,"generation",generation);num(background,"display_id",display);eq(background,"main_display_fallback",Boolean.FALSE);
        num(object(observed.get("window")),"display_id",display);
        eq(object(background.get("owner_task_selection")),"owner_sha256",ownerSha);
        Map<String,Object> budget=json(originals,"step_budget");eq(budget,"schema","hepta.local-prompt-budget.v2");
        eq(budget,"model_profile","minicpm47-35b-a3b-mobi047");eq(budget,"grammar_sha256",request.grammarSha);
        eq(budget,"grammar_observation_id",observation);num(budget,"generation_tokens",request.maximumTokens);num(budget,"context_tokens",8192);
        eq(budget,"original_instruction_unchanged",Boolean.TRUE);eq(budget,"image_sent_to_model",Boolean.FALSE);
        ActionDecision decision=ActionDecision.parse(MobiMindContract.utf8(raw(originals,"mobi_raw",1024*1024)),text(budget,"grammar_schema"));
        need(observation.equals(decision.observationId)&&"notes.create".equals(decision.action),"original parsed model action differs");
        Map<String,Object> action=json(originals,"step_action");eq(action,"model_run_id",requestId);eq(action,"model_issued",Boolean.TRUE);
        need(same(action.get("action"),MobiMindContract.jsonObject(raw(originals,"mobi_raw",1024*1024))),"complete controller model action differs");
    }

    private static List<Map<String,Object>> control(byte[] raw)throws Exception {
        List<Map<String,Object>> frames=new ArrayList<Map<String,Object>>();int start=0;
        for(int i=0;i<raw.length;i++) {
            if(raw[i]=='\n') { need(i>start&&frames.size()<3,"one READY, DONE and terminal required");
                frames.add(Mobi0510Contract.frame(Arrays.copyOfRange(raw,start,i)));start=i+1; }
            else need((raw[i]&255)>=32,"original control trace contains a control character");
        }
        need(start==raw.length&&frames.size()==3,"complete three-frame control stream required");return frames;
    }
    private static void descriptors(Object value,String root,Map<String,byte[]> originals,String names,String files)throws Exception {
        List<?> refs=list(value);String[] keys=names.split(" "),paths=files.split(" ");need(refs.size()==keys.length,"complete ordered original references required");
        for(int i=0;i<keys.length;i++)descriptor(refs.get(i),root+paths[i],originals,keys[i]);
    }
    private static void descriptor(Object value,String path,Map<String,byte[]> originals,String key)throws Exception {
        Map<String,Object> ref=object(value);exact(ref,"path bytes sha256");eq(ref,"path",path);
        byte[] bytes=raw(originals,key,1024*1024);num(ref,"bytes",bytes.length);eq(ref,"sha256",hash(bytes));
    }
    private static void diagnosticDescriptor(Object value,String path)throws Exception {
        Map<String,Object> ref=object(value);exact(ref,"path bytes sha256");eq(ref,"path",path);
        need(integer(ref,"bytes")>0&&integer(ref,"bytes")<=8*1024*1024&&Mobi0510Contract.sha(text(ref,"sha256")),"bounded diagnostic descriptor required");
    }
    private static void common(Map<String,Object> value,String schema,String task,String worker,String logical,int uid,int display,String lease)throws Exception {
        eq(value,"schema",schema);eq(value,"task_id",task);eq(value,"worker_generation",worker);eq(value,"logical_task_generation",logical);
        eq(value,"model_profile",ModelProfile.MOBI047_35B.id);eq(value,"source_commit",Mobi0510Pins.SOURCE_COMMIT);
        eq(value,"model_source_commit",Mobi0510Pins.MODEL_SOURCE_COMMIT);
        num(value,"app_uid",uid);num(value,"display_id",display);if(lease==null)nil(value,"display_lease_sha256");else eq(value,"display_lease_sha256",lease);
    }
    private static String field(String value){return value.getBytes(StandardCharsets.UTF_8).length+":"+value+"\n";}
    private static boolean uuid(String v){return v!=null&&v.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static byte[] raw(Map<String,byte[]> originals,String key,int limit)throws IOException {
        byte[] value=originals.get(key);need(value!=null&&value.length>0&&value.length<=limit,"complete bounded original required: "+key);return value;
    }
    private static Map<String,Object> json(Map<String,byte[]> originals,String key)throws Exception {return MobiMindContract.jsonObject(raw(originals,key,1024*1024));}
    private static Map<String,Object> object(Object value)throws IOException {
        need(value instanceof Map,"typed object required");Map<?,?> source=(Map<?,?>)value;
        java.util.LinkedHashMap<String,Object> result=new java.util.LinkedHashMap<String,Object>();
        for(Map.Entry<?,?> entry:source.entrySet()){need(entry.getKey() instanceof String,"string object key required");result.put((String)entry.getKey(),entry.getValue());}return result;
    }
    private static List<?> list(Object value)throws IOException {need(value instanceof List,"typed list required");return (List<?>)value;}
    private static String text(Map<String,Object> value,String key)throws IOException {Object s=value.get(key);need(s instanceof String,"typed string required: "+key);return (String)s;}
    private static String id(Map<String,Object> value,String key)throws IOException {String s=text(value,key);need(Mobi0510Contract.id(s),"original identity required: "+key);return s;}
    private static long integer(Map<String,Object> value,String key)throws IOException {Object n=value.get(key);need(n instanceof Long||n instanceof Integer,"typed integer required: "+key);return ((Number)n).longValue();}
    private static int positiveInt(Map<String,Object> value,String key)throws IOException {long n=integer(value,key);need(n>0&&n<=Integer.MAX_VALUE,"bounded positive integer required: "+key);return (int)n;}
    private static long decimal(String s)throws IOException {need(s.matches("[1-9][0-9]{0,18}"),"canonical positive launch integer required");try{return Long.parseLong(s);}catch(NumberFormatException e){throw new IOException("launch integer range",e);}}
    private static void num(Map<String,Object> value,String key,long n)throws IOException {need(integer(value,key)==n,"integer binding differs: "+key);}
    private static void nil(Map<String,Object> value,String key)throws IOException {need(value.containsKey(key)&&value.get(key)==null,"original null field required: "+key);}
    private static void eq(Map<String,Object> value,String key,Object expected)throws IOException {need(expected!=null&&expected.equals(value.get(key)),"original field differs: "+key);}
    private static void flags(Map<String,Object> value,boolean expected,String fields)throws IOException {for(String key:fields.split(" "))eq(value,key,Boolean.valueOf(expected));}
    private static void exact(Map<String,Object> value,String fields)throws IOException {Set<String> names=new HashSet<String>(Arrays.asList(fields.split(" ")));need(value.keySet().equals(names),"closed original field set differs");}
    private static String hash(byte[] raw){return Mobi0510Contract.hash(raw);}
    private static boolean same(Object a,Object b) {
        if(a==null||b==null)return a==b;
        if((a instanceof Long||a instanceof Integer)&&(b instanceof Long||b instanceof Integer))return ((Number)a).longValue()==((Number)b).longValue();
        if(a instanceof Map&&b instanceof Map){Map<?,?> x=(Map<?,?>)a,y=(Map<?,?>)b;if(!x.keySet().equals(y.keySet()))return false;
            for(Object key:x.keySet())if(!same(x.get(key),y.get(key)))return false;return true;}
        if(a instanceof List&&b instanceof List){List<?> x=(List<?>)a,y=(List<?>)b;if(x.size()!=y.size())return false;
            for(int i=0;i<x.size();i++)if(!same(x.get(i),y.get(i)))return false;return true;}
        return a.equals(b);
    }
    private static void need(boolean value,String reason)throws IOException {if(!value)throw new IOException(reason);}
}
