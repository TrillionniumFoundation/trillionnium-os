# Source boundary for actual 233

The exact owner source projection is [SOURCE-PUBLICATION.json](SOURCE-PUBLICATION.json).
It is assembled from the pinned immutable base and current overlay, not from
whatever source happens to be on the publication branch. The root public
implementation and its historical build records are not rewritten by this
publication. Source additions, removals, base-to-overlay changes and the
complete explicit Java input set come from the actual owner full manifest.

The previous published release is 229 at
`f8b740274fba05fe8f4bad9aa94270ddd6828b39`. Its [immutable source and evidence](https://github.com/TrillionniumFoundation/trillionnium-os/tree/f8b740274fba05fe8f4bad9aa94270ddd6828b39/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current)
remain separate from this product. The intended publication parent is
`b611a1e69d46436054588c946e5e962132ff6e85`; this local preparer does not query or modify that Git commit.
The publisher must compare the candidate's exact expected old blobs and
expected-absent new paths at that parent before applying its write/delete list.

Owner build, signing and full-JAR qualification facts are copied only after
their original byte identities and subjects agree. Historical test schema
names are retained. No fixed source/class/test counts are inherited from the
previous release. The public source contract does not establish phone success
or public APK reproducibility. See [qualification scope](QUALIFICATION-SUMMARY.json).
