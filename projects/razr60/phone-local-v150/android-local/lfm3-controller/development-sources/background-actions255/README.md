# Hepta Razr Android 255 source checkpoint

## Recorded status

The installed application is **0.255.0-geniex013-bg-actions** (version code 255). Completed end-to-end phone business tasks in this qualification series: **0**. Production readiness has not been established.

The signed APK is 48,080,302 bytes, SHA-256 `b260c4206f1c80b3eaf6cabcc5c4d27ef0b35441e97bdb087c263785b97aa8ad`. The [installation receipt](provenance/INSTALLATION-RESULT.json) and [installed identity](provenance/INSTALLED-CURRENT.json) confirm the same-certificate upgrade, UID 10481, unchanged inventory of 49 model files, preferences, existing task identities and physical-screen focus. Installation performed no model inference or fresh 255 recovery. The old journal has now been retired by the separately observed native recovery below.

The 579 attempt stopped during prelaunch freshness checks. Two HOST successor source files were subsequently published with create-only writes; the original eight sources and BINDING remained unchanged. The actual normal release of 579 returned exit 0. Its helper terminal already existed, so no stop request was dispatched; two absence observations completed the release check. This closes that failed-prelaunch scope only.

Display 580 is [actually released](provenance/OUTER580-RELEASE-RESULT.json), with zero stop requests and two independent absence observations. Its original terminal located a stale sample after staging. The repaired helper has now passed real create, capture and pre-input checks on new virtual display 581 and opened Hepta there. [Native255 recovery](provenance/NATIVE255-RECOVERY-RESULT.json) completed with exit 0, stdout EOF, verified absence and journal retirement. The original Qwen journal is absent. The one cleanup tap had an unknown ADB acknowledgment; that timeout is preserved and the tap was not repeated. Model selection and business cases require their own subsequent results.

## Complete source and product identity

`source/` carries **1,518 files** directly. Eleven retained Mobi048 ELF dependencies are recovered from the exact signed 255 APK, completing the **1,529-file** [source manifest](SOURCE-MANIFEST.json). Its original bytes are 226,102 bytes, SHA-256 `dbf568293a537bec6104c16e4ba93ac1082ccfb7bfda8b4c62ad45b10524cb08`.

The [qualified complete build](provenance/BUILD-RESULT.json) compiled **391 Java sources into 1,781 classes**. All **44 native APK members and classes2.dex** remain byte-identical to 254. The APK payload changes are limited to AndroidManifest.xml, classes.dex and the build-identity asset. The application has no INTERNET permission.

| Qualified artifact | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete compiled JAR | 5,254,506 | `65451dccfb7d88bca5da7c58d4b2a1a53f8f65fe52d32a6f31038610d0071156` |
| Unsigned APK | 48,067,199 | `1a4a52ed9777a937bf16f6f48d6175ae049e21ec0888ed30052aa8849a4c6525` |

The changes cover Mobi preparation and prompt projection, the physical-fence treatment of transient profile evidence, and process-failure diagnostics. The complete source and retained provenance identify the actual inputs; fixture coverage does not establish phone execution.

## Five gates on the same complete JAR

The [final gate index](provenance/FINAL-GATES.json) binds all five gates to the qualified JAR above. These gates did not recompile production Java.

| Gate | Recorded result | Evidence boundary |
| --- | --- | --- |
| [Mobi preparation](provenance/MOBI-RESULT.json) | 10 cases, 83 assertions | Authored process/prompt fixtures; no native inference or phone AX read |
| [Process diagnostics](provenance/PROC-RESULT.json) | 7 cases, 130 candidate assertions | Authored Proc rows; unchanged call traces and error codes; no OS Proc reads |
| [Physical/profile fence](provenance/PHYSICAL-RESULT.json) | 23 cases, 101 assertions | HOST Binder/clock fixtures and saved nearby observations; no full Android Binder checker |
| [LFM/Qwen Java protocol](provenance/QWEN-RESULT.json) | 15 cases, 711 assertions | No actual SDK generation; native fixtures were not replayed for 255 |
| [Action timing](provenance/TIMING-RESULT.json) | 10 candidate cases, 41 assertions | Authored clock fixtures; no actual Android AX graph read |

Additional HOST evidence includes the [Mobi consumer regression](provenance/CONSUMER-REGRESSION.json), with 8 cases and 119 assertions; the [policy transport regression](provenance/POLICY-TRANSPORT-REGRESSION.json), with 50 assertions; and the [never-launched release regression](provenance/EMPTY-RELEASE-REGRESSION.json), with 25 cases. Transport startup counts come from local fake executions and are not measured Android latency. Release fixtures use immutable 579 failure bytes with authored surrounding device state. The actual 579 release observation above is separate from those fixture results. The additive [r2 release entrypoint](host/ordinary255/ordinary_task_driver255_empty_release_r2.py) also accepts an originally absent process-identity field without inventing a historical value. Its [33-case, 225-assertion regression](provenance/EMPTY-RELEASE-R2-REGRESSION.json) preserves original freshness/lease checks for any stop request and records provenance if the original live identity read succeeds before a later failure. Existing-terminal handling remains read-only with two independent resource-absence checks. The r2 entrypoint subsequently completed the actual 580 release above.

## Policy helper and fixed model metadata

The [bounded producer](host/policy-helper255/run_host_build.py) and [actual HOST build](provenance/POLICY-HELPER-HOST-RESULT.json) preserve the original fixed DEX as input. [Complete method comparison](provenance/POLICY-HELPER-DEX-PROOF.json) verifies 262 unchanged methods and three exact inverse transformations; only transient policy-response fsync is removed, while durable sync, leases, input and release logic remain. [Regression](provenance/POLICY-HELPER-REGRESSION.json) passed 16 cases and 102 assertions on the actual new adapter JAR with an authored clock/sink and a fixed-DEX semantic fixture. Original nonce, five-second request, 1500 ms sample age and helper lifetime remain unchanged.

[Qwen4 fixed metadata](research/QWEN4-PINNED-METADATA.md) and [static qualification](research/QWEN4-METADATA-QUALIFICATION.json) record newer Q2 and Q3 Compact v2 packages. These checks establish file-list and layout consistency, not inference or business success.

## Native materialization and standalone rebuild

Run from this checkpoint directory with the exact already-signed APK:

```sh
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.255.0-geniex013-bg-actions.apk --check-only
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.255.0-geniex013-bg-actions.apk
```

[The helper](materialize_native.py) checks the whole APK hash, all eleven [member sizes and hashes](NATIVE-ARTIFACTS.json), destination paths and unchanged APK identity. It refuses different existing destination bytes and performs no download. The 255 helper is written; its real signed-255 `--check-only` invocation is **still pending**. Retained 254 native evidence is not a new 255 helper run.

The independent build in `/home/qq/hepta-2817368e-production255-r1` has now completed and its three original reports were retrieved and hash-verified. [Preparation](provenance/STANDALONE-PREPARE-RESULT.json), the [full independent rebuild](provenance/STANDALONE-REBUILD-RESULT.json), and the [execution result](provenance/STANDALONE-EXECUTION-RESULT.json) record all eight build steps exiting 0. In 16.062 seconds, 391 Java sources produced 1,781 classes; the complete JAR, all 68 APK payload members and the entire unsigned APK were byte-identical to the qualified integration output. Network isolation was active and all three specified historical integration/build roots were hidden. The earlier MCP read timeouts delayed receipt retrieval; the build was not repeated.

The standalone builder uses the complete source, eight copied compiler dependencies and the fixed retained toolchain. It requires network isolation, hidden historical build roots, exact JAR equality, all 68 payload members and whole unsigned-APK equality. Native members are retained, not recompiled. Signed APKs, model weights, private keys and the compiler installation are not included in this Git source snapshot.

## Preserved operating boundaries

Original observation, planning, work and display-lease deadlines remain in force. A late or stale read does not renew the original deadline or helper lifetime. HOST fixture passage does not waive these gates.

Phone actions remain confined to independently owned background displays. **Main display 0 and cover display 1 receive no test input**; their tasks are not moved or stopped to force a pass. Purchases stop before an unspecified transaction or payment. Actual model tool execution, app-state readback and cleanup each require their own preserved phone evidence.
