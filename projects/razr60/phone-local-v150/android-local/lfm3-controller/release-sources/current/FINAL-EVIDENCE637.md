# Historical637 evidence index

This versioned checkpoint verifies actual633→637 installation, exact public637 source and C637-r2/U637-r2 publication. Later on637, Gemma GPU and LFM3 NPU each passed a full Notally workflow; see [the two-case comparison](NOTALLY637-MODEL-COMPARISON.md). The Phone was subsequently upgraded to640; [the latest index](FINAL-EVIDENCE640.md) keeps that installation separate. The repository keeps earlier original failures and versioned successes; no HOST result is converted to phone business completion.

| Question | Record | What it establishes |
| --- | --- | --- |
| What is actually installed? | [ACTUAL637-INSTALLATION-CONTROLLER-FACTS.json](ACTUAL637-INSTALLATION-CONTROLLER-FACTS.json) | Original normal637 result, signed APK SHA, preservation and C/U binding |
| Is the source complete and tied to that package? | [PUBLIC-SOURCE-MANIFEST637.json](PUBLIC-SOURCE-MANIFEST637.json), [SOURCE-PROVENANCE637.json](SOURCE-PROVENANCE637.json) | Exact857-file /568-Java tree; production parent636 and actual predecessor633 remain distinct |
| What build actually ran? | [PUBLIC-BUILD-SUMMARY637.json](PUBLIC-BUILD-SUMMARY637.json), [PUBLIC-BUILD-REUSE637.json](PUBLIC-BUILD-REUSE637.json) | Original8 successful steps and full2539-class JAR; no new build/retest claimed |
| What can be reproduced? | [BUILD.md](BUILD.md), [PUBLIC-RECIPE-COMPARISON637.json](PUBLIC-RECIPE-COMPARISON637.json), [ACTUAL-BUILD-OUTPUT-PINS637.json](ACTUAL-BUILD-OUTPUT-PINS637.json) | Fixed public recipe/tool/runtime content and original output comparison, separate from signing credentials |
| Does ordinary physical-main Start require a HOST-created UI VD? | [ORDINARY-MAIN637-LOCAL-START.md](ORDINARY-MAIN637-LOCAL-START.md) | Source supports Phone-created target business VD and local execution fromdisplay0/1; physical-main start remains untested here |
| Does the normal business loop freeze unrelated main-screen presentation? | [GENERAL637-LOCAL-EXECUTION-SOURCE-REVIEW.md](GENERAL637-LOCAL-EXECUTION-SOURCE-REVIEW.md) | Stable device/owned-scope guards and mutable presentation facts are distinct; source review is not human-concurrency acceptance |
| Is inference local? | [LOCAL-INFERENCE-AND-NETWORK632.md](LOCAL-INFERENCE-AND-NETWORK632.md), [current manifest](source/AndroidManifest.xml), [637 execution review](GENERAL637-LOCAL-EXECUTION-SOURCE-REVIEW.md) | Versioned network-path audit, current no-INTERNET source verifier and local phone workers; no air-gap/PMU/unplugged proof |
| Which business tasks passed? | [PHONE-RESULTS.md](PHONE-RESULTS.md), [APP-COVERAGE.md](APP-COVERAGE.md) | Two original637 Notally successes, plus earlier630/632 successes and failures; no transfer to640 |
| How do the local models compare? | [RAZR-LOCAL-MODEL-SELECTION.md](RAZR-LOCAL-MODEL-SELECTION.md), [QWEN632-FOUR-CONTEXT-METRICS.json](QWEN632-FOUR-CONTEXT-METRICS.json) | Actual request timings with limits; repeatabilityPASS but cross-backend/formatFAIL, not App accuracy or final model ranking |
| What failed before publication? | [ACTUAL633-PREPARED637-FACTS.json](ACTUAL633-PREPARED637-FACTS.json), [actual637 facts](ACTUAL637-INSTALLATION-CONTROLLER-FACTS.json) | Foreign-display refusal and two HOST metadata failures retained; no forced foreign release or extra APK install |
| What was cleaned? | [HOST-CLEANUP629-NINE-GROUPS-FACTS.json](HOST-CLEANUP629-NINE-GROUPS-FACTS.json) | A specific historical deletion event, not an assertion that all redundancy is now gone |

## Key original pins

- Signed APK:80,293,828 bytes, SHA-256 `f856ccfcff71ae9bf355fd8e52d60c2967959e3a238f4750ce55fe5f9ea8c4d3`.
- Complete JAR:7,579,522 bytes, SHA-256 `d6ebc59e153c273da2d7f6272f6ea7aed6fb474bc190dbb9a0f59d768e1cc74a`.
- Original successful installation result:55,426,412 bytes, SHA-256 `c886fdfbe3ce519d422e55ec91dc6eace4d806c1f72100376139a6472450651f`.
- Final C/U publication:40,814 bytes, SHA-256 `2530182ece06efe9cd2876cd22c22300ebb94fbe186aa6bf6f16d04d8644fcb9`.
- Final controller binding:201,455 bytes, SHA-256 `b9e4123b1001bf80da517e8399e5b88fec8401c9e10795e735180cd6d179b5ac`.
- Final supervisor identity binding:1,598 bytes, SHA-256 `8250e8877796f42d4bc446f94db48702f34ba3f653d15573c329848eacaa3739`.

Private originals retain complete device/owner identity. Public facts use exact content pins without distributing private device paths, task owners, raw screenshots, fixtures, weights or signing material. A historical idle or runtime observation is not a perpetual live-state claim.
