# Mobi admission diagnostics with the original task deadline

This companion gate tests the complete current Mobi047InferenceAdapter and the
original engine lease through explicit host Android/platform ports. It launches
no native worker and performs no Phone operation.

The production adapter combines two behaviors:

- A request that still has at least the original 1,000 ms minimum uses the
  smaller of the caller's timeout and the time remaining before the immutable
  task deadline. The pre-RUN check also uses the smaller original monotonic
  request deadline and absolute elapsed task deadline.
- A first admission failure marks the task failed and cancels its lease before
  attempting a private create-only diagnostic. The original UI exception and
  original cause are retained. Diagnostic write or verification failures cannot
  supply a native receipt, alter cleanup-known/contract-valid predicates, or
  extend a deadline.

The admission predicate samples elapsedRealtime once and reuses that sample for
the recorded deadline calculation. The diagnostic separately records its catch
timestamp; that timestamp does not recompute or extend the admission budget.

## Running the focused checks

Run the companion driver with the repository root as --source, an output directory
outside the repository, the fixed org.json jar, and a Java 17 home:

```sh
python3 -B tests/mobi047-admission-diagnostics-082/run_host.py \
  --source . --output ../mobi-admission-check \
  --java-home /path/to/jdk17 --json-jar /path/to/json-20240303.jar
```

The original tests/mobi047 lifecycle fixture remains unchanged. The existing
tests/native-mobi-task-deadline/run_host.py therefore continues to execute its
12 lifecycle, 11 deadline, and 1 historical-race cases.

This companion fixture is the reviewed diagnostic suite adapted to the new
deadline semantics. Its one changed deadline case uses an absolute task deadline
that has already elapsed. A still-live task whose caller timeout exceeds its
remaining budget must now be admitted with a smaller budget; the deadline suite
tests that complementary behavior. SOURCE-DERIVATION.json records the exact
diagnostic fixture and runner inverse. The original diagnostic run's incompatible
expectation is retained in the external engineering results, not rewritten.

The companion runner differs from the original full adapter host runner only in
the selected diagnostic test source path. Production classes and all original
lease extraction, compiler flags, case validation and input rereads remain.

## Historical source comparisons

The pinned admission-diagnostic-splices.json under native-mobi-task-deadline
reverses the complete merged Adapter to the exact deadline-only source. The
existing deadline inverse then restores the exact historical Adapter. The asset
gate continues through its original control-pipe and metadata inverses.

These are source proof copies. The real current Adapter or its unchanged Asset
member is still the compiled test input. No old compiled class or historical
phone qualification is substituted. All previous source and native pins remain.

The new companion diagnostic gate is independently invocable. This change
preserves the existing canonical deadline and installed-asset gates and adds the
new proof to their input closure; it does not claim that the entire canonical
suite, an Android APK build, device installation, or a business task passed.
