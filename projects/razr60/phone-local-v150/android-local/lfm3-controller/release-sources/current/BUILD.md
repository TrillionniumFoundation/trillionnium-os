# Rebuilding exact public 989 source

Android version: 989 / `0.989.0-local-bg-litert`. The 857 source members /568 Java files match the actual157,555-byte source manifest, SHA256 `78bb9e3daef2c30bc9065beab3604fb07ebe7a2780bf37272057f7fba12d476e`.

## Offline inputs and execution

Use the exact Java/Javac17, D8, AAPT2, zipalign, C++ runtime and eight compiler JARs pinned by [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json). Supply actual 640's 98 runtime payload members, including 76 native members, and its original complete JAR/unsigned APK from authorized retained copies. Their identities are pinned in `parent 640/BUILD-OUTPUT-PINS.json`. No binary or signing material is included.

The direct source/runtime parent is 640; the compiler implementation and dependencies retain 629 lineage. The minimal `parent 629/` and `parent 640/` metadata keep those domains separate. The 2,547-member 640 class inventory was reconstructed from the actual 989 inventory and actual 640→989 delta, then matched to the original 640 whole-file hash.

Configure tool/dependency paths with `build-config.example.json`. From this `current` directory:

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py \
  --config /absolute/offline/build-config.json \
  --runtime-root /absolute/offline/runtime 640 \
  --parent-build-root /absolute/offline/build 640 \
  --out /absolute/new/rebuild 989
```

The output directory must be new and outside the source tree. The current entry runs `rebuild 989.py`, which invokes the unchanged production builder once and then `verify_build 989.py`. It does not invoke the historical source preparation entry. All eight actual steps must pass: javac, D8, AAPT compile,AAPT link,zipalign,alignment,badging,permissions.

## Complete artifact comparison

The comparator checks source/embedded identity, 2,548 classes, the complete JAR, application DEX, compiled resources, all 103 unsigned APK payload members and 98 runtime members. It requires exact equality with [EXPECTED-BUILD-OUTPUTS 989.json](EXPECTED-BUILD-OUTPUTS 989.json), whose original bytes match [PUBLIC-BUILD-RESULT 989.json](PUBLIC-BUILD-RESULT 989.json). Native membership remains 76 with zero additions/replacements.

Success writes `PUBLIC-REBUILD-COMPARISON 989.json`. Artifact bytes must match exactly; new path-bound input/argv logs, timing and build-result records are separate execution evidence. A source hash or compiler exit alone does not establish reproduction.

`VERSION-RESERVATION.json` is a public projection containing version 989,parent 640 and the original private record's bytes/hash. Only its pin changes in public EXTERNAL inputs. [Projection record](PUBLIC-INPUT-PROJECTION 989.json) Production bytes, runtime pins, embedded expected identity and all expected outputs stay unchanged.

## Recorded public reproduction

The independent public-snapshot build completed all eight steps and the complete comparator passed. [PUBLIC-REBUILD-COMPARISON 989.json](PUBLIC-REBUILD-COMPARISON 989.json) is the unchanged original comparison: 1,387 bytes, SHA256 `7f9cf42ac45969214eb50ae3ac71e5f3e335c0ff0e74f6ae2188bf92f92c17ca`. The new17501-byte output inventory exactly matches the original 989 output inventory. The JAR, 2,548 classes, application DEX, compiled resources and 103 APK payload members are identical; all 76 native members are unchanged. This build did not sign, install or execute any model.

## Qualification and release

[FULL-JAR-QUALIFICATION 989.json](FULL-JAR-QUALIFICATION 989.json) summarizes 965 actual HOST cases with original result/case identities. It does not distribute private replay carriers. Historical 633 producer 193 checks remain excluded and settings assertions remain explicitly uncounted. Existing versioned public test entries have not been relabelled.

This public build never signs, installs, runs a model, calls Phone or creates task/controller authority. Signing, installation and actual 989 App outcomes are separate evidence in [STATUS.json](STATUS.json).

The separate original-certificate 989 signature and both normal/wrapper HOST checks have completed. [Release checkpoint](RELEASE-CHECKPOINT 989.json) records their original evidence hashes; no 989 installation or device business pass is inferred from them. The original prebuild snapshots retain their recorded false execution flags.
