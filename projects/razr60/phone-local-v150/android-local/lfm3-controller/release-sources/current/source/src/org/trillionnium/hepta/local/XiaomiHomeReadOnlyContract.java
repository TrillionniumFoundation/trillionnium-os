package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** One literal, model-free diagnostic. Serialized records never grant input authority. */
final class XiaomiHomeReadOnlyContract {
    static final String OWNER="在小米商城的工作资料后台实例中只读查看初始画面。只允许打开应用、等待。不要启动模型，不要点击、输入、滚动或返回，不执行商品查询。";
    static final String SCHEMA="hepta.xiaomi-home-readonly-observation.v1";
    static final String FILE="xiaomi-home-readonly.json";
    static final int MAX_PNG_BYTES=8*1024*1024;
    static boolean recognizes(String owner){return OWNER.equals(owner);}
    static void requireProfile(ProfileTarget target){
        need(target!=null&&ProfileTarget.XIAOMI.equals(target.packageName)
                &&target.profile.userId==10&&target.profile.serial==10L&&target.profile.parentUserId==0,
                "EXACT_XIAOMI_WORK_PROFILE_REQUIRED");
    }

    static final String REQUEST_SCHEMA="hepta.xiaomi-home-readonly-request.v1";
    static final String CURRENT_REQUEST="xiaomi-home-current.json";
    private static Request preparing;
    static JSONObject validateRequest(JSONObject value)throws Exception{
        need(value!=null&&REQUEST_SCHEMA.equals(value.getString("schema"))
                &&value.getString("request_id").matches("[0-9a-f]{32}")&&recognizes(value.getString("owner"))
                &&GeneralAppContract.sha(OWNER.getBytes(StandardCharsets.UTF_8)).equals(value.getString("owner_sha256"))
                &&GeneralAppContract.sha(value.getString("request_id").getBytes(StandardCharsets.US_ASCII)).equals(value.getString("nonce_sha256"))
                &&value.getInt("app_uid")==10481&&"user_button".equals(value.getString("origin"))
                &&value.getLong("created_elapsed_ms")>=0&&value.getLong("updated_elapsed_ms")>=value.getLong("created_elapsed_ms")
                &&Boolean.FALSE.equals(value.get("model_requested"))&&Boolean.FALSE.equals(value.get("business_requested"))
                &&Boolean.FALSE.equals(value.get("grants_dispatch"))&&Boolean.FALSE.equals(value.get("automatic_retry")),"REQUEST_IDENTITY");
        String phase=value.getString("phase");Object attempted=value.get("schedule_attempted"),accepted=value.get("schedule_accepted");
        need(value.get("no_inner_request_dispatched") instanceof Boolean,"REQUEST_NO_DISPATCH_TYPE");
        boolean noDispatch=Boolean.TRUE.equals(value.get("no_inner_request_dispatched"));
        need(("PREPARING".equals(phase)&&Boolean.FALSE.equals(attempted)&&accepted==JSONObject.NULL&&!noDispatch)
                ||("SCHEDULE_SUBMITTING".equals(phase)&&Boolean.TRUE.equals(attempted)&&accepted==JSONObject.NULL&&!noDispatch)
                ||("SCHEDULE_SUBMITTED".equals(phase)&&Boolean.TRUE.equals(attempted)&&Boolean.TRUE.equals(accepted)&&!noDispatch)
                ||("NOT_STARTED".equals(phase)&&attempted instanceof Boolean&&Boolean.FALSE.equals(accepted)&&noDispatch)
                ||("UNKNOWN".equals(phase)&&Boolean.TRUE.equals(attempted)&&accepted==JSONObject.NULL&&!noDispatch),"REQUEST_PHASE");
        return value;
    }
    static synchronized Request beginRequest(android.content.Context context)throws Exception{
        if(preparing!=null)throw new IllegalStateException("已有小米只读准备尚未结束");
        Request value=new Request(context);preparing=value;return value;
    }
    /** Preparation evidence only; the original schedule/authorization still owns every effect. */
    static final class Request {
        final QualificationScopeConfig.FilesRoot root;
        final java.io.File controlRoot,history;
        final String id,nonceSha256;final long created;
        private String phase="PREPARING";private boolean attempted;private int sequence;
        Request(android.content.Context context)throws Exception{
            root=new QualificationScopeConfig.FilesRoot(context);
            controlRoot=MobiMindPrivateFiles.directory(new java.io.File(root.path,"control-tasks"),false);
            java.io.File requests=MobiMindPrivateFiles.directory(new java.io.File(controlRoot,"xiaomi-home-requests"),false);
            id=java.util.UUID.randomUUID().toString().replace("-","");
            nonceSha256=GeneralAppContract.sha(id.getBytes(StandardCharsets.US_ASCII));created=android.os.SystemClock.elapsedRealtime();
            history=MobiMindPrivateFiles.directory(new java.io.File(requests,id),true);
            MobiMindPrivateFiles.syncDirectory(requests);MobiMindPrivateFiles.syncDirectory(controlRoot);
            publish(context,JSONObject.NULL,false,null);
        }
        synchronized void submitting(android.content.Context context)throws Exception{
            need("PREPARING".equals(phase),"REQUEST_SUBMIT_ONCE");attempted=true;phase="SCHEDULE_SUBMITTING";
            publish(context,JSONObject.NULL,false,null);
        }
        synchronized void submitted(android.content.Context context)throws Exception{
            need("SCHEDULE_SUBMITTING".equals(phase),"REQUEST_SUBMITTED_ONCE");phase="SCHEDULE_SUBMITTED";
            try{publish(context,Boolean.TRUE,false,null);}finally{retirePreparation();}
        }
        synchronized void notStarted(android.content.Context context,String detail,boolean scheduleReturnedFalse)throws Exception{
            need("PREPARING".equals(phase)||("SCHEDULE_SUBMITTING".equals(phase)&&scheduleReturnedFalse),"REQUEST_NO_DISPATCH_ORIGINAL_RETURN_REQUIRED");
            phase="NOT_STARTED";try{publish(context,Boolean.FALSE,true,detail);}finally{retirePreparation();}
        }
        synchronized void unknown(android.content.Context context,String detail)throws Exception{
            need(attempted&&("SCHEDULE_SUBMITTING".equals(phase)||"SCHEDULE_SUBMITTED".equals(phase)),"REQUEST_UNKNOWN_AFTER_SUBMIT_ONLY");
            phase="UNKNOWN";try{publish(context,JSONObject.NULL,false,detail);}finally{retirePreparation();}
        }
        synchronized void failed(android.content.Context context,String detail)throws Exception{
            if(!attempted)notStarted(context,detail,false);else unknown(context,detail);
        }
        private void retirePreparation(){synchronized(XiaomiHomeReadOnlyContract.class){if(preparing==this)preparing=null;}}
        private void publish(android.content.Context context,Object accepted,boolean noDispatch,String detail)throws Exception{
            root.unchanged(context);
            JSONObject value=new JSONObject().put("schema",REQUEST_SCHEMA).put("request_id",id).put("nonce_sha256",nonceSha256)
                    .put("owner",OWNER).put("owner_sha256",GeneralAppContract.sha(OWNER.getBytes(StandardCharsets.UTF_8)))
                    .put("app_uid",android.os.Process.myUid()).put("origin","user_button").put("created_elapsed_ms",created)
                    .put("updated_elapsed_ms",android.os.SystemClock.elapsedRealtime()).put("phase",phase)
                    .put("schedule_attempted",attempted).put("schedule_accepted",accepted).put("no_inner_request_dispatched",noDispatch)
                    .put("model_requested",false).put("business_requested",false).put("grants_dispatch",false).put("automatic_retry",false)
                    .put("failure",detail==null?JSONObject.NULL:detail);
            validateRequest(value);byte[] bytes=value.toString(2).getBytes(StandardCharsets.UTF_8);
            MobiMindPrivateFiles.writeNew(new java.io.File(history,String.format(java.util.Locale.ROOT,"%02d-%s.json",sequence++,phase)),bytes);
            java.io.File current=new java.io.File(controlRoot,CURRENT_REQUEST);
            MobiMindPrivateFiles.Read previous=MobiMindPrivateFiles.exists(current)?MobiMindPrivateFiles.read(current,16384,true):null;
            if(previous!=null&&sequence>1){
                JSONObject old=validateRequest(new JSONObject(new String(previous.bytes,StandardCharsets.UTF_8)));
                need(id.equals(old.getString("request_id")),"REQUEST_CURRENT_CHANGED");
            }
            java.io.File temporary=new java.io.File(controlRoot,"xiaomi-home-current-"+java.util.UUID.randomUUID().toString().replace("-","")+".tmp");
            MobiMindPrivateFiles.writeNew(temporary,bytes);
            if(previous!=null)previous.unchangedPath();else need(!MobiMindPrivateFiles.exists(current),"REQUEST_CURRENT_APPEARED");
            root.unchanged(context);android.system.Os.rename(temporary.getPath(),current.getPath());
            MobiMindPrivateFiles.syncDirectory(controlRoot);root.unchanged(context);
        }
    }
    static JSONObject currentRequest(android.content.Context context)throws Exception{
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);
        java.io.File control=MobiMindPrivateFiles.directory(new java.io.File(root.path,"control-tasks"),false);
        MobiMindPrivateFiles.Read raw=MobiMindPrivateFiles.read(new java.io.File(control,CURRENT_REQUEST),16384,true);
        JSONObject value=validateRequest(new JSONObject(new String(raw.bytes,StandardCharsets.UTF_8)));
        need(Boolean.TRUE.equals(value.get("schedule_attempted"))&&!Boolean.FALSE.equals(value.get("schedule_accepted")),"REQUEST_NOT_SUBMITTED");
        raw.unchangedPath();root.unchanged(context);return value;
    }

    static JSONObject validateCapture(JSONObject record,byte[] png)throws Exception{
        need(record!=null&&SCHEMA.equals(record.getString("schema"))&&recognizes(record.getString("owner"))
                &&GeneralAppContract.sha(OWNER.getBytes(StandardCharsets.UTF_8)).equals(record.getString("owner_sha256")),
                "ORIGINAL_LITERAL_OWNER_REQUIRED");
        JSONObject request=validateRequest(record.getJSONObject("request"));
        need(Boolean.TRUE.equals(request.get("schedule_attempted"))&&!Boolean.FALSE.equals(request.get("schedule_accepted"))
                &&request.getLong("created_elapsed_ms")<=record.getLong("started_elapsed_ms"),"CAPTURE_REQUEST_BINDING");
        ProfileTarget target=ProfileTarget.fromWire(record.getString("profile_target_wire"));requireProfile(target);
        WindowOwnership window=WindowOwnership.fromWire(record.getString("window_ownership_wire"),target);
        JSONObject observation=record.getJSONObject("observation"),image=record.getJSONObject("screenshot");
        JSONObject capture=observation.getJSONObject("capture"),collection=observation.getJSONObject("collection");
        JSONObject originalWindow=observation.getJSONObject("background_session").getJSONObject("actual_profile_window");
        String task=record.getString("task_id"),generation=record.getString("background_generation");
        int display=record.getInt("display_id"),width=observation.getInt("screen_width"),height=observation.getInt("screen_height");
        long verifiedAt=record.getLong("capture_verified_elapsed_ms");
        need(record.getLong("started_elapsed_ms")<=observation.getLong("captured_elapsed_ms")
                &&observation.getLong("captured_elapsed_ms")<=verifiedAt&&verifiedAt<record.getLong("original_task_deadline_elapsed_ms"),
                "ORIGINAL_READ_CLOCK_REQUIRED");
        window.requireMatches(target,generation,display,observation.getInt("window_id"),window.taskId,verifiedAt);
        need(task.matches("[0-9a-f]{32}")&&display>1&&generation.equals(window.generation)
                &&display==window.displayId&&target.sha256.equals(record.getString("target_sha256"))
                &&ProfileTarget.XIAOMI.equals(observation.getString("package"))
                &&observation.getInt("window_id")==window.windowId
                &&observation.getJSONObject("window").getInt("display_id")==display
                &&observation.getJSONObject("background_session").getInt("display_id")==display
                &&generation.equals(observation.getJSONObject("background_session").getString("generation"))
                &&window.sha256.equals(originalWindow.getString("proof_sha256"))
                &&window.taskId==originalWindow.getInt("task_id")&&window.parentTaskId==originalWindow.getInt("parent_task_id")
                &&window.fullUid==originalWindow.getInt("full_uid")&&window.taskTokenId.equals(originalWindow.getString("task_token_id")),
                "OWNED_WINDOW_TASK_AND_PROFILE_REQUIRED");
        need(ObservationCaptureEvidence.PIXELS.equals(observation.getString("capture_kind"))
                &&width>0&&height>0&&(long)width*height<=16L*1024*1024
                &&png!=null&&png.length>24&&png.length<=MAX_PNG_BYTES&&image.getInt("bytes")==png.length
                &&image.getString("file").matches("[A-Za-z0-9][A-Za-z0-9._-]{0,159}\\.png")
                &&!image.getString("file").contains("..")&&image.getInt("width")==width&&image.getInt("height")==height
                &&GeneralAppContract.sha(png).equals(image.getString("sha256"))
                &&image.getString("sha256").equals(observation.getString("screen_sha256")),
                "ORIGINAL_OWNED_PNG_REQUIRED");
        int[] signature={137,80,78,71,13,10,26,10};
        for(int i=0;i<signature.length;i++)need((png[i]&255)==signature[i],"PNG_HEADER");
        need(png[12]=='I'&&png[13]=='H'&&png[14]=='D'&&png[15]=='R'
                &&u32(png,16)==width&&u32(png,20)==height,"PNG_DIMENSIONS");
        need("hepta.observation-capture.v1".equals(capture.getString("schema"))
                &&capture.getLong("capture_requested_elapsed_ms")==observation.getLong("captured_elapsed_ms")
                &&Boolean.FALSE.equals(capture.get("publication_refreshes_capture_age"))
                &&Boolean.FALSE.equals(capture.get("grants_action_authority"))
                &&Boolean.FALSE.equals(capture.get("business_completion_verified")),"ORIGINAL_CAPTURE_CLOCK_REQUIRED");
        need(Boolean.FALSE.equals(observation.get("nodes_truncated"))
                &&"hepta.observation-collection.v1".equals(collection.getString("schema"))
                &&collection.getInt("retained_nodes")==observation.getJSONArray("nodes").length()
                &&collection.getInt("retained_nodes")<=512&&collection.getInt("pending_nodes_at_stop")==0
                &&collection.getInt("child_slots_omitted_by_traversal_limit")==0
                &&collection.getInt("nodes_omitted_by_node_limit")==0&&collection.getInt("nodes_omitted_by_text_limit")==0
                &&collection.getJSONArray("truncation_reasons").length()==0,"COMPLETE_ORIGINAL_AX_REQUIRED");
        need(Boolean.FALSE.equals(record.get("model_requested"))&&record.getInt("native_model_requests")==0
                &&record.getInt("target_app_touch_input_attempts")==0&&record.getInt("business_steps")==0
                &&Boolean.FALSE.equals(record.get("grants_dispatch"))&&Boolean.FALSE.equals(record.get("business_verified"))
                &&Boolean.FALSE.equals(record.get("homepage_semantics_verified"))
                &&Boolean.FALSE.equals(record.get("resumed_activity_observed"))
                &&Boolean.FALSE.equals(record.get("cleanup_claimed")),"READONLY_DIAGNOSTIC_ONLY");
        return new JSONObject().put("screenshot_verified",true).put("complete_ax_verified",true)
                .put("activity_task_ownership_verified",true).put("business_verified",false)
                .put("model_requested",false).put("target_app_touch_input_attempts",0).put("cleanup_claimed",false);
    }
    private static long u32(byte[] value,int at){return ((long)(value[at]&255)<<24)|((long)(value[at+1]&255)<<16)
            |((long)(value[at+2]&255)<<8)|(value[at+3]&255);}

    /** Presentation and original error metadata only. Failure and cleanup stay untouched. */
    static JSONObject productFailureDetail(Throwable original,JSONObject workflow,JSONArray readiness,
            String task,String generation,String targetSha,int actions){
        if(!(original instanceof ProductSearchWorkflow.Failure)||workflow==null||readiness==null)return null;
        try{
            JSONObject binding=workflow.getJSONObject("binding");
            String error=original.getMessage();
            if(error==null||!error.matches("PRODUCT_SEARCH_WORKFLOW_STOPPED_[A-Za-z0-9_]{1,160}")
                    ||!task.equals(binding.getString("task_id"))||!generation.equals(binding.getString("generation"))
                    ||!targetSha.equals(binding.getString("target_sha256")))return null;
            JSONArray chain=new JSONArray();IdentityHashMap<Throwable,Boolean> seen=new IdentityHashMap<>();
            Throwable cause=original.getCause();String deepest=null;
            for(int n=0;cause!=null&&n<8&&!seen.containsKey(cause);n++){
                seen.put(cause,Boolean.TRUE);String code=cause.getMessage();
                if(code==null||!code.matches("[A-Z][A-Z0-9_]{0,159}"))code=null;
                chain.put(new JSONObject().put("class",cause.getClass().getName()).put("code",code==null?JSONObject.NULL:code));
                deepest=code;cause=cause.getCause();
            }
            JSONObject detail=new JSONObject().put("schema","hepta.product-search-failure-detail.v1")
                    .put("task_id",task).put("generation",generation).put("target_sha256",targetSha)
                    .put("original_error",error).put("cause_chain",chain).put("cause_chain_complete",cause==null)
                    .put("deepest_code",cause==null&&deepest!=null?deepest:JSONObject.NULL)
                    .put("display_only",true).put("grants_action_authority",false).put("business_verified",false);
            String user=deepest==null||cause!=null?"商品查询失败，原始错误与清理状态保留。":"底层原因："+deepest+"。";
            if(cause==null&&"GENERAL_APP_COMPLETE_GRAPH_BOUND".equals(deepest)&&actions==0
                    &&workflow.getInt("child_dispatch_calls")==0&&workflow.getInt("accepted_child_inputs")==0
                    &&Boolean.FALSE.equals(workflow.get("effects_may_have_occurred"))
                    &&workflow.getJSONArray("children").length()==0&&workflow.getJSONArray("fresh_observations").length()==0
                    &&readiness.length()>0){
                JSONObject last=readiness.getJSONObject(readiness.length()-1),timing=last.getJSONObject("capture_timing");
                int loading=last.getInt("loading_only_observations_discarded"),reads=timing.getInt("read_attempts");
                if("hepta.general-app-observation-readiness.v1".equals(last.getString("schema"))
                        &&"pinned_product_empty_home_shell".equals(last.getString("content_pending_kind"))
                        &&deepest.equals(last.getString("last_failure_code"))&&Boolean.FALSE.equals(last.get("ready"))
                        &&Boolean.FALSE.equals(last.get("original_deadlines_extended"))
                        &&Boolean.FALSE.equals(last.get("model_or_input_replayed"))
                        &&Boolean.TRUE.equals(last.get("read_only"))&&last.getInt("stale_reads_discarded")==0
                        &&loading>0&&loading<32&&reads==loading+1&&reads<=32
                        &&Boolean.TRUE.equals(timing.get("clock_valid"))&&Boolean.TRUE.equals(timing.get("sequence_valid"))
                        &&Boolean.FALSE.equals(timing.get("last_attempt_all_stages_returned"))){
                    detail.put("home_content_pending",true).put("completed_loading_observations",loading)
                            .put("capture_read_attempts",reads).put("last_read_complete",false)
                            .put("source_readiness_index",readiness.length()-1);
                    user="小米商城首页内容尚未就绪，本次商品查询没有派发输入。已取得"+loading
                            +"次完整但仅含占位内容的观察；第"+reads+"次读取未完成。底层原因："+deepest+"。";
                }
            }
            return detail.put("user_message",user);
        }catch(Exception unavailable){return null;} // Optional diagnostics never replace the original exception.
    }

    /** Optional presentation from this Run's already-persisted terminal snapshot.
     * It never reclassifies a workflow phase or creates a retry/input permission. */
    static JSONObject productFailureDetail(Throwable original,JSONObject workflow,JSONArray readiness,
            String task,String generation,String targetSha,int actions,
            GeneralAppSession.LastObservation.Snapshot terminalObservation){
        JSONObject previous=productFailureDetail(original,workflow,readiness,task,generation,targetSha,actions);
        if(previous==null||terminalObservation==null)return previous;
        try{
            String code="PRODUCT_SEARCH_WORKFLOW_RESULTS_PENDING_PAGE_UNKNOWN";
            if(!code.equals(previous.optString("deepest_code"))||!previous.getBoolean("cause_chain_complete")
                    ||!code.equals(workflow.getString("failure_code")))return previous;
            JSONObject binding=workflow.getJSONObject("binding"),observed=terminalObservation.copy();
            need(ProductSearchWorkflow.SCHEMA.equals(workflow.getString("schema"))
                    &&ProductSearchWorkflow.PACKAGE.equals(binding.getString("target_package"))
                    &&ProductSearchWorkflow.PACKAGE.equals(observed.getString("package"))
                    &&!workflow.getBoolean("goal_verified")&&!observed.getBoolean("goal_verified")
                    &&!workflow.getBoolean("automatic_retry")&&!workflow.getBoolean("terminal_record_grants_authority")
                    &&observed.getBoolean("complete")&&!observed.getBoolean("observation_alone_grants_input")
                    &&"complete_unchanged_graph".equals(observed.getString("graph_consistency"))
                    &&workflow.getInt("physical_input_count")==0&&observed.getInt("physical_input_count")==0,
                    "ERROR_PRESENTATION_SCOPE");
            for(String key:new String[]{"task_id","generation","owner_sha256","authorization_sha256","target_sha256"})
                need(binding.getString(key).equals(observed.getString(key)),"ERROR_PRESENTATION_IDENTITY");
            JSONArray reads=workflow.getJSONArray("fresh_observations"),children=workflow.getJSONArray("children");
            JSONObject last=reads.getJSONObject(reads.length()-1),prior=reads.getJSONObject(reads.length()-2);
            need(reads.length()<=ProductSearchWorkflow.MAX_CAPTURES&&actions==children.length()
                    &&actions==workflow.getInt("child_dispatch_calls")&&actions==workflow.getInt("accepted_child_inputs")
                    &&actions>=ProductSearchWorkflow.INPUTS&&actions<=ProductSearchWorkflow.MAX_INPUTS_WITH_INITIAL_BACK
                    &&"RESULTS_PENDING".equals(prior.getString("phase"))&&"UNAVAILABLE".equals(last.getString("phase"))
                    &&!last.getBoolean("independently_verified")&&!last.getBoolean("this_task_submitted_query_verified"),
                    "ERROR_PRESENTATION_LAST_FAILED_READ");
            for(String key:new String[]{"observation_id","graph_sha256","window_set_sha256"})
                need(last.getString(key).equals(observed.getString(key)),"ERROR_PRESENTATION_READ_MATCH");
            int display=observed.getInt("display_id"),window=observed.getInt("window_id"),androidTask=observed.getInt("task_id_android");
            long started=observed.getLong("started_elapsed_ms"),finished=observed.getLong("finished_elapsed_ms");
            need(display>1&&display==binding.getInt("display_id")&&window>=0&&window==last.getInt("window_id")
                    &&androidTask>0&&androidTask==last.getInt("task_id_android")
                    &&started==last.getLong("started_elapsed_ms")&&finished==last.getLong("completed_elapsed_ms")
                    &&terminalObservation.id.equals(last.getString("observation_id"))&&terminalObservation.finished==finished
                    &&finished>=started&&finished-started<=ProductSearchWorkflow.MAX_FRAME_AGE_MS,
                    "ERROR_PRESENTATION_RECORDED_FRAME");
            JSONObject wait=workflow.getJSONObject("results_wait");
            JSONArray pending=wait.getJSONArray("pending_observation_ids");
            need("hepta.product-submitted-results-wait.v1".equals(wait.getString("schema"))
                    &&pending.length()>0&&pending.getString(pending.length()-1).equals(prior.getString("observation_id"))
                    &&wait.getInt("task_id_android")==androidTask&&!wait.getBoolean("input_or_model_replayed")
                    &&!wait.getBoolean("workflow_or_task_deadline_extended")&&!wait.getBoolean("grants_action_authority")
                    &&started>=wait.getLong("submitted_elapsed_ms")&&finished<=wait.getLong("pending_deadline_elapsed_ms")
                    &&finished<=workflow.getLong("deadline_elapsed_ms")&&finished<binding.getLong("original_work_deadline"),
                    "ERROR_PRESENTATION_ORIGINAL_WAIT");
            JSONObject before=observed.getJSONObject("window_before"),after=observed.getJSONObject("window_after");
            for(JSONObject ownership:new JSONObject[]{before,after})
                need(generation.equals(ownership.getString("generation"))&&targetSha.equals(ownership.getString("target_identity_sha256"))
                        &&ownership.getInt("display_id")==display&&ownership.getInt("window_id")==window
                        &&ownership.getInt("task_id")==androidTask&&ownership.getInt("parent_task_id")>0
                        &&ownership.getInt("full_uid")==binding.getInt("target_uid")
                        &&ownership.getLong("observed_elapsed_ms")>=started&&ownership.getLong("observed_elapsed_ms")<=finished
                        &&ownership.getLong("expires_elapsed_ms")>finished,"ERROR_PRESENTATION_RECORDED_OWNERSHIP");
            need(before.getString("task_token_id").equals(after.getString("task_token_id"))
                    &&before.getInt("parent_task_id")==after.getInt("parent_task_id"),"ERROR_PRESENTATION_SAME_RECORDED_TASK");
            String message=exactRecordedDataError(observed,display,window,androidTask);
            JSONObject detail=new JSONObject(previous.toString());
            detail.put("app_error_observation",new JSONObject().put("schema","hepta.product-app-error-observation.v1")
                    .put("kind","xiaomi_data_error_dialog").put("package",ProductSearchWorkflow.PACKAGE).put("message",message)
                    .put("observation_id",terminalObservation.id).put("observation_sha256",terminalObservation.sha256)
                    .put("graph_sha256",observed.getString("graph_sha256")).put("window_set_sha256",observed.getString("window_set_sha256"))
                    .put("display_id",display).put("window_id",window).put("task_id_android",androidTask)
                    .put("finished_elapsed_ms",finished).put("display_only",true).put("grants_action_authority",false)
                    .put("business_verified",false).put("network_cause_verified",false).put("automatic_retry",false));
            return detail.put("user_message","小米商城显示“"+message+"”。本次查询未取得可核验的商品结果；具体网络或服务原因尚未确认，原始错误与清理状态保留。");
        }catch(Exception unavailable){return previous;}
    }
    private static String exactRecordedDataError(JSONObject observed,int display,int window,int task)throws Exception{
        JSONArray rows=observed.getJSONArray("nodes"),windows=observed.getJSONArray("window_set");
        need(rows.length()==2&&windows.length()==1&&observed.getJSONArray("click_nodes").length()==0
                &&observed.getJSONArray("editable_nodes").length()==0&&observed.getJSONObject("action_policy").length()==0,
                "ERROR_PRESENTATION_EXACT_DIALOG");
        CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
        CtripFlightFields.Node root=tree.path("0"),message=tree.path("0/0");
        need(root.parent.isEmpty()&&root.children==1&&root.resource.isEmpty()&&root.text.isEmpty()
                &&"android.widget.FrameLayout".equals(root.clazz)&&root.left>=0&&root.top>=0
                &&root.right>root.left&&root.right<=8192&&root.bottom>root.top&&root.bottom<=8192
                &&root.id.equals(message.parent)&&message.children==0&&message.within(root)
                &&"android.widget.TextView".equals(message.clazz)&&"com.xiaomi.shop:id/title".equals(message.resource)
                &&"数据错误，请检查网络是否正常".equals(message.text),"ERROR_PRESENTATION_LITERAL_DIALOG");
        int[][] expected={{4,8,64,16908342},{4,8,64,256,512,131072,16908342}};
        for(int i=0;i<2;i++){
            JSONObject raw=rows.getJSONObject(i);
            need((i==0?root.id:message.id).equals(raw.getString("id"))&&raw.getBoolean("visible")
                    &&raw.getBoolean("enabled")&&raw.getString("description").isEmpty()&&raw.getString("hint").isEmpty(),
                    "ERROR_PRESENTATION_VISIBLE_LITERAL");
            for(String field:new String[]{"showing_hint_text","clickable","editable","password","scrollable",
                    "heading","collection","focused","selected","checkable","checked"})
                need(!raw.getBoolean(field),"ERROR_PRESENTATION_NON_INTERACTIVE");
            JSONArray actions=raw.getJSONArray("actions");need(actions.length()==expected[i].length,"ERROR_PRESENTATION_ACTIONS");
            for(int j=0;j<expected[i].length;j++)need(actions.getInt(j)==expected[i][j],"ERROR_PRESENTATION_ACTIONS");
        }
        JSONObject w=windows.getJSONObject(0);
        need(w.getInt("display")==display&&w.getInt("id")==window&&w.getInt("task")==task
                &&w.getInt("type")==1&&w.getInt("layer")==0&&w.getInt("root_window")==window
                &&w.getBoolean("focused")&&w.getBoolean("root_refreshed")&&w.getString("title").isEmpty()
                &&ProductSearchWorkflow.PACKAGE.equals(w.getString("package"))
                &&(root.left+" "+root.top+" "+root.right+" "+root.bottom).equals(w.getString("bounds")),
                "ERROR_PRESENTATION_RECORDED_WINDOW");
        w.getBoolean("active");return message.text;
    }
    private static void need(boolean value,String reason){if(!value)throw new IllegalArgumentException("XIAOMI_HOME_READONLY_"+reason);}
}
