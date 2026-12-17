# Ctrip zero-padded date-strip regression

The original Ctrip155 task `3beaa11f50ea4097b1e6901743c432c0` made one query for the observed 2026-12-08 form while its immutable goal remained 2026-12-12. Its first post-query frame (`ba55c7d39d7a4922a0e95de428def9e5`) contains the complete Beijing–Shanghai result header, five consecutive date cells (`12-08`, `09`, `10`, `11`, `12`), and no complete flight card. The old literal-day expression rejects `09`, so the existing Session cannot complete that query transition. The next full frame is the recognized login prompt; without the earlier query/result-date proof, the existing once-only return is unavailable.

The production change admits `01`–`09` in the day-only branch. It retains the original text as evidence and leaves all exact date roles, ancestor membership, cardinality, full-date, row, real-calendar continuity, query-year and owner/date gates unchanged. No Session, timeout, action permission, model, or completion code changes.

## Scope of the replay

The runner uses the original complete exported 237 task files without modifying them. It pins the failed result and the separately read saved-settings bytes. The actual production preferences decoder, automatic target resolver, authorization and Selection reproduce the archived fingerprints. Nine complete PhoneObservation records and their persisted AX pairs reconstruct production Frames; the complete Frame evidence must equal its archived producer evidence.

It then calls the existing Session with the six original model decisions and the recorded durable accepted/dispatched/stale outcomes. The installation reader and journal are explicit host ports. Android worker scheduling, live NodeRef validation, live dispatch, inference, UI and cleanup are not executed. The boolean outcome consumer is exercised; the test does not pretend to re-run Android guard handoffs.

On frozen155, the exact original rejection and still-pending query are reproduced. With the candidate, the first original result frame completes the same query within its unchanged 45-second deadline, records 2026-12-08, and the later actual login frame offers only the existing observed `n0 返回` control. Neither frame qualifies as the requested 2026-12-12 flight result; no fare is created. A separately labelled host-only unentered/stale return proposal checks that its existing shared once budget is not refunded.

Counterfactual reader-only frames test invalid zero/day text, legacy unpadded text, duplicate full dates, nonconsecutive dates, changed route/owner, incomplete collection, mismatched parent, non-clickable ancestor and row/overlap refusal. Those mutated reader fixtures are explicitly synthetic; they are never labelled as the original AX pair or submitted to the actual Session replay.

## Run against a complete final application JAR

```sh
python3 -B SOURCE/tests/ctrip-date-strip-literal/run_host.py \
  --source SOURCE \
  --compiled-app FINAL_COMPILED_APP_JAR \
  --baseline-app /home/qq/hepta-razr-20261207-6a4173/integration155/build155-r1/compiled-app.jar \
  --out FRESH_OUTPUT_DIRECTORY \
  --task /home/qq/hepta-razr-20261207-6a4173/task155-originals/3beaa11f50ea4097b1e6901743c432c0-r1/exact-task-originals/files/control-tasks/3beaa11f50ea4097b1e6901743c432c0 \
  --settings /home/qq/hepta-razr-20261207-6a4173/saved-targets155-original-r1/settings.json
```

Toolchain paths are the already-qualified AI395 JDK17/API36 and JSON/OCR dependency locations. Test class files are checked not to shadow production or Android classes. The first qualification compiled all 300 production sources: frozen155 27 cases/225 assertions; candidate 28 cases/272 assertions. Both comparisons are expected-pass reports (baseline reproduces the known refusal). Every original input and all 237 task files remain byte-identical.

A fresh phone task is still required to verify real navigation and the requested date, route, flight and fare. This host result is not a business success claim.
