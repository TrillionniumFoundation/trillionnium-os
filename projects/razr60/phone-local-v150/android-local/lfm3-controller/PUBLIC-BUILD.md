# Build and verification boundary for the 083 public source

The reference source commit is
`936a1c585367dc6c35429fc74b4db03744144a5a`. Its original 176-check host run
and separate Android SDK build passed. Those results qualify the complete
reference tree and its actual inputs; no command below is a statement that it
was executed for the curated public successor.

The production source declares Android version 83. See
[PUBLIC-SOURCE-83.md](PUBLIC-SOURCE-83.md) for the changes and
`PUBLIC-SOURCE-EXCLUSIONS.json` for the final omitted categories. The public
tree omits private native build receipts and device evidence that remain
required by their unchanged original consumers.

## Source inventory and tests

`SOURCE-MANIFEST.json` identifies the files included in the public subtree. The existing source verifier checks that inventory:

```sh
python3 -B tools/verify_source.py
```

The canonical host runners are retained for source review. They require exact
historical inputs and build provenance that the public subset does not
redistribute. A missing input is a real limitation, not permission to delete an
assertion, relax a source pin or create a success receipt. Do not treat the
private 176-check result as a promise that this public subset can reproduce all
176 checks.

The historical `tools/run_public_source_checks.py` entry point and its v80
result refer to the original three public synthetic regressions. Their old
115-case result is not 083 qualification. Any new public subset result must
name the actual source and the checks it ran; it cannot replace the canonical
result. No 083 public-subset execution result is claimed by this publication.

Host Java checks use a non-root POSIX environment, Python 3.10+, JDK 17 and the
exact `org.json:json:20240303` dependency. The JAR identity retained by the
existing runners is 78,332 bytes and SHA-256
`3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed`.
Obtain dependencies from their normal upstream distributions; the JAR is not
added to this public delivery.

## Android compilation

The retained native ABI is GenieX 0.12.0. Its SDK commit, llama commit, archive
and library members are declared by `native/geniex-runtime-pins.json`.
`build_mac.py` retains the original platform, build-tools, JDK and NDK checks.
The inherited build flow uses Android platform 34, build-tools 34.0.0, JDK 17
and NDK r28b revision 28.1.13356709. A directory name does not establish the
installed toolchain revision.

When the original checked dependencies are available, the source build entry
is:

```sh
export JAVA_HOME=/absolute/path/to/jdk-17
export ANDROID_SDK_ROOT=/absolute/path/to/android-sdk
export ANDROID_NDK_ROOT=/absolute/path/to/verified-ndk-r28b
export GENIEX_ANDROID_LIB_DIR=/absolute/path/to/geniex-v0.12.0/lib
export HEPTA_BUILD_OUT=/absolute/new/android-build
python3 -B build_mac.py
```

The same-commit SDK result records 238 production Java sources, two compile-only
headers and all 572 production inputs in the complete fixed reference tree. It
is not a build receipt for the smaller public tree. Source curation does not
sign or install an APK.

## Native packaging and APK assembly

The assembler retains the original independently verified worker groups:

| Variable | Required runtime group |
| --- | --- |
| `GENIEX_ANDROID_LIB_DIR` | Exact pinned GenieX library set |
| `MOBIMIND_ANDROID_RUNTIME_DIR` | Separate MNN worker and runtime |
| `UI_VENUS_ANDROID_RUNTIME_DIR` | UI-Venus worker and original receipt |
| `LOCAL_VLM_ANDROID_RUNTIME_DIR` | VLM worker and original receipt |
| `MOBI047_ANDROID_RUNTIME_DIR` | Mobi worker, libraries and original receipt |

The publication includes admitted native source and public upstream identities,
not the runtime binaries, model weights, signing keys or substitutes for
excluded machine-bound build receipts. Some current packaging pins are omitted
under the same curation boundary as the 080 source. The unchanged verifiers
remain able to reject missing or mismatched originals.

Do not describe `assemble_pocket4.py` as a complete public signed-APK recipe.
A same-signer upgrade requires the actual original signer and all required
build/runtime inputs. A newly generated development key does not preserve an
installed app's identity. This delivery does not distribute signing material
or perform an upgrade.

## Phone acceptance

Actual GPU/NPU use, available memory, thermal behavior, virtual-display
isolation, Stop, cleanup and completed business actions need separate device
acceptance against the installed APK, model and runtime. A work-profile app
has separate data from its personal-profile copy. Source support for a managed
target does not establish that the current saved selection uses that target.

The controller has no INTERNET permission and uses local model workers;
external target apps may still need their own network connections. The broker
requires its original Android privileges and lifecycle checks. Historical
phone outcomes remain attached to their original versions and tasks.
