# Build public Hepta 229

Use [tools/build_public229.py](tools/build_public229.py). It compiles the
exact public projection of the actual 229 source and produces an unsigned
diagnostic APK. It does not sign, install, create a controller, invoke a
model, access a phone or send UI input.

## Explicit inputs

The recorded HOST setup is Linux x86-64, Python 3, JDK 17.0.21+9, Android
API 36, R8/D8 8.7.18 and the declared AAPT2/zipalign binaries. The public
entrypoint contains no private developer-home paths.

[BUILD229-DEPENDENCIES.json](rebuild-inputs/BUILD229-DEPENDENCIES.json)
locks five tool entry files, eight compiler JARs, 55 runtime entries and
eight notices by bytes and SHA-256. Supply complete tool installations;
launcher pins do not replace their runtime libraries.

The runtime entries are 44 native libraries, classes2.dex, seven Kotlin
built-in resources and three small OCR assets. The previous 43 native
members are unchanged. The added libhepta_model_import.so is 7,576 bytes,
SHA-256 56aa0a9b2d993c37e84aae9586369efaf2830d678f6e15bad3fcfe8a51d82908.
The included native/model-import-publication.c documents its actual
source; this public assembly does not recompile native libraries.

The eight compiler JARs are json-20240303.jar, android.jar,
kotlin-stdlib-2.1.0.jar, annotations-23.0.0.jar,
onnxruntime-android-1.21.1.jar, compile-only-window-infos.jar,
ocr-dex-derived-host-only.jar and opencv-dex-derived-host-only.jar.
Compile-only declarations are not packaged as application definitions.

Use authorized local caches or obtain/build inputs under their upstream
and vendor terms. This is an explicit-input build, not an automatic
download or complete native-regeneration recipe. The dependency manifest
does not authorize redistribution of runtime binaries.

## Configure and execute

Copy [CONFIG229.example.json](rebuild-inputs/CONFIG229.example.json)
outside the source tree and replace its example paths.

With a directory containing exact APK-relative runtime members:

    python3 tools/build_public229.py \
      --config /absolute/path/to/hepta-build-config.json \
      --runtime-root /absolute/path/to/authorized-runtime \
      --out /absolute/path/to/new-public229-build

Or with an authorized APK containing those same members:

    python3 tools/build_public229.py \
      --config /absolute/path/to/hepta-build-config.json \
      --runtime-apk /absolute/path/to/authorized-runtime.apk \
      --out /absolute/path/to/new-public229-build

Only the 55 declared runtime entries are taken from a runtime APK.
Application Java, the primary DEX, manifest, resources and build identity
are rebuilt. The donor signature and application definitions are not
reused.

The output must be a fresh directory outside the source tree. It contains
the original step logs, RESULT.json, source snapshot, JAR, DEX, resources,
member manifests and
hepta-local-0.229.0-geniex013-mm2-public-unsigned.apk.

The configuration matches the actual diagnostic build: aapt2 --debug-mode,
compile SDK 36, target SDK 35 and minimum SDK 30. No release-mode switch
or signing configuration is provided.

## Actual public verification

The ten-command public build has actually passed. All 378 Java sources were compiled into 1,710 class
members. The complete class map and primary DEX match the actual 229
build. Runtime pins, resources, alignment, version, diagnostic flag,
target SDK and lack of INTERNET permission were checked.

[PUBLIC229-BUILD-RESULT.json](provenance/PUBLIC229-BUILD-RESULT.json)
is the original public result, SHA-256 2602b6f9aa166594a8b4e055491ce3575429ba5ae1f22021af52ab8f9609ce2e.
The public unsigned APK is **47838178 bytes**,
SHA-256 c27704161b144f1ac97c225a4ee61297747f1fae0d8f20a99a426f5a2bb11548. It was not signed or installed by this build.

All 68 APK member names and all member contents match the actual unsigned
229 artifact except assets/hepta-build-identity.json. That one difference
is intentional: the public identity records 1,497 public source members
plus the public builder and dependency lock, without the four private
historical inputs or eleven external source-tree binaries.

No private fixture suite, native recompilation, Android runtime check or
business operation was performed by this public build. Historical 226
qualification results are preserved under their original names and are
not relabeled as 229 test results.

## Recorded actual-build identities

These are the separately recorded complete 229 build artifacts:

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| Full source manifest | 223860 | 5318ee0c5bae93096db0618f491693a90bf96e03cc22617c7a3b948e1460cdc0 |
| Original build result | 62917 | abc4dffa93062ccdba271da821a87e6e0a5f8ecde521bbc7eed13e68f7833f97 |
| Original application JAR | 5080001 | 00a45d350d8da2885b3b9367830ff587c8724dd9ac89ad2b68064c76d5264373 |
| Original primary DEX | 5625128 | 853d53a913d62241a77854a25811822fef1c332ce28ab2446a8aaa7ae0e37546 |
| Original unsigned APK | 47972991 | 598c6addcf409cb5e478717fec26d710b1a872d41fd39ead2ab08ede235045b9 |

The original build schema is hepta229.general-auto-build.v1. It records
full_java_compilation=true and host_regression_executed=false. This
publication does not change that original qualification scope.

[ACTUAL229-SOURCE-MANIFEST.json](rebuild-inputs/ACTUAL229-SOURCE-MANIFEST.json),
[ACTUAL229-JAR-MEMBERS.json](rebuild-inputs/ACTUAL229-JAR-MEMBERS.json) and
[ACTUAL229-APK-MEMBERS.json](rebuild-inputs/ACTUAL229-APK-MEMBERS.json)
provide the exact input and output mappings. Hash-only entries for the
fifteen excluded source members do not publish their contents.
[EXTERNAL-INPUTS229.json](rebuild-inputs/EXTERNAL-INPUTS229.json) records
their reasons.

## Signing and device evidence

This entrypoint stops at an unsigned APK. Keys and passwords are absent
from the checkout, configuration and result. No automatic signing or
device-update operation is implemented.

The separately signed 229 artifact has already been installed and normal
App recovery and LFM3 import have their own device records. Those records
do not turn this public unsigned APK into an installed artifact and do
not establish application business acceptance. See
[QUALIFICATION-229.md](QUALIFICATION-229.md).
