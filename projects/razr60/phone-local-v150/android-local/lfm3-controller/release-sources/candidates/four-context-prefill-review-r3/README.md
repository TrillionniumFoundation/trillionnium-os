# Four-context prefill evidence review

This offline reader reviews four original sequential exports: **CPU1, HTP1, HTP2, CPU2**. It invokes no model, network or Phone operation and does not change any runtime configuration. It does not certify application accuracy, hardware counters, actual KV contents, or task completion.

## Inputs and admission

Supply four distinct directories from the same installed APK and native closure. Each needs all ten original files:

- `app-receipt.json`, `native-result.json`
- `prompt.txt`, `system.txt`, `formatted-prompt.txt`
- `formatted-input-ids.le32`, `prompt-evidence.json`
- `prefill-logits.json`, `prefill-logits.f32`
- `raw-text.txt`

Every file must have a complete byte-length and SHA256 pin. The reader opens canonical regular files without following symlinks, reads all bytes, verifies full hashes and checks stable file metadata. It never reconstructs absent bytes from receipts. The logit export must be exactly **1 × 248320 little-endian float32 values**, all finite. The formatted token-ID export must contain all 124 original uint32 IDs. Missing bytes cannot be reported equal.

The contract fixes Qwen3.5-4B Q4_0, its original model revision/full hash, diagnostic runner and SDK/tokenizer revisions, saved NPU/8192/4 configuration, 64 output tokens, 120000 ms timeout, greedy sampler including `set_fields=255`, and the original Hexagon MM/FA/FWHT configuration. It checks the original App/native completion and all eight SDK statuses, no fallback/retry/cancellation, full input hashes and embedded receipt equality. Every original status and exit that can be read is retained even when admission fails.

Actual `n_batch` and `n_ubatch` must be observed and equal across all four requests. A real CPU/HTP difference is a refusal; the tool never substitutes a presumed default. Full prompt, system, formatted prompt and token-ID bytes must be equal across all four runs. Template and runtime hashes must also agree.

The four request IDs must be distinct and original App wall times must establish the requested order. These checks are not independent proof of non-overlap or of KV reset. Owned-once and the SDK remain the fresh-context contract. Actual KV contents, the forward call's internal context, and the SDK-returned optional chat-template grammar structure are not independently observed by this reader. The App's explicit grammar is disabled; that does not prove the unexported SDK grammar structure was empty.

## Exact original formulas and thresholds

This revision uses the original `log_probs`, `divergence`, `metrics` and `engineering_gate` function bodies. The policy reader verifies their AST projections against fully read source files; it does not execute the original comparison scripts. Production inputs must bind these exact originals:

| Original | Bytes | SHA256 |
| --- | ---: | --- |
| Metric implementation | 12426 | a71b2cca245de90d1c39081f1daac146e33f5a5dbd6462017aa21251f82806bb |
| Mixed-product gate implementation | 23520 | b7a8a4bfc91d258145341d6ac0ed2f70ade2699b4447bdf7389e95196043384d |
| Historical five-case result | 20827 | 46e3a7943e356fc23d54d9cfd286e653f3394e84c9b67fb3d309f9d8cea134f2 |

The six thresholds are unchanged, and the policy must supply all of them:

| Gate | Original threshold |
| --- | ---: |
| Maximum absolute error | ≤ 0.5 |
| Relative RMSE | ≤ 0.02 |
| Cosine similarity | ≥ 0.999 |
| Jensen–Shannon divergence | ≤ 0.001 |
| Top-1 equality | Required |
| Top-10 overlap fraction | ≥ 0.8 |

These are the original uncalibrated, fixed-prompt engineering triage gates. Relative RMSE is sqrt(sum((y−x)²)/sum(x²)); a zero reference returns 0.0 for zero difference, otherwise null. Cosine returns null when either norm is zero. The gate rejects those undefined normalized values. Jensen–Shannon uses stable natural-log softmax. There is **no clamp of cosine or JS roundoff**. Top-k ties use ascending token IDs, and overlap divides by min(10, vocabulary). Additional signed bias, centered RMSE, both KL directions and exact-value equality are reported without changing admission or thresholds.

The policy contains schema `hepta.prefill.original-policy-binding.v2`, `input_kind`, `metric_source`, `gate_source`, `original_result`, `formulas`, `thresholds`, and `original_overall_predicate`. The pins, formula description and full historical policy must match. For real exports, the three original source/result pins above are mandatory. Missing originals remain a required-input refusal. Synthetic policies are accepted only with explicitly synthetic manifests and synthetic historical records.

## Four separate result domains

- **numeric_gates**: CPU repeatability, HTP repeatability and four directed cross-backend comparisons, each using all six unchanged original numerical gates.
- **generation_format**: every full raw output must parse as exactly one JSON object containing only `value`, with a non-boolean numeric value equal to 42. A result such as `{"total":42}` fails this field even if all numerical gates pass.
- **four_context_gate**: admission, all six numerical comparisons, and all four requested JSON objects must pass. Top-level `passed` is an alias only for this field.
- **original_overall_gate**: always `status="not_reproduced"` and `passed=null` for this four-run review. The historical five-case gate additionally required the htp16, htp31 and htp32 requested overrides to be observed. Those cases are absent here. Their historical values are never spliced into a new four-context PASS.

The historical result's original gate fields are retained as history, distinctly labeled by their source and input provenance. In that original result all five outputs were recorded as `{"total": 42}`, while both fixed prompt and evaluator requested `value`. That observation does not isolate a backend-specific cause; the optional SDK grammar contents were not independently exported. This tool's synthetic tests are not a replay of those five original generations.

## Manifest and execution

The manifest uses `hepta.four-original-prefill-exports.v1`, with `input_kind=original_exports` or `authored_synthetic_test`. It contains pins for `policy`, `metric_source`, `gate_source`, `original_result`, and four ordered `runs`. Each run supplies `label`, `case`, ten `files` pins, and `build_identity={version_code, apk_sha256, native_closure_sha256}`. Cases are `cpu, htp-default, htp-default, cpu`. Build identity is caller-pinned, not freshly read from a device by this tool.

```sh
python3 -I -B review_four_contexts.py \
  --manifest /absolute/INPUTS.json --manifest-bytes EXACT_BYTES \
  --manifest-sha256 FULL_SHA --policy /absolute/ORIGINAL-POLICY.json \
  --metric-source /absolute/ORIGINAL-METRICS.py \
  --gate-source /absolute/ORIGINAL-GATE.py \
  --original-result /absolute/ORIGINAL-FIVE-CASE-RESULT.json \
  --output /absolute/new-domain/RESULT.json \
  /absolute/CPU1 /absolute/HTP1 /absolute/HTP2 /absolute/CPU2
```

Output is create-only and must be outside all original export directories and distinct from every input. Exit 0 means `four_context_gate` passed. Exit 1 means admitted evidence failed numerical or generation-format gates. Exit 2 means input, policy or output refusal. No report grants execution, cleanup, retry or model replacement authority.

## Synthetic verification and source boundary

Run `python3 -I -B test_review_four_contexts.py`. The tests author complete receipts and full-size float32 arrays; they contain no private owner request, device identity or actual task log. The original 25 coverage cases are retained and updated for the exact original semantics. Eight targeted additions cover zero norms, unclamped roundoff against the original pure functions, unchanged thresholds, synthetic/original provenance isolation, historical total-gate separation, complete sampler/Hexagon binding, SDK status preservation and CLI format-failure exit status.

The production source review used immutable repository `TrillionniumFoundation/trillionnium-os` at `18f7edcdbf048087d34fb42cb1f7be23afc8c257`, under `projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current`: LocalModelEngine.java, the nonwarm-owned-cancel diagnostic worker/probe and prompt-evidence sources, model-profile.h, and the pinned GenieX API. This candidate changes none of those production files. Source/formula verification and synthetic regression do not establish a real four-context result; that remains pending original exports.
