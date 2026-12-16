# Calendar input recipient correction for 187

This is a HOST-qualified correction to the single Ctrip calendar-date input path.
It does not turn a failed historical task into a success and cannot grant or
replay a phone input permit.

## Actual defect and bounded change

The complete callback recorded by failed 186 task
fa4f0fe8726e4a73b35b30976dd2f945 has 26 window rows, 3 display rows and 17
touchable rectangles. On owned display 315, row index 0 is the accessibility
bound calendar window; row index 3 is a different ordinary base-application
window in the same Ctrip full UID 1010367 and process 7910. Both have inputConfig
0. The old display-wide unique-channel rule refused before DOWN even though the
target is the foremost eligible ordinary window for the intended point.

Only inspectCalendar may admit an ordinary lower window. It requires the
actual boot Android 16 WindowInfosListener construction path's topmost-first
ordering fact, the bound target before every potentially touchable row, identical
full UID/process/package, type BASE_APPLICATION and zero inputConfig on both
ordinary windows, valid transforms/geometry, unique identities and no foreign
display aliases in either token namespace. The actual date rectangle and its
midpoint must hit the bound target's touchable region before the method returns.
The ordinary inspect entry continues to reject the original additional-owned
channel case even if callback ordering is known.

WindowInfosCapture.Access.copy preserves every raw callback array element in
its original order. Its existing root/SDK36/exact boot-class checks remain.
The package-private factory has no JSON or wire boolean input. Old constructor
calls retain unknown order and exact v1 canonical encoding. Real adapter calls
produce explicit v2 canonical encoding that includes the provenance string;
v2 diagnostic bytes remain data without token or dispatch authority.

Only three production files change: InputChannelIsolation.java,
WindowInfosCapture.java and the calendar call in BackgroundDisplayBroker.java.
No controller authorization, task consumption, focus guard, event construction,
injection overload, cleanup or retry behavior changes.

## Regression and real evidence

run_host.py executes the actual production checker, with OS read-only
confinement outside its new output directory. It independently decodes the exact
retained raw v1, re-serializes it to the original hash, retains all 26 rows and
all token aliases, and verifies the historical failure/no-DOWN/spent-permit facts.

The baseline 186 replay still refuses. The candidate replay has 44 cases and
128 assertions. It accepts the actual ordered calendar point [1124.0,872.5],
rejects preceding/foreign/nonordinary/spy/duplicate/alias/stale/missing-point
variants, and proves the legacy constructor cannot be promoted by JSON. The
explicit v2 test verifies its body is byte-identical to the complete actual v1
after the added version/provenance prefix. Negative cases mutate private HOST
copies, never the retained original. The unmodified legacy v1 regression
separately passes 32 cases and 6407 assertions.

The initial r1 overlay ran 42 cases / 126 assertions. Final r2 adds two concrete
cross-namespace foreign-display token-alias rejections; it is the freezing gate.
topmost-host-r2/RESULT.json records actual commands, dependencies, runtime
checker origin, source pins, and output paths. This gate is a three-production
family HOST overlay on the frozen complete 186 JAR. A full 187 build must rerun
the same tests with --candidate-jar pointing to its complete compiled JAR.

Exact real source:
phone185-task-originals/fa4f0fe8726e4a73b35b30976dd2f945-r1/exact-task-originals/files/control-tasks/fa4f0fe8726e4a73b35b30976dd2f945/step-04-action.json

Action SHA-256:
019b0ade28b631f20ffe4bda8b56d1f436563e7cc63b486890efeab96b89101c

Original complete raw SHA-256:
7ef2fd25e4bdba2ffc9b331262d66bccf7bd1b6ecf94ec362b4dcef6226ed275

Original gzip SHA-256:
53d8c163bd368e7c8bbda9adfb4c2c6643233fd49a53221d6027478c3b2fe978

## Source basis and limits

PROVENANCE.json pins immutable official Android 16 Java, JNI, SurfaceFlinger,
listener forwarding and InputDispatcher source. The listener API explicitly
documents reverse-Z/topmost-first order, and the native chain preserves it.
This is a documented platform contract checked through the actual boot adapter,
not an attestation of Motorola's private native machine code.
vendor_dispatcher_qualified=false and the absence of an atomic
SurfaceFlinger-to-dispatch epoch guarantee remain explicit in Match evidence.

The path constructs one DOWN and, only after an explicit true DOWN result, one
bounded UP at the identical point. Current callback identity/ordinal, owner,
generation and deadline are rechecked before both effects. A new callback may
therefore cause a conservative refusal; unknown dispatch results never lead to
another DOWN or a retry. This change adds no multi-coordinate route. Each future
independent DOWN would need a new observation, permit, fresh immutable callback
and point-specific validation; a prior Match or spent permit cannot be reused.

All HOST results establish parser/checker behavior, not Ctrip date selection,
fare retrieval, phone business completion, or Motorola input routing performance.
A newly authorized ordinary Start on 187 is needed for the next phone run.
