# Current Hepta source snapshot: actual 233

This snapshot identifies owner version **0.233.0-geniex013-mm2**. Its source manifest, full
compiled JAR, completed signing record and separate full-JAR qualification
originals are bound in [SOURCE-PUBLICATION.json](SOURCE-PUBLICATION.json) and
[QUALIFICATION-SUMMARY.json](QUALIFICATION-SUMMARY.json). This source-publication
step does not evaluate phone installation, recovery or business acceptance and
does not build or reproduce a public APK.

## Exact source assembly

Use only the explicit `source_members` mapping. Resolve `base_commit` members
at immutable commit `e29d54c084582ceb37a895d3c01f6e7a2e00d478` and `overlay` members from this
directory. Verify each declared size, SHA256 and Git blob. The Git publication
parent is a separate identity from this source assembly base.

The complete owner manifest has 1514 members.
The public projection has 1499 members:
1463 immutable base files and 36
overlay files. There are 3 separately identified
auxiliary notice files; their historical owner/APK statements remain historical.
Private fixture and external-runtime exclusions are explicit in the contract.

The exact Java input list has 380 paths. Use that
list with implicit source discovery disabled. Do not compile a glob of the
public root or combine branch implementation files with this overlay. The
owner's compiler settings are not guessed from an earlier release; the exact
supplied owner recipe is identified separately.

## In-place update and evidence scope

Compared with the [previous published source snapshot](https://github.com/TrillionniumFoundation/trillionnium-os/tree/f8b740274fba05fe8f4bad9aa94270ddd6828b39/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current), the full
owner manifest has 18 changed, 2 added
and 0 removed members. Exact hashes and the owner build's
separate baseline/delta are in `source_manifest_verification`. These two
baselines need not be the same release.

`release-sources/current` remains the only working-tree release snapshot.
Previous source and evidence stay at their immutable publication commit; no
old result is renamed as qualification for 233. No version-specific
directory migration is repeated. [Branch differences](BRANCH-DIFFERENCES.md)
explains the source boundary. Historical public-build instructions and pins
remain historical; this publication adds no public builder or runtime binary.
