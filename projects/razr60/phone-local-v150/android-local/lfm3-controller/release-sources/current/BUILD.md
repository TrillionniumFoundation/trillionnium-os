# Rebuilding exact public 992 source

Android version: 992 / `0.992.0-local-bg-litert`. The source manifest covers 860 source members and 571 compiled Java files; its 158,109 bytes have SHA256 `cddd36c4bde9a14d9417861f3715288160c348d2e19d9f2cdebd5b774184c632`.

## Pinned local inputs

Use the Java/Javac 17, D8, AAPT2, zipalign, C++ runtime and eight compiler JARs pinned in [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json). The direct source/runtime parent is 991; compiler implementation/dependency lineage remains 629. Their minimal metadata lives in `parent991/` and `parent629/`.

Supply the retained runtime payload and the complete original 991 JAR/unsigned APK using authorized local copies. This exact build also resolves the inherited `libhepta_diag_prefill_gdn1_oplower0.so` at the fixed source locator in `EXTERNAL-INPUTS.json` and verifies its 137,848-byte identity. The recorded runtime root alone does not provide that additional file. Moving that locator requires a separate reviewed metadata adaptation and reproduction check; this checkpoint records the actual tested build.

From this directory:

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py \
  --config /absolute/offline/build-config.json \
  --runtime-root /absolute/offline/runtime \
  --parent-build-root /absolute/offline/build991 \
  --out /absolute/new/rebuild992
```

The output directory must be new and outside the source tree. `build_public.py` runs `rebuild992.py`, which invokes `build_successor.py` once and then `verify_build992.py`. The eight required steps are javac, D8, AAPT compile, AAPT link, zipalign, alignment check, badging and permission inspection. No signing material or model weight is included in this source publication.

## Complete output comparison

The comparator requires exact source and embedded identity, 2,560 class members, the complete JAR, application DEX, compiled resources, all 104 unsigned APK payload members and all 99 runtime members. All 77 native payload members retain the direct 991 source parent's bytes. [Expected outputs](EXPECTED-BUILD-OUTPUTS992.json) · [Original build result](PUBLIC-BUILD-RESULT992.json)

A successful check writes `PUBLIC-REBUILD-COMPARISON992.json`. Build timing and path-bound execution logs describe the new execution; artifact bytes must match the recorded outputs exactly.

`VERSION-RESERVATION.json` identifies version 992, source parent 991 and the private original reservation's bytes/hash. It is a source-only namespace record and reserves no device. Only that EXTERNAL metadata pin and its corresponding builder check differ for this public snapshot. [Exact public adaptation](PUBLIC-INPUT-PROJECTION992.json) · [Builder patch](build/PUBLIC-BUILDER-RESERVATION992.patch)

## Actual reproduction

The separate public-snapshot rebuild completed all eight steps. Its complete 17,676-byte output inventory exactly equals the original output inventory, SHA256 `3b0a1c9da3c9223cf5619586a80bf9d040ad6160fa8018d20677c602c172a1ca`. The JAR, APK, DEX, classes, resources and payload members are identical. The original comparison is 1,387 bytes, SHA256 `277d40bba036a31dd79e54f6b26dfd42638ef7fb87b906cf977f0f8d334f5682`. [Comparison](PUBLIC-REBUILD-COMPARISON992.json) · [Rebuild execution result](PUBLIC-REBUILD-RESULT992.json)

The source-only projection record retains its preparation-time `rebuild_executed: false`; the later original reproduction records establish the actual completed build. No historical record is rewritten to imply an execution happened earlier.

Signing, installation, local model execution and App acceptance are outside this public build entry and appear in [STATUS.json](STATUS.json).
