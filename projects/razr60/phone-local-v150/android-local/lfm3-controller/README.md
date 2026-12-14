# Hepta 0.232.0: Capture live recovery evidence before recents

This public source projection matches **versionCode 232**, **versionName
0.232.0-geniex013-mm2**, from the actual complete 232 build. The historical
phone-local-v150 directory name is unchanged.

**At this checkpoint, actual 232 has been built, signed once and successfully
installed. General recovery, normal idle, Android runtime behavior and
business acceptance have not been verified for this update.**
[BUILD232-STATUS-SUMMARY.json](provenance/BUILD232-STATUS-SUMMARY.json)
records the build, separate signature and actual installation receipt
(14,628 bytes; SHA-256
`16efe1a17c56815ecad29f62f11cc15755f05f65b37a53b592b13673ba3037c6`).
Installation success does not establish completion of General recovery or
business acceptance.

The earlier [231 installation checkpoint](provenance/INSTALL231-STATUS-SUMMARY.json)
is retained unchanged. It records one successful installation and preservation
of 37,083 inventory entries, nine metadata fields, six GGUF models, settings
and General state. Those preservation counts belong to the 231 receipt;
they are not substituted for observations from the 232 installation.
The 231 checkpoint retained the pending General journal and did not establish
normal idle, completed General recovery or business acceptance.

## Production change

This update starts from public commit
790f633f272b381656f376cedfbd3f5ac696a273 and changes two production files:

- [GeneralAppRecoveryMain.java](src/org/trillionnium/hepta/background/GeneralAppRecoveryMain.java)
  now creates `liveProof` immediately after validating the live task
  snapshot, before the recents read. Response assembly reuses that JSON
  object. This keeps live-evidence materialization next to the live checks
  instead of placing the recents read between them.
- [AndroidManifest.xml](AndroidManifest.xml) advances the version metadata
  from 231 to 232. The build variant, SDK targets and permissions are retained.

The complete source boundary remains 1,514 members and 380 production Java
files. The public projection contains the same 1,499 members, with only the
two hashes above changed. Four private historical inputs and eleven external
runtime binaries remain excluded. The exact complete source map is
[ACTUAL232-SOURCE-MANIFEST.json](rebuild-inputs/ACTUAL232-SOURCE-MANIFEST.json):

`0c36e928e5bf39483aeb7a6a0d88039953873991bc540bee3fc9fbf04d136c4a`

There are no production source additions or deletions. The 231 bounded
framework-read implementation is unchanged. It still uses one daemon
writer and a caller-owned nonblocking read end, keeps the earliest observed
absolute deadline, and requires EOF plus actual writer termination for
success. Output limits, strict UTF-8 handling and fixed dump arguments remain
in place. A timeout does not establish worker cancellation or writer cleanup;
the active-read slot stays occupied until caller cleanup and actual worker
termination. Service lookup and other framework reads remain outside that
patch. The earlier rationale and limits are retained in
[QUALIFICATION-231.md](QUALIFICATION-231.md).

## Recorded HOST evidence

| Check | Recorded 232 outcome |
|---|---|
| Complete Java/DEX/resource build | Passed all nine recorded commands |
| Production Java source count | 380 |
| Class members | 1,716 |
| Class delta from actual 231 | Two members in the GeneralAppRecoveryMain family changed; 1,714 were identical |
| Retained framework-read classes | All eight members identical to actual 231 |
| Earlier qualified class members | All 51 members identical; historical qualification was not rerun |
| Actual unsigned APK member delta | AndroidManifest.xml, build identity and classes.dex |
| Runtime payload | All 55 runtime members, including 44 native members and classes2.dex, preserved |
| Separate signature | One invocation; signed payload equals the qualified unsigned payload |
| Actual installation | Successful 232 installation recorded in its separate receipt |
| Independent public232 APK rebuild | Not executed in this publication preparation |
| Android recovery or business acceptance | Not established |

The source map and class map were reconstructed from the prior public
projection and the actual two-file source delta, then checked directly
against the existing actual232 source manifest and JAR. The APK member map
was read from the existing actual232 unsigned APK. These are static identity
checks; no APK, JAR, model or complete old build directory was copied to
prepare this publication.

The original build receipt still records `signed=false` and
`host_regression_executed=false`. The later signature and installation are separate events.
No fault simulation, stress test, private fixture qualification or device
recovery result is inferred from compilation or signing.

## Reproduce the public build

[PUBLIC-BUILD.md](PUBLIC-BUILD.md) describes the pinned inputs and invocation
of [build_public232.py](tools/build_public232.py). The builder checks 1,499
production inputs, 380 Java sources, 1,716 expected class members and the
recorded primary DEX. Its planned source snapshot contains 1,501 members:
the production projection plus the builder and dependency lock.

The existing [configuration example](rebuild-inputs/CONFIG231.example.json)
is reused because its tools/JAR configuration has no version fields.
[BUILD232-DEPENDENCIES.json](rebuild-inputs/BUILD232-DEPENDENCIES.json)
retains the same five tool pins, eight compiler dependencies, runtime members
and notices; it updates the version and expected primary DEX.

```bash
python3 tools/build_public232.py \
  --config /absolute/path/hepta232-build-config.json \
  --runtime-apk /absolute/path/hepta-local-0.232.0-geniex013-mm2-unsigned.apk \
  --out /absolute/path/hepta-public232-output-r1
```

The runtime APK in this preparation is the actual232 unsigned artifact.
The builder can also accept an authorized runtime directory containing the
same 55 pinned members. It does not sign, install, start a controller or run
a model. A future successful run must match the recorded actual232 class
and DEX identities, and its APK payload may differ only in its truthful
build-identity asset. A public232 output SHA is not claimed before such a run.

The previously executed public231 rebuild remains a historical record in
[PUBLIC231-BUILD-RESULT.json](provenance/PUBLIC231-BUILD-RESULT.json).
To reproduce that older version, use its corresponding source commit.

## Actual artifact identities

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| Complete source map | 224,131 | `0c36e928e5bf39483aeb7a6a0d88039953873991bc540bee3fc9fbf04d136c4a` |
| Compiled application JAR | 5,091,765 | `ad4b7825667b6773239ffa1991cb263d0e60d15f775e9797030c7e35ff31a8ca` |
| Primary classes.dex | 5,635,832 | `869c15519f299dcbcb4339ea492bec99ae949eb05d60547c133d37dd70f2cc98` |
| Actual unsigned APK | 47,977,087 | `5d9f73821a3551c1c376342e4b36d0bca7d2d61a64a3578842364dfcf848a022` |
| Actual signed APK | 47,990,190 | `f4c063523cf8b2df5dac286f516769d412085e8f756e44ea53745d982599d56d` |

The unsigned and signed APK hashes identify different complete files.
The signing certificate remains
`202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5`.
No APK, JAR, DEX, signing credential, model or external native binary is added
by this public source update.

## Historical records and external inputs

The 231 build, signing, qualification and installation records remain
unchanged snapshots of their own checkpoints. Their earlier not-installed
statements are not rewritten as later installation claims. Historical
229/230 observations remain in [QUALIFICATION-230.md](QUALIFICATION-230.md).

The fifteen exclusion identities are unchanged from
[EXTERNAL-INPUTS231.json](rebuild-inputs/EXTERNAL-INPUTS231.json) and are also
listed in the current [SOURCE-MANIFEST.json](SOURCE-MANIFEST.json). External
toolchain, runtime and model material must be supplied through the existing
authorized input boundary; a hash does not grant redistribution rights.
Existing native integration pins and notices remain in
[integration-pins.json](native/runtime-candidates/mobi048/integration-pins.json)
and [assets/mobi048-notices](assets/mobi048-notices/).
