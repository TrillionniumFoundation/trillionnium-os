# Managed-profile recovery boundaries

These tests exercise the production Java policies for a foreign app represented
by two `TaskFragment` containers on a physical display, and the fixed deadline
of a background profile monitor read. All activity, window, recent-task,
installation and clock values are synthetic. The tests read no phone records or
UI captures and do not use ADB, sockets, Android Binder, model inference or an
external service.

## Recovery behavior

A physical-state read uses the same complete activities and recent-task strings
to resolve each fragment's task, parent, organizer, process, UID, user, activity
and child order. The resulting typed read is bound to the target identity and
both raw inputs. Its observation must complete within 1,500 ms and before the
fixed operation deadline. Replaying its serialized evidence creates no task,
input, removal or cleanup authority.

A foreign app in the selected profile can therefore be identified without
mistaking it for the target app. The full recent-task target absence gate and
physical activity/window join remain required. Target package or UID hints,
unknown identities, inconsistent fragment ownership and stale evidence still
refuse recovery. Normal recovery also continues to require its independent live
task, display, process and lease checks.

The monitor tests cover the inherited per-read deadline: the previous
successful check, current request and lease cap the read. A replacement request
cannot extend the original bound. Changed owner lifetime or thread is rejected,
and diagnostic evidence never grants authority.

The released-before-model recovery parser separately supports the exact legacy
six-field failure record and the eight-field diagnostic record produced by the
current monitor. It continues to reject unknown fields, unsupported refusal
codes, changed deadline identity and authority claims. Archived-origin and
fresh-absence integration tests for that parser require their separately
controlled records; this synthetic suite does not claim that integration
coverage or current device cleanup.

## Run

Use a JDK that supports `--release 8` (validated with JDK 17) and the
`org.json:json:20240303` JAR. The runner verifies the JAR's SHA-256:
`3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed`.
From the controller project directory:

```sh
python3 tests/public-profile-physical-absence/run_host.py \
  --java-home /path/to/jdk-17 \
  --json-jar /path/to/json-20240303.jar \
  --out /tmp/hepta-profile-recovery-test
```

The output directory must be new and outside the source tree. `--source` can
point to a separate complete controller source directory. The runner compiles
the real policy sources, executes 36 physical-absence cases and 18 monitor
cases, records each subprocess result and checks that all production Java and
test inputs remain unchanged. Successful output contains `passed: true` and
`case_count: 54`. This is a focused host suite; it does not replace the complete
Android build, canonical host suite or phone business tests.

## Publication scope

The source update carries forward the relevant recovery changes since version
121, with version 125 adding strict diagnostic compatibility and the bounded
physical-fragment evidence bridge. Existing public build and provenance checks
remain in place. The public repository and a private diagnostic build freeze
include different build-support files and tests; their whole-tree hashes must
not be treated as interchangeable, even when every application Java source is
identical.
