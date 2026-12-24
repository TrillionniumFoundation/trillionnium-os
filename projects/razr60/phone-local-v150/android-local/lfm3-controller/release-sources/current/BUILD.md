# Build Hepta 579 from explicit inputs

The recipe compiles all **542 production Java files** and checks **2,434 application classes**. It has no device, ADB, signing, model-download or network command.

## Required inputs

1. This public source capsule and its current source/class/identity manifests.
2. A complete JDK 17.0.21+9 and five locked tool entries: java, javac, R8/D8 8.7.18, aapt2 and zipalign.
3. Eight compiler libraries in the locked order.
4. The 92 APK-relative runtime members, including 71 native members, dependency DEX, OCR assets, LiteRT module and notices/data.
5. The adjacent HOST `lib64/libc++.so` needed by zipalign, separate from the Android native members.

Copy `CONFIG.example.json` outside the source tree and provide the actual offline input paths. Two JDK launchers are not a complete JDK. Models and signing keys are not build inputs. See [DEPENDENCIES.zh.md](DEPENDENCIES.zh.md).

## Commands

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public-build
```

The output must be new and outside the source directory. The unchanged builder rejects changed sources or inputs, unexpected classes, DEX/resource mismatches and an INTERNET permission, then rechecks inputs before success. Version 579 comes from current sources and locks.

## Fresh independent 579 build

The current source passed all eight original steps: javac, D8, aapt compile/link, zipalign, alignment, badging and permissions. [PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) is the actual result.

| Output | Exact result |
| --- | --- |
| Java sources / application classes | 542 / 2,434 |
| Complete application JAR | 7,184,001 bytes; SHA-256 `cbff4116128e15a132198e784c53778d1af924887aceea6a2cf41ea13b41a1c4` |
| Public unsigned APK | 80,004,265 bytes; SHA-256 `b9bd68a4e2fac1ff09700380f0f76d92f54a6f2f19c394288856fdaa4fdd9c7b` |
| Native members | 71: 67 native library members and 4 native asset members |
| Application/dependency DEX, resources and runtime | Exact locked comparison passed |
| Public identity SHA-256 | `17d0b468fdb3122ebee0319997c7ea70bd150a08c5c3886d53413e2d6c6b578c` |

The output is an unsigned diagnostic APK; original aapt2 uses `--debug-mode`. Its public identity excludes three private qualification assets. Equal code/runtime does not imply byte equality with the signed owner APK. Signing, installation and phone tasks require separate results.

Native sources and notices are included for audit. This recipe packages the fixed native members; it does not rebuild every upstream native dependency.

## Optional acceptance helper

`acceptance-helper/` contains six donor/link/composition sources and requires a complete JDK, D8, Android/JSON declarations, ten DEX-tool libraries and the fixed baseline DEX.

```sh
python3 -I -B acceptance-helper/build_helper.py --config /absolute/helper-config.json --out /absolute/new-helper-build
```

Baseline: 109,736 bytes / `310da171a5904e82aa8647f28936e38bef647f70edb647b70060073bc72dc576`. Prescribed output: 111,940 bytes / `c418464c4b9ed7ac55c9d444ca6428c0e7a3cc22bb05a238d6ea447cc377a489`. The original helper build/tests passed; this portable path adapter has not separately rebuilt it. Ordinary phone use does not require the HOST acceptance helper.
