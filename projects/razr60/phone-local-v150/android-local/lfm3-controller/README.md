# Hepta 0.224.0: local models and scoped background control

The manifest declares **versionCode 224**, **versionName
0.224.0-geniex013-mm2**. This update brings all **375 production Java sources**
and Android resources to the qualified 224 source, with the GenieX 0.13 MM2
runtime configuration. The existing `phone-local-v150` directory name is
historical.

This is a public source projection. Of the qualified source's 1,508 files,
1,493 are included byte for byte. Four historical test/provenance inputs remain
private, and eleven Mobiinfer runtime binaries remain external.
[The source manifest](SOURCE-MANIFEST.json) identifies that boundary.
No model weights, owner signing key, signing password, screenshots or newly
captured device records are added by this update.

## What changed in 224

Application changes from the complete 223 baseline are limited to four Java
files and the manifest version:

- The public-profile recovery checker uses the existing bounded
  `ProfileRecoveryProcesses.captureBusiness` census. It closes over newly
  observed processes while retaining the original deadline, two-sample
  comparison, process identity and unsafe-process rejection. The prior
  generic capture could reject recovery when short-lived processes appeared
  between census reads.
- Recovery feedback preserves the completed failure message through the UI
  callback and makes it available to accessibility. A bounded error code is
  appended only from a complete failure record that matches the original
  recovery request. Existing action, ownership and cleanup checks remain.

The qualified full-JAR comparison changed eleven class files in those four
families; the other 1,684 were byte-identical to 223. No native runtime or
dependency DEX changed. New HOST groups passed 38 cases / 99 assertions and
17 cases / 93 assertions. [QUALIFICATION-224.md](QUALIFICATION-224.md) states
their scope. These HOST results do not establish that a device recovery,
flight query, shopping action or note creation has completed.

## Build this source

The current entrypoint is
[tools/build_public224.py](tools/build_public224.py). Follow
[PUBLIC-BUILD.md](PUBLIC-BUILD.md) for dependencies and the exact command.

The public build has **actually passed** complete compilation of 375 Java
sources, generation of 1,695 class files and the primary DEX, resource/APK
assembly, and all declared runtime pins. All class members and the primary
DEX match qualified 224. Its ten HOST commands did not sign, install or
contact a phone. The exact public result is
[provenance/PUBLIC224-BUILD-RESULT.json](provenance/PUBLIC224-BUILD-RESULT.json).

The supported configuration remains **diagnostic**:
`aapt2 --debug-mode`, compile SDK 36, target SDK 35 and minimum SDK 30.
The public identity binds the actual public inputs and new public builder;
it differs from the owner's full qualified identity because the private
historical fixtures are absent. The whole unsigned public APK is consequently
a separate artifact.

The retained `build_mac.py`, assemblers and old qualification documents
describe historical workflows; they are not the 224 build command.
No release-mode or Android device acceptance is inferred from public
diagnostic assembly.

## Owner installation is a separate result

A separately signed owner artifact of version 224 was installed successfully
in one update, preserving 306 existing file identities and hashes. That
transaction performed no UI input, model run or business operation. Normal App recovery was tested and failed with
**RETIRED_ORIGINAL_READ_DEADLINE**. It remains pending, with zero ACK or
business operations; local-model business acceptance is incomplete.
[The sanitized installation summary](provenance/OWNER224-INSTALL-SUMMARY.json)
contains no device IDs, private paths or raw screenshots. It is not an
installation claim for the unsigned public APK.

## Runtime and model scope

The Android package has no `INTERNET` permission. Local LLM weights and
projectors are separate user-provided assets. The APK contains the pinned
small OCR models used by its local OCR path. Backend selection, model formats,
context limits and tool grammar follow the current production source and
runtime pins; not every model is supported on every backend.

Background operations retain explicit Android-user, package, task, window
and virtual-display ownership. A virtual display separates presentation
surfaces; it does not itself isolate audio focus, sensors or a user's
simultaneous foreground activity. All-app compatibility, sustained inference
performance and coexistence with active physical-screen use need their own
device evidence. A blocked or cleanup-unknown task stays recorded as such.

## External runtime and notices

The builder accepts a separately supplied runtime directory or an authorized
runtime APK and checks every required member against
[BUILD224-DEPENDENCIES.json](rebuild-inputs/BUILD224-DEPENDENCIES.json).
It performs no download or signing operation.

The eleven external Mobiinfer 0.4.8 files retain exact pins and lineage in
[integration-pins.json](native/runtime-candidates/mobi048/integration-pins.json).
The recorded upstream is
[IPADS-SAI/Mobiinfer-Android](https://github.com/IPADS-SAI/Mobiinfer-Android),
commit `a48fdd02e25ef9502e61c5b77e1da8f2febbded9`. All eight files under
[assets/mobi048-notices](assets/mobi048-notices) are retained unchanged and
packaged by the builder.

A source-repository license does not establish redistribution rights for
every separately obtained SDK or binary. This change does not establish an
exact public repackaging recipe or redistribution rights for those eleven
binary files. Supply authorized inputs and retain their applicable upstream
and vendor terms. Those binaries are not force-added to Git.

Existing repository history, unrelated source and older qualification
records remain available. The new public source map and public build result
describe 224; old version-specific results retain their original subjects.
