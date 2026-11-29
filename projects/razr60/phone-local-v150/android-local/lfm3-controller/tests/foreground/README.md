# Foreground task ownership host tests

From the application root, run:

```sh
python3 -B tools/check_task_foreground.py
```

Python 3 and a Java runtime with the JDK compiler module are required. The
runner compiles the actual production `TaskForegroundOwner` and
`LocalTaskForegroundService`, then runs the two test programs in a temporary
directory. The current suites contain 17 owner cases / 36 checks and 10
service-adapter cases / 34 checks; a failed assertion fails the command.

`android-stubs/` supplies deterministic Android and Application/Session test
doubles; these classes are not production dependencies. They model callback
order and inspect notification/intent state. They do not model Android process
importance, Binder, system permissions, notification rendering or OEM policy,
and do not execute the full production `LocalTaskSession` integration.

The existing qualification, journal and terminal host fixtures have minimal
dependency adapters so that their original assertions still compile and run.
The qualification fixture uses an explicit synthetic foreground owner and
successful-promotion port because its inline `Handler` is not a platform
Looper. The journal and terminal fixtures compile the actual owner, but
respectively simulate promotion or leave it unowned. Those legacy fixtures
do not establish Android foreground-service integration. Their original
assertions and production method extraction are unchanged; the actual owner
and service adapter are exercised by the separate 27-case / 70-check suite
described here.

The initial service candidate incorrectly used the compatibility-only
`setSilent` method on the platform builder. Host doubles initially allowed
that nonexistent platform method; a real SDK build rejected it. The corrected
production code and stub use platform `setDefaults`, `setSound` and
`setVibrate`, with the test asserting the corresponding values. An SDK build
remains a separate required check.

All tokens and lifecycle events are synthetic. These checks perform no phone
operation and establish no model, display, app or business qualification. Read
[LOCAL-TASK-LIFETIME.md](../../LOCAL-TASK-LIFETIME.md) for the production admission,
retirement, recovery and notification-permission contract.
