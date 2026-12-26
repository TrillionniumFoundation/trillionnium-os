# Building the published actual 991 source

This directory contains the exact **860 source files / 571 production Java files** used by the original 991 build. Relative to the already published 990 source, **854 files are unchanged and six change**: the Manifest and five Java files. The 990 Mini5 importer, Calculator/LiteRT receipt handling, Product specification flow and Flight continuation remain intact. [Provenance](SOURCE-PROVENANCE991.json) · [Exact source delta](PUBLIC990-991-SOURCE-DELTA.json) · [Original build result](ORIGINAL-BUILD-RESULT991.json)

The existing original build, signing and normal 990 → 991 installation are separate completed events. **This source publication performs no rebuild, signing, installation, model execution or business test.** It does not claim an independent reproduction of the APK or diagnostic native executable.

## Required external inputs

The source publication does not distribute executable tools, SDK/dependency binaries, model weights, private fixtures or signing keys. Supply authorized inputs with exactly the content pins in [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json):

| Input | Required scope |
| --- | --- |
| Compiler tools | The fixed Java, javac, D8, aapt2 and zipalign inputs |
| Compiler dependencies | The eight exact JARs in the recorded compile order |
| zipalign runtime | The fixed `lib64/libc++.so` beside zipalign |
| Runtime payload | All 99 fixed members: the original 98 plus the single diagnostic addition |
| Actual 990 parent outputs | The original complete JAR and candidate unsigned APK below |

[CONFIG.example.json](CONFIG.example.json) is a path template. It neither downloads these inputs nor proves that a local path has the required content.

| Required 990 parent output | Bytes | SHA-256 |
| --- | ---: | --- |
| `compiled-app.jar` | 7,645,957 | `f001d2e10d85bef7b316496dd8ba87c765559108e8527ed01206778d3fe901ca` |
| `hepta-local-0.990.0-local-bg-litert-candidate-unsigned.apk` | 80,425,166 | `ddd0fa01c7df04d717bcbf99dbe9b242594bc2462267750cc58017d1cd9d76b1` |

The five [parent990](parent990) metadata files identify all 2,559 original classes and the complete parent payload. The existing [parent629](parent629) files preserve the older compiler/runtime lineage; [parent989](parent989) remains historical.

The new diagnostic input is `lib/arm64-v8a/libhepta_diag_prefill_gdn1_oplower0.so`, **137,848 B**, SHA-256 `8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651`. The public external lock locates this one file at **`runtime-inputs/lib/arm64-v8a/libhepta_diag_prefill_gdn1_oplower0.so` relative to the build's working directory**. Prepare all runtime members under that same runtime-inputs directory. Its content, basename and complete runtime membership remain checked.

## Source verification and a future build

Run from the authorized-input working directory. Replace every example absolute path with a prepared local path. The output must not exist and must be outside the public source tree.

```sh
cd /absolute/path/authorized-inputs

python3 -I -B /absolute/path/current/build/verify_public_source.py \
  --root /absolute/path/current

python3 -I -B /absolute/path/current/build/build_successor.py \
  --config /absolute/path/CONFIG991.local.json \
  --parent-build-root /absolute/path/actual990-build \
  --runtime-root /absolute/path/authorized-inputs/runtime-inputs \
  --out /absolute/path/fresh991-output
```

The original builder verifies every production source, compiler/runtime input, parent class and APK member. Changed or added classes must have a class-file `SourceFile` attributable to one of the five reviewed Java changes. It prohibits source/class removals, requires the exact embedded public build identity, preserves the complete 76-member parent native set and permits only the one fixed added member. Resource and payload checks still restrict ordinary changes to the Manifest, application DEX and build identity.

## Original recorded outputs

| Actual 991 output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,650,898 | `05f10ff66a541f0f5189214cc94e56dabda5d8b1e2f1f91688385ec115d46a18` |
| Candidate unsigned APK | 80,484,511 | `ad3c4714a0b9e9f511c6d0c1b1b50be838f4a69408f71662b3b816e1c055432f` |
| Original signed APK | 80,503,000 | `342f5cf6bcf6e8d86d971b5a72d2fb028c8816876e8bf45ae1e36247b6866ad1` |

The original eight build commands returned zero. The complete JAR has **2,560 classes: 2,486 unchanged, 73 changed and one added**. All 76 parent native members remain equal; one diagnostic makes 77. The 99 runtime members and compiled resources form 104 unsigned payload members. [Output pins](ACTUAL-BUILD-OUTPUT-PINS991.json) · [Build reuse](PUBLIC-BUILD-REUSE991.json)

The original qualification reports **1,188 case invocations / 2,906 checks** against the complete 991 JAR. These totals include overlapping retained suites and previously executed native contracts; they are not independent new business cases. No qualification replay is performed by this publication. [Qualification scope](PUBLIC-QUALIFICATION991.json)

The signed output is an existing artifact. Reproducing its signature requires the original private signing authority, which is not included. An unsigned rebuild does not establish installation, numeric equivalence or a Phone business pass.

## Exact recipe and public metadata

[build/build_successor.py](build/build_successor.py) is byte-identical to the original **30,119-byte** script, SHA-256 `bbc2dc88669c7b0e53baa8b8be29a3940ea12a9a16590cb4f64d00f0e156981b`. The source verifier is unchanged.

The public [VERSION-RESERVATION.json](VERSION-RESERVATION.json) removes the original HOST path fields. The original producer namespace tag remains because the original builder checks it; it is historical build provenance and confers no current device ownership. The external lock updates only that projected record's pin and the one diagnostic input locator described above. Every binary content pin remains unchanged. [Exact projection record](PUBLIC-RECIPE-COMPARISON991.json)

The original prebuild `signed:false`, `installed:false` and pending-output fields retain their preparation-time meaning. The completed installation and C991/U991 publication are recorded separately in [991 continuation facts](ACTUAL991-CONTINUATION-FACTS.json) and [Recorded 991 project status](STATUS.json).

## Diagnostic source boundary and history

The new diagnostic's complete [42-file source](diagnostics/gdn991-oplower0/source), [manifest](diagnostics/gdn991-oplower0/NATIVE-SOURCE-MANIFEST.json), and [original compile arguments](diagnostics/gdn991-oplower0/ORIGINAL-COMPILE-RECIPE.json) are published. Forty source blobs are reused from the earlier diagnostic; only the probe changes and one header is added. The ordinary inference worker is unchanged. GDN1/OPLOWER0 is an explicit diagnostic selection, not evidence that all HMX is disabled, all arithmetic is float32, or the numerical gates now pass. The APK recipe still consumes the exact prebuilt binary; this publication does not independently rebuild it.

The complete original 990 publication remains at [commit 73dbf62](https://github.com/TrillionniumFoundation/trillionnium-os/tree/73dbf62b04738c5f551fccf06863622ea0503d2c/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current). Its [versioned provenance](SOURCE-PROVENANCE990.json), [build reuse](PUBLIC-BUILD-REUSE990.json) and [qualification](PUBLIC-QUALIFICATION990.json) remain historical. Earlier business outcomes are not relabeled as 991.
