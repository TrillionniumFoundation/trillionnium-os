# Actual unified Hepta 228 source snapshot

This directory preserves the exact public source projection of the compiled
unified 228 owner product. It is a source snapshot and a declarative assembly
contract. **No public 228 build or APK reproducibility result is claimed.**
The recorded qualified owner JAR is identified in
[QUALIFICATION-SUMMARY.json](QUALIFICATION-SUMMARY.json).

The base is exact repository commit
e29d54c084582ceb37a895d3c01f6e7a2e00d478. Existing public production source and
historical 226 build inputs remain in place. They are not silently replaced
with a different retained-recent implementation.

## Source assembly contract

[SOURCE-PUBLICATION.json](SOURCE-PUBLICATION.json) lists every input by relative
path and SHA256. Resolve each base_commit member from the exact base module
and each overlay member from this directory's [overlay](overlay/). Verify
every declared identity before using a member.

The qualified public projection has **1,497 members**: 1,473 unchanged base
files and 24 exact overlay files. The full owner manifest contained 1,512
members. The same four private historical inputs and eleven external runtime
binaries remain excluded.

The overlay contains 20 modified Java files, two new Java files, the actual 228
AndroidManifest.xml and the model-import C/JNI source. The authoritative
java_compile_sources list contains exactly 378 paths; source_members supplies
their hashes. Use that exact set, not a recursive Java glob or implicit
source discovery. The public branch's PublicRetiredRecentShape.java remains
in the base branch but is excluded from this release's compilation.

Also retain the three auxiliary_notice_inputs from e29. They close the
original notices' relative links and bring the materialized public source
plus auxiliary documentation to 1,500 files. They are separate from the 1,497
owner-qualified public members and were not added to the original228 APK.

This is a declarative contract. It does not implement a new public builder,
compile anything, sign an APK or install a product.

## Preserve the two source histories

The actual product and the public branch use different retained-recent
implementations. [BRANCH-DIFFERENCES.md](BRANCH-DIFFERENCES.md) describes the
specific shape, current-read-context and evidence-format differences.

Replacing the public source in place would remove branch functionality.
Combining both implementations would create new source and class identities
not qualified by the recorded228 JAR. This overlay does neither.

## Build status and remaining inputs

[PUBLIC-BUILD.md](../../PUBLIC-BUILD.md) and tools/build_public226.py are
historical 226 instructions and pins. They do not build or qualify this228
snapshot. The owner 228 builder performs full378-source javac and D8, then
AAPT/resource assembly against a pinned227 donor and fixed host tools.
That private predecessor-dependent script is not a public reproducer.

A public 228 recipe still needs separate source/dependency/tool/runtime locks,
the exact1,708-class and primary-DEX targets, the model-import native bridge,
a complete non-native runtime inventory and configurable public inputs.
It must derive a public identity from those actual public inputs. The owner
identity cannot be reused as if the source/input sets were identical.

The added native member is libhepta_model_import.so,7,576 bytes, SHA256
56aa0a9b2d993c37e84aae9586369efaf2830d678f6e15bad3fcfe8a51d82908.
Its C/JNI production source is included; its binary is not published here.
The original 43 native members and classes2.dex match the public226 pins.
The remaining Kotlin built-ins and OCR assets were not independently
compared during this publication review.

Separate final-JAR HOST regressions recorded 13 cases/55 assertions and
6 cases/41 assertions. They qualify the specified owner JAR and tested cases,
not a new public APK or equivalence of the two retained-recent branches.

## Actual phone status remains separate

The sole phone lane reported one successful signed 228 installation.
Its one ordinary CLEAN attempt on display 498 returned
PUBLIC_RECOVERY_CONTROLLER_DEADLINE in the App UI. No new cleanup receipt,
ACK or business completion was available in that handoff. The product is
**not phone-qualified or established as fully usable** by this publication.
The exact cleanup phase durations were not yet measured.

These source-preservation steps perform no phone operations. Model profiles
present in source, including visual or larger profiles, do not mean their
weights were imported or their inference/business behavior was validated.
