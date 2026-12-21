# Historical Android builds

The active source and unsigned build entry are documented in
[release-sources/current/BUILD.md](release-sources/current/BUILD.md).
The current CI checks that exact public projection. It does not invoke the
retired root builders or the historical native-runtime reconstruction jobs.

Historical Code18/19, v55/v56, core-phone-suite, MobiMind, UI-Venus and GenieX
records retain their original versions, source identities and results. Their
unchanged source can be obtained in a separate checkout at the commit named by
that record. The last pre-consolidation tree is
[8b7b27feb58a264a32b0b9a498e20cdfc6ade868](https://github.com/TrillionniumFoundation/trillionnium-os/tree/8b7b27feb58a264a32b0b9a498e20cdfc6ade868).

For a historical reconstruction, pass the required frozen source explicitly
through that helper's original `--app-source`, `--source`,
`HEPTA_CORE_TEST_DRIVERS` or `HEPTA_TEST_APP_SOURCE` interface. Verify the
recorded complete source manifest and tool hashes. A record may refer to an
earlier commit than the pre-consolidation tree; its own pinned identity remains
authoritative. Do not redirect these helpers to `release-sources/current`,
remove their hash checks, or insert compatibility symlinks. Older test files
with an implicit root-source default belong to the historical checkout and are
not part of current CI.

Archived workflow proposals under `validation` are historical documents, not
active GitHub Actions entry points. Preserving a device script or its recorded
command does not execute it or authorize a new phone session. Historical
successes remain results for the versions and tasks actually run.
