# Build the independent local controller

The current manifest declares versionCode **114**, versionName **0.114.0**.
This is an independently identified public source review. Compilation, runtime
assembly, signing, device acceptance and application completion have separate
evidence requirements.

## Source and publication boundary

`SOURCE-MANIFEST.json` lists the exact published members and current production
inputs. Application Java and native inference implementations match the frozen
0.114 source. This candidate adds an explicit public VLM build/provenance profile;
its build tools, manifests and tests have separate current source identities.
The README and this guide are public delivery documentation. Two historical device inputs remain
external:

- `native/vlm-worker/tests/runtime-pins/d125-installed-runtime-metadata.json`
- `native/vlm-worker/provenance/RUNTIME-PINS-HOST-R1.json`

The first contains an old installed-device metadata fixture. The second records
its historical device-stat replay. They are not substituted with synthetic data,
and their original SHA values and old source manifests remain unchanged.
The source manifest identifies these exclusions. Therefore this tree cannot
recreate the exact private diagnostic build identity.

The seven reviewed runtime dependency/build lock files are retained unchanged.
They contain library, source, model or projector identities and provenance;
they do not contain the binary model or runtime payloads. The historical Mobi memory128 records and the later LES compilation/completion
records retain their actual bytes. Their absolute
build-host and toolchain paths describe that historical compilation and are not
portable installation instructions or proof that a new machine has those files.

No private phone screenshots, task archives, signing key, model weights or newly
collected device records are included. The retained third-party org.json JAR is
the exact public Maven `org.json:json:20240303` artifact, not a phone output.

## Verify the published source

With Python 3.10 or newer, run from this directory:

```sh
python3 -B tools/verify_source.py
```

This validates complete file membership and every listed SHA. A changed source
needs a newly generated, reviewed manifest; an older manifest is not evidence
for a later edit.

The original full host entry remains available to maintainers with all its
required inputs:

```sh
python3 -B tools/run_host_checks.py --out /absolute/new/host-evidence
```

The output directory must be new. That entry includes historical private
replays, exact older source qualifications and external fixtures. Its complete
185-suite history is **not publicly reproducible from this source bundle**.
In particular, the original runtime-pin replay requires the omitted d125 input;
historical E42 bootstrap evidence has its own missing-original boundary.
Do not delete assertions, repin invented fixtures or describe a selected
current regression as the original complete suite. No full 185-suite PASS is
claimed for this public 0.114 source.

## Android compilation

The original `build_mac.py` uses an existing JDK 17, Android SDK, pinned Android
NDK, the exact GenieX 0.12.0 libraries and the complete pinned OCR runtime package.
It does not fetch these dependencies or contact the phone.

```sh
export JAVA_HOME=/absolute/path/to/jdk-17
export ANDROID_SDK_ROOT=/absolute/path/to/android-sdk
export ANDROID_NDK_ROOT=/absolute/path/to/verified-ndk
export GENIEX_ANDROID_LIB_DIR=/absolute/path/to/pinned-geniex-v0.12.0/lib
export LOCAL_OCR_ANDROID_RUNTIME_DIR=/absolute/path/to/complete-pinned-ocr-runtime-package
export HEPTA_BUILD_VARIANT=release
export HEPTA_BUILD_OUT=/absolute/new/android-build
python3 -B build_mac.py
```

The builder verifies the selected runtime and toolchain identities, compiles all
application Java/resources and DEX, excludes compile-only framework definitions,
checks required OCR definitions, and records current source inputs. Its outputs
include `base.apk`, DEX, `libhepta_local_runner.so` and
`mac-build-receipt.json`. These unsigned compilation outputs require full runtime
assembly before they form an installable controller.

Qualification must name this public manifest and the actual output receipt.
The private diagnostic SDK/package results have a different input map and cannot
be used as this checkout's build result. Results retained for earlier public
0.103 or private diagnostic sources also remain bound to those exact subjects.

## Runtime dependencies

If the exact GenieX release is not already cached, the separate host downloader
verifies its complete size and SHA:

```sh
python3 -B tools/fetch_pinned_runtime.py --destination /absolute/new/geniex-runtime
```

Keep the complete verified release archive beside the extracted libraries, or
provide `GENIEX_ANDROID_ARCHIVE` explicitly. A similarly named individual library
does not satisfy the runtime closure.

Assembly also requires the independent MNN, UI-Venus, current-frame VLM, Mobi047
and OCR packages with their full original receipts. Their source and binary pins
remain in the tree. Where no public binary endpoint is provided, the separately
retained build or an independently qualified rebuild is required. Different
bytes require new reviewed pins and qualification.

The current Mobi047 package is qualified by
`tools/verify_mobi047_les_runtime.py`. Its complete worker is the actual LES
W8/P4/H2 native component compiled for version 112 and retained byte-for-byte in
versions 113 and 114. The consumer binds the eight real compilation units, all 55
compiler dependencies, three separate historical provenance inputs, all 24
original successful commands and all 13 completed ELF/symbol checks. The original
build wrapper failed while comparing compiler and provenance inventories; that
failed record is retained unchanged, followed by its independent completed
verification. A boolean in a summary is not sufficient.

The portable source evidence under
`native/runtime-candidates/mobi047/provenance/les-w8p4h2` contains original build
records, complete raw streams, clang dependency files and source bytes. It
contains no runtime binaries or model weights. Source lineage is checked by
exact whole-file inverse and forward reconstruction of the two changed files;
the old ubatch128 verifier remains unchanged and retains its historical scope.
All ten native shared libraries and 43 model-file pins remain unchanged.

For this exact qualified package, the worker must be 1,243,472 bytes with SHA256
`deda9bfde8c17fc002f9b0b4b4174dd89d66bde8e8dfee1772faa38ec8ca922b`.
Its external runtime directory contains `lib/` with exactly 11 libraries,
`runtime-dependencies.json`, `VERIFICATION-RESULT.json`, and
`provenance/FAILED-BUILD-RESULT.json`. A new native build needs a separately
qualified complete evidence chain; renaming an old worker or changing the Java
pin does not satisfy this contract.

The native protocol prefix remains `hepta.mobi047.ubatch128.cache0.checkpoint0`.
The profile uses batch 512 / microbatch 128, context 8,192, bank 256, trained top-k 8,
decode window 8 and prompt cache 0 MiB. Lookahead prefetch depth 4 and horizon 2,
expert-ready and refresh are explicit; effective context depth 4 is required.
No draft model or CPU fallback is added. The 5 GiB startup and 1.5 GiB runtime
available-memory thresholds remain unchanged.

A successful host build does not measure phone memory savings or execute a model.
The Mobi worker and the model bundle are separate artifacts. Weights and visual
projectors are not bundled in the app.

## Explicit public VLM build and provenance

The default historical VLM verifier still validates every member of
`native/vlm-worker/SOURCE.json`, including the external d125 metadata. Its old
runtime-pin replay and exact historical receipts are unchanged. It fails when
that private input is absent.

Public builds select `public-source-build-v1` explicitly. The new
`native/vlm-worker/PUBLIC-BUILD-SOURCE.json` binds the historical source manifest
and preserves all 50 other exact input files. It classifies only the exact d125
metadata member as historical replay input. The original `build_android.py` runs
unchanged in a fresh isolated stage with this public manifest as its recipe.
It recompiles the C guard and C++ worker, runs all three existing host regressions,
and verifies the ten fixed SDK libraries, required APIs, ELF dependency closure,
RUNPATH and target-only SHA2 instructions. The public worker must retain the
same full artifact hash as the Java and original native pins.

The separate public runtime-policy check executes the original C test with an
explicitly declared stat-structure vector. It does not claim historical phone
metadata replay. All 17 policy cases and 12 actual filesystem IO cases must run
on a host whose real uid and gid are both 1000. The test stages unchanged
production files and derives one test-only temporary-directory string from the
original C fixture; the complete forward and reverse byte transformation is
recorded. No production guard is replaced or disabled.

Run that policy check from this exact candidate on the uid/gid 1000 host:

```sh
python3 -B tools/test_vlm_runtime_policy.py --out /absolute/new/vlm-policy
```

Transfer the resulting `RESULT.json` unchanged if the Android compiler is on a
separate host. The public build wrapper validates its complete source closure,
declared vector, actual IO case set, and qualification ceiling. On the compiler
host, using the same exact candidate source and cached pinned SDK:

```sh
python3 -B tools/build_vlm_worker.py \
  --provenance public-source-build-v1 \
  --runtime-policy-receipt /absolute/path/to/vlm-policy/RESULT.json \
  --ndk /absolute/path/to/verified-ndk-r28b \
  --sdk-libs /absolute/path/to/pinned-geniex-v0.12.0/lib \
  --output /absolute/new/public-vlm-native-build
```

The compiler profile remains bound to the existing qualified NDK r28b compiler
binary and its complete command/ABI contract. A different host compiler is not
accepted merely because its NDK version string is similar. A fresh build has new
absolute paths, elapsed time and raw receipt identities; the explicit public
validator checks those receipts against the fixed source, command, compiler,
SDK and worker identities and binds every result in `PUBLIC-BUILD-PROOF.json`.
It does not edit or reuse an old receipt as the fresh compiler result.

The unchanged historical profile is still the default. For public assembly,
set both values explicitly:

```sh
export LOCAL_VLM_BUILD_PROVENANCE=public-source-build-v1
export LOCAL_VLM_ANDROID_RUNTIME_DIR=/absolute/path/to/public-vlm-native-build
```

There is no missing-file fallback between profiles. A public proof grants no
phone authorization, performs no model inference and qualifies no ordinary app
or vendor OpenCL namespace. The original historical replay remains a separate
private qualification requirement.

The current production validator's acceptance and corruption controls can be
replayed against the actual native output:

```sh
python3 -B tools/test_public_vlm_provenance.py \
  --source /absolute/path/to/this/source \
  --runtime /absolute/path/to/public-vlm-native-build \
  --out /absolute/new/public-vlm-host-controls
```

A complete APK still requires every other pinned runtime package and fresh
Android compilation below. The existence of this profile alone is not a full
assembly result; retain the actual compiler and assembler receipts.

With all runtime packages present, the assembly interface is:

```sh
export HEPTA_SIGNING_KEY_PATH=/private/path/to/original/hepta-local-debug.jks
export HEPTA_REQUIRE_EXISTING_KEY=1
export GENIEX_ANDROID_ARCHIVE=/absolute/path/to/pinned-geniex-v0.12.0.tar.gz
export MOBIMIND_ANDROID_RUNTIME_DIR=/absolute/path/to/verified-mobimind-r4-runtime
export UI_VENUS_ANDROID_RUNTIME_DIR=/absolute/path/to/verified-ui-venus-app-native-build
export LOCAL_VLM_ANDROID_RUNTIME_DIR=/absolute/path/to/verified-current-frame-vlm-worker
export MOBI047_ANDROID_RUNTIME_DIR=/absolute/path/to/verified-mobi047-les-w8p4h2-runtime
export LOCAL_OCR_ANDROID_RUNTIME_DIR=/absolute/path/to/complete-pinned-ocr-runtime-package
python3 -B assemble_pocket4.py
```

Use the same build output and variant as compilation. Retain the installed
application's original signer for an update. A newly generated development key
cannot replace an installed app's signer. Signing keys remain outside the
repository.

The assembler checks current source and artifact identity, all runtime receipts
and library dependencies, manifest permissions, actual version, signature and
resource alignment. Its five native executable checks parse the actual ELF
structures: ELF64 little-endian DYN/AArch64, one exact Android linker64
interpreter, one terminated dynamic table with DF_1_PIE, and a nonzero entry in
a file-backed executable segment. Bounds and ELF64 address overflow are rejected.
These checks support the different GNU and LLVM readelf descriptions without
editing either tool's output or accepting an ordinary non-PIE shared object.
Readelf remains the independent dependency/diagnostic tool.

The UI-Venus source package also includes its exact 433-byte README required by
its unchanged DRAFT-MANIFEST. This public document is restored from the original
native source with its existing SHA; no historical receipt or source pin changes.
A compiled Java or DEX artifact alone is not full packaging.

## Device and application acceptance

The controller has no INTERNET permission and makes no external-model request.
Its default text profile is `lfm3-1.7b-qad-q4_0`; complete profile and asset
identities are defined by the current production model configuration.
Requested NPU/GPU selection must be verified from actual native execution and
must not silently fall back to CPU.

An authorized device qualification separately verifies the installed APK, model
and projector identities, ordinary app UID, actual accelerator execution,
task-bound tool requests and effects, fresh observation and cleanup, stop/restart,
offline behavior and sustained resource use. Successful signing starts none
of these operations.

Retained live-resource retirement may permit the original administrative
Clear/ACK recovery while preserving uncertainty about an old task's Recent
history. It is not a successful business result, a known full cleanup or blanket
authority to start the same app again. Simultaneous human main-screen use, flight
result completion and shopping SKU/quantity/total-price/order-preview flows
remain separate acceptance requirements.

