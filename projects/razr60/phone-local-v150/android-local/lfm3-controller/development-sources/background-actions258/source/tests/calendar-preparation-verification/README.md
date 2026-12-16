# Calendar preparation verification162

This candidate is based on frozen161 eda05426a50fa8497ace4cac053eeb9e58e3099a and the failed actual task4d555c48a521446185e8f4c9065dd4ff.

## Observed failure

The third GUI-Owl request correctly read12 in row2/column7. The actual fresh image was captured at2125433311ms; the final action worker entered its conservative effect state at2125435424ms. The original2000ms capture age was already113ms past its limit, although the original8000ms action deadline was still2125439258ms. The native model exited0. The business task failed cleanly and did not prove date selection or a flight result.

The persisted input-attempt is an earlier snapshot with effect_entered=false; the final action execution correctly has effect_entered=true, effect_returned=true, api_accepted=null. No platform request or receipt exists. The mandatory beginBrokerCall freshness gate precedes construction of the calendar_date request; that source order and the actual clock values show why conservative effect entry is not evidence of a sent date input. No syscall trace is claimed.

Graph-read to effect-entry is an observed730ms interval. Individual RPC costs were not measured. No performance improvement is claimed by a host replay.

## Production change

Three preparation-time full original/installed-model checks are replaced with the existing pure private publication-owner check. Complete current Service/controller/background/observation/PNG binding remains. These preparation paths do not grant input authority.

The final action worker still reads the actual full graph, runs requireInputOriginal with complete model/installation/original-record verification, then performs the original live-profile/policy/effect/send gates. Only after this successful final verification can it construct a private immutable VerifiedInput bound to the exact CalendarPermit, CalendarInputAttempt, actual Service, operation ID, both original record hashes, verification time and original deadline.

Both the sole broker call and final socket send require this same seal and then the original live/pure/freshness gates. Repeated or failed final verification retires the original lifetime. No original capture time, deadline, accepted model evidence, OCR/date parser, graph comparison, window ownership, action slot or once-only send flag is relaxed.

## Qualification boundaries

The runner hashes all59 actual task originals before/after. It reconstructs the exact31-node fresh Frame and full original WindowOwnership and compares the complete Frame evidence before executing the real private requireFreshAt guard using the recorded historical clock values in both frozen161 and candidate162 jars. The actual2113ms-old sample still fails. Host clock/generation mutations are explicit negatives.

Private VerifiedInput fixtures use reflection/Unsafe solely to execute the new pure binding predicates, missing-seal rejection, final-verification failure/duplicate reservation and retirement chain. They do not construct a valid live CalendarInputAttempt, invoke PM/APK validation, produce AcceptedRequest authority, or execute sockets/input. There are no replacement production/Android classes. Complete final verification order and sole constructor/send callsites are independently source-checked. The formal integration runner supplies one final compiled application JAR.

The new ordinary phone task after integration remains the condition for measuring improvement or proving date selection. The historical failed task remains unchanged.

## Final integrated JAR

Run this committed test runner using --source at this frozen candidate source tree, --compiled-app at the root's final integrated compiled-app.jar, --baseline-app at integration161/build161-r1/compiled-app.jar, a new --out directory, and --task at the exact4d555 original directory. The runner supports these five required parameters, emits RESULT.json with passed=true only after both modes and all integrity checks succeed, and makes zero phone calls.
