package org.trillionnium.hepta.inferenceprobe;

import android.content.Context;
import android.content.ContextWrapper;
import android.os.Build;
import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Closed, inference-only diagnostic. No UI, network, tools, or Hepta state. */
final class InferenceProbeRunner extends ContextWrapper {
    private static final String TAG = "HeptaInferenceProbe";
    private static final String MODEL = "LFM3-1.7B-QAD-Q4_0.gguf";
    private static final String MODEL_SHA = "43a7d09a0e9cba91b63eb7052488b9564569bddfd65754d2e426465e572a7452";
    private static final String RUNNER_SHA = "562223a6c3fff239f3c8501cf1821cf830a724974594aa42eeeae619ab466959";
    private static final long MODEL_BYTES = 1049615680L;
    private static final long MIN_START_KB = 3145728L, FLOOR_KB = 2097152L, RSS_LIMIT_KB = 4194304L;
    private static final long NATIVE_TIMEOUT_MS = 120000L, PARENT_TIMEOUT_MS = 135000L;
    private static final String[] SCOPE_KEYS = {
        "HEPTA_WORKER_SCOPE_REQUIRED", "HEPTA_WORKER_SCOPE_TASK",
        "HEPTA_WORKER_SCOPE_GENERATION", "HEPTA_WORKER_SCOPE_TOKEN",
        "HEPTA_WORKER_SCOPE_PARENT_START", "HEPTA_WORKER_SCOPE_BOOT"
    };
    private static final String[][] FIXTURE = {
        {"system.txt", "7202", "82b232cc55ab572071f90f0add202a77c03d447eb24a4af81da3eccc4e738e49"},
        {"prompt.txt", "1098", "da9e7c47f511e4f440bb78e2517c418fe7f12902ed4d0a7c182ad54d53e329ae"},
        {"grammar.gbnf", "1559", "a53d88b2b18d956e64b87eecd68f38f24254c59b711e730a0965de54c1fe53ac"}
    };
    private static final String[][] DRIVERS = {
        {"libOpenCL.so", "87504", "cd35cf1ecbfb2053e45566421aa605f819b69ceb5264706ed4feb15bed0942f9"},
        {"libcdsprpc.so", "497592", "9390cfd0d98e6b98ab3d08c79bd7d348613b1b9bb6b48278fc246d7a0ee8852c"},
        {"libvmmem.so", "68672", "834938f12eeb8828d396acfa980381bad52d85054ecb7bf1f7c29dc41e7cf6d1"},
        {"vendor.qti.hardware.dsp-V1-ndk.so", "85712", "0fdf6af8c3c121b078989463e9669a448ea2fea3293769212591e80c74e7edbe"}
    };
    private final AtomicBoolean invoked = new AtomicBoolean(false);
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private volatile java.lang.Process child;

    InferenceProbeRunner(Context context) { super(context); }

    void cancel() {
        cancelled.set(true);
        java.lang.Process owned = child;
        if (owned != null && owned.isAlive()) owned.destroyForcibly();
    }

    JSONObject runOne(String id, ProbeInitialization.Mode initialization) {
        if (initialization == null || id == null || !id.matches("[0-9a-f]{32}") || !invoked.compareAndSet(false, true))
            throw new IllegalArgumentException("Expected one fresh closed diagnostic request");
        JSONObject receipt = new JSONObject();
        File run = null;
        java.lang.Process process = null;
        ChildIdentity identity = null;
        long launchNs = 0, peakRss = 0, minimumAvailable = Long.MAX_VALUE;
        Integer exitCode = null;
        boolean observedExit = false, destroySent = false, forceSent = false, ownsRun = false, contextBound = false;
        boolean terminalProcRace = false;
        String reason = "preflight", error = null;
        try {
            receipt.put("schema", "hepta.inference-only.app-instrumentation.v2");
            receipt.put("request_id", id);
            receipt.put("initialization_mode", initialization.wire);
            receipt.put("production_engine_sha256_reference", ProbeInitialization.PRODUCTION_ENGINE_SHA256);
            receipt.put("entry_kind", "platform_instrumentation_no_activity");
            receipt.put("package", getPackageName());
            receipt.put("app_uid", android.os.Process.myUid());
            receipt.put("app_pid", android.os.Process.myPid());
            receipt.put("instrumentation_tid", android.os.Process.myTid());
            receipt.put("parent_selinux_context", readContext(android.os.Process.myPid()));
            receipt.put("expected_parent_pid", android.os.Process.myPid());
            receipt.put("runner_sha256_expected", RUNNER_SHA);
            receipt.put("model_sha256_expected", MODEL_SHA);
            receipt.put("actions_dispatched", 0);
            receipt.put("synthetic_ui", true);
            receipt.put("phone_task_qualified", false);
            receipt.put("automatic_retry", false);
            receipt.put("started_monotonic_ns", SystemClock.elapsedRealtimeNanos());

            File files = getFilesDir().getCanonicalFile();
            File runs = new File(files, "probe-runs");
            ensurePrivateDirectory(runs);
            run = new File(runs, id);
            if (run.exists() || !run.mkdir()) throw new IOException("Request directory must be fresh");
            ownsRun = true;
            Os.chmod(run.getPath(), 0700);
            requirePrivateDirectory(run);

            String context = receipt.getString("parent_selinux_context");
            if (!context.matches("u:r:untrusted_app(?:_[0-9]+)?:.*"))
                throw new IOException("Target app is not in an observed ordinary untrusted_app domain");
            if (Build.VERSION.SDK_INT < 31 || !"SM8750".equals(Build.SOC_MODEL))
                throw new IOException("Closed probe requires verified SM8750");
            receipt.put("soc_model", Build.SOC_MODEL);
            receipt.put("sdk_int", Build.VERSION.SDK_INT);
            receipt.put("build_fingerprint", Build.FINGERPRINT);
            Map<String, String> inherited = System.getenv();
            for (String key : SCOPE_KEYS)
                if (inherited.containsKey(key)) throw new IOException("Inherited worker scope is not a direct-native fixture");
            for (String key : new String[]{"LD_PRELOAD", "LD_AUDIT", "LD_CONFIG_FILE", "GENIEX_QAIRT_LIB"})
                if (inherited.containsKey(key) && !inherited.get(key).isEmpty())
                    throw new IOException("Unexpected inherited loader variable: " + key);
            File nativeDir = new File(getApplicationInfo().nativeLibraryDir).getCanonicalFile();
            ProbeInitialization.requireInherited(initialization, inherited, nativeDir.getPath());
            verifyNativeLibraries(nativeDir, receipt);
            File runner = new File(nativeDir, "libhepta_local_runner.so");
            verifyHash(runner, 81896L, RUNNER_SHA);

            File modelDir = new File(files, "model");
            requirePrivateDirectory(modelDir);
            File model = new File(modelDir, MODEL);
            requirePrivateFile(model, MODEL_BYTES);
            receipt.put("model_path", model.getPath());
            receipt.put("model_hash_verifier", "unchanged_native_runner_full_hash_and_held_descriptor");
            for (String[] pin : FIXTURE) {
                byte[] bytes = assetBytes("fixture/" + pin[0], 1048576);
                if (bytes.length != Long.parseLong(pin[1]) || !hash(bytes).equals(pin[2]))
                    throw new IOException("Packaged fixture differs: " + pin[0]);
                createPrivateFile(new File(run, pin[0]), bytes);
            }
            createPrivateFile(new File(run, "fixture.json"), assetBytes("fixture/fixture.json", 1048576));
            File drivers = initialization == ProbeInitialization.Mode.ISOLATED_V79 ? createDriverCopies(run) : null;
            receipt.put("driver_loading", drivers == null ? "production_vendor_search_path_no_copies" :
                "four_device_local_verified_copies_no_policy_changes");

            long available = availableKb();
            if (available < MIN_START_KB) throw new IOException("Insufficient initial available memory");
            minimumAvailable = available;
            if (child != null || cancelled.get())
                throw new IOException("Diagnostic already owns a child or was cancelled");

            List<String> args = new ArrayList<>(Arrays.asList(
                runner.getPath(), "--expected-parent-pid", Integer.toString(android.os.Process.myPid()),
                "--model-profile", "lfm3-1.7b-qad-q4_0",
                "--request-id", id, "--mode", "llm", "--runtime", "llama_cpp", "--compute", "npu",
                "--model", model.getPath(),
                "--prompt-file", new File(run, "prompt.txt").getPath(),
                "--system-file", new File(run, "system.txt").getPath(),
                "--grammar-file", new File(run, "grammar.gbnf").getPath(),
                "--result-file", new File(run, "native-result.json").getPath(),
                "--text-file", new File(run, "raw-text.txt").getPath(),
                "--ctx-size", "8192", "--max-tokens", "256", "--threads", "4",
                "--timeout-ms", Long.toString(NATIVE_TIMEOUT_MS), "--log-level", "debug"));
            File stdout = new File(run, "stdout.log"), stderr = new File(run, "stderr.log");
            createPrivateFile(stdout, new byte[0]); createPrivateFile(stderr, new byte[0]);
            ProcessBuilder builder = new ProcessBuilder(args).directory(run)
                .redirectOutput(stdout).redirectError(stderr);
            Map<String, String> env = builder.environment();
            for (String key : SCOPE_KEYS)
                if (env.containsKey(key)) throw new IOException("Unexpected child scope environment");
            ProbeInitialization.apply(initialization, env, nativeDir.getPath(), drivers == null ? null : drivers.getPath());
            receipt.put("argv", new JSONArray(args));
            receipt.put("child_loader_path", env.get("LD_LIBRARY_PATH"));
            JSONObject initializationEnvironment = new JSONObject();
            for (String key : new String[]{"LD_LIBRARY_PATH", "ADSP_LIBRARY_PATH", "HEPTA_LOCAL_NATIVE_LIB_DIR",
                    "GENIEX_PLUGIN_PATH", "GENIEX_QAIRT_LIB", "GGML_HEXAGON_ARCH", "GGML_HEXAGON_LIBHTP_DIR",
                    "GGML_OPENCL_KERNEL_CACHE_DIR"})
                initializationEnvironment.put(key, env.containsKey(key) ? env.get(key) : JSONObject.NULL);
            receipt.put("initialization_environment", initializationEnvironment);
            receipt.put("native_timeout_ms", NATIVE_TIMEOUT_MS);
            receipt.put("parent_timeout_ms", PARENT_TIMEOUT_MS);
            createPrivateFile(new File(run, "app-started.json"), jsonBytes(receipt));

            launchNs = SystemClock.elapsedRealtimeNanos();
            process = builder.start();
            child = process;
            process.getOutputStream().close();
            OwnedProcessPid.Bound ownedPid = OwnedProcessPid.requireAlive(process);
            receipt.put("child_pid_source", "held_platform_process_closed_alive_description_v1");
            receipt.put("child_java_process_class", ownedPid.implementation);
            receipt.put("child_java_process_description", ownedPid.description);
            identity = identifyChild(ownedPid.pid, runner);
            if (child != process || !process.isAlive())
                throw new IOException("Owned child exited during identity proof; context comparison inconclusive");
            receipt.put("child_pid", identity.pid);
            receipt.put("child_start_ticks", identity.start);
            receipt.put("child_uid", identity.uid);
            receipt.put("child_selinux_context", readContext(identity.pid));
            if (!context.equals(receipt.getString("child_selinux_context")))
                throw new IOException("Child domain differs from observed target-app domain");
            if (!identity.matches() || child != process || !process.isAlive())
                throw new IOException("Owned child identity changed during context binding; comparison inconclusive");
            contextBound = true;
            reason = "normal";
            while (!process.waitFor(250, TimeUnit.MILLISECONDS)) {
                if (cancelled.get()) { reason = "lifecycle_cancelled"; break; }
                long elapsedMs = (SystemClock.elapsedRealtimeNanos() - launchNs) / 1000000L;
                if (elapsedMs >= PARENT_TIMEOUT_MS) { reason = "wall_limit"; break; }
                long free = availableKb();
                minimumAvailable = Math.min(minimumAvailable, free);
                if (free < FLOOR_KB) { reason = "available_memory_floor"; break; }
                try {
                    if (!identity.matches()) throw new IOException("Owned child's process identity differs");
                    long rss = rssKb(identity.pid);
                    peakRss = Math.max(peakRss, rss);
                    if (rss > RSS_LIMIT_KB) { reason = "rss_limit"; break; }
                } catch (MissingProcExit.Failure missingProc) {
                    // Only this bound child's /proc monitor read can enter the
                    // terminal-race path. Identity mismatches, malformed fields,
                    // permissions and unrelated IO remain ordinary failures.
                    if (!contextBound || child != process ||
                            !MissingProcExit.confirm(process, cancelled, identity.pid, missingProc)) throw missingProc;
                    if (child != process || cancelled.get()) throw missingProc;
                    terminalProcRace = true;
                    receipt.put("terminal_proc_read_errno", missingProc.errno);
                    receipt.put("terminal_proc_read_operation", missingProc.operation.name());
                    receipt.put("terminal_natural_exit_code", process.exitValue());
                    break;
                }
                if (stdout.length() + stderr.length() > 67108864L) { reason = "log_limit"; break; }
            }
        } catch (Exception failure) {
            error = failure.getClass().getSimpleName() + ": " + failure.getMessage();
            if ("normal".equals(reason)) reason = "observer_exception";
            Log.e(TAG, "Diagnostic failed for " + id + ": " + error);
        } finally {
            if (process != null) {
                try {
                    if (process.isAlive()) {
                        destroySent = true;
                        process.destroy();
                        if (!process.waitFor(2000, TimeUnit.MILLISECONDS)) {
                            process.destroyForcibly();
                            forceSent = true;
                        }
                    }
                    observedExit = process.waitFor(10000, TimeUnit.MILLISECONDS);
                    if (observedExit) exitCode = process.exitValue();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    process.destroyForcibly();
                    forceSent = true;
                    error = "Interrupted while observing owned child exit";
                }
                if (!observedExit) reason = "termination_unknown";
                if (observedExit) child = null;
            }
            try {
                receipt.put("ended_monotonic_ns", SystemClock.elapsedRealtimeNanos());
                receipt.put("native_process_started", process != null);
                receipt.put("wait_exit_code", exitCode == null ? JSONObject.NULL : exitCode);
                receipt.put("process_exit_observed", observedExit);
                receipt.put("destroy_sent", destroySent);
                receipt.put("force_destroy_sent", forceSent);
                receipt.put("terminal_proc_read_race_observed", terminalProcRace);
                receipt.put("monitor_reason", reason);
                receipt.put("error", error == null ? JSONObject.NULL : error);
                receipt.put("ordinary_app_context_observed", contextBound);
                receipt.put("inference_pass_claimed_by_app", false);
                receipt.put("lifecycle_cancellation", cancelled.get());
                if (ownsRun && run != null && run.isDirectory()) {
                    JSONObject observer = new JSONObject();
                    observer.put("schema", "hepta.inference-only.external-observer.v1");
                    observer.put("pid", identity == null ? JSONObject.NULL : identity.pid);
                    observer.put("start_ticks", identity == null ? JSONObject.NULL : Long.toString(identity.start));
                    observer.put("wait_exit_code", exitCode == null ? JSONObject.NULL : exitCode);
                    observer.put("same_process_remaining", process != null && process.isAlive());
                    observer.put("monitor_reason", reason);
                    observer.put("clock_source", "android.os.SystemClock.elapsedRealtimeNanos");
                    observer.put("monotonic_wall_verified_by_this_shell", false);
                    observer.put("monotonic_wall_verified_by_app", true);
                    observer.put("wall_seconds", launchNs == 0 ? JSONObject.NULL :
                        (SystemClock.elapsedRealtimeNanos() - launchNs) / 1000000000.0);
                    observer.put("peak_rss_kb", peakRss);
                    observer.put("min_available_kb", minimumAvailable == Long.MAX_VALUE ? JSONObject.NULL : minimumAvailable);
                    observer.put("soc_model", Build.VERSION.SDK_INT >= 31 ? Build.SOC_MODEL : "unknown");
                    observer.put("initialization_mode", initialization.wire);
                    observer.put("hexagon_arch_override", initialization == ProbeInitialization.Mode.ISOLATED_V79 ? 79 : JSONObject.NULL);
                    observer.put("terminal_proc_read_race_observed", terminalProcRace);
                    observer.put("actions_dispatched", 0);
                    createPrivateFile(new File(run, "observer.json"), jsonBytes(observer));
                    createPrivateFile(new File(run, "app-final.json"), jsonBytes(receipt));
                }
            } catch (Exception publishFailure) {
                Log.e(TAG, "Diagnostic receipt publication failed", publishFailure);
            }
        }
        return receipt;
    }

    private void verifyNativeLibraries(File nativeDir, JSONObject receipt) throws Exception {
        JSONObject pins = new JSONObject(new String(assetBytes("native-pins.json", 65536), StandardCharsets.UTF_8));
        JSONArray libraries = pins.getJSONArray("libraries");
        if (libraries.length() != 32) throw new IOException("Expected exact original 32 native artifacts");
        Set<String> expected = new HashSet<>();
        for (int i = 0; i < libraries.length(); i++) {
            JSONObject pin = libraries.getJSONObject(i);
            String name = pin.getString("name");
            if (!name.matches("[A-Za-z0-9_.+-]+\\.so") || !expected.add(name))
                throw new IOException("Invalid native pin name");
            verifyHash(new File(nativeDir, name), pin.getLong("bytes"), pin.getString("sha256"));
        }
        File[] found = nativeDir.listFiles((dir, name) -> name.endsWith(".so"));
        if (found == null || found.length != expected.size()) throw new IOException("Native inventory differs");
        for (File item : found) if (!expected.contains(item.getName())) throw new IOException("Unpinned native library");
        receipt.put("native_library_dir", nativeDir.getPath());
        receipt.put("native32_original_bytes_verified", true);
        receipt.put("native32_source_apk_sha256", pins.getString("source_apk_sha256"));
    }

    private File createDriverCopies(File run) throws Exception {
        File directory = new File(run, "vendor-driver-copies");
        if (directory.exists() || !directory.mkdir()) throw new IOException("Driver directory must be fresh");
        Os.chmod(directory.getPath(), 0700);
        JSONArray result = new JSONArray();
        for (String[] pin : DRIVERS) {
            File source = new File("/vendor/lib64", pin[0]);
            long size = Long.parseLong(pin[1]);
            verifyHash(source, size, pin[2]);
            File copy = new File(directory, pin[0]);
            try (InputStream in = new FileInputStream(source)) { copyCreateOnly(copy, in, size); }
            Os.chmod(copy.getPath(), 0400);
            verifyHash(copy, size, pin[2]);
            verifyHash(source, size, pin[2]);
            result.put(new JSONObject().put("name", pin[0]).put("bytes", size)
                .put("source_and_copy_sha256", pin[2]));
        }
        createPrivateFile(new File(directory, "driver-copy-manifest.json"), jsonBytes(new JSONObject()
            .put("schema", "hepta.device-local-driver-copies.v1").put("files", result)
            .put("system_libraries_copied", false).put("policy_changes", false)));
        Os.chmod(new File(directory, "driver-copy-manifest.json").getPath(), 0400);
        Os.chmod(directory.getPath(), 0500);
        return directory;
    }

    private static final class ChildIdentity {
        final int pid, uid; final long start; final String exe;
        ChildIdentity(int p, int u, long s, String e) { pid = p; uid = u; start = s; exe = e; }
        boolean matches() throws Exception {
            ChildIdentity current = readIdentity(pid);
            return current.uid == uid && current.start == start && current.exe.equals(exe);
        }
    }
    private static ChildIdentity identifyChild(int heldPid, File runner) throws Exception {
        ChildIdentity identity = readIdentity(heldPid);
        if (identity.uid != android.os.Process.myUid() || !identity.exe.equals(runner.getPath()))
            throw new IOException("Child UID or installed executable differs");
        return identity;
    }
    private static ChildIdentity readIdentity(int pid) throws Exception {
        String stat = readProcText(pid, "stat", 8192);
        int close = stat.lastIndexOf(')');
        if (close < 0) throw new IOException("Invalid child stat");
        String[] fields = stat.substring(close + 1).trim().split("\\s+");
        if (fields.length < 20 || Integer.parseInt(fields[1]) != android.os.Process.myPid())
            throw new IOException("Child parent identity differs");
        int uid = (int) statusValue(pid, "Uid:");
        String exe;
        try { exe = Os.readlink("/proc/" + pid + "/exe"); }
        catch (ErrnoException failure) { throw new MissingProcExit.Failure(pid, MissingProcExit.Operation.READLINK, failure); }
        return new ChildIdentity(pid, uid, Long.parseLong(fields[19]), exe);
    }
    private static long statusValue(int pid, String key) throws Exception {
        for (String line : readProcText(pid, "status", 65536).split("\\n")) {
            if (line.startsWith(key)) return Long.parseLong(line.substring(key.length()).trim().split("\\s+")[0]);
        }
        throw new IOException("Missing process status field: " + key);
    }
    private static long rssKb(int pid) throws Exception { return statusValue(pid, "VmRSS:"); }
    private static long availableKb() throws Exception {
        for (String line : readText(new File("/proc/meminfo"), 65536).split("\\n"))
            if (line.startsWith("MemAvailable:")) return Long.parseLong(line.substring(13).trim().split("\\s+")[0]);
        throw new IOException("MemAvailable unavailable");
    }
    private static String readContext(int pid) throws Exception {
        String context = readProcText(pid, "attr/current", 4096)
            .replace(String.valueOf((char) 0), "").trim();
        if (context.isEmpty()) throw new IOException("SELinux context unavailable");
        return context;
    }
    private static void ensurePrivateDirectory(File directory) throws Exception {
        if (!directory.exists()) {
            if (!directory.mkdir()) throw new IOException("Cannot create private directory");
            Os.chmod(directory.getPath(), 0700);
        }
        requirePrivateDirectory(directory);
    }
    private static void requirePrivateDirectory(File directory) throws Exception {
        StructStat st = Os.lstat(directory.getPath());
        if (!directory.getCanonicalPath().equals(directory.getAbsolutePath()) ||
                !OsConstants.S_ISDIR(st.st_mode) || st.st_uid != android.os.Process.myUid() ||
                (st.st_mode & 0777) != 0700)
            throw new IOException("Private directory owner, mode, or canonical path differs");
    }
    private static void requirePrivateFile(File file, long size) throws Exception {
        StructStat st = Os.lstat(file.getPath());
        if (!file.getCanonicalPath().equals(file.getAbsolutePath()) ||
                !OsConstants.S_ISREG(st.st_mode) || st.st_uid != android.os.Process.myUid() ||
                st.st_nlink != 1 || (st.st_mode & 0777) != 0600 || st.st_size != size)
            throw new IOException("Private model owner, mode, size, or canonical path differs");
    }
    private static void createPrivateFile(File file, byte[] bytes) throws Exception {
        try (InputStream in = new java.io.ByteArrayInputStream(bytes)) { copyCreateOnly(file, in, bytes.length); }
    }
    private static void copyCreateOnly(File target, InputStream in, long limit) throws Exception {
        FileDescriptor descriptor = Os.open(target.getPath(),
            OsConstants.O_WRONLY | OsConstants.O_CREAT | OsConstants.O_EXCL |
            OsConstants.O_CLOEXEC | OsConstants.O_NOFOLLOW, 0600);
        try (FileOutputStream out = new FileOutputStream(descriptor)) {
            byte[] buffer = new byte[65536]; long count = 0; int n;
            while ((n = in.read(buffer)) != -1) {
                count += n; if (count > limit) throw new IOException("Copy exceeded pinned size");
                out.write(buffer, 0, n);
            }
            if (count != limit) throw new IOException("Copy shorter than pinned size");
            out.flush(); descriptor.sync();
        }
    }
    private static void verifyHash(File file, long size, String sha) throws Exception {
        if (!file.isFile() || file.length() != size) throw new IOException("Pinned library size differs: " + file.getName());
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        long count = 0;
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[65536]; int n;
            while ((n = in.read(buffer)) != -1) {
                count += n; if (count > size) throw new IOException("Pinned library grew");
                digest.update(buffer, 0, n);
            }
        }
        if (count != size || !hex(digest.digest()).equals(sha))
            throw new IOException("Pinned library hash differs: " + file.getName());
    }
    private byte[] assetBytes(String name, int limit) throws Exception {
        try (InputStream in = getAssets().open(name)) { return readBytes(in, limit); }
    }
    private static String readText(File file, int limit) throws Exception {
        try (InputStream in = new FileInputStream(file)) {
            return new String(readBytes(in, limit), StandardCharsets.UTF_8);
        }
    }
    private static String readProcText(int pid, String leaf, int limit) throws Exception {
        if (pid <= 0 || !("stat".equals(leaf) || "status".equals(leaf) || "attr/current".equals(leaf)))
            throw new IOException("Closed process observation path required");
        // Use Os directly so errno is retained. Never classify a message string
        // or a generic FileNotFoundException as an exited-process race.
        FileDescriptor descriptor;
        try {
            descriptor = Os.open("/proc/" + pid + "/" + leaf,
                OsConstants.O_RDONLY | OsConstants.O_CLOEXEC | OsConstants.O_NOFOLLOW, 0);
        } catch (ErrnoException failure) { throw new MissingProcExit.Failure(pid, MissingProcExit.Operation.OPEN, failure); }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            while (true) {
                int count;
                try { count = Os.read(descriptor, buffer, 0, buffer.length); }
                catch (ErrnoException failure) { throw new MissingProcExit.Failure(pid, MissingProcExit.Operation.READ, failure); }
                if (count == 0) break;
                if (count < 0 || out.size() + count > limit) throw new IOException("Bounded process read exceeded");
                out.write(buffer, 0, count);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally { Os.close(descriptor); }
    }
    private static byte[] readBytes(InputStream in, int limit) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096]; int n;
        while ((n = in.read(buffer)) != -1) {
            if (out.size() + n > limit) throw new IOException("Bounded read exceeded");
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }
    private static String hash(byte[] bytes) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) out.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
        return out.toString();
    }
    private static byte[] jsonBytes(JSONObject object) throws Exception {
        return (object.toString(2) + "\n").getBytes(StandardCharsets.UTF_8);
    }
}

