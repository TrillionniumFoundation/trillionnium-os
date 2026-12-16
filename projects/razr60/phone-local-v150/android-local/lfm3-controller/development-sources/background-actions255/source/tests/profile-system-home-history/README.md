# Dormant profile HOME history regression

This test covers the public-mode history classifier used while recovering an
interrupted managed-profile business session. Android can retain a dormant
framework HOME forwarding task under the profile's system UID (app ID 1000).
That task is not an application UID, and rejecting it as an ambiguous foreign
application blocks recovery of an unrelated target.

The change recognizes only the complete framework forwarding pair, the profile
system UID, the HOME role and intent, matching root and affinity, physical
history display, empty activities, non-visible/non-perceptible state and no
picture-in-picture child. Every claimed field must occur exactly once.
Selected-target package and UID hints still veto the classification first.

All rows remain in raw and normalized history evidence and comparisons.
This does not authorize task mutation or cleanup and does not replace fresh
TaskInfo, window, UID, scope or ownership checks.

## Run

Provide JDK 17, a standard Android SDK android.jar and the pinned
org.json 20240303 JAR (SHA-256
`3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed`):

```sh
python3 tests/profile-system-home-history/run_host.py \
  --source . \
  --output /tmp/hepta-system-home-history-result \
  --java-home /path/to/jdk-17 \
  --android-jar /path/to/Android/sdk/platforms/android-36/android.jar \
  --json-jar /path/to/json-20240303.jar
```

The output directory must not already exist and must be outside the source
tree. The test compiles the actual current source dependency closure rather
than using old product classes or substituted parser implementations.

The default fixtures are explicitly synthetic and contain no captured phone
dumps. Positive cases preserve the complete system row and unrelated app rows.
Counterexamples cover identity, role, active/visible state, target hints,
physical-display limits, missing/duplicate/conflicting fields, and changing
history. A changed system row must still fail the stable-history comparison.

Optional private raw replay accepts `--actual-marker`, `--actual-recents` and
`--actual-activities`. It calls the production currentPhysicalAbsence path with
the full raw pair and real target wire, including TaskFragment joins. The host
clock is deliberately synthetic; no replay is a current device authority.
`--history-source` plus `--expected-actual-error` can reproduce an original
classifier rejection using the unchanged old Java file.

No test invokes ADB, signs or installs an APK, mutates a phone, runs a model,
or claims Android business or cleanup completion. Real device observations
and recovery confirmation are separate gates.
