package org.trillionnium.hepta.background;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** General-App input domain. A serialized window proof is comparison data;
 * the broker must resolve the live window Binder, owned leaf and input channel.
 * No legacy lifecycle or read-only request can enter this input vocabulary. */
public final class GeneralAppBackRequest {
    public static final int VERSION=6;
    public static final int MAX_WINDOW_WIRE_CHARS=4096;
    public static final String OP="general_app_back",SCHEMA="hepta.general-app-back.v1";
    private static final Set<String> FIELDS=Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "version","op","request_id","generation","deadline_elapsed_ms","package","target_sha256",
            "display_scope_sha256","window_id","task_id","owner_task_id","owner_sha256","model_run_id",
            "observation_id","graph_sha256","window_set_sha256","attempt_id","window_ownership_wire")));
    public final String requestId,generation,packageName,targetSha256,scopeSha256,ownerTask,ownerSha256;
    public final String modelRun,observation,graphSha256,windowSetSha256,attemptId,windowWire;
    public final int windowId,taskId;public final long deadline;
    private GeneralAppBackRequest(Map<String,Object> m)throws BrokerProtocol.Refusal{
        need(m!=null&&m.keySet().equals(FIELDS),"GENERAL_BACK_FIELDS");
        need(number(m,"version")==VERSION&&OP.equals(string(m,"op")),"GENERAL_BACK_DOMAIN");
        requestId=string(m,"request_id");generation=string(m,"generation");packageName=string(m,"package");
        targetSha256=string(m,"target_sha256");scopeSha256=string(m,"display_scope_sha256");
        ownerTask=string(m,"owner_task_id");ownerSha256=string(m,"owner_sha256");modelRun=string(m,"model_run_id");
        observation=string(m,"observation_id");graphSha256=string(m,"graph_sha256");windowSetSha256=string(m,"window_set_sha256");
        attemptId=string(m,"attempt_id");windowWire=string(m,"window_ownership_wire");deadline=number(m,"deadline_elapsed_ms");
        long w=number(m,"window_id"),t=number(m,"task_id");
        need(BrokerProtocol.uuid(requestId)&&BrokerProtocol.uuid(generation)&&BrokerProtocol.uuid(attemptId)
                &&BrokerProtocol.packageName(packageName)&&!packageName.startsWith("org.trillionnium.hepta")
                &&hex32(ownerTask)&&hex32(modelRun)&&hex32(observation)&&ProfileIdentity.hash(targetSha256)
                &&ProfileIdentity.hash(scopeSha256)&&ProfileIdentity.hash(ownerSha256)&&ProfileIdentity.hash(graphSha256)
                &&ProfileIdentity.hash(windowSetSha256)&&w>=0&&w<=Integer.MAX_VALUE&&t>0&&t<=Integer.MAX_VALUE
                &&deadline>0&&windowWire.length()<=MAX_WINDOW_WIRE_CHARS&&windowWire.matches("[A-Za-z0-9_-]+"),"GENERAL_BACK_IDENTITY");
        windowId=(int)w;taskId=(int)t;
    }
    static GeneralAppBackRequest fromFields(Map<String,Object> m)throws BrokerProtocol.Refusal{return new GeneralAppBackRequest(m);}
    void authenticate(BrokerProtocol.Config config)throws BrokerProtocol.Refusal{
        need(config!=null&&config.generalAppLease&&config.profileTarget!=null&&config.publicOwnGroupScope!=null
                &&config.profileTarget.profile.userId==10&&GeneralAppBudget.allowedTtl(config.ttlMs)
                &&config.expiresElapsedMs-config.publicOwnGroupScope.createdElapsedMs==config.ttlMs
                &&generation.equals(config.generation)&&packageName.equals(config.profileTarget.packageName)
                &&targetSha256.equals(config.profileTarget.sha256)&&scopeSha256.equals(config.publicOwnGroupScope.sha256)
                &&ownerTask.equals(config.publicOwnGroupScope.taskId)&&ownerSha256.equals(config.publicOwnGroupScope.ownerSha256),
                "GENERAL_BACK_LEASE_MISMATCH");
        observed(config.profileTarget,config.generation,-1,-1);
    }
    /** Called again at the actual dispatch boundary, against the current real
     * task proof. The old serialized token identifier never resolves a Binder. */
    WindowOwnership observed(ProfileInstallation target,String generation,int display,long now)throws BrokerProtocol.Refusal{
        try{
            WindowOwnership w=WindowOwnership.fromWire(windowWire,target);
            need(w.displayId>1&&w.windowId==windowId&&w.taskId==taskId&&w.generation.equals(generation)
                    &&(display<0||w.displayId==display),"GENERAL_BACK_WINDOW_MISMATCH");
            if(now>=0)w.requireMatches(target,generation,display,windowId,taskId,now);
            return w;
        }catch(IllegalArgumentException invalid){throw new BrokerProtocol.Refusal("GENERAL_BACK_WINDOW_INVALID_OR_STALE");}
    }
    void requireCurrent(ProfileInstallation target,String generation,int display,WindowOwnership actual,long now)throws BrokerProtocol.Refusal{
        WindowOwnership old=observed(target,generation,display,now);
        try{actual.requireMatches(target,generation,display,windowId,taskId,now);}
        catch(RuntimeException invalid){throw new BrokerProtocol.Refusal("GENERAL_BACK_CURRENT_WINDOW_INVALID");}
        need(actual.parentTaskId==old.parentTaskId&&actual.fullUid==old.fullUid&&actual.userSerial==old.userSerial
                &&actual.taskTokenId.equals(old.taskTokenId),"GENERAL_BACK_REAL_TASK_CHANGED");
    }
    public Map<String,Object> evidence(){
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("schema",SCHEMA);m.put("input_protocol_version",VERSION);
        m.put("request_id",requestId);m.put("generation",generation);m.put("attempt_id",attemptId);m.put("owner_task_id",ownerTask);
        m.put("owner_sha256",ownerSha256);m.put("model_run_id",modelRun);m.put("observation_id",observation);m.put("graph_sha256",graphSha256);
        m.put("window_set_sha256",windowSetSha256);m.put("target_sha256",targetSha256);m.put("display_scope_sha256",scopeSha256);
        m.put("window_id",windowId);m.put("task_id_android",taskId);m.put("serialized_window_is_authority",false);
        return Collections.unmodifiableMap(m);
    }
    /** At most one object per original attempt for the whole bounded lease.
     * A fresh request id cannot resurrect a partially entered key pair. */
    static final class Attempts {
        private final Set<String> consumed=new LinkedHashSet<String>();
        private final GeneralAppBudget initialBudget;
        Attempts(){this(GeneralAppBudget.STANDARD);}
        Attempts(GeneralAppBudget budget){
            if(budget==null)throw new IllegalArgumentException("initial General budget required");
            initialBudget=budget;
        }
        synchronized Attempt claim(GeneralAppBackRequest request)throws BrokerProtocol.Refusal{
            need(request!=null&&consumed.size()<initialBudget.maxRounds&&!consumed.contains(request.attemptId),"GENERAL_BACK_ATTEMPT_CONSUMED_OR_LIMIT");
            consumed.add(request.attemptId);return new Attempt(request);
        }
    }
    interface Current {void requireCurrent()throws Exception;}
    interface Keys {Object down()throws Exception;Object up()throws Exception;}
    /** Actual production two-event sequencer, also exercised in HOST tests.
     * False, exception, Stop or a lost reply never permits another invocation. */
    static final class Attempt {
        final GeneralAppBackRequest request;private final AtomicBoolean entered=new AtomicBoolean();
        volatile boolean downAttempted,downReturned,upAttempted,upReturned;
        volatile Boolean downAccepted,upAccepted;volatile String phase="claimed";
        Attempt(GeneralAppBackRequest request){this.request=request;}
        boolean perform(Current current,Keys keys)throws Exception{
            need(current!=null&&keys!=null&&entered.compareAndSet(false,true),"GENERAL_BACK_ATTEMPT_ALREADY_ENTERED");
            current.requireCurrent();phase="down";downAttempted=true;
            Object down=keys.down();downReturned=true;downAccepted=down instanceof Boolean?(Boolean)down:null;
            need(Boolean.TRUE.equals(downAccepted),"GENERAL_BACK_DOWN_NOT_CONFIRMED");
            current.requireCurrent();phase="up";upAttempted=true;
            Object up=keys.up();upReturned=true;upAccepted=up instanceof Boolean?(Boolean)up:null;
            need(Boolean.TRUE.equals(upAccepted),"GENERAL_BACK_UP_NOT_CONFIRMED");phase="returned";return true;
        }
        Map<String,Object> evidence(){
            Map<String,Object> m=new LinkedHashMap<String,Object>(request.evidence());m.put("attempt_consumed",true);m.put("phase",phase);
            m.put("down_attempted",downAttempted);m.put("down_returned",downReturned);m.put("down_accepted",downAccepted);
            m.put("up_attempted",upAttempted);m.put("up_returned",upReturned);m.put("up_accepted",upAccepted);
            m.put("replay_allowed",false);m.put("phone_input_attempted",downAttempted||upAttempted);return Collections.unmodifiableMap(m);
        }
    }
    static void need(boolean b,String code)throws BrokerProtocol.Refusal{if(!b)throw new BrokerProtocol.Refusal(code);}
    private static boolean hex32(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static String string(Map<String,Object> m,String key)throws BrokerProtocol.Refusal{Object x=m.get(key);need(x instanceof String,"GENERAL_BACK_FIELD_TYPE");return(String)x;}
    private static long number(Map<String,Object> m,String key)throws BrokerProtocol.Refusal{Object x=m.get(key);need(x instanceof Long,"GENERAL_BACK_FIELD_TYPE");return((Long)x).longValue();}
}
