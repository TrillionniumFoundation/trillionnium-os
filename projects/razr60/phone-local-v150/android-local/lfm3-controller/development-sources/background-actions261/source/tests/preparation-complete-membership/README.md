# Complete preparation-recovery task membership

The actual 154 ordinary recovery stopped at PREPARATION_COMPLETE_TASK_MEMBERSHIP
before the read-only checker or durable attempt archive was started.
LocalTaskController writes initial-failure.json in its finally block and also
embeds the same immutable first-failure object in result.json. Its optional
diagnostic write is allowed to fail without replacing the original failure.
The producer correctly enumerates every task file; the old consumer incorrectly
required only its eight older originals.

The single production change keeps that closed eight-file set and permits only
the exact optional ninth name, initial-failure.json. When present, its complete
manifest-bound bytes must parse to the exact closed failure schema and equal
result.initial_failure. Task, source, zero business steps, original clock
interval and non-authority flags are required. All other extra files, model
originals, missing required files, changed first failures and ownership failures
remain rejected. The eight-file shape remains valid for older versions or a
failed optional diagnostic write. No producer input is filtered or deleted.

## Actual complete input replay

qualification-r1/fixture contains thirteen unmodified captured inputs: the full
nine-file phone task 941ab3b905144b15b6752b0fec34ae4b, current interrupted control,
preserved original blocked control, interruption latch, and original lease.
ORIGINALS.json binds every source path, size and SHA-256. The ninth sidecar is
1071 bytes, SHA ee6d1dabcf9acd5ea487feee1b39333701c3f2295ee45e0ba0b85d67893c73d0.

The test invokes the actual production members, originPath, Inputs.descriptors,
Inputs.bytes and requestForInputs methods, then the complete recovery Request.
The initial positive enumerates all nine task files without filtering. The
negative and legacy variants are explicit host contracts. File stat metadata,
process UID, elapsed clock and current installation are authored host inputs;
Android descriptor security, full Inputs.readAll filesystem admission, Binder,
a current absence census and a successful phone recovery are not claimed.

Formal154 baseline: 1 case / 30 assertions, reproducing the observed refusal.
Candidate: 17 cases / 51 assertions. Full300 production source compilation and
original input hashes passed. The actual historical post-TERM dormant Recent
remains rejected by the unchanged absence gate.

## Final integrated jar replay

    /usr/bin/python3 -B /home/qq/hepta-razr-20261207-6a4173/ctrip154-recovery-membership-fix-r1/source/tests/preparation-complete-membership/run_host.py \
      --app-jar /home/qq/hepta-razr-20261207-6a4173/integration155/build155-r1/compiled-app.jar \
      --out /home/qq/hepta-razr-20261207-6a4173/integration155/membership-final-jar-r1

Omitting --app-jar compiles all production sources into the chosen output.
--fixture, --baseline and --recent allow explicit equivalent preserved inputs.
The runner never invokes ADB, a phone action, or a live recovery operation.
