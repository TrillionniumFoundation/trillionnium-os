# Public Hepta 232 build

The current entry point is [build_public232.py](tools/build_public232.py).
It consumes the complete public source projection plus explicit, pinned
external inputs and produces an unsigned diagnostic APK. Version 232 changes
GeneralAppRecoveryMain's live-evidence capture order and Android version
metadata; it retains the 231 framework-read implementation.

**The actual complete 232 build and one separate signature passed. This
publication preparation did not execute an independent public232 APK
rebuild.** Its source and class maps were reconstructed from the prior public
projection and checked against the existing actual232 manifest and JAR; its
APK map was read from the existing actual232 unsigned APK. The earlier
public231 build is a historical result, not a new 232 execution.

[BUILD232-STATUS-SUMMARY.json](provenance/BUILD232-STATUS-SUMMARY.json)
records these identities and the later successful 232 installation.
General recovery, normal idle, Android runtime behavior and business
acceptance remain unverified at this checkpoint.

## Source and input boundary

Use a complete repository checkout containing this 232 update. The build
script resolves its project root from its own location and requires every
declared source member. A delivery overlay containing only changed files
is not a standalone source tree.

| Input | Recorded boundary |
|---|---|
| Actual source map | 1,514 members; SHA-256 `0c36e928e5bf39483aeb7a6a0d88039953873991bc540bee3fc9fbf04d136c4a` |
| Public production projection | 1,499 members, including all 380 Java sources |
| Exclusions | Four historical private inputs and eleven external Mobiinfer binaries |
| Planned build snapshot | 1,501 members: production projection, builder and dependency lock |
| Expected compiled classes | 1,716 members |
| Expected APK members | 68 unsigned payload members |
| External runtime payload | 55 members, including 44 native members and classes2.dex |
| Configuration | diagnostic; compile SDK 36, target SDK 35, minimum API 30 |

The complete maps are:

- [ACTUAL232-SOURCE-MANIFEST.json](rebuild-inputs/ACTUAL232-SOURCE-MANIFEST.json)
- [ACTUAL232-JAR-MEMBERS.json](rebuild-inputs/ACTUAL232-JAR-MEMBERS.json)
- [ACTUAL232-APK-MEMBERS.json](rebuild-inputs/ACTUAL232-APK-MEMBERS.json)

The fifteen exclusions and their hashes are unchanged. They remain listed
in [SOURCE-MANIFEST.json](SOURCE-MANIFEST.json) and the retained
[EXTERNAL-INPUTS231.json](rebuild-inputs/EXTERNAL-INPUTS231.json). Their
metadata does not make private fixtures or external binaries public inputs.
The builder verifies source hashes and the exact Java membership, and
requires the four private paths to be absent from the public tree.

## Tools and compiler dependencies

Copy [CONFIG231.example.json](rebuild-inputs/CONFIG231.example.json) to a
private host configuration file and replace its example locations with
absolute paths. The example is intentionally reused: its JSON shape has only
`tools` and `compiler_dependencies`, with no version fields.

[BUILD232-DEPENDENCIES.json](rebuild-inputs/BUILD232-DEPENDENCIES.json) fixes
the exact bytes and SHA-256 of every entry. The five tool pins, eight compiler
JARs, classpath order, runtime entries and notice sources are identical to the
231 lock. Only the version identity and expected primary DEX change.

The five tool entries are `java`, `javac`, `d8`, `aapt2` and `zipalign`.
The recorded Java toolchain is OpenJDK 17.0.21+9, compiling with `--release 8`.
The compiler inputs are:

- `json-20240303.jar`
- `android.jar`
- `kotlin-stdlib-2.1.0.jar`
- `annotations-23.0.0.jar`
- `onnxruntime-android-1.21.1.jar`
- `compile-only-window-infos.jar`
- `ocr-dex-derived-host-only.jar`
- `opencv-dex-derived-host-only.jar`

The lock supplies their order, beginning with the pinned JSON JAR.
Compile-only and host-derived JARs are compiler inputs; they are not used
as replacements for the recorded runtime payload. Tool or dependency
substitution is rejected by the builder's byte/hash checks.

## Supply the runtime payload

The preparation and recorded member checks use the actual232 unsigned APK:

```text
hepta-local-0.232.0-geniex013-mm2-unsigned.apk
47977087 bytes
SHA-256 5d9f73821a3551c1c376342e4b36d0bca7d2d61a64a3578842364dfcf848a022
```

The builder reads only the 55 runtime members declared in the lock from
`--runtime-apk`. It checks each member before compilation and again after
assembly. It can instead read the same authorized members from a canonical
`--runtime-root` directory. Supply exactly one of these options.

The source tree and external tools remain separate. No APK, JAR, DEX, model
or external native binary is supplied by this public update. The dependency
lock does not grant redistribution rights. Existing notices and native
integration pins remain unchanged.

## Run a future public rebuild

From this project directory:

```bash
python3 tools/build_public232.py \
  --config /absolute/path/hepta232-build-config.json \
  --runtime-apk /absolute/path/hepta-local-0.232.0-geniex013-mm2-unsigned.apk \
  --out /absolute/path/hepta-public232-output-r1
```

The output must be a fresh directory outside the public source tree, under
an existing canonical parent. The builder verifies external inputs, snapshots
the public sources, compiles Java and DEX, compiles resources, assembles and
aligns the APK, and checks the result. It records each command's return code
and stdout/stderr identity.

The diagnostic resource link uses `--debug-mode`. The final checks require
the expected version, target SDK 35, diagnostic debuggability and no INTERNET
permission. The builder does not sign, install, start a phone controller or
execute a model.

## Acceptance checks performed by the builder

A successful future run must satisfy all of the following:

- All 1,716 class member identities match ACTUAL232-JAR-MEMBERS.json.
- `classes.dex` is exactly 5,635,832 bytes with SHA-256
  `869c15519f299dcbcb4339ea492bec99ae949eb05d60547c133d37dd70f2cc98`.
- All 55 external runtime members and all 68 unsigned APK member names match
  their declared identities.
- The sole member-content difference from the actual232 APK is
  `assets/hepta-build-identity.json`, which truthfully records the public
  source snapshot and public builder/lock.
- Source inputs, the copied source snapshot, external runtime inputs and
  the runtime APK identity remain unchanged during the build.

The public identity asset is distinct from the actual build identity.
Therefore the actual unsigned APK SHA above is not a promised SHA for a
future public APK. This publication has no PUBLIC232-BUILD-RESULT.json or
public232 APK output hash because that separate build was not executed.

## Evidence and historical records

The actual232 complete build recorded nine successful compiler/resource/
packaging commands, 380 Java sources and 1,716 classes. Two members in the
GeneralAppRecoveryMain family changed; 1,714 members remained byte-identical
to actual231. The eight bounded-framework-read members and 51 earlier
qualified members retained their identities. No private fixture qualification
or fault/stress test was rerun.

The original build receipt retains its original unsigned status. The later
signature used one signer invocation and produced:

```text
hepta-local-0.232.0-geniex013-mm2.apk
47990190 bytes
SHA-256 f4c063523cf8b2df5dac286f516769d412085e8f756e44ea53745d982599d56d
```

A later, separate original installation receipt records successful 232
installation: 14,628 bytes, SHA-256
`16efe1a17c56815ecad29f62f11cc15755f05f65b37a53b592b13673ba3037c6`.
It is summarized in BUILD232-STATUS-SUMMARY.json. Compilation, signing and
installation do not establish a 232 recovery, normal-idle or business result.
The retained [231 installation record](provenance/INSTALL231-STATUS-SUMMARY.json)
continues to identify its earlier installation and data-preservation snapshot.

The earlier [public231 build result](provenance/PUBLIC231-BUILD-RESULT.json)
and [QUALIFICATION-231.md](QUALIFICATION-231.md) remain unchanged historical
records. Rebuild an older version from its matching source commit rather than
using its fixed builder against the newer production tree.
