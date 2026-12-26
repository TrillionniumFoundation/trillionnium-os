# 640 public source and original build reuse

The complete 857-file production tree includes 568 Java files and exactly four changed source members relative to 637. The builder, verifier and external-input lock are the exact original 640 files. Its completed eight-step build produced the recorded 2,547-class JAR and unsigned APK. This publication repeats no compilation, qualification, signing, installation or model inference.

The direct source/build parent is 637. The fixed compiler and class-inventory baseline is 629, so the original class-delta report and the independent 637-to640 comparison have different reference versions. Both domains are recorded explicitly. Java release 8, UTF-8 and JSON-first dependency order are unchanged. The 96 inherited runtime members and 74 native members remain exact; two diagnostic workers increase the totals to 98 and 76. The normal model worker is unchanged.

## Future independent build

Provide the exact tools and compiler JARs declared by `EXTERNAL-INPUTS.json` in a config containing only `tools` and `compiler_dependencies`. Provide all 98 fixed runtime members and use a fresh output directory outside the public source root:

```sh
python3 -I -B build/build_successor.py --config /absolute/path/config.json --runtime-root /absolute/path/runtime98 --out /absolute/path/fresh-output
```

This command is a future-use example, not a newly executed build. The original script and its direct-parent, before/after input and output checks remain unchanged. SDK/JAR/native binaries and model weights are external inputs, not copied into this source publication. `NATIVE-ADDITIONS.json` pins the two diagnostic binaries. Their 41 source files and original fixed-HOST native builder are under `diagnostics/gdn640`; that historical script requires its pinned NDK/vendor/input records and is not represented as a newly portable build.

`PUBLIC-BUILD-SUMMARY640.json`, `PUBLIC-RECIPE-COMPARISON640.json` and `SOURCE-PROVENANCE640.json` record exact provenance. Actual installation and business results remain separate versioned facts. No numerical or business pass is inferred from compilation. No private task content, fixture or Phone dump is copied here.
