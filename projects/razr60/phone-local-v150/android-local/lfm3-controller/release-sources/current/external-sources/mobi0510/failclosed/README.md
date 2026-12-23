# Retained Mini4.7 mandatory-grammar build recipe

The exact modified `common/sampling.cpp`, generated `runtime-pins.h` and original source/build notes are in `source/native/runtime-candidates/mobi0510/failclosed-source/` at the public root.

This directory contains a derivative of the original 19,176-byte `REBUILD_ARM_R3.py` (SHA-256 `29bd58198ef929b5701f9170062f49c2726be0eb564e39e3ebe1c571375c9a61`). Five global location assignments were replaced with four explicit input roots and an output argument. All original function bodies, pinned-input checks and compile/link commands are unchanged. The export verified the complete inverse transformation.

```sh
python3 -I -B REBUILD_ARM_R3.py \
  --locations /absolute/path/native-build-locations.json \
  --out /absolute/path/fresh-native-build
```

Use `LOCATIONS.example.json` as the location schema. Every input root must contain the exact original cohort expected by the retained recipe. In particular, the original compilation database, Ninja file, consumed-input manifests and link inputs have fixed hashes and embedded path relationships. Merely placing the small public source capsule in these directories is insufficient. Relocation of a complete historical input cohort is a separate task; this export has not established arbitrary-path portability.

The recipe requires upstream commit `b43cab0818e76515766c2df6ecce8fad8624301a`, the original source/vendor closure, authorized Android NDK/SDK inputs and unchanged dependency libraries. The generated header is retained from the qualified build. Model weights and credentials are not included.

The original execution completed 72 compiler/archive/link/strip commands, then its summary failed when the dependency parser treated a trailing Make phony target as a file. This original behavior and failure are preserved in the recipe; the separate successful read-only postcheck did not recompile. Neither this export nor its Java/APK reconstruction reruns the native build.

The `builder.relative` and hash in the exact retained `SOURCE.json` describe the private-location original recipe. This public derivative has its own path and hash in `NATIVE-SOURCE-INPUTS.json` and `PUBLIC-SOURCE-BOUNDARY.json`. They are separate provenance entries.
