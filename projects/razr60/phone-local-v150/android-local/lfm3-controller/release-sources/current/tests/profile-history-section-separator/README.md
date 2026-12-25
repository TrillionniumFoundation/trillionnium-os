# Protected-history section separator regression

This test contains synthetic task records only. The complete legacy-format evidence is reconstructed on HOST by the original complete production JAR; it is not an archived phone Snapshot or a cleanup grant.

The production rule applies only to exactly one separator LF at the end of the final Internal row before an observed Visible section. Raw text, Row.stable and strict Snapshot evidence remain unchanged. Three LF, tabs, CR, interior blank lines, unknown fields, identities, membership and order remain protected.

Run `python3 run_host.py --help` for the required current/original complete JARs and SHA256 values, the existing offline Java/javac, Android and JSON JARs, and a new output directory. Only the test harness is compiled; all production classes must report the expected complete-JAR CodeSource. The Java heap cap is 256 MiB, compile timeout 90 seconds and each Java invocation 40 seconds.

The 22 cases compare complete original/current evidence byte-for-byte, replay the original object through existing validators and reject mixed aggregate hashes, row hashes, identities, unknown fields and raw metadata. There are no Phone, network, APK, model or cleanup operations.

The original complete phone-dump replay is a separate private result. Do not include its raw fixtures, private replay harness, generated classes or HOST reports with absolute paths in this public test directory.
