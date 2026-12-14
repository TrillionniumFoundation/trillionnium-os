# Hepta 0.229.0: local models and scoped background control

This public source projection matches **versionCode 229**, **versionName
0.229.0-geniex013-mm2**, from the actual installed 229 build. The historical
phone-local-v150 directory name is unchanged.

**229 was installed, normal App recovery completed with acknowledgement and
controller release, and a separate normal UI import made the pinned LFM3
model available. These records do not establish local-model business
acceptance.** Flight queries, shopping results, saved/reopened notes and
all-app background operation require their own actual application evidence.

The ten-command public build has actually passed. The public artifact is unsigned and was not installed.
See [PUBLIC-BUILD.md](PUBLIC-BUILD.md) and
[QUALIFICATION-229.md](QUALIFICATION-229.md) for the separate build and device
evidence scopes.

## Exact source lineage

The source of truth is the complete 229 build manifest, SHA-256
5318ee0c5bae93096db0618f491693a90bf96e03cc22617c7a3b948e1460cdc0.
It contains 1,512 members and 378 production Java files. The public
projection includes 1,497 members byte for byte; four private historical
inputs and eleven external runtime binaries remain excluded.

This update starts from public commit
b117a4ff715b9e8ae2bd4b45a60f4deef6030e68. Compared with that published 226
source, the actual 229 source has 22 modifications, three additions and
one deletion. It includes the installed recovery/WM/proof-transport changes,
General application selection and warm-task handling, and the atomic model
publication JNI path. It removes PublicRetiredRecentShape.java, which is
not part of the actual 229 compilation.

These are the exact installed-source differences. Unapplied recovery,
transport or performance candidates from other preparation work are not
merged into this projection. Earlier versioned qualification documents
remain records about their original builds.

[The public source manifest](SOURCE-MANIFEST.json) contains the complete
member mapping, exclusion reasons and delivery identities.
[The actual build summary](provenance/ACTUAL229-BUILD-SUMMARY.json) records
the original build scope without reusing the older 226 qualification label.

## Recorded device progress

[DEVICE229-STATUS-SUMMARY.json](provenance/DEVICE229-STATUS-SUMMARY.json)
contains a restricted summary and hashes of the separately retained
original evidence. It excludes device serials, boot IDs, private paths,
process/file metadata and screenshots.

| Operation | Recorded result and limit |
|---|---|
| Signed 229 installation | Succeeded; full pre/post inventory content and metadata, models, settings and physical task observations were preserved. Installation itself was maintenance-only. |
| Normal App recovery | App cleanup receipt and new-idle acknowledgement verified, followed by normal owned-controller release. |
| Independent post-release observation | Two read-only waves, 54 phone reads; current idle/resource absence passed with zero model starts and zero physical-screen inputs. This is a dated observation, not perpetual admission to future work. |
| LFM3 normal UI import | The 1,049,615,680-byte pinned GGUF was present with its full hash, normal UI success and transaction-idle evidence; the import controller was normally released. |
| Inference and business acceptance | Not established by these recovery/import records. The import evidence records zero model starts and no content-correctness or business acceptance. |

The imported file is LFM3-1.7B-QAD-Q4_0.gguf, SHA-256
43a7d09a0e9cba91b63eb7052488b9564569bddfd65754d2e426465e572a7452.
Model weights are not included in Git. Import success does not prove model
selection, NPU/GPU execution, performance, tool correctness or a successful
app task.

Recovery does not rewrite the original failed business result as success.
The original business failure remains preserved, including its historical
cleanup-unknown status. The new normal App recovery and acknowledgement
have their own evidence.

## Build this source

Use [tools/build_public229.py](tools/build_public229.py), with the explicit
input configuration described in [PUBLIC-BUILD.md](PUBLIC-BUILD.md).
The public build recompiles all 378 Java sources, generates the primary
DEX, and assembles resources and the pinned runtime.

Its 1,710 class members and primary DEX match the actual 229 build.
All APK member contents match that build except the build-identity asset,
which truthfully binds this public projection and its builder. The public
build runs no private fixture suite, native recompilation, signing,
installation, phone operation or model inference.

The configuration remains diagnostic: aapt2 --debug-mode, compile SDK 36,
target SDK 35 and minimum SDK 30. The current 229 entrypoint has no release
mode option. Older assemblers and builders are historical, not alternate
current build commands.

## Runtime and background scope

The Android package has no INTERNET permission. Local LLM weights and
projectors are separate assets. Pinned small OCR models are packaged for
the existing local OCR path. Model format, backend, context and tool
constraints follow the production source and runtime pins.

Background operation remains scoped to an Android user, package, task,
window and owned virtual display. A virtual display separates presentation
surfaces; it does not itself isolate audio focus, sensors or simultaneous
physical-screen activity. Current observation, ownership, lifecycle and
cleanup checks remain required. All-app compatibility and coexistence
with active foreground use need separate device evidence.

## External dependencies and notices

[BUILD229-DEPENDENCIES.json](rebuild-inputs/BUILD229-DEPENDENCIES.json)
locks the tools, compiler JARs and 55 external runtime entries. These
include 44 native members: the prior 43 retain their exact pins and
libhepta_model_import.so adds the installed atomic publication path.
Its C source is published at
[native/model-import-publication.c](native/model-import-publication.c).

The builder accepts an authorized runtime directory or runtime APK and
verifies each member. It does not download dependencies or read signing
credentials. No model, APK, new native binary, keystore or raw device
record is added by this update.

The eleven external Mobiinfer 0.4.8 binaries retain their source lineage
and pins in
[integration-pins.json](native/runtime-candidates/mobi048/integration-pins.json).
The recorded upstream is
[IPADS-SAI/Mobiinfer-Android](https://github.com/IPADS-SAI/Mobiinfer-Android),
commit a48fdd02e25ef9502e61c5b77e1da8f2febbded9. The eight existing notice
files under [assets/mobi048-notices](assets/mobi048-notices) are unchanged.

A source-repository license does not establish redistribution rights for
every separately obtained SDK or binary. This projection preserves that
boundary and provides no new redistribution authorization. Supply lawful
external inputs and retain their applicable terms.
