# Existing direct-force HOST tests for 587

The four files under tests/ are byte-for-byte copies of the final-source/full-JAR qualification inputs. The nested directory preserves original relative paths. They are authored tests, not production overlays or Phone operators. No test was executed by this public closeout.

The native runner creates only its own synthetic children. One positive case verifies real pidfd SIGKILL; negative cases normally close their fixtures. The generated positive-pair.json contains this local test run's identities, not private benchmark corpus/gold or Phone evidence.

Use a Linux HOST supporting pidfds, a complete locked source tree, and new empty output paths:

    python3 -I -B tests/direct-force/tests/BUILD_NATIVE_HOST.py --source-root /absolute/capsule/source --out /absolute/new-native-build
    python3 -I -B tests/direct-force/tests/RUN_NATIVE_HOST.py --binary /absolute/new-native-build/native-fixture --out /absolute/new-native-cases

Compile only OwnedDirectForceHost.java with the locked JDK and all eight compiler inputs in EXTERNAL-INPUTS.json compiler_order. APP_JAR is the complete 587 compiled-app.jar; COMPILER_CP contains the eight absolute JAR paths in that order. TEST_CLASSES is a new empty directory outside source:

    javac --release 8 -proc:none -implicit:none -sourcepath "" -cp "$APP_JAR:$COMPILER_CP" -d "$TEST_CLASSES" tests/direct-force/tests/OwnedDirectForceHost.java
    java -cp "$TEST_CLASSES:$APP_JAR:$COMPILER_CP" org.trillionnium.hepta.local.OwnedDirectForceHost /absolute/new-native-cases/positive-pair.json

All four production CodeSource entries printed by the Java harness must name that complete JAR. Do not prepend an overlay of production classes. The original private convenience RUN_JAVA_HOST.py used a workspace-specific compiler receipt and is not published; these are its existing javac/java operations with explicit inputs.

Recorded final qualification: native 12 cases / 87 checks, Java 41 cases / 94 checks. Java uses a fake Process/clock and the real HOST native receipt pair. This does not establish Android Stop, vendor initialization cancellation or forced exit on the phone.
