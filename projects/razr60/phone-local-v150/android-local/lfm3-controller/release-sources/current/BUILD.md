# Rebuilding the public 546 application

The public builder takes explicit pinned inputs and makes no network or phone calls. Its result is an unsigned diagnostic APK.

## Verify the exact source projection

```sh
python3 -I -B build/verify_public_source.py --root .
```

`PUBLIC-SOURCE-MANIFEST.json` covers 720 exact source files, including every one of the 527 production Java files. They are copied from the frozen 546 source without rewriting. The 545 native source/provenance capsule and parameterized external recipe are preserved. The original private-location recipe remains an explicit exclusion; its hash, the separate public derivative and the five-location adaptation remain recorded in `PUBLIC-SOURCE-BOUNDARY.json`.

## Supply fixed external inputs

`EXTERNAL-INPUTS.json` pins the Java/Android tools, eight compiler dependencies and all 92 runtime files. Supply your local paths through the exact `tools` and `compiler_dependencies` mappings in `CONFIG.example.json`.

The 71 native members comprise 67 libraries and four LiteRT asset libraries. The builder retains the exact original 60-member provenance, 58 unchanged members, two reviewed Mini4.7 common/worker replacements and the independent eleven-member MiniCPM5 addition. That decomposition describes historical origin. The current 544-to-546 native delta is 71 retained, zero replaced and zero added.

Binary SDK/toolchain inputs, model weights and credentials are supplied separately under their own licenses. No native cross-compile is repeated by this public Java/APK reconstruction.

## Build once with explicit inputs

Use a fresh output directory outside the public source directory:

```sh
python3 -I -B build/build_public.py \
  --config /absolute/path/public-build-config.json \
  --runtime-root /absolute/path/runtime546 \
  --out /absolute/path/public-build546
```

The builder compiles all production Java files, packages a deterministic JAR, runs D8, compiles/links Android resources, assembles the exact runtime set, and checks alignment, version identity and absence of the INTERNET permission.

All 2,372 class members must match `EXPECTED-APPLICATION-CLASSES.json`. The complete production JAR SHA-256 is `ce2ea1a3abb5b3df4e16eaa367531f107fd0537aed541230dded9ed7061e6daa`. The primary DEX, dependency DEX and resource maps are checked separately. `PUBLIC-BUILD-RESULT.json` records the actual reconstruction.

The public identity describes only exported source/runtime inputs. Private qualification assets are omitted. Whole public APK equality with the production package, production signing and phone installation are not implied.

## Reproduce the new authored parser checks

```sh
python3 -I -B tests/contract-regressions/run_owner_parsers.py \
  --config /absolute/path/public-build-config.json \
  --jar /absolute/path/public-build546/compiled-app.jar \
  --out /absolute/path/public-parser-tests546
```

This compiles three test classes separately with the complete production JAR first on the class path. It rejects production-class shadowing and checks each loaded production class origin. The six owner cases are authored instructions with original text/hash/length retained; they contain no captured phone data.

Inherited tests retain their original version scope. Do not interpret a HOST parser pass as a model decision, live input authorization, successful business task or cleanup proof.

## Retained native recipe

The exact modified sampling source and generated dependency header remain under `source/native/runtime-candidates/mobi0510/failclosed-source/`. The public recipe is `external-sources/mobi0510/failclosed/REBUILD_ARM_R3.py`. Its source, location example and README are unchanged from published545. Original native command results and the separate postcheck retain their original meaning; this export does not claim an independent native rebuild or arbitrary-location portability.

The MiniCPM5 source/license capsule remains under `source/native/runtime-candidates/minicpm5_moe15b/`. Preserve all licenses and upstream notices. Hash verification does not grant redistribution rights.
