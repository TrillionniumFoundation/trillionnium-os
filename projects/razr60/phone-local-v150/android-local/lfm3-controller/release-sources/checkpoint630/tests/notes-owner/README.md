# Portable Notes owner checks for release 609

These two harnesses load production classes from the complete public application JAR. They compile no production source and add no production overlay.

The complete-owner suffix group has 35 cases / 118 checks; quoted line feeds have 24 / 138. The two groups preserve the original release 609 expectations. Public fixtures are newly authored examples with different titles, numbers and bodies. They are not the original device instructions, a new Phone test, a new inference run, or an additional 59 cases to add to the qualification total.

Only diagnostic case labels were changed in the original harness source to identify the authored examples. The branch logic, assertions, negative cases and counts remain unchanged. [Input pins and lineage](INPUTS.json) identify the original harness bytes without exposing private HOST paths.

## Run

Supply the exact build tools and JSON dependency described in the release's EXTERNAL-INPUTS.json, using the same config as the public build.

```sh
python3 -I -B tests/notes-owner/run.py --jar /absolute/new-public609-build/compiled-app.jar --config /absolute/build-config.json --out /absolute/new-notes-check
```

The runner verifies the complete JAR and tool/dependency hashes, compiles only the two named harness classes with an empty source path, verifies all five production CodeSources for each group, and checks input stability after execution. Its output directory must be new and outside the public source tree. The compact result is safe to publish; raw local logs retain local file URIs and are not part of this source distribution.

## Supported boundary

A complete new-note instruction may specify exact quoted title/body fields plus save, leave, list reopen and verification. The parser does not choose an App or grant extra tools. Extra deletion, sending, purchases, other targets, ambiguous fields, malformed quotes and unconsumed instructions remain negative cases. Original title/body UTF-16 spans and payload bounds remain checked.

Qualified quoted LF bodies retain exact bytes. The inherited parser can recognize CRLF, but the earlier production GeneralAppTaskIntent still refuses CR. The CRLF case explicitly checks that refusal; a parser-level match is not whole-task admission.

This package tests parsing and authority boundaries only. It does not prove a Note was saved, reopened, or read on a device. Actual task and cleanup receipts are a separate evidence domain.
