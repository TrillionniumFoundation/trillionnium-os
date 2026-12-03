package org.trillionnium.hepta.inferenceprobe;

import java.io.IOException;
import java.util.Map;

/** Two closed loader/Hexagon recipes. No user-selected path or environment key. */
final class ProbeInitialization {
    enum Mode {
        PRODUCTION("production"), ISOLATED_V79("isolated_v79");
        final String wire;
        Mode(String value) { wire = value; }
    }
    static final String PRODUCTION_ENGINE_SHA256 =
        "1a8ba7a8a693a1c57ac13acf67f55912c6064a73524de8647bbc2032e61bbf17";

    static Mode parse(String value) {
        if (value == null || Mode.PRODUCTION.wire.equals(value)) return Mode.PRODUCTION;
        if (Mode.ISOLATED_V79.wire.equals(value)) return Mode.ISOLATED_V79;
        throw new IllegalArgumentException("Expected production or isolated_v79 initialization_mode");
    }

    static void requireInherited(Mode mode, Map<String, String> env, String nativeDir) throws IOException {
        if (mode == null || env == null || nativeDir == null || nativeDir.isEmpty())
            throw new IOException("Closed initialization inputs required");
        if (mode == Mode.PRODUCTION) {
            // The actual production NPU code does not assign these keys. Reject
            // inheritance instead of silently removing or accepting an override.
            for (String key : new String[]{"GGML_HEXAGON_ARCH", "GGML_HEXAGON_LIBHTP_DIR",
                    "GGML_OPENCL_KERNEL_CACHE_DIR"})
                if (env.containsKey(key)) throw new IOException("Production initialization has inherited override: " + key);
        } else {
            String arch = env.get("GGML_HEXAGON_ARCH");
            if (arch != null && !arch.equals("79") && !arch.equals("v79") && !arch.equals("V79"))
                throw new IOException("Conflicting inherited Hexagon architecture");
            String htpDir = env.get("GGML_HEXAGON_LIBHTP_DIR");
            if (htpDir != null && !htpDir.equals(nativeDir))
                throw new IOException("Conflicting inherited HTP library directory");
        }
    }

    static void apply(Mode mode, Map<String, String> env, String nativeDir, String privateDrivers) throws IOException {
        requireInherited(mode, env, nativeDir);
        if (mode == Mode.PRODUCTION) {
            if (privateDrivers != null) throw new IOException("Production recipe must not use private driver copies");
            env.put("LD_LIBRARY_PATH", nativeDir + ":/vendor/lib64");
        } else {
            if (privateDrivers == null || privateDrivers.isEmpty())
                throw new IOException("Isolated recipe requires its verified private driver directory");
            env.put("LD_LIBRARY_PATH", nativeDir + ":" + privateDrivers);
        }
        // Exact common assignments in the actual LocalModelEngine NPU branch.
        env.put("ADSP_LIBRARY_PATH", nativeDir + ";/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp");
        env.put("HEPTA_LOCAL_NATIVE_LIB_DIR", nativeDir);
        env.remove("GENIEX_QAIRT_LIB");
        env.put("GENIEX_PLUGIN_PATH", nativeDir);
        if (mode == Mode.ISOLATED_V79) {
            env.put("GGML_HEXAGON_ARCH", "79");
            env.put("GGML_HEXAGON_LIBHTP_DIR", nativeDir);
            env.put("GGML_OPENCL_KERNEL_CACHE_DIR", "");
        }
    }

    private ProbeInitialization() {}
}

