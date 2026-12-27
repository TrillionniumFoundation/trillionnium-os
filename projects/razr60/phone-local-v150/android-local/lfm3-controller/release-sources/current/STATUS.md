# Status — 568766005 installed; connection blocked

Documentation date: **2026-12-22, America/New_York**. Original execution records retain their own timestamps.

## Release state

| Item | Verified state |
| --- | --- |
| Source | 872 files / 583 Java; direct parent 568759696 |
| Complete JAR | 2,608 classes; 7,796,140 bytes |
| Build | All 8 steps passed |
| Required HOST regression | All 30 commands passed |
| Candidate test totals | 854 case invocations; 4,931 reported checks |
| Native / runtime closure | 77 / 99 retained |
| Signing | 1 signer invocation; all 7 steps passed |
| Signed APK | 80,572,632 bytes; original product payload unchanged |
| Installed / new App acceptance | Normally installed / not started |
| Matching controller C005 | Not published; publication request not invoked |
| Current blocker | Existing H tunnel unavailable |
| Cleanup in this round | Inventory only; no deletions |

The original 29-case city runner does not report a separate check count. Its cases are included in the invocation total; no check count is invented. [Validation](VALIDATION.md) gives the domain breakdown.

Exact original records: [build](ORIGINAL-BUILD-RESULT568766005.json), [qualification](QUALIFICATION568766005.json), [release check](HOST-RELEASE-CHECK568766005.json), [signing](ACTUAL-SIGN-RESULT568766005.json), and [installation summary](ACTUAL-INSTALL-SUMMARY568766005.json). [Source provenance](SOURCE-PROVENANCE.json) records their full pins.

## Phone and configuration

The normal upgrade **568759696 → 568766005** completed with `PACKAGE_IDENTITY_OBSERVED`. Original job `1a2b7ada941-d253-3def1` completed successfully with 240 recorded commands and one standard installation. The full original result is pinned by the [installation summary](ACTUAL-INSTALL-SUMMARY568766005.json).

The installer held the canonical shared lock throughout. Persistent data, history, preferences, the active model/runtime and accessibility settings were preserved. It sent no Phone input, preserved physical hardware identity, and observed no extra virtual displays before or after installation. Those fresh installation censuses supersede the earlier VD 896 observation.

The installed runtime remains **Qwen3.5-4B Q4_0 / NPU / 8192 context / 4 threads**, with **10 minutes / 40 rounds**. LFM3 has not been saved.

C005 remains unpublished. Its fixed HOST preparation/publication request has not been invoked, and there is no unresolved publication write job. After the existing H connection is restored, the retained evidence and current package must be checked before the original HOST validation → prepare → publish sequence. Ordinary UI configuration and independent runtime readback will then establish **LFM3-1.7B QAD Q4_0 / NPU / 8192 / 4 / 5 minutes / 20 rounds** before the four App tasks.

## Connection and retained HOST evidence

H reported `Tunnel-client did not poll after this request was enqueued`; small-file reads and original process-output reads are timing out. A subsequent read reported `Tunnel-client has not been seen for 300 seconds`. Host power state is undetermined.

Original retained-r2 job `1a2b7bfe4b4-d253-3e174` was observed at exit 0 with complete, durable output. Its **283-byte original stdout and full RESULT have not been successfully retrieved**, so neither a result pin nor controller-publication success is recorded. The quiet group’s 51 cases / 204 checks were fully read. Runtime handoff 60 / 60 and history 38 / 61 have only the aggregate exit-zero observation so far; the fixed pipeline must still verify their original artifacts.

[Resume instructions and exact reviewed entry points](operator/RESUME005.md) preserve that original job and the unused publication request. Cleanup remains inventory-only; no deletion was performed in this round.

## Historical Root acceptance — version 568761

| App | Historical result |
| --- | --- |
| Calculator | **PASS:** App actions and readback produced **1264** for `125*8+37*8-96/3` |
| NotallyX | **FAIL:** CREATE was accepted; the editor changed before the TITLE claim |
| JD | **FAIL:** login was dismissed, then the HOME scroll loop continued without entering/submitting the query |
| Ctrip | **FAIL:** the destination picker was reached, then visible Shenzhen was scrolled away; no flight query |

These outcomes belong to 568761 and do not qualify 568766005. The four new 005 acceptance tasks remain unstarted.

## Remaining validation

JD has a bound input/readback/submission chain, but independent result-page recognition remains pending real post-submit AX. Detail names, prices and specifications need their own observed evidence.

Earlier Root tasks recorded zero main-screen and cover-screen input events. Continuous human use of the main screen, audio-focus coexistence and long USB-disconnected operation have not been established. Purchase, booking and payment are outside this acceptance run.

[Machine status](STATUS.json) · [中文使用说明](USER-GUIDE_ZH.md)
