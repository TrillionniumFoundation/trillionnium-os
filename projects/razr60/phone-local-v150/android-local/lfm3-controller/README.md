# Hepta 0.231.0: Framework dump waits under the original deadline

This public source projection matches **versionCode 231**, **versionName
0.231.0-geniex013-mm2**, from the actual complete 231 build. The historical
phone-local-v150 directory name is unchanged.

**Actual 231 installation passed.** The previously signed APK was
installed once; the original install command exited with code 0, and the
installed version and APK hash were verified.
[INSTALL231-STATUS-SUMMARY.json](provenance/INSTALL231-STATUS-SUMMARY.json)
records this installation and preservation checkpoint. The comparison
covered 37,083 inventory entries, content and nine metadata fields. It
found no membership, content or metadata changes; all six GGUF models,
settings and General state were preserved. Physical-observation deltas
were also empty.

**The General journal remains pending. Normal idle and General recovery
are not complete, business acceptance is unverified, and Android runtime
behavior of the new bounded framework dump path has not been verified.**
This installation checkpoint includes no later recovery or business
outcome.

The not-installed statements in the original build, signing and
qualification records, including
[RELEASE231-STATUS-SUMMARY.json](provenance/RELEASE231-STATUS-SUMMARY.json),
describe their earlier signed-artifact checkpoint. Those records remain
unchanged; SOURCE-MANIFEST.json also retains its original release and
build checkpoint fields while its delivery metadata includes this update.
The independently rebuilt public APK remains unsigned and uninstalled.

The earlier host build work establishes complete Java/DEX/resource
compilation, exact class identity and preservation of the original runtime
payload. The ten-command public rebuild also passed. The installation
record adds no Android timing, dump-output, cancellation, cleanup or
business-goal acceptance claim.

[PUBLIC-BUILD.md](PUBLIC-BUILD.md) documents the explicit-input public
build. [QUALIFICATION-231.md](QUALIFICATION-231.md) records its exact
source, class and payload evidence. Historical qualifications and device
outcomes remain in [QUALIFICATION-230.md](QUALIFICATION-230.md).

## Source changes

The complete 231 source manifest has 1,514 members and 380 production
Java files. Its SHA-256 is
42cf4e5bff123216d7aaacb5d22fba1efd1a1d265f929f6b0f943d91aa6c93c5.
The public projection retains 1,499 members byte for byte, with the same
fifteen exclusions: four private historical inputs and eleven externally
obtained Mobiinfer binaries.

This update starts from public commit
cf008e056c2471f738ebacb8baf54051d1e6fa29. It changes only profileRecents
and profileActivities in BackgroundTaskOrganizer and the private WM
dump method in PublicRetiredForeignReader, adds BoundedFrameworkDump,
and updates the Android version metadata. There are no production
source deletions.

The fixed read-only IBinder.dump calls move to one daemon writer.
The caller owns a nonblocking read end, keeps the earliest observed
absolute deadline, and requires EOF plus actual writer termination
before accepting success. Existing output limits, strict UTF-8
decoding, fixed arguments, error codes and surrounding identity checks
remain in place.

After the writer starts, only that worker closes its writer descriptor.
A failed caller can close its own read end and return while the daemon
continues. A single active-read slot remains occupied until caller
cleanup and actual worker termination; later completion cannot turn
an already selected failure into success. Service lookup and other
framework reads remain outside this patch.

[ACTUAL231-SOURCE-MANIFEST.json](rebuild-inputs/ACTUAL231-SOURCE-MANIFEST.json)
records the exact complete source boundary.
[EXTERNAL-INPUTS231.json](rebuild-inputs/EXTERNAL-INPUTS231.json) retains
the same exclusion pins.
[ACTUAL231-BUILD-SUMMARY.json](provenance/ACTUAL231-BUILD-SUMMARY.json)
records the original complete build.
[HOST231-QUALIFICATION-SUMMARY.json](provenance/HOST231-QUALIFICATION-SUMMARY.json)
records the normal candidate compilation's eight matching class members,
1,710 unchanged baseline classes, the unchanged 51 previously qualified
members, and preservation of all 55 declared runtime payload members.
No historical suite is relabeled as a newly executed 231 test.

## Historical 229/230 device checkpoint

[RELEASE230-STATUS-SUMMARY.json](provenance/RELEASE230-STATUS-SUMMARY.json)
contains the historical checkpoint summary and hashes of retained original
evidence. It omits device IDs, private paths, process/file metadata, raw
screenshots and model contents.

| Stage | Recorded outcome |
|---|---|
| Earlier 229 normal App recovery | Completed with an App cleanup receipt, new-idle acknowledgement, normal controller release and a separate two-wave read-only observation. |
| LFM3 import and settings on 229 | Normal App import and settings were completed; the selected configuration was LFM3/NPU with context 8192 and four threads. |
| 229 local NPU cold check | The response was “42”; runtime routing reported HTP0. Independent hardware execution was not verified. |
| 229 automatic App selection | One local LFM3 HTP0 selector request chose Calculator from 18 candidates. The selector worker completed with its own model-cleanup evidence. |
| Calculator business execution on 229 | First broker create failed with early EOF. There were zero App observations, tool actions and App-model rounds; App cleanup remained unknown. |
| Subsequent General recovery on 229 | Failed with RECOVERY_BROKER_OR_CREATOR_STILL_VISIBLE. No resource-absence or journal-retirement success is claimed. |
| 230 | Complete Java/DEX/resource build and one separate signing completed. Phone installation, runtime recovery and all business acceptance remain untested. |

The earlier successful recovery of the old pending task and the later
failed General recovery are separate transactions. Historical failed
results remain failed; no diagnostic change rewrites them.

LFM3-1.7B-QAD-Q4_0.gguf is an external 1,049,615,680-byte model with SHA-256
43a7d09a0e9cba91b63eb7052488b9564569bddfd65754d2e426465e572a7452.
Weights are not included in Git. A cold response or successful selector
does not establish a flight result, shopping price, saved/reopened note,
calculator answer inside the App, or all-app background compatibility.

## Build the public projection

Use [tools/build_public231.py](tools/build_public231.py) with the declared
external inputs in [PUBLIC-BUILD.md](PUBLIC-BUILD.md). The successful
public build recompiles all 380 Java files and generates the primary
DEX. All 1,716 class members and the primary DEX match actual 231 byte
for byte. All 68 APK member names and member contents match actual 231
except the build-identity asset, which truthfully records this public
projection and its builder.

The configuration remains diagnostic: aapt2 --debug-mode, compile SDK 36,
target SDK 35 and minimum SDK 30. The current entrypoint has no release
mode or signing option. Historical versioned builders and qualification
documents remain records of their original inputs.

The public build runs no private fixture suite, native recompilation,
signing, installation, model inference or phone operation. Its unsigned
output and the separately signed actual 231 package are distinct artifacts.

## Runtime and background scope

The Android package has no INTERNET permission. Models and projectors are
separate assets; the existing small OCR assets are part of the pinned
runtime. [BUILD231-DEPENDENCIES.json](rebuild-inputs/BUILD231-DEPENDENCIES.json)
locks five tool entry files, eight compiler JARs and 55 runtime entries,
including the same 44 native libraries and dependency DEX as actual 230.

Scoped background operation still requires current user, package, task,
window, owned-display and lifecycle checks. Display isolation does not
itself isolate audio focus or sensors, or prove coexistence with active
foreground use. All-app operation and full business goals remain unproven.

## External dependencies and notices

The builder accepts an authorized runtime directory or runtime APK and
checks every declared member. It neither downloads inputs nor reads
signing credentials. This update adds no model, APK, runtime library,
keystore or raw device record.

The eleven external Mobiinfer 0.4.8 binaries retain their recorded pins in
[integration-pins.json](native/runtime-candidates/mobi048/integration-pins.json).
The recorded upstream is
[IPADS-SAI/Mobiinfer-Android](https://github.com/IPADS-SAI/Mobiinfer-Android),
commit a48fdd02e25ef9502e61c5b77e1da8f2febbded9. The eight notice files in
[assets/mobi048-notices](assets/mobi048-notices) are unchanged.
[native/model-import-publication.c](native/model-import-publication.c)
remains the published source for the existing atomic-import JNI member.

A source-repository license does not establish redistribution rights for
every separately obtained SDK or binary. The dependency manifests provide
pins and provenance, not a new redistribution authorization. Supply lawful
external inputs and retain the applicable upstream and vendor terms.
