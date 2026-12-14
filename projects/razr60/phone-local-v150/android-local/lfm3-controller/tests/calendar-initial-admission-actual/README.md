# Calendar initial source admission: avoid a duplicate installed-app check

Base: ed10ab47b5c64008d148f8f62b0452dc3190405e (the installed 0.164.0 source).
Actual failed task: e5a19f4eee864538890121bd4e2e339c.
All 46 original files remain unchanged.

## Actual evidence

The retained calendar is a complete 31-node pixel observation on owned display 225, window 1003, task 1000049, selected managed-profile UID 1010367. Its original capture time is 2146417721 ms.

The retained phase trace shows calendar processing beginning at capture age 1182 ms, envelope capture completing at 1193 ms, and projection completing at 1757 ms. Full PNG decode, crop encode and PNG roundtrip decode took 181, 137 and 55 elapsed milliseconds respectively. The failure was recorded at 2146419746 ms, age 2025 ms, inside the first requireCalendarOffer source admission. No calendar Offer journal, step-03 model output or refused_input_census is present. The task remains failed; cleanup_known=true and completion_verified=false.

The 268 ms between projection completion and failure includes multiple checks. No individual installed-verification RPC duration was recorded. This change does not claim that an RPC cost exactly 134 ms or that phone performance is already improved.

## Production change

offerCalendarDate formerly performed verifyInstalled before its preliminary source checks, then immediately called offer.requireForGrammar, which performs another complete verifyInstalled followed by the original file/currentness checks and the original 2000 ms source admission gate.

Only that first duplicate verifyInstalled call is removed. The entire requireCalendarOffer method is byte-for-byte unchanged. The sole Offer is reserved before its complete validation; the unchanged validation must finish before the Offer journal or return. Installation, task/Selection/Gate, native domain, complete source Frame, selected profile, runtime, original PNG, derived crop and live CurrentFrame checks remain. Failure after reservation closes the consumed Offer. Later grammar calls still execute the full original validation. The capture timestamp, admission bound, task deadline, post-model fresh capture, eight-second action budget and broker input isolation are unchanged.

The existing bounded in-memory CalendarPhaseTiming scope now includes initial Offer validation and its existing source ownership callbacks. calendar_offer_begin/calendar_offer_end are diagnostics, with end meaning return from the call, including a thrown refusal. They do not claim successful admission. The exact successful source_admitted_elapsed_ms remains in the original Offer journal. No diagnostic file I/O or additional framework read was introduced.

## Host qualification scope

The runner loads the fixed 46-file task and the same-task exported final-automatic-preferences.xml (SHA256 f681b911e56dfadf61eb33a6e0ce6671325558d0b136c78d0b887622af947bed). Public production factories reconstruct the exact original automatic target, authorization and Selection hashes. The full actual Frame, complete WindowOwnership, original model-click-to-calendar transition, full screenshot, observed grid geometry and lossless crop are independently checked.

The real production NativeAppSession.offerCalendarDate method runs in both baseline and candidate application JARs. External InstalledVerifier cost/refusal, CurrentFrame currentness, a create-only in-memory Journal and elapsed clocks are explicitly authored host seams. Private preceding Session transition state and the already-derived projection are assembled from the archived data; this is not a replay of the earlier phone clicks. Android Process/Os/StructStat/OsConstants/ErrnoException ports perform read-only real Unix UID/mode/inode/file-descriptor checks on fresh host copies. SystemClock supplies diagnostic timestamps only. No production class is replaced. No Android Service, PM binder, model inference, AcceptedRequest, input or phone operation runs.

The regression starts from the actual recorded projection age of 1757 ms and assigns a counterfactual 134 ms cost to each InstalledVerifier callback. Baseline performs two calls and refuses at 2025 ms; candidate performs one and admits the unchanged source at 1891 ms. The delay is a deterministic test boundary, not an inferred measured per-RPC cost.

Both JARs still reject the real historical 2025 ms-old source. Other cases cover the unchanged 2000/2001 ms edge, one complete verification that is itself too slow, source checks crossing the bound, installation failure, both source owner checks, changed full PNG/crop, nonprivate mode, equal serialized but distinct Frame, profile/generation/runtime/authorization changes, task expiry, backward clock, duplicate offers, later full grammar verification, and journal failure. The candidate also checks bounded diagnostic publication.

First qualification: baseline 24 cases / 431 assertions; candidate 25 / 437; complete production compilation passed. Original files, source files and test inputs are hashed before and after. No phone success or performance measurement is claimed.

## Run

Required arguments to run_host.py:

- --source: this frozen candidate checkout
- --baseline-app: the final integration164/build164-r1/compiled-app.jar
- --task: the exact e5a19f4eee864538890121bd4e2e339c original task directory
- --settings-xml: the same-task exported final-automatic-preferences.xml
- --out: a new output directory

By default the runner compiles all production Java files into its candidate application JAR. To qualify an integrated final build, add --compiled-app pointing at that build's compiled-app.jar; no production source override is placed in the test classpath. Retain --source at this reviewed candidate so unrelated integration changes are not misrepresented by the frozen source-wiring assertions. Review the final integration diff separately.

The next newly captured phone task is required to determine the actual admission margin and to reach the separately unresolved InputChannelIsolation census blocker.
