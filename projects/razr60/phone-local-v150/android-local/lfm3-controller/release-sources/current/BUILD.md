# Building the exact 995 source

The public tree contains the exact **860 source files / 571 production Java files** of the signed and normally installed 995 package. The actual production parent is 994. Five Java files and the Manifest change; all earlier 993 changes and the 994 import fix are retained. [Provenance](SOURCE-PROVENANCE995.json) · [Approved delta](SOURCE-DELTA.json)

The original build, signature and normal installation are completed events. This publication performs no second build, signature, qualification replay, model execution or Phone operation. C/U995 is published; business acceptance remains separate. [Layered facts](ACTUAL995-INSTALLATION-CONTROLLER-FACTS.json)

## Required exact inputs

Supply authorized inputs matching [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json):

| Input | Required content |
| --- | --- |
| Compiler tools | Fixed Java, javac, D8, aapt2 and zipalign |
| Compiler dependencies | Eight exact JARs in the recorded order |
| Tool runtime | Fixed `lib64/libc++.so` beside zipalign |
| Runtime payload | All 99 members, including all 77 native members |
| Actual 994 parent | Complete JAR and unsigned APK below |

[CONFIG.example.json](CONFIG.example.json) provides local path fields. It does not download or authorize external inputs.

| Required actual 994 parent output | Bytes | SHA-256 |
| --- | ---: | --- |
| `compiled-app.jar` | 7,653,335 | `c5cf19e6fc131a5366b8e4933c4f4333b8c023ff6583fd2cc873beb84796d9dd` |
| `hepta-local-0.994.0-local-bg-litert-candidate-unsigned.apk` | 80,485,292 | `0f693357a7065fc317e4d118f5637c5c701b1512148ad343ca165585bd3719ba` |

The five [parent994](parent994) records bind the complete original 2,561-class parent and its payload. [parent629](parent629) retains compiler/runtime lineage; other parent directories remain historical.

The inherited GDN1/OPLOWER0 diagnostic binary is **137,848 bytes**, SHA-256 `8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651`. The projected metadata locates this one binary at `runtime-inputs/lib/arm64-v8a/libhepta_diag_prefill_gdn1_oplower0.so`, relative to the build working directory. Prepare all runtime members beneath the same runtime-inputs directory. Native bytes and original basename checks are unchanged.

## Source verification and a future build

Run from the authorized-input working directory. Replace the example paths with prepared local paths. The output must not already exist and must be outside the source tree.

```sh
cd /absolute/path/authorized-inputs

python3 -I -B /absolute/path/current/build/verify_public_source.py \
  --root /absolute/path/current

python3 -I -B /absolute/path/current/build/build_successor.py \
  --config /absolute/path/CONFIG995.local.json \
  --parent-build-root /absolute/path/actual994-build \
  --runtime-root /absolute/path/authorized-inputs/runtime-inputs \
  --out /absolute/path/fresh995-output
```

The unchanged original builder checks the complete source manifest, pinned tools/dependencies, parent JAR/APK, approved delta and embedded build identity. Changed and added classes must map through their actual SourceFile attributes to the five approved Java files; removals are rejected. All 77 native and 99 runtime members must equal the actual 994 parent. APK payload differences are confined to Manifest, application DEX and build identity.

## Recorded original 995 outputs

| Output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,678,099 | `a8eb905e636967bfba2c2931158c40bed4c2925b6e28a03a5ebe06ca4043d912` |
| Candidate unsigned APK | 80,497,825 | `572b967819586bcba103dd3905ece4edc43df6e0e2878d78d23ea3dc40e3ce6d` |
| Original signed APK | 80,515,288 | `34e29e471f73a6ad6cf56c93d7a9372f7dc550a442327f90f6b161a5d5179360` |

All eight original build commands returned zero. The complete JAR has 2,572 classes: 2,541 unchanged, 20 changed and 11 added. No classes were removed. All 77 native / 99 runtime members are identical to the parent. [Original result](ORIGINAL-BUILD-RESULT995.json) · [Output pins](ACTUAL-BUILD-OUTPUT-PINS995.json) · [Build reuse](PUBLIC-BUILD-REUSE995.json)

The focused complete-JAR qualification passed **61 cases / 838 checks**: Qwen ordinary create-origin handoff 38/113, and Mini5 staging cleanup 23/725. Production classes came from the actual complete JAR with CodeSource/member checks; no production overlay was used. The cleanup fixture uses authored small files and test-only Android/POSIX adapters; it does not hash a real 6.8 GB bundle or perform Phone cleanup. Historical broad suites were not rerun or added to this count. [Qualification scope](PUBLIC-QUALIFICATION995.json)

The seven-step standard signature is an existing artifact. Its private signing authority is excluded. An unsigned rebuild or signature does not establish model numerical equivalence, normal UI behavior or App acceptance.

## Exact recipe and projected metadata

[build/build_successor.py](build/build_successor.py) is byte-identical to the original **31,597-byte** script, SHA-256 `16bfa3f6adac1fb5c342e6d43d1836c853b961fe822637fda1cad68f11088364`. The source verifier remains unchanged at 4,656 bytes / `7a2b57bd92a5f94e72beca0a2d7170a95c4f9bb3f55e7e998e787cf3279f758c`.

Four metadata records are projected: the reservation omits private HOST/internal task locators; the source-parent binding uses that projected reservation pin; the parent external-input record reuses the published 994 projection; and the current lock binds those records and the inherited relative diagnostic locator. All source, compiler, runtime and original output content pins remain unchanged. [Complete comparison](PUBLIC-RECIPE-COMPARISON995.json)

Prebuild `signed:false`, `installed:false` and pending-output fields remain preparation-time facts. Completed signature, installation and controller publication are separate records in [995 facts](ACTUAL995-INSTALLATION-CONTROLLER-FACTS.json) and [Recorded project state](STATUS.json).

The existing [GDN1/OPLOWER0 diagnostic source](diagnostics/gdn991-oplower0/README.md), its 42-file manifest and original recipe remain unchanged. No new diagnostic execution, numerical pass, global HMX disablement or independent diagnostic rebuild is claimed. The previous exact 994 source is retained at [commit fa74980](https://github.com/TrillionniumFoundation/trillionnium-os/tree/fa74980af9007ab443d92609f031da83e945fd80/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current).
