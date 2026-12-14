# Public Hepta 233 build

The current entry point is [build_public233.py](tools/build_public233.py).
It consumes the complete public source projection and explicit pinned
external inputs, then produces an unsigned diagnostic APK. Version 233
changes the initial budget of a new GeneralAppResource create request from
3,000 to 7,000 ms and updates Android version metadata.

**The actual complete 233 build passed, followed by one successful separate
signature. This publication preparation has not executed an independent
public233 APK rebuild or an installation.**
[BUILD233-STATUS-SUMMARY.json](provenance/BUILD233-STATUS-SUMMARY.json)
records the actual build and these limits. Android recovery, normal idle
and business acceptance remain unverified for 233.

## Source and input boundary

Use a complete repository checkout containing this 233 update. The script
resolves the project root from its own location and requires every declared
source member. A delivery overlay of changed files is not a standalone tree.

| Input | Recorded boundary |
|---|---|
| Actual source map | 1,514 members; SHA-256 `cd441727a968d27819eb1b2aef166285385771f8eb2e112da2c16d3d57091c31` |
| Public production projection | 1,499 members, including all 380 Java sources |
| Exclusions | Four historical private inputs and eleven external Mobiinfer binaries |
| Planned build snapshot | 1,501 members: production projection, builder and dependency lock |
| Expected compiled classes | 1,716 members |
| Expected unsigned APK | 68 payload members |
| External runtime payload | 55 members, including 44 native members and classes2.dex |
| Configuration | diagnostic; compile SDK 36, target SDK 35, minimum API 30 |

The complete maps are:

- [ACTUAL233-SOURCE-MANIFEST.json](rebuild-inputs/ACTUAL233-SOURCE-MANIFEST.json)
- [ACTUAL233-JAR-MEMBERS.json](rebuild-inputs/ACTUAL233-JAR-MEMBERS.json)
- [ACTUAL233-APK-MEMBERS.json](rebuild-inputs/ACTUAL233-APK-MEMBERS.json)

Their complete canonical identities were verified against the existing
actual 233 artifacts. The JAR member map is 307,167 bytes, SHA-256
`413a37043733722b70ecc78edd11d08cbc1d2f2ad0545a2f0dc063be587fd07e`; the APK member map is 10,013 bytes, SHA-256
`163f082ddda00e3370af213dbcbe0f072f6a829052b5b4683ca9d35add666084`.

The fifteen exclusions and their hashes remain in
[SOURCE-MANIFEST.json](SOURCE-MANIFEST.json) and the retained
[EXTERNAL-INPUTS231.json](rebuild-inputs/EXTERNAL-INPUTS231.json).
The builder verifies all public source hashes and exact Java membership,
and requires the four private input paths to remain absent from the public
tree. Excluded fixture bodies and external native binaries are not supplied
as public build inputs.

## Tools and compiler dependencies

Copy [CONFIG231.example.json](rebuild-inputs/CONFIG231.example.json) to a
private configuration file and supply canonical absolute paths. That example
is reused because it contains only `tools` and `compiler_dependencies`, with
no version fields.

[BUILD233-DEPENDENCIES.json](rebuild-inputs/BUILD233-DEPENDENCIES.json)
fixes the bytes and SHA-256 of each input. The five tool pins, eight compiler
JARs, classpath order, 55 runtime entries and eight notice sources are
unchanged from the published 232 lock. Only the version identity and expected
primary DEX are updated.

The tools are `java`, `javac`, `d8`, `aapt2` and `zipalign`. The recorded Java
toolchain is OpenJDK 17.0.21+9 and compiles with `--release 8`. The compiler
dependencies, in declared order, are:

- `json-20240303.jar`
- `android.jar`
- `kotlin-stdlib-2.1.0.jar`
- `annotations-23.0.0.jar`
- `onnxruntime-android-1.21.1.jar`
- `compile-only-window-infos.jar`
- `ocr-dex-derived-host-only.jar`
- `opencv-dex-derived-host-only.jar`

The compile-only and host-derived JARs remain compiler inputs. Runtime
members have their own pins. The builder checks the declared tools and
dependencies before starting a compiler.

## Supply the runtime payload

The actual 233 unsigned artifact used for the saved member verification is:

```text
hepta-local-0.233.0-geniex013-mm2-unsigned.apk
47977087 bytes
SHA-256 92de8e40bb55fdc4aac3293296103df4bb5ffe1c9e5efd17139552111de27041
```

With `--runtime-apk`, the builder reads only the 55 runtime members declared
in the lock. It checks every member before compilation and after assembly.
Alternatively, supply a canonical `--runtime-root` directory containing the
same authorized members. Exactly one runtime option is required.

The repository does not distribute the APK, toolchain JARs, DEX, models or
external native binaries through this update. The lock describes required
identities and does not grant redistribution rights. Existing notices and
native integration pins remain unchanged.

## Run a future public rebuild

From this project directory:

```bash
python3 tools/build_public233.py \
  --config /absolute/path/hepta233-build-config.json \
  --runtime-apk /absolute/path/hepta-local-0.233.0-geniex013-mm2-unsigned.apk \
  --out /absolute/path/hepta-public233-output-r1
```

The output must be a fresh directory outside the public source tree and
under an existing canonical parent. The builder validates external inputs,
snapshots the public sources, compiles Java and DEX, compiles resources,
assembles and aligns the APK, and checks the result. It retains each command's
return code and stdout/stderr identity.

The diagnostic resource link uses `--debug-mode`. Final checks require the
expected version, target SDK 35, diagnostic debuggability and no INTERNET
permission. The builder does not sign, install, start a controller or execute
a model.

## Required output checks

A successful future run must satisfy all of these conditions:

- All 1,716 class identities match ACTUAL233-JAR-MEMBERS.json.
- `classes.dex` is exactly 5,635,828 bytes with SHA-256
  `17206e111c4942dee055c4052828c262e588ed1a8438684d3756ea400406ab9b`.
- All 55 external runtime members and all 68 unsigned APK member names match
  their declared identities.
- The sole member-content difference from the actual 233 APK is
  `assets/hepta-build-identity.json`, recording the public snapshot and
  public builder/lock inputs.
- Source inputs, the copied snapshot, runtime inputs and runtime APK identity
  remain unchanged during the build.

The public identity asset differs from the actual complete-build identity.
Consequently the actual unsigned APK SHA above is not a promised SHA for a
future public APK. This preparation supplies no PUBLIC233-BUILD-RESULT.json
or public233 APK output hash because that separate build has not run.

## Actual build and remaining acceptance

The actual 233 build compiled 380 Java files into 1,716 classes. Its nine
recorded compiler/resource/packaging stages exited 0. GeneralAppResource.class
is the only changed class relative to 232; 1,715 classes remain byte-identical.
All 44 native members and the dependency DEX are unchanged. The build receipt
is 61,691 bytes, SHA-256
`34b72296131f50ecdc4bb383ea1e5486157e43bd5977b12e9605ac29a21d7dcc`.

The source change preserves final scope validation and monitoring. It alters
only the initial budget of future create requests; the retained-read
freshness bound and existing request deadlines are preserved. A changed
GeneralAppResource class does not inherit the earlier early-EOF qualification.
No new private fixture, fault or stress test was executed for this change.

The original build receipt has `signed=false`, `installed=false`,
`android_runtime_verified=false` and `business_verified=false`. A later
separate signature succeeded with one signer invocation; its 18,916-byte
receipt has SHA-256
`a03aac662b024bfb05549953a2abe09fe7ae76ae97139712acd05cd56b0a3be3`.
The signed APK is 47,990,190 bytes, SHA-256
`b9d594dfbd968f2dff2b46ee90bee47c37d9cdb3f091ff0d11e8a4b12d95c565`,
with the retained certificate and a payload identical to the qualified
unsigned artifact. The status summary records both events independently.
Installation and normal Android task verification remain unfinished at this
checkpoint. The source publication contains neither APK.

The [232 release record](provenance/BUILD232-STATUS-SUMMARY.json), earlier
[public231 build](provenance/PUBLIC231-BUILD-RESULT.json) and
[QUALIFICATION-231.md](QUALIFICATION-231.md) are retained historical records.
Reproduce an older fixed-version builder from its matching source commit.
