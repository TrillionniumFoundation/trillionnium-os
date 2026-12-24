# HOST test sources: current 587 and preserved 586

The new [direct-force subset](direct-force/README.md) contains four unchanged original test/runner inputs and explicit invocation instructions. Actual 587 counts and limits are in [HOST-VALIDATION.json](../HOST-VALIDATION.json). Existing eight Java files and their original SOURCE-MANIFEST.json remain the historical 586 set; those results are not relabeled as new 587 executions.

The source also includes the original source/native/tests/test_warm_runtime.py. This public closeout ran no tests. Private fixtures, Phone identities, AX/screenshots and benchmark corpus/gold are not included.

---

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
