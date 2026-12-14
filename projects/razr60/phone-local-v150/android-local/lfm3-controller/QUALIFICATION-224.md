# Hepta 224 qualification boundaries

## Actual public-source build

[PUBLIC224-BUILD-RESULT.json](provenance/PUBLIC224-BUILD-RESULT.json) is the
original successful result from the new public builder. Ten HOST commands
actually executed. The 375 production Java files produced 1,695 classes;
every class member and the primary DEX matched complete qualified 224.
Resource compilation, 54 external runtime-member pins including all 43
native libraries, alignment and compiled-manifest checks passed.

This public build used the declared diagnostic configuration (compile SDK
36 / target SDK 35). It used exact authorized external runtime and compiler
inputs. Native libraries were verified and packaged; they were not rebuilt.
No private fixture suite, model inference, signing or phone operation ran.

## Complete qualified owner build

The retained full build RESULT is 195,836 bytes, SHA-256
`55bb613ea7c923a1233cdedff33c4a8817f964bf3755aa380d78fed62301f655`.
Its source manifest has 1,508 members; its compiler used all 375 production
Java sources. It passed 47 commands and 21 groups against the same complete
1,695-class production JAR. The public projection excludes fifteen source
members and has its own identity, so this result is not a public-tree test
receipt.

Relative to qualified 223, four production Java families changed eleven
class files. The other 1,684 classes, all 43 native members and the dependency
DEX were byte-identical. The added recovery census group passed 38 cases /
99 assertions. The recovery UI group passed 17 cases / 93 assertions,
including the actual presentation/client and a verbatim callback HOST
harness. That harness is not an Android accessibility or lifecycle test.

The first full HOST attempt had a failure in a Linux FD-count fixture,
`imports-open-EACCES-phase-and-fd-cleanup`, at its global JVM descriptor
equality assertion. Its original RESULT SHA-256 is
`02f747a88f92729633471482ef6b31ec7055000cec27e35a02128656cd58c15c`.
The unchanged 20-case / 112-assertion fixture then passed under an independent
trace, and a fresh complete build passed with the same frozen inputs.
The exact first-run descriptor delta was not established. No failed
assertion or result was removed, and no causal claim is made from later
success.

## Separate owner installation

The owner verified one successful version-224 update: 72.97 seconds, all
306 protected original files preserved with their metadata and SHA values,
and zero UI inputs, model runs or business operations. The raw installation
receipt is retained privately; its public summary is
[OWNER224-INSTALL-SUMMARY.json](provenance/OWNER224-INSTALL-SUMMARY.json).
This used the separately signed owner artifact, not the public unsigned APK.
The subsequent normal App CLEAN attempt failed with
**RETIRED_ORIGINAL_READ_DEADLINE**. Recovery remains pending, with zero ACK or
business operations; local-model business acceptance is incomplete.

## Device and business status

Neither HOST result proves completion of a recovery on the installed phone,
a shopping action, a flight lookup or note creation. It does not establish
55-app compatibility, audio isolation, temperature or inference speed.
Existing blocked/cleanup-unknown device records keep their original status.

The source retains task/user/package/window ownership and cleanup checks.
Main-display-off checks and virtual-display rendering alone do not prove
coexistence with active user operation, audio focus or hardware sensors.
Those properties require separate device observations and acceptance.

The older [QUALIFICATION-SCOPE.md](QUALIFICATION-SCOPE.md) is retained as its
historical opt-in scope contract. Its older version-specific results must
not be read as qualification of this new public artifact.
