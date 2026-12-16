# Ctrip ordinary form publication after typed content events

This change is limited to the ordinary managed-profile Ctrip FORM pixel read in
HeptaAccessibilityService. It does not cover first-launch observations, native AX
reads, post-effect reads, arbitrary pages, or arbitrary late events.

## Actual failure

Task 9f7c7850c1a24677a547720664fc6eac on installed 160 generated two accepted native
model replies. Step 1 opened the flight form. Step 2 requested the visible
departure date node n33, but its fresh action read was stale before an effect.
No date click or flight query was dispatched. Its following observation failed.

The complete failed saved-graph pair has 283 raw nodes on each side. Its 29
changes are in the recommendation branches; the date node and form facts are
unchanged. The existing classifier reported CLASSIFIER_ACCEPTED, followed by
a saved-graph refusal and resampling. The original request was not extended.

## Production change

The original complete classifier and captured PNG remain unchanged. An ordinary
read can now keep that complete form pair as historical planning evidence only
through an unexportable Service-owned provenance object. It binds the original
request, controller, authorization, readBefore, current graph, captured graph,
capture token, admission ordinal, pair seal, complete C census, original
comparison objects, profile/window and original clock bounds.

The worker performs one identity-only window/profile read within the existing
observation deadline. The final main-thread publication rechecks the same private
provenance, controller, request and event boundaries. Only already classified
same-window content events may follow C. Unknown, window/boundary, unclassified,
revoked-owner, replaced-controller/token/profile, or expired states refuse.

C's complete-census event watermark is never advanced. The capture receipt
separately reports the actual C endpoint and later publication endpoint, calls
the result historical planning only, and explicitly denies that later content
was covered by C or grants dispatch. Existing full fresh action comparison,
original selected NodeRef, one-effect claim, date/owner checks and deadlines
are unchanged.

## Host qualification and limits

Run the portable final-JAR gate:

    python3 -B tests/ctrip-form-publication-history/run_host.py --compiled-app /absolute/final/compiled-app.jar --out /new/output/directory

The default fixture paths bind the complete original 40-file task export.
The runner pins the actual result and complete failed census, hashes all original
files before and after, and verifies the classifier/action/session/calendar/
stability classes remain byte-identical to final 160.

The baseline runs the real full-census classifier and confirms the original
phone failed before date dispatch. The candidate additionally runs the actual
private provenance and publication methods with a detached, explicitly
host-authored Service owner fixture and the existing android.os.SystemClock port.
No production class is shadowed. The reused fixture class is test-only.

For the complete failed census replay, all original raw nodes, identity fields,
reported windows, omission counters and window metadata hash are kept. The host
Snapshot adapter uses the recorded read-completion elapsed value because the
original private Snapshot capturedAt was not archived; it does not claim to
reconstruct the original Snapshot SHA or a live Android currentness proof.

The owner/provenance fixture and unopened artifact placeholders test the
private contract, not Android framework window IO or file publication.
No phone command, inference, Android window read, callback queue, UI, screenshot,
effect dispatch or successful flight-query outcome is executed by this suite.
The positive gate is not a claim that the repaired phone task has succeeded.
