# Rebuilding the public 549 application

The builder takes explicit pinned inputs and makes no network or phone calls. Its output is an unsigned diagnostic APK.

## Verify and build

PUBLIC-SOURCE-MANIFEST.json covers 720 exact source files, including all 527 production Java files, copied without rewriting from the frozen 549 source. The obsolete retirement class is omitted because the current production tree uses the retained 547 cleanup implementation. Historical source remains in the preceding Git commit.

```sh
python3 -I -B build/verify_public_source.py --root .

python3 -I -B build/build_public.py \
  --config /absolute/path/public-build-config.json \
  --runtime-root /absolute/path/runtime549 \
  --out /absolute/path/public-build549
```

EXTERNAL-INPUTS.json pins five Java/Android tools, eight compiler dependencies and 92 runtime files. Supply local paths through CONFIG.example.json. The 71 native members comprise 67 libraries and four LiteRT asset libraries. All are retained from the actual547 source parent. The 58/2/11 split describes historical origin. Binary SDK/toolchain inputs and model weights remain separately licensed inputs.

The build compiles all Java, packages a deterministic JAR, runs D8, compiles/links resources, then verifies payload membership, alignment, version and absence of INTERNET permission. All 2,373 classes must match EXPECTED-APPLICATION-CLASSES.json. The complete production JAR SHA-256 is 00b2f827422c10a3c5ca65c97fb5f66f19d03bf1c2f119320bc6399b2a42fd80. Primary DEX, dependency DEX and Android resource maps are checked separately.

PUBLIC-BUILD-RESULT.json records the reconstruction. The public identity describes exported inputs only; private qualification assets are omitted. Whole production APK equality, signing, installation and business success remain separate claims.

## Reproduce the affected authored parser checks

```sh
python3 -I -B tests/contract-regressions/run_owner_parsers549.py \
  --config /absolute/path/public-build-config.json \
  --jar /absolute/path/public-build549/compiled-app.jar \
  --out /absolute/path/public-parser-tests549
```

The 549 runner differs from the retained 546 runner only in the fixed JAR and report/version labels. It uses the same three authored harnesses and six unchanged owner cases, compiles only test classes, forbids production shadowing, and checks loaded production JAR origins. Fixture titles keep their original 546 labels; they are authored strings, not device-version observations.

The actual affected 549 production checks are indexed separately. The export does not rerun already accepted suites solely because the same JAR was reconstructed. Older test reports remain historical. Private Flight images, AX/OCR and model transcripts are omitted.

## Native source and external recipe

Exact failclosed sampling source, generated header and notes remain under source/native/runtime-candidates/mobi0510/failclosed-source/. The five-location recipe at external-sources/mobi0510/failclosed/REBUILD_ARM_R3.py is unchanged from public545/546. The private-location original remains an explicit exclusion with exact provenance.

This public build performs no native cross-compile, arbitrary-location native qualification, model load or model download. Preserve all upstream licenses and notices, including the separate MiniCPM5 source capsule. File hashes do not grant redistribution rights.
