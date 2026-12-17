# Initial PermissionController window convergence

## Actual failure and evidence limit

The nine unchanged originals belong to Ctrip task
59e40ccbc70a4aeb99d87f9dd3f2dae2 on installed version 162. Its original result
SHA-256 is c76e57a48fded337ad1ca0d45a21585f41f0889d56b060af551ea85c9be17f35.

The first recorded error was "owned PermissionController root unavailable",
from ProfilePermissionAndroidAdapter.observe line 118, before any permission
preview, owner choice, input reservation, model process or business step.
The worker drained and cleanup was known. The error was observed at
2133156817 ms; its original preparation deadline was 2133168000 ms, leaving
11.183 seconds. The complete initial-failure sidecar matches the original
result's embedded failure.

No AX census or PNG was saved for that failing read. We do not reconstruct one
or claim that the stronger new admission conditions were observed on this
historical task. The old source reached its missing-PC check only after the
selected returned roots had passed the existing type/display/refresh/package
checks. A publication transition is a plausible explanation, not a uniquely
proven runtime cause.

## Production change

Only ProfilePermissionAndroidAdapter and ProfilePermissionUiSession change.

The adapter may issue a private typed TargetOnlyWindowCensus exception only
after two complete current selected-window reads agree on every original
window ID, display, task, type, layer, focus, active flag and package, with all
target roots refreshed and visible. The entire census must be target-only on
the owned nonphysical display, one task, and one active focused window. Null,
stale, foreign, invisible, changed or ambiguous reads remain fatal. The typed
record binds the issuing adapter, original deadline and actual read times; it
can be consumed once. Its diagnostic map grants no input or readiness.

Handles belonging only to that rejected read are recycled before another
read. The existing PermissionController snapshot, broker provenance, complete
node walk, ordinary deny dispatch and final action checks are unchanged.

The same Work may converge only before its first preview/publication/owner
choice/input attempt. It uses the existing waitBriefly, authenticated
readyOrPermission and confirmReady methods under the same original deadline,
cancellation and ACTIVE identity. Several complete target-only reads are
allowed while this original budget remains; there is no arbitrary second-read
cutoff and no new deadline. Absence never becomes APP_READY. Only an actual
authenticated prepare_done COMPLETE response can end preparation without a
permission snapshot. Once a real snapshot is obtained, the original preview
and single-deny path takes over, with no reentry or effect replay.

The existing worker evidence carries a bounded diagnostic map: count, first
and latest typed read, original deadline, outcome and refusal. It does not
retain an unbounded list or create a new authority-bearing file.

## Qualification and precise boundary

The full 304-production-source compile succeeded with the same release-8
compiler flags and Android/OCR classpath used by the formal builder. The
reference full JAR SHA-256 is
c05a339610b1570c9be07d09b872da4123ea1ad5aa487194bf0933d4d955b9d1.

Final qualification-r3 passes:

- Frozen162 baseline: 2 cases / 20 assertions.
- Candidate: 31 cases / 206 assertions.
- All nine original task files unchanged.
- All 247 existing tracked test files unchanged.
- Whole unchanged production class families are byte-equal to frozen162:
  ProfilePermissionInitialization, BackgroundSession,
  PermissionWindowObservation and ProfilePermissionTransient.
- Both changed class families must be byte-equal to the reviewed full compile.
  The reference classes are compared, never inserted into the test classpath.
- Original selectedWindows/check/full second-census checks, the complete PC
  branch, prepare/retire, preview, ordinary-deny dispatch, readiness methods,
  original Work finalization and original Work.run after the first read are
  source-body byte checked. The single new typed issuer and its exact ordering
  after the second real read are also source checked.

The Java suite calls the real production private coordinator, classifier,
typed token consumption, Work pre-preview guard and diagnostic publication.
Its callback clock, broker-state returns and window facts are explicit
host-authored IO ports. Private reflection supplies token fixtures only for
boundary tests. A blank real Snapshot object is a callback identity sentinel;
its Android/Binder provenance is not manufactured or asserted. No production
or Android class is replaced. The suite does not execute service windows,
Android roots, broker RPC, rendering, permission input, or a model.

Coverage includes several typed absences followed by a snapshot; APP_READY
then confirm WAITING/PERMISSION_PENDING and later COMPLETE; return to a new
permission snapshot; original deadline exhaustion; cancellation; phase change;
generic foreign/stale/null/missing-visible/changed-window failures that never
enter convergence; unknown broker states; cross-adapter, changed-deadline,
closed-adapter, duplicate-consumption and invalid-time tokens; all eight
post-preview/choice/input guards; retirement; immutable bounded diagnostics.

The actual Android producer's double-read semantics are established by the
unchanged original checks plus the reviewed source/order and full compiled
class pins. The authored callback tests do not claim a live Android
double-census success. New phone execution remains the closure condition.

The baseline check preserves the actual failure provenance, confirms the old
build lacks the new typed coordinator, and calls its unchanged fail-closed
primitive with the original message. It is not presented as a replay of the
missing Android roots.

## Preserved failed host runs

qualification-r1 stopped before Java execution because the source-body
extractor selected the new interface declaration instead of Work.waitBriefly.
The extractor was scoped to the actual Work class, keeping the equality check.

qualification-r2 passed the baseline and all but one candidate group. The
test had guessed a PermissionController package string in a negative fixture.
It now takes the exact production ProfilePermissionTransient.PACKAGE constant.
The rejection assertions remain. Neither correction changed production code,
deadlines, acceptance rules, original inputs or prior failed result files.

## Final full-JAR invocation

Run with a fresh output directory after the formal integration build:

    /usr/bin/python3 -B /home/qq/hepta-razr-20261207-6a4173/integration163/source/tests/permission-initial-window-coordination/run_host.py \
      --source /home/qq/hepta-razr-20261207-6a4173/integration163/source \
      --compiled-app /home/qq/hepta-razr-20261207-6a4173/integration163/build163-r1/compiled-app.jar \
      --fixture /home/qq/hepta-razr-20261207-6a4173/task155-originals/59e40ccbc70a4aeb99d87f9dd3f2dae2-r1/exact-task-originals/files/control-tasks/59e40ccbc70a4aeb99d87f9dd3f2dae2 \
      --out /home/qq/hepta-razr-20261207-6a4173/integration163/permission-initial-window-finaljar-r1

The runner compiles only the new test in /tmp and executes the original final
JAR. It does not recompile, alter or shadow production. Existing broader
profile/controller suites remain in the final integration matrix and are not
duplicated or summed into the new case count.
