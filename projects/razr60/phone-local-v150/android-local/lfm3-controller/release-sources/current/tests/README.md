# Public HOST regression sources — 633

The actual complete-JAR qualification totals 208 cases in seven groups. See [the versioned summary](../FULL-JAR-QUALIFICATION633.json), [build entries](../BUILD.md) and [validation boundaries](../VALIDATION.md).

- [Moto history](moto-note-history/README.md): original 46 authored HOST cases.
- [Business contracts](business-contracts633/README.zh.md): original 41 cases.
- [Moto receipt compatibility](moto-receipt-compat633/README.md): original 16 cases.
- [Public Main-VD synthetic suite](main-vd-recents633/README.md): separate from the original private-carrier 18; current public execution unrecorded.
- [Calendar and paired consumer](calendar-overlap633/README.md): original 23 + 36 qualification provenance, privacy-derived Java review sources and exact consumer patch; private raw fixtures omitted.
- [Readonly login guard](readonly-login633/README.md): exact original 28-case sources plus separate 632 baseline; private raw fixtures omitted.

This source integration does not run Android, a model or private-carrier tests. Phone results remain separately versioned as 632. The original historical documentation below does not describe current 633 qualification.

## Retained historical documentation

# Public HOST regression sources

Current 589 includes the three unchanged [worker shutdown fixtures](worker-shutdown/README.md) and the three original [calendar fixtures](calendar-final-child-read/README.md). Their complete production class domains are bound to the current full JAR; original executions keep their actual JAR identities. Publication adds no business test execution.

## Retained 586 regression sources

The original eight-source group below remains unchanged and its SOURCE-MANIFEST.json keeps the executed 586 JAR pin. Its private fixture limitations remain; the entire old group is not newly executed on 589.

# Existing HOST regression sources

These eight Java sources are copied byte-for-byte from the affected complete-JAR qualifications. They are tests and authored platform carriers, not production overlays. File names retain their original version labels; actual production classes were loaded from the complete 586 JAR identified by HOST-VALIDATION.json.

The App build does not compile this directory. No HOST business suite is rerun by the public projection.

## Publicly reproducible authored cases

Using the locked JDK, full compiled-app.jar, json-20240303.jar and android.jar, compile the original sources in this directory into a separate empty test-classes directory. Keep production source discovery disabled with -implicit:none and an empty -sourcepath. The test android.os.SystemClock is an explicit HOST-only clock carrier and must never be packaged in the App.

The existing Contacts producer and App consumer can run without private Phone fixtures:

    javac -encoding UTF-8 -source 8 -target 8 -implicit:none -sourcepath /absolute/empty-source -cp "$APP_JAR:$JSON_JAR:$ANDROID_JAR" -d /absolute/test-classes tests/src/org/trillionnium/hepta/background/ContactsTwoRootLifecycleHost.java tests/src/org/trillionnium/hepta/background/ContactsCrossRootPairHost.java tests/src/org/trillionnium/hepta/local/ContactsCrossRootLocalPair.java tests/src/org/trillionnium/hepta/background/ContactsReadFixture.java tests/src/android/os/SystemClock.java tests/src/org/trillionnium/hepta/local/Contacts582AppCleanupHost.java tests/src/org/trillionnium/hepta/background/ContactsReleasedAbsenceHost.java
    java -cp "/absolute/test-classes:$APP_JAR:$JSON_JAR:$ANDROID_JAR" org.trillionnium.hepta.background.ContactsCrossRootPairHost /absolute/new-producer.json
    java -cp "/absolute/test-classes:$APP_JAR:$JSON_JAR:$ANDROID_JAR" org.trillionnium.hepta.local.Contacts582AppCleanupHost /absolute/new-producer.json /absolute/new-consumer.json "$APP_JAR" candidate "$APP_JAR"
    java -cp "/absolute/test-classes:$APP_JAR:$JSON_JAR:$ANDROID_JAR" org.trillionnium.hepta.background.ContactsReleasedAbsenceHost /absolute/new-absence.json "$APP_JAR" "$APP_JAR"

Set APP_JAR, JSON_JAR and ANDROID_JAR to absolute, matching locked inputs before using these templates. Both expected production-path arguments are the same full JAR; do not substitute a directory of modified production classes. The consumer's historical argument "candidate" means the expected fixed behavior, not permission to compile a production overlay.

The retained-absence case uses the authored F/Run carrier from ContactsTwoRootLifecycleHost; it does not call that class's private-fixture-dependent main method. Authored numeric IDs, hashes, package carriers and Binder-like Java objects are not live device authority.

## Restricted fixture-dependent checks

The full original ContactsTwoRootLifecycleHost main also includes two parser cases using a captured activities dump. ExplicitWindowConvergenceHost reads a retained target identity from an original journal before constructing its authored window proofs. Those private files, raw activities, account data, screenshot/AX records and target identities are not distributed.

The original full-JAR qualifications include these checks and are recorded only as historical HOST result pins and bounded counts. The public tree does not claim that the whole historical suite can be replayed without its missing private inputs. Do not invent replacements and label them original captures.

The separate paired Python reader checks remain in their private operational controller qualification; their production controller is not recreated by these Java test sources. This source capsule introduces no new test executor, score definition, Phone command, input authority or cleanup permission.

