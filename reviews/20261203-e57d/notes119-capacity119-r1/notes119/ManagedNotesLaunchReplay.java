package org.trillionnium.hepta.local;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.BrokerProtocol;
import org.trillionnium.hepta.background.FixedIntentTarget;
import org.trillionnium.hepta.background.FixedIntentTools;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileNotesTarget;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Data-only consumer of already recorded managed Notes launch evidence.
 * Every production value is decoded with the exact SDK119 classes. It creates
 * no Session, action ledger, live token, dispatch capability or Android port.
 * The separate original validators must still prove native inference, prompt,
 * grammar, warm-worker lifetime, save/list/reopen and terminal cleanup.
 */
public final class ManagedNotesLaunchReplay {
    public static final String SCHEMA="hepta.actual119.managed-notes-launch-replay.v1";
    public static final String SDK_SHA="432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73";
    private static final String NOTES="com.motorola.stylus";
    private static final Pattern STEP=Pattern.compile("step-([0-9]{2,})-action\\.json");
    private static final Set<String> IDENTITY=keys("task_id","model_run_id","observation_id","source_package",
            "source_window_id","display_id","background_generation","target","action","payload_sha256","attempt_id","attempt_ordinal");
    private final Path root;
    private final Map<String,Map<String,Object>> inputs=new TreeMap<String,Map<String,Object>>();
    private ManagedNotesLaunchReplay(Path root){this.root=root;}
    private static void need(boolean yes,String reason){if(!yes)throw new IllegalArgumentException("managed Notes replay: "+reason);}
    private static Set<String> keys(String... names){return new TreeSet<String>(Arrays.asList(names));}
    private static Set<String> plus(Set<String> base,String... names){Set<String> out=new TreeSet<String>(base);out.addAll(Arrays.asList(names));return out;}
    private static String sha(byte[] raw)throws Exception{
        StringBuilder b=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(raw))
            b.append(Character.forDigit((v&255)>>>4,16)).append(Character.forDigit(v&15,16));return b.toString();
    }
    private static String utf8(byte[] raw)throws Exception{return StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(raw)).toString();}
    private static Object value(Object v){
        if(v==null||v==JSONObject.NULL)return null;
        if(v instanceof JSONObject){Map<String,Object> m=new LinkedHashMap<String,Object>();JSONObject j=(JSONObject)v;
            for(String k:j.keySet())m.put(k,value(j.get(k)));return m;}
        if(v instanceof JSONArray){List<Object> a=new ArrayList<Object>();for(Object x:(JSONArray)v)a.add(value(x));return a;}
        // App receipts embed native performance metrics with fractional values.
        // Preserve those recorded data values; every identity/clock consumer
        // below still requires an actual Integer or Long via number().
        need(v instanceof String||v instanceof Boolean||v instanceof Number,"JSON scalar facts");
        if(v instanceof Double)need(!((Double)v).isNaN()&&!((Double)v).isInfinite(),"finite recorded JSON number");
        if(v instanceof Float)need(!((Float)v).isNaN()&&!((Float)v).isInfinite(),"finite recorded JSON number");return v;
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object v){need(v instanceof Map,"object required");return (Map<String,Object>)v;}
    @SuppressWarnings("unchecked") private static List<Object> list(Object v){need(v instanceof List,"array required");return (List<Object>)v;}
    private static String text(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof String,"string field "+k);return (String)v;}
    private static long number(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Integer||v instanceof Long,"integer field "+k);return ((Number)v).longValue();}
    private static int integer(Map<String,Object> m,String k){long n=number(m,k);need(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE,"bounded integer "+k);return (int)n;}
    private static boolean bool(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Boolean,"boolean field "+k);return (Boolean)v;}
    private static void eq(Object a,Object b,String why){need(NativeAppEvidence.fingerprint(a).equals(NativeAppEvidence.fingerprint(b)),why);}
    private static void id(String v){need(v.matches("[0-9a-f]{32}"),"original 32-hex identity");}
    private static void hash(String v){need(v.matches("[0-9a-f]{64}"),"original digest identity");}
    private static void uuid(String v){need(BrokerProtocol.uuid(v),"original generation/request UUID");}
    private static byte[] stable(Path path,long cap)throws Exception{
        need(path.isAbsolute()&&path.normalize().equals(path)&&path.toRealPath().equals(path)
                &&Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)&&!Files.isSymbolicLink(path),"canonical regular input");
        BasicFileAttributes a=Files.readAttributes(path,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
        need(a.size()>=0&&a.size()<=cap&&((Number)Files.getAttribute(path,"unix:nlink",LinkOption.NOFOLLOW_LINKS)).longValue()==1,"bounded single-link original");
        byte[] raw=Files.readAllBytes(path);BasicFileAttributes z=Files.readAttributes(path,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
        need(a.size()==raw.length&&a.size()==z.size()&&a.lastModifiedTime().equals(z.lastModifiedTime())
                &&a.fileKey()!=null&&a.fileKey().equals(z.fileKey())&&!Files.isSymbolicLink(path),"input changed during full read");return raw;
    }
    private byte[] read(String rel)throws Exception{
        need(rel.matches("(?:task/[A-Za-z0-9_.-]+|runs/[0-9a-f]{32}/[A-Za-z0-9_.-]+)"),"closed original collection path");
        Path path=root.resolve(rel);byte[] raw=stable(path,32L*1024*1024);
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("relative_path",rel);r.put("bytes",raw.length);r.put("sha256",sha(raw));
        if(inputs.containsKey(rel))eq(inputs.get(rel),r,"same original file changed between uses");else inputs.put(rel,r);return raw;
    }
    private Map<String,Object> object(String rel)throws Exception{return map(value(new JSONObject(utf8(read(rel)))));}
    private List<String> members(String regex)throws Exception{
        List<String> out=new ArrayList<String>();try(java.util.stream.Stream<Path> stream=Files.list(root.resolve("task"))){
            stream.filter(p->p.getFileName().toString().matches(regex)).forEach(p->out.add(p.getFileName().toString()));}
        Collections.sort(out);return out;
    }
    private static void loaded(Class<?> c,Path sdk)throws Exception{
        need(c.getProtectionDomain().getCodeSource()!=null&&Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(sdk),
                "production class outside exact SDK: "+c.getName());
    }
    private static Map<String,Object> actionFacts(ActionDecision a){
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("action",a.action);m.put("observation_id",a.observationId);
        if(a.appLabel!=null)m.put("app_label",a.appLabel);m.put("package",a.packageName);
        if(a.nodeId!=null){m.put("node_label",a.nodeLabel);m.put("node_id",a.nodeId);}if(a.x>=0){m.put("x",a.x);m.put("y",a.y);}
        if(a.text!=null)m.put("text",a.text);if(a.direction!=null)m.put("direction",a.direction);if(a.durationMs>=0)m.put("duration_ms",a.durationMs);
        if(a.observedField!=null){m.put("observed_field",a.observedField);m.put("observed_value",a.observedValue);}
        if(a.query!=null)m.put("query",a.query);if(a.offset>=0)m.put("offset",a.offset);
        if(a.status!=null)m.put("status",a.status);if(a.summary!=null)m.put("summary",a.summary);if(!a.reason.isEmpty())m.put("reason",a.reason);return m;
    }
    private static WindowOwnership window(Map<String,Object> raw,ProfileTarget target,boolean accessibility){
        Map<String,Object> p=new LinkedHashMap<String,Object>(raw);
        if(accessibility)need("android16_a11y_public_parcel_checked_v1".equals(p.remove("accessibility_task_id_source")),"actual accessibility task provenance");
        WindowOwnership constructed=new WindowOwnership(target,text(p,"generation"),integer(p,"display_id"),integer(p,"window_id"),
                integer(p,"task_id"),integer(p,"parent_task_id"),text(p,"task_token_id"),text(p,"proof_id"),integer(p,"user_id"),
                number(p,"user_serial"),integer(p,"full_uid"),number(p,"observed_elapsed_ms"),number(p,"expires_elapsed_ms"));
        WindowOwnership decoded=WindowOwnership.fromWire(constructed.wire(),target);
        eq(decoded.evidence(),p,"complete actual managed window fields");need(decoded.displayId>1,"only owned virtual displays");return decoded;
    }
    private static void sameLeaf(WindowOwnership a,WindowOwnership b,String why){
        need(a.generation.equals(b.generation)&&a.targetSha256.equals(b.targetSha256)&&a.displayId==b.displayId&&a.taskId==b.taskId
                &&a.parentTaskId==b.parentTaskId&&a.taskTokenId.equals(b.taskTokenId)&&a.userId==b.userId
                &&a.userSerial==b.userSerial&&a.fullUid==b.fullUid,why);
    }
    private static Map<String,Object> selection(Map<String,Object> bg){
        need("background".equals(text(bg,"mode"))&&!bool(bg,"main_display_fallback")&&!bool(bg,"home_allowed")
                &&"public_own_group_no_credentials_v1".equals(text(bg,"display_scope_mode"))
                &&"immutable_start_selection".equals(text(bg,"display_scope_mode_source"))&&!bool(bg,"display_scope_mode_grants_authority"),"original public managed-display selection");
        need(list(bg.get("allowed_packages")).equals(Collections.singletonList(NOTES))&&NOTES.equals(text(bg,"bootstrap_package")),"Notes-only selected scope");
        Map<String,Object> s=new LinkedHashMap<String,Object>(bg);s.remove("generation");s.remove("display_id");s.remove("actual_profile_window");return s;
    }
    private static WindowOwnership observed(Map<String,Object> o,ProfileTarget target){
        Map<String,Object> bg=map(o.get("background_session")),w=map(o.get("window"));selection(bg);
        need(NOTES.equals(text(o,"package"))&&"observed".equals(text(w,"metadata_status"))&&integer(w,"type")==1
                &&integer(o,"window_id")==integer(w,"window_id")&&integer(w,"display_id")==integer(bg,"display_id")&&integer(bg,"display_id")>1,"one actual owned Notes application window");
        need(target.same(ProfileTarget.fromWire(text(bg,"profile_target_wire")))&&target.sha256.equals(text(bg,"profile_target_sha256")),"original observation target installation");
        WindowOwnership p=window(map(bg.get("actual_profile_window")),target,true);
        p.requireMatches(target,text(bg,"generation"),integer(bg,"display_id"),integer(o,"window_id"),p.taskId,number(o,"captured_elapsed_ms"));return p;
    }
    /** Reconstruct only the documented canonical data wire, then let the exact
     * production decoder validate it and compare every emitted evidence field. */
    private static ProfileNotesTarget component(Map<String,Object> p,ProfileTarget target)throws Exception{
        ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(b);
        d.writeUTF(ProfileNotesTarget.SCHEMA);d.writeUTF(target.sha256);d.writeUTF(text(p,"app_label"));
        d.writeUTF(text(p,"task_affinity"));d.writeInt(integer(p,"activity_flags"));d.flush();
        ProfileNotesTarget result=ProfileNotesTarget.fromWire(Base64.getUrlEncoder().withoutPadding().encodeToString(b.toByteArray()),target);
        eq(result.evidence(),p,"every installed managed SEND-component field");return result;
    }
    private static Map<String,Object> identity(Map<String,Object> m){Map<String,Object> out=new LinkedHashMap<String,Object>();
        for(String k:IDENTITY){need(m.containsKey(k),"complete fixed-intent identity field "+k);out.put(k,m.get(k));}return out;}
    private static Map<String,Long> phases(Map<String,Object> execution){
        need(!bool(execution,"phases_truncated"),"complete recorded action phase list");List<Object> rows=list(execution.get("phases"));
        need(!rows.isEmpty()&&rows.size()<=64,"bounded actual phase list");Map<String,Long> out=new LinkedHashMap<String,Long>();long prior=number(execution,"queued_elapsed_ms");
        Set<String> selected=keys("effect_entered","effect_returned","worker_drained","callback_published");
        for(Object item:rows){Map<String,Object> row=map(item);need(row.keySet().equals(keys("phase","elapsed_ms")),"exact actual phase record");
            String name=text(row,"phase");long at=number(row,"elapsed_ms");need(at>=prior&&at<number(execution,"deadline_elapsed_ms"),"original action phase clocks");prior=at;
            if(selected.contains(name))need(out.put(name,at)==null,"one actual effect/return/drain/callback");}
        need(out.keySet().equals(selected)&&out.get("effect_entered")<=out.get("effect_returned")
                &&out.get("effect_returned")<=out.get("worker_drained")&&out.get("worker_drained")<=out.get("callback_published")
                &&out.get("worker_drained").longValue()==number(execution,"worker_drained_elapsed_ms"),"same serial action completion phases");return out;
    }
    private Map<String,Object> parent(String name,Map<String,Object> receipt,Map<String,Object> owner,Map<String,Object> journal)throws Exception{
        Matcher match=STEP.matcher(name);need(match.matches(),"ordinary model parent filename");int step=Integer.parseInt(match.group(1));
        String prefix=name.substring(0,name.length()-"-action.json".length());String task=text(owner,"task_id"),run=text(receipt,"model_run_id");id(task);id(run);
        need(bool(receipt,"model_issued")&&bool(receipt,"accepted")&&bool(receipt,"dispatched")&&!bool(receipt,"stale"),"accepted actual model-issued launch");
        Map<String,Object> before=object("task/"+prefix+"-before.json"),after=object("task/"+prefix+"-after.json");
        Map<String,Object> bg=map(before.get("background_session")),actualBg=map(receipt.get("background_session"));
        String generation=text(bg,"generation");uuid(generation);int display=integer(bg,"display_id");
        ProfileTarget target=ProfileTarget.fromWire(text(bg,"profile_target_wire"));ProfileNotesTarget.requireTarget(target);
        WindowOwnership observedBefore=observed(before,target),observedAfter=observed(after,target);sameLeaf(observedBefore,observedAfter,"before/after must retain the original profile leaf");
        need(!text(before,"observation_id").equals(text(after,"observation_id"))&&number(after,"captured_elapsed_ms")>number(before,"captured_elapsed_ms"),"fresh distinct post-launch observation");
        eq(selection(bg),selection(map(after.get("background_session"))),"after frame cannot change the selected profile scope");
        eq(selection(bg),actualBg.get("selection"),"dispatch session uses the original immutable selection");
        need(task.equals(text(actualBg,"task_id"))&&text(owner,"instruction_utf8_sha256").equals(text(actualBg,"owner_sha256"))
                &&generation.equals(text(actualBg,"generation"))&&display==integer(actualBg,"display_id")&&!bool(actualBg,"retired")
                &&"ACTIVE".equals(text(actualBg,"state"))&&bool(actualBg,"profile_isolation_required")
                &&target.same(ProfileTarget.fromWire(text(actualBg,"profile_target_wire")))&&target.sha256.equals(text(actualBg,"profile_target_sha256")),"live recorded dispatch session identity");
        byte[] raw=read("runs/"+run+"/raw-text.txt");need(raw.length>0&&raw.length<=16384,"bounded complete model decision");
        Map<String,Object> app=object("runs/"+run+"/app-receipt.json");need(run.equals(text(app,"run_id"))
                &&ActionDecision.FIXED_INTENT_ACTION_SCHEMA.equals(text(app,"grammar_schema")),"explicit original v6 fixed-intent schema");
        ActionDecision action=ActionDecision.parse(utf8(raw),ActionDecision.FIXED_INTENT_ACTION_SCHEMA);
        need("notes.create".equals(action.action)&&NOTES.equals(action.packageName)&&action.observationId.equals(text(before,"observation_id")),"same model-selected managed Notes action");
        eq(actionFacts(action),receipt.get("action"),"complete SDK-decoded action and original receipt fields");
        FixedIntentTools.forAction(action.action).validatePayload(action.text);
        List<String> modelFiles=members(Pattern.quote(prefix)+"-model-[01]\\.json");Map<String,Object> model=null;String modelFile=null;
        for(String f:modelFiles){Map<String,Object> m=object("task/"+f);if(run.equals(m.get("run_id"))){need(model==null,"one original model attempt for parent");model=m;modelFile=f;}}
        need(model!=null&&action.observationId.equals(text(model,"observation_id"))&&utf8(raw).equals(text(model,"raw_text"))
                &&text(owner,"instruction_utf8_sha256").equals(text(model,"original_instruction_sha256")),"same original owner/model output bytes");
        Map<String,Object> result=map(receipt.get("fixed_intent"));need(result.keySet().equals(plus(IDENTITY,"schema","attempt_consumed","automatic_retry_allowed",
                "dispatch_attempted","api_accepted","result","requested_outcome","goal_independently_verified","saved_or_search_results_verified","broker_response")),"complete managed fixed-intent result fields");
        need("hepta.fixed-intent-result.v1".equals(text(result,"schema"))&&bool(result,"attempt_consumed")&&!bool(result,"automatic_retry_allowed")
                &&bool(result,"dispatch_attempted")&&bool(result,"api_accepted")&&"launch_accepted".equals(text(result,"result"))
                &&FixedIntentTools.forAction(action.action).outcome.equals(text(result,"requested_outcome"))&&!bool(result,"goal_independently_verified")&&!bool(result,"saved_or_search_results_verified"),"launch acceptance has no saved-note authority");
        Map<String,Object> targetFacts=map(result.get("target"));ProfileNotesTarget notes=component(map(targetFacts.get("profile_notes_component")),target);
        FixedIntentTarget fixed=FixedIntentTarget.managedNotes(notes);eq(fixed.evidence(),targetFacts,"all installed target-user fixed target fields");
        need(ObservedAppLabels.project(fixed.appLabel).equals(action.appLabel)&&"installed_target_user_package_manager".equals(text(targetFacts,"source")),"exact supplied installed managed app label");
        String attempt=text(result,"attempt_id"),payload=FixedIntentTarget.payloadSha256(action.text);hash(attempt);
        need(task.equals(text(result,"task_id"))&&run.equals(text(result,"model_run_id"))&&action.observationId.equals(text(result,"observation_id"))
                &&NOTES.equals(text(result,"source_package"))&&"notes.create".equals(text(result,"action"))&&payload.equals(text(result,"payload_sha256"))
                &&generation.equals(text(result,"background_generation"))&&display==integer(result,"display_id")&&observedBefore.windowId==integer(result,"source_window_id"),"complete original attempt payload/source identity");
        int ordinal=integer(result,"attempt_ordinal");need(ordinal==1&&attempt.equals(FixedIntentTarget.payloadSha256(task+"|"+ordinal+"|notes.create|"+payload)),"once-only task/tool/payload attempt ID");
        eq(identity(result),identity(journal),"exact durable before-call consumed journal");
        Map<String,Object> broker=map(result.get("broker_response"));
        need(integer(broker,"version")==BrokerProtocol.PUBLIC_OWN_GROUP_PROFILE_VERSION&&bool(broker,"ok")&&bool(broker,"dispatched")
                &&"ACTIVE".equals(text(broker,"state"))&&"profile_notes_create".equals(text(broker,"operation"))
                &&generation.equals(text(broker,"generation"))&&display==integer(broker,"display_id")&&("hepta-bg-"+generation).equals(text(broker,"display_name"))
                &&number(broker,"expires_elapsed_ms")==number(actualBg,"expires_elapsed_ms")
                &&text(actualBg,"public_own_group_scope_sha256").equals(text(broker,"display_scope_sha256"))
                &&!bool(broker,"public_scope_admission_retired")&&!bool(broker,"public_scope_closing"),"same active owned profile broker response");
        uuid(text(broker,"request_id"));need(target.same(ProfileTarget.fromWire(text(broker,"profile_target_wire"))),"broker target-user installation");
        Map<String,Object> proof=map(broker.get("fixed_intent"));
        need(proof.keySet().equals(keys("schema","request_id","generation","display_id","action","attempt_id","payload_sha256","target",
                "owned_window_before_wire","same_leaf","attempt_consumed","resolved_type","saved_note_verified")),"complete actual managed broker proof");
        need("hepta.profile-notes-fixed-intent.v1".equals(text(proof,"schema"))&&text(broker,"request_id").equals(text(proof,"request_id"))
                &&generation.equals(text(proof,"generation"))&&display==integer(proof,"display_id")&&"notes.create".equals(text(proof,"action"))
                &&attempt.equals(text(proof,"attempt_id"))&&payload.equals(text(proof,"payload_sha256"))&&bool(proof,"attempt_consumed")
                &&"text/plain".equals(text(proof,"resolved_type"))&&!bool(proof,"saved_note_verified"),"original managed SEND broker attempt");
        eq(fixed.evidence(),proof.get("target"),"same exact target in broker and app results");
        WindowOwnership serverBefore=WindowOwnership.fromWire(text(proof,"owned_window_before_wire"),target);
        sameLeaf(observedBefore,serverBefore,"broker cannot replace original owned profile leaf");
        need(serverBefore.windowId==observedBefore.windowId,"same pre-dispatch application window");
        Map<String,Object> execution=map(receipt.get("action_execution"));
        need("hepta.action-execution.v1".equals(text(execution,"schema"))&&"serial_action_worker".equals(text(execution,"execution_kind"))
                &&task.equals(text(execution,"task_id"))&&run.equals(text(execution,"model_run_id"))&&action.observationId.equals(text(execution,"observation_id"))
                &&text(receipt,"task_authorization_sha256").equals(text(execution,"authorization_sha256"))&&generation.equals(text(execution,"background_generation"))
                &&display==integer(execution,"display_id")&&observedBefore.windowId==integer(execution,"window_id"),"same original serial action worker");
        id(text(execution,"operation_id"));for(String k:Arrays.asList("effect_entered","effect_returned","api_accepted","worker_drained","callback_published","callback_authority_current"))need(bool(execution,k),"completed same action worker "+k);
        need(!bool(execution,"retired")&&execution.containsKey("retirement_reason")&&execution.get("retirement_reason")==null&&!bool(execution,"automatic_redispatch"),"current drained action without retry");
        long queued=number(execution,"queued_elapsed_ms"),deadline=number(execution,"deadline_elapsed_ms");Map<String,Long> phases=phases(execution);
        need(queued>=number(before,"captured_elapsed_ms")&&queued>=number(actualBg,"created_elapsed_ms")&&deadline>queued&&deadline-queued<=8000
                &&deadline<=number(actualBg,"expires_elapsed_ms")&&number(after,"captured_elapsed_ms")>=phases.get("effect_returned"),"original action, lease and fresh after clocks");
        WindowOwnership live=window(map(execution.get("live_profile_before_effect")),target,false);sameLeaf(observedBefore,live,"Service must retain original profile leaf");
        live.requireMatches(target,generation,display,observedBefore.windowId,observedBefore.taskId,phases.get("effect_entered"));
        serverBefore.requireMatches(target,generation,display,observedBefore.windowId,observedBefore.taskId,serverBefore.observedElapsedMs);
        need(serverBefore.observedElapsedMs>=phases.get("effect_entered")&&serverBefore.observedElapsedMs<=phases.get("effect_returned"),"broker window was read inside this actual effect");
        Map<String,Object> same=map(proof.get("same_leaf"));
        need(same.keySet().equals(keys("schema","generation","target_identity_sha256","component_sha256","attempt_id","display_id","task_id","parent_task_id",
                "task_token_id","target_uid","user_id","user_serial","original_deadline_elapsed_ms","claimed","api_returned","framework_result",
                "same_original_leaf_confirmed","retained_root_and_cookie_options_bound","serialized_task_id_is_authority","new_leaf_allowed","saved_note_verified")),"complete same-leaf launch record");
        need("hepta.profile-notes-same-leaf.v1".equals(text(same,"schema"))&&generation.equals(text(same,"generation"))&&target.sha256.equals(text(same,"target_identity_sha256"))
                &&notes.sha256.equals(text(same,"component_sha256"))&&attempt.equals(text(same,"attempt_id"))&&display==integer(same,"display_id")
                &&observedBefore.taskId==integer(same,"task_id")&&observedBefore.parentTaskId==integer(same,"parent_task_id")
                &&observedBefore.taskTokenId.equals(text(same,"task_token_id"))&&target.fullUid==integer(same,"target_uid")&&integer(same,"user_id")==10&&number(same,"user_serial")==10
                &&bool(same,"claimed")&&bool(same,"api_returned")&&integer(same,"framework_result")==0&&bool(same,"same_original_leaf_confirmed")
                &&bool(same,"retained_root_and_cookie_options_bound")&&!bool(same,"serialized_task_id_is_authority")&&!bool(same,"new_leaf_allowed")&&!bool(same,"saved_note_verified"),"original retained root/cookie/leaf launch confirmed");
        long rpcDeadline=number(same,"original_deadline_elapsed_ms");
        need(rpcDeadline==serverBefore.expiresElapsedMs&&rpcDeadline>serverBefore.observedElapsedMs&&rpcDeadline-serverBefore.observedElapsedMs<=4000
                &&rpcDeadline<=deadline&&rpcDeadline<=number(actualBg,"expires_elapsed_ms"),"original bounded Notes RPC deadline and broker window expiry");
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("step",step);out.put("action_receipt","task/"+name);out.put("model_run_id",run);
        out.put("step_model_receipt","task/"+modelFile);out.put("native_raw_output","runs/"+run+"/raw-text.txt");out.put("raw_text_sha256",sha(raw));
        out.put("fixed_intent_attempt_id",attempt);out.put("fixed_intent_binding_valid",true);out.put("verified",true);out.put("fixed_intent_api_accepted",true);
        out.put("fixed_intent_requested_outcome",FixedIntentTools.forAction(action.action).outcome);out.put("fixed_intent_goal_independently_verified",false);
        out.put("fixed_intent_saved_or_search_results_verified",false);out.put("target_source",fixed.evidence().get("source"));out.put("target_identity_sha256",target.sha256);
        out.put("component_sha256",notes.sha256);out.put("user_id",10);out.put("user_serial",10L);out.put("full_uid",target.fullUid);out.put("display_id",display);
        out.put("original_profile_task_id",observedBefore.taskId);out.put("original_profile_parent_task_id",observedBefore.parentTaskId);out.put("original_profile_task_token_id",observedBefore.taskTokenId);
        out.put("same_original_leaf_verified",true);out.put("original_rpc_deadline_elapsed_ms",rpcDeadline);out.put("native_model_grammar_and_saved_note_validation_separate",true);return out;
    }
    private Map<String,Object> replay()throws Exception{
        Map<String,Object> owner=object("task/owner.json");id(text(owner,"task_id"));
        need(sha(text(owner,"instruction").getBytes(StandardCharsets.UTF_8)).equals(text(owner,"instruction_utf8_sha256")),"complete immutable owner bytes");
        List<String> journals=members("fixed-intent-.*-attempt\\.json");need(journals.equals(Collections.singletonList("fixed-intent-01-attempt.json")),"one consumed managed Notes attempt; no cross-app fixed tool or unparsed journal");
        Map<String,Object> journal=object("task/"+journals.get(0));need(journal.keySet().equals(plus(IDENTITY,"schema","stage","attempt_consumed","automatic_retry_allowed"))
                &&"hepta.fixed-intent-attempt.v1".equals(text(journal,"schema"))&&"consumed_before_call".equals(text(journal,"stage"))
                &&bool(journal,"attempt_consumed")&&!bool(journal,"automatic_retry_allowed")&&"notes.create".equals(text(journal,"action")),"exact durable consumed-before-call managed journal");
        List<Object> parents=new ArrayList<Object>();for(String name:members("step-[0-9]{2,}-action\\.json")){
            Map<String,Object> receipt=object("task/"+name),action=map(receipt.get("action"));
            if("notes.create".equals(action.get("action")))parents.add(parent(name,receipt,owner,journal));
        }
        need(parents.size()==1,"exactly one independently bound model Notes parent");
        // Re-read every complete original before publication. The Python caller
        // will independently rehash this full input list and join its validators.
        for(Map<String,Object> row:new ArrayList<Map<String,Object>>(inputs.values()))read(text(row,"relative_path"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SCHEMA);out.put("passed",true);out.put("sdk_sha256",SDK_SHA);
        out.put("task_id",owner.get("task_id"));out.put("owner_sha256",owner.get("instruction_utf8_sha256"));out.put("parents",parents);
        out.put("inputs",new ArrayList<Map<String,Object>>(inputs.values()));out.put("phone_operations",0);out.put("business_qualified",false);
        out.put("android_ports",Collections.emptyList());out.put("production_overlay_classes",Collections.emptyList());out.put("action_authority_created",false);
        out.put("native_model_grammar_session_and_saved_note_validation_separate",true);out.put("original_terminal_cleanup_join_required",true);return out;
    }
    public static void main(String[] args)throws Exception{
        need(args.length==3,"collectionRoot, exactSDK and create-only output required");Path root=Paths.get(args[0]).toAbsolutePath().normalize();
        need(root.toRealPath().equals(root)&&Files.isDirectory(root)&&Files.isDirectory(root.resolve("task")),"canonical actual collection");
        Path sdk=Paths.get(args[1]).toAbsolutePath().normalize();need(sha(stable(sdk,8L*1024*1024)).equals(SDK_SHA),"exact actual SDK119 SHA");
        for(Class<?> c:new Class<?>[]{ActionDecision.class,NativeAppEvidence.class,ObservedAppLabels.class,ProfileIdentity.class,
                ProfileTarget.class,ProfileNotesTarget.class,WindowOwnership.class,FixedIntentTarget.class,FixedIntentTools.class,BrokerProtocol.class})loaded(c,sdk);
        Path output=Paths.get(args[2]).toAbsolutePath().normalize();need(!output.startsWith(root)&&!Files.exists(output)&&output.getParent().toRealPath().equals(output.getParent()),"new independent HOST output");
        Map<String,Object> result=new ManagedNotesLaunchReplay(root).replay();need(sha(stable(sdk,8L*1024*1024)).equals(SDK_SHA),"SDK unchanged");
        byte[] raw=(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8);Files.write(output,raw,StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("schema",SCHEMA).put("passed",true).put("parents",list(result.get("parents")).size())
                .put("output_sha256",sha(raw)).put("phone_operations",0).put("business_qualified",false).toString());
    }
}
