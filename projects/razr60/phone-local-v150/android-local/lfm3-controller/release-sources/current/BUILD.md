# Build the public 537 source

The public entry point compiles every Java file in the public source manifest,
compares every produced class with the final 537 application class inventory,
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
  --out /absolute/path/to/new-public537-build
```

Use complete working tool installations, not isolated executable launchers.
The compiler dependencies are JSON 20240303, Android SDK API 36, Kotlin stdlib
2.1.0, JetBrains annotations 23.0.0, ONNX Runtime Android 1.21.1, and the three
specified WindowInfos/OCR/OpenCV compile declarations. Compile declarations
are not packaged in the application DEX.

The runtime lock covers exactly 56 lib members and 4 LiteRT asset libraries,
dependency DEX, Kotlin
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
business test. Do not substitute an older version's CI run for 537 qualification.

The exact public source manifest, external-input lock and current rebuild status
are published with this source. The separate public537 rebuild has not been run;
its expected class, DEX and resource pins come from the completed owner build. See STATUS.json for the recorded build, signing
and phone acceptance status; source publication does not imply device acceptance.
