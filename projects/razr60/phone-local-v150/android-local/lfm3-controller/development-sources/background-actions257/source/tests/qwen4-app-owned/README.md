# Qwen4 direct-child component host qualification

This runner preserves the original ten test/helper files and executes their actual production contracts against a complete application JAR. It covers the real host-file preservation producer and prepare consumer, sidecar/recovery transactions, terminal and release contracts, fake-JNI error cleanup, and real host pipes. It does not execute Android Context, the Android UID/SELinux path, the Android memory or StatFs adapters, or the native engine.

Supply `--compiled-app`, `--java-home`, `--android-jar`, `--json-jar`, `--header-jar`, five `--runtime-jar` arguments, `--template`, `--runtime-config`, and a fresh `--out` directory to `run_host.py`. Template and runtime-example fixtures are external inputs, never generated from production output. The runner records and rechecks all source/JAR/fixture hashes and rejects production class overrides.

Expected component counts are storage handoff 30, real-file IO 89, prior-journal/disk 35, sidecar recovery 38, session cleanup 94, terminal/release 63, recovery fault/census 219, and host pipes 13. The authority fixture additionally executes the real terminal and ACK/READY validators. The inherited dense 048 suite is a separate gate in the complete product build.

No real 31 GB model bundle is hashed in these tests. Host qualification does not establish phone startup, available memory, actual child termination on Android, Hexagon inference, DFlash draft use, or business tool execution. The fixed Qwen4 text diagnostic retains its 240,000 ms absolute deadline; this package adds no model importer.
