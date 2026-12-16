package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.trillionnium.hepta.background.ProfileTarget;

/** Data-only mapping of an actual visual model click on its offered HOME search
 * entry to the same navigation intent. It grants no Android node or dispatch;
 * the service still requires its private original publication and fresh C/D. */
final class NativeVisualSearchIntent {
    static final String SCHEMA="hepta.visual-search-selection.v1";
    final NativeAppDomain domain;
    final NativeAppEvidence.Frame frame;
    final ActionDecision originalAction;
    final String modelRunId,historySha256;
    final int historyBytes;
    final long selectedElapsed;
    final NativeActionSnapshotCheck.Snapshot first,second,publication;
    final NativeSearchRole role;
    final Map<String,Object> proof;

    NativeVisualSearchIntent(NativeAppDomain domain,NativeAppGoal goal,ProfileTarget target,
            ActionDecision action,String run,Map<String,Object> a,Map<String,Object> b,Map<String,Object> c,
            String historySha,int historyBytes,long selected)throws Exception{
        need(domain!=null&&goal!=null&&target!=null&&action!=null&&NativeAppEvidence.id(run),"actual model/domain/installation required");
        this.domain=domain;frame=domain.frame;originalAction=action;modelRunId=run;
        need(goal.xiaomiVisualNavigationRequested()&&NativeAppGoal.XIAOMI_PACKAGE.equals(goal.packageName)
                &&goal.ownerSha256.equals(frame.ownerSha)&&target.packageName.equals(frame.packageName)
                &&frame.profileWindow!=null&&frame.profileWindow.targetSha256.equals(target.sha256),"same selected visual Xiaomi owner/profile");
        need("home_search".equals(domain.phase)&&!domain.resultReady&&domain.editValues.isEmpty()
                &&domain.clickIds.size()==1&&domain.purposes.size()==1&&"click".equals(action.action)
                &&action.toolChildOrigin==null&&action.nodeId!=null&&action.x<0&&action.y<0,
                "only the model's single offered search click may map");
        domain.requireCurrent(action);
        String purpose=domain.purposes.get(action.nodeId);
        need(NativeActionSnapshotCheck.SEARCH.equals(purpose)||NativeActionSnapshotCheck.SEARCH_ICON.equals(purpose),"search navigation purpose required");
        need(frame.capture==null&&ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)
                &&NativeAppEvidence.sha(frame.screenshotSha)&&frame.metadataObserved&&frame.windowType==1
                &&frame.collectionComplete&&!frame.nodesTruncated&&frame.displayId>1,"original complete owned pixel frame required");
        need(NativeAppEvidence.sha(historySha)&&historyBytes>0&&historyBytes<=786432
                &&selected>=frame.capturedElapsedMs&&selected-frame.capturedElapsedMs<=90000,"original bounded HOME history/capture age");
        historySha256=historySha;this.historyBytes=historyBytes;selectedElapsed=selected;
        need(a!=null&&b!=null&&c!=null,"all three actually completed source censuses required");
        Map<String,Object> binding=new LinkedHashMap<String,Object>();binding.put("observation_id",frame.observationId);
        first=NativeXiaomiSearchInputObservation.homeSnapshot(a,binding,target.apkSetSha256);
        second=NativeXiaomiSearchInputObservation.homeSnapshot(b,binding,target.apkSetSha256);
        publication=NativeXiaomiSearchInputObservation.homeSnapshot(c,binding,target.apkSetSha256);
        NativeXiaomiSearchInputObservation.compareHome(first,second);
        NativeXiaomiSearchInputObservation.compareHome(first,publication);
        long at=number(first.env,"captured_elapsed_ms"),bt=number(second.env,"captured_elapsed_ms"),ct=number(publication.env,"captured_elapsed_ms");
        need(at<=frame.capturedElapsedMs&&frame.capturedElapsedMs<=bt&&bt<=ct&&ct<=selected,"original A/pixel/B/C chronology");
        for(NativeActionSnapshotCheck.Snapshot snapshot:Arrays.asList(first,second,publication)){
            Map<String,Object> e=snapshot.env;
            need(frame.taskId.equals(e.get("task_id"))&&frame.ownerSha.equals(e.get("owner_sha256"))
                    &&frame.targetSha.equals(e.get("target_sha256"))&&frame.authorizationSha.equals(e.get("authorization_sha256"))
                    &&frame.selectionSha.equals(e.get("selection_sha256"))&&goal.contractSha256.equals(e.get("goal_sha256"))
                    &&frame.generation.equals(e.get("background_generation"))&&frame.packageName.equals(e.get("package"))
                    &&frame.displayId==number(e,"display_id")&&frame.windowId==number(e,"window_id")
                    &&frame.rotation==number(e,"rotation")&&frame.width==number(e,"width")&&frame.height==number(e,"height")
                    &&frame.profileWindow.taskId==number(e,"profile_task_id")
                    &&frame.profileWindow.parentTaskId==number(e,"profile_parent_task_id")
                    &&frame.profileWindow.taskTokenId.equals(e.get("profile_task_token_id")),"complete source frame/profile identity differs");
        }
        // The adjacent icon is never substituted for a selected switcher or vice versa.
        role=NativeActionSnapshotCheck.SEARCH_ICON.equals(purpose)?NativeSearchRole.iconPair(first,second,true):NativeSearchRole.compareForPlanning(first,second);
        NativeAppEvidence.Node selectedNode=frame.byId.get(action.nodeId);
        NativeActionSnapshotCheck.Node censusNode=first.node(role.actionPath);
        need(selectedNode!=null&&role.actionPath.equals(selectedNode.path)&&selectedNode.clickable&&selectedNode.enabled
                &&!selectedNode.password&&!selectedNode.editable&&selectedNode.packageName.equals(censusNode.pkg)
                &&selectedNode.className.equals(censusNode.cls)&&selectedNode.viewId.equals(censusNode.view)
                &&selectedNode.label.equals(censusNode.label)
                &&Arrays.asList(selectedNode.left,selectedNode.top,selectedNode.right,selectedNode.bottom).equals(censusNode.bounds),
                "model selection must remain the exact original retained search node");
        Map<String,Object> original=new LinkedHashMap<String,Object>();original.put("reason",action.reason);
        original.put("action",action.action);original.put("observation_id",action.observationId);original.put("package",action.packageName);
        original.put("node_label",action.nodeLabel);original.put("node_id",action.nodeId);
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SCHEMA);
        out.put("task_id",frame.taskId);out.put("owner_sha256",frame.ownerSha);out.put("observation_id",frame.observationId);
        out.put("original_model_action",original);out.put("model_run_id",run);
        out.put("original_frame_record_sha256",frame.sourceRecordSha);out.put("original_png_sha256",frame.screenshotSha);
        out.put("original_capture_elapsed_ms",frame.capturedElapsedMs);out.put("selected_elapsed_ms",selected);
        out.put("original_HOME_history_sha256",historySha);out.put("original_HOME_history_bytes",historyBytes);
        out.put("first_census_sha256",first.sha);out.put("second_census_sha256",second.sha);out.put("publication_census_sha256",publication.sha);
        out.put("source_node_app_tree_signature",selectedNode.signature);out.put("source_full_reference_sha256",censusNode.v.get("ref_signature_sha256"));
        out.put("role",role.evidence());out.put("executor_intent",NativeSearchDecision.ACTION);
        out.put("mapping","same_model_selected_search_navigation.v1");out.put("model_emitted_native_search_protocol",false);
        out.put("target_substituted",false);out.put("old_coordinates_reused",false);out.put("old_reference_dispatched",false);
        out.put("fresh_C_D_and_current_target_required",true);out.put("capture_clock_refreshed",false);
        out.put("generic_action_authority",false);out.put("grants_action_authority",false);out.put("business_completion_verified",false);
        proof=NativeAppEvidence.immutableMap(out);
    }
    void requireBinding(Map<String,Object> binding){
        for(Map.Entry<String,Object> value:binding.entrySet())need(NativeSearchPlanning.equal(value.getValue(),first.env.get(value.getKey()))
                &&NativeSearchPlanning.equal(value.getValue(),second.env.get(value.getKey()))&&NativeSearchPlanning.equal(value.getValue(),publication.env.get(value.getKey())),"actual search Session binding differs: "+value.getKey());
    }
    Map<String,Object> evidence(){return proof;}
    private static long number(Map<String,Object> value,String key){Object n=value.get(key);need(n instanceof Integer||n instanceof Long,"exact clock/identity integer: "+key);return ((Number)n).longValue();}
    private static void need(boolean yes,String why){if(!yes)throw new IllegalArgumentException("visual search intent: "+why);}
}
