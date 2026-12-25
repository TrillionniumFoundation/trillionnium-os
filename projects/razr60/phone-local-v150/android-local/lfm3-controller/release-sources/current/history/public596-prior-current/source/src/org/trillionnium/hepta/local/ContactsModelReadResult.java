package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ContactsReadOnlyPlan;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.PublicOwnGroupPolicy;
import org.trillionnium.hepta.background.WindowOwnership;

/**
 * Pure data checks for one model-selected complete AX field in the Contacts
 * readonly domain. Selected Contacts and observed Dialer remain different
 * installed identities. Nothing here acquires a Binder, model slot, journal,
 * display, input permit or cleanup authority.
 *
 * The owning session must supply its actual current runtime, original live
 * resource and two independent complete reads. Parsed or copied evidence never
 * substitutes for that current-owner check.
 */
final class ContactsModelReadResult {
    static final String SCHEMA="hepta.contacts-model-single-ax-result.v1";
    static final String SNAPSHOT_SCHEMA="hepta.contacts-model-single-ax-observation.v1";
    static final String OFFER_SCHEMA="hepta.contacts-model-single-ax-offer.v1";
    static final int MAX_NODES=512, MAX_FIELD_UTF16=16384, MAX_GRAPH_UTF8=4*1024*1024;
    private static final Set<String> NODE_KEYS=Collections.unmodifiableSet(new TreeSet<String>(
            Arrays.asList("id","path","window","package","class","text","description",
                    "visible","password","child_count")));

    private ContactsModelReadResult(){}

    static final class Identity {
        final ContactsReadOnlyPlan plan;
        final PublicOwnGroupPolicy.Scope scope;
        final TaskAuthorization authorization;
        final String owner,label,selectionSha256,runtimeGeneration,runtimeConfigSha256,modelProfile;
        final long workDeadline;

        Identity(ContactsReadOnlyPlan plan,PublicOwnGroupPolicy.Scope scope,String owner,String label,
                TaskAuthorization authorization,String selectionSha256,String runtimeGeneration,
                String runtimeConfigSha256,String modelProfile,long workDeadline)throws Exception{
            need(plan!=null&&scope!=null&&ContactsReadOnlyPlan.applies(plan.selected)
                    &&plan.selected.profile.same(plan.logical.profile)
                    &&plan.selected.fullUid!=plan.logical.fullUid
                    &&plan.selected.fullUid/100000==10&&plan.logical.fullUid/100000==10,
                    "CONTACTS_MODEL_TWO_INSTALLATIONS_REQUIRED");
            GeneralAppPageReadResult.requireOwner(owner,label,authorization);
            authorization.requireOwner(owner);
            need(scope.targetUserId==10&&scope.targetSha256.equals(plan.selected.sha256)
                    &&scope.ownerSha256.equals(authorization.instructionSha256)
                    &&scope.ownerSha256.equals(shaText(owner)),
                    "CONTACTS_MODEL_ORIGINAL_SCOPE_OWNER");
            need(sha(selectionSha256)&&id(runtimeGeneration)&&sha(runtimeConfigSha256)
                    &&validText(modelProfile,128)&&!modelProfile.isEmpty(),
                    "CONTACTS_MODEL_RUNTIME_IDENTITY");
            need(workDeadline>scope.createdElapsedMs&&workDeadline<=scope.expiresElapsedMs-8000,
                    "CONTACTS_MODEL_ORIGINAL_WORK_DEADLINE");
            // The declaration is canonical data; it cannot supply live custody.
            need(ContactsReadOnlyPlan.fromEvidence(new JSONObject(plan.evidence()),plan.selected)
                    .sha256.equals(plan.sha256),"CONTACTS_MODEL_PLAN_CANONICAL");
            this.plan=plan;this.scope=scope;this.owner=owner;this.label=label;
            this.authorization=authorization;this.selectionSha256=selectionSha256;
            this.runtimeGeneration=runtimeGeneration;this.runtimeConfigSha256=runtimeConfigSha256;
            this.modelProfile=modelProfile;this.workDeadline=workDeadline;
        }

        JSONObject evidence()throws Exception{
            return new JSONObject().put("task_id",scope.taskId).put("owner_sha256",scope.ownerSha256)
                    .put("authorization_sha256",authorization.sha256).put("selection_sha256",selectionSha256)
                    .put("generation",scope.generation).put("scope_sha256",scope.sha256)
                    .put("scope_wire",scope.wire()).put("app_uid",scope.appUid).put("boot_count",scope.bootCount)
                    .put("selected_target_wire",plan.selected.wire()).put("selected_target_sha256",plan.selected.sha256)
                    .put("selected_full_uid",plan.selected.fullUid)
                    .put("observed_component_wire",plan.logical.wire()).put("observed_component_sha256",plan.logical.sha256)
                    .put("observed_full_uid",plan.logical.fullUid).put("readonly_launch_plan",new JSONObject(plan.evidence()))
                    .put("runtime_generation",runtimeGeneration).put("runtime_config_sha256",runtimeConfigSha256)
                    .put("model_profile",modelProfile).put("work_deadline_elapsed_ms",workDeadline)
                    .put("grants_action_authority",false);
        }
    }

    static final class Snapshot {
        final Identity identity;
        final String observationId,graphSha256,windowSetSha256;
        final WindowOwnership before,after;
        final long started,finished;
        private final String canonicalNodes;

        Snapshot(Identity identity,String observationId,WindowOwnership before,WindowOwnership after,
                JSONArray completeNodes,String windowSetSha256,long started,long finished,long now)throws Exception{
            need(identity!=null&&id(observationId)&&before!=null&&after!=null&&sha(windowSetSha256),
                    "CONTACTS_MODEL_OBSERVATION_ARGUMENTS");
            need(started>=identity.scope.createdElapsedMs&&started<=finished&&finished<=now
                    &&now-finished<=1500&&now<identity.workDeadline,
                    "CONTACTS_MODEL_OBSERVATION_CLOCK");
            need(before.displayId>1&&before.displayId==after.displayId
                    &&before.windowId==after.windowId&&before.taskId==after.taskId
                    &&before.parentTaskId==after.parentTaskId&&before.taskTokenId.equals(after.taskTokenId)&&before.sameDomain(after)
                    &&!before.proofId.equals(after.proofId)
                    &&before.observedElapsedMs>=started&&before.observedElapsedMs<=after.observedElapsedMs
                    &&after.observedElapsedMs<=finished,
                    "CONTACTS_MODEL_LOGICAL_WINDOW_CONTINUITY");
            before.requireContactsDomain(identity.plan,identity.scope);after.requireContactsDomain(identity.plan,identity.scope);
            before.requireMatches(identity.plan.logical,identity.scope.generation,before.displayId,
                    before.windowId,before.taskId,before.observedElapsedMs);
            after.requireMatches(identity.plan.logical,identity.scope.generation,after.displayId,
                    after.windowId,after.taskId,now);
            canonicalNodes=canonicalNodes(completeNodes,after.windowId,identity.plan.logical.packageName);
            this.identity=identity;this.observationId=observationId;this.before=before;this.after=after;
            this.started=started;this.finished=finished;this.windowSetSha256=windowSetSha256;
            graphSha256=shaText(canonicalNodes);
        }

        JSONArray nodes()throws Exception{return new JSONArray(canonicalNodes);}

        JSONObject evidence()throws Exception{
            return identity.evidence().put("schema",SNAPSHOT_SCHEMA).put("observation_id",observationId)
                    .put("display_id",after.displayId).put("window_id",after.windowId)
                    .put("task_id_android",after.taskId).put("parent_task_id",after.parentTaskId)
                    .put("task_token_id",after.taskTokenId)
                    .put("started_elapsed_ms",started).put("finished_elapsed_ms",finished)
                    .put("window_before",new JSONObject(before.evidence())).put("window_after",new JSONObject(after.evidence()))
                    .put("complete",true).put("password_fields_redacted",true)
                    .put("graph_sha256",graphSha256).put("window_set_sha256",windowSetSha256)
                    .put("nodes",nodes()).put("input_count",0).put("business_goal_verified",false);
        }
    }

    static final class Offer {
        final Snapshot snapshot;
        final Map<String,GeneralAppPageReadResult.Choice> choices;
        final DecisionGrammar grammar;

        Offer(Snapshot snapshot,TaskAuthorization.Frame owner)throws Exception{
            need(snapshot!=null&&owner!=null&&owner.authorization==snapshot.identity.authorization
                    &&owner.taskId.equals(snapshot.identity.scope.taskId),"CONTACTS_MODEL_ORIGINAL_OWNER_FRAME");
            this.snapshot=snapshot;
            choices=GeneralAppPageReadResult.choices(snapshot.observationId,snapshot.after.windowId,snapshot.nodes());
            grammar=GeneralAppPageReadResult.closedGrammar(snapshot.observationId,
                    snapshot.identity.plan.logical.packageName,owner,choices);
        }

        GeneralAppPageReadResult.Choice selected(ActionDecision proposal)throws Exception{
            return GeneralAppPageReadResult.selected(proposal,grammar,choices);
        }

        JSONObject evidence()throws Exception{
            JSONArray fields=new JSONArray();
            for(GeneralAppPageReadResult.Choice choice:choices.values())fields.put(choice.evidence());
            return new JSONObject().put("schema",OFFER_SCHEMA).put("task_id",snapshot.identity.scope.taskId)
                    .put("observation_id",snapshot.observationId).put("selected_target_sha256",snapshot.identity.plan.selected.sha256)
                    .put("observed_component_sha256",snapshot.identity.plan.logical.sha256)
                    .put("plan_sha256",snapshot.identity.plan.sha256).put("graph_sha256",snapshot.graphSha256)
                    .put("choices",fields).put("choice_count",choices.size()).put("input_authority",false)
                    .put("scope","one_complete_visible_AX_field_only").put("business_goal_verified",false);
        }
    }

    /**
     * A fresh read must start after the actual accepted model response (or the
     * preceding final-read boundary). This checks data continuity; the session
     * still checks its original live owner and retained AX node ancestry.
     */
    static GeneralAppPageReadResult.Choice requireFresh(Snapshot source,Snapshot fresh,
            GeneralAppPageReadResult.Choice chosen,long notBeforeElapsed)throws Exception{
        need(source!=null&&fresh!=null&&chosen!=null&&source.identity==fresh.identity,
                "CONTACTS_MODEL_ORIGINAL_IDENTITY_INSTANCE");
        need(!source.observationId.equals(fresh.observationId)&&chosen.observation.equals(source.observationId)
                &&notBeforeElapsed>=source.finished&&fresh.started>=notBeforeElapsed
                &&fresh.finished<source.identity.workDeadline,
                "CONTACTS_MODEL_INDEPENDENT_FRESH_READ");
        need(source.before.displayId==fresh.before.displayId&&source.after.windowId==fresh.after.windowId
                &&source.after.taskId==fresh.after.taskId&&source.after.parentTaskId==fresh.after.parentTaskId
                &&source.after.taskTokenId.equals(fresh.after.taskTokenId)
                &&source.graphSha256.equals(fresh.graphSha256)
                &&source.windowSetSha256.equals(fresh.windowSetSha256),
                "CONTACTS_MODEL_CHANGED_GRAPH_OR_WINDOW");
        Map<String,GeneralAppPageReadResult.Choice> original=GeneralAppPageReadResult.choices(
                source.observationId,source.after.windowId,source.nodes());
        need(original.containsKey(chosen.canonical),"CONTACTS_MODEL_UNOFFERED_FIELD");
        Map<String,GeneralAppPageReadResult.Choice> current=GeneralAppPageReadResult.choices(
                fresh.observationId,fresh.after.windowId,fresh.nodes());
        GeneralAppPageReadResult.Choice found=null;
        for(GeneralAppPageReadResult.Choice choice:current.values()){
            if(choice.node.equals(chosen.node)&&choice.path.equals(chosen.path)&&choice.window==chosen.window
                    &&choice.field.equals(chosen.field)&&choice.value.equals(chosen.value)){
                need(found==null,"CONTACTS_MODEL_AMBIGUOUS_FRESH_FIELD");found=choice;
            }
        }
        need(found!=null,"CONTACTS_MODEL_FRESH_FIELD_MISSING");return found;
    }

    /** Caller supplies validated original model and Contacts cleanup results. */
    static boolean terminalEligible(Identity identity,boolean modelChoiceAccepted,boolean finalReadVerified,
            boolean displayCleanupKnown,boolean cancelled,boolean modelCallbacksDrained,boolean brokerDrained,
            String failure,int inputCount,int modelRounds,LocalInference.TaskCleanup model){
        return identity!=null&&modelChoiceAccepted&&finalReadVerified&&displayCleanupKnown&&!cancelled
                &&modelCallbacksDrained&&brokerDrained&&failure==null&&inputCount==0&&modelRounds>0
                &&model!=null&&model.cleanupKnown&&model.processStarted&&model.processExitObserved
                &&Integer.valueOf(0).equals(model.exitCode)&&model.receiptValid
                &&identity.scope.taskId.equals(model.taskId)&&id(model.generation)&&sha(model.receiptSha256);
    }

    private static String canonicalNodes(JSONArray rows,int window,String pkg)throws Exception{
        need(rows!=null&&rows.length()>0&&rows.length()<=MAX_NODES,"CONTACTS_MODEL_COMPLETE_GRAPH_BOUND");
        JSONArray canonical=new JSONArray();
        Map<String,JSONObject> byPath=new HashMap<String,JSONObject>();
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);Set<String> keys=new TreeSet<String>();
            for(Iterator<String> iterator=row.keys();iterator.hasNext();)keys.add(iterator.next());
            need(keys.equals(NODE_KEYS),"CONTACTS_MODEL_COMPLETE_NODE_FIELDS");
            String node=string(row,"id"),path=string(row,"path"),owner=string(row,"package");
            need(node.equals("n"+i)&&path.length()<=2048
                    &&path.matches("0(?:/(?:0|[1-9][0-9]{0,2}))*")&&path.split("/").length<=65
                    &&(i!=0||"0".equals(path))&&byPath.put(path,row)==null
                    &&integer(row,"window")==window&&pkg.equals(owner),"CONTACTS_MODEL_NODE_IDENTITY");
            String text=string(row,"text"),description=string(row,"description"),clazz=string(row,"class");
            need(validText(text,MAX_FIELD_UTF16)&&validText(description,MAX_FIELD_UTF16)
                    &&validText(clazz,512),"CONTACTS_MODEL_UNTRUNCATED_UTF16_FIELD");
            need(row.opt("visible") instanceof Boolean&&row.opt("password") instanceof Boolean,
                    "CONTACTS_MODEL_NODE_FLAGS");
            boolean password=row.getBoolean("password");
            need(!password||(text.isEmpty()&&description.isEmpty()),"CONTACTS_MODEL_PASSWORD_TEXT_REFUSED");
            int children=integer(row,"child_count");
            need(children>=0&&children<MAX_NODES,"CONTACTS_MODEL_CHILD_BOUND");
            JSONObject item=new JSONObject().put("id",node).put("path",path).put("window",window)
                    .put("package",owner).put("class",clazz).put("text",text).put("description",description)
                    .put("visible",row.getBoolean("visible")).put("password",password).put("child_count",children);
            canonical.put(item);
        }
        need(byPath.containsKey("0"),"CONTACTS_MODEL_ROOT_MISSING");
        int edges=0;
        for(Map.Entry<String,JSONObject> entry:byPath.entrySet()){
            String path=entry.getKey();JSONObject node=entry.getValue();int children=integer(node,"child_count");
            edges+=children;
            for(int n=0;n<children;n++)need(byPath.containsKey(path+"/"+n),"CONTACTS_MODEL_CHILD_MISSING");
            if(!"0".equals(path)){
                int slash=path.lastIndexOf('/');String parentPath=path.substring(0,slash);
                JSONObject parent=byPath.get(parentPath);
                need(parent!=null&&Integer.parseInt(path.substring(slash+1))<integer(parent,"child_count"),
                        "CONTACTS_MODEL_PARENT_MISSING_OR_EXTRA_CHILD");
                need(!parent.getBoolean("password")||node.getBoolean("password"),
                        "CONTACTS_MODEL_PASSWORD_ANCESTOR_REFUSED");
            }
        }
        need(edges==rows.length()-1,"CONTACTS_MODEL_COMPLETE_TREE");
        String value=canonical.toString();
        need(value.getBytes(StandardCharsets.UTF_8).length<=MAX_GRAPH_UTF8,"CONTACTS_MODEL_GRAPH_BYTES");
        return value;
    }

    private static String string(JSONObject value,String key)throws Exception{
        need(value.opt(key) instanceof String,"CONTACTS_MODEL_STRING_"+key);return value.getString(key);
    }
    private static int integer(JSONObject value,String key)throws Exception{
        Object n=value.get(key);need(n instanceof Integer||n instanceof Long,"CONTACTS_MODEL_INTEGER_"+key);
        long x=((Number)n).longValue();need(x>=Integer.MIN_VALUE&&x<=Integer.MAX_VALUE,"CONTACTS_MODEL_INTEGER_RANGE_"+key);return (int)x;
    }
    private static boolean validText(String value,int max){
        if(value==null||value.length()>max||value.indexOf('\0')>=0)return false;
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if(Character.isHighSurrogate(c)){
                if(i+1>=value.length()||!Character.isLowSurrogate(value.charAt(++i)))return false;
            }else if(Character.isLowSurrogate(c))return false;
        }
        return true;
    }
    private static String shaText(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    private static boolean sha(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static void need(boolean value,String reason){if(!value)throw new IllegalStateException(reason);}
}
