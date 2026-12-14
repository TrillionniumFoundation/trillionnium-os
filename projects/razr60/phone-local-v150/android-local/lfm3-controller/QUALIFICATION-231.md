# Hepta 231: source, compilation and payload evidence

This record covers the normal candidate compilation, the complete 231
build, exact class comparisons, the public rebuild and one separate
signature. Actual 231 is built and signed, but has not been installed at
this checkpoint. No 231 Android timing, phone output or business
acceptance is recorded.

The original complete build records signed=false, installed=false,
android_runtime_verified=false and business_verified=false. That
receipt preceded the separate signing recorded below; its original
build scope and fields remain unchanged.

## Production change

Starting from public commit
cf008e056c2471f738ebacb8baf54051d1e6fa29, the production delta changes
BackgroundTaskOrganizer.profileRecents,
BackgroundTaskOrganizer.profileActivities and the private WM dump method
in PublicRetiredForeignReader. It adds
[BoundedFrameworkDump.java](src/org/trillionnium/hepta/background/BoundedFrameworkDump.java)
and updates the Android version metadata to versionCode 231 and
versionName 0.231.0-geniex013-mm2. There are no production source
deletions.

The existing methods retain their service identity checks, fixed dump
arguments, output caps, original error-code strings and strict UTF-8
decoding. The helper moves the synchronous read-only IBinder.dump call
to one daemon writer. The caller drains a nonblocking read end and
requires both EOF and actual writer termination before accepting a
successful result.

Only the caller consults the deadline supplier. Every observed value is
folded into a minimum, and waits are capped by the remaining interval
with 10 ms rechecks. The original methods check the deadline again after
decoding. This is the source implementation; device timing has not been
qualified by the work recorded here.

After a successful thread start, only the daemon closes the writer
descriptor. The caller can close its own read end and return while the
daemon remains running. That return does not establish worker
cancellation, writer closure, transaction completion or remote cleanup.

A process-wide slot admits one read. A new read can retire the previous
slot only after caller cleanup and actual writer termination. The
selected result is immutable, so a late worker completion cannot
replace an already selected timeout or failure with success. The writer
receives no deadline supplier, result buffer, History object or caller
dispatch callback.

## Exact source boundary

The complete 231 source manifest contains 1,514 members and 380
production Java files. It is 224,131 bytes, SHA-256
42cf4e5bff123216d7aaacb5d22fba1efd1a1d265f929f6b0f943d91aa6c93c5.
The public projection retains 1,499 of those members with their original
bytes. The same four private historical inputs and eleven external
Mobiinfer binaries remain excluded.

| Candidate production file | Bytes | SHA-256 |
|---|---:|---|
| BackgroundTaskOrganizer.java | 35189 | 70b55111d524b336dcab4cc632ae934342fccc930c7dfc537ffaf9492b10d7c3 |
| PublicRetiredForeignReader.java | 11207 | d4dd1575e29dcd2e5f270bc8cf2ff0a9e1fdb19951afef60097a259ada27142a |
| BoundedFrameworkDump.java | 7611 | 4576c08fbc3677b04f39dfc9b1068b7943101092b9c53bc7774a4f9c7a874f42 |

The retained source patch is 17,696 bytes, SHA-256
29345825597e06ea15140f743a6b143dbe05ee89d27e212d5678d4c36ef5588d.
Applying it to the two pinned 230 source files reconstructs the exact
candidate. Comparing the existing files with only the three scoped
method bodies removed found no other source change.

## Normal compilation and exact class comparison

The separate candidate compilation used the pinned JDK 17.0.21+9,
the eight compiler dependencies and the exact actual230 application
JAR, with --release 8, -proc:none, -implicit:none, an empty source path
and UTF-8 source encoding. It returned zero, emitted eight class files,
and produced no javac stdout or stderr.

The candidate compilation result is 6,267 bytes, SHA-256
8609a0bb44f71f9f257d7c691b730a4ceb36813e179a69cf5917e1b6981461c8.
The first retained compile attempt identified an unavailable public
OsConstants.EWOULDBLOCK field. The final source uses the supported
EAGAIN constant and compiled successfully.

The actual complete 231 build compiled all 380 Java files into 1,716
class members and regenerated the application DEX, resources and APK.
Its original result is 62,804 bytes, SHA-256
11a2b31831070a064ba2428f42a26079ae0f6aa01461889498eae2874224468a.
It records full_java_compilation=true and
host_regression_executed=false. The restricted
[ACTUAL231-BUILD-SUMMARY.json](provenance/ACTUAL231-BUILD-SUMMARY.json)
is 2,579 bytes, SHA-256
8dfc4fa2d9a9eaab586ba194783fe9f2c2ba1a596a968c7b0afb32a4b50c7001.

The separate comparison establishes these exact relationships:

| Comparison | Result |
|---|---|
| Normal candidate compilation to the complete 231 JAR | All eight emitted class members are byte-identical. |
| Actual230 classes retained in 231 | 1,710 members are byte-identical; the two changed existing members are BackgroundTaskOrganizer.class and PublicRetiredForeignReader.class. |
| Added class members | Four BoundedFrameworkDump family members are added. |
| Previously qualified class families | All 51 members remain byte-identical. Their earlier qualification scope is unchanged. |
| Actual230 to actual231 APK members | Exactly AndroidManifest.xml, assets/hepta-build-identity.json and classes.dex differ. |
| Existing runtime payload | All 55 declared members, including all 44 native libraries and classes2.dex, are unchanged. |

The host-only comparison record is 16,864 bytes, SHA-256
14e02b4927ec64662a5782e8974e8c8cb22c0183622d3c452c955cb86b0a6afb.
The restricted publication summary is
[HOST231-QUALIFICATION-SUMMARY.json](provenance/HOST231-QUALIFICATION-SUMMARY.json),
6680 bytes, SHA-256 7c350749b9bb3cc14d4773683e2c6b14fddef06aaf9b6912941722e02ace8a33.
It records the original evidence identities and comparison scope.
The private host record and historical fixture contents are not
published. No prior suite was rerun or relabeled as a new 231 test.

## Recorded complete-build artifacts

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| Application JAR | 5091754 | 07ba604b9a2fb04f805492c9d9d9ccd9dc1042ce195d0fd8bd4e6f7fa88d83db |
| Primary DEX | 5635600 | 5f004591c70a6a13d7394fe1f3e8e0c68bbed05c68af126d43da7e827e0caa9f |
| Unsigned APK | 47977087 | b08a7dc8ab5fed58ddf049a80d7ddc0f6a30249bedaacc00c2284080355f1a0a |
| Complete JAR member map | 307167 | fd4f9ee19e145730187d3f5df1c982555f8a645e92e701c45341f1600c3b3f25 |
| Complete APK member map | 10013 | c63086c3a0526525691afc69b8e74e2ba264a0291386de6c5997ec12f3d15b93 |

The complete member maps are
[ACTUAL231-JAR-MEMBERS.json](rebuild-inputs/ACTUAL231-JAR-MEMBERS.json)
and
[ACTUAL231-APK-MEMBERS.json](rebuild-inputs/ACTUAL231-APK-MEMBERS.json).

## Public rebuild

The ten-command public build passed with the explicit pinned inputs.
It compiled all 380 public production Java files, regenerated the
primary DEX, assembled resources and checked the unsigned APK.

All 1,716 class members and the primary DEX equal actual 231. All 68 APK
member names and all member contents match actual 231 except the
truthfully different public build-identity asset, which records the
1,499-member public projection plus its builder and dependency lock.

The exact public result is
[PUBLIC231-BUILD-RESULT.json](provenance/PUBLIC231-BUILD-RESULT.json),
16421 bytes, SHA-256 993f615dd7276c01c104c6100ec2929f8af1ea7464293ebbef299dcf0824bc4f.
The public unsigned APK is 47843890 bytes, SHA-256
ba3c1d733e00cf03ea2882f364b12368c07ebcbc01a62e1189236c4356065e1b.

The public build performs no private fixture suite, native compilation,
signing, installation, phone operation or model inference. Its output
does not replace a separate signing receipt or establish runtime
acceptance.

## Separate signature

ROOT signed the actual 231 unsigned APK exactly once. The resulting
signed APK is 47,990,190 bytes, SHA-256
8d0dc87f5847705934985afe682fc963b4e68ec57fed93e94816070ca06c2121.
The original single-signature receipt is 19,020 bytes, SHA-256
cbc5c42f543a5d9213b0c247922155e2fcfad0567bf06efc3eded5b34406bb44.
It records signer_invocations=1 and phone_operations=0.

The existing certificate SHA-256 is
202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5.
[RELEASE231-STATUS-SUMMARY.json](provenance/RELEASE231-STATUS-SUMMARY.json)
records this built, signed and not-installed checkpoint. No signing key,
password, credential source or private signing wrapper is published.

The signed actual package and the public unsigned rebuild are separate
artifacts. Signing is not installation, device runtime verification,
cleanup evidence or business acceptance. No 231 phone runtime evidence
has been supplied for this record.

## Remaining acceptance and historical evidence

This work contains no fault reproduction, simulated hang or stress
qualification, and no Android runtime check of the new read path.
Other synchronous framework operations remain outside the patch.
A daemon can remain alive after caller expiry and keep the active-read
slot occupied indefinitely; no cancellation or completed cleanup is
claimed.

The earlier 229 and 230 device and qualification records remain in
[QUALIFICATION-230.md](QUALIFICATION-230.md). Their successful and failed
transactions keep their original versions and scopes. This publication
does not establish the cause of earlier broker create failures, a
Calculator in-App answer, a flight/date/fare result, a shopping price,
saved and reopened notes, or all-app background operation.

No signing credentials, raw device records, screenshots or model
weights are included in these public build and qualification files.
