# Rebuilding public source 629

The public projection includes 856 text files and all 567 production Java sources. The completed independent eight-command build reproduces the entire qualified production JAR:

```text
bytes: 7555907
sha256: a3b1a31ed60909011f3b3b7f5d2d91b436bf13f6bb5166e4a927db70b07493ab
classes: 2537
```

[PUBLIC-BUILD-RESULT629.json](PUBLIC-BUILD-RESULT629.json) records the execution; [PUBLIC-BUILD-COMPARISON629.json](PUBLIC-BUILD-COMPARISON629.json) records the complete payload comparison. The private source has 1,995 files. Four Moto-related Java files and the Manifest change from complete 626; no source/class is added or removed. The 627 LF-acceptance policy is excluded. [Source projection](SOURCE-PROJECTION629.json)

## Exact offline inputs

Use `CONFIG.example.json` as a path template. Supply the exact Java/Javac, D8, AAPT2, zipalign, compiler dependencies, zipalign runtime library and 96 runtime members in `EXTERNAL-INPUTS.json`. Every size/SHA must match. The Java installation includes its runtime files. The builder does not fetch compilers, models, native libraries or APKs.

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py --config /absolute/path/build-config.json --runtime-root /absolute/path/offline-runtime --out /absolute/path/fresh-output
```

Use a fresh output outside this source tree. The existing pipeline validates inputs, runs Javac, D8, AAPT2 compile/link, zipalign, alignment, badging and permission checks, then rechecks inputs. All 8 commands passed. The published verifier's later explicit bare-627 compatibility branch is retained;629 uses its unchanged general version-name rule.

## Native and APK boundaries

All 74 native members remain byte-identical to source 626 and actual 627:70 library entries and 4 LiteRT asset libraries. Text runner SHA is `d00e92e4b7c742e22a7fdc5dae35413e0d86d088e403f372cd001f29324dcbb3`; VLM runner SHA is `da8dc1855b94d82f9bff9be39331f1cd9b35dbfaca5dd0f54d3fb7f9403d6d1a`. This Java/APK build performs no native recompilation or model execution.

[NATIVE-REBUILD-SOURCES624.json](NATIVE-REBUILD-SOURCES624.json) retains history 40 source/recipe. Consuming pinned binaries does not claim a new native rebuild or turn the failed historical CPU/HTP gate into a pass.

The public unsigned APK is 80,261, 315 bytes, SHA `f7a3bc2b5844decf8df58e4f35160f1fe0d681b049a52e8dd304a631d3ea9c14`:99 common payload members are identical, public identity and synthetic corpus deliberately differ, and 3 private qualification assets are excluded. JAR, DEX, Manifest, resources and native contents are compared separately. This APK is unsigned and uninstalled.

## Signature and installation

[Signing facts](SIGNING629-FACTS.json) record one successful production chain. Source and recorded build-time installed predecessor remain 626. A later original upgrade installed 627, and the successful 629 installation used that actual predecessor. The two earlier 629 attempts against 626 stopped before installation.

The original normal 627→629 installation completed successfully, followed by actual C629/U629 publication. Full current identity, idle state, original data, seven runtime contracts and 74 native members passed the existing gates. The 40,035 files / 4,544 directories matched across before, preinstall and after snapshots. The original 140-byte Qwen NPU configuration and both optional Sico files were preserved. This event does not assert continuous device idleness or later model choices. [Installation facts](INSTALLATION629-FACTS.json) · [Controller publication](CONTROLLER629-FACTS.json)

Full-JAR fixtures, public rebuild, signing, installation and business are distinct gates. See [VALIDATION.md](VALIDATION.md),[PHONE-RESULTS.md](PHONE-RESULTS.md) and preserved [BUILD627.md](BUILD627.md)/[BUILD626.md](BUILD626.md).
