# Source boundary for actual 236

The exact owner source projection is [SOURCE-PUBLICATION.json](SOURCE-PUBLICATION.json).
It is assembled from the pinned immutable base and current overlay, not from
whatever source happens to be on the publication branch. The root public
implementation and its historical build records are not rewritten by this
publication. Source additions, removals, base-to-overlay changes and the
complete explicit Java input set come from the actual owner full manifest.

The previous published release is 233 at
`c896c962c7a0ef99a75f9e3936e802638f21ad1a`. Its [immutable source and evidence](https://github.com/TrillionniumFoundation/trillionnium-os/tree/c896c962c7a0ef99a75f9e3936e802638f21ad1a/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current)
remain separate from this product. The intended publication parent is
`c896c962c7a0ef99a75f9e3936e802638f21ad1a`; this local preparer does not query or modify that Git commit.
The publisher must compare the candidate's exact expected old blobs and
expected-absent new paths at that parent before applying its write/delete list.

Owner build, signing and full-JAR qualification facts are copied only after
their original byte identities and subjects agree. Historical test schema
names are retained. No fixed source/class/test counts are inherited from the
previous release. The public source contract does not establish phone success
or public APK reproducibility. See [qualification scope](QUALIFICATION-SUMMARY.json).
