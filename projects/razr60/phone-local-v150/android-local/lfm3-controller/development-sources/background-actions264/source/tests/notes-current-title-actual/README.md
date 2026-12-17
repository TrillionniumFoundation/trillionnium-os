# Current different-title exclusion for a summary-less Notes row

This host-only regression fixes the actual Notes160 task
`44007630a87b497398f407e6ff508b93`. Its business result remains failed.
No phone command, input, model generation, note deletion, or change to the original
32 task files is part of this change.

## Actual failure and scope

The task created the requested note, observed its full title and body, then used
the model's accepted back action to reach the list. In the actual step-03 frame
there are 38 retained nodes. The complete target card is n12, with the requested
title `Hepta本地验收20261208-160-Qwen` and body. The bottom card n18 has no
current summary source. Its one complete current title source is
`Hepta本地验收20261205-09`, separately retained as raw TextView n37 at the
exact same item path plus `/0`. It is inside the actual current RecyclerView n10.

The previous named-list provider did not examine any title unless that item
also supplied a summary. Thus n18 was recorded as title unknown despite this
complete current raw title. The named-pair ambiguity rule kept the list
unverified. The exact original private controller replay consequently produces
phase `observation_required`, no click nodes, and
`find_app/scroll/back/wait/done`. The actual third model action was back even
though its reason described clicking the new note; the original action is not
reinterpreted or replayed as a click.

The patch changes only `NotesCompletionEvidence.java`. A new private exclusion
may resolve a title only when this current item has **no summary source at all**,
and its complete current raw title is definitely different from the requested
title. It requires the original complete derived label/root/composite binding,
unique source paths, one direct text title source, unique current item and raw
title positions, the same actual parent RecyclerView, exact package/resource/
class/path membership, valid contained bounds, and source-to-current-node
composite hash consistency. A different digest without its complete raw
descendant is insufficient. The ordinary summary/title selector is unchanged.

Any present invalid or ambiguous summary, any current raw summary descendant,
a missing/duplicate/truncated title, incomplete source set, wrong parent/path/
package/resource/hash/bounds, or a title equal to the requested title keeps the
item unresolved. In particular, a matching title with an unknown body cannot
select the row, exclude a collision, or permit success.

## Evidence semantics and downstream behavior

The bottom item remains in `matching_or_unresolved_body_candidates`; the count
is still 7 on this actual frame, and the complete title/body pair count is still
1. Its `body_source_bound` stays false. All three summary fields stay null.
The new `different_title_bound_without_summary=true` flag identifies this
narrow exclusion, and its current title source/raw node are recorded. It is not
a claim about the bottom note's body, hidden contents, all stored notes, visual
clipping, or persistent storage bytes.

After the actual create/back history is replayed only into the real pure
completion checker, the corrected list has phase `reopen_saved_item`.
The actual private controller offers only click/wait/done, with n12 as its sole
click target. Recreate, editing, submit, launcher actions, scroll, and the old
back action are excluded by the unchanged phase domain. Success remains
unavailable because this archived task never actually reopened the note.

The initial frame's n18 belonged to a different older note. The regression
checks that it cannot provide the current row's identity or title evidence.

## Reproducible host qualification

The test uses the unchanged, frozen
`MobiNotesFollowupActualReplay.java` restoration support (SHA256
`edb1cff050292bd391d284f79cb71bccc960b93e1be0c1acafc00525db553685`).
It restores the actual whole PhoneObservation from all original fields and
verifies every retained node, raw descendant source digest, native base and
composite signature, full PNG hash, and traversal counter. Original OWNER,
saved-target snapshot, target selection, installed Notes APK, authorization,
completion contract, and the two actually accepted model actions are checked
before invoking the real private LocalTaskController prompt.

The only Android platform port is the existing immutable geometry
`android.graphics.Rect` implementation. No production class is shadowed.
Host org.json rendering is not claimed byte-identical to the original Android
native prompt; the assertions concern the exact reconstructed observation and
the actual production phase/domain/grammar derived from it.

Counterfactual changes are explicitly host-only negative frames. The same-title
and ellipsis cases recompute the title base/source/composite digests using the
original producer algorithm, so the content boundary itself must reject them.
They do not create real observations or live authority. All original files and
pixels remain unchanged.

The old `NotesPairHostTest.java` (SHA256
`6efd6aa73216987a8c178d558529095de268e93ec58f7e1066b31ccc07c05b51`)
is compiled and run unchanged. Its clipped summary, missing raw source,
duplicate or unknown title, wrong binding, ambiguous same-body rows, and
incomplete reopen tests remain required. Its historical version130 wrapper is
not reused because it pins that old build; the original Java cases themselves
are executed against this complete candidate or final application JAR.

The first qualification compiled all 302 source files and executed the actual
baseline/candidate plus all unchanged pair cases. The second uses that exact
same compiled JAR and adds an explicit wrong-parent-path counterfactual. Both
reports remain available; neither original failure nor prior test result is
overwritten.

Run from this source tree:

```sh
python3 -B tests/notes-current-title-actual/run_host.py \
  --source /home/qq/hepta-razr-20261207-6a4173/notes160-list161/source \
  --out /home/qq/hepta-razr-20261207-6a4173/notes160-list161/new-qualification \
  --task /home/qq/hepta-razr-20261207-6a4173/task155-originals/44007630a87b497398f407e6ff508b93-r1/exact-task-originals/files/control-tasks/44007630a87b497398f407e6ff508b93 \
  --settings /home/qq/hepta-razr-20261207-6a4173/saved-targets160-qwen-r1/settings.json \
  --baseline /home/qq/hepta-razr-20261207-6a4173/integration160/build160-r1/compiled-app.jar \
  --source-java-count 302
```

For final integration, supply its exact `--source`, new output directory,
actual source count, and `--compiled-app` final complete JAR. The runtime
support, actual fixture/settings, baseline JAR, original pair test, and changed
provider are all hash-pinned. No cases are skipped when a final JAR is supplied.

A new ordinary on-phone task is still required to prove the full create → list
→ reopen → verify workflow. This regression proves the specific archived
misclassification and its corrected permitted model choices; it does not claim
that a new business task or model execution has succeeded.
