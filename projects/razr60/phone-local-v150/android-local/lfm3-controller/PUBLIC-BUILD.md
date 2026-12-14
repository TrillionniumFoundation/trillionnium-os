# Build public Hepta 231

Use [tools/build_public231.py](tools/build_public231.py). It compiles the
exact public projection of actual 231 and produces an unsigned diagnostic
APK. The entrypoint performs no signing, installation, model invocation,
phone access or UI input.

Actual 231 has also been separately signed exactly once with the
existing certificate. It has not been installed at this checkpoint.
The public rebuild described here remains unsigned; no 231 device
runtime or business acceptance is recorded.

Version 231 changes the three fixed framework dump readers in
BackgroundTaskOrganizer and PublicRetiredForeignReader, adds the
package-private BoundedFrameworkDump helper, and updates the Android
version metadata. The source keeps the caller's original deadline while
a daemon owns the synchronous Binder dump and its writer descriptor.
The worker can outlive a failed caller; cancellation and completed remote
cleanup are not claimed.

## Explicit inputs

The recorded HOST setup is Linux x86-64, Python 3, JDK 17.0.21+9,
Android API 36, R8/D8 8.7.18 and the declared AAPT2/zipalign binaries.
The public entrypoint contains no private developer-home paths.

[BUILD231-DEPENDENCIES.json](rebuild-inputs/BUILD231-DEPENDENCIES.json)
locks five tool entry files, eight compiler JARs, 55 runtime entries and
eight notices by bytes and SHA-256. Supply complete tool installations;
launcher pins do not replace their runtime libraries. Its version and
primary DEX pin identify actual 231. Tool, compiler, runtime and notice
pins are unchanged from the historical 230 lock.

Runtime entries are 44 native libraries, classes2.dex, seven Kotlin
built-in resources and three small OCR assets. All match actual 230.
The atomic import member libhepta_model_import.so remains 7,576 bytes,
SHA-256 56aa0a9b2d993c37e84aae9586369efaf2830d678f6e15bad3fcfe8a51d82908.
Its C source remains published at native/model-import-publication.c.
This assembly does not recompile any native library.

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

Copy [CONFIG231.example.json](rebuild-inputs/CONFIG231.example.json)
outside the source tree and replace its example paths.

With exact APK-relative runtime members in a directory:

    python3 tools/build_public231.py \
      --config /absolute/path/to/hepta-build-config.json \
      --runtime-root /absolute/path/to/authorized-runtime \
      --out /absolute/path/to/new-public231-build

Or with an authorized APK containing those members:

    python3 tools/build_public231.py \
      --config /absolute/path/to/hepta-build-config.json \
      --runtime-apk /absolute/path/to/authorized-runtime.apk \
      --out /absolute/path/to/new-public231-build

Only the 55 declared runtime entries come from that APK. Application
Java, the primary DEX, manifest, resources and build identity are rebuilt.
The donor signature and primary application definitions are not reused.

The output must be a fresh directory outside the source tree. It contains
original command logs, RESULT.json, the source snapshot, JAR, DEX,
resources, member manifests and
hepta-local-0.231.0-geniex013-mm2-public-unsigned.apk.

Configuration matches the actual diagnostic build: aapt2 --debug-mode,
compile SDK 36, target SDK 35 and minimum SDK 30. No release-mode switch
or signing configuration is provided.

## Actual public verification

The ten-command public build has passed. It compiled all 380 production
Java files into 1,716 class members, generated the primary DEX, assembled
resources and checked alignment, runtime pins, version, diagnostic flag,
target SDK and absence of INTERNET permission.

The complete class member map and primary DEX match actual 231.
All 68 APK member names and member contents match except
assets/hepta-build-identity.json. This intentional difference records
1,499 public source members plus the current builder and dependency
lock, without the four private historical inputs or eleven external
source-tree binaries.

The exact public result is
[PUBLIC231-BUILD-RESULT.json](provenance/PUBLIC231-BUILD-RESULT.json),
16421 bytes, SHA-256 993f615dd7276c01c104c6100ec2929f8af1ea7464293ebbef299dcf0824bc4f.
The public unsigned APK is 47843890 bytes, SHA-256
ba3c1d733e00cf03ea2882f364b12368c07ebcbc01a62e1189236c4356065e1b.
Its application JAR is 5091754 bytes, SHA-256
07ba604b9a2fb04f805492c9d9d9ccd9dc1042ce195d0fd8bd4e6f7fa88d83db.
This public build did not sign or install its output.

## Recorded actual 231 artifacts

| Actual 231 artifact | Bytes | SHA-256 |
|---|---:|---|
| Full source manifest | 224131 | 42cf4e5bff123216d7aaacb5d22fba1efd1a1d265f929f6b0f943d91aa6c93c5 |
| Original build result | 62804 | 11a2b31831070a064ba2428f42a26079ae0f6aa01461889498eae2874224468a |
| Application JAR | 5091754 | 07ba604b9a2fb04f805492c9d9d9ccd9dc1042ce195d0fd8bd4e6f7fa88d83db |
| Primary DEX | 5635600 | 5f004591c70a6a13d7394fe1f3e8e0c68bbed05c68af126d43da7e827e0caa9f |
| Unsigned APK | 47977087 | b08a7dc8ab5fed58ddf049a80d7ddc0f6a30249bedaacc00c2284080355f1a0a |
| Separately signed APK | 47990190 | 8d0dc87f5847705934985afe682fc963b4e68ec57fed93e94816070ca06c2121 |

The separate single-signature receipt is 19,020 bytes, SHA-256
cbc5c42f543a5d9213b0c247922155e2fcfad0567bf06efc3eded5b34406bb44.
It records one signer invocation and zero phone operations. The
certificate SHA-256 is
202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5.
[RELEASE231-STATUS-SUMMARY.json](provenance/RELEASE231-STATUS-SUMMARY.json)
records the built, signed and not-installed checkpoint. The signature
does not establish phone runtime or business acceptance.

The complete build schema is hepta231.general-auto-build.v1. It records
full_java_compilation=true and host_regression_executed=false.
[ACTUAL231-BUILD-SUMMARY.json](provenance/ACTUAL231-BUILD-SUMMARY.json)
is the restricted summary of that original build.
The separate source/class comparison matches all eight members emitted
by the normal candidate compilation to the complete 231 JAR. It also
finds 1,710 actual230 class members and the previously qualified 51 class
members unchanged. Those comparisons do not relabel earlier suites as
newly executed 231 tests.

[ACTUAL231-SOURCE-MANIFEST.json](rebuild-inputs/ACTUAL231-SOURCE-MANIFEST.json),
[ACTUAL231-JAR-MEMBERS.json](rebuild-inputs/ACTUAL231-JAR-MEMBERS.json) and
[ACTUAL231-APK-MEMBERS.json](rebuild-inputs/ACTUAL231-APK-MEMBERS.json)
provide exact mappings.
[EXTERNAL-INPUTS231.json](rebuild-inputs/EXTERNAL-INPUTS231.json) records
the same fifteen exclusions. Hash-only entries do not publish their
contents.

## Limits and historical records

The work recorded here establishes normal compilation, source/class
identity and payload preservation. It does not establish Android Binder
timing, normal phone output, cancellation, completed remote cleanup,
App-goal success or all-app compatibility. No fault reproduction,
simulated hang or stress qualification is claimed.

Service lookup and other framework reads outside the three scoped
dump methods remain synchronous. A timed-out daemon may remain alive
and keep the conservative single-read slot occupied.

No private fixture suite, native compilation, Android runtime check or
business operation is part of this public build. See
[QUALIFICATION-231.md](QUALIFICATION-231.md) for the exact evidence scope.
[QUALIFICATION-230.md](QUALIFICATION-230.md), the 230 builder and all
versioned 230 manifests remain historical records of their original
inputs and observations.

Keys and passwords are absent from this entrypoint, its configuration
and its output. The public unsigned rebuild and the separately signed
actual 231 package remain distinct artifacts. Actual 231 has not been
installed at this recorded checkpoint; no device runtime or business
acceptance is claimed.
