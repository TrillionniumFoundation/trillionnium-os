# Hepta 533 source capsule

This directory contains all 508 production Java sources and 126 supporting
text files in the Android application's public source projection. Its source
manifest and 2,288-class expected inventory bind to the actual complete 533
build. The build entry uses explicit, pinned tools and external runtime inputs.

Start with [BUILD.md](BUILD.md). [STATUS.json](STATUS.json) separates source
verification and HOST qualification from public rebuild, signing, installation,
and phone business acceptance. [VALIDATION.md](VALIDATION.md) reports test
scope and device observations without publishing private records.

## Changes from the public 531 source

Four Java files and the Android manifest change; no source is added or removed.

- Action-decision parsing preserves the reviewed JSON field-order handling.
- Product search preserves the reviewed bounded carousel/hint transition handling.
- Note-field parsing recognizes the closed create-note instruction's comma-led
  save/leave/reopen suffix while retaining exact literal spans and restrictions
  on modifying existing notes.
- Calendar date dispatch validates the returned receipt against the same child,
  action, task, source and window identity before consuming it. The existing
  checks before input, one-use authority and independent fresh date read remain.

The direct source parent is version 532, whose action/product changes are
preserved. That source ancestry is distinct from the historical installed
predecessor, version 531. A normal installation must inspect the actual current
identity and satisfy its original locked admission checks.

The prior bounded single-field accessibility read, exact app selection, linear
parsers, product editor recognition, initialization checks, recovery display
and narrowly scoped processless retained-task retirement remain in the source.
These capabilities do not imply completion of arbitrary application tasks.

## Build and acceptance boundaries

The recipe takes five pinned tools, eight compiler dependencies and 81
authorized runtime files, including 60 native libraries. Those runtime files
are unchanged and are not rebuilt by this entry. The source verifier has run
for this projection. A separate public 533 rebuild has not been executed here;
expected classes, application DEX and resources come from the actual owner
build. The successful public 529 rebuild remains historical.

The actual complete 533 JAR passed focused HOST qualification. Unchanged 531
components are explicitly identified as inherited evidence, not new 533 test
executions. Version 533 phone business acceptance remains pending. A historical
531 Qwen observation verified a single AX field; its workflow/business result
was not successful. Its timings are reported separately in VALIDATION.md.

No model weights, runtime binaries, private configuration, device identifiers,
signing material, screenshots or task histories are distributed here.
The public build does not download, sign, install, access a device or run a model.

This capsule is outside the repository's default Cargo product profile.
See [COMPATIBILITY.md](COMPATIBILITY.md) for integration boundaries. Earlier
revisions remain in Git history and are not fallback inputs for this manifest.
