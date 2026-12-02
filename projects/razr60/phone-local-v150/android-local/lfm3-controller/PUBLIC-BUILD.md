# Build the independent local controller

The current manifest declares versionCode **107**, versionName **0.107.0**.
This is an independently identified public source review. Compilation, runtime
assembly, signing, device acceptance and application completion have separate
evidence requirements.

## Source and publication boundary

`SOURCE-MANIFEST.json` lists the exact published members and current production
inputs. Program files match the frozen 0.107 source. The README and this build
guide are public delivery documentation. Two historical device inputs remain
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
they do not contain the binary model or runtime payloads. The new Mobi memory128
build record and source derivation also retain their actual bytes. Their absolute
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
claimed for this public 0.107 source.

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
0.103 or private 0.107 sources also remain bound to those exact subjects.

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
`tools/verify_mobi047_ubatch128_runtime.py`. It binds the complete new native
worker, its actual eight translation units, source derivation, generated files,
raw build-log identities and all ten unchanged shared libraries. The new protocol
prefix is `hepta.mobi047.ubatch128.cache0.checkpoint0`; historical prefill512
receipts retain their original meaning. The profile uses batch 512 / microbatch
128, context 8,192, bank 256, top-k 8, decode window 8 and prompt cache 0 MiB.
The 5 GiB startup and 1.5 GiB runtime available-memory thresholds are unchanged.

A successful host build does not measure phone memory savings or execute a model.
The Mobi worker and the model bundle are separate artifacts. Weights and visual
projectors are not bundled in the app.

## Current full public assembly blocker

The unchanged `tools/verify_vlm_runtime.py.load_pins` validates every member of
`native/vlm-worker/SOURCE.json`. That exact historical source manifest includes
the omitted d125 device metadata. The normal assembler invokes this verifier.
Consequently the public tree **cannot currently satisfy full APK assembly**,
even when the native runtime binaries are available. The historical runtime-pin
report is separately external and its original replay remains blocked.

Resolving this dependency requires a separately reviewed public source/provenance
mode and fresh actual build receipts. A public regression can use explicitly
synthetic input under a new identity, but it cannot replace the old phone
fixture under its original name or SHA. None of the existing verifier checks is
disabled in this delivery.

For maintainers who have the complete legitimate inputs, the existing assembly
interface is:

```sh
export HEPTA_SIGNING_KEY_PATH=/private/path/to/original/hepta-local-debug.jks
export HEPTA_REQUIRE_EXISTING_KEY=1
export GENIEX_ANDROID_ARCHIVE=/absolute/path/to/pinned-geniex-v0.12.0.tar.gz
export MOBIMIND_ANDROID_RUNTIME_DIR=/absolute/path/to/verified-mobimind-r4-runtime
export UI_VENUS_ANDROID_RUNTIME_DIR=/absolute/path/to/verified-ui-venus-app-native-build
export LOCAL_VLM_ANDROID_RUNTIME_DIR=/absolute/path/to/verified-current-frame-vlm-worker
export MOBI047_ANDROID_RUNTIME_DIR=/absolute/path/to/verified-mobi047-ubatch128-runtime
export LOCAL_OCR_ANDROID_RUNTIME_DIR=/absolute/path/to/complete-pinned-ocr-runtime-package
python3 -B assemble_pocket4.py
```

Use the same build output and variant as compilation. Retain the installed
application's original signer for an update. A newly generated development key
cannot replace an installed app's signer. Signing keys remain outside the
repository.

The assembler checks current source and artifact identity, all runtime receipts
and library dependencies, manifest permissions, actual version, signature and
resource alignment. A compiled Java or DEX artifact alone is not full packaging.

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

