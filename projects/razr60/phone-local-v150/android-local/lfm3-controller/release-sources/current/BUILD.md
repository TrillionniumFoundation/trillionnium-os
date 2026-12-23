# Rebuilding the public 544 application

The public build uses explicit pinned inputs and makes no network or phone calls. It creates an **unsigned diagnostic APK**. It does not load signing credentials, install the application, or run a model.

## Verify the sources

From this directory, run:

```sh
python3 -I -B build/verify_public_source.py --root .
```

`PUBLIC-SOURCE-MANIFEST.json` covers the same 715-file projection as public541, including all 526 production Java sources. Every projected file must match its length and SHA-256. Missing, extra, binary and private source members are rejected. The additional Mini4.7 upstream patch is outside this application projection and is indexed by `NATIVE-SOURCE-INPUTS.json`.

## Supply the build inputs

`EXTERNAL-INPUTS.json` pins Java and Android build tools, eight compiler dependencies, dependency DEX and all 92 runtime files. Supply the exact `tools` and `compiler_dependencies` mappings shown by `CONFIG.example.json`; paths are local configuration and are not distributed.

The 71 native members comprise 67 library files and four LiteRT asset libraries. The builder requires the fixed original 60-member map, exactly 58 retained members, the two reviewed Mini4.7 common/worker replacements, and the fixed separate MiniCPM5 eleven-member addition. Runtime membership and every member's bytes are checked; a different 71-file set is not accepted. OCR and other retained runtime bytes remain unchanged.

External binary inputs, SDKs, model weights and credentials are not included in Git.

## Build and compare

Use a fresh output directory outside this public source directory:

```sh
python3 -I -B build/build_public.py \
  --config /absolute/path/public-build-config.json \
  --runtime-root /absolute/path/runtime544 \
  --out /absolute/path/public-build544
```

The build compiles every application Java source, creates a deterministic JAR, runs D8, compiles and links Android resources, assembles the explicit runtime files, and verifies alignment, version identity and the absence of the INTERNET permission.

All 2,361 application classes must match `EXPECTED-APPLICATION-CLASSES.json`. The expected complete JAR SHA-256 is `1e609af0eacac6c9d7e07d424f7401e5956ac35b4051bcb7c2691088e2dc2244`. Application DEX, dependency DEX and resource maps are checked separately.

The public identity describes only the exported source and runtime inputs; private qualification assets are omitted. Therefore the whole public unsigned APK is not asserted equal to the production unsigned or signed APK. `PUBLIC-BUILD-RESULT.json` records the independent reconstruction.

## Native source and tests

`NATIVE-SOURCES.md` documents the exact upstream revision, original native build inputs and inherited mandatory-grammar patch. The complete MiniCPM5 source and license capsule remains under `source/native/runtime-candidates/minicpm5_moe15b/`. The public Java/APK builder imports pinned native outputs; it does not cross-compile or execute them.

`tests/contract-regressions/README.md` explains the six public authored-data tests. These tests have no private device fixture and no production class overlay. They establish HOST contract behavior only. Existing historical reports retain their original version identity.

Standard production signing, ordinary installation and phone business acceptance are separate operations.
