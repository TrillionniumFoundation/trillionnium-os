# Hepta current Android source

The single current source and build entry are in
[release-sources/current](release-sources/current/README.md).
That directory describes the unsigned, uninstalled Hepta 523 source candidate with pinned OCR min320.
It contains the exact public source manifest, dependency contract, public
reconstruction result and 87 host regression checks. Phone acceptance remains
separate and pending.

See [PUBLIC-BUILD.md](PUBLIC-BUILD.md) for the entry point. Public source
verification, full explicit-input reconstruction, signing, installation and
ordinary phone acceptance are separate results.

Older root sources and development checkpoints are historical. Their immutable
pre-consolidation contents remain available at
[8b7b27fe](https://github.com/TrillionniumFoundation/trillionnium-os/tree/8b7b27feb58a264a32b0b9a498e20cdfc6ade868/projects/razr60/phone-local-v150/android-local/lfm3-controller).
They are not fallback build inputs for the current release.

See [HISTORICAL-BUILDS.md](HISTORICAL-BUILDS.md) for explicit historical reconstruction inputs.
