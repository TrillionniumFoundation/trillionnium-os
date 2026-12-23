# Hepta 537 source capsule

This directory contains all 510 production Java sources and 126 supporting text files. The source manifest and 2,306-class inventory bind to the actual complete 537 build. The separate owner APK passed standard signing. **Version 537 phone business acceptance has not been run.**

Start with [BUILD.md](BUILD.md), [STATUS.json](STATUS.json) and [VALIDATION.md](VALIDATION.md). Source verification, owner build, HOST qualification, signing, installation and device acceptance are separate results.

## Source change

The direct source parent and previous public projection are 536. Only the Android version manifest and the flight-owner parser change, with no additions or removals. The parser accepts an additional complete, bounded natural-language query form with an explicit no-order/no-payment tail. It preserves the original patterns and all input, submit, permission, identity, deadline and confirmation checks.

All 536 note, product and calendar fixes remain. The 535 typed Mini note proposal, LFM grammar, product HOME behavior and calendar panel/protocol support also remain. Relative to the historical installed 535 source, six files change and none are added or removed.

## Local use

Open Hepta, select the installed local model and intended work-profile app, and enter the instruction in General mode. Automatic app selection requires an unambiguous supported app name in the instruction. Once the required on-device service permissions are available, the app runs its local worker and background broker on the phone. The HOST tools used to inspect these tests do not supply the inference response or individual tool decisions. A cable-disconnection test has not been performed.

Actions classified as requiring confirmation still wait for the phone's confirmation UI. Typed note, product and flight workflows retain their existing narrow authorization checks; neither a read-only result nor cleanup establishes arbitrary instruction completion. Model settings are stored on the phone. A task does not download an external model or grant access to an unavailable profile.

## Build and validation

The explicit-input recipe uses five pinned tools, eight compiler dependencies and 81 authorized runtime files, including 60 native libraries. Runtime bytes and dependency DEX are unchanged. The public entry does not download, sign, install, access a device or run a model.

The existing HOST regression matrix was rerun against the actual complete 537 JAR, including the changed flight parser and matching consumers. Production classes use that JAR without an overlay; auxiliary historical fixtures and comparison baselines keep their original identities. See VALIDATION.md for group counts and limits. A separate public 537 rebuild was not run; expected artifacts come from the owner build.

The successful 533 Qwen note trial remains historical 533 evidence, not 537 acceptance. Private configuration, device identifiers, task contents, signing material, screenshots, runtime binaries and model weights are excluded. Earlier revisions remain in Git history.
