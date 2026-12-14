# Hepta 0.230.0: General text contract and broker diagnostics

This public source projection matches **versionCode 230**, **versionName
0.230.0-geniex013-mm2**, from the actual complete 230 build. The historical
phone-local-v150 directory name is unchanged.

**230 has been built and signed, but has not been installed or tested on the
phone at this review checkpoint. No 230 business task has passed.**
The 229 device record includes a successful local NPU cold response of
“42” and correct Calculator selection from 18 offered applications. The
subsequent Calculator business run failed during its first broker create
exchange, before any App observation, action or App-model round. Its
separate General recovery also failed. Selecting an App is not completion
of the task inside that App.

The ten-command public build has actually passed. This public artifact is unsigned and was not
installed. [PUBLIC-BUILD.md](PUBLIC-BUILD.md) documents the reproducible
public build; [QUALIFICATION-230.md](QUALIFICATION-230.md) separates the
build, prior HOST qualifications and actual device outcomes.

## Source changes

The complete 230 source manifest has 1,513 members and 379 production Java
files. Its SHA-256 is
7a719647e54279bfa75e598aefb48015392deedbd587df65128b2a22c031ae0f.
The public projection retains 1,498 members byte for byte and the existing
fifteen exclusions: four private historical fixture/provenance files and
eleven externally obtained Mobiinfer binaries.

This update starts from public commit
5dda7ebc14d08d3e0042086416e8a74a9ff84301. Relative to its published 229
production source, it modifies six Java files and the Android manifest,
and adds GeneralAppTextContract.java. There are no production deletions.

The seven Java source changes have two purposes:

- The General text path uses one explicit text contract across model
  grammar, action parsing, observation and session execution.
- Broker diagnostics retain non-content response-progress metadata and
  bounded output/exit evidence, including close-RPC failures and output
  arriving after the old short drain interval.

The broker response deadline, response bound, authentication, ownership
and cleanup requirements remain in force. A process exit or diagnostic
file does not prove resource cleanup. This is an evidence improvement;
it does not establish the underlying cause of the previous create EOF
or claim that the phone failure is fixed.

[The source manifest](SOURCE-MANIFEST.json) records the exact projection,
exclusion pins and public delivery identities.
[ACTUAL230-BUILD-SUMMARY.json](provenance/ACTUAL230-BUILD-SUMMARY.json)
records the original complete build, and
[HOST230-QUALIFICATION-SUMMARY.json](provenance/HOST230-QUALIFICATION-SUMMARY.json)
records the narrowly checked relationship to prior qualified class
families. Private test inputs are not included or relabeled as publicly
reproduced tests.

## Device progress and remaining failures

[RELEASE230-STATUS-SUMMARY.json](provenance/RELEASE230-STATUS-SUMMARY.json)
contains a restricted checkpoint summary and hashes of retained original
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

Use [tools/build_public230.py](tools/build_public230.py) with the declared
external inputs in [PUBLIC-BUILD.md](PUBLIC-BUILD.md). It recompiles all
379 Java files and generates the primary DEX. All 1,712 class members and
the primary DEX match actual 230 byte for byte. All 68 APK member names
and member contents match actual 230 except the build-identity asset,
which records this public projection and its builder truthfully.

The configuration remains diagnostic: aapt2 --debug-mode, compile SDK 36,
target SDK 35 and minimum SDK 30. The current entrypoint has no release
mode or signing option. Historical versioned builders and qualification
documents remain records of their original inputs.

The public build runs no private fixture suite, native recompilation,
signing, installation, model inference or phone operation. The separately
signed 230 APK and the public unsigned APK are distinct artifacts.

## Runtime and background scope

The Android package has no INTERNET permission. Models and projectors are
separate assets; the existing small OCR assets are part of the pinned
runtime. [BUILD230-DEPENDENCIES.json](rebuild-inputs/BUILD230-DEPENDENCIES.json)
locks five tool entry files, eight compiler JARs and 55 runtime entries,
including the same 44 native libraries and dependency DEX as 229.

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
