# Rebuilding the exact public 632 source

The 857 source files and 568 compiled Java files match the actual complete 632 build input. Source-manifest SHA-256 is `938e831d9fdf2b02aa955e6f25e804e491d7bbb640b7ba0a062917bee0a127bc`; AndroidManifest declares versionCode 632 and versionName `0.632.0-local-bg-litert`. The public identity asset is copied exactly from that build input.

`EXTERNAL-INPUTS.json` is the original prebuild snapshot. Actual completed outputs are in [EXPECTED-BUILD-OUTPUTS632.json](EXPECTED-BUILD-OUTPUTS632.json), byte-identical to the record pinned by [PUBLIC-BUILD-RESULT632.json](PUBLIC-BUILD-RESULT632.json). Its class inventory matches [EXPECTED-APPLICATION-CLASSES.json](EXPECTED-APPLICATION-CLASSES.json).

## Exact offline dependencies

Use the frozen Java/Javac 17, D8, AAPT2, zipalign and zipalign C++ runtime listed in the external-input manifest. All eight compiler JARs must match their full hashes and order: JSON, Android API, Kotlin, annotations, ONNX Runtime, the window-info compile interface, OCR bridge carrier and OpenCV bridge carrier. The OCR and OpenCV build dependencies are authorized existing carriers, not invented replacement classes. `build-config.example.json` documents the generic path shape; replace each local path with the matching pinned file.

All 74 native members remain unchanged: 70 library entries and four LiteRT asset libraries. This build does not rebuild native engines or execute a model. The three `parent629/` inventories are immutable comparison inputs, not current output claims.

## Verify and rebuild

Run from this `current` directory:

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/prepare_successor.py --root .
python3 -I -B build/build_public.py --config /absolute/path/build-config.json --runtime-root /absolute/path/offline-runtime --out /absolute/path/fresh-build632
```

The output must be a new directory outside the source tree. `build_public.py` invokes `rebuild632.py`, which runs the unchanged actual `build_successor.py` and then `verify_build632.py`. The original 629 builder is preserved as `build_public629.py`; historical rebuilds require their matching source and metadata.

The builder runs all eight actual commands: Javac, D8, AAPT2 compile and link, zipalign, alignment, badging and permissions. It verifies all source and external inputs before and after execution, records argv/stdout/stderr, rejects changed native members and unexpected resources, excludes private qualification assets, and requires no INTERNET permission.

The final comparison checks the whole JAR and all 2,538 classes, DEX, compiled resources, build identity, all 101 APK payload members and 74 native members. A successful reproduction writes both `RESULT.json` and `PUBLIC-REBUILD-COMPARISON632.json`. A build result by itself is not a successful reproduction report.

## Public complete-JAR regression entry points

```sh
python3 -I -B tests/moto-note-history/RUN_FULL_JAR.py --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build632/RESULT.json --out /absolute/path/fresh-moto 632
python3 -I -B tests/business-contracts632/RUN_FULL_JAR.py --candidate-root . --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build632/RESULT.json --out /absolute/path/fresh-business632
python3 -I -B tests/moto-receipt-compat632/RUN_FULL_JAR.py --candidate-root . --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build632/RESULT.json --out /absolute/path/fresh-moto-compat632
python3 -I -B tests/main-vd-recents632/RUN_FULL_JAR.py --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build632/RESULT.json --out /absolute/path/fresh-mainvd-synthetic632
```

These runners compile authored test classes only and require the complete production JAR as CodeSource. The public Main-VD suite uses authored synthetic input; it cannot replay the original private phone carriers. The remaining three public suites correspond to the original 46, 41 and 16 complete-JAR cases. Public-only documentation and manifest path descriptions may differ from private execution capsules; assertion Java and version-bound runners are preserved as documented.

No public runner signs, installs, calls a phone, changes model configuration or grants business authority. The current Git integration has not executed another full Android rebuild or the additional public synthetic suite. [Validation boundaries](VALIDATION.md)
