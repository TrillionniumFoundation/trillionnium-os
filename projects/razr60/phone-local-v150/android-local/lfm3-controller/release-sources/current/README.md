# Hepta 531 source capsule

This directory contains all 508 Java sources and 126 supporting text files in
the current Android application's public source projection. The source manifest
and the 2,288-class expected inventory are taken from the actual complete 531
build. The build entry uses explicit, pinned tools and external runtime inputs.

Start with [BUILD.md](BUILD.md). [STATUS.json](STATUS.json) distinguishes the
completed owner build, HOST qualification, and standard signing from the
public rebuild and phone acceptance. [VALIDATION.md](VALIDATION.md) summarizes
the actual tests without publishing private device records.

## Changes

The 531 source carries forward the bounded General accessibility text-read
path, exact app selection, linear parsers, product editor recognition, and
Ctrip initialization checks from the preceding source. It also preserves the
later product HOME hint-subtree handling and search-proposal validation.

The retained-task cleanup adds a narrowly scoped processless Recent path. It
requires the original owner, task, user, held root and virtual display, current
process/service evidence, one effect, and the existing deadline. It does not
authorize deleting arbitrary Recent entries or another application's tasks.
Recovery-page status remains separate from business completion.

Compared with the public 529 capsule, 14 existing source files change, including
the Android manifest, and two production Java files are added. No source file
is removed. Source ancestry and actual installed predecessor are separate
concepts; installation must check the current installed identity.

## Build and acceptance boundaries

The recipe takes five pinned tools, eight compiler dependencies, and 81
authorized runtime files, including 60 native libraries. Those runtime files
are unchanged from the preceding capsule and are not rebuilt by this entry.
The source verifier has run for this projection. A separate public 531
rebuild has not been executed in this publication; its expected classes,
application DEX, and resources are pinned to the actual owner build.
The successful public 529 rebuild remains in Git history.

The complete owner 531 JAR was built and qualified on the HOST, and the existing
531 signed APK was independently verified. Version 531 phone business
acceptance remains pending. Earlier device successes and failures are not
relabeled as 531 results. A single accessibility text read verifies its one
observed field, not an entire application or an arbitrary business instruction.

No model weights, runtime binaries, private configuration, device identifiers,
signing material, screenshots, or task histories are distributed here.
The build does not download, sign, install, access a device, or execute a model.

This capsule is outside the repository's default Cargo product profile.
See [COMPATIBILITY.md](COMPATIBILITY.md) for integration boundaries. Earlier
revisions remain in Git history and are not fallback inputs for this manifest.
