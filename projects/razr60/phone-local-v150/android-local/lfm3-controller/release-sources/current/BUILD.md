# Building the exact 994 source

The public tree is the exact **860-file / 571-Java** source for the signed and normally installed 994 package. Its actual production parent is993. Relative to that parent, only the Manifest and `LocalModelImport.java` change; all three earlier 993 Java changes are retained. [Provenance](SOURCE-PROVENANCE994.json) · [Approved actual-parent delta](SOURCE-DELTA.json)

The original build and standard signature are completed events. This publication performs **no second build, signing, installation, model execution or qualification replay**. The original normal 993→994 installation has since passed, and 994 is the last authenticated Phone version. Controller publication and Phone business acceptance remain pending. [Original installation facts](ACTUAL993-CANDIDATE994-FACTS.json)

## Required exact inputs

The publication includes source and recipe metadata. Supply authorized inputs matching [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json):

| Input | Required content |
| --- | --- |
| Compiler tools | Fixed Java, javac, D8, aapt2 and zipalign |
| Compiler dependencies | Eight exact JARs in the recorded order |
| Tool runtime | Fixed `lib64/libc++.so` beside zipalign |
| Runtime payload | All99 members, including all 77 native members |
| Actual993 parent | Complete JAR and unsigned APK shown below |

[CONFIG.example.json](CONFIG.example.json) is a local path template. It does not download or authorize external inputs.

| Required actual 993 parent output | Bytes | SHA-256 |
| --- | ---: | --- |
| `compiled-app.jar` | 7,653,140 | `4da09b9690cb2b0ce77e811d99f99fbd25a1207bf697b61aea8f9fc7b70ce73e` |
| `hepta-local-0.993.0-local-bg-litert-candidate-unsigned.apk` | 80,485,373 | `a698ab38740841bf22c1167a057cbf2b00e43be1e2c353dec84ed114d5fe3299` |

The five [parent993](parent993) records bind all 2,561 original classes and the complete parent payload. [parent629](parent629) retains the older compiler/runtime lineage. Other parent directories remain versioned history.

The inherited GDN1/OPLOWER0 diagnostic is **137,848 B**, SHA-256 `8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651`. The public metadata locates this one binary at **`runtime-inputs/lib/arm64-v8a/libhepta_diag_prefill_gdn1_oplower0.so` relative to the build working directory**. Prepare all runtime members beneath the same runtime-inputs directory. This keeps the original basename/content checks and changes no native bytes.

## Source verification and a future build

Run from the authorized-input working directory. Replace the example paths with prepared local paths. The output must not already exist and must be outside the source tree.

```sh
cd /absolute/path/authorized-inputs

python3 -I -B /absolute/path/current/build/verify_public_source.py \
  --root /absolute/path/current

python3 -I -B /absolute/path/current/build/build_successor.py \
  --config /absolute/path/CONFIG994.local.json \
  --parent-build-root /absolute/path/actual993-build \
  --runtime-root /absolute/path/authorized-inputs/runtime-inputs \
  --out /absolute/path/fresh994-output
```

The unchanged original builder verifies the full source manifest, pinned tools and dependencies, complete parent JAR/APK, approved source delta and embedded build identity. The only changed class must belong to `LocalModelImport.java`; class additions/removals are rejected. All 77 native and99 runtime members must equal the actual 993 parent. Ordinary APK changes are confined to Manifest, application DEX and build identity.

## Recorded original 994 outputs

| Output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,653,335 | `c5cf19e6fc131a5366b8e4933c4f4333b8c023ff6583fd2cc873beb84796d9dd` |
| Candidate unsigned APK | 80,485,292 | `0f693357a7065fc317e4d118f5637c5c701b1512148ad343ca165585bd3719ba` |
| Original signed APK | 80,503,000 | `933c0098511e21bd95ab1aa91822fa6e17faabf52df568b3bcea149d0ad3abef` |

All eight original build commands returned zero. The JAR has2,561 classes, with2,560 unchanged and one changed. All 77 native /99 runtime members are unchanged. [Original result](ORIGINAL-BUILD-RESULT994.json) · [Output pins](ACTUAL-BUILD-OUTPUT-PINS994.json) · [Build reuse](PUBLIC-BUILD-REUSE994.json)

The narrow complete-JAR qualification passed **42 cases /1,387 checks**:1,386 checks in case rows plus the original harness argument precheck. No production overlay was used. The old broad qualification is retained historically and was not rerun or added to this count. [Qualification scope](PUBLIC-QUALIFICATION994.json)

The seven-step standard signature is an existing artifact. Reproducing it requires the private signing authority, which is not supplied. An unsigned rebuild or successful signature does not establish Phone import, numerical equivalence or business acceptance.

## Exact recipe and public metadata

[build/build_successor.py](build/build_successor.py) is byte-identical to the original **30,926-byte** script, SHA-256 `ab16ddaa82f86ac23e0822e5daab1e1c79f99dd13faef49c08b54fac57fb421b`. The source verifier is unchanged.

Four metadata records are projected: the reservation loses private HOST/internal task locators; the source-parent rebind retains the original 991 reservation domain and actual 993 parent; the parent external-input record and current lock use the same relative diagnostic locator. Pins for those projected records are updated consistently. All source, compiler, runtime and original output content pins remain unchanged. [Complete recipe comparison](PUBLIC-RECIPE-COMPARISON994.json)

The prebuild `signed:false`, `installed:false` and pending-output fields remain preparation-time facts. Completed build/signature/normal installation and the remaining controller, import and business steps are recorded separately in [layered facts](ACTUAL993-CANDIDATE994-FACTS.json) and [Recorded project state](STATUS.json).

## Diagnostic and historical source

The existing [GDN1/OPLOWER0 diagnostic source](diagnostics/gdn991-oplower0/README.md), its42-file manifest and original compile recipe remain unchanged. The ordinary inference worker is unchanged. This explicit diagnostic selection does not establish float32-only arithmetic, global HMX disablement or passing numerical gates. The APK recipe consumes its pinned existing binary; no independent diagnostic rebuild is claimed.

The complete prior991 public snapshot is retained at [commit642899b](https://github.com/TrillionniumFoundation/trillionnium-os/tree/642899b635c3c2e567f269142781a02c4d4f4292/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current). Earlier [991](PUBLIC-BUILD-REUSE991.json), [990](PUBLIC-BUILD-REUSE990.json),637 and640 evidence stays in its original version domain.
