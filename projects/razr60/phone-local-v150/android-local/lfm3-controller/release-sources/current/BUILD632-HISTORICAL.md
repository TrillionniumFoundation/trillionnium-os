# Reproduce the public632 source build

The frozen public tree contains 857 text files and 568 Java sources. The original632 build completed all eight steps: javac, D8, resource compilation, resource linking, ZIP alignment, alignment verification, package badging and permissions. This publication reuses that completed event and verifies its artifacts; it does not claim another full rebuild was run.

The full2,538-class JAR is7,571,116 bytes with SHA-256 `c7c899d3d2e4c5dae60134f4571fc2cb34ab839622e1e4baab58aec2e50f998c`. The original unsigned APK is80,268,459 bytes / `1599f71dadd82d3f3b30f36dbde0a58397cab71fbe8530433ac541447f293c69`. All101 payload members match the owner-signed APK;74 native members and 96 runtime inputs are fixed. Signing credentials are not published. [Exact original result](PUBLIC-BUILD-RESULT632.json) · [Post-build reuse verification](PUBLIC-BUILD-REUSE632.json) · [Output pins](ACTUAL-BUILD-OUTPUT-PINS632.json)

## Verify source membership

```sh
python3 -I -B build/verify_public_source.py --root .
```

This checks the complete manifest, UTF-8 text, file hashes, package/version and no INTERNET permission. It performs no compilation, Phone action or inference.

## Rebuild with pinned external inputs

Provide the exact compiler dependencies and tools plus all 96 runtime members listed in [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json). Preserve the included `parent629` metadata; those are real build inputs.

```sh
python3 -I -B build/build_successor.py \
  --config PATH_TO_PINNED_CONFIG \
  --runtime-root PATH_TO_PINNED_RUNTIME \
  --out NEW_OUTPUT_DIRECTORY
```

The config must satisfy the included builder's original schema and fixed input pins. The source tree alone does not supply Android SDK binaries, the shared JDK, native payloads, model weights or signing keys. Do not replace a missing pinned input with a stub or a different SDK and call the resulting artifact reproduced.

Original prebuild metadata may state `installed=false`, `signed=false` or `owner_apk_reproduced=false`. Those fields describe their original build-time event. They remain unchanged; the later whole-payload comparison and actual installation are documented separately in [PUBLIC-BUILD-REUSE632.json](PUBLIC-BUILD-REUSE632.json) and [installation facts](INSTALLATION632-CONTROLLER-FACTS.json).

The production verifier retains the peer627 bare-version compatibility branch. The current632 source is not a630 projection. [632 provenance](SOURCE-PROVENANCE632.json) · [Historical630 build](../checkpoint630/BUILD.md) · [Historical629 build](BUILD629-CHECKPOINT.md)
