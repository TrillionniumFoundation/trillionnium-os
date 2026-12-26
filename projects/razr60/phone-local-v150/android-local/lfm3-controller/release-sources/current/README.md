# Hepta Android — exact 994 source and normal installation

**This directory publishes the exact 994 production source and original build recipe. The original build, narrow qualification, standard signature and normal 993→994 installation have passed. The last authenticated Phone version is 994; controller publication, Mini5 UI/private-file verification and Phone business acceptance remain pending.** [Recorded project state](STATUS.json) · [Original 993→994 installation facts](ACTUAL993-CANDIDATE994-FACTS.json) · [Source provenance](SOURCE-PROVENANCE994.json)

## What this checkpoint contains

| Layer | Verified result | Boundary |
| --- | --- | --- |
| Complete source | 860 files, including 571 production Java files | Exact original candidate bytes; no production source altered for publication |
| Public 991 → 994 change | 855 files unchanged; Manifest and four Java files updated | Preserves the three actual 993 Java changes, then adds the import fix |
| Actual 993 → 994 build | 858 source files unchanged; only Manifest and LocalModelImport change | 2,561 classes: 2,560 equal, one changed, none added or removed |
| Native/runtime | All 77 native and 99 runtime members unchanged | No replacement of the ordinary worker and no new diagnostic binary |
| Narrow HOST qualification | 42 cases / 1,387 checks against the complete 994 JAR | No production overlay; historical broad suites are not reported as new tests |
| Standard signature | Seven original signing steps succeeded | Signed APK: 80,503,000 B / `933c0098511e21bd95ab1aa91822fa6e17faabf52df568b3bcea149d0ad3abef` |
| Phone | Original normal 993→994 installation passed; preserved Qwen GPU /8192/4 | Controller publication, corrected Mini5 import and business acceptance remain pending |

[Original build reuse](PUBLIC-BUILD-REUSE994.json) · [Qualification scope](PUBLIC-QUALIFICATION994.json) · [Public 991→994 delta](PUBLIC991-994-SOURCE-DELTA.json) · [Actual 993→994 delta](SOURCE-DELTA.json) · [Build instructions](BUILD.md)

## Import repair and retained behavior

The ordinary Mini5 import previously stopped with **“incomplete quiet interval”**. Its repeated member guards grew the sample list beyond the original eight-sample limit. The repair validates the old list before removing an interior sample, retains the original time anchor and recent observations, validates each new sample, and commits the new list only after validation succeeds. It preserves the minimum three samples, 1,500 ms interval, maximum eight retained samples, UID/PID/start-ticks checks and rejection of other workers. This is bounded sampled observation, not continuous process monitoring.

The 29 original staging receipts are complete across their original 990/991 domains. Staging is separate from private import. The last ordinary UI import failed under 991, and a complete private29 verification and new Phone business run are still required after the successful upgrade. The repair's HOST qualification does not establish that the Phone import has succeeded.

Actual993's immutable AX comparison, offered authentication-return wording and truthful no-input result presentation remain intact. All earlier Mini5 Receiver/import routing, Gemma receipt and typed Calculator, Flight continuation, Product detail/specification and strict input/ownership checks remain in their original source domains.

## Build and publication boundary

The exact original **30,926-byte** builder is published. Its source, class, resource, native and runtime checks remain unchanged. Public metadata removes private HOST locators and rebinds the corresponding content pins; the inherited diagnostic uses one fixed relative authorized-input path. [Recipe projection](PUBLIC-RECIPE-COMPARISON994.json)

This publication reuses the original build and signature. It does not run a second build, sign another APK, install a package, load a model or replay the business suites. A future build needs the pinned external tools, eight compiler JARs, 99 runtime members and complete actual 993 parent outputs. No tools, model weights, private Phone records or signing credentials are distributed. Independent public reproducibility is not claimed.

## Ordinary use and unfinished acceptance

[中文使用指南](USER-GUIDE_ZH.md) · [English guide](USER-GUIDE.md) explain the ordinary Phone entry, model selection, specific-operation confirmation and independent result readback.

LFM3 NPU remains a first business candidate; Gemma GPU is an alternative to verify per workflow. Preserving a Qwen configuration is not a recommendation: the original 632 CPU/HTP comparison still fails the cross-backend and generated-object format gates. [Original numerical metrics](QWEN632-FOUR-CONTEXT-METRICS.json)

The two637 Gemma/LFM3 Notally successes remain historical cases in one App. The640 Calculator and Ctrip failures remain failures. None is relabeled as a993/994 result. HOME visibility, successful installation, valid JSON, native exit zero or cleanup alone is not business acceptance. [637 comparison](NOTALLY637-MODEL-COMPARISON.md) · [640 evidence](FINAL-EVIDENCE640.md) · [Validation scope](VALIDATION.md)

Ordinary Main can create the Phone-local session and background target display; the HOST-created control VD is not a product prerequisite. The Application retains the session after visible handoff. This source support is separate from real concurrent-human, USB-disconnection and audio-isolation acceptance. Commerce Apps retain their own network permissions; Hepta's lack of INTERNET permission does not prove an air-gapped device.

## Versioned history

[991 status before this candidate](STATUS991-PRE994-CANDIDATE-HISTORICAL.json), [991 continuation facts](ACTUAL991-CONTINUATION-FACTS.json), [990 evidence](FINAL-EVIDENCE990.md), earlier build/qualification records and diagnostic source remain available. The first 25-session cleanup batch is retained in the991 facts; it does not imply all workspace redundancy is removed.
