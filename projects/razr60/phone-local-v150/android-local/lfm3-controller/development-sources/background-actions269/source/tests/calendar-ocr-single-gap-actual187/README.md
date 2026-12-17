# One unread non-target calendar cell

This change addresses the actual failed 187 Ctrip task
b9fae7851a244c4d8d687abd4632980f. Its pinned local OCR directly returned
12 at slot13, bounds [1090,338,1151,392], with its separate lower ¥240 price.
The same row retained 6,7,8,10,11,12 and no OCR box in internal slot10.
The old seven-numeral prerequisite returned null; the subsequent actual visual
request returned 35 zeros and was correctly rejected. This task remains failed.

## Production change

Only NativeCalendarOcrEvidence.java changes. The complete seven-read branch
keeps its existing admission conditions and v1 candidate evidence.

A new data-only v2 candidate may keep exactly one unread internal non-target
cell. The cell has directly observed neighbors on both sides. No original OCR
box of any text, including empty strings or a box crossing a slot boundary, may
intersect its full outward-rounded pixel cover. Every one of the six remaining
number boxes must have height at least one quarter of the original row height,
at most one half, and share at least half the tallest glyph's vertical band.
Existing whole-box slot assignment, numeric uniqueness, month length, global
order/slot-spacing vetoes, target uniqueness, target own currency-price
separation, and pinned original record identities remain.

Missing text never becomes a number: slot10 remains0; candidate evidence lists
only28 actually read numeric strings and explicitly records six target-row
readings, one unread slot, and all-seven=false. It does not construct a model
transcript, rewrite the real all-zero output, or infer a weekday origin.

## Unchanged boundaries

The candidate does not grant input or verify a date. Actual production still
requires CalendarOcrObservation.claimOriginal from the single synchronous
pinned local OCR producer, the original returned+8000ms deadline (bounded by the
original task deadline), a single consumed branch, original file currentness,
a new complete capture with exact ARGB equality across the entire month crop,
the current187 window-recipient and ownership gates, one input consumption, and
a later independent actual FORM matching the requested date. This patch changes
none of those classes. There is no second OCR call, model retry, implicit model
switch, permission bypass, or replay of the failed task.

## Actual HOST regression

run_host.py accepts --source, --baseline-app, --out, --task, --java-home,
--json-jar, --android-jar, and optional --candidate-jar. Without --candidate-jar
it compiles only the changed production class family and overlays it on the
pinned complete187 JAR. With --candidate-jar it exercises that complete external
JAR and checks that no other production class family differs. Runtime JSON
comes before the Android compile-only JAR.

The new Java main reconstructs the production goal, complete retained Frame,
calendar geometry, and full crop from the exact original task artifacts.
Retained owner/target/authorization/selection identities are cross-checked as
persisted facts, not presented as live permissions. Its CurrentFrame has no
live ownership callback and must refuse one. It replays the actual OCR
candidate before/after and preserves strict rejection of the actual35-zero
visual output. All altered OCR boxes and pixel mutations are explicitly named
HOST counterfactuals in memory, never replacements for original files.

The first actual run passed baseline1879cases/51assertions, candidate18858cases/
142assertions, and the unchanged original181 main41cases/129assertions.
It includes missing/duplicate targets, two gaps, edge gaps, any intersecting
non-numeric/empty box, outward-rounding gutter boundaries, exact half-open
touches, 38px rejection versus39px admission, common-band boundaries, stripped
currency prices, wrong rows/columns, malformed/stale/foreign records, immutable
snapshot identity, original deadlines, full-month pixel changes and exact
grammar/presentation retention.

The older181 missing8 counterfactual remains refused: its remaining tightly
recognized9 is too short for the new six-read branch. No old test source or
expected result was changed. The intentionally new behavior is the actual187
case with one completely unobserved internal cell and six large direct
numerals.

HOST tests do not prove phone OCR performance, a fresh live capture, a date
selection, or business completion. The final complete188 APK still needs a new
ordinary Start and genuine phone business validation.
