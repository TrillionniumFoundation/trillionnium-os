> Historical runtime record retained from the public 080 source. This successor declares 083.
> Version and build outcomes below retain their original subjects and are not requalified.
> See `PUBLIC-SOURCE-83.md` and `PUBLIC-BUILD.md` for this publication and its missing-input boundary.

> Historical v70 migration record. The current public tree declares v80.
> Later Mobi integration is described in
> `native/runtime-candidates/mobi047/INTEGRATION.md`. Build outcomes below apply
> to their original subjects; private compiler receipts are not included in
> this public source increment. See `PUBLIC-SOURCE-80.md` for current limits.

# GenieX 0.12 runtime candidate — 2026-11-27

This candidate advances the Android manifest from version code 69 to 70
(`0.70.0-geniex012-native-background-runtime`). It preserves the LFM3-1.7B
QAD Q4_0 default, the complete explicit model registry, the existing tool
dispatcher and task ownership checks, and the manifest's absence of INTERNET.
The baseline source is `b041f447e6cbe46510c49dbdbd4a1e567b8e5b6b`.

## One complete native ABI

All actual users of the shared GenieX/llama/ggml libraries are rebuilt:

| Component | Source | Build provenance |
| --- | --- | --- |
| Main text worker | `native/generate_adapter.py` and the native includes | Actual `build_mac.py` compiler receipt |
| UI-Venus worker | `native/ui-venus012-worker` | Its `BUILD-RECEIPT.json` and reconstructed `SOURCE-BOUNDARY.json` |
| Current-frame VLM worker | `native/vlm-worker` | `provenance/ANDROID-BUILD-GENIEX012-R1.json` |

GenieX is fixed to tag `v0.12.0`, commit
`cbc93b313d6524b056d67975b8cc9f1f9977727b`. Its llama submodule is fixed to
`93cf736a8d1d46aa922e27eb64aa712bcd5ebc30`. The public release archive is
`geniex-bench-android-arm64-v0.12.0.tar.gz`, 101821110 bytes, SHA256
`64ac3d757ff65d276fc1372139aff94ad29f6b87245d291159038bdd1f50c170`.
The exact twelve APK library members are in `native/geniex-runtime-pins.json`.
Only the v79 DSP library is packaged. The separate MNN worker/runtime is unchanged.

Workers remain PIE executables packaged under APK `lib/arm64-v8a`, launched from
Android's installed `nativeLibraryDir`. No executable is introduced into writable
App files. The build keeps the SDK's existing C++ exception ABI provider and
checks actual ELF imports; it does not add another C++ runtime to this ABI.

## Changed semantics

GenieX 0.12 adds `total_prompt_tokens` to its profile. The Java verifier and
host evidence collector bind that field to the exact submitted token-ID count.
`prompt_tokens` is the evaluated prefill count and must be an integer between
zero and that total. Missing totals, floating point counters, inconsistent
totals and old SDK receipts are rejected. Warm model-reset and cleanup checks
remain in place.

The sampler's eight explicit numeric fields use `set_fields = 255`, including
zero-valued temperature, min-p and penalties. This prevents the new SDK from
substituting defaults for deliberate zero values. Per-observation GBNF continues
to disable automatic template grammar. New reasoning-content fields start null;
VLM content-part names start empty. Official headers are matched to their actual
upstream Git blobs, including the `common_json` facade rather than a similarly
named third-party JSON header.

The main generated worker is migrated from the preserved original C source by
`native/geniex012_abi.py`. UI-Venus reconstructs its original 19-member source
and permits only the documented ABI transformations. Historical 0.10 evidence
and original UI-Venus provenance remain unchanged. New tests derived from old
fixtures are explicitly synthetic; old 0.10 successes are not relabeled 0.12.

## Evidence and qualification boundary

The UI-Venus Android build produced 58208 bytes, SHA256
`240c10cd428e72cb7361c1d022734327748eacdbaf070951d7f7d688136dd95c`.
The VLM Android build produced 152112 bytes, SHA256
`0801563e3d4a6ca44b4a7cb7450a424bc5fe839bca1bc43a5091c80ec005ba02`.
Both builds use the exact SDK libraries above and include actual ELF checks.
VLM additionally executes the 23-check linked-backend regression and five-case,
23-check vision initialization regression. The first two VLM build attempts
failed on a header mapping and the new content-part field; successful successor
receipts are new records, not edits to those failures.

Host tests exercise the real generated main worker with an explicit fake SDK,
including all 32 sampler/profile cases, RUN/CLOSE ownership, per-request reset,
cancel/deadline callbacks, exact prompt accounting and refusal of stale requests.
They do not establish model accuracy, phone GPU/NPU execution, performance,
ordinary-App linker namespace availability, background app completion or release
readiness. A final signed APK requires the full source/compiler identity and
assembly gates. Installation and phone qualification are separate operations.

## MobiInfer 0.4.7 work

`native/runtime-candidates/mobi047` contains a downstream patch and a controller
core built against the actual MobiInfer 0.4.7 API. It is not selected or packaged
as an engine in this APK. Its aligned scratch owner removes the raw thread-local
allocation leak; counted host tests observe all 272 allocations freed after
136 thread exits and persistent-worker reuse. The controller core binds request
and display ownership, exact token IDs, GBNF, deadlines and cancellation to a
top-8 HTP expert stream. It cannot authorize tools by itself.

The 35B model already has historical standalone phone evidence using MobiInfer
0.4.5 and flash/expert streaming. That evidence does not qualify this 0.4.7 core
as an App-UID engine. Completing the executable IPC, immutable bundle identity,
Android packaging and Java engine lifecycle remains a separate integration step.
