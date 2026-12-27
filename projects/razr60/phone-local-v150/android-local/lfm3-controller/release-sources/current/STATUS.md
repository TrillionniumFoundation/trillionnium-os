# Status — 568766005 installed; controller and App acceptance pending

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

The original 29-case city runner does not report a separate check count. Its cases are included in the invocation total; no check count is invented. [Validation](VALIDATION.md) gives the domain breakdown.

Exact original records: [build](ORIGINAL-BUILD-RESULT568766005.json), [qualification](QUALIFICATION568766005.json), [release check](HOST-RELEASE-CHECK568766005.json), [signing](ACTUAL-SIGN-RESULT568766005.json), and [installation summary](ACTUAL-INSTALL-SUMMARY568766005.json). [Source provenance](SOURCE-PROVENANCE.json) records their full pins.

## Phone and configuration

The normal upgrade **568759696 → 568766005** completed with `PACKAGE_IDENTITY_OBSERVED`. Original job `1a2b7ada941-d253-3def1` completed successfully with 240 recorded commands and one standard installation. The full original result is pinned by the [installation summary](ACTUAL-INSTALL-SUMMARY568766005.json).

The installer held the canonical shared lock throughout. Persistent data, history, preferences, the active model/runtime and accessibility settings were preserved. It sent no Phone input, preserved physical hardware identity, and observed no extra virtual displays before or after installation. Those fresh installation censuses supersede the earlier VD 896 observation.

The installed runtime remains **Qwen3.5-4B Q4_0 / NPU / 8192 context / 4 threads**, with **10 minutes / 40 rounds**. LFM3 has not been saved.

C005 is being bound to the actual 005 JAR and checked through its existing HOST gates; it is not yet published. The next step is to validate and publish that matching controller with the policy audit-I/O fix, then use the ordinary UI and independent runtime readback for **LFM3-1.7B QAD Q4_0 / NPU / 8192 / 4 / 5 minutes / 20 rounds**. Configuration and business completion remain separate acceptance steps.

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
