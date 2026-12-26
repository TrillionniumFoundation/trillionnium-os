package org.trillionnium.hepta.background;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** A distinct, deny-only General preparation domain. A request is not node,
 * permission-input, business-window or cleanup authority. The existing live
 * PermissionController caller/resultTo/owned-leaf proof remains mandatory. */
public final class GeneralAppPermissionRequest {
    public static final int VERSION=7;
    public static final long MAX_PREPARATION_MS=21500;
    public static final String SCHEMA="hepta.general-app-permission-preparation.v1";
    public static final String RUNTIME_HANDOFF="same-owner-after-visible-bind.v1";
    public static final String RUNTIME_SCHEMA="hepta.general-app-permission-preparation.runtime-handoff.v1";
    private static final Set<String> OPS=Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "prepare","prepare_state","permission_window","prepare_done")));
    public final String operation,requestId,generation,packageName,targetSha256,scopeSha256;
    public final String ownerTask,ownerSha256,authorizationSha256,ownerGoalSha256,preparationId;
    public final long deadline,started,preparationDeadline;
    public final int windowId,taskId;
    public final PublicPermissionControllerUi.Locator controllerUi;
    public final boolean runtimeHandoff;

    private GeneralAppPermissionRequest(Map<String,Object> m)throws BrokerProtocol.Refusal{
        operation=string(m,"op");
        Set<String> fields=new LinkedHashSet<String>(Arrays.asList("version","op","request_id","generation",
                "deadline_elapsed_ms","package","target_sha256","display_scope_sha256","owner_task_id","owner_sha256",
                "authorization_sha256","owner_goal_sha256","preparation_id","preparation_started_elapsed_ms",
                "preparation_deadline_elapsed_ms"));
        runtimeHandoff=m.containsKey("controller_runtime_handoff");
        if(runtimeHandoff){
            fields.add("controller_runtime_handoff");
            need(RUNTIME_HANDOFF.equals(string(m,"controller_runtime_handoff")),"GENERAL_PERMISSION_HANDOFF_DOMAIN");
        }
        if("prepare".equals(operation))fields.add("controller_ui_locator");
        if("permission_window".equals(operation))fields.addAll(Arrays.asList("window_id","task_id"));
        need(m.keySet().equals(fields)&&number(m,"version")==VERSION&&OPS.contains(operation),"GENERAL_PERMISSION_FIELDS");
        requestId=string(m,"request_id");generation=string(m,"generation");packageName=string(m,"package");
        targetSha256=string(m,"target_sha256");scopeSha256=string(m,"display_scope_sha256");
        ownerTask=string(m,"owner_task_id");ownerSha256=string(m,"owner_sha256");authorizationSha256=string(m,"authorization_sha256");
        ownerGoalSha256=string(m,"owner_goal_sha256");preparationId=string(m,"preparation_id");
        deadline=number(m,"deadline_elapsed_ms");started=number(m,"preparation_started_elapsed_ms");
        preparationDeadline=number(m,"preparation_deadline_elapsed_ms");
        need(BrokerProtocol.uuid(requestId)&&BrokerProtocol.uuid(generation)&&BrokerProtocol.uuid(preparationId)
                &&ownerTask.matches("[0-9a-f]{32}")&&ProfileTarget.CTRIP.equals(packageName)
                &&ProfileIdentity.hash(targetSha256)&&ProfileIdentity.hash(scopeSha256)&&ProfileIdentity.hash(ownerSha256)
                &&ProfileIdentity.hash(authorizationSha256)&&ProfileIdentity.hash(ownerGoalSha256),"GENERAL_PERMISSION_IDENTITY");
        need(started>=0&&started<=Long.MAX_VALUE-MAX_PREPARATION_MS&&preparationDeadline>started
                &&preparationDeadline-started<=MAX_PREPARATION_MS&&deadline>started&&deadline<=preparationDeadline,
                "GENERAL_PERMISSION_DEADLINE");
        if("permission_window".equals(operation)){
            long w=number(m,"window_id"),t=number(m,"task_id");
            need(w>=0&&w<=Integer.MAX_VALUE&&t>0&&t<=Integer.MAX_VALUE,"GENERAL_PERMISSION_WINDOW_IDENTITY");
            windowId=(int)w;taskId=(int)t;
        }else{windowId=-1;taskId=-1;}
        if("prepare".equals(operation)){
            try{controllerUi=PublicPermissionControllerUi.Locator.fromWire(string(m,"controller_ui_locator"));}
            catch(IllegalArgumentException invalid){throw new BrokerProtocol.Refusal("GENERAL_PERMISSION_CONTROLLER_LOCATOR");}
            need(controllerUi.ownerSha256.equals(ownerSha256),"GENERAL_PERMISSION_CONTROLLER_OWNER");
        }else controllerUi=null;
    }
    static GeneralAppPermissionRequest fromFields(Map<String,Object> m)throws BrokerProtocol.Refusal{
        need(m!=null,"GENERAL_PERMISSION_FIELDS");return new GeneralAppPermissionRequest(m);
    }
    void authenticate(BrokerProtocol.Config c)throws BrokerProtocol.Refusal{
        need(c!=null&&c.generalAppLease&&c.profileTarget instanceof ProfileTarget&&c.publicOwnGroupScope!=null
                &&c.profileTarget.profile.userId==10&&ProfileTarget.CTRIP.equals(c.profileTarget.packageName)
                &&GeneralAppBudget.allowedTtl(c.ttlMs)
                &&c.expiresElapsedMs-c.publicOwnGroupScope.createdElapsedMs==c.ttlMs&&generation.equals(c.generation)
                &&targetSha256.equals(c.profileTarget.sha256)&&scopeSha256.equals(c.publicOwnGroupScope.sha256)
                &&ownerTask.equals(c.publicOwnGroupScope.taskId)&&ownerSha256.equals(c.publicOwnGroupScope.ownerSha256)
                &&started>=c.publicOwnGroupScope.createdElapsedMs&&preparationDeadline<=c.expiresElapsedMs-30000,
                "GENERAL_PERMISSION_LEASE_MISMATCH");
        if(controllerUi!=null)need(controllerUi.uid==c.ownerUid,"GENERAL_PERMISSION_CONTROLLER_UID");
    }
    /** Exact bounded sequence identity. This cannot renew an old preparation,
     * replay a launch or manufacture a PermissionWindowObservation. */
    static final class Sequence {
        private final GeneralAppPermissionRequest first;
        private final BrokerProtocol.Config admittedConfig;
        private boolean runtimeHandoffIssued;
        Sequence(GeneralAppPermissionRequest request,BrokerProtocol.Config config,long now)throws BrokerProtocol.Refusal{
            need(request!=null&&"prepare".equals(request.operation),"GENERAL_PERMISSION_FIRST_REQUEST");
            request.authenticate(config);current(request,now);first=request;admittedConfig=config;
        }
        void require(GeneralAppPermissionRequest request,BrokerProtocol.Config config,long now,boolean preparing)throws BrokerProtocol.Refusal{
            need(request!=null&&!"prepare".equals(request.operation)&&preparing,"GENERAL_PERMISSION_PREPARATION_RETIRED");
            request.authenticate(config);current(request,now);
            need(first.preparationId.equals(request.preparationId)&&first.ownerGoalSha256.equals(request.ownerGoalSha256)
                    &&first.authorizationSha256.equals(request.authorizationSha256)&&first.started==request.started
                    &&first.preparationDeadline==request.preparationDeadline&&first.runtimeHandoff==request.runtimeHandoff,
                    "GENERAL_PERMISSION_SEQUENCE_CHANGED");
        }
        synchronized RuntimeHandoff handoff(GeneralAppPermissionRequest request,BrokerProtocol.Config config,long now)throws BrokerProtocol.Refusal{
            need(request==first&&config==admittedConfig&&first.runtimeHandoff&&!runtimeHandoffIssued,
                    "GENERAL_PERMISSION_HANDOFF_SEQUENCE");
            request.authenticate(config);current(request,now);
            runtimeHandoffIssued=true;
            return new RuntimeHandoff(this);
        }
        private static void current(GeneralAppPermissionRequest request,long now)throws BrokerProtocol.Refusal{
            need(now>=request.started&&now<request.deadline&&now<request.preparationDeadline,"GENERAL_PERMISSION_PREPARATION_EXPIRED");
        }
    }
    /** No deserializer or public constructor: only Sequence.handoff creates it. */
    static final class RuntimeHandoff {
        private final Sequence sequence;
        private boolean consumed;
        private RuntimeHandoff(Sequence sequence){this.sequence=sequence;}
        synchronized void claim(PublicPermissionControllerUi.Session scope,PublicPermissionControllerUi.Locator locator,long now){
            GeneralAppPermissionRequest first=sequence.first;
            if(consumed||!sequence.runtimeHandoffIssued||!first.runtimeHandoff||first.controllerUi!=locator
                    ||scope==null||!first.generation.equals(scope.generation)||!first.scopeSha256.equals(scope.sha256)
                    ||!first.ownerSha256.equals(scope.ownerSha256)||scope.appUid!=locator.uid||scope.targetUserId!=10
                    ||first.started<scope.createdElapsedMs||first.preparationDeadline>scope.expiresElapsedMs-30000
                    ||now<first.started||now>=first.deadline||now>=first.preparationDeadline)
                throw new IllegalArgumentException("CONTROLLER_UI_HANDOFF_SEQUENCE");
            consumed=true;
        }

        /** Additional exact join for the broker's retained preselection object.
         * The original claim still checks and consumes this same Sequence grant;
         * canonical locator equality bridges the two authenticated exchanges.
         * No serialized preselection evidence is accepted as authority. */
        synchronized void claimPreselected(BrokerProtocol.Config selected,PublicPermissionControllerUi.Session scope,
                PublicPermissionControllerUi.Locator locator,PublicPermissionControllerUi.PreselectionContext context,long now){
            GeneralAppPermissionRequest first=sequence.first;
            if(selected==null||sequence.admittedConfig!=selected||context==null||locator==null||first.controllerUi==null
                    ||!first.controllerUi.wire().equals(locator.wire())
                    ||!context.taskId.equals(first.ownerTask)||!context.generation.equals(first.generation)
                    ||!context.ownerSha256.equals(first.ownerSha256)
                    ||!context.authorizationSha256.equals(first.authorizationSha256)
                    ||!context.ownerGoalSha256.equals(first.ownerGoalSha256)
                    ||context.appUid!=locator.uid||context.appPid!=locator.pid
                    ||scope==null||scope.createdElapsedMs<context.preparationCreated
                    ||scope.createdElapsedMs>=context.preparationDeadline
                    ||scope.expiresElapsedMs-scope.createdElapsedMs!=context.budget.ttlMs)
                throw new IllegalArgumentException("CONTROLLER_PRESELECTION_PERMISSION_SEQUENCE");
            claim(scope,first.controllerUi,now);
        }
        String preparationId(){return sequence.first.preparationId;}
        long deadline(){return sequence.first.preparationDeadline;}
    }
    public Map<String,Object> evidence(){
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("schema",runtimeHandoff?RUNTIME_SCHEMA:SCHEMA);m.put("input_protocol_version",VERSION);
        m.put("request_id",requestId);m.put("operation",operation);m.put("generation",generation);
        m.put("owner_task_id",ownerTask);m.put("owner_sha256",ownerSha256);m.put("authorization_sha256",authorizationSha256);
        m.put("owner_goal_sha256",ownerGoalSha256);m.put("preparation_id",preparationId);
        m.put("preparation_started_elapsed_ms",started);m.put("preparation_deadline_elapsed_ms",preparationDeadline);
        m.put("target_sha256",targetSha256);m.put("display_scope_sha256",scopeSha256);
        if(runtimeHandoff)m.put("controller_runtime_handoff",RUNTIME_HANDOFF);
        m.put("permission_grant_supported",false);m.put("business_model_decision",false);
        m.put("permission_input_authorized",false);m.put("serialized_evidence_is_authority",false);
        return Collections.unmodifiableMap(m);
    }
    /** App-side comparison after the real authenticated root exchange. */
    public void requireEvidence(Map<String,Object> actual)throws BrokerProtocol.Refusal{
        Map<String,Object> expected=evidence();need(actual!=null&&actual.keySet().equals(expected.keySet()),"GENERAL_PERMISSION_RECEIPT_FIELDS");
        for(String key:expected.keySet()){
            Object a=actual.get(key),e=expected.get(key);
            if(e instanceof Number)need((a instanceof Integer||a instanceof Long)&&((Number)a).longValue()==((Number)e).longValue(),"GENERAL_PERMISSION_RECEIPT_CHANGED");
            else need(e.equals(a),"GENERAL_PERMISSION_RECEIPT_CHANGED");
        }
    }
    private static String string(Map<String,Object> m,String key)throws BrokerProtocol.Refusal{
        Object value=m==null?null:m.get(key);need(value instanceof String,"GENERAL_PERMISSION_FIELD_TYPE");return(String)value;
    }
    private static long number(Map<String,Object> m,String key)throws BrokerProtocol.Refusal{
        Object value=m.get(key);need(value instanceof Long,"GENERAL_PERMISSION_FIELD_TYPE");return((Long)value).longValue();
    }
    private static void need(boolean ok,String code)throws BrokerProtocol.Refusal{if(!ok)throw new BrokerProtocol.Refusal(code);}
}
