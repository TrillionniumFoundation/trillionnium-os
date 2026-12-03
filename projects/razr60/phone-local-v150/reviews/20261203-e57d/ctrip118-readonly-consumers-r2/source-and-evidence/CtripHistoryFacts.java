package org.trillionnium.hepta.local;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Pure facts from retained original bytes and the actual 118 compiled SDK.
 * No Session, live guard, clock, lease, permit, Service, or dispatcher is made.
 * WindowOwnership is a historical value, as in NativeFrameReplay. The sole
 * NativeAppSession call is its pure static cleanup-field consumer.
 */
public final class CtripHistoryFacts {
    private static final String SDK_SHA = "fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92";
    private static final Pattern STEP = Pattern.compile("step-([0-9]{2})-action[.]json");

    private static void need(boolean value, String why) {
        if (!value) throw new IllegalArgumentException(why);
    }
    private static String sha(byte[] bytes) throws Exception {
        StringBuilder result = new StringBuilder();
        for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes))
            result.append(Character.forDigit((value & 255) >>> 4, 16)).append(Character.forDigit(value & 15, 16));
        return result.toString();
    }
    private static byte[] read(Path root, String name) throws Exception {
        Path p = root.resolve(name).normalize();
        need(p.startsWith(root) && p.toRealPath().equals(p) && !Files.isSymbolicLink(p)
                && Files.isRegularFile(p) && ((Number) Files.getAttribute(p, "unix:nlink")).longValue() == 1
                && Files.size(p) <= 32L * 1024 * 1024, "bounded complete single-link original: " + name);
        return Files.readAllBytes(p);
    }
    private static String utf8(byte[] bytes) throws Exception {
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
    }
    private static Map<String,Object> object(byte[] bytes) throws Exception {
        return map(value(new JSONObject(utf8(bytes))));
    }
    private static Object value(Object v) {
        if (v == null || v == JSONObject.NULL) return null;
        if (v instanceof JSONObject) {
            Map<String,Object> out = new LinkedHashMap<String,Object>();
            JSONObject j = (JSONObject) v;
            for (String k : j.keySet()) out.put(k, value(j.get(k)));
            return out;
        }
        if (v instanceof JSONArray) {
            List<Object> out = new ArrayList<Object>();
            for (Object x : (JSONArray) v) out.add(value(x));
            return out;
        }
        need(v instanceof String || v instanceof Boolean || v instanceof Integer || v instanceof Long,
                "strict scalar facts");
        return v;
    }
    @SuppressWarnings("unchecked")
    private static Map<String,Object> map(Object value) {
        need(value instanceof Map, "object fact required");
        return (Map<String,Object>) value;
    }
    private static String text(Map<String,Object> m, String k) {
        need(m.get(k) instanceof String, "string fact: " + k); return (String) m.get(k);
    }
    private static long number(Map<String,Object> m, String k) {
        Object v = m.get(k); need(v instanceof Integer || v instanceof Long, "integer fact: " + k);
        return ((Number) v).longValue();
    }
    private static int integer(Map<String,Object> m, String k) {
        long v = number(m, k); need(v >= Integer.MIN_VALUE && v <= Integer.MAX_VALUE, "bounded integer"); return (int) v;
    }
    private static void equal(Object a, Object b, String why) {
        need(NativeAppEvidence.fingerprint(a).equals(NativeAppEvidence.fingerprint(b)), why);
    }
    private static void loaded(Class<?> c, Path sdk) throws Exception {
        need(c.getProtectionDomain().getCodeSource() != null
                && Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(sdk),
                "production class outside exact SDK: " + c.getName());
    }
    private static Map<String,Object> projection(ActionDecision a) {
        // Exact output-field projection of LocalTaskController.answerJson; the
        // decision itself is parsed by the unchanged production ActionDecision.
        Map<String,Object> m = new LinkedHashMap<String,Object>();
        m.put("action", a.action); m.put("observation_id", a.observationId);
        if (a.appLabel != null) m.put("app_label", a.appLabel);
        m.put("package", a.packageName);
        if (a.nodeId != null) {m.put("node_label", a.nodeLabel); m.put("node_id", a.nodeId);}
        if (a.x >= 0) {m.put("x", a.x); m.put("y", a.y);}
        if (a.text != null) m.put("text", a.text);
        if (a.direction != null) m.put("direction", a.direction);
        if (a.durationMs >= 0) m.put("duration_ms", a.durationMs);
        if (a.observedField != null) {m.put("observed_field", a.observedField); m.put("observed_value", a.observedValue);}
        if (a.query != null) m.put("query", a.query);
        if (a.offset >= 0) m.put("offset", a.offset);
        if (a.status != null) m.put("status", a.status);
        if (a.summary != null) m.put("summary", a.summary);
        if (!a.reason.isEmpty()) m.put("reason", a.reason);
        return m;
    }
    private static WindowOwnership window(ProfileTarget target, Map<String,Object> p) {
        WindowOwnership w = new WindowOwnership(target, text(p,"generation"), integer(p,"display_id"), integer(p,"window_id"),
                integer(p,"task_id"), integer(p,"parent_task_id"), text(p,"task_token_id"), text(p,"proof_id"),
                integer(p,"user_id"), number(p,"user_serial"), integer(p,"full_uid"),
                number(p,"observed_elapsed_ms"), number(p,"expires_elapsed_ms"));
        equal(w.evidence(), p, "complete historical profile-window fields"); return w;
    }
    public static void main(String[] args) throws Exception {
        need(args.length == 3, "collection root, exact actual118 SDK, create-only output");
        Path root = Paths.get(args[0]).toRealPath(), sdk = Paths.get(args[1]).toRealPath(), output = Paths.get(args[2]);
        need(SDK_SHA.equals(sha(Files.readAllBytes(sdk))), "fixed actual118 SDK bytes");
        for (Class<?> c : new Class<?>[]{ActionDecision.class, NativeAppEvidence.class, NativeAppGoal.class,
                NativeAppSession.class, BackgroundSession.class, ProfileTarget.class, WindowOwnership.class}) loaded(c, sdk);
        Map<String,Object> owner = object(read(root,"task/owner.json"));
        Map<String,Object> binding = object(read(root,"task/native-app-binding.json"));
        Map<String,Object> goal = map(binding.get("goal"));
        need(!goal.containsKey("date_normalization"), "relative-date archive needs its explicit DeviceDateBasis consumer");
        NativeAppGoal parsed = NativeAppGoal.parse(text(owner,"instruction"), NativeAppGoal.CTRIP_PACKAGE);
        need(parsed != null && NativeAppGoal.FLIGHT_RESULTS.equals(parsed.kind), "actual literal Ctrip query owner");
        parsed.requireBinding(text(owner,"instruction"), NativeAppGoal.CTRIP_PACKAGE);
        equal(parsed.evidence(), goal, "complete immutable owner parsed by actual SDK");

        List<Path> actions = new ArrayList<Path>();
        try (java.util.stream.Stream<Path> stream = Files.list(root.resolve("task"))) {
            stream.filter(p -> STEP.matcher(p.getFileName().toString()).matches()).forEach(actions::add);
        }
        Collections.sort(actions, Comparator.comparing(Path::toString));
        JSONArray rows = new JSONArray();
        for (Path path : actions) {
            Matcher match = STEP.matcher(path.getFileName().toString()); need(match.matches(), "action filename");
            String prefix = "step-" + match.group(1);
            Map<String,Object> action = object(read(root,"task/"+path.getFileName()));
            String run = text(action,"model_run_id");
            Map<String,Object> selected = null; int attempt = -1;
            for (int i = 0; i <= 1; i++) {
                String leaf = "task/" + prefix + "-model-" + i + ".json";
                if (!Files.exists(root.resolve(leaf))) continue;
                Map<String,Object> m = object(read(root,leaf));
                if (run.equals(m.get("run_id"))) {need(selected == null,"one same-step selected model"); selected=m; attempt=i;}
            }
            need(selected != null,"selected model original required");
            String raw = text(selected,"raw_text");
            Map<String,Object> strict = ActionDecision.strictFields(raw);
            boolean calendar = "hepta.native-calendar-select-date.v3".equals(selected.get("schema"));
            JSONObject row = new JSONObject().put("step", Integer.parseInt(match.group(1))).put("attempt",attempt)
                    .put("model_run_id",run).put("raw_sha256",sha(raw.getBytes(StandardCharsets.UTF_8)))
                    .put("strict_fields",new JSONObject(strict)).put("typed_calendar",calendar);
            if (calendar) {
                need(attempt == 0 && "calendar.read_days".equals(strict.get("action")),
                        "actual118 controller requires one projected visible-day proposal");
                row.put("date_proof_created",false).put("dispatch_authority_created",false);
            } else {
                Map<String,Object> budget = object(read(root,"task/"+prefix+"-budget-"+attempt+".json"));
                String schema = text(budget,"grammar_schema");
                Map<String,Object> actual = projection(ActionDecision.parse(raw,schema));
                equal(actual, action.get("action"), "actual SDK parsed decision equals exact action receipt");
                row.put("grammar_schema",schema).put("parsed_action",new JSONObject(actual));
            }
            rows.put(row);
        }
        Map<String,Object> result = object(read(root,"task/result.json"));
        Map<String,Object> completion = map(result.get("completion_evidence"));
        Map<String,Object> terminal = map(completion.get("terminal_native_completion"));
        Map<String,Object> background = map(result.get("background_session"));
        ProfileTarget target = ProfileTarget.fromWire(text(background,"profile_target_wire"));
        equal(target.evidence(),binding.get("profile_target"),"same original installed profile target");
        WindowOwnership w = window(target,map(terminal.get("final_actual_profile_window")));
        Map<String,Object> originalCleanup = object(read(root,"task/background-cleanup.json"));
        equal(originalCleanup,result.get("background_cleanup"),"complete actual background-cleanup record");
        JSONObject rawCleanup = new JSONObject(map(originalCleanup.get("profile_cleanup")));
        boolean publicCleanup = rawCleanup.has("public_foreign_recent_history") || rawCleanup.has("recents_absence_scope");
        Map<String,Object> fields = map(value(BackgroundSession.profileCleanupFieldView(rawCleanup,publicCleanup)));
        if (publicCleanup) {
            Map<String,Object> history = map(fields.remove("public_foreign_recent_history"));
            Object scope = fields.remove("recents_absence_scope");
            need("hepta.public-profile-history-custody.v1".equals(history.get("schema"))
                        && "owned_target_only_with_foreign_history_preserved".equals(scope)
                    || "hepta.public-profile-history-custody.v2".equals(history.get("schema"))
                        && "owned_target_only_with_unrelated_physical_history_audited".equals(scope)
                    || "hepta.public-profile-history-custody.v3".equals(history.get("schema"))
                        && "owned_target_only_with_preserved_target_dormant_history".equals(scope),
                    "actual preserved public-history projection");
        }
        equal(fields,terminal.get("profile_cleanup"),"complete original cleanup fields after actual SDK diagnostic validation");
        boolean clean = NativeAppSession.profileCleanupBound(target,w,map(terminal.get("profile_cleanup")));
        need(clean,"actual production pure cleanup consumer rejected historical projection");
        JSONObject out = new JSONObject().put("schema","hepta.actual118.ctrip-history-facts.v1")
                .put("task_id",binding.get("task_id")).put("goal",new JSONObject(parsed.evidence())).put("actions",rows)
                .put("production_sdk_sha256",SDK_SHA).put("actual_sdk_action_parsing",true)
                .put("actual_sdk_profile_cleanup_fields_verified",clean)
                .put("query_sha256",NativeAppEvidence.fingerprint(map(terminal.get("public_native_result")).get("same_task_target_date_explicit_query")))
                .put("year_sha256",NativeAppEvidence.fingerprint(map(terminal.get("public_native_result")).get("calendar_year_round_trip")))
                .put("phone_operations",0).put("model_invocations",0).put("live_authority_created",false)
                .put("business_qualified",false).put("historical_chain_join_required",true);
        Files.write(output,(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("result",output.toString()).put("sha256",sha(Files.readAllBytes(output)))
                .put("phone_operations",0).put("business_qualified",false).toString());
    }
}
