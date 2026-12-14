# Build public Hepta 226

Use [tools/build_public226.py](tools/build_public226.py) for this version.
It compiles the public source projection and produces an unsigned diagnostic
APK. It does not sign, install, launch a controller, run a model, read a
device or send UI input.

## Explicit external inputs

The pinned HOST setup is Linux x86-64, Python 3, JDK 17.0.21+9, Android API
36, R8/D8 8.7.18 and the declared AAPT2/zipalign binaries. The public
entrypoint contains no developer-home paths. A local JSON config provides
canonical tool and dependency paths.

[BUILD226-DEPENDENCIES.json](rebuild-inputs/BUILD226-DEPENDENCIES.json)
locks five tool entry files, eight compiler JARs, 54 runtime entries and
eight notice files by size and SHA-256. Supply complete working tool
installations; a launcher hash does not replace their libraries.

The runtime set is unchanged: 43 native libraries, classes2.dex, seven
Kotlin built-in resources and three OCR asset files. The compiler set is
json-20240303.jar, android.jar, kotlin-stdlib-2.1.0.jar,
annotations-23.0.0.jar, onnxruntime-android-1.21.1.jar,
compile-only-window-infos.jar, ocr-dex-derived-host-only.jar and
opencv-dex-derived-host-only.jar. The last three provide compile-only
declarations and are not packaged as application definitions.

Use an authorized local dependency cache or obtain/build the artifacts
under the applicable upstream and vendor terms. This is an explicit-input
build, not an automatic download or complete native-regeneration recipe.
The four private historical test/provenance files are not needed for this
build. The dependency manifest does not authorize redistribution of new
runtime binaries.

## Configure and run

Copy [CONFIG226.example.json](rebuild-inputs/CONFIG226.example.json) outside
the checkout and replace its example paths. Each input must match its pin.

With an exact APK-relative runtime directory:

    python3 tools/build_public226.py \
      --config /absolute/path/to/hepta-build-config.json \
      --runtime-root /absolute/path/to/authorized-runtime \
      --out /absolute/path/to/new-public226-build

Or with an authorized APK containing those same runtime entries:

    python3 tools/build_public226.py \
      --config /absolute/path/to/hepta-build-config.json \
      --runtime-apk /absolute/path/to/authorized-runtime.apk \
      --out /absolute/path/to/new-public226-build

The APK option consumes only the 54 locked runtime entries. Application
Java, the primary DEX, manifest, resources and build identity are rebuilt.
It does not reuse the donor's signature or application definitions.

The output must be a new directory outside the source tree. It contains
RESULT.json, original command logs, the compiled JAR, DEX, resources,
source snapshot, member manifests and
hepta-local-0.226.0-geniex013-mm2-public-unsigned.apk.

The configuration remains diagnostic: --debug-mode, compile SDK 36, target
SDK 35 and minimum SDK 30. No release-mode switch is provided.

## Actual public verification

All ten HOST commands passed. The 377 Java sources produced 1,698 classes.
The entire application JAR and the primary DEX match qualified 226 byte for
byte. Resources, every external runtime pin, alignment, the version,
diagnostic flag, target SDK and lack of INTERNET permission were checked.

The original result is
[PUBLIC226-BUILD-RESULT.json](provenance/PUBLIC226-BUILD-RESULT.json).
The public unsigned APK is **47,827,205 bytes**, SHA-256
be2cba818b86a81a13b1f219efc40756020e73167aac6d82799bd692d75c648a. It was not signed or installed by this build.

The projection has 1,495 qualified source members. Its build snapshot adds
the versioned public builder and dependency lock. The generated identity
therefore differs from the full owner's identity. No private fixture suite,
native recompilation, Android runtime or business operation ran.

Older public results stay under their versioned names and are not relabeled
as verification of the new source.

## Complete qualified artifact references

These identities describe the separately qualified complete owner HOST
build, which includes private fixture inputs:

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| Full source manifest | 223627 | d505770b0e3e38ab9ef72907c763a764fe07026dee9b5fd3e31c256210cb6d58 |
| Full HOST RESULT | 224153 | a9816d9716877d76df595a1d995f6b8380c72c6aae4999ea77955c862f1cd23f |
| Qualified application JAR | 5059325 | 923b07565bf2f26486a5f6dfa7dc6c92d98ca93e585311412da5e18338619363 |
| Qualified primary DEX | 5603612 | c93900074f04b7a8b1d9ddb2159ab5e9eea3ebd89ab175618ea25527b44217ce |
| Qualified unsigned APK | 47955036 | 685aa4966c74d6ee148af1d3cdfda10590e08b312f79ae544b84ea3f5069188d |

The exact full source map is
[QUALIFIED226-SOURCE-MANIFEST.json](rebuild-inputs/QUALIFIED226-SOURCE-MANIFEST.json).
[EXTERNAL-INPUTS226.json](rebuild-inputs/EXTERNAL-INPUTS226.json) identifies
the fifteen excluded members by hash; it does not publish their contents.

The owner HOST build passed 55 commands and 28 same-full-JAR groups.
Those are separate from the ten public commands. See
[QUALIFICATION-226.md](QUALIFICATION-226.md) for the scope of each result.

## Signing and device use

This entrypoint stops at an unsigned APK. The owner's key and password are
not part of the checkout, config or result. Signing with another key creates
a different installation identity. No device update, credential access or
automated signing operation is implemented here.
