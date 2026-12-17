# Named Notes identity regression

These host tests check the production collector, title/body providers, task completion gate and phase projection. Default observations are explicitly synthetic. They execute no Android command, native model or application action.

An explicitly named note uses complete title and summary sources on the same list item. Multiple rows may share a body. A single pair is selectable only when every matching or unresolved visible candidate has sufficient title evidence. An incomplete item, unknown title, ambiguous source or duplicate pair remains unresolved. A differing digest requires a unique same-traversal raw descendant below 95 UTF-16 units and without a trailing ellipsis before it can exclude a body or establish a different title. The tests include app-published ellipsis even when the collector itself did not truncate. No absence of unobserved notes is established.

The create exception applies only to a validated prior list with known different titles. Prior editor body collisions and unnamed body-only behavior remain unchanged. Accepted create is not task completion. Saving must be observed in the list, followed by a model-issued, accepted, dispatched, current click on that same unique pair and a reopened editor with matching title/body.

run_host.py compiles all production Java against actual Android API, pinned JSON/OCR dependencies and compile-only framework headers. It runs the pair suite and existing Notes owner and labelled-owner suites. The original candidate130 compiled application is verified against its build receipt before optional baseline comparison.

--actual-fixtures optionally reads a private archived task with owner.json and original step-01 action/before/after JSON. NotesPairActualReplay reconstructs recorded collector envelopes and verifies their original parent bindings; it does not rerun Android collection. Installed identity is the compiled known Notes APK pin plus the archived fixed-target UID, with no live PackageManager readback. The original replay stays create_required; the candidate may advance to leave_created_editor. Both remain incomplete. Private raw records are excluded from this test directory.

A host pass does not prove that a model saved or reopened a note on the phone.
