package org.trillionnium.hepta.background;

import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URI;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Synthetic classification-only fixtures against the actual production class.
 * No framework read, live token, absence proof, resource permission, or recovery
 * object is supplied or constructed. This suite cannot validate device absence.
 */
public final class RetiredRootFieldRegression {
    private enum Shape { DETACHED, FRAGMENT, HOME }
    private static final String NAME =
            "org.trillionnium.hepta.background.PublicOwnGroupPhysicalFence";
    private static final String PACKAGE = "org.example.foreign";
    private static final String MISSING = "PHYSICAL_OMITTED_PROFILE_PROCESS_MISSING";
    private static final String OWNER = "PHYSICAL_OMITTED_PROFILE_PROCESS_OWNER";
    private static final String FIELD = "PHYSICAL_RETIRED_CANDIDATE_PROCESS_FIELD";
    private static final String IDENTITY = "PHYSICAL_RETIRED_CANDIDATE_IDENTITY";
    private static final String INTERACTIVE = "PHYSICAL_RETIRED_CANDIDATE_INTERACTIVE";
    private static final String[] MARKS = {
            "retiredDetachedCandidate", "retiredFragmentCandidate", "retiredHomeCandidate"
    };
    private static Class<?> recentClass;
    private static Constructor<?> recentConstructor, recordConstructor;
    private static Method classify;
    private static boolean candidate;
    private static int cases, assertions, failed;
    private static final List<String> failures = new ArrayList<String>();

    private static void require(boolean value, String message) {
        assertions++;
        if (!value) throw new AssertionError(message);
    }
    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\"";
    }
    private static String sha(byte[] value) throws Exception {
        StringBuilder out = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(value))
            out.append(String.format("%02x", b & 255));
        return out.toString();
    }
    private static Field field(Class<?> type, String name) throws Exception {
        Field f = type.getDeclaredField(name); f.setAccessible(true); return f;
    }
    private static Object get(Object value, String name) throws Exception {
        return field(value.getClass(), name).get(value);
    }
    private static void set(Object value, String name, Object data) throws Exception {
        field(value.getClass(), name).set(value, data);
    }
    private static Map<String,Object> fields(Object value, boolean includeMarks) throws Exception {
        Map<String,Object> out = new LinkedHashMap<String,Object>();
        for (Field f : recentClass.getDeclaredFields()) {
            if (!includeMarks && Arrays.asList(MARKS).contains(f.getName())) continue;
            f.setAccessible(true); out.put(f.getName(), f.get(value));
        }
        return out;
    }
    private static String process(Shape shape) {
        return "    mRootProcess=ProcessRecord{f00d 1234:" + PACKAGE + "/"
                + (shape == Shape.HOME ? "u0a492" : "u10a492") + "}\n";
    }
    private static final class Fixture {
        final Shape shape;
        final Object row;
        int kind;
        Fixture(Shape shape, String processLines) throws Exception {
            this.shape = shape; row = recentConstructor.newInstance();
            kind = shape == Shape.HOME ? 2 : 1;
            int user = shape == Shape.HOME ? 0 : 10;
            int uid = user * 100000 + 10492;
            String component = PACKAGE + "/" + PACKAGE + ".Main";
            String flags = shape == Shape.HOME ? "10000100" : "10000000";
            String activities = shape == Shape.FRAGMENT
                    ? "[TaskFragment{b901 mode=fullscreen}]" : "[]";
            set(row, "task", 9001); set(row, "root", 9001);
            set(row, "user", user); set(row, "uid", uid); set(row, "display", 901);
            set(row, "token", "a901"); set(row, "affinity", uid + ":" + PACKAGE);
            set(row, "base", component); set(row, "activity", component);
            set(row, "flags", flags); set(row, "activityRecords", activities);
            set(row, "label", "Task{a901 #9001 type="
                    + (shape == Shape.HOME ? "home" : "standard") + " A=" + uid + ":" + PACKAGE + "}");
            String intent = shape == Shape.HOME
                    ? "{act=android.intent.action.MAIN cat=[android.intent.category.SECONDARY_HOME] flg=0x"
                        + flags + " pkg=" + PACKAGE + " cmp=" + component + "}"
                    : "{act=android.intent.action.MAIN flg=0x" + flags + " cmp=" + component + "}";
            set(row, "rawBody", "\n    affinity=" + uid + ":" + PACKAGE
                    + "\n    userId=" + user + " effectiveUid=" + uid + " mCallingUid=0"
                    + "\n    intent=" + intent + "\n    mActivityComponent=" + component
                    + "\n    autoRemoveRecents=false isPersistable=true activityType=" + kind
                    + "\n    Activities=" + activities + "\n" + processLines
                    + "    taskId=9001 rootTaskId=9001\n    hasChildPipActivity=false"
                    + "\n    isPerceptible=false\n    lastActiveTime=1000 (inactive for 5s)"
                    + "\n    lastDisplayId=901\n");
        }
        void value(String name, Object value) {
            try { set(row, name, value); } catch (Exception e) { throw new IllegalStateException(e); }
        }
        void body(String old, String replacement) {
            try {
                String text = (String)get(row, "rawBody");
                require(text.indexOf(old) >= 0 && text.indexOf(old) == text.lastIndexOf(old),
                        "fixture mutation must target exactly one original substring");
                set(row, "rawBody", text.replace(old, replacement));
            } catch (Exception e) { throw new IllegalStateException(e); }
        }
    }
    private static void test(String name, Shape shape, String processLines,
            Consumer<Fixture> mutation, String expectedError, boolean expectedClassification) {
        cases++;
        try {
            Fixture f = new Fixture(shape, processLines);
            if (mutation != null) mutation.accept(f);
            Map<String,Object> before = fields(f.row, false);
            Throwable error = null; Object result = null;
            try { result = classify.invoke(null, f.row, f.kind); }
            catch (InvocationTargetException e) { error = e.getCause(); }
            if (expectedError != null) {
                require(error instanceof IllegalArgumentException, name + ": required refusal");
                require(expectedError.equals(error.getMessage()), name + ": wrong refusal " + error);
            } else {
                require(error == null, name + ": unexpected failure " + error);
                require(Boolean.valueOf(expectedClassification).equals(result), name + ": wrong classification");
                for (int i = 0; i < MARKS.length; i++)
                    require(Boolean.valueOf(expectedClassification && i == shape.ordinal()).equals(get(f.row, MARKS[i])),
                            name + ": unexpected provisional shape flag " + MARKS[i]);
                if (expectedClassification) {
                    Object record = recordConstructor.newInstance(f.row);
                    require(get(record, "fragmentProof") == null, name + ": classification created a proof");
                    require(Boolean.FALSE.equals(get(record, "visible")) && Boolean.FALSE.equals(get(record, "hasTask")),
                            name + ": classification manufactured live membership");
                    require(before.get("rawBody").equals(get(record, "rawBody")), name + ": raw body changed");
                }
            }
            require(before.equals(fields(f.row, false)), name + ": changed original data or another classification");
            System.out.println("{\"case\":" + quote(name) + ",\"passed\":true,\"classification_only\":true}");
        } catch (Throwable t) {
            failed++; failures.add(name + ": " + t);
            System.out.println("{\"case\":" + quote(name) + ",\"passed\":false,\"error\":" + quote(t.toString()) + "}");
        }
    }
    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !("baseline".equals(args[0]) || "candidate".equals(args[0]))
                || !args[1].matches("[0-9a-f]{64}"))
            throw new IllegalArgumentException("mode baseline|candidate, expected loaded Fence.class SHA256, exact CodeSource URI required");
        candidate = "candidate".equals(args[0]);
        Class<?> production = Class.forName(NAME);
        URI location = production.getProtectionDomain().getCodeSource().getLocation().toURI().normalize();
        require(location.equals(new URI(args[2]).normalize()), "wrong production CodeSource " + location);
        String resource = "/" + NAME.replace('.', '/') + ".class";
        String loadedSha;
        try (InputStream in = production.getResourceAsStream(resource)) {
            require(in != null, "loaded class resource missing"); loadedSha = sha(in.readAllBytes());
        }
        require(args[1].equals(loadedSha), "loaded production Fence.class bytes do not match the requested class");
        System.out.println("{\"stage\":\"class_identity\",\"mode\":" + quote(args[0])
                + ",\"code_source\":" + quote(location.toString()) + ",\"loaded_class_sha256\":" + quote(loadedSha) + "}");
        recentClass = Class.forName(NAME + "$Recent");
        recentConstructor = recentClass.getDeclaredConstructor(); recentConstructor.setAccessible(true);
        recordConstructor = Class.forName(NAME + "$RecentRecord").getDeclaredConstructor(recentClass);
        recordConstructor.setAccessible(true);
        classify = production.getDeclaredMethod("omittedRetiredCandidate", recentClass, int.class);
        classify.setAccessible(true);

        for (Shape s : Shape.values()) {
            String prefix = s.name().toLowerCase() + "/";
            test(prefix + "existing-root", s, process(s), null, null, true);
            test(prefix + "genuinely-omitted-root", s, "", null, candidate ? null : MISSING, true);
            test(prefix + "explicit-null", s, "    mRootProcess=null\n", null, MISSING, false);
            test(prefix + "malformed-field", s, process(s).replace("mRootProcess=", "mRootProcess ="), null, MISSING, false);
            test(prefix + "wrong-indentation", s, " " + process(s), null, MISSING, false);
            test(prefix + "two-valid-fields", s, process(s) + process(s), null, candidate ? FIELD : MISSING, false);
            test(prefix + "valid-and-null-duplicate", s, process(s) + "    mRootProcess=null\n", null,
                    candidate ? FIELD : null, !candidate);
            test(prefix + "valid-and-form-feed-null-duplicate", s, process(s) + "\f    mRootProcess=null\n", null,
                    candidate ? FIELD : null, !candidate);
            test(prefix + "valid-and-vertical-tab-null-duplicate", s, process(s) + "\013    mRootProcess=null\n", null,
                    candidate ? FIELD : null, !candidate);
            test(prefix + "form-feed-prefixed-single-field", s, "\f" + process(s), null, MISSING, false);
            test(prefix + "vertical-tab-prefixed-single-field", s, "\013" + process(s), null, MISSING, false);
            test(prefix + "wrong-package", s, process(s).replace(PACKAGE, "org.example.other"), null, OWNER, false);
            test(prefix + "zero-pid", s, process(s).replace(" 1234:", " 0:"), null, OWNER, false);
            test(prefix + "wrong-user-uid", s, process(s).replace("/u" + (s == Shape.HOME ? "0" : "10") + "a492}", "/u11a492}"),
                    null, OWNER, false);
        }
        test("identity/wrong-root", Shape.DETACHED, "", f -> f.value("root", 9002), IDENTITY, false);
        test("identity/visible", Shape.DETACHED, "", f -> f.value("visible", true), IDENTITY, false);
        test("identity/has-task", Shape.DETACHED, "", f -> f.value("hasTask", true), IDENTITY, false);
        test("identity/wrong-uid-user", Shape.DETACHED, "", f -> f.value("uid", 10492), IDENTITY, false);
        test("identity/different-package", Shape.DETACHED, "", f -> f.value("activity", "org.example.other/org.example.other.Main"), IDENTITY, false);
        test("identity/affinity", Shape.DETACHED, "", f -> f.body("    affinity=1010492:" + PACKAGE, "    affinity=1010492:org.example.other"),
                "PHYSICAL_RETIRED_CANDIDATE_AFFINITY", false);
        test("interactive/perceptible", Shape.DETACHED, "", f -> f.body("isPerceptible=false", "isPerceptible=true"), INTERACTIVE, false);
        test("interactive/pip", Shape.DETACHED, "", f -> f.body("hasChildPipActivity=false", "hasChildPipActivity=true"), INTERACTIVE, false);
        test("shape/fragment-flags", Shape.FRAGMENT, "", f -> f.value("flags", "10000001"),
                candidate ? "PHYSICAL_RETIRED_FRAGMENT_SHAPE" : MISSING, false);
        test("shape/fragment-malformed", Shape.FRAGMENT, "", f -> f.value("activityRecords", "[TaskFragment{b901 mode=freeform}]"),
                candidate ? "PHYSICAL_RETIRED_FRAGMENT_SHAPE" : MISSING, false);
        test("shape/detached-component", Shape.DETACHED, "", f -> f.value("activity", PACKAGE + "/" + PACKAGE + ".Other"),
                candidate ? "PHYSICAL_RETIRED_DETACHED_COMPONENT" : MISSING, false);
        test("shape/home-intent", Shape.HOME, "", f -> f.body("android.intent.action.MAIN", "android.intent.action.VIEW"),
                candidate ? "PHYSICAL_RETIRED_HOME_INTENT" : MISSING, false);
        test("scope/physical-display", Shape.DETACHED, "", f -> f.value("display", 0), null, false);
        test("scope/personal-standard-user", Shape.DETACHED, "", f -> f.value("user", 0), null, false);
        test("scope/different-kind", Shape.DETACHED, "", f -> f.kind = 3, null, false);
        test("evidence/missing-age", Shape.DETACHED, "", f -> f.body("    lastActiveTime=1000 (inactive for 5s)\n", ""),
                candidate ? "PUBLIC_HISTORY_LAST_ACTIVE" : MISSING, false);
        test("evidence/duplicate-age", Shape.DETACHED, "", f -> f.body("    lastActiveTime=1000 (inactive for 5s)\n",
                "    lastActiveTime=1000 (inactive for 5s)\n    lastActiveTime=1000 (inactive for 5s)\n"),
                candidate ? "PUBLIC_HISTORY_LAST_ACTIVE" : MISSING, false);
        System.out.println("{\"schema\":\"hepta239.retired-root.classification-regression.v1\",\"mode\":" + quote(args[0])
                + ",\"cases\":" + cases + ",\"assertions\":" + assertions + ",\"failed\":" + failed
                + ",\"passed\":" + (failed == 0) + ",\"classification_only\":true,\"device_observations\":0"
                + ",\"absence_or_recovery_proved\":false,\"loaded_class_sha256\":" + quote(loadedSha) + "}");
        if (failed != 0) throw new AssertionError(failures.toString());
    }
}
