# Calendar lower auxiliary overlap: replay and paired-consumer sources

The actual 633-r2 geometry qualification passed 23 cases / 421 checks, with a separate original 632 replay reproducing the captured failure. The paired consumer passed 36 cases with 75 consumer checks and 193 actual complete-JAR producer checks. Original RESULT/CASES identities and CodeSource classes appear in `../../FULL-JAR-QUALIFICATION633.json`.

The two Java sources here are public review derivatives. Only private task/generation literal comparisons are replaced by exact SHA-256 comparisons. Original complete fixture-byte pins, cross-record joins, OCR rows, geometry assertions and check counts remain. `SOURCE-PROVENANCE.json` records original and public source hashes. These public derivatives have not run and are not substituted for the original completed qualification.

Raw OCR/AX originals are not distributed. Repeating the original-input checks needs authorized exact copies; no synthetic carrier is advertised as the real failure. The harnesses do not execute Android filesystem or UI operations.

Compile only the test classes against the locked dependencies and complete final JAR with an empty sourcepath. The geometry main takes `integrated evidenceDirectory final633Jar final633Jar output`; the producer bridge takes `evidenceDirectory final633Jar output`. Both geometry/JAR locations must identify the same complete JAR. Check every source, dependency, JAR and fixture pin before and after replay.

`TEST_PAIR.py` is the exact original 36-case Python test. It requires the whole original and paired consumer modules under its named local subdirectories and verifies their full hashes. Those operational modules and private deployment inputs are omitted. `CONSUMER.patch` is a zero-context diff of the exact pinned original/candidate modules (use `--unidiff-zero`); it preserves the reviewed single-function change to `verify_date_only_geometry_v2`; it is review material, not a deployment script. Strict original projection, row, cell, point, auxiliary-box and proof checks remain; no broad field allowance, input permission or price claim is added.

The production controller must pair this consumer with the new Java producer: the old consumer refuses the new overlap proof. This directory neither installs nor starts a controller.
