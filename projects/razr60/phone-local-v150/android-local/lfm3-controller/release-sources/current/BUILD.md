# Rebuilding public source 626

The public projection contains **856 text sources**. The production build compiles all **567 Java sources** into **2,537 classes**. The independent public build runs the existing eight-command pipeline against exact offline inputs and compares its entire JAR with production:

```text
bytes: 7553995
sha256: e73b9bbe48dee2095f564239dd96cbeeee9411610e0ef126e7f21fdf1e980615
```

[PUBLIC-BUILD-RESULT626.json](PUBLIC-BUILD-RESULT626.json) and [PUBLIC-BUILD-COMPARISON626.json](PUBLIC-BUILD-COMPARISON626.json) record the actual public execution and payload comparison. Public source membership is pinned by [PUBLIC-SOURCE-MANIFEST.json](PUBLIC-SOURCE-MANIFEST.json); the complete production source has 1,995 files. The source projection keeps the entire 624 baseline and the reviewed 625 node-input additions before applying the 626 role, flight, boot and Moto-dispatch changes.

## Exact offline inputs

Use `CONFIG.example.json` as a path template. Supply the exact Java/Javac, D8, AAPT2, zipalign, compiler dependencies, zipalign runtime library and 96 runtime members listed in `EXTERNAL-INPUTS.json`. All full sizes and SHA-256 values must match. The Java installation must include its runtime files. The builder does not fetch compilers, models, native libraries or APKs.

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py --config /absolute/path/build-config.json --runtime-root /absolute/path/offline-runtime --out /absolute/path/fresh-output
```

Use a fresh output directory outside this source tree. The original builder validates source membership and input pins, then runs Javac, D8, AAPT2 compile/link, zipalign, alignment, badging and permission checks. Inputs are checked again after execution.

## Native and APK boundaries

All 74 native members are retained byte-for-byte from the complete 624 parent: 70 library entries and four LiteRT asset libraries. The current text runner is `d00e92e4b7c742e22a7fdc5dae35413e0d86d088e403f372cd001f29324dcbb3`; the current VLM runner is `da8dc1855b94d82f9bff9be39331f1cd9b35dbfaca5dd0f54d3fb7f9403d6d1a`. No native recompilation or model execution is attributed to the 626 Java/APK build.

The 624 history40 source closure, original derivation program and relocated native recipe remain in [NATIVE-REBUILD-SOURCES624.json](NATIVE-REBUILD-SOURCES624.json). Its two limits changed from 20 to 40; the eight retained items and 6144-byte history bound did not change. Historical text-build copies and the active VLM source are separate inputs. The public Java builder consumes pinned native binaries; preserving the recipe does not claim a new independent native build.

The public unsigned APK differs from the signed owner APK because it contains a synthetic corpus and public identity and excludes three private qualification assets. The complete JAR, DEX, manifest, resources and native payload are compared separately. The public APK was neither signed nor installed.

## Production signature and device state

The completed production signature is recorded in [SIGNING626-FACTS.json](SIGNING626-FACTS.json). A separate original installation result now verifies the normal 624→626 upgrade and the installed signed APK. The first two attempts remain preinstallation refusals; the third succeeded through the unchanged identity, idle and preservation gates. The build-time record of 623, complete source parent 624 and actual installation predecessor 624 remain separate facts. The public unsigned APK was not used for that upgrade. [Installation facts](INSTALLATION626-FACTS.json) · [Controller publication](CONTROLLER626-FACTS.json)

Full-JAR fixtures, public rebuild, signing, installation and phone business results are distinct gates. See [VALIDATION.md](VALIDATION.md) and [PHONE-RESULTS.md](PHONE-RESULTS.md). The preceding build instructions remain verbatim in [BUILD624.md](BUILD624.md).
