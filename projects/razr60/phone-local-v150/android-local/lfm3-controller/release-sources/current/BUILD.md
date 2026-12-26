# Building the exact 997 source

This tree contains the exact **860 source files / 571 production Java files** used for the original signed and normally installed 997 package. Actual 996 is the source parent. Manifest and Observation change; 858 files remain byte-identical. [Provenance](SOURCE-PROVENANCE997.json) · [Delta](SOURCE-DELTA.json)

Build, signature and installation are original completed events. Publication performs no second build, signature, qualification replay or Phone operation. C/U997 and App acceptance are separate [recorded layers](ACTUAL997-INSTALLATION-CONTROLLER-FACTS.json).

## Required inputs

Supply authorized inputs matching [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json):

| Input | Required content |
| --- | --- |
| Compiler tools | Pinned Java, javac, D8, aapt2 and zipalign |
| Compiler dependencies | Eight exact JARs in the recorded order |
| Tool runtime | Fixed `lib64/libc++.so` beside zipalign |
| Runtime payload | All 99 members, including 77 native members |
| Actual 996 parent | Complete application JAR and unsigned APK below |

[CONFIG.example.json](CONFIG.example.json) supplies local path fields. It does not download or authorize external inputs.

| Actual 996 parent | Bytes | SHA-256 |
| --- | ---: | --- |
| `compiled-app.jar` | 7,685,791 | `816e8f52052917c30aad0654e0210bb34586546ad4a85c63bbea140253bf339f` |
| `hepta-local-0.996.0-local-bg-litert-candidate-unsigned.apk` | 80,501,923 | `3b76246492e9c983b2a577179244b1607aea63484e26ff26301829b67c8144c5` |

The five [parent996](parent996) records bind all 2,577 parent classes and original payload. [parent629](parent629) retains compiler/runtime lineage. Other parent directories remain historical.

The inherited GDN1/OPLOWER0 diagnostic binary is 137,848 bytes / `8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651`. Public metadata uses `runtime-inputs/lib/arm64-v8a/libhepta_diag_prefill_gdn1_oplower0.so`, relative to the build working directory. Prepare the complete runtime set under that directory. No new diagnostic execution is implied.

## Source verification and future build

Run from the authorized-input working directory. Substitute local paths. Output must not exist and must be outside the source tree.

```sh
cd /absolute/path/authorized-inputs

python3 -I -B /absolute/path/current/build/verify_public_source.py \
  --root /absolute/path/current

python3 -I -B /absolute/path/current/build/build_successor.py \
  --config /absolute/path/CONFIG997.local.json \
  --parent-build-root /absolute/path/actual996-build \
  --runtime-root /absolute/path/authorized-inputs/runtime-inputs \
  --out /absolute/path/fresh997-output
```

The exact builder checks the complete manifest, tools/dependencies, actual996 parent JAR/APK, approved source delta and embedded identity. The 33 changed classes must belong to Observation. No class addition or removal is admitted. All 77 native and 99 runtime members must equal actual996. APK payload changes are limited to Manifest, application DEX and build identity.

## Original 997 outputs

| Output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,686,234 | `3e596dd7de7c8658e22ce3aaabe656116ca0da867e7d4e0b93663b561bee4741` |
| Candidate unsigned APK | 80,502,296 | `c32bdba3aa8995c8317133bcdee4a620c15afbdab82f8bf9c62e46ea96b3352e` |
| Standard signed APK | 80,519,384 | `107a8b54c11672181898143d6fd04932fa272e21811f728e04f1545b8e67e885` |

All eight original build commands returned zero; javac emitted 336 bytes of warnings. The JAR has 2,577 classes: 2,544 unchanged, 33 changed, none added or removed. [Original result](ORIGINAL-BUILD-RESULT997.json) · [Output pins](ACTUAL-BUILD-OUTPUT-PINS997.json) · [Build reuse](PUBLIC-BUILD-REUSE997.json)

Original complete-JAR qualification records **15 roles / 1,460 authored case invocations / 6,151 checks**. Suites overlap. Reported suite checks total 6,146; five additional Calculator provenance checks make 6,151. Production CodeSource is the complete JAR, without production overlay. This publication does not rerun those checks; they are not Phone business acceptance. [Qualification](PUBLIC-QUALIFICATION997.json)

## Exact recipe and public metadata

[build/build_successor.py](build/build_successor.py) is the original **31,218-byte** script, SHA-256 `d98a9b5f9eb9c0481e318f529759996da3305ff22708dafbab71f67bc3a6d1c5`. The unchanged verifier is 4,656 bytes / `7a2b57bd92a5f94e72beca0a2d7170a95c4f9bb3f55e7e998e787cf3279f758c`.

Four explicit metadata projections remove the reservation's private parent-manifest locator, bind that projected reservation, reuse the published parent996 external-input projection, and bind those pins plus the fixed relative diagnostic locator in the current lock. The original reservation owner is retained as provenance. Production source and compiler/runtime/output content pins do not change. [Comparison](PUBLIC-RECIPE-COMPARISON997.json)

Prebuild `signed:false`, `installed:false` and pending-output fields remain preparation-time facts. Completed signature and installation appear separately in [997 facts](ACTUAL997-INSTALLATION-CONTROLLER-FACTS.json). Independent public reproduction is not claimed.

The inherited [diagnostic source](diagnostics/gdn991-oplower0/README.md) and original 42-file closure are unchanged. No numerical pass or diagnostic rebuild is inferred. Prior exact source remains at [commit 3a39877c](https://github.com/TrillionniumFoundation/trillionnium-os/tree/3a39877c709b8c7e97d20e6bb073859c374b3fc5/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current).
