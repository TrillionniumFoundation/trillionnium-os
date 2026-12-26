# 640 public source and original build recipe

The current application tree contains the exact **857 production files / 568 Java files** used for version **640**. Four complete changed leaves were recovered from the original 637→640 diff without fuzzy patching; each matches its actual size and SHA-256. The full manifest matches the original 640 manifest, and the other 853 source members are unchanged. [Recovery record](PUBLIC-SOURCE-RECOVERY640.json) · [Complete manifest](PUBLIC-SOURCE-MANIFEST.json)

## Completed original artifacts

The published builder, verifier and external-input lock are the **exact original 640 files**. The original eight-step build completed successfully. This publication copies and verifies source and existing evidence; it performs no new compilation, qualification, signing, installation or model inference.

| Artifact | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete original 640 application JAR | 7,594,591 | `ebc3c939e6118e51c0990b2baf024ae06dbada87375f05046a777f32ca9cf5eb` |
| Original unsigned APK | 80,397,061 | `4f1d6b8c46adcd80a19ca792b4911161fabf736dc390bb514cec1463845ad43c` |
| Actual signed APK | 80,412,790 | `69c8576175a26daf700fb6af15ad108a462afaf6d764c3bd123b27df48d5ebed` |
| Complete source manifest | 157,555 | `0819c3d86c8eb39064b93df5678bfb1d39013ddb443abeb307d74687d484814f` |
| Original build script | 19,280 | `ceeba6fd874edb17a6d80a1aa8e73af04abbb363258f2231f97f58fb2aa613fe` |
| Original external-input lock | 20,145 | `b9982ca51289cb9be7261e5e7704c897e0f395fc406d5601b13490d24c736de4` |

The original complete JAR contains 2,547 classes. The direct 637→640 comparison finds 2,489 identical classes, 50 changed classes and eight additions. All 74 previous native members remain byte-identical, and two fixed GDN diagnostic workers raise the native total to 76. The normal and warm model workers remain unchanged. The runtime set has 98 members.

[Original build summary](PUBLIC-BUILD-SUMMARY640.json) records the eight original command results and their output pins. [Recipe comparison](PUBLIC-RECIPE-COMPARISON640.json) establishes whole-file equality with the original builder and inputs. [Build reuse](PUBLIC-BUILD-REUSE640.json) explicitly records zero new build or qualification executions. The original 288-case / 711-check qualification remains a separate event, without a new Phone or numerical PASS inferred.

## Independent use of the original recipe

Supply the exact tools, ordered compiler dependencies and all 98 runtime members declared by [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json). A config contains only `tools` and `compiler_dependencies`, mapping the required inputs to real local paths. Use a new output directory outside this public source root.

```sh
python3 -I -B build/verify_public_source.py --root .

python3 -I -B build/build_successor.py \
  --config /absolute/path/config.json \
  --runtime-root /absolute/path/runtime98 \
  --out /absolute/path/fresh-output
```

These commands are usage instructions, not another completed build. The original script checks source membership and hashes, the fixed compiler/input order, both parent domains, before/after input integrity, runtime members and package outputs. It compiles the whole Java source set with release 8 and UTF-8, records the complete resulting class map and checks the unsigned package. Source verification alone proves neither a rebuilt APK nor Phone business acceptance.

The direct source/build parent is **637**. The compiler and historical class-inventory baseline is **629**. The required files under `parent637/` and `parent629/` retain those distinct meanings; the original class-delta report against 629 is not the direct 637 comparison. Older generic class maps remain historical records, not an assertion that 640 has the old class inventory.

The original external-input declaration still carries its prebuild pending fields. Those fields describe the input document and a future invocation; they do not undo the completed original build, signing or installation. The public recipe produces an unsigned artifact. Signing credentials, model weights, compiler/runtime binaries and private Phone fixtures are not distributed.

## Added diagnostic native source

[NATIVE-ADDITIONS.json](NATIVE-ADDITIONS.json) pins the two diagnostic binaries. Their complete 41-file source set, original source manifest, build provenance and original native builder are under [diagnostics/gdn640](diagnostics/gdn640). That historical native builder requires its exact NDK, vendor and input records; it is not represented as a newly portable or newly executed build. The two original six-step native builds do not establish numerical equivalence or business quality.

## Versioned evidence

Actual installation and the bound controller are recorded in [ACTUAL640-INSTALLATION-CONTROLLER-FACTS.json](ACTUAL640-INSTALLATION-CONTROLLER-FACTS.json). [VALIDATION.md](VALIDATION.md) separates source, build, qualification and Phone results.

[BUILD637-HISTORICAL.md](BUILD637-HISTORICAL.md) and [PUBLIC-SOURCE-MANIFEST637.json](PUBLIC-SOURCE-MANIFEST637.json) preserve the previous guide and complete manifest byte for byte. All earlier source and metadata remain available at the [fixed 637 public commit](https://github.com/TrillionniumFoundation/trillionnium-os/tree/d1d9e6c9a4fba3191a4e94ce349dd7ec03ec15da/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current).
