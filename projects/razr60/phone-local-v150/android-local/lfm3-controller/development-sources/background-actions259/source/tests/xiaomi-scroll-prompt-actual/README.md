# Xiaomi actual scroll prompt regression

This host-only regression reproduces the real fifth-step prompt failure from preview157 task `ebb5c943a9674c02842890002cd8b0c0`. The task completed four model/action steps, then failed before its fifth model request. Its exact current detail page has 106 census nodes and 60 retained nodes; the valid vertical ScrollView `n0` is unlabeled. The original offered and actual direction sets are equal. The old prompt projection omitted this node because it selected only click/edit targets.

The candidate adds the current typed domain's detail/preview scroll target to the prompt's selected and required node sets. It does not change direction equality, node references, full-tree action comparison, action deadlines, effect counters, submit permission, or page readers.

## Evidence and fixture boundary

The test reads all 72 immutable original task files and the actual saved preferences JSON with SHA256 `881fda60f32753be11620f7682cd0c7ba9ef2c51a7d87cc73f4b782274ce26e2`. These are external private fixtures and are not committed. It rebuilds the original complete Frame and pixel receipt, checks the original PNG, preserves all 60 retained nodes, and verifies the production `LocalTaskController.completionFrame` hash equals the archived Frame hash. Automatic target selection, authorization, original owner, catalogue and current domain must reproduce their archived fingerprints.

Calling the actual private production `prompt` requires a Session-backed completion gate. A new Session lacks the original four live action capabilities. Therefore the test explicitly installs only the byte-equivalent archived current domain as a **host prompt-input port**. It does not install query/card proofs, attempts, effect outcomes, pending transitions, or a success claim. It does not qualify Session action admission. The prompt history is explicitly empty; the test does not claim the prompt text was produced on the phone or byte-identical to a nonexistent fifth prompt.

The only Android class port is `android.graphics.Rect`, with ordinary integer bounds/copy/value methods. No Hepta production class is shadowed. No device, model or input API is invoked.

JSON integer timestamps are restored to the producer's Java `long` representation on both sides of the publication comparison; the complete pixel receipt must still serialize to the exact original bytes. For an empty derived-label root whose compact JSON omits `child_text_root_signature`, the fixture applies the frozen Service's `baseNodeSignature` serialization to the original full census. It checks every stored nonempty root and every final bound node hash, then the complete completion-frame hash; no guessed or substituted signature is accepted.

## Acceptance

The unmodified final157 JAR must reproduce the exact original private-prompt exception. The candidate must reach the full production prompt and visual projection with only `n0`, its original blank label and the observed `forward`/`down` actions. It must preserve the required node through token budgeting, offer no click/type/launch/submit or success, and exclude the horizontal `n10`/`n23` carousels and cart/purchase footer. The unchanged domain still rejects missing, unknown, extra or foreign scroll directions and wrong node/observation/package/label. Original files and settings are hashed before and after.

These are actual archived input regressions. They do not establish a real phone scroll, a SKU page, selected color/quantity, an order-confirmation total, or successful shopping. Those require a subsequent ordinary virtual-display task.

## Run against a complete final JAR

```sh
python3 tests/xiaomi-scroll-prompt-actual/run_host.py \
  --source /path/to/final-source \
  --compiled-app /path/to/complete-final/compiled-app.jar \
  --baseline /home/qq/hepta-razr-20261207-6a4173/integration157/build157-r1/compiled-app.jar \
  --fixture /home/qq/hepta-razr-20261207-6a4173/task155-originals/ebb5c943a9674c02842890002cd8b0c0-r1/exact-task-originals/files/control-tasks/ebb5c943a9674c02842890002cd8b0c0 \
  --settings /home/qq/hepta-razr-20261207-6a4173/saved-targets156-visual-r1/settings.json \
  --out /path/to/new-qualification-directory
```

Omit `--compiled-app` to compile all production Java sources with the pinned API36/JDK17 toolchain. The runner leaves baseline/candidate outcomes, full process logs, source and immutable-fixture hashes, and a derived model prompt next to its result. It refuses an existing output directory.
