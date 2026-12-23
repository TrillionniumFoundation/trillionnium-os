# Build the public 531 source candidate

The public entry point compiles every Java file in the public source manifest,
compares every produced class with the final 531 application class inventory,
runs D8, builds the manifest and resources, and packages an unsigned diagnostic
APK from the explicitly pinned runtime inputs. It does not sign or install.

The configuration supplies canonical local paths for five tools and eight
compiler dependencies. `EXTERNAL-INPUTS.json` fixes their bytes, SHA-256 values
and classpath order. `CONFIG.example.json` contains placeholders only; keep the
real configuration outside the checkout. Runtime files go in an authorized
local directory with the exact APK-relative layout listed in the same lock.

```bash
python3 -B build/verify_public_source.py
python3 -B build/build_public.py \
  --config /absolute/path/to/build-config.json \
  --runtime-root /absolute/path/to/authorized-runtime \
  --out /absolute/path/to/new-public531-build
```

Use complete working tool installations, not isolated executable launchers.
The compiler dependencies are JSON 20240303, Android SDK API 36, Kotlin stdlib
2.1.0, JetBrains annotations 23.0.0, ONNX Runtime Android 1.21.1, and the three
specified WindowInfos/OCR/OpenCV compile declarations. Compile declarations
are not packaged in the application DEX.

The runtime lock covers the retained native cohort, dependency DEX, Kotlin
resources, OCR assets and LiteRT module assets. Obtain them from authorized
upstream distributions or a retained authorized build cache under their
respective terms. This entry point performs no download and does not confer
redistribution rights. The lock does not include private device fixtures or
their hashes.

The public APK's build identity describes its own published source and explicit
inputs. Private model-qualification assets are omitted. Consequently, equality
of production classes and primary DEX does not mean that the entire public APK
equals the separately signed owner artifact. Its `RESULT.json` reports these
boundaries explicitly.

Public CI verifies the public source projection and publication boundary. A
full explicit-input rebuild has a separate result; neither check is an Android
business test. Do not substitute an older version's CI run for 531 qualification.

The exact public source manifest, external-input lock and actual rebuild result
are published with this source. See STATUS.json for the recorded build, signing
and phone acceptance status; source publication does not imply device acceptance.

The runtime lock contains 81 files, including 56 libraries under lib/ and four
LiteRT libraries under assets/. The 11-library MobiInfer 0.5.10 addition is
pinned separately from the retained runtime. Its custom worker sources,
upstream patches and notices are in external-sources/mobi0510; see
[NATIVE-SOURCES.md](NATIVE-SOURCES.md). This Java/APK build imports their
existing bytes and does not rebuild or execute native code.

This export is an unsigned 531 reconstruction of the complete reviewed source union based on 525. Its public Git baseline is 530. It includes the combined initialization, registered Notally routing, product, flight, result-reading and retained-cleanup changes. OCR min320 and all 81 runtime members are inherited unchanged; see STATUS.json. Historical reports retain their original versions; HOST-QUALIFICATION531.json records the separate final531 evidence.
Its public reconstruction and host regression and offline OCR reproduction checks do not establish phone
or business acceptance. Keep signing and installation separate.
