# Detached hidden profile recents

The General recovery path rejected foreign work-profile tasks represented only
by hidden recent-task labels. The retained reader was entered for attached
empty fragments and detached complete recent records, but did not discover the
hidden-only form. The unchanged dormant-task guard consequently reported
`DORMANT_RECENT_UNRESOLVED_PROFILE_LABEL` before recovery could proceed.

This change adds strict discovery for that form and routes it through the
complete retained observation. The discovery preserves every task ID, token,
full UID and package; duplicate identities, target/owner identities and changes
between the three recent-task samples are rejected. The complete AM/WM and
Binder root/parent/child observations must agree. A new WM query counts every
Task and TaskFragment prefix before parsing, so an unsupported container cannot
silently disappear from the census.

| File | Behavior |
| --- | --- |
| `DetachedForeignHiddenRead.java` | Discover and compare the complete foreign hidden-label set |
| `PublicRetiredForeignObservation.java` | Include the hidden-only form in the existing complete retained read |
| `PublicRetiredForeignWindows.java` | Require complete WM container/window observations for hidden-only candidates |

The old full-record detached path and its display-identity requirement remain
unchanged. The existing Dormant/History checks also remain. Hidden labels do not
create a scoped-task exemption, establish framework object destruction, or
authorize task removal, input or relaunch. Unrelated user-0 main-screen
navigation remains valid while the protected device and task identities remain
stable.

## Completed validation

The final source qualification compiled the exact 47-source actual239 dependency
closure, the three changes above and deterministic IO fixtures. It passed 33
cases and 164 assertions. Of those, 32 are synthetic production-chain cases and
one separately parses retained historical raw observations. All 56 loaded
production classes had reviewed origins; the compile-only throwing Android
header was not loaded. The independent review rechecked all 81 input identities
and recorded no remaining findings. Its earlier WM-container finding is covered
by two explicit rejection cases in the final run.

The complete240 build then compiled 385 Java sources into 1743 classes, merging
these changes with the four General physical-observation v2 changes. Its 44
native members and dependency DEX are byte-identical to actual239. Only the
manifest, application DEX and build identity asset differ. `VALIDATION.json`
records the exact JAR, unsigned APK and source-manifest identities.

The complete240 HOST qualification subsequently passed the 12 original runtime
groups and the 13 General plus 32 hidden-recents synthetic cases. The exact
product APK DEX also passed all 45 cases on Android SDK 36 / Dalvik, with both
full result objects equal to the HOST run. See
`../general-physical-v2/COMPLETE240-QUALIFICATION.json` for the exact results.
The probe preserved the installed238 identity and performed no UI input or
framework resource recovery. The subsequent original-certificate signing and
single package update to installed240 have now completed. Both actual pre/post
General v2 checks accepted the current framework observations while preserving
the pending journal and all persistent data. See
`../general-physical-v2/INSTALL240-QUALIFICATION.json` for the separate update
result. Subsequent normal App recovery has now completed on a new owned
virtual display: one cleanup input, App journal retirement, and verified
release of that display. All five original jobs completed successfully, with
zero main-screen, cover-screen or business input. See
`../general-physical-v2/RECOVERY240-QUALIFICATION.json`. New business tests retain
their separate current-state admission and remain open. The release-source
projection is unchanged.

## Test inputs

`test/DetachedHiddenIntegration.java` uses the accompanying unchanged
`RetiredReadIntegration.java` fixture helper. With the complete240 production
JAR and the original compile/runtime dependencies, its `candidate` mode without
additional paths runs the 32 synthetic cases. Supplying three retained raw
paths enables the distinct historical parser diagnosis. Raw phone observations
are retained privately and are not included here.

The fixture executes production parsers, the retained reader and the unchanged
dormant/history boundaries. It has no phone transport or resource mutation.
The original source-closure run is recorded as such; it is not attributed to an
actual240 JAR or Android execution. A successful stored diagnostic is never a
fresh absence result.
