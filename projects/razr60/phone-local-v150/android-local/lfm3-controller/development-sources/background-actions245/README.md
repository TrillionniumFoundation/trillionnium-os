# Hepta 245: local App selection and background actions

Release 244 produced two concrete phone failures. The local model returned `unavailable` for a catalogue that contained the requested calculator. In NotallyX it selected and successfully clicked the new-note control on its owned virtual display, then a combined accessibility-root check terminated the task. Ordinary cleanup removed the owned leaf and root tasks but exhausted its three-second interval before releasing the empty display.

This revision changes six production sources while preserving the existing local LFM3-1.7B NPU configuration and the previously qualified native payload.

## Changes

- The selector retains the complete installation catalogue and selected-installation recheck. Its model prompt now contains semantic App names, packages and IDs. An explicit leading App clause narrows the offered model candidates; a real local model response is still required. The grammar and consumer both reject unoffered IDs. Bounded spaces after the leading verb are accepted because the saved NotallyX instruction uses that form.
- A root whose `refresh()` returns false raises the existing typed stale-frame exception. The unchanged session loop discards the observation and starts a fresh read. A refreshed root with the wrong window or package remains a hard failure. No accepted action is replayed. The original244 error did not record which of its three combined predicates failed, so the specific old branch remains unknown.
- An authenticated General App normal close reserves a fixed five-second convergence interval and an upfront seven-second close request, clipped to the existing lease. The initial leaf-read budget remains1400ms and each complete sample remains1500ms. The old API and non-General domains retain3000ms. The new interval becomes usable only after the original leaf removal returns.

## Product qualification

The complete385-source product compiled to1745 classes. Seven gates ran against that exact JAR: selector and independent native consumer, root freshness, launch budget, WM identity, detached HOME display absence, normal-close phases and the existing full retirement suite. No gate is a claim of successful phone business execution. `VALIDATION.json` binds the actual JAR, source manifest, seven result files and the signed APK by SHA-256.

The unchanged `GeneralAppSession` source embeds the selector's compile-time SYSTEM string. The builder verifies that its `Run.class` differs only by one exact UTF-8 constant-pool substitution; it does not broadly admit other session changes.

The calculator selection prompt fell from16627 to1095 UTF-8 bytes; the saved spaced NotallyX instruction produces1624 bytes. Real new token counts and end-to-end accuracy are measured separately on the phone. The original failed phone results remain unchanged.

## Build and handoff

`build245.py` builds from the pinned complete240 donor and the already qualified PR122 worker bundle, applying the13 exact patches in `CANDIDATE-MANIFEST.json`. This directory contains the six newly changed sources; the other patches are inherited from earlier published revisions. `SOURCE-PLAN.json` and `HOST-SOURCES.json` bind the reviewed source inputs. `sign245.py` requires all seven final-product results and uses the existing certificate without creating or exporting a key.

The signing operation completed once. Data-preserving installation of245 is verified, including the actual APK hash, unchanged models/settings and unchanged physical task identities/focus. Ordinary-entry Calculator, NotallyX, Ctrip and shopping checks are the next real-phone stage. All business actions must stay on owned background virtual displays and use actual phone-local model output.

Four otherwise eligible installed Apps use launcher aliases, which the current catalogue rejects. Their complete metadata has been collected for a separate successor. Settings uses a separate system-UID domain and is not yet supported by this ordinary-App path. A separate recovery transition is also still needed for task retirement that succeeds before a later display-only failure. The five-second normal budget does not claim to implement that missing transition.
