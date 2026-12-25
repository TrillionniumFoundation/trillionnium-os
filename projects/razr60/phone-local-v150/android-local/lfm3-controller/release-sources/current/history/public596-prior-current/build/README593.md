# Public 593 build

The direct production and public source parent is version 592. This release changes only the Android version metadata and `GeneralAppProductQuery.java`. The Product change recognizes the reviewed, fully bound search toolbar without relaxing the original graph, ownership, query or deadline checks. The paired HOST reader is separately qualified; this public source build does not establish an Android business result.

## Build from explicit offline inputs

From this `current` directory:

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py \
  --config /absolute/path/to/build-config.json \
  --runtime-root /absolute/path/to/verified-runtime \
  --out /absolute/path/to/new-public-output
```

Use `build/CONFIG593.example.json` and provide the exact tools, eight compiler dependency JARs and ZIP alignment runtime pinned in `EXTERNAL-INPUTS.json`. The runtime directory must contain its 96 exact members, including the dependency DEX and all 74 native members. Use the public synthetic benchmark corpus from `source/assets/local-tool-benchmark/corpus.json`. The output directory must be new. The build does not download model weights or dependencies.

The unchanged builder compiles all 551 production Java files, verifies all 2,474 class members and the complete qualified JAR, then verifies the application DEX, Android manifest/resources and the unsigned payload. The original outputs and each tool's stdout/stderr are retained. All 74 native members and their source recipes are unchanged from 592. `NATIVE-REBUILD-SOURCES592.json` and `build/NATIVE-WORKERS592.md` remain the exact native source recipe references; this APK build consumes their fixed artifacts and does not claim a new native compilation.

## Public package boundary

`PUBLIC-SOURCE-MANIFEST.json` covers all 796 public source files. `SOURCE-PROJECTION593.json` records the exact two-file delta and the retained native recipe. The public build keeps the existing portable source and synthetic-corpus boundary, and preserves all other published files and current business documentation.

`PUBLIC-BUILD-RESULT593.json` and `PUBLIC-BUILD-COMPARISON593.json` record the independent build. The public APK has 101 payload members; the qualified private APK has 104. Three private qualification assets are excluded. Of the 101 common names, 99 are byte identical, including both DEX files, all 74 native members, the Android manifest and resources. Only the public build identity and synthetic corpus differ. The public APK is therefore not a byte-for-byte copy of the private APK.

This build does not sign or install an APK, access a phone, run a local model, prove that any model weight is present, or claim a new Android business success. Private task records, original AX, device identifiers, account data, credentials, benchmark prompts and weights are not distributed. Installation and business evidence must remain attached to their actual version and original receipts.
