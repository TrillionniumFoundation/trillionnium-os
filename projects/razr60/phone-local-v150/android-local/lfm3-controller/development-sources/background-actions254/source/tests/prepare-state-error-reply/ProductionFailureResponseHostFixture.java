package org.trillionnium.hepta.background;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;
import org.json.JSONObject;

/** Executes the actual production response(false) serializer with explicitly
 * synthetic in-memory copied evidence. No service lifecycle, Android IPC,
 * device request, live identity or current absence is simulated or claimed. */
public final class ProductionFailureResponseHostFixture {
    private static final String NS="org.trillionnium.hepta.background.";
    private static int platformCalls;
    private static Object allocate(Class<?> c)throws Exception{
        Class<?> unsafe=Class.forName("sun.misc.Unsafe");Field field=unsafe.getDeclaredField("theUnsafe");field.setAccessible(true);
        return unsafe.getMethod("allocateInstance",Class.class).invoke(field.get(null),c);
    }
    private static void set(Object receiver,String name,Object value)throws Exception{
        Field field=receiver.getClass().getDeclaredField(name);field.setAccessible(true);field.set(receiver,value);
    }
    private static Object construct(String name)throws Exception{
        Constructor<?> c=Class.forName(NS+name).getDeclaredConstructor();c.setAccessible(true);return c.newInstance();
    }
    private static Object copied(Object value){
        if(value instanceof JSONObject){Map<String,Object> out=new LinkedHashMap<String,Object>();
            JSONObject j=(JSONObject)value;for(String key:j.keySet())out.put(key,copied(j.get(key)));return out;}
        if(value instanceof JSONArray){List<Object> out=new ArrayList<Object>();for(Object v:(JSONArray)value)out.add(copied(v));return out;}
        // Preserve null keys in the host JSON library's JSONObject(Map) path.
        return value;
    }
    private static JSONObject read(Path path)throws Exception{return new JSONObject(new String(Files.readAllBytes(path),StandardCharsets.UTF_8));}
    private static void surface(Object retirement,JSONObject evidence)throws Exception{
        String[][] booleans={{"requested","admission_irrevocably_retired"},{"workerClaimed","worker_claimed"},
                {"lateWorkerClaimed","late_create_worker_claimed"},{"identityObserved","identity_read_completed"},
                {"adapterEntered","adapter_entered"},{"apiAttempted","api_attempted"},{"apiReturned","api_returned"},
                {"finished","worker_finished"},{"timedOut","deadline_exceeded"}};
        for(String[] pair:booleans)set(retirement,pair[0],evidence.getBoolean(pair[1]));
        set(retirement,"began",evidence.getLong("began_elapsed_ms"));set(retirement,"ended",evidence.getLong("ended_elapsed_ms"));
        set(retirement,"phase",evidence.getString("state"));set(retirement,"identitySource",evidence.getString("identity_source"));
        set(retirement,"failure",evidence.getString("failure_type"));
    }
    public static void main(String[] args)throws Exception{
        Path root=Paths.get(args[0]),output=Paths.get(args[1]);
        JSONObject journal=read(root.resolve("background-session.active.json"));
        Path task=root.resolve("control-tasks/"+journal.getString("task_id"));
        JSONObject terminal=read(task.resolve("background-broker-"+journal.getString("generation")+".bin"));
        JSONObject originalPrepare=read(task.resolve("background-bootstrap.json")).getJSONObject("last_broker_response");
        ProfileTarget target=ProfileTarget.fromWire(journal.getString("profile_target_wire"));
        List<String> argv=new ArrayList<String>();
        for(String[] pair:new String[][]{{"--socket",journal.getString("socket")},{"--owner-uid",String.valueOf(journal.getInt("app_uid"))},
                {"--generation",journal.getString("generation")},{"--allowed-packages",target.packageName},{"--ttl-ms","540000"},
                {"--expires-elapsed-ms",String.valueOf(journal.getLong("expires_elapsed_ms"))},{"--profile-target",journal.getString("profile_target_wire")},
                {"--public-own-group-scope",journal.getString("public_own_group_scope_wire")},
                {"--retained-cleanup-token-sha256",journal.getString("retained_cleanup_token_sha256")}}){argv.add(pair[0]);argv.add(pair[1]);}
        BrokerProtocol.Config config=BrokerProtocol.Config.parse(argv.toArray(new String[0]));
        JSONObject failure=terminal.getJSONObject("operation_failure_diagnostics").getJSONObject("first_failure");
        JSONObject requestJson=new JSONObject().put("version",config.protocolVersion()).put("request_id",failure.getString("request_id"))
                .put("generation",config.generation).put("deadline_elapsed_ms",journal.getLong("expires_elapsed_ms"))
                .put("op","prepare_state").put("target_sha256",target.sha256).put("display_scope_sha256",config.publicOwnGroupScope.sha256);
        BrokerProtocol.Request request=BrokerProtocol.Request.parse(requestJson.toString().getBytes(StandardCharsets.UTF_8));

        Class<?> brokerClass=Class.forName(NS+"BackgroundDisplayBroker");Object broker=allocate(brokerClass);
        set(broker,"config",config);set(broker,"state","CLEANUP_UNKNOWN");set(broker,"terminalReason","FRAMEWORK_OPERATION_FAILED");
        set(broker,"displayId",journal.getInt("display_id"));set(broker,"displayFlags",originalPrepare.getInt("flags"));
        set(broker,"displayName",originalPrepare.getString("display_name"));set(broker,"expires",journal.getLong("expires_elapsed_ms"));
        set(broker,"closing",new AtomicBoolean(true));set(broker,"publicAdmissionRetired",new AtomicBoolean(true));
        set(broker,"fixedIntentProofs",new LinkedHashMap<String,Object>());set(broker,"taskLaunchPolicies",new LinkedHashMap<String,Object>());
        set(broker,"profilePreparing",true);set(broker,"profilePreparationState","PERMISSION_PENDING");
        Object readback=allocate(Class.forName(NS+"ProfilePackages$Readback"));set(readback,"target",target);set(broker,"profileReadback",readback);
        set(broker,"profileCleanupReadback",copied(terminal.getJSONObject("profile_cleanup")));
        Object custody=construct("ProfileDisplayCustody");
        for(String name:new String[]{"beforeCreate","unresolved"}){Method m=custody.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(custody);}
        set(broker,"profileCustody",custody);
        Object surface=construct("PublicOwnGroupSurfaceRetirement");surface(surface,terminal.getJSONObject("public_surface_detach"));set(broker,"publicSurfaceRetirement",surface);
        Object policy=construct("BackgroundDisplayBroker$PublicPolicyFailureAudit");
        set(policy,"first",copied(terminal.getJSONObject("public_policy_diagnostics").get("first_failure")));
        set(policy,"firstOperation",copied(failure));
        set(policy,"firstOperationSourceLocations",copied(terminal.getJSONObject("operation_failure_diagnostics").get("first_failure_source_locations")));
        set(broker,"publicPolicyFailures",policy);
        Object cleanup=construct("BackgroundDisplayBroker$ProfileCleanupFailureAudit");
        set(cleanup,"first",copied(terminal.getJSONObject("profile_cleanup_diagnostics").get("first_failure")));set(broker,"profileCleanupFailures",cleanup);
        Object owned=allocate(Class.forName(NS+"ProfileOwnedTask"));
        set(owned,"lastLeafValidation",copied(terminal.getJSONObject("profile_last_leaf_validation")));
        set(owned,"firstRootRefusal",copied(terminal.getJSONObject("profile_first_root_refusal")));
        Class<?> platformClass=Class.forName(NS+"ProfileOwnedTask$Platform");
        Object platform=Proxy.newProxyInstance(platformClass.getClassLoader(),new Class<?>[]{platformClass},(proxy,method,values)->{
            if("permissionReadMismatchEvidence".equals(method.getName())&&(values==null||values.length==0)){
                platformCalls++;return copied(terminal.getJSONObject("profile_permission_first_read_mismatch"));}
            throw new AssertionError("Unexpected live/effect platform call: "+method.getName());
        });set(owned,"platform",platform);set(broker,"profileOwnedTask",owned);

        Method response=brokerClass.getDeclaredMethod("response",BrokerProtocol.Request.class,boolean.class,String.class,boolean.class);response.setAccessible(true);
        byte[] bytes=(byte[])response.invoke(broker,request,false,"FRAMEWORK_OPERATION_FAILED",false);
        JSONObject reply=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
        if(platformCalls!=1||!failure.getString("request_id").equals(reply.getString("request_id"))
                ||!"prepare_state".equals(reply.getString("operation"))||!"CLEANUP_UNKNOWN".equals(reply.getString("state")))throw new AssertionError("Production response binding");
        for(String key:new String[]{"profile_cleanup","profile_cleanup_diagnostics","profile_last_leaf_validation","profile_first_root_refusal",
                "profile_permission_first_read_mismatch","public_surface_detach","public_policy_diagnostics","operation_failure_diagnostics"})
            if(!PublicProfileBusinessAbsenceRecovery.canonical(reply.getJSONObject(key)).equals(PublicProfileBusinessAbsenceRecovery.canonical(terminal.getJSONObject(key))))
                throw new AssertionError("Production diagnostic copy differs: "+key);
        Files.write(output,bytes);
        System.out.println(new JSONObject().put("schema","hepta.production-failure-response-host-fixture.v1")
                .put("production_method","BackgroundDisplayBroker.response(Request,false,FRAMEWORK_OPERATION_FAILED,false)")
                .put("production_method_executed",true).put("fixture_kind","synthetic_copied_in_memory_state_not_phone_response")
                .put("phone_operations",0).put("live_platform_calls",0).put("copied_diagnostic_port_reads",platformCalls)
                .put("output",output.toString()).put("bytes",bytes.length).put("sha256",ProfileIdentity.sha(bytes)).toString());
    }
}
