# Source boundary for actual 239

The exact owner source projection is [SOURCE-PUBLICATION.json](SOURCE-PUBLICATION.json).
It uses the pinned immutable base plus the current overlay. The root public
implementation and its historical build records remain unchanged.

The previous complete published source is actual 236 at 9e53c839299d3ea877dd4602e5e8aab9fa9542e1;
its [immutable sources and evidence](https://github.com/TrillionniumFoundation/trillionnium-os/tree/9e53c839299d3ea877dd4602e5e8aab9fa9542e1/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current) remain separate.
The intended publication parent and compare-and-swap lease are 49b9f0a4e3f2a4c26ae12c77a89bd20bd712b110.
The immutable source assembly base remains e29d54c084582ceb37a895d3c01f6e7a2e00d478. Read-only Git observations
confirmed that the four source documents and complete overlay tree still
match the 236 publication; DEVICE-STATUS.md is an additional current document
and must remain untouched by this source bundle.

## Source changes

The full owner-manifest comparison yields 13 changed and 2 added
paths, with zero removals. Incremental 236-to 237, 237-to 238 and 238-to 239 deltas
contain 5, 12 and 2 paths, respectively. Their union contains 15
paths. The actual 239 build baseline is 238; the cumulative public update
baseline is 236. The full identities are retained in source_manifest_verification.

These three paths change selection from the immutable base to the overlay:

- src/org/trillionnium/hepta/background/ProfileTaskPlatform.java
- src/org/trillionnium/hepta/local/LocalModelReceiveFile.java
- src/org/trillionnium/hepta/local/LocalModelReceiveProvider.java

The two added product sources are GeneralAppPartialPrepareCleanup.java and
PublicProfileReadGate.java. Incremental 238-to 239 changes only AndroidManifest.xml
and ProfileTaskFragments.java; the latter corrects the Android HIDDEN_UID regex
initialization failure. The public projection has 1502 members,
including 44 overlay entries. The 15 excluded private-fixture or
external-runtime members and three auxiliary notices retain their exact mapping.
No private HOST fixture or maintenance-only helper is added to the product.

## Distinct evidence subjects

The signed 239 product has 383 explicit Java inputs and
1739 compiled classes. Its12 current-JAR runtime invocations
were newly executed against that exact compiled JAR, with no reused runtime
passes. Reused fixture compilation and historical fixture schema names are
declared separately. The earlier failed qualification remains failed.

The Android 48-case pass is a fixed-candidate overlay probe over installed 238.
It proves candidate initialization and equality of 48 fixture results on the
actual Android runtime; it does not establish installed 239 business behavior.
Only aggregate results and bytes/SHA256 evidence references are published.

The later fixed-overlay independent checker exited 70 with
PHYSICAL_OMITTED_PROFILE_PROCESS_MISSING. At this source preparation, installed
version 238 and the unrecovered pending task remain, and business successes
are zero. The checker preserved the original journal/protected state and
removed its temporary overlay. The historical 238 installation receipt is
not a 239 installation receipt and its old idle observation is not current.
DEVICE-STATUS.md tracks subsequent real installation, recovery and business
results without rewriting immutable source or qualification evidence.

## Publication lease and scope

The publisher must verify each exact expected old blob and each expected-absent
new overlay path at the stated parent, then update the branch using a matching
HEAD lease. The write list contains 15 source entries and the four existing
source documents. It excludes DEVICE-STATUS.md and contains no deletions,
new version directory, model, APK, raw private Phone data, private fixture
or runtime binary.

This update claims neither public APK reproducibility nor completed shopping,
flight search, note taking, all-App background execution, Android deadline
success or NPU throughput. Those conclusions require their own real execution
evidence.
