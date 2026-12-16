# Compact calendar protocol and original OCR slot veto

This suite uses the archived GUI-Owl task `6f66339e1b5a4997b5e009799e7d24fa`, its complete 51 task files, and the complete 34-file diagnostic export for request `540536c9e87a4d2f9d9388e40b2437e8`. It performs no phone operations, model execution, input, installation, cleanup or permission change.

## Actual failure and scope

The actual request generated 256 tokens, did not observe EOG, exited with 65 and reported `token_limit`. Its raw text ends partway through a screen SHA. The production native validator must still produce the same six errors. The separate complete `visible_days` value present in that unfinished raw text also puts 12 in row 2 column 5 instead of the actual row 2 column 7. The test never pads or repairs the original JSON.

The original complete screenshot, lossless model crop, source Frame, owned profile/window facts, month title, row geometry, all 58 OCR boxes, all native input hashes and failure sidecars are replayed. The original native receipt is still a failure. All supplied original bytes are checked before and after the run.

## Production change

The independent `calendar.read_days.v2` reply has exactly `visible_days`, `action` and `observation_id`. The original session Offer and opaque Adapter AcceptedRequest retain the original task, owner, goal, package, full screenshot, projected image and grammar identities. The code explicitly distinguishes these retained bindings from model-generated fields. It does not edit the native raw output or manufacture an accepted request.

The model sees all original OCR strings grouped into stable, ordered `r1c1` through `r5c7` slots, including empty lists, prices, festivals and the literal low-confidence triangle. Full boxes, scores and original indices stay in the separately archived OCR record. A missing OCR box does not mean an empty date cell, and the user's requested day is not supplied to the model.

Nonzero transcript day differences must equal their original slot-index differences. This check only rejects; it never fills a 0, infers a weekday origin or creates a transcript. The actual page has no AX weekday-column labels, so the implementation does not assume Sunday-first or use weekday arithmetic. A second veto requires the model's private target slot to agree with exactly one unchanged, pure-integer original OCR target reading, whose whole original box lies in that same slot. Missing, duplicate, cross-cell, differently bound or conflicting numeric readings are refused. Prices such as `¥240` are not parsed as dates. A uniformly shifted grid still fails the original OCR position checks.

The OCR snapshot is bound once to the actual original Offer before inference. The veto runs after `AcceptedRequest.requireBound`, within the existing callback/action deadline and before the model-registration record or any fresh input permit. Original raw, native process/receipt checks, one-shot input, fresh capture, subsequent actual FORM verification and business completion checks remain in force. Output remains 256 tokens; the native maximum remains 120 seconds; the existing 8-second action and 2-second fresh-capture bounds are unchanged.

## Qualification boundary

The complete production JAR is used without replacing production or platform classes. A private envelope constructor reconstructs archived facts only. Its CurrentFrame has no live currentness callback and is explicitly checked to refuse currentness. The host never obtains a calendar input permit or an opaque accepted model request.

The correct-looking compact readout controls are explicitly authored host counterfactuals, based on the actual page for pure parser/veto checks. They are not new model outputs and do not establish phone date-selection success. To replay the failed native validator, recorded exit and unforced cleanup are used with explicitly favorable host parent/scope assumptions; those assumptions are not live attestations. Even with favorable assumptions, the original six native failures must remain.

The baseline comparison uses the frozen version 158 JAR. It reproduces the actual GUI prompt/grammar and shows that the old pure grid parser accepts the wrong relative positions. The candidate adds gap, whole-grid shift, target-only wrong-slot, missing/duplicate/cross-cell/noncanonical/ambiguous OCR, wrong task/owner/observation/image/assets/month/deadline, external provenance, duplicate JSON keys, fake request and synthetic raw replacement negatives. No expected positive requires a fabricated native receipt.

The existing `calendar-transcription-actual` suite is also run on the original version 156 LFM3 inputs. Its original files and semantic negatives remain, while candidate expectations explicitly recognize the new versioned presentation and grammar. The native Adapter, native result contract, source capture, model runtime and native token/deadline code are unchanged.

## Run against the final JAR

```sh
/usr/bin/python3 -B tests/calendar-compact-actual/run_compact_host.py \
  --source /path/to/final/source \
  --compiled-app /path/to/final/compiled-app.jar \
  --baseline-app /home/qq/hepta-razr-20261207-6a4173/integration158/build158-r1/compiled-app.jar \
  --out /new/qualification/output \
  --task /home/qq/hepta-razr-20261207-6a4173/task155-originals/6f66339e1b5a4997b5e009799e7d24fa-r1/exact-task-originals/files/control-tasks/6f66339e1b5a4997b5e009799e7d24fa \
  --settings /home/qq/hepta-razr-20261207-6a4173/saved-targets157-gui-r1/settings.json \
  --diagnostic /home/qq/hepta-razr-20261207-6a4173/model157-audit/6f66339e1b5a4997b5e009799e7d24fa-20261208T094810Z/gui-terminal-diagnostic-r1/raw/files/runs/bbe427f1e2774a40a59ac4ace7f61d61/vlm/540536c9e87a4d2f9d9388e40b2437e8
```

The runner records complete source/JAR/tool/fixture pins and each command. Output directories must be new. The original private screenshots and task files are referenced externally and are not committed to the source repository.
