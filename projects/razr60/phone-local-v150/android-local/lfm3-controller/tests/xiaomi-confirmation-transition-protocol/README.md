# Confirmation transition: preserve the original two-read interval

This is an isolated protocol candidate based on integration162 `38448fdac9d7c038066a76cf5ad093256c9c06b5`. It changes one production class, `NativeXiaomiOrderPreviewProtocol`, and adds a pure protocol test. It does not add a confirmation-page reader or change the current Session/Domain/Service paths. No phone operation or model inference is performed.

## Existing gap reproduced without inventing a page

The original first `inspectConfirmation` call invoked `sealTransition`, which cleared the original pending Offer. The Session's existing `pendingObservationDeadline` delegates to `pendingDeadline(originalOffer)`, so a second pending observation could no longer use that original Offer. Separately, the original candidate API required the current time to remain inside the navigation's thirteen seconds; that interval cannot serve as the later model-done/fresh-observation interval.

The host baseline reproduces both conditions using explicitly authored protocol values. It also records the existing distinction between a captured timestamp and publication time: an old first read captured within the interval could be published at the end without an explicit publication-time check. These cases are not observations of a real checkout page.

## Narrow state changes

- The first recognized confirmation read is accepted only after the same returned navigation and before its original deadline. It enters `AWAITING_CONFIRMATION_READ2` and retains the exact pending Offer, model run, action receipt and deadline.
- The second read must have a distinct observation, be captured after the first read was accepted, retain the same confirmation window and complete value set, and be published before the original deadline. It seals that original transition and only then clears pending state.
- A `ConfirmationSeal` is issued only by that live protocol instance. It records both original frames, the exact returned navigation and the original deadline. Serialized evidence is not a constructor or an authority source.
- The existing immediate `candidate(Frame, now)` path remains inside the original thirteen seconds and becomes one-use.
- A separate `recheckConfirmation(seal, freshPage, now)` accepts one genuinely later read under the unchanged original task and lease. It requires the held seal, same owner/task/profile/window/rotation, distinct later observation and unchanged confirmation values. It creates no action and restarts no navigation timer.
- Only that exact held `FinalConfirmationRead` and its exact current frame can produce the later one-use candidate. Refusal and retirement revoke the retained protocol state. The candidate still reports that terminal owner, worker and cleanup checks are required.

The sixteen original identity fields remain bound. Unit amount and checkout total stay separate. Quantity one, one line item, the observed white AX3000T variant, CNY and the owner's cap remain mandatory. No cart, submission or payment target becomes available. Existing enum ordinals are preserved by appending the new state.

## What remains deliberately unconnected

The current `NativeAppSession.advancePending` still calls `captureUnverifiedDestination` for an actual SKU navigation. Unknown destination pages still produce no confirmation total, no next action and no success claim. This candidate does not change that path. A real confirmation page has not yet been captured or qualified.

After actual confirmation originals become available, the minimum connection is:

1. Add a reader that proves the observed model, selected variant, quantity, line-item count, currency, unit amount, complete displayed checkout total and stable complete layout from the current owned Frame/PNG/census. Missing login/address/total or an unknown layout remains a refusal. Neither a detail-page unit price nor the historical SKU price can fill a checkout total.
2. In the existing `advancePending` order-preview branch, route only a recognized complete confirmation to `inspectConfirmation`. After the first read keep the original Session pending Attempt; the existing `PendingObservation` uses the same retained Offer and deadline. Only after the second in-interval read seal may the Session complete that transition. During read two, model planning stays blocked by the existing pending-state gate. The unknown-destination branch remains unchanged.
3. Build a read-only model view from held seal evidence. Do **not** call the one-use candidate method while merely building the Domain or prompt. Once the model selects done, its normal fresh observation must pass the same full-page reader and the existing full-tree/window/profile comparisons, then use `recheckConfirmation`.
4. Consume the typed final candidate only in the existing completion path, with an observed-value `display_summary`, the original `SuccessClaim`, native-exit proof and terminal background cleanup checks. Do not extend the navigation interval to cover model time, replay the navigation, reconstruct a seal from a saved JSON file or let a previous frame stand in for the new final read.

This is a design for later wiring, not a claim that those Session changes already exist. Leaving a checkout visible to the user would also require a separate product decision: the current background terminal contract requires its owned display to be released.

## Test boundaries

`ConfirmationTransitionProtocolHostTest.java` uses visibly authored hashes, observation identifiers, times and amounts (unit 163.00, total 171.00). Those amounts are deliberately unrelated to the real historical SKU price. Tests exercise the actual compiled production class through its package API. Reflection invokes the new API for baseline compatibility; it never writes private state or constructs a seal/final-read object.

Coverage includes the first-read pending bug, original thirteen-second boundary, wrong Offer/run/action/receipt, distinct ordered reads, all sixteen owner fields, window/rotation/total/layout changes, private issuer binding, revoked or foreign seals, later read under the original task/lease, exact current frame, one-use consumption and immutable result evidence. No Android platform port is needed. The original 247 test files remain unchanged.

The first qualification's failed constructor assertion is retained. Java 8 emits a synthetic package bridge for an enclosing class to call a private nested constructor; the corrected test verifies the single declared private constructor and the exact non-public synthetic bridge shape. The production source did not change for that test correction.

## Host runner

```sh
/usr/bin/python3 -B /home/qq/hepta-razr-20261207-6a4173/confirmation163/source/tests/xiaomi-confirmation-transition-protocol/run_host.py \
  --source /home/qq/hepta-razr-20261207-6a4173/confirmation163/source \
  --out /home/qq/hepta-razr-20261207-6a4173/confirmation163/final-jar-EXAMPLE \
  --baseline /home/qq/hepta-razr-20261207-6a4173/integration162/build162-r1/compiled-app.jar \
  --compiled-app /ABSOLUTE/PATH/TO/COMPLETE/FINAL/compiled-app.jar
```

Without `--compiled-app`, the runner compiles all production Java sources before running the baseline and candidate. For a final integration, keep the exact formal162 baseline and use the integrated full source/JAR plus a new output directory. It preserves argv/stdout/stderr, checks source and JAR hashes and rejects production class shadowing.

## Frozen qualification

All 304 production Java sources compiled unchanged. Formal162 baseline: 9 authored cases / 29 assertions. Candidate: 44 authored cases / 146 assertions. The final test uses the identical production JAR from the full compilation; only its Java 8 constructor-bridge assertion changed after the retained initial failure. No platform IO port, phone action, model inference, page-reader positive or business success was introduced.
