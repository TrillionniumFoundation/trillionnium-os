# Snapdragon 8 Elite: inference and background recovery review

This directory contains independent measurements and review candidates from the
connected Motorola XT2551-3 / SM8750 device on 2026-12-03. It is an engineering
checkpoint, not an App acceptance certificate or an installed software release.

## Device inference results

The measured application was version 115, APK SHA256
`62070efb4120496a0b187741d72e06b912be878e737a0ef80918ed6c4a189a2b`.
Its native runner SHA256 was
`562223a6c3fff239f3c8501cf1821cf830a724974594aa42eeeae619ab466959`.
The runtime identifies GenieX 0.12.0 / commit
`cbc93b313d6524b056d67975b8cc9f1f9977727b` and the pinned llama tokenizer
`93cf736a8d1d46aa922e27eb64aa712bcd5ebc30`.

All four GPU trials completed the same synthetic Chinese calculator tool-choice
fixture with the correct label/node pair. The logs independently identify Adreno
830, actual OpenCL model buffers and layer offload. They are inference-only
trials: no calculator was opened and no click or other phone tool was dispatched.

| Model profile | GPU layers | Prompt tok/s | Decode tok/s | Cold native wall | Minimum available RAM |
| --- | ---: | ---: | ---: | ---: | ---: |
| LFM3 1.7B QAD Q4_0 | 25/25 | 632.31 | 40.56 | 50.76 s | 6.70 GiB |
| Qwen3.5 4B Q4_0 | 33/33 | 211.06 | 16.50 | about 80 s | 4.93 GiB |
| Gemma 4 E4B Q4_0 | 43/43 | 336.48 | 14.51 | about 87 s | 2.75 GiB |
| LFM2.5 8B A1B Q4_0 | 25/25 | 274.51 | 39.24 | about 81 s | 3.56 GiB |

These measurements used 8192 context tokens, four CPU threads, greedy generation,
at most 256 generated tokens and a fresh OpenCL cache for each trial. Different
tokenizers and generated answer lengths prevent direct end-to-end quality
ranking. The ordinary application already has a warm-task implementation;
these cold one-shot times must not be presented as every production tool step.
Process RSS excludes substantial GPU allocations. Available RAM is sampled
device-wide and is not a dedicated model-memory measurement.

`device-inference-audit.json` retains all ten actual attempts, including failures,
native phase timings, backend log evidence, output hashes, host record hashes and
pre/post application-state equality. No business task is marked qualified.

## NPU investigation

The initial driver capability query selected v73 after failure. Explicitly
selecting the verified SM8750 v79 library did not resolve FastRPC session error
`0x72`. Removing the whole vendor directory exposed the executable's hard
OpenCL dependency. Symlinks to four required vendor libraries were rejected by
the unchanged Android linker namespace. Device-local, hash-checked copies of
those four readable driver libraries let the native process start, but NPU
session creation still returned `0x72` before any token generation.

Those trials ran under the debugger's `runas_app` SELinux domain. They do not
establish whether the same runtime succeeds in an AMS-created ordinary App
process. No SELinux, namespace configuration, vendor files, privilege policy or
Hepta runtime configuration was changed. Driver binaries are not distributed
here; the copy helper is a diagnostic source script bound to exact device bytes.

The ordinary-App trial now establishes a narrower positive result. Probe version
3 launched the unchanged native runner and all 32 original native libraries from
an AMS-created, no-Activity instrumentation process. Both the parent and its held
child were observed in the same ordinary `untrusted_app` domain. The diagnostic
has no Internet permission and dispatched no phone actions. It used explicit
SM8750 v79 initialization and four private, hash-verified driver copies.

This trial completed all native SDK stages with return code zero, exited with
status zero, and generated a strictly valid Chinese calculator tool-choice JSON
matching both the independent GBNF recognizer and fixture expectation. The
backend log confirms HTP0/v79, 25/25 offloaded layers, 1006.99 MiB of HTP0 model
buffers, and hardware information of 8 threads, 6 HVX units, 1 HMX unit and
8 MiB VTCM. HTP0 and HTP1 are virtual devices on one physical NPU, not two NPUs.
The measured prompt rate was 930.36 tokens/s, decode rate 24.65 tokens/s,
and total native elapsed time 9.52 seconds. Power mode was the existing
`sustained_high_performance` setting, not burst mode.

The version-3 full diagnostic remains marked unsuccessful: its observer encountered a
`/proc/PID/stat` disappearance after the native process exited normally. The
error is preserved separately from the successful native inference evidence.
The isolated diagnostic initialization also differs from the current Hepta
production loader environment. Version 4 subsequently passed the unchanged
independent inference validator using the production loader recipe: no private
driver copies, no Hexagon architecture override and no HTP-directory override.
The native process, observer, strict JSON, independent GBNF validation and expected
tool target all passed. HTP0/v79 model buffers and all 25 layers were confirmed in
the actual backend log; Adreno 830 was also enumerated. This run measured 933.90
prompt tokens/s, 24.76 decode tokens/s and 9.75 seconds total native time. Its
monitor observed the narrowly handled terminal process-read race and confirmed
the held child exited naturally without a termination signal. The existing phone
mutex was held and released, and Hepta117's configuration and control-session
state hashes were unchanged. No production initialization patch is needed on
the basis of this comparison.

This is a successful ordinary-App inference fixture using the production loader
recipe, not a completed Hepta business task. The actual visual path uses a
separate VLM runner, language on HTP0 and image encoding on GPUOpenCL, with live
worker/current-frame ownership. It will be qualified through the normal owned
virtual-display business path. `ordinary-app-npu-audit.json` preserves both probe
versions, native timings, original artifact hashes and independently checked
output semantics.

The first two attempts also exposed and preserved harness errors: unreadable
`/proc/uptime`, and exporting the vendor loader path into system utilities.
The corrected harness uses a host monotonic clock, a bounded child process and
native-only loader environment. It refuses inherited worker-scope authority.

## Background recovery candidates

The independent `prepare_done` patch is based on frozen116 Broker source SHA256
`b8f929982f12ca6dfb54d5bea647035b187a1d72c0b1402300cfd62b1f1d1d20`.
It permits the existing shared one-read permission-exit resample only at two
final confirmation fences, only for an already-ready public task with no
permission-window request or effects. The complete modified production class
compiled against the original Android SDK and actual116 application classes.
The 18-case baseline and 26-case candidate suite passed. Android services and
clock sources in those suites are explicit host ports, not device execution.

A separate, task-specific recovery-runtime patch corrects the mistaken use of
generation creation time as a process-launch timestamp. Its first host regression
has 32 cases and 1103 assertions. It joins the original immutable bootstrap,
persisted output receipt, complete command digest, parent chain and historical
process census. It does not authorize a different task or a new broker process.

These changes are integrated in frozen source version 118. The actual Android
build, production SDK classes, DEX and same-signer APK assembly passed. The
45,465,388-byte APK SHA256 is
`ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3`.
The full185 r2 HOST suite completed at 171/185, with 14 failures retained. Narrow
HOST fixture/version/permission corrections are in progress; no full-suite pass
or phone installation is claimed. The last verified installed version is117.

The original owner completed the retained Ctrip task cleanup and independent
absence check. Its original failed117 installation record and subsequent
readonly completion were consumed together by the original HOST validators;
that join passed without rewriting the failed result or spent claim. Actual
App Clear/CAS/ACK and new background business tasks remain separate pending
steps. Main-display migration and ignored retained ownership are excluded.

Three immutable Notes/Ctrip/Xiaomi owners and the separate selector-capture
owner passed their actual SDK118 parsers. A raw collector now preserves nested
VLM/Mobi request artifacts; the provider replay compiles against the actual
SDK. Neither compilation nor parser success proves a phone business result.

The existing experimental Mobi047 adapter is text-only, already source-integrated,
and pins all43 model files. It omits the draft and vision models. Upstream
LES+DSpark benchmark figures therefore are not measurements of this Hepta
configuration. Current-phone MoE inference and business qualification remain
unverified in this work.
