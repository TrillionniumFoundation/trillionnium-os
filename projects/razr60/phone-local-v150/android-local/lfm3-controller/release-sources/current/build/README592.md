# Public 592 build candidate

This directory contains the public source projection for the 592 candidate. The direct production source parent is 591. The comparison with the published source is 589. Business documentation from the current publication is kept separately and is not replaced by this candidate.

## Reproduce Java, DEX and the unsigned public APK

Run from this `current` directory:

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py \
  --config /absolute/path/to/build-config.json \
  --runtime-root /absolute/path/to/verified-runtime \
  --out /absolute/path/to/new-public-output
```

`build/CONFIG592.example.json` shows the required configuration fields. Supply canonical local paths to the exact compiler tools and eight dependency JARs pinned in `EXTERNAL-INPUTS.json`. The ZIP alignment tool also requires the pinned `lib64/libc++.so` beside it. The output directory must not already exist.

The runtime directory must contain the 96 exact members in `EXTERNAL-INPUTS.json`, including `classes2.dex`, 74 native members and the pinned assets. The benchmark corpus member must be the public synthetic corpus from `source/assets/local-tool-benchmark/corpus.json`. External binaries and model assets are not published as source here. The build does not download dependencies or model weights.

The builder compiles all 551 production Java files, verifies all 2,474 class members and the complete JAR hash, produces the application DEX, compiles the Android manifest/resources and packages an unsigned APK. Each tool's original stdout/stderr is retained. A failure does not become a successful build by dropping the comparison.

## Public versus private package boundary

The public APK has 101 payload members. The qualified private build has 104. Three private qualification assets are deliberately excluded. Of the 101 shared member names, 99 are expected to be byte identical; the public build identity and the synthetic benchmark corpus differ. Both DEX files, all 74 native members, the Android manifest and resources must match the qualified 592 outputs.

The public build does not reproduce the private APK byte for byte, does not sign an APK and does not install or test an Android device. `PUBLIC-BUILD-RESULT592.json` and `PUBLIC-BUILD-COMPARISON592.json` record the actual independent build result and exact comparison. Original device logs, task records, owners, account data, credentials, private benchmark prompts and model weights are excluded.

## Source accounting

`SOURCE-PROJECTION592.json` accounts for every production change from 589 to 592: 17 changed and 24 added files. Twelve provenance records remain private HOST evidence; the two new native carrier files are represented by fixed external runtime pins and their public build sources/recipes. Portable metadata projections retain hashes and command parameters while removing local audit paths.

The public projection additionally restores 16 previously omitted, unchanged native generation/compile dependencies. They complete the text runner's recorded 40-file input set. These additions do not change production code or the signed APK. All production Java files are byte identical to the complete 592 source.

`NATIVE-REBUILD-SOURCES592.json` lists the checked native source inputs. `build/NATIVE-WORKERS592.md` explains how to use the recorded native recipes. This APK build consumes fixed native binaries; it does not claim a new native compilation.

## Version and installation facts

This is a build candidate, not an Android acceptance report. Preserve the current published business evidence under its actual version. A later installation or controller publication must be joined to its own original result and identity; these files do not authorize or infer that event.
