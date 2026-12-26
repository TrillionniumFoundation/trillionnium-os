# Rebuilding the exact public 633-r2 source

The 857 source files and 568 compiled Java files match the actual complete build input. Manifest SHA-256 is `809ce2bc64d841101320912bb634a180e4b7feb3e6dffaf8b5da2ce6b987c7da`; the Android version is633 /`0.633.0-local-bg-litert`. Public identity bytes are exact.

[EXPECTED-BUILD-OUTPUTS633.json](EXPECTED-BUILD-OUTPUTS633.json) is the original output record pinned by [PUBLIC-BUILD-RESULT633.json](PUBLIC-BUILD-RESULT633.json). `EXPECTED-APPLICATION-CLASSES.json` has 2,539 entries,454,537 bytes, SHA `c1cc1f196bc71e84cd103b2203ef7b4051d13b038b886522896b276ed93fee2b`. Its bytes were recovered from the retained632 map, actual 36 class changes and the actual new class read from the pinned whole633 JAR; the resulting complete map matches the actual output hash.

## Offline inputs and build

Use the frozen Java/Javac17, D8, AAPT2, zipalign and C++ runtime from [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json). Keep the eight compiler JARs in their exact hash/order: JSON, Android API, Kotlin, annotations, ONNX Runtime, window-info compile interface, OCR bridge carrier and OpenCV bridge carrier. The last two are authorized existing carriers, with no invented replacement classes. Set local pinned paths using `build-config.example.json`.

All 74 native members remain unchanged:70 libraries and 4 LiteRT asset libraries. This build neither rebuilds native engines nor runs a model. Original 629 build lineage and direct632 source comparison remain distinct.

From this `current` directory:

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/prepare_successor.py --root .
python3 -I -B build/build_public.py --config /absolute/path/build-config.json --runtime-root /absolute/path/offline-runtime --out /absolute/path/fresh-build633
```

The output must be new and outside the source tree. `build_public.py` invokes `rebuild633.py`, which runs the actual `build_successor.py` and then `verify_build633.py`. Javac, D8, AAPT2 compile/link, zipalign, alignment, badging and permission checks all record argv/stdout/stderr and exit status. Source and external-input pins are checked before and after execution.

The final comparison checks the whole JAR and all 2,539 classes, DEX, resources, public identity, all 101 unsigned APK payload members and 74 native members. Success writes both `RESULT.json` and `PUBLIC-REBUILD-COMPARISON633.json`; a builder result alone is not a reproduction report. No independent Android rebuild from this Git location has run. Historical entry points require their matching historical checkout/metadata.

## Public complete-JAR test entries

```sh
python3 -I -B tests/moto-note-history/RUN_FULL_JAR.py --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build633/RESULT.json --out /absolute/path/fresh-moto633
python3 -I -B tests/business-contracts633/RUN_FULL_JAR.py --candidate-root . --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build633/RESULT.json --out /absolute/path/fresh-business633
python3 -I -B tests/moto-receipt-compat633/RUN_FULL_JAR.py --candidate-root . --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build633/RESULT.json --out /absolute/path/fresh-moto-compat633
python3 -I -B tests/main-vd-recents633/RUN_FULL_JAR.py --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build633/RESULT.json --out /absolute/path/fresh-mainvd-synthetic633
```

These compile only test classes and load production classes from the complete JAR. The first three preserve Java assertions corresponding to the original 46,41 and 16 cases. Public-only origin descriptions and version-bound entry metadata are separate from original execution hashes. The last entry uses authored synthetic recents, not the original private-carrier18.

[Calendar sources](tests/calendar-overlap633/README.md) and [readonly-login sources](tests/readonly-login633/README.md) describe exact private fixture requirements. Raw AX/OCR, owner and operation records are omitted. The public tree cannot repeat all 208 cases without authorized exact originals. Privacy-derived calendar harnesses have not been executed or substituted for original qualified sources.

No public runner signs, installs, calls a phone, changes a model or grants business authority. The calendar Java change requires the separately bound paired-controller consumer; the included patch is review material, not a deployment script.
