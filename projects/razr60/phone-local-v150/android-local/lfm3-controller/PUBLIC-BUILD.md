# Build public Hepta 230

Use [tools/build_public230.py](tools/build_public230.py). It compiles the
exact public projection of actual 230 and produces an unsigned diagnostic
APK. It does not sign, install, create a controller, invoke a model,
access a phone or send UI input.

## Explicit inputs

The recorded HOST setup is Linux x86-64, Python 3, JDK 17.0.21+9,
Android API 36, R8/D8 8.7.18 and the declared AAPT2/zipalign binaries.
The public entrypoint contains no private developer-home paths.

[BUILD230-DEPENDENCIES.json](rebuild-inputs/BUILD230-DEPENDENCIES.json)
locks five tool entry files, eight compiler JARs, 55 runtime entries and
eight notices by bytes and SHA-256. Supply complete tool installations;
launcher pins do not replace their runtime libraries. The new dependency
manifest explicitly identifies version 230 and diagnostic configuration.
The prior 229 manifest remains historical, including its stale 226
version metadata; its tool and runtime pins are unchanged here.

Runtime entries are 44 native libraries, classes2.dex, seven Kotlin
built-in resources and three small OCR assets. All match 229. The atomic
import member libhepta_model_import.so remains 7,576 bytes, SHA-256
56aa0a9b2d993c37e84aae9586369efaf2830d678f6e15bad3fcfe8a51d82908.
Its C source is published at native/model-import-publication.c; this
assembly does not recompile any native library.

The eight compiler JARs are json-20240303.jar, android.jar,
kotlin-stdlib-2.1.0.jar, annotations-23.0.0.jar,
onnxruntime-android-1.21.1.jar, compile-only-window-infos.jar,
ocr-dex-derived-host-only.jar and opencv-dex-derived-host-only.jar.
Compile-only declarations are not packaged as application definitions.

Use authorized caches or obtain/build inputs under their applicable
terms. This explicit-input build is not an automatic download or complete
native-regeneration recipe. The manifests do not authorize redistribution
of external runtime binaries.

## Configure and run

Copy [CONFIG230.example.json](rebuild-inputs/CONFIG230.example.json)
outside the source tree and replace its example paths.

With exact APK-relative runtime members in a directory:

    python3 tools/build_public230.py \
      --config /absolute/path/to/hepta-build-config.json \
      --runtime-root /absolute/path/to/authorized-runtime \
      --out /absolute/path/to/new-public230-build

Or with an authorized APK containing those members:

    python3 tools/build_public230.py \
      --config /absolute/path/to/hepta-build-config.json \
      --runtime-apk /absolute/path/to/authorized-runtime.apk \
      --out /absolute/path/to/new-public230-build

Only the 55 declared runtime entries come from that APK. Application
Java, the primary DEX, manifest, resources and build identity are rebuilt.
The donor signature and primary application definitions are not reused.

The output must be a fresh directory outside the source tree. It contains
original command logs, RESULT.json, source snapshot, JAR, DEX, resources,
member manifests and
hepta-local-0.230.0-geniex013-mm2-public-unsigned.apk.

Configuration matches the actual diagnostic build: aapt2 --debug-mode,
compile SDK 36, target SDK 35 and minimum SDK 30. No release-mode switch
or signing configuration is provided.

## Actual public verification

The ten-command public build has actually passed. The ten commands compile all 379 Java files into
1,712 class members, generate the primary DEX, assemble resources and
check alignment, runtime pins, version, diagnostic flag, target SDK and
absence of INTERNET permission.

The complete class member map and primary DEX match the actual 230
build. All 68 APK member names and member contents match except
assets/hepta-build-identity.json. This intentional difference records
1,498 public source members plus the current builder and dependency
lock, without the four private inputs or eleven external source-tree
binaries.

[PUBLIC230-BUILD-RESULT.json](provenance/PUBLIC230-BUILD-RESULT.json)
is the exact public result, SHA-256 928b336461b0f3cc90f5252412f0538ce8786cbf124cb759a04d32ffe0f4b4e6.
The public unsigned APK is **47842329 bytes**, SHA-256
9593b82849ece30b396d89813417bcd7bea4fafc466706d471759d29ce36976e. The application JAR is SHA-256 4410c6ddd62005ee26a8fc311539b4c00768e96c3e9deeb40a980466ea8b527b.
This public build did not sign or install its output.

## Recorded complete-build identities

| Actual 230 artifact | Bytes | SHA-256 |
|---|---:|---|
| Full source manifest | 223994 | 7a719647e54279bfa75e598aefb48015392deedbd587df65128b2a22c031ae0f |
| Original build result | 65227 | d001ae2922ae08d570cbef3c063e2cde6ffeb47e3ced2d62a95d3d5fc26aedab |
| Application JAR | 5087032 | 4410c6ddd62005ee26a8fc311539b4c00768e96c3e9deeb40a980466ea8b527b |
| Primary DEX | 5633584 | 978c57d2e3ad384a1303a1435b4c20fcd7eec378346007ed9ab63d6f27bf5eb1 |
| Unsigned APK | 47977087 | 12812819334eab1a9c03b6f99cf97e1f51b83d9d3c4603f076e5c33c72c0628c |
| Separately signed APK | 47990190 | 7210c066b310d562ed328c61e6ed4d7f0335b7721e6474b40d95ed54f6240ba0 |

The complete build schema is hepta230.general-auto-build.v1. It records
full_java_compilation=true and host_regression_executed=false. Separate
HOST qualifications are linked to the final class families by exact
source/member equality; the original build scope is not relabeled.

[ACTUAL230-SOURCE-MANIFEST.json](rebuild-inputs/ACTUAL230-SOURCE-MANIFEST.json),
[ACTUAL230-JAR-MEMBERS.json](rebuild-inputs/ACTUAL230-JAR-MEMBERS.json) and
[ACTUAL230-APK-MEMBERS.json](rebuild-inputs/ACTUAL230-APK-MEMBERS.json)
provide exact mappings.
[EXTERNAL-INPUTS230.json](rebuild-inputs/EXTERNAL-INPUTS230.json) records
the fifteen exclusions. Hash-only entries do not publish their contents.

## Limits

No private fixture suite, native compilation, Android runtime check or
business operation is part of this public build. Earlier test results
retain their original source/JAR scope. See
[QUALIFICATION-230.md](QUALIFICATION-230.md) for the specific prior HOST
evidence and class comparison.

Keys and passwords are absent from this entrypoint, its configuration
and its output. The separately signed 230 package has not been installed
at this checkpoint. Prior 229 cold-inference and App-selection results
do not establish 230 runtime behavior or business acceptance.
