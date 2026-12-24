# Build Hepta 558 from explicit inputs

This entry compiles all **532 production Java files** in this directory. It has no device, ADB, signing, model-download, or network command. It does not read an earlier source tree, donor APK/JAR, or private qualification record.

## Required inputs

1. This complete public source directory and its fixed class/identity manifests.
2. A complete working JDK 17.0.21+9 and five declared tool entries: java, javac, R8/D8 8.7.18, aapt2, and zipalign.
3. Eight compiler libraries in the exact locked order.
4. The 92 authorized APK-relative runtime members, including 71 native libraries, dependency DEX, OCR assets, LiteRT module, and license/data files.
5. The exact adjacent HOST `lib64/libc++.so` required by zipalign (1,058,992 bytes), separate from the Android native members and compiler libraries.

See [DEPENDENCIES.zh.md](DEPENDENCIES.zh.md) for availability and licensing boundaries. Two JDK launchers are not a complete JDK. Custom/derived compile-only JARs must match the locks; similar desktop libraries are not substitutes. Models and signing keys are not build inputs.

Copy `CONFIG.example.json` outside the source tree and replace its placeholders with your local tool/library paths. Runtime files use their APK-relative names.

## Commands

```bash
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py \
  --config /absolute/path/to/build-config.json \
  --runtime-root /absolute/path/to/authorized-runtime \
  --out /absolute/path/to/new-public-build
```

Output must be absent and outside the source directory. The builder rejects source/hash changes, altered external inputs, unexpected classes, DEX/resource mismatches, and an INTERNET permission, and checks inputs again before success.

Both public scripts retain the exact implementation independently exercised for 548 and 552. Version 558 comes from current source and external-input manifests, not a changed build algorithm.

## Exact comparison scope

The lock is bound to the complete 558 owner build and its 2,402 class entries. Application DEX and resources are current; all 92 runtime inputs remain unchanged.

An existing independent public 558 build passed all eight original steps using its fixed public source and declared inputs. All 2,402 application classes and the complete JAR match the actual owner build; application/dependency DEX, Android resources, 92 runtime members, 71 native payloads and public identity are also checked. [PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) preserves that unchanged original receipt. This projection reuses those outputs without a second compilation and retains the branch's original version-neutral scripts. [PUBLIC-REBUILD-REUSE.json](PUBLIC-REBUILD-REUSE.json) records exact input/output equivalence; it does not claim a fresh execution of these unchanged scripts.

The canonical 558 complete-source build, recorded HOST qualification, original-certificate signing and normal installation have passed. Phone business acceptance for 558 remains pending. The independent public build remains a separate unsigned artifact and inherits no phone result. Historical 557 Note/field-read outcomes and failed Flight/Product attempts retain their versions in [VALIDATION.md](VALIDATION.md). Original public receipts remain in [history/PUBLIC-BUILD-RESULT557.json](history/PUBLIC-BUILD-RESULT557.json) and [history/PUBLIC-BUILD-RESULT554.json](history/PUBLIC-BUILD-RESULT554.json).

The output is an **unsigned diagnostic APK**. The original aapt2 command uses `--debug-mode`. Its identity describes public source and declared assets and excludes private qualification assets. Equal classes, DEX, resources, and runtime do not imply equality with the complete signed owner APK. Signing/installation require their own certificate and current device checks.

Native source and notices are included for audit. This recipe packages 71 exact native members; it does not rebuild every native dependency from upstream.

## Optional acceptance helper

`acceptance-helper/` contains six exact donor/link/composition sources, not all original helper Java. Its separate lock requires a retained baseline DEX, complete JDK, D8, Android/JSON declarations, and ten DEX-tool libraries.

```bash
python3 -I -B acceptance-helper/build_helper.py \
  --config /absolute/path/to/helper-config.json \
  --out /absolute/path/to/new-helper-build
```

Baseline: 109,736 bytes / `310da171a5904e82aa8647f28936e38bef647f70edb647b70060073bc72dc576`. Prescribed repaired output: 111,940 bytes / `c418464c4b9ed7ac55c9d444ca6428c0e7a3cc22bb05a238d6ea447cc377a489`. Original methods and the exact inverse are checked.

The original helper build/tests passed. This portable path adapter has not separately rebuilt it. Ordinary phone use does not require the HOST acceptance helper.
