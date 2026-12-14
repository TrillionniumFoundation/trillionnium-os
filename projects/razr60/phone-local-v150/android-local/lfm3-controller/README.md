# Hepta 0.233.0: Give guarded background creation its initial budget

This public source projection matches **versionCode 233**, **versionName
0.233.0-geniex013-mm2**, from the completed normal 233 build. The historical
phone-local-v150 directory name is unchanged.

**The actual complete 233 build passed all nine recorded stages, and a later
separate signature succeeded with one signer invocation. At this checkpoint,
233 has not been installed or accepted on Android. A separate public233 APK
rebuild has not been executed.**
[BUILD233-STATUS-SUMMARY.json](provenance/BUILD233-STATUS-SUMMARY.json)
records the build identities, source change and remaining verification.

## Production change

The update starts from public commit
`731e94baf8fce9e9a24de49cce54c63daf6ff1dd` and changes two production files:

- [GeneralAppResource.java](src/org/trillionnium/hepta/local/GeneralAppResource.java)
  gives a future new `create` request a 7,000 ms initial budget, replacing
  3,000 ms. The request still uses the earlier of its new deadline and the
  existing task expiry. This matches the existing launch budget and remains
  within the protocol's 10,000 ms request limit.
- [AndroidManifest.xml](AndroidManifest.xml) advances the version metadata
  from 232 to 233. The diagnostic build configuration, SDK targets and
  permissions are retained.

A saved ordinary 232 attempt allocated a background display but ended before
receiving a complete response header. Its EOF was observed one millisecond
after the original request deadline, while final scope checks and monitoring
shared that deadline. That evidence motivates the initial-budget change; it
does not identify the exact inner retained-reader refusal or prove a
successful 233 request.

The change preserves the 1,500 ms evidence freshness requirement, final scope
guard, continuous monitor, 300-second task lease and 900-second controller
lease. The 4,500 ms connection-unavailable retry window and existing launch
budget are unchanged. No in-flight request has its deadline rebased. The
232 live-evidence ordering and 231 bounded framework reader are retained.

The complete source boundary remains 1,514 members and 380 production Java
files. The public projection contains 1,499 members; four private historical
inputs and eleven external runtime binaries remain excluded. There are no
production source additions or deletions. The complete source map is
[ACTUAL233-SOURCE-MANIFEST.json](rebuild-inputs/ACTUAL233-SOURCE-MANIFEST.json):

`cd441727a968d27819eb1b2aef166285385771f8eb2e112da2c16d3d57091c31`

## Recorded build evidence

| Check | Actual 233 outcome |
|---|---|
| Complete Java/DEX/resource build | All nine recorded stages exited 0 |
| Production Java sources | 380 |
| Compiled class members | 1,716 |
| Class delta from actual 232 | GeneralAppResource.class changed; 1,715 members remained byte-identical |
| Added or removed class members | 0 |
| Unsigned APK member delta | AndroidManifest.xml, build identity and classes.dex |
| Runtime payload | 55 members retained, including 44 native members and classes2.dex |
| Separate signature | One invocation; signed payload matches the qualified unsigned payload |
| Installation | Not performed at this checkpoint |
| Independent public233 APK rebuild | Not executed |
| Android recovery, normal idle or business acceptance | Not established for 233 |

The source and class maps were reconstructed from the verified public 232
maps and the recorded two-file source/one-class delta. Their complete
canonical identities were then checked against the existing actual 233
source manifest and JAR. The APK map was read from the existing actual 233
unsigned APK. This publication preparation performed no new compilation,
signing or phone operation.

The changed GeneralAppResource class does not inherit a prior early-EOF
qualification merely because other classes are unchanged. No private fixture,
fault or stress test was rerun. Real background task acceptance remains
necessary after the normal installation workflow.

## Reproduce the public build

[PUBLIC-BUILD.md](PUBLIC-BUILD.md) documents the pinned inputs and invocation
of [build_public233.py](tools/build_public233.py). The builder verifies all
1,499 production inputs, 380 Java sources, 1,716 expected classes and the
recorded primary DEX. Its planned snapshot has 1,501 members: the production
projection plus the public builder and dependency lock.

[BUILD233-DEPENDENCIES.json](rebuild-inputs/BUILD233-DEPENDENCIES.json)
retains the published 232 tool pins, eight compiler dependencies, classpath
order, runtime members and notices. The existing
[configuration example](rebuild-inputs/CONFIG231.example.json) is reused
because its tools/JAR configuration has no version fields.

```bash
python3 tools/build_public233.py \
  --config /absolute/path/hepta233-build-config.json \
  --runtime-apk /absolute/path/hepta-local-0.233.0-geniex013-mm2-unsigned.apk \
  --out /absolute/path/hepta-public233-output-r1
```

Supply an authorized runtime APK or directory containing the same 55 pinned
members. A future successful run must match the actual 233 class and DEX
identities; its sole APK member-content difference must be the public
build-identity asset. The actual unsigned APK hash below is not a promised
hash for that future public APK.

## Actual artifact identities

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| Complete source map | 224,131 | `cd441727a968d27819eb1b2aef166285385771f8eb2e112da2c16d3d57091c31` |
| Compiled application JAR | 5,091,765 | `d6b829bcc3062fcdde819ff3689ea814c4a5b6bde19b8b90d9c092b98c657033` |
| Primary classes.dex | 5,635,828 | `17206e111c4942dee055c4052828c262e588ed1a8438684d3756ea400406ab9b` |
| Actual unsigned APK | 47,977,087 | `92de8e40bb55fdc4aac3293296103df4bb5ffe1c9e5efd17139552111de27041` |
| Actual separately signed APK | 47,990,190 | `b9d594dfbd968f2dff2b46ee90bee47c37d9cdb3f091ff0d11e8a4b12d95c565` |
| Complete build receipt | 61,691 | `34b72296131f50ecdc4bb383ea1e5486157e43bd5977b12e9605ac29a21d7dcc` |

The original build receipt retains its unsigned status. The later signature
has its own 18,916-byte receipt, SHA-256
`a03aac662b024bfb05549953a2abe09fe7ae76ae97139712acd05cd56b0a3be3`.
The certificate remains
`202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5`.
Signing does not establish installation or business acceptance.

This source update contains text, public member identities and a sanitized
status summary. APKs, JARs, DEX, model weights, signing credentials and
external native binaries remain outside the publication.

## Historical records

The [232 release checkpoint](provenance/BUILD232-STATUS-SUMMARY.json) remains
unchanged, including its original build, separate signature and installation
status. Its observations belong to that historical checkpoint. The executed
[public231 rebuild](provenance/PUBLIC231-BUILD-RESULT.json) is also retained;
it is not a new 233 execution. Use the matching source commit to reproduce an
older fixed-version builder.

The fifteen excluded inputs and their hashes remain listed in
[SOURCE-MANIFEST.json](SOURCE-MANIFEST.json) and
[EXTERNAL-INPUTS231.json](rebuild-inputs/EXTERNAL-INPUTS231.json).
Existing native integration pins and notices are retained. External tools,
runtime payload and model material must be supplied through the existing
authorized input boundary; hashes do not grant redistribution rights.
