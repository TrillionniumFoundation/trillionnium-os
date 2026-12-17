# One bounded complete re-read for Ctrip pixel final census

## Production change

This followup is based on 7164407b82e19adcbf1c8a788502f517362f48ca. That parent remains frozen. Only HeptaAccessibilityService.java changes in production.

The prior readNativeActionGraph contains one re-read allowance for a typed historical AX form. Ordinary GUI-Owl pixel observations have frame.capture == null, so that branch does not cover them. The new method has exactly one 121-byte prefix that routes an eligible pixel final census to a separate helper. Removing that prefix restores the complete original AX method byte for byte.

Eligibility requires finalCheck=true, the original supported Ctrip YEAR/QUERY private ActionGuard, PIXELS capture kind, no typed AX capture, an original screenshot file reference and its valid SHA. These are classification checks, not authority. The new reader then calls the unchanged requireNativeActionGuard and creates the original full Snapshot through unchanged nativeActionSnapshot(work.graph, guard). The original complete census must have been captured no later than the original PNG capture. The saved model observation, NodeRef, screenshot, source-census timestamp, original action and action deadline are never replaced.

A normal Ctrip Frame.pixelNativeCensus can be null: the existing NativeAppObservation copy uses that optional companion for selected Xiaomi visual/city-probe contracts. The Ctrip action's complete original census is the original work.graph census already required by the existing full comparator. This patch validates that actual source through the existing snapshot constructor; it does not manufacture a companion or reinterpret a null companion as a complete census.

## Failure and budget gates

A pixel re-read is considered only for the exact typed CHILD_REFRESH_UNAVAILABLE with backgroundChildUnavailable=true and an exact match between exception.backgroundChildPath and QueryGraphBudget.currentPath. The path must be a bounded canonical nonroot path. Root refresh, absent child slot, unknown/identity failures, missing paths and mismatched paths do not qualify.

The same ActionWork.queryCensusRetry field is used as the existing one-use allowance. Its nonnull value means the allowance has already been spent; it is not reset after a successful read. There is no retry loop. There are at most two readGraph invocations in the new helper: the first attempted fresh read and one complete replacement read.

The original readGraph is byte-for-byte unchanged. On a RuntimeException it closes the failed Graph, recycles the current traversal node, drains/recycles queued nodes, and throws. The outer retry helper sees that failure only after cleanup. It returns no partial tree. A replacement read starts with a new Graph and the original background/worker budget.

Before either read, the original private guard, original deadline and original source clock remain authoritative. Before the replacement, installed identity and the private guard are checked again and time is sampled after that work. Both remaining budgets must be strictly greater than the elapsed time already spent since the first read began:

- original action deadline minus current time;
- 90000 minus the age of the original source census.

No source age is measured from the replacement census. There is no new 8-second window. The exact original age/deadline/clock hard veto is retained when those clocks are already invalid. A source exactly 90000 ms old passes the original boundary predicate but has no time left for another read.

The retry evidence records the original source/screenshot hashes and clocks, exact typed failed path, original deadline, remaining budgets and whether the replacement graph returned. A returned graph is not labelled an accepted full comparator proof: fresh_complete_comparison_still_required remains true and grants_dispatch remains false.

## Final effect remains unchanged

The original finalNativeActionCheck is byte-for-byte unchanged. After either returned read it still requires the complete original/fresh comparison, the original NodeRef and actual ancestor chain, unchanged reported windows, installed/profile ownership and the same one-use claim. A complete comparison failure is outside the new retry helper and cannot trigger another census retry. No input is repeated, no new model command is created, and no business success is inferred.

The original 2-second calendar admission, 8-second arrival/action bounds, 90-second original census bound, main-screen isolation, callback retirement and cleanup semantics remain unchanged.

## Qualification and honest limits

The combined runner first executes the actual compiled private pixel classification, typed-failure, one-use-availability and clock/budget methods. It verifies the original phone PNG hash and recorded source/issue/deadline fields from task e6a225237ee04ed09306189875d43358. The data carriers and test comparison clocks are explicitly authored host controls. They are not valid Session permits or Android window proofs.

New policy qualification: 23 cases / 186 assertions PASS. It includes YEAR/QUERY final-only selection; exclusion of other actions/capture modes; absent or invalid screenshot evidence; exact child failure type and path; root/slot/identity/unknown negative controls; exhausted same-worker allowance; actual ActionExecutionState effect-entry denial; separate 8-second and 90-second remaining-budget failures; exact-boundary, backward and substituted-source clocks; and preservation of original capture/deadline values.

The runner then writes RETRY-QUALIFICATION.json bound to this exact final JAR and HAP source hash, and invokes the retained native-final-census-actual runner. All its Java cases remain byte-for-byte identical: 29 cases / 218 assertions PASS. The frozen final166 JAR still passes the 24 common original gate/guard cases. Combined result: 52 cases / 404 assertions PASS.

The old whole-method readNativeActionGraph comparison is retained as false in both reports. Only the exact reviewed 121-byte prefix can be removed for the original AX-body comparison. The old runner requires the new policy result to match its exact supplied JAR and source, and to prove unchanged original full-final and reader-cleanup methods. All other original authority method comparisons remain strict.

The new runner additionally reconstructs the entire production HAP source by removing only the reviewed helper block and that prefix; the result must be byte-identical to parent 716. This protects cleanup, callbacks, all unchanged input paths and the original AX branch, rather than accepting a blanket whole-file exception.

No Android Binder traversal, complete replacement graph or phone effect is simulated by these host tests. The preserved cleanup and full-final wiring are source-qualified; actual device behavior and latency must still be checked on the newly built phone version. The old task has no recorded failed child path, so this patch does not invent which descendant was unavailable.

## Final-JAR invocation

Use tests/native-pixel-census-retry-actual/run_host.py with explicit --source and --app-jar plus the same Java/Android/JSON/header/runtime/fixture arguments as the parent runner. --baseline-jar is optional. --out must not exist.

The main output is RESULT.json. POLICY.json and RETRY-QUALIFICATION.json preserve the new scope qualification. original_final_census/RESULT.json contains all 29 unchanged cases, the 24 baseline cases when requested, and the exact old-method false/new-AX-body true scope evidence. The parent runner now requires --pixel-retry-qualification; callers should use this combined entry so the prerequisite cannot accidentally come from another build.

The integration handoff FINAL-JAR-ARGV.json has {SOURCE}, {FINAL_JAR} and {RUN_ROOT} placeholders. One combined group covers both runner IDs: native-pixel-census-retry-actual and native-final-census-actual.
