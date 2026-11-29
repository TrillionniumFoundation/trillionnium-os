# Local task lifetime and foreground service ownership

This source increment gives a user-started local task an explicit Android
foreground-service owner while its controller, model and isolated-display
resources are active. It is based on public commit
`09d53ccf62fb398e25b39fadeb27882d2cf1a8ef`. The public Android manifest retains
versionCode 80 and `0.80.0-local-agent-fixes`; this increment does not identify
an installed APK or a completed phone acceptance run.

## Admission: two independent prerequisites

`LocalTaskSession.schedule()` requests `LocalTaskForegroundService`
synchronously on the main thread. The normal user-button call site makes that
request while its Activity is visible, before moving the UI task into the
background. Android still decides whether this particular foreground-service
start is allowed; a refused start does not grant permission to execute.

The service request is not permission to start a controller. The same
`TaskForegroundOwner.Lease`, identified by a monotonic generation and random
token, must satisfy both prerequisites:

| Prerequisite | Required evidence |
| --- | --- |
| Durable task reservation | The serial session writer has completed the captured `pending` reservation and its success callback has run. |
| Foreground service promotion | The matching service command confirms this service has successfully called the platform `startForeground()` method. An earlier provisional promotion does not grant a different lease readiness. |

Either callback can arrive first. `claimWork()` permits one controller start
only after both have arrived for the same current lease. A stale command, a
service-start request alone, or a submitted but unfinished journal write
cannot satisfy the pair. Service intents carry only generation/token identity;
they do not contain an instruction to replay.

The four-second promotion watchdog cancels this captured start if readiness
does not arrive. It does not extend Android's own promotion deadline or
guarantee that the system will keep the process alive.

## Stop, destruction and retirement

The notification Stop action is an immutable service PendingIntent. Its data
URI includes the generation and token, so updating a newer notification does
not retarget an older Stop action. Stop, late promotion and service-destruction
callbacks are checked against the captured lease; destruction also checks the
exact service handle. The owner's `Cancellation` callback is delivered at most
once per lease; an explicit UI Stop can still call the controller's existing
idempotent stop path again.

Unexpected service destruction marks cleanup unknown and requests cancellation
of the captured task. It does not prove model or display cleanup. A late service
start may briefly promote and then stop to satisfy the platform startup
contract, but it cannot recreate an already retired controller. The service
returns `START_NOT_STICKY`; null intents, old notification actions and process
recreation contain no automatic resume, restart or tool-dispatch path.

The session retains its foreground owner until all of the following hold:

1. No start or recovery is pending and the controller is no longer running.
2. The model process/cancellation reservation is no longer busy.
3. The session writer has no outstanding write and no failed-write barrier.
4. No background/helper lease remains unreleased.
5. Any admitted controller supplies a known-clean terminal result, or the
   captured start is proved not to have admitted a controller.
6. The captured terminal session snapshot has completed its actual durable
   write and main-thread acknowledgement successfully.

`persist()` returning or the UI displaying a terminal message does not satisfy
the last condition. The journal failure hook continues to capture a particular
controller and task ID; a delayed failure cannot select a successor task.

The existing explicit owner-confirmed recovery transaction can establish a
new idle session after its own quiescence, journal and lease checks. Retiring
the keepalive after that proof does not relabel the old task's cleanup as known.
See [SESSION-RECOVERY.md](SESSION-RECOVERY.md).

## Android declarations and notification behavior

The manifest adds `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` and
`POST_NOTIFICATIONS`, plus a non-exported `specialUse` service with an explicit
subtype description and `stopWithTask=false`. Removing the UI task is therefore
not a task cancellation request. This increment does not add an INTERNET
permission, a boot receiver or an automatic service launcher.

The notification channel is configured with LOW importance, no sound or
vibration, and no badge. The platform notification builder uses
`setDefaults(0)`, `setSound(null)` and an empty vibration pattern. It supplies an
ongoing status and a Stop action, with no content intent, full-screen intent,
Activity launch, overlay or wake lock. User and system notification settings
still control the resulting presentation.

`POST_NOTIFICATIONS` is declared but this increment does not request it through
a new permission dialog or alter the user's existing choice. Android permits
a foreground service without that permission; if notifications are denied,
the notification drawer may not show this service's Stop action. The Android
task-manager notice is a different system surface. Do not report an always
available notification Stop button without checking the actual permission and
channel state. See the platform documentation for
[foreground-service launch](https://developer.android.com/develop/background-work/services/fgs/launch),
[background-start restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start),
[service types](https://developer.android.com/develop/background-work/services/fgs/service-types),
and [notification permission](https://developer.android.com/develop/ui/views/notifications/notification-permission).

This owner supports task lifetime. It neither grants cross-display privileges
nor moves an existing application task from a physical display. Display
selection, live ownership, allowed tools and business completion remain the
responsibility of their existing contracts. It does not by itself resolve a
Ctrip task already owned by the main display.

## Reproducible host checks and build history

Run from the application root with Python 3 and a JDK containing the compiler
module:

```sh
python3 -B tools/check_task_foreground.py
```

The runner compiles the complete production `TaskForegroundOwner.java` and
`LocalTaskForegroundService.java`. It executes 17 owner cases with 36 checks
and 10 service-adapter cases with 34 checks: **27 cases and 70 checks**. Android
classes and the Application/Session collaborators are explicit deterministic
test doubles. This is not an execution of the full production Session on an
Android runtime.

The cases cover both prerequisite orders, single admission, timeout,
cancellation, late Start, stale Stop/service destruction, retirement barriers,
fresh-process old intents, UI task removal and API 30/35 branches. The fixture
contains synthetic identities and performs no phone operation.

### Compatibility with existing Session host fixtures

The older qualification, journal and terminal fixtures need declarations for
the new foreground dependency. Their existing assertions, production method
extraction and canonical suite membership are unchanged. These adapters have
different boundaries:

| Existing fixture | Foreground boundary |
| --- | --- |
| `qualification-scope` | A synthetic owner and successful-promotion port let the existing pending-reservation and journal checks execute. This fixture does not execute the production owner or service. |
| `session-journal` | The complete production owner is compiled. Promotion is simulated; Session keepalive reconciliation is outside this fixture's scope. |
| `session-terminal` | The complete production owner is compiled and remains unowned. Foreground start and cancel endpoints throw if reached. |

The qualification fixture's legacy `Handler` executes callbacks inline,
including callbacks from workers; it is not Android's main Looper. Its
synthetic owner deliberately does not model an active keepalive lease or a
retirement polling loop. Passing those old assertions therefore does not prove
service promotion, Android scheduling or foreground lifetime integration. The
separate 27-case / 70-check suite executes the actual owner and service adapter
with deterministic platform doubles, within the limitations described above.

The public `prepare_fixture.py` retains its public-base method extraction and
other helpers; only the foreground-boundary metadata was added to that script.
The private development tree's unrelated shopping and Notes fixture helpers
are not part of this increment.

An earlier revision passed these host tests but failed a real SDK compile:
it incorrectly called `setSilent(boolean)` on platform `Notification.Builder`.
That method belongs to the compatibility builder. The current revision uses
the platform methods listed above, and the test double no longer invents the
unsupported method. This failure demonstrates why host doubles do not replace
an SDK build.

The selected host results establish these ownership cases only. Complete
application regression, an SDK build of the combined public increment, APK
identity/signing, real Android service behavior, local GPU/NPU inference and
simultaneous physical-screen use remain separate validation gates. No phone
or business qualification is claimed by this document or source manifest.
