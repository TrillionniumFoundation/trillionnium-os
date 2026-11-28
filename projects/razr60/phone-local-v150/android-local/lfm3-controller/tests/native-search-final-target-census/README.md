# Final target census for native Xiaomi search

The original failure consumed the one complete C/D replacement, then received
another typed content event after D. The C read ledger was not exhausted and the
original deadline had not expired. Clearing that ledger, moving D's event
watermark, or calling a cached target would not establish freshness.

The producer now permits one explicit complete E verification only when the
original FIRST_POST_D replacement was really consumed, its C/D role comparison
was complete and equal, and the same Attempt is still unclaimed. E uses one of
the remaining eight shared C/verification read slots. It is an additional full
read; the evidence records it separately. The one C/D replacement, original
navigation and chain deadlines, and the existing eight-second D age check are
not renewed.

The complete E tree rechecks the global search roles, uniqueness, protected
subtrees, ancestors, window and profile envelope. The actual Android target
identity must also match. Any observed event during E or after its return
refuses dispatch. Known events from another display remain excluded by the
existing SDK display filter; an unknown display remains a refusal.

Before E becomes the dispatch owner, the producer recycles C and D, clears their
action references and drops the old target read-order capability. It then checks
E's actual target/parent/child getters, windows, profile and policy. The final
call consumes precisely E's retained SDK NodeRef. The last pure profile clock
check remains after the E reference claim, so time spent acquiring a monitor
cannot extend a profile proof. D's original watermark, clock and comparison are
retained as historical evidence. This does not claim an atomic Android snapshot
or continuous physical-screen focus proof.

## Host gate

Run `run_host.py --source <current-source> --output <fresh-outside-source-output>
--java-home <JDK17> --json-jar <pinned-json-jar>`. The runner invokes the original
producer preparation, compiles the entire current search action block verbatim,
and substitutes only the generated test main. Original test bodies are retained.
Session, Gate, Offer, Attempt and value validators are real production classes;
SDK objects, event delivery, time and the fixed proposal are explicit host ports.
No phone API or model process is available.

The cases verify E-only dispatch, recycling of every old C/D SDK reference,
global role addition/removal/duplication, node replacement, actual reparenting,
window/profile/leaf changes, events during and after E, independent display
events, cancellation, deadlines, profile expiration during the last reference
claim, incomplete reads and exhaustion of the shared read budget.

Optional `--recorded-action <file> --recorded-action-sha256 <exact-sha>` replays
complete recorded values through the explicit host ports while keeping the
original phone failure unchanged. Private recordings do not belong in this
source tree. `--counterfactual` uses only the old producer API and the same two
post-D events, so an old-source failure is a behavior failure after real Java
compilation, not a missing-new-symbol failure.

`service_predecessor.predecessor(bytes)` is a strict historical proof-copy
projection. It verifies the complete current E source SHA, reverses the exact
delta, and verifies the complete frozen-77 predecessor SHA. It never replaces
the source used by Java or Android compilation. When combined with another
independent source change, remove that exact change first in the proof copy.
