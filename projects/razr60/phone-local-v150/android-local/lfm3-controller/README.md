# Hepta public source checkpoints

The [current exact owner source snapshot](release-sources/current/README.md)
identifies actual **233 / 0.233.0-geniex013-mm2**. Its explicit source mapping and
existing build/sign/full-JAR qualification originals are version-bound.
This source publication does not evaluate phone installation, recovery or
business acceptance, and it does not reproduce a public APK.

Use the [assembly contract](release-sources/current/SOURCE-PUBLICATION.json)
and [branch boundary](release-sources/current/BRANCH-DIFFERENCES.md). The public
root source is not implicitly substituted for the owner overlay. The previous
published snapshot remains at its [immutable Git commit](https://github.com/TrillionniumFoundation/trillionnium-os/tree/f8b740274fba05fe8f4bad9aa94270ddd6828b39/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current). Historical
build results and instructions below retain their original subjects.

# Historical Hepta 0.226.0 checkpoint

The manifest declares **versionCode 226**, **versionName
0.226.0-geniex013-mm2**. This checkpoint contains the qualified 226 production
source and the unchanged GenieX 0.13 MM2 runtime configuration. The existing
phone-local-v150 directory name is historical.

**The complete HOST build and the public-source build have passed. Device
recovery and local-model business acceptance for 226 remain pending.**
This source update does not claim a successful phone recovery, flight query,
shopping action or note creation.

This is a public source projection. Of the qualified source's 1,510 files,
1,495 are included byte for byte. Four historical test/provenance inputs
remain private, and eleven Mobiinfer runtime binaries remain external.
[The source manifest](SOURCE-MANIFEST.json) records this boundary. This update
adds no model weights, signing material, screenshots or raw device records.

## What changed in 226

The recovery readers now handle additional retained Recent-task shapes,
including removed empty TaskFragment records and secondary HOME records,
when their complete, current ownership and display observations agree.
Current, retained, owned and detached recovery paths carry the same bounded
read context through history and physical-display checks. Recorded evidence
is reconstructed and compared before reuse; it does not create a live
observation or permission to act on someone else's task.

The new NotallyX note adapter recognizes the fixed 7.11.4 application
identity and checks a create, edit, save and reopen sequence with exact title
and body readback. Accessibility observations now preserve the framework's
showing-hint flag and raw text separately from an interpreted empty field.
Missing or false hint flags do not silently turn text into an empty value.
The Notally-specific HOST examples are authored from upstream layouts;
real NotallyX accessibility captures and save/reopen acceptance are pending.

These changes do not extend the 1,500 ms observation bound or the 12-second
recovery request budget. Existing package, UID, user, task, window, process,
clock and cleanup checks remain in the production paths. All 43 native
members and the dependency DEX remain unchanged.

The complete qualified HOST build passed 55 commands and 28 groups against
one production JAR. It compiled 377 Java files into 1,698 classes. Relative
to 225, 51 existing class files changed, three were added and 1,644 prior
class files remained byte-identical. See [QUALIFICATION-226.md](QUALIFICATION-226.md).
The original failed first build remains recorded; correcting four legacy
expected-refusal strings did not change the production JAR.

## Build this source

The current entrypoint is
[tools/build_public226.py](tools/build_public226.py). Follow
[PUBLIC-BUILD.md](PUBLIC-BUILD.md) for pinned dependencies and the command.

The public build has **actually passed** complete compilation, primary DEX
generation, resource/APK assembly and every declared runtime pin. Its JAR
and primary DEX match qualified 226 byte for byte. Its ten HOST commands did
not sign, install or contact a phone. The original public result is
[provenance/PUBLIC226-BUILD-RESULT.json](provenance/PUBLIC226-BUILD-RESULT.json).

The supported configuration remains **diagnostic**:
aapt2 --debug-mode, compile SDK 36, target SDK 35 and minimum SDK 30.
The public identity binds the actual public inputs and public builder.
It differs from the full qualified identity because the private historical
fixtures are absent, so the public unsigned APK is a separate artifact.

Older builders, assemblers and version-specific qualification documents
remain historical records. They are not the current 226 build command.
No release-mode or Android acceptance is inferred from public assembly.

## Device acceptance is separate

The preceding signed owner version 225 was installed with all 310 protected
file identities and hashes preserved. Its subsequent single normal App
CLEAN attempt failed with **PHYSICAL_HISTORY_CANDIDATE_IDENTITY**; cleanup
remained unknown and the original pending marker was retained. That
historical result is preserved in
[OWNER225-INSTALL-SUMMARY.json](provenance/OWNER225-INSTALL-SUMMARY.json) and
[QUALIFICATION-225.md](QUALIFICATION-225.md).

No 226 installation, recovery, ACK or business success is asserted by this
public source/build record. A later device result must identify its own
signed artifact and complete observations. HOST fixtures, a successful
builder exit, or a view on a virtual display are not business acceptance.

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
[BUILD226-DEPENDENCIES.json](rebuild-inputs/BUILD226-DEPENDENCIES.json).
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

All 3,868 existing project members remain present; no historical file is
deleted to synchronize this projection. Versioned prior results retain
their original subjects.
