# Actual Xiaomi SKU entry, bounded model projection, and fresh-pixel handoff

This is a host-only regression and an intermediate product change. It does not claim an order confirmation page, a checked checkout total, a submitted order, payment, or a successful Android checkout navigation.

## Actual failure and immutable inputs

The ordinary v159 task `95e8f2903eae499d83ce54816e0370c3` reached the real Xiaomi SKU modal after its model-selected product, disclosure scroll, and selector click. Its complete export has 113 files. Observation `ef45bb6b8c094e8dbccd236cd54979a0` contains 155 complete raw rows, 114 retained nodes, the original pixel-census receipt, and a 1224×2992 PNG. The fixture restores every retained-node signature and the production completion-frame hash; it does not sample only the modal subtree.

The actual modal shows AX3000T, a 159.0 CNY unit price, a struck comparison price of 199, white, quantity 1, a direct-purchase option, and its own purchase-entry footer. All relevant AX selected/checkable/checked flags are false. Selected white and direct-purchase therefore require the actual image-bound chip outlines/fills. The original background detail footer remains visible in AX and must not become the modal target.

The eighth local model request failed before generation with native `chunk bound exceeded`; its original prompt is 82,181 bytes. The worker's 8192-token/context checks are unchanged. The old model provider contained a complete recursively embedded `model_selector_capture` (70,279 bytes in the host JSON serialization). Those complete private records remain in the journal. Only the model projection replaces the embedded historical capture with its original digest and explicit reference facts.

Inputs are explicit runner arguments: complete task directory, exact saved-target settings, and the failed request's original native `prompt.txt`. Their bytes and hashes are checked before and after. The original native prompt hash is `29a8130f5c40727be911eff9b59ff588cd088ad79936bfbbf40cc164cac0850d`; its controller source hash is `bd6dad55825a703b7dccd76e3b1375d2bf9602eddfd189088e100e7370878820`.

## Production boundary

`NativeXiaomiSkuPage` reads the actual complete pixel/AX pair for the pinned installed Xiaomi profile and immutable one-unit white AX3000T preview owner. It verifies the complete modal structure, explicit variant/method/quantity/price roles and image regions. It offers only the real modal footer `n17`, path `0/18`. Background purchase/cart footers, the modal cart button, method chips, editable quantity, ambiguous second modals, and labels such as order submission do not acquire action authority.

The known unit price is not a confirmation total. The existing protocol gains an observed-SKU entry branch; it does not manufacture a reviewed before/after route. A new local model must choose the one offered footer. The original action gets its existing eight-second deadline. Before dispatch, a private Service callback uses the unchanged complete observation pipeline to capture a new paired PNG and native census inside that same budget. Its private publication is tied to the same controller, task, background object, original ActionGuard, observation, request, drained workers, and original deadline.

This callback deliberately retains the original Service `current`, Graph, Bitmap, and NodeRefs. Its fresh Graph is closed; the fresh Bitmap is recycled by the existing product-finally path; only the fresh evidence files survive. The normal `expected == current` gate, final full-AX comparison, window checks, original NodeRef/ancestor refresh, installed identity, cancellation, and one-use action claim remain in place. A fresh read cannot silently replace the model's action frame. Events on this business display or unknown displays reject the publication before claim/effect; unrelated physical-display 0/1 events do not enter this tracker. This is not an overall claim that all concurrent human-main-screen scenarios have been tested.

The guard accepts only the actual private publication, checks the new complete page and protected selection/footer pixels against the original, and retires its event tracker on every close/failure/handoff. Repeated read/offer/effect, stale/foreign publication, aliases to original resources, or expiry do not extend the deadline or retry input. An actual returned and drained effect preserves its exact one-use receipt across Controller await/finally. Only that receipt can open the existing 13-second transition window. The next real complete frame is captured as an unverified destination. It has no confirmation proof, total, purchase action, or success claim. A real confirmation-page reader still requires that next phone page.

## Qualification and host ports

The formal v159 JAR reproduces capture-only SKU behavior and the recursive model context. The candidate executes the actual reader, protocol, `Session.previewDomain`, private `LocalTaskController.prompt`, production visual projection, and private Service resource/close/event functions.

The complete actual seven-event native input is pinned separately and is semantically identical to the unchanged production reprojection. Android and host JSON serializers produce different byte representations; the test does not pretend its reserialization is the original native byte stream. With the same full history and actual new SKU target, the candidate projection is 14,702 bytes. The empty-history private-prompt fixture is 11,218 bytes. Byte reduction is not a claim of exact tokenizer acceptance: the unchanged real native guard still decides on the next ordinary task.

Host-only boundaries are explicit:

- Archived Domain/current state is a read-only prompt input port. No Session action admission, Binder effect, or Android currentness is manufactured.
- ImageIO decodes the unchanged original PNG. Negative pixel fixtures are authored in-memory controls, not edited originals.
- `android.graphics.Rect` is an integer geometry port. `android.graphics.Bitmap` is a resource-only port for `isRecycled`/`recycle`, with no drawing, screenshot, or real Android-pixel implementation. No production classes are shadowed.
- The private Service resource tests enter after the live Android admission boundary using explicit ownership/reference-state ports. They execute the actual retained-snapshot transfer and product close, verify original `current` and Graph/Bitmap retention, reject resource aliases/replaced current/double transfer, exercise the incomplete private callback, and exercise actual event/deadline/tracker retirement. They do not execute the Android screenshot pipeline, create a live action permit, or invoke an input API.
- Later-frame controls, wrong highlights, wrong color/model/quantity/price, obscured footer, duplicate modal, stale image, and copied outcome mutations are clearly authored counterfactuals.

The candidate qualification is 22 cases / 494 assertions; the formal baseline is 3 / 381. Fixture reconstruction and cases overlap, so these counts must not be added as independent coverage. All 113 original task files, saved settings, and original native prompt remain unchanged. Full production javac compiled 301 Java sources before the final test-only serializer adjustment. The final regression reuses that exact complete JAR and also supports the final integrated JAR.

## Exact final-JAR invocation

The integration owner supplies the final source and final complete compiled JAR. The remaining fixture arguments below remain fixed; the output directory must be fresh.

```text
/usr/bin/python3 -B FINAL_SOURCE/tests/xiaomi-sku-actual/run_host.py
  --source FINAL_SOURCE
  --compiled-app FINAL_COMPILED_APP_JAR
  --out FRESH_OUTPUT
  --baseline /home/qq/hepta-razr-20261207-6a4173/integration159/build159-r1/compiled-app.jar
  --fixture /home/qq/hepta-razr-20261207-6a4173/task155-originals/95e8f2903eae499d83ce54816e0370c3-r1/exact-task-originals/files/control-tasks/95e8f2903eae499d83ce54816e0370c3
  --settings /home/qq/hepta-razr-20261207-6a4173/saved-targets158-mobi-r1/settings.json
  --native-prompt /home/qq/hepta-razr-20261207-6a4173/model159-audit/95e8f2903eae499d83ce54816e0370c3-20261208T114157Z/xiaomi-failed-request-diagnostic-r1/raw/files/runs/fec79393bddf4ed9b5cafcef8b713d93/vlm/fbc9d35d55f34534962fa3c839b8509f/prompt.txt
```

Final gate name: `xiaomi_sku_entry`. The runner performs no device operation, model inference, network request, order, or payment. Prior failed qualification outputs are retained; this runner never overwrites them or retries an input.
