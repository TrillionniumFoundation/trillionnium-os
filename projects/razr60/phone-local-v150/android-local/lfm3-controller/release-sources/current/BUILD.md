# Rebuilding the public 545 application

The public build takes explicit pinned inputs and makes no network or phone calls. It produces an unsigned diagnostic APK.

## Verify the source projection

From this directory:

```sh
python3 -I -B build/verify_public_source.py --root .
```

`PUBLIC-SOURCE-MANIFEST.json` covers 719 exact production source files, including all 526 production Java sources. Four exact native source/provenance files were added to the previous 715-file projection. The original native producer script contains private host locations and is represented by a parameterized derivative outside the exact projection. `PUBLIC-SOURCE-BOUNDARY.json` records that exclusion, both script identities and the reversible five-location adaptation.

Every projected member must match its length and SHA-256. Missing, extra, binary and private source members are rejected.

## Supply the build inputs

`EXTERNAL-INPUTS.json` pins Java and Android tools, eight compiler dependencies, dependency DEX and all 92 runtime files. Supply local paths using the exact `tools` and `compiler_dependencies` mappings in `CONFIG.example.json`.

The 71 native members contain 67 libraries and four LiteRT asset libraries. The builder requires the fixed original 60-member cohort, exactly 58 retained members, the two reviewed Mini4.7 common/worker replacements and the separate MiniCPM5 eleven-member addition. It checks membership and every member's bytes. All 71 outputs are unchanged from public 544. The original OCR and other retained runtime inputs remain unchanged.

SDKs, binary inputs, model weights and credentials are not distributed in Git.

## Build and compare

Use a fresh output directory outside this public source directory:

```sh
python3 -I -B build/build_public.py \
  --config /absolute/path/public-build-config.json \
  --runtime-root /absolute/path/runtime545 \
  --out /absolute/path/public-build545
```

The build compiles every production Java source, creates a deterministic JAR, runs D8, compiles and links Android resources, assembles the exact runtime set and checks alignment, version identity and absence of the INTERNET permission.

All 2,365 application classes must match `EXPECTED-APPLICATION-CLASSES.json`. The complete JAR SHA-256 is `a097062c6931c7565a23c59c1e3c78c3a436427b212c75613c283106ca60b2fe`. Application DEX, dependency DEX and Android resource maps are checked separately.

The public build identity describes the exported source and runtime inputs. Private qualification assets are omitted, so the entire public unsigned APK is not asserted equal to the production APK. `PUBLIC-BUILD-RESULT.json` records the actual independent reconstruction.

## Native source and retained build recipe

The complete modified sampling source and generated dependency header are under `source/native/runtime-candidates/mobi0510/failclosed-source/`. The public recipe is `external-sources/mobi0510/failclosed/REBUILD_ARM_R3.py`; its accompanying location example and README explain the required original pinned input cohorts and the original post-link report failure. The private-location original remains identified by its unchanged hash. Function bodies, source pins and native checks are retained.

This is a retained recipe with explicit input locations, not evidence of a new independent native cross-compile. The public Java/APK builder imports the qualified native outputs. Upstream source, toolchains, vendor/SDK cohorts and exact original build metadata must be supplied under their own licenses. The original native report and separate successful read-only postcheck are not rewritten into one successful execution.

The complete MiniCPM5 15B-A2.5B source/license capsule remains under `source/native/runtime-candidates/minicpm5_moe15b/`. Keep its full license texts and upstream notices; hashes do not grant additional redistribution or commercial rights.

Public authored test sources retain their original version scope. Standard production signing, ordinary installation and phone business acceptance are separate operations.
