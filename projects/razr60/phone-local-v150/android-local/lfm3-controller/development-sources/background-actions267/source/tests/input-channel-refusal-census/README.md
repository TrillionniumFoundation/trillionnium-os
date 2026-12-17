# Input-channel refusal census: actual Ctrip163 failure and host qualification

## Scope and observed failure

This is a diagnostic-only change. It keeps the existing input admission rules, original deadlines, owner and display checks, and the no-replay behavior. It does not establish Ctrip business success or authorize a previously rejected touch.

The immutable task archive is `d5daee6bc9fb452aa463bec61f72fee3` (71 files). Its result remains failed after four steps with cleanup known. The fourth calendar action reports `INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT`. The App's conservative outer record says input may have been attempted; the retained, more specific broker record says `attempt_consumed=false`, `down_attempted=false`, `up_attempted=false`, `cancel_attempted=false`, and `input_pair_accepted=false`, with the callback locally drained. The old record is not modified or replayed.

The original failing raw WindowInfos census was not archived. This refusal can occur before the final target-token uniqueness check, so it does not by itself establish two windows, a particular toast, a lower activity, or a main-screen conflict. The actual old archive is used to verify the original failure envelope and immutable provenance. All newly constructed WindowFacts/DisplayFacts examples in this suite are explicitly host-authored boundary fixtures, not reconstructed phone observations.

## Production changes

Only `background/InputChannelIsolation.java` and `background/BackgroundDisplayBroker.java` change. There are still 304 top-level production Java sources. Service, LocalTaskController, NativeAppSession, dispatch rules and action permissions are unchanged.

The broker retains references to the exact immutable Census, Expected identity and original comparison clock used by the failing check. After refusal and listener drain, and only if DOWN has not been attempted, it serializes diagnostic evidence from those existing objects. It performs no additional framework read or input-before RPC. The calendar-point branch records the same existing clock sample passed to calendarPoint; it adds no clock sample or budget.

The complete pre-existing canonical representation is GZIP-compressed and base64-encoded. Its SHA-256 must equal the original census SHA. The 16,384-character base64 limit is all-or-none: an oversized encoding is marked UNAVAILABLE, with the original hash and counts, and no partial payload. Window name and layer, which the existing adapter did not copy, remain explicitly unknown. Callback-array ordinal is recorded without treating it as dispatch or z-order authority.

Diagnostic token IDs use object identity, scanning each original window's input token and then window token in the exact canonical order. Zero denotes null; the expected token gets -1 if absent from that original table. These IDs describe equality relationships only and never become Binder or dispatch capabilities.

The original 65,536-byte response limit remains in force. The serializer first preserves the whole ordinary response plus complete evidence if it fits. Otherwise it removes the entire compressed payload, then, if needed, the whole diagnostic metadata in favor of a short omission marker. If no marker fits, it preserves the exact original response. A pre-existing oversized original response remains oversized and subject to the original wire refusal; no original error fields are removed to manufacture a valid reply. Serialization failures cannot replace the original refusal.

## Canonical decoding contract

The canonical bytes use Java DataOutputStream ordering: schema string, callback ordinal/received/completed clocks, the full named flag map, display records, and window records. Each display includes identity, dimensions and all transform float bits. Each window includes the input/window token equivalence IDs, display/UID/PID/package, input configuration, layout type/flags, frame, every touchable-region rectangle, complete transform bits and alpha bits. Strings use DataOutput modified UTF. The independent replay decoder consumes every field, checks the original SHA, and requires EOF. It also independently reconstructs the token-ID scan and checks diagnostic target-match and region counts.

## Qualification

The full 304-source candidate was already compiled once with the original JDK 17 / --release 8 toolchain. This runner compiles only the new host replay, against the frozen 163 baseline JAR. It loads baseline and candidate production classes in separate JVMs, without production shadows or Android runtime calls.

Actual results in `qualification-r1`:

| Run | Cases | Assertions | Purpose |
| --- | ---: | ---: | --- |
| Frozen163 baseline | 24 | 46 | Original error, canonical hashes and admission decisions |
| Candidate full JAR | 32 | 6407 | Same original decisions plus complete diagnostic and response boundaries |

Counts overlap and are not summed as independent coverage. A large fraction of candidate assertions checks every row and field in the maximum-size census.

Coverage includes target-token match counts 0/1/multiple, foreign UID/package, spy/clone, visibility/touchability, alpha, main-display aliases, identity rather than equals, immutable copied arrays, modified UTF and float bits, exact 512 windows / 128 displays / 8192 region rectangles, excess limits, and high-entropy payload overflow. The actual old error envelope is preserved when a host-authored diagnostic is added. Exact 65,536 and 65,537-byte response cases, metadata-only fallback, no-room fallback, and pre-existing oversized replies are checked.

All 71 actual originals and the 256 existing test files retain their original hashes. All original admission decisions and canonical fingerprints are identical between baseline and candidate. The runner also binds the two exact reviewed production sources and all 21 compiled class-family members, and rechecks source/JAR/fixture integrity after execution. No phone, Android runtime, input dispatch or model inference occurs.

This is a new baseline comparison suite, not a claim that an old external InputChannelIsolation suite was run. The existing integrated suites remain independently required by the integration owner.

## Final complete-JAR command

```text
/usr/bin/python3 -B /home/qq/hepta-razr-20261207-6a4173/integration164/source/tests/input-channel-refusal-census/run_host.py --source /home/qq/hepta-razr-20261207-6a4173/integration164/source --compiled-app /home/qq/hepta-razr-20261207-6a4173/integration164/build164-r1/compiled-app.jar --baseline /home/qq/hepta-razr-20261207-6a4173/integration163/build163-r1/compiled-app.jar --fixture /home/qq/hepta-razr-20261207-6a4173/task155-originals/d5daee6bc9fb452aa463bec61f72fee3-r1/exact-task-originals/files/control-tasks/d5daee6bc9fb452aa463bec61f72fee3 --out /home/qq/hepta-razr-20261207-6a4173/integration164/input-channel-refusal-census-finaljar-r1
```

Use a fresh output directory. The runner never recompiles production. A later actual device refusal is needed to identify the original recipient relationship; this patch provides the bounded evidence path for that observation.
