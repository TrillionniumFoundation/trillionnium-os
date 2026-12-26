# Worker shutdown: persistent HOST regression sources

These three original authored fixtures are copied byte-for-byte. They use Java carriers, clocks and an isolated executor. They do not load weights, invoke the native signal helper or operate a Phone. The App build never compiles this directory.

| Fixture | Original executed result | Scope |
| --- | --- | --- |
| NativeWorkerForceProofHost | 40 cases / 45 checks | Force receipt, identity, task/generation and repeated environment binding |
| OwnedWorkerForceHost | 9 / 56 | Cancellation ordering, total deadline, refusal without a bound force action, independent exit observation |
| WarmFinisherSubmissionHost | 11 / 181 | First close submission, 44-second endTask contract, duplicate submission, rejection, completion, concurrency and interruption |

Those executions used the complete merged candidate JAR. The relevant complete production class domains are byte-identical in 589; publication did not rerun or relabel the original tests. [Source pins](SOURCE-MANIFEST.json) · [Executed evidence and inheritance](../../HOST-QUALIFICATION589.json).

## Reproduce against the complete JAR

First run the documented [public build](../../BUILD.md). Its complete current JAR must be 7,337,661 bytes with SHA256 `033047a6f73ce1505187616492b95067d1acec022e2d7e7970fd022ba910938c`. Use the exact pinned full JDK and eight ordered dependencies from EXTERNAL-INPUTS.json, and verify each source against this directory's SOURCE-MANIFEST.json.

Set JDK_JAVAC, JDK_JAVA and APP_JAR to absolute matching paths. Set ORDERED_DEPS to the colon-separated eight dependency paths in the locked compiler_order. Set TEST_OUT to a new absolute output directory outside this source tree. Run from current/:

```sh
set -eu
mkdir -m 700 "$TEST_OUT"
mkdir "$TEST_OUT/force" "$TEST_OUT/close"
"$JDK_JAVAC" --release 8 -proc:none -implicit:none -sourcepath "" -encoding UTF-8 -cp "$APP_JAR:$ORDERED_DEPS" -d "$TEST_OUT/force" tests/worker-shutdown/src/org/trillionnium/hepta/local/OwnedWorkerForceHost.java tests/worker-shutdown/src/org/trillionnium/hepta/local/NativeWorkerForceProofHost.java
"$JDK_JAVAC" -encoding UTF-8 -source 8 -target 8 -proc:none -implicit:none -sourcepath "" -cp "$APP_JAR:$ORDERED_DEPS" -d "$TEST_OUT/close" tests/worker-shutdown/src/org/trillionnium/hepta/local/WarmFinisherSubmissionHost.java
"$JDK_JAVA" -Xmx256m -cp "$TEST_OUT/force:$APP_JAR:$ORDERED_DEPS" org.trillionnium.hepta.local.NativeWorkerForceProofHost "$APP_JAR" "$APP_JAR"
"$JDK_JAVA" -Xmx256m -cp "$TEST_OUT/force:$APP_JAR:$ORDERED_DEPS" org.trillionnium.hepta.local.OwnedWorkerForceHost
"$JDK_JAVA" -Xmx256m -cp "$TEST_OUT/close:$APP_JAR:$ORDERED_DEPS" org.trillionnium.hepta.local.WarmFinisherSubmissionHost true "$APP_JAR" "$APP_JAR"
```

Save the original stdout/stderr of each command and stop at any nonzero exit. Do not reuse a test output containing production classes. Both expected-path arguments refer to the same complete JAR. The close fixture uses Unsafe only to allocate an authored Engine carrier without Android Context; retain its original Java 8 source/target compilation mode and warnings. Never package these test classes in the App.

Synthetic identities and receipts are test values, not authority to act on a device process. Passing these HOST fixtures does not establish actual signal delivery, worker exit, cleanup, model comparison or App business success. The close submission-clock defect is separate from the original warm worker's observed vendor-destructor join.
