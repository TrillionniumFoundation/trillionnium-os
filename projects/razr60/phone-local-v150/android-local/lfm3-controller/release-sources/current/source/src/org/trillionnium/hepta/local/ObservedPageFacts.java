package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.HashSet;

/** One model-selected, source-backed accessibility field. It never executes an
 * effect and never promotes an unknown OWNER contract to business completion.
 * The controller still uses the original live Service done validator, captures
 * an actual subsequent observation, and waits for the original task teardown. */
final class ObservedPageFacts {
    static final String SCHEMA="hepta.observed-page-fact.v1";
    private static final Set<String> READ_ONLY_TOOLS=Collections.unmodifiableSet(new HashSet<String>(
            Arrays.asList("open","find_app","wait","done")));
    private static final int MAX_FIELDS=16;
    final String taskId,ownerSha256;
    final TaskAuthorization.Gate authorization;
    final BackgroundSession background;
    final QualificationScopeConfig.CompletionInstalledIdentity installed;
    private final BackgroundSession.Selection selection;
    private final long deadline,userSerial;
    private final Map<String,Object> installedEvidence;
    private Offer latest;
    private Candidate candidate;
    private boolean terminalConsumed;

    static boolean eligible(TaskCompletionGate completion,TaskAuthorization actual,BackgroundSession.Selection selected){
        if(completion==null||actual==null||selected==null||selected.taskTarget==null
                ||!TaskCompletionGate.UNKNOWN.equals(completion.contract.kind)
                ||!completion.boundNonNotesNativeContract(actual)||selected.taskTarget.nativeGoal!=null
                ||!selected.taskTarget.explicitSelection||selected.taskTarget.webHelper()
                ||!READ_ONLY_TOOLS.containsAll(actual.allowedTools)||!actual.allowedTools.contains("done"))return false;
        actual.requireExecutionSelection(selected);selected.requireTaskTarget(actual.immutableOwner(),actual);
        return true;
    }

    ObservedPageFacts(TaskCompletionGate completion,TaskAuthorization.Gate authorization,BackgroundSession background,
            QualificationScopeConfig.CompletionInstalledIdentity installed,long actualUserSerial,long originalDeadline){
        need(authorization!=null&&background!=null&&eligible(completion,authorization.authorization,background.selection),
                "explicit read-only observation task required");
        need(installed!=null&&installed.packageName.equals(background.selection.initialPackage)
                &&installed.uid>=10000&&actualUserSerial>=0&&originalDeadline>0&&background.displayId()>1
                &&completion.taskId.equals(background.taskId)&&completion.taskId.equals(authorization.taskId),
                "actual installed identity and background task required");
        if(background.profileTarget()==null)need(installed.profileTarget==null&&installed.uid<90000,"personal UID differs");
        else need(installed.profileTarget!=null&&installed.profileTarget.same(background.profileTarget())
                &&installed.uid==background.profileTarget().fullUid&&actualUserSerial==background.profileTarget().profile.serial,
                "profile UID/serial differs");
        this.taskId=completion.taskId;ownerSha256=authorization.authorization.instructionSha256;
        this.authorization=authorization;this.background=background;this.selection=background.selection;
        this.installed=installed;this.deadline=originalDeadline;this.userSerial=actualUserSerial;
        this.installedEvidence=Collections.unmodifiableMap(new LinkedHashMap<String,Object>(installed.evidence()));
    }

    /** Only retained source nodes that actually enter this budgeted model view
     * may become choices. Long, masked or source-ambiguous fields are omitted. */
    Offer offer(PhoneObservation source,Set<String> shown,TaskAuthorization.Frame owner){
        latest=null;
        need(!terminalConsumed&&candidate==null&&owner!=null&&owner.authorization==authorization.authorization
                &&owner.taskId.equals(taskId),"observation result owner/lifetime differs");
        authorization.ready();selection.requireTaskTarget(authorization.authorization.immutableOwner(),authorization.authorization);
        if(!frame(source)||shown==null)return null;
        Map<String,Fact> values=new TreeMap<String,Fact>();
        for(PhoneObservation.Node node:source.nodes){
            if(values.size()>=MAX_FIELDS)break;
            if(!shown.contains(node.id)||node.password||!source.packageName.equals(node.packageName)
                    ||node.nativeTreePath==null||!sha(node.observedAppTreeSignature)
                    ||node.bounds.isEmpty()||!android.graphics.Rect.intersects(node.bounds,source.windowBounds))continue;
            for(String field:new String[]{"text","description"}){
                String value="text".equals(field)?node.text:node.description;
                // The existing collector has a 96-unit field projection. A
                // 96-unit value may be cut; do not claim the entire source field.
                if(value==null||value.isEmpty()||value.length()>=96||value.indexOf('\0')>=0)continue;
                Fact fact=new Fact(node,field,value);values.put(fact.key,fact);
                if(values.size()>=MAX_FIELDS)break;
            }
        }
        if(values.isEmpty())return null;
        latest=new Offer(this,source,owner,values,identity(source));return latest;
    }

    void requireLive(Offer offer,ActionDecision action,String modelRun,PhoneObservation source,long now)throws Exception{
        need(!terminalConsumed&&candidate==null&&offer!=null&&offer==latest&&offer.parent==this
                &&source==offer.source&&frame(source)&&identity(source).equals(offer.sourceIdentity)
                &&id(modelRun)&&now>=source.capturedElapsedMillis&&now<deadline,"same current observation Offer required");
        authorization.ready();authorization.frame().requireDecision(action);offer.requireDecision(action);
    }

    Map<String,Object> accept(Offer offer,ActionDecision action,int step,String modelRun,PhoneObservation source,
            PhoneObservation after,boolean accepted,boolean dispatched,boolean stale,String grammarSha,String promptSha,long now)throws Exception{
        requireLive(offer,action,modelRun,source,now);
        need(accepted&&!dispatched&&!stale&&step>0&&step<=20&&sha(grammarSha)&&sha(promptSha),
                "original Service no-input done validation required");
        need(after!=source&&frame(after)&&!after.id.equals(source.id)&&after.capturedElapsedMillis>=source.capturedElapsedMillis
                &&after.capturedElapsedMillis<=now&&sameWindowAndTree(source,after),"fresh unchanged subsequent observation required");
        Fact chosen=offer.facts.get(action.nodeId+":"+action.observedField);need(chosen!=null,"chosen field absent");
        PhoneObservation.Node next=null;
        for(PhoneObservation.Node node:after.nodes)if(node.nativeTreePath!=null&&node.nativeTreePath.equals(chosen.path)){
            need(next==null,"ambiguous source path");next=node;
        }
        need(chosen.same(next),"selected actual field changed after model decision");
        candidate=new Candidate(offer,chosen,after,step,modelRun,grammarSha,promptSha,now);
        latest=null;return candidate.evidence(false);
    }

    /** Terminal consumes the candidate exactly once. A cancelled/failed/unknown
     * task never obtains a verified observation result from an old candidate. */
    Map<String,Object> terminal(PhoneObservation finalFrame,boolean partialStatus,boolean cleanupKnown,
            boolean backgroundReleased,boolean scopeRechecked,boolean installedRechecked,boolean cancelled,
            boolean workerStarted,boolean workerExited,Integer workerExit,boolean receiptValid,
            String workerTask,String workerGeneration,String workerReceiptSha){
        need(!terminalConsumed,"observation terminal already consumed");terminalConsumed=true;latest=null;
        Candidate selected=candidate;candidate=null;
        Map<String,Object> out=selected==null?base():selected.evidence(false);
        List<String> missing=new ArrayList<String>();
        if(selected==null)missing.add("model_selected_same_round_fact_absent");
        if(selected!=null&&(finalFrame!=selected.after||!identity(finalFrame).equals(selected.afterIdentity)))
            missing.add("final_observation_identity_changed");
        if(!partialStatus||cancelled)missing.add("task_not_uncancelled_observation_partial");
        if(!cleanupKnown||!backgroundReleased||background.selection!=selection||!background.released())missing.add("actual_background_cleanup_unverified");
        if(!scopeRechecked||!installedRechecked)missing.add("final_scope_or_installed_identity_unverified");
        if(!workerStarted||!workerExited||!Integer.valueOf(0).equals(workerExit)||!receiptValid
                ||!taskId.equals(workerTask)||!id(workerGeneration)||!sha(workerReceiptSha))missing.add("normal_same_task_native_terminal_unverified");
        try{authorization.ready();selection.requireTaskTarget(authorization.authorization.immutableOwner(),authorization.authorization);}
        catch(RuntimeException invalid){missing.add("original_owner_authority_retired_or_changed");}
        out.put("observation_result_verified",missing.isEmpty());out.put("missing",missing);
        out.put("terminal_cleanup_verified",cleanupKnown&&backgroundReleased);out.put("installed_identity_rechecked",installedRechecked);
        out.put("worker_generation",workerGeneration);out.put("worker_terminal_sha256",workerReceiptSha);
        out.put("complete_owner_goal_verified",false);out.put("business_verified",false);out.put("persistent_storage_verified",false);
        return Collections.unmodifiableMap(out);
    }

    private boolean frame(PhoneObservation value){
        return value!=null&&id(value.id)&&installed.packageName.equals(value.packageName)
                &&background.generation.equals(value.backgroundGeneration)&&value.windowMetadata!=null
                &&"observed".equals(value.windowMetadata.status)&&value.windowMetadata.displayId!=null
                &&value.windowMetadata.displayId.intValue()==background.displayId()&&background.displayId()>1
                &&value.windowId>=0&&value.windowMetadata.type!=null&&value.windowMetadata.type.intValue()==1
                &&sha(value.treeSha256)&&value.state!=null&&sha(value.state.appTreeSha256)
                &&value.backgroundAllowedPackages.equals(selection.allowedPackages)
                &&(value.profileTarget==null?installed.profileTarget==null:
                    installed.profileTarget!=null&&installed.profileTarget.same(value.profileTarget)
                    &&value.profileWindow!=null&&value.profileWindow.fullUid==installed.uid)
                &&!(value.capture!=null&&(value.capture.planningHistory()||value.capture.inputHistory()||value.capture.formHistory()));
    }
    private static boolean sameWindowAndTree(PhoneObservation a,PhoneObservation b){
        return a.packageName.equals(b.packageName)&&a.windowId==b.windowId&&a.width==b.width&&a.height==b.height
                &&a.rotation==b.rotation&&a.treeSha256.equals(b.treeSha256)&&a.state.appTreeSha256.equals(b.state.appTreeSha256)
                &&a.backgroundGeneration.equals(b.backgroundGeneration)&&a.windowMetadata.displayId.equals(b.windowMetadata.displayId)
                &&(a.profileTarget==null?b.profileTarget==null:b.profileTarget!=null&&a.profileTarget.same(b.profileTarget)
                    &&a.profileWindow!=null&&b.profileWindow!=null&&a.profileWindow.taskId==b.profileWindow.taskId
                    &&a.profileWindow.parentTaskId==b.profileWindow.parentTaskId
                    &&a.profileWindow.taskTokenId.equals(b.profileWindow.taskTokenId)&&a.profileWindow.fullUid==b.profileWindow.fullUid);
    }
    private static String identity(PhoneObservation value){
        need(value!=null&&value.state!=null&&value.windowMetadata!=null,"observation identity absent");
        StringBuilder out=new StringBuilder();for(String s:new String[]{value.id,value.packageName,value.backgroundGeneration,
                value.treeSha256,value.state.appTreeSha256,String.valueOf(value.capturedElapsedMillis),String.valueOf(value.windowId),
                String.valueOf(value.windowMetadata.displayId),String.valueOf(value.width),String.valueOf(value.height),String.valueOf(value.rotation),
                value.profileTarget==null?"":value.profileTarget.sha256,
                value.profileWindow==null?"":value.profileWindow.taskTokenId})field(out,s);
        return MobiMindContract.sha(out.toString().getBytes(StandardCharsets.UTF_8));
    }
    private Map<String,Object> base(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SCHEMA);out.put("task_id",taskId);
        out.put("owner_sha256",ownerSha256);out.put("authorization_sha256",authorization.authorization.sha256);
        out.put("execution_target_sha256",selection.taskTarget.targetSha256);out.put("package",installed.packageName);
        out.put("target_full_uid",installed.uid);out.put("user_id",installed.profileTarget==null?0:installed.profileTarget.profile.userId);
        out.put("user_serial",userSerial);out.put("installed_identity",installedEvidence);out.put("background_generation",background.generation);
        out.put("display_id",background.displayId());out.put("original_task_deadline_elapsed_ms",deadline);
        out.put("observation_result_verified",false);out.put("complete_owner_goal_verified",false);out.put("business_verified",false);
        out.put("grants_input",false);out.put("automatic_resume",false);return out;
    }
    static final class Offer {
        final ObservedPageFacts parent;final PhoneObservation source;final TaskAuthorization.Frame owner;
        final Map<String,Fact> facts;final String sourceIdentity;
        private Offer(ObservedPageFacts parent,PhoneObservation source,TaskAuthorization.Frame owner,Map<String,Fact> facts,String identity){
            this.parent=parent;this.source=source;this.owner=owner;this.facts=Collections.unmodifiableMap(new TreeMap<String,Fact>(facts));sourceIdentity=identity;
        }
        Map<String,Map<String,String>> tuples(){Map<String,Map<String,String>> out=new TreeMap<String,Map<String,String>>();
            for(Fact fact:facts.values())out.put(fact.key,fact.tuple());return Collections.unmodifiableMap(out);}
        Map<String,Object> projection(){Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SCHEMA);
            out.put("observation_id",source.id);out.put("scope","one_retained_accessibility_field_from_this_observation_only");
            out.put("result_action","done");out.put("result_status","partial");out.put("result_summary",ActionDecision.OBSERVED_FACT_SUMMARY);
            out.put("fields",new ArrayList<Map<String,String>>(tuples().values()));out.put("business_verified",false);
            out.put("instruction","Choose one supplied node/field/value tuple only when it answers the OWNER's observation request. No other goal is verified.");return out;}
        Map<String,Object> evidence(){Map<String,Object> out=parent.base();out.put("observation_id",source.id);
            out.put("source_identity_sha256",sourceIdentity);out.put("source_observation_state_sha256",source.treeSha256);
            out.put("source_app_tree_sha256",source.state.appTreeSha256);out.put("captured_elapsed_ms",source.capturedElapsedMillis);
            out.put("nodes_truncated",source.nodesTruncated);out.put("whole_tree_sent_to_model",false);
            List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();for(Fact fact:facts.values())rows.add(fact.evidence());
            out.put("source_fields",rows);out.put("prompt_projection",projection());return out;}
        void requireDecision(ActionDecision action){
            need(action!=null&&ActionDecision.OBSERVED_FACT_ACTION_SCHEMA.equals(action.actionSchema)
                    &&"done".equals(action.action)&&"partial".equals(action.status)
                    &&ActionDecision.OBSERVED_FACT_SUMMARY.equals(action.summary)&&source.id.equals(action.observationId)
                    &&source.packageName.equals(action.packageName),"same observation result protocol required");
            Fact selected=facts.get(action.nodeId+":"+action.observedField);
            need(selected!=null&&selected.label.equals(action.nodeLabel)&&selected.value.equals(action.observedValue),
                    "model selected a field not supplied in this exact Offer");
        }
    }
    private static final class Fact {
        final String key,nodeId,label,path,packageName,signature,field,value,viewId,className;
        final int left,top,right,bottom;
        Fact(PhoneObservation.Node node,String field,String value){
            nodeId=node.id;label=ObservedTargetLabels.project(node.label());path=node.nativeTreePath;packageName=node.packageName;
            signature=node.observedAppTreeSignature;this.field=field;this.value=value;key=nodeId+":"+field;
            viewId=node.viewId;className=node.className;left=node.bounds.left;top=node.bounds.top;right=node.bounds.right;bottom=node.bounds.bottom;
        }
        Map<String,String> tuple(){Map<String,String> out=new LinkedHashMap<String,String>();out.put("node_label",label);out.put("node_id",nodeId);
            out.put("observed_field",field);out.put("observed_value",value);return Collections.unmodifiableMap(out);}
        Map<String,Object> evidence(){Map<String,Object> out=new LinkedHashMap<String,Object>(tuple());out.put("native_tree_path",path);
            out.put("node_app_tree_sha256",signature);out.put("package",packageName);out.put("view_id",viewId);out.put("class_name",className);
            out.put("bounds",Arrays.asList(left,top,right,bottom));out.put("value_utf8_sha256",MobiMindContract.sha(value.getBytes(StandardCharsets.UTF_8)));
            out.put("source","same_traversal_retained_visible_accessibility_node");out.put("field_scope","retained_accessibility_projection");
            out.put("full_unprojected_source_field_verified",false);out.put("pixel_text_verified",false);out.put("persistent_storage_verified",false);return out;}
        boolean same(PhoneObservation.Node node){return node!=null&&!node.password&&nodeId.equals(node.id)&&packageName.equals(node.packageName)
                &&path.equals(node.nativeTreePath)&&signature.equals(node.observedAppTreeSignature)&&viewId.equals(node.viewId)&&className.equals(node.className)
                &&left==node.bounds.left&&top==node.bounds.top&&right==node.bounds.right&&bottom==node.bounds.bottom
                &&value.equals("text".equals(field)?node.text:node.description);}
    }
    private final class Candidate {
        final Offer offer;final Fact chosen;final PhoneObservation after;final String afterIdentity,run,grammar,prompt;final int step;final long accepted;
        Candidate(Offer offer,Fact chosen,PhoneObservation after,int step,String run,String grammar,String prompt,long accepted){
            this.offer=offer;this.chosen=chosen;this.after=after;this.afterIdentity=identity(after);this.step=step;this.run=run;
            this.grammar=grammar;this.prompt=prompt;this.accepted=accepted;
        }
        Map<String,Object> evidence(boolean verified){Map<String,Object> out=base();out.put("observation_result_verified",verified);
            out.put("step",step);out.put("model_run_id",run);out.put("grammar_sha256",grammar);out.put("prompt_utf8_sha256",prompt);
            out.put("source_observation_id",offer.source.id);out.put("source_identity_sha256",offer.sourceIdentity);
            out.put("source_observation_state_sha256",offer.source.treeSha256);out.put("source_app_tree_sha256",offer.source.state.appTreeSha256);
            out.put("after_observation_id",after.id);out.put("after_identity_sha256",afterIdentity);
            out.put("before_captured_elapsed_ms",offer.source.capturedElapsedMillis);out.put("after_captured_elapsed_ms",after.capturedElapsedMillis);
            out.put("source_window_id",offer.source.windowId);out.put("accepted_elapsed_ms",accepted);out.put("field",chosen.evidence());
            out.put("original_service_done_accepted",true);out.put("dispatched",false);out.put("stale",false);
            out.put("stable_tree_and_same_field_after_model",true);out.put("currentness_scope","verified_at_accepted_elapsed_ms_not_retained_action_authority");return out;}
    }
    static String summary(Map<String,Object> result){
        if(!Boolean.TRUE.equals(result.get("observation_result_verified")))return "本次页面事实未通过完整终态核验；未确认业务目标。";
        @SuppressWarnings("unchecked") Map<String,Object> field=(Map<String,Object>)result.get("field");
        return "已核对本次页面的一项可见文字：“"+field.get("observed_value")+"”。仅验证本次观察；未验证其它业务目标。";
    }
    private static void field(StringBuilder out,String value){need(value!=null,"null observation identity");out.append(value.getBytes(StandardCharsets.UTF_8).length).append(':').append(value).append('\n');}
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    private static boolean sha(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static void need(boolean value,String message){if(!value)throw new IllegalStateException(message);}
}
