# Original build recipe — actual 1003

This snapshot contains the exact **862 source files / 573 Java sources** used by the original 1003 build. Its source/build parent is **997** and its frozen source baseline is **998**. The later normal installation was **1002 → 1003**; installation ancestry does not replace build ancestry.

This publication preserves the original recipe. It does not introduce a relocatable adapter or execute another build.

## Fixed namespace

The original verifier requires this candidate root:

```text
/home/qq/hepta-razr-f555c7f2aaeb-final1003-r1/candidate1003-r1
```

The release root is its parent. In addition to the candidate's `VERSION-RESERVATION.json`, it verifies the original sibling:

```text
/home/qq/hepta-razr-f555c7f2aaeb-final1003-r1/VERSION-RESERVATION.json
```

That reservation is **317 bytes**, SHA-256 `3649f2469bf69e154803f6aa109a9610c61db4b6ff5009a8a91a015b8ff543c6`. [NAMESPACE-BINDING.json](NAMESPACE-BINDING.json) and [BUILD-CONFIG.json](BUILD-CONFIG.json) retain the exact original locations. Copying this directory to an arbitrary checkout and substituting paths is not a supported claim.

## Required original files

| Group | Required contents |
| --- | --- |
| Build implementation | `build/build_successor.py`, `build/verify_public_source.py`, `build/verify_successor_inputs.py` |
| Current metadata | `BUILD-CONFIG.json`, `PUBLIC-SOURCE-MANIFEST.json`, `EXTERNAL-INPUTS.json`, `EXPECTED-PUBLIC-BUILD-IDENTITY.json`, `SOURCE-DELTA.json`, `SOURCE-CHANGE-SET.json`, `SOURCE-PARENT-BINDING.json`, `VERSION-RESERVATION.json`, `NAMESPACE-BINDING.json`, `BUILDER-DERIVATION.json`, `NATIVE-ADDITIONS.json` |
| parent997 | Manifest, external-input lock, build RESULT, output pins and complete application-class membership |
| baseline998 | Manifest, external-input lock and source delta |
| parent629 | Manifest, external-input lock and expected application classes for retained compiler/runtime lineage |

These are 25 recipe files, in addition to source membership. The frozen prebuild lock remains a prebuild record; its `signed:false`, `installed:false` and pending-output fields are not rewritten to describe later events.

## External inputs

Supply the exact authorized external inputs required by [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json): Java/javac, D8, aapt2, zipalign and its runtime library; the eight compiler dependency JARs in the recorded order; the complete parent997 build artifacts; and all **99 runtime members**, including **77 native members**.

The original config points to its retained HOST tool and dependency paths. The original parent build root is `/home/qq/hepta-razr-568758292343-final997-r1/build-r1`; the runtime root is `/home/qq/hepta-razr-568758292343-final640-r1/runtime640`. Their pins, rather than directory names alone, determine the required content. These binary entities and model weights are not added to Git.

## Recorded invocation

The following is the **original historical invocation**, included for audit. It is not an instruction to rerun into the already-existing output or bypass a namespace check.

```sh
/usr/bin/python3 -I -B \
  /home/qq/hepta-razr-f555c7f2aaeb-final1003-r1/candidate1003-r1/build/build_successor.py \
  --config /home/qq/hepta-razr-f555c7f2aaeb-final1003-r1/candidate1003-r1/BUILD-CONFIG.json \
  --parent-build-root /home/qq/hepta-razr-568758292343-final997-r1/build-r1 \
  --runtime-root /home/qq/hepta-razr-568758292343-final640-r1/runtime640 \
  --out /home/qq/hepta-razr-f555c7f2aaeb-final1003-r1/build-r1
```

A future reproduction needs the complete original input layout and a separately reviewed output/namespace plan. No such new reproduction was performed for this publication.

## Original implementation pins

| File | Bytes | SHA-256 |
| --- | ---: | --- |
| `build/build_successor.py` | 28,537 | `463e3f20fb620224b89636668b2c0b89c43ff23f270c2bc25a10e77109d3d7fa` |
| `build/verify_public_source.py` | 4,656 | `7a2b57bd92a5f94e72beca0a2d7170a95c4f9bb3f55e7e998e787cf3279f758c` |
| `build/verify_successor_inputs.py` | 15,433 | `de4c6ca1412f421d682dfc8ca1c490e4d9e9065e5adcc36a604b77c390436193` |

The original eight build commands returned zero, with 338 bytes of javac warnings. The resulting 2,581 classes contain 2,497 equal, 80 changed and 4 added members relative to the build parent; no member was removed. Original source/class and native/runtime proofs retain their full content checks.

| Original output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,695,890 | `e0058af816d2343f66d8208a11f6c86a7990044539cf8ef52bf1cea80388e9ec` |
| Candidate unsigned APK | 80,507,279 | `953b3cec0fba4cd1c4928d1f2f8c29e910183ec31beb8cc1a6df3b6b0f4ce895` |
| Separately signed and installed APK | 80,523,480 | `af0a0be752d80727bc6a80a32d1b427f0d52dc6996dbd86f24a235701c8cb8e7` |

No credential, signing authority or private Phone record is required to inspect these source and metadata files. A signature, normal upgrade and App result each have their own separate evidence. [Validation](VALIDATION.md) · [Provenance](SOURCE-PROVENANCE.json)
