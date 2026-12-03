# Same-process settings caller for the reviewed R6 bridge

This independent caller shares only the historical actor loading within a
process. It does not alter the bridge, ordinary actor, transport, installation
consumer, source verification, mutex, current observation, helper lifetime,
frame deadline, final AX deadline, or phone state persistence code.

The executable entry is `config_sequence.py`. Its `loaded_actor()` consumes the
complete, pinned R6 bridge, completed readonce-r4 parent READY, and completed
business-r4 export exactly once. Every subsequent capture or input calls the
unchanged `bridge.ordinary(actor, argv)`, which calls the original `actor.main()`.
The original entry therefore verifies source and installation again and obtains
its original operation lock for every action. No lock or live result is shared
between entries.

## Closed behavior

The caller accepts only the future `config-notes118-e57d-r3` session and requires
its explicit initial STATE whole SHA, generation, display ID and owner SHA.
This file has no completed session identity or phone admission embedded in it.
It refuses a released session, any attempted business Start, a business task ID,
an uncertain previous input, a physical-change latch, or an expired original
900-second lifetime. It never creates a display or session and never calls
Start, Stop, release, an App, or the task collector.

The first fresh capture must equal the root-reviewed 216062-byte home PNG
`6156c481ad6f846c7da6e71bd6f9f0303e17cc8cdf406f52769e0b66862d842a`.
Only the complete exact Button node “管理自动目标与首选模型（3 个）”, with
bounds `24 649 696 721` and the reviewed booleans, permits one tap at `(360, 685)`.

The next fresh capture must equal the root-reviewed 222257-byte dialog PNG
`147e779d4db43f251617d98bc018b1c93ce61b4b387b931f9e026c1bb09c7b87`.
Only the complete exact `android:id/select_dialog_listview` ListView node with
bounds `42 141 678 1163` permits one 400 ms scroll from `(360, 1080)` to
`(360, 180)`.

Every node binds to the actual current focused window ID, current display and
current generation. Old window IDs and old display 44 are never copied into a
new session. The full PNG comparison and exact stable node comparison are both
required. An unknown image or an unexpected order immediately returns a new
review artifact with no additional input. After two inputs there is one final
fresh capture and an unconditional return for root review, even if that image
matches an earlier reviewed image. This caller does not finish or claim to
finish the managed Notes configuration.

Every original input still independently recaptures the current PNG, checks
the original 120-second review window, obtains final current AX within the
original 1.5-second budget, checks the original physical/owned-task boundaries,
and records a consumed inspection before dispatch. There is no retry after an
original refusal or uncertain outcome.

## Cache boundary evidence

`CLOSURE.json` is a full-byte verified projection of the actual readonce-r4
recording. Its 373 recorded directory memberships contain no ordinary actor
ROOT directory, and there are no ancestor predicates on that ROOT, its parent,
`/home/qq`, or `/home`. The actor ROOT has 15 recorded immutable historical
files and 45 static path predicates. No configuration session appears among
those paths. This is a narrow statement about the recorded historical closure,
not permission to cache future live files.

`check_host.py` tests the two rule decisions with the actual reviewed PNG/AX
bytes and modified copies explicitly identified as data fixtures. It then
loads the real completed R6 parent/business chain and replays its original
installation verification before and after adding a create-only inert
HOST directory and inert log entries beneath the actor ROOT. The fixture name
begins `host-only-`; it has no STATE, nonce, helper, phone session or authority.
The test requires unchanged full proofs and complete repeated reads of all
25731 files / 1687685122 bytes, 373 directory memberships and 110506 predicates.
It refuses Phone construction, subprocess/network operations and phone locks.
The original ordinary main is never called in HOST tests.

## Execution boundary

Only root may run the caller after reviewing its source and binding a real new
session. The fixed R6 metadata describes installed118. If root upgrades119,
the caller needs an explicit independent full-source metadata derivation to the
actual119 bridge/READY/export/session. This source must not be relabeled ready
or given an old118 state as a substitute.

HOST results establish parsing, refusal, bounded sequencing and historical
closure behavior. They do not establish a successful phone input, completed
configuration, native inference, business goal, or main-screen concurrency.

## Actual HOST result

Job `1a23d2437fb-e37d-635a` finished with exit 0, complete durable output and no
stderr. All 36 targeted cases passed. The complete R6 load took 44.883 seconds;
full original installation verification took 3.182 seconds before the inert
directory, 3.208 seconds after its creation and 3.222 seconds after an additional
inert log. All three complete proofs were equal. Each cache hit still fully
read and hashed the 25731 originals and checked the 373 memberships and 110506
filesystem predicates. The observer saw no Phone constructor or forbidden
effect; original ordinary.main was never called.

The original result is 12708 bytes with SHA-256
`4a91eefb155bd7d38d57b9f1c7bc133e28e4cbd3eb6dbaeef694b0a77e7722ac`.
It is retained as `ACTUAL-HOST-RESULT.json` and at the exact AI HOST path recorded
in the delivery manifest. The 54.533-second total includes the targeted tests,
the complete load and all three independent original verification calls.
