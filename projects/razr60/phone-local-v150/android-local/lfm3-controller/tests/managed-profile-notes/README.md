# Managed-profile Moto Notes

This change adds an explicit work-profile Notes target. It does not move or reuse
the personal user's Notes task. The target remains an independent profile data
copy, identified by the current typed PackageManager result and full UID.

## Authority and task identity

The broker accepts the fixed notes.create operation only. The model cannot
select a component, Android user, launch flags, root token, or launch cookie.
The current profile, package, single base APK, SEND filter, exported/enabled
state, standard launch mode, task affinity, and actual full UID are checked
before the operation.

A one-use ProfileOwnedTask.NotesLaunch capability retains the original root
Binder, leaf Binder, leaf ID, window identity, and launch cookie. ActivityOptions
are bound to the same retained root and cookie as well as the leaf ID. The
original task and typed package metadata are checked before and after options
binding. Failed binding consumes the capability. A missing, replaced, reparented,
cross-user, or cross-display leaf is refused; a replacement leaf is not admitted
as the original task.

The broker's own cleanup and dispatch use the same dispatch gate. Android's
launch options are not an atomic no-fallback API against arbitrary external
system removal of the root or display. The host fixtures do not claim to prove
that stronger property. Phone qualification must retain display/root liveness,
check actual task and UID ownership, observe physical-display windows and input
focus during the operation, and confirm precise cleanup.

The launch receipt only proves a dispatched operation. Completion still requires
a matching saved list item, reopening that item, and matching the complete body
under the same managed owner. Input remains bound to the owned display and
actual target UID. Personal Notes has no authority over managed Notes completion.

## Host checks

Run from an unchanged checkout with a full JDK and the existing pinned
org.json 20240303 JAR:

~~~sh
python3 -B tests/managed-profile-notes/run_notes_ownership.py --source /absolute/repo --output /absolute/ownership-output --java-home /absolute/jdk
python3 -B tests/managed-profile-notes/run_notes_owner.py --source /absolute/repo --output /absolute/owner-output --java-home /absolute/jdk --json-jar /absolute/json-20240303.jar
~~~

The ownership runner executes the original profile broker 47 cases / 449
assertions, original root refusal 57 cases / 591 assertions, and managed Notes
24 cases / 355 assertions. Cases cover independent personal-user activity,
one-use capabilities, metadata and UID changes, exact Binder identity, task
disappearance before and during options binding, cancellation, expiry,
replacement-leaf refusal, and precise retirement.

The owner runner retains the original automatic target cases and adds 13 cases /
101 assertions for explicit work-profile owner selection, typed target handling,
natural-language body preservation, settings, and refusal to guess an owner.
Android, PackageManager, task-organizer, clock, model-asset, and scheduling I/O
boundaries are explicit fixtures. No host receipt claims phone operation or
model inference.

production_predecessor.py and its pinned data bind the complete current Broker
and Organizer bytes to their exact pre-Notes predecessors for three existing
historical source assertions. The unchanged historical inverses run afterward.
No reconstructed source is compiled: test compilation and production method
extraction continue to use the current complete files. The private-write timing
gate separately reverses only its pinned Notes Service increment before the
unchanged timing proof.
