# Hepta 225 qualification boundaries

## Actual public-source build

[PUBLIC225-BUILD-RESULT.json](provenance/PUBLIC225-BUILD-RESULT.json) is the
original successful result from the version-225 public builder. Ten HOST
commands executed. The 375 production Java files produced 1,695 classes;
every class member and the primary DEX matched complete qualified 225.
Resource compilation, 54 external runtime-member pins including all 43
native libraries, alignment and compiled-manifest checks passed.

This public build used the diagnostic configuration (compile SDK 36 /
target SDK 35). It used exact authorized external runtime and compiler
inputs. Native libraries were verified and packaged; they were not rebuilt.
No private fixture suite, model inference, signing or phone operation ran.

## Complete qualified owner build

The retained complete build RESULT is 195,605 bytes, SHA-256
2e2a94445e603e9b8131c56e91dc1597ad61423d39f770dc04bff136220ab636.
Its source manifest has 1,508 members; its compiler used all 375 production
Java sources. It passed 47 commands and 21 groups against the same complete
1,695-class production JAR. The public projection excludes fifteen source
members and has its own identity, so this result is not a public-tree test
receipt.

Relative to qualified 224, the production-source delta is the existing
live-evidence construction order in PublicProfileRecoveryMain.java and
the manifest version. Two class files in that family changed; the other
1,693 classes, all 43 native members and classes2.dex remained byte-identical.
No new observation, retry, authorization or timing-budget extension was added.

The former census and recovery-feedback qualification is retained in
[QUALIFICATION-224.md](QUALIFICATION-224.md). Its original failures and
subsequent HOST results keep their own subjects. The 225 build does not
erase those records or establish a complete fix for device timing failures.

## Separate owner installation checkpoint

The authorized operator reviewed one successful version-225 update:
72.4234 seconds, all 310 protected original files preserved with metadata
and SHA values, including the five model files, and zero UI inputs, model
runs or business operations. The raw receipt remains private; the public
summary is [OWNER225-INSTALL-SUMMARY.json](provenance/OWNER225-INSTALL-SUMMARY.json).
It concerns the separately signed owner artifact, not the unsigned public APK.

The subsequent single normal App CLEAN attempt completed and was rejected
with **PHYSICAL_HISTORY_CANDIDATE_IDENTITY**. Its terminal state was
FAILED_PROCESS_COMPLETE. During the 45.00008708-second quiet interval,
the phone-command count did not change. Cleanup remained unknown, the
lease was not retired, and the original pending marker remained intact.
There were zero ACK and business operations. Successful completion of the
operator entry process does not mean the recovery passed.

The preceding version-224 normal recovery failure remains recorded as
RETIRED_ORIGINAL_READ_DEADLINE. The 225 result reached a different rejection
predicate; it does not prove that every timing-sensitive path is fixed.

## Device and business status

HOST verification does not prove recovery on the installed phone, a shopping
action, flight lookup or note creation. It does not establish 55-app
compatibility, audio isolation, temperature or inference speed.
Blocked and cleanup-unknown device records retain their original status.

Task/user/package/window ownership and cleanup checks remain in production.
Main-display-off checks and virtual-display rendering alone do not prove
coexistence with active user operation, audio focus or sensors. Those
properties require separate device observations and acceptance.

The older [QUALIFICATION-SCOPE.md](QUALIFICATION-SCOPE.md) remains a
historical opt-in scope contract. Its older version-specific results are
not qualification of this new public artifact.
