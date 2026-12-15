# General recovery: stable physical identity and presentation

## Status

The four production candidates and unchanged actual App recovery client compile
against the exact actual239 JAR and original compiler/classpath. The synthetic
production-chain fixture passed 13 cases and 27 assertions on HOST. All 53
loaded production classes came from the candidate output or the exact actual239
JAR. HOST-QUALIFICATION-SUMMARY.json binds the original result, input source and
class identities, and complete class-load log. Full original evidence is
retained privately.

The first request's control-plane uncertainty is resolved. Reconciliation
returned an explicit absolute-executable validation error. Correcting only
that argument with the same stable key produced the first valid launch, which
completed with exit code zero. The old request record remains unchanged.

The complete240 successor has now built successfully with all four changes
below and the three detached-hidden-recents changes. It contains 385 Java
sources and 1743 compiled classes; its 44 native members and dependency DEX
match actual239. The unsigned APK SHA-256 is
`da758060675a76c4dcf318c4f3f8dbe1283821194c4cbad83a2b2cf399cd1787`.
Complete240 HOST qualification has passed: the original 12 runtime groups,
13 General cases / 27 assertions, and 32 hidden-recents cases / 161 assertions
all use the complete product JAR. The exact APK production DEX was then executed
on Android SDK 36 / Dalvik; all 45 synthetic cases and both full result objects
matched the HOST run. The 22 probe commands completed with zero exit codes,
with no main-screen, cover-screen or business input. The installed238 identity
was unchanged, and the probe removed its own temporary container.

`COMPLETE240-QUALIFICATION.json` records the exact build, HOST, ART and transcript
identities. The original failed archive traversal remains failed; a separate
read-only finalization validated its declared outputs without following the
intentional scratch symlink or rerunning completed tests. The synthetic ART
run does not perform framework resource recovery or establish current absence.

The qualified APK has now been signed once with the original certificate and
installed once, upgrading the verified installed238 package to installed240.
`INSTALL240-QUALIFICATION.json` records the signed APK and the complete original
update result. The update preserved all six model files, settings, pending
journal and all nine persistent metadata fields. Both actual pre/post General
v2 resource checks passed in their original observation intervals. Stable
physical display identities remained equal; presentation observations were
validated separately. The update issued no UI input, model request, display
creation, task removal, process signal or force-stop, and removed its own
48,022,958-byte preflight overlay.

Normal App recovery has subsequently completed through the installed240 UI on
a newly owned virtual display. One cleanup input produced the complete App
archive and retired the preserved journal. The ordinary controller then
released its own virtual display. All five original jobs completed with zero
exit codes and complete durable streams; 36 retained originals were re-read
and SHA-256 checked. The full240 production Contract accepted the original
recovery proof. No main-screen, cover-screen or business input was issued.
The failed business result remains preserved as failed.

`RECOVERY240-QUALIFICATION.json` records this separate real recovery. Fresh
business sessions still perform their own General journal/resource admission;
the stored recovery result supplies no current-state authorization. Business
completion remains unverified.

## Corrected source behavior

The old General reader compares DisplayFacts.data() around a bounded read. The
old business capture hashes the same data(). That string includes display ID,
unique ID, type, state, rotation, width and height. Normal presentation changes
can therefore be rejected even when physical devices and target ownership have
not changed.

The candidate makes physical identity the tuple (display ID, unique ID, type).
Power state, rotation and dimensions remain validated observations, with explicit
deltas. All original complete Activity, Window, recents, target, controller and
IME guards still execute.

PublicOwnGroupPhysicalFence is unchanged. The old readGeneralAppAbsence entry
point remains unchanged for its two Broker consumers. Strict
readCurrentProfileAbsence and its complete presentation hashes also remain
unchanged.

| Production file | Change |
| --- | --- |
| GeneralAppPhysicalObservation.java | Immutable General-only observations, stable identity hashes, full facts, exact delta validation |
| PublicOwnGroupPhysicalReader.java | New readGeneralAppRecoveryObservation entry point retaining the original full bounded read sequence |
| GeneralAppRecoveryMain.java | Use the new entry point and emit per-sample facts and interval deltas |
| GeneralAppContract.java | Recovery schema v2 and exact new field validation |

The journal remains hepta.general-app-session.v1. Original failed results and
pending identities are not rewritten. MINIMAL-DIFF.patch records the full change.

## Proof v2

Successful proofs use hepta.general-app-current-absence.v2. All original fields
and checks remain. Each before/after sample adds physical_observation:

    {
      "schema": "hepta.general-app-physical-observation.v1",
      "before": {
        "0": {"display_id", "unique_id", "type", "state", "rotation", "width", "height"},
        "1": {"display_id", "unique_id", "type", "state", "rotation", "width", "height"}
      },
      "after": {same complete two-display shape},
      "presentation_deltas": {
        "<changed display>": {
          "<changed state/rotation/width/height>": {"before": integer, "after": integer}
        }
      }
    }

This is a field-shape illustration, not literal JSON to submit. Both complete
maps require IDs 0 and 1, distinct unique IDs, and every original DisplayFacts
constraint. Stable identity changes within or between samples are refused.

The sample physical map contains exactly two SHA-256 values. Each is the hash of
UTF-8 text formed by joining the following values with newline separators and
adding a final newline: hepta.general-app-physical-device-identity.v1, display ID,
unique ID, type.

The top-level physical_presentation_deltas records the gap between the first
sample's final facts and the second sample's initial facts. Per-sample deltas
cover the physical reads themselves. The Contract recomputes all deltas and
identity hashes. Missing, extra or inconsistent fields are rejected. Recovery
proof v1 is not accepted as v2.

Observation JSON and stable hashes do not establish current resource absence.
The producer must still execute all original reads. Clock, request, process,
target, scope, display, history and installation checks remain mandatory.
automatic_resume, grants_action_authority and historical_cleanup_rewritten remain
false.

## Producer and consumer coverage

A completed Java-only search of the actual239 source tree covered 644 files and
13,223,125 bytes, with 16 matching rows, complete traversal/coverage and zero
skipped or unreadable files.

- GeneralAppSession obtains a current recovery permit and invokes
  GeneralAppRecoveryClient.recover.
- The client reads the current controller installation and binds the canonical
  installed APK path. It launches Main from that APK.
- Main performs its independent reads, constructs the proof and calls Contract
  before emitting success.
- The normal client calls the same Contract on returned bytes, compares complete
  controller identity, rechecks boot, permit and private root, and only then may
  retire its journal.
- Both Broker call sites retain the old reader and projection.
- GeneralAppRetainedAbsence has a comment reference to Main, not a v2 proof
  consumer.

The completed HOST driver compiled all four candidates plus the unchanged actual
App client against the pinned actual239 JAR, using the original full-javac
compiler and classpath. This checks the normal consumer's compile-time binding;
no framework service is executed by the HOST fixture.

## Pre-update and post-update verification

The old external verifier is explicitly bound to proof v1 and the original
installed product. Editing its version number would not validate the new
observations or deltas.

The pre-update checker must bind its own qualified producer/consumer and current
installed product. The post-update checker must bind the final complete
replacement APK, actual path/size/hash/version/signers, and its new v2 Main and
Contract. The normal App path retains its existing installation reader and
post-validation identity comparison.

Fresh live resource checks, complete pending-data preservation and replacement
APK admission remain separate requirements. Saved failed dumps, pure DTO
validation and old v1 receipts cannot substitute for them.

## Completed HOST tests

The fixture sends complete synthetic IO frames through actual production parsers
and the new helper, calls actual Main.liveEvidence, and validates complete
synthetic proof metadata through the v2 Contract. It does not replace production
classes.

The 13 passed cases cover rotation within a read; fold dimensions between samples;
power off/on; normal main user-0 navigation to a different App, UID and task;
stable unique-ID change; display-ID rebinding and invalid type; contradictory
same-read AM/WM focus; a target-profile virtual task; unchanged strict hashes;
old v1 rejection; forged deltas; forged identity hashes; and missing current
absence. The HOST run passed all cases with 27 assertions.

Process, display and request metadata are synthetic fixture inputs. These tests
cannot qualify Phone liveness, process absence, Android execution, installation,
resource cleanup or business success.

## Separate real saved-raw diagnosis

Two untouched recents dumps from the preserved failed collection parse without
adding a newline through the exact saved Fence/Recents implementation. Seven
internal records and all additional hidden labels remain represented. The
supporting compilation uses the published236 source closure; this is not
actual239 JAR or Android qualification. Its invalid signed clock stays invalid.

The current dumps contain a complete Visible recent tasks section. A task
missing from that list is not an omitted entire section. The current input did
not reproduce PROCESS_MISSING and does not explain the earlier failed read.
The strict matcher behind that error has several call sites and rejects both
zero and multiple exact ProcessRecord matches. No resource or process absence
is inferred from a missing field.

## Portable HOST reproduction

The published source entry is ci/run_host_qualification.py. It accepts explicit
paths and verifies exact SHA-256 and byte counts for the baseline application
JAR, unchanged normal App consumer, all eight compile dependencies, original
Java launchers, four production source files and fixture. It also records and
postguards the active JDK module image; launcher pins alone are not presented
as complete SDK verification.

The original successful execution used its retained, fixed-path driver. The
new portable entry has received a Python syntax check and source review only;
its presence is not counted as another executed run.

Run it from this directory using the exact retained inputs, placing output in a
new sibling directory:

```sh
python3 ci/run_host_qualification.py \
  --jdk-home /path/to/jdk-17.0.21+9 \
  --dependencies /path/to/compiler-dependencies \
  --baseline-jar /path/to/actual239/compiled-app.jar \
  --consumer-source /path/to/actual239/GeneralAppRecoveryClient.java \
  --output ../general-v2-host-reproduction
```

Input artifacts are not downloaded or replaced automatically. Baseline JAR and
consumer pins are in the public qualification summary; dependency and launcher
pins are explicit in the entry. The bundle supplies the four production
candidates and fixture. The unchanged consumer is additionally compiled against
the new Contract. The fixture
executes the actual production parsers and Main.liveEvidence.

The entry verifies the complete 13-case output and 27 assertions, all loaded
production class origins, and before/after identities for source, dependency,
runtime, compiled-class and log files. It writes one complete create-only
RESULT.json and never emits install, recovery or action permission. Its
Phone/Android/current-absence fields remain false.

The original driver postguard covered its original inputs. The five new source
files were independently re-read after execution and matched all original
candidate pins; this later check is recorded separately, not retroactively
attributed to the original driver. The portable entry adds all candidate and
compiled-output identities directly to its own postguard.
