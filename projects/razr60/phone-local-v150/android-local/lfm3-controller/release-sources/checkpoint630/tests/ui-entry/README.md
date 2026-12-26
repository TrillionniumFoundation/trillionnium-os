# UI entry filesystem regression

LocalModelMenuAvailabilityTest exercises the real public production classes.
It creates sparse files at the declared lengths, reads no model-weight bytes,
and removes its temporary files. It performs no Android or phone operations.

First complete the public build described in ../../BUILD.md. Use the same
pinned JDK and all eight compiler dependencies from the explicit build
configuration. Compile this test with --release 8, -proc:none, -implicit:none,
an empty -sourcepath and UTF-8 encoding. Put the public compiled-app.jar first
on that classpath. Write test classes outside the source checkout.

Run org.trillionnium.hepta.local.LocalModelMenuAvailabilityTest with the test
classes followed by that same classpath and one new empty scratch directory
argument. The recorded result is 54 checks, zero failures and temp_removed=true;
the scratch directory must be empty afterward. The exact test source and
public application JAR pins are in ../../UI-ENTRY-HOST-TEST-RESULT.json.

File presence and length are menu hints. They never replace the existing
save-time hash, memory, runtime and model checks, and do not establish phone
task acceptance.
