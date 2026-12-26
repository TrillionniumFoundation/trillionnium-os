# Rebuilding the actual 990 source

This directory publishes all **860 source files / 571 production Java files** used by the completed actual 990 build. The original full build, signing and normal installation have already completed. This publication copies and checks their exact source and outputs; **it does not execute a second build**. The source came from actual 989, retaining 837 files, changing 20 and adding three. [Provenance](SOURCE-PROVENANCE990.json) · [Original build result](ORIGINAL-BUILD-RESULT990.json) · [Build reuse](PUBLIC-BUILD-REUSE990.json)

## Inputs required by the original recipe

The repository contains the source and fixed metadata. External executable, SDK, dependency, model and parent-output binaries are not bundled with this source publication. Supply the following authorized inputs with exactly the bytes and SHA-256 in [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json):

| Input | Required shape |
| --- | --- |
| Full JDK and Android tools | The pinned Java/Javac pair, D8 JAR, AAPT2 and zipalign; preserve the full matching JDK installation |
| zipalign runtime | `lib64/libc++.so` beside the configured zipalign executable, at the exact pinned content |
| Compiler classpath | Eight named dependencies in the lock's exact order; no substitute or stub JARs |
| Runtime root | All 98 pinned relative members, including the same 76 native libraries; model weights are separate |
| Actual 989 parent build root | `compiled-app.jar` and the original 989 candidate unsigned APK, with the fixed pins below |
| Configuration | A local JSON file with exactly `tools` and `compiler_dependencies`, using absolute local paths |

[CONFIG.example.json](CONFIG.example.json) is a path template, not a download manifest or evidence that those paths exist. Keep `lib64/libc++.so` under the configured zipalign directory. The recipe clears Java injection variables, uses the recorded compile order and checks every external input before and after the build.

The actual 989 parent outputs are required for the recipe's unchanged class, resource and full APK payload comparisons:

| Parent artifact | Bytes | SHA-256 |
| --- | ---: | --- |
| `compiled-app.jar` | 7,607,322 | `568278c44842bd1b804e9408875d5fdb37f07a7f93eee92507eb890983338e6b` |
| `hepta-local-0.989.0-local-bg-litert-candidate-unsigned.apk` | 80,402,987 | `0327ee5b3347eaedd92e5161ff3fdd2fe7acd2331a1143837c373f716bca5ad5` |

The five [parent989](parent989) metadata files identify these outputs and all 2,548 original classes. The three [parent629](parent629) metadata files preserve the compiler and original runtime lineage. The historical two GDN diagnostic workers remain the same bytes introduced in 640; no native library was changed or added by 990. Their separate source and recipe remain under [diagnostics/gdn640](diagnostics/gdn640).

## Verify and build

Run these commands from this directory after preparing the exact external inputs. Choose an output directory that does not yet exist and is outside the source tree.

```sh
python3 -I -B build/verify_public_source.py --root .

python3 -I -B build/build_successor.py \
  --config /absolute/path/CONFIG990.local.json \
  --parent-build-root /absolute/path/actual989-build \
  --runtime-root /absolute/path/runtime-inputs \
  --out /absolute/path/fresh990-output
```

The source verifier checks closed membership, every source hash, the manifest version, text-only public boundaries and absence of the INTERNET permission. The original builder then runs eight recorded stages: Java compilation, D8, AAPT resource compilation/linking, zipalign, alignment inspection, badging and permission inspection. Java compilation uses UTF-8 and `--release 8`; D8 targets the original minimum API 30. The recipe compiles production sources directly, without production overlays or stubs.

After compilation it parses actual class-file `SourceFile` attributes. A changed or added class must belong to one of the reviewed Java source changes. It retains all 2,548 parent classes, prohibits removals, verifies the entire parent and successor APK payload maps, and requires the exact original embedded public build identity. These gates are part of the unchanged original build script.

## Expected original outputs and evidence

| Actual 990 output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,645,957 | `f001d2e10d85bef7b316496dd8ba87c765559108e8527ed01206778d3fe901ca` |
| Candidate unsigned APK | 80,425,166 | `ddd0fa01c7df04d717bcbf99dbe9b242594bc2462267750cc58017d1cd9d76b1` |
| Original signed APK | 80,441,462 | `ab7ea4f2f037cc39354df0461f84d7898a7714fe7467742384ab308f29eece01` |

The original build's eight commands returned zero. The complete JAR has 2,559 classes: 2,438 equal to the parent, 110 changed and 11 added. All 98 runtime members and all 76 native members remain unchanged. The unsigned archive has 103 payload members; signing retains all of them and adds three META-INF members. [Output pins](ACTUAL-BUILD-OUTPUT-PINS990.json) · [Class inventory](APPLICATION-CLASSES990.json)

The signed output is an original artifact, not an instruction to reproduce the signing key. No signing credentials or private keys are included. A future build is not evidence of a new installation or business pass. The existing **872 cases / 2,145 checks** were performed against the original complete 990 JAR; no qualification was rerun by this publication. Private original fixtures are not distributed. [Qualification scope](PUBLIC-QUALIFICATION990.json)

## Exact recipe and the public metadata projection

[build/build_successor.py](build/build_successor.py) is byte-identical to the original 27,161-byte script, SHA-256 `3bf84a80298ae65c5ecf22b0e55f48a1b0311b18f3be0c475fb7c7c4e29970a0`. [build/verify_public_source.py](build/verify_public_source.py) is also unchanged.

The original version reservation contains private HOST paths and an internal owner name. The public [VERSION-RESERVATION.json](VERSION-RESERVATION.json) removes those eight fields while retaining content pins and the original version/source-parent/preparation-predecessor checks. The public external lock changes only `version_reservation` to the projected record's pin. [ORIGINAL-EXTERNAL-INPUTS990.json](ORIGINAL-EXTERNAL-INPUTS990.json) preserves the path-free original lock exactly.

The original builder checks these metadata files before and after execution. Their public hashes therefore differ from the original HOST input manifest; this is recorded explicitly in [PUBLIC-RECIPE-COMPARISON990.json](PUBLIC-RECIPE-COMPARISON990.json). Production source, compiler/runtime inputs, parent-output checks and the exact embedded identity remain unchanged. This publication has not run the projected recipe as a second build.

The `signed:false`, `installed:false` and pending output fields in the original prebuild lock describe that historical preparation step. The current completed installation is recorded separately in [STATUS.json](STATUS.json) and [the 990 installation facts](ACTUAL990-INSTALLATION-CONTROLLER-FACTS.json). Older build instructions and results retain their versioned scope, including [640 build reuse](BUILD640-REUSE.md).
