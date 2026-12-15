# Retired-root field compatibility candidate r2

Status: **isolated, unactivated source candidate**. The production parser has now passed the classification regression described below using its exact source and a complete published236 dependency closure. This is a platform-format compatibility candidate; a fresh device failure row is still needed before attributing the current device blocker to it. No installation, device recovery or absence proof follows from these tests.

## Production change

The exact actual239 Fence baseline is 142,430 bytes, SHA256 `6988e0e5522cd03b79cff3a968a6af8b1a9ae8ad9cad3e9a98e843bf8dcdf00a`. Candidate r2 is 142,856 bytes, SHA256 `7b1efb999f2985eceaee4385437f16a8e4fff5441b2039c6c0e2ceb5ff89a9f5`.

Only `omittedRetiredCandidate` changes. Its existing retired-fragment, detached app-history and secondary-HOME shapes may omit the entire `mRootProcess` field. When the field exists, it must be unique and must still pass the original exact ProcessRecord grammar, positive PID, full UID and package checks.

The r2 uniqueness detector uses `^\s*mRootProcess\b`, the same whitespace and word-boundary domain as the existing presence detector. This closes the r1 review finding where a valid field followed by a form-feed- or vertical-tab-prefixed malformed duplicate could escape a narrower spaces/tabs-only count. A lone malformed prefixed field still fails the original strict ProcessRecord grammar.

Reversing the one method-local replacement restores the exact baseline bytes. All identity, affinity, activity kind, flags, perceptibility, activity-record, age and retained-proof checks remain unchanged. The physical `Activity.app` branch is also unchanged.

A successful classification sets a provisional history-shape flag. It does not establish process exit, resource absence, live ownership or cleanup permission. The full independent retained read remains mandatory, including its original/current recents, Binder tables, exact identities, DM lookups, AM/WM joins, exclusions and freshness conditions.

## Platform evidence

The official AOSP mirror's `android16-release` sources were inspected at these Git blob identities. They describe platform behavior; they are not asserted to be the installed vendor framework source.

| Source | Git blob | Relevant behavior |
|---|---|---|
| [Task.java](https://github.com/aosp-mirror/platform_frameworks_base/blob/android16-release/services/core/java/com/android/server/wm/Task.java) | `89634707995a1b78ce2e6565c91bacb0affcf758` | The dump prints `mRootProcess` only while the reference exists. |
| [WindowProcessController.java](https://github.com/aosp-mirror/platform_frameworks_base/blob/android16-release/services/core/java/com/android/server/wm/WindowProcessController.java) | `d356128205dfe32a4858a8e01e51dff5641baf42` | Process death clears recent-task associations and the corresponding task root-process references. |
| [ProcessRecord.java](https://github.com/aosp-mirror/platform_frameworks_base/blob/android16-release/services/core/java/com/android/server/am/ProcessRecord.java) | `400c699bf93f9f22f6e59b0f676c67961bf4bc05` | Text includes token, PID, process name and compact UID; a representable zero PID is not running-process evidence. |
| [ActivityRecord.java](https://github.com/aosp-mirror/platform_frameworks_base/blob/android16-release/services/core/java/com/android/server/wm/ActivityRecord.java) | `78100b7a06c995a0941c6591f425dd05fee77f3d` | A destroyed, non-finishing Activity may remain in history after detaching from its process. That separate parser case is unchanged here. |

## Executed regression and its scope

`test/RetiredRootFieldRegression.java` contains **59 classification cases** and invokes the actual private production `omittedRetiredCandidate` method by reflection. It requires the loaded Fence class's exact byte hash and CodeSource before running cases. No product class is replaced with a stub or copied into the fixture.

The 46 complete production sources in `ci/SOURCE-CLOSURE.json` compile into 197 production class files for each mode. They use the published236 dependency versions and the exact Fence baseline or r2 source. Only `PublicOwnGroupPhysicalFence.class` differs between the two compiled class sets. Each JVM run actually loaded 31 production classes; every observed production CodeSource and class-file hash was checked.

| Executed mode | Cases | Assertions | Failures | Loaded Fence.class SHA256 |
|---|---:|---:|---:|---|
| Exact Fence baseline with published236 dependencies | 59 | 267 | 0 | `b42ee1fa520df2c413a49c2011d6a874034ced399dcb616dd3f3dd99caace7f0` |
| Exact r2 Fence with the same published236 dependencies | 59 | 231 | 0 | `e8fa4ccf1957c8abfc03d7c5e75e468f9358b84c54f54291853b09ef4f7377e6` |

Cases cover valid and wholly omitted roots for all three shapes; explicit null, malformed, indentation and duplicate fields; the 12 form-feed/vertical-tab additions; wrong package/full UID and zero PID; identity and affinity conflicts; PIP/perceptibility; malformed shape and intent; physical-display/user/kind exclusions; and missing/duplicate history age. Every accepted classification must preserve the original fields and raw body, set exactly one provisional shape flag, and leave proof and live membership absent.

The only Android link header is the complete source at `ci/platform-header/android/os/SystemClock.java`. Its constructor and `elapsedRealtime()` both increment counters and **always throw**. Both counters stayed **zero in both JVM runs**. `ci/wrapper/org/trillionnium/hepta/tests/FrameworkFreeClassificationMain.java` reports these counts even when the fixture fails. No Android time or default value is supplied.

JSON is the 25 complete official JSON-java 20240303 sources, verified individually by byte count, SHA256 and Git blob SHA1. The tag resolves to commit `f9b5587c87aaf02e4a5ed1991d48d6c05993624a`; `ci/JSON-SOURCE-ORIGIN.json` records it. This is source compilation and does not claim to reproduce the previously pinned host JSON JAR.

The observed runtime was OpenJDK 21.0.13.1. Production and JSON were compiled with source/target 8 and the fixture with source/target 17. The local runtime lacks `ct.sym`; **no `--release` API binding is claimed**.

The first runner completed both compiles and the baseline JVM successfully, then rejected equivalent `file:/` and `file:///` spellings in its log postprocessor. Its failed result, native exit codes, stdout and class-load log remain intact. A separate continuation checked URI components without relaxing the path/authority, reverified all original inputs and compiled bytes, reused that completed baseline, and executed the candidate once. The final continuation result is 104,662 bytes with SHA256 `e647ee9ca8286bc1acf1c5674acf4efb1227fdfcff4fd0ff9389fe013e7db583`. This is independent source classification, **not actual239 JAR qualification or Android execution**. The prior 12 actual239 suites were neither rerun nor inherited.

## Minimal independent CI path

The existing `.github/workflows/hepta-local-android.yml` rebuilds native dependencies and invokes an obsolete full-build entry point. It is unnecessary for this isolated parser regression. A separate job can use Python 3.9+ and a JDK 17+ compiler, with no SDK, NDK, MNN, JNI, device or H service.

From this candidate directory:

```sh
python3 -I -B ci/prepare_source_closure.py --destination /tmp/hepta-parser-sources
python3 -I -B ci/run_source_classification.py --sources /tmp/hepta-parser-sources --output /tmp/hepta-parser-results
```

The first command reads only 71 immutable Git blobs: 46 production sources plus 25 JSON sources, totaling 1,898,691 bytes. It verifies byte count, SHA256 and Git object identity, refuses redirects and does not clone a repository. A normal read-capable `GITHUB_TOKEN` may be needed for repository access or rate limits; it is never written to reports. The second command is entirely local and refuses an existing output directory.

The materializer's `--verify-only` mode has verified all 71 existing members with zero downloads. The portable runner's syntax and help entry point have been checked. **Its fresh full-run entry point and online download path have not been executed**; the runtime evidence above comes from the preserved original runner plus continuation, using the same exact source/fixture/header bytes. No remote CI job has been triggered.

## Remaining required qualification

1. When the existing host build closure is available, compile this isolated Fence against the exact actual239 production JAR and its existing build dependencies. Do not substitute these published236 results for that qualification.
2. Run the 59-case fixture with the original239 class and the isolated candidate using each matching loaded-class hash and CodeSource. Preserve exit codes and class-load logs. Keep this result separate from the 12 previously completed actual239 suites.
3. Perform the necessary Android replay against the actual runtime and join a fresh complete device capture to the parser before attributing a device failure to this compatibility case.
4. Any later integration requires a new explicit source manifest, build and qualification. The existing actual239 release artifacts remain distinct.

The actual-product fixture invocation is:

```text
java -Xlog:class+load=info -cp <fixture-classes>:<tested-product-classes>:<existing-runtime-dependencies>
  org.trillionnium.hepta.background.RetiredRootFieldRegression
  <baseline|candidate> <expected-loaded-Fence.class-sha256> <exact-production-CodeSource-URI>
```

These bracketed values are required inputs, not observed actual239 candidate results.
