# Xiaomi 162: current selector under the fixed detail header

This candidate is based on frozen integration162 commit `38448fdac9d7c038066a76cf5ad093256c9c06b5`. It changes only `NativeActionSnapshotCheck.java`. It does not modify the frozen 162 tree, the separate confirmation163 protocol draft, the original task, or any previous test.

## Actual failure and causal baseline

The complete 90-file task export is `257a0fe5cdc0454a9c690f48bbe698eb`; its original failed result SHA-256 is `be81daa83d9cc040d879344ae1fcccd0bc8f0770be0f7430150f3d1c4b99b48b`. The original fifth action really dispatched a disclosure scroll. The sixth model request did not receive a usable selector offer: `product_detail_unverified`, missing `unique_visible_exact_product_title_required`, and an empty projected node list. Its `done/failure` is not evidence that it ignored an offered selector.

The post-scroll observation `a5a661ee19d94ca98945ee083321df1a` contains 126 complete raw nodes and 89 retained nodes. Its original PNG is `ee8f3a2d456a3626ca3217d40414d6e628ef1f454d9139434bb741fc99de814d`; census receipt is `612780031c968fd9582e8eb6e023bb4e137c5a977f8276d123888c8fad56d5be`. The current selected-entry group is path `0/0/6`, retained node `n20`, with the literal label `Xiaomi路由器AX3000T · X1`. Its marker and both literal children occupy y=292..338. The four fixed product tabs end at y=297. The former rule rejected any overlap, including these five pixels.

The formal 162 complete JAR reproduces that refusal using both original Frame/PNG/census receipts and the original completed Session disclosure history. A separately labelled counterfactual changing only the four tab bottoms from 297 to 292 is accepted by the original matcher. It isolates the geometry condition; it is not a device observation or an input permit.

The after-scroll page still cannot certify a current product quote: the full product title and price are outside this current viewport. The patch keeps that rejection. Review text and the selected-entry label do not replace the missing current quote title.

## Narrow production change

The previously accepted nonoverlapping route is unchanged. Only when the fixed tabs overlap the current row does the new predicate apply:

1. The header must end strictly before the vertical midpoint of every current semantic member: marker, entry, model text, and quantity text. The current entry's click centre remains below the header.
2. The whole remaining horizontal row band must be disjoint from every other visible direct root child. This includes disabled and non-clickable overlays. No stacking order is inferred.
3. The original unique marker, exact adjacent two-child entry, literal text, parent/package/window membership, current visibility, enabled state, NodeRef signature and complete graph requirements remain unchanged.

The caller still requires the exact typed original disclosure and historical product/query binding. The Service still compares the full fresh graph, current owner/profile/window and original NodeRef under its unchanged one-effect and 8-second boundaries. The predicate itself does not grant an input. It does not select a SKU, prove quantity, certify a total, add a cart item, submit an order, or authorize payment.

## Host qualification and limits

`XiaomiHeaderOverlapActualReplay.java` reuses the existing `XiaomiScrolledSelectorActualReplay.Actual` helper byte-for-byte. The helper reconstructs each complete production Frame and receipt from the original PNG bytes, raw census, and separately retained phone record; exact hashes and the complete Frame evidence are checked.

The Session replay uses the same explicit archived-state port as the existing test: only the original completed disclosure and its recorded query/card history are installed. It does not create a live ActionGuard, Binder capability, model result, or new input receipt. Geometry and fresh-snapshot mutations are authored host cases and are never described as phone observations. The exact original failed result and model input remain unchanged.

The new cases cover the actual baseline-to-candidate domain, current `n20` model target, non-granted footer and editing actions, midpoint equality and full coverage, unexpected visible overlays including disabled ones, duplicate roles, wrong literals, incomplete parent/child membership, hidden or disabled members, changed owner/window/frame facts, full fresh-graph changes, and the original expiry boundary. Existing real 128-node post-scroll cases run unchanged against both formal162 and the candidate for compatibility.

The candidate has no claim of a new successful phone click or order-preview completion. A later ordinary local-model task must perform its own current observation and choose its own permitted action.

## Runner

Run on AI395 with Python 3; no phone command is used:

```sh
/usr/bin/python3 -B /home/qq/hepta-razr-20261207-6a4173/xiaomi162-after-scroll163/source/tests/xiaomi-header-overlap-actual/run_host.py \
  --source /home/qq/hepta-razr-20261207-6a4173/xiaomi162-after-scroll163/source \
  --out /home/qq/hepta-razr-20261207-6a4173/xiaomi162-after-scroll163/qualification-r1 \
  --fixture /home/qq/hepta-razr-20261207-6a4173/task155-originals/257a0fe5cdc0454a9c690f48bbe698eb-r1/exact-task-originals/files/control-tasks/257a0fe5cdc0454a9c690f48bbe698eb \
  --prior-fixture /home/qq/hepta-razr-20261207-6a4173/task155-originals/d3e086f4bd2848af8dc0e853bbcf91e5-r1/exact-task-originals/files/control-tasks/d3e086f4bd2848af8dc0e853bbcf91e5 \
  --settings /home/qq/hepta-razr-20261207-6a4173/saved-targets160-qwen-r1/settings.json \
  --baseline /home/qq/hepta-razr-20261207-6a4173/integration162/build162-r1/compiled-app.jar
```

For the final integrated version, pass its complete `--source`, a new output directory, and `--compiled-app` pointing to its complete final JAR. The formal162 baseline, both original task exports and the original saved-settings file stay unchanged. The runner records source/test/JAR/fixture hashes, rejects production-class shadows, and retains subprocess stdout, stderr, argv and failed reports. It does not skip old tests or rewrite a failed result.

## Frozen host result

The complete 304-source candidate compiled. Actual162 baseline: 5 cases / 307 assertions. Actual162 candidate: 11 cases / 6432 assertions. The unchanged previous real 128-node suite passed 13 cases / 3291 assertions on both formal162 and this candidate, with byte-identical result JSON. Original 247 test files, both 90-file task exports, saved settings and failed results remained unchanged. No phone or model operation was performed.

The first candidate qualification is retained under qualification-r1: the newly added root-sibling loop attempted parent(root) and refused real positives. The only subsequent production change skips the root itself before reading its parent. qualification-r2 runs the identical test source and passes.
