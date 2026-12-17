# Permission pair / recent census initialization regression

This suite uses the full production application jar and the existing
`profile-finishing-recent-init` Android IO ports. It does not contact a phone,
construct a production refusal, replace a production class, or grant input.

The production permission proof is created by its ordinary complete-chain
verifier. The tested disagreement occurs after a complete recent row has passed
its exact task, user, UID, parent, display, affinity and launch checks: the
current retained TaskInfo pair has independently verified its same-task system
permission page while the raw recent row still contains the proven requester
ActivityRecord. The row is discarded. A replacement must complete the original
physical/history and retained-owner checks within the original deadline.

The captured Ctrip153 terminal identifies this exact producer source location
(`OwnedPair.requireRow`, activity-chain check). Its original raw recent string
was not saved. These are explicitly authored mechanism fixtures, not a claim
that the first device row was reconstructed or that the next phone run passed.

## Run

Use a full candidate jar and the unchanged version153 full jar as baseline:

```sh
python3 -B tests/profile-permission-pair-recent/run_host.py \
  --compiled-app /absolute/candidate/compiled-app.jar \
  --baseline-app /absolute/version153/compiled-app.jar \
  --android-jar /absolute/android-36/android.jar \
  --json-jar /absolute/json-20240303.jar \
  --java-home /absolute/jdk-17 \
  --out /absolute/new-qualification-directory
```

The runner executes baseline, candidate, the unchanged 38-case full-reader
regression, and the accepted preparation-state regression. It records exact input hashes, refuses test/production class
overlap, and requires that inputs remain unchanged.

The added cases cover valid strict proof creation, coherent permission samples,
the mixed-row refusal, missing proof, the unchanged ordinary history reader,
original APP_READY/no-effect read admission, a fresh successful replacement,
one shared lifetime budget across request kinds, second-refusal behavior,
actual retained token/cookie/UID/display changes, cancellation, original
deadlines, unknown/foreign/finishing/incomplete rows, and physical escape/focus.

The accepted-state tests run the real full reader with explicit Android IO
ports and the actual broker accepted-read consumer. They first obtain a real
PERMISSION_PENDING result from the owner, then verify that a fully accepted
replacement's APP_READY state supersedes it. A replacement with a verified
permission page remains pending. The tests retain the original complete read
count, lifetime retry budget, deadline, final framework/owner guards, and broker
physical-audit identity/projection checks. Synthetic invalid consumer records
are identified as negative inputs; they do not stand in for a successful
permission proof or an authenticated socket request.

A successful host report does not prove Android Binder lifecycle, real screen
concurrency, or a completed flight query. Those require the ordinary in-app
phone task and its independent terminal/goal evidence.
