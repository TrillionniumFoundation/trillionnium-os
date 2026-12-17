# Calendar selection FORM read, revision 190

The real 189 task `feab8088070b4f6fb3c0aa62b6d6a253` remains failed. Its input
callback was 2280359542; its fixed read cap was 2280379542, while the input cap
remained 2280363155. Observation 6 exhausted the 15-second settle budget without
publishing a FORM. The two complete saved graphs had 254 nodes each. All 11
differences were in bottom recommendations `0/0/8`; the date/form subtree
`0/0/2` was unchanged and contained `12月13日周日`.

The old controller claimed `CalendarSelectionRead` but used the ordinary read
entry, which copied the prior calendar identity. The complete FORM helper
refused at `ORDINARY_BEFORE_OR_IDENTITY`. Revision 190 binds that existing
one-use capability to a private typed observer and one actual request. It
reuses the existing complete FORM comparator for sampling and capture, retains
exact event coverage at publication, and does not borrow ordinary, entered-OPEN,
retry, text-AX or search permissions.

Independent review also identified a possible early return on two stable old
calendar samples. This did not cause the recorded 189 failure. Only selection
reads now wait for a complete current FORM sample and recheck the retained FORM
before publication. The Gate's 15-second settle limit, callback-anchored
20-second cap, task/lease limits, 2-second FORM freshness, original consumed
input and date/route/passenger verification remain unchanged. Same profile
owner can move from calendar window 1584 to FORM window 1583; task/token/user/UID
changes remain terminal. No input is replayed.

Only Controller and Service production families change. The runner checks the
exact 189 baseline and explicit candidate JAR, and executes HOST tests with
read-only mounts and no network. A deterministic Android clock port is used
only by tests. Exact 189 failure facts and the existing 188 receipt fixture
support private binding, one-use, deadline and publication-guard cases.
Detached authored states explicitly fail full live-owner validation.

These tests do not execute Android capture/publication or prove a successful
date selection. The complete real 189 FORM comparator replay is independently
recorded. A fresh normal background task must still prove the integrated phone
path; the old task cannot resume or reuse its consumed input.
