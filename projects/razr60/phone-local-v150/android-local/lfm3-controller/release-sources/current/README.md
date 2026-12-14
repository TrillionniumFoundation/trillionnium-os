# Current Hepta source snapshot: actual 229

This directory contains the exact public source projection of the compiled
recovery 229 owner product, version **0.229.0-geniex013-mm2**. The `current`
path keeps one release source overlay in the working tree; its manifest and
evidence identify the version explicitly. **No public 229 builder or APK
reproducibility result is claimed. Installation, recovery and business
acceptance remain pending in this source record.**

The previous 228 snapshot and its original evidence remain available at the
[immutable 228 Git snapshot](https://github.com/TrillionniumFoundation/trillionnium-os/tree/3ae45a314fdde4302db58ef1969815ffd9185718/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/228). They have not been relabelled
as 229 qualification, and the old source directory is not duplicated here.

## Source assembly contract

[SOURCE-PUBLICATION.json](SOURCE-PUBLICATION.json) keeps the exact assembly
base e29d54c084582ceb37a895d3c01f6e7a2e00d478. Resolve `base_commit` members
from that immutable base module and `overlay` members from this directory's
[overlay](overlay/). Verify every declared identity before use. The parent
Git publication commit is a separate identity from the assembly base.

The public projection contains **1,497 members**: 1,473 base files and
24 overlay files. Its full owner manifest contains 1,512 members; the same
four private historical inputs and eleven external runtime binaries remain
excluded. The overlay includes 20 modified Java files, two added Java files,
the actual Manifest and the model-import C/JNI source.

The exact `java_compile_sources` list still contains **378 paths**. Use this
set with implicit source discovery disabled. PublicRetiredRecentShape.java
remains in the public branch but is excluded from this release's compile
set. The two additional compiled classes in 229 are nested classes, not two
new Java source inputs.

The three `auxiliary_notice_inputs` retain their original e29 contents and
close the original notices' relative links. They bring the materialized
public source plus auxiliary documentation to **1,500 files**. They remain
separate from the owner source manifest. This source publication adds them
to no APK; their explicit historical 228 status remains historical.

## Exact change from 228

The full manifest has the same 1,512 keys. Exactly three members change:

| Member | Change |
|---|---|
| AndroidManifest.xml | Only versionCode and versionName change to 229. |
| PublicProfileAbsenceRecovery.java | Reuse the verified full-history facts within one validation call. |
| PublicProfileRecentHistory.java | Add validation-owned, same-thread verified evidence with original JSON/context rechecks. |

The two Java changes retain the complete per-sample replay and cross-sample
comparison. Their implementation prevents tokens being serialized or reused
by another validation call or thread. This is a description of the exact
source delta and the bounded HOST evidence, not a measured phone speedup.
The other 21 overlay source files remain byte-identical to the 228 snapshot.

The full 229 source manifest was reconstructed from the verified 228 mapping,
these exact two Java files, and the owner's two-attribute Manifest change.
Its complete 223,860 serialized bytes match the actual owner build's SHA256
5318ee0c5bae93096db0618f491693a90bf96e03cc22617c7a3b948e1460cdc0.
This verification does not claim a new remote read of the full manifest.

## Build and qualification scope

[QUALIFICATION-SUMMARY.json](QUALIFICATION-SUMMARY.json) identifies the actual
owner build, **5,080,001-byte full JAR with 1,710 classes**, signing result
and signed APK. The actual owner build uses JDK 17.0.21+9 `javac --release 8`,
`-proc:none`, `-implicit:none`, and an empty source path. It performs full
378-source compilation and D8, then resource/APK assembly using its pinned
actual 228 predecessor. That private predecessor-dependent recipe is not a
public 229 reproducer.

Separate tests against that exact full JAR passed **6 cases/41 assertions**
for the production Main/Capture/transport/receipt chain and **5 cases/25
assertions** for receipt and identity/refusal boundaries. They compiled no
replacement production classes and used zero production shadows. The
build result's original `host_regression_executed:false` is retained; these
later executions are recorded separately. Old 228 tests and temporary
overlay tests with a different class/target identity are not inherited.
Historical test class and report schema names remain unchanged.

All 44 native payload members and the dependency DEX were preserved by the
actual 229 owner build. The unchanged model-import bridge production C
source is included; native binaries are not published. The earlier 228
comparison against public 226 is kept in its historical record. The full
Kotlin built-in and OCR asset set was not independently compared for this
publication.

[PUBLIC-BUILD.md](../../PUBLIC-BUILD.md) and `tools/build_public226.py` remain
historical 226 instructions and pins. A public 229 recipe still needs its own
dependency/tool/runtime locks, exact 1,710-class and primary-DEX targets,
model-import JNI input, complete non-native inventory, configurable public
inputs, and a public identity derived from those inputs. Neither a copied
owner identity nor a source overlay establishes an APK reproduction.

## Preserve distinct source histories and device evidence

[BRANCH-DIFFERENCES.md](BRANCH-DIFFERENCES.md) records the separate public and
actual retained-recent implementations. The public `src`, root 226 Manifest,
PublicRetiredRecentShape and all 15 historical 226 build/source pins remain
unchanged. Mixing those sources with this overlay creates a different,
unqualified class set.

The owner sign record passed once and binds the exact 229 build and APK.
Signing is not installation, cleanup, ACK or business acceptance. No actual
229 installation or recovery original is included in this publication
review, and **229 is not phone-qualified** by this source snapshot. The
predecessor 228 display-498 CLEAN deadline remains only a historical 228
result at the immutable link above.

These publication steps perform no phone operations, builds, signing,
installation or model inference. Profiles present in source do not establish
that their weights were imported or their tools completed a phone task.
