# Build and verify the v80 public source increment

The Android manifest declares versionCode **80** and versionName
**0.80.0-local-agent-fixes**. Read [PUBLIC-SOURCE-80.md](PUBLIC-SOURCE-80.md)
for the included changes and [PUBLIC-SOURCE-EXCLUSIONS.json](PUBLIC-SOURCE-EXCLUSIONS.json)
for the omitted input categories. This public tree does not contain every
private native build receipt required by the unchanged packaging verifiers.
It therefore does not claim a fully reproducible signed APK from public inputs.

## Public source and selected host regressions

Use Python 3.10+, a non-root POSIX account, JDK 17 and the original
`org.json:json:20240303` JAR. Its complete identity is 78,332 bytes and SHA-256
`3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed`.
The output directory must be new and outside the controller source tree.

```sh
python3 -B tools/verify_source.py
python3 -B tools/run_public_source_checks.py \
  --out /absolute/new/public-host-checks \
  --java-home /absolute/path/to/jdk-17 \
  --json-jar /absolute/path/to/json-20240303.jar
```

The three selected suites use their unchanged test runners and production
classes. They cover Ctrip form-history serialization, Mobi offline bundle
import and bounded Xiaomi detail scrolling. Android fixtures and the Xiaomi
PNG are explicitly synthetic. No phone, model execution, network model
endpoint or real shopping/flight/Notes task is involved.

The canonical `tools/run_host_checks.py` is retained without bypasses. It
requires additional exact historical captures, tokenizer outputs and native
build provenance. Those private inputs are not supplied in this increment.
A selected-suite success is not a full canonical result. Missing originals
must not be replaced with invented or sanitized success receipts.

## Android compilation inputs

The retained `build_mac.py` supports macOS and Linux. The current native ABI is
GenieX **0.12.0**, not the older versions described in historical documentation.
Its exact SDK commit, llama commit, public archive and library members are
declared in `native/geniex-runtime-pins.json`. The build requires JDK 17,
Android platform 34, build-tools 34.0.0 and the checked NDK r28b revision
**28.1.13356709**. An SDK cache directory's name is not its installed revision.

When all original build inputs are available, the retained invocation is:

```sh
export JAVA_HOME=/absolute/path/to/jdk-17
export ANDROID_SDK_ROOT=/absolute/path/to/android-sdk
export ANDROID_NDK_ROOT=/absolute/path/to/verified-ndk-r28b
export GENIEX_ANDROID_LIB_DIR=/absolute/path/to/geniex-v0.12.0/lib
export HEPTA_BUILD_OUT=/absolute/new/android-build
python3 -B build_mac.py
```

The optional `tools/fetch_pinned_runtime.py --destination /absolute/new/geniex-runtime`
fetches the fixed public SDK archive on the build host. It checks archive and
member identities before bounded extraction. Preserve that complete archive
for assembly, or set `GENIEX_ANDROID_ARCHIVE` to its original verified bytes.
It does not fetch model weights and does not run on the phone.

## Assembly inputs and excluded dependencies

The assembler requires independently verified runtime groups, including:

| Environment variable | Required group |
| --- | --- |
| `GENIEX_ANDROID_LIB_DIR` | The exact GenieX 0.12 library set |
| `MOBIMIND_ANDROID_RUNTIME_DIR` | The separate pinned MNN worker/runtime |
| `UI_VENUS_ANDROID_RUNTIME_DIR` | The compiled UI-Venus App worker and original receipt |
| `LOCAL_VLM_ANDROID_RUNTIME_DIR` | The current-frame VLM worker and original receipt |
| `MOBI047_ANDROID_RUNTIME_DIR` | The Mobi 0.4.7 worker, libraries and original receipt |

The source contains workers, official headers, upstream identifiers and
packaging verifier logic. It does not include their compiled binary payloads,
signing keys, model weights or a public replacement for omitted machine-bound
compiler evidence. Current Mobi packaging pins and some historical native
receipts are intentionally omitted. The original verifiers will reject
missing, stale or mismatched input; this public increment does not weaken them.
Rebuilding a worker with different bytes requires a separately reviewed
candidate with new pins and fresh qualification.

For an authorized same-signer upgrade, the retained assembly command uses the
original private signing key:

```sh
export HEPTA_SIGNING_KEY_PATH=/private/path/to/original/signing-key.jks
export HEPTA_REQUIRE_EXISTING_KEY=1
python3 -B assemble_pocket4.py
```

That command is conditional on all original build and runtime inputs above.
It must not be interpreted as a complete public-build recipe. A newly generated
development key cannot replace an installed app's signer. Build scripts do not
install an APK, choose a model or start a phone task.

## Separate device acceptance

Source checks and compilation cannot prove App UID GPU/NPU execution, vendor
linker access, sustained memory or thermal behavior, virtual-display isolation,
Stop, cleanup, reboot recovery or completed business operations. Those checks
must bind the actual installed APK, signer, model and runtime to a fresh
authorized device session. Historical public receipts apply only to their own
original subjects. The controller has no INTERNET permission; target apps can
still use their own networks, and the background broker requires its own
Android privileges. See `ACTION-EXECUTION-CONTRACT.md` for the underlying
ownership and completion boundaries.
