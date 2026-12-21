package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;

/** Qwen3.5 v2 transport only. A node ID is still an ID in this exact immutable
 * policy. Fixed binding fields are restored from that policy, never from model
 * text. The normal parser and every subsequent action gate remain mandatory. */
final class Qwen35CompactDecision {
    private Qwen35CompactDecision() {}

    static String grammar(DecisionGrammar policy, JSONObject prompt) throws Exception {
        need(policy != null && ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(policy.schema)
                && policy.authorization != null && policy.lfm3Tools == null);
        need(new HashSet<String>(Arrays.asList("click", "type", "scroll", "back", "wait", "done", "calculate"))
                .containsAll(policy.actions));
        String text = policy.compactReasonAndWhitespace().text;
        String observation = comma() + field("observation_id", jsonValue(policy.observationId));
        String pkg = comma() + field("package", jsonValue(policy.currentPackage));
        need(count(text, observation) == policy.actions.size() && count(text, pkg) == policy.actions.size());
        text = text.replace(observation, "").replace(pkg, "");
        int expected = (policy.actions.contains("click") ? prompt.getJSONArray("allowed_click").length() : 0)
                + (policy.actions.contains("type") ? prompt.getJSONArray("editable_nodes").length() : 0)
                + (policy.actions.contains("scroll") ? policy.scrollDirections.size() : 0);
        int removed = 0;
        for (String label : new LinkedHashSet<String>(policy.targets.labels.values())) {
            String fixed = field("node_label", jsonValue(label)) + comma();
            removed += count(text, fixed);
            text = text.replace(fixed, "");
        }
        need(removed == expected && text.startsWith("root ::= ")
                && !text.contains(jsonValue("observation_id") + " ws ")
                && !text.contains(jsonValue("package") + " ws ")
                && !text.contains(jsonValue("node_label") + " ws "));
        return text;
    }

    static String normalize(String wire, DecisionGrammar policy) throws Exception {
        need(policy != null && ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(policy.schema)
                && policy.authorization != null && policy.lfm3Tools == null);
        Map<String,Object> fields = ActionDecision.strictFields(wire);
        String action = value(fields, "action"), reason = value(fields, "reason");
        need(policy.actions.contains(action) && reason.codePointCount(0, reason.length()) >= 1
                && reason.codePointCount(0, reason.length()) <= 24);
        Set<String> keys = new HashSet<String>(Arrays.asList("reason", "action"));
        boolean node = "click".equals(action) || "type".equals(action) || "scroll".equals(action);
        if (node) keys.add("node_id");
        if ("calculate".equals(action)) keys.add("expression");
        else if ("type".equals(action)) keys.add("text");
        else if ("scroll".equals(action)) keys.add("direction");
        else if ("wait".equals(action)) keys.add("duration_ms");
        else if ("done".equals(action)) { keys.add("status"); keys.add("summary"); }
        else need("click".equals(action) || "back".equals(action));
        need(keys.equals(fields.keySet()));
        StringBuilder out = new StringBuilder("{");
        append(out, "reason", reason); append(out, "action", action);
        append(out, "observation_id", policy.observationId); append(out, "package", policy.currentPackage);
        if (node) {
            String id = value(fields, "node_id"), label = policy.targets.labels.get(id);
            need(label != null);
            append(out, "node_label", label); append(out, "node_id", id);
        }
        if ("calculate".equals(action)) append(out, "expression", value(fields, "expression"));
        else if ("type".equals(action)) append(out, "text", value(fields, "text"));
        else if ("scroll".equals(action)) append(out, "direction", value(fields, "direction"));
        else if ("wait".equals(action)) { need(fields.get("duration_ms") instanceof Integer); append(out, "duration_ms", fields.get("duration_ms")); }
        else if ("done".equals(action)) { append(out, "status", value(fields, "status")); append(out, "summary", value(fields, "summary")); }
        out.append('}');
        // Normalization only: all domain/current-frame checks follow in Exchange.decode.
        ActionDecision.parse(out.toString(), ActionDecision.GENERAL_APP_ACTION_SCHEMA);
        return out.toString();
    }

    private static String value(Map<String,Object> fields, String key) {
        Object value = fields.get(key); need(value instanceof String); return (String)value;
    }
    private static void append(StringBuilder out, String key, Object value) {
        if (out.length() > 1) out.append(',');
        out.append(jsonLiteral(key)).append(':');
        if (value instanceof String) out.append(jsonLiteral((String)value));
        else { need(value instanceof Integer); out.append(value); }
    }
    private static int count(String text, String value) {
        int count = 0, offset = 0;
        while ((offset = text.indexOf(value, offset)) >= 0) { count++; offset += value.length(); }
        return count;
    }
    private static String field(String key, String rule) { return jsonValue(key) + " ws " + literal(":") + " ws " + rule; }
    private static String comma() { return " ws " + literal(",") + " ws "; }
    private static String jsonValue(String value) { return literal(jsonLiteral(value)); }
    /** Exact v2 normalized UTF-8 contract; no platform JSON quote policy. */
    private static String jsonLiteral(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break; case '\\': out.append("\\\\"); break;
                case '\b': out.append("\\b"); break; case '\f': out.append("\\f"); break;
                case '\n': out.append("\\n"); break; case '\r': out.append("\\r"); break; case '\t': out.append("\\t"); break;
                default: if (c < 32 || c == '\u2028' || c == '\u2029') out.append(String.format(Locale.ROOT,"\\u%04x",(int)c)); else out.append(c);
            }
        }
        return out.append('"').toString();
    }
    private static String literal(String value) { return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\""; }
    private static void need(boolean value) { if (!value) throw new IllegalArgumentException("QWEN35_COMPACT_DECISION_BINDING"); }
}
