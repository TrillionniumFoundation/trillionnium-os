# Build public Hepta 225

Use `tools/build_public225.py` for this version. It compiles this public source
projection and produces an unsigned diagnostic APK. It does not sign,
install, launch a controller, run a model, read a device or send UI input.

## Explicit external inputs

The pinned HOST setup is Linux x86-64, Python 3, JDK 17.0.21+9, the Android
API 36 compile JAR, R8/D8 8.7.18, and the declared AAPT2/zipalign binaries.
The public entrypoint contains no developer-home paths. A local JSON config
provides canonical tool/dependency paths.

[BUILD225-DEPENDENCIES.json](rebuild-inputs/BUILD225-DEPENDENCIES.json)
lists byte sizes and SHA-256 values for:

- Five tool entry files: `java`, `javac`, the D8 JAR, `aapt2` and `zipalign`.
  Supply each complete working tool installation; a launcher hash does not
  replace the installation's libraries.
- Eight compiler JARs: `json-20240303.jar`, `android.jar`,
  `kotlin-stdlib-2.1.0.jar`, `annotations-23.0.0.jar`,
  `onnxruntime-android-1.21.1.jar`, `compile-only-window-infos.jar`,
  `ocr-dex-derived-host-only.jar` and `opencv-dex-derived-host-only.jar`.
  The last three provide compile-only API declarations and are not packaged
  as application definitions.
- Fifty-four runtime entries: 43 native libraries, `classes2.dex`, seven
  Kotlin built-in resources and three OCR asset files.
- Eight unchanged source notice files.

Use an authorized local dependency cache or obtain/build the artifacts under
the applicable upstream/vendor terms. The pins and native provenance preserve
the GenieX 0.13 MM2 and Mobiinfer lineage. This is an explicit-input build,
not an automatic download or complete native-regeneration recipe.
The four excluded historical test/provenance inputs are not required for this build.
No new runtime binary redistribution is authorized by the dependency manifest.

## Configure and run

Copy
[CONFIG225.example.json](rebuild-inputs/CONFIG225.example.json)
outside the checkout and replace all example paths with your tool and JAR
paths. Each supplied file must match its locked size/hash.

Provide a directory containing the exact APK-relative runtime layout:

```sh
python3 tools/build_public225.py \
  --config /absolute/path/to/hepta-build-config.json \
  --runtime-root /absolute/path/to/authorized-runtime \
  --out /absolute/path/to/new-public225-build
```

Or provide an authorized existing APK that contains the exact runtime entries:

```sh
python3 tools/build_public225.py \
  --config /absolute/path/to/hepta-build-config.json \
  --runtime-apk /absolute/path/to/authorized-runtime.apk \
  --out /absolute/path/to/new-public225-build
```

The APK option consumes only the 54 locked runtime entries. It does not reuse
the donor's application Java/primary DEX, manifest, resource table, signature
or build-identity asset. Application Java, the primary DEX and resources are
rebuilt from the public source.

The output must be a new directory outside the source tree. It contains
`RESULT.json`, original command stdout/stderr, the compiled JAR, DEX,
resources, source snapshot, APK/member manifests and
`hepta-local-0.225.0-geniex013-mm2-public-unsigned.apk`.

The supported configuration stays **diagnostic**: `--debug-mode`, compile
SDK 36, target SDK 35 and minimum SDK 30. No release-mode switch is provided,
so the debug-gated local import/diagnostic behavior is not silently changed.

## Actual public verification

The current complete public build passed all ten HOST commands. It compiled
the 375 production Java files and reproduced all 1,695 qualified class
members and the qualified primary DEX. It also rebuilt resources, checked
the 43 native files and all other external runtime entries, aligned the APK
and checked its version, diagnostic flag, target SDK and lack of the
`INTERNET` permission.

Its exact result is
[PUBLIC225-BUILD-RESULT.json](provenance/PUBLIC225-BUILD-RESULT.json).
The unsigned public APK is **47,816,556 bytes**, SHA-256
`94abda7ee90fcf181b8d0220c318cda88d4c62833013c0b28cfe6011b93f9063`.
It has not been signed or installed by this public build.

The previous 224 public build and its qualification remain retained under
their versioned names. The 225 public build used a fresh output directory and
the same 1,493-member publication boundary. Older results are not relabeled
as verification of this new source or APK.

The new identity asset binds the actual public source map, builder and
external-input lock. It differs from the full qualified artifact's identity.
This public execution did not run private fixture-based qualification,
rebuild native libraries or verify Android-runtime/business behavior.

## Full qualified artifact references

These retained identities describe the complete owner HOST build,
a different source subject from the public projection:

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| Full source manifest | 223352 | 6c3b1c0c4b74dcd2a66e5a5a8a6134c543a361e1ced214d1b1576614ed268c56 |
| Full HOST RESULT | 195605 | 2e2a94445e603e9b8131c56e91dc1597ad61423d39f770dc04bff136220ab636 |
| Qualified application JAR | 5036961 | d52aef65b7eae5fd7165da54905474d1f1474030eb1c43c70dec69cf5b059926 |
| Qualified primary DEX | 5579052 | 94a473449a4ca6aeb77086622dcc1d7e11203e9433e735b29ff5cf35d3707951 |
| Qualified unsigned APK | 47944303 | ed44917c1d8dafe633d6d79d379662fce2aad32584d2f91a3c5595aa56d6a798 |

The exact full source map is
[QUALIFIED225-SOURCE-MANIFEST.json](rebuild-inputs/QUALIFIED225-SOURCE-MANIFEST.json).
[EXTERNAL-INPUTS225.json](rebuild-inputs/EXTERNAL-INPUTS225.json) records the
fifteen excluded source members. A file hash does not publish its contents.

The qualified owner build completed 47 commands and 21 same-full-JAR groups.
Those results are retained as their own qualification and are not relabeled
as a 47-command public-source execution. See
[QUALIFICATION-225.md](QUALIFICATION-225.md).

## Signing

This entrypoint stops at an unsigned APK. The owner's existing key and
password are not part of the checkout, config or build result. Signing with
another key creates a different installation identity. No device update,
credential access or automated signing operation is implemented here.
