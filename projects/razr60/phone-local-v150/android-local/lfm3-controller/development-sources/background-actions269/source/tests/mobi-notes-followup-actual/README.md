# Mobi Notes follow-up prompt (161)

## Scope and production behavior

This change reduces the model input for MiniCPM4.7 / Mobi0.4.7 after a real Notes create action. It applies only to the existing typed phases `leave_created_editor`, `reopen_saved_item`, and `verify_reopened_editor`. The original completion facts select the phase. JSON strings cannot create that phase, a saved-item fact, an action permit, or terminal success.

The two production files are `MobiNotesFollowupPrompt.java` and the local plumbing in `LocalTaskController.java`. The first-create renderer retains priority. Other models, unknown phases, incomplete node projections, and correction requests use the existing rendering. The same immutable follow-up view supplies the system and text at both conservative budget admission and the existing model-request call.

The model still chooses its next action. The original grammar and phase domain decide whether back, the matching saved-item click, wait, or done is available. No back/reopen/done action is selected on the host. Native generation, deadlines, current-observation checks, dispatch, cleanup, and final completion gates are unchanged. In particular the 8-second observation rule, 120-second model bound, original task deadline, and one-effect rules are not extended.

## What the model view preserves

The existing VisualPromptProjection performs a deep copy. On that copy the new view removes exactly two additional metadata paths:

- `/task_authorization/execution_target/automatic_target_resolution`
- `/background_session/owner_task_selection`

Both full values remain in the private controller audit. No recursive key-name filtering is used. Identically named keys in current screen data or event history remain untouched.

The view retains the complete original model screen, every current node row and label, editable text, existing visible-text summary, its omission counters, all recorded history, last transition, last model decision, phase, completion data, OWNER, and unchanged grammar. It adds only its model-view schema and an allowed-actions list copied from that grammar.

“Complete original model screen” does not mean expanding old presentation limits. The actual Notes155 list has 40 node rows and the existing six-entry auxiliary visible-text summary, with `visible_text_omitted=17`. The new view preserves all 40 rows and that exact count. It requires `nodes_omitted=0`, `editable_fields_omitted=0`, no truncated graph, and a nonnegative original summary count. It neither discards more text nor claims that omitted auxiliary text was displayed.

The private audit records the unchanged original controller object, its hash, complete frame hash, model/system/grammar hashes, and the two copy-only omissions. Rendering does not create an input capability.

## Actual archived inputs and limits

The runner pins and verifies all 32 original files from Mobi159 task `debd54f6192348c4bd3565b0cee3fa39`, all 42 original files from successful Notes155 task `82740abb9e1b49fa9cc7a1004725f133`, their original saved settings, and the existing native request files. Original result hashes are fixed in the runner. Before/after manifests prove that none of those files changed.

Mobi step 2 originally used 8,849 prompt bytes and 7,415 system bytes, with 4,451 actual input tokens and about 170 seconds of prefill. Its model proposed back, but the existing stale-observation check rejected dispatch. The regression preserves this fact. Step 3 includes both historical rows; the rejected back never becomes evidence of saving or reopening.

The Notes155 Qwen-origin chain supplies real leave/list/reopened observations and real accepted create/back/click records. The host renders those archived observations under a Mobi configuration to exercise all three model-view phases. This is a runtime-independent rendering probe. It is not a historical or new Mobi execution.

The test reconstructs read-only PhoneObservation values from original retained nodes. Each original field, native base signature, complete node signature, parent/descendant membership, and full descendant text hash is checked. For derived list labels it restores presentation spans from the actual retained descendants and the original collector's separator/truncation rules, and verifies the exact original label and combined hash. It does not instantiate a live NodeRef or Service, inject input, or mint a live SuccessClaim. A changed-body negative deliberately skips original equality only for that labeled counterfactual, then verifies that the new view rejects its changed full frame.

The only platform class port is `android.graphics.Rect`. The runner checks that test classes do not shadow any production class. There is no Android, native worker, model, or phone execution.

## Host JSON boundary: two separate paths

The host org.json library drops null values when constructing JSONObject from Map; the Android archived producer retained them. The private LocalTaskController host reconstruction therefore is not claimed to be a byte-identical Android prompt.

The comparison permits only absent keys whose exact archived value is null, records every such path, and rejects other missing/extra/changed fields. The candidate run recorded these eight paths:

- `controller/completion/current_list_item_node_id`
- `controller/task_authorization/discovery_run_id`
- `controller/task_authorization/execution_target/native_goal`
- `controller/task_authorization/find_query`
- `controller/task_authorization/opened_package`
- `controller/task_phase/current_list_item_node_id`
- `controller/task_phase/notes_create_expected_text`
- `controller/task_phase/notes_create_expected_title`

The baseline additionally records the seven corresponding model paths (all except discovery_run_id, already removed by the existing projection). Original typed IME Maps are compared before host serialization, including their null action-label fields.

Separately, the exact archived Android `original_controller_data` object is passed into the production helper without normalizing or filling those keys. The test verifies complete screen/history/phase/completion equality, whole-object serialization unchanged before/after, both nested private metadata objects intact, and the original owner/frame/grammar binding. The exact resulting system and text are used for its conservative budget calculation and requireRequest check.

The baseline host re-encoding of that exact object is 8,851 prompt bytes, rather than the actual native file's 8,849 bytes. This two-byte serializer difference is not hidden or called an identical native prompt. Actual file hashes, host controller rendering, and exact-source helper rendering are recorded separately.

## Qualification

The candidate is based on final160 commit `8b9e8016c0fa0a4cbb688521ee2b5e050300bd88`. Qualification r8 compiled all 303 production Java sources, then ran the unchanged159 baseline and candidate with the same archived inputs:

- Baseline: 7 cases / 4,182 assertions.
- Candidate: 25 cases / 4,844 assertions.
- Original task files, settings, native inputs, and production/test sources unchanged.
- No production class overrides, phone operations, inference, or new live authority.

The exact-source Mobi step-2 view is 7,521 prompt bytes plus 2,001 system bytes, preserving the original 11 nodes, one history row, back/wait/done choices, and native grammar hash `2455407fc1b22020845b020e5697bf531804777826ada992d5bb03fba20a6a93`. Step 3 retains both history rows and 11 nodes. The original list has 40 nodes and still permits only the one matching saved item; the actual reopened fixture retains the original done-success proposal domain.

Negative cases cover recreation, edit, unrelated click, missing create history, foreign owner/gate, an equal-bytes different grammar object, changed text/native mode, changed observation/body, phase identity, incomplete node projection, added success status, changed current labels, and original-object mutation. Format correction and non-Mobi fallback are checked.

Reports and manifests are in the absolute qualification-r8 directory shown below. Prior failed host-port/eligibility iterations are retained. Do not interpret a smaller byte count as a measured token reduction, latency pass, or successful Mobi Notes workflow. A new ordinary on-device task is still required.

## Reproduce against a final compiled app

Use a fresh output directory. Omitting `--compiled-app` compiles the entire source tree. With that flag, the runner tests the supplied complete JAR without shadowing its production classes.

```bash
python3 -B /home/qq/hepta-razr-20261207-6a4173/mobi-notes-compact161/source/tests/mobi-notes-followup-actual/run_host.py \
  --source "$HEPTA_FINAL_SOURCE" \
  --compiled-app "$HEPTA_FINAL_JAR" \
  --out "$HEPTA_FRESH_TEST_OUTPUT" \
  --baseline /home/qq/hepta-razr-20261207-6a4173/integration159/build159-r1/compiled-app.jar \
  --mobi-task /home/qq/hepta-razr-20261207-6a4173/task155-originals/debd54f6192348c4bd3565b0cee3fa39-r1/exact-task-originals/files/control-tasks/debd54f6192348c4bd3565b0cee3fa39 \
  --mobi-settings /home/qq/hepta-razr-20261207-6a4173/saved-targets158-mobi-r1/settings.json \
  --notes-task /home/qq/hepta-razr-20261207-6a4173/task155-originals/82740abb9e1b49fa9cc7a1004725f133-r1/exact-task-originals/files/control-tasks/82740abb9e1b49fa9cc7a1004725f133 \
  --notes-settings /home/qq/hepta-razr-20261207-6a4173/saved-targets155-original-r1/settings.json \
  --native-requests /home/qq/hepta-razr-20261207-6a4173/model159-mobi-audit-r1/debd54-native-exact-r1/raw/files/runs/ac670f1d1c984008925e0d0f59240eb9/requests
```

Set the three HEPTA variables to the integration's actual final source, complete app JAR, and an unused output directory. No device connection is used.

Authoritative r8 report: `/home/qq/hepta-razr-20261207-6a4173/mobi-notes-compact161/qualification-r8/RESULT.json`
SHA256: `81bb468dc0fe16f1115abe3293bd45246a9959782994b070cea89c078afe12a3`.
