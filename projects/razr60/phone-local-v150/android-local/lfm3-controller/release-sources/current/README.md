# Hepta 535 source capsule

This capsule contains all 510 production Java sources and 127 supporting text
files from the complete 535 application. The source manifest and expected
2,305-class inventory bind to that complete build. Its direct source parent is
533. The existing 533 calendar returned-child handling and note parser remain.

## Reviewed changes

- Product search checks the typed operation's permitted observation transition,
  prepares a current action when no input was dispatched, and preserves the
  original deadline, ownership and one-use input checks.
- The closed calendar operation can compare the complete derived calendar panel
  while retaining window, task, display, input-channel and layout checks. Pixels
  anywhere inside that panel, including toasts and empty areas, remain part of
  the comparison. The existing full-image path remains available. A ticket
  cannot change operation family or downgrade its checks after preparation.
- MiniCPM's bounded note proposal uses the same typed create/save/reopen workflow
  and explicit owner's title and body. It does not grant unrestricted writes.
- The LFM note grammar restricts title and body to the parsed owner's exact
  string values; the original strict output validation remains in place.

The production delta contains 18 changed files, including the Android manifest,
and two new Java files. No source was removed. The retained runtime has 81
members, including 60 native libraries, all unchanged from the actual 533 build.

## Reproducibility and acceptance

See [BUILD.md](BUILD.md) for the pinned build inputs. The public build neither
downloads dependencies nor signs, installs, connects to a phone or runs a model.
The source verifier and independent full Java/DEX/resource reconstruction have
separate machine-readable reports. `STATUS.json` records completion of each
step. Original historical reports keep their original version and test scope.

Current 535 HOST qualification is reported separately from phone acceptance.
HOST regression and public reconstruction do not establish that a local model
can complete a shopping, flight or note task on a phone. The public export does
not claim signing, installation or successful phone business operations.

No model weights, runtime binaries, private device identifiers, credentials,
screenshots, task records or private test fixtures are distributed here.
The existing repository-native sources, licenses and other extra files are
preserved outside this capsule's source projection.

This capsule remains outside the repository's default Cargo product profile.

