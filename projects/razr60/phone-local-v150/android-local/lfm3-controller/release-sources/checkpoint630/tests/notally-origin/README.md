# Notally ownership identity regression

Build the public source as described in ../../BUILD.md. Compile the included
Java test with the same pinned JDK, --release 8, -proc:none, -implicit:none,
an empty -sourcepath and UTF-8. Put the public compiled-app.jar first on the
classpath, followed by all eight compiler dependencies. Write test classes
outside the checkout. Run org.trillionnium.hepta.local.NotallyOriginIntegerIdentityTest
with no arguments and the test classes before that production classpath.

The recorded result is 33 checks, zero failures. The test exercises the real
requireEdit path with synthetic ownership evidence. Exact Integer and Long
values are accepted; truncation, non-integral types, changed ownership,
different live runs, physical displays and personal profiles remain rejected.
The production JAR, test source and stdout pins are in
../../NOTALLY-ORIGIN-HOST-TEST-RESULT.json. There are no Android, model or
phone operations. The three-check original 521 bug reproduction is recorded
separately and is not a claim of phone or business acceptance.
