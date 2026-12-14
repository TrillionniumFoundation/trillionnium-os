# Queued admission diagnostic, actual JAR

This is a diagnostic-only change based on frozen Hepta 167 `26d01541f75eded56ae04b694634688225aaeeb4`.
It does not identify the previously swallowed fd61 exception retrospectively, allow the refused read,
extend any clock, restore a consumed proof, replay the accepted click, or weaken any input boundary.

The real fd61 result and its retry intent are checked byte-for-byte by SHA-256. The source check
reverses only the ten reviewed edits and requires the entire original service hash. Removing the
eight diagnostic stage assignments leaves the original admission method byte-for-byte intact.
The selected final JAR must contain the exact service class family compiled from the reviewed
candidate source; tests execute this final JAR, not a separately compiled service substitute.

## Scope

The Java test invokes the production private diagnostic sink and existing event, task retirement,
discard, original delayed-expiry callback and owner-refusal methods. Android `SystemClock` and
`Handler` are explicit host controls. Other private identity objects are reflection-created host
controls, not actual Android window/UID/permission capabilities. Only the first owner admission
refusal is induced through the real admission method. The other phase labels are explicitly
authored wire controls; source protection checks their exact placement before the unchanged
original clauses. This suite does not claim real Binder, Android event delivery, or a successful
second phone observation.

It covers preservation of same-display event refusal, unrelated-display handling, unknown and
foreign events, first retirement wins, no clock resampling after retirement, original expiry,
task identity, null/absent/unknown proofs, different generation, consumed proof immutability,
hash-only exception bytes, null/oversized messages and actual JSON byte limits. The original
helper limit remains 768 bytes and the entire sink limit remains 4096 bytes.

## Final source and JAR entry

```text
/usr/bin/python3 -B {SOURCE}/tests/queued-admission-diagnostic-actual/run_host.py --source {SOURCE} --final-jar {FINAL_JAR} --output {RUN_ROOT}/queued_admission_diagnostic_actual
```

`RESULT.json` is written below the output directory. The output directory must be new. The runner
uses a fresh `java.io.tmpdir` below it and never runs ADB or any phone command. A future legitimate
service change must receive a separately reviewed source/class-family migration; a failing pin
must not simply be removed.

## Receipt additions

The existing `hepta.observation-diagnostic.v1` receipt and `hepta.ctrip-native-read-diagnostic.v1`
sink retain their schemas. Only the existing queued-refusal `last_helper` gains optional fields:

| Field | Meaning |
|---|---|
| `post_admission_phase` | `owner_and_request_budget`, `permit_owner`, `transition_budget`, `proof_binding`, `drain_and_one_use`, `handoff_binding`, `handoff_current`, or `permit_admission` |
| `exception_message_sha256` | SHA-256 of the exact UTF-8 exception message, only when non-null and at most 2048 UTF-16 units |
| `exception_message_hash_unavailable` | True for null/oversized messages; no raw exception is added |
| `retry_from` | The exact private proof's failed request ID, joining the original retry intent |
| `retry` | `[proof consumed, failed read ordinal, current task read ordinal, drained elapsed ms]` |
| `handoff` | `[state bits, first retirement code, retirement elapsed ms, event display, event window, event flags, original failed request deadline, identity bits, original identity window]` |

State bits: pending object is still current = 1, invalidated = 2, closed = 4.
Retirement code: no invalidation recorded = 0, other existing discard = 1, original expiry callback = 2,
task stop/release = 3, untyped event = 4, typed event = 5. These are facts about the first invalidation,
not a grant of authority. Non-event display/window placeholders are `-2`.
Event flags: typed = 1, content type = 2, package equals the bound pending identity = 4.
Identity bits: task matches = 1, generation matches = 2, package matches = 4, display matches = 8,
OWNER hash matches = 16. The expected full generation/owner/display remain in the enclosing
original diagnostic receipt and original retry proof. No caller-supplied serialized identity is
used as authority.

The diagnostic snapshot happens inside the existing failure catch before its existing refusal.
It performs no file I/O, graph traversal, binder read, dispatch, clock renewal or authority check.
The only additional clock read is the timestamp of the first handoff invalidation. All subsequent
discards preserve that first timestamp and event metadata. Original failure and final cleanup
remain authoritative if the optional diagnostic cannot be recorded.
