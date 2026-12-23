# Build Hepta 548 from explicit inputs

The entry below builds all **527 production Java files** from this directory. It has no device, ADB, signing, model-download or network command. It does not read an earlier source tree, donor APK/JAR or private qualification record.

## Required inputs

1. This complete source directory, including its manifests and expected class inventory.
2. A complete working JDK 17.0.21+9 and the five tool entries in `EXTERNAL-INPUTS.json`: java, javac, R8/D8 8.7.18, aapt2 and zipalign.
3. The eight compiler libraries in the exact order and at the exact hashes in that lock.
4. A runtime directory containing the 92 authorized APK-relative members in the lock. These include 71 native libraries, the dependency DEX, OCR runtime assets, the LiteRT module and license/data files.

See [DEPENDENCIES.zh.md](DEPENDENCIES.zh.md) for the input availability and licensing boundaries. A whole JDK is required; its two launcher files alone are insufficient. The three custom/derived compile-only JARs must be supplied exactly, not substituted with similar desktop libraries. Model weights and a signing key are not compilation inputs.

The HOST zipalign executable also requires its exact adjacent `lib64/libc++.so` (1,058,992 bytes). This file is locked under `tool_runtime_libraries`; the tool's existing relative RPATH resolves it. It is separate from the 71 Android native members and the eight Java compiler libraries.

Copy `CONFIG.example.json` outside the source tree and replace its placeholders with your explicit local tool and compiler-library paths. Supply runtime files under the APK-relative names, for example `classes2.dex` and `lib/arm64-v8a/libhepta_local_runner.so`.

## Commands

```bash
python3 -B build/verify_public_source.py
python3 -B build/build_public.py \
  --config /absolute/path/to/build-config.json \
  --runtime-root /absolute/path/to/authorized-runtime \
  --out /absolute/path/to/new-public-build
```

The output directory must be absent and outside the source directory. The builder rejects missing, changed or extra source members, altered external inputs, an unexpected class inventory, DEX/resource mismatches and an INTERNET permission. It checks the inputs again before reporting success.

## What is bound and what has executed

`EXTERNAL-INPUTS.json` now has `complete_owner_build_bound: true` and version 548. `EXPECTED-APPLICATION-CLASSES.json` contains the 2,373 actual canonical class entries. The application DEX and resources are bound to the actual complete 548 build, not inherited from 543 or 544.

The canonical complete-source build and both affected full-JAR groups completed. A separate independent run of this public recipe also passed: all 2,373 application classes, the application and dependency DEX, resources, 92 runtime members and the exact public build identity matched their locks. Every one of its eight build steps exited successfully. [PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) is the original actual build receipt. Phone acceptance and signing remain separate operations; historical version-547 tests are not counted as new version-548 executions.

The recipe produces an **unsigned diagnostic APK**. Its aapt2 link uses `--debug-mode`, matching the qualified canonical build configuration even though the source manifest alone does not set that final value. The package uses a public build identity and omits private qualification assets. Class, application DEX, resources and runtime comparisons do not imply equality with the complete signed owner APK. Signing and installation are separate operations requiring the appropriate certificate and current device checks.

Native source and license notices are included for audit. This APK entry packages the 71 exact runtime native members; it does not rebuild every native dependency from upstream source.

## Optional acceptance helper

`acceptance-helper/` contains six exact source files: donor methods, link-only declarations and the deterministic DEX composition tool. It does not reconstruct all original helper Java. Its separate external lock requires one retained baseline DEX, a complete JDK, D8, Android/JSON declarations and ten DEX-tool libraries.

```bash
python3 -B acceptance-helper/build_helper.py \
  --config /absolute/path/to/helper-config.json \
  --out /absolute/path/to/new-helper-build
```

The baseline is 109,736 bytes / `310da171a5904e82aa8647f28936e38bef647f70edb647b70060073bc72dc576`; the prescribed repaired output is 111,940 bytes / `c418464c4b9ed7ac55c9d444ca6428c0e7a3cc22bb05a238d6ea447cc377a489`. The recipe preserves the unchanged original methods and verifies an exact inverse.

The original helper build and tests passed. This portable path adapter has not separately rebuilt it. Ordinary phone use does not require this helper or its HOST build environment.
