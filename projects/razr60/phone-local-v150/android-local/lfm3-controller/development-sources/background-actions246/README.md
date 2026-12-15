# Hepta Razr background commands — complete product 246

Version 246 integrates fixes observed during real phone tests of product 245. It is built from the complete pinned production source, not a replacement-class overlay. Hardware remains the Razr Snapdragon 8 Elite, with the existing phone-local GenieX 0.13.0 / LFM3-1.7B HTP path. This source publication does not claim successful phone business tasks.

## Changes and reasons

1. When the original command explicitly names exactly one installed App through the existing bounded leading-clause grammar, the phone resolves that installation directly. Product 245's local model had correctly recognized the calculator but refused the routing request because it confused subsequent task requirements with App availability. Version 246 records the deterministic choice as a separate `EXPLICIT.json`; it does not fabricate a model response. Unspecified or ambiguous targets keep the existing local model selector. All App tool decisions still require real local model requests and the original action ownership checks.
2. A missing or obsolete accessibility root, child, or pre-claim target path discards the entire changing observation within the existing bounded session. Real foreign package/window ownership remains a hard failure. The action dispatch and single-use claim implementation are unchanged. This addresses the actual Notally root disappearance after opening a new note, and the Xiaomi homepage child disappearance before the first tool round.
3. The retired-window parser accepts the exact Android animation-prefix form seen in the complete saved Xiaomi window census. No arbitrary prefixes, unknown ownership, display disagreement, or duplicate fields are admitted. The old parser's rejection had stopped cleanup before any task removal.
4. Ordinary launcher aliases are supported with a fresh, typed alias-to-real ActivityInfo relation. The public launcher alias remains the dispatched entry. Package, full UID, APK/signature/version, intent, original/real components, task Binder, parent, display, and launch-cookie checks remain bound to that relation. Saved JSON cannot manufacture a live relation. This addresses four actual installed Apps omitted from the prior catalogue.

## Source and build boundaries

`SOURCE-PLAN.json` binds each of the 16 new production source files to its exact product-245 preimage and candidate bytes. The cumulative build contains 22 declared patches relative to complete product 240. All 385 production Java sources are compiled together. There are 1,745 resulting classes; 91 differ from the complete 240 baseline and 1,654 remain byte-identical. The two previously qualified PR122 native library changes are inherited unchanged from 245. No new network permission or external model provider is introduced.

`GeneralAppSession` is now an explicitly declared source change. Its DispatchGate, DispatchClaim, Operation, and the complete action/observation/confirmation/cleanup suffix remain byte-identical to the prior implementation. The build no longer mislabels Session as an inlined-constant-only change.

The full build output is `/home/qq/hepta-2817368e-integrated246-r1/build-r1`. Its complete JAR has SHA-256 `ac4d2f6d6efb948b9a632e2e59daf1cda499f637bef3352ec062582ad4397682`; the unsigned APK has SHA-256 `e65f3526fba1332d372bb28e8dd238f2121f25aa2a3946d3c52a21aa64dfa02a`. Detailed final qualification and signed/installed status are recorded separately in `VALIDATION.json` as they are observed.

## Validation interpretation

Final regressions use the complete product JAR and compile only test fixtures. They cover explicit routing and its HOST consumers, the original selector, root/child freshness, launch bounds, launcher-alias lifecycle and dormant history, saved window grammar, foreign-window and detached-HOME handling, ordinary cleanup, and the prior retirement suites. Saved phone traces are distinguished from authored framework fixtures.

HOST regression success is not phone business success. Calculator 245 did not open a business target; Notally 245 accepted one new-note click but did not write the requested content; Xiaomi 245 did not complete its first observation. Those results remain failures after their resources are recovered. Version 246 requires fresh independent background phone runs and original local inference receipts before any completion claim.

The HOST routing and monitor consumers in this publication are part of the change and must be deployed together. Original private phone observations, App data, credentials, signing keys, and compiled artifacts are not included in this source publication.
