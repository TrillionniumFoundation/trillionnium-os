# Actual 118 Ctrip archive verification

This is a HOST-only consumer of an already retained archive. It creates no live
Session, guard, broker scope, permit, phone operation, model request, or input.
It must not be used to recover a lease, replay an action, or authorize a payment.

The actual phone archive has not yet been produced. No Ctrip business pass is
claimed by this work. The 185/185 HOST regression belongs to a separate completed
test run and is not evidence that a Ctrip task has finished on the phone.

## Fixed implementation and input boundary

The consumer is bound to the actual signed 118 APK
`ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3`, compiler
manifest `91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306`,
and the newly compiled SDK
`fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92`.
There are no production source changes in this directory.

`SOURCE-INVENTORY.json` is the actual read-only host receipt that joins the
reviewed Session/provider/goal/controller/ActionDecision source bytes to the
118 compiler manifest. The complete main classes reviewed are:

| Production class | Bytes | SHA256 |
|---|---:|---|
| NativeAppSession.java | 239091 | `80b20cd5d78ea65cbd324e1bb438f296081e75b3809db6109539f6ce39189157` |
| NativeCtripFlightPage.java | 79754 | `ef58c4abe28cfa31594be065687e64a3584cca2bc97b2906fbdbdfc2c7cc68e4` |
| NativeAppGoal.java | 41690 | `51a683bbd589fc9e43cce0c71cad70c4c23942a9b4def08c433fcacb744af645` |
| NativeAppEvidence.java | 25564 | `b51c0976b2e3fffb4f4d66651ec4b2b65599d99836c095d838aeb4c2b2c467bd` |
| NativeAppDomain.java | 25678 | `85c5bce149c7f93de10305c5f25b68d04eb55d76eef7132516572890655a0e51` |
| TaskCompletionGate.java | 72774 | `3e536b40019ebb9ee00bf71b126cdcd01d1e8a32e60f97a998885afa1f4846e7` |
| LocalTaskController.java | 376832 | `480acf064b50b738f24821527495e90aead65b3e1d7c03bd28ef8e7283176381` |
| ActionDecision.java | 29252 | `a69f89eb9d3c8e56468194dc71d64a6f71f49d24e936e93f2f12dc62f5ede3ee` |

The raw input format is the existing
`hepta.ordinary-original-three-app-collection.v2` collector output, plus its
exact original ordinary-session state. Every task/runtime file must be a whole
regular single-link file listed with its exact local path, remote path, byte
count, and SHA256. The full file/directory membership and total byte count must
match. Duplicate JSON keys, missing/extra files, symlink paths, changed owners,
different APK/source, another target user, and physical-input claims are refused.

The current explicit-date OWNER is supported. A future relative-date archive
requires a separate explicit `DeviceDateBasis` join; this consumer refuses it
instead of substituting the HOST clock or manufacturing a year.

## What is actually persisted

| File or field | Producer | Historical relation to verify |
|---|---|---|
| `task/owner.json` | LocalTaskController | Exact original owner bytes and authorization; no rewrite |
| `native-app-binding.json` | NativeAppSession constructor | Immutable task, target, installed profile, selection, goal, generation, and display |
| `native-app-frame-<observation>.json` | Controller `awaitObservation` | Original full ordinary observation saved before provider/transition checks |
| `native-app-page-0001.json` etc. | Session `observed` | Full source frame, provider output, current domain and progress snapshot |
| `step-XX-model-0.json` / `-1.json` | Controller callback | Run ID, complete raw model text, original owner hash and observation ID |
| `step-XX-budget-N.json` | Controller prompt builder | Exact supplied grammar schema/hash for the ordinary model attempt |
| `step-XX-action.json` | Controller after real service outcome | Actual model run/action, accepted/dispatched/stale, action execution and authorization |
| `native-app-attempt-XX.json` | Session beforeModelAction | Durable pre-effect reservation, shared ordinal, step and original frame |
| `native-app-outcome-XX.json` | Session modelActionOutcome | Same reservation plus exact **raw-byte SHA256** of the durable step-action record |
| `native-app-retired.json` | Session retire | Domain retired before background teardown; no pending action; final candidate and complete transitions |
| `background-cleanup.json` | Controller after actual BackgroundSession close | Complete actual cleanup response retained unchanged |
| `task/result.json.completion_evidence.terminal_native_completion` | TaskCompletionGate terminalNativeCheck | Full terminal Session evidence embedded in final result; no standalone native-terminal file is written |

The controller's `history` JSONArray is an in-memory prompt input. It is not a
separate complete durable history file. A verifier must join the original
per-step and native journal files; it must not infer a history from screenshots
or from the final summary.

## Two legitimate year/date chains

### Ordinary native calendar round trip

The model clicks the current FORM's date control (`inspect_departure_year`).
The actual following CALENDAR must contain an admitted month title for the
FORM's observed month. That title supplies the year. The proof explicitly says
`owner_year_used_as_observed_value=false`.

The model then issues the admitted `return_from_calendar` Back. A new actual
FORM must show the same month/day. The `proved_departure_date` follows from the
observed title plus the returned FORM. A title alone does not prove date
selection or a query.

### Typed projected calendar selection

The production controller requires a lossless projected calendar image and a
single `calendar.read_days` model transcription. The private requested day is
selected from that transcription only after the complete current observed grid
and source binding have been checked. A model rectangle/date echo is not date
evidence.

The archive must retain and join all of:

1. `native-calendar-date-offer.json` and its original native calendar inspection.
2. `native-calendar-model-registration.json` and the actual accepted VLM request.
3. `native-calendar-fresh-read-attempt.json`.
4. `native-calendar-permit-attempt.json`, including the fresh publication and
   the complete protected-pixel comparison receipt.
5. `native-calendar-input-attempt.json`, bound by the exact permit byte hash.
6. The real `step-XX-action.json`, authenticated platform request/reply strings,
   single down/up pair, drained worker, and original unchanged action deadline.
7. `native-calendar-selection-frame.json` and
   `native-calendar-selection-evidence.json`, confirming a new actual FORM
   after the input pair, within the original freshness/deadline limits.

The typed model registration consumes the same Session ordinal budget, but it
does **not** write an ordinary native-app-attempt/outcome pair. The consumer
accounts for that distinct registration explicitly; it does not invent a pair.

The actual source stores the new FORM under the fixed selection-frame filename.
It calls `Session.observed(after)` directly and does not create an ordinary
`native-app-frame-<id>.json` alias. The original provider replay hardcoded the
ordinary filename. `provider-candidate-r2` fixes only this source selection:
the fixed typed original must match the complete selection publication,
observation, task and byte hash, and an ordinary file for the same observation
must be absent. Conflicts and missing originals remain refusals. The old helper
and the complete inverse are retained.

Protected-pixel comparisons and original private-object/liveness checks remain
facts from the pinned production producer. This data-only consumer does not
claim to recreate a live callback or rerun Android's input isolation. The final
outer installed-source and physical-screen evidence is still required.

## Query and terminal conditions

The proved target date must be the date of an actual model-issued
`query_observed_form` transition from a complete FORM to RESULTS. Its outcome
must point to the exact original step-action bytes. The first result date strip
must show the queried date, and the final current result must still show it.
The displayed strip resolves a year only from the already proved actual query
date, within the production bounded date window. Role names such as 当天 never
supply selection or year authority.

The public result is `hepta.native-ctrip-displayed-flight-result.v1`. Its current
frame/cards must equal the original provider and current-domain result. Cards
remain displayed economy quotes: taxes/final checkout availability and a
market-wide lowest fare are not inferred. A return from LOGIN to FORM explicitly
ends without the target result; it cannot be qualified as a completed query.

Completion additionally requires one actual model `done success`, the same
final stable frame/window, a retired domain with no pending/invalid state,
the same owner/target, known background cleanup, a real normal-zero model-worker
exit/receipt, and the final installed/scope/owner rechecks. The native terminal
contains a strict fourteen-field profile-cleanup projection, including the
actual final window's owned task in the strict eight-field task rows.

`CtripHistoryFacts.java` calls the unchanged actual118 production
`ActionDecision` parser and the **pure static** cleanup field consumers. It
constructs only historical ProfileTarget/WindowOwnership values, as the
existing provider replay already does. It does not construct NativeAppSession,
BackgroundSession, a lease, a guard, or an action permit. Optional returned-leaf
diagnostics are validated by the actual BackgroundSession consumer before the
fourteen authority fields are compared; arbitrary diagnostic stripping is not
accepted.

## Native-model validation and execution order

Run the unchanged actual-SDK `VlmReceiptReplay` for a VLM archive, or the
unchanged original096 text-model validator closure for a text archive. The text
path imports the pinned NotesReceiptReplay driver only to load its exact
`modules()` and `ClosedOriginalReader` closure. It does not invoke the Notes
workflow or its original command entry point. Complete prompt/tokenizer,
grammar, runtime/offload, request and worker-exit checks stay unchanged.

For VLM, every recorded model attempt, including a rejected formatting attempt,
must match one complete actual serial native request. The typed calendar
callback must also match the original app and delivery receipt hashes, model
crop, grammar and immutable prompt. Matching raw text alone is insufficient.

Recommended sequence, all with create-only independent outputs:

1. Validate the original raw collection and session state.
2. Run the actual118 SDK provider replay with the typed original-source fix.
3. Run the actual118 SDK VLM replay, if applicable.
4. Run `CtripHistoryFacts` against the same archive and SDK.
5. Run `CtripHistoryReplay.py` with explicit SHA256 pins for the collection,
   state, provider proof, facts proof, and VLM proof where applicable.
6. Consume the trusted HOST execution/code-source evidence and then the separate
   current installed APK/source, ordinary Start, physical-screen preservation,
   and outer release evidence.

The final Python result schema is
`hepta.actual118.ctrip-original-history-replay.v1`. Even a successful history
join retains `business_qualified=false`,
`trusted_host_proof_execution_join_required=true`, and
`installed_source_start_outer_cleanup_physical_history_join_required=true`.
These are required joins, not optional annotations. A caller must not promote
the result from a `passed` boolean alone.

## Verification status

The original source and complete field relationships were read from the fixed
118 compiler tree. The final SDK facts helper, including actual production
cleanup diagnostic consumption, compiled and passed its pure linkage check in
job `1a23cb3a4fa-e37d-5c61` (authoritative success, exit 0, complete and durable
output). The provider compatibility patch preserves a
whole-source inverse and has focused tests over the real compiled resolver:
two supported original-source paths, conflicting originals, wrong hashes,
missing selection, foreign task/observation, wrong record name and unverified
selection. Its first test attempt hit the HOST `/tmp` disk quota before the
first assertion; that failed receipt is preserved. The dedicated retry uses a
private temporary directory under this work's own HOST root. That unchanged
compiled resolver passed all ten cases in job `1a23cb2c61f-e37d-5c53`
(authoritative success, exit 0, complete and durable output). Two earlier
unknown launches remain unknown; their absent system and user service
observations are preserved separately.

Thirty local integrity/date tests passed. They cover complete file membership,
duplicate keys, hardlink/symlink refusal, owner/source/user/physical-input
mismatches, calendar year boundaries, leap days, malformed date strips and
type-sensitive equality. They do not constitute a synthetic Ctrip task pass.

The final actual compilation/test receipts and pending real-archive status are
listed in `CHECKPOINT.json`; no old failure or unknown launch is overwritten.
