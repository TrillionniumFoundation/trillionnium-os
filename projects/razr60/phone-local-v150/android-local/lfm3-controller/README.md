# Hepta 0.225.0: local models and scoped background control

The manifest declares **versionCode 225**, **versionName
0.225.0-geniex013-mm2**. This checkpoint contains the qualified 225 production
source and the GenieX 0.13 MM2 runtime configuration. The existing
phone-local-v150 directory name is historical.

The separately signed owner artifact has been installed successfully.
**Normal recovery and local-model business acceptance remain incomplete.**
The installation result does not establish a successful recovery, flight
query, shopping action or note creation.

This is a public source projection. Of the qualified source's 1,508 files,
1,493 are included byte for byte. Four historical test/provenance inputs
remain private, and eleven Mobiinfer runtime binaries remain external.
[The source manifest](SOURCE-MANIFEST.json) records that boundary. This update
adds no model weights, signing key, signing password, screenshots or raw
device records.

## What changed in 225

Relative to qualified 224, the only production changes are
PublicProfileRecoveryMain.java and the manifest version. The checker now
constructs its existing live-evidence JSON immediately after the validated
live snapshot, then uses that same object in its result. This moves existing
evidence construction earlier; it does not extend the 1,500 ms observation
bound or the 12-second request budget, add a retry, or relax ownership,
freshness, process or cleanup checks.

The complete JAR comparison changed two class files in the Main family;
the other 1,693 classes were byte-identical to 224. All 43 native members
and the dependency DEX stayed unchanged. The full qualified HOST build
passed 47 commands and 21 groups against one complete JAR. These are
separate from the public-source build below and do not establish a device
timing fix. See [QUALIFICATION-225.md](QUALIFICATION-225.md).
The previous census and recovery-feedback changes remain described in
[QUALIFICATION-224.md](QUALIFICATION-224.md).

## Build this source

The current entrypoint is
[tools/build_public225.py](tools/build_public225.py). Follow
[PUBLIC-BUILD.md](PUBLIC-BUILD.md) for pinned dependencies and the command.

The public build has **actually passed** complete compilation of 375 Java
sources, generation of 1,695 class files and the primary DEX, resource/APK
assembly, and all declared runtime pins. Every class member and the primary
DEX match qualified 225. Its ten HOST commands did not sign, install or
contact a phone. The original public result is
[provenance/PUBLIC225-BUILD-RESULT.json](provenance/PUBLIC225-BUILD-RESULT.json).

The supported configuration remains **diagnostic**:
aapt2 --debug-mode, compile SDK 36, target SDK 35 and minimum SDK 30.
The public identity binds the actual public inputs and new public builder;
it differs from the full qualified identity because the private historical
fixtures are absent. The public unsigned APK is therefore a separate artifact.

The retained build_mac.py, assemblers, version-224 builder and older
qualification documents describe their original workflows and source
versions. They are not the current 225 build command. No release-mode or
Android device acceptance is inferred from public diagnostic assembly.

## Owner installation is a separate result

A separately signed version-225 owner artifact was installed in one update,
preserving all 310 protected file identities and hashes, including the five
existing model files. That transaction performed zero UI inputs, model runs
or business operations. After installation, one normal App CLEAN attempt
completed and was rejected with **PHYSICAL_HISTORY_CANDIDATE_IDENTITY**.
Its terminal state was FAILED_PROCESS_COMPLETE; cleanup remained unknown,
the lease was not retired, and the original pending marker was retained.
The 45-second quiet interval issued zero phone commands. No ACK or business
operation followed. The preceding version-224 recovery failure remains
recorded as **RETIRED_ORIGINAL_READ_DEADLINE**.

[The sanitized 225 installation summary](provenance/OWNER225-INSTALL-SUMMARY.json)
contains no device IDs, private paths or raw screenshots. It is not an
installation claim for the unsigned public APK. The earlier
[224 summary](provenance/OWNER224-INSTALL-SUMMARY.json) retains its original
subject and failure state.

## Runtime and model scope

The Android package has no INTERNET permission. Local LLM weights and
projectors are separate user-provided assets. The APK contains pinned small
OCR models for its local OCR path. Backend selection, model formats,
context limits and tool grammar follow the production source and runtime
pins; not every model is supported on every backend.

Background operations retain explicit Android-user, package, task, window
and virtual-display ownership. A virtual display separates presentation
surfaces; it does not itself isolate audio focus, sensors or a user's
simultaneous foreground activity. All-app compatibility, sustained inference
performance and coexistence with active physical-screen use need separate
device evidence. A blocked or cleanup-unknown task stays recorded as such.

## External runtime and notices

The builder accepts a separately supplied runtime directory or an authorized
runtime APK and checks every required member against
[BUILD225-DEPENDENCIES.json](rebuild-inputs/BUILD225-DEPENDENCIES.json).
It performs no download or signing operation.

The eleven external Mobiinfer 0.4.8 files retain exact pins and lineage in
[integration-pins.json](native/runtime-candidates/mobi048/integration-pins.json).
The recorded upstream is
[IPADS-SAI/Mobiinfer-Android](https://github.com/IPADS-SAI/Mobiinfer-Android),
commit a48fdd02e25ef9502e61c5b77e1da8f2febbded9. All eight files under
[assets/mobi048-notices](assets/mobi048-notices) remain unchanged and are
packaged by the builder.

A source-repository license does not establish redistribution rights for
every separately obtained SDK or binary. This update does not establish an
exact public repackaging recipe or redistribution rights for those eleven
binaries. Supply authorized inputs and retain their upstream and vendor
terms. Those binaries are not force-added to Git.

Existing repository history, unrelated source and older qualification
records remain available. The current source map and public build result
describe 225; older version-specific results retain their original subjects.
