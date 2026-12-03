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

Neither candidate has been installed. Further work includes the exact-current
host test failures, the cleanup producer/consumer field mismatch, corrected live
recovery preflight, ordinary App-context acceleration, APK integration and
background virtual-display business acceptance. Main-display migration or
ignoring retained custody is not an accepted recovery strategy.
