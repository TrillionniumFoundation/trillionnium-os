# Building the exact 996 source

This public tree contains the exact **860 source files / 571 production Java files** used for the signed and normally installed 996 package. Actual 995 is the source parent; four Java files and the Manifest change. [Provenance](SOURCE-PROVENANCE996.json) · [Approved delta](SOURCE-DELTA.json)

The build, signature and installation are original completed events. Publication performs no second build, signature, qualification replay or Phone operation. [Layered facts](ACTUAL996-INSTALLATION-CONTROLLER-FACTS.json)

## Required exact inputs

Supply authorized inputs matching [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json):

| Input | Required content |
| --- | --- |
| Compiler tools | Fixed Java, javac, D8, aapt2 and zipalign |
| Compiler dependencies | Eight exact JARs in the recorded order |
| Tool runtime | Fixed `lib64/libc++.so` beside zipalign |
| Runtime payload | All 99 members, including all 77 native members |
| Actual 995 parent | Complete JAR and unsigned APK below |

[CONFIG.example.json](CONFIG.example.json) provides local path fields. It does not download or authorize external inputs.

| Actual 995 parent output | Bytes | SHA-256 |
| --- | ---: | --- |
| `compiled-app.jar` | 7,678,099 | `a8eb905e636967bfba2c2931158c40bed4c2925b6e28a03a5ebe06ca4043d912` |
| `hepta-local-0.995.0-local-bg-litert-candidate-unsigned.apk` | 80,497,825 | `572b967819586bcba103dd3905ece4edc43df6e0e2878d78d23ea3dc40e3ce6d` |

The five [parent995](parent995) records bind all 2,572 parent classes and the original payload. [parent629](parent629) retains compiler/runtime lineage; other parent directories remain historical.

The retained GDN1/OPLOWER0 diagnostic binary is 137,848 bytes, SHA-256 `8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651`. Public metadata locates it at `runtime-inputs/lib/arm64-v8a/libhepta_diag_prefill_gdn1_oplower0.so`, relative to the build working directory. Prepare all runtime members beneath that runtime-inputs directory.

## Source verification and a future build

Run from the authorized-input working directory. Substitute prepared local paths. The output must not exist and must be outside the source tree.

```sh
cd /absolute/path/authorized-inputs

python3 -I -B /absolute/path/current/build/verify_public_source.py \
  --root /absolute/path/current

python3 -I -B /absolute/path/current/build/build_successor.py \
  --config /absolute/path/CONFIG996.local.json \
  --parent-build-root /absolute/path/actual995-build \
  --runtime-root /absolute/path/authorized-inputs/runtime-inputs \
  --out /absolute/path/fresh996-output
```

The exact original r2 builder checks the complete manifest, tools/dependencies, parent JAR/APK, approved four-Java delta and embedded build identity. Changed and added classes must map through actual SourceFile attributes to those producers.

The original r1 build rejected one removed anonymous inner class. Its failed record remains preserved. The final r2 builder admits only the exact **917-byte** Observation anonymous-class rename: its generated name changes and three LineNumberTable entries move; method Code bytes remain identical. The fixed old/new pins, producer, method inventory and complete remaining class closure are checked. No unrelated class removal is admitted.

All 77 native and 99 runtime members must equal actual 995. APK payload changes are limited to Manifest, application DEX and build identity.

## Recorded original 996 outputs

| Output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,685,791 | `816e8f52052917c30aad0654e0210bb34586546ad4a85c63bbea140253bf339f` |
| Candidate unsigned APK | 80,501,923 | `3b76246492e9c983b2a577179244b1607aea63484e26ff26301829b67c8144c5` |
| Standard signed APK | 80,519,384 | `1ed46bb5116824957d9e1f12366935d2abffe712737ef8df3c83fec99cd296d0` |

All eight final build commands returned zero. The JAR has 2,577 classes: 2,508 unchanged, 63 changed, six added and the one admitted compiler rename removal. [Original result](ORIGINAL-BUILD-RESULT996.json) · [Output pins](ACTUAL-BUILD-OUTPUT-PINS996.json) · [Build reuse](PUBLIC-BUILD-REUSE996.json)

The final complete JAR passed **100 cases / 748 checks** in the three affected areas. The 38 Flight owner inputs are counted once across Java and paired-parser checks. Production classes came from the complete JAR; no production overlay was used. Historical broad suites and inherited 995 tests were not rerun or added. [Qualification scope](PUBLIC-QUALIFICATION996.json)

## Exact recipe and projected metadata

[build/build_successor.py](build/build_successor.py) is the original **33,995-byte** script, SHA-256 `263b0bc803f44bb8f7817c80c6b13ce89875b3c6fd5492e4ebabd1bf93702fcf`. The unchanged source verifier is 4,656 bytes / `7a2b57bd92a5f94e72beca0a2d7170a95c4f9bb3f55e7e998e787cf3279f758c`.

Four metadata records are projected: reservation omits private locators, source-parent binding uses that projected reservation, parent external inputs reuse the published 995 projection, and the current lock binds those records plus the fixed relative diagnostic locator. The original reservation integer timestamp is preserved. Source, native, compiler/runtime and original output content pins remain unchanged. [Complete comparison](PUBLIC-RECIPE-COMPARISON996.json)

Prebuild `signed:false`, `installed:false` and pending-output fields remain preparation-time facts. Completed signature and installation are separate [996 facts](ACTUAL996-INSTALLATION-CONTROLLER-FACTS.json), not retroactive edits to the original recipe.

The inherited [diagnostic source](diagnostics/gdn991-oplower0/README.md) and its original 42-file closure remain unchanged. No diagnostic execution, numerical pass or independent diagnostic rebuild is claimed. The previous exact 995 tree remains at [commit 565ef440](https://github.com/TrillionniumFoundation/trillionnium-os/tree/565ef440c3f8ddfa2685aeed6e79a14e1335cc42/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current).
