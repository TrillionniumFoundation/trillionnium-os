# Notes create: preserve the completion baseline across slow inference

This candidate changes only `HeptaAccessibilityService.recordNotesCreateFreshGraph`.
It is based on commit `8278487e2271a755fb4f1b5ef09940c8204e0be8`.
It applies to the existing private **personal Notes** `NotesCreateFresh` path.
Managed profile Notes is excluded by the existing Controller admission and by
the explicit null profile checks here.

## Failure and rule

The existing Controller passes its original model observation to
`completion.action(..., completionFrame(before), ...)`. The completion consumer
derives the prior visible body collision and `preCreateRows` from that frame.
A second read of the same window did not establish that those facts remained
unchanged while the model was generating.

The candidate compares the complete current completion projection of
`work.expected` with **each** fresh graph. The first comparison is before the
original durable attempt; the second is after that attempt and before effect
entry. A new visible matching note, a changed editor body, reordered nodes,
changed metadata, or changed child-text provenance refuses the action. A
failure on the second comparison keeps the attempt consumed.

The original observation id, captured elapsed time, model run, action object,
owner literal, task, runtime reservation, installed UID/APK, selected display,
generation, and deadlines retain their existing bindings. The original
90-second generic age policy and 8-second action limit are unchanged. The
candidate creates no new observation and does not retime a model proposal.
It grants no capability to old tap coordinates or other fixed-intent tools.

`Graph.copyForAction` intentionally does not copy the full node rows. The
comparison therefore reads the immutable original `work.expected.nodes`,
not the partial action copy's rows. Each fresh graph still comes from the
existing real read path and its existing clock checks.

## Complete consumer-to-comparison mapping

The relevant production consumers are
`LocalTaskController.completionFrame`,
`NotesCompletionEvidence.editor/list/orderedSummaryDigests/opaqueEditor`, and
`TaskCompletionGate.action/notesOpaqueEditorWorkflow`.

| Consumer input | Binding or equality enforced |
| --- | --- |
| Frame observationId | Original `work.expected.id` is retained. Existing private capability and Controller completion require the same original action/observation objects and ids. A graph has no replacement observation id. |
| Frame capturedElapsedMs | Original captured time is retained. It is deliberately not equated with the new read clocks. Existing checks bound both real read times to this action and its original deadline. |
| Frame packageName | Exact original/fresh string equality, in addition to existing selected Notes scope. |
| Frame windowId | Exact original/fresh integer equality and existing `sameWindow`. |
| Frame displayId | Exact `windowMetadata.displayId` equality; existing graph `sameWindow` also compares actual selected display. |
| Frame backgroundGeneration | Exact original/fresh equality plus existing live generation and owner checks. |
| Frame windowType | Exact nullable metadata type equality. |
| Frame metadataObserved | Exact metadata status equality. This preserves the consumer's observed-status projection. |
| Frame nodesTruncated | Exact original/fresh flag equality. A truncated frame remains truncated; existing completion rejection is preserved. |
| Frame nodes and order | Equal node count and a pairwise comparison at every original index. Nothing is sorted or matched by a guessed role. |
| Frame profileTarget/profileWindow | This private path requires the original target/window and actual graph profile window to be null. Profile Notes gains no admission. |
| Node id/packageName | Exact original/fresh strings. |
| Node text | Exact original/fresh raw string. |
| Node label | Exact `label()` output plus exact text, description, child status, and child truncated flag. These also preserve `completionFrame`'s empty-label normalization. |
| Node viewId | Exact original/fresh string. |
| Node inputTextSha256 | Exact nullable raw-input hash. |
| Node left/top/right/bottom and boundsKnown | Both node bounds must exist and all four coordinates must match. The actual completion projection supplies the same four-element array, preserving boundsKnown. |
| Node editable/clickable/scrollable/enabled/password | Every listed Boolean is compared directly. |
| Node observedAppTreeSignature | Exact nullable signature equality. |
| Node className/nativeTreePath | Exact strings. No paths or ancestry are inferred from coordinates. |
| Child text/status/fingerprint/rootSignature | All four values are compared directly. |
| Child truncated/sourcesComplete/visited | Both flags and the independently recorded visited count are compared. In particular visited is **not** covered by the child fingerprint alone. |
| Child sources count and order | Equal count and pairwise ordered comparison. |
| Each child source descendantPath/property/textSha256/nodeSignature/viewId | All five values are compared directly. |
| Prior visible body collision | `editor(before)` and `list(before)` receive the original frame only after its full inputs match both actual reads. The completion consumer itself is unchanged. |
| preCreateRows | `orderedSummaryDigests(before)` retains the original ordered row data only after both comparisons. |
| Opaque PREEXISTING exclusion | The unchanged consumer still requires no prior visible collision and no owner-body hash in the prior rows. The fresh path cannot hide a new visible matching row behind the old baseline. |

The private `ObservedChildText.Result.observedSpans` and diagnostic `failure`
are not read by these Notes completion consumers. Neither is treated as new
authority. Focus, scroll-action enumeration, IME actions, submit availability,
native parent class, and native selection flags are not fields in this
completion projection. Existing general action and task checks remain intact.
This is not a claim that every Android node or every hidden note is known.

## Actual producer properties

`PhoneObservation.Node` copies its bounds and validates non-null supplied
signatures and native paths. It directly assigns `childText`; it does **not**
substitute a default for null.

The production graph producer supplies either the result of
`observedChildText(...)` or `ObservedChildText.notApplicable()`. The latter
returns a real empty Result. The collector returns a Result on its supported
and unavailable paths. Before publishing a retained node, `NodeRef` computes
`childText.bind(baseNodeSignature(node))`; a missing Result cannot become a
published retained signature through that path.

Retained node ids are assigned as `"n" + graph.rows.size()` during the actual
traversal. Native paths come from the same traversal queue. No observation
UUID or wall clock is inserted into the node's child fingerprint. The child
fingerprint binds status, text, truncation, root signature, source completeness,
and each source's ordered fields. `bind` combines that fingerprint with the
actual base node signature. This makes equality measurable for repeated
unchanged input; this patch does not assume that a moving app will remain
equal. An actual changed value refuses this special path.

The completion-specific Node class separately normalizes a null child result
to notApplicable. That convenience does not create a graph producer or
fresh-read authority.

## Host verification and its limits

The existing fixture compiles and executes the actual Controller, Service
authority/action methods, RuntimeInferenceAdapter, FixedIntentAttemptGuard,
TaskCompletionGate, NotesCompletionEvidence, PhoneObservation.Node, and
ObservedChildText implementation. Android graph/broker IO and native inference
remain explicit host ports. There are no Phone operations.

The graph port now copies all completion node fields into independent Node
objects. Its digest deliberately stays constant, so a digest-only test cannot
satisfy the new semantic checks. The unchanged-baseline positive also
independently reruns production `ObservedChildText.collect` for both fresh
reads; its original and two new Results and Sources are distinct objects with
equal provenance. These are declared controlled AX inputs, not new device
captures.

The original saved owner/model/window/time cases remain in the suite. Their
legacy host JSON decoder is a partial node projection. The new full semantic
cases use production Node constructors and the production child collector.
No synthetic new read is attributed to the saved phone artifacts.

New cases execute the actual completion consumers after the real host action:

- X appears before the first fresh read.
- X appears between the two fresh reads, after the durable attempt.
- The same two timings with unchanged row count.
- A matching body appears in an editor in the same window.
- Node order, window metadata, or the truncation flag changes.
- Child visited count changes while the exact label and fingerprint remain equal.
- An unchanged baseline reaches one endpoint, yields the expected original
  preCreateRows, and preserves the original id and captured time.
- After a second-read refusal, restoring the old rows cannot rearm the attempt.

The main completion consumer uses the same synthetic installed-file identity
that passed the actual host dispatch admission. An additional explicitly
declared supported-provider identity fixture executes the real opaque-editor
consumer, whose existing policy requires its pinned single-base APK hash.
That input is not represented as an installed Phone file or as a change to
dispatch installation checks.

The unmodified reference source is tested with the same semantic test body
using `--unfixed-baseline`. In that mode success means the old defect was
reproduced: both changed-baseline cases dispatch, retain old preCreateRows,
and mint a provisional opaque grant. It is not a production qualification.

A stale semantic exception can pass through the existing generic outcome
boundary with `stale=false`. The suite preserves and reports that original
field behavior and checks the exact rejection reason, accepted/dispatched
flags, journal count, effect-entry flag, worker drain, and real completion
state. It does not rewrite a receipt.

No host result proves Android installation, inference speed, a saved note,
or device business completion. The original failed phone result remains failed.
